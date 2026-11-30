/*
 * AppSupervisor.java 29 nov. 2026
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */
package com.eteks.sweethome3d.swing;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.tools.OperatingSystem;
import com.eteks.sweethome3d.tools.SavingAccess;
import com.eteks.sweethome3d.viewcontroller.HomeMCPHandler;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Launches, quits, restarts and updates Sweet Home 3D for MCP clients, from the program they
 * launch ({@link HomeMCPBridge}): its tools <code>app_status</code>, <code>app_launch</code>,
 * <code>app_restart</code>, <code>app_update</code>, <code>app_rollback</code> and <code>app_quit</code>
 * work when the application is closed too.
 * <p>Updates need the versions of the application installed side by side:</p>
 * <pre>
 * <i>root</i>/app/                 the version that is launched: its program keeps the same path at each update
 * <i>root</i>/app.txt              the version that <code>app</code> holds
 * <i>root</i>/versions/7.35.0/     the other versions, each as its release is unpacked
 * <i>root</i>/current.txt          the version that is launched
 * <i>root</i>/previous.txt         the version to roll back to
 * <i>root</i>/supervisor/          the copy of a release that runs this program
 * <i>root</i>/downloads/
 * </pre>
 * <p>The program launched by clients runs from <code>supervisor</code>, never from a version: no version
 * is kept busy by a client, so a version can be installed, launched and deleted while the client runs.</p>
 * <p>Nothing is done unless the user ticked <em>Allow Claude to update and restart Sweet Home 3D</em>.
 * A release is installed only from the repository built into this program, when its list of digests
 * is signed by a key built into this program and the digest of the download is in this list. Unsaved
 * changes are never lost: the application is quit only once its homes are saved, or not at all.</p>
 * @author Sweet Home 3D contributors
 */
public class AppSupervisor {
  private static final String VERSIONS_FOLDER = "versions";
  private static final String APP_FOLDER = "app";
  private static final String APP_FILE = "app.txt";
  private static final String SUPERVISOR_FILE = "supervisor.txt";
  private static final String SUPERVISOR_FOLDER = "supervisor";
  private static final String DOWNLOADS_FOLDER = "downloads";
  private static final String CURRENT_FILE = "current.txt";
  private static final String PREVIOUS_FILE = "previous.txt";
  private static final String LOG_FILE = "updates.log";
  private static final String LAST_HOMES_FILE = "app-last-homes.json";
  private static final int    KEPT_VERSIONS = 2;
  private static final int    MAX_RESTARTS = 3;
  private static final long   RESTARTS_PERIOD = 10 * 60 * 1000;

  private static final List<String> TOOLS = Arrays.asList("app_status", "app_launch", "app_restart", "app_update",
      "app_rollback", "app_quit");

  private final File               folder;
  private final File               installRoot;
  private final AppReleases.Source source;
  private final List<PublicKey>    keys;
  private List<String>             javaOptions;
  private long                     startTimeout = 90000;
  private long                     quitTimeout = 60000;
  private long                     moveTimeout = 15000;
  private String                   activationNote;

  /**
   * Creates the supervisor of the application whose data are in <code>folder</code>.
   * @param installRoot the folder that holds the versions installed side by side, or <code>null</code>
   *          if the application wasn't installed for updates
   */
  public AppSupervisor(File folder, File installRoot) {
    this(folder, installRoot, new AppReleases.GitHubSource(), AppReleases.getBuiltInKeys());
  }

  AppSupervisor(File folder, File installRoot, AppReleases.Source source, List<PublicKey> keys) {
    this.folder = folder;
    this.installRoot = installRoot;
    this.source = source;
    this.keys = keys;
  }

  /**
   * Sets the options given to Java when a version made of a JAR file is launched.
   */
  void setJavaOptions(List<String> javaOptions) {
    this.javaOptions = javaOptions;
  }

  void setTimeouts(long startTimeout, long quitTimeout) {
    this.startTimeout = startTimeout;
    this.quitTimeout = quitTimeout;
    this.moveTimeout = Math.min(this.moveTimeout, quitTimeout);
  }

  /**
   * A tool that couldn't do what was asked.
   */
  static class SupervisorException extends Exception {
    private static final long serialVersionUID = 1L;

    SupervisorException(String message) {
      super(message);
    }
  }

  // ---- Tools ----

  public static boolean isTool(String name) {
    return TOOLS.contains(name);
  }

  private static Map<String, Object> property(String type, String description) {
    Map<String, Object> property = new LinkedHashMap<String, Object>();
    property.put("type", type);
    property.put("description", description);
    return property;
  }

  private static Map<String, Object> tool(String name, String title, String description, Map<String, Object> properties) {
    Map<String, Object> schema = new LinkedHashMap<String, Object>();
    schema.put("type", "object");
    schema.put("properties", properties);
    Map<String, Object> tool = new LinkedHashMap<String, Object>();
    tool.put("name", name);
    tool.put("title", title);
    tool.put("description", description);
    tool.put("inputSchema", schema);
    return tool;
  }

  /**
   * Returns the tools of the supervisor, as a <code>tools/list</code> answer lists them.
   */
  public static List<Object> getTools() {
    List<Object> tools = new ArrayList<Object>();
    Map<String, Object> unsaved = property("string",
        "What to do with the homes that have unsaved changes: save_version (default) saves a named version then the home, "
        + "save saves the home, refuse does nothing if a home has changes. A home is saved only if the user ticked "
        + "\"Allow saving\" for it; nothing is ever quit with changes that aren't saved");
    unsaved.put("enum", new ArrayList<Object>(Arrays.asList("save_version", "save", "refuse")));
    tools.add(tool("app_status", "Sweet Home 3D: status",
        "Tells whether Sweet Home 3D runs (version, process), whether its server answers, which homes are open and which "
        + "have unsaved changes, the versions installed, the current one, the latest release and whether the user allowed "
        + "updates and restarts. Works when Sweet Home 3D is closed.",
        new LinkedHashMap<String, Object>()));
    Map<String, Object> launchProperties = new LinkedHashMap<String, Object>();
    Map<String, Object> homes = property("array",
        "Absolute paths of the .sh3d files to open. Default: the homes that were open when Sweet Home 3D was last quit or restarted by this server");
    homes.put("items", property("string", "The absolute path of a .sh3d file"));
    launchProperties.put("homes", homes);
    tools.add(tool("app_launch", "Sweet Home 3D: launch",
        "Starts Sweet Home 3D when it's closed, in the background (it keeps running when its last window is closed), opens "
        + "the given homes in their windows with its server started, and waits until the server answers. When it runs "
        + "already, opens the given homes. The other tools of this server work after it. Needs the permission "
        + "\"Allow Claude to update and restart Sweet Home 3D\".", launchProperties));
    Map<String, Object> restartProperties = new LinkedHashMap<String, Object>();
    restartProperties.put("unsaved", unsaved);
    restartProperties.put("version", property("string",
        "An installed version to switch to (see app_status). Default: the current one"));
    tools.add(tool("app_restart", "Sweet Home 3D: restart",
        "Saves the homes as \"unsaved\" tells, quits Sweet Home 3D, starts it again with the same homes and the same "
        + "permissions, and waits until its server answers. After it, ids are the same but call get_home again.",
        restartProperties));
    Map<String, Object> updateProperties = new LinkedHashMap<String, Object>();
    updateProperties.put("version", property("string", "\"latest\" (default) or a version like 7.35.1, newer than the current one"));
    updateProperties.put("restart", property("boolean",
        "true (default) restarts Sweet Home 3D in the new version; false only installs it (app_restart with \"version\" switches later)"));
    updateProperties.put("unsaved", unsaved);
    tools.add(tool("app_update", "Sweet Home 3D: update",
        "Installs a newer release of Sweet Home 3D beside the current one and restarts in it: downloads it from the "
        + "releases of " + AppReleases.REPOSITORY + ", checks its signature and its SHA-256 digest, unpacks it, saves the "
        + "homes, quits, starts the new version with the same homes and permissions, and checks that its server answers. "
        + "If the new version doesn't come up, the previous one is started again and the answer says why. The answer "
        + "tells each step. Only when the user asks for an update.", updateProperties));
    Map<String, Object> rollbackProperties = new LinkedHashMap<String, Object>();
    rollbackProperties.put("unsaved", unsaved);
    tools.add(tool("app_rollback", "Sweet Home 3D: roll back",
        "Switches back to the version installed before the last update and restarts Sweet Home 3D in it.", rollbackProperties));
    Map<String, Object> quitProperties = new LinkedHashMap<String, Object>();
    quitProperties.put("unsaved", unsaved);
    tools.add(tool("app_quit", "Sweet Home 3D: quit",
        "Saves the homes as \"unsaved\" tells and quits Sweet Home 3D. app_launch starts it again.", quitProperties));
    return tools;
  }

  /**
   * Runs a tool of the supervisor and returns its result, as a <code>tools/call</code> answer gives it.
   */
  public Map<String, Object> callTool(String name, Map<String, Object> arguments) {
    String text;
    boolean error = false;
    try {
      text = call(name, arguments != null ? arguments : new LinkedHashMap<String, Object>());
    } catch (SupervisorException ex) {
      text = ex.getMessage();
      error = true;
    } catch (IOException ex) {
      text = "Couldn't run " + name + ": " + ex.getMessage();
      error = true;
    } catch (RuntimeException ex) {
      text = "Couldn't run " + name + ": " + ex;
      error = true;
    }
    Map<String, Object> content = new LinkedHashMap<String, Object>();
    content.put("type", "text");
    content.put("text", text);
    Map<String, Object> result = new LinkedHashMap<String, Object>();
    result.put("content", new ArrayList<Object>(Arrays.asList(content)));
    result.put("isError", Boolean.valueOf(error));
    return result;
  }

  String call(String name, Map<String, Object> arguments) throws SupervisorException, IOException {
    for (String key : arguments.keySet()) {
      if (!Arrays.asList("homes", "unsaved", "version", "restart").contains(key)) {
        throw new SupervisorException("The tool " + name + " has no argument \"" + key + "\".");
      }
    }
    if ("app_status".equals(name)) {
      return getStatus();
    }
    if (!AppSession.isUpdateAllowed(this.folder)) {
      throw new SupervisorException("Not allowed: the user didn't tick \"Allow Claude to update and restart Sweet Home 3D\" "
          + "in Sweet Home 3D (Tools > Claude MCP server...). Ask them to tick it; app_status works without it.");
    }
    String unsaved = arguments.get("unsaved") != null ? arguments.get("unsaved").toString().trim().toLowerCase(Locale.ENGLISH)
        : "save_version";
    if (!Arrays.asList("save_version", "save", "refuse").contains(unsaved)) {
      throw new SupervisorException("\"unsaved\" is save_version, save or refuse.");
    }
    String result;
    if ("app_launch".equals(name)) {
      result = launch(getStrings(arguments.get("homes")));
    } else if ("app_quit".equals(name)) {
      result = quit(unsaved);
    } else if ("app_restart".equals(name)) {
      String version = arguments.get("version") != null ? arguments.get("version").toString().trim() : null;
      result = restart(unsaved, version, "before restart", "restart");
    } else if ("app_update".equals(name)) {
      result = update(arguments.get("version") != null ? arguments.get("version").toString().trim() : "latest",
          !Boolean.FALSE.equals(arguments.get("restart")), unsaved);
    } else if ("app_rollback".equals(name)) {
      result = rollback(unsaved);
    } else {
      throw new SupervisorException("Unknown tool: " + name);
    }
    return result;
  }

  private static List<String> getStrings(Object value) throws SupervisorException {
    List<String> strings = new ArrayList<String>();
    if (value instanceof List) {
      for (Object item : (List<?>)value) {
        if (!(item instanceof String) || !new File((String)item).isAbsolute() || !new File((String)item).isFile()
            || !((String)item).toLowerCase(Locale.ENGLISH).endsWith(".sh3d")) {
          throw new SupervisorException("\"homes\" holds absolute paths of .sh3d files that exist; not " + item + ".");
        }
        strings.add((String)item);
      }
    } else if (value != null) {
      throw new SupervisorException("\"homes\" is an array of absolute paths of .sh3d files.");
    }
    return strings;
  }

  // ---- The installed versions ----

  private File getVersionsFolder() {
    return new File(this.installRoot, VERSIONS_FOLDER);
  }

  private File getAppFolder() {
    return new File(this.installRoot, APP_FOLDER);
  }

  /**
   * Returns the version that the folder <code>app</code> holds, or <code>null</code> if it holds none.
   */
  String getAppVersion() {
    String version = readVersionFile(APP_FILE);
    return version != null && getLauncher(getAppFolder()) != null ? version : null;
  }

  /**
   * Returns the folder where a version is: <code>app</code> for the one launched last, its folder
   * among the versions otherwise.
   */
  File getVersionFolder(String version) {
    return version.equals(getAppVersion()) ? getAppFolder() : new File(getVersionsFolder(), version);
  }

  /**
   * Puts a version in the folder <code>app</code>, the version that was there going back among the
   * others: the program that is launched keeps its path, so what the system allowed it once (as
   * writing in the folders protected by Windows) stays allowed after an update.
   * Sweet Home 3D mustn't run.
   */
  private void activate(String version) throws SupervisorException {
    String appVersion = getAppVersion();
    if (this.installRoot == null || version == null || version.equals(appVersion)) {
      return;
    }
    File appFolder = getAppFolder();
    File versionFolder = new File(getVersionsFolder(), version);
    if (getLauncher(versionFolder) == null) {
      throw new SupervisorException("The version " + version + " isn't installed in " + getVersionsFolder() + ".");
    }
    boolean firstTime = !appFolder.exists();
    if (!firstTime) {
      if (appVersion != null) {
        File keptFolder = new File(getVersionsFolder(), appVersion);
        deleteTree(keptFolder);
        if (!move(appFolder, keptFolder)) {
          throw new SupervisorException("The folder " + appFolder + " couldn't be renamed: a program or a window uses a file of it.");
        }
      } else {
        deleteTree(appFolder);
        if (appFolder.exists()) {
          throw new SupervisorException("The folder " + appFolder + " couldn't be emptied: a program or a window uses a file of it.");
        }
      }
      new File(this.installRoot, APP_FILE).delete();
    }
    if (!move(versionFolder, appFolder)) {
      throw new SupervisorException("The version " + version + " couldn't be moved to " + appFolder
          + ": a program or a window uses a file of " + versionFolder + ".");
    }
    try {
      AppSession.writeText(new File(this.installRoot, APP_FILE), version);
      writeLaunchScripts(this.installRoot);
    } catch (IOException ex) {
      throw new SupervisorException("The version " + version + " was moved to " + appFolder + ", but " + ex.getMessage() + ".");
    }
    if (firstTime) {
      File launcher = getLauncher(appFolder);
      this.activationNote = "Sweet Home 3D now runs from " + SavingAccess.getRealFile(launcher != null ? launcher : appFolder)
          + ", a path that stays the same at each update"
          + (OperatingSystem.isWindows() ? ": if Windows \"Controlled folder access\" is on, the user allows that program one "
              + "last time, and the updates that follow need nothing" : "");
    }
  }

  /**
   * Renames a folder, trying again for a while: the files of a program that just quit may still be in use.
   */
  private boolean move(File folder, File target) {
    target.getParentFile().mkdirs();
    long end = System.currentTimeMillis() + this.moveTimeout;
    while (true) {
      if (folder.renameTo(target)) {
        return true;
      } else if (System.currentTimeMillis() >= end) {
        return false;
      }
      sleep(500);
    }
  }

  private String readVersionFile(String name) {
    if (this.installRoot == null) {
      return null;
    }
    try {
      String version = AppSession.readText(new File(this.installRoot, name)).trim();
      return AppReleases.isVersion(version) ? version : null;
    } catch (IOException ex) {
      return null;
    }
  }

  /**
   * Returns the version that is launched, or <code>null</code> if the application wasn't installed for updates.
   */
  public String getCurrentVersion() {
    return readVersionFile(CURRENT_FILE);
  }

  public String getPreviousVersion() {
    return readVersionFile(PREVIOUS_FILE);
  }

  /**
   * Returns the versions installed, the oldest first.
   */
  public List<String> getInstalledVersions() {
    List<String> versions = new ArrayList<String>();
    File [] folders = this.installRoot != null ? getVersionsFolder().listFiles() : null;
    if (folders != null) {
      for (File versionFolder : folders) {
        if (versionFolder.isDirectory() && AppReleases.isVersion(versionFolder.getName())
            && getLauncher(versionFolder) != null) {
          versions.add(versionFolder.getName());
        }
      }
    }
    String appVersion = this.installRoot != null ? getAppVersion() : null;
    if (appVersion != null && !versions.contains(appVersion)) {
      versions.add(appVersion);
    }
    java.util.Collections.sort(versions, new java.util.Comparator<String>() {
        public int compare(String version1, String version2) {
          return AppReleases.compareVersions(version1, version2);
        }
      });
    return versions;
  }

  /**
   * Returns the file that launches the version unpacked in a folder: the launcher of a packaged
   * application, or its JAR file, or <code>null</code> if the folder holds none.
   */
  static File getLauncher(File versionFolder) {
    File [] candidates = {
        new File(versionFolder, "Sweet Home 3D.exe"),
        new File(versionFolder, "bin" + File.separator + "Sweet Home 3D"),
        new File(versionFolder, "Sweet Home 3D.app/Contents/MacOS/Sweet Home 3D")};
    for (int i = 0; i < candidates.length; i++) {
      if (candidates [i].isFile() && (i == 0) == OperatingSystem.isWindows()) {
        return candidates [i];
      }
    }
    return getJar(versionFolder);
  }

  private static File getJar(File versionFolder) {
    File [] files = versionFolder.listFiles();
    if (files != null) {
      for (File file : files) {
        if (file.isFile() && file.getName().matches("SweetHome3D-[A-Za-z0-9.\\-]+\\.jar")) {
          return file;
        }
      }
    }
    return null;
  }

  /**
   * Returns the name of the file of a release for this computer, as the versions installed are:
   * the JAR file when the current version is one, the archive of this operating system otherwise.
   */
  String getAssetName(String version) {
    String current = getCurrentVersion();
    File currentFolder = current != null ? getVersionFolder(current) : null;
    if (currentFolder != null && getLauncher(currentFolder) != null
        && getLauncher(currentFolder).getName().endsWith(".jar")) {
      return "SweetHome3D-" + version + ".jar";
    }
    return "SweetHome3D-" + version + (OperatingSystem.isWindows() ? "-windows-x64.zip"
        : OperatingSystem.isMacOSX() ? "-macos-x64.tar.gz" : "-linux-x64.tar.gz");
  }

  /**
   * Returns the command that launches a version, without the options of a session.
   */
  private List<String> getCommand(String version) throws SupervisorException {
    List<String> command = new ArrayList<String>();
    if (version != null && this.installRoot != null) {
      File launcher = getLauncher(getVersionFolder(version));
      if (launcher == null) {
        throw new SupervisorException("The version " + version + " isn't installed in " + getVersionsFolder() + ".");
      }
      if (launcher.getName().endsWith(".jar")) {
        command.add(getJava());
        command.addAll(getJavaOptions());
        command.add("-jar");
      }
      command.add(launcher.getAbsolutePath());
      return command;
    }
    // Not installed for updates: launched as it was last
    Map<String, Object> lastLaunch = AppSession.readLastLaunch(this.folder);
    if (lastLaunch != null && lastLaunch.get("command") instanceof List) {
      for (Object argument : (List<?>)lastLaunch.get("command")) {
        command.add(String.valueOf(argument));
      }
    }
    if (command.isEmpty() || !new File(command.get(0)).isFile()) {
      throw new SupervisorException("Sweet Home 3D can't be launched from here: it wasn't started once with this version "
          + "yet, or its folder moved. The user starts it once by hand, or installs it for automatic updates "
          + "(Tools > Claude MCP server... > Install for automatic updates...).");
    }
    return command;
  }

  /**
   * Returns the Java program that runs a version made of a JAR file: the one that ran the
   * application last, which may not be the one that runs this program, or the latter.
   */
  private String getJava() {
    Map<String, Object> lastLaunch = AppSession.readLastLaunch(this.folder);
    if (this.javaOptions == null && lastLaunch != null && lastLaunch.get("command") instanceof List
        && !((List<?>)lastLaunch.get("command")).isEmpty()) {
      File java = new File(String.valueOf(((List<?>)lastLaunch.get("command")).get(0)));
      if (java.isFile() && java.getName().toLowerCase(Locale.ENGLISH).startsWith("java")) {
        return java.getAbsolutePath();
      }
    }
    return new File(new File(System.getProperty("java.home"), "bin"),
        OperatingSystem.isWindows() ? "javaw.exe" : "java").getAbsolutePath();
  }

  /**
   * Returns the options of Java for a version made of a JAR file: the ones given to this object,
   * or the ones the application was launched with last.
   */
  private List<String> getJavaOptions() {
    if (this.javaOptions != null) {
      return this.javaOptions;
    }
    List<String> options = new ArrayList<String>();
    Map<String, Object> lastLaunch = AppSession.readLastLaunch(this.folder);
    if (lastLaunch != null && lastLaunch.get("command") instanceof List) {
      List<?> command = (List<?>)lastLaunch.get("command");
      for (int i = 1; i < command.size(); i++) {
        String argument = String.valueOf(command.get(i));
        if (argument.equals("-jar") || argument.equals("-cp") || argument.equals("-classpath")) {
          break;
        }
        options.add(argument);
      }
    }
    return options;
  }

  // ---- The application that runs ----

  private long getRunningPid() {
    Map<String, Object> running = AppSession.readRunning(this.folder);
    long pid = running != null && running.get("pid") instanceof Number ? ((Number)running.get("pid")).longValue() : -1;
    return AppSession.isProcessAlive(pid) ? pid : -1;
  }

  private String getRunningVersion() {
    Map<String, Object> running = AppSession.readRunning(this.folder);
    return running != null && getRunningPid() > 0 && running.get("version") != null ? running.get("version").toString() : null;
  }

  /**
   * Sends a request to the server of the application and returns its result, or <code>null</code>
   * if no server answers.
   */
  @SuppressWarnings("unchecked")
  Map<String, Object> request(String method, Map<String, Object> params) {
    String token = HomeMCPServer.readToken(this.folder);
    int port = HomeMCPServer.readPort(this.folder);
    if (token == null || port <= 0) {
      return null;
    }
    Map<String, Object> message = new LinkedHashMap<String, Object>();
    message.put("jsonrpc", "2.0");
    message.put("id", "sweethome3d-supervisor");
    message.put("method", method);
    if (params != null) {
      message.put("params", params);
    }
    try {
      HttpURLConnection connection = (HttpURLConnection)new URL("http://127.0.0.1:" + port + HomeMCPServer.ENDPOINT_PATH).openConnection();
      connection.setConnectTimeout(3000);
      connection.setReadTimeout(5 * 60 * 1000);
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setRequestProperty("Authorization", "Bearer " + token);
      connection.setRequestProperty("Content-Type", "application/json");
      connection.setRequestProperty("Accept", "application/json, text/event-stream");
      OutputStream body = connection.getOutputStream();
      try {
        body.write(JSONParser.toJSON(message).getBytes("UTF-8"));
      } finally {
        body.close();
      }
      if (connection.getResponseCode() != 200) {
        return null;
      }
      InputStream in = connection.getInputStream();
      try {
        Object parsed = JSONParser.parse(new String(AppSession.readFully(in), "UTF-8"));
        if (parsed instanceof Map && ((Map<?, ?>)parsed).get("result") instanceof Map) {
          return (Map<String, Object>)((Map<?, ?>)parsed).get("result");
        }
      } finally {
        in.close();
      }
    } catch (IOException ex) {
      // No server listens
    } catch (RuntimeException ex) {
      // Not an answer to read
    }
    return null;
  }

  /**
   * Returns the version of the server that answers, or <code>null</code>.
   */
  private String getServerVersion() {
    Map<String, Object> result = request("initialize", new LinkedHashMap<String, Object>());
    if (result != null && result.get("serverInfo") instanceof Map) {
      Object version = ((Map<?, ?>)result.get("serverInfo")).get("version");
      return version != null ? version.toString() : "";
    }
    return null;
  }

  /**
   * Returns the text that a tool of the server of the application answers, or <code>null</code>.
   */
  private String callServerTool(String name) {
    Map<String, Object> params = new LinkedHashMap<String, Object>();
    params.put("name", name);
    params.put("arguments", new LinkedHashMap<String, Object>());
    Map<String, Object> result = request("tools/call", params);
    if (result != null && result.get("content") instanceof List && !((List<?>)result.get("content")).isEmpty()
        && ((List<?>)result.get("content")).get(0) instanceof Map) {
      Object text = ((Map<?, ?>)((List<?>)result.get("content")).get(0)).get("text");
      return text != null ? text.toString() : null;
    }
    return null;
  }

  // ---- app_status ----

  private String getStatus() {
    StringBuilder text = new StringBuilder();
    long pid = getRunningPid();
    String serverVersion = getServerVersion();
    if (pid > 0) {
      Map<String, Object> running = AppSession.readRunning(this.folder);
      text.append("Sweet Home 3D runs: version ").append(running.get("version")).append(", process ").append(pid)
          .append(Boolean.TRUE.equals(running.get("background")) ? ", in the background (it keeps running without window)" : "")
          .append(".\n");
    } else {
      text.append(serverVersion != null ? "Sweet Home 3D runs.\n" : "Sweet Home 3D isn't running: app_launch starts it.\n");
    }
    if (serverVersion != null) {
      text.append("Its server answers (version ").append(serverVersion).append(").\n");
      String homes = callServerTool("list_homes");
      if (homes != null) {
        text.append(homes).append("\n");
      }
    } else if (pid > 0) {
      text.append("Its server doesn't answer: no home is open, or the server of the open home is stopped. "
          + "app_launch with \"homes\" opens homes with their server.\n");
    }
    if (this.installRoot != null && getCurrentVersion() != null) {
      File realRoot = SavingAccess.getRealFile(this.installRoot);
      text.append("Installed for updates in ").append(realRoot).append(": versions ").append(getInstalledVersions())
          .append(", current ").append(getCurrentVersion())
          .append(getPreviousVersion() != null ? ", previous " + getPreviousVersion() + " (app_rollback)" : "").append(".\n");
      File launcher = getLauncher(getVersionFolder(getCurrentVersion()));
      if (launcher != null) {
        text.append("Its program is ").append(SavingAccess.getRealFile(launcher))
            .append(getCurrentVersion().equals(getAppVersion())
                ? ": the same path for every version, so what the system allowed it once stays allowed after an update.\n"
                : ": the next app_restart or app_update moves this version to " + new File(realRoot, APP_FOLDER)
                  + ", a path that stays the same at each update.\n");
      }
      if (!realRoot.equals(this.installRoot)) {
        text.append("This program sees that folder as ").append(this.installRoot).append(".\n");
      }
      // The program that answers, which updates don't replace
      String ownVersion = System.getProperty("com.eteks.sweethome3d.applicationVersion");
      String renewedVersion = readVersionFile(SUPERVISOR_FILE);
      if (ownVersion != null && AppReleases.isVersion(ownVersion)) {
        text.append("The program that answers here, which the client launched, is the one of the version ").append(ownVersion);
        if (renewedVersion != null && AppReleases.compareVersions(renewedVersion, ownVersion) > 0) {
          text.append(". It was renewed to ").append(renewedVersion).append(" since: quit and start the client again "
              + "(Claude Desktop, or the terminal of Claude Code) to run the new one.\n");
        } else if (AppReleases.compareVersions(getCurrentVersion(), ownVersion) > 0) {
          text.append(", older than the current version ").append(getCurrentVersion())
              .append(": Sweet Home 3D renews it when it starts (app_restart starts it).\n");
        } else {
          text.append(".\n");
        }
      }
      if (SavingAccess.isInPackageFolder(realRoot)) {
        text.append("That folder belongs to an application installed as a package (it was installed from a Sweet Home 3D "
            + "started by that application): it's deleted if that application is uninstalled or reset. The user moves the "
            + "installation out of it with Tools > Claude MCP server... > Install again for automatic updates... in Sweet Home 3D.\n");
      }
    } else {
      text.append("Not installed for updates: app_update and app_rollback need the user to choose once "
          + "Tools > Claude MCP server... > Install for automatic updates... in Sweet Home 3D. "
          + "app_launch, app_restart and app_quit work without it.\n");
    }
    boolean allowed = AppSession.isUpdateAllowed(this.folder);
    text.append(allowed ? "The user allowed Claude to update and restart Sweet Home 3D.\n"
        : "The user didn't allow Claude to update and restart Sweet Home 3D (Tools > Claude MCP server...): "
          + "the other app_ tools refuse until they tick that box.\n");
    if (this.keys.isEmpty()) {
      text.append("This build holds no key to check releases: app_update refuses.\n");
    }
    try {
      String latest = getLatestVersion();
      String reference = getCurrentVersion() != null ? getCurrentVersion() : getRunningVersion();
      text.append("Latest release: ").append(latest != null ? latest : "none found")
          .append(latest != null && reference != null && AppReleases.isVersion(reference)
              ? (AppReleases.compareVersions(latest, reference) > 0 ? ", newer than " + reference + " (app_update installs it)"
                  : ", not newer than " + reference) : "").append(".\n");
    } catch (IOException ex) {
      text.append("The latest release couldn't be read (").append(ex.getMessage()).append(").\n");
    }
    List<String> log = readLog(5);
    if (!log.isEmpty()) {
      text.append("Last actions:\n");
      for (String line : log) {
        text.append("  ").append(line).append("\n");
      }
    }
    return text.toString().trim();
  }

  private String getLatestVersion() throws IOException {
    String latest = null;
    for (AppReleases.Release release : this.source.list()) {
      if (!release.prerelease && (latest == null || AppReleases.compareVersions(release.version, latest) > 0)) {
        latest = release.version;
      }
    }
    return latest;
  }

  // ---- The log of what was done ----

  private void log(String action, String detail, String result) {
    appendLog(this.folder, action, detail, result);
  }

  private static void appendLog(File folder, String action, String detail, String result) {
    if (folder == null) {
      return;
    }
    String line = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ").format(new Date()) + "\t" + action + "\t" + detail + "\t"
        + result.replace('\n', ' ').replace('\t', ' ') + "\n";
    try {
      OutputStream out = new FileOutputStream(new File(folder, LOG_FILE), true);
      try {
        out.write(line.getBytes("UTF-8"));
      } finally {
        out.close();
      }
    } catch (IOException ex) {
      // Not recorded
    }
  }

  private List<String> readLog(int count) {
    List<String> lines = new ArrayList<String>();
    try {
      String [] all = AppSession.readText(new File(this.folder, LOG_FILE)).split("\n");
      for (int i = Math.max(0, all.length - count); i < all.length; i++) {
        if (all [i].trim().length() > 0) {
          lines.add(all [i].trim().replace('\t', ' '));
        }
      }
    } catch (IOException ex) {
      // Nothing was done yet
    }
    return lines;
  }

  /**
   * Refuses a restart when {@value #MAX_RESTARTS} were made in the last 10 minutes: a client that
   * restarts the application in a loop is stopped.
   */
  private void checkRestartRate() throws SupervisorException {
    int restarts = 0;
    SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ");
    try {
      for (String line : AppSession.readText(new File(this.folder, LOG_FILE)).split("\n")) {
        String [] fields = line.split("\t");
        if (fields.length >= 2 && Arrays.asList("restart", "update", "rollback").contains(fields [1])) {
          try {
            if (System.currentTimeMillis() - format.parse(fields [0]).getTime() < RESTARTS_PERIOD) {
              restarts++;
            }
          } catch (java.text.ParseException ex) {
            // Not a line of the log
          }
        }
      }
    } catch (IOException ex) {
      // Nothing was done yet
    }
    if (restarts >= MAX_RESTARTS) {
      throw new SupervisorException("Sweet Home 3D was restarted " + restarts + " times in the last 10 minutes: "
          + "no other restart is made for now. Tell the user what you are trying to do.");
    }
  }

  // ---- Quitting ----

  /**
   * What the application told about its homes before it quit.
   */
  private static final class Prepared {
    List<Object> homes = new ArrayList<Object>();
    List<Object> saved = new ArrayList<Object>();
  }

  /**
   * Saves the homes of the application that runs as <code>unsaved</code> tells, and returns them.
   * @throws SupervisorException if a home has changes that can't be saved: nothing was saved
   */
  private Prepared prepare(String unsaved, String label) throws SupervisorException {
    Prepared prepared = new Prepared();
    Map<String, Object> params = new LinkedHashMap<String, Object>();
    params.put("unsaved", unsaved);
    params.put("label", label);
    Map<String, Object> answer = request(HomeMCPHandler.PREPARE_SHUTDOWN_METHOD, params);
    if (answer == null) {
      // No window, or no server for the homes that are open: the application tells itself if it can't quit
      return prepared;
    }
    if (!Boolean.TRUE.equals(answer.get("ok"))) {
      throw new SupervisorException("Nothing was done, and nothing was saved: "
          + (answer.get("blocking") instanceof List ? join((List<?>)answer.get("blocking")) : "the homes can't be saved")
          + ". With \"unsaved\":\"refuse\" nothing is ever saved; save_version and save need \"Allow saving\".");
    }
    if (answer.get("homes") instanceof List) {
      prepared.homes = new ArrayList<Object>((List<?>)answer.get("homes"));
    }
    if (answer.get("saved") instanceof List) {
      prepared.saved = new ArrayList<Object>((List<?>)answer.get("saved"));
    }
    Map<String, Object> lastHomes = new LinkedHashMap<String, Object>();
    lastHomes.put("homes", prepared.homes);
    try {
      AppSession.writeText(new File(this.folder, LAST_HOMES_FILE), JSONParser.toJSON(lastHomes));
    } catch (IOException ex) {
      // app_launch will open no home by itself
    }
    return prepared;
  }

  private static String join(List<?> items) {
    StringBuilder text = new StringBuilder();
    for (Object item : items) {
      text.append(text.length() > 0 ? "; " : "").append(item);
    }
    return text.toString();
  }

  /**
   * Asks the application to quit and waits until its process ends.
   */
  private void quitProcess(long pid) throws SupervisorException, IOException {
    long time = AppSession.sendRequest(this.folder, "quit", null);
    long end = System.currentTimeMillis() + this.quitTimeout;
    while (System.currentTimeMillis() < end) {
      if (!AppSession.isProcessAlive(pid)) {
        return;
      }
      String response = AppSession.getResponse(this.folder, time);
      if (response != null && response.length() > 0) {
        throw new SupervisorException("Sweet Home 3D didn't quit. " + response + ".");
      }
      sleep(300);
    }
    throw new SupervisorException("Sweet Home 3D didn't quit within " + (this.quitTimeout / 1000)
        + " s (a window may be waiting for an answer of the user). It was not stopped by force: nothing was lost.");
  }

  private static void sleep(long delay) {
    try {
      Thread.sleep(delay);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }

  private String quit(String unsaved) throws SupervisorException, IOException {
    long pid = getRunningPid();
    if (pid <= 0) {
      return "Sweet Home 3D isn't running.";
    }
    Prepared prepared = prepare(unsaved, "before quit");
    quitProcess(pid);
    log("quit", String.valueOf(getCurrentVersion()), "done");
    return (prepared.saved.isEmpty() ? "" : "Saved " + join(prepared.saved) + ". ")
        + "Sweet Home 3D quit. app_launch starts it again with the same homes.";
  }

  // ---- Launching ----

  /**
   * Writes the file that tells a launched application the homes to open, and returns it.
   * @param permissions <code>true</code> to give each home the permissions it had
   */
  private File sessionFile;

  /**
   * Deletes the file of the session of an application that didn't start: it gives permissions.
   */
  private void deleteSession() {
    if (this.sessionFile != null) {
      this.sessionFile.delete();
      this.sessionFile = null;
    }
  }

  private File writeSession(List<Object> homes, boolean permissions) throws IOException {
    byte [] bytes = new byte [12];
    new SecureRandom().nextBytes(bytes);
    StringBuilder name = new StringBuilder("restore-session-");
    for (byte b : bytes) {
      name.append(String.format("%02x", Integer.valueOf(b & 0xFF)));
    }
    List<Object> items = new ArrayList<Object>();
    for (Object home : homes) {
      if (home instanceof Map && ((Map<?, ?>)home).get("path") instanceof String) {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("path", ((Map<?, ?>)home).get("path"));
        if (permissions && Boolean.TRUE.equals(((Map<?, ?>)home).get("served"))) {
          item.put("served", Boolean.TRUE);
          for (String key : new String [] {"editing", "saving", "webAccess"}) {
            item.put(key, Boolean.valueOf(Boolean.TRUE.equals(((Map<?, ?>)home).get(key))));
          }
        }
        items.add(item);
      }
    }
    Map<String, Object> session = new LinkedHashMap<String, Object>();
    session.put("homes", items);
    File file = new File(this.folder, name + ".json");
    AppSession.writeText(file, JSONParser.toJSON(session));
    this.sessionFile = file;
    return file;
  }

  /**
   * Starts a version of the application in the background, apart from this program, with the
   * homes of a session.
   */
  private Process start(String version, List<Object> homes, boolean permissions) throws SupervisorException, IOException {
    activate(version);
    List<String> command = new ArrayList<String>(getCommand(version));
    command.add(AppSession.BACKGROUND_OPTION);
    command.add(AppSession.AUTO_START_OPTION);
    if (!homes.isEmpty()) {
      command.add(AppSession.RESTORE_SESSION_OPTION);
      command.add(writeSession(homes, permissions).getAbsolutePath());
    }
    if (!OperatingSystem.isWindows() && new File("/usr/bin/setsid").canExecute()) {
      // Out of the group of processes of the client, which may be stopped with it
      command.add(0, "/usr/bin/setsid");
    }
    ProcessBuilder builder = new ProcessBuilder(command);
    File log = new File(this.folder, "app-launch.log");
    builder.redirectErrorStream(true);
    builder.redirectOutput(ProcessBuilder.Redirect.to(log));
    builder.redirectInput(ProcessBuilder.Redirect.from(new File(OperatingSystem.isWindows() ? "NUL" : "/dev/null")));
    File launcher = new File(command.get(command.size() > 1 && command.get(0).endsWith("setsid") ? 1 : 0));
    if (launcher.getParentFile() != null && !launcher.getName().startsWith("java")) {
      builder.directory(launcher.getParentFile());
    }
    try {
      return builder.start();
    } catch (IOException ex) {
      throw new SupervisorException("Sweet Home 3D couldn't be started (" + ex.getMessage() + ").");
    }
  }

  /**
   * Waits until the application that was started runs, and its server answers when homes were opened.
   * @param version the version expected, or <code>null</code> for any
   * @return <code>null</code> if it came up, why it didn't otherwise
   */
  private String waitUntilUp(Process process, String version, List<Object> homes, long previousPid) {
    long end = System.currentTimeMillis() + this.startTimeout;
    String state = "its process didn't record itself";
    while (System.currentTimeMillis() < end) {
      long pid = getRunningPid();
      if (pid > 0 && pid != previousPid) {
        String runningVersion = getRunningVersion();
        if (version != null && runningVersion != null && !version.equals(runningVersion)) {
          return "the version " + runningVersion + " started, not " + version;
        }
        if (homes.isEmpty()) {
          return null;
        }
        String serverVersion = getServerVersion();
        if (serverVersion == null) {
          state = "its process runs but its server doesn't answer";
        } else if (version != null && serverVersion.length() > 0 && !version.equals(serverVersion)) {
          state = "a server of the version " + serverVersion + " answers, not " + version;
        } else {
          // The homes asked are open, and the tools are listed
          Map<String, Object> tools = request("tools/list", null);
          String openHomes = callServerTool("list_homes");
          if (tools == null || !(tools.get("tools") instanceof List) || ((List<?>)tools.get("tools")).isEmpty()) {
            state = "its server lists no tools";
          } else if (openHomes == null) {
            state = "its server doesn't list the open homes";
          } else {
            String missing = null;
            for (Object home : homes) {
              Object path = home instanceof Map ? ((Map<?, ?>)home).get("path") : null;
              if (path instanceof String && !openHomes.contains((String)path)) {
                missing = (String)path;
              }
            }
            if (missing == null) {
              return null;
            }
            state = missing + " isn't open yet";
          }
        }
      } else if (process != null && !isAlive(process) && !isSingleInstanceHandOver(process)) {
        return "its process ended at once (see " + new File(this.folder, "app-launch.log") + ")";
      }
      sleep(500);
    }
    return state + " after " + (this.startTimeout / 1000) + " s";
  }

  private static boolean isAlive(Process process) {
    try {
      process.exitValue();
      return false;
    } catch (IllegalThreadStateException ex) {
      return true;
    }
  }

  /**
   * Returns <code>true</code> if a process ended without error: it may have handed its
   * arguments over to an application that was running already.
   */
  private static boolean isSingleInstanceHandOver(Process process) {
    try {
      return process.exitValue() == 0;
    } catch (IllegalThreadStateException ex) {
      return false;
    }
  }

  @SuppressWarnings("unchecked")
  private List<Object> getLastHomes() {
    try {
      Object parsed = JSONParser.parse(AppSession.readText(new File(this.folder, LAST_HOMES_FILE)));
      if (parsed instanceof Map && ((Map<?, ?>)parsed).get("homes") instanceof List) {
        List<Object> homes = new ArrayList<Object>();
        for (Object home : (List<Object>)((Map<?, ?>)parsed).get("homes")) {
          if (home instanceof Map && ((Map<?, ?>)home).get("path") instanceof String
              && new File((String)((Map<?, ?>)home).get("path")).isFile()) {
            homes.add(home);
          }
        }
        return homes;
      }
    } catch (IOException ex) {
      // No home was open
    } catch (RuntimeException ex) {
      // A file that can't be read
    }
    return new ArrayList<Object>();
  }

  private static List<Object> toHomes(List<String> paths) {
    List<Object> homes = new ArrayList<Object>();
    for (String path : paths) {
      Map<String, Object> home = new LinkedHashMap<String, Object>();
      home.put("path", path);
      homes.add(home);
    }
    return homes;
  }

  private String launch(List<String> paths) throws SupervisorException, IOException {
    long pid = getRunningPid();
    if (pid > 0) {
      if (paths.isEmpty()) {
        return "Sweet Home 3D runs already (process " + pid + ")"
            + (getServerVersion() != null ? " and its server answers." : ": give \"homes\" to open homes with their server.");
      }
      // The application that runs opens the homes itself
      long time = AppSession.sendRequest(this.folder, "open", paths);
      long end = System.currentTimeMillis() + this.startTimeout;
      String response = null;
      while (System.currentTimeMillis() < end && (response = AppSession.getResponse(this.folder, time)) == null) {
        sleep(300);
      }
      if (response == null) {
        throw new SupervisorException("Sweet Home 3D runs but didn't answer the request to open homes within "
            + (this.startTimeout / 1000) + " s.");
      } else if (response.length() > 0) {
        throw new SupervisorException("Sweet Home 3D didn't open the homes. " + response + ".");
      }
      String state = waitUntilUp(null, null, toHomes(paths), -1);
      if (state != null) {
        throw new SupervisorException("Sweet Home 3D was asked to open the homes, but " + state + ".");
      }
      return "Sweet Home 3D was running: opened " + paths + ", and its server answers. Call list_homes and switch_home, then get_home.";
    }
    List<Object> homes = paths.isEmpty() ? getLastHomes() : toHomes(paths);
    String version = getCurrentVersion();
    Process process = start(version, homes, false);
    String state = waitUntilUp(process, version, homes, -1);
    if (state != null) {
      deleteSession();
      log("launch", String.valueOf(version), "failed: " + state);
      throw new SupervisorException("Sweet Home 3D was started, but " + state + ".");
    }
    log("launch", String.valueOf(version), "done");
    return "Started Sweet Home 3D" + (version != null ? " " + version : "") + " in the background"
        + (homes.isEmpty() ? " without window: no home was open when it was last quit by this server. Give \"homes\" to open some."
            : ", opened " + describePaths(homes) + ", and its server answers. The permissions are the ones of a start by "
              + "hand: the user ticks \"Allow saving\" if needed. Call get_home.") + describeSavingAccess();
  }

  /**
   * Returns what to tell after a start: where the program runs from now if it changed, and the folders of
   * the open homes where the application can't write, with the program that the system should allow.
   */
  private String describeSavingAccess() {
    StringBuilder text = new StringBuilder();
    if (this.activationNote != null) {
      text.append(' ').append(this.activationNote).append('.');
      this.activationNote = null;
    }
    Map<String, Object> result = request(HomeMCPHandler.CHECK_SAVING_METHOD, new LinkedHashMap<String, Object>());
    if (result != null && result.get("blocked") instanceof List) {
      for (Object blocked : (List<?>)result.get("blocked")) {
        text.append(" Saving is blocked: ").append(blocked).append('.');
      }
    }
    return text.toString();
  }

  private static String describePaths(List<Object> homes) {
    List<String> paths = new ArrayList<String>();
    for (Object home : homes) {
      if (home instanceof Map && ((Map<?, ?>)home).get("path") != null) {
        paths.add(((Map<?, ?>)home).get("path").toString());
      }
    }
    return paths.toString();
  }

  // ---- Restarting ----

  private void setCurrentVersion(String version, String previous) throws IOException {
    if (previous != null) {
      AppSession.writeText(new File(this.installRoot, PREVIOUS_FILE), previous);
    }
    AppSession.writeText(new File(this.installRoot, CURRENT_FILE), version);
  }

  /**
   * Quits the application and starts it again, in another installed version if one is given.
   * If the application that is started doesn't come up, the one that ran is started again.
   * @param action what the log calls this restart
   */
  private String restart(String unsaved, String version, String label, String action) throws SupervisorException, IOException {
    checkRestartRate();
    String current = getCurrentVersion();
    if (version != null) {
      if (this.installRoot == null || current == null) {
        throw new SupervisorException("\"version\" needs Sweet Home 3D installed for updates (see app_status).");
      } else if (!getInstalledVersions().contains(version)) {
        throw new SupervisorException("The version " + version + " isn't installed. Installed: " + getInstalledVersions()
            + ". app_update installs a release.");
      }
    }
    String target = version != null ? version : current;
    // What launches the versions is checked before anything is quit
    getCommand(target);
    if (current != null) {
      getCommand(current);
    }
    StringBuilder steps = new StringBuilder();
    long pid = getRunningPid();
    List<Object> homes;
    boolean permissions = true;
    if (pid > 0) {
      Prepared prepared = prepare(unsaved, label);
      homes = prepared.homes;
      if (!prepared.saved.isEmpty()) {
        steps.append("saved ").append(join(prepared.saved)).append(", ");
      }
      quitProcess(pid);
      steps.append("quit ").append(getRunningVersionLabel(current)).append(", ");
    } else {
      homes = getLastHomes();
      permissions = false;
      steps.append("Sweet Home 3D wasn't running, ");
    }
    boolean switched = target != null && !target.equals(current);
    if (switched) {
      setCurrentVersion(target, current);
    }
    Process process = null;
    String state;
    try {
      process = start(target, homes, permissions);
      state = waitUntilUp(process, target, homes, pid);
    } catch (SupervisorException ex) {
      // As a version that couldn't be moved to the folder it's launched from
      state = "it couldn't be launched: " + ex.getMessage().replaceAll("\\.$", "");
    }
    if (state != null) {
      // The version that ran comes back
      steps.append("started ").append(target != null ? target : "it").append(" but ").append(state).append(", ");
      stop(process);
      deleteSession();
      String recovery;
      if (switched) {
        AppSession.writeText(new File(this.installRoot, CURRENT_FILE), current);
        String previousState;
        try {
          Process previousProcess = start(current, homes, permissions);
          previousState = waitUntilUp(previousProcess, current, homes, -1);
        } catch (SupervisorException ex) {
          previousState = ex.getMessage().replaceAll("\\.$", "");
        }
        recovery = previousState == null
            ? "switched back to " + current + " and started it again with the same homes: nothing was lost"
            : "switched back to " + current + ", which didn't come up either (" + previousState + "): app_launch tries again";
        if (previousState != null) {
          deleteSession();
        }
      } else {
        recovery = "the homes were saved before it quit: app_launch tries again";
      }
      log(action, current + " -> " + target, "failed: " + state + "; " + recovery);
      throw new SupervisorException("Failed: " + steps + recovery + ".");
    }
    steps.append("started ").append(target != null ? target : "it").append(homes.isEmpty() ? " without window" : " with " + describePaths(homes))
        .append(", its server answers");
    log(action, current + " -> " + target, "done");
    if (switched) {
      AppSession.writeNotice(this.folder, "Sweet Home 3D was " + (AppReleases.compareVersions(target, current) > 0 ? "updated" : "switched back")
          + " from " + current + " to " + target + " by Claude at " + new SimpleDateFormat("HH:mm").format(new Date())
          + ". The homes were opened again. The version " + current
          + " is kept: Claude can go back to it (app_rollback).");
    }
    return "Done: " + steps + ". " + (permissions ? "The homes have the permissions they had. " : "")
        + "Call get_home: the ids are the same, but read the home again before editing." + describeSavingAccess();
  }

  private String getRunningVersionLabel(String current) {
    return current != null ? current : "it";
  }

  private static void stop(Process process) {
    if (process != null && isAlive(process)) {
      process.destroy();
    }
  }

  private String rollback(String unsaved) throws SupervisorException, IOException {
    String previous = getPreviousVersion();
    if (this.installRoot == null || getCurrentVersion() == null) {
      throw new SupervisorException("Sweet Home 3D isn't installed for updates (see app_status).");
    } else if (previous == null || !getInstalledVersions().contains(previous)) {
      throw new SupervisorException("No previous version is installed. Installed: " + getInstalledVersions() + ".");
    }
    return restart(unsaved, previous, "before rollback to " + previous, "rollback");
  }

  // ---- Updating ----

  private String update(String version, boolean restart, String unsaved) throws SupervisorException, IOException {
    String current = getCurrentVersion();
    if (this.installRoot == null || current == null) {
      throw new SupervisorException("Sweet Home 3D isn't installed for updates: the user chooses once "
          + "Tools > Claude MCP server... > Install for automatic updates... in Sweet Home 3D.");
    } else if (this.keys.isEmpty()) {
      throw new SupervisorException("This build of Sweet Home 3D holds no key to check releases, so it installs none.");
    }
    if (restart) {
      checkRestartRate();
    }
    StringBuilder steps = new StringBuilder();
    if (version.length() == 0 || "latest".equalsIgnoreCase(version)) {
      try {
        version = getLatestVersion();
      } catch (IOException ex) {
        throw new SupervisorException("The releases couldn't be read (" + ex.getMessage() + "). Nothing was changed.");
      }
      if (version == null) {
        throw new SupervisorException("No release was found. Nothing was changed.");
      }
    } else if (!AppReleases.isVersion(version)) {
      throw new SupervisorException("\"version\" is \"latest\" or a version like 7.35.1.");
    }
    if (AppReleases.compareVersions(version, current) <= 0) {
      return "Nothing to do: the current version " + current + " isn't older than " + version
          + ". An older version is only reached with app_rollback.";
    }
    File versionFolder = new File(getVersionsFolder(), version);
    if (getLauncher(versionFolder) != null) {
      steps.append(version).append(" was installed already, ");
    } else {
      install(version, versionFolder, steps);
    }
    if (!restart) {
      log("install", current + " -> " + version, "done");
      return "Done: " + steps + "not switched: app_restart with \"version\":\"" + version + "\" restarts Sweet Home 3D in it.";
    }
    String result = restart(unsaved, version, "before update to " + version, "update");
    removeOldVersions(version, current);
    return "Done: " + steps + result.substring("Done: ".length());
  }

  /**
   * Downloads a release, checks it and unpacks it in <code>versionFolder</code>.
   * Nothing is left in that folder if a check fails.
   */
  private void install(String version, File versionFolder, StringBuilder steps) throws SupervisorException, IOException {
    File downloads = new File(this.installRoot, DOWNLOADS_FOLDER);
    downloads.mkdirs();
    String assetName = getAssetName(version);
    File asset = new File(downloads, assetName);
    File partialFolder = new File(getVersionsFolder(), version + ".partial");
    try {
      byte [] checksums;
      byte [] signature;
      try {
        checksums = read(version, AppReleases.CHECKSUMS_FILE);
        signature = read(version, AppReleases.SIGNATURE_FILE);
      } catch (IOException ex) {
        throw new SupervisorException("The release " + version + " can't be checked: its list of digests or the signature of "
            + "this list couldn't be read (" + ex.getMessage() + "). Nothing was installed, and the current version runs as before.");
      }
      if (!AppReleases.isSigned(checksums, signature, this.keys)) {
        throw new SupervisorException("Refused: the list of digests of the release " + version + " isn't signed by a key of "
            + "this program. Nothing was installed, and the current version runs as before.");
      }
      String listedDigest = AppReleases.getListedDigest(new String(checksums, "UTF-8"), assetName);
      if (listedDigest == null) {
        throw new SupervisorException("The release " + version + " has no file " + assetName + " for this computer. "
            + "Nothing was installed.");
      }
      long length;
      try {
        length = AppReleases.download(this.source, version, assetName, asset);
      } catch (IOException ex) {
        throw new SupervisorException(assetName + " couldn't be downloaded (" + ex.getMessage() + "). Nothing was installed.");
      }
      String digest = AppReleases.getDigest(asset);
      if (!digest.equals(listedDigest)) {
        throw new SupervisorException("Refused: the SHA-256 digest of " + assetName + " (" + digest + ") isn't the one of the "
            + "signed list (" + listedDigest + "). Nothing was installed, and the current version runs as before.");
      }
      steps.append("downloaded ").append(String.format(Locale.ENGLISH, "%.1f", Double.valueOf(length / 1024. / 1024.)))
          .append(" MB, its SHA-256 digest is the one of the signed ").append(AppReleases.CHECKSUMS_FILE).append(", ");
      deleteTree(partialFolder);
      partialFolder.mkdirs();
      if (assetName.endsWith(".jar")) {
        copy(asset, new File(partialFolder, assetName));
      } else {
        try {
          AppReleases.unpack(asset, partialFolder);
        } catch (IOException ex) {
          throw new SupervisorException("Refused: " + ex.getMessage() + ". Nothing was installed.");
        }
      }
      if (getLauncher(partialFolder) == null) {
        throw new SupervisorException("The release " + version + " holds no launcher for this computer. Nothing was installed.");
      }
      deleteTree(versionFolder);
      if (!partialFolder.renameTo(versionFolder)) {
        throw new SupervisorException("The version " + version + " couldn't be put in " + versionFolder + ". Nothing was installed.");
      }
      steps.append("unpacked in ").append(VERSIONS_FOLDER).append(File.separator).append(version).append(", ");
    } catch (SupervisorException ex) {
      log("update", getCurrentVersion() + " -> " + version, "refused: " + ex.getMessage());
      throw ex;
    } finally {
      asset.delete();
      deleteTree(partialFolder);
    }
  }

  private byte [] read(String version, String fileName) throws IOException {
    InputStream in = this.source.open(version, fileName);
    try {
      return AppReleases.readFully(in, 1024 * 1024);
    } finally {
      in.close();
    }
  }

  /**
   * Deletes the versions other than the ones given, the newest of the others being kept
   * while less than {@value #KEPT_VERSIONS} remain.
   */
  private void removeOldVersions(String current, String previous) {
    List<String> versions = getInstalledVersions();
    int kept = 0;
    for (int i = versions.size() - 1; i >= 0; i--) {
      String version = versions.get(i);
      if (version.equals(current) || version.equals(previous)) {
        kept++;
      } else if (kept >= KEPT_VERSIONS || i < versions.size() - KEPT_VERSIONS) {
        deleteTree(new File(getVersionsFolder(), version));
      }
    }
  }

  static void deleteTree(File file) {
    if (file == null || !file.exists() && !java.nio.file.Files.isSymbolicLink(file.toPath())) {
      return;
    }
    if (file.isDirectory() && !java.nio.file.Files.isSymbolicLink(file.toPath())) {
      File [] children = file.listFiles();
      if (children != null) {
        for (File child : children) {
          deleteTree(child);
        }
      }
    }
    file.delete();
  }

  static void copy(File source, File target) throws IOException {
    target.getParentFile().mkdirs();
    java.nio.file.Files.copy(source.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING,
        java.nio.file.StandardCopyOption.COPY_ATTRIBUTES, java.nio.file.LinkOption.NOFOLLOW_LINKS);
  }

  static void copyTree(File source, File target) throws IOException {
    if (java.nio.file.Files.isSymbolicLink(source.toPath()) || source.isFile()) {
      copy(source, target);
    } else if (source.isDirectory()) {
      target.mkdirs();
      File [] children = source.listFiles();
      if (children != null) {
        for (File child : children) {
          copyTree(child, new File(target, child.getName()));
        }
      }
    }
  }

  // ---- Installing for updates ----

  /**
   * Returns the folder where the application is installed for updates by default.
   */
  public static File getDefaultInstallRoot() {
    String home = System.getProperty("user.home");
    if (OperatingSystem.isWindows()) {
      String localAppData = System.getenv("LOCALAPPDATA");
      // Not in the copy of that folder that an application installed as a package gives the programs it starts
      return SavingAccess.isLocalAppDataRedirected() ? new File(home, "SweetHome3D-fork")
          : new File(localAppData != null ? localAppData : home + "\\AppData\\Local", "SweetHome3D-fork");
    } else if (OperatingSystem.isMacOSX()) {
      return new File(home, "Library/Application Support/SweetHome3D-fork");
    } else {
      return new File(home, ".local/share/sweethome3d-fork");
    }
  }

  /**
   * Returns the folder or the JAR file of the application that runs: what a release unpacks.
   */
  static File getRunningImage() {
    String applicationPath = System.getProperty("jpackage.app-path");
    if (applicationPath != null && new File(applicationPath).isFile()) {
      File launcher = new File(applicationPath);
      if (OperatingSystem.isWindows()) {
        return launcher.getParentFile();
      } else if (OperatingSystem.isMacOSX()) {
        // Sweet Home 3D.app/Contents/MacOS/Sweet Home 3D
        return launcher.getParentFile().getParentFile().getParentFile();
      } else {
        return launcher.getParentFile().getParentFile();
      }
    }
    String classPath = System.getProperty("java.class.path", "");
    if (classPath.indexOf(File.pathSeparatorChar) < 0 && new File(classPath).getName().matches("SweetHome3D-[A-Za-z0-9.\\-]+\\.jar")) {
      return new File(classPath).getAbsoluteFile();
    }
    return null;
  }

  /**
   * Installs the application that runs in <code>root</code> for updates: a copy as its first version,
   * and a copy that runs the program launched by clients, which no update replaces.
   * The folder the application runs from is left as it is.
   * @return the command that launches the program for clients, to register in them
   * @throws IOException if the application doesn't run from a release, or if the copy fails
   */
  public static List<String> install(File root, File folder, String version) throws IOException {
    File image = getRunningImage();
    if (image == null) {
      throw new IOException("this application doesn't run from a release (a packaged application or its JAR file)");
    } else if (!AppReleases.isVersion(version)) {
      throw new IOException("this application has no release version (" + version + ")");
    }
    File versionFolder = new File(new File(root, VERSIONS_FOLDER), version);
    File appFolder = new File(root, APP_FOLDER);
    File appFile = new File(root, APP_FILE);
    File supervisorFolder = new File(root, SUPERVISOR_FOLDER);
    boolean mac = image.getName().endsWith(".app");
    File imageFolder = mac || image.isFile() ? image.getParentFile() : image;
    boolean runsFromApp = appFolder.getCanonicalPath().equals(imageFolder.getCanonicalPath());
    boolean runsFromVersion = versionFolder.getCanonicalPath().equals(imageFolder.getCanonicalPath());
    if (image.getCanonicalPath().startsWith(root.getCanonicalPath() + File.separator) && !runsFromApp && !runsFromVersion) {
      throw new IOException("this application runs from " + image + ", inside " + root + ": start the current version first");
    }
    if (!runsFromApp && !runsFromVersion) {
      // In the folder whose program keeps its path at each update; the version it held goes among the others
      String appVersion = null;
      try {
        appVersion = AppSession.readText(appFile).trim();
      } catch (IOException ex) {
        // No version there
      }
      if (appFolder.exists() && appVersion != null && AppReleases.isVersion(appVersion) && !appVersion.equals(version)
          && getLauncher(appFolder) != null) {
        File keptFolder = new File(new File(root, VERSIONS_FOLDER), appVersion);
        deleteTree(keptFolder);
        keptFolder.getParentFile().mkdirs();
        appFolder.renameTo(keptFolder);
      }
      deleteTree(appFolder);
      if (appFolder.exists()) {
        throw new IOException(appFolder + " is busy and can't be replaced: quit the Sweet Home 3D that runs from it, then try again");
      }
      appFile.delete();
      deleteTree(versionFolder);
      copyTree(image, mac || image.isFile() ? new File(appFolder, image.getName()) : appFolder);
      AppSession.writeText(appFile, version);
    }
    // A version that runs from its folder among the others is moved the next time it's restarted by the program for clients
    // The program launched by clients runs from its own copy
    File newSupervisor = new File(root, SUPERVISOR_FOLDER + ".new");
    deleteTree(newSupervisor);
    copyTree(image, mac || image.isFile() ? new File(newSupervisor, image.getName()) : newSupervisor);
    deleteTree(supervisorFolder);
    if (supervisorFolder.exists() || !newSupervisor.renameTo(supervisorFolder)) {
      deleteTree(newSupervisor);
      if (getBridgeCommand(supervisorFolder) == null) {
        throw new IOException(supervisorFolder + " is busy and can't be replaced: quit Claude, then try again");
      }
      // A client runs the copy made by a previous installation, which stays
    } else {
      AppSession.writeText(new File(root, SUPERVISOR_FILE), version);
    }
    String current = null;
    try {
      current = AppSession.readText(new File(root, CURRENT_FILE)).trim();
    } catch (IOException ex) {
      // First installation
    }
    if (current == null || !AppReleases.isVersion(current) || AppReleases.compareVersions(version, current) >= 0) {
      if (current != null && AppReleases.isVersion(current) && !current.equals(version)) {
        AppSession.writeText(new File(root, PREVIOUS_FILE), current);
      }
      AppSession.writeText(new File(root, CURRENT_FILE), version);
    }
    writeLaunchScripts(root);
    List<String> command = getBridgeCommand(supervisorFolder);
    if (command == null) {
      throw new IOException("the copy in " + supervisorFolder + " holds no program for clients");
    }
    command.add("--folder");
    command.add(folder.getAbsolutePath());
    command.add("--install");
    command.add(root.getAbsolutePath());
    return command;
  }

  /**
   * Returns the folder of an application image where its JAR files and the settings of its launchers are,
   * or <code>null</code> if <code>image</code> isn't a packaged application with the program for clients.
   * @param image the folder of a packaged application or, under macOS, the folder that holds its bundle
   */
  private static File getLauncherSettingsFolder(File image) {
    File [] candidates = {
        new File(image, "app"),
        new File(image, "lib" + File.separator + "app"),
        new File(image, "Sweet Home 3D.app/Contents/app"),
        new File(image, "Contents/app")};
    for (File candidate : candidates) {
      if (new File(candidate, HomeMCPBridge.LAUNCHER_NAME + ".cfg").isFile()) {
        return candidate;
      }
    }
    return null;
  }

  /**
   * Renews the program that clients launch, in an application installed for updates in <code>root</code>,
   * when it's the one of an older version than <code>version</code>. Updates leave that program as it is,
   * since the one that runs them can't replace itself: the application they install renews it when it starts.
   * <p>The whole copy is replaced when nothing runs from it. Otherwise, as under Windows while a client
   * runs it, the JAR file of the new version is put beside the one in use and the settings of its
   * launchers are changed to run it: the clients started from then on run the new program.</p>
   * @param image   the packaged application that runs, as {@link #getRunningImage()} returns it
   * @param version the version of that application
   * @return what was done, or <code>null</code> if the program is up to date or can't be renewed this way
   * @throws IOException if the renewal failed
   */
  public static String renewSupervisor(File root, File image, String version) throws IOException {
    return renewSupervisor(root, image, version, true);
  }

  /**
   * @param wholeCopy <code>false</code> to renew the program in place, as when a client runs it
   */
  static String renewSupervisor(File root, File image, String version, boolean wholeCopy) throws IOException {
    File supervisorFolder = new File(root, SUPERVISOR_FOLDER);
    if (image == null || image.isFile() || !AppReleases.isVersion(version) || getBridgeCommand(supervisorFolder) == null) {
      return null;
    }
    String supervisorVersion = null;
    try {
      supervisorVersion = AppSession.readText(new File(root, SUPERVISOR_FILE)).trim();
    } catch (IOException ex) {
      // Installed by a version that didn't record it
    }
    if (supervisorVersion != null && AppReleases.isVersion(supervisorVersion)
        && AppReleases.compareVersions(supervisorVersion, version) >= 0) {
      return null;
    }
    boolean mac = image.getName().endsWith(".app");
    File newSettings = getLauncherSettingsFolder(image);
    File settings = getLauncherSettingsFolder(supervisorFolder);
    if (newSettings == null || settings == null) {
      return null;
    }
    String from = supervisorVersion != null && AppReleases.isVersion(supervisorVersion) ? supervisorVersion : "an older version";
    // The whole copy, if nothing runs from the one in place
    File newSupervisor = new File(root, SUPERVISOR_FOLDER + ".new");
    File oldSupervisor = new File(root, SUPERVISOR_FOLDER + ".old");
    deleteTree(oldSupervisor);
    if (wholeCopy && !oldSupervisor.exists() && supervisorFolder.renameTo(oldSupervisor)) {
      try {
        deleteTree(newSupervisor);
        copyTree(image, mac ? new File(newSupervisor, image.getName()) : newSupervisor);
        if (!newSupervisor.renameTo(supervisorFolder)) {
          throw new IOException(newSupervisor + " couldn't be renamed");
        }
      } catch (IOException ex) {
        deleteTree(newSupervisor);
        deleteTree(supervisorFolder);
        oldSupervisor.renameTo(supervisorFolder);
        throw ex;
      }
      deleteTree(oldSupervisor);
      AppSession.writeText(new File(root, SUPERVISOR_FILE), version);
      return "The program that clients launch was renewed from " + from + " to " + version;
    }
    // In place: the new JAR files beside the ones in use, then the settings that tell the launchers which ones to run
    List<String> newNames = new ArrayList<String>();
    File [] newFiles = newSettings.listFiles();
    if (newFiles != null) {
      for (File file : newFiles) {
        if (file.isFile() && file.getName().endsWith(".jar")) {
          File target = new File(settings, file.getName());
          if (!target.isFile() || target.length() != file.length()) {
            copy(file, target);
          }
          newNames.add(file.getName());
        }
      }
    }
    if (newNames.isEmpty()) {
      throw new IOException(newSettings + " holds no JAR file");
    }
    if (newFiles != null) {
      for (File file : newFiles) {
        if (file.isFile() && file.getName().endsWith(".cfg")) {
          // Written beside, then put in place at once
          File temporary = new File(settings, file.getName() + ".new");
          copy(file, temporary);
          try {
            java.nio.file.Files.move(temporary.toPath(), new File(settings, file.getName()).toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
          } catch (IOException ex) {
            temporary.delete();
            throw ex;
          }
        }
      }
    }
    // The JAR files of the previous versions go as soon as no program holds them
    File [] files = settings.listFiles();
    if (files != null) {
      for (File file : files) {
        if (file.isFile() && file.getName().endsWith(".jar") && !newNames.contains(file.getName())) {
          file.delete();
        }
      }
    }
    AppSession.writeText(new File(root, SUPERVISOR_FILE), version);
    return "The program that clients launch was renewed from " + from + " to " + version
        + ": the clients that run now keep the previous one until they are quit and started again";
  }

  /**
   * Renews the program that clients launch if the application that runs is installed for updates and
   * is newer than it, and records it in the log of <code>folder</code>.
   * @param version the version of the application that runs
   * @return what was done and what the user has to do, or <code>null</code> if nothing changed
   */
  public static String renewSupervisorOfRunningImage(File folder, String version) {
    File root = getInstallRootOfRunningImage();
    File image = getRunningImage();
    if (root == null || image == null) {
      return null;
    }
    try {
      String done = renewSupervisor(root, image, version);
      if (done != null) {
        boolean movedAtRestart = !version.equals(new AppSupervisor(folder, root).getAppVersion());
        done += ". Quit and start again the client (Claude Desktop, or the terminal of Claude Code) once, so that it runs it"
            + (movedAtRestart
                ? "; app_restart then moves Sweet Home 3D to " + new File(SavingAccess.getRealFile(root), APP_FOLDER)
                  + ", a program path that stays the same at each update and is allowed once in Windows \"Controlled folder access\""
                : "");
        appendLog(folder, "renew-updater", version, done);
      }
      return done;
    } catch (IOException ex) {
      appendLog(folder, "renew-updater", version, "failed: " + ex.getMessage());
      return null;
    } catch (RuntimeException ex) {
      appendLog(folder, "renew-updater", version, "failed: " + ex);
      return null;
    }
  }

  /**
   * Returns why the application that runs, installed for updates in <code>root</code>, should be installed
   * for updates again, or <code>null</code> if nothing calls for it.
   * @param version the version that runs
   */
  public static String getReinstallReason(File root, String version) {
    if (SavingAccess.isInPackageFolder(SavingAccess.getRealFile(root))) {
      return "It is installed in " + SavingAccess.getRealFile(root) + ", a folder of an application installed as a "
          + "package, which is deleted with that application";
    }
    String supervisorVersion = null;
    try {
      supervisorVersion = AppSession.readText(new File(root, SUPERVISOR_FILE)).trim();
    } catch (IOException ex) {
      // Installed by a version that didn't record it
    }
    if (AppReleases.isVersion(version)
        && (supervisorVersion == null || !AppReleases.isVersion(supervisorVersion)
            || AppReleases.compareVersions(supervisorVersion, version) < 0)) {
      return "The program Claude launches is the one of " + (supervisorVersion != null ? "the version " + supervisorVersion
          : "an older version") + ": it's renewed to work as the one of " + version;
    }
    return null;
  }

  /**
   * Returns the folder where the application that runs is installed for updates, or <code>null</code>
   * if it runs from elsewhere: it's one of the versions of that folder.
   */
  public static File getInstallRootOfRunningImage() {
    File image = getRunningImage();
    for (File file = image; file != null; file = file.getParentFile()) {
      if ((VERSIONS_FOLDER.equals(file.getName())
              || APP_FOLDER.equals(file.getName()) && file.getParentFile() != null && new File(file.getParentFile(), APP_FILE).isFile())
          && file.getParentFile() != null && new File(file.getParentFile(), CURRENT_FILE).isFile()) {
        return file.getParentFile();
      }
    }
    return null;
  }

  /**
   * Returns the command that runs the program for clients of an application installed for updates
   * in <code>root</code>, or <code>null</code> if that folder holds no such program.
   */
  public static List<String> getInstalledBridgeCommand(File root, File folder) {
    List<String> command = getBridgeCommand(new File(root, SUPERVISOR_FOLDER));
    if (command != null) {
      command.add("--folder");
      command.add(folder.getAbsolutePath());
      command.add("--install");
      command.add(root.getAbsolutePath());
    }
    return command;
  }

  /**
   * Returns the command that runs the program for clients from the copy of a release, or <code>null</code>.
   */
  private static List<String> getBridgeCommand(File supervisorFolder) {
    List<String> command = new ArrayList<String>();
    File [] launchers = {
        new File(supervisorFolder, HomeMCPBridge.LAUNCHER_NAME + ".exe"),
        new File(supervisorFolder, "bin" + File.separator + HomeMCPBridge.LAUNCHER_NAME),
        new File(supervisorFolder, "Sweet Home 3D.app/Contents/MacOS/" + HomeMCPBridge.LAUNCHER_NAME)};
    for (File launcher : launchers) {
      if (launcher.isFile()) {
        command.add(launcher.getAbsolutePath());
        return command;
      }
    }
    File jar = getJar(supervisorFolder);
    if (jar != null) {
      command.add(new File(new File(System.getProperty("java.home"), "bin"),
          OperatingSystem.isWindows() ? "java.exe" : "java").getAbsolutePath());
      command.add("-Djava.awt.headless=true");
      command.add("-cp");
      command.add(jar.getAbsolutePath());
      command.add(HomeMCPBridge.class.getName());
      return command;
    }
    return null;
  }

  /**
   * Writes in <code>root</code> the scripts that launch the current version, whatever it becomes:
   * shortcuts point to them and never change.
   */
  private static void writeLaunchScripts(File root) throws IOException {
    if (OperatingSystem.isWindows()) {
      // No console window: Windows Script Host starts the launcher of the current version
      AppSession.writeText(new File(root, "Sweet Home 3D.vbs"),
          "Set fso = CreateObject(\"Scripting.FileSystemObject\")\r\n"
          + "root = fso.GetParentFolderName(WScript.ScriptFullName)\r\n"
          + "version = Trim(Replace(Replace(fso.OpenTextFile(root & \"\\" + CURRENT_FILE + "\", 1).ReadAll, vbCr, \"\"), vbLf, \"\"))\r\n"
          + "arguments = \"\"\r\n"
          + "For Each argument In WScript.Arguments\r\n"
          + "  arguments = arguments & \" \"\"\" & argument & \"\"\"\"\r\n"
          + "Next\r\n"
          + "program = root & \"\\" + APP_FOLDER + "\\Sweet Home 3D.exe\"\r\n"
          + "If Not fso.FileExists(program) Then program = root & \"\\" + VERSIONS_FOLDER + "\\\" & version & \"\\Sweet Home 3D.exe\"\r\n"
          + "CreateObject(\"WScript.Shell\").Run \"\"\"\" & program & \"\"\"\" & arguments, 1, False\r\n");
    } else {
      File script = new File(root, "sweethome3d.sh");
      AppSession.writeText(script, "#!/bin/sh\n"
          + "root=\"$(cd \"$(dirname \"$0\")\" && pwd)\"\n"
          + "version=\"$(tr -d '\\r\\n ' < \"$root/" + CURRENT_FILE + "\")\"\n"
          + "folder=\"$root/" + APP_FOLDER + "\"\n"
          + "if [ ! -d \"$folder\" ]; then folder=\"$root/" + VERSIONS_FOLDER + "/$version\"; fi\n"
          + "if [ -x \"$folder/bin/Sweet Home 3D\" ]; then exec \"$folder/bin/Sweet Home 3D\" \"$@\"; fi\n"
          + "if [ -x \"$folder/Sweet Home 3D.app/Contents/MacOS/Sweet Home 3D\" ]; then exec \"$folder/Sweet Home 3D.app/Contents/MacOS/Sweet Home 3D\" \"$@\"; fi\n"
          + "exec java -jar \"$folder\"/SweetHome3D-*.jar \"$@\"\n");
      script.setExecutable(true, false);
    }
  }
}

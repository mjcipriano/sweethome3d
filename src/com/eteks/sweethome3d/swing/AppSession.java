/*
 * AppSession.java 29 nov. 2026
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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.eteks.sweethome3d.tools.OperatingSystem;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * What the application and the program that supervises it for MCP clients ({@link AppSupervisor})
 * tell each other through files of the application folder, and the options of the command line
 * that the supervisor gives to the application:
 * <ul><li><code>--background</code>: the application keeps running when its last window is closed,
 * and opens no window by itself;</li>
 * <li><code>--mcp-autostart</code>: the MCP server starts with each home opened, as when the user
 * ticked that box;</li>
 * <li><code>--restore-session <i>file</i></code>: the homes to open again after a restart asked by
 * a client, with the permissions the user had given for each of them. The file is read once and deleted.</li></ul>
 * The files:
 * <ul><li><code>mcp-allow-updates</code>: the user allowed clients to update and restart the application;</li>
 * <li><code>mcp-remember-permissions</code> and <code>mcp-permissions.json</code>: the permissions given
 * for each home, kept from one start of the application to the next when the user asked for it;</li>
 * <li><code>app-running.json</code>: the process of the application that runs, and how it was launched;</li>
 * <li><code>app-last-launch.json</code>: how the application was launched last, to launch it again;</li>
 * <li><code>app-request.json</code> and <code>app-response.json</code>: asks that process to quit, which it
 * does if no home has unsaved changes, or to open homes, and its answer;</li>
 * <li><code>app-update-notice.txt</code>: what to tell the user about the last update made by a client.</li></ul>
 * @author Sweet Home 3D contributors
 */
public final class AppSession {
  public static final String BACKGROUND_OPTION = "--background";
  public static final String AUTO_START_OPTION = "--mcp-autostart";
  public static final String RESTORE_SESSION_OPTION = "--restore-session";

  private static final String ALLOW_UPDATES_FILE = "mcp-allow-updates";
  private static final String REMEMBER_PERMISSIONS_FILE = "mcp-remember-permissions";
  private static final String PERMISSIONS_FILE = "mcp-permissions.json";
  private static final String RUNNING_FILE = "app-running.json";
  private static final String LAST_LAUNCH_FILE = "app-last-launch.json";
  private static final String REQUEST_FILE = "app-request.json";
  private static final String RESPONSE_FILE = "app-response.json";
  private static final String NOTICE_FILE = "app-update-notice.txt";
  private static final int    REQUEST_CHECK_PERIOD = 500;
  /** A file of a session is forgotten after this delay, in milliseconds. */
  private static final long   SESSION_FILE_VALIDITY = 10 * 60 * 1000;

  private static boolean background;
  private static boolean autoStartForced;
  private static final List<String> HOMES_TO_OPEN = new ArrayList<String>();
  /** The permissions to give once to the homes opened after a restart asked by a client. */
  private static final Map<String, Permissions> RESTORED_PERMISSIONS = new LinkedHashMap<String, Permissions>();

  private AppSession() {
    // Utility class
  }

  /**
   * What the user allowed a client to do with a home.
   */
  public static final class Permissions {
    public final boolean editing;
    public final boolean saving;
    public final boolean webAccess;

    public Permissions(boolean editing, boolean saving, boolean webAccess) {
      this.editing = editing;
      this.saving = saving;
      this.webAccess = webAccess;
    }
  }

  // ---- Command line ----

  /**
   * Reads the options of this class in the arguments of the application and returns the other arguments.
   * @param folder the application folder, where the file of a session must be
   */
  public static synchronized String [] parseArguments(String [] args, File folder) {
    List<String> others = new ArrayList<String>();
    for (int i = 0; i < args.length; i++) {
      if (BACKGROUND_OPTION.equals(args [i])) {
        background = true;
      } else if (AUTO_START_OPTION.equals(args [i])) {
        autoStartForced = true;
      } else if (RESTORE_SESSION_OPTION.equals(args [i]) && i + 1 < args.length) {
        readSession(new File(args [++i]), folder);
      } else {
        others.add(args [i]);
      }
    }
    return others.toArray(new String [others.size()]);
  }

  /**
   * Reads the file of a session and deletes it: its homes and their permissions are used once.
   * A file out of the application folder, or written long ago, is ignored.
   */
  private static void readSession(File file, File folder) {
    try {
      if (folder == null || !file.isFile()
          || !file.getCanonicalFile().getParentFile().equals(folder.getCanonicalFile())
          || !file.getName().startsWith("restore-session-")
          || System.currentTimeMillis() - file.lastModified() > SESSION_FILE_VALIDITY) {
        return;
      }
      Object parsed = JSONParser.parse(readText(file));
      file.delete();
      if (parsed instanceof Map && ((Map<?, ?>)parsed).get("homes") instanceof List) {
        for (Object item : (List<?>)((Map<?, ?>)parsed).get("homes")) {
          if (item instanceof Map && ((Map<?, ?>)item).get("path") instanceof String) {
            Map<?, ?> homeItem = (Map<?, ?>)item;
            String path = (String)homeItem.get("path");
            if (new File(path).isFile()) {
              HOMES_TO_OPEN.add(path);
              if (Boolean.TRUE.equals(homeItem.get("served"))) {
                RESTORED_PERMISSIONS.put(path, new Permissions(Boolean.TRUE.equals(homeItem.get("editing")),
                    Boolean.TRUE.equals(homeItem.get("saving")), Boolean.TRUE.equals(homeItem.get("webAccess"))));
              }
            }
          }
        }
      }
    } catch (IOException ex) {
      // No session
    } catch (RuntimeException ex) {
      file.delete();
    }
  }

  /**
   * Forgets the options read in the command line, for the tests of this class.
   */
  static synchronized void reset() {
    background = false;
    autoStartForced = false;
    HOMES_TO_OPEN.clear();
    RESTORED_PERMISSIONS.clear();
  }

  /**
   * Returns <code>true</code> if the application keeps running without window.
   */
  public static synchronized boolean isBackground() {
    return background;
  }

  /**
   * Returns <code>true</code> if the MCP server starts with each home opened, whatever the user chose.
   */
  public static synchronized boolean isAutoStartForced() {
    return autoStartForced;
  }

  /**
   * Returns the homes to open after a restart, and forgets them.
   */
  public static synchronized List<String> takeHomesToOpen() {
    List<String> homes = new ArrayList<String>(HOMES_TO_OPEN);
    HOMES_TO_OPEN.clear();
    return homes;
  }

  /**
   * Returns the permissions that a home had before a restart asked by a client, and forgets them,
   * or <code>null</code> if it had none: they are given once.
   */
  public static synchronized Permissions takeRestoredPermissions(String homePath) {
    return homePath != null ? RESTORED_PERMISSIONS.remove(homePath) : null;
  }

  // ---- What the user allowed ----

  /**
   * Returns <code>true</code> if the user allowed clients to update and restart the application.
   */
  public static boolean isUpdateAllowed(File folder) {
    return new File(folder, ALLOW_UPDATES_FILE).isFile();
  }

  public static void setUpdateAllowed(File folder, boolean allowed) throws IOException {
    setFlag(new File(folder, ALLOW_UPDATES_FILE), allowed);
  }

  /**
   * Returns <code>true</code> if the permissions given for each home are kept from one start to the next.
   */
  public static boolean isPermissionsRemembered(File folder) {
    return new File(folder, REMEMBER_PERMISSIONS_FILE).isFile();
  }

  public static void setPermissionsRemembered(File folder, boolean remembered) throws IOException {
    setFlag(new File(folder, REMEMBER_PERMISSIONS_FILE), remembered);
    if (!remembered) {
      new File(folder, PERMISSIONS_FILE).delete();
    }
  }

  private static void setFlag(File file, boolean set) throws IOException {
    if (set) {
      file.getParentFile().mkdirs();
      file.createNewFile();
    } else {
      file.delete();
    }
  }

  /**
   * Returns the permissions kept for a home, or <code>null</code> if the user doesn't keep them.
   */
  public static Permissions getRememberedPermissions(File folder, String homePath) {
    if (homePath == null || !isPermissionsRemembered(folder)) {
      return null;
    }
    Object item = readPermissions(folder).get(homePath);
    return item instanceof Map
        ? new Permissions(Boolean.TRUE.equals(((Map<?, ?>)item).get("editing")),
            Boolean.TRUE.equals(((Map<?, ?>)item).get("saving")), Boolean.TRUE.equals(((Map<?, ?>)item).get("webAccess")))
        : null;
  }

  /**
   * Keeps the permissions of a home, if the user keeps them.
   */
  public static void rememberPermissions(File folder, String homePath, Permissions permissions) {
    if (homePath == null || !isPermissionsRemembered(folder)) {
      return;
    }
    Map<String, Object> all = readPermissions(folder);
    Map<String, Object> item = new LinkedHashMap<String, Object>();
    item.put("editing", Boolean.valueOf(permissions.editing));
    item.put("saving", Boolean.valueOf(permissions.saving));
    item.put("webAccess", Boolean.valueOf(permissions.webAccess));
    all.put(homePath, item);
    try {
      writeText(new File(folder, PERMISSIONS_FILE), JSONParser.toJSON(all));
    } catch (IOException ex) {
      // Not kept
    }
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> readPermissions(File folder) {
    try {
      Object parsed = JSONParser.parse(readText(new File(folder, PERMISSIONS_FILE)));
      if (parsed instanceof Map) {
        return new LinkedHashMap<String, Object>((Map<String, Object>)parsed);
      }
    } catch (IOException ex) {
      // None yet
    } catch (RuntimeException ex) {
      // A file that can't be read
    }
    return new LinkedHashMap<String, Object>();
  }

  // ---- The process that runs ----

  /**
   * Returns the identifier of the process of this program, or -1.
   */
  public static long getProcessId() {
    try {
      Object handle = Class.forName("java.lang.ProcessHandle").getMethod("current").invoke(null);
      return ((Long)Class.forName("java.lang.ProcessHandle").getMethod("pid").invoke(handle)).longValue();
    } catch (Exception ex) {
      try {
        String name = java.lang.management.ManagementFactory.getRuntimeMXBean().getName();
        return Long.parseLong(name.substring(0, name.indexOf('@')));
      } catch (RuntimeException ex2) {
        return -1;
      }
    }
  }

  /**
   * Returns <code>true</code> if a process runs with the given identifier.
   */
  public static boolean isProcessAlive(long pid) {
    if (pid <= 0) {
      return false;
    }
    try {
      Class<?> handleClass = Class.forName("java.lang.ProcessHandle");
      Object optional = handleClass.getMethod("of", long.class).invoke(null, Long.valueOf(pid));
      if (!((Boolean)optional.getClass().getMethod("isPresent").invoke(optional)).booleanValue()) {
        return false;
      }
      Object handle = optional.getClass().getMethod("get").invoke(optional);
      return ((Boolean)handleClass.getMethod("isAlive").invoke(handle)).booleanValue();
    } catch (Exception ex) {
      // Before Java 9, an other program tells
      try {
        Process process = OperatingSystem.isWindows()
            ? new ProcessBuilder("tasklist", "/FI", "PID eq " + pid, "/NH").redirectErrorStream(true).start()
            : new ProcessBuilder("kill", "-0", String.valueOf(pid)).redirectErrorStream(true).start();
        process.getOutputStream().close();
        String output = new String(readFully(process.getInputStream()), "UTF-8");
        int status = process.waitFor();
        return OperatingSystem.isWindows() ? output.contains(String.valueOf(pid)) : status == 0;
      } catch (Exception ex2) {
        return false;
      }
    }
  }

  /**
   * Returns the command that launches this application again: its launcher when it's packaged,
   * otherwise the Java program that runs it with its options and its class path.
   */
  public static List<String> getLaunchCommand() {
    List<String> command = new ArrayList<String>();
    String applicationPath = System.getProperty("jpackage.app-path");
    if (applicationPath != null && new File(applicationPath).isFile()) {
      command.add(applicationPath);
      return command;
    }
    command.add(new File(new File(System.getProperty("java.home"), "bin"),
        OperatingSystem.isWindows() ? "javaw.exe" : "java").getAbsolutePath());
    try {
      for (String argument : java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments()) {
        // Not the options of a debugger or of an agent, which belong to one run
        if (!argument.startsWith("-agentlib") && !argument.startsWith("-javaagent") && !argument.startsWith("-Xrunjdwp")) {
          command.add(argument);
        }
      }
    } catch (RuntimeException ex) {
      // Launched without its options
    }
    String classPath = System.getProperty("java.class.path", "");
    if (classPath.indexOf(File.pathSeparatorChar) < 0 && classPath.toLowerCase().endsWith(".jar")) {
      command.add("-jar");
      command.add(new File(classPath).getAbsolutePath());
    } else {
      command.add("-cp");
      command.add(classPath);
      command.add("com.eteks.sweethome3d.SweetHome3DBootstrap");
    }
    return command;
  }

  /**
   * Records in the application folder the process of this application, its version and how it was launched.
   */
  public static void writeRunning(File folder, String version) {
    Map<String, Object> running = new LinkedHashMap<String, Object>();
    running.put("pid", Long.valueOf(getProcessId()));
    running.put("version", version != null ? version : "");
    running.put("startTime", Long.valueOf(System.currentTimeMillis()));
    running.put("background", Boolean.valueOf(isBackground()));
    running.put("command", new ArrayList<Object>(getLaunchCommand()));
    try {
      folder.mkdirs();
      writeText(new File(folder, RUNNING_FILE), JSONParser.toJSON(running));
      writeText(new File(folder, LAST_LAUNCH_FILE), JSONParser.toJSON(running));
    } catch (IOException ex) {
      // The supervisor will tell from the server whether the application runs
    }
  }

  /**
   * Forgets the process recorded in the application folder if it's this one.
   */
  public static void clearRunning(File folder) {
    Map<String, Object> running = readRunning(folder);
    if (running != null && running.get("pid") instanceof Number
        && ((Number)running.get("pid")).longValue() == getProcessId()) {
      new File(folder, RUNNING_FILE).delete();
    }
  }

  /**
   * Returns what the application recorded when it was launched last, running or not, or <code>null</code>.
   */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> readLastLaunch(File folder) {
    try {
      Object parsed = JSONParser.parse(readText(new File(folder, LAST_LAUNCH_FILE)));
      return parsed instanceof Map ? (Map<String, Object>)parsed : null;
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns what the application that runs recorded when it started, or <code>null</code>.
   */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> readRunning(File folder) {
    try {
      Object parsed = JSONParser.parse(readText(new File(folder, RUNNING_FILE)));
      return parsed instanceof Map ? (Map<String, Object>)parsed : null;
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  // ---- Requests of the supervisor ----

  /**
   * Asks the application of <code>folder</code> to quit, or to open homes, and returns the time
   * that identifies this request.
   * @param action <code>quit</code> or <code>open</code>
   * @param homes  the files of the homes to open, or <code>null</code>
   */
  public static long sendRequest(File folder, String action, List<String> homes) throws IOException {
    long time = System.currentTimeMillis();
    Map<String, Object> request = new LinkedHashMap<String, Object>();
    request.put("time", Long.valueOf(time));
    request.put("action", action);
    if (homes != null) {
      request.put("homes", new ArrayList<Object>(homes));
    }
    new File(folder, RESPONSE_FILE).delete();
    writeText(new File(folder, REQUEST_FILE), JSONParser.toJSON(request));
    return time;
  }

  /**
   * Returns the answer of the application to the request sent at <code>time</code>:
   * an empty text if it did what was asked, why it didn't otherwise, or <code>null</code> if it
   * didn't answer yet.
   */
  public static String getResponse(File folder, long time) {
    try {
      Object parsed = JSONParser.parse(readText(new File(folder, RESPONSE_FILE)));
      if (parsed instanceof Map && ((Map<?, ?>)parsed).get("time") instanceof Number
          && ((Number)((Map<?, ?>)parsed).get("time")).longValue() == time) {
        Object message = ((Map<?, ?>)parsed).get("message");
        return message != null ? message.toString() : "";
      }
    } catch (IOException ex) {
      // No answer yet
    } catch (RuntimeException ex) {
      // An answer being written
    }
    return null;
  }

  /**
   * What the application does when the supervisor asks.
   */
  public interface RequestHandler {
    /**
     * Quits the application, or returns why it can't: homes with changes that aren't saved.
     */
    String quit();

    /**
     * Opens homes in their windows, or returns why it can't.
     */
    String open(List<String> homes);
  }

  /**
   * Watches the requests written in the application folder after this call, and answers them
   * as long as the user allows clients to update and restart the application.
   */
  public static void watchRequests(final File folder, final RequestHandler handler) {
    final long startTime = System.currentTimeMillis();
    Thread thread = new Thread("Sweet Home 3D supervisor requests") {
        @Override
        public void run() {
          File requestFile = new File(folder, REQUEST_FILE);
          long handledTime = startTime;
          while (true) {
            try {
              Thread.sleep(REQUEST_CHECK_PERIOD);
            } catch (InterruptedException ex) {
              return;
            }
            if (!requestFile.isFile() || requestFile.lastModified() < startTime - 2000) {
              continue;
            }
            try {
              Object parsed = JSONParser.parse(readText(requestFile));
              if (!(parsed instanceof Map) || !(((Map<?, ?>)parsed).get("time") instanceof Number)) {
                continue;
              }
              final Map<?, ?> request = (Map<?, ?>)parsed;
              final long requestTime = ((Number)request.get("time")).longValue();
              if (requestTime <= handledTime) {
                continue;
              }
              handledTime = requestTime;
              final String [] message = new String [1];
              if (!isUpdateAllowed(folder)) {
                message [0] = "The user didn't allow Claude to update and restart Sweet Home 3D";
              } else {
                final List<String> homes = new ArrayList<String>();
                if (request.get("homes") instanceof List) {
                  for (Object home : (List<?>)request.get("homes")) {
                    if (home instanceof String) {
                      homes.add((String)home);
                    }
                  }
                }
                java.awt.EventQueue.invokeAndWait(new Runnable() {
                    public void run() {
                      message [0] = "quit".equals(request.get("action")) ? handler.quit()
                          : "open".equals(request.get("action")) ? handler.open(homes)
                          : "Unknown request";
                    }
                  });
              }
              Map<String, Object> response = new LinkedHashMap<String, Object>();
              response.put("time", Long.valueOf(requestTime));
              response.put("ok", Boolean.valueOf(message [0] == null));
              response.put("message", message [0] != null ? message [0] : "");
              writeText(new File(folder, RESPONSE_FILE), JSONParser.toJSON(response));
            } catch (IOException ex) {
              // Read at the next check
            } catch (RuntimeException ex) {
              // A request being written
            } catch (InterruptedException ex) {
              return;
            } catch (java.lang.reflect.InvocationTargetException ex) {
              // The application keeps running
            }
          }
        }
      };
    thread.setDaemon(true);
    thread.start();
  }

  // ---- What to tell the user ----

  /**
   * Returns what the supervisor left to tell the user, and forgets it, or <code>null</code>.
   */
  public static String takeNotice(File folder) {
    File file = new File(folder, NOTICE_FILE);
    try {
      String notice = readText(file).trim();
      file.delete();
      return notice.length() > 0 ? notice : null;
    } catch (IOException ex) {
      return null;
    }
  }

  public static void writeNotice(File folder, String notice) {
    try {
      writeText(new File(folder, NOTICE_FILE), notice);
    } catch (IOException ex) {
      // Not told
    }
  }

  // ---- Files ----

  static String readText(File file) throws IOException {
    InputStream in = new FileInputStream(file);
    try {
      return new String(readFully(in), "UTF-8");
    } finally {
      in.close();
    }
  }

  static void writeText(File file, String text) throws IOException {
    OutputStream out = new FileOutputStream(file);
    try {
      out.write(text.getBytes("UTF-8"));
    } finally {
      out.close();
    }
  }

  static byte [] readFully(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte [] buffer = new byte [8192];
    for (int count; (count = in.read(buffer)) > 0; ) {
      out.write(buffer, 0, count);
    }
    return out.toByteArray();
  }
}

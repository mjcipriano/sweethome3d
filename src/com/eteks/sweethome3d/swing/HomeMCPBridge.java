/*
 * HomeMCPBridge.java
 *
 * Sweet Home 3D, Copyright (c) 2024 Space Mushrooms <info@sweethome3d.com>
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

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.eteks.sweethome3d.tools.OperatingSystem;
import com.eteks.sweethome3d.viewcontroller.HomeMCPHandler;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * A program that MCP clients such as Claude Desktop or Claude Code launch to
 * reach the {@linkplain HomeMCPServer MCP server} of the home open in Sweet Home 3D.
 * It speaks MCP on its standard input and output (one JSON-RPC message per line)
 * and forwards the messages to the server, whose port and token it reads in the
 * application folder: the client configuration contains no secret and stays valid
 * whatever port the server gets. While no server runs, it answers the handshake
 * and the list of tools itself, and tool calls explain how to start the server.
 * @author Sweet Home 3D
 */
public class HomeMCPBridge {
  /** The name of this server in the configuration of clients. */
  public static final String SERVER_NAME = "sweethome3d";
  /** The name of the launcher of this program in packaged applications. */
  public static final String LAUNCHER_NAME = "sweethome3d-mcp";

  private static final String FOLDER_OPTION = "--folder";
  /** The option that gives the folder where the versions of the application are installed side by side. */
  private static final String INSTALL_OPTION = "--install";
  /** The option that runs one tool of the supervisor and prints its answer, without any client. */
  private static final String CALL_OPTION = "--call";
  private static final String STOP_FILE = "mcp-bridge-stop";
  private static final int    STOP_CHECK_PERIOD = 2000;
  private static final int    CONNECT_TIMEOUT = 3000;
  private static final long   TOOLS_CHECK_PERIOD = Long.getLong("com.eteks.sweethome3d.mcp.toolsCheckPeriod", 15000);
  private static final String TOOLS_LIST_REQUEST = "{\"jsonrpc\":\"2.0\",\"id\":\"sweethome3d-bridge-tools\",\"method\":\"tools/list\"}";
  // Rendering a picture of a large home takes a while
  private static final int    READ_TIMEOUT = 15 * 60 * 1000;

  private HomeMCPBridge() {
    // Program and utility class
  }

  public static void main(String [] args) throws IOException {
    File folder = null;
    File installRoot = null;
    String calledTool = null;
    String calledArguments = null;
    for (int i = 0; i < args.length - 1; i++) {
      if (FOLDER_OPTION.equals(args [i])) {
        folder = new File(args [i + 1]);
      } else if (INSTALL_OPTION.equals(args [i])) {
        installRoot = new File(args [i + 1]);
      } else if (CALL_OPTION.equals(args [i])) {
        calledTool = args [i + 1];
        calledArguments = i + 2 < args.length ? args [i + 2] : "{}";
      }
    }
    if (folder == null) {
      folder = OperatingSystem.getDefaultApplicationFolder();
    }
    // The standard output carries the protocol only
    OutputStream out = new FileOutputStream(java.io.FileDescriptor.out);
    AppSupervisor supervisor = new AppSupervisor(folder, installRoot);
    if (calledTool != null) {
      // One tool of the supervisor, as the application runs it for the user
      Object arguments;
      try {
        arguments = JSONParser.parse(calledArguments);
      } catch (RuntimeException ex) {
        arguments = null;
      }
      @SuppressWarnings("unchecked")
      Map<String, Object> result = supervisor.callTool(calledTool,
          arguments instanceof Map ? (Map<String, Object>)arguments : new LinkedHashMap<String, Object>());
      out.write((JSONParser.toJSON(result) + "\n").getBytes("UTF-8"));
      out.flush();
      System.exit(Boolean.TRUE.equals(result.get("isError")) ? 1 : 0);
    }
    stopWhenRequested(folder, System.currentTimeMillis());
    run(System.in, out, folder, supervisor);
  }

  /**
   * Asks the programs launched by clients for the application of <code>folder</code> to stop.
   * A running program keeps the folder it was installed in busy: under Windows that folder
   * can't be deleted nor replaced by a new version while a client runs it.
   */
  public static void requestStop(File folder) throws IOException {
    File file = new File(folder, STOP_FILE);
    FileOutputStream out = new FileOutputStream(file);
    try {
      out.write(String.valueOf(System.currentTimeMillis()).getBytes("UTF-8"));
    } finally {
      out.close();
    }
  }

  /**
   * Returns <code>true</code> if the programs started before <code>startTime</code>
   * were asked to stop.
   */
  public static boolean isStopRequested(File folder, long startTime) {
    File file = new File(folder, STOP_FILE);
    if (!file.isFile()) {
      return false;
    }
    try {
      FileInputStream in = new FileInputStream(file);
      try {
        return Long.parseLong(new String(readFully(in), "UTF-8").trim()) >= startTime;
      } finally {
        in.close();
      }
    } catch (IOException ex) {
      return false;
    } catch (NumberFormatException ex) {
      return false;
    }
  }

  private static void stopWhenRequested(final File folder, final long startTime) {
    Thread thread = new Thread("Sweet Home 3D MCP bridge stop") {
        @Override
        public void run() {
          while (!isStopRequested(folder, startTime)) {
            try {
              Thread.sleep(STOP_CHECK_PERIOD);
            } catch (InterruptedException ex) {
              return;
            }
          }
          System.exit(0);
        }
      };
    thread.setDaemon(true);
    thread.start();
  }

  /**
   * Forwards the messages read on <code>in</code> to the server recorded in
   * <code>folder</code> and writes its answers on <code>out</code>, until <code>in</code> ends.
   */
  public static void run(InputStream in, OutputStream out, File folder) throws IOException {
    run(in, out, folder, null);
  }

  /**
   * Forwards messages as {@link #run(InputStream, OutputStream, File)} does, and answers itself the
   * tools of <code>supervisor</code>, which launch, restart and update the application: they work
   * when no server runs.
   * @param supervisor the supervisor of the application, or <code>null</code>
   */
  public static void run(InputStream in, OutputStream out, File folder, AppSupervisor supervisor) throws IOException {
    BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
    // The tools the client was given, to tell it when the server has other ones: the ones of a
    // new version of the application, or the ones of this program when it answered while no server ran
    Object knownTools = null;
    // The tools the client read itself, which stay the ones it sends arguments for until it reads them again
    Object clientTools = null;
    boolean staleNoteGiven = false;
    long lastCheckTime = 0;
    // The home the tools of the client last worked on, to tell it when an other one answers
    String [] servedHome = {null};
    // What the client creates to try things out is closed when it goes away
    String sessionId = java.util.UUID.randomUUID().toString();
    for (String line; (line = reader.readLine()) != null; ) {
      if (line.trim().length() == 0) {
        continue;
      }
      String response = supervisor != null ? handleSupervisorTool(line, supervisor) : null;
      boolean supervisorTool = response != null;
      if (response == null) {
        response = forward(line, folder, servedHome, sessionId);
        if (supervisor != null && line.indexOf("\"tools/list\"") >= 0) {
          response = addSupervisorTools(response);
        }
      }
      if (supervisorTool) {
        // The application may have been started again, in an other version: the home and the tools are read again
        servedHome [0] = null;
        lastCheckTime = 0;
      }
      // The tools of the server are compared with the ones the client has: after a tool of the supervisor,
      // which may have started an other version, and from time to time
      boolean toolsChanged = false;
      if (line.indexOf("\"tools/list\"") < 0 && knownTools != null
          && System.currentTimeMillis() - lastCheckTime >= TOOLS_CHECK_PERIOD) {
        lastCheckTime = System.currentTimeMillis();
        Object tools = getTools(supervisor != null
            ? addSupervisorTools(forward(TOOLS_LIST_REQUEST, folder)) : forward(TOOLS_LIST_REQUEST, folder));
        if (tools != null && !tools.equals(knownTools)) {
          knownTools = tools;
          toolsChanged = true;
        }
      }
      if (response != null && clientTools != null && knownTools != null && !knownTools.equals(clientTools)
          && line.indexOf("\"tools/call\"") >= 0) {
        // The client was told that the tools changed and didn't read them again: it may drop the arguments it doesn't know
        String staleResponse = addStaleToolsNote(response, line, clientTools, knownTools, !staleNoteGiven);
        staleNoteGiven |= staleResponse != response;
        response = staleResponse;
      }
      if (response != null) {
        // One message per line
        out.write(response.replace('\n', ' ').replace('\r', ' ').getBytes("UTF-8"));
        out.write('\n');
        out.flush();
      }
      if (line.indexOf("\"tools/list\"") >= 0) {
        knownTools = getTools(response);
        clientTools = knownTools;
        staleNoteGiven = false;
      } else if (toolsChanged) {
        out.write("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/tools/list_changed\"}\n".getBytes("UTF-8"));
        out.flush();
      }
    }
    // The client went away: the scratch homes of its session are closed
    forward("{\"jsonrpc\":\"2.0\",\"method\":\"" + HomeMCPHandler.SESSION_ENDED_METHOD + "\"}", folder, null, sessionId);
  }

  /**
   * Returns the answer of the supervisor to <code>message</code> if it calls one of its tools,
   * or <code>null</code> if the message isn't for it.
   */
  @SuppressWarnings("unchecked")
  static String handleSupervisorTool(String message, AppSupervisor supervisor) {
    if (message.indexOf("\"app_") < 0) {
      return null;
    }
    try {
      Object parsed = JSONParser.parse(message);
      if (parsed instanceof Map && "tools/call".equals(((Map<?, ?>)parsed).get("method"))
          && ((Map<?, ?>)parsed).get("params") instanceof Map && ((Map<?, ?>)parsed).containsKey("id")) {
        Map<String, Object> params = (Map<String, Object>)((Map<?, ?>)parsed).get("params");
        if (params.get("name") instanceof String && AppSupervisor.isTool((String)params.get("name"))) {
          Map<String, Object> response = new LinkedHashMap<String, Object>();
          response.put("jsonrpc", "2.0");
          response.put("id", ((Map<?, ?>)parsed).get("id"));
          response.put("result", supervisor.callTool((String)params.get("name"),
              params.get("arguments") instanceof Map ? (Map<String, Object>)params.get("arguments") : null));
          return JSONParser.toJSON(response);
        }
      }
    } catch (RuntimeException ex) {
      // Not a message to read
    }
    return null;
  }

  /**
   * Returns the answer to a <code>tools/list</code> request with the tools of the supervisor added to it.
   */
  @SuppressWarnings("unchecked")
  static String addSupervisorTools(String response) {
    if (response == null) {
      return null;
    }
    try {
      Object parsed = JSONParser.parse(response);
      if (parsed instanceof Map && ((Map<?, ?>)parsed).get("result") instanceof Map
          && ((Map<?, ?>)((Map<?, ?>)parsed).get("result")).get("tools") instanceof List) {
        List<Object> tools = (List<Object>)((Map<?, ?>)((Map<?, ?>)parsed).get("result")).get("tools");
        for (Object tool : tools) {
          if (tool instanceof Map && AppSupervisor.isTool(String.valueOf(((Map<?, ?>)tool).get("name")))) {
            return response;
          }
        }
        tools.addAll(AppSupervisor.getTools());
        return JSONParser.toJSON(parsed);
      }
    } catch (RuntimeException ex) {
      // Not an answer to read
    }
    return response;
  }

  /**
   * Returns the names of the arguments of each tool of a list of tools.
   */
  private static Map<String, List<String>> getToolArguments(Object tools) {
    Map<String, List<String>> arguments = new LinkedHashMap<String, List<String>>();
    if (tools instanceof List) {
      for (Object tool : (List<?>)tools) {
        if (tool instanceof Map && ((Map<?, ?>)tool).get("name") != null) {
          List<String> names = new java.util.ArrayList<String>();
          Object schema = ((Map<?, ?>)tool).get("inputSchema");
          if (schema instanceof Map && ((Map<?, ?>)schema).get("properties") instanceof Map) {
            for (Object name : ((Map<?, ?>)((Map<?, ?>)schema).get("properties")).keySet()) {
              names.add(String.valueOf(name));
            }
          }
          arguments.put(String.valueOf(((Map<?, ?>)tool).get("name")), names);
        }
      }
    }
    return arguments;
  }

  /**
   * Returns the answer to a tool call with a note added when the client still uses a list of tools
   * older than the one of the server: the arguments the tool called got since, which the client may
   * not send, and the first time the tools it doesn't know.
   * @param first <code>true</code> to tell it whatever the tool called
   */
  @SuppressWarnings("unchecked")
  public static String addStaleToolsNote(String response, String request, Object clientTools, Object currentTools, boolean first) {
    try {
      Object parsedRequest = JSONParser.parse(request);
      Object parsed = JSONParser.parse(response);
      if (!(parsedRequest instanceof Map) || !(((Map<?, ?>)parsedRequest).get("params") instanceof Map)
          || !(parsed instanceof Map) || !(((Map<?, ?>)parsed).get("result") instanceof Map)
          || !(((Map<?, ?>)((Map<?, ?>)parsed).get("result")).get("content") instanceof List)) {
        return response;
      }
      String toolName = String.valueOf(((Map<?, ?>)((Map<?, ?>)parsedRequest).get("params")).get("name"));
      Map<String, List<String>> clientArguments = getToolArguments(clientTools);
      Map<String, List<String>> currentArguments = getToolArguments(currentTools);
      List<String> newArguments = new java.util.ArrayList<String>();
      if (currentArguments.get(toolName) != null && clientArguments.get(toolName) != null) {
        newArguments.addAll(currentArguments.get(toolName));
        newArguments.removeAll(clientArguments.get(toolName));
      }
      List<String> newTools = new java.util.ArrayList<String>(currentArguments.keySet());
      newTools.removeAll(clientArguments.keySet());
      if (newArguments.isEmpty() && !first) {
        return response;
      }
      StringBuilder note = new StringBuilder("Note: Sweet Home 3D was updated and its tools changed since this client read their "
          + "list. The client was told and didn't read it again, so it may not send the arguments it doesn't know: ");
      if (!newArguments.isEmpty()) {
        note.append(toolName).append(" now also takes ").append(newArguments).append(", and if you gave one of them it may not have "
            + "reached Sweet Home 3D. ");
      }
      if (first && !newTools.isEmpty()) {
        note.append("New tools: ").append(newTools).append(". ");
      }
      note.append("Quit and start the client again (Claude Desktop, or the terminal of Claude Code) to get them. Until then, "
          + "apply_commands takes every command with all its keys: {\"action\":\"set_plan_preset\",\"xray_walls\":true} "
          + "makes the next pictures X-ray ones, and {\"action\":\"help\",\"command\":\"<name>\"} gives the keys of a command.");
      Map<String, Object> text = new LinkedHashMap<String, Object>();
      text.put("type", "text");
      text.put("text", note.toString());
      ((List<Object>)((Map<?, ?>)((Map<?, ?>)parsed).get("result")).get("content")).add(text);
      return JSONParser.toJSON(parsed);
    } catch (RuntimeException ex) {
      return response;
    }
  }

  /**
   * Returns the tools listed by the answer to a <code>tools/list</code> request, or <code>null</code>.
   */
  public static Object getTools(String response) {
    if (response != null) {
      try {
        Object parsed = com.eteks.sweethome3d.viewcontroller.JSONParser.parse(response);
        if (parsed instanceof java.util.Map && ((java.util.Map<?, ?>)parsed).get("result") instanceof java.util.Map) {
          return ((java.util.Map<?, ?>)((java.util.Map<?, ?>)parsed).get("result")).get("tools");
        }
      } catch (IllegalArgumentException ex) {
        // Not an answer to read
      }
    }
    return null;
  }

  /**
   * Returns the answer of the server to <code>message</code>, or the answer
   * given in its place if it can't be reached.
   */
  static String forward(String message, File folder) {
    return forward(message, folder, null);
  }

  /**
   * Returns the answer of the server to <code>message</code>, or the answer
   * given in its place if it can't be reached.
   * @param servedHome the identifier of the home that the tools called by the client last
   *          worked on, in an array of one item updated by this method, or <code>null</code>.
   *          It's sent to the server, which refuses a tool call meant for an other home:
   *          when the window of a home is closed, the server of an other home takes its
   *          place, where the ids the client knows designate other items.
   */
  static String forward(String message, File folder, String [] servedHome) {
    return forward(message, folder, servedHome, null);
  }

  /**
   * Returns the answer of the server to <code>message</code> as {@link #forward(String, File, String [])}
   * does, for the session of a client identified by <code>sessionId</code>.
   */
  static String forward(String message, File folder, String [] servedHome, String sessionId) {
    String calledTool = servedHome != null ? getCalledTool(message) : null;
    String token = HomeMCPServer.readToken(folder);
    int port = HomeMCPServer.readPort(folder);
    String reason = "Sweet Home 3D isn't sharing a home: in Sweet Home 3D, open the home and choose "
        + "Tools > Claude MCP server..., then Start server. Then try again. "
        + "If this server has the tool app_launch, it starts Sweet Home 3D and opens homes (app_status tells what runs).";
    if (token != null) {
      try {
        HttpURLConnection connection = (HttpURLConnection)new URL("http://127.0.0.1:"
            + (port > 0 ? port : HomeMCPServer.getConfiguredPort()) + HomeMCPServer.ENDPOINT_PATH).openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT);
        connection.setReadTimeout(READ_TIMEOUT);
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Authorization", "Bearer " + token);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "application/json, text/event-stream");
        if (calledTool != null && servedHome [0] != null) {
          connection.setRequestProperty(HomeMCPServer.EXPECTED_HOME_HEADER, servedHome [0]);
        }
        if (sessionId != null) {
          connection.setRequestProperty(HomeMCPServer.SESSION_HEADER, sessionId);
        }
        OutputStream body = connection.getOutputStream();
        try {
          body.write(message.getBytes("UTF-8"));
        } finally {
          body.close();
        }
        int status = connection.getResponseCode();
        if (status == 200) {
          InputStream response = connection.getInputStream();
          try {
            String answer = new String(readFully(response), "UTF-8");
            if (calledTool != null) {
              // The home chosen by the client itself is the one of the server that answers next
              servedHome [0] = HomeMCPHandler.isHomeChoiceTool(calledTool) && !isToolError(answer)
                  ? null
                  : connection.getHeaderField(HomeMCPServer.HOME_HEADER);
            }
            return answer;
          } finally {
            response.close();
          }
        } else if (status == 202 || status == 204) {
          return null;
        }
        String cause = "";
        InputStream errorStream = connection.getErrorStream();
        if (errorStream != null) {
          try {
            cause = new String(readFully(errorStream), "UTF-8").trim();
          } finally {
            errorStream.close();
          }
        }
        reason = "The server of Sweet Home 3D refused the request (HTTP " + status
            + (cause.length() > 0 ? ": " + (cause.length() > 300 ? cause.substring(0, 300) : cause) : "") + "). "
            + (status == 500
                ? "This is an error of Sweet Home 3D with this call, which starting the server again won't fix."
                : "Stop and start it again from Tools > Claude MCP server... in Sweet Home 3D.");
      } catch (IOException ex) {
        // No server listens: answered below
      }
    }
    return HomeMCPHandler.handleOffline(message,
        System.getProperty("com.eteks.sweethome3d.applicationVersion", ""), reason);
  }

  /**
   * Returns the name of the tool called by the given message, or <code>null</code>
   * if it isn't the call of one tool.
   */
  private static String getCalledTool(String message) {
    try {
      Object parsed = com.eteks.sweethome3d.viewcontroller.JSONParser.parse(message);
      if (parsed instanceof java.util.Map && "tools/call".equals(((java.util.Map<?, ?>)parsed).get("method"))
          && ((java.util.Map<?, ?>)parsed).get("params") instanceof java.util.Map) {
        Object name = ((java.util.Map<?, ?>)((java.util.Map<?, ?>)parsed).get("params")).get("name");
        return name instanceof String ? (String)name : null;
      }
    } catch (RuntimeException ex) {
      // Not a message to read
    }
    return null;
  }

  /**
   * Returns <code>true</code> if the given answer to a tool call is an error.
   */
  private static boolean isToolError(String answer) {
    try {
      Object parsed = com.eteks.sweethome3d.viewcontroller.JSONParser.parse(answer);
      if (parsed instanceof java.util.Map && ((java.util.Map<?, ?>)parsed).get("result") instanceof java.util.Map) {
        return Boolean.TRUE.equals(((java.util.Map<?, ?>)((java.util.Map<?, ?>)parsed).get("result")).get("isError"));
      }
    } catch (RuntimeException ex) {
      // Not an answer to read
    }
    return true;
  }

  private static byte [] readFully(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte [] buffer = new byte [8192];
    for (int count; (count = in.read(buffer)) > 0; ) {
      out.write(buffer, 0, count);
    }
    return out.toByteArray();
  }

  // ---- Client configuration ----

  /**
   * Returns the command that launches this program for the given application
   * <code>folder</code>: the launcher installed with the application if there's one,
   * otherwise the Java runtime and the classes of this application.
   */
  public static List<String> getCommand(File folder) {
    // An application installed for updates is reached through the copy that no update replaces
    File installRoot = AppSupervisor.getInstallRootOfRunningImage();
    List<String> installedCommand = installRoot != null
        ? AppSupervisor.getInstalledBridgeCommand(installRoot, new File(getRealPath(folder))) : null;
    if (installedCommand != null) {
      return installedCommand;
    }
    List<String> command = new ArrayList<String>();
    String applicationPath = System.getProperty("jpackage.app-path");
    File launcher = null;
    if (applicationPath != null) {
      launcher = new File(new File(applicationPath).getParentFile(),
          LAUNCHER_NAME + (OperatingSystem.isWindows() ? ".exe" : ""));
    }
    if (launcher != null && launcher.isFile()) {
      command.add(launcher.getAbsolutePath());
    } else {
      command.add(new File(new File(System.getProperty("java.home"), "bin"),
          OperatingSystem.isWindows() ? "java.exe" : "java").getAbsolutePath());
      command.add("-Djava.awt.headless=true");
      command.add("-cp");
      command.add(getClassPath());
      command.add(HomeMCPBridge.class.getName());
    }
    command.add(FOLDER_OPTION);
    command.add(getRealPath(folder));
    return command;
  }

  /**
   * Returns the path of <code>folder</code> without the links it goes through
   * (under Windows, "Application Data" is a legacy link to AppData\Roaming).
   */
  private static String getRealPath(File folder) {
    try {
      return folder.toPath().toRealPath().toString();
    } catch (IOException ex) {
      return folder.getAbsolutePath();
    } catch (RuntimeException ex) {
      return folder.getAbsolutePath();
    }
  }

  private static String getClassPath() {
    try {
      java.security.CodeSource source = HomeMCPBridge.class.getProtectionDomain().getCodeSource();
      if (source != null && source.getLocation() != null && "file".equals(source.getLocation().getProtocol())) {
        return new File(source.getLocation().toURI()).getAbsolutePath();
      }
    } catch (Exception ex) {
      // Use the class path below
    }
    // The classes of the application are in the first entry of the class path
    String classPath = System.getProperty("java.class.path", "");
    int separator = classPath.indexOf(File.pathSeparatorChar);
    return new File(separator > 0 ? classPath.substring(0, separator) : classPath).getAbsolutePath();
  }

  /**
   * Returns the command line that registers this program in Claude Code.
   */
  public static String getClaudeCodeCommandLine(File folder) {
    StringBuilder line = new StringBuilder("claude mcp add --scope user " + SERVER_NAME + " --");
    for (String argument : getCommand(folder)) {
      line.append(' ').append(argument.indexOf(' ') >= 0 ? '"' + argument + '"' : argument);
    }
    return line.toString();
  }

  /**
   * Registers this program in Claude Code with its <code>claude</code> command.
   * @throws IOException if the command isn't installed or fails
   */
  public static void installInClaudeCode(File folder) throws IOException {
    installInClaudeCode(getCommand(folder));
  }

  /**
   * Registers in Claude Code the given command that launches this program.
   */
  public static void installInClaudeCode(List<String> bridgeCommand) throws IOException {
    // An entry with the same name would make the registration fail
    runClaude(Arrays.asList("mcp", "remove", "--scope", "user", SERVER_NAME));
    List<String> arguments = new ArrayList<String>(Arrays.asList("mcp", "add", "--scope", "user", SERVER_NAME, "--"));
    arguments.addAll(bridgeCommand);
    int status = runClaude(arguments);
    if (status != 0) {
      throw new IOException("the claude command failed (exit code " + status + ")");
    }
  }

  private static int runClaude(List<String> arguments) throws IOException {
    List<String> command = new ArrayList<String>();
    if (OperatingSystem.isWindows()) {
      // claude is a command script under Windows
      command.addAll(Arrays.asList("cmd.exe", "/c", "claude"));
    } else {
      command.add("claude");
    }
    command.addAll(arguments);
    ProcessBuilder builder = new ProcessBuilder(command);
    builder.redirectErrorStream(true);
    Process process = builder.start();
    process.getOutputStream().close();
    readFully(process.getInputStream());
    try {
      return process.waitFor();
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new IOException("interrupted");
    }
  }

  /**
   * Returns the configuration files of Claude Desktop, existing or not, for
   * the user of this computer: an empty list if Claude Desktop doesn't seem to
   * be installed. Under Windows there may be more than one, as the place where
   * Claude Desktop keeps its settings depends on how it was installed.
   */
  public static List<File> getClaudeDesktopConfigFiles() {
    return getClaudeDesktopConfigFiles(System.getProperty("user.home"),
        System.getenv("LOCALAPPDATA"), System.getenv("APPDATA"), System.getenv("XDG_CONFIG_HOME"),
        OperatingSystem.isWindows(), OperatingSystem.isMacOSX());
  }

  /**
   * Returns the configuration files of Claude Desktop found from the given folders.
   */
  public static List<File> getClaudeDesktopConfigFiles(String home, String localAppData, String appData,
                                                       String configHome, boolean windows, boolean macOSX) {
    List<File> folders = new ArrayList<File>();
    if (windows) {
      if (localAppData == null) {
        localAppData = home + File.separator + "AppData" + File.separator + "Local";
      }
      // The settings of the current installer: Claude-Data\claude_<id>
      File [] dataFolders = new File(localAppData, "Claude-Data").listFiles();
      if (dataFolders != null) {
        for (File dataFolder : dataFolders) {
          if (dataFolder.getName().toLowerCase().startsWith("claude")) {
            folders.add(dataFolder);
          }
        }
      }
      // Installed from the store, Claude Desktop keeps its settings in its package folder
      File [] packages = new File(localAppData, "Packages").listFiles();
      if (packages != null) {
        for (File packageFolder : packages) {
          if (packageFolder.getName().startsWith("Claude_")) {
            folders.add(new File(packageFolder, "LocalCache" + File.separator + "Roaming" + File.separator + "Claude"));
          }
        }
      }
      folders.add(new File(appData != null ? appData : home + File.separator + "AppData" + File.separator + "Roaming", "Claude"));
    } else if (macOSX) {
      folders.add(new File(home, "Library/Application Support/Claude"));
    } else {
      folders.add(new File(configHome != null && configHome.length() > 0 ? configHome : home + "/.config", "Claude"));
    }
    // Every folder that exists: which one an installed Claude Desktop reads can't be told from here
    List<File> files = new ArrayList<File>();
    for (File folder : folders) {
      if (folder.isDirectory()) {
        files.add(new File(folder, "claude_desktop_config.json"));
      }
    }
    return files;
  }

  /**
   * Registers this program in the configuration files of Claude Desktop, keeping
   * their other settings and a copy of each previous file.
   * @return the modified files
   * @throws IOException if Claude Desktop isn't installed or no configuration could be changed
   */
  public static List<File> installInClaudeDesktop(File folder) throws IOException {
    return installInClaudeDesktop(folder, getClaudeDesktopConfigFiles());
  }

  /**
   * Registers this program in the given configuration files.
   */
  public static List<File> installInClaudeDesktop(File folder, List<File> configFiles) throws IOException {
    return installInClaudeDesktop(getCommand(folder), configFiles);
  }

  /**
   * Registers in the given configuration files the given command that launches this program.
   */
  public static List<File> installInClaudeDesktop(List<String> bridgeCommand, List<File> configFiles) throws IOException {
    if (configFiles.isEmpty()) {
      throw new IOException("Claude Desktop doesn't seem to be installed for this user");
    }
    List<File> modifiedFiles = new ArrayList<File>();
    IOException failure = null;
    for (File configFile : configFiles) {
      try {
        String config = null;
        if (configFile.isFile()) {
          InputStream in = new FileInputStream(configFile);
          try {
            config = new String(readFully(in), "UTF-8");
          } finally {
            in.close();
          }
        }
        String newConfig = mergeClaudeDesktopConfig(config, bridgeCommand);
        if (config != null) {
          write(new File(configFile.getPath() + ".before-sweethome3d"), config);
        }
        write(configFile, newConfig);
        modifiedFiles.add(configFile);
      } catch (IOException ex) {
        failure = new IOException(configFile + ": " + ex.getMessage());
      }
    }
    if (modifiedFiles.isEmpty()) {
      throw failure;
    }
    return modifiedFiles;
  }

  private static void write(File file, String text) throws IOException {
    OutputStream out = new FileOutputStream(file);
    try {
      out.write(text.getBytes("UTF-8"));
    } finally {
      out.close();
    }
  }

  /**
   * Returns the configuration of Claude Desktop <code>config</code> (which may be
   * <code>null</code> or empty) with the entry that launches <code>command</code>.
   * @throws IOException if <code>config</code> isn't a JSON object
   */
  @SuppressWarnings("unchecked")
  public static String mergeClaudeDesktopConfig(String config, List<String> command) throws IOException {
    Map<String, Object> root;
    if (config == null || config.trim().length() == 0) {
      root = new LinkedHashMap<String, Object>();
    } else {
      Object parsed;
      try {
        // Without the byte order mark some editors add
        parsed = JSONParser.parse(config.charAt(0) == (char)0xFEFF ? config.substring(1) : config);
      } catch (RuntimeException ex) {
        parsed = null;
      }
      if (!(parsed instanceof Map)) {
        throw new IOException("the configuration file of Claude Desktop isn't valid JSON; it was left unchanged");
      }
      root = (Map<String, Object>)parsed;
    }
    Map<String, Object> servers = root.get("mcpServers") instanceof Map
        ? (Map<String, Object>)root.get("mcpServers")
        : new LinkedHashMap<String, Object>();
    Map<String, Object> server = new LinkedHashMap<String, Object>();
    server.put("command", command.get(0));
    server.put("args", new ArrayList<Object>(command.subList(1, command.size())));
    servers.put(SERVER_NAME, server);
    root.put("mcpServers", servers);
    StringBuilder json = new StringBuilder();
    appendIndented(json, root, "");
    return json.append('\n').toString();
  }

  private static void appendIndented(StringBuilder json, Object value, String indent) {
    if (value instanceof Map && !((Map<?, ?>)value).isEmpty()) {
      json.append("{\n");
      int i = 0;
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)value).entrySet()) {
        json.append(indent).append("  ").append(JSONParser.toJSONString(String.valueOf(entry.getKey()))).append(": ");
        appendIndented(json, entry.getValue(), indent + "  ");
        json.append(++i < ((Map<?, ?>)value).size() ? ",\n" : "\n");
      }
      json.append(indent).append('}');
    } else if (value instanceof List && !((List<?>)value).isEmpty()) {
      json.append("[\n");
      int i = 0;
      for (Object item : (List<?>)value) {
        json.append(indent).append("  ");
        appendIndented(json, item, indent + "  ");
        json.append(++i < ((List<?>)value).size() ? ",\n" : "\n");
      }
      json.append(indent).append(']');
    } else {
      json.append(JSONParser.toJSON(value));
    }
  }
}

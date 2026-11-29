/*
 * FakeApplication.java 29 nov. 2026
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
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * A program that stands for Sweet Home 3D in the tests of {@link AppSupervisor}: packed alone in a
 * JAR file named as a release, it records its process, answers on the port of the MCP server, tells
 * its homes, quits and opens homes when it's asked, as the application does. It depends on no other
 * class of this project, and reads its version and its behavior in the file <code>fake.properties</code>
 * of its JAR file: <code>behavior=crash</code> ends at once, as a release that doesn't start.
 */
public class FakeApplication implements HttpHandler {
  private final File         folder;
  private final String       version;
  private final List<String> homes = new ArrayList<String>();
  private boolean            served;
  private boolean            saving;

  private FakeApplication(File folder, String version) {
    this.folder = folder;
    this.version = version;
  }

  public static void main(String [] args) throws Exception {
    Properties properties = new Properties();
    InputStream in = FakeApplication.class.getResourceAsStream("/fake.properties");
    properties.load(in);
    in.close();
    File folder = new File(System.getProperty("fake.folder"));
    String version = properties.getProperty("version");
    if ("crash".equals(properties.getProperty("behavior"))) {
      System.out.println("This version doesn't start");
      System.exit(3);
    }
    FakeApplication application = new FakeApplication(folder, version);
    StringBuilder command = new StringBuilder();
    for (int i = 0; i < args.length; i++) {
      command.append(i > 0 ? " " : "").append(args [i]);
      if ("--restore-session".equals(args [i]) && i + 1 < args.length) {
        File sessionFile = new File(args [i + 1]);
        String session = read(sessionFile);
        sessionFile.delete();
        // What the tests look at
        write(new File(folder, "fake-session-" + version + ".json"), session);
        Matcher matcher = Pattern.compile("\"path\":\"([^\"]*)\"").matcher(session);
        while (matcher.find()) {
          application.homes.add(matcher.group(1));
        }
        application.served = session.contains("\"served\":true");
        application.saving = session.contains("\"saving\":true");
      }
    }
    write(new File(folder, "fake-arguments-" + version + ".txt"), command.toString());
    application.start();
  }

  private void start() throws Exception {
    HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
    server.createContext("/mcp", this);
    server.start();
    write(new File(this.folder, "mcp-token"), "0123456789abcdef0123456789abcdef");
    write(new File(this.folder, "mcp-port"), String.valueOf(server.getAddress().getPort()));
    long pid = Long.parseLong(java.lang.management.ManagementFactory.getRuntimeMXBean().getName().split("@") [0]);
    String running = "{\"pid\":" + pid + ",\"version\":\"" + this.version + "\",\"startTime\":" + System.currentTimeMillis()
        + ",\"background\":true,\"command\":[]}";
    write(new File(this.folder, "app-running.json"), running);
    long startTime = System.currentTimeMillis();
    long handledTime = startTime;
    File requestFile = new File(this.folder, "app-request.json");
    while (true) {
      Thread.sleep(100);
      if (!requestFile.isFile()) {
        continue;
      }
      String request;
      try {
        request = read(requestFile);
      } catch (IOException ex) {
        continue;
      }
      Matcher time = Pattern.compile("\"time\":(\\d+)").matcher(request);
      if (!time.find() || Long.parseLong(time.group(1)) <= handledTime) {
        continue;
      }
      handledTime = Long.parseLong(time.group(1));
      String message = "";
      if (request.contains("\"action\":\"quit\"")) {
        if (new File(this.folder, "fake-modified").isFile() && !new File(this.folder, "fake-saved").isFile()) {
          message = "Not quit: unsaved changes in " + this.homes;
        } else {
          new File(this.folder, "app-running.json").delete();
          write(new File(this.folder, "app-response.json"), "{\"time\":" + handledTime + ",\"ok\":true,\"message\":\"\"}");
          System.exit(0);
        }
      } else if (request.contains("\"action\":\"open\"")) {
        Matcher matcher = Pattern.compile("\"homes\":\\[(.*?)\\]").matcher(request);
        if (matcher.find()) {
          Matcher path = Pattern.compile("\"([^\"]*)\"").matcher(matcher.group(1));
          while (path.find()) {
            synchronized (this) {
              this.homes.add(path.group(1));
            }
          }
        }
      }
      write(new File(this.folder, "app-response.json"),
          "{\"time\":" + handledTime + ",\"ok\":" + (message.length() == 0) + ",\"message\":\"" + message + "\"}");
    }
  }

  public synchronized void handle(HttpExchange exchange) throws IOException {
    String request = new String(readFully(exchange.getRequestBody()), "UTF-8");
    String id = "\"sweethome3d-supervisor\"";
    Matcher idMatcher = Pattern.compile("\"id\":(\"[^\"]*\"|\\d+)").matcher(request);
    if (idMatcher.find()) {
      id = idMatcher.group(1);
    }
    String result;
    if (request.contains("\"method\":\"initialize\"")) {
      result = "{\"protocolVersion\":\"2025-03-26\",\"serverInfo\":{\"name\":\"sweethome3d\",\"version\":\"" + this.version + "\"}}";
    } else if (request.contains("\"method\":\"tools/list\"")) {
      // A tool named after the version: each version lists other tools
      result = "{\"tools\":[{\"name\":\"get_home\"},{\"name\":\"tool_of_" + this.version.replace('.', '_') + "\"}]}";
    } else if (request.contains("\"method\":\"sweethome3d/prepare_shutdown\"")) {
      boolean modified = new File(this.folder, "fake-modified").isFile() && !new File(this.folder, "fake-saved").isFile();
      // The user may have ticked "Allow saving" since the application started
      boolean savingAllowed = this.saving || new File(this.folder, "fake-allow-saving").isFile();
      StringBuilder homesText = new StringBuilder();
      for (String home : this.homes) {
        homesText.append(homesText.length() > 0 ? "," : "").append("{\"path\":\"").append(home).append("\",\"modified\":")
            .append(modified).append(",\"served\":true,\"editing\":true,\"saving\":").append(savingAllowed)
            .append(",\"webAccess\":false}");
      }
      if (modified && (request.contains("\"unsaved\":\"refuse\"") || !savingAllowed)) {
        result = "{\"ok\":false,\"blocking\":[\"" + (this.homes.isEmpty() ? "a home" : this.homes.get(0))
            + " has unsaved changes\"],\"homes\":[" + homesText + "]}";
      } else {
        String saved = "";
        if (modified) {
          write(new File(this.folder, "fake-saved"), request);
          saved = "\"" + this.homes.get(0) + "\"";
        }
        result = "{\"ok\":true,\"blocking\":[],\"homes\":[" + homesText + "],\"saved\":[" + saved + "]}";
      }
    } else if (request.contains("\"name\":\"list_homes\"")) {
      StringBuilder text = new StringBuilder("Homes open in Sweet Home 3D:");
      for (int i = 0; i < this.homes.size(); i++) {
        text.append("\\n").append(i + 1).append(". ").append(this.homes.get(i));
      }
      result = "{\"content\":[{\"type\":\"text\",\"text\":\"" + text + "\"}],\"isError\":false}";
    } else {
      result = "{\"content\":[{\"type\":\"text\",\"text\":\"fake\"}],\"isError\":false}";
    }
    byte [] data = ("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"result\":" + result + "}").getBytes("UTF-8");
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.getResponseHeaders().set("X-SweetHome3D-Home", "fake-home");
    exchange.sendResponseHeaders(200, data.length);
    OutputStream out = exchange.getResponseBody();
    out.write(data);
    out.close();
  }

  private static String read(File file) throws IOException {
    return new String(Files.readAllBytes(file.toPath()), "UTF-8");
  }

  private static void write(File file, String text) throws IOException {
    Files.write(file.toPath(), text.getBytes("UTF-8"));
  }

  private static byte [] readFully(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte [] buffer = new byte [8192];
    for (int count; (count = in.read(buffer)) > 0; ) {
      out.write(buffer, 0, count);
    }
    return out.toByteArray();
  }
}

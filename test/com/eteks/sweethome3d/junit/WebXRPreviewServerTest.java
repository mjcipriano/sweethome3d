package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.cert.X509Certificate;
import java.util.List;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.junit.Test;

import com.eteks.sweethome3d.plugin.webxr.WebXRPreviewServer;

/**
 * Verifies the WebXR preview server that lets a headset on the local network
 * (e.g. Meta Quest 2) view the exported home: it serves the export directory
 * over localhost HTTP and over HTTPS (WebXR needs a secure context away from
 * localhost), and refuses paths outside the export directory.
 */
public class WebXRPreviewServerTest {
  @Test
  public void testServesExportOverHttpAndHttps() throws Exception {
    File exportDir = createExportDir();
    WebXRPreviewServer server = new WebXRPreviewServer(exportDir);
    server.start();
    try {
      // Desktop preview over localhost HTTP
      String localUrl = server.getLocalUrl();
      assertTrue(localUrl, localUrl.startsWith("http://127.0.0.1:"));
      HttpURLConnection connection =
          (HttpURLConnection)new URL(localUrl).openConnection();
      assertEquals(200, connection.getResponseCode());
      String html = readBody(connection);
      assertTrue(html, html.contains("WEBXR-TEST-PAGE"));
      assertTrue(connection.getContentType(),
          connection.getContentType().startsWith("text/html"));

      connection = (HttpURLConnection)new URL(
          localUrl.replace("index.html", "scene.obj")).openConnection();
      assertEquals(200, connection.getResponseCode());
      assertTrue(readBody(connection).contains("v 0 0 0"));

      // Path traversal is refused
      File secret = new File(exportDir.getParentFile(), "secret.txt");
      writeFile(secret, "secret");
      try {
        connection = (HttpURLConnection)new URL(
            localUrl.replace("index.html", "..%2Fsecret.txt")).openConnection();
        assertEquals("Paths outside the export dir are not served",
            404, connection.getResponseCode());
      } finally {
        secret.delete();
      }

      // A sibling directory whose name starts with the export directory name
      // is outside the export directory too
      File sibling = new File(exportDir.getParentFile(), exportDir.getName() + "-sibling");
      sibling.mkdirs();
      writeFile(new File(sibling, "x.txt"), "secret");
      try {
        connection = (HttpURLConnection)new URL(localUrl.replace("index.html",
            "..%2F" + sibling.getName() + "%2Fx.txt")).openConnection();
        assertEquals("Sibling directories are not served", 404, connection.getResponseCode());
      } finally {
        deleteRecursively(sibling);
      }

      // HEAD requests give the size without the content
      connection = (HttpURLConnection)new URL(
          localUrl.replace("index.html", "scene.obj")).openConnection();
      connection.setRequestMethod("HEAD");
      assertEquals(200, connection.getResponseCode());
      assertEquals("v 0 0 0\n".length(), connection.getContentLength());

      // Headset path: HTTPS with the bundled self-signed certificate
      assertTrue("HTTPS server is running", server.getHttpsPort() > 0);
      HttpsURLConnection httpsConnection = (HttpsURLConnection)new URL(
          "https://127.0.0.1:" + server.getHttpsPort() + "/index.html").openConnection();
      trustSelfSigned(httpsConnection);
      assertEquals(200, httpsConnection.getResponseCode());
      assertTrue(readBody(httpsConnection).contains("WEBXR-TEST-PAGE"));

      // A stopped server doesn't answer anymore
      server.stop();
      try {
        ((HttpURLConnection)new URL(localUrl).openConnection()).getResponseCode();
        org.junit.Assert.fail("Stopped server still answers");
      } catch (IOException ex) {
        // Expected
      }
    } finally {
      server.stop();
      deleteRecursively(exportDir);
    }
  }

  /**
   * The viewer page reports the steps of a visit in a headset to the server,
   * which keeps them in a text file of limited size.
   */
  @Test
  public void testViewerReportsAreLogged() throws Exception {
    File exportDir = createExportDir();
    WebXRPreviewServer server = new WebXRPreviewServer(exportDir);
    server.start();
    try {
      String logUrl = server.getLocalUrl().replace("index.html", "log");
      assertEquals(204, post(logUrl, "VR session started\nsecond line\u0007"));
      String log = new String(java.nio.file.Files.readAllBytes(server.getLogFile().toPath()), "UTF-8");
      assertTrue(log, log.contains(" 127.0.0.1 VR session started\n    second line\n"));
      assertTrue(log, log.indexOf('\u0007') == -1);

      // Nothing else can be written, and a message is cut to a few kilobytes
      assertEquals(404, post(server.getLocalUrl(), "x"));
      assertEquals(404, post(logUrl.replace("/log", "/scene.obj"), "x"));
      char [] big = new char [100000];
      java.util.Arrays.fill(big, 'a');
      assertEquals(204, post(logUrl, new String(big)));
      assertTrue(server.getLogFile().length() < 5000);
      // The log stops growing once it is big enough
      for (int i = 0; i < 200; i++) {
        post(logUrl, new String(big));
      }
      assertTrue(String.valueOf(server.getLogFile().length()), server.getLogFile().length() < 520 * 1024);
    } finally {
      server.stop();
      deleteRecursively(exportDir);
    }
  }

  /**
   * The viewer page reads the review notes and stores them, and nothing else can.
   */
  @Test
  public void testReviewNotesAreStored() throws Exception {
    File exportDir = createExportDir();
    WebXRPreviewServer server = new WebXRPreviewServer(exportDir);
    final String [] stored = {"[]"};
    server.setNotesStore(new WebXRPreviewServer.NotesStore() {
        public String getNotes() {
          return stored [0];
        }

        public void setNotes(String json) {
          if (!json.startsWith("[")) {
            throw new IllegalArgumentException("Not notes");
          }
          stored [0] = json;
        }
      });
    server.start();
    try {
      String notesUrl = server.getLocalUrl().replace("index.html", "notes");
      assertEquals("[]", read(notesUrl));
      String notes = "[{\"id\":\"n1\",\"text\":\"add an outlet here\"}]";
      assertEquals(204, postNotes(notesUrl, notes, "1", null));
      assertEquals(notes, stored [0]);
      assertEquals(notes, read(notesUrl));
      // Not without the header a page of another site can't send, nor from another site
      assertEquals(403, postNotes(notesUrl, "[]", null, null));
      int port = new URL(notesUrl).getPort();
      assertEquals(403, rawPostNotes(port, "[]", "http://evil.example"));
      assertEquals(notes, stored [0]);
      assertEquals(204, rawPostNotes(port, "[]", "http://127.0.0.1:" + port));
      // What the application refuses, and what is too long
      assertEquals(400, postNotes(notesUrl, "{}", "1", null));
      char [] big = new char [600 * 1024];
      java.util.Arrays.fill(big, ' ');
      assertEquals(413, postNotes(notesUrl, "[" + new String(big) + "]", "1", null));
      assertEquals("[]", stored [0]);
    } finally {
      server.stop();
      deleteRecursively(exportDir);
    }
    // A server without store knows no notes
    exportDir = createExportDir();
    server = new WebXRPreviewServer(exportDir);
    server.start();
    try {
      assertEquals(404, postNotes(server.getLocalUrl().replace("index.html", "notes"), "[]", "1", null));
    } finally {
      server.stop();
      deleteRecursively(exportDir);
    }
  }

  private static String read(String url) throws IOException {
    java.io.InputStream in = new URL(url).openStream();
    try {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte [] buffer = new byte [4096];
      for (int read; (read = in.read(buffer)) != -1; ) {
        out.write(buffer, 0, read);
      }
      return new String(out.toByteArray(), "UTF-8");
    } finally {
      in.close();
    }
  }

  /**
   * Posts notes with an Origin header, which HttpURLConnection doesn't let a program set.
   */
  private static int rawPostNotes(int port, String body, String origin) throws IOException {
    java.net.Socket socket = new java.net.Socket("127.0.0.1", port);
    try {
      byte [] data = body.getBytes("UTF-8");
      java.io.OutputStream out = socket.getOutputStream();
      out.write(("POST /notes HTTP/1.1\r\nHost: 127.0.0.1:" + port + "\r\nOrigin: " + origin + "\r\n"
          + WebXRPreviewServer.NOTES_HEADER + ": 1\r\nContent-Type: application/json\r\nContent-Length: " + data.length
          + "\r\nConnection: close\r\n\r\n").getBytes("ISO-8859-1"));
      out.write(data);
      out.flush();
      java.io.BufferedReader reader = new java.io.BufferedReader(
          new java.io.InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
      String statusLine = reader.readLine();
      return Integer.parseInt(statusLine.split(" ") [1]);
    } finally {
      socket.close();
    }
  }

  private static int postNotes(String url, String body, String header, String origin) throws IOException {
    HttpURLConnection connection = (HttpURLConnection)new URL(url).openConnection();
    connection.setRequestMethod("POST");
    connection.setDoOutput(true);
    if (header != null) {
      connection.setRequestProperty(WebXRPreviewServer.NOTES_HEADER, header);
    }
    if (origin != null) {
      // HttpURLConnection only sends this header when allowed to
      connection.setRequestProperty("Origin", origin);
    }
    java.io.OutputStream out = connection.getOutputStream();
    try {
      out.write(body.getBytes("UTF-8"));
      out.close();
    } catch (IOException ex) {
      // The server may answer before the whole body is sent
    }
    return connection.getResponseCode();
  }

  @Test
  public void testUseChangesAPieceForThePageOfThisComputerOnly() throws Exception {
    File exportDir = createExportDir();
    WebXRPreviewServer server = new WebXRPreviewServer(exportDir);
    final java.util.List<String> requests = new java.util.ArrayList<String>();
    try {
      server.start();
      String useUrl = server.getLocalUrl().replace("index.html", "use");
      // Without a handler the page changes nothing
      assertEquals(404, postNotes(useUrl, "{\"key\":\"door\"}", "1", null));
      server.setUseHandler(new WebXRPreviewServer.UseHandler() {
          public String use(String json) {
            if (!json.contains("\"key\"")) {
              throw new IllegalArgumentException("No key");
            }
            requests.add(json);
            return "{\"done\":\"open Door\",\"model\":\"use-1\"}";
          }

          public String getChanges() {
            return "[" + (requests.isEmpty() ? "" : "{\"done\":\"open Door\",\"model\":\"use-1\"}") + "]";
          }
        });
      HttpURLConnection connection = (HttpURLConnection)new URL(useUrl).openConnection();
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setRequestProperty(WebXRPreviewServer.NOTES_HEADER, "1");
      connection.getOutputStream().write("{\"key\":\"door\",\"back\":false}".getBytes("UTF-8"));
      connection.getOutputStream().close();
      assertEquals(200, connection.getResponseCode());
      java.io.ByteArrayOutputStream answer = new java.io.ByteArrayOutputStream();
      java.io.InputStream in = connection.getInputStream();
      for (int b; (b = in.read()) != -1; ) {
        answer.write(b);
      }
      in.close();
      assertEquals("{\"done\":\"open Door\",\"model\":\"use-1\"}", answer.toString("UTF-8"));
      // A page loaded later asks what changed
      assertEquals("[{\"done\":\"open Door\",\"model\":\"use-1\"}]", read(useUrl));
      assertEquals(1, requests.size());
      // Not without the header a page of another site can't send
      assertEquals(403, postNotes(useUrl, "{\"key\":\"door\"}", null, null));
      assertEquals(1, requests.size());
      // What the application refuses
      assertEquals(400, postNotes(useUrl, "{}", "1", null));
    } finally {
      server.stop();
      deleteRecursively(exportDir);
    }
  }

  private static int post(String url, String body) throws IOException {
    HttpURLConnection connection = (HttpURLConnection)new URL(url).openConnection();
    connection.setRequestMethod("POST");
    connection.setDoOutput(true);
    java.io.OutputStream out = connection.getOutputStream();
    out.write(body.getBytes("UTF-8"));
    out.close();
    return connection.getResponseCode();
  }

  @Test
  public void testLanUrlsUseHttpsAndTheHttpsPort() throws Exception {
    File exportDir = createExportDir();
    WebXRPreviewServer server = new WebXRPreviewServer(exportDir);
    server.start();
    try {
      List<String> lanUrls = server.getLanUrls();
      // A machine with no LAN interface legitimately returns no URLs;
      // any returned URL must target the HTTPS port
      for (String url : lanUrls) {
        assertTrue(url, url.startsWith("https://"));
        assertTrue(url, url.contains(":" + server.getHttpsPort() + "/"));
        assertFalse("Loopback is not a LAN url: " + url, url.contains("127.0.0.1"));
      }
    } finally {
      server.stop();
      deleteRecursively(exportDir);
    }
  }

  private static File createExportDir() throws IOException {
    File exportDir = File.createTempFile("webxr-test", "");
    exportDir.delete();
    exportDir.mkdirs();
    writeFile(new File(exportDir, "index.html"), "<html>WEBXR-TEST-PAGE</html>");
    writeFile(new File(exportDir, "scene.obj"), "v 0 0 0\n");
    writeFile(new File(exportDir, "scene.mtl"), "newmtl test\n");
    return exportDir;
  }

  private static void writeFile(File file, String content) throws IOException {
    FileOutputStream out = new FileOutputStream(file);
    try {
      out.write(content.getBytes("UTF-8"));
    } finally {
      out.close();
    }
  }

  private static String readBody(HttpURLConnection connection) throws IOException {
    InputStream in = connection.getResponseCode() >= 400
        ? connection.getErrorStream() : connection.getInputStream();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte [] buffer = new byte [8192];
    int read;
    while ((read = in.read(buffer)) != -1) {
      out.write(buffer, 0, read);
    }
    in.close();
    return new String(out.toByteArray(), "UTF-8");
  }

  /**
   * Trusts the server's self-signed certificate for this connection, the same
   * decision a headset user takes on the browser warning page.
   */
  private static void trustSelfSigned(HttpsURLConnection connection) throws Exception {
    SSLContext sslContext = SSLContext.getInstance("TLS");
    sslContext.init(null, new TrustManager [] {
        new X509TrustManager() {
          public void checkClientTrusted(X509Certificate [] chain, String authType) {
          }

          public void checkServerTrusted(X509Certificate [] chain, String authType) {
          }

          public X509Certificate [] getAcceptedIssuers() {
            return new X509Certificate [0];
          }
        }
      }, null);
    connection.setSSLSocketFactory(sslContext.getSocketFactory());
    connection.setHostnameVerifier(new HostnameVerifier() {
        public boolean verify(String hostname, SSLSession session) {
          return true;
        }
      });
  }

  private static void deleteRecursively(File file) {
    File [] children = file.listFiles();
    if (children != null) {
      for (File child : children) {
        deleteRecursively(child);
      }
    }
    file.delete();
  }

  /**
   * The preview keeps the same port from one run to the next, and takes
   * another one when it's busy.
   */
  @Test
  public void testPortIsStableWithFallback() throws Exception {
    java.net.ServerSocket socket = new java.net.ServerSocket(0);
    int freePort = socket.getLocalPort();
    socket.close();
    String previousPort = System.getProperty(WebXRPreviewServer.HTTPS_PORT_PROPERTY);
    System.setProperty(WebXRPreviewServer.HTTPS_PORT_PROPERTY, String.valueOf(freePort));
    File exportDir = createExportDir();
    WebXRPreviewServer server = new WebXRPreviewServer(exportDir);
    WebXRPreviewServer otherServer = new WebXRPreviewServer(exportDir);
    try {
      server.start();
      assertEquals(freePort, server.getHttpsPort());
      otherServer.start();
      assertTrue(otherServer.getHttpsPort() > 0);
      assertTrue(otherServer.getHttpsPort() != freePort);
      // Free again for the next preview
      server.stop();
      server = new WebXRPreviewServer(exportDir);
      server.start();
      assertEquals(freePort, server.getHttpsPort());
    } finally {
      server.stop();
      otherServer.stop();
      if (previousPort == null) {
        System.clearProperty(WebXRPreviewServer.HTTPS_PORT_PROPERTY);
      } else {
        System.setProperty(WebXRPreviewServer.HTTPS_PORT_PROPERTY, previousPort);
      }
      deleteRecursively(exportDir);
    }
  }
}

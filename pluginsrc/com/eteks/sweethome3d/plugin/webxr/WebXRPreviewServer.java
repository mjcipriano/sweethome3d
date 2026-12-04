package com.eteks.sweethome3d.plugin.webxr;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLConnection;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

/**
 * Serves an exported WebXR preview directory to the local browser and to
 * headsets on the local network.
 *
 * <p>Two servers run over the same files:
 * <ul>
 * <li>an HTTP server bound to 127.0.0.1, for the desktop browser (localhost is
 *     a WebXR secure context, so no certificate fuss is needed there);</li>
 * <li>an HTTPS server bound to all interfaces for headsets such as the Meta
 *     Quest: browsers only expose WebXR to secure contexts, and a LAN address
 *     is only secure over https. The TLS key pair is a bundled self-signed
 *     certificate - it provides no authentication and is not a secret; it
 *     exists solely so the headset browser can grant the page a secure
 *     context after the user accepts the certificate warning once.</li>
 * </ul>
 */
public class WebXRPreviewServer {
  private static final String KEYSTORE_RESOURCE = "webxr-keystore.p12";
  private static final char [] KEYSTORE_PASSWORD = "sweethome3d-webxr".toCharArray();
  private static final String LOG_PATH = "log";
  private static final String LOG_FILE = "preview-log.txt";
  private static final int    MAX_LOG_MESSAGE_LENGTH = 4096;
  private static final long   MAX_LOG_LENGTH = 512 * 1024;

  /** System property giving the port of the desktop preview (0 = any free port). */
  public static final String HTTP_PORT_PROPERTY = "com.eteks.sweethome3d.webxr.httpPort";
  /** System property giving the port headsets connect to (0 = any free port). */
  public static final String HTTPS_PORT_PROPERTY = "com.eteks.sweethome3d.webxr.httpsPort";
  public static final int    DEFAULT_HTTP_PORT = 47480;
  public static final int    DEFAULT_HTTPS_PORT = 47443;

  private final File       root;
  private final String     rootPath;
  private HttpServer       httpServer;
  private HttpsServer      httpsServer;
  private ExecutorService  executor;
  private Thread           shutdownHook;

  public WebXRPreviewServer(File root) throws IOException {
    this.root = root;
    this.rootPath = root.getCanonicalPath();
  }

  /**
   * Starts the local HTTP server and the LAN HTTPS server on ephemeral ports.
   */
  public void start() throws IOException {
    HttpHandler handler = new StaticFileHandler();
    final ExecutorService executor = Executors.newCachedThreadPool();
    this.executor = executor;

    // The same ports from one preview to the next, so the address typed in a
    // headset and a firewall rule stay valid; any free port if they are taken
    int httpPort = Integer.getInteger(HTTP_PORT_PROPERTY, DEFAULT_HTTP_PORT).intValue();
    try {
      this.httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", httpPort), 0);
    } catch (IOException ex) {
      this.httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }
    this.httpServer.createContext("/", handler);
    this.httpServer.setExecutor(executor);
    this.httpServer.start();

    try {
      SSLContext sslContext = createSelfSignedContext();
      int httpsPort = Integer.getInteger(HTTPS_PORT_PROPERTY, DEFAULT_HTTPS_PORT).intValue();
      try {
        this.httpsServer = HttpsServer.create(new InetSocketAddress((InetAddress)null, httpsPort), 0);
      } catch (IOException ex) {
        this.httpsServer = HttpsServer.create(new InetSocketAddress((InetAddress)null, 0), 0);
      }
      this.httpsServer.setHttpsConfigurator(new HttpsConfigurator(sslContext));
      this.httpsServer.createContext("/", handler);
      this.httpsServer.setExecutor(executor);
      this.httpsServer.start();
    } catch (GeneralSecurityException ex) {
      // The desktop preview still works over plain HTTP
      this.httpsServer = null;
    }

    final WebXRPreviewServer server = this;
    this.shutdownHook = new Thread(new Runnable() {
        public void run() {
          server.shutdownHook = null;
          server.stop();
        }
      });
    Runtime.getRuntime().addShutdownHook(this.shutdownHook);
  }

  /**
   * Stops both servers, their threads and the JVM shutdown hook, so a stopped
   * preview doesn't keep sockets, threads or memory.
   */
  public synchronized void stop() {
    if (this.shutdownHook != null) {
      try {
        Runtime.getRuntime().removeShutdownHook(this.shutdownHook);
      } catch (IllegalStateException ex) {
        // JVM is shutting down
      }
      this.shutdownHook = null;
    }
    if (this.httpServer != null) {
      this.httpServer.stop(0);
      this.httpServer = null;
    }
    if (this.httpsServer != null) {
      this.httpsServer.stop(0);
      this.httpsServer = null;
    }
    if (this.executor != null) {
      this.executor.shutdownNow();
      this.executor = null;
    }
  }

  /**
   * Returns the URL of the desktop (localhost) preview.
   */
  public String getLocalUrl() {
    return "http://127.0.0.1:" + this.httpServer.getAddress().getPort() + "/index.html";
  }

  /**
   * Returns the https port for headsets, or -1 if the HTTPS server isn't running.
   */
  public int getHttpsPort() {
    return this.httpsServer != null ? this.httpsServer.getAddress().getPort() : -1;
  }

  /**
   * Returns the https URLs a headset on the local network can open, one per
   * non-loopback IPv4 address of this machine.
   */
  public List<String> getLanUrls() {
    List<String> urls = new ArrayList<String>();
    if (this.httpsServer == null) {
      return urls;
    }
    int port = this.httpsServer.getAddress().getPort();
    try {
      Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
      while (interfaces != null && interfaces.hasMoreElements()) {
        NetworkInterface networkInterface = interfaces.nextElement();
        if (!networkInterface.isUp() || networkInterface.isLoopback()) {
          continue;
        }
        Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
        while (addresses.hasMoreElements()) {
          InetAddress address = addresses.nextElement();
          if (address.isLoopbackAddress() || address.getHostAddress().contains(":")) {
            continue; // Skip loopback and IPv6: headset users type these by hand
          }
          urls.add("https://" + address.getHostAddress() + ":" + port + "/index.html");
        }
      }
    } catch (IOException ex) {
      // Return whatever was collected
    }
    return urls;
  }

  private SSLContext createSelfSignedContext() throws IOException, GeneralSecurityException {
    InputStream keyStoreStream = WebXRPreviewServer.class.getResourceAsStream(KEYSTORE_RESOURCE);
    if (keyStoreStream == null) {
      throw new IOException("Missing bundled keystore " + KEYSTORE_RESOURCE);
    }
    try {
      KeyStore keyStore = KeyStore.getInstance("PKCS12");
      keyStore.load(keyStoreStream, KEYSTORE_PASSWORD);
      KeyManagerFactory keyManagerFactory =
          KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
      keyManagerFactory.init(keyStore, KEYSTORE_PASSWORD);
      SSLContext sslContext = SSLContext.getInstance("TLS");
      sslContext.init(keyManagerFactory.getKeyManagers(), null, null);
      return sslContext;
    } finally {
      keyStoreStream.close();
    }
  }

  /**
   * Serves files from the export directory, refusing paths that escape it.
   */
  private class StaticFileHandler implements HttpHandler {
    public void handle(HttpExchange exchange) throws IOException {
      String path = exchange.getRequestURI().getPath();
      if (path == null || "/".equals(path)) {
        path = "/index.html";
      }
      path = path.replace('\\', '/');
      if (path.startsWith("/")) {
        path = path.substring(1);
      }
      if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
        if (LOG_PATH.equals(path) && logEnabled) {
          appendToLog(exchange);
        } else if (NOTES_PATH.equals(path) && notesStore != null) {
          storeNotes(exchange);
        } else if (USE_PATH.equals(path) && useHandler != null) {
          usePiece(exchange);
        } else {
          sendNotFound(exchange);
        }
        return;
      }
      if (NOTES_PATH.equals(path) && notesStore != null || USE_PATH.equals(path) && useHandler != null) {
        byte [] notes = (NOTES_PATH.equals(path) ? notesStore.getNotes() : useHandler.getChanges()).getBytes("UTF-8");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        boolean head = "HEAD".equalsIgnoreCase(exchange.getRequestMethod());
        exchange.sendResponseHeaders(200, head ? -1 : notes.length);
        if (!head) {
          OutputStream out = exchange.getResponseBody();
          out.write(notes);
          out.close();
        }
        exchange.close();
        return;
      }
      File target = new File(root, path);
      String canonical = target.getCanonicalPath();
      // Compare with the root followed by a separator, so a sibling directory
      // whose name starts with the root name isn't served
      if (!canonical.startsWith(rootPath + File.separator) || !target.isFile()) {
        sendNotFound(exchange);
        return;
      }
      Headers headers = exchange.getResponseHeaders();
      String contentType = guessContentType(target.getName());
      if (contentType != null) {
        headers.set("Content-Type", contentType);
      }
      if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
        headers.set("Content-Length", String.valueOf(target.length()));
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
        return;
      }
      // Stream the file: exported scenes can be hundreds of megabytes and
      // mustn't be buffered in the heap of the application for each request
      long length = target.length();
      FileInputStream in = new FileInputStream(target);
      try {
        exchange.sendResponseHeaders(200, length == 0 ? -1 : length);
        OutputStream body = exchange.getResponseBody();
        try {
          byte [] chunk = new byte [65536];
          long remaining = length;
          int read;
          while (remaining > 0
                 && (read = in.read(chunk, 0, (int)Math.min(chunk.length, remaining))) != -1) {
            body.write(chunk, 0, read);
            remaining -= read;
          }
        } finally {
          body.close();
        }
      } finally {
        in.close();
      }
    }
  }

  private volatile boolean logEnabled = true;

  /**
   * Sets whether the viewer may write its log in the served folder. Switched
   * off for a folder that isn't a temporary export, where nothing must be added.
   */
  public void setLogEnabled(boolean logEnabled) {
    this.logEnabled = logEnabled;
  }

  /** The path of the review notes of the home. */
  public static final String NOTES_PATH = "notes";
  /** The header a page must send to change the notes, which a page of another site can't send. */
  public static final String NOTES_HEADER = "X-SweetHome3D-Notes";
  private static final int MAX_NOTES_LENGTH = 512 * 1024;

  /**
   * Where the review notes written in the viewer are kept.
   */
  public interface NotesStore {
    /** Returns the notes as a JSON array. */
    String getNotes();

    /**
     * Stores the notes given as a JSON array.
     * @throws IllegalArgumentException if they can't be stored
     */
    void setNotes(String json);
  }

  private volatile NotesStore notesStore;

  /**
   * Sets where the notes written in the viewer are read and stored. Without
   * it, the server knows no notes.
   */
  public void setNotesStore(NotesStore notesStore) {
    this.notesStore = notesStore;
  }

  /** The path where a page asks to change the piece its visitor looks at. */
  public static final String USE_PATH = "use";

  /**
   * What changes a piece of the home for the visitor of a page.
   */
  public interface UseHandler {
    /**
     * Puts the piece designated by a request in its next state, and returns the JSON answer for the page.
     * @param json a JSON object with the <code>key</code> of the piece, and <code>back</code> for its previous state
     * @throws IllegalArgumentException if nothing can be changed
     */
    String use(String json);

    /**
     * Returns as a JSON array the answers that tell how the pieces changed since the home was exported,
     * for a page that loads it now.
     */
    String getChanges();
  }

  private volatile UseHandler useHandler;

  /**
   * Sets what changes the home when the visitor of a page uses a piece. Without it, pages change nothing.
   */
  public void setUseHandler(UseHandler useHandler) {
    this.useHandler = useHandler;
  }

  /**
   * Returns <code>true</code> if a request comes from a page of this server open on this computer, with
   * the header that the pages of other sites can't send.
   */
  private static boolean isLocalPage(HttpExchange exchange) {
    String origin = exchange.getRequestHeaders().getFirst("Origin");
    String host = exchange.getRequestHeaders().getFirst("Host");
    return exchange.getRemoteAddress().getAddress().isLoopbackAddress()
        && exchange.getRequestHeaders().getFirst(NOTES_HEADER) != null
        && (origin == null || host != null && (origin.equals("http://" + host) || origin.equals("https://" + host)));
  }

  /**
   * Changes the piece that the visitor of the page of this computer uses. As for the notes, other
   * computers and the pages of other sites change nothing.
   */
  private void usePiece(HttpExchange exchange) throws IOException {
    int status = 403;
    byte [] answer = null;
    if (isLocalPage(exchange)) {
      java.io.ByteArrayOutputStream body = new java.io.ByteArrayOutputStream();
      InputStream in = exchange.getRequestBody();
      try {
        byte [] buffer = new byte [1024];
        for (int read; body.size() <= 4096 && (read = in.read(buffer)) != -1; ) {
          body.write(buffer, 0, read);
        }
      } finally {
        in.close();
      }
      status = 413;
      if (body.size() <= 4096) {
        try {
          answer = this.useHandler.use(new String(body.toByteArray(), "UTF-8")).getBytes("UTF-8");
          status = 200;
        } catch (RuntimeException ex) {
          status = 400;
        }
      }
    }
    if (answer != null) {
      exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
      exchange.getResponseHeaders().set("Cache-Control", "no-store");
      exchange.sendResponseHeaders(status, answer.length);
      OutputStream out = exchange.getResponseBody();
      out.write(answer);
      out.close();
    } else {
      exchange.sendResponseHeaders(status, -1);
    }
    exchange.close();
  }

  /**
   * Stores the notes posted by the viewer page of this computer. Other
   * computers, and the pages of other sites open in a browser of this one,
   * can't change them.
   */
  private void storeNotes(HttpExchange exchange) throws IOException {
    String origin = exchange.getRequestHeaders().getFirst("Origin");
    String host = exchange.getRequestHeaders().getFirst("Host");
    boolean allowed = exchange.getRemoteAddress().getAddress().isLoopbackAddress()
        && exchange.getRequestHeaders().getFirst(NOTES_HEADER) != null
        && (origin == null || host != null && (origin.equals("http://" + host) || origin.equals("https://" + host)));
    int status = 403;
    if (allowed) {
      java.io.ByteArrayOutputStream body = new java.io.ByteArrayOutputStream();
      InputStream in = exchange.getRequestBody();
      try {
        byte [] buffer = new byte [8192];
        for (int read; body.size() <= MAX_NOTES_LENGTH && (read = in.read(buffer)) != -1; ) {
          body.write(buffer, 0, read);
        }
      } finally {
        in.close();
      }
      status = 413;
      if (body.size() <= MAX_NOTES_LENGTH) {
        try {
          this.notesStore.setNotes(new String(body.toByteArray(), "UTF-8"));
          status = 204;
        } catch (RuntimeException ex) {
          status = 400;
        }
      }
    }
    exchange.sendResponseHeaders(status, -1);
    exchange.close();
  }

  /**
   * Appends the message sent by the viewer page to the log of the preview:
   * what happens in a headset can't be seen from the computer otherwise.
   * Messages and the log are limited in size, and written as plain text.
   */
  private void appendToLog(HttpExchange exchange) throws IOException {
    byte [] data = new byte [MAX_LOG_MESSAGE_LENGTH];
    int length = 0;
    InputStream in = exchange.getRequestBody();
    try {
      for (int read; length < data.length && (read = in.read(data, length, data.length - length)) != -1; ) {
        length += read;
      }
    } finally {
      in.close();
    }
    StringBuilder message = new StringBuilder(new java.text.SimpleDateFormat("HH:mm:ss", Locale.US).format(new java.util.Date()));
    message.append(' ').append(exchange.getRemoteAddress().getAddress().getHostAddress()).append(' ');
    for (char c : new String(data, 0, length, "UTF-8").toCharArray()) {
      // No control character in the log, lines of a message are indented
      if (c == '\n') {
        message.append("\n    ");
      } else if (c >= ' ' && c != 0x7F) {
        message.append(c);
      }
    }
    message.append('\n');
    synchronized (this) {
      File log = getLogFile();
      if (log.length() < MAX_LOG_LENGTH) {
        java.io.FileOutputStream out = new java.io.FileOutputStream(log, true);
        try {
          out.write(message.toString().getBytes("UTF-8"));
        } finally {
          out.close();
        }
      }
    }
    exchange.sendResponseHeaders(204, -1);
    exchange.close();
  }

  /**
   * Returns the file where the viewer page reports the steps and the errors of the visit.
   */
  public File getLogFile() {
    return new File(this.root, LOG_FILE);
  }

  private void sendNotFound(HttpExchange exchange) throws IOException {
    byte [] data = "Not Found".getBytes("UTF-8");
    exchange.sendResponseHeaders(404, data.length);
    OutputStream body = exchange.getResponseBody();
    body.write(data);
    body.close();
  }

  static String guessContentType(String name) {
    String lower = name.toLowerCase(Locale.US);
    if (lower.endsWith(".html") || lower.endsWith(".htm")) {
      return "text/html; charset=utf-8";
    } else if (lower.endsWith(".js")) {
      return "application/javascript; charset=utf-8";
    } else if (lower.endsWith(".json")) {
      return "application/json; charset=utf-8";
    } else if (lower.endsWith(".css")) {
      return "text/css; charset=utf-8";
    } else if (lower.endsWith(".mtl") || lower.endsWith(".obj") || lower.endsWith(".txt")) {
      return "text/plain; charset=utf-8";
    } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
      return "image/jpeg";
    } else if (lower.endsWith(".png")) {
      return "image/png";
    }
    return URLConnection.guessContentTypeFromName(name);
  }
}

/*
 * AppSupervisorTest.java 29 nov. 2026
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

/**
 * Tests the program that launches, restarts and updates the application for MCP clients, with
 * releases published by a server of this computer and {@linkplain FakeApplication a program that
 * stands for the application}, run as real processes: an update to a newer version with the same
 * homes and permissions, a download that was tampered with, a signature of another key, a version
 * that doesn't start and the return to the previous one, homes with unsaved changes, what a user
 * didn't allow, and too many restarts.
 * @author Sweet Home 3D contributors
 */
public class AppSupervisorTest {
  private File          folder;
  private File          root;
  private File          home;
  private HttpServer    releaseServer;
  private KeyPair       keyPair;
  private KeyPair       otherKeyPair;
  private AppSupervisor supervisor;
  /** The files published, by their path. */
  private final Map<String, byte []> releaseFiles = new LinkedHashMap<String, byte []>();
  private final List<String>         releaseVersions = new ArrayList<String>();

  @Before
  public void setUp() throws Exception {
    File temporaryFolder = File.createTempFile("supervisor", "");
    temporaryFolder.delete();
    assertTrue(temporaryFolder.mkdir());
    this.folder = new File(temporaryFolder, "data");
    this.root = new File(temporaryFolder, "install");
    assertTrue(this.folder.mkdir());
    assertTrue(new File(this.root, "versions").mkdirs());
    this.home = new File(temporaryFolder, "house.sh3d");
    Files.write(this.home.toPath(), new byte [] {1, 2, 3});
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    this.keyPair = generator.generateKeyPair();
    this.otherKeyPair = generator.generateKeyPair();

    this.releaseServer = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
    this.releaseServer.createContext("/", new HttpHandler() {
        public void handle(HttpExchange exchange) throws IOException {
          byte [] data;
          String path = exchange.getRequestURI().getPath();
          if (path.equals("/api")) {
            StringBuilder list = new StringBuilder("[");
            synchronized (releaseFiles) {
              for (String version : releaseVersions) {
                list.append(list.length() > 1 ? "," : "").append("{\"tag_name\":\"v").append(version)
                    .append("\",\"prerelease\":").append(version.contains("-")).append(",\"draft\":false}");
              }
            }
            data = list.append("]").toString().getBytes("UTF-8");
          } else {
            synchronized (releaseFiles) {
              data = releaseFiles.get(path);
            }
          }
          if (data == null) {
            exchange.sendResponseHeaders(404, -1);
          } else {
            exchange.sendResponseHeaders(200, data.length);
            OutputStream out = exchange.getResponseBody();
            out.write(data);
            out.close();
          }
          exchange.close();
        }
      });
    this.releaseServer.start();
    String address = "http://127.0.0.1:" + this.releaseServer.getAddress().getPort();
    this.supervisor = new AppSupervisor(this.folder, this.root,
        AppReleases.GitHubSource.createLocalTestSource(address + "/api", address + "/dl/"),
        Arrays.<PublicKey>asList(this.keyPair.getPublic()));
    this.supervisor.setJavaOptions(Arrays.asList("-Dfake.folder=" + this.folder.getPath(), "-Xmx64m"));
    this.supervisor.setTimeouts(30000, 15000);

    // The version 1.0.0 is installed, and the user allowed updates
    File versionFolder = new File(this.root, "versions/1.0.0");
    assertTrue(versionFolder.mkdirs());
    Files.write(new File(versionFolder, "SweetHome3D-1.0.0.jar").toPath(), createApplicationJar("1.0.0", null));
    Files.write(new File(this.root, "current.txt").toPath(), "1.0.0\n".getBytes("UTF-8"));
    AppSession.setUpdateAllowed(this.folder, true);
  }

  @After
  public void tearDown() throws Exception {
    this.releaseServer.stop(0);
    // The application started by a test doesn't outlive it
    Map<String, Object> running = AppSession.readRunning(this.folder);
    if (running != null && running.get("pid") instanceof Number) {
      long pid = ((Number)running.get("pid")).longValue();
      if (AppSession.isProcessAlive(pid)) {
        AppSession.sendRequest(this.folder, "quit", null);
        new File(this.folder, "fake-modified").delete();
        for (int i = 0; i < 50 && AppSession.isProcessAlive(pid); i++) {
          Thread.sleep(100);
        }
        if (AppSession.isProcessAlive(pid)) {
          new ProcessBuilder("kill", "-9", String.valueOf(pid)).start().waitFor();
        }
      }
    }
    AppSupervisor.deleteTree(this.folder.getParentFile());
    AppSession.reset();
  }

  /**
   * Returns the JAR file of {@link FakeApplication} for a version.
   * @param behavior <code>crash</code> for a version that ends when it starts, or <code>null</code>
   */
  private static byte [] createApplicationJar(String version, String behavior) throws IOException {
    Manifest manifest = new Manifest();
    manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
    manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, FakeApplication.class.getName());
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    JarOutputStream jar = new JarOutputStream(bytes, manifest);
    String classFile = FakeApplication.class.getName().replace('.', '/') + ".class";
    jar.putNextEntry(new ZipEntry(classFile));
    InputStream in = FakeApplication.class.getClassLoader().getResourceAsStream(classFile);
    try {
      byte [] buffer = new byte [8192];
      for (int count; (count = in.read(buffer)) > 0; ) {
        jar.write(buffer, 0, count);
      }
    } finally {
      in.close();
    }
    jar.closeEntry();
    jar.putNextEntry(new ZipEntry("fake.properties"));
    jar.write(("version=" + version + "\n" + (behavior != null ? "behavior=" + behavior + "\n" : "")).getBytes("UTF-8"));
    jar.closeEntry();
    jar.close();
    return bytes.toByteArray();
  }

  private static String getDigest(byte [] data) throws Exception {
    StringBuilder text = new StringBuilder();
    for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(data)) {
      text.append(String.format("%02x", Integer.valueOf(b & 0xFF)));
    }
    return text.toString();
  }

  private static byte [] sign(byte [] data, KeyPair keyPair) throws Exception {
    Signature signature = Signature.getInstance("SHA256withRSA");
    signature.initSign(keyPair.getPrivate());
    signature.update(data);
    return signature.sign();
  }

  /**
   * Publishes a release with its list of digests and the signature of this list.
   */
  private void publish(String version, byte [] jar, KeyPair signer) throws Exception {
    String jarName = "SweetHome3D-" + version + ".jar";
    byte [] checksums = (getDigest(jar) + "  " + jarName + "\n"
        + getDigest(new byte [] {4}) + "  SweetHome3D-" + version + "-windows-x64.zip\n").getBytes("UTF-8");
    synchronized (this.releaseFiles) {
      this.releaseFiles.put("/dl/v" + version + "/" + jarName, jar);
      this.releaseFiles.put("/dl/v" + version + "/SHA256SUMS.txt", checksums);
      this.releaseFiles.put("/dl/v" + version + "/SHA256SUMS.txt.sig", sign(checksums, signer));
      if (!this.releaseVersions.contains(version)) {
        this.releaseVersions.add(version);
      }
    }
  }

  private String call(String name, Object... arguments) {
    Map<String, Object> map = new LinkedHashMap<String, Object>();
    for (int i = 0; i + 1 < arguments.length; i += 2) {
      map.put((String)arguments [i], arguments [i + 1]);
    }
    Map<String, Object> result = this.supervisor.callTool(name, map);
    String text = (String)((Map<?, ?>)((List<?>)result.get("content")).get(0)).get("text");
    return (Boolean.TRUE.equals(result.get("isError")) ? "ERROR " : "") + text;
  }

  private long getPid() {
    Map<String, Object> running = AppSession.readRunning(this.folder);
    return running != null ? ((Number)running.get("pid")).longValue() : -1;
  }

  private String getRunningVersion() {
    Map<String, Object> running = AppSession.readRunning(this.folder);
    return running != null && AppSession.isProcessAlive(getPid()) ? (String)running.get("version") : null;
  }

  private String read(String fileName) throws IOException {
    return new String(Files.readAllBytes(new File(this.folder, fileName).toPath()), "UTF-8");
  }

  private static String read(File folder, String fileName) throws IOException {
    return new String(Files.readAllBytes(new File(folder, fileName).toPath()), "UTF-8").trim();
  }

  private String launch() {
    String answer = call("app_launch", "homes", new ArrayList<Object>(Arrays.asList(this.home.getPath())));
    assertTrue(answer, answer.startsWith("Started Sweet Home 3D 1.0.0 in the background"));
    assertEquals("1.0.0", getRunningVersion());
    return answer;
  }

  /**
   * Creates a folder as a packaged application of a version: its launchers, its JAR file and their settings.
   */
  private static File createImage(File folder, String version) throws IOException {
    File app = new File(folder, "app");
    assertTrue(app.mkdirs());
    Files.write(new File(folder, "Sweet Home 3D.exe").toPath(), new byte [] {1});
    Files.write(new File(folder, "sweethome3d-mcp.exe").toPath(), new byte [] {2});
    Files.write(new File(app, "SweetHome3D-" + version + ".jar").toPath(), ("jar " + version).getBytes("UTF-8"));
    Files.write(new File(app, "sweethome3d-mcp.cfg").toPath(),
        ("[Application]\napp.classpath=$APPDIR\\SweetHome3D-" + version + ".jar\n").getBytes("UTF-8"));
    Files.write(new File(app, "Sweet Home 3D.cfg").toPath(),
        ("[Application]\napp.classpath=$APPDIR\\SweetHome3D-" + version + ".jar\n").getBytes("UTF-8"));
    return folder;
  }

  /**
   * The program that clients launch, which no update replaces, is renewed by the application of a newer
   * version: as a whole when nothing runs from it, in place when a client runs it.
   */
  @Test
  public void testUpdaterIsRenewed() throws Exception {
    File supervisorFolder = createImage(new File(this.root, "supervisor"), "7.36.0");
    File image = createImage(new File(this.root.getParentFile(), "image"), "7.41.0");
    Files.write(new File(image, "added.txt").toPath(), new byte [] {3});

    // In place: the new JAR file beside the old one would be in use, and the settings run the new one
    String done = AppSupervisor.renewSupervisor(this.root, image, "7.41.0", false);
    assertTrue(done, done.contains("renewed from an older version to 7.41.0"));
    assertTrue(done, done.contains("keep the previous one until they are quit and started again"));
    assertTrue(new File(supervisorFolder, "app/SweetHome3D-7.41.0.jar").isFile());
    assertTrue(read(new File(supervisorFolder, "app"), "sweethome3d-mcp.cfg").contains("SweetHome3D-7.41.0.jar"));
    assertTrue(read(new File(supervisorFolder, "app"), "Sweet Home 3D.cfg").contains("SweetHome3D-7.41.0.jar"));
    assertFalse("Not the whole copy", new File(supervisorFolder, "added.txt").exists());
    assertFalse(new File(supervisorFolder, "app/SweetHome3D-7.36.0.jar").exists());
    assertFalse(new File(supervisorFolder, "app/sweethome3d-mcp.cfg.new").exists());
    assertEquals("7.41.0", read(this.root, "supervisor.txt").trim());
    // Up to date from then on, for the same version and for an older one
    assertNull(AppSupervisor.renewSupervisor(this.root, image, "7.41.0"));
    assertNull(AppSupervisor.renewSupervisor(this.root, image, "7.40.0"));

    // As a whole
    File newerImage = createImage(new File(this.root.getParentFile(), "newer"), "7.42.0");
    Files.write(new File(newerImage, "added.txt").toPath(), new byte [] {3});
    done = AppSupervisor.renewSupervisor(this.root, newerImage, "7.42.0");
    assertTrue(done, done.contains("renewed from 7.41.0 to 7.42.0"));
    assertFalse(done, done.contains("keep the previous one"));
    assertTrue(new File(supervisorFolder, "added.txt").isFile());
    assertTrue(new File(supervisorFolder, "app/SweetHome3D-7.42.0.jar").isFile());
    assertFalse(new File(supervisorFolder, "app/SweetHome3D-7.41.0.jar").exists());
    assertFalse(new File(this.root, "supervisor.old").exists());
    assertFalse(new File(this.root, "supervisor.new").exists());
    assertEquals("7.42.0", read(this.root, "supervisor.txt").trim());

    // An application that isn't a packaged one, or no program to renew
    assertNull(AppSupervisor.renewSupervisor(this.root, new File(image, "app/SweetHome3D-7.41.0.jar"), "7.43.0"));
    assertNull(AppSupervisor.renewSupervisor(new File(this.root, "versions"), newerImage, "7.43.0"));
  }

  @Test
  public void testVersions() {
    assertTrue(AppReleases.isVersion("7.35.1"));
    assertTrue(AppReleases.isVersion("7.5.4-beta.1"));
    assertFalse(AppReleases.isVersion("7.35"));
    assertFalse(AppReleases.isVersion("../7.35.1"));
    assertFalse(AppReleases.isVersion("7.35.1/x"));
    assertTrue(AppReleases.compareVersions("7.35.1", "7.35.0") > 0);
    assertTrue(AppReleases.compareVersions("7.9.0", "7.35.0") < 0);
    assertTrue(AppReleases.compareVersions("7.35.1-beta.1", "7.35.1") < 0);
    assertTrue(AppReleases.compareVersions("7.35.1-beta.2", "7.35.1-beta.10") < 0);
    assertEquals(0, AppReleases.compareVersions("7.35.1", "7.35.1"));
    assertEquals("ab" + new String(new char [62]).replace('\0', '0'),
        AppReleases.getListedDigest("AB" + new String(new char [62]).replace('\0', '0') + "  SweetHome3D-1.jar\nother line\n",
            "SweetHome3D-1.jar"));
    assertNull(AppReleases.getListedDigest("ab  SweetHome3D-1.jar\n", "SweetHome3D-1.jar"));
  }

  /**
   * The key built into this program reads, and checks a signature made with its private half
   * by the command the release workflow runs.
   */
  @Test
  public void testBuiltInKey() throws Exception {
    List<PublicKey> keys = AppReleases.getBuiltInKeys();
    assertEquals(1, keys.size());
    assertTrue(((java.security.interfaces.RSAPublicKey)keys.get(0)).getModulus().bitLength() >= 3072);
    byte [] data = Files.readAllBytes(new File("test/com/eteks/sweethome3d/swing/resources/update-key-check.txt").toPath());
    byte [] signature = Files.readAllBytes(new File("test/com/eteks/sweethome3d/swing/resources/update-key-check.sig").toPath());
    assertTrue(AppReleases.isSigned(data, signature, keys));
    data [0]++;
    assertFalse(AppReleases.isSigned(data, signature, keys));
  }

  @Test
  public void testSignatures() throws Exception {
    byte [] data = "digests".getBytes("UTF-8");
    byte [] signature = sign(data, this.keyPair);
    List<PublicKey> keys = Arrays.<PublicKey>asList(this.keyPair.getPublic());
    assertTrue(AppReleases.isSigned(data, signature, keys));
    assertTrue(AppReleases.isSigned(data, java.util.Base64.getMimeEncoder().encode(signature), keys));
    assertFalse(AppReleases.isSigned("digest".getBytes("UTF-8"), signature, keys));
    assertFalse(AppReleases.isSigned(data, sign(data, this.otherKeyPair), keys));
    assertFalse(AppReleases.isSigned(data, new byte [0], keys));
    assertFalse(AppReleases.isSigned(data, signature, new ArrayList<PublicKey>()));
    // A key written as openssl writes it
    String pem = "-----BEGIN PUBLIC KEY-----\n"
        + java.util.Base64.getMimeEncoder().encodeToString(this.keyPair.getPublic().getEncoded()) + "\n-----END PUBLIC KEY-----\n";
    assertTrue(AppReleases.isSigned(data, signature, Arrays.asList(AppReleases.readPublicKey(pem))));
    // Releases come from GitHub over HTTPS and from nowhere else
    try {
      AppReleases.GitHubSource.createLocalTestSource("https://example.com/api", "https://example.com/dl/");
      fail("A source out of this computer");
    } catch (IllegalArgumentException ex) {
      // Expected
    }
  }

  private static void writeTarEntry(OutputStream out, String name, char type, String link, byte [] data, int mode) throws IOException {
    byte [] header = new byte [512];
    System.arraycopy(name.getBytes("UTF-8"), 0, header, 0, name.getBytes("UTF-8").length);
    System.arraycopy(String.format("%07o", Integer.valueOf(mode)).getBytes("UTF-8"), 0, header, 100, 7);
    System.arraycopy(String.format("%011o", Integer.valueOf(data.length)).getBytes("UTF-8"), 0, header, 124, 11);
    header [156] = (byte)type;
    if (link != null) {
      System.arraycopy(link.getBytes("UTF-8"), 0, header, 157, link.getBytes("UTF-8").length);
    }
    System.arraycopy("ustar".getBytes("UTF-8"), 0, header, 257, 5);
    out.write(header);
    out.write(data);
    out.write(new byte [(512 - data.length % 512) % 512]);
  }

  private File createTar(String fileName, Object [][] entries) throws IOException {
    File file = new File(this.folder, fileName);
    OutputStream out = new GZIPOutputStream(new FileOutputStream(file));
    for (Object [] entry : entries) {
      writeTarEntry(out, (String)entry [0], ((Character)entry [1]).charValue(), (String)entry [2],
          entry [3] != null ? (byte [])entry [3] : new byte [0], ((Integer)entry [4]).intValue());
    }
    out.write(new byte [1024]);
    out.close();
    return file;
  }

  @Test
  public void testArchives() throws Exception {
    // An archive as the ones of the releases for Linux: its folder isn't kept, launchers stay executable
    byte [] text = "launcher".getBytes("UTF-8");
    String longName = "Sweet Home 3D/lib/runtime/legal/" + new String(new char [120]).replace('\0', 'a') + ".txt";
    File archive = createTar("release.tar.gz", new Object [][] {
        {"Sweet Home 3D/", Character.valueOf('5'), null, null, Integer.valueOf(0755)},
        {"Sweet Home 3D/bin/Sweet Home 3D", Character.valueOf('0'), null, text, Integer.valueOf(0755)},
        {"Sweet Home 3D/lib/app/data.txt", Character.valueOf('0'), null, new byte [700], Integer.valueOf(0644)},
        {"././@LongLink", Character.valueOf('L'), null, (longName + "\0").getBytes("UTF-8"), Integer.valueOf(0)},
        {"Sweet Home 3D/lib/runtime/legal/short", Character.valueOf('0'), null, text, Integer.valueOf(0644)},
        {"Sweet Home 3D/lib/link.txt", Character.valueOf('2'), "app/data.txt", null, Integer.valueOf(0777)}});
    File unpacked = new File(this.folder, "unpacked");
    AppReleases.unpack(archive, unpacked);
    assertTrue(new File(unpacked, "bin/Sweet Home 3D").canExecute());
    assertEquals("launcher", new String(Files.readAllBytes(new File(unpacked, "bin/Sweet Home 3D").toPath()), "UTF-8"));
    assertEquals(700, new File(unpacked, "lib/app/data.txt").length());
    assertFalse(new File(unpacked, "lib/app/data.txt").canExecute());
    assertTrue(new File(unpacked, longName.substring("Sweet Home 3D/".length())).isFile());
    assertTrue(Files.isSymbolicLink(new File(unpacked, "lib/link.txt").toPath()));
    assertEquals(700, new File(unpacked, "lib/link.txt").length());

    // Nothing is written out of the folder of a version
    for (Object [] entry : new Object [][] {
             {"../outside.txt", Character.valueOf('0'), null, text, Integer.valueOf(0644)},
             {"Sweet Home 3D/../../outside.txt", Character.valueOf('0'), null, text, Integer.valueOf(0644)},
             {"/tmp/outside.txt", Character.valueOf('0'), null, text, Integer.valueOf(0644)},
             {"Sweet Home 3D/link", Character.valueOf('2'), "../../outside.txt", null, Integer.valueOf(0777)},
             {"Sweet Home 3D/link", Character.valueOf('2'), "/etc/passwd", null, Integer.valueOf(0777)},
             {"Sweet Home 3D/device", Character.valueOf('3'), null, null, Integer.valueOf(0644)}}) {
      File badArchive = createTar("bad.tar.gz", new Object [][] {entry});
      File target = new File(this.folder, "bad");
      try {
        AppReleases.unpack(badArchive, target);
        fail("Unpacked " + entry [0] + " " + entry [2]);
      } catch (IOException ex) {
        // Expected
      }
      assertFalse(new File(this.folder, "outside.txt").exists());
      assertFalse(new File(this.folder.getParentFile(), "outside.txt").exists());
      AppSupervisor.deleteTree(target);
    }
    // The same with the archives for Windows
    File zipFile = new File(this.folder, "release.zip");
    ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(zipFile));
    zip.putNextEntry(new ZipEntry("Sweet Home 3D/Sweet Home 3D.exe"));
    zip.write(text);
    zip.putNextEntry(new ZipEntry("Sweet Home 3D\\app\\SweetHome3D.cfg"));
    zip.write(text);
    zip.close();
    File unzipped = new File(this.folder, "unzipped");
    AppReleases.unpack(zipFile, unzipped);
    assertTrue(new File(unzipped, "Sweet Home 3D.exe").isFile());
    assertTrue(new File(unzipped, "app/SweetHome3D.cfg").isFile());
    zip = new ZipOutputStream(new FileOutputStream(zipFile));
    zip.putNextEntry(new ZipEntry("Sweet Home 3D/../../outside.txt"));
    zip.write(text);
    zip.close();
    try {
      AppReleases.unpack(zipFile, new File(this.folder, "bad"));
      fail("Unpacked a file out of the folder");
    } catch (IOException ex) {
      // Expected
    }
    assertFalse(new File(this.folder, "outside.txt").exists());
  }

  /**
   * An update to a newer release: the homes come back with the permissions they had, the previous
   * version is kept, and a client is told that the tools changed.
   */
  @Test
  public void testUpdateRestartsInNewVersion() throws Exception {
    publish("1.1.0", createApplicationJar("1.1.0", null), this.keyPair);
    publish("1.2.0-beta.1", createApplicationJar("1.2.0-beta.1", null), this.keyPair);
    String status = call("app_status");
    assertTrue(status, status.contains("Sweet Home 3D isn't running"));
    assertTrue(status, status.contains("versions [1.0.0], current 1.0.0"));
    assertTrue(status, status.contains("Latest release: 1.1.0, newer than 1.0.0"));
    assertTrue(status, status.contains("the next app_restart or app_update moves this version to " + new File(this.root, "app")));
    // The version that is launched goes to the folder whose program keeps its path at each update
    String launchAnswer = launch();
    assertTrue(launchAnswer, launchAnswer.contains("Sweet Home 3D now runs from " + new File(this.root, "app/SweetHome3D-1.0.0.jar")
        + ", a path that stays the same at each update"));
    assertTrue(new File(this.root, "app/SweetHome3D-1.0.0.jar").isFile());
    assertFalse(new File(this.root, "versions/1.0.0").exists());
    assertEquals("1.0.0", read(this.root, "app.txt"));
    assertEquals("1.0.0", this.supervisor.getAppVersion());
    if (File.separatorChar == '/') {
      assertTrue(read(this.root, "sweethome3d.sh"), read(this.root, "sweethome3d.sh").contains("folder=\"$root/app\""));
    } else {
      assertTrue(read(this.root, "Sweet Home 3D.vbs"), read(this.root, "Sweet Home 3D.vbs").contains("\\app\\Sweet Home 3D.exe"));
    }
    long firstPid = getPid();
    // Launched by hand or by app_launch, a home has the permissions of a start by hand
    assertFalse(read("fake-session-1.0.0.json"), read("fake-session-1.0.0.json").contains("served"));
    assertTrue(read("fake-arguments-1.0.0.txt"), read("fake-arguments-1.0.0.txt").startsWith("--background --mcp-autostart --restore-session "));
    status = call("app_status");
    assertTrue(status, status.contains("Sweet Home 3D runs: version 1.0.0, process " + firstPid));
    assertTrue(status, status.contains(this.home.getPath()));

    // The user ticked "Allow saving", and the home has changes
    Files.write(new File(this.folder, "fake-allow-saving").toPath(), new byte [0]);
    Files.write(new File(this.folder, "fake-modified").toPath(), new byte [0]);

    // A client that listed the tools is told when they change, in the same conversation
    String address = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}\n"
        + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\"app_update\",\"arguments\":{\"version\":\"latest\"}}}\n";
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    HomeMCPBridge.run(new ByteArrayInputStream(address.getBytes("UTF-8")), out, this.folder, this.supervisor);
    String [] answers = new String(out.toByteArray(), "UTF-8").split("\n");
    assertTrue(answers [0], answers [0].contains("\"tool_of_1_0_0\""));
    assertTrue(answers [0], answers [0].contains("\"app_update\"") && answers [0].contains("\"app_rollback\""));
    String answer = answers [1];
    assertTrue(answer, answer.contains("\"isError\":false"));
    assertTrue(answer, answer.contains("Done: downloaded 0.0 MB, its SHA-256 digest is the one of the signed SHA256SUMS.txt, "
        + "unpacked in versions"));
    assertTrue(answer, answer.contains("saved " + this.home.getPath()));
    assertTrue(answer, answer.contains("quit 1.0.0, started 1.1.0 with [" + this.home.getPath() + "], its server answers"));
    assertEquals(Arrays.toString(answers), 3, answers.length);
    assertEquals("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/tools/list_changed\"}", answers [2]);

    assertEquals("1.1.0", getRunningVersion());
    assertFalse(AppSession.isProcessAlive(firstPid));
    assertEquals("1.1.0", this.supervisor.getCurrentVersion());
    assertEquals("1.0.0", this.supervisor.getPreviousVersion());
    assertEquals(Arrays.asList("1.0.0", "1.1.0"), this.supervisor.getInstalledVersions());
    // The new version took the place of the old one, which went back among the others
    assertTrue(new File(this.root, "app/SweetHome3D-1.1.0.jar").isFile());
    assertFalse(new File(this.root, "app/SweetHome3D-1.0.0.jar").exists());
    assertTrue(new File(this.root, "versions/1.0.0/SweetHome3D-1.0.0.jar").isFile());
    assertFalse(new File(this.root, "versions/1.1.0").exists());
    assertEquals("1.1.0", read(this.root, "app.txt"));
    assertFalse(answer, answer.contains("now runs from"));
    status = call("app_status");
    assertTrue(status, status.contains("Its program is " + new File(this.root, "app/SweetHome3D-1.1.0.jar")
        + ": the same path for every version"));
    // The home was saved with the label of the update before the old version quit
    assertTrue(read("fake-saved"), read("fake-saved").contains("\"label\":\"before update to 1.1.0\""));
    assertTrue(read("fake-saved"), read("fake-saved").contains("\"unsaved\":\"save_version\""));
    // The new version got the home and the permissions it had, once
    String session = read("fake-session-1.1.0.json");
    assertTrue(session, session.contains("\"path\":\"" + this.home.getPath() + "\""));
    assertTrue(session, session.contains("\"served\":true") && session.contains("\"saving\":true")
        && session.contains("\"editing\":true") && session.contains("\"webAccess\":false"));
    String [] sessionFiles = this.folder.list(new java.io.FilenameFilter() {
        public boolean accept(File dir, String name) {
          return name.startsWith("restore-session-");
        }
      });
    assertEquals(0, sessionFiles.length);
    // The user is told at the next window, and what was done is recorded
    String notice = AppSession.takeNotice(this.folder);
    assertTrue(notice, notice.startsWith("Sweet Home 3D was updated from 1.0.0 to 1.1.0 by Claude at "));
    assertTrue(read("updates.log"), read("updates.log").contains("\tupdate\t1.0.0 -> 1.1.0\tdone"));
    assertEquals(0, new File(this.root, "downloads").list().length);

    // Nothing newer: a version with a suffix is installed only by its name
    answer = call("app_update");
    assertTrue(answer, answer.startsWith("Nothing to do: the current version 1.1.0 isn't older than 1.1.0"));
    answer = call("app_update", "version", "1.0.0");
    assertTrue(answer, answer.startsWith("Nothing to do"));

    // Back to the previous version
    new File(this.folder, "fake-modified").delete();
    answer = call("app_rollback");
    assertTrue(answer, answer.startsWith("Done: quit 1.1.0, started 1.0.0 with"));
    assertEquals("1.0.0", getRunningVersion());
    assertEquals("1.0.0", this.supervisor.getCurrentVersion());
    assertEquals("1.1.0", this.supervisor.getPreviousVersion());
    assertTrue(new File(this.root, "app/SweetHome3D-1.0.0.jar").isFile());
    assertTrue(new File(this.root, "versions/1.1.0/SweetHome3D-1.1.0.jar").isFile());
    assertEquals(Arrays.asList("1.0.0", "1.1.0"), this.supervisor.getInstalledVersions());

    // Quit, then launched again with the homes it had: the permissions are the ones of a start by hand
    new File(this.folder, "fake-session-1.0.0.json").delete();
    answer = call("app_quit");
    assertTrue(answer, answer.contains("Sweet Home 3D quit"));
    assertNull(getRunningVersion());
    answer = call("app_quit");
    assertEquals("Sweet Home 3D isn't running.", answer);
    answer = call("app_launch");
    assertTrue(answer, answer.contains("opened [" + this.home.getPath() + "]"));
    assertFalse(read("fake-session-1.0.0.json"), read("fake-session-1.0.0.json").contains("served"));
    // Running already: an other home is opened by the application that runs
    File otherHome = new File(this.folder.getParentFile(), "other.sh3d");
    Files.write(otherHome.toPath(), new byte [] {1});
    long pid = getPid();
    answer = call("app_launch", "homes", new ArrayList<Object>(Arrays.asList(otherHome.getPath())));
    assertTrue(answer, answer.startsWith("Sweet Home 3D was running: opened [" + otherHome.getPath() + "]"));
    assertEquals(pid, getPid());
    answer = call("app_launch", "homes", new ArrayList<Object>(Arrays.asList("relative.sh3d")));
    assertTrue(answer, answer.startsWith("ERROR \"homes\" holds absolute paths"));
  }

  /**
   * A download that isn't the one the signed list tells, or a list signed by another key, is refused:
   * nothing is installed, and the version that runs isn't touched.
   */
  @Test
  public void testTamperedReleaseRefused() throws Exception {
    launch();
    long pid = getPid();
    // The file was replaced after the list of digests was signed
    publish("1.1.0", createApplicationJar("1.1.0", null), this.keyPair);
    synchronized (this.releaseFiles) {
      this.releaseFiles.put("/dl/v1.1.0/SweetHome3D-1.1.0.jar", createApplicationJar("1.1.0", "crash"));
    }
    String answer = call("app_update");
    assertTrue(answer, answer.startsWith("ERROR Refused: the SHA-256 digest of SweetHome3D-1.1.0.jar"));
    assertTrue(answer, answer.contains("Nothing was installed, and the current version runs as before"));
    assertEquals(pid, getPid());
    assertTrue(AppSession.isProcessAlive(pid));
    assertEquals("1.0.0", this.supervisor.getCurrentVersion());
    assertEquals(Arrays.asList("1.0.0"), this.supervisor.getInstalledVersions());
    assertFalse(new File(this.root, "versions/1.1.0").exists());
    assertFalse(new File(this.root, "versions/1.1.0.partial").exists());
    assertEquals(0, new File(this.root, "downloads").list().length);
    assertTrue(read("updates.log"), read("updates.log").contains("refused"));

    // The list and the file match, but the list is signed by a key this program doesn't have
    publish("1.1.0", createApplicationJar("1.1.0", null), this.otherKeyPair);
    answer = call("app_update", "version", "1.1.0");
    assertTrue(answer, answer.startsWith("ERROR Refused: the list of digests of the release 1.1.0 isn't signed by a key"));
    assertEquals(pid, getPid());
    assertFalse(new File(this.root, "versions/1.1.0").exists());
    // No signature at all
    synchronized (this.releaseFiles) {
      this.releaseFiles.remove("/dl/v1.1.0/SHA256SUMS.txt.sig");
    }
    answer = call("app_update", "version", "1.1.0");
    assertTrue(answer, answer.startsWith("ERROR The release 1.1.0 can't be checked"));
    assertFalse(new File(this.root, "versions/1.1.0").exists());
    // A build without key installs nothing
    AppSupervisor keyless = new AppSupervisor(this.folder, this.root, null, new ArrayList<PublicKey>());
    Map<String, Object> result = keyless.callTool("app_update", new LinkedHashMap<String, Object>());
    assertEquals(Boolean.TRUE, result.get("isError"));
    assertTrue(result.toString(), result.toString().contains("holds no key to check releases"));
    assertEquals(pid, getPid());
  }

  /**
   * A new version that doesn't start is left: the previous one is started again with the same homes.
   */
  @Test
  public void testVersionThatFailsIsRolledBack() throws Exception {
    launch();
    long pid = getPid();
    Files.write(new File(this.folder, "fake-allow-saving").toPath(), new byte [0]);
    publish("1.1.0", createApplicationJar("1.1.0", "crash"), this.keyPair);
    this.supervisor.setTimeouts(8000, 15000);
    String answer = call("app_update");
    assertTrue(answer, answer.startsWith("ERROR Failed: "));
    assertTrue(answer, answer.contains("started 1.1.0 but its process ended at once"));
    assertTrue(answer, answer.contains("switched back to 1.0.0 and started it again with the same homes: nothing was lost"));
    assertEquals("1.0.0", getRunningVersion());
    assertTrue(getPid() != pid);
    assertEquals("1.0.0", this.supervisor.getCurrentVersion());
    // The version that works is back in the folder it's launched from
    assertEquals("1.0.0", this.supervisor.getAppVersion());
    assertTrue(new File(this.root, "app/SweetHome3D-1.0.0.jar").isFile());
    assertTrue(new File(this.root, "versions/1.1.0/SweetHome3D-1.1.0.jar").isFile());
    // The homes and their permissions came back in the version that works
    String session = read("fake-session-1.0.0.json");
    assertTrue(session, session.contains("\"path\":\"" + this.home.getPath() + "\"") && session.contains("\"saving\":true"));
    assertTrue(read("updates.log"), read("updates.log").contains("\tupdate\t1.0.0 -> 1.1.0\tfailed: its process ended at once"));
    assertNull(AppSession.takeNotice(this.folder));
  }

  /**
   * Homes with changes that can't be saved stop everything, and nothing is quit.
   */
  @Test
  public void testUnsavedChanges() throws Exception {
    launch();
    long pid = getPid();
    Files.write(new File(this.folder, "fake-modified").toPath(), new byte [0]);
    // The user didn't tick "Allow saving"
    String answer = call("app_restart");
    assertTrue(answer, answer.startsWith("ERROR Nothing was done, and nothing was saved: " + this.home.getPath() + " has unsaved changes"));
    assertEquals(pid, getPid());
    // Allowed to save, but asked to refuse
    Files.write(new File(this.folder, "fake-allow-saving").toPath(), new byte [0]);
    for (String tool : new String [] {"app_restart", "app_quit", "app_rollback"}) {
      answer = call(tool, "unsaved", "refuse");
      assertTrue(answer, answer.startsWith("ERROR "));
      assertEquals(pid, getPid());
      assertTrue(AppSession.isProcessAlive(pid));
    }
    assertFalse(new File(this.folder, "fake-saved").exists());
    answer = call("app_restart", "unsaved", "discard");
    assertEquals("ERROR \"unsaved\" is save_version, save or refuse.", answer);
    // Saved, then restarted with the same home
    answer = call("app_restart", "unsaved", "save");
    assertTrue(answer, answer.startsWith("Done: saved " + this.home.getPath() + ", quit 1.0.0, started 1.0.0 with"));
    assertTrue(read("fake-saved"), read("fake-saved").contains("\"unsaved\":\"save\""));
    assertTrue(getPid() != pid);
  }

  /**
   * Nothing is done without the permission of the user, and a loop of restarts is stopped.
   */
  @Test
  public void testPermissionAndRestartLimit() throws Exception {
    AppSession.setUpdateAllowed(this.folder, false);
    for (String tool : new String [] {"app_launch", "app_restart", "app_update", "app_rollback", "app_quit"}) {
      String answer = call(tool);
      assertTrue(answer, answer.startsWith("ERROR Not allowed: the user didn't tick \"Allow Claude to update and restart Sweet Home 3D\""));
    }
    assertNull(getRunningVersion());
    String status = call("app_status");
    assertTrue(status, status.contains("The user didn't allow Claude to update and restart Sweet Home 3D"));
    assertTrue(call("app_status", "path", "x"), call("app_status", "path", "x").startsWith("ERROR The tool app_status has no argument \"path\""));

    AppSession.setUpdateAllowed(this.folder, true);
    launch();
    for (int i = 0; i < 3; i++) {
      String answer = call("app_restart");
      assertTrue(answer, answer.startsWith("Done: quit 1.0.0, started 1.0.0"));
    }
    long pid = getPid();
    String answer = call("app_restart");
    assertTrue(answer, answer.startsWith("ERROR Sweet Home 3D was restarted 3 times in the last 10 minutes"));
    assertEquals(pid, getPid());
    assertTrue(AppSession.isProcessAlive(pid));
    // An unknown version, or no version to go back to
    answer = call("app_rollback");
    assertTrue(answer, answer.startsWith("ERROR No previous version is installed"));
  }

  @Test
  public void testSessionFiles() throws Exception {
    // The file of a session is read once, in the application folder only
    File session = new File(this.folder, "restore-session-0123.json");
    Files.write(session.toPath(), ("{\"homes\":[{\"path\":\"" + this.home.getPath()
        + "\",\"served\":true,\"editing\":true,\"saving\":true,\"webAccess\":false},{\"path\":\"/no/such/home.sh3d\"}]}").getBytes("UTF-8"));
    String [] others = AppSession.parseArguments(new String [] {"--background", "--restore-session", session.getPath(), "-open", "x.sh3d"},
        this.folder);
    assertEquals(Arrays.asList("-open", "x.sh3d"), Arrays.asList(others));
    assertTrue(AppSession.isBackground());
    assertFalse(session.exists());
    assertEquals(Arrays.asList(this.home.getPath()), AppSession.takeHomesToOpen());
    assertTrue(AppSession.takeHomesToOpen().isEmpty());
    AppSession.Permissions permissions = AppSession.takeRestoredPermissions(this.home.getPath());
    assertNotNull(permissions);
    assertTrue(permissions.editing && permissions.saving && !permissions.webAccess);
    assertNull(AppSession.takeRestoredPermissions(this.home.getPath()));
    // A file elsewhere, or under another name, gives nothing
    File elsewhere = new File(this.folder.getParentFile(), "restore-session-0123.json");
    Files.write(elsewhere.toPath(), ("{\"homes\":[{\"path\":\"" + this.home.getPath() + "\",\"served\":true,\"saving\":true}]}").getBytes("UTF-8"));
    AppSession.parseArguments(new String [] {"--restore-session", elsewhere.getPath()}, this.folder);
    assertTrue(AppSession.takeHomesToOpen().isEmpty());
    assertNull(AppSession.takeRestoredPermissions(this.home.getPath()));
    File otherName = new File(this.folder, "mcp-permissions.json");
    Files.write(otherName.toPath(), ("{\"homes\":[{\"path\":\"" + this.home.getPath() + "\",\"served\":true}]}").getBytes("UTF-8"));
    AppSession.parseArguments(new String [] {"--restore-session", otherName.getPath()}, this.folder);
    assertTrue(AppSession.takeHomesToOpen().isEmpty());
    otherName.delete();

    // Permissions are kept from a start to the next only when the user asks
    assertNull(AppSession.getRememberedPermissions(this.folder, this.home.getPath()));
    AppSession.rememberPermissions(this.folder, this.home.getPath(), new AppSession.Permissions(true, true, false));
    assertNull(AppSession.getRememberedPermissions(this.folder, this.home.getPath()));
    AppSession.setPermissionsRemembered(this.folder, true);
    AppSession.rememberPermissions(this.folder, this.home.getPath(), new AppSession.Permissions(true, true, false));
    permissions = AppSession.getRememberedPermissions(this.folder, this.home.getPath());
    assertTrue(permissions.editing && permissions.saving && !permissions.webAccess);
    assertNull(AppSession.getRememberedPermissions(this.folder, "/other.sh3d"));
    AppSession.setPermissionsRemembered(this.folder, false);
    assertNull(AppSession.getRememberedPermissions(this.folder, this.home.getPath()));
  }
}

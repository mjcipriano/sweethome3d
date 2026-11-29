/*
 * AppReleases.java 29 nov. 2026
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

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * The releases of this program that {@link AppSupervisor} may install: where they are published,
 * how a download is checked, and how an archive is unpacked.
 * <p>A release is trusted when the file <code>SHA256SUMS.txt</code> published with it is signed
 * (<code>SHA256SUMS.txt.sig</code>, RSA with SHA-256) by a key whose public half is built into
 * this program, and when the digest of the downloaded file is the one this list gives. The page
 * of a release alone can't make this program run a file: it would also need the private key.</p>
 * @author Sweet Home 3D contributors
 */
public final class AppReleases {
  /** The repository whose releases are installed. No other source is accepted. */
  public static final String REPOSITORY = "mjcipriano/sweethome3d";
  public static final String CHECKSUMS_FILE = "SHA256SUMS.txt";
  public static final String SIGNATURE_FILE = "SHA256SUMS.txt.sig";

  private static final String API_URL = "https://api.github.com/repos/" + REPOSITORY + "/releases?per_page=30";
  private static final String DOWNLOAD_URL = "https://github.com/" + REPOSITORY + "/releases/download/";
  private static final long   MAX_DOWNLOAD_LENGTH = 600L * 1024 * 1024;
  private static final long   MAX_UNPACKED_LENGTH = 3L * 1024 * 1024 * 1024;
  private static final int    MAX_ENTRIES = 200000;
  private static final int    MAX_REDIRECTS = 5;

  private AppReleases() {
    // Utility class
  }

  /**
   * A published version.
   */
  public static final class Release {
    public final String  version;
    public final boolean prerelease;

    public Release(String version, boolean prerelease) {
      this.version = version;
      this.prerelease = prerelease;
    }
  }

  /**
   * Where releases are published.
   */
  public interface Source {
    /**
     * Returns the published versions.
     */
    List<Release> list() throws IOException;

    /**
     * Opens a file published with a version.
     */
    InputStream open(String version, String fileName) throws IOException;
  }

  /**
   * The releases of {@link #REPOSITORY} on GitHub, read over HTTPS from the hosts of GitHub only.
   */
  public static final class GitHubSource implements Source {
    private final String  apiUrl;
    private final String  downloadUrl;
    private final boolean localTest;

    public GitHubSource() {
      this(API_URL, DOWNLOAD_URL, false);
    }

    /**
     * Creates a source read from a server of this computer, for the tests of this program.
     * @throws IllegalArgumentException if the addresses aren't the ones of this computer
     */
    static GitHubSource createLocalTestSource(String apiUrl, String downloadUrl) {
      if (!apiUrl.startsWith("http://127.0.0.1:") || !downloadUrl.startsWith("http://127.0.0.1:")) {
        throw new IllegalArgumentException("A test source is a server of this computer");
      }
      return new GitHubSource(apiUrl, downloadUrl, true);
    }

    private GitHubSource(String apiUrl, String downloadUrl, boolean localTest) {
      this.apiUrl = apiUrl;
      this.downloadUrl = downloadUrl;
      this.localTest = localTest;
    }

    public List<Release> list() throws IOException {
      InputStream in = openUrl(this.apiUrl);
      String text;
      try {
        text = new String(readFully(in, 8 * 1024 * 1024), "UTF-8");
      } finally {
        in.close();
      }
      Object parsed;
      try {
        parsed = JSONParser.parse(text);
      } catch (RuntimeException ex) {
        throw new IOException("the list of releases can't be read");
      }
      List<Release> releases = new ArrayList<Release>();
      if (parsed instanceof List) {
        for (Object item : (List<?>)parsed) {
          if (item instanceof Map && ((Map<?, ?>)item).get("tag_name") instanceof String
              && !Boolean.TRUE.equals(((Map<?, ?>)item).get("draft"))) {
            String tag = (String)((Map<?, ?>)item).get("tag_name");
            String version = tag.startsWith("v") ? tag.substring(1) : tag;
            if (isVersion(version)) {
              releases.add(new Release(version, Boolean.TRUE.equals(((Map<?, ?>)item).get("prerelease"))));
            }
          }
        }
      }
      return releases;
    }

    public InputStream open(String version, String fileName) throws IOException {
      if (!isVersion(version) || !fileName.matches("[A-Za-z0-9._-]+")) {
        throw new IOException("not the name of a file of a release");
      }
      // The address is built here: the one a list of releases gives isn't followed
      return openUrl(this.downloadUrl + "v" + version + "/" + fileName);
    }

    private InputStream openUrl(String address) throws IOException {
      for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {
        URL url = new URL(address);
        checkHost(url);
        HttpURLConnection connection = (HttpURLConnection)url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(60000);
        connection.setRequestProperty("Accept", "application/vnd.github+json, application/octet-stream");
        connection.setRequestProperty("User-Agent", "SweetHome3D-updater");
        int status = connection.getResponseCode();
        if (status >= 300 && status < 400 && connection.getHeaderField("Location") != null) {
          address = new URL(url, connection.getHeaderField("Location")).toString();
          connection.disconnect();
          continue;
        } else if (status != 200) {
          connection.disconnect();
          throw new IOException("HTTP " + status + " for " + url.getHost() + url.getPath());
        }
        return connection.getInputStream();
      }
      throw new IOException("too many redirections");
    }

    private void checkHost(URL url) throws IOException {
      String host = url.getHost().toLowerCase(Locale.ENGLISH);
      if (this.localTest) {
        if (!"http".equals(url.getProtocol()) || !"127.0.0.1".equals(host)) {
          throw new IOException("a test source reads this computer only");
        }
      } else if (!"https".equals(url.getProtocol())
                 || !(host.equals("github.com") || host.equals("api.github.com")
                      || host.endsWith(".githubusercontent.com"))) {
        throw new IOException("releases are read from GitHub over HTTPS only, not from " + url.getProtocol() + "://" + host);
      }
    }
  }

  // ---- Versions ----

  /**
   * Returns <code>true</code> if a text is a version like <code>7.35.1</code> or <code>7.35.1-beta.2</code>.
   */
  public static boolean isVersion(String version) {
    return version != null && version.matches("\\d{1,4}\\.\\d{1,4}\\.\\d{1,4}(-[A-Za-z0-9]+(\\.[A-Za-z0-9]+)*)?");
  }

  /**
   * Compares two versions: a negative number if the first one is older.
   * A version with a suffix, as <code>-beta.1</code>, is older than the same one without.
   */
  public static int compareVersions(String version1, String version2) {
    String [] parts1 = version1.split("-", 2);
    String [] parts2 = version2.split("-", 2);
    String [] numbers1 = parts1 [0].split("\\.");
    String [] numbers2 = parts2 [0].split("\\.");
    for (int i = 0; i < Math.max(numbers1.length, numbers2.length); i++) {
      int number1 = i < numbers1.length ? Integer.parseInt(numbers1 [i]) : 0;
      int number2 = i < numbers2.length ? Integer.parseInt(numbers2 [i]) : 0;
      if (number1 != number2) {
        return number1 < number2 ? -1 : 1;
      }
    }
    if (parts1.length != parts2.length) {
      return parts1.length > parts2.length ? -1 : 1;
    } else if (parts1.length == 1) {
      return 0;
    }
    String [] ids1 = parts1 [1].split("\\.");
    String [] ids2 = parts2 [1].split("\\.");
    for (int i = 0; i < Math.max(ids1.length, ids2.length); i++) {
      if (i >= ids1.length || i >= ids2.length) {
        return ids1.length < ids2.length ? -1 : 1;
      }
      boolean number1 = ids1 [i].matches("\\d{1,9}");
      boolean number2 = ids2 [i].matches("\\d{1,9}");
      int comparison = number1 && number2
          ? Integer.valueOf(ids1 [i]).compareTo(Integer.valueOf(ids2 [i]))
          : number1 != number2 ? (number1 ? -1 : 1) : ids1 [i].compareTo(ids2 [i]);
      if (comparison != 0) {
        return comparison < 0 ? -1 : 1;
      }
    }
    return 0;
  }

  // ---- Downloads and their checks ----

  /**
   * Copies a file of a release in <code>target</code>.
   * @return the count of bytes written
   */
  public static long download(Source source, String version, String fileName, File target) throws IOException {
    InputStream in = source.open(version, fileName);
    try {
      OutputStream out = new FileOutputStream(target);
      try {
        byte [] buffer = new byte [65536];
        long length = 0;
        for (int count; (count = in.read(buffer)) > 0; ) {
          length += count;
          if (length > MAX_DOWNLOAD_LENGTH) {
            throw new IOException(fileName + " is larger than " + (MAX_DOWNLOAD_LENGTH / 1024 / 1024) + " MB");
          }
          out.write(buffer, 0, count);
        }
        return length;
      } finally {
        out.close();
      }
    } finally {
      in.close();
    }
  }

  /**
   * Returns the public keys built into this program, which sign the lists of digests of its releases.
   */
  public static List<PublicKey> getBuiltInKeys() {
    List<PublicKey> keys = new ArrayList<PublicKey>();
    for (int i = 1; i <= 4; i++) {
      InputStream in = AppReleases.class.getResourceAsStream("resources/update-key-" + i + ".pem");
      if (in != null) {
        try {
          keys.add(readPublicKey(new String(readFully(in, 65536), "UTF-8")));
        } catch (Exception ex) {
          // A key that can't be read signs nothing
        } finally {
          try {
            in.close();
          } catch (IOException ex) {
            // Read already
          }
        }
      }
    }
    return keys;
  }

  /**
   * Returns the RSA public key written at PEM format (<code>-----BEGIN PUBLIC KEY-----</code>).
   */
  public static PublicKey readPublicKey(String pem) throws Exception {
    String base64 = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s+", "");
    return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decodeBase64(base64)));
  }

  private static byte [] decodeBase64(String text) {
    return java.util.Base64.getMimeDecoder().decode(text);
  }

  /**
   * Returns <code>true</code> if <code>signature</code> is the one of <code>data</code> by one of the keys.
   * The signature is the bytes written by <code>openssl dgst -sha256 -sign</code>, or the same in base 64.
   */
  public static boolean isSigned(byte [] data, byte [] signature, List<PublicKey> keys) {
    List<byte []> candidates = new ArrayList<byte []>();
    candidates.add(signature);
    try {
      String text = new String(signature, "US-ASCII").trim();
      if (text.matches("[A-Za-z0-9+/=\\s]+")) {
        candidates.add(decodeBase64(text.replaceAll("\\s+", "")));
      }
    } catch (Exception ex) {
      // Not base 64
    }
    for (PublicKey key : keys) {
      for (byte [] candidate : candidates) {
        try {
          Signature verifier = Signature.getInstance("SHA256withRSA");
          verifier.initVerify(key);
          verifier.update(data);
          if (verifier.verify(candidate)) {
            return true;
          }
        } catch (Exception ex) {
          // Not signed by this key
        }
      }
    }
    return false;
  }

  /**
   * Returns the SHA-256 digest of a file in hexadecimal.
   */
  public static String getDigest(File file) throws IOException {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      InputStream in = new FileInputStream(file);
      try {
        byte [] buffer = new byte [65536];
        for (int count; (count = in.read(buffer)) > 0; ) {
          digest.update(buffer, 0, count);
        }
      } finally {
        in.close();
      }
      StringBuilder text = new StringBuilder();
      for (byte b : digest.digest()) {
        text.append(String.format("%02x", Integer.valueOf(b & 0xFF)));
      }
      return text.toString();
    } catch (java.security.NoSuchAlgorithmException ex) {
      throw new IOException("SHA-256 isn't available");
    }
  }

  /**
   * Returns the digest that a list written by <code>sha256sum</code> gives for a file, or <code>null</code>.
   */
  public static String getListedDigest(String checksums, String fileName) {
    for (String line : checksums.split("\\r?\\n")) {
      String [] parts = line.trim().split("\\s+", 2);
      if (parts.length == 2 && parts [0].matches("[0-9a-fA-F]{64}")) {
        String name = parts [1].startsWith("*") ? parts [1].substring(1) : parts [1];
        if (name.equals(fileName)) {
          return parts [0].toLowerCase(Locale.ENGLISH);
        }
      }
    }
    return null;
  }

  // ---- Archives ----

  /**
   * Unpacks a ZIP or a <code>tar.gz</code> archive of a release in <code>folder</code>, without the
   * folder <code>Sweet Home 3D</code> that holds the files of the archives for Windows and Linux.
   * No file is written out of <code>folder</code>.
   */
  public static void unpack(File archive, File folder) throws IOException {
    String name = archive.getName().toLowerCase(Locale.ENGLISH);
    InputStream in = new BufferedInputStream(new FileInputStream(archive));
    try {
      if (name.endsWith(".zip")) {
        unpackZip(in, folder);
      } else if (name.endsWith(".tar.gz") || name.endsWith(".tgz")) {
        unpackTar(new GZIPInputStream(in), folder);
      } else {
        throw new IOException(archive.getName() + " isn't a ZIP or a tar.gz archive");
      }
    } finally {
      in.close();
    }
  }

  /**
   * Returns the file of an entry in <code>folder</code>, or <code>null</code> for the top folder itself.
   * @throws IOException if the entry would be written out of the folder
   */
  private static File getEntryFile(File folder, String entryName) throws IOException {
    String name = entryName.replace('\\', '/');
    while (name.startsWith("./")) {
      name = name.substring(2);
    }
    if (name.equals("Sweet Home 3D") || name.equals("Sweet Home 3D/")) {
      return null;
    } else if (name.startsWith("Sweet Home 3D/")) {
      name = name.substring("Sweet Home 3D/".length());
    }
    if (name.length() == 0 || name.equals("/")) {
      return null;
    }
    if (name.startsWith("/") || name.matches("^[A-Za-z]:.*") || name.contains("\u0000")) {
      throw new IOException("the archive holds the absolute path " + entryName);
    }
    for (String part : name.split("/")) {
      if (part.equals("..")) {
        throw new IOException("the archive holds a path out of its folder: " + entryName);
      }
    }
    File file = new File(folder, name);
    String folderPath = folder.getCanonicalPath() + File.separator;
    if (!file.getCanonicalPath().startsWith(folderPath)) {
      throw new IOException("the archive holds a path out of its folder: " + entryName);
    }
    return file;
  }

  private static long copy(InputStream in, File file, long length, long total) throws IOException {
    file.getParentFile().mkdirs();
    OutputStream out = new FileOutputStream(file);
    try {
      byte [] buffer = new byte [65536];
      long remaining = length;
      while (length < 0 || remaining > 0) {
        int count = in.read(buffer, 0, length < 0 ? buffer.length : (int)Math.min(buffer.length, remaining));
        if (count <= 0) {
          if (length >= 0) {
            throw new IOException("the archive is cut short");
          }
          break;
        }
        total += count;
        remaining -= count;
        if (total > MAX_UNPACKED_LENGTH) {
          throw new IOException("the archive is too large once unpacked");
        }
        out.write(buffer, 0, count);
      }
    } finally {
      out.close();
    }
    return total;
  }

  private static void unpackZip(InputStream in, File folder) throws IOException {
    ZipInputStream zip = new ZipInputStream(in);
    long total = 0;
    int count = 0;
    for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
      if (++count > MAX_ENTRIES) {
        throw new IOException("the archive holds too many files");
      }
      File file = getEntryFile(folder, entry.getName());
      if (file == null) {
        continue;
      } else if (entry.isDirectory()) {
        file.mkdirs();
      } else {
        total = copy(zip, file, -1, total);
      }
    }
  }

  private static String getTarText(byte [] header, int offset, int length) throws IOException {
    int end = offset;
    while (end < offset + length && header [end] != 0) {
      end++;
    }
    return new String(header, offset, end - offset, "UTF-8");
  }

  private static long getTarNumber(byte [] header, int offset, int length) throws IOException {
    String text = getTarText(header, offset, length).trim();
    try {
      return text.length() == 0 ? 0 : Long.parseLong(text, 8);
    } catch (NumberFormatException ex) {
      throw new IOException("the archive can't be read");
    }
  }

  private static void readBlock(InputStream in, byte [] block, int length) throws IOException {
    int offset = 0;
    while (offset < length) {
      int count = in.read(block, offset, length - offset);
      if (count <= 0) {
        throw new IOException("the archive is cut short");
      }
      offset += count;
    }
  }

  private static void unpackTar(InputStream in, File folder) throws IOException {
    byte [] header = new byte [512];
    long total = 0;
    int count = 0;
    String longName = null;
    String longLink = null;
    while (true) {
      int read = in.read(header, 0, 512);
      if (read <= 0) {
        break;
      }
      if (read < 512) {
        readBlock(in, header, 512 - read);
      }
      boolean empty = true;
      for (byte b : header) {
        if (b != 0) {
          empty = false;
          break;
        }
      }
      if (empty) {
        break;
      }
      if (++count > MAX_ENTRIES) {
        throw new IOException("the archive holds too many files");
      }
      String name = getTarText(header, 0, 100);
      String prefix = getTarText(header, 345, 155);
      if (getTarText(header, 257, 5).equals("ustar") && prefix.length() > 0) {
        name = prefix + "/" + name;
      }
      long mode = getTarNumber(header, 100, 8);
      long size = getTarNumber(header, 124, 12);
      char type = (char)header [156];
      String link = getTarText(header, 157, 100);
      long padding = (512 - size % 512) % 512;
      if (type == 'L' || type == 'K' || type == 'x' || type == 'g') {
        // The long name of the next entry, as GNU tar or pax write it
        if (size > 1024 * 1024) {
          throw new IOException("the archive can't be read");
        }
        byte [] data = new byte [(int)size];
        readBlock(in, data, data.length);
        skip(in, padding);
        if (type == 'L') {
          longName = getTarText(data, 0, data.length);
        } else if (type == 'K') {
          longLink = getTarText(data, 0, data.length);
        } else if (type == 'x') {
          for (String record : new String(data, "UTF-8").split("\n")) {
            int space = record.indexOf(' ');
            int equal = record.indexOf('=');
            if (space > 0 && equal > space) {
              String key = record.substring(space + 1, equal);
              if (key.equals("path")) {
                longName = record.substring(equal + 1);
              } else if (key.equals("linkpath")) {
                longLink = record.substring(equal + 1);
              }
            }
          }
        }
        continue;
      }
      if (longName != null) {
        name = longName;
        longName = null;
      }
      if (longLink != null) {
        link = longLink;
        longLink = null;
      }
      File file = getEntryFile(folder, name);
      if (file == null) {
        skip(in, size + padding);
      } else if (type == '5') {
        file.mkdirs();
        skip(in, size + padding);
      } else if (type == '2') {
        // A link stays in the folder it's unpacked in
        if (link.startsWith("/") || link.contains("\u0000")) {
          throw new IOException("the archive holds a link out of its folder: " + name);
        }
        File target = new File(file.getParentFile(), link);
        if (!target.getCanonicalPath().startsWith(folder.getCanonicalPath() + File.separator)) {
          throw new IOException("the archive holds a link out of its folder: " + name);
        }
        file.getParentFile().mkdirs();
        try {
          Files.deleteIfExists(file.toPath());
          Files.createSymbolicLink(file.toPath(), new File(link).toPath());
        } catch (UnsupportedOperationException ex) {
          throw new IOException("links can't be created here");
        }
        skip(in, size + padding);
      } else if (type == '0' || type == 0 || type == '7') {
        total = copy(in, file, size, total);
        skip(in, padding);
        if ((mode & 0100) != 0) {
          file.setExecutable(true, false);
        }
      } else {
        // Devices, pipes and hard links have no place in a release
        throw new IOException("the archive holds what isn't a file, a folder or a link: " + name);
      }
    }
  }

  private static void skip(InputStream in, long length) throws IOException {
    byte [] buffer = new byte [8192];
    while (length > 0) {
      int count = in.read(buffer, 0, (int)Math.min(buffer.length, length));
      if (count <= 0) {
        throw new IOException("the archive is cut short");
      }
      length -= count;
    }
  }

  static byte [] readFully(InputStream in, int maxLength) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte [] buffer = new byte [8192];
    for (int count; (count = in.read(buffer)) > 0; ) {
      out.write(buffer, 0, count);
      if (out.size() > maxLength) {
        throw new IOException("the answer is too long");
      }
    }
    return out.toByteArray();
  }

  static byte [] readFile(File file, int maxLength) throws IOException {
    InputStream in = new FileInputStream(file);
    try {
      return readFully(in, maxLength);
    } finally {
      in.close();
    }
  }

  static InputStream toStream(byte [] data) {
    return new ByteArrayInputStream(data);
  }
}

/*
 * HomeScreenshots.java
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
package com.eteks.sweethome3d.viewcontroller;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.CRC32;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;

/**
 * The located screenshots of a home: pictures of its 3D view kept with the place they were taken
 * from. Each one is a PNG file and a JSON file with the same name, in a folder beside the file of
 * the home; the PNG file carries the same description in a text chunk, so the picture alone tells
 * where it was taken.
 * @author Sweet Home 3D contributors
 */
public final class HomeScreenshots {
  /** The keyword of the text chunk of a PNG file that holds the description of a screenshot. */
  public static final String PNG_KEYWORD = "SweetHome3D-screenshot";

  private static final byte [] PNG_SIGNATURE = {(byte)0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

  private HomeScreenshots() {
    // Utility class
  }

  /**
   * Returns the folder of the screenshots of a home: <code>&lt;its file&gt;.screenshots</code> beside
   * its file, or <code>null</code> if the home has no file yet.
   */
  public static File getFolder(Home home) {
    String folder = home.getProperty(FOLDER_PROPERTY);
    if (folder != null && folder.trim().length() > 0 && new File(folder).isAbsolute()) {
      return new File(folder);
    }
    String name = home.getName();
    return name != null ? new File(name + ".screenshots") : null;
  }

  /** The property of a home that holds the folder chosen for its screenshots, instead of the one beside its file. */
  public static final String FOLDER_PROPERTY = "com.eteks.sweethome3d.screenshotFolder";

  /**
   * Returns the camera of a screenshot as the <code>camera</code> of <code>get_3d_image</code>, with its level.
   */
  public static String getCameraJson(Home home) {
    Camera camera = home.getCamera();
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("x", round(camera.getX()));
    values.put("y", round(camera.getY()));
    values.put("z", round(camera.getZ()));
    values.put("yaw", round(Math.toDegrees(camera.getYaw())));
    values.put("pitch", round(Math.toDegrees(camera.getPitch())));
    values.put("fov", round(Math.toDegrees(camera.getFieldOfView())));
    Map<String, Object> json = new LinkedHashMap<String, Object>();
    json.put("camera", values);
    if (home.getSelectedLevel() != null) {
      json.put("level", home.getSelectedLevel().getName());
    }
    json.put("mode", camera == home.getTopCamera() ? "aerial" : "virtual_visitor");
    return AssistantShapeCommands.toJson(json);
  }

  /**
   * Returns the description of a picture of a home taken from its camera.
   */
  public static Map<String, Object> describe(Home home, String applicationVersion, int width, int height, String renderer,
                                             HomeMCPHandler.IdentifiedItem center, HomeMCPHandler.IdentifiedItem clicked,
                                             int [] clickedPixel, String note, Date date) {
    return describe(home, home.getCamera(), home.getCamera() == home.getTopCamera(), applicationVersion, width, height, renderer,
        center, clicked, clickedPixel, note, date);
  }

  /**
   * Returns the description of a picture of a home taken from a camera.
   * @param camera       where the picture was taken from
   * @param aerial       <code>true</code> if it's the camera of the aerial view
   * @param width,height the size of the picture, without its strip of information
   * @param center       what is drawn at the center of the picture, or <code>null</code>
   * @param clicked      what is drawn at the pixel clicked, or <code>null</code>
   * @param clickedPixel the pixel clicked, or <code>null</code>
   */
  public static Map<String, Object> describe(Home home, Camera camera, boolean aerial, String applicationVersion,
                                             int width, int height, String renderer,
                                             HomeMCPHandler.IdentifiedItem center, HomeMCPHandler.IdentifiedItem clicked,
                                             int [] clickedPixel, String note, Date date) {
    Map<String, Object> description = new LinkedHashMap<String, Object>();
    SimpleDateFormat idFormat = new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.ENGLISH);
    description.put("id", idFormat.format(date));
    description.put("date", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ENGLISH).format(date));
    if (home.getName() != null) {
      description.put("home", new File(home.getName()).getName());
    }
    List<File> versions = home.getName() != null ? HomeVersions.getVersions(home) : Collections.<File>emptyList();
    if (!versions.isEmpty()) {
      description.put("version", HomeVersions.getLabel(versions.get(0)));
    }
    if (applicationVersion != null && applicationVersion.length() > 0) {
      description.put("application", applicationVersion);
    }
    Level level = home.getSelectedLevel();
    Map<String, Object> cameraDescription = new LinkedHashMap<String, Object>();
    cameraDescription.put("mode", aerial ? "aerial" : "virtual_visitor");
    cameraDescription.put("x", round(camera.getX()));
    cameraDescription.put("y", round(camera.getY()));
    cameraDescription.put("z", round(camera.getZ()));
    if (level != null) {
      cameraDescription.put("height", round(camera.getZ() - level.getElevation()));
    }
    cameraDescription.put("yaw", round(Math.toDegrees(camera.getYaw())));
    cameraDescription.put("pitch", round(Math.toDegrees(camera.getPitch())));
    cameraDescription.put("fov", round(Math.toDegrees(camera.getFieldOfView())));
    if (center != null && center.getPoint() != null) {
      cameraDescription.put("look_at", Arrays.asList(round(center.getPoint() [0]), round(center.getPoint() [1]),
          round(center.getPoint() [2])));
    }
    description.put("camera", cameraDescription);
    if (level != null) {
      description.put("level", level.getName());
    }
    description.put("all_levels", Boolean.valueOf(home.getEnvironment().isAllLevelsVisible()));
    description.put("width", Integer.valueOf(width));
    description.put("height", Integer.valueOf(height));
    if (renderer != null) {
      description.put("renderer", renderer);
    }
    Map<String, Object> centerItem = describeItem(home, center);
    if (centerItem != null) {
      description.put("center", centerItem);
    }
    Map<String, Object> clickedItem = describeItem(home, clicked);
    if (clickedPixel != null) {
      if (clickedItem == null) {
        clickedItem = new LinkedHashMap<String, Object>();
        clickedItem.put("item", "nothing");
      }
      clickedItem.put("pixel", Arrays.asList(Integer.valueOf(clickedPixel [0]), Integer.valueOf(clickedPixel [1])));
      description.put("clicked", clickedItem);
    }
    if (note != null && note.trim().length() > 0) {
      description.put("note", note.trim());
    }
    return description;
  }

  private static Double round(double value) {
    return Double.valueOf(Math.round(value * 10) / 10.);
  }

  /**
   * Returns the id, the name, the part and the point of what is drawn at a pixel, or <code>null</code>.
   */
  private static Map<String, Object> describeItem(Home home, HomeMCPHandler.IdentifiedItem identified) {
    if (identified == null || identified.getItem() == null) {
      return null;
    }
    Map<String, Object> item = new LinkedHashMap<String, Object>();
    Object homeItem = identified.getItem();
    String id = HomeItemIds.getId(homeItem);
    if (id != null) {
      item.put("id", id);
    }
    String name = homeItem instanceof HomePieceOfFurniture ? ((HomePieceOfFurniture)homeItem).getName()
        : homeItem instanceof Room ? ((Room)homeItem).getName() : null;
    if (name != null) {
      item.put("name", name);
    }
    if (identified.getPieceName() != null) {
      item.put("part", identified.getPieceName());
    }
    if (identified.getMaterialName() != null) {
      item.put("material", identified.getMaterialName());
    }
    if (identified.getPoint() != null) {
      item.put("point", Arrays.asList(round(identified.getPoint() [0]), round(identified.getPoint() [1]),
          round(identified.getPoint() [2])));
    }
    return item;
  }

  /**
   * Returns the line that tells where a screenshot was taken, as the strip under its picture shows it.
   */
  public static String getSummary(Map<String, Object> description) {
    StringBuilder text = new StringBuilder();
    text.append(description.get("date") != null ? String.valueOf(description.get("date")).replace('T', ' ') : "");
    if (description.get("home") != null) {
      text.append("  ").append(description.get("home"));
    }
    if (description.get("level") != null) {
      text.append("  ").append(description.get("level"));
    }
    if (description.get("camera") instanceof Map) {
      Map<?, ?> camera = (Map<?, ?>)description.get("camera");
      text.append("  x ").append(format(camera.get("x"))).append(" y ").append(format(camera.get("y")))
          .append(" z ").append(format(camera.get("z"))).append("  yaw ").append(format(camera.get("yaw")))
          .append(" pitch ").append(format(camera.get("pitch"))).append(" fov ").append(format(camera.get("fov")));
    }
    Object pointed = description.get("clicked") != null ? description.get("clicked") : description.get("center");
    if (pointed instanceof Map) {
      Map<?, ?> item = (Map<?, ?>)pointed;
      text.append(description.get("clicked") != null ? "  clicked: " : "  center: ")
          .append(item.get("id") != null ? item.get("id") : item.get("item") != null ? item.get("item") : "")
          .append(item.get("name") != null ? " " + item.get("name") : "");
      if (item.get("point") instanceof List) {
        List<?> point = (List<?>)item.get("point");
        text.append(" at (").append(format(point.get(0))).append(", ").append(format(point.get(1))).append(", ")
            .append(format(point.get(2))).append(")");
      }
    }
    return text.toString().trim();
  }

  private static String format(Object number) {
    if (number instanceof Number) {
      double value = ((Number)number).doubleValue();
      return value == Math.rint(value) ? String.valueOf((long)value) : String.valueOf(value);
    }
    return String.valueOf(number);
  }

  /**
   * Returns the place a screenshot was taken from, or <code>null</code> if its description doesn't tell it.
   */
  public static HomeViewpoints.Pose getPose(Map<String, Object> description) {
    if (!(description.get("camera") instanceof Map)) {
      return null;
    }
    Map<?, ?> camera = (Map<?, ?>)description.get("camera");
    for (String key : new String [] {"x", "y", "z", "yaw", "pitch", "fov"}) {
      if (!(camera.get(key) instanceof Number)) {
        return null;
      }
    }
    return new HomeViewpoints.Pose(((Number)camera.get("x")).floatValue(), ((Number)camera.get("y")).floatValue(),
        ((Number)camera.get("z")).floatValue(), (float)Math.toRadians(((Number)camera.get("yaw")).doubleValue()),
        (float)Math.toRadians(((Number)camera.get("pitch")).doubleValue()),
        (float)Math.toRadians(((Number)camera.get("fov")).doubleValue()), "aerial".equals(camera.get("mode")));
  }

  /**
   * Writes a screenshot in <code>folder</code>: its picture with its description in a text chunk, and
   * its description in a JSON file of the same name.
   * @param png the picture, in the PNG format
   * @return the file of the picture
   */
  public static File save(File folder, byte [] png, Map<String, Object> description) throws IOException {
    if (!folder.isDirectory() && !folder.mkdirs()) {
      throw new IOException("The folder " + folder + " can't be created");
    }
    // An id of its own if two pictures are taken in the same second
    String id = String.valueOf(description.get("id"));
    String freeId = id;
    for (int index = 2; new File(folder, freeId + ".png").exists() || new File(folder, freeId + ".json").exists(); index++) {
      freeId = id + "-" + index;
    }
    description.put("id", freeId);
    String json = AssistantShapeCommands.toJson(description);
    File pictureFile = new File(folder, freeId + ".png");
    write(pictureFile, addText(png, PNG_KEYWORD, json));
    write(new File(folder, freeId + ".json"), json.getBytes("UTF-8"));
    return pictureFile;
  }

  private static void write(File file, byte [] content) throws IOException {
    OutputStream out = new FileOutputStream(file);
    try {
      out.write(content);
    } finally {
      out.close();
    }
  }

  private static byte [] readBytes(File file) throws IOException {
    InputStream in = new FileInputStream(file);
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte [] buffer = new byte [8192];
      int count;
      while ((count = in.read(buffer)) != -1) {
        out.write(buffer, 0, count);
      }
      return out.toByteArray();
    } finally {
      in.close();
    }
  }

  /**
   * Returns a PNG picture with an international text chunk added after its header.
   */
  static byte [] addText(byte [] png, String keyword, String text) throws IOException {
    if (png.length < 33 || !Arrays.equals(Arrays.copyOf(png, 8), PNG_SIGNATURE)) {
      throw new IOException("Not a PNG picture");
    }
    // After the signature, the header: 4 bytes of length (13), IHDR, 13 bytes and 4 bytes of CRC
    int headerEnd = 8 + 4 + 4 + 13 + 4;
    ByteArrayOutputStream data = new ByteArrayOutputStream();
    data.write(keyword.getBytes("ISO-8859-1"));
    // End of the keyword, no compression, compression method, empty language tag and translated keyword
    data.write(new byte [] {0, 0, 0, 0, 0});
    data.write(text.getBytes("UTF-8"));
    byte [] type = {'i', 'T', 'X', 't'};
    byte [] content = data.toByteArray();
    CRC32 crc = new CRC32();
    crc.update(type);
    crc.update(content);
    ByteArrayOutputStream out = new ByteArrayOutputStream(png.length + content.length + 12);
    out.write(png, 0, headerEnd);
    writeInt(out, content.length);
    out.write(type);
    out.write(content);
    writeInt(out, (int)crc.getValue());
    out.write(png, headerEnd, png.length - headerEnd);
    return out.toByteArray();
  }

  private static void writeInt(OutputStream out, int value) throws IOException {
    out.write(value >>> 24);
    out.write(value >>> 16);
    out.write(value >>> 8);
    out.write(value);
  }

  /**
   * Returns the text of the international text chunk of a PNG picture with the given keyword, or <code>null</code>.
   */
  static String getText(byte [] png, String keyword) throws IOException {
    if (png.length < 8 || !Arrays.equals(Arrays.copyOf(png, 8), PNG_SIGNATURE)) {
      return null;
    }
    int offset = 8;
    while (offset + 12 <= png.length) {
      int length = (png [offset] & 0xFF) << 24 | (png [offset + 1] & 0xFF) << 16 | (png [offset + 2] & 0xFF) << 8 | png [offset + 3] & 0xFF;
      if (length < 0 || offset + 12 + (long)length > png.length) {
        return null;
      }
      String type = new String(png, offset + 4, 4, "ISO-8859-1");
      if ("iTXt".equals(type)) {
        int start = offset + 8;
        int end = start;
        while (end < start + length && png [end] != 0) {
          end++;
        }
        if (keyword.equals(new String(png, start, end - start, "ISO-8859-1")) && end + 3 <= start + length
            && png [end + 1] == 0) {
          // After the keyword: compression flag and method, then language tag and translated keyword, each ended by 0
          int text = end + 3;
          for (int strings = 0; strings < 2 && text < start + length; text++) {
            if (png [text] == 0) {
              strings++;
            }
          }
          return new String(png, text, start + length - text, "UTF-8");
        }
      } else if ("IEND".equals(type)) {
        return null;
      }
      offset += 12 + length;
    }
    return null;
  }

  /**
   * Returns the description of the screenshot kept in a file: a PNG picture that carries it, or the JSON
   * file beside a picture.
   * @return the description, or <code>null</code> if the file has none
   */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> read(File file) throws IOException {
    String name = file.getName().toLowerCase(Locale.ENGLISH);
    String json = null;
    if (name.endsWith(".json")) {
      json = new String(readBytes(file), "UTF-8");
    } else {
      json = getText(readBytes(file), PNG_KEYWORD);
      if (json == null && name.lastIndexOf('.') > 0) {
        // A picture edited by a program that dropped its text: the file beside it
        File sidecar = new File(file.getParentFile(), file.getName().substring(0, file.getName().lastIndexOf('.')) + ".json");
        if (sidecar.isFile()) {
          json = new String(readBytes(sidecar), "UTF-8");
        }
      }
    }
    if (json == null) {
      return null;
    }
    try {
      Object parsed = JSONParser.parse(json);
      return parsed instanceof Map && ((Map<?, ?>)parsed).get("camera") instanceof Map ? (Map<String, Object>)parsed : null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns the descriptions of the screenshots of a home, the most recent first.
   */
  public static List<Map<String, Object>> list(Home home) {
    List<Map<String, Object>> screenshots = new ArrayList<Map<String, Object>>();
    File folder = getFolder(home);
    File [] files = folder != null ? folder.listFiles() : null;
    if (files != null) {
      for (File file : files) {
        if (file.isFile() && file.getName().toLowerCase(Locale.ENGLISH).endsWith(".json")) {
          try {
            Map<String, Object> description = read(file);
            if (description != null && description.get("id") != null) {
              screenshots.add(description);
            }
          } catch (IOException ex) {
            // A file that can't be read isn't listed
          }
        }
      }
    }
    Collections.sort(screenshots, new Comparator<Map<String, Object>>() {
        public int compare(Map<String, Object> screenshot1, Map<String, Object> screenshot2) {
          return String.valueOf(screenshot2.get("id")).compareTo(String.valueOf(screenshot1.get("id")));
        }
      });
    return screenshots;
  }

  /**
   * Returns the screenshot of a home with the given id, or the most recent one for <code>latest</code>,
   * or <code>null</code>.
   */
  public static Map<String, Object> get(Home home, String id) {
    List<Map<String, Object>> screenshots = list(home);
    if (id == null || "latest".equalsIgnoreCase(id.trim()) || "last".equalsIgnoreCase(id.trim())) {
      return screenshots.isEmpty() ? null : screenshots.get(0);
    }
    String searched = id.trim();
    if (searched.toLowerCase(Locale.ENGLISH).endsWith(".png") || searched.toLowerCase(Locale.ENGLISH).endsWith(".json")) {
      searched = searched.substring(0, searched.lastIndexOf('.'));
    }
    for (Map<String, Object> screenshot : screenshots) {
      if (searched.equals(String.valueOf(screenshot.get("id")))) {
        return screenshot;
      }
    }
    return null;
  }

  /**
   * Returns the file of the picture of a screenshot of a home.
   */
  public static File getPictureFile(Home home, Map<String, Object> description) {
    File folder = getFolder(home);
    return folder != null ? new File(folder, description.get("id") + ".png") : null;
  }

  /**
   * Returns the list of the screenshots of a home as a text.
   */
  public static String describe(Home home) {
    File folder = getFolder(home);
    if (folder == null) {
      return "This home has no file yet: its screenshots are kept beside its file, once the user saved it.";
    }
    List<Map<String, Object>> screenshots = list(home);
    if (screenshots.isEmpty()) {
      return "No located screenshot of this home yet. The user takes one with 3D view > Take located screenshot, or with "
          + "Screenshot here in the menu of a right click in the 3D view; they are kept in " + folder + ".";
    }
    StringBuilder text = new StringBuilder(screenshots.size() + (screenshots.size() == 1 ? " located screenshot" : " located screenshots")
        + " in " + folder + ", the most recent first:");
    for (Map<String, Object> screenshot : screenshots) {
      text.append("\n- ").append(screenshot.get("id")).append(": ").append(getSummary(screenshot));
      if (screenshot.get("note") != null) {
        text.append("  note: ").append(screenshot.get("note"));
      }
    }
    text.append("\nget_screenshot gives a picture with its description, and get_3d_image with \"screenshot\":\"<id>\" draws the home "
        + "as it is now from the same place.");
    return text.toString();
  }
}

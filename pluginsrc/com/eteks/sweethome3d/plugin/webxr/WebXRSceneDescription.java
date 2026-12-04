/*
 * WebXRSceneDescription.java 13 Nov 2026
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package com.eteks.sweethome3d.plugin.webxr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantGeneratedModel;
import com.eteks.sweethome3d.viewcontroller.GeneratedModelFaces;
import com.eteks.sweethome3d.viewcontroller.HomeTerrain;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Describes what the WebXR viewer needs to let a visitor walk in a home as in
 * a real one: its levels, its walls and the doors and windows standing in them,
 * and where the visitor starts. The exported 3D model only gives shapes; this
 * description gives the plan, so the viewer can stop the visitor at walls, let
 * them through doorways and put them on the floor of the right level.
 * <p>Lengths are in meters and angles in radians. <code>x</code> and
 * <code>z</code> are the plan axes (<code>z</code> is the plan <code>y</code>),
 * matching the axes of the exported model once scaled from centimeters.
 * @author Sweet Home 3D
 */
public class WebXRSceneDescription {
  /** A slab with more faces is described by the box of its size. */
  private static final int MAX_SLAB_FACES = 2000;

  private WebXRSceneDescription() {
    // Utility class
  }

  /**
   * Returns the key that designates an item of a home in the scene
   * description and in the names of its shapes in the exported model.
   */
  public static String getKey(com.eteks.sweethome3d.model.HomeObject item) {
    return com.eteks.sweethome3d.viewcontroller.HomeReviewNotes.getKey(item);
  }

  /**
   * Returns where a piece is, as its entry in the description tells it: in meters, with its key.
   */
  public static java.util.Map<String, Object> getPlace(HomePieceOfFurniture piece) {
    java.util.Map<String, Object> place = new java.util.LinkedHashMap<String, Object>();
    place.put("key", getKey(piece));
    place.put("x", Double.valueOf(piece.getX() / 100.));
    place.put("z", Double.valueOf(piece.getY() / 100.));
    place.put("width", Double.valueOf(piece.getWidth() / 100.));
    place.put("depth", Double.valueOf(piece.getDepth() / 100.));
    place.put("angle", Double.valueOf(piece.getAngle()));
    place.put("elevation", Double.valueOf(piece.getElevation() / 100.));
    place.put("height", Double.valueOf(piece.getHeight() / 100.));
    return place;
  }

  /**
   * Returns a light as the description tells it: its key, its level, where it shines from in meters
   * above the floor of its level, and whether it is lit.
   */
  public static java.util.Map<String, Object> getLight(HomePieceOfFurniture piece, int levelIndex) {
    java.util.Map<String, Object> light = new java.util.LinkedHashMap<String, Object>();
    light.put("key", getKey(piece));
    light.put("level", Integer.valueOf(levelIndex));
    light.put("x", Double.valueOf(piece.getX() / 100.));
    light.put("z", Double.valueOf(piece.getY() / 100.));
    light.put("y", Double.valueOf((piece.getElevation() + piece.getHeight() * 0.8) / 100.));
    float power = ((com.eteks.sweethome3d.model.HomeLight)piece).getPower();
    light.put("on", Boolean.valueOf(power > 0));
    light.put("power", Double.valueOf(power));
    return light;
  }

  /**
   * Returns <code>true</code> if a door has no leaf at all: a doorway, an arch.
   */
  private static boolean isPassage(HomePieceOfFurniture piece) {
    return piece instanceof com.eteks.sweethome3d.model.HomeDoorOrWindow
        && ((com.eteks.sweethome3d.model.HomeDoorOrWindow)piece).getSashes().length == 0
        && piece.getProperty("assistantDoorStyle") == null;
  }

  /**
   * Returns <code>true</code> if the leaves of a door are open in the home.
   */
  private static boolean isOpen(HomePieceOfFurniture piece) {
    if (piece.getProperty("assistantOpeningAngle") != null) {
      return true;
    }
    String style = piece.getProperty("assistantDoorStyle");
    if (style != null) {
      try {
        Object parsed = JSONParser.parse(style);
        Object open = parsed instanceof java.util.Map ? ((java.util.Map<?, ?>)parsed).get("open") : null;
        return open instanceof Number && ((Number)open).doubleValue() >= 0.5;
      } catch (RuntimeException ex) {
        return false;
      }
    }
    return false;
  }

  private static String getUse(java.util.Map<String, String> useLabels, HomePieceOfFurniture piece) {
    String label = useLabels != null ? useLabels.get(getKey(piece)) : null;
    return label != null ? ",\"use\":" + quote(label) : "";
  }

  private static void collectFurniture(List<HomePieceOfFurniture> furniture, List<HomePieceOfFurniture> pieces) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof com.eteks.sweethome3d.model.HomeFurnitureGroup) {
        collectFurniture(((com.eteks.sweethome3d.model.HomeFurnitureGroup)piece).getFurniture(), pieces);
      } else {
        pieces.add(piece);
      }
    }
  }

  /**
   * Returns the JSON description of the given <code>home</code>.
   */
  public static String toJSON(Home home) {
    return toJSON(home, null, 0);
  }

  /**
   * Returns the JSON description of the given <code>home</code>, with what the key of the visit does on
   * its pieces.
   * @param useLabels what the key does on the pieces that a visitor may change, by their key,
   *          or <code>null</code> if the page can't change the home
   * @param useReach how far the visitor reaches in centimeters
   */
  public static String toJSON(Home home, java.util.Map<String, String> useLabels, float useReach) {
    // Levels displayed in the 3D view, or one implicit level for a home without levels
    List<Level> levels = new ArrayList<Level>();
    for (Level level : home.getLevels()) {
      if (level.isViewableAndVisible()) {
        levels.add(level);
      }
    }
    boolean implicitLevel = home.getLevels().isEmpty();

    StringBuilder json = new StringBuilder("{\"version\":1,");
    if (useLabels != null) {
      // The page may ask the program to change the pieces that have a "use"
      json.append("\"useReach\":").append(meters(useReach)).append(',');
    }
    json.append("\"levels\":[");
    if (implicitLevel) {
      json.append("{\"name\":\"\",\"elevation\":0,\"height\":")
          .append(meters(home.getWallHeight())).append(",\"floor\":true}");
    } else {
      for (int i = 0; i < levels.size(); i++) {
        Level level = levels.get(i);
        if (i > 0) {
          json.append(',');
        }
        json.append("{\"name\":").append(quote(level.getName()))
            .append(",\"elevation\":").append(meters(level.getElevation()))
            .append(",\"height\":").append(meters(level.getHeight()))
            // Levels without any room (roofs for example) have no floor to walk on
            .append(",\"floor\":").append(hasRoom(home, level)).append('}');
      }
    }

    json.append("],\"walls\":[");
    boolean first = true;
    for (Wall wall : home.getWalls()) {
      int levelIndex = getLevelIndex(wall.getLevel(), levels, implicitLevel);
      if (levelIndex < 0) {
        continue;
      }
      if (!first) {
        json.append(',');
      }
      first = false;
      Float arcExtent = wall.getArcExtent();
      json.append("{\"x1\":").append(meters(wall.getXStart()))
          .append(",\"z1\":").append(meters(wall.getYStart()))
          .append(",\"x2\":").append(meters(wall.getXEnd()))
          .append(",\"z2\":").append(meters(wall.getYEnd()))
          .append(",\"thickness\":").append(meters(wall.getThickness()))
          .append(",\"arcExtent\":").append(number(arcExtent != null ? arcExtent.floatValue() : 0))
          .append(",\"height\":").append(meters(wall.getHeight() != null ? wall.getHeight().floatValue() : home.getWallHeight()))
          .append(",\"key\":").append(quote(getKey(wall)))
          .append(",\"level\":").append(levelIndex).append('}');
    }

    json.append("],\"openings\":[");
    first = true;
    List<HomePieceOfFurniture> doorsAndWindows = new ArrayList<HomePieceOfFurniture>();
    collectDoorsAndWindows(home.getFurniture(), doorsAndWindows);
    for (HomePieceOfFurniture piece : doorsAndWindows) {
      int levelIndex = getLevelIndex(piece.getLevel(), levels, implicitLevel);
      if (levelIndex < 0) {
        continue;
      }
      if (!first) {
        json.append(',');
      }
      first = false;
      json.append("{\"x\":").append(meters(piece.getX()))
          .append(",\"z\":").append(meters(piece.getY()))
          .append(",\"width\":").append(meters(piece.getWidth()))
          .append(",\"depth\":").append(meters(piece.getDepth()))
          .append(",\"angle\":").append(number(piece.getAngle()))
          .append(",\"sill\":").append(meters(piece.getElevation()))
          .append(",\"height\":").append(meters(piece.getHeight()))
          // Someone walks through a door, not through a window
          .append(",\"door\":").append(piece.getElevation() < 10 && piece.getHeight() > 150)
          .append(",\"key\":").append(quote(getKey(piece)))
          .append(",\"name\":").append(quote(piece.getName() != null ? piece.getName() : ""))
          // A doorway without any leaf is walked through; a door left open in the home too
          .append(",\"passage\":").append(isPassage(piece))
          .append(",\"open\":").append(isOpen(piece))
          .append(getUse(useLabels, piece))
          .append(",\"level\":").append(levelIndex).append('}');
    }

    // Furniture as boxes, for the game mode: what stops someone, what he may stand on or break
    json.append("],\"furniture\":[");
    first = true;
    List<HomePieceOfFurniture> allFurniture = new ArrayList<HomePieceOfFurniture>();
    collectFurniture(home.getFurniture(), allFurniture);
    for (HomePieceOfFurniture piece : allFurniture) {
      int levelIndex = getLevelIndex(piece.getLevel(), levels, implicitLevel);
      if (levelIndex < 0 || !piece.isVisible() || piece.isDoorOrWindow()) {
        continue;
      }
      if (!first) {
        json.append(',');
      }
      first = false;
      json.append("{\"x\":").append(meters(piece.getX()))
          .append(",\"z\":").append(meters(piece.getY()))
          .append(",\"width\":").append(meters(piece.getWidth()))
          .append(",\"depth\":").append(meters(piece.getDepth()))
          .append(",\"angle\":").append(number(piece.getAngle()))
          .append(",\"elevation\":").append(meters(piece.getElevation()))
          .append(",\"height\":").append(meters(piece.getHeight()))
          .append(",\"stairs\":").append(piece.getStaircaseCutOutShape() != null
              || piece.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY) != null)
          .append(",\"name\":").append(quote(piece.getName() != null ? piece.getName() : ""))
          .append(",\"key\":").append(quote(getKey(piece)))
          .append(getUse(useLabels, piece))
          .append(",\"shell\":").append(isShell(piece))
          .append(",\"level\":").append(levelIndex).append('}');
    }

    // Lights: what shines at night in the game mode
    json.append("],\"lights\":[");
    first = true;
    for (HomePieceOfFurniture piece : allFurniture) {
      int levelIndex = getLevelIndex(piece.getLevel(), levels, implicitLevel);
      if (levelIndex >= 0 && piece.isVisible() && piece instanceof com.eteks.sweethome3d.model.HomeLight) {
        json.append(first ? "" : ",").append(JSONParser.toJSON(getLight(piece, levelIndex)));
        first = false;
      }
    }

    // Rooms: where each level has a floor
    json.append("],\"rooms\":[");
    first = true;
    for (Room room : home.getRooms()) {
      int levelIndex = getLevelIndex(room.getLevel(), levels, implicitLevel);
      if (levelIndex < 0 || !room.isFloorVisible()) {
        continue;
      }
      if (!first) {
        json.append(',');
      }
      first = false;
      json.append("{\"level\":").append(levelIndex).append(",\"key\":").append(quote(getKey(room)))
          .append(",\"name\":").append(quote(room.getName() != null ? room.getName() : ""))
          .append(",\"points\":[");
      float [][] points = room.getPoints();
      for (int i = 0; i < points.length; i++) {
        json.append(i > 0 ? "," : "").append('[').append(meters(points [i][0])).append(',')
            .append(meters(points [i][1])).append(']');
      }
      json.append("]}");
    }

    // The ground built by set_terrain: triangles the visitor walks on
    json.append("],\"terrain\":[");
    first = true;
    for (float [][] triangle : HomeTerrain.getTriangles(home)) {
      json.append(first ? "" : ",").append('[');
      first = false;
      for (int i = 0; i < 3; i++) {
        json.append(i > 0 ? "," : "").append(meters(triangle [i][0])).append(',')
            .append(meters(triangle [i][1])).append(',').append(meters(triangle [i][2]));
      }
      json.append(']');
    }

    // Slabs: the triangles of their top, which may slope, to walk on
    json.append("],\"ramps\":[");
    first = true;
    for (HomePieceOfFurniture piece : allFurniture) {
      if (getLevelIndex(piece.getLevel(), levels, implicitLevel) < 0 || !piece.isVisible()) {
        continue;
      }
      List<GeneratedModelFaces.Face> faces = GeneratedModelFaces.isSlab(piece)
          ? GeneratedModelFaces.getFaces(piece, MAX_SLAB_FACES) : null;
      if (faces == null) {
        continue;
      }
      for (GeneratedModelFaces.Face face : faces) {
        float [][] points = face.points;
        // Faces turned upward
        double area = 0;
        for (int i = 0; i < points.length; i++) {
          float [] next = points [(i + 1) % points.length];
          area += points [i][0] * next [1] - next [0] * points [i][1];
        }
        if (area >= -1) {
          continue;
        }
        for (int i = 1; i < points.length - 1; i++) {
          json.append(first ? "" : ",").append('[');
          first = false;
          int [] corners = {0, i, i + 1};
          for (int j = 0; j < 3; j++) {
            float [] point = points [corners [j]];
            json.append(j > 0 ? "," : "").append(meters(point [0])).append(',')
                .append(meters(point [1])).append(',').append(meters(point [2]));
          }
          json.append(']');
        }
      }
    }

    // Stairs the visitor can climb: the ones which describe their flights
    json.append("],\"stairs\":[");
    first = true;
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      String stairs = piece.isVisible() ? getStairs(piece, levels, implicitLevel) : null;
      if (stairs != null) {
        if (!first) {
          json.append(',');
        }
        first = false;
        json.append(stairs);
      }
    }

    // The visitor starts where the virtual visitor of the home stands
    Camera observer = home.getObserverCamera();
    int startLevel = getLevelIndex(home.getSelectedLevel(), levels, implicitLevel);
    if (startLevel < 0) {
      startLevel = 0;
    }
    float levelElevation = implicitLevel || levels.isEmpty() ? 0 : levels.get(startLevel).getElevation();
    float eyeHeight = observer.getZ() - levelElevation;
    if (eyeHeight < 100 || eyeHeight > 200) {
      eyeHeight = 160;
    }
    json.append("],\"start\":{\"x\":").append(meters(observer.getX()))
        .append(",\"z\":").append(meters(observer.getY()))
        .append(",\"yaw\":").append(number(observer.getYaw()))
        .append(",\"eyeHeight\":").append(meters(eyeHeight))
        .append(",\"level\":").append(startLevel).append("}}");
    return json.toString();
  }

  /**
   * Returns <code>true</code> if <code>piece</code> is a roof or the ground built by the assistant
   * commands: a shape someone walks under or over, which the box of its size wouldn't describe.
   */
  private static boolean isShell(HomePieceOfFurniture piece) {
    String structure = piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY);
    return "roof".equals(structure)
        || "terrain".equals(structure)
        // The ceiling under a roof and the stakes around a lot aren't the box of their size either
        || "ceiling".equals(structure)
        || "site".equals(structure)
        // A slab is walked on by the triangles of its top
        || "slab".equals(structure) && GeneratedModelFaces.getFaces(piece, MAX_SLAB_FACES) != null
        || "true".equals(piece.getProperty(AssistantCommandExecutor.AUTO_ROOF_PROPERTY));
  }

  /**
   * Returns the index of <code>level</code> among the exported levels, or -1
   * if the items of this level aren't exported.
   */
  private static int getLevelIndex(Level level, List<Level> levels, boolean implicitLevel) {
    if (implicitLevel) {
      return 0;
    }
    return level != null ? levels.indexOf(level) : -1;
  }

  /**
   * Returns the description of the flights of <code>piece</code> if it's a staircase
   * generated with them, or <code>null</code>.
   */
  private static String getStairs(HomePieceOfFurniture piece, List<Level> levels, boolean implicitLevel) {
    String description = piece.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY);
    int levelIndex = getLevelIndex(piece.getLevel(), levels, implicitLevel);
    if (description == null && levelIndex >= 0 && piece.getStaircaseCutOutShape() != null
        && !piece.isDoorOrWindow() && piece.getWidth() > 0 && piece.getDepth() > 0 && piece.getHeight() > 30) {
      // A staircase of the catalog doesn't tell where its steps are: it's walked as one
      // flight over its whole area, climbing from its front to its back
      description = String.format(java.util.Locale.US, "%.2f,%.2f,%.2f|%.2f,%.2f,%.2f,%.2f,0,-1,0,%.2f",
          piece.getWidth(), piece.getDepth(), piece.getHeight(),
          -piece.getWidth() / 2, -piece.getDepth() / 2, piece.getWidth() / 2, piece.getDepth() / 2,
          piece.getHeight());
    }
    if (description == null || levelIndex < 0) {
      return null;
    }
    try {
      int separator = description.indexOf('|');
      String [] size = description.substring(0, separator).split(",");
      // The piece may have been resized or mirrored since it was generated
      float scaleX = piece.getWidth() / Float.parseFloat(size [0]);
      float scaleZ = piece.getDepth() / Float.parseFloat(size [1]);
      float scaleY = piece.getHeight() / Float.parseFloat(size [2]);
      int mirror = piece.isModelMirrored() ? -1 : 1;
      StringBuilder flights = new StringBuilder();
      float rise = 0;
      for (String flight : description.substring(separator + 1).split(";")) {
        String [] values = flight.split(",");
        float x1 = Float.parseFloat(values [0]) * scaleX * mirror;
        float x2 = Float.parseFloat(values [2]) * scaleX * mirror;
        float endHeight = Float.parseFloat(values [7]) * scaleY;
        rise = Math.max(rise, endHeight);
        if (flights.length() > 0) {
          flights.append(',');
        }
        flights.append("{\"x1\":").append(meters(Math.min(x1, x2)))
            .append(",\"z1\":").append(meters(Float.parseFloat(values [1]) * scaleZ))
            .append(",\"x2\":").append(meters(Math.max(x1, x2)))
            .append(",\"z2\":").append(meters(Float.parseFloat(values [3]) * scaleZ))
            .append(",\"ux\":").append(Integer.parseInt(values [4]) * mirror)
            .append(",\"uz\":").append(Integer.parseInt(values [5]))
            .append(",\"h0\":").append(meters(Float.parseFloat(values [6]) * scaleY))
            .append(",\"h1\":").append(meters(endHeight)).append('}');
      }
      // The level the top of the stairs leads to
      int topLevel = -1;
      if (!implicitLevel) {
        float top = levels.get(levelIndex).getElevation() + piece.getElevation() + rise;
        for (int i = 0; i < levels.size(); i++) {
          if (i != levelIndex && Math.abs(levels.get(i).getElevation() - top) < 30) {
            topLevel = i;
          }
        }
      }
      return "{\"level\":" + levelIndex + ",\"key\":" + quote(getKey(piece)) + ",\"topLevel\":" + topLevel
          + ",\"x\":" + meters(piece.getX()) + ",\"z\":" + meters(piece.getY())
          + ",\"angle\":" + number(piece.getAngle()) + ",\"base\":" + meters(piece.getElevation())
          + ",\"rise\":" + meters(rise) + ",\"flights\":[" + flights + "]}";
    } catch (RuntimeException ex) {
      // A description edited by hand
      return null;
    }
  }

  private static boolean hasRoom(Home home, Level level) {
    for (Room room : home.getRooms()) {
      if (room.getLevel() == level) {
        return true;
      }
    }
    return false;
  }

  private static void collectDoorsAndWindows(List<HomePieceOfFurniture> furniture,
                                             List<HomePieceOfFurniture> doorsAndWindows) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof HomeFurnitureGroup) {
        collectDoorsAndWindows(((HomeFurnitureGroup)piece).getFurniture(), doorsAndWindows);
      } else if (piece.isDoorOrWindow() && piece.isVisible()) {
        doorsAndWindows.add(piece);
      }
    }
  }

  private static String meters(float centimeters) {
    return number(centimeters / 100);
  }

  private static String number(float value) {
    if (Float.isNaN(value) || Float.isInfinite(value)) {
      return "0";
    }
    return String.format(Locale.US, "%.4f", value);
  }

  private static String quote(String text) {
    StringBuilder quoted = new StringBuilder("\"");
    if (text != null) {
      for (int i = 0; i < text.length(); i++) {
        char c = text.charAt(i);
        if (c == '"' || c == '\\') {
          quoted.append('\\').append(c);
        } else if (c < 0x20 || c > 0x7E) {
          quoted.append(String.format("\\u%04x", (int)c));
        } else {
          quoted.append(c);
        }
      }
    }
    return quoted.append('"').toString();
  }
}

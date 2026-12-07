/*
 * AssistantDoorStyles.java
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

import java.awt.geom.Area;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.Wall;

/**
 * The styles that the design assistant gives to a door: a model built at the size of the door,
 * with its frame, its casing, its leaves and its hardware. A door that swings keeps its place, its
 * size, its swing and the opening it cuts in its wall; a sliding door, a pocket door, a barn door
 * and a bifold door are fitted to the wall they stand in.
 * @author Sweet Home 3D
 */
class AssistantDoorStyles {
  /** The property of a door that holds the style it got. */
  static final String STYLE_PROPERTY = "assistantDoorStyle";

  static final List<String> KEYS = Arrays.asList("panels", "hardware", "hardware_color", "casing", "type", "open", "leaves", "glass", "side",
      "lite", "sidelights");
  private static final List<String> LITE_KEYS = Arrays.asList("shape", "width", "height", "center_height", "glass");
  private static final List<String> SIDELIGHT_KEYS = Arrays.asList("width", "glass", "side");
  private static final List<String> SIDELIGHT_SIDES = Arrays.asList("both", "left", "right");
  /** The room a lite leaves around it in its leaf, for the molding that holds its glass. */
  private static final double LITE_MARGIN = 7;
  /** The rail left between the molding of a lite and a row of panels it shortens. */
  private static final double LITE_RAIL = 3;
  /** The share of its height a row of panels keeps at least when a lite reaches it; under it, the row gives way. */
  private static final double LITE_GRAZED_ROW = 0.6;
  private static final List<String> TYPES = Arrays.asList("swing", "sliding", "pocket", "barn", "bifold");
  private static final List<String> PANELS = Arrays.asList("six", "four", "two", "shaker", "flush");
  private static final List<String> HARDWARE = Arrays.asList("knob", "lever", "pull", "none");
  private static final String DEFAULT_COLOR = "#F4F2EC";
  private static final String DEFAULT_HARDWARE_COLOR = "#C9A24A";
  private static final String GLASS_COLOR = "#BFD9E6";
  /** How far a barn door goes past its opening at each side, and the height of its rail above it. */
  private static final double BARN_OVERLAP = 3;
  private static final double BARN_RAIL = 12;

  /**
   * What a door becomes with a style: its place, its size, the part of it that is in its wall,
   * its sashes and the parts of its model.
   */
  static final class Fit {
    float        x, y, width, depth, height;
    float        wallDistance, wallThickness;
    /** The part of its front that cuts its wall: left, width, top and height, from 0 to 1. */
    float []     wallPart = {0, 1, 0, 1};
    Sash []      sashes;
    List<Object> parts = new ArrayList<Object>();
    /** <code>true</code> if the door was fitted to the wall it stands in. */
    boolean      fitted;
    /** The outline of the opening it cuts in its wall if it isn't a rectangle, or <code>null</code>. */
    String       cutOutShape;
  }

  /** Where a leaf is in its door: its origin, its direction, and the abscissas it is seen between. */
  private static final class Place {
    final double x, y, angle;
    double clipMin = Double.NEGATIVE_INFINITY;
    double clipMax = Double.POSITIVE_INFINITY;

    Place(double x, double y, double angle) {
      this.x = x;
      this.y = y;
      this.angle = angle;
    }
  }

  private AssistantDoorStyles() {
  }

  /**
   * Returns <code>true</code> if a command gives one of the keys of a style.
   */
  static boolean hasStyle(AssistantCommand command) {
    for (String key : KEYS) {
      if (command.has(key)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns <code>true</code> if a piece is a door that got a style.
   */
  static boolean isStyled(HomePieceOfFurniture piece) {
    return piece.getProperty(STYLE_PROPERTY) != null;
  }

  private static Map<String, Object> getStoredStyle(HomePieceOfFurniture piece) {
    Map<String, Object> style = new LinkedHashMap<String, Object>();
    String stored = piece.getProperty(STYLE_PROPERTY);
    if (stored != null) {
      try {
        Object parsed = JSONParser.parse(stored);
        if (parsed instanceof Map) {
          for (Map.Entry<?, ?> entry : ((Map<?, ?>)parsed).entrySet()) {
            style.put(String.valueOf(entry.getKey()), entry.getValue());
          }
        }
      } catch (RuntimeException ex) {
        // A new style
      }
    }
    return style;
  }

  private static String getType(Map<String, Object> style) {
    return style.get("type") != null ? style.get("type").toString() : "swing";
  }

  private static double number(Map<String, Object> style, String key, double defaultValue) {
    return style.get(key) instanceof Number ? ((Number)style.get(key)).doubleValue() : defaultValue;
  }

  /**
   * Returns the style of a door after a command: the one it has, changed by the keys of the command.
   * @throws IOException if the piece can't get a style or if a value isn't one of a style
   */
  static Map<String, Object> getStyle(HomePieceOfFurniture piece, AssistantCommand command, String id) throws IOException {
    if (!(piece instanceof HomeDoorOrWindow)) {
      throw new IOException(id + " isn't a door: \"type\", \"panels\", \"hardware\" and \"casing\" are the style of a door "
          + "added by add_door_or_window");
    }
    Map<String, Object> style = getStoredStyle(piece);
    boolean styled = !style.isEmpty();
    String oldType = getType(style);
    if (command.has("type")) {
      String type = String.valueOf(command.getParameters().get("type")).trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
      type = "slide".equals(type) || "slider".equals(type) || "bypass".equals(type) ? "sliding"
          : "bi_fold".equals(type) || "folding".equals(type) ? "bifold" : "hinged".equals(type) ? "swing" : type;
      if (!TYPES.contains(type)) {
        throw new IOException("the \"type\" of a door is one of " + TYPES);
      }
      style.put("type", type);
      if (!type.equals(oldType)) {
        // What belongs to the type it had
        style.remove("leaves");
        if ("swing".equals(type)) {
          style.remove("open");
        } else {
          // What belongs to a leaf that swings
          style.remove("lite");
          style.remove("_lite");
          style.remove("sidelights");
        }
      }
    }
    String type = getType(style);
    readLite(command, style, type);
    readSidelights(command, style, type);
    if ("swing".equals(type) && (!styled || "swing".equals(oldType)) && getLeaves((HomeDoorOrWindow)piece).isEmpty()) {
      throw new IOException(id + " isn't a door with a leaf that swings: give it a \"type\" (sliding, pocket, barn, bifold), "
          + "or give \"panels\", \"hardware\" and \"casing\" to a door that swings");
    }
    if (command.has("panels")) {
      String panels = String.valueOf(command.getParameters().get("panels")).trim().toLowerCase(Locale.ENGLISH);
      panels = "6".equals(panels) ? "six" : "4".equals(panels) ? "four" : "2".equals(panels) ? "two"
          : "flat".equals(panels) || "slab".equals(panels) || "none".equals(panels) || "0".equals(panels) ? "flush" : panels;
      if (!PANELS.contains(panels)) {
        throw new IOException("\"panels\" is one of " + PANELS);
      }
      style.put("panels", panels);
    }
    if (command.has("hardware")) {
      Object value = command.getParameters().get("hardware");
      String hardware = Boolean.FALSE.equals(value) ? "none" : String.valueOf(value).trim().toLowerCase(Locale.ENGLISH);
      hardware = "handle".equals(hardware) ? "lever" : hardware;
      if (!HARDWARE.contains(hardware)) {
        throw new IOException("\"hardware\" is one of " + HARDWARE);
      }
      style.put("hardware", hardware);
    }
    if (command.has("hardware_color")) {
      String color = command.getString("hardware_color");
      if (color == null || AssistantCommandExecutor.parseColor(color) == null) {
        throw new IOException("\"hardware_color\" must be written #RRGGBB");
      }
      style.put("hardware_color", color);
    }
    for (String key : new String [] {"casing", "glass"}) {
      if (command.has(key)) {
        if (!(command.getParameters().get(key) instanceof Boolean)) {
          throw new IOException("\"" + key + "\" is true or false");
        }
        style.put(key, command.getParameters().get(key));
      }
    }
    if (Boolean.TRUE.equals(style.get("glass")) && style.get("lite") != null) {
      if (command.has("lite")) {
        throw new IOException("a leaf with \"glass\":true is a pane in a frame already: give \"glass\":false with the \"lite\"");
      }
      style.remove("lite");
      style.remove("_lite");
    }
    if (command.has("open")) {
      double open = command.getDouble("open", Double.NaN);
      if (!(open >= 0 && open <= 1)) {
        throw new IOException("\"open\" goes from 0 (closed) to 1 (open)");
      } else if ("swing".equals(type)) {
        throw new IOException("\"open\" shows a sliding, pocket, barn or bifold door open: a door that swings is drawn closed, "
            + "with its swing in the plan");
      }
      style.put("open", Double.valueOf(open));
    }
    if (command.has("leaves")) {
      double leaves = command.getDouble("leaves", Double.NaN);
      if ("sliding".equals(type) ? !(leaves == 2 || leaves == 3 || leaves == 4)
          : "bifold".equals(type) ? !(leaves == 2 || leaves == 4) : true) {
        throw new IOException("\"leaves\" is 2, 3 or 4 for a sliding door and 2 or 4 for a bifold door");
      }
      style.put("leaves", Double.valueOf(leaves));
    }
    if (command.has("side")) {
      String side = String.valueOf(command.getParameters().get("side")).trim().toLowerCase(Locale.ENGLISH);
      if (!"left".equals(side) && !"right".equals(side)) {
        throw new IOException("\"side\" is left or right: the side a pocket or a barn door slides to, and the one a bifold "
            + "door of 2 leaves folds to, seen from its front");
      }
      style.put("side", side);
    }
    if (command.has("color")) {
      String color = command.getString("color");
      if (color == null || AssistantCommandExecutor.parseColor(color) == null) {
        throw new IOException("\"color\" must be written #RRGGBB");
      }
      style.put("color", color);
    } else if (style.get("color") == null && piece.getColor() != null) {
      // The color the door was painted with
      style.put("color", String.format("#%06X", piece.getColor().intValue() & 0xFFFFFF));
    }
    if (style.get("panels") == null) {
      style.put("panels", "swing".equals(type) ? "six" : "flush");
    }
    // The size of the opening of a barn door, wider and higher than it
    if ("barn".equals(oldType) && styled && (command.has("width") || command.has("height"))) {
      style.remove("_opening");
    }
    return style;
  }

  /**
   * Reads the lite of a command: a map that changes the one the door has, <code>true</code> for an
   * oval of clear glass, or <code>false</code> to take it away.
   */
  private static void readLite(AssistantCommand command, Map<String, Object> style, String type) throws IOException {
    if (!command.has("lite")) {
      return;
    }
    Object value = command.getParameters().get("lite");
    if (Boolean.FALSE.equals(value) || "none".equals(value)) {
      style.remove("lite");
      style.remove("_lite");
      return;
    }
    String syntax = "\"lite\" is {\"shape\":\"oval|arch|rect|half_round\",\"width\":N,\"height\":N,\"center_height\":N,"
        + "\"glass\":\"clear|frosted|leaded|beveled\"}, or false to take it away";
    if (!(value instanceof Map) && !Boolean.TRUE.equals(value)) {
      throw new IOException(syntax);
    } else if (!"swing".equals(type)) {
      throw new IOException("a lite is cut in the leaf of a door that swings: \"glass\":true glazes the leaves of a " + type + " door");
    }
    Map<String, Object> lite = new LinkedHashMap<String, Object>();
    if (style.get("lite") instanceof Map) {
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)style.get("lite")).entrySet()) {
        lite.put(String.valueOf(entry.getKey()), entry.getValue());
      }
    }
    if (value instanceof Map) {
      Map<?, ?> given = (Map<?, ?>)value;
      for (Object key : given.keySet()) {
        if (!LITE_KEYS.contains(key)) {
          throw new IOException("\"" + key + "\" isn't a key of a lite: " + syntax);
        }
      }
      if (given.get("shape") != null) {
        String shape = AssistantGlazing.getLiteShape(given.get("shape"));
        if (shape == null) {
          throw new IOException("the \"shape\" of a lite is one of " + AssistantGlazing.LITE_SHAPES);
        }
        if (!shape.equals(lite.get("shape"))) {
          // The size of its other shape
          lite.remove("width");
          lite.remove("height");
          lite.remove("center_height");
        }
        lite.put("shape", shape);
      }
      for (String key : new String [] {"width", "height", "center_height"}) {
        if (given.get(key) != null) {
          if (!(given.get(key) instanceof Number) || !(((Number)given.get(key)).doubleValue() >= 5)
              || !(((Number)given.get(key)).doubleValue() <= 1000)) {
            throw new IOException("the \"" + key + "\" of a lite is a number of cm");
          }
          lite.put(key, Double.valueOf(((Number)given.get(key)).doubleValue()));
        }
      }
      if (given.get("glass") != null) {
        String glass = AssistantGlazing.getGlass(given.get("glass"));
        if (glass == null) {
          throw new IOException("the \"glass\" of a lite is one of " + AssistantGlazing.GLASSES);
        }
        lite.put("glass", glass);
      }
    }
    if (lite.get("shape") == null) {
      lite.put("shape", "oval");
    }
    if (lite.get("glass") == null) {
      lite.put("glass", "clear");
    }
    style.put("lite", lite);
  }

  /**
   * Reads the sidelights of a command: a map that changes the ones the door has, <code>true</code>
   * for two sidelights of clear glass, or <code>false</code> to take them away.
   */
  private static void readSidelights(AssistantCommand command, Map<String, Object> style, String type) throws IOException {
    if (!command.has("sidelights")) {
      return;
    }
    Object value = command.getParameters().get("sidelights");
    if (Boolean.FALSE.equals(value) || "none".equals(value)) {
      style.remove("sidelights");
      return;
    }
    String syntax = "\"sidelights\" is {\"width\":N,\"glass\":\"clear|frosted|leaded|beveled\",\"side\":\"both|left|right\"}, "
        + "or false to take them away";
    if (!(value instanceof Map) && !Boolean.TRUE.equals(value)) {
      throw new IOException(syntax);
    } else if (!"swing".equals(type)) {
      throw new IOException("sidelights stand beside a door that swings, in its frame: a " + type + " door has none");
    }
    Map<String, Object> sidelights = new LinkedHashMap<String, Object>();
    if (style.get("sidelights") instanceof Map) {
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)style.get("sidelights")).entrySet()) {
        sidelights.put(String.valueOf(entry.getKey()), entry.getValue());
      }
    }
    if (value instanceof Map) {
      Map<?, ?> given = (Map<?, ?>)value;
      for (Object key : given.keySet()) {
        if (!SIDELIGHT_KEYS.contains(key)) {
          throw new IOException("\"" + key + "\" isn't a key of sidelights: " + syntax);
        }
      }
      if (given.get("width") != null) {
        if (!(given.get("width") instanceof Number) || !(((Number)given.get("width")).doubleValue() >= 15)
            || !(((Number)given.get("width")).doubleValue() <= 120)) {
          throw new IOException("the \"width\" of a sidelight goes from 15 to 120 cm, its jamb included");
        }
        sidelights.put("width", Double.valueOf(((Number)given.get("width")).doubleValue()));
      }
      if (given.get("glass") != null) {
        String glass = AssistantGlazing.getGlass(given.get("glass"));
        if (glass == null) {
          throw new IOException("the \"glass\" of sidelights is one of " + AssistantGlazing.GLASSES);
        }
        sidelights.put("glass", glass);
      }
      if (given.get("side") != null) {
        String side = String.valueOf(given.get("side")).trim().toLowerCase(Locale.ENGLISH);
        if (!SIDELIGHT_SIDES.contains(side)) {
          throw new IOException("the \"side\" of sidelights is one of " + SIDELIGHT_SIDES + ", seen from the front of the door");
        }
        sidelights.put("side", side);
      }
    }
    if (sidelights.get("width") == null) {
      sidelights.put("width", Double.valueOf(30));
    }
    if (sidelights.get("glass") == null) {
      sidelights.put("glass", "clear");
    }
    if (sidelights.get("side") == null) {
      sidelights.put("side", "both");
    }
    style.put("sidelights", sidelights);
  }

  /**
   * Returns the leaves of a door: for each sash that swings from a closed place along the width of
   * the door, {the abscissa of its hinge, the abscissa of its free edge, the ordinate of its face}
   * in cm from the middle of the door, x to its right and y to its front.
   */
  private static List<double []> getLeaves(HomeDoorOrWindow door) {
    return getLeaves(door.getSashes(), door.getWidth(), door.getDepth());
  }

  private static List<double []> getLeaves(Sash [] sashes, double width, double depth) {
    List<double []> leaves = new ArrayList<double []>();
    if (sashes != null) {
      for (Sash sash : sashes) {
        double direction = Math.cos(sash.getStartAngle());
        if (Math.abs(Math.sin(sash.getStartAngle())) > 0.2 || Math.abs(sash.getEndAngle() - sash.getStartAngle()) < 0.3
            || sash.getWidth() * width < 20) {
          continue;
        }
        double hinge = (sash.getXAxis() - 0.5) * width;
        double edge = hinge + (direction > 0 ? 1 : -1) * sash.getWidth() * width;
        leaves.add(new double [] {Math.max(-width / 2, Math.min(width / 2, hinge)),
                                  Math.max(-width / 2, Math.min(width / 2, edge)),
                                  (sash.getYAxis() - 0.5) * depth});
      }
    }
    return leaves;
  }

  private static void addBox(List<Object> parts, double x1, double x2, double y1, double y2, double z1, double z2, String color) {
    addBox(parts, new Place(0, 0, 0), Math.min(x1, x2), Math.max(x1, x2), y1, y2, z1, z2, color, 1);
  }

  /**
   * Adds a box of a leaf: from u1 to u2 along the leaf, from v1 to v2 across it.
   */
  private static void addBox(List<Object> parts, Place place, double u1, double u2, double v1, double v2, double z1, double z2,
                             String color, double opacity) {
    double angle = 0;
    double x;
    double y;
    if (place.angle == 0) {
      double x1 = Math.max(place.clipMin, place.x + u1);
      double x2 = Math.min(place.clipMax, place.x + u2);
      u1 = x1 - place.x;
      u2 = x2 - place.x;
      x = (x1 + x2) / 2;
      y = place.y + (v1 + v2) / 2;
    } else {
      double cos = Math.cos(place.angle);
      double sin = Math.sin(place.angle);
      x = place.x + (u1 + u2) / 2 * cos - (v1 + v2) / 2 * sin;
      y = place.y + (u1 + u2) / 2 * sin + (v1 + v2) / 2 * cos;
      angle = Math.toDegrees(place.angle);
    }
    if (u2 - u1 < 0.05 || v2 - v1 < 0.05 || z2 - z1 < 0.05) {
      return;
    }
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "box");
    part.put("x", Double.valueOf(x));
    part.put("y", Double.valueOf(y));
    part.put("z", Double.valueOf(z1));
    part.put("width", Double.valueOf(u2 - u1));
    part.put("depth", Double.valueOf(v2 - v1));
    part.put("height", Double.valueOf(z2 - z1));
    if (angle != 0) {
      part.put("yaw", Double.valueOf(angle));
    }
    part.put("color", color);
    if (opacity < 1) {
      part.put("opacity", Double.valueOf(opacity));
    }
    parts.add(part);
  }

  /**
   * Adds a cylinder across a leaf or a sphere, at u along the leaf and from v1 to v2 across it.
   */
  private static void addRound(List<Object> parts, Place place, String shape, double u, double v1, double v2, double z,
                               double diameter, String color) {
    double cos = Math.cos(place.angle);
    double sin = Math.sin(place.angle);
    double x = place.x + u * cos - (v1 + v2) / 2 * sin;
    if (v2 - v1 < 0.05 || x < place.clipMin + diameter / 2 || x > place.clipMax - diameter / 2) {
      return;
    }
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", shape);
    part.put("x", Double.valueOf(x));
    part.put("y", Double.valueOf(place.y + u * sin + (v1 + v2) / 2 * cos));
    part.put("z", Double.valueOf(z - diameter / 2));
    part.put("width", Double.valueOf(diameter));
    part.put("depth", Double.valueOf(v2 - v1));
    part.put("height", Double.valueOf(diameter));
    if ("cylinder".equals(shape)) {
      part.put("axis", "y");
    }
    if (place.angle != 0) {
      part.put("yaw", Double.valueOf(Math.toDegrees(place.angle)));
    }
    part.put("color", color);
    parts.add(part);
  }

  /**
   * Adds a leaf from 0 to <code>leafWidth</code> along its place and from <code>back</code> to
   * <code>front</code> across it: flush, with panels on both faces, or glazed.
   */
  private static void addLeaf(List<Object> parts, Place place, double leafWidth, double back, double front,
                              double bottom, double top, String panels, boolean glass, String color) {
    double scale = Math.max(0.5, Math.min(1.3, leafWidth / 81.5));
    double stile = 11 * scale;
    if (glass) {
      // A frame around a pane
      stile = Math.min(8, leafWidth * 0.12);
      addBox(parts, place, 0, stile, back, front, bottom, top, color, 1);
      addBox(parts, place, leafWidth - stile, leafWidth, back, front, bottom, top, color, 1);
      addBox(parts, place, stile, leafWidth - stile, back, front, top - stile, top, color, 1);
      addBox(parts, place, stile, leafWidth - stile, back, front, bottom, bottom + stile * 1.5, color, 1);
      double middle = (back + front) / 2;
      addBox(parts, place, stile, leafWidth - stile, middle - 0.3, middle + 0.3, bottom + stile * 1.5, top - stile, GLASS_COLOR, 0.3);
      return;
    }
    // The rails from the top down and the shares of the height left that the rows of panels take
    double [] rails;
    double [] rows;
    int columns;
    if ("six".equals(panels)) {
      rails = new double [] {11, 10, 13, 22};
      rows = new double [] {0.19, 0.47, 0.34};
      columns = 2;
    } else if ("four".equals(panels) || "two".equals(panels)) {
      rails = new double [] {11, 13, 22};
      rows = new double [] {0.6, 0.4};
      columns = "four".equals(panels) ? 2 : 1;
    } else if ("shaker".equals(panels)) {
      rails = new double [] {11, 16};
      rows = new double [] {1};
      columns = 1;
    } else {
      rails = new double [0];
      rows = new double [0];
      columns = 0;
    }
    if (columns == 2 && leafWidth < 50) {
      // A narrow leaf has one column of panels
      columns = 1;
    }
    double railsHeight = 0;
    for (double rail : rails) {
      railsHeight += rail * scale;
    }
    double mullion = 10 * scale;
    if (columns == 0 || top - bottom - railsHeight < 40 || leafWidth - stile * 2 - mullion * (columns - 1) < 9 * columns) {
      // A flush leaf
      addBox(parts, place, 0, leafWidth, back, front, bottom, top, color, 1);
      return;
    }
    double recess = Math.min(0.5, (front - back) * 0.15);
    addBox(parts, place, 0, leafWidth, back + recess, front - recess, bottom, top, color, 1);
    // Its stiles, and the one between its columns
    addBox(parts, place, 0, stile, back, front, bottom, top, color, 1);
    addBox(parts, place, leafWidth - stile, leafWidth, back, front, bottom, top, color, 1);
    double panelWidth = (leafWidth - stile * 2 - (columns - 1) * mullion) / columns;
    if (columns == 2) {
      addBox(parts, place, stile + panelWidth, stile + panelWidth + mullion, back, front, bottom, top, color, 1);
    }
    // Its rails and its panels, from the top down
    double free = top - bottom - railsHeight;
    double z = top;
    for (int i = 0; i < rails.length; i++) {
      addBox(parts, place, stile, leafWidth - stile, back, front, z - rails [i] * scale, z, color, 1);
      z -= rails [i] * scale;
      if (i < rows.length) {
        double rowHeight = free * rows [i];
        if (!"shaker".equals(panels) && rowHeight > 9 && panelWidth > 9) {
          // The raised field of each panel
          for (int column = 0; column < columns; column++) {
            double from = stile + column * (panelWidth + mullion) + 2.2;
            addBox(parts, place, from, from + panelWidth - 4.4, back + recess * 0.3, front - recess * 0.3,
                z - rowHeight + 2.2, z - 2.2, color, 1);
          }
        }
        z -= rowHeight;
      }
    }
  }

  /**
   * Adds a knob or a lever on both faces of a leaf, as far out of it as the door leaves room.
   * @param toward 1 if the lever points to the end of the leaf, -1 to its start
   */
  private static void addLatch(List<Object> parts, Place place, String hardware, double u, double toward, double back, double front,
                               double reachBack, double reachFront, double z, double scale, String color) {
    for (int face = 0; face < 2; face++) {
      double sign = face == 0 ? 1 : -1;
      double from = face == 0 ? front : back;
      double reach = Math.min(7, face == 0 ? reachFront : reachBack);
      if (reach < 1.5) {
        continue;
      }
      double s = reach / 7;
      double roseEnd = from + sign * 0.6 * s;
      double stemEnd = from + sign * 3 * s;
      addRound(parts, place, "cylinder", u, Math.min(from, roseEnd), Math.max(from, roseEnd), z, 6 * Math.max(0.7, s), color);
      addRound(parts, place, "cylinder", u, Math.min(roseEnd, stemEnd), Math.max(roseEnd, stemEnd), z, 2.2 * Math.max(0.7, s), color);
      if ("lever".equals(hardware)) {
        double end = from + sign * Math.min(reach, 4.6 * s);
        addBox(parts, place, Math.min(u - toward * 1.1, u + toward * 11 * scale), Math.max(u - toward * 1.1, u + toward * 11 * scale),
            Math.min(stemEnd - sign * 0.2, end), Math.max(stemEnd - sign * 0.2, end), z - 0.9, z + 0.9, color, 1);
      } else {
        double end = from + sign * reach;
        addRound(parts, place, "sphere", u, Math.min(stemEnd - sign * s, end), Math.max(stemEnd - sign * s, end), z,
            5.5 * Math.max(0.7, s), color);
      }
    }
  }

  /**
   * Adds the plate of a pull on both faces of a leaf that slides.
   */
  private static void addPull(List<Object> parts, Place place, double u, double back, double front, double z, String color) {
    addBox(parts, place, u - 1.2, u + 1.2, front, front + 0.3, z - 8, z + 8, color, 1);
    addBox(parts, place, u - 1.2, u + 1.2, back - 0.3, back, z - 8, z + 8, color, 1);
  }

  /**
   * Adds the jambs and the head of a door in its wall, with the boards of its casing against the two faces of the wall.
   */
  private static void addFrame(List<Object> parts, double width, double depth, double height, double left, double right, double leafTop,
                               double wallBack, double wallFront, boolean casing, String color) {
    double [][] frame = {{-width / 2, left, 0, height}, {right, width / 2, 0, height}, {left, right, leafTop, height}};
    for (double [] board : frame) {
      addBox(parts, board [0], board [1], wallBack, wallFront, board [2], board [3], color);
      if (casing) {
        addBox(parts, board [0], board [1], Math.max(-depth / 2, wallBack - 1.5), wallBack, board [2], board [3], color);
        addBox(parts, board [0], board [1], wallFront, Math.min(depth / 2, wallFront + 1.5), board [2], board [3], color);
      }
    }
  }

  /**
   * Returns what a door becomes with a style.
   */
  static Fit getFit(Home home, HomeDoorOrWindow door, Map<String, Object> style) throws IOException {
    Map<String, Object> oldStyle = getStoredStyle(door);
    String oldType = getType(oldStyle);
    String type = getType(style);
    String color = style.get("color") != null ? style.get("color").toString() : DEFAULT_COLOR;
    String panels = String.valueOf(style.get("panels"));
    String hardware = style.get("hardware") != null ? style.get("hardware").toString()
        : "swing".equals(type) ? "knob" : "pull";
    String hardwareColor = style.get("hardware_color") != null ? style.get("hardware_color").toString()
        : "barn".equals(type) ? "#2B2B2B" : DEFAULT_HARDWARE_COLOR;
    boolean casing = !Boolean.FALSE.equals(style.get("casing"));
    boolean glass = Boolean.TRUE.equals(style.get("glass"));
    double open = number(style, "open", 0);
    boolean right = "right".equals(style.get("side"));
    Fit fit = new Fit();
    fit.x = door.getX();
    fit.y = door.getY();
    fit.width = door.getWidth();
    fit.depth = door.getDepth();
    fit.height = door.getHeight();
    fit.wallDistance = door.getWallDistance();
    fit.wallThickness = door.getWallThickness();
    fit.sashes = door.getSashes();
    double cos = Math.cos(door.getAngle());
    double sin = Math.sin(door.getAngle());
    boolean fitted = !oldStyle.isEmpty() && !"swing".equals(oldType);
    if ("swing".equals(type) && !fitted) {
      // At the size it has
      addSwingDoor(fit, door, style, oldStyle, panels, glass, hardware, hardwareColor, casing, color);
      return fit;
    }

    // Its opening: its size, and its middle in the plan
    double openingWidth = door.getWidth();
    double openingHeight = door.getHeight();
    double centerX = door.getX();
    double centerY = door.getY();
    if ("barn".equals(oldType) && oldStyle.get("_opening") instanceof List && style.get("_opening") != null) {
      List<?> opening = (List<?>)oldStyle.get("_opening");
      openingWidth = ((Number)opening.get(0)).doubleValue();
      openingHeight = ((Number)opening.get(1)).doubleValue();
      double shift = ("right".equals(oldStyle.get("side")) ? -1 : 1) * (door.getWidth() / 2 - BARN_OVERLAP - openingWidth / 2);
      centerX += shift * cos;
      centerY += shift * sin;
    }
    // The wall it stands in, or the part of its depth that was in a wall
    double wallThickness = door.getWallThickness() > 0 && door.getWallThickness() <= 1
        ? door.getWallThickness() * door.getDepth() : door.getDepth();
    double zoneMiddle = door.getWallThickness() > 0 && door.getWallThickness() < 1
        ? (door.getWallDistance() + door.getWallThickness() / 2 - 0.5) * door.getDepth() : 0;
    double axisX = centerX - zoneMiddle * sin;
    double axisY = centerY + zoneMiddle * cos;
    for (Wall wall : home.getWalls()) {
      double length = wall.getLength();
      if (wall.getLevel() != door.getLevel() || length < 1 || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0) {
        continue;
      }
      double ux = (wall.getXEnd() - wall.getXStart()) / length;
      double uy = (wall.getYEnd() - wall.getYStart()) / length;
      if (Math.abs(ux * cos + uy * sin) > 0.95 && wall.containsPoint((float)centerX, (float)centerY, door.getDepth() / 2 + 2)) {
        wallThickness = wall.getThickness();
        double along = (centerX - wall.getXStart()) * ux + (centerY - wall.getYStart()) * uy;
        axisX = wall.getXStart() + along * ux;
        axisY = wall.getYStart() + along * uy;
        break;
      }
    }
    wallThickness = Math.max(4, wallThickness);

    double width = openingWidth;
    double height = openingHeight;
    // What stands out of the wall behind it and in front of it
    double backMargin = casing ? 1.5 : 0.2;
    double frontMargin = casing ? 1.5 : 0.2;
    double jamb = Math.min(5, width * 0.08);
    List<Object> parts = fit.parts;
    if ("swing".equals(type)) {
      // As a door of the catalog: its leaf at the front face of its wall
      backMargin = 1;
      frontMargin = 6;
      fit.sashes = new Sash [] {new Sash((float)(jamb / width), (float)((backMargin + wallThickness) / (backMargin + wallThickness + frontMargin)),
          (float)((width - 2 * jamb) / width), 0, -(float)Math.PI / 2)};
    } else {
      fit.sashes = new Sash [0];
    }
    int leaves = 1;
    double fold = 0;
    if ("sliding".equals(type)) {
      leaves = (int)number(style, "leaves", 2);
    } else if ("bifold".equals(type)) {
      leaves = (int)number(style, "leaves", width - 2 * jamb > 110 ? 4 : 2);
      // Its leaves folded come out of the wall
      fold = Math.toRadians(open * 80);
      frontMargin = Math.max(frontMargin, (width - 2 * jamb) / leaves * Math.sin(fold) + 3.5 - wallThickness / 2 + 0.5);
    } else if ("barn".equals(type)) {
      jamb = 2;
      backMargin = 0.2;
      frontMargin = 8;
      width = 2 * openingWidth + 2 * BARN_OVERLAP;
      height = openingHeight + BARN_RAIL;
    }
    double depth = backMargin + wallThickness + frontMargin;
    double wallBack = -depth / 2 + backMargin;
    double wallFront = wallBack + wallThickness;
    double wallMiddle = (wallBack + wallFront) / 2;
    // How far its sidelights put its leaf from its middle
    double sidelightShift = 0;
    if ("swing".equals(type)) {
      List<double []> swingLeaves = getLeaves(fit.sashes, width, depth);
      double head = addSwingParts(parts, width, depth, height, wallBack, wallFront, swingLeaves, panels, glass, hardware, hardwareColor,
          casing, color, style);
      double [] sidelights = getSidelightWidths(style, false);
      if (sidelights [0] + sidelights [1] > 0) {
        fit.sashes = addSidelights(parts, style, width, fit.sashes, sidelights, depth, height, head, swingLeaves, wallBack, wallFront,
            casing, color);
        sidelightShift = (sidelights [0] - sidelights [1]) / 2;
        width += sidelights [0] + sidelights [1];
      } else {
        style.remove("_sidelights");
      }
    } else if ("barn".equals(type)) {
      // Its opening is at its right half, where its leaf is when it's closed
      double openingRight = width / 2 - BARN_OVERLAP;
      double openingLeft = openingRight - openingWidth;
      // The lining of the opening
      addFrame(parts, openingWidth, depth, openingHeight, -openingWidth / 2 + jamb, openingWidth / 2 - jamb, openingHeight - jamb,
          wallBack, wallFront, false, color);
      for (Object part : parts) {
        @SuppressWarnings("unchecked")
        Map<String, Object> lining = (Map<String, Object>)part;
        lining.put("x", Double.valueOf(((Number)lining.get("x")).doubleValue() + (openingLeft + openingRight) / 2));
      }
      double leafWidth = openingWidth + 2 * BARN_OVERLAP;
      double thickness = 3.5;
      double back = wallFront + 1.2;
      Place place = new Place(openingLeft - BARN_OVERLAP - open * openingWidth, back + thickness / 2, 0);
      double top = openingHeight + 2;
      addLeaf(parts, place, leafWidth, -thickness / 2, thickness / 2, 1, top, panels, glass, color);
      // Its rail on the wall, and the hangers of its leaf
      double railZ = openingHeight + 6;
      addBox(parts, -width / 2, width / 2, wallFront, wallFront + 1, railZ - 2, railZ + 2, hardwareColor);
      for (double u : new double [] {leafWidth * 0.18, leafWidth * 0.82}) {
        addBox(parts, place, u - 2, u + 2, thickness / 2, thickness / 2 + 0.5, top - 12, railZ + 3, hardwareColor, 1);
        addRound(parts, place, "cylinder", u, -thickness / 2 - 0.2 + 0.2, thickness / 2, railZ + 3.5, 7, hardwareColor);
      }
      if (!"none".equals(hardware)) {
        // A bar on its front, a plate on its back
        double u = leafWidth - 9;
        addBox(parts, place, u - 1.2, u + 1.2, thickness / 2 + 2, thickness / 2 + 3.2, 85, 115, hardwareColor, 1);
        addBox(parts, place, u - 1.2, u + 1.2, thickness / 2, thickness / 2 + 2, 86, 89, hardwareColor, 1);
        addBox(parts, place, u - 1.2, u + 1.2, thickness / 2, thickness / 2 + 2, 111, 114, hardwareColor, 1);
        addBox(parts, place, u - 1.2, u + 1.2, -thickness / 2 - 0.3, -thickness / 2, 92, 108, hardwareColor, 1);
      }
      fit.wallPart = new float [] {(float)((openingLeft + width / 2) / width), (float)(openingWidth / width),
                                   (float)(BARN_RAIL / height), (float)(openingHeight / height)};
    } else {
      double left = -width / 2 + jamb;
      double innerRight = width / 2 - jamb;
      double inner = innerRight - left;
      double leafTop = height - jamb;
      addFrame(parts, width, depth, height, left, innerRight, leafTop, wallBack, wallFront, casing, color);
      double z = leafTop > 150 ? 96 : leafTop * 0.46;
      if ("sliding".equals(type)) {
        // Leaves on two tracks, which go over each other
        double overlap = 4;
        double leafWidth = (inner + overlap * (leaves - 1)) / leaves;
        double thickness = Math.min(2.4, wallThickness * 0.3);
        addBox(parts, left, innerRight, wallMiddle - thickness * 1.6, wallMiddle + thickness * 1.6, leafTop - 2, leafTop, color);
        for (int i = 0; i < leaves; i++) {
          double start = left + i * (leafWidth - overlap);
          if (i % 2 == 1) {
            start -= open * (leafWidth - overlap - 3);
          }
          Place place = new Place(start, wallMiddle + (i % 2 == 0 ? -0.7 : 0.7) * thickness, 0);
          place.clipMin = left;
          place.clipMax = innerRight;
          addLeaf(parts, place, leafWidth, -thickness / 2, thickness / 2, 0.6, leafTop - 2, panels, glass, color);
          if (!"none".equals(hardware)) {
            addPull(parts, place, i % 2 == 0 ? 6 : leafWidth - 6, -thickness / 2, thickness / 2, z, hardwareColor);
          }
        }
      } else if ("pocket".equals(type)) {
        // One leaf that slides into the wall at its left
        double thickness = Math.min(3.5, wallThickness * 0.35);
        Place place = new Place(left - open * (inner - 6), wallMiddle, 0);
        place.clipMin = left;
        place.clipMax = innerRight;
        addLeaf(parts, place, inner, -thickness / 2, thickness / 2, 0.6, leafTop - 0.3, panels, glass, color);
        if (!"none".equals(hardware)) {
          addPull(parts, place, inner - 5, -thickness / 2, thickness / 2, z, hardwareColor);
        }
      } else {
        // Pairs of leaves that fold toward the front, at its left, and at its right if it has 4
        double leafWidth = inner / leaves;
        double thickness = Math.min(3, wallThickness * 0.35);
        double track = wallMiddle;
        addBox(parts, left, innerRight, track - thickness, track + thickness, leafTop - 2, leafTop, color);
        for (int pair = 0; pair < leaves / 2; pair++) {
          double pivot = pair == 0 ? left : innerRight;
          double direction = pair == 0 ? 1 : -1;
          // Its first leaf turns at the jamb, its second one comes back to the track
          double first = pair == 0 ? fold : Math.PI - fold;
          double second = pair == 0 ? -fold : Math.PI + fold;
          double elbowX = pivot + direction * leafWidth * Math.cos(fold);
          double elbowY = track + leafWidth * Math.sin(fold);
          Place [] places = {new Place(pivot, track, first), new Place(elbowX, elbowY, second)};
          if (fold == 0) {
            // Flat in their track
            places = new Place [] {new Place(pair == 0 ? left : innerRight - leafWidth, track, 0),
                                   new Place(pair == 0 ? left + leafWidth : innerRight - 2 * leafWidth, track, 0)};
          }
          for (int i = 0; i < 2; i++) {
            addLeaf(parts, places [i], leafWidth - 0.4, -thickness / 2, thickness / 2, 0.6, leafTop - 2, panels, glass, color);
          }
          if (!"none".equals(hardware)) {
            // A small knob on the leaf that leads, near the fold
            Place leading = places [1];
            double u = fold == 0 ? (pair == 0 ? 5 : leafWidth - 5) : 5;
            boolean frontIsPositive = fold == 0 || pair == 0;
            if (frontIsPositive) {
              addRound(parts, leading, "cylinder", u, thickness / 2, thickness / 2 + 1.4, z, 1.4, hardwareColor);
              addRound(parts, leading, "sphere", u, thickness / 2 + 1, thickness / 2 + 3.2, z, 3, hardwareColor);
            } else {
              addRound(parts, leading, "cylinder", u, -thickness / 2 - 1.4, -thickness / 2, z, 1.4, hardwareColor);
              addRound(parts, leading, "sphere", u, -thickness / 2 - 3.2, -thickness / 2 - 1, z, 3, hardwareColor);
            }
          }
        }
      }
    }
    if (right && !"swing".equals(type) && !"sliding".equals(type) && !("bifold".equals(type) && leaves == 4)) {
      // The same, seen in a mirror
      for (Object part : parts) {
        @SuppressWarnings("unchecked")
        Map<String, Object> mirrored = (Map<String, Object>)part;
        mirrored.put("x", Double.valueOf(-((Number)mirrored.get("x")).doubleValue()));
        if (mirrored.get("yaw") != null) {
          mirrored.put("yaw", Double.valueOf(-((Number)mirrored.get("yaw")).doubleValue()));
        }
      }
      fit.wallPart [0] = 1 - fit.wallPart [0] - fit.wallPart [1];
    }
    addSpecks(parts, width, depth, height, color);
    fit.width = (float)width;
    fit.depth = (float)depth;
    fit.height = (float)height;
    fit.wallDistance = (float)(backMargin / depth);
    fit.wallThickness = (float)(wallThickness / depth);
    // The middle of the door in the plan: its wall part on the axis of the wall, its opening where it was
    double across = (frontMargin - backMargin) / 2;
    double along = "barn".equals(type) ? (right ? 1 : -1) * (width / 2 - BARN_OVERLAP - openingWidth / 2) : -sidelightShift;
    fit.x = (float)(axisX + along * cos - across * sin);
    fit.y = (float)(axisY + along * sin + across * cos);
    if ("barn".equals(type)) {
      style.put("_opening", Arrays.asList(Double.valueOf(openingWidth), Double.valueOf(openingHeight)));
    } else {
      style.remove("_opening");
    }
    fit.fitted = true;
    return fit;
  }

  /**
   * Two specks at opposite corners keep the model at the size of the door.
   */
  private static void addSpecks(List<Object> parts, double width, double depth, double height, String color) {
    addBox(parts, -width / 2, -width / 2 + 0.06, -depth / 2, -depth / 2 + 0.06, 0, 0.06, color);
    addBox(parts, width / 2 - 0.06, width / 2, depth / 2 - 0.06, depth / 2, height - 0.06, height, color);
  }

  /**
   * Builds the model of a door that swings at the size it has, around the leaves its sashes give.
   * Its sidelights are added to its width, or taken from it, and its leaves stay where they are.
   */
  private static void addSwingDoor(Fit fit, HomeDoorOrWindow door, Map<String, Object> style, Map<String, Object> oldStyle,
                                   String panels, boolean glass, String hardware, String hardwareColor,
                                   boolean casing, String color) throws IOException {
    double total = door.getWidth();
    double depth = door.getDepth();
    double height = door.getHeight();
    boolean mirrored = door.isModelMirrored();
    // The shares of its width that the sidelights it has take, at the left and at the right of its model
    double oldLeft = 0;
    double oldRight = 0;
    if (oldStyle.get("_sidelights") instanceof List && ((List<?>)oldStyle.get("_sidelights")).size() >= 2) {
      List<?> shares = (List<?>)oldStyle.get("_sidelights");
      oldLeft = shares.get(0) instanceof Number ? ((Number)shares.get(0)).doubleValue() : 0;
      oldRight = shares.get(1) instanceof Number ? ((Number)shares.get(1)).doubleValue() : 0;
      if (!(oldLeft >= 0 && oldRight >= 0 && oldLeft + oldRight < 0.9)) {
        oldLeft = 0;
        oldRight = 0;
      }
    }
    double width = total * (1 - oldLeft - oldRight);
    Sash [] sashes = door.getSashes();
    Sash [] doorSashes = sashes;
    if (oldLeft + oldRight > 0) {
      // Its sashes, in the door without its sidelights
      doorSashes = new Sash [sashes.length];
      for (int i = 0; i < sashes.length; i++) {
        doorSashes [i] = new Sash((float)((sashes [i].getXAxis() - oldLeft) * total / width), sashes [i].getYAxis(),
            (float)(sashes [i].getWidth() * total / width), sashes [i].getStartAngle(), sashes [i].getEndAngle());
      }
    }
    // The part of its depth that is in its wall
    double wallBack = -depth / 2;
    double wallFront = depth / 2;
    if (door.getWallThickness() > 0 && door.getWallThickness() < 1) {
      wallBack = -depth / 2 + door.getWallDistance() * depth;
      wallFront = Math.min(depth / 2, wallBack + door.getWallThickness() * depth);
    }
    List<double []> leaves = getLeaves(doorSashes, width, depth);
    double head = addSwingParts(fit.parts, width, depth, height, wallBack, wallFront, leaves, panels, glass,
        hardware, hardwareColor, casing, color, style);
    double [] sidelights = getSidelightWidths(style, mirrored);
    fit.sashes = doorSashes;
    if (sidelights [0] + sidelights [1] > 0) {
      fit.sashes = addSidelights(fit.parts, style, width, doorSashes, sidelights, depth, height, head, leaves, wallBack, wallFront,
          casing, color);
    } else {
      style.remove("_sidelights");
    }
    fit.width = (float)(width + sidelights [0] + sidelights [1]);
    // Its leaves stay where they are in the plan
    double shift = (mirrored ? -1 : 1) * (total * (oldLeft - oldRight) / 2 - (sidelights [0] - sidelights [1]) / 2);
    fit.x = (float)(door.getX() + shift * Math.cos(door.getAngle()));
    fit.y = (float)(door.getY() + shift * Math.sin(door.getAngle()));
    addSpecks(fit.parts, fit.width, depth, height, color);
  }

  /**
   * Returns the widths in cm of the sidelights of a style at the left and at the right of the model of its door.
   */
  private static double [] getSidelightWidths(Map<String, Object> style, boolean mirrored) {
    if (!(style.get("sidelights") instanceof Map)) {
      return new double [2];
    }
    Map<?, ?> sidelights = (Map<?, ?>)style.get("sidelights");
    double width = sidelights.get("width") instanceof Number ? ((Number)sidelights.get("width")).doubleValue() : 30;
    Object side = sidelights.get("side");
    double left = "right".equals(side) ? 0 : width;
    double right = "left".equals(side) ? 0 : width;
    return mirrored ? new double [] {right, left} : new double [] {left, right};
  }

  /**
   * Adds a board of the frame of a door, across its wall, with the flat boards of its casing against the two faces of the wall.
   */
  private static void addFrameBoard(List<Object> parts, double x1, double x2, double z1, double z2, double depth,
                                    double wallBack, double wallFront, boolean casing, String color) {
    addBox(parts, x1, x2, wallBack, wallFront, z1, z2, color);
    if (casing) {
      addBox(parts, x1, x2, -depth / 2, wallBack, z1, z2, color);
      addBox(parts, x1, x2, wallFront, Math.min(depth / 2, wallFront + 1.5), z1, z2, color);
    }
  }

  /**
   * Returns the ordinate of the front of a leaf, from the one of its sash.
   */
  private static double getLeafFront(double depth, double sashY) {
    double thickness = Math.min(3.5, depth * 0.3);
    return Math.max(-depth / 2 + thickness + 0.2, Math.min(depth / 2 - 0.2, sashY));
  }

  /**
   * Adds fixed sidelights at the sides of the parts of a door <code>width</code> wide: the door
   * moves aside, and each sidelight is a pane in a sash between the jamb of the door and a jamb of
   * its own, under the same head.
   * @return the sashes of the door in the piece with its sidelights
   */
  private static Sash [] addSidelights(List<Object> parts, Map<String, Object> style, double width, Sash [] sashes,
                                       double [] sidelights, double depth, double height, double head, List<double []> leaves,
                                       double wallBack, double wallFront, boolean casing, String color) {
    double total = width + sidelights [0] + sidelights [1];
    double shift = (sidelights [0] - sidelights [1]) / 2;
    for (Object part : parts) {
      @SuppressWarnings("unchecked")
      Map<String, Object> moved = (Map<String, Object>)part;
      moved.put("x", Double.valueOf(((Number)moved.get("x")).doubleValue() + shift));
    }
    String glass = String.valueOf(((Map<?, ?>)style.get("sidelights")).get("glass"));
    // In the plane of the leaves, with rails at the heights of theirs
    double thickness = Math.min(3.5, depth * 0.3);
    double front = leaves.isEmpty() ? (wallBack + wallFront + thickness) / 2 : getLeafFront(depth, leaves.get(0) [2]);
    double middle = front - thickness / 2;
    double scale = leaves.isEmpty() ? 1 : Math.max(0.5, Math.min(1.3, Math.abs(leaves.get(0) [1] - leaves.get(0) [0]) / 81.5));
    double top = height - head;
    for (int side = 0; side < 2; side++) {
      double sidelight = sidelights [side];
      if (sidelight <= 0) {
        continue;
      }
      double jamb = Math.min(4.5, sidelight * 0.2);
      double x1 = side == 0 ? -total / 2 + jamb : total / 2 - sidelight;
      double x2 = side == 0 ? -total / 2 + sidelight : total / 2 - jamb;
      addFrameBoard(parts, side == 0 ? -total / 2 : x2, side == 0 ? x1 : total / 2, 0, height, depth, wallBack, wallFront, casing, color);
      addFrameBoard(parts, x1, x2, top, height, depth, wallBack, wallFront, casing, color);
      double stile = Math.min(5.5, (x2 - x1) * 0.2);
      double bottomRail = Math.min(22 * scale, top * 0.15);
      double topRail = Math.min(11 * scale, top * 0.08);
      Area sash = AssistantGlazing.getRectangle(x1, 0.6, x2, top);
      sash.subtract(AssistantGlazing.getRectangle(x1 + stile, bottomRail, x2 - stile, top - topRail));
      AssistantGlazing.addPlate(parts, sash, middle, thickness, color, 1, null);
      // The bead that holds its glass
      Area bead = AssistantGlazing.getRectangle(x1 + stile - 0.1, bottomRail - 0.1, x2 - stile + 0.1, top - topRail + 0.1);
      bead.subtract(AssistantGlazing.getRectangle(x1 + stile + 1.2, bottomRail + 1.2, x2 - stile - 1.2, top - topRail - 1.2));
      AssistantGlazing.addPlate(parts, bead, middle, thickness * 0.55, color, 1, null);
      AssistantGlazing.addGlass(parts, "rect", (x1 + x2) / 2, (bottomRail + top - topRail) / 2, x2 - x1 - 2 * stile - 2.4,
          top - topRail - bottomRail - 2.4, glass, middle, AssistantGlazing.PANE_GROUP + "_sidelight_" + (side + 1), null);
    }
    Sash [] movedSashes = new Sash [sashes.length];
    for (int i = 0; i < sashes.length; i++) {
      movedSashes [i] = new Sash((float)((sashes [i].getXAxis() * width + sidelights [0]) / total), sashes [i].getYAxis(),
          (float)(sashes [i].getWidth() * width / total), sashes [i].getStartAngle(), sashes [i].getEndAngle());
    }
    style.put("_sidelights", Arrays.asList(Double.valueOf(sidelights [0] / total), Double.valueOf(sidelights [1] / total),
        Double.valueOf(sidelights [0]), Double.valueOf(sidelights [1])));
    return movedSashes;
  }

  /**
   * Adds the frame and the leaves of a door that swings. Each leaf turns on its hinges with what it
   * carries - its panels, its lite, its hardware - as the leaves of the doors of the catalog.
   * @return the height of the head of its frame
   */
  private static double addSwingParts(List<Object> parts, double width, double depth, double height, double wallBack, double wallFront,
                                      List<double []> leaves, String panels, boolean glass, String hardware, String hardwareColor,
                                      boolean casing, String color, Map<String, Object> style) throws IOException {
    double left = width / 2;
    double right = -width / 2;
    for (double [] leaf : leaves) {
      left = Math.min(left, Math.min(leaf [0], leaf [1]));
      right = Math.max(right, Math.max(leaf [0], leaf [1]));
    }
    // Its frame: two jambs and a head as high as they are wide
    double head = Math.max(0, Math.min(8, Math.max(left + width / 2, width / 2 - right)));
    double leafTop = height - head;
    double [][] frame = {{-width / 2, left, 0, height}, {right, width / 2, 0, height}, {left, right, leafTop, height}};
    for (double [] board : frame) {
      addFrameBoard(parts, board [0], board [1], board [2], board [3], depth, wallBack, wallFront, casing, color);
    }
    Map<?, ?> lite = style.get("lite") instanceof Map && !glass ? (Map<?, ?>)style.get("lite") : null;
    style.remove("_panels");
    if (lite == null) {
      style.remove("_lite");
    }
    int index = 0;
    for (double [] leaf : leaves) {
      index++;
      int firstPart = parts.size();
      double leafWidth = Math.abs(leaf [1] - leaf [0]);
      double direction = leaf [1] > leaf [0] ? 1 : -1;
      double thickness = Math.min(3.5, depth * 0.3);
      double front = getLeafFront(depth, leaf [2]);
      double back = front - thickness;
      double bottom = 0.6;
      double top = leafTop - 0.3;
      double scale = Math.max(0.5, Math.min(1.3, leafWidth / 81.5));
      Place place = new Place(Math.min(leaf [0], leaf [1]), 0, 0);
      if (lite != null) {
        addLeafWithLite(parts, place.x, leafWidth, back, front, bottom, top, panels, color, lite, style);
      } else {
        addLeaf(parts, place, leafWidth, back, front, bottom, top, panels, glass, color);
      }
      if (!"none".equals(hardware)) {
        // On both faces, near the free edge
        double u = direction > 0 ? leafWidth - 7 * scale : 7 * scale;
        double z = top - bottom > 150 ? 96 : (top - bottom) * 0.46;
        if ("pull".equals(hardware)) {
          addPull(parts, place, u, back, front, z, hardwareColor);
        } else {
          addLatch(parts, place, hardware, u, -direction, back, front, back + depth / 2, depth / 2 - front, z, scale, hardwareColor);
        }
      }
      // What turns with the leaf, its glass apart
      for (int i = firstPart; i < parts.size(); i++) {
        @SuppressWarnings("unchecked")
        Map<String, Object> part = (Map<String, Object>)parts.get(i);
        part.put(AssistantFurnitureBuilder.GROUP_KEY, (part.get("opacity") != null
            ? AssistantGlazing.LEAF_PANE_GROUP : AssistantGlazing.LEAF_GROUP) + index);
      }
      // The knuckles of its hinges, at the edge of its back: the leaf turns around them toward the back of
      // the door, as the leaves of the doors of the catalog that open_door and the key of the visit turn
      double [] knuckles = top - bottom > 120 ? new double [] {bottom + 20, (bottom + top) / 2, top - 20}
          : new double [] {bottom + (top - bottom) * 0.2, top - (top - bottom) * 0.2};
      for (double z : knuckles) {
        Map<String, Object> knuckle = new LinkedHashMap<String, Object>();
        knuckle.put("shape", "cylinder");
        knuckle.put("x", Double.valueOf(leaf [0]));
        knuckle.put("y", Double.valueOf(back));
        knuckle.put("z", Double.valueOf(z - 5));
        knuckle.put("diameter", Double.valueOf(1.4));
        knuckle.put("height", Double.valueOf(10));
        knuckle.put("color", "none".equals(hardware) ? "#B0B0B0" : hardwareColor);
        knuckle.put(AssistantFurnitureBuilder.GROUP_KEY, AssistantGlazing.HINGE_GROUP + index);
        parts.add(knuckle);
      }
    }
    return head;
  }

  /**
   * Adds a leaf with a lite cut through it, from <code>x</code> to <code>x + leafWidth</code>: its
   * stiles, its rails and the panels that the lite leaves under it, a molding around the lite on
   * both faces, and the glass.
   * @throws IOException if the lite doesn't fit in the leaf
   */
  private static void addLeafWithLite(List<Object> parts, double x, double leafWidth, double back, double front,
                                      double bottom, double top, String panels, String color, Map<?, ?> lite,
                                      Map<String, Object> style) throws IOException {
    String shape = String.valueOf(lite.get("shape"));
    double leafHeight = top - bottom;
    // Its size: the one given, or one that suits its leaf
    double liteWidth = lite.get("width") instanceof Number ? ((Number)lite.get("width")).doubleValue()
        : "half_round".equals(shape) ? Math.min(leafWidth - 2 * LITE_MARGIN - 8, leafWidth * 0.68) : leafWidth * 0.5;
    double liteHeight = "half_round".equals(shape) ? liteWidth / 2
        : lite.get("height") instanceof Number ? ((Number)lite.get("height")).doubleValue()
        : "oval".equals(shape) ? Math.min(liteWidth * 2.1, leafHeight * 0.43) : Math.max(liteWidth * 0.75, leafHeight * 0.4);
    if ("arch".equals(shape) && liteHeight < liteWidth / 2 + 5) {
      throw new IOException("a lite with an arch " + format(liteWidth) + " cm wide is more than " + format(liteWidth / 2 + 5)
          + " cm high: half its width for its round top, and its straight sides (\"shape\":\"half_round\" is the top alone)");
    }
    double center = lite.get("center_height") instanceof Number ? ((Number)lite.get("center_height")).doubleValue()
        : top - 15 * Math.max(0.5, Math.min(1.3, leafWidth / 81.5)) - liteHeight / 2;
    double cx = x + leafWidth / 2;
    if (liteWidth > leafWidth - 2 * LITE_MARGIN || center - liteHeight / 2 < bottom + LITE_MARGIN
        || center + liteHeight / 2 > top - LITE_MARGIN) {
      throw new IOException("a lite " + format(liteWidth) + " cm wide and " + format(liteHeight) + " cm high centered "
          + format(center) + " cm above the bottom of the door doesn't fit in its leaf of " + format(leafWidth) + " x "
          + format(leafHeight) + " cm: it leaves " + format(LITE_MARGIN) + " cm of the leaf around it");
    }
    Area hole = AssistantGlazing.getShape(shape, cx, center, liteWidth, liteHeight, 0);
    Area leaf = AssistantGlazing.getRectangle(x, bottom, x + leafWidth, top);
    double thickness = front - back;
    double middle = (back + front) / 2;
    // Its rails and its rows of panels, as the ones of a leaf without lite
    double scale = Math.max(0.5, Math.min(1.3, leafWidth / 81.5));
    double stile = 11 * scale;
    double [] rails;
    double [] rows;
    int columns;
    if ("six".equals(panels)) {
      rails = new double [] {11, 10, 13, 22};
      rows = new double [] {0.19, 0.47, 0.34};
      columns = 2;
    } else if ("four".equals(panels) || "two".equals(panels)) {
      rails = new double [] {11, 13, 22};
      rows = new double [] {0.6, 0.4};
      columns = "four".equals(panels) ? 2 : 1;
    } else if ("shaker".equals(panels)) {
      rails = new double [] {11, 16};
      rows = new double [] {1};
      columns = 1;
    } else {
      rails = new double [0];
      rows = new double [0];
      columns = 0;
    }
    if (columns == 2 && leafWidth < 50) {
      columns = 1;
    }
    double railsHeight = 0;
    for (double rail : rails) {
      railsHeight += rail * scale;
    }
    double mullion = 10 * scale;
    if (columns == 0 || leafHeight - railsHeight < 40 || leafWidth - stile * 2 - mullion * (columns - 1) < 9 * columns) {
      // A flush leaf
      leaf.subtract(hole);
      AssistantGlazing.addPlate(parts, leaf, middle, thickness, color, 1, null);
    } else {
      double recess = Math.min(0.5, thickness * 0.15);
      double panelWidth = (leafWidth - stile * 2 - (columns - 1) * mullion) / columns;
      Area raised = AssistantGlazing.getRectangle(x, bottom, x + stile, top);
      raised.add(AssistantGlazing.getRectangle(x + leafWidth - stile, bottom, x + leafWidth, top));
      Area fields = new Area();
      double free = leafHeight - railsHeight;
      double z = top;
      // The lite and its molding take the place of the rows of panels they reach,
      // except a row they only graze, which is shortened under a rail of its own
      double liteBottom = center - liteHeight / 2 - LITE_MARGIN;
      double liteTop = center + liteHeight / 2 + LITE_MARGIN;
      int panelCount = 0;
      int keptPanelCount = 0;
      for (int i = 0; i < rails.length; i++) {
        raised.add(AssistantGlazing.getRectangle(x + stile, z - rails [i] * scale, x + leafWidth - stile, z));
        z -= rails [i] * scale;
        if (i < rows.length) {
          double rowHeight = free * rows [i];
          double rowBottom = z - rowHeight;
          double rowTop = z;
          panelCount += columns;
          if (rowBottom < liteTop && rowTop > liteBottom) {
            // Reached by the lite: what is left of the row under it or over it, if it is most of the row
            double under = liteBottom - LITE_RAIL - rowBottom;
            double over = rowTop - liteTop - LITE_RAIL;
            if (under >= rowHeight * LITE_GRAZED_ROW && under > 9) {
              rowTop = rowBottom + under;
            } else if (over >= rowHeight * LITE_GRAZED_ROW && over > 9) {
              rowBottom = rowTop - over;
            } else {
              rowTop = rowBottom;
            }
            raised.add(AssistantGlazing.getRectangle(x + stile, rowTop, x + leafWidth - stile, z));
            raised.add(AssistantGlazing.getRectangle(x + stile, z - rowHeight, x + leafWidth - stile, rowBottom));
          }
          if (rowTop > rowBottom) {
            keptPanelCount += columns;
            if (columns == 2) {
              raised.add(AssistantGlazing.getRectangle(x + stile + panelWidth, rowBottom, x + stile + panelWidth + mullion, rowTop));
            }
            if (!"shaker".equals(panels) && rowTop - rowBottom > 9 && panelWidth > 9) {
              // The raised field of each panel
              for (int column = 0; column < columns; column++) {
                double from = x + stile + column * (panelWidth + mullion) + 2.2;
                fields.add(AssistantGlazing.getRectangle(from, rowBottom + 2.2, from + panelWidth - 4.4, rowTop - 2.2));
              }
            }
          }
          z -= rowHeight;
        }
      }
      style.put("_panels", Arrays.asList(Double.valueOf(keptPanelCount), Double.valueOf(panelCount)));
      raised.subtract(hole);
      // The groove around each panel, a shade darker: it shows the panels in a light without shadows
      leaf.subtract(hole);
      leaf.subtract(raised);
      AssistantGlazing.addPlate(parts, leaf, middle, thickness - 2 * recess, getShade(color), 1, null);
      AssistantGlazing.addPlate(parts, raised, middle, thickness, color, 1, null);
      AssistantGlazing.addPlate(parts, fields, middle, thickness - 2 * recess * 0.3, color, 1, null);
    }
    // The molding that holds the glass, in two steps on both faces
    Area molding = AssistantGlazing.getShape(shape, cx, center, liteWidth, liteHeight, 3.4);
    Area step = AssistantGlazing.getShape(shape, cx, center, liteWidth, liteHeight, 1.5);
    molding.subtract(step);
    step.subtract(hole);
    AssistantGlazing.addPlate(parts, molding, middle, thickness + 1.4, color, 1, null);
    AssistantGlazing.addPlate(parts, step, middle, thickness + 0.5, color, 1, null);
    AssistantGlazing.addGlass(parts, shape, cx, center, liteWidth, liteHeight, String.valueOf(lite.get("glass")), middle, null, null);
    style.put("_lite", Arrays.asList(Double.valueOf(liteWidth), Double.valueOf(liteHeight), Double.valueOf(center)));
  }

  /**
   * Returns a color a little darker than an other one.
   */
  private static String getShade(String color) {
    Integer rgb = AssistantCommandExecutor.parseColor(color);
    if (rgb == null) {
      return color;
    }
    return String.format("#%02X%02X%02X", Math.round(((rgb >> 16) & 0xFF) * 0.9f), Math.round(((rgb >> 8) & 0xFF) * 0.9f),
        Math.round((rgb & 0xFF) * 0.9f));
  }

  private static String format(double value) {
    return AssistantStructureCommands.format((float)value);
  }

  /**
   * Returns the words that tell a style.
   */
  static String describe(Map<String, Object> style) {
    String type = getType(style);
    String panels = String.valueOf(style.get("panels"));
    String hardware = style.get("hardware") != null ? style.get("hardware").toString() : "swing".equals(type) ? "knob" : "pull";
    boolean glass = Boolean.TRUE.equals(style.get("glass"));
    String kind = "swing".equals(type) ? "door" : type + " door";
    String text = (glass ? "a glazed " + kind : "flush".equals(panels) ? "a flush " + kind : "shaker".equals(panels) ? "a shaker " + kind
            : "a " + panels + "-panel " + kind)
        + " " + (style.get("color") != null ? style.get("color") : DEFAULT_COLOR);
    if (style.get("leaves") != null) {
      text += " of " + Math.round(number(style, "leaves", 2)) + " leaves";
    }
    if (number(style, "open", 0) > 0) {
      text += ", " + Math.round(number(style, "open", 0) * 100) + " % open";
    }
    text += "none".equals(hardware) ? " without hardware" : " with a " + hardware + " "
        + (style.get("hardware_color") != null ? style.get("hardware_color") : "barn".equals(type) ? "#2B2B2B" : DEFAULT_HARDWARE_COLOR);
    if (!"barn".equals(type)) {
      text += Boolean.FALSE.equals(style.get("casing")) ? ", without casing" : " and its casing";
    }
    if (style.get("lite") instanceof Map && style.get("_lite") instanceof List && ((List<?>)style.get("_lite")).size() >= 3) {
      Map<?, ?> lite = (Map<?, ?>)style.get("lite");
      List<?> size = (List<?>)style.get("_lite");
      String shape = String.valueOf(lite.get("shape"));
      text += ", " + ("oval".equals(shape) ? "an oval" : "arch".equals(shape) ? "an arched" : "rect".equals(shape) ? "a rectangular"
              : "a half round") + " lite of " + lite.get("glass") + " glass cut through its leaf, " + format(((Number)size.get(0)).doubleValue())
          + " x " + format(((Number)size.get(1)).doubleValue()) + " cm, centered " + format(((Number)size.get(2)).doubleValue())
          + " cm above its bottom, which turns with the leaf";
      if (style.get("_panels") instanceof List && ((List<?>)style.get("_panels")).size() >= 2) {
        int kept = ((Number)((List<?>)style.get("_panels")).get(0)).intValue();
        int count = ((Number)((List<?>)style.get("_panels")).get(1)).intValue();
        if (kept == 0 && count > 0) {
          text += " (the lite reaches all its panels: none is left, a lower or a smaller lite keeps the ones under it)";
        } else if (kept < count) {
          text += " (the lite takes the place of " + (count - kept) + " of its " + count + " panels)";
        }
      }
    }
    if (style.get("sidelights") instanceof Map && style.get("_sidelights") instanceof List
        && ((List<?>)style.get("_sidelights")).size() >= 4) {
      Map<?, ?> sidelights = (Map<?, ?>)style.get("sidelights");
      List<?> widths = (List<?>)style.get("_sidelights");
      double left = ((Number)widths.get(2)).doubleValue();
      double right = ((Number)widths.get(3)).doubleValue();
      text += ", " + (left > 0 && right > 0 ? "two fixed sidelights" : "a fixed sidelight") + " of " + sidelights.get("glass")
          + " glass " + format(Math.max(left, right)) + " cm wide " + (left > 0 && right > 0 ? "at its two sides"
              : "at its " + sidelights.get("side")) + " in the same frame";
    }
    return text;
  }
}

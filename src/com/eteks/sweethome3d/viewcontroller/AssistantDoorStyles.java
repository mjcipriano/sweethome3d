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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Sash;

/**
 * The styles that the design assistant gives to a door: a model built at the size of the door,
 * with its frame, its casing, a leaf with panels for each of its sashes and its hardware. The door
 * keeps its place, its size, its swing and the opening it cuts in its wall.
 * @author Sweet Home 3D
 */
class AssistantDoorStyles {
  /** The property of a door that holds the style it got. */
  static final String STYLE_PROPERTY = "assistantDoorStyle";

  static final List<String> KEYS = Arrays.asList("panels", "hardware", "hardware_color", "casing");
  private static final List<String> PANELS = Arrays.asList("six", "four", "two", "shaker", "flush");
  private static final List<String> HARDWARE = Arrays.asList("knob", "lever", "none");
  private static final String DEFAULT_COLOR = "#F4F2EC";
  private static final String DEFAULT_HARDWARE_COLOR = "#C9A24A";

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

  /**
   * Returns the style of a door after a command: the one it has, changed by the keys of the command.
   * @throws IOException if the piece can't get a style or if a value isn't one of a style
   */
  static Map<String, Object> getStyle(HomePieceOfFurniture piece, AssistantCommand command, String id) throws IOException {
    if (!(piece instanceof HomeDoorOrWindow) || getLeaves((HomeDoorOrWindow)piece).isEmpty()) {
      throw new IOException(id + " isn't a door with a leaf that swings: \"panels\", \"hardware\" and \"casing\" are the style "
          + "of a door added by add_door_or_window");
    }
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
    if (command.has("casing")) {
      if (!(command.getParameters().get("casing") instanceof Boolean)) {
        throw new IOException("\"casing\" is true or false");
      }
      style.put("casing", command.getParameters().get("casing"));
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
      style.put("panels", "six");
    }
    return style;
  }

  /**
   * Returns the leaves of a door: for each sash that swings from a closed place along the width of
   * the door, {the abscissa of its hinge, the abscissa of its free edge, the ordinate of its face}
   * in cm from the middle of the door, x to its right and y to its front.
   */
  private static List<double []> getLeaves(HomeDoorOrWindow door) {
    List<double []> leaves = new ArrayList<double []>();
    Sash [] sashes = door.getSashes();
    if (sashes != null) {
      for (Sash sash : sashes) {
        double direction = Math.cos(sash.getStartAngle());
        if (Math.abs(Math.sin(sash.getStartAngle())) > 0.2 || Math.abs(sash.getEndAngle() - sash.getStartAngle()) < 0.3
            || sash.getWidth() * door.getWidth() < 20) {
          continue;
        }
        double hinge = (sash.getXAxis() - 0.5) * door.getWidth();
        double edge = hinge + (direction > 0 ? 1 : -1) * sash.getWidth() * door.getWidth();
        leaves.add(new double [] {Math.max(-door.getWidth() / 2, Math.min(door.getWidth() / 2, hinge)),
                                  Math.max(-door.getWidth() / 2, Math.min(door.getWidth() / 2, edge)),
                                  (sash.getYAxis() - 0.5) * door.getDepth()});
      }
    }
    return leaves;
  }

  private static void addBox(List<Object> parts, double x1, double x2, double y1, double y2, double z1, double z2, String color) {
    if (Math.abs(x2 - x1) < 0.05 || y2 - y1 < 0.05 || z2 - z1 < 0.05) {
      return;
    }
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "box");
    part.put("x", Double.valueOf((x1 + x2) / 2));
    part.put("y", Double.valueOf((y1 + y2) / 2));
    part.put("z", Double.valueOf(z1));
    part.put("width", Double.valueOf(Math.abs(x2 - x1)));
    part.put("depth", Double.valueOf(y2 - y1));
    part.put("height", Double.valueOf(z2 - z1));
    part.put("color", color);
    parts.add(part);
  }

  private static void addRound(List<Object> parts, String shape, double x, double y1, double y2, double z, double diameter, String color) {
    if (y2 - y1 < 0.05) {
      return;
    }
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", shape);
    part.put("x", Double.valueOf(x));
    part.put("y", Double.valueOf((y1 + y2) / 2));
    part.put("z", Double.valueOf(z - diameter / 2));
    part.put("width", Double.valueOf(diameter));
    part.put("depth", Double.valueOf(y2 - y1));
    part.put("height", Double.valueOf(diameter));
    if ("cylinder".equals(shape)) {
      part.put("axis", "y");
    }
    part.put("color", color);
    part.put("shininess", Double.valueOf(0.6));
    parts.add(part);
  }

  /**
   * Returns the parts of the model of a door with a style, in cm from the middle of the door at the floor.
   */
  static List<Object> getParts(HomeDoorOrWindow door, Map<String, Object> style) {
    List<Object> parts = new ArrayList<Object>();
    double width = door.getWidth();
    double depth = door.getDepth();
    double height = door.getHeight();
    String color = style.get("color") != null ? style.get("color").toString() : DEFAULT_COLOR;
    String panels = String.valueOf(style.get("panels"));
    String hardware = style.get("hardware") != null ? style.get("hardware").toString() : "knob";
    String hardwareColor = style.get("hardware_color") != null ? style.get("hardware_color").toString() : DEFAULT_HARDWARE_COLOR;
    boolean casing = !Boolean.FALSE.equals(style.get("casing"));
    // The part of its depth that is in its wall
    double wallBack = -depth / 2;
    double wallFront = depth / 2;
    if (door.getWallThickness() > 0 && door.getWallThickness() < 1) {
      wallBack = -depth / 2 + door.getWallDistance() * depth;
      wallFront = Math.min(depth / 2, wallBack + door.getWallThickness() * depth);
    }
    List<double []> leaves = getLeaves(door);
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
      addBox(parts, board [0], board [1], wallBack, wallFront, board [2], board [3], color);
      if (casing) {
        // Flat boards against both faces of the wall
        addBox(parts, board [0], board [1], -depth / 2, wallBack, board [2], board [3], color);
        addBox(parts, board [0], board [1], wallFront, Math.min(depth / 2, wallFront + 1.5), board [2], board [3], color);
      }
    }
    for (double [] leaf : leaves) {
      double leafWidth = Math.abs(leaf [1] - leaf [0]);
      double direction = leaf [1] > leaf [0] ? 1 : -1;
      double thickness = Math.min(3.5, depth * 0.3);
      double front = Math.max(-depth / 2 + thickness + 0.2, Math.min(depth / 2 - 0.2, leaf [2]));
      double back = front - thickness;
      double bottom = 0.6;
      double top = leafTop - 0.3;
      double scale = Math.max(0.5, Math.min(1.3, leafWidth / 81.5));
      double stile = 11 * scale;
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
      double railsHeight = 0;
      for (double rail : rails) {
        railsHeight += rail * scale;
      }
      if (columns == 0 || top - bottom - railsHeight < 40 || leafWidth - stile * (columns + 1) < 12 * columns) {
        // A flush leaf
        addBox(parts, leaf [0], leaf [1], back, front, bottom, top, color);
      } else {
        double recess = 0.5;
        addBox(parts, leaf [0], leaf [1], back + recess, front - recess, bottom, top, color);
        // Its stiles, and the one between its columns
        addBox(parts, leaf [0], leaf [0] + direction * stile, back, front, bottom, top, color);
        addBox(parts, leaf [1] - direction * stile, leaf [1], back, front, bottom, top, color);
        double panelWidth = (leafWidth - stile * 2 - (columns - 1) * 10 * scale) / columns;
        if (columns == 2) {
          addBox(parts, leaf [0] + direction * (stile + panelWidth), leaf [0] + direction * (stile + panelWidth + 10 * scale),
              back, front, bottom, top, color);
        }
        // Its rails and its panels, from the top down
        double free = top - bottom - railsHeight;
        double z = top;
        for (int i = 0; i < rails.length; i++) {
          addBox(parts, leaf [0] + direction * stile, leaf [1] - direction * stile, back, front, z - rails [i] * scale, z, color);
          z -= rails [i] * scale;
          if (i < rows.length) {
            double rowHeight = free * rows [i];
            if (!"shaker".equals(panels) && rowHeight > 9 && panelWidth > 9) {
              // The raised field of each panel
              for (int column = 0; column < columns; column++) {
                double from = stile + column * (panelWidth + 10 * scale) + 2.2;
                addBox(parts, leaf [0] + direction * from, leaf [0] + direction * (from + panelWidth - 4.4),
                    back + 0.15, front - 0.15, z - rowHeight + 2.2, z - 2.2, color);
              }
            }
            z -= rowHeight;
          }
        }
      }
      if (!"none".equals(hardware)) {
        // On both faces, near the free edge
        double x = leaf [1] - direction * 7 * scale;
        double z = top - bottom > 150 ? 96 : (top - bottom) * 0.46;
        for (int face = 0; face < 2; face++) {
          double sign = face == 0 ? 1 : -1;
          double from = face == 0 ? front : back;
          double reach = Math.min(7, face == 0 ? depth / 2 - front : back + depth / 2);
          if (reach < 1.5) {
            continue;
          }
          double s = reach / 7;
          double roseEnd = from + sign * 0.6 * s;
          double stemEnd = from + sign * 3 * s;
          addRound(parts, "cylinder", x, Math.min(from, roseEnd), Math.max(from, roseEnd), z, 6 * Math.max(0.7, s), hardwareColor);
          addRound(parts, "cylinder", x, Math.min(roseEnd, stemEnd), Math.max(roseEnd, stemEnd), z, 2.2 * Math.max(0.7, s), hardwareColor);
          if ("knob".equals(hardware)) {
            double end = from + sign * reach;
            addRound(parts, "sphere", x, Math.min(stemEnd - sign * s, end), Math.max(stemEnd - sign * s, end), z,
                5.5 * Math.max(0.7, s), hardwareColor);
          } else {
            // A lever toward the hinges
            double end = from + sign * Math.min(reach, 4.6 * s);
            addBox(parts, x - direction * 11 * scale, x + direction * 1.1, Math.min(stemEnd - sign * 0.2, end),
                Math.max(stemEnd - sign * 0.2, end), z - 0.9, z + 0.9, hardwareColor);
          }
        }
      }
    }
    // Two specks at opposite corners keep the model at the size of the door
    addBox(parts, -width / 2, -width / 2 + 0.06, -depth / 2, -depth / 2 + 0.06, 0, 0.06, color);
    addBox(parts, width / 2 - 0.06, width / 2, depth / 2 - 0.06, depth / 2, height - 0.06, height, color);
    return parts;
  }

  /**
   * Returns the words that tell a style.
   */
  static String describe(Map<String, Object> style) {
    String panels = String.valueOf(style.get("panels"));
    String hardware = style.get("hardware") != null ? style.get("hardware").toString() : "knob";
    return ("flush".equals(panels) ? "a flush door" : "shaker".equals(panels) ? "a shaker door" : "a " + panels + "-panel door")
        + " " + (style.get("color") != null ? style.get("color") : DEFAULT_COLOR)
        + ("none".equals(hardware) ? " without hardware" : " with a " + hardware + " "
            + (style.get("hardware_color") != null ? style.get("hardware_color") : DEFAULT_HARDWARE_COLOR))
        + (Boolean.FALSE.equals(style.get("casing")) ? ", without casing" : " and its casing");
  }
}

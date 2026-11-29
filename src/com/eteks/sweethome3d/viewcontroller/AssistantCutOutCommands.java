/*
 * AssistantCutOutCommands.java 29 nov. 2026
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
package com.eteks.sweethome3d.viewcontroller;

import java.awt.geom.Area;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;

/**
 * The command <code>set_cutout</code>, which sets the opening that a staircase, or another piece,
 * cuts in the floors and the ceilings it passes: its whole footprint, a rectangle or an outline
 * placed from its center, which may be smaller than the piece or go beyond it, or nothing.
 * <br>The outline is kept as the piece always kept it, a path in the square of its width and its
 * depth, so every version of the program cuts the same opening.
 * @author Sweet Home 3D contributors
 */
class AssistantCutOutCommands {
  /** The cut-out of the whole footprint of a piece. */
  static final String FOOTPRINT_SHAPE = "M0,0 v1 h1 v-1 z";
  /** The farthest a cut-out goes from the center of its piece, in widths or depths of the piece. */
  private static final float MAX_EXTENT = 10;

  private static final List<String> SET_CUTOUT_KEYS = Arrays.asList("action", "id", "mode", "rect", "points", "plan_points",
      "margins", "offset");

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;

  AssistantCutOutCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    if (!"set_cutout".equals(action) && !"set_cut_out".equals(action)) {
      return false;
    }
    try {
      setCutOut(command, tally, notes);
    } catch (IOException ex) {
      notes.add("Ignored set_cutout: " + ex.getMessage());
    }
    return true;
  }

  static String getReference() {
    return "  {\"action\":\"set_cutout\",\"id\":\"F1\",\"rect\":{\"left\":N,\"right\":N,\"front\":N,\"back\":N}}  "
        + "(sets the opening that stairs, or any piece, cut in the floors and the ceilings they pass, which is their whole footprint "
        + "otherwise: a rectangle given by its distances in cm from the center of the piece, to the left, the right, the front and "
        + "the back of the piece as the plan shows it, each one the half of the piece by default and free to go beyond the piece, "
        + "for a well longer or wider than the stairs; or \"points\":[[right,front],...] an outline in cm from the center, or "
        + "\"plan_points\":[[x,y],...] an outline in the coordinates of the plan, as the opening over the upper flight only. "
        + "\"margins\":{\"left\":N,...} grow each side of the outline, or shrink it when negative, and \"offset\":{\"right\":N,"
        + "\"front\":N} moves it. \"mode\":\"footprint\" puts back the whole footprint, \"mode\":\"none\" stops the piece from "
        + "cutting anything. The outline turns, moves and stretches with the piece. The answer gives the outline in the plan and "
        + "the floors it opens; describe_item tells it too)\n";
  }

  private static String describeOutline(float [][] points) {
    StringBuilder text = new StringBuilder("[");
    for (int i = 0; i < points.length; i++) {
      text.append(i > 0 ? "," : "").append('[').append(format(points [i][0])).append(',').append(format(points [i][1])).append(']');
    }
    return text.append(']').toString();
  }

  private static String format(double value) {
    return HomeDefects.format(Math.round(value * 10) / 10.);
  }

  private static float getSide(Map<?, ?> map, String key, float defaultValue, String name) throws IOException {
    Object value = map.get(key);
    if (value == null) {
      return defaultValue;
    } else if (!(value instanceof Number) || Math.abs(((Number)value).doubleValue()) > 1E5) {
      throw new IOException("\"" + name + "\" gives distances in cm with \"left\", \"right\", \"front\" and \"back\"");
    }
    return ((Number)value).floatValue();
  }

  private static void checkKeys(Map<?, ?> map, String name, String... keys) throws IOException {
    for (Object key : map.keySet()) {
      if (!Arrays.asList(keys).contains(String.valueOf(key))) {
        throw new IOException("\"" + key + "\" isn't a key of \"" + name + "\": " + Arrays.asList(keys));
      }
    }
  }

  /**
   * Returns the points of the plan of an outline given in cm from the center of a piece,
   * toward the right and the front of the piece as the plan shows it.
   */
  private static float [][] toPlan(HomePieceOfFurniture piece, List<float []> outline) {
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    float [][] points = new float [outline.size()][];
    for (int i = 0; i < points.length; i++) {
      float right = outline.get(i) [0];
      float front = outline.get(i) [1];
      points [i] = new float [] {(float)(piece.getX() + right * cos - front * sin), (float)(piece.getY() + right * sin + front * cos)};
    }
    return points;
  }

  /**
   * Returns the outline in the plan of the opening that a piece cuts, or <code>null</code> if it cuts none
   * or if its shape isn't made of straight lines only.
   */
  static float [][] getPlanOutline(HomePieceOfFurniture piece) {
    List<float []> outline = getOutline(piece);
    return outline != null ? toPlan(piece, outline) : null;
  }

  /**
   * Returns the outline of the opening of a piece in cm from its center, read from the path it keeps.
   */
  private static List<float []> getOutline(HomePieceOfFurniture piece) {
    String shape = piece.getStaircaseCutOutShape();
    if (shape == null) {
      return null;
    }
    List<float []> unitPoints = new ArrayList<float []>();
    if (FOOTPRINT_SHAPE.equalsIgnoreCase(shape.trim())) {
      unitPoints.addAll(Arrays.asList(new float [] {0, 0}, new float [] {1, 0}, new float [] {1, 1}, new float [] {0, 1}));
    } else {
      // The paths this class writes: M x,y L x,y ... Z
      String [] tokens = shape.trim().split("\\s+");
      if (tokens.length < 7 || !"M".equals(tokens [0]) || !"Z".equals(tokens [tokens.length - 1])) {
        return null;
      }
      try {
        for (int i = 1; i < tokens.length - 1; i += 2) {
          String [] coordinates = tokens [i].split(",");
          if (coordinates.length != 2 || i > 1 && !"L".equals(tokens [i - 1])) {
            return null;
          }
          unitPoints.add(new float [] {Float.parseFloat(coordinates [0]), Float.parseFloat(coordinates [1])});
        }
      } catch (NumberFormatException ex) {
        return null;
      }
    }
    List<float []> outline = new ArrayList<float []>();
    for (float [] point : unitPoints) {
      float u = piece.isModelMirrored() ? 1 - point [0] : point [0];
      outline.add(new float [] {(u - 0.5f) * piece.getWidth(), (point [1] - 0.5f) * piece.getDepth()});
    }
    return outline;
  }

  /**
   * Returns a sentence about the opening that a piece cuts, or <code>null</code> if it cuts none.
   */
  String describeCutOut(HomePieceOfFurniture piece) {
    String shape = piece.getStaircaseCutOutShape();
    if (shape == null || piece instanceof HomeFurnitureGroup) {
      return null;
    } else if (FOOTPRINT_SHAPE.equalsIgnoreCase(shape.trim())) {
      return "cuts the floors and the ceilings it passes over its whole footprint (set_cutout changes that)" + describeCuts(piece);
    }
    float [][] outline = getPlanOutline(piece);
    return "cuts the floors and the ceilings it passes over "
        + (outline != null ? "the outline " + describeOutline(outline) + " of the plan" : "a shape of its own") + describeCuts(piece);
  }

  /**
   * Returns what the opening of a piece cuts in the floors of the levels above it.
   */
  private String describeCuts(HomePieceOfFurniture piece) {
    float [][] outline = getPlanOutline(piece);
    if (outline == null) {
      return "";
    }
    Area opening = HomeDefects.getArea(outline);
    float bottom = piece.getGroundElevation();
    float top = bottom + piece.getHeight();
    StringBuilder text = new StringBuilder();
    for (Room room : this.home.getRooms()) {
      Level level = room.getLevel();
      // The floors that the piece starts under and reaches
      if (level == null || !room.isFloorVisible() || room.getPointCount() < 3
          || !(bottom < level.getElevation() - 0.5f) || !(top >= level.getElevation() - level.getFloorThickness() - 0.5f)) {
        continue;
      }
      Area cut = HomeDefects.getArea(room.getPoints());
      if (!cut.getBounds2D().intersects(opening.getBounds2D())) {
        continue;
      }
      cut.intersect(opening);
      double surface = HomeDefects.getSurface(cut);
      if (surface >= 100) {
        text.append(text.length() > 0 ? ", " : "").append("the floor of ").append(this.executor.getId(room))
            .append(room.getName() != null ? " \"" + room.getName() + "\"" : "").append(" on ").append(level.getName())
            .append(" over ").append(HomeDefects.format(Math.round(surface / 100.) / 100.)).append(" m2");
      }
    }
    return text.length() > 0 ? ": it opens " + text : ": no floor of a room is over it";
  }

  private void setCutOut(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<Selectable> targets = this.executor.resolveTargets(command);
    if (targets.size() != 1 || !(targets.get(0) instanceof HomePieceOfFurniture) || targets.get(0) instanceof HomeFurnitureGroup) {
      throw new IOException("give one piece of furniture with \"id\"");
    }
    final HomePieceOfFurniture piece = (HomePieceOfFurniture)targets.get(0);
    if (piece.isDoorOrWindow()) {
      throw new IOException("a door or a window cuts its wall, not the floors");
    }
    float width = piece.getWidth();
    float depth = piece.getDepth();
    String mode = command.getString("mode");
    mode = mode != null ? mode.trim().toLowerCase(Locale.ENGLISH) : null;
    int given = (command.has("rect") ? 1 : 0) + (command.has("points") ? 1 : 0) + (command.has("plan_points") ? 1 : 0);
    if (mode != null && !Arrays.asList("footprint", "none", "custom").contains(mode)) {
      throw new IOException("\"mode\" is footprint or none; \"rect\", \"points\" or \"plan_points\" give another outline");
    } else if (given > 1 || given == 1 && ("none".equals(mode) || "footprint".equals(mode))) {
      throw new IOException("give one of \"rect\", \"points\", \"plan_points\" and \"mode\"");
    }
    List<float []> outline = new ArrayList<float []>();
    if ("none".equals(mode)) {
      outline = null;
      if (command.has("margins") || command.has("offset")) {
        throw new IOException("\"margins\" and \"offset\" change an outline, and \"mode\":\"none\" has none");
      }
    } else if (command.has("points") || command.has("plan_points")) {
      boolean plan = command.has("plan_points");
      List<float []> points = command.getPoints(plan ? "plan_points" : "points");
      if (points.size() < 3) {
        throw new IOException("an outline has 3 points at least, each as [x, y]");
      }
      double cos = Math.cos(piece.getAngle());
      double sin = Math.sin(piece.getAngle());
      for (float [] point : points) {
        if (!AssistantCommandExecutor.coordinateSane(point [0]) || !AssistantCommandExecutor.coordinateSane(point [1])) {
          throw new IOException("out-of-range point");
        }
        if (plan) {
          double dx = point [0] - piece.getX();
          double dy = point [1] - piece.getY();
          outline.add(new float [] {(float)(dx * cos + dy * sin), (float)(-dx * sin + dy * cos)});
        } else {
          outline.add(new float [] {point [0], point [1]});
        }
      }
    } else {
      // A rectangle, the footprint by default
      float left = width / 2;
      float right = width / 2;
      float front = depth / 2;
      float back = depth / 2;
      Object rect = command.getParameters().get("rect");
      if (rect instanceof Map) {
        checkKeys((Map<?, ?>)rect, "rect", "left", "right", "front", "back");
        left = getSide((Map<?, ?>)rect, "left", left, "rect");
        right = getSide((Map<?, ?>)rect, "right", right, "rect");
        front = getSide((Map<?, ?>)rect, "front", front, "rect");
        back = getSide((Map<?, ?>)rect, "back", back, "rect");
      } else if (rect != null) {
        throw new IOException("\"rect\" gives distances in cm from the center of the piece with \"left\", \"right\", \"front\" and \"back\"");
      } else if (mode == null && !command.has("margins") && !command.has("offset")) {
        throw new IOException("give \"rect\", \"points\", \"plan_points\", \"margins\", \"offset\" or \"mode\"");
      }
      Object margins = command.getParameters().get("margins");
      if (margins instanceof Map) {
        checkKeys((Map<?, ?>)margins, "margins", "left", "right", "front", "back");
        left += getSide((Map<?, ?>)margins, "left", 0, "margins");
        right += getSide((Map<?, ?>)margins, "right", 0, "margins");
        front += getSide((Map<?, ?>)margins, "front", 0, "margins");
        back += getSide((Map<?, ?>)margins, "back", 0, "margins");
      } else if (margins != null) {
        throw new IOException("\"margins\" gives distances in cm with \"left\", \"right\", \"front\" and \"back\"");
      }
      if (left + right < 1 || front + back < 1) {
        throw new IOException("the opening would be " + format(left + right) + " x " + format(front + back) + " cm");
      }
      outline.addAll(Arrays.asList(new float [] {-left, -back}, new float [] {right, -back}, new float [] {right, front},
          new float [] {-left, front}));
    }
    if (outline != null && (command.has("points") || command.has("plan_points")) && command.has("margins")) {
      throw new IOException("\"margins\" grow a rectangle or the footprint, not an outline given by its points");
    }
    Object offset = command.getParameters().get("offset");
    if (offset instanceof Map && outline != null) {
      checkKeys((Map<?, ?>)offset, "offset", "left", "right", "front", "back");
      float dx = getSide((Map<?, ?>)offset, "right", 0, "offset") - getSide((Map<?, ?>)offset, "left", 0, "offset");
      float dy = getSide((Map<?, ?>)offset, "front", 0, "offset") - getSide((Map<?, ?>)offset, "back", 0, "offset");
      for (float [] point : outline) {
        point [0] += dx;
        point [1] += dy;
      }
    } else if (offset != null && outline != null) {
      throw new IOException("\"offset\" gives distances in cm with \"right\" and \"front\" (or \"left\" and \"back\")");
    }
    // The path in the square of the width and the depth of the piece
    final String newShape;
    if (outline == null) {
      newShape = null;
    } else {
      boolean footprint = outline.size() == 4;
      StringBuilder path = new StringBuilder();
      for (int i = 0; i < outline.size(); i++) {
        float u = 0.5f + outline.get(i) [0] / width;
        float v = 0.5f + outline.get(i) [1] / depth;
        if (Math.abs(u - 0.5f) > MAX_EXTENT || Math.abs(v - 0.5f) > MAX_EXTENT) {
          throw new IOException("the opening goes more than " + Math.round(MAX_EXTENT) + " times the size of the piece away from it");
        }
        footprint &= Math.abs(u - (i == 1 || i == 2 ? 1 : 0)) < 1E-4f && Math.abs(v - (i >= 2 ? 1 : 0)) < 1E-4f;
        if (piece.isModelMirrored()) {
          // The path is the one of the model, which the piece shows mirrored
          u = 1 - u;
        }
        path.append(i == 0 ? "M " : " L ").append(Math.round(u * 1E5) / 1E5f).append(',').append(Math.round(v * 1E5) / 1E5f);
      }
      if (HomeDefects.getSurface(HomeDefects.getArea(toPlan(piece, outline))) < 100) {
        throw new IOException("the opening would have no area");
      }
      newShape = footprint ? FOOTPRINT_SHAPE : path.append(" Z").toString();
    }
    final String oldShape = piece.getStaircaseCutOutShape();
    piece.setStaircaseCutOutShape(newShape);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          piece.setStaircaseCutOutShape(oldShape);
        }

        @Override
        public void redo() {
          super.redo();
          piece.setStaircaseCutOutShape(newShape);
        }

        @Override
        public String getPresentationName() {
          return "Cut-out";
        }
      });
    tally [4]++;
    String id = this.executor.getId(piece);
    notes.add(newShape == null
        ? id + " \"" + piece.getName() + "\" cuts no floor and no ceiling anymore"
        : id + " \"" + piece.getName() + "\" " + describeCutOut(piece));
    this.executor.warnUnknownKeys(command, SET_CUTOUT_KEYS);
  }
}

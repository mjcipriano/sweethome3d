/*
 * HomeRoofs.java 21 nov. 2026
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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * The roofs built by the <code>add_roof</code> command in a home, for what needs the height
 * of their underside: the ceiling of the rooms under them, the headroom, the doors that would go
 * through them.
 * @author Sweet Home 3D
 */
final class HomeRoofs {
  /** The ceiling height from which a place counts as a place to stand: 7 feet. */
  static final float STANDING_HEIGHT = 213.36f;

  /**
   * A roof with the elevation of the floor its heights are measured from.
   */
  static final class Roof {
    final HomePieceOfFurniture  piece;
    final AssistantRoofModel    model;
    final float                 elevation;

    Roof(HomePieceOfFurniture piece, AssistantRoofModel model, float elevation) {
      this.piece = piece;
      this.model = model;
      this.elevation = elevation;
    }
  }

  private HomeRoofs() {
  }

  /**
   * Returns the visible roofs of <code>home</code> whose description can be read.
   */
  static List<Roof> get(Home home) {
    return get(home, false);
  }

  /**
   * Returns the roofs of <code>home</code> whose description can be read.
   * @param hidden <code>true</code> to get the roofs that are hidden too, as they still cover what is under them
   */
  static List<Roof> get(Home home, boolean hidden) {
    List<Roof> roofs = new ArrayList<Roof>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      String spec = piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY);
      if (spec != null && (hidden || piece.isVisible())) {
        try {
          Object parsed = JSONParser.parse(spec);
          if (parsed instanceof Map) {
            roofs.add(new Roof(piece, AssistantRoofModel.create((Map<?, ?>)parsed),
                piece.getLevel() != null ? piece.getLevel().getElevation() : 0));
          }
        } catch (IOException ex) {
          // Not a roof to measure
        } catch (IllegalArgumentException ex) {
          // Not a roof to measure
        }
      }
    }
    return roofs;
  }

  /**
   * Returns the description of a roof: the one <code>add_roof</code> kept in its piece, or the one
   * that gives the shape of a roof built by <code>auto_roof</code>.
   * @return the description, or <code>null</code> if <code>piece</code> isn't a roof that can be read
   */
  @SuppressWarnings("unchecked")
  static Map<String, Object> getSpec(HomePieceOfFurniture piece) {
    String spec = piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY);
    if (spec != null) {
      try {
        Object parsed = JSONParser.parse(spec);
        return parsed instanceof Map ? new LinkedHashMap<String, Object>((Map<String, Object>)parsed) : null;
      } catch (IllegalArgumentException ex) {
        return null;
      }
    }
    return getAutoRoofSpec(piece, 1);
  }

  /**
   * Returns <code>true</code> if a piece is a roof built by <code>auto_roof</code>.
   */
  static boolean isAutoRoof(HomePieceOfFurniture piece) {
    return "true".equals(piece.getProperty(AssistantCommandExecutor.AUTO_ROOF_PROPERTY))
        && piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) == null;
  }

  /**
   * Returns the description, as <code>add_roof</code> reads it, of a roof built by <code>auto_roof</code>:
   * a rectangle without overhang whose top is the top of the model of the piece, where it is now,
   * with the size and the angle it has now. It's read from the corners of its model.
   * @param thickness the thickness of the described roof, under the same top
   * @return the description, or <code>null</code> if <code>piece</code> isn't such a roof
   */
  static Map<String, Object> getAutoRoofSpec(HomePieceOfFurniture piece, double thickness) {
    return getAutoRoofSpec(piece, thickness, true);
  }

  /**
   * Returns the description of a roof built by <code>auto_roof</code>.
   * @param keepTop <code>true</code> for a roof with the same top, its thickness under it; <code>false</code>
   *        for a roof whose eaves and underside start at the base of the piece, its thickness above it
   */
  static Map<String, Object> getAutoRoofSpec(HomePieceOfFurniture piece, double thickness, boolean keepTop) {
    if (!isAutoRoof(piece) || piece.getModel() == null) {
      return null;
    }
    List<float []> vertices = new ArrayList<float []>();
    try {
      BufferedReader reader = new BufferedReader(new InputStreamReader(piece.getModel().openStream(), "ISO-8859-1"));
      try {
        for (String line = reader.readLine(); line != null && vertices.size() <= 8; line = reader.readLine()) {
          if (line.startsWith("v ")) {
            String [] values = line.trim().split("\\s+");
            vertices.add(new float [] {Float.parseFloat(values [1]), Float.parseFloat(values [2]), Float.parseFloat(values [3])});
          } else if (line.length() > 500) {
            return null;
          }
        }
      } finally {
        reader.close();
      }
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
    if (vertices.size() != 6 && vertices.size() != 8) {
      return null;
    }
    float [] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
    float [] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
    for (float [] vertex : vertices) {
      for (int i = 0; i < 3; i++) {
        min [i] = Math.min(min [i], vertex [i]);
        max [i] = Math.max(max [i], vertex [i]);
      }
    }
    if (!(max [0] > min [0]) || !(max [1] > min [1]) || !(max [2] > min [2])) {
      return null;
    }
    double halfWidth = piece.getWidth() / 2.;
    double halfDepth = piece.getDepth() / 2.;
    double height = piece.getHeight();
    // The top corners of the model in the frame of the piece
    List<double []> tops = new ArrayList<double []>();
    for (float [] vertex : vertices) {
      if (vertex [1] > (min [1] + max [1]) / 2) {
        double x = ((vertex [0] - min [0]) / (max [0] - min [0]) * 2 - 1) * halfWidth;
        tops.add(new double [] {piece.isModelMirrored() ? -x : x, ((vertex [2] - min [2]) / (max [2] - min [2]) * 2 - 1) * halfDepth});
      }
    }
    double [][] corners = {{-halfWidth, -halfDepth}, {halfWidth, -halfDepth}, {halfWidth, halfDepth}, {-halfWidth, halfDepth}};
    List<Object> edges = new ArrayList<Object>();
    boolean sloped = false;
    for (int i = 0; i < 4; i++) {
      double [] corner = corners [i];
      double [] next = corners [(i + 1) % 4];
      double distance = Double.MAX_VALUE;
      for (double [] top : tops) {
        distance = Math.min(distance, java.awt.geom.Line2D.ptLineDist(corner [0], corner [1], next [0], next [1], top [0], top [1]));
      }
      Map<String, Object> edge = new LinkedHashMap<String, Object>();
      if (distance < 0.5) {
        edge.put("type", "gable");
      } else {
        double pitch = Math.toDegrees(Math.atan2(height, distance));
        if (!(pitch >= 1 && pitch <= 80)) {
          return null;
        }
        edge.put("type", "hip");
        edge.put("pitch", Double.valueOf(pitch));
        sloped = true;
      }
      edges.add(edge);
    }
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    List<Object> points = new ArrayList<Object>();
    for (double [] corner : corners) {
      List<Object> point = new ArrayList<Object>();
      point.add(Double.valueOf(piece.getX() + corner [0] * cos - corner [1] * sin));
      point.add(Double.valueOf(piece.getY() + corner [0] * sin + corner [1] * cos));
      points.add(point);
    }
    Map<String, Object> spec = new LinkedHashMap<String, Object>();
    spec.put("points", points);
    // The top of a roof is its thickness above its eaves, and a flat roof is 20 cm thick at least
    spec.put("eave_height", Double.valueOf(sloped ? piece.getElevation() - (keepTop ? thickness : 0)
        : piece.getElevation() + height - Math.max(thickness, 20)));
    spec.put("overhang", Double.valueOf(0));
    spec.put("thickness", Double.valueOf(thickness));
    spec.put("edges", edges);
    return spec;
  }

  /**
   * Returns the visible roofs of <code>home</code> built by <code>auto_roof</code>, measured by their top:
   * they are full under it down to their base.
   */
  static List<Roof> getAutoRoofs(Home home) {
    return getAutoRoofs(home, false);
  }

  /**
   * Returns the roofs of <code>home</code> built by <code>auto_roof</code>, measured by their top.
   * @param hidden <code>true</code> to get the roofs that are hidden too
   */
  static List<Roof> getAutoRoofs(Home home, boolean hidden) {
    List<Roof> roofs = new ArrayList<Roof>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if ((hidden || piece.isVisible()) && isAutoRoof(piece)) {
        try {
          Map<String, Object> spec = getAutoRoofSpec(piece, 1);
          if (spec != null) {
            roofs.add(new Roof(piece, AssistantRoofModel.create(spec), piece.getLevel() != null ? piece.getLevel().getElevation() : 0));
          }
        } catch (IOException ex) {
          // Not a roof to measure
        } catch (IllegalArgumentException ex) {
          // Not a roof to measure
        }
      }
    }
    return roofs;
  }

  /**
   * Returns the elevation of the lowest underside of a roof above the elevation <code>from</code>
   * at a point of the plan, or NaN if no roof is above it.
   */
  static double getCeilingElevation(List<Roof> roofs, double x, double y, double from) {
    double ceiling = Double.NaN;
    for (Roof roof : roofs) {
      double height = roof.model.getGeometry().getCeilingHeight(x, y) + roof.elevation;
      if (!Double.isNaN(height) && height > from && !(height >= ceiling)) {
        ceiling = height;
      }
    }
    return ceiling;
  }

  /**
   * Returns the walls of <code>home</code> that come out of the top of a roof: their bottom is under the
   * roof and their top above it, as walls fitted to a roof that changed since. The walls along an edge
   * where the roof stops at a taller wall (<code>clip</code>, <code>abut</code>) and the ones in what
   * such walls cut out of the roof aren't counted.
   */
  static List<Wall> getWallsAbove(Home home, Roof roof) {
    List<Wall> walls = new ArrayList<Wall>();
    AssistantRoofGeometry geometry = roof.model.getGeometry();
    double [][] points = roof.model.getPoints();
    for (Wall wall : home.getWalls()) {
      if (wall.getArcExtent() != null && wall.getArcExtent() != 0 || wall.getLength() < 1) {
        continue;
      }
      float elevation = wall.getLevel() != null ? wall.getLevel().getElevation() : 0;
      float height = wall.getHeight() != null ? wall.getHeight() : home.getWallHeight();
      float heightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : height;
      int above = 0;
      for (int i = 1; i < 12; i++) {
        double t = i / 12.;
        double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t;
        double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t;
        double top = geometry.getHeight(x, y, true) + roof.elevation;
        if (Double.isNaN(top) || !(elevation < top) || !(elevation + height + (heightAtEnd - height) * t > top + 2)) {
          continue;
        }
        // Not the taller wall the roof runs up to
        boolean alongTallerWall = false;
        for (int edge = 0; edge < points.length && !alongTallerWall; edge++) {
          double [] next = points [(edge + 1) % points.length];
          alongTallerWall = roof.model.isEdgeClipped(edge)
              && java.awt.geom.Line2D.ptSegDist(points [edge][0], points [edge][1], next [0], next [1], x, y)
                  <= wall.getThickness() / 2 + 2;
        }
        if (!alongTallerWall) {
          above++;
        }
      }
      if (above >= 2) {
        walls.add(wall);
      }
    }
    return walls;
  }

  /**
   * Returns the height of the flat part of the ceiling a room got with <code>flat_ceiling_at</code>, or NaN.
   */
  static double getFlatCeilingHeight(Room room) {
    String ceiling = room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY);
    if (ceiling != null && ceiling.indexOf(':') > 0) {
      try {
        return Double.parseDouble(ceiling.substring(ceiling.indexOf(':') + 1));
      } catch (NumberFormatException ex) {
        // No flat part
      }
    }
    return Double.NaN;
  }

  /**
   * Returns the text kept with a room for the slopes its ceiling gets with <code>ceiling_slopes</code>:
   * <code>side:from:pitch</code> for each slope, separated by semicolons.
   * @param value the list of the slopes, each one with <code>side</code> (north, south, east, west) or
   *        <code>edge</code> (the number of a side of the room, from 1), <code>from</code> (the height in cm
   *        of the ceiling above the floor along that side) and <code>pitch</code> (in degrees)
   * @throws IOException if a slope can't be used
   */
  static String getCeilingSlopesText(Object value, Room room) throws IOException {
    if (value instanceof Map) {
      value = java.util.Collections.singletonList(value);
    }
    if (!(value instanceof List) || ((List<?>)value).isEmpty()) {
      throw new IOException("\"ceiling_slopes\" is a list of slopes as {\"side\":\"north\",\"from\":170,\"pitch\":26}");
    }
    StringBuilder text = new StringBuilder();
    List<String> sides = new ArrayList<String>();
    for (Object item : (List<?>)value) {
      if (!(item instanceof Map)) {
        throw new IOException("a slope of \"ceiling_slopes\" is as {\"side\":\"north\",\"from\":170,\"pitch\":26}");
      }
      Map<?, ?> slope = (Map<?, ?>)item;
      for (Object key : slope.keySet()) {
        if (!java.util.Arrays.asList("side", "edge", "from", "pitch").contains(key)) {
          throw new IOException("a slope of \"ceiling_slopes\" has no \"" + key + "\": its keys are side or edge, from and pitch");
        }
      }
      String side;
      if (slope.get("edge") instanceof Number) {
        double edge = ((Number)slope.get("edge")).doubleValue();
        if (edge != Math.rint(edge) || edge < 1 || edge > room.getPointCount()) {
          throw new IOException("\"edge\" is the number of a side of the room, from 1 to " + room.getPointCount()
              + " (the side 1 goes from its first point to its second one)");
        }
        side = "edge" + (int)edge;
      } else if (slope.get("side") instanceof String
                 && ((String)slope.get("side")).trim().toLowerCase(java.util.Locale.ENGLISH).matches("north|south|east|west")) {
        side = ((String)slope.get("side")).trim().toLowerCase(java.util.Locale.ENGLISH);
      } else {
        throw new IOException("a slope of \"ceiling_slopes\" starts from a \"side\" (north, south, east or west) or from "
            + "an \"edge\" (the number of a side of the room, from 1)");
      }
      if (sides.contains(side)) {
        throw new IOException("\"ceiling_slopes\" has two slopes from the side " + side);
      }
      sides.add(side);
      double from = slope.get("from") instanceof Number ? ((Number)slope.get("from")).doubleValue() : Double.NaN;
      double pitch = slope.get("pitch") instanceof Number ? ((Number)slope.get("pitch")).doubleValue() : Double.NaN;
      if (!(from >= 0 && from <= 2000)) {
        throw new IOException("\"from\" is the height in cm of the ceiling above the floor along the side, from 0 to 2000");
      } else if (!(pitch >= 1 && pitch <= 85)) {
        throw new IOException("\"pitch\" is the angle of the slope in degrees, from 1 to 85");
      }
      text.append(text.length() > 0 ? ";" : "").append(side).append(':').append(from).append(':').append(pitch);
    }
    return text.toString();
  }

  /**
   * Returns the slopes the ceiling of a room got with <code>ceiling_slopes</code>: for each one,
   * {height above the floor at the origin, rise along x, rise along y, height along its side, pitch
   * in degrees}, or <code>null</code> if the room has none. The ceiling is the lowest of them and of
   * its flat part.
   */
  static double [][] getCeilingSlopes(Room room) {
    String text = room.getProperty(AssistantShapeCommands.ROOM_CEILING_SLOPES_PROPERTY);
    float [][] points = room.getPoints();
    if (text == null || points.length < 3) {
      return null;
    }
    float minX = Float.MAX_VALUE;
    float minY = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE;
    float maxY = -Float.MAX_VALUE;
    for (float [] point : points) {
      minX = Math.min(minX, point [0]);
      minY = Math.min(minY, point [1]);
      maxX = Math.max(maxX, point [0]);
      maxY = Math.max(maxY, point [1]);
    }
    List<double []> planes = new ArrayList<double []>();
    for (String slope : text.split(";")) {
      String [] values = slope.split(":");
      try {
        double from = Double.parseDouble(values [1]);
        double pitch = Double.parseDouble(values [2]);
        double rise = Math.tan(Math.toRadians(pitch));
        // A point of the side and the direction toward the inside of the room
        double x;
        double y;
        double nx = 0;
        double ny = 0;
        if (values [0].startsWith("edge")) {
          int edge = Integer.parseInt(values [0].substring(4)) - 1;
          if (edge < 0 || edge >= points.length) {
            continue;
          }
          float [] point = points [edge];
          float [] next = points [(edge + 1) % points.length];
          double length = Math.hypot(next [0] - point [0], next [1] - point [1]);
          if (length < 1E-3) {
            continue;
          }
          x = point [0];
          y = point [1];
          nx = -(next [1] - point [1]) / length * (room.isClockwise() ? 1 : -1);
          ny = (next [0] - point [0]) / length * (room.isClockwise() ? 1 : -1);
        } else if ("north".equals(values [0])) {
          x = minX;
          y = minY;
          ny = 1;
        } else if ("south".equals(values [0])) {
          x = minX;
          y = maxY;
          ny = -1;
        } else if ("west".equals(values [0])) {
          x = minX;
          y = minY;
          nx = 1;
        } else if ("east".equals(values [0])) {
          x = maxX;
          y = minY;
          nx = -1;
        } else {
          continue;
        }
        planes.add(new double [] {from - rise * (x * nx + y * ny), rise * nx, rise * ny, from, pitch});
      } catch (RuntimeException ex) {
        // Not a slope
      }
    }
    return planes.isEmpty() ? null : planes.toArray(new double [planes.size()][]);
  }

  /**
   * Returns the height above its floor of the ceiling a room got with <code>ceiling_slopes</code>
   * at a point: the lowest of its slopes and of its flat part, or NaN if the room has no such ceiling.
   */
  static double getSlopedCeilingHeight(Room room, double x, double y) {
    double [][] slopes = getCeilingSlopes(room);
    if (slopes == null) {
      return Double.NaN;
    }
    double height = getFlatCeilingHeight(room);
    for (double [] slope : slopes) {
      double slopeHeight = slope [0] + slope [1] * x + slope [2] * y;
      if (!(height <= slopeHeight)) {
        height = slopeHeight;
      }
    }
    return height;
  }

  /**
   * Returns the height above its floor of what is over a point of a room, as {@link #getHeadroom headroom}
   * measures it: the slopes the room got with <code>ceiling_slopes</code> or the underside of the lowest
   * roof above it, its flat part, and its ceiling when the room shows one. NaN if nothing is known over it.
   * @param roofs the roofs to measure, hidden or not
   */
  static double getCeilingHeightAt(Home home, List<Roof> roofs, Room room, double x, double y) {
    float floor = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    double levelCeiling = room.isCeilingVisible()
        ? (room.getLevel() != null && room.getLevel().getHeight() > 0 ? room.getLevel().getHeight() : home.getWallHeight())
        : Double.NaN;
    if (room.isCeilingVisible() && !Double.isNaN(AssistantCeilingCommands.getCeilingHeight(room))) {
      levelCeiling = AssistantCeilingCommands.getCeilingHeight(room);
    }
    return getCeilingHeightAt(roofs, room, x, y, floor, levelCeiling, getFlatCeilingHeight(room), getCeilingSlopes(room));
  }

  private static double getCeilingHeightAt(List<Roof> roofs, Room room, double x, double y, float floor, double levelCeiling,
                                           double flat, double [][] slopes) {
    // A ceiling with slopes of its own is under whatever is above the room
    double ceiling = slopes != null ? getSlopedCeilingHeight(room, x, y)
        : getCeilingElevation(roofs, x, y, floor + 1) - floor;
    if (!Double.isNaN(flat) && !(ceiling <= flat)) {
      ceiling = flat;
    }
    if (!Double.isNaN(levelCeiling) && !(ceiling <= levelCeiling)) {
      ceiling = levelCeiling;
    }
    return ceiling;
  }

  /**
   * Returns the headroom of a room: {lowest height of its ceiling above its floor, highest one,
   * area in cm2 where it is at least {@link #STANDING_HEIGHT} high, area measured, area of the room
   * with no ceiling above it}. The ceiling is the underside of the roofs above the room or the slopes
   * the room got with <code>ceiling_slopes</code>, the flat part the room got with <code>flat_ceiling_at</code>, and the ceiling of the level when the room shows it.
   * @return the headroom, or <code>null</code> if the room has no area
   */
  static double [] getHeadroom(Home home, List<Roof> roofs, Room room) {
    float [][] points = room.getPoints();
    float minX = Float.MAX_VALUE;
    float minY = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE;
    float maxY = -Float.MAX_VALUE;
    for (float [] point : points) {
      minX = Math.min(minX, point [0]);
      minY = Math.min(minY, point [1]);
      maxX = Math.max(maxX, point [0]);
      maxY = Math.max(maxY, point [1]);
    }
    if (!(maxX > minX) || !(maxY > minY)) {
      return null;
    }
    float floor = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    double levelCeiling = room.isCeilingVisible()
        ? (room.getLevel() != null && room.getLevel().getHeight() > 0 ? room.getLevel().getHeight() : home.getWallHeight())
        : Double.NaN;
    if (room.isCeilingVisible() && !Double.isNaN(AssistantCeilingCommands.getCeilingHeight(room))) {
      // A ceiling placed at its own height
      levelCeiling = AssistantCeilingCommands.getCeilingHeight(room);
    }
    double flat = getFlatCeilingHeight(room);
    double [][] slopes = getCeilingSlopes(room);
    // About 80 samples along the longest side
    double step = Math.max(5, Math.max(maxX - minX, maxY - minY) / 80);
    double lowest = Double.POSITIVE_INFINITY;
    double highest = Double.NEGATIVE_INFINITY;
    double standingArea = 0;
    double measuredArea = 0;
    double openArea = 0;
    for (double x = minX + step / 2; x < maxX; x += step) {
      for (double y = minY + step / 2; y < maxY; y += step) {
        if (!room.containsPoint((float)x, (float)y, 0)) {
          continue;
        }
        double ceiling = getCeilingHeightAt(roofs, room, x, y, floor, levelCeiling, flat, slopes);
        if (Double.isNaN(ceiling)) {
          openArea += step * step;
        } else {
          lowest = Math.min(lowest, ceiling);
          highest = Math.max(highest, ceiling);
          measuredArea += step * step;
          if (ceiling >= STANDING_HEIGHT) {
            standingArea += step * step;
          }
        }
      }
    }
    if (measuredArea == 0 && openArea == 0) {
      return null;
    }
    return new double [] {measuredArea > 0 ? lowest : Double.NaN, measuredArea > 0 ? highest : Double.NaN,
                          standingArea, measuredArea, openArea};
  }
}

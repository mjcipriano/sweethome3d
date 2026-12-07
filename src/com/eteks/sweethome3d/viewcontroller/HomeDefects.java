/*
 * HomeDefects.java 25 nov. 2026
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package com.eteks.sweethome3d.viewcontroller;

import java.awt.BasicStroke;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.HomeTexture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics.Issue;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics.Type;

/**
 * The defects of a home that show in 3D rather than in its plan, found by {@link HomeDiagnostics}:
 * a roof that comes into a room, walls drawn over each other, doors that aren't lined up
 * with their wall, walls that stick out of the roof, rooms of two stories that some walls
 * don't close, ceilings above the roof, and the finishes of the sides of the walls that
 * don't match what they face. It also lists the items that cross another item.
 * <br>The roofs are read from what the home stores (the description of each roof kept by
 * its piece, through {@link HomeRoofs}), not from the commands that build them.
 * @author Sweet Home 3D
 */
final class HomeDefects {
  /** The property of a room that gives the height of its ceiling above its floor, in cm. */
  static final String ROOM_CEILING_HEIGHT_PROPERTY = "com.eteks.sweethome3d.ceilingHeight";

  /** What a roof must come under a ceiling to be seen in the room. */
  private static final float ROOF_IN_ROOM_MARGIN = 8;
  /** The distance from the edge of a roof where its gutters and downspouts hang. */
  private static final float GUTTER_WIDTH = 16;
  /** A ceiling and a roof closer than this show through each other. */
  private static final float COPLANAR_DISTANCE = 3;
  /** A wall that passes the roof by more than this belongs to a taller part of the building. */
  private static final float MAX_WALL_EXCESS = 120;
  /** Walls whose directions differ by less than this are taken as parallel. */
  private static final double PARALLEL_SINE = Math.sin(Math.toRadians(10));
  /** Two walls drawn over each other for more than this length are reported. */
  private static final float MIN_WALL_OVERLAP = 10;
  /** The share of the shortest of two walls drawn over each other from which one of them is deleted. */
  private static final float DUPLICATE_OVERLAP_SHARE = 0.8f;
  /** The angle between a door and its wall from which it's reported, in degrees. */
  static final float DOOR_ANGLE_TOLERANCE = 1;
  /** The least height of a room above its level to be a room of two stories. */
  private static final float TWO_STORY_MARGIN = 50;
  /**
   * The property of a room that tells whether it's outdoors: <code>true</code> for a porch, a deck or a yard,
   * <code>false</code> for a room indoors, set by <code>modify_room</code> with <code>"outdoor"</code>.
   * Without it, {@link #isOutdoorRoom(Home, Room) what the home tells} decides.
   */
  static final String ROOM_OUTDOOR_PROPERTY = "com.eteks.sweethome3d.outdoor";
  /** The share of the outline of a room without ceiling that must be open for the room to be outdoors. */
  private static final float OUTDOOR_OPEN_SHARE = 0.25f;
  /** The height under a roof from which somebody stands: a side under a lower roof is closed by it. */
  private static final float STANDING_HEIGHT = 150;
  /** The distance from a side of a wall within which another wall hides it. */
  private static final float HIDDEN_SIDE_DISTANCE = 45;
  /** How much of a side must stand above a roof in front of it for the side to show over this roof. */
  private static final float SIDE_ABOVE_ROOF = 30;
  /** What a room must share of the height of a wall of another level for the wall to face it. */
  private static final float FACED_HEIGHT = 50;
  /** The height of a finish of a wall side that a room sees, under which it isn't judged. */
  private static final float MIN_FINISH_HEIGHT = 5;
  /** How far a room open to the same height is looked for behind a low wall of a room of two stories. */
  private static final float OPEN_SPACE_DEPTH = 300;
  /**
   * The words that tell a room outdoors by its name, used only for a room without ceiling that nothing
   * else tells apart: the last hint, after the property of the room, its ceiling, what covers it and
   * the walls around it.
   */
  static final String [] OUTDOOR_ROOM_WORDS = {"porch", "deck", "patio", "terrace", "terrasse", "balcony", "balcon", "veranda",
      "yard", "garden", "jardin", "lawn", "driveway", "walkway", "courtyard", "carport", "pergola"};

  /**
   * The words that tell a texture made for the outside of a building, searched in its name and in
   * its catalog id written in lower case. This list is the only place where a finish is said to
   * be an outside one; every other finish, a plain color included, is taken as an inside one.
   */
  static final String [] OUTSIDE_MATERIAL_WORDS = {"siding", "clapboard", "weatherboard", "cladding", "brick", "shingle",
      "stucco", "roughcast", "render", "facade", "façade", "exterior", "stone wall", "stonewall", "log wall", "bardage",
      "crepi", "crépi", "brique"};

  private HomeDefects() {
    // Utility class
  }

  // ---- Heights ----

  static float getElevation(Level level) {
    return level != null ? level.getElevation() : 0;
  }

  static float getLevelHeight(Home home, Level level) {
    return level != null && level.getHeight() > 0 ? level.getHeight() : home.getWallHeight();
  }

  /**
   * Returns the level a piece is seen in when it isn't its own: the highest level whose floor is at the
   * bottom of the piece or under it if the piece starts above the floor of a level above its own, or if
   * the piece is wholly under the floor of its level. Returns <code>null</code> if the piece is seen in
   * its own level.
   */
  static Level getLevelAtHeight(Home home, HomePieceOfFurniture piece) {
    Level level = piece.getLevel();
    if (level == null) {
      return null;
    }
    float bottom = level.getElevation() + piece.getElevation();
    boolean under = piece.getElevation() + piece.getHeight() <= 0.5f;
    Level best = null;
    for (Level other : home.getLevels()) {
      if (other != level && bottom >= other.getElevation() - 1
          && (under ? other.getElevation() < level.getElevation() - 1 : other.getElevation() > level.getElevation() + 1)
          && (best == null || other.getElevation() > best.getElevation())) {
        best = other;
      }
    }
    return best;
  }

  /**
   * Returns the height of a wall at a place of its length between 0 and 1.
   */
  static float getWallHeight(Home home, Wall wall, float t) {
    float height = wall.getHeight() != null ? wall.getHeight().floatValue() : home.getWallHeight();
    float heightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd().floatValue() : height;
    return height + (heightAtEnd - height) * t;
  }

  /**
   * Returns the slabs of the home that may be the ceiling of a room: the ones built by
   * <code>add_slab</code> at 150 cm or more above the floor of their level.
   */
  static List<HomePieceOfFurniture> getCeilingSlabs(Home home) {
    List<HomePieceOfFurniture> slabs = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (piece.isVisible() && "slab".equals(piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY))
          && piece.getProperty(AssistantShapeCommands.ROOM_SLAB_PROPERTY) == null
          && !HomeTerrain.isTerrain(piece)
          && piece.getElevation() >= 150) {
        slabs.add(piece);
      }
    }
    return slabs;
  }

  /**
   * Returns the elevation of the ceiling of a room, or NaN if it has none that is known: the height
   * the room was given, the top of its level if it shows its ceiling, otherwise the lowest slab above it.
   */
  static double getCeilingElevation(Home home, Room room, List<HomePieceOfFurniture> slabs) {
    float floor = getElevation(room.getLevel());
    String ceilingHeight = room.getProperty(ROOM_CEILING_HEIGHT_PROPERTY);
    if (ceilingHeight != null) {
      try {
        double height = Double.parseDouble(ceilingHeight);
        if (height > 0) {
          return floor + height;
        }
      } catch (NumberFormatException ex) {
        // The ceiling of the level
      }
    }
    if (room.isCeilingVisible()) {
      return floor + getLevelHeight(home, room.getLevel());
    }
    float [] center = getInsidePoint(room);
    double ceiling = Double.NaN;
    if (center != null) {
      for (HomePieceOfFurniture slab : slabs) {
        float bottom = slab.getGroundElevation();
        if (bottom >= floor + 150 && !(bottom >= ceiling) && contains(slab.getPoints(), center [0], center [1])) {
          ceiling = bottom;
        }
      }
    }
    return ceiling;
  }

  /**
   * Returns a point inside a room, or <code>null</code>.
   */
  static float [] getInsidePoint(Room room) {
    float [][] points = room.getPoints();
    float x = 0;
    float y = 0;
    for (float [] point : points) {
      x += point [0] / points.length;
      y += point [1] / points.length;
    }
    if (room.containsPoint(x, y, 0)) {
      return new float [] {x, y};
    }
    // A room in L: a point near the middle of one of its sides
    for (int i = 0; i < points.length; i++) {
      float [] next = points [(i + 1) % points.length];
      float middleX = (points [i][0] + next [0]) / 2;
      float middleY = (points [i][1] + next [1]) / 2;
      double length = Math.hypot(next [0] - points [i][0], next [1] - points [i][1]);
      if (length > 1) {
        for (int side = -1; side <= 1; side += 2) {
          float px = middleX - side * (float)((next [1] - points [i][1]) / length) * 20;
          float py = middleY + side * (float)((next [0] - points [i][0]) / length) * 20;
          if (room.containsPoint(px, py, 0)) {
            return new float [] {px, py};
          }
        }
      }
    }
    return null;
  }

  static boolean contains(float [][] polygon, float x, float y) {
    boolean inside = false;
    for (int i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
      if ((polygon [i][1] > y) != (polygon [j][1] > y)
          && x < (polygon [j][0] - polygon [i][0]) * (y - polygon [i][1]) / (polygon [j][1] - polygon [i][1]) + polygon [i][0]) {
        inside = !inside;
      }
    }
    return inside;
  }

  private static Rectangle2D getBounds(float [][] points) {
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
    return new Rectangle2D.Float(minX, minY, maxX - minX, maxY - minY);
  }

  static Area getArea(float [][] points) {
    Path2D.Float path = new Path2D.Float();
    for (int i = 0; i < points.length; i++) {
      if (i == 0) {
        path.moveTo(points [i][0], points [i][1]);
      } else {
        path.lineTo(points [i][0], points [i][1]);
      }
    }
    path.closePath();
    return new Area(path);
  }

  /**
   * Returns the area of a shape made of straight lines.
   */
  static double getSurface(Area area) {
    double surface = 0;
    float [] coordinates = new float [6];
    float startX = 0;
    float startY = 0;
    float x = 0;
    float y = 0;
    for (java.awt.geom.PathIterator it = area.getPathIterator(null, 0.5); !it.isDone(); it.next()) {
      switch (it.currentSegment(coordinates)) {
        case java.awt.geom.PathIterator.SEG_MOVETO :
          startX = x = coordinates [0];
          startY = y = coordinates [1];
          break;
        case java.awt.geom.PathIterator.SEG_LINETO :
          surface += (double)x * coordinates [1] - (double)coordinates [0] * y;
          x = coordinates [0];
          y = coordinates [1];
          break;
        case java.awt.geom.PathIterator.SEG_CLOSE :
          surface += (double)x * startY - (double)startX * y;
          x = startX;
          y = startY;
          break;
      }
    }
    return Math.abs(surface) / 2;
  }

  static String name(String prefix, String name) {
    return name != null && name.trim().length() > 0 ? prefix + " \"" + name.trim() + "\"" : prefix;
  }

  static String id(Object item, String type, int index) {
    String id = HomeItemIds.getId(item);
    return id != null ? id : type + (index + 1);
  }

  static String format(double value) {
    return value == Math.rint(value) ? String.valueOf((long)value) : String.valueOf(Math.round(value * 10) / 10f);
  }

  /**
   * Returns the side of a shape where a point stands, as a word of the compass of the plan
   * (north at the top of the plan).
   */
  private static String getSide(Rectangle2D bounds, double x, double y) {
    double dx = (x - bounds.getCenterX()) / Math.max(1, bounds.getWidth());
    double dy = (y - bounds.getCenterY()) / Math.max(1, bounds.getHeight());
    return Math.abs(dx) >= Math.abs(dy) ? (dx >= 0 ? "east" : "west") : (dy >= 0 ? "south" : "north");
  }

  // ---- Roofs, rooms and ceilings ----

  /**
   * A roof with what its description tells of its edges.
   */
  static final class RoofData {
    final HomeRoofs.Roof roof;
    final Area           footprint;
    final Area           gutters;
    final Rectangle2D    bounds;
    final double [][]    points;
    final double         eave;

    RoofData(HomeRoofs.Roof roof) {
      this.roof = roof;
      this.footprint = roof.model.getGeometry().getFootprint();
      this.eave = roof.elevation + roof.model.getEaveHeight();
      double [][] points = null;
      boolean gutters = false;
      try {
        Object spec = HomeRoofs.getSpec(roof.piece);
        if (spec instanceof Map) {
          gutters = Boolean.TRUE.equals(((Map<?, ?>)spec).get("gutters"));
          Object value = ((Map<?, ?>)spec).get("points");
          if (value instanceof List) {
            List<double []> list = new ArrayList<double []>();
            for (Object point : (List<?>)value) {
              if (point instanceof List && ((List<?>)point).size() >= 2
                  && ((List<?>)point).get(0) instanceof Number && ((List<?>)point).get(1) instanceof Number) {
                list.add(new double [] {((Number)((List<?>)point).get(0)).doubleValue(),
                    ((Number)((List<?>)point).get(1)).doubleValue()});
              }
            }
            points = list.toArray(new double [list.size()][]);
          }
        }
      } catch (IllegalArgumentException ex) {
        // A roof without edges to name
      }
      this.points = points;
      Area gutterArea = null;
      if (!this.footprint.isEmpty()) {
        // Gutters and downspouts hang along the edges, out of the roof
        Area around = new Area(new BasicStroke(2 * GUTTER_WIDTH, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER)
            .createStrokedShape(this.footprint));
        around.subtract(this.footprint);
        if (points == null || points.length != roof.model.getEdgeCount()) {
          gutterArea = gutters ? around : null;
        } else {
          // Only along the edges and the spans that have a gutter: an edge may have its own choice,
          // and an edge where the roof stops at a taller wall has none
          double signedArea = 0;
          for (int i = 0; i < points.length; i++) {
            double [] next = points [(i + 1) % points.length];
            signedArea += points [i][0] * next [1] - next [0] * points [i][1];
          }
          Area along = new Area();
          for (int i = 0; i < points.length; i++) {
            Boolean edgeGutter = roof.model.getEdgeGutter(i);
            double [][] spans = roof.model.getEdgeGutterSpans(i);
            if (roof.model.isEdgeClipped(i)
                || !(edgeGutter != null ? edgeGutter.booleanValue() || spans != null : gutters)) {
              continue;
            }
            double [] start = points [i];
            double [] end = points [(i + 1) % points.length];
            double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
            if (length < 1) {
              continue;
            }
            double ux = (end [0] - start [0]) / length;
            double uy = (end [1] - start [1]) / length;
            // Out of the roof
            double nx = signedArea > 0 ? uy : -uy;
            double ny = signedArea > 0 ? -ux : ux;
            // The gutter hangs out of the eave of the edge, where the roof remains behind it
            double overhang = Math.max(0, roof.model.getEdgeOverhang(i));
            if (spans == null) {
              // Up to the corners: the gutter of the next edge, if it has one, goes on from there
              spans = new double [][] {{-overhang, length + overhang}};
            }
            Area behind = new Area(this.footprint);
            behind.transform(java.awt.geom.AffineTransform.getTranslateInstance(nx * GUTTER_WIDTH, ny * GUTTER_WIDTH));
            for (double [] span : spans) {
              if (span != null && span.length >= 2 && span [1] > span [0]) {
                java.awt.geom.Path2D band = new java.awt.geom.Path2D.Double();
                band.moveTo(start [0] + ux * span [0] + nx * (overhang - 1), start [1] + uy * span [0] + ny * (overhang - 1));
                band.lineTo(start [0] + ux * span [1] + nx * (overhang - 1), start [1] + uy * span [1] + ny * (overhang - 1));
                band.lineTo(start [0] + ux * span [1] + nx * (overhang + GUTTER_WIDTH), start [1] + uy * span [1] + ny * (overhang + GUTTER_WIDTH));
                band.lineTo(start [0] + ux * span [0] + nx * (overhang + GUTTER_WIDTH), start [1] + uy * span [0] + ny * (overhang + GUTTER_WIDTH));
                band.closePath();
                Area gutter = new Area(band);
                gutter.intersect(behind);
                along.add(gutter);
              }
            }
          }
          along.subtract(this.footprint);
          around = along;
          gutterArea = around.isEmpty() ? null : around;
        }
      }
      this.gutters = gutterArea;
      Rectangle2D bounds = this.footprint.getBounds2D();
      this.bounds = new Rectangle2D.Double(bounds.getX() - GUTTER_WIDTH, bounds.getY() - GUTTER_WIDTH,
          bounds.getWidth() + 2 * GUTTER_WIDTH, bounds.getHeight() + 2 * GUTTER_WIDTH);
    }

    /** Returns the elevation of the top of the roof at a point, or NaN. */
    double getTop(double x, double y) {
      return this.roof.model.getGeometry().getHeight(x, y, true) + this.roof.elevation;
    }

    /** Returns the elevation of the highest point of the roof. */
    double getHighestTop() {
      return this.roof.model.getGeometry().getMaxHeight() + this.roof.elevation;
    }

    /** Returns the elevation of the underside of the roof at a point, or NaN. */
    double getUnderside(double x, double y) {
      return this.roof.model.getGeometry().getCeilingHeight(x, y) + this.roof.elevation;
    }

    /** Returns the index of the edge of the roof the closest to a point, or -1. */
    int getClosestEdge(double x, double y) {
      int closest = -1;
      double closestDistance = Double.MAX_VALUE;
      if (this.points != null) {
        for (int i = 0; i < this.points.length; i++) {
          double [] next = this.points [(i + 1) % this.points.length];
          double distance = java.awt.geom.Line2D.ptSegDist(this.points [i][0], this.points [i][1], next [0], next [1], x, y);
          if (distance < closestDistance) {
            closestDistance = distance;
            closest = i;
          }
        }
      }
      return closest;
    }
  }

  static List<RoofData> getRoofs(Home home) {
    List<RoofData> roofs = new ArrayList<RoofData>();
    for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
      try {
        roofs.add(new RoofData(roof));
      } catch (RuntimeException ex) {
        // A roof that can't be measured
      }
    }
    return roofs;
  }

  /**
   * Returns the points of a shape where a roof is looked for: a grid inside it, then points
   * along its sides, 4 and 14 cm inside, where an overhang or a gutter comes in.
   * @return the points {x, y, 1 for a point of the grid and 0 for a point along a side}
   */
  private static List<float []> getSamples(float [][] polygon, Rectangle2D bounds) {
    List<float []> samples = new ArrayList<float []>();
    double step = Math.max(10, Math.max(bounds.getWidth(), bounds.getHeight()) / 36);
    for (double x = bounds.getMinX() + step / 2; x < bounds.getMaxX(); x += step) {
      for (double y = bounds.getMinY() + step / 2; y < bounds.getMaxY(); y += step) {
        if (contains(polygon, (float)x, (float)y)) {
          samples.add(new float [] {(float)x, (float)y, 1});
        }
      }
    }
    for (int i = 0; i < polygon.length; i++) {
      float [] point = polygon [i];
      float [] next = polygon [(i + 1) % polygon.length];
      double length = Math.hypot(next [0] - point [0], next [1] - point [1]);
      if (length < 20) {
        continue;
      }
      int count = (int)Math.min(60, Math.max(2, length / 12));
      for (int inset = 4; inset <= 14; inset += 10) {
        for (int j = 0; j < count; j++) {
          double t = (j + 0.5) / count;
          for (int side = -1; side <= 1; side += 2) {
            float x = (float)(point [0] + (next [0] - point [0]) * t - side * (next [1] - point [1]) / length * inset);
            float y = (float)(point [1] + (next [1] - point [1]) * t + side * (next [0] - point [0]) / length * inset);
            if (contains(polygon, x, y)) {
              samples.add(new float [] {x, y, 0});
              break;
            }
          }
        }
      }
    }
    return samples;
  }

  /**
   * Returns the distance from a point to the closest side of a polygon.
   */
  private static double getDistanceToSides(float [][] polygon, double x, double y) {
    double distance = Double.MAX_VALUE;
    for (int i = 0; i < polygon.length; i++) {
      float [] next = polygon [(i + 1) % polygon.length];
      distance = Math.min(distance, java.awt.geom.Line2D.ptSegDist(polygon [i][0], polygon [i][1], next [0], next [1], x, y));
    }
    return distance;
  }

  /**
   * Reports the roofs that come into a room under its ceiling, the ceilings of rooms and the
   * slabs that pass the roof above them, and the roofs at the height of a ceiling.
   */
  static void checkRoofsAndCeilings(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                    List<Issue> issues, int [] counts) {
    List<RoofData> roofs = getRoofs(home);
    if (roofs.isEmpty()) {
      return;
    }
    List<HomePieceOfFurniture> slabs = getCeilingSlabs(home);
    for (int i = 0; i < rooms.size(); i++) {
      Room room = rooms.get(i);
      if (!home.getRooms().contains(room) || room.getPointCount() < 3 || room.getArea() < 1) {
        continue;
      }
      double ceiling = getCeilingElevation(home, room, slabs);
      if (Double.isNaN(ceiling) || HomeCeilingGaps.isLinedByRoof(room)) {
        // A room whose ceiling follows the roof is closed by it: its ceiling is under the slopes by design
        continue;
      }
      boolean ownCeiling = room.isCeilingVisible() || room.getProperty(ROOM_CEILING_HEIGHT_PROPERTY) != null;
      String label = name(id(room, "R", i), room.getName());
      checkRoofsUnder(home, roofs, room.getPoints(), getElevation(room.getLevel()), ceiling, room, label,
          ownCeiling, true, furniture, issues, counts);
    }
    for (HomePieceOfFurniture slab : slabs) {
      checkRoofsUnder(home, roofs, slab.getPoints(), Double.NaN, slab.getGroundElevation(), slab,
          name(id(slab, "F", furniture.indexOf(slab)), slab.getName()), true, false, furniture, issues, counts);
    }
  }

  /**
   * Compares a ceiling with the roofs that cover a part of it.
   * @param floor  the elevation of the floor under the ceiling, or NaN for a slab
   * @param ownCeiling <code>true</code> if the ceiling is a surface that may show above a roof
   * @param isRoom <code>true</code> if the shape is a room a roof may come into
   */
  private static void checkRoofsUnder(Home home, List<RoofData> roofs, float [][] polygon, double floor, double ceiling,
                                      Selectable item, String label, boolean ownCeiling, boolean isRoom,
                                      List<HomePieceOfFurniture> furniture, List<Issue> issues, int [] counts) {
    Rectangle2D bounds = getBounds(polygon);
    List<float []> samples = null;
    for (RoofData roof : roofs) {
      if (!roof.bounds.intersects(bounds) || roof.roof.piece == item) {
        continue;
      }
      if (samples == null) {
        samples = getSamples(polygon, bounds);
      }
      int gridCount = 0;
      int covered = 0;
      int under = 0;
      int underOnGrid = 0;
      int coplanar = 0;
      int gutter = 0;
      int atCeiling = 0;
      double depth = 0;
      double lowest = Double.MAX_VALUE;
      double sumX = 0;
      double sumY = 0;
      for (float [] sample : samples) {
        boolean grid = sample [2] == 1;
        if (grid) {
          gridCount++;
        }
        double top = roof.getTop(sample [0], sample [1]);
        if (!Double.isNaN(top)) {
          if (grid) {
            covered++;
          }
          double underside = roof.getUnderside(sample [0], sample [1]);
          if (grid && (Math.abs(top - ceiling) <= COPLANAR_DISTANCE
                       || !Double.isNaN(underside) && Math.abs(underside - ceiling) <= COPLANAR_DISTANCE)) {
            coplanar++;
          }
          if (top < ceiling - ROOF_IN_ROOM_MARGIN && (Double.isNaN(floor) || top > floor + ROOF_IN_ROOM_MARGIN)) {
            under++;
            if (grid) {
              underOnGrid++;
            }
            depth = Math.max(depth, getDistanceToSides(polygon, sample [0], sample [1]));
            lowest = Math.min(lowest, top);
            sumX += sample [0];
            sumY += sample [1];
          } else if (isRoom && !Double.isNaN(floor) && !Double.isNaN(underside) && underside < ceiling - 1
                     && underside > floor + ROOF_IN_ROOM_MARGIN && top >= ceiling - ROOF_IN_ROOM_MARGIN) {
            // At the height of the ceiling: the underside of the roof shows under it, as a slab at the top of a wall
            atCeiling++;
            depth = Math.max(depth, getDistanceToSides(polygon, sample [0], sample [1]));
            lowest = Math.min(lowest, underside);
            sumX += sample [0];
            sumY += sample [1];
          }
        } else if (isRoom && roof.gutters != null && roof.eave < ceiling - ROOF_IN_ROOM_MARGIN
                   && roof.eave > floor + ROOF_IN_ROOM_MARGIN && roof.gutters.contains(sample [0], sample [1])
                   // No gutter where walls cut the roof
                   && !roof.roof.model.getGeometry().isCut(sample [0], sample [1])) {
          gutter++;
          depth = Math.max(depth, getDistanceToSides(polygon, sample [0], sample [1]));
          lowest = Math.min(lowest, roof.eave);
          sumX += sample [0];
          sumY += sample [1];
        }
      }
      if (gridCount == 0) {
        continue;
      }
      String roofLabel = name(id(roof.roof.piece, "F", furniture.indexOf(roof.roof.piece)), roof.roof.piece.getName());
      boolean roofOverIt = covered >= 0.5 * gridCount;
      if (under + gutter + atCeiling >= 2) {
        double x = sumX / (under + gutter + atCeiling);
        double y = sumY / (under + gutter + atCeiling);
        if (roofOverIt && ownCeiling && underOnGrid >= 2) {
          // The roof of this room or of this slab: its ceiling comes out of it
          HomeDiagnostics.add(issues, counts, new Issue(Type.CEILING_ABOVE_ROOF, "The ceiling of " + label + ", "
              + (Double.isNaN(floor) ? "at " + format(ceiling) + " cm" : format(ceiling - floor) + " cm above its floor")
              + ", passes the roof " + roofLabel + " on its " + getSide(bounds, x, y) + " side, where the top of the roof is "
              + format(ceiling - lowest) + " cm lower: it shows from outside. Lower the ceiling"
              + (isRoom ? " of the room, or hide it with modify_room and let the roof close the room" : ""), item, roof.roof.piece));
        } else if (isRoom && !roofOverIt) {
          int edge = roof.getClosestEdge(x, y);
          HomeDiagnostics.add(issues, counts, new Issue(Type.ROOF_IN_ROOM, "The roof " + roofLabel + " comes into " + label
              + " on its " + getSide(bounds, x, y) + " side, " + format(Math.max(1, Math.round(depth))) + " cm into the room"
              + " and " + format(Math.round(lowest - floor)) + " cm above its floor, under its ceiling at "
              + format(Math.round(ceiling - floor)) + " cm"
              + (under == 0 && gutter == 0 ? " (it passes the wall at the height of the ceiling, and its underside shows under it)"
                  : under == 0 && atCeiling == 0 ? " (its gutter and its downspouts)" : gutter > 0 ? " (with its gutter)" : "")
              // Edges are numbered from 1 in the commands of roofs
              + (edge >= 0 ? ". Its edge " + (edge + 1) + " is the one to stop at the wall of the room: modify_roof with "
                  + "\"edge\":{\"index\":" + (edge + 1) + ",\"type\":\"clip\"}, or fix_home, which cuts the roof along the walls of the room" : ""),
              roof.roof.piece, item));
        }
      }
      if (ownCeiling && coplanar >= Math.max(2, 0.25 * gridCount)) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.ROOF_AT_CEILING, "The roof " + roofLabel
            + " is within " + format(COPLANAR_DISTANCE) + " cm of the ceiling of " + label
            + " over a quarter of it or more: they show through each other. Move one of them by a few centimeters",
            roof.roof.piece, item));
      }
    }
  }

  // ---- Walls ----

  /**
   * Reports the walls drawn over each other along a part of their length.
   */
  static void checkOverlappingWalls(Home home, List<Wall> walls, List<Issue> issues, int [] counts) {
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!homeWalls.contains(wall) || !isStraight(wall)) {
        continue;
      }
      for (int j = 0; j < i; j++) {
        Wall other = walls.get(j);
        if (!homeWalls.contains(other) || other.getLevel() != wall.getLevel() || !isStraight(other)) {
          continue;
        }
        double [] overlap = getOverlap(wall, other);
        if (overlap == null || isSamePlace(wall, other)) {
          continue;
        }
        float height = Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
        float otherHeight = Math.max(getWallHeight(home, other, 0), getWallHeight(home, other, 1));
        // The taller wall is kept, or the longer one
        boolean keepOther = otherHeight > height + 0.5f
            || Math.abs(otherHeight - height) <= 0.5f && other.getLength() >= wall.getLength();
        Wall deleted = keepOther ? wall : other;
        Wall kept = keepOther ? other : wall;
        boolean fixable = overlap [0] >= DUPLICATE_OVERLAP_SHARE * Math.min(wall.getLength(), other.getLength());
        HomeDiagnostics.add(issues, counts, new Issue(Type.OVERLAPPING_WALL, id(deleted, "W", walls.indexOf(deleted))
            + " and " + id(kept, "W", walls.indexOf(kept)) + " are drawn over each other for " + format(Math.round(overlap [0]))
            + " cm, their middle lines " + format(overlap [1]) + " cm apart at most"
            + (Math.abs(height - otherHeight) > 0.5f
                ? ", with different heights (" + format(keepOther ? height : otherHeight) + " and "
                    + format(keepOther ? otherHeight : height) + " cm)" : "")
            + ": their faces show through each other"
            + (fixable ? "" : ". Shorten one of them where the other one stands"), deleted, kept, fixable, 0));
      }
    }
  }

  static boolean isStraight(Wall wall) {
    return (wall.getArcExtent() == null || wall.getArcExtent().floatValue() == 0)
        && wall.getLength() >= HomeDiagnostics.TINY_WALL_LENGTH;
  }

  private static boolean isSamePlace(Wall wall, Wall other) {
    // Reported as a duplicate wall
    return near(wall.getXStart(), wall.getYStart(), other.getXStart(), other.getYStart())
            && near(wall.getXEnd(), wall.getYEnd(), other.getXEnd(), other.getYEnd())
        || near(wall.getXStart(), wall.getYStart(), other.getXEnd(), other.getYEnd())
            && near(wall.getXEnd(), wall.getYEnd(), other.getXStart(), other.getYStart());
  }

  private static boolean near(float x1, float y1, float x2, float y2) {
    return Math.abs(x1 - x2) <= 1 && Math.abs(y1 - y2) <= 1;
  }

  /**
   * Returns {the length along which two walls are drawn over each other, the largest distance
   * between their middle lines there}, or <code>null</code> if they aren't.
   */
  static double [] getOverlap(Wall wall, Wall other) {
    double length = wall.getLength();
    double ux = (wall.getXEnd() - wall.getXStart()) / length;
    double uy = (wall.getYEnd() - wall.getYStart()) / length;
    double otherLength = other.getLength();
    double vx = (other.getXEnd() - other.getXStart()) / otherLength;
    double vy = (other.getYEnd() - other.getYStart()) / otherLength;
    if (Math.abs(ux * vy - uy * vx) > PARALLEL_SINE) {
      return null;
    }
    double s1 = (other.getXStart() - wall.getXStart()) * ux + (other.getYStart() - wall.getYStart()) * uy;
    double s2 = (other.getXEnd() - wall.getXStart()) * ux + (other.getYEnd() - wall.getYStart()) * uy;
    double from = Math.max(0, Math.min(s1, s2));
    double to = Math.min(length, Math.max(s1, s2));
    if (to - from <= MIN_WALL_OVERLAP) {
      return null;
    }
    // The distance from the middle line of the wall to the one of the other wall, at both ends of the common part
    double distance = 0;
    for (double s : new double [] {from, to}) {
      double x = wall.getXStart() + ux * s;
      double y = wall.getYStart() + uy * s;
      distance = Math.max(distance, Math.abs((x - other.getXStart()) * -vy + (y - other.getYStart()) * vx));
    }
    return distance <= Math.max(wall.getThickness(), other.getThickness()) / 2 ? new double [] {to - from, distance} : null;
  }

  /**
   * Reports the walls whose top passes the roof that covers them.
   */
  static void checkWallsAboveRoof(Home home, List<Wall> walls, List<Issue> issues, int [] counts) {
    List<RoofData> roofs = getRoofs(home);
    // The roofs built by auto_roof too
    for (HomeRoofs.Roof roof : HomeRoofs.getAutoRoofs(home)) {
      try {
        roofs.add(new RoofData(roof));
      } catch (RuntimeException ex) {
        // A roof that can't be measured
      }
    }
    if (roofs.isEmpty()) {
      return;
    }
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!homeWalls.contains(wall) || !isStraight(wall)) {
        continue;
      }
      Object [] excess = getExcessAboveRoof(home, wall, roofs);
      if (excess != null) {
        RoofData roof = (RoofData)excess [1];
        double value = ((Double)excess [0]).doubleValue();
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_ABOVE_ROOF, id(wall, "W", i) + " sticks out of the roof "
            + name(HomeItemIds.getId(roof.roof.piece) != null ? HomeItemIds.getId(roof.roof.piece) : "above it",
                roof.roof.piece.getName())
            + " by " + format(value) + " cm: its top shows above the roof", wall, roof.roof.piece));
      }
    }
  }

  /**
   * Returns the walls among <code>walls</code> whose top passes the roof that covers them, as
   * <code>wall_above_roof</code> reports them: walls that were never fitted to their roof. The roofs
   * that are hidden count too.
   */
  static List<Wall> getWallsAboveRoof(Home home, List<Wall> walls) {
    List<RoofData> roofs = new ArrayList<RoofData>();
    List<HomeRoofs.Roof> homeRoofs = new ArrayList<HomeRoofs.Roof>(HomeRoofs.get(home, true));
    homeRoofs.addAll(HomeRoofs.getAutoRoofs(home, true));
    for (HomeRoofs.Roof roof : homeRoofs) {
      try {
        roofs.add(new RoofData(roof));
      } catch (RuntimeException ex) {
        // A roof that can't be measured
      }
    }
    List<Wall> wallsAbove = new ArrayList<Wall>();
    if (!roofs.isEmpty()) {
      for (Wall wall : walls) {
        if (isStraight(wall) && getExcessAboveRoof(home, wall, roofs) != null) {
          wallsAbove.add(wall);
        }
      }
    }
    return wallsAbove;
  }

  /**
   * Returns {how much a wall passes the top of the roof over it, that roof}, or <code>null</code>
   * if it doesn't or if it belongs to a taller part of the building:
   * <ul><li>a wall that passes the roof by more than {@value #MAX_WALL_EXCESS} cm somewhere;</li>
   * <li>a wall that a wall of a level above continues;</li>
   * <li>a wall of a room whose ceiling is higher than the roof at that place, when this roof doesn't
   * cover the room 60 cm behind the wall, or when that ceiling is higher than the top of the whole roof:
   * the roof runs into the wall of that room.</li></ul>
   * The roof compared with the wall is the one over most of its length: a roof that covers a
   * smaller part of it, as the overhang of the roof of a porch over the end of the wall of a
   * garage, isn't the roof the wall was built under.
   */
  private static Object [] getExcessAboveRoof(Home home, Wall wall, List<RoofData> roofs) {
    float base = getElevation(wall.getLevel());
    Map<RoofData, double []> roofExcesses = new LinkedHashMap<RoofData, double []>();
    int coveredSamples = 0;
    for (int sample = 0; sample < 9; sample++) {
      float t = 0.04f + sample * 0.115f;
      double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t;
      double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t;
      double roofTop = Double.NaN;
      RoofData topRoof = null;
      for (RoofData roof : roofs) {
        if (roof.bounds.contains(x, y)) {
          double top = roof.getTop(x, y);
          if (!Double.isNaN(top) && !(top <= roofTop)) {
            roofTop = top;
            topRoof = roof;
          }
        }
      }
      if (topRoof == null || base > roofTop - 50) {
        // No roof over this point, or a wall that stands on a floor above the roof
        continue;
      }
      double sampleExcess = base + getWallHeight(home, wall, t) - roofTop;
      if (sampleExcess > MAX_WALL_EXCESS) {
        // The wall of a taller part of the building, which a lower roof runs into
        return null;
      }
      coveredSamples++;
      // {samples under this roof, largest excess, top of the roof there}
      double [] roofExcess = roofExcesses.get(topRoof);
      if (roofExcess == null) {
        roofExcess = new double [] {0, 0, roofTop};
        roofExcesses.put(topRoof, roofExcess);
      }
      roofExcess [0]++;
      if (sampleExcess > roofExcess [1]) {
        roofExcess [1] = sampleExcess;
        roofExcess [2] = roofTop;
      }
    }
    double excess = 0;
    double excessRoofTop = 0;
    RoofData excessRoof = null;
    for (Map.Entry<RoofData, double []> entry : roofExcesses.entrySet()) {
      // The roofs over a small part of the wall aren't the one it stands under
      if (entry.getValue() [0] >= 0.4 * coveredSamples && entry.getValue() [1] > excess) {
        excess = entry.getValue() [1];
        excessRoofTop = entry.getValue() [2];
        excessRoof = entry.getKey();
      }
    }
    if (!(excess > 2)) {
      return null;
    }
    // A wall of a level above stands on it, or it is the wall of a room taller than the roof, which the roof runs into
    if (isContinuedAbove(home, wall) || isWallOfTallerRoom(home, wall, excessRoof, excessRoofTop, true)) {
      return null;
    }
    return new Object [] {Double.valueOf(excess), excessRoof};
  }

  /**
   * Returns <code>true</code> if a straight wall whose top passes a roof isn't a wall that was built under
   * this roof, to be fitted to it, but:
   * <ul><li>a wall that stands under another roof, higher than this one over most of what this one
   * covers of the wall;</li>
   * <li>a wall that a wall of a level above continues;</li>
   * <li>the wall of a room whose ceiling is higher than the roof where the wall passes it, when the
   * roof doesn't cover that room 60 cm behind the wall: the wall of a taller part of the building, which
   * the roof runs into or stops at.</li></ul>
   * The answers of the commands that change a roof name the walls left above it with this rule, as
   * <code>fit_walls_to_roof</code> would cut such walls down to the roof beside them.
   * @param roof a roof of the home, or one that is being built in place of one of its roofs
   */
  static boolean isWallBesideRoof(Home home, Wall wall, HomeRoofs.Roof roof) {
    if (!isStraight(wall) || wall.getLength() < 1) {
      return false;
    }
    RoofData roofData = new RoofData(roof);
    List<RoofData> otherRoofs = new ArrayList<RoofData>();
    for (RoofData other : getRoofs(home)) {
      if (other.roof.piece != roof.piece) {
        otherRoofs.add(other);
      }
    }
    float base = getElevation(wall.getLevel());
    int covered = 0;
    int underOtherRoof = 0;
    double excess = 0;
    double excessRoofTop = Double.NaN;
    for (int sample = 0; sample < 9; sample++) {
      float t = 0.04f + sample * 0.115f;
      double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t;
      double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t;
      double roofTop = roofData.getTop(x, y);
      if (Double.isNaN(roofTop) || base > roofTop - 50) {
        continue;
      }
      covered++;
      for (RoofData other : otherRoofs) {
        if (other.bounds.contains(x, y)) {
          double otherTop = other.getTop(x, y);
          if (!Double.isNaN(otherTop) && otherTop > roofTop + 2) {
            underOtherRoof++;
            break;
          }
        }
      }
      double sampleExcess = base + getWallHeight(home, wall, t) - roofTop;
      if (sampleExcess > excess) {
        excess = sampleExcess;
        excessRoofTop = roofTop;
      }
    }
    if (covered == 0 || Double.isNaN(excessRoofTop)) {
      return false;
    }
    return underOtherRoof >= 0.6 * covered
        || isContinuedAbove(home, wall)
        || isWallOfTallerRoom(home, wall, roofData, excessRoofTop, false);
  }

  /**
   * Returns <code>true</code> if a wall of a level above stands on a wall, over a part of its length.
   */
  private static boolean isContinuedAbove(Home home, Wall wall) {
    float base = getElevation(wall.getLevel());
    double wallTop = base + Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
    for (Wall other : home.getWalls()) {
      float otherBase = getElevation(other.getLevel());
      if (other != wall && other.getLevel() != wall.getLevel() && isStraight(other)
          && otherBase > base + 50 && otherBase <= wallTop + 45 && otherBase >= wallTop - 45
          && getOverlap(wall, other) != null) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns <code>true</code> if a wall is the one of a room whose ceiling is higher than the top of a
   * roof where the wall passes it, while the roof doesn't cover that room 60 cm behind the wall.
   * @param aboveWholeRoof if <code>true</code>, a room whose ceiling is above the highest point of
   *          the roof counts too, wherever the roof goes
   */
  private static boolean isWallOfTallerRoom(Home home, Wall wall, RoofData roof, double roofTop, boolean aboveWholeRoof) {
    List<HomePieceOfFurniture> slabs = getCeilingSlabs(home);
    Room [] faced = getFacedRooms(home, wall, slabs);
    double [] normal = getLeftNormal(wall);
    float middleX = (wall.getXStart() + wall.getXEnd()) / 2;
    float middleY = (wall.getYStart() + wall.getYEnd()) / 2;
    for (int side = 0; side < 2; side++) {
      if (faced [side] != null && normal != null) {
        double ceiling = getCeilingElevation(home, faced [side], slabs);
        if (!Double.isNaN(ceiling) && ceiling > roofTop + 2) {
          if (aboveWholeRoof && ceiling > roof.getHighestTop()) {
            return true;
          }
          // 60 cm into the room from the face of the wall
          double distance = (side == 0 ? 1 : -1) * (wall.getThickness() / 2 + 60);
          if (Double.isNaN(roof.getTop(middleX + normal [0] * distance, middleY + normal [1] * distance))) {
            return true;
          }
        }
      }
    }
    return false;
  }

  /**
   * Reports the rooms higher than their level whose outline isn't closed by walls up to their ceiling.
   */
  static void checkTwoStoryRooms(Home home, List<Wall> walls, List<Room> rooms, List<Issue> issues, int [] counts) {
    List<HomePieceOfFurniture> slabs = null;
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    for (int i = 0; i < rooms.size(); i++) {
      Room room = rooms.get(i);
      if (!home.getRooms().contains(room) || room.getPointCount() < 3 || room.getArea() < 1
          || room.isCeilingVisible() && room.getProperty(ROOM_CEILING_HEIGHT_PROPERTY) == null) {
        continue;
      }
      if (slabs == null) {
        slabs = getCeilingSlabs(home);
      }
      double ceiling = getCeilingElevation(home, room, slabs);
      float floor = getElevation(room.getLevel());
      if (Double.isNaN(ceiling) || ceiling < floor + getLevelHeight(home, room.getLevel()) + TWO_STORY_MARGIN) {
        continue;
      }
      Rectangle2D bounds = getBounds(room.getPoints());
      Map<Wall, double []> gaps = new LinkedHashMap<Wall, double []>();
      float [][] points = room.getPoints();
      for (int side = 0; side < points.length; side++) {
        float [] start = points [side];
        float [] end = points [(side + 1) % points.length];
        if (Math.hypot(end [0] - start [0], end [1] - start [1]) < 30) {
          continue;
        }
        // The walls of the level of the room along this side, then the ones above that continue them
        Wall lowest = null;
        double top = Double.NaN;
        for (Wall wall : homeWalls) {
          if (wall.getLevel() == room.getLevel() && isAlong(wall, start, end)) {
            double wallTop = floor + Math.min(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
            if (!(wallTop <= top)) {
              top = wallTop;
              lowest = wall;
            }
          }
        }
        if (lowest == null) {
          // A side open to the next room
          continue;
        }
        boolean raised = true;
        while (raised && top < ceiling - 5) {
          raised = false;
          for (Wall wall : homeWalls) {
            float base = getElevation(wall.getLevel());
            if (wall.getLevel() != room.getLevel() && base > floor && base <= top + 45 && isAlong(wall, start, end)) {
              double wallTop = base + Math.min(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
              if (wallTop > top + 1) {
                top = wallTop;
                raised = true;
              }
            }
          }
        }
        if (top < ceiling - 5) {
          // An overlook: above the wall, the side opens to a room of an upper level
          double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
          double nx = -(end [1] - start [1]) / length;
          double ny = (end [0] - start [0]) / length;
          double middleX = (start [0] + end [0]) / 2;
          double middleY = (start [1] + end [1]) / 2;
          double across = lowest.getThickness() / 2 + 25;
          if (room.containsPoint((float)(middleX + nx * across), (float)(middleY + ny * across), 0)) {
            nx = -nx;
            ny = -ny;
          }
          boolean overlook = false;
          for (Room other : home.getRooms()) {
            float base = getElevation(other.getLevel());
            if (other != room && other.getLevel() != room.getLevel() && base > floor && base <= top + 45 && base < ceiling - 5
                && other.containsPoint((float)(middleX + nx * across), (float)(middleY + ny * across), 0)) {
              overlook = true;
              break;
            }
          }
          if (overlook) {
            continue;
          }
          // A wall inside the open space: the room behind it is open to the same height, or, behind a
          // closet or stairs drawn without a room, the first rooms met in two directions at least are
          // (the room itself counts, where it turns around the closet)
          double behindX = middleX + nx * (lowest.getThickness() / 2 + 25);
          double behindY = middleY + ny * (lowest.getThickness() / 2 + 25);
          // What is behind the wall: a room, or a space without room and the first rooms around it
          double [][] directions = getRoomAt(home, room.getLevel(), (float)behindX, (float)behindY) != null
              ? new double [][] {{nx, ny}}
              : new double [][] {{nx, ny}, {-ny, nx}, {ny, -nx}};
          int openRooms = 0;
          for (double [] direction : directions) {
            for (double depth = 0; depth <= OPEN_SPACE_DEPTH; depth += 25) {
              Room behind = getRoomAt(home, room.getLevel(),
                  (float)(behindX + direction [0] * depth), (float)(behindY + direction [1] * depth));
              if (behind != null) {
                if (behind == room || getCeilingElevation(home, behind, slabs) >= ceiling - 5) {
                  openRooms++;
                }
                break;
              }
            }
          }
          if (openRooms >= Math.min(2, directions.length)) {
            continue;
          }
          double [] gap = gaps.get(lowest);
          if (gap == null || gap [0] > top) {
            gaps.put(lowest, new double [] {top, (start [0] + end [0]) / 2, (start [1] + end [1]) / 2});
          }
        }
      }
      for (Map.Entry<Wall, double []> gap : gaps.entrySet()) {
        Wall wall = gap.getKey();
        HomeDiagnostics.add(issues, counts, new Issue(Type.OPEN_TWO_STORY_ROOM, name(id(room, "R", i), room.getName())
            + " is " + format(Math.round(ceiling - floor)) + " cm high, but on its "
            + getSide(bounds, gap.getValue() [1], gap.getValue() [2]) + " side " + id(wall, "W", walls.indexOf(wall))
            + " and the walls above it stop at " + format(Math.round(gap.getValue() [0] - floor))
            + " cm: the room is open above them", wall, room, true, (float)(ceiling - floor)));
      }
    }
  }

  /**
   * Returns <code>true</code> if a wall runs along the segment between two points, over half of it at least.
   */
  private static boolean isAlong(Wall wall, float [] start, float [] end) {
    if (!isStraight(wall)) {
      return false;
    }
    double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
    double ux = (end [0] - start [0]) / length;
    double uy = (end [1] - start [1]) / length;
    double vx = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
    double vy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
    if (Math.abs(ux * vy - uy * vx) > PARALLEL_SINE) {
      return false;
    }
    double s1 = (wall.getXStart() - start [0]) * ux + (wall.getYStart() - start [1]) * uy;
    double s2 = (wall.getXEnd() - start [0]) * ux + (wall.getYEnd() - start [1]) * uy;
    double from = Math.max(0, Math.min(s1, s2));
    double to = Math.min(length, Math.max(s1, s2));
    if (to - from < 0.5 * length) {
      return false;
    }
    double middle = (from + to) / 2;
    return java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(),
        start [0] + ux * middle, start [1] + uy * middle) <= wall.getThickness() / 2 + 8;
  }

  // ---- Rooms outdoors ----

  /**
   * Returns <code>true</code> if a room is outdoors: a porch, a deck, a yard, a paved area, or a room drawn
   * for a low roof. Read in this order:
   * <ol><li>the property {@link #ROOM_OUTDOOR_PROPERTY} of the room, if it's set;</li>
   * <li>a room with a ceiling is indoors: a ceiling that shows, a ceiling at its own height, a ceiling
   * that follows a roof, or a slab over it;</li>
   * <li>a room with the floor of a room of a level above over it is indoors;</li>
   * <li>a room under a roof that leaves nowhere {@value #STANDING_HEIGHT} cm to stand is the place of
   * that roof: outdoors, as the walls that rise beside it are;</li>
   * <li>a room open on a quarter of its outline at least is outdoors. A side is open if no wall of
   * its level runs along it, no other room of its level continues behind it, and no roof comes down
   * to less than {@value #STANDING_HEIGHT} cm above the floor there (the eaves of an attic close it);</li>
   * <li>a room that nothing covers is outdoors (a courtyard);</li>
   * <li>otherwise its name tells, with {@link #OUTDOOR_ROOM_WORDS}.</li></ol>
   */
  static boolean isOutdoorRoom(Home home, Room room) {
    return isOutdoorRoom(home, room, new ArrayList<Wall>(home.getWalls()), getCeilingSlabs(home), getRoofs(home));
  }

  private static boolean isOutdoorRoom(Home home, Room room, List<Wall> homeWalls,
                                       List<HomePieceOfFurniture> slabs, List<RoofData> roofs) {
    String outdoor = room.getProperty(ROOM_OUTDOOR_PROPERTY);
    if (outdoor != null) {
      return Boolean.parseBoolean(outdoor.trim());
    }
    if (room.getPointCount() < 3 || room.isCeilingVisible() || room.getProperty(ROOM_CEILING_HEIGHT_PROPERTY) != null
        || room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY) != null
        || !Double.isNaN(getCeilingElevation(home, room, slabs))) {
      return false;
    }
    float floor = getElevation(room.getLevel());
    float [] inside = getInsidePoint(room);
    if (inside != null) {
      for (Room other : home.getRooms()) {
        if (other != room && other.isFloorVisible() && getElevation(other.getLevel()) > floor + 100
            && other.getPointCount() >= 3 && other.containsPoint(inside [0], inside [1], 0)) {
          return false;
        }
      }
    }
    float [][] points = room.getPoints();
    // What covers the room
    int covered = 0;
    int sampleCount = 0;
    double highestUnderside = -Double.MAX_VALUE;
    if (!roofs.isEmpty()) {
      Rectangle2D bounds = getBounds(points);
      for (float [] sample : getSamples(points, bounds)) {
        if (sample [2] == 1) {
          sampleCount++;
          for (RoofData roof : roofs) {
            if (roof.bounds.contains(sample [0], sample [1])) {
              double underside = roof.getUnderside(sample [0], sample [1]);
              if (!Double.isNaN(underside) && underside > floor - 1) {
                covered++;
                highestUnderside = Math.max(highestUnderside, underside);
                break;
              }
            }
          }
        }
      }
    }
    boolean underRoof = sampleCount > 0 && covered >= 0.5 * sampleCount;
    if (underRoof && highestUnderside < floor + STANDING_HEIGHT) {
      return true;
    }
    double perimeter = 0;
    double open = 0;
    for (int i = 0; i < points.length; i++) {
      float [] start = points [i];
      float [] end = points [(i + 1) % points.length];
      double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
      perimeter += length;
      if (length < 30) {
        continue;
      }
      boolean closed = false;
      for (Wall wall : homeWalls) {
        if (wall.getLevel() == room.getLevel() && isAlong(wall, start, end)) {
          closed = true;
          break;
        }
      }
      if (!closed) {
        double nx = -(end [1] - start [1]) / length;
        double ny = (end [0] - start [0]) / length;
        float middleX = (start [0] + end [0]) / 2;
        float middleY = (start [1] + end [1]) / 2;
        if (room.containsPoint((float)(middleX + nx * 20), (float)(middleY + ny * 20), 0)) {
          nx = -nx;
          ny = -ny;
        }
        // Another room of the level goes on behind this side
        for (Room other : home.getRooms()) {
          if (other != room && other.getLevel() == room.getLevel() && other.getPointCount() >= 3
              && other.containsPoint((float)(middleX + nx * 20), (float)(middleY + ny * 20), 0)) {
            closed = true;
            break;
          }
        }
        // A roof comes down to the floor along it
        for (RoofData roof : roofs) {
          double underside = roof.getUnderside(middleX - nx * 20, middleY - ny * 20);
          if (!Double.isNaN(underside) && underside > floor - 1 && underside < floor + STANDING_HEIGHT) {
            closed = true;
            break;
          }
        }
      }
      if (!closed) {
        open += length;
      }
    }
    if (perimeter > 0 && open >= OUTDOOR_OPEN_SHARE * perimeter) {
      return true;
    } else if (!underRoof && sampleCount > 0 && roofs.size() > 0 && covered == 0) {
      // Walls all around and nothing over it, in a home that has roofs
      return true;
    }
    if (room.getName() != null) {
      String name = room.getName().toLowerCase(Locale.ENGLISH);
      for (String word : OUTDOOR_ROOM_WORDS) {
        if (name.indexOf(word) >= 0) {
          return true;
        }
      }
    }
    return false;
  }

  // ---- Doors and windows ----

  /**
   * Returns the issue of a door or a window that stands in <code>wall</code> without being
   * lined up with it, or <code>null</code>: its angle differs from the one of the wall by more than
   * {@link #DOOR_ANGLE_TOLERANCE} degree, or it's no thicker than the wall, a quarter of the
   * thickness of the wall away from its middle line, and comes out of one of its faces.
   */
  static Issue getMisalignedDoorIssue(HomePieceOfFurniture piece, String label, Wall wall, String wallId) {
    if (!isStraight(wall)) {
      return null;
    }
    double wallAngle = Math.atan2(wall.getYEnd() - wall.getYStart(), wall.getXEnd() - wall.getXStart());
    double difference = Math.toDegrees(Math.abs(Math.IEEEremainder(piece.getAngle() - wallAngle, Math.PI)));
    double ux = Math.cos(wallAngle);
    double uy = Math.sin(wallAngle);
    double offset = Math.abs((piece.getX() - wall.getXStart()) * -uy + (piece.getY() - wall.getYStart()) * ux);
    boolean offLine = isOffMiddleLine(piece, wall, offset);
    if (difference > DOOR_ANGLE_TOLERANCE || offLine) {
      return new Issue(Type.DOOR_MISALIGNED, label + " isn't lined up with " + wallId + ": "
          + (difference > DOOR_ANGLE_TOLERANCE
              ? "it's turned by " + String.format(Locale.ENGLISH, "%.2f", Double.valueOf(difference)) + " degrees from the wall" : "")
          + (difference > DOOR_ANGLE_TOLERANCE && offLine ? " and " : "")
          + (offLine ? "its center is " + format(Math.round(offset * 10) / 10.) + " cm off the middle line of the wall, "
              + format(wall.getThickness()) + " cm thick" : "")
          + ", so a part of it is hidden in the wall", piece, wall);
    }
    return null;
  }

  /**
   * Returns <code>true</code> if a door or a window at the given distance from the middle line of its wall
   * is out of its place: farther than a quarter of the thickness of the wall, and out of one of its faces.
   * A door thicker than its wall, or set against one of its faces, is where it was meant to be.
   */
  static boolean isOffMiddleLine(HomePieceOfFurniture piece, Wall wall, double offset) {
    return piece.getDepth() <= wall.getThickness() + 1
        && Math.abs(offset) > wall.getThickness() / 4
        && Math.abs(offset) + piece.getDepth() / 2 > wall.getThickness() / 2 + 0.5;
  }

  // ---- Finishes of the sides of walls ----

  /**
   * Returns <code>true</code> if a texture is one made for the outside of a building.
   * @see #OUTSIDE_MATERIAL_WORDS
   */
  static boolean isOutsideMaterial(HomeTexture texture) {
    if (texture == null) {
      return false;
    }
    String text = ((texture.getName() != null ? texture.getName() : "") + " "
        + (texture.getCatalogId() != null ? texture.getCatalogId() : "")).toLowerCase(Locale.ENGLISH);
    for (String word : OUTSIDE_MATERIAL_WORDS) {
      if (text.indexOf(word) >= 0) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the rooms that the left side and the right side of a wall face, <code>null</code> for a side
   * that faces none: points 12 cm away from each face, at a quarter, half and three quarters of
   * the length of the wall, are looked for in the rooms of the level of the wall, then in the rooms
   * of the other levels that stand in front of the wall over {@value #FACED_HEIGHT} cm of its height
   * at least: a room of two stories under a wall of the level above, or a garage whose floor is lower.
   */
  static Room [] getFacedRooms(Home home, Wall wall) {
    return getFacedRooms(home, wall, getCeilingSlabs(home));
  }

  /**
   * Returns the direction that the left side of a straight wall faces, at a right angle to the wall,
   * or <code>null</code>. The first two points of a wall are the ones of its left side; the middle of
   * that side only tells which of the two directions it is, as a wall joined to others at an angle
   * has ends cut on the bias.
   */
  private static double [] getLeftNormal(Wall wall) {
    float [][] points = wall.getPoints();
    double length = wall.getLength();
    if (!isStraight(wall) || points.length != 4 || length < 1E-3) {
      return null;
    }
    double nx = -(wall.getYEnd() - wall.getYStart()) / length;
    double ny = (wall.getXEnd() - wall.getXStart()) / length;
    double side = ((points [0][0] + points [1][0]) / 2 - (wall.getXStart() + wall.getXEnd()) / 2) * nx
        + ((points [0][1] + points [1][1]) / 2 - (wall.getYStart() + wall.getYEnd()) / 2) * ny;
    return side >= 0 ? new double [] {nx, ny} : new double [] {-nx, -ny};
  }

  private static Room [] getFacedRooms(Home home, Wall wall, List<HomePieceOfFurniture> slabs) {
    return getFacedRooms(home, wall, slabs, new HashMap<Room, Object []>());
  }

  /**
   * Returns <code>true</code> if a point is in the part of a room that its walls bound. A room may be
   * drawn larger than the walls around it, as a bay whose outline runs outside its angled walls: the
   * strip of the room beyond these walls isn't a place of the room that the outer side of the walls
   * faces. The walls of the level of the room are taken out of its outline; of the parts that remain,
   * the room is the one where its middle is (the largest one otherwise), with the parts that a door
   * or an opening in a wall joins to it.
   * @param roomParts the parts of the rooms computed so far
   */
  private static boolean isInRoom(Home home, Room room, float x, float y, Map<Room, Object []> roomParts) {
    if (room.getPointCount() < 3 || !room.containsPoint(x, y, 0)) {
      return false;
    }
    Object [] parts = roomParts.get(room);
    if (parts == null) {
      float [][] points = room.getPoints();
      Rectangle2D bounds = getBounds(points);
      Area area = getArea(points);
      for (Wall wall : home.getWalls()) {
        if (wall.getLevel() == room.getLevel() && wall.getLength() >= 1) {
          float [][] wallPoints = wall.getPoints();
          if (getBounds(wallPoints).intersects(bounds.getX() - 1, bounds.getY() - 1, bounds.getWidth() + 2, bounds.getHeight() + 2)) {
            area.subtract(getArea(wallPoints));
          }
        }
      }
      // The outlines of what remains, the largest one telling which way the outer ones turn
      List<Path2D> outlines = new ArrayList<Path2D>();
      List<Double> surfaces = new ArrayList<Double>();
      Path2D.Double outline = null;
      double surface = 0;
      double startX = 0;
      double startY = 0;
      double lastX = 0;
      double lastY = 0;
      double [] coordinates = new double [6];
      for (java.awt.geom.PathIterator it = area.getPathIterator(null, 0.5); !it.isDone(); it.next()) {
        switch (it.currentSegment(coordinates)) {
          case java.awt.geom.PathIterator.SEG_MOVETO :
            outline = new Path2D.Double();
            outline.moveTo(coordinates [0], coordinates [1]);
            startX = lastX = coordinates [0];
            startY = lastY = coordinates [1];
            surface = 0;
            break;
          case java.awt.geom.PathIterator.SEG_LINETO :
            outline.lineTo(coordinates [0], coordinates [1]);
            surface += lastX * coordinates [1] - coordinates [0] * lastY;
            lastX = coordinates [0];
            lastY = coordinates [1];
            break;
          case java.awt.geom.PathIterator.SEG_CLOSE :
            if (outline != null) {
              surface += lastX * startY - startX * lastY;
              outline.closePath();
              outlines.add(outline);
              surfaces.add(Double.valueOf(surface / 2));
              outline = null;
            }
            break;
          default :
            break;
        }
      }
      double largest = 0;
      for (Double value : surfaces) {
        if (Math.abs(value.doubleValue()) > Math.abs(largest)) {
          largest = value.doubleValue();
        }
      }
      // The part where the middle of the room is, or the largest one
      float [] inside = getInsidePoint(room);
      List<Path2D> otherOutlines = new ArrayList<Path2D>();
      List<Path2D> keptOutlines = new ArrayList<Path2D>();
      Path2D largestOutline = null;
      for (int i = 0; i < outlines.size(); i++) {
        double value = surfaces.get(i).doubleValue();
        if (value * largest > 0) {
          if (value == largest) {
            largestOutline = outlines.get(i);
          }
          if (inside != null && outlines.get(i).contains(inside [0], inside [1])) {
            keptOutlines.add(outlines.get(i));
          } else {
            otherOutlines.add(outlines.get(i));
          }
        }
      }
      if (keptOutlines.isEmpty() && largestOutline != null) {
        keptOutlines.add(largestOutline);
        otherOutlines.remove(largestOutline);
      }
      // With the parts that a door or an opening in a wall joins to them: a room drawn over two spaces
      boolean joined = !otherOutlines.isEmpty();
      while (joined) {
        joined = false;
        for (HomePieceOfFurniture piece : home.getFurniture()) {
          if (piece.isDoorOrWindow() && piece.getLevel() == room.getLevel() && !(piece instanceof HomeFurnitureGroup)
              && piece.getElevation() < 15 && piece.getHeight() >= 150
              && bounds.intersects(piece.getX() - 100, piece.getY() - 100, 200, 200)) {
            // A place on each side of the door
            double distance = piece.getDepth() / 2 + 20;
            double dx = -Math.sin(piece.getAngle()) * distance;
            double dy = Math.cos(piece.getAngle()) * distance;
            for (int side = -1; side <= 1 && !joined; side += 2) {
              boolean fromKept = false;
              for (Path2D keptOutline : keptOutlines) {
                fromKept |= keptOutline.contains(piece.getX() + side * dx, piece.getY() + side * dy);
              }
              if (fromKept) {
                for (Path2D otherOutline : otherOutlines) {
                  if (otherOutline.contains(piece.getX() - side * dx, piece.getY() - side * dy)) {
                    keptOutlines.add(otherOutline);
                    otherOutlines.remove(otherOutline);
                    joined = true;
                    break;
                  }
                }
              }
            }
          }
          if (joined) {
            break;
          }
        }
      }
      parts = new Object [] {area, keptOutlines};
      roomParts.put(room, parts);
    }
    if (!((Area)parts [0]).contains(x, y)) {
      // In a wall
      return false;
    }
    for (Object keptOutline : (List<?>)parts [1]) {
      if (((Path2D)keptOutline).contains(x, y)) {
        return true;
      }
    }
    return false;
  }

  private static Room [] getFacedRooms(Home home, Wall wall, List<HomePieceOfFurniture> slabs, Map<Room, Object []> roomParts) {
    Room [] rooms = new Room [2];
    double [] normal = getLeftNormal(wall);
    if (normal == null) {
      return rooms;
    }
    double nx = normal [0];
    double ny = normal [1];
    double distance = wall.getThickness() / 2 + 12;
    float base = getElevation(wall.getLevel());
    float top = base + Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
    for (int side = 0; side < 2; side++) {
      int sign = side == 0 ? 1 : -1;
      Map<Room, Integer> votes = new LinkedHashMap<Room, Integer>();
      for (float t = 0.25f; t <= 0.75f; t += 0.25f) {
        float x = (float)(wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t + sign * nx * distance);
        float y = (float)(wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t + sign * ny * distance);
        Room faced = null;
        for (Room room : home.getRooms()) {
          if (room.getLevel() == wall.getLevel() && isInRoom(home, room, x, y, roomParts)) {
            faced = room;
            break;
          }
        }
        if (faced == null) {
          // The room of another level that stands the most in front of the wall
          double facedHeight = FACED_HEIGHT;
          for (Room room : home.getRooms()) {
            if (room.getLevel() != wall.getLevel() && isInRoom(home, room, x, y, roomParts)) {
              float floor = getElevation(room.getLevel());
              double ceiling = getCeilingElevation(home, room, slabs);
              double height = Math.min(top, ceiling) - Math.max(base, floor);
              if (!Double.isNaN(ceiling) && height >= facedHeight) {
                facedHeight = height;
                faced = room;
              }
            }
          }
        }
        if (faced != null) {
          Integer count = votes.get(faced);
          votes.put(faced, Integer.valueOf(count != null ? count.intValue() + 1 : 1));
        }
      }
      // Two of the three points at least: a room that only the end of the side reaches isn't the one it faces
      int best = 1;
      for (Map.Entry<Room, Integer> vote : votes.entrySet()) {
        if (vote.getValue().intValue() > best) {
          best = vote.getValue().intValue();
          rooms [side] = vote.getKey();
        }
      }
    }
    return rooms;
  }

  /**
   * Returns the finishes that a room sees on a side of a wall, from its floor to its ceiling, each
   * one as {from, to, color, texture} with heights above the floor of the room. From the foot of the
   * wall up: its baseboard, if it has a color or a texture of its own, then the finishes given to the
   * side by <code>left_finish</code> or <code>right_finish</code>, then the finish of the side itself.
   * A baseboard as high as the room is thus the finish of that side for the room, whatever the side
   * has behind it or above the ceiling.
   */
  private static List<Object []> getSeenFinishes(Home home, Wall wall, int side, Room room, List<HomePieceOfFurniture> slabs) {
    float base = getElevation(wall.getLevel());
    float wallHeight = Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
    double from = 0;
    double to = wallHeight;
    if (room != null) {
      from = Math.max(0, getElevation(room.getLevel()) - base);
      double ceiling = getCeilingElevation(home, room, slabs);
      if (!Double.isNaN(ceiling)) {
        to = Math.min(wallHeight, ceiling - base);
      }
      if (!(to > from + MIN_FINISH_HEIGHT)) {
        from = 0;
        to = wallHeight;
      }
    }
    Integer sideColor = side == 0 ? wall.getLeftSideColor() : wall.getRightSideColor();
    HomeTexture sideTexture = side == 0 ? wall.getLeftSideTexture() : wall.getRightSideTexture();
    // {top above the foot of the wall, color, texture}, from the foot up
    List<Object []> layers = new ArrayList<Object []>();
    for (WallFinishBands.Band band : WallFinishBands.getBands(wall, side == 0)) {
      // A finish with a sloped top follows the roof that meets the wall: what is above it is over that roof
      layers.add(new Object [] {Double.valueOf(Math.max(band.getTop(), band.getTopAtEnd())), band.getColor(), band.getTexture()});
    }
    layers.add(new Object [] {Double.valueOf(Double.MAX_VALUE), sideColor, sideTexture});
    com.eteks.sweethome3d.model.Baseboard baseboard = side == 0 ? wall.getLeftSideBaseboard() : wall.getRightSideBaseboard();
    double baseboardTop = baseboard != null && (baseboard.getColor() != null || baseboard.getTexture() != null)
        ? baseboard.getHeight() : 0;
    List<Object []> finishes = new ArrayList<Object []>();
    double bottom = from;
    if (baseboardTop > from) {
      // In front of the finishes behind it
      finishes.add(new Object [] {Double.valueOf(0), Double.valueOf(Math.min(to, baseboardTop) - from),
          baseboard.getColor(), baseboard.getTexture()});
      bottom = Math.min(to, baseboardTop);
    }
    for (Object [] layer : layers) {
      double top = Math.min(to, ((Double)layer [0]).doubleValue());
      if (top > bottom) {
        finishes.add(new Object [] {Double.valueOf(bottom - from), Double.valueOf(top - from), layer [1], layer [2]});
        bottom = top;
      }
    }
    // The strips too thin to be a finish, when there is another one
    for (int i = finishes.size() - 1; i >= 0 && finishes.size() > 1; i--) {
      if (((Double)finishes.get(i) [1]).doubleValue() - ((Double)finishes.get(i) [0]).doubleValue() < MIN_FINISH_HEIGHT) {
        finishes.remove(i);
      }
    }
    if (finishes.isEmpty()) {
      finishes.add(new Object [] {Double.valueOf(0), Double.valueOf(to - from), sideColor, sideTexture});
    }
    return finishes;
  }

  /**
   * Returns <code>true</code> if a side of a wall can't be seen because another wall stands in front of
   * it, less than {@value #HIDDEN_SIDE_DISTANCE} cm away: the cavity between two walls drawn side by side.
   * Lines drawn from the side at a quarter, half and three quarters of its length must all meet a wall
   * nearly parallel that shares a part of its height.
   * @param nx the direction the side faces
   */
  private static boolean isHiddenByWall(Home home, Wall wall, double nx, double ny, List<Wall> homeWalls) {
    float base = getElevation(wall.getLevel());
    float top = base + Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
    double ux = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
    double uy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
    for (float t = 0.25f; t <= 0.75f; t += 0.25f) {
      double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t;
      double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t;
      java.awt.geom.Line2D line = new java.awt.geom.Line2D.Double(
          x + nx * (wall.getThickness() / 2 + 0.5), y + ny * (wall.getThickness() / 2 + 0.5),
          x + nx * (wall.getThickness() / 2 + HIDDEN_SIDE_DISTANCE), y + ny * (wall.getThickness() / 2 + HIDDEN_SIDE_DISTANCE));
      boolean hidden = false;
      for (Wall other : homeWalls) {
        if (other == wall || !isStraight(other) || other.getLength() < 1) {
          continue;
        }
        float otherBase = getElevation(other.getLevel());
        float otherTop = otherBase + Math.max(getWallHeight(home, other, 0), getWallHeight(home, other, 1));
        double vx = (other.getXEnd() - other.getXStart()) / other.getLength();
        double vy = (other.getYEnd() - other.getYStart()) / other.getLength();
        if (otherBase >= top - 20 || otherTop <= base + 20 || Math.abs(ux * vy - uy * vx) > 0.5) {
          continue;
        }
        float [][] otherPoints = other.getPoints();
        for (int i = 0; i < otherPoints.length && !hidden; i++) {
          float [] next = otherPoints [(i + 1) % otherPoints.length];
          hidden = line.intersectsLine(otherPoints [i][0], otherPoints [i][1], next [0], next [1]);
        }
        if (hidden) {
          break;
        }
      }
      if (!hidden) {
        return false;
      }
    }
    return true;
  }

  /**
   * Reports the sides of walls whose finish doesn't match what they face: an outside material on a side
   * that faces a room, an inside finish on a side that faces the outside, and sides left unpainted.
   * <ul><li>A side faces the outside if it faces no room, or a {@linkplain #isOutdoorRoom(Home, Room) room
   * outdoors}, while the other side of its wall faces a room indoors.</li>
   * <li>The finishes that a room sees are the ones between its floor and its ceiling: the baseboard of
   * the side, the finishes given to it from its floor up (<code>left_finish</code>,
   * <code>right_finish</code>), then the finish of the side itself. An outside material in any of them
   * shows in the room; the lowest one is the finish of the side for the other checks.</li>
   * <li>The room that a side faces is the part of it that its walls bound.</li>
   * <li>A side hidden by another wall less than {@value #HIDDEN_SIDE_DISTANCE} cm away isn't reported
   * and doesn't count as a part of the outside of the home.</li></ul>
   */
  static void checkWallFinishes(Home home, List<Wall> walls, List<Room> rooms, List<Issue> issues, int [] counts) {
    if (home.getRooms().isEmpty()) {
      return;
    }
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    List<HomePieceOfFurniture> slabs = getCeilingSlabs(home);
    List<RoofData> roofs = getRoofs(home);
    Map<Room, Boolean> outdoorRooms = new HashMap<Room, Boolean>();
    Map<Room, Object []> roomParts = new HashMap<Room, Object []>();
    // {wall, side, room indoors or null, room outdoors or null, color, texture, outside material that the room sees or null,
    //  height from which the room sees it, roof over which the side shows or null}
    List<Object []> sides = new ArrayList<Object []>();
    int painted = 0;
    double outsideLength = 0;
    double outsideMaterialLength = 0;
    List<Object> insideFinishes = new ArrayList<Object>();
    // {wall, side} of the unpainted sides that face a space without room between rooms
    List<Object []> pocketSides = new ArrayList<Object []>();
    for (Wall wall : walls) {
      if (!homeWalls.contains(wall)) {
        continue;
      }
      Room [] faced = getFacedRooms(home, wall, slabs, roomParts);
      Room [] outdoors = new Room [2];
      boolean [] voids = new boolean [2];
      for (int side = 0; side < 2; side++) {
        if (faced [side] != null) {
          if (isOutdoorRoom(home, faced [side], outdoorRooms, homeWalls, slabs, roofs)) {
            outdoors [side] = faced [side];
            faced [side] = null;
          } else if (isVoidRoom(faced [side])) {
            voids [side] = true;
            faced [side] = null;
          }
        }
      }
      if (faced [0] == null && faced [1] == null) {
        // A garden wall, or a wall in a part of the plan without rooms
        continue;
      }
      double [] normal = getLeftNormal(wall);
      for (int side = 0; side < 2; side++) {
        Integer color = side == 0 ? wall.getLeftSideColor() : wall.getRightSideColor();
        HomeTexture texture = side == 0 ? wall.getLeftSideTexture() : wall.getRightSideTexture();
        HomeTexture seenOutsideMaterial = null;
        double seenOutsideFrom = 0;
        RoofData roofBelow = null;
        if (faced [side] != null) {
          // What the room sees from its floor to its ceiling: the baseboard of the side, the finishes
          // given to it from the floor up, then its own finish. The lowest one is the finish of the side
          // for the room; an outside material in any of them shows in the room
          List<Object []> seenFinishes = getSeenFinishes(home, wall, side, faced [side], slabs);
          color = (Integer)seenFinishes.get(0) [2];
          texture = (HomeTexture)seenFinishes.get(0) [3];
          for (Object [] finish : seenFinishes) {
            if (seenOutsideMaterial == null && isOutsideMaterial((HomeTexture)finish [3])) {
              seenOutsideMaterial = (HomeTexture)finish [3];
              seenOutsideFrom = ((Double)finish [0]).doubleValue();
            }
          }
        } else if (voids [side] || normal != null
                   && (isHiddenByWall(home, wall, (side == 0 ? 1 : -1) * normal [0], (side == 0 ? 1 : -1) * normal [1], homeWalls))) {
          // A side that nobody sees: the cavity between two walls, or a side that faces an attic or a crawl space
          if (color != null || texture != null) {
            painted++;
          }
          continue;
        } else if (outdoors [side] == null && normal != null
                   && isUnseenSide(home, wall, (side == 0 ? 1 : -1) * normal [0], (side == 0 ? 1 : -1) * normal [1],
                          outdoorRooms, homeWalls, slabs, roofs)) {
          // A side in another wall, at the end of the cavity between two walls, or under a roof over the rooms of a level below
          if (color != null || texture != null) {
            painted++;
          }
          continue;
        } else if (outdoors [side] == null && normal != null
                   && (roofBelow = getRoofBelowSide(home, wall, (side == 0 ? 1 : -1) * normal [0],
                           (side == 0 ? 1 : -1) * normal [1], roofs)) != null) {
          // A side that shows over a lower roof is a part of the outside of the home, whatever is around it
        } else if (outdoors [side] == null && normal != null
                   && isInsidePocket(home, wall, (side == 0 ? 1 : -1) * normal [0], (side == 0 ? 1 : -1) * normal [1],
                          outdoorRooms, homeWalls, slabs, roofs)) {
          // A closet or a shaft drawn without a room: not the outside of the home
          if (color != null || texture != null) {
            painted++;
          } else {
            pocketSides.add(new Object [] {wall, Integer.valueOf(side)});
          }
          continue;
        }
        sides.add(new Object [] {wall, Integer.valueOf(side), faced [side], outdoors [side], color, texture,
            seenOutsideMaterial, Double.valueOf(seenOutsideFrom), roofBelow});
        if (color != null || texture != null) {
          painted++;
        }
        if (faced [side] == null) {
          outsideLength += wall.getLength();
          if (isOutsideMaterial(texture)) {
            outsideMaterialLength += wall.getLength();
          }
        } else if (texture != null && !isOutsideMaterial(texture)) {
          insideFinishes.add(texture.getName() != null ? texture.getName() : texture.getCatalogId());
        } else if (texture == null && color != null) {
          insideFinishes.add(color);
        }
      }
    }
    // The outside of this home has a material of its own
    boolean outsideHasMaterial = outsideLength > 0 && outsideMaterialLength >= 0.5 * outsideLength;
    // The home is being painted: the sides left with no finish are worth telling
    boolean homePainted = painted >= 0.3 * sides.size();
    for (Object [] sideData : sides) {
      Wall wall = (Wall)sideData [0];
      int side = ((Integer)sideData [1]).intValue();
      Room room = (Room)sideData [2];
      Room outdoorRoom = (Room)sideData [3];
      Integer color = (Integer)sideData [4];
      HomeTexture texture = (HomeTexture)sideData [5];
      String label = "The " + (side == 0 ? "left" : "right") + " side of " + id(wall, "W", walls.indexOf(wall));
      String outside = outdoorRoom != null
          ? name(id(outdoorRoom, "R", rooms.indexOf(outdoorRoom)), outdoorRoom.getName()) + ", a room outdoors," : "the outside";
      if (sideData [8] != null) {
        HomePieceOfFurniture roofPiece = ((RoofData)sideData [8]).roof.piece;
        outside = "the outside above the roof "
            + name(id(roofPiece, "F", home.getFurniture().indexOf(roofPiece)), roofPiece.getName());
      }
      HomeTexture seenOutsideMaterial = (HomeTexture)sideData [6];
      double seenOutsideFrom = ((Double)sideData [7]).doubleValue();
      if (room != null && seenOutsideMaterial != null && !isUnfinishedSpace(room)) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_OUTSIDE_FINISH_INDOORS, label + " faces "
            + name(id(room, "R", rooms.indexOf(room)), room.getName()) + " with the outside material \""
            + (seenOutsideMaterial.getName() != null ? seenOutsideMaterial.getName() : seenOutsideMaterial.getCatalogId()) + "\""
            // Above a baseboard or a finish that stops under the ceiling of the room
            + (seenOutsideFrom >= MIN_FINISH_HEIGHT ? " from " + format(seenOutsideFrom)
                + " cm above its floor, over the finish or the baseboard that stops there" : "")
            // A room without ceiling may be a porch or a deck that nothing told apart
            + (room.isCeilingVisible() ? "" : " (if this room is outdoors, modify_room with \"outdoor\":true tells it)"),
            wall, room));
      } else if (room == null && outsideHasMaterial && !isOutsideMaterial(texture) && (color != null || texture != null)
                 && insideFinishes.contains(texture != null
                        ? (Object)(texture.getName() != null ? texture.getName() : texture.getCatalogId()) : (Object)color)) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_INSIDE_FINISH_OUTDOORS, label + " faces " + outside + " with "
            + (texture != null ? "the texture \"" + (texture.getName() != null ? texture.getName() : texture.getCatalogId()) + "\""
                : String.format("the color #%06X", Integer.valueOf(color.intValue() & 0xFFFFFF)))
            + ", a finish of the rooms, where most of the outside of the home has a material of its own", wall, null));
      } else if (homePainted && color == null && texture == null) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_SIDE_UNPAINTED, label + ", which faces "
            + (room != null ? name(id(room, "R", rooms.indexOf(room)), room.getName()) : outside.replaceAll(",$", ""))
            + ", has no color and no texture", wall, room));
      }
    }
    if (homePainted) {
      for (Object [] sideData : pocketSides) {
        Wall wall = (Wall)sideData [0];
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_SIDE_UNPAINTED, "The "
            + (((Integer)sideData [1]).intValue() == 0 ? "left" : "right") + " side of " + id(wall, "W", walls.indexOf(wall))
            + ", which faces a space without room between rooms (a closet or a shaft that wasn't drawn as a room)"
            + ", has no color and no texture", wall, null));
      }
    }
  }

  private static boolean isOutdoorRoom(Home home, Room room, Map<Room, Boolean> outdoorRooms, List<Wall> homeWalls,
                                       List<HomePieceOfFurniture> slabs, List<RoofData> roofs) {
    Boolean outdoor = outdoorRooms.get(room);
    if (outdoor == null) {
      outdoor = Boolean.valueOf(isOutdoorRoom(home, room, homeWalls, slabs, roofs));
      outdoorRooms.put(room, outdoor);
    }
    return outdoor.booleanValue();
  }

  /**
   * Returns <code>true</code> if a room is a space nobody stays in, as an attic or a crawl space: a room
   * indoors that shows neither its floor nor a ceiling. The sides of walls that face it aren't seen.
   */
  /**
   * The property of a room that tells whether it's a space left as it was built: <code>true</code> for an
   * attic or a crawl space, <code>false</code> for a room people stay in, set by <code>modify_room</code>
   * with <code>"unfinished"</code>.
   */
  static final String ROOM_UNFINISHED_PROPERTY = "com.eteks.sweethome3d.unfinished";

  private static final java.util.regex.Pattern UNFINISHED_NAME =
      java.util.regex.Pattern.compile("\\b(attic|crawl ?space|crawlspace)\\b", java.util.regex.Pattern.CASE_INSENSITIVE);

  /**
   * Returns <code>true</code> if a room is a space left as it was built, as an attic or a crawl space
   * under a roof: the property {@link #ROOM_UNFINISHED_PROPERTY} if it's set, otherwise a room that shows
   * no ceiling and whose name tells it. The side of a wall that faces it may carry the finish of the
   * outside, as the side of a dormer that goes on under the roof.
   */
  static boolean isUnfinishedSpace(Room room) {
    String unfinished = room.getProperty(ROOM_UNFINISHED_PROPERTY);
    if (unfinished != null) {
      return Boolean.parseBoolean(unfinished);
    }
    return !room.isCeilingVisible() && room.getName() != null && UNFINISHED_NAME.matcher(room.getName()).find();
  }

  static boolean isVoidRoom(Room room) {
    return !room.isFloorVisible() && !room.isCeilingVisible()
        && room.getProperty(ROOM_CEILING_HEIGHT_PROPERTY) == null
        && room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY) == null;
  }

  /**
   * Returns <code>true</code> if nobody can see a side of a wall that faces no room:
   * <ul><li>a side in the body of another wall, as the side of a stub drawn at the end of a wall;</li>
   * <li>a side at the end of the cavity between two walls: 5 and 20 cm in front of its middle, the walls
   * met to the left and to the right leave less than {@value #HIDDEN_SIDE_DISTANCE} cm between them;</li>
   * <li>a side in the space under a roof, over the rooms of a level below, as the back of a knee wall:
   * at a quarter, half and three quarters of its length, a roof passes over the top of the side 15 cm in
   * front of it and still covers the space 60 cm in front of it, and a room indoors of a level below
   * lies under both places. The eave over the outside of a home has no room under it, and a side that
   * passes a roof shows over it.</li></ul>
   * No length of wall and no list of walls decides: a short wall that faces a room is judged as the others.
   */
  private static boolean isUnseenSide(Home home, Wall wall, double nx, double ny, Map<Room, Boolean> outdoorRooms,
                                      List<Wall> homeWalls, List<HomePieceOfFurniture> slabs, List<RoofData> roofs) {
    float base = getElevation(wall.getLevel());
    float top = base + Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1));
    // The walls that share a part of the height of the wall
    List<Wall> wallsBeside = new ArrayList<Wall>();
    for (Wall other : homeWalls) {
      if (other != wall && other.getLength() >= 1) {
        float otherBase = getElevation(other.getLevel());
        float otherTop = otherBase + Math.max(getWallHeight(home, other, 0), getWallHeight(home, other, 1));
        if (otherBase < top - 20 && otherTop > base + 20) {
          wallsBeside.add(other);
        }
      }
    }
    double ux = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
    double uy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
    double middleX = (wall.getXStart() + wall.getXEnd()) / 2;
    double middleY = (wall.getYStart() + wall.getYEnd()) / 2;
    // In another wall
    boolean inWall = true;
    for (float t = 0.25f; t <= 0.75f && inWall; t += 0.25f) {
      double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t + nx * (wall.getThickness() / 2 + 1);
      double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t + ny * (wall.getThickness() / 2 + 1);
      inWall = false;
      for (Wall other : wallsBeside) {
        float [][] points = other.getPoints();
        if (getBounds(points).contains(x, y) && getArea(points).contains(x, y)) {
          inWall = true;
          break;
        }
      }
    }
    if (inWall) {
      return true;
    }
    // At the end of the cavity between two walls
    boolean cavityEnd = true;
    for (int i = 0; i < 2 && cavityEnd; i++) {
      double x = middleX + nx * (wall.getThickness() / 2 + (i == 0 ? 5 : 20));
      double y = middleY + ny * (wall.getThickness() / 2 + (i == 0 ? 5 : 20));
      double reach = wall.getLength() / 2 + HIDDEN_SIDE_DISTANCE;
      double left = getDistanceToWalls(wallsBeside, x, y, -ux, -uy, reach);
      double right = getDistanceToWalls(wallsBeside, x, y, ux, uy, reach);
      cavityEnd = left + right < HIDDEN_SIDE_DISTANCE;
    }
    if (cavityEnd) {
      return true;
    }
    // Under a roof over the rooms of a level below
    if (roofs.isEmpty()) {
      return false;
    }
    for (float t = 0.25f; t <= 0.75f; t += 0.25f) {
      for (int i = 0; i < 2; i++) {
        double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t + nx * (wall.getThickness() / 2 + (i == 0 ? 15 : 60));
        double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t + ny * (wall.getThickness() / 2 + (i == 0 ? 15 : 60));
        double roofTop = getRoofTop(roofs, x, y);
        if (Double.isNaN(roofTop) || roofTop <= base
            || i == 0 && roofTop < base + getWallHeight(home, wall, t) - 5) {
          return false;
        }
        boolean roomBelow = false;
        for (Room room : home.getRooms()) {
          if (getElevation(room.getLevel()) < base - 50 && room.getPointCount() >= 3 && room.containsPoint((float)x, (float)y, 0)
              && !isOutdoorRoom(home, room, outdoorRooms, homeWalls, slabs, roofs)) {
            roomBelow = true;
            break;
          }
        }
        if (!roomBelow) {
          return false;
        }
      }
    }
    return true;
  }

  /**
   * Returns the distance from a point to the first of some walls met in a direction,
   * or <code>Double.POSITIVE_INFINITY</code> if none is met within <code>reach</code>.
   */
  private static double getDistanceToWalls(List<Wall> walls, double x, double y, double dx, double dy, double reach) {
    double distance = Double.POSITIVE_INFINITY;
    for (Wall other : walls) {
      float [][] points = other.getPoints();
      for (int i = 0; i < points.length; i++) {
        float [] next = points [(i + 1) % points.length];
        double ex = next [0] - points [i][0];
        double ey = next [1] - points [i][1];
        double denominator = dx * ey - dy * ex;
        if (Math.abs(denominator) > 1E-9) {
          double s = ((points [i][0] - x) * ey - (points [i][1] - y) * ex) / denominator;
          double r = ((points [i][0] - x) * dy - (points [i][1] - y) * dx) / denominator;
          if (s >= 0 && s <= reach && r >= 0 && r <= 1 && s < distance) {
            distance = s;
          }
        }
      }
    }
    return distance;
  }

  /**
   * Returns the elevation of the top of the highest roof over a point, or NaN.
   */
  private static double getRoofTop(List<RoofData> roofs, double x, double y) {
    double roofTop = Double.NaN;
    for (RoofData roof : roofs) {
      if (roof.bounds.contains(x, y)) {
        double top = roof.getTop(x, y);
        if (!Double.isNaN(top) && !(top <= roofTop)) {
          roofTop = top;
        }
      }
    }
    return roofTop;
  }

  /**
   * Returns the roof over which a side of a wall that faces no room shows, or <code>null</code>: at a
   * quarter, half or three quarters of its length, the highest roof 15 cm in front of the side is above
   * the floor of the wall and more than {@value #SIDE_ABOVE_ROOF} cm under its top. Such a side is the
   * wall of a taller part of the building seen from the outside over the roof of a lower part.
   */
  private static RoofData getRoofBelowSide(Home home, Wall wall, double nx, double ny, List<RoofData> roofs) {
    float base = getElevation(wall.getLevel());
    for (float t = 0.25f; t <= 0.75f; t += 0.25f) {
      double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t + nx * (wall.getThickness() / 2 + 15);
      double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t + ny * (wall.getThickness() / 2 + 15);
      RoofData highest = null;
      double roofTop = Double.NaN;
      for (RoofData roof : roofs) {
        if (roof.bounds.contains(x, y)) {
          double top = roof.getTop(x, y);
          if (!Double.isNaN(top) && !(top <= roofTop)) {
            roofTop = top;
            highest = roof;
          }
        }
      }
      if (highest != null && roofTop > base && roofTop < base + getWallHeight(home, wall, t) - SIDE_ABOVE_ROOF) {
        return highest;
      }
    }
    return null;
  }

  /**
   * Returns <code>true</code> if a side of a wall that faces no room faces a space enclosed by the rooms of
   * the home, as a closet under stairs or a shaft drawn without a room: from a point 25 cm in front of
   * the side, rooms indoors are met within {@value #OPEN_SPACE_DEPTH} cm in two at least of the three
   * directions straight ahead, to the left and to the right. The outside of a home meets rooms
   * in one of them at most, at an inside corner.
   */
  private static boolean isInsidePocket(Home home, Wall wall, double nx, double ny, Map<Room, Boolean> outdoorRooms,
                                        List<Wall> homeWalls, List<HomePieceOfFurniture> slabs, List<RoofData> roofs) {
    double ux = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
    double uy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
    double x = (wall.getXStart() + wall.getXEnd()) / 2 + nx * (wall.getThickness() / 2 + 25);
    double y = (wall.getYStart() + wall.getYEnd()) / 2 + ny * (wall.getThickness() / 2 + 25);
    double [][] directions = {{nx, ny}, {ux, uy}, {-ux, -uy}};
    int met = 0;
    for (double [] direction : directions) {
      for (double depth = 0; depth <= OPEN_SPACE_DEPTH; depth += 25) {
        Room room = getRoomAt(home, wall.getLevel(), (float)(x + direction [0] * depth), (float)(y + direction [1] * depth));
        if (room != null) {
          if (!isOutdoorRoom(home, room, outdoorRooms, homeWalls, slabs, roofs)) {
            met++;
          }
          break;
        }
      }
    }
    return met >= 2;
  }

  private static Room getRoomAt(Home home, Level level, float x, float y) {
    for (Room room : home.getRooms()) {
      if (room.getLevel() == level && room.getPointCount() >= 3 && room.containsPoint(x, y, 0)) {
        return room;
      }
    }
    return null;
  }

  // ---- Items that cross another item ----

  /**
   * Returns the list of the items that cross another item, level by level, or an empty text: furniture in
   * a wall or in another piece, doors and windows across a wall, walls that cross each other, and the
   * issues of <code>issues</code> about roofs that cross rooms, walls, doors and ceilings.
   * @param maxCount the largest count of lines returned
   */
  static String describeCrossings(Home home, List<Issue> issues, int maxCount) {
    Map<String, List<String>> crossings = new LinkedHashMap<String, List<String>>();
    for (Level level : home.getLevels()) {
      crossings.put(getLevelLabel(level), new ArrayList<String>());
    }
    List<Wall> walls = new ArrayList<Wall>(home.getWalls());
    List<Area> wallAreas = new ArrayList<Area>();
    List<Rectangle2D> wallBounds = new ArrayList<Rectangle2D>();
    for (Wall wall : walls) {
      float [][] points = wall.getPoints();
      wallAreas.add(null);
      wallBounds.add(getBounds(points));
    }
    // Walls that cross each other away from their ends
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      for (int j = 0; j < i; j++) {
        Wall other = walls.get(j);
        if (other.getLevel() == wall.getLevel() && isStraight(wall) && isStraight(other)
            && wallBounds.get(i).intersects(wallBounds.get(j)) && isCrossing(wall, other)) {
          add(crossings, wall.getLevel(), SUSPECT + id(wall, "W", i) + " crosses " + id(other, "W", j) + " away from their ends");
        }
      }
    }
    List<HomePieceOfFurniture> furniture = new ArrayList<HomePieceOfFurniture>();
    List<Area> furnitureAreas = new ArrayList<Area>();
    List<Rectangle2D> furnitureBounds = new ArrayList<Rectangle2D>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (piece.isVisible() && !(piece instanceof HomeFurnitureGroup) && !HomeTerrain.isTerrain(piece)
          && piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY) == null
          && piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) == null
          && piece.getWidth() > 0 && piece.getDepth() > 0) {
        furniture.add(piece);
        furnitureAreas.add(null);
        furnitureBounds.add(getBounds(piece.getPoints()));
      }
    }
    for (int i = 0; i < furniture.size(); i++) {
      HomePieceOfFurniture piece = furniture.get(i);
      String label = name(id(piece, "F", home.getFurniture().indexOf(piece)), piece.getName());
      float bottom = piece.getGroundElevation();
      float top = bottom + piece.getHeight();
      double surface = piece.getWidth() * piece.getDepth();
      Wall hostWall = piece.isDoorOrWindow() ? HomeDiagnostics.getClosestWall(piece, walls, HomeDiagnostics.DOOR_SNAP_DISTANCE) : null;
      for (int j = 0; j < walls.size(); j++) {
        Wall wall = walls.get(j);
        float wallBase = getElevation(wall.getLevel());
        if (wall.getLevel() != piece.getLevel() || !furnitureBounds.get(i).intersects(wallBounds.get(j))
            || top <= wallBase + 2 || bottom >= wallBase + Math.max(getWallHeight(home, wall, 0), getWallHeight(home, wall, 1)) - 2) {
          continue;
        }
        if (wall == hostWall) {
          // A door in its wall: reported if it's turned across it
          if (isStraight(wall)) {
            double wallAngle = Math.atan2(wall.getYEnd() - wall.getYStart(), wall.getXEnd() - wall.getXStart());
            double difference = Math.toDegrees(Math.abs(Math.IEEEremainder(piece.getAngle() - wallAngle, Math.PI)));
            if (difference > DOOR_ANGLE_TOLERANCE) {
              add(crossings, piece.getLevel(), SUSPECT + label + " crosses its wall " + id(wall, "W", j) + " at "
                  + format(Math.round(difference * 10) / 10.) + " degrees");
            }
          }
          continue;
        }
        if (furnitureAreas.get(i) == null) {
          furnitureAreas.set(i, getArea(piece.getPoints()));
        }
        if (wallAreas.get(j) == null) {
          wallAreas.set(j, getArea(wall.getPoints()));
        }
        Area common = new Area(furnitureAreas.get(i));
        common.intersect(wallAreas.get(j));
        if (!common.isEmpty()) {
          double commonSurface = getSurface(common);
          if (commonSurface > Math.max(100, (piece.isDoorOrWindow() ? 0.3 : 0.08) * surface)) {
            // A piece that shows on both sides of a wall passes through it: a shelf set in a wall doesn't
            int sides = 0;
            if (!piece.isDoorOrWindow()) {
              Area beyond = new Area(furnitureAreas.get(i));
              beyond.subtract(wallAreas.get(j));
              for (float [][] outline : HomeCeilingGaps.getOutlines(beyond)) {
                if (getSurface(getArea(outline)) > Math.max(100, 0.05 * surface)) {
                  sides++;
                }
              }
            }
            add(crossings, piece.getLevel(), sides >= 2 && isBuiltIn(piece)
                ? label + " is built in the wall " + id(wall, "W", j) + ", with a part of it on each side"
                : sides >= 2
                ? SUSPECT + label + " passes through the wall " + id(wall, "W", j) + ", with a part of it on each side"
                : label + " is in the wall " + id(wall, "W", j) + " over " + format(Math.round(commonSurface)) + " cm2 of the plan");
          }
        }
      }
      if (piece.isDoorOrWindow()) {
        continue;
      }
      for (int j = 0; j < i; j++) {
        HomePieceOfFurniture other = furniture.get(j);
        if (other.isDoorOrWindow() || other.getLevel() != piece.getLevel()
            || !furnitureBounds.get(i).intersects(furnitureBounds.get(j))) {
          continue;
        }
        float otherBottom = other.getGroundElevation();
        float otherTop = otherBottom + other.getHeight();
        if (Math.min(top, otherTop) - Math.max(bottom, otherBottom) <= 5) {
          continue;
        }
        if (furnitureAreas.get(i) == null) {
          furnitureAreas.set(i, getArea(piece.getPoints()));
        }
        if (furnitureAreas.get(j) == null) {
          furnitureAreas.set(j, getArea(other.getPoints()));
        }
        Area common = new Area(furnitureAreas.get(i));
        common.intersect(furnitureAreas.get(j));
        // A chair pushed under a table shares less than this with it
        if (!common.isEmpty()
            && getSurface(common) > 0.6 * Math.min(surface, other.getWidth() * other.getDepth())) {
          add(crossings, piece.getLevel(), label + " stands in "
              + name(id(other, "F", home.getFurniture().indexOf(other)), other.getName()));
        }
      }
    }
    for (Issue issue : issues) {
      switch (issue.getType()) {
        case ROOF_IN_ROOM :
        case WALL_ABOVE_ROOF :
        case CEILING_ABOVE_ROOF :
        case ROOF_AT_CEILING :
        case DOOR_THROUGH_ROOF :
          Selectable item = issue.getType() == Type.ROOF_IN_ROOM || issue.getType() == Type.ROOF_AT_CEILING
              ? issue.getOtherItem() : issue.getItem();
          add(crossings, item instanceof Room ? ((Room)item).getLevel()
              : item instanceof Wall ? ((Wall)item).getLevel()
              : item instanceof HomePieceOfFurniture ? ((HomePieceOfFurniture)item).getLevel() : null, issue.getMessage());
          break;
        default :
          break;
      }
    }
    int count = 0;
    for (List<String> lines : crossings.values()) {
      count += lines.size();
    }
    if (count == 0) {
      return "";
    }
    int suspectCount = 0;
    for (List<String> lines : crossings.values()) {
      // The suspect ones first
      List<String> sorted = new ArrayList<String>();
      for (String line : lines) {
        if (line.startsWith(SUSPECT)) {
          sorted.add(line);
          suspectCount++;
        }
      }
      for (String line : lines) {
        if (!line.startsWith(SUSPECT)) {
          sorted.add(line);
        }
      }
      lines.clear();
      lines.addAll(sorted);
    }
    StringBuilder text = new StringBuilder("Items that cross another item (").append(count).append("):");
    if (suspectCount > 0) {
      text.append(' ').append(suspectCount).append(" suspect (a piece through a wall, walls that cross, a door across its wall), ")
          .append("the others as a piece set in a wall or in another piece");
    }
    int written = 0;
    for (Map.Entry<String, List<String>> entry : crossings.entrySet()) {
      if (entry.getValue().isEmpty()) {
        continue;
      }
      text.append('\n').append(entry.getKey()).append(':');
      for (String line : entry.getValue()) {
        if (written++ < maxCount) {
          text.append("\n- ").append(line);
        }
      }
    }
    if (written > maxCount) {
      text.append("\n... and ").append(written - maxCount).append(" more");
    }
    return text.toString();
  }

  /** What starts the line of a crossing that is probably a mistake. */
  static final String SUSPECT = "suspect: ";

  /**
   * The tag of the pieces set in a wall on purpose, with a part of them on each of its sides.
   */
  static final String BUILT_IN_TAG = "built_in";

  /**
   * Returns <code>true</code> if a piece is of a kind built in a wall, as a fireplace with its firebox in
   * the wall or its chimney: it has the tag <code>built_in</code> or <code>fireplace</code>, or its name,
   * its description or its catalog id tells it's a fireplace or a chimney.
   */
  static boolean isBuiltIn(HomePieceOfFurniture piece) {
    if (HomeItemTags.hasTag(piece, BUILT_IN_TAG) || HomeItemTags.hasTag(piece, "built-in")
        || HomeItemTags.hasTag(piece, "fireplace")) {
      return true;
    }
    for (String text : new String [] {piece.getName(), piece.getDescription(), piece.getCatalogId()}) {
      if (text != null) {
        String lowerCaseText = text.toLowerCase(java.util.Locale.ENGLISH);
        if (lowerCaseText.contains("fireplace") || lowerCaseText.contains("fire place") || lowerCaseText.contains("firebox")
            || lowerCaseText.contains("chimney") || lowerCaseText.contains("built-in") || lowerCaseText.contains("built in")) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Returns the crossings of a list that are probably mistakes, <code>maxCount</code> at most.
   */
  static List<String> getSuspectCrossings(String crossings, int maxCount) {
    List<String> lines = new ArrayList<String>();
    for (String line : crossings.split("\n")) {
      if (line.startsWith("- " + SUSPECT) && lines.size() < maxCount) {
        lines.add(line.substring(2 + SUSPECT.length()));
      }
    }
    return lines;
  }

  /**
   * Returns the count of the items that cross another item.
   */
  static int countCrossings(String crossings) {
    int start = crossings.indexOf('(');
    int end = crossings.indexOf(')');
    try {
      return start >= 0 && end > start ? Integer.parseInt(crossings.substring(start + 1, end)) : 0;
    } catch (NumberFormatException ex) {
      return 0;
    }
  }

  private static String getLevelLabel(Level level) {
    return level == null ? "Home" : "Level \"" + level.getName() + "\"";
  }

  private static void add(Map<String, List<String>> crossings, Level level, String line) {
    String label = getLevelLabel(level);
    List<String> lines = crossings.get(label);
    if (lines == null) {
      lines = new ArrayList<String>();
      crossings.put(label, lines);
    }
    lines.add(line);
  }

  /**
   * Returns <code>true</code> if the middle lines of two walls cross away from the ends of both.
   */
  private static boolean isCrossing(Wall wall, Wall other) {
    double x1 = wall.getXStart();
    double y1 = wall.getYStart();
    double dx1 = wall.getXEnd() - x1;
    double dy1 = wall.getYEnd() - y1;
    double x2 = other.getXStart();
    double y2 = other.getYStart();
    double dx2 = other.getXEnd() - x2;
    double dy2 = other.getYEnd() - y2;
    double determinant = dx1 * dy2 - dy1 * dx2;
    if (Math.abs(determinant) < 1E-6 * wall.getLength() * other.getLength()
        || Math.abs(determinant) < PARALLEL_SINE * wall.getLength() * other.getLength()) {
      return false;
    }
    double t = ((x2 - x1) * dy2 - (y2 - y1) * dx2) / determinant;
    double u = ((x2 - x1) * dy1 - (y2 - y1) * dx1) / determinant;
    double margin = Math.max(wall.getThickness(), other.getThickness()) + 2;
    return t * wall.getLength() > margin && (1 - t) * wall.getLength() > margin
        && u * other.getLength() > margin && (1 - u) * other.getLength() > margin;
  }
}

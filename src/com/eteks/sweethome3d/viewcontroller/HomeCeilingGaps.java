/*
 * HomeCeilingGaps.java 28 nov. 2026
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

import java.awt.BasicStroke;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics.Issue;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics.Type;

/**
 * The gaps between the ceilings of a home: the places inside it that no ceiling covers although
 * ceilings stand on two sides of them, less than {@value #BRIDGED_WIDTH} cm apart, so the underside
 * of the roof or the sky shows there from the rooms around. A gap is typically the part of a
 * stairwell that no room covers, or a strip between a room of a level and a taller room beside it
 * where no wall goes up to their ceilings.
 * <br>What closes a place is: the ceiling of a room at any height, a slab, the floor of a room at
 * the height of the ceilings or above, a wall that goes up to them, and a room whose ceiling is
 * hidden or follows the roof on purpose.
 * <br>A gap is closed by a <em>ceiling-only</em> room: a room that shows neither its floor nor its
 * area, marked by the property {@link #CEILING_ONLY_PROPERTY}. It is a plain room for the
 * programs that don't know this property.
 * @author Sweet Home 3D contributors
 */
final class HomeCeilingGaps {
  /** The property of a room that is only a ceiling: it isn't a room of the lists and of the areas. */
  static final String CEILING_ONLY_PROPERTY = "com.eteks.sweethome3d.ceilingOnly";
  /** The widest place between two ceilings that is seen as a gap between them. */
  static final float BRIDGED_WIDTH = 200;
  /** Ceilings closer than this in height are at the same height. */
  private static final float SAME_HEIGHT = 5;
  /** How far the floor of a room above closes what is under it beyond its outline, where its walls stand. */
  private static final float UPPER_FLOOR_MARGIN = 12;
  /** A gap smaller than this, in cm2, comes from the rounding of the outlines. */
  static final float MIN_AREA = 500;
  /** A gap narrower than this comes from the rounding of the outlines. */
  static final float MIN_WIDTH = 3;

  private HomeCeilingGaps() {
    // Utility class
  }

  /**
   * A place that no ceiling covers between ceilings.
   */
  static final class Gap {
    /** The outline of the gap. */
    float [][]                 points;
    /** Its area in cm2. */
    double                     area;
    Rectangle2D                bounds;
    /** The elevation of the ceilings around it, the lowest one if they differ. */
    double                     elevation;
    boolean                    sameHeights;
    /** The level where a ceiling closes it. */
    Level                      level;
    /** The rooms whose ceilings are around it. */
    List<Room>                 rooms = new ArrayList<Room>();
    /** The rooms and the staircases under it. */
    List<Room>                 roomsUnder = new ArrayList<Room>();
    List<HomePieceOfFurniture> stairsUnder = new ArrayList<HomePieceOfFurniture>();
    /** The roof seen through it, or <code>null</code> for the sky. */
    HomePieceOfFurniture       roof;
    double                     roofElevation = Double.NaN;
  }

  /**
   * Returns <code>true</code> if a room is only a ceiling.
   */
  static boolean isCeilingOnly(Room room) {
    return "true".equalsIgnoreCase(room.getProperty(CEILING_ONLY_PROPERTY));
  }

  private static final class Patch {
    Room   room;
    Area   area;
    double elevation;
  }

  /**
   * Returns the elevation of the ceiling that a room shows, or NaN if it shows none of its own.
   */
  /**
   * Returns <code>true</code> if the ceiling of a room follows the roof over it: the room shows no flat
   * ceiling of its own where the slopes are lower, whatever the height of its flat part.
   */
  static boolean isLinedByRoof(Room room) {
    String ceiling = room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY);
    return ceiling != null && ceiling.startsWith("follow_roof");
  }

  static double getOwnCeilingElevation(Home home, Room room) {
    float floor = HomeDefects.getElevation(room.getLevel());
    double height = AssistantCeilingCommands.getCeilingHeight(room);
    if (!Double.isNaN(height)) {
      return floor + height;
    } else if (room.isCeilingVisible() && room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY) == null) {
      return floor + HomeDefects.getLevelHeight(home, room.getLevel());
    } else {
      return Double.NaN;
    }
  }

  private static Area grow(Area area, float distance) {
    Area grown = new Area(new BasicStroke(2 * distance, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10)
        .createStrokedShape(area));
    grown.add(area);
    return grown;
  }

  private static Area shrink(Area area, float distance) {
    Area shrunk = new Area(area);
    shrunk.subtract(new Area(new BasicStroke(2 * distance, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10)
        .createStrokedShape(area)));
    return shrunk;
  }

  /**
   * Returns the outlines of the parts of an area, each as a list of points.
   */
  static List<float [][]> getOutlines(Area area) {
    List<float [][]> outlines = new ArrayList<float [][]>();
    List<float []> points = new ArrayList<float []>();
    float [] coordinates = new float [6];
    for (PathIterator it = area.getPathIterator(null, 0.5); !it.isDone(); it.next()) {
      int type = it.currentSegment(coordinates);
      if (type == PathIterator.SEG_MOVETO) {
        points = new ArrayList<float []>();
        points.add(new float [] {coordinates [0], coordinates [1]});
      } else if (type == PathIterator.SEG_LINETO) {
        float [] last = points.get(points.size() - 1);
        if (Math.abs(last [0] - coordinates [0]) > 0.01f || Math.abs(last [1] - coordinates [1]) > 0.01f) {
          points.add(new float [] {coordinates [0], coordinates [1]});
        }
      } else if (type == PathIterator.SEG_CLOSE) {
        if (points.size() > 1) {
          float [] first = points.get(0);
          float [] last = points.get(points.size() - 1);
          if (Math.abs(last [0] - first [0]) <= 0.01f && Math.abs(last [1] - first [1]) <= 0.01f) {
            points.remove(points.size() - 1);
          }
        }
        if (points.size() >= 3) {
          outlines.add(points.toArray(new float [points.size()][]));
        }
      }
    }
    return outlines;
  }

  /**
   * Returns an area with its holes filled.
   */
  private static Area fill(Area area) {
    Area filled = new Area();
    for (float [][] outline : getOutlines(area)) {
      filled.add(HomeDefects.getArea(outline));
    }
    return filled;
  }

  private static double getPerimeter(float [][] points) {
    double perimeter = 0;
    for (int i = 0; i < points.length; i++) {
      float [] next = points [(i + 1) % points.length];
      perimeter += Math.hypot(next [0] - points [i][0], next [1] - points [i][1]);
    }
    return perimeter;
  }

  /**
   * Removes the points of an outline that are on the line between their neighbors.
   */
  private static float [][] simplify(float [][] points) {
    List<float []> kept = new ArrayList<float []>();
    for (int i = 0; i < points.length; i++) {
      float [] previous = points [(i + points.length - 1) % points.length];
      float [] next = points [(i + 1) % points.length];
      if (java.awt.geom.Line2D.ptSegDist(previous [0], previous [1], next [0], next [1], points [i][0], points [i][1]) > 0.05) {
        kept.add(new float [] {Math.round(points [i][0] * 10) / 10f, Math.round(points [i][1] * 10) / 10f});
      }
    }
    return kept.size() >= 3 ? kept.toArray(new float [kept.size()][]) : points;
  }

  /**
   * Returns the gaps between the ceilings of a home, the largest first.
   */
  static List<Gap> find(Home home, List<HomePieceOfFurniture> furniture, List<Wall> walls, List<Room> rooms) {
    List<Gap> gaps = new ArrayList<Gap>();
    List<Patch> patches = new ArrayList<Patch>();
    // What the building covers, and the rooms that show no ceiling of their own
    Area building = new Area();
    List<Room> openRooms = new ArrayList<Room>();
    for (Room room : rooms) {
      Level level = room.getLevel();
      if (room.getPointCount() < 3 || room.getArea() < 1 || level != null && !level.isViewable()) {
        continue;
      }
      Area area = HomeDefects.getArea(room.getPoints());
      building.add(area);
      // A ceiling that follows the roof isn't a flat one to join to the ones around it
      double elevation = isLinedByRoof(room) ? Double.NaN : getOwnCeilingElevation(home, room);
      if (Double.isNaN(elevation)) {
        openRooms.add(room);
      } else {
        Patch patch = new Patch();
        patch.room = room;
        patch.area = area;
        patch.elevation = elevation;
        patches.add(patch);
      }
    }
    if (patches.size() < 2) {
      return gaps;
    }
    for (Wall wall : walls) {
      if (wall.getLevel() == null || wall.getLevel().isViewable()) {
        building.add(HomeDefects.getArea(wall.getPoints()));
      }
    }
    building = fill(building);
    Area covered = new Area();
    for (Patch patch : patches) {
      covered.add(patch.area);
    }
    for (HomePieceOfFurniture slab : HomeDefects.getCeilingSlabs(home)) {
      covered.add(HomeDefects.getArea(slab.getPoints()));
    }
    List<HomeDefects.RoofData> roofs = null;
    // From the highest ceilings to the lowest ones
    List<Double> elevations = new ArrayList<Double>();
    for (Patch patch : patches) {
      boolean known = false;
      for (Double elevation : elevations) {
        known |= Math.abs(elevation.doubleValue() - patch.elevation) <= SAME_HEIGHT;
      }
      if (!known) {
        elevations.add(Double.valueOf(patch.elevation));
      }
    }
    Collections.sort(elevations, Collections.reverseOrder());
    Area found = new Area();
    for (Double planeElevation : elevations) {
      double plane = planeElevation.doubleValue();
      // The ceilings at this height or above, and the places between them
      Area ceilings = new Area();
      int count = 0;
      for (Patch patch : patches) {
        if (patch.elevation >= plane - SAME_HEIGHT) {
          ceilings.add(patch.area);
          count++;
        }
      }
      if (count < 2) {
        continue;
      }
      Area between = shrink(grow(ceilings, BRIDGED_WIDTH / 2), BRIDGED_WIDTH / 2);
      between.intersect(building);
      between.subtract(covered);
      between.subtract(found);
      if (between.isEmpty()) {
        continue;
      }
      for (Room room : rooms) {
        Level level = room.getLevel();
        if (room.getPointCount() < 3 || level != null && !level.isViewable()) {
          continue;
        }
        float floor = HomeDefects.getElevation(level);
        if (openRooms.contains(room) && floor < plane && floor + HomeDefects.getLevelHeight(home, level) >= plane - SAME_HEIGHT) {
          between.subtract(HomeDefects.getArea(room.getPoints()));
        } else if (room.isFloorVisible() && floor >= plane - 40) {
          // The floor of a room above closes what is under it, and under the walls around that room
          between.subtract(grow(HomeDefects.getArea(room.getPoints()), UPPER_FLOOR_MARGIN));
        }
      }
      for (Wall wall : walls) {
        Level level = wall.getLevel();
        if (level != null && !level.isViewable()) {
          continue;
        }
        float floor = HomeDefects.getElevation(level);
        float top = floor + Math.min(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1));
        if (floor <= plane + 40 && top > plane - HomeVisibleDefects.LOW_WALL_GAP) {
          // A wall that goes up to the ceilings or stands on the floor above them, with what the rounding
          // of the outlines leaves along it. A wall that stops a little under them is a defect of the wall,
          // reported as such
          between.subtract(grow(HomeDefects.getArea(wall.getPoints()), 1));
        }
      }
      for (float [][] outline : getOutlines(between)) {
        double area = HomeDefects.getSurface(HomeDefects.getArea(outline));
        if (area < MIN_AREA || 2 * area / getPerimeter(outline) < MIN_WIDTH) {
          continue;
        }
        Gap gap = new Gap();
        gap.points = simplify(outline);
        gap.area = area;
        Area gapArea = HomeDefects.getArea(outline);
        gap.bounds = gapArea.getBounds2D();
        found.add(gapArea);
        // The ceilings that touch it
        Area around = grow(gapArea, 12);
        gap.elevation = Double.NaN;
        gap.sameHeights = true;
        for (Patch patch : patches) {
          if (patch.elevation >= plane - SAME_HEIGHT && patch.area.getBounds2D().intersects(around.getBounds2D())) {
            Area touched = new Area(patch.area);
            touched.intersect(around);
            if (!touched.isEmpty()) {
              gap.rooms.add(patch.room);
              if (!Double.isNaN(gap.elevation) && Math.abs(gap.elevation - patch.elevation) > 0.5) {
                gap.sameHeights = false;
              }
              gap.elevation = Double.isNaN(gap.elevation) ? patch.elevation : Math.min(gap.elevation, patch.elevation);
            }
          }
        }
        if (gap.rooms.size() < 1) {
          continue;
        }
        // The highest level whose rooms have their ceiling at that height
        for (Patch patch : patches) {
          Level level = patch.room.getLevel();
          if (gap.rooms.contains(patch.room) && Math.abs(patch.elevation - gap.elevation) <= SAME_HEIGHT
              && (gap.level == null || level != null && level.getElevation() > gap.level.getElevation())) {
            gap.level = level;
          }
        }
        for (Patch patch : patches) {
          if (patch.elevation < plane - SAME_HEIGHT && patch.area.getBounds2D().intersects(gap.bounds)) {
            Area under = new Area(patch.area);
            under.intersect(gapArea);
            if (!under.isEmpty()) {
              gap.roomsUnder.add(patch.room);
            }
          }
        }
        for (HomePieceOfFurniture piece : furniture) {
          if (piece.isVisible() && piece.getStaircaseCutOutShape() != null
              && (piece.getLevel() == null || piece.getLevel().isViewable())
              && piece.getGroundElevation() < gap.elevation) {
            Area stairs = HomeDefects.getArea(piece.getPoints());
            stairs.intersect(gapArea);
            if (!stairs.isEmpty()) {
              gap.stairsUnder.add(piece);
            }
          }
        }
        // What shows through it
        if (roofs == null) {
          roofs = HomeDefects.getRoofs(home);
        }
        float [] center = getInsidePoint(gap.points, gapArea);
        for (HomeDefects.RoofData roof : roofs) {
          if (roof.bounds.contains(center [0], center [1])) {
            double underside = roof.getUnderside(center [0], center [1]);
            if (!Double.isNaN(underside) && underside > gap.elevation - 50
                && (Double.isNaN(gap.roofElevation) || underside < gap.roofElevation)) {
              gap.roofElevation = underside;
              gap.roof = roof.roof.piece;
            }
          }
        }
        if (gap.roof == null) {
          // A roof that isn't described by its edges
          for (HomePieceOfFurniture piece : furniture) {
            if (piece.isVisible() && (piece.getLevel() == null || piece.getLevel().isViewable())
                && (piece.getProperty(AssistantCommandExecutor.AUTO_ROOF_PROPERTY) != null
                    || piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) != null)
                && piece.getGroundElevation() + piece.getHeight() > gap.elevation
                && HomeDefects.contains(piece.getPoints(), center [0], center [1])) {
              gap.roof = piece;
              gap.roofElevation = Math.max(piece.getGroundElevation(), gap.elevation);
              break;
            }
          }
        }
        gaps.add(gap);
      }
    }
    Collections.sort(gaps, new Comparator<Gap>() {
        public int compare(Gap gap1, Gap gap2) {
          return Double.compare(gap2.area, gap1.area);
        }
      });
    return gaps;
  }

  /**
   * Returns a point inside an outline.
   */
  private static float [] getInsidePoint(float [][] points, Area area) {
    float x = 0;
    float y = 0;
    for (float [] point : points) {
      x += point [0] / points.length;
      y += point [1] / points.length;
    }
    if (area.contains(x, y)) {
      return new float [] {x, y};
    }
    // The middle of a side, a little inside
    for (int i = 0; i < points.length; i++) {
      float [] next = points [(i + 1) % points.length];
      double length = Math.hypot(next [0] - points [i][0], next [1] - points [i][1]);
      if (length > 1) {
        for (int side = -1; side <= 1; side += 2) {
          float insideX = (float)((points [i][0] + next [0]) / 2 - side * (next [1] - points [i][1]) / length * 1.5);
          float insideY = (float)((points [i][1] + next [1]) / 2 + side * (next [0] - points [i][0]) / length * 1.5);
          if (area.contains(insideX, insideY)) {
            return new float [] {insideX, insideY};
          }
        }
      }
    }
    return new float [] {x, y};
  }

  private static String describeRooms(List<Room> rooms, List<Room> homeRooms, Home home, boolean heights) {
    StringBuilder text = new StringBuilder();
    for (Room room : rooms) {
      text.append(text.length() > 0 ? ", " : "")
          .append(HomeDefects.name(HomeDefects.id(room, "R", homeRooms.indexOf(room)), room.getName()));
      if (heights) {
        text.append(" (").append(room.getLevel() != null ? room.getLevel().getName() + ", " : "")
            .append(HomeDefects.format(Math.round(getOwnCeilingElevation(home, room) * 10) / 10.)).append(" cm)");
      }
    }
    return text.toString();
  }

  /**
   * Returns a sentence about a gap.
   */
  static String describe(Gap gap, Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms) {
    StringBuilder under = new StringBuilder(describeRooms(gap.roomsUnder, rooms, home, false));
    for (HomePieceOfFurniture stairs : gap.stairsUnder) {
      under.append(under.length() > 0 ? ", " : "").append("stairs ")
          .append(HomeDefects.id(stairs, "F", furniture.indexOf(stairs)));
    }
    if (gap.roomsUnder.isEmpty()) {
      under.append(under.length() > 0 ? " (no room)" : "no room");
    }
    return HomeDefects.format(Math.round(gap.area / 100.) / 100.) + " m2 at x " + Math.round(gap.bounds.getMinX()) + "-"
        + Math.round(gap.bounds.getMaxX()) + ", y " + Math.round(gap.bounds.getMinY()) + "-" + Math.round(gap.bounds.getMaxY())
        + (gap.level != null ? " on " + gap.level.getName() : "")
        + " has no ceiling and shows "
        + (gap.roof != null
            ? "the roof " + HomeDefects.name(HomeDefects.id(gap.roof, "F", furniture.indexOf(gap.roof)), null) + " ("
              + HomeDefects.format(Math.round(gap.roofElevation)) + " cm)"
            : "the sky")
        + " between the ceilings of " + describeRooms(gap.rooms, rooms, home, true)
        + "; under it: " + under
        + ". fix_home closes it with a ceiling at " + HomeDefects.format(Math.round(gap.elevation * 10) / 10.) + " cm"
        + (gap.sameHeights ? "" : ", the lowest of the ceilings around it")
        + "; outline " + describeOutline(gap.points);
  }

  static String describeOutline(float [][] points) {
    StringBuilder text = new StringBuilder("[");
    for (int i = 0; i < points.length; i++) {
      text.append(i > 0 ? "," : "").append('[').append(HomeDefects.format(points [i][0])).append(',')
          .append(HomeDefects.format(points [i][1])).append(']');
    }
    return text.append(']').toString();
  }

  /**
   * Reports the gaps between the ceilings of a home.
   */
  static void check(Home home, List<HomePieceOfFurniture> furniture, List<Wall> walls, List<Room> rooms,
                    List<Issue> issues, int [] counts) {
    for (Gap gap : find(home, furniture, walls, rooms)) {
      HomeDiagnostics.add(issues, counts, new Issue(Type.CEILING_GAP, describe(gap, home, furniture, rooms),
          gap.rooms.get(0), null, true, (float)gap.elevation).setData(gap));
    }
  }
}

/*
 * HomeOpenDefects.java 30 nov. 2026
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
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics.Issue;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics.Type;

/**
 * Looks for what lets a visitor see out of a room where its plan shows nothing wrong: a side of a room
 * that no wall closes down to its floor, rooms drawn one over the other, and walls that end side by
 * side without meeting.
 * @author Sweet Home 3D contributors
 */
final class HomeOpenDefects {
  /** The distance between the places of a side of a room where what closes it is looked for. */
  private static final float SIDE_STEP = 10;
  /** A side open over less than this is the imprecision of a drawing. */
  private static final float MIN_OPEN_LENGTH = 20;
  /** A room open on more than this share of its outline was drawn without walls. */
  private static final float MAX_OPEN_SHARE = 0.25f;
  /** How far beyond the side of a room a wall that closes it may stand. */
  private static final float WALL_REACH = 20;
  /** The floors of rooms less than this apart continue each other, as the ones of a split level. */
  private static final float SAME_FLOOR = 30;
  /** Rooms drawn one over the other on less than this, in cm2 out of the walls, meet along a wall. */
  private static final float MIN_OVERLAP = 150;
  /** Walls that end side by side farther than this aren't meant to meet. */
  private static final float MAX_JOG = 80;
  /** Walls that run side by side farther apart than this have a room or a closet between them. */
  private static final float MAX_CAVITY = 15;

  private HomeOpenDefects() {
    // Utility class
  }

  static void check(Home home, List<HomePieceOfFurniture> furniture, List<Wall> walls, List<Room> rooms,
                    List<Issue> issues, int [] counts) {
    List<Room> finishedRooms = new ArrayList<Room>();
    for (Room room : rooms) {
      if (isFinished(home, room)) {
        finishedRooms.add(room);
      }
    }
    checkOpenSides(home, furniture, walls, rooms, finishedRooms, issues, counts);
    checkRoomOverlaps(home, rooms, issues, counts);
    checkWallJogs(home, walls, issues, counts);
    checkWallCavities(home, walls, rooms, finishedRooms, issues, counts);
  }

  private static boolean isViewable(Level level) {
    return level == null || level.isViewable();
  }

  private static String label(Room room, List<Room> rooms) {
    return HomeDefects.name(HomeDefects.id(room, "R", rooms.indexOf(room)), room.getName());
  }

  private static String wallId(Wall wall, List<Wall> walls) {
    return HomeDefects.id(wall, "W", walls.indexOf(wall));
  }

  /**
   * Returns <code>true</code> if a room is one people stay in: indoors, with a floor that shows.
   */
  private static boolean isFinished(Home home, Room room) {
    return room.getPointCount() >= 3 && room.getArea() >= 10000 && isViewable(room.getLevel()) && room.isFloorVisible()
        && !HomeCeilingGaps.isCeilingOnly(room) && !HomeDefects.isVoidRoom(room) && !HomeDefects.isOutdoorRoom(home, room);
  }

  // ---- Sides of rooms that nothing closes ----

  /**
   * Reports the parts of the sides of rooms indoors that nothing closes down to the floor: no wall,
   * no other room behind, no roof that comes down to the floor, no door, no railing, no stairs. What
   * is behind, as the space left under a roof beside a room, shows from the room.
   */
  private static void checkOpenSides(Home home, List<HomePieceOfFurniture> furniture, List<Wall> walls, List<Room> rooms,
                                     List<Room> finishedRooms, List<Issue> issues, int [] counts) {
    List<HomeDefects.RoofData> roofs = HomeDefects.getRoofs(home);
    List<Wall> viewableWalls = new ArrayList<Wall>();
    for (Wall wall : walls) {
      if (isViewable(wall.getLevel()) && wall.getLength() >= 1 && home.getWalls().contains(wall)) {
        viewableWalls.add(wall);
      }
    }
    for (Room room : finishedRooms) {
      float floor = HomeDefects.getElevation(room.getLevel());
      float [][] points = room.getPoints();
      List<Issue> roomIssues = new ArrayList<Issue>();
      double perimeter = 0;
      double openLength = 0;
      for (int i = 0; i < points.length; i++) {
        float [] start = points [i];
        float [] end = points [(i + 1) % points.length];
        double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
        perimeter += length;
        if (length < MIN_OPEN_LENGTH) {
          continue;
        }
        double ux = (end [0] - start [0]) / length;
        double uy = (end [1] - start [1]) / length;
        // Toward the outside of the room
        double nx = -uy;
        double ny = ux;
        if (room.containsPoint((float)((start [0] + end [0]) / 2 + nx * 3), (float)((start [1] + end [1]) / 2 + ny * 3), 0)) {
          nx = -nx;
          ny = -ny;
        }
        int count = (int)Math.max(1, Math.floor((length - 6) / SIDE_STEP));
        double step = (length - 6) / count;
        int runStart = -1;
        // What stands above the floor along the part that is open, if walls start higher
        float highBase = 0;
        Wall highWall = null;
        for (int j = 0; j <= count + 1; j++) {
          boolean open = false;
          if (j <= count) {
            double x = start [0] + ux * (3 + step * j);
            double y = start [1] + uy * (3 + step * j);
            Wall [] wallAbove = {null};
            open = !isClosed(home, room, rooms, furniture, viewableWalls, roofs, floor, x, y, nx, ny, wallAbove);
            if (open && wallAbove [0] != null) {
              highWall = wallAbove [0];
              highBase = Math.max(highBase, HomeDefects.getElevation(highWall.getLevel()) - floor);
            }
          }
          if (open && runStart < 0) {
            runStart = j;
            if (highWall != null && !open) {
              highWall = null;
            }
          } else if (!open && runStart >= 0) {
            double runLength = step * (j - 1 - runStart) + SIDE_STEP;
            if (runLength >= MIN_OPEN_LENGTH) {
              double x1 = start [0] + ux * Math.max(0, 3 + step * runStart - SIDE_STEP / 2);
              double y1 = start [1] + uy * Math.max(0, 3 + step * runStart - SIDE_STEP / 2);
              double x2 = start [0] + ux * Math.min(length, 3 + step * (j - 1) + SIDE_STEP / 2);
              double y2 = start [1] + uy * Math.min(length, 3 + step * (j - 1) + SIDE_STEP / 2);
              Object [] closest = getWallToExtend(room, viewableWalls, x1, y1, x2, y2);
              String message = label(room, rooms) + " is open from (" + Math.round(x1) + ", " + Math.round(y1) + ") to ("
                  + Math.round(x2) + ", " + Math.round(y2) + "), " + Math.round(Math.hypot(x2 - x1, y2 - y1)) + " cm of a side: ";
              if (highWall != null) {
                message += "the walls along it, as " + wallId(highWall, walls) + ", start " + Math.round(highBase)
                    + " cm above its floor, and nothing closes the band under them. What is behind shows from the room: add walls "
                    + "from its floor up to them (add_wall with \"level\"), or put these walls on the level of the room";
              } else {
                message += "no wall closes it and no room is behind, so what is behind shows from the room"
                    + (closest != null
                        ? ". " + wallId((Wall)closest [0], walls) + " ends " + Math.round(((Double)closest [1]).doubleValue())
                          + " cm from it: extend it (modify_wall), then fit_walls_to_roof under a roof"
                        : ": close it with a wall (add_wall), or draw the room that is behind");
              }
              Issue issue = new Issue(Type.ROOM_OPEN_SIDE, message, room, closest != null ? (Wall)closest [0] : highWall);
              if (highWall != null) {
                HomeDiagnostics.add(issues, counts, issue);
              } else {
                roomIssues.add(issue);
                openLength += runLength;
              }
            }
            runStart = -1;
            highWall = null;
            highBase = 0;
          }
        }
      }
      // A room without walls along a good part of its outline is a space drawn without them, as a porch or
      // a yard: it has no hole to close
      if (openLength <= MAX_OPEN_SHARE * perimeter) {
        for (Issue issue : roomIssues) {
          HomeDiagnostics.add(issues, counts, issue);
        }
      }
    }
  }

  /**
   * Returns <code>true</code> if something closes the side of a room at a point of it.
   * @param nx,ny     the direction that leaves the room there
   * @param wallAbove receives a wall of another level that runs there and starts above the floor of the room
   */
  private static boolean isClosed(Home home, Room room, List<Room> rooms, List<HomePieceOfFurniture> furniture,
                                  List<Wall> walls, List<HomeDefects.RoofData> roofs, float floor,
                                  double x, double y, double nx, double ny, Wall [] wallAbove) {
    // A wall, at the side or a little behind it
    for (Wall wall : walls) {
      boolean sameLevel = wall.getLevel() == room.getLevel();
      float base = HomeDefects.getElevation(wall.getLevel());
      for (float reach = -4; reach <= WALL_REACH; reach += 4) {
        if (wall.containsPoint((float)(x + nx * reach), (float)(y + ny * reach), 1)) {
          if (sameLevel) {
            return true;
          }
          double top = base + Math.max(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1));
          if (base <= floor + 5 && top >= floor + 30) {
            return true;
          } else if (base > floor + 5 && base < floor + 150) {
            wallAbove [0] = wall;
          }
          break;
        }
      }
    }
    // A room behind, at its level or at one that continues it. A space nobody stays in, as an attic or a
    // crawl space, isn't meant to be seen: a wall closes it
    for (Room other : rooms) {
      if (other == room || other.getPointCount() < 3 || !isViewable(other.getLevel())) {
        continue;
      }
      float otherFloor = HomeDefects.getElevation(other.getLevel());
      boolean continues = (other.getLevel() == room.getLevel() || Math.abs(otherFloor - floor) <= SAME_FLOOR)
          && !HomeDefects.isVoidRoom(other);
      // A room below with no ceiling under this floor: the room overlooks it, as from a landing
      boolean overlooked = false;
      if (!continues && otherFloor < floor - SAME_FLOOR && !HomeDefects.isVoidRoom(other) && !HomeCeilingGaps.isCeilingOnly(other)) {
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, other);
        overlooked = Double.isNaN(ceiling) ? otherFloor + HomeDefects.getLevelHeight(home, other.getLevel()) > floor + 50
            : ceiling > floor + 50;
      }
      if (continues || overlooked) {
        for (float reach = 5; reach <= WALL_REACH + 20; reach += 5) {
          if (other.containsPoint((float)(x + nx * reach), (float)(y + ny * reach), 0)) {
            return true;
          }
        }
      }
    }
    // A roof that comes down to the floor
    for (HomeDefects.RoofData roof : roofs) {
      for (float reach = 0; reach <= WALL_REACH; reach += 10) {
        double underside = roof.getUnderside(x + nx * reach, y + ny * reach);
        if (!Double.isNaN(underside) && underside > floor - 30 && underside <= floor + 8) {
          return true;
        }
      }
    }
    // The front or a side of a dormer, which are walls of its roof
    for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
      if (!isViewable(roof.piece.getLevel()) || roof.model.getDormerCount() == 0) {
        continue;
      }
      for (AssistantRoofGeometry.Part part : roof.model.getGeometry().getParts()) {
        double [][] polygon = part.isDormer() ? part.getPolygon() : null;
        for (int k = 0; polygon != null && k < polygon.length; k++) {
          double [] point = polygon [k];
          double [] next = polygon [(k + 1) % polygon.length];
          for (float reach = 0; reach <= WALL_REACH; reach += 5) {
            if (java.awt.geom.Line2D.ptSegDist(point [0], point [1], next [0], next [1], x + nx * reach, y + ny * reach) <= 4) {
              return true;
            }
          }
        }
      }
    }
    // A door or a window in no wall, a railing, a fence, stairs
    for (HomePieceOfFurniture piece : furniture) {
      if (piece.isVisible() && isViewable(piece.getLevel())
          && (piece.isDoorOrWindow() || piece.getStaircaseCutOutShape() != null
              || piece.getProperty(AssistantRailingCommands.RAILING_PROPERTY) != null
              || piece.getProperty(AssistantFenceCommands.FENCE_PROPERTY) != null)
          && piece.getGroundElevation() <= floor + 110 && piece.getGroundElevation() + piece.getHeight() >= floor + 20) {
        for (float reach = -5; reach <= WALL_REACH; reach += 5) {
          if (piece.containsPoint((float)(x + nx * reach), (float)(y + ny * reach), 3)) {
            return true;
          }
        }
      }
    }
    return false;
  }

  /**
   * Returns the wall of the level of a room that runs in line with an open part of one of its sides and
   * ends less than 1 m from it, with that distance, or <code>null</code>.
   */
  private static Object [] getWallToExtend(Room room, List<Wall> walls, double x1, double y1, double x2, double y2) {
    double length = Math.hypot(x2 - x1, y2 - y1);
    double ux = (x2 - x1) / length;
    double uy = (y2 - y1) / length;
    Wall closest = null;
    double closestDistance = 100;
    for (Wall wall : walls) {
      if (wall.getLevel() != room.getLevel() || wall.getLength() < 5) {
        continue;
      }
      double wx = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
      double wy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
      if (Math.abs(ux * wy - uy * wx) > 0.17) {
        continue;
      }
      for (int end = 0; end < 2; end++) {
        double ex = end == 0 ? wall.getXStart() : wall.getXEnd();
        double ey = end == 0 ? wall.getYStart() : wall.getYEnd();
        // Beside the line of the side by less than the wall and its reach, and before or after the open part
        double lateral = Math.abs((ex - x1) * uy - (ey - y1) * ux);
        double along = (ex - x1) * ux + (ey - y1) * uy;
        double distance = along < 0 ? -along : along > length ? along - length : 0;
        if (lateral <= wall.getThickness() / 2 + WALL_REACH && distance < closestDistance) {
          closestDistance = distance;
          closest = wall;
        }
      }
    }
    return closest != null ? new Object [] {closest, Double.valueOf(closestDistance)} : null;
  }

  // ---- Rooms drawn one over the other ----

  static double getSurface(Area area) {
    double surface = 0;
    double [] coordinates = new double [6];
    double startX = 0;
    double startY = 0;
    double x = 0;
    double y = 0;
    for (PathIterator it = area.getPathIterator(null, 0.5); !it.isDone(); it.next()) {
      switch (it.currentSegment(coordinates)) {
        case PathIterator.SEG_MOVETO :
          startX = x = coordinates [0];
          startY = y = coordinates [1];
          break;
        case PathIterator.SEG_LINETO :
          surface += x * coordinates [1] - coordinates [0] * y;
          x = coordinates [0];
          y = coordinates [1];
          break;
        case PathIterator.SEG_CLOSE :
          surface += x * startY - startX * y;
          x = startX;
          y = startY;
          break;
      }
    }
    return Math.abs(surface) / 2;
  }

  /**
   * Reports the rooms of a level whose floors show and are drawn one over the other: both floors and
   * both ceilings are drawn there, and the one of a room shows in the other one.
   */
  private static void checkRoomOverlaps(Home home, List<Room> rooms, List<Issue> issues, int [] counts) {
    List<Room> drawn = new ArrayList<Room>();
    List<Area> areas = new ArrayList<Area>();
    for (Room room : rooms) {
      if (room.getPointCount() >= 3 && isViewable(room.getLevel()) && room.isFloorVisible() && !HomeCeilingGaps.isCeilingOnly(room)
          && home.getRooms().contains(room)) {
        drawn.add(room);
        areas.add(HomeDefects.getArea(room.getPoints()));
      }
    }
    java.util.Map<Level, Area> wallAreas = new java.util.HashMap<Level, Area>();
    for (int i = 0; i < drawn.size(); i++) {
      for (int j = i + 1; j < drawn.size(); j++) {
        Room room = drawn.get(i);
        Room other = drawn.get(j);
        if (room.getLevel() != other.getLevel() || !areas.get(i).getBounds2D().intersects(areas.get(j).getBounds2D())) {
          continue;
        }
        Area common = new Area(areas.get(i));
        common.intersect(areas.get(j));
        if (common.isEmpty()) {
          continue;
        }
        // In the body of the walls of the level, nothing of it shows
        Area levelWalls = wallAreas.get(room.getLevel());
        if (levelWalls == null) {
          levelWalls = new Area();
          for (Wall wall : home.getWalls()) {
            if (wall.getLevel() == room.getLevel()) {
              levelWalls.add(HomeDefects.getArea(wall.getPoints()));
            }
          }
          wallAreas.put(room.getLevel(), levelWalls);
        }
        common.subtract(levelWalls);
        if (common.isEmpty()) {
          continue;
        }
        double surface = getSurface(common);
        Rectangle2D bounds = common.getBounds2D();
        // Along a wall, the outlines of two rooms may cross by the imprecision of a drawing
        double width = surface / Math.max(1, Math.max(bounds.getWidth(), bounds.getHeight()));
        if (surface < MIN_OVERLAP || width < 1) {
          continue;
        }
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        double otherCeiling = HomeCeilingGaps.getOwnCeilingElevation(home, other);
        boolean strip = width < 12;
        HomeDiagnostics.add(issues, counts, new Issue(Type.ROOMS_OVERLAP, label(room, rooms) + " and " + label(other, rooms)
            + " are drawn one over the other on " + Math.round(surface / 100.) / 100. + " m2, at x "
            + Math.round(bounds.getMinX()) + "-" + Math.round(bounds.getMaxX()) + ", y " + Math.round(bounds.getMinY()) + "-"
            + Math.round(bounds.getMaxY())
            + (strip ? ", a strip about " + Math.round(width) + " cm wide beyond the wall between them: the outline of one goes through that wall, and its "
                  + (!Double.isNaN(ceiling) && !Double.isNaN(otherCeiling) && Math.abs(ceiling - otherCeiling) > 1
                      ? "ceiling, at another height, shows in the other one" : "floor and its ceiling are drawn in the other one")
                : ": the floor of one shows in the other one")
            + ". Bring the outline of one back to its side of the wall (modify_room with \"points\")", room, other));
      }
    }
  }

  // ---- Walls that end side by side ----

  /**
   * Reports the walls of a level that end side by side without meeting: two walls in the same direction,
   * one continuing the other one beside its line, farther apart than their thickness. The step between
   * them is open on all their height.
   */
  private static void checkWallJogs(Home home, List<Wall> walls, List<Issue> issues, int [] counts) {
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!home.getWalls().contains(wall) || !isViewable(wall.getLevel()) || wall.getLength() < 20 || wall.getArcExtent() != null) {
        continue;
      }
      double ux = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
      double uy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
      for (int j = i + 1; j < walls.size(); j++) {
        Wall other = walls.get(j);
        if (!home.getWalls().contains(other) || other.getLevel() != wall.getLevel() || other.getLength() < 20
            || other.getArcExtent() != null) {
          continue;
        }
        double vx = (other.getXEnd() - other.getXStart()) / other.getLength();
        double vy = (other.getYEnd() - other.getYStart()) / other.getLength();
        if (Math.abs(ux * vy - uy * vx) > 0.17) {
          continue;
        }
        for (int end = 0; end < 2; end++) {
          double ex = end == 0 ? wall.getXStart() : wall.getXEnd();
          double ey = end == 0 ? wall.getYStart() : wall.getYEnd();
          // The direction the wall goes to from this end
          double away = end == 0 ? 1 : -1;
          for (int otherEnd = 0; otherEnd < 2; otherEnd++) {
            double fx = otherEnd == 0 ? other.getXStart() : other.getXEnd();
            double fy = otherEnd == 0 ? other.getYStart() : other.getYEnd();
            double otherAway = (otherEnd == 0 ? 1 : -1) * (ux * vx + uy * vy);
            double along = (fx - ex) * ux + (fy - ey) * uy;
            double lateral = Math.abs((fx - ex) * uy - (fy - ey) * ux);
            double thickness = (wall.getThickness() + other.getThickness()) / 2;
            // One goes on where the other one stops, beside it
            if (away * otherAway >= 0 || Math.abs(along) > Math.max(wall.getThickness(), other.getThickness()) / 2 + 2
                || lateral <= thickness + 1 || lateral > MAX_JOG) {
              continue;
            }
            // Nothing between them: no wall across the step
            boolean closed = false;
            for (Wall third : walls) {
              if (third != wall && third != other && third.getLevel() == wall.getLevel() && home.getWalls().contains(third)) {
                for (double ratio = 0.3; ratio <= 0.71 && !closed; ratio += 0.2) {
                  closed = third.containsPoint((float)(ex + (fx - ex) * ratio), (float)(ey + (fy - ey) * ratio), 1);
                }
              }
              if (closed) {
                break;
              }
            }
            if (!closed) {
              HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_JOG_OPEN, wallId(wall, walls) + " and " + wallId(other, walls)
                  + " end side by side at (" + Math.round(ex) + ", " + Math.round(ey) + ") and (" + Math.round(fx) + ", " + Math.round(fy)
                  + "), " + HomeDefects.format(Math.round(lateral * 10) / 10.) + " cm apart: a slot "
                  + HomeDefects.format(Math.round((lateral - thickness) * 10) / 10.)
                  + " cm wide is open between them on all their height. Close it with a wall between these two points (add_wall)",
                  wall, other));
            }
          }
        }
      }
    }
  }

  // ---- Walls that run side by side ----

  /**
   * Reports the gaps between two walls of a level that run side by side a few centimeters apart, where
   * such a gap opens on a room indoors: at the end of one of the walls, no wall crosses it, and what is
   * between and behind them shows from the room.
   */
  private static void checkWallCavities(Home home, List<Wall> walls, List<Room> rooms, List<Room> finishedRooms,
                                        List<Issue> issues, int [] counts) {
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!home.getWalls().contains(wall) || !isViewable(wall.getLevel()) || wall.getLength() < 20 || wall.getArcExtent() != null) {
        continue;
      }
      double ux = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
      double uy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
      for (int j = 0; j < walls.size(); j++) {
        Wall other = walls.get(j);
        if (other == wall || !home.getWalls().contains(other) || other.getLevel() != wall.getLevel() || other.getLength() < 20
            || other.getArcExtent() != null) {
          continue;
        }
        double vx = (other.getXEnd() - other.getXStart()) / other.getLength();
        double vy = (other.getYEnd() - other.getYStart()) / other.getLength();
        if (Math.abs(ux * vy - uy * vx) > 0.05) {
          continue;
        }
        // Where the other wall is beside this one, along it and across
        double otherStart = (other.getXStart() - wall.getXStart()) * ux + (other.getYStart() - wall.getYStart()) * uy;
        double otherEnd = (other.getXEnd() - wall.getXStart()) * ux + (other.getYEnd() - wall.getYStart()) * uy;
        double across = (other.getXStart() - wall.getXStart()) * -uy + (other.getYStart() - wall.getYStart()) * ux;
        double gap = Math.abs(across) - (wall.getThickness() + other.getThickness()) / 2;
        if (gap < 1 || gap > MAX_CAVITY) {
          continue;
        }
        double from = Math.max(0, Math.min(otherStart, otherEnd));
        double to = Math.min(wall.getLength(), Math.max(otherStart, otherEnd));
        if (to - from < 20) {
          continue;
        }
        // The ends of this wall where the other one goes on beside it: the gap between them opens there
        for (int end = 0; end < 2; end++) {
          double along = end == 0 ? 0 : wall.getLength();
          if (end == 0 ? from > 0.5 : to < wall.getLength() - 0.5) {
            continue;
          }
          double outward = end == 0 ? -1 : 1;
          double side = Math.signum(across);
          // The middle of the gap, at the face of the end of this wall
          double middle = wall.getThickness() / 2 + gap / 2;
          double mouthX = wall.getXStart() + ux * along - uy * side * middle;
          double mouthY = wall.getYStart() + uy * along + ux * side * middle;
          boolean closed = false;
          for (Wall third : walls) {
            if (third != wall && third != other && third.getLevel() == wall.getLevel() && home.getWalls().contains(third)) {
              for (double reach = -4; reach <= 12 && !closed; reach += 4) {
                closed = third.containsPoint((float)(mouthX + ux * outward * reach), (float)(mouthY + uy * outward * reach), 0.5f);
              }
            }
            if (closed) {
              break;
            }
          }
          if (closed) {
            continue;
          }
          Room opened = null;
          for (Room room : finishedRooms) {
            if (room.getLevel() == wall.getLevel() || Math.abs(HomeDefects.getElevation(room.getLevel())
                    - HomeDefects.getElevation(wall.getLevel())) <= 150) {
              for (double reach = 6; reach <= 24 && opened == null; reach += 6) {
                if (room.containsPoint((float)(mouthX + ux * outward * reach), (float)(mouthY + uy * outward * reach), 6)) {
                  opened = room;
                }
              }
            }
            if (opened != null) {
              break;
            }
          }
          if (opened != null) {
            HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_CAVITY_OPEN, wallId(wall, walls) + " and " + wallId(other, walls)
                + " run side by side " + HomeDefects.format(Math.round(gap * 10) / 10.) + " cm apart, and the gap between them is open at ("
                + Math.round(mouthX) + ", " + Math.round(mouthY) + "), where " + wallId(wall, walls) + " ends, on " + label(opened, rooms)
                + ": what is between and behind them shows from that room on all their height. Close it with a wall across the gap "
                + "(add_wall), or lengthen the wall that meets " + wallId(wall, walls) + " there up to " + wallId(other, walls),
                wall, other));
          }
        }
      }
    }
  }
}

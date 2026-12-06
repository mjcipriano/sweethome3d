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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
  /** A wall of a dormer closes a room down to its floor where the roof it stands on is no higher than this above the floor. */
  private static final float DORMER_WALL_FOOT = 15;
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
    checkCeilingsThroughWalls(home, walls, rooms, issues, counts);
    checkCeilingSeams(home, walls, rooms, issues, counts);
    checkWallSeams(home, walls, issues, counts);
    Map<Level, LevelPlan> plans = new HashMap<Level, LevelPlan>();
    checkWallJogs(home, walls, finishedRooms, plans, issues, counts);
    checkWallCavities(home, walls, rooms, finishedRooms, plans, issues, counts);
  }

  // ---- What the space between walls leads to ----

  /**
   * The walls of a level and the rooms people stay in there, drawn as an image where the space
   * that no wall takes is followed from a point.
   */
  private static final class LevelPlan {
    /** The number of cm2 of a room that the space between walls must reach to be open on it. */
    private static final double MIN_ROOM_AREA = 200;

    private final double  scale;
    private final double  minX;
    private final double  minY;
    private final int     width;
    private final int     height;
    private final byte [] walls;
    private final byte [] rooms;

    LevelPlan(Home home, Level level, List<Wall> walls, List<Room> finishedRooms) {
      Rectangle2D bounds = null;
      List<Wall> levelWalls = new ArrayList<Wall>();
      for (Wall wall : walls) {
        if (wall.getLevel() == level && home.getWalls().contains(wall)) {
          levelWalls.add(wall);
          for (float [] point : wall.getPoints()) {
            if (bounds == null) {
              bounds = new Rectangle2D.Double(point [0], point [1], 0, 0);
            } else {
              bounds.add(point [0], point [1]);
            }
          }
        }
      }
      if (bounds == null) {
        bounds = new Rectangle2D.Double();
      }
      // The space around the walls is the outside
      double margin = 60;
      this.minX = bounds.getMinX() - margin;
      this.minY = bounds.getMinY() - margin;
      double size = Math.max(bounds.getWidth(), bounds.getHeight()) + 2 * margin;
      this.scale = Math.min(2, 5000 / size);
      this.width = Math.max(1, (int)Math.ceil((bounds.getWidth() + 2 * margin) * this.scale));
      this.height = Math.max(1, (int)Math.ceil((bounds.getHeight() + 2 * margin) * this.scale));
      BufferedImage wallsImage = new BufferedImage(this.width, this.height, BufferedImage.TYPE_BYTE_GRAY);
      Graphics2D g2D = wallsImage.createGraphics();
      g2D.scale(this.scale, this.scale);
      g2D.translate(-this.minX, -this.minY);
      g2D.setColor(Color.WHITE);
      // A hair thicker, as walls that only touch leave no way between them
      g2D.setStroke(new BasicStroke(0.6f));
      for (Wall wall : levelWalls) {
        Path2D path = getPath(wall.getPoints());
        g2D.fill(path);
        g2D.draw(path);
      }
      g2D.dispose();
      this.walls = ((DataBufferByte)wallsImage.getRaster().getDataBuffer()).getData();
      BufferedImage roomsImage = new BufferedImage(this.width, this.height, BufferedImage.TYPE_BYTE_GRAY);
      g2D = roomsImage.createGraphics();
      g2D.scale(this.scale, this.scale);
      g2D.translate(-this.minX, -this.minY);
      float elevation = HomeDefects.getElevation(level);
      for (Room room : finishedRooms) {
        if (room.getLevel() == level || Math.abs(HomeDefects.getElevation(room.getLevel()) - elevation) <= 150) {
          Path2D path = getPath(room.getPoints());
          g2D.setColor(Color.WHITE);
          g2D.fill(path);
        }
      }
      // The edge of a room isn't a place of that room: its outline may run in the wall or a little beyond it
      g2D.setColor(Color.BLACK);
      g2D.setStroke(new BasicStroke(6));
      for (Room room : finishedRooms) {
        if (room.getLevel() == level || Math.abs(HomeDefects.getElevation(room.getLevel()) - elevation) <= 150) {
          g2D.draw(getPath(room.getPoints()));
        }
      }
      g2D.dispose();
      this.rooms = ((DataBufferByte)roomsImage.getRaster().getDataBuffer()).getData();
    }

    private static Path2D getPath(float [][] points) {
      Path2D path = new Path2D.Float();
      for (int i = 0; i < points.length; i++) {
        if (i == 0) {
          path.moveTo(points [i][0], points [i][1]);
        } else {
          path.lineTo(points [i][0], points [i][1]);
        }
      }
      path.closePath();
      return path;
    }

    /**
     * Returns <code>true</code> if the space that no wall takes around a point leads to a room
     * or to the outside of the walls of the level, and <code>false</code> if walls enclose it.
     */
    boolean isOpen(double x, double y) {
      int startX = (int)Math.round((x - this.minX) * this.scale);
      int startY = (int)Math.round((y - this.minY) * this.scale);
      if (startX < 0 || startY < 0 || startX >= this.width || startY >= this.height) {
        return true;
      }
      int start = -1;
      // The point itself, or the free place the closest to it
      for (int radius = 0; radius <= 2 && start < 0; radius++) {
        for (int dy = -radius; dy <= radius && start < 0; dy++) {
          for (int dx = -radius; dx <= radius && start < 0; dx++) {
            int px = startX + dx;
            int py = startY + dy;
            if (px >= 0 && py >= 0 && px < this.width && py < this.height && this.walls [py * this.width + px] == 0) {
              start = py * this.width + px;
            }
          }
        }
      }
      if (start < 0) {
        return false;
      }
      boolean [] visited = new boolean [this.width * this.height];
      int [] queue = new int [this.width * this.height];
      int head = 0;
      int tail = 0;
      queue [tail++] = start;
      visited [start] = true;
      double roomPixels = MIN_ROOM_AREA * this.scale * this.scale;
      int inRoom = 0;
      while (head < tail) {
        int pixel = queue [head++];
        int px = pixel % this.width;
        int py = pixel / this.width;
        if (px == 0 || py == 0 || px == this.width - 1 || py == this.height - 1) {
          return true;
        }
        if (this.rooms [pixel] != 0 && ++inRoom >= roomPixels) {
          return true;
        }
        for (int direction = 0; direction < 4; direction++) {
          int next = direction == 0 ? pixel - 1 : direction == 1 ? pixel + 1 : direction == 2 ? pixel - this.width : pixel + this.width;
          if (!visited [next] && this.walls [next] == 0) {
            visited [next] = true;
            queue [tail++] = next;
          }
        }
      }
      return false;
    }
  }

  /**
   * Returns <code>true</code> if the space between walls at a point of a level leads to a room or to the outside.
   */
  private static boolean isOpenSpace(Home home, Level level, List<Wall> walls, List<Room> finishedRooms,
                                     Map<Level, LevelPlan> plans, double x, double y) {
    LevelPlan plan = plans.get(level);
    if (plan == null) {
      plan = new LevelPlan(home, level, walls, finishedRooms);
      plans.put(level, plan);
    }
    return plan.isOpen(x, y);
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
    // The front or a side of a dormer, which are walls of its roof. They stand on the roof: where the roof is
    // above the floor under them, the space under the roof beside the dormer shows between the floor and the roof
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
              double underside = roof.elevation + roof.model.getGeometry().getUndersideHeight(x, y);
              if (Double.isNaN(underside) || underside <= floor + DORMER_WALL_FOOT) {
                return true;
              }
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
              || piece.getProperty(AssistantStairCommands.PART_PROPERTY) != null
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

  /** Walls in line that end farther apart than this aren't meant to meet. */
  private static final float MAX_WALL_SEAM = 2.5f;

  /**
   * Returns the ends of two walls in line that face each other a hair apart, as {x and y of the end of
   * <code>wall</code>, x and y of the end of <code>other</code>, 0 or 1 for the start or the end of
   * <code>wall</code>}, or <code>null</code>: both walls are straight, run in the same direction less than
   * a centimeter beside each other's line, and one stops from 0.05 to 2.5 cm before the other one starts.
   */
  static double [] getWallSeam(Wall wall, Wall other) {
    if (wall.getLength() < 10 || other.getLength() < 10
        || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0
        || other.getArcExtent() != null && other.getArcExtent().floatValue() != 0) {
      return null;
    }
    double ux = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
    double uy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
    double vx = (other.getXEnd() - other.getXStart()) / other.getLength();
    double vy = (other.getYEnd() - other.getYStart()) / other.getLength();
    if (Math.abs(ux * vy - uy * vx) > 0.02) {
      return null;
    }
    for (int end = 0; end < 2; end++) {
      double ex = end == 0 ? wall.getXStart() : wall.getXEnd();
      double ey = end == 0 ? wall.getYStart() : wall.getYEnd();
      // Away from the wall, beyond that end
      double outward = end == 0 ? -1 : 1;
      for (int otherEnd = 0; otherEnd < 2; otherEnd++) {
        double fx = otherEnd == 0 ? other.getXStart() : other.getXEnd();
        double fy = otherEnd == 0 ? other.getYStart() : other.getYEnd();
        double along = ((fx - ex) * ux + (fy - ey) * uy) * outward;
        double lateral = Math.abs((fx - ex) * -uy + (fy - ey) * ux);
        // The other wall goes on from there, away from this one
        double otherAway = (otherEnd == 0 ? 1 : -1) * (ux * vx + uy * vy) * outward;
        if (along >= 0.05 && along <= MAX_WALL_SEAM && lateral <= 1 && otherAway > 0) {
          return new double [] {ex, ey, fx, fy, end};
        }
      }
    }
    return null;
  }

  /**
   * Reports the walls of different levels that stand in line side by side and end a hair apart: the walls
   * of a level are joined by the check of their ends, but a wall two stories high and the wall of the level
   * above that goes on from it aren't, and a line shows between them where both rise.
   */
  private static void checkWallSeams(Home home, List<Wall> walls, List<Issue> issues, int [] counts) {
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!home.getWalls().contains(wall) || !isViewable(wall.getLevel())) {
        continue;
      }
      float base = HomeDefects.getElevation(wall.getLevel());
      float top = base + Math.max(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1));
      for (int j = i + 1; j < walls.size(); j++) {
        Wall other = walls.get(j);
        if (other.getLevel() == wall.getLevel() || !home.getWalls().contains(other) || !isViewable(other.getLevel())) {
          continue;
        }
        float otherBase = HomeDefects.getElevation(other.getLevel());
        float otherTop = otherBase + Math.max(HomeDefects.getWallHeight(home, other, 0), HomeDefects.getWallHeight(home, other, 1));
        // Side by side over 30 cm of their height at least
        if (Math.min(top, otherTop) - Math.max(base, otherBase) < 30) {
          continue;
        }
        double [] seam = getWallSeam(wall, other);
        if (seam != null) {
          // The shorter wall is the one to lengthen
          boolean moveOther = other.getLength() <= wall.getLength();
          HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_SEAM, wallId(wall, walls) + " and " + wallId(other, walls)
              + ", walls of two levels in line, end " + HomeDefects.format(Math.max(0.1, Math.round(Math.hypot(seam [2] - seam [0], seam [3] - seam [1]) * 10) / 10.))
              + " cm apart at (" + Math.round(seam [0]) + ", " + Math.round(seam [1]) + "), where both rise from "
              + Math.round(Math.max(base, otherBase)) + " to " + Math.round(Math.min(top, otherTop))
              + " cm: a line shows between them. Give them the same end (modify_wall with \"x1\", \"y1\" or \"x2\", \"y2\", or fix_home)",
              moveOther ? other : wall, moveOther ? wall : other));
        }
      }
    }
  }

  /** Sides of rooms closer than this meet. */
  private static final float MIN_SEAM = 0.1f;
  /** Sides of rooms farther apart than this leave a gap that the check of the ceilings reports. */
  private static final float MAX_SEAM = 4;

  /**
   * A slit between the sides of two rooms: the room and the side to move, the side of the other room it
   * runs along, how far apart they are and where.
   */
  static final class Seam {
    Room      room;
    int       side;
    Room      other;
    int       otherSide;
    double    distance;
    double [] from;
    double [] to;
  }

  /**
   * Returns the slits between the rooms of a level whose ceilings are at the same height: sides that run
   * along each other a hair apart over 30 cm or more, with no wall between them. Their floors and their
   * ceilings stop at their sides, and a line shows between them.
   */
  static List<Seam> getCeilingSeams(Home home, List<Room> rooms) {
    List<Seam> seams = new ArrayList<Seam>();
    List<Room> drawn = new ArrayList<Room>();
    List<Double> ceilings = new ArrayList<Double>();
    for (Room room : rooms) {
      if (room.getPointCount() >= 3 && isViewable(room.getLevel()) && home.getRooms().contains(room)
          && (room.isCeilingVisible() || room.isFloorVisible()) && !HomeDefects.isVoidRoom(room)) {
        drawn.add(room);
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        ceilings.add(Double.valueOf(Double.isNaN(ceiling)
            ? HomeDefects.getElevation(room.getLevel()) + HomeDefects.getLevelHeight(home, room.getLevel()) : ceiling));
      }
    }
    for (int i = 0; i < drawn.size(); i++) {
      Room room = drawn.get(i);
      float [][] points = room.getPoints();
      Rectangle2D bounds = HomeDefects.getArea(points).getBounds2D();
      bounds.setRect(bounds.getX() - MAX_SEAM, bounds.getY() - MAX_SEAM, bounds.getWidth() + 2 * MAX_SEAM, bounds.getHeight() + 2 * MAX_SEAM);
      for (int j = i + 1; j < drawn.size(); j++) {
        Room other = drawn.get(j);
        if (other.getLevel() != room.getLevel() || Math.abs(ceilings.get(i).doubleValue() - ceilings.get(j).doubleValue()) > 0.5) {
          continue;
        }
        float [][] otherPoints = other.getPoints();
        if (!bounds.intersects(HomeDefects.getArea(otherPoints).getBounds2D())) {
          continue;
        }
        for (int side = 0; side < points.length; side++) {
          float [] start = points [side];
          float [] end = points [(side + 1) % points.length];
          double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
          if (length < 30) {
            continue;
          }
          double ux = (end [0] - start [0]) / length;
          double uy = (end [1] - start [1]) / length;
          for (int otherSide = 0; otherSide < otherPoints.length; otherSide++) {
            float [] otherStart = otherPoints [otherSide];
            float [] otherEnd = otherPoints [(otherSide + 1) % otherPoints.length];
            double otherLength = Math.hypot(otherEnd [0] - otherStart [0], otherEnd [1] - otherStart [1]);
            if (otherLength < 30
                || Math.abs(ux * (otherEnd [1] - otherStart [1]) - uy * (otherEnd [0] - otherStart [0])) / otherLength > 0.02) {
              continue;
            }
            // Where the other side is along this one, and how far from it
            double t1 = (otherStart [0] - start [0]) * ux + (otherStart [1] - start [1]) * uy;
            double t2 = (otherEnd [0] - start [0]) * ux + (otherEnd [1] - start [1]) * uy;
            double from = Math.max(0, Math.min(t1, t2));
            double to = Math.min(length, Math.max(t1, t2));
            double distance1 = (otherStart [0] - start [0]) * -uy + (otherStart [1] - start [1]) * ux;
            double distance2 = (otherEnd [0] - start [0]) * -uy + (otherEnd [1] - start [1]) * ux;
            double distance = (distance1 + distance2) / 2;
            if (to - from < 30 || Math.abs(distance) < MIN_SEAM || Math.abs(distance) > MAX_SEAM
                || Math.abs(distance1 - distance2) > 1) {
              continue;
            }
            // The slit is between the rooms, not a strip where one is drawn over the other one
            double middle = (from + to) / 2;
            float x = (float)(start [0] + ux * middle - uy * distance / 2);
            float y = (float)(start [1] + uy * middle + ux * distance / 2);
            if (room.containsPoint(x, y, 0) || other.containsPoint(x, y, 0)) {
              continue;
            }
            boolean closed = false;
            for (Wall wall : home.getWalls()) {
              if (wall.getLevel() == room.getLevel() && wall.containsPoint(x, y, 0.5f)) {
                closed = true;
                break;
              }
            }
            if (closed) {
              continue;
            }
            Seam seam = new Seam();
            // The shorter side moves to the longer one
            boolean moveOther = otherLength <= length;
            seam.room = moveOther ? other : room;
            seam.side = moveOther ? otherSide : side;
            seam.other = moveOther ? room : other;
            seam.otherSide = moveOther ? side : otherSide;
            seam.distance = Math.abs(distance);
            seam.from = new double [] {start [0] + ux * from, start [1] + uy * from};
            seam.to = new double [] {start [0] + ux * to, start [1] + uy * to};
            seams.add(seam);
          }
        }
      }
    }
    return seams;
  }

  /**
   * Reports the slits between the ceilings of rooms that run side by side a hair apart.
   */
  private static void checkCeilingSeams(Home home, List<Wall> walls, List<Room> rooms, List<Issue> issues, int [] counts) {
    for (Seam seam : getCeilingSeams(home, rooms)) {
      HomeDiagnostics.add(issues, counts, new Issue(Type.CEILING_SEAM, label(seam.room, rooms) + " and " + label(seam.other, rooms)
          + ", whose ceilings are at the same height, run side by side " + HomeDefects.format(Math.max(0.1, Math.round(seam.distance * 10) / 10.))
          + " cm apart from (" + Math.round(seam.from [0]) + ", " + Math.round(seam.from [1]) + ") to (" + Math.round(seam.to [0]) + ", "
          + Math.round(seam.to [1]) + "), with no wall between them: a line shows between their ceilings and between their floors. "
          + "Give them the same side (modify_room with \"points\", or fix_home)", seam.room, seam.other));
    }
  }

  /**
   * Returns the points of a room once its sides that run a hair from the side of another room are moved
   * onto that side, or <code>null</code> if it has none.
   */
  static float [][] getPointsWithoutSeams(Home home, Room room) {
    float [][] points = room.getPoints();
    boolean moved = false;
    for (Seam seam : getCeilingSeams(home, home.getRooms())) {
      if (seam.room == room) {
        float [][] otherPoints = seam.other.getPoints();
        float [] start = otherPoints [seam.otherSide];
        float [] end = otherPoints [(seam.otherSide + 1) % otherPoints.length];
        double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
        double ux = (end [0] - start [0]) / length;
        double uy = (end [1] - start [1]) / length;
        for (int k = 0; k < 2; k++) {
          // Each end of the side goes to the line of the other side, across it
          float [] point = points [(seam.side + k) % points.length];
          double along = (point [0] - start [0]) * ux + (point [1] - start [1]) * uy;
          point [0] = (float)(start [0] + ux * along);
          point [1] = (float)(start [1] + uy * along);
        }
        moved = true;
      }
    }
    return moved ? points : null;
  }

  /** The outline of a room that passes a wall by less than this is the imprecision of a drawing. */
  private static final float MIN_PASS = 1;
  /** What a room has farther than this beyond a wall is another part of the room, not a strip left there. */
  private static final float MAX_PASS = 30;

  /**
   * A strip of a room beyond a wall: its shape, the wall, how far it goes beyond the wall, and the room it shows in.
   */
  private static final class PassedWall {
    Area   strip;
    Wall   wall;
    double depth;
    Room   other;
  }

  /**
   * Returns the strips of a room that lie beyond a wall of its level: the parts of its outline that the
   * walls separate from the room, a few centimeters deep.
   */
  private static List<PassedWall> getPassedWalls(Home home, Room room, List<Room> rooms) {
    List<PassedWall> passed = new ArrayList<PassedWall>();
    if (room.getPointCount() < 3 || !home.getRooms().contains(room)) {
      return passed;
    }
    Area area = HomeDefects.getArea(room.getPoints());
    Rectangle2D roomBounds = area.getBounds2D();
    List<Wall> levelWalls = new ArrayList<Wall>();
    Area wallsArea = new Area();
    for (Wall wall : home.getWalls()) {
      if (wall.getLevel() == room.getLevel() && wall.getLength() >= 1) {
        Area wallArea = HomeDefects.getArea(wall.getPoints());
        if (wallArea.getBounds2D().intersects(roomBounds)) {
          levelWalls.add(wall);
          wallsArea.add(wallArea);
        }
      }
    }
    if (levelWalls.isEmpty()) {
      return passed;
    }
    area.subtract(wallsArea);
    List<float [][]> parts = AssistantMeshBuilder.getOutlines(area);
    if (parts.size() < 2) {
      return passed;
    }
    // The room itself is its largest part
    double largest = 0;
    List<Area> partAreas = new ArrayList<Area>();
    for (float [][] part : parts) {
      Area partArea = HomeDefects.getArea(part);
      partAreas.add(partArea);
      largest = Math.max(largest, getSurface(partArea));
    }
    for (Area part : partAreas) {
      double surface = getSurface(part);
      Rectangle2D bounds = part.getBounds2D();
      double length = Math.max(bounds.getWidth(), bounds.getHeight());
      double depth = surface / Math.max(1, length);
      if (surface >= largest || length < 30 || depth < MIN_PASS || depth > MAX_PASS
          // Not a hole of the room, as the place of a column
          || !area.contains(bounds.getCenterX(), bounds.getCenterY()) && !area.intersects(bounds)) {
        continue;
      }
      // The wall it lies along
      Wall closest = null;
      double closestDistance = 3;
      for (Wall wall : levelWalls) {
        double distance = java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(),
            bounds.getCenterX(), bounds.getCenterY()) - wall.getThickness() / 2 - depth / 2;
        if (distance < closestDistance) {
          closestDistance = distance;
          closest = wall;
        }
      }
      if (closest == null) {
        continue;
      }
      PassedWall strip = new PassedWall();
      strip.strip = part;
      strip.wall = closest;
      strip.depth = depth;
      for (Room other : rooms) {
        if (other != room && other.getLevel() == room.getLevel() && other.getPointCount() >= 3 && home.getRooms().contains(other)
            && !HomeDefects.isVoidRoom(other) && other.containsPoint((float)bounds.getCenterX(), (float)bounds.getCenterY(), 0)) {
          strip.other = other;
          break;
        }
      }
      passed.add(strip);
    }
    return passed;
  }

  /**
   * Reports the rooms whose outline passes a wall into a room with a ceiling at another height: their
   * ceiling shows as an edge beyond the wall.
   */
  private static void checkCeilingsThroughWalls(Home home, List<Wall> walls, List<Room> rooms, List<Issue> issues, int [] counts) {
    for (Room room : rooms) {
      if (!isViewable(room.getLevel()) || HomeDefects.isVoidRoom(room) || HomeCeilingGaps.isCeilingOnly(room)
          || HomeDefects.isOutdoorRoom(home, room)) {
        continue;
      }
      for (PassedWall passed : getPassedWalls(home, room, rooms)) {
        if (passed.other == null) {
          continue;
        }
        float floor = HomeDefects.getElevation(room.getLevel());
        double ownCeiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        double otherOwnCeiling = HomeCeilingGaps.getOwnCeilingElevation(home, passed.other);
        double ceiling = Double.isNaN(ownCeiling) ? floor + HomeDefects.getLevelHeight(home, room.getLevel()) : ownCeiling;
        double otherCeiling = Double.isNaN(otherOwnCeiling) ? floor + HomeDefects.getLevelHeight(home, room.getLevel()) : otherOwnCeiling;
        if (Math.abs(ceiling - otherCeiling) < 1 || !room.isCeilingVisible() && Double.isNaN(ownCeiling)) {
          continue;
        }
        Rectangle2D bounds = passed.strip.getBounds2D();
        HomeDiagnostics.add(issues, counts, new Issue(Type.CEILING_THROUGH_WALL, "The outline of " + label(room, rooms)
            + " passes " + wallId(passed.wall, walls) + " by " + HomeDefects.format(Math.round(passed.depth * 10) / 10.) + " cm, at x "
            + Math.round(bounds.getMinX()) + "-" + Math.round(bounds.getMaxX()) + ", y " + Math.round(bounds.getMinY()) + "-"
            + Math.round(bounds.getMaxY()) + ": its ceiling, " + HomeDefects.format(Math.round(ceiling - floor)) + " cm above the floor, shows "
            + "in " + label(passed.other, rooms) + ", whose ceiling is at " + HomeDefects.format(Math.round(otherCeiling - floor))
            + " cm. Bring its points back to its side of the wall (modify_room with \"points\", or fix_home)", room, passed.wall));
      }
    }
  }

  /**
   * Returns the points of a room once the strips it has beyond the walls of its level are removed, its
   * outline brought back to the middle of these walls, or <code>null</code> if it has none.
   */
  static float [][] getPointsWithinWalls(Home home, Room room) {
    List<PassedWall> passedWalls = getPassedWalls(home, room, home.getRooms());
    if (passedWalls.isEmpty()) {
      return null;
    }
    Area area = HomeDefects.getArea(room.getPoints());
    for (PassedWall passed : passedWalls) {
      // The strip, and the half of the wall on its side
      Area removed = new Area(new BasicStroke(passed.wall.getThickness(), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER)
          .createStrokedShape(passed.strip));
      removed.intersect(HomeDefects.getArea(passed.wall.getPoints()));
      removed.add(new Area(new BasicStroke(0.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER).createStrokedShape(passed.strip)));
      removed.add(passed.strip);
      area.subtract(removed);
    }
    float [][] largest = null;
    double largestSurface = 0;
    for (float [][] outline : AssistantMeshBuilder.getOutlines(area)) {
      double surface = getSurface(HomeDefects.getArea(outline));
      if (surface > largestSurface) {
        largestSurface = surface;
        largest = outline;
      }
    }
    if (largest == null) {
      return null;
    }
    // Without the points that the cut left in line with their neighbors
    List<float []> points = new ArrayList<float []>(java.util.Arrays.asList(largest));
    for (int i = points.size() - 1; i >= 0 && points.size() > 3; i--) {
      float [] previous = points.get((i + points.size() - 1) % points.size());
      float [] point = points.get(i);
      float [] next = points.get((i + 1) % points.size());
      if (java.awt.geom.Line2D.ptSegDist(previous [0], previous [1], next [0], next [1], point [0], point [1]) < 0.3) {
        points.remove(i);
      }
    }
    return points.size() >= 3 ? points.toArray(new float [points.size()][]) : null;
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
  private static void checkWallJogs(Home home, List<Wall> walls, List<Room> finishedRooms, Map<Level, LevelPlan> plans,
                                    List<Issue> issues, int [] counts) {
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
            // A slot that only joins two parts of a space enclosed by walls shows from nowhere
            if (!closed && isOpenSpace(home, wall.getLevel(), walls, finishedRooms, plans, (ex + fx) / 2, (ey + fy) / 2)) {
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
                                        Map<Level, LevelPlan> plans, List<Issue> issues, int [] counts) {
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
          // The gap may open on a space that walls enclose, as the cavity of a double wall
          if (opened != null && isOpenSpace(home, wall.getLevel(), walls, finishedRooms, plans,
                  mouthX + ux * outward * 2, mouthY + uy * outward * 2)) {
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

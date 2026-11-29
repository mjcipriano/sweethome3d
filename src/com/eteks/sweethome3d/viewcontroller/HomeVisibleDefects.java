/*
 * HomeVisibleDefects.java 29 nov. 2026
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
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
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
 * Defects of a home that show in its 3D view and that its plan doesn't tell:
 * <ul><li>a wall between two rooms that stops a little under their ceilings, which leaves a slot
 * between them, or the wall of one room whose top slopes down under its ceiling;</li>
 * <li>a part of a room higher than its level that lies under the floor of a room above, where the
 * underside of that floor shows in place of the ceiling of the tall room;</li>
 * <li>a tree or a shrub outdoors whose crown comes into a room.</li></ul>
 * @author Sweet Home 3D contributors
 */
final class HomeVisibleDefects {
  /** A wall this much under a ceiling, or more, is a low wall built on purpose. */
  static final float LOW_WALL_GAP = 60;
  /** A wall less than this under a ceiling reaches it. */
  static final float WALL_GAP_TOLERANCE = 2;
  /** The part of the width of a plant that its crown fills around its middle. */
  private static final float CROWN_RATIO = 0.35f;
  /** The smallest part of a crown in a room that is reported, in cm2. */
  private static final float MIN_CROWN_AREA = 2000;

  private HomeVisibleDefects() {
    // Utility class
  }

  static void check(Home home, List<HomePieceOfFurniture> furniture, List<Wall> walls, List<Room> rooms,
                    List<Issue> issues, int [] counts) {
    Map<Room, Boolean> outdoorRooms = new HashMap<Room, Boolean>();
    checkWallsBelowCeilings(home, walls, rooms, outdoorRooms, issues, counts);
    checkFloorsOverTallRooms(home, rooms, issues, counts);
    checkPlantsInRooms(home, furniture, rooms, outdoorRooms, issues, counts);
  }

  private static boolean isOutdoors(Home home, Room room, Map<Room, Boolean> outdoorRooms) {
    Boolean outdoors = outdoorRooms.get(room);
    if (outdoors == null) {
      outdoors = Boolean.valueOf(HomeDefects.isOutdoorRoom(home, room));
      outdoorRooms.put(room, outdoors);
    }
    return outdoors.booleanValue();
  }

  private static String label(Room room, List<Room> rooms) {
    return HomeDefects.name(HomeDefects.id(room, "R", rooms.indexOf(room)), room.getName());
  }

  private static String round(double value) {
    return HomeDefects.format(Math.round(value * 10) / 10.);
  }

  /**
   * Reports the walls that stop less than {@value #LOW_WALL_GAP} cm under the ceilings of the rooms
   * they stand between, or under the ceiling of the only room beside them.
   */
  private static void checkWallsBelowCeilings(Home home, List<Wall> walls, List<Room> rooms, Map<Room, Boolean> outdoorRooms,
                                              List<Issue> issues, int [] counts) {
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      Level level = wall.getLevel();
      if (level != null && !level.isViewable() || !HomeDefects.isStraight(wall) || wall.getLength() < 10) {
        continue;
      }
      Room [] facedRooms = HomeDefects.getFacedRooms(home, wall);
      double lowestCeiling = Double.NaN;
      StringBuilder names = new StringBuilder();
      int roomCount = 0;
      boolean skipped = false;
      for (Room room : facedRooms) {
        if (room == null) {
          continue;
        }
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        double ownHeight = AssistantCeilingCommands.getCeilingHeight(room);
        if (Double.isNaN(ceiling) || room.getLevel() != level || HomeCeilingGaps.isCeilingOnly(room)
            // A room higher than its level is checked with the walls above it
            || !Double.isNaN(ownHeight) && ownHeight > HomeDefects.getLevelHeight(home, level) + 0.5
            || isOutdoors(home, room, outdoorRooms)) {
          skipped = true;
          continue;
        }
        roomCount++;
        names.append(names.length() > 0 ? " and " : "").append(label(room, rooms));
        lowestCeiling = Double.isNaN(lowestCeiling) ? ceiling : Math.min(lowestCeiling, ceiling);
      }
      boolean sloped = Math.abs(HomeDefects.getWallHeight(home, wall, 0) - HomeDefects.getWallHeight(home, wall, 1)) > 0.5;
      if (roomCount == 0 || skipped
          // A partition in a room is as high as it was meant to be
          || roomCount == 2 && facedRooms [0] == facedRooms [1]
          // A level wall with a room on one side only may have a soffit or a lower roof behind it:
          // the wall of one room is reported when its top slopes away from the ceiling
          || roomCount == 1 && !sloped) {
        continue;
      }
      float floor = HomeDefects.getElevation(level);
      double top = floor + Math.min(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1));
      double gap = lowestCeiling - top;
      if (gap > WALL_GAP_TOLERANCE && gap < LOW_WALL_GAP) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_BELOW_CEILING, HomeDefects.id(wall, "W", i)
            + (sloped ? " goes down to " : " stops at ") + round(top - floor) + " cm, " + round(gap) + " cm under the "
            + (roomCount == 2 ? "ceilings of " + names : "ceiling of " + names) + " (" + round(lowestCeiling - floor)
            + " cm): " + (roomCount == 2 ? "the rooms are open to each other over it"
                : "the room is open over it to what is behind, the roof or the sky")
            + ". fix_home raises it to the ceiling", wall, facedRooms [0] != null ? facedRooms [0] : facedRooms [1], true,
            (float)(lowestCeiling - floor)));
      }
    }
  }

  /**
   * Reports the parts of the rooms higher than their level that lie under the floor of a room above.
   */
  private static void checkFloorsOverTallRooms(Home home, List<Room> rooms, List<Issue> issues, int [] counts) {
    for (Room room : rooms) {
      Level level = room.getLevel();
      double ownHeight = AssistantCeilingCommands.getCeilingHeight(room);
      if (room.getPointCount() < 3 || level == null || !level.isViewable() || Double.isNaN(ownHeight)
          || ownHeight <= HomeDefects.getLevelHeight(home, level) + 0.5 || HomeCeilingGaps.isCeilingOnly(room)) {
        continue;
      }
      double ceiling = level.getElevation() + ownHeight;
      Area roomArea = null;
      for (Room other : rooms) {
        Level otherLevel = other.getLevel();
        if (other == room || otherLevel == null || !otherLevel.isViewable() || !other.isFloorVisible()
            || other.getPointCount() < 3 || otherLevel.getElevation() <= level.getElevation() + 50
            || otherLevel.getElevation() >= ceiling - 5) {
          continue;
        }
        if (roomArea == null) {
          roomArea = HomeDefects.getArea(room.getPoints());
        }
        Area under = HomeDefects.getArea(other.getPoints());
        if (!under.getBounds2D().intersects(roomArea.getBounds2D())) {
          continue;
        }
        under.intersect(roomArea);
        for (float [][] outline : HomeCeilingGaps.getOutlines(under)) {
          Area part = HomeDefects.getArea(outline);
          double surface = HomeDefects.getSurface(part);
          double perimeter = 0;
          for (int i = 0; i < outline.length; i++) {
            float [] next = outline [(i + 1) % outline.length];
            perimeter += Math.hypot(next [0] - outline [i][0], next [1] - outline [i][1]);
          }
          if (surface < HomeCeilingGaps.MIN_AREA || 2 * surface / perimeter < HomeCeilingGaps.MIN_WIDTH) {
            continue;
          }
          Rectangle2D bounds = part.getBounds2D();
          HomeDiagnostics.add(issues, counts, new Issue(Type.FLOOR_UNDERSIDE_VISIBLE, label(room, rooms) + " is "
              + round(ownHeight) + " cm high, but " + HomeDefects.format(Math.round(surface / 100.) / 100.) + " m2 of it at x "
              + Math.round(bounds.getMinX()) + "-" + Math.round(bounds.getMaxX()) + ", y " + Math.round(bounds.getMinY()) + "-"
              + Math.round(bounds.getMaxY()) + " lies under the floor of " + label(other, rooms) + " (" + otherLevel.getName()
              + ", " + round(otherLevel.getElevation()) + " cm): the underside of that floor shows there in place of its ceiling. "
              + "Take that part out of one of the two rooms (modify_room with \"points\")", room, other));
        }
      }
    }
  }

  /**
   * Reports the plants outdoors whose crown comes into a room indoors.
   */
  private static void checkPlantsInRooms(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                         Map<Room, Boolean> outdoorRooms, List<Issue> issues, int [] counts) {
    for (int i = 0; i < furniture.size(); i++) {
      HomePieceOfFurniture piece = furniture.get(i);
      if (!piece.isVisible() || piece.getProperty(AssistantPlantCommands.PLANT_PROPERTY) == null
          || piece.getLevel() != null && !piece.getLevel().isViewable()) {
        continue;
      }
      float radius = Math.min(piece.getWidth(), piece.getDepth()) * CROWN_RATIO;
      if (radius < 30) {
        continue;
      }
      float bottom = piece.getGroundElevation();
      float top = bottom + piece.getHeight();
      Area crown = null;
      // A plant that stands in a room is a plant of that room
      boolean indoors = false;
      for (Room room : rooms) {
        if (room.getLevel() == piece.getLevel() && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)
            && room.containsPoint(piece.getX(), piece.getY(), 0) && !isOutdoors(home, room, outdoorRooms)) {
          indoors = true;
          break;
        }
      }
      if (indoors) {
        continue;
      }
      for (Room room : rooms) {
        Level level = room.getLevel();
        if (room.getPointCount() < 3 || level != null && !level.isViewable() || HomeCeilingGaps.isCeilingOnly(room)
            || HomeDefects.isVoidRoom(room)) {
          continue;
        }
        float floor = HomeDefects.getElevation(level);
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        if (Double.isNaN(ceiling)) {
          ceiling = floor + HomeDefects.getLevelHeight(home, level);
        }
        Rectangle2D crownBounds = new Rectangle2D.Float(piece.getX() - radius, piece.getY() - radius, 2 * radius, 2 * radius);
        if (bottom >= ceiling - 10 || top <= floor + 10
            || !crownBounds.intersects(HomeDefects.getArea(room.getPoints()).getBounds2D())
            || isOutdoors(home, room, outdoorRooms)) {
          continue;
        }
        if (crown == null) {
          crown = new Area(new Ellipse2D.Float(piece.getX() - radius, piece.getY() - radius, 2 * radius, 2 * radius));
        }
        Area inside = HomeDefects.getArea(room.getPoints());
        inside.intersect(crown);
        double surface = 0;
        for (float [][] outline : HomeCeilingGaps.getOutlines(inside)) {
          surface += HomeDefects.getSurface(HomeDefects.getArea(outline));
        }
        if (surface >= MIN_CROWN_AREA) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.PLANT_IN_ROOM, HomeDefects.name(HomeDefects.id(piece, "F", i),
              piece.getName()) + ", " + Math.round(piece.getWidth()) + " cm wide and from " + Math.round(bottom) + " to "
              + Math.round(top) + " cm above the ground, reaches about " + HomeDefects.format(Math.round(surface / 1000.) / 10.)
              + " m2 into " + label(room, rooms) + " (" + round(floor) + " to " + round(ceiling) + " cm): its branches come "
              + "through the walls of the room. Move it away, or make it narrower (modify_plant)", piece, room));
        }
      }
    }
  }
}

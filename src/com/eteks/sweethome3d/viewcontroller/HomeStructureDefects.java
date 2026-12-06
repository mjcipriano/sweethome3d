/*
 * HomeStructureDefects.java 29 nov. 2026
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
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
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
 * Defects of the structure of a home that show in its 3D view:
 * <ul><li>the free end of a wall that stops short of the wall it runs to, and an end joined to a wall
 * that isn't there anymore;</li>
 * <li>a wall whose top is level with the floor of a room above, where it shows as a stripe;</li>
 * <li>a room that hides its floor over the rooms of the level below;</li>
 * <li>a piece of a level that hangs under the ceiling of a room of a level below;</li>
 * <li>a piece that comes through the floor of a deck or a porch from under it;</li>
 * <li>a railing that stands over no floor;</li>
 * <li>a door higher than the floors on both of its sides.</li></ul>
 * @author Sweet Home 3D contributors
 */
final class HomeStructureDefects {
  /** The free end of a wall less than this from the side of another wall is in it. */
  private static final float END_GAP_TOLERANCE = 0.5f;
  /** The free end of a wall that stops less than this from the wall it runs to was meant to reach it. */
  private static final float END_REACH = 12;
  /** A wall top less than this under a floor is hidden by it. */
  private static final float FLOOR_TOP_TOLERANCE = 0.5f;
  /** A wall top more than this above a floor is a curb built on purpose. */
  private static final float FLOOR_CURB_HEIGHT = 3;
  /** How far under a ceiling a piece of the level above may hang and be reported. */
  private static final float MAX_HANG = 60;
  /** A wedge thinner than this between a room and a wall is the imprecision of a drawing. */
  private static final float MIN_ROOM_WALL_GAP = 2.5f;
  /** The side of a room farther than this from a wall doesn't run along it. */
  private static final float MAX_ROOM_WALL_GAP = 8;
  /** The top of a wall or of a piece this close to the foot of a railing bears it. */
  private static final float FOOT_TOLERANCE = 5;
  /** A door less than this above a floor opens on it. */
  private static final float DOOR_STEP = 5;

  private HomeStructureDefects() {
    // Utility class
  }

  static void check(Home home, List<HomePieceOfFurniture> furniture, List<Wall> walls, List<Room> rooms,
                    List<Issue> issues, int [] counts) {
    Map<Room, Boolean> outdoorRooms = new HashMap<Room, Boolean>();
    checkWallEnds(home, walls, issues, counts);
    checkWallTopsInFloors(home, walls, rooms, issues, counts);
    checkHiddenFloors(home, rooms, issues, counts);
    checkRoomWallGaps(home, rooms, issues, counts);
    checkFurnitureThroughCeilings(home, furniture, rooms, issues, counts);
    checkFurnitureThroughOutdoorFloors(home, furniture, rooms, outdoorRooms, issues, counts);
    checkRailings(home, furniture, rooms, issues, counts);
    checkDoorsAboveFloors(home, furniture, rooms, issues, counts);
    checkDownspouts(furniture, issues, counts);
    checkDormerFloors(home, rooms, issues, counts);
    checkDormerSeams(home, issues, counts);
    checkCeilingSlits(home, rooms, issues, counts);
    checkOpenRoofEnds(home, walls, issues, counts);
    checkRoofPieces(home, furniture, issues, counts);
  }

  /**
   * Tells the roofs made of pieces of furniture, as the halves of a gable taken in a catalog: where they
   * meet the walls and each other isn't measured by the checks of the roofs.
   */
  private static void checkRoofPieces(Home home, List<HomePieceOfFurniture> furniture, List<Issue> issues, int [] counts) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : furniture) {
      String name = piece.getName() != null ? piece.getName().toLowerCase(java.util.Locale.ENGLISH) : "";
      if (home.getFurniture().contains(piece) && piece.isVisible() && isViewable(piece.getLevel())
          && piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) == null && !HomeRoofs.isAutoRoof(piece)
          && piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY) == null
          && HomeItemTags.hasTag(piece, "roof") && name.contains("roof")
          && Math.min(piece.getWidth(), piece.getDepth()) > 15 && piece.getWidth() * piece.getDepth() >= 20000) {
        pieces.add(piece);
      }
    }
    if (!pieces.isEmpty()) {
      StringBuilder ids = new StringBuilder();
      for (int i = 0; i < pieces.size() && i < 12; i++) {
        ids.append(i > 0 ? ", " : "").append(label(pieces.get(i), furniture));
      }
      HomeDiagnostics.add(issues, counts, new Issue(Type.ROOF_PIECES, pieces.size() + (pieces.size() == 1 ? " roof is a piece" : " roofs are pieces")
          + " of furniture (" + ids + (pieces.size() > 12 ? "..." : "") + "): the gaps between such a piece, the walls under it and "
          + "the panels of its gables aren't measured, only seen by the visual sweep. {\"action\":\"adopt_roof\",\"pieces\":[...]} "
          + "with the pieces of one roof (its halves and the panels of its gables) replaces them by a roof as add_roof builds "
          + "them, at the same place, which these checks measure and fix_home repairs", pieces.get(0), null));
    }
  }

  /** An end of a roof open on less than this height is closed by what stands under it. */
  private static final float MIN_END_GAP = 3;

  /**
   * Reports the ends of the roofs built by <code>add_roof</code> that nothing closes: along an edge at a
   * taller wall, a gable built without gable walls, the front of a dormer at a wall that clips the roof or
   * a side where walls cut the roof, the roof has no wall of its own. Where the walls of the home under such
   * an end stop under the underside of the roof, and no other roof passes there, the inside shows from outside.
   */
  private static void checkOpenRoofEnds(Home home, List<Wall> walls, List<Issue> issues, int [] counts) {
    List<HomeDefects.RoofData> roofs = null;
    List<HomePieceOfFurniture> covers = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (piece.isVisible() && isViewable(piece.getLevel()) && piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) == null
          && (HomeRoofs.isAutoRoof(piece) || HomeItemTags.hasTag(piece, "roof"))) {
        covers.add(piece);
      }
    }
    for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
      if (!isViewable(roof.piece.getLevel())) {
        continue;
      }
      List<double []> ends = roof.model.getOpenEnds();
      if (ends.isEmpty()) {
        continue;
      }
      if (roofs == null) {
        roofs = HomeDefects.getRoofs(home);
      }
      AssistantRoofGeometry geometry = roof.model.getGeometry();
      double eave = roof.elevation + roof.model.getEaveHeight();
      String roofId = HomeItemIds.getId(roof.piece) != null ? HomeItemIds.getId(roof.piece) : "";
      for (double [] end : ends) {
        double length = Math.hypot(end [2] - end [0], end [3] - end [1]);
        int count = (int)Math.max(1, Math.floor(length / 10));
        double step = length / count;
        // The open part found so far along this end: {from, to, highest gap}
        double [] run = null;
        Wall runWall = null;
        HomePieceOfFurniture runRoof = null;
        List<Object []> runs = new ArrayList<Object []>();
        for (int i = 0; i <= count; i++) {
          double along = i < count ? step * (i + 0.5) : -1;
          double gap = 0;
          Wall under = null;
          HomePieceOfFurniture otherRoof = null;
          if (i < count) {
            double x = end [0] + (end [2] - end [0]) * along / length;
            double y = end [1] + (end [3] - end [1]) * along / length;
            double underside = roof.elevation + geometry.getCeilingHeight(x + end [4] * 0.5, y + end [5] * 0.5);
            if (!Double.isNaN(underside) && underside > eave + MIN_END_GAP) {
              double closed = eave;
              for (Wall wall : walls) {
                if (!home.getWalls().contains(wall) || !isViewable(wall.getLevel()) || wall.getLength() < 1
                    || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0) {
                  continue;
                }
                double wallLength = wall.getLength();
                double ux = (wall.getXEnd() - wall.getXStart()) / wallLength;
                double uy = (wall.getYEnd() - wall.getYStart()) / wallLength;
                double place = (x - wall.getXStart()) * ux + (y - wall.getYStart()) * uy;
                double distance = Math.abs((x - wall.getXStart()) * -uy + (y - wall.getYStart()) * ux);
                if (place < -2 || place > wallLength + 2 || distance > wall.getThickness() / 2 + 10) {
                  continue;
                }
                float base = HomeDefects.getElevation(wall.getLevel());
                double top = base + HomeDefects.getWallHeight(home, wall, (float)Math.max(0, Math.min(1, place / wallLength)));
                // A wall that stops at the eaves is the one to raise
                if (base < underside - 1 && top > closed - 0.5) {
                  closed = Math.max(closed, top);
                  under = wall;
                  otherRoof = null;
                }
              }
              // Another roof that passes there hides what is under its top
              for (HomeDefects.RoofData other : roofs) {
                if (other.roof.piece != roof.piece && isViewable(other.roof.piece.getLevel())) {
                  double top = other.getTop(x - end [4] * 2, y - end [5] * 2);
                  if (!Double.isNaN(top) && top > closed) {
                    closed = top;
                    otherRoof = other.roof.piece;
                  }
                }
              }
              // And a roof that isn't built by add_roof, as the one of a catalog or of a plug-in, covers what
              // is under its box: an end that opens under it shows from nowhere outside
              for (HomePieceOfFurniture cover : covers) {
                double top = cover.getGroundElevation() + cover.getHeight();
                if (cover != roof.piece && top > closed && top >= underside
                    && cover.containsPoint((float)(x - end [4] * 2), (float)(y - end [5] * 2), 0)) {
                  closed = top;
                  otherRoof = cover;
                }
              }
              gap = underside - closed;
            }
          }
          if (gap > MIN_END_GAP) {
            if (run == null) {
              run = new double [] {along - step / 2, along + step / 2, gap};
              runWall = under;
              runRoof = otherRoof;
            } else {
              run [1] = along + step / 2;
              if (gap > run [2]) {
                run [2] = gap;
                runWall = under != null ? under : runWall;
                runRoof = otherRoof;
              }
            }
            if (runWall == null) {
              runWall = under;
            }
          } else if (run != null) {
            if (run [1] - run [0] >= 20) {
              runs.add(new Object [] {run, runWall, runRoof});
            }
            run = null;
            runWall = null;
            runRoof = null;
          }
        }
        for (Object [] open : runs) {
          double [] part = (double [])open [0];
          Wall wall = (Wall)open [1];
          HomePieceOfFurniture otherRoof = (HomePieceOfFurniture)open [2];
          boolean gable = end [7] != 0;
          String message = "The roof " + HomeDefects.name(roofId, roof.piece.getName()) + " has no wall of its own "
              + (end [6] > 0 ? "along its edge " + (int)end [6] : "where a wall cuts it") + ", and its end is open from ("
              + Math.round(end [0] + (end [2] - end [0]) * part [0] / length) + ", "
              + Math.round(end [1] + (end [3] - end [1]) * part [0] / length) + ") to ("
              + Math.round(end [0] + (end [2] - end [0]) * part [1] / length) + ", "
              + Math.round(end [1] + (end [3] - end [1]) * part [1] / length) + "), up to "
              + HomeDefects.format(Math.round(part [2])) + " cm high between "
              + (otherRoof != null && wall == null
                  ? "the top of the roof " + HomeDefects.name(HomeItemIds.getId(otherRoof) != null ? HomeItemIds.getId(otherRoof) : "", otherRoof.getName())
                  : wall != null ? "the top of " + HomeDefects.id(wall, "W", walls.indexOf(wall)) : "its eaves")
              + " and its underside: the inside shows from outside. "
              + (wall != null
                  ? "Raise the wall to the roof: {\"action\":\"fit_walls_to_roof\",\"roof\":\"" + roofId + "\",\"ids\":[\""
                    + HomeDefects.id(wall, "W", walls.indexOf(wall)) + "\"],\"raise_only\":true}, or fix_home"
                  : gable
                      ? "Close it with gable walls (modify_roof with \"gable_walls\":true, or fix_home), or add a wall under it and fit it to the roof"
                      : "Add a wall under it and fit it to the roof (fit_walls_to_roof with its id)");
          // fit_walls_to_roof raises a wall that the roof covers along its line, a hair toward the middle of the roof
          boolean fitted = false;
          if (wall != null) {
            double [] center = AssistantRoofGeometry.getCenter(roof.model.getPoints());
            double nudgeX = -(wall.getYEnd() - wall.getYStart()) / wall.getLength() * 0.5;
            double nudgeY = (wall.getXEnd() - wall.getXStart()) / wall.getLength() * 0.5;
            if (nudgeX * (center [0] - wall.getXStart()) + nudgeY * (center [1] - wall.getYStart()) < 0) {
              nudgeX = -nudgeX;
              nudgeY = -nudgeY;
            }
            for (double t = 0.05; t < 1 && !fitted; t += 0.1) {
              double height = geometry.getCeilingHeight(wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t + nudgeX,
                  wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t + nudgeY);
              fitted = !Double.isNaN(height) && roof.elevation + height
                  > HomeDefects.getElevation(wall.getLevel()) + HomeDefects.getWallHeight(home, wall, (float)t) + 0.5;
            }
            if (!fitted) {
              message = message.substring(0, message.indexOf(" Raise the wall to the roof:"))
                  + " The roof doesn't pass over the line of that wall, so fit_walls_to_roof can't raise it: raise the wall by hand "
                  + "(modify_wall with \"height\"), move the edge of the roof to the wall, or add a wall under the end";
            }
          }
          HomeDiagnostics.add(issues, counts, new Issue(Type.ROOF_END_OPEN, message, roof.piece, wall,
              wall != null ? fitted : gable, 0));
        }
      }
    }
  }

  /**
   * Reports the rooms whose ceiling under a roof was built without the panels that close it down
   * to the walls that stop a little under it.
   */
  private static void checkCeilingSlits(Home home, List<Room> rooms, List<Issue> issues, int [] counts) {
    for (Room room : rooms) {
      String ceilingMode = room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY);
      if (ceilingMode == null || !ceilingMode.startsWith("follow_roof") || !isViewable(room.getLevel()) || room.getPointCount() < 3) {
        continue;
      }
      HomePieceOfFurniture ceiling = null;
      for (HomePieceOfFurniture piece : home.getFurniture()) {
        if (room.getId().equals(piece.getProperty(AssistantShapeCommands.ROOM_CEILING_PIECE_PROPERTY))) {
          ceiling = piece;
        }
      }
      if (ceiling == null || ceiling.getProperty(AssistantShapeCommands.CEILING_BUILD_PROPERTY) != null) {
        continue;
      }
      double surface = AssistantShapeCommands.addCeilingSkirts(home, null, room, HomeRoofs.getFlatCeilingHeight(room), null);
      if (surface >= 500) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.CEILING_WALL_SLIT, "The ceiling " + label(ceiling, home.getFurniture())
            + " of " + label(room, rooms) + ", under the roof, isn't closed down to the walls of the room that stop under it: "
            + HomeDefects.format(Math.round(surface / 100.) / 100.) + " m2 of slits between them show the roof or the sky. "
            + "fix_home builds the ceiling again, closed down to these walls", room, ceiling));
      }
    }
  }

  /**
   * Reports the dormers whose walls don't meet at a corner in the model of their roof, as in the roofs
   * built before these walls were made to: the outside shows through a slit as high as the walls.
   */
  private static void checkDormerSeams(Home home, List<Issue> issues, int [] counts) {
    for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
      if (!isViewable(roof.piece.getLevel())) {
        continue;
      }
      // The models built before the build 3 leave the step between the underside of the roof and the
      // thinner one of a dormer open, along the valleys where their tops meet
      String build = roof.piece.getProperty(AssistantShapeCommands.ROOF_BUILD_PROPERTY);
      int buildNumber = 0;
      try {
        buildNumber = build != null ? Integer.parseInt(build) : 0;
      } catch (NumberFormatException ex) {
        // As a model without number
      }
      if (buildNumber < 4) {
        // Before the build 4, the end of a roof was left open along a wall that cuts it: a wall fitted up to
        // the underside of the roof stops under its top, and the inside shows between them from above
        boolean cutEnd = roof.model.getGeometry().hasCut();
        for (int edge = 0; edge < roof.model.getEdgeCount(); edge++) {
          cutEnd |= roof.model.isEdgeClipped(edge);
        }
        if (cutEnd) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.ROOF_SEAM, "The roof "
              + HomeDefects.name(HomeItemIds.getId(roof.piece) != null ? HomeItemIds.getId(roof.piece) : "", roof.piece.getName())
              + " was built by a version that left its end open along the walls that cut it: above a wall fitted up to its "
              + "underside, the inside shows through a slot as high as the roof is thick. Build it again (modify_roof with "
              + "\"rebuild\":true, or fix_home)",
              roof.piece, null));
          // Told once
          buildNumber = 4;
        }
      }
      if (roof.model.getDormerCount() == 0) {
        continue;
      }
      if (buildNumber < 3) {
        double thickness = Double.NaN;
        boolean thinner = false;
        for (AssistantRoofGeometry.Part part : roof.model.getGeometry().getParts()) {
          if (!part.isDormer()) {
            thickness = part.getThickness();
          }
        }
        for (AssistantRoofGeometry.Part part : roof.model.getGeometry().getParts()) {
          thinner |= part.isDormer() && part.getThickness() < thickness - 0.05;
        }
        if (thinner) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.ROOF_SEAM, "The roof "
              + HomeDefects.name(HomeItemIds.getId(roof.piece) != null ? HomeItemIds.getId(roof.piece) : "", roof.piece.getName())
              + " was built by a version that left a slit under the valleys where the roofs of its dormers meet it: the "
              + "sky shows from the rooms under them. Build it again (modify_roof with \"rebuild\":true, or fix_home)",
              roof.piece, null));
        }
      }
      List<GeneratedModelFaces.Face> faces = GeneratedModelFaces.getFaces(roof.piece, 200000);
      if (faces == null) {
        continue;
      }
      int dormer = 0;
      for (AssistantRoofGeometry.Part part : roof.model.getGeometry().getParts()) {
        if (!part.isDormer()) {
          continue;
        }
        dormer++;
        double [][] corner = getOpenDormerCorner(part.getPolygon(), faces, roof.model.getGeometry());
        if (corner != null) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.DORMER_SEAM, "The walls of the dormer " + dormer + " of the roof "
              + HomeDefects.name(HomeItemIds.getId(roof.piece) != null ? HomeItemIds.getId(roof.piece) : "", roof.piece.getName())
              + " don't meet at its corner at x " + Math.round(corner [0][0]) + ", y " + Math.round(corner [0][1])
              + ": the outside shows through a slit from " + Math.round(corner [1][0]) + " to " + Math.round(corner [1][1])
              + " cm high. The roof was built by an earlier version: build it again (modify_roof with \"rebuild\":true, "
              + "or fix_home)", roof.piece, null));
        }
      }
    }
  }

  /**
   * Returns the first corner of the polygon of a dormer where a look from inside goes out between the
   * two walls that the faces of its roof have at that corner: {{x, y}, {lowest height, highest height}},
   * or <code>null</code> if its walls meet at each corner where it has two walls. The corners at less
   * than 10 cm from what walls of the home cut out of the roof aren't looked at.
   */
  private static final double [][] CORNER_LOOKS = {{0.3, 0.1}, {0.1, 0.3}, {0.25, 0.15}, {0.15, 0.25}};

  static double [][] getOpenDormerCorner(double [][] polygon, List<GeneratedModelFaces.Face> faces, AssistantRoofGeometry geometry) {
    if (polygon == null || polygon.length < 3) {
      return null;
    }
    double [] center = AssistantRoofGeometry.getCenter(polygon);
    double minX = Double.MAX_VALUE;
    double minY = Double.MAX_VALUE;
    double maxX = -Double.MAX_VALUE;
    double maxY = -Double.MAX_VALUE;
    for (double [] point : polygon) {
      minX = Math.min(minX, point [0]);
      minY = Math.min(minY, point [1]);
      maxX = Math.max(maxX, point [0]);
      maxY = Math.max(maxY, point [1]);
    }
    // The faces at the dormer, and the heights where they stand
    List<float [][]> near = new ArrayList<float [][]>();
    double low = Double.MAX_VALUE;
    double high = -Double.MAX_VALUE;
    for (GeneratedModelFaces.Face face : faces) {
      boolean inside = false;
      for (float [] point : face.points) {
        inside |= point [0] >= minX - 5 && point [0] <= maxX + 5 && point [1] >= minY - 5 && point [1] <= maxY + 5;
      }
      if (inside) {
        near.add(face.points);
        for (float [] point : face.points) {
          low = Math.min(low, point [2]);
          high = Math.max(high, point [2]);
        }
      }
    }
    for (int i = 0; i < polygon.length; i++) {
      double [] previous = polygon [(i + polygon.length - 1) % polygon.length];
      double [] point = polygon [i];
      double [] next = polygon [(i + 1) % polygon.length];
      double length1 = Math.hypot(point [0] - previous [0], point [1] - previous [1]);
      double length2 = Math.hypot(next [0] - point [0], next [1] - point [1]);
      if (length1 < 10 || length2 < 10) {
        continue;
      }
      // Where walls of the home cut the roof, they close the dormer with the ones of the roof
      boolean cut = false;
      for (int dx = -10; dx <= 10 && !cut; dx += 5) {
        for (int dy = -10; dy <= 10 && !cut; dy += 5) {
          cut = geometry.isCut(point [0] + dx, point [1] + dy);
        }
      }
      if (cut) {
        continue;
      }
      // The directions that go in the dormer from each of the two sides of the corner
      double [] in1 = getInwardNormal(previous, point, center);
      double [] in2 = getInwardNormal(point, next, center);
      if (Math.abs(in1 [0] * in2 [0] + in1 [1] * in2 [1]) > 0.5) {
        continue;
      }
      double reach = Math.min(40, Math.min(length1, length2) / 2);
      double eyeX = point [0] + (in1 [0] + in2 [0]) * reach;
      double eyeY = point [1] + (in1 [1] + in2 [1]) * reach;
      double openLow = Double.NaN;
      double openHigh = Double.NaN;
      int open = 0;
      for (double height = low + 3; height < high; height += 4) {
        // Seen at this height, both walls close the dormer 6 cm from the corner...
        // (the first thing in the way is 10 cm at most before the end of the look: a wall, not the roof over an eye under it)
        double wall1 = getHiddenLength(near, eyeX, eyeY, point [0] + in2 [0] * 6 - in1 [0] * 3, point [1] + in2 [1] * 6 - in1 [1] * 3, height);
        double wall2 = getHiddenLength(near, eyeX, eyeY, point [0] + in1 [0] * 6 - in2 [0] * 3, point [1] + in1 [1] * 6 - in2 [1] * 3, height);
        if (!(wall1 <= 10) || !(wall2 <= 10)) {
          continue;
        }
        // ...and nothing closes it at the corner
        for (double [] shift : CORNER_LOOKS) {
          if (Double.isNaN(getHiddenLength(near, eyeX, eyeY, point [0] - in1 [0] * shift [0] - in2 [0] * shift [1],
                  point [1] - in1 [1] * shift [0] - in2 [1] * shift [1], height))) {
            openLow = Double.isNaN(openLow) ? height : openLow;
            openHigh = height;
            open++;
            break;
          }
        }
      }
      if (open >= 2) {
        return new double [][] {{point [0], point [1]}, {openLow, openHigh}};
      }
    }
    return null;
  }

  private static double [] getInwardNormal(double [] start, double [] end, double [] center) {
    double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
    double [] normal = {-(end [1] - start [1]) / length, (end [0] - start [0]) / length};
    if (normal [0] * (center [0] - start [0]) + normal [1] * (center [1] - start [1]) < 0) {
      normal [0] = -normal [0];
      normal [1] = -normal [1];
    }
    return normal;
  }

  /**
   * Returns how far before its end the look from an eye to a point 3 cm beyond the given point, both
   * at the same height, meets a first face, or <code>NaN</code> if no face is in its way.
   */
  private static double getHiddenLength(List<float [][]> faces, double eyeX, double eyeY, double x, double y, double height) {
    double length = Math.hypot(x - eyeX, y - eyeY);
    double [] origin = {eyeX, eyeY, height};
    double [] direction = {(x - eyeX) * (length + 3) / length, (y - eyeY) * (length + 3) / length, 0};
    double first = Double.NaN;
    for (float [][] face : faces) {
      for (int i = 1; i + 1 < face.length; i++) {
        double t = getCrossing(origin, direction, face [0], face [i], face [i + 1]);
        if (!Double.isNaN(t) && !(first <= t)) {
          first = t;
        }
      }
    }
    return Double.isNaN(first) ? Double.NaN : (1 - first) * (length + 3);
  }

  /**
   * Returns where the segment from <code>origin</code> to <code>origin + direction</code> crosses
   * a triangle, from 0 at its start to 1 at its end, or <code>NaN</code> if it doesn't cross it.
   */
  private static double getCrossing(double [] origin, double [] direction, float [] a, float [] b, float [] c) {
    double e1x = b [0] - a [0], e1y = b [1] - a [1], e1z = b [2] - a [2];
    double e2x = c [0] - a [0], e2y = c [1] - a [1], e2z = c [2] - a [2];
    double px = direction [1] * e2z - direction [2] * e2y;
    double py = direction [2] * e2x - direction [0] * e2z;
    double pz = direction [0] * e2y - direction [1] * e2x;
    double determinant = e1x * px + e1y * py + e1z * pz;
    if (Math.abs(determinant) < 1E-9) {
      return Double.NaN;
    }
    double tx = origin [0] - a [0], ty = origin [1] - a [1], tz = origin [2] - a [2];
    double u = (tx * px + ty * py + tz * pz) / determinant;
    if (u < 0 || u > 1) {
      return Double.NaN;
    }
    double qx = ty * e1z - tz * e1y;
    double qy = tz * e1x - tx * e1z;
    double qz = tx * e1y - ty * e1x;
    double v = (direction [0] * qx + direction [1] * qy + direction [2] * qz) / determinant;
    if (v < 0 || u + v > 1) {
      return Double.NaN;
    }
    double t = (e2x * qx + e2y * qy + e2z * qz) / determinant;
    return t >= 0 && t <= 1 ? t : Double.NaN;
  }

  /**
   * Reports the dormers that open on a room whose floor stops short of their walls: the space
   * between the floor and the front of the dormer is open on the rooms below.
   */
  private static void checkDormerFloors(Home home, List<Room> rooms, List<Issue> issues, int [] counts) {
    for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
      if (!isViewable(roof.piece.getLevel())) {
        continue;
      }
      int dormer = 0;
      for (AssistantRoofGeometry.Part part : roof.model.getGeometry().getParts()) {
        if (!part.isDormer()) {
          continue;
        }
        dormer++;
        double [][] polygon = part.getPolygon();
        if (polygon == null || polygon.length < 3) {
          continue;
        }
        Area dormerArea = HomeDefects.getArea(AssistantRoofGeometry.toFloats(polygon));
        // The level it opens on: the highest one that has rooms 1.5 m at least under the ceiling of the dormer
        double [] center = AssistantRoofGeometry.getCenter(polygon);
        double dormerCeiling = roof.model.getGeometry().getCeilingHeight(center [0], center [1]) + roof.elevation;
        Level level = null;
        boolean levelFound = false;
        for (Room room : rooms) {
          Level roomLevel = room.getLevel();
          // A home without levels has its rooms at the elevation 0
          if (isFloor(room) && HomeDefects.getElevation(roomLevel) <= dormerCeiling - 150
              && (!levelFound || HomeDefects.getElevation(roomLevel) > HomeDefects.getElevation(level))
              && HomeDefects.getArea(room.getPoints()).getBounds2D().intersects(dormerArea.getBounds2D())) {
            level = roomLevel;
            levelFound = true;
          }
        }
        if (!levelFound || Double.isNaN(dormerCeiling)) {
          continue;
        }
        Area open = new Area(dormerArea);
        Area floors = new Area();
        Room opened = null;
        double largest = 0;
        for (Room room : rooms) {
          // A room that hides its floor is reported by another check
          if (room.getLevel() == level && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)) {
            Area floor = HomeDefects.getArea(room.getPoints());
            if (floor.getBounds2D().intersects(dormerArea.getBounds2D())) {
              floor.intersect(dormerArea);
              double surface = HomeDefects.getSurface(floor);
              if (surface > largest) {
                largest = surface;
                opened = room;
              }
              floors.add(floor);
            }
          }
        }
        // A dormer over no room, as over a room open on two stories, lights the space under it
        if (opened == null || HomeDefects.getSurface(floors) < 2000) {
          continue;
        }
        open.subtract(floors);
        // The walls that stand on that floor or come up through it from a level below hide what is under them
        float floorElevation = HomeDefects.getElevation(level);
        for (Wall wall : home.getWalls()) {
          if (open.isEmpty()) {
            break;
          }
          float wallBase = HomeDefects.getElevation(wall.getLevel());
          if (wall.getLevel() == level
              || isViewable(wall.getLevel()) && wallBase <= floorElevation + 1
                  && wallBase + Math.min(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1))
                      > floorElevation + 1) {
            open.subtract(HomeDefects.getArea(wall.getPoints()));
          }
        }
        // The largest part without floor: slivers between rooms and walls don't add up
        double surface = 0;
        Rectangle2D bounds = null;
        float [][] openOutline = null;
        for (float [][] outline : HomeCeilingGaps.getOutlines(open)) {
          Area openPart = HomeDefects.getArea(outline);
          double partSurface = HomeDefects.getSurface(openPart);
          Rectangle2D partBounds = openPart.getBounds2D();
          if (partSurface > surface && Math.min(partBounds.getWidth(), partBounds.getHeight()) >= 8) {
            surface = partSurface;
            bounds = partBounds;
            openOutline = outline;
          }
        }
        if (surface >= 2500 && bounds != null) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.DORMER_OPEN_BELOW, "The dormer " + dormer + " of the roof "
              + HomeDefects.name(HomeItemIds.getId(roof.piece) != null ? HomeItemIds.getId(roof.piece) : "", roof.piece.getName())
              + " opens on " + label(opened, rooms) + ", whose floor stops short of it: "
              + HomeDefects.format(Math.round(surface / 100.) / 100.) + " m2 between its walls, at x " + Math.round(bounds.getMinX())
              + "-" + Math.round(bounds.getMaxX()) + ", y " + Math.round(bounds.getMinY()) + "-" + Math.round(bounds.getMaxY())
              + ", have no floor, so the rooms below show from there. Bring the room up to the walls of the dormer "
              + "(modify_room with \"points\"); outline of that part " + describeOutline(openOutline), opened, roof.piece));
        }
      }
    }
  }

  /**
   * Reports the roofs with gutters and an overhang whose model was built when the downspouts came down
   * at the start of each gutter, under the corner of the overhang.
   */
  private static void checkDownspouts(List<HomePieceOfFurniture> furniture, List<Issue> issues, int [] counts) {
    for (HomePieceOfFurniture piece : furniture) {
      if (!piece.isVisible() || !isViewable(piece.getLevel())
          || piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) == null
          || piece.getProperty(AssistantShapeCommands.ROOF_BUILD_PROPERTY) != null) {
        continue;
      }
      Map<String, Object> spec = HomeRoofs.getSpec(piece);
      if (spec == null || spec.get("downspouts") instanceof List || Boolean.FALSE.equals(spec.get("downspouts"))) {
        continue;
      }
      boolean gutters = Boolean.TRUE.equals(spec.get("gutters"));
      double overhang = spec.get("overhang") instanceof Number ? ((Number)spec.get("overhang")).doubleValue()
          : AssistantRoofModel.DEFAULT_OVERHANG;
      if (spec.get("edges") instanceof List) {
        for (Object edge : (List<?>)spec.get("edges")) {
          if (edge instanceof Map) {
            gutters |= Boolean.TRUE.equals(((Map<?, ?>)edge).get("gutter")) || ((Map<?, ?>)edge).get("gutter_spans") instanceof List;
            if (((Map<?, ?>)edge).get("overhang") instanceof Number) {
              overhang = Math.max(overhang, ((Number)((Map<?, ?>)edge).get("overhang")).doubleValue());
            }
          }
        }
      }
      if (gutters && overhang >= 15) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.DOWNSPOUT_OFF_WALL, label(piece, furniture) + " has downspouts placed "
            + "at the start of each gutter by an earlier version: with its overhang of " + round(overhang) + " cm they come down "
            + "under the corners of the roof, away from the walls. fix_home builds the roof again with its downspouts against "
            + "the walls", piece, null));
      }
    }
  }

  /**
   * Returns the points of an outline, the ones that follow each other on a line left out, 12 of them at most.
   */
  private static String describeOutline(float [][] points) {
    List<float []> kept = new ArrayList<float []>();
    for (int i = 0; i < points.length; i++) {
      float [] previous = points [(i + points.length - 1) % points.length];
      float [] next = points [(i + 1) % points.length];
      double cross = (points [i][0] - previous [0]) * (next [1] - points [i][1])
          - (points [i][1] - previous [1]) * (next [0] - points [i][0]);
      if (Math.abs(cross) > 1) {
        kept.add(new float [] {Math.round(points [i][0]), Math.round(points [i][1])});
      }
    }
    if (kept.size() < 3 || kept.size() > 12) {
      return "(" + points.length + " points)";
    }
    return HomeCeilingGaps.describeOutline(kept.toArray(new float [kept.size()][]));
  }

  private static String label(Room room, List<Room> rooms) {
    return HomeDefects.name(HomeDefects.id(room, "R", rooms.indexOf(room)), room.getName());
  }

  private static String label(HomePieceOfFurniture piece, List<HomePieceOfFurniture> furniture) {
    return HomeDefects.name(HomeDefects.id(piece, "F", furniture.indexOf(piece)), piece.getName());
  }

  private static String round(double value) {
    return HomeDefects.format(Math.round(value * 10) / 10.);
  }

  private static boolean isViewable(Level level) {
    return level == null || level.isViewable();
  }

  private static boolean isFloor(Room room) {
    return room.getPointCount() >= 3 && isViewable(room.getLevel()) && room.isFloorVisible()
        && !HomeCeilingGaps.isCeilingOnly(room);
  }

  private static double getDistanceToSides(float [][] polygon, double x, double y) {
    double distance = Double.MAX_VALUE;
    for (int i = 0; i < polygon.length; i++) {
      float [] next = polygon [(i + 1) % polygon.length];
      distance = Math.min(distance, Line2D.ptSegDist(polygon [i][0], polygon [i][1], next [0], next [1], x, y));
    }
    return distance;
  }

  /**
   * Returns the distance from a point to the first side of a polygon met in a direction, or NaN.
   */
  private static double getDistanceAlong(float [][] polygon, double x, double y, double dx, double dy) {
    double distance = Double.NaN;
    for (int i = 0; i < polygon.length; i++) {
      float [] point = polygon [i];
      float [] next = polygon [(i + 1) % polygon.length];
      double ex = next [0] - point [0];
      double ey = next [1] - point [1];
      double determinant = dx * ey - dy * ex;
      if (Math.abs(determinant) < 1E-9) {
        continue;
      }
      double t = ((point [0] - x) * ey - (point [1] - y) * ex) / determinant;
      double s = ((point [0] - x) * dy - (point [1] - y) * dx) / determinant;
      if (t > 0 && s >= -1E-6 && s <= 1 + 1E-6 && !(t >= distance)) {
        distance = t;
      }
    }
    return distance;
  }

  // ---- Walls ----

  /**
   * Reports the ends of walls joined to a wall they aren't at, and the free ends that stop less than
   * {@value #END_REACH} cm from the side of the wall they run to.
   */
  private static void checkWallEnds(Home home, List<Wall> walls, List<Issue> issues, int [] counts) {
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!homeWalls.contains(wall) || wall.getLength() < 10 || !isViewable(wall.getLevel())) {
        continue;
      }
      for (int end = 0; end < 2; end++) {
        Wall joined = end == 0 ? wall.getWallAtStart() : wall.getWallAtEnd();
        float x = end == 0 ? wall.getXStart() : wall.getXEnd();
        float y = end == 0 ? wall.getYStart() : wall.getYEnd();
        String endName = end == 0 ? "start" : "end";
        if (joined != null) {
          double distance = Math.min(joined.containsPoint(x, y, 0) ? 0 : getDistanceToSides(joined.getPoints(), x, y),
              Math.min(Math.hypot(x - joined.getXStart(), y - joined.getYStart()),
                  Math.hypot(x - joined.getXEnd(), y - joined.getYEnd())));
          // Two walls joined to each other far away are reported once
          boolean reported = (joined.getWallAtStart() == wall || joined.getWallAtEnd() == wall)
              && walls.indexOf(joined) >= 0 && walls.indexOf(joined) < i;
          if (distance > AssistantWallSplitCommands.STALE_JOIN_DISTANCE && homeWalls.contains(joined) && !reported) {
            HomeDiagnostics.add(issues, counts, new Issue(Type.STALE_JOIN, HomeDefects.id(wall, "W", i) + " is joined at its "
                + endName + " (" + round(x) + ", " + round(y) + ") to " + HomeDefects.id(joined, "W", walls.indexOf(joined))
                + ", which is " + round(distance) + " cm from there: the corner drawn between them is wrong. fix_home drops that join",
                wall, joined, true, end));
          }
          continue;
        }
        if (!HomeDefects.isStraight(wall)) {
          continue;
        }
        // The direction that lengthens the wall at this end
        double dx = (end == 0 ? wall.getXStart() - wall.getXEnd() : wall.getXEnd() - wall.getXStart()) / wall.getLength();
        double dy = (end == 0 ? wall.getYStart() - wall.getYEnd() : wall.getYEnd() - wall.getYStart()) / wall.getLength();
        boolean inWall = false;
        Wall closest = null;
        double closestDistance = END_REACH;
        for (Wall other : homeWalls) {
          if (other == wall || other.getLevel() != wall.getLevel() || other.getLength() < HomeDiagnostics.TINY_WALL_LENGTH) {
            continue;
          }
          float [][] points = other.getPoints();
          if (other.containsPoint(x, y, END_GAP_TOLERANCE)) {
            inWall = true;
            break;
          }
          double distance = getDistanceAlong(points, x, y, dx, dy);
          if (!Double.isNaN(distance) && distance <= closestDistance) {
            closestDistance = distance;
            closest = other;
          }
        }
        if (inWall || closest == null) {
          continue;
        }
        // Two free ends that face each other are a wall gap
        boolean freeEnds = false;
        for (int otherEnd = 0; otherEnd < 2; otherEnd++) {
          freeEnds |= (otherEnd == 0 ? closest.getWallAtStart() : closest.getWallAtEnd()) == null
              && Math.hypot(x - (otherEnd == 0 ? closest.getXStart() : closest.getXEnd()),
                  y - (otherEnd == 0 ? closest.getYStart() : closest.getYEnd())) <= HomeDiagnostics.WALL_GAP_TOLERANCE;
        }
        if (freeEnds) {
          continue;
        }
        // Into the wall it runs to, by half its thickness at most
        double length = closestDistance + Math.min(closest.getThickness() / 2, 10);
        HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_END_UNJOINED, HomeDefects.id(wall, "W", i) + " stops at ("
            + round(x) + ", " + round(y) + "), " + round(closestDistance) + " cm short of the side of "
            + HomeDefects.id(closest, "W", walls.indexOf(closest)) + ", and its " + endName + " isn't joined to a wall: "
            + "the face of its end and the gap show. fix_home lengthens it into that wall", wall, closest, true, end)
            .setData(new float [] {(float)(x + dx * length), (float)(y + dy * length)}));
      }
    }
  }

  /**
   * Reports the walls whose top is level with the floor of a room of another level, where no
   * wall of that level stands on them.
   */
  private static void checkWallTopsInFloors(Home home, List<Wall> walls, List<Room> rooms, List<Issue> issues, int [] counts) {
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    for (int i = 0; i < walls.size(); i++) {
      Wall wall = walls.get(i);
      if (!homeWalls.contains(wall) || wall.getLength() < 10 || !isViewable(wall.getLevel())
          || Math.abs(HomeDefects.getWallHeight(home, wall, 0) - HomeDefects.getWallHeight(home, wall, 1)) > 0.5) {
        continue;
      }
      float base = HomeDefects.getElevation(wall.getLevel());
      float top = base + HomeDefects.getWallHeight(home, wall, 0);
      Area wallArea = null;
      for (Room room : rooms) {
        Level level = room.getLevel();
        if (!isFloor(room) || level == null || level == wall.getLevel() || level.getElevation() <= base + 1
            || top < level.getElevation() - FLOOR_TOP_TOLERANCE || top > level.getElevation() + FLOOR_CURB_HEIGHT) {
          continue;
        }
        if (wallArea == null) {
          wallArea = HomeDefects.getArea(wall.getPoints());
        }
        Area stripe = HomeDefects.getArea(room.getPoints());
        if (!stripe.getBounds2D().intersects(wallArea.getBounds2D())) {
          continue;
        }
        stripe.intersect(wallArea);
        for (Wall upperWall : homeWalls) {
          if (upperWall.getLevel() == level && !stripe.isEmpty()) {
            stripe.subtract(HomeDefects.getArea(upperWall.getPoints()));
          }
        }
        double surface = HomeDefects.getSurface(stripe);
        if (surface >= 300) {
          Rectangle2D bounds = stripe.getBounds2D();
          HomeDiagnostics.add(issues, counts, new Issue(Type.WALL_TOP_IN_FLOOR, HomeDefects.id(wall, "W", i) + " ("
              + (wall.getLevel() != null ? wall.getLevel().getName() + ", " : "") + round(top - base) + " cm high) has its top at "
              + round(top) + " cm, in the floor of " + label(room, rooms) + " (" + level.getName() + ", " + round(level.getElevation())
              + " cm): it shows as a stripe across that floor at x " + Math.round(bounds.getMinX()) + "-" + Math.round(bounds.getMaxX())
              + ", y " + Math.round(bounds.getMinY()) + "-" + Math.round(bounds.getMaxY()) + ". fix_home lowers it 1 cm under the floor",
              wall, room, true, level.getElevation() - 1 - base));
          break;
        }
      }
    }
  }

  // ---- Floors ----

  /**
   * Reports the rooms that hide their floor over rooms of a level below whose ceiling is under them.
   */
  private static void checkHiddenFloors(Home home, List<Room> rooms, List<Issue> issues, int [] counts) {
    for (Room room : rooms) {
      Level level = room.getLevel();
      if (room.getPointCount() < 3 || level == null || !level.isViewable() || room.isFloorVisible()
          || HomeCeilingGaps.isCeilingOnly(room)) {
        continue;
      }
      Area roomArea = null;
      double surface = 0;
      Room below = null;
      for (Room other : rooms) {
        Level otherLevel = other.getLevel();
        if (other == room || other.getPointCount() < 3 || !isViewable(otherLevel)
            || HomeDefects.getElevation(otherLevel) >= level.getElevation() - 1 || HomeCeilingGaps.isCeilingOnly(other)) {
          continue;
        }
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, other);
        // The ceiling of a room higher than this floor is the one of a room open on two stories
        if (Double.isNaN(ceiling) || ceiling > level.getElevation() + 5
            || ceiling < level.getElevation() - level.getFloorThickness() - 40) {
          continue;
        }
        if (roomArea == null) {
          roomArea = HomeDefects.getArea(room.getPoints());
        }
        Area common = HomeDefects.getArea(other.getPoints());
        if (!common.getBounds2D().intersects(roomArea.getBounds2D())) {
          continue;
        }
        common.intersect(roomArea);
        double commonSurface = HomeDefects.getSurface(common);
        if (commonSurface > 2500) {
          if (below == null || commonSurface > surface) {
            below = other;
          }
          surface += commonSurface;
        }
      }
      if (below != null && surface >= 10000) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.FLOOR_HIDDEN_OVER_ROOM, label(room, rooms) + " (" + level.getName()
            + ") hides its floor over " + HomeDefects.format(Math.round(surface / 100.) / 100.) + " m2 of the rooms below, as "
            + label(below, rooms) + ": their ceiling is drawn from under it only, so those rooms show from " + label(room, rooms)
            + ". Show its floor (modify_room with \"floor_visible\":true) unless nobody looks into that room", room, below));
      }
    }
  }

  /**
   * Reports the sides of rooms that run along a wall and stop {@value #MIN_ROOM_WALL_GAP} to {@value #MAX_ROOM_WALL_GAP} cm short
   * of its face: no floor is drawn in the wedge between them.
   */
  private static void checkRoomWallGaps(Home home, List<Room> rooms, List<Issue> issues, int [] counts) {
    List<Wall> homeWalls = new ArrayList<Wall>(home.getWalls());
    List<Room> homeRooms = home.getRooms();
    for (Room room : rooms) {
      Level level = room.getLevel();
      if (!isFloor(room)) {
        continue;
      }
      float [][] points = room.getPoints();
      // The walls and the rooms that may be along its sides
      Rectangle2D bounds = HomeDefects.getArea(points).getBounds2D();
      bounds.setRect(bounds.getX() - 20, bounds.getY() - 20, bounds.getWidth() + 40, bounds.getHeight() + 40);
      List<Wall> walls = new ArrayList<Wall>();
      List<float [][]> wallPoints = new ArrayList<float [][]>();
      for (Wall wall : homeWalls) {
        if (wall.getLevel() == level && wall.getLength() >= 10) {
          float [][] polygon = wall.getPoints();
          if (HomeDefects.getArea(polygon).getBounds2D().intersects(bounds)) {
            walls.add(wall);
            wallPoints.add(polygon);
          }
        }
      }
      if (walls.isEmpty()) {
        continue;
      }
      boolean clockwise = room.isClockwise();
      double worstGap = 0;
      Wall worstWall = null;
      float [] worstPlace = null;
      for (int i = 0; i < points.length; i++) {
        float [] point = points [i];
        float [] next = points [(i + 1) % points.length];
        double length = Math.hypot(next [0] - point [0], next [1] - point [1]);
        if (length < 30) {
          continue;
        }
        // Toward the outside of the room
        double nx = (next [1] - point [1]) / length * (clockwise ? 1 : -1);
        double ny = -(next [0] - point [0]) / length * (clockwise ? 1 : -1);
        int count = (int)Math.max(4, Math.min(24, length / 20));
        int gaps = 0;
        int along = 0;
        double sideGap = 0;
        Wall sideWall = null;
        float [] sidePlace = null;
        for (int j = 0; j < count; j++) {
          double t = (j + 0.5) / count;
          double x = point [0] + (next [0] - point [0]) * t;
          double y = point [1] + (next [1] - point [1]) * t;
          float outX = (float)(x + nx * 0.3);
          float outY = (float)(y + ny * 0.3);
          boolean covered = false;
          for (int k = 0; k < walls.size() && !covered; k++) {
            covered = walls.get(k).containsPoint(outX, outY, 0.05f);
          }
          if (covered) {
            along++;
            continue;
          }
          for (Room other : homeRooms) {
            if (other != room && other.getLevel() == level && other.getPointCount() >= 3 && other.isFloorVisible()
                && other.containsPoint(outX, outY, 0.05f)) {
              covered = true;
              break;
            }
          }
          if (covered) {
            continue;
          }
          double gap = Double.NaN;
          Wall gapWall = null;
          for (int k = 0; k < walls.size(); k++) {
            double distance = getDistanceAlong(wallPoints.get(k), x, y, nx, ny);
            if (!Double.isNaN(distance) && !(distance >= gap)) {
              gap = distance;
              gapWall = walls.get(k);
            }
          }
          if (!Double.isNaN(gap) && gap <= MAX_ROOM_WALL_GAP) {
            along++;
            if (gap > MIN_ROOM_WALL_GAP) {
              gaps++;
              if (gap > sideGap) {
                sideGap = gap;
                sideWall = gapWall;
                sidePlace = new float [] {(float)x, (float)y};
              }
            }
          }
        }
        // A side that runs along walls over most of its length, and leaves a wedge over a fifth of it at least
        if (along * 10 >= count * 8 && gaps * 5 >= count && sideGap > worstGap) {
          worstGap = sideGap;
          worstWall = sideWall;
          worstPlace = sidePlace;
        }
      }
      if (worstWall != null) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.ROOM_WALL_GAP, label(room, rooms) + " stops up to " + round(worstGap)
            + " cm short of the face of " + HomeDefects.id(worstWall, "W", homeWalls.indexOf(worstWall)) + ", as at ("
            + Math.round(worstPlace [0]) + ", " + Math.round(worstPlace [1]) + "): no floor nor ceiling is drawn in the wedge between "
            + "them. Move the points of the room to the face of the wall (modify_room with \"points\")", room, worstWall));
      }
    }
  }

  // ---- Furniture ----

  /**
   * Returns <code>true</code> if a piece is a part of the building or of its site rather than a
   * thing placed in it.
   */
  private static boolean isBuildingPart(HomePieceOfFurniture piece) {
    return piece.isDoorOrWindow() || piece.getStaircaseCutOutShape() != null
        || piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) != null
        || piece.getProperty(AssistantCommandExecutor.AUTO_ROOF_PROPERTY) != null
        || piece.getProperty(AssistantShapeCommands.ROOM_CEILING_PIECE_PROPERTY) != null
        || piece.getProperty(AssistantShapeCommands.ROOM_SLAB_PROPERTY) != null
        || piece.getProperty(AssistantShapeCommands.ROOF_WINDOW_PROPERTY) != null
        || piece.getProperty(AssistantRailingCommands.RAILING_PROPERTY) != null
        || piece.getProperty(AssistantStairCommands.PART_PROPERTY) != null
        || piece.getProperty(AssistantFenceCommands.FENCE_PROPERTY) != null
        || HomeTerrain.isTerrain(piece);
  }

  /**
   * Reports the pieces of a level that hang less than {@value #MAX_HANG} cm under the ceiling
   * of a room of a level below.
   */
  private static void checkFurnitureThroughCeilings(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                                    List<Issue> issues, int [] counts) {
    for (HomePieceOfFurniture piece : furniture) {
      Level level = piece.getLevel();
      if (!piece.isVisible() || level == null || !level.isViewable() || isBuildingPart(piece)
          || "slab".equals(piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY))
          || piece.getProperty(AssistantPlantCommands.PLANT_PROPERTY) != null) {
        continue;
      }
      if (AssistantDeviceCommands.getRun(piece) != null) {
        // A cable, a pipe or a duct: its way, not its box
        checkRunThroughCeilings(home, piece, furniture, rooms, issues, counts);
        continue;
      }
      float bottom = piece.getGroundElevation();
      float top = bottom + piece.getHeight();
      Area pieceArea = null;
      // What the lower ceilings of other rooms at the same place hide of the piece
      Area hidden = null;
      for (Room room : rooms) {
        Level roomLevel = room.getLevel();
        if (room.getPointCount() < 3 || roomLevel == level || !isViewable(roomLevel)
            || HomeDefects.getElevation(roomLevel) >= level.getElevation() - 1 || HomeCeilingGaps.isCeilingOnly(room)) {
          continue;
        }
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        if (Double.isNaN(ceiling) || bottom > ceiling - 2 || bottom < ceiling - MAX_HANG || top < ceiling + 2) {
          continue;
        }
        if (pieceArea == null) {
          pieceArea = HomeDefects.getArea(piece.getPoints());
        }
        Area common = HomeDefects.getArea(room.getPoints());
        if (!common.getBounds2D().intersects(pieceArea.getBounds2D())) {
          continue;
        }
        common.intersect(pieceArea);
        if (hidden == null) {
          hidden = new Area();
          for (Room lowerRoom : rooms) {
            // A room drawn in another one with a lower ceiling, as a bay window: its ceiling is the one that shows
            if (lowerRoom.getPointCount() >= 3 && lowerRoom.getLevel() != level && isViewable(lowerRoom.getLevel())
                && lowerRoom != room) {
              Area lowerArea = HomeDefects.getArea(lowerRoom.getPoints());
              if (lowerArea.getBounds2D().intersects(pieceArea.getBounds2D())) {
                double lowerCeiling = HomeCeilingGaps.getOwnCeilingElevation(home, lowerRoom);
                if (!Double.isNaN(lowerCeiling) && lowerCeiling <= bottom + 2) {
                  hidden.add(lowerArea);
                }
              }
            }
          }
        }
        common.subtract(hidden);
        Rectangle2D commonBounds = common.getBounds2D();
        // A piece in the thickness of the walls of the room, as the foot of a roof, isn't in it
        double commonSurface = HomeDefects.getSurface(common);
        // The box of a part of a roof tells little of its shape: it's in a room when a good part of it is over it
        if (commonSurface >= 200 && Math.min(commonBounds.getWidth(), commonBounds.getHeight()) >= 10
            && (!HomeItemTags.hasTag(piece, "roof") || commonSurface >= 0.4 * piece.getWidth() * piece.getDepth())) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.FURNITURE_THROUGH_CEILING, label(piece, furniture) + " ("
              + level.getName() + ") goes down to " + round(bottom) + " cm, " + round(ceiling - bottom) + " cm under the ceiling of "
              + label(room, rooms) + " (" + round(ceiling) + " cm): it hangs through that ceiling. Raise it by "
              + round(ceiling - bottom) + " cm (modify_furniture with \"elevation\":" + round(piece.getElevation() + ceiling - bottom)
              + " and a smaller \"height\")", piece, room));
          break;
        }
      }
    }
  }

  /**
   * Reports a run whose way, segment by segment, passes under the ceiling of a room of a level below.
   * The parts that go up or down, as a riser in a wall, cross a ceiling where they should.
   */
  private static void checkRunThroughCeilings(Home home, HomePieceOfFurniture piece, List<HomePieceOfFurniture> furniture,
                                              List<Room> rooms, List<Issue> issues, int [] counts) {
    Level level = piece.getLevel();
    List<double []> points = AssistantDeviceCommands.getRunPoints(AssistantDeviceCommands.getRun(piece));
    double floor = level.getElevation();
    List<Room> lowerRooms = new ArrayList<Room>();
    List<Double> ceilings = new ArrayList<Double>();
    for (Room room : rooms) {
      Level roomLevel = room.getLevel();
      if (room.getPointCount() >= 3 && roomLevel != level && isViewable(roomLevel)
          && HomeDefects.getElevation(roomLevel) < floor - 1 && !HomeCeilingGaps.isCeilingOnly(room)) {
        double ceiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
        if (!Double.isNaN(ceiling)) {
          lowerRooms.add(room);
          ceilings.add(Double.valueOf(ceiling));
        }
      }
    }
    Room hungRoom = null;
    double hung = 0;
    double deepest = 0;
    double hungCeiling = 0;
    for (int i = 1; i < points.size() && !lowerRooms.isEmpty(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
      if (flat < 5 || flat < Math.abs(end [2] - start [2])) {
        continue;
      }
      int steps = Math.max(1, (int)Math.ceil(flat / 5));
      for (int step = 0; step < steps; step++) {
        double t = (step + 0.5) / steps;
        float x = (float)(start [0] + (end [0] - start [0]) * t);
        float y = (float)(start [1] + (end [1] - start [1]) * t);
        double z = floor + start [2] + (end [2] - start [2]) * t;
        // The lowest ceiling over that point is the one that shows
        Room room = null;
        double ceiling = Double.MAX_VALUE;
        for (int j = 0; j < lowerRooms.size(); j++) {
          if (ceilings.get(j).doubleValue() < ceiling && lowerRooms.get(j).containsPoint(x, y, 0)) {
            room = lowerRooms.get(j);
            ceiling = ceilings.get(j).doubleValue();
          }
        }
        if (room != null && z < ceiling - 2 && z > ceiling - MAX_HANG) {
          hung += flat / steps;
          if (ceiling - z > deepest) {
            deepest = ceiling - z;
            hungRoom = room;
            hungCeiling = ceiling;
          }
        }
      }
    }
    if (hungRoom != null && hung >= 15) {
      HomeDiagnostics.add(issues, counts, new Issue(Type.FURNITURE_THROUGH_CEILING, label(piece, furniture) + " ("
          + level.getName() + ") runs " + round(deepest) + " cm under the ceiling of " + label(hungRoom, rooms) + " ("
          + round(hungCeiling) + " cm) along " + round(hung) + " cm: it hangs through that ceiling. Route it again inside the floor "
          + "(add_run with \"via\":\"floor\" keeps it there), or give its \"points\" higher", piece, hungRoom));
    }
  }

  /**
   * Reports the pieces that stand under the floor of a room outdoors, as a deck, and come through it.
   */
  private static void checkFurnitureThroughOutdoorFloors(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                                         Map<Room, Boolean> outdoorRooms, List<Issue> issues, int [] counts) {
    for (HomePieceOfFurniture piece : furniture) {
      if (!piece.isVisible() || !isViewable(piece.getLevel()) || isBuildingPart(piece)
          || piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY) != null
          || HomeItemTags.hasTag(piece, "structure") || HomeItemTags.hasTag(piece, "roof")) {
        continue;
      }
      float bottom = piece.getGroundElevation();
      float top = bottom + piece.getHeight();
      for (Room room : rooms) {
        Level level = room.getLevel();
        if (!isFloor(room) || level == null
            || level.getElevation() - level.getFloorThickness() < bottom + DOOR_STEP || top < level.getElevation() + DOOR_STEP
            || !room.containsPoint(piece.getX(), piece.getY(), 0)) {
          continue;
        }
        Boolean outdoors = outdoorRooms.get(room);
        if (outdoors == null) {
          outdoors = Boolean.valueOf(HomeDefects.isOutdoorRoom(home, room));
          outdoorRooms.put(room, outdoors);
        }
        if (outdoors.booleanValue()) {
          HomeDiagnostics.add(issues, counts, new Issue(Type.UNDER_FLOOR_OUTDOORS, label(piece, furniture) + " stands at "
              + round(bottom) + " cm, under the floor of " + label(room, rooms) + " (" + level.getName() + ", "
              + round(level.getElevation()) + " cm), and comes through it up to " + round(top) + " cm. If it stands on that floor, "
              + "put it on it (modify_furniture with \"level\":\"" + level.getName() + "\" and \"elevation\":0)",
              piece, room));
          break;
        }
      }
    }
  }

  /**
   * Reports the railings of which more than a third stands over no floor, wall nor piece.
   */
  private static void checkRailings(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                    List<Issue> issues, int [] counts) {
    for (HomePieceOfFurniture piece : furniture) {
      String spec = piece.getProperty(AssistantRailingCommands.RAILING_PROPERTY);
      if (spec == null || !piece.isVisible() || !isViewable(piece.getLevel())) {
        continue;
      }
      List<float []> points = new ArrayList<float []>();
      try {
        Object parsed = JSONParser.parse(spec);
        Object value = parsed instanceof Map ? ((Map<?, ?>)parsed).get("points") : null;
        if (value instanceof List) {
          for (Object point : (List<?>)value) {
            if (!(point instanceof List) || ((List<?>)point).size() != 2
                || !(((List<?>)point).get(0) instanceof Number) || !(((List<?>)point).get(1) instanceof Number)) {
              // A railing along stairs, or one that can't be read
              points = null;
              break;
            }
            points.add(new float [] {((Number)((List<?>)point).get(0)).floatValue(), ((Number)((List<?>)point).get(1)).floatValue()});
          }
        }
      } catch (RuntimeException ex) {
        points = null;
      }
      if (points == null || points.size() < 2) {
        continue;
      }
      float bottom = piece.getGroundElevation();
      // What may bear it: the floors, the walls and the pieces whose top is at its foot
      List<Area> supports = new ArrayList<Area>();
      List<Float> margins = new ArrayList<Float>();
      for (Room room : rooms) {
        if (isFloor(room) && Math.abs(HomeDefects.getElevation(room.getLevel()) - bottom) <= 15) {
          supports.add(HomeDefects.getArea(room.getPoints()));
        }
      }
      for (Wall wall : home.getWalls()) {
        float base = HomeDefects.getElevation(wall.getLevel());
        float top = base + Math.max(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1));
        if (isViewable(wall.getLevel()) && base <= bottom + 1 && Math.abs(top - bottom) <= FOOT_TOLERANCE) {
          supports.add(HomeDefects.getArea(wall.getPoints()));
        }
      }
      for (HomePieceOfFurniture other : furniture) {
        if (other != piece && other.isVisible() && isViewable(other.getLevel()) && !other.isDoorOrWindow()
            && other.getProperty(AssistantRailingCommands.RAILING_PROPERTY) == null
            && !HomeTerrain.isTerrain(other) && other.getGroundElevation() <= bottom + 1
            && (other.getStaircaseCutOutShape() != null
                || Math.abs(other.getGroundElevation() + other.getHeight() - bottom) <= FOOT_TOLERANCE)) {
          supports.add(HomeDefects.getArea(other.getPoints()));
        }
      }
      // A railing stands along the edge of what bears it
      float reach = Math.min(piece.getWidth(), piece.getDepth()) / 2 + 3;
      if (points.size() > 2) {
        // The box of a railing with a corner tells nothing of its thickness
        reach = 8;
      }
      int samples = 0;
      int unsupported = 0;
      float [] first = null;
      float [] last = null;
      for (int i = 0; i + 1 < points.size(); i++) {
        float [] point = points.get(i);
        float [] next = points.get(i + 1);
        double length = Math.hypot(next [0] - point [0], next [1] - point [1]);
        int count = (int)Math.max(1, Math.min(40, length / 15));
        for (int j = 0; j < count; j++) {
          float t = (j + 0.5f) / count;
          float x = point [0] + (next [0] - point [0]) * t;
          float y = point [1] + (next [1] - point [1]) * t;
          samples++;
          boolean supported = false;
          Rectangle2D around = new Rectangle2D.Float(x - reach, y - reach, 2 * reach, 2 * reach);
          for (int k = 0; k < supports.size() && !supported; k++) {
            supported = supports.get(k).intersects(around);
          }
          if (!supported) {
            unsupported++;
            if (first == null) {
              first = new float [] {x, y};
            }
            last = new float [] {x, y};
          }
        }
      }
      if (unsupported >= 3 && unsupported * 3 > samples) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.RAILING_UNSUPPORTED, label(piece, furniture) + ", whose foot is at "
            + round(bottom) + " cm, stands over no floor, wall nor piece along " + Math.round(unsupported * 100f / samples)
            + " % of its length, from (" + Math.round(first [0]) + ", " + Math.round(first [1]) + ") to (" + Math.round(last [0])
            + ", " + Math.round(last [1]) + "): the floor it closes stops short of it. Bring the floor of the room up to it "
            + "(modify_room with \"points\"), or move the railing", piece, null));
      }
    }
  }

  /**
   * Returns the elevation of the highest floor at a point that isn't above <code>maxElevation</code>:
   * the floor of a room, the top of a slab, or the ground when the home has no terrain. NaN if unknown.
   */
  private static double getFloorElevation(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                          float x, float y, double maxElevation, List<float [][]> terrain) {
    double floor = Double.NaN;
    for (Room room : rooms) {
      float elevation = HomeDefects.getElevation(room.getLevel());
      if (isFloor(room) && elevation <= maxElevation && !(elevation <= floor) && room.containsPoint(x, y, 0)) {
        floor = elevation;
      }
    }
    for (HomePieceOfFurniture piece : furniture) {
      if (piece.isVisible() && isViewable(piece.getLevel()) && !HomeTerrain.isTerrain(piece)
          && ("slab".equals(piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY)) || piece.getStaircaseCutOutShape() != null)) {
        double top = piece.getGroundElevation() + piece.getHeight();
        if (piece.getStaircaseCutOutShape() != null && piece.containsPoint(x, y, 0)) {
          // Stairs come up to the door
          return maxElevation;
        } else if (top <= maxElevation && !(top <= floor) && piece.containsPoint(x, y, 0)) {
          floor = top;
        }
      }
    }
    if (Double.isNaN(floor)) {
      // The ground
      if (terrain.isEmpty()) {
        return 0;
      }
      for (float [][] triangle : terrain) {
        double determinant = (triangle [1][1] - triangle [2][1]) * (triangle [0][0] - triangle [2][0])
            + (triangle [2][0] - triangle [1][0]) * (triangle [0][1] - triangle [2][1]);
        if (Math.abs(determinant) < 1E-9) {
          continue;
        }
        double a = ((triangle [1][1] - triangle [2][1]) * (x - triangle [2][0]) + (triangle [2][0] - triangle [1][0]) * (y - triangle [2][1])) / determinant;
        double b = ((triangle [2][1] - triangle [0][1]) * (x - triangle [2][0]) + (triangle [0][0] - triangle [2][0]) * (y - triangle [2][1])) / determinant;
        if (a >= -1E-6 && b >= -1E-6 && a + b <= 1 + 1E-6) {
          double height = a * triangle [0][2] + b * triangle [1][2] + (1 - a - b) * triangle [2][2];
          return height <= maxElevation ? height : Double.NaN;
        }
      }
    }
    return floor;
  }

  /**
   * Reports the doors more than {@value #DOOR_STEP} cm above the floor on both of their sides.
   */
  private static void checkDoorsAboveFloors(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                                            List<Issue> issues, int [] counts) {
    List<float [][]> terrain = null;
    for (HomePieceOfFurniture piece : furniture) {
      if (!piece.isDoorOrWindow() || !piece.isVisible() || !isViewable(piece.getLevel())
          || !AssistantScheduleCommands.isDoor(piece) || piece.getProperty(AssistantShapeCommands.ROOF_WINDOW_PROPERTY) != null) {
        continue;
      }
      if (terrain == null) {
        terrain = HomeTerrain.getTriangles(home);
      }
      float bottom = piece.getGroundElevation();
      double reach = piece.getDepth() / 2 + 30;
      double nx = -Math.sin(piece.getAngle());
      double ny = Math.cos(piece.getAngle());
      double [] floors = new double [2];
      for (int side = 0; side < 2; side++) {
        floors [side] = getFloorElevation(home, furniture, rooms, (float)(piece.getX() + (side == 0 ? reach : -reach) * nx),
            (float)(piece.getY() + (side == 0 ? reach : -reach) * ny), bottom + DOOR_STEP, terrain);
      }
      if (Double.isNaN(floors [0]) || Double.isNaN(floors [1])) {
        continue;
      }
      double step = bottom - Math.max(floors [0], floors [1]);
      if (step > DOOR_STEP) {
        HomeDiagnostics.add(issues, counts, new Issue(Type.DOOR_ABOVE_FLOOR, label(piece, furniture) + " has its bottom at "
            + round(bottom) + " cm" + (piece.getLevel() != null ? " (" + piece.getLevel().getName() + ")" : "") + ", "
            + round(step) + " cm above the highest floor at its sides (" + round(floors [0]) + " and " + round(floors [1])
            + " cm): it opens above the floor. Lower it (modify_furniture with \"elevation\":"
            + round(piece.getElevation() - step) + "), or put it on the level of that floor", piece, null));
      }
    }
  }
}

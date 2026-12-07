/*
 * AssistantTrimCommands.java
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

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands that dress the walls of a room and its windows: the moldings that run along the
 * walls (a chair rail, a crown at the ceiling, a wainscot under the rail), and the blinds and
 * curtains of a window. Each one is a piece built from parts along the faces of the walls that
 * face the room, cut at the doors and the windows, or at a window on the side of its room. The
 * piece keeps what it was built from, and is built again after the commands that moved its walls
 * or its window.
 * @author Sweet Home 3D contributors
 */
final class AssistantTrimCommands {
  /** The property of a piece that holds the trim it is: its room, its kind and its description. */
  static final String TRIM_PROPERTY = "assistantTrim";
  /** The property of a piece that holds the window treatment it is: its window and its description. */
  static final String TREATMENT_PROPERTY = "assistantWindowTreatment";

  private static final List<String> KINDS = Arrays.asList("chair_rail", "crown", "wainscot", "baseboard");
  private static final String [] KIND_NAMES = {"Chair rail", "Crown molding", "Wainscot", "Baseboard"};
  private static final List<String> BASEBOARD_PROFILES = Arrays.asList("colonial", "square", "ogee");
  private static final List<String> TREATMENTS = Arrays.asList("blind", "wood_blind", "cellular", "curtain", "sheer", "valance");
  private static final String DEFAULT_COLOR = "#F4F2EC";
  private static final List<String> ADD_TRIM_KEYS = Arrays.asList("action", "room", "id", "walls", "level", "chair_rail", "crown", "wainscot", "baseboard");
  private static final String [][] TRIM_SPEC_KEYS = {
      {"height", "profile_height", "depth", "color"}, {"height", "depth", "color"}, {"height", "depth", "panels", "color"},
      {"height", "depth", "profile", "color"}};
  private static final List<String> TREATMENT_KEYS = Arrays.asList("action", "window", "windows", "id", "room", "type", "color", "drop", "span");
  private static final List<String> BLIND_KEYS = Arrays.asList("slats", "tilt");
  private static final List<String> CURTAIN_KEYS = Arrays.asList("opacity", "fullness", "open", "rod_color", "rod_height", "length");
  private static final List<String> SLATS = Arrays.asList("open", "half", "closed");
  private static final int MAX_PARTS = 150;

  private final Home                     home;
  private final AssistantCommandExecutor executor;
  private boolean                        syncing;

  AssistantTrimCommands(Home home, AssistantCommandExecutor executor) {
    this.home = home;
    this.executor = executor;
  }

  /**
   * Returns the syntax of these commands, for the reference of the commands.
   */
  static String getReference() {
    return "  {\"action\":\"add_trim\",\"room\":\"R1\",\"chair_rail\":{\"height\":86,\"profile_height\":6,\"depth\":2,\"color\":\"#F4F2EC\"},"
        + "\"crown\":{\"height\":10,\"depth\":8},\"wainscot\":{\"height\":92,\"panels\":true},"
        + "\"baseboard\":{\"height\":10,\"depth\":1.5,\"profile\":\"colonial|square|ogee\"}}  "
        + "(moldings along the walls that face a room, each a piece of its own that modify_room takes too with the same keys: "
        + "a chair rail whose middle is at \"height\", a crown molding under the ceiling, a wainscot from the floor up to "
        + "\"height\" with raised panels if \"panels\":true, a baseboard (skirting board) at the foot of the walls, which stops at "
        + "the doors and their casings. \"room\":\"all\" builds them for every indoor room, of one level with \"level\". true in place of an object gives the usual sizes. They have a depth "
        + "and cast a shadow line, where a finish band of modify_wall is only paint. They are cut at the doors and the windows "
        + "they would cross, and built again after the commands that move the walls or the openings of the room. Giving a "
        + "kind again replaces it; \"walls\":[\"W3\"] limits them to these walls)\n"
        + "  {\"action\":\"remove_trim\",\"room\":\"R1\",\"kinds\":[\"crown\"]}  (removes the moldings of a room, all of them without \"kinds\")\n"
        + "  {\"action\":\"add_window_treatment\",\"window\":\"F12\",\"type\":\"blind|wood_blind|cellular|curtain|sheer|valance\","
        + "\"color\":\"#D9BE8C\",\"drop\":0.8}  "
        + "(a blind, curtains or a valance at a window or a glazed door, on the side of the room it opens on, at its size: no place "
        + "to compute. \"drop\" from 0 to 1 is how far a blind is let down, its raised slats stacked at its bottom rail. "
        + "\"slats\":\"closed|half|open\" or \"tilt\" from 0 (flat, lets see through) to 90 turns the slats of a blind or a wood "
        + "blind: closed by default, when it reads as a panel of its color. Curtains and sheers hang in folds from a rod: "
        + "\"open\" from 0 (drawn across the window) to 1 (pulled to its sides), \"fullness\" from 1 (flat) to 3 for the folds, "
        + "\"opacity\" from 0.05 to 1 (0.6 for a sheer), \"rod_height\" above the floor, \"rod_color\", \"length\":\"sill\" to stop "
        + "under the sill. \"windows\":[...] treats several, each with its own; with \"span\":true they get ONE treatment on one "
        + "rod, from the first edge to the last and above the highest of them: list the window above the others too. "
        + "\"room\":\"R1\" chooses the side when rooms are at both sides. It is built again "
        + "when a command moves or resizes its window, and removed with it. A key that a type doesn't read is refused)\n"
        + "  {\"action\":\"remove_window_treatment\",\"window\":\"F12\"}  (removes the treatments of a window)\n";
  }

  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("add_trim".equals(action) || "add_molding".equals(action) || "add_moldings".equals(action)) {
        addTrim(command, tally, notes);
      } else if ("remove_trim".equals(action)) {
        removeTrim(command, tally, notes);
      } else if ("add_window_treatment".equals(action)) {
        addWindowTreatment(command, tally, notes);
      } else if ("remove_window_treatment".equals(action)) {
        removeWindowTreatment(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    }
    return true;
  }

  /**
   * Returns <code>true</code> if a <code>modify_room</code> command asks for moldings.
   */
  static boolean hasTrim(AssistantCommand command) {
    for (String kind : KINDS) {
      if (command.has(kind)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns <code>true</code> if a <code>modify_room</code> command asks for nothing else than moldings.
   */
  static boolean hasOnlyTrim(AssistantCommand command) {
    for (String key : command.getParameters().keySet()) {
      if (!KINDS.contains(key) && !Arrays.asList("action", "id", "room", "ids", "walls").contains(key) && !key.startsWith("_")) {
        return false;
      }
    }
    return true;
  }

  // ---- Moldings ----

  /**
   * A part of a side of a wall that faces a room: its ends, the direction that enters the room, the
   * height of the wall there and the openings along it as {from, to, bottom, top}.
   */
  private static final class Side {
    double x1, y1, x2, y2;
    double nx, ny;
    double height;
    /** The height of the top of the wall at the two ends of the side, which differ where the top of the wall slopes. */
    double startHeight, endHeight;
    Wall   wall;
    List<double []> openings = new ArrayList<double []>();
    /**
     * How far along the side, for each centimeter out of the wall, a molding goes at its start and at its
     * end to be cut on the bisector of the corner it makes there with the molding of the next wall.
     */
    double startMitre, endMitre;
  }

  private Room getRoom(AssistantCommand command) throws IOException {
    String id = command.getString("room") != null ? command.getString("room") : command.getString("id");
    Object item = id != null ? HomeItemIds.find(this.home, id) : null;
    if (!(item instanceof Room)) {
      throw new IOException("give the room with \"room\":\"R#\"" + (id != null ? " (no room " + id + ")" : ""));
    }
    return (Room)item;
  }

  /**
   * Returns the parts of the sides of the straight walls of the level of a room that face it.
   */
  private List<Side> getSides(Room room, List<Wall> onlyWalls) {
    List<Side> sides = new ArrayList<Side>();
    float floor = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() != room.getLevel() || wall.getLength() < 10 || onlyWalls != null && !onlyWalls.contains(wall)
          || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0) {
        continue;
      }
      float [][] points = wall.getPoints();
      if (points.length != 4) {
        continue;
      }
      float wallHeight = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
      float wallHeightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : wallHeight;
      // Its left side from its start to its end, then its right side
      float [][][] faces = {{points [0], points [1]}, {points [3], points [2]}};
      for (float [][] face : faces) {
        double length = Math.hypot(face [1][0] - face [0][0], face [1][1] - face [0][1]);
        if (length < 10) {
          continue;
        }
        double ux = (face [1][0] - face [0][0]) / length;
        double uy = (face [1][1] - face [0][1]) / length;
        // Away from the middle of the wall
        double nx = -uy;
        double ny = ux;
        double middleX = (wall.getXStart() + wall.getXEnd()) / 2;
        double middleY = (wall.getYStart() + wall.getYEnd()) / 2;
        if (nx * ((face [0][0] + face [1][0]) / 2 - middleX) + ny * ((face [0][1] + face [1][1]) / 2 - middleY) < 0) {
          nx = -nx;
          ny = -ny;
        }
        // The parts of the face with the room in front of them
        double step = 4;
        int count = (int)Math.max(1, Math.round(length / step));
        double start = Double.NaN;
        for (int i = 0; i <= count; i++) {
          double t = length * (i + 0.5) / count;
          boolean inside = i < count && room.containsPoint((float)(face [0][0] + ux * t + nx * 4), (float)(face [0][1] + uy * t + ny * 4), 0);
          if (inside && Double.isNaN(start)) {
            start = length * i / count;
          } else if (!inside && !Double.isNaN(start)) {
            double end = length * i / count;
            if (end - start >= 8) {
              Side side = new Side();
              side.x1 = face [0][0] + ux * start;
              side.y1 = face [0][1] + uy * start;
              side.x2 = face [0][0] + ux * end;
              side.y2 = face [0][1] + uy * end;
              side.nx = nx;
              side.ny = ny;
              side.wall = wall;
              side.height = Math.min(wallHeight, wallHeightAtEnd);
              // The top of the wall over its two ends, under a roof that slopes
              double wallLength = wall.getLength();
              double startShare = Math.max(0, Math.min(1, ((side.x1 - wall.getXStart()) * (wall.getXEnd() - wall.getXStart())
                  + (side.y1 - wall.getYStart()) * (wall.getYEnd() - wall.getYStart())) / (wallLength * wallLength)));
              double endShare = Math.max(0, Math.min(1, ((side.x2 - wall.getXStart()) * (wall.getXEnd() - wall.getXStart())
                  + (side.y2 - wall.getYStart()) * (wall.getYEnd() - wall.getYStart())) / (wallLength * wallLength)));
              side.startHeight = wallHeight + (wallHeightAtEnd - wallHeight) * startShare;
              side.endHeight = wallHeight + (wallHeightAtEnd - wallHeight) * endShare;
              addOpenings(side, floor);
              sides.add(side);
            }
            start = Double.NaN;
          }
        }
      }
    }
    // Where two sides meet at a corner, their moldings are cut on its bisector: a molding out of its wall by
    // d ends where it meets the one of the other wall, the corner + d (n1 + n2) / (1 + n1.n2)
    for (Side side : sides) {
      double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
      double ux = (side.x2 - side.x1) / length;
      double uy = (side.y2 - side.y1) / length;
      for (int end = 0; end < 2; end++) {
        double cornerX = end == 0 ? side.x1 : side.x2;
        double cornerY = end == 0 ? side.y1 : side.y2;
        for (Side other : sides) {
          double facing = side.nx * other.nx + side.ny * other.ny;
          if (other == side || Math.abs(facing) > 0.995
              || Math.min(Math.hypot(other.x1 - cornerX, other.y1 - cornerY), Math.hypot(other.x2 - cornerX, other.y2 - cornerY)) > 1.5) {
            continue;
          }
          double mitre = Math.max(-3, Math.min(3, (other.nx * ux + other.ny * uy) / (1 + facing)));
          if (end == 0) {
            side.startMitre = mitre;
          } else {
            side.endMitre = mitre;
          }
          break;
        }
      }
    }
    return sides;
  }

  /**
   * Records the doors and the windows that stand in the wall of a side, where they are along it.
   */
  private void addOpenings(Side side, float floor) {
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    double ux = (side.x2 - side.x1) / length;
    double uy = (side.y2 - side.y1) / length;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (!piece.isDoorOrWindow() || !piece.isVisible()) {
        continue;
      }
      // In the thickness of the wall behind the side
      double across = (piece.getX() - side.x1) * side.nx + (piece.getY() - side.y1) * side.ny;
      if (across > piece.getDepth() / 2 + 3 || across < -side.wall.getThickness() - piece.getDepth() / 2 - 3) {
        continue;
      }
      double along = (piece.getX() - side.x1) * ux + (piece.getY() - side.y1) * uy;
      double half = piece.getWidth() / 2 + 1;
      double height = piece.getHeight();
      if (piece instanceof com.eteks.sweethome3d.model.HomeDoorOrWindow
          && ((com.eteks.sweethome3d.model.HomeDoorOrWindow)piece).getWallWidth() < 1) {
        // The part of a door that cuts its wall, as the opening of a barn door beside its leaf
        com.eteks.sweethome3d.model.HomeDoorOrWindow door = (com.eteks.sweethome3d.model.HomeDoorOrWindow)piece;
        double offset = (door.getWallLeft() + door.getWallWidth() / 2 - 0.5) * piece.getWidth() * (piece.isModelMirrored() ? -1 : 1);
        along += offset * (Math.cos(piece.getAngle()) * ux + Math.sin(piece.getAngle()) * uy);
        half = piece.getWidth() * door.getWallWidth() / 2 + 1;
        height *= door.getWallHeight();
      }
      if (along + half <= 0 || along - half >= length) {
        continue;
      }
      double bottom = piece.getGroundElevation() - floor;
      side.openings.add(new double [] {along - half, along + half, bottom, bottom + height});
    }
  }

  /** The key of the corners in the plan of a part whose points aren't the ones of its outline in the plan. */
  private static final String PLAN_KEY = "plan";
  /** A molding stays this far under the top of a wall that is lower than it or slopes under it, in cm. */
  private static final double RAKE_MARGIN = 3;
  /** The height of the cap of a wainscot that follows the slope of the top of a wall. */
  private static final double CAP_HEIGHT = 3;
  /** The least height of a wainscot under a slope: lower than that, the wall gets none. */
  private static final double RAKE_MINIMUM = 12;

  /**
   * Returns the height of the top of the wall of a side at a distance from its first end, or infinity if it isn't known.
   */
  private static double getWallTop(Side side, double along) {
    if (!(side.startHeight > 0 && side.endHeight > 0)) {
      return Double.POSITIVE_INFINITY;
    }
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    return side.startHeight + (side.endHeight - side.startHeight) * Math.max(0, Math.min(1, along / length));
  }

  private static List<double []> getRuns(Side side, double bottom, double top) {
    return getRuns(side, bottom, top, 0);
  }

  /**
   * Returns the parts {from, to, 1 if it starts where the wall gets too low, 1 if it ends there} of a side
   * between the openings that a band between two heights would cross, where the wall is as high as the band:
   * under a roof, the top of a wall may slope under it, and the band would come out of the wall, then of the roof.
   * @param clearance how much higher than the band the wall has to be, or NaN for the whole side whatever its height
   */
  private static List<double []> getRuns(Side side, double bottom, double top, double clearance) {
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    List<double []> runs = new ArrayList<double []>();
    double from = 0;
    double to = length;
    double needed = top + clearance - 0.5;
    if (!Double.isNaN(clearance) && side.startHeight > 0 && side.endHeight > 0 && Math.min(side.startHeight, side.endHeight) < needed) {
      if (Math.max(side.startHeight, side.endHeight) < needed) {
        // A wall lower than the band
        return runs;
      }
      // From the point where the top of the wall reaches the top of the band
      double reached = length * (needed - side.startHeight) / (side.endHeight - side.startHeight);
      if (side.endHeight > side.startHeight) {
        from = Math.max(0, reached);
      } else {
        to = Math.min(length, reached);
      }
      if (to - from < 3) {
        return runs;
      }
    }
    final double lowFrom = from > 0.01 ? from : Double.NaN;
    final double lowTo = to < length - 0.01 ? to : Double.NaN;
    runs.add(new double [] {from, to});
    for (double [] opening : side.openings) {
      if (opening [3] <= bottom + 1 || opening [2] >= top - 1) {
        continue;
      }
      List<double []> cut = new ArrayList<double []>();
      for (double [] run : runs) {
        if (opening [1] <= run [0] || opening [0] >= run [1]) {
          cut.add(run);
        } else {
          if (opening [0] - run [0] >= 3) {
            cut.add(new double [] {run [0], opening [0]});
          }
          if (run [1] - opening [1] >= 3) {
            cut.add(new double [] {opening [1], run [1]});
          }
        }
      }
      runs = cut;
    }
    for (int i = 0; i < runs.size(); i++) {
      double [] run = runs.get(i);
      runs.set(i, new double [] {run [0], run [1], run [0] == lowFrom ? 1 : 0, run [1] == lowTo ? 1 : 0});
    }
    return runs;
  }

  /**
   * Adds to <code>parts</code> a rail along a part of a side that ends with a return where it stops in the
   * middle of a wall: its end is cut at 45 degrees back to the wall, as a carpenter returns a molding.
   */
  private static void addRail(List<Object> parts, Side side, double from, double to, double depth, double bottom, double height,
                              String color, boolean startReturn, boolean endReturn) {
    if (!startReturn && !endReturn || to - from < 2 * depth + 1) {
      addBar(parts, side, from, to, 0, depth, bottom, height, color, 1);
      return;
    }
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    double ux = (side.x2 - side.x1) / length;
    double uy = (side.y2 - side.y1) / length;
    // At a corner of the room it is cut on the bisector of the corner, as the other moldings
    double startOut = startReturn ? from + depth : from + (from <= 0.01 ? side.startMitre : 0) * depth;
    double endOut = endReturn ? to - depth : to + (to >= length - 0.01 ? side.endMitre : 0) * depth;
    addPrism(parts, new double [][] {
        {side.x1 + ux * from, side.y1 + uy * from},
        {side.x1 + ux * to, side.y1 + uy * to},
        {side.x1 + ux * endOut + side.nx * depth, side.y1 + uy * endOut + side.ny * depth},
        {side.x1 + ux * startOut + side.nx * depth, side.y1 + uy * startOut + side.ny * depth}},
        bottom, height, color, 1);
  }

  /**
   * Adds to <code>parts</code> a board that stands against a side, cut to an outline: the part of the band
   * between the distances <code>from</code> and <code>to</code> along the side, from the height
   * <code>bottom</code> up to the line that goes from <code>fromTop</code> to <code>toTop</code>, a panel
   * or a rail whose top follows the slope of the top of the wall.
   * @param out1,out2 how far from the face of the wall the board starts and ends
   * @param thickness if positive, the board is the band of that height under the line: a rail along the slope
   */
  private static void addRakedBoard(List<Object> parts, Side side, double from, double to, double bottom, double fromTop, double toTop,
                                    double thickness, double out1, double out2, String color) {
    List<Object> points = new ArrayList<Object>();
    double [][] corners;
    if (thickness > 0) {
      corners = new double [][] {{from, fromTop - thickness}, {to, toTop - thickness}, {to, toTop}, {from, fromTop}};
    } else if (fromTop <= bottom + 0.05 && toTop <= bottom + 0.05) {
      return;
    } else if (fromTop < bottom) {
      // A triangle: from where the line passes its bottom
      corners = new double [][] {{from + (to - from) * (bottom - fromTop) / (toTop - fromTop), bottom}, {to, bottom}, {to, toTop}};
    } else if (toTop < bottom) {
      corners = new double [][] {{from, bottom}, {from + (to - from) * (fromTop - bottom) / (fromTop - toTop), bottom}, {from, fromTop}};
    } else {
      corners = new double [][] {{from, bottom}, {to, bottom}, {to, toTop}, {from, fromTop}};
    }
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    double ux = (side.x2 - side.x1) / length;
    double uy = (side.y2 - side.y1) / length;
    for (double [] corner : corners) {
      // In the frame of the board: from the first end of the side, and up
      points.add(Arrays.asList(round(corner [0]), round(corner [1])));
    }
    // A prism drawn lying on the plan, its outline along the side and across it, then stood up against the wall:
    // a quarter of a turn around its width brings what was across the side upward, and its thickness, which was
    // upward, to the back of its outline. Its origin is at the face of the board that this back is turned from
    boolean frontInRoom = -uy * side.nx + ux * side.ny > 0;
    double out = frontInRoom ? out2 : out1;
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "prism");
    part.put("x", round(side.x1 + side.nx * out));
    part.put("y", round(side.y1 + side.ny * out));
    part.put("z", Double.valueOf(0));
    part.put("points", points);
    part.put("height", round(out2 - out1));
    part.put("pitch", Double.valueOf(-90));
    part.put("yaw", round(Math.toDegrees(Math.atan2(uy, ux))));
    // Where it stands in the plan, as its points are the ones of its outline on the wall
    double from0 = Double.MAX_VALUE;
    double to0 = -Double.MAX_VALUE;
    for (double [] corner : corners) {
      from0 = Math.min(from0, corner [0]);
      to0 = Math.max(to0, corner [0]);
    }
    part.put(PLAN_KEY, Arrays.asList(
        Arrays.asList(round(side.x1 + ux * from0 + side.nx * out1), round(side.y1 + uy * from0 + side.ny * out1)),
        Arrays.asList(round(side.x1 + ux * to0 + side.nx * out1), round(side.y1 + uy * to0 + side.ny * out1)),
        Arrays.asList(round(side.x1 + ux * to0 + side.nx * out2), round(side.y1 + uy * to0 + side.ny * out2)),
        Arrays.asList(round(side.x1 + ux * from0 + side.nx * out2), round(side.y1 + uy * from0 + side.ny * out2))));
    part.put("color", color);
    parts.add(part);
  }

  /**
   * Adds to <code>parts</code> a bar along a part of a side, out of the wall by a depth.
   * @param from,to    the part of the side, from its first end
   * @param out1,out2  how far from the face of the wall the bar starts and ends
   */
  private static void addBar(List<Object> parts, Side side, double from, double to, double out1, double out2,
                             double bottom, double height, String color, double opacity) {
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    double ux = (side.x2 - side.x1) / length;
    double uy = (side.y2 - side.y1) / length;
    // At an end of the side, cut on the bisector of the corner
    double startMitre = from <= 0.01 ? side.startMitre : 0;
    double endMitre = to >= length - 0.01 ? side.endMitre : 0;
    addPrism(parts, new double [][] {
        {side.x1 + ux * (from + startMitre * out1) + side.nx * out1, side.y1 + uy * (from + startMitre * out1) + side.ny * out1},
        {side.x1 + ux * (to + endMitre * out1) + side.nx * out1, side.y1 + uy * (to + endMitre * out1) + side.ny * out1},
        {side.x1 + ux * (to + endMitre * out2) + side.nx * out2, side.y1 + uy * (to + endMitre * out2) + side.ny * out2},
        {side.x1 + ux * (from + startMitre * out2) + side.nx * out2, side.y1 + uy * (from + startMitre * out2) + side.ny * out2}},
        bottom, height, color, opacity);
  }

  private static void addPrism(List<Object> parts, double [][] points, double bottom, double height, String color, double opacity) {
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "prism");
    part.put("x", Double.valueOf(0));
    part.put("y", Double.valueOf(0));
    part.put("z", Double.valueOf(Math.round(bottom * 100) / 100.));
    part.put("height", Double.valueOf(Math.round(height * 100) / 100.));
    List<Object> outline = new ArrayList<Object>();
    for (double [] point : points) {
      outline.add(Arrays.asList(Double.valueOf(Math.round(point [0] * 100) / 100.), Double.valueOf(Math.round(point [1] * 100) / 100.)));
    }
    part.put("points", outline);
    part.put("color", color);
    if (opacity < 1) {
      part.put("opacity", Double.valueOf(opacity));
      // Fabric that lets light through is bright in front of its window
      part.put("glow", Double.valueOf(0.35));
    }
    parts.add(part);
  }

  private static double number(Map<?, ?> map, String key, double defaultValue) {
    return map.get(key) instanceof Number ? ((Number)map.get(key)).doubleValue() : defaultValue;
  }

  private static String color(Map<?, ?> map, String defaultColor) {
    Object color = map.get("color");
    return color != null && AssistantCommandExecutor.parseColor(color.toString()) != null ? color.toString() : defaultColor;
  }

  /**
   * Returns the parts of a molding of a room, in the centimeters of the plan and above its floor.
   * @param spec what the molding is: its sizes and its color
   */
  private List<Object> getTrimParts(Room room, String kind, Map<String, Object> spec, List<Wall> onlyWalls, List<String> notes)
      throws IOException {
    List<Object> parts = new ArrayList<Object>();
    String color = color(spec, DEFAULT_COLOR);
    float floor = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    double roomCeiling = HomeCeilingGaps.getOwnCeilingElevation(this.home, room);
    List<Side> sides = getSides(room, onlyWalls);
    if ("chair_rail".equals(kind)) {
      double profile = number(spec, "profile_height", 6);
      double depth = number(spec, "depth", 2);
      double height = number(spec, "height", 86);
      if (!(profile >= 1 && profile <= 40) || !(depth >= 0.5 && depth <= 20) || !(height >= 20 && height <= 250)) {
        throw new IOException("a chair rail has its middle 20 to 250 cm above the floor, a \"profile_height\" of 1 to 40 cm and a \"depth\" of 0.5 to 20 cm");
      }
      for (Side side : sides) {
        // Where the wall is higher than the rail by a few cm: it ends with a return before the wall gets lower
        for (double [] run : getRuns(side, height - profile / 2, height + profile / 2, RAKE_MARGIN)) {
          addRail(parts, side, run [0], run [1], depth, height - profile / 2, profile, color, run [2] == 1, run [3] == 1);
        }
      }
    } else if ("crown".equals(kind)) {
      double profile = number(spec, "height", 10);
      double depth = number(spec, "depth", 8);
      if (!(profile >= 2 && profile <= 40) || !(depth >= 1 && depth <= 40)) {
        throw new IOException("a crown molding is 2 to 40 cm high and 1 to 40 cm deep");
      }
      for (Side side : sides) {
        // Under the ceiling of the room where it is lower than the wall
        double top = side.height;
        if (!Double.isNaN(roomCeiling)) {
          top = Math.min(top, roomCeiling - floor);
        }
        for (double [] run : getRuns(side, top - profile, top)) {
          // Two steps: deep at the ceiling, shallow under it
          addBar(parts, side, run [0], run [1], 0, depth, top - profile * 0.45, profile * 0.45, color, 1);
          addBar(parts, side, run [0], run [1], 0, depth * 0.5, top - profile, profile * 0.55, color, 1);
        }
      }
    } else if ("baseboard".equals(kind)) {
      double height = number(spec, "height", 10);
      double depth = number(spec, "depth", 1.5);
      String profile = spec.get("profile") != null ? spec.get("profile").toString().trim().toLowerCase(Locale.ENGLISH) : "colonial";
      if (!(height >= 2 && height <= 40) || !(depth >= 0.3 && depth <= 10)) {
        throw new IOException("a baseboard is 2 to 40 cm high and 0.3 to 10 cm deep");
      } else if (!BASEBOARD_PROFILES.contains(profile)) {
        throw new IOException("the \"profile\" of a baseboard is one of " + BASEBOARD_PROFILES);
      }
      // The steps of its profile from the floor up: {share of its height, share of its depth}
      double [][] steps = "square".equals(profile) ? new double [][] {{1, 1}}
          : "ogee".equals(profile) ? new double [][] {{0.6, 1}, {0.2, 0.72}, {0.12, 0.45}, {0.08, 0.22}}
          : new double [][] {{0.68, 1}, {0.2, 0.62}, {0.12, 0.3}};
      for (Side side : sides) {
        for (double [] run : getRuns(side, 0, height)) {
          double bottom = 0;
          for (double [] step : steps) {
            addBar(parts, side, run [0], run [1], 0, depth * step [1], bottom, height * step [0], color, 1);
            bottom += height * step [0];
          }
        }
      }
    } else {
      double height = number(spec, "height", 92);
      double depth = number(spec, "depth", 1.2);
      boolean panels = Boolean.TRUE.equals(spec.get("panels"));
      if (!(height >= 20 && height <= 250) || !(depth >= 0.3 && depth <= 10)) {
        throw new IOException("a wainscot is 20 to 250 cm high and 0.3 to 10 cm deep");
      }
      List<Object> panelParts = new ArrayList<Object>();
      // Under a wall lower than it or whose top slopes under it, it follows the wall, RAKE_MARGIN under its top,
      // and the whole wainscot of the room gets a cap, which follows the slope there
      boolean cap = false;
      for (Side side : sides) {
        cap |= Math.min(getWallTop(side, 0), getWallTop(side, Double.MAX_VALUE)) - RAKE_MARGIN < height - 0.5;
      }
      double capHeight = cap ? CAP_HEIGHT : 0;
      double capDepth = depth + 1.5;
      for (Side side : sides) {
        double sideLength = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
        double startTop = getWallTop(side, 0) - RAKE_MARGIN;
        double endTop = getWallTop(side, sideLength) - RAKE_MARGIN;
        for (double [] run : getRuns(side, 0, height, Double.NaN)) {
          // Its parts: level where the wall is high enough, or lower than it with a level top, and raked where the top
          // of the wall slopes under it. {from, to, top at from, top at to}
          List<double []> pieces = new ArrayList<double []>();
          if (Math.min(startTop, endTop) >= height - 0.5) {
            pieces.add(new double [] {run [0], run [1], height, height});
          } else if (Math.abs(endTop - startTop) < 0.5) {
            if (startTop >= RAKE_MINIMUM) {
              pieces.add(new double [] {run [0], run [1], startTop, startTop});
            }
          } else {
            // Where the top of the wall, less the margin, is at the height of the wainscot, and at the least height
            double full = sideLength * (height - startTop) / (endTop - startTop);
            double least = sideLength * (RAKE_MINIMUM - startTop) / (endTop - startTop);
            double rakedFrom = Math.max(run [0], Math.min(full, least));
            double rakedTo = Math.min(run [1], Math.max(full, least));
            if (rakedTo - rakedFrom >= 1) {
              pieces.add(new double [] {rakedFrom, rakedTo, startTop + (endTop - startTop) * rakedFrom / sideLength,
                                        startTop + (endTop - startTop) * rakedTo / sideLength});
            }
            double levelFrom = endTop > startTop ? Math.max(run [0], full) : run [0];
            double levelTo = endTop > startTop ? run [1] : Math.min(run [1], full);
            if (levelTo - levelFrom >= 1) {
              pieces.add(new double [] {levelFrom, levelTo, height, height});
            }
          }
          for (double [] piece : pieces) {
            double from = piece [0];
            double to = piece [1];
            double length = to - from;
            boolean raked = Math.abs(piece [3] - piece [2]) >= 0.05;
            if (!raked) {
              addBar(parts, side, from, to, 0, depth, 0, piece [2] - capHeight, color, 1);
              if (cap) {
                addBar(parts, side, from, to, 0, capDepth, piece [2] - capHeight, capHeight, color, 1);
              }
            } else {
              // The board cut along the slope, and the cap along it
              addRakedBoard(parts, side, from, to, 0, piece [2] - capHeight, piece [3] - capHeight, 0, 0, depth, color);
              addRakedBoard(parts, side, from, to, 0, piece [2], piece [3], capHeight, 0, capDepth, color);
            }
            if (panels && length >= 40 && Math.max(piece [2], piece [3]) >= 50) {
              // Raised panels of about 60 cm between stiles of 8 cm; under a slope their top follows it
              int count = (int)Math.max(1, Math.round(length / 68));
              double panelWidth = (length - 8 * (count + 1)) / count;
              for (int i = 0; i < count && panelWidth >= 15; i++) {
                double panelFrom = from + 8 + i * (panelWidth + 8);
                double panelTo = panelFrom + panelWidth;
                double fromTop = piece [2] + (piece [3] - piece [2]) * (panelFrom - from) / length - 10;
                double toTop = piece [2] + (piece [3] - piece [2]) * (panelTo - from) / length - 10;
                if (!raked) {
                  if (fromTop - 14 >= 5) {
                    addBar(panelParts, side, panelFrom, panelTo, depth, depth + 1, 14, fromTop - 14, color, 1);
                  }
                } else if (Math.max(fromTop, toTop) - 14 >= 5) {
                  addRakedBoard(panelParts, side, panelFrom, panelTo, 14, fromTop, toTop, 0, depth, depth + 1, color);
                }
              }
            }
          }
        }
      }
      if (parts.size() + panelParts.size() <= MAX_PARTS) {
        parts.addAll(panelParts);
      } else if (!panelParts.isEmpty() && notes != null) {
        notes.add("The wainscot of " + this.executor.getId(room) + " was built without its panels: " + (parts.size() + panelParts.size())
            + " parts, " + MAX_PARTS + " at most in a piece. \"walls\":[...] builds it for a few walls at a time");
      }
    }
    if (parts.size() > MAX_PARTS) {
      throw new IOException("the " + kind.replace('_', ' ') + " of " + this.executor.getId(room) + " has " + parts.size()
          + " parts, " + MAX_PARTS + " at most in a piece: \"walls\":[...] builds it for a few walls at a time");
    }
    return parts;
  }

  /**
   * Returns the pieces that are a molding of a room, of one kind or of any kind.
   */
  private List<HomePieceOfFurniture> getTrimPieces(Room room, String kind) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      Map<?, ?> trim = getDescription(piece, TRIM_PROPERTY);
      if (trim != null && room.getId().equals(trim.get("room")) && (kind == null || kind.equals(trim.get("kind")))) {
        pieces.add(piece);
      }
    }
    return pieces;
  }

  private static Map<?, ?> getDescription(HomePieceOfFurniture piece, String property) {
    String value = piece.getProperty(property);
    if (value != null) {
      try {
        Object parsed = JSONParser.parse(value);
        return parsed instanceof Map ? (Map<?, ?>)parsed : null;
      } catch (RuntimeException ex) {
        return null;
      }
    }
    return null;
  }

  /**
   * Builds a piece from parts given in the centimeters of the plan, where they are.
   * @return the piece, or <code>null</code> if it couldn't be built
   */
  private HomePieceOfFurniture build(String name, List<Object> parts, Level level, List<String> tags, int [] tally, List<String> notes) {
    // The middle of what the parts cover: a piece stands at the middle of its model
    double [] box = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
    for (Object part : parts) {
      // The corners of a board stood up against its wall, or the outline of a part in the plan
      Object outline = ((Map<?, ?>)part).get(PLAN_KEY) instanceof List ? ((Map<?, ?>)part).get(PLAN_KEY) : ((Map<?, ?>)part).get("points");
      if (!(outline instanceof List)) {
        // A slat, within the rail it hangs from
        continue;
      }
      for (Object point : (List<?>)outline) {
        double x = ((Number)((List<?>)point).get(0)).doubleValue();
        double y = ((Number)((List<?>)point).get(1)).doubleValue();
        box [0] = Math.min(box [0], x);
        box [1] = Math.min(box [1], y);
        box [2] = Math.max(box [2], x);
        box [3] = Math.max(box [3], y);
      }
    }
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    parameters.put("action", "create_furniture");
    parameters.put("name", name);
    parameters.put("parts", parts);
    parameters.put("x", Double.valueOf((box [0] + box [2]) / 2));
    parameters.put("y", Double.valueOf((box [1] + box [3]) / 2));
    parameters.put("structure", Boolean.TRUE);
    parameters.put("tags", tags);
    if (level != null) {
      parameters.put("level", level.getName());
    }
    List<HomePieceOfFurniture> before = new ArrayList<HomePieceOfFurniture>(this.home.getFurniture());
    List<String> buildNotes = new ArrayList<String>();
    this.executor.applySubCommand(new AssistantCommand("create_furniture", parameters), tally, buildNotes);
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (!before.contains(piece)) {
        // Its lowest part isn't at the floor
        return piece;
      }
    }
    for (String note : buildNotes) {
      if (note.startsWith("Couldn't") || note.startsWith("Ignored")) {
        notes.add(note);
      }
    }
    return null;
  }

  /**
   * Gives other parts to a piece built by {@link #build build}, which keeps its id and its place in the plan.
   * @return <code>false</code> if its parts couldn't be changed
   */
  private boolean rebuild(HomePieceOfFurniture piece, List<Object> parts, int [] tally) {
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    parameters.put("action", "modify_furniture_parts");
    parameters.put("id", this.executor.getId(piece));
    parameters.put("parts", parts);
    List<String> rebuildNotes = new ArrayList<String>();
    this.executor.applySubCommand(new AssistantCommand("modify_furniture_parts", parameters), tally, rebuildNotes);
    for (String note : rebuildNotes) {
      if (note.startsWith("Couldn't") || note.startsWith("Ignored")) {
        return false;
      }
    }
    return true;
  }

  /**
   * Returns the piece built from parts for a molding or a window treatment: the one that exists, with its
   * new parts and its id kept, or a new one.
   * @param existing the pieces built for it so far
   */
  private HomePieceOfFurniture buildOrRebuild(List<HomePieceOfFurniture> existing, String name, List<Object> parts, Level level,
                                              List<String> tags, int [] tally, List<String> notes) {
    if (existing.size() == 1 && rebuild(existing.get(0), parts, tally)) {
      return existing.get(0);
    }
    delete(existing, tally);
    return build(name, parts, level, tags, tally, notes);
  }

  private void delete(List<HomePieceOfFurniture> pieces, int [] tally) {
    if (!pieces.isEmpty()) {
      List<Object> ids = new ArrayList<Object>();
      for (HomePieceOfFurniture piece : pieces) {
        ids.add(this.executor.getId(piece));
      }
      Map<String, Object> parameters = new LinkedHashMap<String, Object>();
      parameters.put("action", "delete");
      parameters.put("ids", ids);
      this.executor.applySubCommand(new AssistantCommand("delete", parameters), tally, new ArrayList<String>());
    }
  }

  @SuppressWarnings("unchecked")
  void addTrim(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    if ("all".equalsIgnoreCase(command.getString("room")) && "add_trim".equals(command.getAction())) {
      addTrimToRooms(command, tally, notes);
      return;
    }
    Room room = getRoom(command);
    List<Wall> onlyWalls = null;
    if (command.getParameters().get("walls") instanceof List) {
      onlyWalls = new ArrayList<Wall>();
      for (Object id : (List<?>)command.getParameters().get("walls")) {
        Object item = HomeItemIds.find(this.home, String.valueOf(id));
        if (!(item instanceof Wall)) {
          throw new IOException("\"walls\" lists the ids of walls: no wall " + id);
        }
        onlyWalls.add((Wall)item);
      }
    }
    // Nothing is built with a key that isn't read
    List<String> unknown = new ArrayList<String>();
    if ("add_trim".equals(command.getAction())) {
      for (String key : command.getParameters().keySet()) {
        if (!ADD_TRIM_KEYS.contains(key) && !key.startsWith("_")) {
          unknown.add(key);
        }
      }
      if (!unknown.isEmpty()) {
        throw new IOException("add_trim doesn't read " + (unknown.size() == 1 ? "the key " : "the keys ") + unknown
            + "; its keys: " + ADD_TRIM_KEYS.subList(1, ADD_TRIM_KEYS.size()) + ". Nothing was built");
      }
    }
    for (int i = 0; i < KINDS.size(); i++) {
      if (command.getParameters().get(KINDS.get(i)) instanceof Map) {
        for (Object key : ((Map<?, ?>)command.getParameters().get(KINDS.get(i))).keySet()) {
          if (!Arrays.asList(TRIM_SPEC_KEYS [i]).contains(key)) {
            unknown.add(KINDS.get(i) + "." + key);
          }
        }
        if (!unknown.isEmpty()) {
          throw new IOException("a " + KINDS.get(i).replace('_', ' ') + " doesn't read " + unknown + "; its keys: "
              + Arrays.asList(TRIM_SPEC_KEYS [i]) + ". Nothing was built");
        }
      }
    }
    int built = 0;
    for (int i = 0; i < KINDS.size(); i++) {
      String kind = KINDS.get(i);
      Object value = command.getParameters().get(kind);
      if (value == null || Boolean.FALSE.equals(value)) {
        if (Boolean.FALSE.equals(value)) {
          delete(getTrimPieces(room, kind), tally);
          notes.add("Removed the " + KIND_NAMES [i].toLowerCase(Locale.ENGLISH) + " of " + this.executor.getId(room));
          built++;
        }
        continue;
      } else if (!(value instanceof Map) && !Boolean.TRUE.equals(value)) {
        throw new IOException("\"" + kind + "\" is an object with its sizes and its color, or true for the usual ones");
      }
      Map<String, Object> spec = value instanceof Map
          ? new LinkedHashMap<String, Object>((Map<String, Object>)value) : new LinkedHashMap<String, Object>();
      List<Object> parts = getTrimParts(room, kind, spec, onlyWalls, notes);
      if (parts.isEmpty()) {
        notes.add("No " + KIND_NAMES [i].toLowerCase(Locale.ENGLISH) + " was built for " + this.executor.getId(room)
            + ": no straight wall of its level faces it" + (onlyWalls != null ? " among the walls given" : ""));
        continue;
      }
      List<HomePieceOfFurniture> existing = getTrimPieces(room, kind);
      boolean replaced = !existing.isEmpty();
      HomePieceOfFurniture piece = buildOrRebuild(existing, KIND_NAMES [i] + (room.getName() != null ? " - " + room.getName() : ""),
          parts, room.getLevel(), Arrays.asList("trim", "built_in"), tally, notes);
      if (piece == null) {
        continue;
      }
      Map<String, Object> description = new LinkedHashMap<String, Object>();
      description.put("room", room.getId());
      description.put("kind", kind);
      description.put("spec", spec);
      if (onlyWalls != null) {
        List<Object> wallIds = new ArrayList<Object>();
        for (Wall wall : onlyWalls) {
          wallIds.add(wall.getId());
        }
        description.put("walls", wallIds);
      }
      description.put("signature", getSignature(parts));
      piece.setProperty(TRIM_PROPERTY, AssistantShapeCommands.toJson(description));
      if (!this.syncing) {
        notes.add((replaced ? "Built again the " : "Added the ") + KIND_NAMES [i].toLowerCase(Locale.ENGLISH) + " " + this.executor.getId(piece)
            + " of " + this.executor.getId(room) + (room.getName() != null ? " \"" + room.getName() + "\"" : "") + ": "
            + parts.size() + " parts along the walls that face the room, cut at the doors and the windows it would cross. "
            + describeLowWalls(room, kind, spec, onlyWalls)
            + "It keeps its id and is built again when a command moves these walls or their openings");
      }
      built++;
    }
    if (built == 0 && !hasTrim(command)) {
      throw new IOException("give \"chair_rail\", \"crown\", \"wainscot\" or \"baseboard\": an object with its sizes and its color, or true");
    }
  }

  /**
   * Builds moldings for every indoor room of the home, or of the level a command names.
   */
  private void addTrimToRooms(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Level level = null;
    if (command.getString("level") != null) {
      List<Level> levels = HomeItemIds.findLevels(this.home, command.getString("level"));
      if (levels.isEmpty()) {
        throw new IOException("there is no level \"" + command.getString("level") + "\"");
      }
      level = levels.get(0);
    }
    if (!hasTrim(command)) {
      throw new IOException("give \"chair_rail\", \"crown\", \"wainscot\" or \"baseboard\": an object with its sizes and its color, or true");
    }
    StringBuilder done = new StringBuilder();
    int count = 0;
    int skipped = 0;
    String failure = null;
    for (Room room : new ArrayList<Room>(this.home.getRooms())) {
      if (level != null && room.getLevel() != level
          || room.getLevel() != null && !room.getLevel().isViewable()) {
        continue;
      }
      if (HomeDefects.isOutdoorRoom(this.home, room) || getSides(room, null).isEmpty()) {
        skipped++;
        continue;
      }
      Map<String, Object> parameters = new LinkedHashMap<String, Object>(command.getParameters());
      parameters.put("room", this.executor.getId(room));
      parameters.remove("level");
      parameters.remove("walls");
      List<String> roomNotes = new ArrayList<String>();
      boolean wasSyncing = this.syncing;
      this.syncing = true;
      try {
        addTrim(new AssistantCommand("add_trim", parameters), tally, roomNotes);
        if (count < 40) {
          done.append(count > 0 ? ", " : "").append(this.executor.getId(room));
        }
        count++;
      } catch (IOException ex) {
        if (count == 0) {
          // What is wrong with the command itself
          throw ex;
        }
        failure = this.executor.getId(room) + " (" + ex.getMessage() + ")";
      } finally {
        this.syncing = wasSyncing;
      }
    }
    if (count == 0) {
      throw new IOException("no indoor room with straight walls" + (level != null ? " on the level \"" + level.getName() + "\"" : ""));
    }
    List<String> asked = new ArrayList<String>();
    for (int i = 0; i < KINDS.size(); i++) {
      Object value = command.getParameters().get(KINDS.get(i));
      if (value != null) {
        asked.add((Boolean.FALSE.equals(value) ? "no " : "") + KIND_NAMES [i].toLowerCase(Locale.ENGLISH));
      }
    }
    notes.add("Moldings of " + count + (count == 1 ? " room" : " rooms") + (level != null ? " of the level \"" + level.getName() + "\"" : "")
        + " " + asked + ": " + done + (count > 40 ? "..." : "") + ", each one a piece of its room, cut at the doors and the windows it would cross"
        + (skipped > 0 ? "; " + skipped + (skipped == 1 ? " room" : " rooms") + " outdoors or without a straight wall "
            + (skipped == 1 ? "was" : "were") + " left out" : "")
        + (failure != null ? "; not built for " + failure : ""));
  }

  private void removeTrim(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Room room = getRoom(command);
    List<String> kinds = command.getStringList("kinds");
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : getTrimPieces(room, null)) {
      Map<?, ?> trim = getDescription(piece, TRIM_PROPERTY);
      if (kinds.isEmpty() || kinds.contains(String.valueOf(trim.get("kind")))) {
        pieces.add(piece);
      }
    }
    delete(pieces, tally);
    notes.add(pieces.isEmpty() ? this.executor.getId(room) + " has no molding" + (kinds.isEmpty() ? "" : " of these kinds")
        : "Removed " + pieces.size() + (pieces.size() == 1 ? " molding" : " moldings") + " of " + this.executor.getId(room));
  }

  /**
   * Returns what to tell about a chair rail or a wainscot of a room with a wall lower than it, or whose top
   * slopes under it, or an empty string.
   */
  private String describeLowWalls(Room room, String kind, Map<String, Object> spec, List<Wall> onlyWalls) {
    boolean wainscot = "wainscot".equals(kind);
    if (!wainscot && !"chair_rail".equals(kind)) {
      return "";
    }
    double top = wainscot ? number(spec, "height", 92) : number(spec, "height", 86) + number(spec, "profile_height", 6) / 2;
    List<String> raked = new ArrayList<String>();
    List<String> low = new ArrayList<String>();
    for (Side side : getSides(room, onlyWalls)) {
      double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
      double startTop = getWallTop(side, 0) - RAKE_MARGIN;
      double endTop = getWallTop(side, length) - RAKE_MARGIN;
      String id = this.executor.getId(side.wall);
      if (Math.min(startTop, endTop) < top - 0.5) {
        if (Math.abs(endTop - startTop) < 0.5) {
          if (!low.contains(id)) {
            low.add(id);
          }
        } else if (!raked.contains(id)) {
          raked.add(id);
        }
      }
    }
    if (raked.isEmpty() && low.isEmpty()) {
      return "";
    }
    StringBuilder text = new StringBuilder();
    if (!raked.isEmpty()) {
      text.append("Under the top of ").append(raked).append(", which slopes lower than it, ").append(wainscot
          ? "it follows the slope " + (int)RAKE_MARGIN + " cm under the top of the wall, its boards and "
              + "its panels cut along it under a cap rail"
          : "it runs level where the wall is " + (int)RAKE_MARGIN + " cm higher than it at least, and "
              + "ends there with a return, cut at 45 degrees back to the wall").append(". ");
    }
    if (!low.isEmpty()) {
      text.append(wainscot ? "On " + low + ", lower than it, it stops " + (int)RAKE_MARGIN
          + " cm under the top of the wall. " : "It isn't built on " + low + ", lower than it. ");
    }
    if (wainscot) {
      text.append("The whole wainscot of the room has a cap of ").append((int)CAP_HEIGHT).append(" cm. ");
    }
    return text.toString();
  }

  private static String getSignature(Object parts) {
    return Integer.toHexString(AssistantShapeCommands.toJson(parts).hashCode());
  }

  // ---- Window treatments ----

  private List<HomePieceOfFurniture> getTreatmentPieces(HomePieceOfFurniture window) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      Map<?, ?> treatment = getDescription(piece, TREATMENT_PROPERTY);
      if (treatment != null
          && (window.getId().equals(treatment.get("window"))
              || treatment.get("windows") instanceof List && ((List<?>)treatment.get("windows")).contains(window.getId()))) {
        pieces.add(piece);
      }
    }
    return pieces;
  }

  private List<HomePieceOfFurniture> getWindows(AssistantCommand command) throws IOException {
    List<Object> ids = new ArrayList<Object>();
    if (command.getParameters().get("windows") instanceof List) {
      ids.addAll((List<?>)command.getParameters().get("windows"));
    } else if (command.getString("window") != null) {
      ids.add(command.getString("window"));
    } else if (command.getString("id") != null) {
      ids.add(command.getString("id"));
    }
    List<HomePieceOfFurniture> windows = new ArrayList<HomePieceOfFurniture>();
    for (Object id : ids) {
      Object item = HomeItemIds.find(this.home, String.valueOf(id));
      if (!(item instanceof HomePieceOfFurniture) || !((HomePieceOfFurniture)item).isDoorOrWindow()) {
        throw new IOException("\"window\" is the id of a window or of a door: no such piece " + id);
      }
      if (!windows.contains(item)) {
        windows.add((HomePieceOfFurniture)item);
      }
    }
    if (windows.isEmpty()) {
      throw new IOException("give the window with \"window\":\"F#\", or several with \"windows\":[...]");
    }
    return windows;
  }

  /**
   * Returns the direction from a window to the room it gets its treatment in: the room named, the room
   * indoors at one of its sides, or <code>null</code> if that can't be told.
   */
  private double [] getRoomSide(HomePieceOfFurniture window, Room wantedRoom) {
    // The front of a piece that isn't turned is down the plan
    double nx = -Math.sin(window.getAngle());
    double ny = Math.cos(window.getAngle());
    double [] chosen = null;
    int sides = 0;
    // The level the window is seen in, when it is kept in a level under it
    Level level = HomeDefects.getLevelAtHeight(this.home, window);
    if (level == null) {
      level = window.getLevel();
    }
    for (int sign = -1; sign <= 1; sign += 2) {
      double x = window.getX() + sign * nx * (window.getDepth() / 2 + 25);
      double y = window.getY() + sign * ny * (window.getDepth() / 2 + 25);
      for (Room room : this.home.getRooms()) {
        if (room.getLevel() == level && room.getPointCount() >= 3 && room.containsPoint((float)x, (float)y, 0)
            && (wantedRoom != null ? room == wantedRoom : !HomeDefects.isOutdoorRoom(this.home, room) && !HomeDefects.isVoidRoom(room))) {
          chosen = new double [] {sign * nx, sign * ny};
          sides++;
          break;
        }
      }
    }
    return sides == 1 ? chosen : null;
  }

  private static String getType(Map<?, ?> spec) {
    return String.valueOf(spec.get("type")).trim().toLowerCase(Locale.ENGLISH).replace(' ', '_').replace('-', '_');
  }

  /**
   * Returns the keys a treatment of a type reads, with the keys of the command.
   */
  private static List<String> getTreatmentKeys(String type) {
    List<String> keys = new ArrayList<String>(TREATMENT_KEYS);
    if ("blind".equals(type) || "wood_blind".equals(type)) {
      keys.addAll(BLIND_KEYS);
    } else if ("curtain".equals(type) || "sheer".equals(type)) {
      keys.addAll(CURTAIN_KEYS);
    }
    return keys;
  }

  /**
   * Returns the face of the wall that windows are in, at the side of their room, as a side that runs
   * from their first edge to their last, with the lowest sill and the highest top of them in
   * <code>heights</code>.
   * @param side the direction from the windows to their room
   */
  private Side getFrame(List<HomePieceOfFurniture> windows, double [] side, double [] heights) throws IOException {
    HomePieceOfFurniture first = windows.get(0);
    // Along the first window
    double ux = Math.cos(first.getAngle());
    double uy = Math.sin(first.getAngle());
    double from = Double.MAX_VALUE;
    double to = -Double.MAX_VALUE;
    double out = -Double.MAX_VALUE;
    heights [0] = Double.MAX_VALUE;
    heights [1] = -Double.MAX_VALUE;
    for (HomePieceOfFurniture window : windows) {
      double dx = window.getX() - first.getX();
      double dy = window.getY() - first.getY();
      double across = dx * side [0] + dy * side [1];
      if (window.getLevel() != first.getLevel()
          || Math.abs(Math.cos(window.getAngle()) * ux + Math.sin(window.getAngle()) * uy) < 0.985
          || Math.abs(across) > 40) {
        throw new IOException("\"span\" is for windows side by side in one wall: " + this.executor.getId(window)
            + " isn't in line with " + this.executor.getId(first));
      }
      double along = dx * ux + dy * uy;
      from = Math.min(from, along - window.getWidth() / 2);
      to = Math.max(to, along + window.getWidth() / 2);
      out = Math.max(out, across + window.getDepth() / 2);
      heights [0] = Math.min(heights [0], window.getElevation());
      heights [1] = Math.max(heights [1], window.getElevation() + window.getHeight());
    }
    Side frame = new Side();
    frame.x1 = first.getX() + ux * from + side [0] * out;
    frame.y1 = first.getY() + uy * from + side [1] * out;
    frame.x2 = first.getX() + ux * to + side [0] * out;
    frame.y2 = first.getY() + uy * to + side [1] * out;
    frame.nx = side [0];
    frame.ny = side [1];
    return frame;
  }

  private static Double round(double value) {
    return Double.valueOf(Math.round(value * 100) / 100.);
  }

  /**
   * Adds to <code>parts</code> a slat of a blind, turned around its length.
   * @param middle  the height of its middle
   * @param tilt    its angle in degrees: 0 if it lies flat
   */
  private static void addSlat(List<Object> parts, Side frame, double width, double out, double middle,
                              double slatDepth, double thickness, double tilt, String color) {
    double ux = (frame.x2 - frame.x1) / width;
    double uy = (frame.y2 - frame.y1) / width;
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "box");
    part.put("x", round((frame.x1 + frame.x2) / 2 + frame.nx * out));
    part.put("y", round((frame.y1 + frame.y2) / 2 + frame.ny * out));
    part.put("z", round(middle - thickness / 2));
    part.put("width", round(width - 1));
    part.put("depth", round(slatDepth));
    part.put("height", round(thickness));
    part.put("yaw", round(Math.toDegrees(Math.atan2(uy, ux))));
    if (tilt != 0) {
      // The edge at the side of the room goes down
      part.put("pitch", round(-uy * frame.nx + ux * frame.ny >= 0 ? tilt : -tilt));
    }
    part.put("color", color);
    parts.add(part);
  }

  /**
   * Adds to <code>parts</code> a panel of fabric that hangs in folds along a part of a side.
   * @param from,to    the part of the side, from its first end
   * @param out        how far from the face of the wall its middle hangs
   * @param fullness   the width of its fabric for a width of 1 once hung
   */
  private static void addFolds(List<Object> parts, Side side, double from, double to, double out, double fullness,
                               double bottom, double height, String color, double opacity) {
    if (to - from < 1) {
      return;
    }
    // Folds of about 10 cm, as deep as the fullness asks for
    int folds = (int)Math.max(1, Math.round((to - from) / 5));
    double step = (to - from) / folds;
    double amplitude = fullness <= 1.01 ? 0 : Math.min(5.5, step / 2 * Math.sqrt(fullness * fullness - 1));
    if (amplitude < 0.2) {
      addBar(parts, side, from, to, out - 0.3, out + 0.3, bottom, height, color, opacity);
      return;
    }
    double length = Math.hypot(side.x2 - side.x1, side.y2 - side.y1);
    double ux = (side.x2 - side.x1) / length;
    double uy = (side.y2 - side.y1) / length;
    double [][] points = new double [2 * (folds + 1)][];
    for (int i = 0; i <= folds; i++) {
      double along = from + i * step;
      double fold = out + (i % 2 == 0 ? -amplitude : amplitude);
      points [i] = new double [] {side.x1 + ux * along + side.nx * (fold - 0.3), side.y1 + uy * along + side.ny * (fold - 0.3)};
      points [points.length - 1 - i] = new double [] {side.x1 + ux * along + side.nx * (fold + 0.3), side.y1 + uy * along + side.ny * (fold + 0.3)};
    }
    addPrism(parts, points, bottom, height, color, opacity);
  }

  /**
   * Returns the lowest height above its floor of what is over a treatment of windows: the ceiling of the
   * room in front of the windows or the roof over it, read at the two ends of the treatment and at its
   * middle. Infinite if nothing is known over it.
   * @param past how far the treatment goes past the sides of the windows
   * @param out  how far from the face of the wall it hangs
   */
  private double getHeadroom(Side frame, double width, double past, double out, Level level) {
    double ux = (frame.x2 - frame.x1) / width;
    double uy = (frame.y2 - frame.y1) / width;
    double headroom = Double.POSITIVE_INFINITY;
    for (double along : new double [] {-past, width / 2, width + past}) {
      double x = frame.x1 + ux * along + frame.nx * out;
      double y = frame.y1 + uy * along + frame.ny * out;
      Room room = null;
      for (Room candidate : this.home.getRooms()) {
        if (candidate.getLevel() == level && candidate.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(candidate)
            && candidate.containsPoint((float)x, (float)y, 0) && (room == null || candidate.getArea() < room.getArea())) {
          room = candidate;
        }
      }
      if (room != null) {
        double ceiling = HomeRoofs.getCeilingHeightAt(this.home, HomeRoofs.get(this.home, true), room, x, y);
        if (ceiling < headroom) {
          headroom = ceiling;
        }
      }
    }
    return headroom;
  }

  /**
   * Returns the parts of a treatment of windows, in the centimeters of the plan and above the floor of their level.
   * @param windows one window, or the windows that one treatment spans
   * @param side    the direction from the windows to their room
   */
  private List<Object> getTreatmentParts(List<HomePieceOfFurniture> windows, double [] side, Map<String, Object> spec) throws IOException {
    String type = getType(spec);
    if (!TREATMENTS.contains(type)) {
      throw new IOException("\"type\" is one of " + TREATMENTS);
    }
    boolean curtain = "curtain".equals(type) || "sheer".equals(type);
    double drop = number(spec, "drop", "curtain".equals(type) ? 0.5 : 1);
    if (!(drop >= 0 && drop <= 1)) {
      throw new IOException("\"drop\" is from 0 (raised, or drawn open) to 1 (let down, or drawn closed)");
    }
    double [] heights = new double [2];
    Side frame = getFrame(windows, side, heights);
    double width = Math.hypot(frame.x2 - frame.x1, frame.y2 - frame.y1);
    double bottom = heights [0];
    // Under the ceiling of the level, where a window drawn taller than its wall goes on above it
    // A window kept in a level under the one it is seen in gets its treatment where it is seen
    Level seenLevel = HomeDefects.getLevelAtHeight(this.home, windows.get(0));
    double floor = seenLevel != null ? seenLevel.getElevation() - windows.get(0).getLevel().getElevation() : 0;
    double ceiling = floor + HomeDefects.getLevelHeight(this.home, seenLevel != null ? seenLevel : windows.get(0).getLevel());
    if (heights [0] >= ceiling - 12) {
      throw new IOException("the window " + this.executor.getId(windows.get(0)) + " is at " + Math.round(heights [0])
          + " cm in the level \"" + (windows.get(0).getLevel() != null ? windows.get(0).getLevel().getName() : "") + "\", "
          + "above its ceiling at " + Math.round(ceiling) + " cm, and no level is at that height: nothing was built. "
          + "Move the window to the level it is seen in with move_to_level, or correct its elevation");
    }
    // Under the ceiling or the roof over the treatment where it comes lower, as under the slope of a gable: over
    // the window for a blind, and 8 or 15 cm past its sides for a valance or a rod
    double levelCeiling = ceiling;
    Level roomLevel = seenLevel != null ? seenLevel : windows.get(0).getLevel();
    double valanceCeiling = Math.min(ceiling, floor + getHeadroom(frame, width, 8, 4.5, roomLevel));
    double rodCeiling = Math.min(ceiling, floor + getHeadroom(frame, width, 15, 8.25, roomLevel));
    ceiling = Math.min(ceiling, floor + getHeadroom(frame, width, 0, 3, roomLevel));
    double top = Math.min(heights [1], ceiling - 2);
    double windowHeight = Math.max(10, top - bottom);
    List<Object> parts = new ArrayList<Object>();
    if ("blind".equals(type) || "wood_blind".equals(type)) {
      boolean wood = "wood_blind".equals(type);
      String color = color(spec, wood ? "#B08A5A" : "#F1EFEA");
      double tilt = 90;
      if (spec.get("tilt") != null) {
        tilt = number(spec, "tilt", Double.NaN);
        if (!(tilt >= 0 && tilt <= 90)) {
          throw new IOException("\"tilt\" is the angle of the slats, from 0 (flat, open) to 90 (closed)");
        }
      } else if (spec.get("slats") != null) {
        int slats = SLATS.indexOf(String.valueOf(spec.get("slats")).trim().toLowerCase(Locale.ENGLISH));
        if (slats < 0) {
          throw new IOException("\"slats\" is one of " + SLATS);
        }
        tilt = slats * 45;
      }
      double slatDepth = wood ? 5 : 2.5;
      double spacing = wood ? 4.5 : 2.2;
      double thickness = wood ? 0.35 : 0.2;
      double rail = 4;
      double bottomRail = wood ? 2 : 1.2;
      // The slats of the whole window, 120 at most
      int count = (int)Math.max(1, Math.min(120, Math.floor((windowHeight - rail - bottomRail) / spacing)));
      double step = (windowHeight - rail - bottomRail) / count;
      // The ones let down hang under the head rail, the others are stacked on the bottom rail
      int hung = (int)Math.round(count * drop);
      double stack = Math.min((count - hung) * (thickness + 0.1), windowHeight - rail - bottomRail - hung * step);
      addBar(parts, frame, 0, width, 0.5, 0.5 + slatDepth + 1, top - rail, rail, color, 1);
      // Closed slats lap over each other
      double pitch = Math.min(tilt, 80);
      for (int i = 0; i < hung; i++) {
        addSlat(parts, frame, width, 1 + slatDepth / 2, top - rail - (i + 0.5) * step, slatDepth, thickness, pitch, color);
      }
      double hungBottom = top - rail - hung * step;
      if (stack > 0.05) {
        addBar(parts, frame, 0.5, width - 0.5, 1, 1 + slatDepth, hungBottom - stack, stack, color, 1);
      }
      addBar(parts, frame, 0.5, width - 0.5, 1, 1 + slatDepth, hungBottom - stack - bottomRail, bottomRail, color, 1);
    } else if ("cellular".equals(type)) {
      String color = color(spec, "#EFEBE2");
      addBar(parts, frame, 0, width, 0.5, 4.5, top - 4, 4, color, 1);
      if (drop > 0) {
        double shade = drop * (windowHeight - 4);
        addBar(parts, frame, 0.5, width - 0.5, 1.5, 3.5, top - 4 - shade, shade, color, 1);
      }
    } else if ("valance".equals(type)) {
      String color = color(spec, "#D9D2C4");
      double valanceTop = Math.min(top + 20, valanceCeiling - 1);
      addBar(parts, frame, -8, width + 8, 0.5, 9, valanceTop - 25, 25, color, 1);
    } else {
      boolean sheer = "sheer".equals(type);
      String color = color(spec, sheer ? "#FFFFFF" : "#C9B79C");
      String rodColor = spec.get("rod_color") != null && AssistantCommandExecutor.parseColor(spec.get("rod_color").toString()) != null
          ? spec.get("rod_color").toString() : "#6B5B4B";
      double opacity = number(spec, "opacity", sheer ? 0.6 : 1);
      double fullness = number(spec, "fullness", 2);
      // Sheers hang across their window, curtains half drawn
      double open = number(spec, "open", sheer && spec.get("drop") == null ? 0 : 1 - drop);
      if (!(opacity >= 0.05 && opacity <= 1) || !(fullness >= 1 && fullness <= 3) || !(open >= 0 && open <= 1)) {
        throw new IOException("\"opacity\" is from 0.05 to 1, \"fullness\" from 1 (flat) to 3, and \"open\" from 0 (drawn across "
            + "the window) to 1 (pulled to its sides)");
      }
      double rod = Math.min(top + 8, rodCeiling - 4);
      if (spec.get("rod_height") != null) {
        rod = floor + number(spec, "rod_height", Double.NaN);
        if (!(rod >= bottom + 20 && rod <= levelCeiling - 2.5)) {
          throw new IOException("\"rod_height\" is the height of the rod above the floor, from " + Math.round(bottom - floor + 20)
              + " to " + Math.round(levelCeiling - floor - 2.5) + " cm here");
        }
      }
      // Down to the floor, or to under the sill of a window with "length":"sill"
      double hem = "sill".equals(spec.get("length")) && bottom - floor > 20 ? bottom - 10 : floor + 1;
      addBar(parts, frame, -15, width + 15, 7, 9.5, rod, 2.5, rodColor, 1);
      if (open < 0.02) {
        addFolds(parts, frame, -10, width + 10, 8.25, fullness, hem, rod - hem, color, opacity);
      } else {
        // A panel at each side, narrower as the curtains are pulled
        double panel = (width + 20) * Math.max(0.08, (1 - open) / 2);
        addFolds(parts, frame, -10, -10 + panel, 8.25, fullness, hem, rod - hem, color, opacity);
        addFolds(parts, frame, width + 10 - panel, width + 10, 8.25, fullness, hem, rod - hem, color, opacity);
      }
    }
    return parts;
  }

  @SuppressWarnings("unchecked")
  void addWindowTreatment(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<HomePieceOfFurniture> windows = getWindows(command);
    if (command.getString("type") == null) {
      throw new IOException("give its \"type\": one of " + TREATMENTS);
    }
    Room wantedRoom = null;
    if (command.getString("room") != null) {
      Object item = HomeItemIds.find(this.home, command.getString("room"));
      if (!(item instanceof Room)) {
        throw new IOException("there is no room " + command.getString("room"));
      }
      wantedRoom = (Room)item;
    }
    Map<String, Object> spec = new LinkedHashMap<String, Object>();
    spec.put("type", command.getParameters().get("type"));
    final String type = getType(spec);
    if (!TREATMENTS.contains(type)) {
      throw new IOException("\"type\" is one of " + TREATMENTS);
    }
    // Nothing is built with a key that this treatment doesn't read
    List<String> keys = getTreatmentKeys(type);
    List<String> unknown = new ArrayList<String>();
    for (String key : command.getParameters().keySet()) {
      if (!keys.contains(key) && !key.startsWith("_")) {
        unknown.add(key);
      }
    }
    if (!unknown.isEmpty()) {
      keys.remove("action");
      throw new IOException("a " + type.replace('_', ' ') + " doesn't read " + (unknown.size() == 1 ? "the key " : "the keys ") + unknown
          + "; its keys: " + keys + ". Nothing was built");
    }
    for (String key : keys) {
      if (command.getParameters().get(key) != null
          && !Arrays.asList("action", "window", "windows", "id", "room", "type").contains(key)) {
        spec.put(key, command.getParameters().get(key));
      }
    }
    boolean span = Boolean.TRUE.equals(spec.get("span")) && windows.size() > 1;
    if (!span) {
      spec.remove("span");
    }
    // One treatment for each window, or one for all of them
    List<List<HomePieceOfFurniture>> groups = new ArrayList<List<HomePieceOfFurniture>>();
    if (span) {
      groups.add(windows);
    } else {
      for (HomePieceOfFurniture window : windows) {
        groups.add(java.util.Collections.singletonList(window));
      }
    }
    StringBuilder added = new StringBuilder();
    for (List<HomePieceOfFurniture> group : groups) {
      HomePieceOfFurniture window = group.get(0);
      double [] side = getRoomSide(window, wantedRoom);
      if (side == null && command.getParameters().get("_side") instanceof List) {
        List<?> stored = (List<?>)command.getParameters().get("_side");
        side = new double [] {((Number)stored.get(0)).doubleValue(), ((Number)stored.get(1)).doubleValue()};
      }
      if (side == null) {
        notes.add("Ignored add_window_treatment for " + this.executor.getId(window) + ": "
            + (wantedRoom != null ? "the room given isn't at a side of it" : "no room indoors, or one at each of its sides: name its room with \"room\":\"R#\""));
        continue;
      }
      List<Object> parts = getTreatmentParts(group, side, spec);
      // One treatment of each type at a window
      List<HomePieceOfFurniture> replaced = new ArrayList<HomePieceOfFurniture>();
      for (HomePieceOfFurniture groupWindow : group) {
        for (HomePieceOfFurniture piece : getTreatmentPieces(groupWindow)) {
          Map<?, ?> treatment = getDescription(piece, TREATMENT_PROPERTY);
          if (treatment.get("spec") instanceof Map && type.equals(getType((Map<?, ?>)treatment.get("spec")))
              && !replaced.contains(piece)) {
            replaced.add(piece);
          }
        }
      }
      String name = type.substring(0, 1).toUpperCase(Locale.ENGLISH) + type.substring(1).replace('_', ' ')
          + (window.getName() != null ? " - " + window.getName() : "");
      HomePieceOfFurniture piece = buildOrRebuild(replaced, name, parts, window.getLevel(),
          Arrays.asList("window_treatment", "built_in"), tally, notes);
      if (piece == null) {
        continue;
      }
      Map<String, Object> description = new LinkedHashMap<String, Object>();
      description.put("window", window.getId());
      if (group.size() > 1) {
        List<Object> ids = new ArrayList<Object>();
        for (HomePieceOfFurniture groupWindow : group) {
          ids.add(groupWindow.getId());
        }
        description.put("windows", ids);
      }
      description.put("spec", new LinkedHashMap<String, Object>(spec));
      description.put("side", Arrays.asList(Double.valueOf(side [0]), Double.valueOf(side [1])));
      description.put("signature", getSignature(parts));
      piece.setProperty(TREATMENT_PROPERTY, AssistantShapeCommands.toJson(description));
      added.append(added.length() > 0 ? ", " : "").append(this.executor.getId(piece)).append(" at ");
      for (int i = 0; i < group.size(); i++) {
        added.append(i > 0 ? "+" : "").append(this.executor.getId(group.get(i)));
      }
    }
    if (added.length() > 0 && !this.syncing) {
      String detail = "";
      if ("blind".equals(type) || "wood_blind".equals(type)) {
        detail = spec.get("tilt") == null && spec.get("slats") == null
            ? " Its slats are closed: \"slats\":\"half\" or \"open\", or \"tilt\" from 0 to 90, turns them." : "";
      } else if (span) {
        detail = " It hangs from one rod above the highest of the windows given.";
      }
      notes.add("Added " + type.replace('_', ' ') + ": " + added
          + ", on the side of the room and at the size of " + (span ? "the windows together" : "the window") + "." + detail
          + " It is built again when a command moves or resizes its window, and removed with it");
    }
  }

  private void removeWindowTreatment(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    int count = 0;
    for (HomePieceOfFurniture window : getWindows(command)) {
      List<HomePieceOfFurniture> pieces = getTreatmentPieces(window);
      count += pieces.size();
      delete(pieces, tally);
    }
    notes.add(count == 0 ? "No window treatment to remove" : "Removed " + count + (count == 1 ? " window treatment" : " window treatments"));
  }

  // ---- What follows the walls and the windows ----

  /**
   * Builds again the moldings whose walls or openings changed and the treatments whose window changed,
   * and removes the ones whose room or window isn't in the home anymore. Called after the commands of a turn.
   */
  @SuppressWarnings("unchecked")
  void sync(int [] tally, List<String> notes) {
    if (this.syncing) {
      return;
    }
    this.syncing = true;
    try {
      int rebuilt = 0;
      int removed = 0;
      for (HomePieceOfFurniture piece : new ArrayList<HomePieceOfFurniture>(this.home.getFurniture())) {
        try {
          Map<?, ?> trim = getDescription(piece, TRIM_PROPERTY);
          Map<?, ?> treatment = getDescription(piece, TREATMENT_PROPERTY);
          if (trim != null) {
            Room room = null;
            for (Room homeRoom : this.home.getRooms()) {
              if (homeRoom.getId().equals(trim.get("room"))) {
                room = homeRoom;
              }
            }
            if (room == null) {
              delete(java.util.Collections.singletonList(piece), tally);
              removed++;
              continue;
            }
            List<Wall> onlyWalls = null;
            if (trim.get("walls") instanceof List) {
              onlyWalls = new ArrayList<Wall>();
              for (Wall wall : this.home.getWalls()) {
                if (((List<?>)trim.get("walls")).contains(wall.getId())) {
                  onlyWalls.add(wall);
                }
              }
            }
            String kind = String.valueOf(trim.get("kind"));
            Map<String, Object> spec = trim.get("spec") instanceof Map
                ? new LinkedHashMap<String, Object>((Map<String, Object>)trim.get("spec")) : new LinkedHashMap<String, Object>();
            List<Object> parts = getTrimParts(room, kind, spec, onlyWalls, null);
            if (!getSignature(parts).equals(trim.get("signature"))) {
              // Built again as it was asked
              Map<String, Object> parameters = new LinkedHashMap<String, Object>();
              parameters.put("action", "add_trim");
              parameters.put("room", this.executor.getId(room));
              parameters.put(kind, spec);
              if (onlyWalls != null) {
                List<Object> wallIds = new ArrayList<Object>();
                for (Wall wall : onlyWalls) {
                  wallIds.add(this.executor.getId(wall));
                }
                parameters.put("walls", wallIds);
              }
              if (parts.isEmpty()) {
                delete(java.util.Collections.singletonList(piece), tally);
                removed++;
              } else {
                addTrim(new AssistantCommand("add_trim", parameters), tally, new ArrayList<String>());
                rebuilt++;
              }
            }
          } else if (treatment != null) {
            // The windows of the treatment that are still in the home
            List<Object> ids = new ArrayList<Object>();
            if (treatment.get("windows") instanceof List) {
              ids.addAll((List<?>)treatment.get("windows"));
            } else {
              ids.add(treatment.get("window"));
            }
            List<HomePieceOfFurniture> windows = new ArrayList<HomePieceOfFurniture>();
            for (Object id : ids) {
              for (HomePieceOfFurniture homePiece : this.home.getFurniture()) {
                if (homePiece.getId().equals(id)) {
                  windows.add(homePiece);
                }
              }
            }
            if (windows.isEmpty()) {
              delete(java.util.Collections.singletonList(piece), tally);
              removed++;
              continue;
            }
            HomePieceOfFurniture window = windows.get(0);
            Map<String, Object> spec = treatment.get("spec") instanceof Map
                ? new LinkedHashMap<String, Object>((Map<String, Object>)treatment.get("spec")) : new LinkedHashMap<String, Object>();
            // On the same side of the window as before, turned with it
            double [] side = getRoomSide(window, null);
            if (side == null && treatment.get("side") instanceof List) {
              List<?> stored = (List<?>)treatment.get("side");
              double nx = -Math.sin(window.getAngle());
              double ny = Math.cos(window.getAngle());
              double sign = nx * ((Number)stored.get(0)).doubleValue() + ny * ((Number)stored.get(1)).doubleValue() >= 0 ? 1 : -1;
              side = new double [] {sign * nx, sign * ny};
            }
            if (side != null && (windows.size() != ids.size()
                                 || !getSignature(getTreatmentParts(windows, side, spec)).equals(treatment.get("signature")))) {
              Map<String, Object> parameters = new LinkedHashMap<String, Object>(spec);
              parameters.put("action", "add_window_treatment");
              List<Object> windowIds = new ArrayList<Object>();
              for (HomePieceOfFurniture treated : windows) {
                windowIds.add(this.executor.getId(treated));
              }
              parameters.put("windows", windowIds);
              parameters.put("_side", Arrays.asList(Double.valueOf(side [0]), Double.valueOf(side [1])));
              addWindowTreatment(new AssistantCommand("add_window_treatment", parameters), tally, new ArrayList<String>());
              rebuilt++;
            }
          }
        } catch (IOException ex) {
          // Left as it is
        } catch (RuntimeException ex) {
          // Left as it is
        }
      }
      if (rebuilt + removed > 0 && notes != null) {
        notes.add((rebuilt > 0 ? rebuilt + (rebuilt == 1 ? " molding or window treatment was" : " moldings or window treatments were")
                + " built again after what changed along " + (rebuilt == 1 ? "it" : "them") : "")
            + (removed > 0 ? (rebuilt > 0 ? "; " : "") + removed + (removed == 1 ? " was" : " were") + " removed with "
                + (removed == 1 ? "its room or its window" : "their rooms or their windows") : ""));
      }
    } finally {
      this.syncing = false;
    }
  }
}

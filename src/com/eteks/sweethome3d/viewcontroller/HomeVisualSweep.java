/*
 * HomeVisualSweep.java 29 nov. 2026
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

import java.util.ArrayList;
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
 * Looks at a home as a visitor would, to find what its plan doesn't tell. Each room indoors is drawn
 * from inside, around, up and down, and the home from above, and a grid of pixels of each picture is
 * identified. Reported:
 * <ul><li>the sky or the background seen looking up from a room that has a ceiling;</li>
 * <li>a roof or the ground seen from such a room;</li>
 * <li>the underside of the floor of a room above, under the ceiling of the room;</li>
 * <li>the branches of a plant that stands outside, in the room;</li>
 * <li>a room of a level below seen through the floor;</li>
 * <li>the floor or the ceiling of a room indoors seen from above the home;</li>
 * <li>the side of a wall that faces a room indoors, seen from above or from a side of the home.</li></ul>
 * @author Sweet Home 3D contributors
 */
final class HomeVisualSweep {
  private static final int   WIDTH = 320;
  private static final int   HEIGHT = 240;
  /**
   * How closely a quality looks: {columns and rows of the pixels identified in a view from inside a room, the least
   * count of them that show something for it to be reported, columns and rows from outside and their least count,
   * places a room is seen from}.
   */
  private static final int [][] QUALITIES = {
      {8, 6, 2, 64, 48, 8, 1},
      {16, 12, 2, 96, 72, 12, 5},
      {40, 30, 3, 160, 120, 20, 9}};
  private static final String [] QUALITY_NAMES = {"fast", "normal", "high"};
  /** The count of pictures drawn from above the home, before the ones from its sides. */
  private static final int   ABOVE_VIEWS = 5;
  /** The largest count of roofs looked at from above their sides. */
  private static final int   MAX_ROOFS = 8;
  /** The largest count of views of the ends of roofs that have no wall of their own. */
  private static final int   MAX_END_VIEWS = 40;

  /** A room is seen from places this far from its sides at least. */
  private static final float PLACE_MARGIN = 35;
  /** A roof no more than this above a ceiling shows as a line at the top of a wall. */
  private static final float CEILING_CRACK = 5;
  /** A place with less than this under a roof isn't seen from. */
  private static final float MIN_HEADROOM = 60;

  private static final int   DEFAULT_BUDGET = 1500;
  private static final int   MAX_BUDGET = 6000;
  private static final String [] VIEW_NAMES = {"looking down the plan", "looking to the left of the plan", "looking up the plan",
      "looking to the right of the plan", "looking up", "looking down"};

  private HomeVisualSweep() {
    // Utility class
  }

  /**
   * What shows where it shouldn't, with the count of pixels it fills.
   */
  private static final class Finding {
    String    text;
    /** The room and what shows in it, whatever the view. */
    String    group;
    int       pixels;
    int       picturePixels;
    float []  point;
  }

  private static String label(Home home, Room room) {
    return HomeDefects.name(HomeDefects.id(room, "R", home.getRooms().indexOf(room)), room.getName());
  }

  private static boolean isRoof(HomePieceOfFurniture piece) {
    return piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) != null || HomeRoofs.isAutoRoof(piece)
        || HomeItemTags.hasTag(piece, "roof");
  }

  /**
   * Returns the wall of the level of a room that the look from <code>eye</code> to <code>point</code>
   * passes over, between its top and the ceiling of the room, or <code>null</code>.
   */
  private static Wall getWallLookedOver(Home home, Room room, double [] eye, float [] point, float floor, double ceiling) {
    for (Wall wall : home.getWalls()) {
      if (wall.getLevel() != room.getLevel() || !HomeQuantities.isStraight(wall)) {
        continue;
      }
      double height = wall.getHeight() != null ? wall.getHeight() : home.getWallHeight();
      double top = floor + Math.max(height, wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : 0);
      if (top >= ceiling - 2 || top < floor + 50) {
        continue;
      }
      double lookX = point [0] - eye [0];
      double lookY = point [1] - eye [1];
      double wallX = wall.getXEnd() - wall.getXStart();
      double wallY = wall.getYEnd() - wall.getYStart();
      double determinant = lookX * wallY - lookY * wallX;
      if (Math.abs(determinant) < 1E-6) {
        continue;
      }
      double along = ((wall.getXStart() - eye [0]) * wallY - (wall.getYStart() - eye [1]) * wallX) / determinant;
      double alongWall = ((wall.getXStart() - eye [0]) * lookY - (wall.getYStart() - eye [1]) * lookX) / determinant;
      if (along <= 0.02 || along >= 0.995 || alongWall < 0 || alongWall > 1) {
        continue;
      }
      double z = eye [2] + (point [2] - eye [2]) * along;
      if (z > top + 0.5 && z < ceiling - 0.3
          && room.containsPoint((float)(eye [0] + lookX * along), (float)(eye [1] + lookY * along), wall.getThickness() / 2 + 5)) {
        return wall;
      }
    }
    return null;
  }

  private static List<int []> getGrid(int width, int height, int columns, int rows, boolean staggered) {
    List<int []> pixels = new ArrayList<int []>();
    for (int row = 0; row < rows; row++) {
      for (int column = 0; column < columns; column++) {
        // Each row starts a little farther than the one above: a thin slot that runs up a picture between
        // two columns of a square grid crosses the pixels of some rows of this one
        double shift = staggered ? row * 0.6180339887 % 1 : 0.5;
        pixels.add(new int [] {Math.min(width - 1, (int)((column + shift) * width / columns)), (int)((row + 0.5f) * height / rows)});
      }
    }
    return pixels;
  }

  private static List<HomeMCPHandler.IdentifiedItem> draw(HomeMCPHandler.ImageProvider provider, HomeViewpoints.Pose pose,
                                                          Level level, int width, int height, List<int []> pixels) {
    HomeMCPHandler.Image3DRequest request = new HomeMCPHandler.Image3DRequest(width, height, HomeMCPHandler.Image3DRequest.OPENGL,
        false, false, false, pose, level, true, 0);
    request.setIdentifiedPixels(pixels);
    HomeMCPHandler.Image3D image = provider.get3DImage(request);
    List<HomeMCPHandler.IdentifiedItem> items = image != null ? image.getIdentifiedItems() : null;
    return items != null && items.size() == pixels.size() ? items : null;
  }

  private static void add(Map<String, Finding> findings, String key, String text, float [] point, int picturePixels) {
    Finding finding = findings.get(key);
    if (finding == null) {
      finding = new Finding();
      finding.text = text;
      finding.point = point;
      finding.picturePixels = picturePixels;
      // The key ends with what shows, after the room or the outside and the view
      int separator = key.lastIndexOf(": ");
      String view = separator > 0 ? key.substring(0, separator) : "";
      finding.group = (view.indexOf(", looking") > 0 ? view.substring(0, view.indexOf(", looking")) : "outside")
          + "|" + key.substring(separator + 2);
      findings.put(key, finding);
    }
    finding.pixels++;
  }

  /**
   * Returns the room that the side of a wall drawn at a point faces, or <code>null</code> if the point is
   * on the top or on an end of the wall, if that side faces no room, or if the wall has finishes that
   * change with the height, as a siding above a roof.
   */
  private static Room getRoomFacedAt(Home home, Wall wall, float [] point, Map<Wall, Room []> facedRooms) {
    return getRoomFacedAt(home, wall, point, facedRooms, new int [1]);
  }

  /**
   * @param side receives 0 if the point is on the left side of the wall, 1 if it is on its right side
   */
  private static Room getRoomFacedAt(Home home, Wall wall, float [] point, Map<Wall, Room []> facedRooms, int [] side) {
    float [][] points = wall.getPoints();
    if (points.length < 4) {
      return null;
    }
    for (String name : wall.getPropertyNames()) {
      if (name.toLowerCase(Locale.ENGLISH).indexOf("finish") >= 0) {
        return null;
      }
    }
    int half = points.length / 2;
    double leftDistance = Double.MAX_VALUE;
    double rightDistance = Double.MAX_VALUE;
    for (int i = 0; i < half - 1; i++) {
      leftDistance = Math.min(leftDistance, java.awt.geom.Line2D.ptSegDist(points [i][0], points [i][1],
          points [i + 1][0], points [i + 1][1], point [0], point [1]));
      rightDistance = Math.min(rightDistance, java.awt.geom.Line2D.ptSegDist(points [half + i][0], points [half + i][1],
          points [half + i + 1][0], points [half + i + 1][1], point [0], point [1]));
    }
    double endDistance = Math.min(
        java.awt.geom.Line2D.ptSegDist(points [0][0], points [0][1], points [points.length - 1][0], points [points.length - 1][1],
            point [0], point [1]),
        java.awt.geom.Line2D.ptSegDist(points [half - 1][0], points [half - 1][1], points [half][0], points [half][1], point [0], point [1]));
    float elevation = HomeDefects.getElevation(wall.getLevel());
    double top = elevation + Math.max(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1));
    double sideDistance = Math.min(leftDistance, rightDistance);
    if (sideDistance > 0.5 || endDistance < sideDistance - 0.01 || point [2] > top - 1) {
      return null;
    }
    Room [] rooms = facedRooms.get(wall);
    if (rooms == null) {
      rooms = HomeDefects.getFacedRooms(home, wall);
      facedRooms.put(wall, rooms);
    }
    side [0] = leftDistance <= rightDistance ? 0 : 1;
    return rooms [side [0]];
  }

  /**
   * The finishes of the outside of a home: the ones of the sides of its walls that face no room, and the
   * ones of the walls of the dormers of its roofs.
   */
  private static final class OutsideFinishes {
    private final java.util.Set<Integer> colors = new java.util.HashSet<Integer>();
    private final java.util.Set<String>  textures = new java.util.HashSet<String>();

    OutsideFinishes(Home home, Map<Wall, Room []> facedRooms) {
      for (Wall wall : home.getWalls()) {
        if (wall.getLevel() != null && !wall.getLevel().isViewable()) {
          continue;
        }
        Room [] rooms = facedRooms.get(wall);
        if (rooms == null) {
          rooms = HomeDefects.getFacedRooms(home, wall);
          facedRooms.put(wall, rooms);
        }
        for (int side = 0; side < 2; side++) {
          if (rooms [side] == null || HomeDefects.isOutdoorRoom(home, rooms [side])) {
            add(side == 0 ? wall.getLeftSideColor() : wall.getRightSideColor(),
                side == 0 ? wall.getLeftSideTexture() : wall.getRightSideTexture());
          }
        }
      }
      for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
        try {
          Object spec = JSONParser.parse(roof.piece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY));
          if (spec instanceof Map) {
            addColor(((Map<?, ?>)spec).get("gable_color"));
            if (((Map<?, ?>)spec).get("dormers") instanceof List) {
              for (Object dormer : (List<?>)((Map<?, ?>)spec).get("dormers")) {
                if (dormer instanceof Map) {
                  addColor(((Map<?, ?>)dormer).get("side_color"));
                  addColor(((Map<?, ?>)dormer).get("gable_color"));
                }
              }
            }
          }
        } catch (RuntimeException ex) {
          // A roof whose description isn't read gives no color
        }
      }
    }

    private void addColor(Object color) {
      Integer value = color != null ? AssistantCommandExecutor.parseColor(color.toString()) : null;
      if (value != null) {
        this.colors.add(Integer.valueOf(value.intValue() & 0xFFFFFF));
      }
    }

    private void add(Integer color, com.eteks.sweethome3d.model.HomeTexture texture) {
      if (texture != null) {
        this.textures.add(texture.getName() != null ? texture.getName() : String.valueOf(texture.getCatalogId()));
      } else if (color != null) {
        this.colors.add(Integer.valueOf(color.intValue() & 0xFFFFFF));
      }
    }

    /**
     * Returns <code>true</code> if a side of a wall has a finish of the outside of the home.
     */
    boolean contains(Wall wall, int side) {
      com.eteks.sweethome3d.model.HomeTexture texture = side == 0 ? wall.getLeftSideTexture() : wall.getRightSideTexture();
      Integer color = side == 0 ? wall.getLeftSideColor() : wall.getRightSideColor();
      return texture != null
          ? this.textures.contains(texture.getName() != null ? texture.getName() : String.valueOf(texture.getCatalogId()))
          : color != null && this.colors.contains(Integer.valueOf(color.intValue() & 0xFFFFFF));
    }
  }

  /**
   * Tells where a look from a room passes the height of its ceiling to reach a roof just above it, and
   * what closes that place: over the top of a wall lower than the ceiling, or between the outline of the
   * room and the wall beside it.
   * @param eye   where the look starts
   * @param point where it meets the roof
   */
  private static String describeCeilingLine(Home home, Room room, double [] eye, float [] point, double ceiling) {
    // Where the look is at the height of the ceiling
    double t = point [2] - eye [2] > 0.01 ? (ceiling - eye [2]) / (point [2] - eye [2]) : 1;
    float x = (float)(eye [0] + (point [0] - eye [0]) * t);
    float y = (float)(eye [1] + (point [1] - eye [1]) * t);
    float floor = HomeDefects.getElevation(room.getLevel());
    Wall closest = null;
    double closestDistance = 25;
    for (Wall wall : home.getWalls()) {
      if (wall.getLevel() == room.getLevel() && wall.getLength() >= 1) {
        double distance = Math.max(0, java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(), x, y)
            - wall.getThickness() / 2);
        if (distance < closestDistance) {
          closestDistance = distance;
          closest = wall;
        }
      }
    }
    String place = "at (" + Math.round(x) + ", " + Math.round(y) + ")";
    if (closest == null) {
      return "the look passes the ceiling " + place + ", where no wall stands: the ceiling of the room stops short there. "
          + "Bring the outline of the room to what closes it (modify_room with \"points\")";
    }
    String wallId = HomeItemIds.getId(closest);
    double place01 = Math.max(0, Math.min(1, ((x - closest.getXStart()) * (closest.getXEnd() - closest.getXStart())
        + (y - closest.getYStart()) * (closest.getYEnd() - closest.getYStart())) / (closest.getLength() * closest.getLength())));
    double wallHeight = HomeDefects.getWallHeight(home, closest, (float)place01);
    double wallTop = floor + wallHeight;
    if (closest.containsPoint(x, y, 0.5f) && wallTop < ceiling + 0.05) {
      // Over the wall
      return "the look passes over the top of " + wallId + " " + place + ", "
          + (ceiling - wallTop < 0.05 ? "level with the ceiling" : HomeDefects.format(Math.round((ceiling - wallTop) * 10) / 10.) + " cm under the ceiling")
          + ": raise that wall above the ceiling, {\"action\":\"modify_wall\",\"id\":\"" + wallId
          + "\",\"height\":" + HomeDefects.format(Math.ceil(ceiling - floor + 3)) + "}";
    } else if (!room.containsPoint(x, y, 0) && !closest.containsPoint(x, y, 0.5f)) {
      // Between the room and the wall
      return "the look passes the ceiling " + place + ", " + HomeDefects.format(Math.max(0.1, Math.round(closestDistance * 10) / 10.))
          + " cm from the face of " + wallId + " and out of the outline of the room: the ceiling stops short of that wall. "
          + "Bring the side of the room to the wall (modify_room with \"points\"); raising the wall doesn't close it";
    }
    return "the look passes the ceiling " + place + ", beside " + wallId + " (its top is " + HomeDefects.format(Math.round((wallTop - ceiling) * 10) / 10.)
        + " cm above the ceiling): the ceiling of the room and the roof are " + Math.max(1, Math.round(point [2] - ceiling))
        + " cm apart there. Lower the ceiling under the roof where they meet, or let the ceiling follow the roof "
        + "({\"action\":\"modify_room\",\"id\":\"" + HomeItemIds.getId(room) + "\",\"ceiling\":\"follow_roof\"})";
  }

  /**
   * Returns the elevation of the lowest underside of a roof above the floor of a room at a point, or NaN.
   */
  private static double getRoofUnderside(List<HomeRoofs.Roof> roofs, float floor, float x, float y) {
    double lowest = Double.NaN;
    for (HomeRoofs.Roof roof : roofs) {
      double underside = roof.elevation + roof.model.getGeometry().getCeilingHeight(x, y);
      if (underside > floor && !(underside >= lowest)) {
        lowest = underside;
      }
    }
    return lowest;
  }

  /**
   * Returns the places a room is seen from: a point inside it, then the places the farthest from the
   * ones chosen so far, as the middle of an alcove or the end of an L, while they are far enough.
   * @param count    the largest count of places
   * @param distance a place is added while it is this far from the other ones
   */
  private static List<float []> getPlaces(Room room, float [] place, int count, double distance) {
    List<float []> places = new ArrayList<float []>();
    places.add(place);
    if (count <= 1) {
      return places;
    }
    java.awt.geom.Rectangle2D box = HomeDefects.getArea(room.getPoints()).getBounds2D();
    double step = Math.max(40, Math.max(box.getWidth(), box.getHeight()) / 40);
    List<float []> candidates = new ArrayList<float []>();
    for (double y = box.getMinY() + step / 2; y < box.getMaxY(); y += step) {
      for (double x = box.getMinX() + step / 2; x < box.getMaxX(); x += step) {
        // Not in a wall along a side of the room, from where everything around would show
        boolean inside = room.containsPoint((float)x, (float)y, 0);
        for (int around = 0; around < 8 && inside; around++) {
          inside = room.containsPoint((float)(x + Math.cos(around * Math.PI / 4) * PLACE_MARGIN),
              (float)(y + Math.sin(around * Math.PI / 4) * PLACE_MARGIN), 0);
        }
        if (inside) {
          candidates.add(new float [] {(float)x, (float)y});
        }
      }
    }
    while (places.size() < count) {
      float [] farthest = null;
      double farthestDistance = distance;
      for (float [] candidate : candidates) {
        double closest = Double.MAX_VALUE;
        for (float [] chosen : places) {
          closest = Math.min(closest, Math.hypot(candidate [0] - chosen [0], candidate [1] - chosen [1]));
        }
        if (closest >= farthestDistance) {
          farthestDistance = closest;
          farthest = candidate;
        }
      }
      if (farthest == null) {
        break;
      }
      places.add(farthest);
    }
    return places;
  }

  /**
   * Returns the direction of the look at a pixel of a picture taken from a place: x and y of the plan, and
   * the elevation. The yaw 0 looks down the plan, a positive pitch looks down, and the field of view is the
   * one of the width of the picture.
   */
  static double [] getDirection(HomeViewpoints.Pose pose, int x, int y, int width, int height) {
    double yaw = pose.getYaw();
    double pitch = pose.getPitch();
    double [] forward = {-Math.sin(yaw), Math.cos(yaw)};
    double [] right = {-Math.cos(yaw), -Math.sin(yaw)};
    double tangent = Math.tan(pose.getFieldOfView() / 2);
    double across = (2 * (x + 0.5) / width - 1) * tangent;
    double up = (1 - 2 * (y + 0.5) / height) * tangent * height / width;
    double [] direction = {
        forward [0] * Math.cos(pitch) + right [0] * across + forward [0] * Math.sin(pitch) * up,
        forward [1] * Math.cos(pitch) + right [1] * across + forward [1] * Math.sin(pitch) * up,
        -Math.sin(pitch) + Math.cos(pitch) * up};
    double length = Math.sqrt(direction [0] * direction [0] + direction [1] * direction [1] + direction [2] * direction [2]);
    return new double [] {direction [0] / length, direction [1] / length, direction [2] / length};
  }

  /**
   * Returns <code>true</code> if a look goes through a door or a window, open or with panes, within
   * <code>distance</code> cm: what shows beyond is seen as from any room.
   * @param eye       x, y and elevation of the eye
   * @param direction a vector of length 1
   */
  static boolean isThroughOpening(Home home, double [] eye, double [] direction, double distance) {
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (!piece.isDoorOrWindow() || !piece.isVisible() || piece.getLevel() != null && !piece.getLevel().isViewable()) {
        continue;
      }
      double centerX = piece.getX() - eye [0];
      double centerY = piece.getY() - eye [1];
      double bottom = piece.getGroundElevation() - eye [2];
      double centerZ = bottom + piece.getHeight() / 2.;
      if (piece.getPitch() != 0 || piece.getRoll() != 0) {
        // A window in a slope: within the sphere around it
        double along = centerX * direction [0] + centerY * direction [1] + centerZ * direction [2];
        double radius = Math.max(piece.getWidth(), Math.max(piece.getDepth(), piece.getHeight())) / 2. + OPENING_MARGIN;
        if (along > 0 && along < distance + radius
            && centerX * centerX + centerY * centerY + centerZ * centerZ - along * along <= radius * radius) {
          return true;
        }
        continue;
      }
      // Upright: through the rectangle of its width and its height, at any point of its depth
      double cos = Math.cos(piece.getAngle());
      double sin = Math.sin(piece.getAngle());
      double facing = -sin * direction [0] + cos * direction [1];
      if (Math.abs(facing) < 1E-6) {
        continue;
      }
      for (int side = -1; side <= 1; side++) {
        double offset = side * piece.getDepth() / 2.;
        double t = (-sin * (centerX - sin * offset) + cos * (centerY + cos * offset)) / facing;
        if (t <= 0 || t > distance) {
          continue;
        }
        double across = cos * (direction [0] * t - centerX) + sin * (direction [1] * t - centerY);
        double height = direction [2] * t - bottom;
        if (Math.abs(across) <= piece.getWidth() / 2. + OPENING_MARGIN && height >= -OPENING_MARGIN
            && height <= piece.getHeight() + OPENING_MARGIN) {
          return true;
        }
      }
    }
    return false;
  }

  /** How far around a door or a window a look still goes through it: its frame is in the wall. */
  private static final double OPENING_MARGIN = 4;

  /**
   * Returns the point where a look leaves a room, by its sides, its floor or its ceiling: x, y and elevation.
   */
  private static float [] getExit(Room room, double [] eye, double [] direction, double floor, double ceiling) {
    double [] point = eye.clone();
    for (int step = 0; step < 600; step++) {
      point [0] += direction [0] * 5;
      point [1] += direction [1] * 5;
      point [2] += direction [2] * 5;
      if (point [2] > ceiling || point [2] < floor || !room.containsPoint((float)point [0], (float)point [1], 0)) {
        break;
      }
    }
    return new float [] {(float)point [0], (float)point [1], (float)point [2]};
  }

  /**
   * Returns the elevation of the eyes of who stands in a room: 160 cm above its floor, or 40 cm under a lower ceiling.
   */
  private static float getEyeElevation(Home home, Room room) {
    float floor = HomeDefects.getElevation(room.getLevel());
    double ownCeiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
    double ceiling = Double.isNaN(ownCeiling) ? floor + HomeDefects.getLevelHeight(home, room.getLevel()) : ownCeiling;
    return floor + (float)Math.max(30, Math.min(160, ceiling - floor - 40));
  }

  /**
   * Returns the report of the visual sweep of a home.
   * @param arguments <code>rooms</code> (ids), <code>levels</code> (names or ids), <code>exterior</code> and
   *                  <code>budget</code> (the largest count of pictures)
   */
  static String sweep(Home home, HomeMCPHandler.ImageProvider provider, Map<String, Object> arguments) {
    if (provider == null) {
      return "Visual sweep: no picture of the home can be drawn here.";
    }
    List<String> roomIds = new ArrayList<String>();
    if (arguments.get("rooms") instanceof List) {
      for (Object id : (List<?>)arguments.get("rooms")) {
        roomIds.add(String.valueOf(id).trim().toLowerCase(Locale.ENGLISH));
      }
    }
    List<String> levelNames = new ArrayList<String>();
    if (arguments.get("levels") instanceof List) {
      for (Object name : (List<?>)arguments.get("levels")) {
        levelNames.add(String.valueOf(name).trim().toLowerCase(Locale.ENGLISH));
      }
    }
    int budget = arguments.get("budget") instanceof Number
        ? Math.max(1, Math.min(MAX_BUDGET, ((Number)arguments.get("budget")).intValue())) : DEFAULT_BUDGET;
    boolean exterior = !Boolean.FALSE.equals(arguments.get("exterior"));
    int quality = 1;
    if (arguments.get("quality") != null) {
      quality = java.util.Arrays.asList(QUALITY_NAMES).indexOf(String.valueOf(arguments.get("quality")).trim().toLowerCase(Locale.ENGLISH));
      if (quality < 0) {
        return "Visual sweep: \"quality\" is fast, normal or high.";
      }
    }
    final int columns = QUALITIES [quality][0];
    final int rows = QUALITIES [quality][1];
    final int minPixels = QUALITIES [quality][2];
    final int exteriorColumns = QUALITIES [quality][3];
    final int exteriorRows = QUALITIES [quality][4];
    final int minExteriorPixels = QUALITIES [quality][5];
    final int placesPerRoom = QUALITIES [quality][6];

    List<Room> rooms = new ArrayList<Room>();
    List<String> indoorIds = new ArrayList<String>();
    for (Room room : home.getRooms()) {
      Level level = room.getLevel();
      String id = HomeItemIds.getId(room);
      if (room.getPointCount() < 3 || room.getArea() < 10000 || level != null && !level.isViewable()
          || HomeCeilingGaps.isCeilingOnly(room) || HomeDefects.isVoidRoom(room)
          || HomeDefects.isOutdoorRoom(home, room)) {
        continue;
      }
      // Every room indoors counts in what shows from outside, the ones asked are visited
      indoorIds.add(id);
      if (!roomIds.isEmpty() && (id == null || !roomIds.contains(id.toLowerCase(Locale.ENGLISH)))
          || !levelNames.isEmpty() && (level == null || !levelNames.contains(level.getName().toLowerCase(Locale.ENGLISH))
              && (HomeItemIds.getId(level) == null || !levelNames.contains(HomeItemIds.getId(level).toLowerCase(Locale.ENGLISH))))) {
        continue;
      }
      rooms.add(room);
    }
    List<int []> grid = getGrid(WIDTH, HEIGHT, columns, rows, quality > 0);
    // The places the home is seen from: six for each room, then five above the home
    List<HomeViewpoints.Pose> poses = new ArrayList<HomeViewpoints.Pose>();
    List<Room> poseRooms = new ArrayList<Room>();
    List<String> posePlaces = new ArrayList<String>();
    List<String> exteriorNames = new ArrayList<String>();
    // The numbers of the views from outside that look at a roof, from 1
    List<Integer> roofViews = new ArrayList<Integer>();
    int seenRooms = 0;
    int lowPlaces = 0;
    List<HomeRoofs.Roof> roofs = new ArrayList<HomeRoofs.Roof>();
    for (HomeRoofs.Roof roof : HomeRoofs.get(home)) {
      if (roof.piece.getLevel() == null || roof.piece.getLevel().isViewable()) {
        roofs.add(roof);
      }
    }
    final double placeDistance = quality == 2 ? 140 : 200;
    for (Room room : rooms) {
      if (poses.size() + VIEW_NAMES.length > budget) {
        break;
      }
      float [] place = HomeDefects.getInsidePoint(room);
      if (place == null) {
        continue;
      }
      seenRooms++;
      // Where the room is seen from: a point inside it, and the places far from it
      List<float []> places = getPlaces(room, place, placesPerRoom, placeDistance);
      float floorElevation = HomeDefects.getElevation(room.getLevel());
      float eye = getEyeElevation(home, room);
      for (int index = 0; index < places.size() && poses.size() + VIEW_NAMES.length <= budget; index++) {
        float [] viewPlace = places.get(index);
        // Under a roof lower than the eyes of who stands, the place is seen from under that roof
        float placeEye = eye;
        double roofUnderside = getRoofUnderside(roofs, floorElevation, viewPlace [0], viewPlace [1]);
        if (!Double.isNaN(roofUnderside) && roofUnderside - 20 < eye) {
          if (roofUnderside - floorElevation < MIN_HEADROOM) {
            lowPlaces++;
            continue;
          }
          placeEye = (float)Math.max(floorElevation + 30, roofUnderside - 20);
        }
        for (int view = 0; view < VIEW_NAMES.length; view++) {
          float yaw = view < 4 ? (float)(view * Math.PI / 2) : 0;
          float pitch = view == 4 ? (float)Math.toRadians(-80) : view == 5 ? (float)Math.toRadians(80) : 0;
          poses.add(new HomeViewpoints.Pose(viewPlace [0], viewPlace [1], placeEye, yaw, pitch, (float)Math.toRadians(90), false));
          poseRooms.add(room);
          posePlaces.add((index == 0 && placeEye == eye ? "" : " from (" + Math.round(viewPlace [0]) + ", " + Math.round(viewPlace [1]) + ")")
              + (placeEye == eye ? "" : ", the eyes " + Math.round(placeEye - floorElevation) + " cm above the floor under the roof"));
        }
      }
    }
    int skippedRooms = rooms.size() - seenRooms;
    if (exterior && poses.size() + 9 <= budget) {
      float [] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
      float top = 0;
      for (Wall wall : home.getWalls()) {
        if (wall.getLevel() == null || wall.getLevel().isViewable()) {
          for (float [] point : wall.getPoints()) {
            bounds [0] = Math.min(bounds [0], point [0]);
            bounds [1] = Math.min(bounds [1], point [1]);
            bounds [2] = Math.max(bounds [2], point [0]);
            bounds [3] = Math.max(bounds [3], point [1]);
          }
          top = Math.max(top, HomeDefects.getElevation(wall.getLevel())
              + Math.max(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1)));
        }
      }
      // The roofs rise above the walls
      for (HomePieceOfFurniture piece : home.getFurniture()) {
        if (isRoof(piece) && piece.isVisible() && (piece.getLevel() == null || piece.getLevel().isViewable())) {
          top = Math.max(top, piece.getGroundElevation() + piece.getHeight());
        }
      }
      if (bounds [0] < bounds [2] && bounds [1] < bounds [3]) {
        float centerX = (bounds [0] + bounds [2]) / 2;
        float centerY = (bounds [1] + bounds [3]) / 2;
        float size = Math.max(bounds [2] - bounds [0], bounds [3] - bounds [1]);
        String [] names = {"from above", "from above its top left corner", "from above its top right corner",
            "from above its bottom right corner", "from above its bottom left corner"};
        for (int view = 0; view < names.length; view++) {
          if (view == 0) {
            poses.add(new HomeViewpoints.Pose(centerX, centerY, top + size * 0.8f + 300, 0, (float)Math.toRadians(89),
                (float)Math.toRadians(70), true));
          } else {
            float cornerX = view == 1 || view == 4 ? bounds [0] - size * 0.35f : bounds [2] + size * 0.35f;
            float cornerY = view <= 2 ? bounds [1] - size * 0.35f : bounds [3] + size * 0.35f;
            // The yaw 0 looks down the plan, toward the y that grow
            float yaw = (float)Math.atan2(-(centerX - cornerX), centerY - cornerY);
            poses.add(new HomeViewpoints.Pose(cornerX, cornerY, top + size * 0.5f + 200, yaw, (float)Math.toRadians(50),
                (float)Math.toRadians(70), true));
          }
          poseRooms.add(null);
          exteriorNames.add(names [view]);
        }
        // From each side, a little above the middle of its height
        String [] sideNames = {"from the top of the plan", "from the right of the plan", "from the bottom of the plan",
            "from the left of the plan"};
        for (int side = 0; side < sideNames.length; side++) {
          float distance = size * 0.9f + 300;
          float x = side == 1 ? bounds [2] + distance : side == 3 ? bounds [0] - distance : centerX;
          float y = side == 0 ? bounds [1] - distance : side == 2 ? bounds [3] + distance : centerY;
          float yaw = (float)Math.atan2(-(centerX - x), centerY - y);
          poses.add(new HomeViewpoints.Pose(x, y, top * 0.75f + 150, yaw, (float)Math.toRadians(8), (float)Math.toRadians(60), true));
          poseRooms.add(null);
          exteriorNames.add(sideNames [side]);
        }
        // Each roof from above its four sides, close enough to see a slot between it and a wall
        List<HomePieceOfFurniture> roofPieces = new ArrayList<HomePieceOfFurniture>();
        for (HomePieceOfFurniture piece : home.getFurniture()) {
          if (isRoof(piece) && piece.isVisible() && (piece.getLevel() == null || piece.getLevel().isViewable())
              && piece.getWidth() * piece.getDepth() >= 40000) {
            roofPieces.add(piece);
          }
        }
        java.util.Collections.sort(roofPieces, new java.util.Comparator<HomePieceOfFurniture>() {
            public int compare(HomePieceOfFurniture piece1, HomePieceOfFurniture piece2) {
              return Float.compare(piece2.getWidth() * piece2.getDepth(), piece1.getWidth() * piece1.getDepth());
            }
          });
        String [] roofSideNames = {"the top", "the right", "the bottom", "the left"};
        for (int index = 0; index < roofPieces.size() && index < MAX_ROOFS && quality > 0 && poses.size() + 4 <= budget; index++) {
          HomePieceOfFurniture piece = roofPieces.get(index);
          java.awt.geom.Rectangle2D box = HomeDefects.getArea(piece.getPoints()).getBounds2D();
          float roofTop = piece.getGroundElevation() + piece.getHeight();
          for (int side = 0; side < 4; side++) {
            // As far as the roof is wide seen from that side, and as high above it: a look 45 degrees down
            float distance = (float)(Math.max(250, (side % 2 == 0 ? box.getWidth() : box.getHeight()) * 0.6)
                + (side % 2 == 0 ? box.getHeight() : box.getWidth()) / 2);
            float x = (float)(side == 1 ? box.getCenterX() + distance : side == 3 ? box.getCenterX() - distance : box.getCenterX());
            float y = (float)(side == 0 ? box.getCenterY() - distance : side == 2 ? box.getCenterY() + distance : box.getCenterY());
            float middle = piece.getGroundElevation() + piece.getHeight() * 0.5f;
            float yaw = (float)Math.atan2(-(box.getCenterX() - x), box.getCenterY() - y);
            // Over the home, above every roof: a place 45 degrees up from a low roof may be under a higher one,
            // from where the rooms under that roof would show
            float cameraZ = middle + distance;
            if (x >= bounds [0] && x <= bounds [2] && y >= bounds [1] && y <= bounds [3]) {
              cameraZ = Math.max(cameraZ, top + 100);
            }
            poses.add(new HomeViewpoints.Pose(x, y, cameraZ, yaw, (float)Math.atan2(cameraZ - middle, distance),
                (float)Math.toRadians(70), true));
            poseRooms.add(null);
            exteriorNames.add("from above " + roofSideNames [side] + " of the roof "
                + HomeDefects.name(HomeItemIds.getId(piece), piece.getName()));
            roofViews.add(Integer.valueOf(exteriorNames.size()));
          }
        }
        // Each end of a roof that has no wall of its own, from above and from close: the walls of the home close it
        int endViews = 0;
        for (HomeRoofs.Roof roof : roofs) {
          for (double [] end : roof.model.getOpenEnds()) {
            double length = Math.hypot(end [2] - end [0], end [3] - end [1]);
            // As many views as it takes to see the whole end: a view shows about 0.75 times its distance of it
            double middleUnderside = roof.elevation + roof.model.getGeometry().getCeilingHeight(
                (end [0] + end [2]) / 2 + end [4] * 0.5, (end [1] + end [3]) / 2 + end [5] * 0.5);
            double range = (top + 150 - (Double.isNaN(middleUnderside) ? roof.elevation + roof.model.getEaveHeight() : middleUnderside))
                / Math.sin(Math.toRadians(55));
            int parts = (int)Math.max(1, Math.ceil(length / Math.max(100, 0.75 * range)));
            for (int part = 0; part < parts && length >= 60 && quality > 0 && endViews < MAX_END_VIEWS && poses.size() < budget; part++) {
              double x = end [0] + (end [2] - end [0]) * (part + 0.5) / parts;
              double y = end [1] + (end [3] - end [1]) * (part + 0.5) / parts;
              double underside = roof.elevation + roof.model.getGeometry().getCeilingHeight(x + end [4] * 0.5, y + end [5] * 0.5);
              if (Double.isNaN(underside)) {
                continue;
              }
              // From above everything, 55 degrees down toward the end, on the side where the roof stops
              double height = top + 150 - underside;
              double distance = height / Math.tan(Math.toRadians(55));
              float cameraX = (float)(x - end [4] * distance);
              float cameraY = (float)(y - end [5] * distance);
              float yaw = (float)Math.atan2(-(x - cameraX), y - cameraY);
              poses.add(new HomeViewpoints.Pose(cameraX, cameraY, top + 150, yaw, (float)Math.toRadians(55), (float)Math.toRadians(50), true));
              poseRooms.add(null);
              exteriorNames.add("from above the end of the roof " + HomeDefects.name(HomeItemIds.getId(roof.piece), roof.piece.getName())
                  + " at (" + Math.round(x) + ", " + Math.round(y) + ")");
              roofViews.add(Integer.valueOf(exteriorNames.size()));
              endViews++;
            }
          }
        }
      }
    }
    if (poses.isEmpty()) {
      return skippedRooms > 0
          ? "Visual sweep: " + skippedRooms + (skippedRooms == 1 ? " room wasn't" : " rooms weren't") + " seen: the sweep stopped at "
              + budget + " views, and a room takes " + VIEW_NAMES.length + ". Raise \"budget\" (" + MAX_BUDGET + " at most)."
          : "Visual sweep: no room indoors to look at" + (roomIds.isEmpty() && levelNames.isEmpty() ? "." : " among the ones asked.");
    }
    // Every picture from one scene if the provider can, otherwise one by one
    // The pictures from outside are looked at closely: a strip of wall between two roofs is a few pixels wide
    List<int []> exteriorGrid = getGrid(WIDTH, HEIGHT, exteriorColumns, exteriorRows, false);
    int roomPoses = poses.size() - exteriorNames.size();
    List<List<int []>> posePixels = new ArrayList<List<int []>>();
    for (int i = 0; i < poses.size(); i++) {
      posePixels.add(i < roomPoses ? grid : exteriorGrid);
    }
    // Every view from one scene if the provider can, otherwise one picture after the other
    List<List<HomeMCPHandler.IdentifiedItem>> views = provider.identifyViews(poses, home.getSelectedLevel(), WIDTH, HEIGHT, posePixels);
    if (views == null || views.size() != poses.size()) {
      views = new ArrayList<List<HomeMCPHandler.IdentifiedItem>>();
      for (int i = 0; i < poses.size(); i++) {
        List<HomeMCPHandler.IdentifiedItem> items = draw(provider, poses.get(i),
            poseRooms.get(i) != null ? poseRooms.get(i).getLevel() : home.getSelectedLevel(), WIDTH, HEIGHT, posePixels.get(i));
        if (items == null) {
          return "Visual sweep: what is drawn at the pixels of a picture can't be told here. It needs the OpenGL renderer.";
        }
        views.add(items);
      }
    }
    int pictures = poses.size();
    int exteriorPictures = exteriorNames.size();
    List<String> sweptIds = indoorIds;
    Map<String, Finding> findings = new LinkedHashMap<String, Finding>();
    Map<Wall, Room []> facedRooms = new java.util.HashMap<Wall, Room []>();
    int exteriorIndex = 0;
    OutsideFinishes outsideFinishes = null;
    // What the rooms indoors and their walls cover, at any level
    java.awt.geom.Area indoors = new java.awt.geom.Area();
    for (Room indoorRoom : home.getRooms()) {
      if (indoorIds.contains(HomeItemIds.getId(indoorRoom))) {
        indoors.add(new java.awt.geom.Area(new java.awt.BasicStroke(60).createStrokedShape(HomeDefects.getArea(indoorRoom.getPoints()))));
        indoors.add(HomeDefects.getArea(indoorRoom.getPoints()));
      }
    }
    // The direction of the look at a pixel is computed from the place of the view: checked against what was identified
    int measured = 0;
    int agreeing = 0;
    for (int i = 0; i < roomPoses; i++) {
      HomeViewpoints.Pose pose = poses.get(i);
      List<HomeMCPHandler.IdentifiedItem> items = views.get(i);
      for (int k = 0; k < items.size(); k += 7) {
        float [] point = items.get(k).getPoint();
        if (point != null) {
          double [] direction = getDirection(pose, grid.get(k) [0], grid.get(k) [1], WIDTH, HEIGHT);
          double dx = point [0] - pose.getX();
          double dy = point [1] - pose.getY();
          double dz = point [2] - pose.getZ();
          double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
          if (length > 20) {
            measured++;
            if ((dx * direction [0] + dy * direction [1] + dz * direction [2]) / length > 0.9994) {
              // Less than 2 degrees apart
              agreeing++;
            }
          }
        }
      }
    }
    boolean cameraKnown = measured >= 10 && agreeing >= measured * 0.9;
    if (Boolean.getBoolean("com.eteks.sweethome3d.viewsTiming")) {
      System.err.println("Visual sweep: " + agreeing + " of " + measured + " looks agree with the pixels identified");
    }
    for (int i = 0; i < poses.size(); i++) {
      Room room = poseRooms.get(i);
      List<HomeMCPHandler.IdentifiedItem> items = views.get(i);
      if (room == null) {
        String prefix = "The home seen " + exteriorNames.get(exteriorIndex++) + ": ";
        for (HomeMCPHandler.IdentifiedItem identified : items) {
          if (identified.getItem() instanceof Wall && identified.getPoint() != null) {
            // A side of a wall that faces a room indoors, seen from outside: the wall between two roofs that don't meet
            String wallId = HomeItemIds.getId(identified.getItem());
            Object homeWall = wallId != null ? HomeItemIds.find(home, wallId) : identified.getItem();
            if (homeWall instanceof Wall) {
              int [] side = new int [1];
              Room faced = getRoomFacedAt(home, (Wall)homeWall, identified.getPoint(), facedRooms, side);
              if (faced != null && sweptIds.contains(HomeItemIds.getId(faced))) {
                if (outsideFinishes == null) {
                  outsideFinishes = new OutsideFinishes(home, facedRooms);
                }
                // A side painted as the outside of the home is one, as the side of a dormer that the wall of a room makes
                if (outsideFinishes.contains((Wall)homeWall, side [0])) {
                  continue;
                }
                add(findings, prefix + "wall" + wallId, prefix + "the side of " + wallId + " that faces " + label(home, faced)
                    + " shows: a side indoors seen from outside, as over a roof that stops under another one",
                    identified.getPoint(), items.size());
              }
            }
          } else if (identified.getItem() instanceof Room && identified.getPoint() != null
                     && (exteriorIndex <= ABOVE_VIEWS || roofViews.contains(Integer.valueOf(exteriorIndex)))) {
            // From above only: from a side, a floor shows through an open door
            Room seen = (Room)identified.getItem();
            if (exteriorIndex > ABOVE_VIEWS) {
              // From close to a roof, a floor shows through a window too
              HomeViewpoints.Pose roofPose = poses.get(i);
              double [] eyePoint = {roofPose.getX(), roofPose.getY(), roofPose.getZ()};
              float [] seenPoint = identified.getPoint();
              double distance = Math.sqrt((seenPoint [0] - eyePoint [0]) * (seenPoint [0] - eyePoint [0])
                  + (seenPoint [1] - eyePoint [1]) * (seenPoint [1] - eyePoint [1])
                  + (seenPoint [2] - eyePoint [2]) * (seenPoint [2] - eyePoint [2]));
              if (distance < 1 || isThroughOpening(home, eyePoint, new double [] {(seenPoint [0] - eyePoint [0]) / distance,
                      (seenPoint [1] - eyePoint [1]) / distance, (seenPoint [2] - eyePoint [2]) / distance}, distance)) {
                continue;
              }
            }
            String seenId = HomeItemIds.getId(seen);
            float seenFloor = HomeDefects.getElevation(seen.getLevel());
            // The edge of a floor, between its top and its underside, shows around a bay or a balcony
            boolean edge = identified.getPoint() [2] < seenFloor - 1 && identified.getPoint() [2] > seenFloor
                - (seen.getLevel() != null ? seen.getLevel().getFloorThickness() : 12) - 1;
            if (!edge && (seenId != null && sweptIds.contains(seenId) || HomeCeilingGaps.isCeilingOnly(seen))) {
              add(findings, prefix + seenId, prefix + "the "
                  + (Math.abs(identified.getPoint() [2] - seenFloor) < 3 ? "floor" : "ceiling") + " of " + label(home, seen)
                  + " shows: no roof, ceiling nor floor above covers it there", identified.getPoint(), items.size());
            }
          }
        }
        continue;
      }
      int view = i % VIEW_NAMES.length;
      Level level = room.getLevel();
      float floor = HomeDefects.getElevation(level);
      double ownCeiling = HomeCeilingGaps.getOwnCeilingElevation(home, room);
      double ceiling = Double.isNaN(ownCeiling) ? floor + HomeDefects.getLevelHeight(home, level) : ownCeiling;
      float eye = poses.get(i).getZ();
      String roomId = HomeItemIds.getId(room);
      String prefix = label(home, room) + (level != null ? " (" + level.getName() + ")" : "") + ", " + VIEW_NAMES [view]
          + posePlaces.get(i) + ": ";
      // What is outside and shows where no door nor window opens: the sky, the ground, a plant, a fence
      HomeViewpoints.Pose pose = poses.get(i);
      double [] eyePoint = {pose.getX(), pose.getY(), pose.getZ()};
      for (int k = 0; k < items.size() && cameraKnown; k++) {
        HomeMCPHandler.IdentifiedItem identified = items.get(k);
        Object item = identified.getItem();
        float [] point = identified.getPoint();
        String shown = null;
        double distance = 100000;
        if (item == null || point == null) {
          shown = "the sky or the background";
        } else if (item instanceof HomePieceOfFurniture) {
          HomePieceOfFurniture piece = (HomePieceOfFurniture)item;
          boolean outdoorPiece = HomeTerrain.isTerrain(piece) || piece.getProperty(AssistantPlantCommands.PLANT_PROPERTY) != null
              || piece.getProperty(AssistantFenceCommands.FENCE_PROPERTY) != null;
          if (outdoorPiece && !indoors.contains(point [0], point [1])) {
            shown = (HomeTerrain.isTerrain(piece) ? "the ground " : "") + HomeDefects.name(HomeItemIds.getId(piece), piece.getName());
            distance = Math.sqrt((point [0] - eyePoint [0]) * (point [0] - eyePoint [0])
                + (point [1] - eyePoint [1]) * (point [1] - eyePoint [1]) + (point [2] - eyePoint [2]) * (point [2] - eyePoint [2]));
          }
        }
        if (shown != null) {
          int [] pixel = grid.get(k);
          double [] direction = getDirection(pose, pixel [0], pixel [1], WIDTH, HEIGHT);
          if (!isThroughOpening(home, eyePoint, direction, distance)) {
            add(findings, prefix + "outside", prefix + shown + " shows where no door nor window opens: the look leaves the room there",
                getExit(room, eyePoint, direction, floor, ceiling), grid.size());
          }
        }
      }
      for (HomeMCPHandler.IdentifiedItem identified : items) {
        Object item = identified.getItem();
        float [] point = identified.getPoint();
        if (point != null && cameraKnown && (room.isCeilingVisible() || !Double.isNaN(ownCeiling))) {
          // What is seen over a wall that stops under the ceiling of the room
          Wall lowWall = getWallLookedOver(home, room, eyePoint, point, floor, ceiling);
          if (lowWall != null) {
            double top = floor + Math.max(lowWall.getHeight() != null ? lowWall.getHeight() : home.getWallHeight(),
                lowWall.getHeightAtEnd() != null ? lowWall.getHeightAtEnd() : 0);
            String wallId = HomeItemIds.getId(lowWall);
            add(findings, prefix + "over" + wallId, prefix + "the top of the wall " + wallId + " shows, " + Math.max(1, Math.round(ceiling - top))
                + " cm under the ceiling of the room: the look passes over it to what is behind (modify_wall with \"height\":"
                + Math.round(ceiling - floor) + " raises it to the ceiling)", point, grid.size());
          }
        }
        if (item == null || point == null) {
          // Through a window or a door the sky shows; over the head of who stands in a room with a ceiling, it doesn't
          if (view == 4 && !Double.isNaN(ownCeiling)) {
            add(findings, prefix + "sky", prefix + "the sky or the background shows", null, grid.size());
          }
        } else if (item instanceof HomePieceOfFurniture) {
          HomePieceOfFurniture piece = (HomePieceOfFurniture)item;
          String id = HomeItemIds.getId(piece);
          if (HomeTerrain.isTerrain(piece)) {
            // Under the floor of the room, not beyond its edge
            if (view == 5 && room.containsPoint(point [0], point [1], 0)) {
              add(findings, prefix + "ground", prefix + "the ground " + id + " shows through the floor", point, grid.size());
            }
          } else if (piece.getProperty(AssistantPlantCommands.PLANT_PROPERTY) != null) {
            // A plant that stands out of the room and is seen in it, not through a window
            if (!room.containsPoint(piece.getX(), piece.getY(), 0) && room.containsPoint(point [0], point [1], -10)
                && point [2] > floor + 5 && point [2] < ceiling - 5) {
              add(findings, prefix + id, prefix + HomeDefects.name(id, piece.getName())
                  + ", which stands out of the room, has branches in it", point, grid.size());
            }
          } else if (isRoof(piece) && !Double.isNaN(ownCeiling) && piece.getGroundElevation() + piece.getHeight() > ceiling
                     && point [2] > eye) {
            if (point [2] <= ceiling + CEILING_CRACK) {
              // The roof a few centimeters above the ceiling shows as a line where the ceiling meets a wall
              add(findings, prefix + "crack" + id, prefix + "(minor) the roof " + HomeDefects.name(id, piece.getName())
                  + " shows as a line, " + Math.max(1, Math.round(point [2] - ceiling)) + " cm above the ceiling of the room: "
                  + describeCeilingLine(home, room, new double [] {poses.get(i).getX(), poses.get(i).getY(), poses.get(i).getZ()},
                        point, ceiling), point, grid.size());
            } else {
              add(findings, prefix + id, prefix + "the roof " + HomeDefects.name(id, piece.getName())
                  + " shows, which the ceiling of the room should hide", point, grid.size());
            }
          } else if (isRoof(piece) && point [2] > floor + 20 && point [2] < ceiling - 1
                     && (room.isCeilingVisible() || !Double.isNaN(ownCeiling)) && room.containsPoint(point [0], point [1], -3)) {
            // A roof that passes a wall and enters the room under its ceiling
            add(findings, prefix + "in" + id, prefix + "the roof " + HomeDefects.name(id, piece.getName())
                + " enters the room under its ceiling, as an overhang that passes a wall: stop it at that wall (modify_roof with "
                + "the edge \"type\":\"clip\" or \"clip_to_walls\")", point, grid.size());
          }
        } else if (item instanceof Room && (roomId == null || !roomId.equals(HomeItemIds.getId(item)))) {
          Room other = (Room)item;
          float otherFloor = HomeDefects.getElevation(other.getLevel());
          float otherThickness = other.getLevel() != null ? other.getLevel().getFloorThickness() : 0;
          // The underside of a floor is its thickness under its level
          // Not the edge of a balcony or of a landing that a room two stories high looks at
          if (point [2] > otherFloor - otherThickness - 3 && point [2] < otherFloor + 3 && point [2] > eye + 20
              && otherFloor > floor + 50 && !Double.isNaN(ownCeiling) && otherFloor - otherThickness < ceiling - 3
              && ceiling <= otherFloor + 20) {
            add(findings, prefix + "under" + HomeItemIds.getId(other), prefix + "the underside of the floor of " + label(home, other)
                + " shows", point, grid.size());
          } else if (view == 5 && point [2] < floor - 20 && otherFloor < floor - 50 && !HomeCeilingGaps.isCeilingOnly(other)
                     && room.containsPoint(point [0], point [1], 0)) {
            // Seen under the floor of the room: beyond its edge, it's a room that a balcony overlooks
            add(findings, prefix + "below" + HomeItemIds.getId(other), prefix + label(home, other)
                + " of a level below shows through the floor", point, grid.size());
          }
        }
      }
    }

    StringBuilder text = new StringBuilder("Visual sweep: " + seenRooms + (seenRooms == 1 ? " room" : " rooms")
        + " seen from inside (around, up and down)" + (exteriorPictures > 0 ? " and the home from above and from its sides" : "") + ", in "
        + pictures + " views of which " + (columns * rows) + " pixels each were identified from inside"
        + (exteriorPictures > 0 ? ", " + (exteriorColumns * exteriorRows) + " from outside" : "")
        + " (quality " + QUALITY_NAMES [quality] + ").");
    // What shows in a room is told once, from the view that shows the most of it
    Map<String, Finding> best = new LinkedHashMap<String, Finding>();
    Map<String, Integer> viewCounts = new LinkedHashMap<String, Integer>();
    for (Finding finding : findings.values()) {
      if (finding.pixels >= (finding.picturePixels > columns * rows ? minExteriorPixels : minPixels)) {
        Finding other = best.get(finding.group);
        if (other == null || finding.pixels * (long)other.picturePixels > other.pixels * (long)finding.picturePixels) {
          best.put(finding.group, finding);
        }
        Integer groupViews = viewCounts.get(finding.group);
        viewCounts.put(finding.group, Integer.valueOf(groupViews == null ? 1 : groupViews.intValue() + 1));
      }
    }
    int count = 0;
    for (Finding finding : best.values()) {
      float share = finding.pixels * 100f / finding.picturePixels;
      text.append("\n- ").append(finding.text).append(" in ")
          .append(share >= 1 ? String.valueOf(Math.round(share)) : HomeDefects.format(Math.max(0.1, Math.round(share * 10) / 10.)))
          .append(" % of the view");
      if (finding.point != null) {
        text.append(", as at x ").append(Math.round(finding.point [0])).append(", y ").append(Math.round(finding.point [1]))
            .append(", elevation ").append(Math.round(finding.point [2])).append(" cm");
      }
      int otherViews = viewCounts.get(finding.group).intValue() - 1;
      if (otherViews > 0) {
        text.append(" (and in ").append(otherViews).append(otherViews == 1 ? " other view" : " other views").append(")");
      }
      count++;
    }
    if (count == 0) {
      text.append("\nNothing shows where it shouldn't: no sky, roof, wall top nor floor underside seen from a room with a ceiling, ")
          .append("nothing of the outside seen where no door nor window opens, no room seen through a floor or from above the home.");
    } else {
      text.append("\n").append(count).append(count == 1 ? " finding" : " findings")
          .append(". A grid of pixels is looked at, so a thin slot may be missed: ")
          .append(quality < 2 ? "\"quality\":\"high\" looks closer, from more places of each room, and " : "")
          .append("get_3d_image with \"identify\" tells what is at a pixel.");
    }
    if (lowPlaces > 0) {
      text.append("\n").append(lowPlaces).append(lowPlaces == 1 ? " place wasn't" : " places weren't")
          .append(" seen from: less than ").append(Math.round(MIN_HEADROOM)).append(" cm under the roof there.");
    }
    if (skippedRooms > 0) {
      text.append("\n").append(skippedRooms).append(skippedRooms == 1 ? " room wasn't" : " rooms weren't")
          .append(" seen: the sweep stopped at ").append(budget).append(" views. Raise \"budget\" (").append(MAX_BUDGET)
          .append(" at most), or give \"rooms\" or \"levels\".");
    }
    return text.toString();
  }
}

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
      {16, 12, 2, 96, 72, 12, 1},
      {32, 24, 4, 160, 120, 20, 5}};
  private static final String [] QUALITY_NAMES = {"fast", "normal", "high"};
  /** The count of pictures drawn from above the home, before the ones from its sides. */
  private static final int   ABOVE_VIEWS = 5;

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

  private static List<int []> getGrid(int width, int height, int columns, int rows) {
    List<int []> pixels = new ArrayList<int []>();
    for (int row = 0; row < rows; row++) {
      for (int column = 0; column < columns; column++) {
        pixels.add(new int [] {(int)((column + 0.5f) * width / columns), (int)((row + 0.5f) * height / rows)});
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
    return rooms [leftDistance <= rightDistance ? 0 : 1];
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
    List<int []> grid = getGrid(WIDTH, HEIGHT, columns, rows);
    // The places the home is seen from: six for each room, then five above the home
    List<HomeViewpoints.Pose> poses = new ArrayList<HomeViewpoints.Pose>();
    List<Room> poseRooms = new ArrayList<Room>();
    List<String> posePlaces = new ArrayList<String>();
    List<String> exteriorNames = new ArrayList<String>();
    int seenRooms = 0;
    for (Room room : rooms) {
      if (poses.size() + VIEW_NAMES.length > budget) {
        break;
      }
      float [] place = HomeDefects.getInsidePoint(room);
      if (place == null) {
        continue;
      }
      seenRooms++;
      // Where the room is seen from: a point inside it, and for the highest quality the quarters of its box too
      List<float []> places = new ArrayList<float []>();
      places.add(place);
      if (placesPerRoom > 1) {
        java.awt.geom.Rectangle2D box = HomeDefects.getArea(room.getPoints()).getBounds2D();
        for (int corner = 0; corner < 4 && places.size() < placesPerRoom; corner++) {
          float x = (float)(box.getMinX() + box.getWidth() * (corner % 2 == 0 ? 0.25 : 0.75));
          float y = (float)(box.getMinY() + box.getHeight() * (corner < 2 ? 0.25 : 0.75));
          if (room.containsPoint(x, y, 0) && Math.hypot(x - place [0], y - place [1]) >= 80) {
            places.add(new float [] {x, y});
          }
        }
      }
      float eye = getEyeElevation(home, room);
      for (int index = 0; index < places.size() && poses.size() + VIEW_NAMES.length <= budget; index++) {
        float [] viewPlace = places.get(index);
        for (int view = 0; view < VIEW_NAMES.length; view++) {
          float yaw = view < 4 ? (float)(view * Math.PI / 2) : 0;
          float pitch = view == 4 ? (float)Math.toRadians(-80) : view == 5 ? (float)Math.toRadians(80) : 0;
          poses.add(new HomeViewpoints.Pose(viewPlace [0], viewPlace [1], eye, yaw, pitch, (float)Math.toRadians(90), false));
          poseRooms.add(room);
          posePlaces.add(index == 0 ? "" : " from (" + Math.round(viewPlace [0]) + ", " + Math.round(viewPlace [1]) + ")");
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
    List<int []> exteriorGrid = getGrid(WIDTH, HEIGHT, exteriorColumns, exteriorRows);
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
              Room faced = getRoomFacedAt(home, (Wall)homeWall, identified.getPoint(), facedRooms);
              if (faced != null && sweptIds.contains(HomeItemIds.getId(faced))) {
                add(findings, prefix + "wall" + wallId, prefix + "the side of " + wallId + " that faces " + label(home, faced)
                    + " shows: a side indoors seen from outside, as over a roof that stops under another one",
                    identified.getPoint(), items.size());
              }
            }
          } else if (identified.getItem() instanceof Room && identified.getPoint() != null && exteriorIndex <= ABOVE_VIEWS) {
            // From above only: from a side, a floor shows through an open door
            Room seen = (Room)identified.getItem();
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
      float eye = getEyeElevation(home, room);
      String roomId = HomeItemIds.getId(room);
      String prefix = label(home, room) + (level != null ? " (" + level.getName() + ")" : "") + ", " + VIEW_NAMES [view]
          + posePlaces.get(i) + ": ";
      for (HomeMCPHandler.IdentifiedItem identified : items) {
        Object item = identified.getItem();
        float [] point = identified.getPoint();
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
            add(findings, prefix + id, prefix + "the roof " + HomeDefects.name(id, piece.getName())
                + " shows, which the ceiling of the room should hide", point, grid.size());
          }
        } else if (item instanceof Room && (roomId == null || !roomId.equals(HomeItemIds.getId(item)))) {
          Room other = (Room)item;
          float otherFloor = HomeDefects.getElevation(other.getLevel());
          float otherThickness = other.getLevel() != null ? other.getLevel().getFloorThickness() : 0;
          // The underside of a floor is its thickness under its level
          if (point [2] > otherFloor - otherThickness - 3 && point [2] < otherFloor + 3 && point [2] > eye + 20
              && otherFloor > floor + 50 && !Double.isNaN(ownCeiling) && otherFloor - otherThickness < ceiling - 3) {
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
      text.append("\nNothing shows where it shouldn't: no sky, roof nor floor underside seen from a room with a ceiling, ")
          .append("no room seen through a floor or from above the home.");
    } else {
      text.append("\n").append(count).append(count == 1 ? " finding" : " findings")
          .append(". A grid of pixels is looked at, so a thin slot may be missed: ")
          .append(quality < 2 ? "\"quality\":\"high\" looks closer, from more places of each room, and " : "")
          .append("get_3d_image with \"identify\" tells what is at a pixel.");
    }
    if (skippedRooms > 0) {
      text.append("\n").append(skippedRooms).append(skippedRooms == 1 ? " room wasn't" : " rooms weren't")
          .append(" seen: the sweep stopped at ").append(budget).append(" views. Raise \"budget\" (").append(MAX_BUDGET)
          .append(" at most), or give \"rooms\" or \"levels\".");
    }
    return text.toString();
  }
}

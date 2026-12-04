/*
 * AssistantWallSplitCommands.java 28 nov. 2026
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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands that cut walls and join them: <code>split_wall</code> makes several walls of one,
 * each with the thickness, the heights, the finishes and the properties of the original,
 * <code>remove_wall_part</code> opens a wall between two points, and <code>join_walls</code>
 * joins an end of a wall to another wall.
 * @author Sweet Home 3D contributors
 */
class AssistantWallSplitCommands {
  /** A cut closer than this to an end of a wall leaves nothing to cut. */
  private static final float MIN_PART_LENGTH = 1;
  /** An end farther than this from the wall it is joined to isn't joined to it anymore. */
  static final float STALE_JOIN_DISTANCE = 1;

  private static final List<String> SPLIT_WALL_KEYS = Arrays.asList("action", "id", "wall", "at", "at_distance", "force");
  private static final List<String> REMOVE_WALL_PART_KEYS = Arrays.asList("action", "id", "wall", "from", "to",
      "from_distance", "to_distance", "force", "under", "door", "margin", "height");
  private static final List<String> JOIN_WALLS_KEYS = Arrays.asList("action", "id", "wall", "end", "to", "to_end", "move");

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;

  AssistantWallSplitCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("split_wall".equals(action)) {
        splitWall(command, tally, notes);
      } else if ("remove_wall_part".equals(action) || "open_wall".equals(action)) {
        removeWallPart(command, tally, notes);
      } else if ("join_walls".equals(action) || "join_wall".equals(action)) {
        joinWalls(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Ignored " + action + ": " + ex.getMessage());
    }
    return true;
  }

  static String getReference() {
    return "  {\"action\":\"split_wall\",\"id\":\"W1\",\"at\":[x,y]}  (cuts a wall in two at the point of it the closest to x, y; "
        + "\"at\":[[x,y],[x,y]] cuts it at several points, \"at_distance\":N or [N,N] at distances in cm from its start. Each part "
        + "keeps the thickness, the colors, the textures, the finishes, the baseboards and the properties of the wall, the height "
        + "of a sloped top and the arc of a round wall being shared between them. The first part keeps the id and the wall joined "
        + "at the start, the last one the wall joined at the end, and the parts are joined to each other. A door or a window over "
        + "a cut is reported and the wall isn't cut, unless \"force\":true. The answer gives the ids and the ends of the parts)\n"
        + "  {\"action\":\"remove_wall_part\",\"id\":\"W1\",\"from\":[x,y],\"to\":[x,y]}  (opens a wall between two points of it, "
        + "for a garage door, a passage or a wall that crosses an opening of another level: the parts left keep everything of the "
        + "wall and their joins. \"from_distance\" and \"to_distance\" in cm from its start too. A door or a window in the part "
        + "removed is reported and nothing is removed, unless \"force\":true. \"under\":\"F28\" in place of the points opens "
        + "the wall over the width of that door, window or piece, which may be on another level, as a foundation wall that "
        + "runs across a garage door; \"margin\":N widens the opening on both sides. \"height\":N opens it up to N cm only: "
        + "the wall above is kept as a header, a piece as add_header builds, with the thickness and the color of the wall)\n"
        + "  {\"action\":\"join_walls\",\"wall\":\"W1\",\"end\":\"start|end\",\"to\":\"W2\",\"to_end\":\"start|end\"}  (joins an end of "
        + "a wall to another wall, so their sides meet in a clean corner: without \"to_end\", the end of W2 less than 20 cm away, "
        + "or W2 itself where W1 ends against its side. The end of W1 moves to the end of W2, unless \"move\":false. "
        + "modify_wall drops by itself the join of an end it moves away from the wall it was joined to)\n";
  }

  private Wall getWall(AssistantCommand command, String key) throws IOException {
    String id = command.getString(key);
    Object item = id != null ? HomeItemIds.find(this.home, id) : null;
    if (!(item instanceof Wall) || !this.home.getWalls().contains(item)) {
      throw new IOException("\"" + key + "\" is the id of a wall" + (id != null ? " (no wall " + id + ")" : ""));
    }
    return (Wall)item;
  }

  private static String format(double value) {
    return HomeDefects.format(Math.round(value * 100) / 100.);
  }

  // ---- Geometry ----

  /**
   * Returns the signed angle a round wall turns by from its start to its end, or 0 for a straight wall.
   */
  private static double getSweep(Wall wall) {
    if (wall.getArcExtent() == null || wall.getArcExtent().floatValue() == 0) {
      return 0;
    }
    double startAngle = Math.atan2(wall.getYStart() - wall.getYArcCircleCenter(), wall.getXStart() - wall.getXArcCircleCenter());
    double endAngle = Math.atan2(wall.getYEnd() - wall.getYArcCircleCenter(), wall.getXEnd() - wall.getXArcCircleCenter());
    double extent = Math.abs(wall.getArcExtent().doubleValue());
    double sweep = endAngle - startAngle;
    double best = sweep;
    for (double candidate : new double [] {sweep - 2 * Math.PI, sweep, sweep + 2 * Math.PI}) {
      if (Math.abs(Math.abs(candidate) - extent) < Math.abs(Math.abs(best) - extent)) {
        best = candidate;
      }
    }
    return best;
  }

  /**
   * Returns the point of the middle line of a wall at a part of its length between 0 and 1.
   */
  static float [] getPoint(Wall wall, double t) {
    double sweep = getSweep(wall);
    if (sweep == 0) {
      return new float [] {(float)(wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t),
                           (float)(wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t)};
    }
    double centerX = wall.getXArcCircleCenter();
    double centerY = wall.getYArcCircleCenter();
    double radius = Math.hypot(wall.getXStart() - centerX, wall.getYStart() - centerY);
    double angle = Math.atan2(wall.getYStart() - centerY, wall.getXStart() - centerX) + sweep * t;
    return new float [] {(float)(centerX + radius * Math.cos(angle)), (float)(centerY + radius * Math.sin(angle))};
  }

  /**
   * Returns the part of the length of a wall, between 0 and 1, where its middle line is the closest to a point.
   */
  static double getPlace(Wall wall, double x, double y) {
    double sweep = getSweep(wall);
    if (sweep == 0) {
      double dx = wall.getXEnd() - wall.getXStart();
      double dy = wall.getYEnd() - wall.getYStart();
      double length = dx * dx + dy * dy;
      return length == 0 ? 0 : Math.max(0, Math.min(1, ((x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy) / length));
    }
    double centerX = wall.getXArcCircleCenter();
    double centerY = wall.getYArcCircleCenter();
    double angle = Math.atan2(y - centerY, x - centerX)
        - Math.atan2(wall.getYStart() - centerY, wall.getXStart() - centerX);
    // The turn in the direction of the wall
    double best = Double.NaN;
    for (double candidate : new double [] {angle - 2 * Math.PI, angle, angle + 2 * Math.PI}) {
      double t = candidate / sweep;
      if (t >= -0.25 && t <= 1.25 && (Double.isNaN(best) || Math.abs(t - 0.5) < Math.abs(best - 0.5))) {
        best = t;
      }
    }
    return Double.isNaN(best) ? 0 : Math.max(0, Math.min(1, best));
  }

  private static double getDistance(Wall wall, double x, double y) {
    float [] point = getPoint(wall, getPlace(wall, x, y));
    return Math.hypot(point [0] - x, point [1] - y);
  }

  /**
   * Returns the places of a wall that a command gives with points or with distances from its start.
   */
  private List<Double> getPlaces(AssistantCommand command, Wall wall, String pointsKey, String distanceKey) throws IOException {
    List<Double> places = new ArrayList<Double>();
    double length = wall.getLength();
    Object points = command.getParameters().get(pointsKey);
    if (points instanceof List) {
      List<?> list = (List<?>)points;
      List<List<?>> pairs = new ArrayList<List<?>>();
      if (list.size() == 2 && list.get(0) instanceof Number && list.get(1) instanceof Number) {
        pairs.add(list);
      } else {
        for (Object pair : list) {
          if (!(pair instanceof List) || ((List<?>)pair).size() != 2 || !(((List<?>)pair).get(0) instanceof Number)
              || !(((List<?>)pair).get(1) instanceof Number)) {
            throw new IOException("\"" + pointsKey + "\" is a point [x,y] or a list of points");
          }
          pairs.add((List<?>)pair);
        }
      }
      for (List<?> pair : pairs) {
        double x = ((Number)pair.get(0)).doubleValue();
        double y = ((Number)pair.get(1)).doubleValue();
        if (!AssistantCommandExecutor.coordinateSane(x) || !AssistantCommandExecutor.coordinateSane(y)) {
          throw new IOException("out-of-range point");
        }
        double distance = getDistance(wall, x, y);
        if (distance > Math.max(50, wall.getThickness())) {
          throw new IOException("the point (" + format(x) + ", " + format(y) + ") is " + format(distance) + " cm from the wall "
              + this.executor.getId(wall) + ", which goes from (" + format(wall.getXStart()) + ", " + format(wall.getYStart())
              + ") to (" + format(wall.getXEnd()) + ", " + format(wall.getYEnd()) + ")");
        }
        places.add(Double.valueOf(getPlace(wall, x, y)));
      }
    } else if (points != null) {
      throw new IOException("\"" + pointsKey + "\" is a point [x,y] or a list of points");
    }
    Object distances = command.getParameters().get(distanceKey);
    if (distances instanceof Number) {
      distances = Collections.singletonList(distances);
    }
    if (distances instanceof List) {
      for (Object distance : (List<?>)distances) {
        if (!(distance instanceof Number) || ((Number)distance).doubleValue() < 0 || ((Number)distance).doubleValue() > length) {
          throw new IOException("\"" + distanceKey + "\" is a distance from the start of the wall, from 0 to its length of "
              + format(length) + " cm");
        }
        places.add(Double.valueOf(length == 0 ? 0 : ((Number)distance).doubleValue() / length));
      }
    } else if (distances != null) {
      throw new IOException("\"" + distanceKey + "\" is a distance in cm, or a list of distances");
    }
    return places;
  }

  private float getHeight(Wall wall, double t) {
    return HomeDefects.getWallHeight(this.home, wall, (float)t);
  }

  /**
   * Returns the doors and the windows of the level of a wall that stand in it between two places
   * of its length, each with the places where it starts and ends.
   */
  private List<Object []> getDoors(Wall wall, double from, double to) {
    List<Object []> doors = new ArrayList<Object []>();
    double length = wall.getLength();
    for (HomePieceOfFurniture piece : HomeFurnitureStates.getAllFurniture(this.home.getFurniture())) {
      if (piece.isDoorOrWindow() && piece.getLevel() == wall.getLevel() && length > 0
          && getDistance(wall, piece.getX(), piece.getY()) <= wall.getThickness() / 2 + 2) {
        double middle = getPlace(wall, piece.getX(), piece.getY());
        double half = piece.getWidth() / 2 / length;
        if (middle + half > from + 0.5 / length && middle - half < to - 0.5 / length) {
          doors.add(new Object [] {piece, Double.valueOf(middle - half), Double.valueOf(middle + half)});
        }
      }
    }
    return doors;
  }

  private String describeDoors(List<Object []> doors) {
    StringBuilder text = new StringBuilder();
    for (Object [] door : doors) {
      HomePieceOfFurniture piece = (HomePieceOfFurniture)door [0];
      text.append(text.length() > 0 ? ", " : "").append(this.executor.getId(piece)).append(" \"").append(piece.getName()).append('"');
    }
    return text.toString();
  }

  private String describeEnds(Wall wall) {
    return this.executor.getId(wall) + " from (" + format(wall.getXStart()) + ", " + format(wall.getYStart()) + ") to ("
        + format(wall.getXEnd()) + ", " + format(wall.getYEnd()) + ")";
  }

  // ---- Cutting ----

  /**
   * Makes of a wall the parts between the given places of its length, in one undoable change.
   * The wall becomes the first part, and the other parts are new walls. Two parts that follow each
   * other are joined, the first part keeps the wall joined at the start of the wall, and the last
   * part gets the one joined at its end.
   * @param parts the places {from, to} of each part kept, in the order of the wall
   * @return the parts
   */
  private List<Wall> cut(final Wall wall, final List<double []> parts) {
    final List<Wall> walls = new ArrayList<Wall>();
    walls.add(wall);
    List<Wall> newWalls = new ArrayList<Wall>();
    for (int i = 1; i < parts.size(); i++) {
      // A wall of its own: a clone would share the identifier of the wall
      Wall part = (Wall)wall.duplicate();
      part.setProperty(HomeItemIds.ID_PROPERTY, null);
      walls.add(part);
      newWalls.add(part);
    }
    // What each part is, from the wall as it is now
    final double sweep = wall.getArcExtent() != null ? wall.getArcExtent().doubleValue() : 0;
    final double wallLength = wall.getLength();
    final float [][] starts = new float [parts.size()][];
    final float [][] ends = new float [parts.size()][];
    final float [] heights = new float [parts.size()];
    final Float [] heightsAtEnd = new Float [parts.size()];
    boolean sloped = wall.getHeightAtEnd() != null && wall.getHeight() != null
        && wall.getHeightAtEnd().floatValue() != wall.getHeight().floatValue();
    for (int i = 0; i < parts.size(); i++) {
      starts [i] = getPoint(wall, parts.get(i) [0]);
      ends [i] = getPoint(wall, parts.get(i) [1]);
      heights [i] = getHeight(wall, parts.get(i) [0]);
      heightsAtEnd [i] = sloped ? Float.valueOf(getHeight(wall, parts.get(i) [1])) : null;
    }
    starts [0] = new float [] {wall.getXStart(), wall.getYStart()};
    if (parts.get(parts.size() - 1) [1] >= 1) {
      ends [parts.size() - 1] = new float [] {wall.getXEnd(), wall.getYEnd()};
    }
    final boolean heightGiven = wall.getHeight() != null;
    final String [] bands = {wall.getProperty(WallFinishBands.LEFT_SIDE_PROPERTY),
        wall.getProperty(WallFinishBands.RIGHT_SIDE_PROPERTY)};
    final Wall wallAtEnd = wall.getWallAtEnd();
    final float [] oldEnd = {wall.getXEnd(), wall.getYEnd()};
    final boolean endKept = parts.get(parts.size() - 1) [1] >= 1;
    // The walls joined to the wall at a point that another part gets
    final List<Wall> others = new ArrayList<Wall>();
    // Their ends joined to the wall, as changing a join of the wall undoes the join back to it
    final List<boolean []> othersEnds = new ArrayList<boolean []>();
    for (Wall other : this.home.getWalls()) {
      if (other != wall && (other.getWallAtStart() == wall || other.getWallAtEnd() == wall)) {
        others.add(other);
        othersEnds.add(new boolean [] {other.getWallAtStart() == wall, other.getWallAtEnd() == wall});
      }
    }
    if (!newWalls.isEmpty()) {
      this.executor.beginTurnUpdate();
      // Added to the level of the wall, which is the selected one for a moment
      Level selectedLevel = this.home.getSelectedLevel();
      boolean otherLevel = wall.getLevel() != null && wall.getLevel() != selectedLevel;
      List<Selectable> selectedItems = this.home.getSelectedItems();
      if (otherLevel) {
        this.home.setSelectedLevel(wall.getLevel());
      }
      try {
        this.homeController.getPlanController().addWalls(newWalls);
      } finally {
        if (otherLevel) {
          this.home.setSelectedLevel(selectedLevel);
        }
        this.home.setSelectedItems(selectedItems);
      }
    }
    List<Selectable> modified = new ArrayList<Selectable>(walls);
    modified.addAll(others);
    this.executor.postModification(modified, new Runnable() {
        public void run() {
          for (int i = 0; i < walls.size(); i++) {
            Wall part = walls.get(i);
            if (part != wall) {
              part.setXStart(starts [i][0]);
              part.setYStart(starts [i][1]);
            }
            part.setXEnd(ends [i][0]);
            part.setYEnd(ends [i][1]);
            if (heightGiven || heightsAtEnd [i] != null) {
              part.setHeight(Float.valueOf(heights [i]));
            }
            part.setHeightAtEnd(heightsAtEnd [i] != null && heightsAtEnd [i].floatValue() != heights [i] ? heightsAtEnd [i] : null);
            if (sweep != 0) {
              // A part of the arc of the wall, around the same center
              part.setArcExtent(Float.valueOf((float)(sweep * (parts.get(i) [1] - parts.get(i) [0]))));
            }
            // A band of finish whose top slopes keeps its line
            WallFinishBands.setPartBands(part, bands, parts.get(i) [0], parts.get(i) [1]);
          }
          wall.setWallAtEnd(null);
          for (int i = 0; i + 1 < walls.size(); i++) {
            if (Math.abs(parts.get(i) [1] - parts.get(i + 1) [0]) < 1E-9) {
              walls.get(i).setWallAtEnd(walls.get(i + 1));
              walls.get(i + 1).setWallAtStart(walls.get(i));
            }
          }
          Wall last = walls.get(walls.size() - 1);
          if (endKept) {
            last.setWallAtEnd(wallAtEnd);
          }
          for (int index = 0; index < others.size(); index++) {
            Wall other = others.get(index);
            for (int end = 0; end < 2; end++) {
              if (othersEnds.get(index) [end]) {
                // The part the closest to that end of the other wall
                float x = end == 0 ? other.getXStart() : other.getXEnd();
                float y = end == 0 ? other.getYStart() : other.getYEnd();
                Wall closest = null;
                double closestDistance = Double.MAX_VALUE;
                for (Wall part : walls) {
                  double distance = getDistance(part, x, y);
                  if (distance < closestDistance - 0.01) {
                    closestDistance = distance;
                    closest = part;
                  }
                }
                // What stood at the old end of the wall goes with the part that has it now, or with none
                boolean atOldEnd = Math.hypot(x - oldEnd [0], y - oldEnd [1]) <= HomeDiagnostics.WALL_GAP_TOLERANCE;
                if (atOldEnd && !endKept) {
                  closest = null;
                } else if (closestDistance > HomeDiagnostics.WALL_GAP_TOLERANCE) {
                  closest = null;
                }
                if (end == 0) {
                  other.setWallAtStart(closest);
                } else {
                  other.setWallAtEnd(closest);
                }
              }
            }
          }
        }
      });
    // The studs stored with the wall stay where they are: each part gets the ones it has now
    HomeWallStuds.Layout studs = sweep == 0 ? HomeWallStuds.getLayout(wall) : null;
    if (studs != null) {
      final String [] oldStuds = new String [walls.size()];
      final String [] newStuds = new String [walls.size()];
      for (int i = 0; i < walls.size(); i++) {
        oldStuds [i] = walls.get(i).getProperty(HomeWallStuds.STUDS_PROPERTY);
        newStuds [i] = HomeWallStuds.getPartLayout(studs, wallLength, parts.get(i) [0] * wallLength, parts.get(i) [1] * wallLength).toJson();
        walls.get(i).setProperty(HomeWallStuds.STUDS_PROPERTY, newStuds [i]);
      }
      this.executor.beginTurnUpdate();
      this.homeController.getUndoableEditSupport().postEdit(new javax.swing.undo.AbstractUndoableEdit() {
          @Override
          public void undo() {
            super.undo();
            for (int i = 0; i < walls.size(); i++) {
              walls.get(i).setProperty(HomeWallStuds.STUDS_PROPERTY, oldStuds [i]);
            }
          }

          @Override
          public void redo() {
            super.redo();
            for (int i = 0; i < walls.size(); i++) {
              walls.get(i).setProperty(HomeWallStuds.STUDS_PROPERTY, newStuds [i]);
            }
          }
        });
    }
    HomeItemIds.ensureIds(this.home);
    return walls;
  }

  /**
   * Tells the openings without door of a wall which part of it they are in now.
   */
  private void updateOpenings(String wallId, double length, List<Wall> walls, List<double []> parts) {
    for (HomePieceOfFurniture piece : HomeFurnitureStates.getAllFurniture(this.home.getFurniture())) {
      String property = piece.getProperty(AssistantWallFinishCommands.OPENING_PROPERTY);
      if (property == null) {
        continue;
      }
      try {
        Object parsed = JSONParser.parse(property);
        if (parsed instanceof Map && wallId.equals(String.valueOf(((Map<?, ?>)parsed).get("wall")))
            && ((Map<?, ?>)parsed).get("from") instanceof Number && ((Map<?, ?>)parsed).get("to") instanceof Number) {
          double from = ((Number)((Map<?, ?>)parsed).get("from")).doubleValue();
          double to = ((Number)((Map<?, ?>)parsed).get("to")).doubleValue();
          double middle = (from + to) / 2 / Math.max(1, length);
          for (int i = 0; i < parts.size(); i++) {
            if (middle >= parts.get(i) [0] && middle <= parts.get(i) [1]) {
              Map<String, Object> spec = new LinkedHashMap<String, Object>();
              for (Map.Entry<?, ?> entry : ((Map<?, ?>)parsed).entrySet()) {
                spec.put(String.valueOf(entry.getKey()), entry.getValue());
              }
              spec.put("wall", this.executor.getId(walls.get(i)));
              spec.put("from", Double.valueOf(Math.max(0, from - parts.get(i) [0] * length)));
              spec.put("to", Double.valueOf(to - parts.get(i) [0] * length));
              piece.setProperty(AssistantWallFinishCommands.OPENING_PROPERTY, AssistantShapeCommands.toJson(spec));
              break;
            }
          }
        }
      } catch (RuntimeException ex) {
        // An opening whose description isn't read stays as it is
      }
    }
  }

  private void splitWall(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Wall wall = getWall(command, command.has("id") ? "id" : "wall");
    List<Double> places = getPlaces(command, wall, "at", "at_distance");
    if (places.isEmpty()) {
      throw new IOException("give where to cut the wall with \"at\":[x,y] or \"at_distance\":N from its start");
    }
    double length = wall.getLength();
    Collections.sort(places);
    List<Double> cuts = new ArrayList<Double>();
    for (Double place : places) {
      double distance = place.doubleValue() * length;
      if (distance < MIN_PART_LENGTH || distance > length - MIN_PART_LENGTH) {
        throw new IOException("a cut " + format(distance) + " cm from the start of the wall " + this.executor.getId(wall)
            + ", " + format(length) + " cm long, is at one of its ends");
      } else if (!cuts.isEmpty() && (place.doubleValue() - cuts.get(cuts.size() - 1).doubleValue()) * length < MIN_PART_LENGTH) {
        continue;
      }
      cuts.add(place);
    }
    // Doors and windows over a cut
    List<Object []> crossed = new ArrayList<Object []>();
    for (Double cut : cuts) {
      for (Object [] door : getDoors(wall, cut.doubleValue(), cut.doubleValue())) {
        boolean known = false;
        for (Object [] other : crossed) {
          known |= other [0] == door [0];
        }
        if (!known) {
          crossed.add(door);
        }
      }
    }
    if (!crossed.isEmpty() && !command.getBoolean("force", false)) {
      throw new IOException("a cut of the wall " + this.executor.getId(wall) + " would pass under " + describeDoors(crossed)
          + ", which would then stand in two walls: cut beside it, or give \"force\":true");
    }
    List<double []> parts = new ArrayList<double []>();
    double from = 0;
    for (Double cut : cuts) {
      parts.add(new double [] {from, cut.doubleValue()});
      from = cut.doubleValue();
    }
    parts.add(new double [] {from, 1});
    String id = this.executor.getId(wall);
    StringBuilder cutPoints = new StringBuilder();
    for (Double cut : cuts) {
      float [] point = getPoint(wall, cut.doubleValue());
      cutPoints.append(cutPoints.length() > 0 ? ", " : "").append("(").append(format(point [0])).append(", ")
          .append(format(point [1])).append(")");
    }
    List<Wall> walls = cut(wall, parts);
    updateOpenings(id, length, walls, parts);
    tally [3] += walls.size() - 1;
    tally [4]++;
    StringBuilder text = new StringBuilder();
    for (Wall part : walls) {
      text.append(text.length() > 0 ? ", " : "").append(describeEnds(part));
    }
    notes.add(id + " split at " + cutPoints + ": " + text + ". The parts are joined to each other and keep the finishes of "
        + "the wall" + (crossed.isEmpty() ? "" : ". " + describeDoors(crossed) + " stands over a cut"));
    this.executor.warnUnknownKeys(command, SPLIT_WALL_KEYS);
  }

  private void removeWallPart(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Wall wall = getWall(command, command.has("id") ? "id" : "wall");
    // The door or the window that the wall is opened under: its width along the wall
    String doorId = command.getString("under") != null ? command.getString("under") : command.getString("door");
    HomePieceOfFurniture opening = null;
    List<Double> fromPlaces;
    List<Double> toPlaces;
    if (doorId != null) {
      Object item = HomeItemIds.find(this.home, doorId);
      if (!(item instanceof HomePieceOfFurniture)) {
        throw new IOException("\"under\" is the id of the door, the window or the piece the wall is opened under (no piece "
            + doorId + ")");
      } else if (command.has("from") || command.has("to") || command.has("from_distance") || command.has("to_distance")) {
        throw new IOException("give \"under\" or the ends of the part to remove, not both");
      }
      opening = (HomePieceOfFurniture)item;
      double margin = command.getDouble("margin", 0);
      if (!(Math.abs(margin) <= 200)) {
        throw new IOException("\"margin\" is between -200 and 200 cm");
      }
      double distance = getDistance(wall, opening.getX(), opening.getY());
      if (distance > wall.getThickness() / 2 + opening.getDepth() / 2 + 10) {
        throw new IOException(this.executor.getId(opening) + " \"" + opening.getName() + "\" is " + format(distance)
            + " cm from the middle line of " + this.executor.getId(wall) + ": it doesn't stand over that wall");
      }
      double half = opening.getWidth() / 2 + margin;
      double cos = Math.cos(opening.getAngle());
      double sin = Math.sin(opening.getAngle());
      fromPlaces = Arrays.asList(Double.valueOf(getPlace(wall, opening.getX() - half * cos, opening.getY() - half * sin)));
      toPlaces = Arrays.asList(Double.valueOf(getPlace(wall, opening.getX() + half * cos, opening.getY() + half * sin)));
    } else {
      fromPlaces = getPlaces(command, wall, "from", "from_distance");
      toPlaces = getPlaces(command, wall, "to", "to_distance");
    }
    if (fromPlaces.size() != 1 || toPlaces.size() != 1) {
      throw new IOException("give the part to remove with \"from\":[x,y] and \"to\":[x,y], or \"from_distance\" and "
          + "\"to_distance\" in cm from the start of the wall, or \"under\":\"F#\" for the width of a door");
    }
    double length = wall.getLength();
    double from = Math.min(fromPlaces.get(0).doubleValue(), toPlaces.get(0).doubleValue());
    double to = Math.max(fromPlaces.get(0).doubleValue(), toPlaces.get(0).doubleValue());
    if ((to - from) * length < MIN_PART_LENGTH) {
      throw new IOException("the part to remove is less than " + format(MIN_PART_LENGTH) + " cm long");
    }
    boolean startRemoved = from * length < MIN_PART_LENGTH;
    boolean endRemoved = (1 - to) * length < MIN_PART_LENGTH;
    if (startRemoved && endRemoved) {
      throw new IOException("this would remove the whole wall " + this.executor.getId(wall) + ": the delete command does it");
    }
    List<Object []> doors = getDoors(wall, from, to);
    for (java.util.Iterator<Object []> it = doors.iterator(); it.hasNext(); ) {
      // The wall is opened for that door
      if (it.next() [0] == opening) {
        it.remove();
      }
    }
    if (!doors.isEmpty() && !command.getBoolean("force", false)) {
      throw new IOException(describeDoors(doors) + (doors.size() == 1 ? " stands" : " stand") + " in the part of the wall "
          + this.executor.getId(wall) + " to remove: move or delete " + (doors.size() == 1 ? "it" : "them")
          + " first, or give \"force\":true");
    }
    String id = this.executor.getId(wall);
    float [] fromPoint = getPoint(wall, from);
    float [] toPoint = getPoint(wall, to);
    // The part of the wall kept over the opening, as a header
    double openingHeight = command.getDouble("height", Double.NaN);
    float wallHeight = Math.min(getHeight(wall, from), getHeight(wall, to));
    Map<String, Object> header = null;
    if (!Double.isNaN(openingHeight)) {
      if (!(openingHeight >= 10) || openingHeight > wallHeight - 2) {
        throw new IOException("\"height\" is the height of the opening in cm, under the " + format(wallHeight)
            + " cm of the wall there: the wall above it is kept as a header");
      } else if (getSweep(wall) != 0) {
        throw new IOException("\"height\" leaves a straight header: this wall is round");
      }
      header = new java.util.LinkedHashMap<String, Object>();
      header.put("action", "add_header");
      header.put("points", Arrays.asList(Arrays.asList(Double.valueOf(fromPoint [0]), Double.valueOf(fromPoint [1])),
          Arrays.asList(Double.valueOf(toPoint [0]), Double.valueOf(toPoint [1]))));
      header.put("bottom", Double.valueOf(openingHeight));
      header.put("top", Double.valueOf(wallHeight));
      header.put("thickness", Double.valueOf(wall.getThickness()));
      header.put("to_walls", Boolean.FALSE);
      header.put("force", Boolean.TRUE);
      Integer color = wall.getLeftSideColor() != null ? wall.getLeftSideColor() : wall.getRightSideColor();
      if (color != null) {
        header.put("color", String.format("#%06X", color.intValue() & 0xFFFFFF));
      }
      if (wall.getLevel() != null) {
        header.put("level", wall.getLevel().getName());
      }
    }
    List<Wall> walls;
    List<double []> parts = new ArrayList<double []>();
    if (startRemoved) {
      // The wall starts farther: its start moves, and what was joined there isn't anymore
      final Wall shortened = wall;
      final float [] start = toPoint;
      final float height = getHeight(wall, to);
      final double sweep = wall.getArcExtent() != null ? wall.getArcExtent().doubleValue() * (1 - to) : 0;
      final boolean sloped = wall.getHeightAtEnd() != null;
      List<Selectable> modified = new ArrayList<Selectable>();
      modified.add(wall);
      final List<Wall> others = new ArrayList<Wall>();
      final List<boolean []> othersEnds = new ArrayList<boolean []>();
      for (Wall other : this.home.getWalls()) {
        if (other != wall && (other.getWallAtStart() == wall || other.getWallAtEnd() == wall)) {
          others.add(other);
          othersEnds.add(new boolean [] {other.getWallAtStart() == wall, other.getWallAtEnd() == wall});
          modified.add(other);
        }
      }
      final float [] oldStart = {wall.getXStart(), wall.getYStart()};
      final Wall wallAtEnd = wall.getWallAtEnd();
      this.executor.postModification(modified, new Runnable() {
          public void run() {
            shortened.setXStart(start [0]);
            shortened.setYStart(start [1]);
            if (sloped) {
              shortened.setHeight(Float.valueOf(height));
            }
            if (sweep != 0) {
              shortened.setArcExtent(Float.valueOf((float)sweep));
            }
            shortened.setWallAtStart(null);
            // The walls joined at its other end stay joined to it
            shortened.setWallAtEnd(wallAtEnd);
            for (int index = 0; index < others.size(); index++) {
              Wall other = others.get(index);
              if (othersEnds.get(index) [0]) {
                other.setWallAtStart(Math.hypot(other.getXStart() - oldStart [0], other.getYStart() - oldStart [1])
                    <= HomeDiagnostics.WALL_GAP_TOLERANCE ? null : shortened);
              }
              if (othersEnds.get(index) [1]) {
                other.setWallAtEnd(Math.hypot(other.getXEnd() - oldStart [0], other.getYEnd() - oldStart [1])
                    <= HomeDiagnostics.WALL_GAP_TOLERANCE ? null : shortened);
              }
            }
          }
        });
      walls = new ArrayList<Wall>(Arrays.asList(wall));
      parts.add(new double [] {to, 1});
    } else {
      parts.add(new double [] {0, from});
      if (!endRemoved) {
        parts.add(new double [] {to, 1});
      }
      walls = cut(wall, parts);
    }
    updateOpenings(id, length, walls, parts);
    tally [3] += walls.size() - 1;
    tally [4]++;
    StringBuilder text = new StringBuilder();
    for (Wall part : walls) {
      text.append(text.length() > 0 ? " and " : "").append(describeEnds(part));
    }
    if (header != null) {
      this.executor.applySubCommand(new AssistantCommand("add_header", header), tally, notes);
    }
    notes.add("Opened " + id + " over " + format((to - from) * length) + " cm, from (" + format(fromPoint [0]) + ", "
        + format(fromPoint [1]) + ") to (" + format(toPoint [0]) + ", " + format(toPoint [1]) + "): it leaves " + text
        + (opening != null ? ", the width of " + this.executor.getId(opening) + " \"" + opening.getName() + "\"" : "")
        + (doors.isEmpty() ? "" : ". " + describeDoors(doors) + (doors.size() == 1 ? " stands" : " stand") + " where the wall was"));
    this.executor.warnUnknownKeys(command, REMOVE_WALL_PART_KEYS);
  }

  // ---- Joins ----

  private static int getEnd(String text, String key) throws IOException {
    if (text == null) {
      return -1;
    } else if ("start".equalsIgnoreCase(text.trim())) {
      return 0;
    } else if ("end".equalsIgnoreCase(text.trim())) {
      return 1;
    } else {
      throw new IOException("\"" + key + "\" is start or end");
    }
  }

  private void joinWalls(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    final Wall wall = getWall(command, command.has("wall") ? "wall" : "id");
    final Wall other = getWall(command, "to");
    if (wall == other) {
      throw new IOException("a wall isn't joined to itself");
    } else if (wall.getLevel() != other.getLevel()) {
      throw new IOException(this.executor.getId(wall) + " and " + this.executor.getId(other) + " aren't on the same level");
    }
    int end = getEnd(command.getString("end"), "end");
    int otherEnd = getEnd(command.getString("to_end"), "to_end");
    // The ends the closest to each other
    double bestDistance = Double.MAX_VALUE;
    int bestEnd = end;
    int bestOtherEnd = otherEnd;
    for (int i = 0; i < 2; i++) {
      for (int j = 0; j < 2; j++) {
        if ((end < 0 || end == i) && (otherEnd < 0 || otherEnd == j)) {
          double distance = Math.hypot((i == 0 ? wall.getXStart() : wall.getXEnd()) - (j == 0 ? other.getXStart() : other.getXEnd()),
              (i == 0 ? wall.getYStart() : wall.getYEnd()) - (j == 0 ? other.getYStart() : other.getYEnd()));
          if (distance < bestDistance) {
            bestDistance = distance;
            bestEnd = i;
            bestOtherEnd = j;
          }
        }
      }
    }
    final int joinedEnd = bestEnd;
    float x = joinedEnd == 0 ? wall.getXStart() : wall.getXEnd();
    float y = joinedEnd == 0 ? wall.getYStart() : wall.getYEnd();
    final boolean endToEnd = otherEnd >= 0 || bestDistance <= HomeDiagnostics.WALL_GAP_TOLERANCE;
    final int joinedOtherEnd = bestOtherEnd;
    if (!endToEnd && getDistance(other, x, y) > other.getThickness() / 2 + HomeDiagnostics.WALL_GAP_TOLERANCE) {
      throw new IOException("the " + (joinedEnd == 0 ? "start" : "end") + " of " + this.executor.getId(wall) + " at ("
          + format(x) + ", " + format(y) + ") is " + format(getDistance(other, x, y)) + " cm from " + this.executor.getId(other)
          + ": move it there first, or give \"to_end\" to join it to an end of that wall");
    }
    final boolean move = !"false".equalsIgnoreCase(String.valueOf(command.getParameters().get("move"))) && endToEnd;
    final float targetX = joinedOtherEnd == 0 ? other.getXStart() : other.getXEnd();
    final float targetY = joinedOtherEnd == 0 ? other.getYStart() : other.getYEnd();
    final double moved = endToEnd ? Math.hypot(targetX - x, targetY - y) : 0;
    // The walls that lose the join they had at these ends
    final Wall oldWall = joinedEnd == 0 ? wall.getWallAtStart() : wall.getWallAtEnd();
    final Wall oldOther = endToEnd ? (joinedOtherEnd == 0 ? other.getWallAtStart() : other.getWallAtEnd()) : null;
    List<Selectable> modified = new ArrayList<Selectable>(Arrays.asList(wall, other));
    for (Wall old : new Wall [] {oldWall, oldOther}) {
      if (old != null && !modified.contains(old)) {
        modified.add(old);
      }
    }
    this.executor.postModification(modified, new Runnable() {
        public void run() {
          if (oldWall != null && oldWall != other) {
            unjoin(oldWall, wall);
          }
          if (oldOther != null && oldOther != wall) {
            unjoin(oldOther, other);
          }
          if (joinedEnd == 0) {
            if (move) {
              wall.setXStart(targetX);
              wall.setYStart(targetY);
            }
            wall.setWallAtStart(other);
          } else {
            if (move) {
              wall.setXEnd(targetX);
              wall.setYEnd(targetY);
            }
            wall.setWallAtEnd(other);
          }
          if (endToEnd) {
            if (joinedOtherEnd == 0) {
              other.setWallAtStart(wall);
            } else {
              other.setWallAtEnd(wall);
            }
          }
          // Set again, in case undoing an old join undid this one
          if (joinedEnd == 0) {
            wall.setWallAtStart(other);
          } else {
            wall.setWallAtEnd(other);
          }
        }
      });
    tally [4]++;
    notes.add("Joined the " + (joinedEnd == 0 ? "start" : "end") + " of " + this.executor.getId(wall) + " to "
        + (endToEnd ? "the " + (joinedOtherEnd == 0 ? "start" : "end") + " of " : "the side of ") + this.executor.getId(other)
        + (move && moved > 0.005 ? ", moved by " + format(moved) + " cm to (" + format(targetX) + ", " + format(targetY) + ")" : "")
        + (endToEnd && !move && moved > STALE_JOIN_DISTANCE ? ", " + format(moved) + " cm away: the corner is drawn where their sides meet" : "")
        + (oldWall != null && oldWall != other ? ". It isn't joined to " + this.executor.getId(oldWall) + " anymore" : ""));
    this.executor.warnUnknownKeys(command, JOIN_WALLS_KEYS);
  }

  private static void unjoin(Wall wall, Wall other) {
    if (wall.getWallAtStart() == other) {
      wall.setWallAtStart(null);
    }
    if (wall.getWallAtEnd() == other) {
      wall.setWallAtEnd(null);
    }
  }

  /**
   * Drops the joins of the ends of a wall that aren't at the wall they are joined to anymore,
   * in an undoable change.
   * @return a sentence about the joins dropped, or <code>null</code>
   */
  String dropStaleJoins(final Wall wall) {
    final List<Wall> stale = new ArrayList<Wall>();
    final boolean [] staleEnds = new boolean [2];
    for (int end = 0; end < 2; end++) {
      Wall joined = end == 0 ? wall.getWallAtStart() : wall.getWallAtEnd();
      if (joined != null) {
        float x = end == 0 ? wall.getXStart() : wall.getXEnd();
        float y = end == 0 ? wall.getYStart() : wall.getYEnd();
        double distance = Math.min(getDistance(joined, x, y) - joined.getThickness() / 2,
            Math.min(Math.hypot(x - joined.getXStart(), y - joined.getYStart()), Math.hypot(x - joined.getXEnd(), y - joined.getYEnd())));
        if (distance > STALE_JOIN_DISTANCE) {
          staleEnds [end] = true;
          if (!stale.contains(joined)) {
            stale.add(joined);
          }
        }
      }
    }
    if (stale.isEmpty()) {
      return null;
    }
    List<Selectable> modified = new ArrayList<Selectable>(stale);
    modified.add(wall);
    StringBuilder text = new StringBuilder();
    for (int end = 0; end < 2; end++) {
      if (staleEnds [end]) {
        text.append(text.length() > 0 ? " and " : "").append("its ").append(end == 0 ? "start" : "end").append(" to ")
            .append(this.executor.getId(end == 0 ? wall.getWallAtStart() : wall.getWallAtEnd()));
      }
    }
    this.executor.postModification(modified, new Runnable() {
        public void run() {
          for (int end = 0; end < 2; end++) {
            if (staleEnds [end]) {
              Wall joined = end == 0 ? wall.getWallAtStart() : wall.getWallAtEnd();
              if (end == 0) {
                wall.setWallAtStart(null);
              } else {
                wall.setWallAtEnd(null);
              }
              // The other wall keeps a join to another end of this wall that is still there
              if (joined.getWallAtStart() == wall
                  && Math.min(Math.hypot(joined.getXStart() - wall.getXStart(), joined.getYStart() - wall.getYStart()),
                      Math.hypot(joined.getXStart() - wall.getXEnd(), joined.getYStart() - wall.getYEnd())) > STALE_JOIN_DISTANCE) {
                joined.setWallAtStart(null);
              }
              if (joined.getWallAtEnd() == wall
                  && Math.min(Math.hypot(joined.getXEnd() - wall.getXStart(), joined.getYEnd() - wall.getYStart()),
                      Math.hypot(joined.getXEnd() - wall.getXEnd(), joined.getYEnd() - wall.getYEnd())) > STALE_JOIN_DISTANCE) {
                joined.setWallAtEnd(null);
              }
            }
          }
        }
      });
    return this.executor.getId(wall) + " isn't joined anymore at " + text + ", which it moved away from (join_walls joins walls)";
  }
}

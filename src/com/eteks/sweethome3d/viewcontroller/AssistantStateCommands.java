/*
 * AssistantStateCommands.java 29 nov. 2026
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
import java.awt.geom.GeneralPath;
import java.awt.geom.PathIterator;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands of the design assistant about the states of furniture and the joints of their models:
 * <code>set_state</code>, <code>add_state</code>, <code>remove_state</code>, <code>rename_state</code>
 * and <code>set_joints</code>. See {@link HomeFurnitureStates}.
 * @author Sweet Home 3D contributors
 */
class AssistantStateCommands {
  /** Property of a piece: the names its user gave to the hinges and the rails of its model, at JSON format. */
  static final String JOINT_NAMES_PROPERTY = "com.eteks.sweethome3d.jointNames";

  private static final List<String> SET_STATE_KEYS = Arrays.asList("action", "id", "ids", "names", "where", "target", "state");
  private static final List<String> ADD_STATE_KEYS = Arrays.asList("action", "id", "name", "state", "model", "path", "hinges", "rails",
      "size", "anchor", "current_name", "switch", "front", "length", "width", "depth", "height", "materials",
      "target_triangles", "triangle_budget", "keep_helpers", "offset", "angle", "pitch", "roll", "elevation", "x", "y", "position",
      "absolute", "from_current");
  private static final List<String> MODIFY_STATE_KEYS = Arrays.asList("action", "id", "name", "state", "anchor", "offset", "angle",
      "pitch", "roll",
      "elevation", "x", "y", "position", "absolute", "reference");
  private static final List<String> REMOVE_STATE_KEYS = Arrays.asList("action", "id", "state", "name");
  private static final List<String> RENAME_STATE_KEYS = Arrays.asList("action", "id", "state", "name", "new_name");
  private static final List<String> SET_JOINTS_KEYS = Arrays.asList("action", "id", "ids", "names", "where", "target", "hinges", "rails",
      "joint_names");

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;

  AssistantStateCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and
   * returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("set_state".equals(action)) {
        setState(command, tally, notes);
      } else if ("add_state".equals(action)) {
        addState(command, tally, notes);
      } else if ("remove_state".equals(action) || "delete_state".equals(action)) {
        removeState(command, tally, notes);
      } else if ("modify_state".equals(action)) {
        modifyState(command, tally, notes);
      } else if ("rename_state".equals(action)) {
        renameState(command, tally, notes);
      } else if ("set_joints".equals(action) || "set_hinges".equals(action)) {
        setJoints(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    } catch (IllegalArgumentException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    }
    return true;
  }

  /**
   * Returns the lines of the reference of commands that describe the commands of this class.
   */
  static String getReference() {
    return "  {\"action\":\"add_state\",\"id\":\"F1\",\"name\":\"reclined\",\"model\":\"/path/recliner-open.glb\",\"anchor\":\"back\"}  "
        + "(gives a piece another shape it can take, without changing the one it shows: a state. \"model\" is a 3D model file "
        + "read as import_furniture reads it, with its options \"front\", \"length\", \"width\", \"depth\", \"height\", \"materials\", "
        + "\"target_triangles\"; \"size\":[width,depth,height] gives its size in cm. Or \"hinges\":{\"1\":90,\"2\":25} and "
        + "\"rails\":{\"1\":30}, a pose of the model the piece has: the angle of its hinges in degrees and the distance of its "
        + "rails in cm, the other joints staying as they are (see set_joints). With neither, the state is a copy of what the piece "
        + "shows; with \"switch\":true too, the piece is then in this new state and the state it was in keeps the shape it had "
        + "when the piece entered it, which keeps under a name a piece posed by hand. \"anchor\":\"back|front|left|right|center\" is the side of the piece that stays in place when the piece takes "
        + "this state: a recliner against a wall grows toward its front with \"back\"; \"back,top\" keeps the top of the piece at "
        + "its height too (\"top\", \"middle\" or \"bottom\", the default), for a piece hung from the ceiling. A state may also put "
        + "the piece elsewhere: \"offset\":{\"right\":N,\"front\":N,\"up\":N} in cm (or left, back, down) from the place of reference "
        + "of the piece, which is its place in its first state, in the directions of the piece itself, and \"angle\":N degrees added "
        + "to its angle, \"pitch\":N and \"roll\":N degrees added to its tilt (a TV that leans down when raised). Such a state is relative: the piece moved, turned or raised in any state is moved the same in the others. "
        + "\"position\":\"absolute\" with \"x\", \"y\", \"angle\", \"elevation\" (by default where the piece is) is a fixed place that "
        + "doesn't follow the piece, as a folding table put away in a closet; \"elevation\":N alone or \"absolute\":[\"elevation\"] "
        + "fixes only the elevation. The anchor applies first, then the offset. \"from_current\":true keeps what the piece shows and "
        + "where it is now as the new state, which it is in then: move a piece by hand, then name where it is, and the state it was "
        + "in is back where the piece entered it. The shape the piece had becomes its first "
        + "state, named \"default\" or \"current_name\". \"switch\":true puts the piece in the new state. The states are saved "
        + "with the home, and a program that doesn't know them shows the piece in the state it was saved in)\n"
        + "  {\"action\":\"set_state\",\"ids\":[\"F1\"],\"state\":\"reclined\"}  "
        + "(puts pieces in one of their states, in one undo step: the id, the name, the tags, the level and the angle of a piece "
        + "don't change, but the angle in a state that turns the piece. The answer gives the new size and the corners of each "
        + "piece, and its elevation when its states move it. A group puts in that state its pieces "
        + "that have it. What was changed in a piece since it entered its state, as its size or its materials, stays in that state)\n"
        + "  {\"action\":\"modify_state\",\"id\":\"F1\",\"state\":\"raised\",\"offset\":{\"up\":71.1}}  "
        + "(changes where a state puts the piece, with the keys \"offset\", \"angle\", \"elevation\", \"x\", \"y\", \"position\", "
        + "\"absolute\" and \"anchor\" of add_state; a piece in this state moves with it. \"reference\":true makes the place of "
        + "this state the place of reference: the other states are told from it and nothing moves)\n"
        + "  {\"action\":\"rename_state\",\"id\":\"F1\",\"state\":\"default\",\"new_name\":\"closed\"}  "
        + "{\"action\":\"remove_state\",\"id\":\"F1\",\"state\":\"reclined\"}  "
        + "(removing the state a piece is in leaves the piece as it is, in the first of its other states; "
        + "a piece left with one state has no states any more)\n"
        + "  {\"action\":\"set_joints\",\"ids\":[\"F1\"],\"hinges\":{\"1\":90,\"seat1_back\":25},\"rails\":{\"1\":30}}  "
        + "(turns the hinges and slides the rails of a model one by one, where open_door turns every hinge by the same angle. "
        + "A hinge is named by its number, hinge_N, or by a name of yours: \"joint_names\":{\"seat1_footrest\":\"hinge_1\","
        + "\"seat1_back\":\"hinge_2\"} gives such names to the joints of a piece, kept with it. The joints left out keep their "
        + "place, 0 puts one back. describe_item lists the joints of a piece with their values. Only the models made with "
        + "hinges or rails have joints: the answer says which don't)\n";
  }

  private static String format(double value) {
    return AssistantStructureCommands.format((float)value);
  }

  private String describe(HomePieceOfFurniture piece) {
    String id = this.executor.getId(piece);
    return (id != null ? id + " " : "") + "\"" + piece.getName() + "\"";
  }

  private List<HomePieceOfFurniture> getPieces(AssistantCommand command) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof HomePieceOfFurniture && !pieces.contains(item)) {
        pieces.add((HomePieceOfFurniture)item);
      }
    }
    return pieces;
  }

  private HomePieceOfFurniture getPiece(AssistantCommand command) throws IOException {
    List<HomePieceOfFurniture> pieces = getPieces(command);
    if (pieces.size() != 1 || pieces.get(0) instanceof HomeFurnitureGroup) {
      throw new IOException("give one piece of furniture with \"id\"");
    }
    return pieces.get(0);
  }

  /**
   * Posts the edit that undoes and redoes what was just done to some pieces.
   */
  private void post(final String name, final List<HomePieceOfFurniture> pieces, final List<Object []> before) {
    final List<Object []> after = new ArrayList<Object []>();
    for (HomePieceOfFurniture piece : pieces) {
      after.add(HomeFurnitureStates.snapshot(piece));
    }
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          for (int i = 0; i < pieces.size(); i++) {
            HomeFurnitureStates.restore(pieces.get(i), before.get(i));
          }
        }

        @Override
        public void redo() {
          super.redo();
          for (int i = 0; i < pieces.size(); i++) {
            HomeFurnitureStates.restore(pieces.get(i), after.get(i));
          }
        }

        @Override
        public String getPresentationName() {
          return name;
        }
      });
  }

  static String describeShape(HomePieceOfFurniture piece) {
    StringBuilder text = new StringBuilder(format(piece.getWidth()) + " x " + format(piece.getDepth()) + " x "
        + format(piece.getHeight()) + " cm, center at " + format(piece.getX()) + "," + format(piece.getY()) + ", corners");
    for (float [] point : piece.getPoints()) {
      text.append(" [").append(format(point [0])).append(",").append(format(point [1])).append("]");
    }
    for (String name : HomeFurnitureStates.getStateNames(piece)) {
      HomeFurnitureStates.State state = HomeFurnitureStates.getStoredState(piece, name);
      if (state != null && state.hasPosition()) {
        // A piece that its states move tells where it is in height too
        text.append(", elevation ").append(format(piece.getElevation())).append(" cm, its bottom ")
            .append(format(piece.getGroundElevation())).append(" and its top ")
            .append(format(piece.getGroundElevation() + piece.getHeight())).append(" cm above the ground, angle ")
            .append(format(Math.toDegrees(piece.getAngle()))).append(" degrees");
        break;
      }
    }
    return text.toString();
  }

  // ---- Position of a state ----

  private static float getNumber(Map<?, ?> map, String key, String oppositeKey) throws IOException {
    float value = 0;
    for (int i = 0; i < 2; i++) {
      Object number = map.get(i == 0 ? key : oppositeKey);
      if (number != null) {
        if (!(number instanceof Number) || Math.abs(((Number)number).doubleValue()) > 1E5) {
          throw new IOException("\"offset\" is {\"right\":N,\"front\":N,\"up\":N} in cm (or left, back and down)");
        }
        value += i == 0 ? ((Number)number).floatValue() : -((Number)number).floatValue();
      }
    }
    return value;
  }

  /**
   * Reads the anchors and the position that a command gives to a state.
   * @param position the anchors and the position that the state has, changed by the keys of the command
   * @return what was understood, or an empty text if the command gives nothing of this
   */
  private String readPosition(AssistantCommand command, HomePieceOfFurniture piece,
                              HomeFurnitureStates.State position) throws IOException {
    List<String> details = new ArrayList<String>();
    String anchor = command.getString("anchor");
    if (anchor != null) {
      String [] anchors = HomeFurnitureStates.parseAnchors(anchor);
      if (anchors == null) {
        throw new IOException("\"anchor\" is one of " + HomeFurnitureStates.ANCHORS + ", one of "
            + HomeFurnitureStates.VERTICAL_ANCHORS + ", or both as \"back,top\"");
      }
      position.anchor = anchors [0];
      position.verticalAnchor = "bottom".equals(anchors [1]) ? null : anchors [1];
      details.add("its " + (anchors [0] != null ? anchors [0] : "")
          + (anchors [0] != null && anchors [1] != null ? " and its " : "") + (anchors [1] != null ? anchors [1] : "")
          + " kept in place");
    }
    List<String> absolute = new ArrayList<String>();
    for (String group : command.getStringList("absolute")) {
      group = group.trim().toLowerCase(Locale.ENGLISH);
      if ("elevation".equals(group) || "place".equals(group)) {
        absolute.add(group);
      } else {
        throw new IOException("\"absolute\" lists \"place\" (x, y and angle) and / or \"elevation\"");
      }
    }
    String mode = command.getString("position");
    if (mode != null) {
      mode = mode.trim().toLowerCase(Locale.ENGLISH);
      if ("absolute".equals(mode) || "fixed".equals(mode)) {
        absolute = Arrays.asList("place", "elevation");
      } else if (!"relative".equals(mode)) {
        throw new IOException("\"position\" is relative or absolute");
      } else if (!absolute.isEmpty()) {
        throw new IOException("give \"position\":\"relative\" or \"absolute\":[...], not both");
      } else {
        position.fixedPlace = false;
        position.fixedElevation = false;
      }
    }
    Object offset = command.getParameters().get("offset");
    boolean up = false;
    if (offset != null) {
      if (!(offset instanceof Map)) {
        throw new IOException("\"offset\" is {\"right\":N,\"front\":N,\"up\":N} in cm (or left, back and down)");
      }
      Map<?, ?> map = (Map<?, ?>)offset;
      for (Object key : map.keySet()) {
        if (!Arrays.asList("right", "left", "front", "back", "up", "down").contains(String.valueOf(key))) {
          throw new IOException("\"offset\" is {\"right\":N,\"front\":N,\"up\":N} in cm (or left, back and down): \""
              + key + "\" isn't one of its keys");
        }
      }
      up = map.get("up") != null || map.get("down") != null;
      position.move = new float [] {getNumber(map, "right", "left"), getNumber(map, "front", "back"), getNumber(map, "up", "down")};
    }
    double elevation = command.getDouble("elevation", Double.NaN);
    double x = command.getDouble("x", Double.NaN);
    double y = command.getDouble("y", Double.NaN);
    double angle = command.getDouble("angle", Double.NaN);
    if (!AssistantCommandExecutor.coordinateSane(x) || !AssistantCommandExecutor.coordinateSane(y)
        || !AssistantCommandExecutor.coordinateSane(elevation) || !Double.isNaN(angle) && Math.abs(angle) > 3600) {
      throw new IOException("out-of-range values");
    }
    if (!Double.isNaN(elevation) && !absolute.contains("elevation")) {
      if (up) {
        throw new IOException("\"offset\":{\"up\":N} moves the piece from its place of reference and \"elevation\" puts it "
            + "at a fixed elevation: give one of them, or \"absolute\":[\"elevation\"] for the elevation to win");
      }
      absolute = new ArrayList<String>(absolute);
      absolute.add("elevation");
    }
    if ((!Double.isNaN(x) || !Double.isNaN(y)) && !absolute.contains("place")) {
      throw new IOException("\"x\" and \"y\" are the fixed place of a state with \"position\":\"absolute\" or "
          + "\"absolute\":[\"place\"]; \"offset\" moves a state from the place of reference of the piece");
    }
    if (absolute.contains("place")) {
      if (position.move != null && (position.move [0] != 0 || position.move [1] != 0)) {
        throw new IOException("a state with a fixed place has no \"offset\" to the right or to the front");
      }
      float [] oldPlace = position.fixedPlace ? position.place : null;
      position.fixedPlace = true;
      position.place = new float [] {
          !Double.isNaN(x) ? (float)x : oldPlace != null ? oldPlace [0] : piece.getX(),
          !Double.isNaN(y) ? (float)y : oldPlace != null ? oldPlace [1] : piece.getY(),
          !Double.isNaN(angle) ? (float)angle : oldPlace != null ? oldPlace [2] : (float)Math.toDegrees(piece.getAngle())};
      position.turn = 0;
      details.add("at the fixed place " + format(position.place [0]) + "," + format(position.place [1]) + ", angle "
          + format(position.place [2]) + " degrees");
    } else if (!Double.isNaN(angle)) {
      position.turn = (float)angle;
      details.add("turned by " + format(angle) + " degrees");
    }
    double pitch = command.getDouble("pitch", Double.NaN);
    double roll = command.getDouble("roll", Double.NaN);
    if (!Double.isNaN(pitch) || !Double.isNaN(roll)) {
      if (!Double.isNaN(pitch) && Math.abs(pitch) > 360 || !Double.isNaN(roll) && Math.abs(roll) > 360) {
        throw new IOException("\"pitch\" and \"roll\" are degrees between -360 and 360");
      } else if (!piece.isHorizontallyRotatable()) {
        throw new IOException(describe(piece) + " can't be tilted: a door, a window, a staircase or a piece with lights "
            + "has no pitch nor roll");
      }
      if (!Double.isNaN(pitch)) {
        position.pitch = (float)pitch;
      }
      if (!Double.isNaN(roll)) {
        position.roll = (float)roll;
      }
      if (position.pitch != 0 || position.roll != 0) {
        details.add("tilted by " + describeTilt(position));
      } else {
        details.add("not tilted");
      }
    }
    if (absolute.contains("elevation")) {
      Float oldElevation = position.fixedElevation ? position.elevation : null;
      position.fixedElevation = true;
      position.elevation = Float.valueOf(!Double.isNaN(elevation) ? (float)elevation
          : oldElevation != null ? oldElevation.floatValue() : piece.getElevation());
      if (position.move != null) {
        position.move [2] = 0;
      }
      details.add("at the fixed elevation " + format(position.elevation.floatValue()) + " cm"
          + (up ? " (\"up\" was ignored)" : ""));
    }
    if (position.move != null && (position.move [0] != 0 || position.move [1] != 0 || position.move [2] != 0)) {
      details.add("moved from the place of reference of the piece by " + describeMove(position.move));
    } else if (offset != null && !absolute.contains("place")) {
      details.add("at the place of reference of the piece");
    }
    return details.toString().replace("[", "").replace("]", "");
  }

  private static String describeTilt(HomeFurnitureStates.State state) {
    return (state.pitch != 0 ? "a pitch of " + format(state.pitch) + " degrees" : "")
        + (state.pitch != 0 && state.roll != 0 ? " and " : "")
        + (state.roll != 0 ? "a roll of " + format(state.roll) + " degrees" : "");
  }

  private static String describeMove(float [] move) {
    List<String> parts = new ArrayList<String>();
    if (move [0] != 0) {
      parts.add(format(Math.abs(move [0])) + " cm to its " + (move [0] > 0 ? "right" : "left"));
    }
    if (move [1] != 0) {
      parts.add(format(Math.abs(move [1])) + " cm to its " + (move [1] > 0 ? "front" : "back"));
    }
    if (move [2] != 0) {
      parts.add(format(Math.abs(move [2])) + " cm " + (move [2] > 0 ? "up" : "down"));
    }
    return parts.toString().replace("[", "").replace("]", "");
  }

  /**
   * Returns where a state puts a piece, or an empty text for a state at the place of reference.
   */
  static String describePosition(HomeFurnitureStates.State state) {
    List<String> parts = new ArrayList<String>();
    if (state.move != null && (state.move [0] != 0 || state.move [1] != 0 || state.move [2] != 0)) {
      parts.add(describeMove(state.move) + " (relative)");
    }
    if (state.turn != 0) {
      parts.add("turned by " + format(state.turn) + " degrees");
    }
    if (state.pitch != 0 || state.roll != 0) {
      parts.add("tilted by " + describeTilt(state));
    }
    if (state.fixedPlace) {
      parts.add("fixed place " + format(state.place [0]) + "," + format(state.place [1]) + ", angle " + format(state.place [2]));
    }
    if (state.fixedElevation) {
      parts.add("fixed elevation " + format(state.elevation.floatValue()) + " cm");
    }
    return parts.toString().replace("[", "").replace("]", "");
  }

  private void modifyState(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture piece = getPiece(command);
    String name = command.getString("state") != null ? command.getString("state") : command.getString("name");
    String state = HomeFurnitureStates.findState(piece, name);
    if (state == null) {
      throw new IOException(describe(piece) + " has no state \"" + name + "\"; its states: " + HomeFurnitureStates.getStateNames(piece));
    }
    HomeFurnitureStates.State stored = HomeFurnitureStates.getStoredState(piece, state);
    if (stored == null) {
      throw new IOException("the state \"" + state + "\" of " + describe(piece) + " is incomplete");
    }
    boolean current = state.equals(HomeFurnitureStates.getCurrentState(piece));
    if (current && stored.fixedPlace) {
      stored.place = new float [] {piece.getX(), piece.getY(), (float)Math.toDegrees(piece.getAngle())};
    }
    if (current && stored.fixedElevation) {
      stored.elevation = Float.valueOf(piece.getElevation());
    }
    Object [] before = HomeFurnitureStates.snapshot(piece);
    String detail = readPosition(command, piece, stored);
    boolean reference = command.getBoolean("reference", false);
    if (detail.length() == 0 && !reference) {
      throw new IOException("give what changes in the state: \"offset\", \"angle\", \"elevation\", \"anchor\", "
          + "\"position\", \"absolute\" or \"reference\":true");
    }
    if (detail.length() > 0) {
      HomeFurnitureStates.setPosition(piece, state, stored);
    }
    if (reference && !HomeFurnitureStates.setReference(piece, state)) {
      throw new IOException("a state with a fixed place can't be the place of reference of the piece");
    }
    post("Furniture state", new ArrayList<HomePieceOfFurniture>(Arrays.asList(piece)),
        new ArrayList<Object []>(Arrays.<Object []>asList(before)));
    tally [4]++;
    notes.add("Changed the state \"" + state + "\" of " + describe(piece) + (detail.length() > 0 ? ": " + detail : "")
        + (reference ? ". Its place is now the place of reference of the piece: the other states are told from it, and none moved" : "")
        + (current && detail.length() > 0 ? ". The piece is in this state: " + describeShape(piece) : "")
        + ". " + describeStates(piece));
    this.executor.warnUnknownKeys(command, MODIFY_STATE_KEYS);
  }

  // ---- set_state ----

  private void setState(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    String name = command.getString("state");
    if (name == null || name.trim().length() == 0) {
      throw new IOException("give the name of the state with \"state\"");
    }
    List<HomePieceOfFurniture> targets = getPieces(command);
    if (targets.isEmpty()) {
      throw new IOException("give the pieces with \"ids\"");
    }
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    List<String> without = new ArrayList<String>();
    for (HomePieceOfFurniture target : targets) {
      if (target instanceof HomeFurnitureGroup) {
        // The pieces of a group that have this state take it
        int count = pieces.size();
        for (HomePieceOfFurniture piece : HomeFurnitureStates.getAllFurniture(((HomeFurnitureGroup)target).getFurniture())) {
          if (!(piece instanceof HomeFurnitureGroup) && HomeFurnitureStates.findState(piece, name) != null && !pieces.contains(piece)) {
            pieces.add(piece);
          }
        }
        if (pieces.size() == count) {
          without.add(describe(target) + " (no piece of this group has it)");
        }
      } else if (HomeFurnitureStates.findState(target, name) != null) {
        if (!pieces.contains(target)) {
          pieces.add(target);
        }
      } else {
        List<String> names = HomeFurnitureStates.getStateNames(target);
        without.add(describe(target) + (names.isEmpty() ? " (it has no states: add_state gives it some)" : " (its states: " + names + ")"));
      }
    }
    List<HomePieceOfFurniture> changed = new ArrayList<HomePieceOfFurniture>();
    List<Object []> before = new ArrayList<Object []>();
    StringBuilder text = new StringBuilder();
    List<String> same = new ArrayList<String>();
    for (HomePieceOfFurniture piece : pieces) {
      String state = HomeFurnitureStates.findState(piece, name);
      if (state.equals(HomeFurnitureStates.getCurrentState(piece))) {
        same.add(describe(piece));
        continue;
      }
      Object [] snapshot = HomeFurnitureStates.snapshot(piece);
      String previous = HomeFurnitureStates.getCurrentState(piece);
      if (HomeFurnitureStates.setState(piece, state)) {
        changed.add(piece);
        before.add(snapshot);
        text.append(text.length() > 0 ? "; " : "").append(describe(piece)).append(" from \"").append(previous)
            .append("\" to \"").append(state).append("\": ").append(describeShape(piece));
      } else {
        without.add(describe(piece) + " (its state \"" + state + "\" is incomplete)");
      }
    }
    if (!changed.isEmpty()) {
      post("Furniture state", changed, before);
      tally [4] += changed.size();
      notes.add("Changed the state of " + text);
    }
    if (!same.isEmpty()) {
      notes.add("Already in the state \"" + name.trim() + "\": " + same);
    }
    if (!without.isEmpty()) {
      notes.add("No state \"" + name.trim() + "\" for " + without);
    }
    this.executor.warnUnknownKeys(command, SET_STATE_KEYS);
  }

  // ---- add_state ----

  private void addState(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture piece = getPiece(command);
    String name = command.getString("name") != null ? command.getString("name") : command.getString("state");
    if (name == null || !HomeFurnitureStates.isValidName(name.trim())) {
      throw new IOException("give the name of the state with \"name\": letters, digits, _ and -, 40 at most");
    }
    name = name.trim();
    String anchor = command.getString("anchor");
    HomeFurnitureStates.State position = new HomeFurnitureStates.State();
    String positionDetail = readPosition(command, piece, position);
    boolean fromCurrent = command.getBoolean("from_current", false);
    String modelPath = command.getString("model") != null ? command.getString("model") : command.getString("path");
    boolean pose = command.has("hinges") || command.has("rails");
    if (pose && modelPath != null) {
      throw new IOException("give \"model\", or \"hinges\" and \"rails\", not both: a pose is one of the model the piece has");
    }
    boolean hadStates = !HomeFurnitureStates.getStateNames(piece).isEmpty();
    String detail;
    HomeFurnitureStates.State state;
    float [] currentOffset = null;
    if (modelPath != null) {
      state = importState(modelPath, command, piece.getName());
      detail = "the model " + new java.io.File(modelPath).getName();
    } else if (pose) {
      AssistantCommandExecutor.ModelPose modelPose = getPose(piece, command, notes);
      float [] place = getPlace(piece, modelPose);
      state = HomeFurnitureStates.capture(piece, HomeFurnitureStates.KIND_POSE);
      state.modelTransformations = modelPose.transformations;
      state.width = place [3];
      state.depth = place [4];
      state.height = place [5];
      state.offset = getOffset(piece, modelPose, modelPose.newBounds);
      currentOffset = getOffset(piece, modelPose, modelPose.currentBounds);
      detail = "a pose with " + describeJoints(piece, modelPose.joints);
    } else {
      state = HomeFurnitureStates.capture(piece, HomeFurnitureStates.KIND_POSE);
      detail = "a copy of what the piece shows";
    }
    float [] size = getSize(command);
    if (size != null) {
      state.width = size [0];
      state.depth = size [1];
      state.height = size [2];
    }
    state.copyPosition(position);
    Object [] before = HomeFurnitureStates.snapshot(piece);
    String currentName = command.getString("current_name") != null ? command.getString("current_name").trim() : null;
    if (currentName != null && !HomeFurnitureStates.isValidName(currentName)) {
      throw new IOException("\"current_name\" is made of letters, digits, _ and -, 40 at most");
    }
    boolean replaced = HomeFurnitureStates.findState(piece, name) != null;
    if (fromCurrent) {
      // The shape shown and the place of the piece get a name of their own
      if (modelPath != null || pose || size != null || anchor != null || command.has("offset") || command.has("angle")
          || command.has("pitch") || command.has("roll")
          || command.has("elevation") || command.has("x") || command.has("y")) {
        throw new IOException("\"from_current\":true keeps what the piece shows and where it is: only \"position\" "
            + "and \"absolute\" go with it");
      }
      float [] entered = HomeFurnitureStates.getEnteredPlace(piece);
      String left = hadStates ? HomeFurnitureStates.getCurrentState(piece) : null;
      boolean known = HomeFurnitureStates.savePlaceAsState(piece, name, position.fixedPlace, position.fixedElevation);
      post("Furniture state", new ArrayList<HomePieceOfFurniture>(Arrays.asList(piece)),
          new ArrayList<Object []>(Arrays.<Object []>asList(before)));
      tally [4]++;
      String current = HomeFurnitureStates.getCurrentState(piece);
      HomeFurnitureStates.State stored = HomeFurnitureStates.getStoredState(piece, current);
      String place = stored != null ? describePosition(stored) : "";
      notes.add("Kept what " + describe(piece) + " shows and where it is as its state \"" + current + "\", which it is in now"
          + (place.length() > 0 ? ": " + place : left != null ? ": at the same place as its state \"" + left + "\"" : "")
          + (left != null && known && entered != null
              ? ". Its state \"" + left + "\" is where the piece entered it, at " + format(entered [0]) + "," + format(entered [1])
                + ", elevation " + format(entered [3]) + " cm"
              : left != null && !known
                  ? ". Where the piece entered its state \"" + left + "\" isn't known, so the two states are at the same place: "
                    + "modify_state with \"offset\" moves one of them"
                  : "")
          + ". Its states: " + HomeFurnitureStates.getStateNames(piece));
      this.executor.warnUnknownKeys(command, ADD_STATE_KEYS);
      return;
    }
    if (modelPath == null && !pose && command.getBoolean("switch", false) && positionDetail.length() == 0) {
      // The shape shown gets a name of its own: the state the piece was in keeps the shape it had
      if (size != null) {
        throw new IOException("\"size\" belongs to a state made of \"model\" or \"hinges\"");
      }
      HomeFurnitureStates.saveShownAsState(piece, name);
      post("Furniture state", new ArrayList<HomePieceOfFurniture>(Arrays.asList(piece)),
          new ArrayList<Object []>(Arrays.<Object []>asList(before)));
      tally [4]++;
      notes.add("Kept the shape that " + describe(piece) + " shows as its state \"" + HomeFurnitureStates.getCurrentState(piece)
          + "\", which it is in now. Its states: " + HomeFurnitureStates.getStateNames(piece));
      this.executor.warnUnknownKeys(command, ADD_STATE_KEYS);
      return;
    }
    HomeFurnitureStates.addState(piece, name, state, currentName);
    if (currentOffset != null) {
      // The state the piece is in knows where its center is too, to come back to the same place
      String current = HomeFurnitureStates.getCurrentState(piece);
      HomeFurnitureStates.State currentState = HomeFurnitureStates.getStoredState(piece, current);
      if (currentState != null && currentState.offset == null) {
        currentState.offset = currentOffset;
        HomeFurnitureStates.store(piece, current, currentState);
      }
    }
    boolean entered = command.getBoolean("switch", false) && HomeFurnitureStates.setState(piece, name);
    post("Furniture state", new ArrayList<HomePieceOfFurniture>(Arrays.asList(piece)),
        new ArrayList<Object []>(Arrays.<Object []>asList(before)));
    tally [4]++;
    HomeFurnitureStates.State stored = HomeFurnitureStates.getStoredState(piece, HomeFurnitureStates.findState(piece, name));
    notes.add((replaced ? "Replaced the state \"" : "Added the state \"") + HomeFurnitureStates.findState(piece, name) + "\" of "
        + describe(piece) + ": " + detail
        + (stored != null && !entered ? ", " + format(stored.width) + " x " + format(stored.depth) + " x " + format(stored.height) + " cm" : "")
        + (positionDetail.length() > 0 ? ", " + positionDetail : "")
        + (hadStates ? "" : ". The shape it had is its state \"" + (entered ? getOtherState(piece, name) : HomeFurnitureStates.getCurrentState(piece)) + "\"")
        + ". Its states: " + HomeFurnitureStates.getStateNames(piece) + ", current \"" + HomeFurnitureStates.getCurrentState(piece) + "\""
        + (entered ? ", " + describeShape(piece) : " (set_state puts the piece in a state)"));
    this.executor.warnUnknownKeys(command, ADD_STATE_KEYS);
  }

  /**
   * Returns the state made of a 3D model file, read as <code>import_furniture</code> reads it
   * with the options of <code>command</code> about its front, its size and its materials.
   */
  HomeFurnitureStates.State importState(String modelPath, AssistantCommand command, String pieceName) throws IOException {
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    parameters.put("action", "import_furniture");
    parameters.put("path", modelPath);
    parameters.put("name", pieceName);
    for (String key : new String [] {"front", "length", "width", "depth", "height", "materials", "target_triangles",
                                     "triangle_budget", "keep_helpers"}) {
      if (command.has(key)) {
        parameters.put(key, command.getParameters().get(key));
      }
    }
    List<String> importNotes = new ArrayList<String>();
    HomePieceOfFurniture imported = this.executor.createImportedPiece(new AssistantCommand("import_furniture", parameters),
        importNotes, false);
    if (imported == null) {
      throw new IOException(importNotes.isEmpty() ? "the model can't be read" : importNotes.get(0));
    }
    HomeFurnitureStates.State state = HomeFurnitureStates.capture(imported, HomeFurnitureStates.KIND_MODEL);
    // The icon of the piece is kept in all its states
    state.icon = null;
    state.planIcon = null;
    return state;
  }

  /**
   * Gives states to a piece that isn't in the home yet, and returns what to tell about them.
   * @param baseName the name of the state the piece shows
   * @param states   the other states by their names
   * @param anchor   the side of the piece these states keep in place, or <code>null</code>
   */
  static String addStates(HomePieceOfFurniture piece, String baseName, Map<String, HomeFurnitureStates.State> states, String anchor) {
    if (states.isEmpty()) {
      return "";
    }
    StringBuilder text = new StringBuilder();
    for (Map.Entry<String, HomeFurnitureStates.State> entry : states.entrySet()) {
      HomeFurnitureStates.State state = entry.getValue();
      state.anchor = anchor;
      HomeFurnitureStates.addState(piece, entry.getKey(), state, baseName);
      text.append(", \"").append(entry.getKey()).append("\" ").append(format(state.width)).append(" x ")
          .append(format(state.depth)).append(" x ").append(format(state.height)).append(" cm");
    }
    return "; its states: \"" + HomeFurnitureStates.getCurrentState(piece) + "\" (the one it shows)" + text
        + (anchor != null ? ", its " + anchor + " kept in place" : "") + " (set_state changes its state)";
  }

  /**
   * Returns the value of <code>anchor</code> in a command, or <code>null</code>.
   */
  static String getAnchor(AssistantCommand command) throws IOException {
    String anchor = command.getString("anchor");
    if (anchor != null) {
      anchor = anchor.trim().toLowerCase(Locale.ENGLISH);
      if (!HomeFurnitureStates.ANCHORS.contains(anchor)) {
        throw new IOException("\"anchor\" is one of " + HomeFurnitureStates.ANCHORS);
      }
    }
    return anchor;
  }

  private static String getOtherState(HomePieceOfFurniture piece, String name) {
    for (String state : HomeFurnitureStates.getStateNames(piece)) {
      if (!state.equalsIgnoreCase(name)) {
        return state;
      }
    }
    return name;
  }

  private static float [] getSize(AssistantCommand command) throws IOException {
    Object value = command.getParameters().get("size");
    if (value == null) {
      return null;
    }
    if (value instanceof List && ((List<?>)value).size() == 3) {
      float [] size = new float [3];
      for (int i = 0; i < 3; i++) {
        Object number = ((List<?>)value).get(i);
        if (!(number instanceof Number) || !AssistantCommandExecutor.sizeSane(((Number)number).doubleValue())
            || !(((Number)number).doubleValue() > 0)) {
          throw new IOException("\"size\" is [width, depth, height] in cm");
        }
        size [i] = ((Number)number).floatValue();
      }
      return size;
    }
    throw new IOException("\"size\" is [width, depth, height] in cm");
  }

  // ---- remove_state, rename_state ----

  private void removeState(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture piece = getPiece(command);
    String name = command.getString("state") != null ? command.getString("state") : command.getString("name");
    String state = HomeFurnitureStates.findState(piece, name);
    if (state == null) {
      throw new IOException(describe(piece) + " has no state \"" + name + "\"; its states: " + HomeFurnitureStates.getStateNames(piece));
    }
    Object [] before = HomeFurnitureStates.snapshot(piece);
    HomeFurnitureStates.removeState(piece, state);
    post("Furniture state", new ArrayList<HomePieceOfFurniture>(Arrays.asList(piece)),
        new ArrayList<Object []>(Arrays.<Object []>asList(before)));
    tally [4]++;
    List<String> names = HomeFurnitureStates.getStateNames(piece);
    notes.add("Removed the state \"" + state + "\" of " + describe(piece)
        + (names.isEmpty() ? ", which has no states any more and keeps the shape it shows"
            : ". Its states: " + names + ", current \"" + HomeFurnitureStates.getCurrentState(piece) + "\""));
    this.executor.warnUnknownKeys(command, REMOVE_STATE_KEYS);
  }

  private void renameState(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture piece = getPiece(command);
    String name = command.getString("state") != null ? command.getString("state") : command.getString("name");
    String newName = command.getString("new_name");
    String state = HomeFurnitureStates.findState(piece, name);
    if (state == null) {
      throw new IOException(describe(piece) + " has no state \"" + name + "\"; its states: " + HomeFurnitureStates.getStateNames(piece));
    }
    if (newName == null) {
      throw new IOException("give the new name with \"new_name\"");
    }
    Object [] before = HomeFurnitureStates.snapshot(piece);
    HomeFurnitureStates.renameState(piece, state, newName.trim());
    post("Furniture state", new ArrayList<HomePieceOfFurniture>(Arrays.asList(piece)),
        new ArrayList<Object []>(Arrays.<Object []>asList(before)));
    tally [4]++;
    notes.add("Renamed the state \"" + state + "\" of " + describe(piece) + " to \"" + newName.trim() + "\". Its states: "
        + HomeFurnitureStates.getStateNames(piece) + ", current \"" + HomeFurnitureStates.getCurrentState(piece) + "\"");
    this.executor.warnUnknownKeys(command, RENAME_STATE_KEYS);
  }

  // ---- Joints ----

  /**
   * Returns the names given to the joints of the model of a piece: a name of the user for each
   * <code>hinge_N</code> or <code>rail_N</code>.
   */
  static Map<String, String> getJointNames(HomePieceOfFurniture piece) {
    Map<String, String> names = new LinkedHashMap<String, String>();
    String property = piece.getProperty(JOINT_NAMES_PROPERTY);
    if (property != null) {
      try {
        Object parsed = JSONParser.parse(property);
        if (parsed instanceof Map) {
          for (Map.Entry<?, ?> entry : ((Map<?, ?>)parsed).entrySet()) {
            if (entry.getValue() != null) {
              names.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
          }
        }
      } catch (IllegalArgumentException ex) {
        // No names
      }
    }
    return names;
  }

  /**
   * Returns <code>hinge_N</code> or <code>rail_N</code> for a joint named by its number, by its name
   * in the model or by a name of the user, or <code>null</code>.
   */
  private static String getJoint(String key, boolean hinge, Map<String, String> jointNames) {
    String name = key.trim();
    for (Map.Entry<String, String> entry : jointNames.entrySet()) {
      if (entry.getKey().equalsIgnoreCase(name)) {
        name = entry.getValue();
        break;
      }
    }
    name = name.toLowerCase(Locale.ENGLISH);
    if (name.startsWith("sweethome3d_")) {
      name = name.substring("sweethome3d_".length());
    }
    if (name.matches("\\d{1,2}")) {
      return (hinge ? "hinge_" : "rail_") + Integer.parseInt(name);
    } else if (name.matches("(hinge|rail)_\\d{1,2}")) {
      return name.substring(0, name.indexOf('_') + 1) + Integer.parseInt(name.substring(name.indexOf('_') + 1));
    }
    return null;
  }

  /**
   * Returns the model of a piece with the joints of a command set.
   */
  private AssistantCommandExecutor.ModelPose getPose(HomePieceOfFurniture piece, AssistantCommand command,
                                                     List<String> notes) throws IOException {
    AssistantCommandExecutor.ModelInspector inspector = this.executor.getModelInspector();
    if (inspector == null) {
      throw new IOException("3D models can't be read here");
    }
    Map<String, String> jointNames = getJointNames(piece);
    Map<String, Float> values = new LinkedHashMap<String, Float>();
    List<String> unknown = new ArrayList<String>();
    Map<String, Float> railDistances = new LinkedHashMap<String, Float>();
    for (String kind : new String [] {"hinges", "rails"}) {
      Object object = command.getParameters().get(kind);
      if (object == null) {
        continue;
      }
      if (!(object instanceof Map)) {
        throw new IOException("\"" + kind + "\" is an object: the " + (kind.equals("hinges") ? "angle in degrees" : "distance in cm")
            + " of each joint by its number or its name, like {\"1\":90}");
      }
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)object).entrySet()) {
        String joint = getJoint(String.valueOf(entry.getKey()), kind.equals("hinges"), jointNames);
        if (joint == null) {
          unknown.add(String.valueOf(entry.getKey()));
          continue;
        }
        if (!(entry.getValue() instanceof Number) || Double.isNaN(((Number)entry.getValue()).doubleValue())
            || Double.isInfinite(((Number)entry.getValue()).doubleValue())) {
          throw new IOException("the value of \"" + entry.getKey() + "\" is a number");
        }
        float value = ((Number)entry.getValue()).floatValue();
        if (joint.startsWith("hinge_")) {
          if (Math.abs(value) > 180) {
            throw new IOException("the angle of a hinge goes from -180 to 180 degrees");
          }
          values.put(joint, Float.valueOf(value));
        } else {
          if (Math.abs(value) > 1000) {
            throw new IOException("the distance of a rail goes from -1000 to 1000 cm");
          }
          railDistances.put(joint, Float.valueOf(value));
        }
      }
    }
    AssistantCommandExecutor.ModelPose pose;
    try {
      if (!railDistances.isEmpty()) {
        // Rails are measured in the unit of the model: its scale comes from its size as it is
        AssistantCommandExecutor.ModelPose current = inspector.getPose(piece.getModel(), piece.getModelRotation(),
            piece.getModelTransformations(), new LinkedHashMap<String, Float>());
        float scale = piece.getWidth() / Math.max(1E-6f, current.currentBounds [3] - current.currentBounds [0]);
        for (Map.Entry<String, Float> rail : railDistances.entrySet()) {
          values.put(rail.getKey(), Float.valueOf(rail.getValue().floatValue() / scale));
        }
      }
      pose = inspector.getPose(piece.getModel(), piece.getModelRotation(), piece.getModelTransformations(), values);
    } catch (RuntimeException ex) {
      throw new IOException("the model of " + describe(piece) + " can't be read");
    }
    if (pose.hingeCount + pose.railCount == 0) {
      throw new IOException("the model of " + describe(piece) + " has no hinges and no rails: only the models made with them have joints. "
          + "add_state with \"model\" gives it another shape from another model file");
    }
    unknown.addAll(pose.unknownJoints);
    if (!unknown.isEmpty()) {
      List<String> names = new ArrayList<String>();
      for (AssistantCommandExecutor.ModelJoint joint : pose.joints) {
        names.add(joint.name);
      }
      throw new IOException(describe(piece) + " has no joint " + unknown + "; its joints: " + names
          + (jointNames.isEmpty() ? "" : ", named " + jointNames));
    }
    // The distances of rails are told in cm
    float scale = piece.getWidth() / Math.max(1E-6f, pose.currentBounds [3] - pose.currentBounds [0]);
    for (AssistantCommandExecutor.ModelJoint joint : pose.joints) {
      if (joint.name.startsWith("rail_")) {
        joint.value = Math.round(joint.value * scale * 10) / 10f;
      }
    }
    return pose;
  }

  /**
   * Returns the x, the y, the elevation, the width, the depth and the height of a piece once its
   * model takes a pose: the box of the piece follows the one of its model.
   */
  private static float [] getPlace(HomePieceOfFurniture piece, AssistantCommandExecutor.ModelPose pose) {
    float [] current = pose.currentBounds;
    float [] next = pose.newBounds;
    float scaleX = piece.getWidth() / Math.max(1E-6f, current [3] - current [0]);
    float scaleY = piece.getHeight() / Math.max(1E-6f, current [4] - current [1]);
    float scaleZ = piece.getDepth() / Math.max(1E-6f, current [5] - current [2]);
    float dx = scaleX * ((next [3] + next [0]) / 2 - (current [3] + current [0]) / 2);
    float dz = scaleZ * ((next [5] + next [2]) / 2 - (current [5] + current [2]) / 2);
    if (piece.isModelMirrored()) {
      dx = -dx;
    }
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    return new float [] {(float)(piece.getX() + dx * cos - dz * sin), (float)(piece.getY() + dx * sin + dz * cos),
        Math.max(0, piece.getElevation() + scaleY * (next [1] - current [1])),
        scaleX * (next [3] - next [0]), scaleZ * (next [5] - next [2]), scaleY * (next [4] - next [1])};
  }

  /**
   * Returns where the center of a model is in a pose from where it is at rest, in cm: toward the
   * right of the piece, toward its front, and how much its bottom rises.
   */
  private static float [] getOffset(HomePieceOfFurniture piece, AssistantCommandExecutor.ModelPose pose, float [] bounds) {
    float [] current = pose.currentBounds;
    float [] rest = pose.restBounds;
    float scaleX = piece.getWidth() / Math.max(1E-6f, current [3] - current [0]);
    float scaleY = piece.getHeight() / Math.max(1E-6f, current [4] - current [1]);
    float scaleZ = piece.getDepth() / Math.max(1E-6f, current [5] - current [2]);
    return new float [] {scaleX * ((bounds [3] + bounds [0]) / 2 - (rest [3] + rest [0]) / 2),
        scaleZ * ((bounds [5] + bounds [2]) / 2 - (rest [5] + rest [2]) / 2),
        scaleY * (bounds [1] - rest [1])};
  }

  private static String describeJoints(HomePieceOfFurniture piece, List<AssistantCommandExecutor.ModelJoint> joints) {
    Map<String, String> jointNames = getJointNames(piece);
    StringBuilder text = new StringBuilder();
    for (AssistantCommandExecutor.ModelJoint joint : joints) {
      text.append(text.length() > 0 ? ", " : "").append(joint.name);
      for (Map.Entry<String, String> entry : jointNames.entrySet()) {
        if (joint.name.equalsIgnoreCase(getJoint(entry.getValue(), joint.name.startsWith("hinge_"), new LinkedHashMap<String, String>()))) {
          text.append(" (").append(entry.getKey()).append(")");
        }
      }
      text.append(" ").append(format(joint.value)).append(joint.name.startsWith("hinge_") ? " deg" : " cm");
    }
    return text.toString();
  }

  private void setJoints(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : getPieces(command)) {
      if (piece instanceof HomeFurnitureGroup) {
        for (HomePieceOfFurniture member : HomeFurnitureStates.getAllFurniture(((HomeFurnitureGroup)piece).getFurniture())) {
          if (!(member instanceof HomeFurnitureGroup)) {
            pieces.add(member);
          }
        }
      } else {
        pieces.add(piece);
      }
    }
    if (pieces.isEmpty()) {
      throw new IOException("give the pieces with \"ids\"");
    }
    Object namesObject = command.getParameters().get("joint_names");
    if (namesObject != null && !(namesObject instanceof Map)) {
      throw new IOException("\"joint_names\" is an object: {\"seat1_back\":\"hinge_2\"}");
    }
    if (namesObject == null && !command.has("hinges") && !command.has("rails")) {
      throw new IOException("give \"hinges\":{\"1\":90}, \"rails\":{\"1\":30} or \"joint_names\"");
    }
    List<HomePieceOfFurniture> changed = new ArrayList<HomePieceOfFurniture>();
    List<Object []> before = new ArrayList<Object []>();
    final List<String []> nameChanges = new ArrayList<String []>();
    StringBuilder text = new StringBuilder();
    List<String> failures = new ArrayList<String>();
    for (HomePieceOfFurniture piece : pieces) {
      Object [] snapshot = HomeFurnitureStates.snapshot(piece);
      String oldNames = piece.getProperty(JOINT_NAMES_PROPERTY);
      try {
        if (namesObject != null) {
          Map<String, String> jointNames = getJointNames(piece);
          for (Map.Entry<?, ?> entry : ((Map<?, ?>)namesObject).entrySet()) {
            String alias = String.valueOf(entry.getKey()).trim();
            if (entry.getValue() == null) {
              jointNames.remove(alias);
              continue;
            }
            String joint = getJoint(entry.getValue() instanceof Number
                ? String.valueOf(((Number)entry.getValue()).intValue()) : String.valueOf(entry.getValue()),
                true, new LinkedHashMap<String, String>());
            if (joint == null || !alias.matches("[A-Za-z][A-Za-z0-9_\\-]{0,39}") || alias.toLowerCase(Locale.ENGLISH).matches("(hinge|rail)_\\d+")) {
              throw new IOException("\"joint_names\" gives a name of letters, digits, _ and - to hinge_N or rail_N: {\"seat1_back\":\"hinge_2\"}");
            }
            jointNames.put(alias, joint);
          }
          piece.setProperty(JOINT_NAMES_PROPERTY, jointNames.isEmpty() ? null : JSONParser.toJSON(new LinkedHashMap<String, Object>(jointNames)));
        }
        String description;
        if (command.has("hinges") || command.has("rails")) {
          AssistantCommandExecutor.ModelPose pose = getPose(piece, command, notes);
          float [] place = getPlace(piece, pose);
          float [] offset = getOffset(piece, pose, pose.newBounds);
          piece.setModelTransformations(pose.transformations);
          piece.setX(place [0]);
          piece.setY(place [1]);
          piece.setElevation(place [2]);
          piece.setWidth(place [3]);
          piece.setDepth(place [4]);
          piece.setHeight(place [5]);
          // Where the pose is from the model at rest, for the state that will keep it
          HomeFurnitureStates.setShownOffset(piece, offset);
          description = describeJoints(piece, pose.joints) + ", " + describeShape(piece);
        } else {
          description = "its joints are named " + getJointNames(piece);
        }
        changed.add(piece);
        before.add(snapshot);
        nameChanges.add(new String [] {oldNames, piece.getProperty(JOINT_NAMES_PROPERTY)});
        text.append(text.length() > 0 ? "; " : "").append(describe(piece)).append(": ").append(description);
      } catch (IOException ex) {
        HomeFurnitureStates.restore(piece, snapshot);
        piece.setProperty(JOINT_NAMES_PROPERTY, oldNames);
        failures.add(ex.getMessage());
      }
    }
    if (!changed.isEmpty()) {
      final List<HomePieceOfFurniture> changedPieces = changed;
      post("Furniture joints", changed, before);
      // The names of the joints follow the same undo step
      this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
          @Override
          public void undo() {
            super.undo();
            for (int i = 0; i < changedPieces.size(); i++) {
              changedPieces.get(i).setProperty(JOINT_NAMES_PROPERTY, nameChanges.get(i) [0]);
            }
          }

          @Override
          public void redo() {
            super.redo();
            for (int i = 0; i < changedPieces.size(); i++) {
              changedPieces.get(i).setProperty(JOINT_NAMES_PROPERTY, nameChanges.get(i) [1]);
            }
          }
        });
      tally [4] += changed.size();
      notes.add("Set the joints of " + text);
    }
    for (String failure : failures) {
      notes.add("Couldn't run set_joints (" + failure + ")");
    }
    this.executor.warnUnknownKeys(command, SET_JOINTS_KEYS);
  }

  // ---- describe_item ----

  /**
   * Returns the description of the states and of the joints of a piece for <code>describe_item</code>,
   * or <code>null</code> if it has none.
   */
  String describeStates(HomePieceOfFurniture piece) {
    StringBuilder text = new StringBuilder();
    List<String> names = HomeFurnitureStates.getStateNames(piece);
    if (!names.isEmpty()) {
      String current = HomeFurnitureStates.getCurrentState(piece);
      // Where each state puts the piece is told once one of them moves it
      boolean moving = false;
      for (String name : names) {
        HomeFurnitureStates.State state = HomeFurnitureStates.getStoredState(piece, name);
        moving |= state != null && state.hasPosition();
      }
      text.append("states: ");
      for (int i = 0; i < names.size(); i++) {
        String name = names.get(i);
        text.append(i > 0 ? ", " : "").append(name);
        if (name.equals(current)) {
          HomeFurnitureStates.State state = HomeFurnitureStates.getStoredState(piece, name);
          String position = state != null ? describePosition(state) : "";
          text.append(" (current").append(position.length() > 0 ? ", " + position : "").append(")");
        } else {
          HomeFurnitureStates.State state = HomeFurnitureStates.getStoredState(piece, name);
          if (state == null) {
            text.append(" (incomplete)");
          } else {
            text.append(" (").append(HomeFurnitureStates.KIND_MODEL.equals(state.kind) && !state.model.equals(piece.getModel())
                    ? "another model, " : "a pose, ")
                .append(format(state.width)).append(" x ").append(format(state.depth)).append(" x ").append(format(state.height))
                .append(" cm").append(state.anchor != null ? ", " + state.anchor + " kept in place" : "")
                .append(state.verticalAnchor != null ? ", " + state.verticalAnchor + " kept at its height" : "");
            if (moving) {
              String position = describePosition(state);
              HomePieceOfFurniture moved = HomeFurnitureStates.getPieceInState(piece, name);
              text.append(position.length() > 0 ? ", " + position : "");
              if (moved != null) {
                text.append(" - there at ").append(format(moved.getX())).append(",").append(format(moved.getY()))
                    .append(", elevation ").append(format(moved.getElevation())).append(" cm")
                    .append(moved.getAngle() != piece.getAngle() ? ", angle " + format(Math.toDegrees(moved.getAngle())) : "");
              }
            }
            text.append(")");
          }
        }
      }
    }
    AssistantCommandExecutor.ModelInspector inspector = this.executor.getModelInspector();
    if (inspector != null && !(piece instanceof HomeFurnitureGroup) && piece.getModel() != null) {
      try {
        List<AssistantCommandExecutor.ModelJoint> joints = inspector.getJoints(piece.getModel(), piece.getModelRotation(),
            piece.getModelTransformations());
        if (!joints.isEmpty()) {
          AssistantCommandExecutor.ModelPose pose = inspector.getPose(piece.getModel(), piece.getModelRotation(),
              piece.getModelTransformations(), new LinkedHashMap<String, Float>());
          float scale = piece.getWidth() / Math.max(1E-6f, pose.currentBounds [3] - pose.currentBounds [0]);
          for (AssistantCommandExecutor.ModelJoint joint : joints) {
            if (joint.name.startsWith("rail_")) {
              joint.value = Math.round(joint.value * scale * 10) / 10f;
            }
          }
          text.append(text.length() > 0 ? "; " : "").append("joints (set_joints): ").append(describeJoints(piece, joints));
        }
      } catch (IOException ex) {
        // A model without joints to tell
      } catch (RuntimeException ex) {
        // A model that can't be read here
      }
    }
    return text.length() > 0 ? text.toString() : null;
  }

  // ---- Checks ----

  /**
   * Returns a line for each state of a piece of the home, other than the one it is in, that would
   * cross a wall or another piece of furniture, or an empty text.
   * @param maxCount the largest count of lines returned
   */
  static String describeStateCrossings(Home home, int maxCount) {
    List<String> lines = new ArrayList<String>();
    int stateCount = 0;
    List<HomePieceOfFurniture> furniture = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : HomeFurnitureStates.getAllFurniture(home.getFurniture())) {
      if (!(piece instanceof HomeFurnitureGroup)) {
        furniture.add(piece);
      }
    }
    for (HomePieceOfFurniture piece : furniture) {
      List<String> names = HomeFurnitureStates.getStateNames(piece);
      String current = HomeFurnitureStates.getCurrentState(piece);
      for (String name : names) {
        if (name.equals(current)) {
          continue;
        }
        HomeFurnitureStates.State state = HomeFurnitureStates.getStoredState(piece, name);
        HomeFurnitureStates.State shown = HomeFurnitureStates.getStoredState(piece, current);
        if (state == null) {
          continue;
        }
        stateCount++;
        HomePieceOfFurniture copy = HomeFurnitureStates.getPieceInState(piece, name);
        if (copy == null) {
          continue;
        }
        Area area = getArea(copy.getPoints());
        double surface = Math.max(1, copy.getWidth() * copy.getDepth());
        float bottom = copy.getGroundElevation();
        float top = bottom + copy.getHeight();
        List<String> crossed = new ArrayList<String>();
        for (HomePieceOfFurniture other : furniture) {
          if (other == piece || !other.isVisible() || other.getLevel() != piece.getLevel() || HomeTerrain.isTerrain(other)
              || other.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY) != null
              || other.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY) != null
              || other.getGroundElevation() >= top - 2 || other.getGroundElevation() + other.getHeight() <= bottom + 2) {
            continue;
          }
          double common = getCommonSurface(area, getArea(other.getPoints()));
          // What the piece crosses already in the state it is in isn't due to this state
          if (common > Math.max(100, 0.05 * surface) && common > getCommonSurface(getArea(piece.getPoints()), getArea(other.getPoints())) + 50) {
            crossed.add((HomeItemIds.getId(other) != null ? HomeItemIds.getId(other) + " " : "") + "\"" + other.getName() + "\" over "
                + format(Math.round(common)) + " cm2");
          }
        }
        List<Wall> walls = new ArrayList<Wall>(home.getWalls());
        for (int i = 0; i < walls.size(); i++) {
          Wall wall = walls.get(i);
          float wallBase = HomeDefects.getElevation(wall.getLevel());
          if (wall.getLevel() != piece.getLevel() || top <= wallBase + 2
              || bottom >= wallBase + Math.max(HomeDefects.getWallHeight(home, wall, 0), HomeDefects.getWallHeight(home, wall, 1)) - 2) {
            continue;
          }
          double common = getCommonSurface(area, getArea(wall.getPoints()));
          if (common > 50 && common > getCommonSurface(getArea(piece.getPoints()), getArea(wall.getPoints())) + 25) {
            crossed.add("the wall " + (HomeItemIds.getId(wall) != null ? HomeItemIds.getId(wall) : "W" + (i + 1)) + " over "
                + format(Math.round(common)) + " cm2");
          }
        }
        if (!crossed.isEmpty() && lines.size() < maxCount) {
          lines.add("- " + (HomeItemIds.getId(piece) != null ? HomeItemIds.getId(piece) + " " : "") + "\"" + piece.getName()
              + "\" in its state \"" + name + "\" (" + format(copy.getWidth()) + " x " + format(copy.getDepth()) + " cm) would cross "
              + crossed);
        }
      }
    }
    if (stateCount == 0) {
      return "\nStates of furniture: no piece of this home has another state than the one it shows.";
    }
    StringBuilder text = new StringBuilder("\nStates of furniture: " + stateCount + " other states checked, "
        + (lines.isEmpty() ? "none would cross a wall or another piece." : lines.size() + " would cross something:"));
    for (String line : lines) {
      text.append("\n").append(line);
    }
    return text.toString();
  }

  private static Area getArea(float [][] points) {
    GeneralPath path = new GeneralPath();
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

  private static double getCommonSurface(Area area, Area other) {
    if (!area.getBounds2D().intersects(other.getBounds2D())) {
      return 0;
    }
    Area common = new Area(area);
    common.intersect(other);
    if (common.isEmpty()) {
      return 0;
    }
    // The shoelace formula over the flat outline of the common area
    double surface = 0;
    double [] coordinates = new double [6];
    double startX = 0;
    double startY = 0;
    double x = 0;
    double y = 0;
    for (PathIterator it = common.getPathIterator(null, 0.5); !it.isDone(); it.next()) {
      int type = it.currentSegment(coordinates);
      if (type == PathIterator.SEG_MOVETO) {
        startX = x = coordinates [0];
        startY = y = coordinates [1];
      } else if (type == PathIterator.SEG_LINETO) {
        surface += x * coordinates [1] - coordinates [0] * y;
        x = coordinates [0];
        y = coordinates [1];
      } else if (type == PathIterator.SEG_CLOSE) {
        surface += x * startY - startX * y;
        x = startX;
        y = startY;
      }
    }
    return Math.abs(surface) / 2;
  }
}

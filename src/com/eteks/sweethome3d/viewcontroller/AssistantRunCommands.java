/*
 * AssistantRunCommands.java 4 dec. 2026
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
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands that change the runs - cables, pipes and ducts - once they exist: their size, their
 * system, their ends and their path point by point, splitting one in two and joining two in one,
 * and their list. Also what low voltage adds to the checks and to the schedules of the systems.
 * The runs themselves are built by {@link AssistantDeviceCommands}.
 * @author Sweet Home 3D
 */
final class AssistantRunCommands {
  /** Set in the description of a run whose points were given or edited: it isn't routed again. */
  static final String FIXED_KEY = "fixed";
  /**
   * Kept in the description of the two parts of an assumed run that followed its devices when it was split: its
   * points, its ends and what it was routed with, so that the parts joined again as they were follow them again.
   */
  static final String SPLIT_KEY = "split";

  private static final List<String> MODIFY_RUN_KEYS = Arrays.asList("action", "id", "ids", "size", "system", "status", "circuit",
      "temperature", "temp", "from", "to", "points", "move_point", "insert_point", "remove_point", "height", "keep_route");
  private static final List<String> MIGRATE_KEYS = Arrays.asList("action", "dry_run");
  private static final List<String> SPLIT_RUN_KEYS = Arrays.asList("action", "id", "at", "point");
  private static final List<String> JOIN_RUNS_KEYS = Arrays.asList("action", "ids", "id", "with", "tolerance");
  private static final List<String> LIST_RUNS_KEYS = Arrays.asList("action", "system", "circuit", "status", "where", "room", "level");
  private static final String [] RUN_PROPERTIES = {AssistantDeviceCommands.RUN_PROPERTY, HomeItemTags.TAGS_PROPERTY,
      AssistantCommandExecutor.BELOW_FLOOR_PROPERTY};
  /** A data cable longer than this is told: the 90 m of a permanent link. */
  private static final double MAX_DATA_LENGTH = 9000;
  /** A low voltage cable beside a power cable for longer than this is told. */
  private static final double MAX_BESIDE_POWER = 200;

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;

  AssistantRunCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  /**
   * Returns the lines of the reference of commands that describe the commands of this class.
   */
  static String getReference() {
    return "  {\"action\":\"modify_run\",\"id\":\"F60\",\"size\":\"Cat6A\",\"system\":\"lowvoltage.data\",\"status\":\"as_built\","
        + "\"circuit\":\"B-12\",\"from\":\"F12\",\"to\":\"F40\",\"move_point\":{\"index\":2,\"x\":N,\"y\":N,\"height\":N},"
        + "\"insert_point\":{\"after\":2,\"x\":N,\"y\":N,\"height\":N},\"remove_point\":3,\"height\":N,"
        + "\"points\":[[x,y,height],...]}  (changes a run, or several with \"ids\": its size, its system, its status, its circuit "
        + "(false removes it), \"temp\":\"hot|cold\" for a supply line, the device an end is attached to - the end goes to the "
        + "device, false detaches it - and its path. The points are numbered from 1 as describe_item and list_runs tell them: "
        + "\"move_point\" moves one, with the coordinates given only; \"insert_point\" adds one after a point, at the height of "
        + "that point unless given; \"remove_point\" removes one, or several with a list; \"height\" puts every point at one "
        + "height above the floor; \"points\" replaces them all. Each of move_point and insert_point may be a list: in one command, every "
        + "\"index\", \"after\" and number of remove_point is the number the point has BEFORE the command, as describe_item "
        + "lists them, whatever the command adds or removes before it; the points are numbered again after it. A run whose "
        + "points were edited becomes as_built unless \"status\" tells otherwise, and isn't routed again when a device moves: "
        + "\"keep_route\":false lets it follow its devices again (with \"status\":\"assumed\"), \"keep_route\":true keeps "
        + "any run where it is, and reroute routes it again at once. The answer tells a part that goes back over the one "
        + "before it (run_doubles_back), a part that comes out of a roof (run_through_roof) and, for a drain, a part that "
        + "rises toward its outlet (drain_uphill). "
        + "Its model, its length, its name and its tags follow, and it keeps its id)\n"
        + "  {\"action\":\"split_run\",\"id\":\"F60\",\"at\":250}  (cuts a run in two at \"at\" cm from its start along its way, or "
        + "at its point \"point\":3: the first part keeps the id and the start, the second one is a new run with the end; both "
        + "keep the system, the size, the circuit and the status, and stay where they are when a device moves)\n"
        + "  {\"action\":\"join_runs\",\"ids\":[\"F60\",\"F61\"]}  (makes one run of two runs of the same system and size whose "
        + "ends meet within \"tolerance\" cm, 5 by default: the first one keeps its id and gets the points of both, the second "
        + "one is removed. The two parts of a split run that followed its devices, joined again with the points they had, "
        + "follow them again; any other joined run stays where it is when a device moves, and the answer tells it)\n"
        + "  {\"action\":\"list_runs\",\"system\":\"lowvoltage\",\"circuit\":\"B-12\",\"status\":\"assumed\",\"where\":\"R10\"}  (the "
        + "runs with their id, system, size, length, ends, status and count of points; every filter is optional: \"system\" is a "
        + "trade or one of its systems, \"where\" a room the run goes through or a level. describe_item on a run lists its "
        + "points with their numbers. system_schedule with \"type\":\"low_voltage\" lists the low voltage devices by room with "
        + "the cable each one has, its size, its length and where it goes; a smoke detector on a circuit of a panel or fed by "
        + "a power cable is listed \"120 V, interconnect\", and power cables aren't listed as low voltage runs)\n"
        + "  {\"action\":\"migrate_low_voltage\",\"dry_run\":true}  (moves what a home made before low voltage had its own "
        + "systems keeps on electrical.low_voltage: each device to the system of its type - a thermostat to lowvoltage.control, "
        + "a data outlet to lowvoltage.data, a smoke detector to lowvoltage.security - and each run to the system of its size - "
        + "Cat6 to lowvoltage.data, RG6 to lowvoltage.coax, 18/5 to lowvoltage.control, 22/4 to lowvoltage.security, 16/2 to "
        + "lowvoltage.audio; a run whose size tells no system is left and listed. One change for undo; \"dry_run\":true lists "
        + "what would move and changes nothing. Nothing is moved when a home is opened. modify_device with \"system\" moves "
        + "one device, modify_run with \"system\" one run)\n";
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("modify_run".equals(action)) {
        modifyRuns(command, tally, notes);
      } else if ("split_run".equals(action)) {
        splitRun(command, tally, notes);
      } else if ("join_runs".equals(action) || "join_run".equals(action)) {
        joinRuns(command, tally, notes);
      } else if ("list_runs".equals(action)) {
        listRuns(command, notes);
      } else if ("migrate_low_voltage".equals(action)) {
        migrateLowVoltage(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    } catch (RuntimeException ex) {
      notes.add("Couldn't run " + action + " (" + ex + ")");
    }
    return true;
  }

  private static String format(double value) {
    return AssistantDeviceCommands.format(value);
  }

  private String describe(HomePieceOfFurniture piece) {
    return this.executor.getId(piece) + " \"" + piece.getName() + "\"";
  }

  private AssistantDeviceCommands getDeviceCommands() {
    return this.executor.getDeviceCommands();
  }

  /**
   * Returns the system a text names for a run: <code>data</code>, <code>coax</code> and the other short
   * names of the low voltage systems are enough.
   */
  static String getRunSystem(String name) {
    String text = name.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    if (text.equals("electrical")) {
      return "electrical.power";
    } else if (text.equals("hvac") || text.equals("hvac.equipment")) {
      return "hvac.supply";
    } else if (text.equals("plumbing")) {
      return "plumbing.supply";
    } else if (text.equals("lowvoltage") || text.equals("low_voltage") || text.equals("ethernet") || text.equals("network")) {
      return "lowvoltage.data";
    } else if (text.equals("tv") || text.equals("cable_tv") || text.equals("catv")) {
      return "lowvoltage.coax";
    } else if (text.equals("telephone")) {
      return "lowvoltage.phone";
    } else if (text.equals("alarm") || text.equals("camera") || text.equals("cameras")) {
      return "lowvoltage.security";
    } else if (text.equals("speaker") || text.equals("speakers")) {
      return "lowvoltage.audio";
    } else if (text.equals("thermostat") || text.equals("doorbell")) {
      return "lowvoltage.control";
    } else if (text.startsWith("low_voltage.")) {
      return "lowvoltage." + text.substring("low_voltage.".length());
    }
    return AssistantDevices.SYSTEMS.contains("lowvoltage." + text) ? "lowvoltage." + text : text;
  }

  private static boolean isRunSystem(String system) {
    return AssistantDevices.SYSTEMS.contains(system) && !system.equals("electrical.panels") && !system.equals("hvac.equipment");
  }

  private List<HomePieceOfFurniture> getAllPieces() {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    AssistantDeviceCommands.collect(this.home.getFurniture(), pieces);
    return pieces;
  }

  private static Map<String, Object> copy(Map<?, ?> map) {
    Map<String, Object> copy = new LinkedHashMap<String, Object>();
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      copy.put(String.valueOf(entry.getKey()), entry.getValue());
    }
    return copy;
  }

  private static String getText(Map<?, ?> map, String key) {
    return map.get(key) != null ? String.valueOf(map.get(key)) : null;
  }

  private static double getLength(List<double []> points) {
    double length = 0;
    for (int i = 1; i < points.size(); i++) {
      length += getDistance(points.get(i - 1), points.get(i));
    }
    return length;
  }

  private static double getDistance(double [] a, double [] b) {
    return Math.sqrt((a [0] - b [0]) * (a [0] - b [0]) + (a [1] - b [1]) * (a [1] - b [1]) + (a [2] - b [2]) * (a [2] - b [2]));
  }

  /**
   * Returns the run a token names.
   */
  private HomePieceOfFurniture getRunPiece(String token) throws IOException {
    HomePieceOfFurniture piece = token != null ? getDeviceCommands().findPiece(token) : null;
    if (piece == null) {
      throw new IOException("no piece has the id \"" + token + "\"");
    } else if (AssistantDeviceCommands.getRun(piece) == null) {
      throw new IOException(describe(piece) + " isn't a run: list_runs lists the cables, the pipes and the ducts");
    }
    return piece;
  }

  // ---- Undo ----

  private static Object [] getState(HomePieceOfFurniture piece) {
    String [] properties = new String [RUN_PROPERTIES.length];
    for (int i = 0; i < properties.length; i++) {
      properties [i] = piece.getProperty(RUN_PROPERTIES [i]);
    }
    return new Object [] {piece.getModel(), piece.getIcon(), piece.getPlanIcon(), piece.getWidth(), piece.getDepth(),
                          piece.getHeight(), piece.getX(), piece.getY(), piece.getElevation(), piece.getName(),
                          piece.getDescription(), properties, piece.getLevel()};
  }

  private static void setState(HomePieceOfFurniture piece, Object [] state) {
    piece.setModel((Content)state [0]);
    piece.setIcon((Content)state [1]);
    piece.setPlanIcon((Content)state [2]);
    piece.setWidth((Float)state [3]);
    piece.setDepth((Float)state [4]);
    piece.setHeight((Float)state [5]);
    piece.setX((Float)state [6]);
    piece.setY((Float)state [7]);
    piece.setElevation((Float)state [8]);
    piece.setName((String)state [9]);
    piece.setDescription((String)state [10]);
    String [] properties = (String [])state [11];
    for (int i = 0; i < properties.length; i++) {
      piece.setProperty(RUN_PROPERTIES [i], properties [i]);
    }
    if (piece.getLevel() != state [12]) {
      // A run routed again from its other end is on the level of that end
      piece.setLevel((Level)state [12]);
    }
  }

  /**
   * Gives a run of the home the model, the place and the description of a run that was just built, in
   * an undoable way. The piece keeps its id, the name its user gave it and the tags that aren't the ones
   * of its system.
   */
  void replace(final HomePieceOfFurniture piece, HomePieceOfFurniture built) {
    final Object [] before = getState(piece);
    Map<?, ?> oldRun = AssistantDeviceCommands.getRun(piece);
    String oldSize = oldRun != null ? getText(oldRun, "size") : null;
    String oldSystem = oldRun != null ? getText(oldRun, "system") : null;
    Object [] state = getState(built);
    if (piece.getName() != null && oldSize != null && !piece.getName().endsWith(oldSize)) {
      // A name of its own
      state [9] = piece.getName();
    }
    List<String> tags = HomeItemTags.getTags(piece);
    if (oldSystem != null && oldSystem.indexOf('.') > 0) {
      String trade = oldSystem.substring(0, oldSystem.indexOf('.'));
      tags.remove(trade);
      tags.remove(oldSystem);
      tags.remove(trade + ".runs");
    }
    List<String> newTags = HomeItemTags.getTags(built);
    for (String tag : tags) {
      if (!newTags.contains(tag)) {
        newTags.add(tag);
      }
    }
    ((String [])state [11]) [1] = HomeItemTags.formatTags(newTags);
    setState(piece, state);
    final Object [] after = getState(piece);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          setState(piece, before);
        }

        @Override
        public void redo() {
          super.redo();
          setState(piece, after);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
  }

  /**
   * Sets or removes the record of the run a part was split from.
   */
  private static void setSplitRecord(HomePieceOfFurniture piece, Object record) {
    Map<String, Object> run = copy(AssistantDeviceCommands.getRun(piece));
    if (record != null) {
      run.put(SPLIT_KEY, record);
    } else {
      run.remove(SPLIT_KEY);
    }
    piece.setProperty(AssistantDeviceCommands.RUN_PROPERTY, AssistantShapeCommands.toJson(run));
  }

  /**
   * Returns the points of the run of a record if <code>points</code> are the same ones, in the same
   * order, with or without the points where it was cut along a segment, or <code>null</code>.
   */
  private static List<double []> getSplitPoints(Map<?, ?> record, List<double []> points) {
    List<double []> original = AssistantDeviceCommands.getRunPoints(record);
    if (original.size() < 2) {
      return null;
    }
    int next = 0;
    for (double [] point : points) {
      if (next < original.size() && getDistance(point, original.get(next)) <= 0.1) {
        next++;
      } else if (next == 0 || next == original.size() || !isOnSegment(point, original.get(next - 1), original.get(next))) {
        return null;
      }
    }
    return next == original.size() ? original : null;
  }

  private static boolean isOnSegment(double [] point, double [] start, double [] end) {
    double length = getDistance(start, end);
    return length > 0 && Math.abs(getDistance(start, point) + getDistance(point, end) - length) <= 0.05;
  }

  /**
   * Builds the piece of a run from its description, without adding it to the home.
   */
  private HomePieceOfFurniture build(Level level, Map<String, Object> run, List<double []> points, boolean fixed) throws IOException {
    AssistantDeviceCommands commands = getDeviceCommands();
    HomePieceOfFurniture from = run.get("from") != null ? commands.findPieceById(getText(run, "from")) : null;
    HomePieceOfFurniture to = run.get("to") != null ? commands.findPieceById(getText(run, "to")) : null;
    HomePieceOfFurniture built = commands.createRun(level, points, getText(run, "system"), getText(run, "size"),
        getText(run, "temperature"), getText(run, "circuit"), getText(run, "status"), from, to);
    Map<String, Object> builtRun = copy(AssistantDeviceCommands.getRun(built));
    // An end whose device is gone keeps telling it
    for (String key : new String [] {"from", "to"}) {
      if (run.get(key) != null && builtRun.get(key) == null) {
        builtRun.put(key, run.get(key));
      }
    }
    if (fixed) {
      builtRun.put(FIXED_KEY, Boolean.TRUE);
    }
    if (run.get("command") instanceof Map) {
      // What it was routed with, with what changed since
      Map<String, Object> parameters = copy((Map<?, ?>)run.get("command"));
      for (String key : new String [] {"system", "size", "circuit", "status"}) {
        if (run.get(key) != null) {
          parameters.put(key, run.get(key));
        } else {
          parameters.remove(key);
        }
      }
      builtRun.put("command", parameters);
    }
    built.setProperty(AssistantDeviceCommands.RUN_PROPERTY, AssistantShapeCommands.toJson(builtRun));
    return built;
  }

  // ---- modify_run ----

  private static double getNumber(Object value, String what) throws IOException {
    if (!(value instanceof Number) || Double.isNaN(((Number)value).doubleValue()) || Double.isInfinite(((Number)value).doubleValue())) {
      throw new IOException(what + " is a number");
    }
    return ((Number)value).doubleValue();
  }

  private static void checkPoint(double [] point) throws IOException {
    if (!AssistantCommandExecutor.coordinateSane(point [0]) || !AssistantCommandExecutor.coordinateSane(point [1])
        || !(point [2] >= -1000 && point [2] <= 3000)) {
      throw new IOException("a point of the run is out of range");
    }
  }

  private static int getIndex(Object value, int count, String key) throws IOException {
    double index = getNumber(value, "\"" + key + "\"");
    if (index != Math.rint(index) || index < 1 || index > count) {
      throw new IOException("\"" + key + "\" is the number of a point, from 1 to " + count);
    }
    return (int)index - 1;
  }

  private static List<Map<?, ?>> getMaps(Object value, String key) throws IOException {
    List<Map<?, ?>> maps = new ArrayList<Map<?, ?>>();
    if (value instanceof Map) {
      maps.add((Map<?, ?>)value);
    } else if (value instanceof List) {
      for (Object item : (List<?>)value) {
        if (!(item instanceof Map)) {
          throw new IOException("\"" + key + "\" is an object {..} or a list of objects");
        }
        maps.add((Map<?, ?>)item);
      }
    } else {
      throw new IOException("\"" + key + "\" is an object {..} or a list of objects");
    }
    return maps;
  }

  private static String formatPoint(double [] point) {
    return "(" + format(point [0]) + ", " + format(point [1]) + ") at " + format(point [2]) + " cm";
  }

  private void modifyRuns(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, MODIFY_RUN_KEYS);
    List<String> tokens = new ArrayList<String>(command.getStringList("ids"));
    if (command.getString("id") != null) {
      tokens.add(0, command.getString("id"));
    }
    if (tokens.isEmpty()) {
      throw new IOException("give the \"id\" of the run, or \"ids\" (list_runs lists them)");
    }
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (String token : tokens) {
      HomePieceOfFurniture piece = getRunPiece(token);
      if (!pieces.contains(piece)) {
        pieces.add(piece);
      }
    }
    boolean path = command.has("points") || command.has("move_point") || command.has("insert_point") || command.has("remove_point")
        || command.has("from") || command.has("to");
    if (path && pieces.size() > 1) {
      throw new IOException("the points and the ends are changed one run at a time: give one \"id\" (\"height\", \"size\", "
          + "\"system\", \"status\" and \"circuit\" change several runs)");
    }
    boolean any = path;
    for (String key : new String [] {"size", "system", "status", "circuit", "temperature", "temp", "height", "keep_route"}) {
      any |= command.has(key);
    }
    if (!any) {
      throw new IOException("give what changes: \"size\", \"system\", \"status\", \"circuit\", \"from\", \"to\", \"points\", "
          + "\"move_point\", \"insert_point\", \"remove_point\", \"height\" or \"keep_route\"");
    }
    if (command.has("keep_route") && !(command.getParameters().get("keep_route") instanceof Boolean)) {
      throw new IOException("\"keep_route\" is true or false: false lets a run whose points were edited be routed again "
          + "when its device moves, true keeps it where it is");
    }
    // Every run is checked and built before the first one changes
    List<HomePieceOfFurniture> builtRuns = new ArrayList<HomePieceOfFurniture>();
    List<String> done = new ArrayList<String>();
    for (HomePieceOfFurniture piece : pieces) {
      List<String> changes = new ArrayList<String>();
      builtRuns.add(modifyRun(piece, command, changes));
      done.add(AssistantDeviceCommands.join(changes, "; "));
    }
    for (int i = 0; i < pieces.size(); i++) {
      HomePieceOfFurniture piece = pieces.get(i);
      double oldLength = AssistantDeviceCommands.getRunLength(piece);
      replace(piece, builtRuns.get(i));
      tally [4]++;
      Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
      double length = AssistantDeviceCommands.getRunLength(piece);
      // What its new path gets from check_systems, told at once
      List<String> checks = new ArrayList<String>();
      for (String problem : getDeviceCommands().getRunCheck(piece)) {
        if (problem.startsWith("[drain_uphill]") || problem.startsWith("[run_doubles_back]") || problem.startsWith("[run_through_roof]")) {
          checks.add(problem);
        }
      }
      notes.add("Modified the run " + describe(piece) + " (" + run.get("system") + "): " + done.get(i) + ". It is "
          + format(length / 100) + " m long" + (Math.abs(length - oldLength) >= 1 ? " (it was " + format(oldLength / 100) + " m)" : "")
          + ", " + run.get("status")
          + (Boolean.TRUE.equals(run.get(FIXED_KEY)) && done.get(i).contains("point")
              ? ". Its points were edited: it stays where it is when a device moves, and isn't routed again (\"keep_route\":false "
                  + "lets it follow its devices, and reroute routes it again now)" : "")
          + (checks.isEmpty() ? "" : ". To look at: " + AssistantDeviceCommands.join(checks, "; ")));
    }
  }

  /**
   * Returns the piece of a run once a command changed it, and tells in <code>changes</code> what changed.
   */
  private HomePieceOfFurniture modifyRun(HomePieceOfFurniture piece, AssistantCommand command, List<String> changes) throws IOException {
    Map<String, Object> run = copy(AssistantDeviceCommands.getRun(piece));
    List<double []> points = AssistantDeviceCommands.getRunPoints(run);
    Map<String, Object> parameters = command.getParameters();
    boolean edited = false;
    if (parameters.get("points") != null) {
      if (!(parameters.get("points") instanceof List)) {
        throw new IOException("\"points\" are [x,y,height] each");
      }
      List<double []> newPoints = new ArrayList<double []>();
      for (Object value : (List<?>)parameters.get("points")) {
        if (!(value instanceof List) || ((List<?>)value).size() < 2 || ((List<?>)value).size() < 3 && !command.has("height")) {
          throw new IOException("\"points\" are [x,y,height] each, the height above the floor of the level in cm");
        }
        List<?> point = (List<?>)value;
        double [] coordinates = {getNumber(point.get(0), "a coordinate"), getNumber(point.get(1), "a coordinate"),
                                 point.size() > 2 ? getNumber(point.get(2), "a height") : 0};
        checkPoint(coordinates);
        newPoints.add(coordinates);
      }
      if (newPoints.size() < 2 || newPoints.size() > 200) {
        throw new IOException("a run has 2 to 200 points");
      }
      points = newPoints;
      edited = true;
      changes.add("its path goes through the " + points.size() + " points given");
    }
    // In move_point, insert_point and remove_point, every number is the one a point has before the command,
    // whatever the count of points the command adds or removes before it
    int count = points.size();
    List<String> moveChanges = new ArrayList<String>();
    if (command.has("move_point")) {
      for (Map<?, ?> move : getMaps(parameters.get("move_point"), "move_point")) {
        int index = getIndex(move.get("index"), count, "index");
        double [] point = points.get(index).clone();
        String [] keys = {"x", "y", "height"};
        boolean moved = false;
        for (int i = 0; i < 3; i++) {
          if (move.get(keys [i]) != null) {
            point [i] = getNumber(move.get(keys [i]), "\"" + keys [i] + "\"");
            moved = true;
          }
        }
        if (!moved) {
          throw new IOException("\"move_point\" gives \"index\" and the \"x\", \"y\" or \"height\" that change");
        }
        checkPoint(point);
        points.set(index, point);
        moveChanges.add("point " + (index + 1) + " moved to " + formatPoint(point));
      }
    }
    // The points added after each point, -1 for the ones before the first point
    Map<Integer, List<double []>> inserted = new TreeMap<Integer, List<double []>>();
    int insertedCount = 0;
    if (command.has("insert_point")) {
      for (Map<?, ?> insert : getMaps(parameters.get("insert_point"), "insert_point")) {
        int after = insert.get("after") != null ? getIndex(insert.get("after"), count, "after")
            : insert.get("index") != null ? getIndex(insert.get("index"), count + 1, "index") - 1 : -2;
        if (after < -1 || insert.get("x") == null || insert.get("y") == null) {
          throw new IOException("\"insert_point\" gives \"after\", the number of the point it comes after, \"x\" and \"y\"");
        }
        double [] point = {getNumber(insert.get("x"), "\"x\""), getNumber(insert.get("y"), "\"y\""),
                           insert.get("height") != null ? getNumber(insert.get("height"), "\"height\"")
                               : points.get(Math.max(0, after)) [2]};
        checkPoint(point);
        if (inserted.get(Integer.valueOf(after)) == null) {
          inserted.put(Integer.valueOf(after), new ArrayList<double []>());
        }
        inserted.get(Integer.valueOf(after)).add(point);
        insertedCount++;
      }
    }
    List<Integer> removedIndexes = new ArrayList<Integer>();
    if (command.has("remove_point")) {
      Object value = parameters.get("remove_point");
      for (Object item : value instanceof List ? (List<?>)value : Collections.singletonList(value)) {
        Integer index = Integer.valueOf(getIndex(item, count, "remove_point"));
        if (!removedIndexes.contains(index)) {
          removedIndexes.add(index);
        }
      }
      Collections.sort(removedIndexes);
    }
    if (!moveChanges.isEmpty() || insertedCount > 0 || !removedIndexes.isEmpty()) {
      if (count + insertedCount - removedIndexes.size() < 2) {
        throw new IOException("a run keeps two points at least: delete removes it");
      } else if (count + insertedCount - removedIndexes.size() > 200) {
        throw new IOException("a run has 200 points at most");
      }
      List<double []> newPoints = new ArrayList<double []>();
      List<String> insertChanges = new ArrayList<String>();
      for (int i = -1; i < count; i++) {
        if (i >= 0 && !removedIndexes.contains(Integer.valueOf(i))) {
          newPoints.add(points.get(i));
        }
        if (inserted.get(Integer.valueOf(i)) != null) {
          for (double [] point : inserted.get(Integer.valueOf(i))) {
            newPoints.add(point);
            insertChanges.add("point " + newPoints.size() + " added at " + formatPoint(point)
                + (insertedCount + removedIndexes.size() > 1 ? (i < 0 ? ", before the point 1 it had" : ", after the point " + (i + 1) + " it had") : ""));
          }
        }
      }
      points = newPoints;
      edited = true;
      changes.addAll(moveChanges);
      changes.addAll(insertChanges);
      if (!removedIndexes.isEmpty()) {
        List<String> removed = new ArrayList<String>();
        for (Integer index : removedIndexes) {
          removed.add(String.valueOf(index.intValue() + 1));
        }
        changes.add((removed.size() == 1 ? "point " : "points ") + AssistantDeviceCommands.join(removed, ", ") + " removed");
      }
      if (moveChanges.size() + insertedCount + removedIndexes.size() > 1 && insertedCount + removedIndexes.size() > 0) {
        changes.add("the numbers given are the ones its " + count + " points had before this command, and it has "
            + points.size() + " points now, numbered again from 1");
      }
    }
    if (command.has("height")) {
      double height = getNumber(parameters.get("height"), "\"height\"");
      if (!(height >= -1000 && height <= 3000)) {
        throw new IOException("\"height\" is the height of the points above the floor, in cm");
      }
      for (int i = 0; i < points.size(); i++) {
        points.set(i, new double [] {points.get(i) [0], points.get(i) [1], height});
      }
      edited = true;
      changes.add("every point is at " + format(height) + " cm above the floor");
    }
    // Its system and its size
    if (command.has("system")) {
      String system = getRunSystem(command.getString("system"));
      if (!isRunSystem(system)) {
        throw new IOException("\"system\" is one of " + AssistantDeviceCommands.join(getRunSystems(), ", "));
      }
      if (!system.equals(run.get("system"))) {
        run.put("system", system);
        if (!command.has("size")) {
          // The size of the system it had isn't one of this one
          run.put("size", AssistantDeviceCommands.getRunStyle(system, null, null) [0]);
        }
        if ("plumbing.supply".equals(system)) {
          if (run.get("temperature") == null) {
            run.put("temperature", "cold");
          }
        } else {
          run.remove("temperature");
        }
        changes.add("system " + system + (command.has("size") ? "" : ", with its usual size " + run.get("size")));
      }
    }
    if (command.has("size")) {
      String size = command.getString("size") != null ? command.getString("size").trim() : "";
      if (size.length() == 0 || size.length() > 60) {
        throw new IOException("\"size\" is a text as \"12/2 NM\", \"Cat6\" or \"3/4 in PEX\"");
      }
      run.put("size", size);
      changes.add("size " + size);
    }
    String temperatureKey = command.has("temperature") ? "temperature" : "temp";
    if (command.has(temperatureKey)) {
      String temperature = String.valueOf(parameters.get(temperatureKey)).trim().toLowerCase(Locale.ENGLISH);
      if (!"plumbing.supply".equals(run.get("system"))) {
        throw new IOException("\"temp\" is for a supply line of plumbing.supply");
      } else if (!temperature.equals("hot") && !temperature.equals("cold")) {
        throw new IOException("\"temp\" is hot or cold");
      }
      run.put("temperature", temperature);
      changes.add(temperature + " line");
    }
    String status = AssistantDeviceCommands.getStatus(command);
    if (status != null) {
      run.put("status", status);
      changes.add("status " + status);
    }
    if (command.has("circuit")) {
      Object circuit = parameters.get("circuit");
      if (circuit == null || Boolean.FALSE.equals(circuit) || circuit.toString().trim().length() == 0) {
        run.remove("circuit");
        changes.add("no circuit");
      } else {
        run.put("circuit", circuit.toString().trim());
        changes.add("circuit \"" + circuit.toString().trim() + "\"");
      }
    }
    // Its ends
    String [] endKeys = {"from", "to"};
    for (int i = 0; i < 2; i++) {
      if (!command.has(endKeys [i])) {
        continue;
      }
      Object value = parameters.get(endKeys [i]);
      if (value == null || Boolean.FALSE.equals(value) || value.toString().trim().length() == 0
          || value.toString().trim().equalsIgnoreCase("none")) {
        if (run.remove(endKeys [i]) != null) {
          changes.add((i == 0 ? "its start" : "its end") + " is attached to no device");
        }
        continue;
      }
      HomePieceOfFurniture device = getDeviceCommands().findPiece(value.toString());
      if (device == null) {
        throw new IOException("\"" + endKeys [i] + "\": no piece has the id \"" + value + "\"");
      } else if (device == piece || AssistantDeviceCommands.getRun(device) != null) {
        throw new IOException("\"" + endKeys [i] + "\" is a device, not a run: join_runs joins two runs");
      }
      run.put(endKeys [i], device.getId());
      int index = i == 0 ? 0 : points.size() - 1;
      double [] anchor = getDeviceCommands().getAnchor(device, getText(run, "system"));
      String change = (i == 0 ? "its start" : "its end") + " is attached to " + describe(device);
      if (!command.has("points") && getDistance(anchor, points.get(index)) > 1) {
        // The end goes to the device
        points.set(index, anchor);
        edited = true;
        change += ", and point " + (index + 1) + " moved to it at " + formatPoint(anchor);
      }
      changes.add(change);
    }
    boolean fixed = edited || Boolean.TRUE.equals(run.get(FIXED_KEY));
    if (command.has("keep_route")) {
      boolean keepRoute = Boolean.TRUE.equals(parameters.get("keep_route"));
      if (keepRoute != Boolean.TRUE.equals(run.get(FIXED_KEY)) || edited && !keepRoute) {
        changes.add(keepRoute ? "it stays where it is when a device moves"
            : "assumed".equals(run.get("status")) ? "it is routed again when one of its devices moves, and keeps its points until then"
            : "its points aren't kept from routing any more, but it is " + run.get("status") + ": only an assumed run follows its "
                + "devices (\"status\":\"assumed\"), and reroute routes it now");
      }
      fixed = keepRoute;
    }
    if (edited && fixed && status == null && !"as_built".equals(run.get("status"))) {
      run.put("status", "as_built");
      changes.add("status as_built, as its points were edited (\"status\":\"assumed\" or \"proposed\" keeps the one it had)");
    }
    if (changes.isEmpty()) {
      changes.add("nothing changed");
    }
    return build(piece.getLevel(), run, points, fixed);
  }

  private static List<String> getRunSystems() {
    List<String> systems = new ArrayList<String>();
    for (String system : AssistantDevices.SYSTEMS) {
      if (isRunSystem(system)) {
        systems.add(system);
      }
    }
    return systems;
  }

  // ---- split_run and join_runs ----

  private void splitRun(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, SPLIT_RUN_KEYS);
    HomePieceOfFurniture piece = getRunPiece(command.getString("id"));
    Map<String, Object> run = copy(AssistantDeviceCommands.getRun(piece));
    List<double []> points = AssistantDeviceCommands.getRunPoints(run);
    if (points.size() < 2) {
      throw new IOException(describe(piece) + " has no points to split");
    }
    List<double []> first = new ArrayList<double []>();
    List<double []> second = new ArrayList<double []>();
    String where;
    if (command.has("point")) {
      int index = getIndex(command.getParameters().get("point"), points.size(), "point");
      if (index == 0 || index == points.size() - 1) {
        throw new IOException("\"point\" is a point between its ends, from 2 to " + (points.size() - 1)
            + (points.size() == 2 ? ": this run has two points only, give \"at\"" : ""));
      }
      first.addAll(points.subList(0, index + 1));
      second.addAll(points.subList(index, points.size()));
      where = "at its point " + (index + 1) + " " + formatPoint(points.get(index));
    } else if (command.has("at")) {
      double at = getNumber(command.getParameters().get("at"), "\"at\"");
      double length = getLength(points);
      if (!(at >= 1 && at <= length - 1)) {
        throw new IOException("\"at\" is a distance from its start along its way, between 1 and " + format(Math.floor(length - 1))
            + " cm: the run is " + format(length) + " cm long");
      }
      double walked = 0;
      first.add(points.get(0));
      for (int i = 1; i < points.size(); i++) {
        double segment = getDistance(points.get(i - 1), points.get(i));
        if (second.isEmpty() && walked + segment >= at) {
          double t = segment > 0 ? (at - walked) / segment : 0;
          double [] cut = new double [3];
          for (int j = 0; j < 3; j++) {
            cut [j] = Math.round((points.get(i - 1) [j] + t * (points.get(i) [j] - points.get(i - 1) [j])) * 10) / 10.;
          }
          first.add(cut);
          second.add(cut);
        }
        (second.isEmpty() ? first : second).add(points.get(i));
        walked += segment;
      }
      where = format(at) + " cm from its start, at " + formatPoint(second.get(0));
    } else {
      throw new IOException("give \"at\", the distance from its start in cm, or \"point\", the number of one of its points");
    }
    Map<String, Object> firstRun = copy(run);
    firstRun.remove("to");
    firstRun.remove("command");
    Map<String, Object> secondRun = copy(run);
    secondRun.remove("from");
    secondRun.remove("command");
    HomePieceOfFurniture firstPiece = build(piece.getLevel(), firstRun, first, true);
    HomePieceOfFurniture secondPiece = build(piece.getLevel(), secondRun, second, true);
    // What lets the two parts follow the devices again once joined as they were
    Object record = run.get(SPLIT_KEY);
    boolean followed = !Boolean.TRUE.equals(run.get(FIXED_KEY)) && "assumed".equals(run.get("status"));
    if (followed) {
      Map<String, Object> split = new LinkedHashMap<String, Object>();
      split.put("points", run.get("points"));
      for (String key : new String [] {"from", "to", "command"}) {
        if (run.get(key) != null) {
          split.put(key, run.get(key));
        }
      }
      record = split;
    }
    if (record instanceof Map) {
      setSplitRecord(firstPiece, record);
      setSplitRecord(secondPiece, record);
    }
    // The tags its user gave it go to both
    List<String> tags = HomeItemTags.getTags(secondPiece);
    for (String tag : HomeItemTags.getTags(piece)) {
      if (!tags.contains(tag)) {
        tags.add(tag);
      }
    }
    secondPiece.setProperty(HomeItemTags.TAGS_PROPERTY, HomeItemTags.formatTags(tags));
    secondPiece.setVisible(piece.isVisible());
    replace(piece, firstPiece);
    this.executor.getShapeCommands().add(secondPiece);
    this.executor.postEditName();
    tally [4]++;
    tally [0]++;
    notes.add("Split the run " + describe(piece) + " " + where + ": it keeps its start and is " + format(AssistantDeviceCommands.getRunLength(piece) / 100)
        + " m long, and the new run " + describe(secondPiece) + " keeps its end and is "
        + format(AssistantDeviceCommands.getRunLength(secondPiece) / 100) + " m long. Both are " + run.get("system") + ", "
        + run.get("size") + ", " + run.get("status") + ", and stay where they are when a device moves"
        + (followed
            ? ": join_runs on the two, with the points they have now, gives back the run that follows its devices" : ""));
  }

  private void joinRuns(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, JOIN_RUNS_KEYS);
    List<String> tokens = new ArrayList<String>(command.getStringList("ids"));
    if (command.getString("id") != null) {
      tokens.add(0, command.getString("id"));
    }
    if (command.getString("with") != null) {
      tokens.add(command.getString("with"));
    }
    if (tokens.size() != 2) {
      throw new IOException("give the two runs to join: \"ids\":[\"F#\",\"F#\"]");
    }
    HomePieceOfFurniture a = getRunPiece(tokens.get(0));
    HomePieceOfFurniture b = getRunPiece(tokens.get(1));
    if (a == b) {
      throw new IOException("give two different runs");
    }
    Map<String, Object> runA = copy(AssistantDeviceCommands.getRun(a));
    Map<String, Object> runB = copy(AssistantDeviceCommands.getRun(b));
    for (String key : new String [] {"system", "size", "temperature"}) {
      String valueA = getText(runA, key);
      String valueB = getText(runB, key);
      if (valueA == null ? valueB != null : !valueA.equalsIgnoreCase(valueB)) {
        throw new IOException(describe(a) + " and " + describe(b) + " don't have the same " + key + " (" + valueA + " and " + valueB
            + "): modify_run gives one the " + key + " of the other first");
      }
    }
    if (a.getLevel() != b.getLevel()) {
      throw new IOException(describe(a) + " and " + describe(b) + " aren't on the same level");
    }
    double tolerance = command.getDouble("tolerance", 5);
    if (!(tolerance >= 0 && tolerance <= 100)) {
      throw new IOException("\"tolerance\" is a distance from 0 to 100 cm");
    }
    List<double []> pointsA = AssistantDeviceCommands.getRunPoints(runA);
    List<double []> pointsB = AssistantDeviceCommands.getRunPoints(runB);
    if (pointsA.size() < 2 || pointsB.size() < 2) {
      throw new IOException("a run has no points");
    }
    // The pair of ends the closest: {end of a, start of b}, {end of a, end of b}, {start of a, end of b}, {start of a, start of b}
    double [] distances = {getDistance(pointsA.get(pointsA.size() - 1), pointsB.get(0)),
                           getDistance(pointsA.get(pointsA.size() - 1), pointsB.get(pointsB.size() - 1)),
                           getDistance(pointsA.get(0), pointsB.get(pointsB.size() - 1)),
                           getDistance(pointsA.get(0), pointsB.get(0))};
    int best = 0;
    for (int i = 1; i < 4; i++) {
      if (distances [i] < distances [best]) {
        best = i;
      }
    }
    if (distances [best] > tolerance) {
      throw new IOException("no end of " + describe(a) + " meets an end of " + describe(b) + ": the closest ones are "
          + format(distances [best]) + " cm apart (\"tolerance\" allows more than " + format(tolerance)
          + " cm, and modify_run with \"move_point\" brings an end to the other)");
    }
    List<double []> startPoints = new ArrayList<double []>(best == 2 ? pointsB : pointsA);
    List<double []> endPoints = new ArrayList<double []>(best == 2 ? pointsA : pointsB);
    String from = getText(best == 2 ? runB : runA, "from");
    String to = getText(best == 2 ? runA : runB, "to");
    if (best == 1) {
      // The second one is walked from its end
      Collections.reverse(endPoints);
      to = getText(runB, "from");
    } else if (best == 3) {
      Collections.reverse(startPoints);
      from = getText(runA, "to");
    }
    List<double []> points = new ArrayList<double []>(startPoints);
    // Without the point where they meet twice
    points.addAll(endPoints.subList(distances [best] <= 0.5 ? 1 : 0, endPoints.size()));
    if (points.size() > 200) {
      throw new IOException("a run has 200 points at most");
    }
    Map<String, Object> run = copy(runA);
    run.remove("command");
    run.remove("from");
    run.remove("to");
    if (from != null) {
      run.put("from", from);
    }
    if (to != null) {
      run.put("to", to);
    }
    if (run.get("circuit") == null && runB.get("circuit") != null) {
      run.put("circuit", runB.get("circuit"));
    }
    run.remove(SPLIT_KEY);
    // The two parts of a run that followed its devices, with the points and the ends it had
    Object record = runA.get(SPLIT_KEY) instanceof Map
        && AssistantShapeCommands.toJson(runA.get(SPLIT_KEY)).equals(AssistantShapeCommands.toJson(runB.get(SPLIT_KEY)))
            ? runA.get(SPLIT_KEY) : null;
    List<double []> splitPoints = record != null ? getSplitPoints((Map<?, ?>)record, points) : null;
    boolean restored = splitPoints != null
        && (from == null ? ((Map<?, ?>)record).get("from") == null : from.equals(getText((Map<?, ?>)record, "from")))
        && (to == null ? ((Map<?, ?>)record).get("to") == null : to.equals(getText((Map<?, ?>)record, "to")));
    if (restored) {
      points = splitPoints;
      if (((Map<?, ?>)record).get("command") instanceof Map) {
        run.put("command", ((Map<?, ?>)record).get("command"));
      }
      run.remove(FIXED_KEY);
    }
    HomePieceOfFurniture built = build(a.getLevel(), run, points, !restored);
    if (!restored && record != null) {
      // Still a part of the run that was split
      setSplitRecord(built, record);
    }
    String removed = describe(b);
    replace(a, built);
    this.executor.beginTurnUpdate();
    this.homeController.getPlanController().deleteItems(Collections.<Selectable>singletonList(b));
    this.executor.postEditName();
    tally [4]++;
    tally [5]++;
    notes.add("Joined the runs: " + describe(a) + " is one run of " + points.size() + " points and "
        + format(AssistantDeviceCommands.getRunLength(a) / 100) + " m now (" + run.get("system") + ", " + run.get("size") + ", "
        + run.get("status") + "), and " + removed + " was removed"
        + (distances [best] > 0.5 ? ". Their ends were " + format(distances [best]) + " cm apart: a segment joins them" : "")
        + (!restored
            ? ". It stays where it is when a device moves; \"keep_route\":false on modify_run lets it follow them"
            : "assumed".equals(run.get("status"))
                ? ". It is the run that was split, with the points and the ends it had: it is routed again when one of its devices moves"
                : ". It is the run that was split, with the points and the ends it had; it is " + run.get("status")
                    + ", and only an assumed run follows its devices (\"status\":\"assumed\" on modify_run)"));
  }

  // ---- migrate_low_voltage ----

  /**
   * Returns the low voltage system of a cable from its size, as <code>lowvoltage.data</code> for Cat6,
   * or <code>null</code> if its size tells none.
   */
  static String getLowVoltageSystem(String size) {
    String text = size != null ? size.trim().toLowerCase(Locale.ENGLISH) : "";
    if (text.contains("camera") || text.contains("alarm") || text.matches(".*\\b22/\\d.*")) {
      return "lowvoltage.security";
    } else if (text.contains("cat3") || text.contains("cat 3") || text.contains("phone")) {
      return "lowvoltage.phone";
    } else if (text.matches(".*\\bcat ?\\d.*") || text.contains("ethernet") || text.contains("utp")) {
      return "lowvoltage.data";
    } else if (text.matches(".*\\brg ?-?\\d.*") || text.contains("coax")) {
      return "lowvoltage.coax";
    } else if (text.contains("fiber") || text.contains("mode") || text.contains("om3") || text.contains("om4") || text.contains(" lc")) {
      return "lowvoltage.fiber";
    } else if (text.contains("speaker") || text.matches(".*\\b1[46]/[24].*")) {
      return "lowvoltage.audio";
    } else if (text.contains("thermostat") || text.contains("doorbell") || text.contains("bell") || text.matches(".*\\b18/\\d.*")) {
      return "lowvoltage.control";
    }
    return null;
  }

  /**
   * Moves the devices and the runs of the low voltage layer of the electrical trade, as the homes made
   * before low voltage had its own systems have them, to the system of their type or of their size.
   */
  private void migrateLowVoltage(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, MIGRATE_KEYS);
    boolean dryRun = command.getBoolean("dry_run", false);
    List<HomePieceOfFurniture> pieces = getAllPieces();
    final List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    final List<String> oldTags = new ArrayList<String>();
    final List<String> newTags = new ArrayList<String>();
    List<String> movedDevices = new ArrayList<String>();
    List<String> movedRuns = new ArrayList<String>();
    List<String> left = new ArrayList<String>();
    List<String> hardWired = new ArrayList<String>();
    List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> builtRuns = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> oldRun = AssistantDeviceCommands.getRun(piece);
      if (oldRun != null) {
        if (!AssistantDevices.OLD_LOW_VOLTAGE.equals(oldRun.get("system"))) {
          continue;
        }
        String system = getLowVoltageSystem(getText(oldRun, "size"));
        if (system == null) {
          left.add(describe(piece) + " (a run of size \"" + oldRun.get("size") + "\", which tells no system: modify_run with "
              + "\"system\" gives it one)");
          continue;
        }
        Map<String, Object> run = copy(oldRun);
        run.put("system", system);
        runs.add(piece);
        builtRuns.add(build(piece.getLevel(), run, AssistantDeviceCommands.getRunPoints(run), Boolean.TRUE.equals(run.get(FIXED_KEY))));
        movedRuns.add(describe(piece) + " (" + oldRun.get("size") + ") to " + system);
        continue;
      }
      AssistantSymbols.Type type = AssistantDeviceCommands.getType(piece);
      List<String> tags = HomeItemTags.getTags(piece);
      if (type == null || !tags.contains(AssistantDevices.OLD_LOW_VOLTAGE)) {
        continue;
      }
      if (!AssistantSymbols.LOW_VOLTAGE.equals(type.category)) {
        left.add(describe(piece) + " (a " + type.name + ", which isn't a low voltage device: it keeps the tag "
            + AssistantDevices.OLD_LOW_VOLTAGE + ")");
        continue;
      }
      String system = AssistantDevices.getSystem(type);
      String feed = getDeviceCommands().getPowerFeed(piece, pieces);
      if (feed != null) {
        hardWired.add(this.executor.getId(piece) + " (" + feed + ")");
      }
      devices.add(piece);
      oldTags.add(piece.getProperty(HomeItemTags.TAGS_PROPERTY));
      tags.remove(AssistantDevices.OLD_LOW_VOLTAGE);
      tags.remove(AssistantSymbols.ELECTRICAL);
      tags.remove(system);
      tags.remove(type.category);
      tags.add(0, system);
      tags.add(0, type.category);
      newTags.add(HomeItemTags.formatTags(tags));
      movedDevices.add(describe(piece) + " (" + type.name + ") to " + system);
    }
    StringBuilder text = new StringBuilder();
    if (movedDevices.isEmpty() && movedRuns.isEmpty()) {
      text.append("Nothing to move: no device and no run that has a size of low voltage is on " + AssistantDevices.OLD_LOW_VOLTAGE);
    } else {
      text.append(dryRun ? "Would move" : "Moved").append(" from ").append(AssistantDevices.OLD_LOW_VOLTAGE)
          .append(" to the low voltage systems, ").append(dryRun ? "by the type of each device and the size of each run (\"dry_run\": nothing is changed)"
              : "by the type of each device and the size of each run, as one change that undo reverts").append(": ")
          .append(movedDevices.size()).append(movedDevices.size() == 1 ? " device" : " devices").append(" and ")
          .append(movedRuns.size()).append(movedRuns.size() == 1 ? " run" : " runs");
      for (String line : movedDevices) {
        text.append("\n- ").append(line);
      }
      for (String line : movedRuns) {
        text.append("\n- ").append(line);
      }
    }
    if (!left.isEmpty()) {
      text.append("\nLeft on ").append(AssistantDevices.OLD_LOW_VOLTAGE).append(": ").append(AssistantDeviceCommands.join(left, "; "));
    }
    if (!hardWired.isEmpty()) {
      text.append("\nOn the power: ").append(AssistantDeviceCommands.join(hardWired, ", ")).append(hardWired.size() == 1
          ? " is a smoke alarm" : " are smoke alarms").append(" wired at 120 V: system_schedule with \"type\":\"low_voltage\" lists "
          + (hardWired.size() == 1 ? "it" : "them") + " as \"120 V, interconnect\", and "
          + (hardWired.size() == 1 ? "it stays" : "they stay") + " counted with the devices of the circuit");
    }
    if (!dryRun && (!devices.isEmpty() || !runs.isEmpty())) {
      // One change for undo
      this.executor.beginTurnUpdate();
      this.homeController.getUndoableEditSupport().beginUpdate();
      try {
        for (int i = 0; i < devices.size(); i++) {
          devices.get(i).setProperty(HomeItemTags.TAGS_PROPERTY, newTags.get(i));
        }
        if (!devices.isEmpty()) {
          this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
              @Override
              public void undo() {
                super.undo();
                for (int i = 0; i < devices.size(); i++) {
                  devices.get(i).setProperty(HomeItemTags.TAGS_PROPERTY, oldTags.get(i));
                }
              }

              @Override
              public void redo() {
                super.redo();
                for (int i = 0; i < devices.size(); i++) {
                  devices.get(i).setProperty(HomeItemTags.TAGS_PROPERTY, newTags.get(i));
                }
              }

              @Override
              public String getPresentationName() {
                return "AI assistant edit";
              }
            });
        }
        for (int i = 0; i < runs.size(); i++) {
          replace(runs.get(i), builtRuns.get(i));
        }
      } finally {
        this.homeController.getUndoableEditSupport().endUpdate();
      }
      tally [4] += devices.size() + runs.size();
      HomeItemTags.showTagsColumn(this.home);
    }
    notes.add(text.toString());
  }

  // ---- list_runs and describe_item ----

  private String describeEnd(Map<?, ?> run, String key, List<double []> points) {
    if (run.get(key) != null) {
      HomePieceOfFurniture device = getDeviceCommands().findPieceById(getText(run, key));
      return device != null ? describe(device) : "a device that is gone";
    }
    double [] point = points.get("from".equals(key) ? 0 : points.size() - 1);
    return "(" + format(point [0]) + ", " + format(point [1]) + ")";
  }

  /** A run in a wall of a room goes through the room: its walls are this far from it at most. */
  private static final float WALL_MARGIN = 15;

  private static boolean isInRoom(List<double []> points, Room room) {
    for (int i = 0; i < points.size(); i++) {
      if (room.containsPoint((float)points.get(i) [0], (float)points.get(i) [1], WALL_MARGIN)) {
        return true;
      }
      if (i > 0) {
        // Along the segment too, every 20 cm
        double length = Math.hypot(points.get(i) [0] - points.get(i - 1) [0], points.get(i) [1] - points.get(i - 1) [1]);
        for (double at = 20; at < length; at += 20) {
          double t = at / length;
          if (room.containsPoint((float)(points.get(i - 1) [0] + t * (points.get(i) [0] - points.get(i - 1) [0])),
                  (float)(points.get(i - 1) [1] + t * (points.get(i) [1] - points.get(i - 1) [1])), WALL_MARGIN)) {
            return true;
          }
        }
      }
    }
    return false;
  }

  private void listRuns(AssistantCommand command, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, LIST_RUNS_KEYS);
    String system = null;
    if (command.getString("system") != null) {
      String text = command.getString("system").trim().toLowerCase(Locale.ENGLISH).replace(' ', '_');
      if (text.equals("low_voltage")) {
        text = "lowvoltage";
      }
      system = HomeSystems.getLayers().contains(text) ? text : getRunSystem(text);
      if (!HomeSystems.getLayers().contains(system)) {
        throw new IOException("\"system\" is a trade or one of its systems: " + AssistantDeviceCommands.join(HomeSystems.getLayers(), ", "));
      }
    }
    String status = AssistantDeviceCommands.getStatus(command);
    String circuit = command.getString("circuit") != null ? command.getString("circuit").trim() : null;
    // A room the runs go through, or a level
    Room room = null;
    List<Level> levels = null;
    Object where = command.getParameters().get("where");
    String roomToken = command.getString("room");
    String levelToken = command.getString("level");
    if (where instanceof Map) {
      roomToken = ((Map<?, ?>)where).get("room") != null ? String.valueOf(((Map<?, ?>)where).get("room")) : roomToken;
      levelToken = ((Map<?, ?>)where).get("level") != null ? String.valueOf(((Map<?, ?>)where).get("level")) : levelToken;
    } else if (where != null) {
      try {
        room = getDeviceCommands().getRoom(where.toString());
      } catch (IOException ex) {
        levelToken = where.toString();
      }
      if (room == null && levelToken == null) {
        levelToken = where.toString();
      }
    }
    if (roomToken != null) {
      room = getDeviceCommands().getRoom(roomToken);
      if (room == null) {
        throw new IOException("no room has the id or the name \"" + roomToken + "\"");
      }
    }
    if (levelToken != null) {
      levels = HomeItemIds.findLevels(this.home, levelToken.trim());
      if (levels.isEmpty()) {
        throw new IOException("\"where\": no room and no level has the id or the name \"" + levelToken + "\"");
      }
    }
    List<String> lines = new ArrayList<String>();
    double total = 0;
    int count = 0;
    for (HomePieceOfFurniture piece : getAllPieces()) {
      Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
      if (run == null) {
        continue;
      }
      String runSystem = getText(run, "system");
      List<double []> points = AssistantDeviceCommands.getRunPoints(run);
      if (system != null && (runSystem == null || !runSystem.equals(system) && !runSystem.startsWith(system + "."))
          || status != null && !status.equals(run.get("status"))
          || circuit != null && !circuit.equalsIgnoreCase(getText(run, "circuit"))
          || levels != null && !levels.contains(piece.getLevel())
          || room != null && (piece.getLevel() != room.getLevel() || !isInRoom(points, room))
          || points.size() < 2) {
        continue;
      }
      count++;
      total += AssistantDeviceCommands.getRunLength(piece);
      if (lines.size() < 200) {
        lines.add("- " + describe(piece) + ": " + runSystem + ", " + run.get("size") + ", "
            + format(AssistantDeviceCommands.getRunLength(piece) / 100) + " m, from " + describeEnd(run, "from", points) + " to "
            + describeEnd(run, "to", points) + ", " + run.get("status")
            + (run.get("circuit") != null ? ", circuit " + run.get("circuit") : "")
            + (piece.getLevel() != null ? ", level " + piece.getLevel().getName() : "") + ", " + points.size() + " points"
            + (piece.isVisible() ? "" : ", hidden"));
      }
    }
    List<String> filters = new ArrayList<String>();
    if (system != null) {
      filters.add(system);
    }
    if (circuit != null) {
      filters.add("circuit " + circuit);
    }
    if (status != null) {
      filters.add(status);
    }
    if (room != null) {
      filters.add("through " + this.executor.getId(room) + " \"" + getDeviceCommands().getRoomName(room) + "\"");
    }
    if (levels != null) {
      filters.add("level " + levels.get(0).getName());
    }
    String title = "Runs" + (filters.isEmpty() ? "" : " (" + AssistantDeviceCommands.join(filters, ", ") + ")");
    if (count == 0) {
      notes.add(title + ": none");
    } else {
      notes.add(title + ": " + count + ", " + format(total / 100) + " m in all\n" + AssistantDeviceCommands.join(lines, "\n")
          + (count > lines.size() ? "\n... and " + (count - lines.size()) + " more: add a filter" : "")
          + "\ndescribe_item on a run lists its points; modify_run, split_run and join_runs change them");
    }
  }

  /**
   * Returns the description of a run for <code>describe_item</code>, or <code>null</code> if a piece isn't one.
   */
  String describeRun(HomePieceOfFurniture piece) {
    Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
    if (run == null) {
      return null;
    }
    List<double []> points = AssistantDeviceCommands.getRunPoints(run);
    StringBuilder text = new StringBuilder("run of " + run.get("system") + ", size " + run.get("size")
        + ("hot".equals(run.get("temperature")) ? ", hot" : "cold".equals(run.get("temperature")) ? ", cold" : "") + ", "
        + format(AssistantDeviceCommands.getRunLength(piece) / 100) + " m long, " + run.get("status")
        + (run.get("circuit") != null ? ", circuit " + run.get("circuit") : ""));
    if (points.size() >= 2) {
      text.append(", from ").append(describeEnd(run, "from", points)).append(" to ").append(describeEnd(run, "to", points));
    }
    text.append(Boolean.TRUE.equals(run.get(FIXED_KEY)) || !"assumed".equals(run.get("status"))
        ? ", not routed again when a device moves" : ", routed again when its device moves");
    text.append(", ").append(points.size()).append(" points numbered from 1 (x, y, height above the floor of its level in cm):");
    for (int i = 0; i < points.size(); i++) {
      text.append(i == 0 ? " " : "; ").append(i + 1).append(": ").append(format(points.get(i) [0])).append(", ")
          .append(format(points.get(i) [1])).append(", ").append(format(points.get(i) [2]));
    }
    text.append(" (modify_run with move_point, insert_point or remove_point changes them, split_run cuts the run)");
    return text.toString();
  }

  // ---- Low voltage ----

  /**
   * Returns the structured media panel a low voltage cable that starts at a device goes home to: the
   * closest one of its level, otherwise the closest one of the home, or <code>null</code>.
   */
  HomePieceOfFurniture findMediaPanel(HomePieceOfFurniture from) {
    HomePieceOfFurniture closest = null;
    double closestDistance = Double.MAX_VALUE;
    for (HomePieceOfFurniture device : getDeviceCommands().getDevices()) {
      AssistantSymbols.Type type = AssistantDeviceCommands.getType(device);
      if (type != null && "media_panel".equals(type.name) && device != from) {
        double distance = Math.hypot(device.getX() - from.getX(), device.getY() - from.getY())
            + (device.getLevel() != from.getLevel() ? 1E6 : 0);
        if (distance < closestDistance) {
          closestDistance = distance;
          closest = device;
        }
      }
    }
    return closest;
  }

  private Wall getWallAt(Level level, double x, double y) {
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() == level && wall.getArcExtent() == null
          && java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(), x, y)
              <= wall.getThickness() / 2 + 0.5) {
        return wall;
      }
    }
    return null;
  }

  private static double getDistanceToRun(List<double []> points, double [] point) {
    double closest = Double.MAX_VALUE;
    for (int i = 1; i < points.size(); i++) {
      double [] a = points.get(i - 1);
      double [] b = points.get(i);
      double dx = b [0] - a [0];
      double dy = b [1] - a [1];
      double dz = b [2] - a [2];
      double lengthSquare = dx * dx + dy * dy + dz * dz;
      double t = lengthSquare > 0
          ? Math.max(0, Math.min(1, ((point [0] - a [0]) * dx + (point [1] - a [1]) * dy + (point [2] - a [2]) * dz) / lengthSquare)) : 0;
      closest = Math.min(closest, getDistance(point, new double [] {a [0] + t * dx, a [1] + t * dy, a [2] + t * dz}));
    }
    return closest;
  }

  /**
   * Adds to the remarks of check_systems what is told about the low voltage cables: one that follows a
   * power cable in the same wall for more than 2 m picks up its noise, and a data cable is 90 m long at most.
   */
  void checkLowVoltage(List<HomePieceOfFurniture> pieces, List<String> warnings, List<String> infos) {
    List<HomePieceOfFurniture> powerRuns = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> lowVoltageRuns = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
      if (run != null && piece.isVisible()) {
        String system = getText(run, "system");
        if (AssistantDevices.isLowVoltage(system)) {
          lowVoltageRuns.add(piece);
        } else if (system != null && system.startsWith("electrical")) {
          powerRuns.add(piece);
        }
      }
    }
    for (HomePieceOfFurniture piece : lowVoltageRuns) {
      Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
      List<double []> points = AssistantDeviceCommands.getRunPoints(run);
      double length = AssistantDeviceCommands.getRunLength(piece);
      String system = getText(run, "system");
      String size = run.get("size") != null ? getText(run, "size").toLowerCase(Locale.ENGLISH) : "";
      if (length > MAX_DATA_LENGTH && ("lowvoltage.data".equals(system) || size.contains("cat"))) {
        warnings.add("[data_run_too_long] " + describe(piece) + " is " + format(length / 100) + " m long: a twisted pair cable "
            + "carries data over 90 m at most between a jack and its switch. A switch closer to the jack, or fiber, shortens it");
      }
      // Beside each power cable of its level, in a wall
      for (HomePieceOfFurniture power : powerRuns) {
        if (power.getLevel() != piece.getLevel()) {
          continue;
        }
        List<double []> powerPoints = AssistantDeviceCommands.getRunPoints(AssistantDeviceCommands.getRun(power));
        if (powerPoints.size() < 2) {
          continue;
        }
        double beside = 0;
        Wall besideWall = null;
        for (int i = 1; i < points.size(); i++) {
          double segment = getDistance(points.get(i - 1), points.get(i));
          int steps = Math.max(1, (int)Math.ceil(segment / 10));
          for (int step = 0; step < steps; step++) {
            double t = (step + 0.5) / steps;
            double [] point = new double [3];
            for (int j = 0; j < 3; j++) {
              point [j] = points.get(i - 1) [j] + t * (points.get(i) [j] - points.get(i - 1) [j]);
            }
            if (getDistanceToRun(powerPoints, point) <= 15) {
              // Inside a wall, not over it where the cables cross the ceiling
              Wall wall = getWallAt(piece.getLevel(), point [0], point [1]);
              if (wall != null && point [2] >= 0
                  && point [2] <= (wall.getHeight() != null ? wall.getHeight().floatValue() : this.home.getWallHeight())) {
                beside += segment / steps;
                besideWall = wall;
              }
            }
          }
        }
        if (beside > MAX_BESIDE_POWER) {
          infos.add("[lowvoltage_beside_power] " + describe(piece) + " (" + system + ") runs beside the power cable " + describe(power)
              + " for " + format(beside / 100) + " m in the walls" + (besideWall != null ? ", as in " + this.executor.getId(besideWall) : "")
              + ": a low voltage cable picks up the noise of a power cable it follows. Keep them 15 cm apart or in different "
              + "stud bays, and cross them at a right angle (modify_run with \"move_point\" or \"height\" moves it)");
        }
      }
    }
  }

  /**
   * Returns the schedule of the low voltage: its devices by room, each with the cables that end at it.
   */
  AssistantScheduleCommands.Table createLowVoltageSchedule(List<Level> levels) {
    AssistantScheduleCommands.Table table = new AssistantScheduleCommands.Table("Low voltage schedule",
        "Room", "Device", "Id", "System", "Run", "Cable", "Length (m)", "Goes to");
    List<HomePieceOfFurniture> pieces = getAllPieces();
    Map<String, List<String []>> rows = new TreeMap<String, List<String []>>();
    Map<String, double []> homeRuns = new LinkedHashMap<String, double []>();
    int devices = 0;
    int withoutRun = 0;
    int hardWired = 0;
    double total = 0;
    for (HomePieceOfFurniture device : getDeviceCommands().getDevices()) {
      AssistantSymbols.Type type = AssistantDeviceCommands.getType(device);
      if (!AssistantSymbols.LOW_VOLTAGE.equals(type.category) || levels != null && !levels.contains(device.getLevel())) {
        continue;
      }
      boolean headEnd = type.name.equals("media_panel");
      List<String []> deviceRows = new ArrayList<String []>();
      for (HomePieceOfFurniture piece : pieces) {
        Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
        if (run == null || !device.getId().equals(run.get("from")) && !device.getId().equals(run.get("to"))
            || !AssistantDevices.isLowVoltage(getText(run, "system"))) {
          // A power cable, as the one of a smoke alarm wired at 120 V, isn't a low voltage run
          continue;
        }
        double length = AssistantDeviceCommands.getRunLength(piece);
        if (headEnd) {
          // The cables that come home are listed with the device they come from
          double [] sum = homeRuns.get(describe(device));
          if (sum == null) {
            homeRuns.put(describe(device), sum = new double [2]);
          }
          sum [0]++;
          sum [1] += length;
          continue;
        }
        String otherId = getText(run, device.getId().equals(run.get("from")) ? "to" : "from");
        HomePieceOfFurniture other = otherId != null ? getDeviceCommands().findPieceById(otherId) : null;
        deviceRows.add(new String [] {null, type.label, this.executor.getId(device), getText(run, "system"), this.executor.getId(piece),
            getText(run, "size"), format(length / 100), other != null ? describe(other) : otherId != null ? "a device that is gone" : "-"});
        total += length;
      }
      if (headEnd) {
        if (!homeRuns.containsKey(describe(device))) {
          homeRuns.put(describe(device), new double [2]);
        }
        continue;
      }
      devices++;
      // A smoke alarm on a circuit of a panel or at the end of a power cable is wired at 120 V
      String feed = getDeviceCommands().getPowerFeed(device, pieces);
      if (feed != null) {
        hardWired++;
        for (String [] row : deviceRows) {
          row [3] = "120 V, interconnect; " + row [3];
        }
      }
      if (deviceRows.isEmpty()) {
        if (feed == null) {
          withoutRun++;
        }
        deviceRows.add(new String [] {null, type.label, this.executor.getId(device),
            feed != null ? "120 V, interconnect" : AssistantDevices.getSystem(device, type), "-", "-", "-", feed != null ? feed : "-"});
      }
      Room room = getDeviceCommands().getRoom(device);
      String roomName = getDeviceCommands().getRoomName(room);
      String key = (room == null ? "~" : "") + roomName + "|" + (device.getLevel() != null ? device.getLevel().getName() : "");
      List<String []> roomRows = rows.get(key);
      if (roomRows == null) {
        rows.put(key, roomRows = new ArrayList<String []>());
      }
      for (String [] row : deviceRows) {
        row [0] = roomName;
        roomRows.add(row);
      }
    }
    for (List<String []> roomRows : rows.values()) {
      table.rows.addAll(roomRows);
    }
    table.remarks.add(devices + (devices == 1 ? " low voltage device, " : " low voltage devices, ") + format(total / 100)
        + " m of cable" + (withoutRun > 0 ? "; " + withoutRun + (withoutRun == 1 ? " has" : " have") + " no cable yet (add_run "
            + "from it, without \"to\" to go home to the media panel)" : ""));
    if (hardWired > 0) {
      table.remarks.add(hardWired + (hardWired == 1 ? " smoke alarm is" : " smoke alarms are") + " wired at 120 V (\"120 V, interconnect\"): on a "
          + "circuit of a panel or fed by a power cable, counted with the devices of that circuit in the panel schedule; "
          + "power cables aren't listed here but in the materials");
    }
    for (Map.Entry<String, double []> entry : homeRuns.entrySet()) {
      table.remarks.add("Media panel " + entry.getKey() + ": " + (int)entry.getValue() [0]
          + ((int)entry.getValue() [0] == 1 ? " cable comes home, " : " cables come home, ") + format(entry.getValue() [1] / 100) + " m");
    }
    if (homeRuns.isEmpty()) {
      table.remarks.add("No structured media panel: add_device with \"type\":\"media_panel\" places the head end the cables go home to");
    }
    return table;
  }
}

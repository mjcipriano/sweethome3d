/*
 * HomeVisitActions.java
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;

/**
 * What a visitor may change in a home from inside it: the door, the window, the switch, the light or
 * the piece with states they look at, which a key of the visit puts in its next state. Each change
 * is made by the command that already makes it (<code>open_door</code>, <code>modify_furniture</code>,
 * <code>set_state</code>, <code>set_device_state</code>), in one undo step named after the piece.
 * @author Sweet Home 3D
 */
public final class HomeVisitActions {
  /**
   * The property of a piece that tells what the key of the visit does on it: <code>none</code>, or a
   * JSON object with the names of its <code>cycle</code> and the <code>angle</code> its leaves open by.
   */
  public static final String ACTION_PROPERTY = "visitAction";
  /** The property of a home that gives how far a visitor reaches, in centimeters. */
  public static final String REACH_PROPERTY = "visitReach";
  /** How far a visitor reaches when the home doesn't tell it. */
  public static final float  DEFAULT_REACH = 250;
  /** The angle the leaves of a door open by. */
  public static final float  DEFAULT_ANGLE = 90;

  public static final String DOOR = "door";
  public static final String SLIDING_DOOR = "sliding_door";
  public static final String STATES = "states";
  public static final String SWITCH = "switch";
  public static final String LIGHT = "light";

  private static final List<String> OPENING_CYCLE = Collections.unmodifiableList(Arrays.asList("closed", "open"));
  private static final List<String> POWER_CYCLE = Collections.unmodifiableList(Arrays.asList("off", "on"));

  /**
   * A piece a visitor may change.
   */
  public static final class Target {
    private final HomePieceOfFurniture piece;
    private final String               kind;
    private final List<String>         cycle;
    private final String               current;
    private final float                angle;
    private float                      distance;

    private Target(HomePieceOfFurniture piece, String kind, List<String> cycle, String current, float angle) {
      this.piece = piece;
      this.kind = kind;
      this.cycle = cycle;
      this.current = current;
      this.angle = angle;
    }

    public HomePieceOfFurniture getPiece() {
      return this.piece;
    }

    /**
     * Returns {@link #DOOR}, {@link #SLIDING_DOOR}, {@link #STATES}, {@link #SWITCH} or {@link #LIGHT}.
     */
    public String getKind() {
      return this.kind;
    }

    /**
     * Returns the states the key goes through, in their order.
     */
    public List<String> getCycle() {
      return this.cycle;
    }

    /**
     * Returns the state the piece is in.
     */
    public String getCurrent() {
      return this.current;
    }

    /**
     * Returns the state the key puts the piece in.
     * @param backwards <code>true</code> for the previous state rather than the next one
     */
    public String getNext(boolean backwards) {
      int index = this.cycle.indexOf(this.current);
      if (index < 0) {
        return this.cycle.get(0);
      }
      int count = this.cycle.size();
      return this.cycle.get((index + (backwards ? count - 1 : 1)) % count);
    }

    /**
     * Returns the distance from the eyes of the visitor to the piece in centimeters.
     */
    public float getDistance() {
      return this.distance;
    }

    /**
     * Returns what the key does, as <code>open Front door</code> or <code>TV down</code>.
     */
    public String getLabel(boolean backwards) {
      String name = this.piece.getName() != null && this.piece.getName().trim().length() > 0
          ? this.piece.getName().trim() : "piece";
      String next = getNext(backwards);
      if (DOOR.equals(this.kind) || SLIDING_DOOR.equals(this.kind)) {
        return ("open".equals(next) ? "open " : "close ") + name;
      } else if (SWITCH.equals(this.kind)) {
        return "lights " + next + ", " + name;
      } else {
        return name + " " + next;
      }
    }
  }

  private final Home                     home;
  private final AssistantCommandExecutor executor;
  /** Whether the models read so far have leaves on hinges. */
  private final Map<Content, Boolean>    hingedModels = new WeakHashMap<Content, Boolean>();
  /** The state the pieces changed during a visit were in before it, when they are to be put back. */
  private Map<HomePieceOfFurniture, Object []> visitStates;

  /**
   * Creates the actions of the visitors of <code>home</code>, run by <code>executor</code>.
   */
  public HomeVisitActions(Home home, AssistantCommandExecutor executor) {
    this.home = home;
    this.executor = executor;
  }

  /**
   * Returns how far a visitor of a home reaches, in centimeters.
   */
  public static float getReach(Home home) {
    String reach = home.getProperty(REACH_PROPERTY);
    if (reach != null) {
      try {
        float value = Float.parseFloat(reach);
        if (value > 0) {
          return value;
        }
      } catch (NumberFormatException ex) {
        // The default reach
      }
    }
    return DEFAULT_REACH;
  }

  /**
   * Returns what was set on a piece by <code>set_visit_action</code>: <code>none</code>, a map with
   * <code>cycle</code> and <code>angle</code>, or <code>null</code>.
   */
  static Object getSetting(HomePieceOfFurniture piece) {
    String text = piece.getProperty(ACTION_PROPERTY);
    if (text == null) {
      return null;
    } else if ("none".equals(text)) {
      return text;
    }
    try {
      Object parsed = JSONParser.parse(text);
      return parsed instanceof Map ? parsed : null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns the states the key may go through on a piece left as it is: the ones a
   * <code>cycle</code> may name.
   */
  public List<String> getDefaultCycle(HomePieceOfFurniture piece) {
    String kind = getKind(piece);
    return kind == null ? Collections.<String>emptyList()
        : STATES.equals(kind) ? HomeFurnitureStates.getStateNames(piece)
        : DOOR.equals(kind) || SLIDING_DOOR.equals(kind) ? OPENING_CYCLE : POWER_CYCLE;
  }

  private String getKind(HomePieceOfFurniture piece) {
    AssistantSymbols.Type type = AssistantDeviceCommands.getType(piece);
    if (type != null && AssistantDevices.isSwitch(type)) {
      return SWITCH;
    } else if (HomeFurnitureStates.getStateNames(piece).size() >= 2) {
      return STATES;
    } else if (piece instanceof HomeDoorOrWindow) {
      String slidingType = getSlidingType(piece);
      if (slidingType != null) {
        return SLIDING_DOOR;
      }
      return isHinged(piece) ? DOOR : null;
    } else if (piece instanceof HomeLight) {
      return LIGHT;
    }
    return null;
  }

  /**
   * Returns the type of a door made to slide or to fold by <code>add_door_or_window</code>, or <code>null</code>.
   */
  private static String getSlidingType(HomePieceOfFurniture piece) {
    Map<String, Object> style = getDoorStyle(piece);
    Object type = style != null ? style.get("type") : null;
    return type != null && !"swing".equals(type) ? type.toString() : null;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> getDoorStyle(HomePieceOfFurniture piece) {
    String style = piece.getProperty(AssistantDoorStyles.STYLE_PROPERTY);
    if (style != null) {
      try {
        Object parsed = JSONParser.parse(style);
        if (parsed instanceof Map) {
          return (Map<String, Object>)parsed;
        }
      } catch (RuntimeException ex) {
        // No style
      }
    }
    return null;
  }

  private boolean isHinged(HomePieceOfFurniture piece) {
    Content model = piece.getModel();
    AssistantCommandExecutor.ModelInspector inspector = this.executor.getModelInspector();
    if (model == null || inspector == null) {
      return false;
    }
    Boolean hinged = this.hingedModels.get(model);
    if (hinged == null) {
      try {
        hinged = Boolean.valueOf(inspector.getOpening(model, piece.getModelRotation(), piece.getModelTransformations(), 0).hingeCount > 0);
      } catch (Exception ex) {
        hinged = Boolean.FALSE;
      }
      this.hingedModels.put(model, hinged);
    }
    return hinged.booleanValue();
  }

  /**
   * Returns what a visitor may change in <code>piece</code>, or <code>null</code> if the key does nothing on it.
   */
  public Target getTarget(HomePieceOfFurniture piece) {
    Object setting = getSetting(piece);
    if ("none".equals(setting)) {
      return null;
    }
    String kind = getKind(piece);
    if (kind == null) {
      return null;
    }
    List<String> cycle = getDefaultCycle(piece);
    float angle = DEFAULT_ANGLE;
    if (setting instanceof Map) {
      Map<?, ?> map = (Map<?, ?>)setting;
      if (map.get("cycle") instanceof List) {
        // The states of the cycle that the piece still has
        List<String> chosen = new ArrayList<String>();
        for (Object name : (List<?>)map.get("cycle")) {
          for (String state : cycle) {
            if (state.equalsIgnoreCase(String.valueOf(name)) && !chosen.contains(state)) {
              chosen.add(state);
            }
          }
        }
        cycle = chosen;
      }
      if (map.get("angle") instanceof Number) {
        angle = ((Number)map.get("angle")).floatValue();
      }
    }
    if (cycle.size() < 2) {
      return null;
    }
    return new Target(piece, kind, cycle, getCurrent(piece, kind), angle);
  }

  private String getCurrent(HomePieceOfFurniture piece, String kind) {
    if (STATES.equals(kind)) {
      return HomeFurnitureStates.getCurrentState(piece);
    } else if (DOOR.equals(kind)) {
      return piece.getProperty(AssistantSceneCommands.OPENING_ANGLE_PROPERTY) != null ? "open" : "closed";
    } else if (SLIDING_DOOR.equals(kind)) {
      return getSlidingOpening(piece) >= 0.5f ? "open" : "closed";
    } else if (LIGHT.equals(kind)) {
      return ((HomeLight)piece).getPower() > 0 ? "on" : "off";
    } else {
      // A switch shows what its lights do: the other switch of a three-way pair may have turned them on
      boolean lights = false;
      boolean lit = false;
      for (HomePieceOfFurniture light : this.executor.getDeviceCommands().getControlled(piece)) {
        if (light instanceof HomeLight) {
          lights = true;
          lit |= ((HomeLight)light).getPower() > 0;
        }
      }
      return (lights ? lit : "on".equals(piece.getProperty(AssistantDeviceCommands.STATE_PROPERTY))) ? "on" : "off";
    }
  }

  private static float getSlidingOpening(HomePieceOfFurniture piece) {
    Map<String, Object> style = getDoorStyle(piece);
    return style != null && style.get("open") instanceof Number ? ((Number)style.get("open")).floatValue() : 0;
  }

  private static float getOpeningAngle(HomePieceOfFurniture piece) {
    String angle = piece.getProperty(AssistantSceneCommands.OPENING_ANGLE_PROPERTY);
    if (angle != null) {
      try {
        return Float.parseFloat(angle);
      } catch (NumberFormatException ex) {
        // Closed
      }
    }
    return 0;
  }

  // ---- What the visitor looks at ----

  /**
   * Returns the direction a camera looks in: x and y in the plan, z upward.
   */
  static double [] getDirection(Camera camera) {
    double cosPitch = Math.cos(camera.getPitch());
    return new double [] {-Math.sin(camera.getYaw()) * cosPitch, Math.cos(camera.getYaw()) * cosPitch, -Math.sin(camera.getPitch())};
  }

  /**
   * Returns the distance at which a ray enters the box of a piece, or -1 if it misses it.
   */
  private static double getDistance(HomePieceOfFurniture piece, double x, double y, double z, double [] direction) {
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    // The ray in the directions of the piece
    double dx = x - piece.getX();
    double dy = y - piece.getY();
    double [] origin = {dx * cos + dy * sin, -dx * sin + dy * cos, z};
    double [] ray = {direction [0] * cos + direction [1] * sin, -direction [0] * sin + direction [1] * cos, direction [2]};
    float base = piece.getGroundElevation();
    // A few centimeters around what is thin, as a switch on its wall
    double margin = 3;
    double [] lower = {-piece.getWidth() / 2 - margin, -piece.getDepth() / 2 - margin, base - margin};
    double [] upper = {piece.getWidth() / 2 + margin, piece.getDepth() / 2 + margin, base + piece.getHeight() + margin};
    double near = 0;
    double far = Double.MAX_VALUE;
    for (int i = 0; i < 3; i++) {
      if (Math.abs(ray [i]) < 1E-9) {
        if (origin [i] < lower [i] || origin [i] > upper [i]) {
          return -1;
        }
      } else {
        double t1 = (lower [i] - origin [i]) / ray [i];
        double t2 = (upper [i] - origin [i]) / ray [i];
        near = Math.max(near, Math.min(t1, t2));
        far = Math.min(far, Math.max(t1, t2));
        if (near > far) {
          return -1;
        }
      }
    }
    return near;
  }

  /**
   * Returns the distance at which a ray enters a wall, or -1 if it misses it or starts in it.
   */
  private static double getDistance(Wall wall, float defaultHeight, double x, double y, double z, double [] direction) {
    float [][] points = wall.getPoints();
    double nearest = -1;
    int crossings = 0;
    for (int i = 0; i < points.length; i++) {
      float [] start = points [i];
      float [] end = points [(i + 1) % points.length];
      double ex = end [0] - start [0];
      double ey = end [1] - start [1];
      double denominator = direction [0] * ey - direction [1] * ex;
      if (Math.abs(denominator) > 1E-9) {
        double t = ((start [0] - x) * ey - (start [1] - y) * ex) / denominator;
        double s = ((start [0] - x) * direction [1] - (start [1] - y) * direction [0]) / denominator;
        if (t >= 0 && s >= 0 && s <= 1) {
          crossings++;
          if (nearest < 0 || t < nearest) {
            nearest = t;
          }
        }
      }
    }
    if (crossings % 2 == 1) {
      // From inside the wall
      return -1;
    }
    if (nearest >= 0) {
      Level level = wall.getLevel();
      double base = level != null ? level.getElevation() : 0;
      Float wallHeight = wall.getHeight();
      double top = base + (wallHeight != null ? wallHeight.floatValue() : defaultHeight);
      double height = z + direction [2] * nearest;
      if (height < base || height > top) {
        return -1;
      }
    }
    return nearest;
  }

  private static void collect(List<HomePieceOfFurniture> furniture, List<HomePieceOfFurniture> pieces) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof HomeFurnitureGroup && HomeFurnitureStates.getStateNames(piece).size() < 2) {
        collect(((HomeFurnitureGroup)piece).getFurniture(), pieces);
      } else {
        pieces.add(piece);
      }
    }
  }

  private boolean isAtVisitedLevel(HomePieceOfFurniture piece) {
    Level selectedLevel = this.home.getSelectedLevel();
    Level level = piece.getLevel();
    return level == null || selectedLevel == null || level == selectedLevel
        || level.isViewable() && level.getElevation() == selectedLevel.getElevation();
  }

  /**
   * Returns the piece that a visitor at the place of <code>camera</code> looks at and may change:
   * the nearest one under the center of the view within <code>reach</code> centimeters that no wall
   * hides, or <code>null</code>.
   */
  public Target findTarget(Camera camera, float reach) {
    double x = camera.getX();
    double y = camera.getY();
    double z = camera.getZ();
    double [] direction = getDirection(camera);
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    // The distances of what the visitor looks at, nearest first
    List<Object []> hits = new ArrayList<Object []>();
    List<Double> openings = new ArrayList<Double>();
    for (HomePieceOfFurniture piece : pieces) {
      if (piece.isVisible() && isAtVisitedLevel(piece)) {
        double distance = getDistance(piece, x, y, z, direction);
        if (distance >= 0 && distance <= reach) {
          hits.add(new Object [] {piece, Double.valueOf(distance)});
          if (piece instanceof HomeDoorOrWindow) {
            openings.add(Double.valueOf(distance));
          }
        }
      }
    }
    if (hits.isEmpty()) {
      return null;
    }
    // The first wall on the way, but through its doors and its windows
    double wallDistance = Double.MAX_VALUE;
    Level selectedLevel = this.home.getSelectedLevel();
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() == null || selectedLevel == null || wall.getLevel() == selectedLevel) {
        double distance = getDistance(wall, this.home.getWallHeight(), x, y, z, direction);
        if (distance >= 0 && distance < wallDistance) {
          boolean opening = false;
          for (Double openingDistance : openings) {
            opening |= Math.abs(openingDistance.doubleValue() - distance) <= wall.getThickness() + 10;
          }
          if (!opening) {
            wallDistance = distance;
          }
        }
      }
    }
    Collections.sort(hits, new java.util.Comparator<Object []>() {
        public int compare(Object [] hit1, Object [] hit2) {
          return Double.compare(((Double)hit1 [1]).doubleValue(), ((Double)hit2 [1]).doubleValue());
        }
      });
    for (Object [] hit : hits) {
      double distance = ((Double)hit [1]).doubleValue();
      // What is on a wall is a little in it
      if (distance > wallDistance + 10) {
        break;
      }
      Target target = getTarget((HomePieceOfFurniture)hit [0]);
      if (target != null) {
        target.distance = (float)distance;
        return target;
      }
    }
    return null;
  }

  /**
   * Returns the closed door or window that stops a visitor who walks from a point to an other one, or
   * <code>null</code>. Only the doors and the windows that the visitor may open stop anyone.
   */
  public HomePieceOfFurniture getClosedDoorBetween(float x1, float y1, float x2, float y2) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    java.awt.geom.Line2D step = new java.awt.geom.Line2D.Float(x1, y1, x2, y2);
    for (HomePieceOfFurniture piece : pieces) {
      // Doors only: a window isn't walked through, open or not
      if (piece instanceof HomeDoorOrWindow && piece.isVisible() && isAtVisitedLevel(piece)
          && piece.getElevation() < 10 && piece.getHeight() > 150) {
        float [][] points = piece.getPoints();
        boolean crossed = false;
        for (int i = 0; i < points.length && !crossed; i++) {
          float [] start = points [i];
          float [] end = points [(i + 1) % points.length];
          crossed = step.intersectsLine(start [0], start [1], end [0], end [1]);
        }
        if (crossed && !piece.containsPoint(x1, y1, 0)) {
          Target target = getTarget(piece);
          if (target != null && "closed".equals(target.getCurrent())) {
            return piece;
          }
        }
      }
    }
    return null;
  }

  // ---- Changing a piece ----

  private static Map<String, Object> command(String action, Object... fields) {
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", action);
    for (int i = 0; i + 1 < fields.length; i += 2) {
      command.put((String)fields [i], fields [i + 1]);
    }
    return command;
  }

  /**
   * Returns the command that puts the piece of a target in a state.
   * @param share how much of the way a door has gone, from 0 to 1: the steps of an animation
   */
  private Map<String, Object> getCommand(Target target, String state, float share) {
    HomeItemIds.ensureIds(this.home);
    HomePieceOfFurniture piece = target.getPiece();
    List<String> ids = Collections.singletonList(HomeItemIds.getId(piece));
    if (DOOR.equals(target.getKind())) {
      float start = getOpeningAngle(piece);
      float end = "open".equals(state) ? target.angle : 0;
      float angle = start + (end - start) * share;
      return Math.abs(angle) < 0.01f ? command("open_door", "ids", ids, "open", Boolean.FALSE)
          : command("open_door", "ids", ids, "angle", Float.valueOf(angle));
    } else if (SLIDING_DOOR.equals(target.getKind())) {
      float start = getSlidingOpening(piece);
      float end = "open".equals(state) ? 1 : 0;
      return command("modify_furniture", "ids", ids, "open", Float.valueOf(Math.round((start + (end - start) * share) * 100) / 100f));
    } else if (STATES.equals(target.getKind())) {
      return command("set_state", "ids", ids, "state", state);
    } else {
      return command("set_device_state", "ids", ids, "on", Boolean.valueOf("on".equals(state)));
    }
  }

  /**
   * Returns the commands that put the piece of a target in its next state, one list for each picture
   * of the change: a door turns or slides in <code>stepCount</code> steps, the other pieces change at once.
   */
  public List<Map<String, Object>> getSteps(Target target, boolean backwards, int stepCount) {
    String next = target.getNext(backwards);
    List<Map<String, Object>> steps = new ArrayList<Map<String, Object>>();
    boolean door = DOOR.equals(target.getKind()) || SLIDING_DOOR.equals(target.getKind());
    int count = door ? Math.max(1, stepCount) : 1;
    for (int i = 1; i <= count; i++) {
      steps.add(getCommand(target, next, (float)i / count));
    }
    return steps;
  }

  /**
   * Returns the command that puts the piece of a target in one of the states of its cycle at once.
   */
  List<Map<String, Object>> getSteps(Target target, String state) {
    return Collections.singletonList(getCommand(target, state, 1));
  }

  /**
   * Returns the name of the undo step of a change, as <code>Open Front door</code>.
   */
  public static String getStepName(Target target, boolean backwards) {
    String label = target.getLabel(backwards);
    return label.substring(0, 1).toUpperCase(Locale.ENGLISH) + label.substring(1);
  }

  /**
   * Runs commands and returns what they answer.
   */
  public String run(List<Map<String, Object>> commands) {
    Map<String, Object> request = new LinkedHashMap<String, Object>();
    request.put("commands", new ArrayList<Object>(commands));
    return this.executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
  }

  /**
   * Puts the piece of a target in its next state at once, in one undo step named after the piece.
   * @return what the key did, as <code>open Front door</code>
   */
  public String use(Target target, boolean backwards) {
    String label = target.getLabel(backwards);
    remember(target);
    boolean group = this.executor.beginGroup(getStepName(target, backwards));
    try {
      run(getSteps(target, backwards, 1));
    } finally {
      if (group) {
        this.executor.endGroup();
      }
    }
    return label;
  }

  /**
   * Starts the undo step of a change made in a few steps, to run with {@link #run(List)} then to end
   * with {@link #endUse(boolean)}.
   * @return <code>true</code> if the step was started
   */
  public boolean beginUse(Target target, boolean backwards) {
    remember(target);
    return this.executor.beginGroup(getStepName(target, backwards));
  }

  public void endUse(boolean begun) {
    if (begun) {
      this.executor.endGroup();
    }
  }

  // ---- A visit that leaves the home as it was ----

  /**
   * Starts to keep the state of the pieces that the visitor changes, to put them back with {@link #resetVisit()}.
   */
  public void beginVisit() {
    this.visitStates = new LinkedHashMap<HomePieceOfFurniture, Object []>();
  }

  /**
   * Returns <code>true</code> if the state of the pieces that the visitor changes is kept.
   */
  public boolean isVisitRecorded() {
    return this.visitStates != null;
  }

  private void remember(Target target) {
    if (this.visitStates != null && !this.visitStates.containsKey(target.getPiece())) {
      this.visitStates.put(target.getPiece(), new Object [] {target.getCurrent(),
          Float.valueOf(DOOR.equals(target.getKind()) ? getOpeningAngle(target.getPiece()) : 0)});
    }
  }

  /**
   * Puts the pieces changed since {@link #beginVisit()} back in the state they were in, in one undo step,
   * and stops keeping their state.
   * @return the count of pieces put back
   */
  public int resetVisit() {
    Map<HomePieceOfFurniture, Object []> states = this.visitStates;
    this.visitStates = null;
    if (states == null) {
      return 0;
    }
    List<Map<String, Object>> commands = new ArrayList<Map<String, Object>>();
    List<HomePieceOfFurniture> homeFurniture = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), homeFurniture);
    for (Map.Entry<HomePieceOfFurniture, Object []> entry : states.entrySet()) {
      HomePieceOfFurniture piece = entry.getKey();
      String state = (String)entry.getValue() [0];
      if (!homeFurniture.contains(piece) || state == null) {
        continue;
      }
      String kind = getKind(piece);
      if (kind == null || state.equals(getCurrent(piece, kind))) {
        continue;
      }
      // Whatever the cycle of the piece is now
      float angle = ((Float)entry.getValue() [1]).floatValue();
      commands.add(getCommand(new Target(piece, kind, Collections.<String>emptyList(), null,
          Math.abs(angle) > 0.01f ? angle : DEFAULT_ANGLE), state, 1));
    }
    if (!commands.isEmpty()) {
      boolean group = this.executor.beginGroup("Reset the visit");
      try {
        run(commands);
      } finally {
        if (group) {
          this.executor.endGroup();
        }
      }
    }
    return commands.size();
  }
}

/*
 * HomeFurnitureStates.java 29 nov. 2026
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
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomeMaterial;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.HomeTexture;
import com.eteks.sweethome3d.model.TextureImage;
import com.eteks.sweethome3d.model.Transformation;
import com.eteks.sweethome3d.tools.ResourceURLContent;
import com.eteks.sweethome3d.tools.URLContent;

/**
 * The states of a piece of furniture: the shapes it may take, as a recliner closed or reclined,
 * a table folded or open, a sofa or the bed it turns into. A state has a name and is of one of two kinds:
 * <ul><li>a <em>pose</em>, the model of the piece with a set of transformations of its parts
 * (the hinges and the rails of the models made with them);</li>
 * <li>a <em>model</em>, another 3D model with its own rotation, size and materials.</li></ul>
 * The current state of a piece is the one its usual fields describe (model, rotation, size, place,
 * transformations, materials), so a program that knows nothing of states shows the piece as it is.
 * The other states are stored in properties of the piece, the models as contents saved with the home:
 * <ul><li><code>com.eteks.sweethome3d.states</code>: the names of the states, separated by commas;</li>
 * <li><code>com.eteks.sweethome3d.state</code>: the name of the current one;</li>
 * <li><code>com.eteks.sweethome3d.state.<i>name</i>.kind</code>: <code>pose</code> or <code>model</code>;</li>
 * <li><code>...state.<i>name</i>.model</code>, <code>.icon</code>, <code>.planIcon</code>: contents;</li>
 * <li><code>...state.<i>name</i>.modelRotation</code>: 9 numbers;</li>
 * <li><code>...state.<i>name</i>.size</code>: width, depth and height;</li>
 * <li><code>...state.<i>name</i>.anchor</code>: the side of the piece that keeps its place when its size changes,
 * followed after a comma by <code>bottom</code>, <code>top</code> or <code>middle</code> when it isn't its bottom
 * that keeps its elevation (<code>back,top</code>);</li>
 * <li><code>...state.<i>name</i>.move</code>: how far the piece is in this state from its place of reference, toward
 * its right, its front and the top (<code>0,0,71.1</code>);</li>
 * <li><code>...state.<i>name</i>.turn</code>: the degrees added to the angle of the piece in this state;</li>
 * <li><code>...state.<i>name</i>.tilt</code>: the degrees added in this state to the pitch and to the roll of a
 * piece that can be turned around a horizontal axis (<code>-15,0</code>);</li>
 * <li><code>...state.<i>name</i>.fixed</code>: <code>place</code> and / or <code>elevation</code>, when the piece goes
 * in this state to a place of the plan or an elevation that don't follow the piece, given by
 * <code>...state.<i>name</i>.place</code> (x, y and angle in degrees) and <code>...state.<i>name</i>.elevation</code>;</li>
 * <li><code>...state.<i>name</i>.cutOut</code>: what the piece cuts in floors and ceilings in this state, when the piece
 * or one of its states cuts something: its cut out shape or <code>none</code>, then the heights, the parts and the
 * volumes of its opening, separated by <code> ## </code>;</li>
 * <li><code>...state.<i>name</i>.offset</code>: where the center of a pose is from the one of the model at rest;</li>
 * <li><code>...state.<i>name</i>.modelTransformations</code>: <code>name:12 numbers</code> separated by semicolons;</li>
 * <li><code>...state.<i>name</i>.modelMaterials</code>: the materials changed in this state, at JSON format,
 * with the images of their textures in <code>...state.<i>name</i>.materialImage<i>N</i></code>.</li></ul>
 * A furniture library gives the same properties without the prefix <code>com.eteks.sweethome3d.</code>
 * (<code>states#3=closed,reclined</code>, <code>state.reclined.model#3:CONTENT=...</code>).
 * @author Sweet Home 3D contributors
 */
public final class HomeFurnitureStates {
  private static final String PREFIX = "com.eteks.sweethome3d.";
  /** The property of a piece that lists the names of its states. */
  public static final String STATES_PROPERTY = PREFIX + "states";
  /** The property of a piece that names its current state. */
  public static final String STATE_PROPERTY = PREFIX + "state";
  /**
   * The property of a piece that tells where the center of the pose it shows is from the one of its model
   * at rest, written by the commands that pose it: <code>right,front,up|transformations</code>.
   */
  public static final String SHOWN_OFFSET_PROPERTY = PREFIX + "shownPoseOffset";
  /**
   * The property of a piece in a state with a fixed place that tells where it was in the state it came from,
   * to go back there: <code>x,y,angle,state</code>.
   */
  public static final String BASE_PLACE_PROPERTY = PREFIX + "stateBasePlace";
  /** The same for a state with a fixed elevation: <code>elevation,state</code>. */
  public static final String BASE_ELEVATION_PROPERTY = PREFIX + "stateBaseElevation";
  /**
   * The property of a piece that tells where it was when it entered its current state:
   * <code>x,y,angle,elevation</code>.
   */
  public static final String ENTERED_PROPERTY = PREFIX + "stateEntered";
  /** The name given to the state a piece is in when its first other state is added. */
  public static final String DEFAULT_STATE = "default";
  public static final String KIND_POSE = "pose";
  public static final String KIND_MODEL = "model";
  /** The sides of a piece that may keep their place when its size changes. */
  public static final List<String> ANCHORS = Arrays.asList("center", "back", "front", "left", "right");
  /** The part of a piece that may keep its elevation when its height changes. */
  public static final List<String> VERTICAL_ANCHORS = Arrays.asList("bottom", "top", "middle");
  /** The largest count of states of a piece. */
  public static final int MAX_STATES = 24;

  private static final String [] FIELDS = {"kind", "model", "icon", "planIcon", "modelRotation", "size", "anchor", "offset",
      "modelTransformations", "modelMaterials", "modelFlags", "move", "turn", "tilt", "fixed", "place", "elevation", "cutOut"};
  private static final String MATERIAL_IMAGE = "materialImage";

  /** The states dropped from the pieces of a home when it was read. */
  private static final Map<Home, List<String>> LOST_STATES = new WeakHashMap<Home, List<String>>();

  private HomeFurnitureStates() {
    // Utility class
  }

  /**
   * A state of a piece: what its usual fields are, or will be, in this state.
   */
  public static final class State {
    public String            kind = KIND_POSE;
    /** The model of a state of kind model, or <code>null</code> for the model of the piece. */
    public Content           model;
    public Content           icon;
    public Content           planIcon;
    public float [][]        modelRotation;
    public float             width;
    public float             depth;
    public float             height;
    /** A value of {@link #ANCHORS}, or <code>null</code>. */
    public String            anchor;
    /** How far the center of a pose is from the one of its model at rest: toward the right, the front and the top of the piece. */
    public float []          offset;
    public Transformation [] modelTransformations;
    public HomeMaterial []   modelMaterials;
    public int               modelFlags;
    /** A value of {@link #VERTICAL_ANCHORS}, or <code>null</code> for the bottom. */
    public String            verticalAnchor;
    /** How far the piece is from its place of reference: toward its right, its front and the top, or <code>null</code>. */
    public float []          move;
    /** The degrees added to the angle of the piece. */
    public float             turn;
    /** The degrees added to the pitch of the piece. */
    public float             pitch;
    /** The degrees added to the roll of the piece. */
    public float             roll;
    /** <code>true</code> if the piece goes to {@link #place} in this state, wherever it was. */
    public boolean           fixedPlace;
    /** <code>true</code> if the piece goes to {@link #elevation} in this state, however high it was. */
    public boolean           fixedElevation;
    /** The abscissa, the ordinate and the angle in degrees of a fixed place. */
    public float []          place;
    /** The fixed elevation. */
    public Float             elevation;

    /**
     * Returns <code>true</code> if this state changes where the piece is.
     */
    public boolean hasPosition() {
      return this.fixedPlace || this.fixedElevation || this.turn != 0 || this.pitch != 0 || this.roll != 0
          || this.verticalAnchor != null
          || this.move != null && (this.move [0] != 0 || this.move [1] != 0 || this.move [2] != 0);
    }

    /**
     * Gives to this state the anchors and the position of an other one.
     */
    public void copyPosition(State state) {
      this.anchor = state.anchor;
      this.verticalAnchor = state.verticalAnchor;
      this.move = state.move != null ? state.move.clone() : null;
      this.turn = state.turn;
      this.pitch = state.pitch;
      this.roll = state.roll;
      this.fixedPlace = state.fixedPlace;
      this.fixedElevation = state.fixedElevation;
      this.place = state.place != null ? state.place.clone() : null;
      this.elevation = state.elevation;
    }
  }

  // ---- Names ----

  /**
   * Returns <code>true</code> if a text may name a state: letters, digits, <code>_</code> and
   * <code>-</code>, 40 characters at most.
   */
  public static boolean isValidName(String name) {
    return name != null && name.matches("[A-Za-z0-9_\\-]{1,40}");
  }

  /**
   * Returns the names of the states of a piece, the current one included, or an empty list.
   */
  public static List<String> getStateNames(HomePieceOfFurniture piece) {
    normalize(piece);
    String value = piece.getProperty(STATES_PROPERTY);
    List<String> names = new ArrayList<String>();
    if (value != null) {
      for (String name : value.split(",")) {
        name = name.trim();
        if (isValidName(name) && !names.contains(name)) {
          names.add(name);
        }
      }
    }
    return names;
  }

  /**
   * Returns the name of the state a piece is in, or <code>null</code> if it has no states.
   */
  public static String getCurrentState(HomePieceOfFurniture piece) {
    List<String> names = getStateNames(piece);
    if (names.isEmpty()) {
      return null;
    }
    String current = piece.getProperty(STATE_PROPERTY);
    return current != null && names.contains(current.trim()) ? current.trim() : names.get(0);
  }

  /**
   * Returns the name of a state of a piece written in any case, or <code>null</code>.
   */
  public static String findState(HomePieceOfFurniture piece, String name) {
    if (name != null) {
      for (String state : getStateNames(piece)) {
        if (state.equalsIgnoreCase(name.trim())) {
          return state;
        }
      }
    }
    return null;
  }

  private static String key(String state, String field) {
    return STATE_PROPERTY + "." + state + "." + field;
  }

  /**
   * Gives their full names to the properties of states that a furniture library wrote without prefix.
   */
  private static void normalize(HomePieceOfFurniture piece) {
    if (piece.getProperty(STATES_PROPERTY) != null || piece.getProperty("states") == null) {
      return;
    }
    for (String name : new ArrayList<String>(piece.getPropertyNames())) {
      if (name.equals("states") || name.equals("state") || name.startsWith("state.")) {
        Object value = piece.isContentProperty(name) ? (Object)piece.getContentProperty(name) : piece.getProperty(name);
        if (value instanceof URLContent && ((URLContent)value).isJAREntry() && !(value instanceof ResourceURLContent)) {
          // The model of a state in a library comes with the files beside it, as its materials and their images
          value = new ResourceURLContent(((URLContent)value).getURL(), true);
        } else if (value instanceof ResourceURLContent && !((ResourceURLContent)value).isMultiPartResource()) {
          value = new ResourceURLContent(((ResourceURLContent)value).getURL(), true);
        }
        piece.setProperty(name, (Object)null);
        piece.setProperty(PREFIX + name, value);
      }
    }
  }

  /**
   * Returns the properties that give its states to a piece in a furniture library, with the names such
   * a library uses: texts, and the models of the states that have their own as contents.
   * The materials changed in a state aren't kept.
   */
  public static Map<String, Object> getLibraryProperties(HomePieceOfFurniture piece) {
    Map<String, Object> properties = new LinkedHashMap<String, Object>();
    List<String> names = getStateNames(piece);
    if (names.isEmpty()) {
      return properties;
    }
    String current = getCurrentState(piece);
    List<String> kept = new ArrayList<String>();
    for (String name : names) {
      State state = name.equals(current) ? capture(piece, getStoredKind(piece, name)) : getStoredState(piece, name);
      if (state == null) {
        continue;
      }
      State stored = getStoredState(piece, name);
      if (stored != null) {
        state.copyPosition(stored);
        state.offset = name.equals(current) && !Arrays.equals(stored.modelTransformations, state.modelTransformations)
            ? null : stored.offset;
        // A place of the plan of a home means nothing in a library
        state.fixedPlace = false;
        state.place = null;
      }
      kept.add(name);
      String prefix = "state." + name + ".";
      properties.put(prefix + "kind", state.kind);
      properties.put(prefix + "size", format(state.width) + "," + format(state.depth) + "," + format(state.height));
      if (KIND_MODEL.equals(state.kind)) {
        // The model of the state shown is the one of the piece
        if (state.model != null && !name.equals(current)) {
          properties.put(prefix + "model", state.model);
        }
        if (state.modelRotation != null) {
          StringBuilder rotation = new StringBuilder();
          for (float [] row : state.modelRotation) {
            for (float value : row) {
              rotation.append(rotation.length() > 0 ? " " : "").append(format(value));
            }
          }
          properties.put(prefix + "modelRotation", rotation.toString());
        }
        if (state.modelFlags != 0) {
          properties.put(prefix + "modelFlags", String.valueOf(state.modelFlags));
        }
      }
      for (Map.Entry<String, String> property : getPositionProperties(state).entrySet()) {
        properties.put(prefix + property.getKey(), property.getValue());
      }
      if (state.offset != null) {
        properties.put(prefix + "offset", format(state.offset [0]) + "," + format(state.offset [1]) + "," + format(state.offset [2]));
      }
      if (state.modelTransformations != null && state.modelTransformations.length > 0) {
        properties.put(prefix + "modelTransformations", formatTransformations(state.modelTransformations));
      }
    }
    if (kept.size() < 2) {
      properties.clear();
      return properties;
    }
    StringBuilder text = new StringBuilder();
    for (String name : kept) {
      text.append(text.length() > 0 ? "," : "").append(name);
    }
    properties.put("states", text.toString());
    properties.put("state", current);
    return properties;
  }

  // ---- Reading and writing a state ----

  /**
   * Returns the state of a piece described by its usual fields.
   * @param kind the kind of the state
   */
  public static State capture(HomePieceOfFurniture piece, String kind) {
    State state = new State();
    state.kind = KIND_MODEL.equals(kind) ? KIND_MODEL : KIND_POSE;
    state.model = piece.getModel();
    state.icon = piece.getIcon();
    state.planIcon = piece.getPlanIcon();
    state.modelRotation = piece.getModelRotation();
    state.width = piece.getWidth();
    state.depth = piece.getDepth();
    state.height = piece.getHeight();
    state.modelTransformations = piece.getModelTransformations();
    state.modelMaterials = piece.getModelMaterials();
    state.modelFlags = piece.getModelFlags();
    return state;
  }

  /**
   * Returns a state stored in the properties of a piece, or <code>null</code> if it isn't complete:
   * a state without size, or a state of kind model whose model is missing.
   */
  public static State getStoredState(HomePieceOfFurniture piece, String name) {
    normalize(piece);
    State state = new State();
    state.kind = KIND_MODEL.equals(piece.getProperty(key(name, "kind"))) ? KIND_MODEL : KIND_POSE;
    float [] size = parseFloats(piece.getProperty(key(name, "size")), 3);
    if (size == null || !(size [0] > 0) || !(size [1] > 0) || !(size [2] > 0)) {
      return null;
    }
    state.width = size [0];
    state.depth = size [1];
    state.height = size [2];
    if (KIND_MODEL.equals(state.kind)) {
      state.model = piece.isContentProperty(key(name, "model")) ? piece.getContentProperty(key(name, "model")) : null;
      if (state.model == null) {
        return null;
      }
      state.icon = piece.isContentProperty(key(name, "icon")) ? piece.getContentProperty(key(name, "icon")) : null;
      state.planIcon = piece.isContentProperty(key(name, "planIcon")) ? piece.getContentProperty(key(name, "planIcon")) : null;
      float [] rotation = parseFloats(piece.getProperty(key(name, "modelRotation")), 9);
      state.modelRotation = rotation == null
          ? new float [][] {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}
          : new float [][] {{rotation [0], rotation [1], rotation [2]}, {rotation [3], rotation [4], rotation [5]},
                            {rotation [6], rotation [7], rotation [8]}};
      state.modelMaterials = parseMaterials(piece, name);
      try {
        state.modelFlags = piece.getProperty(key(name, "modelFlags")) != null
            ? Integer.parseInt(piece.getProperty(key(name, "modelFlags")).trim()) : 0;
      } catch (NumberFormatException ex) {
        state.modelFlags = 0;
      }
    }
    String [] anchors = parseAnchors(piece.getProperty(key(name, "anchor")));
    if (anchors != null) {
      state.anchor = anchors [0];
      state.verticalAnchor = anchors [1];
    }
    state.offset = parseFloats(piece.getProperty(key(name, "offset")), 3);
    state.move = parseFloats(piece.getProperty(key(name, "move")), 3);
    float [] turn = parseFloats(piece.getProperty(key(name, "turn")), 1);
    state.turn = turn != null ? turn [0] : 0;
    float [] tilt = parseFloats(piece.getProperty(key(name, "tilt")), 2);
    state.pitch = tilt != null ? tilt [0] : 0;
    state.roll = tilt != null ? tilt [1] : 0;
    String fixed = piece.getProperty(key(name, "fixed"));
    if (fixed != null) {
      List<String> groups = Arrays.asList(fixed.trim().toLowerCase(Locale.ENGLISH).split("\\s*,\\s*"));
      state.place = parseFloats(piece.getProperty(key(name, "place")), 3);
      float [] elevation = parseFloats(piece.getProperty(key(name, "elevation")), 1);
      state.elevation = elevation != null ? Float.valueOf(elevation [0]) : null;
      state.fixedPlace = groups.contains("place") && state.place != null;
      state.fixedElevation = groups.contains("elevation") && state.elevation != null;
    }
    state.modelTransformations = parseTransformations(piece.getProperty(key(name, "modelTransformations")));
    return state;
  }

  /**
   * Stores a state in the properties of a piece, and adds its name to the names of its states.
   */
  public static void store(HomePieceOfFurniture piece, String name, State state) {
    normalize(piece);
    for (String propertyName : new ArrayList<String>(piece.getPropertyNames())) {
      if (propertyName.startsWith(key(name, ""))) {
        piece.setProperty(propertyName, (Object)null);
      }
    }
    piece.setProperty(key(name, "kind"), state.kind);
    piece.setProperty(key(name, "size"), format(state.width) + "," + format(state.depth) + "," + format(state.height));
    if (KIND_MODEL.equals(state.kind)) {
      piece.setProperty(key(name, "model"), state.model);
      piece.setProperty(key(name, "icon"), state.icon);
      piece.setProperty(key(name, "planIcon"), state.planIcon);
      if (state.modelRotation != null) {
        StringBuilder rotation = new StringBuilder();
        for (float [] row : state.modelRotation) {
          for (float value : row) {
            rotation.append(rotation.length() > 0 ? " " : "").append(format(value));
          }
        }
        piece.setProperty(key(name, "modelRotation"), rotation.toString());
      }
      storeMaterials(piece, name, state.modelMaterials);
      if (state.modelFlags != 0) {
        piece.setProperty(key(name, "modelFlags"), String.valueOf(state.modelFlags));
      }
    }
    if (state.offset != null) {
      piece.setProperty(key(name, "offset"), format(state.offset [0]) + "," + format(state.offset [1]) + "," + format(state.offset [2]));
    }
    if (state.modelTransformations != null && state.modelTransformations.length > 0) {
      piece.setProperty(key(name, "modelTransformations"), formatTransformations(state.modelTransformations));
    }
    for (Map.Entry<String, String> property : getPositionProperties(state).entrySet()) {
      piece.setProperty(key(name, property.getKey()), property.getValue());
    }
    List<String> names = getStateNames(piece);
    if (!names.contains(name)) {
      names.add(name);
      setStateNames(piece, names);
    }
  }

  private static void setStateNames(HomePieceOfFurniture piece, List<String> names) {
    StringBuilder text = new StringBuilder();
    for (String name : names) {
      text.append(text.length() > 0 ? "," : "").append(name);
    }
    piece.setProperty(STATES_PROPERTY, names.isEmpty() ? null : text.toString());
    if (names.isEmpty()) {
      piece.setProperty(STATE_PROPERTY, null);
    }
  }

  /**
   * Removes what is stored of a state of a piece. A piece left with one state has no states any more.
   */
  private static void removeStored(HomePieceOfFurniture piece, String name) {
    for (String propertyName : new ArrayList<String>(piece.getPropertyNames())) {
      if (propertyName.startsWith(key(name, ""))) {
        piece.setProperty(propertyName, (Object)null);
      }
    }
    List<String> names = getStateNames(piece);
    names.remove(name);
    if (names.size() <= 1) {
      for (String other : names) {
        for (String propertyName : new ArrayList<String>(piece.getPropertyNames())) {
          if (propertyName.startsWith(key(other, ""))) {
            piece.setProperty(propertyName, (Object)null);
          }
        }
      }
      names.clear();
      piece.setProperty(BASE_PLACE_PROPERTY, (String)null);
      piece.setProperty(BASE_ELEVATION_PROPERTY, (String)null);
      piece.setProperty(ENTERED_PROPERTY, (String)null);
    }
    setStateNames(piece, names);
  }

  // ---- Changing the states of a piece ----

  /**
   * Gives its first state to a piece: the one it is in, under <code>currentName</code>, is stored
   * and becomes its current state. Does nothing if the piece has states already.
   * @param kind the kind of this state
   */
  public static void ensureStates(HomePieceOfFurniture piece, String currentName, String kind) {
    if (getStateNames(piece).isEmpty()) {
      store(piece, currentName, capture(piece, kind));
      piece.setProperty(STATE_PROPERTY, currentName);
      setEntered(piece);
    }
  }

  /**
   * Adds a state to a piece, or replaces the one of the same name, without changing the state
   * the piece is in. The piece gets its first state from what it is, named <code>currentName</code>.
   * The poses of a piece are the ones of one model: once a piece has a state of kind model, each of its
   * states stores its model, a pose added later being a pose of the model the piece shows.
   * @throws IllegalArgumentException if the name isn't valid, if the piece has too many states,
   *           or if <code>name</code> is the state the piece is in
   */
  public static void addState(HomePieceOfFurniture piece, String name, State state, String currentName) {
    if (!isValidName(name)) {
      throw new IllegalArgumentException("the name of a state is made of letters, digits, _ and -, 40 at most");
    }
    ensureStates(piece, isValidName(currentName) && !currentName.equalsIgnoreCase(name) ? currentName
        : DEFAULT_STATE.equalsIgnoreCase(name) ? "initial" : DEFAULT_STATE, state.kind);
    String existing = findState(piece, name);
    if (existing != null && existing.equals(getCurrentState(piece))) {
      throw new IllegalArgumentException("\"" + existing + "\" is the state the piece is in: change the piece itself, or switch to another state first");
    }
    if (existing == null && getStateNames(piece).size() >= MAX_STATES) {
      throw new IllegalArgumentException("a piece has " + MAX_STATES + " states at most");
    }
    boolean modelStates = KIND_MODEL.equals(state.kind);
    for (String other : getStateNames(piece)) {
      modelStates |= KIND_MODEL.equals(getStoredKind(piece, other));
    }
    if (modelStates) {
      State shown = capture(piece, KIND_MODEL);
      for (String other : getStateNames(piece)) {
        State pose = KIND_MODEL.equals(getStoredKind(piece, other)) ? null : getStoredState(piece, other);
        if (pose != null) {
          store(piece, other, toModelState(pose, shown));
        }
      }
      if (!KIND_MODEL.equals(state.kind)) {
        state = toModelState(state, shown);
      }
    }
    store(piece, existing != null ? existing : name, state);
  }

  /**
   * Keeps the shape a piece shows as a state of its own, which becomes its current state. The state the
   * piece was in keeps the shape it had when the piece entered it: a piece posed by hand is saved under
   * a new name without losing the pose it came from. A piece without states gets its first one.
   * @throws IllegalArgumentException if the name isn't valid or if the piece has too many states
   */
  public static void saveShownAsState(HomePieceOfFurniture piece, String name) {
    if (!isValidName(name)) {
      throw new IllegalArgumentException("the name of a state is made of letters, digits, _ and -, 40 at most");
    }
    List<String> names = getStateNames(piece);
    String existing = findState(piece, name);
    if (existing == null && names.size() >= MAX_STATES) {
      throw new IllegalArgumentException("a piece has " + MAX_STATES + " states at most");
    }
    boolean modelStates = false;
    for (String other : names) {
      modelStates |= KIND_MODEL.equals(getStoredKind(piece, other));
    }
    State shown = capture(piece, modelStates ? KIND_MODEL : KIND_POSE);
    shown.offset = getShownOffset(piece);
    if (shown.offset == null && shown.modelTransformations == null) {
      shown.offset = new float [3];
    }
    saveShownAsState(piece, name, shown);
  }

  /**
   * Keeps what a piece shows and where it is as a state of its own, which becomes its current state.
   * The state the piece was in keeps the shape it had and the place where the piece entered it: the new
   * state is told from that place, so a piece moved by hand then kept under a new name goes back and
   * forth between the two places.
   * @param fixedPlace     <code>true</code> to keep the place of the plan itself, which won't follow the piece
   * @param fixedElevation <code>true</code> to keep the elevation itself
   * @return <code>false</code> if the place where the piece entered its state isn't known: the new state
   *           is then at the place of the state the piece was in
   * @throws IllegalArgumentException if the name isn't valid or if the piece has too many states
   */
  public static boolean savePlaceAsState(HomePieceOfFurniture piece, String name, boolean fixedPlace, boolean fixedElevation) {
    if (!isValidName(name)) {
      throw new IllegalArgumentException("the name of a state is made of letters, digits, _ and -, 40 at most");
    }
    List<String> names = getStateNames(piece);
    String existing = findState(piece, name);
    if (existing == null && names.size() >= MAX_STATES) {
      throw new IllegalArgumentException("a piece has " + MAX_STATES + " states at most");
    }
    String current = names.isEmpty() ? null : getCurrentState(piece);
    if (current != null && current.equals(existing)) {
      throw new IllegalArgumentException("\"" + existing + "\" is the state the piece is in already");
    }
    boolean modelStates = false;
    for (String other : names) {
      modelStates |= KIND_MODEL.equals(getStoredKind(piece, other));
    }
    State shown = capture(piece, modelStates ? KIND_MODEL : KIND_POSE);
    shown.offset = getShownOffset(piece);
    if (shown.offset == null && shown.modelTransformations == null) {
      shown.offset = new float [3];
    }
    State left = current != null ? getStoredState(piece, current) : null;
    float [] entered = getEnteredPlace(piece);
    boolean known = left != null && entered != null && !left.fixedPlace && !left.fixedElevation;
    if (left != null) {
      shown.anchor = left.anchor;
      shown.verticalAnchor = left.verticalAnchor;
      shown.move = left.move != null ? left.move.clone() : new float [3];
      shown.turn = left.turn;
      shown.pitch = left.pitch;
      shown.roll = left.roll;
    }
    if (known) {
      // Where the piece is now from where it entered its state, in the frame of the place of reference
      double referenceAngle = Math.toRadians(entered [2] - left.turn);
      double dx = piece.getX() - entered [0];
      double dy = piece.getY() - entered [1];
      float right = (float)(dx * Math.cos(referenceAngle) + dy * Math.sin(referenceAngle));
      shown.move [0] += piece.isModelMirrored() ? -right : right;
      shown.move [1] += (float)(-dx * Math.sin(referenceAngle) + dy * Math.cos(referenceAngle));
      shown.move [2] += piece.getElevation() - entered [3];
      float turn = (float)((Math.toDegrees(piece.getAngle()) - entered [2]) % 360);
      shown.turn += turn > 180 ? turn - 360 : turn < -180 ? turn + 360 : turn;
    }
    if (fixedPlace) {
      shown.fixedPlace = true;
      shown.place = new float [] {piece.getX(), piece.getY(), (float)Math.toDegrees(piece.getAngle())};
      shown.move [0] = shown.move [1] = 0;
      shown.turn = 0;
      if (current != null && entered != null) {
        piece.setProperty(BASE_PLACE_PROPERTY, format(entered [0]) + "," + format(entered [1]) + "," + format(entered [2])
            + "," + current);
      }
    }
    if (fixedElevation) {
      shown.fixedElevation = true;
      shown.elevation = Float.valueOf(piece.getElevation());
      shown.move [2] = 0;
      if (current != null && entered != null) {
        piece.setProperty(BASE_ELEVATION_PROPERTY, format(entered [3]) + "," + current);
      }
    }
    saveShownAsState(piece, name, shown);
    return known || fixedPlace && fixedElevation;
  }

  private static void saveShownAsState(HomePieceOfFurniture piece, String name, State shown) {
    String existing = findState(piece, name);
    store(piece, existing != null ? existing : name, shown);
    piece.setProperty(STATE_PROPERTY, existing != null ? existing : name);
    setEntered(piece);
  }

  /**
   * Tells where the center of the pose that a piece shows is from the one of its model at rest.
   */
  public static void setShownOffset(HomePieceOfFurniture piece, float [] offset) {
    piece.setProperty(SHOWN_OFFSET_PROPERTY, offset == null ? null
        : format(offset [0]) + "," + format(offset [1]) + "," + format(offset [2]) + "|"
          + (piece.getModelTransformations() != null ? formatTransformations(piece.getModelTransformations()) : ""));
  }

  /**
   * Returns where the center of the pose that a piece shows is from the one of its model at rest,
   * or <code>null</code> if the piece was posed since by something that didn't tell it.
   */
  private static float [] getShownOffset(HomePieceOfFurniture piece) {
    String value = piece.getProperty(SHOWN_OFFSET_PROPERTY);
    int separator = value != null ? value.indexOf('|') : -1;
    if (separator < 0) {
      return null;
    }
    String transformations = piece.getModelTransformations() != null ? formatTransformations(piece.getModelTransformations()) : "";
    return transformations.equals(value.substring(separator + 1)) ? parseFloats(value.substring(0, separator), 3) : null;
  }

  /**
   * Returns a pose as a state of kind model, with the model that a piece shows.
   */
  private static State toModelState(State pose, State shown) {
    State state = new State();
    state.kind = KIND_MODEL;
    state.model = shown.model;
    state.icon = shown.icon;
    state.planIcon = shown.planIcon;
    state.modelRotation = shown.modelRotation;
    state.modelMaterials = shown.modelMaterials;
    state.modelFlags = shown.modelFlags;
    state.width = pose.width;
    state.depth = pose.depth;
    state.height = pose.height;
    state.copyPosition(pose);
    state.offset = pose.offset;
    state.modelTransformations = pose.modelTransformations;
    return state;
  }

  /**
   * Removes a state of a piece. The piece never changes: when the state removed is the one it is in,
   * the first of its other states becomes its current state and takes the shape the piece shows.
   * @return <code>false</code> if the piece has no such state
   */
  public static boolean removeState(HomePieceOfFurniture piece, String name) {
    String state = findState(piece, name);
    if (state == null) {
      return false;
    }
    String current = getCurrentState(piece);
    if (state.equals(current)) {
      // The piece keeps its shape under the name of the next state, whose stored shape is forgotten
      List<String> names = getStateNames(piece);
      String next = names.get(names.indexOf(state) == 0 ? 1 : 0);
      State shown = capture(piece, getStoredKind(piece, state));
      State stored = getStoredState(piece, state);
      if (stored != null) {
        shown.anchor = stored.anchor;
        shown.offset = stored.offset;
      }
      // The piece stays where it is, as the state that takes its shape is told to be there
      State nextStored = getStoredState(piece, next);
      if (nextStored != null) {
        String anchor = shown.anchor;
        shown.copyPosition(nextStored);
        shown.anchor = anchor != null ? anchor : nextStored.anchor;
        if (shown.fixedPlace) {
          shown.place = new float [] {piece.getX(), piece.getY(), (float)Math.toDegrees(piece.getAngle())};
        }
        if (shown.fixedElevation) {
          shown.elevation = Float.valueOf(piece.getElevation());
        }
      }
      removeStored(piece, state);
      if (!getStateNames(piece).isEmpty()) {
        store(piece, next, shown);
        piece.setProperty(STATE_PROPERTY, next);
        if (!shown.fixedPlace) {
          piece.setProperty(BASE_PLACE_PROPERTY, (String)null);
        }
        if (!shown.fixedElevation) {
          piece.setProperty(BASE_ELEVATION_PROPERTY, (String)null);
        }
        setEntered(piece);
      }
    } else {
      removeStored(piece, state);
    }
    return true;
  }

  /**
   * Renames a state of a piece.
   * @throws IllegalArgumentException if the new name isn't valid or names another state
   */
  public static boolean renameState(HomePieceOfFurniture piece, String name, String newName) {
    String state = findState(piece, name);
    if (state == null) {
      return false;
    }
    if (!isValidName(newName)) {
      throw new IllegalArgumentException("the name of a state is made of letters, digits, _ and -, 40 at most");
    }
    String other = findState(piece, newName);
    if (other != null && !other.equals(state)) {
      throw new IllegalArgumentException("the piece has a state \"" + other + "\" already");
    }
    if (state.equals(newName)) {
      return true;
    }
    for (String propertyName : new ArrayList<String>(piece.getPropertyNames())) {
      if (propertyName.startsWith(key(state, ""))) {
        Object value = piece.isContentProperty(propertyName)
            ? (Object)piece.getContentProperty(propertyName) : piece.getProperty(propertyName);
        piece.setProperty(propertyName, (Object)null);
        piece.setProperty(key(newName, propertyName.substring(key(state, "").length())), value);
      }
    }
    boolean current = state.equals(getCurrentState(piece));
    List<String> names = getStateNames(piece);
    names.set(names.indexOf(state), newName);
    setStateNames(piece, names);
    if (current) {
      piece.setProperty(STATE_PROPERTY, newName);
    }
    for (String property : new String [] {BASE_PLACE_PROPERTY, BASE_ELEVATION_PROPERTY}) {
      String base = piece.getProperty(property);
      if (base != null && base.endsWith("," + state)) {
        piece.setProperty(property, base.substring(0, base.length() - state.length()) + newName);
      }
    }
    return true;
  }

  private static String getStoredKind(HomePieceOfFurniture piece, String name) {
    return KIND_MODEL.equals(piece.getProperty(key(name, "kind"))) ? KIND_MODEL : KIND_POSE;
  }

  /**
   * Puts a piece in one of its states: what the piece shows is stored back in the state it leaves,
   * then its model, rotation, size, transformations and materials become the ones of the state it
   * enters, and it moves to keep the anchored side where it was.
   * @return <code>false</code> if the piece has no such state, or if this state is incomplete
   */
  public static boolean setState(HomePieceOfFurniture piece, String name) {
    String target = findState(piece, name);
    if (target == null) {
      return false;
    }
    String current = getCurrentState(piece);
    if (target.equals(current)) {
      return true;
    }
    State next = getStoredState(piece, target);
    if (next == null) {
      return false;
    }
    State previous = getStoredState(piece, current);
    // What changed in the piece since it entered its state belongs to that state
    State shown = capture(piece, getStoredKind(piece, current));
    if (previous != null) {
      shown.copyPosition(previous);
      shown.offset = previous.modelTransformations == null && shown.modelTransformations == null
          || previous.modelTransformations != null && shown.modelTransformations != null
             && Arrays.equals(previous.modelTransformations, shown.modelTransformations)
                ? previous.offset : getShownOffset(piece);
    }
    // A fixed place follows the piece moved in its state
    if (shown.fixedPlace) {
      shown.place = new float [] {piece.getX(), piece.getY(), (float)Math.toDegrees(piece.getAngle())};
    }
    if (shown.fixedElevation) {
      shown.elevation = Float.valueOf(piece.getElevation());
    }
    store(piece, current, shown);
    storeCutOut(piece, current);
    enterState(piece, next, shown, current);
    applyCutOut(piece, target);
    piece.setProperty(STATE_PROPERTY, target);
    setEntered(piece);
    return true;
  }

  private static final String [] CUT_OUT_PROPERTIES = {AssistantCutOutCommands.CUT_OUT_BOTTOM_PROPERTY,
      AssistantCutOutCommands.CUT_OUT_TOP_PROPERTY, AssistantCutOutCommands.CUT_OUT_PARTS_PROPERTY,
      AssistantCutOutCommands.CUT_OUT_VOLUMES_PROPERTY};
  private static final String CUT_OUT_SEPARATOR = " ## ";

  /**
   * Keeps with a state what the piece cuts in floors and ceilings while it is in this state, if the piece
   * cuts something or if one of its states does: stairs folded away cut nothing, and cut again once unfolded.
   */
  private static void storeCutOut(HomePieceOfFurniture piece, String state) {
    boolean kept = piece.getStaircaseCutOutShape() != null;
    for (String name : getStateNames(piece)) {
      kept |= piece.getProperty(key(name, "cutOut")) != null;
    }
    if (!kept) {
      return;
    }
    StringBuilder text = new StringBuilder(piece.getStaircaseCutOutShape() != null ? piece.getStaircaseCutOutShape() : "none");
    for (String property : CUT_OUT_PROPERTIES) {
      text.append(CUT_OUT_SEPARATOR).append(piece.getProperty(property) != null ? piece.getProperty(property) : "");
    }
    piece.setProperty(key(state, "cutOut"), text.toString());
  }

  /**
   * Gives to a piece what it cuts in the state it enters, if this state keeps it.
   */
  private static void applyCutOut(HomePieceOfFurniture piece, String state) {
    String text = piece.getProperty(key(state, "cutOut"));
    if (text == null) {
      return;
    }
    String [] fields = text.split(CUT_OUT_SEPARATOR, -1);
    piece.setStaircaseCutOutShape("none".equals(fields [0].trim()) ? null : fields [0]);
    for (int i = 0; i < CUT_OUT_PROPERTIES.length; i++) {
      String value = i + 1 < fields.length && fields [i + 1].length() > 0 ? fields [i + 1] : null;
      piece.setProperty(CUT_OUT_PROPERTIES [i], value);
    }
  }

  /**
   * Returns a copy of a piece in an other of its states, or <code>null</code> if this state is incomplete.
   */
  public static HomePieceOfFurniture getPieceInState(HomePieceOfFurniture piece, String name) {
    HomePieceOfFurniture copy = piece.clone();
    return setState(copy, name) ? copy : null;
  }

  // ---- Position ----

  /**
   * Returns the anchors read from a text as <code>back</code>, <code>top</code> or <code>back,top</code>:
   * the horizontal one then the vertical one, each <code>null</code> if it isn't given.
   * @return <code>null</code> if the text is <code>null</code> or isn't made of anchors
   */
  public static String [] parseAnchors(String text) {
    if (text == null || text.trim().length() == 0) {
      return null;
    }
    String [] anchors = new String [2];
    for (String token : text.trim().toLowerCase(Locale.ENGLISH).split("[\\s,;+]+")) {
      if (ANCHORS.contains(token) && anchors [0] == null) {
        anchors [0] = token;
      } else if (VERTICAL_ANCHORS.contains(token) && anchors [1] == null) {
        anchors [1] = token;
      } else {
        return null;
      }
    }
    return anchors;
  }

  /**
   * Returns the properties that keep the anchors and the position of a state, without the name of the state.
   */
  private static Map<String, String> getPositionProperties(State state) {
    Map<String, String> properties = new LinkedHashMap<String, String>();
    if (state.anchor != null || state.verticalAnchor != null) {
      properties.put("anchor", state.anchor != null && state.verticalAnchor != null
          ? state.anchor + "," + state.verticalAnchor
          : state.anchor != null ? state.anchor : "center," + state.verticalAnchor);
    }
    if (state.move != null && (state.move [0] != 0 || state.move [1] != 0 || state.move [2] != 0)) {
      properties.put("move", format(state.move [0]) + "," + format(state.move [1]) + "," + format(state.move [2]));
    }
    if (state.turn != 0) {
      properties.put("turn", format(state.turn));
    }
    if (state.pitch != 0 || state.roll != 0) {
      properties.put("tilt", format(state.pitch) + "," + format(state.roll));
    }
    if (state.fixedPlace && state.place != null || state.fixedElevation && state.elevation != null) {
      properties.put("fixed", state.fixedPlace && state.place != null
          ? (state.fixedElevation && state.elevation != null ? "place,elevation" : "place") : "elevation");
      if (state.fixedPlace && state.place != null) {
        properties.put("place", format(state.place [0]) + "," + format(state.place [1]) + "," + format(state.place [2]));
      }
      if (state.fixedElevation && state.elevation != null) {
        properties.put("elevation", format(state.elevation.floatValue()));
      }
    }
    return properties;
  }

  private static void setEntered(HomePieceOfFurniture piece) {
    piece.setProperty(ENTERED_PROPERTY, format(piece.getX()) + "," + format(piece.getY()) + ","
        + format((float)Math.toDegrees(piece.getAngle())) + "," + format(piece.getElevation()));
  }

  /**
   * Returns the abscissa, the ordinate, the angle in degrees and the elevation a piece had when it entered
   * its state, or <code>null</code> if it isn't known.
   */
  public static float [] getEnteredPlace(HomePieceOfFurniture piece) {
    return parseFloats(piece.getProperty(ENTERED_PROPERTY), 4);
  }

  /**
   * Returns the numbers and the name of a state kept by a property as <code>number,...,state</code>.
   */
  private static Object [] getBase(HomePieceOfFurniture piece, String property, int count) {
    String value = piece.getProperty(property);
    int separator = value != null ? value.lastIndexOf(',') : -1;
    float [] numbers = separator > 0 ? parseFloats(value.substring(0, separator), count) : null;
    return numbers != null ? new Object [] {numbers, value.substring(separator + 1).trim()} : null;
  }

  /**
   * Returns how far a piece moves toward its right, its front and the top between two states, from the
   * centers of their poses or their anchors, and from where each one is from the place of reference.
   */
  private static float [] getShift(State next, State previous, boolean mirrored) {
    float dx;
    float dy;
    float dz = 0;
    if (next.offset != null && previous.offset != null
        && (!KIND_MODEL.equals(next.kind) && !KIND_MODEL.equals(previous.kind)
            || next.model != null && next.model.equals(previous.model))) {
      dx = next.offset [0] - previous.offset [0];
      dy = next.offset [1] - previous.offset [1];
      dz = next.offset [2] - previous.offset [2];
      if (mirrored) {
        dx = -dx;
      }
    } else {
      String anchor = next.anchor != null ? next.anchor : previous.anchor;
      float [] shift = getAnchorShift(anchor, next.width - previous.width, next.depth - previous.depth);
      dx = shift [0];
      dy = shift [1];
      String verticalAnchor = next.verticalAnchor != null ? next.verticalAnchor : previous.verticalAnchor;
      if ("top".equals(verticalAnchor)) {
        dz = previous.height - next.height;
      } else if ("middle".equals(verticalAnchor)) {
        dz = (previous.height - next.height) / 2;
      }
    }
    float [] nextMove = next.move != null ? next.move : new float [3];
    float [] previousMove = previous.move != null ? previous.move : new float [3];
    dx += (nextMove [0] - previousMove [0]) * (mirrored ? -1 : 1);
    dy += nextMove [1] - previousMove [1];
    dz += nextMove [2] - previousMove [2];
    return new float [] {dx, dy, dz};
  }

  /**
   * Gives a piece the model, the size and the pose of a state, and moves it:
   * <ul><li>between two states of a same model that know where their center is, by the distance between
   * these centers;</li>
   * <li>otherwise to keep in place the side told by the anchor of the state it enters or,
   * if it has none, by the one of the state it leaves. Without anchor its center stays in place, and
   * its bottom keeps its elevation;</li>
   * <li>then by the difference between the places of the two states from the place of reference, and
   * between the angles they add;</li>
   * <li>to its place or its elevation when the state it enters has a fixed one. The piece comes back from
   * there to where it was, as if it had been in the state it left to go there.</li></ul>
   * @param previous     the state the piece leaves, which its fields describe
   * @param previousName the name of that state
   */
  private static void enterState(HomePieceOfFurniture piece, State next, State previous, String previousName) {
    float x = piece.getX();
    float y = piece.getY();
    double angle = piece.getAngle();
    float elevation = piece.getElevation();
    // In the plan
    State planPrevious = previous;
    if (previous.fixedPlace) {
      Object [] base = getBase(piece, BASE_PLACE_PROPERTY, 3);
      planPrevious = base != null ? getStoredState(piece, (String)base [1]) : null;
      if (planPrevious != null) {
        x = ((float [])base [0]) [0];
        y = ((float [])base [0]) [1];
        angle = Math.toRadians(((float [])base [0]) [2]);
      }
    }
    if (next.fixedPlace) {
      if (!previous.fixedPlace) {
        piece.setProperty(BASE_PLACE_PROPERTY, format(x) + "," + format(y) + "," + format((float)Math.toDegrees(angle))
            + "," + previousName);
      }
      x = next.place [0];
      y = next.place [1];
      angle = Math.toRadians(next.place [2]);
    } else {
      piece.setProperty(BASE_PLACE_PROPERTY, (String)null);
      if (planPrevious != null && !planPrevious.fixedPlace) {
        float [] shift = getShift(next, planPrevious, piece.isModelMirrored());
        double referenceAngle = angle - Math.toRadians(planPrevious.turn);
        double cos = Math.cos(referenceAngle);
        double sin = Math.sin(referenceAngle);
        x = (float)(x + shift [0] * cos - shift [1] * sin);
        y = (float)(y + shift [0] * sin + shift [1] * cos);
        angle = referenceAngle + Math.toRadians(next.turn);
      }
    }
    // In height
    State elevationPrevious = previous;
    if (previous.fixedElevation) {
      Object [] base = getBase(piece, BASE_ELEVATION_PROPERTY, 1);
      elevationPrevious = base != null ? getStoredState(piece, (String)base [1]) : null;
      if (elevationPrevious != null) {
        elevation = ((float [])base [0]) [0];
      }
    }
    if (next.fixedElevation) {
      if (!previous.fixedElevation) {
        piece.setProperty(BASE_ELEVATION_PROPERTY, format(elevation) + "," + previousName);
      }
      elevation = next.elevation.floatValue();
    } else {
      piece.setProperty(BASE_ELEVATION_PROPERTY, (String)null);
      if (elevationPrevious != null && !elevationPrevious.fixedElevation) {
        float dz = getShift(next, elevationPrevious, false) [2];
        if (dz != 0) {
          // Only a piece placed by its states goes under the floor of its level
          elevation = next.hasPosition() || elevationPrevious.hasPosition()
              ? elevation + dz : Math.max(0, elevation + dz);
        }
      }
    }
    if (KIND_MODEL.equals(next.kind)) {
      piece.setModel(next.model);
      if (next.icon != null) {
        piece.setIcon(next.icon);
      }
      piece.setPlanIcon(next.planIcon);
      piece.setModelRotation(next.modelRotation);
      piece.setModelFlags(next.modelFlags);
      piece.setModelMaterials(next.modelMaterials);
    }
    piece.setModelTransformations(next.modelTransformations);
    piece.setWidth(next.width);
    piece.setDepth(next.depth);
    piece.setHeight(next.height);
    piece.setX(x);
    piece.setY(y);
    if (Math.abs(angle - piece.getAngle()) > 1E-6) {
      piece.setAngle((float)((angle % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI)));
    }
    piece.setElevation(elevation);
    // Tilted by the difference between the two states
    if (piece.isHorizontallyRotatable()) {
      if (next.pitch != previous.pitch) {
        piece.setPitch(piece.getPitch() + (float)Math.toRadians(next.pitch - previous.pitch));
      }
      if (next.roll != previous.roll) {
        piece.setRoll(piece.getRoll() + (float)Math.toRadians(next.roll - previous.roll));
      }
    }
  }

  /**
   * Changes the anchors and the position of a state of a piece. If the piece is in this state,
   * it moves from where the state was to where it is now.
   * @param position a state whose anchors and position are the ones to keep
   * @return <code>false</code> if the piece has no such state, or if this state is incomplete
   */
  public static boolean setPosition(HomePieceOfFurniture piece, String name, State position) {
    String target = findState(piece, name);
    if (target == null) {
      return false;
    }
    State stored = getStoredState(piece, target);
    if (!target.equals(getCurrentState(piece))) {
      if (stored == null) {
        return false;
      }
      stored.copyPosition(position);
      store(piece, target, stored);
      return true;
    }
    State shown = capture(piece, getStoredKind(piece, target));
    State next = capture(piece, getStoredKind(piece, target));
    if (stored != null) {
      shown.copyPosition(stored);
      shown.offset = stored.offset;
      next.offset = stored.offset;
    }
    next.copyPosition(position);
    store(piece, target, next);
    // Its anchors keep nothing in place, as its size doesn't change
    enterState(piece, next, shown, target);
    setEntered(piece);
    return true;
  }

  /**
   * Makes the place of a state the place of reference of a piece: the other states are told from it,
   * and no state moves.
   * @return <code>false</code> if the piece has no such state, or if this state has a fixed place
   */
  public static boolean setReference(HomePieceOfFurniture piece, String name) {
    String target = findState(piece, name);
    State reference = target != null ? getStoredState(piece, target) : null;
    if (reference == null || reference.fixedPlace) {
      return false;
    }
    float [] referenceMove = reference.move != null ? reference.move : new float [3];
    double cos = Math.cos(Math.toRadians(-reference.turn));
    double sin = Math.sin(Math.toRadians(-reference.turn));
    for (String other : getStateNames(piece)) {
      String prefix = key(other, "");
      float [] move = parseFloats(piece.getProperty(prefix + "move"), 3);
      float [] turn = parseFloats(piece.getProperty(prefix + "turn"), 1);
      if (move == null) {
        move = new float [3];
      }
      float right = move [0] - referenceMove [0];
      float front = move [1] - referenceMove [1];
      float [] newMove = {(float)(right * cos - front * sin), (float)(right * sin + front * cos), move [2] - referenceMove [2]};
      float newTurn = (turn != null ? turn [0] : 0) - reference.turn;
      piece.setProperty(prefix + "move", Math.abs(newMove [0]) < 1E-4f && Math.abs(newMove [1]) < 1E-4f && Math.abs(newMove [2]) < 1E-4f
          ? null : format(newMove [0]) + "," + format(newMove [1]) + "," + format(newMove [2]));
      piece.setProperty(prefix + "turn", Math.abs(newTurn) < 1E-4f ? null : format(newTurn));
    }
    return true;
  }

  /**
   * Returns the name of the state whose place is the place of reference of a piece: the first of its states
   * that is neither moved nor turned, or <code>null</code>.
   */
  public static String getReference(HomePieceOfFurniture piece) {
    for (String name : getStateNames(piece)) {
      if (piece.getProperty(key(name, "move")) == null && piece.getProperty(key(name, "turn")) == null
          && (piece.getProperty(key(name, "fixed")) == null || !piece.getProperty(key(name, "fixed")).contains("place"))) {
        return name;
      }
    }
    return null;
  }

  /**
   * Returns how far the center of a piece moves, toward its right and toward its front, to keep a side
   * in place when its width and its depth change. The front of a piece is the side its model faces,
   * down the plan when its angle is 0; its left and its right are the ones of the plan at that angle.
   * @param anchor <code>back</code>, <code>front</code>, <code>left</code>, <code>right</code>,
   *          or <code>center</code> or <code>null</code> for a center that stays in place
   */
  public static float [] getAnchorShift(String anchor, float widthChange, float depthChange) {
    if ("back".equals(anchor)) {
      return new float [] {0, depthChange / 2};
    } else if ("front".equals(anchor)) {
      return new float [] {0, -depthChange / 2};
    } else if ("left".equals(anchor)) {
      return new float [] {widthChange / 2, 0};
    } else if ("right".equals(anchor)) {
      return new float [] {-widthChange / 2, 0};
    } else {
      return new float [] {0, 0};
    }
  }

  // ---- Undo ----

  /**
   * Returns what {@link #restore(HomePieceOfFurniture, Object[]) restore} needs to give back to a
   * piece its shape, its place and its states.
   */
  public static Object [] snapshot(HomePieceOfFurniture piece) {
    normalize(piece);
    Map<String, Object> properties = new LinkedHashMap<String, Object>();
    for (String name : piece.getPropertyNames()) {
      if (isStateProperty(name)) {
        properties.put(name, piece.isContentProperty(name) ? (Object)piece.getContentProperty(name) : piece.getProperty(name));
      }
    }
    return new Object [] {piece.getModel(), piece.getIcon(), piece.getPlanIcon(), piece.getModelRotation(),
        Float.valueOf(piece.getWidth()), Float.valueOf(piece.getDepth()), Float.valueOf(piece.getHeight()),
        Float.valueOf(piece.getX()), Float.valueOf(piece.getY()), Float.valueOf(piece.getElevation()),
        piece.getModelTransformations(), piece.getModelMaterials(), Integer.valueOf(piece.getModelFlags()), properties,
        Float.valueOf(piece.getAngle()), Float.valueOf(piece.getPitch()), Float.valueOf(piece.getRoll()),
        piece.getStaircaseCutOutShape(), new String [] {piece.getProperty(CUT_OUT_PROPERTIES [0]),
            piece.getProperty(CUT_OUT_PROPERTIES [1]), piece.getProperty(CUT_OUT_PROPERTIES [2]), piece.getProperty(CUT_OUT_PROPERTIES [3])}};
  }

  /**
   * Returns <code>true</code> if a property of a piece is one of those that keep its states.
   */
  public static boolean isStateProperty(String name) {
    return name.equals(STATES_PROPERTY) || name.equals(STATE_PROPERTY) || name.startsWith(STATE_PROPERTY + ".")
        || name.equals(SHOWN_OFFSET_PROPERTY) || name.equals(BASE_PLACE_PROPERTY) || name.equals(BASE_ELEVATION_PROPERTY)
        || name.equals(ENTERED_PROPERTY);
  }

  @SuppressWarnings("unchecked")
  public static void restore(HomePieceOfFurniture piece, Object [] snapshot) {
    piece.setModel((Content)snapshot [0]);
    piece.setIcon((Content)snapshot [1]);
    piece.setPlanIcon((Content)snapshot [2]);
    piece.setModelRotation((float [][])snapshot [3]);
    piece.setModelFlags(((Integer)snapshot [12]).intValue());
    piece.setModelMaterials((HomeMaterial [])snapshot [11]);
    piece.setModelTransformations((Transformation [])snapshot [10]);
    piece.setWidth(((Float)snapshot [4]).floatValue());
    piece.setDepth(((Float)snapshot [5]).floatValue());
    piece.setHeight(((Float)snapshot [6]).floatValue());
    piece.setX(((Float)snapshot [7]).floatValue());
    piece.setY(((Float)snapshot [8]).floatValue());
    piece.setElevation(((Float)snapshot [9]).floatValue());
    if (snapshot.length > 14 && ((Float)snapshot [14]).floatValue() != piece.getAngle()) {
      piece.setAngle(((Float)snapshot [14]).floatValue());
    }
    if (snapshot.length > 18) {
      String shape = (String)snapshot [17];
      if (shape == null ? piece.getStaircaseCutOutShape() != null : !shape.equals(piece.getStaircaseCutOutShape())) {
        piece.setStaircaseCutOutShape(shape);
      }
      String [] cutOut = (String [])snapshot [18];
      for (int i = 0; i < CUT_OUT_PROPERTIES.length; i++) {
        piece.setProperty(CUT_OUT_PROPERTIES [i], cutOut [i]);
      }
    }
    if (snapshot.length > 16 && piece.isHorizontallyRotatable()) {
      if (((Float)snapshot [15]).floatValue() != piece.getPitch()) {
        piece.setPitch(((Float)snapshot [15]).floatValue());
      }
      if (((Float)snapshot [16]).floatValue() != piece.getRoll()) {
        piece.setRoll(((Float)snapshot [16]).floatValue());
      }
    }
    Map<String, Object> properties = (Map<String, Object>)snapshot [13];
    for (String name : new ArrayList<String>(piece.getPropertyNames())) {
      if (isStateProperty(name) && !properties.containsKey(name)) {
        piece.setProperty(name, (Object)null);
      }
    }
    for (Map.Entry<String, Object> property : properties.entrySet()) {
      piece.setProperty(property.getKey(), property.getValue());
    }
  }

  // ---- Homes read from a file ----

  /**
   * Removes from the pieces of a home the states that can't be shown any more: the states of kind
   * model whose model is missing, as a version of the program older than 7.2 saves them, and the
   * states without size. A piece in such a state keeps the shape it shows.
   * @return a sentence for each state removed
   */
  public static List<String> dropLostStates(Home home) {
    List<String> messages = new ArrayList<String>();
    for (HomePieceOfFurniture piece : getAllFurniture(home.getFurniture())) {
      if (piece.getProperty(STATES_PROPERTY) == null && piece.getProperty("states") == null) {
        continue;
      }
      String current = getCurrentState(piece);
      for (String name : getStateNames(piece)) {
        if (name.equals(current)) {
          continue;
        }
        String reason = null;
        State state = getStoredState(piece, name);
        if (state == null) {
          reason = KIND_MODEL.equals(getStoredKind(piece, name)) && !piece.isContentProperty(key(name, "model"))
              ? "lost its model, saved by an older version of the program" : "has no size";
        } else if (KIND_MODEL.equals(state.kind) && !isReadable(state.model)) {
          reason = "lost its model, which isn't in the file of the home";
        }
        if (reason != null) {
          removeStored(piece, name);
          messages.add("The state \"" + name + "\" of " + (HomeItemIds.getId(piece) != null ? HomeItemIds.getId(piece) + " " : "")
              + "\"" + piece.getName() + "\" " + reason + ": it was removed");
        }
      }
    }
    if (!messages.isEmpty()) {
      synchronized (LOST_STATES) {
        List<String> lost = LOST_STATES.get(home);
        if (lost == null) {
          lost = new ArrayList<String>();
          LOST_STATES.put(home, lost);
        }
        lost.addAll(messages);
      }
    }
    return messages;
  }

  /**
   * Returns the sentences about the states removed from the pieces of a home when it was read.
   */
  public static List<String> getLostStates(Home home) {
    synchronized (LOST_STATES) {
      List<String> lost = LOST_STATES.get(home);
      return lost != null ? new ArrayList<String>(lost) : Collections.<String>emptyList();
    }
  }

  private static boolean isReadable(Content content) {
    try {
      InputStream in = content.openStream();
      try {
        in.read();
      } finally {
        in.close();
      }
      return true;
    } catch (IOException ex) {
      return false;
    } catch (RuntimeException ex) {
      return false;
    }
  }

  /**
   * Returns the pieces of a list with the ones of its groups, groups included.
   */
  public static List<HomePieceOfFurniture> getAllFurniture(List<HomePieceOfFurniture> furniture) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : furniture) {
      pieces.add(piece);
      if (piece instanceof HomeFurnitureGroup) {
        pieces.addAll(getAllFurniture(((HomeFurnitureGroup)piece).getFurniture()));
      }
    }
    return pieces;
  }

  // ---- Text forms ----

  private static String format(float value) {
    return value == Math.rint(value) && Math.abs(value) < 1E7 ? String.valueOf((long)value) : String.valueOf(value);
  }

  private static float [] parseFloats(String text, int count) {
    if (text == null) {
      return null;
    }
    String [] values = text.trim().split("[\\s,]+");
    if (values.length != count) {
      return null;
    }
    float [] numbers = new float [count];
    try {
      for (int i = 0; i < count; i++) {
        numbers [i] = Float.parseFloat(values [i]);
        if (Float.isNaN(numbers [i]) || Float.isInfinite(numbers [i])) {
          return null;
        }
      }
    } catch (NumberFormatException ex) {
      return null;
    }
    return numbers;
  }

  /**
   * Returns transformations written <code>name:m00 m01 ... m23;name:...</code>, the 12 numbers
   * of each one being the ones of the <code>matrix</code> attribute of the file of a home.
   */
  public static String formatTransformations(Transformation [] transformations) {
    StringBuilder text = new StringBuilder();
    for (Transformation transformation : transformations) {
      text.append(text.length() > 0 ? ";" : "").append(transformation.getName()).append(':');
      float [][] matrix = transformation.getMatrix();
      for (int i = 0; i < 3; i++) {
        for (int j = 0; j < 4; j++) {
          text.append(i + j > 0 ? " " : "").append(format(matrix [i][j]));
        }
      }
    }
    return text.toString();
  }

  public static Transformation [] parseTransformations(String text) {
    if (text == null || text.trim().length() == 0) {
      return null;
    }
    List<Transformation> transformations = new ArrayList<Transformation>();
    for (String part : text.split(";")) {
      int colon = part.lastIndexOf(':');
      float [] values = colon > 0 ? parseFloats(part.substring(colon + 1), 12) : null;
      if (values != null) {
        transformations.add(new Transformation(part.substring(0, colon).trim(), new float [][] {
            {values [0], values [1], values [2], values [3]},
            {values [4], values [5], values [6], values [7]},
            {values [8], values [9], values [10], values [11]}}));
      }
    }
    return transformations.isEmpty() ? null : transformations.toArray(new Transformation [transformations.size()]);
  }

  private static void storeMaterials(HomePieceOfFurniture piece, String name, HomeMaterial [] materials) {
    if (materials == null) {
      return;
    }
    List<Object> list = new ArrayList<Object>();
    int imageCount = 0;
    for (HomeMaterial material : materials) {
      if (material == null) {
        list.add(null);
        continue;
      }
      Map<String, Object> item = new LinkedHashMap<String, Object>();
      item.put("name", material.getName());
      if (material.getKey() != null) {
        item.put("key", material.getKey());
      }
      if (material.getColor() != null) {
        item.put("color", Integer.valueOf(material.getColor().intValue()));
      }
      if (material.getShininess() != null) {
        item.put("shininess", Double.valueOf(material.getShininess().doubleValue()));
      }
      HomeTexture texture = material.getTexture();
      if (texture != null && texture.getImage() != null) {
        Map<String, Object> textureItem = new LinkedHashMap<String, Object>();
        textureItem.put("name", texture.getName());
        if (texture.getCreator() != null) {
          textureItem.put("creator", texture.getCreator());
        }
        if (texture.getCatalogId() != null) {
          textureItem.put("catalogId", texture.getCatalogId());
        }
        textureItem.put("width", Double.valueOf(texture.getWidth()));
        textureItem.put("height", Double.valueOf(texture.getHeight()));
        textureItem.put("xOffset", Double.valueOf(texture.getXOffset()));
        textureItem.put("yOffset", Double.valueOf(texture.getYOffset()));
        textureItem.put("angle", Double.valueOf(texture.getAngle()));
        textureItem.put("scale", Double.valueOf(texture.getScale()));
        textureItem.put("fittingArea", Boolean.valueOf(texture.isFittingArea()));
        textureItem.put("leftToRightOriented", Boolean.valueOf(texture.isLeftToRightOriented()));
        textureItem.put("image", Integer.valueOf(imageCount));
        piece.setProperty(key(name, MATERIAL_IMAGE + imageCount++), texture.getImage());
        item.put("texture", textureItem);
      }
      list.add(item);
    }
    piece.setProperty(key(name, "modelMaterials"), JSONParser.toJSON(list));
  }

  private static HomeMaterial [] parseMaterials(HomePieceOfFurniture piece, String name) {
    String text = piece.getProperty(key(name, "modelMaterials"));
    if (text == null) {
      return null;
    }
    Object parsed;
    try {
      parsed = JSONParser.parse(text);
    } catch (IllegalArgumentException ex) {
      return null;
    }
    if (!(parsed instanceof List)) {
      return null;
    }
    List<HomeMaterial> materials = new ArrayList<HomeMaterial>();
    for (Object object : (List<?>)parsed) {
      if (!(object instanceof Map)) {
        materials.add(null);
        continue;
      }
      Map<?, ?> item = (Map<?, ?>)object;
      HomeTexture texture = null;
      if (item.get("texture") instanceof Map) {
        final Map<?, ?> textureItem = (Map<?, ?>)item.get("texture");
        String imageKey = key(name, MATERIAL_IMAGE + (textureItem.get("image") instanceof Number
            ? ((Number)textureItem.get("image")).intValue() : -1));
        final Content image = piece.isContentProperty(imageKey) ? piece.getContentProperty(imageKey) : null;
        if (image != null) {
          final String textureName = textureItem.get("name") != null ? textureItem.get("name").toString() : null;
          final String creator = textureItem.get("creator") != null ? textureItem.get("creator").toString() : null;
          final float width = number(textureItem.get("width"), 100);
          final float height = number(textureItem.get("height"), 100);
          texture = new HomeTexture(new StateTextureImage(textureName, creator, image, width, height),
              number(textureItem.get("xOffset"), 0), number(textureItem.get("yOffset"), 0),
              number(textureItem.get("angle"), 0), number(textureItem.get("scale"), 1),
              Boolean.TRUE.equals(textureItem.get("fittingArea")),
              !Boolean.FALSE.equals(textureItem.get("leftToRightOriented")));
        }
      }
      materials.add(new HomeMaterial(item.get("name") != null ? item.get("name").toString() : null,
          item.get("key") != null ? item.get("key").toString() : null,
          item.get("color") instanceof Number ? Integer.valueOf(((Number)item.get("color")).intValue()) : null,
          texture,
          item.get("shininess") instanceof Number ? Float.valueOf(((Number)item.get("shininess")).floatValue()) : null));
    }
    return materials.toArray(new HomeMaterial [materials.size()]);
  }

  private static float number(Object value, float defaultValue) {
    return value instanceof Number ? ((Number)value).floatValue() : defaultValue;
  }

  /**
   * The image of the texture of a material of a state.
   */
  private static final class StateTextureImage implements TextureImage {
    private static final long serialVersionUID = 1L;

    private final String  name;
    private final String  creator;
    private final Content image;
    private final float   width;
    private final float   height;

    StateTextureImage(String name, String creator, Content image, float width, float height) {
      this.name = name;
      this.creator = creator;
      this.image = image;
      this.width = width;
      this.height = height;
    }

    public String getName() {
      return this.name;
    }

    public String getCreator() {
      return this.creator;
    }

    public Content getImage() {
      return this.image;
    }

    public float getWidth() {
      return this.width;
    }

    public float getHeight() {
      return this.height;
    }
  }

  /**
   * Returns the fields a state stores, for the documentation and the tests.
   */
  static List<String> getFields() {
    return Arrays.asList(FIELDS);
  }
}

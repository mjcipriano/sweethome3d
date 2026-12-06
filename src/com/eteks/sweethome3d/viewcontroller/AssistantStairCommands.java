/*
 * AssistantStairCommands.java 6 dec. 2026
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

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands of the design assistant that work on the steps of any staircase, the ones made by
 * <code>add_stairs</code> as the ones of a model whose treads can be found: the railing and the
 * carpet runner built on them, which stay with their stairs, and the check of the height they climb.
 * @author Sweet Home 3D contributors
 */
class AssistantStairCommands {
  /**
   * Property of a railing or of a runner built on stairs: at JSON format, the id of its stairs, its
   * kind, its options, the steps it was built on in the box of the stairs and the size they had.
   */
  static final String PART_PROPERTY = "assistantStairPart";

  private static final List<String> RUNNER_KEYS = Arrays.asList("action", "id", "stairs", "runner", "remove", "width", "color",
      "finish", "edge_color", "thickness");
  private static final List<String> RAILING_KEYS = Arrays.asList("style", "height", "spacing", "top_rail", "color", "rail_color",
      "post_color", "post_size", "side", "newel");

  /** The count of turns of commands that are running: what follows stairs waits for their end. */
  private static int turnDepth;
  private static final Map<Home, Boolean> FOLLOWED_HOMES = new WeakHashMap<Home, Boolean>();

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;
  /** The shapes of the models read last. */
  private final Map<Content, List<AssistantCommandExecutor.ModelPart>> modelParts =
      new WeakHashMap<Content, List<AssistantCommandExecutor.ModelPart>>();

  AssistantStairCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
    synchronized (FOLLOWED_HOMES) {
      if (home != null && !FOLLOWED_HOMES.containsKey(home)) {
        FOLLOWED_HOMES.put(home, Boolean.TRUE);
        new Follower(home);
      }
    }
  }

  static void beginTurn() {
    turnDepth++;
  }

  static void endTurn() {
    turnDepth = Math.max(0, turnDepth - 1);
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and
   * returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("set_stair_runner".equals(action) || "add_stair_runner".equals(action)) {
        setRunner(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    }
    return true;
  }

  /**
   * Returns the lines of the reference of commands that describe the commands of this class.
   */
  static String getReference() {
    return "  {\"action\":\"set_stair_runner\",\"id\":\"F3\",\"width\":90,\"color\":\"#E3D9C6\",\"finish\":\"fabric\",\"edge_color\":\"#6B2A1E\"}  "
        + "(a carpet runner on each tread, each riser and each landing of a staircase, centered, wrapped around the nosings, "
        + "the wood showing at both sides: on stairs made by add_stairs and on any model whose treads are found, around a quarter "
        + "turn too. \"edge_color\" recolors the treads and the risers of the staircase, which show at the sides. The runner moves, "
        + "turns, is resized and is deleted with its stairs; \"runner\":false removes it)\n"
        + "  {\"action\":\"modify_furniture\",\"ids\":[\"F3\"],\"railing\":{\"style\":\"square\",\"color\":\"#FFFFFF\",\"rail_color\":\"#3B2416\","
        + "\"post_color\":\"#3B2416\",\"side\":\"left|right|both\"}}  (replaces the handrail of the model of a staircase: its own rods and "
        + "handrail are hidden, and balusters standing on the treads, newels and a handrail \"height\" cm above the nosings are built, "
        + "which stay with the stairs; \"style\" is square or turned_balusters, \"newel\":\"square|turned\", \"top_rail\":\"square|round|flat\". "
        + "\"railing\":false only hides the handrail of the model and removes the one built, \"railing\":true shows the one of the model again)\n";
  }

  private static String format(double value) {
    return AssistantStructureCommands.format((float)value);
  }

  /** Returns a length rounded to the millimeter, without useless decimal. */
  private static String tenths(double value) {
    long tenths = Math.round(value * 10);
    return tenths % 10 == 0 ? String.valueOf(tenths / 10) : String.valueOf(tenths / 10.);
  }

  private String label(HomePieceOfFurniture piece) {
    return HomeDefects.name(this.executor.getId(piece), piece.getName());
  }

  // ---- The steps of a staircase ----

  /**
   * Returns <code>true</code> if a piece is a staircase: made by <code>add_stairs</code>, cutting
   * the floor above it or named after stairs.
   */
  static boolean isStaircase(HomePieceOfFurniture piece) {
    if (piece instanceof HomeFurnitureGroup || piece.isDoorOrWindow() || piece.getProperty(PART_PROPERTY) != null
        || piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY) != null) {
      return false;
    }
    String shape = piece.getStaircaseCutOutShape();
    String names = (piece.getCatalogId() != null ? piece.getCatalogId() : "") + " " + (piece.getName() != null ? piece.getName() : "");
    return piece.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY) != null
        || shape != null && !"false".equalsIgnoreCase(shape)
        || names.toLowerCase(Locale.ENGLISH).matches(".*(stair|escalier|treppe).*");
  }

  /**
   * Returns the steps of a staircase in the frame of its model, at the size of the piece.
   * @throws IOException with the reason, if its steps can't be found
   */
  private HomeStairGeometry getModelGeometry(HomePieceOfFurniture stairs) throws IOException {
    if (stairs instanceof HomeFurnitureGroup || stairs.isDoorOrWindow() || stairs.getProperty(PART_PROPERTY) != null) {
      throw new IOException(label(stairs) + " isn't a staircase");
    }
    String flights = stairs.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY);
    if (flights != null && flights.indexOf('|') >= 0) {
      return HomeStairGeometry.fromFlights(flights, stairs.getWidth(), stairs.getDepth(), stairs.getHeight());
    }
    AssistantCommandExecutor.ModelInspector inspector = this.executor.getModelInspector();
    if (inspector == null || stairs.getModel() == null) {
      throw new IOException("the steps of " + label(stairs) + " can't be found: 3D models can't be read here");
    }
    List<AssistantCommandExecutor.ModelPart> parts = this.modelParts.get(stairs.getModel());
    if (parts == null) {
      try {
        parts = inspector.getParts(stairs.getModel(), stairs.getModelRotation());
      } catch (RuntimeException ex) {
        throw new IOException("the model of " + label(stairs) + " can't be read");
      }
      this.modelParts.put(stairs.getModel(), parts);
    }
    try {
      return HomeStairGeometry.detect(parts, stairs.getWidth(), stairs.getDepth(), stairs.getHeight());
    } catch (IOException ex) {
      throw new IOException("no steps were found in the model of " + label(stairs) + ": " + ex.getMessage());
    }
  }

  /**
   * Returns the steps of a staircase as they stand in the piece: x across from its center,
   * the height above its bottom, z toward its front.
   */
  HomeStairGeometry getGeometry(HomePieceOfFurniture stairs) throws IOException {
    HomeStairGeometry geometry = getModelGeometry(stairs);
    return stairs.isModelMirrored() ? geometry.getMirrored() : geometry;
  }

  /**
   * Returns the side of who climbs where a railing of stairs goes when none is asked for:
   * the one where the model had its handrail, or the ones that no wall closes.
   * @return -1 for the left, 1 for the right, 0 for both
   */
  int getDefaultSide(HomePieceOfFurniture stairs, HomeStairGeometry geometry) {
    if (geometry.hasOwnRailing() && geometry.getRailingSide() != 0) {
      return geometry.getRailingSide();
    }
    boolean [] open = new boolean [2];
    for (int side = -1; side <= 1; side += 2) {
      int samples = 0;
      int closed = 0;
      for (HomeStairGeometry.Tread tread : geometry.getTreads()) {
        if (tread.landing || tread.ux == 0 && tread.uz == 0) {
          continue;
        }
        float [] sides = tread.getSides(tread.ux, tread.uz);
        float along = (tread.getFront(tread.ux, tread.uz) + tread.getBack(tread.ux, tread.uz)) / 2;
        float across = side > 0 ? sides [1] + 8 : sides [0] - 8;
        float [] point = toPlan(stairs, tread.ux * along - tread.uz * across, tread.uz * along + tread.ux * across);
        samples++;
        for (Wall wall : this.home.getWalls()) {
          if (wall.getLevel() == stairs.getLevel() && wall.containsPoint(point [0], point [1], 4)) {
            closed++;
            break;
          }
        }
      }
      open [side < 0 ? 0 : 1] = samples == 0 || closed * 2 < samples;
    }
    return open [0] == open [1] ? 0 : open [0] ? -1 : 1;
  }

  private static float [] toPlan(HomePieceOfFurniture piece, float x, float z) {
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    return new float [] {(float)(piece.getX() + x * cos - z * sin), (float)(piece.getY() + x * sin + z * cos)};
  }

  // ---- The parts built on stairs ----

  /**
   * What was built.
   */
  private static final class Built {
    AssistantMeshBuilder mesh = new AssistantMeshBuilder();
    int    newels;
    int    balusters;
    int    steps;
    int    landings;
    float  clearGap;
    float  width;
    float  height;
    String sides;
    String style;
  }

  private static float number(Map<?, ?> spec, String key, float defaultValue) {
    return AssistantFurnitureBuilder.getNumber(spec, key, defaultValue);
  }

  private static int color(Map<?, ?> spec, String key, int defaultColor) throws IOException {
    if (spec.get(key) == null) {
      return defaultColor;
    }
    Integer color = AssistantCommandExecutor.parseColor(spec.get(key).toString());
    if (color == null) {
      throw new IOException("\"" + spec.get(key) + "\" isn't a color: give \"#RRGGBB\"");
    }
    return color.intValue() & 0xFFFFFF;
  }

  /**
   * Adds a box given along and across the direction (ux, uz) in which steps climb.
   */
  private static void addBox(AssistantMeshBuilder mesh, int ux, int uz, float along1, float along2, float across1, float across2,
                             float bottom, float top, AssistantMeshBuilder.Material material) {
    if (along2 - along1 < 0.05f || across2 - across1 < 0.05f || top - bottom < 0.05f) {
      return;
    }
    float xa = ux * along1 - uz * across1;
    float za = uz * along1 + ux * across1;
    float xb = ux * along2 - uz * across2;
    float zb = uz * along2 + ux * across2;
    mesh.addBox(Math.min(xa, xb), bottom, Math.min(za, zb), Math.max(xa, xb), top, Math.max(za, zb), material);
  }

  /**
   * Returns the runs of treads that climb in the same direction: the indices of their first and last tread.
   */
  private static List<int []> getRuns(HomeStairGeometry geometry) throws IOException {
    List<HomeStairGeometry.Tread> treads = geometry.getTreads();
    if (geometry.isIrregular()) {
      throw new IOException("its steps turn, as the ones of spiral stairs or of winders: only straight flights and "
          + "landings are followed");
    }
    List<int []> runs = new ArrayList<int []>();
    int [] run = null;
    for (int i = 0; i < treads.size(); i++) {
      HomeStairGeometry.Tread tread = treads.get(i);
      if (tread.landing) {
        run = null;
      } else if (tread.ux == 0 && tread.uz == 0) {
        throw new IOException("the direction in which its steps climb wasn't found");
      } else if (run != null && treads.get(run [0]).ux == tread.ux && treads.get(run [0]).uz == tread.uz) {
        run [1] = i;
      } else {
        run = new int [] {i, i};
        runs.add(run);
      }
    }
    if (runs.isEmpty()) {
      throw new IOException("it has no flight of steps");
    }
    return runs;
  }

  /**
   * Builds a runner on the treads, the risers and the landings of stairs, in the frame of the piece.
   */
  static Built buildRunner(HomeStairGeometry geometry, Map<?, ?> spec) throws IOException {
    List<HomeStairGeometry.Tread> treads = geometry.getTreads();
    getRuns(geometry);
    Built built = new Built();
    float thickness = number(spec, "thickness", 0.8f);
    if (!(thickness >= 0.2f) || thickness > 3) {
      throw new IOException("the \"thickness\" of a runner is between 0.2 and 3 cm");
    }
    int runnerColor = color(spec, "color", 0xE3D9C6);
    AssistantMeshBuilder.Material material = built.mesh.getNamedMaterial("Runner", built.mesh.getMaterial(runnerColor));
    material.setShininess(0);
    // As wide as asked on the narrowest tread, leaving 2 cm of it at least at each side
    float treadWidth = Float.MAX_VALUE;
    for (HomeStairGeometry.Tread tread : treads) {
      if (!tread.landing) {
        float [] sides = tread.getSides(tread.ux, tread.uz);
        treadWidth = Math.min(treadWidth, sides [1] - sides [0]);
      }
    }
    float width = number(spec, "width", Math.round(treadWidth * 0.7f));
    if (!(width >= 10)) {
      throw new IOException("the \"width\" of a runner is 10 cm at least");
    }
    if (width > treadWidth - 4) {
      width = treadWidth - 4;
    }
    if (width < 10) {
      throw new IOException("its treads are " + format(treadWidth) + " cm wide: too narrow for a runner");
    }
    built.width = width;
    float half = width / 2;
    float riser = geometry.getRiser();
    float nosingThickness = Math.min(3.2f, riser / 3);
    float nosing = 0;
    for (int i = 0; i < treads.size(); i++) {
      HomeStairGeometry.Tread tread = treads.get(i);
      float base = i == 0 ? tread.top - riser : treads.get(i - 1).top;
      if (!tread.landing) {
        int ux = tread.ux;
        int uz = tread.uz;
        float [] sides = tread.getSides(ux, uz);
        float center = (sides [0] + sides [1]) / 2;
        float front = tread.getFront(ux, uz);
        float back = tread.getBack(ux, uz);
        float going = geometry.getGoing(i);
        boolean last = i == treads.size() - 1;
        boolean lastOfFlight = last || treads.get(i + 1).landing || treads.get(i + 1).ux != ux || treads.get(i + 1).uz != uz;
        if (!lastOfFlight) {
          // How far the tread passes the riser under it
          nosing = Math.max(0, Math.min(5, back - front - going));
        }
        float end = last ? back : Math.min(back, front + going + nosing);
        addStep(built.mesh, ux, uz, front, end, center - half, center + half, base, tread.top, nosing, nosingThickness,
            thickness, material);
        built.steps++;
      } else {
        // The landing: crossed in the direction of the flight that reaches it, then in the one of the flight that leaves it
        HomeStairGeometry.Tread before = treads.get(i - 1);
        HomeStairGeometry.Tread after = treads.get(i + 1);
        int ux = before.ux;
        int uz = before.uz;
        float [] sides = before.getSides(ux, uz);
        float center = (sides [0] + sides [1]) / 2;
        float front = tread.getFront(ux, uz);
        float back = tread.getBack(ux, uz);
        float [] afterSides = after.getSides(after.ux, after.uz);
        float afterCenter = (afterSides [0] + afterSides [1]) / 2;
        // Where the runner leaves the landing, along the direction of the next flight
        float exit = Math.min(tread.getBack(after.ux, after.uz), after.getFront(after.ux, after.uz) + nosing);
        float top = tread.top;
        if (after.ux == ux && after.uz == uz) {
          addStep(built.mesh, ux, uz, front, exit, center - half, center + half, base, top, nosing, nosingThickness,
              thickness, material);
        } else if (after.ux == -ux && after.uz == -uz) {
          // A half turn: across the landing along its far side
          float margin = Math.max(1, Math.min((back - front - 2 * half) / 2, (sides [1] - sides [0] - 2 * half) / 2));
          float turn = back - margin - 2 * half;
          addStep(built.mesh, ux, uz, front, turn, center - half, center + half, base, top, nosing, nosingThickness,
              thickness, material);
          float otherCenter = -afterCenter;
          addBox(built.mesh, ux, uz, turn, back - margin, Math.min(center, otherCenter) - half, Math.max(center, otherCenter) + half,
              top, top + thickness, material);
          addBox(built.mesh, ux, uz, -exit, turn, otherCenter - half, otherCenter + half, top, top + thickness, material);
        } else {
          // A quarter turn: up to the far side of the runner of the next flight, which starts beside it
          int sign = ux * -after.uz + uz * after.ux;
          float far = Math.max(sign * (afterCenter - half), sign * (afterCenter + half));
          addStep(built.mesh, ux, uz, front, far, center - half, center + half, base, top, nosing, nosingThickness,
              thickness, material);
          float start = Math.max(-sign * (center - half), -sign * (center + half));
          addBox(built.mesh, after.ux, after.uz, start, exit, afterCenter - half, afterCenter + half, top, top + thickness, material);
        }
        built.landings++;
      }
    }
    return built;
  }

  /**
   * Adds the runner of a step: on its tread, around its nosing and down its riser.
   */
  private static void addStep(AssistantMeshBuilder mesh, int ux, int uz, float front, float end, float across1, float across2,
                              float base, float top, float nosing, float nosingThickness, float thickness,
                              AssistantMeshBuilder.Material material) {
    addBox(mesh, ux, uz, front - thickness, end, across1, across2, top, top + thickness, material);
    if (nosing > 0.3f) {
      // Down the edge of the tread, back under it, then down the riser
      addBox(mesh, ux, uz, front - thickness, front, across1, across2, top - nosingThickness - thickness, top, material);
      addBox(mesh, ux, uz, front, front + nosing, across1, across2, top - nosingThickness - thickness, top - nosingThickness, material);
      addBox(mesh, ux, uz, front + nosing - thickness, front + nosing, across1, across2, base, top - nosingThickness - thickness,
          material);
    } else {
      addBox(mesh, ux, uz, front - thickness, front, across1, across2, base, top, material);
    }
  }

  /**
   * Returns the sides of a railing: -1 for the left of who climbs, 1 for the right.
   */
  private static int [] getSides(Object side) throws IOException {
    String text = side != null ? side.toString().trim().toLowerCase(Locale.ENGLISH) : "";
    if ("left".equals(text)) {
      return new int [] {-1};
    } else if ("right".equals(text)) {
      return new int [] {1};
    } else if ("both".equals(text)) {
      return new int [] {-1, 1};
    }
    throw new IOException("\"side\" is left, right or both, for who climbs the stairs");
  }

  /**
   * Builds a railing on stairs, in the frame of the piece: newels at the foot, at the top and at the corners
   * of the landings, a handrail above the nosings and balusters standing on the treads.
   */
  static Built buildRailing(HomeStairGeometry geometry, Map<?, ?> spec) throws IOException {
    List<HomeStairGeometry.Tread> treads = geometry.getTreads();
    List<int []> runs = getRuns(geometry);
    Built built = new Built();
    String style = spec.get("style") != null ? spec.get("style").toString().trim().toLowerCase(Locale.ENGLISH).replace(' ', '_') : "square";
    if ("turned".equals(style) || "balusters".equals(style)) {
      style = "turned_balusters";
    } else if ("square_balusters".equals(style)) {
      style = "square";
    }
    if (!"square".equals(style) && !"turned_balusters".equals(style)) {
      throw new IOException("the \"style\" of a railing built on stairs is square or turned_balusters. For cables or glass, "
          + "add_railing with \"stairs\" builds a railing that doesn't move with them");
    }
    built.style = style;
    boolean turned = "turned_balusters".equals(style);
    float height = number(spec, "height", 91);
    float spacing = number(spec, "spacing", 13);
    float postSize = number(spec, "post_size", 9);
    if (!(height >= 60) || height > 130 || !(spacing >= 5) || spacing > 60 || !(postSize >= 4) || postSize > 25) {
      throw new IOException("\"height\" is between 60 and 130 cm above the nosings, \"spacing\" between 5 and 60 cm and "
          + "\"post_size\" between 4 and 25 cm");
    }
    built.height = height;
    String topRail = spec.get("top_rail") != null ? spec.get("top_rail").toString().trim().toLowerCase(Locale.ENGLISH) : "square";
    if (!"round".equals(topRail) && !"square".equals(topRail) && !"flat".equals(topRail) && !"true".equals(topRail)) {
      throw new IOException("\"top_rail\" is round, square or flat");
    }
    String newel = spec.get("newel") != null ? spec.get("newel").toString().trim().toLowerCase(Locale.ENGLISH)
        : turned ? "turned" : "square";
    if (!"turned".equals(newel) && !"square".equals(newel)) {
      throw new IOException("\"newel\" is square or turned");
    }
    int balusterColor = color(spec, "color", 0xF2F0EB);
    AssistantMeshBuilder mesh = built.mesh;
    AssistantMeshBuilder.Material balusterMaterial = mesh.getNamedMaterial("Balusters", mesh.getMaterial(balusterColor));
    AssistantMeshBuilder.Material railMaterial = mesh.getNamedMaterial("Handrail", mesh.getMaterial(color(spec, "rail_color", 0x6B4A2F)));
    AssistantMeshBuilder.Material postMaterial = mesh.getNamedMaterial("Newels", mesh.getMaterial(color(spec, "post_color", balusterColor)));
    float railWidth = "flat".equals(topRail) ? 9 : "round".equals(topRail) ? 5.5f : 6.5f;
    float railThickness = "flat".equals(topRail) ? 3.5f : 5.5f;
    float balusterSize = turned ? 4.4f : 3.2f;
    float inset = postSize / 2 + 0.5f;
    int [] sides = getSides(spec.get("side"));
    built.sides = sides.length == 2 ? "both sides" : sides [0] < 0 ? "the left side" : "the right side";
    for (int side : sides) {
      // The newels {x, z, floor under it, top of the highest rail it holds}, and the rails between them
      // {newel, newel, height at the first one, height at the second one, run or -1 along a landing}
      List<float []> stations = new ArrayList<float []>();
      List<float []> segments = new ArrayList<float []>();
      int previous = -1;
      for (int r = 0; r < runs.size(); r++) {
        int [] run = runs.get(r);
        HomeStairGeometry.Tread first = treads.get(run [0]);
        HomeStairGeometry.Tread last = treads.get(run [1]);
        int ux = first.ux;
        int uz = first.uz;
        float [] treadSides = first.getSides(ux, uz);
        float across = side > 0 ? treadSides [1] - inset : treadSides [0] + inset;
        int count = run [1] - run [0] + 1;
        float firstFront = first.getFront(ux, uz);
        float going = count > 1 ? (last.getFront(ux, uz) - firstFront) / (count - 1) : geometry.getGoing(run [0]);
        float rise = count > 1 ? (last.top - first.top) / (count - 1) : geometry.getRiser();
        float slope = rise / going;
        boolean afterLanding = run [0] > 0 && treads.get(run [0] - 1).landing;
        boolean beforeLanding = run [1] + 1 < treads.size() && treads.get(run [1] + 1).landing;
        float startAlong = afterLanding ? firstFront - inset : firstFront + Math.min(going / 2, inset + 1);
        float startBase = afterLanding ? treads.get(run [0] - 1).top : first.top;
        float endAlong = last.getFront(ux, uz) + (beforeLanding ? going + inset : Math.min(going / 2, inset + 1));
        float endBase = beforeLanding ? treads.get(run [1] + 1).top : last.top;
        float startRail = first.top + (startAlong - firstFront) * slope + height;
        float endRail = first.top + (endAlong - firstFront) * slope + height;
        int start = addStation(stations, ux * startAlong - uz * across, uz * startAlong + ux * across, startBase);
        if (afterLanding && previous >= 0 && start != previous) {
          // Around the landing, on the side of the railing
          HomeStairGeometry.Tread landing = treads.get(run [0] - 1);
          List<float []> corners = new ArrayList<float []>();
          AssistantRailingCommands.addLandingPath(corners, stations.get(previous), stations.get(start),
              landing.x1, landing.z1, landing.x2, landing.z2, inset, landing.top, side < 0);
          int from = previous;
          for (float [] corner : corners) {
            int to = addStation(stations, corner [0], corner [1], landing.top);
            if (to != from) {
              segments.add(new float [] {from, to, landing.top + height, landing.top + height, -1});
            }
            from = to;
          }
          if (from != start) {
            segments.add(new float [] {from, start, landing.top + height, landing.top + height, -1});
          }
        }
        int end = addStation(stations, ux * endAlong - uz * across, uz * endAlong + ux * across, endBase);
        segments.add(new float [] {start, end, startRail, endRail, r});
        previous = end;
        // The balusters standing on the treads
        int perTread = Math.max(1, (int)Math.ceil(going / spacing - 0.01));
        built.clearGap = Math.max(built.clearGap, going / perTread - balusterSize);
        for (int i = run [0]; i <= run [1]; i++) {
          float front = treads.get(i).getFront(ux, uz);
          for (int k = 0; k < perTread; k++) {
            float along = front + going * (k + 0.5f) / perTread;
            if (along < startAlong + inset + balusterSize / 2 || along > endAlong - inset - balusterSize / 2) {
              continue;
            }
            float x = ux * along - uz * across;
            float z = uz * along + ux * across;
            float bottom = treads.get(i).top;
            float top = first.top + (along - firstFront) * slope + height - railThickness;
            if (turned) {
              AssistantRailingCommands.addTurnedBaluster(mesh, x, z, bottom, top + 0.5f, balusterMaterial);
            } else {
              float halfSize = balusterSize / 2;
              mesh.addBox(x - halfSize, bottom, z - halfSize, x + halfSize, top + slope * halfSize + 0.3f, z + halfSize, balusterMaterial);
            }
            built.balusters++;
          }
        }
      }
      for (float [] segment : segments) {
        float [] from = stations.get((int)segment [0]);
        float [] to = stations.get((int)segment [1]);
        from [3] = Math.max(from [3], segment [2]);
        to [3] = Math.max(to [3], segment [3]);
        if ("round".equals(topRail)) {
          AssistantRailingCommands.addTube(mesh, new float [] {from [0], segment [2] - railThickness / 2, from [1]},
              new float [] {to [0], segment [3] - railThickness / 2, to [1]}, railThickness / 2, 10, railMaterial);
        } else {
          mesh.addBar(new float [] {from [0], segment [2], from [1]}, new float [] {to [0], segment [3], to [1]},
              railWidth, railThickness, railMaterial);
        }
        if (segment [4] < 0) {
          // Along a landing: balusters at even distances
          double length = Math.hypot(to [0] - from [0], to [1] - from [1]);
          double clear = length - postSize;
          int count = Math.max(0, (int)Math.ceil((clear + balusterSize) / spacing - 1E-3) - 1);
          double step = clear / (count + 1);
          if (count > 0) {
            built.clearGap = Math.max(built.clearGap, (float)(step - balusterSize));
          }
          for (int k = 1; k <= count; k++) {
            double distance = postSize / 2 + step * k;
            float x = (float)(from [0] + (to [0] - from [0]) * distance / length);
            float z = (float)(from [1] + (to [1] - from [1]) * distance / length);
            if (turned) {
              AssistantRailingCommands.addTurnedBaluster(mesh, x, z, from [2], segment [2] - railThickness + 0.5f, balusterMaterial);
            } else {
              float halfSize = balusterSize / 2;
              mesh.addBox(x - halfSize, from [2], z - halfSize, x + halfSize, segment [2] - railThickness + 0.3f, z + halfSize,
                  balusterMaterial);
            }
            built.balusters++;
          }
        }
      }
      for (float [] station : stations) {
        addNewel(mesh, station [0], station [1], station [2], station [3] + 4, postSize, "turned".equals(newel), postMaterial);
        built.newels++;
      }
    }
    return built;
  }

  /**
   * Returns the index of the newel at a point, added if none stands there yet.
   */
  private static int addStation(List<float []> stations, float x, float z, float base) {
    for (int i = 0; i < stations.size(); i++) {
      if (Math.hypot(stations.get(i) [0] - x, stations.get(i) [1] - z) < 2 && Math.abs(stations.get(i) [2] - base) < 2) {
        return i;
      }
    }
    stations.add(new float [] {x, z, base, base});
    return stations.size() - 1;
  }

  // The radius of a turned newel along its turned part, from its foot (0) to its top (1), for a radius of 1
  private static final float [][] NEWEL_PROFILE = {
      {0, 0.62f}, {0.04f, 0.95f}, {0.08f, 0.62f}, {0.11f, 0.8f}, {0.2f, 0.98f}, {0.42f, 0.74f}, {0.7f, 0.56f},
      {0.86f, 0.62f}, {0.9f, 0.9f}, {0.94f, 0.6f}, {0.97f, 0.9f}, {1, 0.6f}};
  private static final float [][] BALL_PROFILE = {
      {0, 0.35f}, {0.08f, 0.6f}, {0.22f, 0.86f}, {0.4f, 1}, {0.58f, 0.95f}, {0.76f, 0.78f}, {0.9f, 0.5f}, {1, 0.08f}};

  /**
   * Adds a newel standing at (x, z) from <code>base</code> to <code>top</code>, with its cap.
   */
  private static void addNewel(AssistantMeshBuilder mesh, float x, float z, float base, float top, float size, boolean turned,
                               AssistantMeshBuilder.Material material) {
    float half = size / 2;
    if (turned && top - base > 70) {
      // A square foot, a turned shaft, and a square block where the rails come
      float foot = base + 24;
      float block = top - 20;
      mesh.addBox(x - half, base, z - half, x + half, foot, z + half, material);
      addLathe(mesh, x, z, foot, block, NEWEL_PROFILE, half, 12, material);
      mesh.addBox(x - half, block, z - half, x + half, top, z + half, material);
      mesh.addBox(x - half - 1, top, z - half - 1, x + half + 1, top + 1.8f, z + half + 1, material);
      addLathe(mesh, x, z, top + 1.8f, top + 1.8f + size * 0.95f, BALL_PROFILE, half * 0.95f, 12, material);
    } else {
      mesh.addBox(x - half, base, z - half, x + half, top, z + half, material);
      // A cap wider than the post, under a low pyramid
      float cap = half + 1.2f;
      mesh.addBox(x - cap, top, z - cap, x + cap, top + 2, z + cap, material);
      float [] apex = {x, top + 2 + size * 0.3f, z};
      float [][] corners = {{x - half, top + 2, z - half}, {x + half, top + 2, z - half}, {x + half, top + 2, z + half},
                            {x - half, top + 2, z + half}};
      float [] center = {x, top + 2, z};
      for (int i = 0; i < 4; i++) {
        mesh.addOutward(new float [][] {corners [i], corners [(i + 1) % 4], apex}, center, material);
      }
    }
  }

  /**
   * Adds a shape turned on a lathe around the vertical at (x, z).
   * @param profile its radius along its height, from 0 to 1, for a radius of 1
   */
  private static void addLathe(AssistantMeshBuilder mesh, float x, float z, float bottom, float top, float [][] profile,
                               float radius, int sides, AssistantMeshBuilder.Material material) {
    float [][][] rings = new float [profile.length][sides][];
    for (int i = 0; i < profile.length; i++) {
      float height = bottom + (top - bottom) * profile [i][0];
      for (int j = 0; j < sides; j++) {
        double angle = 2 * Math.PI * j / sides;
        rings [i][j] = new float [] {(float)(x + Math.cos(angle) * profile [i][1] * radius), height,
                                     (float)(z + Math.sin(angle) * profile [i][1] * radius)};
      }
    }
    for (int i = 0; i + 1 < rings.length; i++) {
      float [] center = {x, (rings [i][0][1] + rings [i + 1][0][1]) / 2, z};
      for (int j = 0; j < sides; j++) {
        int next = (j + 1) % sides;
        mesh.addOutward(new float [][] {rings [i][j], rings [i][next], rings [i + 1][next], rings [i + 1][j]}, center, material);
      }
    }
  }

  // ---- The pieces that stay with their stairs ----

  private static Map<String, Object> getDescription(HomePieceOfFurniture piece) {
    String property = piece.getProperty(PART_PROPERTY);
    if (property == null) {
      return null;
    }
    try {
      Object parsed = JSONParser.parse(property);
      if (parsed instanceof Map) {
        Map<String, Object> description = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)parsed).entrySet()) {
          description.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return description;
      }
    } catch (IllegalArgumentException ex) {
      // Not a part
    }
    return null;
  }

  /**
   * Returns the railings and the runners built on stairs, of the given kind or of any kind.
   */
  private List<HomePieceOfFurniture> getParts(HomePieceOfFurniture stairs, String kind) {
    List<HomePieceOfFurniture> parts = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      Map<String, Object> description = getDescription(piece);
      if (description != null && stairs.getId().equals(description.get("stairs"))
          && (kind == null || kind.equals(description.get("kind")))) {
        parts.add(piece);
      }
    }
    return parts;
  }

  /**
   * Returns the piece of the given id, among the furniture of the home or in its groups if
   * <code>inGroups</code> is <code>true</code>.
   */
  private static HomePieceOfFurniture findPiece(List<HomePieceOfFurniture> furniture, Object id, boolean inGroups) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece.getId().equals(id)) {
        return piece;
      } else if (inGroups && piece instanceof HomeFurnitureGroup) {
        HomePieceOfFurniture found = findPiece(((HomeFurnitureGroup)piece).getFurniture(), id, true);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  private static String getSizeKey(HomePieceOfFurniture stairs) {
    return String.format(Locale.US, "%.2f,%.2f,%.2f,%b", stairs.getWidth(), stairs.getDepth(), stairs.getHeight(),
        stairs.isModelMirrored());
  }

  /**
   * The model, the size and the place of a part.
   */
  private static final class PartState {
    Content model;
    Content icon;
    Content planIcon;
    float   width;
    float   depth;
    float   height;
    float   x;
    float   y;
    float   elevation;
    float   angle;
    Level   level;
    boolean visible;
    String  description;

    static PartState of(HomePieceOfFurniture piece) {
      PartState state = new PartState();
      state.model = piece.getModel();
      state.icon = piece.getIcon();
      state.planIcon = piece.getPlanIcon();
      state.width = piece.getWidth();
      state.depth = piece.getDepth();
      state.height = piece.getHeight();
      state.x = piece.getX();
      state.y = piece.getY();
      state.elevation = piece.getElevation();
      state.angle = piece.getAngle();
      state.level = piece.getLevel();
      state.visible = piece.isVisible();
      state.description = piece.getProperty(PART_PROPERTY);
      return state;
    }

    void apply(HomePieceOfFurniture piece) {
      if (piece.getModel() != this.model) {
        piece.setModel(this.model);
        piece.setIcon(this.icon);
        piece.setPlanIcon(this.planIcon);
      }
      piece.setWidth(this.width);
      piece.setDepth(this.depth);
      piece.setHeight(this.height);
      piece.setX(this.x);
      piece.setY(this.y);
      piece.setElevation(this.elevation);
      piece.setAngle(this.angle);
      if (piece.getLevel() != this.level) {
        piece.setLevel(this.level);
      }
      piece.setVisible(this.visible);
      piece.setProperty(PART_PROPERTY, this.description);
    }

    boolean matches(PartState other) {
      return this.model == other.model && Math.abs(this.width - other.width) < 0.01f && Math.abs(this.depth - other.depth) < 0.01f
          && Math.abs(this.height - other.height) < 0.01f && Math.abs(this.x - other.x) < 0.01f && Math.abs(this.y - other.y) < 0.01f
          && Math.abs(this.elevation - other.elevation) < 0.01f && Math.abs(this.angle - other.angle) < 1E-4f
          && this.level == other.level && this.visible == other.visible
          && (this.description == null ? other.description == null : this.description.equals(other.description));
    }
  }

  /**
   * Returns the state a part should have beside its stairs: built again if their size changed
   * or if <code>rebuild</code> is <code>true</code>, at its place otherwise.
   * @param built filled with what was built, if not <code>null</code>
   */
  @SuppressWarnings("unchecked")
  private static PartState getPartState(HomePieceOfFurniture part, HomePieceOfFurniture stairs, Map<String, Object> description,
                                        boolean rebuild, Built [] built) throws IOException {
    PartState state = PartState.of(part);
    description = new LinkedHashMap<String, Object>(description);
    float [] offset = null;
    if (!rebuild && getSizeKey(stairs).equals(description.get("built")) && description.get("offset") instanceof List
        && ((List<?>)description.get("offset")).size() == 3) {
      List<?> values = (List<?>)description.get("offset");
      offset = new float [] {((Number)values.get(0)).floatValue(), ((Number)values.get(1)).floatValue(),
                             ((Number)values.get(2)).floatValue()};
    } else {
      HomeStairGeometry geometry = HomeStairGeometry.fromUnitBox(description.get("treads"),
          stairs.getWidth(), stairs.getDepth(), stairs.getHeight());
      if (stairs.isModelMirrored()) {
        geometry = geometry.getMirrored();
      }
      Map<String, Object> spec = description.get("spec") instanceof Map
          ? (Map<String, Object>)description.get("spec") : new LinkedHashMap<String, Object>();
      boolean railing = "railing".equals(description.get("kind"));
      Built result = railing ? buildRailing(geometry, spec) : buildRunner(geometry, spec);
      if (built != null) {
        built [0] = result;
      }
      AssistantGeneratedModel model = result.mesh.store(railing ? "railing" : "runner");
      float [] bounds = model.getBounds();
      offset = new float [] {(bounds [0] + bounds [3]) / 2, (bounds [2] + bounds [5]) / 2, bounds [1]};
      state.model = model.getModel();
      state.icon = model.getIcon();
      state.planIcon = model.getPlanIcon();
      state.width = model.getWidth();
      state.depth = model.getDepth();
      state.height = model.getHeight();
      description.put("built", getSizeKey(stairs));
      description.put("offset", Arrays.asList(new Object [] {Double.valueOf(offset [0]), Double.valueOf(offset [1]),
          Double.valueOf(offset [2])}));
      state.description = AssistantShapeCommands.toJson(description);
    }
    float [] place = toPlan(stairs, offset [0], offset [1]);
    state.x = place [0];
    state.y = place [1];
    state.elevation = stairs.getElevation() + offset [2];
    state.angle = stairs.getAngle();
    state.level = stairs.getLevel();
    state.visible = stairs.isVisible();
    return state;
  }

  private void applyState(final HomePieceOfFurniture part, final PartState state) {
    final PartState before = PartState.of(part);
    state.apply(part);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          before.apply(part);
        }

        @Override
        public void redo() {
          super.redo();
          state.apply(part);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
  }

  /**
   * Builds a railing or a runner on stairs, or builds again the one they have.
   * @return what was built
   */
  private Built setPart(HomePieceOfFurniture stairs, String kind, Map<String, Object> spec, String name,
                        int [] tally, HomePieceOfFurniture [] part) throws IOException {
    HomeStairGeometry geometry = getModelGeometry(stairs);
    Map<String, Object> description = new LinkedHashMap<String, Object>();
    description.put("stairs", stairs.getId());
    description.put("kind", kind);
    description.put("spec", spec);
    description.put("treads", geometry.toUnitBox(stairs.getWidth(), stairs.getDepth(), stairs.getHeight()));
    List<HomePieceOfFurniture> existing = getParts(stairs, kind);
    Built [] built = new Built [1];
    if (!existing.isEmpty()) {
      part [0] = existing.get(0);
      applyState(part [0], getPartState(part [0], stairs, description, true, built));
      delete(existing.subList(1, existing.size()), tally);
      tally [4]++;
    } else {
      // Built once to know its model, then placed beside its stairs
      boolean railing = "railing".equals(kind);
      HomeStairGeometry placed = stairs.isModelMirrored() ? geometry.getMirrored() : geometry;
      built [0] = railing ? buildRailing(placed, spec) : buildRunner(placed, spec);
      AssistantGeneratedModel model = built [0].mesh.store(railing ? "railing" : "runner");
      AssistantShapeCommands shapeCommands = this.executor.getShapeCommands();
      part [0] = shapeCommands.createPiece(name, model, stairs.getLevel(), true, railing ? "railing" : "runner");
      float [] bounds = model.getBounds();
      description.put("built", getSizeKey(stairs));
      description.put("offset", Arrays.asList(new Object [] {Double.valueOf((bounds [0] + bounds [3]) / 2),
          Double.valueOf((bounds [2] + bounds [5]) / 2), Double.valueOf(bounds [1])}));
      part [0].setProperty(PART_PROPERTY, AssistantShapeCommands.toJson(description));
      getPartState(part [0], stairs, description, false, null).apply(part [0]);
      Level level = part [0].getLevel();
      shapeCommands.add(part [0]);
      if (part [0].getLevel() != level) {
        part [0].setLevel(level);
      }
      tally [0]++;
    }
    return built [0];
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

  /**
   * Returns <code>true</code> if a part is where it was built beside the given stairs.
   */
  private static boolean isBeside(HomePieceOfFurniture part, HomePieceOfFurniture stairs, Map<String, Object> description) {
    if (!(description.get("offset") instanceof List) || ((List<?>)description.get("offset")).size() != 3) {
      return false;
    }
    List<?> offset = (List<?>)description.get("offset");
    float [] place = toPlan(stairs, ((Number)offset.get(0)).floatValue(), ((Number)offset.get(1)).floatValue());
    return Math.abs(place [0] - part.getX()) < 1 && Math.abs(place [1] - part.getY()) < 1
        && Math.abs(Math.sin((part.getAngle() - stairs.getAngle()) / 2)) < 1E-3;
  }

  /**
   * Gives the railings and the runners copied with their stairs the stairs they were copied with: a copy
   * keeps the id of the stairs of its original, on which it would come back otherwise. A copy made
   * without stairs becomes a piece like any other.
   */
  private static void relinkCopies(Home home) {
    Map<String, List<HomePieceOfFurniture>> partsByStairs = new LinkedHashMap<String, List<HomePieceOfFurniture>>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      Map<String, Object> description = getDescription(piece);
      if (description != null) {
        String key = description.get("stairs") + "/" + description.get("kind");
        if (partsByStairs.get(key) == null) {
          partsByStairs.put(key, new ArrayList<HomePieceOfFurniture>());
        }
        partsByStairs.get(key).add(piece);
      }
    }
    for (List<HomePieceOfFurniture> parts : new ArrayList<List<HomePieceOfFurniture>>(partsByStairs.values())) {
      if (parts.size() < 2) {
        continue;
      }
      boolean originalFound = false;
      for (HomePieceOfFurniture part : parts) {
        Map<String, Object> description = getDescription(part);
        HomePieceOfFurniture stairs = findPiece(home.getFurniture(), description.get("stairs"), false);
        if (stairs != null && !originalFound && isBeside(part, stairs, description)) {
          originalFound = true;
          continue;
        }
        // The stairs with the same model that it stands beside, and that have no such part yet
        HomePieceOfFurniture copiedStairs = null;
        for (HomePieceOfFurniture candidate : home.getFurniture()) {
          if (candidate != stairs && candidate.getProperty(PART_PROPERTY) == null
              && (stairs == null || candidate.getModel() == stairs.getModel() || candidate.getModel() != null
                  && candidate.getModel().equals(stairs.getModel()))
              && partsByStairs.get(candidate.getId() + "/" + description.get("kind")) == null
              && isBeside(part, candidate, description)) {
            copiedStairs = candidate;
            break;
          }
        }
        if (copiedStairs != null) {
          description.put("stairs", copiedStairs.getId());
          part.setProperty(PART_PROPERTY, AssistantShapeCommands.toJson(description));
          List<HomePieceOfFurniture> linked = new ArrayList<HomePieceOfFurniture>();
          linked.add(part);
          partsByStairs.put(copiedStairs.getId() + "/" + description.get("kind"), linked);
        } else if (stairs != null && originalFound) {
          part.setProperty(PART_PROPERTY, null);
        } else {
          originalFound = true;
        }
      }
    }
  }

  /**
   * Brings the railings and the runners back beside the stairs that moved, turned or changed size,
   * and removes the ones whose stairs aren't in the home anymore. Called after the commands of a turn.
   */
  void sync(int [] tally, List<String> notes) {
    relinkCopies(this.home);
    List<String> followed = new ArrayList<String>();
    List<HomePieceOfFurniture> orphans = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture part : new ArrayList<HomePieceOfFurniture>(this.home.getFurniture())) {
      Map<String, Object> description = getDescription(part);
      if (description == null) {
        continue;
      }
      HomePieceOfFurniture stairs = findPiece(this.home.getFurniture(), description.get("stairs"), false);
      if (stairs == null) {
        if (findPiece(this.home.getFurniture(), description.get("stairs"), true) == null) {
          orphans.add(part);
        }
        continue;
      }
      try {
        PartState state = getPartState(part, stairs, description, false, null);
        if (!state.matches(PartState.of(part))) {
          applyState(part, state);
          tally [4]++;
          followed.add("the " + description.get("kind") + " " + this.executor.getId(part) + " of " + this.executor.getId(stairs));
        }
      } catch (IOException ex) {
        // Left as it is
      } catch (RuntimeException ex) {
        // Left as it is
      }
    }
    if (!followed.isEmpty() && notes != null) {
      notes.add("Followed their stairs: " + followed.toString().replace("[", "").replace("]", ""));
    }
    if (!orphans.isEmpty()) {
      List<String> ids = new ArrayList<String>();
      for (HomePieceOfFurniture orphan : orphans) {
        ids.add(this.executor.getId(orphan));
      }
      delete(orphans, tally);
      if (notes != null) {
        notes.add("Removed with their stairs: " + ids.toString().replace("[", "").replace("]", ""));
      }
    }
  }

  /**
   * Keeps the railings and the runners with their stairs when the stairs are moved, turned, resized,
   * deleted or brought back by hand.
   */
  private static final class Follower implements CollectionListener<HomePieceOfFurniture>, PropertyChangeListener {
    private final Home home;
    private boolean    pending;
    /** The parts removed with stairs deleted by hand, by the id of the stairs: they come back with them. */
    private final Map<String, List<HomePieceOfFurniture>> removedParts = new HashMap<String, List<HomePieceOfFurniture>>();

    Follower(Home home) {
      this.home = home;
      for (HomePieceOfFurniture piece : home.getFurniture()) {
        piece.addPropertyChangeListener(this);
      }
      home.addFurnitureListener(this);
    }

    public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
      if (ev.getType() == CollectionEvent.Type.ADD) {
        ev.getItem().addPropertyChangeListener(this);
      } else {
        ev.getItem().removePropertyChangeListener(this);
      }
      schedule();
    }

    public void propertyChange(PropertyChangeEvent ev) {
      String name = ev.getPropertyName();
      if (HomePieceOfFurniture.Property.X.name().equals(name) || HomePieceOfFurniture.Property.Y.name().equals(name)
          || HomePieceOfFurniture.Property.ANGLE.name().equals(name) || HomePieceOfFurniture.Property.ELEVATION.name().equals(name)
          || HomePieceOfFurniture.Property.LEVEL.name().equals(name) || HomePieceOfFurniture.Property.WIDTH.name().equals(name)
          || HomePieceOfFurniture.Property.DEPTH.name().equals(name) || HomePieceOfFurniture.Property.HEIGHT.name().equals(name)
          || HomePieceOfFurniture.Property.MODEL_MIRRORED.name().equals(name)
          || HomePieceOfFurniture.Property.VISIBLE.name().equals(name)) {
        schedule();
      }
    }

    private void schedule() {
      // The commands of a turn bring the parts back themselves, in a way that can be undone with them
      if (turnDepth > 0 || this.pending || !java.awt.EventQueue.isDispatchThread()) {
        return;
      }
      boolean parts = !this.removedParts.isEmpty();
      for (HomePieceOfFurniture piece : this.home.getFurniture()) {
        if (parts) {
          break;
        }
        parts = piece.getProperty(PART_PROPERTY) != null;
      }
      if (!parts) {
        return;
      }
      this.pending = true;
      java.awt.EventQueue.invokeLater(new Runnable() {
          public void run() {
            pending = false;
            if (turnDepth == 0) {
              follow();
            }
          }
        });
    }

    private void follow() {
      relinkCopies(this.home);
      for (HomePieceOfFurniture part : new ArrayList<HomePieceOfFurniture>(this.home.getFurniture())) {
        Map<String, Object> description = getDescription(part);
        if (description == null) {
          continue;
        }
        Object id = description.get("stairs");
        HomePieceOfFurniture stairs = findPiece(this.home.getFurniture(), id, false);
        if (stairs == null) {
          if (findPiece(this.home.getFurniture(), id, true) == null) {
            // Deleted with its stairs, and kept for the day they come back
            List<HomePieceOfFurniture> removed = this.removedParts.get(String.valueOf(id));
            if (removed == null) {
              removed = new ArrayList<HomePieceOfFurniture>();
              this.removedParts.put(String.valueOf(id), removed);
            }
            removed.add(part);
            this.home.deletePieceOfFurniture(part);
          }
          continue;
        }
        try {
          PartState state = getPartState(part, stairs, description, false, null);
          if (!state.matches(PartState.of(part))) {
            state.apply(part);
          }
        } catch (IOException ex) {
          // Left as it is
        } catch (RuntimeException ex) {
          // Left as it is
        }
      }
      for (String id : new ArrayList<String>(this.removedParts.keySet())) {
        HomePieceOfFurniture stairs = findPiece(this.home.getFurniture(), id, false);
        if (stairs != null) {
          for (HomePieceOfFurniture part : this.removedParts.remove(id)) {
            if (!this.home.getFurniture().contains(part)) {
              this.home.addPieceOfFurniture(part);
              part.setLevel(stairs.getLevel());
            }
          }
        }
      }
    }
  }

  // ---- Commands ----

  private HomePieceOfFurniture getStairs(AssistantCommand command) throws IOException {
    String token = command.getString("id") != null ? command.getString("id") : command.getString("stairs");
    if (token != null) {
      for (HomePieceOfFurniture piece : this.home.getFurniture()) {
        if (token.trim().equalsIgnoreCase(this.executor.getId(piece))) {
          return piece;
        }
      }
    }
    throw new IOException(token == null ? "give the staircase with \"id\"" : "no piece has the id " + token);
  }

  private String describeParts(List<HomePieceOfFurniture> parts) {
    List<String> ids = new ArrayList<String>();
    for (HomePieceOfFurniture part : parts) {
      ids.add(this.executor.getId(part));
    }
    return ids.toString().replace("[", "").replace("]", "");
  }

  private void setRunner(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture stairs = getStairs(command);
    Map<String, Object> parameters = command.getParameters();
    boolean remove = Boolean.FALSE.equals(parameters.get("runner")) || "false".equals(parameters.get("runner"))
        || command.getBoolean("remove", false) || Boolean.FALSE.equals(parameters.get("width"));
    List<HomePieceOfFurniture> existing = getParts(stairs, "runner");
    if (remove) {
      if (existing.isEmpty()) {
        notes.add(label(stairs) + " has no runner made by set_stair_runner");
      } else {
        String ids = describeParts(existing);
        delete(existing, tally);
        notes.add("Removed the runner " + ids + " of " + label(stairs)
            + ". Its treads and its risers keep their color: set_material changes it");
      }
      return;
    }
    Map<String, Object> spec = new LinkedHashMap<String, Object>();
    if (!existing.isEmpty()) {
      // The options it had, unless they are given again
      Map<String, Object> description = getDescription(existing.get(0));
      if (description != null && description.get("spec") instanceof Map) {
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)description.get("spec")).entrySet()) {
          spec.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
    }
    for (String key : new String [] {"width", "color", "finish", "thickness"}) {
      if (parameters.containsKey(key)) {
        if (parameters.get(key) == null) {
          spec.remove(key);
        } else {
          spec.put(key, parameters.get(key));
        }
      }
    }
    String finish = spec.get("finish") != null ? AssistantFinishes.getName(spec.get("finish")) : "fabric";
    if (finish == null || "custom".equals(finish)) {
      throw new IOException("the \"finish\" of a runner is one of " + AssistantFinishes.NAMES);
    }
    Integer edgeColor = null;
    if (command.getString("edge_color") != null) {
      edgeColor = AssistantCommandExecutor.parseColor(command.getString("edge_color"));
      if (edgeColor == null) {
        throw new IOException("\"" + command.getString("edge_color") + "\" isn't a color: give \"#RRGGBB\"");
      }
    }
    HomePieceOfFurniture [] part = new HomePieceOfFurniture [1];
    Built built;
    try {
      built = setPart(stairs, "runner", spec, "Stair runner", tally, part);
    } catch (IOException ex) {
      throw new IOException(ex.getMessage().startsWith("no steps") || ex.getMessage().startsWith("the steps")
          ? ex.getMessage() : label(stairs) + ": " + ex.getMessage());
    }
    // What the runner does with light
    String partId = this.executor.getId(part [0]);
    Map<String, Object> material = new LinkedHashMap<String, Object>();
    material.put("ids", Arrays.asList(new Object [] {partId}));
    material.put("material", "Runner");
    material.put("finish", finish);
    this.executor.applySubCommand(new AssistantCommand("set_material", material), new int [tally.length], new ArrayList<String>());
    StringBuilder text = new StringBuilder((existing.isEmpty() ? "Laid the runner " : "Laid again the runner ") + partId + " on "
        + label(stairs) + ": " + format(built.width) + " cm wide, on " + built.steps + " treads and risers"
        + (built.landings > 0 ? " and " + built.landings + (built.landings == 1 ? " landing" : " landings") : "")
        + ", centered and wrapped around the nosings, " + finish.replace('_', ' ')
        + String.format(" #%06X", color(spec, "color", 0xE3D9C6)) + ". It moves, turns, is resized and is deleted with the stairs; "
        + "{\"action\":\"set_stair_runner\",\"id\":\"" + this.executor.getId(stairs) + "\",\"runner\":false} removes it");
    if (spec.get("width") instanceof Number && ((Number)spec.get("width")).floatValue() > built.width + 0.5f) {
      text.append(". It is narrower than the ").append(format(((Number)spec.get("width")).floatValue()))
          .append(" cm asked, to leave 2 cm of each tread at both sides");
    }
    notes.add(text.toString());
    if (edgeColor != null) {
      colorSteps(stairs, edgeColor.intValue(), tally, notes);
    }
    for (String key : parameters.keySet()) {
      if (!RUNNER_KEYS.contains(key) && !key.startsWith("_")) {
        notes.add("set_stair_runner doesn't know \"" + key + "\", which had no effect: its keys are "
            + RUNNER_KEYS.subList(1, RUNNER_KEYS.size()));
      }
    }
  }

  /**
   * Gives a color to the treads and the risers of stairs.
   */
  private void colorSteps(HomePieceOfFurniture stairs, int color, int [] tally, List<String> notes) {
    String hex = String.format("#%06X", color & 0xFFFFFF);
    String stairsId = this.executor.getId(stairs);
    List<String> materials = new ArrayList<String>();
    try {
      if (stairs.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY) == null) {
        materials.addAll(getModelGeometry(stairs).getStepMaterials());
      }
    } catch (IOException ex) {
      // The whole piece
    }
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    parameters.put("ids", Arrays.asList(new Object [] {stairsId}));
    List<String> subNotes = new ArrayList<String>();
    if (materials.isEmpty()) {
      parameters.put("color", hex);
      this.executor.applySubCommand(new AssistantCommand("set_color", parameters), tally, subNotes);
      notes.add("Colored " + label(stairs) + " " + hex + ", which shows at the sides of the runner: its steps have no material "
          + "of their own, so the whole piece took the color");
    } else {
      Map<String, Object> colors = new LinkedHashMap<String, Object>();
      for (String material : materials) {
        colors.put(material, hex);
      }
      parameters.put("materials", colors);
      this.executor.applySubCommand(new AssistantCommand("set_material", parameters), tally, subNotes);
      notes.add("Colored the materials " + materials + " of " + label(stairs) + " " + hex
          + ", which show at the sides of the runner");
    }
  }

  /**
   * Hides or shows the handrail of the model of stairs.
   * @return a sentence that tells what was done
   */
  private String showOwnRailing(HomePieceOfFurniture stairs, boolean shown, int [] tally) {
    if (stairs.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY) != null) {
      String flights = stairs.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY);
      // The model of stairs built with a handrail is higher than their steps
      boolean railed = false;
      try {
        float modelHeight = Float.parseFloat(flights.substring(0, flights.indexOf('|')).split(",") [2].trim());
        float rise = 0;
        for (String flight : flights.substring(flights.indexOf('|') + 1).split(";")) {
          String [] values = flight.split(",");
          if (values.length >= 8) {
            rise = Math.max(rise, Float.parseFloat(values [7].trim()));
          }
        }
        railed = modelHeight > rise + 1;
      } catch (RuntimeException ex) {
        // Unknown
      }
      return railed && !shown
          ? "The handrail that add_stairs built is a part of the model of these stairs and can't be hidden: "
              + "add_stairs without \"railing\" builds them without it"
          : null;
    }
    HomeStairGeometry geometry;
    try {
      geometry = getModelGeometry(stairs);
    } catch (IOException ex) {
      return null;
    }
    String stairsId = this.executor.getId(stairs);
    List<String> materials = geometry.getRailingMaterials();
    if (materials.isEmpty()) {
      return !shown && !geometry.getSharedRailingMaterials().isEmpty()
          ? "The handrail of the model of " + stairsId + " shares its material " + geometry.getSharedRailingMaterials()
              + " with its steps, so it can't be hidden alone"
          : !shown && !geometry.hasOwnRailing() ? "The model of " + stairsId + " has no part named after a handrail to hide" : null;
    }
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    parameters.put("ids", Arrays.asList(new Object [] {stairsId}));
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    for (String material : materials) {
      Map<String, Object> value = new LinkedHashMap<String, Object>();
      value.put("visible", Boolean.valueOf(shown));
      values.put(material, value);
    }
    parameters.put("materials", values);
    this.executor.applySubCommand(new AssistantCommand("set_material", parameters), tally, new ArrayList<String>());
    return (shown ? "Showed again" : "Hid") + " the handrail of the model of " + stairsId + ": its materials " + materials
        + (shown ? "" : " aren't drawn anymore (set_material with \"visible\":true shows one again)")
        + (geometry.getSharedRailingMaterials().isEmpty() ? ""
            : "; " + geometry.getSharedRailingMaterials() + " is shared with its steps and stays");
  }

  /**
   * Changes the railing of stairs, as <code>modify_furniture</code> asks with <code>railing</code>:
   * <code>false</code> hides the handrail of their model and removes the one built on them, options
   * build one, <code>true</code> shows the handrail of the model again.
   * @return <code>true</code> if something changed
   */
  boolean setRailing(HomePieceOfFurniture stairs, Object value, int [] tally, List<String> notes) {
    try {
      List<HomePieceOfFurniture> existing = getParts(stairs, "railing");
      if (value instanceof Boolean || value == null || "false".equals(value) || "true".equals(value)
          || "none".equals(value) || "model".equals(value)) {
        boolean shown = Boolean.TRUE.equals(value) || "true".equals(value) || "model".equals(value);
        if (!isStaircase(stairs)) {
          getModelGeometry(stairs);
        }
        int count = tally [4];
        String hidden = showOwnRailing(stairs, shown, tally);
        if (hidden != null) {
          notes.add(hidden);
        }
        if (!existing.isEmpty()) {
          String ids = describeParts(existing);
          delete(existing, tally);
          notes.add("Removed the railing " + ids + " built on " + label(stairs));
        } else if (hidden == null) {
          notes.add(label(stairs) + " has no handrail to " + (shown ? "show again" : "hide"));
        }
        return tally [4] > count || !existing.isEmpty();
      } else if (!(value instanceof Map)) {
        throw new IOException("\"railing\" is false to hide the handrail of the stairs, true to show it again, or the options of "
            + "the railing to build: {\"style\":\"square\",\"color\":\"#FFFFFF\",\"rail_color\":\"#3B2416\"}");
      }
      Map<String, Object> spec = new LinkedHashMap<String, Object>();
      if (!existing.isEmpty()) {
        Map<String, Object> description = getDescription(existing.get(0));
        if (description != null && description.get("spec") instanceof Map) {
          for (Map.Entry<?, ?> entry : ((Map<?, ?>)description.get("spec")).entrySet()) {
            spec.put(String.valueOf(entry.getKey()), entry.getValue());
          }
        }
      }
      List<String> unknown = new ArrayList<String>();
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)value).entrySet()) {
        String key = String.valueOf(entry.getKey());
        if (!RAILING_KEYS.contains(key)) {
          unknown.add(key);
        } else if (entry.getValue() == null) {
          spec.remove(key);
        } else {
          spec.put(key, entry.getValue());
        }
      }
      HomeStairGeometry geometry = getGeometry(stairs);
      String side = spec.get("side") != null ? spec.get("side").toString().trim().toLowerCase(Locale.ENGLISH) : null;
      String sideReason = "";
      if (side == null || "open".equals(side) || "auto".equals(side)) {
        int defaultSide = getDefaultSide(stairs, geometry);
        side = defaultSide < 0 ? "left" : defaultSide > 0 ? "right" : "both";
        sideReason = geometry.hasOwnRailing() && geometry.getRailingSide() != 0 ? ", where the handrail of the model was"
            : defaultSide != 0 ? ", the side that no wall closes" : "";
        spec.put("side", side);
      }
      HomePieceOfFurniture [] part = new HomePieceOfFurniture [1];
      Built built = setPart(stairs, "railing", spec, "Stair railing", tally, part);
      String hidden = showOwnRailing(stairs, false, tally);
      notes.add((existing.isEmpty() ? "Built the railing " : "Built again the railing ") + this.executor.getId(part [0]) + " on "
          + built.sides + " of " + label(stairs) + " for who climbs" + sideReason + ": style " + built.style + ", " + built.newels
          + " newels, " + built.balusters + " balusters standing on the treads " + format(built.clearGap)
          + " cm apart at most, a handrail " + format(built.height) + " cm above the nosings. It moves, turns, is resized and is "
          + "deleted with the stairs; modify_furniture with \"railing\":{...} changes it, \"railing\":false removes it"
          + (built.clearGap > 10.2f ? ". The space between two balusters is more than the 10 cm (4 in) that building codes allow: "
              + "lower \"spacing\"" : ""));
      if (hidden != null) {
        notes.add(hidden);
      }
      if (!unknown.isEmpty()) {
        notes.add("The railing of stairs doesn't know " + unknown + ", which had no effect: its keys are " + RAILING_KEYS);
      }
      return true;
    } catch (IOException ex) {
      String message = ex.getMessage();
      notes.add("Couldn't change the railing of " + this.executor.getId(stairs) + " (" + message + ")");
      return false;
    }
  }

  // ---- The height stairs climb ----

  /**
   * Reports the stairs whose top tread isn't at the floor of the level they reach.
   */
  List<HomeDiagnostics.Issue> check() {
    List<HomeDiagnostics.Issue> issues = new ArrayList<HomeDiagnostics.Issue>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (!isStaircase(piece) || !piece.isVisible() || piece.getLevel() == null || !piece.getLevel().isViewable()) {
        continue;
      }
      HomeStairGeometry geometry;
      try {
        geometry = getModelGeometry(piece);
      } catch (IOException ex) {
        continue;
      } catch (RuntimeException ex) {
        continue;
      }
      if (geometry.getTreads().size() < 3 || geometry.isTopUncertain()) {
        continue;
      }
      float base = piece.getLevel().getElevation() + piece.getElevation();
      float riser = geometry.getRiser();
      // Stairs that end with a riser reach the floor one riser above their top tread
      float top = geometry.getTop() + (geometry.isTopRiser() ? riser : 0);
      Level reached = null;
      for (Level level : this.home.getLevels()) {
        if (level.getElevation() > base + 1.5f * riser
            && (reached == null || Math.abs(level.getElevation() - base - top) < Math.abs(reached.getElevation() - base - top))) {
          reached = level;
        }
      }
      if (reached == null) {
        continue;
      }
      float difference = base + top - reached.getElevation();
      if (Math.abs(difference) <= 2 || Math.abs(difference) > Math.max(45, 2.5f * riser)) {
        continue;
      }
      // Counted from the height climbed: the curved treads of a model aren't all found
      int risers = Math.max(1, Math.round(top / riser));
      float newHeight = piece.getHeight() * (reached.getElevation() - base) / top;
      float newRiser = riser * newHeight / piece.getHeight();
      boolean oneRiser = Math.abs(Math.abs(difference) - riser) < 0.25f * riser;
      String message = (geometry.isTopRiser() ? "The top riser of " + label(piece) + " ends " : label(piece) + "'s top tread is ")
          + tenths(Math.abs(difference)) + " cm " + (difference > 0 ? "above" : "below") + " the floor of " + reached.getName()
          + (oneRiser ? difference > 0 ? " (one riser too many)" : " (one riser too few)"
              : difference < 0 ? " (the stairs stop short of it)" : "")
          + ": its " + risers + " risers of " + tenths(riser) + " cm climb " + tenths(top) + " cm for "
          + tenths(reached.getElevation() - base) + " cm between the floors. fix_home rescales its height from "
          + tenths(piece.getHeight()) + " to " + tenths(newHeight) + " cm, which makes risers of "
          + tenths(newRiser)
          + " cm and brings its top " + (geometry.isTopRiser() ? "riser" : "tread") + " flush with that floor";
      issues.add(new HomeDiagnostics.Issue(HomeDiagnostics.Type.STAIRS_TOP_MISMATCH, message, piece, null, true, newHeight)
          .setData(new Object [] {reached.getName(), Float.valueOf(newRiser)}));
    }
    return issues;
  }

  /**
   * Gives stairs the height that brings their top tread at the floor they reach, and returns what was done.
   * The change is recorded by the caller.
   */
  String rescale(HomePieceOfFurniture stairs, HomeDiagnostics.Issue issue) {
    float oldHeight = stairs.getHeight();
    stairs.setHeight(issue.getValue());
    Object [] data = issue.getData() instanceof Object [] ? (Object [])issue.getData() : new Object [] {"the level above", null};
    return "Rescaled the height of " + label(stairs) + " from " + tenths(oldHeight) + " to "
        + tenths(issue.getValue())
        + " cm: its top is flush with the floor of " + data [0]
        + (data [1] != null ? ", with risers of " + tenths(((Float)data [1]).floatValue()) + " cm" : "");
  }
}

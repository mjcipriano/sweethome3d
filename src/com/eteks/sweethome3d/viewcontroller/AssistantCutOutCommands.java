/*
 * AssistantCutOutCommands.java 29 nov. 2026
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
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;

/**
 * The command <code>set_cutout</code>, which sets the opening that a staircase, or another piece,
 * cuts in the floors and the ceilings it passes: its whole footprint, a rectangle or an outline
 * placed from its center, which may be smaller than the piece or go beyond it, or nothing.
 * <br>The outline is kept as the piece always kept it, a path in the square of its width and its
 * depth, so every version of the program cuts the same opening.
 * @author Sweet Home 3D contributors
 */
class AssistantCutOutCommands {
  /** The cut-out of the whole footprint of a piece. */
  static final String FOOTPRINT_SHAPE = "M0,0 v1 h1 v-1 z";
  /** The farthest a cut-out goes from the center of its piece, in widths or depths of the piece. */
  private static final float MAX_EXTENT = 10;

  private static final List<String> SET_CUTOUT_KEYS = Arrays.asList("action", "id", "mode", "rect", "points", "plan_points",
      "margins", "offset", "bottom", "top", "cuts", "headroom", "volumes");
  static final String CUT_OUT_VOLUMES_PROPERTY = "com.eteks.sweethome3d.cutVolumes";
  private static final List<String> VOLUME_KEYS = Arrays.asList("mode", "rect", "points", "plan_points",
      "margins", "offset", "bottom", "top", "cuts", "headroom");
  /** The headroom over the steps of stairs, in cm: 6 ft 8 in. */
  static final float DEFAULT_HEADROOM = 203.2f;
  /** The properties read by the 3D view, where the opening of a piece starts and stops and what it cuts. */
  static final String CUT_OUT_BOTTOM_PROPERTY = "com.eteks.sweethome3d.cutOutBottom";
  static final String CUT_OUT_TOP_PROPERTY = "com.eteks.sweethome3d.cutOutTop";
  static final String CUT_OUT_PARTS_PROPERTY = "com.eteks.sweethome3d.cutOutParts";

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;
  // Set while a command asks for the roofs over the opening to be cut too
  private boolean                        cutRoofs;

  AssistantCutOutCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    if (!"set_cutout".equals(action) && !"set_cut_out".equals(action)) {
      return false;
    }
    try {
      this.cutRoofs = false;
      setCutOut(command, tally, notes);
      if (this.cutRoofs) {
        cutRoofs(command, tally, notes);
      }
    } catch (IOException ex) {
      notes.add("Ignored set_cutout: " + ex.getMessage());
    } finally {
      this.cutRoofs = false;
    }
    return true;
  }

  static String getReference() {
    return "  {\"action\":\"set_cutout\",\"id\":\"F1\",\"rect\":{\"left\":N,\"right\":N,\"front\":N,\"back\":N}}  "
        + "(sets the opening that stairs, or any piece, cut in the floors and the ceilings they pass, which is their whole footprint "
        + "otherwise: a rectangle given by its distances in cm from the center of the piece, to the left, the right, the front and "
        + "the back of the piece as the plan shows it, each one the half of the piece by default and free to go beyond the piece, "
        + "for a well longer or wider than the stairs; or \"points\":[[right,front],...] an outline in cm from the center, or "
        + "\"plan_points\":[[x,y],...] an outline in the coordinates of the plan, as the opening over the upper flight only. "
        + "\"margins\":{\"left\":N,...} grow each side of the outline, or shrink it when negative, and \"offset\":{\"right\":N,"
        + "\"front\":N} moves it. \"mode\":\"footprint\" puts back the whole footprint, \"mode\":\"headroom\" computes the opening of "
        + "stairs made by add_stairs from their steps: the part where the floor above is less than \"headroom\":N cm (203.2) over "
        + "a step; \"mode\":\"none\" stops the piece from "
        + "cutting anything. The outline turns, moves and stretches with the piece. \"bottom\":N and \"top\":N, in cm above "
        + "the bottom of the piece, limit the heights between which it cuts, which are its bottom and its top otherwise: a top "
        + "under the ceiling of a room open on two stories leaves that ceiling whole (null puts back the default); "
        + "\"cuts\":[\"floors\"] or [\"ceilings\"] cuts only those, and \"roofs\" with them also cuts the outline as a hole in the "
        + "roofs built by add_roof over it, for the shaft of a skylight or the chase of a chimney. The answer gives the outline in the plan and "
        + "the floors it opens; describe_item tells it too. \"volumes\":[{\"plan_points\":[...],\"top\":250,\"cuts\":[\"floors\"]},"
        + "{\"rect\":{...},\"bottom\":250}] gives the piece several openings, 8 at most, each with its own outline, heights and "
        + "\"cuts\": the floor opened over the upper flight only, and a wider well in the ceiling above)\n";
  }

  private static String describeOutline(float [][] points) {
    StringBuilder text = new StringBuilder("[");
    for (int i = 0; i < points.length; i++) {
      text.append(i > 0 ? "," : "").append('[').append(format(points [i][0])).append(',').append(format(points [i][1])).append(']');
    }
    return text.append(']').toString();
  }

  private static String format(double value) {
    return HomeDefects.format(Math.round(value * 10) / 10.);
  }

  private static float getSide(Map<?, ?> map, String key, float defaultValue, String name) throws IOException {
    Object value = map.get(key);
    if (value == null) {
      return defaultValue;
    } else if (!(value instanceof Number) || Math.abs(((Number)value).doubleValue()) > 1E5) {
      throw new IOException("\"" + name + "\" gives distances in cm with \"left\", \"right\", \"front\" and \"back\"");
    }
    return ((Number)value).floatValue();
  }

  private static void checkKeys(Map<?, ?> map, String name, String... keys) throws IOException {
    for (Object key : map.keySet()) {
      if (!Arrays.asList(keys).contains(String.valueOf(key))) {
        throw new IOException("\"" + key + "\" isn't a key of \"" + name + "\": " + Arrays.asList(keys));
      }
    }
  }

  /**
   * Returns the points of the plan of an outline given in cm from the center of a piece,
   * toward the right and the front of the piece as the plan shows it.
   */
  private static float [][] toPlan(HomePieceOfFurniture piece, List<float []> outline) {
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    float [][] points = new float [outline.size()][];
    for (int i = 0; i < points.length; i++) {
      float right = outline.get(i) [0];
      float front = outline.get(i) [1];
      points [i] = new float [] {(float)(piece.getX() + right * cos - front * sin), (float)(piece.getY() + right * sin + front * cos)};
    }
    return points;
  }

  /**
   * Returns the outline in the plan of the opening that a piece cuts, or <code>null</code> if it cuts none
   * or if its shape isn't made of straight lines only.
   */
  static float [][] getPlanOutline(HomePieceOfFurniture piece) {
    List<float []> outline = getOutline(piece);
    return outline != null ? toPlan(piece, outline) : null;
  }

  /**
   * Returns the outline of the opening of a piece in cm from its center, read from the path it keeps.
   */
  private static List<float []> getOutline(HomePieceOfFurniture piece) {
    return getOutline(piece, piece.getStaircaseCutOutShape());
  }

  /**
   * Returns the outline of a path of a piece in cm from its center.
   */
  private static List<float []> getOutline(HomePieceOfFurniture piece, String shape) {
    if (shape == null) {
      return null;
    }
    List<float []> unitPoints = new ArrayList<float []>();
    if (FOOTPRINT_SHAPE.equalsIgnoreCase(shape.trim())) {
      unitPoints.addAll(Arrays.asList(new float [] {0, 0}, new float [] {1, 0}, new float [] {1, 1}, new float [] {0, 1}));
    } else {
      // The paths this class writes: M x,y L x,y ... Z
      String [] tokens = shape.trim().split("\\s+");
      if (tokens.length < 7 || !"M".equals(tokens [0]) || !"Z".equals(tokens [tokens.length - 1])) {
        return null;
      }
      try {
        for (int i = 1; i < tokens.length - 1; i += 2) {
          String [] coordinates = tokens [i].split(",");
          if (coordinates.length != 2 || i > 1 && !"L".equals(tokens [i - 1])) {
            return null;
          }
          unitPoints.add(new float [] {Float.parseFloat(coordinates [0]), Float.parseFloat(coordinates [1])});
        }
      } catch (NumberFormatException ex) {
        return null;
      }
    }
    List<float []> outline = new ArrayList<float []>();
    for (float [] point : unitPoints) {
      float u = piece.isModelMirrored() ? 1 - point [0] : point [0];
      outline.add(new float [] {(u - 0.5f) * piece.getWidth(), (point [1] - 0.5f) * piece.getDepth()});
    }
    return outline;
  }

  /**
   * Returns a sentence about the opening that a piece cuts, or <code>null</code> if it cuts none.
   */
  String describeCutOut(HomePieceOfFurniture piece) {
    String shape = piece.getStaircaseCutOutShape();
    if (shape == null || piece instanceof HomeFurnitureGroup) {
      return null;
    } else if (piece.getProperty(CUT_OUT_VOLUMES_PROPERTY) != null) {
      String [] volumes = piece.getProperty(CUT_OUT_VOLUMES_PROPERTY).split("\\|");
      StringBuilder text = new StringBuilder("cuts " + volumes.length + (volumes.length == 1 ? " volume" : " volumes")
          + " in the floors and the ceilings it passes: ");
      for (int i = 0; i < volumes.length; i++) {
        String [] fields = volumes [i].split(";", 4);
        if (fields.length < 4) {
          continue;
        }
        List<float []> outline = getOutline(piece, fields [3]);
        text.append(i > 0 ? "; " : "").append(i + 1).append(": ")
            .append(outline != null ? "the outline " + describeOutline(toPlan(piece, outline)) + " of the plan" : "a shape of its own")
            .append(" from ").append(fields [0].length() > 0 ? fields [0] : "0").append(" to ")
            .append(fields [1].length() > 0 ? fields [1] : format(piece.getHeight())).append(" cm above its bottom")
            .append(fields [2].length() > 0 ? " (" + fields [2] + " only)" : "");
      }
      return text.toString();
    } else if (FOOTPRINT_SHAPE.equalsIgnoreCase(shape.trim())) {
      return "cuts the floors and the ceilings it passes over its whole footprint (set_cutout changes that)" + describeCuts(piece);
    }
    float [][] outline = getPlanOutline(piece);
    return "cuts the floors and the ceilings it passes over "
        + (outline != null ? "the outline " + describeOutline(outline) + " of the plan" : "a shape of its own") + describeCuts(piece);
  }

  /**
   * Returns what the opening of a piece cuts in the floors of the levels above it.
   */
  private String describeCuts(HomePieceOfFurniture piece) {
    float [][] outline = getPlanOutline(piece);
    if (outline == null) {
      return "";
    }
    Area opening = HomeDefects.getArea(outline);
    float [] elevations = getElevations(piece);
    float bottom = elevations [0];
    float top = elevations [1];
    String parts = piece.getProperty(CUT_OUT_PARTS_PROPERTY);
    String limits = (piece.getProperty(CUT_OUT_BOTTOM_PROPERTY) != null || piece.getProperty(CUT_OUT_TOP_PROPERTY) != null
            ? ", between " + format(bottom - piece.getGroundElevation()) + " and " + format(top - piece.getGroundElevation())
                + " cm above its bottom" : "")
        + (parts != null ? " (" + parts + " only)" : "");
    if (parts != null && parts.indexOf("floor") < 0) {
      return limits;
    }
    StringBuilder text = new StringBuilder();
    for (Room room : this.home.getRooms()) {
      Level level = room.getLevel();
      // The floors that the piece starts under and reaches
      if (level == null || !room.isFloorVisible() || room.getPointCount() < 3
          || !(bottom < level.getElevation() - 0.5f) || !(top >= level.getElevation() - level.getFloorThickness() - 0.5f)) {
        continue;
      }
      Area cut = HomeDefects.getArea(room.getPoints());
      if (!cut.getBounds2D().intersects(opening.getBounds2D())) {
        continue;
      }
      cut.intersect(opening);
      double surface = HomeDefects.getSurface(cut);
      if (surface >= 100) {
        text.append(text.length() > 0 ? ", " : "").append("the floor of ").append(this.executor.getId(room))
            .append(room.getName() != null ? " \"" + room.getName() + "\"" : "").append(" on ").append(level.getName())
            .append(" over ").append(HomeDefects.format(Math.round(surface / 100.) / 100.)).append(" m2");
      }
    }
    return limits + (text.length() > 0 ? ": it opens " + text : ": no floor of a room is over it");
  }

  /**
   * Returns the elevations between which a piece cuts floors and ceilings.
   */
  static float [] getElevations(HomePieceOfFurniture piece) {
    float bottom = piece.getGroundElevation();
    float [] elevations = {bottom, bottom + piece.getHeight()};
    String [] properties = {CUT_OUT_BOTTOM_PROPERTY, CUT_OUT_TOP_PROPERTY};
    for (int i = 0; i < properties.length; i++) {
      String value = piece.getProperty(properties [i]);
      if (value != null) {
        try {
          elevations [i] = bottom + Float.parseFloat(value.trim());
        } catch (NumberFormatException ex) {
          // The bottom or the top of the piece
        }
      }
    }
    return elevations;
  }

  /**
   * Cuts the outline of the opening of the piece of a command in the roofs built by <code>add_roof</code>
   * that are over it, as a hole of these roofs.
   */
  @SuppressWarnings("unchecked")
  private void cutRoofs(AssistantCommand command, int [] tally, List<String> notes) {
    List<Selectable> targets = this.executor.resolveTargets(command);
    if (targets.size() != 1 || !(targets.get(0) instanceof HomePieceOfFurniture)) {
      return;
    }
    HomePieceOfFurniture piece = (HomePieceOfFurniture)targets.get(0);
    float [][] outline = getPlanOutline(piece);
    if (outline == null) {
      notes.add("The roofs weren't cut: the opening of " + this.executor.getId(piece) + " isn't one outline");
      return;
    }
    Area opening = HomeDefects.getArea(outline);
    List<Object> hole = new ArrayList<Object>();
    for (float [] point : outline) {
      hole.add(Arrays.asList(new Object [] {Double.valueOf(Math.round(point [0] * 10) / 10.), Double.valueOf(Math.round(point [1] * 10) / 10.)}));
    }
    int count = 0;
    for (HomeRoofs.Roof roof : HomeRoofs.get(this.home)) {
      Area common = roof.model.getGeometry().getFootprint();
      common.intersect(opening);
      if (HomeDefects.getSurface(common) < 100
          || roof.elevation + roof.model.getGeometry().getMaxHeight() < piece.getGroundElevation()) {
        continue;
      }
      Map<String, Object> spec = HomeRoofs.getSpec(roof.piece);
      List<Object> holes = new ArrayList<Object>();
      List<Object> holePieces = new ArrayList<Object>();
      readHoles(spec, holes, holePieces);
      // The hole this piece cut before is replaced
      String pieceId = this.executor.getId(piece);
      for (int i = holes.size() - 1; i >= 0; i--) {
        if (pieceId.equals(holePieces.get(i))) {
          holes.remove(i);
          holePieces.remove(i);
        }
      }
      holes.add(hole);
      holePieces.add(pieceId);
      Map<String, Object> parameters = new java.util.LinkedHashMap<String, Object>();
      parameters.put("action", "modify_roof");
      parameters.put("roof", this.executor.getId(roof.piece));
      parameters.put("holes", holes);
      parameters.put("hole_pieces", holePieces);
      this.executor.applySubCommand(new AssistantCommand("modify_roof", parameters), tally, notes);
      count++;
    }
    if (count == 0) {
      notes.add("No roof built by add_roof is over the opening of " + this.executor.getId(piece) + ": no roof was cut");
    } else {
      notes.add("The opening was cut as a hole in " + count + (count == 1 ? " roof" : " roofs") + ". The hole follows the opening "
          + "of the piece when a command runs after it moved or changed; modify_roof with \"holes\":[] removes the holes of a roof");
    }
  }

  /**
   * Reads the holes of the description of a roof, with the id of the piece each one follows or <code>null</code>.
   */
  private static void readHoles(Map<String, Object> spec, List<Object> holes, List<Object> holePieces) {
    if (spec != null && spec.get("holes") instanceof List) {
      holes.addAll((List<?>)spec.get("holes"));
    }
    List<?> pieces = spec != null && spec.get("hole_pieces") instanceof List ? (List<?>)spec.get("hole_pieces") : null;
    for (int i = 0; i < holes.size(); i++) {
      Object id = pieces != null && i < pieces.size() ? pieces.get(i) : null;
      holePieces.add(id != null ? id.toString() : null);
    }
  }

  /**
   * Gives to the holes that pieces cut in roofs the outline that the opening of their piece has now,
   * and removes the ones of the pieces that are gone or cut nothing anymore.
   */
  void syncRoofHoles(int [] tally, List<String> notes) {
    for (HomePieceOfFurniture roofPiece : new ArrayList<HomePieceOfFurniture>(this.home.getFurniture())) {
      // Only the roofs with such holes are read
      String description = roofPiece.getProperty(AssistantShapeCommands.ROOF_SPEC_PROPERTY);
      if (description == null || description.indexOf("\"hole_pieces\"") < 0) {
        continue;
      }
      Map<String, Object> spec = HomeRoofs.getSpec(roofPiece);
      if (spec == null || !(spec.get("hole_pieces") instanceof List)) {
        continue;
      }
      List<Object> holes = new ArrayList<Object>();
      List<Object> holePieces = new ArrayList<Object>();
      readHoles(spec, holes, holePieces);
      boolean changed = false;
      for (int i = holes.size() - 1; i >= 0; i--) {
        if (holePieces.get(i) == null) {
          continue;
        }
        Object item = HomeItemIds.find(this.home, holePieces.get(i).toString());
        float [][] outline = item instanceof HomePieceOfFurniture && this.home.getFurniture().contains(item)
            && ((HomePieceOfFurniture)item).isVisible() ? getPlanOutline((HomePieceOfFurniture)item) : null;
        if (outline == null) {
          holes.remove(i);
          holePieces.remove(i);
          changed = true;
          continue;
        }
        List<Object> hole = new ArrayList<Object>();
        for (float [] point : outline) {
          hole.add(Arrays.asList(new Object [] {Double.valueOf(Math.round(point [0] * 10) / 10.), Double.valueOf(Math.round(point [1] * 10) / 10.)}));
        }
        if (!isSameHole(holes.get(i), hole)) {
          holes.set(i, hole);
          changed = true;
        }
      }
      if (changed) {
        Map<String, Object> parameters = new java.util.LinkedHashMap<String, Object>();
        parameters.put("action", "modify_roof");
        parameters.put("roof", this.executor.getId(roofPiece));
        parameters.put("holes", holes);
        parameters.put("hole_pieces", holePieces);
        List<String> roofNotes = new ArrayList<String>();
        this.executor.applySubCommand(new AssistantCommand("modify_roof", parameters), tally, roofNotes);
        notes.add("The holes of the roof " + this.executor.getId(roofPiece) + " followed the openings of the pieces that cut them"
            + (holes.isEmpty() ? ": it has none anymore" : ""));
      }
    }
  }

  private static boolean isSameHole(Object stored, List<Object> hole) {
    if (!(stored instanceof List) || ((List<?>)stored).size() != hole.size()) {
      return false;
    }
    for (int i = 0; i < hole.size(); i++) {
      Object point = ((List<?>)stored).get(i);
      List<?> newPoint = (List<?>)hole.get(i);
      if (!(point instanceof List) || ((List<?>)point).size() < 2 || !(((List<?>)point).get(0) instanceof Number)
          || !(((List<?>)point).get(1) instanceof Number)
          || Math.abs(((Number)((List<?>)point).get(0)).doubleValue() - ((Number)newPoint.get(0)).doubleValue()) > 0.5
          || Math.abs(((Number)((List<?>)point).get(1)).doubleValue() - ((Number)newPoint.get(1)).doubleValue()) > 0.5) {
        return false;
      }
    }
    return true;
  }

  /**
   * Sets properties of a piece in an undoable way.
   */
  private void setProperties(final HomePieceOfFurniture piece, final String [] names, final String [] newValues) {
    final String [] oldValues = new String [names.length];
    for (int i = 0; i < names.length; i++) {
      oldValues [i] = piece.getProperty(names [i]);
      piece.setProperty(names [i], newValues [i]);
    }
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          for (int i = 0; i < names.length; i++) {
            piece.setProperty(names [i], oldValues [i]);
          }
        }

        @Override
        public void redo() {
          super.redo();
          for (int i = 0; i < names.length; i++) {
            piece.setProperty(names [i], newValues [i]);
          }
        }

        @Override
        public String getPresentationName() {
          return "Cut-out";
        }
      });
  }

  /**
   * Gives to a piece several openings, each with its outline, its heights and what it cuts.
   */
  private void setVolumes(AssistantCommand command, final HomePieceOfFurniture piece, int [] tally, List<String> notes) throws IOException {
    Object value = command.getParameters().get("volumes");
    if (!(value instanceof List) || ((List<?>)value).isEmpty() || ((List<?>)value).size() > 8) {
      throw new IOException("\"volumes\" lists 1 to 8 openings, each as {\"rect\" or \"points\" or \"plan_points\", "
          + "\"bottom\", \"top\", \"cuts\"}");
    }
    for (String key : SET_CUTOUT_KEYS) {
      if (command.has(key) && !"action".equals(key) && !"id".equals(key) && !"volumes".equals(key)) {
        throw new IOException("with \"volumes\", \"" + key + "\" goes in each volume");
      }
    }
    StringBuilder volumes = new StringBuilder();
    StringBuilder union = new StringBuilder();
    double lowest = Double.MAX_VALUE;
    double highest = -Double.MAX_VALUE;
    int index = 0;
    for (Object item : (List<?>)value) {
      index++;
      if (!(item instanceof Map)) {
        throw new IOException("the volume " + index + " isn't an object");
      }
      Map<String, Object> spec = new java.util.LinkedHashMap<String, Object>();
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)item).entrySet()) {
        if (!VOLUME_KEYS.contains(String.valueOf(entry.getKey()))) {
          throw new IOException("\"" + entry.getKey() + "\" isn't a key of a volume: " + VOLUME_KEYS);
        }
        spec.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      if (!spec.containsKey("rect") && !spec.containsKey("points") && !spec.containsKey("plan_points") && !spec.containsKey("mode")) {
        spec.put("mode", "footprint");
      }
      String path;
      try {
        path = readShape(new AssistantCommand("set_cutout", spec), piece, new String [1]);
      } catch (IOException ex) {
        throw new IOException("volume " + index + ": " + ex.getMessage());
      }
      if (path == null) {
        throw new IOException("volume " + index + ": a volume has an outline; leave it out to cut nothing there");
      }
      double bottom = 0;
      double top = piece.getHeight();
      String bottomText = "";
      String topText = "";
      if (spec.get("bottom") instanceof Number) {
        bottom = ((Number)spec.get("bottom")).doubleValue();
        bottomText = format(bottom);
      }
      if (spec.get("top") instanceof Number) {
        top = ((Number)spec.get("top")).doubleValue();
        topText = format(top);
      }
      if (Math.abs(bottom) > 5000 || Math.abs(top) > 5000 || top - bottom < 1) {
        throw new IOException("volume " + index + ": it would start at " + format(bottom) + " cm and stop at " + format(top)
            + " cm above the bottom of the piece");
      }
      String parts = "";
      if (spec.get("cuts") != null) {
        List<String> cuts = new AssistantCommand("set_cutout", spec).getStringList("cuts");
        boolean floors = cuts.contains("floors") || cuts.contains("floor");
        boolean ceilings = cuts.contains("ceilings") || cuts.contains("ceiling");
        if (!floors && !ceilings) {
          throw new IOException("volume " + index + ": \"cuts\" lists \"floors\" and / or \"ceilings\"");
        }
        parts = floors == ceilings ? "" : floors ? "floors" : "ceilings";
      }
      lowest = Math.min(lowest, bottom);
      highest = Math.max(highest, top);
      volumes.append(volumes.length() > 0 ? "|" : "").append(bottomText).append(';').append(topText).append(';')
          .append(parts).append(';').append(path);
      union.append(union.length() > 0 ? " " : "").append(path);
    }
    // The shape that the versions which don't know volumes cut over the whole height of the piece: all the outlines
    final String newShape = union.toString();
    final String oldShape = piece.getStaircaseCutOutShape();
    piece.setStaircaseCutOutShape(newShape);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          piece.setStaircaseCutOutShape(oldShape);
        }

        @Override
        public void redo() {
          super.redo();
          piece.setStaircaseCutOutShape(newShape);
        }

        @Override
        public String getPresentationName() {
          return "Cut-out";
        }
      });
    setProperties(piece, new String [] {CUT_OUT_VOLUMES_PROPERTY, CUT_OUT_BOTTOM_PROPERTY, CUT_OUT_TOP_PROPERTY, CUT_OUT_PARTS_PROPERTY},
        new String [] {volumes.toString(), Math.abs(lowest) > 0.01 ? format(lowest) : null,
            Math.abs(highest - piece.getHeight()) > 0.01 ? format(highest) : null, null});
    tally [4]++;
    notes.add(this.executor.getId(piece) + " \"" + piece.getName() + "\" " + describeCutOut(piece));
    this.executor.warnUnknownKeys(command, SET_CUTOUT_KEYS);
  }

  /**
   * Reads the heights between which a piece cuts and what it cuts, and keeps them in an undoable way.
   * @return <code>true</code> if the command gave some of them
   */
  private boolean setVerticalExtent(AssistantCommand command, final HomePieceOfFurniture piece) throws IOException {
    if (!command.has("bottom") && !command.has("top") && !command.has("cuts")
        && !command.getParameters().containsKey("bottom") && !command.getParameters().containsKey("top")
        && !command.getParameters().containsKey("cuts")) {
      return false;
    }
    final String [] names = {CUT_OUT_BOTTOM_PROPERTY, CUT_OUT_TOP_PROPERTY, CUT_OUT_PARTS_PROPERTY};
    final String [] oldValues = new String [names.length];
    final String [] newValues = new String [names.length];
    for (int i = 0; i < names.length; i++) {
      oldValues [i] = newValues [i] = piece.getProperty(names [i]);
    }
    String [] keys = {"bottom", "top"};
    for (int i = 0; i < keys.length; i++) {
      if (command.getParameters().containsKey(keys [i])) {
        Object value = command.getParameters().get(keys [i]);
        if (value == null) {
          newValues [i] = null;
        } else if (value instanceof Number && Math.abs(((Number)value).doubleValue()) <= 5000) {
          newValues [i] = format(((Number)value).doubleValue());
        } else {
          throw new IOException("\"" + keys [i] + "\" is a height in cm above the bottom of the piece, or null for its "
              + (i == 0 ? "bottom" : "top"));
        }
      }
    }
    double bottom = newValues [0] != null ? Double.parseDouble(newValues [0]) : 0;
    double top = newValues [1] != null ? Double.parseDouble(newValues [1]) : piece.getHeight();
    if (top - bottom < 1) {
      throw new IOException("the opening would start at " + format(bottom) + " cm and stop at " + format(top)
          + " cm above the bottom of the piece");
    }
    if (command.getParameters().containsKey("cuts")) {
      boolean floors = false;
      boolean ceilings = false;
      boolean roofs = false;
      for (String part : command.getStringList("cuts")) {
        part = part.trim().toLowerCase(Locale.ENGLISH);
        if ("floors".equals(part) || "floor".equals(part)) {
          floors = true;
        } else if ("ceilings".equals(part) || "ceiling".equals(part)) {
          ceilings = true;
        } else if ("roofs".equals(part) || "roof".equals(part)) {
          roofs = true;
        } else {
          throw new IOException("\"cuts\" lists \"floors\", \"ceilings\" and / or \"roofs\"");
        }
      }
      if (roofs && !floors && !ceilings) {
        throw new IOException("\"cuts\":[\"roofs\"] goes with \"floors\" or \"ceilings\": to cut a roof only, give it "
            + "\"holes\" with modify_roof");
      }
      this.cutRoofs = roofs;
      newValues [2] = floors == ceilings ? null : floors ? "floors" : "ceilings";
    }
    for (int i = 0; i < names.length; i++) {
      piece.setProperty(names [i], newValues [i]);
    }
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          for (int i = 0; i < names.length; i++) {
            piece.setProperty(names [i], oldValues [i]);
          }
        }

        @Override
        public void redo() {
          super.redo();
          for (int i = 0; i < names.length; i++) {
            piece.setProperty(names [i], newValues [i]);
          }
        }

        @Override
        public String getPresentationName() {
          return "Cut-out";
        }
      });
    return true;
  }

  /**
   * Returns the path of the opening that a command describes for a piece, in the square of its width and
   * its depth, or <code>null</code> for no opening.
   * @param headroomDetail filled with what the headroom mode computed
   */
  private String readShape(AssistantCommand command, HomePieceOfFurniture piece, String [] headroomDetail) throws IOException {
    float width = piece.getWidth();
    float depth = piece.getDepth();
    String mode = command.getString("mode");
    mode = mode != null ? mode.trim().toLowerCase(Locale.ENGLISH) : null;
    int given = (command.has("rect") ? 1 : 0) + (command.has("points") ? 1 : 0) + (command.has("plan_points") ? 1 : 0);
    if (mode != null && !Arrays.asList("footprint", "none", "custom", "headroom").contains(mode)) {
      throw new IOException("\"mode\" is footprint, headroom or none; \"rect\", \"points\" or \"plan_points\" give another outline");
    } else if (given > 1 || given == 1 && ("none".equals(mode) || "footprint".equals(mode) || "headroom".equals(mode))) {
      throw new IOException("give one of \"rect\", \"points\", \"plan_points\" and \"mode\"");
    }
    List<float []> outline = new ArrayList<float []>();
    if ("headroom".equals(mode)) {
      if (command.has("margins")) {
        throw new IOException("\"margins\" grow a rectangle or the footprint, not the opening computed from the steps");
      }
      StringBuilder detail = new StringBuilder();
      outline.addAll(getHeadroomOutline(piece, command.getDouble("headroom", DEFAULT_HEADROOM), detail));
      headroomDetail [0] = detail.toString();
    } else if ("none".equals(mode)) {
      outline = null;
      if (command.has("margins") || command.has("offset")) {
        throw new IOException("\"margins\" and \"offset\" change an outline, and \"mode\":\"none\" has none");
      }
    } else if (command.has("points") || command.has("plan_points")) {
      boolean plan = command.has("plan_points");
      List<float []> points = command.getPoints(plan ? "plan_points" : "points");
      if (points.size() < 3) {
        throw new IOException("an outline has 3 points at least, each as [x, y]");
      }
      double cos = Math.cos(piece.getAngle());
      double sin = Math.sin(piece.getAngle());
      for (float [] point : points) {
        if (!AssistantCommandExecutor.coordinateSane(point [0]) || !AssistantCommandExecutor.coordinateSane(point [1])) {
          throw new IOException("out-of-range point");
        }
        if (plan) {
          double dx = point [0] - piece.getX();
          double dy = point [1] - piece.getY();
          outline.add(new float [] {(float)(dx * cos + dy * sin), (float)(-dx * sin + dy * cos)});
        } else {
          outline.add(new float [] {point [0], point [1]});
        }
      }
    } else {
      // A rectangle, the footprint by default
      float left = width / 2;
      float right = width / 2;
      float front = depth / 2;
      float back = depth / 2;
      Object rect = command.getParameters().get("rect");
      if (rect instanceof Map) {
        checkKeys((Map<?, ?>)rect, "rect", "left", "right", "front", "back");
        left = getSide((Map<?, ?>)rect, "left", left, "rect");
        right = getSide((Map<?, ?>)rect, "right", right, "rect");
        front = getSide((Map<?, ?>)rect, "front", front, "rect");
        back = getSide((Map<?, ?>)rect, "back", back, "rect");
      } else if (rect != null) {
        throw new IOException("\"rect\" gives distances in cm from the center of the piece with \"left\", \"right\", \"front\" and \"back\"");
      } else if (mode == null && !command.has("margins") && !command.has("offset")) {
        throw new IOException("give \"rect\", \"points\", \"plan_points\", \"margins\", \"offset\" or \"mode\"");
      }
      Object margins = command.getParameters().get("margins");
      if (margins instanceof Map) {
        checkKeys((Map<?, ?>)margins, "margins", "left", "right", "front", "back");
        left += getSide((Map<?, ?>)margins, "left", 0, "margins");
        right += getSide((Map<?, ?>)margins, "right", 0, "margins");
        front += getSide((Map<?, ?>)margins, "front", 0, "margins");
        back += getSide((Map<?, ?>)margins, "back", 0, "margins");
      } else if (margins != null) {
        throw new IOException("\"margins\" gives distances in cm with \"left\", \"right\", \"front\" and \"back\"");
      }
      if (left + right < 1 || front + back < 1) {
        throw new IOException("the opening would be " + format(left + right) + " x " + format(front + back) + " cm");
      }
      outline.addAll(Arrays.asList(new float [] {-left, -back}, new float [] {right, -back}, new float [] {right, front},
          new float [] {-left, front}));
    }
    if (outline != null && (command.has("points") || command.has("plan_points")) && command.has("margins")) {
      throw new IOException("\"margins\" grow a rectangle or the footprint, not an outline given by its points");
    }
    Object offset = command.getParameters().get("offset");
    if (offset instanceof Map && outline != null) {
      checkKeys((Map<?, ?>)offset, "offset", "left", "right", "front", "back");
      float dx = getSide((Map<?, ?>)offset, "right", 0, "offset") - getSide((Map<?, ?>)offset, "left", 0, "offset");
      float dy = getSide((Map<?, ?>)offset, "front", 0, "offset") - getSide((Map<?, ?>)offset, "back", 0, "offset");
      for (float [] point : outline) {
        point [0] += dx;
        point [1] += dy;
      }
    } else if (offset != null && outline != null) {
      throw new IOException("\"offset\" gives distances in cm with \"right\" and \"front\" (or \"left\" and \"back\")");
    }
    // The path in the square of the width and the depth of the piece
    String newShape;
    if (outline == null) {
      newShape = null;
    } else {
      boolean footprint = outline.size() == 4;
      StringBuilder path = new StringBuilder();
      for (int i = 0; i < outline.size(); i++) {
        float u = 0.5f + outline.get(i) [0] / width;
        float v = 0.5f + outline.get(i) [1] / depth;
        if (Math.abs(u - 0.5f) > MAX_EXTENT || Math.abs(v - 0.5f) > MAX_EXTENT) {
          throw new IOException("the opening goes more than " + Math.round(MAX_EXTENT) + " times the size of the piece away from it");
        }
        footprint &= Math.abs(u - (i == 1 || i == 2 ? 1 : 0)) < 1E-4f && Math.abs(v - (i >= 2 ? 1 : 0)) < 1E-4f;
        if (piece.isModelMirrored()) {
          // The path is the one of the model, which the piece shows mirrored
          u = 1 - u;
        }
        path.append(i == 0 ? "M " : " L ").append(Math.round(u * 1E5) / 1E5f).append(',').append(Math.round(v * 1E5) / 1E5f);
      }
      if (HomeDefects.getSurface(HomeDefects.getArea(toPlan(piece, outline))) < 100) {
        throw new IOException("the opening would have no area");
      }
      newShape = footprint ? FOOTPRINT_SHAPE : path.append(" Z").toString();
    }
    return newShape;
  }

  private void setCutOut(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<Selectable> targets = this.executor.resolveTargets(command);
    if (targets.size() != 1 || !(targets.get(0) instanceof HomePieceOfFurniture) || targets.get(0) instanceof HomeFurnitureGroup) {
      throw new IOException("give one piece of furniture with \"id\"");
    }
    final HomePieceOfFurniture piece = (HomePieceOfFurniture)targets.get(0);
    if (piece.isDoorOrWindow()) {
      throw new IOException("a door or a window cuts its wall, not the floors");
    }
    if (command.has("volumes")) {
      setVolumes(command, piece, tally, notes);
      return;
    }
    boolean outlineGiven = command.has("rect") || command.has("points") || command.has("plan_points") || command.has("mode")
        || command.has("margins") || command.has("offset");
    if (!outlineGiven && piece.getStaircaseCutOutShape() == null
        && (command.getParameters().containsKey("bottom") || command.getParameters().containsKey("top")
            || command.getParameters().containsKey("cuts"))) {
      throw new IOException(this.executor.getId(piece) + " cuts nothing: give it an opening with \"rect\", \"points\" or "
          + "\"mode\":\"footprint\" too");
    }
    if (setVerticalExtent(command, piece) && !outlineGiven) {
      // Only the heights of the opening change
      tally [4]++;
      notes.add(this.executor.getId(piece) + " \"" + piece.getName() + "\" " + describeCutOut(piece));
      this.executor.warnUnknownKeys(command, SET_CUTOUT_KEYS);
      return;
    }
    String [] headroomDetails = new String [1];
    final String newShape = readShape(command, piece, headroomDetails);
    String headroomDetail = headroomDetails [0];
    // One opening replaces the volumes the piece had
    final String oldVolumes = piece.getProperty(CUT_OUT_VOLUMES_PROPERTY);
    if (newShape == null) {
      // A piece that cuts nothing keeps no height nor part of an opening
      setProperties(piece, new String [] {CUT_OUT_VOLUMES_PROPERTY, CUT_OUT_BOTTOM_PROPERTY, CUT_OUT_TOP_PROPERTY, CUT_OUT_PARTS_PROPERTY},
          new String [] {null, null, null, null});
    } else if (oldVolumes != null) {
      setProperties(piece, new String [] {CUT_OUT_VOLUMES_PROPERTY}, new String [] {null});
    }
    final String oldShape = piece.getStaircaseCutOutShape();
    piece.setStaircaseCutOutShape(newShape);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          piece.setStaircaseCutOutShape(oldShape);
        }

        @Override
        public void redo() {
          super.redo();
          piece.setStaircaseCutOutShape(newShape);
        }

        @Override
        public String getPresentationName() {
          return "Cut-out";
        }
      });
    tally [4]++;
    String id = this.executor.getId(piece);
    notes.add(newShape == null
        ? id + " \"" + piece.getName() + "\" cuts no floor and no ceiling anymore"
        : id + " \"" + piece.getName() + "\" " + describeCutOut(piece)
            + (headroomDetail != null ? ". " + headroomDetail : ""));
    this.executor.warnUnknownKeys(command, SET_CUTOUT_KEYS);
  }

  /**
   * Returns {the area in cm from the center of stairs made by <code>add_stairs</code> where the floor of
   * the first level above their foot is less than <code>headroom</code> cm over their steps, that level,
   * the height of the underside of its floor above the foot of the stairs}, or <code>null</code> if
   * the steps of the piece aren't known or if no floor is over them.
   */
  static Object [] getHeadroomArea(Home home, HomePieceOfFurniture stairs, double headroom) {
    String description = stairs.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY);
    if (description == null || description.indexOf('|') < 0) {
      return null;
    }
    // The first floor over the foot of the stairs that they reach
    float bottom = stairs.getGroundElevation();
    float top = bottom + stairs.getHeight();
    Level above = null;
    for (Level level : home.getLevels()) {
      if (level.isViewable() && level.getElevation() > bottom + 30 && level.getElevation() - level.getFloorThickness() <= top + 1
          && (above == null || level.getElevation() < above.getElevation())) {
        above = level;
      }
    }
    if (above == null) {
      return null;
    }
    // The height of the steps, from the foot of the stairs, over which the floor above is too low
    double underside = above.getElevation() - above.getFloorThickness() - bottom;
    double threshold = underside - headroom;
    Area opening = new Area();
    for (String text : description.substring(description.indexOf('|') + 1).split(";")) {
      String [] values = text.split(",");
      if (values.length < 8) {
        continue;
      }
      float [] flight = new float [8];
      try {
        for (int i = 0; i < 8; i++) {
          flight [i] = Float.parseFloat(values [i].trim());
        }
      } catch (NumberFormatException ex) {
        continue;
      }
      float x1 = Math.min(flight [0], flight [2]);
      float x2 = Math.max(flight [0], flight [2]);
      float y1 = Math.min(flight [1], flight [3]);
      float y2 = Math.max(flight [1], flight [3]);
      if (flight [4] == 0 && flight [5] == 0) {
        // A landing
        if (flight [6] > threshold) {
          opening.add(new Area(new java.awt.geom.Rectangle2D.Float(x1, y1, x2 - x1, y2 - y1)));
        }
        continue;
      }
      double low = Math.min(flight [6], flight [7]);
      double high = Math.max(flight [6], flight [7]);
      if (high <= threshold || high - low < 0.01) {
        continue;
      }
      // The part of the flight from the first step that needs the opening up to its top
      double start = Math.max(0, (threshold - flight [6]) / (flight [7] - flight [6]));
      if (flight [4] > 0) {
        x1 += (x2 - x1) * start;
      } else if (flight [4] < 0) {
        x2 -= (x2 - x1) * start;
      } else if (flight [5] > 0) {
        y1 += (y2 - y1) * start;
      } else {
        y2 -= (y2 - y1) * start;
      }
      opening.add(new Area(new java.awt.geom.Rectangle2D.Double(x1, y1, x2 - x1, y2 - y1)));
    }
    return new Object [] {opening, above, Double.valueOf(underside)};
  }

  /**
   * Reports the stairs made by <code>add_stairs</code> whose steps have less than {@value #DEFAULT_HEADROOM} cm
   * under a floor that their opening leaves closed, and the pieces whose opening cuts nothing.
   */
  static void check(Home home, List<HomePieceOfFurniture> furniture, List<Room> rooms,
                    List<HomeDiagnostics.Issue> issues, int [] counts) {
    for (int index = 0; index < furniture.size(); index++) {
      HomePieceOfFurniture piece = furniture.get(index);
      String shape = piece.getStaircaseCutOutShape();
      if (shape == null || "false".equalsIgnoreCase(shape) || !piece.isVisible() || piece instanceof HomeFurnitureGroup
          || piece.getLevel() != null && !piece.getLevel().isViewable()) {
        continue;
      }
      String label = HomeDefects.name(HomeDefects.id(piece, "F", index), piece.getName());
      float [][] outline = getPlanOutline(piece);
      if (outline == null) {
        continue;
      }
      Area opening = HomeDefects.getArea(outline);
      float [] elevations = getElevations(piece);
      String parts = piece.getProperty(CUT_OUT_PARTS_PROPERTY);
      // What it opens, and whether a room is over it at all
      boolean cuts = false;
      boolean roomAbove = false;
      for (Room room : rooms) {
        Level level = room.getLevel();
        if (level == null || !level.isViewable() || room.getPointCount() < 3
            || !HomeDefects.getArea(room.getPoints()).getBounds2D().intersects(HomeDefects.getArea(piece.getPoints()).getBounds2D())) {
          continue;
        }
        roomAbove |= level.getElevation() > piece.getGroundElevation() + 30;
        Area common = HomeDefects.getArea(room.getPoints());
        common.intersect(opening);
        if (HomeDefects.getSurface(common) < 100) {
          continue;
        }
        cuts |= room.isFloorVisible() && (parts == null || parts.indexOf("floor") >= 0)
            && elevations [0] < level.getElevation() && elevations [1] >= level.getElevation() - level.getFloorThickness();
        cuts |= room.isCeilingVisible() && (parts == null || parts.indexOf("ceiling") >= 0)
            && elevations [0] < level.getElevation() + level.getHeight() && elevations [1] >= level.getElevation() + level.getHeight();
      }
      // A few steps never reach a floor
      if (!cuts && roomAbove && piece.getHeight() >= 150) {
        HomeDiagnostics.add(issues, counts, new HomeDiagnostics.Issue(HomeDiagnostics.Type.CUTOUT_EMPTY, label
            + " has an opening that cuts no floor and no ceiling, between " + format(elevations [0]) + " and "
            + format(elevations [1]) + " cm: rooms are over it and stay closed. set_cutout changes its outline and its heights",
            piece, null));
      }
      Object [] needed = getHeadroomArea(home, piece, DEFAULT_HEADROOM);
      if (needed == null) {
        continue;
      }
      // The steps that need an opening, in the plan, where the opening of the stairs leaves a floor over them
      Level above = (Level)needed [1];
      java.awt.geom.AffineTransform toPlan = java.awt.geom.AffineTransform.getTranslateInstance(piece.getX(), piece.getY());
      toPlan.rotate(piece.getAngle());
      Area low = ((Area)needed [0]).createTransformedArea(toPlan);
      if (elevations [0] < above.getElevation() && elevations [1] >= above.getElevation() - above.getFloorThickness()
          && (parts == null || parts.indexOf("floor") >= 0)) {
        low.subtract(opening);
      }
      Area floors = new Area();
      Room over = null;
      for (Room room : rooms) {
        if (room.getLevel() == above && room.isFloorVisible() && room.getPointCount() >= 3
            && !HomeCeilingGaps.isCeilingOnly(room)) {
          Area floor = HomeDefects.getArea(room.getPoints());
          floor.intersect(low);
          if (!floor.isEmpty()) {
            floors.add(floor);
            over = over == null ? room : over;
          }
        }
      }
      double surface = HomeDefects.getSurface(floors);
      if (surface >= 500 && over != null) {
        java.awt.geom.Rectangle2D bounds = floors.getBounds2D();
        HomeDiagnostics.add(issues, counts, new HomeDiagnostics.Issue(HomeDiagnostics.Type.STAIR_HEADROOM, label + " has steps with less than "
            + format(DEFAULT_HEADROOM) + " cm under the floor of " + HomeDefects.name(HomeDefects.id(over, "R", rooms.indexOf(over)), over.getName())
            + " (" + above.getName() + "), over " + HomeDefects.format(Math.round(surface / 100.) / 100.) + " m2 at x "
            + Math.round(bounds.getMinX()) + "-" + Math.round(bounds.getMaxX()) + ", y " + Math.round(bounds.getMinY()) + "-"
            + Math.round(bounds.getMaxY()) + ": the opening of the stairs doesn't reach there. {\"action\":\"set_cutout\",\"id\":\""
            + HomeDefects.id(piece, "F", index) + "\",\"mode\":\"headroom\"} opens the floor over these steps", piece, over));
      }
    }
  }

  /**
   * Returns the outline, in cm from the center of stairs made by <code>add_stairs</code>, of the part
   * of their flights and landings where the floor of the level above is less than <code>headroom</code>
   * cm over the steps.
   * @param detail filled with what was computed
   */
  private List<float []> getHeadroomOutline(HomePieceOfFurniture stairs, double headroom, StringBuilder detail) throws IOException {
    if (!(headroom >= 100 && headroom <= 400)) {
      throw new IOException("\"headroom\" is the height in cm kept free over the steps, from 100 to 400 (203.2 by default, 6 ft 8 in)");
    }
    String description = stairs.getProperty(AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY);
    if (description == null || description.indexOf('|') < 0) {
      throw new IOException(this.executor.getId(stairs) + " isn't a staircase made by add_stairs, whose steps are known: "
          + "give its opening with \"rect\", \"points\" or \"plan_points\"");
    }
    Object [] needed = getHeadroomArea(this.home, stairs, headroom);
    if (needed == null) {
      throw new IOException("no level has its floor between the foot and the top of " + this.executor.getId(stairs));
    }
    Area opening = (Area)needed [0];
    Level above = (Level)needed [1];
    double underside = ((Double)needed [2]).doubleValue();
    double threshold = underside - headroom;
    List<float [][]> outlines = HomeCeilingGaps.getOutlines(opening);
    if (outlines.isEmpty()) {
      throw new IOException("every step of " + this.executor.getId(stairs) + " has " + format(headroom)
          + " cm under the floor of " + above.getName() + ": they need no opening (\"mode\":\"none\" removes it)");
    } else if (outlines.size() > 1) {
      throw new IOException("the steps that need an opening are in " + outlines.size() + " parts: give its outline with \"points\"");
    }
    detail.append("The opening leaves ").append(format(headroom)).append(" cm over each step under the floor of ")
        .append(above.getName()).append(", whose underside is ").append(format(underside))
        .append(" cm above the foot of the stairs: it starts at the step ").append(format(Math.max(0, threshold)))
        .append(" cm high. It is kept as an outline that set_cutout changes");
    List<float []> outline = new ArrayList<float []>();
    for (float [] point : outlines.get(0)) {
      outline.add(new float [] {point [0], point [1]});
    }
    return outline;
  }
}

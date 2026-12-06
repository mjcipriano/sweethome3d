/*
 * AssistantShapeCommands.java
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

import java.awt.geom.Area;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.CatalogTexture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeObject;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.HomeTexture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.TextureImage;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands of the design assistant that build parts of a house as
 * generated models: slabs (<code>add_slab</code>), the ground
 * (<code>set_terrain</code>), roofs over any polygon (<code>add_roof</code>)
 * with their dormers (<code>add_dormer</code>) and the walls under them
 * (<code>fit_walls_to_roof</code>), and the change of the parts of a piece
 * built by <code>create_furniture</code> (<code>modify_furniture_parts</code>).
 * @author Sweet Home 3D
 */
class AssistantShapeCommands {
  /** Property of a roof storing the parameters it was built from, in JSON. */
  static final String ROOF_SPEC_PROPERTY = "assistantRoofSpec";
  /** The property of a roof that tells how its model was built: 2 since its downspouts come down against the walls. */
  static final String ROOF_BUILD_PROPERTY = "assistantRoofBuild";
  static final String ROOF_BUILD = "4";
  /** The property of the ceiling of a room under a roof that tells how it was built: 2 since it's closed down to low walls. */
  static final String CEILING_BUILD_PROPERTY = "assistantCeilingBuild";
  /** Property of the window of a dormer storing the id of its roof. */
  static final String ROOF_WINDOW_PROPERTY = "assistantRoofWindow";
  /** Property of a room whose ceiling follows the roof: <code>follow_roof</code>, or <code>follow_roof:240</code> with a flat part. */
  static final String ROOM_CEILING_PROPERTY = "assistantRoomCeiling";
  /** Property of the piece that is the ceiling of a room: the id of the room. */
  static final String ROOM_CEILING_PIECE_PROPERTY = "assistantRoomCeilingOf";
  /** Property of a room whose ceiling has slopes of its own, without a roof: <code>north:170:26;...</code>. */
  static final String ROOM_CEILING_SLOPES_PROPERTY = "assistantRoomCeilingSlopes";
  /** Property of the ground storing its points, in JSON. */
  /** The ceiling that follows a roof is this far under it, in cm. */
  private static final float CEILING_GAP = 1;
  static final String TERRAIN_PROPERTY = "assistantTerrain";
  static final String TERRAIN_PARAMETERS_PROPERTY = "assistantTerrainParameters";
  static final String TERRAIN_FOOTPRINT_PROPERTY = "assistantTerrainFootprint";
  /** The property of a ground that keeps what trims its edge: {"max_edge":N,"clip":[[x,y],...]}. */
  static final String TERRAIN_TRIM_PROPERTY = "assistantTerrainTrim";
  /** Property of a slab storing the id of the room it's the floor of. */
  static final String ROOM_SLAB_PROPERTY = "assistantRoomSlab";
  /** Property of a piece made of parts storing them, in JSON. */
  static final String PARTS_PROPERTY = "assistantParts";
  /** Property of a piece made of parts storing the bounds of its parts. */
  static final String PARTS_BOUNDS_PROPERTY = "assistantPartsBounds";

  private static final int MAX_TERRAIN_POINTS = 100000;
  /** Up to this count of points the ground is triangulated as it always was, so the grounds of older homes don't change. */
  private static final int SIMPLE_TRIANGULATION_POINTS = 3000;
  private static final int MAX_SLAB_POINTS = 200;

  static int getMaxTerrainPoints() {
    return MAX_TERRAIN_POINTS;
  }

  private final Home                     home;
  private final UserPreferences          preferences;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;
  // The triangles of the last ground whose height was asked
  /** The ground is left open under a floor it comes closer than this under, in cm. */
  private static final float             FOOTPRINT_MARGIN = 30;

  private String                         terrainSpec;
  private List<float [][]>               terrainTriangles;
  private List<List<float [][]>>         terrainIndex;
  private float []                       terrainIndexBounds;
  private int                            terrainIndexCells;
  private String                         terrainTrim;

  AssistantShapeCommands(Home home, UserPreferences preferences, HomeController homeController,
                         AssistantCommandExecutor executor) {
    this.home = home;
    this.preferences = preferences;
    this.homeController = homeController;
    this.executor = executor;
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and
   * returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("add_slab".equals(action)) {
        addSlab(command, tally, notes);
      } else if ("set_terrain".equals(action) || "add_terrain".equals(action)) {
        setTerrain(command, tally, notes);
      } else if ("add_roof".equals(action) && (command.has("points") || command.has("edges"))) {
        addRoof(command, tally, notes);
      } else if ("add_dormer".equals(action)) {
        addDormer(command, tally, notes);
      } else if ("remove_dormer".equals(action) || "delete_dormer".equals(action)) {
        modifyDormer(command, true, tally, notes);
      } else if ("modify_dormer".equals(action)) {
        modifyDormer(command, false, tally, notes);
      } else if ("modify_roof".equals(action)) {
        modifyRoof(command, tally, notes);
      } else if ("set_gutters".equals(action) || "modify_gutters".equals(action)) {
        setGutters(command, tally, notes);
      } else if ("headroom".equals(action) || "room_headroom".equals(action)) {
        reportHeadroom(command, notes);
      } else if ("fit_walls_to_roof".equals(action)) {
        fitWallsToRoof(command, tally, notes);
      } else if ("convert_roof".equals(action)) {
        convertRoof(command, tally, notes);
      } else if ("adopt_roof".equals(action)) {
        adoptRoof(command, tally, notes);
      } else if ("modify_furniture_parts".equals(action) || "modify_parts".equals(action)) {
        modifyFurnitureParts(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    }
    return true;
  }

  // ---- Common ----

  /**
   * Returns an object that finds the textures of the catalog.
   */
  AssistantFurnitureBuilder.TextureFinder getTextureFinder() {
    return new AssistantFurnitureBuilder.TextureFinder() {
        public TextureImage findTexture(String name, String category, String catalogId) {
          return executor.getBuildingCommands().findTexture(name, category, catalogId, "texture",
              new ArrayList<String>(), null);
        }
      };
  }

  /**
   * Returns the level named by the parameter <code>level</code> of a command, or the selected one.
   */
  Level getLevel(AssistantCommand command, String action, List<String> notes) throws IOException {
    if (command.getString("level") != null) {
      Level level = this.executor.getStructureCommands().getLevel(command, action, notes, "level");
      if (level == null) {
        throw new IOException("see above");
      }
      return level;
    }
    return this.home.getSelectedLevel();
  }

  /**
   * Returns a piece showing <code>model</code> at the place where it was
   * built, the heights of the model being measured from the floor of <code>level</code>.
   */
  HomePieceOfFurniture createPiece(String name, AssistantGeneratedModel model, Level level,
                                   boolean movable, String structure) {
    float [] bounds = model.getBounds();
    CatalogPieceOfFurniture catalogPiece = new CatalogPieceOfFurniture(name, model.getIcon(), model.getModel(),
        model.getWidth(), model.getDepth(), model.getHeight(), bounds [1], movable, null, null,
        null, 0, null, null, (float)Math.PI / 8, -(float)Math.PI / 16, 1, true);
    HomePieceOfFurniture piece = new HomePieceOfFurniture(catalogPiece);
    piece.setX((bounds [0] + bounds [3]) / 2);
    piece.setY((bounds [2] + bounds [5]) / 2);
    piece.setElevation(bounds [1]);
    piece.setLevel(level);
    piece.setPlanIcon(model.getPlanIcon());
    piece.setProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY, structure);
    return piece;
  }

  void add(HomePieceOfFurniture piece) {
    this.executor.beginTurnUpdate();
    // Furniture is added to the selected level
    Level selectedLevel = this.home.getSelectedLevel();
    if (piece.getLevel() != null && piece.getLevel() != selectedLevel) {
      this.home.setSelectedLevel(piece.getLevel());
    }
    this.homeController.getFurnitureController().addFurniture(Collections.singletonList(piece));
    if (this.home.getSelectedLevel() != selectedLevel && selectedLevel != null) {
      this.home.setSelectedLevel(selectedLevel);
    }
  }

  /**
   * Gives a door the model of a style, at its size and its place.
   * @return a description of the door
   */
  String setDoorStyle(HomePieceOfFurniture piece, Map<String, Object> style) throws IOException {
    final com.eteks.sweethome3d.model.HomeDoorOrWindow door = (com.eteks.sweethome3d.model.HomeDoorOrWindow)piece;
    AssistantDoorStyles.Fit fit = AssistantDoorStyles.getFit(this.home, door, style);
    boolean moved = applyFit(door, fit, AssistantDoorStyles.STYLE_PROPERTY, AssistantWindowStyles.STYLE_PROPERTY, style);
    return "is " + AssistantDoorStyles.describe(style) + (moved && fit.fitted
        ? ", " + format(fit.width) + " x " + format(fit.depth) + " x " + format(fit.height) + " cm, fitted to the wall it stands in"
            + (fit.wallPart [1] < 1 ? ": its opening is " + format(fit.width * fit.wallPart [1]) + " cm wide and "
                + format(fit.height * fit.wallPart [3]) + " cm high, the rest is its leaf beside the opening and its rail" : "")
        : moved
            ? ": it is now " + format(fit.width) + " cm wide and cuts one opening of that width in its wall, its leaf at the place "
                + "it had with its swing"
            : ": it keeps its size, its place, its swing and the opening it cuts in its wall");
  }

  /**
   * Gives a window the model of a style: a fixed or a double-hung window built at its size, with
   * its top and its grille.
   * @return a description of the window
   */
  String setWindowStyle(HomePieceOfFurniture piece, Map<String, Object> style) throws IOException {
    com.eteks.sweethome3d.model.HomeDoorOrWindow window = (com.eteks.sweethome3d.model.HomeDoorOrWindow)piece;
    AssistantDoorStyles.Fit fit = AssistantWindowStyles.getFit(this.home, window, style);
    applyFit(window, fit, AssistantWindowStyles.STYLE_PROPERTY, AssistantDoorStyles.STYLE_PROPERTY, style);
    return "is " + AssistantWindowStyles.describe(style, fit);
  }

  /**
   * Gives a door or a window the model, the size, the place and the opening of a style, in an undoable way.
   * @return <code>true</code> if its size changed
   */
  private boolean applyFit(final com.eteks.sweethome3d.model.HomeDoorOrWindow door, AssistantDoorStyles.Fit fit,
                           String styleProperty, String otherStyleProperty, Map<String, Object> style) throws IOException {
    HomePieceOfFurniture piece = door;
    List<String> buildNotes = new ArrayList<String>();
    AssistantGeneratedModel model = AssistantFurnitureBuilder.build(fit.parts, buildNotes);
    Map<String, String> properties = new LinkedHashMap<String, String>();
    properties.put(styleProperty, toJson(style));
    if (piece.getProperty(otherStyleProperty) != null) {
      properties.put(otherStyleProperty, null);
    }
    // The colors of the style replace the ones the piece had
    piece.setColor(null);
    piece.setTexture(null);
    piece.setModelMaterials(null);
    piece.setModelTransformations(null);
    piece.setModelRotation(new float [][] {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}});
    boolean moved = Math.abs(fit.width - piece.getWidth()) > 0.05 || Math.abs(fit.depth - piece.getDepth()) > 0.05
        || Math.abs(fit.height - piece.getHeight()) > 0.05;
    final Object [] before = getDoorState(door);
    door.setSashes(fit.sashes);
    door.setWallDistance(fit.wallDistance);
    door.setWallThickness(fit.wallThickness);
    door.setWallLeft(fit.wallPart [0]);
    door.setWallWidth(fit.wallPart [1]);
    door.setWallTop(fit.wallPart [2]);
    door.setWallHeight(fit.wallPart [3]);
    door.setCutOutShape(fit.cutOutShape != null ? fit.cutOutShape
        : "M" + fit.wallPart [0] + "," + fit.wallPart [2] + " v" + fit.wallPart [3] + " h" + fit.wallPart [1]
            + " v-" + fit.wallPart [3] + " z");
    if (moved && fit.fitted && piece.isModelMirrored()) {
      // The side it slides or folds to is the one of its style
      piece.setModelMirrored(false);
    }
    final Object [] after = getDoorState(door);
    replaceModel(piece, model, fit.x, fit.y, piece.getElevation(), fit.width, fit.depth, fit.height, null, properties);
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          setDoorState(door, before);
        }

        @Override
        public void redo() {
          super.redo();
          setDoorState(door, after);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
    return moved;
  }

  private static Object [] getDoorState(com.eteks.sweethome3d.model.HomeDoorOrWindow door) {
    return new Object [] {door.getSashes(), door.getWallDistance(), door.getWallThickness(), door.getWallLeft(), door.getWallWidth(),
                          door.getWallTop(), door.getWallHeight(), door.getCutOutShape(), door.isModelMirrored()};
  }

  private static void setDoorState(com.eteks.sweethome3d.model.HomeDoorOrWindow door, Object [] state) {
    door.setSashes((com.eteks.sweethome3d.model.Sash [])state [0]);
    door.setWallDistance((Float)state [1]);
    door.setWallThickness((Float)state [2]);
    door.setWallLeft((Float)state [3]);
    door.setWallWidth((Float)state [4]);
    door.setWallTop((Float)state [5]);
    door.setWallHeight((Float)state [6]);
    door.setCutOutShape((String)state [7]);
    door.setModelMirrored((Boolean)state [8]);
  }

  /**
   * Replaces the model, the size and the place of a piece, in an undoable way.
   */
  void replaceModel(final HomePieceOfFurniture piece, AssistantGeneratedModel model,
                            float x, float y, float elevation, Map<String, String> properties) {
    replaceModel(piece, model, x, y, elevation, model.getWidth(), model.getDepth(), model.getHeight(), null, properties);
  }

  /**
   * Replaces the model, the size, the place and the name of a piece, in an undoable way.
   * @param name its new name, or <code>null</code> to keep the one it has
   */
  void replaceModel(final HomePieceOfFurniture piece, AssistantGeneratedModel model, float x, float y, float elevation,
                    float width, float depth, float height, String name, Map<String, String> properties) {
    final Object [] before = getModelState(piece, properties.keySet());
    piece.setModel(model.getModel());
    piece.setIcon(model.getIcon());
    piece.setPlanIcon(model.getPlanIcon());
    piece.setWidth(width);
    piece.setDepth(depth);
    piece.setHeight(height);
    if (name != null) {
      piece.setName(name);
    }
    piece.setX(x);
    piece.setY(y);
    piece.setElevation(elevation);
    for (Map.Entry<String, String> property : properties.entrySet()) {
      piece.setProperty(property.getKey(), property.getValue());
    }
    final Object [] after = getModelState(piece, properties.keySet());
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          setModelState(piece, before);
        }

        @Override
        public void redo() {
          super.redo();
          setModelState(piece, after);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
  }

  private static Object [] getModelState(HomePieceOfFurniture piece, java.util.Collection<String> propertyNames) {
    Map<String, String> properties = new LinkedHashMap<String, String>();
    for (String name : propertyNames) {
      properties.put(name, piece.getProperty(name));
    }
    return new Object [] {piece.getModel(), piece.getIcon(), piece.getPlanIcon(), piece.getWidth(), piece.getDepth(),
                          piece.getHeight(), piece.getX(), piece.getY(), piece.getElevation(), properties, piece.getName()};
  }

  @SuppressWarnings("unchecked")
  private static void setModelState(HomePieceOfFurniture piece, Object [] state) {
    piece.setModel((Content)state [0]);
    piece.setIcon((Content)state [1]);
    piece.setPlanIcon((Content)state [2]);
    piece.setWidth((Float)state [3]);
    piece.setDepth((Float)state [4]);
    piece.setHeight((Float)state [5]);
    piece.setX((Float)state [6]);
    piece.setY((Float)state [7]);
    piece.setElevation((Float)state [8]);
    for (Map.Entry<String, String> property : ((Map<String, String>)state [9]).entrySet()) {
      piece.setProperty(property.getKey(), property.getValue());
    }
    piece.setName((String)state [10]);
  }

  /**
   * Returns the color or the texture a command gives with <code>color</code>, <code>texture</code>...
   */
  private AssistantMeshBuilder.Material getMaterial(AssistantMeshBuilder mesh, Map<?, ?> parameters,
                                                    int defaultColor, List<String> notes) {
    Integer color = parameters.get("color") != null
        ? AssistantCommandExecutor.parseColor(parameters.get("color").toString()) : null;
    if (parameters.get("texture") != null || parameters.get("catalog_id") != null) {
      String [] ambiguity = new String [1];
      CatalogTexture texture = this.executor.getBuildingCommands().findTexture(
          parameters.get("texture") != null ? parameters.get("texture").toString() : null,
          parameters.get("category") != null ? parameters.get("category").toString()
              : parameters.get("texture_category") != null ? parameters.get("texture_category").toString() : null,
          parameters.get("catalog_id") != null ? parameters.get("catalog_id").toString() : null,
          "texture", notes, ambiguity);
      if (texture != null) {
        if (ambiguity [0] != null) {
          notes.add(ambiguity [0]);
        }
        return mesh.getMaterial(texture, AssistantFurnitureBuilder.getNumber(parameters, "texture_scale", 1),
            (float)Math.toRadians(AssistantFurnitureBuilder.getNumber(parameters, "texture_angle", 0)), 0, 0,
            color != null ? color : defaultColor);
      }
    }
    return mesh.getMaterial(color != null ? color : defaultColor);
  }

  private static String format(double value) {
    return AssistantStructureCommands.format((float)value);
  }

  // ---- Slabs ----

  private void addSlab(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<float []> points = command.getPoints("points");
    if (points.size() < 3 || points.size() > MAX_SLAB_POINTS) {
      throw new IOException("\"points\" must list the 3 corners at least of the slab, like [[0,0],[400,0],[400,300],[0,300]]");
    }
    for (float [] point : points) {
      if (!AssistantCommandExecutor.coordinateSane(point [0]) || !AssistantCommandExecutor.coordinateSane(point [1])) {
        throw new IOException("points out of range");
      }
    }
    Level level = getLevel(command, "add_slab", notes);
    String name = command.getString("name") != null && command.getString("name").trim().length() > 0
        ? command.getString("name").trim() : "Slab";
    HomePieceOfFurniture slab = createSlab(points.toArray(new float [points.size()][]), command.getParameters(),
        name, level, notes);
    add(slab);
    tally [0]++;
    notes.add("Added the slab " + this.executor.getId(slab) + " \"" + name + "\": "
        + format(Math.abs(AssistantRoofGeometry.getSignedArea(AssistantRoofGeometry.toDoubles(
            points.toArray(new float [points.size()][]))) / 10000))
        + " m2, from " + format(slab.getElevation()) + " to " + format(slab.getElevation() + slab.getHeight())
        + " cm above the floor of its level" + (level != null ? " \"" + level.getName() + "\"" : "")
        + ((level == null || level.getElevation() >= 0)
              && (level != null ? level.getElevation() : 0) + slab.getElevation() + slab.getHeight() <= 0.5f
              && getTerrainHeight(slab.getX(), slab.getY()) == null
            ? ". Its top isn't above the height 0: the flat ground of the 3D view hides it, unless set_terrain replaces the ground there"
            : ""));
  }

  /**
   * Returns a slab over the given points, with the parameters <code>top</code>,
   * <code>thickness</code>, <code>top_at</code>, <code>color</code>, <code>texture</code>
   * and <code>side_color</code>.
   */
  private HomePieceOfFurniture createSlab(float [][] points, Map<String, Object> parameters, String name,
                                          Level level, List<String> notes) throws IOException {
    float top = AssistantFurnitureBuilder.getNumber(parameters, "top", 0);
    float thickness = AssistantFurnitureBuilder.getNumber(parameters, "thickness", 10);
    if (!AssistantCommandExecutor.sizeSane(top) || !(thickness >= 0.1f) || thickness > 5000) {
      throw new IOException("\"top\" and \"thickness\" are out of range");
    }
    float [] plane = {top, 0, 0};
    List<float []> topPoints = AssistantFurnitureBuilder.getPoints(parameters, "top_at", 3);
    if (parameters.get("top_at") != null) {
      // The plane through three points
      float [] tilted = topPoints.size() == 3 ? getPlane(topPoints.get(0), topPoints.get(1), topPoints.get(2)) : null;
      if (tilted == null) {
        throw new IOException("\"top_at\" must give three points [x,y,z] that aren't aligned, z being the height of the top there");
      }
      plane = tilted;
    }
    float lowest = Float.MAX_VALUE;
    for (float [] point : points) {
      float height = plane [0] + plane [1] * point [0] + plane [2] * point [1];
      if (!AssistantCommandExecutor.sizeSane(height)) {
        throw new IOException("the slope given by \"top_at\" is too steep");
      }
      lowest = Math.min(lowest, height);
    }
    Area area = AssistantMeshBuilder.getArea(points);
    if (area.isEmpty()) {
      throw new IOException("the points enclose no area");
    }
    AssistantMeshBuilder mesh = new AssistantMeshBuilder();
    AssistantMeshBuilder.Material topMaterial = getMaterial(mesh, parameters, 0xBEBCB6, notes);
    Integer sideColor = parameters.get("side_color") != null
        ? AssistantCommandExecutor.parseColor(parameters.get("side_color").toString()) : null;
    AssistantMeshBuilder.Material sideMaterial = sideColor != null ? mesh.getMaterial(sideColor)
        : topMaterial.isTextured() ? mesh.getMaterial(topMaterial.getColor()) : topMaterial;
    mesh.addPrism(area, lowest - thickness, plane, topMaterial, sideMaterial);
    HomePieceOfFurniture slab = createPiece(name, mesh.store("slab"), level, true, "slab");
    return slab;
  }

  /**
   * Returns the coefficients {c, cx, cy} of the plane z = c + cx * x + cy * y
   * through three points, or <code>null</code> if it's vertical.
   */
  static float [] getPlane(float [] point1, float [] point2, float [] point3) {
    double ux = point2 [0] - point1 [0];
    double uy = point2 [1] - point1 [1];
    double uz = point2 [2] - point1 [2];
    double vx = point3 [0] - point1 [0];
    double vy = point3 [1] - point1 [1];
    double vz = point3 [2] - point1 [2];
    double determinant = ux * vy - uy * vx;
    if (Math.abs(determinant) < 1E-3) {
      return null;
    }
    double cx = (uz * vy - uy * vz) / determinant;
    double cy = (ux * vz - uz * vx) / determinant;
    return new float [] {(float)(point1 [2] - cx * point1 [0] - cy * point1 [1]), (float)cx, (float)cy};
  }

  /**
   * Gives a raised or a sunken floor to a room: a slab of its shape with the
   * color or the texture of its floor, in place of its floor at the height of the level.
   * @return a description of the slab
   */
  String setRoomFloorOffset(Room room, double offset, double thickness) throws IOException {
    if (!AssistantCommandExecutor.sizeSane(offset) || !(thickness >= 0.1) || thickness > 5000) {
      throw new IOException("\"floor_offset\" and \"slab_thickness\" are out of range");
    }
    // The slab that was the floor of this room is replaced
    List<Selectable> oldSlabs = new ArrayList<Selectable>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (room.getId().equals(piece.getProperty(ROOM_SLAB_PROPERTY))) {
        oldSlabs.add(piece);
      }
    }
    this.executor.beginTurnUpdate();
    if (!oldSlabs.isEmpty()) {
      this.homeController.getPlanController().deleteItems(oldSlabs);
    }
    AssistantMeshBuilder mesh = new AssistantMeshBuilder();
    HomeTexture texture = room.getFloorTexture();
    int color = room.getFloorColor() != null ? room.getFloorColor() : 0xC8C4BC;
    AssistantMeshBuilder.Material topMaterial = texture != null
        ? mesh.getMaterial(texture, texture.getScale(), texture.getAngle(), texture.getXOffset(), texture.getYOffset(), color)
        : mesh.getMaterial(color);
    mesh.addPrism(AssistantMeshBuilder.getArea(room.getPoints()), (float)(offset - thickness),
        new float [] {(float)offset, 0, 0}, topMaterial, mesh.getMaterial(topMaterial.getColor()));
    HomePieceOfFurniture slab = createPiece((room.getName() != null ? room.getName() : "Room") + " floor",
        mesh.store("slab"), room.getLevel(), false, "slab");
    slab.setProperty(ROOM_SLAB_PROPERTY, room.getId());
    add(slab);
    return "the slab " + this.executor.getId(slab) + " \"" + slab.getName() + "\" is its floor, from "
        + format(offset - thickness) + " to " + format(offset) + " cm";
  }

  // ---- Ground ----

  private void setTerrain(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Map<String, Object> parameters = command.getParameters();
    List<float []> points = getTerrainPoints(parameters);
    if (points.size() < 3) {
      throw new IOException("\"points\" must give 3 points [x,y,z] at least, z being the height of the ground there");
    } else if (points.size() > MAX_TERRAIN_POINTS) {
      throw new IOException("the ground has " + MAX_TERRAIN_POINTS + " points at most");
    }
    for (float [] point : points) {
      if (!AssistantCommandExecutor.coordinateSane(point [0]) || !AssistantCommandExecutor.coordinateSane(point [1])
          || !AssistantCommandExecutor.sizeSane(point [2])) {
        throw new IOException("points out of range");
      }
    }
    List<float [][]> triangles = triangulate(points);
    if (triangles.isEmpty()) {
      throw new IOException("the points are aligned: they give no ground");
    }
    int triangleCount = triangles.size();
    String trim = getTerrainTrim(parameters, triangles);
    if (trim != null) {
      List<float [][]> trimmed = HomeTerrain.getTriangles(null, trim, triangles);
      if (trimmed.isEmpty()) {
        throw new IOException("\"max_edge\" or \"clip\" leaves no triangle of the ground");
      }
      triangles = trimmed;
    }
    float lowest = Float.MAX_VALUE;
    float highest = -Float.MAX_VALUE;
    for (float [] point : points) {
      lowest = Math.min(lowest, point [2]);
      highest = Math.max(highest, point [2]);
    }
    float skirt = Math.max(1, Math.min(2000, AssistantFurnitureBuilder.getNumber(parameters, "thickness", 30)));
    // The 3D view draws a flat ground at the height 0, except over what stands on a level under it:
    // the ground goes to such a level, lower than its lowest point
    Level level = null;
    boolean levelAdded = false;
    if (command.getString("level") != null) {
      level = getLevel(command, "set_terrain", notes);
    } else {
      for (Level homeLevel : this.home.getLevels()) {
        if (homeLevel.getElevation() < 0 && homeLevel.getElevation() <= lowest - skirt
            && (level == null || homeLevel.getElevation() > level.getElevation())) {
          level = homeLevel;
        }
      }
      if (level == null) {
        Level selectedLevel = this.home.getSelectedLevel();
        float elevation = (float)Math.floor(Math.min(-50, lowest - skirt) / 10) * 10;
        float nextElevation = 0;
        for (Level homeLevel : this.home.getLevels()) {
          nextElevation = Math.min(nextElevation, homeLevel.getElevation());
        }
        level = this.executor.getBuildingCommands().createLevel("Terrain", elevation,
            Math.max(10, nextElevation - elevation - 1), 1);
        levelAdded = true;
        if (selectedLevel == null) {
          // A home without level got two of them: the one of its items is the one to work at
          for (Level homeLevel : this.home.getLevels()) {
            if (homeLevel != level) {
              selectedLevel = homeLevel;
              break;
            }
          }
        }
        if (selectedLevel != null) {
          this.home.setSelectedLevel(selectedLevel);
        }
      }
    }
    float levelElevation = level != null ? level.getElevation() : 0;

    int [] counts = new int [2];
    AssistantGeneratedModel terrainModel = buildTerrainModel(parameters, triangles, level, lowest, skirt, notes, counts);
    int openRooms = counts [0];
    int areaCount = counts [1];
    String name = command.getString("name") != null && command.getString("name").trim().length() > 0
        ? command.getString("name").trim() : "Terrain";
    HomePieceOfFurniture terrain = createPiece(name, terrainModel, level, false, "terrain");
    StringBuilder spec = new StringBuilder("[");
    for (float [] point : points) {
      spec.append(spec.length() > 1 ? "," : "").append('[').append(format(point [0])).append(',')
          .append(format(point [1])).append(',').append(format(point [2])).append(']');
    }
    terrain.setProperty(TERRAIN_PROPERTY, spec.append(']').toString());
    // What is needed to build the ground again when the rooms it is open under change
    terrain.setProperty(TERRAIN_PARAMETERS_PROPERTY, toJson(parameters));
    terrain.setProperty(TERRAIN_TRIM_PROPERTY, trim);
    terrain.setProperty(TERRAIN_FOOTPRINT_PROPERTY, getFootprintSignature(level));
    terrain.setProperty(HomeItemTags.TAGS_PROPERTY, "terrain");
    // One ground at a time, unless told otherwise
    this.executor.beginTurnUpdate();
    int replaced = 0;
    if (command.getBoolean("replace", true)) {
      List<Selectable> oldTerrains = new ArrayList<Selectable>();
      for (HomePieceOfFurniture piece : this.home.getFurniture()) {
        if (piece.getProperty(TERRAIN_PROPERTY) != null) {
          oldTerrains.add(piece);
        }
      }
      if (!oldTerrains.isEmpty()) {
        // A deleted piece has no level any more
        List<Level> oldLevels = new ArrayList<Level>();
        for (Selectable oldTerrain : oldTerrains) {
          oldLevels.add(((HomePieceOfFurniture)oldTerrain).getLevel());
        }
        this.homeController.getPlanController().deleteItems(oldTerrains);
        replaced = oldTerrains.size();
        // A level that was added for the ground replaced and holds nothing else isn't kept
        for (Level oldLevel : oldLevels) {
          if (oldLevel != null && oldLevel != level && oldLevel.getElevation() < 0
              && "Terrain".equals(oldLevel.getName())
              && this.home.getLevels().contains(oldLevel)
              && this.home.getLevels().size() > 2
              && this.executor.getStructureCommands().getContents(oldLevel).isEmpty()) {
            this.executor.getStructureCommands().delete(oldLevel);
          }
        }
      }
    }
    add(terrain);
    tally [0]++;
    notes.add((replaced > 0 ? "Replaced the ground by " : "Added the ground ") + this.executor.getId(terrain) + " \"" + name
        + "\": " + points.size() + " points, " + triangles.size() + " triangles, heights from " + format(lowest) + " to "
        + format(highest) + " cm (0 = the floor of the level at the elevation 0)"
        + (triangles.size() < triangleCount ? ", " + (triangleCount - triangles.size()) + " long triangles of its edge left out"
            + (parameters.get("max_edge") instanceof Number ? " (\"max_edge\":" + format(((Number)parameters.get("max_edge")).floatValue())
                + " cm; \"max_edge\":0 keeps them)" : "") : "")
        + (areaCount == 0 ? "" : ", " + areaCount + (areaCount == 1 ? " area" : " areas") + " with a finish of their own")
        + (level != null ? ", on the level " + this.executor.getId(level) + " \"" + level.getName() + "\" at "
            + format(level.getElevation()) + " cm" + (levelAdded ? ", added for it under the others: the 3D view draws no flat "
              + "ground over what stands on a level under the height 0, so the slopes show; this level is the place of the ground only" : "") : "")
        + (level != null && (level.getElevation() >= 0 || level.getElevation() > lowest - skirt)
            ? ". This level isn't under the lowest point of the ground: the flat ground of the 3D view may hide a part of it" : "")
        + (openRooms > 0 ? ". It is left open under " + openRooms + (openRooms == 1 ? " room" : " rooms")
            + " it reaches and their walls, so their floor shows; it follows the rooms when they are added, moved or deleted" : "")
        + ". {\"action\":\"set_elevation\",\"id\":\"F#\",\"on_terrain\":true} puts a piece on it");
  }

  /**
   * Returns the points (x, y, z) of the ground described by the parameters of <code>set_terrain</code>.
   */
  private static List<float []> getTerrainPoints(Map<String, Object> parameters) throws IOException {
    List<float []> points = AssistantFurnitureBuilder.getPoints(parameters, "points", 3);
    if (parameters.get("grid") instanceof Map) {
      // Heights at the crossings of a grid
      Map<?, ?> grid = (Map<?, ?>)parameters.get("grid");
      float x = AssistantFurnitureBuilder.getNumber(grid, "x", 0);
      float y = AssistantFurnitureBuilder.getNumber(grid, "y", 0);
      float width = AssistantFurnitureBuilder.getNumber(grid, "width", Float.NaN);
      float depth = AssistantFurnitureBuilder.getNumber(grid, "depth", Float.NaN);
      List<?> rows = grid.get("heights") instanceof List ? (List<?>)grid.get("heights") : null;
      if (rows == null || rows.size() < 2 || !(width > 0) || !(depth > 0)) {
        throw new IOException("\"grid\" needs x, y, width, depth and \"heights\": the rows of heights from the north "
            + "to the south, each one from the west to the east, like [[0,0,0],[20,30,20]]");
      }
      for (int row = 0; row < rows.size(); row++) {
        List<?> heights = rows.get(row) instanceof List ? (List<?>)rows.get(row) : null;
        if (heights == null || heights.size() < 2) {
          throw new IOException("each row of \"heights\" must give two heights at least");
        }
        for (int column = 0; column < heights.size(); column++) {
          if (heights.get(column) instanceof Number) {
            points.add(new float [] {x + width * column / (heights.size() - 1), y + depth * row / (rows.size() - 1),
                ((Number)heights.get(column)).floatValue()});
          }
        }
      }
    }
    return points;
  }

  /**
   * Returns the model of the ground through the given triangles, open under the rooms and the walls
   * it reaches. <code>counts</code> receives the count of these rooms and the count of areas
   * with a finish of their own.
   */
  private AssistantGeneratedModel buildTerrainModel(Map<String, Object> parameters, List<float [][]> triangles,
                                                    Level level, float lowest, float skirt,
                                                    List<String> notes, int [] counts) throws IOException {
    float levelElevation = level != null ? level.getElevation() : 0;
    AssistantMeshBuilder mesh = new AssistantMeshBuilder();
    AssistantMeshBuilder.Material material = getMaterial(mesh, parameters, 0x6E9A4C, notes);
    // The areas with a color or a texture of their own, the last one above the others
    List<Area> areas = new ArrayList<Area>();
    List<AssistantMeshBuilder.Material> areaMaterials = new ArrayList<AssistantMeshBuilder.Material>();
    if (parameters.get("areas") instanceof List) {
      for (Object item : (List<?>)parameters.get("areas")) {
        if (item instanceof Map) {
          List<float []> areaPoints = AssistantFurnitureBuilder.getPoints((Map<?, ?>)item, "points", 2);
          if (areaPoints.size() >= 3) {
            areas.add(AssistantMeshBuilder.getArea(areaPoints.toArray(new float [areaPoints.size()][])));
            areaMaterials.add(getMaterial(mesh, (Map<?, ?>)item, 0xA8A49C, notes));
          } else {
            notes.add("An area of the ground without 3 points [x,y] at least was ignored");
          }
        }
      }
    }
    // The ground is left open under the rooms and the walls it reaches: at the same height
    // as a floor, it would show through it, and higher it would bury the room
    List<Area> footprints = new ArrayList<Area>();
    List<Float> footprintElevations = new ArrayList<Float>();
    int openRooms = 0;
    for (Room room : this.home.getRooms()) {
      if (room.isFloorVisible() && room.getLevel() != level && room.getPointCount() >= 3) {
        footprints.add(AssistantMeshBuilder.getArea(room.getPoints()));
        footprintElevations.add(room.getLevel() != null ? room.getLevel().getElevation() : 0f);
      }
    }
    int roomFootprints = footprints.size();
    boolean [] roomOpen = new boolean [roomFootprints];
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() != level) {
        footprints.add(AssistantMeshBuilder.getArea(wall.getPoints()));
        footprintElevations.add(wall.getLevel() != null ? wall.getLevel().getElevation() : 0f);
      }
    }
    Map<String, int []> sides = new HashMap<String, int []>();
    List<float [][]> sidePoints = new ArrayList<float [][]>();
    for (float [][] triangle : triangles) {
      float [] plane = getPlane(triangle [0], triangle [1], triangle [2]);
      if (plane == null) {
        continue;
      }
      float triangleTop = Math.max(triangle [0][2], Math.max(triangle [1][2], triangle [2][2]));
      // Heights are measured from the floor of the level of the ground
      plane [0] -= levelElevation;
      float [][] corners = {{triangle [0][0], triangle [0][1]}, {triangle [1][0], triangle [1][1]},
                            {triangle [2][0], triangle [2][1]}};
      Area remaining = null;
      java.awt.geom.Rectangle2D triangleBounds = AssistantMeshBuilder.getArea(corners).getBounds2D();
      for (int i = 0; i < footprints.size(); i++) {
        if (footprintElevations.get(i) <= triangleTop + FOOTPRINT_MARGIN
            && footprints.get(i).intersects(triangleBounds)) {
          if (remaining == null) {
            remaining = AssistantMeshBuilder.getArea(corners);
          }
          Area before = i < roomFootprints ? new Area(remaining) : null;
          remaining.subtract(footprints.get(i));
          if (before != null && !roomOpen [i] && !before.equals(remaining)) {
            roomOpen [i] = true;
            openRooms++;
          }
        }
      }
      for (int i = areas.size() - 1; i >= 0; i--) {
        if (areas.get(i).intersects(triangleBounds)) {
          if (remaining == null) {
            remaining = AssistantMeshBuilder.getArea(corners);
          }
          Area part = new Area(remaining);
          part.intersect(areas.get(i));
          if (!part.isEmpty()) {
            addGround(mesh, AssistantMeshBuilder.getTrapezoids(part), plane, areaMaterials.get(i));
            remaining.subtract(areas.get(i));
          }
        }
      }
      if (remaining == null) {
        addGround(mesh, Collections.singletonList(corners), plane, material);
      } else if (!remaining.isEmpty()) {
        addGround(mesh, AssistantMeshBuilder.getTrapezoids(remaining), plane, material);
      }
      // The sides of the triangles that have no neighbor are the border of the ground
      for (int i = 0; i < 3; i++) {
        float [] point = triangle [i];
        float [] next = triangle [(i + 1) % 3];
        String key = point [0] + "," + point [1] + ";" + next [0] + "," + next [1];
        String reverseKey = next [0] + "," + next [1] + ";" + point [0] + "," + point [1];
        if (sides.containsKey(reverseKey)) {
          sides.get(reverseKey) [0]++;
        } else {
          sides.put(key, new int [] {1, sidePoints.size()});
          sidePoints.add(new float [][] {point, next, triangle [(i + 2) % 3]});
        }
      }
    }
    AssistantMeshBuilder.Material sideMaterial = mesh.getMaterial(0x7A6A58);
    for (int [] side : sides.values()) {
      if (side [0] == 1) {
        float [][] border = sidePoints.get(side [1]);
        float [] point = border [0];
        float [] next = border [1];
        // Seen from the outside, away from the third corner of the triangle
        float nx = next [1] - point [1];
        float ny = -(next [0] - point [0]);
        if (nx * (border [2][0] - point [0]) + ny * (border [2][1] - point [1]) > 0) {
          nx = -nx;
          ny = -ny;
        }
        mesh.addPolygon(new float [][] {
            {point [0], lowest - skirt - levelElevation, point [1]}, {next [0], lowest - skirt - levelElevation, next [1]},
            {next [0], next [2] - levelElevation, next [1]}, {point [0], point [2] - levelElevation, point [1]}},
            sideMaterial, nx, 0, ny);
      }
    }
    counts [0] = openRooms;
    counts [1] = areas.size();
    return mesh.store("terrain");
  }

  /**
   * Returns a text that changes when the rooms and the walls the ground may be open under change.
   */
  private String getFootprintSignature(Level terrainLevel) {
    StringBuilder signature = new StringBuilder();
    for (Room room : this.home.getRooms()) {
      if (room.isFloorVisible() && room.getLevel() != terrainLevel) {
        signature.append('R').append(room.getLevel() != null ? room.getLevel().getElevation() : 0f);
        for (float [] point : room.getPoints()) {
          signature.append(',').append(point [0]).append(',').append(point [1]);
        }
      }
    }
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() != terrainLevel) {
        signature.append('W').append(wall.getLevel() != null ? wall.getLevel().getElevation() : 0f);
        for (float [] point : wall.getPoints()) {
          signature.append(',').append(point [0]).append(',').append(point [1]);
        }
      }
    }
    return Integer.toHexString(signature.toString().hashCode()) + "-" + signature.length();
  }

  /**
   * Builds again the model of the grounds of the home if the rooms or the walls they are
   * open under changed since they were built. The model of a ground follows from its
   * description and from the rooms: replacing it isn't a change to undo.
   * @return the count of grounds built again
   */
  @SuppressWarnings("unchecked")
  int refreshTerrain() {
    int count = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      String spec = piece.getProperty(TERRAIN_PARAMETERS_PROPERTY);
      if (spec == null || piece.getProperty(TERRAIN_PROPERTY) == null) {
        continue;
      }
      String signature = getFootprintSignature(piece.getLevel());
      if (signature.equals(piece.getProperty(TERRAIN_FOOTPRINT_PROPERTY))) {
        continue;
      }
      try {
        Object parsed = JSONParser.parse(spec);
        if (!(parsed instanceof Map)) {
          continue;
        }
        Map<String, Object> parameters = (Map<String, Object>)parsed;
        List<float []> points = getTerrainPoints(parameters);
        List<float [][]> triangles = HomeTerrain.getTriangles(null, piece.getProperty(TERRAIN_TRIM_PROPERTY), triangulate(points));
        if (triangles.isEmpty()) {
          continue;
        }
        float lowest = Float.MAX_VALUE;
        for (float [] point : points) {
          lowest = Math.min(lowest, point [2]);
        }
        float skirt = Math.max(1, Math.min(2000, AssistantFurnitureBuilder.getNumber(parameters, "thickness", 30)));
        AssistantGeneratedModel model = buildTerrainModel(parameters, triangles, piece.getLevel(), lowest, skirt,
            new ArrayList<String>(), new int [2]);
        piece.setModel(model.getModel());
        piece.setIcon(model.getIcon());
        piece.setPlanIcon(model.getPlanIcon());
        piece.setProperty(TERRAIN_FOOTPRINT_PROPERTY, signature);
        count++;
      } catch (IOException ex) {
        // The ground keeps its model
      } catch (RuntimeException ex) {
        // The ground keeps its model
      }
    }
    return count;
  }

  private static void addGround(AssistantMeshBuilder mesh, List<float [][]> polygons, float [] plane,
                                AssistantMeshBuilder.Material material) {
    for (float [][] polygon : polygons) {
      float [][] points = new float [polygon.length][];
      for (int i = 0; i < polygon.length; i++) {
        points [i] = new float [] {polygon [i][0], plane [0] + plane [1] * polygon [i][0] + plane [2] * polygon [i][1],
                                   polygon [i][1]};
      }
      mesh.addPolygon(points, material, 0, 1, 0);
    }
  }

  /**
   * Returns what trims the edge of a ground from the parameters of <code>set_terrain</code>, or <code>null</code>:
   * <code>max_edge</code> in cm, <code>"auto"</code> for 5 times the median side of its triangles, and
   * <code>clip</code>, the outline it stays in. An automatic length is written in the parameters.
   */
  private static String getTerrainTrim(Map<String, Object> parameters, List<float [][]> triangles) throws IOException {
    Object maxEdgeParameter = parameters.get("max_edge");
    float maxEdge = 0;
    if (maxEdgeParameter instanceof Number) {
      maxEdge = ((Number)maxEdgeParameter).floatValue();
    } else if (maxEdgeParameter != null) {
      if (!"auto".equalsIgnoreCase(maxEdgeParameter.toString().trim())) {
        throw new IOException("\"max_edge\" is a length in cm, or \"auto\" for 5 times the usual distance between the points");
      }
      float [] lengths = new float [triangles.size()];
      for (int i = 0; i < lengths.length; i++) {
        float [][] triangle = triangles.get(i);
        // The shortest side of a triangle tells the distance between the points there
        lengths [i] = (float)Math.min(Math.hypot(triangle [0][0] - triangle [1][0], triangle [0][1] - triangle [1][1]),
            Math.min(Math.hypot(triangle [1][0] - triangle [2][0], triangle [1][1] - triangle [2][1]),
                Math.hypot(triangle [2][0] - triangle [0][0], triangle [2][1] - triangle [0][1])));
      }
      java.util.Arrays.sort(lengths);
      maxEdge = Math.max(100, Math.round(lengths [lengths.length / 2] * 5));
      parameters.put("max_edge", Double.valueOf(maxEdge));
    }
    List<float []> clip = AssistantFurnitureBuilder.getPoints(parameters, "clip", 2);
    if (parameters.get("clip") != null && clip.size() < 3) {
      throw new IOException("\"clip\" is the outline the ground stays in: 3 points [x,y] at least");
    }
    if (!(maxEdge > 0) && clip.size() < 3) {
      return null;
    }
    Map<String, Object> trim = new LinkedHashMap<String, Object>();
    if (maxEdge > 0) {
      trim.put("max_edge", Double.valueOf(maxEdge));
    }
    if (clip.size() >= 3) {
      trim.put("clip", parameters.get("clip"));
    }
    return toJson(trim);
  }

  /**
   * Returns the given triangles without the ones whose center is out of <code>clip</code>, then without the ones
   * of the edge that have a side along it longer than <code>maxEdge</code>: the long slivers that join
   * the far points of a ragged edge. The triangles inside the ground are kept whatever their size.
   */
  static List<float [][]> trimTriangles(List<float [][]> triangles, float maxEdge, float [][] clip) {
    List<float [][]> kept = triangles;
    if (clip != null) {
      kept = new ArrayList<float [][]>();
      for (float [][] triangle : triangles) {
        if (AssistantRoomFurnisher.contains(clip, (triangle [0][0] + triangle [1][0] + triangle [2][0]) / 3,
                (triangle [0][1] + triangle [1][1] + triangle [2][1]) / 3)) {
          kept.add(triangle);
        }
      }
    }
    if (!(maxEdge > 0) || kept.isEmpty()) {
      return kept;
    }
    // The triangles at each side
    int count = kept.size();
    Map<Long, Integer> corners = new HashMap<Long, Integer>();
    long [][] sides = new long [count][3];
    Map<Long, int []> sideTriangles = new HashMap<Long, int []>();
    for (int i = 0; i < count; i++) {
      float [][] triangle = kept.get(i);
      int [] indices = new int [3];
      for (int j = 0; j < 3; j++) {
        Long place = Long.valueOf(((long)Float.floatToIntBits(triangle [j][0]) << 32) | (Float.floatToIntBits(triangle [j][1]) & 0xFFFFFFFFL));
        Integer index = corners.get(place);
        if (index == null) {
          corners.put(place, index = Integer.valueOf(corners.size()));
        }
        indices [j] = index.intValue();
      }
      for (int j = 0; j < 3; j++) {
        int a = indices [j];
        int b = indices [(j + 1) % 3];
        sides [i][j] = (long)Math.min(a, b) * 4000000L + Math.max(a, b);
        int [] pair = sideTriangles.get(Long.valueOf(sides [i][j]));
        if (pair == null) {
          sideTriangles.put(Long.valueOf(sides [i][j]), new int [] {i, -1});
        } else {
          pair [1] = i;
        }
      }
    }
    boolean [] removed = new boolean [count];
    List<Integer> stack = new ArrayList<Integer>();
    for (int i = 0; i < count; i++) {
      stack.add(Integer.valueOf(i));
    }
    while (!stack.isEmpty()) {
      int i = stack.remove(stack.size() - 1).intValue();
      if (removed [i]) {
        continue;
      }
      float [][] triangle = kept.get(i);
      for (int j = 0; j < 3; j++) {
        int [] pair = sideTriangles.get(Long.valueOf(sides [i][j]));
        int other = pair [0] == i ? pair [1] : pair [0];
        if ((other < 0 || removed [other])
            && Math.hypot(triangle [j][0] - triangle [(j + 1) % 3][0], triangle [j][1] - triangle [(j + 1) % 3][1]) > maxEdge) {
          removed [i] = true;
          break;
        }
      }
      if (removed [i]) {
        // Its neighbors are at the edge now
        for (int j = 0; j < 3; j++) {
          int [] pair = sideTriangles.get(Long.valueOf(sides [i][j]));
          int other = pair [0] == i ? pair [1] : pair [0];
          if (other >= 0 && !removed [other]) {
            stack.add(Integer.valueOf(other));
          }
        }
      }
    }
    List<float [][]> result = new ArrayList<float [][]>();
    for (int i = 0; i < count; i++) {
      if (!removed [i]) {
        result.add(kept.get(i));
      }
    }
    return result;
  }

  /**
   * Returns the triangles (Delaunay) joining the given points (x, y, z),
   * each one an array of three points.
   */
  static List<float [][]> triangulate(List<float []> points) {
    // Without the points at the same place
    List<float []> vertices = new ArrayList<float []>();
    Map<String, Integer> places = new HashMap<String, Integer>();
    float minX = Float.MAX_VALUE;
    float minY = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE;
    float maxY = -Float.MAX_VALUE;
    for (float [] point : points) {
      String place = Math.round(point [0]) + "," + Math.round(point [1]);
      Integer index = places.get(place);
      if (index != null) {
        vertices.set(index, point);
      } else {
        places.put(place, vertices.size());
        vertices.add(point);
      }
      minX = Math.min(minX, point [0]);
      minY = Math.min(minY, point [1]);
      maxX = Math.max(maxX, point [0]);
      maxY = Math.max(maxY, point [1]);
    }
    List<float [][]> result = new ArrayList<float [][]>();
    if (vertices.size() < 3) {
      return result;
    }
    if (vertices.size() > SIMPLE_TRIANGULATION_POINTS) {
      return triangulateFast(vertices, minX, minY, maxX, maxY);
    }
    // Bowyer-Watson: a triangle around all the points, then each point added in turn
    double size = Math.max(maxX - minX, maxY - minY) + 1;
    double centerX = (minX + maxX) / 2.0;
    double centerY = (minY + maxY) / 2.0;
    int count = vertices.size();
    double [][] coordinates = new double [count + 3][];
    for (int i = 0; i < count; i++) {
      coordinates [i] = new double [] {vertices.get(i) [0], vertices.get(i) [1]};
    }
    coordinates [count] = new double [] {centerX - 30 * size, centerY - 10 * size};
    coordinates [count + 1] = new double [] {centerX + 30 * size, centerY - 10 * size};
    coordinates [count + 2] = new double [] {centerX, centerY + 30 * size};
    List<int []> triangles = new ArrayList<int []>();
    triangles.add(new int [] {count, count + 1, count + 2});
    for (int i = 0; i < count; i++) {
      double [] point = coordinates [i];
      List<int []> edges = new ArrayList<int []>();
      for (int t = triangles.size() - 1; t >= 0; t--) {
        int [] triangle = triangles.get(t);
        if (isInCircle(coordinates [triangle [0]], coordinates [triangle [1]], coordinates [triangle [2]], point)) {
          triangles.remove(t);
          for (int side = 0; side < 3; side++) {
            int start = triangle [side];
            int end = triangle [(side + 1) % 3];
            boolean shared = false;
            for (int e = 0; e < edges.size(); e++) {
              if (edges.get(e) [0] == end && edges.get(e) [1] == start
                  || edges.get(e) [0] == start && edges.get(e) [1] == end) {
                edges.remove(e);
                shared = true;
                break;
              }
            }
            if (!shared) {
              edges.add(new int [] {start, end});
            }
          }
        }
      }
      for (int [] edge : edges) {
        triangles.add(new int [] {edge [0], edge [1], i});
      }
    }
    for (int [] triangle : triangles) {
      if (triangle [0] < count && triangle [1] < count && triangle [2] < count) {
        double [] a = coordinates [triangle [0]];
        double [] b = coordinates [triangle [1]];
        double [] c = coordinates [triangle [2]];
        if (Math.abs((b [0] - a [0]) * (c [1] - a [1]) - (b [1] - a [1]) * (c [0] - a [0])) > 0.01) {
          result.add(new float [][] {vertices.get(triangle [0]), vertices.get(triangle [1]), vertices.get(triangle [2])});
        }
      }
    }
    return result;
  }

  /**
   * Returns the Delaunay triangles of many points: each point is looked for from the triangle of the
   * point before it, close to it, and only the triangles around it are changed.
   */
  private static List<float [][]> triangulateFast(List<float []> vertices, float minX, float minY, float maxX, float maxY) {
    final int count = vertices.size();
    double size = Math.max(maxX - minX, maxY - minY) + 1;
    double centerX = (minX + maxX) / 2.0;
    double centerY = (minY + maxY) / 2.0;
    final double [][] coordinates = new double [count + 3][];
    for (int i = 0; i < count; i++) {
      coordinates [i] = new double [] {vertices.get(i) [0], vertices.get(i) [1]};
    }
    coordinates [count] = new double [] {centerX - 30 * size, centerY - 10 * size};
    coordinates [count + 1] = new double [] {centerX + 30 * size, centerY - 10 * size};
    coordinates [count + 2] = new double [] {centerX, centerY + 30 * size};
    // The points in the order of the cells of a grid walked back and forth
    Integer [] order = new Integer [count];
    for (int i = 0; i < count; i++) {
      order [i] = i;
    }
    final int cells = Math.max(1, (int)Math.sqrt(count / 4.0));
    final double cellWidth = (maxX - minX + 1) / cells;
    final double cellHeight = (maxY - minY + 1) / cells;
    final double originX = minX;
    final double originY = minY;
    java.util.Arrays.sort(order, new java.util.Comparator<Integer>() {
        public int compare(Integer index1, Integer index2) {
          int row1 = (int)((coordinates [index1][1] - originY) / cellHeight);
          int row2 = (int)((coordinates [index2][1] - originY) / cellHeight);
          if (row1 != row2) {
            return row1 - row2;
          }
          int column1 = (int)((coordinates [index1][0] - originX) / cellWidth);
          int column2 = (int)((coordinates [index2][0] - originX) / cellWidth);
          if (column1 != column2) {
            return row1 % 2 == 0 ? column1 - column2 : column2 - column1;
          }
          return index1 - index2;
        }
      });
    // Triangles turn the same way; neighbors [3 * t + i] is across the side from the corner i to the next one
    int capacity = 2 * count + 16;
    int [] corners = new int [capacity * 3];
    int [] neighbors = new int [capacity * 3];
    boolean [] alive = new boolean [capacity];
    int triangleCount = 1;
    corners [0] = count;
    corners [1] = count + 1;
    corners [2] = count + 2;
    neighbors [0] = neighbors [1] = neighbors [2] = -1;
    alive [0] = true;
    if (orient(coordinates [count], coordinates [count + 1], coordinates [count + 2]) < 0) {
      corners [1] = count + 2;
      corners [2] = count + 1;
    }
    int last = 0;
    int [] stack = new int [64];
    int [] cavity = new int [64];
    int [] marks = new int [capacity];
    int [] free = new int [capacity];
    int freeCount = 0;
    Map<Integer, Integer> startTriangles = new HashMap<Integer, Integer>();
    Map<Integer, Integer> endTriangles = new HashMap<Integer, Integer>();
    for (int n = 0; n < count; n++) {
      int index = order [n];
      double [] point = coordinates [index];
      // Walks from the last triangle to the one that holds the point
      int current = last;
      int steps = 0;
      boolean moved = true;
      while (moved && steps++ < triangleCount + 8) {
        moved = false;
        for (int side = 0; side < 3; side++) {
          double [] a = coordinates [corners [current * 3 + side]];
          double [] b = coordinates [corners [current * 3 + (side + 1) % 3]];
          if (orient(a, b, point) < 0 && neighbors [current * 3 + side] >= 0) {
            current = neighbors [current * 3 + side];
            moved = true;
            break;
          }
        }
      }
      if (!isInCircle(coordinates [corners [current * 3]], coordinates [corners [current * 3 + 1]],
              coordinates [corners [current * 3 + 2]], point)) {
        // The walk went wrong on aligned points
        current = -1;
        for (int t = 0; t < triangleCount && current < 0; t++) {
          if (alive [t] && isInCircle(coordinates [corners [t * 3]], coordinates [corners [t * 3 + 1]],
                  coordinates [corners [t * 3 + 2]], point)) {
            current = t;
          }
        }
        if (current < 0) {
          continue;
        }
      }
      // The triangles whose circle holds the point, from neighbor to neighbor
      int cavityCount = 0;
      int stackCount = 0;
      stack [stackCount++] = current;
      marks [current] = n + 1;
      while (stackCount > 0) {
        int triangle = stack [--stackCount];
        if (cavityCount == cavity.length) {
          cavity = java.util.Arrays.copyOf(cavity, cavity.length * 2);
        }
        cavity [cavityCount++] = triangle;
        for (int side = 0; side < 3; side++) {
          int neighbor = neighbors [triangle * 3 + side];
          if (neighbor >= 0 && marks [neighbor] != n + 1
              && isInCircle(coordinates [corners [neighbor * 3]], coordinates [corners [neighbor * 3 + 1]],
                     coordinates [corners [neighbor * 3 + 2]], point)) {
            marks [neighbor] = n + 1;
            if (stackCount == stack.length) {
              stack = java.util.Arrays.copyOf(stack, stack.length * 2);
            }
            stack [stackCount++] = neighbor;
          }
        }
      }
      // A new triangle on each side of the hole
      startTriangles.clear();
      endTriangles.clear();
      for (int c = 0; c < cavityCount; c++) {
        int triangle = cavity [c];
        for (int side = 0; side < 3; side++) {
          int neighbor = neighbors [triangle * 3 + side];
          if (neighbor >= 0 && marks [neighbor] == n + 1) {
            continue;
          }
          int start = corners [triangle * 3 + side];
          int end = corners [triangle * 3 + (side + 1) % 3];
          int created;
          if (freeCount > 0) {
            created = free [--freeCount];
          } else {
            if (triangleCount == capacity) {
              capacity *= 2;
              corners = java.util.Arrays.copyOf(corners, capacity * 3);
              neighbors = java.util.Arrays.copyOf(neighbors, capacity * 3);
              alive = java.util.Arrays.copyOf(alive, capacity);
              marks = java.util.Arrays.copyOf(marks, capacity);
              free = java.util.Arrays.copyOf(free, capacity);
            }
            created = triangleCount++;
          }
          corners [created * 3] = start;
          corners [created * 3 + 1] = end;
          corners [created * 3 + 2] = index;
          neighbors [created * 3] = neighbor;
          neighbors [created * 3 + 1] = neighbors [created * 3 + 2] = -1;
          alive [created] = true;
          marks [created] = 0;
          if (neighbor >= 0) {
            for (int k = 0; k < 3; k++) {
              if (neighbors [neighbor * 3 + k] == triangle) {
                neighbors [neighbor * 3 + k] = created;
              }
            }
          }
          startTriangles.put(start, created);
          endTriangles.put(end, created);
          last = created;
        }
      }
      for (Map.Entry<Integer, Integer> entry : startTriangles.entrySet()) {
        int created = entry.getValue();
        // Its side from its end to the point is shared with the triangle that starts at its end
        Integer next = startTriangles.get(corners [created * 3 + 1]);
        Integer previous = endTriangles.get(corners [created * 3]);
        neighbors [created * 3 + 1] = next != null ? next : -1;
        neighbors [created * 3 + 2] = previous != null ? previous : -1;
      }
      for (int c = 0; c < cavityCount; c++) {
        alive [cavity [c]] = false;
        free [freeCount++] = cavity [c];
      }
    }
    List<float [][]> result = new ArrayList<float [][]>();
    for (int t = 0; t < triangleCount; t++) {
      if (alive [t] && corners [t * 3] < count && corners [t * 3 + 1] < count && corners [t * 3 + 2] < count) {
        double [] a = coordinates [corners [t * 3]];
        double [] b = coordinates [corners [t * 3 + 1]];
        double [] c = coordinates [corners [t * 3 + 2]];
        if (Math.abs((b [0] - a [0]) * (c [1] - a [1]) - (b [1] - a [1]) * (c [0] - a [0])) > 0.01) {
          result.add(new float [][] {vertices.get(corners [t * 3]), vertices.get(corners [t * 3 + 1]), vertices.get(corners [t * 3 + 2])});
        }
      }
    }
    return result;
  }

  private static double orient(double [] a, double [] b, double [] c) {
    return (b [0] - a [0]) * (c [1] - a [1]) - (b [1] - a [1]) * (c [0] - a [0]);
  }

  private static boolean isInCircle(double [] a, double [] b, double [] c, double [] point) {
    double ax = a [0] - point [0];
    double ay = a [1] - point [1];
    double bx = b [0] - point [0];
    double by = b [1] - point [1];
    double cx = c [0] - point [0];
    double cy = c [1] - point [1];
    double determinant = (ax * ax + ay * ay) * (bx * cy - cx * by)
        - (bx * bx + by * by) * (ax * cy - cx * ay)
        + (cx * cx + cy * cy) * (ax * by - bx * ay);
    double orientation = (b [0] - a [0]) * (c [1] - a [1]) - (b [1] - a [1]) * (c [0] - a [0]);
    return orientation > 0 ? determinant > 0 : determinant < 0;
  }

  /**
   * Returns the height above the elevation 0 of the terrain at a point of
   * the plan, or <code>null</code> if no terrain covers it.
   */
  Float getTerrainHeight(float x, float y) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      String spec = piece.getProperty(TERRAIN_PROPERTY);
      if (spec == null) {
        continue;
      }
      String trim = piece.getProperty(TERRAIN_TRIM_PROPERTY);
      if (!spec.equals(this.terrainSpec) || (trim == null ? this.terrainTrim != null : !trim.equals(this.terrainTrim))) {
        this.terrainTriangles = HomeTerrain.getTriangles(spec, trim);
        this.terrainSpec = spec;
        this.terrainTrim = trim;
        this.terrainIndex = null;
        if (this.terrainTriangles.size() > 2000) {
          // The triangles over each cell of a grid, in their order
          float [] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
          for (float [][] triangle : this.terrainTriangles) {
            for (float [] corner : triangle) {
              bounds [0] = Math.min(bounds [0], corner [0]);
              bounds [1] = Math.min(bounds [1], corner [1]);
              bounds [2] = Math.max(bounds [2], corner [0]);
              bounds [3] = Math.max(bounds [3], corner [1]);
            }
          }
          int cells = Math.max(1, Math.min(400, (int)Math.sqrt(this.terrainTriangles.size() / 2.0)));
          this.terrainIndexBounds = bounds;
          this.terrainIndexCells = cells;
          List<List<float [][]>> index = new ArrayList<List<float [][]>>(cells * cells);
          for (int i = 0; i < cells * cells; i++) {
            index.add(null);
          }
          float cellWidth = Math.max(1E-3f, (bounds [2] - bounds [0]) / cells);
          float cellHeight = Math.max(1E-3f, (bounds [3] - bounds [1]) / cells);
          for (float [][] triangle : this.terrainTriangles) {
            int column1 = cells;
            int row1 = cells;
            int column2 = 0;
            int row2 = 0;
            for (float [] corner : triangle) {
              column1 = Math.min(column1, (int)((corner [0] - bounds [0]) / cellWidth));
              column2 = Math.max(column2, (int)((corner [0] - bounds [0]) / cellWidth));
              row1 = Math.min(row1, (int)((corner [1] - bounds [1]) / cellHeight));
              row2 = Math.max(row2, (int)((corner [1] - bounds [1]) / cellHeight));
            }
            for (int row = Math.max(0, row1); row <= Math.min(cells - 1, row2); row++) {
              for (int column = Math.max(0, column1); column <= Math.min(cells - 1, column2); column++) {
                List<float [][]> cell = index.get(row * cells + column);
                if (cell == null) {
                  index.set(row * cells + column, cell = new ArrayList<float [][]>());
                }
                cell.add(triangle);
              }
            }
          }
          this.terrainIndex = index;
        }
      }
      List<float [][]> candidates = this.terrainTriangles;
      if (this.terrainIndex != null) {
        float [] bounds = this.terrainIndexBounds;
        if (x < bounds [0] - 0.01f || x > bounds [2] + 0.01f || y < bounds [1] - 0.01f || y > bounds [3] + 0.01f) {
          continue;
        }
        int cells = this.terrainIndexCells;
        int column = Math.max(0, Math.min(cells - 1, (int)((x - bounds [0]) / Math.max(1E-3f, (bounds [2] - bounds [0]) / cells))));
        int row = Math.max(0, Math.min(cells - 1, (int)((y - bounds [1]) / Math.max(1E-3f, (bounds [3] - bounds [1]) / cells))));
        candidates = this.terrainIndex.get(row * cells + column);
        if (candidates == null) {
          continue;
        }
      }
      for (float [][] triangle : candidates) {
        double determinant = (triangle [1][1] - triangle [2][1]) * (triangle [0][0] - triangle [2][0])
            + (triangle [2][0] - triangle [1][0]) * (triangle [0][1] - triangle [2][1]);
        double w1 = ((triangle [1][1] - triangle [2][1]) * (x - triangle [2][0])
            + (triangle [2][0] - triangle [1][0]) * (y - triangle [2][1])) / determinant;
        double w2 = ((triangle [2][1] - triangle [0][1]) * (x - triangle [2][0])
            + (triangle [0][0] - triangle [2][0]) * (y - triangle [2][1])) / determinant;
        double w3 = 1 - w1 - w2;
        if (w1 >= -1E-4 && w2 >= -1E-4 && w3 >= -1E-4) {
          return (float)(w1 * triangle [0][2] + w2 * triangle [1][2] + w3 * triangle [2][2]);
        }
      }
    }
    return null;
  }

  /**
   * Returns the height of the terrain at its point the closest to a point that it doesn't cover,
   * and the distance to it, or <code>null</code> if the home has no terrain.
   */
  float [] getNearestTerrainHeight(float x, float y) {
    boolean terrain = false;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      terrain |= piece.getProperty(TERRAIN_PROPERTY) != null;
    }
    if (!terrain) {
      return null;
    }
    for (float radius = 25; radius <= 200000; radius *= 1.25f) {
      for (int i = 0; i < 24; i++) {
        double angle = Math.PI * 2 * i / 24;
        Float height = getTerrainHeight(x + (float)Math.cos(angle) * radius, y + (float)Math.sin(angle) * radius);
        if (height != null) {
          return new float [] {height, radius};
        }
      }
    }
    return null;
  }

  // ---- Roofs ----

  private static final String [] ROOF_PARAMETERS = {"points", "eave_height", "overhang", "pitch", "thickness", "type",
      "ridge", "low_side", "edges", "color", "texture", "texture_id", "texture_category", "texture_scale", "texture_angle",
      "gable_color", "fascia_color", "underside_color", "gutter_color", "fascia", "soffit", "ridge_cap", "gutters",
      "downspouts", "gable_walls", "dormers", "clip", "clip_to_walls", "clip_to_rooms", "clip_depth", "holes", "hole_pieces"};
  // The keys of the objects nested in the commands of roofs
  private static final List<String> EDGE_KEYS = java.util.Arrays.asList(
      "type", "pitch", "overhang", "eave_height", "eave_spans", "gutter", "gutter_spans", "fascia", "clip_of");
  private static final List<String> DORMER_KEYS = java.util.Arrays.asList(
      "side", "edge", "position", "offset", "width", "height", "setback", "type", "pitch", "ridge", "overhang",
      "window", "windows", "window_width", "window_height", "window_spacing", "window_gap");
  private static final List<String> DORMER_WINDOW_KEYS = java.util.Arrays.asList("name", "width", "height", "sill");
  private static final List<String> DOWNSPOUT_KEYS = java.util.Arrays.asList("edge", "at", "to");
  /** The place a dormer had the last time its roof was built, kept in its description. */
  private static final String DORMER_PLACE_KEY = "at";

  /**
   * Removes the keys of an object nested in a command that the command doesn't read, and reports them.
   */
  private void dropUnknownKeys(String action, String where, Map<String, Object> object, List<String> knownKeys,
                               List<String> hiddenKeys, List<String> notes) {
    String remark = AssistantCommand.describeUnknownKeys(where, object, knownKeys, hiddenKeys);
    if (remark != null) {
      notes.add("Warning: " + action + " " + remark);
      List<String> known = new ArrayList<String>(knownKeys);
      if (hiddenKeys != null) {
        known.addAll(hiddenKeys);
      }
      object.keySet().retainAll(known);
    }
  }

  /**
   * Returns a copy of the edges of the description of a roof without the keys an edge doesn't have,
   * which are reported.
   */
  private List<Object> cleanEdges(String action, Object edges, List<String> notes) {
    List<Object> cleanEdges = new ArrayList<Object>();
    List<Integer> places = new ArrayList<Integer>();
    boolean numbered = false;
    int index = 0;
    for (Object edge : (List<?>)edges) {
      index++;
      if (edge instanceof Map) {
        Map<String, Object> cleanEdge = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)edge).entrySet()) {
          cleanEdge.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        // An edge may tell its number, from 1, as the edges changed by modify_roof do
        Object number = cleanEdge.remove("index");
        int place = number instanceof Number ? ((Number)number).intValue() : 0;
        if (place >= 1 && place <= AssistantRoofModel.MAX_POINTS) {
          numbered = true;
        } else {
          place = index;
        }
        dropUnknownKeys(action, "the edge " + place, cleanEdge, EDGE_KEYS, null, notes);
        cleanEdges.add(cleanEdge);
        places.add(Integer.valueOf(place));
      } else {
        cleanEdges.add(edge);
        places.add(Integer.valueOf(index));
      }
    }
    if (numbered) {
      // Each edge at its place, the other ones with the default type
      int count = 0;
      for (Integer place : places) {
        count = Math.max(count, place.intValue());
      }
      List<Object> placedEdges = new ArrayList<Object>();
      for (int i = 0; i < count; i++) {
        placedEdges.add(new LinkedHashMap<String, Object>());
      }
      for (int i = 0; i < cleanEdges.size(); i++) {
        placedEdges.set(places.get(i).intValue() - 1, cleanEdges.get(i));
      }
      return placedEdges;
    }
    return cleanEdges;
  }

  /**
   * Returns a copy of the downspouts of the description of a roof, checked as its edges are.
   */
  private Object cleanDownspouts(String action, Object downspouts, List<String> notes) {
    if (!(downspouts instanceof List)) {
      return downspouts;
    }
    List<Object> cleanDownspouts = new ArrayList<Object>();
    int index = 0;
    for (Object downspout : (List<?>)downspouts) {
      index++;
      if (downspout instanceof Map) {
        Map<String, Object> cleanDownspout = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)downspout).entrySet()) {
          cleanDownspout.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        dropUnknownKeys(action, "the downspout " + index, cleanDownspout, DOWNSPOUT_KEYS, null, notes);
        cleanDownspouts.add(cleanDownspout);
      } else {
        notes.add("Warning: " + action + " ignored the downspout " + index
            + ": a downspout is {\"edge\":N,\"at\":N}, with the number of its edge and the distance in cm from the start of that edge");
      }
    }
    return cleanDownspouts;
  }

  /**
   * Keeps in the description of a roof the place where each of its dormers was built, so they stay
   * on their side, at the same point of the plan, when the corners or the edges of the roof change.
   */
  @SuppressWarnings("unchecked")
  private static void keepDormerPlaces(Map<String, Object> spec, AssistantRoofModel roof) {
    if (spec.get("dormers") instanceof List) {
      List<Object> dormers = new ArrayList<Object>();
      int index = 0;
      for (Object dormer : (List<?>)spec.get("dormers")) {
        if (dormer instanceof Map) {
          Map<String, Object> copy = new LinkedHashMap<String, Object>((Map<String, Object>)dormer);
          double [] place = index < roof.getDormerPlaces().size() ? roof.getDormerPlaces().get(index) : null;
          if (place != null) {
            List<Object> values = new ArrayList<Object>();
            for (double value : place) {
              values.add(Double.valueOf(Math.round(value * 1000) / 1000.));
            }
            copy.put(DORMER_PLACE_KEY, values);
          }
          dormers.add(copy);
        } else {
          dormers.add(dormer);
        }
        index++;
      }
      spec.put("dormers", dormers);
    }
  }

  /**
   * Returns the walls that come out of the top of a roof, as a remark for the answer of the commands
   * that change it, or an empty string.
   */
  private String describeWallsAbove(HomePieceOfFurniture roofPiece, AssistantRoofModel roof) {
    HomeRoofs.Roof homeRoof = new HomeRoofs.Roof(roofPiece, roof,
        roofPiece.getLevel() != null ? roofPiece.getLevel().getElevation() : 0);
    List<Wall> walls = HomeRoofs.getWallsAbove(this.home, homeRoof);
    for (java.util.Iterator<Wall> it = walls.iterator(); it.hasNext(); ) {
      // Not the walls of a taller part of the building beside the roof, nor the ones under another roof:
      // fitting them to this roof would cut them down
      if (HomeDefects.isWallBesideRoof(this.home, it.next(), homeRoof)) {
        it.remove();
      }
    }
    if (walls.isEmpty()) {
      return "";
    }
    StringBuilder ids = new StringBuilder();
    StringBuilder list = new StringBuilder();
    for (int i = 0; i < walls.size() && i < 30; i++) {
      ids.append(i > 0 ? ", " : "").append(this.executor.getId(walls.get(i)));
      list.append(i > 0 ? "," : "").append('"').append(this.executor.getId(walls.get(i))).append('"');
    }
    return ". " + walls.size() + (walls.size() == 1 ? " wall now rises" : " walls now rise") + " above this roof: " + ids
        + (walls.size() > 30 ? "..." : "") + ". Fit them with {\"action\":\"fit_walls_to_roof\",\"roof\":\""
        + this.executor.getId(roofPiece) + "\",\"ids\":[" + list + "]}";
  }

  // ---- Roofs clipped by taller walls ----

  /**
   * Computes what the walls of the taller parts of the building cut out of a roof, from the keys
   * <code>clip_to_walls</code>, <code>clip_to_rooms</code> and <code>clip</code> of its description,
   * and stores it in <code>clip_areas</code>.
   * @return what was cut, to tell in the answer, or <code>null</code>
   */
  private String resolveClip(Map<String, Object> spec, Level level, List<String> notes) throws IOException {
    Object mode = spec.get("clip");
    String modeText = mode != null ? mode.toString().trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_') : null;
    if (Boolean.FALSE.equals(mode) || "none".equals(modeText) || "off".equals(modeText) || "false".equals(modeText)) {
      boolean clipped = spec.get("clip_areas") != null;
      for (String key : new String [] {"clip", "clip_to_walls", "clip_to_rooms", "clip_depth", "clip_areas"}) {
        spec.remove(key);
      }
      return clipped ? "it isn't clipped by walls anymore" : null;
    }
    if (modeText != null && !"taller_walls".equals(modeText) && !"taller".equals(modeText) && !"walls".equals(modeText)
        && !"true".equals(modeText)) {
      throw new IOException("\"clip\" is \"taller_walls\" to cut the roof where it would enter the rooms with walls "
          + "taller than its eaves, or false to remove what walls cut; \"clip_to_walls\":[\"W1\"] and "
          + "\"clip_to_rooms\":[\"R1\"] name the walls and the rooms that cut it");
    }
    Map<String, Object> bareSpec = new LinkedHashMap<String, Object>(spec);
    bareSpec.remove("clip_areas");
    AssistantRoofModel bare = AssistantRoofModel.create(bareSpec);
    float roofElevation = level != null ? level.getElevation() : 0;
    double [] center = AssistantRoofGeometry.getCenter(bare.getPoints());
    double depth = AssistantFurnitureBuilder.getNumber(spec, "clip_depth", 100000);
    if (!(depth > 0)) {
      depth = 100000;
    }
    Area cut = new Area();
    List<String> used = new ArrayList<String>();
    // The walls that run past a side of the roof, its center being beyond their ends: which part of the roof
    // is behind them isn't told by that center
    List<Wall> sideWalls = new ArrayList<Wall>();
    for (Object id : toList(spec.get("clip_to_walls"))) {
      HomeObject item = HomeItemIds.find(this.home, String.valueOf(id));
      if (!(item instanceof Wall)) {
        throw new IOException("\"clip_to_walls\" lists the ids of walls: \"" + id + "\" isn't a wall");
      }
      Wall wall = (Wall)item;
      double length = wall.getLength();
      if (length < 1) {
        continue;
      }
      cut.add(AssistantMeshBuilder.getArea(wall.getPoints()));
      used.add(this.executor.getId(wall));
      double ux = (wall.getXEnd() - wall.getXStart()) / length;
      double uy = (wall.getYEnd() - wall.getYStart()) / length;
      double place = ux * (center [0] - wall.getXStart()) + uy * (center [1] - wall.getYStart());
      if (place < 0 || place > length) {
        sideWalls.add(wall);
        continue;
      }
      // What is behind the wall, seen from the roof
      double nx = -uy;
      double ny = ux;
      if (nx * (center [0] - wall.getXStart()) + ny * (center [1] - wall.getYStart()) > 0) {
        nx = -nx;
        ny = -ny;
      }
      cut.add(getAreaBehind(wall, nx, ny, depth, wall.getThickness() / 2));
    }
    if (!sideWalls.isEmpty()) {
      Area bareFootprint = bare.getGeometry().getFootprint();
      for (Wall wall : sideWalls) {
        double length = wall.getLength();
        double nx = -(wall.getYEnd() - wall.getYStart()) / length;
        double ny = (wall.getXEnd() - wall.getXStart()) / length;
        // What each side of the wall would remove more than the other walls do
        double [] removed = new double [2];
        Area [] behind = new Area [2];
        for (int side = 0; side < 2; side++) {
          behind [side] = getAreaBehind(wall, side == 0 ? nx : -nx, side == 0 ? ny : -ny, depth, 0);
          Area more = (Area)behind [side].clone();
          more.intersect(bareFootprint);
          more.subtract(cut);
          removed [side] = HomeDefects.getSurface(more);
        }
        int side = removed [0] <= removed [1] ? 0 : 1;
        if (removed [side] < 100 || removed [side] * 4 < removed [1 - side]) {
          // The part that the other walls and this one enclose
          cut.add(behind [side]);
        } else {
          notes.add("the wall " + this.executor.getId(wall) + " runs past a side of the roof, with "
              + format(Math.round(removed [0] / 100) / 100.) + " m2 of the roof at one of its sides and "
              + format(Math.round(removed [1] / 100) / 100.) + " m2 at the other one: only the wall itself "
              + "was cut out of the roof. Name with it the wall that the roof stops at, or the room behind them with \"clip_to_rooms\"");
        }
      }
    }
    List<Room> rooms = new ArrayList<Room>();
    for (Object id : toList(spec.get("clip_to_rooms"))) {
      HomeObject item = HomeItemIds.find(this.home, String.valueOf(id));
      if (!(item instanceof Room)) {
        throw new IOException("\"clip_to_rooms\" lists the ids of rooms: \"" + id + "\" isn't a room");
      }
      rooms.add((Room)item);
    }
    if (modeText != null) {
      // The rooms most of whose walls go through the roof or rise above its eaves
      Area footprint = bare.getGeometry().getFootprint();
      for (Room room : this.home.getRooms()) {
        if (rooms.contains(room)) {
          continue;
        }
        Area roomArea = AssistantMeshBuilder.getArea(room.getPoints());
        roomArea.intersect(footprint);
        if (roomArea.isEmpty()) {
          continue;
        }
        float [][] points = room.getPoints();
        double perimeter = 0;
        double tall = 0;
        for (int i = 0; i < points.length; i++) {
          float [] point = points [i];
          float [] next = points [(i + 1) % points.length];
          double sideLength = Math.hypot(next [0] - point [0], next [1] - point [1]);
          perimeter += sideLength;
          Wall wall = getWallAlong(room, (point [0] + next [0]) / 2, (point [1] + next [1]) / 2);
          if (wall != null && isTallerWall(wall, bare, roofElevation)) {
            tall += sideLength;
          }
        }
        if (perimeter > 0 && tall >= 0.6 * perimeter) {
          rooms.add(room);
        }
      }
    }
    for (Room room : rooms) {
      cut.add(AssistantMeshBuilder.getArea(room.getPoints()));
      // With the walls around it: the roof stops at their face
      float [][] points = room.getPoints();
      for (int i = 0; i < points.length; i++) {
        float [] point = points [i];
        float [] next = points [(i + 1) % points.length];
        // Every wall along the side: a side may run along several walls, as thick or not
        for (Wall wall : this.home.getWalls()) {
          if (wall.getLevel() == room.getLevel() && isAlongSide(wall, point, next)) {
            cut.add(AssistantMeshBuilder.getArea(wall.getPoints()));
          }
        }
      }
      used.add(this.executor.getId(room));
    }
    cut = getCutWithOverhangs(bare, cut);
    List<Object> areas = new ArrayList<Object>();
    for (float [][] outline : AssistantMeshBuilder.getOutlines(cut)) {
      if (outline.length >= 3) {
        List<Object> area = new ArrayList<Object>();
        for (float [] point : outline) {
          List<Object> coordinates = new ArrayList<Object>();
          coordinates.add(Double.valueOf(Math.round(point [0] * 100) / 100.));
          coordinates.add(Double.valueOf(Math.round(point [1] * 100) / 100.));
          area.add(coordinates);
        }
        areas.add(area);
      }
    }
    if (areas.isEmpty()) {
      spec.remove("clip_areas");
      return used.isEmpty()
          ? "no room with walls taller than its eaves is under it: nothing was clipped"
          : "nothing of it is behind " + used + ": nothing was clipped";
    }
    spec.put("clip_areas", areas);
    return "clipped at the face of " + used + ", where it has no fascia, gutter nor overhang";
  }

  /**
   * Returns what is behind a wall in the given direction, along the wall and <code>half</code>
   * centimeters beyond its ends, for the walls it may join there.
   */
  private static Area getAreaBehind(Wall wall, double nx, double ny, double depth, double half) {
    double length = wall.getLength();
    double ux = (wall.getXEnd() - wall.getXStart()) / length;
    double uy = (wall.getYEnd() - wall.getYStart()) / length;
    return AssistantMeshBuilder.getArea(new float [][] {
        {(float)(wall.getXStart() - ux * half), (float)(wall.getYStart() - uy * half)},
        {(float)(wall.getXEnd() + ux * half), (float)(wall.getYEnd() + uy * half)},
        {(float)(wall.getXEnd() + ux * half + nx * depth), (float)(wall.getYEnd() + uy * half + ny * depth)},
        {(float)(wall.getXStart() - ux * half + nx * depth), (float)(wall.getYStart() - uy * half + ny * depth)}});
  }

  /**
   * Returns what is cut out of a roof once its overhangs are cut with it: beside what
   * <code>cut</code> removes, the roof keeps its overhang only along the parts of its edges that remain,
   * so nothing of it goes beyond the walls that cut it.
   */
  private static Area getCutWithOverhangs(AssistantRoofModel roof, Area cut) {
    Area footprint = roof.getGeometry().getFootprint();
    double [][] points = roof.getPoints();
    // What remains over the walls of the roof
    Area kept = AssistantMeshBuilder.getArea(AssistantRoofGeometry.toFloats(points));
    kept.subtract(cut);
    double sign = Math.signum(AssistantRoofGeometry.getSignedArea(points));
    Area strips = new Area();
    for (int edge = 0; edge < points.length; edge++) {
      double [] point = points [edge];
      double [] next = points [(edge + 1) % points.length];
      double length = Math.hypot(next [0] - point [0], next [1] - point [1]);
      double overhang = roof.getEdgeOverhang(edge);
      if (length < 0.5 || overhang < 0.01) {
        continue;
      }
      double ux = (next [0] - point [0]) / length;
      double uy = (next [1] - point [1]) / length;
      // Toward the inside of the roof
      double nx = -sign * uy;
      double ny = sign * ux;
      // The parts of the edge that remain, found a hair inside the roof
      Area along = AssistantMeshBuilder.getArea(new float [][] {
          {(float)point [0], (float)point [1]}, {(float)next [0], (float)next [1]},
          {(float)(next [0] + nx * 0.5), (float)(next [1] + ny * 0.5)},
          {(float)(point [0] + nx * 0.5), (float)(point [1] + ny * 0.5)}});
      along.subtract(cut);
      for (float [][] outline : AssistantMeshBuilder.getOutlines(along)) {
        double from = Double.POSITIVE_INFINITY;
        double to = Double.NEGATIVE_INFINITY;
        for (float [] outlinePoint : outline) {
          double t = ux * (outlinePoint [0] - point [0]) + uy * (outlinePoint [1] - point [1]);
          from = Math.min(from, t);
          to = Math.max(to, t);
        }
        if (to - from < 0.05) {
          continue;
        }
        // At a corner of the roof, the overhang goes around it
        if (from < 0.05) {
          from = -roof.getEdgeOverhang((edge + points.length - 1) % points.length);
        }
        if (to > length - 0.05) {
          to = length + roof.getEdgeOverhang((edge + 1) % points.length);
        }
        strips.add(AssistantMeshBuilder.getArea(new float [][] {
            {(float)(point [0] + ux * from + nx * 0.5), (float)(point [1] + uy * from + ny * 0.5)},
            {(float)(point [0] + ux * to + nx * 0.5), (float)(point [1] + uy * to + ny * 0.5)},
            {(float)(point [0] + ux * to - nx * (overhang + 1)), (float)(point [1] + uy * to - ny * (overhang + 1))},
            {(float)(point [0] + ux * from - nx * (overhang + 1)), (float)(point [1] + uy * from - ny * (overhang + 1))}}));
      }
    }
    // An overhang doesn't enter what the walls cut either: the rake of a gable or the eave that runs along
    // the outside of a wall of a room that clips the roof stops at that wall
    strips.subtract(cut);
    kept.add(strips);
    Area removed = (Area)footprint.clone();
    removed.subtract(kept);
    // Nothing more than what the walls ask for when they cut nothing
    Area asked = (Area)cut.clone();
    asked.intersect(footprint);
    return asked.isEmpty() ? asked : removed;
  }

  /**
   * Returns the numbers of the dormers of a roof that are built now and wouldn't be anymore if the roof
   * was clipped by the given rooms, or <code>null</code> if the roof can't be clipped by them.
   */
  List<Integer> getDormersLostByClip(HomePieceOfFurniture roofPiece, List<?> roomIds) {
    try {
      Map<String, Object> spec = new LinkedHashMap<String, Object>(getRoofSpec(roofPiece));
      List<Integer> unbuilt = AssistantRoofModel.create(spec).getUnbuiltDormers();
      spec.put("clip_to_rooms", new ArrayList<Object>(roomIds));
      resolveClip(spec, roofPiece.getLevel(), new ArrayList<String>());
      List<Integer> lost = new ArrayList<Integer>(AssistantRoofModel.create(spec).getUnbuiltDormers());
      lost.removeAll(unbuilt);
      return lost;
    } catch (IOException ex) {
      return null;
    }
  }

  private static List<?> toList(Object value) {
    return value instanceof List ? (List<?>)value
        : value != null ? Collections.singletonList(value) : Collections.emptyList();
  }

  /**
   * Returns <code>true</code> if a wall runs along the side of a room that joins two points, over a centimeter at least.
   */
  private static boolean isAlongSide(Wall wall, float [] start, float [] end) {
    double length = Math.hypot(end [0] - start [0], end [1] - start [1]);
    if (length < 0.5 || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0) {
      return false;
    }
    double ux = (end [0] - start [0]) / length;
    double uy = (end [1] - start [1]) / length;
    double margin = wall.getThickness() / 2 + 5;
    double distanceAtStart = -uy * (wall.getXStart() - start [0]) + ux * (wall.getYStart() - start [1]);
    double distanceAtEnd = -uy * (wall.getXEnd() - start [0]) + ux * (wall.getYEnd() - start [1]);
    if (Math.abs(distanceAtStart) > margin || Math.abs(distanceAtEnd) > margin) {
      return false;
    }
    double t1 = ux * (wall.getXStart() - start [0]) + uy * (wall.getYStart() - start [1]);
    double t2 = ux * (wall.getXEnd() - start [0]) + uy * (wall.getYEnd() - start [1]);
    return Math.min(length, Math.max(t1, t2)) - Math.max(0, Math.min(t1, t2)) > 1;
  }

  /**
   * Returns the wall of the level of <code>room</code> that runs along the point of one of its sides, or <code>null</code>.
   */
  private Wall getWallAlong(Room room, double x, double y) {
    Wall best = null;
    double bestDistance = Double.MAX_VALUE;
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() == room.getLevel()) {
        double distance = java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(), x, y);
        if (distance <= wall.getThickness() / 2 + 5 && distance < bestDistance) {
          bestDistance = distance;
          best = wall;
        }
      }
    }
    return best;
  }

  /**
   * Returns <code>true</code> if most of a wall goes through the top of a roof, or rises above its eaves beside it.
   */
  private boolean isTallerWall(Wall wall, AssistantRoofModel roof, float roofElevation) {
    float elevation = wall.getLevel() != null ? wall.getLevel().getElevation() : 0;
    float height = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
    float heightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : height;
    double roofTop = roof.getGeometry().getMaxHeight() + roofElevation;
    int taller = 0;
    for (int i = 1; i < 10; i++) {
      double t = i / 10.;
      double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * t;
      double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * t;
      double wallTop = elevation + height + (heightAtEnd - height) * t;
      double top = roof.getGeometry().getHeight(x, y, false) + roofElevation;
      if (elevation < roofTop
          && (Double.isNaN(top) ? wallTop > roofElevation + roof.getEaveHeight() + 30 : wallTop > top + 10)) {
        taller++;
      }
    }
    return taller >= 5;
  }

  /**
   * Changes the gutters, the downspouts and the fascia of a roof, whose shape doesn't change.
   */
  @SuppressWarnings("unchecked")
  private void setGutters(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    String action = command.getAction();
    // A roof of auto_roof is made a roof with edges first, with the same eaves
    HomePieceOfFurniture autoRoof = null;
    try {
      autoRoof = getRoof(command, action, true);
    } catch (IOException ex) {
      // Told below
    }
    if (autoRoof != null && HomeRoofs.isAutoRoof(autoRoof)) {
      Map<String, Object> parameters = new LinkedHashMap<String, Object>();
      parameters.put("action", "convert_roof");
      parameters.put("roof", this.executor.getId(autoRoof));
      String id = this.executor.getId(autoRoof);
      convertRoof(new AssistantCommand("convert_roof", parameters), tally, notes);
      notes.add(id + " was a roof built by auto_roof, which has no edges to hang gutters on: " + action
          + " converted it first, as convert_roof does, with the same eaves");
      if (command.getString("roof") == null && command.getString("id") == null) {
        Map<String, Object> named = new LinkedHashMap<String, Object>(command.getParameters());
        named.put("roof", id);
        command = new AssistantCommand(action, named);
      }
    }
    HomePieceOfFurniture roofPiece = getRoof(command, action);
    this.executor.warnUnknownKeys(command, java.util.Arrays.asList("action", "roof", "id", "gutters", "downspouts",
        "gutter_color", "fascia", "fascia_color", "edges", "edge"));
    Map<String, Object> oldSpec = getRoofSpec(roofPiece);
    Map<String, Object> spec = new LinkedHashMap<String, Object>(oldSpec);
    int changes = 0;
    for (String parameter : new String [] {"gutters", "gutter_color", "fascia", "fascia_color"}) {
      if (command.getParameters().get(parameter) != null) {
        spec.put(parameter, command.getParameters().get(parameter));
        changes++;
      }
    }
    if (command.getParameters().get("downspouts") != null) {
      spec.put("downspouts", cleanDownspouts(action, command.getParameters().get("downspouts"), notes));
      changes++;
    }
    List<Object> edgeChanges = new ArrayList<Object>();
    for (String key : new String [] {"edge", "edges"}) {
      if (command.getParameters().get(key) instanceof Map) {
        edgeChanges.add(command.getParameters().get(key));
      } else if (command.getParameters().get(key) instanceof List) {
        edgeChanges.addAll((List<?>)command.getParameters().get(key));
      }
    }
    if (!edgeChanges.isEmpty()) {
      changes += changeEdges(action, spec, edgeChanges, java.util.Arrays.asList("gutter", "gutter_spans", "fascia"), notes);
    }
    if (changes == 0) {
      throw new IOException("give what changes: \"gutters\":true|false for the whole roof, "
          + "\"edges\":[{\"index\":N,\"gutter\":true|false,\"gutter_spans\":[[from,to],...],\"fascia\":true|false}] "
          + "for some edges, \"downspouts\":true|false or [{\"edge\":N,\"at\":N}], \"gutter_color\", \"fascia_color\"");
    }
    AssistantRoofModel roof = rebuildRoof(roofPiece, oldSpec, spec, -1, tally, notes);
    notes.add("Changed the gutters of the roof " + this.executor.getId(roofPiece) + ", whose shape didn't change: "
        + describeGutters(spec, roof)
        + (roof.getDownspoutsOnRoofs() > 0
            ? "; " + roof.getDownspoutsOnRoofs() + (roof.getDownspoutsOnRoofs() == 1 ? " downspout ends" : " downspouts end")
                + " on the roof under it (\"to\":\"ground\" in a downspout runs it down to the ground)"
            : ""));
  }

  /**
   * Returns the gutters and the downspouts of a roof.
   */
  private String describeGutters(Map<String, Object> spec, AssistantRoofModel roof) {
    boolean gutters = Boolean.TRUE.equals(spec.get("gutters")) || "true".equalsIgnoreCase(String.valueOf(spec.get("gutters")));
    StringBuilder with = new StringBuilder();
    StringBuilder without = new StringBuilder();
    for (int i = 0; i < roof.getEdgeCount(); i++) {
      if (!roof.isEdgeSloped(i) || roof.isEdgeClipped(i)) {
        continue;
      }
      double [][] spans = roof.getEdgeGutterSpans(i);
      boolean gutter = roof.getEdgeGutter(i) != null ? roof.getEdgeGutter(i).booleanValue() : gutters || spans != null;
      StringBuilder list = gutter ? with : without;
      list.append(list.length() > 0 ? ", " : "").append(i + 1);
      if (gutter && spans != null) {
        list.append(" (");
        for (int j = 0; j < spans.length; j++) {
          list.append(j > 0 ? ", " : "").append(format(spans [j][0])).append(" to ").append(format(spans [j][1]));
        }
        list.append(" cm)");
      }
    }
    Object downspouts = spec.get("downspouts");
    return (with.length() > 0 ? "gutters along the edges " + with : "no gutter")
        + (without.length() > 0 && with.length() > 0 ? ", none along the edges " + without : "")
        + (with.length() == 0 ? ""
            : downspouts instanceof List ? "; " + ((List<?>)downspouts).size() + " downspouts where the description puts them"
            : Boolean.FALSE.equals(downspouts) || "false".equalsIgnoreCase(String.valueOf(downspouts)) ? "; no downspout"
            : "; a downspout at the start of each gutter longer than 1 m");
  }

  /**
   * Changes some edges of the description of a roof, each one given with its <code>index</code>.
   * @param changedKeys the keys that may change, or <code>null</code> for all the ones of an edge
   * @return the count of edges changed
   */
  @SuppressWarnings("unchecked")
  private int changeEdges(String action, Map<String, Object> spec, List<Object> edgeChanges, List<String> changedKeys,
                          List<String> notes) throws IOException {
    // The edges as they are, by their number
    AssistantRoofModel current = AssistantRoofModel.create(spec);
    List<?> oldEdges = spec.get("edges") instanceof List ? (List<?>)spec.get("edges") : null;
    List<Object> edges = new ArrayList<Object>();
    for (int i = 0; i < current.getEdgeCount(); i++) {
      Map<String, Object> edge = new LinkedHashMap<String, Object>();
      if (oldEdges != null && oldEdges.size() == current.getEdgeCount() && oldEdges.get(i) instanceof Map) {
        // With its gutter and its fascia
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)oldEdges.get(i)).entrySet()) {
          if (EDGE_KEYS.contains(String.valueOf(entry.getKey()))) {
            edge.put(String.valueOf(entry.getKey()), entry.getValue());
          }
        }
      }
      edge.put("type", current.getEdgeTypeName(i));
      if ("clip".equals(current.getEdgeTypeName(i))) {
        // The shape the roof keeps at an edge where it's clipped
        edge.put("clip_of", current.getEdgeShapeName(i));
      } else {
        edge.remove("clip_of");
      }
      edge.put("pitch", Double.valueOf(current.getEdgePitch(i)));
      edge.put("overhang", Double.valueOf(current.getEdgeOverhang(i)));
      if (Math.abs(current.getEdgeEaveHeight(i) - current.getEaveHeight()) > 0.01) {
        edge.put("eave_height", Double.valueOf(current.getEdgeEaveHeight(i)));
      } else {
        edge.remove("eave_height");
      }
      edges.add(edge);
    }
    int changes = 0;
    for (Object edgeChange : edgeChanges) {
      if (edgeChange instanceof Map && ((Map<?, ?>)edgeChange).get("index") instanceof Number) {
        int index = ((Number)((Map<?, ?>)edgeChange).get("index")).intValue() - 1;
        if (index < 0 || index >= edges.size()) {
          throw new IOException("the edges of this roof are numbered from 1 to " + edges.size()
              + " (the edge 1 goes from its first point to the second one)");
        }
        Map<String, Object> change = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)edgeChange).entrySet()) {
          change.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        dropUnknownKeys(action, "the edge " + (index + 1), change,
            changedKeys != null ? changedKeys : EDGE_KEYS, Collections.singletonList("index"), notes);
        change.remove("index");
        if (change.isEmpty()) {
          continue;
        }
        Map<String, Object> edge = (Map<String, Object>)edges.get(index);
        String oldType = String.valueOf(edge.get("type"));
        edge.putAll(change);
        if (change.get("type") != null) {
          String type = String.valueOf(change.get("type")).trim().toLowerCase(Locale.ENGLISH);
          if (!AssistantRoofModel.isClip(type)) {
            edge.remove("clip_of");
          } else if (change.get("clip_of") == null && !"clip".equals(oldType)) {
            // Clipped, the roof keeps the shape it had at that edge: under a slope, or against a gable
            edge.put("clip_of", "abut".equals(oldType) ? "gable" : current.getEdgeShapeName(index));
          }
        }
        if (change.get("type") != null && change.get("overhang") == null) {
          String type = String.valueOf(change.get("type")).trim().toLowerCase(Locale.ENGLISH);
          if ("abut".equals(type) || AssistantRoofModel.isClip(type)) {
            edge.put("overhang", Double.valueOf(0));
          } else if ("abut".equals(oldType) || "clip".equals(oldType)) {
            // The overhang of the roof again
            edge.remove("overhang");
          }
        }
        if (Boolean.FALSE.equals(change.get("gutter_spans")) || change.containsKey("gutter_spans") && change.get("gutter_spans") == null) {
          edge.remove("gutter_spans");
        }
        if (Boolean.FALSE.equals(change.get("eave_spans")) || change.containsKey("eave_spans") && change.get("eave_spans") == null) {
          edge.remove("eave_spans");
        } else if (change.containsKey("eave_spans") && !(change.get("eave_spans") instanceof List)) {
          throw new IOException("the \"eave_spans\" of the edge " + (index + 1) + " are [[from,to,height],...]: the distances in cm from "
              + "the start of the edge and the height of the top of the wall between them, above the floor of the level of the roof; "
              + "false gives the whole edge one eave height again");
        }
        if (change.containsKey("eave_height") && !(change.get("eave_height") instanceof Number)) {
          if (change.get("eave_height") != null && !Boolean.FALSE.equals(change.get("eave_height"))) {
            throw new IOException("the \"eave_height\" of the edge " + (index + 1) + " is the height in cm of the top of the wall under it, "
                + "above the floor of the level of the roof, as the \"eave_height\" of the roof (" + format(current.getEaveHeight())
                + " cm); false gives the edge the one of the roof again");
          }
          // The eave of the roof again
          edge.remove("eave_height");
        }
        changes++;
      } else {
        throw new IOException("\"edge\" must give the \"index\" of the edge to change, from 1");
      }
    }
    spec.put("edges", edges);
    return changes;
  }

  private void addRoof(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Level level = getLevel(command, "add_roof", notes);
    Map<String, Object> spec = new LinkedHashMap<String, Object>();
    for (String parameter : ROOF_PARAMETERS) {
      if (command.getParameters().get(parameter) != null) {
        spec.put(parameter, command.getParameters().get(parameter));
      }
    }
    if (!(spec.get("eave_height") instanceof Number)) {
      // On top of the walls of the level
      float wallTop = 0;
      for (Wall wall : this.home.getWalls()) {
        if (wall.getLevel() == level) {
          wallTop = Math.max(wallTop, wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight());
        }
      }
      spec.put("eave_height", Double.valueOf(wallTop > 0 ? wallTop : level != null ? level.getHeight() : this.home.getWallHeight()));
    }
    List<String> commandKeys = new ArrayList<String>(java.util.Arrays.asList(ROOF_PARAMETERS));
    commandKeys.addAll(java.util.Arrays.asList("action", "level", "name"));
    this.executor.warnUnknownKeys(command, commandKeys);
    if (spec.get("edges") instanceof List) {
      spec.put("edges", cleanEdges("add_roof", spec.get("edges"), notes));
    }
    if (spec.get("downspouts") != null) {
      spec.put("downspouts", cleanDownspouts("add_roof", spec.get("downspouts"), notes));
    }
    if (spec.get("dormers") instanceof List) {
      List<Object> dormers = new ArrayList<Object>();
      for (Object dormer : (List<?>)spec.get("dormers")) {
        if (dormer instanceof Map) {
          dormers.add(resolveDormer((Map<?, ?>)dormer, notes));
        }
      }
      spec.put("dormers", dormers);
    }
    String clipped = spec.get("clip") != null || spec.get("clip_to_walls") != null || spec.get("clip_to_rooms") != null
        ? resolveClip(spec, level, notes) : null;
    AssistantRoofModel roof = AssistantRoofModel.create(spec);
    keepDormerPlaces(spec, roof);
    AssistantGeneratedModel model = roof.build(spec, getTextureFinder(), getGroundHeight(level), getGround(level, null));
    String name = command.getString("name") != null && command.getString("name").trim().length() > 0
        ? command.getString("name").trim() : "Roof";
    HomePieceOfFurniture piece = createPiece(name, model, level, true, "roof");
    piece.setProperty(ROOF_SPEC_PROPERTY, toJson(spec));
    piece.setProperty(ROOF_BUILD_PROPERTY, ROOF_BUILD);
    piece.setProperty(HomeItemTags.TAGS_PROPERTY, "roof");
    add(piece);
    tally [0]++;
    int windows = syncDormerWindows(piece, null, roof, level, -1, tally);
    boolean allLevelsShown = this.home.getEnvironment().isAllLevelsVisible();
    if (!allLevelsShown && this.home.getLevels().size() > 1) {
      this.home.getEnvironment().setAllLevelsVisible(true);
    }
    notes.add("Added the roof " + this.executor.getId(piece) + " \"" + name + "\": " + describe(roof, piece, level)
        + (windows > 0 ? ", with " + windows + (windows == 1 ? " dormer window" : " dormer windows") : "")
        + (clipped != null ? "; " + clipped : "")
        + (allLevelsShown || this.home.getLevels().size() < 2 ? "" : "; the 3D view now displays all levels so the roof shows")
        + ". The plans of the levels above show it as a dashed outline. Hide the ceiling of the rooms under its slopes "
        + "with modify_room if they are open to it, and close the walls under its gables with "
        + "{\"action\":\"fit_walls_to_roof\",\"roof\":\"" + this.executor.getId(piece) + "\"}");
    for (String note : roof.getNotes()) {
      notes.add("Roof: " + note);
    }
  }

  private String describe(AssistantRoofModel roof, HomePieceOfFurniture piece, Level level) {
    int hips = 0;
    int gables = 0;
    for (int i = 0; i < roof.getEdgeCount(); i++) {
      if (roof.isEdgeSloped(i)) {
        hips++;
      } else {
        gables++;
      }
    }
    int parts = roof.getGeometry().getParts().size() - roof.getDormerCount();
    return hips + (hips == 1 ? " eave" : " eaves") + " and " + gables + (gables == 1 ? " gable or vertical end" : " gables or vertical ends")
        + (parts > 1 ? ", in " + parts + " parts that meet" : "") + ", eaves at " + format(roof.getEaveHeight())
        + " cm" + describeEaveHeights(roof) + " and top at " + format(roof.getGeometry().getMaxHeight()) + " cm above the floor"
        + (level != null ? " of the level \"" + level.getName() + "\"" : "") + ", "
        + format(piece.getWidth()) + " x " + format(piece.getDepth()) + " cm with its overhangs"
        + (roof.getDormerCount() > 0 ? ", " + roof.getDormerCount() + (roof.getDormerCount() == 1 ? " dormer" : " dormers") : "");
  }

  /**
   * Returns the edges of a roof whose eave isn't at the height of the others, or an empty text.
   */
  private static String describeEaveHeights(AssistantRoofModel roof) {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < roof.getEdgeCount(); i++) {
      if (Math.abs(roof.getEdgeEaveHeight(i) - roof.getEaveHeight()) > 0.01) {
        text.append(text.length() == 0 ? " (the edge " : ", the edge ").append(i + 1).append(" at ").append(format(roof.getEdgeEaveHeight(i)));
      }
      if (roof.getEdgeEaveSpans(i) != null) {
        for (double [] span : roof.getEdgeEaveSpans(i)) {
          text.append(text.length() == 0 ? " (the edge " : ", the edge ").append(i + 1).append(" at ").append(format(span [2]))
              .append(" from ").append(format(span [0])).append(" to ").append(format(span [1]));
        }
      }
    }
    return text.length() > 0 ? text + " cm)" : "";
  }

  /**
   * Returns the roofs under a roof of <code>level</code>, where its downspouts end.
   * @param roofPiece the piece of that roof, or <code>null</code> if it isn't in the home yet
   */
  private AssistantRoofModel.Ground getGround(final Level level, final HomePieceOfFurniture roofPiece) {
    final List<HomeRoofs.Roof> roofs = new ArrayList<HomeRoofs.Roof>();
    for (HomeRoofs.Roof roof : HomeRoofs.get(this.home)) {
      if (roof.piece != roofPiece) {
        roofs.add(roof);
      }
    }
    final float elevation = level != null ? level.getElevation() : 0;
    return new AssistantRoofModel.Ground() {
        public double getRoofHeight(double x, double y, double top) {
          double height = Double.NaN;
          for (HomeRoofs.Roof roof : roofs) {
            double roofHeight = roof.model.getGeometry().getHeight(x, y, true) + roof.elevation - elevation;
            if (roofHeight < top && !(roofHeight <= height)) {
              height = roofHeight;
            }
          }
          return height;
        }
      };
  }

  /**
   * Returns the height of the ground, measured from the floor of <code>level</code>.
   */
  private float getGroundHeight(Level level) {
    return level != null ? -level.getElevation() : 0;
  }

  /**
   * Returns a copy of the description of a dormer, with the size of its window.
   */
  private Map<String, Object> resolveDormer(Map<?, ?> dormer, List<String> notes) {
    Map<String, Object> resolved = new LinkedHashMap<String, Object>();
    for (Map.Entry<?, ?> entry : dormer.entrySet()) {
      resolved.put(String.valueOf(entry.getKey()), entry.getValue());
    }
    resolved.remove("action");
    resolved.remove("roof");
    resolved.remove("id");
    dropUnknownKeys("add_dormer", "the dormer", resolved, DORMER_KEYS, Collections.singletonList(DORMER_PLACE_KEY), notes);
    // Its windows: "window":"<name>" with an optional "windows":N for N of them side by side,
    // or "windows":[...] with a name or {"name","width","height","sill"} for each one
    List<Object> windows = new ArrayList<Object>();
    Object window = resolved.get("window");
    Object list = resolved.get("windows");
    if (list instanceof List) {
      for (Object item : (List<?>)list) {
        Map<?, ?> itemMap = item instanceof Map ? (Map<?, ?>)item : null;
        Object name = itemMap != null ? itemMap.get("name") : item;
        if (name == null) {
          name = window;
        }
        Map<String, Object> resolvedWindow = resolveWindow(name, notes);
        if (itemMap != null) {
          String remark = AssistantCommand.describeUnknownKeys("a window of the dormer", itemMap, DORMER_WINDOW_KEYS, null);
          if (remark != null) {
            notes.add("Warning: add_dormer " + remark);
          }
        }
        if (resolvedWindow != null) {
          if (itemMap != null) {
            for (String size : new String [] {"width", "height", "sill"}) {
              if (itemMap.get(size) instanceof Number) {
                resolvedWindow.put(size, itemMap.get(size));
              }
            }
          }
          windows.add(resolvedWindow);
        }
      }
    } else if (window instanceof String && ((String)window).trim().length() > 0) {
      int count = list instanceof Number ? Math.max(1, Math.min(6, ((Number)list).intValue())) : 1;
      Map<String, Object> resolvedWindow = resolveWindow(window, notes);
      for (int i = 0; i < count && resolvedWindow != null; i++) {
        Map<String, Object> copy = new LinkedHashMap<String, Object>(resolvedWindow);
        if (resolved.get("window_width") instanceof Number && resolved.get("window_height") instanceof Number) {
          copy.put("width", resolved.get("window_width"));
          copy.put("height", resolved.get("window_height"));
        }
        windows.add(copy);
      }
    }
    if (windows.isEmpty() && window == null
        && (list instanceof List && !((List<?>)list).isEmpty()
            || list instanceof Number && ((Number)list).intValue() > 0)) {
      notes.add("The dormer was built without window: name the window of the catalog with \"window\":\"<name>\" "
          + "beside \"windows\":N, or with \"name\" in each item of \"windows\" (use search_catalog)");
    }
    resolved.remove("window");
    resolved.remove("window_width");
    resolved.remove("window_height");
    if (windows.isEmpty()) {
      resolved.remove("windows");
    } else {
      resolved.put("windows", windows);
    }
    return resolved;
  }

  /**
   * Returns the name and the size of the catalog window of the given name, or <code>null</code>.
   */
  private Map<String, Object> resolveWindow(Object name, List<String> notes) {
    if (!(name instanceof String) || ((String)name).trim().length() == 0) {
      return null;
    }
    CatalogPieceOfFurniture catalogPiece = this.executor.findCatalogPiece((String)name, true);
    if (catalogPiece == null) {
      notes.add("No window of the catalog is named \"" + name + "\": the dormer was built without it (use search_catalog)");
      return null;
    }
    Map<String, Object> window = new LinkedHashMap<String, Object>();
    window.put("name", catalogPiece.getName());
    window.put("width", Double.valueOf(catalogPiece.getWidth()));
    window.put("height", Double.valueOf(catalogPiece.getHeight()));
    return window;
  }

  /**
   * Puts the windows of the dormers of a roof at their place. The windows the roof had before
   * are kept, moved with their dormer, and deleted if their dormer no longer exists; windows
   * added or copied by the user are left alone.
   * @param oldRoof       the roof before its change, or <code>null</code> for a new roof
   * @param removedDormer the index of the dormer removed from the description of the roof, or -1
   * @return the count of windows of the dormers
   */
  private int syncDormerWindows(HomePieceOfFurniture roofPiece, AssistantRoofModel oldRoof, AssistantRoofModel roof,
                                Level level, int removedDormer, int [] tally) {
    List<HomePieceOfFurniture> tagged = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (roofPiece.getId().equals(piece.getProperty(ROOF_WINDOW_PROPERTY))) {
        tagged.add(piece);
      }
    }
    // The windows may have been moved to the level of the room they light: their height is compared from the ground
    final float levelElevation = level != null ? level.getElevation() : 0;
    // The window that stands at each place of the roof as it was
    List<float []> oldSlots = oldRoof != null ? oldRoof.getWindows() : new ArrayList<float []>();
    final HomePieceOfFurniture [] oldPieces = new HomePieceOfFurniture [oldSlots.size()];
    for (int i = 0; i < oldSlots.size(); i++) {
      float [] slot = oldSlots.get(i);
      double bestDistance = 40;
      for (HomePieceOfFurniture piece : tagged) {
        double distance = Math.hypot(piece.getX() - slot [0], piece.getY() - slot [1]);
        boolean used = false;
        for (HomePieceOfFurniture oldPiece : oldPieces) {
          used |= oldPiece == piece;
        }
        float pieceElevation = piece.getElevation() + (piece.getLevel() != null ? piece.getLevel().getElevation() : 0);
        if (!used && distance < bestDistance && Math.abs(pieceElevation - levelElevation - slot [3]) < 80) {
          bestDistance = distance;
          oldPieces [i] = piece;
        }
      }
    }
    final List<float []> slots = roof.getWindows();
    final List<HomePieceOfFurniture> moved = new ArrayList<HomePieceOfFurniture>();
    final List<float []> movedSlots = new ArrayList<float []>();
    final List<boolean []> movedResized = new ArrayList<boolean []>();
    List<HomePieceOfFurniture> added = new ArrayList<HomePieceOfFurniture>();
    boolean [] reused = new boolean [oldSlots.size()];
    for (int i = 0; i < slots.size(); i++) {
      float [] slot = slots.get(i);
      HomePieceOfFurniture existing = null;
      for (int j = 0; j < oldSlots.size() && existing == null; j++) {
        float [] oldSlot = oldSlots.get(j);
        int oldDormer = (int)oldSlot [7];
        int dormer = removedDormer < 0 || oldDormer < removedDormer ? oldDormer
            : oldDormer == removedDormer ? -1 : oldDormer - 1;
        if (!reused [j] && oldPieces [j] != null && dormer == (int)slot [7] && (int)oldSlot [8] == (int)slot [8]) {
          existing = oldPieces [j];
          reused [j] = true;
          // A window the user resized keeps its size
          movedResized.add(new boolean [] {Math.abs(existing.getWidth() - oldSlot [4]) < 0.5f
              && Math.abs(existing.getHeight() - oldSlot [5]) < 0.5f});
        }
      }
      if (existing != null) {
        moved.add(existing);
        movedSlots.add(slot);
      } else if (roof.getWindowNames().get(i) != null && !isWindowAt(slot, levelElevation)) {
        CatalogPieceOfFurniture catalogPiece = this.executor.findCatalogPiece(roof.getWindowNames().get(i), true);
        if (catalogPiece != null) {
          HomePieceOfFurniture piece = this.homeController.getFurnitureController().createHomePieceOfFurniture(catalogPiece);
          piece.setX(slot [0]);
          piece.setY(slot [1]);
          piece.setAngle(slot [2]);
          piece.setElevation(slot [3]);
          if (piece.isResizable()) {
            piece.setWidth(slot [4]);
            piece.setHeight(slot [5]);
          }
          piece.setLevel(level);
          piece.setProperty(ROOF_WINDOW_PROPERTY, roofPiece.getId());
          piece.setProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY, "dormer");
          added.add(piece);
        }
      }
    }
    List<Selectable> deleted = new ArrayList<Selectable>();
    for (int j = 0; j < oldSlots.size(); j++) {
      if (!reused [j] && oldPieces [j] != null) {
        deleted.add(oldPieces [j]);
      }
    }
    this.executor.beginTurnUpdate();
    if (!moved.isEmpty()) {
      this.executor.postModification(new ArrayList<Selectable>(moved), new Runnable() {
          public void run() {
            for (int i = 0; i < moved.size(); i++) {
              HomePieceOfFurniture piece = moved.get(i);
              float [] slot = movedSlots.get(i);
              piece.setX(slot [0]);
              piece.setY(slot [1]);
              piece.setAngle(slot [2]);
              // On the level where it was put
              piece.setElevation(slot [3] + levelElevation - (piece.getLevel() != null ? piece.getLevel().getElevation() : 0));
              if (piece.isResizable() && movedResized.get(i) [0]) {
                piece.setWidth(slot [4]);
                piece.setHeight(slot [5]);
              }
            }
          }
        });
    }
    if (!deleted.isEmpty()) {
      this.homeController.getPlanController().deleteItems(deleted);
      tally [5] += deleted.size();
    }
    if (!added.isEmpty()) {
      Level selectedLevel = this.home.getSelectedLevel();
      if (level != null && level != selectedLevel) {
        this.home.setSelectedLevel(level);
      }
      this.homeController.getFurnitureController().addFurniture(added);
      if (this.home.getSelectedLevel() != selectedLevel && selectedLevel != null) {
        this.home.setSelectedLevel(selectedLevel);
      }
      tally [1] += added.size();
    }
    return moved.size() + added.size();
  }

  /**
   * Returns <code>true</code> if a door or a window already stands at the place of a window of a dormer,
   * on any level: one put there by hand isn't doubled.
   */
  private boolean isWindowAt(float [] slot, float levelElevation) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.isDoorOrWindow()
          && Math.hypot(piece.getX() - slot [0], piece.getY() - slot [1]) < 20
          && Math.abs(piece.getElevation() + (piece.getLevel() != null ? piece.getLevel().getElevation() : 0)
                 - levelElevation - slot [3]) < 40) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the description of a roof kept in its piece.
   */
  @SuppressWarnings("unchecked")
  private Map<String, Object> getRoofSpec(HomePieceOfFurniture roofPiece) throws IOException {
    // The one of a roof built by auto_roof is read from its model
    Map<String, Object> spec = HomeRoofs.getSpec(roofPiece);
    if (spec == null) {
      throw new IOException("the description of this roof can't be read");
    }
    return spec;
  }

  /**
   * Makes a roof built by <code>auto_roof</code> a roof as <code>add_roof</code> builds them, with the
   * same top, so <code>modify_roof</code>, <code>add_dormer</code> and <code>set_gutters</code> change it.
   */
  private void convertRoof(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, java.util.Arrays.asList("action", "roof", "id", "thickness", "color", "gable_walls", "keep"));
    HomePieceOfFurniture roofPiece = getRoof(command, "convert_roof", true);
    if (!HomeRoofs.isAutoRoof(roofPiece)) {
      notes.add("convert_roof left " + this.executor.getId(roofPiece) + " as it is: it's a roof built by add_roof already");
      return;
    }
    double thickness = command.getDouble("thickness", AssistantRoofModel.DEFAULT_THICKNESS);
    if (!(thickness >= 1 && thickness <= 100)) {
      thickness = AssistantRoofModel.DEFAULT_THICKNESS;
    }
    // The eaves and the underside stay where the base of the roof was, unless its top is the one to keep
    String keep = command.getString("keep") != null ? command.getString("keep").trim().toLowerCase(Locale.ENGLISH) : "eaves";
    if (!keep.matches("eaves?|underside|top")) {
      throw new IOException("\"keep\" is \"eaves\" (the eaves and the underside of the roof stay where its base was, and its "
          + "thickness is added above) or \"top\" (its top stays, and its eaves come down by its thickness)");
    }
    boolean keepTop = keep.equals("top");
    Map<String, Object> spec = HomeRoofs.getAutoRoofSpec(roofPiece, thickness, keepTop);
    if (spec == null) {
      throw new IOException("the shape of " + this.executor.getId(roofPiece) + " can't be read from its model");
    }
    boolean flat = AssistantRoofModel.create(spec).getGeometry().getMaxHeight() <= Math.max(thickness, 20) + 0.5;
    String color = command.getString("color");
    if (color == null || AssistantCommandExecutor.parseColor(color) == null) {
      Integer modelColor = getAutoRoofColor(roofPiece);
      color = modelColor != null ? String.format("#%06X", modelColor.intValue() & 0xFFFFFF) : null;
    }
    if (color != null) {
      spec.put("color", color);
    }
    spec.put("gutters", Boolean.FALSE);
    if (command.has("gable_walls")) {
      spec.put("gable_walls", Boolean.valueOf(command.getBoolean("gable_walls", true)));
    }
    AssistantRoofModel roof = AssistantRoofModel.create(spec);
    Level level = roofPiece.getLevel();
    AssistantGeneratedModel model = roof.build(spec, getTextureFinder(), getGroundHeight(level), getGround(level, roofPiece));
    float [] bounds = model.getBounds();
    Map<String, String> properties = new LinkedHashMap<String, String>();
    properties.put(ROOF_SPEC_PROPERTY, toJson(spec));
    properties.put(ROOF_BUILD_PROPERTY, ROOF_BUILD);
    properties.put(AssistantCommandExecutor.AUTO_ROOF_PROPERTY, null);
    properties.put(HomeItemTags.TAGS_PROPERTY, roofPiece.getProperty(HomeItemTags.TAGS_PROPERTY) != null
        ? roofPiece.getProperty(HomeItemTags.TAGS_PROPERTY) : "roof");
    float angle = roofPiece.getAngle();
    replaceModel(roofPiece, model, (bounds [0] + bounds [3]) / 2, (bounds [2] + bounds [5]) / 2, bounds [1], properties);
    if (angle != 0) {
      // Its points are the ones of the plan now
      roofPiece.setAngle(0);
    }
    tally [4]++;
    notes.add("Converted the roof " + this.executor.getId(roofPiece) + ": " + describe(roof, roofPiece, level)
        + (keepTop || flat
            ? ". Its top didn't move; it's " + format(thickness) + " cm thick now"
            : ". Its eaves and its underside start where its base was, at " + format(roof.getEaveHeight()) + " cm, and its top is "
                + format(thickness) + " cm higher than it was, the thickness it has now (\"keep\":\"top\" keeps its top and "
                + "lowers its eaves instead); it's")
        + " open under its slopes, without overhang "
        + "nor gutters (modify_roof and set_gutters add them)" + getFitAdvice(roofPiece, roof));
    for (String note : roof.getNotes()) {
      notes.add("Roof: " + note);
    }
  }

  /**
   * Replaces the pieces of furniture that make a roof, as the two halves of a gable taken in a catalog
   * and the panels that fill its ends, by a roof as <code>add_roof</code> builds them: over the walls
   * under these pieces, at the height of these walls, with the pitch measured from the pieces, gables
   * where their ridge ends, and its edges along taller walls stopped at these walls.
   */
  private void adoptRoof(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, java.util.Arrays.asList("action", "pieces", "ids", "points", "eave_height", "pitch",
        "overhang", "level", "name", "color", "gable_color", "ridge", "keep_pieces", "gable_walls", "thickness"));
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    Object ids = command.getParameters().get("pieces") != null ? command.getParameters().get("pieces") : command.getParameters().get("ids");
    for (Object id : toList(ids)) {
      Object item = HomeItemIds.find(this.home, String.valueOf(id));
      if (!(item instanceof HomePieceOfFurniture)) {
        throw new IOException("\"pieces\" lists the ids of the pieces of furniture that make the roof: no piece " + id);
      } else if (((HomePieceOfFurniture)item).getProperty(ROOF_SPEC_PROPERTY) != null) {
        throw new IOException(id + " is a roof built by add_roof already");
      } else if (HomeRoofs.isAutoRoof((HomePieceOfFurniture)item)) {
        throw new IOException(id + " is a roof built by auto_roof: convert_roof makes it a roof as add_roof builds them");
      }
      pieces.add((HomePieceOfFurniture)item);
    }
    if (pieces.isEmpty()) {
      throw new IOException("give the pieces that make the roof with \"pieces\":[\"F1\",\"F2\"]: the halves of the roof and the "
          + "panels that fill its gables");
    }
    // The halves of the roof, and the thin panels that close its ends
    List<HomePieceOfFurniture> slopes = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> infills = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : pieces) {
      double turn = Math.abs(Math.sin(2 * piece.getAngle()));
      if (turn > 0.05) {
        throw new IOException(this.executor.getId(piece) + " is turned by " + format(Math.round(Math.toDegrees(piece.getAngle())))
            + " degrees: adopt_roof reads pieces along the axes of the plan. Give the outline of the roof to add_roof instead");
      }
      if (Math.min(piece.getWidth(), piece.getDepth()) <= 15) {
        infills.add(piece);
      } else {
        slopes.add(piece);
      }
    }
    if (slopes.isEmpty()) {
      throw new IOException("none of these pieces is a part of a roof: they are panels less than 15 cm thick");
    }
    // What the slopes cover, with their overhangs
    float [] box = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
    float bottom = Float.MAX_VALUE;
    float top = -Float.MAX_VALUE;
    for (HomePieceOfFurniture piece : slopes) {
      for (float [] point : piece.getPoints()) {
        box [0] = Math.min(box [0], point [0]);
        box [1] = Math.min(box [1], point [1]);
        box [2] = Math.max(box [2], point [0]);
        box [3] = Math.max(box [3], point [1]);
      }
      bottom = Math.min(bottom, piece.getGroundElevation());
      top = Math.max(top, piece.getGroundElevation() + piece.getHeight());
    }
    // The ridge runs along the side that two halves share, or along the longer side of a single piece
    boolean ridgeAlongX;
    String ridge = command.getString("ridge");
    if ("x".equalsIgnoreCase(ridge) || "y".equalsIgnoreCase(ridge)) {
      ridgeAlongX = "x".equalsIgnoreCase(ridge);
    } else if (slopes.size() >= 2) {
      HomePieceOfFurniture first = slopes.get(0);
      HomePieceOfFurniture second = slopes.get(1);
      ridgeAlongX = Math.abs(first.getY() - second.getY()) > Math.abs(first.getX() - second.getX());
    } else {
      ridgeAlongX = box [2] - box [0] >= box [3] - box [1];
    }
    // The walls under the roof: the straight walls that start under its top and stand in what it covers
    List<Wall> wallsUnder = new ArrayList<Wall>();
    for (Wall wall : this.home.getWalls()) {
      Level wallLevel = wall.getLevel();
      float base = wallLevel != null ? wallLevel.getElevation() : 0;
      if ((wallLevel == null || wallLevel.isViewable()) && wall.getLength() >= 30 && base < bottom + 30
          && (wall.getArcExtent() == null || wall.getArcExtent().floatValue() == 0)) {
        float middleX = (wall.getXStart() + wall.getXEnd()) / 2;
        float middleY = (wall.getYStart() + wall.getYEnd()) / 2;
        if (middleX >= box [0] - 5 && middleX <= box [2] + 5 && middleY >= box [1] - 5 && middleY <= box [3] + 5) {
          wallsUnder.add(wall);
        }
      }
    }
    // The level of the roof: the highest one with walls under it
    Level level = null;
    if (command.getString("level") != null) {
      for (Level homeLevel : this.home.getLevels()) {
        if (homeLevel.getName() != null && homeLevel.getName().equalsIgnoreCase(command.getString("level").trim())
            || command.getString("level").trim().equalsIgnoreCase(HomeItemIds.getId(homeLevel))) {
          level = homeLevel;
        }
      }
      if (level == null) {
        throw new IOException("there is no level " + command.getString("level"));
      }
    } else {
      // The level of the walls that bear the roof: the ones whose top is where the pieces start
      Map<Level, Double> lengths = new LinkedHashMap<Level, Double>();
      for (int pass = 0; pass < 2 && lengths.isEmpty(); pass++) {
        for (Wall wall : wallsUnder) {
          float base = wall.getLevel() != null ? wall.getLevel().getElevation() : 0;
          float height = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
          if (wall.getLevel() != null && (pass == 1 || Math.abs(base + height - bottom) <= 80)) {
            Double length = lengths.get(wall.getLevel());
            lengths.put(wall.getLevel(), Double.valueOf((length != null ? length.doubleValue() : 0) + wall.getLength()));
          }
        }
      }
      for (Map.Entry<Level, Double> entry : lengths.entrySet()) {
        if (level == null || entry.getValue().doubleValue() > lengths.get(level).doubleValue()) {
          level = entry.getKey();
        }
      }
      if (level == null) {
        level = slopes.get(0).getLevel();
      }
    }
    float levelElevation = level != null ? level.getElevation() : 0;
    // Its outline: the outside of the walls of that level that run along the sides of what it covers
    double [] outline = null;
    List<float []> given = command.has("points") ? AssistantFurnitureBuilder.getPoints(command.getParameters(), "points", 2) : null;
    if (given != null && given.size() >= 2) {
      outline = new double [] {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
      for (float [] point : given) {
        outline [0] = Math.min(outline [0], point [0]);
        outline [1] = Math.min(outline [1], point [1]);
        outline [2] = Math.max(outline [2], point [0]);
        outline [3] = Math.max(outline [3], point [1]);
      }
    } else {
      double [] faces = {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
      for (Wall wall : wallsUnder) {
        if (wall.getLevel() != level) {
          continue;
        }
        boolean alongX = Math.abs(wall.getXEnd() - wall.getXStart()) >= Math.abs(wall.getYEnd() - wall.getYStart());
        float half = wall.getThickness() / 2;
        float middleX = (wall.getXStart() + wall.getXEnd()) / 2;
        float middleY = (wall.getYStart() + wall.getYEnd()) / 2;
        // A wall less than 80 cm from a side of the roof bears that side
        if (alongX) {
          if (middleY - box [1] < 80 && !(faces [1] <= middleY - half)) {
            faces [1] = middleY - half;
          }
          if (box [3] - middleY < 80 && !(faces [3] >= middleY + half)) {
            faces [3] = middleY + half;
          }
        } else {
          if (middleX - box [0] < 80 && !(faces [0] <= middleX - half)) {
            faces [0] = middleX - half;
          }
          if (box [2] - middleX < 80 && !(faces [2] >= middleX + half)) {
            faces [2] = middleX + half;
          }
        }
      }
      // A side without wall keeps the overhang of the side in front of it, or the one asked
      double defaultOverhang = command.getDouble("overhang", 25);
      outline = new double [4];
      for (int side = 0; side < 4; side++) {
        if (!Double.isNaN(faces [side])) {
          outline [side] = faces [side];
        } else {
          int opposite = (side + 2) % 4;
          double oppositeOverhang = Double.isNaN(faces [opposite]) ? defaultOverhang : Math.abs(faces [opposite] - box [opposite]);
          outline [side] = box [side] + (side < 2 ? 1 : -1) * Math.min(80, oppositeOverhang);
        }
      }
    }
    if (outline [2] - outline [0] < 50 || outline [3] - outline [1] < 50) {
      throw new IOException("the walls under these pieces give no outline to the roof: give it with \"points\"");
    }
    // The overhang of its eaves: how far the pieces go beyond the walls
    double span = ridgeAlongX ? outline [3] - outline [1] : outline [2] - outline [0];
    double eaveOverhang = Math.max(0, Math.min(100, ridgeAlongX
        ? ((outline [1] - box [1]) + (box [3] - outline [3])) / 2 : ((outline [0] - box [0]) + (box [2] - outline [2])) / 2));
    double gableOverhang = Math.max(0, Math.min(100, ridgeAlongX
        ? ((outline [0] - box [0]) + (box [2] - outline [2])) / 2 : ((outline [1] - box [1]) + (box [3] - outline [3])) / 2));
    if (command.has("overhang")) {
      eaveOverhang = Math.max(0, Math.min(300, command.getDouble("overhang", eaveOverhang)));
    }
    // Its pitch: the height of the tallest piece over what it covers across the ridge
    double pitch = command.getDouble("pitch", Double.NaN);
    if (!(pitch >= 1 && pitch <= 80)) {
      HomePieceOfFurniture tallest = slopes.get(0);
      for (HomePieceOfFurniture piece : slopes) {
        if (piece.getHeight() > tallest.getHeight()) {
          tallest = piece;
        }
      }
      float [] tallestBox = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
      for (float [] point : tallest.getPoints()) {
        tallestBox [0] = Math.min(tallestBox [0], point [0]);
        tallestBox [1] = Math.min(tallestBox [1], point [1]);
        tallestBox [2] = Math.max(tallestBox [2], point [0]);
        tallestBox [3] = Math.max(tallestBox [3], point [1]);
      }
      double run = ridgeAlongX ? tallestBox [3] - tallestBox [1] : tallestBox [2] - tallestBox [0];
      if (slopes.size() == 1) {
        // A single piece with both slopes
        run /= 2;
      }
      pitch = Math.max(5, Math.min(70, Math.round(Math.toDegrees(Math.atan2(tallest.getHeight(), Math.max(1, run))))));
    }
    // Its eaves: at the top of the walls that bear it, or where the pieces are at the walls
    double eaveHeight = command.getDouble("eave_height", Double.NaN);
    if (Double.isNaN(eaveHeight)) {
      List<Float> heights = new ArrayList<Float>();
      for (Wall wall : wallsUnder) {
        if (wall.getLevel() == level) {
          float height = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
          if (levelElevation + height <= top - 20) {
            heights.add(height);
          }
        }
      }
      if (!heights.isEmpty()) {
        Collections.sort(heights);
        eaveHeight = heights.get(0);
      } else {
        eaveHeight = bottom - levelElevation + eaveOverhang * Math.tan(Math.toRadians(pitch));
      }
    }
    // The edges: north, east, south, west. Gables where the ridge ends; along a taller wall, the roof stops at it
    List<Object> edges = new ArrayList<Object>();
    double [][] corners = {{outline [0], outline [1]}, {outline [2], outline [1]}, {outline [2], outline [3]}, {outline [0], outline [3]}};
    List<String> clippedEdges = new ArrayList<String>();
    List<Object> clipWalls = new ArrayList<Object>();
    for (int edge = 0; edge < 4; edge++) {
      double [] start = corners [edge];
      double [] end = corners [(edge + 1) % 4];
      boolean gable = (edge % 2 == 0) != ridgeAlongX;
      double edgeLength = Math.hypot(end [0] - start [0], end [1] - start [1]);
      // The length of that edge along which a wall rises above the eaves
      double tall = 0;
      List<Object> tallWalls = new ArrayList<Object>();
      for (Wall wall : this.home.getWalls()) {
        Level wallLevel = wall.getLevel();
        if (wallLevel != null && !wallLevel.isViewable() || wall.getLength() < 20
            || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0) {
          continue;
        }
        float base = wallLevel != null ? wallLevel.getElevation() : 0;
        float height = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
        if (base + height < levelElevation + eaveHeight + 50 || base > levelElevation + eaveHeight + 20) {
          continue;
        }
        double distance = Math.max(
            java.awt.geom.Line2D.ptLineDist(start [0], start [1], end [0], end [1], wall.getXStart(), wall.getYStart()),
            java.awt.geom.Line2D.ptLineDist(start [0], start [1], end [0], end [1], wall.getXEnd(), wall.getYEnd()));
        if (distance <= wall.getThickness() + 15) {
          double ux = (end [0] - start [0]) / edgeLength;
          double uy = (end [1] - start [1]) / edgeLength;
          double t1 = (wall.getXStart() - start [0]) * ux + (wall.getYStart() - start [1]) * uy;
          double t2 = (wall.getXEnd() - start [0]) * ux + (wall.getYEnd() - start [1]) * uy;
          double covered = Math.max(0, Math.min(edgeLength, Math.max(t1, t2)) - Math.max(0, Math.min(t1, t2)));
          tall += covered;
          if (covered >= 20) {
            tallWalls.add(this.executor.getId(wall));
          }
        }
      }
      Map<String, Object> edgeSpec = new LinkedHashMap<String, Object>();
      if (tall >= 0.9 * edgeLength) {
        edgeSpec.put("type", "clip");
        edgeSpec.put("clip_of", gable ? "gable" : "hip");
        clippedEdges.add(String.valueOf(edge + 1));
      } else {
        // A taller wall along a part of the edge cuts what is behind it
        clipWalls.addAll(tallWalls);
        edgeSpec.put("type", gable ? "gable" : "hip");
        edgeSpec.put("overhang", Double.valueOf(Math.round(gable ? gableOverhang : eaveOverhang)));
      }
      edges.add(edgeSpec);
    }
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    parameters.put("action", "add_roof");
    String name = command.getString("name");
    if (name == null) {
      name = slopes.get(0).getName() != null && slopes.get(0).getName().toLowerCase(Locale.ENGLISH).contains("roof")
          ? slopes.get(0).getName() : "Roof";
    }
    parameters.put("name", name);
    List<Object> points = new ArrayList<Object>();
    for (double [] corner : corners) {
      points.add(java.util.Arrays.asList(Double.valueOf(Math.round(corner [0] * 10) / 10.), Double.valueOf(Math.round(corner [1] * 10) / 10.)));
    }
    parameters.put("points", points);
    parameters.put("eave_height", Double.valueOf(Math.round(eaveHeight * 10) / 10.));
    parameters.put("pitch", Double.valueOf(pitch));
    parameters.put("overhang", Double.valueOf(Math.round(eaveOverhang)));
    parameters.put("edges", edges);
    if (!clipWalls.isEmpty()) {
      parameters.put("clip_to_walls", clipWalls);
    }
    if (level != null) {
      parameters.put("level", level.getName());
    }
    // The colors of the pieces
    String color = command.getString("color");
    if (color == null && slopes.get(0).getColor() != null) {
      color = String.format("#%06X", slopes.get(0).getColor().intValue() & 0xFFFFFF);
    }
    if (color != null) {
      parameters.put("color", color);
    }
    String gableColor = command.getString("gable_color");
    if (gableColor == null && !infills.isEmpty() && infills.get(0).getColor() != null) {
      gableColor = String.format("#%06X", infills.get(0).getColor().intValue() & 0xFFFFFF);
    }
    if (gableColor != null) {
      parameters.put("gable_color", gableColor);
    }
    if (command.has("gable_walls")) {
      parameters.put("gable_walls", Boolean.valueOf(command.getBoolean("gable_walls", true)));
    }
    if (command.has("thickness")) {
      parameters.put("thickness", Double.valueOf(command.getDouble("thickness", AssistantRoofModel.DEFAULT_THICKNESS)));
    }
    int roofCount = HomeRoofs.get(this.home).size();
    List<String> roofNotes = new ArrayList<String>();
    this.executor.applySubCommand(new AssistantCommand("add_roof", parameters), tally, roofNotes);
    if (HomeRoofs.get(this.home).size() == roofCount) {
      notes.addAll(roofNotes);
      throw new IOException("the roof couldn't be built from these pieces (see above): they were left as they are");
    }
    StringBuilder pieceIds = new StringBuilder();
    List<Object> deleted = new ArrayList<Object>();
    for (HomePieceOfFurniture piece : pieces) {
      pieceIds.append(pieceIds.length() > 0 ? ", " : "").append(this.executor.getId(piece));
      deleted.add(this.executor.getId(piece));
    }
    notes.add("adopt_roof read from " + pieceIds + ": a ridge along " + (ridgeAlongX ? "x" : "y") + ", a pitch of " + format(pitch)
        + " degrees, eaves " + format(Math.round(eaveHeight * 10) / 10.) + " cm above the floor"
        + (level != null ? " of " + level.getName() : "") + ", the outline of the walls from (" + format(Math.round(outline [0] * 10) / 10.)
        + ", " + format(Math.round(outline [1] * 10) / 10.) + ") to (" + format(Math.round(outline [2] * 10) / 10.) + ", "
        + format(Math.round(outline [3] * 10) / 10.) + "), overhangs of " + format(Math.round(eaveOverhang)) + " cm at the eaves and "
        + format(Math.round(gableOverhang)) + " cm at the gables"
        + (clippedEdges.isEmpty() ? "" : ", and the edges " + clippedEdges + " along taller walls, where the roof stops (north is the edge 1, "
            + "then east, south and west)")
        + (clipWalls.isEmpty() ? "" : ", cut at the taller walls " + clipWalls + " that run along a part of an edge")
        + ". \"points\", \"pitch\", \"eave_height\", \"overhang\" and \"ridge\":\"x|y\" give other values");
    notes.addAll(roofNotes);
    if (!command.getBoolean("keep_pieces", false)) {
      Map<String, Object> deleteParameters = new LinkedHashMap<String, Object>();
      deleteParameters.put("action", "delete");
      deleteParameters.put("ids", deleted);
      this.executor.applySubCommand(new AssistantCommand("delete", deleteParameters), tally, notes);
      notes.add("The pieces " + pieceIds + " were deleted: the roof replaces them (undo brings them back)");
    }
  }

  /**
   * Returns the color of the model of a roof built by <code>auto_roof</code>, or <code>null</code>.
   */
  private static Integer getAutoRoofColor(HomePieceOfFurniture roofPiece) {
    if (roofPiece.getColor() != null) {
      return roofPiece.getColor();
    }
    if (roofPiece.getModel() instanceof com.eteks.sweethome3d.tools.URLContent) {
      String url = ((com.eteks.sweethome3d.tools.URLContent)roofPiece.getModel()).getURL().toString();
      if (url.endsWith(".obj")) {
        try {
          java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(
              new java.net.URL(url.substring(0, url.length() - 4) + ".mtl").openStream(), "ISO-8859-1"));
          try {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
              if (line.startsWith("Kd ")) {
                String [] values = line.trim().split("\\s+");
                return Integer.valueOf(Math.round(Float.parseFloat(values [1]) * 255) << 16
                    | Math.round(Float.parseFloat(values [2]) * 255) << 8 | Math.round(Float.parseFloat(values [3]) * 255));
              }
            }
          } finally {
            reader.close();
          }
        } catch (IOException ex) {
          // The default color
        } catch (RuntimeException ex) {
          // The default color
        }
      }
    }
    return null;
  }

  /**
   * Builds a roof again from a new description, in an undoable way, and returns its shape.
   */
  private AssistantRoofModel rebuildRoof(HomePieceOfFurniture roofPiece, Map<String, Object> oldSpec,
                                         Map<String, Object> spec, int removedDormer,
                                         int [] tally, List<String> notes) throws IOException {
    AssistantRoofModel oldRoof = AssistantRoofModel.create(oldSpec);
    AssistantRoofModel roof = AssistantRoofModel.create(spec);
    keepDormerPlaces(spec, roof);
    Level level = roofPiece.getLevel();
    AssistantGeneratedModel model = roof.build(spec, getTextureFinder(), getGroundHeight(level), getGround(level, roofPiece));
    float [] bounds = model.getBounds();
    Map<String, String> properties = new LinkedHashMap<String, String>();
    properties.put(ROOF_SPEC_PROPERTY, toJson(spec));
    properties.put(ROOF_BUILD_PROPERTY, ROOF_BUILD);
    replaceModel(roofPiece, model, (bounds [0] + bounds [3]) / 2, (bounds [2] + bounds [5]) / 2, bounds [1], properties);
    tally [4]++;
    syncDormerWindows(roofPiece, oldRoof, roof, level, removedDormer, tally);
    for (String note : roof.getNotes()) {
      notes.add("Roof: " + note);
    }
    // An edge that had its own eave height and has the one of the roof now is told: a room under it gets an other ceiling
    List<String> dropped = new ArrayList<String>();
    for (int i = 0; i < oldRoof.getEdgeCount(); i++) {
      if (Math.abs(oldRoof.getEdgeEaveHeight(i) - oldRoof.getEaveHeight()) > 0.01
          && (roof.getEdgeCount() != oldRoof.getEdgeCount() || Math.abs(roof.getEdgeEaveHeight(i) - roof.getEaveHeight()) <= 0.01)) {
        dropped.add("the edge " + (i + 1) + " (it was at " + format(oldRoof.getEdgeEaveHeight(i)) + " cm)");
      } else if (oldRoof.getEdgeEaveSpans(i) != null
          && (roof.getEdgeCount() != oldRoof.getEdgeCount() || roof.getEdgeEaveSpans(i) == null)) {
        dropped.add("the edge " + (i + 1) + " (it had " + oldRoof.getEdgeEaveSpans(i).length + " eave span"
            + (oldRoof.getEdgeEaveSpans(i).length > 1 ? "s" : "") + ")");
      }
    }
    if (!dropped.isEmpty()) {
      StringBuilder edges = new StringBuilder();
      for (String edge : dropped) {
        edges.append(edges.length() > 0 ? ", " : "").append(edge);
      }
      notes.add("Roof: " + edges + (dropped.size() == 1 ? " has no eave height of its own any more" : " have no eave height of their own any more")
          + " in the roof " + this.executor.getId(roofPiece) + ", whose eaves are all at " + format(roof.getEaveHeight())
          + " cm now: {\"action\":\"modify_roof\",\"roof\":\"" + this.executor.getId(roofPiece)
          + "\",\"edge\":{\"index\":N,\"eave_height\":H}} gives one back, and fit_walls_to_roof fits the walls again");
    }
    return roof;
  }

  private String describeDormers(AssistantRoofModel roof) {
    if (roof.getDormerDescriptions().isEmpty()) {
      return "it has no dormer";
    }
    StringBuilder text = new StringBuilder("its dormers: ");
    for (String description : roof.getDormerDescriptions()) {
      text.append(text.charAt(text.length() - 2) == ':' ? "" : "; ").append(description);
    }
    return text.toString();
  }

  /**
   * Returns the description of the edges and of the dormers of a roof, for <code>describe_item</code>,
   * or <code>null</code> if <code>piece</code> isn't a roof built by <code>add_roof</code>.
   */
  String describeRoof(HomePieceOfFurniture piece) {
    if (piece.getProperty(ROOF_SPEC_PROPERTY) == null) {
      return null;
    }
    try {
      AssistantRoofModel roof = AssistantRoofModel.create(getRoofSpec(piece));
      StringBuilder text = new StringBuilder("roof with eaves at " + format(roof.getEaveHeight()) + " cm, edges: ");
      for (int i = 0; i < roof.getEdgeCount(); i++) {
        text.append(i > 0 ? ", " : "").append(i + 1).append(' ').append(roof.getEdgeTypeName(i));
        if ("clip".equals(roof.getEdgeTypeName(i))) {
          // The shape the roof keeps there
          text.append(" of a ").append(roof.getEdgeShapeName(i));
        }
        if (roof.isEdgeSloped(i)) {
          text.append(' ').append(format(roof.getEdgePitch(i))).append(" deg");
        }
        if (Math.abs(roof.getEdgeEaveHeight(i) - roof.getEaveHeight()) > 0.01) {
          text.append(" eave at ").append(format(roof.getEdgeEaveHeight(i))).append(" cm");
        }
        if (roof.getEdgeEaveSpans(i) != null) {
          for (double [] span : roof.getEdgeEaveSpans(i)) {
            text.append(" eave at ").append(format(span [2])).append(" cm from ").append(format(span [0]))
                .append(" to ").append(format(span [1])).append(" cm");
          }
        }
      }
      Map<String, Object> roofSpec = getRoofSpec(piece);
      text.append("; ").append(describeGutters(roofSpec, roof));
      if (roofSpec.get("clip_areas") instanceof List) {
        text.append("; clipped by walls in ").append(((List<?>)roofSpec.get("clip_areas")).size())
            .append(((List<?>)roofSpec.get("clip_areas")).size() == 1 ? " place" : " places")
            .append(" (modify_roof with \"clip\":false removes it)");
      }
      return text.append("; ").append(describeDormers(roof)).toString();
    } catch (IOException ex) {
      return null;
    }
  }

  /**
   * Removes a dormer of a roof, or changes it.
   */
  @SuppressWarnings("unchecked")
  private void modifyDormer(AssistantCommand command, boolean remove, int [] tally, List<String> notes) throws IOException {
    String action = remove ? "remove_dormer" : "modify_dormer";
    HomePieceOfFurniture roofPiece = getRoof(command, action);
    Map<String, Object> oldSpec = getRoofSpec(roofPiece);
    Map<String, Object> spec = new LinkedHashMap<String, Object>(oldSpec);
    List<Object> dormers = new ArrayList<Object>();
    if (spec.get("dormers") instanceof List) {
      dormers.addAll((List<?>)spec.get("dormers"));
    }
    AssistantRoofModel oldRoof = AssistantRoofModel.create(oldSpec);
    double indexValue = command.getDouble("index", command.getDouble("dormer", dormers.size() == 1 ? 1 : Double.NaN));
    int index = Double.isNaN(indexValue) ? -1 : (int)Math.round(indexValue) - 1;
    if (index < 0 || index >= dormers.size() || !(dormers.get(index) instanceof Map)) {
      throw new IOException(dormers.isEmpty() ? "the roof " + this.executor.getId(roofPiece) + " has no dormer"
          : "give the dormer with \"index\" from 1 to " + dormers.size() + "; " + describeDormers(oldRoof));
    }
    if (remove) {
      dormers.remove(index);
    } else {
      Map<String, Object> dormer = new LinkedHashMap<String, Object>((Map<String, Object>)dormers.get(index));
      Map<String, Object> changes = new LinkedHashMap<String, Object>(command.getParameters());
      for (String key : new String [] {"action", "roof", "id", "index", "dormer"}) {
        changes.remove(key);
      }
      dropUnknownKeys(action, "the dormer", changes, DORMER_KEYS, null, notes);
      if (changes.isEmpty()) {
        throw new IOException("give what changes: width, height, offset or position, setback, type, pitch, ridge, "
            + "side or edge, overhang, window, windows");
      }
      if (changes.containsKey("offset") || changes.containsKey("position") || changes.containsKey("side")
          || changes.containsKey("edge")) {
        // A new place
        dormer.remove(DORMER_PLACE_KEY);
        if (!changes.containsKey("side") && !changes.containsKey("edge") && !dormer.containsKey("edge")
            && index < oldRoof.getDormerPlaces().size() && oldRoof.getDormerPlaces().get(index) != null) {
          // On the edge it stands on, whatever the edge its side would give now
          double [] place = oldRoof.getDormerPlaces().get(index);
          double [][] points = oldRoof.getPoints();
          int placeEdge = -1;
          double placeDistance = 1;
          for (int i = 0; i < points.length; i++) {
            double [] next = points [(i + 1) % points.length];
            double distance = java.awt.geom.Line2D.ptSegDist(points [i][0], points [i][1], next [0], next [1], place [0], place [1]);
            if (distance < placeDistance) {
              placeDistance = distance;
              placeEdge = i;
            }
          }
          if (placeEdge >= 0 && (dormer.get("side") == null
                  || oldRoof.getEdgeFacing(String.valueOf(dormer.get("side")).trim().toLowerCase(Locale.ENGLISH), true) != placeEdge)) {
            dormer.remove("side");
            dormer.put("edge", Integer.valueOf(placeEdge + 1));
            notes.add("The place of the dormer " + (index + 1) + " is measured from the start of the edge " + (placeEdge + 1)
                + " it stands on");
          }
        }
      }
      // A place given one way replaces the place given the other way
      if (changes.containsKey("offset")) {
        dormer.remove("position");
      } else if (changes.containsKey("position")) {
        dormer.remove("offset");
      }
      if (changes.containsKey("side")) {
        dormer.remove("edge");
      } else if (changes.containsKey("edge")) {
        dormer.remove("side");
      }
      if (changes.containsKey("pitch") && !changes.containsKey("ridge")) {
        dormer.remove("ridge");
      }
      boolean windowsChanged = changes.containsKey("window") || changes.containsKey("windows");
      Object oldWindows = dormer.get("windows");
      dormer.putAll(changes);
      if (windowsChanged) {
        if (!changes.containsKey("window") && changes.get("windows") instanceof Number
            && oldWindows instanceof List && !((List<?>)oldWindows).isEmpty()
            && ((List<?>)oldWindows).get(0) instanceof Map) {
          // Only their count changes
          dormer.put("window", ((Map<?, ?>)((List<?>)oldWindows).get(0)).get("name"));
        }
        if (Boolean.FALSE.equals(changes.get("window")) || Boolean.FALSE.equals(changes.get("windows"))) {
          dormer.remove("window");
          dormer.remove("windows");
        } else {
          dormer = resolveDormer(dormer, notes);
        }
      }
      dormers.set(index, dormer);
    }
    if (dormers.isEmpty()) {
      spec.remove("dormers");
    } else {
      spec.put("dormers", dormers);
    }
    AssistantRoofModel roof = rebuildRoof(roofPiece, oldSpec, spec, remove ? index : -1, tally, notes);
    notes.add((remove ? "Removed the dormer " : "Modified the dormer ") + (index + 1) + " of the roof "
        + this.executor.getId(roofPiece) + "; " + describeDormers(roof)
        + (remove && !roof.getDormerDescriptions().isEmpty() ? " (the dormers after the removed one were numbered again)" : "")
        + getFitAdvice(roofPiece, roof));
    refreshCeilings(notes);
  }

  /**
   * Changes the description of a roof without building it from scratch.
   */
  @SuppressWarnings("unchecked")
  private void modifyRoof(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    final HomePieceOfFurniture roofPiece = getRoof(command, "modify_roof");
    List<String> commandKeys = new ArrayList<String>(java.util.Arrays.asList(ROOF_PARAMETERS));
    commandKeys.addAll(java.util.Arrays.asList("action", "roof", "id", "edge", "raise_walls", "rebuild", "keep_top"));
    this.executor.warnUnknownKeys(command, commandKeys);
    Map<String, Object> oldSpec = getRoofSpec(roofPiece);
    AssistantRoofModel oldRoof = AssistantRoofModel.create(oldSpec);
    Map<String, Object> spec = new LinkedHashMap<String, Object>(oldSpec);
    // Its dormers stay where they are, whatever the edges become
    keepDormerPlaces(spec, oldRoof);
    // A list of edges that all give their number changes these edges, as "edge" does: the other
    // edges keep their type, where a list without numbers gives every edge of the roof again
    boolean numberedEdges = command.getParameters().get("edges") instanceof List
        && !((List<?>)command.getParameters().get("edges")).isEmpty();
    if (numberedEdges) {
      for (Object edge : (List<?>)command.getParameters().get("edges")) {
        numberedEdges &= edge instanceof Map && ((Map<?, ?>)edge).get("index") instanceof Number;
      }
    }
    int changes = 0;
    for (String parameter : ROOF_PARAMETERS) {
      Object value = command.getParameters().get(parameter);
      if (value != null && !parameter.equals("dormers") && !(numberedEdges && parameter.equals("edges"))) {
        spec.put(parameter, value);
        changes++;
      }
    }
    if (command.has("type") && (!command.has("edges") || numberedEdges)) {
      // The type gives the kind of every edge, which keep the eave height and the gutter that are their own
      List<Object> keptEdges = new ArrayList<Object>();
      boolean kept = false;
      if (spec.get("edges") instanceof List && !command.has("points")) {
        for (Object edge : (List<?>)spec.get("edges")) {
          Map<String, Object> keptEdge = new LinkedHashMap<String, Object>();
          if (edge instanceof Map) {
            for (String key : new String [] {"eave_height", "eave_spans", "gutter", "gutter_spans", "fascia"}) {
              if (((Map<?, ?>)edge).get(key) != null) {
                keptEdge.put(key, ((Map<?, ?>)edge).get(key));
                kept = true;
              }
            }
          }
          keptEdges.add(keptEdge);
        }
      }
      if (kept) {
        spec.put("edges", keptEdges);
      } else {
        spec.remove("edges");
      }
    }
    if (command.has("holes") && !command.has("hole_pieces")) {
      // Holes given by hand follow no piece
      spec.remove("hole_pieces");
    }
    if (command.has("edges") && !numberedEdges && spec.get("edges") instanceof List) {
      spec.put("edges", cleanEdges("modify_roof", spec.get("edges"), notes));
    }
    if (command.has("downspouts")) {
      spec.put("downspouts", cleanDownspouts("modify_roof", spec.get("downspouts"), notes));
    }
    // One edge: {"edge":{"index":2,"type":"gable","pitch":35,"overhang":20}}, or a list of such edges
    List<Object> edgeChanges = new ArrayList<Object>();
    if (command.getParameters().get("edge") instanceof Map) {
      edgeChanges.add(command.getParameters().get("edge"));
    } else if (command.getParameters().get("edge") instanceof List) {
      edgeChanges.addAll((List<?>)command.getParameters().get("edge"));
    }
    if (numberedEdges) {
      edgeChanges.addAll((List<?>)command.getParameters().get("edges"));
    }
    // The edges that get their own eave height
    List<Integer> eaveEdges = new ArrayList<Integer>();
    for (Object edgeChange : edgeChanges) {
      if (edgeChange instanceof Map && ((Map<?, ?>)edgeChange).get("index") instanceof Number
          && ((Map<?, ?>)edgeChange).get("eave_height") instanceof Number) {
        eaveEdges.add(Integer.valueOf(((Number)((Map<?, ?>)edgeChange).get("index")).intValue() - 1));
      }
    }
    if (command.getParameters().get("eave_height") instanceof Number && oldSpec.get("eave_height") instanceof Number
        && spec.get("edges") instanceof List && !(command.has("edges") && !numberedEdges)) {
      // The eaves that have their own height move with the others
      double move = ((Number)command.getParameters().get("eave_height")).doubleValue() - ((Number)oldSpec.get("eave_height")).doubleValue();
      List<Object> movedEdges = new ArrayList<Object>();
      for (Object edge : (List<?>)spec.get("edges")) {
        if (edge instanceof Map && (((Map<?, ?>)edge).get("eave_height") instanceof Number
                || ((Map<?, ?>)edge).get("eave_spans") instanceof List)) {
          Map<String, Object> movedEdge = new LinkedHashMap<String, Object>((Map<String, Object>)edge);
          if (movedEdge.get("eave_height") instanceof Number) {
            movedEdge.put("eave_height", Double.valueOf(((Number)movedEdge.get("eave_height")).doubleValue() + move));
          }
          if (movedEdge.get("eave_spans") instanceof List) {
            List<Object> movedSpans = new ArrayList<Object>();
            for (Object span : (List<?>)movedEdge.get("eave_spans")) {
              if (span instanceof List && ((List<?>)span).size() >= 3 && ((List<?>)span).get(2) instanceof Number) {
                List<Object> movedSpan = new ArrayList<Object>((List<?>)span);
                movedSpan.set(2, Double.valueOf(((Number)movedSpan.get(2)).doubleValue() + move));
                span = movedSpan;
              }
              movedSpans.add(span);
            }
            movedEdge.put("eave_spans", movedSpans);
          }
          edge = movedEdge;
        }
        movedEdges.add(edge);
      }
      spec.put("edges", movedEdges);
    }
    if (!edgeChanges.isEmpty()) {
      changes += changeEdges("modify_roof", spec, edgeChanges, null, notes);
    }
    String keptTop = null;
    if (command.getBoolean("keep_top", false)) {
      if (eaveEdges.isEmpty()) {
        notes.add("Roof: \"keep_top\" goes with \"edge\":{\"index\":N,\"eave_height\":H}: it changes the pitch of the edges that "
            + "get their own eave height, to leave the top of the roof where it is");
      } else {
        keptTop = keepTop(spec, eaveEdges, oldRoof.getGeometry().getMaxHeight());
      }
    }
    if (changes == 0 && !command.getBoolean("rebuild", false)) {
      throw new IOException("give what changes (or \"rebuild\":true to build the roof again as it is): eave_height, pitch, overhang, type, edges, \"edge\":{\"index\":N,\"type\":\"hip|gable|abut|clip\"}, "
          + "points, thickness, color, texture, gutters, soffit, ridge_cap, gable_walls, clip_to_walls...");
    }
    if (spec.get("dormers") instanceof List) {
      // The windows of dormers keep their size
      spec.put("dormers", new ArrayList<Object>((List<?>)spec.get("dormers")));
    }
    String clipped = command.has("clip") || command.has("clip_to_walls") || command.has("clip_to_rooms")
        ? resolveClip(spec, roofPiece.getLevel(), notes) : null;
    AssistantRoofModel roof = rebuildRoof(roofPiece, oldSpec, spec, -1, tally, notes);
    final float raise = (float)(roof.getEaveHeight() - oldRoof.getEaveHeight());
    // How much the eave of each edge moved, where the edges are the same ones
    final float [] edgeRaises = new float [roof.getEdgeCount()];
    boolean edgeMoved = false;
    for (int i = 0; i < edgeRaises.length; i++) {
      edgeRaises [i] = roof.getEdgeCount() == oldRoof.getEdgeCount()
          ? (float)(roof.getEdgeEaveHeight(i) - oldRoof.getEdgeEaveHeight(i)) : raise;
      edgeMoved |= Math.abs(edgeRaises [i] - raise) > 0.01f;
    }
    int raised = 0;
    if (command.getBoolean("raise_walls", false) && (Math.abs(raise) > 0.01f || edgeMoved)) {
      // The walls under the roof follow its eaves: the one of the edge they stand under, or the one of the roof
      final Map<Wall, Float> walls = new LinkedHashMap<Wall, Float>();
      for (Wall wall : this.home.getWalls()) {
        if (wall.getLevel() == roofPiece.getLevel()
            && !Double.isNaN(roof.getGeometry().getUndersideHeight((wall.getXStart() + wall.getXEnd()) / 2,
                   (wall.getYStart() + wall.getYEnd()) / 2))) {
          float wallRaise = raise;
          double [][] points = roof.getPoints();
          for (int i = 0; i < points.length; i++) {
            double [] point = points [i];
            double [] next = points [(i + 1) % points.length];
            double reach = wall.getThickness() / 2 + 15;
            if (java.awt.geom.Line2D.ptLineDist(point [0], point [1], next [0], next [1], wall.getXStart(), wall.getYStart()) < reach
                && java.awt.geom.Line2D.ptLineDist(point [0], point [1], next [0], next [1], wall.getXEnd(), wall.getYEnd()) < reach
                && java.awt.geom.Line2D.ptSegDist(point [0], point [1], next [0], next [1],
                       (wall.getXStart() + wall.getXEnd()) / 2, (wall.getYStart() + wall.getYEnd()) / 2) < reach) {
              wallRaise = edgeRaises [i];
              break;
            }
          }
          float height = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
          if (Math.abs(wallRaise) > 0.01f
              && height + wallRaise >= 1 && (wall.getHeightAtEnd() == null || wall.getHeightAtEnd() + wallRaise >= 1)) {
            walls.put(wall, Float.valueOf(wallRaise));
          }
        }
      }
      if (!walls.isEmpty()) {
        this.executor.postModification(new ArrayList<Selectable>(walls.keySet()), new Runnable() {
            public void run() {
              for (Map.Entry<Wall, Float> entry : walls.entrySet()) {
                Wall wall = entry.getKey();
                float wallRaise = entry.getValue().floatValue();
                wall.setHeight((wall.getHeight() != null ? wall.getHeight() : home.getWallHeight()) + wallRaise);
                if (wall.getHeightAtEnd() != null) {
                  wall.setHeightAtEnd(wall.getHeightAtEnd() + wallRaise);
                }
              }
            }
          });
        raised = walls.size();
        tally [4] += raised;
      }
    }
    notes.add("Modified the roof " + this.executor.getId(roofPiece) + ": " + describe(roof, roofPiece, roofPiece.getLevel())
        + (keptTop != null ? "; " + keptTop : "")
        + (raised > 0 && edgeMoved ? "; " + raised + (raised == 1 ? " wall" : " walls") + " under the eaves that moved "
            + (raised == 1 ? "was" : "were") + " moved by as much"
            : raised > 0 ? "; " + raised + " walls under it were " + (raise > 0 ? "raised" : "lowered") + " by "
            + format(Math.abs(raise)) + " cm" : Math.abs(raise) > 0.01f
            ? "; its eaves moved by " + format(raise) + " cm: the walls under it didn't (\"raise_walls\":true moves them too)"
            : edgeMoved ? "; the walls under the eaves that moved didn't (\"raise_walls\":true moves them too)" : "")
        + (clipped != null ? "; " + clipped : "")
        + (!roof.getDormerDescriptions().isEmpty() ? "; " + describeDormers(roof) : "")
        + getFitAdvice(roofPiece, roof));
    refreshCeilings(notes);
  }

  /**
   * Changes the pitch of the edges that got their own eave height, to bring the top of the roof back to
   * <code>top</code>, and returns what was done.
   */
  @SuppressWarnings("unchecked")
  private String keepTop(Map<String, Object> spec, List<Integer> eaveEdges, double top) throws IOException {
    // Without its dormers, which don't change its top
    Map<String, Object> trial = new LinkedHashMap<String, Object>(spec);
    trial.remove("dormers");
    List<Object> edges = new ArrayList<Object>((List<Object>)spec.get("edges"));
    for (int index : eaveEdges) {
      edges.set(index, new LinkedHashMap<String, Object>((Map<String, Object>)edges.get(index)));
    }
    trial.put("edges", edges);
    double current = AssistantRoofModel.create(trial).getGeometry().getMaxHeight();
    if (Math.abs(current - top) < 0.5) {
      return "its top didn't move";
    }
    double low = 1;
    double high = 80;
    for (int step = 0; step < 40; step++) {
      double pitch = (low + high) / 2;
      for (int index : eaveEdges) {
        ((Map<String, Object>)edges.get(index)).put("pitch", Double.valueOf(pitch));
      }
      if (AssistantRoofModel.create(trial).getGeometry().getMaxHeight() < top) {
        low = pitch;
      } else {
        high = pitch;
      }
    }
    double pitch = Math.round(high * 100) / 100.;
    StringBuilder names = new StringBuilder();
    for (int index : eaveEdges) {
      ((Map<String, Object>)edges.get(index)).put("pitch", Double.valueOf(pitch));
      names.append(names.length() > 0 ? ", " : "").append(index + 1);
    }
    double reached = AssistantRoofModel.create(trial).getGeometry().getMaxHeight();
    spec.put("edges", edges);
    return "the pitch of the edge " + names + " became " + format(pitch) + " degrees to keep the top of the roof"
        + (Math.abs(reached - top) > 1 ? ", which it can't: the top is at " + format(reached) + " cm instead of " + format(top)
            + " (the other slopes set it)" : "");
  }

  /**
   * Returns the end of the answer of a command that changed a roof: the walls it leaves above the roof,
   * or the advice to fit walls again.
   */
  private String getFitAdvice(HomePieceOfFurniture roofPiece, AssistantRoofModel roof) {
    String wallsAbove = describeWallsAbove(roofPiece, roof);
    return wallsAbove.length() > 0 ? wallsAbove : ". Run fit_walls_to_roof again if walls were fitted to this roof";
  }

  /**
   * Returns the roof a command designates with its parameter <code>roof</code>
   * or <code>id</code>, or the only roof of the home.
   */
  private HomePieceOfFurniture getRoof(AssistantCommand command, String action) throws IOException {
    return getRoof(command, action, false);
  }

  /**
   * Returns the roof a command designates.
   * @param autoRoofs <code>true</code> if the command works on the roofs built by <code>auto_roof</code> too
   */
  private HomePieceOfFurniture getRoof(AssistantCommand command, String action, boolean autoRoofs) throws IOException {
    String token = command.getString("roof") != null ? command.getString("roof") : command.getString("id");
    List<HomePieceOfFurniture> roofs = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty(ROOF_SPEC_PROPERTY) != null || autoRoofs && HomeRoofs.isAutoRoof(piece)) {
        roofs.add(piece);
      }
    }
    if (token != null) {
      HomeObject item = HomeItemIds.find(this.home, token);
      if (item == null) {
        for (HomePieceOfFurniture roof : roofs) {
          if (token.trim().equalsIgnoreCase(roof.getName())) {
            item = roof;
          }
        }
      }
      if (item instanceof HomePieceOfFurniture && !roofs.contains(item) && HomeRoofs.isAutoRoof((HomePieceOfFurniture)item)) {
        throw new IOException("\"" + token + "\" is a roof built by auto_roof, which " + action + " can't change: "
            + "{\"action\":\"convert_roof\",\"roof\":\"" + token + "\"} makes it a roof as add_roof builds them, "
            + "with the same eaves");
      }
      if (!(item instanceof HomePieceOfFurniture) || !roofs.contains(item)) {
        throw new IOException("\"" + token + "\" isn't a roof built by add_roof with \"points\""
            + (roofs.isEmpty() ? "; there is none in this home" : "; roofs: " + describeIds(roofs)));
      }
      return (HomePieceOfFurniture)item;
    } else if (roofs.size() == 1) {
      return roofs.get(0);
    } else {
      throw new IOException(roofs.isEmpty()
          ? "there is no roof built by add_roof with \"points\" in this home"
          : "give the roof with \"roof\":\"F#\"; roofs: " + describeIds(roofs));
    }
  }

  private String describeIds(List<HomePieceOfFurniture> furniture) {
    StringBuilder ids = new StringBuilder();
    for (HomePieceOfFurniture piece : furniture) {
      ids.append(ids.length() > 0 ? ", " : "").append(this.executor.getId(piece)).append(" \"").append(piece.getName()).append('"');
    }
    return ids.toString();
  }

  private void addDormer(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture roofPiece = getRoof(command, "add_dormer");
    Map<String, Object> oldSpec = getRoofSpec(roofPiece);
    Map<String, Object> spec = new LinkedHashMap<String, Object>(oldSpec);
    List<Object> dormers = new ArrayList<Object>();
    if (spec.get("dormers") instanceof List) {
      dormers.addAll((List<?>)spec.get("dormers"));
    }
    Map<String, Object> dormer = resolveDormer(command.getParameters(), notes);
    dormer.remove("id");
    dormers.add(dormer);
    spec.put("dormers", dormers);
    AssistantRoofModel check = AssistantRoofModel.create(spec);
    if (check.getDormerCount() <= countDormers(roofPiece)) {
      for (String note : check.getNotes()) {
        notes.add("Roof: " + note);
      }
      throw new IOException("the dormer couldn't be built");
    }
    AssistantRoofModel roof = rebuildRoof(roofPiece, oldSpec, spec, -1, tally, notes);
    notes.add("Added the dormer " + dormers.size() + " to the roof " + this.executor.getId(roofPiece) + "; "
        + describeDormers(roof) + ". The windows the other dormers had are kept. \"offset\" is measured in cm along the "
        + "side, from its west or north end for a \"side\" given by a cardinal point and from the start of the edge for "
        + "an \"edge\" number, to the center of the dormer; \"position\" is the same from 0 to 1"
        + describeWallsAbove(roofPiece, roof));
    refreshCeilings(notes);
  }

  /**
   * Builds again the ceilings that follow a roof, after roofs changed.
   */
  private void refreshCeilings(List<String> notes) {
    int count = 0;
    for (Room room : this.home.getRooms()) {
      String ceiling = room.getProperty(ROOM_CEILING_PROPERTY);
      if (ceiling != null && room.getProperty(ROOM_CEILING_SLOPES_PROPERTY) == null) {
        try {
          setRoomCeiling(room, "follow_roof", HomeRoofs.getFlatCeilingHeight(room));
          count++;
        } catch (IOException ex) {
          notes.add("The ceiling of the room " + this.executor.getId(room) + " no longer follows a roof (" + ex.getMessage() + ")");
        }
      }
    }
    if (count > 0) {
      notes.add(count + (count == 1 ? " ceiling that follows" : " ceilings that follow") + " the roof "
          + (count == 1 ? "was" : "were") + " built again");
    }
  }

  private HomePieceOfFurniture getRoomCeiling(Room room) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (room.getId().equals(piece.getProperty(ROOM_CEILING_PIECE_PROPERTY))) {
        return piece;
      }
    }
    return null;
  }

  /**
   * Gives a room the ceiling of the roof above it: a lining under its slopes, flat from the height
   * <code>flatHeight</code> if it's given. The flat ceiling the room has at the height of the level must be hidden.
   * @param mode <code>follow_roof</code>, or <code>flat</code> to remove such a ceiling
   * @return a description of the ceiling
   */
  String setRoomCeiling(Room room, String mode, double flatHeight) throws IOException {
    HomePieceOfFurniture oldCeiling = getRoomCeiling(room);
    String normalizedMode = mode != null ? mode.trim().toLowerCase(Locale.ENGLISH).replace('-', '_') : "follow_roof";
    if (normalizedMode.equals("flat") || normalizedMode.equals("level") || normalizedMode.equals("none")
        || normalizedMode.equals("default")) {
      this.executor.beginTurnUpdate();
      if (oldCeiling != null) {
        this.homeController.getPlanController().deleteItems(Collections.singletonList(oldCeiling));
      }
      boolean slopes = room.getProperty(ROOM_CEILING_SLOPES_PROPERTY) != null;
      room.setProperty(ROOM_CEILING_PROPERTY, null);
      room.setProperty(ROOM_CEILING_SLOPES_PROPERTY, null);
      return slopes ? "its ceiling has no slope any more" : "its ceiling no longer follows the roof";
    } else if (!normalizedMode.equals("follow_roof") && !normalizedMode.equals("roof") && !normalizedMode.equals("sloped")) {
      throw new IOException("\"ceiling\" is follow_roof or flat");
    }
    if (!Double.isNaN(flatHeight) && !(flatHeight >= 50 && flatHeight <= 2000)) {
      throw new IOException("\"flat_ceiling_at\" is the height of the flat part of the ceiling above the floor, from 50 to 2000 cm");
    }
    float roomElevation = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    Area roomArea = AssistantMeshBuilder.getArea(room.getPoints());
    AssistantMeshBuilder mesh = new AssistantMeshBuilder();
    HomeTexture texture = room.getCeilingTexture();
    int color = room.getCeilingColor() != null ? room.getCeilingColor() : 0xFAFAF7;
    AssistantMeshBuilder.Material material = texture != null
        ? mesh.getMaterial(texture, texture.getScale(), texture.getAngle(), texture.getXOffset(), texture.getYOffset(), color)
        : mesh.getMaterial(color);
    Area covered = new Area();
    double slopedArea = 0;
    double flatArea = 0;
    double [] flatPlane = {flatHeight, 0, 0};
    for (HomeRoofs.Roof roof : HomeRoofs.get(this.home)) {
      if (roof.elevation + roof.model.getGeometry().getMaxHeight() <= roomElevation + 1) {
        // A roof under the room
        continue;
      }
      for (AssistantRoofGeometry.Cell cell : roof.model.getGeometry().getCeilingCells()) {
        Area piece = AssistantMeshBuilder.getArea(AssistantRoofGeometry.toFloats(cell.polygon));
        piece.intersect(roomArea);
        // What an other roof already covers keeps its ceiling
        piece.subtract(covered);
        if (piece.isEmpty()) {
          continue;
        }
        covered.add(piece);
        // The underside of the roof above the floor of the room, a centimeter under it
        double [] plane = {cell.plane [0] - cell.part.getThickness() + roof.elevation - roomElevation - CEILING_GAP,
                           cell.plane [1], cell.plane [2]};
        for (float [][] trapezoid : AssistantMeshBuilder.getTrapezoids(piece)) {
          double [][] polygon = AssistantRoofGeometry.toDoubles(trapezoid);
          if (AssistantRoofGeometry.getSignedArea(polygon) < 0) {
            polygon = AssistantRoofGeometry.reverse(polygon);
          }
          double [][] sloped = Double.isNaN(flatHeight) ? polygon
              : AssistantRoofGeometry.clipLower(polygon, plane, flatPlane, true);
          if (sloped.length >= 3) {
            slopedArea += Math.abs(AssistantRoofGeometry.getSignedArea(sloped));
            addCeiling(mesh, sloped, plane, material);
          }
          if (!Double.isNaN(flatHeight)) {
            double [][] flat = AssistantRoofGeometry.clipLower(polygon, flatPlane, plane, false);
            if (flat.length >= 3) {
              flatArea += Math.abs(AssistantRoofGeometry.getSignedArea(flat));
              addCeiling(mesh, flat, flatPlane, material);
            }
          }
        }
      }
      // Under a valley between the roof and the thinner roof of a dormer, the ceiling steps from an underside
      // to the other one: a band closes the step
      for (double [] step : AssistantRoofGeometry.getUndersideSteps(roof.model.getGeometry().getCeilingCells())) {
        double stepLength = Math.hypot(step [2] - step [0], step [3] - step [1]);
        int count = (int)Math.max(1, Math.ceil(stepLength / 10));
        java.util.TreeSet<Double> limits = new java.util.TreeSet<Double>();
        for (int i = 0; i <= count; i++) {
          limits.add((double)i / count);
        }
        if (!Double.isNaN(flatHeight) && Math.abs(step [5] - step [4]) > 1E-6) {
          // Cut where each underside reaches the flat part of the ceiling
          for (int k = 6; k <= 7; k++) {
            double t = (flatHeight - (roof.elevation - roomElevation - CEILING_GAP) + step [k] + (k == 6 ? -0.3 : 0.3) - step [4])
                / (step [5] - step [4]);
            if (t > 0 && t < 1) {
              limits.add(t);
            }
          }
        }
        Double [] ts = limits.toArray(new Double [limits.size()]);
        for (int i = 0; i + 1 < ts.length; i++) {
          double t1 = ts [i];
          double t2 = ts [i + 1];
          double x1 = step [0] + (step [2] - step [0]) * t1;
          double y1 = step [1] + (step [3] - step [1]) * t1;
          double x2 = step [0] + (step [2] - step [0]) * t2;
          double y2 = step [1] + (step [3] - step [1]) * t2;
          if (!roomArea.contains((x1 + x2) / 2, (y1 + y2) / 2)) {
            continue;
          }
          double base = roof.elevation - roomElevation - CEILING_GAP;
          double top1 = step [4] + (step [5] - step [4]) * t1 + base;
          double top2 = step [4] + (step [5] - step [4]) * t2 + base;
          double low1 = top1 - step [7] - 0.3;
          double low2 = top2 - step [7] - 0.3;
          double high1 = top1 - step [6] + 0.3;
          double high2 = top2 - step [6] + 0.3;
          if (!Double.isNaN(flatHeight)) {
            // Under the flat part of the ceiling only
            low1 = Math.min(low1, flatHeight);
            low2 = Math.min(low2, flatHeight);
            high1 = Math.min(high1, flatHeight);
            high2 = Math.min(high2, flatHeight);
          }
          if (high1 - low1 < 0.05 && high2 - low2 < 0.05) {
            continue;
          }
          float [][] band = {{(float)x1, (float)low1, (float)y1}, {(float)x2, (float)low2, (float)y2},
                             {(float)x2, (float)high2, (float)y2}, {(float)x1, (float)high1, (float)y1}};
          mesh.addPolygon(band, material, (float)step [8], 0, (float)step [9]);
          mesh.addPolygon(band, material, (float)-step [8], 0, (float)-step [9]);
        }
      }
    }
    if (slopedArea + flatArea < 1) {
      throw new IOException("no roof built by add_roof with \"points\" is above this room");
    }
    // Where no roof is above the room, it keeps a flat ceiling: at the height of the flat part, or at the one
    // its ceiling was placed at
    double openHeight = !Double.isNaN(flatHeight) ? flatHeight : AssistantCeilingCommands.getCeilingHeight(room);
    double openArea = 0;
    Area open = new Area(roomArea);
    open.subtract(covered);
    for (HomeRoofs.Roof roof : HomeRoofs.get(this.home)) {
      if (roof.elevation + roof.model.getGeometry().getMaxHeight() > roomElevation + 1) {
        // A hole cut through a roof, as a stairwell or the shaft of a skylight, stays open
        open.subtract(AssistantMeshBuilder.getArea(AssistantRoofGeometry.toFloats(roof.model.getPoints())));
      }
    }
    if (!Double.isNaN(openHeight) && !open.isEmpty()) {
      double [] openPlane = {openHeight, 0, 0};
      for (float [][] trapezoid : AssistantMeshBuilder.getTrapezoids(open)) {
        double [][] polygon = AssistantRoofGeometry.toDoubles(trapezoid);
        if (AssistantRoofGeometry.getSignedArea(polygon) < 0) {
          polygon = AssistantRoofGeometry.reverse(polygon);
        }
        openArea += Math.abs(AssistantRoofGeometry.getSignedArea(polygon));
        addCeiling(mesh, polygon, openPlane, material);
      }
    }
    // Closed down to the walls of the room that stop a little under it
    double skirtArea = addCeilingSkirts(this.home, mesh, room, flatHeight, material);
    HomePieceOfFurniture ceiling;
    AssistantGeneratedModel model = mesh.store("ceiling");
    String name = (room.getName() != null ? room.getName() : "Room") + " ceiling";
    if (oldCeiling != null) {
      float [] bounds = model.getBounds();
      Map<String, String> ceilingProperties = new LinkedHashMap<String, String>();
      ceilingProperties.put(CEILING_BUILD_PROPERTY, ROOF_BUILD);
      replaceModel(oldCeiling, model, (bounds [0] + bounds [3]) / 2, (bounds [2] + bounds [5]) / 2, bounds [1], ceilingProperties);
      ceiling = oldCeiling;
    } else {
      ceiling = createPiece(name, model, room.getLevel(), false, "ceiling");
      ceiling.setProperty(ROOM_CEILING_PIECE_PROPERTY, room.getId());
      ceiling.setProperty(CEILING_BUILD_PROPERTY, ROOF_BUILD);
      add(ceiling);
    }
    room.setProperty(ROOM_CEILING_PROPERTY, Double.isNaN(flatHeight) ? "follow_roof" : "follow_roof:" + format(flatHeight));
    room.setProperty(ROOM_CEILING_SLOPES_PROPERTY, null);
    double roomSurface = Math.abs(AssistantRoofGeometry.getSignedArea(AssistantRoofGeometry.toDoubles(room.getPoints())));
    return "the piece " + this.executor.getId(ceiling) + " \"" + ceiling.getName() + "\" is its ceiling under the roof: "
        + format(slopedArea / 10000) + " m2 under the slopes"
        + (flatArea > 0 ? " and " + format(flatArea / 10000) + " m2 flat at " + format(flatHeight) + " cm" : "")
        + (skirtArea > 1 ? ", with " + format(Math.round(skirtArea / 100.) / 100.) + " m2 of panels that close it down to the "
            + "walls of the room that stop under it" : "")
        + (openArea > 100
            ? "; " + format(openArea / 10000) + " m2 of the room have no roof above them and keep a flat ceiling at "
                + format(openHeight) + " cm"
            : roomSurface - slopedArea - flatArea > 100
                ? "; " + format((roomSurface - slopedArea - flatArea) / 10000) + " m2 of the room have no roof above them "
                    + "(\"flat_ceiling_at\" gives them a flat ceiling)"
                : "");
  }

  /**
   * Gives a room a ceiling with slopes of its own, for a room under a roof that isn't modeled: each slope
   * rises from a side of the room, and the ceiling is flat where they are higher than <code>flatHeight</code>.
   * The flat ceiling the room has at the height of the level must be hidden.
   * @param slopes the text returned by {@link HomeRoofs#getCeilingSlopesText}
   * @param flatHeight the height of the flat part, or NaN for the one the ceiling of the room had
   * @return a description of the ceiling
   */
  String setRoomCeilingSlopes(Room room, String slopes, double flatHeight) throws IOException {
    if (Double.isNaN(flatHeight)) {
      flatHeight = room.getProperty(ROOM_CEILING_SLOPES_PROPERTY) != null ? HomeRoofs.getFlatCeilingHeight(room) : Double.NaN;
      if (Double.isNaN(flatHeight)) {
        flatHeight = AssistantCeilingCommands.getCeilingHeight(room);
      }
      if (Double.isNaN(flatHeight)) {
        flatHeight = HomeDefects.getLevelHeight(this.home, room.getLevel());
      }
    } else if (!(flatHeight >= 50 && flatHeight <= 2000)) {
      throw new IOException("\"flat_ceiling_at\" is the height of the flat part of the ceiling above the floor, from 50 to 2000 cm");
    }
    String oldSlopes = room.getProperty(ROOM_CEILING_SLOPES_PROPERTY);
    room.setProperty(ROOM_CEILING_SLOPES_PROPERTY, slopes);
    double [][] planes = HomeRoofs.getCeilingSlopes(room);
    room.setProperty(ROOM_CEILING_SLOPES_PROPERTY, oldSlopes);
    if (planes == null) {
      throw new IOException("the slopes can't be built on this room");
    }
    for (double [] plane : planes) {
      if (plane [3] >= flatHeight - 0.5) {
        throw new IOException("the slope starts at " + format(plane [3]) + " cm, not under the flat part of the ceiling at "
            + format(flatHeight) + " cm: give a lower \"from\", or the height of the flat part with \"flat_ceiling_at\"");
      }
    }
    Area roomArea = AssistantMeshBuilder.getArea(room.getPoints());
    AssistantMeshBuilder mesh = new AssistantMeshBuilder();
    HomeTexture texture = room.getCeilingTexture();
    int color = room.getCeilingColor() != null ? room.getCeilingColor() : 0xFAFAF7;
    AssistantMeshBuilder.Material material = texture != null
        ? mesh.getMaterial(texture, texture.getScale(), texture.getAngle(), texture.getXOffset(), texture.getYOffset(), color)
        : mesh.getMaterial(color);
    // The slopes then the flat part: the ceiling is the lowest of them
    double [][] surfaces = new double [planes.length + 1][];
    System.arraycopy(planes, 0, surfaces, 0, planes.length);
    surfaces [planes.length] = new double [] {flatHeight, 0, 0};
    double [] areas = new double [surfaces.length];
    for (float [][] trapezoid : AssistantMeshBuilder.getTrapezoids(roomArea)) {
      double [][] polygon = AssistantRoofGeometry.toDoubles(trapezoid);
      if (AssistantRoofGeometry.getSignedArea(polygon) < 0) {
        polygon = AssistantRoofGeometry.reverse(polygon);
      }
      for (int i = 0; i < surfaces.length; i++) {
        double [][] part = polygon;
        for (int j = 0; j < surfaces.length && part.length >= 3; j++) {
          if (j != i) {
            part = AssistantRoofGeometry.clipLower(part, surfaces [i], surfaces [j], i < j);
          }
        }
        if (part.length >= 3) {
          areas [i] += Math.abs(AssistantRoofGeometry.getSignedArea(part));
          addCeiling(mesh, part, surfaces [i], material);
        }
      }
    }
    double slopedArea = 0;
    for (int i = 0; i < planes.length; i++) {
      slopedArea += areas [i];
    }
    if (slopedArea < 1) {
      throw new IOException("the slopes cover nothing of this room");
    }
    HomePieceOfFurniture oldCeiling = getRoomCeiling(room);
    HomePieceOfFurniture ceiling;
    AssistantGeneratedModel model = mesh.store("ceiling");
    if (oldCeiling != null) {
      float [] bounds = model.getBounds();
      Map<String, String> ceilingProperties = new LinkedHashMap<String, String>();
      ceilingProperties.put(CEILING_BUILD_PROPERTY, ROOF_BUILD);
      replaceModel(oldCeiling, model, (bounds [0] + bounds [3]) / 2, (bounds [2] + bounds [5]) / 2, bounds [1], ceilingProperties);
      ceiling = oldCeiling;
    } else {
      ceiling = createPiece((room.getName() != null ? room.getName() : "Room") + " ceiling", model, room.getLevel(), false, "ceiling");
      ceiling.setProperty(ROOM_CEILING_PIECE_PROPERTY, room.getId());
      ceiling.setProperty(CEILING_BUILD_PROPERTY, ROOF_BUILD);
      add(ceiling);
    }
    room.setProperty(ROOM_CEILING_PROPERTY, "slopes:" + format(flatHeight));
    room.setProperty(ROOM_CEILING_SLOPES_PROPERTY, slopes);
    StringBuilder text = new StringBuilder("the piece " + this.executor.getId(ceiling) + " \"" + ceiling.getName()
        + "\" is its ceiling: ");
    String [] sides = slopes.split(";");
    for (int i = 0; i < planes.length; i++) {
      String side = sides [i].substring(0, sides [i].indexOf(':'));
      text.append(i > 0 ? ", " : "").append(format(areas [i] / 10000)).append(" m2 under the slope that rises from ")
          .append(format(planes [i][3])).append(" cm along ")
          .append(side.startsWith("edge") ? "the side " + side.substring(4) : "the " + side + " side").append(" at ")
          .append(format(planes [i][4])).append(" degrees and reaches the flat part ")
          .append(format(Math.round((flatHeight - planes [i][3]) / Math.tan(Math.toRadians(planes [i][4])) * 10) / 10.))
          .append(" cm from it");
    }
    text.append(areas [planes.length] > 1
        ? ", and " + format(areas [planes.length] / 10000) + " m2 flat at " + format(flatHeight) + " cm"
        : ", with no flat part left at " + format(flatHeight) + " cm");
    return text.toString();
  }

  /** A wall that stops more than this under a ceiling is a low wall built on purpose. */
  private static final float MAX_CEILING_SKIRT = 60;

  /**
   * Adds to the ceiling that a room gets under a roof the panels that close it down to the walls of the
   * room whose top is {@value #MAX_CEILING_SKIRT} cm at most under it, as a wall that slopes away under
   * the roof of a dormer: the slit between such a wall and the ceiling would show the roof or the sky.
   * @param mesh the mesh of the ceiling, or <code>null</code> to measure the panels only
   * @return the area of the panels added
   */
  static double addCeilingSkirts(Home home, AssistantMeshBuilder mesh, Room room, double flatHeight,
                                 AssistantMeshBuilder.Material material) {
    float roomElevation = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    List<HomeRoofs.Roof> roofs = HomeRoofs.get(home);
    List<Wall> walls = new ArrayList<Wall>();
    for (Wall wall : home.getWalls()) {
      if (wall.getLevel() == room.getLevel() && wall.getLength() >= 5) {
        walls.add(wall);
      }
    }
    float [][] points = room.getPoints();
    boolean clockwise = room.isClockwise();
    double area = 0;
    for (int i = 0; i < points.length; i++) {
      float [] point = points [i];
      float [] next = points [(i + 1) % points.length];
      double length = Math.hypot(next [0] - point [0], next [1] - point [1]);
      if (length < 5) {
        continue;
      }
      // Toward the outside of the room, where its walls are
      double nx = (next [1] - point [1]) / length * (clockwise ? 1 : -1);
      double ny = -(next [0] - point [0]) / length * (clockwise ? 1 : -1);
      int count = (int)Math.max(1, Math.ceil(length / 15));
      // For each sample of the side: {x, y, top of the wall there, height of the ceiling}, and its wall
      double [][] samples = new double [count + 1][];
      Wall [] sampleWalls = new Wall [count + 1];
      for (int j = 0; j <= count; j++) {
        double t = Math.max(0.002, Math.min(0.998, (double)j / count));
        double x = point [0] + (next [0] - point [0]) * t;
        double y = point [1] + (next [1] - point [1]) * t;
        double ceilingHeight = HomeRoofs.getCeilingElevation(roofs, x - nx * 0.5, y - ny * 0.5, roomElevation)
            - roomElevation - CEILING_GAP;
        if (!Double.isNaN(flatHeight) && !(ceilingHeight < flatHeight)) {
          ceilingHeight = Double.isNaN(ceilingHeight) ? Double.NaN : flatHeight;
        }
        double wallTop = Double.NaN;
        for (Wall wall : walls) {
          if (wall.containsPoint((float)(x + nx * 2), (float)(y + ny * 2), 0.5f)) {
            double top = HomeDefects.getWallHeight(home, wall, (float)AssistantWallSplitCommands.getPlace(wall, x, y));
            if (!(top <= wallTop)) {
              wallTop = top;
              sampleWalls [j] = wall;
            }
          }
        }
        samples [j] = new double [] {x, y, wallTop, ceilingHeight};
      }
      // The runs of samples along one wall that stops a little under the ceiling
      boolean [] open = new boolean [count + 1];
      for (int j = 0; j <= count; j++) {
        open [j] = sampleWalls [j] != null && !Double.isNaN(samples [j][3]) && samples [j][2] < samples [j][3] - 0.5;
      }
      int start = 0;
      while (start <= count) {
        if (!open [start]) {
          start++;
          continue;
        }
        int end = start;
        while (end + 1 <= count && open [end + 1] && sampleWalls [end + 1] == sampleWalls [start]) {
          end++;
        }
        double largestGap = 0;
        for (int k = start; k <= end; k++) {
          largestGap = Math.max(largestGap, samples [k][3] - samples [k][2]);
        }
        if (largestGap <= MAX_CEILING_SKIRT) {
          for (int k = start; k < end; k++) {
            double [] first = samples [k];
            double [] second = samples [k + 1];
            float [][] panel = {
                {(float)first [0], (float)first [2] - 0.5f, (float)first [1]}, {(float)second [0], (float)second [2] - 0.5f, (float)second [1]},
                {(float)second [0], (float)second [3], (float)second [1]}, {(float)first [0], (float)first [3], (float)first [1]}};
            // Seen from the room, and from behind
            if (mesh != null) {
              mesh.addPolygon(panel, material, (float)-nx, 0, (float)-ny);
              mesh.addPolygon(new float [][] {panel [3], panel [2], panel [1], panel [0]}, material, (float)nx, 0, (float)ny);
            }
            area += Math.hypot(second [0] - first [0], second [1] - first [1])
                * (first [3] - first [2] + second [3] - second [2]) / 2;
          }
        }
        start = end + 1;
      }
    }
    return area;
  }

  private static void addCeiling(AssistantMeshBuilder mesh, double [][] polygon, double [] plane,
                                 AssistantMeshBuilder.Material material) {
    float [][] points = new float [polygon.length][];
    for (int i = 0; i < polygon.length; i++) {
      points [i] = new float [] {(float)polygon [i][0],
          (float)(plane [0] + plane [1] * polygon [i][0] + plane [2] * polygon [i][1]), (float)polygon [i][1]};
    }
    mesh.addPolygon(points, material, 0, -1, 0);
  }

  /**
   * Returns a sentence about the headroom of a room, or <code>null</code> if no ceiling is above it.
   */
  String describeHeadroom(Room room) {
    double [] headroom = HomeRoofs.getHeadroom(this.home, HomeRoofs.get(this.home), room);
    if (headroom == null || headroom [3] <= 0) {
      return null;
    }
    double total = headroom [3] + headroom [4];
    return "headroom from " + format(headroom [0]) + " to " + format(headroom [1]) + " cm, "
        + format(headroom [2] / 10000) + " m2 of " + format(total / 10000) + " m2 ("
        + Math.round(headroom [2] * 100 / total) + " %) at least " + Math.round(HomeRoofs.STANDING_HEIGHT)
        + " cm high (7 ft)"
        + (headroom [4] > total * 0.02 ? ", " + format(headroom [4] / 10000) + " m2 without any ceiling" : "");
  }

  /**
   * Reports the headroom of rooms.
   */
  private void reportHeadroom(AssistantCommand command, List<String> notes) {
    List<Room> rooms = new ArrayList<Room>();
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof Room) {
        rooms.add((Room)item);
      }
    }
    boolean all = rooms.isEmpty();
    if (all) {
      rooms.addAll(this.home.getRooms());
    }
    StringBuilder text = new StringBuilder("Headroom (height of the ceiling above the floor: the underside of the roofs, "
        + "the flat part of a ceiling, the ceiling of the level):");
    int count = 0;
    List<HomeRoofs.Roof> roofs = HomeRoofs.get(this.home);
    for (Room room : rooms) {
      double [] headroom = HomeRoofs.getHeadroom(this.home, roofs, room);
      if (headroom == null || headroom [3] <= 0) {
        if (!all) {
          text.append("\n- ").append(this.executor.getId(room)).append(": no ceiling above it");
          count++;
        }
        continue;
      }
      String clearance = describeClearance(room, roofs);
      text.append("\n- ").append(this.executor.getId(room))
          .append(room.getName() != null ? " \"" + room.getName() + "\"" : "").append(": ");
      if (Math.abs(headroom [1] - headroom [0]) < 0.5 && Double.isNaN(HomeRoofs.getCeilingElevation(roofs,
              room.getXCenter(), room.getYCenter(), room.getLevel() != null ? room.getLevel().getElevation() : 0))) {
        // Without roof above, a room has the height of its ceiling
        text.append(format(headroom [0])).append(" cm high");
      } else {
        text.append(describeHeadroom(room));
      }
      text.append(clearance);
      count++;
    }
    notes.add(count > 0 ? text.toString() : "Headroom: this home has no room with a ceiling");
  }

  /**
   * Returns what is over the ceiling a room shows: the least distance from it to the underside of a
   * roof built by <code>add_roof</code> and to the underside of the floor of a room above.
   * @return a text that starts with a semicolon, or an empty one for a room without a ceiling of its own
   *         or with nothing over it
   */
  private String describeClearance(Room room, List<HomeRoofs.Roof> roofs) {
    double ceiling = HomeCeilingGaps.getOwnCeilingElevation(this.home, room);
    if (Double.isNaN(ceiling) || room.getPointCount() < 3) {
      return "";
    }
    if (HomeCeilingGaps.isLinedByRoof(room)) {
      // Its ceiling follows the roof: the flat part is under the slopes where they are higher than it
      return "; its ceiling follows the roof, flat at " + format(ceiling - (room.getLevel() != null ? room.getLevel().getElevation() : 0))
          + " cm where the slopes are higher";
    }
    java.awt.geom.Rectangle2D bounds = HomeDefects.getArea(room.getPoints()).getBounds2D();
    double step = Math.max(5, Math.max(bounds.getWidth(), bounds.getHeight()) / 60);
    double floor = room.getLevel() != null ? room.getLevel().getElevation() : 0;
    // {least distance, x, y} to a roof and to a floor
    double [] roofClearance = null;
    HomeRoofs.Roof closestRoof = null;
    double [] floorClearance = null;
    Room closestRoom = null;
    List<Room> roomsAbove = new ArrayList<Room>();
    for (Room other : this.home.getRooms()) {
      Level level = other.getLevel();
      if (other != room && level != null && level.isViewable() && other.isFloorVisible() && other.getPointCount() >= 3
          && level.getElevation() > floor + 1 && !HomeCeilingGaps.isCeilingOnly(other)
          && HomeDefects.getArea(other.getPoints()).getBounds2D().intersects(bounds)) {
        roomsAbove.add(other);
      }
    }
    for (double x = bounds.getMinX() + step / 2; x < bounds.getMaxX(); x += step) {
      for (double y = bounds.getMinY() + step / 2; y < bounds.getMaxY(); y += step) {
        if (!room.containsPoint((float)x, (float)y, 0)) {
          continue;
        }
        for (HomeRoofs.Roof roof : roofs) {
          double underside = roof.model.getGeometry().getCeilingHeight(x, y) + roof.elevation;
          if (!Double.isNaN(underside) && underside > floor && (roofClearance == null || underside - ceiling < roofClearance [0])) {
            roofClearance = new double [] {underside - ceiling, x, y};
            closestRoof = roof;
          }
        }
        for (Room other : roomsAbove) {
          double underside = other.getLevel().getElevation() - other.getLevel().getFloorThickness();
          if (underside > floor + 1 && (floorClearance == null || underside - ceiling < floorClearance [0])
              && other.containsPoint((float)x, (float)y, 0)) {
            floorClearance = new double [] {underside - ceiling, x, y};
            closestRoom = other;
          }
        }
      }
    }
    StringBuilder text = new StringBuilder();
    if (roofClearance != null && floorClearance != null && roofClearance [0] > floorClearance [0] + 1) {
      // The roof is over the rooms above
      roofClearance = null;
    }
    if (roofClearance != null) {
      text.append("; its ceiling at ").append(format(ceiling - floor)).append(" cm is ")
          .append(roofClearance [0] >= 0 ? format(roofClearance [0]) + " cm under" : format(-roofClearance [0]) + " cm ABOVE")
          .append(" the underside of the roof ").append(this.executor.getId(closestRoof.piece)).append(" where they are the closest, at (")
          .append(Math.round(roofClearance [1])).append(", ").append(Math.round(roofClearance [2])).append(")")
          .append(roofClearance [0] < 0 ? ": the roof comes through that ceiling" : "");
    }
    if (floorClearance != null) {
      text.append(roofClearance != null ? ", and " : "; its ceiling at " + format(ceiling - floor) + " cm is ")
          .append(floorClearance [0] >= 0 ? format(floorClearance [0]) + " cm under" : format(-floorClearance [0]) + " cm ABOVE")
          .append(" the underside of the floor of ").append(this.executor.getId(closestRoom))
          .append(closestRoom.getName() != null ? " \"" + closestRoom.getName() + "\"" : "")
          .append(floorClearance [0] < -0.5 ? ": that floor shows under the ceiling" : "");
    }
    return text.toString();
  }

  private static int countDormers(HomePieceOfFurniture roofPiece) {
    try {
      Object spec = JSONParser.parse(roofPiece.getProperty(ROOF_SPEC_PROPERTY));
      return spec instanceof Map ? AssistantRoofModel.create((Map<?, ?>)spec).getDormerCount() : 0;
    } catch (IOException ex) {
      return 0;
    } catch (IllegalArgumentException ex) {
      return 0;
    }
  }

  /**
   * Gives the walls under a roof the height of its underside, cutting them
   * where their top changes of slope, as under the peak of a gable.
   */
  private void fitWallsToRoof(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture roofPiece = getRoof(command, "fit_walls_to_roof", true);
    Object parsed = getRoofSpec(roofPiece);
    final AssistantRoofModel roof = AssistantRoofModel.create((Map<?, ?>)parsed);
    AssistantRoofGeometry geometry = roof.getGeometry();
    Level roofLevel = roofPiece.getLevel();
    float roofElevation = roofLevel != null ? roofLevel.getElevation() : 0;
    double [][] polygon = AssistantRoofGeometry.toDoubles(
        AssistantFurnitureBuilder.getPoints((Map<?, ?>)parsed, "points", 2).toArray(new float [0][]));

    // The walls given, or the outside walls of the highest level under the roof
    List<Wall> walls = new ArrayList<Wall>();
    boolean given = false;
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof Wall) {
        walls.add((Wall)item);
        given = true;
      }
    }
    if (!given) {
      boolean all = command.getBoolean("all", false);
      Level wallsLevel = null;
      for (int pass = 0; pass < 2 && walls.isEmpty(); pass++) {
        for (Wall wall : this.home.getWalls()) {
          Level level = wall.getLevel();
          float elevation = level != null ? level.getElevation() : 0;
          double middleX = (wall.getXStart() + wall.getXEnd()) / 2;
          double middleY = (wall.getYStart() + wall.getYEnd()) / 2;
          if (elevation > roofElevation + 1 || Double.isNaN(geometry.getUndersideHeight(middleX, middleY))) {
            continue;
          }
          if (pass == 0) {
            // The highest level that has walls under the roof
            if (wallsLevel == null || elevation > wallsLevel.getElevation()) {
              wallsLevel = level;
            }
          } else if (level == wallsLevel
                     && (all || getDistanceToEdges(polygon, middleX, middleY) <= wall.getThickness() / 2 + 6
                            && getDistanceToEdges(polygon, wall.getXStart(), wall.getYStart()) <= wall.getThickness() + 12
                            && getDistanceToEdges(polygon, wall.getXEnd(), wall.getYEnd()) <= wall.getThickness() + 12)) {
            walls.add(wall);
          }
        }
      }
    }
    // The walls of a taller part of the building beside the roof keep their height
    List<String> tallerWalls = new ArrayList<String>();
    // With "force", they are raised where the roof is above them, and lowered nowhere unless "lower" is given
    final List<Wall> raisedOnlyWalls = new ArrayList<Wall>();
    boolean lower = command.getBoolean("lower", false);
    // "raise_only" raises every wall where the roof is above it, and lowers none of them
    boolean raiseOnly = command.getBoolean("raise_only", false) && !lower;
    boolean force = command.getBoolean("force", false) || raiseOnly;
    if (raiseOnly) {
      raisedOnlyWalls.addAll(walls);
    } else if (!force || !lower) {
      HomeRoofs.Roof homeRoof = new HomeRoofs.Roof(roofPiece, roof, roofElevation);
      List<Wall> wallsAbove = null;
      for (java.util.Iterator<Wall> it = walls.iterator(); it.hasNext(); ) {
        Wall wall = it.next();
        if (HomeDefects.isWallBesideRoof(this.home, wall, homeRoof)) {
          if (wallsAbove == null) {
            wallsAbove = HomeRoofs.getWallsAbove(this.home, homeRoof);
          }
          if (wallsAbove.contains(wall)) {
            // Only a wall that the roof would lower
            if (force) {
              raisedOnlyWalls.add(wall);
            } else {
              tallerWalls.add(this.executor.getId(wall));
              it.remove();
            }
          }
        }
      }
      if (!tallerWalls.isEmpty()) {
        notes.add("fit_walls_to_roof left " + tallerWalls + " as " + (tallerWalls.size() == 1 ? "it is: it rises" : "they are: they rise")
            + " above the roof " + this.executor.getId(roofPiece) + " but " + (tallerWalls.size() == 1 ? "is a wall" : "are walls")
            + " of a taller part of the building beside it (a wall of the level above stands on "
            + (tallerWalls.size() == 1 ? "it" : "them") + ", " + (tallerWalls.size() == 1 ? "it closes" : "they close")
            + " a room whose ceiling is above the roof, or " + (tallerWalls.size() == 1 ? "it stands" : "they stand")
            + " under another roof): fitting " + (tallerWalls.size() == 1 ? "it" : "them") + " would cut "
            + (tallerWalls.size() == 1 ? "it" : "them") + " down to this roof. \"force\":true raises "
            + (tallerWalls.size() == 1 ? "it" : "them") + " where the roof is higher, as under a gable that goes above "
            + (tallerWalls.size() == 1 ? "it" : "them") + ", and lowers nothing; with \"lower\":true too, "
            + (tallerWalls.size() == 1 ? "it is" : "they are") + " cut down to the roof");
      }
    }
    if (walls.isEmpty()) {
      if (tallerWalls.isEmpty()) {
        notes.add("fit_walls_to_roof found no wall under the roof " + this.executor.getId(roofPiece)
            + ": give them with \"ids\", or \"all\":true for the inside walls too");
      }
      return;
    }

    // The roof as seen from under it, with its dormers and cross gables
    List<AssistantRoofGeometry.Cell> cells = geometry.getCeilingCells();
    // The pieces each wall is cut in: {t1, t2, height at t1, height at t2}
    final List<Wall> fittedWalls = new ArrayList<Wall>();
    final List<List<double []>> wallPieces = new ArrayList<List<double []>>();
    int skipped = 0;
    List<String> keptWalls = new ArrayList<String>();
    List<String> loweredWalls = new ArrayList<String>();
    for (Wall wall : walls) {
      if (wall.getArcExtent() != null && wall.getArcExtent() != 0 || wall.getLength() < 1) {
        skipped++;
        continue;
      }
      float wallElevation = wall.getLevel() != null ? wall.getLevel().getElevation() : 0;
      float currentHeight = wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight();
      float currentHeightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : currentHeight;
      // Measured a hair toward the inside of the roof: a wall along the front of a dormer or of a
      // cross gable stands on the line where the roof changes, and goes up to the gable
      double [] roofCenter = AssistantRoofGeometry.getCenter(polygon);
      double nudgeX = -(wall.getYEnd() - wall.getYStart()) / wall.getLength() * 0.5;
      double nudgeY = (wall.getXEnd() - wall.getXStart()) / wall.getLength() * 0.5;
      if (nudgeX * (roofCenter [0] - wall.getXStart()) + nudgeY * (roofCenter [1] - wall.getYStart()) < 0) {
        nudgeX = -nudgeX;
        nudgeY = -nudgeY;
      }
      List<double []> profile = AssistantRoofGeometry.getProfile(wall.getXStart() + nudgeX, wall.getYStart() + nudgeY,
          wall.getXEnd() + nudgeX, wall.getYEnd() + nudgeY, cells);
      List<double []> pieces = new ArrayList<double []>();
      double covered = 0;
      for (double [] piece : profile) {
        if (piece [0] > covered + 0.01) {
          // Out of the roof, the wall keeps its height
          pieces.add(new double [] {covered, piece [0], currentHeight + (currentHeightAtEnd - currentHeight) * covered,
              currentHeight + (currentHeightAtEnd - currentHeight) * piece [0]});
        }
        if (piece [1] > covered + 1E-6) {
          double start = Math.max(covered, piece [0]);
          double height1 = piece [2] + (piece [3] - piece [2]) * (start - piece [0]) / (piece [1] - piece [0]) - piece [4];
          double height2 = piece [3] - piece [4];
          pieces.add(new double [] {start, piece [1], height1 + roofElevation - wallElevation,
              height2 + roofElevation - wallElevation});
          covered = piece [1];
        }
      }
      if (pieces.isEmpty()) {
        skipped++;
        continue;
      }
      if (covered < 0.99) {
        pieces.add(new double [] {covered, 1, currentHeight + (currentHeightAtEnd - currentHeight) * covered, currentHeightAtEnd});
      } else {
        pieces.get(pieces.size() - 1) [1] = 1;
      }
      pieces.get(0) [0] = 0;
      if (raisedOnlyWalls.contains(wall)) {
        // A wall of a taller part of the building: raised where the roof is above it, lowered nowhere
        List<double []> raisedPieces = new ArrayList<double []>();
        boolean raised = false;
        for (double [] piece : pieces) {
          double current1 = currentHeight + (currentHeightAtEnd - currentHeight) * piece [0];
          double current2 = currentHeight + (currentHeightAtEnd - currentHeight) * piece [1];
          double rise1 = piece [2] - current1;
          double rise2 = piece [3] - current2;
          if (rise1 >= -0.05 && rise2 >= -0.05) {
            raised |= rise1 > 0.05 || rise2 > 0.05;
            raisedPieces.add(new double [] {piece [0], piece [1], Math.max(piece [2], current1), Math.max(piece [3], current2)});
          } else if (rise1 <= 0.05 && rise2 <= 0.05) {
            raisedPieces.add(new double [] {piece [0], piece [1], current1, current2});
          } else {
            // The roof crosses the top of the wall
            double cross = piece [0] + (piece [1] - piece [0]) * rise1 / (rise1 - rise2);
            double crossHeight = currentHeight + (currentHeightAtEnd - currentHeight) * cross;
            raisedPieces.add(new double [] {piece [0], cross, Math.max(piece [2], current1), crossHeight});
            raisedPieces.add(new double [] {cross, piece [1], crossHeight, Math.max(piece [3], current2)});
            raised = true;
          }
        }
        if (!raised) {
          keptWalls.add(this.executor.getId(wall));
          continue;
        }
        pieces = raisedPieces;
      } else {
        for (double [] piece : pieces) {
          if (piece [2] < currentHeight + (currentHeightAtEnd - currentHeight) * piece [0] - 1
              || piece [3] < currentHeight + (currentHeightAtEnd - currentHeight) * piece [1] - 1) {
            loweredWalls.add(this.executor.getId(wall));
            break;
          }
        }
      }
      // Pieces in line make one piece, and a short piece joins the one before
      for (int i = pieces.size() - 1; i > 0; i--) {
        double [] previous = pieces.get(i - 1);
        double [] piece = pieces.get(i);
        double length = (piece [1] - piece [0]) * wall.getLength();
        double previousLength = (previous [1] - previous [0]) * wall.getLength();
        double slope = (piece [3] - piece [2]) / Math.max(length, 1E-6);
        double previousSlope = (previous [3] - previous [2]) / Math.max(previousLength, 1E-6);
        if (length < 3 || previousLength < 3
            || Math.abs(piece [2] - previous [3]) < 0.5 && Math.abs(slope - previousSlope) < 0.002) {
          previous [1] = piece [1];
          previous [3] = piece [3];
          pieces.remove(i);
        }
      }
      boolean valid = pieces.size() <= 24;
      for (double [] piece : pieces) {
        valid &= piece [2] >= 1 && piece [3] >= 1 && AssistantCommandExecutor.sizeSane(piece [2])
            && AssistantCommandExecutor.sizeSane(piece [3]);
      }
      if (!valid) {
        skipped++;
        continue;
      }
      fittedWalls.add(wall);
      wallPieces.add(pieces);
    }
    if (!keptWalls.isEmpty()) {
      notes.add("fit_walls_to_roof left " + keptWalls + " as " + (keptWalls.size() == 1 ? "it is: this wall" : "they are: these walls")
          + (raiseOnly ? "" : " of a taller part of the building") + " " + (keptWalls.size() == 1 ? "rises" : "rise") + " above the roof "
          + this.executor.getId(roofPiece) + " all along, and " + (raiseOnly ? "\"raise_only\"" : "\"force\"") + " only raises such a wall "
          + "(\"lower\":true with \"force\":true cuts it down to the roof)");
    }
    if (fittedWalls.isEmpty()) {
      if (keptWalls.isEmpty() || skipped > 0) {
        notes.add("fit_walls_to_roof changed no wall: " + skipped + " round or uncovered walls were left as they are");
      }
      return;
    }

    // The new walls continue the cut ones
    final List<Wall> newWalls = new ArrayList<Wall>();
    final List<Wall []> chains = new ArrayList<Wall []>();
    final List<Selectable> modified = new ArrayList<Selectable>();
    for (int i = 0; i < fittedWalls.size(); i++) {
      Wall wall = fittedWalls.get(i);
      List<double []> pieces = wallPieces.get(i);
      Wall [] chain = new Wall [pieces.size()];
      chain [0] = wall;
      for (int j = 1; j < pieces.size(); j++) {
        chain [j] = (Wall)wall.duplicate();
        chain [j].setProperty(HomeItemIds.ID_PROPERTY, null);
        chain [j].setLevel(wall.getLevel());
        newWalls.add(chain [j]);
      }
      chains.add(chain);
      modified.add(wall);
      if (wall.getWallAtEnd() != null && !modified.contains(wall.getWallAtEnd())) {
        modified.add(wall.getWallAtEnd());
      }
    }
    // The walls joined to a cut wall will be joined to its last piece
    for (Wall other : this.home.getWalls()) {
      if (!modified.contains(other)
          && (fittedWalls.contains(other.getWallAtStart()) || fittedWalls.contains(other.getWallAtEnd()))) {
        modified.add(other);
      }
    }
    final List<Wall> homeWalls = new ArrayList<Wall>(this.home.getWalls());
    this.executor.postModification(modified, new Runnable() {
        public void run() {
          for (int i = 0; i < fittedWalls.size(); i++) {
            Wall wall = fittedWalls.get(i);
            List<double []> pieces = wallPieces.get(i);
            Wall [] chain = chains.get(i);
            float xStart = wall.getXStart();
            float yStart = wall.getYStart();
            float xEnd = wall.getXEnd();
            float yEnd = wall.getYEnd();
            Wall wallAtEnd = wall.getWallAtEnd();
            String [] bands = {wall.getProperty(WallFinishBands.LEFT_SIDE_PROPERTY),
                wall.getProperty(WallFinishBands.RIGHT_SIDE_PROPERTY)};
            // The walls that join the end of this wall, with the end they join it by
            List<Wall> joinedByStart = new ArrayList<Wall>();
            List<Wall> joinedByEnd = new ArrayList<Wall>();
            if (chain.length > 1) {
              for (Wall other : homeWalls) {
                if (other != wall) {
                  if (other.getWallAtStart() == wall
                      && Math.hypot(other.getXStart() - xEnd, other.getYStart() - yEnd) < 1) {
                    joinedByStart.add(other);
                  }
                  if (other.getWallAtEnd() == wall
                      && Math.hypot(other.getXEnd() - xEnd, other.getYEnd() - yEnd) < 1) {
                    joinedByEnd.add(other);
                  }
                }
              }
            }
            for (int j = 0; j < chain.length; j++) {
              double [] piece = pieces.get(j);
              Wall part = chain [j];
              part.setXStart((float)(xStart + (xEnd - xStart) * piece [0]));
              part.setYStart((float)(yStart + (yEnd - yStart) * piece [0]));
              part.setXEnd((float)(xStart + (xEnd - xStart) * piece [1]));
              part.setYEnd((float)(yStart + (yEnd - yStart) * piece [1]));
              part.setHeight((float)piece [2]);
              part.setHeightAtEnd(Math.abs(piece [3] - piece [2]) < 0.05 ? null : Float.valueOf((float)piece [3]));
              if (chain.length > 1) {
                // A band of finish whose top slopes keeps its line
                WallFinishBands.setPartBands(part, bands, piece [0], piece [1]);
              }
              if (j > 0) {
                part.setWallAtStart(chain [j - 1]);
                chain [j - 1].setWallAtEnd(part);
              }
            }
            if (chain.length > 1) {
              Wall last = chain [chain.length - 1];
              for (Wall other : joinedByStart) {
                other.setWallAtStart(last);
              }
              for (Wall other : joinedByEnd) {
                other.setWallAtEnd(last);
              }
              last.setWallAtEnd(wallAtEnd);
            }
          }
        }
      });
    if (!newWalls.isEmpty()) {
      // New walls go to the selected level: each one is added at the level of the wall it continues
      Level selectedLevel = this.home.getSelectedLevel();
      List<Level> wallLevels = new ArrayList<Level>();
      for (Wall wall : newWalls) {
        if (!wallLevels.contains(wall.getLevel())) {
          wallLevels.add(wall.getLevel());
        }
      }
      for (Level wallLevel : wallLevels) {
        List<Wall> levelWalls = new ArrayList<Wall>();
        for (Wall wall : newWalls) {
          if (wall.getLevel() == wallLevel) {
            levelWalls.add(wall);
          }
        }
        if (wallLevel != null && wallLevel != this.home.getSelectedLevel()) {
          this.home.setSelectedLevel(wallLevel);
        }
        this.homeController.getPlanController().addWalls(levelWalls);
        for (Wall wall : levelWalls) {
          if (wall.getLevel() != wallLevel) {
            wall.setLevel(wallLevel);
          }
        }
      }
      if (this.home.getSelectedLevel() != selectedLevel && selectedLevel != null) {
        this.home.setSelectedLevel(selectedLevel);
      }
      tally [3] += newWalls.size();
    }
    tally [4] += fittedWalls.size();
    int sloped = 0;
    int cut = 0;
    StringBuilder ids = new StringBuilder();
    for (int i = 0; i < fittedWalls.size(); i++) {
      Wall [] chain = chains.get(i);
      cut += chain.length > 1 ? 1 : 0;
      for (Wall wall : chain) {
        sloped += wall.getHeightAtEnd() != null ? 1 : 0;
      }
      if (i < 12) {
        ids.append(ids.length() > 0 ? ", " : "").append(this.executor.getId(chain [0]));
        for (int j = 1; j < chain.length; j++) {
          ids.append('+').append(this.executor.getId(chain [j]));
        }
      }
    }
    notes.add("Fitted " + fittedWalls.size() + (fittedWalls.size() == 1 ? " wall" : " walls") + " to the underside of the roof "
        + this.executor.getId(roofPiece) + " (" + ids + (fittedWalls.size() > 12 ? "..." : "") + "): "
        + sloped + (sloped == 1 ? " wall has" : " walls have") + " a sloped top"
        + (cut > 0 ? ", " + cut + (cut == 1 ? " wall was" : " walls were") + " cut where the slope changes, as under the peak of a gable ("
            + newWalls.size() + (newWalls.size() == 1 ? " wall" : " walls") + " added)" : "")
        + (skipped > 0 ? "; " + skipped + " round or uncovered walls were left as they are" : "")
        + (loweredWalls.isEmpty() ? "" : "; " + loweredWalls + (loweredWalls.size() == 1 ? " was" : " were") + " lowered")
        + (raisedOnlyWalls.isEmpty() ? "" : raiseOnly ? "; the walls were only raised where the roof is above them"
            : "; the walls of a taller part of the building were only raised where the roof is above them")
        + (HomeRoofs.isAutoRoof(roofPiece)
            ? ". This roof was built by auto_roof and is full under its top: the walls go up to 1 cm under that top"
            : ". Walls under a dormer or a cross gable go up to its roof. The roof was built with gable walls of its own: build it with \"gable_walls\":false to show these walls instead"));
  }

  private static double getDistanceToEdges(double [][] polygon, double x, double y) {
    double distance = Double.MAX_VALUE;
    for (int i = 0; i < polygon.length; i++) {
      double [] point = polygon [i];
      double [] next = polygon [(i + 1) % polygon.length];
      distance = Math.min(distance, java.awt.geom.Line2D.ptSegDist(point [0], point [1], next [0], next [1], x, y));
    }
    return distance;
  }

  /**
   * Returns the height above the elevation 0 of what someone stands on outdoors at a point of
   * the plan: the ground built by <code>set_terrain</code>, or the floor of a room that isn't much
   * higher, or 0.
   */
  float getStandingHeight(float x, float y) {
    Float terrain = getTerrainHeight(x, y);
    float height = terrain != null ? terrain : 0;
    Float floor = null;
    for (Room room : this.home.getRooms()) {
      float elevation = room.getLevel() != null ? room.getLevel().getElevation() : 0;
      // A terrace or a porch, not the floor of the storey above
      if (room.isFloorVisible() && elevation <= height + 150 && (floor == null || elevation < floor)
          && room.containsPoint(x, y, 0)) {
        floor = elevation;
      }
    }
    return floor != null ? Math.max(floor, terrain != null ? Math.min(terrain, floor) : floor) : height;
  }

  // ---- Furniture made of parts ----

  @SuppressWarnings("unchecked")
  private void modifyFurnitureParts(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    HomePieceOfFurniture piece = null;
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof HomePieceOfFurniture && piece == null) {
        piece = (HomePieceOfFurniture)item;
      }
    }
    if (piece == null) {
      throw new IOException("give the piece with \"id\":\"F#\"");
    }
    String partsProperty = piece.getProperty(PARTS_PROPERTY);
    Object parsed = partsProperty != null ? JSONParser.parse(partsProperty) : null;
    if (!(parsed instanceof List)) {
      throw new IOException(this.executor.getId(piece) + " \"" + piece.getName()
          + "\" wasn't built by create_furniture, or was built by a version that didn't keep its parts");
    }
    List<Object> parts = new ArrayList<Object>((List<Object>)parsed);
    Map<String, Object> parameters = command.getParameters();
    if (parameters.get("parts") instanceof List) {
      parts = new ArrayList<Object>((List<Object>)parameters.get("parts"));
    }
    int changed = 0;
    if (parameters.get("set") instanceof List) {
      for (Object item : (List<?>)parameters.get("set")) {
        if (!(item instanceof Map) || !(((Map<?, ?>)item).get("index") instanceof Number)) {
          throw new IOException("each item of \"set\" needs the \"index\" of a part (1 for the first one) and the values to change");
        }
        int index = ((Number)((Map<?, ?>)item).get("index")).intValue();
        if (index < 1 || index > parts.size() || !(parts.get(index - 1) instanceof Map)) {
          throw new IOException("there is no part " + index + ": the piece has " + parts.size() + " parts");
        }
        Map<String, Object> part = new LinkedHashMap<String, Object>((Map<String, Object>)parts.get(index - 1));
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)item).entrySet()) {
          if (!"index".equals(entry.getKey())) {
            if (entry.getValue() == null) {
              part.remove(String.valueOf(entry.getKey()));
            } else {
              part.put(String.valueOf(entry.getKey()), entry.getValue());
            }
          }
        }
        parts.set(index - 1, part);
        changed++;
      }
    }
    int removed = 0;
    if (parameters.get("remove") instanceof List) {
      List<Integer> indices = new ArrayList<Integer>();
      for (Object index : (List<?>)parameters.get("remove")) {
        if (!(index instanceof Number) || ((Number)index).intValue() < 1 || ((Number)index).intValue() > parts.size()) {
          throw new IOException("\"remove\" lists the indices of parts between 1 and " + parts.size());
        }
        if (!indices.contains(((Number)index).intValue())) {
          indices.add(((Number)index).intValue());
        }
      }
      Collections.sort(indices);
      for (int i = indices.size() - 1; i >= 0; i--) {
        parts.remove(indices.get(i) - 1);
        removed++;
      }
    }
    int added = 0;
    if (parameters.get("add") instanceof List) {
      for (Object part : (List<?>)parameters.get("add")) {
        if (part instanceof Map) {
          parts.add(part);
          added++;
        }
      }
    }
    if (changed + removed + added == 0 && !(parameters.get("parts") instanceof List)) {
      throw new IOException("give \"set\":[{\"index\":1,...}], \"add\":[{...}], \"remove\":[2] or all the \"parts\"");
    }
    List<String> partNotes = new ArrayList<String>();
    AssistantGeneratedModel model = AssistantFurnitureBuilder.build(parts, partNotes, getTextureFinder());
    float [] bounds = model.getBounds();
    // The parts that didn't change stay at their place in the home
    float x = piece.getX();
    float y = piece.getY();
    float elevation = piece.getElevation();
    String [] oldBounds = piece.getProperty(PARTS_BOUNDS_PROPERTY) != null
        ? piece.getProperty(PARTS_BOUNDS_PROPERTY).split(",") : new String [0];
    if (oldBounds.length == 6) {
      try {
        double dx = (bounds [0] + bounds [3]) / 2 - (Float.parseFloat(oldBounds [0]) + Float.parseFloat(oldBounds [3])) / 2;
        double dy = (bounds [2] + bounds [5]) / 2 - (Float.parseFloat(oldBounds [2]) + Float.parseFloat(oldBounds [5])) / 2;
        if (piece.isModelMirrored()) {
          dx = -dx;
        }
        double cos = Math.cos(piece.getAngle());
        double sin = Math.sin(piece.getAngle());
        x += (float)(dx * cos - dy * sin);
        y += (float)(dx * sin + dy * cos);
        elevation += bounds [1] - Float.parseFloat(oldBounds [1]);
      } catch (NumberFormatException ex) {
        // Keep the place of the piece
      }
    }
    Map<String, String> properties = new LinkedHashMap<String, String>();
    properties.put(PARTS_PROPERTY, toJson(parts));
    properties.put(PARTS_BOUNDS_PROPERTY, formatBounds(bounds));
    properties.put(AssistantFinishes.PROPERTY, model.getFinishes());
    replaceModel(piece, model, x, y, elevation, properties);
    tally [4]++;
    StringBuilder note = new StringBuilder("Rebuilt " + this.executor.getId(piece) + " \"" + piece.getName() + "\" with "
        + parts.size() + (parts.size() == 1 ? " part" : " parts") + " (" + changed + " changed, " + added + " added, "
        + removed + " removed): " + format(model.getWidth()) + " x " + format(model.getDepth()) + " x "
        + format(model.getHeight()) + " cm (width x depth x height)");
    for (String partNote : partNotes) {
      note.append("; ").append(partNote);
    }
    notes.add(note.toString());
  }

  static String formatBounds(float [] bounds) {
    StringBuilder text = new StringBuilder();
    for (float bound : bounds) {
      text.append(text.length() > 0 ? "," : "").append(bound);
    }
    return text.toString();
  }

  // ---- JSON ----

  /**
   * Returns the JSON text of maps, lists, strings, numbers and booleans.
   */
  static String toJson(Object value) {
    StringBuilder json = new StringBuilder();
    writeJson(json, value);
    return json.toString();
  }

  private static void writeJson(StringBuilder json, Object value) {
    if (value instanceof Map) {
      json.append('{');
      boolean first = true;
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)value).entrySet()) {
        if (!first) {
          json.append(',');
        }
        first = false;
        writeJson(json, String.valueOf(entry.getKey()));
        json.append(':');
        writeJson(json, entry.getValue());
      }
      json.append('}');
    } else if (value instanceof List) {
      json.append('[');
      boolean first = true;
      for (Object item : (List<?>)value) {
        if (!first) {
          json.append(',');
        }
        first = false;
        writeJson(json, item);
      }
      json.append(']');
    } else if (value instanceof Number) {
      double number = ((Number)value).doubleValue();
      if (Double.isNaN(number) || Double.isInfinite(number)) {
        json.append("null");
      } else if (number == Math.rint(number) && Math.abs(number) < 1E15) {
        json.append((long)number);
      } else {
        json.append(String.format(Locale.US, "%.4f", number).replaceAll("0+$", "").replaceAll("\\.$", ""));
      }
    } else if (value instanceof Boolean) {
      json.append(value);
    } else if (value == null) {
      json.append("null");
    } else {
      json.append('"');
      String text = value.toString();
      for (int i = 0; i < text.length(); i++) {
        char c = text.charAt(i);
        if (c == '"' || c == '\\') {
          json.append('\\').append(c);
        } else if (c == '\n') {
          json.append("\\n");
        } else if (c == '\r') {
          json.append("\\r");
        } else if (c == '\t') {
          json.append("\\t");
        } else if (c < 0x20 || c > 0x7E) {
          json.append(String.format("\\u%04x", (int)c));
        } else {
          json.append(c);
        }
      }
      json.append('"');
    }
  }
}

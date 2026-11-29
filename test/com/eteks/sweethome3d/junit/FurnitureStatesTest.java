/*
 * FurnitureStatesTest.java 29 nov. 2026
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
package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeMaterial;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Transformation;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.URLContent;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeFurnitureStates;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the states of furniture: the side of a piece that stays in place when its size changes,
 * the commands that add and change states with their undo, the poses of models with hinges, the file of
 * a home read back, by this program and after a program that doesn't know states saved it, and the
 * furniture libraries.
 * @author Sweet Home 3D contributors
 */
public class FurnitureStatesTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private File                     folder;
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.folder = File.createTempFile("furniture-states", "");
    this.folder.delete();
    assertTrue(this.folder.mkdir());
    this.home = new Home(250);
    this.preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
    this.executor.setModelInspector(new HingedModelInspector());
  }

  @After
  public void tearDown() {
    File [] files = this.folder.listFiles();
    if (files != null) {
      for (File file : files) {
        file.delete();
      }
    }
    this.folder.delete();
    Locale.setDefault(this.previousLocale);
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  /**
   * A model with two hinges: the first one moves a footrest that makes the model up to 65 units deeper
   * toward its front at 90 degrees, the second one a back that makes it up to 20 units lower at 90 degrees.
   * The transformation of a hinge keeps its angle in the last number of its first row.
   */
  private static class HingedModelInspector implements AssistantCommandExecutor.ModelInspector {
    public List<String> getMaterialNames(Content model) {
      return Arrays.asList("fabric");
    }

    public AssistantCommandExecutor.ModelOpening getOpening(Content model, float [][] modelRotation,
                                                             Transformation [] currentTransformations, float angle) {
      throw new UnsupportedOperationException();
    }

    private static float getAngle(Transformation [] transformations, int hinge) {
      if (transformations != null) {
        for (Transformation transformation : transformations) {
          if (transformation.getName().equals("sweethome3d_hinge_" + hinge)) {
            return transformation.getMatrix() [0][3];
          }
        }
      }
      return 0;
    }

    private static float [] getBounds(float footrest, float back) {
      return new float [] {0, 0, 0, 200, 100 - 20 * Math.abs(back) / 90, 100 + 65 * Math.abs(footrest) / 90};
    }

    @Override
    public List<AssistantCommandExecutor.ModelJoint> getJoints(Content model, float [][] modelRotation,
                                                               Transformation [] currentTransformations) {
      List<AssistantCommandExecutor.ModelJoint> joints = new ArrayList<AssistantCommandExecutor.ModelJoint>();
      joints.add(new AssistantCommandExecutor.ModelJoint("hinge_1", getAngle(currentTransformations, 1)));
      joints.add(new AssistantCommandExecutor.ModelJoint("hinge_2", getAngle(currentTransformations, 2)));
      return joints;
    }

    @Override
    public AssistantCommandExecutor.ModelPose getPose(Content model, float [][] modelRotation,
                                                      Transformation [] currentTransformations, Map<String, Float> joints) {
      AssistantCommandExecutor.ModelPose pose = new AssistantCommandExecutor.ModelPose();
      pose.hingeCount = 2;
      pose.restBounds = getBounds(0, 0);
      float [] angles = {getAngle(currentTransformations, 1), getAngle(currentTransformations, 2)};
      pose.currentBounds = getBounds(angles [0], angles [1]);
      for (Map.Entry<String, Float> joint : joints.entrySet()) {
        if (joint.getKey().equals("hinge_1")) {
          angles [0] = joint.getValue().floatValue();
        } else if (joint.getKey().equals("hinge_2")) {
          angles [1] = joint.getValue().floatValue();
        } else {
          pose.unknownJoints.add(joint.getKey());
        }
      }
      List<Transformation> transformations = new ArrayList<Transformation>();
      for (int i = 0; i < 2; i++) {
        if (angles [i] != 0) {
          transformations.add(new Transformation("sweethome3d_hinge_" + (i + 1),
              new float [][] {{1, 0, 0, angles [i]}, {0, 1, 0, 0}, {0, 0, 1, 0}}));
        }
        pose.joints.add(new AssistantCommandExecutor.ModelJoint("hinge_" + (i + 1), angles [i]));
      }
      pose.transformations = transformations.isEmpty() ? null : transformations.toArray(new Transformation [transformations.size()]);
      pose.newBounds = getBounds(angles [0], angles [1]);
      return pose;
    }
  }

  private String run(String commands) {
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  private String path(File file) {
    return file.getPath().replace("\\", "\\\\");
  }

  private static HomePieceOfFurniture getPiece(Home home, String name) {
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (name.equals(piece.getName())) {
        return piece;
      }
    }
    return null;
  }

  private String id(HomePieceOfFurniture piece) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(piece);
  }

  /**
   * Writes the model of a box, its width along x, its depth along z and its height along y.
   */
  private File createBox(String name, float width, float depth, float height) throws IOException {
    StringBuilder obj = new StringBuilder("mtllib " + name + ".mtl\nusemtl fabric\n");
    for (int i = 0; i < 8; i++) {
      obj.append("v ").append((i & 1) == 0 ? -width / 2 : width / 2).append(' ').append((i & 2) == 0 ? 0 : height).append(' ')
          .append((i & 4) == 0 ? -depth / 2 : depth / 2).append('\n');
    }
    obj.append("f 1 3 4 2\nf 5 6 8 7\nf 1 2 6 5\nf 3 7 8 4\nf 1 5 7 3\nf 2 4 8 6\n");
    File file = new File(this.folder, name + ".obj");
    FileOutputStream out = new FileOutputStream(file);
    try {
      out.write(obj.toString().getBytes("ISO-8859-1"));
    } finally {
      out.close();
    }
    out = new FileOutputStream(new File(this.folder, name + ".mtl"));
    try {
      out.write("newmtl fabric\nKd 0.5 0.3 0.2\n".getBytes("ISO-8859-1"));
    } finally {
      out.close();
    }
    return file;
  }

  /**
   * Adds a recliner 200 x 100 x 100 cm at (500, 300), read from a model file, and returns it.
   */
  private HomePieceOfFurniture importRecliner(float angle) throws IOException {
    File closed = createBox("closed", 200, 100, 100);
    String summary = run("{\"action\":\"import_furniture\",\"path\":\"" + path(closed) + "\",\"name\":\"Recliner\","
        + "\"x\":500,\"y\":300,\"angle\":" + angle + ",\"width\":200,\"target_triangles\":1000,\"tags\":[\"seat\"]}");
    HomePieceOfFurniture piece = getPiece(this.home, "Recliner");
    assertNotNull(summary, piece);
    assertEquals(summary, 100, piece.getDepth(), 0.01f);
    return piece;
  }

  private static float [] getSide(HomePieceOfFurniture piece, String side) {
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    // Toward the right and toward the front of the piece
    double right = "left".equals(side) ? -piece.getWidth() / 2 : "right".equals(side) ? piece.getWidth() / 2 : 0;
    double front = "back".equals(side) ? -piece.getDepth() / 2 : "front".equals(side) ? piece.getDepth() / 2 : 0;
    return new float [] {(float)(piece.getX() + right * cos - front * sin), (float)(piece.getY() + right * sin + front * cos)};
  }

  /**
   * The side told by the anchor of a state keeps its place at any angle, the other sides moving.
   */
  @Test
  public void testAnchorKeepsSideInPlace() {
    Content content = new URLContent(FurnitureStatesTest.class.getResource("resources/test.obj"));
    for (String anchor : HomeFurnitureStates.ANCHORS) {
      for (float degrees : new float [] {0, 90, 37, 180, -125}) {
        HomePieceOfFurniture piece = new HomePieceOfFurniture(new CatalogPieceOfFurniture("Seat", content, content, 200, 100, 100, true, false));
        piece.setX(500);
        piece.setY(300);
        piece.setAngle((float)Math.toRadians(degrees));
        HomeFurnitureStates.State open = HomeFurnitureStates.capture(piece, HomeFurnitureStates.KIND_POSE);
        open.width = 240;
        open.depth = 165;
        open.anchor = anchor;
        HomeFurnitureStates.addState(piece, "open", open, "closed");
        assertEquals(Arrays.asList("closed", "open"), HomeFurnitureStates.getStateNames(piece));
        assertEquals("closed", HomeFurnitureStates.getCurrentState(piece));
        float [] sideBefore = getSide(piece, anchor);
        assertTrue(HomeFurnitureStates.setState(piece, "open"));
        assertEquals(240, piece.getWidth(), 0.001f);
        assertEquals(165, piece.getDepth(), 0.001f);
        float [] sideAfter = getSide(piece, anchor);
        assertEquals(anchor + " at " + degrees, sideBefore [0], sideAfter [0], 0.01f);
        assertEquals(anchor + " at " + degrees, sideBefore [1], sideAfter [1], 0.01f);
        if (!"center".equals(anchor)) {
          assertTrue(anchor + " at " + degrees, Math.hypot(piece.getX() - 500, piece.getY() - 300) > 15);
        }
        // Back to the first state, which has no anchor of its own: the same side stays in place, and the piece is where it was
        assertTrue(HomeFurnitureStates.setState(piece, "closed"));
        assertEquals(500, piece.getX(), 0.01f);
        assertEquals(300, piece.getY(), 0.01f);
        assertEquals(200, piece.getWidth(), 0.001f);
        assertEquals(100, piece.getDepth(), 0.001f);
      }
    }
    // A recliner against a wall behind it grows toward its front: down the plan when its angle is 0
    float [] shift = HomeFurnitureStates.getAnchorShift("back", 0, 65);
    assertEquals(0, shift [0], 0);
    assertEquals(32.5f, shift [1], 0);
  }

  /**
   * A state made of another model: the piece keeps its id, its name, its tags, its level and its back,
   * undo and redo give back its size, its place and its model.
   */
  @Test
  public void testModelStateWithUndo() throws IOException {
    HomePieceOfFurniture piece = importRecliner(90);
    String id = id(piece);
    Content closedModel = piece.getModel();
    File reclined = createBox("reclined", 200, 165, 80);
    String summary = run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"reclined\",\"model\":\"" + path(reclined)
        + "\",\"width\":200,\"target_triangles\":1000,\"anchor\":\"back\",\"current_name\":\"closed\"}");
    assertTrue(summary, summary.contains("Added the state \"reclined\""));
    assertTrue(summary, summary.contains("200 x 165 x 80 cm"));
    assertEquals(Arrays.asList("closed", "reclined"), HomeFurnitureStates.getStateNames(piece));
    assertEquals("closed", HomeFurnitureStates.getCurrentState(piece));
    // Adding a state changes nothing in what the piece shows
    assertEquals(closedModel, piece.getModel());
    assertEquals(100, piece.getDepth(), 0.01f);

    float [] back = getSide(piece, "back");
    summary = run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"reclined\"}");
    assertTrue(summary, summary.contains("from \"closed\" to \"reclined\""));
    assertTrue(summary, summary.contains("200 x 165 x 80 cm"));
    assertEquals("reclined", HomeFurnitureStates.getCurrentState(piece));
    assertFalse(closedModel.equals(piece.getModel()));
    assertEquals(165, piece.getDepth(), 0.01f);
    assertEquals(80, piece.getHeight(), 0.01f);
    assertEquals(back [0], getSide(piece, "back") [0], 0.01f);
    assertEquals(back [1], getSide(piece, "back") [1], 0.01f);
    // At 90 degrees the front of the piece is toward the left of the plan
    assertEquals(500 - 32.5f, piece.getX(), 0.01f);
    assertEquals(300, piece.getY(), 0.01f);
    assertEquals(id, id(piece));
    assertEquals("Recliner", piece.getName());
    assertEquals("seat", piece.getProperty("tags"));
    assertEquals((float)Math.toRadians(90), piece.getAngle(), 1E-5f);
    Content reclinedModel = piece.getModel();

    this.homeController.undo();
    assertEquals("closed", HomeFurnitureStates.getCurrentState(piece));
    assertEquals(closedModel, piece.getModel());
    assertEquals(100, piece.getDepth(), 0.01f);
    assertEquals(100, piece.getHeight(), 0.01f);
    assertEquals(500, piece.getX(), 0.01f);
    this.homeController.redo();
    assertEquals("reclined", HomeFurnitureStates.getCurrentState(piece));
    assertEquals(reclinedModel, piece.getModel());
    assertEquals(165, piece.getDepth(), 0.01f);
    assertEquals(500 - 32.5f, piece.getX(), 0.01f);

    // What changes in a piece stays in the state it is in
    piece.setModelMaterials(new HomeMaterial [] {new HomeMaterial("fabric", Integer.valueOf(0xFF336699), null, null)});
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"closed\"}");
    assertEquals(closedModel, piece.getModel());
    assertNull(piece.getModelMaterials());
    assertEquals(500, piece.getX(), 0.01f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"RECLINED\"}");
    assertNotNull(piece.getModelMaterials());
    assertEquals(Integer.valueOf(0xFF336699), piece.getModelMaterials() [0].getColor());

    // The states of a piece are told by describe_item, and unknown states by set_state
    summary = run("{\"action\":\"describe_item\",\"id\":\"" + id + "\"}");
    assertTrue(summary, summary.contains("states: closed (another model, 200 x 100 x 100 cm), reclined (current)"));
    assertFalse(summary, summary.contains("com.eteks.sweethome3d.state"));
    summary = run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"bed\"}");
    assertTrue(summary, summary.contains("No state \"bed\""));
    assertTrue(summary, summary.contains("[closed, reclined]"));

    // Renamed, then removed: the piece keeps the shape it shows
    summary = run("{\"action\":\"rename_state\",\"id\":\"" + id + "\",\"state\":\"reclined\",\"new_name\":\"open\"}");
    assertEquals(summary, Arrays.asList("closed", "open"), HomeFurnitureStates.getStateNames(piece));
    assertEquals("open", HomeFurnitureStates.getCurrentState(piece));
    summary = run("{\"action\":\"remove_state\",\"id\":\"" + id + "\",\"state\":\"closed\"}");
    assertTrue(summary, summary.contains("has no states any more"));
    assertTrue(HomeFurnitureStates.getStateNames(piece).isEmpty());
    assertEquals(reclinedModel, piece.getModel());
    for (String name : piece.getPropertyNames()) {
      assertFalse(name, name.startsWith("com.eteks.sweethome3d.state"));
    }
    this.homeController.undo();
    assertEquals(Arrays.asList("closed", "open"), HomeFurnitureStates.getStateNames(piece));
  }

  /**
   * Two hinges set to two different angles are at these angles, and a pose kept as a state comes back.
   */
  @Test
  public void testJointsAndPoseStates() throws IOException {
    HomePieceOfFurniture piece = importRecliner(0);
    String id = id(piece);
    String summary = run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"joint_names\":{\"footrest\":\"hinge_1\",\"back\":2}}");
    assertTrue(summary, summary.contains("footrest=hinge_1"));
    summary = run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"footrest\":90,\"back\":25}}");
    assertTrue(summary, summary.contains("hinge_1 (footrest) 90 deg, hinge_2 (back) 25 deg"));
    Transformation [] transformations = piece.getModelTransformations();
    assertEquals(2, transformations.length);
    assertEquals(90, transformations [0].getMatrix() [0][3], 0);
    assertEquals(25, transformations [1].getMatrix() [0][3], 0);
    // The box of the piece follows its model: 65 cm deeper toward its front, a little lower
    assertEquals(165, piece.getDepth(), 0.01f);
    assertEquals(100 - 20 * 25 / 90f, piece.getHeight(), 0.01f);
    assertEquals(300 + 32.5f, piece.getY(), 0.01f);
    summary = run("{\"action\":\"describe_item\",\"id\":\"" + id + "\"}");
    assertTrue(summary, summary.contains("joints (set_joints): hinge_1 (footrest) 90 deg, hinge_2 (back) 25 deg"));
    // One hinge changed, the other one keeps its angle
    summary = run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"2\":0}}");
    assertTrue(summary, summary.contains("hinge_1 (footrest) 90 deg, hinge_2 (back) 0 deg"));
    assertEquals(1, piece.getModelTransformations().length);
    summary = run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"armrest\":10}}");
    assertTrue(summary, summary.contains("has no joint [armrest]"));
    this.homeController.undo();
    assertEquals(2, piece.getModelTransformations().length);
    run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"1\":0,\"2\":0}}");
    assertNull(piece.getModelTransformations());
    assertEquals(100, piece.getDepth(), 0.01f);
    assertEquals(300, piece.getY(), 0.01f);

    // A pose kept under a name: the piece doesn't change until it takes this state
    summary = run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"reclined\",\"hinges\":{\"footrest\":90,\"back\":25},"
        + "\"current_name\":\"closed\"}");
    assertTrue(summary, summary.contains("a pose with hinge_1 (footrest) 90 deg, hinge_2 (back) 25 deg"));
    assertNull(piece.getModelTransformations());
    assertEquals(100, piece.getDepth(), 0.01f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"reclined\"}");
    assertEquals(2, piece.getModelTransformations().length);
    assertEquals(25, piece.getModelTransformations() [1].getMatrix() [0][3], 0);
    assertEquals(165, piece.getDepth(), 0.01f);
    assertEquals(300 + 32.5f, piece.getY(), 0.01f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"closed\"}");
    assertNull(piece.getModelTransformations());
    assertEquals(100, piece.getDepth(), 0.01f);
    assertEquals(300, piece.getY(), 0.01f);
    assertEquals(100, piece.getHeight(), 0.01f);
    // A piece posed by hand keeps that pose under a name: the state it was in keeps its own shape
    run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"1\":30}}");
    summary = run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"feet_up\",\"switch\":true}");
    assertTrue(summary, summary.contains("as its state \"feet_up\""));
    assertEquals(Arrays.asList("closed", "reclined", "feet_up"), HomeFurnitureStates.getStateNames(piece));
    assertEquals("feet_up", HomeFurnitureStates.getCurrentState(piece));
    assertEquals(30, piece.getModelTransformations() [0].getMatrix() [0][3], 0);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"reclined\"}");
    assertEquals(90, piece.getModelTransformations() [0].getMatrix() [0][3], 0);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"feet_up\"}");
    assertEquals(30, piece.getModelTransformations() [0].getMatrix() [0][3], 0);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id + "\"],\"state\":\"closed\"}");
    assertNull(piece.getModelTransformations());
    assertEquals(300, piece.getY(), 0.01f);
    // The models of the two poses are the one of the piece: no content is stored for them
    for (String name : piece.getPropertyNames()) {
      assertFalse(name, piece.isContentProperty(name));
    }
  }

  private static String readEntry(File file, String entryName) throws IOException {
    ZipFile zip = new ZipFile(file);
    try {
      ZipEntry entry = zip.getEntry(entryName);
      InputStream in = zip.getInputStream(entry);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte [] buffer = new byte [8192];
      int size;
      while ((size = in.read(buffer)) != -1) {
        out.write(buffer, 0, size);
      }
      return new String(out.toByteArray(), "UTF-8");
    } finally {
      zip.close();
    }
  }

  /**
   * The states of a piece come back from the file of a home, also after a program that knows nothing
   * of states read this file and saved it again; a state whose model was lost is removed and told.
   */
  @Test
  public void testStatesInHomeFile() throws Exception {
    HomePieceOfFurniture piece = importRecliner(0);
    String id = id(piece);
    File reclined = createBox("reclined", 200, 165, 80);
    run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"reclined\",\"model\":\"" + path(reclined)
        + "\",\"width\":200,\"target_triangles\":1000,\"anchor\":\"back\",\"current_name\":\"closed\"}");
    run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"half\",\"hinges\":{\"1\":45}}");
    assertEquals(Arrays.asList("closed", "reclined", "half"), HomeFurnitureStates.getStateNames(piece));

    File file = new File(this.folder, "states.sh3d");
    new HomeFileRecorder(0, false, null, false, true).writeHome(this.home, file.getPath());
    // The file tells the model of the state shown as the model of the piece, and the other models as contents
    String xml = readEntry(file, "Home.xml");
    xml = xml.replace('\'', '"');
    assertTrue(xml, xml.contains("name=\"com.eteks.sweethome3d.states\" value=\"closed,reclined,half\""));
    assertTrue(xml, xml.matches("(?s).*<property name=\"com.eteks.sweethome3d.state.reclined.model\" value=\"[^\"]+\" type=\"CONTENT\"/>.*"));
    assertTrue(xml, xml.matches("(?s).*<pieceOfFurniture [^>]*name=\"Recliner\" model=\"0/model.obj\".*"));

    // Read and saved again, as a program that doesn't know states does, then read here
    Home copy = new HomeFileRecorder(0, false, null, false, true).readHome(file.getPath());
    File secondFile = new File(this.folder, "states-2.sh3d");
    new HomeFileRecorder().writeHome(copy, secondFile.getPath());
    Home reopened = new HomeFileRecorder().readHome(secondFile.getPath());
    assertTrue(HomeFurnitureStates.dropLostStates(reopened).isEmpty());
    HomePieceOfFurniture reopenedPiece = getPiece(reopened, "Recliner");
    assertEquals(Arrays.asList("closed", "reclined", "half"), HomeFurnitureStates.getStateNames(reopenedPiece));
    assertEquals("closed", HomeFurnitureStates.getCurrentState(reopenedPiece));
    assertEquals(100, reopenedPiece.getDepth(), 0.01f);
    assertTrue(HomeFurnitureStates.setState(reopenedPiece, "reclined"));
    assertEquals(165, reopenedPiece.getDepth(), 0.01f);
    assertEquals(80, reopenedPiece.getHeight(), 0.01f);
    assertEquals(300 + 32.5f, reopenedPiece.getY(), 0.01f);
    // The model of the state is in the file
    InputStream in = reopenedPiece.getModel().openStream();
    try {
      assertTrue(in.read() != -1);
    } finally {
      in.close();
    }
    assertTrue(HomeFurnitureStates.setState(reopenedPiece, "half"));
    assertEquals(1, reopenedPiece.getModelTransformations().length);
    assertEquals(45, reopenedPiece.getModelTransformations() [0].getMatrix() [0][3], 0);

    // A version that reads contents as texts gives back the name of the model, not the model:
    // the state is removed with one sentence, the poses stay
    Home old = new HomeFileRecorder().readHome(file.getPath());
    HomePieceOfFurniture oldPiece = getPiece(old, "Recliner");
    oldPiece.setProperty("com.eteks.sweethome3d.state.reclined.model", "12");
    List<String> messages = HomeFurnitureStates.dropLostStates(old);
    assertEquals(messages.toString(), 1, messages.size());
    assertTrue(messages.get(0), messages.get(0).contains("The state \"reclined\" of"));
    assertTrue(messages.get(0), messages.get(0).contains("lost its model, saved by an older version"));
    assertEquals(Arrays.asList("closed", "half"), HomeFurnitureStates.getStateNames(oldPiece));
    assertTrue(HomeFurnitureStates.dropLostStates(old).isEmpty());
    assertEquals(messages, HomeFurnitureStates.getLostStates(old));
    assertTrue(HomeFurnitureStates.setState(oldPiece, "half"));
    // The same when the content of the property is removed, or when its file is missing
    Home removed = new HomeFileRecorder().readHome(file.getPath());
    HomePieceOfFurniture removedPiece = getPiece(removed, "Recliner");
    removedPiece.setProperty("com.eteks.sweethome3d.state.reclined.model", (Object)null);
    assertEquals(1, HomeFurnitureStates.dropLostStates(removed).size());
    assertEquals(Arrays.asList("closed", "half"), HomeFurnitureStates.getStateNames(removedPiece));
    Home missing = new HomeFileRecorder().readHome(file.getPath());
    HomePieceOfFurniture missingPiece = getPiece(missing, "Recliner");
    missingPiece.setProperty("com.eteks.sweethome3d.state.reclined.model",
        new URLContent(new File(this.folder, "missing.obj").toURI().toURL()));
    messages = HomeFurnitureStates.dropLostStates(missing);
    assertEquals(1, messages.size());
    assertTrue(messages.get(0), messages.get(0).contains("isn't in the file of the home"));
    // The home that lost a state tells it in its check
    HomeController oldController = new HomeController(old, this.preferences, new SwingViewFactory());
    String check = new AssistantCommandExecutor(old, this.preferences, oldController).checkHome();
    assertTrue(check, check.contains("The state \"reclined\" of"));
  }

  /**
   * A piece imported or built with its states, the states checked against what is around the piece,
   * and a group that puts its pieces in a state.
   */
  @Test
  public void testStatesOfNewPiecesAndChecks() throws IOException {
    File closed = createBox("closed", 200, 100, 100);
    File reclined = createBox("reclined", 200, 165, 80);
    String summary = run("{\"action\":\"import_furniture\",\"name\":\"Sofa\",\"x\":500,\"y\":300,\"width\":200,\"target_triangles\":1000,"
        + "\"states\":{\"closed\":\"" + path(closed) + "\",\"reclined\":\"" + path(reclined) + "\"},\"anchor\":\"back\"}");
    HomePieceOfFurniture sofa = getPiece(this.home, "Sofa");
    assertNotNull(summary, sofa);
    assertTrue(summary, summary.contains("its states: \"closed\" (the one it shows), \"reclined\" 200 x 165 x 80 cm"));
    assertEquals(Arrays.asList("closed", "reclined"), HomeFurnitureStates.getStateNames(sofa));
    assertEquals(100, sofa.getDepth(), 0.01f);
    // The piece and its states are one undo step
    this.homeController.undo();
    assertNull(getPiece(this.home, "Sofa"));
    this.homeController.redo();
    sofa = getPiece(this.home, "Sofa");
    assertEquals(Arrays.asList("closed", "reclined"), HomeFurnitureStates.getStateNames(sofa));

    // A table 30 cm in front of the sofa: clear when the sofa is closed, hit by its footrest when reclined
    summary = run("{\"action\":\"create_furniture\",\"name\":\"Table\",\"x\":500,\"y\":420,\"parts\":[{\"shape\":\"box\",\"width\":100,\"depth\":60,\"height\":45}],"
        + "\"state\":\"folded\",\"states\":{\"open\":{\"parts\":[{\"shape\":\"box\",\"width\":180,\"depth\":60,\"height\":45}]}}}");
    HomePieceOfFurniture table = getPiece(this.home, "Table");
    assertNotNull(summary, table);
    assertEquals(summary, Arrays.asList("folded", "open"), HomeFurnitureStates.getStateNames(table));
    assertEquals(100, table.getWidth(), 0.01f);
    String check = this.executor.checkHome();
    assertFalse(check, check.contains("States of furniture"));
    Map<String, Object> options = new LinkedHashMap<String, Object>();
    options.put("states", "all");
    check = this.executor.checkHome(options);
    assertTrue(check, check.contains("States of furniture: 2 other states checked, 1 would cross something:"));
    assertTrue(check, check.contains("\"Sofa\" in its state \"reclined\" (200 x 165 cm) would cross"));
    assertTrue(check, check.contains("\"Table\" over"));
    // Checking changes nothing
    assertEquals("closed", HomeFurnitureStates.getCurrentState(sofa));
    assertEquals(300, sofa.getY(), 0.01f);

    summary = run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"open\"}");
    assertEquals(summary, 180, table.getWidth(), 0.01f);
    assertEquals(500, table.getX(), 0.01f);

    // A group puts in a state its pieces that have it
    summary = run("{\"action\":\"group\",\"ids\":[\"" + id(sofa) + "\",\"" + id(table) + "\"],\"name\":\"Lounge\"}");
    HomePieceOfFurniture group = getPiece(this.home, "Lounge");
    assertNotNull(summary, group);
    summary = run("{\"action\":\"set_state\",\"ids\":[\"" + id(group) + "\"],\"state\":\"reclined\"}");
    assertTrue(summary, summary.contains("from \"closed\" to \"reclined\""));
    assertEquals("reclined", HomeFurnitureStates.getCurrentState(sofa));
    assertEquals("open", HomeFurnitureStates.getCurrentState(table));
    assertEquals(165, sofa.getDepth(), 0.01f);
  }

  /**
   * A piece written in a furniture library with its states is a catalog piece that has them.
   */
  @Test
  public void testStatesInFurnitureLibrary() throws Exception {
    HomePieceOfFurniture piece = importRecliner(0);
    String id = id(piece);
    File reclined = createBox("reclined", 200, 165, 80);
    run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"reclined\",\"model\":\"" + path(reclined)
        + "\",\"width\":200,\"target_triangles\":1000,\"anchor\":\"back\",\"current_name\":\"closed\"}");
    File library = new File(this.folder, "seats.sh3f");
    String summary = run("{\"action\":\"export_furniture_library\",\"path\":\"" + path(library) + "\",\"name\":\"Seats\","
        + "\"ids\":[\"" + id + "\"]}");
    assertTrue(summary, library.exists());
    String catalog = readEntry(library, "PluginFurnitureCatalog.properties");
    assertTrue(catalog, catalog.contains("states\\#1=closed,reclined"));
    assertTrue(catalog, catalog.contains("state.reclined.anchor\\#1=back"));
    assertFalse(catalog, catalog.contains("state.closed.model\\#"));
    assertTrue(catalog, catalog.contains("state.reclined.model\\#1\\:CONTENT=/1/"));

    CatalogPieceOfFurniture catalogPiece = null;
    for (FurnitureCategory category : new com.eteks.sweethome3d.io.DefaultFurnitureCatalog(
             new java.net.URL [] {library.toURI().toURL()}).getCategories()) {
      for (CatalogPieceOfFurniture catalogFurniture : category.getFurniture()) {
        if ("Recliner".equals(catalogFurniture.getName())) {
          catalogPiece = catalogFurniture;
        }
      }
    }
    assertNotNull(catalogPiece);
    // As the catalog of the application and the add_furniture command add a piece
    HomePieceOfFurniture added = this.homeController.getFurnitureController().createHomePieceOfFurniture(catalogPiece);
    added.setX(100);
    added.setY(100);
    assertEquals(Arrays.asList("closed", "reclined"), HomeFurnitureStates.getStateNames(added));
    assertEquals("closed", HomeFurnitureStates.getCurrentState(added));
    assertTrue(HomeFurnitureStates.setState(added, "reclined"));
    assertEquals(165, added.getDepth(), 0.01f);
    assertEquals(80, added.getHeight(), 0.01f);
    assertEquals(100 + 32.5f, added.getY(), 0.01f);
    InputStream in = added.getModel().openStream();
    try {
      assertTrue(in.read() != -1);
    } finally {
      in.close();
    }
    assertTrue(HomeFurnitureStates.setState(added, "closed"));
    assertEquals(100, added.getDepth(), 0.01f);
    assertEquals(100, added.getY(), 0.01f);
  }
}

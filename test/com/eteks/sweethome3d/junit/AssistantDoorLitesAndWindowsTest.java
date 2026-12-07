/*
 * AssistantDoorLitesAndWindowsTest.java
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
package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.media.j3d.BranchGroup;
import javax.media.j3d.Group;
import javax.media.j3d.Node;
import javax.media.j3d.Shape3D;
import javax.media.j3d.TransformGroup;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.j3d.ModelManager;
import com.eteks.sweethome3d.model.CatalogDoorOrWindow;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.AssistantModelInspector;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.URLContent;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.AssistantHelp;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the doors with a lite and sidelights and the windows with a round top and a grille that
 * <code>add_door_or_window</code> and <code>modify_furniture</code> build: the lite is a hole in
 * the leaf, filled with glass, that turns with the leaf; the sidelights don't move; the top of a
 * window stays round at any size.
 */
public class AssistantDoorLitesAndWindowsTest {
  private String                   previousNo3D;
  private UserPreferences          preferences;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  /**
   * A room of 500 x 400 cm in walls 10 cm thick and 250 cm high.
   */
  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.preferences = new DefaultUserPreferences();
    Content dummy = new URLContent(new File("dummy.png").toURI().toURL());
    FurnitureCategory category = new FurnitureCategory("Zz openings");
    // A door of 91.5 x 208.5 cm with a leaf of 81.5 cm hinged 5 cm from its left
    this.preferences.getFurnitureCatalog().add(category, new CatalogDoorOrWindow(null, "Zz swing door", null, dummy, dummy, 91.5f, 14.5f,
        208.5f, 0, true, 7.5f / 14.5f, 1 / 14.5f, new Sash [] {new Sash(5 / 91.5f, 8.5f / 14.5f, 81.5f / 91.5f, 0, -(float)Math.PI / 2)},
        null, null, true, null, null));
    this.home = new Home(250);
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Foyer\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,\"thickness\":10,\"height\":250}");
  }

  @After
  public void tearDown() {
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private HomePieceOfFurniture getPiece(Home home, String name) {
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (name.equals(piece.getName())) {
        return piece;
      }
    }
    return null;
  }

  /**
   * Returns the faces of the model of a piece by node: each face is the array of its points (x, height, front).
   */
  private static Map<String, List<float [][]>> readModel(HomePieceOfFurniture piece) throws Exception {
    Map<String, List<float [][]>> groups = new LinkedHashMap<String, List<float [][]>>();
    List<float []> vertices = new ArrayList<float []>();
    List<float [][]> faces = null;
    BufferedReader reader = new BufferedReader(new InputStreamReader(piece.getModel().openStream(), "ISO-8859-1"));
    try {
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        String [] words = line.trim().split("\\s+");
        if ("v".equals(words [0])) {
          vertices.add(new float [] {Float.parseFloat(words [1]), Float.parseFloat(words [2]), Float.parseFloat(words [3])});
        } else if ("g".equals(words [0])) {
          faces = groups.get(words [1]);
          if (faces == null) {
            faces = new ArrayList<float [][]>();
            groups.put(words [1], faces);
          }
        } else if ("f".equals(words [0])) {
          float [][] face = new float [words.length - 1][];
          for (int i = 1; i < words.length; i++) {
            String index = words [i].indexOf('/') >= 0 ? words [i].substring(0, words [i].indexOf('/')) : words [i];
            face [i - 1] = vertices.get(Integer.parseInt(index) - 1);
          }
          faces.add(face);
        }
      }
    } finally {
      reader.close();
    }
    return groups;
  }

  /**
   * Returns the count of faces of the nodes whose name starts with <code>prefix</code> that face the front or the back
   * of the piece and cover the point (<code>x</code>, <code>height</code>) of its front.
   */
  private static int countFacesAt(Map<String, List<float [][]>> groups, String prefix, String excluded, float x, float height) {
    int count = 0;
    for (Map.Entry<String, List<float [][]>> group : groups.entrySet()) {
      if (!group.getKey().startsWith(prefix) || excluded != null && group.getKey().contains(excluded)) {
        continue;
      }
      for (float [][] face : group.getValue()) {
        boolean upright = true;
        for (float [] point : face) {
          upright &= Math.abs(point [2] - face [0][2]) < 1E-3f;
        }
        if (!upright) {
          continue;
        }
        boolean inside = false;
        for (int i = 0, j = face.length - 1; i < face.length; j = i++) {
          if ((face [i][1] > height) != (face [j][1] > height)
              && x < (face [j][0] - face [i][0]) * (height - face [i][1]) / (face [j][1] - face [i][1]) + face [i][0]) {
            inside = !inside;
          }
        }
        if (inside) {
          count++;
        }
      }
    }
    return count;
  }

  private static boolean hasGroup(Map<String, List<float [][]>> groups, String prefix) {
    for (String name : groups.keySet()) {
      if (name.startsWith(prefix)) {
        return true;
      }
    }
    return false;
  }

  private static void collectShapeNames(Node node, List<String> names) {
    if (node instanceof Shape3D && node.getUserData() instanceof String) {
      names.add((String)node.getUserData());
    } else if (node instanceof Group) {
      for (int i = 0; i < ((Group)node).numChildren(); i++) {
        collectShapeNames(((Group)node).getChild(i), names);
      }
    }
  }

  private static TransformGroup findTransformGroup(Node node, String name) {
    if (node instanceof TransformGroup && name.equals(node.getUserData())) {
      return (TransformGroup)node;
    } else if (node instanceof Group) {
      for (int i = 0; i < ((Group)node).numChildren(); i++) {
        TransformGroup group = findTransformGroup(((Group)node).getChild(i), name);
        if (group != null) {
          return group;
        }
      }
    }
    return null;
  }

  @Test
  public void testLiteIsCutThroughTheLeafAndFilledWithGlass() throws Exception {
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"panels\":\"six\","
        + "\"color\":\"#FFFFFF\",\"lite\":{\"shape\":\"oval\",\"width\":40,\"height\":80,\"center_height\":145,\"glass\":\"leaded\"}}");
    assertTrue(answer, answer.contains("is a six-panel door #FFFFFF with a knob #C9A24A and its casing, an oval lite of leaded glass "
        + "cut through its leaf, 40 x 80 cm, centered 145 cm above its bottom, which turns with the leaf"));
    HomePieceOfFurniture door = getPiece(this.home, "Zz swing door");
    assertEquals(91.5f, door.getWidth(), 0.01f);
    assertEquals(208.5f, door.getHeight(), 0.01f);
    String style = door.getProperty("assistantDoorStyle");
    assertTrue(style, style.contains("\"lite\":{\"shape\":\"oval\",\"width\":40") && style.contains("\"glass\":\"leaded\""));

    Map<String, List<float [][]>> model = readModel(door);
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_opening_on_hinge_1_"));
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_window_pane_on_hinge_1_"));
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_hinge_1_"));
    // In the lite: no wood, the glass on its two faces. Under it: the leaf
    assertEquals(0, countFacesAt(model, "sweethome3d_opening_on_hinge_1_", "4B4B48", 2.5f, 145));
    assertEquals(0, countFacesAt(model, "sweethome3d_opening_on_hinge_1_", "4B4B48", 14, 170));
    assertEquals(2, countFacesAt(model, "sweethome3d_window_pane_on_hinge_1_", null, 2.5f, 145));
    assertTrue(countFacesAt(model, "sweethome3d_opening_on_hinge_1_", "4B4B48", 2.5f, 95) >= 2);
    assertEquals(0, countFacesAt(model, "sweethome3d_window_pane_on_hinge_1_", null, 2.5f, 95));
    // The came of a leaded glass is geometry: lines of lead across the glass, one through its center
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_opening_on_hinge_1_color_4B4B48"));
    assertEquals(2, countFacesAt(model, "sweethome3d_opening_on_hinge_1_color_4B4B48", null, 0, 145));
    assertEquals(0, countFacesAt(model, "sweethome3d_opening_on_hinge_1_color_4B4B48", null, 2.5f, 145));
    // A model light enough for a home with many doors
    int faceCount = 0;
    for (List<float [][]> faces : model.values()) {
      faceCount += faces.size();
    }
    assertTrue("Faces: " + faceCount, faceCount < 12000);
    // The panels the lite leaves: the two of the bottom row
    assertTrue(countFacesAt(model, "sweethome3d_opening_on_hinge_1_", "4B4B48", -18, 35) >= 2);

    // The glass changes, the rest of the lite stays
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":{\"glass\":\"frosted\"}}");
    assertTrue(answer, answer.contains("an oval lite of frosted glass cut through its leaf, 40 x 80 cm, centered 145 cm"));
    model = readModel(door);
    assertFalse(model.keySet().toString(), hasGroup(model, "sweethome3d_opening_on_hinge_1_color_4B4B48"));
    // An other shape gets its own size
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":{\"shape\":\"half_round\",\"glass\":\"beveled\"}}");
    assertTrue(answer, answer.contains("a half round lite of beveled glass cut through its leaf, 55.42 x 27.71 cm"));
    answer = run("{\"action\":\"describe_item\",\"id\":\"" + HomeItemIds.getId(door) + "\"}");
    assertTrue(answer, answer.contains("\"lite\":{\"shape\":\"half_round\",\"glass\":\"beveled\"}"));

    // Taken away, and back with an undo
    Content withLite = door.getModel();
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":false}");
    assertTrue(answer, answer.contains("is a six-panel door #FFFFFF with a knob #C9A24A and its casing: it keeps its size"));
    assertFalse(door.getProperty("assistantDoorStyle").contains("lite"));
    model = readModel(door);
    assertFalse(hasGroup(model, "sweethome3d_window_pane_on_hinge_1_"));
    assertTrue(countFacesAt(model, "sweethome3d_opening_on_hinge_1_", null, 2.5f, 145) >= 2);
    this.homeController.undo();
    assertTrue(door.getProperty("assistantDoorStyle").contains("\"shape\":\"half_round\""));
    assertTrue(door.getModel() == withLite);

    // What isn't a lite
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":{\"shape\":\"star\"}}");
    assertTrue(answer, answer.contains("the \"shape\" of a lite is one of [oval, arch, rect, half_round]"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":{\"radius\":20}}");
    assertTrue(answer, answer.contains("\"radius\" isn't a key of a lite"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":{\"shape\":\"rect\",\"width\":80,\"height\":60}}");
    assertTrue(answer, answer.contains("doesn't fit in its leaf of 81.5 x 202.6 cm"));
    assertTrue(door.getProperty("assistantDoorStyle").contains("\"shape\":\"half_round\""));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"type\":\"pocket\",\"lite\":true}");
    assertTrue(answer, answer.contains("a lite is cut in the leaf of a door that swings"));
    // The help finds it
    String help = AssistantHelp.getHelp(null, "oval", null);
    assertTrue(help, help.contains("add_door_or_window"));
    help = AssistantHelp.getHelp(null, "sidelights", null);
    assertTrue(help, help.contains("add_door_or_window"));
    help = AssistantHelp.getHelp(null, "arch_top", null);
    assertTrue(help, help.contains("add_door_or_window"));
  }

  /**
   * A lite that reaches a row of panels by a few centimeters shortens it instead of taking it away,
   * and the answer tells the panels that gave way (#338).
   */
  @Test
  public void testLiteShortensTheRowOfPanelsItGrazes() throws Exception {
    // The lite ends 80.5 cm above the bottom of the leaf: a few cm in the lower row of a four-panel door
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"panels\":\"four\","
        + "\"color\":\"#FFFFFF\",\"lite\":{\"shape\":\"oval\",\"width\":45,\"height\":95,\"center_height\":128,\"glass\":\"beveled\"}}");
    assertTrue(answer, answer.contains("which turns with the leaf (the lite takes the place of 2 of its 4 panels)"));
    HomePieceOfFurniture door = getPiece(this.home, "Zz swing door");
    Map<String, List<float [][]>> model = readModel(door);
    // The two lower panels are there, shorter: wood at 40 cm in each of them
    assertTrue(countFacesAt(model, "sweethome3d_opening_on_hinge_1_", "4B4B48", -18, 40) >= 2);
    assertTrue(countFacesAt(model, "sweethome3d_opening_on_hinge_1_", "4B4B48", 18, 40) >= 2);
    String withPanels = door.getProperty("assistantDoorStyle");
    assertTrue(withPanels, withPanels.contains("\"_panels\":[2,4]") || withPanels.contains("\"_panels\":[2.0,4.0]"));

    // A lite that takes most of the lower row leaves no panel, and the answer tells it
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],"
        + "\"lite\":{\"height\":150,\"center_height\":105}}");
    assertTrue(answer, answer.contains("(the lite reaches all its panels: none is left, a lower or a smaller lite keeps the ones under it)"));
    // A lite over the lower row leaves it whole
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],"
        + "\"lite\":{\"height\":80,\"center_height\":145}}");
    assertTrue(answer, answer.contains("(the lite takes the place of 2 of its 4 panels)"));
    // Without lite, nothing about panels that gave way
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":false}");
    assertFalse(answer, answer.contains("takes the place"));
    assertFalse(door.getProperty("assistantDoorStyle").contains("_panels"));
  }

  @Test
  public void testLiteTurnsWithTheLeafOnItsHinges() throws Exception {
    TestUtilities.assume3DIsAvailable();
    this.executor.setModelInspector(new AssistantModelInspector());
    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"panels\":\"six\","
        + "\"lite\":{\"shape\":\"oval\",\"glass\":\"leaded\"},\"sidelights\":{\"width\":30,\"glass\":\"beveled\"}}");
    HomePieceOfFurniture door = getPiece(this.home, "Zz swing door");
    // As the 3D view reads the model: the leaf, its lite and its came hang under the transformation of its hinge
    BranchGroup root = ModelManager.getInstance().loadModel(door.getModel());
    TransformGroup leaf = findTransformGroup(root, "sweethome3d_hinge_1_transformation");
    assertNotNull("The leaf turns on a hinge", leaf);
    List<String> turning = new ArrayList<String>();
    collectShapeNames(leaf, turning);
    boolean pane = false;
    boolean wood = false;
    boolean came = false;
    for (String name : turning) {
      pane |= name.startsWith("sweethome3d_window_pane_on_hinge_1");
      wood |= name.startsWith("sweethome3d_opening_on_hinge_1");
      came |= name.startsWith("sweethome3d_opening_on_hinge_1_color_4B4B48");
      assertFalse("A sidelight doesn't turn: " + name, name.contains("sidelight"));
    }
    assertTrue(turning.toString(), pane && wood && came);
    List<String> all = new ArrayList<String>();
    collectShapeNames(root, all);
    int sidelights = 0;
    for (String name : all) {
      if (name.startsWith("sweethome3d_window_pane_sidelight_")) {
        sidelights++;
      }
    }
    assertTrue("The panes of the two sidelights are fixed: " + all, sidelights >= 2);

    // open_door and set_joints turn it
    String id = HomeItemIds.getId(door);
    String answer = run("{\"action\":\"open_door\",\"ids\":[\"" + id + "\"],\"angle\":60}");
    assertNotNull(answer, door.getModelTransformations());
    assertEquals("sweethome3d_hinge_1", door.getModelTransformations() [0].getName());
    answer = run("{\"action\":\"open_door\",\"ids\":[\"" + id + "\"],\"angle\":0}");
    assertNull(answer, door.getModelTransformations());
    assertEquals(151.5f, door.getWidth(), 0.05f);
    answer = run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"1\":30}}");
    assertNotNull(answer, door.getModelTransformations());
    run("{\"action\":\"set_joints\",\"ids\":[\"" + id + "\"],\"hinges\":{\"1\":0}}");
    // The key of the visit opens it
    answer = run("{\"action\":\"use_piece\",\"ids\":[\"" + id + "\"]}");
    assertNotNull(answer, door.getModelTransformations());
    // An open door is closed before its style changes
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"sidelights\":false}");
    assertNull(answer, door.getModelTransformations());
    assertEquals(answer, 91.5f, door.getWidth(), 0.05f);
  }

  @Test
  public void testSidelightsInTheFrameOfTheDoor() throws Exception {
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"panels\":\"six\","
        + "\"sidelights\":{\"width\":30,\"glass\":\"beveled\"}}");
    assertTrue(answer, answer.contains("two fixed sidelights of beveled glass 30 cm wide at its two sides in the same frame"));
    assertTrue(answer, answer.contains("it is now 151.5 cm wide and cuts one opening of that width in its wall"));
    HomeDoorOrWindow door = (HomeDoorOrWindow)getPiece(this.home, "Zz swing door");
    String id = HomeItemIds.getId(door);
    // One piece, one opening of its whole width, and the leaf where a door alone would have it
    assertEquals(151.5f, door.getWidth(), 0.01f);
    assertEquals(250, door.getX(), 0.01f);
    assertEquals(0, door.getWallLeft(), 0);
    assertEquals(1, door.getWallWidth(), 0);
    assertEquals(1, door.getSashes().length);
    assertEquals(35 / 151.5f, door.getSashes() [0].getXAxis(), 1E-4f);
    assertEquals(81.5f / 151.5f, door.getSashes() [0].getWidth(), 1E-4f);
    Map<String, List<float [][]>> model = readModel(door);
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_window_pane_sidelight_1_"));
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_window_pane_sidelight_2_"));
    // Glass in the middle of each sidelight, which no leaf carries; the leaf between them
    assertTrue(countFacesAt(model, "sweethome3d_window_pane_sidelight_1_", null, -60.75f, 120) >= 2);
    assertTrue(countFacesAt(model, "sweethome3d_window_pane_sidelight_2_", null, 60.75f, 120) >= 2);
    assertEquals(0, countFacesAt(model, "sweethome3d_opening_on_hinge_1_", null, -60.75f, 120));
    assertTrue(countFacesAt(model, "sweethome3d_opening_on_hinge_1_", null, 0, 120) >= 2);
    float hinge = door.getX() - door.getWidth() / 2 + door.getSashes() [0].getXAxis() * door.getWidth();

    // At one side only: the leaf doesn't move
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"sidelights\":{\"side\":\"left\",\"glass\":\"clear\"}}");
    assertTrue(answer, answer.contains("a fixed sidelight of clear glass 30 cm wide at its left in the same frame"));
    assertEquals(121.5f, door.getWidth(), 0.01f);
    assertEquals(235, door.getX(), 0.01f);
    assertEquals(hinge, door.getX() - door.getWidth() / 2 + door.getSashes() [0].getXAxis() * door.getWidth(), 0.01f);
    model = readModel(door);
    assertFalse(hasGroup(model, "sweethome3d_window_pane_sidelight_2_"));
    // Taken away: the door it was
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"sidelights\":false}");
    assertEquals(91.5f, door.getWidth(), 0.01f);
    assertEquals(250, door.getX(), 0.01f);
    assertEquals(5 / 91.5f, door.getSashes() [0].getXAxis(), 1E-4f);
    assertEquals(81.5f / 91.5f, door.getSashes() [0].getWidth(), 1E-4f);
    assertFalse(door.getProperty("assistantDoorStyle").contains("sidelights"));
    this.homeController.undo();
    assertEquals(121.5f, door.getWidth(), 0.01f);
    assertEquals(235, door.getX(), 0.01f);
    assertEquals(35 / 121.5f, door.getSashes() [0].getXAxis(), 1E-4f);

    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"sidelights\":{\"width\":5}}");
    assertTrue(answer, answer.contains("the \"width\" of a sidelight goes from 15 to 120 cm"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"sidelights\":{\"side\":\"top\"}}");
    assertTrue(answer, answer.contains("the \"side\" of sidelights is one of [both, left, right]"));
  }

  /**
   * Checks that the top of the model of a window is half a circle of the given radius above its straight sides.
   */
  private static void assertRoundTop(HomePieceOfFurniture window, float width, float height) throws Exception {
    Map<String, List<float [][]>> model = readModel(window);
    float radius = width / 2;
    float spring = height - radius;
    float top = 0;
    float farthest = 0;
    boolean [] found = new boolean [3];
    float [] angles = {20, 45, 90};
    float widthAtHalfTop = 0;
    for (List<float [][]> faces : model.values()) {
      for (float [][] face : faces) {
        for (float [] point : face) {
          assertTrue("In its width: " + point [0], Math.abs(point [0]) <= radius + 0.01f);
          top = Math.max(top, point [1]);
          if (point [1] > spring + 0.5f) {
            double distance = Math.hypot(point [0], point [1] - spring);
            farthest = (float)Math.max(farthest, distance);
            double angle = Math.toDegrees(Math.atan2(point [1] - spring, Math.abs(point [0])));
            for (int i = 0; i < angles.length; i++) {
              found [i] |= Math.abs(angle - angles [i]) < 2 && Math.abs(distance - radius) < 0.05;
            }
            if (Math.abs(point [1] - (spring + radius * Math.sin(Math.PI / 4))) < 1.5f) {
              widthAtHalfTop = Math.max(widthAtHalfTop, Math.abs(point [0]));
            }
          }
        }
      }
    }
    assertEquals(height, top, 0.01f);
    assertEquals("No point of the top is farther from its center than its radius", radius, farthest, 0.05f);
    assertTrue("Points of its outline are on the circle at 20, 45 and 90 degrees", found [0] && found [1] && found [2]);
    // A lancet would be narrower there
    assertEquals(radius * Math.cos(Math.PI / 4), widthAtHalfTop, radius * 0.04);
  }

  @Test
  public void testWindowWithARoundTopAndAGrille() throws Exception {
    String answer = run("{\"action\":\"add_door_or_window\",\"type\":\"arch_top\",\"x\":250,\"y\":405,\"width\":91,\"height\":183,"
        + "\"grille\":\"3x3\",\"arch_grille\":\"radial\",\"display_name\":\"Zz arch\"}");
    assertTrue(answer, answer.contains("is a fixed window in one piece #F4F2EC, 91 x 183 cm, with a top that is half a circle of 45.5 cm "
        + "of radius above straight sides of 137.5 cm, a 3x3 grille of 9 lites and 4 radial muntins in its top, around half a circle at "
        + "its center (6 lites)"));
    assertTrue(answer, answer.contains("the opening it cuts in the wall has the outline of its top, its sill 30 cm above the floor"));
    HomeDoorOrWindow window = (HomeDoorOrWindow)getPiece(this.home, "Zz arch");
    String id = HomeItemIds.getId(window);
    assertEquals(1, this.home.getFurniture().size());
    assertEquals(91, window.getWidth(), 0.01f);
    assertEquals(183, window.getHeight(), 0.01f);
    // As deep as its wall, on its axis
    assertEquals(12.4f, window.getDepth(), 0.01f);
    assertEquals(405, window.getY(), 0.01f);
    assertEquals(30, window.getElevation(), 0.01f);
    assertEquals(0, window.getSashes().length);
    assertRoundTop(window, 91, 183);
    // The opening in the wall follows its top: its sides up to 137.5 cm, then points up to the middle of its top
    String cutOut = window.getCutOutShape();
    assertTrue(cutOut, cutOut.startsWith("M0.0,1.0 L1.0,1.0 L1.0,0.2486 "));
    assertTrue(cutOut, cutOut.contains(" L0.5,0.0 "));
    assertTrue(cutOut, cutOut.split(" L").length > 40);
    Map<String, List<float [][]>> model = readModel(window);
    assertTrue(model.keySet().toString(), hasGroup(model, "sweethome3d_window_pane_1_"));
    // Glass in the middle of a lite and in the top, a muntin a third of the width from its middle and at the bottom of its top
    assertEquals(2, countFacesAt(model, "sweethome3d_window_pane_1_", null, 0, 60));
    assertEquals(2, countFacesAt(model, "sweethome3d_window_pane_1_", null, 20, 160));
    assertEquals(0, countFacesAt(model, "sweethome3d_window_pane_1_", null, 0, 181));
    assertEquals(2, countFacesAt(model, "color_", null, 12.43f, 60));
    assertEquals(2, countFacesAt(model, "color_", null, 20, 137.5f));
    assertEquals(0, countFacesAt(model, "color_", null, 0, 60));
    // Its frame all around it, and nothing at the corners that its round top leaves to the wall
    assertEquals(2, countFacesAt(model, "color_", null, 43, 60));
    assertEquals(2, countFacesAt(model, "color_", null, 0, 181));
    assertEquals(0, countFacesAt(model, "", null, 42, 178));

    // At an other size its top is still half a circle, of half its new width
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"width\":120,\"height\":160}");
    assertTrue(answer, answer.contains("120 x 160 cm, with a top that is half a circle of 60 cm of radius above straight sides of 100 cm"));
    assertEquals(120, window.getWidth(), 0.01f);
    assertRoundTop(window, 120, 160);
    assertTrue(window.getCutOutShape(), window.getCutOutShape().startsWith("M0.0,1.0 L1.0,1.0 L1.0,0.375 "));
    // Too low for its top
    Content model120 = window.getModel();
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"height\":50}");
    assertTrue(answer, answer.contains("a half round top 120 cm wide is 60 cm high, half its width: the window must be 70 cm high at least"));
    run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"height\":160}");

    // Its grille changes
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"grille\":\"prairie\",\"arch_grille\":\"none\"}");
    assertTrue(answer, answer.contains("a prairie grille of 9 lites; its frame"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"grille\":\"colonial\"}");
    assertTrue(answer, answer.contains("a colonial 4x3 grille of 12 lites; its frame"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"grille\":\"none\"}");
    assertTrue(answer, answer.contains("without grille"));
    model = readModel(window);
    assertEquals(0, countFacesAt(model, "color_", null, 20, 60));
    this.homeController.undo();
    model = readModel(window);
    assertEquals("The muntins of the colonial grille are back", 2, countFacesAt(model, "color_", null, 0, 50));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"grille\":\"2x2\",\"arch_grille\":\"radial\",\"color\":\"#2F3B45\"}");
    assertTrue(answer, answer.contains("is a fixed window in one piece #2F3B45") && answer.contains("a 2x2 grille of 4 lites and 2 radial muntins"));
    answer = run("{\"action\":\"describe_item\",\"id\":\"" + id + "\"}");
    assertTrue(answer, answer.contains("assistantWindowStyle={\"top\":\"half_round\",\"type\":\"fixed\",\"grille\":\"2x2\",\"arch_grille\":\"radial\"")
        && answer.contains("\"color\":\"#2F3B45\"}"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"grille\":\"lots\"}");
    assertTrue(answer, answer.contains("\"grille\" is \"NxM\""));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"top\":\"onion\"}");
    assertTrue(answer, answer.contains("the \"top\" of a window is one of [flat, half_round, segment, gothic]"));

    // The other tops, on a double-hung window
    answer = run("{\"action\":\"add_door_or_window\",\"type\":\"double_hung\",\"top\":\"segment\",\"x\":100,\"y\":405,\"width\":90,\"height\":150,"
        + "\"grille\":\"2x2\",\"display_name\":\"Zz hung\"}");
    assertTrue(answer, answer.contains("is a double-hung window in one piece #F4F2EC, 90 x 150 cm, with a top that is a segment of a circle "
        + "18 cm high above straight sides of 132 cm, a 2x2 grille of 4 lites in each sash"));
    HomeDoorOrWindow hung = (HomeDoorOrWindow)getPiece(this.home, "Zz hung");
    model = readModel(hung);
    assertTrue(hasGroup(model, "sweethome3d_window_pane_1_") && hasGroup(model, "sweethome3d_window_pane_2_"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(hung) + "\"],\"top\":\"gothic\"}");
    assertTrue(answer, answer.contains("with a pointed top of two arcs, 77.94 cm high above straight sides of 72.06 cm"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(hung) + "\"],\"top\":\"flat\",\"grille\":\"none\"}");
    assertTrue(answer, answer.contains("is a double-hung window in one piece #F4F2EC, 90 x 150 cm, without grille"));
    assertEquals("M0,0 v1 h1 v-1 z", hung.getCutOutShape());
    // A door isn't a window
    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"panels\":\"six\"}");
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(getPiece(this.home, "Zz swing door")) + "\"],\"grille\":\"3x3\"}");
    assertTrue(answer, answer.contains("is a door built by add_door_or_window"));
    assertNotNull(model120);
  }

  @Test
  public void testDoorAndWindowAreKeptInTheFileOfTheHome() throws Exception {
    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"panels\":\"six\","
        + "\"lite\":{\"shape\":\"oval\",\"glass\":\"leaded\"},\"sidelights\":{\"width\":30,\"glass\":\"beveled\"}},"
        + "{\"action\":\"add_door_or_window\",\"type\":\"arch_top\",\"x\":250,\"y\":405,\"width\":91,\"height\":183,"
        + "\"grille\":\"3x3\",\"arch_grille\":\"radial\",\"display_name\":\"Zz arch\"}");
    File file = File.createTempFile("doorLites", ".sh3d");
    try {
      new HomeFileRecorder().writeHome(this.home, file.getAbsolutePath());
      Home readHome = new HomeFileRecorder().readHome(file.getAbsolutePath());
      HomeDoorOrWindow door = (HomeDoorOrWindow)getPiece(readHome, "Zz swing door");
      HomeDoorOrWindow window = (HomeDoorOrWindow)getPiece(readHome, "Zz arch");
      assertEquals(151.5f, door.getWidth(), 0.01f);
      assertEquals(35 / 151.5f, door.getSashes() [0].getXAxis(), 1E-4f);
      assertTrue(door.getProperty("assistantDoorStyle").contains("\"lite\":{\"shape\":\"oval\",\"glass\":\"leaded\"}"));
      Map<String, List<float [][]>> model = readModel(door);
      assertTrue(hasGroup(model, "sweethome3d_window_pane_on_hinge_1_") && hasGroup(model, "sweethome3d_window_pane_sidelight_2_"));
      assertEquals(this.home.getFurniture().get(1).getProperty("assistantWindowStyle"), window.getProperty("assistantWindowStyle"));
      assertEquals(((HomeDoorOrWindow)getPiece(this.home, "Zz arch")).getCutOutShape(), window.getCutOutShape());
      assertRoundTop(window, 91, 183);

      // Their options are the ones modify_furniture changes in the home read
      HomeController readController = new HomeController(readHome, this.preferences, new SwingViewFactory());
      readController.getView();
      AssistantCommandExecutor readExecutor = new AssistantCommandExecutor(readHome, this.preferences, readController);
      String answer = readExecutor.execute(AssistantCommandParser.parse("{\"commands\":["
          + "{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"lite\":{\"glass\":\"frosted\"}},"
          + "{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(window) + "\"],\"grille\":\"2x4\"}]}").getCommands());
      assertTrue(answer, answer.contains("an oval lite of frosted glass") && answer.contains("two fixed sidelights of beveled glass 30 cm wide"));
      assertTrue(answer, answer.contains("a 2x4 grille of 8 lites and 2 radial muntins"));
      assertEquals(151.5f, door.getWidth(), 0.01f);
      assertRoundTop(window, 91, 183);
    } finally {
      file.delete();
    }
  }
}

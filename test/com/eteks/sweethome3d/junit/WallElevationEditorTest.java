/*
 * WallElevationEditorTest.java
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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.swing.WallElevationCanvas;
import com.eteks.sweethome3d.swing.WallElevationDeviceForm;
import com.eteks.sweethome3d.swing.WallElevationEditor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the window that edits what is on a side of a wall, driven through the listeners of its
 * drawing: a device dragged, added at a click and removed, studs and blocks added, moved and
 * removed, each as one step of undo; the drawing that follows the home and its selection; and the
 * commands that give an MCP client the same: list_wall_items, and offsets from the end of a wall.
 */
public class WallElevationEditorTest {
  private Home                         home;
  private UserPreferences              preferences;
  private HomeController               homeController;
  private AssistantCommandExecutor     executor;
  private SystemsPalette.CommandRunner runner;
  private List<Map<String, Object>>    commands;
  private WallElevationEditor          editor;
  private WallElevationCanvas          canvas;
  private Wall                         wall;
  private String                       previousNo3D;
  private java.util.Locale             previousLocale;

  @Before
  public void setUp() throws Exception {
    // Lengths are written with the decimal separator of the default locale, which other tests may have changed
    this.previousLocale = java.util.Locale.getDefault();
    java.util.Locale.setDefault(java.util.Locale.US);
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.preferences.setUnit(com.eteks.sweethome3d.model.LengthUnit.CENTIMETER);
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    this.preferences.getFurnitureCatalog().add(new com.eteks.sweethome3d.model.FurnitureCategory("Test openings"),
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow(null, "Zz door", null, dummy, dummy, 90, 10, 205, 0, true,
            1, 0, new com.eteks.sweethome3d.model.Sash [] {new com.eteks.sweethome3d.model.Sash(0.05f, 0.5f, 0.9f, 0, 1.5f)},
            null, null, true, null, null));
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
    this.commands = new ArrayList<Map<String, Object>>();
    this.runner = new SystemsPalette.CommandRunner() {
        public String run(Map<String, Object> command) {
          commands.add(command);
          Map<String, Object> request = new LinkedHashMap<String, Object>();
          request.put("commands", java.util.Collections.singletonList(command));
          return executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
        }
      };
    // A room of 6 x 4 m under a wall along x: the right side of that wall faces the room
    run("{\"action\":\"add_wall\",\"x1\":0,\"y1\":0,\"x2\":600,\"y2\":0,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_wall\",\"x1\":600,\"y1\":0,\"x2\":600,\"y2\":400,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_wall\",\"x1\":600,\"y1\":400,\"x2\":0,\"y2\":400,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_wall\",\"x1\":0,\"y1\":400,\"x2\":0,\"y2\":0,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_room\",\"name\":\"Living room\",\"points\":[[0,0],[600,0],[600,400],[0,400]]},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":105,\"y\":0}");
    this.wall = new ArrayList<Wall>(this.home.getWalls()).get(0);
    this.editor = new WallElevationEditor(null, this.home, this.preferences, this.runner);
    this.editor.setUndoActions(new Runnable() {
        public void run() {
          homeController.undo();
        }
      }, new Runnable() {
        public void run() {
          homeController.redo();
        }
      });
    this.canvas = this.editor.getCanvas();
    // Large enough for a pixel to be less than the half centimeter of the grid
    this.editor.setSize(2500, 1250);
    this.editor.validate();
    this.editor.showWall(this.wall, false);
  }

  @After
  public void tearDown() {
    java.util.Locale.setDefault(this.previousLocale);
    this.editor.dispose();
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  /**
   * Adds a device on the right side of the wall and returns it.
   */
  private HomePieceOfFurniture addDevice(String type, double offset, double height) {
    List<HomePieceOfFurniture> before = new ArrayList<HomePieceOfFurniture>(this.home.getFurniture());
    run("{\"action\":\"add_device\",\"type\":\"" + type + "\",\"wall\":\"" + id(this.wall) + "\",\"side\":\"right\",\"offset\":"
        + offset + ",\"height\":" + height + "}");
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (!before.contains(piece)) {
        return piece;
      }
    }
    throw new IllegalStateException("No device added");
  }

  private static double offset(HomePieceOfFurniture device) {
    return Double.parseDouble(HomeWallElevation.getHost(device) [2]);
  }

  private static double height(HomePieceOfFurniture device) {
    return device.getElevation() + device.getHeight() / 2;
  }

  // The events of the pointer, at a place of the wall: a distance from its start point and a height
  private void mouse(int id, double offset, double height, int modifiers, int button, int clicks) {
    HomeWallElevation elevation = this.canvas.getElevation();
    this.canvas.dispatchEvent(new MouseEvent(this.canvas, id, System.currentTimeMillis(), modifiers,
        Math.round(elevation.getXAt(offset)), Math.round(elevation.getYAt(height)), clicks, false, button));
  }

  private void press(double offset, double height) {
    mouse(MouseEvent.MOUSE_PRESSED, offset, height, MouseEvent.BUTTON1_DOWN_MASK, MouseEvent.BUTTON1, 1);
  }

  private void drag(double offset, double height) {
    mouse(MouseEvent.MOUSE_DRAGGED, offset, height, MouseEvent.BUTTON1_DOWN_MASK, MouseEvent.NOBUTTON, 0);
  }

  private void release(double offset, double height) {
    mouse(MouseEvent.MOUSE_RELEASED, offset, height, 0, MouseEvent.BUTTON1, 1);
  }

  private void move(double offset, double height) {
    mouse(MouseEvent.MOUSE_MOVED, offset, height, 0, MouseEvent.NOBUTTON, 0);
  }

  private void rightClick(double offset, double height) {
    mouse(MouseEvent.MOUSE_PRESSED, offset, height, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, 1);
    mouse(MouseEvent.MOUSE_RELEASED, offset, height, 0, MouseEvent.BUTTON3, 1);
  }

  private void pressDelete() {
    this.canvas.getActionMap().get(this.canvas.getInputMap().get(javax.swing.KeyStroke.getKeyStroke("DELETE")))
        .actionPerformed(new ActionEvent(this.canvas, ActionEvent.ACTION_PERFORMED, "delete"));
  }

  private HomeWallElevation.Item item(HomePieceOfFurniture piece) {
    for (HomeWallElevation.Item item : this.canvas.getElevation().getItems()) {
      if (item.getPiece() == piece) {
        return item;
      }
    }
    return null;
  }

  private List<Double> studs() {
    return HomeWallStuds.getStudPositions(HomeWallStuds.getMembers(this.home, this.wall, HomeWallStuds.DEFAULT_SPACING));
  }

  /**
   * A device dragged in the drawing goes where it's dropped, at a usual height when it's close to
   * one, with the command modify_device; the plan selects it; one undo puts it back; Delete removes it.
   */
  @Test
  public void testDragDeviceThenUndoThenDelete() {
    HomePieceOfFurniture outlet = addDevice("outlet", 215, 30);
    assertEquals(215, offset(outlet), 0.01);
    assertEquals(30, height(outlet), 0.01);
    this.commands.clear();

    move(215, 30);
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().contains("215 cm from the left end"));
    press(215, 30);
    assertSame("Selected in the drawing", outlet, this.canvas.getSelectedPiece());
    assertEquals("Selected in the plan too", Arrays.asList(new Selectable [] {outlet}), this.home.getSelectedItems());
    drag(260, 80);
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().contains("above the floor; closest stud at"));
    assertEquals("Nothing changes before the button is released", 215, offset(outlet), 0.01);
    // 121 cm is at the usual height of switches
    drag(333.5, 121);
    release(333.5, 121);
    assertEquals(1, this.commands.size());
    assertEquals("modify_device", this.commands.get(0).get("action"));
    assertEquals(id(this.wall), this.commands.get(0).get("wall"));
    assertEquals("right", this.commands.get(0).get("side"));
    assertEquals("Every half centimeter", 333.5, offset(outlet), 0.01);
    assertEquals("At the height of switches", 122, height(outlet), 0.01);
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().startsWith("Moved the outlet to 333.5 cm from the left end"));
    assertEquals("The drawing shows it there", 333.5, item(outlet).getOffset(), 0.01);

    // The key of Edit > Undo, typed in the window
    this.editor.getRootPane().getActionMap().get("undo").actionPerformed(new ActionEvent(this.editor, ActionEvent.ACTION_PERFORMED, "undo"));
    assertEquals("One undo puts it back", 215, offset(outlet), 0.01);
    assertEquals(30, height(outlet), 0.01);
    assertEquals("The drawing follows the undo", 215, item(outlet).getOffset(), 0.01);

    // A click without drag changes nothing, and a locked device stays where it is
    press(215, 30);
    release(215, 30);
    assertEquals(1, this.commands.size());
    outlet.setMovable(false);
    press(215, 30);
    drag(240, 50);
    drag(260, 60);
    release(260, 60);
    assertEquals(1, this.commands.size());
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().startsWith("The devices are locked"));
    outlet.setMovable(true);
    pressDelete();
    assertEquals("delete", this.commands.get(1).get("action"));
    assertFalse(this.home.getFurniture().contains(outlet));
    assertNull(this.canvas.getSelectedPiece());
    this.homeController.undo();
    assertTrue("One undo brings it back", this.home.getFurniture().contains(outlet));
    assertNotNull(item(outlet));
  }

  /**
   * Beside studs, a dragged device stops against the side of the closest stud; under an other
   * device, it takes its distance from the end of the wall.
   */
  @Test
  public void testSnapToStudsAndToOtherDevices() {
    HomePieceOfFurniture outlet = addDevice("outlet", 215, 30);
    HomePieceOfFurniture light = addDevice("wall_light", 400, 180);
    // Under the light, 2 pixels away from its axis
    double scale = this.canvas.getElevation().getScale();
    press(215, 30);
    drag(300, 60);
    drag(400 + 2 * scale, 60);
    release(400 + 2 * scale, 60);
    assertEquals(400, offset(outlet), 0.01);
    assertEquals(60, height(outlet), 0.01);

    this.canvas.setSnapToStuds(true);
    // The regular studs are every 40.64 cm from 1.9 cm: one is at 489.58, and a box of 12 cm is nailed 7.9 cm from its middle
    press(400, 60);
    drag(450, 60);
    drag(494, 60);
    release(494, 60);
    assertEquals(489.58 + 7.9, offset(outlet), 0.02);
    assertEquals(400, offset(light), 0.01);
  }

  /**
   * The list of the types of devices places the one chosen at the next click, on the side shown,
   * with the command add_device.
   */
  @Test
  public void testAddDeviceAtClick() {
    int count = this.home.getFurniture().size();
    // The search of the list, then Enter
    this.editor.getTypeSearchField().setText("thermo");
    assertEquals("A title and one type", 2, this.editor.getTypeList().getModel().getSize());
    this.editor.getTypeSearchField().postActionEvent();
    assertEquals(WallElevationCanvas.Tool.PLACE, this.canvas.getTool());
    assertEquals("thermostat", this.canvas.getPlacedType().name);
    assertTrue(this.editor.getHintText(), this.editor.getHintText().startsWith("Click the wall where the thermostat goes"));
    move(402, 151);
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().startsWith("Thermostat: 402 cm from the left end"));
    this.commands.clear();
    press(402, 151);
    release(402, 151);
    assertEquals(1, this.commands.size());
    assertEquals("add_device", this.commands.get(0).get("action"));
    assertEquals(count + 1, this.home.getFurniture().size());
    HomePieceOfFurniture thermostat = this.canvas.getSelectedPiece();
    assertNotNull("The new device is selected", thermostat);
    assertEquals("thermostat", HomeSystems.getTypeName(thermostat));
    assertEquals("right", HomeWallElevation.getHost(thermostat) [1]);
    assertEquals(402, offset(thermostat), 0.01);
    // 150 cm is the usual height of a thermostat
    assertEquals(150, height(thermostat), 0.01);
    assertEquals("Back to the selection", WallElevationCanvas.Tool.SELECT, this.canvas.getTool());
    this.homeController.undo();
    assertEquals("One undo removes it", count, this.home.getFurniture().size());

    // Seen from the other side, the device goes on the other side, and the left end is the end point of the wall
    this.editor.showWall(this.wall, true);
    this.editor.chooseDeviceType("outlet");
    press(100, 30);
    release(100, 30);
    HomePieceOfFurniture outlet = this.canvas.getSelectedPiece();
    assertEquals("left", HomeWallElevation.getHost(outlet) [1]);
    assertEquals(100, offset(outlet), 0.01);
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().startsWith("Placed the outlet 500 cm from the left end"));
    // Escape leaves the tool
    this.editor.chooseDeviceType("outlet");
    this.canvas.cancel();
    assertEquals(WallElevationCanvas.Tool.SELECT, this.canvas.getTool());
  }

  /**
   * The stud tool adds a stud as built at a click, moves it when it's dragged and removes it with
   * the secondary button or Delete, with the command of the stud tool of the plan.
   */
  @Test
  public void testAddMoveAndRemoveStud() {
    assertNull(HomeWallStuds.getLayout(this.wall));
    int count = studs().size();
    this.canvas.setTool(WallElevationCanvas.Tool.STUD);
    assertTrue(this.editor.getHintText(), this.editor.getHintText().startsWith("Stud tool: click the wall to add a stud"));
    this.commands.clear();
    press(300, 100);
    release(300, 100);
    assertEquals(1, this.commands.size());
    assertEquals("set_wall_studs", this.commands.get(0).get("action"));
    assertEquals(Arrays.asList(Double.valueOf(300)), HomeWallStuds.getLayout(this.wall).getAdded());
    assertEquals(count + 1, studs().size());
    assertEquals(300, this.canvas.getSelectedStud(), 0.01);
    assertTrue(HomeWallStuds.getStudAt(HomeWallStuds.getMembers(this.home, this.wall, 40.64), 300, 0.5).isAsBuilt());

    press(300, 120);
    drag(306, 120);
    drag(310.5, 120);
    assertEquals("Nothing changes before the button is released", Arrays.asList(Double.valueOf(300)),
        HomeWallStuds.getLayout(this.wall).getAdded());
    release(310.5, 120);
    assertEquals(2, this.commands.size());
    assertEquals(Arrays.asList(Double.valueOf(310.5)), HomeWallStuds.getLayout(this.wall).getAdded());
    this.homeController.undo();
    assertEquals("One undo for the move", Arrays.asList(Double.valueOf(300)), HomeWallStuds.getLayout(this.wall).getAdded());

    rightClick(300, 50);
    assertEquals(count, studs().size());
    assertTrue(HomeWallStuds.getLayout(this.wall).getAdded().isEmpty());
    this.homeController.undo();
    assertEquals(count + 1, studs().size());

    // Delete removes the selected stud, a regular one too
    press(42.54, 100);
    release(42.54, 100);
    assertEquals(42.54, this.canvas.getSelectedStud(), 0.01);
    pressDelete();
    assertEquals(count, studs().size());
    assertEquals(1, HomeWallStuds.getLayout(this.wall).getRemoved().size());
    // The stud of the end of the wall stays
    press(1.9, 100);
    release(1.9, 100);
    pressDelete();
    assertEquals(count, studs().size());
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().contains("can't be moved or removed"));
  }

  /**
   * The blocking tool adds a block in each space between studs that a drag crosses, at the height
   * of the pointer, and the secondary button removes one.
   */
  @Test
  public void testAddAndRemoveBlocks() {
    this.canvas.setTool(WallElevationCanvas.Tool.BLOCK);
    this.commands.clear();
    // From the space between the studs at 164.46 and 205.1 to the one between 205.1 and 245.74
    press(180, 120);
    drag(200, 121);
    drag(230, 123);
    release(230, 123);
    assertEquals(1, this.commands.size());
    List<double []> blocking = HomeWallStuds.getLayout(this.wall).getBlocking();
    assertEquals(2, blocking.size());
    assertEquals(164.46 + 1.9, blocking.get(0) [0], 0.02);
    assertEquals(205.1 - 1.9, blocking.get(0) [1], 0.02);
    assertEquals(120, blocking.get(0) [2], 0.01);
    assertEquals(245.74 - 1.9, blocking.get(1) [1], 0.02);
    assertTrue(this.editor.getStatusText(), this.editor.getStatusText().startsWith("Added 2 blocks 120 cm above the floor"));

    // A click adds one block
    press(300, 80);
    release(300, 80);
    assertEquals(3, HomeWallStuds.getLayout(this.wall).getBlocking().size());
    this.homeController.undo();
    assertEquals("One undo for a block", 2, HomeWallStuds.getLayout(this.wall).getBlocking().size());

    rightClick(180, 120);
    blocking = HomeWallStuds.getLayout(this.wall).getBlocking();
    assertEquals(1, blocking.size());
    assertEquals(205.1 + 1.9, blocking.get(0) [0], 0.02);
    // A block that was clicked is removed by Delete
    press(230, 120);
    release(230, 120);
    pressDelete();
    assertTrue(HomeWallStuds.getLayout(this.wall).getBlocking().isEmpty());
  }

  /**
   * The drawing shows at once what a command changes, follows the wall selected in the plan unless
   * its wall is pinned, and goes around the room with its buttons.
   */
  @Test
  public void testFollowsTheHomeAndItsSelection() {
    HomePieceOfFurniture outlet = addDevice("outlet", 215, 30);
    assertEquals(30, item(outlet).getHeight(), 0.01);
    // As an MCP client does
    run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"height\":45,\"offset\":100,\"from\":\"end\"}");
    assertEquals(45, item(outlet).getHeight(), 0.01);
    assertEquals("100 cm from the end of a wall of 6 m", 500, item(outlet).getOffset(), 0.01);
    this.homeController.undo();
    assertEquals(30, item(outlet).getHeight(), 0.01);
    assertEquals(215, item(outlet).getOffset(), 0.01);
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(this.wall) + "\",\"add\":[333]}");
    boolean drawn = false;
    for (HomeWallElevation.Item item : this.canvas.getElevation().getItems()) {
      drawn |= item.getKind() == HomeWallElevation.Item.Kind.STUD && Math.abs(item.getOffset() - 333) < 0.01;
    }
    assertTrue("The stud added by a command is drawn", drawn);

    // A device selected in the plan is selected in the drawing
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {outlet}));
    assertSame(outlet, this.canvas.getSelectedPiece());
    assertSame("The wall stays", this.wall, this.canvas.getWall());

    List<Wall> walls = new ArrayList<Wall>(this.home.getWalls());
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {walls.get(1)}));
    assertSame("The window follows the wall selected in the plan", walls.get(1), this.canvas.getWall());
    assertFalse("On the side of the room", this.canvas.isLeft());
    this.editor.setPinned(true);
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {walls.get(2)}));
    assertSame("A pinned wall stays", walls.get(1), this.canvas.getWall());
    this.editor.setPinned(false);

    // Around the room and back
    this.editor.showWall(this.wall, false);
    List<Wall> seen = new ArrayList<Wall>();
    for (int i = 0; i < 4; i++) {
      this.editor.showNextWall(1);
      seen.add(this.canvas.getWall());
      assertFalse("The side of the room", this.canvas.isLeft());
    }
    assertEquals("The four walls of the room", 4, new java.util.HashSet<Wall>(seen).size());
    assertSame(this.wall, seen.get(3));
    this.editor.showNextWall(-1);
    assertSame(seen.get(2), this.canvas.getWall());

    // A wall that is deleted isn't drawn, and comes back with undo
    this.editor.showWall(this.wall, false);
    run("{\"action\":\"delete\",\"ids\":[\"" + id(this.wall) + "\"]}");
    assertFalse(this.canvas.isWallDrawn());
    assertEquals("Select a straight wall in the plan.", this.editor.getHintText());
    this.homeController.undo();
    assertTrue(this.canvas.isWallDrawn());
  }

  /**
   * The form of a device changes what was changed in it with one command modify_device.
   */
  @Test
  public void testDeviceForm() {
    HomePieceOfFurniture outlet = addDevice("outlet", 215, 30);
    press(215, 30);
    release(215, 30);
    WallElevationDeviceForm form = this.editor.createDeviceForm();
    assertEquals("215", form.getDistanceField().getText());
    assertEquals("30", form.getHeightField().getText());
    assertNull("Nothing changed, no command", form.getCommand());
    form.getHeightField().setText("45");
    form.getDistanceField().setText("250.5");
    form.getPlateComboBox().setSelectedItem("black");
    form.getCircuitComboBox().getEditor().setItem("B-7");
    form.getStatusComboBox().setSelectedItem("as_built");
    form.getNotesArea().setText("Behind the sofa");
    assertTrue(form.isValidInput());
    this.commands.clear();
    this.editor.applyDeviceForm(form);
    assertEquals(1, this.commands.size());
    assertEquals("modify_device", this.commands.get(0).get("action"));
    assertEquals(250.5, offset(outlet), 0.01);
    assertEquals(45, height(outlet), 0.01);
    Map<String, String> facts = HomeWallElevation.getDeviceFacts(outlet);
    assertEquals("black", facts.get("plate"));
    assertEquals("B-7", facts.get("circuit"));
    assertEquals("as_built", facts.get("status"));
    assertEquals("Behind the sofa", facts.get("notes"));
    this.homeController.undo();
    assertEquals("One undo for the form", 215, offset(outlet), 0.01);
    assertEquals(30, height(outlet), 0.01);
    assertNull(HomeWallElevation.getDeviceFacts(outlet).get("notes"));

    // A distance past the end of the wall isn't accepted
    form = this.editor.createDeviceForm();
    form.getDistanceField().setText("900");
    assertFalse(form.isValidInput());

    // From the other side of the wall, the distance is from its end point
    HomePieceOfFurniture other = null;
    List<HomePieceOfFurniture> before = new ArrayList<HomePieceOfFurniture>(this.home.getFurniture());
    run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(this.wall) + "\",\"side\":\"left\",\"offset\":100,\"height\":122}");
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (!before.contains(piece)) {
        other = piece;
      }
    }
    this.editor.showWall(this.wall, true);
    press(100, 122);
    release(100, 122);
    assertSame(other, this.canvas.getSelectedPiece());
    form = this.editor.createDeviceForm();
    assertEquals("500", form.getDistanceField().getText());
    form.getDistanceField().setText("480");
    this.editor.applyDeviceForm(form);
    assertEquals(120, offset(other), 0.01);
    assertEquals("left", HomeWallElevation.getHost(other) [1]);
  }

  /**
   * Shift measures between two points without changing the home, a run of the wall is selected by
   * a click, and its points are dragged once a handler gives the command that moves them.
   */
  @Test
  public void testMeasureAndRunSelection() {
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"points\":[[215,0,30],[215,0,230],[450,0,230]]}");
    HomePieceOfFurniture cable = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (HomeSystems.isRun(piece)) {
        cable = piece;
      }
    }
    assertNotNull(cable);
    this.commands.clear();
    mouse(MouseEvent.MOUSE_PRESSED, 200, 50, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.SHIFT_DOWN_MASK, MouseEvent.BUTTON1, 1);
    mouse(MouseEvent.MOUSE_DRAGGED, 320, 100, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.SHIFT_DOWN_MASK, MouseEvent.NOBUTTON, 0);
    assertEquals("Measure: 120 cm along the wall, 50 cm in height, 130 cm between the two points.", this.editor.getStatusText());
    release(320, 100);
    assertTrue("A measure changes nothing", this.commands.isEmpty());

    press(215, 130);
    release(215, 130);
    assertSame("The run under the pointer is selected", cable, this.canvas.getSelectedPiece());
    assertEquals(Arrays.asList(new Selectable [] {cable}), this.home.getSelectedItems());
    // The corner of the cable dragged down in the wall is moved by modify_run, in one undo step
    press(215, 230);
    drag(215, 215);
    drag(215, 200);
    release(215, 200);
    assertEquals(1, this.commands.size());
    assertEquals("modify_run", this.commands.get(0).get("action"));
    assertEquals(Integer.valueOf(2), ((Map<?, ?>)this.commands.get(0).get("move_point")).get("index"));
    String movedRun = cable.getProperty("systemsRun");
    assertTrue(movedRun, movedRun.contains("[215,0,200]") || movedRun.contains("[215.0,0.0,200.0]"));
    this.homeController.undo();
    assertTrue(cable.getProperty("systemsRun"), cable.getProperty("systemsRun").contains("230"));
    assertFalse(cable.getProperty("systemsRun"), cable.getProperty("systemsRun").contains("200"));
    this.commands.clear();
    // Without handler, the points of a run don't move
    this.canvas.setRunPointHandler(null);
    press(215, 230);
    drag(215, 200);
    release(215, 200);
    assertTrue(this.commands.isEmpty());

    // With one, the point dragged is given with its place in the wall
    final Object [] moved = {null, null, null, null};
    this.canvas.setRunPointHandler(new WallElevationCanvas.RunPointHandler() {
        public Map<String, Object> createMoveCommand(HomePieceOfFurniture run, int pointIndex, Wall wall, double offset, double height) {
          moved [0] = run;
          moved [1] = Integer.valueOf(pointIndex);
          moved [2] = Double.valueOf(offset);
          moved [3] = Double.valueOf(height);
          return null;
        }
      });
    press(215, 130);
    release(215, 130);
    press(215, 230);
    drag(215, 215);
    drag(215, 200);
    release(215, 200);
    assertSame(cable, moved [0]);
    assertEquals(Integer.valueOf(1), moved [1]);
    assertEquals(215., ((Double)moved [2]).doubleValue(), 0.01);
    assertEquals(200., ((Double)moved [3]).doubleValue(), 0.01);
  }

  /**
   * The window paints the drawing that MCP clients get, and zooms around the pointer.
   */
  @Test
  public void testPaintAndZoom() {
    HomePieceOfFurniture outlet = addDevice("outlet", 215, 30);
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"points\":[[215,0,30],[215,0,230],[450,0,230]]}");
    this.editor.setSize(1000, 700);
    this.editor.validate();
    // A run that was just added is selected: it's drawn under a highlight
    assertNotNull(this.canvas.getSelectedPiece());
    this.home.setSelectedItems(new ArrayList<Selectable>());
    assertNull(this.canvas.getSelectedPiece());
    BufferedImage image = new BufferedImage(this.canvas.getWidth(), this.canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    this.canvas.paint(g2D);
    g2D.dispose();
    HomeWallElevation elevation = this.canvas.getElevation();
    // The cable is drawn in the color of the electrical trade
    int rgb = image.getRGB(Math.round(elevation.getXAt(215)), Math.round(elevation.getYAt(150)));
    assertTrue(Integer.toHexString(rgb), (rgb >> 16 & 0xFF) > 140 && (rgb >> 8 & 0xFF) < 90 && (rgb & 0xFF) < 90);
    // The same shapes as the picture of the MCP server, for the same options
    HomeWallElevation picture = new HomeWallElevation(this.home, this.wall, false);
    picture.setFontSize(12);
    HomeWallElevation.Options options = new HomeWallElevation.Options();
    options.studs = true;
    options.title = false;
    options.unit = this.preferences.getLengthUnit();
    List<Object []> shapes = new ArrayList<Object []>();
    picture.draw(this.canvas.getWidth(), this.canvas.getHeight(), options, shapes);
    assertEquals(picture.getScale(), elevation.getScale(), 1E-9);
    assertEquals(picture.getXAt(215), elevation.getXAt(215), 1E-3);
    assertEquals(picture.getItems().size(), elevation.getItems().size());

    // The point under the pointer stays under it
    int x = Math.round(elevation.getXAt(215));
    int y = Math.round(elevation.getYAt(30));
    this.canvas.zoom(2, x, y);
    assertEquals(2, this.canvas.getZoom(), 1E-9);
    HomeWallElevation zoomed = this.canvas.getElevation();
    assertEquals(elevation.getScale() / 2, zoomed.getScale(), 1E-9);
    assertEquals(x, zoomed.getXAt(elevation.getOffsetAt(x)), 0.01);
    assertEquals(y, zoomed.getYAt(elevation.getHeightAt(y)), 0.01);
    // The device is still found under the pointer
    press(215, 30);
    release(215, 30);
    assertSame(outlet, this.canvas.getSelectedPiece());
    this.canvas.fit();
    assertEquals(elevation.getScale(), this.canvas.getElevation().getScale(), 1E-9);
  }

  /**
   * list_wall_items tells what the elevation draws, and add_device and modify_device measure an
   * offset from the end of the wall with "from":"end".
   */
  @Test
  public void testListWallItemsAndOffsetFromEnd() {
    String wallId = id(this.wall);
    String summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + wallId
        + "\",\"side\":\"right\",\"offset\":150,\"from\":\"end\",\"height\":30,\"circuit\":\"B-3\"}");
    HomePieceOfFurniture outlet = HomeSystems.getDevices(this.home).get(0);
    assertEquals(summary, 450, offset(outlet), 0.01);
    run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"offset\":100,\"from\":\"end\"}");
    assertEquals(500, offset(outlet), 0.01);
    run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + wallId + "\",\"side\":\"left\",\"offset\":200,\"height\":122},"
        + "{\"action\":\"add_run\",\"system\":\"electrical.power\",\"points\":[[500,0,30],[500,0,230],[300,0,230]]},"
        + "{\"action\":\"add_run\",\"system\":\"plumbing.supply\",\"points\":[[280,-100,60],[280,100,60]]},"
        + "{\"action\":\"set_wall_studs\",\"wall\":\"" + wallId + "\",\"add\":[333],\"blocking\":[{\"from\":166.4,\"to\":203.2,\"height\":120}]}");

    summary = run("{\"action\":\"list_wall_items\",\"wall\":\"" + wallId + "\",\"side\":\"right\"}");
    assertTrue(summary, summary.contains("What is on and in the right side of the wall " + wallId + ", the side of the room "));
    assertTrue(summary, summary.contains("The wall is 600 cm long, 250 cm high at its start."));
    assertTrue(summary, summary.contains("Devices (2):"));
    assertTrue(summary, summary.contains(id(outlet) + " outlet \"Outlet\": offset 500, height 30, "));
    assertTrue(summary, summary.contains(", circuit B-3"));
    assertTrue(summary, summary.contains("switch \"Switch\": offset 200, height 122, "));
    assertTrue(summary, summary.contains(", on the other side of the wall (left)"));
    assertTrue(summary, summary.contains("Doors and windows (1):"));
    assertTrue(summary, summary.contains("\"Zz door\": offset 60 to 150, from 0 to 205 cm high"));
    assertTrue(summary, summary.contains("1 as built, the other ones assumed), offsets of their centers: 1.9, 42.5, "));
    assertTrue(summary, summary.contains("Studs as built: 333"));
    assertTrue(summary, summary.contains("Blocking (1):\n- offset 166.4 to 203.2, height 120"));
    assertTrue(summary, summary.contains("Runs in the wall, with their points as (offset, height) (1):"));
    assertTrue(summary, summary.contains("electrical.power: (500, 30) > (500, 230) > (300, 230)"));
    assertTrue(summary, summary.contains("Runs through the wall (1):"));
    assertTrue(summary, summary.contains("plumbing.supply: offset 280, height 60"));
    // The same items as the drawing of the window
    int devices = 0;
    for (HomeWallElevation.Item item : this.canvas.getElevation().getItems()) {
      if (item.getKind() == HomeWallElevation.Item.Kind.DEVICE) {
        devices++;
      }
    }
    assertEquals(2, devices);

    // From the other side, the switch is on the side seen; a wall is needed
    summary = run("{\"action\":\"list_wall_items\",\"wall\":\"" + wallId + "\",\"side\":\"left\"}");
    assertTrue(summary, summary.contains("What is on and in the left side of the wall " + wallId + ". "));
    assertTrue(summary, summary.contains("outlet \"Outlet\": offset 500, height 30, "));
    assertTrue(summary, summary.contains(", on the other side of the wall (right)"));
    summary = run("{\"action\":\"list_wall_items\",\"wall\":\"W99\"}");
    assertTrue(summary, summary.contains("no wall W99"));
    assertTrue(HomeAssistantContextReference.contains("list_wall_items"));
  }

  /**
   * The reference of the commands given to the assistant.
   */
  private static final class HomeAssistantContextReference {
    static boolean contains(String text) {
      return com.eteks.sweethome3d.viewcontroller.HomeAssistantContext.getCommandReference().contains(text);
    }
  }
}

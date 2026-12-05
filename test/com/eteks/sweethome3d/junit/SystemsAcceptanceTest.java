/*
 * SystemsAcceptanceTest.java 5 dec. 2026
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

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.TextStyle;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.swing.WallElevationCanvas;
import com.eteks.sweethome3d.swing.WallElevationEditor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.AssistantHelp;
import com.eteks.sweethome3d.viewcontroller.HomeAssistantContext;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeItemTags;
import com.eteks.sweethome3d.viewcontroller.HomeMCPHandler;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.HomeViewpoints;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests what the acceptance of the building systems on a real house found (issue 335), each on a small
 * home of the same shape: the cables that go straight up in a wall, the studs behind a panel, the devices
 * and the runs of the old low voltage layer, the numbers of the points in a list of changes of a run and a
 * drain that rises, and the smaller items - help, checks, the circuit highlighted in a picture of the
 * plan, the names of devices in the plan, the camera of inspect_room and the runs edited by hand.
 * With the environment variable <code>SYSTEMS_SCREENSHOTS</code> set to a folder, the pictures of the
 * elevation and of the plan are written there to be looked at.
 */
public class SystemsAcceptanceTest {
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private String                   previousNo3D;
  private java.util.Locale         previousLocale;

  @Before
  public void setUp() throws Exception {
    this.previousLocale = java.util.Locale.getDefault();
    java.util.Locale.setDefault(java.util.Locale.US);
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.preferences.setUnit(com.eteks.sweethome3d.model.LengthUnit.CENTIMETER);
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
  }

  @After
  public void tearDown() {
    java.util.Locale.setDefault(this.previousLocale);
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

  private HomePieceOfFurniture last() {
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private HomeSystems.Run getRun(HomePieceOfFurniture piece) {
    return HomeSystems.getRun(this.home, piece);
  }

  private Wall lastWall() {
    List<Wall> walls = new ArrayList<Wall>(this.home.getWalls());
    return walls.get(walls.size() - 1);
  }

  /**
   * Returns the wall of a room of 5 m x 4 m that goes along its top side, from (-5, -5) to (505, -5).
   */
  private Wall addRoom(String name) {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"" + name + "\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    for (Wall wall : this.home.getWalls()) {
      if (Math.abs(wall.getYStart() + 5) < 0.1 && Math.abs(wall.getYEnd() + 5) < 0.1) {
        return wall;
      }
    }
    throw new IllegalStateException("No top wall");
  }

  /**
   * Returns the wall of the main panel of the house of the report: 71 cm long along y, from
   * (961.13, 653.09) to (961.13, 724.08), with the panel of 36 cm at 35 cm from its start.
   */
  private Wall addPanelWall() {
    run("{\"action\":\"add_wall\",\"x1\":961.13,\"y1\":653.09,\"x2\":961.13,\"y2\":724.08,\"thickness\":11.4,\"height\":250}");
    return lastWall();
  }

  private HomePieceOfFurniture addPanel(Wall wall) {
    String answer = run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall) + "\",\"offset\":35,\"side\":\"right\","
        + "\"label\":\"Main panel\"}");
    assertTrue(answer, this.home.getFurniture().size() > 0);
    return last();
  }

  private HomePieceOfFurniture addRun(String parameters) {
    int count = this.home.getFurniture().size();
    String answer = run("{\"action\":\"add_run\"," + parameters + "}");
    assertEquals(answer, count + 1, this.home.getFurniture().size());
    return last();
  }

  private HomeMCPHandler getHandler() throws Exception {
    java.lang.reflect.Method getMCPHandler = com.eteks.sweethome3d.swing.HomePane.class.getDeclaredMethod("getMCPHandler");
    getMCPHandler.setAccessible(true);
    return (HomeMCPHandler)getMCPHandler.invoke(this.homeController.getView());
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> call(String name, String arguments) throws Exception {
    Map<String, Object> response = (Map<String, Object>)JSONParser.parse(getHandler().handle(
        "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/call\",\"params\":{\"name\":\"" + name + "\",\"arguments\":{"
        + arguments + "}}}", null));
    return (Map<String, Object>)response.get("result");
  }

  @SuppressWarnings("unchecked")
  private static String text(Map<String, Object> result) {
    StringBuilder text = new StringBuilder();
    for (Object content : (List<Object>)result.get("content")) {
      if (((Map<String, Object>)content).get("text") != null) {
        text.append(((Map<String, Object>)content).get("text")).append('\n');
      }
    }
    return text.toString();
  }

  @SuppressWarnings("unchecked")
  private static BufferedImage image(Map<String, Object> result) throws Exception {
    for (Object content : (List<Object>)result.get("content")) {
      if ("image".equals(((Map<String, Object>)content).get("type"))) {
        return ImageIO.read(new java.io.ByteArrayInputStream(
            java.util.Base64.getDecoder().decode((String)((Map<String, Object>)content).get("data"))));
      }
    }
    return null;
  }

  private static void save(BufferedImage image, String name) throws Exception {
    String folder = System.getenv("SYSTEMS_SCREENSHOTS");
    if (folder != null && folder.length() > 0 && image != null) {
      ImageIO.write(image, "png", new File(folder, name));
    }
  }

  /**
   * Returns the lines of a list of <code>list_wall_items</code>, from its title to the next one.
   */
  private static String section(String text, String title) {
    int start = text.indexOf("\n" + title);
    assertTrue(text, start >= 0);
    int end = start + 1;
    while (true) {
      int next = text.indexOf('\n', end);
      if (next < 0 || !text.startsWith("\n- ", next)) {
        return text.substring(start + 1, next < 0 ? text.length() : next);
      }
      end = next + 1;
    }
  }

  private static int count(String text, String part) {
    int count = 0;
    for (int index = text.indexOf(part); index >= 0; index = text.indexOf(part, index + part.length())) {
      count++;
    }
    return count;
  }

  // ---- 1. The runs that go up inside a wall ----

  /**
   * A cable that goes straight up from a panel in its wall, and on over the top of the wall, is a run
   * in that wall: listed with its points, drawn, selected and dragged in the window. A run that leaves
   * the wall isn't told as going through it, and one that stops at the end of the wall isn't in it.
   */
  @Test
  public void testRunStraightUpInWallIsListedAndDrawn() throws Exception {
    Wall wall = addPanelWall();
    String wallId = id(wall);
    addPanel(wall);
    // The home run of the dryer of the report: up from the panel, past the 250 cm of the wall, then away
    HomePieceOfFurniture dryer = addRun("\"system\":\"electrical.power\",\"size\":\"10/3 NM\","
        + "\"points\":[[961.1,688.1,140],[961.1,688.1,284.3],[1100,688.1,284.3]]");
    String items = run("{\"action\":\"list_wall_items\",\"wall\":\"" + wallId + "\",\"side\":\"right\"}");
    String inWall = section(items, "Runs in the wall");
    assertTrue(items, inWall.startsWith("Runs in the wall, with their points as (offset, height) (1)"));
    assertTrue(items, inWall.contains(id(dryer)));
    assertTrue(items, inWall.contains("(35, 140) > (35, 284.3)"));
    assertTrue(items, section(items, "Runs through the wall").startsWith("Runs through the wall (0)"));
    assertEquals("The run is listed once\n" + items, 1, count(items, "- " + id(dryer) + " "));

    // The same from the code that draws the elevation
    HomeWallElevation elevation = new HomeWallElevation(this.home, wall, false);
    String drawn = elevation.draw(1200, 700, new HomeWallElevation.Options(), new ArrayList<Object []>());
    assertTrue(drawn, drawn.contains(id(dryer) + " \"" + dryer.getName() + "\" runs in the wall"));
    assertFalse(drawn, drawn.contains("No run is in this wall"));
    assertFalse(drawn, drawn.contains("goes through the wall"));
    HomeWallElevation.Item runItem = null;
    for (HomeWallElevation.Item item : elevation.getItems()) {
      if (item.getPiece() == dryer) {
        assertSame(HomeWallElevation.Item.Kind.RUN, item.getKind());
        runItem = item;
      }
    }
    assertNotNull(runItem);
    assertEquals(1, runItem.getSegments().size());
    double [] segment = runItem.getSegments().get(0);
    assertEquals(35, segment [0], 0.1);
    assertEquals(140, segment [1], 0.1);
    assertEquals(35, segment [3], 0.1);
    assertTrue("Drawn up to the top of the wall", segment [4] >= 250 && segment [4] <= 255.01);

    // The picture of the MCP server
    Map<String, Object> picture = call("get_elevation_image", "\"wall\":\"" + wallId + "\",\"face\":\"right\",\"studs\":true");
    assertEquals(String.valueOf(picture), Boolean.FALSE, picture.get("isError"));
    assertTrue(text(picture), text(picture).contains("runs in the wall"));
    save(image(picture), "1-elevation-panel-wall.png");
  }

  @Test
  public void testRunsNearlyUprightShortAndAtTheEndOfAWall() {
    Wall wall = addPanelWall();
    String wallId = id(wall);
    // Not quite upright, as a cable stapled to a stud
    HomePieceOfFurniture leaning = addRun("\"system\":\"electrical.power\",\"points\":[[961.5,670,30],[961,671.5,120]]");
    // Through the thickness of the wall only, from a face to its middle: a point in the elevation
    HomePieceOfFurniture stub = addRun("\"system\":\"electrical.power\",\"points\":[[956.5,700,100],[961.1,700,100]]");
    // From the end point of the wall, along a wall that would go on after it
    HomePieceOfFurniture after = addRun("\"system\":\"electrical.power\",\"points\":[[961.13,724.08,200],[961.13,900,200]]");
    // Straight across the wall
    HomePieceOfFurniture across = addRun("\"system\":\"electrical.power\",\"points\":[[900,665,50],[1020,665,50]]");
    // Across it through a point in its middle
    HomePieceOfFurniture bent = addRun("\"system\":\"electrical.power\",\"points\":[[900,710,60],[961.13,710,60],[1020,710,60]]");
    // Under the floor of the wall, in the floor: not in the wall
    HomePieceOfFurniture under = addRun("\"system\":\"plumbing.supply\",\"points\":[[961.13,660,-30],[961.13,720,-30]]");

    String items = run("{\"action\":\"list_wall_items\",\"wall\":\"" + wallId + "\",\"side\":\"right\"}");
    String inWall = section(items, "Runs in the wall");
    String through = section(items, "Runs through the wall");
    assertTrue(items, inWall.contains("(1)"));
    assertTrue(items, inWall.contains(id(leaning)));
    assertTrue(items, inWall.contains("(16.9, 30) > (18.4, 120)"));
    assertFalse(items, items.contains("- " + id(stub) + " "));
    assertFalse(items, items.contains("- " + id(after) + " "));
    assertFalse(items, items.contains("- " + id(under) + " "));
    assertTrue(items, through.contains("(2)"));
    assertTrue(items, through.contains(id(across)));
    assertTrue(items, through.contains("offset 11.9, height 50"));
    assertTrue(items, through.contains(id(bent)));
    assertTrue(items, through.contains("offset 56.9, height 60"));
  }

  /**
   * The window of the elevation shows the cable that goes up, selects it and drags its point.
   */
  @Test
  public void testRunStraightUpIsEditedInTheElevationWindow() throws Exception {
    Wall wall = addPanelWall();
    HomePieceOfFurniture cable = addRun("\"system\":\"electrical.power\",\"points\":[[961.1,688.1,140],[961.1,688.1,284.3],[1100,688.1,284.3]]");
    final List<Map<String, Object>> commands = new ArrayList<Map<String, Object>>();
    WallElevationEditor editor = new WallElevationEditor(null, this.home, this.preferences, new SystemsPalette.CommandRunner() {
        public String run(Map<String, Object> command) {
          commands.add(command);
          Map<String, Object> request = new LinkedHashMap<String, Object>();
          request.put("commands", java.util.Collections.singletonList(command));
          return executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
        }
      });
    try {
      editor.setSize(1400, 1000);
      editor.validate();
      editor.showWall(wall, false);
      WallElevationCanvas canvas = editor.getCanvas();
      HomeWallElevation elevation = canvas.getElevation();
      mouse(canvas, MouseEvent.MOUSE_PRESSED, elevation, 35, 200, MouseEvent.BUTTON1_DOWN_MASK, MouseEvent.BUTTON1);
      mouse(canvas, MouseEvent.MOUSE_RELEASED, elevation, 35, 200, 0, MouseEvent.BUTTON1);
      assertSame("The cable that goes up is selected by a click on it", cable, canvas.getSelectedPiece());
      // Its first point, in the panel, dragged down
      mouse(canvas, MouseEvent.MOUSE_PRESSED, elevation, 35, 140, MouseEvent.BUTTON1_DOWN_MASK, MouseEvent.BUTTON1);
      mouse(canvas, MouseEvent.MOUSE_DRAGGED, elevation, 35, 130, MouseEvent.BUTTON1_DOWN_MASK, MouseEvent.NOBUTTON);
      mouse(canvas, MouseEvent.MOUSE_DRAGGED, elevation, 35, 120, MouseEvent.BUTTON1_DOWN_MASK, MouseEvent.NOBUTTON);
      mouse(canvas, MouseEvent.MOUSE_RELEASED, elevation, 35, 120, 0, MouseEvent.BUTTON1);
      assertEquals(String.valueOf(commands), 1, commands.size());
      assertEquals("modify_run", commands.get(0).get("action"));
      assertEquals(Integer.valueOf(1), ((Map<?, ?>)commands.get(0).get("move_point")).get("index"));
      assertEquals(120, getRun(cable).points [0][2], 0.6);
      assertEquals(284.3, getRun(cable).points [1][2], 0.01);
      BufferedImage picture = new BufferedImage(canvas.getWidth(), canvas.getHeight(), BufferedImage.TYPE_INT_RGB);
      Graphics2D g2D = picture.createGraphics();
      canvas.paint(g2D);
      g2D.dispose();
      save(picture, "1-elevation-window.png");
    } finally {
      editor.dispose();
    }
  }

  private static void mouse(WallElevationCanvas canvas, int id, HomeWallElevation elevation, double offset, double height,
                            int modifiers, int button) {
    canvas.dispatchEvent(new MouseEvent(canvas, id, System.currentTimeMillis(), modifiers,
        Math.round(elevation.getXAt(offset)), Math.round(elevation.getYAt(height)), button == MouseEvent.NOBUTTON ? 0 : 1, false, button));
  }

  // ---- 2. The studs and the boxes recessed in a wall ----

  private List<HomeWallStuds.Member> members(Wall wall, HomeWallStuds.Kind kind) {
    List<HomeWallStuds.Member> members = new ArrayList<HomeWallStuds.Member>();
    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      if (member.getKind() == kind) {
        members.add(member);
      }
    }
    return members;
  }

  /**
   * The panel of the report, 36 cm wide at 35 cm in a wall of 71 cm: the assumed stud at 42.5 cm is cut
   * for it, with a stud at each of its sides, a block over it and one under it.
   */
  @Test
  public void testPanelIsFramedAsAnOpening() throws Exception {
    Wall wall = addPanelWall();
    String wallId = id(wall);
    String studs = run("{\"action\":\"list_wall_studs\",\"wall\":\"" + wallId + "\"}");
    assertTrue("The wall of the report\n" + studs, studs.contains("3 studs at 1.9, 42.5, 69.1 cm"));
    HomePieceOfFurniture panel = addPanel(wall);
    assertEquals(36, panel.getWidth(), 0.5);
    double bottom = panel.getElevation();
    double top = panel.getElevation() + panel.getHeight();

    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      if (member.isFullStud()) {
        assertTrue("No stud as high as the wall behind the panel, but one at " + member.getPosition(),
            member.getEnd() <= 17.01 || member.getStart() >= 52.99);
      }
    }
    List<HomeWallStuds.Member> kings = members(wall, HomeWallStuds.Kind.KING_STUD);
    assertEquals(2, kings.size());
    assertEquals(15.1, kings.get(0).getPosition(), 0.05);
    assertEquals(54.9, kings.get(1).getPosition(), 0.05);
    List<HomeWallStuds.Member> cripples = members(wall, HomeWallStuds.Kind.CRIPPLE);
    assertEquals("The stud behind the panel is cut under it and over it", 2, cripples.size());
    for (HomeWallStuds.Member cripple : cripples) {
      assertEquals(42.54, cripple.getPosition(), 0.05);
      assertTrue(cripple.getTop() <= bottom + 0.01 || cripple.getBottom() >= top - 0.01);
    }
    List<HomeWallStuds.Member> headers = members(wall, HomeWallStuds.Kind.HEADER);
    assertEquals(1, headers.size());
    assertEquals(17, headers.get(0).getStart(), 0.05);
    assertEquals(53, headers.get(0).getEnd(), 0.05);
    assertEquals(top, headers.get(0).getBottom(), 0.05);
    List<HomeWallStuds.Member> sills = members(wall, HomeWallStuds.Kind.SILL);
    assertEquals(1, sills.size());
    assertEquals(bottom, sills.get(0).getTop(), 0.05);

    studs = run("{\"action\":\"list_wall_studs\",\"wall\":\"" + wallId + "\"}");
    assertTrue(studs, studs.contains("4 studs at 1.9, 15.1, 54.9, 69.1 cm"));
    assertTrue(studs, studs.contains("The box of " + id(panel)));
    assertTrue(studs, studs.contains("framed as an opening"));
    assertFalse(studs, studs.contains("device_on_stud"));
    String check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("device_on_stud"));

    // The pictures: the elevation, and the plan with its studs
    Map<String, Object> picture = call("get_elevation_image", "\"wall\":\"" + wallId + "\",\"face\":\"right\",\"studs\":true");
    assertTrue(text(picture), text(picture).contains("framed as an opening"));
    save(image(picture), "2-elevation-panel-framed.png");
    picture = call("get_plan_image", "\"studs\":true,\"preset\":\"electrical\",\"area\":{\"x\":921,\"y\":633,\"width\":80,\"height\":111},"
        + "\"max_size\":1000");
    assertEquals(String.valueOf(picture.get("isError")), Boolean.FALSE, picture.get("isError"));
    save(image(picture), "2-plan-panel-framed.png");

    // Moved away, the wall gets its regular studs back
    run("{\"action\":\"delete\",\"ids\":[\"" + id(panel) + "\"]}");
    assertEquals(0, members(wall, HomeWallStuds.Kind.KING_STUD).size());
    assertEquals(0, members(wall, HomeWallStuds.Kind.HEADER).size());
  }

  /**
   * A stud that was measured is never cut: the panel in front of it is told, by the lists of the wall,
   * the text of its elevation and check_systems.
   */
  @Test
  public void testMeasuredStudBehindPanelIsKeptAndTold() throws Exception {
    Wall wall = addPanelWall();
    String wallId = id(wall);
    HomePieceOfFurniture panel = addPanel(wall);
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + wallId + "\",\"studs\":[1.9,42.5,69.1],\"source\":\"stud finder\"}");
    boolean kept = false;
    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      kept |= member.isFullStud() && member.isAsBuilt() && Math.abs(member.getPosition() - 42.5) < 0.05;
    }
    assertTrue("The measured stud is whole", kept);
    assertEquals(0, members(wall, HomeWallStuds.Kind.CRIPPLE).size());

    String studs = run("{\"action\":\"list_wall_studs\",\"wall\":\"" + wallId + "\"}");
    assertTrue(studs, studs.contains("[device_on_stud] " + id(panel)));
    assertTrue(studs, studs.contains("as-built stud at 42.5 cm by 3.8 cm"));
    String items = run("{\"action\":\"list_wall_items\",\"wall\":\"" + wallId + "\",\"side\":\"right\"}");
    assertTrue(items, items.contains("Warning: [device_on_stud] " + id(panel)));
    String check = run("{\"action\":\"check_systems\"}");
    assertTrue(check, check.contains("- warning [device_on_stud] " + id(panel)));
    assertTrue(check, check.contains("42.5 cm of the wall " + wallId + " by 3.8 cm"));
    Map<String, Object> picture = call("get_elevation_image", "\"wall\":\"" + wallId + "\",\"face\":\"right\",\"studs\":true");
    assertTrue(text(picture), text(picture).contains("[device_on_stud] " + id(panel)));
    save(image(picture), "2-elevation-panel-on-measured-stud.png");
  }

  /**
   * A box beside its stud isn't told; one set on a stud is, and "snap":"studs" puts a wide box beside a stud.
   */
  @Test
  public void testDeviceBoxesAndStuds() {
    Wall wall = addRoom("Office");
    String wallId = id(wall);
    // Beside a stud, as the snap puts it
    String answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + wallId + "\",\"offset\":130,\"side\":\"right\","
        + "\"snap\":\"studs\"}");
    assertTrue(answer, answer.contains("beside the stud"));
    String check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("device_on_stud"));

    // On a stud of the regular layout: 1.9 + 5 x 40.64 = 205.1 cm
    run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + wallId + "\",\"offset\":205.1,\"side\":\"right\"}");
    HomePieceOfFurniture onStud = last();
    check = run("{\"action\":\"check_systems\"}");
    assertTrue(check, check.contains("- info [device_on_stud] " + id(onStud)));
    assertTrue(check, check.contains("assumed stud at 205.1 cm of the wall " + wallId + " by 3.8 cm"));
    assertEquals("Only the box that is on a stud\n" + check, 1, count(check, "[device_on_stud]"));
    String studs = run("{\"action\":\"list_wall_studs\",\"wall\":\"" + wallId + "\"}");
    assertTrue(studs, studs.contains("[device_on_stud] " + id(onStud)));

    // A panel snapped to measured studs stands between two of them
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + wallId + "\",\"status\":\"as_built\"}");
    answer = run("{\"action\":\"add_panel\",\"wall\":\"" + wallId + "\",\"offset\":330,\"side\":\"right\",\"snap\":\"studs\"}");
    HomePieceOfFurniture panel = last();
    assertTrue(answer, answer.contains("against the side of a stud"));
    double offset = Double.parseDouble(HomeWallElevation.getHost(panel) [2]);
    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      if (member.isFullStud()) {
        assertTrue("The panel at " + offset + " is across the stud at " + member.getPosition(),
            member.getEnd() <= offset - panel.getWidth() / 2 + 0.5 || member.getStart() >= offset + panel.getWidth() / 2 - 0.5);
      }
    }
    check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("[device_on_stud] " + id(panel)));
  }

  // ---- 3. The devices and the runs of the old low voltage layer ----

  /**
   * Returns a device as the versions before the low voltage systems placed it: with the tags of the
   * electrical trade and of its low voltage layer.
   */
  private HomePieceOfFurniture addOldDevice(Wall wall, String type, double offset) {
    run("{\"action\":\"add_device\",\"type\":\"" + type + "\"," + (wall != null ? "\"wall\":\"" + id(wall) + "\",\"offset\":" + offset
        + ",\"side\":\"right\"" : "\"x\":" + offset + ",\"y\":200") + "}");
    HomePieceOfFurniture device = last();
    device.setProperty(HomeItemTags.TAGS_PROPERTY, "electrical,electrical.low_voltage");
    return device;
  }

  @Test
  public void testModifyDeviceMovesOldLowVoltageDeviceToItsSystem() {
    Wall wall = addRoom("Hall");
    HomePieceOfFurniture thermostat = addOldDevice(wall, "thermostat", 100);
    HomePieceOfFurniture jack = addOldDevice(wall, "data", 200);
    String schedule = run("{\"action\":\"system_schedule\",\"type\":\"low_voltage\"}");
    assertTrue(schedule, schedule.contains(id(thermostat) + " | electrical.low_voltage"));

    // Its type given again moves it to the system of its type
    String answer = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(thermostat) + "\"],\"type\":\"thermostat\"}");
    assertTrue(answer, answer.contains("moved from the system electrical.low_voltage to lowvoltage.control"));
    assertEquals("lowvoltage.control", HomeSystems.getLayer(thermostat));
    List<String> tags = HomeItemTags.getTags(thermostat);
    assertTrue(tags.toString(), tags.contains("lowvoltage") && tags.contains("lowvoltage.control"));
    assertFalse(tags.toString(), tags.contains("electrical.low_voltage") || tags.contains("electrical"));
    schedule = run("{\"action\":\"system_schedule\",\"type\":\"low_voltage\"}");
    assertTrue(schedule, schedule.contains(id(thermostat) + " | lowvoltage.control"));
    assertTrue(schedule, schedule.contains(id(jack) + " | electrical.low_voltage"));
    this.homeController.undo();
    assertEquals("electrical.low_voltage", HomeSystems.getLayer(thermostat));
    assertTrue(HomeItemTags.getTags(thermostat).contains("electrical.low_voltage"));

    // "system" names it
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"system\":\"lowvoltage.data\"}");
    assertTrue(answer, answer.contains("moved from the system electrical.low_voltage to lowvoltage.data"));
    assertEquals("lowvoltage.data", HomeSystems.getLayer(jack));
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(thermostat) + "\",\"system\":\"control\"}");
    assertEquals(answer, "lowvoltage.control", HomeSystems.getLayer(thermostat));
    // Another system of its trade, and not one of another trade
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"system\":\"lowvoltage.phone\"}");
    assertEquals(answer, "lowvoltage.phone", HomeSystems.getLayer(jack));
    assertFalse(HomeItemTags.getTags(jack).contains("lowvoltage.data"));
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"system\":\"plumbing.supply\"}");
    assertTrue(answer, answer.contains("Couldn't run modify_device"));
    assertTrue(answer, answer.contains("lowvoltage.data"));
    assertEquals("lowvoltage.phone", HomeSystems.getLayer(jack));
    this.homeController.undo();
    assertEquals("lowvoltage.data", HomeSystems.getLayer(jack));
  }

  @Test
  public void testMigrateLowVoltage() {
    Wall wall = addRoom("Hall");
    HomePieceOfFurniture thermostat = addOldDevice(wall, "thermostat", 100);
    HomePieceOfFurniture jack = addOldDevice(wall, "data", 200);
    HomePieceOfFurniture tv = addOldDevice(wall, "tv", 300);
    HomePieceOfFurniture smoke = addOldDevice(null, "smoke_detector", 250);
    HomePieceOfFurniture data = addRun("\"system\":\"electrical.low_voltage\",\"from\":\"" + id(jack) + "\",\"to\":[400,-5,260]");
    HomePieceOfFurniture coax = addRun("\"system\":\"electrical.low_voltage\",\"size\":\"RG6\",\"points\":[[300,-5,30],[300,-5,260]]");
    HomePieceOfFurniture control = addRun("\"system\":\"electrical.low_voltage\",\"size\":\"18/5\",\"points\":[[100,-5,150],[100,-5,260]]");
    HomePieceOfFurniture other = addRun("\"system\":\"electrical.low_voltage\",\"size\":\"bundle A\",\"points\":[[50,-5,30],[50,-5,260]]");
    assertEquals("electrical.low_voltage", getRun(data).system);
    assertEquals("Cat6", getRun(data).size);
    String dataId = id(data);

    String answer = run("{\"action\":\"migrate_low_voltage\",\"dry_run\":true}");
    assertTrue(answer, answer.contains("Would move"));
    assertTrue(answer, answer.contains("4 devices and 3 runs"));
    assertEquals("A dry run changes nothing", "electrical.low_voltage", HomeSystems.getLayer(thermostat));
    assertEquals("electrical.low_voltage", getRun(data).system);

    answer = run("{\"action\":\"migrate_low_voltage\"}");
    assertTrue(answer, answer.contains("Moved"));
    assertTrue(answer, answer.contains(id(thermostat) + " \"" + thermostat.getName() + "\" (thermostat) to lowvoltage.control"));
    assertTrue(answer, answer.contains("(RG6) to lowvoltage.coax"));
    assertTrue(answer, answer.contains("Left on electrical.low_voltage: " + id(other)));
    assertEquals("lowvoltage.control", HomeSystems.getLayer(thermostat));
    assertEquals("lowvoltage.data", HomeSystems.getLayer(jack));
    assertEquals("lowvoltage.coax", HomeSystems.getLayer(tv));
    assertEquals("lowvoltage.security", HomeSystems.getLayer(smoke));
    assertEquals("lowvoltage.data", getRun(data).system);
    assertEquals("The run keeps its id", dataId, id(data));
    assertSame(jack, getRun(data).from);
    assertEquals("lowvoltage.coax", getRun(coax).system);
    assertEquals("RG6", getRun(coax).size);
    assertEquals("lowvoltage.control", getRun(control).system);
    assertEquals("18/5", getRun(control).size);
    assertEquals("electrical.low_voltage", getRun(other).system);
    assertTrue(HomeItemTags.getTags(data).contains("lowvoltage.data"));
    assertFalse(HomeItemTags.getTags(data).contains("electrical.low_voltage"));
    String schedule = run("{\"action\":\"system_schedule\",\"type\":\"low_voltage\"}");
    assertFalse(schedule, schedule.contains(id(thermostat) + " | electrical.low_voltage"));

    // One step of undo
    this.homeController.undo();
    assertEquals("electrical.low_voltage", HomeSystems.getLayer(thermostat));
    assertEquals("electrical.low_voltage", HomeSystems.getLayer(smoke));
    assertEquals("electrical.low_voltage", getRun(data).system);
    assertEquals("electrical.low_voltage", getRun(coax).system);
    this.homeController.redo();
    assertEquals("lowvoltage.control", HomeSystems.getLayer(thermostat));
    assertEquals("lowvoltage.coax", getRun(coax).system);

    answer = run("{\"action\":\"migrate_low_voltage\"}");
    assertTrue(answer, answer.contains("Nothing to move"));
    assertTrue(answer, answer.contains(id(other)));
  }

  /**
   * A smoke detector on a circuit of the panel, wired with NM cable, is a 120 V alarm: the low voltage
   * schedule tells it and doesn't list its power cable, and its circuit counts it.
   */
  @Test
  public void testHardWiredSmokeDetector() {
    Wall wall = addRoom("Hall");
    run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall) + "\",\"offset\":60,\"side\":\"right\"}");
    HomePieceOfFurniture panel = last();
    run("{\"action\":\"add_device\",\"type\":\"smoke_detector\",\"x\":250,\"y\":200}");
    HomePieceOfFurniture wired = last();
    run("{\"action\":\"add_device\",\"type\":\"smoke_detector\",\"x\":400,\"y\":300}");
    HomePieceOfFurniture alarm = last();
    run("{\"action\":\"add_circuit\",\"name\":\"Up bath, hall & foyer\",\"panel\":\"" + id(panel) + "\",\"breaker\":25,\"amps\":15,"
        + "\"devices\":[\"" + id(wired) + "\"]}");
    HomePieceOfFurniture cable = addRun("\"system\":\"electrical.power\",\"size\":\"12/2 NM\",\"circuit\":\"Up bath, hall & foyer\","
        + "\"from\":\"" + id(panel) + "\",\"to\":\"" + id(wired) + "\"");
    addRun("\"system\":\"lowvoltage.security\",\"from\":\"" + id(alarm) + "\",\"to\":[10,-5,260]");

    String schedule = run("{\"action\":\"system_schedule\",\"type\":\"low_voltage\"}");
    assertTrue(schedule, schedule.contains(id(wired) + " | 120 V, interconnect"));
    assertFalse("A power cable isn't a low voltage run\n" + schedule, schedule.contains("12/2 NM"));
    assertFalse(schedule, schedule.contains(" | " + id(cable) + " | "));
    assertTrue(schedule, schedule.contains(id(alarm) + " | lowvoltage.security"));
    assertTrue(schedule, schedule.contains("1 smoke alarm is wired at 120 V"));
    // With the power devices of its circuit
    String panelSchedule = run("{\"action\":\"system_schedule\",\"type\":\"panel\"}");
    Matcher matcher = Pattern.compile("Up bath, hall & foyer[^\\n]*").matcher(panelSchedule);
    assertTrue(panelSchedule, matcher.find());
    assertTrue(panelSchedule, matcher.group().contains(" | 1 | 5 | "));
    assertTrue("Shown with the electrical devices in the plan", HomeSystems.isShown(wired, "electrical"));
    assertFalse(HomeSystems.isShown(alarm, "electrical"));
  }

  // ---- 4. Lists of changes of the points of a run ----

  /**
   * The drain of the report, under the floor, with its 5 points.
   */
  private HomePieceOfFurniture addDrain() {
    addRoom("Bath");
    return addRun("\"system\":\"plumbing.dwv\",\"size\":\"3 in PVC\",\"points\":[[900,300,-4],[900,388.5,-5],[795.1,388.5,-6],"
        + "[795.1,559.5,-6.7],[760,600,-7]]");
  }

  private static void assertPoint(double [] point, double x, double y, double height) {
    assertEquals(x, point [0], 0.01);
    assertEquals(y, point [1], 0.01);
    assertEquals(height, point [2], 0.01);
  }

  @Test
  public void testListOfInsertedPointsUsesTheNumbersBeforeTheCommand() {
    HomePieceOfFurniture drain = addDrain();
    String answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(drain) + "\",\"insert_point\":[{\"after\":2,\"x\":843.7,\"y\":388.5,"
        + "\"height\":-5.2},{\"after\":4,\"x\":795.1,\"y\":600,\"height\":-6.9}]}");
    double [][] points = getRun(drain).points;
    assertEquals(answer, 7, points.length);
    assertPoint(points [2], 843.7, 388.5, -5.2);
    assertPoint(points [3], 795.1, 388.5, -6);
    assertPoint(points [4], 795.1, 559.5, -6.7);
    assertPoint(points [5], 795.1, 600, -6.9);
    assertPoint(points [6], 760, 600, -7);
    assertTrue(answer, answer.contains("point 3 added at (843.7, 388.5) at -5.2 cm"));
    assertTrue(answer, answer.contains("point 6 added at (795.1, 600) at -6.9 cm"));
    assertTrue(answer, answer.contains("before this command"));
    assertFalse("It falls all the way\n" + answer, answer.contains("drain_uphill"));
    assertFalse(answer, answer.contains("run_doubles_back"));
    this.homeController.undo();
    assertEquals(5, getRun(drain).points.length);

    // Moves, inserts and removals in one command: every number is the one before it
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(drain) + "\",\"insert_point\":{\"after\":1,\"x\":900,\"y\":340},"
        + "\"remove_point\":[3],\"move_point\":[{\"index\":5,\"height\":-8},{\"index\":4,\"y\":560}]}");
    points = getRun(drain).points;
    assertEquals(answer, 5, points.length);
    assertPoint(points [0], 900, 300, -4);
    assertPoint(points [1], 900, 340, -4);
    assertPoint(points [2], 900, 388.5, -5);
    assertPoint(points [3], 795.1, 560, -6.7);
    assertPoint(points [4], 760, 600, -8);
    assertTrue(answer, answer.contains("point 3 removed"));
    assertTrue(answer, answer.contains("point 5 moved"));
    this.homeController.undo();

    // A list of removals and of moves
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(drain) + "\",\"remove_point\":[2,4],\"move_point\":{\"index\":3,\"x\":800}}");
    points = getRun(drain).points;
    assertEquals(answer, 3, points.length);
    assertPoint(points [1], 800, 388.5, -6);
    assertPoint(points [2], 760, 600, -7);
    String help = AssistantHelp.getHelp("modify_run", null, null);
    assertTrue(help, help.contains("BEFORE the command"));
  }

  @Test
  public void testDrainThatRisesAndRunThatDoublesBackAreTold() {
    HomePieceOfFurniture drain = addDrain();
    String check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("drain_uphill") || check.contains("run_doubles_back"));
    // The path the report got: the new point after the old point 3, back over the next part
    String answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(drain) + "\",\"points\":[[900,300,-4],[900,388.5,-5],"
        + "[843.7,388.5,-5.2],[795.1,388.5,-6],[795.1,600,-6.9],[795.1,559.5,-6.7],[760,600,-7]]}");
    assertTrue(answer, answer.contains("[drain_uphill] " + id(drain)));
    assertTrue(answer, answer.contains("rises 0.2 cm from point 5 to point 6"));
    assertTrue(answer, answer.contains("[run_doubles_back] " + id(drain)));
    assertTrue(answer, answer.contains("from point 5 to point 6 over 40.5 cm of the part from point 4 to point 5"));
    check = run("{\"action\":\"check_systems\"}");
    assertTrue(check, check.contains("- warning [drain_uphill] " + id(drain)));
    assertTrue(check, check.contains("- warning [run_doubles_back] " + id(drain)));

    // A drain drawn from its outlet falls toward its first point
    HomePieceOfFurniture reversed = addRun("\"system\":\"plumbing.dwv\",\"points\":[[100,500,-10],[300,500,-6],[300,450,-5]]");
    check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("[drain_uphill] " + id(reversed)));
    // Its stack and its vent go up
    HomePieceOfFurniture stack = addRun("\"system\":\"plumbing.dwv\",\"points\":[[400,-5,45],[400,-5,-8],[400,100,-10]]");
    check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("[drain_uphill] " + id(stack)));
    // A cable that goes back over itself
    HomePieceOfFurniture cable = addRun("\"system\":\"electrical.power\",\"points\":[[0,-5,260],[200,-5,260],[120,-5,260],[120,-5,30]]");
    check = run("{\"action\":\"check_systems\"}");
    assertTrue(check, check.contains("- warning [run_doubles_back] " + id(cable)));
  }

  // ---- 5. Smaller items ----

  @Test
  public void testEveryCommandOfTheSystemsHasAHelpEntry() {
    String [] names = {"add_device", "modify_device", "adopt_device", "add_panel", "connect", "set_device_state", "add_circuit",
        "modify_circuit", "delete_circuit", "list_circuits", "import_directory", "system_schedule", "add_bath_accessory",
        "auto_layout_systems", "check_systems", "set_plan_preset", "add_run", "route_circuit", "reroute", "list_devices",
        "modify_run", "split_run", "join_runs", "list_runs", "migrate_low_voltage", "list_wall_items", "set_wall_studs",
        "list_wall_studs"};
    for (String name : names) {
      String help = AssistantHelp.getHelp(name, null, null);
      assertFalse(name + ": " + help, help.contains("has no entry of its own") || help.startsWith("No command"));
      assertTrue(name + ": " + help, help.contains("\nSyntax: {\"action\":\""));
    }
    String help = AssistantHelp.getHelp("route_circuit", null, null);
    assertTrue(help, help.startsWith("route_circuit\nSyntax: {\"action\":\"route_circuit\""));
    assertTrue(help, help.contains("reroute"));
    // Every command name of the reference
    Matcher matcher = Pattern.compile("\\{\"action\":\"(\\w+)\"").matcher(HomeAssistantContext.getCommandReference());
    List<String> missing = new ArrayList<String>();
    while (matcher.find()) {
      help = AssistantHelp.getHelp(matcher.group(1), null, null);
      if (!help.contains("\nSyntax: ") && !missing.contains(matcher.group(1))) {
        missing.add(matcher.group(1));
      }
    }
    assertTrue("Commands of the reference without help: " + missing, missing.isEmpty());
    assertTrue(AssistantHelp.getHelp(null, null, null).contains("\n  reroute - "));
  }

  /**
   * A room with a panel, an outlet on a circuit and the cable between them, routed by add_run.
   */
  private HomePieceOfFurniture [] addCircuit() {
    Wall wall = addRoom("Office");
    Wall bottom = null;
    for (Wall other : this.home.getWalls()) {
      if (Math.abs(other.getYStart() - 405) < 0.1 && Math.abs(other.getYEnd() - 405) < 0.1) {
        bottom = other;
      }
    }
    run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall) + "\",\"offset\":60,\"side\":\"right\"}");
    HomePieceOfFurniture panel = last();
    run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(bottom) + "\",\"offset\":250,\"side\":\"right\"}");
    HomePieceOfFurniture outlet = last();
    run("{\"action\":\"add_circuit\",\"name\":\"Office\",\"panel\":\"" + id(panel) + "\",\"breaker\":3,\"amps\":20,"
        + "\"devices\":[\"" + id(outlet) + "\"]}");
    HomePieceOfFurniture cable = addRun("\"from\":\"" + id(panel) + "\",\"to\":\"" + id(outlet) + "\",\"size\":\"12/2 NM\","
        + "\"circuit\":\"Office\"");
    return new HomePieceOfFurniture [] {panel, outlet, cable, null};
  }

  @Test
  public void testRerouteKeepsTheRunAndItsId() {
    HomePieceOfFurniture [] pieces = addCircuit();
    HomePieceOfFurniture outlet = pieces [1];
    HomePieceOfFurniture cable = pieces [2];
    String cableId = id(cable);
    assertEquals("assumed", getRun(cable).status);
    int pointCount = getRun(cable).points.length;
    // Edited by hand: a point pulled into the room
    run("{\"action\":\"modify_run\",\"id\":\"" + cableId + "\",\"move_point\":{\"index\":2,\"x\":250,\"y\":200},\"status\":\"assumed\"}");
    assertTrue(getRun(cable).fixed);
    double editedLength = getRun(cable).length;
    cable.setName("Office home run");
    int count = this.home.getFurniture().size();

    String answer = run("{\"action\":\"reroute\",\"ids\":[\"" + cableId + "\"]}");
    assertTrue(answer, answer.contains("Routed again 1 run"));
    assertTrue(answer, answer.contains(cableId + " \"Office home run\""));
    assertTrue(answer, answer.contains("edited by hand"));
    assertTrue(answer, answer.contains("it was "));
    assertTrue("The same piece, with its id", this.home.getFurniture().contains(cable));
    assertEquals(count, this.home.getFurniture().size());
    assertEquals(cableId, id(cable));
    HomeSystems.Run run = getRun(cable);
    assertFalse("It follows its devices again", run.fixed);
    assertEquals("12/2 NM", run.size);
    assertEquals("Office", run.circuit);
    assertEquals("assumed", run.status);
    assertSame(pieces [0], run.from);
    assertSame(outlet, run.to);
    assertEquals(pointCount, run.points.length);
    assertTrue(Math.abs(run.length - editedLength) > 1);
    assertEquals("Office home run", cable.getName());
    this.homeController.undo();
    assertTrue(getRun(cable).fixed);
    assertEquals(editedLength, getRun(cable).length, 0.01);
    this.homeController.redo();

    // The runs of a circuit, and what can't be routed
    answer = run("{\"action\":\"reroute\",\"circuit\":\"Office\"}");
    assertTrue(answer, answer.contains("Routed again 1 run"));
    assertTrue(answer, answer.contains("for the circuit \"Office\""));
    answer = run("{\"action\":\"reroute\",\"ids\":[\"" + id(outlet) + "\"]}");
    assertTrue(answer, answer.contains("isn't a run"));
    answer = run("{\"action\":\"reroute\",\"circuit\":\"Nowhere\"}");
    assertTrue(answer, answer.contains("no run is on the circuit"));
  }

  @Test
  public void testRunsEditedByHandAreToldWhenTheirDeviceMoves() {
    HomePieceOfFurniture [] pieces = addCircuit();
    HomePieceOfFurniture outlet = pieces [1];
    HomePieceOfFurniture cable = pieces [2];
    String cableId = id(cable);
    run("{\"action\":\"modify_run\",\"id\":\"" + cableId + "\",\"move_point\":{\"index\":2,\"height\":270},\"status\":\"assumed\"}");
    assertTrue(getRun(cable).fixed);
    double [] end = getRun(cable).points [getRun(cable).points.length - 1].clone();

    String answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"offset\":100}");
    assertTrue(answer, answer.contains("1 run edited by hand stays where it is: " + cableId));
    assertTrue(answer, answer.contains("{\"action\":\"reroute\",\"ids\":[\"" + cableId + "\"]}"));
    assertTrue(answer, answer.contains("keep_route"));
    assertEquals(end [0], getRun(cable).points [getRun(cable).points.length - 1][0], 0.01);
    String check = run("{\"action\":\"check_systems\"}");
    assertTrue(check, check.contains("- warning [run_detached] " + cableId));
    assertTrue(check, check.contains("edited by hand"));

    // "keep_route":false lets it follow its devices again, with the points it has until then
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + cableId + "\",\"keep_route\":false}");
    assertTrue(answer, answer.contains("routed again when one of its devices moves"));
    assertFalse(getRun(cable).fixed);
    assertEquals(270, getRun(cable).points [1][2], 0.01);
    this.homeController.undo();
    assertTrue(getRun(cable).fixed);
    this.homeController.redo();
    run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"offset\":300}");
    HomeSystems.Run rerouted = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (HomeSystems.isRun(piece) && getRun(piece).to == outlet) {
        rerouted = getRun(piece);
      }
    }
    assertNotNull(rerouted);
    assertEquals(outlet.getX(), rerouted.points [rerouted.points.length - 1][0], 1);
    check = run("{\"action\":\"check_systems\"}");
    assertFalse(check, check.contains("[run_detached]"));
    // "keep_route":true keeps a routed run where it is
    HomePieceOfFurniture routed = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (HomeSystems.isRun(piece)) {
        routed = piece;
      }
    }
    run("{\"action\":\"modify_run\",\"id\":\"" + id(routed) + "\",\"keep_route\":true}");
    assertTrue(getRun(routed).fixed);
    assertEquals("assumed", getRun(routed).status);
    assertTrue(AssistantHelp.getHelp("modify_run", null, null).contains("keep_route"));
  }

  @Test
  public void testCheckSystemsSeverityAndUnknownKeys() {
    Wall wall = addRoom("Bedroom");
    run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(wall) + "\",\"offset\":100,\"side\":\"right\"}");
    String all = run("{\"action\":\"check_systems\"}");
    assertTrue(all, all.contains("- warning [smoke_detector_missing]"));
    assertTrue(all, all.contains("- info "));
    Matcher matcher = Pattern.compile("(\\d+) warnings?, (\\d+) info").matcher(all);
    assertTrue(all, matcher.find());
    String summary = matcher.group();

    String warnings = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertTrue(warnings, warnings.contains("- warning [smoke_detector_missing]"));
    assertFalse(warnings, warnings.contains("- info "));
    assertTrue("The first line counts everything\n" + warnings, warnings.contains(summary));
    assertTrue(warnings, warnings.contains("\"severity\":\"info\""));
    assertFalse(warnings, warnings.contains("ignored the key"));
    assertEquals(all, run("{\"action\":\"check_systems\",\"severity\":\"info\"}"));

    String unknown = run("{\"action\":\"check_systems\",\"minimum\":\"warning\"}");
    assertTrue(unknown, unknown.contains("check_systems ignored the key [minimum]"));
    assertTrue(unknown, unknown.contains("severity"));
    String wrong = run("{\"action\":\"check_systems\",\"severity\":\"loud\"}");
    assertTrue(wrong, wrong.contains("\"severity\" is warning or info"));
  }

  private static int differences(BufferedImage image1, BufferedImage image2, int x, int y, int width, int height) {
    int count = 0;
    for (int i = Math.max(0, x); i < Math.min(image1.getWidth(), x + width); i++) {
      for (int j = Math.max(0, y); j < Math.min(image1.getHeight(), y + height); j++) {
        if (image1.getRGB(i, j) != image2.getRGB(i, j)) {
          count++;
        }
      }
    }
    return count;
  }

  @Test
  public void testPlanPictureHighlightsACircuit() throws Exception {
    HomePieceOfFurniture [] pieces = addCircuit();
    Wall wall = new ArrayList<Wall>(this.home.getWalls()).get(0);
    run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(wall) + "\",\"offset\":40,\"side\":\"right\",\"circuit\":\"Other\"}");
    String area = "\"area\":{\"x\":-50,\"y\":-50,\"width\":600,\"height\":500},\"max_size\":1000,\"preset\":\"electrical\"";
    Map<String, Object> plain = call("get_plan_image", area);
    Map<String, Object> highlighted = call("get_plan_image", area + ",\"highlight_circuit\":\"Office\"");
    assertEquals(String.valueOf(highlighted.get("isError")), Boolean.FALSE, highlighted.get("isError"));
    assertTrue(text(highlighted), text(highlighted).contains("The circuit \"Office\" is highlighted"));
    assertTrue(text(highlighted), text(highlighted).contains("1 run"));
    BufferedImage plainImage = image(plain);
    BufferedImage highlightedImage = image(highlighted);
    save(plainImage, "5-plan-circuit-plain.png");
    save(highlightedImage, "5-plan-circuit-highlighted.png");
    assertEquals(plainImage.getWidth(), highlightedImage.getWidth());
    assertTrue("The picture shows the highlight",
        differences(plainImage, highlightedImage, 0, 0, plainImage.getWidth(), plainImage.getHeight()) > 200);
    assertNull("For this picture only", this.home.getProperty("systemsHighlightedCircuit"));
    // A home that shows no device gets the electrical preset for the picture
    run("{\"action\":\"set_plan_preset\",\"preset\":\"architectural\"}");
    highlighted = call("get_plan_image", "\"highlight_circuit\":\"Office\",\"area\":{\"x\":-50,\"y\":-50,\"width\":600,\"height\":500}");
    assertTrue(text(highlighted), text(highlighted).contains("with the electrical preset"));
    assertEquals("architectural", HomeSystems.getPreset(this.home.getProperty(HomeSystems.PRESET_PROPERTY)));

    Map<String, Object> unknown = call("get_plan_image", area + ",\"highlight_circuit\":\"Nowhere\"");
    assertEquals(Boolean.TRUE, unknown.get("isError"));
    assertTrue(text(unknown), text(unknown).contains("Office"));
    assertNotNull(pieces [0]);
  }

  private BufferedImage paint(PlanComponent plan) {
    plan.setSize(plan.getPreferredSize());
    BufferedImage image = new BufferedImage(plan.getWidth(), plan.getHeight(), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    g2D.setColor(Color.WHITE);
    g2D.fillRect(0, 0, image.getWidth(), image.getHeight());
    plan.paint(g2D);
    g2D.dispose();
    return image;
  }

  /**
   * The long name of a panel is written short in the plan, and the name of a device that would cover the
   * name of a room is written beside it.
   */
  @Test
  public void testLongAndOverlappingNamesOfDevicesInThePlan() throws Exception {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Laundry Room\",\"x\":0,\"y\":0,\"width\":260,\"depth\":200,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Coat Closet\",\"x\":270,\"y\":0,\"width\":160,\"depth\":90,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Pantry\",\"x\":270,\"y\":100,\"width\":160,\"depth\":100,"
        + "\"thickness\":10,\"height\":250}");
    Wall wall = null;
    for (Wall other : this.home.getWalls()) {
      if (Math.abs(other.getXStart() - 265) < 0.1 && Math.abs(other.getXEnd() - 265) < 0.1 && wall == null) {
        wall = other;
      }
    }
    assertNotNull(wall);
    String longName = "Main panel (GE PowerMark Plus load center, 40 spaces, laundry room)";
    run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall) + "\",\"offset\":45,\"label\":\"" + longName + "\"}");
    HomePieceOfFurniture panel = last();
    assertEquals(longName, panel.getName());
    run("{\"action\":\"set_plan_preset\",\"preset\":\"electrical\"}");
    // A selected device shows its whole name, where its handles are
    this.home.setSelectedItems(new ArrayList<com.eteks.sweethome3d.model.Selectable>());
    PlanComponent plan = SystemsPalette.findPlanComponent((Component)this.homeController.getPlanController().getView());
    assertNotNull(plan);
    plan.setIconsLoadedBeforePainting(true);
    plan.setScale(2);
    BufferedImage longImage = paint(plan);
    save(longImage, "5-plan-long-panel-name.png");
    panel.setName("Main panel");
    BufferedImage shortImage = paint(plan);
    assertEquals("The long name is written as its short form", 0,
        differences(longImage, shortImage, 0, 0, longImage.getWidth(), longImage.getHeight()));
    assertEquals("The piece keeps its name", "Main panel", panel.getName());
    panel.setName(longName);

    // The name of a device set on the name of a room is written beside it
    Room closet = null;
    for (Room room : this.home.getRooms()) {
      if ("Coat Closet".equals(room.getName())) {
        closet = room;
      }
    }
    assertNotNull(closet);
    panel.setNameVisible(false);
    BufferedImage withoutName = paint(plan);
    panel.setNameVisible(true);
    panel.setNameXOffset(closet.getXCenter() + closet.getNameXOffset() - panel.getX());
    panel.setNameYOffset(closet.getYCenter() + closet.getNameYOffset() - panel.getY());
    BufferedImage moved = paint(plan);
    save(moved, "5-plan-panel-name-on-room-name.png");
    TextStyle style = closet.getNameStyle() != null ? closet.getNameStyle() : this.preferences.getDefaultTextStyle(Room.class);
    float [][] bounds = plan.getTextBounds(closet.getName(), style, closet.getXCenter() + closet.getNameXOffset(),
        closet.getYCenter() + closet.getNameYOffset(), 0);
    int x = Math.round((bounds [0][0] - plan.convertXPixelToModel(0)) * plan.getScale());
    int y = Math.round((bounds [0][1] - plan.convertYPixelToModel(0)) * plan.getScale());
    int width = Math.round((bounds [2][0] - bounds [0][0]) * plan.getScale());
    int height = Math.round((bounds [2][1] - bounds [0][1]) * plan.getScale());
    assertTrue(width > 20 && height > 5);
    assertEquals("The name of the room isn't covered", 0, differences(withoutName, moved, x, y, width, height));
    assertTrue("The name of the device is written somewhere",
        differences(withoutName, moved, 0, 0, moved.getWidth(), moved.getHeight()) > 50);
  }

  /**
   * The camera of inspect_room stands out of the stairs that fill the middle of a stairwell.
   */
  @Test
  public void testInspectRoomStandsOutOfFurniture() throws Exception {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Stairwell\",\"x\":0,\"y\":0,\"width\":120,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    Room stairwell = this.home.getRooms().get(0);
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    HomePieceOfFurniture stairs = new HomePieceOfFurniture(new CatalogPieceOfFurniture(
        "Quarter turn staircase with landing", dummy, dummy, 100, 220, 280, true, false));
    stairs.setX(60);
    stairs.setY(130);
    this.home.addPieceOfFurniture(stairs);
    // A table under the eyes doesn't count
    HomePieceOfFurniture table = new HomePieceOfFurniture(new CatalogPieceOfFurniture("Table", dummy, dummy, 60, 60, 75, true, false));
    table.setX(60);
    table.setY(330);
    this.home.addPieceOfFurniture(table);
    assertTrue("The middle of the room is in the stairs", stairs.containsPoint(stairwell.getXCenter(), stairwell.getYCenter(), 0));

    HomeViewpoints.RoomInspection inspection = HomeViewpoints.inspectRoom(this.home, stairwell);
    assertNotNull(inspection);
    assertFalse("The camera at " + inspection.getX() + ", " + inspection.getY() + " stands in the stairs",
        stairs.containsPoint(inspection.getX(), inspection.getY(), 10));
    assertTrue(stairwell.containsPoint(inspection.getX(), inspection.getY(), 0));
    for (int i = 0; i < 5; i++) {
      HomeViewpoints.Pose pose = inspection.getPoses() [i];
      assertFalse("The view " + i + " is taken from the stairs", stairs.containsPoint(pose.getX(), pose.getY(), 10));
    }

    // Stairs that fill the room leave no place: the camera stays, and it is told
    stairs.setDepth(396);
    stairs.setWidth(118);
    stairs.setY(200);
    inspection = HomeViewpoints.inspectRoom(this.home, stairwell);
    assertNotNull(inspection);
    assertTrue(stairwell.containsPoint(inspection.getX(), inspection.getY(), 0));
  }
}

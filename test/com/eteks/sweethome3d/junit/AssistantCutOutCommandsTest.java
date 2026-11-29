/*
 * AssistantCutOutCommandsTest.java 29 nov. 2026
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

import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.j3d.ModelManager;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the opening that a staircase cuts in the floors above it, set as a rectangle or an outline
 * placed from its center. The area checked is the one the 3D view cuts.
 * @author Sweet Home 3D contributors
 */
public class AssistantCutOutCommandsTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private HomePieceOfFurniture     stairs;

  /**
   * Stairs of 100 x 300 cm centered at (500, 400) on the ground floor, under a room of the level above.
   */
  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    Level ground = new Level("Level 0", 0, 12, 250);
    Level upstairs = new Level("Level 1", 262, 12, 240);
    this.home.addLevel(ground);
    this.home.addLevel(upstairs);
    Room room = new Room(new float [][] {{0, 0}, {1000, 0}, {1000, 800}, {0, 800}});
    room.setName("Upstairs hallway");
    this.home.addRoom(room);
    room.setLevel(upstairs);
    UserPreferences preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    this.stairs = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    this.stairs.setName("Stairs");
    this.stairs.setWidth(100);
    this.stairs.setDepth(300);
    this.stairs.setHeight(262);
    this.stairs.setX(500);
    this.stairs.setY(400);
    this.stairs.setStaircaseCutOutShape("M0,0 v1 h1 v-1 z");
    this.home.addPieceOfFurniture(this.stairs);
    this.stairs.setLevel(ground);
  }

  @After
  public void tearDown() {
    Locale.setDefault(this.previousLocale);
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private String run(String commands) {
    HomeItemIds.ensureIds(this.home);
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands.replace("$", HomeItemIds.getId(this.stairs))
        + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  /**
   * Checks the bounds of the area that the 3D view cuts in the floors.
   */
  private void assertCut(String message, double minX, double minY, double maxX, double maxY) {
    Area area = ModelManager.getInstance().getAreaOnFloor(this.stairs);
    Rectangle2D bounds = area.getBounds2D();
    assertEquals(message, minX, bounds.getMinX(), 0.05);
    assertEquals(message, minY, bounds.getMinY(), 0.05);
    assertEquals(message, maxX, bounds.getMaxX(), 0.05);
    assertEquals(message, maxY, bounds.getMaxY(), 0.05);
  }

  /**
   * An opening cut in the roof over it too, as the shaft of a skylight.
   */
  @Test
  public void testOpeningCutInRoof() {
    run("{\"action\":\"add_roof\",\"level\":\"Level 1\",\"points\":[[0,0],[1000,0],[1000,800],[0,800]],"
        + "\"eave_height\":240,\"pitch\":30,\"overhang\":20,\"type\":\"hip\"}");
    HomePieceOfFurniture roof = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertNotNull(roof.getProperty("assistantRoofSpec"));
    assertFalse(roof.getProperty("assistantRoofSpec").contains("holes"));
    String answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"front\":0},\"cuts\":[\"floors\",\"ceilings\",\"roofs\"]}");
    assertTrue(answer, answer.contains("The opening was cut as a hole in 1 roof"));
    String spec = roof.getProperty("assistantRoofSpec");
    assertTrue(spec, spec.contains("\"holes\":[[[450,250],[550,250],[550,400],[450,400]]]"));
    // Floors and ceilings both: nothing kept about the parts
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_PARTS_PROPERTY));
    // The roof has nothing over the opening anymore: 1.5 m2 of the room under it see no roof
    Room hallway = this.home.getRooms().get(0);
    HomeItemIds.ensureIds(this.home);
    answer = run("{\"action\":\"modify_room\",\"id\":\"" + HomeItemIds.getId(hallway) + "\",\"ceiling\":\"follow_roof\"}");
    assertTrue(answer, answer.contains("1.5 m2 of the room have no roof above them"));
    // The hole follows the piece: moved by hand 100 cm to the right, it is cut again at the next command
    this.stairs.setX(600);
    answer = run("{\"action\":\"describe_item\",\"id\":\"$\"}");
    assertTrue(answer, answer.contains("followed the openings of the pieces that cut them"));
    spec = roof.getProperty("assistantRoofSpec");
    assertTrue(spec, spec.contains("\"holes\":[[[550,250],[650,250],[650,400],[550,400]]]"));
    // Set again, the opening replaces its hole; a piece that cuts nothing anymore leaves none
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"back\":0},\"cuts\":[\"floors\",\"ceilings\",\"roofs\"]}");
    spec = roof.getProperty("assistantRoofSpec");
    assertTrue(spec, spec.contains("\"holes\":[[[550,400],[650,400],[650,550],[550,550]]]"));
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"mode\":\"none\"}");
    spec = roof.getProperty("assistantRoofSpec");
    assertTrue(spec, spec.contains("\"holes\":[]"));
    this.homeController.undo();
    assertTrue(roof.getProperty("assistantRoofSpec").contains("[550,400]"));
    this.stairs.setX(500);
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"front\":0},\"cuts\":[\"floors\",\"ceilings\",\"roofs\"]}");
    // The holes of a roof are removed as they were given
    answer = run("{\"action\":\"modify_roof\",\"roof\":\"" + HomeItemIds.getId(roof) + "\",\"holes\":[]}");
    assertTrue(answer, answer.contains("Modified the roof"));
    assertTrue(roof.getProperty("assistantRoofSpec").contains("\"holes\":[]"));
    // A roof only is cut by its own command
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"cuts\":[\"roofs\"]}");
    assertTrue(answer, answer.contains("to cut a roof only"));
  }

  /**
   * Several openings of a piece, each with its outline and its heights, as the 3D view cuts them.
   */
  @Test
  public void testVolumes() {
    Level ground = this.home.getLevels().get(0);
    Level upstairs = this.home.getLevels().get(1);
    // The back half of the stairs up to their top, for floors only, and their front half up to 100 cm
    String answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"volumes\":["
        + "{\"rect\":{\"front\":0},\"cuts\":[\"floors\"]},{\"rect\":{\"back\":0},\"top\":100}]}");
    assertTrue(answer, answer.contains("cuts 2 volumes in the floors and the ceilings it passes: 1: the outline "
        + "[[450,250],[550,250],[550,400],[450,400]] of the plan from 0 to 262 cm above its bottom (floors only); 2: the outline "));
    assertTrue(answer, answer.contains("from 0 to 100 cm above its bottom"));
    // The floor upstairs is open over the back half only
    Area floorCut = com.eteks.sweethome3d.j3d.Room3D.getCutOutArea(this.stairs, true, upstairs, false);
    assertNotNull(floorCut);
    Rectangle2D bounds = floorCut.getBounds2D();
    assertEquals(450, bounds.getMinX(), 0.05);
    assertEquals(250, bounds.getMinY(), 0.05);
    assertEquals(550, bounds.getMaxX(), 0.05);
    assertEquals(400, bounds.getMaxY(), 0.05);
    // No ceiling is cut: the first volume cuts floors only, and the second one stops at 100 cm
    assertNull(com.eteks.sweethome3d.j3d.Room3D.getCutOutArea(this.stairs, false, ground, true));
    assertNull(com.eteks.sweethome3d.j3d.Room3D.getCutOutArea(this.stairs, false, upstairs, false));
    // A version that doesn't know volumes cuts all the outlines
    assertCut("every outline", 450, 250, 550, 550);

    this.homeController.undo();
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_VOLUMES_PROPERTY));
    bounds = com.eteks.sweethome3d.j3d.Room3D.getCutOutArea(this.stairs, true, upstairs, false).getBounds2D();
    assertEquals(550, bounds.getMaxY(), 0.05);
    this.homeController.redo();
    // One opening replaces the volumes
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"mode\":\"footprint\"}");
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_VOLUMES_PROPERTY));
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"volumes\":[{\"rect\":{\"front\":0},\"size\":3}]}");
    assertTrue(answer, answer.contains("\"size\" isn't a key of a volume"));
  }

  /**
   * The opening computed from the steps: where the floor above is less than the headroom over them.
   */
  @Test
  public void testHeadroomMode() {
    this.home.setSelectedLevel(this.home.getLevels().get(0));
    String added = run("{\"action\":\"add_stairs\",\"x\":250,\"y\":400,\"width\":100,\"shape\":\"straight\"}");
    HomePieceOfFurniture newStairs = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertNotNull(added, newStairs.getProperty("assistantStairsFlights"));
    HomeItemIds.ensureIds(this.home);
    String id = HomeItemIds.getId(newStairs);
    // The only flight: its rectangle from the center of the piece, its direction and the heights of its ends
    String flights = newStairs.getProperty("assistantStairsFlights");
    String [] values = flights.substring(flights.indexOf('|') + 1).split(";") [0].split(",");
    float [] flight = new float [8];
    for (int i = 0; i < 8; i++) {
      flight [i] = Float.parseFloat(values [i].trim());
    }
    double run = flight [4] != 0 ? Math.abs(flight [2] - flight [0]) : Math.abs(flight [3] - flight [1]);
    // The underside of the floor upstairs is 250 cm above the floor: a step needs the opening from 250 - 203.2 = 46.8 cm
    double start = (46.8 - flight [6]) / (flight [7] - flight [6]);
    assertTrue(flights, start > 0.05 && start < 0.5);

    String answer = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"set_cutout\",\"id\":\""
        + id + "\",\"mode\":\"headroom\"}]}").getCommands());
    assertTrue(answer, answer.contains("leaves 203.2 cm over each step under the floor of Level 1"));
    assertTrue(answer, answer.contains("it starts at the step 46.8 cm high"));
    Rectangle2D bounds = ModelManager.getInstance().getAreaOnFloor(newStairs).getBounds2D();
    double length = Math.cos(newStairs.getAngle()) * Math.cos(newStairs.getAngle()) > 0.5
        ? (flight [4] != 0 ? bounds.getWidth() : bounds.getHeight())
        : (flight [4] != 0 ? bounds.getHeight() : bounds.getWidth());
    assertEquals(answer, (1 - start) * run, length, 2);
    // A higher headroom opens more of the flight, and one that every step has opens nothing
    answer = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"set_cutout\",\"id\":\""
        + id + "\",\"mode\":\"headroom\",\"headroom\":230}]}").getCommands());
    Rectangle2D larger = ModelManager.getInstance().getAreaOnFloor(newStairs).getBounds2D();
    assertTrue(answer, larger.getWidth() * larger.getHeight() > bounds.getWidth() * bounds.getHeight() + 100);
    this.homeController.undo();
    Rectangle2D undone = ModelManager.getInstance().getAreaOnFloor(newStairs).getBounds2D();
    assertEquals(bounds.getWidth() * bounds.getHeight(), undone.getWidth() * undone.getHeight(), 1);

    // With that opening every step has its headroom; with an opening of 40 x 40 cm, the steps under the floor are reported
    String check = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"check_home\"}]}").getCommands());
    assertFalse(check, check.contains("[stair_headroom]"));
    assertFalse(check, check.contains("[cutout_empty]"));
    this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"set_cutout\",\"id\":\"" + id
        + "\",\"rect\":{\"left\":20,\"right\":20,\"front\":20,\"back\":20}}]}").getCommands());
    check = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"check_home\"}]}").getCommands());
    assertTrue(check, check.contains("warning [stair_headroom] " + id));
    assertTrue(check, check.contains("has steps with less than 203.2 cm under the floor of R1 \"Upstairs hallway\" (Level 1)"));
    assertTrue(check, check.contains("\"mode\":\"headroom\"} opens the floor over these steps"));
    // An opening that stops under the floor cuts nothing
    this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"set_cutout\",\"id\":\"" + id
        + "\",\"top\":100}]}").getCommands());
    check = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"check_home\"}]}").getCommands());
    assertTrue(check, check.contains("info [cutout_empty] " + id));
  }

  /**
   * The heights between which stairs cut, and what they cut, as the 3D view reads them.
   */
  @Test
  public void testVerticalLimits() {
    float [] elevations = com.eteks.sweethome3d.j3d.Room3D.getCutOutElevations(this.stairs);
    assertEquals(0, elevations [0], 0.001f);
    assertEquals(262, elevations [1], 0.001f);
    assertTrue(com.eteks.sweethome3d.j3d.Room3D.isCutOutPart(this.stairs, true));
    assertTrue(com.eteks.sweethome3d.j3d.Room3D.isCutOutPart(this.stairs, false));

    // The opening stops 20 cm under the top of the stairs, and cuts floors only
    String answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"top\":242,\"cuts\":[\"floors\"]}");
    assertTrue(answer, answer.contains("between 0 and 242 cm above its bottom (floors only)"));
    // The floor upstairs is 12 cm thick under 262 cm: the opening doesn't reach it anymore
    assertTrue(answer, answer.contains("no floor of a room is over it"));
    elevations = com.eteks.sweethome3d.j3d.Room3D.getCutOutElevations(this.stairs);
    assertEquals(242, elevations [1], 0.001f);
    assertTrue(com.eteks.sweethome3d.j3d.Room3D.isCutOutPart(this.stairs, true));
    assertFalse(com.eteks.sweethome3d.j3d.Room3D.isCutOutPart(this.stairs, false));
    assertEquals("242", this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_TOP_PROPERTY));
    assertEquals("floors", this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_PARTS_PROPERTY));
    // The outline didn't change
    assertCut("footprint", 450, 250, 550, 550);
    this.homeController.undo();
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_TOP_PROPERTY));
    assertTrue(com.eteks.sweethome3d.j3d.Room3D.isCutOutPart(this.stairs, false));
    this.homeController.redo();

    // From 100 cm above the bottom up to the floor upstairs, with a new outline in the same command
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"front\":0},\"bottom\":100,\"top\":262,"
        + "\"cuts\":[\"floors\",\"ceilings\"]}");
    assertCut("upper flight", 450, 250, 550, 400);
    assertTrue(answer, answer.contains("between 100 and 262 cm above its bottom: it opens the floor of R1"));
    elevations = com.eteks.sweethome3d.j3d.Room3D.getCutOutElevations(this.stairs);
    assertEquals(100, elevations [0], 0.001f);
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_PARTS_PROPERTY));
    // null puts back the bottom and the top of the piece
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"bottom\":null,\"top\":null}");
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_BOTTOM_PROPERTY));
    assertNull(this.stairs.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_TOP_PROPERTY));
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"bottom\":300}");
    assertTrue(answer, answer.contains("would start at 300 cm and stop at 262 cm"));
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"cuts\":[\"walls\"]}");
    assertTrue(answer, answer.contains("\"cuts\" lists"));
  }

  @Test
  public void testRectangleInEveryDirection() {
    assertCut("footprint", 450, 250, 550, 550);
    String answer = run("{\"action\":\"describe_item\",\"id\":\"$\"}");
    assertTrue(answer, answer.contains("over its whole footprint"));
    assertTrue(answer, answer.contains("it opens the floor of R1 \"Upstairs hallway\" on Level 1 over 3 m2"));

    // Only the upper flight, at the back of the stairs
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"front\":0}}");
    assertCut("upper flight", 450, 250, 550, 400);
    assertTrue(answer, answer.contains("over the outline [[450,250],[550,250],[550,400],[450,400]] of the plan"));
    assertTrue(answer, answer.contains("it opens the floor of R1 \"Upstairs hallway\" on Level 1 over 1.5 m2"));
    this.homeController.undo();
    assertCut("undone", 450, 250, 550, 550);
    this.homeController.redo();
    assertCut("redone", 450, 250, 550, 400);

    // A well wider on one side and longer than the stairs at the back, then moved
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"left\":80,\"right\":50,\"back\":200,\"front\":-20}}");
    assertCut("wider", 420, 200, 550, 380);
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"margins\":{\"left\":10,\"right\":-10,\"front\":5,\"back\":20},\"offset\":{\"right\":7,\"front\":-3}}");
    assertCut("margins and offset", 450 - 10 + 7, 250 - 20 - 3, 550 - 10 + 7, 550 + 5 - 3);

    // The opening turns, moves and stretches with the piece
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"front\":0}}");
    this.stairs.setAngle((float)Math.toRadians(90));
    // The back of a piece turned by 90 degrees is toward +x
    assertCut("turned", 500, 350, 650, 450);
    this.stairs.setAngle((float)Math.toRadians(210));
    Area turned = ModelManager.getInstance().getAreaOnFloor(this.stairs);
    double cos = Math.cos(Math.toRadians(210));
    double sin = Math.sin(Math.toRadians(210));
    // The middle of the upper flight, 75 cm behind the center
    assertTrue(turned.contains(500 - (-75) * sin, 400 + (-75) * cos));
    assertTrue(!turned.contains(500 - 75 * sin, 400 + 75 * cos));
    this.stairs.setAngle(0);
    this.stairs.setX(600);
    this.stairs.setDepth(400);
    assertCut("moved and stretched", 550, 200, 650, 400);
  }

  @Test
  public void testOutlinesMirrorAndModes() {
    // An outline in cm from the center: an L over the back and the right of the stairs
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"points\":[[-50,-150],[50,-150],[50,150],[0,150],[0,0],[-50,0]]}");
    Area area = ModelManager.getInstance().getAreaOnFloor(this.stairs);
    assertTrue(area.contains(475, 300));
    assertTrue(area.contains(525, 500));
    assertTrue(!area.contains(475, 500));
    // The same outline in the coordinates of the plan
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"mode\":\"footprint\"}");
    assertEquals("M0,0 v1 h1 v-1 z", this.stairs.getStaircaseCutOutShape());
    String answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"plan_points\":[[450,250],[550,250],[550,550],[500,550],[500,400],[450,400]]}");
    area = ModelManager.getInstance().getAreaOnFloor(this.stairs);
    assertTrue(area.contains(475, 300));
    assertTrue(area.contains(525, 500));
    assertTrue(!area.contains(475, 500));
    assertTrue(answer, answer.contains("over 2.3 m2"));

    // A mirrored piece is cut where the plan shows it
    this.stairs.setModelMirrored(true);
    area = ModelManager.getInstance().getAreaOnFloor(this.stairs);
    assertTrue("The outline is mirrored with the piece", area.contains(475, 500));
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"plan_points\":[[450,250],[550,250],[550,550],[500,550],[500,400],[450,400]]}");
    area = ModelManager.getInstance().getAreaOnFloor(this.stairs);
    assertTrue(area.contains(525, 500));
    assertTrue(!area.contains(475, 500));
    run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"left\":0}}");
    assertCut("mirrored rectangle", 500, 250, 550, 550);
    this.stairs.setModelMirrored(false);

    // No opening at all, and what isn't an opening
    answer = run("{\"action\":\"set_cutout\",\"id\":\"$\",\"mode\":\"none\"}");
    assertNull(this.stairs.getStaircaseCutOutShape());
    assertTrue(answer, answer.contains("cuts no floor and no ceiling anymore"));
    this.homeController.undo();
    assertNotNull(this.stairs.getStaircaseCutOutShape());
    assertTrue(run("{\"action\":\"set_cutout\",\"id\":\"$\"}").contains("give \"rect\", \"points\""));
    assertTrue(run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"top\":3}}").contains("\"top\" isn't a key of \"rect\""));
    assertTrue(run("{\"action\":\"set_cutout\",\"id\":\"$\",\"rect\":{\"left\":-60}}").contains("the opening would be"));
    assertTrue(run("{\"action\":\"set_cutout\",\"id\":\"$\",\"points\":[[0,0],[10,0]]}").contains("3 points at least"));
    assertTrue(run("{\"action\":\"set_cutout\",\"id\":\"$\",\"mode\":\"headroom\"}").contains("isn't a staircase made by add_stairs"));
  }
}

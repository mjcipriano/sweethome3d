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
    assertTrue(run("{\"action\":\"set_cutout\",\"id\":\"$\",\"mode\":\"headroom\"}").contains("\"mode\" is footprint or none"));
  }
}

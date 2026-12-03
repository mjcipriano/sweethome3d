/*
 * HomeVisibleDefectsTest.java 29 nov. 2026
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
import static org.junit.Assert.assertTrue;

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;

/**
 * Tests the checks of what shows in 3D: a wall that stops under the ceilings beside it, a tall
 * room partly under the floor of a room above, and a tree whose crown comes into a room.
 * @author Sweet Home 3D contributors
 */
public class HomeVisibleDefectsTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private Level                    ground;
  private Level                    upstairs;
  private Wall                     partition;
  private Room                     kitchen;
  private Room                     hallway;

  /**
   * A kitchen and a hallway with a wall between them, in walls that go up to the ceiling.
   */
  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(274);
    this.ground = new Level("Level 0", 0, 12, 274);
    this.upstairs = new Level("Level 1", 286, 12, 244);
    this.home.addLevel(this.ground);
    this.home.addLevel(this.upstairs);
    this.kitchen = addRoom("Kitchen", new float [][] {{0, 0}, {395, 0}, {395, 400}, {0, 400}}, this.ground);
    this.hallway = addRoom("Hallway", new float [][] {{405, 0}, {800, 0}, {800, 400}, {405, 400}}, this.ground);
    this.partition = addWall(400, 0, 400, 400, 274);
    addWall(0, -5, 800, -5, 274);
    addWall(805, 0, 805, 400, 274);
    addWall(800, 405, 0, 405, 274);
    addWall(-5, 400, -5, 0, 274);
    UserPreferences preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    this.home.setSelectedLevel(this.ground);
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

  private Room addRoom(String name, float [][] points, Level level) {
    Room room = new Room(points);
    room.setName(name);
    this.home.addRoom(room);
    room.setLevel(level);
    return room;
  }

  private Wall addWall(float xStart, float yStart, float xEnd, float yEnd, float height) {
    Wall wall = new Wall(xStart, yStart, xEnd, yEnd, 10, height);
    this.home.addWall(wall);
    wall.setLevel(this.ground);
    return wall;
  }

  private String run(String commands) {
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  @Test
  public void testWallBelowCeilings() {
    String check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("[wall_below_ceiling]"));
    // 30 cm under the ceilings of the rooms on both of its sides
    this.partition.setHeight(243.84f);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [wall_below_ceiling] W1 stops at 243.8 cm, 30.2 cm under the ceilings of "));
    assertTrue(check, check.contains("R2 \"Hallway\" and R1 \"Kitchen\" (274 cm): the rooms are open to each other over it"));
    // The strip over the wall isn't reported as a gap between ceilings too
    assertFalse(check, check.contains("[ceiling_gap]"));
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"wall_below_ceiling\"]}");
    assertEquals(fix, 274f, this.partition.getHeight(), 0.01f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_below_ceiling]"));
    this.homeController.undo();
    assertEquals(243.84f, this.partition.getHeight(), 0.01f);

    // A low wall is one on purpose
    this.partition.setHeight(100f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_below_ceiling]"));
    // A partition in a room that stops 30 cm under its ceiling shows its top and what is behind it
    this.partition.setHeight(243.84f);
    this.home.deleteRoom(this.hallway);
    this.kitchen.setPoints(new float [][] {{0, 0}, {800, 0}, {800, 400}, {0, 400}});
    // The room goes on past its end
    this.partition.setYEnd(300);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [wall_below_ceiling] W1 stops at 243.8 cm, 30.2 cm under the ceiling of R1 \"Kitchen\""));
    assertTrue(check, check.contains("the room on its two sides: its top and the space behind it show over it"));
    // Not under stairs or an other piece that stands over it
    com.eteks.sweethome3d.model.HomePieceOfFurniture stairs = new com.eteks.sweethome3d.model.HomePieceOfFurniture(
        new DefaultUserPreferences().getFurnitureCatalog().getCategories().get(0).getFurniture().get(0));
    stairs.setX((this.partition.getXStart() + this.partition.getXEnd()) / 2);
    stairs.setY((this.partition.getYStart() + this.partition.getYEnd()) / 2);
    stairs.setWidth(Math.max(100, Math.abs(this.partition.getXEnd() - this.partition.getXStart()) + 20));
    stairs.setDepth(Math.max(100, Math.abs(this.partition.getYEnd() - this.partition.getYStart()) + 20));
    stairs.setHeight(274);
    stairs.setElevation(0);
    this.home.addPieceOfFurniture(stairs);
    stairs.setLevel(this.ground);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_below_ceiling]"));
    this.home.deletePieceOfFurniture(stairs);
    // Nor a wall kept as a half wall
    String tagged = run("{\"action\":\"modify_wall\",\"id\":\"W1\",\"half_wall\":true}");
    assertEquals(tagged, "true", this.partition.getProperty("assistantHalfWall"));
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_below_ceiling]"));
    this.homeController.undo();
    assertTrue(this.partition.getProperty("assistantHalfWall") == null);
    this.homeController.redo();
    assertEquals("true", this.partition.getProperty("assistantHalfWall"));
    run("{\"action\":\"modify_wall\",\"id\":\"W1\",\"half_wall\":false}");
    assertTrue(this.partition.getProperty("assistantHalfWall") == null);
    // fix_home raises it to the ceiling
    fix = run("{\"action\":\"fix_home\",\"types\":[\"wall_below_ceiling\"]}");
    assertEquals(fix, 274f, this.partition.getHeight(), 0.01f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_below_ceiling]"));
  }

  @Test
  public void testFloorOverTallRoomAndTreeInRoom() {
    // The hallway is open over two stories, and a room upstairs covers a corner of it
    this.hallway.setProperty("com.eteks.sweethome3d.ceilingHeight", "530");
    Room upstairsRoom = addRoom("Upstairs hallway", new float [][] {{0, 0}, {475, 0}, {475, 150}, {0, 150}}, this.upstairs);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [floor_underside_visible]"));
    assertTrue(check, check.contains("\"Hallway\" is 530 cm high, but 1.1 m2 of it at x 405-475, y 0-150 lies under the floor of "));
    assertTrue(check, check.contains("\"Upstairs hallway\" (Level 1, 286 cm)"));
    // Once the room upstairs stops at the tall room, nothing is under its floor
    upstairsRoom.setPoints(new float [][] {{0, 0}, {395, 0}, {395, 150}, {0, 150}});
    assertFalse(run("{\"action\":\"check_home\"}").contains("[floor_underside_visible]"));

    // A tree outside whose crown comes through the wall of the kitchen
    run("{\"action\":\"add_tree\",\"species\":\"red_maple\",\"x\":-2000,\"y\":200}");
    HomePieceOfFurniture tree = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[plant_in_room]"));
    // Its crown fills about a third of its width around its trunk
    float crownRadius = Math.min(tree.getWidth(), tree.getDepth()) * 0.35f;
    tree.setX(-crownRadius + 80);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [plant_in_room]"));
    assertTrue(check, check.contains("into R1 \"Kitchen\""));
    // Far enough, it doesn't
    tree.setX(-crownRadius - 50);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[plant_in_room]"));
  }
}

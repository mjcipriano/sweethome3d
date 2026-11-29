/*
 * HomeStructureDefectsTest.java 29 nov. 2026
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

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.DoorOrWindow;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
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
 * Tests the checks of the structure of a home: wall ends that stop short of a wall or are joined to
 * a wall that isn't there, wall tops in a floor, hidden floors over rooms, pieces through ceilings and
 * through the floor of a deck, railings over no floor and doors above the floor.
 * @author Sweet Home 3D contributors
 */
public class HomeStructureDefectsTest {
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
  public void testWallEnds() {
    String check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("[wall_end_unjoined]"));
    assertFalse(check, check.contains("[stale_join]"));
    // A wall that stops 5 cm short of the side of the partition, whose side is at x 395
    Wall stub = addWall(200, 200, 390, 200, 274);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [wall_end_unjoined] W6 stops at (390, 200), 5 cm short of the side of W1"));
    // A wall that runs along another one doesn't run to it
    Wall parallel = addWall(100, 388, 300, 388, 274);
    assertFalse(run("{\"action\":\"check_home\"}").contains("W7 stops"));
    this.home.deleteWall(parallel);
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"wall_end_unjoined\"]}");
    assertEquals(fix, 400f, stub.getXEnd(), 0.01f);
    assertEquals(200f, stub.getYEnd(), 0.01f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_end_unjoined]"));
    this.homeController.undo();
    assertEquals(390f, stub.getXEnd(), 0.01f);
    this.home.deleteWall(stub);

    // An end joined to a wall 2 m away
    Wall first = addWall(450, 100, 600, 100, 274);
    Wall second = addWall(700, 300, 700, 360, 274);
    first.setWallAtEnd(second);
    second.setWallAtStart(first);
    check = run("{\"action\":\"check_home\"}");
    assertEquals(check, check.indexOf("[stale_join]"), check.lastIndexOf("[stale_join]"));
    assertTrue(check, check.contains("warning [stale_join] W8 is joined at its end (600, 100) to W9, which is 2"));
    fix = run("{\"action\":\"fix_home\",\"types\":[\"stale_join\"]}");
    assertNull(fix, first.getWallAtEnd());
    assertNull(fix, second.getWallAtStart());
    assertFalse(run("{\"action\":\"check_home\"}").contains("[stale_join]"));
    this.homeController.undo();
    assertSame(second, first.getWallAtEnd());
  }

  @Test
  public void testWallTopInFloorAndHiddenFloor() {
    Room bedroom = addRoom("Bedroom", new float [][] {{0, 0}, {800, 0}, {800, 400}, {0, 400}}, this.upstairs);
    String check = run("{\"action\":\"check_home\"}");
    // The walls stop under the floor upstairs, which is 12 cm thick
    assertFalse(check, check.contains("[wall_top_in_floor]"));
    assertFalse(check, check.contains("[floor_hidden_over_room]"));
    this.partition.setHeight(286f);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [wall_top_in_floor] W1 (Level 0, 286 cm high) has its top at 286 cm, in the floor of "));
    assertTrue(check, check.contains("\"Bedroom\" (Level 1, 286 cm): it shows as a stripe across that floor at x 395-405, y 0-400"));
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"wall_top_in_floor\"]}");
    assertEquals(fix, 285f, this.partition.getHeight(), 0.01f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_top_in_floor]"));
    this.homeController.undo();
    assertEquals(286f, this.partition.getHeight(), 0.01f);
    // Under a wall of the level above, the top of a wall doesn't show
    Wall upperWall = addWall(400, 0, 400, 400, 244);
    upperWall.setLevel(this.upstairs);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_top_in_floor]"));
    this.partition.setHeight(274f);

    // Without its floor, the bedroom shows the rooms under it
    bedroom.setFloorVisible(false);
    check = run("{\"action\":\"check_home\",\"severity\":\"info\"}");
    assertTrue(check, check.contains("info [floor_hidden_over_room]"));
    assertTrue(check, check.contains("\"Bedroom\" (Level 1) hides its floor over 31.6 m2 of the rooms below"));
    // Over a room open on two stories, a hidden floor is what is meant
    this.kitchen.setProperty("com.eteks.sweethome3d.ceilingHeight", "530");
    this.hallway.setProperty("com.eteks.sweethome3d.ceilingHeight", "530");
    assertFalse(run("{\"action\":\"check_home\",\"severity\":\"info\"}").contains("[floor_hidden_over_room]"));
  }

  @Test
  public void testRoomShortOfSlantedWall() {
    assertFalse(run("{\"action\":\"check_home\"}").contains("[room_wall_gap]"));
    // The partition leans by 10 cm over its length, and the kitchen keeps its straight side
    this.partition.setXEnd(410);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [room_wall_gap]"));
    assertTrue(check, check.contains("\"Kitchen\" stops up to "));
    assertTrue(check, check.contains("cm short of the face of W1"));
    // Its side moved along the face of the wall
    this.kitchen.setPoints(new float [][] {{0, 0}, {395, 0}, {405, 400}, {0, 400}});
    check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("\"Kitchen\" stops up to "));
  }

  @Test
  public void testPiecesThroughCeilingAndDeck() {
    addRoom("Bedroom", new float [][] {{0, 0}, {800, 0}, {800, 400}, {0, 400}}, this.upstairs);
    HomePieceOfFurniture box = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    box.setName("Chimney box");
    box.setWidth(100);
    box.setDepth(100);
    box.setHeight(150);
    box.setX(200);
    box.setY(200);
    this.home.addPieceOfFurniture(box);
    box.setLevel(this.upstairs);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[furniture_through_ceiling]"));
    // 16 cm under the ceiling of the kitchen, at 274 cm
    box.setElevation(-28);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [furniture_through_ceiling] F1 \"Chimney box\" (Level 1) goes down to 258 cm, 16 cm under the ceiling of "));
    assertTrue(check, check.contains("\"Kitchen\" (274 cm)"));
    this.home.deletePieceOfFurniture(box);

    // A deck 286 cm high beside the house, and a tree in a pot left on the ground under it
    Room deck = addRoom("Deck", new float [][] {{900, 0}, {1300, 0}, {1300, 400}, {900, 400}}, this.upstairs);
    deck.setCeilingVisible(false);
    deck.setProperty("com.eteks.sweethome3d.outdoor", "true");
    HomePieceOfFurniture pot = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    pot.setName("Birch in a pot");
    pot.setHeight(400);
    pot.setX(1100);
    pot.setY(200);
    this.home.addPieceOfFurniture(pot);
    pot.setLevel(this.ground);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [under_floor_outdoors] F2 \"Birch in a pot\" stands at 0 cm, under the floor of "));
    assertTrue(check, check.contains("\"Deck\" (Level 1, 286 cm), and comes through it up to 400 cm"));
    // On the deck, or all under it, it is where it was put
    pot.setLevel(this.upstairs);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[under_floor_outdoors]"));
    pot.setLevel(this.ground);
    pot.setHeight(200);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[under_floor_outdoors]"));
  }

  @Test
  public void testRailingAndDoor() {
    addRoom("Landing", new float [][] {{0, 0}, {800, 0}, {800, 300}, {0, 300}}, this.upstairs);
    // A railing 20 cm beyond the edge of the landing
    run("{\"action\":\"add_railing\",\"level\":\"Level 1\",\"points\":[[100,320],[700,320]],\"height\":90}");
    HomePieceOfFurniture railing = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertSame(this.upstairs, railing.getLevel());
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [railing_unsupported] F1 \"Railing\", whose foot is at 286 cm, stands over no floor, wall nor piece along 100 % of its length"));
    // Along the edge of the floor, it closes it
    run("{\"action\":\"modify_railing\",\"id\":\"F1\",\"points\":[[100,298],[700,298]]}");
    assertFalse(run("{\"action\":\"check_home\"}").contains("[railing_unsupported]"));

    // A door in the partition, 50 cm above the floors of the kitchen and of the hallway
    HomeDoorOrWindow door = new HomeDoorOrWindow((DoorOrWindow)this.executor.findCatalogPiece("Door", true));
    door.setName("Door");
    door.setX(400);
    door.setY(200);
    door.setAngle((float)Math.PI / 2);
    this.home.addPieceOfFurniture(door);
    door.setLevel(this.ground);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[door_above_floor]"));
    door.setElevation(50);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [door_above_floor] F2 \"Door\" has its bottom at 50 cm (Level 0), 50 cm above the highest floor at its sides (0 and 0 cm)"));
    // A door that opens on a floor at one side is right
    this.kitchen.setLevel(this.upstairs);
    door.setElevation(286);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[door_above_floor]"));
  }
}

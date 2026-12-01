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

import java.util.ArrayList;
import java.util.List;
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

  /**
   * One fix_home repairs what its own repairs leave to repair.
   */
  @Test
  public void testFixHomeRepeats() {
    // An end joined to a wall 2 m away, that stops 2 cm from the free end of a third wall
    Wall first = addWall(450, 100, 600, 100, 274);
    Wall second = addWall(700, 300, 700, 360, 274);
    Wall third = addWall(602, 100, 602, 250, 274);
    first.setWallAtEnd(second);
    second.setWallAtStart(first);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[stale_join]"));
    assertFalse(check, check.contains("[wall_gap] W8"));
    String fix = run("{\"action\":\"fix_home\"}");
    assertTrue(fix, fix.contains(" in 2 passes"));
    assertSame(fix, third, first.getWallAtEnd());
    assertSame(first, third.getWallAtStart());
    check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("(fixable)"));
    assertTrue(run("{\"action\":\"fix_home\"}").contains("Nothing to fix"));
  }

  /**
   * A wall that stops against the side of a wall running by isn't a gap, the walls of a corner are joined
   * where their lines cross, and add_wall puts a wall on the level it's told.
   */
  @Test
  public void testWallJunctionsAndLevels() {
    // The start of a wall on the line of a wall that goes on 12.6 cm beyond it
    Wall through = addWall(1000, 1000, 1300, 1000, 274);
    Wall branch = addWall(1287.4f, 1000, 1287.4f, 1200, 274);
    String check = run("{\"action\":\"check_home\"}");
    String branchId = com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(branch);
    assertFalse(check, check.contains("[wall_gap] " + branchId + " "));
    assertNull(branch.getWallAtStart());
    assertNull(through.getWallAtEnd());

    // A knee wall whose end is covered by the wall of the side of an alcove, which goes on up to its far face
    Wall knee = new Wall(441, 1582, 441, 1758, 8, 90);
    this.home.addWall(knee);
    knee.setLevel(this.ground);
    Wall side = addWall(615, 1758, 437, 1758, 274);
    check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("[wall_gap] " + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(side) + " "));
    // The same wall 2 cm shorter leaves a part of that end open
    side.setXEnd(439);
    check = run("{\"action\":\"check_home\"}");
    String sideId = com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(side);
    assertTrue(check, check.contains("[wall_gap] " + sideId + " "));
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"wall_gap\"]}");
    // Both walls stay on their line and meet where these lines cross
    assertEquals(fix, 441, knee.getXStart(), 0.01f);
    assertEquals(fix, 441, knee.getXEnd(), 0.01f);
    assertEquals(1758, knee.getYEnd(), 0.01f);
    assertEquals(441, side.getXEnd(), 0.01f);
    assertEquals(1758, side.getYEnd(), 0.01f);
    assertSame(side, knee.getWallAtEnd());
    assertSame(knee, side.getWallAtEnd());
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_gap]"));
    assertNull(branch.getWallAtStart());

    // A wall added on a level that isn't the selected one
    int count = this.home.getWalls().size();
    run("{\"action\":\"add_wall\",\"x1\":2000,\"y1\":0,\"x2\":2300,\"y2\":0,\"level\":\"Level 1\"}");
    assertEquals(count + 1, this.home.getWalls().size());
    Wall added = null;
    for (Wall wall : this.home.getWalls()) {
      if (wall.getXStart() == 2000) {
        added = wall;
      }
    }
    assertSame(this.upstairs, added.getLevel());
    String summary = run("{\"action\":\"add_wall\",\"x1\":2000,\"y1\":100,\"x2\":2300,\"y2\":100,\"level\":\"Level 7\"}");
    assertTrue(summary, summary.contains("Ignored add_wall: there is no level \"Level 7\""));
    assertEquals(count + 1, this.home.getWalls().size());
  }

  /**
   * What lets a visitor see out of a room: a side that no wall closes down to the floor, rooms drawn one
   * over the other, walls that end side by side, and the gap between walls that run side by side.
   */
  @Test
  public void testOpenSidesOverlapsJogsAndCavities() {
    String check = run("{\"action\":\"check_home\"}");
    for (String type : new String [] {"[room_open_side]", "[rooms_overlap]", "[wall_jog_open]", "[wall_cavity_open]"}) {
      assertFalse(check, check.contains(type));
    }

    // A room whose wall stops halfway along a side
    Room study = addRoom("Study", new float [][] {{1000, 0}, {1300, 0}, {1300, 300}, {1000, 300}}, this.ground);
    study.setCeilingVisible(true);
    addWall(995, -5, 1305, -5, 274);
    addWall(1305, -5, 1305, 305, 274);
    addWall(1305, 305, 995, 305, 274);
    Wall west = addWall(995, -5, 995, 150, 274);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[room_open_side]"));
    assertTrue(check, check.contains("\"Study\" is open from (1000, 300) to (1000, 15"));
    assertTrue(check, check.contains("no wall closes it and no room is behind"));
    assertTrue(check, check.contains(com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(west) + " ends 0 cm from it: extend it"));
    assertEquals(check, check.indexOf("[room_open_side]"), check.lastIndexOf("[room_open_side]"));
    // A room behind that nobody stays in doesn't close it
    Room attic = addRoom("Attic", new float [][] {{800, 100}, {990, 100}, {990, 400}, {800, 400}}, this.ground);
    attic.setFloorVisible(false);
    attic.setCeilingVisible(false);
    assertTrue(run("{\"action\":\"check_home\"}").contains("\"Study\" is open from"));
    // A room people stay in does, and so does the wall once it's as long as the side
    attic.setFloorVisible(true);
    attic.setCeilingVisible(true);
    assertFalse(run("{\"action\":\"check_home\"}").contains("\"Study\" is open from"));
    this.home.deleteRoom(attic);
    west.setYEnd(305);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[room_open_side]"));

    // A garage whose floor is 48 cm lower than the level of its walls
    Level garageFloor = new Level("Garage Floor", -48, 12, 322);
    this.home.addLevel(garageFloor);
    Room garage = addRoom("Garage", new float [][] {{2000, 0}, {2300, 0}, {2300, 300}, {2000, 300}}, garageFloor);
    garage.setCeilingVisible(true);
    addWall(1995, -5, 2305, -5, 274);
    addWall(2305, -5, 2305, 305, 274);
    addWall(2305, 305, 1995, 305, 274);
    addWall(1995, 305, 1995, -5, 274);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("\"Garage\" is open from"));
    assertTrue(check, check.contains("start 48 cm above its floor, and nothing closes the band under them"));
    // Walls on its level under them
    for (float [] line : new float [][] {{1995, -5, 2305, -5}, {2305, -5, 2305, 305}, {2305, 305, 1995, 305}, {1995, 305, 1995, -5}}) {
      Wall stem = new Wall(line [0], line [1], line [2], line [3], 10, 48);
      this.home.addWall(stem);
      stem.setLevel(garageFloor);
    }
    assertFalse(run("{\"action\":\"check_home\"}").contains("[room_open_side]"));

    // Rooms drawn one over the other, on a square then on a strip along a wall
    Room closet = addRoom("Closet", new float [][] {{300, 300}, {400, 300}, {400, 420}, {300, 420}}, this.ground);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[rooms_overlap]"));
    assertTrue(check, check.contains("\"Kitchen\" and ") && check.contains("\"Closet\" are drawn one over the other on 0.95 m2, at x 300-395, y 300-400"));
    assertTrue(check, check.contains("the floor of one shows in the other one"));
    this.home.deleteRoom(closet);
    this.kitchen.setPoints(new float [][] {{0, 0}, {409, 0}, {409, 400}, {0, 400}});
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("are drawn one over the other on 0.16 m2"));
    // The part of it in the wall between them doesn't count: 4 cm of the 14 show, in the hallway
    assertTrue(check, check.contains("at x 405-409, y 0-400, a strip about 4 cm wide beyond the wall between them"));
    // Two outlines that cross in the body of the wall are hidden by it
    this.kitchen.setPoints(new float [][] {{0, 0}, {403, 0}, {403, 400}, {0, 400}});
    this.hallway.setPoints(new float [][] {{398, 0}, {800, 0}, {800, 400}, {398, 400}});
    assertFalse(run("{\"action\":\"check_home\"}").contains("[rooms_overlap]"));
    this.hallway.setPoints(new float [][] {{405, 0}, {800, 0}, {800, 400}, {405, 400}});
    this.kitchen.setPoints(new float [][] {{0, 0}, {395, 0}, {395, 400}, {0, 400}});
    assertFalse(run("{\"action\":\"check_home\"}").contains("[rooms_overlap]"));

    // Two walls that end side by side, 25 cm apart
    Wall first = addWall(3000, 0, 3200, 0, 274);
    Wall second = addWall(3200, 25, 3400, 25, 274);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[wall_jog_open] " + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(first) + " and "
        + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(second) + " end side by side at (3200, 0) and (3200, 25), 25 cm apart: a slot 15 cm wide"));
    addWall(3200, 0, 3200, 25, 274);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_jog_open]"));

    // Two walls that run side by side 4 cm apart: the gap is open on the room at the end of the first one
    Room den = addRoom("Den", new float [][] {{3900, 305}, {4200, 305}, {4200, 600}, {3900, 600}}, this.ground);
    den.setCeilingVisible(true);
    Wall inner = addWall(4000, 0, 4000, 300, 274);
    Wall outer = addWall(4014, 100, 4014, 400, 274);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[wall_cavity_open] " + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(inner) + " and "
        + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(outer) + " run side by side 4 cm apart, and the gap between them is open at (4007, 300)"));
    assertTrue(check, check.contains("\"Den\": what is between and behind them shows"));
    // A wall across the gap closes it
    addWall(3990, 302, 4020, 302, 274);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_cavity_open]"));

    // The cavity of a double wall, closed at both ends: the slot between the ends of its walls joins two parts of
    // that cavity, and shows from nowhere
    addWall(5000, 0, 5150, 0, 274);
    addWall(5150, 0, 5300, 0, 274);
    addWall(5000, 25, 5150, 25, 274);
    addWall(5150, 25, 5300, 25, 274);
    Wall westEnd = addWall(5000, -5, 5000, 30, 274);
    addWall(5300, -5, 5300, 30, 274);
    check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("[wall_jog_open]"));
    // Open at an end, the cavity shows from outside
    this.home.deleteWall(westEnd);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[wall_jog_open]"));
    assertTrue(check, check.contains("end side by side at (5150, 0) and (5150, 25)"));
  }

  /**
   * The end of a roof built without a wall of its own is closed by the walls under it, or reported.
   */
  @Test
  public void testOpenRoofEnds() {
    // A roof without gable walls over walls that stop at its eaves
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Shed\",\"x\":6000,\"y\":0,\"width\":400,\"depth\":300,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_roof\",\"name\":\"Shed roof\",\"points\":[[6000,0],[6400,0],[6400,300],[6000,300]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":20,\"type\":\"gable\",\"gable_walls\":false}");
    String check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 3, check.split("\\[roof_end_open\\] The roof F\\d+ \"Shed roof\" has no wall of its own along its edge ").length);
    assertTrue(check, check.contains("cm high between the top of W"));
    assertTrue(check, check.contains("\"raise_only\":true}, or fix_home (fixable)"));
    int wallCount = this.home.getWalls().size();
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"roof_end_open\"]}");
    assertTrue(fix, fix.contains("the walls were only raised where the roof is above them"));
    assertTrue(this.home.getWalls().size() > wallCount);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[roof_end_open]"));
    for (Wall wall : this.home.getWalls()) {
      assertTrue(wall.getHeight() == null || wall.getHeight() >= 249.9f);
    }

    // A roof on posts, without any wall: gable walls close it
    run("{\"action\":\"add_roof\",\"name\":\"Carport roof\",\"points\":[[7000,0],[7400,0],[7400,300],[7000,300]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":20,\"type\":\"gable\",\"gable_walls\":false}");
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("\"Carport roof\" has no wall of its own along its edge "));
    assertTrue(check, check.contains("between its eaves and its underside"));
    assertTrue(check, check.contains("Close it with gable walls (modify_roof with \"gable_walls\":true, or fix_home)"));
    run("{\"action\":\"fix_home\",\"types\":[\"roof_end_open\"]}");
    assertFalse(run("{\"action\":\"check_home\"}").contains("[roof_end_open]"));

    // An end that the roof of a catalog covers shows from nowhere outside
    run("{\"action\":\"add_roof\",\"name\":\"Low roof\",\"points\":[[8000,0],[8400,0],[8400,300],[8000,300]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":0,\"type\":\"gable\",\"gable_walls\":false}");
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("\"Low roof\" has no wall of its own along its edge "));
    HomePieceOfFurniture cover = new HomePieceOfFurniture(new com.eteks.sweethome3d.model.CatalogPieceOfFurniture(
        "Main roof", null, null, 800, 600, 300, true, false));
    cover.setX(8200);
    cover.setY(150);
    cover.setElevation(300);
    cover.setProperty(com.eteks.sweethome3d.viewcontroller.HomeItemTags.TAGS_PROPERTY, "roof");
    this.home.addPieceOfFurniture(cover);
    cover.setLevel(this.ground);
    check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("\"Low roof\" has no wall of its own"));
    this.home.deletePieceOfFurniture(cover);

    // A wall beside the end that the roof doesn't cover: fit_walls_to_roof can't raise it, and fix_home isn't promised
    Wall beside = addWall(7994, 0, 7994, 300, 250);
    check = run("{\"action\":\"check_home\"}");
    String wallId = com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(beside);
    assertTrue(check, check.contains("between the top of " + wallId + " and its underside: the inside shows from outside. "
        + "The roof doesn't pass over the line of that wall, so fit_walls_to_roof can't raise it"));
    for (String line : check.split("\n")) {
      if (line.contains("the top of " + wallId + " and its underside")) {
        assertFalse(line, line.contains("(fixable)"));
      }
    }
  }

  /**
   * A room whose outline passes a wall shows its lower ceiling in the room behind, and a roof that passes
   * a wall at the height of a ceiling shows under it.
   */
  @Test
  public void testCeilingAndRoofThroughWalls() {
    assertFalse(run("{\"action\":\"check_home\"}").contains("[ceiling_through_wall]"));
    // The kitchen has a lower ceiling, and its outline goes 4 cm beyond the wall between it and the hallway
    this.kitchen.setProperty("com.eteks.sweethome3d.ceilingHeight", "240");
    assertFalse(run("{\"action\":\"check_home\"}").contains("[ceiling_through_wall]"));
    this.kitchen.setPoints(new float [][] {{0, 0}, {409, 0}, {409, 400}, {0, 400}});
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[ceiling_through_wall] The outline of "));
    assertTrue(check, check.contains("\"Kitchen\" passes " + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(this.partition)
        + " by 4 cm, at x 405-409, y 0-400: its ceiling, 240 cm above the floor, shows in "));
    assertTrue(check, check.contains("\"Hallway\", whose ceiling is at 274 cm"));
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"ceiling_through_wall\"]}");
    assertTrue(fix, fix.contains("back to its side of the walls it passed"));
    assertEquals(4, this.kitchen.getPointCount());
    for (float [] point : this.kitchen.getPoints()) {
      assertTrue("x = " + point [0], point [0] <= 400.5f);
    }
    assertFalse(run("{\"action\":\"check_home\"}").contains("[ceiling_through_wall]"));
    this.homeController.undo();
    assertEquals(409f, this.kitchen.getPoints() [1][0], 0.01f);
    this.kitchen.setPoints(new float [][] {{0, 0}, {395, 0}, {395, 400}, {0, 400}});
    this.kitchen.setProperty("com.eteks.sweethome3d.ceilingHeight", null);

    // The overhang of a roof beside the kitchen passes its wall at the height of its ceiling
    this.kitchen.setCeilingVisible(true);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[roof_in_room]"));
    run("{\"action\":\"add_roof\",\"name\":\"Wing roof\",\"points\":[[-400,0],[-5,0],[-5,400],[-400,400]],"
        + "\"eave_height\":280,\"pitch\":30,\"overhang\":30,\"type\":\"hip\"}");
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[roof_in_room] The roof "));
    assertTrue(check, check.contains("\"Wing roof\" comes into ") && check.contains("\"Kitchen\" on its "));
    assertTrue(check, check.contains("(it passes the wall at the height of the ceiling, and its underside shows under it)"));
  }

  /**
   * A wall two stories high and the wall of the level above that goes on from it, a hair apart, leave a line between them.
   */
  @Test
  public void testWallSeamsBetweenLevels() {
    Wall tall = addWall(9000, 0, 9300, 0, 540);
    Wall upper = addWall(9300.4f, 0.2f, 9500, 0.2f, 244);
    upper.setLevel(this.upstairs);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[wall_seam] "));
    assertTrue(check, check.contains(", walls of two levels in line, end 0.4 cm apart at (9300, 0), where both rise from 286 to 530 cm"));
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"wall_seam\"]}");
    assertTrue(fix, fix.contains("Lengthened " + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(upper) + " up to the end of "
        + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(tall)));
    assertEquals(9300f, upper.getXStart(), 0.001f);
    assertEquals(0f, upper.getYStart(), 0.001f);
    assertEquals(9300f, tall.getXEnd(), 0.001f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_seam]"));
    this.homeController.undo();
    assertEquals(9300.4f, upper.getXStart(), 0.001f);
    // Not between walls that don't rise side by side, nor farther apart, nor at an angle
    tall.setHeight(274f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_seam]"));
    tall.setHeight(540f);
    upper.setXStart(9310);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_seam]"));
    upper.setXStart(9300.4f);
    upper.setYEnd(60);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[wall_seam]"));
  }

  /**
   * Two rooms drawn a hair apart, with no wall between them, leave a line between their ceilings.
   */
  @Test
  public void testCeilingSeams() {
    Room hall = addRoom("Hall", new float [][] {{8000, 0}, {8200, 0}, {8200, 300}, {8000, 300}}, this.ground);
    Room stairwell = addRoom("Stairwell", new float [][] {{8201.5f, 50}, {8400, 50}, {8400, 250}, {8201.5f, 250}}, this.ground);
    hall.setCeilingVisible(true);
    stairwell.setCeilingVisible(true);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[ceiling_seam] "));
    assertTrue(check, check.contains("\"Stairwell\" and ") && check.contains("\"Hall\", whose ceilings are at the same height, "
        + "run side by side 1.5 cm apart from (8200, 50) to (8200, 250), with no wall between them"));
    // Not between ceilings at different heights, where an edge shows anyway, nor on each side of a wall
    stairwell.setProperty("com.eteks.sweethome3d.ceilingHeight", "240");
    assertFalse(run("{\"action\":\"check_home\"}").contains("[ceiling_seam]"));
    stairwell.setProperty("com.eteks.sweethome3d.ceilingHeight", null);
    Wall between = addWall(8200.75f, 0, 8200.75f, 300, 274);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[ceiling_seam]"));
    this.home.deleteWall(between);
    // Rooms that share their side leave no line
    float area = stairwell.getArea();
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"ceiling_seam\"]}");
    assertTrue(fix, fix.contains("onto the sides of the rooms they ran a hair from"));
    assertEquals(8200f, stairwell.getPoints() [0][0], 0.001f);
    assertEquals(8200f, stairwell.getPoints() [3][0], 0.001f);
    assertEquals(50f, stairwell.getPoints() [0][1], 0.001f);
    assertEquals(4, hall.getPointCount());
    assertEquals(8200f, hall.getPoints() [1][0], 0.001f);
    assertTrue(stairwell.getArea() > area);
    assertTrue(this.home.getRooms().contains(hall) && this.home.getRooms().contains(stairwell));
    assertFalse(run("{\"action\":\"check_home\"}").contains("[ceiling_seam]"));
    this.homeController.undo();
    assertEquals(8201.5f, stairwell.getPoints() [0][0], 0.001f);
  }

  /**
   * The walls of a dormer stand on the roof: a room in the dormer is open under them where its own walls stop.
   */
  @Test
  public void testAlcoveWallsStopShortOfDormerFront() {
    // A roof whose underside is at the floor of the upper level along its eaves, with a dormer 100 cm from its west eave
    run("{\"action\":\"add_roof\",\"points\":[[2000,0],[2600,0],[2600,800],[2000,800]],\"eave_height\":300,\"pitch\":40,"
        + "\"overhang\":20,\"type\":\"gable\",\"dormers\":[{\"side\":\"west\",\"offset\":400,\"width\":200,\"height\":150,"
        + "\"setback\":100}]}");
    // A room between knee walls, with an alcove in the dormer
    Room attic = addRoom("Attic room", new float [][] {{2200, 0}, {2400, 0}, {2400, 800}, {2200, 800}, {2200, 500}, {2100, 500},
        {2100, 300}, {2200, 300}}, this.upstairs);
    attic.setCeilingVisible(false);
    List<Wall> walls = new ArrayList<Wall>();
    walls.add(addWall(2200, 0, 2200, 300, 160));
    walls.add(addWall(2200, 500, 2200, 800, 160));
    walls.add(addWall(2400, 0, 2400, 800, 160));
    walls.add(addWall(2200, 0, 2400, 0, 160));
    walls.add(addWall(2200, 800, 2400, 800, 160));
    walls.add(addWall(2100, 300, 2100, 500, 160));
    // The side walls of the alcove stop 35 cm from the front of the dormer
    Wall north = addWall(2200, 300, 2135, 300, 160);
    Wall south = addWall(2200, 500, 2135, 500, 160);
    walls.add(north);
    walls.add(south);
    for (Wall wall : walls) {
      wall.setLevel(this.upstairs);
    }
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[room_open_side]"));
    // Both sides of the alcove, between the end of their walls and the front of the dormer
    assertEquals(check, 3, check.split("\\[room_open_side\\] R3 \"Attic room\" is open from \\(21").length);
    assertTrue(check, check.contains(", 300), ") && check.contains(", 500), "));
    assertTrue(check, check.contains("extend it (modify_wall)"));
    // Up to the front of the dormer, they close the alcove
    north.setXEnd(2100);
    south.setXEnd(2100);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[room_open_side]"));
  }

  /**
   * A door between the ends of walls of another level, a piece over the lower ceiling of a room drawn in
   * another one and a fireplace in its wall are where they should be.
   */
  @Test
  public void testPiecesInTheirPlace() {
    // A garage door on the floor of the garage, a level without walls, between two walls of the ground level
    Level garageFloor = new Level("Garage Floor", 43, 12, 231);
    this.home.addLevel(garageFloor);
    addWall(1000, 0, 1000, 100, 274);
    Wall jamb = addWall(1000, 400, 1000, 500, 274);
    HomeDoorOrWindow door = new HomeDoorOrWindow((DoorOrWindow)this.executor.findCatalogPiece("Door", true));
    door.setName("Garage door");
    door.setWidth(300);
    door.setHeight(213);
    door.setX(1000);
    door.setY(250);
    door.setAngle((float)Math.PI / 2);
    this.home.addPieceOfFurniture(door);
    door.setLevel(garageFloor);
    String check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("[door_off_wall]"));
    // With a jamb 60 cm away, it isn't in an opening
    jamb.setYStart(460);
    check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[door_off_wall] F1 \"Garage door\""));
    // In a wall of the ground level that rises along it
    door.setY(50);
    door.setWidth(80);
    assertFalse(run("{\"action\":\"check_home\"}").contains("[door_off_wall]"));
    this.home.deletePieceOfFurniture(door);
    this.home.deleteLevel(garageFloor);

    // The little roof of a bay window, 16 cm under the ceiling of the kitchen
    addRoom("Bedroom", new float [][] {{0, 0}, {800, 0}, {800, 400}, {0, 400}}, this.upstairs);
    HomePieceOfFurniture bayRoof = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    bayRoof.setName("Bay roof");
    bayRoof.setWidth(100);
    bayRoof.setDepth(100);
    bayRoof.setHeight(150);
    bayRoof.setX(200);
    bayRoof.setY(200);
    bayRoof.setElevation(-28);
    this.home.addPieceOfFurniture(bayRoof);
    bayRoof.setLevel(this.upstairs);
    assertTrue(run("{\"action\":\"check_home\"}").contains("[furniture_through_ceiling]"));
    // Over the ceiling of the bay, 8 cm lower: nothing of it shows in the kitchen
    run("{\"action\":\"add_ceiling\",\"points\":[[140,140],[260,140],[260,260],[140,260]],\"level\":\"Level 0\",\"height\":250}");
    check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("[furniture_through_ceiling]"));
    this.home.deletePieceOfFurniture(bayRoof);

    // A cabinet through the partition is suspect, a fireplace isn't
    HomePieceOfFurniture fireplace = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    fireplace.setName("Cabinet");
    fireplace.setWidth(120);
    fireplace.setDepth(80);
    fireplace.setHeight(120);
    fireplace.setX(400);
    fireplace.setY(300);
    this.home.addPieceOfFurniture(fireplace);
    fireplace.setLevel(this.ground);
    check = run("{\"action\":\"check_home\",\"crossings\":true}");
    assertTrue(check, check.contains("\"Cabinet\" passes through the wall W1"));
    fireplace.setName("Fireplace with mantel");
    check = run("{\"action\":\"check_home\",\"crossings\":true}");
    assertFalse(check, check.contains("passes through the wall"));
    assertTrue(check, check.contains("\"Fireplace with mantel\" is built in the wall W1"));
    assertFalse(check, check.contains(" suspect"));
    fireplace.setName("Cabinet");
    run("{\"action\":\"tag\",\"ids\":[\"" + com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(fireplace) + "\"],\"tags\":[\"built_in\"]}");
    check = run("{\"action\":\"check_home\",\"crossings\":true}");
    assertTrue(check, check.contains("\"Cabinet\" is built in the wall W1"));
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

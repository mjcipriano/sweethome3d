/*
 * AssistantWallSplitTest.java 28 nov. 2026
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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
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
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the commands that cut a wall in parts, open it between two points and join walls.
 * @author Sweet Home 3D contributors
 */
public class AssistantWallSplitTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private Wall                     north;
  private Wall                     east;
  private Wall                     south;
  private Wall                     west;

  /**
   * Four walls joined around a rectangle of 400 x 300 cm, the north one with its own finishes.
   */
  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    this.north = addWall(0, 0, 400, 0);
    this.east = addWall(400, 0, 400, 300);
    this.south = addWall(400, 300, 0, 300);
    this.west = addWall(0, 300, 0, 0);
    Wall [] walls = {this.north, this.east, this.south, this.west};
    for (int i = 0; i < walls.length; i++) {
      walls [i].setWallAtEnd(walls [(i + 1) % walls.length]);
      walls [(i + 1) % walls.length].setWallAtStart(walls [i]);
    }
    this.north.setLeftSideColor(0xFF112233);
    this.north.setRightSideColor(0xFF445566);
    this.north.setTopColor(0xFF778899);
    this.north.setThickness(22);
    this.north.setProperty("leftFinish", "brick");
    UserPreferences preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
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

  private Wall addWall(float xStart, float yStart, float xEnd, float yEnd) {
    Wall wall = new Wall(xStart, yStart, xEnd, yEnd, 10, 250);
    this.home.addWall(wall);
    return wall;
  }

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  private String run(String commands) {
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  private Wall getNewWall(List<Wall> before) {
    Wall newWall = null;
    for (Wall wall : this.home.getWalls()) {
      if (!before.contains(wall)) {
        assertNull("Only one new wall", newWall);
        newWall = wall;
      }
    }
    assertNotNull(newWall);
    return newWall;
  }

  @Test
  public void testSplitKeepsFinishesAndJoins() {
    List<Wall> before = new ArrayList<Wall>(this.home.getWalls());
    String northId = id(this.north);
    String answer = run("{\"action\":\"split_wall\",\"id\":\"" + northId + "\",\"at\":[150,3]}");
    assertEquals(5, this.home.getWalls().size());
    Wall part = getNewWall(before);
    assertTrue(answer, answer.contains(northId + " split at (150, 0): " + northId + " from (0, 0) to (150, 0), "
        + id(part) + " from (150, 0) to (400, 0)"));
    assertNotSame(northId, id(part));
    assertEquals(150f, this.north.getXEnd(), 0.001f);
    assertEquals(150f, part.getXStart(), 0.001f);
    assertEquals(400f, part.getXEnd(), 0.001f);
    assertEquals(0f, part.getYEnd(), 0.001f);
    // Everything of the wall is in its second part too
    assertEquals(Integer.valueOf(0xFF112233), part.getLeftSideColor());
    assertEquals(Integer.valueOf(0xFF445566), part.getRightSideColor());
    assertEquals(Integer.valueOf(0xFF778899), part.getTopColor());
    assertEquals(22f, part.getThickness(), 0);
    assertEquals("brick", part.getProperty("leftFinish"));
    assertEquals(this.north.getLevel(), part.getLevel());
    // The parts are joined to each other, and the walls around to the part that meets them
    assertSame(this.west, this.north.getWallAtStart());
    assertSame(part, this.north.getWallAtEnd());
    assertSame(this.north, part.getWallAtStart());
    assertSame(this.east, part.getWallAtEnd());
    assertSame(part, this.east.getWallAtStart());
    assertSame(this.north, this.west.getWallAtEnd());

    this.homeController.undo();
    assertEquals(4, this.home.getWalls().size());
    assertEquals(400f, this.north.getXEnd(), 0.001f);
    assertSame(this.east, this.north.getWallAtEnd());
    assertSame(this.north, this.east.getWallAtStart());
    this.homeController.redo();
    assertEquals(5, this.home.getWalls().size());
    assertEquals(150f, this.north.getXEnd(), 0.001f);
    assertSame(part, this.north.getWallAtEnd());
    assertSame(part, this.east.getWallAtStart());
    assertSame(this.east, part.getWallAtEnd());

    // A cut at an end of a wall, or far from it, cuts nothing
    assertTrue(run("{\"action\":\"split_wall\",\"id\":\"" + northId + "\",\"at_distance\":0.5}").contains("is at one of its ends"));
    assertTrue(run("{\"action\":\"split_wall\",\"id\":\"" + northId + "\",\"at\":[75,200]}").contains("cm from the wall"));
    assertTrue(run("{\"action\":\"split_wall\",\"id\":\"" + northId + "\"}").contains("give where to cut"));
    assertEquals(5, this.home.getWalls().size());
  }

  /**
   * The parts of a wall are walls of their own, each with its share of the bands of finish that slope.
   */
  @Test
  public void testSplitSharesSlopedBandsAndGivesAnId() {
    List<Wall> before = new ArrayList<Wall>(this.home.getWalls());
    this.north.setProperty("com.eteks.sweethome3d.rightSideFinishBands",
        "[{\"to\":100,\"toAtEnd\":200,\"color\":\"FFFFFF\"},{\"to\":220,\"color\":\"112233\"}]");
    String answer = run("{\"action\":\"split_wall\",\"id\":\"" + id(this.north) + "\",\"at_distance\":100}");
    assertTrue(answer, answer.contains("added 1 wall and modified 1 item"));
    assertTrue(answer, !answer.contains("door/window"));
    Wall part = getNewWall(before);
    assertTrue("The parts are two objects", !this.north.getId().equals(part.getId()));
    assertEquals("[{\"to\":100,\"toAtEnd\":125,\"color\":\"FFFFFF\"},{\"to\":220,\"color\":\"112233\"}]",
        this.north.getProperty("com.eteks.sweethome3d.rightSideFinishBands"));
    assertEquals("[{\"to\":125,\"toAtEnd\":200,\"color\":\"FFFFFF\"},{\"to\":220,\"color\":\"112233\"}]",
        part.getProperty("com.eteks.sweethome3d.rightSideFinishBands"));
    this.homeController.undo();
    assertEquals(4, this.home.getWalls().size());
    assertEquals("[{\"to\":100,\"toAtEnd\":200,\"color\":\"FFFFFF\"},{\"to\":220,\"color\":\"112233\"}]",
        this.north.getProperty("com.eteks.sweethome3d.rightSideFinishBands"));
  }

  /**
   * The end of a wall is moved by one command: the wall keeps its id, its finishes and its joins, and the
   * wall joined at that end follows it.
   */
  @Test
  public void testEndOfWallIsMoved() {
    String northId = id(this.north);
    String eastId = id(this.east);
    String objectId = this.north.getId();
    // Longer by its length
    String answer = run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"end\":\"end\",\"length\":500}");
    assertTrue(answer, answer.contains("Modified " + northId + ": (0, 0) to (500, 0)"));
    assertTrue(answer, answer.contains("The end of " + eastId + ", joined to the end that moved, followed it"));
    assertEquals(500f, this.north.getXEnd(), 0.001f);
    assertEquals(0f, this.north.getXStart(), 0.001f);
    assertEquals(500f, this.east.getXStart(), 0.001f);
    assertEquals(0f, this.east.getYStart(), 0.001f);
    assertEquals(400f, this.east.getXEnd(), 0.001f);
    assertEquals(northId, id(this.north));
    assertEquals(objectId, this.north.getId());
    assertEquals(Integer.valueOf(0xFF112233), this.north.getLeftSideColor());
    assertEquals("brick", this.north.getProperty("leftFinish"));
    assertSame(this.east, this.north.getWallAtEnd());
    assertSame(this.north, this.east.getWallAtStart());
    assertSame(this.west, this.north.getWallAtStart());
    assertTrue(answer, !answer.contains("isn't joined"));
    this.homeController.undo();
    assertEquals(400f, this.north.getXEnd(), 0.001f);
    assertEquals(400f, this.east.getXStart(), 0.001f);

    // To a point, by its start or by its end
    answer = run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"end\":\"start\",\"to\":[-50,0]}");
    assertEquals(-50f, this.north.getXStart(), 0.001f);
    assertEquals(-50f, this.west.getXEnd(), 0.001f);
    assertSame(this.north, this.west.getWallAtEnd());
    run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"start\":[0,0],\"end\":[450,0]}");
    assertEquals(0f, this.north.getXStart(), 0.001f);
    assertEquals(450f, this.north.getXEnd(), 0.001f);
    assertEquals(0f, this.west.getXEnd(), 0.001f);
    assertEquals(450f, this.east.getXStart(), 0.001f);

    // Without the walls joined to it
    answer = run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"end\":\"end\",\"length\":300,\"follow\":false}");
    assertEquals(300f, this.north.getXEnd(), 0.001f);
    assertEquals(450f, this.east.getXStart(), 0.001f);
    assertTrue(answer, !answer.contains("followed it"));
    assertNull(this.north.getWallAtEnd());

    // What can't be read changes nothing
    assertTrue(run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"end\":\"middle\",\"length\":300}").contains("Ignored modify_wall"));
    assertTrue(run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"end\":\"end\",\"length\":300,\"to\":[1,2]}").contains("Ignored modify_wall"));
    assertTrue(run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"start\":7}").contains("Ignored modify_wall"));
    assertEquals(300f, this.north.getXEnd(), 0.001f);
  }

  @Test
  public void testSeveralCutsOfSlopedAndRoundWalls() {
    // A top that goes up from 200 to 300 cm over 400 cm
    this.south.setHeight(200f);
    this.south.setHeightAtEnd(300f);
    String answer = run("{\"action\":\"split_wall\",\"id\":\"" + id(this.south) + "\",\"at_distance\":[100,300]}");
    assertEquals(answer, 6, this.home.getWalls().size());
    List<Wall> parts = new ArrayList<Wall>();
    parts.add(this.south);
    parts.add(this.south.getWallAtEnd());
    parts.add(parts.get(1).getWallAtEnd());
    assertSame(this.west, parts.get(2).getWallAtEnd());
    assertSame(parts.get(2), this.west.getWallAtStart());
    float [][] expected = {{400, 300, 200, 225}, {300, 100, 225, 275}, {100, 0, 275, 300}};
    for (int i = 0; i < 3; i++) {
      assertEquals(expected [i][0], parts.get(i).getXStart(), 0.01f);
      assertEquals(expected [i][1], parts.get(i).getXEnd(), 0.01f);
      assertEquals(expected [i][2], parts.get(i).getHeight(), 0.01f);
      assertEquals(expected [i][3], parts.get(i).getHeightAtEnd(), 0.01f);
    }
    this.homeController.undo();
    assertEquals(4, this.home.getWalls().size());
    assertEquals(300f, this.south.getHeightAtEnd(), 0);
    assertEquals(0f, this.south.getXEnd(), 0);

    // A quarter of a circle cut in its middle: two eighths around the same center
    Wall round = addWall(1000, 0, 1200, 200);
    round.setArcExtent((float)(Math.PI / 2));
    float centerX = round.getXArcCircleCenter();
    float centerY = round.getYArcCircleCenter();
    double radius = Math.hypot(1000 - centerX, 0 - centerY);
    List<Wall> before = new ArrayList<Wall>(this.home.getWalls());
    run("{\"action\":\"split_wall\",\"id\":\"" + id(round) + "\",\"at_distance\":" + round.getLength() / 2 + "}");
    Wall part = getNewWall(before);
    assertEquals(Math.PI / 4, round.getArcExtent(), 1E-4);
    assertEquals(Math.PI / 4, part.getArcExtent(), 1E-4);
    assertEquals(radius, Math.hypot(round.getXEnd() - centerX, round.getYEnd() - centerY), 0.05);
    assertEquals(centerX, round.getXArcCircleCenter(), 0.05f);
    assertEquals(centerY, round.getYArcCircleCenter(), 0.05f);
    assertEquals(centerX, part.getXArcCircleCenter(), 0.05f);
    assertEquals(centerY, part.getYArcCircleCenter(), 0.05f);
    assertEquals(1200f, part.getXEnd(), 0.001f);
    assertEquals(200f, part.getYEnd(), 0.001f);
    assertEquals(round.getXEnd(), part.getXStart(), 0.001f);
  }

  @Test
  public void testRemoveWallPart() {
    List<Wall> before = new ArrayList<Wall>(this.home.getWalls());
    // A door in the part to remove stops it
    HomePieceOfFurniture door = new HomePieceOfFurniture(this.executor.findCatalogPiece("Door", true));
    door.setX(150);
    door.setY(0);
    door.setWidth(80);
    door.setDepth(22);
    this.home.addPieceOfFurniture(door);
    String northId = id(this.north);
    String answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from\":[100,0],\"to\":[200,0]}");
    assertTrue(answer, answer.contains("in the part of the wall " + northId + " to remove"));
    assertEquals(4, this.home.getWalls().size());
    assertTrue(run("{\"action\":\"split_wall\",\"id\":\"" + northId + "\",\"at\":[160,0]}").contains("would pass under"));
    // The wall opened under that door, over its width, then with 5 cm more on each side
    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"under\":\"" + id(door) + "\"}");
    assertTrue(answer, answer.contains("Opened " + northId + " over 80 cm, from (110, 0) to (190, 0)"));
    assertTrue(answer, answer.contains("the width of " + id(door)));
    assertEquals(5, this.home.getWalls().size());
    assertEquals(110f, this.north.getXEnd(), 0.001f);
    this.homeController.undo();
    assertEquals(4, this.home.getWalls().size());
    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"under\":\"" + id(door) + "\",\"margin\":5}");
    assertTrue(answer, answer.contains("Opened " + northId + " over 90 cm, from (105, 0) to (195, 0)"));
    this.homeController.undo();
    // A door that isn't over the wall
    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + id(this.south) + "\",\"under\":\"" + id(door) + "\"}");
    assertTrue(answer, answer.contains("doesn't stand over that wall"));
    assertEquals(4, this.home.getWalls().size());
    this.home.deletePieceOfFurniture(door);

    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from\":[200,0],\"to\":[100,0]}");
    assertTrue(answer, answer.contains("Opened " + northId + " over 100 cm, from (100, 0) to (200, 0)"));
    Wall part = getNewWall(before);
    assertEquals(100f, this.north.getXEnd(), 0.001f);
    assertEquals(200f, part.getXStart(), 0.001f);
    assertEquals(400f, part.getXEnd(), 0.001f);
    assertEquals(Integer.valueOf(0xFF112233), part.getLeftSideColor());
    // The two parts aren't joined to each other, and keep the walls at the ends of the wall
    assertNull(this.north.getWallAtEnd());
    assertNull(part.getWallAtStart());
    assertSame(this.west, this.north.getWallAtStart());
    assertSame(this.east, part.getWallAtEnd());
    assertSame(part, this.east.getWallAtStart());
    this.homeController.undo();
    assertEquals(4, this.home.getWalls().size());
    assertSame(this.east, this.north.getWallAtEnd());
    assertSame(this.north, this.east.getWallAtStart());

    // An opening 210 cm high: the 40 cm of wall above it stay as a header
    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from\":[100,0],\"to\":[200,0],\"height\":210}");
    assertTrue(answer, answer.contains("Added the header"));
    assertTrue(answer, answer.contains("Opened " + northId + " over 100 cm"));
    assertEquals(5, this.home.getWalls().size());
    assertEquals(1, this.home.getFurniture().size());
    HomePieceOfFurniture header = this.home.getFurniture().get(0);
    assertEquals(150f, header.getX(), 0.5f);
    assertEquals(0f, header.getY(), 0.5f);
    assertEquals(100f, header.getWidth(), 0.5f);
    assertEquals(22f, header.getDepth(), 0.5f);
    assertEquals(210f, header.getElevation(), 0.5f);
    assertEquals(40f, header.getHeight(), 0.5f);
    this.homeController.undo();
    assertEquals(4, this.home.getWalls().size());
    assertEquals(0, this.home.getFurniture().size());
    assertTrue(run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from\":[100,0],\"to\":[200,0],\"height\":250}")
        .contains("the wall above it is kept as a header"));
    assertEquals(4, this.home.getWalls().size());

    // The end of a wall removed: it gets shorter, and isn't joined there anymore
    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from_distance\":300,\"to_distance\":400}");
    assertEquals(answer, 4, this.home.getWalls().size());
    assertEquals(300f, this.north.getXEnd(), 0.001f);
    assertNull(this.north.getWallAtEnd());
    assertNull(this.east.getWallAtStart());
    assertSame(this.west, this.north.getWallAtStart());
    // And its start
    answer = run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from_distance\":0,\"to_distance\":50}");
    assertEquals(answer, 4, this.home.getWalls().size());
    assertEquals(50f, this.north.getXStart(), 0.001f);
    assertEquals(300f, this.north.getXEnd(), 0.001f);
    assertNull(this.north.getWallAtStart());
    assertNull(this.west.getWallAtEnd());
    assertTrue(run("{\"action\":\"remove_wall_part\",\"id\":\"" + northId + "\",\"from_distance\":0,\"to_distance\":250}")
        .contains("would remove the whole wall"));
  }

  @Test
  public void testJoinWallsAndStaleJoins() {
    // The end of a wall moved away without the wall joined to it isn't joined anymore to the wall it left
    String northId = id(this.north);
    String answer = run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"x2\":350,\"follow\":false}");
    assertTrue(answer, answer.contains(northId + " isn't joined anymore at its end to " + id(this.east)));
    assertNull(this.north.getWallAtEnd());
    assertNull(this.east.getWallAtStart());
    assertSame(this.west, this.north.getWallAtStart());
    assertSame(this.north, this.west.getWallAtEnd());
    this.homeController.undo();
    assertSame(this.east, this.north.getWallAtEnd());
    assertSame(this.north, this.east.getWallAtStart());
    assertEquals(400f, this.north.getXEnd(), 0);
    this.homeController.redo();
    assertNull(this.north.getWallAtEnd());
    // An end that stays in the wall it is joined to keeps its join
    run("{\"action\":\"modify_wall\",\"id\":\"" + id(this.south) + "\",\"x1\":400.5}");
    assertSame(this.east, this.south.getWallAtStart());

    // Joined again: the end goes to the end of the other wall
    run("{\"action\":\"modify_wall\",\"id\":\"" + northId + "\",\"x2\":395.3}");
    assertNull(this.north.getWallAtEnd());
    answer = run("{\"action\":\"join_walls\",\"wall\":\"" + northId + "\",\"end\":\"end\",\"to\":\"" + id(this.east) + "\"}");
    assertTrue(answer, answer.contains("Joined the end of " + northId + " to the start of " + id(this.east) + ", moved by 4.7 cm to (400, 0)"));
    assertEquals(400f, this.north.getXEnd(), 0.001f);
    assertSame(this.east, this.north.getWallAtEnd());
    assertSame(this.north, this.east.getWallAtStart());

    // A wall that ends against the side of another one is joined to it, which isn't joined back
    Wall partition = addWall(200, 150, 200, 5);
    answer = run("{\"action\":\"join_walls\",\"wall\":\"" + id(partition) + "\",\"end\":\"end\",\"to\":\"" + northId + "\"}");
    assertTrue(answer, answer.contains("to the side of " + northId));
    assertSame(this.north, partition.getWallAtEnd());
    assertSame(this.east, this.north.getWallAtEnd());
    assertEquals(5f, partition.getYEnd(), 0);
    // A wall cut where another one is joined to its side keeps that join on the right part
    List<Wall> before = new ArrayList<Wall>(this.home.getWalls());
    run("{\"action\":\"split_wall\",\"id\":\"" + northId + "\",\"at\":[100,0]}");
    Wall part = getNewWall(before);
    assertSame(part, partition.getWallAtEnd());

    assertTrue(run("{\"action\":\"join_walls\",\"wall\":\"" + id(partition) + "\",\"end\":\"start\",\"to\":\"" + id(this.south) + "\"}")
        .contains("move it there first"));
    assertTrue(run("{\"action\":\"join_walls\",\"wall\":\"" + northId + "\",\"end\":\"middle\",\"to\":\"" + id(this.south) + "\"}")
        .contains("\"end\" is start or end"));
  }
}

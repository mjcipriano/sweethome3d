/*
 * AssistantFenceGroundTest.java 6 Dec 2026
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
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the ground that fences follow: the terrain only, never the floor of a room above nor what
 * is under a wall, and what is told when a span of a fence climbs.
 */
public class AssistantFenceGroundTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private Level                    groundLevel;
  private Wall                     eastWall;
  private AssistantCommandExecutor executor;

  /**
   * A house of 10 m x 10 m whose south east corner is at (1000, 1000), on a ground 8 cm under its floor,
   * with a bay 130 cm above the floor that comes 60 cm out of its east wall at that corner.
   */
  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    UserPreferences preferences = new DefaultUserPreferences();
    HomeController homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, homeController);
    this.groundLevel = new Level("Ground", 0, 12, 250);
    Level bayLevel = new Level("Bay", 130, 12, 120);
    this.home.addLevel(this.groundLevel);
    this.home.addLevel(bayLevel);
    this.home.setSelectedLevel(this.groundLevel);
    float [][] corners = {{0, 0}, {1000, 0}, {1000, 1000}, {0, 1000}};
    for (int i = 0; i < corners.length; i++) {
      float [] next = corners [(i + 1) % corners.length];
      Wall wall = new Wall(corners [i][0], corners [i][1], next [0], next [1], 30, 250);
      this.home.addWall(wall);
      wall.setLevel(this.groundLevel);
      if (i == 1) {
        this.eastWall = wall;
      }
    }
    // Drawn along the inside of the walls, as rooms are
    Room floor = new Room(new float [][] {{15, 15}, {985, 15}, {985, 985}, {15, 985}});
    this.home.addRoom(floor);
    floor.setLevel(this.groundLevel);
    // The floor of the bay, over the corner and beyond the wall
    Room bay = new Room(new float [][] {{900, 700}, {1060, 700}, {1060, 1060}, {900, 1060}});
    // A room added to a home goes to its selected level first
    this.home.addRoom(bay);
    bay.setLevel(bayLevel);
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
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private HomePieceOfFurniture getPiece(String name) {
    HomePieceOfFurniture found = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (name.equals(piece.getName())) {
        found = piece;
      }
    }
    return found;
  }

  /**
   * A fence that ends at the corner of the house, under the bay and in the footprint of its walls,
   * stays on the terrain: before, its end read the floor of the bay, 138 cm above the ground.
   */
  @Test
  public void testFenceEndAtWallCornerUnderBayStaysOnTerrain() {
    run("{\"action\":\"set_terrain\",\"points\":[[-2000,-2000,-8],[3000,-2000,-8],[3000,3000,-8],[-2000,3000,-12]]}");
    this.home.setSelectedLevel(this.groundLevel);
    String reply = run("{\"action\":\"add_fence\",\"name\":\"Chain link\",\"style\":\"chain_link\",\"height\":120,"
        + "\"points\":[[1800,1400],[1000,1400],[1000,1000]]}");
    HomePieceOfFurniture fence = getPiece("Chain link");
    assertNotNull(reply, fence);
    // On the ground, 8 to 12 cm under the floor: no post up to the bay
    assertFalse(reply, reply.contains("130 cm"));
    assertFalse(reply, reply.contains("rises"));
    assertFalse(reply, reply.contains("falls"));
    String description = run("{\"action\":\"describe_item\",\"id\":\"" + HomeItemIds.getId(fence) + "\"}");
    assertFalse(description, description.contains("130 cm"));

    // The same line that stops out of the corner and of the bay is as high
    run("{\"action\":\"add_fence\",\"name\":\"Out\",\"style\":\"chain_link\",\"height\":120,"
        + "\"points\":[[1800,1400],[1000,1400],[1000,1080]]}");
    assertEquals(getPiece("Out").getHeight(), fence.getHeight(), 1f);
    assertEquals(getPiece("Out").getElevation(), fence.getElevation(), 1f);
    String report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("fence_climbs"));
  }

  /**
   * The terrain raised under the house doesn't lift a fence that ends in one of its walls:
   * the end takes the ground just outside the wall.
   */
  @Test
  public void testFenceEndInsideWallTakesTerrainOutside() {
    // A pad 180 cm high under the house, the ground around it at -8 cm
    run("{\"action\":\"set_terrain\",\"points\":[[-2000,-2000,-8],[3000,-2000,-8],[3000,3000,-8],[-2000,3000,-8],"
        + "[-16,-16,-8],[1016,-16,-8],[1016,1016,-8],[-16,1016,-8],"
        + "[14,14,180],[986,14,180],[986,986,180],[14,986,180]]}");
    this.home.setSelectedLevel(this.groundLevel);
    // Its end is in the middle of the thickness of the east wall, where the terrain climbs to the pad
    String reply = run("{\"action\":\"add_fence\",\"name\":\"Side\",\"style\":\"chain_link\",\"height\":120,"
        + "\"points\":[[1800,500],[1000,500]]}");
    HomePieceOfFurniture fence = getPiece("Side");
    assertNotNull(reply, fence);
    assertFalse(reply, reply.contains("following the ground"));
    assertFalse(reply, reply.contains("rises"));
    // As high as the same fence that stops before the wall
    run("{\"action\":\"add_fence\",\"name\":\"Out\",\"style\":\"chain_link\",\"height\":120,"
        + "\"points\":[[1800,500],[1040,500]]}");
    assertEquals(getPiece("Out").getHeight(), fence.getHeight(), 1f);
  }

  /**
   * The answers of add_fence and modify_fence tell the span that rises or falls by more than the height
   * of the fence, with the wall its end is in, and check_home reports a span steeper than 45 degrees.
   */
  @Test
  public void testClimbingSpanIsTold() {
    // A bank 3 m high along x = 1100, east of the house, with a flat top
    run("{\"action\":\"set_terrain\",\"points\":[[-2000,-2000,0],[1100,-2000,0],[1100,3000,0],[-2000,3000,0],"
        + "[1200,-2000,300],[1200,3000,300],[3000,-2000,300],[3000,3000,300]]}");
    this.home.setSelectedLevel(this.groundLevel);
    // A wall on the top of the bank, where the fence ends
    Wall bankWall = new Wall(1300, 400, 1300, 800, 30, 100);
    this.home.addWall(bankWall);
    bankWall.setLevel(this.groundLevel);
    String reply = run("{\"action\":\"add_fence\",\"name\":\"Bank\",\"style\":\"chain_link\",\"height\":120,\"post_spacing\":200,"
        + "\"points\":[[1100,1500],[1100,600],[1300,600]]}");
    HomePieceOfFurniture fence = getPiece("Bank");
    assertNotNull(reply, fence);
    String id = HomeItemIds.getId(fence);
    String wallId = HomeItemIds.getId(bankWall);
    // The last span goes from the foot of the bank to the wall on its top
    assertTrue(reply + " / " + wallId, reply.contains("Warning: the last span rises 300 cm over 2 m, from (1100, 600) to (1300, 600): "
        + "its end is in the wall " + wallId));
    String report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("[fence_climbs]"));
    assertTrue(report, report.contains("The fence " + id + " \"Bank\" climbs: its last span rises 300 cm over 2 m"));
    assertTrue(report, report.contains("its end is in the wall " + wallId));

    // Along the foot of the bank only, nothing is told
    reply = run("{\"action\":\"modify_fence\",\"id\":\"" + id + "\",\"points\":[[1100,1500],[1100,600]]}");
    assertFalse(reply, reply.contains("rises"));
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("fence_climbs"));

    // Down the bank over 4 m: more than the height of the fence, but under 45 degrees
    reply = run("{\"action\":\"modify_fence\",\"id\":\"" + id + "\",\"post_spacing\":400,\"points\":[[1500,1500],[1100,1500]]}");
    assertTrue(reply, reply.contains("Warning: the span 1 of 1 falls 300 cm over 4 m, from (1500, 1500) to (1100, 1500)"));
    assertFalse(reply, reply.contains("in the wall"));
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("fence_climbs"));
  }
}

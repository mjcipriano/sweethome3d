/*
 * HomeDefectsUnseenSidesTest.java 28 nov. 2026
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

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.CatalogTexture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.HomeTexture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the sides of walls that nobody sees, which <code>check_home</code> reported in a real house as
 * unpainted or as painted like a room: the back of a knee wall under a roof, a stub at the end of a
 * wall, and the wall at the end of the cavity between two walls. Each case has its opposite, where
 * the same side shows and is reported.
 * @author Sweet Home 3D contributors
 */
public class HomeDefectsUnseenSidesTest {
  private String                   previousNo3D;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private HomeTexture              siding;
  private Integer                  paint = Integer.valueOf(0xD5AC6B);

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    this.siding = new HomeTexture(new CatalogTexture("Vinyl siding white", dummy, 100, 100));
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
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
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  private List<HomeDiagnostics.Issue> check() {
    HomeItemIds.ensureIds(this.home);
    return HomeDiagnostics.check(this.home, this.home.getFurniture(), new ArrayList<Wall>(this.home.getWalls()),
        this.home.getRooms());
  }

  private List<HomeDiagnostics.Issue> getIssues(HomeDiagnostics.Type type) {
    List<HomeDiagnostics.Issue> issues = new ArrayList<HomeDiagnostics.Issue>();
    for (HomeDiagnostics.Issue issue : check()) {
      if (issue.getType() == type) {
        issues.add(issue);
      }
    }
    return issues;
  }

  private String describe() {
    return HomeDiagnostics.describe(check());
  }

  private Wall addWall(float xStart, float yStart, float xEnd, float yEnd, float thickness, float height, Level level) {
    Wall wall = new Wall(xStart, yStart, xEnd, yEnd, thickness, height);
    this.home.addWall(wall);
    wall.setLevel(level);
    return wall;
  }

  private Room addRoom(String name, Level level, float... coordinates) {
    float [][] points = new float [coordinates.length / 2][];
    for (int i = 0; i < points.length; i++) {
      points [i] = new float [] {coordinates [2 * i], coordinates [2 * i + 1]};
    }
    Room room = new Room(points);
    room.setName(name);
    this.home.addRoom(room);
    room.setLevel(level);
    return room;
  }

  private Room getRoom(String name) {
    for (Room room : this.home.getRooms()) {
      if (name.equals(room.getName())) {
        return room;
      }
    }
    return null;
  }

  private HomePieceOfFurniture getPiece(String name) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (name.equals(piece.getName())) {
        return piece;
      }
    }
    return null;
  }

  /**
   * Returns the side of a wall, 0 for the left one and 1 for the right one, that faces a point.
   */
  private static int getSideFacing(Wall wall, float x, float y) {
    float [][] points = wall.getPoints();
    float middleX = (wall.getXStart() + wall.getXEnd()) / 2;
    float middleY = (wall.getYStart() + wall.getYEnd()) / 2;
    float leftX = (points [0][0] + points [1][0]) / 2 - middleX;
    float leftY = (points [0][1] + points [1][1]) / 2 - middleY;
    return leftX * (x - middleX) + leftY * (y - middleY) > 0 ? 0 : 1;
  }

  private static void setSide(Wall wall, int side, Integer color, HomeTexture texture) {
    if (side == 0) {
      wall.setLeftSideColor(color);
      wall.setLeftSideTexture(texture);
    } else {
      wall.setRightSideColor(color);
      wall.setRightSideTexture(texture);
    }
  }

  private List<HomeDiagnostics.Issue> getIssues(HomeDiagnostics.Type type, Wall wall) {
    List<HomeDiagnostics.Issue> issues = new ArrayList<HomeDiagnostics.Issue>();
    for (HomeDiagnostics.Issue issue : getIssues(type)) {
      if (issue.getItem() == wall) {
        issues.add(issue);
      }
    }
    return issues;
  }

  /**
   * Adds a room with its 4 walls 10 cm thick drawn around it, paint inside and siding outside.
   */
  private Room addRoomWithWalls(String name, Level level, float x, float y, float width, float depth, float height) {
    Room room = addRoom(name, level, x, y, x + width, y, x + width, y + depth, x, y + depth);
    for (Wall wall : new Wall [] {addWall(x, y - 5, x + width, y - 5, 10, height, level),
                                  addWall(x + width + 5, y, x + width + 5, y + depth, 10, height, level),
                                  addWall(x, y + depth + 5, x + width, y + depth + 5, 10, height, level),
                                  addWall(x - 5, y, x - 5, y + depth, 10, height, level)}) {
      int inside = getSideFacing(wall, x + width / 2, y + depth / 2);
      setSide(wall, inside, this.paint, null);
      setSide(wall, 1 - inside, null, this.siding);
    }
    return room;
  }

  /**
   * The back of a knee wall is in the space under the roof, over the rooms of the level below: nobody
   * sees it. The same side shows if the wall passes the roof, or if it stands over no room.
   */
  @Test
  public void testBackOfKneeWallUnderRoof() {
    Room livingRoom = addRoomWithWalls("Living room", null, 0, 0, 500, 400, 250);
    Level level = livingRoom.getLevel();
    run("{\"action\":\"add_level\",\"name\":\"Upper\"}");
    Level upper = this.home.getLevels().get(this.home.getLevels().size() - 1);
    for (Room room : this.home.getRooms()) {
      level = room.getLevel();
    }
    assertTrue(upper != level);
    // A loft between two knee walls 150 cm high, under a gable roof that starts 100 cm above its floor
    addRoom("Loft", upper, 0, 120, 500, 120, 500, 280, 0, 280);
    Wall kneeWall = addWall(0, 115, 500, 115, 10, 150, upper);
    Wall otherKneeWall = addWall(0, 285, 500, 285, 10, 150, upper);
    setSide(kneeWall, getSideFacing(kneeWall, 250, 200), this.paint, null);
    setSide(otherKneeWall, getSideFacing(otherKneeWall, 250, 200), this.paint, null);
    int back = getSideFacing(kneeWall, 250, 0);
    // Without roof, the back of the wall is a part of the outside of the home
    assertEquals(describe(), 1, getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, kneeWall).size());
    run("{\"action\":\"add_roof\",\"name\":\"Main roof\",\"level\":\"Upper\",\"points\":[[-20,-20],[520,-20],[520,420],[-20,420]],"
        + "\"eave_height\":100,\"pitch\":45,\"overhang\":0,\"type\":\"gable\"}");
    assertNotNull(getPiece("Main roof"));
    assertTrue("The back of a knee wall under the roof: " + describe(),
        getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, kneeWall).isEmpty());
    assertTrue(describe(), getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, otherKneeWall).isEmpty());
    // Painted as the rooms, it isn't an inside finish outdoors either
    setSide(kneeWall, back, this.paint, null);
    assertTrue(describe(), getIssues(HomeDiagnostics.Type.WALL_INSIDE_FINISH_OUTDOORS, kneeWall).isEmpty());
    setSide(kneeWall, back, null, null);

    // A wall that passes the roof shows over it
    kneeWall.setHeight(Float.valueOf(330));
    List<HomeDiagnostics.Issue> issues = getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, kneeWall);
    assertEquals(describe(), 1, issues.size());
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("faces the outside above the roof"));
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("Main roof"));
    kneeWall.setHeight(Float.valueOf(150));
    assertTrue(describe(), getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, kneeWall).isEmpty());

    // Over no room, the space under the roof is the one under an eave or the roof of a porch: the side is seen
    this.home.deleteRoom(livingRoom);
    issues = getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, kneeWall);
    assertEquals(describe(), 1, issues.size());
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("faces the outside"));
  }

  /**
   * The side of a stub drawn at the end of a wall is in the body of that wall. Without that wall, it shows.
   */
  @Test
  public void testSideOfStubInAnotherWall() {
    addRoomWithWalls("Den", null, 905, -150, 300, 300, 250);
    Level level = getRoom("Den").getLevel();
    // The west wall of the den is drawn in two parts: the second one is a stub 8 cm long
    Wall westWall = null;
    for (Wall wall : this.home.getWalls()) {
      if (wall.getXStart() == 900 && wall.getXEnd() == 900) {
        westWall = wall;
      }
    }
    assertNotNull(westWall);
    westWall.setYStart(8);
    westWall.setYEnd(150);
    Wall northPart = addWall(900, -150, 900, 0, 10, 250, level);
    setSide(northPart, getSideFacing(northPart, 1050, 0), this.paint, null);
    setSide(northPart, getSideFacing(northPart, 0, 0), null, this.siding);
    Wall stub = addWall(900, 8, 900, 0, 10, 250, level);
    setSide(stub, getSideFacing(stub, 1050, 4), this.paint, null);
    // A wall 20 cm thick ends at the stub
    Wall longWall = addWall(600, 0, 900, 0, 20, 250, level);
    setSide(longWall, 0, null, this.siding);
    setSide(longWall, 1, null, this.siding);
    assertTrue("A side in another wall: " + describe(), getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, stub).isEmpty());

    this.home.deleteWall(longWall);
    assertEquals(describe(), 1, getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, stub).size());
    // A short wall isn't left out for its length: an outside material that a room sees on it is still told
    setSide(stub, getSideFacing(stub, 1050, 4), null, this.siding);
    assertEquals(describe(), 1, getIssues(HomeDiagnostics.Type.WALL_OUTSIDE_FINISH_INDOORS, stub).size());
  }

  /**
   * Builds a den and a study with a cavity between their walls, and a hall along them.
   * @return the wall of the hall at the end of the cavity, its side toward the cavity without finish
   */
  private Wall addCavity(float gap) {
    addRoomWithWalls("Den", null, 0, 0, 300, 300, 250);
    addRoomWithWalls("Study", null, 320 + gap, 0, 300, 300, 250);
    Room hall = addRoom("Hall", null, 0, -300, 620 + gap, -300, 620 + gap, -10, 0, -10);
    Level level = hall.getLevel();
    for (Wall wall : new Wall [] {addWall(0, -305, 620 + gap, -305, 10, 250, level),
                                  addWall(-5, -300, -5, -10, 10, 250, level),
                                  addWall(625 + gap, -300, 625 + gap, -10, 10, 250, level)}) {
      int inside = getSideFacing(wall, 300, -150);
      setSide(wall, inside, this.paint, null);
      setSide(wall, 1 - inside, null, this.siding);
    }
    for (Wall wall : this.home.getWalls()) {
      if (wall.getYStart() == -5 && wall.getYEnd() == -5) {
        // The north walls of the den and of the study are walls of the hall too
        setSide(wall, getSideFacing(wall, 300, -150), this.paint, null);
      } else if (wall.getXStart() == wall.getXEnd() && (wall.getXStart() == 305 || wall.getXStart() == 315 + gap)) {
        // The sides of the cavity have no finish
        setSide(wall, getSideFacing(wall, 310 + gap / 2, 150), null, null);
      }
    }
    Wall capWall = addWall(305, -5, 315 + gap, -5, 10, 250, level);
    setSide(capWall, getSideFacing(capWall, 300, -150), this.paint, null);
    Wall southCapWall = addWall(305, 305, 315 + gap, 305, 10, 250, level);
    setSide(southCapWall, 0, null, this.siding);
    setSide(southCapWall, 1, null, this.siding);
    return capWall;
  }

  /**
   * The wall at the end of a cavity 30 cm wide between two walls has a side nobody sees.
   */
  @Test
  public void testWallAtEndOfCavity() {
    Wall capWall = addCavity(30);
    assertTrue("The end of a cavity: " + describe(), getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, capWall).isEmpty());
    // Painted as the rooms, it isn't an inside finish outdoors
    setSide(capWall, getSideFacing(capWall, 325, 150), this.paint, null);
    assertTrue(describe(), getIssues(HomeDiagnostics.Type.WALL_INSIDE_FINISH_OUTDOORS, capWall).isEmpty());
    // The side toward the hall is judged as the one of any wall
    setSide(capWall, getSideFacing(capWall, 300, -150), null, this.siding);
    assertEquals(describe(), 1, getIssues(HomeDiagnostics.Type.WALL_OUTSIDE_FINISH_INDOORS, capWall).size());
  }

  /**
   * At the end of a space 60 cm wide, a closet drawn without room, the same side is reported.
   */
  @Test
  public void testWallAtEndOfCloset() {
    Wall capWall = addCavity(60);
    List<HomeDiagnostics.Issue> issues = getIssues(HomeDiagnostics.Type.WALL_SIDE_UNPAINTED, capWall);
    assertEquals(describe(), 1, issues.size());
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("a space without room between rooms"));
  }
}

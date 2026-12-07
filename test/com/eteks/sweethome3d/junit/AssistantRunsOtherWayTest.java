/*
 * AssistantRunsOtherWayTest.java 7 dec. 2026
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

import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * Tests what #347 left: a run that shows once it is lowered under a roof takes an other way - along
 * other walls, or under the floor - or tells why it can't; a wall that was never fitted to its roof
 * doesn't hide a run above the roof; and the runs under a roof built by <code>auto_roof</code>, under two
 * roofs that overlap, under a dormer and from a level to the one above under a steep roof.
 */
public class AssistantRunsOtherWayTest {
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private String                   previousNo3D;
  private java.util.Locale         previousLocale;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    // The names of the default catalog in English, whatever the test run before left
    this.previousLocale = java.util.Locale.getDefault();
    java.util.Locale.setDefault(java.util.Locale.UK);
    this.home = new Home((float)AssistantRunsUnderRoofTest.LEVEL_HEIGHT);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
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
    return AssistantRunsUnderRoofTest.run(this.executor, commands);
  }

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  private HomePieceOfFurniture last() {
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private HomePieceOfFurniture getPiece(String name) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (name.equals(piece.getName())) {
        return piece;
      }
    }
    return null;
  }

  private double [][] getPoints(HomePieceOfFurniture piece) {
    return HomeSystems.getRun(this.home, piece).points;
  }

  /**
   * Returns how far the highest point of a run is above the underside of the roof of one of the two
   * test houses, measured each cm along its way.
   */
  private double getHeightAboveUnderside(HomePieceOfFurniture piece, boolean hip, double rise) {
    double [][] points = getPoints(piece);
    double above = Double.NEGATIVE_INFINITY;
    for (int i = 1; i < points.length; i++) {
      double length = Math.max(1, Math.hypot(points [i][0] - points [i - 1][0], points [i][1] - points [i - 1][1]));
      for (int step = 0; step <= length; step++) {
        double x = points [i - 1][0] + (points [i][0] - points [i - 1][0]) * step / length;
        double y = points [i - 1][1] + (points [i][1] - points [i - 1][1]) * step / length;
        double z = points [i - 1][2] + (points [i][2] - points [i - 1][2]) * step / length - rise;
        above = Math.max(above, z - (hip ? AssistantRunsUnderRoofTest.getHipUnderside(x, y) : AssistantRunsUnderRoofTest.getKneeUnderside(x, y)));
      }
    }
    return above;
  }

  /**
   * Returns <code>true</code> if a run passes in the box of the window of the gable of the knee wall
   * house: 120 cm wide around x = 100 in the north wall, from 90 to 210 cm above the floor.
   */
  private boolean crossesGableWindow(HomePieceOfFurniture piece) {
    double [][] points = getPoints(piece);
    for (int i = 1; i < points.length; i++) {
      for (int step = 0; step <= 200; step++) {
        double x = points [i - 1][0] + (points [i][0] - points [i - 1][0]) * step / 200;
        double y = points [i - 1][1] + (points [i][1] - points [i - 1][1]) * step / 200;
        double z = points [i - 1][2] + (points [i][2] - points [i - 1][2]) * step / 200;
        if (Math.abs(y + 7.5) < 9 && x > 42 && x < 158 && z > 92 && z < 208) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Builds the house with knee walls under a roof of 40 degrees, a window in its north gable where the
   * slope is low, and two outlets: one in the west knee wall, one in the north gable past the window.
   * @param partition <code>true</code> for a wall across the room, fitted to the roof
   * @return the two outlets
   */
  private HomePieceOfFurniture [] addGableWindowHouse(boolean partition) {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    String answer = run((partition
            ? "{\"action\":\"add_wall\",\"x1\":0,\"y1\":300,\"x2\":400,\"y2\":300,\"thickness\":10,\"height\":274.3},{\"action\":\"fit_walls_to_roof\"},"
            : "")
        + "{\"action\":\"add_door_or_window\",\"name\":\"Window\",\"x\":100,\"y\":-7.5,\"angle\":0,\"width\":120,\"height\":120,\"elevation\":90}");
    assertFalse(answer, answer.contains("Couldn't"));
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    Wall north = AssistantRunsUnderRoofTest.getWall(this.home, upper, 200, -7.5, 400, -7.5);
    assertNotNull(west);
    assertNotNull(north);
    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(west) + "\",\"offset\":450,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(north) + "\",\"offset\":50,\"side\":\"left\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    List<HomePieceOfFurniture> furniture = this.home.getFurniture();
    return new HomePieceOfFurniture [] {furniture.get(furniture.size() - 2), furniture.get(furniture.size() - 1)};
  }

  /**
   * Lowered under the slope, the shortest way along the gable crosses its window: the run goes along
   * the wall across the room, where the slope has no window.
   */
  @Test
  public void testRunTakesTheInteriorWallRatherThanAcrossTheGableWindow() {
    HomePieceOfFurniture [] outlets = addGableWindowHouse(true);
    String roof = id(getPiece("Wing roof"));
    String answer = run("{\"action\":\"add_run\",\"from\":\"" + id(outlets [0]) + "\",\"to\":\"" + id(outlets [1]) + "\",\"system\":\"electrical.power\"}");
    HomePieceOfFurniture cable = last();
    assertTrue(answer, answer.contains("it takes an other way than the shortest one, away from the walls "));
    assertTrue(answer, answer.contains("where under the roof " + roof + " \"Wing roof\" it would cross a door or a window"));
    assertFalse(answer, answer.contains("To look at"));
    assertFalse(crossesGableWindow(cable));
    // Along the wall across the room
    boolean partition = false;
    for (double [] point : getPoints(cable)) {
      partition |= Math.abs(point [1] - 300) < 1 && point [0] > 100 && point [0] < 300;
    }
    assertTrue(Arrays.deepToString(getPoints(cable)), partition);
    assertTrue(String.valueOf(getHeightAboveUnderside(cable, false, 0)), getHeightAboveUnderside(cable, false, 0) <= -2);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));

    // Routed again the same way, by reroute and when its outlet moves
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(cable) + "\"}");
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    assertFalse(crossesGableWindow(cable));
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(outlets [0]) + "\",\"offset\":480}");
    assertTrue(answer, answer.contains("were routed again"));
    assertEquals(1, AssistantRunsUnderRoofTest.getRuns(this.home).size());
    assertFalse(crossesGableWindow(AssistantRunsUnderRoofTest.getRuns(this.home).get(0)));
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));

    // The cables of a circuit too
    run("{\"action\":\"delete\",\"ids\":[\"" + id(AssistantRunsUnderRoofTest.getRuns(this.home).get(0)) + "\"]}");
    answer = run("{\"action\":\"add_circuit\",\"name\":\"Bath\",\"amps\":15},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(outlets [0]) + "\",\"circuit\":\"Bath\"},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(outlets [1]) + "\",\"circuit\":\"Bath\"},"
        + "{\"action\":\"route_circuit\",\"circuit\":\"Bath\"}");
    assertTrue(answer, answer.contains("1 cable takes an other way than the shortest one, as under a roof that one would cross a door or a window"));
    assertFalse(answer, answer.contains("To look at"));
    assertEquals(1, AssistantRunsUnderRoofTest.getRuns(this.home).size());
    assertFalse(crossesGableWindow(AssistantRunsUnderRoofTest.getRuns(this.home).get(0)));
  }

  /**
   * Without a wall that avoids the window, the run goes under the floor; when the command keeps it over
   * the ceiling, it stays under the slope and the answer tells why.
   */
  @Test
  public void testRunGoesUnderTheFloorOrTellsWhyItShows() {
    HomePieceOfFurniture [] outlets = addGableWindowHouse(false);
    String roof = id(getPiece("Wing roof"));
    String answer = run("{\"action\":\"add_run\",\"from\":\"" + id(outlets [0]) + "\",\"to\":\"" + id(outlets [1]) + "\",\"system\":\"electrical.power\"}");
    HomePieceOfFurniture cable = last();
    assertTrue(answer, answer.contains("down in the wall, along the walls 6 cm under the floor"));
    assertTrue(answer, answer.contains("under the floor and not over the ceiling, where under the roof " + roof
        + " \"Wing roof\" it would cross a door or a window (\"via\":\"ceiling\" keeps it over the ceiling)"));
    assertFalse(answer, answer.contains("To look at"));
    assertFalse(crossesGableWindow(cable));
    double highest = 0;
    for (double [] point : getPoints(cable)) {
      highest = Math.max(highest, point [2]);
    }
    assertEquals(30, highest, 0.01);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
    // Routed again the same way
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(cable) + "\"}");
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    assertFalse(crossesGableWindow(cable));

    // Kept over the ceiling by the command: no other way
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(outlets [0]) + "\",\"to\":\"" + id(outlets [1])
        + "\",\"system\":\"electrical.power\",\"via\":\"ceiling\"}");
    HomePieceOfFurniture kept = last();
    assertTrue(answer, answer.contains("[run_no_hidden_way] lowered under the roof " + roof + " \"Wing roof\", the run has to cross a door or a window, "
        + "and no other way hides it: along the other walls it would too; the command gives its \"via\", so it isn't laid under the floor"));
    assertTrue(answer, answer.contains("[run_through_opening] " + id(kept)));
    assertTrue(crossesGableWindow(kept));
    assertTrue(String.valueOf(getHeightAboveUnderside(kept, false, 0)), getHeightAboveUnderside(kept, false, 0) <= -2);
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(kept) + "\"}");
    assertTrue(answer, answer.contains("[run_through_opening] " + id(kept)));
    assertTrue(answer, answer.contains("[run_no_hidden_way] lowered under the roof"));
  }

  /**
   * Walls that were never fitted to the roof, taller than the run, don't hide it: the roof is the
   * limit of a run in them, and check_systems tells one that is above it.
   */
  @Test
  public void testRoofIsTheLimitInWallsThatWereNeverFitted() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, true);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() == upper && wall.getHeight() != null && wall.getHeight() > 244) {
        // As before fit_walls_to_roof: the walls stick out of the roof
        wall.setHeight((float)AssistantRunsUnderRoofTest.LEVEL_HEIGHT);
        wall.setHeightAtEnd(null);
      }
    }
    String answer = run("{\"action\":\"check_home\"}");
    assertTrue(answer, answer.contains("[wall_above_roof]"));
    Wall south = AssistantRunsUnderRoofTest.getWall(this.home, upper, 0, 607.5, 450, 607.5);
    Wall east = AssistantRunsUnderRoofTest.getWall(this.home, upper, 807.5, 0, 807.5, 600);
    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(south) + "\",\"offset\":150,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"left\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    HomePieceOfFurniture eastOutlet = last();
    HomePieceOfFurniture southOutlet = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    String roof = id(getPiece("Hip roof"));
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(eastOutlet) + "\",\"system\":\"electrical.power\"}");
    HomePieceOfFurniture cable = last();
    assertTrue(answer, answer.contains("under the slope of the roof " + roof));
    assertFalse(answer, answer.contains("To look at"));
    assertTrue(String.valueOf(getHeightAboveUnderside(cable, true, 0)), getHeightAboveUnderside(cable, true, 0) <= -2);

    // Drawn in these walls above the roof: 270 cm, when the top of the roof is at 262.9 cm over the walls
    answer = run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"status\":\"assumed\",\"points\":[[307.5,607.5,30],[307.5,607.5,270],"
        + "[807.5,607.5,270],[807.5,292.5,270],[807.5,292.5,30]]}");
    HomePieceOfFurniture drawn = last();
    String expected = "[run_through_roof] " + id(drawn) + " \"Cable 14/2 NM\" is 7.1 cm above the top of the roof " + roof
        + " \"Hip roof\" from point 2 to point 4";
    assertTrue(answer, answer.contains("To look at: " + expected));
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertTrue(answer, answer.contains("- warning " + expected));
    assertTrue(answer, answer.contains("1 warning"));
    // Routed again, it is under the roof
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(drawn) + "\"}");
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    assertTrue(String.valueOf(getHeightAboveUnderside(drawn, true, 0)), getHeightAboveUnderside(drawn, true, 0) <= -2);

    // The wall of a taller part of the building still hides a run that goes up in it: the wall between the
    // rooms, raised 3 m above the roof, isn't a wall to fit to it
    Wall middle = AssistantRunsUnderRoofTest.getWall(this.home, upper, 457.5, 0, 457.5, 600);
    middle.setHeight(700f);
    answer = run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"status\":\"assumed\",\"points\":[[457.5,300,30],[457.5,300,600]]}");
    assertFalse(answer, answer.contains("run_through_roof"));
  }

  /**
   * In a room that keeps the ceiling of its level under a hip roof, the part of a run from the wall to a
   * light near the eaves lies between the rafters where the roof is lower than the ceiling, and isn't
   * told as a run that shows in the room.
   */
  @Test
  public void testLegNearTheEavesStaysInTheRoof() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, true);
    String answer = run("{\"action\":\"modify_room\",\"room\":\"Bedroom 3\",\"ceiling_height\":\"level\"}");
    assertTrue(answer, answer.contains("its ceiling is back at the top of its level"));
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(west) + "\",\"offset\":250,\"side\":\"left\"}");
    HomePieceOfFurniture outlet = last();
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":225,\"y\":60,\"height\":" + AssistantRunsUnderRoofTest.LEVEL_HEIGHT + "}");
    HomePieceOfFurniture light = last();
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(outlet) + "\",\"to\":\"" + id(light) + "\",\"system\":\"electrical.lighting\"}");
    HomePieceOfFurniture cable = last();
    assertFalse(answer, answer.contains("To look at"));
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
    // Out of the wall, it is in the lower part of the roof, 15 cm thick, or over the ceiling of the level
    double [][] points = getPoints(cable);
    boolean inRoof = false;
    for (int i = 1; i < points.length - 1; i++) {
      for (int step = 0; step <= 100; step++) {
        double x = points [i - 1][0] + (points [i][0] - points [i - 1][0]) * step / 100;
        double y = points [i - 1][1] + (points [i][1] - points [i - 1][1]) * step / 100;
        double z = points [i - 1][2] + (points [i][2] - points [i - 1][2]) * step / 100;
        // 3 cm from the face of the wall, where it leaves the wall
        if (x > 3) {
          double underside = AssistantRunsUnderRoofTest.getHipUnderside(x, y);
          assertTrue(x + " " + z + " " + underside, z >= AssistantRunsUnderRoofTest.LEVEL_HEIGHT || z >= underside - 0.2);
          assertTrue(x + " " + z + " " + underside, z <= underside + 2.2);
          inRoof |= z >= underside - 0.2;
        }
      }
    }
    assertTrue(Arrays.deepToString(points), inRoof);
  }

  /**
   * Under a roof built by auto_roof the runs stay under its top, and a run drawn above it is told.
   */
  @Test
  public void testRunsUnderARoofOfAutoRoof() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, false);
    String answer = run("{\"action\":\"auto_roof\",\"type\":\"hip\"},{\"action\":\"select_level\",\"name\":\"Level 1\"}");
    assertTrue(answer, answer.contains("Added a hip roof"));
    HomePieceOfFurniture roof = getPiece("Roof");
    assertNotNull(roof);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    // The base of the roof above the floor of the upper level, and its slope
    double base = roof.getLevel().getElevation() + roof.getElevation() - upper.getElevation();
    double slope = roof.getHeight() / (roof.getDepth() / 2);
    Wall south = AssistantRunsUnderRoofTest.getWall(this.home, upper, 0, 607.5, 450, 607.5);
    Wall east = AssistantRunsUnderRoofTest.getWall(this.home, upper, 807.5, 0, 807.5, 600);
    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(south) + "\",\"offset\":150,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":225,\"y\":40}");
    assertFalse(answer, answer.contains("Couldn't"));
    List<HomePieceOfFurniture> furniture = this.home.getFurniture();
    HomePieceOfFurniture southOutlet = furniture.get(furniture.size() - 3);
    HomePieceOfFurniture eastOutlet = furniture.get(furniture.size() - 2);
    HomePieceOfFurniture light = furniture.get(furniture.size() - 1);
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(eastOutlet) + "\",\"system\":\"electrical.power\"},"
        + "{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(light) + "\",\"system\":\"electrical.lighting\"}");
    assertFalse(answer, answer.contains("To look at"));
    for (HomePieceOfFurniture cable : AssistantRunsUnderRoofTest.getRuns(this.home)) {
      for (double [] point : getPoints(cable)) {
        double inside = Math.min(Math.min(point [0] - (roof.getX() - roof.getWidth() / 2), roof.getX() + roof.getWidth() / 2 - point [0]),
            Math.min(point [1] - (roof.getY() - roof.getDepth() / 2), roof.getY() + roof.getDepth() / 2 - point [1]));
        assertTrue(id(cable) + " " + Arrays.toString(point), point [2] <= base + slope * inside + 0.01);
      }
    }
    // 300 cm above the floor in the outside walls, where the top of the roof is at 296 cm
    answer = run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"status\":\"assumed\",\"points\":[[307.5,607.5,30],[307.5,607.5,300],"
        + "[807.5,607.5,300],[807.5,292.5,300],[807.5,292.5,30]]}");
    HomePieceOfFurniture drawn = last();
    assertTrue(answer, answer.contains("[run_through_roof] " + id(drawn) + " \"Cable 14/2 NM\" is 4 cm above the top of the roof " + id(roof)
        + " \"Roof\" from point 2 to point 4"));
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(drawn) + "\"}");
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
  }

  /**
   * Where two roofs overlap, the higher one is the limit, and under a dormer its own roof is: the runs
   * routed there stay hidden, and a run drawn above both roofs is told with each of them.
   */
  @Test
  public void testRunsUnderOverlappingRoofsAndADormer() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, true);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    String hip = id(getPiece("Hip roof"));
    // A shed roof over the east part, lower than the hip roof along the east wall and higher toward the middle
    String answer = run("{\"action\":\"add_roof\",\"name\":\"Lower roof\",\"level\":\"Level 1\",\"points\":[[600,-15],[1000,-15],[1000,615],[600,615]],"
        + "\"eave_height\":200,\"pitch\":20,\"type\":\"shed\",\"low_side\":\"east\"},"
        + "{\"action\":\"add_dormer\",\"roof\":\"" + hip + "\",\"side\":\"south\",\"offset\":225,\"width\":200,\"height\":120}");
    assertTrue(answer, answer.contains("Added the roof"));
    assertTrue(answer, answer.contains("Added the dormer 1 to the roof " + hip));
    String lower = id(getPiece("Lower roof"));
    Wall south = AssistantRunsUnderRoofTest.getWall(this.home, upper, 0, 607.5, 450, 607.5);
    Wall east = AssistantRunsUnderRoofTest.getWall(this.home, upper, 807.5, 0, 807.5, 600);
    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(south) + "\",\"offset\":150,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":225,\"y\":560}");
    assertFalse(answer, answer.contains("Couldn't"));
    List<HomePieceOfFurniture> furniture = this.home.getFurniture();
    HomePieceOfFurniture southOutlet = furniture.get(furniture.size() - 3);
    HomePieceOfFurniture eastOutlet = furniture.get(furniture.size() - 2);
    HomePieceOfFurniture light = furniture.get(furniture.size() - 1);
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(eastOutlet) + "\",\"system\":\"electrical.power\"},"
        + "{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(light) + "\",\"system\":\"electrical.lighting\"}");
    assertFalse(answer, answer.contains("To look at"));
    List<HomePieceOfFurniture> runs = AssistantRunsUnderRoofTest.getRuns(this.home);
    assertEquals(2, runs.size());
    for (HomePieceOfFurniture cable : runs) {
      for (double [] point : getPoints(cable)) {
        // Never above the ceiling of the rooms by more than the 5 cm it travels over it
        assertTrue(id(cable) + " " + Arrays.toString(point), point [2] <= AssistantRunsUnderRoofTest.CEILING_HEIGHT + 10.01);
      }
    }
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));

    // Drawn at the height of the level plus 10 cm: out of the hip roof along the south wall, and in the
    // upper part of the lower roof along the east wall
    answer = run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"status\":\"assumed\",\"points\":[[307.5,607.5,30],[307.5,607.5,284.3],"
        + "[807.5,607.5,284.3],[807.5,292.5,284.3],[807.5,292.5,30]]}");
    HomePieceOfFurniture drawn = last();
    assertTrue(answer, answer.contains("[run_through_roof] " + id(drawn) + " \"Cable 14/2 NM\" is 21.4 cm above the top of the roof " + hip
        + " \"Hip roof\" from point 2 to point 3"));
    assertTrue(answer, answer.contains("[run_through_roof] " + id(drawn) + " \"Cable 14/2 NM\" lies inside the roof " + lower + " \"Lower roof\""));
  }

  /**
   * From the panel of the lower level to the upper one under a roof of 40 degrees over knee walls: the
   * cables go up in the outside walls and stay under the slope, by add_run and by route_circuit
   * (the run F2091 of #347, up the outside wall then along it under the roof).
   */
  @Test
  public void testRunsUpTheOutsideWallAcrossTwoLevelsStayUnderTheSteepRoof() {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Level lower = this.home.getLevels().get(0);
    double rise = upper.getElevation() - lower.getElevation();
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    Wall east = AssistantRunsUnderRoofTest.getWall(this.home, upper, 407.5, 0, 407.5, 600);
    Wall north = AssistantRunsUnderRoofTest.getWall(this.home, upper, 200, -7.5, 400, -7.5);
    String answer = run("{\"action\":\"select_level\",\"name\":\"" + lower.getName() + "\"},"
        + "{\"action\":\"add_panel\",\"x\":8,\"y\":300,\"label\":\"Main panel\"},"
        + "{\"action\":\"select_level\",\"name\":\"Level 1\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Bonus bath\",\"panel\":\"Main panel\",\"amps\":20},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(north) + "\",\"offset\":150,\"side\":\"left\",\"circuit\":\"Bonus bath\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"left\",\"circuit\":\"Bonus bath\"},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":200,\"y\":300,\"circuit\":\"Bonus bath\"},"
        + "{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(north) + "\",\"offset\":60,\"side\":\"left\",\"circuit\":\"Bonus bath\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(west) + "\",\"offset\":500,\"side\":\"left\",\"circuit\":\"Bonus bath\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    HomePieceOfFurniture panel = getPiece("Main panel");
    assertNotNull(panel);
    HomePieceOfFurniture gableOutlet = this.home.getFurniture().get(this.home.getFurniture().size() - 5);
    answer = run("{\"action\":\"route_circuit\",\"circuit\":\"Bonus bath\"}");
    assertTrue(answer, answer.contains("Routed the circuit \"Bonus bath\": 5 cables"));
    assertTrue(answer, answer.contains("up through the floor to the level above"));
    assertFalse(answer, answer.contains("To look at"));
    for (HomePieceOfFurniture cable : AssistantRunsUnderRoofTest.getRuns(this.home)) {
      double above = getHeightAboveUnderside(cable, false, cable.getLevel() == lower ? rise : 0);
      // Under the slope in the walls, or between the rafters to the light of the sloped ceiling
      assertTrue(id(cable) + " " + above + " " + Arrays.deepToString(getPoints(cable)), above <= 2.01);
    }
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));

    // A home run laid by add_run from the panel to the outlet of the gable: up a wall that stands on the two
    // levels, then along the walls of the upper one under the roof
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(panel) + "\",\"to\":\"" + id(gableOutlet) + "\",\"system\":\"electrical.power\"}");
    HomePieceOfFurniture homeRun = last();
    assertTrue(answer, answer.contains("up from the level " + lower.getName() + " to the level Level 1 in the wall "));
    assertFalse(answer, answer.contains("To look at"));
    assertEquals(lower, homeRun.getLevel());
    double above = getHeightAboveUnderside(homeRun, false, rise);
    assertTrue(above + " " + Arrays.deepToString(getPoints(homeRun)), above <= -2);
    // As it was laid before #347: along the outside wall 163.6 cm above the upper floor, over the knee wall
    double [][] points = getPoints(homeRun);
    StringBuilder old = new StringBuilder();
    for (int i = 0; i < points.length; i++) {
      double z = i > 0 && i < points.length - 1 && points [i][2] > rise ? rise + 163.6 : points [i][2];
      old.append(i > 0 ? "," : "").append("[").append(points [i][0]).append(",").append(points [i][1]).append(",").append(z).append("]");
    }
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(homeRun) + "\",\"points\":[" + old + "],\"status\":\"assumed\"}");
    assertTrue(answer, answer.contains("[run_through_roof] " + id(homeRun)));
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(homeRun) + "\"}");
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    above = getHeightAboveUnderside(homeRun, false, rise);
    assertTrue(above + " " + Arrays.deepToString(getPoints(homeRun)), above <= -2);
  }
}

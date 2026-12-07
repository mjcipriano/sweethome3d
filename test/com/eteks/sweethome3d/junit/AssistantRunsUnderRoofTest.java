/*
 * AssistantRunsUnderRoofTest.java 6 dec. 2026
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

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
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * Tests the runs of an upper floor under a roof: the part over the ceiling travels just over the ceiling
 * of the rooms it passes, stays under the slope of the roof where the roof comes lower, and
 * <code>check_systems</code> tells a run that comes out of a roof (<code>run_through_roof</code>).
 */
public class AssistantRunsUnderRoofTest {
  /** The elevation of the upper level, its height, the ceiling of its room and the top of its walls under the roof. */
  static final double UPPER_ELEVATION = 300;
  static final double LEVEL_HEIGHT = 274.3;
  static final double CEILING_HEIGHT = 243.8;
  static final double WALL_TOP = 247.9;
  static final double HIP_PITCH = 30;
  /** The height of the eaves at the outside of the walls, 7.5 cm from their middle. */
  static final double EAVE_HEIGHT = Math.round((WALL_TOP - 7.5 * Math.tan(Math.toRadians(HIP_PITCH))) * 100) / 100.;
  static final double KNEE_EAVE_HEIGHT = 100;
  static final double KNEE_PITCH = 40;

  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private String                   previousNo3D;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home((float)LEVEL_HEIGHT);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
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
    return run(this.executor, commands);
  }

  static String run(AssistantCommandExecutor executor, String commands) {
    return executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  private HomePieceOfFurniture last() {
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private List<HomePieceOfFurniture> getRuns() {
    return getRuns(this.home);
  }

  static List<HomePieceOfFurniture> getRuns(Home home) {
    List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (HomeSystems.isRun(piece)) {
        runs.add(piece);
      }
    }
    return runs;
  }

  static Level getLevel(Home home, String name) {
    for (Level level : home.getLevels()) {
      if (name.equals(level.getName())) {
        return level;
      }
    }
    return null;
  }

  static Wall getWall(Home home, Level level, double x1, double y1, double x2, double y2) {
    Wall found = null;
    for (Wall wall : home.getWalls()) {
      if (wall.getLevel() == level
          && java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(), (x1 + x2) / 2, (y1 + y2) / 2) < 10
          && Math.abs((wall.getXEnd() - wall.getXStart()) * (y2 - y1) - (wall.getYEnd() - wall.getYStart()) * (x2 - x1)) < 1) {
        found = wall;
      }
    }
    return found;
  }

  /**
   * Builds a house of two levels of 8 m x 6 m: the upper one, 300 cm above the ground, has two rooms
   * with a ceiling at 243.8 cm under a hip roof whose eaves are at 247.9 cm, lower than the height of
   * the level plus 10 cm, and walls fitted to the roof.
   * @param roof <code>false</code> for the same house without roof and with rooms that have no ceiling of their own
   */
  static void addHipRoofHouse(AssistantCommandExecutor executor, Home home, boolean roof) {
    String answer = run(executor, "{\"action\":\"add_rectangular_room\",\"name\":\"Living\",\"x\":0,\"y\":0,\"width\":800,\"depth\":600,"
        + "\"thickness\":15,\"height\":" + LEVEL_HEIGHT + "},"
        + "{\"action\":\"add_level\",\"name\":\"Level 1\",\"elevation\":" + UPPER_ELEVATION + ",\"height\":" + LEVEL_HEIGHT + "},"
        + "{\"action\":\"select_level\",\"name\":\"Level 1\"},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Bedroom 3\",\"x\":0,\"y\":0,\"width\":450,\"depth\":600,"
        + "\"thickness\":15,\"height\":" + LEVEL_HEIGHT + "},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Bedroom 4\",\"x\":450,\"y\":0,\"width\":350,\"depth\":600,"
        + "\"thickness\":15,\"height\":" + LEVEL_HEIGHT + "}");
    assertFalse(answer, answer.contains("Couldn't"));
    // The ground level, whatever the name it got
    home.getLevels().get(0).setHeight((float)LEVEL_HEIGHT);
    if (roof) {
      answer = run(executor, "{\"action\":\"add_roof\",\"name\":\"Hip roof\",\"level\":\"Level 1\",\"points\":[[-15,-15],[815,-15],[815,615],[-15,615]],"
          + "\"eave_height\":" + EAVE_HEIGHT + ",\"pitch\":" + HIP_PITCH + ",\"overhang\":40,\"type\":\"hip\"},"
          + "{\"action\":\"fit_walls_to_roof\"},"
          + "{\"action\":\"modify_room\",\"room\":\"Bedroom 3\",\"ceiling_height\":" + CEILING_HEIGHT + "},"
          + "{\"action\":\"modify_room\",\"room\":\"Bedroom 4\",\"ceiling_height\":" + CEILING_HEIGHT + "}");
      assertFalse(answer, answer.contains("Couldn't"));
      // The wall between the rooms stops at their ceiling
      for (Wall wall : home.getWalls()) {
        if (wall.getLevel() != null && "Level 1".equals(wall.getLevel().getName()) && wall.getXStart() == wall.getXEnd()
            && Math.abs(wall.getXStart() - 457.5) < 1) {
          wall.setHeight((float)CEILING_HEIGHT);
        }
      }
    }
  }

  /**
   * Builds a house whose upper level is a room of 4 m x 6 m under a gable roof of 40 degrees that comes
   * down to knee walls about 1 m high at its west and east sides, with a ceiling that follows the roof.
   */
  static void addKneeWallHouse(AssistantCommandExecutor executor, Home home) {
    String answer = run(executor, "{\"action\":\"add_rectangular_room\",\"name\":\"Garage\",\"x\":0,\"y\":0,\"width\":400,\"depth\":600,"
        + "\"thickness\":15,\"height\":" + LEVEL_HEIGHT + "},"
        + "{\"action\":\"add_level\",\"name\":\"Level 1\",\"elevation\":" + UPPER_ELEVATION + ",\"height\":" + LEVEL_HEIGHT + "},"
        + "{\"action\":\"select_level\",\"name\":\"Level 1\"},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Bonus bath\",\"x\":0,\"y\":0,\"width\":400,\"depth\":600,"
        + "\"thickness\":15,\"height\":" + LEVEL_HEIGHT + "},"
        + "{\"action\":\"add_roof\",\"name\":\"Wing roof\",\"level\":\"Level 1\",\"points\":[[-15,-15],[415,-15],[415,615],[-15,615]],"
        + "\"eave_height\":" + KNEE_EAVE_HEIGHT + ",\"pitch\":" + KNEE_PITCH + ",\"overhang\":30,"
        + "\"edges\":[{\"type\":\"gable\"},{\"type\":\"hip\"},{\"type\":\"gable\"},{\"type\":\"hip\"}]},"
        + "{\"action\":\"fit_walls_to_roof\"},"
        + "{\"action\":\"modify_room\",\"room\":\"Bonus bath\",\"ceiling\":\"follow_roof\"}");
    assertFalse(answer, answer.contains("Couldn't"));
  }

  /**
   * Returns the height above the floor of the upper level of the underside of the hip roof.
   */
  static double getHipUnderside(double x, double y) {
    return EAVE_HEIGHT + Math.tan(Math.toRadians(HIP_PITCH)) * Math.min(Math.min(x + 15, 815 - x), Math.min(y + 15, 615 - y));
  }

  /**
   * Returns the height above the floor of the upper level of the underside of the roof over the knee walls.
   */
  static double getKneeUnderside(double x, double y) {
    return KNEE_EAVE_HEIGHT + Math.tan(Math.toRadians(KNEE_PITCH)) * Math.min(x + 15, 415 - x);
  }

  /**
   * Returns how far the highest point of a run is above the underside of a roof, measured each cm
   * along its way: negative for a run that stays under the roof.
   */
  private double getHeightAboveUnderside(HomePieceOfFurniture piece, boolean hip) {
    double [][] points = HomeSystems.getRun(this.home, piece).points;
    assertTrue(points.length >= 2);
    double above = Double.NEGATIVE_INFINITY;
    for (int i = 1; i < points.length; i++) {
      double length = Math.max(1, Math.hypot(points [i][0] - points [i - 1][0], points [i][1] - points [i - 1][1]));
      for (int step = 0; step <= length; step++) {
        double x = points [i - 1][0] + (points [i][0] - points [i - 1][0]) * step / length;
        double y = points [i - 1][1] + (points [i][1] - points [i - 1][1]) * step / length;
        double z = points [i - 1][2] + (points [i][2] - points [i - 1][2]) * step / length;
        above = Math.max(above, z - (hip ? getHipUnderside(x, y) : getKneeUnderside(x, y)));
      }
    }
    return above;
  }

  private double getHighest(HomePieceOfFurniture piece) {
    double highest = Double.NEGATIVE_INFINITY;
    for (double [] point : HomeSystems.getRun(this.home, piece).points) {
      highest = Math.max(highest, point [2]);
    }
    return highest;
  }

  private HomePieceOfFurniture getRoof() {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getName() != null && piece.getName().endsWith(" roof")) {
        return piece;
      }
    }
    return null;
  }

  /**
   * A cable drawn where the runs over the ceiling were laid before: at the height of the level plus
   * 10 cm, it comes out of the hip roof near its eaves, and check_systems tells it (#347).
   */
  @Test
  public void testRunAtTheHeightOfTheLevelComesOutOfTheHipRoof() {
    addHipRoofHouse(this.executor, this.home, true);
    String answer = run("{\"action\":\"check_systems\"}");
    assertFalse(answer, answer.contains("run_through_roof"));
    double oldHeight = LEVEL_HEIGHT + 10;
    answer = run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"status\":\"assumed\",\"points\":[[307.5,607.5,30],[307.5,607.5," + oldHeight + "],"
        + "[807.5,607.5," + oldHeight + "],[807.5,292.5," + oldHeight + "],[807.5,292.5,30]]}");
    HomePieceOfFurniture piece = last();
    String roofId = id(getRoof());
    // The top of the roof is 15 cm above its underside, which is at the top of the walls: 284.3 - 247.9 - 15
    String expected = "[run_through_roof] " + id(piece) + " \"Cable 14/2 NM\" is 21.4 cm above the top of the roof " + roofId
        + " \"Hip roof\" from point 2 to point 4";
    assertTrue(answer, answer.contains("To look at: " + expected));
    assertTrue(getHeightAboveUnderside(piece, true) > 30);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertTrue(answer, answer.contains("- warning " + expected + ": {\"action\":\"reroute\",\"ids\":[\"" + id(piece) + "\"]}"));
    assertTrue(answer, answer.contains("1 warning"));

    // In the upper half of the thickness of the roof
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"move_point\":[{\"index\":2,\"height\":258},"
        + "{\"index\":3,\"height\":258},{\"index\":4,\"height\":258}],\"status\":\"assumed\"}");
    assertTrue(answer, answer.contains("[run_through_roof] " + id(piece) + " \"Cable 14/2 NM\" lies inside the roof " + roofId
        + " \"Hip roof\", up to 10.1 cm above its underside, from point 2 to point 4"));
    // Just above its underside, between the rafters, or under it in the walls
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"move_point\":[{\"index\":2,\"height\":250},"
        + "{\"index\":3,\"height\":250},{\"index\":4,\"height\":250}],\"status\":\"assumed\"}");
    assertFalse(answer, answer.contains("run_through_roof"));
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"move_point\":[{\"index\":2,\"height\":245},"
        + "{\"index\":3,\"height\":245},{\"index\":4,\"height\":245}],\"status\":\"assumed\"}");
    assertFalse(answer, answer.contains("run_through_roof"));
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
  }

  /**
   * The runs routed over the ceiling of the upper floor travel just over the ceiling of its rooms,
   * and under the slope of the hip roof along the outside walls (#347).
   */
  @Test
  public void testRunsStayUnderTheHipRoof() {
    addHipRoofHouse(this.executor, this.home, true);
    Level upper = getLevel(this.home, "Level 1");
    Wall south = getWall(this.home, upper, 0, 607.5, 450, 607.5);
    Wall east = getWall(this.home, upper, 807.5, 0, 807.5, 600);
    Wall west = getWall(this.home, upper, -7.5, 0, -7.5, 600);
    Wall middle = getWall(this.home, upper, 457.5, 0, 457.5, 600);
    assertNotNull(south);
    assertNotNull(east);
    assertNotNull(west);
    assertNotNull(middle);
    String answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(south) + "\",\"offset\":150,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"left\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    HomePieceOfFurniture eastOutlet = last();
    HomePieceOfFurniture southOutlet = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(eastOutlet) + "\",\"system\":\"electrical.power\"}");
    HomePieceOfFurniture cable = last();
    // Over the ceiling at 243.8 cm, not over the height of the level
    assertTrue(answer, answer.contains("along the walls 248.8 cm above the floor, over the ceiling"));
    assertTrue(answer, answer.contains("under the slope of the roof " + id(getRoof())));
    assertFalse(answer, answer.contains("To look at"));
    assertTrue(String.valueOf(getHighest(cable)), getHighest(cable) <= CEILING_HEIGHT + 5.01);
    assertTrue(String.valueOf(getHeightAboveUnderside(cable, true)), getHeightAboveUnderside(cable, true) <= -2);

    // A circuit, with a light in the middle of a ceiling and a switch in the wall between the rooms
    answer = run("{\"action\":\"select_level\",\"name\":\"" + this.home.getLevels().get(0).getName() + "\"},"
        + "{\"action\":\"add_panel\",\"x\":8,\"y\":300,\"label\":\"Main panel\"},"
        + "{\"action\":\"select_level\",\"name\":\"Level 1\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Bedroom 3\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(west) + "\",\"offset\":200,\"side\":\"left\",\"circuit\":\"Bedroom 3\"},"
        + "{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(middle) + "\",\"offset\":500,\"side\":\"right\",\"circuit\":\"Bedroom 3\"},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":225,\"y\":300,\"circuit\":\"Bedroom 3\"},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(southOutlet) + "\",\"circuit\":\"Bedroom 3\"},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(eastOutlet) + "\",\"circuit\":\"Bedroom 3\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    answer = run("{\"action\":\"route_circuit\",\"circuit\":\"Bedroom 3\"}");
    assertTrue(answer, answer.contains("Routed the circuit \"Bedroom 3\""));
    assertFalse(answer, answer.contains("run_through_roof"));
    for (HomePieceOfFurniture piece : getRuns()) {
      if (piece.getLevel() == upper) {
        assertTrue(id(piece) + " " + getHeightAboveUnderside(piece, true), getHeightAboveUnderside(piece, true) <= -2);
      }
    }
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));

    // The run of a device that moves is routed again the same way
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(eastOutlet) + "\",\"offset\":450}");
    assertTrue(answer, answer.contains("were routed again"));
    for (HomePieceOfFurniture piece : getRuns()) {
      if (piece.getLevel() == upper) {
        assertTrue(id(piece) + " " + getHeightAboveUnderside(piece, true), getHeightAboveUnderside(piece, true) <= -2);
      }
    }
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
  }

  /**
   * Under a roof of 40 degrees that comes down to a knee wall, a run goes along the knee wall under
   * its top, then up under the slope in the wall of the gable (#347).
   */
  @Test
  public void testRunStaysUnderTheSteepRoofOverAKneeWall() {
    addKneeWallHouse(this.executor, this.home);
    Level upper = getLevel(this.home, "Level 1");
    Wall west = getWall(this.home, upper, -7.5, 0, -7.5, 600);
    Wall north = getWall(this.home, upper, 200, -7.5, 400, -7.5);
    assertNotNull(west);
    assertNotNull(north);
    String roofId = id(getRoof());
    // As it was routed before: up in the knee wall to the height of the level plus 10 cm
    double oldHeight = LEVEL_HEIGHT + 10;
    String answer = run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"status\":\"assumed\",\"points\":[[-7.5,357.5,30],[-7.5,357.5," + oldHeight + "],"
        + "[-7.5,-7.5," + oldHeight + "],[250,-7.5," + oldHeight + "],[250,-7.5,110]]}");
    HomePieceOfFurniture old = last();
    assertTrue(answer, answer.contains("[run_through_roof] " + id(old) + " \"Cable 14/2 NM\" is "));
    assertTrue(answer, answer.contains(" cm above the top of the roof " + roofId + " \"Wing roof\" from point 2 to point 4"));
    assertTrue(getHeightAboveUnderside(old, false) > 150);
    run("{\"action\":\"delete\",\"ids\":[\"" + id(old) + "\"]}");
    assertEquals(0, getRuns().size());

    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(west) + "\",\"offset\":250,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(north) + "\",\"offset\":50,\"side\":\"left\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    HomePieceOfFurniture lightSwitch = last();
    HomePieceOfFurniture outlet = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    // The roof hidden to look inside the house is still over the run
    getRoof().setVisible(false);
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(outlet) + "\",\"to\":\"" + id(lightSwitch) + "\",\"system\":\"electrical.power\"}");
    assertTrue(answer, answer.contains("under the slope of the roof " + roofId));
    assertFalse(answer, answer.contains("To look at"));
    HomePieceOfFurniture cable = last();
    assertTrue(String.valueOf(getHeightAboveUnderside(cable, false)), getHeightAboveUnderside(cable, false) <= -2);
    // Along the knee wall under its top, and up to the ridge
    double [][] points = getRun(cable).points;
    assertEquals(-7.5, points [1][0], 0.01);
    assertTrue(Arrays.toString(points [1]), points [1][2] > 95 && points [1][2] < 105);
    assertTrue(String.valueOf(getHighest(cable)), getHighest(cable) > 250);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
    getRoof().setVisible(true);

    // The same after the outlet moved, and with reroute
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"offset\":400}");
    assertTrue(answer, answer.contains("were routed again"));
    cable = getRuns().get(0);
    assertTrue(String.valueOf(getHeightAboveUnderside(cable, false)), getHeightAboveUnderside(cable, false) <= -2);
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(cable) + "\",\"height\":" + oldHeight + ",\"status\":\"assumed\"}");
    assertTrue(answer, answer.contains("[run_through_roof]"));
    answer = run("{\"action\":\"reroute\",\"id\":\"" + id(cable) + "\"}");
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    assertTrue(String.valueOf(getHeightAboveUnderside(cable, false)), getHeightAboveUnderside(cable, false) <= -2);

    // To a light of the sloped ceiling: between the rafters just above the underside of the roof, where it
    // shows neither in the room nor on the roof
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":120,\"y\":300}");
    assertFalse(answer, answer.contains("Couldn't"));
    HomePieceOfFurniture light = last();
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(outlet) + "\",\"to\":\"" + id(light) + "\",\"system\":\"electrical.lighting\"}");
    assertFalse(answer, answer.contains("To look at"));
    HomePieceOfFurniture lightCable = last();
    double above = getHeightAboveUnderside(lightCable, false);
    assertTrue(String.valueOf(above), above > 0 && above <= 2.01);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
  }

  private HomeSystems.Run getRun(HomePieceOfFurniture piece) {
    return HomeSystems.getRun(this.home, piece);
  }

  /**
   * Without roof and without ceiling of their own for the rooms, the runs are routed as they were:
   * 10 cm over the height of the level.
   */
  @Test
  public void testRunsOfAHomeWithoutRoofAreRoutedAsBefore() {
    addHipRoofHouse(this.executor, this.home, false);
    Level upper = getLevel(this.home, "Level 1");
    Wall south = getWall(this.home, upper, 0, 607.5, 450, 607.5);
    Wall east = getWall(this.home, upper, 807.5, 0, 807.5, 600);
    run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(south) + "\",\"offset\":150,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"left\"}");
    HomePieceOfFurniture eastOutlet = last();
    HomePieceOfFurniture southOutlet = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    String answer = run("{\"action\":\"add_run\",\"from\":\"" + id(southOutlet) + "\",\"to\":\"" + id(eastOutlet) + "\",\"system\":\"electrical.power\"}");
    assertTrue(answer, answer.contains("along the walls 284.3 cm above the floor, over the ceiling: "));
    assertEquals("[[307.5, 607.5, 30.0], [307.5, 607.5, 284.3], [807.5, 607.5, 284.3], [807.5, 292.5, 284.3], [807.5, 292.5, 30.0]]",
        Arrays.deepToString(getRun(last()).points));
    // Under a roof that is higher than its way too
    HomePieceOfFurniture cable = last();
    answer = run("{\"action\":\"add_roof\",\"name\":\"High roof\",\"level\":\"Level 1\",\"points\":[[-15,-15],[815,-15],[815,615],[-15,615]],"
        + "\"eave_height\":300,\"pitch\":30,\"type\":\"hip\"},"
        + "{\"action\":\"reroute\",\"id\":\"" + id(cable) + "\"}");
    assertTrue(answer, answer.contains("Added the roof"));
    assertTrue(answer, answer.contains("check_systems has no warning about it"));
    assertEquals("[[307.5, 607.5, 30.0], [307.5, 607.5, 284.3], [807.5, 607.5, 284.3], [807.5, 292.5, 284.3], [807.5, 292.5, 30.0]]",
        Arrays.deepToString(getRun(cable).points));
    answer = run("{\"action\":\"add_circuit\",\"name\":\"A\",\"amps\":15},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(southOutlet) + "\",\"circuit\":\"A\"},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(eastOutlet) + "\",\"circuit\":\"A\"},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":225,\"y\":300,\"circuit\":\"A\"},"
        + "{\"action\":\"delete\",\"ids\":[\"" + id(cable) + "\"]},"
        + "{\"action\":\"route_circuit\",\"circuit\":\"A\"}");
    assertTrue(answer, answer.contains("Routed the circuit \"A\": 2 cables"));
    for (HomePieceOfFurniture piece : getRuns()) {
      assertEquals(284.3, getHighest(piece), 0.001);
    }
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
  }
}

/*
 * TrimUnderRoofTest.java 7 dec. 2026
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

import java.util.Arrays;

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
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the moldings and the window treatments under a roof: a chair rail and a wainscot stop where
 * the wall is lower than them, as on a low knee wall and at the low end of a gable, and the rod of a
 * curtain or a valance stays under the slope over a window of a gable.
 */
public class TrimUnderRoofTest {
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

  private HomePieceOfFurniture getPiece(String name) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (name.equals(piece.getName())) {
        return piece;
      }
    }
    return null;
  }

  private Room getRoom(String name) {
    for (Room room : this.home.getRooms()) {
      if (name.equals(room.getName())) {
        return room;
      }
    }
    return null;
  }

  private static float getMinX(HomePieceOfFurniture piece) {
    float min = Float.MAX_VALUE;
    for (float [] point : piece.getPoints()) {
      min = Math.min(min, point [0]);
    }
    return min;
  }

  /**
   * In a room whose knee walls are 66.7 cm high under a roof of 40 degrees, a wainscot of 92 cm goes up
   * to the top of the knee wall only, a chair rail at 86 cm isn't built on it, and on the gable both
   * start where the wall is as high as them: they came out of the roof.
   */
  @Test
  public void testMoldingsStopWhereTheWallIsLowerThanThem() {
    String answer = run("{\"action\":\"add_rectangular_room\",\"name\":\"Garage\",\"x\":0,\"y\":0,\"width\":400,\"depth\":600,\"thickness\":15,\"height\":274.3},"
        + "{\"action\":\"add_level\",\"name\":\"Level 1\",\"elevation\":300,\"height\":274.3},{\"action\":\"select_level\",\"name\":\"Level 1\"},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Attic room\",\"x\":0,\"y\":0,\"width\":400,\"depth\":600,\"thickness\":15,\"height\":274.3},"
        + "{\"action\":\"add_roof\",\"name\":\"Wing roof\",\"level\":\"Level 1\",\"points\":[[-15,-15],[415,-15],[415,615],[-15,615]],"
        + "\"eave_height\":60,\"pitch\":40,\"overhang\":30,\"edges\":[{\"type\":\"gable\"},{\"type\":\"hip\"},{\"type\":\"gable\"},{\"type\":\"hip\"}]},"
        + "{\"action\":\"fit_walls_to_roof\"},{\"action\":\"modify_room\",\"room\":\"Attic room\",\"ceiling\":\"follow_roof\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    Wall northWest = AssistantRunsUnderRoofTest.getWall(this.home, upper, 0, -7.5, 200, -7.5);
    assertNotNull(west);
    assertNotNull(northWest);
    assertEquals(66.7, west.getHeight(), 0.05);
    String room = id(getRoom("Attic room"));

    // On the knee wall: the wainscot up to 3 cm under its top, and no chair rail
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"wainscot\":{\"height\":92,\"panels\":true},\"walls\":[\"" + id(west) + "\"]}");
    HomePieceOfFurniture wainscot = getPiece("Wainscot - Attic room");
    assertNotNull(answer, wainscot);
    assertTrue(answer, answer.contains("On [" + id(west) + "], lower than it, it stops 3 cm under the top of the wall. "
        + "The whole wainscot of the room has a cap of 3 cm."));
    assertEquals(63.7, wainscot.getElevation() + wainscot.getHeight(), 0.05);
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"chair_rail\":true,\"walls\":[\"" + id(west) + "\"]}");
    assertNull(answer, getPiece("Chair rail - Attic room"));

    // On the gable, 66.3 cm high at its west end and 240.4 cm at the ridge: the wainscot follows the slope from that
    // end, and the rail starts where the wall is 3 cm higher than its top, 89 cm high
    answer = run("{\"action\":\"remove_trim\",\"room\":\"" + room + "\"},"
        + "{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"wainscot\":true,\"chair_rail\":true,\"walls\":[\"" + id(northWest) + "\"]}");
    wainscot = getPiece("Wainscot - Attic room");
    HomePieceOfFurniture rail = getPiece("Chair rail - Attic room");
    assertNotNull(answer, wainscot);
    assertNotNull(answer, rail);
    double slope = (northWest.getHeightAtEnd() - northWest.getHeight()) / northWest.getLength();
    assertEquals(92, wainscot.getElevation() + wainscot.getHeight(), 0.05);
    assertTrue(answer, answer.contains("Under the top of [" + id(northWest) + "], which slopes lower than it, it follows the slope 3 cm under the "
        + "top of the wall, its boards and its panels cut along it under a cap rail."));
    assertTrue(answer, answer.contains("it runs level where the wall is 3 cm higher than it at least, and ends there with a return, "
        + "cut at 45 degrees back to the wall."));
    assertEquals(0, getMinX(wainscot), 0.6);
    assertEquals(89, rail.getElevation() + rail.getHeight(), 0.05);
    assertEquals(-7.5 + (91.5 - northWest.getHeight()) / slope, getMinX(rail), 0.6);
    assertTrue(String.valueOf(getMinX(rail)), getMinX(rail) > 15);

    // Around the whole room: nothing of the rail on the knee walls, 400 cm apart
    answer = run("{\"action\":\"remove_trim\",\"room\":\"" + room + "\"},{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"chair_rail\":true,\"crown\":true}");
    rail = getPiece("Chair rail - Attic room");
    assertNotNull(answer, rail);
    assertTrue(String.valueOf(rail.getWidth()), rail.getWidth() < 370);
    // The crown stays at the top of the knee walls
    HomePieceOfFurniture crown = getPiece("Crown molding - Attic room");
    assertNotNull(answer, crown);
    assertTrue(String.valueOf(crown.getElevation() + crown.getHeight()), crown.getElevation() + crown.getHeight() <= 66.75);
  }

  /**
   * Returns the points of the model of a piece that isn't turned, in the plan: {x, y, height above the floor}.
   */
  private static java.util.List<double []> getModelPoints(HomePieceOfFurniture piece) throws Exception {
    java.util.List<float []> vertices = new java.util.ArrayList<float []>();
    java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(piece.getModel().openStream(), "ISO-8859-1"));
    try {
      for (String line = reader.readLine(); line != null; line = reader.readLine()) {
        if (line.startsWith("v ")) {
          String [] values = line.trim().split("\\s+");
          vertices.add(new float [] {Float.parseFloat(values [1]), Float.parseFloat(values [2]), Float.parseFloat(values [3])});
        }
      }
    } finally {
      reader.close();
    }
    float [] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
    float [] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
    for (float [] vertex : vertices) {
      for (int i = 0; i < 3; i++) {
        min [i] = Math.min(min [i], vertex [i]);
        max [i] = Math.max(max [i], vertex [i]);
      }
    }
    java.util.List<double []> points = new java.util.ArrayList<double []>();
    for (float [] vertex : vertices) {
      points.add(new double [] {piece.getX() + ((vertex [0] - min [0]) / (max [0] - min [0]) - 0.5) * piece.getWidth(),
          piece.getY() + ((vertex [2] - min [2]) / (max [2] - min [2]) - 0.5) * piece.getDepth(),
          piece.getElevation() + (vertex [1] - min [1]) / (max [1] - min [1]) * piece.getHeight()});
    }
    return points;
  }

  /**
   * Under the rake of a shed roof of 20 degrees, where the wall goes from 48 cm to 235 cm, a wainscot of
   * 92 cm follows the top of the wall 3 cm under it, with a cap along the slope, from the low corner to the
   * place where the wall is high enough, and is at its full height from there; a chair rail runs level
   * where the wall is higher than it and ends with a return.
   */
  @Test
  public void testWainscotFollowsTheRakeOfAWall() throws Exception {
    String answer = run("{\"action\":\"add_rectangular_room\",\"name\":\"Attic\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,\"thickness\":15,\"height\":274.3},"
        + "{\"action\":\"add_roof\",\"name\":\"Shed roof\",\"points\":[[-15,-15],[515,-15],[515,415],[-15,415]],"
        + "\"eave_height\":45,\"pitch\":20,\"overhang\":20,\"type\":\"shed\",\"low_side\":\"west\"},"
        + "{\"action\":\"fit_walls_to_roof\"},{\"action\":\"modify_room\",\"room\":\"Attic\",\"ceiling\":\"follow_roof\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    Wall north = AssistantRunsUnderRoofTest.getWall(this.home, null, 0, -7.5, 500, -7.5);
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, null, -7.5, 0, -7.5, 400);
    assertNotNull(north);
    assertNotNull(west);
    assertEquals(47.7, north.getHeight(), 0.1);
    assertEquals(235.2, north.getHeightAtEnd(), 0.1);
    double slope = (north.getHeightAtEnd() - north.getHeight()) / north.getLength();
    String room = id(getRoom("Attic"));
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"wainscot\":{\"height\":92,\"panels\":true}}");
    HomePieceOfFurniture wainscot = getPiece("Wainscot - Attic");
    assertNotNull(answer, wainscot);
    assertTrue(answer, answer.contains("it follows the slope 3 cm under the top of the wall, its boards and its panels cut along it under a cap rail"));
    assertTrue(answer, answer.contains("On [" + id(west) + "], lower than it, it stops 3 cm under the top of the wall"));
    assertEquals(92, wainscot.getElevation() + wainscot.getHeight(), 0.05);
    // Where the top of the wall, less 3 cm, reaches 92 cm
    double full = -7.5 + (95 - north.getHeight()) / slope;
    double lowEnd = Double.MAX_VALUE;
    double highestOnRake = 0;
    int onLine = 0;
    double firstOnLine = Double.MAX_VALUE;
    double lastOnLine = -Double.MAX_VALUE;
    int count = 0;
    for (double [] point : getModelPoints(wainscot)) {
      if (point [1] < 4) {
        // Against the north wall: nothing above the line 3 cm under the top of the wall, nor above 92 cm
        count++;
        double line = Math.min(92, north.getHeight() + slope * (point [0] + 7.5) - 3);
        assertTrue(Arrays.toString(point) + " " + line, point [2] <= line + 0.3);
        lowEnd = Math.min(lowEnd, point [0]);
        if (point [0] < full - 1 && point [2] > 20) {
          highestOnRake = Math.max(highestOnRake, point [2]);
          if (Math.abs(point [2] - line) < 0.3) {
            onLine++;
            firstOnLine = Math.min(firstOnLine, point [0]);
            lastOnLine = Math.max(lastOnLine, point [0]);
          }
        }
      } else if (point [0] < 4 && point [1] < 396) {
        // Against the west wall, 47.9 cm high
        assertTrue(Arrays.toString(point), point [2] <= west.getHeight() - 3 + 0.3);
      }
    }
    assertTrue(count > 20);
    // Against the faces of the walls, in the room of 500 x 400 cm: no board is in a wall
    assertEquals(500, wainscot.getWidth(), 0.05);
    assertEquals(400, wainscot.getDepth(), 0.05);
    for (double [] point : getModelPoints(wainscot)) {
      if (point [1] > 396) {
        // Against the south wall, which goes the other way
        assertTrue(Arrays.toString(point), point [2] <= Math.min(92, north.getHeight() + slope * (point [0] + 7.5) - 3) + 0.3);
      }
    }
    // From the low corner, with no gap, its cap on the line all along the rake
    assertEquals(0, lowEnd, 0.6);
    assertTrue(onLine + " " + firstOnLine + " " + lastOnLine, onLine >= 4 && firstOnLine < 3 && lastOnLine > full - 12);
    assertTrue(String.valueOf(highestOnRake), highestOnRake > 85);
    // Built again the same, it keeps its description: the shapes of its boards don't change what tells them apart
    String description = wainscot.getProperty("assistantTrim");
    assertNotNull(description);
    run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"wainscot\":{\"height\":92,\"panels\":true}}");
    assertEquals(description, getPiece("Wainscot - Attic").getProperty("assistantTrim"));

    // The chair rail: from where the wall is 92 cm high, with a return of its depth of 2 cm
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"chair_rail\":true,\"walls\":[\"" + id(north) + "\"]}");
    HomePieceOfFurniture rail = getPiece("Chair rail - Attic");
    assertNotNull(answer, rail);
    assertTrue(answer, answer.contains("ends there with a return, cut at 45 degrees back to the wall"));
    double start = -7.5 + (91.5 - north.getHeight()) / slope;
    double faceStart = Double.MAX_VALUE;
    double frontStart = Double.MAX_VALUE;
    for (double [] point : getModelPoints(rail)) {
      assertTrue(Arrays.toString(point), point [2] <= north.getHeight() + slope * (point [0] + 7.5) - 2.4);
      if (point [1] < 0.5) {
        faceStart = Math.min(faceStart, point [0]);
      } else if (point [1] > 1.5) {
        frontStart = Math.min(frontStart, point [0]);
      }
    }
    assertEquals(start, faceStart, 0.6);
    assertEquals(start + 2, frontStart, 0.6);

    // In a room whose walls are all higher than it, the wainscot is as before: no cap, 92 cm high
    answer = run("{\"action\":\"add_rectangular_room\",\"name\":\"Hall\",\"x\":1000,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":15,\"height\":250}");
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + id(getRoom("Hall")) + "\",\"wainscot\":true}");
    assertFalse(answer, answer.contains("cap"));
    assertTrue(answer, answer.contains("4 parts along the walls that face the room"));
  }

  /**
   * Over a window that fits under the slope of a gable, the rod of a curtain and a valance, wider than
   * the window, stay under the ceiling at their lowest end; in a room with a level ceiling they are
   * above the window as before.
   */
  @Test
  public void testWindowTreatmentsStayUnderTheSlope() {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Window\",\"x\":105,\"y\":-7.5,\"angle\":0,\"width\":60,\"height\":80,\"elevation\":80}");
    assertFalse(answer, answer.contains("Couldn't"));
    HomePieceOfFurniture window = getPiece("Window");
    assertNotNull(window);
    answer = run("{\"action\":\"check_home\"}");
    assertFalse(answer, answer.contains("door_through_roof"));
    answer = run("{\"action\":\"add_window_treatment\",\"window\":\"" + id(window) + "\",\"type\":\"curtain\"},"
        + "{\"action\":\"add_window_treatment\",\"window\":\"" + id(window) + "\",\"type\":\"valance\"},"
        + "{\"action\":\"add_window_treatment\",\"window\":\"" + id(window) + "\",\"type\":\"blind\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    int treatments = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getName() != null && piece.getName().endsWith(" - Window")) {
        treatments++;
        // The underside of the roof over its lowest end, in the room
        double ceiling = AssistantRunsUnderRoofTest.getKneeUnderside(getMinX(piece), 3);
        double top = piece.getElevation() + piece.getHeight();
        assertTrue(piece.getName() + " " + top + " " + ceiling, top <= ceiling);
        // And still at the top of the window, 160 cm above the floor
        assertTrue(piece.getName() + " " + top, top >= 160);
      }
    }
    assertEquals(3, treatments);

    // On the ground level, under a level ceiling: the rod 8 cm above the window, and the valance 20 cm above it
    answer = run("{\"action\":\"select_level\",\"name\":\"" + this.home.getLevels().get(0).getName() + "\"},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Window\",\"x\":105,\"y\":-7.5,\"angle\":0,\"width\":60,\"height\":80,\"elevation\":80}");
    HomePieceOfFurniture lowerWindow = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertEquals(this.home.getLevels().get(0), lowerWindow.getLevel());
    answer = run("{\"action\":\"add_window_treatment\",\"window\":\"" + id(lowerWindow) + "\",\"type\":\"curtain\"}");
    HomePieceOfFurniture curtain = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertEquals(170.5, curtain.getElevation() + curtain.getHeight(), 0.05);
    answer = run("{\"action\":\"add_window_treatment\",\"window\":\"" + id(lowerWindow) + "\",\"type\":\"valance\"}");
    HomePieceOfFurniture valance = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertEquals(180, valance.getElevation() + valance.getHeight(), 0.05);
  }
}

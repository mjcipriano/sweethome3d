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

    // On the knee wall: the wainscot up to its top, and no chair rail
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"wainscot\":{\"height\":92,\"panels\":true},\"walls\":[\"" + id(west) + "\"]}");
    HomePieceOfFurniture wainscot = getPiece("Wainscot - Attic room");
    assertNotNull(answer, wainscot);
    assertTrue(answer, answer.contains("and where a wall is lower than it under a roof"));
    assertEquals(66.7, wainscot.getElevation() + wainscot.getHeight(), 0.05);
    answer = run("{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"chair_rail\":true,\"walls\":[\"" + id(west) + "\"]}");
    assertNull(answer, getPiece("Chair rail - Attic room"));

    // On the gable, 66.3 cm high at its west end and 240.4 cm at the ridge: from where the wall is 92 cm high, 30 cm
    // from that end, and from where it is 89 cm high for the rail
    answer = run("{\"action\":\"remove_trim\",\"room\":\"" + room + "\"},"
        + "{\"action\":\"add_trim\",\"room\":\"" + room + "\",\"wainscot\":true,\"chair_rail\":true,\"walls\":[\"" + id(northWest) + "\"]}");
    wainscot = getPiece("Wainscot - Attic room");
    HomePieceOfFurniture rail = getPiece("Chair rail - Attic room");
    assertNotNull(answer, wainscot);
    assertNotNull(answer, rail);
    double slope = (northWest.getHeightAtEnd() - northWest.getHeight()) / northWest.getLength();
    assertEquals(92, wainscot.getElevation() + wainscot.getHeight(), 0.05);
    assertEquals(-7.5 + (92 - northWest.getHeight()) / slope, getMinX(wainscot), 0.6);
    assertEquals(89, rail.getElevation() + rail.getHeight(), 0.05);
    assertEquals(-7.5 + (89 - northWest.getHeight()) / slope, getMinX(rail), 0.6);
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

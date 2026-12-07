/*
 * FurnitureUnderRoofTest.java 7 dec. 2026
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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the furniture under a roof: <code>furnish_room</code> doesn't put a piece where the ceiling or
 * the roof over it is lower than the piece, as a wardrobe against a knee wall, and
 * <code>check_home</code> tells a piece that comes out of a ceiling that slopes or was lowered
 * (<code>furniture_above_ceiling</code>).
 */
public class FurnitureUnderRoofTest {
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

  private Room getRoom(String name) {
    for (Room room : this.home.getRooms()) {
      if (name.equals(room.getName())) {
        return room;
      }
    }
    return null;
  }

  /**
   * Returns how far the top of a piece is above the underside of the roof of the knee wall house, at
   * the corner of its box where that roof is the lowest.
   */
  private static double getHeightAboveKneeRoof(HomePieceOfFurniture piece) {
    double lowest = Double.MAX_VALUE;
    for (float [] point : piece.getPoints()) {
      lowest = Math.min(lowest, AssistantRunsUnderRoofTest.getKneeUnderside(point [0], point [1]));
    }
    return piece.getElevation() + piece.getHeight() - lowest;
  }

  /**
   * In a room with knee walls under a roof of 40 degrees, the wardrobe of 165 cm that furnish_room places
   * doesn't go against a knee wall, where it came out of the roof.
   */
  @Test
  public void testFurnishRoomKeepsTallFurnitureUnderTheSlopes() {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Door\",\"x\":200,\"y\":607.5,\"angle\":0}");
    assertFalse(answer, answer.contains("Couldn't"));
    int count = this.home.getFurniture().size();
    answer = run("{\"action\":\"furnish_room\",\"room\":\"Bonus bath\",\"type\":\"bedroom\"}");
    assertTrue(answer, answer.contains("Furnished the room"));
    assertTrue(answer, answer.contains("\"Wardrobe\""));
    HomePieceOfFurniture wardrobe = null;
    for (int i = count; i < this.home.getFurniture().size(); i++) {
      HomePieceOfFurniture piece = this.home.getFurniture().get(i);
      assertEquals(upper, piece.getLevel());
      assertTrue(piece.getName() + " " + getHeightAboveKneeRoof(piece), getHeightAboveKneeRoof(piece) <= -0.9);
      if ("Wardrobe".equals(piece.getName())) {
        wardrobe = piece;
      }
    }
    assertNotNull(wardrobe);
    assertTrue(wardrobe.getHeight() > 150);
    answer = run("{\"action\":\"check_home\"}");
    assertFalse(answer, answer.contains("furniture_above_ceiling"));

    // Put by hand against the west knee wall, as it was placed before: it comes out of the ceiling and of the roof
    answer = run("{\"action\":\"modify_furniture\",\"id\":\"" + id(wardrobe) + "\",\"x\":28,\"y\":480,\"angle\":270}");
    assertTrue(String.valueOf(getHeightAboveKneeRoof(wardrobe)), getHeightAboveKneeRoof(wardrobe) > 40);
    answer = run("{\"action\":\"check_home\"}");
    assertTrue(answer, answer.contains("[furniture_above_ceiling] " + id(wardrobe) + " \"Wardrobe\" reaches 165 cm, above the ceiling or the roof over "
        + id(getRoom("Bonus bath")) + " \"Bonus bath\", which comes down to "));
    assertTrue(answer, answer.contains("it comes out of that ceiling, or of the roof behind it"));
  }

  /**
   * check_home tells a piece higher than the ceiling of its room where it slopes (ceiling_slopes) or
   * was lowered, and says nothing of the same piece in a room that keeps the ceiling of its level.
   */
  @Test
  public void testCheckHomeTellsFurnitureAboveASlopedOrALoweredCeiling() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, false);
    String answer = run("{\"action\":\"add_furniture\",\"name\":\"Wardrobe\",\"x\":40,\"y\":300,\"angle\":270},"
        + "{\"action\":\"add_furniture\",\"name\":\"Wardrobe\",\"x\":600,\"y\":300},"
        + "{\"action\":\"check_home\"}");
    assertFalse(answer, answer.contains("Couldn't"));
    assertFalse(answer, answer.contains("furniture_above_ceiling"));
    HomePieceOfFurniture east = last();
    HomePieceOfFurniture west = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    assertEquals(165, west.getHeight(), 0.5);

    // A slope from 120 cm along the west side of Bedroom 3, and the ceiling of Bedroom 4 lowered to 150 cm
    answer = run("{\"action\":\"modify_room\",\"room\":\"Bedroom 3\",\"ceiling_slopes\":[{\"side\":\"west\",\"from\":120,\"pitch\":40}],"
        + "\"flat_ceiling_at\":243.8},"
        + "{\"action\":\"modify_room\",\"room\":\"Bedroom 4\",\"ceiling_height\":150},"
        + "{\"action\":\"check_home\"}");
    assertTrue(answer, answer.contains("[furniture_above_ceiling] " + id(west) + " \"Wardrobe\" reaches 165 cm, above the ceiling or the roof over "
        + id(getRoom("Bedroom 3")) + " \"Bedroom 3\", which comes down to "));
    assertTrue(answer, answer.contains("[furniture_above_ceiling] " + id(east) + " \"Wardrobe\" reaches 165 cm, above the ceiling or the roof over "
        + id(getRoom("Bedroom 4")) + " \"Bedroom 4\", which comes down to 150 cm over it"));

    // Under the flat part of the ceiling, 243.8 cm high, it is told no more
    answer = run("{\"action\":\"modify_furniture\",\"id\":\"" + id(west) + "\",\"x\":300},{\"action\":\"check_home\"}");
    assertFalse(answer, answer.contains("[furniture_above_ceiling] " + id(west)));

    // furnish_room keeps the wardrobe out of the slope
    run("{\"action\":\"delete\",\"ids\":[\"" + id(west) + "\"]}");
    answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Door\",\"x\":200,\"y\":607.5,\"angle\":0,\"level\":\"Level 1\"},"
        + "{\"action\":\"furnish_room\",\"room\":\"Bedroom 3\",\"type\":\"bedroom\"},{\"action\":\"check_home\"}");
    assertTrue(answer, answer.contains("Furnished the room"));
    assertFalse(answer, answer.contains("[furniture_above_ceiling] F") && !answer.contains("[furniture_above_ceiling] " + id(east)));
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if ("Wardrobe".equals(piece.getName()) && piece != east) {
        float lowest = Float.MAX_VALUE;
        for (float [] point : piece.getPoints()) {
          lowest = Math.min(lowest, point [0]);
        }
        // Where the slope is higher than it: 120 cm plus 0.84 cm per cm from the west side
        assertTrue(String.valueOf(lowest), 120 + Math.tan(Math.toRadians(40)) * lowest >= piece.getHeight());
      }
    }
  }
}

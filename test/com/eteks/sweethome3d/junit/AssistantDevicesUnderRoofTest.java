/*
 * AssistantDevicesUnderRoofTest.java 7 dec. 2026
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
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the devices of the building systems under a roof: a device of a wall stays under the top of a
 * knee wall, under the eaves and under a ceiling that is lower than its usual height, a device of a
 * ceiling stays under a ceiling that slopes - the one that follows a roof or the one a room got with
 * <code>ceiling_slopes</code> - and <code>check_systems</code> tells the ones that don't
 * (<code>device_above_wall</code>, <code>device_above_ceiling</code>).
 */
public class AssistantDevicesUnderRoofTest {
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private String                   previousNo3D;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home((float)AssistantRunsUnderRoofTest.LEVEL_HEIGHT);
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

  private static double getTop(HomePieceOfFurniture piece) {
    return piece.getElevation() + piece.getHeight();
  }

  /**
   * Returns how far the top of a piece is above the underside of the roof of the knee wall house at
   * the corner of its box where that roof is the lowest.
   */
  private static double getHeightAboveKneeRoof(HomePieceOfFurniture piece) {
    double lowest = Double.MAX_VALUE;
    for (float [] point : piece.getPoints()) {
      lowest = Math.min(lowest, AssistantRunsUnderRoofTest.getKneeUnderside(point [0], point [1]));
    }
    return getTop(piece) - lowest;
  }

  /**
   * On a knee wall 106.7 cm high, the devices that stand higher than that as a rule - a switch at 110 cm,
   * a thermostat at 150 cm - are put under the top of the wall, and check_systems tells the ones that
   * were put above it.
   */
  @Test
  public void testWallDevicesStayUnderTheTopOfAKneeWall() {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    Wall north = AssistantRunsUnderRoofTest.getWall(this.home, upper, 200, -7.5, 400, -7.5);
    assertNotNull(west);
    assertNotNull(north);
    assertEquals(106.7, west.getHeight(), 0.05);

    // In the room: the right side of the west wall, which goes from the south to the north
    String answer = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(west) + "\",\"offset\":100,\"side\":\"right\"}");
    HomePieceOfFurniture lightSwitch = last();
    assertTrue(answer, answer.contains("its center 99 cm above the floor, lowered from the usual 110 cm to stay under the top of the wall "
        + id(west) + ", 106.7 cm high there (\"height\" puts it elsewhere)"));
    assertEquals(104.7, getTop(lightSwitch), 0.05);
    answer = run("{\"action\":\"add_device\",\"type\":\"thermostat\",\"wall\":\"" + id(west) + "\",\"offset\":200,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("lowered from the usual 150 cm to stay under the top of the wall " + id(west)));
    assertEquals(104.7, getTop(last()), 0.05);
    // An outlet is under it already, and the gable is tall enough for a switch at its middle
    answer = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(west) + "\",\"offset\":300,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("its center 30 cm above the floor."));
    answer = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(north) + "\",\"offset\":40,\"side\":\"left\"}");
    HomePieceOfFurniture gableSwitch = last();
    assertTrue(answer, answer.contains("its center 110 cm above the floor."));
    // A towel bar, at 122 cm as a rule
    answer = run("{\"action\":\"add_accessory\",\"type\":\"towel_bar\",\"wall\":\"" + id(west) + "\",\"offset\":400,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("lowered from the usual 122 cm to stay under the top of the wall " + id(west)));
    assertTrue(String.valueOf(getTop(last())), getTop(last()) <= 104.75);
    // At the outer side, under the eaves that come lower than the top of the wall
    answer = run("{\"action\":\"add_device\",\"type\":\"wall_light\",\"wall\":\"" + id(west) + "\",\"offset\":300,\"side\":\"left\"}");
    HomePieceOfFurniture outdoorLight = last();
    assertTrue(answer, answer.contains("lowered from the usual 180 cm to stay under the underside of the roof over it, "));
    assertTrue(String.valueOf(getHeightAboveKneeRoof(outdoorLight)), getHeightAboveKneeRoof(outdoorLight) <= -1.9);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // A height that is asked is kept, and told
    answer = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(west) + "\",\"offset\":500,\"side\":\"right\",\"height\":110}");
    HomePieceOfFurniture asked = last();
    assertTrue(answer, answer.contains("its center 110 cm above the floor. Warning [device_above_wall]: its top, 115.8 cm above the floor, "
        + "passes the top of the wall " + id(west) + ", 106.7 cm high there: it shows above the wall, or on the roof over it"));
    assertEquals(115.75, getTop(asked), 0.05);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    String expected = "- warning [device_above_wall] " + id(asked) + " \"Switch\" passes the top of the wall " + id(west)
        + " by 9 cm: its top is 115.8 cm above the floor and the wall is 106.7 cm high there, so it shows above the wall, on the roof "
        + "over it, or is hidden behind the ceiling - {\"action\":\"modify_device\",\"id\":\"" + id(asked) + "\",\"height\":98.9} puts it under it";
    assertTrue(answer, answer.contains(expected));
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(asked) + "\",\"height\":98.9}");
    assertFalse(answer, answer.contains("device_above"));
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // Moved from the gable to the knee wall, the switch goes under its top; a height asked above it is told
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(gableSwitch) + "\",\"wall\":\"" + id(west) + "\",\"offset\":560,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("its center 99 cm above the floor, lowered from the usual 110 cm to stay under the top of the wall " + id(west)));
    assertEquals(104.7, getTop(gableSwitch), 0.05);
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(gableSwitch) + "\",\"height\":120}");
    assertTrue(answer, answer.contains("Warning [device_above_wall] " + id(gableSwitch) + " \"Switch\" passes the top of the wall " + id(west)));
  }

  /**
   * Under a ceiling that follows a roof of 40 degrees, a device of the ceiling stays level and enters
   * the ceiling by 6 cm at most at its lowest side: a return grille or a fan no longer comes out of the roof.
   */
  @Test
  public void testCeilingDevicesStayUnderACeilingThatFollowsTheRoof() {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    Room room = getRoom("Bonus bath");
    // A smoke detector of 14 cm enters the ceiling by less than 6 cm: at the ceiling over its middle
    String answer = run("{\"action\":\"add_device\",\"type\":\"smoke_detector\",\"x\":140,\"y\":220}");
    HomePieceOfFurniture detector = last();
    assertTrue(answer, answer.contains("its top 230.1 cm above the floor, the ceiling of " + id(room) + " \"Bonus bath\" under the slope of the roof."));
    assertEquals(AssistantRunsUnderRoofTest.getKneeUnderside(140, 220), getTop(detector), 0.05);
    // A return grille of 51 x 36 cm and a fan of 122 cm are lowered
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_return\",\"x\":300,\"y\":460}");
    HomePieceOfFurniture grille = last();
    assertTrue(answer, answer.contains("its top 181.1 cm above the floor, the ceiling of " + id(room) + " \"Bonus bath\" under the slope of the roof; "
        + "it stays level, 15.4 cm under the ceiling at its middle, as the ceiling or the roof over it comes down to 175.1 cm over its lowest side"));
    assertEquals(6, getHeightAboveKneeRoof(grille), 0.1);
    answer = run("{\"action\":\"add_device\",\"type\":\"fan\",\"x\":100,\"y\":160}");
    HomePieceOfFurniture fan = last();
    assertTrue(answer, answer.contains("it stays level, 45.2 cm under the ceiling at its middle"));
    assertEquals(6, getHeightAboveKneeRoof(fan), 0.1);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // As it was placed before, its top at the ceiling over its middle: 21.4 cm into the roof, 15 cm thick, at its lowest side
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(grille) + "\",\"height\":196.5}");
    assertEquals(21.4, getHeightAboveKneeRoof(grille), 0.1);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    String expected = "- warning [device_above_ceiling] " + id(grille) + " \"Ceiling return grille\" is above its ceiling: its top is 196.5 cm above "
        + "the floor, and the ceiling of " + id(room) + " \"Bonus bath\" under the slope of the roof is 196.5 cm high over its middle, the ceiling "
        + "or the roof coming down to 175.1 cm over its lowest side, so it is hidden in the ceiling, or comes out of the roof behind it - "
        + "{\"action\":\"modify_device\",\"id\":\"" + id(grille) + "\",\"height\":181} puts its top there";
    assertTrue(answer, answer.contains(expected));
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(grille) + "\",\"height\":181},{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));
    // Moved, it goes under the ceiling of its new place
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(grille) + "\",\"x\":100,\"y\":460}");
    assertTrue(answer, answer.contains("it stays level, 15.4 cm under the ceiling at its middle"));
    assertEquals(6, getHeightAboveKneeRoof(grille), 0.1);
  }

  /**
   * In a room with slopes of its own (ceiling_slopes), the devices of the ceiling are under the slope
   * and not at the height of its flat part, and the devices of its low wall under the slope too.
   */
  @Test
  public void testDevicesUnderTheSlopesOfARoom() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, true);
    Room room = getRoom("Bedroom 3");
    String answer = run("{\"action\":\"modify_room\",\"room\":\"Bedroom 3\",\"ceiling_slopes\":[{\"side\":\"west\",\"from\":120,\"pitch\":40}],"
        + "\"flat_ceiling_at\":243.8}");
    assertTrue(answer, answer.contains("under the slope that rises from 120 cm along the west side at 40 degrees"));
    // 60 cm from the west side the slope is 170.3 cm high
    double slope = 120 + Math.tan(Math.toRadians(40)) * 60;
    answer = run("{\"action\":\"add_device\",\"type\":\"smoke_detector\",\"x\":60,\"y\":200}");
    HomePieceOfFurniture detector = last();
    assertTrue(answer, answer.contains("its top 170.3 cm above the floor, the ceiling of " + id(room) + " \"Bedroom 3\" under its slope."));
    assertEquals(slope, getTop(detector), 0.05);
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":60,\"y\":100}");
    HomePieceOfFurniture light = last();
    assertTrue(answer, answer.contains("the ceiling of " + id(room) + " \"Bedroom 3\" under its slope; it stays level, 3.2 cm under the ceiling at its middle"));
    assertTrue(String.valueOf(getTop(light)), getTop(light) < slope && getTop(light) > slope - 4);
    // Under its flat part
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":300,\"y\":300}");
    assertTrue(answer, answer.contains("its top 243.8 cm above the floor, the flat part of the ceiling of " + id(room) + " \"Bedroom 3\"."));
    assertEquals(243.8, getTop(last()), 0.05);
    // A thermostat on the west wall, where the ceiling is 120 cm high along the wall
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    answer = run("{\"action\":\"add_device\",\"type\":\"thermostat\",\"wall\":\"" + id(west) + "\",\"offset\":300,\"side\":\"right\"}");
    HomePieceOfFurniture thermostat = last();
    assertTrue(answer, answer.contains("lowered from the usual 150 cm to stay under the ceiling of the room in front of the wall " + id(west)));
    assertTrue(String.valueOf(getTop(thermostat)), getTop(thermostat) <= 120 + Math.tan(Math.toRadians(40)) * thermostat.getX() - 1.9);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // As they were placed before: at the height of the flat part, 73.5 cm above the slope, and at 150 cm on the wall
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(detector) + "\",\"height\":243.8},"
        + "{\"action\":\"modify_device\",\"id\":\"" + id(thermostat) + "\",\"height\":150},"
        + "{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertTrue(answer, answer.contains("- warning [device_above_ceiling] " + id(detector) + " \"Smoke detector\" is above its ceiling: its top is 243.8 cm "
        + "above the floor, and the ceiling of " + id(room) + " \"Bedroom 3\" under its slope is 170.3 cm high over its middle"));
    assertTrue(answer, answer.contains("- warning [device_above_wall] " + id(thermostat) + " \"Thermostat\" passes the ceiling of the room in front of the wall "
        + id(west)));

    // The devices auto_layout_systems puts on the ceiling are under it too
    run("{\"action\":\"delete\",\"ids\":[\"" + id(detector) + "\",\"" + id(light) + "\",\"" + id(last()) + "\"]}");
    for (HomePieceOfFurniture piece : new java.util.ArrayList<HomePieceOfFurniture>(this.home.getFurniture())) {
      if ("Ceiling light".equals(piece.getName())) {
        run("{\"action\":\"delete\",\"ids\":[\"" + id(piece) + "\"]}");
      }
    }
    answer = run("{\"action\":\"auto_layout_systems\",\"room\":\"Bedroom 3\"}");
    assertTrue(answer, answer.contains("Placed "));
    int ceilingDevices = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getLevel() == upper && ("Ceiling light".equals(piece.getName()) || "Smoke detector".equals(piece.getName()))) {
        ceilingDevices++;
        double ceiling = Math.min(243.8, 120 + Math.tan(Math.toRadians(40)) * piece.getX());
        assertTrue(piece.getName() + " " + getTop(piece) + " " + ceiling, getTop(piece) <= ceiling + 0.05);
      }
    }
    assertTrue(answer, ceilingDevices >= 2);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));
  }

  /**
   * A camera, 240 cm high as a rule, in a room whose ceiling is lowered to 220 cm goes under that
   * ceiling; in a room that keeps the ceiling of its level, nothing changes and nothing is told.
   */
  @Test
  public void testDevicesUnderALoweredCeilingAndInAPlainRoom() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, false);
    String answer = run("{\"action\":\"modify_room\",\"room\":\"Bedroom 4\",\"ceiling_height\":220}");
    assertTrue(answer, answer.contains("its ceiling is 220 cm above its floor"));
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall east = AssistantRunsUnderRoofTest.getWall(this.home, upper, 807.5, 0, 807.5, 600);
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    // The left side of the east wall, which goes from the north to the south, faces Bedroom 4
    answer = run("{\"action\":\"add_device\",\"type\":\"camera\",\"wall\":\"" + id(east) + "\",\"offset\":300,\"side\":\"right\"}");
    HomePieceOfFurniture camera = last();
    assertTrue(answer, answer.contains("lowered from the usual 240 cm to stay under the ceiling of the room in front of the wall " + id(east)
        + ", 220 cm high there"));
    assertEquals(218, getTop(camera), 0.05);
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":600,\"y\":300}");
    assertTrue(answer, answer.contains("its top 220 cm above the floor, the ceiling of "));
    assertEquals(220, getTop(last()), 0.05);

    // Bedroom 3 keeps the ceiling of its level, 274.3 cm high
    answer = run("{\"action\":\"add_device\",\"type\":\"camera\",\"wall\":\"" + id(west) + "\",\"offset\":300,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("its center 240 cm above the floor."));
    answer = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(west) + "\",\"offset\":100,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("its center 110 cm above the floor."));
    answer = run("{\"action\":\"add_device\",\"type\":\"fan\",\"x\":225,\"y\":300}");
    assertTrue(answer, answer.contains("its top 274.3 cm above the floor, the height of the level."));
    assertEquals(274.3, getTop(last()), 0.05);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // The ceiling lowered after the light was placed: the light is hidden above it
    answer = run("{\"action\":\"modify_room\",\"room\":\"Bedroom 3\",\"ceiling_height\":230},{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertTrue(answer, answer.contains("- warning [device_above_ceiling] " + id(last()) + " \"Ceiling fan\" is above its ceiling: its top is 274.3 cm above "
        + "the floor, and the ceiling of " + id(getRoom("Bedroom 3")) + " \"Bedroom 3\" is 230 cm high over its middle, so it is hidden in the ceiling"));
    assertTrue(answer, answer.contains("[device_above_wall] "));
  }
}

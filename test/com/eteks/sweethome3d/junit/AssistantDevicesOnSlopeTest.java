/*
 * AssistantDevicesOnSlopeTest.java 8 dec. 2026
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

import java.io.File;
import java.util.Arrays;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantDeviceMount;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * Tests the devices of a ceiling that slopes: a light, a register, a smoke detector or a speaker lies
 * on the slope, tilted to it with the pitch and the roll of its piece, its top in the plane of the
 * ceiling; a fan stays plumb and hangs from a mount on the slope by a rod long enough for its blades.
 * The tilt follows the device when it moves, goes under a level ceiling, and is kept by undo and by the
 * file of the home.
 */
public class AssistantDevicesOnSlopeTest {
  /** The slope the room of the second house gets with ceiling_slopes, from 200 cm along its west side. */
  private static final double SHALLOW_PITCH = 12;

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

  /**
   * Returns the height of the ceiling of the room with slopes of the second house: 200 cm along its west
   * side, rising by 12 degrees to its flat part at 243.8 cm.
   */
  private static double getShallowCeiling(double x, double y) {
    return Math.min(243.8, 200 + Math.tan(Math.toRadians(SHALLOW_PITCH)) * x);
  }

  /**
   * Checks that the top of a device lies on a ceiling: its four corners and its middle in the plane of the
   * ceiling, and its tilt the angle of the slope.
   */
  private static void assertOnCeiling(HomePieceOfFurniture piece, boolean knee, double pitch) {
    double [][] face = AssistantDeviceMount.getMountFace(piece);
    assertEquals(5, face.length);
    for (double [] point : face) {
      double ceiling = knee ? AssistantRunsUnderRoofTest.getKneeUnderside(point [0], point [1]) : getShallowCeiling(point [0], point [1]);
      assertEquals(piece.getName() + " " + Arrays.toString(point), ceiling, point [2], 0.15);
    }
    assertEquals(piece.getName(), pitch, AssistantDeviceMount.getTiltAngle(piece), 0.2);
    // The corners of its top are as far apart as it is wide and deep: it isn't sheared
    assertEquals(piece.getWidth(), Math.sqrt(Math.pow(face [1][0] - face [0][0], 2) + Math.pow(face [1][1] - face [0][1], 2)
        + Math.pow(face [1][2] - face [0][2], 2)), 0.05);
    assertEquals(piece.getDepth(), Math.sqrt(Math.pow(face [2][0] - face [0][0], 2) + Math.pow(face [2][1] - face [0][1], 2)
        + Math.pow(face [2][2] - face [0][2], 2)), 0.05);
  }

  /**
   * Under a ceiling that follows a roof of 40 degrees, the devices of the ceiling lie on the slope, on
   * the west side and on the east side, whatever their angle; their symbol keeps its place and its size.
   */
  @Test
  public void testDevicesLieOnASteepSlope() throws Exception {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    String [][] devices = {{"ceiling_light", "100", "150", "0"}, {"recessed_light", "100", "250", "0"}, {"smoke_detector", "100", "350", "0"},
        {"ceiling_register", "100", "450", "0"}, {"ceiling_return", "300", "150", "30"}, {"ceiling_speaker", "300", "260", "0"},
        {"exhaust_fan", "300", "350", "90"}, {"junction_box", "60", "520", "200"}};
    for (String [] device : devices) {
      String answer = run("{\"action\":\"add_device\",\"type\":\"" + device [0] + "\",\"x\":" + device [1] + ",\"y\":" + device [2]
          + ",\"angle\":" + device [3] + "}");
      HomePieceOfFurniture piece = last();
      assertTrue(answer, answer.contains("under the slope of the roof; it is tilted 40 degrees to the slope and lies on it"));
      assertTrue(answer, answer.contains("the middle of its top "));
      assertOnCeiling(piece, true, 40);
      assertEquals("40", piece.getProperty(AssistantDeviceMount.TILT_PROPERTY));
      // Where it was asked, with the footprint of its symbol
      assertEquals(Float.parseFloat(device [1]), piece.getX(), 0.001f);
      assertEquals(Float.parseFloat(device [2]), piece.getY(), 0.001f);
      assertEquals(piece.getWidth(), piece.getWidthInPlan(), 0.001f);
      assertEquals(piece.getDepth(), piece.getDepthInPlan(), 0.001f);
      assertEquals(Math.toRadians(Double.parseDouble(device [3])), piece.getAngle(), 0.001);
      // Under the ceiling: its lowest point is under the lowest corner of its top
      double lowest = Double.MAX_VALUE;
      for (double [] point : AssistantDeviceMount.getMountFace(piece)) {
        lowest = Math.min(lowest, point [2]);
      }
      assertTrue(piece.getName() + " " + piece.getElevation() + " " + lowest, piece.getElevation() <= lowest + 0.01);
    }
    String answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // A cable from a switch to the first light ends at the middle of its top, and shows nowhere
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    HomePieceOfFurniture light = this.home.getFurniture().get(this.home.getFurniture().size() - devices.length);
    assertEquals("Ceiling light", light.getName());
    answer = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(west) + "\",\"offset\":300,\"side\":\"right\"}");
    HomePieceOfFurniture lightSwitch = last();
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(lightSwitch) + "\",\"to\":\"" + id(light) + "\",\"system\":\"electrical.lighting\"}");
    assertFalse(answer, answer.contains("To look at"));
    double [][] points = HomeSystems.getRun(this.home, last()).points;
    double [] end = points [points.length - 1];
    double [] middle = AssistantDeviceMount.getMountFace(light) [4];
    assertEquals(middle [0], end [0], 0.11);
    assertEquals(middle [1], end [1], 0.11);
    assertEquals(middle [2], end [2], 0.11);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("run_"));
    assertFalse(answer, answer.contains("device_above"));

    // Kept by the file of the home
    File file = File.createTempFile("slope", ".sh3d");
    try {
      new HomeFileRecorder().writeHome(this.home, file.getPath());
      Home readHome = new HomeFileRecorder().readHome(file.getPath());
      int tilted = 0;
      for (HomePieceOfFurniture piece : readHome.getFurniture()) {
        if (piece.getProperty(AssistantDeviceMount.TILT_PROPERTY) != null) {
          tilted++;
          assertOnCeiling(piece, true, 40);
          assertEquals(piece.getWidth(), piece.getWidthInPlan(), 0.001f);
        }
      }
      assertEquals(devices.length, tilted);
    } finally {
      file.delete();
    }

    // The roof made flatter: the devices tilted to the old slope are told, with the command that puts them back
    HomePieceOfFurniture roof = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if ("Wing roof".equals(piece.getName())) {
        roof = piece;
      }
    }
    assertNotNull(roof);
    answer = run("{\"action\":\"modify_roof\",\"id\":\"" + id(roof) + "\",\"pitch\":20},{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertTrue(answer, answer.contains("[device_above_ceiling] " + id(light) + " \"Ceiling light\" passes its ceiling by "));
    assertTrue(answer, answer.contains("{\"action\":\"modify_device\",\"id\":\"" + id(light) + "\",\"x\":100,\"y\":150} puts it on its ceiling again"));
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(light) + "\",\"x\":100,\"y\":150}");
    assertTrue(answer, answer.contains("it is tilted 20 degrees to the slope and lies on it"));
    assertEquals(20, AssistantDeviceMount.getTiltAngle(light), 0.2);
  }

  /**
   * In a room with a slope of 12 degrees of its own (ceiling_slopes), a device lies on the slope, and is
   * level under the flat part; moved from one to the other, its tilt follows, and undo gives it back.
   */
  @Test
  public void testTiltFollowsADeviceThatMoves() {
    AssistantRunsUnderRoofTest.addHipRoofHouse(this.executor, this.home, false);
    String answer = run("{\"action\":\"modify_room\",\"room\":\"Bedroom 3\",\"ceiling_slopes\":[{\"side\":\"west\",\"from\":200,\"pitch\":"
        + SHALLOW_PITCH + "}],\"flat_ceiling_at\":243.8}");
    assertTrue(answer, answer.contains("under the slope that rises from 200 cm along the west side"));
    // Under the slope
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_register\",\"x\":80,\"y\":150,\"angle\":45}");
    HomePieceOfFurniture register = last();
    assertTrue(answer, answer.contains("under its slope; it is tilted 12 degrees to the slope and lies on it"));
    assertOnCeiling(register, false, SHALLOW_PITCH);
    // Under the flat part: level, as before
    answer = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":330,\"y\":300}");
    HomePieceOfFurniture light = last();
    assertTrue(answer, answer.contains("its top 243.8 cm above the floor, the flat part of the ceiling of "));
    assertFalse(answer, answer.contains("tilted"));
    assertEquals(0, light.getPitch(), 0);
    assertEquals(0, light.getRoll(), 0);
    assertEquals(243.8, light.getElevation() + light.getHeight(), 0.01);
    assertNull(light.getProperty(AssistantDeviceMount.TILT_PROPERTY));
    // In a room that keeps the ceiling of its level
    answer = run("{\"action\":\"add_device\",\"type\":\"smoke_detector\",\"x\":600,\"y\":300}");
    assertTrue(answer, answer.contains("its top 274.3 cm above the floor, the height of the level."));
    assertFalse(last().isHorizontallyRotated());

    // The light moved under the slope, then back under the flat part
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(light) + "\",\"x\":60,\"y\":300}");
    assertTrue(answer, answer.contains("the middle of its top "));
    assertTrue(answer, answer.contains("it is tilted 12 degrees to the slope and lies on it"));
    assertOnCeiling(light, false, SHALLOW_PITCH);
    assertEquals(60, light.getX(), 0.001f);
    float tiltedElevation = light.getElevation();
    float tiltedRoll = light.getRoll();
    float tiltedPitch = light.getPitch();
    assertTrue(light.isHorizontallyRotated());
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(light) + "\",\"x\":330,\"y\":300}");
    assertTrue(answer, answer.contains("its top 243.8 cm above the floor"));
    assertFalse(light.isHorizontallyRotated());
    assertEquals(243.8, light.getElevation() + light.getHeight(), 0.01);
    assertEquals(light.getHeight(), light.getHeightInPlan(), 0.001f);
    assertNull(light.getProperty(AssistantDeviceMount.TILT_PROPERTY));
    // Undo puts it back under the slope, tilted, and redo under the flat part
    this.homeController.undo();
    assertEquals(60, light.getX(), 0.001f);
    assertEquals(tiltedElevation, light.getElevation(), 0.001f);
    assertEquals(tiltedRoll, light.getRoll(), 0.0001f);
    assertEquals(tiltedPitch, light.getPitch(), 0.0001f);
    assertOnCeiling(light, false, SHALLOW_PITCH);
    assertEquals("12", light.getProperty(AssistantDeviceMount.TILT_PROPERTY));
    this.homeController.redo();
    assertFalse(light.isHorizontallyRotated());
    assertEquals(243.8, light.getElevation() + light.getHeight(), 0.01);
    this.homeController.undo();
    this.homeController.undo();
    assertEquals(330, light.getX(), 0.001f);
    assertFalse(light.isHorizontallyRotated());
    assertEquals(243.8, light.getElevation() + light.getHeight(), 0.01);

    // A height that is asked: level, at that height
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(register) + "\",\"height\":190}");
    assertFalse(register.isHorizontallyRotated());
    assertEquals(190, register.getElevation() + register.getHeight(), 0.01);
    // Over the line where the slope meets the flat part, 206 cm from the west side: level, under its lowest side
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(register) + "\",\"x\":206,\"y\":150}");
    assertTrue(answer, answer.contains("the ceiling isn't one slope over it, so it isn't tilted"));
    assertFalse(register.isHorizontallyRotated());
    assertTrue(register.getElevation() + register.getHeight() <= 243.81);

    // The devices auto_layout_systems puts in the room are on its ceiling too
    run("{\"action\":\"delete\",\"ids\":[\"" + id(light) + "\",\"" + id(register) + "\"]}");
    answer = run("{\"action\":\"auto_layout_systems\",\"room\":\"Bedroom 3\"}");
    assertTrue(answer, answer.contains("Placed "));
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    int count = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getLevel() == upper && piece.getX() < 450 && ("Ceiling light".equals(piece.getName()) || "Smoke detector".equals(piece.getName()))) {
        count++;
        for (double [] point : AssistantDeviceMount.getMountFace(piece)) {
          assertEquals(piece.getName(), getShallowCeiling(point [0], point [1]), point [2], 0.15);
        }
      }
    }
    assertTrue(answer, count >= 2);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));
  }

  /**
   * A fan stays plumb under a ceiling that slopes: its mount is on the slope, and it hangs by a rod long
   * enough for its blades to stay 25 cm under the ceiling at their closest. Under a level ceiling it
   * has the rod of 20 cm it had.
   */
  @Test
  public void testFanHangsPlumbOnARodUnderASlope() {
    AssistantRunsUnderRoofTest.addKneeWallHouse(this.executor, this.home);
    String answer = run("{\"action\":\"add_device\",\"type\":\"fan\",\"x\":290,\"y\":470}");
    HomePieceOfFurniture fan = last();
    // The ceiling over its middle, and over the tips of its blades of 61 cm, at the side of the knee wall
    double ceiling = AssistantRunsUnderRoofTest.getKneeUnderside(290, 470);
    double lowest = AssistantRunsUnderRoofTest.getKneeUnderside(351, 470);
    double rod = ceiling - (lowest - 25 - 6.2) - 12;
    assertTrue(answer, answer.contains("it hangs plumb on a rod of " + Math.round(rod * 10) / 10. + " cm from a mount on the slope, its blades "));
    assertTrue(answer, answer.contains("25 cm under the ceiling where it comes the closest to them"));
    assertFalse(fan.isHorizontallyRotated());
    assertEquals(rod, Double.parseDouble(fan.getProperty(AssistantDeviceMount.ROD_PROPERTY)), 0.06);
    // Its model: the motor of 12 cm, the rod, and the upper half of the ball of 12 cm it hangs from, in the ceiling
    assertEquals(12 + rod + 6, fan.getHeight(), 0.06);
    assertEquals(ceiling, fan.getElevation() + fan.getHeight() - 6, 0.06);
    // Its blades, 6.2 cm above its bottom, under the ceiling over their tips
    assertEquals(lowest - 25, fan.getElevation() + 6.2, 0.06);
    assertEquals(290, fan.getX(), 0.001f);
    assertEquals(122, fan.getWidth(), 0.01f);
    answer = run("{\"action\":\"check_systems\",\"severity\":\"warning\"}");
    assertFalse(answer, answer.contains("device_above"));

    // A cable ends at its mount
    Level upper = AssistantRunsUnderRoofTest.getLevel(this.home, "Level 1");
    Wall west = AssistantRunsUnderRoofTest.getWall(this.home, upper, -7.5, 0, -7.5, 600);
    run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(west) + "\",\"offset\":300,\"side\":\"right\"}");
    HomePieceOfFurniture fanSwitch = last();
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(fanSwitch) + "\",\"to\":\"" + id(fan) + "\",\"system\":\"electrical.lighting\"}");
    assertFalse(answer, answer.contains("To look at"));
    double [][] points = HomeSystems.getRun(this.home, last()).points;
    assertEquals(ceiling, points [points.length - 1][2], 0.11);

    // Moved under the ridge, where the ceiling is lower at both sides: a longer or a shorter rod, still plumb
    float height = fan.getHeight();
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(fan) + "\",\"x\":200,\"y\":300}");
    assertTrue(answer, answer.contains("it hangs plumb on a rod of "));
    double ridge = AssistantRunsUnderRoofTest.getKneeUnderside(200, 300);
    assertEquals(ridge, fan.getElevation() + fan.getHeight() - 6, 0.06);
    assertEquals(AssistantRunsUnderRoofTest.getKneeUnderside(139, 300) - 25, fan.getElevation() + 6.2, 0.06);
    this.homeController.undo();
    assertEquals(290, fan.getX(), 0.001f);
    assertEquals(height, fan.getHeight(), 0.001f);
    assertEquals(ceiling, fan.getElevation() + fan.getHeight() - 6, 0.06);

    // On the ground level, under a level ceiling: the fan it was, 32 cm high with its rod of 20 cm
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(fan) + "\",\"x\":200,\"y\":300,\"level\":\"" + this.home.getLevels().get(0).getName() + "\"}");
    assertFalse(answer, answer.contains("rod"));
    assertNull(fan.getProperty(AssistantDeviceMount.ROD_PROPERTY));
    assertEquals(32, fan.getHeight(), 0.01f);
    assertEquals(this.home.getLevels().get(0).getHeight(), fan.getElevation() + fan.getHeight(), 0.01);
  }
}

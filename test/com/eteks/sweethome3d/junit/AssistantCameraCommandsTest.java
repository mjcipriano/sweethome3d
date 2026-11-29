/*
 * AssistantCameraCommandsTest.java 28 nov. 2026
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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeViewpoints;

/**
 * Tests the commands that aim the camera of the 3D view: a point to look at with its height,
 * angles, the field of view, the level heights are measured from, and stored points of view.
 * @author Sweet Home 3D contributors
 */
public class AssistantCameraCommandsTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private AssistantCommandExecutor executor;
  private Level                    ground;
  private Level                    upstairs;

  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    // A family room open over two stories beside a hallway with a room over it
    this.home = new Home(250);
    this.ground = new Level("Level 0", 91.44f, 12, 274);
    this.upstairs = new Level("Level 1", 377.83f, 12, 244);
    this.home.addLevel(this.ground);
    this.home.addLevel(this.upstairs);
    addRoom("Family room", new float [][] {{900, 900}, {1700, 900}, {1700, 1500}, {900, 1500}}, this.ground);
    addRoom("Hallway", new float [][] {{0, 900}, {900, 900}, {900, 1500}, {0, 1500}}, this.ground);
    addRoom("Upstairs hallway", new float [][] {{0, 900}, {900, 900}, {900, 1500}, {0, 1500}}, this.upstairs);
    UserPreferences preferences = new DefaultUserPreferences();
    HomeController homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    homeController.getView();
    // The controller of the 3D view moves the visitor up or down with the selected level, as in the application
    homeController.getHomeController3D();
    assertTrue(this.home.getEnvironment().isObserverCameraElevationAdjusted());
    this.executor = new AssistantCommandExecutor(this.home, preferences, homeController);
    this.home.setSelectedLevel(this.upstairs);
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

  private void addRoom(String name, float [][] points, Level level) {
    Room room = new Room(points);
    room.setName(name);
    this.home.addRoom(room);
    room.setLevel(level);
  }

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private static double degrees(float angle) {
    double degrees = Math.toDegrees(angle) % 360;
    return degrees < 0 ? degrees + 360 : degrees;
  }

  /**
   * The camera of a picture becomes the one of the user, with the selected level differing
   * from the level of the room where the camera stands.
   */
  @Test
  public void testLookAtPointWithHeight() {
    Camera visitor = this.home.getObserverCamera();
    visitor.setPitch((float)Math.toRadians(55));
    visitor.setFieldOfView((float)Math.toRadians(85));
    String answer = run("{\"action\":\"set_camera\",\"mode\":\"visitor\",\"x\":1100,\"y\":1370,\"height\":165,"
        + "\"look_at_x\":1540,\"look_at_y\":1050,\"look_at_height\":150,\"fov\":80}");
    // The same camera as the one a picture computes on Level 0
    HomeViewpoints.Pose pose = HomeViewpoints.lookAt(1100, 1370, 91.44f + 165, 1540, 1050, 91.44f + 150,
        (float)Math.toRadians(80), false);
    assertSame(visitor, this.home.getCamera());
    assertEquals(1100f, visitor.getX(), 0.01f);
    assertEquals(1370f, visitor.getY(), 0.01f);
    assertEquals(256.44f, visitor.getZ(), 0.01f);
    assertEquals(pose.getYaw(), visitor.getYaw(), 1E-4f);
    assertEquals(pose.getPitch(), visitor.getPitch(), 1E-4f);
    assertEquals(234, degrees(visitor.getYaw()), 0.5);
    assertEquals(1.6, Math.toDegrees(visitor.getPitch()), 0.1);
    assertEquals(80, Math.toDegrees(visitor.getFieldOfView()), 0.01);
    // The level wasn't selected, and the answer tells what the heights were measured from and where the camera is
    assertSame(this.upstairs, this.home.getSelectedLevel());
    assertTrue(answer, answer.contains("from the floor of level \"Level 0\""));
    assertTrue(answer, answer.contains("x 1100, y 1370, height 256 cm, yaw 234 degrees, pitch 2 degrees"));
    assertTrue(answer, answer.contains("field of view 80 degrees"));
    assertTrue(answer, answer.contains("165 cm above the floor of level \"Level 0\""));
    assertFalse(answer, answer.contains("Ignored"));

    // Where the selected level has a room, heights are measured from it
    run("{\"action\":\"set_camera\",\"x\":400,\"y\":1200,\"height\":165}");
    assertEquals(377.83f + 165, visitor.getZ(), 0.01f);
    // A level given wins, and is selected when asked
    answer = run("{\"action\":\"set_camera\",\"x\":400,\"y\":1200,\"height\":165,\"level\":\"Level 0\",\"select_level\":true}");
    assertEquals(256.44f, visitor.getZ(), 0.01f);
    assertSame(this.ground, this.home.getSelectedLevel());
    assertTrue(answer, answer.contains("Selected level \"Level 0\""));
    assertTrue(run("{\"action\":\"set_camera\",\"x\":400,\"y\":1200,\"height\":165,\"level\":\"Attic\"}").contains("no level \"Attic\""));
    assertEquals(256.44f, visitor.getZ(), 0.01f);

    // The camera of a picture given as it is to get_3d_image
    this.home.setSelectedLevel(this.upstairs);
    visitor.setPitch(1);
    run("{\"action\":\"set_camera\",\"camera\":{\"x\":1100,\"y\":1370,\"height\":165,"
        + "\"look_at_x\":1540,\"look_at_y\":1050,\"look_at_height\":150},\"fov\":80}");
    assertEquals(256.44f, visitor.getZ(), 0.01f);
    assertEquals(pose.getPitch(), visitor.getPitch(), 1E-4f);
  }

  @Test
  public void testAnglesAndUnknownKeys() {
    Camera visitor = this.home.getObserverCamera();
    String answer = run("{\"action\":\"set_camera\",\"x\":1100,\"y\":1370,\"z\":256,\"yaw\":234,\"pitch\":2,\"fov\":80}");
    assertEquals(1100f, visitor.getX(), 0.001f);
    assertEquals(1370f, visitor.getY(), 0.001f);
    assertEquals(256f, visitor.getZ(), 0.001f);
    assertEquals(234, degrees(visitor.getYaw()), 0.001);
    assertEquals(2, Math.toDegrees(visitor.getPitch()), 0.001);
    assertEquals(80, Math.toDegrees(visitor.getFieldOfView()), 0.001);
    assertFalse(answer, answer.contains("Ignored"));

    // What isn't given is kept, and said when a point to look at leaves the pitch as it was
    answer = run("{\"action\":\"set_camera\",\"look_at_x\":1100,\"look_at_y\":2000}");
    assertEquals(0, degrees(visitor.getYaw()), 0.001);
    assertEquals(2, Math.toDegrees(visitor.getPitch()), 0.001);
    assertEquals(256f, visitor.getZ(), 0.001f);
    assertTrue(answer, answer.contains("The pitch was kept"));

    // An unknown key is reported, and values out of range change nothing
    answer = run("{\"action\":\"set_camera\",\"x\":1000,\"y\":1300,\"look_at_z\":150,\"zoom\":2}");
    assertEquals(1000f, visitor.getX(), 0.001f);
    assertTrue(answer, answer.contains("Ignored [look_at_z, zoom]"));
    assertTrue(run("{\"action\":\"set_camera\",\"x\":500,\"pitch\":120}").contains("\"pitch\" goes from -90 to 90"));
    assertTrue(run("{\"action\":\"set_camera\",\"x\":500,\"fov\":5}").contains("\"fov\" goes from 20 to 120"));
    assertTrue(run("{\"action\":\"set_camera\",\"x\":500,\"look_at_x\":5}").contains("needs \"look_at_x\" and \"look_at_y\""));
    assertEquals(1000f, visitor.getX(), 0.001f);

    // The aerial view has its own camera
    Camera aerialCamera = this.home.getTopCamera();
    answer = run("{\"action\":\"set_camera\",\"mode\":\"aerial\",\"x\":800,\"y\":2500,\"z\":1200,\"yaw\":180,\"pitch\":40}");
    assertSame(aerialCamera, this.home.getCamera());
    assertEquals(1200f, aerialCamera.getZ(), 0.001f);
    assertEquals(1000f, visitor.getX(), 0.001f);
    assertTrue(answer, answer.contains("aerial view at x 800, y 2500"));
  }

  @Test
  public void testSelectLevel() {
    String answer = run("{\"action\":\"select_level\",\"level\":\"Level 0\"}");
    assertSame(answer, this.ground, this.home.getSelectedLevel());
    run("{\"action\":\"select_level\",\"name\":\"Level 1\"}");
    assertSame(this.upstairs, this.home.getSelectedLevel());
    answer = run("{\"action\":\"select_level\",\"lvl\":\"Level 0\"}");
    assertSame(this.upstairs, this.home.getSelectedLevel());
    assertTrue(answer, answer.contains("it needs \"name\" (or \"level\")"));
    assertTrue(answer, answer.contains("[lvl] isn't a key"));
    assertTrue(answer, answer.contains("\"Level 0\""));
    answer = run("{\"action\":\"select_level\",\"level\":\"Cellar\"}");
    assertTrue(answer, answer.contains("no level \"Cellar\". Levels: "));
  }

  /**
   * A point of view comes back as it was stored, whichever level is selected.
   */
  @Test
  public void testStoredPointOfViewComesBack() {
    Camera visitor = this.home.getObserverCamera();
    run("{\"action\":\"store_point_of_view\",\"name\":\"Fireplace wall\",\"camera\":{\"x\":1100,\"y\":1370,\"height\":165,"
        + "\"look_at_x\":1540,\"look_at_y\":1050,\"look_at_height\":150},\"fov\":80}");
    assertEquals(1, this.home.getStoredCameras().size());
    Camera stored = this.home.getStoredCameras().get(0);
    assertEquals(256.44f, stored.getZ(), 0.01f);
    assertEquals(1.6, Math.toDegrees(stored.getPitch()), 0.1);
    assertEquals(80, Math.toDegrees(stored.getFieldOfView()), 0.01);
    // Storing it didn't move the camera of the user
    assertFalse(Math.abs(visitor.getX() - 1100) < 1);

    run("{\"action\":\"set_camera\",\"mode\":\"aerial\",\"x\":0,\"y\":3000,\"z\":900}");
    this.home.setSelectedLevel(this.ground);
    String answer = run("{\"action\":\"set_camera\",\"point_of_view\":\"fireplace wall\"}");
    assertSame(visitor, this.home.getCamera());
    assertEquals(1100f, visitor.getX(), 0.05f);
    assertEquals(1370f, visitor.getY(), 0.05f);
    assertEquals(stored.getZ(), visitor.getZ(), 0.05f);
    assertEquals(Math.toDegrees(stored.getYaw()), Math.toDegrees(visitor.getYaw()), 0.05);
    assertEquals(Math.toDegrees(stored.getPitch()), Math.toDegrees(visitor.getPitch()), 0.05);
    assertEquals(80, Math.toDegrees(visitor.getFieldOfView()), 0.05);
    assertTrue(answer, answer.contains("x 1100, y 1370, height 256 cm, yaw 234 degrees, pitch 2 degrees"));
    assertFalse(answer, answer.contains("adjusted"));
    // With another level selected, where the visitor was moved up with the level, the view comes back as stored too
    this.home.setSelectedLevel(this.upstairs);
    assertFalse(Math.abs(visitor.getZ() - stored.getZ()) < 1);
    answer = run("{\"action\":\"set_camera\",\"point_of_view\":\"fireplace wall\"}");
    assertEquals(1100f, visitor.getX(), 0.05f);
    assertEquals(1370f, visitor.getY(), 0.05f);
    assertEquals(256.44f, visitor.getZ(), 0.05f);
    assertFalse(answer, answer.contains("adjusted"));
    assertTrue(run("{\"action\":\"set_camera\",\"point_of_view\":\"Attic\"}").contains("Stored: \"Fireplace wall\""));
  }
}

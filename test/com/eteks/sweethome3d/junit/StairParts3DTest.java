/*
 * StairParts3DTest.java 6 dec. 2026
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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.AssistantModelInspector;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests in pictures drawn by the OpenGL renderer, as <code>get_3d_image</code> draws them, that a hidden
 * material of a staircase isn't drawn nor identified, and that the railing and the runner built on a
 * quarter turn staircase are. It needs a graphics card, so it runs with the Java 3D suite. With the
 * environment variable <code>STAIRS_SCREENSHOTS</code> set to a folder, the pictures are written there.
 */
public class StairParts3DTest {
  private static final int WIDTH = 1100;
  private static final int HEIGHT = 800;

  private Home                     home;
  private UserPreferences          preferences;
  private AssistantCommandExecutor executor;

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private static void save(BufferedImage image, String name) throws Exception {
    String folder = System.getenv("STAIRS_SCREENSHOTS");
    if (folder != null && folder.length() > 0 && image != null) {
      ImageIO.write(image, "png", new File(folder, name));
    }
  }

  /**
   * Returns the picture of the home from its camera, and counts in <code>materials</code> the pixels
   * of a grid where each of the given materials is identified.
   */
  private BufferedImage draw(String [] names, int [] counts) {
    List<int []> pixels = new ArrayList<int []>();
    for (int y = 10; y < HEIGHT; y += 10) {
      for (int x = 10; x < WIDTH; x += 10) {
        pixels.add(new int [] {x, y});
      }
    }
    List<HomeComponent3D.DrawnItem> items = new ArrayList<HomeComponent3D.DrawnItem>();
    BufferedImage image = HomeComponent3D.createOpenGLImage(this.home, this.preferences, WIDTH, HEIGHT, true, true, pixels, items);
    assertNotNull("The OpenGL renderer draws pictures", image);
    assertEquals(pixels.size(), items.size());
    for (HomeComponent3D.DrawnItem item : items) {
      for (int i = 0; i < names.length; i++) {
        if (names [i].equals(item.getMaterialName())) {
          counts [i]++;
        }
      }
    }
    return image;
  }

  @Test
  public void testStairsInPictures() throws Exception {
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.home = new Home(250);
    HomeController homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, homeController);
    this.executor.setModelInspector(new AssistantModelInspector());
    // A foyer two stories high: the stairs climb along a closet, turn at a landing and reach the floor of a hall
    String summary = run("{\"action\":\"add_level\",\"name\":\"Ground\",\"elevation\":0,\"height\":274.4},"
        + "{\"action\":\"add_level\",\"name\":\"Upstairs\",\"elevation\":286.4,\"height\":250},"
        + "{\"action\":\"select_level\",\"name\":\"Ground\"},"
        + "{\"action\":\"add_wall\",\"x1\":0,\"y1\":0,\"x2\":1000,\"y2\":0,\"thickness\":12,\"height\":286.4},"
        + "{\"action\":\"add_wall\",\"x1\":1000,\"y1\":0,\"x2\":1000,\"y2\":800,\"thickness\":12,\"height\":286.4},"
        + "{\"action\":\"add_wall\",\"x1\":1000,\"y1\":800,\"x2\":0,\"y2\":800,\"thickness\":12,\"height\":286.4},"
        + "{\"action\":\"add_wall\",\"x1\":0,\"y1\":800,\"x2\":0,\"y2\":0,\"thickness\":12,\"height\":286.4},"
        + "{\"action\":\"add_wall\",\"x1\":456,\"y1\":610,\"x2\":456,\"y2\":428,\"thickness\":10,\"height\":286.4},"
        + "{\"action\":\"add_wall\",\"x1\":456,\"y1\":428,\"x2\":1000,\"y2\":428,\"thickness\":10,\"height\":286.4},"
        + "{\"action\":\"add_wall\",\"x1\":456,\"y1\":610,\"x2\":1000,\"y2\":610,\"thickness\":10,\"height\":286.4},"
        + "{\"action\":\"add_room\",\"name\":\"Foyer\",\"points\":[[0,0],[1000,0],[1000,800],[0,800]],\"floor_color\":\"#B98E5E\","
        + "\"ceiling_visible\":false},"
        + "{\"action\":\"select_level\",\"name\":\"Upstairs\"},"
        + "{\"action\":\"add_wall\",\"x1\":0,\"y1\":0,\"x2\":1000,\"y2\":0,\"thickness\":12,\"height\":250},"
        + "{\"action\":\"add_wall\",\"x1\":1000,\"y1\":0,\"x2\":1000,\"y2\":800,\"thickness\":12,\"height\":250},"
        + "{\"action\":\"add_wall\",\"x1\":1000,\"y1\":800,\"x2\":0,\"y2\":800,\"thickness\":12,\"height\":250},"
        + "{\"action\":\"add_wall\",\"x1\":0,\"y1\":800,\"x2\":0,\"y2\":0,\"thickness\":12,\"height\":250},"
        + "{\"action\":\"add_room\",\"name\":\"Hall\",\"points\":[[653.2,0],[1000,0],[1000,800],[653.2,800]],\"floor_color\":\"#B98E5E\"},"
        + "{\"action\":\"add_room\",\"name\":\"Over the closet\",\"points\":[[456,428],[653.2,428],[653.2,800],[456,800]],"
        + "\"floor_color\":\"#B98E5E\"},"
        + "{\"action\":\"select_level\",\"name\":\"Ground\"}");
    assertTrue(summary, !summary.contains("Couldn't") && !summary.contains("Ignored"));
    // The walls joined, and the ones of the closet lowered under the floor they carry
    run("{\"action\":\"fix_home\"}");
    // 7 treads toward the back, a landing, 8 treads to the right: 16 risers of 17.9 cm for 286.4 cm
    float riser = 286.4f / 16;
    HomePieceOfFurniture stairs = AssistantStairCommandsTest.addStaircase(this.home, this.preferences,
        AssistantStairCommandsTest.createStaircaseModel(true, 7, 8, riser), 8, 400, 600, this.home.getLevels().get(0));
    HomeItemIds.ensureIds(this.home);
    String stairsId = HomeItemIds.getId(stairs);
    String [] materials = {"HandrailSupport_left", "Handrail_left", "Balusters", "Handrail", "Newels", "Runner", "Tread"};

    // From the foyer, under the stairs
    System.out.println(run("{\"action\":\"set_camera\",\"mode\":\"visitor\",\"x\":120,\"y\":730,\"z\":175,\"look_at_x\":420,\"look_at_y\":440,\"look_at_height\":150,"
        + "\"fov\":68,\"level\":\"Ground\"}"));
    int [] before = new int [materials.length];
    save(draw(materials, before), "stairs-0-model-from-below.png");
    assertTrue("The rods of the model are drawn and identified: " + before [0], before [0] > 5);
    assertTrue("The handrail of the model is drawn and identified: " + before [1], before [1] > 5);

    // The rods hidden alone
    summary = run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"HandrailSupport_left\",\"visible\":false}");
    assertTrue(summary, summary.contains("Hid the material of"));
    int [] hidden = new int [materials.length];
    save(draw(materials, hidden), "stairs-1-rods-hidden.png");
    assertEquals("Hidden rods aren't identified", 0, hidden [0]);
    assertTrue("The handrail still is: " + hidden [1], hidden [1] > 5);

    // White square balusters, a thick dark handrail and dark newels, and a cream runner between dark red edges
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":{\"style\":\"square\","
        + "\"color\":\"#F4F2EC\",\"rail_color\":\"#3B2416\",\"post_color\":\"#3B2416\",\"newel\":\"turned\"}},"
        + "{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"width\":84,\"color\":\"#E3D9C6\",\"finish\":\"fabric\","
        + "\"edge_color\":\"#6B2A1E\"},"
        + "{\"action\":\"select_level\",\"name\":\"Upstairs\"},"
        + "{\"action\":\"add_railing\",\"points\":[[657,316],[657,6]],\"style\":\"square\",\"color\":\"#F4F2EC\","
        + "\"rail_color\":\"#3B2416\",\"post_color\":\"#3B2416\"},"
        + "{\"action\":\"add_railing\",\"points\":[[461,434],[461,794]],\"style\":\"square\",\"color\":\"#F4F2EC\","
        + "\"rail_color\":\"#3B2416\",\"post_color\":\"#3B2416\"},"
        + "{\"action\":\"select_level\",\"name\":\"Ground\"}");
    assertTrue(summary, summary.contains("Built the railing") && summary.contains("Laid the runner"));
    System.out.println(summary);
    int [] built = new int [materials.length];
    save(draw(materials, built), "stairs-2-railing-runner-from-below.png");
    assertEquals("The rods of the model aren't identified", 0, built [0]);
    assertEquals("The handrail of the model isn't identified", 0, built [1]);
    assertTrue("The balusters are drawn: " + built [2], built [2] > 5);
    assertTrue("The handrail is drawn: " + built [3], built [3] > 5);
    assertTrue("The newels are drawn: " + built [4], built [4] > 5);
    assertTrue("The runner is drawn: " + built [5], built [5] > 20);
    assertTrue("The edges of the treads show: " + built [6], built [6] > 3);

    // What is built on the stairs is a part of the building for the checks of the home
    String report = run("{\"action\":\"check_home\"}");
    System.out.println(report);
    assertTrue(report, !report.contains("Stair railing") && !report.contains("Stair runner") && !report.contains("stairs_top_mismatch"));
    // Closer, along the first flight
    System.out.println(run("{\"action\":\"set_camera\",\"mode\":\"visitor\",\"x\":300,\"y\":745,\"z\":150,\"look_at_x\":405,\"look_at_y\":470,\"look_at_height\":95,"
        + "\"fov\":60,\"level\":\"Ground\"}"));
    save(draw(materials, new int [materials.length]), "stairs-3-first-flight.png");
    // From the hall upstairs, looking down the second flight: the top tread is flush with the floor
    System.out.println(run("{\"action\":\"set_camera\",\"mode\":\"visitor\",\"x\":835,\"y\":300,\"z\":446,\"look_at_x\":560,\"look_at_y\":372,\"look_at_height\":-60,"
        + "\"fov\":68,\"level\":\"Upstairs\"}"));
    int [] upstairs = new int [materials.length];
    save(draw(materials, upstairs), "stairs-4-from-upstairs.png");
    assertTrue("The runner shows from upstairs: " + upstairs [5], upstairs [5] > 20);
    // From above the foyer
    System.out.println(run("{\"action\":\"set_camera\",\"mode\":\"visitor\",\"x\":60,\"y\":160,\"z\":520,\"look_at_x\":470,\"look_at_y\":430,\"look_at_height\":-150,"
        + "\"fov\":63,\"level\":\"Upstairs\"}"));
    save(draw(materials, new int [materials.length]), "stairs-5-from-above.png");

    // A second staircase seen in a mirror and turned a quarter, with turned balusters on both sides
    HomePieceOfFurniture mirrored = AssistantStairCommandsTest.addStaircase(this.home, this.preferences,
        AssistantStairCommandsTest.createStaircaseModel(true, 7, 8, riser), 8, 0, 0, this.home.getLevels().get(0));
    mirrored.setModelMirrored(true);
    mirrored.setAngle((float)Math.PI / 2);
    mirrored.setX(175);
    mirrored.setY(165);
    HomeItemIds.ensureIds(this.home);
    String mirroredId = HomeItemIds.getId(mirrored);
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + mirroredId + "\"],\"railing\":{\"style\":\"turned_balusters\","
        + "\"side\":\"both\",\"rail_color\":\"#3B2416\",\"top_rail\":\"round\"}},"
        + "{\"action\":\"set_stair_runner\",\"id\":\"" + mirroredId + "\",\"width\":70,\"color\":\"#7C8FA6\"}");
    assertTrue(summary, summary.contains("Built the railing") && summary.contains("both sides") && summary.contains("Laid the runner"));
    System.out.println(run("{\"action\":\"set_camera\",\"mode\":\"visitor\",\"x\":420,\"y\":60,\"z\":560,\"look_at_x\":190,\"look_at_y\":200,"
        + "\"look_at_height\":-200,\"fov\":63,\"level\":\"Upstairs\"}"));
    int [] second = new int [materials.length];
    save(draw(materials, second), "stairs-6-mirrored-turned.png");
    assertTrue("The runner of the mirrored stairs is drawn: " + second [5], second [5] > 20);
  }
}

/*
 * DoorLites3DViewTest.java
 *
 * Sweet Home 3D, Copyright (c) 2024 Space Mushrooms <info@sweethome3d.com>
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

import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.AssistantModelInspector;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeController3D;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the pictures of the 3D view of a door with a lite and sidelights and of a window with a
 * round top built by <code>add_door_or_window</code>: the lite lets see through the leaf, and it
 * turns with the leaf when the door opens. It needs the real Java 3D view, so it runs with the
 * Java 3D suite. With the environment variable <code>DOOR_LITES_SCREENSHOTS</code> set to a
 * folder, the pictures are written there.
 */
public class DoorLites3DViewTest {
  private static final int WIDTH = 1000;
  private static final int HEIGHT = 750;

  private Home                     home;
  private AssistantCommandExecutor executor;

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  @Test
  public void testDoorWithLiteAndArchTopWindowIn3DView() throws Exception {
    final UserPreferences preferences = new DefaultUserPreferences();
    String previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    try {
      this.home = new Home(250);
      HomeController homeController = new HomeController(this.home, preferences, new SwingViewFactory());
      homeController.getView();
      this.executor = new AssistantCommandExecutor(this.home, preferences, homeController);
      this.executor.setModelInspector(new AssistantModelInspector());
    } finally {
      if (previousNo3D == null) {
        System.clearProperty("com.eteks.sweethome3d.no3D");
      } else {
        System.setProperty("com.eteks.sweethome3d.no3D", previousNo3D);
      }
    }
    final String [] answer = new String [1];
    SwingUtilities.invokeAndWait(new Runnable() {
        public void run() {
          answer [0] = DoorLites3DViewTest.this.run(
              "{\"action\":\"add_rectangular_room\",\"name\":\"Foyer\",\"x\":0,\"y\":0,\"width\":520,\"depth\":400,\"thickness\":14,\"height\":260},"
              + "{\"action\":\"add_door_or_window\",\"x\":170,\"y\":-7,\"panels\":\"six\",\"color\":\"#FFFFFF\","
              + "\"lite\":{\"shape\":\"oval\",\"glass\":\"leaded\"},\"sidelights\":{\"width\":32,\"glass\":\"beveled\"},"
              + "\"display_name\":\"Front door\"},"
              + "{\"action\":\"add_door_or_window\",\"type\":\"arch_top\",\"x\":400,\"y\":-7,\"width\":91,\"height\":183,"
              + "\"grille\":\"3x3\",\"arch_grille\":\"radial\",\"display_name\":\"Arch window\"}");
        }
      });
    for (com.eteks.sweethome3d.model.Wall wall : this.home.getWalls()) {
      // Walls that white woodwork shows on
      wall.setLeftSideColor(0xC9B79C);
      wall.setRightSideColor(0xC9B79C);
    }
    assertTrue(answer [0], answer [0].contains("an oval lite of leaded glass"));
    assertTrue(answer [0], answer [0].contains("two fixed sidelights of beveled glass"));
    assertTrue(answer [0], answer [0].contains("half a circle of 45.5 cm of radius"));
    HomePieceOfFurniture door = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if ("Front door".equals(piece.getName())) {
        door = piece;
      }
    }
    final String doorId = HomeItemIds.getId(door);

    final HomeComponent3D [] componentHolder = new HomeComponent3D [1];
    SwingUtilities.invokeAndWait(new Runnable() {
        public void run() {
          HomeComponent3D component = new HomeComponent3D(home, preferences, (HomeController3D)null);
          component.startOffscreenImagesCreation();
          componentHolder [0] = component;
        }
      });
    final HomeComponent3D component = componentHolder [0];
    try {
      // From outside, the door closed
      BufferedImage closedOutside = getImage(component, 170, -330, 135, 0, 0.02f, 50);
      save(closedOutside, "door-closed-outside.png");
      BufferedImage closedInside = getImage(component, 170, 300, 135, (float)Math.PI, 0.02f, 50);
      save(closedInside, "door-closed-inside.png");
      save(getImage(component, 170, -150, 150, 0, 0, 40), "door-lite-close-up.png");
      save(getImage(component, 400, -330, 135, 0, -0.03f, 50), "window-outside.png");
      save(getImage(component, 400, 330, 122, (float)Math.PI, 0, 60), "window-inside.png");
      save(getImage(component, 285, -520, 150, 0, 0.02f, 55), "front-outside.png");
      // The leaf half open: its lite turns with it
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            answer [0] = DoorLites3DViewTest.this.run("{\"action\":\"open_door\",\"ids\":[\"" + doorId + "\"],\"angle\":45}");
          }
        });
      flushEventQueue();
      BufferedImage openOutside = getImage(component, 170, -330, 135, 0, 0.02f, 50);
      save(openOutside, "door-half-open-outside.png");
      save(getImage(component, 170, 300, 135, (float)Math.PI, 0.02f, 50), "door-half-open-inside.png");
      save(getImage(component, 40, 260, 150, (float)(Math.PI + 0.45), 0.02f, 55), "door-half-open-inside-side.png");
      assertTrue(answer [0], !answer [0].contains("Couldn't") && !answer [0].contains("no leaf"));
      assertTrue("The pictures of the closed and of the open door differ", countDifferences(closedOutside, openOutside) > 2000);

      // The other tops, grilles, lites and glasses
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            answer [0] = DoorLites3DViewTest.this.run(
                "{\"action\":\"add_door_or_window\",\"type\":\"double_hung\",\"x\":90,\"y\":407,\"width\":90,\"height\":150,"
                + "\"elevation\":60,\"grille\":\"colonial\"},"
                + "{\"action\":\"add_door_or_window\",\"type\":\"fixed\",\"top\":\"gothic\",\"x\":215,\"y\":407,\"width\":80,"
                + "\"height\":180,\"grille\":\"2x3\",\"arch_grille\":\"radial\"},"
                + "{\"action\":\"add_door_or_window\",\"type\":\"double_hung\",\"top\":\"segment\",\"x\":335,\"y\":407,\"width\":100,"
                + "\"height\":160,\"elevation\":50,\"grille\":\"prairie\"},"
                + "{\"action\":\"add_door_or_window\",\"type\":\"double_hung\",\"top\":\"half_round\",\"x\":450,\"y\":407,\"width\":80,"
                + "\"height\":170,\"grille\":\"2x2\"},"
                + "{\"action\":\"add_door_or_window\",\"x\":-7,\"y\":90,\"angle\":270,\"panels\":\"four\","
                + "\"lite\":{\"shape\":\"arch\",\"glass\":\"frosted\"}},"
                + "{\"action\":\"add_door_or_window\",\"x\":-7,\"y\":200,\"angle\":270,\"panels\":\"flush\",\"color\":\"#7A3B2E\","
                + "\"lite\":{\"shape\":\"half_round\",\"glass\":\"beveled\"}},"
                + "{\"action\":\"add_door_or_window\",\"x\":-7,\"y\":310,\"angle\":270,\"panels\":\"shaker\",\"hardware\":\"lever\","
                + "\"lite\":{\"shape\":\"rect\",\"width\":50,\"height\":90,\"glass\":\"clear\"}}");
          }
        });
      flushEventQueue();
      assertTrue(answer [0], !answer [0].contains("Ignored") && !answer [0].contains("kept the model"));
      save(getImage(component, 270, 60, 140, 0, 0, 62), "variants-windows-inside.png");
      save(getImage(component, 270, 800, 140, (float)Math.PI, 0, 50), "variants-windows-outside.png");
      save(getImage(component, 400, 200, 130, (float)Math.PI / 2, 0, 55), "variants-doors-inside.png");
      save(getImage(component, -420, 200, 130, -(float)Math.PI / 2, 0, 55), "variants-doors-outside.png");
    } finally {
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            component.endOffscreenImagesCreation();
          }
        });
    }
  }

  private BufferedImage getImage(final HomeComponent3D component, final float x, final float y, final float z,
                                 final float yaw, final float pitch, final float fieldOfView) throws Exception {
    SwingUtilities.invokeAndWait(new Runnable() {
        public void run() {
          Camera camera = home.getObserverCamera();
          camera.setX(x);
          camera.setY(y);
          camera.setZ(z);
          camera.setYaw(yaw);
          camera.setPitch(pitch);
          camera.setFieldOfView((float)Math.toRadians(fieldOfView));
          home.setCamera(camera);
        }
      });
    flushEventQueue();
    // The first picture after a change may show the scene before it
    component.getOffScreenImage(WIDTH, HEIGHT);
    flushEventQueue();
    return component.getOffScreenImage(WIDTH, HEIGHT);
  }

  private static int countDifferences(BufferedImage image1, BufferedImage image2) {
    int count = 0;
    for (int y = 0; y < image1.getHeight(); y++) {
      for (int x = 0; x < image1.getWidth(); x++) {
        int rgb1 = image1.getRGB(x, y);
        int rgb2 = image2.getRGB(x, y);
        if (Math.abs(((rgb1 >> 16) & 0xFF) - ((rgb2 >> 16) & 0xFF)) + Math.abs(((rgb1 >> 8) & 0xFF) - ((rgb2 >> 8) & 0xFF))
            + Math.abs((rgb1 & 0xFF) - (rgb2 & 0xFF)) > 40) {
          count++;
        }
      }
    }
    return count;
  }

  private static void save(BufferedImage image, String name) throws Exception {
    String folder = System.getenv("DOOR_LITES_SCREENSHOTS");
    if (folder != null && folder.length() > 0) {
      ImageIO.write(image, "png", new File(folder, name));
    }
  }

  /** Runs the deferred updates of the scene queued on the AWT event thread. */
  private static void flushEventQueue() throws Exception {
    for (int i = 0; i < 4; i++) {
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
          }
        });
    }
  }
}

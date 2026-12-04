/*
 * WallFraming3DViewTest.java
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
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.viewcontroller.HomeController3D;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * Tests that the 3D view of the home on screen shows the framing of the walls behind walls seen
 * through when the studs are shown, and takes it away with the option. It needs the real Java 3D
 * view, so it runs with the Java 3D suite. With the environment variable
 * <code>STUDS_SCREENSHOTS</code> set to a folder, the pictures are written there.
 */
public class WallFraming3DViewTest {
  private static final int WIDTH = 900;
  private static final int HEIGHT = 600;

  @Test
  public void testLiveViewShowsFramingBehindXrayWalls() throws Exception {
    final UserPreferences preferences = new DefaultUserPreferences();
    final Home home = new Home();
    Wall [] walls = {new Wall(0, 0, 500, 0, 12, 250), new Wall(500, 0, 500, 400, 12, 250),
                     new Wall(500, 400, 0, 400, 12, 250), new Wall(0, 400, 0, 0, 12, 250)};
    for (int i = 0; i < walls.length; i++) {
      home.addWall(walls [i]);
      walls [i].setWallAtEnd(walls [(i + 1) % walls.length]);
      walls [i].setWallAtStart(walls [(i + walls.length - 1) % walls.length]);
    }
    // The first wall as built, with studs measured apart and a block
    HomeWallStuds.Layout layout = new HomeWallStuds.Layout();
    layout.setAsBuilt(true);
    layout.setAdded(Arrays.asList(Double.valueOf(100.0)));
    layout.setBlocking(Arrays.asList(new double [] {205.1, 245.74, 120}));
    HomeWallStuds.setLayout(walls [0], layout);
    Camera camera = home.getTopCamera();
    camera.setX(250);
    camera.setY(-650);
    camera.setZ(420);
    camera.setYaw(0);
    camera.setPitch((float)Math.toRadians(22));
    home.setCamera(camera);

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
      BufferedImage plain = component.getOffScreenImage(WIDTH, HEIGHT);
      assertEquals("No framing in the plain view", 0, countWood(plain));
      // The studs shown, behind opaque walls: still nothing
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            home.setProperty(HomeWallStuds.SHOWN_PROPERTY, "true");
          }
        });
      flushEventQueue();
      // The walls seen through: the framing shows
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            home.getEnvironment().setWallsAlpha(0.75f);
          }
        });
      flushEventQueue();
      BufferedImage framed = component.getOffScreenImage(WIDTH, HEIGHT);
      save(framed, "view3d-framing.png");
      int wood = countWood(framed);
      assertTrue("The framing is drawn behind the walls seen through: " + wood, wood > 1500);
      assertEquals("The home has no piece for the framing", 0, home.getFurniture().size());

      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            home.setProperty(HomeWallStuds.SHOWN_PROPERTY, null);
          }
        });
      flushEventQueue();
      BufferedImage unframed = component.getOffScreenImage(WIDTH, HEIGHT);
      save(unframed, "view3d-xray-without-framing.png");
      assertTrue("The framing leaves with the option: " + countWood(unframed), countWood(unframed) < wood / 20);
    } finally {
      SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
            component.endOffscreenImagesCreation();
          }
        });
    }
  }

  private static void save(BufferedImage image, String name) throws Exception {
    String folder = System.getenv("STUDS_SCREENSHOTS");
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

  /**
   * Returns the count of pixels in the colors of wood: more red than green, more green than blue.
   */
  private static int countWood(BufferedImage image) {
    int count = 0;
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        int rgb = image.getRGB(x, y);
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        if (red > 110 && red - green > 18 && green - blue > 25) {
          count++;
        }
      }
    }
    return count;
  }
}

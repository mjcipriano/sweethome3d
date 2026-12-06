/*
 * LocatedScreenshot3DViewTest.java 6 Dec 2026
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

import java.awt.Component;
import java.awt.Cursor;
import java.awt.EventQueue;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.swing.HomePane;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeScreenshots;

/**
 * Tests "Screenshot here" of the real OpenGL 3D view: it tells at once that the picture is being taken,
 * returns without drawing it, and the picture is drawn by the view on screen. This test needs OpenGL:
 * it isn't run where it's missing (see GL_TEST_EXCLUDES in Makefile).
 */
public class LocatedScreenshot3DViewTest {
  private static final String [] PROPERTIES = {"com.eteks.sweethome3d.j3d.renderer", "com.eteks.sweethome3d.screenshotClipboard",
      "com.eteks.sweethome3d.screenshotNote", "com.eteks.sweethome3d.screenshotTwice", "com.eteks.sweethome3d.screenshotPointOfView",
      "com.eteks.sweethome3d.screenshotStrip", "com.eteks.sweethome3d.screenshotMinimap"};
  private static final String [] VALUES = {"opengl", "false", "false", "false", "false", "true", "false"};

  private String []            previousValues = new String [PROPERTIES.length];
  private File                 folder;
  private Throwable            failure;
  private Home                 home;
  private HomeController       homeController;
  private HomePane             homePane;
  private JComponent           view3D;
  private JFrame               frame;
  private HomePieceOfFurniture table;
  private boolean              canvasCreated;
  private long                 callDuration;

  @Before
  public void setUp() throws Exception {
    for (int i = 0; i < PROPERTIES.length; i++) {
      this.previousValues [i] = System.getProperty(PROPERTIES [i]);
      System.setProperty(PROPERTIES [i], VALUES [i]);
    }
    this.folder = File.createTempFile("located-screenshot", "");
    this.folder.delete();
    assertTrue(this.folder.mkdir());
  }

  @After
  public void tearDown() {
    for (int i = 0; i < PROPERTIES.length; i++) {
      if (this.previousValues [i] == null) {
        System.clearProperty(PROPERTIES [i]);
      } else {
        System.setProperty(PROPERTIES [i], this.previousValues [i]);
      }
    }
    delete(this.folder);
  }

  private static void delete(File file) {
    File [] files = file.listFiles();
    if (files != null) {
      for (File child : files) {
        delete(child);
      }
    }
    file.delete();
  }

  private void runInEventDispatchThread(final java.util.concurrent.Callable<Void> task) throws Throwable {
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            task.call();
          } catch (Throwable ex) {
            failure = ex;
          }
        }
      });
    if (this.failure != null) {
      throw this.failure;
    }
  }

  @Test
  public void testScreenshotHereTellsAtOnceAndUsesTheViewOnScreen() throws Throwable {
    final Field component3DField = HomeComponent3D.class.getDeclaredField("component3D");
    component3DField.setAccessible(true);
    final Field sceneField = HomeComponent3D.class.getDeclaredField("openGLSceneRoot");
    sceneField.setAccessible(true);
    final Field inProgressField = HomePane.class.getDeclaredField("locatedScreenshotsInProgress");
    inProgressField.setAccessible(true);
    final Method takeLocatedScreenshot = HomePane.class.getDeclaredMethod("takeLocatedScreenshot", Point.class);
    takeLocatedScreenshot.setAccessible(true);
    try {
      runInEventDispatchThread(new java.util.concurrent.Callable<Void>() {
          public Void call() throws Exception {
            home = new Home(250);
            home.setName(new File(folder, "house.sh3d").getPath());
            home.addWall(new Wall(0, 0, 500, 0, 10, 250));
            home.addWall(new Wall(500, 0, 500, 400, 10, 250));
            UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
            table = new HomePieceOfFurniture(preferences.getFurnitureCatalog().getCategories().get(0).getFurniture().get(0));
            table.setX(250);
            table.setY(200);
            home.addPieceOfFurniture(table);
            homeController = new HomeController(home, preferences, new SwingViewFactory());
            homePane = (HomePane)homeController.getView();
            view3D = (JComponent)homeController.getHomeController3D().getView();
            frame = new JFrame("Located screenshot");
            frame.add(homePane);
            frame.setSize(900, 700);
            frame.setVisible(true);
            return null;
          }
        });
      // The canvas of the view and its scene, once it shows
      for (int i = 0; i < 150 && !this.canvasCreated; i++) {
        Thread.sleep(100);
        runInEventDispatchThread(new java.util.concurrent.Callable<Void>() {
            public Void call() throws Exception {
              canvasCreated = component3DField.get(view3D) != null && sceneField.get(view3D) != null;
              return null;
            }
          });
      }
      assertTrue("The OpenGL 3D view shows", this.canvasCreated);
      assertTrue(((HomeComponent3D)this.view3D).isOpenGLViewImageAvailable());
      Thread.sleep(1500);

      runInEventDispatchThread(new java.util.concurrent.Callable<Void>() {
          public Void call() throws Exception {
            home.setSelectedItems(Arrays.asList(new Selectable [] {table}));
            assertFalse(view3D.isCursorSet());
            long start = System.nanoTime();
            takeLocatedScreenshot.invoke(homePane, new Point(view3D.getWidth() / 2, view3D.getHeight() / 2));
            callDuration = (System.nanoTime() - start) / 1000000;
            // Told at once, and nothing is drawn in this thread
            assertTrue(view3D.isCursorSet());
            assertEquals(Cursor.WAIT_CURSOR, view3D.getCursor().getType());
            assertEquals(1, inProgressField.getInt(homePane));
            assertEquals("No picture yet", 0, HomeScreenshots.list(home).size());
            // With a note at the bottom of the view
            String note = null;
            for (java.awt.Window window : frame.getOwnedWindows()) {
              if (window instanceof javax.swing.JWindow && window.isVisible()) {
                Component content = ((javax.swing.JWindow)window).getContentPane().getComponent(0);
                note = ((javax.swing.JLabel)content).getText();
              }
            }
            assertEquals("Taking the screenshot...", note);
            return null;
          }
        });
      assertTrue("The menu item returned in " + this.callDuration + " ms", this.callDuration < 1000);

      File screenshots = HomeScreenshots.getFolder(this.home);
      File [] pictures = null;
      for (int i = 0; i < 600 && (pictures == null || pictures.length == 0); i++) {
        Thread.sleep(100);
        pictures = screenshots.listFiles(new java.io.FilenameFilter() {
            public boolean accept(File dir, String name) {
              return name.endsWith(".png");
            }
          });
      }
      assertNotNull("A picture was saved", pictures);
      assertEquals(1, pictures.length);
      final File picture = pictures [0];
      runInEventDispatchThread(new java.util.concurrent.Callable<Void>() {
          public Void call() throws Exception {
            // Once saved, the view is as before
            assertFalse(view3D.isCursorSet());
            assertEquals(0, inProgressField.getInt(homePane));
            assertEquals(Arrays.asList(new Selectable [] {table}), home.getSelectedItems());
            return null;
          }
        });
      BufferedImage image = ImageIO.read(picture);
      // At the size of the view, with the strip that tells where it was taken
      assertEquals(Math.max(160, this.view3D.getWidth()), image.getWidth());
      assertTrue(image.getHeight() > this.view3D.getHeight());
      Map<String, Object> description = HomeScreenshots.read(picture);
      String renderer = String.valueOf(description.get("renderer"));
      assertTrue(renderer, renderer.startsWith("Drawn by the OpenGL renderer of the 3D view"));
      assertNotNull("What was clicked is told", description.get("clicked"));
    } finally {
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            if (frame != null) {
              frame.dispose();
            }
          }
        });
    }
  }
}

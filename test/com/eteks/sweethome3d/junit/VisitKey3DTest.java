/*
 * VisitKey3DTest.java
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.EventQueue;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.File;

import org.junit.Test;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.CatalogLight;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.LightSource;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.VisitInteraction;
import com.eteks.sweethome3d.viewcontroller.HomeController;

/**
 * Tests the key of the virtual visit through the key listener of the 3D view itself, which reads E
 * before the keys bound to actions: E uses what the visitor looks at, and moves the camera otherwise.
 * Not run with the tests that avoid the 3D view.
 */
public class VisitKey3DTest {
  private Throwable failure;

  @Test
  public void testKeyOfThe3DViewUsesWhatTheVisitorLooksAt() throws Throwable {
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            pressKeys();
          } catch (Throwable ex) {
            failure = ex;
          }
        }
      });
    if (this.failure != null) {
      throw this.failure;
    }
  }

  private void pressKeys() throws Exception {
    Home home = new Home(250);
    UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    HomeController homeController = new HomeController(home, preferences, new SwingViewFactory());
    Content content = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    HomeLight lamp = new HomeLight(new CatalogLight(null, "Lamp", null, content, content, 30f, 30f, 150f, 0f, true,
        new LightSource [0], null, null, false, null, null));
    lamp.setX(50);
    lamp.setY(100);
    home.addPieceOfFurniture(lamp);
    Camera camera = home.getObserverCamera();
    camera.setX(50);
    camera.setY(250);
    camera.setZ(100);
    camera.setYaw((float)Math.PI);
    camera.setPitch(0);
    home.setCamera(camera);
    HomeComponent3D view = new HomeComponent3D(home, preferences, homeController.getHomeController3D());
    VisitInteraction interaction = new VisitInteraction(home, preferences, homeController, view) {
        @Override
        protected boolean isVisitShown() {
          return true;
        }

        @Override
        protected void save(String preference, boolean value) {
        }
      };
    try {
      java.lang.reflect.Method update = VisitInteraction.class.getDeclaredMethod("update");
      update.setAccessible(true);
      update.invoke(interaction);
      assertNotNull(interaction.getTarget());
      assertTrue(lamp.getPower() > 0);
      KeyEvent press = new KeyEvent(view, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_E, 'e');
      for (KeyListener listener : view.getKeyListeners()) {
        listener.keyPressed(press);
      }
      assertTrue("E was used by the visit", press.isConsumed());
      assertEquals(0, lamp.getPower(), 0.001f);
      // The key kept down is one use
      KeyEvent repeat = new KeyEvent(view, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_E, 'e');
      for (KeyListener listener : view.getKeyListeners()) {
        listener.keyPressed(repeat);
      }
      assertEquals(0, lamp.getPower(), 0.001f);

      // Looking at nothing, the visit leaves E to the 3D view
      camera.setYaw(0);
      update.invoke(interaction);
      assertNull(interaction.getTarget());
      java.lang.reflect.Method keyPressed = VisitInteraction.class.getDeclaredMethod("keyPressed", boolean.class);
      keyPressed.setAccessible(true);
      java.lang.reflect.Field keyDown = VisitInteraction.class.getDeclaredField("keyDown");
      keyDown.setAccessible(true);
      keyDown.set(interaction, Boolean.FALSE);
      assertFalse((Boolean)keyPressed.invoke(interaction, Boolean.FALSE));
    } finally {
      interaction.dispose();
    }
  }
}

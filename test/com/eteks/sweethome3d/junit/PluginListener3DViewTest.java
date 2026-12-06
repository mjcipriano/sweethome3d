/*
 * PluginListener3DViewTest.java 6 Dec 2026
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

import java.awt.Component;
import java.awt.EventQueue;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.lang.reflect.Field;

import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.PluginFailures;
import com.eteks.sweethome3d.viewcontroller.HomeController;

/**
 * Tests the mouse listeners a plug-in adds to the real 3D view, as Pan3dView does. This test needs
 * the canvas of the 3D view: it isn't run where OpenGL is missing (see GL_TEST_EXCLUDES in Makefile).
 */
public class PluginListener3DViewTest {
  private static final String RENDERER_PROPERTY = "com.eteks.sweethome3d.j3d.renderer";

  private Throwable          failure;
  private Home               home;
  private HomeComponent3D    view;
  private javax.swing.JFrame frame;
  private Component          component3D;

  @Test
  public void testFailingPluginListenersOfThe3DView() throws Throwable {
    final Field component3DField = HomeComponent3D.class.getDeclaredField("component3D");
    component3DField.setAccessible(true);
    // In the OpenGL view, where plug-ins written for the Java 3D canvas fail
    String previousRenderer = System.getProperty(RENDERER_PROPERTY);
    System.setProperty(RENDERER_PROPERTY, "opengl");
    try {
      testListeners(component3DField);
    } finally {
      if (previousRenderer == null) {
        System.clearProperty(RENDERER_PROPERTY);
      } else {
        System.setProperty(RENDERER_PROPERTY, previousRenderer);
      }
    }
  }

  private void testListeners(final Field component3DField) throws Throwable {
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            showView();
          } catch (Throwable ex) {
            failure = ex;
          }
        }
      });
    // With more than one screen, the canvas is created once the view shows
    for (int i = 0; i < 100 && this.failure == null && this.component3D == null; i++) {
      Thread.sleep(100);
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            try {
              component3D = (Component)component3DField.get(view);
            } catch (Throwable ex) {
              failure = ex;
            }
          }
        });
    }
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            if (failure == null) {
              sendMouseEvents();
            }
          } catch (Throwable ex) {
            failure = ex;
          } finally {
            if (frame != null) {
              frame.dispose();
            }
          }
        }
      });
    if (this.failure != null) {
      throw this.failure;
    }
  }

  private void showView() throws Exception {
    PluginFailures.clear();
    this.home = new Home(250);
    this.home.addWall(new Wall(0, 0, 500, 0, 10, 250));
    this.home.addWall(new Wall(500, 0, 500, 400, 10, 250));
    UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    HomeController homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.view = new HomeComponent3D(this.home, preferences, homeController.getHomeController3D());
    this.view.setPreferredSize(new java.awt.Dimension(400, 300));
    this.frame = new javax.swing.JFrame("Plug-in listeners");
    this.frame.add(this.view);
    this.frame.pack();
    this.frame.setVisible(true);
  }

  private void sendMouseEvents() throws Exception {
    assertNotNull("The canvas of the 3D view", this.component3D);

    // A plug-in adds its listeners to the view, and one to the canvas it found in it
    Object pluginListener = PluginListenerGuardTest.loadAsPlugin(PluginListenerGuardTest.FailingListener.class);
    Object workingListener = PluginListenerGuardTest.loadAsPlugin(PluginListenerGuardTest.WorkingListener.class);
    view.addMouseListener((MouseListener)pluginListener);
    view.addMouseMotionListener((MouseMotionListener)pluginListener);
    view.addMouseListener((MouseListener)workingListener);
    view.addMouseMotionListener((MouseMotionListener)workingListener);
    component3D.addMouseWheelListener((MouseWheelListener)pluginListener);
    try {
      float yaw = home.getCamera().getYaw();
      // A drag of the mouse turns the camera of the home with the listeners of the program
      long time = System.currentTimeMillis();
      MouseEvent press = new MouseEvent(component3D, MouseEvent.MOUSE_PRESSED, time, MouseEvent.BUTTON1_DOWN_MASK, 100, 100, 1, false, MouseEvent.BUTTON1);
      for (MouseListener listener : component3D.getMouseListeners()) {
        listener.mousePressed(press);
      }
      for (int i = 1; i <= 20; i++) {
        MouseEvent drag = new MouseEvent(component3D, MouseEvent.MOUSE_DRAGGED, time + i, MouseEvent.BUTTON1_DOWN_MASK, 100 + i * 5, 100, 0, false, MouseEvent.NOBUTTON);
        for (MouseMotionListener listener : component3D.getMouseMotionListeners()) {
          listener.mouseDragged(drag);
        }
      }
      MouseEvent release = new MouseEvent(component3D, MouseEvent.MOUSE_RELEASED, time + 30, 0, 200, 100, 1, false, MouseEvent.BUTTON1);
      for (MouseListener listener : component3D.getMouseListeners()) {
        listener.mouseReleased(release);
      }
      assertEquals("Called once, at the press of the mouse", 1, ((PluginListenerGuardTest.Counter)pluginListener).getCalls());
      assertEquals("The other plug-in got the press, the moves and the release", 22, ((PluginListenerGuardTest.Counter)workingListener).getCalls());
      assertTrue("The listeners of the program turned the camera", Math.abs(home.getCamera().getYaw() - yaw) > 0.01f);
      assertEquals(1, PluginFailures.getFailures().size());
      assertTrue(PluginFailures.getFailures().get(0), PluginFailures.getFailures().get(0).contains("Plug-in PluginListenerGuardTest fails with the "));

      // The wheel listener the plug-in added to the canvas isn't called either, where the view guards its canvas
      assertTrue(component3D.getClass().getName(), component3D.getClass().getName().contains("OpenGLView3D"));
      assertTrue(PluginFailures.getFailures().get(0), PluginFailures.getFailures().get(0).contains("fails with the OpenGL 3D view"));
      {
        MouseWheelEvent wheel = new MouseWheelEvent(component3D, MouseEvent.MOUSE_WHEEL, time + 40, 0, 100, 100, 0, false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1);
        for (MouseWheelListener listener : component3D.getMouseWheelListeners()) {
          listener.mouseWheelMoved(wheel);
        }
        assertEquals(1, ((PluginListenerGuardTest.Counter)pluginListener).getCalls());
      }
    } finally {
      view.removeMouseListener((MouseListener)pluginListener);
      view.removeMouseMotionListener((MouseMotionListener)pluginListener);
      component3D.removeMouseWheelListener((MouseWheelListener)pluginListener);
      PluginFailures.clear();
    }
  }
}

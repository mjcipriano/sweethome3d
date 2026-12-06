/*
 * PluginListenerGuardTest.java 6 Dec 2026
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
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.swing.PluginListenerGuard;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.PluginFailures;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeMCPHandler;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests that the mouse listeners of a plug-in which throw exceptions are called once, logged in one line,
 * listed for the user, and that the listeners of this program are never silenced.
 */
public class PluginListenerGuardTest {
  /**
   * What the listeners of this test count, read from the class loader of the test.
   */
  public interface Counter {
    int getCalls();
  }

  /**
   * A listener that fails as the one of a plug-in written for the Java 3D canvas does.
   */
  public static class FailingListener implements MouseListener, MouseMotionListener, MouseWheelListener, Counter {
    private int calls;

    public int getCalls() {
      return this.calls;
    }

    private void fail() {
      this.calls++;
      throw new ClassCastException("class com.eteks.sweethome3d.swing.OpenGLView3D$1 cannot be cast to class javax.media.j3d.Canvas3D");
    }

    public void mousePressed(MouseEvent ev) {
      fail();
    }

    public void mouseReleased(MouseEvent ev) {
      fail();
    }

    public void mouseClicked(MouseEvent ev) {
      fail();
    }

    public void mouseEntered(MouseEvent ev) {
      fail();
    }

    public void mouseExited(MouseEvent ev) {
      fail();
    }

    public void mouseDragged(MouseEvent ev) {
      this.calls++;
      throw new NullPointerException("Cannot read field \"tCanvas3D\" because \"parm\" is null");
    }

    public void mouseMoved(MouseEvent ev) {
      fail();
    }

    public void mouseWheelMoved(MouseWheelEvent ev) {
      fail();
    }
  }

  /**
   * A listener that works.
   */
  public static class WorkingListener implements MouseListener, MouseMotionListener, Counter {
    private int calls;

    public int getCalls() {
      return this.calls;
    }

    public void mousePressed(MouseEvent ev) {
      this.calls++;
    }

    public void mouseReleased(MouseEvent ev) {
      this.calls++;
    }

    public void mouseClicked(MouseEvent ev) {
      this.calls++;
    }

    public void mouseEntered(MouseEvent ev) {
      this.calls++;
    }

    public void mouseExited(MouseEvent ev) {
      this.calls++;
    }

    public void mouseDragged(MouseEvent ev) {
      this.calls++;
    }

    public void mouseMoved(MouseEvent ev) {
      this.calls++;
    }
  }

  private PrintStream           previousErr;
  private ByteArrayOutputStream err;
  private JPanel                source;

  @Before
  public void setUp() {
    PluginFailures.clear();
    this.previousErr = System.err;
    this.err = new ByteArrayOutputStream();
    System.setErr(new PrintStream(this.err, true));
    this.source = new JPanel();
  }

  @After
  public void tearDown() {
    System.setErr(this.previousErr);
    PluginFailures.clear();
  }

  /**
   * Returns an instance of the given class loaded as the classes of a plug-in are:
   * by a class loader of its own, child of the one of this program.
   */
  static Object loadAsPlugin(final Class<?> listenerClass) throws Exception {
    final String name = listenerClass.getName();
    ClassLoader pluginLoader = new ClassLoader(listenerClass.getClassLoader()) {
        @Override
        protected Class<?> loadClass(String className, boolean resolve) throws ClassNotFoundException {
          if (!className.equals(name)) {
            return super.loadClass(className, resolve);
          }
          Class<?> loadedClass = findLoadedClass(className);
          if (loadedClass == null) {
            try {
              InputStream in = getParent().getResourceAsStream(name.replace('.', '/') + ".class");
              ByteArrayOutputStream out = new ByteArrayOutputStream();
              byte [] buffer = new byte [4096];
              for (int size; (size = in.read(buffer)) != -1; ) {
                out.write(buffer, 0, size);
              }
              in.close();
              loadedClass = defineClass(className, out.toByteArray(), 0, out.size());
            } catch (java.io.IOException ex) {
              throw new ClassNotFoundException(className, ex);
            }
          }
          return loadedClass;
        }
      };
    return pluginLoader.loadClass(name).getDeclaredConstructor().newInstance();
  }

  private MouseEvent event(int id) {
    return new MouseEvent(this.source, id, System.currentTimeMillis(), 0, 10, 10, 1, false, MouseEvent.BUTTON1);
  }

  private MouseWheelEvent wheelEvent() {
    return new MouseWheelEvent(this.source, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0, 10, 10, 0, false,
        MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, 1);
  }

  private List<String> getLoggedLines() {
    String text = new String(this.err.toByteArray()).trim();
    return text.length() == 0 ? java.util.Collections.<String>emptyList() : java.util.Arrays.asList(text.split("\\r?\\n"));
  }

  @Test
  public void testPluginClassesAreToldFromTheOnesOfTheProgram() throws Exception {
    Object pluginListener = loadAsPlugin(FailingListener.class);
    assertNotSame(FailingListener.class, pluginListener.getClass());
    assertTrue(PluginFailures.isPluginObject(pluginListener));
    assertFalse(PluginFailures.isPluginObject(new FailingListener()));
    // The classes of Java and of Swing aren't plug-ins either
    assertFalse(PluginFailures.isPluginObject(javax.swing.ToolTipManager.sharedInstance()));
    assertFalse(PluginFailures.isPluginObject("text"));
    assertFalse(PluginFailures.isPluginObject(null));
  }

  @Test
  public void testFailingPluginListenerIsCalledOnceAndListed() throws Exception {
    Object pluginListener = loadAsPlugin(FailingListener.class);
    Object workingPluginListener = loadAsPlugin(WorkingListener.class);
    // The press of the mouse fails as in the OpenGL view, then each of its moves would
    PluginListenerGuard.dispatch((MouseListener)pluginListener, event(MouseEvent.MOUSE_PRESSED), PluginListenerGuard.OPENGL_VIEW);
    assertEquals(1, ((Counter)pluginListener).getCalls());
    for (int i = 0; i < 50; i++) {
      PluginListenerGuard.dispatch((MouseMotionListener)pluginListener, event(MouseEvent.MOUSE_DRAGGED), PluginListenerGuard.OPENGL_VIEW);
      PluginListenerGuard.dispatch((MouseListener)workingPluginListener, event(MouseEvent.MOUSE_PRESSED), PluginListenerGuard.OPENGL_VIEW);
    }
    PluginListenerGuard.dispatch((MouseListener)pluginListener, event(MouseEvent.MOUSE_RELEASED), PluginListenerGuard.OPENGL_VIEW);
    PluginListenerGuard.dispatch((MouseWheelListener)pluginListener, wheelEvent(), PluginListenerGuard.OPENGL_VIEW);
    assertEquals("The listener that failed isn't called again", 1, ((Counter)pluginListener).getCalls());
    assertEquals("The listener of a plug-in that works is still called", 50, ((Counter)workingPluginListener).getCalls());
    assertTrue(PluginFailures.isDisabled(pluginListener));
    assertFalse(PluginFailures.isDisabled(workingPluginListener));

    // One line in the log, without stack trace
    List<String> lines = getLoggedLines();
    assertEquals(lines.toString(), 1, lines.size());
    assertTrue(lines.get(0), lines.get(0).startsWith("Plug-in PluginListenerGuardTest fails with the OpenGL 3D view: its mouse listener "
        + FailingListener.class.getName() + " is disabled (java.lang.ClassCastException"));
    assertTrue(lines.get(0), lines.get(0).contains("cannot be cast to class javax.media.j3d.Canvas3D"));

    // Listed for the user
    List<String> failures = PluginFailures.getFailures();
    assertEquals(1, failures.size());
    assertEquals(lines.get(0), failures.get(0));
    assertTrue(PluginFailures.describe(), PluginFailures.describe().contains("- Plug-in PluginListenerGuardTest fails"));
  }

  @Test
  public void testListenersOfTheProgramAreNeverSilenced() {
    FailingListener listener = new FailingListener();
    for (int i = 1; i <= 3; i++) {
      try {
        PluginListenerGuard.dispatch((MouseListener)listener, event(MouseEvent.MOUSE_PRESSED), PluginListenerGuard.OPENGL_VIEW);
        fail("The exception of a listener of the program must show");
      } catch (ClassCastException ex) {
        // Called at each press and each drag
        assertEquals(i * 2 - 1, listener.getCalls());
      }
      try {
        PluginListenerGuard.dispatch((MouseMotionListener)listener, event(MouseEvent.MOUSE_DRAGGED), PluginListenerGuard.OPENGL_VIEW);
        fail("The exception of a listener of the program must show");
      } catch (NullPointerException ex) {
        // Thrown as before
      }
    }
    try {
      PluginListenerGuard.dispatch((MouseWheelListener)listener, wheelEvent(), PluginListenerGuard.OPENGL_VIEW);
      fail("The exception of a listener of the program must show");
    } catch (ClassCastException ex) {
      // Thrown as before
    }
    assertFalse(PluginFailures.isDisabled(listener));
    assertTrue(PluginFailures.getFailures().isEmpty());
    assertNull(PluginFailures.describe());
    assertTrue(getLoggedLines().isEmpty());
  }

  /**
   * The listeners a plug-in adds to the canvas of the OpenGL view itself are wrapped, the other ones aren't.
   */
  @Test
  public void testGuardedListenersOfAComponent() throws Exception {
    Object pluginListener = loadAsPlugin(FailingListener.class);
    WorkingListener ownListener = new WorkingListener();
    assertSame(ownListener, PluginListenerGuard.guard((MouseListener)ownListener, PluginListenerGuard.OPENGL_VIEW));
    assertSame(ownListener, PluginListenerGuard.guard((MouseMotionListener)ownListener, PluginListenerGuard.OPENGL_VIEW));
    MouseListener guard = PluginListenerGuard.guard((MouseListener)pluginListener, PluginListenerGuard.OPENGL_VIEW);
    MouseMotionListener motionGuard = PluginListenerGuard.guard((MouseMotionListener)pluginListener, PluginListenerGuard.OPENGL_VIEW);
    MouseWheelListener wheelGuard = PluginListenerGuard.guard((MouseWheelListener)pluginListener, PluginListenerGuard.OPENGL_VIEW);
    assertNotSame(pluginListener, guard);
    assertTrue(PluginListenerGuard.isGuardOf(guard, pluginListener));
    assertFalse(PluginListenerGuard.isGuardOf(guard, ownListener));
    assertFalse(PluginListenerGuard.isGuardOf(ownListener, ownListener));

    // The plug-in first, as its listeners may come before the ones of the program
    this.source.addMouseListener(guard);
    this.source.addMouseMotionListener(motionGuard);
    this.source.addMouseWheelListener(wheelGuard);
    this.source.addMouseListener(ownListener);
    this.source.addMouseMotionListener(ownListener);
    for (int i = 0; i < 10; i++) {
      // Thrown exceptions would stop the dispatch and the test
      this.source.dispatchEvent(event(MouseEvent.MOUSE_PRESSED));
      this.source.dispatchEvent(event(MouseEvent.MOUSE_DRAGGED));
      this.source.dispatchEvent(event(MouseEvent.MOUSE_RELEASED));
      this.source.dispatchEvent(wheelEvent());
    }
    assertEquals(1, ((Counter)pluginListener).getCalls());
    assertEquals("The listeners of the program got every event", 30, ownListener.getCalls());
    assertEquals(1, getLoggedLines().size());
    assertEquals(1, PluginFailures.getFailures().size());
  }

  /**
   * The answer of list_homes, which app_status of the supervisor gives back, lists the plug-ins that failed.
   */
  @Test
  @SuppressWarnings("unchecked")
  public void testFailuresAreInTheStatusOfTheServer() throws Exception {
    String previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    try {
      Home home = new Home(250);
      DefaultUserPreferences preferences = new DefaultUserPreferences();
      HomeController homeController = new HomeController(home, preferences, new SwingViewFactory());
      HomeMCPHandler handler = new HomeMCPHandler(home, preferences, homeController, "test");
      String request = "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/call\",\"params\":{\"name\":\"list_homes\",\"arguments\":{}}}";
      String answer = ((Map<String, Object>)((List<Object>)((Map<String, Object>)((Map<String, Object>)JSONParser.parse(
          handler.handle(request))).get("result")).get("content")).get(0)).get("text").toString();
      assertFalse(answer, answer.contains("Plug-in"));

      PluginListenerGuard.dispatch((MouseListener)loadAsPlugin(FailingListener.class), event(MouseEvent.MOUSE_PRESSED),
          PluginListenerGuard.OPENGL_VIEW);
      answer = ((Map<String, Object>)((List<Object>)((Map<String, Object>)((Map<String, Object>)JSONParser.parse(
          handler.handle(request))).get("result")).get("content")).get(0)).get("text").toString();
      assertTrue(answer, answer.contains("Homes open in Sweet Home 3D:"));
      assertTrue(answer, answer.contains("Plug-ins that failed and are partly disabled until Sweet Home 3D starts again"));
      assertTrue(answer, answer.contains("- Plug-in PluginListenerGuardTest fails with the OpenGL 3D view: its mouse listener "
          + FailingListener.class.getName() + " is disabled (java.lang.ClassCastException"));
    } finally {
      if (previousNo3D == null) {
        System.clearProperty("com.eteks.sweethome3d.no3D");
      } else {
        System.setProperty("com.eteks.sweethome3d.no3D", previousNo3D);
      }
    }
  }
}

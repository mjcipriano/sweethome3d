/*
 * WindowLayoutTest.java 26 nov. 2026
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
import java.awt.Container;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JSplitPane;
import javax.swing.JTable;

import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.WindowLayout;
import com.eteks.sweethome3d.viewcontroller.HomeController;

/**
 * Tests the layout of a window kept with a home: what is put back from places recorded in a larger
 * window or by a window squeezed to nothing, and what isn't recorded.
 * @author Sweet Home 3D contributors
 */
public class WindowLayoutTest {
  private static final String PREFIX = "com.eteks.sweethome3d.SweetHome3D.";

  @Test
  public void testDividerPutBack() {
    // A place that fits is kept
    assertEquals(600, WindowLayout.getDividerLocation(600, 0, 1000, 10));
    assertEquals(600, WindowLayout.getDividerLocation(600, 1300, 1000, 10));
    assertEquals(990, WindowLayout.getDividerLocation(990, 0, 1000, 10));
    // A place beyond the pane falls back to the default split
    assertEquals(-1, WindowLayout.getDividerLocation(1374, 0, 1300, 10));
    assertEquals(-1, WindowLayout.getDividerLocation(1374, 1600, 1300, 10));
    assertEquals(-1, WindowLayout.getDividerLocation(995, 0, 1000, 10));
    assertEquals(-1, WindowLayout.getDividerLocation(-5, 0, 1000, 10));
    // A pane hidden on purpose stays hidden, whatever the size of the window
    assertTrue(WindowLayout.isCollapsedAtEnd(1290, 1300, 10));
    assertFalse(WindowLayout.isCollapsedAtEnd(1290, 0, 10));
    assertFalse(WindowLayout.isCollapsedAtEnd(1084, 1300, 10));
    assertEquals(990, WindowLayout.getDividerLocation(1290, 1300, 1000, 10));
    assertEquals(1590, WindowLayout.getDividerLocation(1290, 1300, 1600, 10));
    // A pane hidden at the start too
    assertEquals(0, WindowLayout.getDividerLocation(0, 1300, 1000, 10));
    // Nothing is decided before the pane has a size
    assertEquals(-1, WindowLayout.getDividerLocation(600, 0, 0, 10));
  }

  @Test
  public void testSqueezedColumns() {
    assertTrue(WindowLayout.isSqueezed("15,15,15,15,15,15,15"));
    assertTrue(WindowLayout.isSqueezed("15, 15"));
    assertFalse(WindowLayout.isSqueezed("204,195,196,195,174,174,126"));
    assertFalse(WindowLayout.isSqueezed("15,15,60,15"));
    assertFalse(WindowLayout.isSqueezed("15"));
    assertFalse(WindowLayout.isSqueezed(null));
    assertFalse(WindowLayout.isSqueezed(""));
    assertFalse(WindowLayout.isSqueezed("a,b"));
  }

  private static void collect(Component component, Class<?> type, List<Component> found) {
    if (type.isInstance(component)) {
      found.add(component);
    }
    if (component instanceof Container) {
      for (Component child : ((Container)component).getComponents()) {
        collect(child, type, found);
      }
    }
  }

  private static void waitForEvents(int delay) throws Exception {
    Thread.sleep(delay);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
        }
      });
  }

  /**
   * A home saved from a window squeezed to nothing opens with panes of a usable size, and a window
   * too small to be used records nothing.
   */
  @Test
  public void testHomeSavedFromSqueezedWindow() throws Exception {
    String previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    final JFrame [] frame = new JFrame [1];
    try {
      // The values found in a real home: dividers beyond the window, every column at its least width
      final Home home = new Home(250);
      home.setProperty(PREFIX + "MainPaneDividerLocation", "1025");
      home.setProperty(PREFIX + "CatalogPaneDividerLocation", "1374");
      home.setProperty(PREFIX + "PlanPaneDividerLocation", "1084");
      home.setProperty(PREFIX + "ColumnWidths", "15,15,15,15,15,15,15");
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            HomeController controller = new HomeController(home, new DefaultUserPreferences(), new SwingViewFactory());
            frame [0] = new JFrame("Window layout test");
            frame [0].add((JComponent)controller.getView());
            frame [0].setSize(1100, 760);
            frame [0].setVisible(true);
          }
        });
      waitForEvents(2500);
      final List<Component> splitPanes = new ArrayList<Component>();
      final List<Component> tables = new ArrayList<Component>();
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            collect(frame [0], JSplitPane.class, splitPanes);
            collect(frame [0], JTable.class, tables);
          }
        });
      assertTrue(String.valueOf(splitPanes.size()), splitPanes.size() >= 2);
      for (Component component : splitPanes) {
        JSplitPane splitPane = (JSplitPane)component;
        boolean horizontal = splitPane.getOrientation() == JSplitPane.HORIZONTAL_SPLIT;
        int first = horizontal ? splitPane.getLeftComponent().getWidth() : splitPane.getLeftComponent().getHeight();
        int second = horizontal ? splitPane.getRightComponent().getWidth() : splitPane.getRightComponent().getHeight();
        assertTrue("A pane " + first + " px beside one of " + second + " px", first >= 60 && second >= 60);
      }
      // The furniture list shows columns wider than their least width
      assertFalse(tables.isEmpty());
      JTable table = (JTable)tables.get(0);
      assertTrue(table.getColumnCount() > 0);
      int widestColumn = 0;
      for (int i = 0; i < table.getColumnCount(); i++) {
        widestColumn = Math.max(widestColumn, table.getColumnModel().getColumn(i).getWidth());
      }
      assertTrue(String.valueOf(widestColumn), widestColumn > 30);
      // What the home keeps now is what its window shows
      String catalogDivider = home.getProperty(PREFIX + "CatalogPaneDividerLocation");
      assertNotNull(catalogDivider);
      assertTrue(catalogDivider, Integer.parseInt(catalogDivider) < 700);
      assertNotNull(home.getProperty(PREFIX + "CatalogPaneDividerLocationPaneSize"));
      assertTrue(WindowLayout.isRecordable(table));

      // A window too small to be used records nothing
      final String mainDivider = home.getProperty(PREFIX + "MainPaneDividerLocation");
      final String columnWidths = home.getProperty(PREFIX + "ColumnWidths");
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            frame [0].setSize(180, 90);
          }
        });
      waitForEvents(800);
      if (frame [0].getWidth() < WindowLayout.MINIMUM_WINDOW_WIDTH) {
        assertFalse(WindowLayout.isRecordable(table));
        assertEquals(mainDivider, home.getProperty(PREFIX + "MainPaneDividerLocation"));
        assertEquals(catalogDivider, home.getProperty(PREFIX + "CatalogPaneDividerLocation"));
        assertEquals(columnWidths, home.getProperty(PREFIX + "ColumnWidths"));
      }
      // A component that isn't shown isn't recorded either
      assertFalse(WindowLayout.isRecordable(new JLabel("x")));
    } finally {
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            if (frame [0] != null) {
              frame [0].dispose();
            }
          }
        });
      if (previousNo3D == null) {
        System.clearProperty("com.eteks.sweethome3d.no3D");
      } else {
        System.setProperty("com.eteks.sweethome3d.no3D", previousNo3D);
      }
    }
  }
}

/*
 * HomeToolsMenusCommandsTest.java 29 nov. 2026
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
package com.eteks.sweethome3d.swing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.j3d.Room3D;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeFurnitureStates;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the commands that the dialogs of the Furniture menu build from their fields: the place of
 * a state of a piece, and the opening that stairs cut in the floors.
 * @author Sweet Home 3D contributors
 */
public class HomeToolsMenusCommandsTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private AssistantCommandExecutor executor;
  private HomePieceOfFurniture     piece;

  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    this.home.addLevel(new Level("Level 0", 0, 12, 250));
    this.home.addLevel(new Level("Level 1", 262, 12, 240));
    this.home.setSelectedLevel(this.home.getLevels().get(0));
    UserPreferences preferences = new DefaultUserPreferences();
    HomeController homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, homeController);
    this.piece = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    this.piece.setWidth(100);
    this.piece.setDepth(300);
    this.piece.setHeight(262);
    this.piece.setX(500);
    this.piece.setY(400);
    this.home.addPieceOfFurniture(this.piece);
    this.piece.setLevel(this.home.getLevels().get(0));
    HomeItemIds.ensureIds(this.home);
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

  private String run(Map<String, Object> command) {
    Map<String, Object> request = new LinkedHashMap<String, Object>();
    request.put("commands", Arrays.asList(new Object [] {command}));
    String summary = this.executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
    assertNotNull(summary);
    return summary;
  }

  @Test
  public void testPlaceOfState() {
    String id = HomeItemIds.getId(this.piece);
    Map<String, Object> addState = new LinkedHashMap<String, Object>();
    addState.put("action", "add_state");
    addState.put("id", id);
    addState.put("name", "raised");
    addState.put("current_name", "lowered");
    run(addState);
    Map<String, Object> setState = new LinkedHashMap<String, Object>();
    setState.put("action", "set_state");
    setState.put("ids", Arrays.asList(new Object [] {id}));
    setState.put("state", "raised");
    run(setState);
    assertEquals("raised", HomeFurnitureStates.getCurrentState(this.piece));
    float elevation = this.piece.getElevation();

    // A field left empty builds no command
    assertNull(HomeToolsMenus.createStatePlaceCommand(id, "raised", 0., null, 70., 0., 0., 0., true));
    // 10 cm to the back, 70 cm up and leaning 15 degrees
    String summary = run(HomeToolsMenus.createStatePlaceCommand(id, "raised", 0., -10., 70., 0., -15., 0., true));
    assertFalse(summary, summary.contains("Couldn't") || summary.contains("Ignored"));
    assertEquals(summary, elevation + 70, this.piece.getElevation(), 0.01f);
    assertEquals(345, Math.toDegrees(this.piece.getPitch()), 0.01);
    HomeFurnitureStates.State stored = HomeFurnitureStates.getStoredState(this.piece, "raised");
    assertEquals(-10f, stored.move [1], 0.001f);
    assertEquals(70f, stored.move [2], 0.001f);
    assertEquals(-15f, stored.pitch, 0.001f);
    // A piece that can't be tilted gets no pitch nor roll in its command
    assertFalse(HomeToolsMenus.createStatePlaceCommand(id, "raised", 0., 0., 0., 0., 0., 0., false).containsKey("pitch"));
  }

  /**
   * Clicks an item of a menu whose text starts with a given one, while a timer accepts the dialogs it shows
   * after typing <code>text</code> in the text field <code>fieldIndex</code> of the first one, if it's positive.
   */
  private static void clickAndAccept(final javax.swing.JMenu menu, final javax.swing.JMenuItem item, final int fieldIndex,
                                     final String text, final java.util.List<String> titles) throws Exception {
    final javax.swing.Timer timer = new javax.swing.Timer(300, null);
    timer.addActionListener(new java.awt.event.ActionListener() {
        private boolean typed;

        public void actionPerformed(java.awt.event.ActionEvent ev) {
          for (java.awt.Window window : java.awt.Window.getWindows()) {
            // Only the dialogs of these menus: an earlier test may have left another one open
            if (window instanceof javax.swing.JDialog && window.isShowing()
                && ("State of furniture".equals(((javax.swing.JDialog)window).getTitle())
                    || "Opening of stairs".equals(((javax.swing.JDialog)window).getTitle()))) {
              titles.add(((javax.swing.JDialog)window).getTitle());
              java.util.List<java.awt.Component> components = new java.util.ArrayList<java.awt.Component>();
              collect(window, components);
              if (!this.typed && fieldIndex >= 0) {
                int index = 0;
                for (java.awt.Component component : components) {
                  if (component instanceof javax.swing.JTextField && index++ == fieldIndex) {
                    ((javax.swing.JTextField)component).setText(text);
                    this.typed = true;
                  }
                }
                if (!this.typed) {
                  // Not the form yet
                  return;
                }
              }
              // Accepted as its OK button does, whatever the look and feel names it
              for (java.awt.Component component : components) {
                if (component instanceof javax.swing.JOptionPane) {
                  ((javax.swing.JOptionPane)component).setValue(Integer.valueOf(javax.swing.JOptionPane.OK_OPTION));
                  return;
                }
              }
              window.dispose();
            }
          }
        }
      });
    timer.start();
    try {
      java.awt.EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            item.doClick();
          }
        });
    } finally {
      timer.stop();
    }
  }

  private static void collect(java.awt.Component component, java.util.List<java.awt.Component> components) {
    components.add(component);
    if (component instanceof java.awt.Container) {
      for (java.awt.Component child : ((java.awt.Container)component).getComponents()) {
        collect(child, components);
      }
    }
  }

  private static javax.swing.JMenuItem findItem(javax.swing.JMenu menu, String start) {
    for (java.awt.Component component : menu.getMenuComponents()) {
      if (component instanceof javax.swing.JMenuItem && ((javax.swing.JMenuItem)component).getText().startsWith(start)) {
        return (javax.swing.JMenuItem)component;
      }
    }
    return null;
  }

  /**
   * The two dialogs open from their menu items, and what is typed in them changes the piece.
   */
  @Test
  public void testDialogs() throws Exception {
    org.junit.Assume.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
    final String id = HomeItemIds.getId(this.piece);
    Map<String, Object> addState = new LinkedHashMap<String, Object>();
    addState.put("action", "add_state");
    addState.put("id", id);
    addState.put("name", "raised");
    addState.put("current_name", "lowered");
    run(addState);
    final javax.swing.JFrame [] frame = new javax.swing.JFrame [1];
    final javax.swing.JMenu [] stateMenu = new javax.swing.JMenu [1];
    final javax.swing.JMenuItem [] cutOutItem = new javax.swing.JMenuItem [1];
    final HomeToolsMenus [] toolsMenus = new HomeToolsMenus [1];
    final UserPreferences preferences = new DefaultUserPreferences();
    java.awt.EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          HomeController controller = new HomeController(home, preferences, new SwingViewFactory());
          javax.swing.JComponent view = (javax.swing.JComponent)controller.getView();
          frame [0] = new javax.swing.JFrame("Tools menus test");
          frame [0].add(view);
          frame [0].setSize(900, 600);
          frame [0].setVisible(true);
          HomeToolsMenus menus = new HomeToolsMenus(view, home, preferences, controller);
          toolsMenus [0] = menus;
          home.setSelectedItems(Arrays.asList(new com.eteks.sweethome3d.model.Selectable [] {piece}));
          stateMenu [0] = menus.createStateMenu();
          cutOutItem [0] = menus.createCutOutItem();
        }
      });
    try {
      // A right click on the plan or on the furniture list offers the opening of stairs too
      final int [] popupItems = {0};
      java.awt.EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            java.util.List<java.awt.Component> components = new java.util.ArrayList<java.awt.Component>();
            collect(frame [0], components);
            for (java.awt.Component component : components) {
              javax.swing.JPopupMenu popup = component instanceof javax.swing.JComponent
                  ? ((javax.swing.JComponent)component).getComponentPopupMenu() : null;
              if (popup != null) {
                for (java.awt.Component item : popup.getComponents()) {
                  if (item instanceof javax.swing.JMenuItem && "Opening of stairs...".equals(((javax.swing.JMenuItem)item).getText())) {
                    popupItems [0]++;
                  }
                }
              }
            }
          }
        });
      assertTrue(popupItems [0] + " menus", popupItems [0] >= 2);
      // The place of the state the piece shows: 55 cm up, typed in the third field
      javax.swing.JMenuItem placeItem = findItem(stateMenu [0], "Place of the state \"lowered\"");
      assertNotNull(placeItem);
      assertTrue(placeItem.isEnabled());
      float elevation = this.piece.getElevation();
      java.util.List<String> titles = new java.util.ArrayList<String>();
      clickAndAccept(stateMenu [0], placeItem, 2, "55", titles);
      assertTrue(titles.toString(), titles.contains("State of furniture"));
      assertEquals(55f, HomeFurnitureStates.getStoredState(this.piece, "lowered").move [2], 0.001f);
      assertEquals(elevation + 55, this.piece.getElevation(), 0.01f);

      // The opening of the piece: its whole footprint by default, up to 200 cm typed in the seventh field
      assertNull(this.piece.getStaircaseCutOutShape());
      titles.clear();
      // The first choice of the dialog is "No opening" for a piece that cuts nothing: the command built says so
      clickAndAccept(null, cutOutItem [0], 6, "200", titles);
      assertTrue(titles.toString(), titles.contains("Opening of stairs"));
      assertNull(this.piece.getStaircaseCutOutShape());

      // An outline drawn in the plan as a room and selected with the piece is the opening proposed
      final com.eteks.sweethome3d.model.Room outline = new com.eteks.sweethome3d.model.Room(
          new float [][] {{480, 300}, {520, 300}, {520, 350}, {480, 350}});
      java.awt.EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            home.addRoom(outline);
            home.setSelectedItems(Arrays.asList(new com.eteks.sweethome3d.model.Selectable [] {piece, outline}));
          }
        });
      titles.clear();
      clickAndAccept(null, toolsMenus [0].createCutOutItem(), -1, null, titles);
      assertNotNull(this.piece.getStaircaseCutOutShape());
      java.awt.geom.Rectangle2D bounds = com.eteks.sweethome3d.j3d.ModelManager.getInstance().getAreaOnFloor(this.piece).getBounds2D();
      assertEquals(480, bounds.getMinX(), 0.05);
      assertEquals(300, bounds.getMinY(), 0.05);
      assertEquals(520, bounds.getMaxX(), 0.05);
      assertEquals(350, bounds.getMaxY(), 0.05);
    } finally {
      java.awt.EventQueue.invokeAndWait(new Runnable() {
          public void run() {
            frame [0].dispose();
          }
        });
    }
  }

  private static java.awt.image.BufferedImage paintPlan(Home home, UserPreferences preferences) {
    PlanComponent plan = new PlanComponent(home, preferences, null);
    plan.setSize(500, 500);
    java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(500, 500, java.awt.image.BufferedImage.TYPE_INT_RGB);
    java.awt.Graphics2D g2D = image.createGraphics();
    plan.paint(g2D);
    g2D.dispose();
    return image;
  }

  private static int countDifferentPixels(java.awt.image.BufferedImage image1, java.awt.image.BufferedImage image2) {
    int count = 0;
    for (int y = 0; y < image1.getHeight(); y++) {
      for (int x = 0; x < image1.getWidth(); x++) {
        if (image1.getRGB(x, y) != image2.getRGB(x, y)) {
          count++;
        }
      }
    }
    return count;
  }

  /**
   * The plan of the level above stairs draws the opening they cut in its floor.
   */
  @Test
  public void testPlanDrawsOpenings() throws Exception {
    org.junit.Assume.assumeFalse(java.awt.GraphicsEnvironment.isHeadless());
    final UserPreferences preferences = new DefaultUserPreferences();
    final java.awt.image.BufferedImage [] images = new java.awt.image.BufferedImage [3];
    java.awt.EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          // Seen from the level above, where the piece isn't drawn
          home.setSelectedLevel(home.getLevels().get(1));
          images [0] = paintPlan(home, preferences);
          piece.setStaircaseCutOutShape("M0,0 v1 h1 v-1 z");
          images [1] = paintPlan(home, preferences);
          // An opening that stops under the floor of that level isn't drawn there
          piece.setProperty(Room3D.CUT_OUT_TOP_PROPERTY, "100");
          images [2] = paintPlan(home, preferences);
        }
      });
    assertTrue(countDifferentPixels(images [0], images [1]) > 100);
    // The piece is drawn in both pictures, as stairs that reach the level: what differs is the dashed outline and its name
    int drawn = countDifferentPixels(images [1], images [2]);
    assertTrue("The outline of the opening and its name: " + drawn + " pixels", drawn > 50);
  }

  @Test
  public void testOpeningOfStairs() {
    String id = HomeItemIds.getId(this.piece);
    String [] message = new String [1];
    String [] sides = {"50", "50", "0", "150"};
    // A rectangle over the back half, that cuts floors only up to 250 cm
    Map<String, Object> command = HomeToolsMenus.createCutOutCommand(id, 2, sides, "203.2", "", "250", true, false, message);
    assertNotNull(message [0], command);
    String summary = run(command);
    assertTrue(summary, summary.contains("between 0 and 250 cm above its bottom (floors only)"));
    assertNotNull(this.piece.getStaircaseCutOutShape());
    assertEquals("250", this.piece.getProperty(Room3D.CUT_OUT_TOP_PROPERTY));
    assertNull(this.piece.getProperty(Room3D.CUT_OUT_BOTTOM_PROPERTY));
    assertEquals("floors", this.piece.getProperty(Room3D.CUT_OUT_PARTS_PROPERTY));
    // The footprint again, with its default heights
    summary = run(HomeToolsMenus.createCutOutCommand(id, 0, sides, "203.2", "", "", true, true, message));
    assertTrue(summary, summary.contains("over its whole footprint"));
    assertNull(this.piece.getProperty(Room3D.CUT_OUT_TOP_PROPERTY));
    assertNull(this.piece.getProperty(Room3D.CUT_OUT_PARTS_PROPERTY));
    // No opening
    run(HomeToolsMenus.createCutOutCommand(id, 3, sides, "203.2", "", "", true, true, message));
    assertNull(this.piece.getStaircaseCutOutShape());
    // What can't be read is told
    assertNull(HomeToolsMenus.createCutOutCommand(id, 2, new String [] {"50", "x", "0", "150"}, "203.2", "", "", true, true, message));
    assertTrue(message [0], message [0].contains("four distances"));
    assertNull(HomeToolsMenus.createCutOutCommand(id, 1, sides, "20", "", "", true, true, message));
    assertTrue(message [0], message [0].contains("headroom"));
    assertNull(HomeToolsMenus.createCutOutCommand(id, 0, sides, "203.2", "", "", false, false, message));
  }
}

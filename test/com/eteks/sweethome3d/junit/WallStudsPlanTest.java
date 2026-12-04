/*
 * WallStudsPlanTest.java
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.swing.WallStudsMenu;
import com.eteks.sweethome3d.swing.WallStudsPanel;
import com.eteks.sweethome3d.swing.WallStudsTool;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests what the user sees and does with the studs of walls: the plan that draws them, the tool that
 * adds, moves and removes them with the pointer, the form of the studs of the selected walls and the
 * items of the menu. With the environment variable <code>STUDS_SCREENSHOTS</code> set to a folder,
 * the pictures of the plan and of the form are written there to be looked at.
 */
public class WallStudsPlanTest {
  private Home                         home;
  private UserPreferences              preferences;
  private HomeController               homeController;
  private AssistantCommandExecutor     executor;
  private SystemsPalette.CommandRunner runner;
  private List<String>                 answers;
  private String                       previousNo3D;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    this.preferences.getFurnitureCatalog().add(new com.eteks.sweethome3d.model.FurnitureCategory("Test openings"),
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow(null, "Zz door", null, dummy, dummy, 90, 10, 205, 0, true,
            1, 0, new com.eteks.sweethome3d.model.Sash [] {new com.eteks.sweethome3d.model.Sash(0.05f, 0.5f, 0.9f, 0, 1.5f)},
            null, null, true, null, null));
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
    this.answers = new ArrayList<String>();
    this.runner = new SystemsPalette.CommandRunner() {
        public String run(Map<String, Object> command) {
          Map<String, Object> request = new LinkedHashMap<String, Object>();
          request.put("commands", java.util.Collections.singletonList(command));
          String answer = executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
          answers.add(answer);
          return answer;
        }
      };
  }

  @After
  public void tearDown() {
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  private Wall wall(int index) {
    return new ArrayList<Wall>(this.home.getWalls()).get(index);
  }

  /**
   * A room of 5 m x 4 m inside walls 12 cm thick: its top wall goes from (-6, -6) to (506, -6), with a
   * door centered 100 cm from the left corner of the room.
   */
  private PlanComponent addRoom() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bedroom\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":12,\"height\":250},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":-6}");
    PlanComponent plan = SystemsPalette.findPlanComponent((Component)this.homeController.getPlanController().getView());
    assertNotNull(plan);
    plan.setIconsLoadedBeforePainting(true);
    plan.setSize(plan.getPreferredSize());
    return plan;
  }

  private static BufferedImage paint(PlanComponent plan) {
    Dimension size = plan.getPreferredSize();
    plan.setSize(size);
    BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    g2D.setColor(Color.WHITE);
    g2D.fillRect(0, 0, size.width, size.height);
    plan.paint(g2D);
    g2D.dispose();
    return image;
  }

  /**
   * Returns the count of pixels of an image close to a color.
   */
  private static int count(BufferedImage image, int color) {
    int count = 0;
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        int rgb = image.getRGB(x, y);
        if (Math.abs(((rgb >> 16) & 0xFF) - ((color >> 16) & 0xFF)) < 12
            && Math.abs(((rgb >> 8) & 0xFF) - ((color >> 8) & 0xFF)) < 12
            && Math.abs((rgb & 0xFF) - (color & 0xFF)) < 12) {
          count++;
        }
      }
    }
    return count;
  }

  private static void save(BufferedImage image, String name) throws Exception {
    String folder = System.getenv("STUDS_SCREENSHOTS");
    if (folder != null && folder.length() > 0) {
      ImageIO.write(image, "png", new File(folder, name));
    }
  }

  private static int xPixel(PlanComponent plan, double x) {
    return (int)Math.round((x - plan.convertXPixelToModel(0)) * plan.getScale());
  }

  private static int yPixel(PlanComponent plan, double y) {
    return (int)Math.round((y - plan.convertYPixelToModel(0)) * plan.getScale());
  }

  private static void press(PlanComponent plan, double x, double y, int button) {
    plan.dispatchEvent(new MouseEvent(plan, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
        button == MouseEvent.BUTTON1 ? MouseEvent.BUTTON1_DOWN_MASK : MouseEvent.BUTTON3_DOWN_MASK,
        xPixel(plan, x), yPixel(plan, y), 1, false, button));
  }

  private static void drag(PlanComponent plan, double x, double y) {
    plan.dispatchEvent(new MouseEvent(plan, MouseEvent.MOUSE_DRAGGED, System.currentTimeMillis(), MouseEvent.BUTTON1_DOWN_MASK,
        xPixel(plan, x), yPixel(plan, y), 0, false, MouseEvent.NOBUTTON));
  }

  private static void release(PlanComponent plan, double x, double y, int button) {
    plan.dispatchEvent(new MouseEvent(plan, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0,
        xPixel(plan, x), yPixel(plan, y), 1, false, button));
  }

  private static void move(PlanComponent plan, double x, double y) {
    plan.dispatchEvent(new MouseEvent(plan, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0,
        xPixel(plan, x), yPixel(plan, y), 0, false, MouseEvent.NOBUTTON));
  }

  private static void type(PlanComponent plan, String key) {
    Object binding = plan.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke(key));
    assertNotNull(key, binding);
    plan.getActionMap().get(binding).actionPerformed(new ActionEvent(plan, ActionEvent.ACTION_PERFORMED, key));
  }

  private List<Double> studs(Wall wall) {
    return HomeWallStuds.getStudPositions(HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING));
  }

  private static boolean contains(List<Double> positions, double position) {
    for (Double value : positions) {
      if (Math.abs(value.doubleValue() - position) < 0.7) {
        return true;
      }
    }
    return false;
  }

  /**
   * The plan draws the studs when its option is on: the as-built ones solid, the assumed ones lighter.
   */
  @Test
  public void testPlanPaintsStuds() throws Exception {
    PlanComponent plan = addRoom();
    plan.setScale(1.6f);
    Wall top = wall(0);
    int asBuilt = 0x8A5A2B;
    int assumed = 0xB98A52;
    BufferedImage image = paint(plan);
    assertEquals("No stud without the option", 0, count(image, asBuilt));
    assertEquals(0, count(image, assumed));

    run("{\"action\":\"set_plan_preset\",\"studs\":true}");
    image = paint(plan);
    assertEquals("Assumed studs only", 0, count(image, asBuilt));
    int assumedPixels = count(image, assumed);
    assertTrue("Outlines of assumed studs: " + assumedPixels, assumedPixels > 200);

    // The top wall as built, with a block and a stud measured apart
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(top) + "\",\"status\":\"as_built\",\"add\":[320],"
        + "\"blocking\":[{\"from\":205.1,\"to\":245.74,\"height\":120}],\"source\":\"stud finder\"}");
    image = paint(plan);
    save(image, "plan-studs.png");
    int asBuiltPixels = count(image, asBuilt);
    assertTrue("Solid as-built studs: " + asBuiltPixels, asBuiltPixels > 400);
    assertTrue("Less assumed studs", count(image, assumed) < assumedPixels);
    // The pixel at the center of the stud measured at 320 cm from the start of the wall is the color of the as-built studs
    double length = top.getLength();
    double dx = (top.getXEnd() - top.getXStart()) / length;
    double dy = (top.getYEnd() - top.getYStart()) / length;
    int rgb = image.getRGB(xPixel(plan, top.getXStart() + dx * 320), yPixel(plan, top.getYStart() + dy * 320));
    assertEquals(Integer.toHexString(rgb), asBuilt, rgb & 0xFFFFFF);
    // Between two studs, the wall is drawn as it was
    rgb = image.getRGB(xPixel(plan, top.getXStart() + dx * 300), yPixel(plan, top.getYStart() + dy * 300));
    assertFalse(Integer.toHexString(rgb), (rgb & 0xFFFFFF) == asBuilt);

    // At a small scale the studs are plain marks, and still there
    plan.setScale(0.4f);
    image = paint(plan);
    save(image, "plan-studs-small.png");
    assertTrue(count(image, asBuilt) > 20);

    run("{\"action\":\"set_plan_preset\",\"studs\":false}");
    assertEquals(0, count(paint(plan), asBuilt));
  }

  /**
   * The tool adds a stud at a click on a wall, moves the one that is dragged and removes one with the
   * secondary button or the Delete key, each as one step of undo; Escape gives the pointer back.
   */
  @Test
  public void testStudToolAddsMovesAndRemovesStuds() throws Exception {
    PlanComponent plan = addRoom();
    plan.setScale(1.6f);
    plan.setSize(plan.getPreferredSize());
    // The top wall goes from (-6, -6) to (506, -6): a point x of the plan is x + 6 cm from its start
    Wall top = wall(0);
    assertEquals(-6f, top.getXStart(), 0.01f);
    assertEquals(-6f, top.getYStart(), 0.01f);
    assertEquals(506f, top.getXEnd(), 0.01f);
    Object escapeBinding = plan.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke("ESCAPE"));

    WallStudsTool tool = new WallStudsTool(plan, this.home, this.runner);
    assertFalse(tool.isInstalled());
    tool.install();
    assertTrue(tool.isInstalled());
    assertTrue("The tool shows the studs", HomeWallStuds.isShown(this.home));
    assertNull(top.getProperty(HomeWallStuds.STUDS_PROPERTY));

    // A click on the wall adds an as-built stud there, snapped to half a centimeter
    move(plan, 294.2, -5);
    save(paint(plan), "plan-stud-tool-hover.png");
    press(plan, 294.2, -5, MouseEvent.BUTTON1);
    release(plan, 294.2, -5, MouseEvent.BUTTON1);
    HomeWallStuds.Layout layout = HomeWallStuds.getLayout(top);
    assertNotNull(this.answers.toString(), layout);
    assertEquals(1, layout.getAdded().size());
    // 294.2 + 6 cm from the start of the wall, at a pixel of the plan and snapped to half a centimeter
    double added = layout.getAdded().get(0).doubleValue();
    assertEquals(300.2, added, 0.7);
    assertEquals(added * 2, Math.rint(added * 2), 1E-6);
    assertTrue(HomeWallStuds.getStudAt(HomeWallStuds.getMembers(this.home, top, 40.64), added, 0.1).isAsBuilt());
    assertTrue(tool.getMessage(), tool.getMessage().contains("Added a stud"));
    assertTrue(this.home.getSelectedItems().isEmpty() || !(this.home.getSelectedItems().get(0) instanceof Wall));
    save(paint(plan), "plan-stud-tool-added.png");

    // Dragging it moves it along its wall, in one step
    press(plan, 294, -6, MouseEvent.BUTTON1);
    drag(plan, 310, -2);
    drag(plan, 334.3, 40);
    save(paint(plan), "plan-stud-tool-drag.png");
    assertEquals("Nothing changes before the button is released", Arrays.asList(Double.valueOf(added)), HomeWallStuds.getLayout(top).getAdded());
    release(plan, 334.3, 40, MouseEvent.BUTTON1);
    assertEquals(1, HomeWallStuds.getLayout(top).getAdded().size());
    double moved = HomeWallStuds.getLayout(top).getAdded().get(0).doubleValue();
    assertEquals(340.3, moved, 0.7);
    this.homeController.undo();
    assertEquals("One undo puts it back", Arrays.asList(Double.valueOf(added)), HomeWallStuds.getLayout(top).getAdded());
    this.homeController.redo();
    assertEquals(Arrays.asList(Double.valueOf(moved)), HomeWallStuds.getLayout(top).getAdded());

    // A regular stud that is dragged becomes a measured one
    assertTrue(contains(studs(top), 245.74));
    press(plan, 245.74 - 6, -6, MouseEvent.BUTTON1);
    drag(plan, 250 - 6, -6);
    release(plan, 250 - 6, -6, MouseEvent.BUTTON1);
    assertFalse(studs(top).toString(), contains(studs(top), 245.74));
    assertTrue(studs(top).toString(), contains(studs(top), 250));
    layout = HomeWallStuds.getLayout(top);
    assertEquals(1, layout.getRemoved().size());
    assertEquals(2, layout.getAdded().size());

    // The secondary button removes the stud under the pointer, and keeps the menu of the plan closed
    press(plan, 250 - 6, -6, MouseEvent.BUTTON3);
    assertNull("No contextual menu over a stud", plan.getComponentPopupMenu());
    assertFalse(studs(top).toString(), contains(studs(top), 250));
    assertTrue(tool.getMessage(), tool.getMessage().contains("Removed the stud"));
    this.homeController.undo();
    assertTrue(contains(studs(top), 250));
    this.homeController.redo();
    // Away from a stud, the click is left to the plan
    javax.swing.JPopupMenu popup = new javax.swing.JPopupMenu();
    plan.setComponentPopupMenu(popup);
    press(plan, 250, 200, MouseEvent.BUTTON3);
    assertTrue(plan.getComponentPopupMenu() == popup);

    // Delete removes the selected stud
    press(plan, moved - 6, -6, MouseEvent.BUTTON1);
    release(plan, moved - 6, -6, MouseEvent.BUTTON1);
    assertTrue(contains(studs(top), moved));
    type(plan, "DELETE");
    assertFalse(studs(top).toString(), contains(studs(top), moved));

    // The stud of the end of a wall and a king stud stay
    int count = studs(top).size();
    press(plan, 1.9 - 6, -6, MouseEvent.BUTTON1);
    release(plan, 1.9 - 6, -6, MouseEvent.BUTTON1);
    type(plan, "DELETE");
    assertEquals(count, studs(top).size());
    assertTrue(tool.getMessage(), tool.getMessage().contains("can't be moved or removed"));
    save(paint(plan), "plan-stud-tool-message.png");

    // A click away from the walls adds nothing
    String before = top.getProperty(HomeWallStuds.STUDS_PROPERTY);
    press(plan, 250, 200, MouseEvent.BUTTON1);
    release(plan, 250, 200, MouseEvent.BUTTON1);
    assertEquals(before, top.getProperty(HomeWallStuds.STUDS_PROPERTY));
    for (int i = 1; i < 4; i++) {
      assertNull(wall(i).getProperty(HomeWallStuds.STUDS_PROPERTY));
    }

    // Escape gives the pointer and the keys back to the plan
    type(plan, "ESCAPE");
    assertFalse(tool.isInstalled());
    assertNull(plan.getPointerTool());
    assertEquals(escapeBinding, plan.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke("ESCAPE")));
  }

  /**
   * The form shows the studs of a wall, follows what is typed, and gives the command that stores it.
   */
  @Test
  public void testFormOfTheStudsOfAWall() throws Exception {
    addRoom();
    Wall top = wall(0);
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(top) + "\",\"add\":[320],\"source\":\"stud finder\"}");
    WallStudsPanel panel = new WallStudsPanel(this.home, Arrays.asList(top));
    assertEquals("Studs of the wall " + id(top), panel.getTitle());
    assertEquals("40.64", getText(panel, "spacingField"));
    assertEquals("stud finder", getText(panel, "sourceField"));
    javax.swing.JList list = (javax.swing.JList)getField(panel, "studsList");
    int studCount = studs(top).size();
    assertEquals(studCount, list.getModel().getSize());
    save(paint(panel), "studs-dialog.png");

    // 24 in typed with its unit, measured from the end, as built
    setText(panel, "spacingField", "24 in");
    ((javax.swing.JComboBox)getField(panel, "fromComboBox")).setSelectedIndex(1);
    ((javax.swing.JCheckBox)getField(panel, "asBuiltCheckBox")).doClick();
    assertTrue(list.getModel().getSize() < studCount);
    assertTrue(panel.isValidInput());
    // A stud added from the field, measured from the end, and one removed from the list
    setText(panel, "positionField", "100");
    ((javax.swing.JButton)getField(panel, "addButton")).doClick();
    assertTrue(String.valueOf(list.getSelectedValue()), String.valueOf(list.getSelectedValue()).contains("100.0 cm   measured"));
    save(paint(panel), "studs-dialog-edited.png");
    Map<String, Object> command = panel.getCommand();
    assertEquals("set_wall_studs", command.get("action"));
    assertEquals(Arrays.asList(id(top)), command.get("ids"));
    this.runner.run(command);
    HomeWallStuds.Layout layout = HomeWallStuds.getLayout(top);
    assertEquals(this.answers.toString(), 60.96, layout.getSpacing(), 1E-6);
    assertTrue(layout.isFromEnd());
    assertTrue(layout.isAsBuilt());
    assertEquals("stud finder", layout.getSource());
    // The stud that was 320 cm from the start is 192 cm from the end of the wall of 512 cm
    assertEquals(Arrays.asList(Double.valueOf(100), Double.valueOf(192)), layout.getAdded());
    assertTrue(contains(studs(top), 320));
    assertTrue(contains(studs(top), 412));
    this.homeController.undo();
    assertFalse("One undo for the form", HomeWallStuds.getLayout(top).isAsBuilt());
    this.homeController.redo();

    // Only the studs listed, then back to the regular spacing
    panel = new WallStudsPanel(this.home, Arrays.asList(top));
    ((javax.swing.JCheckBox)getField(panel, "explicitCheckBox")).doClick();
    list = (javax.swing.JList)getField(panel, "studsList");
    int listed = list.getModel().getSize();
    for (int i = 0; i < listed; i++) {
      if (String.valueOf(list.getModel().getElementAt(i)).contains("measured")) {
        list.setSelectedIndex(i);
      }
    }
    assertTrue(((javax.swing.JButton)getField(panel, "removeButton")).isEnabled());
    ((javax.swing.JButton)getField(panel, "removeButton")).doClick();
    assertEquals(listed - 1, list.getModel().getSize());
    assertFalse("The spacing isn't used", ((javax.swing.JTextField)getField(panel, "spacingField")).isEnabled());
    save(paint(panel), "studs-dialog-explicit.png");
    this.runner.run(panel.getCommand());
    assertNotNull(HomeWallStuds.getLayout(top).getStuds());
    assertEquals(listed - 1, studs(top).size());
    panel = new WallStudsPanel(this.home, Arrays.asList(top));
    ((javax.swing.JButton)getField(panel, "resetButton")).doClick();
    this.runner.run(panel.getCommand());
    layout = HomeWallStuds.getLayout(top);
    assertNull(layout.getStuds());
    assertTrue(layout.getAdded().isEmpty());
    assertEquals(60.96, layout.getSpacing(), 1E-6);

    // A number that can't be a spacing isn't confirmed
    setText(panel, "spacingField", "abc");
    assertFalse(panel.isValidInput());

    // Several walls get the spacing and the status, and keep their own studs
    Wall left = wall(3);
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(left) + "\",\"add\":[77]}");
    panel = new WallStudsPanel(this.home, Arrays.asList(wall(1), left));
    assertEquals("Studs of 2 walls", panel.getTitle());
    setText(panel, "spacingField", "60");
    save(paint(panel), "studs-dialog-walls.png");
    this.runner.run(panel.getCommand());
    assertEquals(60, HomeWallStuds.getLayout(wall(1)).getSpacing(), 1E-6);
    assertEquals(60, HomeWallStuds.getLayout(left).getSpacing(), 1E-6);
    assertEquals(Arrays.asList(Double.valueOf(77)), HomeWallStuds.getLayout(left).getAdded());
  }

  private static Object getField(Object object, String name) throws Exception {
    java.lang.reflect.Field field = object.getClass().getDeclaredField(name);
    field.setAccessible(true);
    return field.get(object);
  }

  private static String getText(Object panel, String name) throws Exception {
    return ((javax.swing.JTextField)getField(panel, name)).getText();
  }

  private static void setText(Object panel, String name, String text) throws Exception {
    ((javax.swing.JTextField)getField(panel, name)).setText(text);
  }

  /**
   * Paints a form as its dialog lays it out.
   */
  private static BufferedImage paint(JPanel panel) {
    JFrame frame = new JFrame();
    JPanel content = new JPanel(new java.awt.BorderLayout());
    content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    content.add(panel);
    frame.setContentPane(content);
    frame.pack();
    BufferedImage image = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    content.paint(g2D);
    g2D.dispose();
    frame.setContentPane(new JPanel());
    frame.dispose();
    return image;
  }

  /**
   * The items of the menu show the studs, and give the pointer to the tool and back.
   */
  @Test
  public void testMenuItems() {
    PlanComponent plan = addRoom();
    JMenu menu = new JMenu("Building systems");
    WallStudsMenu.addItems(menu, plan, this.home, this.homeController, this.runner);
    JCheckBoxMenuItem showItem = null;
    JCheckBoxMenuItem toolItem = null;
    JMenuItem formItem = null;
    for (Component item : menu.getMenuComponents()) {
      if (item instanceof JMenuItem) {
        String text = ((JMenuItem)item).getText();
        if (text.equals("Studs in the plan")) {
          showItem = (JCheckBoxMenuItem)item;
        } else if (text.startsWith("Stud tool")) {
          toolItem = (JCheckBoxMenuItem)item;
        } else if (text.equals("Studs of the selected walls...")) {
          formItem = (JMenuItem)item;
        }
      }
    }
    assertNotNull(showItem);
    assertNotNull(toolItem);
    assertNotNull(formItem);
    showItem.doClick();
    assertTrue(HomeWallStuds.isShown(this.home));
    this.homeController.undo();
    assertFalse(HomeWallStuds.isShown(this.home));
    toolItem.doClick();
    assertTrue(plan.getPointerTool() instanceof WallStudsTool);
    assertTrue(HomeWallStuds.isShown(this.home));
    toolItem.doClick();
    assertNull(plan.getPointerTool());
    this.home.setSelectedItems(new ArrayList<Selectable>());
  }

  /**
   * The picture of the plan of the MCP server draws the studs when it is asked to, for that picture only.
   */
  @Test
  @SuppressWarnings("unchecked")
  public void testPlanPictureOfTheMCPServerDrawsStuds() throws Exception {
    addRoom();
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall(0)) + "\",\"status\":\"as_built\"}");
    java.lang.reflect.Method getMCPHandler = com.eteks.sweethome3d.swing.HomePane.class.getDeclaredMethod("getMCPHandler");
    getMCPHandler.setAccessible(true);
    com.eteks.sweethome3d.viewcontroller.HomeMCPHandler handler =
        (com.eteks.sweethome3d.viewcontroller.HomeMCPHandler)getMCPHandler.invoke(this.homeController.getView());
    String area = "\"area\":{\"x\":-50,\"y\":-50,\"width\":600,\"height\":500},\"max_size\":1200";
    int [] asBuiltPixels = new int [2];
    String [] options = {"", "\"studs\":true,"};
    for (int i = 0; i < options.length; i++) {
      Map<String, Object> response = (Map<String, Object>)JSONParser.parse(handler.handle(
          "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/call\",\"params\":{\"name\":\"get_plan_image\",\"arguments\":{"
          + options [i] + area + "}}}"));
      Map<String, Object> result = (Map<String, Object>)response.get("result");
      assertEquals(String.valueOf(response), Boolean.FALSE, result.get("isError"));
      for (Object content : (List<Object>)result.get("content")) {
        if ("image".equals(((Map<String, Object>)content).get("type"))) {
          BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(
              java.util.Base64.getDecoder().decode((String)((Map<String, Object>)content).get("data"))));
          asBuiltPixels [i] = count(image, 0x8A5A2B);
          save(image, i == 0 ? "mcp-plan.png" : "mcp-plan-studs.png");
        }
      }
    }
    assertEquals("No stud in the picture of a home that doesn't show them", 0, asBuiltPixels [0]);
    assertTrue("Studs in the picture that asks for them: " + asBuiltPixels [1], asBuiltPixels [1] > 100);
    assertFalse("The option of the home isn't changed", HomeWallStuds.isShown(this.home));
  }

  /**
   * A house of 150 walls is drawn with its studs without computing them at each painting.
   */
  @Test
  public void testPlanWithManyWalls() throws Exception {
    StringBuilder commands = new StringBuilder();
    for (int i = 0; i < 150; i++) {
      int x = (i % 15) * 420;
      int y = (i / 15) * 330;
      commands.append(commands.length() > 0 ? "," : "").append("{\"action\":\"add_wall\",\"x1\":").append(x).append(",\"y1\":").append(y)
          .append(",\"x2\":").append(i % 2 == 0 ? x + 400 : x).append(",\"y2\":").append(i % 2 == 0 ? y : y + 300)
          .append(",\"thickness\":12,\"height\":250}");
    }
    this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands(), 200);
    assertEquals(150, this.home.getWalls().size());
    run("{\"action\":\"set_plan_preset\",\"studs\":true}");
    PlanComponent plan = SystemsPalette.findPlanComponent((Component)this.homeController.getPlanController().getView());
    plan.setScale(0.25f);
    BufferedImage image = paint(plan);
    save(image, "plan-studs-150-walls.png");
    assertTrue(count(image, 0xDDBE94) > 500);
    HomeWallStuds.Cache cache = (HomeWallStuds.Cache)getSuperField(plan, "wallStudsCache");
    assertEquals(150, cache.getComputedCount());
    long start = System.nanoTime();
    for (int i = 0; i < 10; i++) {
      paint(plan);
    }
    long withStuds = System.nanoTime() - start;
    assertEquals("The members are computed once", 150, cache.getComputedCount());
    run("{\"action\":\"set_plan_preset\",\"studs\":false}");
    start = System.nanoTime();
    for (int i = 0; i < 10; i++) {
      paint(plan);
    }
    long withoutStuds = System.nanoTime() - start;
    System.out.println("Plan of 150 walls painted 10 times: " + withStuds / 1000000 + " ms with studs, "
        + withoutStuds / 1000000 + " ms without");
    assertTrue("With studs " + withStuds / 1000000 + " ms, without " + withoutStuds / 1000000 + " ms",
        withStuds < withoutStuds * 4 + 2000000000L);
    // One wall changes: one wall is computed again
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall(7)) + "\",\"status\":\"as_built\"},"
        + "{\"action\":\"set_plan_preset\",\"studs\":true}");
    paint(plan);
    assertEquals(151, cache.getComputedCount());
  }

  private static Object getSuperField(Object object, String name) throws Exception {
    for (Class<?> type = object.getClass(); type != null; type = type.getSuperclass()) {
      try {
        java.lang.reflect.Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(object);
      } catch (NoSuchFieldException ex) {
        // In a super class
      }
    }
    throw new NoSuchFieldException(name);
  }
}

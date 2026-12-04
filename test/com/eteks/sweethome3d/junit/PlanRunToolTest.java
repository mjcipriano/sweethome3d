/*
 * PlanRunToolTest.java 4 dec. 2026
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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.PlanRunEditor;
import com.eteks.sweethome3d.swing.PlanRunTool;
import com.eteks.sweethome3d.swing.RunPropertiesPanel;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the runs drawn and edited by hand in the plan: the tool of the palette that draws a cable
 * point by point with the real listeners of the plan, a run picked by its line, its handles that
 * move, add and remove its points, its properties, and the run picked by a ray of the 3D view.
 */
public class PlanRunToolTest {
  private Home                         home;
  private UserPreferences              preferences;
  private HomeController               homeController;
  private AssistantCommandExecutor     executor;
  private PlanComponent                plan;
  private SystemsPalette.CommandRunner runner;
  private final List<String>           answers = new ArrayList<String>();
  private final List<HomePieceOfFurniture> shownProperties = new ArrayList<HomePieceOfFurniture>();
  private String                       previousNo3D;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
    this.plan = SystemsPalette.findPlanComponent((Component)this.homeController.getPlanController().getView());
    assertNotNull(this.plan);
    this.plan.setIconsLoadedBeforePainting(true);
    this.runner = new SystemsPalette.CommandRunner() {
        public String run(Map<String, Object> command) {
          Map<String, Object> request = new LinkedHashMap<String, Object>();
          request.put("commands", java.util.Collections.singletonList(command));
          String answer = executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
          answers.add(answer);
          return answer;
        }
      };
    // A room of 5 m x 4 m inside walls 10 cm thick: its top wall goes from (-5, -5) to (505, -5)
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Office\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    // A pixel for a centimeter
    this.plan.setScale(1);
    this.plan.setSize(this.plan.getPreferredSize());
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

  private HomePieceOfFurniture last() {
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private List<HomePieceOfFurniture> getRuns() {
    List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (HomeSystems.isRun(piece)) {
        runs.add(piece);
      }
    }
    return runs;
  }

  private HomeSystems.Run getRun(HomePieceOfFurniture piece) {
    return HomeSystems.getRun(this.home, piece);
  }

  private Wall wall(int index) {
    return new ArrayList<Wall>(this.home.getWalls()).get(index);
  }

  private static Component findNamed(Component component, String name) {
    if (name.equals(component.getName())) {
      return component;
    } else if (component instanceof Container) {
      for (Component child : ((Container)component).getComponents()) {
        Component found = findNamed(child, name);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  // ---- The pointer and the keys of the plan, as the user moves them ----

  private int pixelX(double x) {
    float origin = this.plan.convertXPixelToModel(0);
    float step = this.plan.convertXPixelToModel(1000) - origin;
    return (int)Math.round((x - origin) * 1000 / step);
  }

  private int pixelY(double y) {
    float origin = this.plan.convertYPixelToModel(0);
    float step = this.plan.convertYPixelToModel(1000) - origin;
    return (int)Math.round((y - origin) * 1000 / step);
  }

  private void mouse(int id, double x, double y, int clickCount, int modifiers) {
    this.plan.dispatchEvent(new MouseEvent(this.plan, id, System.currentTimeMillis(),
        (id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_DRAGGED ? InputEvent.BUTTON1_DOWN_MASK : 0) | modifiers,
        pixelX(x), pixelY(y), clickCount, false, id == MouseEvent.MOUSE_MOVED || id == MouseEvent.MOUSE_DRAGGED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1));
  }

  private void move(double x, double y) {
    mouse(MouseEvent.MOUSE_MOVED, x, y, 0, 0);
  }

  private void click(double x, double y) {
    click(x, y, 1, 0);
  }

  private void click(double x, double y, int clickCount, int modifiers) {
    mouse(MouseEvent.MOUSE_MOVED, x, y, 0, modifiers);
    mouse(MouseEvent.MOUSE_PRESSED, x, y, clickCount, modifiers);
    mouse(MouseEvent.MOUSE_RELEASED, x, y, clickCount, modifiers);
  }

  private void drag(double x1, double y1, double x2, double y2) {
    mouse(MouseEvent.MOUSE_MOVED, x1, y1, 0, 0);
    mouse(MouseEvent.MOUSE_PRESSED, x1, y1, 1, 0);
    mouse(MouseEvent.MOUSE_DRAGGED, (x1 + x2) / 2, (y1 + y2) / 2, 0, 0);
    mouse(MouseEvent.MOUSE_DRAGGED, x2, y2, 0, 0);
    mouse(MouseEvent.MOUSE_RELEASED, x2, y2, 1, 0);
  }

  private void key(int keyCode) {
    KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(this.plan,
        new KeyEvent(this.plan, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, keyCode, KeyEvent.CHAR_UNDEFINED));
  }

  private BufferedImage paintPlan() {
    Dimension size = this.plan.getPreferredSize();
    this.plan.setSize(size);
    BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    g2D.setColor(Color.WHITE);
    g2D.fillRect(0, 0, size.width, size.height);
    this.plan.paint(g2D);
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
        if (Math.abs(((rgb >> 16) & 0xFF) - ((color >> 16) & 0xFF)) + Math.abs(((rgb >> 8) & 0xFF) - ((color >> 8) & 0xFF))
            + Math.abs((rgb & 0xFF) - (color & 0xFF)) < 40) {
          count++;
        }
      }
    }
    return count;
  }

  private PlanRunEditor installEditor() {
    PlanRunEditor editor = new PlanRunEditor(this.home, this.plan, this.homeController.getPlanController(), this.runner) {
        @Override
        public void showProperties(HomePieceOfFurniture run) {
          shownProperties.add(run);
        }

        @Override
        protected void showMessage(String message) {
          answers.add("message: " + message);
        }
      };
    this.plan.setItemEditor(editor);
    return editor;
  }

  @Test
  public void testDrawRunWithTheToolOfThePalette() {
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(wall(0)) + "\",\"offset\":355,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"media_panel\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":405,\"side\":\"right\"}");
    HomePieceOfFurniture jack = this.home.getFurniture().get(0);
    HomePieceOfFurniture panel = this.home.getFurniture().get(1);
    assertEquals(350, jack.getX(), 0.5);
    assertEquals(100, panel.getX(), 0.5);
    SystemsPalette palette = new SystemsPalette(null, this.home, this.plan, this.runner);
    palette.showRuns();
    JComboBox systemComboBox = (JComboBox)findNamed(palette.getContentPane(), "runSystem");
    JComboBox sizeComboBox = (JComboBox)findNamed(palette.getContentPane(), "runSize");
    JComboBox placeComboBox = (JComboBox)findNamed(palette.getContentPane(), "runPlace");
    JToggleButton drawButton = (JToggleButton)findNamed(palette.getContentPane(), "drawRun");
    JLabel hint = (JLabel)findNamed(palette.getContentPane(), "runHint");
    // Every system a run may have, with its sizes and where it usually runs
    assertEquals(HomeSystems.getRunSystems().size(), systemComboBox.getItemCount());
    systemComboBox.setSelectedItem("plumbing.supply");
    assertEquals("1/2 in PEX", sizeComboBox.getSelectedItem());
    assertEquals(1, placeComboBox.getSelectedIndex());
    systemComboBox.setSelectedItem("lowvoltage.data");
    assertEquals("Cat6", sizeComboBox.getSelectedItem());
    assertEquals(3, sizeComboBox.getItemCount());
    assertEquals(0, placeComboBox.getSelectedIndex());
    sizeComboBox.setSelectedItem("Cat6A");

    // The tool takes the pointer of the plan
    assertNull(this.plan.getPointerTool());
    drawButton.doClick();
    assertTrue(this.plan.getPointerTool() instanceof PlanRunTool);
    PlanRunTool tool = (PlanRunTool)this.plan.getPointerTool();
    int count = this.home.getFurniture().size();

    // From the jack, down in the room, across, and to the media panel: the clicks are the ones of the plan
    move(jack.getX() + 3, jack.getY() + 2);
    assertTrue(hint.getText(), hint.getText().contains("Click to start the cable at Data outlet " + id(jack)));
    click(jack.getX() + 3, jack.getY() + 2);
    assertEquals(1, tool.getPointCount());
    // A click a little off the vertical is brought at a right angle from the point before
    move(358, 200);
    assertTrue(hint.getText(), hint.getText().contains("Segment 2.05 m"));
    click(358, 200);
    assertEquals(2, tool.getPointCount());
    click(100, 207);
    assertEquals(3, tool.getPointCount());
    // The run ends at the device it reaches
    click(panel.getX() + 2, panel.getY() - 3);
    assertEquals(this.answers.toString(), count + 1, this.home.getFurniture().size());
    assertEquals(0, tool.getPointCount());
    HomePieceOfFurniture piece = last();
    HomeSystems.Run run = getRun(piece);
    assertEquals("lowvoltage.data", run.system);
    assertEquals("Cat6A", run.size);
    assertEquals("as_built", run.status);
    assertSame(jack, run.from);
    assertSame(panel, run.to);
    assertTrue(run.fixed);
    double [] start = HomeSystems.getRunAnchor(this.home, jack, "lowvoltage.data");
    double [] end = HomeSystems.getRunAnchor(this.home, panel, "lowvoltage.data");
    // Up in the wall behind the jack, over the ceiling, and down in the wall to the panel
    assertEquals(6, run.points.length);
    assertEquals(start [0], run.points [0][0], 1.01);
    assertEquals(start [1], run.points [0][1], 1.01);
    assertEquals(start [2], run.points [0][2], 1.01);
    assertEquals(260, run.points [1][2], 1.01);
    assertEquals(350, run.points [2][0], 1.01);
    assertEquals(200, run.points [2][1], 1.01);
    assertEquals(100, run.points [3][0], 1.01);
    assertEquals(200, run.points [3][1], 1.01);
    assertEquals(end [0], run.points [4][0], 1.01);
    assertEquals(260, run.points [4][2], 1.01);
    assertEquals(end [2], run.points [5][2], 1.01);
    assertTrue(hint.getText(), hint.getText().contains("Drew the run " + id(piece)));
    assertFalse(run("{\"action\":\"check_systems\"}").contains("run_detached"));
    // One step for the whole run
    this.homeController.undo();
    assertEquals(count, this.home.getFurniture().size());

    // The keys: Backspace removes the last point, Enter ends the run, Escape gives it up then puts the tool away
    click(200, -3);
    click(200, 100);
    click(300, 104);
    assertEquals(3, tool.getPointCount());
    key(KeyEvent.VK_BACK_SPACE);
    assertEquals(2, tool.getPointCount());
    // With Shift the angle is free
    click(260, 160, 1, InputEvent.SHIFT_DOWN_MASK);
    assertEquals(3, tool.getPointCount());
    key(KeyEvent.VK_ENTER);
    assertEquals(count + 1, this.home.getFurniture().size());
    run = getRun(last());
    assertNull(run.from);
    assertNull(run.to);
    assertEquals(3, run.points.length);
    assertEquals("The first point snapped to the middle of the wall", -5, run.points [0][1], 1.01);
    assertEquals(200, run.points [1][0], 1.01);
    assertEquals(100, run.points [1][1], 1.01);
    assertEquals(260, run.points [2][0], 1.01);
    assertEquals(160, run.points [2][1], 1.01);
    assertEquals(260, run.points [2][2], 1.01);

    // At a height chosen, ended by a double-click
    placeComboBox.setSelectedIndex(2);
    ((javax.swing.JTextField)findNamed(palette.getContentPane(), "runHeight")).setText("45");
    click(50, 300);
    click(150, 300);
    click(150, 350, 1, 0);
    click(150, 350, 2, 0);
    assertEquals(count + 2, this.home.getFurniture().size());
    run = getRun(last());
    assertEquals(3, run.points.length);
    assertEquals(45, run.points [0][2], 1.01);
    assertEquals(350, run.points [2][1], 1.01);

    click(50, 50);
    assertEquals(1, tool.getPointCount());
    key(KeyEvent.VK_ESCAPE);
    assertEquals(0, tool.getPointCount());
    assertSame(tool, this.plan.getPointerTool());
    key(KeyEvent.VK_ESCAPE);
    assertNull(this.plan.getPointerTool());
    assertFalse(drawButton.isSelected());
    assertEquals(count + 2, this.home.getFurniture().size());
    palette.dispose();
  }

  @Test
  public void testRunIsSelectedByItsLine() {
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[50,50,260],[350,50,260],[350,300,260]]}");
    HomePieceOfFurniture piece = last();
    PlanRunEditor editor = installEditor();
    // In the box around the run but far from its line: the room, not the run
    click(150, 200);
    assertFalse(this.home.getSelectedItems().contains(piece));
    // On its line, within a few pixels
    click(200, 52);
    assertEquals(Arrays.asList(new Selectable [] {piece}), this.home.getSelectedItems());
    assertSame(piece, editor.getSelectedRun());
    click(150, 200);
    assertFalse(this.home.getSelectedItems().contains(piece));
    click(349, 180);
    assertEquals(Arrays.asList(new Selectable [] {piece}), this.home.getSelectedItems());
    assertSame(piece, this.homeController.getPlanController().getSelectableItemAt(349, 180));
    assertNull(HomeSystems.getRunAt(this.home, this.home.getSelectedLevel(), 150, 200, 5));
    assertSame(piece, HomeSystems.getRunAt(this.home, this.home.getSelectedLevel(), 200, 53, 5));
    // A run hidden by the preset of the plan isn't picked
    run("{\"action\":\"set_plan_preset\",\"preset\":\"plumbing\"}");
    this.home.setSelectedItems(new ArrayList<Selectable>());
    click(200, 52);
    assertFalse(this.home.getSelectedItems().contains(piece));
    run("{\"action\":\"set_plan_preset\",\"preset\":\"lowvoltage\"}");
    click(200, 52);
    assertTrue(this.home.getSelectedItems().contains(piece));

    // A double-click on its line shows its properties
    click(200, 52, 2, 0);
    try {
      javax.swing.SwingUtilities.invokeAndWait(new Runnable() {
          public void run() {
          }
        });
    } catch (Exception ex) {
      throw new RuntimeException(ex);
    }
    assertEquals(Arrays.asList(new HomePieceOfFurniture [] {piece}), this.shownProperties);
  }

  @Test
  public void testHandlesMoveAddAndRemovePoints() {
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(wall(1)) + "\",\"offset\":305,\"side\":\"right\"},"
        + "{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[50,50,260],[350,50,260],[350,300,260]]}");
    HomePieceOfFurniture jack = this.home.getFurniture().get(0);
    HomePieceOfFurniture piece = last();
    String runId = id(piece);
    PlanRunEditor editor = installEditor();
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {piece}));

    // The handle of the second point dragged to the right: at a right angle from the first one
    drag(350, 50, 420, 57);
    HomeSystems.Run run = getRun(piece);
    assertEquals(this.answers.toString(), 420, run.points [1][0], 1.01);
    assertEquals(50, run.points [1][1], 1.01);
    assertEquals(260, run.points [1][2], 1.01);
    assertEquals(3, run.points.length);
    assertEquals(runId, id(piece));
    assertEquals(Arrays.asList(new Selectable [] {piece}), this.home.getSelectedItems());
    assertEquals(1, editor.getSelectedPoint());
    this.homeController.undo();
    assertEquals(350, getRun(piece).points [1][0], 1.01);

    // A segment dragged gives a point more
    drag(200, 50, 200, 120);
    run = getRun(piece);
    assertEquals(this.answers.toString(), 4, run.points.length);
    assertEquals(200, run.points [1][0], 1.01);
    assertEquals(120, run.points [1][1], 1.01);
    assertEquals(260, run.points [1][2], 1.01);
    assertEquals(350, run.points [2][0], 1.01);
    // Delete removes the point whose handle was clicked last, not the run
    assertEquals(1, editor.getSelectedPoint());
    key(KeyEvent.VK_DELETE);
    run = getRun(piece);
    assertTrue(this.home.getFurniture().contains(piece));
    assertEquals(3, run.points.length);
    assertEquals(350, run.points [1][0], 1.01);
    assertEquals(-1, editor.getSelectedPoint());
    // A handle that is clicked without being dragged changes nothing
    int answerCount = this.answers.size();
    click(350, 50);
    assertEquals(answerCount, this.answers.size());
    assertEquals(1, editor.getSelectedPoint());

    // Its end dragged on a device is attached to it, and taken away it leaves it
    drag(350, 300, jack.getX() - 2, jack.getY() + 1);
    run = getRun(piece);
    assertSame(this.answers.toString(), jack, run.to);
    double [] anchor = HomeSystems.getRunAnchor(this.home, jack, "lowvoltage.data");
    assertEquals(anchor [0], run.points [2][0], 1.01);
    assertEquals(anchor [1], run.points [2][1], 1.01);
    drag(anchor [0], anchor [1], 300, 200);
    run = getRun(piece);
    assertNull(run.to);
    assertEquals(200, run.points [2][1], 1.01);

    // The handles are painted with the selected run
    BufferedImage selected = paintPlan();
    this.home.setSelectedItems(new ArrayList<Selectable>());
    BufferedImage unselected = paintPlan();
    assertTrue(count(selected, 0xFFFFFF) != count(unselected, 0xFFFFFF));

    // Cut in two where the menu of the plan was opened
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {piece}));
    int runs = getRuns().size();
    editor.split(piece, 200, 52);
    assertEquals(this.answers.toString(), runs + 1, getRuns().size());
    assertEquals(2, getRun(piece).points.length);
    assertEquals(200, getRun(piece).points [1][0], 1.6);
    assertEquals(200, getRun(last()).points [0][0], 1.6);
    this.homeController.undo();
    assertEquals(runs, getRuns().size());
  }

  @Test
  public void testMenuOfThePlanGetsTheItemsOfTheSelectedRun() {
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[50,50,260],[350,50,260],[350,300,260]]}");
    HomePieceOfFurniture piece = last();
    JPopupMenu popup = new JPopupMenu();
    popup.add(new JMenuItem("Cut"));
    // The plan of a home has the handles of its runs: the menus of its window gave them to it
    assertTrue(this.plan.getItemEditor() instanceof PlanRunEditor);
    this.plan.setComponentPopupMenu(popup);
    // Nothing of a run selected: the menu as it was
    this.home.setSelectedItems(new ArrayList<Selectable>());
    showPopup(popup);
    assertEquals(1, popup.getComponentCount());
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {piece}));
    showPopup(popup);
    assertEquals(5, popup.getComponentCount());
    assertEquals("Run properties...", ((JMenuItem)popup.getComponent(0)).getText());
    assertEquals("Split the run here", ((JMenuItem)popup.getComponent(1)).getText());
    assertEquals("Remove this point of the run", ((JMenuItem)popup.getComponent(2)).getText());
    assertEquals("Cut", ((JMenuItem)popup.getComponent(4)).getText());
    // And taken away with the selection
    this.home.setSelectedItems(new ArrayList<Selectable>());
    showPopup(popup);
    assertEquals(1, popup.getComponentCount());
  }

  private static void showPopup(JPopupMenu popup) {
    for (PopupMenuListener listener : popup.getPopupMenuListeners()) {
      listener.popupMenuWillBecomeVisible(new PopupMenuEvent(popup));
    }
  }

  @Test
  public void testRunPropertiesPanel() {
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(wall(0)) + "\",\"offset\":355,\"side\":\"right\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"B-7\",\"amps\":15},"
        + "{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[50,50,260],[350,50,260],[350,300,260]],\"status\":\"assumed\"}");
    HomePieceOfFurniture jack = this.home.getFurniture().get(0);
    HomePieceOfFurniture piece = last();
    RunPropertiesPanel panel = new RunPropertiesPanel(this.home, piece, this.runner);
    JComboBox systemComboBox = (JComboBox)findNamed(panel, "system");
    JComboBox sizeComboBox = (JComboBox)findNamed(panel, "size");
    JComboBox statusComboBox = (JComboBox)findNamed(panel, "status");
    JComboBox circuitComboBox = (JComboBox)findNamed(panel, "circuit");
    JComboBox fromComboBox = (JComboBox)findNamed(panel, "from");
    JTable table = (JTable)findNamed(panel, "points");
    JLabel lengthLabel = (JLabel)findNamed(panel, "length");
    assertEquals("lowvoltage.data", systemComboBox.getSelectedItem());
    assertEquals("Cat6", sizeComboBox.getSelectedItem());
    assertEquals(2, statusComboBox.getSelectedIndex());
    assertEquals(3, table.getRowCount());
    assertEquals(350., table.getValueAt(1, 1));
    assertTrue(lengthLabel.getText(), lengthLabel.getText().startsWith("5.50 m"));
    assertEquals("Not attached to a device", fromComboBox.getSelectedItem().toString());
    assertEquals(2, fromComboBox.getItemCount());
    // Nothing changed, nothing to do
    assertNull(panel.getCommand());
    assertNull(panel.apply());

    // An other system shows its sizes
    systemComboBox.setSelectedItem("lowvoltage.coax");
    assertEquals("RG6", sizeComboBox.getSelectedItem());
    sizeComboBox.setSelectedItem("RG6 quad");
    circuitComboBox.setSelectedItem("B-7");
    assertNull(panel.apply());
    HomeSystems.Run run = getRun(piece);
    assertEquals("lowvoltage.coax", run.system);
    assertEquals("RG6 quad", run.size);
    assertEquals("B-7", run.circuit);
    assertEquals("assumed", run.status);
    assertEquals(3, run.points.length);

    // The table of its points: a point changed makes it as built, and the length follows
    panel = new RunPropertiesPanel(this.home, piece, this.runner);
    table = (JTable)findNamed(panel, "points");
    statusComboBox = (JComboBox)findNamed(panel, "status");
    lengthLabel = (JLabel)findNamed(panel, "length");
    table.setValueAt(Double.valueOf(400), 1, 1);
    table.setValueAt(Double.valueOf(400), 2, 1);
    assertEquals(0, statusComboBox.getSelectedIndex());
    assertTrue(lengthLabel.getText(), lengthLabel.getText().startsWith("6.00 m"));
    ((javax.swing.JTextField)findNamed(panel, "height")).setText("270");
    ((javax.swing.JTextField)findNamed(panel, "height")).postActionEvent();
    assertEquals(270., table.getValueAt(0, 3));
    ((JComboBox)findNamed(panel, "from")).setSelectedIndex(1);
    assertNull(panel.apply());
    run = getRun(piece);
    assertEquals(400, run.points [1][0], 0.01);
    assertEquals(270, run.points [2][2], 0.01);
    assertEquals("as_built", run.status);
    assertSame(jack, run.from);
    assertEquals("With the points given, the start stays where the table puts it", 50, run.points [0][0], 0.01);
    assertTrue(run.fixed);
    // One step
    this.homeController.undo();
    run = getRun(piece);
    assertEquals(350, run.points [1][0], 0.01);
    assertEquals("assumed", run.status);
    assertNull(run.from);
  }

  @Test
  public void testPlanDrawsEachSystemWithItsLineAndItsLegend() {
    // Large enough for the lines to keep their color
    this.plan.setScale(3);
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.fiber\",\"points\":[[50,100,260],[450,100,260]]}");
    BufferedImage fiber = paintPlan();
    // The orange of fiber
    assertTrue(String.valueOf(count(fiber, 0xE67E22)), count(fiber, 0xE67E22) > 30);
    assertEquals(0, count(fiber, 0xC2185B));
    run("{\"action\":\"add_run\",\"system\":\"security\",\"points\":[[50,200,260],[450,200,260]]},"
        + "{\"action\":\"add_device\",\"type\":\"keypad\",\"wall\":\"" + id(wall(0)) + "\",\"offset\":200,\"side\":\"right\"}");
    BufferedImage both = paintPlan();
    assertTrue(String.valueOf(count(both, 0xC2185B)), count(both, 0xC2185B) > 30);
    // The legend lists the line of each system that has runs
    int withoutLegend = count(both, 0xE67E22);
    run("{\"action\":\"set_plan_preset\",\"legend\":true}");
    this.plan.systemsChanged();
    BufferedImage legend = paintPlan();
    assertTrue(count(legend, 0xE67E22) + " " + withoutLegend, count(legend, 0xE67E22) > withoutLegend);
    // The low voltage preset keeps them, the electrical one doesn't
    run("{\"action\":\"set_plan_preset\",\"preset\":\"electrical\",\"legend\":false}");
    this.plan.systemsChanged();
    assertEquals(0, count(paintPlan(), 0xE67E22));
    run("{\"action\":\"set_plan_preset\",\"preset\":\"low voltage\"}");
    this.plan.systemsChanged();
    assertTrue(count(paintPlan(), 0xE67E22) > 30);
    assertEquals("lowvoltage", this.home.getProperty(HomeSystems.PRESET_PROPERTY));
    assertTrue(HomeSystems.isShown(last(), "lowvoltage"));
    assertFalse(HomeSystems.isShown(last(), "electrical"));
  }

  @Test
  public void testRunIsPickedByARayOfThe3DView() {
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[100,100,100],[400,100,100]]},"
        + "{\"action\":\"add_run\",\"system\":\"electrical.power\",\"points\":[[100,300,30],[400,300,30]]}");
    HomePieceOfFurniture data = getRuns().get(0);
    HomePieceOfFurniture power = getRuns().get(1);
    double [] eye = {250, 600, 150};
    // Straight at the data cable, then 3 cm beside it at 5 m: within 8 pixels of a view 800 pixels wide
    double tolerance = 8 * 2 * Math.tan(Math.toRadians(63) / 2) / 800;
    assertSame(data, HomeSystems.getRunOnRay(this.home, eye, new double [] {0, -500, -50}, tolerance, Double.POSITIVE_INFINITY));
    assertSame(data, HomeSystems.getRunOnRay(this.home, eye, new double [] {0, -500, -47}, tolerance, Double.POSITIVE_INFINITY));
    assertNull(HomeSystems.getRunOnRay(this.home, eye, new double [] {0, -500, -20}, tolerance, Double.POSITIVE_INFINITY));
    assertSame(power, HomeSystems.getRunOnRay(this.home, eye, new double [] {100, -300, -120}, tolerance, Double.POSITIVE_INFINITY));
    // Behind what hides it, or behind the eye
    assertNull(HomeSystems.getRunOnRay(this.home, eye, new double [] {0, -500, -50}, tolerance, 200));
    assertNull(HomeSystems.getRunOnRay(this.home, eye, new double [] {0, 500, 50}, tolerance, Double.POSITIVE_INFINITY));
    // A layer the 3D view doesn't show isn't picked
    this.home.setProperty(HomeSystems.HIDDEN_IN_3D_PROPERTY, "lowvoltage");
    assertNull(HomeSystems.getRunOnRay(this.home, eye, new double [] {0, -500, -50}, tolerance, Double.POSITIVE_INFINITY));
  }
}

/*
 * CircuitDirectoryTest.java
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

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.CircuitDirectoryPanel;
import com.eteks.sweethome3d.swing.DevicePropertiesPanel;
import com.eteks.sweethome3d.swing.HomeToolsMenus;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.PlanRunEditor;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeCircuits;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the circuits, the panels and the devices changed by hand: the directory of a panel laid out
 * as the card of its door, its circuits added, changed and deleted from its table, a directory typed
 * and entered after its preview, the devices of the plan put on a circuit, the properties of one
 * device and of several ones, the lights of a switch, and the circuit the plan highlights.
 */
public class CircuitDirectoryTest {
  private static final int POWER_COLOR = 0xA93226;

  private Home                          home;
  private UserPreferences               preferences;
  private HomeController                homeController;
  private AssistantCommandExecutor      executor;
  private PlanComponent                 plan;
  private SystemsPalette.CommandsRunner runner;
  private final List<Map<String, Object>> commands = new ArrayList<Map<String, Object>>();
  private List<Wall>                    walls;
  private HomePieceOfFurniture          panel;
  private String                        previousNo3D;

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
    this.runner = new SystemsPalette.CommandsRunner() {
        public String run(Map<String, Object> command) {
          return run(java.util.Collections.singletonList(command));
        }

        public String run(List<Map<String, Object>> runCommands) {
          commands.addAll(runCommands);
          Map<String, Object> request = new LinkedHashMap<String, Object>();
          request.put("commands", new ArrayList<Object>(runCommands));
          return executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
        }
      };
    // A kitchen of 5 m x 4 m with a panel of 12 spaces on its left wall
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Kitchen\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    this.walls = new ArrayList<Wall>(this.home.getWalls());
    run("{\"action\":\"add_panel\",\"wall\":\"" + id(this.walls.get(3)) + "\",\"offset\":100,\"side\":\"right\","
        + "\"label\":\"Main panel\",\"amps\":200,\"spaces\":12}");
    this.panel = this.home.getFurniture().get(0);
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
    String answer = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertFalse(answer, answer.contains("Couldn't"));
    return answer;
  }

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  private HomePieceOfFurniture device(String type, int wall, double offset, String more) {
    run("{\"action\":\"add_device\",\"type\":\"" + type + "\",\"wall\":\"" + id(this.walls.get(wall)) + "\",\"offset\":" + offset
        + ",\"side\":\"right\"" + more + "}");
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private void addCircuits() {
    String panelId = id(this.panel);
    run("{\"action\":\"add_circuit\",\"name\":\"1\",\"panel\":\"" + panelId + "\",\"breaker\":1,\"amps\":20,\"gfci\":true,"
        + "\"description\":\"Kitchen counter\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"B-2\",\"panel\":\"" + panelId + "\",\"breaker\":2,\"amps\":15,\"afci\":true},"
        + "{\"action\":\"add_circuit\",\"name\":\"Range\",\"panel\":\"" + panelId + "\",\"breaker\":\"3/5\",\"amps\":40},"
        + "{\"action\":\"add_circuit\",\"name\":\"Loose\",\"panel\":\"" + panelId + "\",\"amps\":15}");
  }

  private CircuitDirectoryPanel createDirectory() {
    return new CircuitDirectoryPanel(this.home, this.plan, this.runner, null);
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

  /** The index of the first column of the right half of the card. */
  private static final int RIGHT = 9;

  @Test
  public void testDirectoryIsLaidOutAsTheCardOfThePanel() {
    addCircuits();
    HomePieceOfFurniture outlet = device("outlet", 0, 120, ",\"circuit\":\"1\"");
    device("outlet", 0, 300, ",\"circuit\":\"1\",\"load\":1500");
    device("outlet_240", 2, 150, ",\"circuit\":\"Range\"");

    // The model: odd spaces at the left, even ones at the right, up to the spaces of the panel
    List<HomeCircuits.Slot []> rows = HomeCircuits.getDirectory(this.home, this.panel);
    assertEquals(6, rows.size());
    assertEquals(1, rows.get(0) [0].space);
    assertEquals(2, rows.get(0) [1].space);
    assertEquals("1", rows.get(0) [0].circuit.name);
    assertEquals("B-2", rows.get(0) [1].circuit.name);
    // A breaker with two poles is in two spaces of the same side
    assertEquals("Range", rows.get(1) [0].circuit.name);
    assertFalse(rows.get(1) [0].secondPole);
    assertSame(rows.get(1) [0].circuit, rows.get(2) [0].circuit);
    assertTrue(rows.get(2) [0].secondPole);
    assertTrue(rows.get(1) [1].isFree());
    assertTrue(rows.get(5) [1].isFree());
    assertEquals(12, rows.get(5) [1].space);
    // The load of a circuit and the part of its breaker it takes: 180 + 1500 VA of 20 A x 120 V
    HomeCircuits.Circuit counter = rows.get(0) [0].circuit;
    assertEquals(2, counter.deviceCount);
    assertEquals(1680, counter.load, 0.01);
    assertEquals(70, counter.getLoadPercent());
    assertFalse(counter.isOverloaded());
    assertEquals("GFCI", counter.getProtection());
    HomeCircuits.Circuit range = rows.get(1) [0].circuit;
    assertEquals(2, range.poles);
    assertEquals(240, range.voltage, 0);
    assertEquals(5000, range.load, 0.01);
    assertEquals(52, range.getLoadPercent());
    assertEquals(1, HomeCircuits.getCircuitsWithoutSpace(this.home, this.panel).size());
    assertTrue(HomeCircuits.isOnCircuit(this.home, outlet, "1"));
    assertTrue(HomeCircuits.isOnCircuit(this.home, this.panel, "1"));
    assertFalse(HomeCircuits.isOnCircuit(this.home, outlet, "Range"));

    // The table of the dialog box shows the same card, and a last row for the circuit that has no space
    CircuitDirectoryPanel directory = createDirectory();
    JTable table = directory.getTable();
    assertEquals(17, table.getColumnCount());
    assertEquals(7, table.getRowCount());
    assertEquals("1", table.getValueAt(0, 0));
    assertEquals("1", table.getValueAt(0, 1));
    assertEquals("Kitchen counter", table.getValueAt(0, 2));
    assertEquals("20 A", table.getValueAt(0, 3));
    assertEquals("1", table.getValueAt(0, 4));
    assertEquals("GFCI", table.getValueAt(0, 5));
    assertEquals("2", table.getValueAt(0, 6));
    assertEquals("1680 VA   70 %", table.getValueAt(0, 7));
    assertEquals("2", table.getValueAt(0, RIGHT));
    assertEquals("B-2", table.getValueAt(0, RIGHT + 1));
    assertEquals("AFCI", table.getValueAt(0, RIGHT + 5));
    assertEquals("Range", table.getValueAt(1, 1));
    assertEquals("(2-pole 3/5)", table.getValueAt(1, 2));
    assertEquals("2", table.getValueAt(1, 4));
    assertEquals("5", table.getValueAt(2, 0));
    assertEquals("Range", table.getValueAt(2, 1));
    assertEquals("4", table.getValueAt(1, RIGHT));
    assertEquals("free", table.getValueAt(1, RIGHT + 1));
    assertEquals("", table.getValueAt(1, RIGHT + 3));
    assertEquals("-", table.getValueAt(6, 0));
    assertEquals("Loose", table.getValueAt(6, 1));
    String summary = ((JLabel)findNamed(directory, "summary")).getText();
    assertTrue(summary, summary.contains("4 circuits") && summary.contains("4 of 12 spaces used") && summary.contains("6680 VA"));
    assertFalse(summary, summary.contains("over 80"));

    // A circuit over 80 % of its breaker is told
    run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"load\":900}");
    directory.refresh();
    assertEquals("2400 VA   100 %", table.getValueAt(0, 7));
    assertTrue(HomeCircuits.getCircuit(this.home, "1").isOverloaded());
    summary = ((JLabel)findNamed(directory, "summary")).getText();
    assertTrue(summary, summary.contains("1 over 80 %"));
    // The card as a text, its two halves in line
    String text = directory.getDirectoryText();
    assertTrue(text, text.contains("    1  Kitchen counter [1]"));
    assertTrue(text, text.contains("   |       2  B-2"));
    assertTrue(text, text.contains("12 spaces, 4 used, 8 free"));
  }

  @Test
  public void testCircuitsAreAddedChangedAndDeletedInTheTable() {
    addCircuits();
    CircuitDirectoryPanel directory = createDirectory();
    JTable table = directory.getTable();
    int count = HomeCircuits.getCircuits(this.home).size();

    // Typing in the description of a free space adds a circuit named by its space
    assertTrue(table.isCellEditable(1, RIGHT + 2));
    assertFalse(table.isCellEditable(1, RIGHT + 3));
    table.setValueAt("Dishwasher", 1, RIGHT + 2);
    assertEquals(count + 1, HomeCircuits.getCircuits(this.home).size());
    HomeCircuits.Circuit added = HomeCircuits.getCircuit(this.home, "4");
    assertNotNull(added);
    assertEquals("Dishwasher", added.description);
    assertEquals(4, added.spaces [0]);
    assertEquals(id(this.panel), id(findPiece(added.panelId)));
    assertEquals("add_circuit", this.commands.get(this.commands.size() - 1).get("action"));
    assertEquals("4", table.getValueAt(1, RIGHT + 1));
    assertEquals("Dishwasher", table.getValueAt(1, RIGHT + 2));
    assertEquals("4", directory.getSelectedCircuit().name);
    // Edit > Undo takes it back
    this.homeController.undo();
    assertNull(HomeCircuits.getCircuit(this.home, "4"));
    this.homeController.redo();
    directory.refresh();
    assertNotNull(HomeCircuits.getCircuit(this.home, "4"));

    // Its cells change it: its name, its amperes, its protection
    table.setValueAt("DW", 1, RIGHT + 1);
    assertNull(HomeCircuits.getCircuit(this.home, "4"));
    assertNotNull(HomeCircuits.getCircuit(this.home, "DW"));
    table.setValueAt("20", 1, RIGHT + 3);
    assertEquals(20, HomeCircuits.getCircuit(this.home, "DW").amps, 0);
    assertEquals("20 A", table.getValueAt(1, RIGHT + 3));
    table.setValueAt("AFCI/GFCI", 1, RIGHT + 5);
    assertTrue(HomeCircuits.getCircuit(this.home, "DW").afci);
    assertTrue(HomeCircuits.getCircuit(this.home, "DW").gfci);
    table.setValueAt("GFCI", 1, RIGHT + 5);
    assertFalse(HomeCircuits.getCircuit(this.home, "DW").afci);
    // Two poles take the space under it, at the same side
    table.setValueAt("2", 1, RIGHT + 4);
    HomeCircuits.Circuit twoPoles = HomeCircuits.getCircuit(this.home, "DW");
    assertEquals(2, twoPoles.poles);
    assertTrue(Arrays.equals(new int [] {4, 6}, twoPoles.spaces));
    assertEquals("DW", table.getValueAt(2, RIGHT + 1));
    table.setValueAt("1", 1, RIGHT + 4);
    assertTrue(Arrays.equals(new int [] {4}, HomeCircuits.getCircuit(this.home, "DW").spaces));
    assertEquals("free", table.getValueAt(2, RIGHT + 1));
    // A circuit can't take a second pole in a space that is used
    int commandCount = this.commands.size();
    table.setValueAt("2", 0, 4);
    assertEquals(commandCount, this.commands.size());
    assertTrue(directory.getStatus(), directory.getStatus().contains("space 3"));
    assertEquals(1, HomeCircuits.getCircuit(this.home, "1").poles);
    // Its space moves it in the card
    table.setValueAt("8", 1, RIGHT);
    assertEquals(8, HomeCircuits.getCircuit(this.home, "DW").spaces [0]);
    assertEquals("DW", table.getValueAt(3, RIGHT + 1));
    // The circuit without space gets one
    table.setValueAt("7", 6, 0);
    assertEquals(7, HomeCircuits.getCircuit(this.home, "Loose").spaces [0]);
    assertEquals(6, table.getRowCount());
    assertEquals("Loose", table.getValueAt(3, 1));
    // A name that is taken is refused, and told
    table.setValueAt("Range", 3, RIGHT + 1);
    assertNotNull(HomeCircuits.getCircuit(this.home, "DW"));
    assertTrue(directory.getStatus(), directory.getStatus().startsWith("Couldn't"));

    // The button deletes the selected circuit, and Undo brings it back
    directory.selectCircuit("DW");
    assertEquals(8, directory.getSelectedSpace());
    JButton deleteButton = (JButton)findNamed(directory, "deleteCircuit");
    assertTrue(deleteButton.isEnabled());
    deleteButton.doClick();
    assertNull(HomeCircuits.getCircuit(this.home, "DW"));
    assertEquals("free", table.getValueAt(3, RIGHT + 1));
    this.homeController.undo();
    assertNotNull(HomeCircuits.getCircuit(this.home, "DW"));
    // A free space has nothing to delete
    directory.refresh();
    directory.selectSpace(10);
    assertNull(directory.getSelectedCircuit());
    assertFalse(deleteButton.isEnabled());
  }

  private HomePieceOfFurniture findPiece(String pieceId) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getId().equals(pieceId)) {
        return piece;
      }
    }
    return null;
  }

  @Test
  public void testDirectoryIsImportedAfterItsPreview() {
    addCircuits();
    // The lines of a directory as they are typed
    List<String> problems = new ArrayList<String>();
    List<Map<String, Object>> entries = HomeCircuits.parseDirectory(
        "1  Kitchen counter 20A\n2/4 Heat upstairs 40 A\n#7: Bedroom 2\n9 - Garage door - 15\n11 spare\n"
        + "12\tDryer 30 amps\t13 Bath (GFCI) 20\nnot a line", problems);
    assertEquals(6, entries.size());
    assertEquals(Integer.valueOf(1), entries.get(0).get("breaker"));
    assertEquals("Kitchen counter", entries.get(0).get("label"));
    assertEquals(Integer.valueOf(20), entries.get(0).get("amps"));
    assertEquals("2/4", entries.get(1).get("breaker"));
    assertEquals("Heat upstairs", entries.get(1).get("label"));
    assertEquals(Integer.valueOf(40), entries.get(1).get("amps"));
    // The 2 of a bedroom isn't its amperes
    assertEquals("Bedroom 2", entries.get(2).get("label"));
    assertNull(entries.get(2).get("amps"));
    assertEquals("Garage door", entries.get(3).get("label"));
    assertEquals(Integer.valueOf(15), entries.get(3).get("amps"));
    assertEquals("Dryer", entries.get(4).get("label"));
    assertEquals(Integer.valueOf(30), entries.get(4).get("amps"));
    assertEquals(Integer.valueOf(13), entries.get(5).get("breaker"));
    assertEquals("Bath (GFCI)", entries.get(5).get("label"));
    assertEquals(1, problems.size());
    assertTrue(problems.get(0), problems.get(0).contains("not a line"));
    // Or the entries of the command
    entries = HomeCircuits.parseDirectory("[{\"breaker\":25,\"label\":\"up bath & hall\",\"amps\":15}]", problems);
    assertEquals(1, entries.size());
    assertEquals("up bath & hall", entries.get(0).get("label"));

    HomePieceOfFurniture outlet = device("outlet", 0, 120, "");
    CircuitDirectoryPanel directory = createDirectory();
    String text = "1  Kitchen counter and island 20A\n8  Kitchen outlets 20A\n10/12  Dryer 30A";
    int count = HomeCircuits.getCircuits(this.home).size();
    // The preview tells what would be added and changed, and changes nothing
    String preview = directory.previewImport(text, true);
    assertTrue(preview, preview.contains("2 circuits would be added and 1 changed"));
    assertTrue(preview, preview.contains("Nothing was changed"));
    assertFalse(preview, preview.contains("R#"));
    assertEquals(count, HomeCircuits.getCircuits(this.home).size());
    assertEquals("Kitchen counter", HomeCircuits.getCircuit(this.home, "1").description);
    assertNull(HomeSystems.getCircuit(outlet));
    assertEquals(Boolean.TRUE, this.commands.get(this.commands.size() - 1).get("dry_run"));
    preview = directory.previewImport("no line here", false);
    assertTrue(preview, preview.startsWith("No line could be read"));

    // Applied, the circuits are entered in the panel shown, and the devices of the rooms named put on them
    assertTrue(directory.applyImport(text, true));
    assertEquals(count + 2, HomeCircuits.getCircuits(this.home).size());
    assertEquals("Kitchen counter and island", HomeCircuits.getCircuit(this.home, "1").description);
    HomeCircuits.Circuit dryer = HomeCircuits.getCircuit(this.home, "10/12");
    assertNotNull(dryer);
    assertEquals(2, dryer.poles);
    assertEquals(30, dryer.amps, 0);
    assertNotNull(HomeSystems.getCircuit(outlet));
    assertEquals("Dryer  (2-pole 10/12)", directory.getTable().getValueAt(4, RIGHT + 2));
    // As one change
    this.homeController.undo();
    assertEquals(count, HomeCircuits.getCircuits(this.home).size());
    assertNull(HomeSystems.getCircuit(outlet));

    // The form of the dialog box: Apply shows the preview first, and enters the lines the second time
    directory.refresh();
    CircuitDirectoryPanel.ImportForm form = directory.createImportForm();
    form.setText(text);
    assertFalse(form.apply());
    assertTrue(form.getPreview(), form.getPreview().contains("2 circuits would be added and 1 changed"));
    assertTrue(form.getPreview(), form.getPreview().endsWith("Apply again to enter these circuits."));
    assertEquals(count, HomeCircuits.getCircuits(this.home).size());
    assertTrue(form.apply());
    assertEquals(count + 2, HomeCircuits.getCircuits(this.home).size());
    // A text that changed is shown again before it is entered
    form.setText(text + "\n9  Hall 15A");
    assertFalse(form.apply());
    assertEquals(count + 2, HomeCircuits.getCircuits(this.home).size());
  }

  @Test
  public void testSelectedDevicesAreAssignedAndCircuitIsRouted() {
    addCircuits();
    HomePieceOfFurniture outlet1 = device("outlet", 0, 120, ",\"circuit\":\"1\"");
    HomePieceOfFurniture outlet2 = device("outlet", 0, 300, "");
    HomePieceOfFurniture outlet3 = device("outlet", 1, 200, "");
    CircuitDirectoryPanel directory = createDirectory();
    JButton assignButton = (JButton)findNamed(directory, "assignDevices");
    JButton routeButton = (JButton)findNamed(directory, "routeCircuit");
    assertFalse(assignButton.isEnabled());
    assertFalse(routeButton.isEnabled());

    // Choosing a circuit selects its devices and highlights it in the plan
    directory.selectCircuit("1");
    assertEquals(Arrays.asList(new Selectable [] {outlet1}), this.home.getSelectedItems());
    assertEquals("1", this.plan.getHighlightedCircuit());
    assertEquals("1", ((JComboBox)findNamed(directory, "highlight")).getSelectedItem());
    assertFalse(assignButton.isEnabled());
    assertTrue(routeButton.isEnabled());
    // The devices selected in the plan then go on it
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {outlet1, outlet2, outlet3, this.panel}));
    assertTrue(assignButton.isEnabled());
    assertEquals("Assign the 2 selected devices", assignButton.getText());
    assignButton.doClick();
    assertEquals("1", HomeSystems.getCircuit(outlet2));
    assertEquals("1", HomeSystems.getCircuit(outlet3));
    assertNull(HomeSystems.getCircuit(this.panel));
    assertEquals("3", directory.getTable().getValueAt(0, 6));
    assertEquals("1", directory.getSelectedCircuit().name);
    assertFalse(assignButton.isEnabled());
    this.homeController.undo();
    assertNull(HomeSystems.getCircuit(outlet2));
    this.homeController.redo();

    // Its cables from the panel
    directory.refresh();
    directory.selectCircuit("1");
    assertEquals(0, HomeCircuits.getRuns(this.home, "1").size());
    routeButton.doClick();
    assertEquals("route_circuit", this.commands.get(this.commands.size() - 1).get("action"));
    assertEquals(3, HomeCircuits.getRuns(this.home, "1").size());
    assertTrue(this.home.getSelectedItems().containsAll(HomeCircuits.getRuns(this.home, "1")));

    // "No circuit" ends the highlight, and so does a deleted circuit
    JComboBox highlightComboBox = (JComboBox)findNamed(directory, "highlight");
    highlightComboBox.setSelectedIndex(0);
    assertNull(this.plan.getHighlightedCircuit());
    highlightComboBox.setSelectedItem("B-2");
    assertEquals("B-2", this.plan.getHighlightedCircuit());
    directory.selectCircuit("B-2");
    directory.deleteCircuit();
    assertNull(this.plan.getHighlightedCircuit());
    assertEquals(0, highlightComboBox.getSelectedIndex());
  }

  @Test
  public void testDevicePropertiesChangeOneDevice() {
    addCircuits();
    HomePieceOfFurniture outlet = device("outlet", 0, 120, ",\"circuit\":\"1\"");
    Wall topWall = this.walls.get(0);
    DevicePropertiesPanel panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(outlet), this.runner);
    // What it shows
    assertTrue(((JLabel)findNamed(panel, "type")).getText().contains("Outlet"));
    assertEquals("Outlet", ((JTextField)findNamed(panel, "name")).getText());
    assertTrue(((JComboBox)findNamed(panel, "wall")).getSelectedItem().toString().startsWith(id(topWall) + " "));
    assertEquals("right", ((JComboBox)findNamed(panel, "side")).getSelectedItem());
    assertEquals("120", ((JTextField)findNamed(panel, "offset")).getText());
    assertEquals("30", ((JTextField)findNamed(panel, "height")).getText());
    assertEquals("white", ((JComboBox)findNamed(panel, "plate")).getSelectedItem());
    assertEquals("1", ((JComboBox)findNamed(panel, "circuit")).getSelectedItem());
    assertEquals("", ((JTextField)findNamed(panel, "load")).getText());
    // What only a switch or a panel has isn't shown
    assertNull(findNamed(panel, "controls"));
    assertNull(findNamed(panel, "amps"));
    // Nothing changed: no command
    assertTrue(panel.getCommands().isEmpty());
    assertNull(panel.apply());

    // The distance from the other end of the wall is the same place
    JComboBox fromComboBox = (JComboBox)findNamed(panel, "from");
    fromComboBox.setSelectedItem("end");
    assertEquals(String.valueOf(Math.round(topWall.getLength() - 120)), ((JTextField)findNamed(panel, "offset")).getText());
    assertTrue(panel.getCommands().isEmpty());
    ((JTextField)findNamed(panel, "offset")).setText("100");
    ((JTextField)findNamed(panel, "name")).setText("Counter outlet");
    ((JTextField)findNamed(panel, "height")).setText("110");
    ((JComboBox)findNamed(panel, "plate")).setSelectedItem("brass");
    ((JSpinner)findNamed(panel, "gang")).setValue(Integer.valueOf(2));
    ((JComboBox)findNamed(panel, "circuit")).setSelectedItem("B-2");
    ((JTextField)findNamed(panel, "load")).setText("1200");
    ((JComboBox)findNamed(panel, "gfci")).setSelectedIndex(1);
    ((JComboBox)findNamed(panel, "status")).setSelectedItem("As built: seen or measured");
    ((JTextField)findNamed(panel, "source")).setText("photo 12");
    ((javax.swing.JTextArea)findNamed(panel, "notes")).setText("Behind the toaster");
    List<Map<String, Object>> deviceCommands = panel.getCommands();
    assertEquals(1, deviceCommands.size());
    assertEquals("modify_device", deviceCommands.get(0).get("action"));
    assertEquals("end", deviceCommands.get(0).get("from"));
    assertNull(panel.apply());
    HomeSystems.Device device = HomeSystems.getDevice(this.home, outlet);
    assertEquals("Counter outlet", outlet.getName());
    assertEquals(topWall.getLength() - 100, device.offset, 0.1);
    assertEquals(110, device.height, 0.1);
    assertEquals("brass", device.plate);
    assertEquals(2, device.gang);
    assertEquals("B-2", device.circuit);
    assertEquals(1200, device.load.doubleValue(), 0);
    assertEquals("true", device.gfci);
    assertEquals("as_built", device.status);
    assertEquals("photo 12", device.source);
    assertEquals("Behind the toaster", device.notes);
    // One change to undo
    this.homeController.undo();
    device = HomeSystems.getDevice(this.home, outlet);
    assertEquals("Outlet", outlet.getName());
    assertEquals(120, device.offset, 0.1);
    assertEquals("1", device.circuit);
    assertNull(device.load);
    this.homeController.redo();

    // An empty load gives back the usual one, and a new circuit is added with the change
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(outlet), this.runner);
    assertEquals("1200", ((JTextField)findNamed(panel, "load")).getText());
    ((JTextField)findNamed(panel, "load")).setText("");
    panel.setNewCircuit("C-9", 20, this.panel, "Counter");
    assertEquals("C-9", ((JComboBox)findNamed(panel, "circuit")).getSelectedItem());
    deviceCommands = panel.getCommands();
    assertEquals(2, deviceCommands.size());
    assertEquals("add_circuit", deviceCommands.get(0).get("action"));
    assertNull(panel.apply());
    assertNull(HomeSystems.getDevice(this.home, outlet).load);
    assertEquals("C-9", HomeSystems.getCircuit(outlet));
    assertEquals(20, HomeCircuits.getCircuit(this.home, "C-9").amps, 0);
    this.homeController.undo();
    assertNull(HomeCircuits.getCircuit(this.home, "C-9"));
    assertEquals("B-2", HomeSystems.getCircuit(outlet));

    // What isn't a number is told and changes nothing
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(outlet), this.runner);
    ((JTextField)findNamed(panel, "height")).setText("high");
    assertEquals("The height is a number of centimeters.", panel.apply());

    // A panel: its main breaker and its spaces
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(this.panel), this.runner);
    assertEquals("200", ((JTextField)findNamed(panel, "amps")).getText());
    assertEquals("12", ((JTextField)findNamed(panel, "spaces")).getText());
    ((JTextField)findNamed(panel, "spaces")).setText("24");
    assertNull(panel.apply());
    assertEquals(24, HomeCircuits.getPanelSpaces(this.panel));
    assertEquals(12, HomeCircuits.getDirectory(this.home, this.panel).size());
  }

  @Test
  public void testDevicePropertiesChangeSeveralDevicesAndTheLightsOfASwitch() {
    addCircuits();
    HomePieceOfFurniture outlet1 = device("outlet", 0, 120, ",\"circuit\":\"1\"");
    HomePieceOfFurniture outlet2 = device("outlet", 0, 300, ",\"circuit\":\"B-2\",\"plate\":\"ivory\"");
    HomePieceOfFurniture swtch = device("switch", 2, 420, "");
    run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":250,\"y\":200},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":120,\"y\":200}");
    HomePieceOfFurniture light1 = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    HomePieceOfFurniture light2 = this.home.getFurniture().get(this.home.getFurniture().size() - 1);

    // Several devices: what they share, each field unchanged until it is chosen
    DevicePropertiesPanel panel = DevicePropertiesPanel.createPanel(this.home, this.preferences,
        Arrays.asList(outlet1, outlet2, swtch), this.runner);
    assertNull(findNamed(panel, "name"));
    assertNull(findNamed(panel, "load"));
    assertEquals("(unchanged)", ((JComboBox)findNamed(panel, "circuit")).getSelectedItem());
    assertEquals("(unchanged)", ((JComboBox)findNamed(panel, "plate")).getSelectedItem());
    assertEquals("", ((JTextField)findNamed(panel, "height")).getText());
    assertTrue(panel.getCommands().isEmpty());
    ((JComboBox)findNamed(panel, "circuit")).setSelectedItem("Range");
    ((JComboBox)findNamed(panel, "plate")).setSelectedItem("black");
    ((JComboBox)findNamed(panel, "status")).setSelectedItem("Proposed: to be done");
    ((JTextField)findNamed(panel, "height")).setText("115");
    List<Map<String, Object>> deviceCommands = panel.getCommands();
    assertEquals(1, deviceCommands.size());
    assertEquals(3, ((List<?>)deviceCommands.get(0).get("ids")).size());
    assertNull(panel.apply());
    for (HomePieceOfFurniture piece : new HomePieceOfFurniture [] {outlet1, outlet2, swtch}) {
      HomeSystems.Device device = HomeSystems.getDevice(this.home, piece);
      assertEquals("Range", device.circuit);
      assertEquals("black", device.plate);
      assertEquals("proposed", device.status);
      assertEquals(115, device.height, 0.1);
    }
    this.homeController.undo();
    assertEquals("1", HomeSystems.getCircuit(outlet1));
    assertEquals("ivory", HomeSystems.getDevice(this.home, outlet2).plate);
    assertNull(HomeSystems.getCircuit(swtch));
    // Two devices with the same values show them
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(outlet1, outlet2), this.runner);
    assertEquals("30", ((JTextField)findNamed(panel, "height")).getText());

    // A switch selected with lights: the button gives them to it
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(swtch, light1, light2), this.runner);
    assertEquals("Switch", ((JTextField)findNamed(panel, "name")).getText());
    assertTrue(panel.getControlled().isEmpty());
    JButton addSelectedButton = (JButton)findNamed(panel, "addSelectedLights");
    assertEquals("Add the 2 lights selected in the plan", addSelectedButton.getText());
    addSelectedButton.doClick();
    assertEquals(Arrays.asList(light1, light2), panel.getControlled());
    assertFalse(addSelectedButton.isEnabled());
    ((JCheckBox)findNamed(panel, "on")).setSelected(true);
    deviceCommands = panel.getCommands();
    assertEquals(2, deviceCommands.size());
    assertEquals("set_device_state", deviceCommands.get(1).get("action"));
    assertNull(panel.apply());
    assertEquals(Arrays.asList(light1, light2), HomeSystems.getControlled(this.home, swtch));
    assertTrue(HomeSystems.getDevice(this.home, swtch).on);

    // Alone, its list removes a light and its combo box adds one
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(swtch), this.runner);
    assertEquals(2, panel.getControlled().size());
    assertTrue(((JCheckBox)findNamed(panel, "on")).isSelected());
    ((javax.swing.JList)findNamed(panel, "controls")).setSelectedIndex(0);
    ((JButton)findNamed(panel, "removeLight")).doClick();
    assertEquals(Arrays.asList(light2), panel.getControlled());
    JComboBox lightComboBox = (JComboBox)findNamed(panel, "light");
    assertEquals(1, lightComboBox.getItemCount());
    assertNull(panel.apply());
    assertEquals(Arrays.asList(light2), HomeSystems.getControlled(this.home, swtch));
    this.homeController.undo();
    assertEquals(2, HomeSystems.getControlled(this.home, swtch).size());
    panel = DevicePropertiesPanel.createPanel(this.home, this.preferences, Arrays.asList(swtch), this.runner);
    ((javax.swing.JList)findNamed(panel, "controls")).setSelectedIndices(new int [] {0, 1});
    ((JButton)findNamed(panel, "removeLight")).doClick();
    lightComboBox = (JComboBox)findNamed(panel, "light");
    assertEquals(2, lightComboBox.getItemCount());
    lightComboBox.setSelectedIndex(1);
    ((JButton)findNamed(panel, "addLight")).doClick();
    assertEquals(Arrays.asList(light2), panel.getControlled());
    assertNull(panel.apply());
    assertEquals(Arrays.asList(light2), HomeSystems.getControlled(this.home, swtch));
  }

  @Test
  public void testPanelIsPlacedOnceWithThePalette() {
    SystemsPalette palette = new SystemsPalette(null, this.home, this.plan, this.runner);
    final int [] placed = {0};
    int count = this.home.getFurniture().size();
    // As "Add a panel..." of the directory asks: its amperes and its spaces, then one click on a wall
    Map<String, Object> options = new LinkedHashMap<String, Object>();
    options.put("label", "Subpanel");
    options.put("amps", Integer.valueOf(100));
    options.put("spaces", Integer.valueOf(20));
    assertNull(this.plan.getPointerTool());
    palette.placeOnce("panel", options, new Runnable() {
        public void run() {
          placed [0]++;
        }
      });
    PlanComponent.PointerTool tool = this.plan.getPointerTool();
    assertNotNull(tool);
    tool.pointerMoved(300, 8);
    tool.pointerPressed(300, 8);
    assertEquals(count + 1, this.home.getFurniture().size());
    HomePieceOfFurniture subpanel = this.home.getFurniture().get(count);
    assertEquals("panel", HomeSystems.getTypeName(subpanel));
    assertEquals("Subpanel", subpanel.getName());
    assertEquals(100, HomeCircuits.getPanelAmps(subpanel));
    assertEquals(20, HomeCircuits.getPanelSpaces(subpanel));
    assertEquals(300, subpanel.getX(), 1);
    // The pointer is given back after that one
    assertEquals(1, placed [0]);
    assertNull(this.plan.getPointerTool());
    assertEquals(2, HomeCircuits.getPanels(this.home).size());
    // With two panels, a circuit typed in a space is named after the letter of its panel
    CircuitDirectoryPanel directory = createDirectory();
    directory.setPanel(subpanel);
    assertSame(subpanel, directory.getPanel());
    assertEquals(10, directory.getTable().getRowCount());
    assertTrue(directory.addCircuit(3, null, "Garage"));
    HomeCircuits.Circuit circuit = HomeCircuits.getCircuit(this.home, "B-3");
    assertNotNull(circuit);
    assertEquals(subpanel.getId(), circuit.panelId);
    assertEquals(1, HomeCircuits.getCircuits(this.home, subpanel).size());
    assertEquals(0, HomeCircuits.getCircuits(this.home, this.panel).size());
    palette.dispose();
  }

  // ---- The plan ----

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
   * Returns the count of pixels close to a color in a part of an image given in centimeters of the plan.
   */
  private int count(BufferedImage image, double x1, double y1, double x2, double y2, int color, int tolerance) {
    int count = 0;
    for (int y = pixelY(y1); y <= pixelY(y2); y++) {
      for (int x = pixelX(x1); x <= pixelX(x2); x++) {
        int rgb = image.getRGB(x, y);
        if (Math.abs(((rgb >> 16) & 0xFF) - ((color >> 16) & 0xFF)) + Math.abs(((rgb >> 8) & 0xFF) - ((color >> 8) & 0xFF))
            + Math.abs((rgb & 0xFF) - (color & 0xFF)) < tolerance) {
          count++;
        }
      }
    }
    return count;
  }

  @Test
  public void testPlanHighlightsACircuitAndDimsTheOtherSystems() {
    addCircuits();
    HomePieceOfFurniture outlet1 = device("outlet", 0, 250, ",\"circuit\":\"1\"");
    HomePieceOfFurniture outlet2 = device("outlet", 2, 250, ",\"circuit\":\"B-2\"");
    // A cable of each circuit, across the room where nothing else is drawn
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"circuit\":\"1\",\"points\":[[100,100,230],[400,100,230]]},"
        + "{\"action\":\"add_run\",\"system\":\"electrical.power\",\"circuit\":\"B-2\",\"points\":[[100,300,230],[400,300,230]]}");
    this.home.setSelectedItems(new ArrayList<Selectable>());
    assertNull(this.plan.getHighlightedCircuit());
    BufferedImage usual = paintPlan();
    int cable1 = count(usual, 150, 95, 350, 105, POWER_COLOR, 40);
    int cable2 = count(usual, 150, 295, 350, 305, POWER_COLOR, 40);
    assertTrue("Cable of the circuit 1: " + cable1, cable1 > 150);
    assertTrue("Cable of the circuit B-2: " + cable2, cable2 > 150);
    assertEquals(0, count(usual, 150, 90, 350, 110, 0xE8B93A, 60));

    // Highlighted, the cable of the circuit keeps its color over a halo, and the other one is dimmed
    final List<Object> changes = new ArrayList<Object>();
    this.plan.addPropertyChangeListener("highlightedCircuit", new java.beans.PropertyChangeListener() {
        public void propertyChange(java.beans.PropertyChangeEvent ev) {
          changes.add(ev.getNewValue());
        }
      });
    this.plan.setHighlightedCircuit("1");
    assertEquals("1", this.plan.getHighlightedCircuit());
    BufferedImage highlighted = paintPlan();
    assertTrue(count(highlighted, 150, 95, 350, 105, POWER_COLOR, 40) > 150);
    assertEquals("The cable of an other circuit is dimmed", 0, count(highlighted, 150, 295, 350, 305, POWER_COLOR, 40));
    int halo = count(highlighted, 150, 90, 350, 110, 0xE8B93A, 60);
    assertTrue("Halo of the cable: " + halo, halo > 500);
    assertEquals(0, count(highlighted, 150, 290, 350, 310, 0xE8B93A, 60));
    // The same for the devices: a halo around the outlet of the circuit, none around the other one
    assertTrue(count(highlighted, 235, 0, 265, 30, 0xE8B93A, 60) > 100);
    assertEquals(0, count(highlighted, 235, 370, 265, 400, 0xE8B93A, 60));
    assertTrue(count(usual, 235, 370, 265, 400, POWER_COLOR, 60) > count(highlighted, 235, 370, 265, 400, POWER_COLOR, 60));
    // It is a state of the view: nothing is kept in the properties of the home
    for (String property : this.home.getPropertyNames()) {
      assertFalse(property, property.toLowerCase().contains("highlight"));
    }

    // Escape in the plan ends it
    KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(this.plan,
        new KeyEvent(this.plan, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED));
    assertNull(this.plan.getHighlightedCircuit());
    assertEquals(Arrays.asList(new Object [] {"1", null}), changes);
    BufferedImage ended = paintPlan();
    assertEquals(cable2, count(ended, 150, 295, 350, 305, POWER_COLOR, 40));
    assertEquals(0, count(ended, 150, 90, 350, 110, 0xE8B93A, 60));
    assertEquals("1", HomeSystems.getCircuit(outlet1));
    assertEquals("B-2", HomeSystems.getCircuit(outlet2));
  }

  private static JMenuItem findItem(JMenu menu, String text) {
    for (Component item : menu.getMenuComponents()) {
      if (item instanceof JMenuItem && ((JMenuItem)item).getText().startsWith(text)) {
        return (JMenuItem)item;
      }
    }
    return null;
  }

  @Test
  public void testMenuOfTheBuildingSystemsAndDoubleClickOnADevice() {
    addCircuits();
    HomePieceOfFurniture outlet = device("outlet", 0, 250, ",\"circuit\":\"1\"");
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"circuit\":\"1\",\"points\":[[100,100,230],[400,100,230]]}");
    HomePieceOfFurniture cable = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    JMenu menu = new HomeToolsMenus(this.plan, this.home, this.preferences, this.homeController).createSymbolsMenu();
    // Devices, runs, studs, circuits, what the plan shows, then checks and schedules, each group apart
    List<String> groups = new ArrayList<String>();
    StringBuilder group = new StringBuilder();
    for (Component item : menu.getMenuComponents()) {
      if (item instanceof JPopupMenu.Separator) {
        groups.add(group.toString());
        group.setLength(0);
      } else {
        JMenuItem menuItem = (JMenuItem)item;
        group.append(menuItem.getText()).append('|');
        // Each one tells what it does
        assertNotNull(menuItem.getText(), menuItem.getToolTipText());
        assertTrue(menuItem.getText(), menuItem.getToolTipText().length() > 20);
      }
    }
    groups.add(group.toString());
    assertEquals(groups.toString(), 6, groups.size());
    assertTrue(groups.get(0), groups.get(0).startsWith("Device palette...|") && groups.get(0).endsWith("Device properties...|"));
    assertTrue(groups.get(1), groups.get(1).startsWith("Draw a run...|"));
    assertTrue(groups.get(2), groups.get(2).startsWith("Studs in the plan|"));
    assertEquals("Circuits and panels...|Highlight the circuit of the selected device|", groups.get(3));
    assertTrue(groups.get(4), groups.get(4).startsWith("Plan preset|"));
    assertTrue(groups.get(5), groups.get(5).startsWith("Check the systems|"));

    // The circuit of the selected device, highlighted with what is on it selected
    JMenuItem highlightItem = findItem(menu, "Highlight the circuit");
    this.home.setSelectedItems(Arrays.asList(new Selectable [] {outlet}));
    highlightItem.doClick();
    assertEquals("1", this.plan.getHighlightedCircuit());
    assertEquals(2, this.home.getSelectedItems().size());
    assertTrue(this.home.getSelectedItems().contains(cable));
    // Without a circuit selected, the item ends it
    this.home.setSelectedItems(new ArrayList<Selectable>());
    highlightItem.doClick();
    assertNull(this.plan.getHighlightedCircuit());

    // A double click on a device goes to its own properties, not to the ones of a piece of furniture
    assertTrue(this.plan.getItemEditor() instanceof PlanRunEditor);
    final List<List<HomePieceOfFurniture>> shown = new ArrayList<List<HomePieceOfFurniture>>();
    PlanRunEditor editor = (PlanRunEditor)this.plan.getItemEditor();
    editor.setDeviceListener(new PlanRunEditor.DeviceListener() {
        public void showProperties(List<HomePieceOfFurniture> devices) {
          shown.add(devices);
        }
      });
    mouse(MouseEvent.MOUSE_MOVED, outlet.getX(), outlet.getY(), 0);
    mouse(MouseEvent.MOUSE_PRESSED, outlet.getX(), outlet.getY(), 1);
    mouse(MouseEvent.MOUSE_RELEASED, outlet.getX(), outlet.getY(), 1);
    assertEquals(Arrays.asList(new Selectable [] {outlet}), this.home.getSelectedItems());
    mouse(MouseEvent.MOUSE_PRESSED, outlet.getX(), outlet.getY(), 2);
    mouse(MouseEvent.MOUSE_RELEASED, outlet.getX(), outlet.getY(), 2);
    try {
      java.awt.EventQueue.invokeAndWait(new Runnable() {
          public void run() {
          }
        });
    } catch (Exception ex) {
      throw new RuntimeException(ex);
    }
    assertEquals(1, shown.size());
    assertEquals(Arrays.asList(outlet), shown.get(0));
    // Not beside it, and not on a piece that isn't a device
    assertFalse(editor.pointerPressed(outlet.getX() + 150, outlet.getY() + 150, 2, false));
  }

  private void mouse(int id, double x, double y, int clickCount) {
    this.plan.dispatchEvent(new MouseEvent(this.plan, id, System.currentTimeMillis(),
        id == MouseEvent.MOUSE_PRESSED ? InputEvent.BUTTON1_DOWN_MASK : 0, pixelX(x), pixelY(y), clickCount, false,
        id == MouseEvent.MOUSE_MOVED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1));
  }
}

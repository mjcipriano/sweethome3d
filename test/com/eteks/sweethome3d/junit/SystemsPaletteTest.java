/*
 * SystemsPaletteTest.java 3 dec. 2026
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.JToggleButton;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the palette of the devices of the building systems and what the plan draws of them: a device
 * placed on a wall at a click, the pointer taken by the tool, the presets of the plan, the switch
 * legs and the legend.
 */
public class SystemsPaletteTest {
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private String                   previousNo3D;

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

  @SuppressWarnings("unchecked")
  private static <T> T find(Component component, Class<T> type) {
    if (type.isInstance(component)) {
      return (T)component;
    } else if (component instanceof Container) {
      for (Component child : ((Container)component).getComponents()) {
        T found = find(child, type);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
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

  private List<HomePieceOfFurniture> getDevices(String type) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (type.equals(piece.getProperty("symbolType"))) {
        devices.add(piece);
      }
    }
    return devices;
  }

  /**
   * Returns the count of pixels of a plan painted in the red of the electrical devices.
   */
  private static int countRedPixels(PlanComponent plan) {
    Dimension size = plan.getPreferredSize();
    plan.setSize(size);
    BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    g2D.setColor(Color.WHITE);
    g2D.fillRect(0, 0, size.width, size.height);
    plan.paint(g2D);
    g2D.dispose();
    int count = 0;
    for (int y = 0; y < size.height; y++) {
      for (int x = 0; x < size.width; x++) {
        int rgb = image.getRGB(x, y);
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        if (red > 140 && green < 90 && blue < 80) {
          count++;
        }
      }
    }
    return count;
  }

  @Test
  public void testPaletteClickToPlaceAndPlanPresets() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Master Bedroom\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":-5}");
    Wall top = new ArrayList<Wall>(this.home.getWalls()).get(0);
    HomePieceOfFurniture door = this.home.getFurniture().get(0);
    PlanComponent plan = SystemsPalette.findPlanComponent((Component)this.homeController.getPlanController().getView());
    assertNotNull(plan);
    plan.setIconsLoadedBeforePainting(true);
    plan.setSize(plan.getPreferredSize());
    final List<String> answers = new ArrayList<String>();
    SystemsPalette palette = new SystemsPalette(null, this.home, plan, new SystemsPalette.CommandRunner() {
        public String run(Map<String, Object> command) {
          Map<String, Object> request = new LinkedHashMap<String, Object>();
          request.put("commands", java.util.Collections.singletonList(command));
          String answer = executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
          answers.add(answer);
          return answer;
        }
      });
    JList list = find(palette.getContentPane(), JList.class);
    JTextField searchField = find(palette.getContentPane(), JTextField.class);
    JToggleButton placeButton = find(palette.getContentPane(), JToggleButton.class);
    // Every type under the title of its system
    assertTrue(list.getModel().getSize() > HomeSystems.getDeviceTypes().size());
    assertEquals("Electrical: power", list.getModel().getElementAt(0));
    searchField.setText("gfci");
    assertEquals(2, list.getModel().getSize());
    assertEquals("gfci_outlet", ((HomeSystems.DeviceType)list.getSelectedValue()).name);

    // The tool takes the pointer of the plan, and a click places the device on the wall under it
    assertNull(plan.getPointerTool());
    placeButton.doClick();
    PlanComponent.PointerTool tool = plan.getPointerTool();
    assertNotNull(tool);
    tool.pointerMoved(300, 14);
    tool.pointerPressed(300, 14);
    assertEquals(answers.toString(), 1, getDevices("gfci_outlet").size());
    HomePieceOfFurniture outlet = getDevices("gfci_outlet").get(0);
    assertEquals(300f, outlet.getX(), 0.01f);
    assertEquals(6f, outlet.getY(), 0.01f);
    assertNotNull(outlet.getProperty("deviceHost"));
    assertEquals("as_built", outlet.getProperty("deviceStatus"));
    // Far from any wall, nothing is placed
    tool.pointerPressed(250, 200);
    assertEquals(1, getDevices("gfci_outlet").size());
    // A mouse press in the plan goes to the tool, not to the selection of the plan
    this.home.setSelectedItems(new ArrayList<com.eteks.sweethome3d.model.Selectable>());
    plan.dispatchEvent(new MouseEvent(plan, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(), MouseEvent.BUTTON1_DOWN_MASK,
        5, 5, 1, false, MouseEvent.BUTTON1));
    plan.dispatchEvent(new MouseEvent(plan, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0, 5, 5, 1, false, MouseEvent.BUTTON1));
    assertTrue(this.home.getSelectedItems().size() <= 1);
    // The preview is painted with the plan
    tool.pointerMoved(200, 386);
    assertTrue(countRedPixels(plan) > 0);

    // A switch snaps to the latch side of the door
    searchField.setText("switch");
    assertEquals("switch", ((HomeSystems.DeviceType)list.getSelectedValue()).name);
    tool = plan.getPointerTool();
    assertNotNull(tool);
    tool.pointerPressed(door.getX() + 60, 12);
    assertEquals(answers.toString(), 1, getDevices("switch").size());
    assertEquals(45 + 9 + 15, getDevices("switch").get(0).getX() - door.getX(), 0.5f);
    JLabel status = (JLabel)findNamed(palette.getContentPane(), "status");
    assertNotNull(status);
    assertTrue(status.getText(), status.getText().contains("Placed the electrical symbol"));
    placeButton.doClick();
    assertNull(plan.getPointerTool());
    palette.dispose();

    // The plan presets: the devices of a trade, none of them, and the switch legs
    run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":250,\"y\":200},"
        + "{\"action\":\"add_device\",\"type\":\"supply_stub\",\"wall\":\"" + id(top) + "\",\"offset\":400}");
    HomePieceOfFurniture light = getDevices("ceiling_light").get(0);
    int withoutLeg = countRedPixels(plan);
    String summary = run("{\"action\":\"connect\",\"switches\":[\"" + id(getDevices("switch").get(0)) + "\"],\"lights\":[\"" + id(light) + "\"]}");
    plan.systemsChanged();
    int withLeg = countRedPixels(plan);
    assertTrue(summary + " " + withoutLeg + " " + withLeg, withLeg > withoutLeg + 20);
    assertEquals(1, HomeSystems.getControlled(this.home, getDevices("switch").get(0)).size());
    summary = run("{\"action\":\"set_plan_preset\",\"preset\":\"architectural\"}");
    assertTrue(summary, summary.contains("the plan shows no device"));
    assertEquals("architectural", this.home.getProperty(HomeSystems.PRESET_PROPERTY));
    // Nothing of the devices is left, but a few pixels of what the plan draws in a color close to theirs
    int withoutDevices = countRedPixels(plan);
    assertTrue(String.valueOf(withoutDevices), withoutDevices < 10);
    summary = run("{\"action\":\"set_plan_preset\",\"preset\":\"plumbing\"}");
    assertTrue(summary, countRedPixels(plan) < 10);
    summary = run("{\"action\":\"set_plan_preset\",\"preset\":\"electrical\",\"legend\":true}");
    assertTrue(summary, summary.contains("the legend of the devices is drawn"));
    // The legend makes the plan wider and repeats the symbols
    assertTrue(countRedPixels(plan) > withLeg);
    this.homeController.undo();
    assertEquals("plumbing", this.home.getProperty(HomeSystems.PRESET_PROPERTY));
    assertNull(this.home.getProperty(HomeSystems.LEGEND_PROPERTY));
    summary = run("{\"action\":\"set_plan_preset\",\"preset\":\"none\"}");
    assertNull(this.home.getProperty(HomeSystems.PRESET_PROPERTY));
    summary = run("{\"action\":\"set_plan_preset\",\"preset\":\"sideways\"}");
    assertTrue(summary, summary.contains("\"preset\" is one of architectural, electrical, lowvoltage, plumbing, hvac, everything"));
    Level level = this.home.getSelectedLevel();
    assertTrue(HomeSystems.isShown(light, "electrical") && !HomeSystems.isShown(light, "plumbing") && level == null);
  }
}

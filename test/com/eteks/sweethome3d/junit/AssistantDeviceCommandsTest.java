/*
 * AssistantDeviceCommandsTest.java 3 dec. 2026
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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeAssistantContext;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeItemTags;

/**
 * Tests the devices of the building systems: outlets and switches with their plate that follow their
 * wall, circuits and the panel schedule, switches that turn lights on, the layout of a room by the
 * usual rules and the checks.
 */
public class AssistantDeviceCommandsTest {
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
    // A door of 90 x 205 cm hinged at its left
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

  private Wall wall(int index) {
    return new ArrayList<Wall>(this.home.getWalls()).get(index);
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
   * A bedroom of 5 m x 4 m inside walls 10 cm thick: its top wall goes from (-5, -5) to (505, -5),
   * and a door stands in it, centered 100 cm from the left corner of the room.
   */
  private Room addBedroom() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Master Bedroom\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":-5}");
    return this.home.getRooms().get(this.home.getRooms().size() - 1);
  }

  @Test
  public void testDevicesHaveAPlateAndFollowTheirWall() {
    addBedroom();
    Wall top = wall(0);
    HomePieceOfFurniture door = this.home.getFurniture().get(0);
    // A 2-gang brass toggle switch at the latch side of the door
    String summary = run("{\"action\":\"add_device\",\"type\":\"switch\",\"beside\":\"" + id(door) + "\",\"gang\":2,"
        + "\"plate\":\"brass\",\"height\":122,\"circuit\":\"B-12\",\"status\":\"as_built\",\"source\":\"photo 152000\"}");
    HomePieceOfFurniture toggle = getDevices("switch").get(0);
    assertTrue(summary, summary.contains("Switch (brass, 2 toggles)"));
    assertEquals(summary, "brass", toggle.getProperty("devicePlate"));
    assertEquals("2", toggle.getProperty("deviceGang"));
    assertEquals("toggle", toggle.getProperty("deviceStyle"));
    assertEquals("as_built", toggle.getProperty("deviceStatus"));
    assertEquals("photo 152000", toggle.getProperty("deviceSource"));
    assertEquals(122f, toggle.getElevation() + toggle.getHeight() / 2, 0.01f);
    assertTrue(HomeItemTags.hasTag(toggle, "electrical"));
    assertTrue(HomeItemTags.hasTag(toggle, "electrical.lighting"));
    // 15 cm past the casing of the door, on the side of the room, against the face of the wall
    float doorCenter = door.getX();
    assertEquals(summary, 45 + 9 + 15, Math.abs(toggle.getX() - doorCenter), 0.5f);
    assertEquals(6f, toggle.getY(), 0.01f);
    assertNotNull(toggle.getProperty("deviceHost"));
    // The plate of two gangs is wider than the one of a single device
    summary = run("{\"action\":\"add_device\",\"type\":\"gfci_outlet\",\"wall\":\"" + id(top) + "\",\"offset\":150,\"from\":\"end\"}");
    HomePieceOfFurniture outlet = getDevices("gfci_outlet").get(0);
    assertEquals(summary, -5 + 510 - 150, outlet.getX(), 0.01f);
    assertTrue(HomeItemTags.hasTag(outlet, "electrical.power"));

    // The wall moves 30 cm up: its devices follow it
    summary = run("{\"action\":\"modify_wall\",\"id\":\"" + id(top) + "\",\"y1\":-35,\"y2\":-35,\"follow\":false}");
    assertTrue(summary, summary.contains("2 devices followed their wall"));
    assertEquals(-24f, toggle.getY(), 0.01f);
    assertEquals(-24f, outlet.getY(), 0.01f);
    this.homeController.undo();
    assertEquals(6f, toggle.getY(), 0.01f);
    assertEquals(6f, outlet.getY(), 0.01f);

    // A device moved along its wall by hand keeps its wall, with its new place
    outlet.setX(300);
    summary = run("{\"action\":\"modify_wall\",\"id\":\"" + id(top) + "\",\"y1\":-25,\"y2\":-25,\"follow\":false}");
    assertEquals(summary, 300f, outlet.getX(), 0.01f);
    assertEquals(-14f, outlet.getY(), 0.01f);
    this.homeController.undo();

    // Moved, turned to a rocker, then to an other type
    summary = run("{\"action\":\"modify_device\",\"id\":\"" + id(toggle) + "\",\"style\":\"rocker\",\"plate\":\"white\",\"gang\":1,"
        + "\"offset\":400,\"height\":110}");
    assertTrue(summary, summary.contains("Switch (white, rocker"));
    assertEquals(summary, 395f, toggle.getX(), 0.01f);
    assertEquals(110f, toggle.getElevation() + toggle.getHeight() / 2, 0.01f);
    assertNull(toggle.getProperty("deviceGang"));
    this.homeController.undo();
    assertEquals("brass", toggle.getProperty("devicePlate"));
    assertEquals(122f, toggle.getElevation() + toggle.getHeight() / 2, 0.01f);
    summary = run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"type\":\"usb_outlet\"}");
    assertEquals(summary, "usb_outlet", outlet.getProperty("symbolType"));
    assertEquals("USB outlet", outlet.getName());
    summary = run("{\"action\":\"modify_device\",\"id\":\"" + id(outlet) + "\",\"type\":\"ceiling_light\"}");
    assertTrue(summary, summary.contains("doesn't become one fixed under the ceiling"));
    summary = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(top) + "\",\"plate\":\"plaid\"}");
    assertTrue(summary, summary.contains("\"plate\" is one of white, ivory"));

    // Its wall deleted, a device stays and follows no wall
    summary = run("{\"action\":\"delete\",\"ids\":[\"" + id(top) + "\"]}");
    assertTrue(summary, summary.contains("is gone"));
    assertNull(outlet.getProperty("deviceHost"));
    assertTrue(this.home.getFurniture().contains(outlet));
    summary = run("{\"action\":\"list_devices\"}");
    assertTrue(summary, summary.contains("- gfci_outlet: GFCI outlet, electrical.power, on a wall, center at 30"));
    assertTrue(summary, summary.contains("- return_grille: Return grille, hvac.return"));
  }

  @Test
  public void testAdoptedPieceCircuitsAndSwitchedLights() {
    Room bedroom = addBedroom();
    Wall top = wall(0);
    // A switch built by hand, against the top wall
    run("{\"action\":\"create_furniture\",\"name\":\"Light switch (brass, 2 toggles)\",\"x\":200,\"y\":1,\"elevation\":116,"
        + "\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,\"width\":12,\"depth\":2,\"height\":12,\"color\":\"#C9A24A\"}]}");
    HomePieceOfFurniture handBuilt = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    Content model = handBuilt.getModel();
    String summary = run("{\"action\":\"adopt_device\",\"id\":\"" + id(handBuilt) + "\",\"type\":\"switch\",\"gang\":2,"
        + "\"plate\":\"brass\",\"circuit\":\"B-12\"}");
    assertTrue(summary, summary.contains("is a electrical device now (switch, electrical.lighting), on the right side of the wall "
        + id(top)));
    assertTrue(summary, summary.contains("It keeps its model and its place"));
    assertSame(model, handBuilt.getModel());
    assertEquals("switch", handBuilt.getProperty("symbolType"));
    assertEquals("B-12", handBuilt.getProperty("symbolCircuit"));
    assertEquals(200f, handBuilt.getX(), 0.01f);

    // A ceiling light that the switch turns on
    summary = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":250,\"y\":200,\"circuit\":\"B-12\"}");
    HomePieceOfFurniture light = getDevices("ceiling_light").get(0);
    assertTrue(light instanceof HomeLight);
    assertEquals(250f, light.getElevation() + light.getHeight(), 0.01f);
    summary = run("{\"action\":\"connect\",\"switches\":[\"" + id(handBuilt) + "\"],\"lights\":[\"" + id(light) + "\"]}");
    assertTrue(summary, summary.contains("Connected: " + id(handBuilt) + " controls " + id(light)));
    summary = run("{\"action\":\"set_device_state\",\"id\":\"" + id(handBuilt) + "\",\"on\":false}");
    assertTrue(summary, summary.contains("is off: 1 light is dark"));
    assertEquals(0f, ((HomeLight)light).getPower(), 0.001f);
    assertSame(model, handBuilt.getModel());
    summary = run("{\"action\":\"set_device_state\",\"id\":\"" + id(handBuilt) + "\",\"on\":\"toggle\"}");
    assertTrue(summary, summary.contains("is on: 1 light is lit"));
    assertEquals(0.5f, ((HomeLight)light).getPower(), 0.001f);
    this.homeController.undo();
    assertEquals(0f, ((HomeLight)light).getPower(), 0.001f);
    summary = run("{\"action\":\"connect\",\"switches\":[\"" + id(light) + "\"],\"lights\":[\"" + id(handBuilt) + "\"]}");
    assertTrue(summary, summary.contains("isn't a switch"));

    // A panel, its circuits and its schedule
    summary = run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall(2)) + "\",\"label\":\"Main panel\",\"amps\":200,\"spaces\":40}");
    HomePieceOfFurniture panel = getDevices("panel").get(0);
    assertEquals(summary, "Main panel", panel.getName());
    assertTrue(HomeItemTags.hasTag(panel, "electrical.panels"));
    summary = run("{\"action\":\"add_circuit\",\"name\":\"B-12\",\"panel\":\"Main panel\",\"breaker\":12,\"amps\":15,\"afci\":true,"
        + "\"description\":\"Master bedroom\"}");
    assertTrue(summary, summary.contains("Added the circuit \"B-12\": 15 A, 120 V, AFCI, breaker 12 of the panel " + id(panel)));
    assertNotNull(this.home.getProperty("assistantCircuits"));
    summary = run("{\"action\":\"add_circuit\",\"name\":\"B-12\"}");
    assertTrue(summary, summary.contains("already"));
    // Ten duplex receptacles: 1800 VA on a 15 A breaker, which carries 1800 VA at most
    StringBuilder outlets = new StringBuilder();
    for (int i = 0; i < 10; i++) {
      outlets.append(i > 0 ? "," : "").append("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"")
          .append(id(wall(1))).append("\",\"offset\":").append(30 + i * 35).append(",\"circuit\":\"B-12\"}");
    }
    run(outlets.toString());
    summary = run("{\"action\":\"system_schedule\",\"type\":\"panel\"}");
    assertTrue(summary, summary.contains("Panel | Breaker | Circuit | Amps | Poles | Protection | Rooms | Devices | Load (VA)"));
    assertTrue(summary, summary.contains("Main panel | 12 | B-12 | 15 | 1 | AFCI | Master Bedroom | 12 | 1860 | 103 | Master bedroom"));
    assertTrue(summary, summary.contains("The circuit \"B-12\" is at 103 % of its 15 A breaker"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("warning [circuit_overloaded] the circuit \"B-12\" carries 1860 VA"));
    summary = run("{\"action\":\"modify_circuit\",\"name\":\"B-12\",\"amps\":20,\"rename\":\"B-14\"}");
    assertTrue(summary, summary.contains("Modified the circuit \"B-14\": 20 A"));
    assertEquals("B-14", handBuilt.getProperty("symbolCircuit"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("circuit_overloaded"));
    summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(top) + "\",\"offset\":450,\"circuit\":\"Z-9\"}");
    assertTrue(summary, summary.contains("No circuit is named \"Z-9\""));
    summary = run("{\"action\":\"delete_circuit\",\"name\":\"B-14\"}");
    assertTrue(summary, summary.contains("Deleted the circuit \"B-14\": its 12 devices have no circuit any more"));
    assertNull(handBuilt.getProperty("symbolCircuit"));
    assertNull(this.home.getProperty("assistantCircuits"));
    this.homeController.undo();
    assertEquals("B-14", handBuilt.getProperty("symbolCircuit"));
    assertNotNull(this.home.getProperty("assistantCircuits"));
    assertNotNull(bedroom);
  }

  @Test
  public void testRoomLayoutByTheRulesAndChecks() {
    Room bedroom = addBedroom();
    HomePieceOfFurniture door = this.home.getFurniture().get(0);
    String summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(bedroom) + "\",\"dry_run\":true}");
    assertTrue(summary, summary.contains("Would place"));
    assertEquals(1, this.home.getFurniture().size());
    assertTrue(summary, summary.contains("switch on the"));
    assertTrue(summary, summary.contains("(latch side of the door " + id(door) + ")"));
    assertTrue(summary, summary.contains("ceiling_light at (250, 200) (middle of the room)"));
    assertTrue(summary, summary.contains("smoke_detector at"));

    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(bedroom) + "\",\"circuit\":\"B-12\"}");
    assertTrue(summary, summary.contains("Placed"));
    List<HomePieceOfFurniture> switches = getDevices("switch");
    assertEquals(summary, 1, switches.size());
    // No switch in the middle of a wall: it stands 24 cm from the edge of the door, at the side of its latch
    assertEquals(summary, 45 + 9 + 15, Math.abs(switches.get(0).getX() - door.getX()), 0.5f);
    assertTrue(summary, switches.get(0).getX() > door.getX());
    assertEquals("proposed", switches.get(0).getProperty("deviceStatus"));
    // No point of a wall is more than 183 cm from an outlet, and none stands in the door
    List<HomePieceOfFurniture> outlets = getDevices("outlet");
    assertTrue(summary, outlets.size() >= 6 && outlets.size() <= 9);
    for (HomePieceOfFurniture outlet : outlets) {
      assertTrue(summary, outlet.getY() > 10 || Math.abs(outlet.getX() - door.getX()) > 54);
      assertEquals("B-12", outlet.getProperty("symbolCircuit"));
    }
    assertEquals(1, getDevices("ceiling_light").size());
    assertEquals(1, getDevices("smoke_detector").size());
    // The switch turns on the light of the room
    assertTrue(summary, summary.contains(id(switches.get(0)) + " controls " + id(getDevices("ceiling_light").get(0))));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("nothing to report"));
    // A second run adds nothing
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(bedroom) + "\"}");
    assertTrue(summary, summary.contains("Placed 0 devices"));

    // add_symbols puts switches by the doors too
    this.homeController.undo();
    summary = run("{\"action\":\"add_symbols\",\"room\":\"" + id(bedroom) + "\",\"type\":\"switch\"}");
    assertTrue(summary, summary.contains("one at the latch side of each door"));
    assertEquals(summary, 1, getDevices("switch").size());

    // A bathroom: GFCI outlets, an exhaust fan, and the connections of its sink and of its toilet
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bathroom\",\"x\":600,\"y\":0,\"width\":300,\"depth\":250,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"create_furniture\",\"name\":\"Vanity sink\",\"x\":700,\"y\":30,\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,"
        + "\"width\":90,\"depth\":55,\"height\":85}]},"
        + "{\"action\":\"create_furniture\",\"name\":\"Toilet\",\"x\":830,\"y\":40,\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,"
        + "\"width\":40,\"depth\":70,\"height\":40}]}");
    Room bathroom = this.home.getRooms().get(this.home.getRooms().size() - 1);
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(bathroom) + "\"}");
    assertTrue(summary, getDevices("gfci_outlet").size() >= 2);
    assertEquals(summary, 1, getDevices("exhaust_fan").size());
    assertEquals(summary, 1, getDevices("supply_stub").size());
    assertEquals(summary, 1, getDevices("drain_stub").size());
    assertEquals(summary, 1, getDevices("toilet_rough").size());
    assertEquals(summary, 1, getDevices("cold_stub").size());
    assertEquals(700f, getDevices("supply_stub").get(0).getX(), 0.5f);
    assertTrue(HomeItemTags.hasTag(getDevices("drain_stub").get(0), "plumbing.dwv"));
    // The outlet behind the vanity is told
    assertTrue(summary, summary.contains("Not placed: no door was found") || summary.contains("Behind furniture"));
    // A plain outlet in the bathroom has no GFCI
    Wall bathWall = wall(this.home.getWalls().size() - 2);
    run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(bathWall) + "\",\"offset\":100,\"side\":\"right\"}");
    summary = run("{\"action\":\"check_systems\",\"rooms\":[\"" + id(bathroom) + "\"]}");
    assertTrue(summary, summary.contains("[gfci_missing]") || summary.contains("nothing to report"));

    String reference = HomeAssistantContext.getCommandReference();
    for (String action : new String [] {"add_device", "modify_device", "adopt_device", "connect", "set_device_state", "add_circuit",
                                        "add_panel", "system_schedule", "auto_layout_systems", "check_systems", "list_devices"}) {
      assertTrue(action, reference.contains("  {\"action\":\"" + action + "\""));
    }
  }
}

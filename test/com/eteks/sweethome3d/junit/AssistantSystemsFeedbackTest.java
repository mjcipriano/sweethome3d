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
public class AssistantSystemsFeedbackTest {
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
    // A window of 120 x 120 cm, 90 cm above the floor
    this.preferences.getFurnitureCatalog().add(new com.eteks.sweethome3d.model.FurnitureCategory("Test openings"),
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow(null, "Zz window", null, dummy, dummy, 120, 10, 120, 90, true,
            1, 0, new com.eteks.sweethome3d.model.Sash [0], null, null, true, null, null));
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

  private HomePieceOfFurniture last() {
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private static String box(String name, double x, double y, double elevation, double width, double depth, double height) {
    return "{\"action\":\"create_furniture\",\"name\":\"" + name + "\",\"x\":" + x + ",\"y\":" + y + ",\"elevation\":" + elevation
        + ",\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,\"width\":" + width + ",\"depth\":" + depth + ",\"height\":" + height + "}]}";
  }

  /**
   * A device of a wall given by a point joins the wall beside that point (#311, 1).
   */
  @Test
  public void testDeviceAtAPointJoinsItsWall() {
    addBedroom();
    Wall top = wall(0);
    String summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":212,\"y\":14,\"height\":35}");
    HomePieceOfFurniture outlet = getDevices("outlet").get(0);
    assertTrue(summary, summary.contains("side of the wall " + id(top) + ", the wall the closest to (212, 14)"));
    assertTrue(summary, summary.contains("which it follows"));
    assertNotNull(summary, outlet.getProperty("deviceHost"));
    assertTrue(outlet.getProperty("deviceHost"), outlet.getProperty("deviceHost").startsWith(top.getId() + ";right;217.0;"));
    // Against the face of the wall, turned to the room
    assertEquals(212f, outlet.getX(), 0.01f);
    assertEquals(6f, outlet.getY(), 0.01f);
    assertEquals(35f, outlet.getElevation() + outlet.getHeight() / 2, 0.01f);
    HomePieceOfFurniture onWall = null;
    run("{\"action\":\"add_device\",\"type\":\"usb_outlet\",\"wall\":\"" + id(top) + "\",\"offset\":300,\"side\":\"right\"}");
    onWall = getDevices("usb_outlet").get(0);
    assertEquals(onWall.getAngle(), outlet.getAngle(), 0.001f);
    // It moves with its wall
    summary = run("{\"action\":\"modify_wall\",\"id\":\"" + id(top) + "\",\"y1\":-35,\"y2\":-35,\"follow\":false}");
    assertEquals(summary, -24f, outlet.getY(), 0.01f);
    this.homeController.undo();
    // The outer face of the wall is as close as the inner one
    summary = run("{\"action\":\"add_device\",\"type\":\"hose_bib\",\"x\":400,\"y\":-25}");
    assertTrue(summary, summary.contains("on the left side of the wall " + id(top)));
    assertEquals(summary, -16f, getDevices("hose_bib").get(0).getY(), 0.01f);

    // No wall in reach: an error that tells what to give, and "free" for a device on no wall
    int count = this.home.getFurniture().size();
    summary = run("{\"action\":\"add_device\",\"type\":\"switch\",\"x\":250,\"y\":200}");
    assertTrue(summary, summary.contains("no straight wall has a face at less than 30 cm from (250, 200)"));
    assertTrue(summary, summary.contains("\"free\":true"));
    assertEquals(count, this.home.getFurniture().size());
    summary = run("{\"action\":\"add_device\",\"type\":\"switch\",\"x\":250,\"y\":200,\"free\":true}");
    assertTrue(summary, summary.contains("at (250, 200), on no wall: it follows none"));
    assertNull(getDevices("switch").get(0).getProperty("deviceHost"));
    // Beside a wall and free all the same
    summary = run("{\"action\":\"add_device\",\"type\":\"thermostat\",\"x\":212,\"y\":14,\"free\":true}");
    assertNull(summary, getDevices("thermostat").get(0).getProperty("deviceHost"));
    assertEquals(14f, getDevices("thermostat").get(0).getY(), 0.01f);
  }

  /**
   * A device of a ceiling hangs under the ceiling of its room, and a device outdoors goes under the floor (#311, 2 and 3).
   */
  @Test
  public void testCeilingOfTheRoomAndHeightsOutdoors() {
    Room bedroom = addBedroom();
    Wall top = wall(0);
    // The level is 250 cm high, the ceiling of the room 220 cm
    String summary = run("{\"action\":\"modify_room\",\"id\":\"" + id(bedroom) + "\",\"ceiling_height\":220},"
        + "{\"action\":\"add_device\",\"type\":\"recessed_light\",\"x\":250,\"y\":200}");
    HomePieceOfFurniture light = getDevices("recessed_light").get(0);
    assertEquals(summary, 220f, light.getElevation() + light.getHeight(), 0.01f);
    assertTrue(summary, summary.contains("its top 220 cm above the floor, the ceiling of " + id(bedroom) + " \"Master Bedroom\""));
    // A vaulted room
    summary = run("{\"action\":\"modify_room\",\"id\":\"" + id(bedroom) + "\",\"ceiling_height\":530},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_register\",\"x\":100,\"y\":300}");
    HomePieceOfFurniture register = getDevices("ceiling_register").get(0);
    assertEquals(summary, 530f, register.getElevation() + register.getHeight(), 0.01f);
    // Out of the rooms: the height of the level, and it is told
    summary = run("{\"action\":\"add_device\",\"type\":\"smoke_detector\",\"x\":900,\"y\":900}");
    assertEquals(summary, 250f, getDevices("smoke_detector").get(0).getElevation() + getDevices("smoke_detector").get(0).getHeight(), 0.01f);
    assertTrue(summary, summary.contains("the height of the level"));
    // An explicit height wins
    summary = run("{\"action\":\"add_device\",\"type\":\"exhaust_fan\",\"x\":300,\"y\":300,\"height\":240}");
    assertEquals(summary, 240f, getDevices("exhaust_fan").get(0).getElevation() + getDevices("exhaust_fan").get(0).getHeight(), 0.01f);

    // Outdoors, over a ground lower than the floor: a hose bib 30 cm under the floor of the level
    summary = run("{\"action\":\"add_device\",\"type\":\"hose_bib\",\"wall\":\"" + id(top) + "\",\"offset\":400,\"side\":\"left\",\"height\":-30}");
    HomePieceOfFurniture bib = getDevices("hose_bib").get(0);
    assertTrue(summary, summary.contains("its center 30 cm under the floor"));
    assertEquals(summary, -30f, bib.getElevation() + bib.getHeight() / 2, 0.01f);
    summary = run("{\"action\":\"add_device\",\"type\":\"weatherproof_outlet\",\"x\":300,\"y\":-14,\"height\":-45}");
    assertEquals(summary, -45f, getDevices("weatherproof_outlet").get(0).getElevation() + getDevices("weatherproof_outlet").get(0).getHeight() / 2, 0.01f);
    // check_home doesn't take them for furniture fallen under the floor
    summary = run("{\"action\":\"check_home\"}");
    assertTrue(summary, !summary.contains("furniture_below_floor"));
    // Not in a room
    int count = this.home.getFurniture().size();
    summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(top) + "\",\"offset\":400,\"side\":\"right\",\"height\":-30}");
    assertTrue(summary, summary.contains("a room is at the right side of the wall"));
    assertEquals(count, this.home.getFurniture().size());
    // From the ground: no terrain here, so the ground is taken at 0
    summary = run("{\"action\":\"add_device\",\"type\":\"weatherproof_outlet\",\"wall\":\"" + id(top) + "\",\"offset\":100,\"side\":\"left\","
        + "\"height\":45,\"height_from\":\"grade\"}");
    assertTrue(summary, summary.contains("45 cm above the ground, which is taken at 0 cm there"));
    // Moved down afterwards
    summary = run("{\"action\":\"modify_device\",\"id\":\"" + id(bib) + "\",\"height\":-40}");
    assertEquals(summary, -40f, bib.getElevation() + bib.getHeight() / 2, 0.01f);
    this.homeController.undo();
    assertEquals(-30f, bib.getElevation() + bib.getHeight() / 2, 0.01f);
  }

  /**
   * The layout of a room counts the lights and the switches it has, and tells a fixture from what is named after it (#311, 4).
   */
  @Test
  public void testLayoutCountsWhatTheRoomHas() {
    // A dining room lit by a chandelier on a dimmer
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Dining Room\",\"x\":0,\"y\":0,\"width\":400,\"depth\":360,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":-5},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":300,\"y\":365},"
        + box("Chandelier", 200, 180, 170, 70, 70, 80));
    Room dining = this.home.getRooms().get(0);
    HomePieceOfFurniture chandelier = last();
    run("{\"action\":\"add_device\",\"type\":\"switch\",\"style\":\"dimmer\",\"beside\":\"" + id(this.home.getFurniture().get(0)) + "\","
        + "\"controls\":[\"" + id(chandelier) + "\"]}");
    String summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(dining) + "\",\"dry_run\":true}");
    assertTrue(summary, summary.contains("no general lighting was added: " + id(chandelier)));
    assertTrue(summary, summary.contains("the room has switches already: none was added"));
    assertTrue(summary, !summary.contains("recessed_light"));
    assertTrue(summary, !summary.contains("three_way_switch"));
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(dining) + "\"}");
    assertEquals(summary, 0, getDevices("recessed_light").size());
    assertEquals(summary, 0, getDevices("three_way_switch").size());
    assertEquals(summary, 1, getDevices("switch").size());
    // The chandelier is no light with a power: turning its switch says that nothing shows
    summary = run("{\"action\":\"set_device_state\",\"id\":\"" + id(getDevices("switch").get(0)) + "\",\"on\":true}");
    assertTrue(summary, summary.contains("nothing shows on " + id(chandelier)));
    assertTrue(summary, summary.contains("is no light with a power"));

    // A bathroom whose toilet paper holder isn't its toilet, with an outlet over its vanity
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Hall Bathroom\",\"x\":600,\"y\":0,\"width\":300,\"depth\":250,\"thickness\":10,\"height\":250},"
        + box("Vanity sink", 700, 30, 0, 90, 55, 85) + ","
        + box("Toilet", 830, 40, 0, 40, 70, 40) + ","
        + box("Toilet paper holder", 880, 150, 60, 15, 10, 12));
    Room bathroom = this.home.getRooms().get(1);
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(bathroom) + "\"}");
    assertEquals(summary, 1, getDevices("toilet_rough").size());
    assertEquals(summary, 1, getDevices("cold_stub").size());
    // The flange is under the toilet, 30.5 cm from the wall behind it, not by the holder on the side wall
    assertEquals(summary, 830f, getDevices("toilet_rough").get(0).getX(), 1f);
    assertEquals(summary, 30.5f, getDevices("toilet_rough").get(0).getY(), 1f);
    assertTrue(summary, summary.contains("not taken for fixtures, as they are too small or hang on a wall: "));
    assertTrue(summary, summary.contains("\"Toilet paper holder\""));
    // One GFCI outlet by the basin, over the vanity, and none along the walls of a bathroom
    assertEquals(summary, 1, getDevices("gfci_outlet").size());
    assertTrue(summary, summary.contains("by the basin "));
    assertTrue(summary, !summary.contains("smoke_detector"));
    boolean overVanity = false;
    for (HomePieceOfFurniture device : this.home.getFurniture()) {
      if (("outlet".equals(device.getProperty("symbolType")) || "gfci_outlet".equals(device.getProperty("symbolType")))
          && bathroom.containsPoint(device.getX(), device.getY(), 0)) {
        if (Math.abs(device.getX() - 700) < 46 && device.getY() < 10) {
          overVanity = true;
          assertEquals(summary, 107f, device.getElevation() + device.getHeight() / 2, 0.5f);
        }
        if ("outlet".equals(device.getProperty("symbolType"))) {
          assertEquals(summary, "load", device.getProperty("deviceGfci"));
        }
      }
    }
    assertTrue(summary, overVanity);
    assertTrue(summary, summary.contains("107 cm high over its top (85 cm)"));
    assertTrue(summary, !summary.contains("wall space of"));
    // The outlets on the load side of the GFCI aren't reported as without protection
    summary = run("{\"action\":\"check_systems\",\"rooms\":[\"" + id(bathroom) + "\"]}");
    assertTrue(summary, !summary.contains("gfci_missing"));

    // A laundry: 240 V behind the dryer, on its own circuit, and a box behind the washer
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Laundry\",\"x\":0,\"y\":600,\"width\":300,\"depth\":250,\"thickness\":10,\"height\":250},"
        + box("Dryer", 80, 635, 0, 70, 70, 90) + "," + box("Washing machine", 200, 635, 0, 70, 70, 90) + ","
        + box("Hair dryer", 250, 800, 90, 20, 8, 20));
    Room laundry = this.home.getRooms().get(2);
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(laundry) + "\",\"dry_run\":true}");
    assertTrue(summary, summary.contains("outlet_240 on the"));
    assertTrue(summary, summary.contains("an electric dryer takes 240 V on its own 30 A 2-pole circuit"));
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(laundry) + "\"}");
    assertEquals(summary, 1, getDevices("outlet_240").size());
    assertEquals(summary, 80f, getDevices("outlet_240").get(0).getX(), 1f);
    assertEquals(summary, 1, getDevices("washer_box").size());
    assertEquals(summary, 200f, getDevices("washer_box").get(0).getX(), 1f);
  }

  private static List<double []> getPoints(HomePieceOfFurniture run) {
    List<double []> points = new ArrayList<double []>();
    java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\[(-?[0-9.]+),(-?[0-9.]+),(-?[0-9.]+)\\]")
        .matcher(run.getProperty("systemsRun"));
    while (matcher.find()) {
      points.add(new double [] {Double.parseDouble(matcher.group(1)), Double.parseDouble(matcher.group(2)), Double.parseDouble(matcher.group(3))});
    }
    return points;
  }

  /**
   * Runs follow the walls, pass beside the windows and keep out of what they are told to (#311, 5).
   */
  @Test
  public void testRunsFollowTheWalls() {
    addBedroom();
    Wall top = wall(0);
    Wall bottom = null;
    for (Wall wall : this.home.getWalls()) {
      if (wall.getYStart() > 300 && wall.getYEnd() > 300) {
        bottom = wall;
      }
    }
    // A window in the top wall from x = 240 to 360, 90 to 210 cm high, and an outlet under it
    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz window\",\"x\":300,\"y\":-5,\"elevation\":90}");
    run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(top) + "\",\"offset\":305,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(bottom) + "\",\"offset\":200,\"side\":\"left\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(bottom) + "\",\"offset\":200,\"side\":\"right\"}");
    List<HomePieceOfFurniture> outlets = getDevices("outlet");
    HomePieceOfFurniture underWindow = outlets.get(0);
    HomePieceOfFurniture opposite = Math.abs(outlets.get(1).getY() - 400) < 10 && outlets.get(1).getY() < 405 ? outlets.get(1) : outlets.get(2);
    String summary = run("{\"action\":\"add_run\",\"from\":\"" + id(underWindow) + "\",\"to\":\"" + id(opposite) + "\"}");
    assertTrue(summary, summary.contains("up in the wall, along the walls 260 cm above the floor"));
    assertTrue(summary, !summary.contains("To look at"));
    HomePieceOfFurniture cable = last();
    List<double []> points = getPoints(cable);
    for (double [] point : points) {
      // In a wall of the room: on the middle line of one of its four walls
      assertTrue(summary + cable.getProperty("systemsRun"), Math.abs(point [0] + 5) < 1 || Math.abs(point [0] - 505) < 1
          || Math.abs(point [1] + 5) < 1 || Math.abs(point [1] - 405) < 1);
    }
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      // Each part goes along x, along y or up: no diagonal
      int moved = (Math.abs(end [0] - start [0]) > 0.5 ? 1 : 0) + (Math.abs(end [1] - start [1]) > 0.5 ? 1 : 0)
          + (Math.abs(end [2] - start [2]) > 0.5 ? 1 : 0);
      assertEquals(cable.getProperty("systemsRun"), 1, moved);
      // Not up through the window: where it rises in the top wall, it is beside the opening
      if (Math.abs(end [2] - start [2]) > 0.5 && Math.abs(start [1] + 5) < 1) {
        assertTrue(cable.getProperty("systemsRun"), start [0] < 240 || start [0] > 360);
      }
    }
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("[run_"));

    // The same run straight across: up through the window, and it is reported
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(underWindow) + "\",\"to\":\"" + id(opposite) + "\",\"strategy\":\"direct\"}");
    assertTrue(summary, summary.contains("up in the wall, across 260 cm above the floor"));
    assertTrue(summary, summary.contains("[run_through_opening]"));
    HomePieceOfFurniture direct = last();
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("warning [run_through_opening] " + id(direct)));
    run("{\"action\":\"delete\",\"ids\":[\"" + id(direct) + "\"]}");
    // A run drawn across the room is reported too
    summary = run("{\"action\":\"add_run\",\"system\":\"plumbing.supply\",\"points\":[[100,100,100],[300,300,100]]}");
    HomePieceOfFurniture pipe = last();
    assertTrue(summary, summary.contains("[run_in_room] " + id(pipe)));
    assertTrue(summary, summary.contains("[run_diagonal] " + id(pipe)));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("warning [run_in_room] " + id(pipe)));
    assertTrue(summary, summary.contains("info [run_diagonal] " + id(pipe)));
    run("{\"action\":\"delete\",\"ids\":[\"" + id(pipe) + "\",\"" + id(cable) + "\"]}");

    // Kept out of the right side of the room, the cable goes round by the left wall
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(underWindow) + "\",\"to\":\"" + id(opposite) + "\","
        + "\"keepout\":[[380,-60,560,460]]}");
    assertTrue(summary, summary.contains("along the walls"));
    boolean left = false;
    for (double [] point : getPoints(last())) {
      assertTrue(last().getProperty("systemsRun"), point [0] < 380);
      left |= Math.abs(point [0] + 5) < 1;
    }
    assertTrue(left);
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(underWindow) + "\",\"to\":\"" + id(opposite) + "\",\"keepout\":[\"Nowhere\"]}");
    assertTrue(summary, summary.contains("no room has the id or the name \"Nowhere\""));
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(underWindow) + "\",\"to\":\"" + id(opposite) + "\",\"strategy\":\"fast\"}");
    assertTrue(summary, summary.contains("\"strategy\" is walls"));

    // A drain falls along the walls, and a light of the ceiling is joined straight from the wall
    run("{\"action\":\"add_device\",\"type\":\"drain_stub\",\"wall\":\"" + id(top) + "\",\"offset\":450,\"side\":\"right\"}");
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(getDevices("drain_stub").get(0)) + "\",\"to\":[100,405]}");
    assertTrue(summary, summary.contains("down in the wall, along the walls 15 cm under the floor, falling 2.1 cm per meter"));
    points = getPoints(last());
    for (int i = 2; i < points.size(); i++) {
      assertTrue(last().getProperty("systemsRun"), points.get(i) [2] < points.get(i - 1) [2]);
    }
    // 55 cm to the corner, 410 cm down the right wall and 405 cm back along the bottom one: 8.7 m at 2.08 %
    assertEquals(last().getProperty("systemsRun"), -15 - 870 * 0.0208, points.get(points.size() - 1) [2], 1.5);

    run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":100,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"L-1\",\"panel\":\"Main panel\",\"breaker\":1,\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"switch\",\"beside\":\"" + id(this.home.getFurniture().get(0)) + "\",\"circuit\":\"L-1\"},"
        + "{\"action\":\"add_device\",\"type\":\"recessed_light\",\"x\":150,\"y\":200,\"circuit\":\"L-1\"},"
        + "{\"action\":\"add_device\",\"type\":\"recessed_light\",\"x\":350,\"y\":200,\"circuit\":\"L-1\"}");
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"L-1\"}");
    assertTrue(summary, summary.contains("Routed the circuit \"L-1\": 3 cables 14/2 NM"));
    assertTrue(summary, summary.contains("along the walls over the ceiling"));
    assertTrue(summary, !summary.contains("To look at"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("[run_"));
    // Nothing of a run is reported by check_home as a piece of furniture out of place
    summary = run("{\"action\":\"check_home\"}");
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty("systemsRun") != null) {
        assertTrue(summary, !summary.contains(id(piece) + " "));
      }
    }
  }

  /**
   * A circuit on two levels: its cable goes up in a wall, not through the room upstairs (#311, 5).
   */
  @Test
  public void testCircuitRoutedAcrossLevels() {
    addBedroom();
    String summary = run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":100,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"A\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":200,\"y\":8,\"circuit\":\"A\"},"
        + "{\"action\":\"add_level\",\"name\":\"Up\",\"elevation\":262,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Upper\",\"level\":\"Up\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"level\":\"Up\",\"x\":250,\"y\":150,\"circuit\":\"A\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"level\":\"Up\",\"x\":492,\"y\":200,\"circuit\":\"A\"}");
    assertEquals(summary, 2, this.home.getLevels().size());
    assertEquals(summary, 1, getDevices("ceiling_light").size());
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"A\"}");
    assertTrue(summary, summary.contains("Routed the circuit \"A\": 3 cables 14/2 NM"));
    assertTrue(summary, summary.contains("up through the floor to the level above"));
    assertTrue(summary, !summary.contains("To look at"));
    int cables = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty("systemsRun") == null) {
        continue;
      }
      cables++;
      List<double []> points = getPoints(piece);
      double floor = piece.getLevel().getElevation();
      for (int i = 1; i < points.size(); i++) {
        double [] start = points.get(i - 1);
        double [] end = points.get(i);
        boolean inWall = Math.abs(start [0] + 5) < 1 && Math.abs(end [0] + 5) < 1 || Math.abs(start [0] - 505) < 1 && Math.abs(end [0] - 505) < 1
            || Math.abs(start [1] + 5) < 1 && Math.abs(end [1] + 5) < 1 || Math.abs(start [1] - 405) < 1 && Math.abs(end [1] - 405) < 1;
        if (!inWall) {
          // Out of the walls only in the floor between the levels or over the ceiling of the upper one
          double low = floor + Math.min(start [2], end [2]);
          double high = floor + Math.max(start [2], end [2]);
          assertTrue(piece.getProperty("systemsRun"), low >= 249 && high <= 262.5 || low >= 262 + 249);
        }
      }
    }
    assertEquals(3, cables);
  }

  /**
   * The walls of the 3D view are seen through with a command, whatever the client knows of the tools (#311, 7).
   */
  @Test
  public void testXrayWalls() {
    addBedroom();
    String summary = run("{\"action\":\"set_plan_preset\",\"xray_walls\":true}");
    assertTrue(summary, summary.contains("the walls of the 3D view are seen through (75 % transparent)"));
    assertEquals(0.75f, this.home.getEnvironment().getWallsAlpha(), 0.001f);
    this.homeController.undo();
    assertEquals(0f, this.home.getEnvironment().getWallsAlpha(), 0.001f);
    run("{\"action\":\"set_plan_preset\",\"xray_walls\":0.5}");
    assertEquals(0.5f, this.home.getEnvironment().getWallsAlpha(), 0.001f);
    summary = run("{\"action\":\"set_plan_preset\",\"xray_walls\":false}");
    assertTrue(summary, summary.contains("opaque again"));
    assertEquals(0f, this.home.getEnvironment().getWallsAlpha(), 0.001f);
  }
}

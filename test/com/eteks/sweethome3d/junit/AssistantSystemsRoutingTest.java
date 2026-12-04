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
import static org.junit.Assert.assertFalse;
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
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeAssistantContext;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.HomeItemTags;

/**
 * Tests what a second real house asked of the building systems (#314, #315): a delete that can be tried,
 * devices on the level of their point, runs inside an upper floor, risers between levels, hot lines,
 * equipment of the heating, the directory of a panel and runs that follow a device that moves.
 */
public class AssistantSystemsRoutingTest {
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

  private static List<double []> getPoints(HomePieceOfFurniture run) {
    List<double []> points = new ArrayList<double []>();
    String text = run.getProperty("systemsRun");
    text = text.substring(text.indexOf("\"points\""), text.indexOf("\"length\""));
    java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\[(-?[0-9.]+),(-?[0-9.]+),(-?[0-9.]+)\\]").matcher(text);
    while (matcher.find()) {
      points.add(new double [] {Double.parseDouble(matcher.group(1)), Double.parseDouble(matcher.group(2)), Double.parseDouble(matcher.group(3))});
    }
    return points;
  }

  private List<HomePieceOfFurniture> getRuns() {
    List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty("systemsRun") != null) {
        runs.add(piece);
      }
    }
    return runs;
  }

  /**
   * A second level 262 cm above the first one, with a floor 12 cm thick and a room over the bedroom.
   */
  private Level addUpperLevel() {
    run("{\"action\":\"add_level\",\"name\":\"Up\",\"elevation\":262,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Upper Bath\",\"level\":\"Up\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    Level up = this.home.getLevels().get(1);
    up.setFloorThickness(12);
    return up;
  }

  /**
   * A delete with dry_run lists and deletes nothing, a key it doesn't read fails it, and many items ask
   * to be confirmed (#315, 1).
   */
  @Test
  public void testDeleteCanBeTried() {
    StringBuilder boxes = new StringBuilder();
    for (int i = 0; i < 24; i++) {
      boxes.append(i > 0 ? "," : "").append(box("Cable " + i, 50 + i * 20, 100, 0, 10, 10, 10));
    }
    run(boxes.toString());
    assertEquals(24, this.home.getFurniture().size());
    String where = "\"where\":{\"name_regex\":\"^Cable\"}";
    String summary = run("{\"action\":\"delete\"," + where + ",\"dry_run\":true}");
    assertEquals(summary, 24, this.home.getFurniture().size());
    assertTrue(summary, summary.contains("Dry run of delete: it would delete 24 items"));
    assertTrue(summary, summary.contains("Nothing was deleted"));
    // A key that delete doesn't read
    summary = run("{\"action\":\"delete\"," + where + ",\"dryrun\":true}");
    assertEquals(summary, 24, this.home.getFurniture().size());
    assertTrue(summary, summary.contains("doesn't read the key [dryrun]"));
    // More than 20 items by where
    summary = run("{\"action\":\"delete\"," + where + "}");
    assertEquals(summary, 24, this.home.getFurniture().size());
    assertTrue(summary, summary.contains("matches 24 items"));
    assertTrue(summary, summary.contains("\"confirm\":true"));
    summary = run("{\"action\":\"delete\"," + where + ",\"confirm\":true}");
    assertEquals(summary, 0, this.home.getFurniture().size());
    // An other command with dry_run changes nothing either
    run(box("Crate", 100, 100, 0, 10, 10, 10));
    summary = run("{\"action\":\"move\",\"id\":\"" + id(last()) + "\",\"x\":300,\"dry_run\":true}");
    assertEquals(summary, 100, last().getX(), 0.01);
    assertTrue(summary, summary.contains("Dry run of move"));
  }

  /**
   * A device given by a point goes to the level that has a room there (#315, 2), and modify_device
   * moves a device to a point or tells why it doesn't (#315, 3).
   */
  @Test
  public void testDevicesByPoint() {
    addBedroom();
    run("{\"action\":\"add_level\",\"name\":\"Up\",\"elevation\":262,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Vestibule\",\"level\":\"Up\",\"x\":600,\"y\":0,\"width\":300,\"depth\":300,"
        + "\"thickness\":10,\"height\":230}");
    Level ground = this.home.getLevels().get(0);
    Level up = this.home.getLevels().get(1);
    this.home.setSelectedLevel(ground);
    String summary = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":750,\"y\":150}");
    HomePieceOfFurniture light = getDevices("ceiling_light").get(0);
    assertSame(summary, up, light.getLevel());
    assertTrue(summary, summary.contains("It went to the level Up, the only one that has a room at that point"));
    assertEquals(summary, 250, light.getElevation() + light.getHeight(), 0.1);
    // A wall device beside a wall of the other level only
    summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":750,\"y\":8}");
    HomePieceOfFurniture outlet = getDevices("outlet").get(0);
    assertSame(summary, up, outlet.getLevel());
    assertNotNull(summary, outlet.getProperty("deviceHost"));
    // On the selected level where it has a room
    summary = run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":250,\"y\":200}");
    assertSame(summary, ground, getDevices("ceiling_light").get(1).getLevel());
    // Outside the building
    summary = run("{\"action\":\"add_device\",\"type\":\"floor_drain\",\"x\":250,\"y\":900}");
    assertTrue(summary, summary.contains("cm outside the rooms and the walls"));

    // modify_device with a point: along its wall, to an other wall, or nowhere
    String host = outlet.getProperty("deviceHost");
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(outlet) + "\"],\"x\":892,\"y\":150}");
    assertTrue(summary, summary.contains("Modified the device"));
    assertTrue(summary, !host.equals(outlet.getProperty("deviceHost")));
    assertEquals(summary, 150, outlet.getY(), 0.5);
    assertTrue(summary, outlet.getX() > 880 && outlet.getX() < 900);
    float x = outlet.getX();
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(outlet) + "\"],\"x\":750,\"y\":150}");
    assertTrue(summary, summary.contains("wasn't moved"));
    assertTrue(summary, !summary.contains("Modified the device"));
    assertEquals(summary, x, outlet.getX(), 0.01);
    // A ceiling device under the ceiling of the point
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(light) + "\"],\"x\":700,\"y\":100}");
    assertEquals(summary, 700, light.getX(), 0.01);
    assertEquals(summary, 100, light.getY(), 0.01);
    assertEquals(summary, 250, light.getElevation() + light.getHeight(), 0.1);
    // A key that isn't read is told
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(light) + "\"],\"xx\":700}");
    assertTrue(summary, summary.contains("ignored the key [xx]"));
  }

  /**
   * A return grille in a ceiling, the equipment of the heating, an attic ladder and a junction box are
   * devices, and a flex duct goes straight across an attic from the air handler (#315, 4 and 5).
   */
  @Test
  public void testHeatingEquipment() {
    Room bedroom = addBedroom();
    String summary = run("{\"action\":\"add_device\",\"type\":\"return_grille\",\"mount\":\"ceiling\",\"x\":250,\"y\":200},"
        + "{\"action\":\"add_device\",\"type\":\"air_handler\",\"x\":120,\"y\":120,\"height\":262,\"circuit\":\"Heat\"},"
        + "{\"action\":\"add_device\",\"type\":\"attic_ladder\",\"x\":400,\"y\":120},"
        + "{\"action\":\"add_device\",\"type\":\"junction_box\",\"x\":300,\"y\":300},"
        + "{\"action\":\"add_device\",\"type\":\"furnace\",\"x\":60,\"y\":350},"
        + "{\"action\":\"add_device\",\"type\":\"condenser\",\"x\":700,\"y\":200},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_register\",\"x\":420,\"y\":330}");
    assertEquals(summary, 1, getDevices("ceiling_return").size());
    HomePieceOfFurniture grille = getDevices("ceiling_return").get(0);
    assertEquals(summary, 250, grille.getElevation() + grille.getHeight(), 0.1);
    assertTrue(summary, HomeItemTags.hasTag(grille, "hvac.return"));
    HomePieceOfFurniture handler = getDevices("air_handler").get(0);
    assertEquals(summary, 262, handler.getElevation(), 0.1);
    assertTrue(summary, HomeItemTags.hasTag(handler, "hvac.equipment"));
    assertEquals(summary, "Heat", handler.getProperty("symbolCircuit"));
    assertEquals(summary, 1, getDevices("attic_ladder").size());
    assertEquals(summary, 1, getDevices("junction_box").size());
    assertEquals(summary, 1, getDevices("furnace").size());
    assertEquals(summary, 1, getDevices("condenser").size());
    // The condenser stands outdoors without a warning
    assertTrue(summary, !summary.contains("outside the rooms"));
    summary = run("{\"action\":\"system_schedule\",\"type\":\"devices\"}");
    assertTrue(summary, summary.contains("ceiling_return"));

    HomePieceOfFurniture register = getDevices("ceiling_register").get(0);
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(handler) + "\",\"to\":\"" + id(register)
        + "\",\"size\":\"6 in insulated flex\"}");
    assertTrue(summary, summary.contains("straight across the attic"));
    assertTrue(summary, summary.contains("hvac.supply"));
    assertTrue(summary, !summary.contains("run_diagonal"));
    HomePieceOfFurniture duct = getRuns().get(0);
    assertTrue(duct.getName(), duct.getName().startsWith("Flex duct"));
    List<double []> points = getPoints(duct);
    // From the supply end of the air handler to the register, over the ceiling
    assertEquals(summary, handler.getX() + handler.getWidth() / 2 - 2, points.get(0) [0], 0.2);
    assertEquals(summary, 420, points.get(points.size() - 1) [0], 0.2);
    for (double [] point : points.subList(0, points.size() - 1)) {
      assertTrue(summary, point [2] >= 259);
    }
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("run_diagonal"));
    assertTrue(summary, !summary.contains("run_in_room"));
    assertNotNull(bedroom);
  }

  /**
   * A run under an upper floor stays inside it, and a drain that can't get its fall there is told (#314, 1).
   */
  @Test
  public void testRunsInsideAnUpperFloor() {
    addBedroom();
    addUpperLevel();
    Wall upperTop = wall(4);
    String summary = run("{\"action\":\"add_device\",\"type\":\"cold_stub\",\"wall\":\"" + id(upperTop) + "\",\"offset\":100,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"drain_stub\",\"wall\":\"" + id(upperTop) + "\",\"offset\":150,\"side\":\"right\"}");
    HomePieceOfFurniture stub = getDevices("cold_stub").get(0);
    HomePieceOfFurniture drain = getDevices("drain_stub").get(0);
    assertSame(summary, this.home.getLevels().get(1), stub.getLevel());
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[400,405],\"via\":\"floor\"}");
    assertTrue(summary, summary.contains("inside the floor of 12 cm"));
    for (double [] point : getPoints(getRuns().get(0))) {
      assertTrue(summary, point [2] >= -11);
    }
    // A short drain gets its fall
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(drain) + "\",\"to\":[250,-5],\"via\":\"floor\",\"size\":\"2 in PVC\"}");
    assertTrue(summary, !summary.contains("drain_fall"));
    // A long one doesn't: it stays in the floor, and it is told
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(drain) + "\",\"to\":[250,405],\"via\":\"floor\",\"size\":\"2 in PVC\"}");
    assertTrue(summary, summary.contains("[drain_fall] the drain needs"));
    for (HomePieceOfFurniture run : getRuns()) {
      for (double [] point : getPoints(run)) {
        assertTrue(run.getProperty("systemsRun"), point [2] >= -12.01);
      }
    }
    summary = run("{\"action\":\"check_home\"}");
    assertTrue(summary, !summary.contains("furniture_through_ceiling"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("run_below_ceiling"));
    // A run given by its points under the ceiling below is reported, by its way and not by its box
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"level\":\"Up\",\"points\":[[100,100,-40],[400,100,-40]]}");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("run_below_ceiling"));
  }

  /**
   * A run between two levels goes up or down in a wall that stands on both, and names it (#314, 2).
   */
  @Test
  public void testRunBetweenLevelsFindsARiser() {
    addBedroom();
    addUpperLevel();
    String summary = run("{\"action\":\"add_device\",\"type\":\"cold_stub\",\"wall\":\"" + id(wall(4)) + "\",\"offset\":350,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"main_shutoff\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":100,\"side\":\"left\"}");
    HomePieceOfFurniture stub = getDevices("cold_stub").get(0);
    HomePieceOfFurniture shutoff = getDevices("main_shutoff").get(0);
    assertSame(summary, this.home.getLevels().get(0), shutoff.getLevel());
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":\"" + id(shutoff) + "\"}");
    assertTrue(summary, summary.contains("down from the level Up to the level"));
    assertTrue(summary, summary.contains("that stands over the wall"));
    assertTrue(summary, !summary.contains("run_in_room"));
    assertTrue(summary, !summary.contains("don't join"));
    HomePieceOfFurniture pipe = getRuns().get(0);
    assertSame(this.home.getLevels().get(0), pipe.getLevel());
    List<double []> points = getPoints(pipe);
    boolean riser = false;
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      // Every part is in the line of a wall
      boolean inWall = Math.abs(start [0] + 5) < 1.5 && Math.abs(end [0] + 5) < 1.5 || Math.abs(start [0] - 505) < 1.5 && Math.abs(end [0] - 505) < 1.5
          || Math.abs(start [1] + 5) < 1.5 && Math.abs(end [1] + 5) < 1.5 || Math.abs(start [1] - 405) < 1.5 && Math.abs(end [1] - 405) < 1.5;
      assertTrue(pipe.getProperty("systemsRun"), inWall);
      riser |= Math.hypot(end [0] - start [0], end [1] - start [1]) < 3 && start [2] > 240 && end [2] < 0;
    }
    assertTrue(pipe.getProperty("systemsRun"), riser);
    // A riser that is chosen
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":\"" + id(shutoff) + "\",\"riser\":[505,200]}");
    assertTrue(summary, summary.contains("at (505, 200)"));
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":\"" + id(shutoff) + "\",\"riser\":[250,200]}");
    assertTrue(summary, summary.contains("\"riser\": no wall"));
  }

  /**
   * A run from a water heater is hot, a shower valve gets a pair, "temp" tells otherwise, and a point
   * outside the building is told (#314, 3 and 5).
   */
  @Test
  public void testHotLinesAndEndsOutside() {
    addBedroom();
    String summary = run("{\"action\":\"add_device\",\"type\":\"water_heater\",\"x\":60,\"y\":340},"
        + "{\"action\":\"add_device\",\"type\":\"shower_valve\",\"wall\":\"" + id(wall(1)) + "\",\"offset\":200,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"cold_stub\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":200,\"side\":\"right\"}");
    HomePieceOfFurniture heater = getDevices("water_heater").get(0);
    HomePieceOfFurniture valve = getDevices("shower_valve").get(0);
    HomePieceOfFurniture stub = getDevices("cold_stub").get(0);
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(heater) + "\",\"to\":[300,405],\"system\":\"plumbing.supply\"}");
    assertTrue(summary, summary.contains("\"Hot supply"));
    assertTrue(summary, summary.contains("a hot line, as it leaves the water heater"));
    summary = run("{\"action\":\"add_run\",\"from\":[300,405],\"to\":\"" + id(valve) + "\",\"system\":\"plumbing.supply\"}");
    assertTrue(summary, summary.contains("\"Hot supply") && summary.contains("\"Cold supply"));
    assertTrue(summary, summary.contains("a hot and a cold line"));
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[300,405],\"size\":\"3/4 PEX hot\"}");
    assertTrue(summary, summary.contains("\"Hot supply 3/4 PEX\""));
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[300,405],\"temp\":\"pair\"}");
    assertTrue(summary, summary.contains("\"Hot supply") && summary.contains("\"Cold supply"));
    summary = run("{\"action\":\"system_schedule\",\"type\":\"materials\"}");
    assertTrue(summary, summary.contains("Pipe, hot"));
    assertTrue(summary, summary.contains("Pipe, cold"));
    assertTrue(summary, summary.contains("Water heater"));
    // An end in the yard
    int runs = getRuns().size();
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[245,1300]}");
    assertTrue(summary, summary.contains("[run_outside] the end [245,1300] is 890 cm outside"));
    assertEquals(summary, runs + 1, getRuns().size());
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[245,1300],\"outside\":true}");
    assertTrue(summary, !summary.contains("run_outside"));
  }

  /**
   * Moving a panel routes again the cables that start from it, with the keepout of their circuit (#315, 7).
   */
  @Test
  public void testRunsFollowAPanelThatMoves() {
    addBedroom();
    String summary = run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":100,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"A\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":200,\"y\":8,\"circuit\":\"A\"},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":492,\"y\":300,\"circuit\":\"A\"},"
        + "{\"action\":\"add_device\",\"type\":\"cold_stub\",\"wall\":\"" + id(wall(1)) + "\",\"offset\":100,\"side\":\"right\"}");
    HomePieceOfFurniture panel = getDevices("panel").get(0);
    HomePieceOfFurniture stub = getDevices("cold_stub").get(0);
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"A\",\"keepout\":[[100,100,400,300]]},"
        + "{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[100,405]}");
    assertTrue(summary, summary.contains("Routed the circuit \"A\": 2 cables"));
    assertEquals(summary, 3, getRuns().size());
    assertTrue(this.home.getProperty("assistantCircuits"), this.home.getProperty("assistantCircuits").contains("keepout"));
    // Left where they were, the cables are reported
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"wall\":\"" + id(wall(3)) + "\",\"offset\":200,\"reroute\":false}");
    assertTrue(summary, summary.contains("still end") || summary.contains("still ends"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("[run_detached]"));
    // Routed again
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"wall\":\"" + id(wall(0)) + "\",\"offset\":400}");
    assertTrue(summary, summary.contains("were routed again with the options they had"));
    assertTrue(summary, summary.contains("2 runs of 1 circuit (A)"));
    assertEquals(summary, 3, getRuns().size());
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("[run_detached]"));
    boolean fromPanel = false;
    for (HomePieceOfFurniture run : getRuns()) {
      List<double []> points = getPoints(run);
      fromPanel |= Math.hypot(points.get(0) [0] - 395, points.get(0) [1] + 5) < 2
          || Math.hypot(points.get(points.size() - 1) [0] - 395, points.get(points.size() - 1) [1] + 5) < 2;
    }
    assertTrue(summary, fromPanel);
    // A device with a run of add_run takes it along
    float y = stub.getY();
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(stub) + "\"],\"offset\":250}");
    assertTrue(summary, y != stub.getY());
    assertTrue(summary, summary.contains("were routed again with the options they had: 1 run"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("[run_detached]"));
  }

  /**
   * The runs of a device follow it when its wall moves, a device goes beside a stud, and an X-ray
   * picture can show the framing of the walls and the runs of one circuit (#310).
   */
  @Test
  public void testRunsFollowWallsAndFraming() {
    addBedroom();
    Wall right = wall(1);
    String summary = run("{\"action\":\"add_device\",\"type\":\"cold_stub\",\"wall\":\"" + id(right) + "\",\"offset\":200,\"side\":\"right\"}");
    HomePieceOfFurniture stub = getDevices("cold_stub").get(0);
    summary = run("{\"action\":\"add_run\",\"from\":\"" + id(stub) + "\",\"to\":[100,405],\"circuit\":\"W\"}");
    assertEquals(summary, 1, getRuns().size());
    double startX = getPoints(getRuns().get(0)).get(0) [0];
    // The wall moves 60 cm to the right by hand: at the next command the stub follows it, and its pipe too
    right.setXStart(right.getXStart() + 60);
    right.setXEnd(right.getXEnd() + 60);
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("1 device followed its wall"));
    assertTrue(summary, summary.contains("were routed again with the options they had: 1 run"));
    assertTrue(summary, !summary.contains("[run_detached]"));
    assertEquals(summary, 1, getRuns().size());
    assertEquals(summary, startX + 60, getPoints(getRuns().get(0)).get(0) [0], 0.5);

    // Beside a stud, counted from the start of the wall
    summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(wall(0)) + "\",\"offset\":200,\"snap\":\"studs\"}");
    assertTrue(summary, summary.contains("beside the stud"));
    HomePieceOfFurniture outlet = getDevices("outlet").get(0);
    // The stud the closest to 200 cm is the 5th one, at 5 x 40.64 + 1.9 = 205.1 cm
    double offset = Double.parseDouble(outlet.getProperty("deviceHost").split(";") [2]);
    assertEquals(summary, 205.1 - 1.9 - 6, offset, 0.1);

    // The framing of the walls, for an X-ray picture: the wall with the door has a header
    List<HomePieceOfFurniture> framing = this.executor.getPictureFraming(40.64);
    assertEquals(4, framing.size());
    for (HomePieceOfFurniture frame : framing) {
      assertEquals(250, frame.getHeight(), 0.5);
      assertTrue(frame.getName(), frame.getWidth() > 400);
    }
    // The run of a circuit drawn thick, the other ones thin and gray
    Object [] drawn = this.executor.getPictureRun(getRuns().get(0), 3.5, "W");
    assertNotNull(drawn);
    assertEquals(Boolean.TRUE, drawn [2]);
    assertEquals(Boolean.FALSE, this.executor.getPictureRun(getRuns().get(0), 3.5, "Other") [2]);
    assertNull(this.executor.getPictureRun(outlet, 3.5, null));
  }

  /**
   * Levels without a room of the house don't make a crawlspace or an attic an ordinary floor: a level of
   * outdoor rooms under the house, a level without rooms over it (#320, 1).
   */
  @Test
  public void testRunsFreeWithOutdoorAndEmptyLevels() {
    // The ground with a patio beside the house, the house 90 cm above it, and a level without rooms for the roof
    run("{\"action\":\"add_room\",\"name\":\"Patio\",\"points\":[[600,0],[1000,0],[1000,400],[600,400]]},"
        + "{\"action\":\"modify_room\",\"id\":\"R1\",\"ceiling_visible\":false},"
        + "{\"action\":\"add_level\",\"name\":\"House\",\"elevation\":90,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Bath\",\"level\":\"House\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_level\",\"name\":\"Roof\",\"elevation\":340,\"height\":250}");
    String summary = run("{\"action\":\"add_run\",\"system\":\"plumbing.dwv\",\"level\":\"House\","
        + "\"points\":[[100,100,-30],[400,300,-36]]},"
        + "{\"action\":\"add_run\",\"system\":\"hvac.supply\",\"level\":\"House\","
        + "\"points\":[[100,100,262],[400,300,262]]},"
        + "{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("run_diagonal"));
    // A room of the house under the drain makes that floor an ordinary one
    this.home.setSelectedLevel(this.home.getLevels().get(0));
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Cellar\",\"level\":\"" + this.home.getLevels().get(0).getName()
        + "\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,\"thickness\":10,\"height\":80}");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("[run_diagonal]"));
    assertTrue(summary, summary.contains("Drain"));
    assertTrue(summary, !summary.contains("uct\" runs"));
  }

  /**
   * modify_room takes the colors of the floor and of the ceiling, and a dry run doesn't promise more
   * than it checks (#320, 4).
   */
  @Test
  public void testModifyRoomColors() {
    Room room = addBedroom();
    String summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(room) + "\"],\"ceiling_color\":\"#FFFFFF\",\"dry_run\":true}");
    assertTrue(summary, summary.contains("checks its targets only"));
    assertNull(room.getCeilingColor());
    summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(room) + "\"],\"ceiling_color\":\"#FFFFFF\",\"floor_color\":\"#806040\"}");
    assertEquals(summary, 0xFFFFFF, room.getCeilingColor().intValue() & 0xFFFFFF);
    assertEquals(summary, 0x806040, room.getFloorColor().intValue() & 0xFFFFFF);
    summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(room) + "\"],\"ceiling_color\":\"zzz\"}");
    assertTrue(summary, summary.contains("\"ceiling_color\" is a color"));
    summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(room) + "\"],\"ceiling_colour\":\"#000000\"}");
    assertTrue(summary, summary.contains("\"floor_color\", \"ceiling_color\""));
    assertTrue(summary, summary.contains("ceiling_colour"));
    // Every shape of create_furniture is in its syntax
    summary = run("{\"action\":\"help\",\"command\":\"create_furniture\"}");
    assertTrue(summary, summary.contains("box|cylinder|cone|sphere|prism|wedge|extrude|sweep|lathe|torus|capsule|cushion"));
    assertTrue(summary, summary.contains("(or \"radius\")"));
  }

  /**
   * A client that keeps an old list of tools after an update is told which arguments it may not send (#320, 2).
   */
  @Test
  public void testStaleToolListNote() {
    String oldTools = "{\"result\":{\"tools\":[{\"name\":\"get_3d_image\",\"inputSchema\":{\"properties\":{\"view\":{}}}}]}}";
    String newTools = "{\"result\":{\"tools\":[{\"name\":\"get_3d_image\",\"inputSchema\":{\"properties\":{\"view\":{},"
        + "\"xray_walls\":{},\"studs\":{}}}},{\"name\":\"get_notes\",\"inputSchema\":{\"properties\":{}}}]}}";
    Object client = com.eteks.sweethome3d.swing.HomeMCPBridge.getTools(oldTools);
    Object current = com.eteks.sweethome3d.swing.HomeMCPBridge.getTools(newTools);
    String answer = "{\"jsonrpc\":\"2.0\",\"id\":4,\"result\":{\"content\":[{\"type\":\"text\",\"text\":\"A picture\"}],\"isError\":false}}";
    String call = "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"tools/call\",\"params\":{\"name\":\"get_3d_image\",\"arguments\":{}}}";
    String noted = com.eteks.sweethome3d.swing.HomeMCPBridge.addStaleToolsNote(answer, call, client, current, true);
    assertTrue(noted, noted.contains("A picture"));
    assertTrue(noted, noted.contains("get_3d_image now also takes [xray_walls, studs]"));
    assertTrue(noted, noted.contains("New tools: [get_notes]"));
    assertTrue(noted, noted.contains("Quit and start the client again"));
    // An other tool, once the client was told: nothing is added
    String other = call.replace("get_3d_image", "get_notes");
    assertSame(answer, com.eteks.sweethome3d.swing.HomeMCPBridge.addStaleToolsNote(answer, other, client, current, false));
  }

  /**
   * The layers of the building systems are shown in the plan and in the 3D view separately (#310).
   */
  @Test
  public void testSystemLayersPerView() {
    addBedroom();
    run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":250,\"y\":200},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":250,\"y\":8}");
    HomePieceOfFurniture light = getDevices("ceiling_light").get(0);
    HomePieceOfFurniture outlet = getDevices("outlet").get(0);
    assertEquals("electrical.lighting", HomeSystems.getLayer(light));
    assertEquals("electrical.power", HomeSystems.getLayer(outlet));
    String summary = run("{\"action\":\"hide_layer\",\"system\":\"electrical.lighting\",\"in\":\"3d\"}");
    assertTrue(summary, summary.contains("The layer electrical.lighting (1 device or run) is shown in the plan only"));
    assertTrue(summary, summary.contains("electrical.lighting (1, plan only)"));
    assertTrue(HomeSystems.isLayerHidden(this.home, light, false));
    assertFalse(HomeSystems.isLayerHidden(this.home, light, true));
    assertFalse(HomeSystems.isLayerHidden(this.home, outlet, false));
    // The piece itself stays visible
    assertTrue(light.isVisible());
    // The whole trade out of the plan, then one of its layers back in it
    run("{\"action\":\"hide_layer\",\"system\":\"electrical\",\"in\":\"plan\"}");
    assertEquals("electrical", this.home.getProperty(HomeSystems.HIDDEN_IN_PLAN_PROPERTY));
    assertTrue(HomeSystems.isLayerHidden(this.home, outlet, true));
    summary = run("{\"action\":\"show_layer\",\"system\":\"Electrical / Power\",\"in\":\"plan\"}");
    assertFalse(summary, HomeSystems.isLayerHidden(this.home, outlet, true));
    assertTrue(summary, HomeSystems.isLayerHidden(this.home, light, true));
    summary = run("{\"action\":\"list_layers\"}");
    assertTrue(summary, summary.contains("electrical.lighting (1, hidden)"));
    assertTrue(summary, summary.contains("electrical.power (1)"));
    // Shown in one view only
    summary = run("{\"action\":\"show_layer\",\"system\":\"electrical.lighting\",\"in\":\"3d_only\"}");
    assertTrue(summary, summary.contains("shown in the 3D view only"));
    summary = run("{\"action\":\"select_layer\",\"system\":\"electrical\"}");
    assertEquals(summary, 2, this.home.getSelectedItems().size());
    summary = run("{\"action\":\"hide_layer\",\"system\":\"gas\"}");
    assertTrue(summary, summary.contains("unknown system"));
    // The group of the Layers window: the trade, then its layers
    com.eteks.sweethome3d.swing.FurnitureLayersView.SystemLayersTableModel model =
        new com.eteks.sweethome3d.swing.FurnitureLayersView.SystemLayersTableModel(this.home);
    assertEquals(3, model.getRowCount());
    assertEquals("Electrical", model.getValueAt(0, 2));
    assertEquals("Lighting", model.getValueAt(2, 2).toString().trim());
    assertEquals(Boolean.FALSE, model.getValueAt(2, 0));
    assertEquals(Boolean.TRUE, model.getValueAt(2, 1));
    model.setValueAt(Boolean.TRUE, 2, 0);
    assertFalse(HomeSystems.isLayerHidden(this.home, light, true));
    model.setValueAt(Boolean.FALSE, 0, 1);
    assertTrue(HomeSystems.isLayerHidden(this.home, outlet, false));
    assertEquals(Boolean.FALSE, model.getValueAt(1, 1));
    // A layer locked alone, from the window and by a command
    assertEquals(Boolean.FALSE, model.getValueAt(2, 4));
    model.setValueAt(Boolean.TRUE, 2, 4);
    assertFalse(light.isMovable());
    assertTrue(outlet.isMovable());
    summary = run("{\"action\":\"set_plan_preset\",\"lock\":true,\"system\":\"electrical.power\"}");
    assertTrue(summary, summary.contains("1 device or run of the layer electrical.power is locked"));
    assertFalse(outlet.isMovable());
    run("{\"action\":\"set_plan_preset\",\"lock\":false}");
    assertTrue(light.isMovable() && outlet.isMovable());
    // What the views show kept under a name
    run("{\"action\":\"hide_layer\",\"system\":\"electrical.lighting\",\"in\":\"3d\"},"
        + "{\"action\":\"layer_preset\",\"save\":\"Rough-in\"},"
        + "{\"action\":\"show_layer\",\"system\":\"electrical\"},"
        + "{\"action\":\"hide_layer\",\"system\":\"electrical.power\",\"in\":\"plan\"}");
    assertFalse(HomeSystems.isLayerHidden(this.home, light, false));
    summary = run("{\"action\":\"layer_preset\",\"apply\":\"Rough-in\"}");
    assertTrue(summary, summary.contains("Applied the layer preset \"Rough-in\""));
    assertTrue(HomeSystems.isLayerHidden(this.home, light, false));
    assertFalse(HomeSystems.isLayerHidden(this.home, outlet, true));
    summary = run("{\"action\":\"list_layers\"}");
    assertTrue(summary, summary.contains("layer presets: [Rough-in]"));
    summary = run("{\"action\":\"layer_preset\",\"apply\":\"Other\"}");
    assertTrue(summary, summary.contains("no preset \"Other\""));
    run("{\"action\":\"layer_preset\",\"delete\":\"Rough-in\"}");
    assertNull(this.home.getProperty(HomeSystems.LAYER_PRESETS_PROPERTY));
    // A color and a line type for the runs of a layer, its trade giving them to the layers that have none
    summary = run("{\"action\":\"set_layer_style\",\"system\":\"electrical\",\"color\":\"#8E44AD\",\"line\":\"dash-dot\"},"
        + "{\"action\":\"set_layer_style\",\"system\":\"electrical.power\",\"line\":\"dotted\"}");
    assertEquals(summary, Integer.valueOf(0x8E44AD), HomeSystems.getLayerColor(this.home, "electrical.power"));
    assertEquals(summary, "dotted", HomeSystems.getLayerLineType(this.home, "electrical.power"));
    assertEquals(summary, "dash_dot", HomeSystems.getLayerLineType(this.home, "electrical.lighting"));
    assertNull(HomeSystems.getLayerColor(this.home, "plumbing.dwv"));
    summary = run("{\"action\":\"list_layers\"}");
    assertTrue(summary, summary.contains("color #8E44AD, dotted line"));
    summary = run("{\"action\":\"set_layer_style\",\"system\":\"electrical\",\"line\":\"wavy\"}");
    assertTrue(summary, summary.contains("\"line\" is one of [solid, dashed, dotted, dash_dot]"));
    run("{\"action\":\"set_layer_style\",\"system\":\"electrical\",\"color\":false,\"line\":false},"
        + "{\"action\":\"set_layer_style\",\"system\":\"electrical.power\",\"line\":false}");
    assertNull(this.home.getProperty(HomeSystems.LAYER_STYLES_PROPERTY));
    // What the window changes is undone
    run("{\"action\":\"show_layer\",\"system\":\"electrical\"}");
    com.eteks.sweethome3d.swing.FurnitureLayersView.SystemLayersTableModel undoModel =
        new com.eteks.sweethome3d.swing.FurnitureLayersView.SystemLayersTableModel(this.home, this.homeController);
    undoModel.setValueAt(Boolean.FALSE, 1, 1);
    assertTrue(HomeSystems.isLayerHidden(this.home, outlet, false));
    String before = this.home.getProperty(HomeSystems.HIDDEN_IN_3D_PROPERTY);
    this.homeController.undo();
    assertFalse(before + " -> " + this.home.getProperty(HomeSystems.HIDDEN_IN_3D_PROPERTY) + " " + this.homeController.getUndoHistory(5),
        HomeSystems.isLayerHidden(this.home, outlet, false));
    undoModel.setValueAt(Boolean.TRUE, 1, 4);
    assertFalse(outlet.isMovable());
    this.homeController.undo();
    assertTrue(outlet.isMovable());
    // Every type of device has a 3D model for its picture in the palette
    for (HomeSystems.DeviceType type : HomeSystems.getDeviceTypes()) {
      HomePieceOfFurniture preview = HomeSystems.createPreviewPiece(type.name);
      assertNotNull(type.name, preview);
      assertTrue(type.name, preview.getWidth() > 0 && preview.getHeight() > 0);
    }
    // Everything shown again leaves no property
    run("{\"action\":\"show_layer\",\"system\":\"electrical\"}");
    assertNull(this.home.getProperty(HomeSystems.HIDDEN_IN_PLAN_PROPERTY));
    assertNull(this.home.getProperty(HomeSystems.HIDDEN_IN_3D_PROPERTY));
  }

  /**
   * Wall space continues around a corner: a short wall beside the outlet of the next wall gets none (#310).
   */
  @Test
  public void testOutletSpacingAroundCorners() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Den\",\"x\":0,\"y\":0,\"width\":160,\"depth\":70,"
        + "\"thickness\":10,\"height\":250}");
    Room den = this.home.getRooms().get(0);
    String summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(den) + "\",\"systems\":[\"electrical\"]}");
    // An outlet in the middle of each long wall; the middle of a short wall is 35 + 75 cm from one along the walls
    assertEquals(summary, 2, getDevices("outlet").size());
    assertTrue(summary, summary.contains("gets no outlet: every point of it is 110 cm at most along the walls from an outlet, around the corner"));
    for (HomePieceOfFurniture outlet : getDevices("outlet")) {
      assertEquals(summary, 80, outlet.getX(), 1);
    }
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("outlet_spacing"));
    // Without one of them, its long wall is two corners away from the other one
    run("{\"action\":\"delete\",\"ids\":[\"" + id(getDevices("outlet").get(0)) + "\"]}");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, summary.contains("outlet_spacing"));
    // In a smaller room, one outlet serves the wall across the room too, two corners away: 50 + 60 + 50 cm
    run("{\"action\":\"delete\",\"ids\":[\"" + id(getDevices("outlet").get(0)) + "\"]},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Nook\",\"x\":500,\"y\":0,\"width\":100,\"depth\":60,"
        + "\"thickness\":10,\"height\":250}");
    summary = run("{\"action\":\"auto_layout_systems\",\"room\":\"" + id(this.home.getRooms().get(1)) + "\",\"systems\":[\"electrical\"]}");
    assertEquals(summary, 1, getDevices("outlet").size());
    assertTrue(summary, summary.contains("160 cm at most along the walls from an outlet"));
    summary = run("{\"action\":\"check_systems\",\"room\":\"" + id(this.home.getRooms().get(1)) + "\"}");
    assertTrue(summary, !summary.contains("outlet_spacing"));
  }

  /**
   * A breaker with two poles is written "1/3", the directory of a panel prints its spaces in two
   * columns, and a directory is entered as it reads (#315, 8).
   */
  @Test
  public void testPanelDirectory() {
    addBedroom();
    String summary = run("{\"action\":\"add_panel\",\"wall\":\"" + id(wall(2)) + "\",\"offset\":100,\"label\":\"Main panel\",\"amps\":200,\"spaces\":40},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":200,\"y\":8},"
        + "{\"action\":\"add_circuit\",\"name\":\"Range\",\"panel\":\"Main panel\",\"breaker\":\"1/3\",\"amps\":40}");
    assertTrue(summary, summary.contains("1/3"));
    assertTrue(this.home.getProperty("assistantCircuits"), this.home.getProperty("assistantCircuits").contains("\"poles\":2"));
    summary = run("{\"action\":\"import_directory\",\"dry_run\":true,\"entries\":[{\"breaker\":25,\"label\":\"master bed & hall\"}]}");
    assertTrue(summary, summary.contains("Dry run of import_directory"));
    assertTrue(this.home.getProperty("assistantCircuits"), !this.home.getProperty("assistantCircuits").contains("master bed"));
    summary = run("{\"action\":\"import_directory\",\"assign\":true,\"entries\":[{\"breaker\":25,\"label\":\"master bed & hall\"},"
        + "{\"breaker\":25,\"name\":\"25b\",\"label\":\"foyer\"},{\"breaker\":\"2/4\",\"label\":\"Heat upstairs\",\"amps\":40},"
        + "{\"breaker\":6,\"label\":\"spare\"}]}");
    assertTrue(summary, summary.contains("4 circuits added"));
    assertTrue(summary, summary.contains("\"Master Bedroom\""));
    assertEquals(summary, "25", getDevices("outlet").get(0).getProperty("symbolCircuit"));
    summary = run("{\"action\":\"system_schedule\",\"type\":\"directory\"}");
    assertTrue(summary, summary.contains("Panel directory"));
    assertTrue(summary, summary.contains("40 spaces, 6 used, 34 free"));
    // Odd spaces at the left, even ones at the right
    assertTrue(summary, summary.contains("Main panel | 1 | Range (2-pole 1/3) | 40 | 2 | Heat upstairs [2/4] (2-pole 2/4) | 40"));
    assertTrue(summary, summary.contains("Main panel | 25 | master bed & hall [25] & foyer [25b] | 15 | 26 | - | -"));
    assertTrue(summary, summary.contains("Main panel | 39 | - | - | 40 | - | -"));
    assertEquals(summary, 20, summary.split("\nMain panel \\| ").length - 1);
  }

  /**
   * A cable that goes up to a device over the open air of a vaulted room goes around it in the walls,
   * and a circuit whose new way would be worse keeps its cables when its panel moves (#322, 1).
   */
  @Test
  public void testCircuitAroundAVaultedRoom() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Laundry\",\"x\":0,\"y\":0,\"width\":300,\"depth\":400,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Family Room\",\"x\":310,\"y\":0,\"width\":590,\"depth\":400,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_level\",\"name\":\"Up\",\"elevation\":262,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Bedroom 3\",\"level\":\"Up\",\"x\":600,\"y\":0,\"width\":300,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    Room family = this.home.getRooms().get(1);
    String summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(family) + "\"],\"ceiling_height\":530}");
    assertTrue(summary, summary.contains("Modified"));
    summary = run("{\"action\":\"add_panel\",\"x\":8,\"y\":200,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Bedroom 3\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"level\":\"Up\",\"x\":608,\"y\":200,\"circuit\":\"Bedroom 3\"}");
    assertEquals(summary, 1, getDevices("panel").size());
    assertEquals(summary, 1, getDevices("outlet").size());
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"Bedroom 3\"}");
    assertTrue(summary, summary.contains("Routed the circuit \"Bedroom 3\": 1 cable"));
    assertTrue(summary, !summary.contains("[run_in_room]"));
    String routed = summary + " " + getRuns().get(0).getProperty("systemsRun");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(routed + summary, !summary.contains("[run_in_room]"));
    // No part of the cable crosses the open air of the family room under the upper floor
    for (double [] point : getPoints(getRuns().get(0))) {
      assertFalse(summary + " " + point [0] + "," + point [1] + "," + point [2],
          point [0] > 320 && point [0] < 590 && point [1] > 10 && point [1] < 390 && point [2] < 530);
    }
    // Moved, the panel takes the cable along
    HomePieceOfFurniture panel = getDevices("panel").get(0);
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"offset\":120}");
    assertTrue(summary, summary.contains("1 run of 1 circuit (Bedroom 3)"));
    assertTrue(summary, !summary.contains("[run_in_room]"));
  }

  /**
   * A circuit whose new way would cross a window keeps the cables it has when its panel moves, and
   * modify_circuit gives a circuit its keepout and its strategy (#322, 1).
   */
  @Test
  public void testCircuitKeepsItsRunsRatherThanAWorseWay() {
    addBedroom();
    String summary = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz window\",\"x\":300,\"y\":405},"
        + "{\"action\":\"add_panel\",\"wall\":\"" + id(wall(3)) + "\",\"offset\":100,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"A\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"outlet\",\"x\":300,\"y\":392,\"circuit\":\"A\"}");
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"A\"}");
    assertTrue(summary, !summary.contains("[run_through_opening]"));
    List<double []> points = getPoints(getRuns().get(0));
    // Straight up in the wall under the window from now on
    summary = run("{\"action\":\"modify_circuit\",\"name\":\"A\",\"strategy\":\"direct\",\"keepout\":[\"Master Bedroom\"]}");
    assertTrue(summary, summary.contains("strategy direct"));
    assertTrue(summary, summary.contains("routed out of"));
    summary = run("{\"action\":\"modify_circuit\",\"name\":\"A\",\"keepout\":false}");
    assertTrue(summary, !summary.contains("routed out of"));
    summary = run("{\"action\":\"modify_circuit\",\"name\":\"A\",\"keepout\":[\"Nowhere\"]}");
    assertTrue(summary, summary.contains("no room has the id or the name \"Nowhere\""));
    HomePieceOfFurniture panel = getDevices("panel").get(0);
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"offset\":200}");
    assertTrue(summary, summary.contains("the circuit \"A\" keeps the runs it had"));
    assertTrue(summary, summary.contains("its new way [run_through_opening] crosses the opening of "));
    assertTrue(summary, !summary.contains("null \""));
    assertTrue(summary, summary.contains("modify_circuit"));
    assertEquals(summary, 1, getRuns().size());
    List<double []> kept = getPoints(getRuns().get(0));
    assertEquals(summary, points.size(), kept.size());
    for (int i = 0; i < points.size(); i++) {
      assertEquals(summary, points.get(i) [0], kept.get(i) [0], 0.01);
      assertEquals(summary, points.get(i) [1], kept.get(i) [1], 0.01);
    }
    // Along the walls again, it follows its panel
    summary = run("{\"action\":\"modify_circuit\",\"name\":\"A\",\"strategy\":false},"
        + "{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"offset\":250}");
    assertTrue(summary, summary.contains("1 run of 1 circuit (A)"));
    assertTrue(summary, !summary.contains("keeps the runs it had"));
  }

  /**
   * A cable that goes up to a light of the upper level doesn't rise in the opening of a door of that level,
   * when the circuit is routed and when its panel moves, and the answer names its runs by their id (#328, 1 and 2).
   */
  @Test
  public void testCircuitUpBesideADoorOfTheUpperLevel() {
    addBedroom();
    addUpperLevel();
    // A door of the upper level in the wall the closest to the light: the foot of the cable would be in its opening
    String summary = run("{\"action\":\"select_level\",\"level\":\"Up\"},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":250,\"y\":-5},"
        + "{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"x\":250,\"y\":60,\"label\":\"Bath light\"}");
    HomePieceOfFurniture door = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.isDoorOrWindow() && piece.getLevel() == this.home.getLevels().get(1)) {
        door = piece;
      }
    }
    assertNotNull(summary, door);
    assertEquals(summary, 1, getDevices("ceiling_light").size());
    assertSame(summary, this.home.getLevels().get(1), getDevices("ceiling_light").get(0).getLevel());
    summary = run("{\"action\":\"select_level\",\"level\":\"" + this.home.getLevels().get(0).getName() + "\"},"
        + "{\"action\":\"add_panel\",\"wall\":\"" + id(wall(3)) + "\",\"offset\":100,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Bonus bath\",\"panel\":\"Main panel\",\"amps\":20},"
        + "{\"action\":\"modify_device\",\"ids\":[\"" + id(getDevices("ceiling_light").get(0)) + "\"],\"circuit\":\"Bonus bath\"}");
    assertEquals(summary, 1, getDevices("panel").size());
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"Bonus bath\"}");
    assertTrue(summary, summary.contains("Routed the circuit \"Bonus bath\": 1 cable"));
    assertTrue(summary, !summary.contains("null \""));
    assertTrue(summary, !summary.contains("[run_through_opening]"));
    String routed = summary + " " + getRuns().get(0).getProperty("systemsRun");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(routed + summary, !summary.contains("[run_through_opening]"));
    assertTrue(routed + summary, !summary.contains("- warning [run_"));
    // No part of the cable is in the opening of the door of the upper level, 262 cm above
    for (double [] point : getPoints(getRuns().get(0))) {
      assertFalse(routed, point [0] > 205 && point [0] < 295 && Math.abs(point [1] + 5) < 6 && point [2] > 263 && point [2] < 262 + 205);
    }
    // Moved, the panel takes the cable along, beside the door still
    HomePieceOfFurniture panel = getDevices("panel").get(0);
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"offset\":250}");
    assertTrue(summary, summary.contains("1 run of 1 circuit (Bonus bath)"));
    assertTrue(summary, !summary.contains("keeps the runs it had"));
    assertTrue(summary, !summary.contains("[run_through_opening]"));
    assertTrue(summary, !summary.contains("null \""));
    routed = summary + " " + getRuns().get(0).getProperty("systemsRun");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(routed + summary, !summary.contains("[run_through_opening]"));
    assertTrue(routed + summary, !summary.contains("- warning [run_"));
    // A light of the wall over that door, on a circuit of its own: its cable goes up beside the door too
    summary = run("{\"action\":\"select_level\",\"level\":\"Up\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Door light\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"add_device\",\"type\":\"wall_light\",\"x\":250,\"y\":2,\"height\":225,\"circuit\":\"Door light\"}");
    assertEquals(summary, 1, getDevices("wall_light").size());
    assertSame(summary, this.home.getLevels().get(1), getDevices("wall_light").get(0).getLevel());
    summary = run("{\"action\":\"route_circuit\",\"circuit\":\"Door light\"}");
    assertTrue(summary, summary.contains("Routed the circuit \"Door light\": 1 cable"));
    assertTrue(summary, !summary.contains("[run_through_opening]"));
    routed = summary + " " + getRuns().get(1).getProperty("systemsRun");
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(routed + summary, !summary.contains("- warning [run_"));
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"offset\":150}");
    assertTrue(summary, summary.contains("2 runs of 2 circuits (Bonus bath, Door light)"));
    assertTrue(summary, !summary.contains("keeps the runs it had"));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("- warning [run_"));
  }

  /**
   * A circuit whose only new way crosses a door of the upper level, where the cable it has doesn't, keeps
   * that cable when its panel moves, and the answer names the circuit, the problem and the door (#328, 1).
   */
  @Test
  public void testCircuitKeepsItsRunsRatherThanADoorOfTheUpperLevel() {
    addBedroom();
    addUpperLevel();
    // A wall of the upper level that is all door, and a light over that door
    String summary = run("{\"action\":\"select_level\",\"level\":\"Up\"},"
        + "{\"action\":\"add_wall\",\"x1\":200,\"y1\":200,\"x2\":300,\"y2\":200,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":250,\"y\":200},"
        + "{\"action\":\"add_device\",\"type\":\"wall_light\",\"x\":250,\"y\":207,\"height\":225,\"label\":\"Door light\"}");
    assertEquals(summary, 1, getDevices("wall_light").size());
    HomePieceOfFurniture light = getDevices("wall_light").get(0);
    assertSame(summary, this.home.getLevels().get(1), light.getLevel());
    HomePieceOfFurniture door = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.isDoorOrWindow() && piece.getLevel() == this.home.getLevels().get(1)) {
        door = piece;
      }
    }
    assertNotNull(summary, door);
    summary = run("{\"action\":\"select_level\",\"level\":\"" + this.home.getLevels().get(0).getName() + "\"},"
        + "{\"action\":\"add_panel\",\"wall\":\"" + id(wall(3)) + "\",\"offset\":100,\"label\":\"Main panel\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Bonus bath\",\"panel\":\"Main panel\",\"amps\":15},"
        + "{\"action\":\"modify_device\",\"ids\":[\"" + id(light) + "\"],\"circuit\":\"Bonus bath\"}");
    HomePieceOfFurniture panel = getDevices("panel").get(0);
    // The cable it has goes up in the wall of the panel, 100 cm from its start at (-5, 405), and comes down
    // to the light from over the ceiling of the upper level
    summary = run("{\"action\":\"add_run\",\"system\":\"electrical.lighting\",\"circuit\":\"Bonus bath\",\"status\":\"assumed\","
        + "\"from\":\"" + id(panel) + "\",\"to\":\"" + id(light) + "\",\"points\":[[-5,305,150],[-5,305,522],[-5,200,522],[250,200,522],[250,200,487]]}");
    assertEquals(summary, 1, getRuns().size());
    List<double []> points = getPoints(getRuns().get(0));
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary + getRuns().get(0).getProperty("systemsRun"), !summary.contains("- warning [run_"));
    summary = run("{\"action\":\"modify_device\",\"ids\":[\"" + id(panel) + "\"],\"offset\":140}");
    assertTrue(summary, summary.contains("the circuit \"Bonus bath\" keeps the runs it had"));
    assertTrue(summary, summary.contains("its new way [run_through_opening] crosses the opening of " + id(door) + " \"Zz door\""));
    assertTrue(summary, !summary.contains("null \""));
    assertEquals(summary, 1, getRuns().size());
    List<double []> kept = getPoints(getRuns().get(0));
    assertEquals(summary, points.size(), kept.size());
    for (int i = 0; i < points.size(); i++) {
      assertEquals(summary, points.get(i) [0], kept.get(i) [0], 0.01);
      assertEquals(summary, points.get(i) [1], kept.get(i) [1], 0.01);
      assertEquals(summary, points.get(i) [2], kept.get(i) [2], 0.01);
    }
    summary = run("{\"action\":\"check_systems\"}");
    assertTrue(summary, !summary.contains("[run_through_opening]"));
  }

  /**
   * A line of a directory changes the circuit that is in its space, keeps its amps, and its label names
   * the rooms of the floor it tells, an entry for a foyer and a room for a bedroom (#322, 2).
   */
  @Test
  public void testDirectoryChangesTheCircuitsOfItsSpaces() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bathroom\",\"x\":0,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Master Bathroom\",\"x\":310,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Hallway Front (under upstairs hallway)\",\"x\":620,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Entryway\",\"x\":930,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_level\",\"name\":\"Up\",\"elevation\":262,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Upstairs Bathroom 1\",\"level\":\"Up\",\"x\":0,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Upstairs Hallway\",\"level\":\"Up\",\"x\":310,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Upstairs Room 2\",\"level\":\"Up\",\"x\":620,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_rectangular_room\",\"name\":\"Bedroom Hallway\",\"level\":\"Up\",\"x\":930,\"y\":0,\"width\":300,\"depth\":300,\"thickness\":10,\"height\":250}");
    assertEquals(8, this.home.getRooms().size());
    String summary = run("{\"action\":\"select_level\",\"level\":\"" + this.home.getLevels().get(0).getName() + "\"},"
        + "{\"action\":\"add_panel\",\"x\":8,\"y\":150,\"label\":\"Main panel\",\"amps\":200,\"spaces\":40},"
        + "{\"action\":\"add_circuit\",\"name\":\"Up bath, hall & foyer\",\"panel\":\"Main panel\",\"breaker\":25,\"amps\":20},"
        + "{\"action\":\"add_circuit\",\"name\":\"Bedroom 2\",\"panel\":\"Main panel\",\"breaker\":33,\"amps\":20,"
        + "\"description\":\"Bedroom 2 = Upstairs Room 2\"},"
        + "{\"action\":\"add_circuit\",\"name\":\"Range\",\"panel\":\"Main panel\",\"breaker\":\"1/3\",\"amps\":40}");
    assertEquals(summary, 1, getDevices("panel").size());
    String entries = "\"entries\":[{\"breaker\":25,\"label\":\"up bath & hall & foyer\"},{\"breaker\":33,\"label\":\"bedroom 2\"}]";
    summary = run("{\"action\":\"import_directory\",\"panel\":\"Main panel\"," + entries + ",\"dry_run\":true}");
    assertTrue(summary, summary.contains("0 circuits would be added and 2 changed"));
    assertTrue(summary, summary.contains("changed: 25 \"Up bath, hall & foyer\" 20 A"));
    assertTrue(summary, summary.contains("\"Upstairs Bathroom 1\""));
    assertTrue(summary, summary.contains("\"Upstairs Hallway\""));
    assertTrue(summary, summary.contains("\"Entryway\""));
    assertTrue(summary, !summary.contains("\"Master Bathroom\""));
    assertTrue(summary, !summary.contains("\"Bathroom\""));
    // "up" limits the hall to the upper level, whatever the name of a hallway of the ground floor tells (#328, 3)
    assertTrue(summary, !summary.contains("Hallway Front"));
    assertTrue(summary, !summary.contains("\"Bedroom Hallway\""));
    assertTrue(summary, !summary.contains("names 2 rooms"));
    assertTrue(summary, !summary.contains("without circuit"));
    // The devices without circuit of its rooms are named
    run("{\"action\":\"add_device\",\"type\":\"ceiling_light\",\"level\":\"Up\",\"x\":460,\"y\":150}");
    HomePieceOfFurniture hallLight = getDevices("ceiling_light").get(0);
    assertSame(this.home.getLevels().get(1), hallLight.getLevel());
    summary = run("{\"action\":\"import_directory\",\"panel\":\"Main panel\"," + entries + ",\"dry_run\":true}");
    assertTrue(summary, summary.contains("(1 electrical device without circuit: " + id(hallLight) + ")"));
    assertTrue(summary, summary.contains("changed: 33 \"Bedroom 2\" 20 A \"bedroom 2\": " + id(this.home.getRooms().get(6)) + " \"Upstairs Room 2\""));
    assertTrue(this.home.getProperty("assistantCircuits"), !this.home.getProperty("assistantCircuits").contains("bedroom 2"));
    // Entered, it adds no circuit
    summary = run("{\"action\":\"import_directory\",\"panel\":\"Main panel\"," + entries + "}");
    assertTrue(summary, summary.contains("0 circuits added, 2 changed"));
    String circuits = this.home.getProperty("assistantCircuits");
    assertEquals(circuits, 3, circuits.split("\"name\"").length - 1);
    assertTrue(circuits, circuits.contains("up bath & hall & foyer"));
    assertTrue(circuits, !circuits.contains("\"amps\":15"));
    // The rooms given in an entry, a word that names several rooms, and one space of a breaker with two poles
    summary = run("{\"action\":\"import_directory\",\"panel\":\"Main panel\",\"dry_run\":true,\"entries\":["
        + "{\"breaker\":33,\"label\":\"bedroom 2\",\"rooms\":[\"" + id(this.home.getRooms().get(7)) + "\"]},"
        + "{\"breaker\":7,\"label\":\"hall\"},{\"breaker\":3,\"label\":\"range\"}]}");
    assertTrue(summary, summary.contains("1 circuit would be added and 2 changed"));
    assertTrue(summary, summary.contains("\"Bedroom Hallway\" (given with \"rooms\")"));
    assertTrue(summary, summary.contains("added: 7 \"7\" 15 A \"hall\""));
    assertTrue(summary, summary.contains("\"hall\" names 3 rooms"));
    assertTrue(summary, summary.contains("changed: 1/3 \"Range\" 40 A"));
    summary = run("{\"action\":\"import_directory\",\"panel\":\"Main panel\",\"dry_run\":true,\"entries\":["
        + "{\"breaker\":33,\"label\":\"bedroom 2\",\"rooms\":[\"Nowhere\"]}]}");
    assertTrue(summary, summary.contains("no room has the id or the name \"Nowhere\""));
  }

  /**
   * modify_room names the colors it sets, and tells when the ceiling they color is hidden (#322, 3).
   */
  @Test
  public void testModifyRoomNamesItsColors() {
    Room room = addBedroom();
    String summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(room) + "\"],\"ceiling_color\":\"#FFFFFF\",\"floor_color\":\"#806040\"}");
    assertTrue(summary, summary.contains("floor color #806040"));
    assertTrue(summary, summary.contains("ceiling color #FFFFFF"));
    assertTrue(summary, !summary.contains("the ceiling is hidden"));
    summary = run("{\"action\":\"modify_room\",\"ids\":[\"" + id(room) + "\"],\"ceiling_visible\":false,\"ceiling_color\":\"#EEEEEE\"}");
    assertTrue(summary, summary.contains("ceiling color #EEEEEE (the ceiling is hidden, so the color won't show"));
  }
}

/*
 * AssistantRunCommandsTest.java 4 dec. 2026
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

import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeAssistantContext;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeItemTags;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * Tests the commands that change the runs once they exist - their size, their system, their ends and
 * their points, split and join, their list - and low voltage as systems of its own: its layers, its
 * devices, the cables that go home to the media panel, its checks and its schedule.
 */
public class AssistantRunCommandsTest {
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

  /**
   * A room of 5 m x 4 m inside walls 10 cm thick, its top wall from (-5, -5) to (505, -5).
   */
  private void addRoom() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Office\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
  }

  private HomePieceOfFurniture addDataRun() {
    String answer = run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[0,-5,30],[0,-5,260],[300,-5,260],[300,-5,30]]}");
    assertTrue(answer, answer.contains("Added the run"));
    return last();
  }

  @Test
  public void testModifyRunChangesSizeSystemStatusAndCircuit() {
    addRoom();
    HomePieceOfFurniture piece = addDataRun();
    String runId = id(piece);
    Content model = piece.getModel();
    assertEquals("Cat6", getRun(piece).size);
    assertEquals("Cable Cat6", piece.getName());
    assertTrue(HomeItemTags.getTags(piece).contains("lowvoltage.data"));

    String answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"size\":\"Cat6A\",\"status\":\"proposed\",\"circuit\":\"LV-1\"}");
    assertTrue(answer, answer.contains("Modified the run " + runId));
    assertTrue(answer, answer.contains("size Cat6A"));
    HomeSystems.Run run = getRun(piece);
    assertEquals("Cat6A", run.size);
    assertEquals("proposed", run.status);
    assertEquals("LV-1", run.circuit);
    assertEquals("Cable Cat6A", piece.getName());
    assertEquals("The run keeps its id", runId, id(piece));
    assertEquals(4, run.points.length);
    assertEquals(760, run.length, 1);
    assertTrue(piece.getDescription(), piece.getDescription().contains("circuit LV-1"));

    // An other system: its usual size, its tags and its name follow
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"system\":\"coax\",\"circuit\":false}");
    assertTrue(answer, answer.contains("system lowvoltage.coax"));
    run = getRun(piece);
    assertEquals("lowvoltage.coax", run.system);
    assertEquals("RG6", run.size);
    assertNull(run.circuit);
    assertTrue(HomeItemTags.getTags(piece).contains("lowvoltage.coax"));
    assertFalse(HomeItemTags.getTags(piece).contains("lowvoltage.data"));
    assertEquals("lowvoltage.coax", HomeSystems.getLayer(piece));
    assertFalse("A cable of an other kind has an other model", model.equals(piece.getModel()));

    this.homeController.undo();
    assertEquals("lowvoltage.data", getRun(piece).system);
    assertEquals("Cat6A", getRun(piece).size);
    this.homeController.undo();
    assertEquals("Cat6", getRun(piece).size);
    assertEquals("Cable Cat6", piece.getName());
    assertEquals(model, piece.getModel());
    this.homeController.redo();
    assertEquals("Cat6A", getRun(piece).size);

    // What can't be done is told
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"system\":\"wifi\"}");
    assertTrue(answer, answer.contains("Couldn't run modify_run"));
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\"}");
    assertTrue(answer, answer.contains("give what changes"));
  }

  @Test
  public void testMoveInsertAndRemovePoints() {
    addRoom();
    HomePieceOfFurniture piece = addDataRun();
    String runId = id(piece);
    run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"status\":\"assumed\"}");
    assertEquals("assumed", getRun(piece).status);
    float x = piece.getX();

    // Points are numbered from 1
    String answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"move_point\":{\"index\":3,\"x\":400}}");
    assertTrue(answer, answer.contains("point 3 moved to (400, -5) at 260 cm"));
    assertTrue(answer, answer.contains("as_built"));
    assertTrue(answer, answer.contains("isn't routed again"));
    HomeSystems.Run run = getRun(piece);
    assertEquals(400, run.points [2][0], 0.01);
    assertEquals(-5, run.points [2][1], 0.01);
    assertEquals(260, run.points [2][2], 0.01);
    assertEquals("as_built", run.status);
    assertTrue(run.fixed);
    assertEquals("The piece follows its points", 200, piece.getX(), 1);
    assertTrue(piece.getWidth() > 399);

    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"insert_point\":{\"after\":2,\"x\":200,\"y\":100}}");
    assertTrue(answer, answer.contains("point 3 added at (200, 100) at 260 cm"));
    run = getRun(piece);
    assertEquals(5, run.points.length);
    assertEquals(100, run.points [2][1], 0.01);
    assertEquals(260, run.points [2][2], 0.01);
    assertEquals(400, run.points [3][0], 0.01);

    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"remove_point\":3}");
    assertTrue(answer, answer.contains("point 3 removed"));
    assertEquals(4, getRun(piece).points.length);
    assertEquals(400, getRun(piece).points [2][0], 0.01);

    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"height\":-12}");
    assertTrue(answer, answer.contains("every point is at -12 cm"));
    run = getRun(piece);
    assertEquals("The points that came one over the other are one", 3, run.points.length);
    assertEquals(-12, run.points [0][2], 0.01);
    assertEquals(500, run.length, 1);
    assertTrue(piece.getElevation() < 0);

    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"points\":[[0,0,10],[100,0,10],[100,100,10]],\"status\":\"assumed\"}");
    assertTrue(answer, answer.contains("3 points given"));
    run = getRun(piece);
    assertEquals(3, run.points.length);
    assertEquals("assumed", run.status);
    assertTrue("Edited points aren't routed again, whatever its status", run.fixed);
    assertEquals(200, run.length, 1);

    // Each change is undone alone
    this.homeController.undo();
    assertEquals(3, getRun(piece).points.length);
    assertEquals(-12, getRun(piece).points [0][2], 0.01);
    this.homeController.undo();
    this.homeController.undo();
    this.homeController.undo();
    this.homeController.undo();
    run = getRun(piece);
    assertEquals(4, run.points.length);
    assertEquals(300, run.points [2][0], 0.01);
    assertEquals("assumed", run.status);
    assertEquals(x, piece.getX(), 0.01);

    // Out of its points
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"move_point\":{\"index\":9,\"x\":0}}");
    assertTrue(answer, answer.contains("from 1 to 4"));
    answer = run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"remove_point\":[1,2,3]}");
    assertTrue(answer, answer.contains("keeps two points"));
    assertEquals(4, getRun(piece).points.length);
  }

  @Test
  public void testAttachEndsToDevices() {
    addRoom();
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(new ArrayList<Object>(this.home.getWalls()).get(0))
        + "\",\"offset\":200,\"side\":\"right\"}");
    HomePieceOfFurniture jack = last();
    HomePieceOfFurniture piece = addDataRun();
    String answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"to\":\"" + id(jack) + "\"}");
    assertTrue(answer, answer.contains("its end is attached to " + id(jack)));
    HomeSystems.Run run = getRun(piece);
    assertSame(jack, run.to);
    assertNull(run.from);
    double [] anchor = HomeSystems.getRunAnchor(this.home, jack, "lowvoltage.data");
    assertEquals("The end goes to the device", anchor [0], run.points [run.points.length - 1][0], 0.1);
    assertEquals(anchor [1], run.points [run.points.length - 1][1], 0.1);
    assertEquals(anchor [2], run.points [run.points.length - 1][2], 0.1);
    assertFalse(run("{\"action\":\"check_systems\"}").contains("run_detached"));

    answer = run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"to\":false}");
    assertTrue(answer, answer.contains("attached to no device"));
    assertNull(getRun(piece).to);
    this.homeController.undo();
    assertSame(jack, getRun(piece).to);
  }

  @Test
  public void testSplitAndJoinRuns() {
    addRoom();
    HomePieceOfFurniture piece = addDataRun();
    String runId = id(piece);
    run("{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"circuit\":\"LV-1\"}");
    int count = this.home.getFurniture().size();

    // 230 cm up, then 100 cm along the ceiling
    String answer = run("{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"at\":330}");
    assertTrue(answer, answer.contains("Split the run " + runId));
    assertEquals(count + 1, this.home.getFurniture().size());
    HomePieceOfFurniture second = last();
    HomeSystems.Run firstRun = getRun(piece);
    HomeSystems.Run secondRun = getRun(second);
    assertEquals(3, firstRun.points.length);
    assertEquals(100, firstRun.points [2][0], 0.01);
    assertEquals(260, firstRun.points [2][2], 0.01);
    assertEquals(330, firstRun.length, 1);
    assertEquals(3, secondRun.points.length);
    assertEquals(100, secondRun.points [0][0], 0.01);
    assertEquals(430, secondRun.length, 1);
    assertEquals("lowvoltage.data", secondRun.system);
    assertEquals("Cat6", secondRun.size);
    assertEquals("LV-1", secondRun.circuit);
    assertEquals(firstRun.status, secondRun.status);
    assertTrue(answer, answer.contains(id(second)));

    // One undo step for the whole split
    this.homeController.undo();
    assertEquals(count, this.home.getFurniture().size());
    assertEquals(4, getRun(piece).points.length);
    assertEquals(760, getRun(piece).length, 1);
    this.homeController.redo();
    assertEquals(count + 1, this.home.getFurniture().size());
    second = last();

    // At one of its points
    answer = run("{\"action\":\"split_run\",\"id\":\"" + id(second) + "\",\"point\":2}");
    assertTrue(answer, answer.contains("at its point 2"));
    HomePieceOfFurniture third = last();
    assertEquals(2, getRun(second).points.length);
    assertEquals(2, getRun(third).points.length);
    answer = run("{\"action\":\"split_run\",\"id\":\"" + id(third) + "\",\"point\":1}");
    assertTrue(answer, answer.contains("Couldn't run split_run"));

    // Joined again, whatever the order
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + id(third) + "\",\"" + id(second) + "\"]}");
    assertTrue(answer, answer.contains("Joined the runs"));
    assertFalse(this.home.getFurniture().contains(second));
    assertEquals(3, getRun(third).points.length);
    assertEquals(100, getRun(third).points [0][0], 0.01);
    assertEquals(30, getRun(third).points [2][2], 0.01);
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(third) + "\"]}");
    assertTrue(answer, answer.contains("Joined the runs"));
    assertEquals(1, getRuns().size());
    HomeSystems.Run joined = getRun(piece);
    assertEquals(5, joined.points.length);
    assertEquals(760, joined.length, 1);
    this.homeController.undo();
    assertEquals(2, getRuns().size());
    assertEquals(3, getRun(piece).points.length);

    // Runs that don't meet, or of two sizes
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[0,300,30],[100,300,30]]}");
    HomePieceOfFurniture far = last();
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(far) + "\"]}");
    assertTrue(answer, answer.contains("no end of"));
    run("{\"action\":\"modify_run\",\"id\":\"" + id(far) + "\",\"size\":\"Cat5e\"}");
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(far) + "\"]}");
    assertTrue(answer, answer.contains("don't have the same size"));
  }

  @Test
  public void testListRunsAndDescribeItem() {
    addRoom();
    HomePieceOfFurniture data = addDataRun();
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"circuit\":\"B-1\",\"points\":[[600,300,30],[900,300,30]]}");
    HomePieceOfFurniture power = last();
    String answer = run("{\"action\":\"list_runs\"}");
    assertTrue(answer, answer.contains("Runs: 2, 10.6 m in all"));
    assertTrue(answer, answer.contains(id(data) + " \"Cable Cat6\": lowvoltage.data, Cat6, 7.6 m"));
    assertTrue(answer, answer.contains("as_built"));
    assertTrue(answer, answer.contains("4 points"));
    answer = run("{\"action\":\"list_runs\",\"system\":\"lowvoltage\"}");
    assertTrue(answer, answer.contains("Runs (lowvoltage): 1"));
    assertFalse(answer, answer.contains(id(power) + " "));
    answer = run("{\"action\":\"list_runs\",\"circuit\":\"B-1\"}");
    assertTrue(answer, answer.contains(id(power)));
    assertFalse(answer, answer.contains(id(data) + " "));
    answer = run("{\"action\":\"list_runs\",\"status\":\"assumed\"}");
    assertTrue(answer, answer.contains("none"));
    // The run that goes through a room
    answer = run("{\"action\":\"list_runs\",\"where\":\"Office\"}");
    assertTrue(answer, answer.contains(id(data)));
    assertFalse(answer, answer.contains(id(power) + " "));

    answer = run("{\"action\":\"describe_item\",\"id\":\"" + id(data) + "\"}");
    assertTrue(answer, answer.contains("run of lowvoltage.data, size Cat6, 7.6 m long"));
    assertTrue(answer, answer.contains("4 points numbered from 1"));
    assertTrue(answer, answer.contains("1: 0, -5, 30; 2: 0, -5, 260; 3: 300, -5, 260; 4: 300, -5, 30"));
  }

  @Test
  public void testEditedRunIsKeptInTheFileOfTheHome() throws Exception {
    addRoom();
    HomePieceOfFurniture piece = addDataRun();
    run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"size\":\"Cat6A\",\"move_point\":{\"index\":3,\"x\":420},"
        + "\"insert_point\":{\"after\":3,\"x\":420,\"y\":120,\"height\":260}}");
    File file = File.createTempFile("runs", ".sh3d");
    file.deleteOnExit();
    new HomeFileRecorder().writeHome(this.home, file.getPath());
    Home reopened = new HomeFileRecorder().readHome(file.getPath());
    HomePieceOfFurniture reopenedPiece = null;
    for (HomePieceOfFurniture other : reopened.getFurniture()) {
      if (HomeSystems.isRun(other)) {
        reopenedPiece = other;
      }
    }
    assertNotNull(reopenedPiece);
    HomeSystems.Run run = HomeSystems.getRun(reopened, reopenedPiece);
    assertEquals("Cat6A", run.size);
    assertEquals(5, run.points.length);
    assertEquals(420, run.points [2][0], 0.01);
    assertEquals(120, run.points [3][1], 0.01);
    assertTrue(run.fixed);
    assertEquals(piece.getWidth(), reopenedPiece.getWidth(), 0.01);
    assertEquals("lowvoltage.data", HomeSystems.getLayer(reopenedPiece));
    assertEquals(5, HomeSystems.getRunPoints(reopenedPiece).length);
  }

  @Test
  public void testLowVoltageSystemsAndDevices() {
    // Each low voltage system is a layer of its trade, with its sizes
    for (String system : new String [] {"lowvoltage.data", "lowvoltage.phone", "lowvoltage.coax", "lowvoltage.fiber",
                                        "lowvoltage.security", "lowvoltage.audio", "lowvoltage.control"}) {
      assertTrue(system, HomeSystems.getLayers().contains(system));
      assertTrue(system, HomeSystems.getRunSystems().contains(system));
      assertEquals(system, system, HomeSystems.parseLayer(system));
      assertFalse(system, HomeSystems.getRunSizes(system).isEmpty());
    }
    assertTrue(HomeSystems.getLayers().contains("lowvoltage"));
    assertTrue("The layer of the homes made before stays", HomeSystems.getLayers().contains("electrical.low_voltage"));
    assertEquals("Cat6", HomeSystems.getRunSizes("lowvoltage.data").get(0));
    assertEquals("RG6", HomeSystems.getRunSizes("lowvoltage.coax").get(0));
    assertEquals("Low voltage: data", HomeSystems.getLayerLabel("lowvoltage.data"));
    assertEquals("lowvoltage", HomeSystems.getPreset("low voltage"));

    String [][] types = {{"data", "lowvoltage.data", "wall"}, {"tv", "lowvoltage.coax", "wall"}, {"phone", "lowvoltage.phone", "wall"},
        {"fiber", "lowvoltage.fiber", "wall"}, {"ont", "lowvoltage.fiber", "wall"}, {"demarc", "lowvoltage.phone", "wall"},
        {"media_panel", "lowvoltage.data", "wall"}, {"patch_panel", "lowvoltage.data", "wall"},
        {"network_switch", "lowvoltage.data", "wall"}, {"router", "lowvoltage.data", "wall"},
        {"access_point", "lowvoltage.data", "ceiling"}, {"keypad", "lowvoltage.security", "wall"},
        {"motion_sensor", "lowvoltage.security", "wall"}, {"contact", "lowvoltage.security", "wall"},
        {"camera", "lowvoltage.security", "wall"}, {"ceiling_camera", "lowvoltage.security", "ceiling"},
        {"smoke_detector", "lowvoltage.security", "ceiling"}, {"speaker", "lowvoltage.audio", "wall"},
        {"ceiling_speaker", "lowvoltage.audio", "ceiling"}, {"volume_control", "lowvoltage.audio", "wall"},
        {"doorbell", "lowvoltage.control", "wall"}, {"chime", "lowvoltage.control", "wall"},
        {"thermostat", "lowvoltage.control", "wall"}};
    List<HomeSystems.DeviceType> deviceTypes = HomeSystems.getDeviceTypes();
    for (String [] expected : types) {
      HomeSystems.DeviceType found = null;
      for (HomeSystems.DeviceType type : deviceTypes) {
        if (type.name.equals(expected [0])) {
          found = type;
        }
      }
      assertNotNull(expected [0], found);
      assertEquals(expected [0], expected [1], found.system);
      assertEquals(expected [0], expected [2], found.mount);
      assertEquals(expected [0], "lowvoltage", found.category);
      assertNotNull(expected [0] + " has a symbol", HomeSystems.createPlanIcon(expected [0], null));
      HomePieceOfFurniture preview = HomeSystems.createPreviewPiece(expected [0]);
      assertNotNull(expected [0] + " has a model", preview);
      assertTrue(expected [0], preview.getWidth() > 1 && preview.getHeight() > 0.5);
    }
    // The words that name them
    addRoom();
    String wall = id(new ArrayList<Object>(this.home.getWalls()).get(0));
    String answer = run("{\"action\":\"add_device\",\"type\":\"wireless access point\",\"x\":250,\"y\":200}");
    assertTrue(answer, answer.contains("access_point"));
    assertEquals("lowvoltage.data", HomeSystems.getLayer(last()));
    assertTrue(HomeItemTags.getTags(last()).contains("lowvoltage"));
    assertTrue(last().getElevation() > 200);
    answer = run("{\"action\":\"add_device\",\"type\":\"structured_media_panel\",\"wall\":\"" + wall + "\",\"offset\":60,\"side\":\"right\"}");
    assertTrue(answer, answer.contains("media_panel"));
    assertEquals(76, last().getHeight(), 0.5);
    answer = run("{\"action\":\"list_devices\"}");
    assertTrue(answer, answer.contains("- camera: Camera, lowvoltage.security, on a wall, center at 240"));
    assertTrue(HomeAssistantContext.getCommandReference().contains("\"action\":\"modify_run\""));
  }

  @Test
  public void testDeviceOfAnOlderHomeKeepsItsLayer() {
    addRoom();
    String wall = id(new ArrayList<Object>(this.home.getWalls()).get(0));
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + wall + "\",\"offset\":100,\"side\":\"right\"}");
    HomePieceOfFurniture jack = last();
    assertEquals("lowvoltage.data", HomeSystems.getLayer(jack));
    // As a home saved before low voltage had its systems kept it
    jack.setProperty(HomeItemTags.TAGS_PROPERTY, "electrical,electrical.low_voltage");
    assertEquals("electrical.low_voltage", HomeSystems.getLayer(jack));
    assertTrue(HomeSystems.isShown(jack, "electrical"));
    assertEquals(1, HomeSystems.getLayerPieces(this.home, "electrical.low_voltage").size());
    assertEquals(1, HomeSystems.getLayerPieces(this.home, "electrical").size());
    // Its runs too
    String answer = run("{\"action\":\"add_run\",\"system\":\"electrical.low_voltage\",\"points\":[[0,-5,30],[100,-5,30]]}");
    assertTrue(answer, answer.contains("electrical.low_voltage"));
    assertEquals("electrical.low_voltage", HomeSystems.getLayer(last()));
    assertTrue(HomeSystems.isRunShown(last(), "lowvoltage"));
    assertTrue(HomeSystems.isRunShown(last(), "electrical"));
  }

  @Test
  public void testLowVoltageCableGoesHomeToTheMediaPanel() {
    addRoom();
    List<Object> walls = new ArrayList<Object>(this.home.getWalls());
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(walls.get(0)) + "\",\"offset\":350,\"side\":\"right\"}");
    HomePieceOfFurniture jack = last();
    // No head end yet
    String answer = run("{\"action\":\"add_run\",\"from\":\"" + id(jack) + "\"}");
    assertTrue(answer, answer.contains("structured media panel"));
    assertEquals(0, getRuns().size());

    run("{\"action\":\"add_device\",\"type\":\"media_panel\",\"wall\":\"" + id(walls.get(2)) + "\",\"offset\":100,\"side\":\"right\"}");
    HomePieceOfFurniture panel = last();
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(jack) + "\"}");
    assertTrue(answer, answer.contains("goes home to the media panel " + id(panel)));
    assertEquals(1, getRuns().size());
    HomeSystems.Run run = getRun(getRuns().get(0));
    assertEquals("lowvoltage.data", run.system);
    assertEquals("Cat6", run.size);
    assertSame(jack, run.from);
    assertSame(panel, run.to);
    assertEquals("assumed", run.status);
    assertFalse(run.fixed);

    // A TV outlet gets coax, with the size asked
    run("{\"action\":\"add_device\",\"type\":\"tv\",\"wall\":\"" + id(walls.get(1)) + "\",\"offset\":200,\"side\":\"right\"}");
    HomePieceOfFurniture tv = last();
    answer = run("{\"action\":\"add_run\",\"from\":\"" + id(tv) + "\",\"size\":\"RG6 quad\"}");
    assertTrue(answer, answer.contains("lowvoltage.coax"));
    run = getRun(last());
    assertEquals("RG6 quad", run.size);
    assertSame(panel, run.to);

    // The schedule lists the jacks by room with their cable
    answer = run("{\"action\":\"system_schedule\",\"type\":\"low_voltage\"}");
    assertTrue(answer, answer.contains("Low voltage schedule"));
    assertTrue(answer, answer.contains("Office | Data outlet | " + id(jack) + " | lowvoltage.data | " + id(getRuns().get(0)) + " | Cat6 | "));
    assertTrue(answer, answer.contains("RG6 quad"));
    assertTrue(answer, answer.contains("2 cables come home"));
    assertTrue(answer, answer.contains("2 low voltage devices"));
    // And the materials sum the cable by system and size
    answer = run("{\"action\":\"system_schedule\",\"type\":\"materials\"}");
    assertTrue(answer, answer.contains("Cable | lowvoltage.coax | RG6 quad | 1 | "));
    assertTrue(answer, answer.contains("Cable | lowvoltage.data | Cat6 | 1 | "));

    // The run follows its jack as long as it is assumed
    run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"offset\":150}");
    HomeSystems.Run rerouted = null;
    for (HomePieceOfFurniture piece : getRuns()) {
      if (getRun(piece).from == jack) {
        rerouted = getRun(piece);
      }
    }
    assertNotNull(rerouted);
    assertEquals(jack.getX(), rerouted.points [0][0], 1);
    assertSame(panel, rerouted.to);
  }

  @Test
  public void testEditedRunIsNotRoutedAgain() {
    addRoom();
    List<Object> walls = new ArrayList<Object>(this.home.getWalls());
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(walls.get(0)) + "\",\"offset\":350,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"media_panel\",\"wall\":\"" + id(walls.get(2)) + "\",\"offset\":100,\"side\":\"right\"}");
    HomePieceOfFurniture jack = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    run("{\"action\":\"add_run\",\"from\":\"" + id(jack) + "\"}");
    HomePieceOfFurniture piece = getRuns().get(0);
    run("{\"action\":\"modify_run\",\"id\":\"" + id(piece) + "\",\"move_point\":{\"index\":2,\"height\":270},\"status\":\"assumed\"}");
    assertEquals("assumed", getRun(piece).status);
    double startX = getRun(piece).points [0][0];
    String answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"offset\":150}");
    assertTrue("The run stays in the home", this.home.getFurniture().contains(piece));
    assertEquals(startX, getRun(piece).points [0][0], 0.01);
    assertTrue(answer, answer.contains("still end"));
  }

  /**
   * Adds a data outlet and a media panel to the office with the cable that goes from one to the other,
   * and returns the outlet.
   */
  private HomePieceOfFurniture addJackWithCable() {
    addRoom();
    List<Object> walls = new ArrayList<Object>(this.home.getWalls());
    run("{\"action\":\"add_device\",\"type\":\"data\",\"wall\":\"" + id(walls.get(0)) + "\",\"offset\":350,\"side\":\"right\"},"
        + "{\"action\":\"add_device\",\"type\":\"media_panel\",\"wall\":\"" + id(walls.get(2)) + "\",\"offset\":100,\"side\":\"right\"}");
    HomePieceOfFurniture jack = this.home.getFurniture().get(this.home.getFurniture().size() - 2);
    run("{\"action\":\"add_run\",\"from\":\"" + id(jack) + "\"}");
    assertEquals(1, getRuns().size());
    return jack;
  }

  private static String points(HomeSystems.Run run) {
    return java.util.Arrays.deepToString(run.points);
  }

  @Test
  public void testRunSplitAndJoinedAgainFollowsItsDevices() {
    HomePieceOfFurniture jack = addJackWithCable();
    HomePieceOfFurniture piece = getRuns().get(0);
    String runId = id(piece);
    String before = points(getRun(piece));
    assertTrue(getRun(piece).points.length > 3);
    String answer = run("{\"action\":\"describe_item\",\"id\":\"" + runId + "\"}");
    assertTrue(answer, answer.contains(", routed again when its device moves"));

    // At one of its points
    answer = run("{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"point\":3}");
    assertTrue(answer, answer.contains("stay where they are when a device moves"));
    assertEquals(2, getRuns().size());
    assertTrue(getRun(piece).fixed);
    HomePieceOfFurniture second = last();
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(second) + "\"]}");
    assertTrue(answer, answer.contains("it is routed again when one of its devices moves"));
    assertFalse(answer, answer.contains("keep_route"));
    assertEquals(1, getRuns().size());
    assertEquals(before, points(getRun(piece)));
    assertFalse(getRun(piece).fixed);
    assertSame(jack, getRun(piece).from);
    assertNotNull(getRun(piece).to);
    answer = run("{\"action\":\"describe_item\",\"id\":\"" + runId + "\"}");
    assertTrue(answer, answer.contains(", routed again when its device moves"));
    assertFalse("Nothing of the split is left in the run", piece.getProperty("systemsRun").contains("split"));

    // Along one of its segments: the point of the cut isn't kept
    answer = run("{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"at\":100}");
    assertTrue(answer, answer.contains("Split the run"));
    second = last();
    // In the other order the second part keeps its id
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + id(second) + "\",\"" + runId + "\"]}");
    assertTrue(answer, answer.contains("it is routed again when one of its devices moves"));
    assertEquals(1, getRuns().size());
    piece = getRuns().get(0);
    assertEquals(before, points(getRun(piece)));
    assertFalse(getRun(piece).fixed);

    // And it does follow its outlet
    answer = run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"offset\":150}");
    assertTrue(answer, answer.contains("were routed again"));
    assertEquals(1, getRuns().size());
    assertEquals(jack.getX(), getRun(getRuns().get(0)).points [0][0], 1);
  }

  @Test
  public void testJoinedRunThatIsNotTheSplitOneStaysAndTellsIt() {
    HomePieceOfFurniture jack = addJackWithCable();
    HomePieceOfFurniture piece = getRuns().get(0);
    String runId = id(piece);
    run("{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"point\":3}");
    HomePieceOfFurniture second = last();
    // A point of a part is edited by hand
    run("{\"action\":\"modify_run\",\"id\":\"" + id(second) + "\",\"insert_point\":{\"after\":1,\"x\":200,\"y\":200},\"status\":\"assumed\"}");
    String answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(second) + "\"]}");
    assertTrue(answer, answer.contains("It stays where it is when a device moves; \"keep_route\":false on modify_run lets it follow them"));
    assertTrue(getRun(piece).fixed);
    answer = run("{\"action\":\"describe_item\",\"id\":\"" + runId + "\"}");
    assertTrue(answer, answer.contains(", not routed again when a device moves"));
    double startX = getRun(piece).points [0][0];
    run("{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"offset\":150}");
    assertEquals(startX, getRun(piece).points [0][0], 0.01);

    // Two runs drawn by hand
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[0,405,30],[0,405,260],[100,405,260]]},"
        + "{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[100,405,260],[300,405,260]]}");
    List<HomePieceOfFurniture> runs = getRuns();
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + id(runs.get(runs.size() - 2)) + "\",\"" + id(runs.get(runs.size() - 1)) + "\"]}");
    assertTrue(answer, answer.contains("It stays where it is when a device moves; \"keep_route\":false on modify_run lets it follow them"));
  }

  @Test
  public void testRunSplitTwiceFollowsItsDevicesOnceWhole() {
    addJackWithCable();
    HomePieceOfFurniture piece = getRuns().get(0);
    String runId = id(piece);
    String before = points(getRun(piece));
    assertTrue(before, getRun(piece).points.length > 4);
    run("{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"point\":3}");
    HomePieceOfFurniture second = last();
    run("{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"point\":2}");
    HomePieceOfFurniture third = last();
    assertEquals(3, getRuns().size());
    String answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(third) + "\"]}");
    assertTrue(answer, answer.contains("It stays where it is when a device moves"));
    assertTrue(getRun(piece).fixed);
    answer = run("{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(second) + "\"]}");
    assertTrue(answer, answer.contains("it is routed again when one of its devices moves"));
    assertEquals(before, points(getRun(piece)));
    assertFalse(getRun(piece).fixed);
  }

  @Test
  public void testUndoNamesOfRunAndStudCommands() {
    HomePieceOfFurniture jack = addJackWithCable();
    HomePieceOfFurniture piece = getRuns().get(0);
    String runId = id(piece);
    String wallId = id(new ArrayList<Object>(this.home.getWalls()).get(0));
    com.eteks.sweethome3d.viewcontroller.HomeMCPHandler handler = new com.eteks.sweethome3d.viewcontroller.HomeMCPHandler(
        this.home, this.preferences, this.homeController, "test");
    String [] commands = {
        "{\"action\":\"split_run\",\"id\":\"" + runId + "\",\"point\":3}",
        null,
        "{\"action\":\"modify_run\",\"id\":\"" + runId + "\",\"size\":\"Cat6A\"}",
        "{\"action\":\"set_wall_studs\",\"ids\":[\"" + wallId + "\"],\"spacing\":40.64}",
        "{\"action\":\"modify_device\",\"id\":\"" + id(jack) + "\",\"offset\":150}",
        "reroute"};
    int steps = 0;
    for (String command : commands) {
      if (command == null) {
        command = "{\"action\":\"join_runs\",\"ids\":[\"" + runId + "\",\"" + id(last()) + "\"]}";
      } else if (command.equals("reroute")) {
        // The run routed again when its outlet moved is a new one
        command = "{\"action\":\"reroute\",\"id\":\"" + id(getRuns().get(0)) + "\"}";
      }
      int count = this.homeController.getUndoHistory(50).size();
      String answer = text(handler, "apply_commands", "{\"commands\":[" + command + "]}");
      assertTrue(command + " " + answer, this.homeController.getUndoHistory(50).size() > count);
      steps++;
      assertEquals(command + " " + answer, "AI assistant edit", this.homeController.getUndoHistory(1).get(0));
    }
    assertEquals(1, getRuns().size());
    String history = text(handler, "get_history", "{}");
    assertTrue(history, history.contains("AI assistant edit"));
    String undone = text(handler, "undo", "{\"steps\":" + steps + "}");
    StringBuilder expected = new StringBuilder("Undid " + steps + " changes:");
    for (int i = 0; i < steps; i++) {
      expected.append("\n- AI assistant edit");
    }
    assertEquals(expected.toString(), undone.trim());
    assertEquals(1, getRuns().size());
    assertFalse(getRun(getRuns().get(0)).fixed);
    assertEquals("Cat6", getRun(getRuns().get(0)).size);
  }

  @SuppressWarnings("unchecked")
  private static String text(com.eteks.sweethome3d.viewcontroller.HomeMCPHandler handler, String name, String arguments) {
    java.util.Map<String, Object> response = (java.util.Map<String, Object>)com.eteks.sweethome3d.viewcontroller.JSONParser.parse(handler.handle(
        "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"tools/call\",\"params\":{\"name\":\"" + name + "\",\"arguments\":" + arguments + "}}"));
    StringBuilder text = new StringBuilder();
    for (Object content : (List<Object>)((java.util.Map<String, Object>)response.get("result")).get("content")) {
      if ("text".equals(((java.util.Map<String, Object>)content).get("type"))) {
        text.append(((java.util.Map<String, Object>)content).get("text")).append('\n');
      }
    }
    return text.toString();
  }

  @Test
  public void testChecksOfLowVoltage() {
    addRoom();
    // A power cable and a data cable side by side in the top wall for 3 m, then one apart
    run("{\"action\":\"add_run\",\"system\":\"electrical.power\",\"points\":[[50,-5,30],[350,-5,30]]},"
        + "{\"action\":\"add_run\",\"system\":\"data\",\"points\":[[50,-5,38],[350,-5,38]]},"
        + "{\"action\":\"add_run\",\"system\":\"coax\",\"points\":[[50,-5,120],[350,-5,120]]}");
    List<HomePieceOfFurniture> runs = getRuns();
    String answer = run("{\"action\":\"check_systems\"}");
    assertTrue(answer, answer.contains("info [lowvoltage_beside_power] " + id(runs.get(1))));
    assertTrue(answer, answer.contains("for 3 m in the walls"));
    assertFalse(answer, answer.contains("[lowvoltage_beside_power] " + id(runs.get(2))));
    assertFalse(answer, answer.contains("data_run_too_long"));
    // Moved up, it is told no more
    run("{\"action\":\"modify_run\",\"id\":\"" + id(runs.get(1)) + "\",\"height\":120}");
    answer = run("{\"action\":\"check_systems\"}");
    assertFalse(answer, answer.contains("lowvoltage_beside_power"));

    // More than 90 m of data cable
    run("{\"action\":\"add_run\",\"system\":\"lowvoltage.data\",\"points\":[[0,600,260],[9200,600,260]]}");
    answer = run("{\"action\":\"check_systems\"}");
    assertTrue(answer, answer.contains("warning [data_run_too_long] " + id(last())));
    assertTrue(answer, answer.contains("92 m"));
  }
}

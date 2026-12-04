/*
 * HomeVisitActionsTest.java
 *
 * Sweet Home 3D, Copyright (c) 2024 Space Mushrooms <info@sweethome3d.com>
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
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.CatalogDoorOrWindow;
import com.eteks.sweethome3d.model.CatalogLight;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.LightSource;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.Transformation;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeVisitActions;

/**
 * Tests what a visitor changes in a home from inside it: the piece they look at, what the key does
 * on it, and the commands <code>use_piece</code> and <code>set_visit_action</code>.
 */
public class HomeVisitActionsTest {
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private HomeVisitActions         actions;
  private Content                  content;
  private String                   previousNo3D;
  private HomeDoorOrWindow         door;
  private HomeLight                lamp;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    this.content = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    // The models named "fixed" have no hinge; the others have one leaf 80 cm wide that turns around its left side
    this.executor.setModelInspector(new AssistantCommandExecutor.ModelInspector() {
        public List<String> getMaterialNames(Content model) {
          return Arrays.asList("wood");
        }

        public AssistantCommandExecutor.ModelOpening getOpening(Content model, float [][] modelRotation,
                                                                 Transformation [] currentTransformations, float angle) {
          AssistantCommandExecutor.ModelOpening opening = new AssistantCommandExecutor.ModelOpening();
          opening.hingeCount = 1;
          boolean open = currentTransformations != null;
          opening.currentBounds = open ? new float [] {0, 0, 0, 80, 200, 80} : new float [] {0, 0, 0, 80, 200, 10};
          if (Math.abs(angle) > 0.01f) {
            opening.transformations = new Transformation [] {new Transformation("sweethome3d_hinge_1",
                new float [][] {{0, 0, 1, 0}, {0, 1, 0, 0}, {-1, 0, 0, 0}})};
            opening.newBounds = new float [] {0, 0, 0, 80, 200, 80};
          } else {
            opening.newBounds = new float [] {0, 0, 0, 80, 200, 10};
          }
          return opening;
        }
      });
    this.actions = this.executor.getVisitActions();

    // A wall along y = 0 with a door in its middle, and a lamp behind it
    this.home.addWall(new Wall(0, 0, 400, 0, 10, 250));
    this.door = new HomeDoorOrWindow(new CatalogDoorOrWindow("Front door", null, this.content, 80, 10, 200, 0, true,
        1, 0, new Sash [0], null, new float [][] {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}, true, 0, true));
    this.door.setX(200);
    this.door.setY(0);
    this.home.addPieceOfFurniture(this.door);
    this.lamp = new HomeLight(new CatalogLight(null, "Lamp", null, this.content, this.content, 30f, 30f, 150f, 0f, true,
        new LightSource [0], null, null, false, null, null));
    this.lamp.setX(50);
    this.lamp.setY(-100);
    this.home.addPieceOfFurniture(this.lamp);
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

  /**
   * Returns a visitor at a point who looks toward the top of the plan (y decreasing) or toward its bottom.
   */
  private Camera visitor(float x, float y, boolean towardTop) {
    Camera camera = this.home.getObserverCamera();
    camera.setX(x);
    camera.setY(y);
    camera.setZ(150);
    camera.setYaw(towardTop ? (float)Math.PI : 0);
    camera.setPitch(0);
    return camera;
  }

  @Test
  public void testVisitorOpensTheDoorInFront() throws Exception {
    HomeVisitActions.Target target = this.actions.findTarget(visitor(200, 150, true), HomeVisitActions.DEFAULT_REACH);
    assertNotNull(target);
    assertSame(this.door, target.getPiece());
    assertEquals(HomeVisitActions.DOOR, target.getKind());
    assertEquals("open Front door", target.getLabel(false));
    assertEquals(142, target.getDistance(), 1f);
    // Too far, or looking away
    assertNull(this.actions.findTarget(visitor(200, 150, true), 100));
    assertNull(this.actions.findTarget(visitor(200, 150, false), HomeVisitActions.DEFAULT_REACH));

    assertEquals("open Front door", this.actions.use(target, false));
    assertNotNull(this.door.getModelTransformations());
    assertEquals(80, this.door.getDepth(), 0.01f);
    // One undo step, named after the door
    assertTrue(lastEditName(), lastEditName().contains("Open Front door"));
    target = this.actions.findTarget(visitor(200, 150, true), HomeVisitActions.DEFAULT_REACH);
    assertEquals("close Front door", target.getLabel(false));
    this.homeController.undo();
    assertNull(this.door.getModelTransformations());
    assertEquals(10, this.door.getDepth(), 0.01f);
    this.homeController.redo();
    assertNotNull(this.door.getModelTransformations());
    this.actions.use(this.actions.getTarget(this.door), false);
    assertNull(this.door.getModelTransformations());

    // A door turns in a few steps, the last one at its angle
    List<Map<String, Object>> steps = this.actions.getSteps(this.actions.getTarget(this.door), false, 4);
    assertEquals(4, steps.size());
    assertEquals(22.5f, ((Number)steps.get(0).get("angle")).floatValue(), 0.01f);
    assertEquals(90f, ((Number)steps.get(3).get("angle")).floatValue(), 0.01f);
    boolean begun = this.actions.beginUse(this.actions.getTarget(this.door), false);
    for (Map<String, Object> step : steps) {
      this.actions.run(Arrays.asList(step));
    }
    this.actions.endUse(begun);
    assertEquals("90", this.door.getProperty("assistantOpeningAngle"));
    this.homeController.undo();
    assertNull(this.door.getModelTransformations());
  }

  private String lastEditName() throws Exception {
    java.lang.reflect.Field field = HomeController.class.getDeclaredField("undoManager");
    field.setAccessible(true);
    return ((javax.swing.undo.UndoManager)field.get(this.homeController)).getUndoPresentationName();
  }

  @Test
  public void testWallsHideWhatIsBehindThem() {
    // The lamp is behind the wall
    assertNull(this.actions.findTarget(visitor(50, 150, true), HomeVisitActions.DEFAULT_REACH));
    HomeVisitActions.Target target = this.actions.findTarget(visitor(50, -300, false), HomeVisitActions.DEFAULT_REACH);
    assertNotNull(target);
    assertSame(this.lamp, target.getPiece());
    assertEquals("Lamp off", target.getLabel(false));
    float power = this.lamp.getPower();
    this.actions.use(target, false);
    assertEquals(0, this.lamp.getPower(), 0.001f);
    assertEquals("Lamp on", this.actions.getTarget(this.lamp).getLabel(false));
    this.actions.use(this.actions.getTarget(this.lamp), false);
    assertEquals(power, this.lamp.getPower(), 0.001f);

    // A closed door stops who walks through it, an open one doesn't
    assertSame(this.door, this.actions.getClosedDoorBetween(200, 60, 200, -60));
    assertNull(this.actions.getClosedDoorBetween(50, 60, 50, 30));
    run("{\"action\":\"use_piece\",\"ids\":[\"" + id(this.door) + "\"]}");
    assertNull(this.actions.getClosedDoorBetween(200, 60, 200, 20));
  }

  @Test
  public void testPiecesGoThroughTheirStates() {
    HomePieceOfFurniture table = new HomePieceOfFurniture(new CatalogPieceOfFurniture("TV", null, this.content, 80, 40, 75, true, false));
    table.setX(300);
    table.setY(200);
    this.home.addPieceOfFurniture(table);
    // The key does nothing on a piece with one shape
    assertNull(this.actions.getTarget(table));
    String id = id(table);
    run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"down\"}");
    String summary = run("{\"action\":\"add_state\",\"id\":\"" + id + "\",\"name\":\"away\"}");
    HomeVisitActions.Target target = this.actions.getTarget(table);
    assertNotNull(summary, target);
    assertEquals(Arrays.asList("default", "down", "away"), target.getCycle());
    assertEquals("TV down", target.getLabel(false));
    assertEquals("TV away", target.getLabel(true));

    summary = run("{\"action\":\"use_piece\",\"ids\":[\"" + id + "\"]}");
    assertTrue(summary, summary.contains("default -> down"));
    summary = run("{\"action\":\"use_piece\",\"ids\":[\"" + id + "\"]}");
    assertTrue(summary, summary.contains("down -> away"));
    summary = run("{\"action\":\"use_piece\",\"ids\":[\"" + id + "\"]}");
    assertTrue(summary, summary.contains("away -> default"));
    summary = run("{\"action\":\"use_piece\",\"ids\":[\"" + id + "\"],\"back\":true}");
    assertTrue(summary, summary.contains("default -> away"));
    this.homeController.undo();
    assertEquals("default", this.actions.getTarget(table).getCurrent());

    // A cycle of some of its states, then none
    summary = run("{\"action\":\"set_visit_action\",\"ids\":[\"" + id + "\"],\"cycle\":[\"default\",\"away\"]}");
    assertTrue(summary, summary.contains("goes through [default, away]"));
    assertEquals("TV away", this.actions.getTarget(table).getLabel(false));
    summary = run("{\"action\":\"describe_item\",\"id\":\"" + id + "\"}");
    assertTrue(summary, summary.contains("in a visit the key E does \"TV away\""));
    summary = run("{\"action\":\"set_visit_action\",\"ids\":[\"" + id + "\"],\"cycle\":[\"default\",\"folded\"]}");
    assertTrue(summary, summary.contains("has no state \"folded\""));
    summary = run("{\"action\":\"set_visit_action\",\"ids\":[\"" + id + "\"],\"cycle\":\"none\"}");
    assertTrue(summary, summary.contains("is inert"));
    assertNull(this.actions.getTarget(table));
    summary = run("{\"action\":\"use_piece\",\"ids\":[\"" + id + "\"]}");
    assertTrue(summary, summary.contains("does nothing on"));
    this.homeController.undo();
    assertNotNull(this.actions.getTarget(table));
    summary = run("{\"action\":\"set_visit_action\",\"ids\":[\"" + id + "\"],\"cycle\":\"default\"}");
    assertEquals(summary, 3, this.actions.getTarget(table).getCycle().size());

    // A door opened the other way, and a visitor who reaches farther
    summary = run("{\"action\":\"set_visit_action\",\"ids\":[\"" + id(this.door) + "\"],\"angle\":-70}");
    assertTrue(summary, summary.contains("opened by -70 degrees"));
    run("{\"action\":\"use_piece\",\"ids\":[\"" + id(this.door) + "\"],\"state\":\"open\"}");
    assertEquals("-70", this.door.getProperty("assistantOpeningAngle"));
    summary = run("{\"action\":\"use_piece\",\"ids\":[\"" + id(this.door) + "\"],\"state\":\"open\"}");
    assertTrue(summary, summary.contains("is already open"));
    summary = run("{\"action\":\"set_visit_action\",\"reach\":400}");
    assertTrue(summary, summary.contains("reaches 400 cm"));
    assertEquals(400, HomeVisitActions.getReach(this.home), 0.01f);
  }

  @Test
  public void testVisitThatLeavesTheHomeAsItWas() {
    float power = this.lamp.getPower();
    this.actions.beginVisit();
    this.actions.use(this.actions.getTarget(this.door), false);
    this.actions.use(this.actions.getTarget(this.lamp), false);
    this.actions.use(this.actions.getTarget(this.lamp), false);
    this.actions.use(this.actions.getTarget(this.lamp), false);
    assertNotNull(this.door.getModelTransformations());
    assertEquals(0, this.lamp.getPower(), 0.001f);
    assertEquals(2, this.actions.resetVisit());
    assertNull(this.door.getModelTransformations());
    assertEquals(power, this.lamp.getPower(), 0.001f);
    assertFalse(this.actions.isVisitRecorded());
    assertEquals(0, this.actions.resetVisit());
  }

  @Test
  public void testSwitchesAndSlidingDoors() {
    String summary = run("{\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"" + id(this.home.getWalls().iterator().next()) + "\"}");
    HomePieceOfFurniture toggle = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if ("switch".equals(piece.getProperty("symbolType"))) {
        toggle = piece;
      }
    }
    assertNotNull(summary, toggle);
    HomeVisitActions.Target target = this.actions.getTarget(toggle);
    assertEquals(HomeVisitActions.SWITCH, target.getKind());
    assertTrue(target.getLabel(false), target.getLabel(false).startsWith("lights on, "));
    this.actions.use(target, false);
    assertEquals("on", toggle.getProperty("deviceState"));
    assertTrue(this.actions.getTarget(toggle).getLabel(false).startsWith("lights off, "));
    this.homeController.undo();
    assertFalse("on".equals(toggle.getProperty("deviceState")));

    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id(this.door) + "\"],\"type\":\"pocket\"}");
    target = this.actions.getTarget(this.door);
    assertNotNull(summary, target);
    assertEquals(summary, HomeVisitActions.SLIDING_DOOR, target.getKind());
    assertEquals("closed", target.getCurrent());
    this.actions.use(target, false);
    assertEquals("open", this.actions.getTarget(this.door).getCurrent());
    this.actions.use(this.actions.getTarget(this.door), false);
    assertEquals("closed", this.actions.getTarget(this.door).getCurrent());
  }
}

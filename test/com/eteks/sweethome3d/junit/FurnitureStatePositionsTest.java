/*
 * FurnitureStatePositionsTest.java 28 nov. 2026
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

import java.io.File;
import java.util.Arrays;
import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeFurnitureStates;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the states of a piece of furniture that change where it is: a move from its place of reference
 * in every direction, a turn, the part kept at its height, fixed places and elevations.
 * @author Sweet Home 3D contributors
 */
public class FurnitureStatePositionsTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    UserPreferences preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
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

  private String run(String commands) {
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  private HomePieceOfFurniture addPiece(String name, float x, float y, float angle, float width, float depth, float height,
                                        float elevation) {
    HomePieceOfFurniture piece = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    piece.setName(name);
    piece.setWidth(width);
    piece.setDepth(depth);
    piece.setHeight(height);
    piece.setX(x);
    piece.setY(y);
    piece.setAngle((float)Math.toRadians(angle));
    piece.setElevation(elevation);
    this.home.addPieceOfFurniture(piece);
    return piece;
  }

  private String id(HomePieceOfFurniture piece) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(piece);
  }

  /**
   * Each state keeps what the piece cuts in the floors: attic stairs cut the ceiling when unfolded only.
   */
  @Test
  public void testStateKeepsItsCutOut() {
    HomePieceOfFurniture stairs = addPiece("Attic stairs", 500, 500, 0, 70, 130, 250, 0);
    run("{\"action\":\"add_state\",\"id\":\"" + id(stairs) + "\",\"name\":\"folded\",\"current_name\":\"unfolded\"}");
    run("{\"action\":\"set_cutout\",\"id\":\"" + id(stairs) + "\",\"rect\":{\"front\":0},\"top\":240}");
    String shape = stairs.getStaircaseCutOutShape();
    assertTrue(shape, shape != null && shape.startsWith("M "));
    // Folded, the stairs cut nothing anymore
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(stairs) + "\"],\"state\":\"folded\"}");
    assertEquals(shape, stairs.getStaircaseCutOutShape());
    run("{\"action\":\"set_cutout\",\"id\":\"" + id(stairs) + "\",\"mode\":\"none\"}");
    assertNull(stairs.getStaircaseCutOutShape());
    // Unfolded again, they cut what they cut in that state, with its height
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(stairs) + "\"],\"state\":\"unfolded\"}");
    assertEquals(shape, stairs.getStaircaseCutOutShape());
    assertEquals("240", stairs.getProperty("com.eteks.sweethome3d.cutOutTop"));
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(stairs) + "\"],\"state\":\"folded\"}");
    assertNull(stairs.getStaircaseCutOutShape());
    assertNull(stairs.getProperty("com.eteks.sweethome3d.cutOutTop"));
    // Undone, the stairs are unfolded and cut again
    this.homeController.undo();
    assertEquals("unfolded", HomeFurnitureStates.getCurrentState(stairs));
    assertEquals(shape, stairs.getStaircaseCutOutShape());
    assertEquals("240", stairs.getProperty("com.eteks.sweethome3d.cutOutTop"));
  }

  /**
   * A state tilts the piece: a TV on a mount that leans down when it is raised.
   */
  @Test
  public void testTiltedState() {
    HomePieceOfFurniture tv = addPiece("TV", 500, 500, 0, 120, 10, 70, 100);
    String answer = run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"tilted\",\"current_name\":\"flat\","
        + "\"offset\":{\"up\":40},\"pitch\":-15}");
    assertTrue(answer, answer.contains("tilted by a pitch of -15 degrees"));
    assertEquals(0, tv.getPitch(), 0.0001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"tilted\"}");
    assertEquals(345, Math.toDegrees(tv.getPitch()), 0.01);
    assertEquals(140, tv.getElevation(), 0.01f);
    assertEquals("-15,0", tv.getProperty("com.eteks.sweethome3d.state.tilted.tilt"));
    String described = run("{\"action\":\"describe_item\",\"id\":\"" + id(tv) + "\"}");
    assertTrue(described, described.contains("tilted by a pitch of -15 degrees"));
    // Back flat, then undone and redone
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"flat\"}");
    assertEquals(0, Math.toDegrees(tv.getPitch()) % 360, 0.01);
    assertEquals(100, tv.getElevation(), 0.01f);
    this.homeController.undo();
    assertEquals(345, Math.toDegrees(tv.getPitch()), 0.01);
    this.homeController.redo();
    assertEquals(0, Math.toDegrees(tv.getPitch()) % 360, 0.01);
    // The tilt of a state changes while the piece is in it
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"tilted\"}");
    answer = run("{\"action\":\"modify_state\",\"id\":\"" + id(tv) + "\",\"state\":\"tilted\",\"pitch\":-5,\"roll\":0}");
    assertEquals(answer, 355, Math.toDegrees(tv.getPitch()), 0.01);
    // A door has no pitch
    HomePieceOfFurniture door = new com.eteks.sweethome3d.model.HomeDoorOrWindow(
        (com.eteks.sweethome3d.model.DoorOrWindow)this.executor.findCatalogPiece("Door", true));
    this.home.addPieceOfFurniture(door);
    answer = run("{\"action\":\"add_state\",\"id\":\"" + id(door) + "\",\"name\":\"tilted\",\"pitch\":10}");
    assertTrue(answer, answer.contains("can't be tilted"));
  }

  /**
   * A TV on a pull-down mount: raised above the mantel, or lowered and deeper in front of it.
   */
  @Test
  public void testRaisedAndLoweredTV() {
    HomePieceOfFurniture tv = addPiece("TV", 1470, 1000, 90, 167, 29.6f, 142.6f, 67.4f);
    // At 90 degrees the back of the piece is toward +x
    float back = tv.getX() + tv.getDepth() / 2;
    String answer = run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"raised\",\"current_name\":\"lowered\","
        + "\"size\":[167,20,117],\"anchor\":\"back\",\"offset\":{\"up\":71.1}}");
    assertTrue(answer, answer.contains("its back kept in place"));
    assertTrue(answer, answer.contains("moved from the place of reference of the piece by 71.1 cm up"));
    assertEquals(67.4f, tv.getElevation(), 0.001f);

    answer = run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"raised\"}");
    assertEquals("raised", HomeFurnitureStates.getCurrentState(tv));
    assertEquals(138.5f, tv.getElevation(), 0.001f);
    assertEquals(20, tv.getDepth(), 0.001f);
    assertEquals(117, tv.getHeight(), 0.001f);
    assertEquals(back, tv.getX() + tv.getDepth() / 2, 0.01f);
    assertEquals(1000, tv.getY(), 0.01f);
    assertEquals(90, Math.toDegrees(tv.getAngle()), 0.001);
    assertTrue(answer, answer.contains("elevation 138.5 cm, its bottom 138.5 and its top 255.5 cm above the ground"));

    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"lowered\"}");
    assertEquals(67.4f, tv.getElevation(), 0.001f);
    assertEquals(1470, tv.getX(), 0.01f);
    assertEquals(142.6f, tv.getHeight(), 0.001f);
    this.homeController.undo();
    assertEquals("raised", HomeFurnitureStates.getCurrentState(tv));
    assertEquals(138.5f, tv.getElevation(), 0.001f);
    this.homeController.undo();
    assertEquals("lowered", HomeFurnitureStates.getCurrentState(tv));
    assertEquals(67.4f, tv.getElevation(), 0.001f);
    this.homeController.redo();
    assertEquals(138.5f, tv.getElevation(), 0.001f);
    this.homeController.redo();
    assertEquals(67.4f, tv.getElevation(), 0.001f);

    // Moved along the wall and raised in a state, the piece is moved in the other state too
    tv.setY(1020);
    tv.setElevation(72.4f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"raised\"}");
    assertEquals(1020, tv.getY(), 0.01f);
    assertEquals(143.5f, tv.getElevation(), 0.001f);
    assertEquals(back, tv.getX() + tv.getDepth() / 2, 0.01f);

    // The description tells each state both ways
    String description = run("{\"action\":\"describe_item\",\"id\":\"" + id(tv) + "\"}");
    assertTrue(description, description.contains("raised (current, 71.1 cm up (relative))"));
    assertTrue(description, description.contains("lowered ("));
    assertTrue(description, description.contains("lowered (a pose, 167 x 29.6 x 142.6 cm - there at 1470,1020, elevation 72.4 cm)"));

    // A height given both ways is refused
    answer = run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"service\",\"offset\":{\"up\":10},\"elevation\":62}");
    assertTrue(answer, answer.contains("give one of them"));
    assertNull(HomeFurnitureStates.findState(tv, "service"));
    answer = run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"service\",\"offset\":{\"upward\":10}}");
    assertTrue(answer, answer.contains("\"upward\" isn't one of its keys"));
  }

  /**
   * A move to the right and to the front follows the angle of the piece and its mirroring.
   */
  @Test
  public void testOffsetFollowsAngleAndMirror() {
    for (float angle : new float [] {0, 90, 210}) {
      for (boolean mirrored : new boolean [] {false, true}) {
        HomePieceOfFurniture piece = addPiece("Chair " + angle + mirrored, 500, 400, angle, 60, 50, 90, 0);
        piece.setModelMirrored(mirrored);
        run("{\"action\":\"add_state\",\"id\":\"" + id(piece) + "\",\"name\":\"out\","
            + "\"offset\":{\"right\":10,\"front\":30,\"up\":5},\"switch\":true}");
        double radians = Math.toRadians(angle);
        double right = mirrored ? -10 : 10;
        String message = "angle " + angle + " mirrored " + mirrored;
        assertEquals(message, 500 + right * Math.cos(radians) - 30 * Math.sin(radians), piece.getX(), 0.01);
        assertEquals(message, 400 + right * Math.sin(radians) + 30 * Math.cos(radians), piece.getY(), 0.01);
        assertEquals(message, 5, piece.getElevation(), 0.001f);
        run("{\"action\":\"set_state\",\"ids\":[\"" + id(piece) + "\"],\"state\":\"default\"}");
        assertEquals(message, 500, piece.getX(), 0.01);
        assertEquals(message, 400, piece.getY(), 0.01);
        assertEquals(message, 0, piece.getElevation(), 0.001f);
      }
    }
    // The opposite directions, and a turn
    HomePieceOfFurniture chair = addPiece("Swivel chair", 500, 400, 0, 60, 50, 90, 20);
    run("{\"action\":\"add_state\",\"id\":\"" + id(chair) + "\",\"name\":\"turned\","
        + "\"offset\":{\"left\":10,\"back\":30,\"down\":5},\"angle\":45,\"switch\":true}");
    assertEquals(490, chair.getX(), 0.01f);
    assertEquals(370, chair.getY(), 0.01f);
    assertEquals(15, chair.getElevation(), 0.001f);
    assertEquals(45, Math.toDegrees(chair.getAngle()), 0.01);
    // Turned by hand in this state, it is turned in the other one too
    chair.setAngle((float)Math.toRadians(135));
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(chair) + "\"],\"state\":\"default\"}");
    assertEquals(90, Math.toDegrees(chair.getAngle()), 0.01);
    // 10 cm to its right and 30 cm to its front, which are toward +y and -x at 90 degrees
    assertEquals(490 - 30, chair.getX(), 0.01f);
    assertEquals(370 + 10, chair.getY(), 0.01f);
    assertEquals(20, chair.getElevation(), 0.001f);
  }

  /**
   * A piece hung from the ceiling keeps its top where it is when it gets taller.
   */
  @Test
  public void testVerticalAnchors() {
    HomePieceOfFurniture pendant = addPiece("Pendant", 300, 300, 0, 40, 40, 50, 200);
    run("{\"action\":\"add_state\",\"id\":\"" + id(pendant) + "\",\"name\":\"lowered\",\"size\":[40,40,120],"
        + "\"anchor\":\"center,top\",\"switch\":true}");
    assertEquals(120, pendant.getHeight(), 0.001f);
    assertEquals(130, pendant.getElevation(), 0.001f);
    assertEquals(300, pendant.getX(), 0.001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(pendant) + "\"],\"state\":\"default\"}");
    assertEquals(200, pendant.getElevation(), 0.001f);

    HomePieceOfFurniture blind = addPiece("Blind", 600, 300, 0, 100, 5, 20, 200);
    run("{\"action\":\"add_state\",\"id\":\"" + id(blind) + "\",\"name\":\"half\",\"size\":[100,5,80],\"anchor\":\"middle\",\"switch\":true}");
    assertEquals(170, blind.getElevation(), 0.001f);
    HomePieceOfFurniture stack = addPiece("Stack", 900, 300, 0, 100, 50, 20, 30);
    run("{\"action\":\"add_state\",\"id\":\"" + id(stack) + "\",\"name\":\"tall\",\"size\":[100,50,80],\"anchor\":\"back,bottom\",\"switch\":true}");
    assertEquals(30, stack.getElevation(), 0.001f);
    assertTrue(run("{\"action\":\"add_state\",\"id\":\"" + id(stack) + "\",\"name\":\"odd\",\"anchor\":\"upside\"}")
        .contains("or both as \"back,top\""));
  }

  /**
   * A state with a fixed place doesn't follow the piece, and the piece comes back from it.
   */
  @Test
  public void testFixedPlaceAndElevation() {
    HomePieceOfFurniture table = addPiece("Folding table", 500, 400, 0, 120, 60, 74, 0);
    String answer = run("{\"action\":\"add_state\",\"id\":\"" + id(table) + "\",\"name\":\"stored\",\"current_name\":\"open\","
        + "\"size\":[120,10,74],\"position\":\"absolute\",\"x\":50,\"y\":60,\"angle\":90,\"elevation\":5}");
    assertTrue(answer, answer.contains("at the fixed place 50,60, angle 90 degrees"));
    // Moved in its open state, the table is stored at the same place
    table.setX(700);
    table.setY(450);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"stored\"}");
    assertEquals(50, table.getX(), 0.001f);
    assertEquals(60, table.getY(), 0.001f);
    assertEquals(5, table.getElevation(), 0.001f);
    assertEquals(90, Math.toDegrees(table.getAngle()), 0.001);
    assertEquals(10, table.getDepth(), 0.001f);
    // And comes back where it was open
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"open\"}");
    assertEquals(700, table.getX(), 0.001f);
    assertEquals(450, table.getY(), 0.001f);
    assertEquals(0, table.getElevation(), 0.001f);
    assertEquals(0, Math.toDegrees(table.getAngle()), 0.001);
    assertEquals(60, table.getDepth(), 0.001f);
    this.homeController.undo();
    assertEquals(50, table.getX(), 0.001f);
    assertEquals(90, Math.toDegrees(table.getAngle()), 0.001);
    this.homeController.redo();
    assertEquals(700, table.getX(), 0.001f);
    // Moved while it is stored, its fixed place is the new one
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"stored\"}");
    table.setX(80);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"open\"}");
    assertEquals(700, table.getX(), 0.001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"stored\"}");
    assertEquals(80, table.getX(), 0.001f);
    // x and y without a fixed place are refused
    assertTrue(run("{\"action\":\"add_state\",\"id\":\"" + id(table) + "\",\"name\":\"aside\",\"x\":10,\"y\":10}")
        .contains("\"position\":\"absolute\""));

    // A lamp lowered to a fixed height over a table, wherever it hangs
    HomePieceOfFurniture lamp = addPiece("Pendant", 300, 300, 0, 40, 40, 30, 210);
    run("{\"action\":\"add_state\",\"id\":\"" + id(lamp) + "\",\"name\":\"lowered\",\"absolute\":[\"elevation\"],\"elevation\":75,"
        + "\"offset\":{\"right\":20}}");
    lamp.setX(350);
    lamp.setElevation(230);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(lamp) + "\"],\"state\":\"lowered\"}");
    assertEquals(370, lamp.getX(), 0.001f);
    assertEquals(75, lamp.getElevation(), 0.001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(lamp) + "\"],\"state\":\"default\"}");
    assertEquals(350, lamp.getX(), 0.001f);
    assertEquals(230, lamp.getElevation(), 0.001f);
  }

  /**
   * The position of a state may be changed, the piece moving if it is in this state, the place of
   * reference may be the one of another state, and a piece moved by hand may keep its place as a state.
   */
  @Test
  public void testModifyReferenceAndCapture() {
    HomePieceOfFurniture tv = addPiece("TV", 1470, 1000, 90, 167, 20, 100, 70);
    run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"raised\",\"current_name\":\"lowered\",\"offset\":{\"up\":60}}");
    String answer = run("{\"action\":\"modify_state\",\"id\":\"" + id(tv) + "\",\"state\":\"raised\",\"offset\":{\"up\":71.1,\"front\":-21}}");
    assertTrue(answer, answer.contains("Changed the state \"raised\""));
    assertEquals(70, tv.getElevation(), 0.001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"raised\"}");
    assertEquals(141.1f, tv.getElevation(), 0.001f);
    // At 90 degrees the front of the piece is toward -x
    assertEquals(1491, tv.getX(), 0.01f);
    // The piece in the state changed moves with it
    answer = run("{\"action\":\"modify_state\",\"id\":\"" + id(tv) + "\",\"state\":\"raised\",\"offset\":{\"up\":80,\"front\":-21}}");
    assertEquals(150, tv.getElevation(), 0.001f);
    assertEquals(1491, tv.getX(), 0.01f);
    assertTrue(answer, answer.contains("The piece is in this state"));
    this.homeController.undo();
    assertEquals(141.1f, tv.getElevation(), 0.001f);
    this.homeController.redo();

    // The raised place becomes the place of reference: nothing moves, and the lowered state is told from it
    answer = run("{\"action\":\"modify_state\",\"id\":\"" + id(tv) + "\",\"state\":\"raised\",\"reference\":true}");
    assertEquals(150, tv.getElevation(), 0.001f);
    assertEquals("raised", HomeFurnitureStates.getReference(tv));
    assertTrue(answer, answer.contains("lowered (a pose, 167 x 20 x 100 cm, 21 cm to its front, 80 cm down (relative) - there at 1470,1000, elevation 70 cm)"));
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"lowered\"}");
    assertEquals(70, tv.getElevation(), 0.001f);
    assertEquals(1470, tv.getX(), 0.01f);
    assertTrue(run("{\"action\":\"modify_state\",\"id\":\"" + id(tv) + "\",\"state\":\"raised\"}").contains("give what changes"));
    assertTrue(run("{\"action\":\"modify_state\",\"id\":\"" + id(tv) + "\",\"state\":\"up\",\"reference\":true}").contains("has no state \"up\""));

    // A piece moved by hand keeps where it is under a new name, and goes back where it was
    tv.setElevation(40);
    tv.setY(1030);
    answer = run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"kids\",\"from_current\":true}");
    assertEquals("kids", HomeFurnitureStates.getCurrentState(tv));
    assertTrue(answer, answer.contains("Its state \"lowered\" is where the piece entered it, at 1470,1000, elevation 70 cm"));
    assertEquals(40, tv.getElevation(), 0.001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"lowered\"}");
    assertEquals(70, tv.getElevation(), 0.001f);
    assertEquals(1000, tv.getY(), 0.01f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"raised\"}");
    assertEquals(150, tv.getElevation(), 0.001f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(tv) + "\"],\"state\":\"kids\"}");
    assertEquals(40, tv.getElevation(), 0.001f);
    assertEquals(1030, tv.getY(), 0.01f);
    assertEquals(1470, tv.getX(), 0.01f);

    // The place itself may be kept instead
    HomePieceOfFurniture table = addPiece("Folding table", 500, 400, 0, 120, 60, 74, 0);
    run("{\"action\":\"add_state\",\"id\":\"" + id(table) + "\",\"name\":\"open\",\"from_current\":true}");
    table.setX(60);
    table.setY(70);
    run("{\"action\":\"add_state\",\"id\":\"" + id(table) + "\",\"name\":\"stored\",\"from_current\":true,\"position\":\"absolute\"}");
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"open\"}");
    assertEquals(500, table.getX(), 0.01f);
    table.setX(800);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"stored\"}");
    assertEquals(60, table.getX(), 0.01f);
    assertEquals(70, table.getY(), 0.01f);
    run("{\"action\":\"set_state\",\"ids\":[\"" + id(table) + "\"],\"state\":\"open\"}");
    assertEquals(800, table.getX(), 0.01f);
  }

  /**
   * The positions of the states are kept in the file of a home, a state of an other piece that would
   * cross something is reported, and a state without position keeps its elevation as before.
   */
  @Test
  public void testFileAndChecks() throws Exception {
    HomePieceOfFurniture tv = addPiece("TV", 1470, 1000, 90, 167, 20, 100, 140);
    run("{\"action\":\"add_state\",\"id\":\"" + id(tv) + "\",\"name\":\"lowered\",\"current_name\":\"raised\","
        + "\"anchor\":\"back,top\",\"size\":[167,30,140],\"offset\":{\"down\":30}}");
    HomePieceOfFurniture table = addPiece("Folding table", 500, 400, 0, 120, 60, 74, 0);
    run("{\"action\":\"add_state\",\"id\":\"" + id(table) + "\",\"name\":\"stored\",\"position\":\"absolute\",\"x\":50,\"y\":60}");
    // A toy box where the lowered TV comes
    addPiece("Toy box", 1460, 1000, 0, 40, 60, 80, 0);
    String check = run("{\"action\":\"check_home\",\"states\":\"all\"}");
    assertTrue(check, check.contains("lowered"));
    assertTrue(check, check.contains("Toy box"));

    File file = File.createTempFile("state-positions", ".sh3d");
    try {
      new HomeFileRecorder().writeHome(this.home, file.getPath());
      Home reopened = new HomeFileRecorder().readHome(file.getPath());
      HomePieceOfFurniture reopenedTV = null;
      HomePieceOfFurniture reopenedTable = null;
      for (HomePieceOfFurniture piece : reopened.getFurniture()) {
        if ("TV".equals(piece.getName())) {
          reopenedTV = piece;
        } else if ("Folding table".equals(piece.getName())) {
          reopenedTable = piece;
        }
      }
      assertEquals(Arrays.asList("raised", "lowered"), HomeFurnitureStates.getStateNames(reopenedTV));
      assertEquals("lowered: back,top", "back,top", reopenedTV.getProperty("com.eteks.sweethome3d.state.lowered.anchor"));
      assertEquals("0,0,-30", reopenedTV.getProperty("com.eteks.sweethome3d.state.lowered.move"));
      assertTrue(HomeFurnitureStates.setState(reopenedTV, "lowered"));
      // Its top 30 cm lower than it was, and its back in place
      assertEquals(140 + 100 - 30 - 140, reopenedTV.getElevation(), 0.001f);
      assertEquals(1470 + 10, reopenedTV.getX() + reopenedTV.getDepth() / 2, 0.01f);
      assertTrue(HomeFurnitureStates.setState(reopenedTable, "stored"));
      assertEquals(50, reopenedTable.getX(), 0.001f);
      assertTrue(HomeFurnitureStates.setState(reopenedTable, "default"));
      assertEquals(500, reopenedTable.getX(), 0.001f);
    } finally {
      file.delete();
    }

    // A state as the previous versions stored it keeps the elevation and the center of the piece
    HomePieceOfFurniture old = addPiece("Old", 100, 100, 0, 50, 50, 50, 33);
    old.setProperty(HomeFurnitureStates.STATES_PROPERTY, "a,b");
    old.setProperty(HomeFurnitureStates.STATE_PROPERTY, "a");
    old.setProperty("com.eteks.sweethome3d.state.a.kind", "pose");
    old.setProperty("com.eteks.sweethome3d.state.a.size", "50,50,50");
    old.setProperty("com.eteks.sweethome3d.state.b.kind", "pose");
    old.setProperty("com.eteks.sweethome3d.state.b.size", "50,80,70");
    old.setProperty("com.eteks.sweethome3d.state.b.anchor", "back");
    assertTrue(HomeFurnitureStates.setState(old, "b"));
    assertEquals(33, old.getElevation(), 0.001f);
    assertEquals(115, old.getY(), 0.001f);
    assertFalse(HomeFurnitureStates.getStoredState(old, "b").hasPosition());
    assertTrue(HomeFurnitureStates.setState(old, "a"));
    assertEquals(100, old.getY(), 0.001f);
  }
}

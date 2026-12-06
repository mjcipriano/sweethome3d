/*
 * AssistantStairCommandsTest.java 6 dec. 2026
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

import java.awt.EventQueue;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeMaterial;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.AssistantModelInspector;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.OperatingSystem;
import com.eteks.sweethome3d.tools.TemporaryURLContent;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests what is built on the steps of any staircase: the railing and the runner that stay with it,
 * the materials of its model that are hidden, and the check of the height it climbs.
 */
public class AssistantStairCommandsTest {
  /** The property of the railings and the runners built on stairs. */
  static final String PART_PROPERTY = "assistantStairPart";

  private String                   previousNo3D;
  private UserPreferences          preferences;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    open(new Home(250));
  }

  private void open(Home openedHome) {
    this.home = openedHome;
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
    this.executor.setModelInspector(new AssistantModelInspector());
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

  private static int number(String summary, String pattern) {
    Matcher matcher = Pattern.compile(pattern).matcher(summary);
    assertTrue(pattern + " in " + summary, matcher.find());
    return Integer.parseInt(matcher.group(1));
  }

  private String id(HomePieceOfFurniture piece) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(piece);
  }

  private List<HomePieceOfFurniture> getParts(String kind) {
    List<HomePieceOfFurniture> parts = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      String property = piece.getProperty(PART_PROPERTY);
      if (property != null && property.contains("\"kind\":\"" + kind + "\"")) {
        parts.add(piece);
      }
    }
    return parts;
  }

  // ---- Models of staircases, as the ones a staircase generator writes ----

  /**
   * The text of an OBJ file made of boxes and of bars.
   */
  private static final class Obj {
    private final StringBuilder text = new StringBuilder("mtllib stairs.mtl\n");
    private final boolean       named;
    private int                 vertexCount;
    private int                 groupCount;

    Obj(boolean named) {
      this.named = named;
    }

    void group(String name) {
      this.groupCount++;
      this.text.append("g ").append(this.named ? name + "_" + this.groupCount : "Mesh_" + this.groupCount).append('\n');
      this.text.append("usemtl ").append(this.named ? name.replaceAll("_\\d+$", "") : "m" + (1 + name.length() % 3)).append('\n');
    }

    private void solid(float [][] vertices) {
      for (float [] vertex : vertices) {
        this.text.append(String.format(Locale.US, "v %.4f %.4f %.4f\n", vertex [0], vertex [1], vertex [2]));
      }
      int [][] faces = {{4, 7, 6, 5}, {0, 1, 2, 3}, {3, 2, 6, 7}, {1, 0, 4, 5}, {2, 1, 5, 6}, {0, 3, 7, 4}};
      for (int [] face : faces) {
        this.text.append('f');
        for (int index : face) {
          this.text.append(' ').append(this.vertexCount + index + 1);
        }
        this.text.append('\n');
      }
      this.vertexCount += 8;
    }

    void box(float x1, float y1, float z1, float x2, float y2, float z2) {
      float xa = Math.min(x1, x2);
      float xb = Math.max(x1, x2);
      float za = Math.min(z1, z2);
      float zb = Math.max(z1, z2);
      solid(new float [][] {{xa, y1, za}, {xb, y1, za}, {xb, y1, zb}, {xa, y1, zb},
                            {xa, y2, za}, {xb, y2, za}, {xb, y2, zb}, {xa, y2, zb}});
    }

    /** A bar of square section from a point to another one, each {x, top, z}. */
    void bar(float [] start, float [] end, float size) {
      double length = Math.hypot(end [0] - start [0], end [2] - start [2]);
      float px = (float)(-(end [2] - start [2]) / length * size / 2);
      float pz = (float)((end [0] - start [0]) / length * size / 2);
      solid(new float [][] {
          {start [0] - px, start [1] - size, start [2] - pz}, {end [0] - px, end [1] - size, end [2] - pz},
          {end [0] + px, end [1] - size, end [2] + pz}, {start [0] + px, start [1] - size, start [2] + pz},
          {start [0] - px, start [1], start [2] - pz}, {end [0] - px, end [1], end [2] - pz},
          {end [0] + px, end [1], end [2] + pz}, {start [0] + px, start [1], start [2] + pz}});
    }
  }

  static final float STAIRS_WIDTH = 100;
  static final float GOING = 25.4f;
  private static final float TREAD_THICKNESS = 3;
  private static final float NOSING = 2.5f;
  private static final float ROD_HEIGHT = 90;

  /**
   * Returns the model of a staircase with treads 3 cm thick that pass their risers, and a thin handrail
   * on rods at the left of who climbs. Its first flight climbs toward the back of the piece.
   * @param named       <code>true</code> to name its shapes and its materials <code>Tread</code>, <code>Riser</code>,
   *                    <code>Handrail_left</code> and <code>HandrailSupport_left</code>
   * @param firstCount  the count of treads of its first flight
   * @param secondCount the count of treads of a second flight that climbs to the right after a landing, or 0
   * @param riser       the height of its risers
   * @return the model, then its width, its depth and its height
   */
  static Object [] createStaircaseModel(boolean named, int firstCount, int secondCount, float riser) throws Exception {
    return createStaircaseModel(named, firstCount, secondCount, riser, false);
  }

  /**
   * Returns the model of a staircase, with a riser over its top tread if <code>topRiser</code> is
   * <code>true</code>: the floor it reaches is then its last step.
   */
  static Object [] createStaircaseModel(boolean named, int firstCount, int secondCount, float riser,
                                        boolean topRiser) throws Exception {
    Obj obj = new Obj(named);
    float half = STAIRS_WIDTH / 2;
    float railX = -half + 2;
    for (int i = 1; i <= firstCount; i++) {
      float front = -(i - 1) * GOING;
      obj.group("Tread");
      obj.box(-half, i * riser - TREAD_THICKNESS, front + NOSING, half, i * riser, front - GOING);
      obj.group("Riser");
      obj.box(-half, (i - 1) * riser, front, half, i * riser - TREAD_THICKNESS, front - 1);
      obj.group("HandrailSupport_left");
      obj.box(railX - 0.6f, i * riser, front - GOING / 2 - 0.6f, railX + 0.6f, i * riser + ROD_HEIGHT, front - GOING / 2 + 0.6f);
    }
    float flightEnd = -firstCount * GOING;
    float top = firstCount * riser;
    obj.group("Handrail_left");
    obj.bar(new float [] {railX, riser + ROD_HEIGHT + 2, -GOING / 2}, new float [] {railX, top + ROD_HEIGHT + 2, flightEnd + GOING / 2}, 3);
    if (topRiser && secondCount == 0) {
      obj.group("Riser");
      obj.box(-half, top, flightEnd + 1, half, top + riser, flightEnd);
    }
    if (secondCount > 0) {
      // The landing, then a flight that climbs toward +x from its right side
      float landingTop = top + riser;
      float back = flightEnd - STAIRS_WIDTH;
      obj.group("Tread");
      obj.box(-half, landingTop - TREAD_THICKNESS, flightEnd + NOSING, half, landingTop, back);
      obj.group("Riser");
      obj.box(-half, top, flightEnd, half, landingTop - TREAD_THICKNESS, flightEnd - 1);
      float railZ = back + 2;
      obj.group("HandrailSupport_left");
      obj.box(railX - 0.6f, landingTop, railZ - 0.6f, railX + 0.6f, landingTop + ROD_HEIGHT, railZ + 0.6f);
      obj.group("Handrail_left");
      obj.bar(new float [] {railX, top + ROD_HEIGHT + 2, flightEnd + GOING / 2}, new float [] {railX, landingTop + ROD_HEIGHT + 2, railZ}, 3);
      for (int i = 1; i <= secondCount; i++) {
        float front = half + (i - 1) * GOING;
        float treadTop = landingTop + i * riser;
        obj.group("Tread");
        obj.box(front - NOSING, treadTop - TREAD_THICKNESS, back, front + GOING, treadTop, flightEnd);
        obj.group("Riser");
        obj.box(front, treadTop - riser, back, front + 1, treadTop - TREAD_THICKNESS, flightEnd);
        obj.group("HandrailSupport_left");
        obj.box(front + GOING / 2 - 0.6f, treadTop, railZ - 0.6f, front + GOING / 2 + 0.6f, treadTop + ROD_HEIGHT, railZ + 0.6f);
      }
      float lastTop = landingTop + secondCount * riser;
      obj.group("Handrail_left");
      obj.bar(new float [] {railX, landingTop + ROD_HEIGHT + 2, railZ},
          new float [] {half + GOING / 2, landingTop + riser + ROD_HEIGHT + 2, railZ}, 3);
      obj.group("Handrail_left");
      obj.bar(new float [] {half + GOING / 2, landingTop + riser + ROD_HEIGHT + 2, railZ},
          new float [] {half + (secondCount - 0.5f) * GOING, lastTop + ROD_HEIGHT + 2, railZ}, 3);
      top = lastTop;
    }
    String mtl = "newmtl Tread\nKd 0.62 0.42 0.25\nnewmtl Riser\nKd 0.9 0.9 0.88\nnewmtl Handrail_left\nKd 0.25 0.25 0.27\n"
        + "newmtl HandrailSupport_left\nKd 0.6 0.6 0.62\nnewmtl m1\nKd 0.7 0.6 0.5\nnewmtl m2\nKd 0.7 0.6 0.5\nnewmtl m3\nKd 0.7 0.6 0.5\n";
    File file = OperatingSystem.createTemporaryFile("staircase", ".zip");
    ZipOutputStream out = new ZipOutputStream(new FileOutputStream(file));
    try {
      out.putNextEntry(new ZipEntry("stairs.obj"));
      out.write(obj.text.toString().getBytes("ISO-8859-1"));
      out.closeEntry();
      out.putNextEntry(new ZipEntry("stairs.mtl"));
      out.write(mtl.getBytes("ISO-8859-1"));
      out.closeEntry();
    } finally {
      out.close();
    }
    Content model = new TemporaryURLContent(new URL("jar:" + file.toURI().toURL() + "!/stairs.obj"));
    float width = secondCount > 0 ? STAIRS_WIDTH + secondCount * GOING : STAIRS_WIDTH;
    float depth = firstCount * GOING + NOSING + (secondCount > 0 ? STAIRS_WIDTH : 0);
    return new Object [] {model, Float.valueOf(width), Float.valueOf(depth), Float.valueOf(top + ROD_HEIGHT + 2)};
  }

  /**
   * Adds to a home a staircase of the given model, as a staircase of a catalog is: its first step at
   * (x, y) in the plan when its angle is 0.
   */
  static HomePieceOfFurniture addStaircase(Home home, UserPreferences preferences, Object [] model, int secondCount,
                                           float x, float y, Level level) {
    Content icon = preferences.getFurnitureCatalog().getCategories().get(0).getFurniture().get(0).getIcon();
    float width = ((Float)model [1]).floatValue();
    float depth = ((Float)model [2]).floatValue();
    HomePieceOfFurniture stairs = new HomePieceOfFurniture(new CatalogPieceOfFurniture("Generated staircase", icon,
        (Content)model [0], width, depth, ((Float)model [3]).floatValue(), false, false));
    stairs.setCatalogId("eTeks#generatedStaircase");
    // The center of the piece, from the middle of the front of its first step
    stairs.setX(x + (width - STAIRS_WIDTH) / 2);
    stairs.setY(y + NOSING - depth / 2);
    if (secondCount > 0) {
      // Its opening has the shape of its two flights
      float flight = STAIRS_WIDTH / width;
      float landing = STAIRS_WIDTH / depth;
      stairs.setStaircaseCutOutShape("M0,0 H1 V" + landing + " H" + flight + " V1 H0 z");
    } else {
      stairs.setStaircaseCutOutShape("M0,0 v1 h1 v-1 z");
    }
    home.addPieceOfFurniture(stairs);
    stairs.setLevel(level);
    return stairs;
  }

  private HomePieceOfFurniture addStaircase(boolean named, int firstCount, int secondCount, float riser, float x, float y)
      throws Exception {
    return addStaircase(this.home, this.preferences, createStaircaseModel(named, firstCount, secondCount, riser), secondCount,
        x, y, this.home.getSelectedLevel());
  }

  // ---- The treads found in a model ----

  /**
   * The treads of a straight flight and of a quarter turn with a landing are found by the names of their
   * shapes, or by their flat faces when the shapes have no name, and a railing follows them.
   */
  @Test
  public void testTreadsOfModels() throws Exception {
    for (boolean named : new boolean [] {true, false}) {
      // 12 treads of 19 cm: the last one 228 cm high, 12 x 25.4 cm from the front of the first one
      HomePieceOfFurniture straight = addStaircase(named, 12, 0, 19, 500, 1000);
      String summary = run("{\"action\":\"add_railing\",\"stairs\":\"" + id(straight) + "\",\"side\":\"right\"}");
      assertTrue(summary, summary.contains("Added the railing"));
      assertTrue(summary, summary.contains("following the heights of its points"));
      HomePieceOfFurniture railing = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
      // Along the right side of the flight, from its foot to its top
      assertEquals(named + " " + summary, 500 + STAIRS_WIDTH / 2 - 3.5f, railing.getX(), 4);
      assertEquals(summary, 1000 - 12 * GOING / 2, railing.getY(), 6);
      assertEquals(summary, 12 * GOING, railing.getDepth(), 12);
      assertEquals(summary, 228 + 91, railing.getHeight(), 6);

      // 7 treads, a landing, then 8 treads to the right
      HomePieceOfFurniture turning = addStaircase(named, 7, 8, 19, 2000, 1000);
      summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + id(turning) + "\",\"width\":80}");
      assertTrue(summary, summary.contains("on 15 treads and risers and 1 landing"));
      summary = run("{\"action\":\"add_railing\",\"stairs\":\"" + id(turning) + "\",\"side\":\"left\"}");
      assertTrue(summary, summary.contains("Added the railing"));
      railing = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
      // Around the outside of the landing: as wide and as deep as both flights
      assertEquals(summary, STAIRS_WIDTH + 8 * GOING, railing.getWidth(), 12);
      assertEquals(summary, 7 * GOING + STAIRS_WIDTH, railing.getDepth(), 12);
      assertEquals(summary, 16 * 19 + 91, railing.getHeight(), 6);
    }
    // The staircase of the default catalog, whose shapes are named in French
    String summary = run("{\"action\":\"add_furniture\",\"name\":\"Staircase\",\"x\":3500,\"y\":1000}");
    HomePieceOfFurniture catalogStairs = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertEquals(summary, "Staircase", catalogStairs.getName());
    summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + id(catalogStairs) + "\"}");
    assertTrue(summary, summary.contains("on 12 treads and risers"));
    // A piece with no steps is refused with the reason
    HomePieceOfFurniture sofa = addStaircase(false, 2, 0, 19, 4500, 1000);
    summary = run("{\"action\":\"add_railing\",\"stairs\":\"" + id(sofa) + "\"}");
    assertTrue(summary, summary.contains("Couldn't run add_railing") && summary.contains("no steps were found in the model"));
    summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + id(sofa) + "\"}");
    assertTrue(summary, summary.contains("Couldn't run set_stair_runner") && summary.contains("no steps were found"));
  }

  // ---- The railing built on stairs ----

  private static boolean isHidden(HomePieceOfFurniture piece, String materialName) {
    if (piece.getModelMaterials() != null) {
      for (HomeMaterial material : piece.getModelMaterials()) {
        if (material != null && material.getName().equals(materialName)) {
          return material.getColor() != null && (material.getColor().intValue() >>> 24) == 0;
        }
      }
    }
    return false;
  }

  private static void flushEvents() throws Exception {
    for (int i = 0; i < 3; i++) {
      EventQueue.invokeAndWait(new Runnable() {
          public void run() {
          }
        });
    }
  }

  /**
   * <code>modify_furniture</code> with <code>railing</code> hides the handrail of the model and builds
   * a railing that moves, turns, is resized and is deleted with the stairs.
   */
  @Test
  public void testRailingStaysWithStairs() throws Exception {
    final HomePieceOfFurniture stairs = addStaircase(true, 7, 8, 19, 2000, 1000);
    String stairsId = id(stairs);
    String summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":{\"style\":\"square\","
        + "\"color\":\"#FFFFFF\",\"rail_color\":\"#3B2416\",\"post_color\":\"#3B2416\"}}");
    assertTrue(summary, summary.contains("Built the railing"));
    // On the side where the model had its handrail, which is hidden
    assertTrue(summary, summary.contains("the left side") && summary.contains("where the handrail of the model was"));
    assertTrue(summary, summary.contains("Hid the handrail of the model") && summary.contains("Handrail_left")
        && summary.contains("HandrailSupport_left"));
    assertTrue(isHidden(stairs, "Handrail_left"));
    assertTrue(isHidden(stairs, "HandrailSupport_left"));
    assertFalse(isHidden(stairs, "Tread"));
    // A newel at the foot, at the two ends of the landing, at its corner, and at the top
    assertEquals(summary, 5, number(summary, "(\\d+) newels"));
    // Two balusters on each of the 15 treads but beside the newels, and the ones of the landing
    int balusters = number(summary, "(\\d+) balusters");
    assertTrue(summary, balusters >= 30 && balusters <= 48);
    assertFalse(summary, summary.contains("building codes"));
    assertEquals(1, getParts("railing").size());
    final HomePieceOfFurniture railing = getParts("railing").get(0);
    assertEquals("Stair railing", railing.getName());
    assertEquals(stairs.getLevel(), railing.getLevel());
    // As wide as both flights, and as high as the handrail above the top tread
    assertEquals(STAIRS_WIDTH + 8 * GOING, railing.getWidth(), 20);
    assertEquals(16 * 19 + 91, railing.getElevation() + railing.getHeight(), 20);
    float dx = railing.getX() - stairs.getX();
    float dy = railing.getY() - stairs.getY();

    // Moved and turned by commands
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"dx\":300,\"dy\":-100}");
    assertTrue(summary, summary.contains("Followed their stairs"));
    assertEquals(dx, railing.getX() - stairs.getX(), 0.05f);
    assertEquals(dy, railing.getY() - stairs.getY(), 0.05f);
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"angle\":90}");
    assertEquals(stairs.getAngle(), railing.getAngle(), 1E-4f);
    assertEquals(-dy, railing.getX() - stairs.getX(), 0.05f);
    assertEquals(dx, railing.getY() - stairs.getY(), 0.05f);
    this.homeController.undo();
    assertEquals(0, railing.getAngle(), 1E-4f);
    assertEquals(dx, railing.getX() - stairs.getX(), 0.05f);
    // Resized: built again on the steps at their new height
    float railingTop = railing.getElevation() + railing.getHeight();
    Content model = railing.getModel();
    summary = run("{\"action\":\"resize\",\"ids\":[\"" + stairsId + "\"],\"height\":" + stairs.getHeight() * 0.9f + "}");
    assertTrue(summary, model != railing.getModel());
    assertTrue(railingTop + " " + railing.getHeight(), railing.getElevation() + railing.getHeight() < railingTop - 20);
    this.homeController.undo();
    assertEquals(railingTop, railing.getElevation() + railing.getHeight(), 0.05f);

    // Moved, deleted and brought back by hand
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          stairs.setX(stairs.getX() + 50);
          stairs.setAngle((float)Math.PI);
        }
      });
    flushEvents();
    assertEquals((float)Math.PI, railing.getAngle(), 1E-4f);
    assertEquals(-dx, railing.getX() - stairs.getX(), 0.05f);
    assertEquals(-dy, railing.getY() - stairs.getY(), 0.05f);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          home.deletePieceOfFurniture(stairs);
        }
      });
    flushEvents();
    assertFalse(this.home.getFurniture().contains(railing));
    final Level level = this.home.getSelectedLevel();
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          home.addPieceOfFurniture(stairs);
          stairs.setLevel(level);
        }
      });
    flushEvents();
    assertTrue(this.home.getFurniture().contains(railing));

    // Copied and pasted with its stairs: the copy of the railing stays with the copy of the stairs
    final HomePieceOfFurniture stairsCopy = (HomePieceOfFurniture)stairs.duplicate();
    final HomePieceOfFurniture railingCopy = (HomePieceOfFurniture)railing.duplicate();
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          stairsCopy.setX(stairs.getX() + 600);
          railingCopy.setX(railing.getX() + 600);
          home.addPieceOfFurniture(stairsCopy);
          home.addPieceOfFurniture(railingCopy);
          stairsCopy.setLevel(level);
          railingCopy.setLevel(level);
        }
      });
    flushEvents();
    assertEquals(2, getParts("railing").size());
    assertEquals(railing.getX() + 600, railingCopy.getX(), 0.05f);
    assertTrue(railingCopy.getProperty(PART_PROPERTY), railingCopy.getProperty(PART_PROPERTY).contains(stairsCopy.getId()));
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          stairsCopy.setY(stairsCopy.getY() + 80);
        }
      });
    flushEvents();
    assertEquals(railing.getY() + 80, railingCopy.getY(), 0.05f);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          home.deletePieceOfFurniture(stairsCopy);
        }
      });
    flushEvents();
    assertEquals(1, getParts("railing").size());
    assertTrue(this.home.getFurniture().contains(railing));

    // Changed: the options it had are kept
    stairsId = id(stairs);
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":{\"style\":\"turned_balusters\"}}");
    assertTrue(summary, summary.contains("Built again the railing") && summary.contains("style turned_balusters"));
    assertEquals(1, getParts("railing").size());
    assertTrue(railing.getProperty(PART_PROPERTY), railing.getProperty(PART_PROPERTY).contains("#3B2416"));
    // Deleted with its stairs by a command, and back with them
    summary = run("{\"action\":\"delete\",\"ids\":[\"" + stairsId + "\"]}");
    assertTrue(summary, summary.contains("Removed with their stairs"));
    assertTrue(getParts("railing").isEmpty());
    this.homeController.undo();
    assertTrue(this.home.getFurniture().contains(stairs));
    assertEquals(1, getParts("railing").size());

    // Removed, the handrail of the model staying hidden, then shown again
    stairsId = id(stairs);
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":false}");
    assertTrue(summary, summary.contains("Removed the railing"));
    assertTrue(getParts("railing").isEmpty());
    assertTrue(isHidden(stairs, "Handrail_left"));
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":true}");
    assertTrue(summary, summary.contains("Showed again the handrail of the model"));
    assertFalse(isHidden(stairs, "Handrail_left"));
    // Styles that stairs don't take are refused
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":{\"style\":\"glass\"}}");
    assertTrue(summary, summary.contains("Couldn't change the railing") && summary.contains("square or turned_balusters"));
  }

  // ---- Hidden materials ----

  private static void collectShapes(javax.media.j3d.Node node, List<javax.media.j3d.Shape3D> shapes) {
    if (node instanceof javax.media.j3d.Group) {
      java.util.Enumeration<?> children = ((javax.media.j3d.Group)node).getAllChildren();
      while (children.hasMoreElements()) {
        collectShapes((javax.media.j3d.Node)children.nextElement(), shapes);
      }
    } else if (node instanceof javax.media.j3d.Link) {
      collectShapes(((javax.media.j3d.Link)node).getSharedGroup(), shapes);
    } else if (node instanceof javax.media.j3d.Shape3D) {
      shapes.add((javax.media.j3d.Shape3D)node);
    }
  }

  /**
   * Returns the count of shapes of the given material that the 3D view draws for a piece, then the
   * count of the ones it doesn't draw.
   */
  private int [] countDrawnShapes(HomePieceOfFurniture piece, String material) {
    com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D piece3D =
        new com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D(piece, this.home, true, true);
    List<javax.media.j3d.Shape3D> shapes = new ArrayList<javax.media.j3d.Shape3D>();
    collectShapes(piece3D, shapes);
    int [] counts = new int [2];
    for (javax.media.j3d.Shape3D shape : shapes) {
      javax.media.j3d.Appearance appearance = shape.getAppearance();
      if (appearance != null && material.equals(appearance.getName())) {
        javax.media.j3d.RenderingAttributes attributes = appearance.getRenderingAttributes();
        counts [attributes == null || attributes.getVisible() ? 0 : 1]++;
      }
    }
    return counts;
  }

  /**
   * <code>set_material</code> with <code>visible</code> false, or an opacity of 0, hides a material:
   * the 3D scene doesn't draw its shapes and the OBJ export leaves them out.
   */
  @Test
  public void testHiddenMaterial() throws Exception {
    HomePieceOfFurniture stairs = addStaircase(true, 6, 0, 19, 500, 1000);
    String stairsId = id(stairs);
    int [] drawn = countDrawnShapes(stairs, "HandrailSupport_left");
    assertTrue(drawn [0] > 0);
    assertEquals(0, drawn [1]);
    String summary = run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"HandrailSupport_left\","
        + "\"visible\":false}");
    assertTrue(summary, summary.contains("Hid the material of") && summary.contains("\"HandrailSupport_left\""));
    assertTrue(isHidden(stairs, "HandrailSupport_left"));
    assertFalse(isHidden(stairs, "Handrail_left"));
    int [] hidden = countDrawnShapes(stairs, "HandrailSupport_left");
    assertEquals(0, hidden [0]);
    assertEquals(drawn [0], hidden [1]);
    assertTrue(countDrawnShapes(stairs, "Tread") [0] > 0);
    summary = run("{\"action\":\"list_materials\",\"id\":\"" + stairsId + "\"}");
    assertTrue(summary, summary.contains("\"HandrailSupport_left\" (hidden)"));

    // The OBJ export has no shape of the hidden material
    java.io.StringWriter text = new java.io.StringWriter();
    com.eteks.sweethome3d.j3d.OBJWriter writer = new com.eteks.sweethome3d.j3d.OBJWriter(text);
    writer.writeNode(new com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D(stairs, this.home, true, true));
    writer.close();
    assertFalse(text.toString().contains("HandrailSupport"));
    assertTrue(text.toString().contains("Tread"));

    // An opacity of 0 hides too, and the lowest opacity that shows stays 0.05
    summary = run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"Handrail_left\",\"opacity\":0}");
    assertTrue(summary, summary.contains("Hid the material of"));
    assertTrue(isHidden(stairs, "Handrail_left"));
    summary = run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"Riser\",\"opacity\":0.02}");
    assertTrue(summary, summary.contains("Couldn't run set_material") && summary.contains("0 (hidden"));
    this.homeController.undo();
    assertFalse(isHidden(stairs, "Handrail_left"));
    assertTrue(isHidden(stairs, "HandrailSupport_left"));
    // Shown again as the model draws it
    summary = run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"HandrailSupport_left\","
        + "\"visible\":true}");
    assertTrue(summary, summary.contains("Showed again the material of"));
    assertFalse(isHidden(stairs, "HandrailSupport_left"));
    assertTrue(countDrawnShapes(stairs, "HandrailSupport_left") [0] > 0);
    // A material that had a color gets it back
    run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"Tread\",\"color\":\"#6B2A1E\"}");
    run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"Tread\",\"visible\":false}");
    assertTrue(isHidden(stairs, "Tread"));
    run("{\"action\":\"set_material\",\"ids\":[\"" + stairsId + "\"],\"material\":\"Tread\",\"visible\":true}");
    for (HomeMaterial material : stairs.getModelMaterials()) {
      if (material != null && material.getName().equals("Tread")) {
        assertEquals(0xFF6B2A1E, material.getColor().intValue());
      }
    }
  }

  // ---- The height stairs climb ----

  /**
   * Stairs one riser taller than the height between two floors are reported by <code>check_home</code>
   * and rescaled by <code>fix_home</code>, with the numbers of the issue #338.
   */
  @Test
  public void testStairsTopMismatch() throws Exception {
    Level ground = new Level("Level 0", 91.44f, 12, 274);
    Level upper = new Level("Level 1", 377.83f, 12, 250);
    this.home.addLevel(ground);
    this.home.addLevel(upper);
    this.home.setSelectedLevel(ground);
    // 16 risers that climb 305.4 cm, under a handrail that makes the piece 405 cm high
    float share = 305.4f / 405;
    float riser = (ROD_HEIGHT + 2) * share / (1 - share) / 16;
    HomePieceOfFurniture stairs = addStaircase(true, 7, 8, riser, 2000, 1000);
    stairs.setHeight(405);
    float topTread = 405 * 16 * riser / (16 * riser + ROD_HEIGHT + 2);
    String stairsId = id(stairs);
    String report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("[stairs_top_mismatch]"));
    long above = Math.round(91.44 + topTread - 377.83);
    assertTrue(above + " " + report, above >= 17 && above <= 21);
    assertTrue(report, report.contains(stairsId + " \"Generated staircase\"'s top tread is"));
    assertTrue(report, Pattern.compile("top tread is 19(\\.\\d)? cm above the floor of Level 1 \\(one riser too many\\)")
        .matcher(report).find());
    assertTrue(report, report.contains("its 16 risers of"));
    float expectedHeight = 405 * (377.83f - 91.44f) / topTread;
    String summary = run("{\"action\":\"fix_home\",\"types\":[\"stairs_top_mismatch\"]}");
    assertTrue(summary, summary.contains("Rescaled the height of " + stairsId) && summary.contains("Fixed 1 issue"));
    assertEquals(expectedHeight, stairs.getHeight(), 0.05f);
    // The top tread is flush, with risers of 17.9 cm
    assertEquals(377.83f, 91.44f + stairs.getHeight() * topTread / 405, 0.05f);
    assertTrue(summary, summary.contains("risers of 17.9 cm"));
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("stairs_top_mismatch"));
    this.homeController.undo();
    assertEquals(405, stairs.getHeight(), 0.01f);
    // Stairs that stop a riser short
    stairs.setHeight(expectedHeight * 15 / 16);
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, Pattern.compile("top tread is 1\\d(\\.\\d)? cm below the floor of Level 1 \\(one riser too few\\)")
        .matcher(report).find());
    summary = run("{\"action\":\"fix_home\"}");
    assertEquals(summary, expectedHeight, stairs.getHeight(), 0.05f);

    // Stairs that end with a riser reach the floor one riser above their top tread
    this.home.setSelectedLevel(ground);
    HomePieceOfFurniture risered = addStaircase(this.home, this.preferences,
        createStaircaseModel(true, 15, 0, (377.83f - 91.44f) / 16, true), 0, 3000, 1000, ground);
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("stairs_top_mismatch"));
    risered.setHeight(risered.getHeight() * 1.06f);
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("The top riser of " + id(risered)) && report.contains("above the floor of Level 1"));
    summary = run("{\"action\":\"fix_home\"}");
    assertTrue(summary, summary.contains("Rescaled the height of " + id(risered)));
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("stairs_top_mismatch"));
    // Stairs made by add_stairs reach the floor they were built for
    this.home.setSelectedLevel(ground);
    summary = run("{\"action\":\"add_stairs\",\"x\":3500,\"y\":1000,\"shape\":\"L\"}");
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("stairs_top_mismatch"));
    // ... until the level above is moved
    upper.setElevation(377.83f + 12);
    report = run("{\"action\":\"check_home\"}");
    assertEquals(report, 3, report.split("\\[stairs_top_mismatch\\]").length - 1);
    assertTrue(report, report.contains("12 cm below the floor of Level 1 (the stairs stop short of it)"));
  }

  /**
   * The staircases of the default catalog reach the floor of a level 262 cm above theirs.
   */
  @Test
  public void testCatalogStaircasesReachTheirFloor() throws Exception {
    Level ground = new Level("Ground", 0, 12, 250);
    this.home.addLevel(ground);
    this.home.addLevel(new Level("Upstairs", 262, 12, 250));
    this.home.setSelectedLevel(ground);
    int count = 0;
    for (String name : new String [] {"Staircase", "Curve staircase", "Spiral staircase"}) {
      String summary = run("{\"action\":\"add_furniture\",\"name\":\"" + name + "\",\"x\":" + (500 + 400 * count) + ",\"y\":500}");
      if (this.home.getFurniture().size() > count) {
        count++;
      } else {
        System.out.println("Not in the catalog of the tests: " + name + " " + summary);
      }
    }
    assertTrue(count >= 1);
    String report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("stairs_top_mismatch"));
    // ... and are reported once the level is moved
    this.home.getLevels().get(1).setElevation(275);
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("[stairs_top_mismatch]")
        && Pattern.compile("13(\\.\\d)? cm below the floor of Upstairs").matcher(report).find());
  }

  // ---- The runner ----

  /**
   * <code>set_stair_runner</code> lays a runner on each tread, each riser and the landing, which stays
   * with its stairs and is removed with <code>runner</code> false.
   */
  @Test
  public void testRunner() throws Exception {
    HomePieceOfFurniture stairs = addStaircase(true, 7, 8, 19, 2000, 1000);
    String stairsId = id(stairs);
    String summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"width\":84,\"color\":\"#E3D9C6\","
        + "\"finish\":\"fabric\",\"edge_color\":\"#6B2A1E\"}");
    assertTrue(summary, summary.contains("Laid the runner"));
    assertTrue(summary, summary.contains("84 cm wide, on 15 treads and risers and 1 landing"));
    assertTrue(summary, summary.contains("fabric #E3D9C6"));
    // The treads and the risers of the model took the color of the edges
    assertTrue(summary, summary.contains("Colored the materials [Tread, Riser]"));
    int colored = 0;
    for (HomeMaterial material : stairs.getModelMaterials()) {
      if (material != null && (material.getName().equals("Tread") || material.getName().equals("Riser"))) {
        assertEquals(0xFF6B2A1E, material.getColor().intValue());
        colored++;
      }
    }
    assertEquals(2, colored);
    assertEquals(1, getParts("runner").size());
    HomePieceOfFurniture runner = getParts("runner").get(0);
    assertEquals("Stair runner", runner.getName());
    assertTrue(runner.getProperty("assistantFinishes"), runner.getProperty("assistantFinishes").contains("fabric"));
    // From the floor to the top tread, 84 cm wide in each flight: 8 cm of wood show at each side
    assertEquals(0, runner.getElevation(), 0.1f);
    assertEquals(16 * 19 + 0.8f, runner.getHeight(), 0.1f);
    // From the left side of the runner of the first flight to the end of the top tread
    assertEquals(STAIRS_WIDTH - 8 + 8 * GOING, runner.getWidth(), 1);
    // From the front of the first nosing to the far side of the runner of the second flight
    assertEquals(7 * GOING + NOSING + STAIRS_WIDTH - 8 + 0.8f, runner.getDepth(), 1);
    // A step of the runner is a few boxes: on the tread, around its nosing, down its riser
    java.io.InputStream in = runner.getModel().openStream();
    java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in, "ISO-8859-1"));
    int vertices = 0;
    float minX = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE;
    for (String line; (line = reader.readLine()) != null; ) {
      if (line.startsWith("v ")) {
        vertices++;
        String [] words = line.split("\\s+");
        float z = Float.parseFloat(words [3]);
        // In the first flight, which climbs toward the back from the front of the piece
        if (z > stairs.getDepth() / 2 - 6 * GOING) {
          minX = Math.min(minX, Float.parseFloat(words [1]));
          maxX = Math.max(maxX, Float.parseFloat(words [1]));
        }
      }
    }
    reader.close();
    assertTrue(vertices + " vertices", vertices >= 16 * 3 * 8);
    assertEquals(84, maxX - minX, 0.1f);

    // It follows its stairs
    float dx = runner.getX() - stairs.getX();
    run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"dx\":120,\"angle\":180}");
    assertEquals(-dx, runner.getX() - stairs.getX(), 0.05f);
    assertEquals(stairs.getAngle(), runner.getAngle(), 1E-4f);
    this.homeController.undo();
    assertEquals(dx, runner.getX() - stairs.getX(), 0.05f);
    // Laid again narrower, with the options it had
    summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"width\":60}");
    assertTrue(summary, summary.contains("Laid again the runner") && summary.contains("60 cm wide") && summary.contains("#E3D9C6"));
    assertEquals(1, getParts("runner").size());
    this.homeController.undo();
    assertEquals(STAIRS_WIDTH - 8 + 8 * GOING, runner.getWidth(), 1);
    // A runner wider than the treads leaves 2 cm at each side
    summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"width\":150}");
    assertTrue(summary, summary.contains("96 cm wide") && summary.contains("narrower than the 150 cm asked"));
    // Removed, and back with an undo
    summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"runner\":false}");
    assertTrue(summary, summary.contains("Removed the runner"));
    assertTrue(getParts("runner").isEmpty());
    this.homeController.undo();
    assertEquals(1, getParts("runner").size());

    // On stairs made by add_stairs, straight and around a quarter turn
    for (String shape : new String [] {"straight", "L", "U"}) {
      summary = run("{\"action\":\"add_stairs\",\"x\":4000,\"y\":1000,\"shape\":\"" + shape + "\",\"width\":100},"
          + "{\"action\":\"set_stair_runner\",\"id\":\"last\",\"width\":70,\"edge_color\":\"#6B2A1E\"}");
      assertTrue(summary, summary.contains("Laid the runner") && summary.contains("70 cm wide"));
      // One of the steps of the stairs that turn is their landing
      int steps = number(summary, "stairs of (\\d+) steps");
      assertEquals(summary, "straight".equals(shape) ? steps : steps - 1, number(summary, "on (\\d+) treads and risers"));
      assertEquals(summary, !"straight".equals(shape), summary.contains("1 landing"));
      assertTrue(summary, summary.contains("the whole piece took the color"));
    }
    // Spiral stairs are refused
    summary = run("{\"action\":\"add_stairs\",\"x\":5000,\"y\":1000,\"shape\":\"spiral\"},"
        + "{\"action\":\"set_stair_runner\",\"id\":\"last\"}");
    assertTrue(summary, summary.contains("Couldn't run set_stair_runner") && summary.contains("its steps turn"));
  }

  // ---- Saved and opened again ----

  @Test
  public void testSavedAndOpenedAgain() throws Exception {
    HomePieceOfFurniture stairs = addStaircase(true, 7, 8, 19, 2000, 1000);
    String stairsId = id(stairs);
    run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":{\"rail_color\":\"#3B2416\"}},"
        + "{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"width\":84,\"edge_color\":\"#6B2A1E\"}");
    assertEquals(1, getParts("railing").size());
    assertEquals(1, getParts("runner").size());
    File file = File.createTempFile("stairs", ".sh3d");
    file.deleteOnExit();
    new HomeFileRecorder().writeHome(this.home, file.getPath());
    open(new HomeFileRecorder().readHome(file.getPath()));
    assertEquals(3, this.home.getFurniture().size());
    HomePieceOfFurniture openedStairs = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if ("Generated staircase".equals(piece.getName())) {
        openedStairs = piece;
      }
    }
    assertNotNull(openedStairs);
    assertTrue(isHidden(openedStairs, "Handrail_left"));
    assertTrue(isHidden(openedStairs, "HandrailSupport_left"));
    HomePieceOfFurniture railing = getParts("railing").get(0);
    HomePieceOfFurniture runner = getParts("runner").get(0);
    assertNull(railing.getProperty("com.eteks.sweethome3d.railing"));
    float railingX = railing.getX();
    float runnerX = runner.getX();
    // They still follow their stairs, and are still changed and removed through them
    stairsId = id(openedStairs);
    String summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"dx\":200}");
    assertTrue(summary, summary.contains("Followed their stairs"));
    assertEquals(railingX + 200, railing.getX(), 0.05f);
    assertEquals(runnerX + 200, runner.getX(), 0.05f);
    summary = run("{\"action\":\"set_stair_runner\",\"id\":\"" + stairsId + "\",\"color\":\"#C8B89A\"}");
    assertTrue(summary, summary.contains("Laid again the runner") && summary.contains("84 cm wide") && summary.contains("#C8B89A"));
    summary = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + stairsId + "\"],\"railing\":false}");
    assertTrue(summary, summary.contains("Removed the railing"));
    assertTrue(getParts("railing").isEmpty());
    file.delete();
  }
}

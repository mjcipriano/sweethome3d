/*
 * AssistantRoofClipTest.java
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
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the roofs that stop at the wall of a taller part of the building without changing shape,
 * their gutters, downspouts and fascia by edge and by span, their dormers that stay where they are,
 * the walls reported above a roof, and the keys of the objects nested in the commands of roofs.
 */
public class AssistantRoofClipTest {
  private String                   previousNo3D;
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    this.preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    this.preferences.getFurnitureCatalog().add(new com.eteks.sweethome3d.model.FurnitureCategory("Test openings"),
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow(null, "Zz roof window", null, dummy, dummy, 90, 20, 120, 80, true,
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

  private HomePieceOfFurniture getRoof() {
    HomePieceOfFurniture roof = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty("assistantRoofSpec") != null) {
        roof = piece;
      }
    }
    assertNotNull(roof);
    return roof;
  }

  private HomeDoorOrWindow getDormerWindow() {
    HomeDoorOrWindow window = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece instanceof HomeDoorOrWindow) {
        window = (HomeDoorOrWindow)piece;
      }
    }
    assertNotNull(window);
    return window;
  }

  /**
   * Returns the bounds {min x, min height, min y, max x, max height, max y} of the faces of the model of
   * a piece for each of its materials, in the coordinates of the plan, with the bounds of the whole
   * model under the key <code>all</code>. The first material of a roof is the one of its slopes,
   * the last one the metal of its gutters when it has some.
   */
  private static Map<String, float []> getModelBounds(HomePieceOfFurniture piece) throws IOException {
    InputStream in = piece.getModel().openStream();
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte [] buffer = new byte [8192];
      int count;
      while ((count = in.read(buffer)) != -1) {
        out.write(buffer, 0, count);
      }
      List<float []> vertices = new ArrayList<float []>();
      Map<String, float []> bounds = new LinkedHashMap<String, float []>();
      String material = "";
      for (String line : out.toString("ISO-8859-1").split("\n")) {
        String [] fields = line.trim().split("\\s+");
        if (fields [0].equals("v")) {
          vertices.add(new float [] {Float.parseFloat(fields [1]), Float.parseFloat(fields [2]), Float.parseFloat(fields [3])});
        } else if (fields [0].equals("usemtl")) {
          material = fields [1];
        } else if (fields [0].equals("f")) {
          for (int i = 1; i < fields.length; i++) {
            String index = fields [i].indexOf('/') >= 0 ? fields [i].substring(0, fields [i].indexOf('/')) : fields [i];
            float [] vertex = vertices.get(Integer.parseInt(index) - 1);
            // What is under 1 m, as the foot of a downspout, is kept apart too
            for (String key : vertex [1] < 100 ? new String [] {material, "all", "low:" + material} : new String [] {material, "all"}) {
              float [] materialBounds = bounds.get(key);
              if (materialBounds == null) {
                materialBounds = new float [] {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
                                               -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
                bounds.put(key, materialBounds);
              }
              for (int c = 0; c < 3; c++) {
                materialBounds [c] = Math.min(materialBounds [c], vertex [c]);
                materialBounds [c + 3] = Math.max(materialBounds [c + 3], vertex [c]);
              }
            }
          }
        }
      }
      return bounds;
    } finally {
      in.close();
    }
  }

  private static final String ROOF_COLOR = "color_8C4A3C";
  private static final String FASCIA_COLOR = "color_F4F2EE";
  private static final String GUTTER_COLOR = "color_9A9C9E";

  private Wall addWall(float xStart, float yStart, float xEnd, float yEnd, float height) {
    Wall wall = new Wall(xStart, yStart, xEnd, yEnd, 20, height);
    this.home.addWall(wall);
    HomeItemIds.ensureIds(this.home);
    return wall;
  }

  private static double getTop(String summary) {
    java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("top at ([0-9.]+) cm above").matcher(summary);
    assertTrue(summary, matcher.find());
    return Double.parseDouble(matcher.group(1));
  }

  /**
   * The repro of the issue: a one-story L of walls whose east edge runs along a two-story wall, a roof
   * with hips on all its edges, then the edge along the tall wall stopped at that wall.
   */
  @Test
  public void testEdgeClippedAtTallerWallKeepsRoofAndDormer() throws Exception {
    // The one-story wing, an L, and the west wall of the two-story part along x = 1000
    addWall(0, 0, 1000, 0, 250);
    addWall(1000, 500, 600, 500, 250);
    addWall(600, 500, 600, 900, 250);
    addWall(600, 900, 0, 900, 250);
    addWall(0, 900, 0, 0, 250);
    Wall tallWall = addWall(1000, 0, 1000, 500, 550);
    String summary = run("{\"action\":\"add_roof\",\"points\":[[0,0],[1000,0],[1000,500],[600,500],[600,900],[0,900]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":30,\"type\":\"hip\",\"gutters\":true,"
        + "\"dormers\":[{\"side\":\"north\",\"offset\":300,\"width\":150,\"height\":110,\"window\":\"Zz roof window\"}]}");
    assertTrue(summary, summary.contains("6 eaves and 0 gables"));
    HomePieceOfFurniture roof = getRoof();
    double top = getTop(summary);
    Map<String, float []> bounds = getModelBounds(roof);
    // With its overhang and its gutter, the roof goes through the tall wall
    assertEquals(1042, bounds.get("all") [3], 0.01f);
    assertEquals(1030, bounds.get(ROOF_COLOR) [3], 0.01f);
    HomeDoorOrWindow window = getDormerWindow();
    float windowX = window.getX();
    float windowY = window.getY();
    float windowElevation = window.getElevation();
    assertTrue(run("{\"action\":\"describe_item\",\"id\":\"F1\"}"), run("{\"action\":\"describe_item\",\"id\":\"F1\"}")
        .contains("on the edge 1, its center 300 cm from the start of that edge"));

    // The edge 2 runs along the tall wall
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":{\"index\":2,\"type\":\"clip\"}}");
    assertTrue(summary, summary.contains("Modified the roof F1"));
    assertEquals("The top of the roof didn't move", top, getTop(summary), 0.01);
    assertTrue(summary, summary.contains("6 eaves and 0 gables"));
    bounds = getModelBounds(roof);
    // Nothing of the roof beyond the plane of the wall: slopes, underside, fascia, gutter, downspouts
    for (Map.Entry<String, float []> entry : bounds.entrySet()) {
      assertTrue(entry.getKey() + " goes to x = " + entry.getValue() [3], entry.getValue() [3] <= 1000.01f);
    }
    assertEquals(1000, bounds.get(ROOF_COLOR) [3], 0.01f);
    // The other edges keep their overhang, their fascia and their gutter
    assertEquals(-42, bounds.get("all") [0], 0.01f);
    assertEquals(-42, bounds.get("all") [2], 0.01f);
    assertEquals(942, bounds.get("all") [5], 0.01f);
    assertEquals(-30, bounds.get(FASCIA_COLOR) [0], 0.01f);
    // The dormer and its window are where they were
    assertTrue(summary, summary.contains("on the edge 1, its center 300 cm from the start of that edge"));
    assertEquals(windowX, getDormerWindow().getX(), 0.01f);
    assertEquals(windowY, getDormerWindow().getY(), 0.01f);
    assertEquals(windowElevation, getDormerWindow().getElevation(), 0.01f);
    // The tall wall isn't taken as a wall left above the roof
    assertFalse(summary, summary.contains("above this roof"));
    assertTrue(run("{\"action\":\"describe_item\",\"id\":\"F1\"}"), run("{\"action\":\"describe_item\",\"id\":\"F1\"}").contains("2 clip"));

    // The same shape as a hip without overhang would give: only what hangs at the edge differs
    run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":{\"index\":2,\"type\":\"hip\",\"overhang\":0}}");
    Map<String, float []> hipBounds = getModelBounds(roof);
    assertEquals(bounds.get(ROOF_COLOR) [4], hipBounds.get(ROOF_COLOR) [4], 0.01f);
    assertEquals(1000, hipBounds.get(ROOF_COLOR) [3], 0.01f);
    assertTrue("The gutter of a hip hangs beyond the wall", hipBounds.get(GUTTER_COLOR) [3] > 1005);

    // Undone in one step each
    this.homeController.undo();
    assertEquals(1000, getModelBounds(roof).get("all") [3], 0.01f);
    this.homeController.undo();
    assertEquals(1042, getModelBounds(roof).get("all") [3], 0.01f);
    assertEquals(tallWall.getHeight(), Float.valueOf(550));
  }

  /**
   * A roof drawn over the taller part of the building is cut at the face of its walls.
   */
  @Test
  public void testRoofClippedToWallsAndRooms() throws Exception {
    // A two-story part of 400 x 500 cm at the east of a one-story wing
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Family room\",\"x\":1000,\"y\":0,\"width\":400,\"depth\":500,"
        + "\"thickness\":20,\"height\":550}");
    Wall westWall = null;
    for (Wall wall : this.home.getWalls()) {
      if (Math.abs(wall.getXStart() - wall.getXEnd()) < 1 && Math.abs(wall.getXStart() - 1000) < 15) {
        westWall = wall;
      }
    }
    assertNotNull(westWall);
    float wallFace = Math.min(westWall.getPoints() [0][0], westWall.getPoints() [1][0]);
    for (float [] point : westWall.getPoints()) {
      wallFace = Math.min(wallFace, point [0]);
    }
    // The roof of the wing was drawn 150 cm into the two-story part
    String roofCommand = "{\"action\":\"add_roof\",\"points\":[[0,0],[1150,0],[1150,500],[0,500]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":30,\"gutters\":true";
    String summary = run(roofCommand + "}");
    HomePieceOfFurniture roof = getRoof();
    double top = getTop(summary);
    assertTrue(getModelBounds(roof).get("all") [3] > 1150);

    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"clip_to_walls\":[\"" + HomeItemIds.getId(westWall) + "\"]}");
    assertTrue(summary, summary.contains("clipped at the face of [" + HomeItemIds.getId(westWall) + "]"));
    Map<String, float []> bounds = getModelBounds(roof);
    for (Map.Entry<String, float []> entry : bounds.entrySet()) {
      assertTrue(entry.getKey() + " goes to x = " + entry.getValue() [3], entry.getValue() [3] <= wallFace + 0.02f);
    }
    assertEquals(wallFace, bounds.get(ROOF_COLOR) [3], 0.02f);
    assertEquals("The slopes keep their planes", top, getTop(summary), 0.01);
    assertEquals(-42, bounds.get("all") [0], 0.01f);
    // The end of the roof is closed at the wall: a wall fitted up to its underside would leave it open
    assertTrue(hasFaceAtX(roof, wallFace));
    // A roof built before its ends were closed is reported, and built again by fix_home
    assertFalse(run("{\"action\":\"check_home\"}").contains("[roof_seam]"));
    roof.setProperty("assistantRoofBuild", "3");
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("[roof_seam] The roof F1 \"Roof\" was built by a version that left its end open along the walls that cut it"));
    run("{\"action\":\"fix_home\",\"types\":[\"roof_seam\"]}");
    assertEquals("4", roof.getProperty("assistantRoofBuild"));
    assertFalse(run("{\"action\":\"check_home\"}").contains("[roof_seam]"));
    this.homeController.undo();
    roof.setProperty("assistantRoofBuild", "4");
    assertTrue(run("{\"action\":\"describe_item\",\"id\":\"F1\"}"), run("{\"action\":\"describe_item\",\"id\":\"F1\"}").contains("clipped by walls in 1 place"));
    // What was cut isn't under the roof anymore
    assertTrue(summary, !summary.contains("above this roof"));

    // The cut is removed, then found from the rooms with taller walls
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"clip\":false}");
    assertTrue(summary, summary.contains("isn't clipped by walls anymore"));
    assertTrue(getModelBounds(roof).get("all") [3] > 1150);
    assertTrue("The walls of the two-story part go through the roof: " + summary, summary.contains("above this roof"));
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"clip\":\"taller_walls\"}");
    assertTrue(summary, summary.contains("clipped at the face of [R1]"));
    assertEquals(wallFace, getModelBounds(roof).get(ROOF_COLOR) [3], 0.02f);
    assertFalse(summary, summary.contains("above this roof"));

    // And asked when the roof is built, with a room
    this.homeController.undo();
    this.homeController.undo();
    this.homeController.undo();
    this.homeController.undo();
    assertEquals(0, this.home.getFurniture().size());
    summary = run(roofCommand + ",\"clip_to_rooms\":[\"R1\"]}");
    assertTrue(summary, summary.contains("clipped at the face of [R1]"));
    assertEquals(wallFace, getModelBounds(getRoof()).get(ROOF_COLOR) [3], 0.02f);
    // Ids that aren't walls or rooms are refused
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F2\",\"clip_to_walls\":[\"R1\"]}");
    assertTrue(summary, summary.contains("isn't a wall"));
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F2\",\"clip\":\"everything\"}");
    assertTrue(summary, summary.contains("\"clip\" is \"taller_walls\""));
  }

  /**
   * Gutters, downspouts and fascia are chosen for the whole roof, for an edge or for spans of an edge,
   * and changed without changing the shape of the roof.
   */
  @Test
  public void testGuttersByEdgeAndSpan() throws Exception {
    // The edges: 1 north, 2 east, 3 south, 4 west
    String summary = run("{\"action\":\"add_roof\",\"points\":[[0,0],[1000,0],[1000,600],[0,600]],\"eave_height\":250,\"pitch\":30,"
        + "\"overhang\":30,\"edges\":[{\"type\":\"hip\",\"gutter\":true},{\"type\":\"hip\"},{\"type\":\"hip\"},{\"type\":\"hip\"}]}");
    HomePieceOfFurniture roof = getRoof();
    double top = getTop(summary);
    float [] gutter = getModelBounds(roof).get(GUTTER_COLOR);
    // Only along the north edge, with its downspout
    assertEquals(-42, gutter [2], 0.01f);
    assertTrue(gutter [5] < 0);
    assertEquals(0, gutter [1], 0.01f);
    // The downspout comes down against the north wall, past the corner of the roof, not in the air under its overhang
    float [] foot = getModelBounds(roof).get("low:" + GUTTER_COLOR);
    assertTrue("Against the wall: " + foot [2] + " to " + foot [5], foot [2] >= -14 && foot [5] <= 0);
    assertTrue("Along the wall: " + foot [0] + " to " + foot [3], foot [0] >= 0 && foot [3] <= 1000);
    // A roof built before that is reported, and built again by fix_home
    assertEquals("4", roof.getProperty("assistantRoofBuild"));
    assertFalse(run("{\"action\":\"check_home\"}").contains("[downspout_off_wall]"));
    roof.setProperty("assistantRoofBuild", null);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("warning [downspout_off_wall] F1 \"Roof\" has downspouts placed at the start of each gutter"));
    assertTrue(check, check.contains("with its overhang of 30 cm"));
    String fix = run("{\"action\":\"fix_home\",\"types\":[\"downspout_off_wall\"]}");
    assertEquals(fix, "4", roof.getProperty("assistantRoofBuild"));
    assertFalse(run("{\"action\":\"check_home\"}").contains("[downspout_off_wall]"));

    // Along every edge but the east one
    summary = run("{\"action\":\"set_gutters\",\"roof\":\"F1\",\"gutters\":true,\"downspouts\":false,"
        + "\"edges\":[{\"index\":2,\"gutter\":false}]}");
    assertTrue(summary, summary.contains("Changed the gutters of the roof F1, whose shape didn't change: "
        + "gutters along the edges 1, 3, 4, none along the edges 2; no downspout"));
    gutter = getModelBounds(roof).get(GUTTER_COLOR);
    assertEquals(-42, gutter [0], 0.01f);
    assertEquals(642, gutter [5], 0.01f);
    assertTrue("No gutter at the east: " + gutter [3], gutter [3] <= 1030.01f);
    assertTrue("No downspout: " + gutter [1], gutter [1] > 200);
    assertEquals(top, getModelBounds(roof).get(ROOF_COLOR) [4], 0.01f);
    assertEquals("Without the gutter of the east edge", 1072, roof.getWidth(), 0.01f);

    // Along a part of the south edge, which starts at its east end, and downspouts where they are
    summary = run("{\"action\":\"set_gutters\",\"roof\":\"F1\",\"gutters\":false,"
        + "\"edges\":[{\"index\":3,\"gutter_spans\":[[200,500]]},{\"index\":2,\"gutter\":null}],"
        + "\"downspouts\":[{\"edge\":3,\"at\":220},{\"edge\":4,\"at\":300,\"size\":9},{\"edge\":9,\"at\":0}]}");
    assertTrue(summary, summary.contains("gutters along the edges 1, 3 (200 to 500 cm), none along the edges 2, 4"));
    assertTrue(summary, summary.contains("ignored the key [size] of the downspout 2. Its keys: [edge, at, to]"));
    assertTrue(summary, summary.contains("the downspout 3 was ignored"));
    gutter = getModelBounds(roof).get(GUTTER_COLOR);
    // The edge 1 keeps the gutter it asked for; the one of the edge 3 runs from x = 800 to x = 500
    assertEquals(-42, gutter [2], 0.01f);
    assertEquals(642, gutter [5], 0.01f);
    assertEquals("A downspout stands along the west edge", -36f, gutter [0], 0.5f);
    assertEquals(0, gutter [1], 0.01f);
    // Without the gutter of the north edge, the metal is where the spans and the downspouts put it
    summary = run("{\"action\":\"modify_gutters\",\"roof\":\"F1\",\"edges\":[{\"index\":1,\"gutter\":false}],"
        + "\"downspouts\":[{\"edge\":3,\"at\":220}]}");
    gutter = getModelBounds(roof).get(GUTTER_COLOR);
    assertEquals(500, gutter [0], 0.01f);
    assertEquals(800, gutter [3], 0.01f);
    assertTrue(gutter [2] > 590);

    // A fascia for one edge, and an edge without it
    run("{\"action\":\"set_gutters\",\"roof\":\"F1\",\"fascia\":false,\"edges\":[{\"index\":4,\"fascia\":true}]}");
    float [] fascia = getModelBounds(roof).get(FASCIA_COLOR);
    assertEquals(-30, fascia [0], 0.01f);
    assertEquals(-30, fascia [3], 0.01f);

    // Unknown keys and edges are told
    summary = run("{\"action\":\"set_gutters\",\"roof\":\"F1\",\"edges\":[{\"index\":2,\"gutter\":true,\"pitch\":40}]}");
    assertTrue(summary, summary.contains("ignored the key [pitch] of the edge 2. Its keys: [gutter, gutter_spans, fascia]"));
    assertEquals("Its slopes didn't change", top, getModelBounds(roof).get(ROOF_COLOR) [4], 0.01f);
    summary = run("{\"action\":\"set_gutters\",\"roof\":\"F1\",\"edges\":[{\"index\":7,\"gutter\":true}]}");
    assertTrue(summary, summary.contains("numbered from 1 to 4"));
    summary = run("{\"action\":\"set_gutters\",\"roof\":\"F1\"}");
    assertTrue(summary, summary.contains("give what changes"));
    // An edge changed by modify_roof keeps its gutter
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":{\"index\":1,\"pitch\":35}}");
    assertTrue(run("{\"action\":\"describe_item\",\"id\":\"F1\"}"), run("{\"action\":\"describe_item\",\"id\":\"F1\"}")
        .contains("gutters along the edges 2, 3 (200 to 500 cm), none along the edges 1, 4"));
  }

  /**
   * The keys of the objects nested in the commands of roofs are checked as the ones of the commands,
   * and the values that are changed are told.
   */
  @Test
  public void testNestedKeysAndClampedValuesAreReported() throws Exception {
    String summary = run("{\"action\":\"add_roof\",\"points\":[[0,0],[1000,0],[1000,600],[0,600]],\"eave_height\":250,\"pitch\":30,"
        + "\"colour\":\"#112233\","
        + "\"edges\":[{\"type\":\"hip\",\"gutters\":true},{\"type\":\"hip\",\"pitch\":95},{\"type\":\"hip\"},{\"type\":\"hip\",\"overhang\":-5}],"
        + "\"dormers\":[{\"side\":\"north\",\"width\":150,\"height\":110,\"depth\":90,"
        + "\"windows\":[{\"name\":\"Zz roof window\",\"sil\":20}]}]}");
    assertTrue(summary, summary.contains("add_roof ignored the key [colour]"));
    assertTrue(summary, summary.contains("add_roof ignored the key [gutters] of the edge 1. "
        + "Its keys: [type, pitch, overhang, eave_height, eave_spans, gutter, gutter_spans, fascia, clip_of]"));
    assertTrue(summary, summary.contains("ignored the key [depth] of the dormer"));
    assertTrue(summary, summary.contains("ignored the key [sil] of a window of the dormer. Its keys: [name, width, height, sill]"));
    assertTrue(summary, summary.contains("the pitch 95 of the edge 2 isn't between 1 and 80 degrees: 30 was used"));
    assertTrue(summary, summary.contains("the overhang -5 of the edge 4 isn't between 0 and 300 cm: 30 was used"));
    assertFalse("The key that was dropped isn't kept with the roof", getRoof().getProperty("assistantRoofSpec").contains("gutters"));

    // The case of the issue: a key that doesn't exist in an edge of modify_roof
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":[{\"index\":3,\"type\":\"hip\",\"overhang\":0,\"gutters\":false}]}");
    assertTrue(summary, summary.contains("modify_roof ignored the key [gutters] of the edge 3"));
    assertTrue(summary, summary.contains("Modified the roof F1"));
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":[{\"index\":3,\"gutter\":false}],\"eaves\":260}");
    assertFalse(summary, summary.contains("of the edge 3"));
    assertTrue(summary, summary.contains("modify_roof ignored the key [eaves]"));

    // A negative setback is refused aloud
    summary = run("{\"action\":\"modify_dormer\",\"roof\":\"F1\",\"index\":1,\"setback\":-18,\"with\":200}");
    assertTrue(summary, summary.contains("the setback -18 of the dormer 1 was changed to 0: a dormer can't stand in front of its edge"));
    assertTrue(summary, summary.contains("modify_dormer ignored the key [with] of the dormer"));
    assertTrue(summary, summary.contains("0 cm back from it"));
    summary = run("{\"action\":\"modify_dormer\",\"roof\":\"F1\",\"index\":1,\"setback\":40,\"width\":2000,\"height\":5}");
    assertTrue(summary, summary.contains("the width 2000 of the dormer 1 was changed to 980"));
    assertTrue(summary, summary.contains("the height 5 of the dormer 1 was changed to 20"));
    summary = run("{\"action\":\"add_dormer\",\"roof\":\"F1\",\"side\":\"south\",\"width\":120,\"hieght\":100}");
    assertTrue(summary, summary.contains("add_dormer ignored the key [hieght] of the dormer"));
  }

  /**
   * A dormer stays on its side, at its place in the plan, when the edges or the corners of its roof change.
   */
  @Test
  public void testDormersStayWhereTheyAre() throws Exception {
    // Two eaves look to the east: the edge 2 of 500 cm and the edge 4 of 400 cm
    String summary = run("{\"action\":\"add_roof\",\"points\":[[0,0],[1000,0],[1000,500],[600,500],[600,900],[0,900]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":30,"
        + "\"dormers\":[{\"side\":\"east\",\"position\":0.3,\"width\":150,\"height\":110,\"window\":\"Zz roof window\"}]}");
    assertTrue(summary, summary.contains("1 dormer"));
    String description = run("{\"action\":\"describe_item\",\"id\":\"F1\"}");
    assertTrue(description, description.contains("on the edge 2, its center 150 cm from the start of that edge"));
    float windowX = getDormerWindow().getX();
    float windowY = getDormerWindow().getY();
    assertEquals(150, windowY, 0.5f);

    // Its edge becomes a gable: the dormer isn't moved to the other eave that looks to the east
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":{\"index\":2,\"type\":\"gable\"}}");
    assertTrue(summary, summary.contains("the dormer 1 wasn't built: the edge 2 it stands on is now a gable"));
    assertTrue(summary, summary.contains("1: NOT BUILT"));
    assertFalse(summary, summary.contains("on the edge 4"));
    // Back to a hip, it is where it was
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"edge\":{\"index\":2,\"type\":\"hip\"}}");
    assertTrue(summary, summary.contains("on the edge 2, its center 150 cm from the start of that edge"));
    assertEquals(windowX, getDormerWindow().getX(), 0.01f);
    assertEquals(windowY, getDormerWindow().getY(), 0.01f);

    // The corner at the start of its edge moves to the north and a corner is added before it: the dormer
    // stays at the same point of the plan, on the edge that now looks to the east
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\","
        + "\"points\":[[0,0],[500,0],[500,-200],[1000,-200],[1000,500],[600,500],[600,900],[0,900]]}");
    assertTrue(summary, summary.contains("on the edge 4, its center 350 cm from the start of that edge"));
    assertEquals(windowX, getDormerWindow().getX(), 0.01f);
    assertEquals(windowY, getDormerWindow().getY(), 0.01f);

    // A new place is measured on the edge it stands on
    summary = run("{\"action\":\"modify_dormer\",\"roof\":\"F1\",\"index\":1,\"offset\":500}");
    assertTrue(summary, summary.contains("on the edge 4, its center 500 cm from the start of that edge"));
    assertEquals(300, getDormerWindow().getY(), 0.5f);
    // And a side given again chooses the edge
    summary = run("{\"action\":\"modify_dormer\",\"roof\":\"F1\",\"index\":1,\"side\":\"south\",\"position\":0.5}");
    assertTrue(summary, summary.contains("on the edge 7"));
  }

  /**
   * The answer of a command that changes a roof names the walls it leaves above the roof.
   */
  @Test
  public void testWallsLeftAboveRoofAreNamed() throws Exception {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Attic\",\"x\":0,\"y\":0,\"width\":1000,\"depth\":600,\"thickness\":20,\"height\":250},"
        + "{\"action\":\"add_roof\",\"points\":[[-10,-10],[1010,-10],[1010,610],[-10,610]],\"eave_height\":250,\"pitch\":40,"
        + "\"overhang\":30,\"type\":\"gable\",\"gable_walls\":false},"
        + "{\"action\":\"fit_walls_to_roof\",\"roof\":\"F1\"}");
    int walls = this.home.getWalls().size();
    assertTrue(walls > 4);
    // A lower pitch: the walls under the gables rise above the roof
    String summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"pitch\":20}");
    assertTrue(summary, summary.contains("walls now rise above this roof: "));
    assertTrue(summary, summary.contains("{\"action\":\"fit_walls_to_roof\",\"roof\":\"F1\",\"ids\":[\"W"));
    assertFalse(summary, summary.contains("Run fit_walls_to_roof again if walls were fitted"));
    // The command of the answer fits them
    String fit = summary.substring(summary.indexOf("{\"action\":\"fit_walls_to_roof\""));
    fit = fit.substring(0, fit.indexOf('}') + 1);
    run(fit);
    // A steeper pitch leaves no wall above the roof
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"F1\",\"pitch\":21}");
    assertFalse(summary, summary.contains("above this roof"));
    assertTrue(summary, summary.contains("Run fit_walls_to_roof again if walls were fitted"));
  }

  /**
   * Returns <code>true</code> if a face of the model of a piece, 5 cm high at least, stands in the
   * plane of the given abscissa.
   */
  private static boolean hasFaceAtX(HomePieceOfFurniture piece, float x) throws IOException {
    InputStream in = piece.getModel().openStream();
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte [] buffer = new byte [8192];
      int count;
      while ((count = in.read(buffer)) != -1) {
        out.write(buffer, 0, count);
      }
      List<float []> vertices = new ArrayList<float []>();
      for (String line : out.toString("ISO-8859-1").split("\n")) {
        String [] fields = line.trim().split("\\s+");
        if (fields [0].equals("v")) {
          vertices.add(new float [] {Float.parseFloat(fields [1]), Float.parseFloat(fields [2]), Float.parseFloat(fields [3])});
        } else if (fields [0].equals("f")) {
          boolean inPlane = true;
          float minHeight = Float.MAX_VALUE;
          float maxHeight = -Float.MAX_VALUE;
          for (int i = 1; i < fields.length; i++) {
            String index = fields [i].indexOf('/') >= 0 ? fields [i].substring(0, fields [i].indexOf('/')) : fields [i];
            float [] vertex = vertices.get(Integer.parseInt(index) - 1);
            inPlane &= Math.abs(vertex [0] - x) < 0.03f;
            minHeight = Math.min(minHeight, vertex [1]);
            maxHeight = Math.max(maxHeight, vertex [1]);
          }
          if (inPlane && maxHeight - minHeight >= 5) {
            return true;
          }
        }
      }
      return false;
    } finally {
      in.close();
    }
  }

  /**
   * A wall that runs past a side of a roof cuts only what the other walls and it enclose.
   */
  @Test
  public void testWallPastASideOfRoofClipsOnlyBehindIt() throws Exception {
    // The two-story wall at the west of the roof, and the wall that leaves it toward the west
    Wall westWall = addWall(400, 270, 400, 450, 550);
    Wall sideWall = addWall(100, 270, 410, 270, 550);
    String roofCommand = "{\"action\":\"add_roof\",\"points\":[[400,100],[800,100],[800,450],[400,450]],"
        + "\"eave_height\":250,\"pitch\":30,\"overhang\":25";
    String summary = run(roofCommand + ",\"clip_to_walls\":[\"" + HomeItemIds.getId(westWall) + "\",\""
        + HomeItemIds.getId(sideWall) + "\"]}");
    assertTrue(summary, summary.contains("clipped at the face of"));
    assertFalse(summary, summary.contains("runs past a side"));
    HomePieceOfFurniture roof = getRoof();
    List<?> areas = (List<?>)((Map<?, ?>)com.eteks.sweethome3d.viewcontroller.JSONParser.parse(
        roof.getProperty("assistantRoofSpec"))).get("clip_areas");
    assertFalse(areas.isEmpty());
    for (Object area : areas) {
      for (Object point : (List<?>)area) {
        // Nothing is cut at the north of the side wall, where the eave runs along the outside
        assertTrue(String.valueOf(areas), ((Number)((List<?>)point).get(1)).doubleValue() >= 259.9);
      }
    }
    // The west eave is whole at the north of the walls, and stops at the face of the west wall behind them
    assertEquals(375, getModelBounds(roof).get(ROOF_COLOR) [0], 0.01f);

    // Alone, the side wall doesn't tell which part of the roof is behind it
    this.homeController.undo();
    summary = run(roofCommand + ",\"clip_to_walls\":[\"" + HomeItemIds.getId(sideWall) + "\"]}");
    assertTrue(summary, summary.contains("runs past a side of the roof"));
    assertTrue(summary, summary.contains("only the wall itself was cut out of the roof"));
    areas = (List<?>)((Map<?, ?>)com.eteks.sweethome3d.viewcontroller.JSONParser.parse(
        getRoof().getProperty("assistantRoofSpec"))).get("clip_areas");
    for (Object area : areas) {
      for (Object point : (List<?>)area) {
        double y = ((Number)((List<?>)point).get(1)).doubleValue();
        assertTrue(String.valueOf(areas), y >= 259.9 && y <= 280.1);
      }
    }
  }

  /**
   * With "force", the wall of a taller part of the building is raised under a gable that goes above it,
   * and lowered nowhere.
   */
  @Test
  public void testForcedFitOnlyRaisesTallerWalls() throws Exception {
    // A hall with a ceiling at 330 cm at the east of a wing whose gable goes above it
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Hall\",\"x\":1000,\"y\":0,\"width\":400,\"depth\":500,"
        + "\"thickness\":20,\"height\":330}");
    Wall westWall = null;
    for (Wall wall : this.home.getWalls()) {
      if (Math.abs(wall.getXStart() - wall.getXEnd()) < 1 && Math.abs(wall.getXStart() - 1000) < 15) {
        westWall = wall;
      }
    }
    assertNotNull(westWall);
    this.home.getRooms().get(0).setProperty("com.eteks.sweethome3d.ceilingHeight", "330");
    float wallX = westWall.getXStart();
    westWall.setProperty("com.eteks.sweethome3d.leftSideFinishBands", "[{\"to\":100,\"toAtEnd\":200,\"color\":\"FFFFFF\"}]");
    String wallId = HomeItemIds.getId(westWall);
    run("{\"action\":\"add_roof\",\"points\":[[0,0],[" + (wallX + 5) + ",0],[" + (wallX + 5) + ",500],[0,500]],"
        + "\"eave_height\":250,\"overhang\":30,\"gable_walls\":false,\"edges\":[{\"type\":\"hip\",\"pitch\":40},"
        + "{\"type\":\"gable\",\"overhang\":0},{\"type\":\"hip\",\"pitch\":40},{\"type\":\"gable\"}]}");
    int wallCount = this.home.getWalls().size();
    String roofId = HomeItemIds.getId(getRoof());
    String fit = "{\"action\":\"fit_walls_to_roof\",\"roof\":\"" + roofId + "\",\"ids\":[\"" + wallId + "\"]";
    String summary = run(fit + "}");
    assertTrue(summary, summary.contains("fit_walls_to_roof left [" + wallId + "] as it is"));
    assertTrue(summary, summary.contains("\"force\":true raises it where the roof is higher"));
    assertEquals(wallCount, this.home.getWalls().size());

    summary = run(fit + ",\"force\":true}");
    assertTrue(summary, summary.contains("only raised where the roof is above them"));
    assertFalse(summary, summary.contains("lowered"));
    float lowest = Float.MAX_VALUE;
    float highest = 0;
    int parts = 0;
    java.util.Set<String> objectIds = new java.util.HashSet<String>();
    for (Wall wall : this.home.getWalls()) {
      if (Math.abs(wall.getXStart() - wallX) < 0.01f && Math.abs(wall.getXEnd() - wallX) < 0.01f) {
        parts++;
        objectIds.add(wall.getId());
        float heightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : wall.getHeight();
        lowest = Math.min(lowest, Math.min(wall.getHeight(), heightAtEnd));
        highest = Math.max(highest, Math.max(wall.getHeight(), heightAtEnd));
        // Each part has its share of the band of finish that slopes along the wall
        String bands = wall.getProperty("com.eteks.sweethome3d.leftSideFinishBands");
        assertNotNull(bands);
        assertFalse(bands, bands.contains("\"to\":100,\"toAtEnd\":200"));
      }
    }
    assertEquals("The ends of the wall, its part under the south slope and the one under the north slope", 4, parts);
    assertEquals(4, objectIds.size());
    assertEquals("Nothing of the wall is lower than it was", 330, lowest, 0.01f);
    assertTrue("The wall goes up under the gable: " + highest, highest > 400);

    // Cut down to the roof when it is asked
    this.homeController.undo();
    assertEquals(wallCount, this.home.getWalls().size());
    summary = run(fit + ",\"force\":true,\"lower\":true}");
    assertTrue(summary, summary.contains("[" + wallId + "] was lowered"));
    assertTrue(westWall.getHeight() < 300);
  }

  /**
   * The windows of a dormer stand side by side with the space asked between them.
   */
  @Test
  public void testDormerWindowsSpacing() throws Exception {
    String summary = run("{\"action\":\"add_roof\",\"points\":[[0,0],[1000,0],[1000,600],[0,600]],\"eave_height\":250,\"pitch\":40,"
        + "\"dormers\":[{\"side\":\"south\",\"offset\":500,\"width\":300,\"height\":150,\"windows\":["
        + "{\"name\":\"Zz roof window\",\"width\":64,\"height\":100},{\"name\":\"Zz roof window\",\"width\":64,\"height\":100}]}]}");
    assertTrue(summary, summary.contains("with 2 dormer windows"));
    List<HomeDoorOrWindow> windows = new ArrayList<HomeDoorOrWindow>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece instanceof HomeDoorOrWindow) {
        windows.add((HomeDoorOrWindow)piece);
      }
    }
    assertEquals(2, windows.size());
    // Spread along the front: one in each half
    assertEquals(150, Math.abs(windows.get(0).getX() - windows.get(1).getX()), 0.5f);
    // Mulled: their frames touch
    summary = run("{\"action\":\"modify_dormer\",\"roof\":\"" + HomeItemIds.getId(getRoof()) + "\",\"index\":1,\"window_spacing\":0}");
    assertTrue(summary, summary.contains("Modified the dormer 1"));
    windows.clear();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece instanceof HomeDoorOrWindow) {
        windows.add((HomeDoorOrWindow)piece);
      }
    }
    assertEquals(2, windows.size());
    assertEquals(64, Math.abs(windows.get(0).getX() - windows.get(1).getX()), 0.5f);
    assertEquals(500, (windows.get(0).getX() + windows.get(1).getX()) / 2, 0.5f);
    assertEquals(64, windows.get(0).getWidth(), 0.5f);
    // 18 cm apart
    run("{\"action\":\"modify_dormer\",\"roof\":\"" + HomeItemIds.getId(getRoof()) + "\",\"index\":1,\"window_spacing\":18}");
    windows.clear();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece instanceof HomeDoorOrWindow) {
        windows.add((HomeDoorOrWindow)piece);
      }
    }
    assertEquals(82, Math.abs(windows.get(0).getX() - windows.get(1).getX()), 0.5f);
    // Windows that wouldn't fit in the front are spread as before
    summary = run("{\"action\":\"modify_dormer\",\"roof\":\"" + HomeItemIds.getId(getRoof()) + "\",\"index\":1,\"window_spacing\":200}");
    assertTrue(summary, summary.contains("\"window_spacing\" 200 of the dormer 1 was ignored"));
  }

  private HomePieceOfFurniture addPiece(String name, float x, float y, float width, float depth, float height, float elevation)
      throws Exception {
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    HomePieceOfFurniture piece = new HomePieceOfFurniture(
        new com.eteks.sweethome3d.model.CatalogPieceOfFurniture(name, dummy, dummy, width, depth, height, true, false));
    piece.setX(x);
    piece.setY(y);
    piece.setElevation(elevation);
    piece.setColor(0xFF3B3E44);
    this.home.addPieceOfFurniture(piece);
    HomeItemIds.ensureIds(this.home);
    return piece;
  }

  /**
   * The halves of a gable taken in a catalog and the panels of its ends become a roof as add_roof builds them.
   */
  @Test
  public void testRoofPiecesAreAdopted() throws Exception {
    addWall(0, 0, 400, 0, 250);
    addWall(400, 0, 400, 300, 250);
    addWall(400, 300, 0, 300, 250);
    addWall(0, 300, 0, 0, 250);
    // Two halves 225 cm wide, 15 cm beyond the outside of the walls, and the panels of both ends
    HomePieceOfFurniture west = addPiece("Roof - gable W", 87.5f, 150, 225, 320, 150, 240);
    HomePieceOfFurniture east = addPiece("Roof - gable E", 312.5f, 150, 225, 320, 150, 240);
    HomePieceOfFurniture north = addPiece("Gable infill N", 200, -7, 400, 6, 150, 240);
    HomePieceOfFurniture south = addPiece("Gable infill S", 200, 307, 400, 6, 150, 240);
    north.setColor(0xFFECECE8);
    for (HomePieceOfFurniture piece : new HomePieceOfFurniture [] {west, east}) {
      piece.setProperty(com.eteks.sweethome3d.viewcontroller.HomeItemTags.TAGS_PROPERTY, "roof");
    }
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains("info [roof_pieces] 2 roofs are pieces of furniture ("));
    assertTrue(check, check.contains("{\"action\":\"adopt_roof\",\"pieces\":[...]}"));

    String summary = run("{\"action\":\"adopt_roof\",\"pieces\":[\"" + HomeItemIds.getId(west) + "\",\"" + HomeItemIds.getId(east)
        + "\",\"" + HomeItemIds.getId(north) + "\",\"" + HomeItemIds.getId(south) + "\"]}");
    assertTrue(summary, summary.contains("a ridge along y, a pitch of 34 degrees, eaves 250 cm above the floor"));
    assertTrue(summary, summary.contains("the outline of the walls from (-10, -10) to (410, 310), overhangs of 15 cm at the eaves and 0 cm at the gables"));
    assertTrue(summary, summary.contains("Added the roof "));
    assertTrue(summary, summary.contains("2 eaves and 2 gables"));
    assertTrue(summary, summary.contains("were deleted: the roof replaces them"));
    HomePieceOfFurniture roof = getRoof();
    assertEquals("Roof - gable W", roof.getName());
    assertEquals(1, this.home.getFurniture().size());
    Map<?, ?> spec = (Map<?, ?>)com.eteks.sweethome3d.viewcontroller.JSONParser.parse(roof.getProperty("assistantRoofSpec"));
    assertEquals("#3B3E44", spec.get("color"));
    assertEquals("#ECECE8", spec.get("gable_color"));
    assertFalse(run("{\"action\":\"check_home\"}").contains("[roof_pieces]"));
    // One undo brings the pieces back
    this.homeController.undo();
    assertEquals(4, this.home.getFurniture().size());
    assertTrue(this.home.getFurniture().contains(west));

    // Along a wall of two stories, the roof stops at that wall
    Wall tallWall = addWall(410, -10, 410, 310, 550);
    summary = run("{\"action\":\"adopt_roof\",\"pieces\":[\"" + HomeItemIds.getId(west) + "\",\"" + HomeItemIds.getId(east)
        + "\"],\"pitch\":41,\"keep_pieces\":true}");
    assertTrue(summary, summary.contains("a pitch of 41 degrees"));
    assertTrue(summary, summary.contains("the edges [2] along taller walls, where the roof stops"));
    assertEquals(5, this.home.getFurniture().size());
    assertTrue(run("{\"action\":\"describe_item\",\"id\":\"" + HomeItemIds.getId(getRoof()) + "\"}").contains("2 clip"));
    assertEquals(Float.valueOf(550), tallWall.getHeight());
    // Pieces that aren't a roof, or that add_roof built
    assertTrue(run("{\"action\":\"adopt_roof\",\"pieces\":[\"" + HomeItemIds.getId(north) + "\"]}").contains("none of these pieces is a part of a roof"));
    assertTrue(run("{\"action\":\"adopt_roof\",\"pieces\":[\"" + HomeItemIds.getId(getRoof()) + "\"]}").contains("is a roof built by add_roof already"));
    assertTrue(run("{\"action\":\"adopt_roof\"}").contains("give the pieces that make the roof"));
  }
}

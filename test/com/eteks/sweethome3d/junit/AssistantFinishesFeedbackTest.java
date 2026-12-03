/*
 * AssistantFinishesFeedbackTest.java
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
 * Tests what the finishes of an upstairs asked for (#316): the eave height of one edge of a roof that
 * stays, a ceiling that follows the roof and isn't taken for one that passes it, the color of the posts
 * of a railing, a towel ring, and a texture with a tint.
 */
public class AssistantFinishesFeedbackTest {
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
   * The eave height of one edge survives what changes the roof and a save, and is told when it goes (#316, 1).
   */
  @Test
  public void testEdgeEaveHeightStays() throws Exception {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bed\",\"x\":0,\"y\":0,\"width\":600,\"depth\":400,\"thickness\":10,\"height\":300},"
        + "{\"action\":\"add_roof\",\"points\":[[-5,-5],[605,-5],[605,405],[-5,405]],\"eave_height\":300,\"pitch\":26,\"overhang\":30,\"type\":\"hip\"}");
    String id = HomeItemIds.getId(getRoof());
    String [] steps = {
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edge\":{\"index\":1,\"eave_height\":180}}",
        "{\"action\":\"fit_walls_to_roof\"}",
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"rebuild\":true}",
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"color\":\"#804020\"}",
        "{\"action\":\"set_gutters\",\"roof\":\"" + id + "\",\"gutters\":true}",
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edges\":[{\"index\":2,\"gutter\":false}]}",
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"thickness\":20}",
        "{\"action\":\"add_dormer\",\"roof\":\"" + id + "\",\"edge\":3,\"offset\":300,\"width\":120}",
        // The type of every edge again: the edge keeps its own eave and its gutter
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"type\":\"hip\"}",
        "{\"action\":\"check_home\"}"};
    for (String step : steps) {
      String summary = run(step);
      String spec = getRoof().getProperty("assistantRoofSpec");
      assertTrue(step + "\n" + spec, spec.contains("\"eave_height\":180"));
      assertTrue(step + "\n" + summary, !summary.contains("no eave height of its own any more"));
    }
    assertTrue(getRoof().getProperty("assistantRoofSpec"), getRoof().getProperty("assistantRoofSpec").contains("\"gutter\":false"));
    String described = run("{\"action\":\"describe_item\",\"id\":\"" + id + "\"}");
    assertTrue(described, described.contains("eave at 180 cm"));
    // Saved and read again
    File file = File.createTempFile("roof", ".sh3d");
    try {
      new com.eteks.sweethome3d.io.HomeFileRecorder().writeHome(this.home, file.getAbsolutePath());
      Home readHome = new com.eteks.sweethome3d.io.HomeFileRecorder().readHome(file.getAbsolutePath());
      boolean found = false;
      for (HomePieceOfFurniture piece : readHome.getFurniture()) {
        String spec = piece.getProperty("assistantRoofSpec");
        found |= spec != null && spec.contains("\"eave_height\":180");
      }
      assertTrue(found);
    } finally {
      file.delete();
    }
    // Every edge given again without it: the answer tells what went
    String summary = run("{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edges\":[{\"type\":\"hip\"},{\"type\":\"hip\"},"
        + "{\"type\":\"hip\"},{\"type\":\"hip\"}]}");
    assertTrue(summary, summary.contains("the edge 1 (it was at 180 cm) has no eave height of its own any more"));
    assertTrue(summary, summary.contains("\"edge\":{\"index\":N,\"eave_height\":H}"));
  }

  /**
   * An eave comes down along a part of an edge only, with the walls under it (#309, 3).
   */
  @Test
  public void testEaveSpans() throws Exception {
    String added = run("{\"action\":\"add_rectangular_room\",\"name\":\"Bed\",\"x\":0,\"y\":0,\"width\":1000,\"depth\":400,\"thickness\":10,\"height\":300},"
        + "{\"action\":\"add_roof\",\"points\":[[-5,-5],[1005,-5],[1005,405],[-5,405]],\"eave_height\":300,\"pitch\":30,\"overhang\":30,\"type\":\"gable\"}");
    String id = HomeItemIds.getId(getRoof());
    double top = getTop(added);
    String summary = run("{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edge\":{\"index\":1,\"eave_spans\":[[0,400,150]]}}");
    assertTrue(summary, summary.contains("the edge 1 at 150 from 0 to 400 cm"));
    // The top of the roof stays where the eave stays up
    assertEquals(top, getTop(summary), 0.5);
    summary = run("{\"action\":\"fit_walls_to_roof\"}");
    // The wall under the edge is cut where the eave changes height
    boolean low = false;
    boolean high = false;
    for (Wall wall : this.home.getWalls()) {
      if (Math.abs(wall.getYStart()) < 20 && Math.abs(wall.getYEnd()) < 20) {
        float height = Math.max(wall.getHeight(), wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : wall.getHeight());
        float middle = (wall.getXStart() + wall.getXEnd()) / 2;
        if (middle < 395) {
          assertEquals(summary, 150, height, 8);
          low = true;
        } else {
          assertEquals(summary, 300, height, 8);
          high = true;
        }
      }
    }
    assertTrue(summary, low && high);
    String [] steps = {
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"rebuild\":true}",
        "{\"action\":\"set_gutters\",\"roof\":\"" + id + "\",\"gutters\":true}",
        "{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"type\":\"gable\"}",
        "{\"action\":\"check_home\"}"};
    for (String step : steps) {
      summary = run(step);
      String spec = getRoof().getProperty("assistantRoofSpec");
      assertTrue(step + "\n" + spec, spec.contains("\"eave_spans\":[[0,400,150]]"));
    }
    String described = run("{\"action\":\"describe_item\",\"id\":\"" + id + "\"}");
    assertTrue(described, described.contains("eave at 150 cm from 0 to 400 cm"));
    // The eaves raised by 20 cm take the span along
    run("{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"eave_height\":320}");
    assertTrue(getRoof().getProperty("assistantRoofSpec"), getRoof().getProperty("assistantRoofSpec").contains("[0,400,170"));
    // A span on a gable is refused with its reason, and false removes the spans
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edge\":{\"index\":2,\"eave_spans\":[[0,200,150]]}}");
    assertTrue(summary, summary.contains("the eave_spans of the edge 2 were ignored"));
    summary = run("{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edge\":{\"index\":1,\"eave_spans\":false}}");
    assertFalse(getRoof().getProperty("assistantRoofSpec"), getRoof().getProperty("assistantRoofSpec").contains("[0,400,"));
  }

  /**
   * A room whose ceiling follows the roof isn't told to pass the roof, by check_home nor by headroom (#316, 2).
   */
  @Test
  public void testCeilingThatFollowsTheRoof() throws Exception {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bed\",\"x\":0,\"y\":0,\"width\":600,\"depth\":400,\"thickness\":10,\"height\":300},"
        + "{\"action\":\"add_roof\",\"points\":[[-5,-5],[605,-5],[605,405],[-5,405]],\"eave_height\":300,\"pitch\":26,\"overhang\":30,\"type\":\"hip\"}");
    String id = HomeItemIds.getId(getRoof());
    run("{\"action\":\"modify_roof\",\"roof\":\"" + id + "\",\"edge\":{\"index\":1,\"eave_height\":170}},"
        + "{\"action\":\"fit_walls_to_roof\"}");
    // A flat ceiling at 240 cm passes the low slope
    String summary = run("{\"action\":\"modify_room\",\"id\":\"R1\",\"ceiling_height\":240},{\"action\":\"check_home\"}");
    assertTrue(summary, summary.contains("[ceiling_above_roof]"));
    // Lined by the roof, with a flat part at the same height, it doesn't
    summary = run("{\"action\":\"modify_room\",\"id\":\"R1\",\"ceiling\":\"follow_roof\",\"ceiling_height\":240}");
    assertTrue(summary, this.home.getRooms().get(0).getProperty("assistantRoomCeiling").startsWith("follow_roof"));
    summary = run("{\"action\":\"check_home\"}");
    assertTrue(summary, !summary.contains("ceiling_above_roof"));
    summary = run("{\"action\":\"headroom\"}");
    assertTrue(summary, !summary.contains("comes through that ceiling"));
    assertTrue(summary, !summary.contains("ABOVE"));
    assertTrue(summary, summary.contains("its ceiling follows the roof, flat at 240 cm where the slopes are higher"));
    // A closet beside it, lined by the roof too: no flat ceiling is proposed between the two
    run("{\"action\":\"add_room\",\"name\":\"Closet\",\"points\":[[610,0],[760,0],[760,400],[610,400]]},"
        + "{\"action\":\"modify_room\",\"id\":\"R2\",\"ceiling\":\"follow_roof\",\"ceiling_height\":240}");
    summary = run("{\"action\":\"check_home\"}");
    assertTrue(summary, !summary.contains("ceiling_gap"));
    assertTrue(summary, !summary.contains("ceiling_above_roof"));
  }

  /**
   * The posts of a railing take their own color (#316, 3).
   */
  @Test
  public void testRailingPostColor() throws Exception {
    String summary = run("{\"action\":\"add_railing\",\"points\":[[100,200],[500,200]],\"style\":\"square\",\"color\":\"#F4F2EC\","
        + "\"rail_color\":\"#4A2C1C\",\"post_color\":\"#FFFFFF\"}");
    assertTrue(summary, !summary.contains("doesn't know"));
    HomePieceOfFurniture railing = this.home.getFurniture().get(0);
    assertTrue(railing.getProperty("com.eteks.sweethome3d.railing"), railing.getProperty("com.eteks.sweethome3d.railing").contains("\"post_color\":\"#FFFFFF\""));
    summary = run("{\"action\":\"modify_railing\",\"id\":\"" + HomeItemIds.getId(railing) + "\",\"post_color\":\"#101010\"}");
    assertTrue(summary, summary.contains("Modified the railing"));
    assertTrue(summary, !summary.contains("doesn't know"));
    assertTrue(railing.getProperty("com.eteks.sweethome3d.railing").contains("\"post_color\":\"#101010\""));
    summary = run("{\"action\":\"modify_railing\",\"id\":\"" + HomeItemIds.getId(railing) + "\",\"post_color\":\"dark\"}");
    assertTrue(summary, summary.contains("isn't a color"));
  }

  /**
   * A ring is a part of create_furniture, by its radius too, and a towel ring hangs on a wall (#316, 4).
   */
  @Test
  public void testTorusAndBathAccessories() throws Exception {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bath\",\"x\":0,\"y\":0,\"width\":300,\"depth\":250,\"thickness\":10,\"height\":250}");
    String summary = run("{\"action\":\"create_furniture\",\"name\":\"Ring\",\"x\":100,\"y\":100,\"elevation\":100,"
        + "\"parts\":[{\"shape\":\"torus\",\"radius\":8,\"tube\":1,\"axis\":\"y\"}]}");
    assertTrue(summary, !summary.contains("ignored"));
    HomePieceOfFurniture ring = this.home.getFurniture().get(0);
    assertEquals(summary, 17, ring.getWidth(), 0.2);
    assertEquals(summary, 17, ring.getHeight(), 0.2);
    assertEquals(summary, 1, ring.getDepth(), 0.2);

    summary = run("{\"action\":\"add_bath_accessory\",\"type\":\"towel_ring\",\"x\":150,\"y\":6,\"towel\":\"#7FA6C9\"}");
    assertTrue(summary, summary.contains("Added the towel ring"));
    assertTrue(summary, summary.contains("a ring of 15 cm with a hand towel"));
    HomePieceOfFurniture towelRing = this.home.getFurniture().get(1);
    // Against the wall along y = -5, whose inner face is at y = 0, its plate 122 cm above the floor
    assertEquals(summary, 150, towelRing.getX(), 0.5);
    assertEquals(summary, towelRing.getDepth() / 2, towelRing.getY(), 0.2);
    assertEquals(summary, 122, towelRing.getElevation() + 48, 0.2);
    assertEquals(summary, 48 + 2.75, towelRing.getHeight(), 0.2);
    summary = run("{\"action\":\"add_bath_accessory\",\"type\":\"towel_bar\",\"wall\":\"W1\",\"offset\":230,\"length\":46,\"color\":\"#B08D57\"},"
        + "{\"action\":\"add_bath_accessory\",\"type\":\"robe_hook\",\"wall\":\"W1\",\"offset\":40}");
    assertEquals(summary, 4, this.home.getFurniture().size());
    assertEquals(summary, 46, this.home.getFurniture().get(2).getWidth(), 0.5);
    assertEquals(summary, 168, this.home.getFurniture().get(3).getElevation() + 2.75, 0.2);
    summary = run("{\"action\":\"add_bath_accessory\",\"type\":\"towel_ring\",\"x\":150,\"y\":120}");
    assertTrue(summary, summary.contains("hangs on a wall"));
    assertEquals(summary, 4, this.home.getFurniture().size());
  }

  /**
   * set_texture takes a tint and a brightness (#316, 5).
   */
  @Test
  public void testTextureTint() throws Exception {
    this.executor.setModelInspector(new com.eteks.sweethome3d.swing.AssistantModelInspector());
    // A texture of 4 x 4 light gray pixels
    java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(4, 4, java.awt.image.BufferedImage.TYPE_INT_RGB);
    for (int x = 0; x < 4; x++) {
      for (int y = 0; y < 4; y++) {
        image.setRGB(x, y, 0xC8C8C8);
      }
    }
    File file = File.createTempFile("tiles", ".png");
    file.deleteOnExit();
    javax.imageio.ImageIO.write(image, "png", file);
    this.preferences.getTexturesCatalog().add(new com.eteks.sweethome3d.model.TexturesCategory("Zz test"),
        new com.eteks.sweethome3d.model.CatalogTexture("Zz gray tiles", new com.eteks.sweethome3d.tools.URLContent(file.toURI().toURL()), 30, 30));
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bath\",\"x\":0,\"y\":0,\"width\":300,\"depth\":250,\"thickness\":10,\"height\":250}");
    String summary = run("{\"action\":\"set_texture\",\"id\":\"R1\",\"texture\":\"Zz gray tiles\",\"tint\":\"#804020\",\"brightness\":0.5}");
    assertTrue(summary, summary.contains("Added the texture \"Zz gray tiles (tint #804020, brightness 0.5)\""));
    assertTrue(summary, summary.contains("import_texture"));
    com.eteks.sweethome3d.model.HomeTexture texture = this.home.getRooms().get(0).getFloorTexture();
    assertNotNull(summary, texture);
    assertEquals("Zz gray tiles (tint #804020, brightness 0.5)", texture.getName());
    assertEquals(30, texture.getWidth(), 0.01);
    java.io.InputStream in = texture.getImage().openStream();
    try {
      java.awt.image.BufferedImage tinted = javax.imageio.ImageIO.read(in);
      // 200 x 128 / 255 x 0.5 = 50, 200 x 64 / 255 x 0.5 = 25, 200 x 32 / 255 x 0.5 = 13
      assertEquals(0x32190D, tinted.getRGB(1, 1) & 0xFFFFFF);
    } finally {
      in.close();
    }
    // The same one is used again, and a tint that isn't a color is refused
    summary = run("{\"action\":\"set_texture\",\"id\":\"R1\",\"texture\":\"Zz gray tiles\",\"tint\":\"#804020\",\"brightness\":0.5,\"part\":\"ceiling\"}");
    assertTrue(summary, !summary.contains("Added the texture"));
    assertNotNull(this.home.getRooms().get(0).getCeilingTexture());
    summary = run("{\"action\":\"set_texture\",\"id\":\"R1\",\"texture\":\"Zz gray tiles\",\"tint\":\"brown\"}");
    assertTrue(summary, summary.contains("\"tint\" is a color"));
  }
}

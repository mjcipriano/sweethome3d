/*
 * AssistantFenceCommandsTest.java 23 nov. 2026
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the styles of fences, their gates and the commands that change, join, cut and count them.
 */
public class AssistantFenceCommandsTest {
  private static final String [] STYLES = {"chain_link", "welded_wire", "hog_panel", "field_fence", "deer_fence",
      "garden_wire_tpost", "poultry_netting", "electric", "barbed_wire", "high_tensile", "cable_rail", "security_mesh",
      "picket", "privacy_solid", "board_on_board", "shadowbox", "horizontal_slat", "louvered", "basketweave", "lattice_top",
      "lattice_panel", "split_rail", "post_and_rail", "post_and_board", "crossbuck", "zigzag_rail", "wattle", "bamboo",
      "reed", "log_palisade", "snow_fence", "ornamental_steel", "aluminum_ornamental", "pool_code", "corrugated_metal",
      "steel_panel", "perforated_metal", "gabion", "vinyl_privacy", "vinyl_picket", "vinyl_rail", "vinyl_semi_privacy",
      "composite_privacy", "composite_slat", "glass_panel", "brick_wall", "stone_wall", "stucco_wall", "cmu_wall",
      "concrete_panel", "pier_and_panel", "retaining_wall", "espalier", "living_willow", "temporary_construction",
      "silt_fence", "orange_safety_mesh", "dog_run_panel", "pipe_fence", "guardrail", "ha_ha", "bollards"};
  private static final String [] ALIASES = {"stockade", "wrought_iron", "cattle_panel", "woven_wire", "hexagonal",
      "358_anti_climb", "ranch_rail", "x_rail", "worm_fence", "woven_branch", "brush", "heather_screen", "laser_cut",
      "dry_stack", "split_face_block", "precast", "paddock_vinyl_rail", "panel", "rail", "wire"};
  private static final String [] GATES = {"single_swing", "double_swing", "sliding", "rolling", "cantilever", "bifold",
      "vertical_lift", "arm_barrier", "pedestrian_turnstile", "arched_top", "drive_arch", "arbor_gate",
      "walk_through_kissing_gate", "cattle_guard"};

  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private UserPreferences          preferences;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    this.preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, this.preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, this.preferences, this.homeController);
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
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private HomePieceOfFurniture getPiece(String name) {
    HomePieceOfFurniture found = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (name.equals(piece.getName())) {
        found = piece;
      }
    }
    return found;
  }

  private List<HomePieceOfFurniture> getFences() {
    List<HomePieceOfFurniture> fences = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty("assistantFence") != null) {
        fences.add(piece);
      }
    }
    return fences;
  }

  @Test
  public void testEveryStyleBuilds() {
    // On a slope, with a corner
    run("{\"action\":\"set_terrain\",\"points\":[[-1000,-1000,-100],[3000,-1000,300],[3000,2000,300],[-1000,2000,-100]]}");
    for (String style : STYLES) {
      String summary = run("{\"action\":\"add_fence\",\"name\":\"" + style + "\",\"style\":\"" + style
          + "\",\"points\":[[0,0],[900,0],[900,500]]}");
      HomePieceOfFurniture fence = getPiece(style);
      assertNotNull(style + ": " + summary, fence);
      assertTrue(style + ": " + summary, summary.contains("(" + style + ", ")
          && (summary.contains("14 m long") || style.equals("zigzag_rail")));
      assertFalse(style + ": " + summary, summary.contains("Warning"));
      assertTrue(style + ": " + fence.getWidth() + " x " + fence.getDepth(), fence.getWidth() > 880 && fence.getDepth() > 480);
      assertEquals("site", fence.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY));
    }
    assertEquals(STYLES.length, getFences().size());
    for (String alias : ALIASES) {
      String summary = run("{\"action\":\"add_fence\",\"name\":\"alias\",\"style\":\"" + alias + "\",\"points\":[[0,800],[600,800]]}");
      assertTrue(alias + ": " + summary, summary.contains("Added the fence"));
    }
    // A hedge is planted by add_hedge
    String summary = run("{\"action\":\"add_fence\",\"style\":\"hedge\",\"points\":[[0,1200],[600,1200]]}");
    assertTrue(summary, summary.contains("Added the hedge"));
    // The list of styles names them all
    summary = run("{\"action\":\"list_fence_styles\"}");
    for (String style : STYLES) {
      assertTrue(style, summary.contains(style + " ("));
    }
  }

  @Test
  public void testOptionsAndUnknownKeys() {
    String summary = run("{\"action\":\"add_fence\",\"style\":\"picket\",\"points\":[[0,0],[720,0]],\"height\":100,"
        + "\"top\":\"gothic\",\"scallop\":\"concave\",\"gap\":4,\"picket_width\":8,"
        + "\"post\":{\"spacing\":180,\"size\":10,\"shape\":\"round\",\"cap\":\"ball\",\"set_in\":\"concrete\",\"embed_depth\":60},"
        + "\"rails\":{\"count\":3},\"color\":\"#FFFFFF\",\"post_color\":\"#333333\",\"rail_color\":\"#888888\",\"side\":\"right\","
        + "\"kickboard\":15,\"owner\":\"1230 Fernwood\",\"ownership_side\":\"north\",\"tags\":[\"front\"]}");
    assertTrue(summary, summary.contains("5 posts") && summary.contains("4 spans") && summary.contains("Owner: 1230 Fernwood"));
    assertFalse(summary, summary.contains("Warning"));
    HomePieceOfFurniture fence = getFences().get(0);
    assertTrue(fence.getProperty("tags"), fence.getProperty("tags").contains("front") && fence.getProperty("tags").contains("fence"));
    // A key that the style doesn't read is told
    summary = run("{\"action\":\"add_fence\",\"style\":\"chain_link\",\"points\":[[0,300],[720,300]],\"scallop\":\"concave\",\"colour\":\"#FF0000\"}");
    assertTrue(summary, summary.contains("Warning") && summary.contains("scallop") && summary.contains("colour"));
    summary = run("{\"action\":\"add_fence\",\"style\":\"chain_link\",\"points\":[[0,400],[720,400]],\"finish\":\"black_vinyl\","
        + "\"privacy_slats\":\"vertical\",\"barbed_top\":3,\"bottom_rail\":true}");
    assertFalse(summary, summary.contains("Warning"));
    // A height at each point, stepped panels and a flat top
    run("{\"action\":\"set_terrain\",\"points\":[[-1000,-1000,-100],[3000,-1000,300],[3000,2000,300],[-1000,2000,-100]]}");
    summary = run("{\"action\":\"add_fence\",\"name\":\"Profile\",\"style\":\"privacy\",\"points\":[[0,600],[600,600],[1200,600]],"
        + "\"height_profile\":[120,180,120],\"follow_ground\":\"step\",\"max_step\":10,\"fill_gaps\":\"kickboard\"}");
    assertTrue(summary, summary.contains("steps down by") && summary.contains("max_step"));
    summary = run("{\"action\":\"add_fence\",\"name\":\"Flat\",\"style\":\"privacy\",\"points\":[[0,700],[1000,700]],\"height\":180,"
        + "\"follow_ground\":\"level\"}");
    HomePieceOfFurniture flat = getPiece("Flat");
    // Its top is level: 180 cm above the ground of its high end, at 100 cm
    assertEquals(100 + 180 + 6 + 2, flat.getElevation() + flat.getHeight(), 1.5f);
    summary = run("{\"action\":\"add_fence\",\"points\":[[0,0],[300,0]],\"follow_ground\":\"float\"}");
    assertTrue(summary, summary.contains("rake, step or level"));
  }

  @Test
  public void testGates() {
    String summary = run("{\"action\":\"add_fence\",\"name\":\"Yard\",\"style\":\"picket\",\"points\":[[0,0],[2000,0]]}");
    HomePieceOfFurniture fence = getPiece("Yard");
    String id = HomeItemIds.getId(fence);
    int at = 150;
    for (String type : GATES) {
      summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":" + at + ",\"width\":120,\"type\":\"" + type + "\"}");
      assertTrue(type + ": " + summary, summary.contains("Added a gate") && summary.contains(type + " 120 cm wide at " + at));
      at += 130;
    }
    assertEquals(1, getFences().size());
    assertTrue(summary, summary.contains("14 ") && summary.contains("swings in"));
    // The gates are counted along the fence
    summary = run("{\"action\":\"schedule\",\"type\":\"gates\"}");
    assertTrue(summary, summary.contains("gate 14: cattle_guard") && summary.contains("gate 1: single_swing")
        && summary.contains("needs 120 cm free to open"));
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"type\":\"double_swing\",\"swing\":\"out\","
        + "\"open_angle\":60,\"latch\":\"lockable\",\"operator\":\"swing_arm\",\"self_closing\":true}");
    assertTrue(summary, summary.contains("1 double_swing 120 cm wide at 150 cm, swings out")
        && summary.contains("swing_arm operator") && summary.contains("lockable latch") && summary.contains("self-closing"));
    summary = run("{\"action\":\"remove_gate\",\"fence\":\"" + id + "\",\"gate\":14}");
    assertTrue(summary, summary.contains("Removed a gate") && !summary.contains("cattle_guard"));
    // A gate near a point, and two gates at the same place
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"near\":[1950,40],\"width\":90}");
    assertTrue(summary, summary.contains("single_swing 90 cm wide at 1950 cm"));
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":1940,\"width\":90}");
    assertTrue(summary, summary.contains("two gates overlap"));
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":1800,\"width\":90,\"type\":\"portcullis\"}");
    assertTrue(summary, summary.contains("unknown gate \"type\""));
    // Undo gives back the fence without its last gate
    float width = fence.getWidth();
    this.homeController.undo();
    assertTrue(run("{\"action\":\"schedule\",\"type\":\"gates\"}"), !run("{\"action\":\"schedule\",\"type\":\"gates\"}").contains("at 1950 cm"));
    assertEquals(width, fence.getWidth(), 12);

    // A pool fence tells what a pool needs
    summary = run("{\"action\":\"add_fence\",\"name\":\"Pool\",\"style\":\"pool_code\",\"points\":[[0,500],[1000,500]],\"height\":110,"
        + "\"openings\":[{\"at\":500,\"width\":100}]}");
    assertTrue(summary, summary.contains("122 cm at least") && summary.contains("doesn't close by itself")
        && summary.contains("opens to the pool") && summary.contains("magna_latch_pool"));
    summary = run("{\"action\":\"add_fence\",\"name\":\"Pool 2\",\"style\":\"pool_code\",\"points\":[[0,600],[1000,600]],"
        + "\"openings\":[{\"at\":500,\"width\":100,\"swing\":\"out\",\"self_closing\":true,\"latch\":\"magna_latch_pool\"}]}");
    assertFalse(summary, summary.contains("Pool code"));
  }

  @Test
  public void testPlacement() {
    run("{\"action\":\"add_rectangular_room\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400}");
    String summary = run("{\"action\":\"add_property_line\",\"points\":[[-1000,-1000],[2000,-1000],[2000,1500],[-1000,1500]]}");
    // Along the lot line, 50 cm inside, with the driveway left open
    summary = run("{\"action\":\"add_fence\",\"name\":\"Lot\",\"style\":\"chain_link\",\"along\":\"lot_line\",\"offset\":50,"
        + "\"skip\":[[1000,1400]]}");
    HomePieceOfFurniture lot = getPiece("Lot");
    assertNotNull(summary, lot);
    // 2900 x 2400 cm around, less the 4 m of the driveway
    assertTrue(summary, summary.contains("closed") && summary.contains("106 m of line (102 m of fence, 4 m of gate)") && summary.contains("gap 400 cm wide at 1200 cm"));
    assertEquals(500, lot.getX(), 3);
    assertEquals(250, lot.getY(), 3);
    assertEquals(2900, lot.getWidth(), 10);
    // A part of it
    summary = run("{\"action\":\"add_fence\",\"name\":\"Side\",\"along\":\"lot_line\",\"from\":[2000,-500],\"to\":[2000,1000]}");
    assertTrue(summary, summary.contains("15 m long"));
    // Between the end of a wall and a point of the lot line
    HomePieceOfFurniture side = getPiece("Side");
    summary = run("{\"action\":\"add_fence\",\"name\":\"Link\",\"between\":[\"W1:start\",\"" + HomeItemIds.getId(side) + ":start\"]}");
    assertTrue(summary, summary.contains("Added the fence"));
    summary = run("{\"action\":\"add_fence\",\"between\":[\"W99:start\",[0,0]]}");
    assertTrue(summary, summary.contains("no item W99"));
    summary = run("{\"action\":\"add_fence\",\"style\":\"picket\"}");
    assertTrue(summary, summary.contains("give \"points\""));
  }

  @Test
  public void testChangeJoinSplitTrimOffsetExtend() {
    run("{\"action\":\"add_fence\",\"name\":\"A\",\"style\":\"picket\",\"points\":[[0,0],[600,0]],\"openings\":[{\"at\":300,\"width\":100}]}");
    run("{\"action\":\"add_fence\",\"name\":\"B\",\"style\":\"privacy\",\"points\":[[610,0],[610,600]]}");
    HomePieceOfFurniture fenceA = getPiece("A");
    String idA = HomeItemIds.getId(fenceA);
    String idB = HomeItemIds.getId(getPiece("B"));
    // A new style and a new height, the gate kept
    String summary = run("{\"action\":\"modify_fence\",\"id\":\"" + idA + "\",\"style\":\"shadowbox\",\"height\":180}");
    assertTrue(summary, summary.contains("(shadowbox, 180 cm high)") && summary.contains("single_swing 100 cm wide at 300 cm"));
    assertEquals(180 + 10 + 6 + 2, fenceA.getHeight(), 1);
    this.homeController.undo();
    assertEquals(120 + 10 + 6 + 2, fenceA.getHeight(), 1);
    summary = run("{\"action\":\"describe_item\",\"id\":\"" + idA + "\"}");
    assertTrue(summary, summary.contains("picket") && summary.contains("Points: [[0"));

    // Joined at their ends
    summary = run("{\"action\":\"join_fences\",\"ids\":[\"" + idA + "\",\"" + idB + "\"]}");
    assertTrue(summary, summary.contains("Joined 2 fences") && summary.contains("12 m of line (11 m of fence, 1 m of gate)"));
    assertEquals(1, getFences().size());
    assertNull(getPiece("B"));
    // Cut in two, each part with what it had
    summary = run("{\"action\":\"split_fence\",\"id\":\"" + idA + "\",\"at\":800}");
    assertTrue(summary, summary.contains("Cut the fence at 800 cm") && summary.contains("7 m of fence") && summary.contains("4 m long"));
    assertEquals(2, getFences().size());
    // Extended straight, then to a point
    summary = run("{\"action\":\"extend_fence\",\"id\":\"" + idA + "\",\"by\":200}");
    assertTrue(summary, summary.contains("Extended by 2 m"));
    summary = run("{\"action\":\"extend_fence\",\"id\":\"" + idA + "\",\"to\":[1200,400]}");
    assertTrue(summary, summary.contains("Extended by"));
    summary = run("{\"action\":\"extend_fence\",\"id\":\"" + idA + "\",\"to\":\"terrain_edge\"}");
    assertTrue(summary, summary.contains("the home has none"));

    // Moved sideways, and copied
    run("{\"action\":\"add_fence\",\"name\":\"C\",\"points\":[[0,2000],[1000,2000]]}");
    HomePieceOfFurniture fenceC = getPiece("C");
    String idC = HomeItemIds.getId(fenceC);
    float y = fenceC.getY();
    summary = run("{\"action\":\"offset_fence\",\"id\":\"" + idC + "\",\"distance\":100}");
    assertEquals(100, Math.abs(fenceC.getY() - y), 2);
    int count = getFences().size();
    run("{\"action\":\"offset_fence\",\"id\":\"" + idC + "\",\"distance\":50,\"copy\":true}");
    assertEquals(count + 1, getFences().size());
    // Trimmed to a polygon: the part inside is kept
    summary = run("{\"action\":\"trim_fence\",\"id\":\"" + idC + "\",\"polygon\":[[200,1500],[700,1500],[700,2500],[200,2500]]}");
    assertTrue(summary, summary.contains("Trimmed the fence") && summary.contains("5 m long"));
    summary = run("{\"action\":\"trim_fence\",\"id\":\"" + idC + "\",\"polygon\":[[200,1500],[700,1500],[700,2500],[200,2500]],\"keep\":\"outside\"}");
    assertTrue(summary, summary.contains("nothing of the fence is outside"));
    summary = run("{\"action\":\"modify_fence\",\"id\":\"W1\",\"height\":100}");
    assertTrue(summary, summary.contains("Couldn't run modify_fence"));
  }

  @Test
  public void testChecks() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"House\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400}");
    run("{\"action\":\"add_property_line\",\"points\":[[-1000,-1000],[2000,-1000],[2000,1500],[-1000,1500]]}");
    run("{\"action\":\"add_slab\",\"name\":\"Driveway\",\"points\":[[800,400],[1100,400],[1100,1500],[800,1500]],\"thickness\":10}");
    String report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("fence"));
    // Through the house, over the driveway and beyond the lot
    run("{\"action\":\"add_fence\",\"name\":\"Wrong\",\"points\":[[-500,200],[2300,200]]}");
    run("{\"action\":\"add_fence\",\"name\":\"Front\",\"points\":[[600,900],[1500,900]]}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("\"Wrong\" crosses the wall") && report.contains("\"Wrong\" stands up to 300 cm beyond the property line")
        && report.contains("\"Front\" crosses the driveway"));
    // A gate over the driveway settles it
    HomePieceOfFurniture front = getPiece("Front");
    String id = HomeItemIds.getId(front);
    run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":350,\"width\":320,\"type\":\"double_swing\"}");
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("\"Front\" crosses the driveway"));
    assertFalse(report, report.contains("The gate 1"));
    // Something where the gate swings
    run("{\"action\":\"create_furniture\",\"name\":\"Planter\",\"x\":870,\"y\":820,\"parts\":[{\"shape\":\"box\",\"width\":60,\"depth\":60,\"height\":50}]}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("The gate 1 of the fence " + id) && report.contains("\"Planter\" when it swings in"));
    run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"swing\":\"out\"}");
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("The gate 1"));
    // The ground raised after the fence was built, the fences left as they are
    run("{\"action\":\"set_terrain\",\"points\":[[-3000,-3000,50],[3000,-3000,50],[3000,3000,50],[-3000,3000,50]],\"reseat\":false}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("The ground changed under the fence " + id) && report.contains("50 cm under it"));
    run("{\"action\":\"modify_fence\",\"id\":\"" + id + "\",\"rebuild\":true}");
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("The ground changed under the fence " + id));
    // A pool fence too low
    run("{\"action\":\"add_fence\",\"name\":\"Pool\",\"style\":\"pool_code\",\"points\":[[1200,-500],[1800,-500]],\"height\":100}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("The pool fence") && report.contains("122 cm at least"));
  }

  /**
   * The answers of the commands: lengths with gates, warnings on their own line, gates that can't slide or are far away.
   */
  @Test
  public void testAnswersAndGatePlaces() {
    // "spacing" is the spacing of the posts, and a warning follows the result
    String summary = run("{\"action\":\"add_fence\",\"name\":\"Posts\",\"style\":\"bollards\",\"points\":[[0,-500],[600,-500]],\"spacing\":150}");
    assertTrue(summary, summary.contains("5 posts") && !summary.contains("ignored"));
    summary = run("{\"action\":\"add_fence\",\"name\":\"Posts 2\",\"style\":\"bollards\",\"points\":[[0,-800],[600,-800]],\"wrong_key\":1}");
    assertTrue(summary, summary.contains("Added the fence F") && summary.contains("Warning: add_fence ignored the key [wrong_key]"));
    assertTrue(summary, summary.indexOf("Added the fence F") < summary.indexOf("Warning: add_fence"));
    assertFalse(summary, summary.contains("Added the fence Warning"));

    // The line of a fence and what its gates take of it
    summary = run("{\"action\":\"add_fence\",\"name\":\"Line\",\"points\":[[0,0],[600,0]],\"openings\":["
        + "{\"at\":150,\"width\":300,\"type\":\"double_swing\"},{\"at\":450,\"width\":100}]}");
    assertTrue(summary, summary.contains("6 m of line (2 m of fence, 4 m of gates)"));
    String report = run("{\"action\":\"fence_report\"}");
    assertTrue(report, report.contains("\"Line\": picket, 120 cm high, 6 m of line (19.69 ft): 2 m of fence, 4 m of gates"));
    assertTrue(report, report.contains("Total: 18 m of line (59.06 ft): 14 m of fence and 4 m of gates"));
    summary = run("{\"action\":\"add_fence\",\"name\":\"Plain\",\"points\":[[0,300],[600,300]]}");
    assertTrue(summary, summary.contains("6 m long"));

    // A gate that slides needs a run of fence
    String id = HomeItemIds.getId(getPiece("Plain"));
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":300,\"width\":360,\"type\":\"cantilever\"}");
    assertTrue(summary, summary.contains("Couldn't run add_gate") && summary.contains("needs 504 cm of fence")
        && summary.contains("120 cm are there"));
    assertNull(getPiece("Plain").getProperty("assistantFence").contains("cantilever") ? "gate kept" : null);
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":500,\"width\":150,\"type\":\"sliding\"}");
    assertTrue(summary, summary.contains("Added a gate") && !summary.contains("Warning"));
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"slide_direction\":\"end\"}");
    assertTrue(summary, summary.contains("Couldn't run modify_gate") && summary.contains("\"slide_direction\":\"start\""));
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"slide_direction\":\"end\",\"force\":true}");
    assertTrue(summary, summary.contains("Modified a gate") && summary.contains("Warning: the sliding gate"));

    // A point far from the fence isn't a gate at its end
    id = HomeItemIds.getId(getPiece("Posts 2"));
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"near\":[9000,-800],\"width\":100}");
    assertTrue(summary, summary.contains("Couldn't run add_gate") && summary.contains("is 84 m from the fence")
        && !summary.contains("overlap"));
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"near\":[300,-740],\"width\":100}");
    assertTrue(summary, summary.contains("Added a gate") && summary.contains("at 300 cm"));
  }

  /**
   * A fence of the version 7.29, which kept no description, is changed like the others.
   */
  @Test
  public void testFenceOfPreviousVersion() {
    run("{\"action\":\"add_fence\",\"name\":\"Old\",\"points\":[[100,200],[900,200]],\"height\":110}");
    run("{\"action\":\"add_fence\",\"name\":\"Old corner\",\"points\":[[0,1000],[500,1000],[500,1500]]}");
    HomePieceOfFurniture old = getPiece("Old");
    HomePieceOfFurniture corner = getPiece("Old corner");
    old.setProperty("assistantFence", null);
    corner.setProperty("assistantFence", null);
    String summary = run("{\"action\":\"modify_fence\",\"id\":\"" + HomeItemIds.getId(old) + "\",\"style\":\"shadowbox\",\"height\":180}");
    assertTrue(summary, summary.contains("Modified the fence") && summary.contains("shadowbox, 180 cm high")
        && summary.contains("built by a previous version"));
    assertNotNull(old.getProperty("assistantFence"));
    assertEquals(800, old.getWidth(), 30);
    assertEquals(500, old.getX(), 5);
    assertEquals(200, old.getY(), 5);
    // A fence with a corner needs its points
    String id = HomeItemIds.getId(corner);
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":200}");
    assertTrue(summary, summary.contains("Couldn't run add_gate") && summary.contains("\"points\":[[x,y]"));
    summary = run("{\"action\":\"modify_fence\",\"id\":\"" + id + "\",\"points\":[[0,1000],[500,1000],[500,1500]]}");
    assertTrue(summary, summary.contains("Modified the fence") && summary.contains("10 m long"));
    summary = run("{\"action\":\"add_gate\",\"fence\":\"" + id + "\",\"at\":200}");
    assertTrue(summary, summary.contains("Added a gate"));
  }

  /**
   * The materials of a fence are named after its parts.
   */
  @Test
  public void testMaterialNames() throws IOException {
    run("{\"action\":\"add_fence\",\"name\":\"Mesh\",\"style\":\"chain_link\",\"points\":[[0,0],[900,0]],\"top_rail\":true,"
        + "\"privacy_slats\":\"vertical\",\"openings\":[{\"at\":450,\"width\":100}]}");
    String materials = getMaterials(getPiece("Mesh"));
    assertTrue(materials, materials.contains(" posts ") && materials.contains(" mesh ") && materials.contains(" rails ")
        && materials.contains(" slats ") && materials.contains(" caps ") && materials.contains(" gate_rails "));
    assertFalse(materials, materials.contains("color_") || materials.contains("texture"));
    run("{\"action\":\"add_fence\",\"name\":\"Wood\",\"style\":\"picket\",\"points\":[[0,300],[900,300]]}");
    materials = getMaterials(getPiece("Wood"));
    assertTrue(materials, materials.contains(" posts ") && materials.contains(" pickets ") && materials.contains(" rails "));
  }

  /**
   * Returns the names of the materials of the model of a piece, between spaces.
   */
  /**
   * Returns the heights of the parts of the gates of a fence, at the two halves of their width:
   * {lowest of the lower half, lowest of the higher half, highest of one half, highest of the other half},
   * the halves taken along x in the model.
   */
  private static float [] getGateHeights(HomePieceOfFurniture piece) throws IOException {
    InputStream in = piece.getModel().openStream();
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte [] buffer = new byte [8192];
      int count;
      while ((count = in.read(buffer)) != -1) {
        out.write(buffer, 0, count);
      }
      List<float []> vertices = new ArrayList<float []>();
      List<float []> gateVertices = new ArrayList<float []>();
      boolean gate = false;
      for (String line : out.toString("ISO-8859-1").split("\n")) {
        String [] fields = line.trim().split("\\s+");
        if (fields [0].equals("v")) {
          vertices.add(new float [] {Float.parseFloat(fields [1]), Float.parseFloat(fields [2]), Float.parseFloat(fields [3])});
        } else if (fields [0].equals("usemtl")) {
          gate = fields [1].startsWith("gate_") && !fields [1].startsWith("gate_hardware");
        } else if (fields [0].equals("f") && gate) {
          for (int i = 1; i < fields.length; i++) {
            String index = fields [i].indexOf('/') >= 0 ? fields [i].substring(0, fields [i].indexOf('/')) : fields [i];
            gateVertices.add(vertices.get(Integer.parseInt(index) - 1));
          }
        }
      }
      float minX = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      for (float [] vertex : gateVertices) {
        minX = Math.min(minX, vertex [0]);
        maxX = Math.max(maxX, vertex [0]);
      }
      float [] lows = {Float.MAX_VALUE, Float.MAX_VALUE};
      float [] highs = {-Float.MAX_VALUE, -Float.MAX_VALUE};
      for (float [] vertex : gateVertices) {
        // The quarters at the ends of the gate
        int half = vertex [0] < minX + (maxX - minX) / 4 ? 0 : vertex [0] > maxX - (maxX - minX) / 4 ? 1 : -1;
        if (half >= 0) {
          lows [half] = Math.min(lows [half], vertex [1]);
          highs [half] = Math.max(highs [half], vertex [1]);
        }
      }
      return new float [] {Math.min(lows [0], lows [1]), Math.max(lows [0], lows [1]), highs [0], highs [1]};
    } finally {
      in.close();
    }
  }

  /**
   * The gates that swing follow a ground with slopes: racked as the panels, their bottom cut along it, or level.
   */
  @Test
  public void testGatesFollowGround() throws IOException {
    // On flat ground, a gate is the rectangle it was
    String summary = run("{\"action\":\"add_fence\",\"name\":\"Flat\",\"style\":\"chain_link\",\"points\":[[0,-500],[1000,-500]],"
        + "\"openings\":[{\"at\":500,\"width\":200,\"type\":\"double_swing\"}]}");
    assertTrue(summary, summary.contains("needs 100 cm free to open, gravity latch"));
    float [] heights = getGateHeights(getPiece("Flat"));
    assertEquals(heights [0], heights [1], 0.01f);
    assertEquals(heights [2], heights [3], 0.01f);
    this.home.deletePieceOfFurniture(getPiece("Flat"));

    // A ground that rises by 10 cm each meter along x
    run("{\"action\":\"set_terrain\",\"points\":[[-1000,-1000,-100],[3000,-1000,300],[3000,2000,300],[-1000,2000,-100]]}");
    summary = run("{\"action\":\"add_fence\",\"name\":\"Slope\",\"style\":\"chain_link\",\"points\":[[0,0],[1000,0]],"
        + "\"openings\":[{\"at\":500,\"width\":200,\"type\":\"double_swing\"}]}");
    HomePieceOfFurniture fence = getPiece("Slope");
    String id = HomeItemIds.getId(fence);
    // Racked as the panels beside it, without being asked
    assertTrue(summary, summary.contains("racked 5.7 deg (20 cm up from its start to its end), 5 cm above the ground"));
    // The leaf hinged at the high end comes down to the middle: it meets the ground as it swings to where
    // the ground is as high as at its hinge
    assertTrue(summary, summary.contains("its bottom meets the ground once 60 deg open"));
    heights = getGateHeights(fence);
    assertEquals(20, heights [1] - heights [0], 6);
    assertEquals(20, Math.abs(heights [3] - heights [2]), 6);
    float rackedTop = Math.max(heights [2], heights [3]);

    // A level top over a bottom cut along the ground
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"follow_ground\":\"bottom\"}");
    assertTrue(summary, summary.contains("level top and bottom cut along the ground (20 cm up"));
    heights = getGateHeights(fence);
    assertEquals(20, heights [1] - heights [0], 6);
    assertEquals(heights [2], heights [3], 0.01f);
    assertEquals(rackedTop, heights [2], 0.5f);

    // Level, with what it leaves under it
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"follow_ground\":\"level\"}");
    assertTrue(summary, summary.contains("level over a ground that rises: 5 to 25 cm above it"));
    heights = getGateHeights(fence);
    assertEquals(heights [0], heights [1], 0.01f);
    assertEquals(heights [2], heights [3], 0.01f);
    // "rake":0 is a level gate too
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"follow_ground\":null,\"rake\":0}");
    assertTrue(summary, summary.contains("level over a ground that rises"));
    // A slope given by hand, and what is left under the gate
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"rake\":null,\"rise\":10,\"ground_clearance\":8}");
    assertTrue(summary, summary.contains("racked 2.9 deg (10 cm up from its start to its end), 8 cm above the ground"));
    heights = getGateHeights(fence);
    assertEquals(10, heights [1] - heights [0], 4);
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"follow_ground\":\"sideways\"}");
    assertTrue(summary, summary.contains("the \"follow_ground\" of a gate is rack, bottom or level"));

    // A single leaf, hinged at either end
    for (String hinge : new String [] {"start", "end"}) {
      summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"type\":\"single_swing\",\"hinge\":\"" + hinge
          + "\",\"rise\":null,\"ground_clearance\":null,\"follow_ground\":null}");
      assertTrue(summary, summary.contains("racked 5.7 deg (20 cm up from its start to its end)"));
      heights = getGateHeights(fence);
      assertEquals(20, heights [1] - heights [0], 4);
      assertEquals(20, Math.abs(heights [3] - heights [2]), 4);
    }
    // A gate that slides isn't racked, and tells it when it's asked
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"type\":\"sliding\"}");
    assertFalse(summary, summary.contains("racked") || summary.contains("stays level"));
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"follow_ground\":\"rack\"}");
    assertTrue(summary, summary.contains("the sliding gate at 500 cm stays level: only the gates that swing are racked"));
    heights = getGateHeights(fence);
    assertEquals(heights [0], heights [1], 0.01f);
    // A fence in steps keeps its gates level
    summary = run("{\"action\":\"add_fence\",\"name\":\"Steps\",\"style\":\"picket\",\"follow_ground\":\"step\",\"points\":[[0,300],[1000,300]],"
        + "\"openings\":[{\"at\":500,\"width\":100}]}");
    assertTrue(summary, summary.contains("level over a ground that rises: 5 to 15 cm above it"));

    // A gate across the slope: it opens downhill, and stops against the ground uphill
    summary = run("{\"action\":\"add_fence\",\"name\":\"Across\",\"style\":\"chain_link\",\"points\":[[500,600],[500,1600]],"
        + "\"openings\":[{\"at\":500,\"width\":120,\"swing\":\"in\",\"open_angle\":90}]}");
    String acrossId = HomeItemIds.getId(getPiece("Across"));
    String other = run("{\"action\":\"modify_gate\",\"fence\":\"" + acrossId + "\",\"gate\":1,\"swing\":\"out\"}");
    String uphill = summary.contains("meets the ground") ? summary : other;
    String downhill = summary.contains("meets the ground") ? other : summary;
    assertTrue(uphill, uphill.contains("its bottom meets the ground once 24 deg open"));
    assertTrue(uphill, uphill.contains("is open by 24 deg and not by 90"));
    assertFalse(downhill, downhill.contains("meets the ground") || downhill.contains("racked"));
    // More room under it lets it open farther
    summary = run("{\"action\":\"modify_gate\",\"fence\":\"" + acrossId + "\",\"gate\":1,\"swing\":\""
        + (uphill == summary ? "in" : "out") + "\",\"ground_clearance\":13}");
    assertFalse(summary, summary.contains("meets the ground"));
    // The report of the fences tells how each gate follows the ground
    summary = run("{\"action\":\"schedule\",\"type\":\"gates\"}");
    assertTrue(summary, summary.contains("level over a ground that rises"));
  }

  private static String getMaterials(HomePieceOfFurniture piece) throws IOException {
    InputStream in = piece.getModel().openStream();
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte [] buffer = new byte [8192];
      int count;
      while ((count = in.read(buffer)) != -1) {
        out.write(buffer, 0, count);
      }
      StringBuilder names = new StringBuilder(" ");
      for (String line : out.toString("ISO-8859-1").split("\n")) {
        if (line.startsWith("usemtl ")) {
          names.append(line.substring(7).trim()).append(' ');
        }
      }
      return names.toString();
    } finally {
      in.close();
    }
  }

  /**
   * The checks of gates, of fences of neighbors, of railings and of pools.
   */
  @Test
  public void testChecksOfGatesOwnersRailingsAndPools() {
    run("{\"action\":\"add_property_line\",\"points\":[[-1000,-1000],[2000,-1000],[2000,1500],[-1000,1500]]}");
    run("{\"action\":\"add_fence\",\"name\":\"East\",\"points\":[[1900,-900],[1900,1400]],"
        + "\"openings\":[{\"at\":900,\"width\":120}]}");
    // A tree whose leaves hang over the gate, and a shrub 4 m away
    run("{\"action\":\"add_tree\",\"species\":\"sweetgum\",\"x\":1500,\"y\":0,\"height\":1500,\"crown_radius\":600,\"crown_base\":300}");
    run("{\"action\":\"add_shrub\",\"species\":\"mophead_hydrangea\",\"x\":1500,\"y\":-200}");
    String report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("The gate 1"));
    // A trunk, or a shrub, where the leaf swings
    run("{\"action\":\"add_shrub\",\"name\":\"Close shrub\",\"species\":\"mophead_hydrangea\",\"x\":1970,\"y\":-40}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("The gate 1") && report.contains("\"Close shrub\" when it swings in"));
    String id = HomeItemIds.getId(getPiece("East"));
    run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"swing\":\"out\"}");
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("The gate 1"));

    // The fence of a neighbor stands on the lot of the neighbor
    run("{\"action\":\"add_fence\",\"name\":\"Theirs\",\"points\":[[2500,-900],[2500,1400]],\"owner\":\"1230 Fernwood\"}");
    run("{\"action\":\"add_fence\",\"name\":\"Ours\",\"points\":[[2300,-900],[2300,1400]]}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("\"Ours\" stands up to 300 cm beyond the property line"));
    assertFalse(report, report.contains("\"Theirs\" stands"));

    // The railing of a deck above a slope stands on the deck
    run("{\"action\":\"set_terrain\",\"points\":[[-3000,-3000,0],[3000,-3000,0],[3000,3000,400],[-3000,3000,400]]}");
    String summary = run("{\"action\":\"add_deck\",\"points\":[[-800,-800],[-300,-800],[-300,-300],[-800,-300]],\"height\":60,\"railing\":\"picket\"}");
    assertTrue(summary, summary.contains("with the railing"));
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("railing"));
  }

  @Test
  public void testPoolBarriers() {
    run("{\"action\":\"add_rectangular_room\",\"name\":\"House\",\"x\":0,\"y\":0,\"width\":1000,\"depth\":600}");
    run("{\"action\":\"add_pool\",\"name\":\"Lap pool\",\"points\":[[200,900],[800,900],[800,1300],[200,1300]]}");
    run("{\"action\":\"add_pool\",\"name\":\"Tub\",\"x\":3000,\"y\":0,\"type\":\"above_ground\"}");
    run("{\"action\":\"add_pond\",\"x\":-2000,\"y\":0}");
    String report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("\"Lap pool\" has no barrier"));
    assertFalse(report, report.contains("\"Tub\"") || report.contains("\"Pond\" has"));
    // A fence from the house around the pool, with an opening
    run("{\"action\":\"add_fence\",\"name\":\"Pool fence\",\"style\":\"pool_code\",\"height\":130,"
        + "\"points\":[[0,610],[0,1600],[1000,1600],[1000,610]],\"openings\":[{\"at\":1500,\"width\":100,\"type\":\"gap\"}]}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("\"Lap pool\" has no closed barrier"));
    // A gate closes it
    String id = HomeItemIds.getId(getPiece("Pool fence"));
    run("{\"action\":\"modify_gate\",\"fence\":\"" + id + "\",\"gate\":1,\"type\":\"single_swing\",\"swing\":\"out\","
        + "\"self_closing\":true,\"latch\":\"magna_latch_pool\"}");
    report = run("{\"action\":\"check_home\"}");
    assertFalse(report, report.contains("\"Lap pool\" has no"));
    // A fence that stops short of the house leaves a way
    run("{\"action\":\"modify_fence\",\"id\":\"" + id + "\",\"points\":[[0,800],[0,1600],[1000,1600],[1000,610]]}");
    report = run("{\"action\":\"check_home\"}");
    assertTrue(report, report.contains("\"Lap pool\" has no closed barrier"));
  }

  @Test
  public void testFurnitureCommands() {
    // Every key of add_furniture is read
    String summary = run("{\"action\":\"add_furniture\",\"name\":\"Table\",\"x\":100,\"y\":200,\"angle\":90,\"width\":150,\"depth\":80,"
        + "\"height\":70,\"elevation\":10,\"color\":\"#336699\",\"tags\":[\"patio\",\"outdoor\"],\"name_override\":\"Patio table\"}");
    HomePieceOfFurniture table = getPiece("Patio table");
    assertNotNull(summary, table);
    assertFalse(summary, summary.contains("Warning"));
    assertEquals(150, table.getWidth(), 0.01f);
    assertEquals(70, table.getHeight(), 0.01f);
    assertEquals(10, table.getElevation(), 0.01f);
    assertEquals(0x336699, table.getColor() & 0xFFFFFF);
    assertEquals(90, Math.toDegrees(table.getAngle()), 0.01);
    assertTrue(table.getProperty("tags"), table.getProperty("tags").contains("patio") && table.getProperty("tags").contains("outdoor"));
    String id = HomeItemIds.getId(table);
    // A key it doesn't read is told with the ones it reads
    summary = run("{\"action\":\"add_furniture\",\"name\":\"Table\",\"x\":500,\"y\":200,\"heigth\":70}");
    assertTrue(summary, summary.contains("add_furniture ignored the key [heigth]") && summary.contains("name_override"));
    // One command for every change
    summary = run("{\"action\":\"modify_furniture\",\"id\":\"" + id + "\",\"x\":300,\"dy\":50,\"angle\":0,\"width\":120,\"height\":75,"
        + "\"elevation\":0,\"color\":\"#FF0000\",\"name\":\"Red table\",\"add_tags\":[\"red\"],\"visible\":false}");
    assertTrue(summary, summary.contains("Modified " + id + ": ") && summary.contains("modified 1 item"));
    assertEquals(300, table.getX(), 0.01f);
    assertEquals(250, table.getY(), 0.01f);
    assertEquals(0, table.getAngle(), 0.001f);
    assertEquals(120, table.getWidth(), 0.01f);
    assertEquals(75, table.getHeight(), 0.01f);
    assertEquals(0, table.getElevation(), 0.01f);
    assertEquals(0xFF0000, table.getColor() & 0xFFFFFF);
    assertEquals("Red table", table.getName());
    assertFalse(table.isVisible());
    assertTrue(table.getProperty("tags"), table.getProperty("tags").contains("red") && table.getProperty("tags").contains("patio"));
    // One step of undo
    this.homeController.undo();
    assertEquals("Patio table", table.getName());
    assertEquals(100, table.getX(), 0.01f);
    assertTrue(table.isVisible());
    summary = run("{\"action\":\"modify_furniture\",\"id\":\"" + id + "\",\"colour\":\"#FF0000\",\"x\":120}");
    assertTrue(summary, summary.contains("modify_furniture ignored the key [colour]") && summary.contains("Its keys: [id, ids"));
    assertEquals(120, table.getX(), 0.01f);
    summary = run("{\"action\":\"modify_furniture\",\"id\":\"F999\",\"x\":120}");
    assertTrue(summary, summary.contains("Couldn't run modify_furniture"));

    // What each command of a call did
    summary = run("{\"action\":\"move\",\"id\":\"" + id + "\",\"dx\":10},{\"action\":\"add_fence\",\"points\":[[0,0]]},"
        + "{\"action\":\"resize\",\"id\":\"" + id + "\",\"width\":-5},{\"action\":\"move\",\"id\":\"" + id + "\",\"dx\":10}");
    assertTrue(summary, summary.contains("Command 2: Couldn't run add_fence")
        && summary.contains("Results by command: 1 ok, 2 add_fence failed, 3 resize did nothing, 4 ok"));
    assertEquals(140, table.getX(), 0.01f);
    this.executor.setStopOnError(true);
    summary = run("{\"action\":\"move\",\"id\":\"" + id + "\",\"dx\":10},{\"action\":\"add_fence\",\"points\":[[0,0]]},"
        + "{\"action\":\"move\",\"id\":\"" + id + "\",\"dx\":10}");
    this.executor.setStopOnError(false);
    assertTrue(summary, summary.contains("Stopped at the command 2") && summary.contains("the 1 commands after it weren't run"));
    assertEquals(150, table.getX(), 0.01f);
    // A call where everything works stays short
    summary = run("{\"action\":\"move\",\"id\":\"" + id + "\",\"dx\":10},{\"action\":\"move\",\"id\":\"" + id + "\",\"dx\":10}");
    assertFalse(summary, summary.contains("Results by command"));

    // Criteria of where
    run("{\"action\":\"add_furniture\",\"name\":\"Table\",\"x\":900,\"y\":900,\"name_override\":\"Pine 12\"}");
    summary = run("{\"action\":\"modify_furniture\",\"where\":{\"name_regex\":\"^pine \\\\d+$\"},\"elevation\":33}");
    assertEquals(33, getPiece("Pine 12").getElevation(), 0.01f);
    assertEquals(10, table.getElevation(), 0.01f);
    summary = run("{\"action\":\"modify_furniture\",\"where\":{\"created_by\":\"user\"},\"elevation\":44}");
    assertTrue(summary, summary.contains("Couldn't run modify_furniture"));
    summary = run("{\"action\":\"modify_furniture\",\"where\":{\"created_by\":\"agent\",\"box\":[850,850,950,950]},\"elevation\":44}");
    assertEquals(44, getPiece("Pine 12").getElevation(), 0.01f);
    summary = run("{\"action\":\"modify_furniture\",\"where\":{\"colour\":\"red\",\"name\":\"Pine\"},\"elevation\":5}");
    assertTrue(summary, summary.contains("\"where\" ignored [colour]"));
    assertTrue(this.executor.describeItems(null, null, 1, 1).contains("From the item 2"));

    // The same piece twice at the same place
    run("{\"action\":\"add_furniture\",\"name\":\"Chair\",\"x\":2000,\"y\":2000}");
    run("{\"action\":\"add_furniture\",\"name\":\"Chair\",\"x\":2002,\"y\":2000}");
    run("{\"action\":\"add_level\",\"name\":\"Upper\",\"elevation\":300}");
    summary = run("{\"action\":\"find_duplicates\"}");
    assertTrue(summary, summary.contains("1 piece is repeated") && summary.contains("{\"action\":\"delete\",\"ids\":[\""));
    summary = run("{\"action\":\"find_duplicates\",\"tolerance\":1}");
    assertTrue(summary, summary.contains("No piece repeats another one"));

    // On the ground, and off it
    summary = run("{\"action\":\"find_floating\"}");
    assertTrue(summary, summary.contains("no terrain"));
    run("{\"action\":\"set_terrain\",\"points\":[[-1000,-1000,100],[3000,-1000,100],[3000,3000,100],[-1000,3000,100]]}");
    summary = run("{\"action\":\"add_furniture\",\"name\":\"Chair\",\"x\":1500,\"y\":500,\"name_override\":\"Garden chair\"}");
    // A piece added outdoors stands on the terrain
    HomePieceOfFurniture chair = getPiece("Garden chair");
    float floor = chair.getLevel() != null ? chair.getLevel().getElevation() : 0;
    assertEquals(100, chair.getElevation() + floor, 0.5f);
    summary = run("{\"action\":\"find_floating\",\"where\":{\"name\":\"Garden chair\"}}");
    assertTrue(summary, summary.contains("No piece outdoors"));
    run("{\"action\":\"set_elevation\",\"id\":\"" + HomeItemIds.getId(chair) + "\",\"on_terrain\":true,\"offset\":40}");
    assertEquals(140, chair.getElevation() + floor, 0.5f);
    summary = run("{\"action\":\"find_floating\",\"where\":{\"name\":\"Garden chair\"}}");
    assertTrue(summary, summary.contains("1 piece outdoors isn't on the ground") && summary.contains("40 cm above the ground")
        && summary.contains("\"on_terrain\":true}"));
    // Out of the terrain: the height of its closest edge, and a warning
    summary = run("{\"action\":\"add_furniture\",\"name\":\"Chair\",\"x\":3400,\"y\":500,\"on_terrain\":true,\"name_override\":\"Far chair\"}");
    assertTrue(summary, summary.contains("out of the terrain") && summary.contains("closest edge, 100 cm"));
    assertEquals(100, getPiece("Far chair").getElevation() + floor, 0.5f);
    // The setting of the home
    run("{\"action\":\"set_site_defaults\",\"on_terrain\":false}");
    run("{\"action\":\"add_furniture\",\"name\":\"Chair\",\"x\":1500,\"y\":700,\"name_override\":\"Low chair\"}");
    assertEquals(0, getPiece("Low chair").getElevation(), 0.5f);
  }

  @Test
  public void testConvertAndReport() {
    // A row of pieces put one by one
    StringBuilder commands = new StringBuilder();
    for (int i = 0; i < 5; i++) {
      commands.append(i > 0 ? "," : "").append("{\"action\":\"create_furniture\",\"name\":\"Panel\",\"x\":").append(100 + i * 200)
          .append(",\"y\":300,\"parts\":[{\"shape\":\"box\",\"width\":200,\"depth\":5,\"height\":150}]}");
    }
    String summary = run(commands.toString());
    assertEquals(summary, 5, this.home.getFurniture().size());
    List<String> ids = new ArrayList<String>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      ids.add("\"" + HomeItemIds.getId(piece) + "\"");
    }
    summary = run("{\"action\":\"convert_to_fence\",\"ids\":" + ids + ",\"style\":\"chain_link\",\"owner\":\"Neighbor\"}");
    assertTrue(summary, summary.contains("Replaced 5 pieces by the fence") && summary.contains("(chain_link, 150 cm high)")
        && summary.contains("10 m long"));
    assertEquals(1, this.home.getFurniture().size());
    run("{\"action\":\"add_fence\",\"style\":\"privacy\",\"points\":[[0,800],[1220,800]],\"owner\":\"Me\","
        + "\"openings\":[{\"at\":600,\"width\":100}]}");
    summary = run("{\"action\":\"fence_report\"}");
    assertTrue(summary, summary.contains("By style: chain_link 10 m of line") && summary.contains("privacy_solid 12.2 m of line (40.03 ft), 11.2 m of fence")
        && summary.contains("By owner: Neighbor 10 m of line") && summary.contains("Me 12.2 m of line") && summary.contains("bags of concrete")
        && summary.contains("Total: 22.2 m of line (72.83 ft): 21.2 m of fence and 1 m of gates") && summary.contains("1 gates"));
    // A fence left out of the report
    run("{\"action\":\"add_fence\",\"points\":[[0,1200],[500,1200]],\"report\":false}");
    assertTrue(run("{\"action\":\"fence_report\"}").contains("Total: 22.2 m of line"));
  }
}

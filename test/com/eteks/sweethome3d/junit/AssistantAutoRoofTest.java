/*
 * AssistantAutoRoofTest.java 29 nov. 2026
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

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the roofs built by <code>auto_roof</code> with the commands that worked only on the ones of
 * <code>add_roof</code>: the walls that stick out of them are found and fitted, and
 * <code>convert_roof</code> makes them roofs that <code>modify_roof</code> changes.
 * @author Sweet Home 3D contributors
 */
public class AssistantAutoRoofTest {
  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private Wall                     northWall;
  private Wall                     westWall;

  /**
   * A house of 800 x 600 cm with walls 250 cm high.
   */
  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    Level ground = new Level("Level 0", 0, 12, 250);
    this.home.addLevel(ground);
    this.home.setSelectedLevel(ground);
    float [][] corners = {{0, 0}, {800, 0}, {800, 600}, {0, 600}};
    Wall [] walls = new Wall [4];
    for (int i = 0; i < 4; i++) {
      float [] next = corners [(i + 1) % 4];
      walls [i] = new Wall(corners [i][0], corners [i][1], next [0], next [1], 10, 250);
      this.home.addWall(walls [i]);
      walls [i].setLevel(ground);
    }
    for (int i = 0; i < 4; i++) {
      walls [i].setWallAtEnd(walls [(i + 1) % 4]);
      walls [(i + 1) % 4].setWallAtStart(walls [i]);
    }
    this.northWall = walls [0];
    this.westWall = walls [3];
    Room room = new Room(corners);
    room.setName("Living room");
    this.home.addRoom(room);
    room.setLevel(ground);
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
    HomeItemIds.ensureIds(this.home);
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  private HomePieceOfFurniture getRoof() {
    HomePieceOfFurniture roof = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece.getProperty("assistantRoof") != null || piece.getProperty("assistantRoofSpec") != null) {
        assertNull(roof);
        roof = piece;
      }
    }
    assertNotNull(roof);
    HomeItemIds.ensureIds(this.home);
    return roof;
  }

  /**
   * A wall raised through a hip roof is reported and brought back under the top of the roof.
   */
  @Test
  public void testWallThroughHipRoof() {
    run("{\"action\":\"auto_roof\",\"type\":\"hip\",\"pitch\":30,\"overhang\":30}");
    String roofId = HomeItemIds.getId(getRoof());
    assertFalse(run("{\"action\":\"check_home\"}"), run("{\"action\":\"check_home\"}").contains("sticks out of the roof"));

    this.northWall.setHeight(290f);
    String check = run("{\"action\":\"check_home\"}");
    assertTrue(check, check.contains(HomeItemIds.getId(this.northWall) + " sticks out of the roof " + roofId));
    // The top of the roof over the wall: 35 cm from its edge, at 30 degrees, 1 cm under
    float expected = 250 + (float)(35 * Math.tan(Math.toRadians(30))) - 1;
    String fit = run("{\"action\":\"fit_walls_to_roof\",\"roof\":\"" + roofId + "\",\"ids\":[\"" + HomeItemIds.getId(this.northWall) + "\"]}");
    assertFalse(fit, fit.contains("Couldn't"));
    assertEquals(fit, expected, this.northWall.getHeight(), 0.5f);
    assertTrue(this.northWall.getHeightAtEnd() == null || Math.abs(this.northWall.getHeightAtEnd() - expected) < 0.5f);
    assertFalse(run("{\"action\":\"check_home\"}").contains("sticks out of the roof"));
  }

  /**
   * The wall under the gable of a roof goes up to its peak.
   */
  @Test
  public void testGableWallFitted() {
    run("{\"action\":\"auto_roof\",\"type\":\"gable\",\"pitch\":30,\"overhang\":30,\"ridge\":\"x\"}");
    String roofId = HomeItemIds.getId(getRoof());
    int wallCount = this.home.getWalls().size();
    String fit = run("{\"action\":\"fit_walls_to_roof\",\"roof\":\"" + roofId + "\",\"ids\":[\"" + HomeItemIds.getId(this.westWall) + "\"]}");
    assertEquals(fit, wallCount + 1, this.home.getWalls().size());
    float peak = 0;
    for (Wall wall : this.home.getWalls()) {
      peak = Math.max(peak, Math.max(wall.getHeight(), wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : 0));
    }
    // The ridge is 335 cm from the edges of the roof, which goes 30 cm beyond the walls
    assertEquals(fit, 250 + 335 * Math.tan(Math.toRadians(30)) - 1, peak, 1.);
  }

  /**
   * The headroom lists the rooms that aren't under a roof too, with what is over their ceiling.
   */
  @Test
  public void testHeadroomOfEveryRoom() {
    Level upstairs = new Level("Level 1", 262, 12, 240);
    this.home.addLevel(upstairs);
    Room bedroom = new Room(new float [][] {{0, 0}, {400, 0}, {400, 600}, {0, 600}});
    bedroom.setName("Bedroom");
    this.home.addRoom(bedroom);
    bedroom.setLevel(upstairs);
    this.home.setSelectedLevel(upstairs);
    // A roof whose eaves are 200 cm above the floor upstairs: it comes through the ceiling at 240 cm
    run("{\"action\":\"add_roof\",\"level\":\"Level 1\",\"points\":[[0,0],[800,0],[800,600],[0,600]],"
        + "\"eave_height\":200,\"pitch\":30,\"overhang\":0,\"type\":\"gable\",\"thickness\":10}");
    String summary = run("{\"action\":\"headroom\"}");
    HomeItemIds.ensureIds(this.home);
    String livingRoom = HomeItemIds.getId(this.home.getRooms().get(0));
    // The living room is 250 cm high, 0 cm under the floor of the bedroom
    assertTrue(summary, summary.contains(livingRoom + " \"Living room\": "));
    assertTrue(summary, summary.contains("; its ceiling at 250 cm is 0 cm under the underside of the floor of " + HomeItemIds.getId(bedroom) + " \"Bedroom\""));
    // The underside of the roof starts at 200 cm along the eaves: 40 cm under the ceiling of the bedroom there
    assertTrue(summary, summary.contains(HomeItemIds.getId(bedroom) + " \"Bedroom\": headroom from"));
    assertTrue(summary, summary.contains("cm ABOVE the underside of the roof"));
    assertTrue(summary, summary.contains("the roof comes through that ceiling"));
  }

  /**
   * A converted roof keeps its top and is changed by modify_roof.
   */
  @Test
  public void testGuttersOnAnAutoRoof() {
    run("{\"action\":\"auto_roof\",\"type\":\"hip\",\"pitch\":30,\"overhang\":30}");
    HomePieceOfFurniture roof = getRoof();
    assertNotNull(roof.getProperty("assistantRoof"));
    // Without naming the roof: the only one of the home
    String summary = run("{\"action\":\"set_gutters\",\"gutters\":true,\"downspouts\":true}");
    roof = getRoof();
    assertNull(summary, roof.getProperty("assistantRoof"));
    assertNotNull(summary, roof.getProperty("assistantRoofSpec"));
    assertTrue(summary, summary.contains("was a roof built by auto_roof"));
    assertTrue(summary, summary.contains("set_gutters converted it first, as convert_roof does"));
    assertTrue(summary, summary.contains("Changed the gutters of the roof"));
    assertTrue(roof.getProperty("assistantRoofSpec"), roof.getProperty("assistantRoofSpec").contains("\"gutters\":true"));
  }

  @Test
  public void testConvertRoof() {
    run("{\"action\":\"auto_roof\",\"type\":\"gable\",\"pitch\":35,\"overhang\":20,\"color\":\"#804020\"}");
    HomePieceOfFurniture roof = getRoof();
    String roofId = HomeItemIds.getId(roof);
    float top = roof.getElevation() + roof.getHeight();
    String refused = run("{\"action\":\"modify_roof\",\"roof\":\"" + roofId + "\",\"overhang\":40}");
    assertTrue(refused, refused.contains("convert_roof"));

    // Its eaves and its underside stay where its base was, and its thickness is added above
    float base = roof.getElevation();
    String converted = run("{\"action\":\"convert_roof\",\"roof\":\"" + roofId + "\"}");
    assertTrue(converted, converted.contains("Its eaves and its underside start where its base was"));
    assertEquals(base, roof.getElevation(), 0.5f);
    assertEquals(top + 15, roof.getElevation() + roof.getHeight(), 1f);
    assertTrue(roof.getProperty("assistantRoofSpec"), roof.getProperty("assistantRoofSpec").contains("\"eave_height\":" + (int)base));
    String checked = run("{\"action\":\"check_home\"}");
    assertTrue(checked, !checked.contains("under the floor"));
    this.homeController.undo();
    assertEquals("true", roof.getProperty("assistantRoof"));
    converted = run("{\"action\":\"convert_roof\",\"roof\":\"" + roofId + "\",\"keep\":\"sides\"}");
    assertTrue(converted, converted.contains("\"keep\" is \"eaves\""));
    // Or its top stays
    converted = run("{\"action\":\"convert_roof\",\"roof\":\"" + roofId + "\",\"keep\":\"top\"}");
    assertTrue(converted, converted.contains("Converted the roof " + roofId));
    assertTrue(converted, converted.contains("Its top didn't move"));
    assertNull(roof.getProperty("assistantRoof"));
    String spec = roof.getProperty("assistantRoofSpec");
    assertNotNull(spec);
    assertTrue(spec, spec.contains("#804020"));
    assertEquals(top, roof.getElevation() + roof.getHeight(), 1f);
    assertEquals(400, roof.getX(), 1f);
    assertEquals(300, roof.getY(), 1f);
    assertEquals(850, roof.getWidth(), 2f);

    String modified = run("{\"action\":\"modify_roof\",\"roof\":\"" + roofId + "\",\"gutters\":true}");
    assertTrue(modified, modified.contains("Modified the roof " + roofId));
    this.homeController.undo();
    this.homeController.undo();
    assertEquals("true", roof.getProperty("assistantRoof"));
    assertNull(roof.getProperty("assistantRoofSpec"));
  }
}

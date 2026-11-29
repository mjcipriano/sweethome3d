/*
 * HomeCeilingGapsTest.java 28 nov. 2026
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
import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeFileRecorder;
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

/**
 * Tests the gaps between ceilings that show the roof: the ones reported and closed, and the
 * places that look like them and aren't gaps.
 * @author Sweet Home 3D contributors
 */
public class HomeCeilingGapsTest {
  private static final String CEILING_HEIGHT = "com.eteks.sweethome3d.ceilingHeight";

  private String                   previousNo3D;
  private Locale                   previousLocale;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private Level                    ground;
  private Level                    upstairs;
  private Room                     tallRoom;
  private Room                     upstairsRoom;
  private Room                     hallway;

  /**
   * A room open over two stories at the left, a hallway with a room over it at the right, and
   * stairs whose top no room covers, beside a part of the tall room that has no wall upstairs.
   */
  @Before
  public void setUp() {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.previousLocale = Locale.getDefault();
    Locale.setDefault(Locale.UK);
    this.home = new Home(250);
    this.ground = new Level("Level 0", 0, 12, 250);
    this.upstairs = new Level("Level 1", 262, 12, 240);
    this.home.addLevel(this.ground);
    this.home.addLevel(this.upstairs);
    this.tallRoom = addRoom("Family room", new float [][] {{0, 0}, {400, 0}, {400, 600}, {0, 600}}, this.ground);
    this.tallRoom.setProperty(CEILING_HEIGHT, "502");
    float [][] rightPart = {{410, 0}, {900, 0}, {900, 600}, {410, 600}, {410, 400}, {560, 400}, {560, 300}, {500, 300},
                            {500, 200}, {410, 200}};
    this.hallway = addRoom("Hallway", rightPart, this.ground);
    this.upstairsRoom = addRoom("Upstairs hallway", rightPart, this.upstairs);
    // The wall between the two parts stops at the floor upstairs, where a wall leaves the top of the stairs open
    addWall(405, 0, 405, 600, 250, this.ground);
    addWall(405, 0, 405, 200, 240, this.upstairs);
    addWall(405, 400, 405, 600, 240, this.upstairs);
    // Around the home
    addWall(0, -5, 900, -5, 502, this.ground);
    addWall(0, 605, 900, 605, 502, this.ground);
    addWall(-5, 0, -5, 600, 502, this.ground);
    addWall(905, 0, 905, 600, 502, this.ground);
    UserPreferences preferences = new DefaultUserPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    this.home.setSelectedLevel(this.ground);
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

  private Room addRoom(String name, float [][] points, Level level) {
    Room room = new Room(points);
    room.setName(name);
    this.home.addRoom(room);
    room.setLevel(level);
    return room;
  }

  private Wall addWall(float xStart, float yStart, float xEnd, float yEnd, float height, Level level) {
    Wall wall = new Wall(xStart, yStart, xEnd, yEnd, 10, height);
    this.home.addWall(wall);
    wall.setLevel(level);
    return wall;
  }

  private String id(Object item) {
    com.eteks.sweethome3d.viewcontroller.HomeItemIds.ensureIds(this.home);
    return com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(item);
  }

  private String run(String commands) {
    String summary = this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
    assertNotNull(commands, summary);
    return summary;
  }

  private int countGaps(String check) {
    int count = 0;
    for (int index = check.indexOf("[ceiling_gap]"); index >= 0; index = check.indexOf("[ceiling_gap]", index + 1)) {
      count++;
    }
    return count;
  }

  /**
   * The top of the stairs that no room covers is reported once, with what is around and under it,
   * then closed by a ceiling that isn't a room.
   */
  @Test
  public void testGapOverStairsReportedAndFixed() throws Exception {
    HomePieceOfFurniture stairs = new HomePieceOfFurniture(this.executor.findCatalogPiece("Table", false));
    stairs.setName("Stairs");
    stairs.setWidth(140);
    stairs.setDepth(190);
    stairs.setHeight(262);
    stairs.setX(485);
    stairs.setY(300);
    stairs.setStaircaseCutOutShape("M0,0 v1 h1 v-1 z");
    this.home.addPieceOfFurniture(stairs);
    stairs.setLevel(this.ground);

    String check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 1, countGaps(check));
    // The L of 90 x 200 and 60 x 100 cm, and the strip of 10 x 200 cm over the wall that stops under it
    assertTrue(check, check.contains("warning [ceiling_gap] 2.6 m2 at x 400-560, y 200-400 on Level 1 has no ceiling and shows the sky"));
    assertTrue(check, check.contains("\"Family room\" (Level 0, 502 cm)"));
    assertTrue(check, check.contains("\"Upstairs hallway\" (Level 1, 502 cm)"));
    assertTrue(check, check.contains("under it: stairs F"));
    assertTrue(check, check.contains("(no room)"));
    assertTrue(check, check.contains("fix_home closes it with a ceiling at 502 cm"));

    int roomCount = this.home.getRooms().size();
    String fix = run("{\"action\":\"fix_home\",\"fix\":\"ceiling_gap\"}");
    assertTrue(fix, fix.contains("Closed the gap of 2.6 m2 at x 400-560, y 200-400 with the ceiling R"));
    assertTrue(fix, fix.contains("at 502 cm on Level 1"));
    assertEquals(roomCount + 1, this.home.getRooms().size());
    Room ceiling = this.home.getRooms().get(roomCount);
    assertEquals(this.upstairs, ceiling.getLevel());
    assertFalse(ceiling.isFloorVisible());
    assertFalse(ceiling.isAreaVisible());
    assertTrue(ceiling.isCeilingVisible());
    assertEquals("true", ceiling.getProperty("com.eteks.sweethome3d.ceilingOnly"));
    // 240 cm over the floor upstairs is the top of that level: no height of its own is needed
    assertEquals(26000, ceiling.getArea(), 300);
    assertEquals(this.ground, this.home.getSelectedLevel());
    check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 0, countGaps(check));

    // The ceiling isn't a room of the lists
    String schedule = run("{\"action\":\"room_schedule\"}");
    assertTrue(schedule, schedule.contains("Total: 3 rooms"));
    assertTrue(schedule, schedule.contains("1 ceiling without room isn't listed"));
    assertFalse(schedule, schedule.contains("Ceiling over stairs"));

    // It is kept by the file of the home, and undone in one step
    File file = File.createTempFile("ceiling-gap", ".sh3d");
    try {
      new HomeFileRecorder().writeHome(this.home, file.getPath());
      Home reopened = new HomeFileRecorder().readHome(file.getPath());
      Room reopenedCeiling = reopened.getRooms().get(roomCount);
      assertEquals("true", reopenedCeiling.getProperty("com.eteks.sweethome3d.ceilingOnly"));
      assertFalse(reopenedCeiling.isFloorVisible());
      assertEquals("Level 1", reopenedCeiling.getLevel().getName());
    } finally {
      file.delete();
    }
    this.homeController.undo();
    assertEquals(roomCount, this.home.getRooms().size());
    assertEquals(1, countGaps(run("{\"action\":\"check_home\"}")));
  }

  /**
   * A space over a closed ceiling, a room that shows the roof on purpose and what the rounding
   * of outlines leaves aren't gaps.
   */
  @Test
  public void testWhatIsNotAGap() {
    // An attic over the ceiling of the hallway, closed by a wall up to the ceilings
    this.hallway.setPoints(new float [][] {{410, 0}, {900, 0}, {900, 600}, {410, 600}});
    addWall(405, 200, 405, 400, 240, this.upstairs);
    String check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 0, countGaps(check));

    // The same place open to the roof on purpose, in a room that hides its ceiling
    this.hallway.setPoints(this.upstairsRoom.getPoints());
    Room open = addRoom("Stairwell", new float [][] {{410, 200}, {500, 200}, {500, 300}, {560, 300}, {560, 400}, {410, 400}},
        this.upstairs);
    open.setCeilingVisible(false);
    check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 0, countGaps(check));
    this.home.deleteRoom(open);
    assertEquals(1, countGaps(run("{\"action\":\"check_home\"}")));

    // A strip of 1 cm between two outlines
    Room strip = addRoom("Stairwell", new float [][] {{411, 201}, {499, 201}, {499, 301}, {559, 301}, {559, 399}, {411, 399}},
        this.upstairs);
    check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 0, countGaps(check));
    this.home.deleteRoom(strip);

    // The floor of a room above closes the place too
    Level attic = new Level("Attic", 514, 12, 200);
    this.home.addLevel(attic);
    Room atticRoom = addRoom("Attic", new float [][] {{300, 100}, {700, 100}, {700, 500}, {300, 500}}, attic);
    atticRoom.setCeilingVisible(false);
    check = run("{\"action\":\"check_home\"}");
    assertEquals(check, 0, countGaps(check));
  }

  /**
   * A ceiling may be added by hand, at the height of the ceiling of a room and with its look.
   */
  @Test
  public void testAddCeiling() {
    this.upstairsRoom.setCeilingColor(0xFFEEDDCC);
    String answer = run("{\"action\":\"add_ceiling\",\"points\":[[400,200],[500,200],[500,300],[560,300],[560,400],[400,400]],"
        + "\"level\":\"Level 1\",\"match\":\"" + id(this.upstairsRoom) + "\",\"name\":\"Ceiling over stairs\"}");
    assertTrue(answer, answer.contains("Added the ceiling R"));
    assertTrue(answer, answer.contains("240 cm above the floor of Level 1, 502 cm above the ground"));
    Room ceiling = this.home.getRooms().get(this.home.getRooms().size() - 1);
    assertEquals(this.upstairs, ceiling.getLevel());
    assertEquals(Integer.valueOf(0xFFEEDDCC), ceiling.getCeilingColor());
    assertFalse(ceiling.isFloorVisible());
    assertEquals(0, countGaps(run("{\"action\":\"check_home\"}")));
    // On the level of the tall room, the same ceiling needs a height of its own
    answer = run("{\"action\":\"add_ceiling\",\"points\":[[0,700],[100,700],[100,800]],\"level\":\"Level 0\",\"height\":502}");
    ceiling = this.home.getRooms().get(this.home.getRooms().size() - 1);
    assertEquals("502", ceiling.getProperty(CEILING_HEIGHT));
    assertTrue(run("{\"action\":\"add_ceiling\",\"points\":[[0,700],[100,700]]}").contains("3 points at least"));
    String brief = com.eteks.sweethome3d.viewcontroller.HomeAssistantContext.describeHome(this.home);
    assertTrue(brief, brief.contains("Rooms (3)"));
    assertTrue(brief, brief.contains("and 2 ceilings without room"));

    // A ceiling that follows the one of the room upstairs: lowered with it, in the same undo step
    answer = run("{\"action\":\"add_ceiling\",\"points\":[[0,900],[100,900],[100,1000]],\"level\":\"Level 1\","
        + "\"match\":\"" + id(this.upstairsRoom) + "\",\"follow\":true}");
    assertTrue(answer, answer.contains("It keeps the height of the ceiling of [" + id(this.upstairsRoom) + "]"));
    Room following = this.home.getRooms().get(this.home.getRooms().size() - 1);
    assertNull(following.getProperty(CEILING_HEIGHT));
    answer = run("{\"action\":\"modify_room\",\"id\":\"" + id(this.upstairsRoom) + "\",\"ceiling_height\":220}");
    assertTrue(answer, answer.contains("followed the ceiling of " + id(this.upstairsRoom) + ": 220 cm"));
    assertEquals("220", following.getProperty(CEILING_HEIGHT));
    this.homeController.undo();
    assertNull(following.getProperty(CEILING_HEIGHT));
  }
}

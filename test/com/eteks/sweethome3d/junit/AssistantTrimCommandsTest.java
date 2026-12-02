/*
 * AssistantTrimCommandsTest.java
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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.CatalogDoorOrWindow;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.URLContent;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the moldings of the walls of a room and the treatments of its windows, and the level that
 * the pieces built by commands go to.
 */
public class AssistantTrimCommandsTest {
  private String                   previousNo3D;
  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;

  /**
   * A room of 500 x 400 cm in walls 250 cm high, with a door in its north wall and a window in its south wall.
   */
  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    UserPreferences preferences = new DefaultUserPreferences();
    Content dummy = new URLContent(new File("dummy.png").toURI().toURL());
    FurnitureCategory category = new FurnitureCategory("Zz openings");
    preferences.getFurnitureCatalog().add(category, new CatalogDoorOrWindow(null, "Zz door", null, dummy, dummy, 90, 12, 205, 0, true,
        1, 0, new Sash [0], null, null, true, null, null));
    preferences.getFurnitureCatalog().add(category, new CatalogDoorOrWindow(null, "Zz window", null, dummy, dummy, 100, 12, 120, 90, true,
        1, 0, new Sash [0], null, null, true, null, null));
    preferences.getFurnitureCatalog().add(category, new CatalogDoorOrWindow(null, "Zz swing door", null, dummy, dummy, 91.5f, 14.5f, 208.5f,
        0, true, 7.5f / 14.5f, 1 / 14.5f, new Sash [] {new Sash(5 / 91.5f, 8.5f / 14.5f, 81.5f / 91.5f, 0, -(float)Math.PI / 2)},
        null, null, true, null, null));
    this.home = new Home(250);
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Dining\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,\"thickness\":10,\"height\":250},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":250,\"y\":-5},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz window\",\"x\":250,\"y\":405,\"elevation\":90}");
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

  private HomePieceOfFurniture getPiece(String name) {
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (name.equals(piece.getName())) {
        return piece;
      }
    }
    return null;
  }

  @Test
  public void testMoldingsFollowTheWallsOfTheRoom() {
    String answer = run("{\"action\":\"modify_room\",\"id\":\"R1\",\"chair_rail\":{\"height\":86,\"profile_height\":6,\"depth\":2,"
        + "\"color\":\"#F4F2EC\"},\"crown\":true,\"wainscot\":{\"height\":92,\"panels\":true}}");
    assertTrue(answer, answer.contains("Added the chair rail "));
    assertTrue(answer, answer.contains("Added the crown molding "));
    assertTrue(answer, answer.contains("Added the wainscot "));
    HomePieceOfFurniture rail = getPiece("Chair rail - Dining");
    HomePieceOfFurniture crown = getPiece("Crown molding - Dining");
    HomePieceOfFurniture wainscot = getPiece("Wainscot - Dining");
    assertNotNull(rail);
    // Along the four walls, inside the room: its box is the room, and its middle 86 cm above the floor
    assertEquals(250, rail.getX(), 0.5f);
    assertEquals(200, rail.getY(), 0.5f);
    assertEquals(500, rail.getWidth(), 0.5f);
    assertEquals(400, rail.getDepth(), 0.5f);
    assertEquals(83, rail.getElevation(), 0.1f);
    assertEquals(6, rail.getHeight(), 0.1f);
    // Cut at the door, which it would cross, and not at the window, which starts above it
    String railParts = rail.getProperty("assistantParts");
    assertEquals(5, railParts.split("\\{\"shape\"").length - 1);
    // Mitred at the corners of the room: at the corner (0, 0), the rail of the north wall and the one of the
    // west wall both end on the bisector, at (2, 2), and don't overlap
    assertTrue(railParts, railParts.contains("[0,0]") && railParts.contains("[2,2]"));
    assertTrue(railParts, railParts.contains("[500,400]") && railParts.contains("[498,398]"));
    assertFalse(railParts, railParts.contains("[0,2]") || railParts.contains("[2,0]"));
    // Square at the door, where no molding continues it
    assertTrue(railParts, railParts.contains("[204,0]") && railParts.contains("[204,2]"));
    // The crown under the ceiling, the wainscot from the floor
    assertEquals(250, crown.getElevation() + crown.getHeight(), 0.1f);
    assertEquals(0, wainscot.getElevation(), 0.1f);
    assertEquals(92, wainscot.getHeight(), 0.1f);
    assertTrue(wainscot.getProperty("assistantParts").split("\\{\"shape\"").length - 1 > 12);
    // Parts of the building: no crossing, no furniture out of place
    String check = run("{\"action\":\"check_home\"}");
    assertFalse(check, check.contains("Chair rail") || check.contains("Wainscot") || check.contains("Crown"));

    // A window that comes down in the rail cuts it, and the rail keeps its id
    String railId = HomeItemIds.getId(rail);
    answer = run("{\"action\":\"set_elevation\",\"id\":\"F2\",\"elevation\":60}");
    assertTrue(answer, answer.contains("built again after what changed along"));
    assertSame(rail, getPiece("Chair rail - Dining"));
    assertEquals(railId, HomeItemIds.getId(rail));
    assertEquals(6, rail.getProperty("assistantParts").split("\\{\"shape\"").length - 1);
    // Asked again with another height, it is replaced, not added
    answer = run("{\"action\":\"add_trim\",\"room\":\"R1\",\"chair_rail\":{\"height\":100}}");
    assertTrue(answer, answer.contains("Built again the chair rail " + railId));
    assertEquals(97, rail.getElevation(), 0.1f);
    int count = this.home.getFurniture().size();
    // Removed by kind, then all of them
    answer = run("{\"action\":\"remove_trim\",\"room\":\"R1\",\"kinds\":[\"crown\"]}");
    assertTrue(answer, answer.contains("Removed 1 molding of R1"));
    assertNull(getPiece("Crown molding - Dining"));
    run("{\"action\":\"remove_trim\",\"room\":\"R1\"}");
    assertEquals(count - 3, this.home.getFurniture().size());
    assertTrue(run("{\"action\":\"add_trim\",\"room\":\"R1\"}").contains("give \"chair_rail\", \"crown\", \"wainscot\" or \"baseboard\""));
    assertTrue(run("{\"action\":\"add_trim\",\"room\":\"R1\",\"crown\":{\"height\":90}}").contains("2 to 40 cm high"));
  }

  @Test
  public void testWindowTreatmentsFollowTheirWindow() {
    String answer = run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"wood_blind\",\"color\":\"#D9BE8C\",\"drop\":0.8}");
    assertTrue(answer, answer.contains("Added wood blind: "));
    HomePieceOfFurniture blind = getPiece("Wood blind - Zz window");
    assertNotNull(answer, blind);
    HomePieceOfFurniture window = (HomePieceOfFurniture)HomeItemIds.find(this.home, "F2");
    // In the room, against the window, as wide as it, hanging from its top
    assertEquals(250, blind.getX(), 0.5f);
    assertTrue("y = " + blind.getY(), blind.getY() < 400 && blind.getY() > 385);
    assertEquals(100, blind.getWidth(), 0.5f);
    assertEquals(210, blind.getElevation() + blind.getHeight(), 0.5f);
    assertEquals(0.8 * 116 + 4, blind.getHeight(), 3f);
    // Sheers let see through, and hang from a rod above the window down to the floor
    run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"sheer\"}");
    HomePieceOfFurniture sheer = getPiece("Sheer - Zz window");
    assertTrue(sheer.getProperty("assistantParts"), sheer.getProperty("assistantParts").contains("\"opacity\":0.6"));
    // A blind is closed unless asked: its slats are turned and lap over each other
    assertTrue(answer, answer.contains("Its slats are closed"));
    assertTrue(blind.getProperty("assistantParts"), blind.getProperty("assistantParts").contains("\"pitch\":-80")
        || blind.getProperty("assistantParts").contains("\"pitch\":80"));
    run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"wood_blind\",\"color\":\"#D9BE8C\",\"drop\":0.8,\"slats\":\"open\"}");
    assertFalse(blind.getProperty("assistantParts"), blind.getProperty("assistantParts").contains("\"pitch\""));
    run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"wood_blind\",\"color\":\"#D9BE8C\",\"drop\":0.8,\"tilt\":45}");
    assertTrue(blind.getProperty("assistantParts"), blind.getProperty("assistantParts").contains("\"pitch\":-45")
        || blind.getProperty("assistantParts").contains("\"pitch\":45"));
    // A key that the treatment doesn't read is refused, and nothing changes
    String partsBefore = sheer.getProperty("assistantParts");
    answer = run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"sheer\",\"tilt\":0}");
    assertTrue(answer, answer.contains("a sheer doesn't read the key [tilt]"));
    assertTrue(answer, answer.contains("Nothing was built"));
    assertEquals(partsBefore, sheer.getProperty("assistantParts"));
    answer = run("{\"action\":\"add_trim\",\"room\":\"R1\",\"crown\":{\"heigth\":10}}");
    assertTrue(answer, answer.contains("doesn't read [crown.heigth]"));
    assertEquals(1, sheer.getElevation(), 0.1f);
    assertEquals(220.5f, sheer.getElevation() + sheer.getHeight(), 0.5f);

    // The window moves and widens: both follow it and keep their ids
    String blindId = HomeItemIds.getId(blind);
    answer = run("{\"action\":\"move\",\"id\":\"F2\",\"dx\":80}");
    assertTrue(answer, answer.contains("2 moldings or window treatments were built again"));
    assertEquals(330, blind.getX(), 0.5f);
    assertEquals(330, sheer.getX(), 0.5f);
    assertEquals(blindId, HomeItemIds.getId(blind));
    run("{\"action\":\"resize\",\"id\":\"F2\",\"width\":140}");
    assertEquals(140, blind.getWidth(), 0.5f);
    // The same type again replaces it; the window deleted takes its treatments with it
    int count = this.home.getFurniture().size();
    run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"wood_blind\",\"drop\":0.2}");
    assertEquals(count, this.home.getFurniture().size());
    assertTrue(blind.getHeight() < 40);
    answer = run("{\"action\":\"delete\",\"id\":\"F2\"}");
    assertTrue(answer, answer.contains("2 were removed with their rooms or their windows"));
    assertNull(getPiece("Wood blind - Zz window"));
    assertNull(getPiece("Sheer - Zz window"));
    assertSame(null, HomeItemIds.find(this.home, "F2") == window ? window : null);
    // What isn't a window, or a type that doesn't exist
    assertTrue(run("{\"action\":\"add_window_treatment\",\"window\":\"R1\",\"type\":\"blind\"}").contains("is the id of a window or of a door"));
    assertTrue(run("{\"action\":\"add_window_treatment\",\"window\":\"F1\",\"type\":\"shutters\"}").contains("\"type\" is one of"));
  }

  @Test
  public void testOneTreatmentSpansWindowsSideBySide() {
    // A second window at the right of the first, and a higher one above them
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz window\",\"x\":370,\"y\":405,\"elevation\":90},"
        + "{\"action\":\"add_window_treatment\",\"windows\":[\"F2\",\"F3\"],\"type\":\"sheer\"}");
    int count = this.home.getFurniture().size();
    assertNotNull(answer, getPiece("Sheer - Zz window"));
    // One sheer in place of the two, from the left edge of the first window to the right edge of the last
    answer = run("{\"action\":\"add_window_treatment\",\"windows\":[\"F2\",\"F3\"],\"type\":\"sheer\",\"span\":true,"
        + "\"opacity\":0.6,\"open\":0.2,\"rod_height\":235}");
    assertTrue(answer, answer.contains("one rod above the highest of the windows given"));
    assertEquals(answer, count - 1, this.home.getFurniture().size());
    HomePieceOfFurniture sheer = getPiece("Sheer - Zz window");
    assertEquals(310, sheer.getX(), 0.5f);
    // The rod goes 15 cm past the windows at each side
    assertEquals(250, sheer.getWidth(), 0.5f);
    assertEquals(237.5f, sheer.getElevation() + sheer.getHeight(), 0.5f);
    String parts = sheer.getProperty("assistantParts");
    // A rod and a panel at each side
    assertEquals(parts, 3, parts.split("\"shape\"").length - 1);
    // It follows its windows, and goes on with the one that is left
    run("{\"action\":\"move\",\"id\":\"F3\",\"dx\":20}");
    assertEquals(320, sheer.getX(), 0.5f);
    assertEquals(270, sheer.getWidth(), 0.5f);
    run("{\"action\":\"delete\",\"id\":\"F3\"}");
    assertEquals(250, sheer.getX(), 0.5f);
    assertEquals(130, sheer.getWidth(), 0.5f);
    // Windows that aren't side by side in a wall
    answer = run("{\"action\":\"add_window_treatment\",\"windows\":[\"F2\",\"F1\"],\"type\":\"curtain\",\"span\":true}");
    assertTrue(answer, answer.contains("isn't in line with F2"));
  }

  @Test
  public void testWindowKeptInTheLevelUnderItsOwn() {
    HomePieceOfFurniture window = (HomePieceOfFurniture)HomeItemIds.find(this.home, "F2");
    Level ground = this.home.getLevels().isEmpty() ? null : this.home.getLevels().get(0);
    window.setElevation(350);
    // Above the ceiling with no level there: nothing is built, and the answer tells why
    String answer = run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"curtain\"}");
    assertTrue(answer, answer.contains("above its ceiling at 250 cm"));
    assertNull(getPiece("Curtain - Zz window"));

    run("{\"action\":\"add_level\",\"name\":\"Upper\"}");
    ground = this.home.getLevels().get(0);
    Level upper = this.home.getLevels().get(1);
    assertSame(ground, window.getLevel());
    this.home.setSelectedLevel(upper);
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Bedroom\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,\"thickness\":10,\"height\":250}");
    float aboveUpperFloor = ground.getElevation() + 350 - upper.getElevation();
    assertTrue("The window is in the upper level: " + aboveUpperFloor, aboveUpperFloor > 20 && aboveUpperFloor < 120);

    // The check tells it, with the command that moves it
    answer = run("{\"action\":\"check_home\"}");
    assertTrue(answer, answer.contains("belongs to the level \"Upper\""));
    assertTrue(answer, answer.contains("\"action\":\"move_to_level\",\"id\":\"F2\",\"level\":\"Upper\""));

    // The curtain hangs where the window is seen, down to the floor of the upper level
    answer = run("{\"action\":\"add_window_treatment\",\"window\":\"F2\",\"type\":\"curtain\"}");
    HomePieceOfFurniture curtain = getPiece("Curtain - Zz window");
    assertNotNull(answer, curtain);
    float curtainBottom = curtain.getLevel().getElevation() + curtain.getElevation();
    assertEquals(upper.getElevation() + 1, curtainBottom, 1.5f);
    assertTrue("Above the window: " + curtain.getHeight(), curtainBottom + curtain.getHeight() > ground.getElevation() + 350 + 120);
    assertTrue("y = " + curtain.getY(), curtain.getY() < 400 && curtain.getY() > 380);

    // Moved to the level it is seen in, the window stays at its height above the ground
    answer = run("{\"action\":\"move_to_level\",\"id\":\"F2\",\"level\":\"Upper\"}");
    assertSame(upper, window.getLevel());
    assertEquals(aboveUpperFloor, window.getElevation(), 0.01f);
    assertTrue(answer, answer.contains("same height above the ground"));
    this.homeController.undo();
    assertSame(ground, window.getLevel());
    assertEquals(350, window.getElevation(), 0.01f);
    // Or keeps its elevation when asked
    answer = run("{\"action\":\"move_to_level\",\"id\":\"F2\",\"level\":\"Upper\",\"keep\":\"relative\"}");
    assertSame(upper, window.getLevel());
    assertEquals(350, window.getElevation(), 0.01f);
    assertTrue(answer, answer.contains("same elevation above its floor"));
    answer = run("{\"action\":\"move_to_level\",\"id\":\"F2\",\"level\":\"" + ground.getName() + "\",\"keep\":\"absolute\"}");
    assertEquals(upper.getElevation() + 350 - ground.getElevation(), window.getElevation(), 0.01f);
    answer = run("{\"action\":\"move_to_level\",\"id\":\"F2\",\"level\":\"Upper\",\"keep\":\"height\"}");
    assertTrue(answer, answer.contains("\"keep\" is \"absolute\""));
    assertSame(ground, window.getLevel());
  }

  @Test
  public void testBaseboardsStopAtTheDoors() {
    String answer = run("{\"action\":\"add_trim\",\"room\":\"R1\",\"baseboard\":true}");
    assertTrue(answer, answer.contains("Added the baseboard "));
    HomePieceOfFurniture baseboard = getPiece("Baseboard - Dining");
    assertNotNull(answer, baseboard);
    // At the foot of the four walls, 10 cm high
    assertEquals(0, baseboard.getElevation(), 0.01f);
    assertEquals(10, baseboard.getHeight(), 0.1f);
    assertEquals(500, baseboard.getWidth(), 0.5f);
    assertEquals(400, baseboard.getDepth(), 0.5f);
    // Cut at the door and not at the window above it: 5 runs, each with the 3 steps of a colonial profile
    String parts = baseboard.getProperty("assistantParts");
    assertEquals(15, parts.split("\\{\"shape\"").length - 1);
    // It stops at the door 90 cm wide at x 250, and is 1.5 cm deep
    assertTrue(parts, parts.contains("[204,0]") && parts.contains("[204,1.5]") && parts.contains("[296,0]"));
    // A square one is one bar a run
    answer = run("{\"action\":\"modify_room\",\"id\":\"R1\",\"baseboard\":{\"height\":12,\"depth\":2,\"profile\":\"square\",\"color\":\"#FFFFFF\"}}");
    assertTrue(answer, answer.contains("Built again the baseboard "));
    assertSame(baseboard, getPiece("Baseboard - Dining"));
    assertEquals(12, baseboard.getHeight(), 0.1f);
    assertEquals(5, baseboard.getProperty("assistantParts").split("\\{\"shape\"").length - 1);
    answer = run("{\"action\":\"add_trim\",\"room\":\"R1\",\"baseboard\":{\"profile\":\"wavy\"}}");
    assertTrue(answer, answer.contains("the \"profile\" of a baseboard is one of [colonial, square, ogee]"));
    run("{\"action\":\"remove_trim\",\"room\":\"R1\"}");
    assertNull(getPiece("Baseboard - Dining"));

    // Every indoor room at once
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Hall\",\"x\":510,\"y\":0,\"width\":200,\"depth\":400,\"thickness\":10,\"height\":250}");
    answer = run("{\"action\":\"add_trim\",\"room\":\"all\",\"baseboard\":true}");
    assertTrue(answer, answer.contains("Moldings of 2 rooms [baseboard]: R1, R2"));
    assertNotNull(getPiece("Baseboard - Dining"));
    assertNotNull(getPiece("Baseboard - Hall"));
    answer = run("{\"action\":\"add_trim\",\"room\":\"all\",\"level\":\"Nowhere\",\"baseboard\":true}");
    assertTrue(answer, answer.contains("there is no level \"Nowhere\""));
  }

  @Test
  public void testDoorsGetPanelsAndGoToTheLevelOfTheirWall() {
    run("{\"action\":\"add_level\",\"name\":\"Upper\"}");
    Level ground = this.home.getLevels().get(0);
    Level upper = this.home.getLevels().get(1);
    this.home.setSelectedLevel(upper);
    // In a wall of the level under the selected one: it goes to the level of that wall
    String answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":505,\"y\":200,\"angle\":90}");
    HomePieceOfFurniture door = getPiece("Zz swing door");
    assertSame(answer, ground, door.getLevel());
    assertTrue(answer, answer.contains("in the wall at that place on the level \"" + ground.getName() + "\" (not the selected one)"));
    assertSame(upper, this.home.getSelectedLevel());
    // No wall there
    answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":3000,\"y\":3000,\"display_name\":\"Zz lost\"}");
    assertTrue(answer, answer.contains("no wall is at 3000, 3000 on any level: it cuts no opening"));
    assertSame(upper, getPiece("Zz lost").getLevel());
    // A level named wins
    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":505,\"y\":100,\"level\":\"Upper\",\"display_name\":\"Zz up\"}");
    assertSame(upper, getPiece("Zz up").getLevel());

    // Six panels and a knob: the door keeps its size, its sash and what it is
    Content model = door.getModel();
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"panels\":\"six\","
        + "\"hardware\":\"knob\",\"hardware_color\":\"#C9A24A\"}");
    assertTrue(answer, answer.contains("door style"));
    assertTrue(answer, answer.contains("is a six-panel door #F4F2EC with a knob #C9A24A and its casing"));
    assertTrue(door.isDoorOrWindow());
    assertTrue(door.getModel() != model);
    assertEquals(91.5f, door.getWidth(), 0.01f);
    assertEquals(14.5f, door.getDepth(), 0.01f);
    assertEquals(208.5f, door.getHeight(), 0.01f);
    assertEquals(1, ((com.eteks.sweethome3d.model.HomeDoorOrWindow)door).getSashes().length);
    assertSame(ground, door.getLevel());
    String style = door.getProperty("assistantDoorStyle");
    assertTrue(style, style.contains("\"panels\":\"six\"") && style.contains("#C9A24A"));
    // Its color is the one of its leaf, and the rest of its style stays
    Content styled = door.getModel();
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"color\":\"#335577\"}");
    assertTrue(answer, answer.contains("a six-panel door #335577 with a knob #C9A24A"));
    assertNull(door.getColor());
    assertTrue(door.getModel() != styled);
    // A door without a leaf that swings, and a value that isn't a style
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(getPiece("Zz up")) + "\"],\"panels\":\"six\"}");
    assertTrue(answer, answer.contains("isn't a door with a leaf that swings"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + HomeItemIds.getId(door) + "\"],\"panels\":\"nine\"}");
    assertTrue(answer, answer.contains("\"panels\" is one of [six, four, two, shaker, flush]"));
    assertTrue(door.getProperty("assistantDoorStyle").contains("\"panels\":\"six\""));
    // Added with its style
    answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz swing door\",\"x\":250,\"y\":-5,\"level\":\"" + ground.getName()
        + "\",\"panels\":\"shaker\",\"hardware\":\"lever\",\"casing\":false,\"display_name\":\"Zz shaker\"}");
    assertTrue(answer, answer.contains("is a shaker door #F4F2EC with a lever #C9A24A, without casing"));
    assertNotNull(getPiece("Zz shaker").getProperty("assistantDoorStyle"));
  }

  @Test
  public void testSlidingPocketBarnAndBifoldDoors() {
    // The door of the north wall, 10 cm thick on the line y = -5: 90 x 12 x 205 cm, without a leaf that swings
    HomePieceOfFurniture door = getPiece("Zz door");
    com.eteks.sweethome3d.model.HomeDoorOrWindow opening = (com.eteks.sweethome3d.model.HomeDoorOrWindow)door;
    String id = HomeItemIds.getId(door);
    String answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"panels\":\"six\"}");
    assertTrue(answer, answer.contains("give it a \"type\" (sliding, pocket, barn, bifold)"));
    // Sliding: fitted to its wall, with the boards of its casing at both faces
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"sliding\",\"open\":0.5}");
    assertTrue(answer, answer.contains("is a flush sliding door #F4F2EC, 50 % open with a pull #C9A24A and its casing, 90 x 13 x 205 cm"));
    assertEquals(13, door.getDepth(), 0.01f);
    assertEquals(250, door.getX(), 0.01f);
    assertEquals(-5, door.getY(), 0.01f);
    assertEquals(10 / 13f, opening.getWallThickness(), 0.001f);
    assertEquals(1.5f / 13, opening.getWallDistance(), 0.001f);
    assertEquals(0, opening.getSashes().length);
    assertTrue(door.isDoorOrWindow());
    // Glazed, with 3 leaves
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"glass\":true,\"leaves\":3}");
    assertTrue(answer, answer.contains("a glazed sliding door #F4F2EC of 3 leaves"));
    assertTrue(door.getProperty("assistantDoorStyle").contains("\"glass\":true"));
    run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"glass\":false}");

    // A barn door is as wide as its opening and its leaf beside it, with its rail above: its opening stays where it was
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"barn\",\"panels\":\"two\",\"open\":0}");
    assertTrue(answer, answer.contains("is a two-panel barn door #F4F2EC with a pull #2B2B2B, 186 x 18.2 x 217 cm"));
    assertTrue(answer, answer.contains("its opening is 90 cm wide and 205 cm high"));
    assertEquals(186, door.getWidth(), 0.01f);
    assertEquals(217, door.getHeight(), 0.01f);
    assertEquals(250 - 45, door.getX(), 0.01f);
    assertEquals(90 / 186f, opening.getWallWidth(), 0.001f);
    assertEquals(93 / 186f, opening.getWallLeft(), 0.001f);
    assertEquals(12 / 217f, opening.getWallTop(), 0.001f);
    assertEquals(205 / 217f, opening.getWallHeight(), 0.001f);
    // Its leaf is at the front of the wall: 0.2 cm behind it, 8 cm in front
    assertEquals(-5 + 3.9f, door.getY(), 0.01f);
    // A baseboard stops at its opening, not at its leaf
    run("{\"action\":\"add_trim\",\"room\":\"R1\",\"baseboard\":{\"profile\":\"square\"}}");
    String baseboard = getPiece("Baseboard - Dining").getProperty("assistantParts");
    assertTrue(baseboard, baseboard.contains("[204,0]") && baseboard.contains("[296,0]"));
    // To the other side
    run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"side\":\"right\"}");
    assertEquals(250 + 45, door.getX(), 0.01f);
    assertEquals(3 / 186f, opening.getWallLeft(), 0.001f);

    // A pocket door has the size of its opening again
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"pocket\",\"open\":0.5}");
    assertTrue(answer, answer.contains("a two-panel pocket door"));
    assertEquals(90, door.getWidth(), 0.01f);
    assertEquals(205, door.getHeight(), 0.01f);
    assertEquals(250, door.getX(), 0.01f);
    assertEquals(-5, door.getY(), 0.01f);
    assertEquals(1, opening.getWallWidth(), 0.001f);

    // The leaves of a bifold door come out of the wall as they fold
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"bifold\",\"open\":1}");
    assertTrue(answer, answer.contains("bifold door"));
    assertTrue(String.valueOf(door.getDepth()), door.getDepth() > 40);
    run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"open\":0}");
    assertEquals(13, door.getDepth(), 0.01f);
    assertEquals(-5, door.getY(), 0.01f);

    // A door that swings again, with a leaf
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"swing\",\"panels\":\"six\"}");
    assertTrue(answer, answer.contains("a six-panel door"));
    assertEquals(1, opening.getSashes().length);
    assertEquals(90, door.getWidth(), 0.01f);
    // What a type doesn't take
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"open\":0.5}");
    assertTrue(answer, answer.contains("\"open\" shows a sliding, pocket, barn or bifold door open"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"revolving\"}");
    assertTrue(answer, answer.contains("the \"type\" of a door is one of [swing, sliding, pocket, barn, bifold]"));
    answer = run("{\"action\":\"modify_furniture\",\"ids\":[\"" + id + "\"],\"type\":\"bifold\",\"leaves\":3}");
    assertTrue(answer, answer.contains("\"leaves\" is 2, 3 or 4 for a sliding door and 2 or 4 for a bifold door"));
    // Added with its type
    answer = run("{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":-5,\"type\":\"pocket\",\"display_name\":\"Zz pocket\"}");
    assertTrue(answer, answer.contains("is a flush pocket door"));
    assertEquals(13, getPiece("Zz pocket").getDepth(), 0.01f);
  }

  @Test
  public void testPiecesGoToTheLevelAsked() {
    run("{\"action\":\"add_level\",\"name\":\"Upper\"}");
    Level ground = this.home.getLevels().get(0);
    Level upper = this.home.getLevels().get(1);
    this.home.setSelectedLevel(upper);
    String parts = "\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,\"width\":60,\"depth\":40,\"height\":70,\"color\":\"#806040\"}]";
    // Named
    String answer = run("{\"action\":\"create_furniture\",\"name\":\"Zz stool\",\"x\":3000,\"y\":3000,\"level\":\"" + ground.getName() + "\"," + parts + "}");
    assertSame(ground, getPiece("Zz stool").getLevel());
    assertTrue(answer, answer.contains("on the level \"" + ground.getName() + "\" (not the selected one)"));
    assertSame("The selected level didn't change", upper, this.home.getSelectedLevel());
    // In a room of one other level only: that level, and the answer says so
    answer = run("{\"action\":\"create_furniture\",\"name\":\"Zz bench\",\"x\":250,\"y\":200," + parts + "}");
    assertSame(ground, getPiece("Zz bench").getLevel());
    assertTrue(answer, answer.contains("(not the selected one)"));
    // Nowhere in a room: the selected level
    run("{\"action\":\"create_furniture\",\"name\":\"Zz box\",\"x\":3000,\"y\":3000," + parts + "}");
    assertSame(upper, getPiece("Zz box").getLevel());
    // A level that doesn't exist
    answer = run("{\"action\":\"create_furniture\",\"name\":\"Zz lost\",\"x\":0,\"y\":0,\"level\":\"Cellar\"," + parts + "}");
    assertTrue(answer, answer.contains("there is no level \"Cellar\""));
    assertNull(getPiece("Zz lost"));
    // Copies sent to another level
    run("{\"action\":\"duplicate\",\"id\":\"" + HomeItemIds.getId(getPiece("Zz box")) + "\",\"dx\":100,\"level\":\"" + ground.getName() + "\"}");
    int onGround = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if ("Zz box".equals(piece.getName()) && piece.getLevel() == ground) {
        onGround++;
      }
    }
    assertEquals(1, onGround);
    // A part that lets see through it
    run("{\"action\":\"create_furniture\",\"name\":\"Zz veil\",\"x\":3000,\"y\":3200,\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,"
        + "\"width\":100,\"depth\":2,\"height\":200,\"color\":\"#FFFFFF\",\"opacity\":0.35}]}");
    assertNotNull(getPiece("Zz veil"));
    answer = run("{\"action\":\"create_furniture\",\"name\":\"Zz ghost\",\"x\":3000,\"y\":3400,\"parts\":[{\"shape\":\"box\",\"x\":0,\"y\":0,\"z\":0,"
        + "\"width\":100,\"depth\":2,\"height\":200,\"color\":\"#FFFFFF\",\"opacity\":7}]}");
    assertTrue(answer, answer.contains("\"opacity\" of a part is between 0.05"));
  }
}

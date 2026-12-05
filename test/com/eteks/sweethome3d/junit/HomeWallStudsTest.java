/*
 * HomeWallStudsTest.java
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.HomeFileRecorder;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeAssistantContext;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * Tests the studs of walls: the members a layout gives, the commands that store it with their undo,
 * the file of a home that keeps it, and what uses it - the snap of devices, the framing estimate,
 * the framing of the 3D pictures and the elevation of a wall.
 */
public class HomeWallStudsTest {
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
    Content dummy = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    // A door of 90 x 205 cm, and a window of 120 x 110 cm
    this.preferences.getFurnitureCatalog().add(new com.eteks.sweethome3d.model.FurnitureCategory("Test openings"),
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow(null, "Zz door", null, dummy, dummy, 90, 10, 205, 0, true,
            1, 0, new com.eteks.sweethome3d.model.Sash [] {new com.eteks.sweethome3d.model.Sash(0.05f, 0.5f, 0.9f, 0, 1.5f)},
            null, null, true, null, null));
    this.preferences.getFurnitureCatalog().add(new com.eteks.sweethome3d.model.FurnitureCategory("Test openings"),
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow(null, "Zz window", null, dummy, dummy, 120, 10, 110, 90, true,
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

  private String id(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  /**
   * Adds a wall of 4 m along x, 10 cm thick and 250 cm high, and returns it.
   */
  private Wall addWall() {
    run("{\"action\":\"add_wall\",\"x1\":0,\"y1\":0,\"x2\":400,\"y2\":0,\"thickness\":10,\"height\":250}");
    return new ArrayList<Wall>(this.home.getWalls()).get(this.home.getWalls().size() - 1);
  }

  private List<Double> studs(Wall wall) {
    return HomeWallStuds.getStudPositions(HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING));
  }

  private static void assertPositions(String message, double [] expected, List<Double> positions) {
    assertEquals(message + " " + positions, expected.length, positions.size());
    for (int i = 0; i < expected.length; i++) {
      assertEquals(message + " " + positions, expected [i], positions.get(i).doubleValue(), 0.02);
    }
  }

  private static int count(List<HomeWallStuds.Member> members, HomeWallStuds.Kind kind) {
    int count = 0;
    for (HomeWallStuds.Member member : members) {
      if (member.getKind() == kind) {
        count++;
      }
    }
    return count;
  }

  /**
   * A wall without layout has the regular studs, assumed; a layout changes their spacing, their first
   * one and the end they are counted from.
   */
  @Test
  public void testRegularLayoutAndOffsetFromTheOtherEnd() {
    Wall wall = addWall();
    assertNull(HomeWallStuds.getLayout(wall));
    // 1.9 + k x 40.64 up to 367.66, and the stud of the end at 398.1
    assertPositions("Regular", new double [] {1.9, 42.54, 83.18, 123.82, 164.46, 205.1, 245.74, 286.38, 327.02, 367.66, 398.1}, studs(wall));
    List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING);
    assertEquals(1, count(members, HomeWallStuds.Kind.BOTTOM_PLATE));
    assertEquals(1, count(members, HomeWallStuds.Kind.TOP_PLATE));
    assertEquals(2, count(members, HomeWallStuds.Kind.END_STUD));
    for (HomeWallStuds.Member member : members) {
      assertFalse("Assumed", member.isAsBuilt());
      if (member.isFullStud()) {
        assertEquals(3.8, member.getBottom(), 1E-6);
        assertEquals(250 - 7.6, member.getTop(), 1E-6);
        assertEquals(3.8, member.getEnd() - member.getStart(), 1E-6);
      }
    }

    // 24 in on center, the first stud 30 cm from the end of the wall
    HomeWallStuds.Layout layout = new HomeWallStuds.Layout();
    layout.setSpacing(60.96);
    layout.setOffset(30);
    layout.setFromEnd(true);
    layout.setAsBuilt(true);
    layout.setSize("2x6");
    HomeWallStuds.setLayout(wall, layout);
    // From the end: 30, 90.96, 151.92, 212.88, 273.84, 334.8, 395.76 -> from the start 370, 309.04, ...
    // and the last one, 4.24 cm from the start, is the stud of that end of the wall
    assertPositions("From the end", new double [] {1.9, 65.2, 126.16, 187.12, 248.08, 309.04, 370, 398.1}, studs(wall));
    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      assertTrue("As built", member.isAsBuilt());
    }
    // A stud of 2x6 is no deeper than the wall lets it be
    assertEquals(7.5, HomeWallStuds.getDepth(wall, layout), 1E-6);
    wall.setThickness(20);
    assertEquals(14, HomeWallStuds.getDepth(wall, layout), 1E-6);
    HomeWallStuds.Layout stored = HomeWallStuds.getLayout(wall);
    assertEquals(60.96, stored.getSpacing(), 1E-6);
    assertEquals(30, stored.getOffset(), 1E-6);
    assertTrue(stored.isFromEnd());
    assertTrue(stored.isAsBuilt());
    assertEquals("2x6", stored.getSize());

    // A round wall has no studs
    wall.setArcExtent((float)Math.PI / 3);
    assertTrue(HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING).isEmpty());
    assertFalse(HomeWallStuds.isFramed(this.home, wall));
  }

  /**
   * The studs given one by one replace the regular ones, and studs are added to and removed from a regular layout.
   */
  @Test
  public void testExplicitAddedAndRemovedStuds() {
    Wall wall = addWall();
    HomeWallStuds.Layout layout = new HomeWallStuds.Layout();
    layout.setStuds(Arrays.asList(Double.valueOf(93.3), Double.valueOf(12.0), Double.valueOf(52.6), Double.valueOf(900.0)));
    HomeWallStuds.setLayout(wall, layout);
    // The studs measured, with the ones of the ends of the wall; the one past its end is left out
    assertPositions("Explicit", new double [] {1.9, 12, 52.6, 93.3, 398.1}, studs(wall));
    List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING);
    for (HomeWallStuds.Member member : members) {
      if (member.getKind() == HomeWallStuds.Kind.STUD) {
        assertTrue("A measured stud is as built", member.isAsBuilt());
        assertEquals(HomeWallStuds.Source.EXPLICIT, member.getSource());
        assertTrue(member.isEditable());
      } else if (member.getKind() == HomeWallStuds.Kind.END_STUD) {
        assertFalse("The end studs are assumed", member.isAsBuilt());
        assertFalse(member.isEditable());
      }
    }

    // Added and removed on top of the regular layout
    layout = new HomeWallStuds.Layout();
    layout.setAdded(Arrays.asList(Double.valueOf(100.0)));
    layout.setRemoved(Arrays.asList(Double.valueOf(83.0), Double.valueOf(205.1)));
    HomeWallStuds.setLayout(wall, layout);
    assertPositions("Added and removed", new double [] {1.9, 42.54, 100, 123.82, 164.46, 245.74, 286.38, 327.02, 367.66, 398.1}, studs(wall));
    HomeWallStuds.Member added = HomeWallStuds.getStudAt(HomeWallStuds.getMembers(this.home, wall, 40.64), 100, 0.1);
    assertTrue(added.isAsBuilt());
    assertEquals(HomeWallStuds.Source.ADDED, added.getSource());

    // The changes of a layout: a stud removed, a regular one brought back, one added
    HomeWallStuds.Layout changed = HomeWallStuds.removeStud(layout, 400, 100.4, 2.5);
    assertTrue(changed.getAdded().isEmpty());
    changed = HomeWallStuds.removeStud(changed, 400, 164, 2.5);
    assertEquals(3, changed.getRemoved().size());
    assertNull("No stud there", HomeWallStuds.removeStud(changed, 400, 20, 2.5));
    changed = HomeWallStuds.addStud(changed, 400, 164.46);
    assertEquals("The regular stud is back", 2, changed.getRemoved().size());
    assertNull("A stud is there already", HomeWallStuds.addStud(changed, 400, 42.6));
    changed = HomeWallStuds.addStud(changed, 400, 300);
    assertEquals(Arrays.asList(Double.valueOf(300)), changed.getAdded());

    // Measured from the other end, the studs given one by one stay where they are
    layout = new HomeWallStuds.Layout();
    layout.setStuds(Arrays.asList(Double.valueOf(12.0), Double.valueOf(52.6)));
    layout.setFromEnd(true, 400);
    assertEquals(Arrays.asList(Double.valueOf(347.4), Double.valueOf(388)), layout.getStuds());
    HomeWallStuds.setLayout(wall, layout);
    assertPositions("Mirrored", new double [] {1.9, 12, 52.6, 398.1}, studs(wall));
  }

  /**
   * A door and a window bring king studs, a header and a sill, cut the studs over them in cripples and
   * the bottom plate at the door; blocks go between studs.
   */
  @Test
  public void testOpeningsAndBlocking() {
    Wall wall = addWall();
    // A door from 55 to 145 cm, and a window from 240 to 360 cm, 90 to 200 cm high
    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":0},"
        + "{\"action\":\"add_door_or_window\",\"name\":\"Zz window\",\"x\":300,\"y\":0}");
    assertEquals(2, this.home.getFurniture().size());
    List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING);
    // King studs at 53.1, 146.9, 238.1 and 361.9; no stud as high as the wall in the openings
    List<Double> kings = new ArrayList<Double>();
    for (HomeWallStuds.Member member : members) {
      if (member.getKind() == HomeWallStuds.Kind.KING_STUD) {
        kings.add(Double.valueOf(member.getPosition()));
      } else if (member.isFullStud()) {
        assertFalse("In an opening: " + member.getPosition(),
            member.getPosition() > 55 && member.getPosition() < 145 || member.getPosition() > 240 && member.getPosition() < 360);
      }
    }
    assertPositions("Kings", new double [] {53.1, 146.9, 238.1, 361.9}, kings);
    assertEquals(2, count(members, HomeWallStuds.Kind.HEADER));
    assertEquals("A sill under the window only", 1, count(members, HomeWallStuds.Kind.SILL));
    assertEquals("The plate is cut at the door", 2, count(members, HomeWallStuds.Kind.BOTTOM_PLATE));
    assertTrue("Cripples over the door and around the window", count(members, HomeWallStuds.Kind.CRIPPLE) >= 4);
    for (HomeWallStuds.Member member : members) {
      if (member.getKind() == HomeWallStuds.Kind.HEADER && member.getStart() < 100) {
        assertEquals(55, member.getStart(), 0.01);
        assertEquals(145, member.getEnd(), 0.01);
        assertEquals(205, member.getBottom(), 0.01);
        assertEquals(219, member.getTop(), 0.01);
      } else if (member.getKind() == HomeWallStuds.Kind.SILL) {
        assertEquals(90, member.getTop(), 0.01);
      } else if (member.getKind() == HomeWallStuds.Kind.CRIPPLE && member.getPosition() < 150) {
        assertEquals("Over the header of the door", 219, member.getBottom(), 0.01);
      }
    }

    // A stud measured beside the door is its king stud, where it was measured
    HomeWallStuds.Layout layout = new HomeWallStuds.Layout();
    layout.setAdded(Arrays.asList(Double.valueOf(51.5)));
    layout.setBlocking(Arrays.asList(new double [] {164.46, 205.1, 120}));
    HomeWallStuds.setLayout(wall, layout);
    members = HomeWallStuds.getMembers(this.home, wall, HomeWallStuds.DEFAULT_SPACING);
    HomeWallStuds.Member king = HomeWallStuds.getStudAt(members, 51.5, 0.1);
    assertNotNull(king);
    assertEquals(HomeWallStuds.Kind.KING_STUD, king.getKind());
    assertTrue(king.isAsBuilt());
    assertNull("No other king stud at that side", HomeWallStuds.getStudAt(members, 53.1, 0.1));
    assertEquals(1, count(members, HomeWallStuds.Kind.BLOCKING));
    for (HomeWallStuds.Member member : members) {
      if (member.getKind() == HomeWallStuds.Kind.BLOCKING) {
        assertEquals(164.46, member.getStart(), 0.01);
        assertEquals(205.1, member.getEnd(), 0.01);
        assertEquals(120, (member.getBottom() + member.getTop()) / 2, 0.01);
      }
    }
    HomeWallStuds.Layout stored = HomeWallStuds.getLayout(wall);
    assertEquals(1, stored.getBlocking().size());
    assertEquals(120, stored.getBlocking().get(0) [2], 1E-6);
  }

  /**
   * The cache computes the members of a wall once, and again when the wall, its layout or its openings change.
   */
  @Test
  public void testCacheFollowsTheWallsAndTheirOpenings() {
    Wall wall = addWall();
    run("{\"action\":\"add_wall\",\"x1\":0,\"y1\":300,\"x2\":400,\"y2\":300,\"thickness\":10,\"height\":250}");
    HomeWallStuds.Cache cache = new HomeWallStuds.Cache(this.home);
    cache.update();
    assertEquals(2, cache.getComputedCount());
    assertEquals(11, HomeWallStuds.getStudCount(cache.getMembers(wall)));
    List<HomeWallStuds.Member> members = cache.getMembers(wall);
    cache.update();
    cache.update();
    assertEquals("Nothing changed", 2, cache.getComputedCount());
    assertTrue(members == cache.getMembers(wall));
    int version = cache.getVersion(wall);

    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"spacing\":60.96}");
    cache.update();
    assertEquals(3, cache.getComputedCount());
    assertEquals(8, HomeWallStuds.getStudCount(cache.getMembers(wall)));
    assertTrue(cache.getVersion(wall) != version);

    run("{\"action\":\"add_door_or_window\",\"name\":\"Zz door\",\"x\":100,\"y\":0}");
    cache.update();
    assertEquals("Only the wall of the door", 4, cache.getComputedCount());
    this.home.getFurniture().get(0).setX(250);
    cache.update();
    assertEquals(5, cache.getComputedCount());
    wall.setXEnd(500);
    cache.update();
    assertEquals(6, cache.getComputedCount());
    assertEquals(498.1, cache.getMembers(wall).get(cache.getMembers(wall).size() - 2).getPosition(), 400);
  }

  /**
   * set_wall_studs stores a layout, list_wall_studs and describe_item tell it, and undo puts the old one back.
   */
  @Test
  public void testCommandsStoreListAndUndo() {
    Wall wall = addWall();
    String summary = run("{\"action\":\"list_wall_studs\"}");
    assertTrue(summary, summary.contains("No wall has a stored layout of studs"));
    summary = run("{\"action\":\"list_wall_studs\",\"all\":true}");
    assertTrue(summary, summary.contains(id(wall) + ", 400 cm long: studs assumed, 2x4 every 40.6 cm"));
    assertTrue(summary, summary.contains("11 studs at 1.9, 42.5, 83.2"));

    summary = run("{\"action\":\"set_wall_studs\",\"ids\":[\"" + id(wall) + "\"],\"spacing\":24,\"offset\":12,\"unit\":\"in\","
        + "\"from\":\"end\",\"size\":\"2x6\",\"status\":\"as_built\",\"source\":\"stud finder\"}");
    assertTrue(summary, summary.contains("Stored the studs of 1 wall"));
    assertTrue(summary, summary.contains(id(wall) + ": studs as built, 2x6, every 61 cm, the first one 30.5 cm from its end: "));
    assertTrue(summary, summary.contains("(stud finder)"));
    assertTrue(summary, summary.contains("set_plan_preset"));
    HomeWallStuds.Layout layout = HomeWallStuds.getLayout(wall);
    assertEquals(60.96, layout.getSpacing(), 1E-6);
    assertEquals(30.48, layout.getOffset(), 1E-6);
    assertTrue(layout.isFromEnd());
    assertTrue(layout.isAsBuilt());
    assertEquals("stud finder", layout.getSource());
    String firstLayout = wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    assertNotNull(firstLayout);

    // Studs added, removed, and a block, in one more command
    summary = run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"add\":[100],\"remove\":[30.5, 250],"
        + "\"blocking\":[{\"from\":91.4,\"to\":152.4,\"height\":120}]}");
    assertTrue(summary, summary.contains("has no stud to remove at 250 cm"));
    assertTrue(summary, summary.contains("1 block"));
    layout = HomeWallStuds.getLayout(wall);
    assertEquals(Arrays.asList(Double.valueOf(100)), layout.getAdded());
    assertEquals(Arrays.asList(Double.valueOf(30.48)), layout.getRemoved());
    assertEquals(1, layout.getBlocking().size());
    assertTrue(studs(wall).toString(), studs(wall).contains(Double.valueOf(300)));

    summary = run("{\"action\":\"list_wall_studs\"}");
    assertTrue(summary, summary.contains("Studs of 1 wall with a stored layout"));
    assertTrue(summary, summary.contains(id(wall) + ", 400 cm long: studs as built, 2x6"));
    summary = run("{\"action\":\"describe_item\",\"id\":\"" + id(wall) + "\"}");
    assertTrue(summary, summary.contains("studs as built, 2x6, every 61 cm"));
    assertFalse("Not as a raw property: " + summary, summary.contains("wallStuds="));
    String context = HomeAssistantContext.describeHome(this.home);
    assertTrue(context, context.contains("studs as built"));

    // Undo puts the first layout back, then no layout
    this.homeController.undo();
    assertEquals(firstLayout, wall.getProperty(HomeWallStuds.STUDS_PROPERTY));
    this.homeController.undo();
    assertNull(wall.getProperty(HomeWallStuds.STUDS_PROPERTY));
    this.homeController.redo();
    assertEquals(firstLayout, wall.getProperty(HomeWallStuds.STUDS_PROPERTY));

    // A wall measured stud by stud, then forgotten
    summary = run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"from\":\"start\",\"studs\":[12,52.6,93.3]}");
    assertTrue(summary, summary.contains("measured one by one from its start: 5 studs at 1.9, 12, 52.6, 93.3, 398.1"));
    summary = run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"reset\":true}");
    assertTrue(summary, summary.contains("Forgot the layout of the studs of 1 wall"));
    assertNull(wall.getProperty(HomeWallStuds.STUDS_PROPERTY));

    // What is refused
    summary = run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"spacing\":3}");
    assertTrue(summary, summary.contains("\"spacing\" goes from 10 to 200 cm"));
    summary = run("{\"action\":\"set_wall_studs\",\"spacing\":40}");
    assertTrue(summary, summary.contains("give the walls"));
    summary = run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\"}");
    assertTrue(summary, summary.contains("give what changes"));
    wall.setArcExtent((float)Math.PI / 3);
    summary = run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"spacing\":40}");
    assertTrue(summary, summary.contains("a round wall or a wall too small isn't framed"));
    assertNull(wall.getProperty(HomeWallStuds.STUDS_PROPERTY));
  }

  /**
   * The parts of a wall that is cut keep the studs that stand in them, where they are.
   */
  @Test
  public void testSplitWallKeepsTheStudsWhereTheyAre() {
    Wall wall = addWall();
    // Regular studs as built, one measured 100 cm from the start and one 350 cm from it, and a block across the cut
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"status\":\"as_built\",\"add\":[100,350],"
        + "\"blocking\":[{\"from\":164.46,\"to\":245.74,\"height\":120}]}");
    List<Double> before = studs(wall);
    String stored = wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    String summary = run("{\"action\":\"split_wall\",\"id\":\"" + id(wall) + "\",\"at_distance\":185}");
    assertEquals(summary, 2, this.home.getWalls().size());
    List<Wall> parts = new ArrayList<Wall>(this.home.getWalls());
    Wall first = parts.get(0).getXStart() < 100 ? parts.get(0) : parts.get(1);
    Wall second = first == parts.get(0) ? parts.get(1) : parts.get(0);
    assertEquals(185, first.getLength(), 0.01);
    assertEquals(215, second.getLength(), 0.01);
    List<Double> after = new ArrayList<Double>(studs(first));
    for (Double position : studs(second)) {
      after.add(Double.valueOf(position.doubleValue() + 185));
    }
    // Every stud is still there, with the ones of the two new ends
    for (Double position : before) {
      boolean found = false;
      for (Double value : after) {
        found |= Math.abs(value.doubleValue() - position.doubleValue()) < 0.02;
      }
      assertTrue(position + " in " + after, found);
    }
    assertEquals(before.size() + 2, after.size());
    assertEquals(Arrays.asList(Double.valueOf(100)), HomeWallStuds.getLayout(first).getAdded());
    assertEquals(Arrays.asList(Double.valueOf(165)), HomeWallStuds.getLayout(second).getAdded());
    // The regular stud that was 205.1 cm from the start of the wall is 20.1 cm from the one of its part
    assertEquals(20.1, HomeWallStuds.getLayout(second).getOffset(), 0.01);
    assertTrue(HomeWallStuds.getLayout(second).isAsBuilt());
    // The block is cut with the wall
    assertEquals(185, HomeWallStuds.getLayout(first).getBlocking().get(0) [1], 0.01);
    assertEquals(0, HomeWallStuds.getLayout(second).getBlocking().get(0) [0], 0.01);
    assertEquals(60.74, HomeWallStuds.getLayout(second).getBlocking().get(0) [1], 0.01);
    this.homeController.undo();
    assertEquals(1, this.home.getWalls().size());
    assertEquals(stored, wall.getProperty(HomeWallStuds.STUDS_PROPERTY));

    // Measured from the end, the part that keeps the start of the wall counts from its own end
    HomeWallStuds.Layout layout = new HomeWallStuds.Layout();
    layout.setFromEnd(true);
    layout.setStuds(Arrays.asList(Double.valueOf(50), Double.valueOf(300)));
    HomeWallStuds.Layout part = HomeWallStuds.getPartLayout(layout, 400, 0, 200);
    assertEquals(Arrays.asList(Double.valueOf(100)), part.getStuds());
    part = HomeWallStuds.getPartLayout(layout, 400, 200, 400);
    assertEquals(Arrays.asList(Double.valueOf(50)), part.getStuds());
  }

  /**
   * The option that draws the studs is kept with the home, and undone.
   */
  @Test
  public void testPlanPresetShowsStuds() {
    addWall();
    assertFalse(HomeWallStuds.isShown(this.home));
    String summary = run("{\"action\":\"set_plan_preset\",\"studs\":true}");
    assertTrue(summary, summary.contains("the plan draws the studs of the walls"));
    assertTrue(HomeWallStuds.isShown(this.home));
    this.homeController.undo();
    assertFalse(HomeWallStuds.isShown(this.home));
    this.homeController.redo();
    assertTrue(HomeWallStuds.isShown(this.home));
    summary = run("{\"action\":\"set_plan_preset\",\"studs\":false}");
    assertTrue(summary, summary.contains("the studs of the walls aren't drawn"));
    assertFalse(HomeWallStuds.isShown(this.home));
  }

  /**
   * The layout of a wall is saved with the home and read back.
   */
  @Test
  public void testLayoutIsSavedWithTheHome() throws Exception {
    Wall wall = addWall();
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"studs\":[12,52.6,93.3],\"status\":\"as_built\","
        + "\"source\":\"photo of the open wall\",\"blocking\":[{\"from\":12,\"to\":52.6,\"height\":100}]},"
        + "{\"action\":\"set_plan_preset\",\"studs\":true}");
    File file = File.createTempFile("studs", ".sh3d");
    try {
      HomeFileRecorder recorder = new HomeFileRecorder();
      recorder.writeHome(this.home, file.getAbsolutePath());
      Home readHome = recorder.readHome(file.getAbsolutePath());
      Wall readWall = readHome.getWalls().iterator().next();
      assertEquals(wall.getProperty(HomeWallStuds.STUDS_PROPERTY), readWall.getProperty(HomeWallStuds.STUDS_PROPERTY));
      HomeWallStuds.Layout layout = HomeWallStuds.getLayout(readWall);
      assertEquals(Arrays.asList(Double.valueOf(12), Double.valueOf(52.6), Double.valueOf(93.3)), layout.getStuds());
      assertTrue(layout.isAsBuilt());
      assertEquals("photo of the open wall", layout.getSource());
      assertEquals(1, layout.getBlocking().size());
      assertTrue(HomeWallStuds.isShown(readHome));
      assertEquals(5, HomeWallStuds.getStudCount(HomeWallStuds.getMembers(readHome, readWall, HomeWallStuds.DEFAULT_SPACING)));
      // No piece of framing is saved
      assertEquals(0, readHome.getFurniture().size());
    } finally {
      file.delete();
    }
  }

  /**
   * A device snapped to the studs goes beside the closest stud of the stored layout.
   */
  @Test
  public void testSnapUsesTheStoredLayout() {
    Wall wall = addWall();
    // Without layout, the stud the closest to 200 cm is at 5 x 40.64 + 1.9 = 205.1 cm
    String summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(wall) + "\",\"offset\":200,\"snap\":\"studs\"}");
    assertTrue(summary, summary.contains("where they would be, not where they are"));
    HomePieceOfFurniture outlet = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertEquals(summary, 205.1 - 1.9 - 6, Double.parseDouble(outlet.getProperty("deviceHost").split(";") [2]), 0.1);

    // With the studs measured at 150 and 190, it goes beside the one at 190
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"studs\":[110,150,190,230]}");
    summary = run("{\"action\":\"add_device\",\"type\":\"outlet\",\"wall\":\"" + id(wall) + "\",\"offset\":200,\"snap\":\"studs\"}");
    assertTrue(summary, summary.contains("beside the stud 190 cm from the start of the wall (the layout of studs stored with the wall"));
    outlet = this.home.getFurniture().get(this.home.getFurniture().size() - 1);
    assertEquals(summary, 190 + 1.9 + 6, Double.parseDouble(outlet.getProperty("deviceHost").split(";") [2]), 0.1);
  }

  /**
   * The framing estimate counts the studs of a stored layout, and the regular ones of the other walls.
   */
  @Test
  public void testFramingEstimateUsesTheStoredLayout() {
    Wall wall = addWall();
    run("{\"action\":\"add_wall\",\"x1\":0,\"y1\":300,\"x2\":400,\"y2\":300,\"thickness\":10,\"height\":250}");
    String summary = run("{\"action\":\"framing_estimate\"}");
    // ceil(400 / 40.64) + 1 = 11 studs for each wall
    assertTrue(summary, summary.contains("- Studs: 22 pieces of 2x4"));
    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"studs\":[110,150,190,230]}");
    summary = run("{\"action\":\"framing_estimate\"}");
    // 4 studs measured and the 2 of the ends, and 11 for the other wall
    assertTrue(summary, summary.contains("- Studs: 17 pieces of 2x4"));
    assertTrue(summary, summary.contains("1 wall has a layout of studs stored by set_wall_studs"));
    assertTrue(summary, summary.contains(id(wall) + ": 4 m long, 2.5 m high, 6 studs (its stored layout)"));
  }

  /**
   * The framing of the 3D pictures and the elevation of a wall show the stored studs.
   */
  @Test
  public void testFramingPieceAndElevationUseTheStoredLayout() {
    Wall wall = addWall();
    List<HomePieceOfFurniture> framing = this.executor.getPictureFraming(HomeWallStuds.DEFAULT_SPACING);
    assertEquals(1, framing.size());
    assertEquals("Framing of " + id(wall), framing.get(0).getName());
    assertEquals(400, framing.get(0).getWidth(), 0.1);
    assertEquals(250, framing.get(0).getHeight(), 0.1);
    assertEquals("The home has no piece of framing", 0, this.home.getFurniture().size());

    run("{\"action\":\"set_wall_studs\",\"wall\":\"" + id(wall) + "\",\"studs\":[110,150,190,230],\"status\":\"as_built\"}");
    HomeWallElevation elevation = new HomeWallElevation(this.home, wall, false);
    List<Object []> shapes = new ArrayList<Object []>();
    String text = elevation.draw(1000, 600, true, HomeWallStuds.DEFAULT_SPACING, shapes);
    assertTrue(text, text.contains("Studs: 6 drawn, the layout stored with the wall (as built)"));
    assertTrue(text, text.contains("at 1.9, 110, 150, 190, 230, 398.1 cm from the left end"));
    // A rectangle of the drawing stands at each stud, from the bottom plate to the top plates
    int rectangles = 0;
    for (Object [] shape : shapes) {
      float [] points = (float [])shape [1];
      if ("polygon".equals(shape [0]) && points.length == 8
          && Math.abs(elevation.getOffsetAt(points [0]) - (150 - 1.9)) < 0.1
          && Math.abs(elevation.getOffsetAt(points [2]) - (150 + 1.9)) < 0.1) {
        rectangles++;
        assertEquals(3.8, elevation.getHeightAt(points [1]), 0.5);
        assertEquals(250 - 7.6, elevation.getHeightAt(points [5]), 0.5);
      }
    }
    assertEquals(1, rectangles);
    // The drawing tells where it put it
    int studs = 0;
    for (HomeWallElevation.Item item : elevation.getItems()) {
      if (item.getKind() == HomeWallElevation.Item.Kind.STUD && Math.abs(item.getOffset() - 150) < 0.1) {
        studs++;
        assertTrue(item.getMember().isAsBuilt());
      }
    }
    assertEquals(1, studs);
    // A point of the drawing gives back its place in the wall
    assertEquals(123, elevation.getOffsetAt(elevation.getXAt(123)), 1E-3);
    assertEquals(87, elevation.getHeightAt(elevation.getYAt(87)), 1E-3);
    // Seen from the other side, the start of the wall is at the right
    HomeWallElevation leftElevation = new HomeWallElevation(this.home, wall, true);
    leftElevation.layout(1000, 600);
    assertTrue(leftElevation.getXAt(0) > leftElevation.getXAt(400));
    assertEquals(123, leftElevation.getOffsetAt(leftElevation.getXAt(123)), 1E-3);
  }
}

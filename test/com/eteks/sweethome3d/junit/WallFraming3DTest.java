/*
 * WallFraming3DTest.java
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
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import javax.media.j3d.BranchGroup;
import javax.media.j3d.GeometryArray;
import javax.media.j3d.Group;
import javax.media.j3d.Node;
import javax.media.j3d.Shape3D;

import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.WallFraming3D;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * Tests the framing of the walls in the scene of the 3D view on screen: shapes that come with the
 * studs shown behind walls seen through, follow the walls, and add nothing to the home.
 */
public class WallFraming3DTest {
  private static Group createRoot() {
    Group root = new Group();
    root.setCapability(Group.ALLOW_CHILDREN_WRITE);
    root.setCapability(Group.ALLOW_CHILDREN_EXTEND);
    return root;
  }

  private static int getVertexCount(Node branch) {
    int count = 0;
    for (int i = 0; i < ((Group)branch).numChildren(); i++) {
      count += ((GeometryArray)((Shape3D)((Group)branch).getChild(i)).getGeometry()).getVertexCount();
    }
    return count;
  }

  /**
   * Returns {min x, min y, min z, max x, max y, max z} of the shapes of a branch.
   */
  private static float [] getBounds(Node branch) {
    float [] bounds = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
    for (int i = 0; i < ((Group)branch).numChildren(); i++) {
      GeometryArray geometry = (GeometryArray)((Shape3D)((Group)branch).getChild(i)).getGeometry();
      float [] coordinates = new float [geometry.getVertexCount() * 3];
      geometry.getCoordinates(0, coordinates);
      for (int j = 0; j < coordinates.length; j++) {
        bounds [j % 3] = Math.min(bounds [j % 3], coordinates [j]);
        bounds [3 + j % 3] = Math.max(bounds [3 + j % 3], coordinates [j]);
      }
    }
    return bounds;
  }

  @Test
  public void testFramingFollowsTheOptionsAndTheWalls() {
    Home home = new Home(250);
    // A wall along x, and one along y on a level 300 cm up
    Wall wall = new Wall(0, 100, 400, 100, 12, 250);
    home.addWall(wall);
    Level level = new Level("Upstairs", 300, 12, 250);
    home.addLevel(level);
    Wall upperWall = new Wall(50, 0, 50, 300, 16, 250);
    home.addWall(upperWall);
    upperWall.setLevel(level);
    // A round wall has no framing
    Wall roundWall = new Wall(500, 0, 700, 0, 12, 250);
    roundWall.setArcExtent((float)Math.PI / 2);
    home.addWall(roundWall);

    Group root = createRoot();
    final int [] sceneChanges = {0};
    WallFraming3D framing = new WallFraming3D(home, root, new Runnable() {
        public void run() {
          sceneChanges [0]++;
        }
      });
    framing.update();
    assertFalse(framing.isFramingShown());
    assertEquals("Nothing without the studs shown and the walls seen through", 0, root.numChildren());

    home.setProperty(HomeWallStuds.SHOWN_PROPERTY, "true");
    framing.update();
    assertEquals("The walls aren't seen through", 0, root.numChildren());
    home.getEnvironment().setWallsAlpha(0.75f);
    assertTrue(framing.isFramingShown());
    framing.update();
    assertEquals("The two straight walls", 2, root.numChildren());
    assertEquals(2, framing.getFramedWallCount());
    assertEquals(1, sceneChanges [0]);
    assertEquals("No piece of furniture for the framing", 0, home.getFurniture().size());

    // A box of 24 vertices for each member, within the wall
    Node branch = root.getChild(0);
    assertTrue(branch instanceof BranchGroup);
    assertFalse(branch.getPickable());
    int members = HomeWallStuds.getMembers(home, wall, HomeWallStuds.DEFAULT_SPACING).size();
    assertEquals(members * 24, getVertexCount(branch));
    float [] bounds = getBounds(branch);
    assertEquals(Arrays.toString(bounds), 0, bounds [0], 0.01f);
    assertEquals(400, bounds [3], 0.01f);
    assertEquals("On the floor", 0, bounds [1], 0.01f);
    assertEquals("Up to the top of the wall", 250, bounds [4], 0.01f);
    // 2x4 studs of 8.9 cm across the wall, around its middle line at y = 100 of the plan
    assertEquals(100 - 4.45f, bounds [2], 0.01f);
    assertEquals(100 + 4.45f, bounds [5], 0.01f);
    // The wall of the upper level stands on its floor
    bounds = getBounds(root.getChild(1));
    assertEquals(300, bounds [1], 0.01f);
    assertEquals(550, bounds [4], 0.01f);
    assertEquals(50 - 4.45f, bounds [0], 0.01f);
    assertEquals(300, bounds [5], 0.01f);

    // Nothing is built again while nothing changes
    framing.update();
    assertSame(branch, root.getChild(0));
    assertEquals(1, sceneChanges [0]);

    // A wall that changes gets its framing again, the other one keeps its own
    Node upperBranch = root.getChild(1);
    HomeWallStuds.Layout layout = new HomeWallStuds.Layout();
    layout.setSpacing(60.96);
    layout.setAsBuilt(true);
    HomeWallStuds.setLayout(wall, layout);
    framing.update();
    assertEquals(2, root.numChildren());
    assertEquals(2, sceneChanges [0]);
    Node newBranch = null;
    boolean upperBranchKept = false;
    for (int i = 0; i < root.numChildren(); i++) {
      if (root.getChild(i) == upperBranch) {
        upperBranchKept = true;
      } else {
        newBranch = root.getChild(i);
      }
    }
    assertTrue(upperBranchKept);
    assertNotSame(branch, newBranch);
    assertEquals(HomeWallStuds.getMembers(home, wall, HomeWallStuds.DEFAULT_SPACING).size() * 24, getVertexCount(newBranch));
    wall.setXEnd(600);
    framing.update();
    assertEquals(3, sceneChanges [0]);

    // A wall that is deleted, a level that is hidden and the walls opaque again take the framing away
    home.deleteWall(wall);
    framing.update();
    assertEquals(1, root.numChildren());
    level.setViewable(false);
    framing.update();
    assertEquals(0, root.numChildren());
    level.setViewable(true);
    framing.update();
    assertEquals(1, root.numChildren());
    home.getEnvironment().setWallsAlpha(0);
    framing.update();
    assertEquals(0, root.numChildren());
    assertEquals(0, framing.getFramedWallCount());
    framing.dispose();
  }

  /**
   * The framing of a wall whose top slopes, as the wall of a gable fitted to its roof, stops under
   * that top: its studs came out of it, up to the mean height of the wall.
   */
  @Test
  public void testFramingStopsUnderTheTopOfAWallThatSlopes() {
    Home home = new Home(250);
    // 100 cm high at its start and 300 cm at its end
    Wall wall = new Wall(0, 100, 400, 100, 12, 100);
    wall.setHeightAtEnd(300f);
    home.addWall(wall);
    home.setProperty(HomeWallStuds.SHOWN_PROPERTY, "true");
    home.getEnvironment().setWallsAlpha(0.75f);
    Group root = createRoot();
    WallFraming3D framing = new WallFraming3D(home, root, null);
    framing.update();
    assertEquals(1, root.numChildren());
    Node branch = root.getChild(0);
    int higher = 0;
    for (int i = 0; i < ((Group)branch).numChildren(); i++) {
      GeometryArray geometry = (GeometryArray)((Shape3D)((Group)branch).getChild(i)).getGeometry();
      float [] coordinates = new float [geometry.getVertexCount() * 3];
      geometry.getCoordinates(0, coordinates);
      for (int j = 0; j < coordinates.length; j += 3) {
        // x along the wall and y up
        float top = 100 + 200 * coordinates [j] / 400;
        assertTrue(coordinates [j] + " " + coordinates [j + 1] + " " + top, coordinates [j + 1] <= top + 0.01f);
        if (coordinates [j + 1] > 200.01f) {
          higher++;
        }
      }
    }
    assertTrue("Up to the top of the wall where it is higher than its mean height", higher > 0);
    float [] bounds = getBounds(branch);
    assertEquals(Arrays.toString(bounds), 300, bounds [4], 0.01f);

    // The heights of its members: the top plate follows the slope, and the studs stop under it
    int studs = 0;
    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      double [] heights = HomeWallStuds.getHeights(home, wall, member);
      double startTop = 100 + 200 * member.getStart() / 400;
      double endTop = 100 + 200 * member.getEnd() / 400;
      if (member.getKind() == HomeWallStuds.Kind.TOP_PLATE) {
        assertEquals(100, heights [2], 0.01);
        assertEquals(300, heights [3], 0.01);
        assertEquals(100 - 2 * HomeWallStuds.STUD_THICKNESS, heights [0], 0.01);
      } else if (member.isFullStud()) {
        studs++;
        assertEquals(startTop - 2 * HomeWallStuds.STUD_THICKNESS, heights [2], 0.01);
        assertEquals(endTop - 2 * HomeWallStuds.STUD_THICKNESS, heights [3], 0.01);
        assertEquals(member.getBottom(), heights [0], 0.001);
      } else {
        assertEquals(member.getTop(), heights [2], 0.001);
      }
    }
    assertTrue(studs > 5);
    // A wall with a level top keeps the heights of its members
    wall.setHeightAtEnd(null);
    for (HomeWallStuds.Member member : HomeWallStuds.getMembers(home, wall, HomeWallStuds.DEFAULT_SPACING)) {
      double [] heights = HomeWallStuds.getHeights(home, wall, member);
      assertEquals(member.getBottom(), heights [0], 0);
      assertEquals(member.getBottom(), heights [1], 0);
      assertEquals(member.getTop(), heights [2], 0);
      assertEquals(member.getTop(), heights [3], 0);
    }
    framing.dispose();
  }
}

/*
 * HomeDuplicateIdsTest.java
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

import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.Set;

import javax.xml.parsers.SAXParserFactory;

import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.io.HomeXMLHandler;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;

/**
 * Tests the reading of a home whose file gives the same id to two walls, as the parts of a wall cut
 * by a version that gave its id to both.
 */
public class HomeDuplicateIdsTest {
  private static Home read(String walls) throws Exception {
    String xml = "<?xml version='1.0'?>\n<home version='7400' name='test' wallHeight='250'>\n" + walls + "</home>";
    HomeXMLHandler handler = new HomeXMLHandler();
    SAXParserFactory.newInstance().newSAXParser().parse(new ByteArrayInputStream(xml.getBytes("UTF-8")), handler);
    return handler.getHome();
  }

  private static Wall getWall(Home home, float xStart, float yStart) {
    for (Wall wall : home.getWalls()) {
      if (wall.getXStart() == xStart && wall.getYStart() == yStart) {
        return wall;
      }
    }
    return null;
  }

  @Test
  public void testWallsThatShareAnIdKeepTheirJoins() throws Exception {
    // A wall cut in two parts that kept its id: each part refers to the other one with its own id
    Home home = read(
          "<wall id='wall-north' xStart='0' yStart='0' xEnd='300' yEnd='0' thickness='10' wallAtStart='wall-cut'/>\n"
        + "<wall id='wall-cut' xStart='0' yStart='0' xEnd='0' yEnd='360' thickness='10' wallAtStart='wall-north' wallAtEnd='wall-cut'/>\n"
        + "<wall id='wall-cut' xStart='0' yStart='360' xEnd='0' yEnd='440' thickness='10' wallAtStart='wall-cut' wallAtEnd='wall-south'/>\n"
        + "<wall id='wall-south' xStart='0' yStart='440' xEnd='200' yEnd='440' thickness='10' wallAtStart='wall-cut'/>\n");
    assertEquals(4, home.getWalls().size());
    Set<String> ids = new HashSet<String>();
    for (Wall wall : home.getWalls()) {
      ids.add(wall.getId());
    }
    assertEquals("Each wall has an id of its own", 4, ids.size());
    Wall north = getWall(home, 0, 0).getXEnd() == 300 ? getWall(home, 0, 0) : null;
    Wall first = null;
    for (Wall wall : home.getWalls()) {
      if (wall.getYEnd() == 360) {
        first = wall;
      } else if (wall.getXEnd() == 300) {
        north = wall;
      }
    }
    Wall second = getWall(home, 0, 360);
    Wall south = getWall(home, 0, 440);
    assertNotNull(north);
    assertEquals("wall-cut", first.getId());
    assertFalse("wall-cut".equals(second.getId()));
    // Each one is joined to the wall that touches it, not to the one read last, and to itself never
    assertSame(first, north.getWallAtStart());
    assertSame(north, first.getWallAtStart());
    assertSame(second, first.getWallAtEnd());
    assertSame(first, second.getWallAtStart());
    assertSame(south, second.getWallAtEnd());
    assertSame(second, south.getWallAtStart());
    assertEquals("wall wall-cut", home.getProperty(HomeXMLHandler.DUPLICATED_IDS_PROPERTY));

    // check_home tells it, and fix_home acknowledges it
    String previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    try {
      DefaultUserPreferences preferences = new DefaultUserPreferences();
      HomeController controller = new HomeController(home, preferences, new SwingViewFactory());
      controller.getView();
      AssistantCommandExecutor executor = new AssistantCommandExecutor(home, preferences, controller);
      String check = executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"check_home\"}]}").getCommands());
      assertTrue(check, check.contains("[duplicate_id] 1 item of the file of this home had the id of another item (wall wall-cut)"));
      assertFalse(check, check.contains("[stale_join]"));
      assertFalse(check, check.contains("wall_gap"));
      String fix = executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"fix_home\"}]}").getCommands());
      assertTrue(fix, fix.contains("save the home (save_home) to write them in its file"));
      assertNull(home.getProperty(HomeXMLHandler.DUPLICATED_IDS_PROPERTY));
      check = executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"check_home\"}]}").getCommands());
      assertFalse(check, check.contains("[duplicate_id]"));
    } finally {
      if (previousNo3D == null) {
        System.clearProperty("com.eteks.sweethome3d.no3D");
      } else {
        System.setProperty("com.eteks.sweethome3d.no3D", previousNo3D);
      }
    }
  }

  @Test
  public void testFileWithoutDuplicates() throws Exception {
    Home home = read(
          "<wall id='wall-a' xStart='0' yStart='0' xEnd='300' yEnd='0' thickness='10' wallAtEnd='wall-b'/>\n"
        + "<wall id='wall-b' xStart='300' yStart='0' xEnd='300' yEnd='200' thickness='10' wallAtStart='wall-a' wallAtEnd='wall-b'/>\n");
    Wall first = getWall(home, 0, 0);
    Wall second = getWall(home, 300, 0);
    assertEquals("wall-a", first.getId());
    assertEquals("wall-b", second.getId());
    assertSame(second, first.getWallAtEnd());
    assertSame(first, second.getWallAtStart());
    // A wall that refers to itself is joined to nothing
    assertNull(second.getWallAtEnd());
    assertNull(home.getProperty(HomeXMLHandler.DUPLICATED_IDS_PROPERTY));
  }
}

/*
 * VisitMinimapTest.java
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
package com.eteks.sweethome3d.swing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * Tests the map of the virtual visit: its place in the 3D view, what it draws and where a click on it leads.
 */
public class VisitMinimapTest {
  @Test
  public void testPlaceInView() {
    Rectangle view = new Rectangle(100, 50, 1200, 800);
    // 22 % of the height of the view, 10 pixels from its corner
    assertEquals(new Rectangle(1114, 60, 176, 176), VisitMinimap.getBounds(view, "top_right", "medium"));
    assertEquals(new Rectangle(110, 60, 176, 176), VisitMinimap.getBounds(view, "top_left", "medium"));
    assertEquals(120, VisitMinimap.getBounds(view, "top_right", "small").width);
    assertEquals(240, VisitMinimap.getBounds(view, "top_right", "large").height);
    // Never under 90 pixels, nor more than half of a narrow view
    assertEquals(90, VisitMinimap.getBounds(new Rectangle(0, 0, 400, 300), "top_left", "small").width);
    assertEquals(100, VisitMinimap.getBounds(new Rectangle(0, 0, 200, 900), "top_left", "large").width);
  }

  @Test
  public void testPointsAndDirections() {
    Home home = new Home();
    home.getObserverCamera().setX(500);
    home.getObserverCamera().setY(300);
    // A map 200 pixels wide that shows 10 m: 5 cm by pixel, the visitor at its center
    float [] point = VisitMinimap.getPlanPoint(home.getObserverCamera(), 200, 1000, 100, 100);
    assertEquals(500f, point [0], 0.01f);
    assertEquals(300f, point [1], 0.01f);
    point = VisitMinimap.getPlanPoint(home.getObserverCamera(), 200, 1000, 140, 60);
    assertEquals(700f, point [0], 0.01f);
    assertEquals(100f, point [1], 0.01f);
    // The yaw 0 looks down the plan, 90 degrees toward its left
    assertEquals(0, VisitMinimap.getYaw(500, 300, 500, 900), 1E-5);
    assertEquals(Math.PI / 2, VisitMinimap.getYaw(500, 300, 0, 300), 1E-5);
    assertEquals(Math.PI, Math.abs(VisitMinimap.getYaw(500, 300, 500, 0)), 1E-5);
    assertEquals(-Math.PI / 2, VisitMinimap.getYaw(500, 300, 900, 300), 1E-5);
  }

  @Test
  public void testMapOfTheLevelOfTheVisitor() {
    Home home = new Home();
    Level ground = new Level("Ground", 0, 12, 250);
    Level upper = new Level("Upper", 262, 12, 250);
    home.addLevel(ground);
    home.addLevel(upper);
    Wall groundWall = new Wall(-200, -100, 200, -100, 10, 250);
    home.addWall(groundWall);
    groundWall.setLevel(ground);
    Wall upperWall = new Wall(-200, 100, 200, 100, 10, 250);
    home.addWall(upperWall);
    upperWall.setLevel(upper);
    Room room = new Room(new float [][] {{-200, -100}, {200, -100}, {200, 200}, {-200, 200}});
    room.setName("Hall");
    home.addRoom(room);
    room.setLevel(ground);
    home.setSelectedLevel(ground);
    home.setCamera(home.getObserverCamera());
    home.getObserverCamera().setX(0);
    home.getObserverCamera().setY(0);
    home.getObserverCamera().setYaw(0);
    home.getObserverCamera().setFieldOfView((float)Math.toRadians(60));

    BufferedImage image = paint(home);
    // The wall of the level of the visitor, 100 cm up the plan: 20 pixels above the center
    assertEquals(0x4A4E55, image.getRGB(100, 80) & 0xFFFFFF);
    assertEquals(0x4A4E55, image.getRGB(70, 80) & 0xFFFFFF);
    // Not the one of the other level
    assertEquals(0xE2E6EA, image.getRGB(70, 120) & 0xFFFFFF);
    // The floor of the room, and nothing beside it
    assertEquals(0xE2E6EA, image.getRGB(70, 100) & 0xFFFFFF);
    assertEquals(0xF4F4F0, image.getRGB(30, 100) & 0xFFFFFF);
    // The visitor at the center, and what they see down the plan
    assertEquals(0xE0492F, image.getRGB(100, 100) & 0xFFFFFF);
    assertTrue("Red in the cone", isReddish(image.getRGB(100, 130)));
    assertTrue("No cone behind the visitor", !isReddish(image.getRGB(100, 88)));
    // The name of the level and of the room at the bottom
    boolean text = false;
    for (int x = 4; x < 120 && !text; x++) {
      for (int y = 186; y < 198 && !text; y++) {
        text = (image.getRGB(x, y) & 0xFF) > 0xE0;
      }
    }
    assertTrue("The place of the visitor is written", text);

    // On the other level, its wall shows, and the cone turns with the visitor
    home.setSelectedLevel(upper);
    home.getObserverCamera().setYaw((float)Math.PI / 2);
    image = paint(home);
    assertEquals(0x4A4E55, image.getRGB(70, 120) & 0xFFFFFF);
    assertEquals(0xF4F4F0, image.getRGB(70, 80) & 0xFFFFFF);
    assertTrue("The visitor looks to the left of the plan", isReddish(image.getRGB(70, 100)));
    assertTrue(!isReddish(image.getRGB(130, 100)));
  }

  @Test
  public void testMapTurnedWithTheView() {
    Home home = new Home();
    Level ground = new Level("Ground", 0, 12, 250);
    home.addLevel(ground);
    Wall wall = new Wall(-300, -200, -300, 200, 10, 250);
    home.addWall(wall);
    wall.setLevel(ground);
    Room room = new Room(new float [][] {{-300, -200}, {200, -200}, {200, 200}, {-300, 200}});
    room.setName("Den");
    home.addRoom(room);
    room.setLevel(ground);
    home.setSelectedLevel(ground);
    home.setCamera(home.getObserverCamera());
    home.getObserverCamera().setX(0);
    home.getObserverCamera().setY(0);
    home.getObserverCamera().setZ(160);
    // The visitor looks to the left of the plan, at the wall 3 m from them
    home.getObserverCamera().setYaw((float)Math.PI / 2);
    home.getObserverCamera().setFieldOfView((float)Math.toRadians(60));
    BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    VisitMinimap.paintMap(g2D, home, home.getObserverCamera(), 200, 1000, true, false);
    g2D.dispose();
    // What they look at is up the map: the wall 60 pixels above the center, and the cone up
    assertEquals(0x4A4E55, image.getRGB(62, 40) & 0xFFFFFF);
    assertEquals(0x4A4E55, image.getRGB(138, 40) & 0xFFFFFF);
    assertTrue(isReddish(image.getRGB(100, 75)));
    assertTrue(!isReddish(image.getRGB(100, 125)));
    assertTrue(!isReddish(image.getRGB(70, 100)));
    // A click above the center is a point to the left of the visitor in the plan
    float [] point = VisitMinimap.getPlanPoint(home.getObserverCamera(), 200, 1000, 100, 40, true);
    assertEquals(-300f, point [0], 0.5f);
    assertEquals(0f, point [1], 0.5f);
    point = VisitMinimap.getPlanPoint(home.getObserverCamera(), 200, 1000, 140, 100, true);
    assertEquals(0f, point [0], 0.5f);
    assertEquals(-200f, point [1], 0.5f);
    // Where the visitor is
    assertEquals("Ground - Den - eyes 160 cm", VisitMinimap.getInformation(home, home.getObserverCamera()));
    home.getObserverCamera().setX(900);
    assertEquals("Ground - eyes 160 cm", VisitMinimap.getInformation(home, home.getObserverCamera()));

    // The furniture shows when it is asked
    com.eteks.sweethome3d.model.HomePieceOfFurniture piece = new com.eteks.sweethome3d.model.HomePieceOfFurniture(
        new com.eteks.sweethome3d.model.CatalogPieceOfFurniture("Table", null, null, 100, 100, 75, true, false));
    piece.setX(0);
    piece.setY(150);
    home.addPieceOfFurniture(piece);
    piece.setLevel(ground);
    home.getObserverCamera().setX(0);
    home.getObserverCamera().setYaw(0);
    g2D = image.createGraphics();
    VisitMinimap.paintMap(g2D, home, home.getObserverCamera(), 200, 1000, false, true);
    g2D.dispose();
    int withFurniture = image.getRGB(108, 138) & 0xFFFFFF;
    g2D = image.createGraphics();
    VisitMinimap.paintMap(g2D, home, home.getObserverCamera(), 200, 1000, false, false);
    g2D.dispose();
    assertTrue("The table shows only when asked", withFurniture != (image.getRGB(108, 138) & 0xFFFFFF));
  }

  private static BufferedImage paint(Home home) {
    BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    VisitMinimap.paintMap(g2D, home, 200, 1000);
    g2D.dispose();
    return image;
  }

  private static boolean isReddish(int rgb) {
    int red = rgb >> 16 & 0xFF;
    int green = rgb >> 8 & 0xFF;
    int blue = rgb & 0xFF;
    return red > green + 15 && red > blue + 15;
  }
}

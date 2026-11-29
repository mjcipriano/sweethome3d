/*
 * FurnitureCeilingCheckTest.java 26 nov. 2026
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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeDiagnostics;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests that furniture is compared with the ceiling of the room it stands in: a room of two
 * stories has a ceiling higher than its level.
 * @author Sweet Home 3D contributors
 */
public class FurnitureCeilingCheckTest {
  private static final String CEILING_HEIGHT = "com.eteks.sweethome3d.ceilingHeight";

  private Home    home;
  private Level   level;
  private Content content;

  private Room addRoom(String name, float x, float y, float width, float depth) {
    Room room = new Room(new float [][] {{x, y}, {x + width, y}, {x + width, y + depth}, {x, y + depth}});
    room.setName(name);
    room.setLevel(this.level);
    this.home.addRoom(room);
    return room;
  }

  private HomePieceOfFurniture addPiece(String name, float x, float y, float depth, float elevation, float height, float angle) {
    HomePieceOfFurniture piece = new HomePieceOfFurniture(new CatalogPieceOfFurniture(name, this.content, this.content, 100, depth, height, true, false));
    piece.setX(x);
    piece.setY(y);
    piece.setElevation(elevation);
    piece.setAngle((float)Math.toRadians(angle));
    piece.setLevel(this.level);
    this.home.addPieceOfFurniture(piece);
    return piece;
  }

  private List<HomeDiagnostics.Issue> getIssues() {
    HomeItemIds.ensureIds(this.home);
    List<HomeDiagnostics.Issue> issues = new ArrayList<HomeDiagnostics.Issue>();
    for (HomeDiagnostics.Issue issue : HomeDiagnostics.check(this.home, this.home.getFurniture(),
             new ArrayList<Wall>(this.home.getWalls()), this.home.getRooms())) {
      if (issue.getType() == HomeDiagnostics.Type.FURNITURE_ABOVE_CEILING) {
        issues.add(issue);
      }
    }
    return issues;
  }

  @Test
  public void testCeilingOfTheRoomOfAPiece() throws Exception {
    this.home = new Home(250);
    this.content = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    this.level = new Level("Level 0", 0, 12, 274);
    this.home.addLevel(this.level);
    this.home.setSelectedLevel(this.level);
    // A family room of two stories beside a kitchen under the ceiling of the level
    Room familyRoom = addRoom("Family room", 0, 0, 500, 400);
    familyRoom.setProperty(CEILING_HEIGHT, "530");
    addRoom("Kitchen", 500, 0, 400, 400);

    // A fan hung from the high ceiling, from 300 to 530 cm
    HomePieceOfFurniture fan = addPiece("Fan", 250, 200, 100, 300, 230, 0);
    assertTrue(getIssues().toString(), getIssues().isEmpty());
    // The same piece in the kitchen goes through its ceiling
    HomePieceOfFurniture kitchenFan = addPiece("Kitchen fan", 700, 200, 100, 300, 230, 0);
    List<HomeDiagnostics.Issue> issues = getIssues();
    assertEquals(1, issues.size());
    assertSame(kitchenFan, issues.get(0).getItem());
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("reaches 530 cm, above the ceiling at 274 cm"));
    this.home.deletePieceOfFurniture(kitchenFan);
    // In no room at all, the ceiling is the one of the level
    HomePieceOfFurniture outside = addPiece("Outside", 2000, 2000, 100, 300, 230, 0);
    assertEquals(1, getIssues().size());
    this.home.deletePieceOfFurniture(outside);

    // A piece that passes the high ceiling is told with the room and its ceiling
    fan.setHeight(260);
    issues = getIssues();
    assertEquals(1, issues.size());
    assertSame(fan, issues.get(0).getItem());
    assertSame(familyRoom, issues.get(0).getOtherItem());
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("reaches 560 cm, above the ceiling of "));
    assertTrue(issues.get(0).getMessage(), issues.get(0).getMessage().contains("\"Family room\" at 530 cm"));
    fan.setHeight(230);

    // A sculpture hung on the wall of the family room: its center is on the edge of the room, or just out of it
    for (float y : new float [] {399.4f, 400, 402}) {
      for (float angle : new float [] {0, 180}) {
        HomePieceOfFurniture sculpture = addPiece("Sculpture", 250, y, 4, 246, 78, angle);
        assertTrue(y + " " + angle + " " + getIssues(), getIssues().isEmpty());
        this.home.deletePieceOfFurniture(sculpture);
      }
    }
    // Hung on a wall of the kitchen, far from the family room, it's above the ceiling
    HomePieceOfFurniture kitchenSculpture = addPiece("Sculpture", 700, 400, 4, 246, 78, 0);
    assertEquals(1, getIssues().size());
    this.home.deletePieceOfFurniture(kitchenSculpture);
    // A room whose ceiling isn't a number keeps the ceiling of its level
    familyRoom.setProperty(CEILING_HEIGHT, "high");
    assertEquals(1, getIssues().size());
  }
}

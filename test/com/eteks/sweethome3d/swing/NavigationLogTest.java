/*
 * NavigationLogTest.java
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

import org.junit.Test;

/**
 * Tests the log of the moves of the pointer in the 3D view: it finds the jumps of the camera.
 */
public class NavigationLogTest {
  @Test
  public void testJumpsAreFound() {
    NavigationLog.clear();
    assertTrue(NavigationLog.describe(10).contains("no move of the pointer turned the camera"));
    // A drag to the right, a degree at a time
    float yaw = 0;
    for (int i = 0; i < 20; i++) {
      float next = yaw + (float)Math.toRadians(1);
      NavigationLog.record("drag", 4, 0, yaw, 0.1f, next, 0.1f);
      yaw = next;
    }
    assertEquals(0, NavigationLog.getJumps().size());
    // A move of 200 pixels to the left among them: not one of the hand
    float back = yaw - (float)Math.toRadians(50);
    NavigationLog.record("drag", -200, 0, yaw, 0.1f, back, 0.1f);
    yaw = back;
    NavigationLog.record("drag", 4, 0, yaw, 0.1f, yaw + 0.02f, 0.1f);
    yaw += 0.02f;
    assertEquals(1, NavigationLog.getJumps().size());
    assertEquals(1, NavigationLog.getJumps().get(0) [1], 0);
    assertEquals(50, NavigationLog.getJumps().get(0) [2], 0.01);
    // Something else that turns the camera between two moves
    NavigationLog.record("drag", 4, 0, yaw - 0.3f, 0.1f, yaw - 0.28f, 0.1f);
    assertEquals(NavigationLog.describe(6), 2, NavigationLog.getJumps().size());
    assertEquals(0, NavigationLog.getJumps().get(1) [1], 0);
    // The pointer brought back to the center of the view is no jump
    NavigationLog.record("recenter", -300, 0, 0, 0, 0, 0);
    NavigationLog.record("look", 3, 0, yaw - 0.28f, 0.1f, yaw - 0.27f, 0.1f);
    assertEquals(2, NavigationLog.getJumps().size());
    String text = NavigationLog.describe(5);
    assertTrue(text, text.contains("25 moves of the pointer recorded") && text.contains("2 jumps found"));
    assertTrue(text, text.contains("a move of -200, 0 pixels against the moves around it turned the camera by 50.0 degrees"));
    assertTrue(text, text.contains("degrees between two moves: something else moved it"));
    assertTrue(text, text.contains("The last 5 moves"));
    NavigationLog.clear();
  }
}

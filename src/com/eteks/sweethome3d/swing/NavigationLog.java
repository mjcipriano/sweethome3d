/*
 * NavigationLog.java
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The last moves of the pointer that turned the camera of a 3D view, with the angles of the camera
 * before and after each one. It tells where a jump of the view comes from: a move of the pointer
 * that the user didn't make, or a change of the camera between two moves.
 * @author Sweet Home 3D contributors
 */
public final class NavigationLog {
  private static final int CAPACITY = 3000;

  /** A move: {time in ms, dx, dy, yaw before, pitch before, yaw after, pitch after} in pixels and degrees. */
  private static final List<double []> entries = new ArrayList<double []>();
  private static final List<String>    sources = new ArrayList<String>();

  private NavigationLog() {
  }

  /**
   * Records a move of the pointer.
   * @param source what read it: <code>drag</code>, <code>look</code> (the mouse look), <code>recenter</code>
   *               (the pointer brought back to the center of the view) or <code>ignored</code>
   * @param yawBefore,pitchBefore the angles of the camera before the move, in radians
   * @param yawAfter,pitchAfter   its angles after it
   */
  public static synchronized void record(String source, int dx, int dy, float yawBefore, float pitchBefore,
                                         float yawAfter, float pitchAfter) {
    if (entries.size() >= CAPACITY) {
      entries.remove(0);
      sources.remove(0);
    }
    entries.add(new double [] {System.currentTimeMillis(), dx, dy, Math.toDegrees(yawBefore), Math.toDegrees(pitchBefore),
        Math.toDegrees(yawAfter), Math.toDegrees(pitchAfter)});
    sources.add(source);
  }

  /**
   * Forgets the moves recorded so far.
   */
  public static synchronized void clear() {
    entries.clear();
    sources.clear();
  }

  /**
   * Returns the jumps found among the moves recorded: each one as {index of the move, 0 if the camera
   * changed between two moves and 1 if a move turned it against the moves around it, the angle in degrees}.
   * A camera that changed by more than a degree between two moves of a gesture was written by something
   * else; a move over 30 pixels against the direction of the moves before and after it, less than 100 ms
   * apart, isn't one of the hand.
   */
  static synchronized List<double []> getJumps() {
    List<double []> jumps = new ArrayList<double []>();
    // The moves that turned the camera, without the pointer brought back to the center of the view
    List<Integer> moves = new ArrayList<Integer>();
    for (int i = 0; i < entries.size(); i++) {
      if (!"recenter".equals(sources.get(i)) && !"ignored".equals(sources.get(i))) {
        moves.add(Integer.valueOf(i));
      }
    }
    for (int k = 1; k < moves.size(); k++) {
      int index = moves.get(k).intValue();
      double [] previous = entries.get(moves.get(k - 1).intValue());
      double [] entry = entries.get(index);
      if (entry [0] - previous [0] > 100) {
        continue;
      }
      double between = Math.max(Math.abs(angle(entry [3] - previous [5])), Math.abs(entry [4] - previous [6]));
      if (between > 1) {
        jumps.add(new double [] {index, 0, between});
      }
      if (k + 1 < moves.size() && entries.get(moves.get(k + 1).intValue()) [0] - entry [0] <= 100) {
        double [] next = entries.get(moves.get(k + 1).intValue());
        for (int axis = 1; axis <= 2; axis++) {
          if (Math.abs(entry [axis]) > 30 && entry [axis] * previous [axis] < 0 && entry [axis] * next [axis] < 0) {
            jumps.add(new double [] {index, 1, Math.max(Math.abs(angle(entry [5] - entry [3])), Math.abs(entry [6] - entry [4]))});
            break;
          }
        }
      }
    }
    return jumps;
  }

  private static double angle(double degrees) {
    degrees %= 360;
    return degrees > 180 ? degrees - 360 : degrees < -180 ? degrees + 360 : degrees;
  }

  /**
   * Returns the jumps found and the last moves recorded, as a text.
   * @param maxCount the largest count of moves listed
   */
  public static synchronized String describe(int maxCount) {
    if (entries.isEmpty()) {
      return "Navigation log: no move of the pointer turned the camera of the 3D view yet (a drag, or the mouse look with M).";
    }
    List<double []> jumps = getJumps();
    StringBuilder text = new StringBuilder("Navigation log: " + entries.size() + " moves of the pointer recorded (the last "
        + CAPACITY + " are kept), " + jumps.size() + (jumps.size() == 1 ? " jump" : " jumps") + " found.");
    for (int i = 0; i < jumps.size() && i < 20; i++) {
      double [] jump = jumps.get(i);
      int index = (int)jump [0];
      text.append("\n- move ").append(index + 1).append(" (").append(sources.get(index)).append("): ")
          .append(jump [1] == 0
              ? String.format(Locale.ENGLISH, "the camera changed by %.1f degrees between two moves: something else moved it", jump [2])
              : String.format(Locale.ENGLISH, "a move of %.0f, %.0f pixels against the moves around it turned the camera by %.1f degrees",
                    entries.get(index) [1], entries.get(index) [2], jump [2]));
    }
    int start = Math.max(0, entries.size() - Math.max(1, maxCount));
    text.append("\nThe last ").append(entries.size() - start).append(" moves (ms since the first one listed, source, dx, dy in pixels, "
        + "yaw and pitch in degrees before -> after):");
    double origin = entries.get(start) [0];
    for (int i = start; i < entries.size(); i++) {
      double [] entry = entries.get(i);
      text.append(String.format(Locale.ENGLISH, "%n%d %6.0f %-8s %5.0f %5.0f  yaw %8.2f -> %8.2f  pitch %7.2f -> %7.2f", i + 1,
          entry [0] - origin, sources.get(i), entry [1], entry [2], entry [3], entry [5], entry [4], entry [6]));
    }
    return text.toString();
  }
}

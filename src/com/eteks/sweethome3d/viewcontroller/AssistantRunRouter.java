/*
 * AssistantRunRouter.java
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
package com.eteks.sweethome3d.viewcontroller;

import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.eteks.sweethome3d.model.Wall;

/**
 * Finds the way of a cable, a pipe or a duct along the walls of a level: the straight walls make a
 * network of lines joined where they meet, and a run goes from one point of it to an other by the
 * shortest way, so that it stays in the walls and turns where they turn.
 * @author Sweet Home 3D
 */
final class AssistantRunRouter {
  /**
   * An end of a run: a point of a wall, or a point of the plan that the closest walls are reached from.
   */
  static final class End {
    final double x;
    final double y;
    final Wall   wall;
    final double offset;

    /** A point of a wall, <code>offset</code> cm from its start. */
    End(Wall wall, double offset) {
      double length = wall.getLength();
      this.wall = wall;
      this.offset = Math.max(0, Math.min(length, offset));
      this.x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * this.offset / length;
      this.y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * this.offset / length;
    }

    /** A point of the plan. */
    End(double x, double y) {
      this.x = x;
      this.y = y;
      this.wall = null;
      this.offset = 0;
    }
  }

  /**
   * Tells which walls and which points a run keeps out of, and what a wall costs.
   */
  interface Rules {
    /**
     * Returns the cost of a cm along a part of a wall around its point (x, y): 1 as a rule, more for a
     * wall to avoid, or a negative value for a wall a run can't follow.
     */
    double getCost(Wall wall, double x, double y);

    /**
     * Returns <code>true</code> if a run can't cross the point (x, y) out of the walls.
     */
    boolean isKeptOut(double x, double y);
  }

  private static final double MERGE = 1;

  private final List<double []>    nodes = new ArrayList<double []>();
  private final List<List<double []>> edges = new ArrayList<List<double []>>();

  private AssistantRunRouter() {
  }

  private int getNode(double x, double y) {
    for (int i = 0; i < this.nodes.size(); i++) {
      double [] node = this.nodes.get(i);
      if (Math.abs(node [0] - x) <= MERGE && Math.abs(node [1] - y) <= MERGE) {
        return i;
      }
    }
    this.nodes.add(new double [] {x, y});
    this.edges.add(new ArrayList<double []>());
    return this.nodes.size() - 1;
  }

  private void addEdge(int from, int to, double cost) {
    if (from != to && cost >= 0) {
      this.edges.get(from).add(new double [] {to, cost});
      this.edges.get(to).add(new double [] {from, cost});
    }
  }

  private double getLength(int from, int to) {
    return Math.hypot(this.nodes.get(from) [0] - this.nodes.get(to) [0], this.nodes.get(from) [1] - this.nodes.get(to) [1]);
  }

  /**
   * Returns the points of the plan of the shortest way from <code>from</code> to <code>to</code> along the
   * straight walls among <code>walls</code>, or <code>null</code> if the walls don't join them.
   * @param reach the distance from an end that isn't in a wall to the walls it may join
   */
  static List<double []> route(Collection<Wall> walls, End from, End to, Rules rules, double reach) {
    AssistantRunRouter router = new AssistantRunRouter();
    List<Wall> straightWalls = new ArrayList<Wall>();
    for (Wall wall : walls) {
      if (wall.getArcExtent() == null && wall.getLength() >= 1) {
        straightWalls.add(wall);
      }
    }
    int fromNode = router.getNode(from.x, from.y);
    int toNode = router.getNode(to.x, to.y);
    End [] ends = {from, to};
    int [] endNodes = {fromNode, toNode};
    for (Wall wall : straightWalls) {
      double length = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      // The points of the wall where an other wall or an end of the run joins it
      List<Double> stops = new ArrayList<Double>();
      stops.add(Double.valueOf(0));
      stops.add(Double.valueOf(length));
      List<double []> links = new ArrayList<double []>();
      for (Wall other : straightWalls) {
        if (other == wall) {
          continue;
        }
        double gap = wall.getThickness() / 2 + other.getThickness() / 2 + 2;
        float [][] otherEnds = {{other.getXStart(), other.getYStart()}, {other.getXEnd(), other.getYEnd()}};
        for (float [] point : otherEnds) {
          double along = (point [0] - wall.getXStart()) * dx + (point [1] - wall.getYStart()) * dy;
          double aside = Math.abs((point [0] - wall.getXStart()) * dy - (point [1] - wall.getYStart()) * dx);
          if (along >= -gap && along <= length + gap && aside <= gap) {
            along = Math.max(0, Math.min(length, along));
            stops.add(Double.valueOf(along));
            links.add(new double [] {along, point [0], point [1]});
          }
        }
        // Where two walls cross
        double otherLength = other.getLength();
        double otherDx = (other.getXEnd() - other.getXStart()) / otherLength;
        double otherDy = (other.getYEnd() - other.getYStart()) / otherLength;
        double determinant = dx * otherDy - dy * otherDx;
        if (Math.abs(determinant) > 0.05) {
          double along = ((other.getXStart() - wall.getXStart()) * otherDy - (other.getYStart() - wall.getYStart()) * otherDx) / determinant;
          double otherAlong = ((other.getXStart() - wall.getXStart()) * dy - (other.getYStart() - wall.getYStart()) * dx) / determinant;
          if (along > 0 && along < length && otherAlong > 0 && otherAlong < otherLength) {
            stops.add(Double.valueOf(along));
          }
        }
      }
      for (int i = 0; i < ends.length; i++) {
        End end = ends [i];
        if (end.wall == wall) {
          stops.add(Double.valueOf(end.offset));
        } else if (end.wall == null) {
          double along = Math.max(0, Math.min(length, (end.x - wall.getXStart()) * dx + (end.y - wall.getYStart()) * dy));
          double x = wall.getXStart() + dx * along;
          double y = wall.getYStart() + dy * along;
          double distance = Math.hypot(end.x - x, end.y - y);
          if (distance <= reach && !isKeptOut(rules, end.x, end.y, x, y)) {
            stops.add(Double.valueOf(along));
            // Out of the walls, straight to the wall
            router.addEdge(endNodes [i], router.getNode(x, y), distance * 1.5 + 1);
          }
        }
      }
      Collections.sort(stops);
      int last = -1;
      double lastStop = 0;
      for (Double stop : stops) {
        int node = router.getNode(wall.getXStart() + dx * stop.doubleValue(), wall.getYStart() + dy * stop.doubleValue());
        if (last >= 0 && node != last) {
          double middle = (lastStop + stop.doubleValue()) / 2;
          double cost = rules != null ? rules.getCost(wall, wall.getXStart() + dx * middle, wall.getYStart() + dy * middle) : 1;
          if (cost > 0) {
            router.addEdge(last, node, router.getLength(last, node) * cost);
          }
        }
        last = node;
        lastStop = stop.doubleValue();
      }
      // From the end of a wall to the point of this wall it meets
      for (double [] link : links) {
        int node = router.getNode(wall.getXStart() + dx * link [0], wall.getYStart() + dy * link [0]);
        int other = router.getNode(link [1], link [2]);
        router.addEdge(node, other, router.getLength(node, other));
      }
    }
    return router.getPath(fromNode, toNode);
  }

  private static boolean isKeptOut(Rules rules, double x1, double y1, double x2, double y2) {
    if (rules != null) {
      double length = Math.hypot(x2 - x1, y2 - y1);
      int steps = Math.max(1, (int)(length / 10));
      for (int i = 0; i < steps; i++) {
        double t = (i + 0.5) / steps;
        if (rules.isKeptOut(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Returns the points of the cheapest way between two nodes, without the ones in line with their neighbors.
   */
  private List<double []> getPath(int from, int to) {
    int count = this.nodes.size();
    double [] costs = new double [count];
    int [] previous = new int [count];
    boolean [] done = new boolean [count];
    java.util.Arrays.fill(costs, Double.MAX_VALUE);
    java.util.Arrays.fill(previous, -1);
    costs [from] = 0;
    while (true) {
      int best = -1;
      for (int i = 0; i < count; i++) {
        if (!done [i] && costs [i] < Double.MAX_VALUE && (best < 0 || costs [i] < costs [best])) {
          best = i;
        }
      }
      if (best < 0 || best == to) {
        break;
      }
      done [best] = true;
      for (double [] edge : this.edges.get(best)) {
        int other = (int)edge [0];
        if (costs [best] + edge [1] < costs [other]) {
          costs [other] = costs [best] + edge [1];
          previous [other] = best;
        }
      }
    }
    if (costs [to] == Double.MAX_VALUE) {
      return null;
    }
    List<double []> path = new ArrayList<double []>();
    for (int node = to; node >= 0; node = previous [node]) {
      path.add(0, this.nodes.get(node));
    }
    return simplify(path);
  }

  /**
   * Returns a way without its points closer than 1 cm to the one before or in line with their neighbors.
   */
  static List<double []> simplify(List<double []> path) {
    List<double []> points = new ArrayList<double []>();
    for (double [] point : path) {
      if (points.isEmpty() || Math.hypot(points.get(points.size() - 1) [0] - point [0], points.get(points.size() - 1) [1] - point [1]) > 1) {
        points.add(point);
      }
    }
    for (int i = points.size() - 2; i >= 1; i--) {
      double [] before = points.get(i - 1);
      double [] after = points.get(i + 1);
      if (Line2D.ptSegDist(before [0], before [1], after [0], after [1], points.get(i) [0], points.get(i) [1]) < 0.5) {
        points.remove(i);
      }
    }
    return points;
  }
}

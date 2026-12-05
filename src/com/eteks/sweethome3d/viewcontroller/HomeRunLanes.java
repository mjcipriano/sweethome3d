/*
 * HomeRunLanes.java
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;

/**
 * Where the plan draws the runs - cables and pipes - of a level. The runs routed in the same wall are
 * stored on the same line, and would hide each other: the ones that share a line are drawn side by
 * side in lanes a few pixels apart, as the wires of a wiring diagram, in the order of their systems,
 * and keep that order around the corners. The points stored with the runs don't change; the plan
 * paints, picks and shows the handles of the runs where this class says, so that what is seen is what
 * is grabbed.
 * @author Sweet Home 3D
 */
public final class HomeRunLanes {
  /** The distance between two lanes, in pixels of the screen. */
  public static final float LANE_PIXELS = 4;
  /** The width a bundle of lanes keeps under, in pixels: its lanes come closer beyond. */
  private static final float BUNDLE_PIXELS = 44;
  private static final float MIN_LANE_PIXELS = 2.25f;

  private static final Map<Home, HomeRunLanes> CACHE = new WeakHashMap<Home, HomeRunLanes>();

  private final Level  level;
  private final float  scale;
  private final long   signature;
  private final Map<HomePieceOfFurniture, Lane> lanes = new IdentityHashMap<HomePieceOfFurniture, Lane>();
  private final List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();

  /** The way of one run as the plan draws it. */
  private static final class Lane {
    float [][] storedPoints;
    /** Where the handle of each stored point is shown. */
    float [][] points;
    /** The line drawn. */
    float [][] path;
    /** The index of the stored point each segment of the path starts from. */
    int []     pathSegments;
    boolean    shifted;
  }

  /** A straight part of a run: one or more segments that follow each other in the same direction. */
  private static final class Stretch {
    int     run;
    /** The indexes of its first and last points among the distinct points of its run. */
    int     first;
    int     last;
    /** Its direction turned towards the right or the bottom of the plan, and the normal at its left. */
    double  dx;
    double  dy;
    /** 1 if the run goes in that direction, -1 if it comes back. */
    int     way;
    /** Where its line is along its normal, and where it starts and ends along its direction. */
    double  position;
    double  start;
    double  end;
    float [] firstPoint;
    float [] lastPoint;
    int     cluster = -1;
    int     laneIndex;
    /** How far it is drawn from its line, along its normal. */
    double  offset;
  }

  /**
   * Returns the lanes of the runs a plan shows at a level, computed once as long as the runs, what
   * the plan shows of them and its scale don't change.
   * @param scale the count of pixels of a centimeter of the plan
   */
  public static synchronized HomeRunLanes getInstance(Home home, Level level, float scale) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collectRuns(home.getFurniture(), level, pieces);
    String preset = home.getProperty(HomeSystems.PRESET_PROPERTY);
    String hidden = home.getProperty(HomeSystems.HIDDEN_IN_PLAN_PROPERTY);
    long signature = 17 + (preset != null ? preset.hashCode() : 0);
    signature = signature * 31 + (hidden != null ? hidden.hashCode() : 0);
    for (HomePieceOfFurniture piece : pieces) {
      signature = signature * 31 + System.identityHashCode(piece);
      signature = signature * 31 + piece.getProperty(AssistantDeviceCommands.RUN_PROPERTY).hashCode();
    }
    HomeRunLanes lanes = CACHE.get(home);
    if (lanes == null || lanes.level != level || lanes.scale != scale || lanes.signature != signature
        || lanes.runs.size() != pieces.size()) {
      lanes = new HomeRunLanes(home, level, scale, signature, pieces);
      CACHE.put(home, lanes);
    }
    return lanes;
  }

  private static void collectRuns(List<HomePieceOfFurniture> furniture, Level level, List<HomePieceOfFurniture> runs) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof HomeFurnitureGroup) {
        collectRuns(((HomeFurnitureGroup)piece).getFurniture(), level, runs);
      } else if (piece.getProperty(AssistantDeviceCommands.RUN_PROPERTY) != null && piece.isVisible() && piece.isAtLevel(level)) {
        runs.add(piece);
      }
    }
  }

  private HomeRunLanes(Home home, Level level, float scale, long signature, List<HomePieceOfFurniture> pieces) {
    this.level = level;
    this.scale = scale;
    this.signature = signature;
    this.runs.addAll(pieces);
    String preset = HomeSystems.getPreset(home.getProperty(HomeSystems.PRESET_PROPERTY));
    final List<String> layers = HomeSystems.getLayers();
    // The runs the plan shows, in the order of their lanes: by system, then as they were added
    final List<HomePieceOfFurniture> shown = new ArrayList<HomePieceOfFurniture>();
    final List<String> systems = new ArrayList<String>();
    final List<float [][]> distinctPoints = new ArrayList<float [][]>();
    final List<int []> distinctIndexes = new ArrayList<int []>();
    List<Integer> order = new ArrayList<Integer>();
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
      if (run == null || run.get("system") == null) {
        continue;
      }
      String system = run.get("system") + ("hot".equals(run.get("temperature")) ? ".hot" : "");
      float [][] points = HomeSystems.getRunPoints(piece);
      if (points == null || points.length < 2 || !HomeSystems.isRunShown(piece, preset)
          || HomeSystems.isLayerHidden(home, run.get("system").toString(), true)) {
        continue;
      }
      // Two points at the same place are the two ends of a part that goes up or down
      int [] indexes = new int [points.length];
      List<float []> distinct = new ArrayList<float []>();
      for (int i = 0; i < points.length; i++) {
        if (i == 0 || Math.abs(points [i][0] - points [i - 1][0]) + Math.abs(points [i][1] - points [i - 1][1]) >= 0.5f) {
          distinct.add(points [i]);
        }
        indexes [i] = distinct.size() - 1;
      }
      Lane lane = new Lane();
      lane.storedPoints = points;
      this.lanes.put(piece, lane);
      order.add(Integer.valueOf(shown.size()));
      shown.add(piece);
      systems.add(system);
      distinctPoints.add(distinct.toArray(new float [distinct.size()][]));
      distinctIndexes.add(indexes);
    }
    Collections.sort(order, new Comparator<Integer>() {
        public int compare(Integer run1, Integer run2) {
          String system1 = systems.get(run1.intValue());
          String system2 = systems.get(run2.intValue());
          int layer1 = layers.indexOf(system1.replace(".hot", ""));
          int layer2 = layers.indexOf(system2.replace(".hot", ""));
          return layer1 != layer2 ? layer1 - layer2
              : !system1.equals(system2) ? system1.compareTo(system2)
              : run1.intValue() - run2.intValue();
        }
      });
    int [] ranks = new int [shown.size()];
    for (int i = 0; i < order.size(); i++) {
      ranks [order.get(i).intValue()] = i;
    }

    double unit = 1 / scale;
    // The straight parts of the runs; a duct is drawn as wide as it is, and stays where it is
    List<Stretch> stretches = new ArrayList<Stretch>();
    List<List<Stretch>> runStretches = new ArrayList<List<Stretch>>();
    for (int r = 0; r < shown.size(); r++) {
      float [][] points = distinctPoints.get(r);
      List<Stretch> list = new ArrayList<Stretch>();
      Stretch stretch = null;
      double lastX = 0;
      double lastY = 0;
      for (int i = 1; i < points.length; i++) {
        double dx = points [i][0] - points [i - 1][0];
        double dy = points [i][1] - points [i - 1][1];
        double length = Math.hypot(dx, dy);
        dx /= length;
        dy /= length;
        if (stretch != null && Math.abs(dx * lastY - dy * lastX) < 0.02 && dx * lastX + dy * lastY > 0) {
          stretch.last = i;
        } else {
          stretch = new Stretch();
          stretch.run = r;
          stretch.first = i - 1;
          stretch.last = i;
          list.add(stretch);
          lastX = dx;
          lastY = dy;
        }
      }
      for (Stretch s : list) {
        float [] first = points [s.first];
        float [] last = points [s.last];
        double dx = last [0] - first [0];
        double dy = last [1] - first [1];
        double length = Math.hypot(dx, dy);
        dx /= length;
        dy /= length;
        s.way = dx > 1E-6 || Math.abs(dx) <= 1E-6 && dy > 0 ? 1 : -1;
        s.dx = dx * s.way;
        s.dy = dy * s.way;
        s.position = -s.dy * first [0] + s.dx * first [1];
        double start = s.dx * first [0] + s.dy * first [1];
        double end = s.dx * last [0] + s.dy * last [1];
        s.start = Math.min(start, end);
        s.end = Math.max(start, end);
        s.firstPoint = first;
        s.lastPoint = last;
      }
      runStretches.add(list);
      if (!systems.get(r).startsWith("hvac")) {
        stretches.addAll(list);
      }
    }

    // The stretches of different runs that lie on the same line for a while share a bundle
    double tolerance = Math.max(2, 1.5 * unit);
    double minOverlap = 3 * LANE_PIXELS * unit;
    int [] parents = new int [stretches.size()];
    for (int i = 0; i < parents.length; i++) {
      parents [i] = i;
    }
    boolean [] bundled = new boolean [stretches.size()];
    for (int i = 0; i < stretches.size(); i++) {
      Stretch s1 = stretches.get(i);
      for (int j = i + 1; j < stretches.size(); j++) {
        Stretch s2 = stretches.get(j);
        if (s1.run != s2.run && isSameLine(s1, s2, tolerance, minOverlap)) {
          bundled [i] = true;
          bundled [j] = true;
          int root1 = find(parents, i);
          int root2 = find(parents, j);
          if (root1 != root2) {
            parents [root2] = root1;
          }
        }
      }
    }
    List<List<Stretch>> clusters = new ArrayList<List<Stretch>>();
    Map<Integer, Integer> clusterIndexes = new java.util.HashMap<Integer, Integer>();
    for (int i = 0; i < stretches.size(); i++) {
      if (bundled [i]) {
        Integer root = Integer.valueOf(find(parents, i));
        Integer index = clusterIndexes.get(root);
        if (index == null) {
          index = Integer.valueOf(clusters.size());
          clusterIndexes.put(root, index);
          clusters.add(new ArrayList<Stretch>());
        }
        stretches.get(i).cluster = index.intValue();
        clusters.get(index.intValue()).add(stretches.get(i));
      }
    }

    // The stretches of a bundle are measured along the same direction
    for (List<Stretch> cluster : clusters) {
      Stretch reference = cluster.get(0);
      for (Stretch s : cluster) {
        if (s.dx * reference.dx + s.dy * reference.dy < 0) {
          s.dx = -s.dx;
          s.dy = -s.dy;
          s.way = -s.way;
          s.position = -s.position;
          double start = s.start;
          s.start = -s.end;
          s.end = -start;
        }
      }
    }

    // In a bundle, a run is beyond every run before it in the order that goes along with it
    final int [] finalRanks = ranks;
    int [] lastLanes = new int [clusters.size()];
    for (int c = 0; c < clusters.size(); c++) {
      List<Stretch> cluster = clusters.get(c);
      Collections.sort(cluster, new Comparator<Stretch>() {
          public int compare(Stretch s1, Stretch s2) {
            return finalRanks [s1.run] != finalRanks [s2.run] ? finalRanks [s1.run] - finalRanks [s2.run] : s1.first - s2.first;
          }
        });
      for (int i = 0; i < cluster.size(); i++) {
        Stretch s = cluster.get(i);
        s.laneIndex = 0;
        for (int j = 0; j < i; j++) {
          Stretch before = cluster.get(j);
          if (before.run == s.run) {
            if (overlap(before, s) > 0) {
              s.laneIndex = Math.max(s.laneIndex, before.laneIndex);
            }
          } else if (overlap(before, s) > minOverlap / 2) {
            s.laneIndex = Math.max(s.laneIndex, before.laneIndex + 1);
          }
        }
        lastLanes [c] = Math.max(lastLanes [c], s.laneIndex);
      }
    }

    // The side of each bundle its first lane is at, the same along the way of a run that goes from a
    // bundle to an other: a run at the left of an other one stays at its left around the corner
    int [] sides = new int [clusters.size()];
    List<List<int []>> links = new ArrayList<List<int []>>();
    for (int c = 0; c < clusters.size(); c++) {
      links.add(new ArrayList<int []>());
    }
    for (List<Stretch> list : runStretches) {
      Stretch previous = null;
      for (Stretch s : list) {
        if (s.cluster >= 0) {
          if (previous != null && previous.cluster != s.cluster) {
            int relation = previous.way * s.way;
            links.get(previous.cluster).add(new int [] {s.cluster, relation});
            links.get(s.cluster).add(new int [] {previous.cluster, relation});
          }
          previous = s;
        }
      }
    }
    for (int c = 0; c < clusters.size(); c++) {
      if (sides [c] == 0) {
        sides [c] = 1;
        List<Integer> queue = new ArrayList<Integer>();
        queue.add(Integer.valueOf(c));
        for (int i = 0; i < queue.size(); i++) {
          int cluster = queue.get(i).intValue();
          for (int [] link : links.get(cluster)) {
            if (sides [link [0]] == 0) {
              sides [link [0]] = sides [cluster] * link [1];
              queue.add(Integer.valueOf(link [0]));
            }
          }
        }
      }
    }
    for (int c = 0; c < clusters.size(); c++) {
      double spacing = Math.max(MIN_LANE_PIXELS, Math.min(LANE_PIXELS, BUNDLE_PIXELS / lastLanes [c])) * unit;
      for (Stretch s : clusters.get(c)) {
        s.offset = (s.laneIndex - lastLanes [c] / 2.) * spacing * sides [c];
      }
    }

    // The points and the line of each run
    for (int r = 0; r < shown.size(); r++) {
      layout(this.lanes.get(shown.get(r)), distinctPoints.get(r), distinctIndexes.get(r), runStretches.get(r));
    }
  }

  private static int find(int [] parents, int index) {
    while (parents [index] != index) {
      parents [index] = parents [parents [index]];
      index = parents [index];
    }
    return index;
  }

  private static double overlap(Stretch s1, Stretch s2) {
    return Math.min(s1.end, s2.end) - Math.max(s1.start, s2.start);
  }

  private static boolean isSameLine(Stretch s1, Stretch s2, double tolerance, double minOverlap) {
    if (Math.abs(s1.dx * s2.dy - s1.dy * s2.dx) >= 0.02) {
      return false;
    }
    // The second one along the direction of the first one, and how far from its line
    double start2 = s1.dx * s2.firstPoint [0] + s1.dy * s2.firstPoint [1];
    double end2 = s1.dx * s2.lastPoint [0] + s1.dy * s2.lastPoint [1];
    double distanceStart2 = -s1.dy * s2.firstPoint [0] + s1.dx * s2.firstPoint [1] - s1.position;
    double distanceEnd2 = -s1.dy * s2.lastPoint [0] + s1.dx * s2.lastPoint [1] - s1.position;
    double start = Math.max(s1.start, Math.min(start2, end2));
    double end = Math.min(s1.end, Math.max(start2, end2));
    if (end - start < minOverlap || Math.abs(end2 - start2) < 1E-6) {
      return false;
    }
    // The distance between the two lines at the middle of the part they share
    double t = ((start + end) / 2 - start2) / (end2 - start2);
    return Math.abs(distanceStart2 + t * (distanceEnd2 - distanceStart2)) <= tolerance;
  }

  /**
   * Computes where the points of a run are shown, and the line drawn through them.
   */
  private static void layout(Lane lane, float [][] points, int [] indexes, List<Stretch> stretches) {
    float [][] shown = new float [points.length][];
    List<float []> path = new ArrayList<float []>();
    List<Integer> pathPoints = new ArrayList<Integer>();
    boolean shifted = false;
    for (int k = 0; k < stretches.size(); k++) {
      Stretch s = stretches.get(k);
      double offsetX = -s.dy * s.offset;
      double offsetY = s.dx * s.offset;
      shifted |= s.offset != 0;
      for (int i = s.first + (k == 0 ? 0 : 1); i < s.last; i++) {
        shown [i] = new float [] {(float)(points [i][0] + offsetX), (float)(points [i][1] + offsetY)};
      }
      if (k == stretches.size() - 1) {
        shown [s.last] = new float [] {(float)(points [s.last][0] + offsetX), (float)(points [s.last][1] + offsetY)};
      } else {
        // The corner: where the two lines drawn meet
        Stretch next = stretches.get(k + 1);
        double nextOffsetX = -next.dy * next.offset;
        double nextOffsetY = next.dx * next.offset;
        float [] corner = points [s.last];
        double cross = s.dx * next.dy - s.dy * next.dx;
        double x = corner [0] + (offsetX + nextOffsetX) / 2;
        double y = corner [1] + (offsetY + nextOffsetY) / 2;
        if (Math.abs(cross) > 0.05) {
          double t = ((nextOffsetX - offsetX) * next.dy - (nextOffsetY - offsetY) * next.dx) / cross;
          double limit = 4 * Math.max(Math.abs(s.offset), Math.abs(next.offset));
          t = Math.max(-limit, Math.min(limit, t));
          x = corner [0] + offsetX + t * s.dx;
          y = corner [1] + offsetY + t * s.dy;
        }
        shown [s.last] = new float [] {(float)x, (float)y};
      }
    }
    for (int i = 0; i < shown.length; i++) {
      path.add(shown [i]);
      pathPoints.add(Integer.valueOf(i));
    }
    // An end stays on its device: the line leaves it at an angle to reach its lane
    if (!stretches.isEmpty()) {
      Stretch first = stretches.get(0);
      double reach = Math.abs(first.offset);
      if (reach > 0 && first.end - first.start > 3 * reach) {
        float [] end = points [0];
        shown [0] = end;
        path.set(0, new float [] {(float)(end [0] - first.dy * first.offset + first.dx * first.way * reach),
                                  (float)(end [1] + first.dx * first.offset + first.dy * first.way * reach)});
        path.add(0, end);
        pathPoints.add(0, Integer.valueOf(0));
      }
      Stretch last = stretches.get(stretches.size() - 1);
      reach = Math.abs(last.offset);
      if (reach > 0 && last.end - last.start > 3 * reach) {
        float [] end = points [points.length - 1];
        shown [points.length - 1] = end;
        path.set(path.size() - 1, new float [] {(float)(end [0] - last.dy * last.offset - last.dx * last.way * reach),
                                                (float)(end [1] + last.dx * last.offset - last.dy * last.way * reach)});
        path.add(end);
        pathPoints.add(Integer.valueOf(points.length - 2));
      }
    }
    lane.shifted = shifted;
    lane.points = new float [indexes.length][];
    // The last stored point at the place of each distinct point
    int [] storedIndexes = new int [points.length];
    for (int i = 0; i < indexes.length; i++) {
      lane.points [i] = shown [indexes [i]];
      storedIndexes [indexes [i]] = i;
    }
    lane.path = path.toArray(new float [path.size()][]);
    lane.pathSegments = new int [lane.path.length - 1];
    for (int i = 0; i < lane.pathSegments.length; i++) {
      int point = Math.min(pathPoints.get(i).intValue(), points.length - 2);
      lane.pathSegments [i] = storedIndexes [point];
    }
  }

  /**
   * Returns the points of the line the plan draws for a run, or <code>null</code> if it doesn't show it.
   */
  public float [][] getPath(HomePieceOfFurniture run) {
    Lane lane = this.lanes.get(run);
    return lane != null ? lane.path : null;
  }

  /**
   * Returns where the plan shows each point stored with a run, or <code>null</code> if it doesn't show the run.
   */
  public float [][] getPoints(HomePieceOfFurniture run) {
    Lane lane = this.lanes.get(run);
    return lane != null ? lane.points : null;
  }

  /**
   * Returns <code>true</code> if a run is drawn beside the line of its points, in a lane.
   */
  public boolean isShifted(HomePieceOfFurniture run) {
    Lane lane = this.lanes.get(run);
    return lane != null && lane.shifted;
  }

  /**
   * Returns the segment of a run whose drawn line is the closest to a point of the plan as {index of
   * the stored point it starts from, distance of its drawn line to the point, x and y of the closest
   * point of the stored segment}, or <code>null</code> if the plan doesn't show the run.
   */
  public double [] getClosestSegment(HomePieceOfFurniture run, double x, double y) {
    Lane lane = this.lanes.get(run);
    if (lane == null) {
      return null;
    }
    int closest = -1;
    double closestDistance = Double.MAX_VALUE;
    for (int i = 0; i < lane.pathSegments.length; i++) {
      double distance = getClosestPoint(lane.path [i], lane.path [i + 1], x, y) [2];
      if (distance < closestDistance) {
        closestDistance = distance;
        closest = lane.pathSegments [i];
      }
    }
    if (closest < 0) {
      return null;
    }
    // On the stored segment, where a point added to the run goes
    int end = closest + 1;
    while (end < lane.storedPoints.length - 1
           && Math.abs(lane.storedPoints [end][0] - lane.storedPoints [closest][0])
              + Math.abs(lane.storedPoints [end][1] - lane.storedPoints [closest][1]) < 0.5f) {
      end++;
    }
    double [] point = getClosestPoint(lane.storedPoints [closest], lane.storedPoints [end], x, y);
    return new double [] {closest, closestDistance, point [0], point [1]};
  }

  private static double [] getClosestPoint(float [] start, float [] end, double x, double y) {
    double dx = end [0] - start [0];
    double dy = end [1] - start [1];
    double lengthSquare = dx * dx + dy * dy;
    double t = lengthSquare > 0 ? Math.max(0, Math.min(1, ((x - start [0]) * dx + (y - start [1]) * dy) / lengthSquare)) : 0;
    double closestX = start [0] + t * dx;
    double closestY = start [1] + t * dy;
    return new double [] {closestX, closestY, Math.hypot(closestX - x, closestY - y)};
  }

  /**
   * Returns the distance from a point of the plan to the line drawn for a run, or a very large one if
   * the plan doesn't show it.
   */
  public double getDistance(HomePieceOfFurniture run, double x, double y) {
    Lane lane = this.lanes.get(run);
    double closestDistance = Double.MAX_VALUE;
    if (lane != null) {
      for (int i = 0; i < lane.path.length - 1; i++) {
        closestDistance = Math.min(closestDistance, getClosestPoint(lane.path [i], lane.path [i + 1], x, y) [2]);
      }
    }
    return closestDistance;
  }

  /**
   * Returns <code>true</code> if a point of the plan is on the line drawn for a run, at <code>margin</code> cm at most.
   */
  public boolean isRunAt(HomePieceOfFurniture run, double x, double y, double margin) {
    return getDistance(run, x, y) <= margin;
  }

  private double []             lastPoint;
  private HomePieceOfFurniture  lastRun;

  /**
   * Returns the run whose drawn line is the closest to a point of the plan, at <code>margin</code> cm
   * at most, or <code>null</code>: among the runs of a bundle, the one under the pointer.
   */
  public synchronized HomePieceOfFurniture getRunAt(double x, double y, double margin) {
    if (this.lastPoint != null && this.lastPoint [0] == x && this.lastPoint [1] == y && this.lastPoint [2] == margin) {
      return this.lastRun;
    }
    HomePieceOfFurniture closest = null;
    double closestDistance = margin;
    // The last one drawn first, as it is the one seen where two lines cross
    for (int i = this.runs.size() - 1; i >= 0; i--) {
      HomePieceOfFurniture run = this.runs.get(i);
      if (this.lanes.containsKey(run)) {
        double distance = getDistance(run, x, y);
        if (distance <= margin && (closest == null || distance < closestDistance - 1E-3)) {
          closestDistance = distance;
          closest = run;
        }
      }
    }
    this.lastPoint = new double [] {x, y, margin};
    this.lastRun = closest;
    return closest;
  }
}

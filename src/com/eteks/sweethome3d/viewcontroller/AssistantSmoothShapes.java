/*
 * AssistantSmoothShapes.java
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
package com.eteks.sweethome3d.viewcontroller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The curved shapes of the parts of a piece built by <code>create_furniture</code>: a section carried
 * along a curve, a profile turned around an axis, a ring, a capsule, a box with rounded edges and a cushion.
 * Points are in the frame of a part: x to its right, y to its front, z upward.
 * @author Sweet Home 3D assistant
 */
final class AssistantSmoothShapes {
  /** The most rings a sweep is made of. */
  static final int MAX_RINGS = 240;

  private AssistantSmoothShapes() {
  }

  // ---- Vectors ----

  private static double [] sub(double [] a, double [] b) {
    return new double [] {a [0] - b [0], a [1] - b [1], a [2] - b [2]};
  }

  private static double [] add(double [] a, double [] b, double scale) {
    return new double [] {a [0] + b [0] * scale, a [1] + b [1] * scale, a [2] + b [2] * scale};
  }

  private static double dot(double [] a, double [] b) {
    return a [0] * b [0] + a [1] * b [1] + a [2] * b [2];
  }

  private static double [] cross(double [] a, double [] b) {
    return new double [] {a [1] * b [2] - a [2] * b [1], a [2] * b [0] - a [0] * b [2], a [0] * b [1] - a [1] * b [0]};
  }

  private static double length(double [] a) {
    return Math.sqrt(dot(a, a));
  }

  /**
   * Returns <code>a</code> with a length of 1, or <code>null</code> if it has no length.
   */
  private static double [] unit(double [] a) {
    double length = length(a);
    return length < 1E-9 ? null : new double [] {a [0] / length, a [1] / length, a [2] / length};
  }

  /**
   * Returns <code>vector</code> turned as <code>from</code> has to be turned to become <code>to</code>, both of length 1.
   */
  private static double [] turn(double [] vector, double [] from, double [] to) {
    double [] axis = cross(from, to);
    double sin = length(axis);
    double cos = dot(from, to);
    if (sin < 1E-9) {
      return vector;
    }
    axis = new double [] {axis [0] / sin, axis [1] / sin, axis [2] / sin};
    // Rodrigues' formula
    double [] crossed = cross(axis, vector);
    double along = dot(axis, vector) * (1 - cos);
    return new double [] {vector [0] * cos + crossed [0] * sin + axis [0] * along,
                          vector [1] * cos + crossed [1] * sin + axis [1] * along,
                          vector [2] * cos + crossed [2] * sin + axis [2] * along};
  }

  private static int addVertex(AssistantMeshBuilder mesh, double [] point) {
    return mesh.addVertex((float)point [0], (float)point [2], (float)point [1]);
  }

  /**
   * Adds a face seen from the side that <code>normal</code> points to.
   */
  private static void addFace(AssistantMeshBuilder mesh, int [] indices, AssistantMeshBuilder.Material material,
                              boolean smooth, double [] normal) {
    float [] faceNormal = mesh.getNormal(indices);
    if (faceNormal == null) {
      return;
    }
    if (faceNormal [0] * normal [0] + faceNormal [1] * normal [2] + faceNormal [2] * normal [1] < 0) {
      AssistantMeshBuilder.reverse(indices);
    }
    mesh.addFace(indices, material, smooth);
  }

  /**
   * Adds a face of a curved surface seen from the side that <code>normal</code> points to,
   * with the place of its vertices on that surface laid flat.
   */
  private static void addFace(AssistantMeshBuilder mesh, int [] indices, double [][] surface, double periodX, double periodY,
                              AssistantMeshBuilder.Material material, boolean smooth, double [] normal) {
    float [] faceNormal = mesh.getNormal(indices);
    if (faceNormal == null) {
      return;
    }
    float [][] places = new float [surface.length][];
    boolean reversed = faceNormal [0] * normal [0] + faceNormal [1] * normal [2] + faceNormal [2] * normal [1] < 0;
    for (int i = 0; i < places.length; i++) {
      double [] place = surface [reversed ? places.length - 1 - i : i];
      places [i] = new float [] {(float)place [0], (float)place [1]};
    }
    if (reversed) {
      AssistantMeshBuilder.reverse(indices);
    }
    mesh.addSurfaceFace(indices, material, smooth, places, (float)periodX, (float)periodY);
  }

  /**
   * Adds a face seen from the side opposite to <code>inside</code>.
   */
  private static void addFaceAround(AssistantMeshBuilder mesh, int [] indices, AssistantMeshBuilder.Material material,
                                    boolean smooth, double [] inside) {
    float [] center = mesh.getCenter(indices);
    addFace(mesh, indices, material, smooth, new double [] {center [0] - inside [0], center [2] - inside [1], center [1] - inside [2]});
  }

  /**
   * Adds a face of a curved surface seen from the side opposite to <code>inside</code>.
   */
  private static void addFaceAround(AssistantMeshBuilder mesh, int [] indices, double [][] surface, double periodY,
                                    AssistantMeshBuilder.Material material, boolean smooth, double [] inside) {
    float [] center = mesh.getCenter(indices);
    addFace(mesh, indices, surface, 0, periodY, material, smooth,
        new double [] {center [0] - inside [0], center [2] - inside [1], center [1] - inside [2]});
  }

  // ---- Curves ----

  /**
   * Returns points along the centripetal Catmull-Rom curve that goes through <code>points</code>,
   * which don't repeat: <code>steps</code> for each span, and the last point of an open curve.
   */
  static List<double []> getCurve(List<double []> points, boolean closed, int steps) {
    int count = points.size();
    List<double []> curve = new ArrayList<double []>();
    int spans = closed ? count : count - 1;
    for (int i = 0; i < spans; i++) {
      double [] p1 = points.get(i);
      double [] p2 = points.get((i + 1) % count);
      double [] p0 = closed ? points.get((i + count - 1) % count) : i > 0 ? points.get(i - 1) : add(p1, sub(p1, p2), 1);
      double [] p3 = closed ? points.get((i + 2) % count) : i + 2 < count ? points.get(i + 2) : add(p2, sub(p2, p1), 1);
      double t1 = Math.max(1E-4, Math.sqrt(length(sub(p1, p0))));
      double t2 = t1 + Math.max(1E-4, Math.sqrt(length(sub(p2, p1))));
      double t3 = t2 + Math.max(1E-4, Math.sqrt(length(sub(p3, p2))));
      for (int step = 0; step < steps; step++) {
        double t = t1 + (t2 - t1) * step / steps;
        double [] a1 = mix(p0, p1, 0, t1, t);
        double [] a2 = mix(p1, p2, t1, t2, t);
        double [] a3 = mix(p2, p3, t2, t3, t);
        double [] b1 = mix(a1, a2, 0, t2, t);
        double [] b2 = mix(a2, a3, t1, t3, t);
        curve.add(step == 0 ? p1 : mix(b1, b2, t1, t2, t));
      }
    }
    if (!closed) {
      curve.add(points.get(count - 1));
    }
    return curve;
  }

  private static double [] mix(double [] a, double [] b, double ta, double tb, double t) {
    double share = (t - ta) / (tb - ta);
    return new double [] {a [0] + (b [0] - a [0]) * share, a [1] + (b [1] - a [1]) * share, a [2] + (b [2] - a [2]) * share};
  }

  /**
   * Returns <code>points</code> without the ones that repeat the point before them.
   */
  static List<double []> getDistinctPoints(List<float []> points, boolean closed) {
    List<double []> distinct = new ArrayList<double []>();
    for (float [] point : points) {
      double [] next = {point [0], point [1], point.length > 2 ? point [2] : 0};
      if (distinct.isEmpty() || length(sub(next, distinct.get(distinct.size() - 1))) > 0.01) {
        distinct.add(next);
      }
    }
    if (closed && distinct.size() > 2 && length(sub(distinct.get(0), distinct.get(distinct.size() - 1))) <= 0.01) {
      distinct.remove(distinct.size() - 1);
    }
    return distinct;
  }

  // ---- Sweep ----

  /**
   * Adds a section carried along a path.
   * @param path     the points (x, y, z) of the path, 2 at least
   * @param closed   <code>true</code> if the path comes back to its first point
   * @param curved   <code>true</code> if the path is the curve through its points, <code>false</code>
   *                 if it is made of straight segments cut at an angle where they meet
   * @param segments the count of rings along a curved path, or 0 for a count from its points
   * @param section  the points (u, v) of the section around the path, in order
   * @param round    <code>true</code> if the section has no edges
   * @param up       the direction that v keeps along the path, or <code>null</code> if the section
   *                 turns as little as it can from a point to the next
   * @param taper    the scales of the section at the start and at the end of the path
   * @param caps     flat, round (a section without edges only) or none
   * @return <code>false</code> if nothing could be built
   */
  static boolean addSweep(AssistantMeshBuilder mesh, AssistantMeshBuilder.Material material, List<double []> path,
                          boolean closed, boolean curved, int segments, double [][] section, boolean round,
                          double [] up, double [] taper, String caps) {
    if (path.size() < 2) {
      return false;
    }
    closed &= path.size() > 2;
    curved &= path.size() > 2;
    List<double []> points = path;
    if (curved) {
      int spans = closed ? path.size() : path.size() - 1;
      int steps = segments > 0 ? Math.max(1, Math.round((float)segments / spans)) : 8;
      steps = Math.max(1, Math.min(steps, MAX_RINGS / spans));
      points = getCurve(path, closed, steps);
    }
    int count = points.size();
    int spans = closed ? count : count - 1;
    // The direction of each span, and how far along the path it starts
    double [][] directions = new double [spans][];
    double [] distances = new double [spans + 1];
    for (int i = 0; i < spans; i++) {
      double [] span = sub(points.get((i + 1) % count), points.get(i));
      directions [i] = unit(span);
      if (directions [i] == null) {
        return false;
      }
      distances [i + 1] = distances [i] + length(span);
    }
    // The plane of each ring: across the path where it curves, half way between two segments where they meet
    double [][] planes = new double [closed ? count : count][];
    for (int i = 0; i < count; i++) {
      double [] before = closed || i > 0 ? directions [(i + spans - 1) % spans] : null;
      double [] after = closed || i < spans ? directions [i % spans] : null;
      planes [i] = before == null ? after : after == null ? before : unit(add(before, after, 1));
      if (planes [i] == null) {
        // The path comes back on itself
        planes [i] = after;
      }
    }
    // The axes of the section along the path
    double [] upward = up != null ? unit(up) : null;
    double [][] axisU = new double [spans][];
    double [][] axisV = new double [spans][];
    for (int i = 0; i < spans; i++) {
      double [] direction = directions [i];
      if (upward != null) {
        double [] v = unit(add(upward, direction, -dot(upward, direction)));
        if (v == null) {
          v = i > 0 ? axisV [i - 1] : null;
        }
        if (v != null) {
          v = unit(add(v, direction, -dot(v, direction)));
        }
        if (v != null) {
          axisV [i] = v;
          axisU [i] = cross(v, direction);
          continue;
        }
      }
      if (i == 0 || axisU [i - 1] == null) {
        // Its width horizontal across the path
        double horizontal = Math.hypot(direction [0], direction [1]);
        axisU [i] = horizontal < 1E-4 ? new double [] {1, 0, 0} : new double [] {-direction [1] / horizontal, direction [0] / horizontal, 0};
      } else {
        axisU [i] = unit(turn(axisU [i - 1], directions [i - 1], direction));
      }
      axisV [i] = cross(direction, axisU [i]);
    }
    if (closed && upward == null) {
      // Share between the spans the twist left where the path closes
      double [] back = unit(turn(axisU [spans - 1], directions [spans - 1], directions [0]));
      double twist = Math.atan2(dot(cross(back, axisU [0]), directions [0]), dot(back, axisU [0]));
      for (int i = 1; i < spans; i++) {
        double angle = twist * i / spans;
        double [] u = add(new double [] {axisU [i][0] * Math.cos(angle), axisU [i][1] * Math.cos(angle), axisU [i][2] * Math.cos(angle)},
            axisV [i], Math.sin(angle));
        axisU [i] = u;
        axisV [i] = cross(directions [i], u);
      }
    }

    double total = distances [spans];
    int sides = section.length;
    // The vertices of the rings: shared along a curve and around a section without edges
    boolean flatCaps = !"none".equals(caps) && !closed;
    boolean roundCaps = "round".equals(caps) && round && !closed;
    int [][][] rings = new int [spans][2][];
    int [] sharedRing = null;
    for (int i = 0; i < spans; i++) {
      for (int end = 0; end < 2; end++) {
        int point = (i + end) % count;
        if (curved && end == 0 && i > 0) {
          rings [i][0] = rings [i - 1][1];
          continue;
        } else if (curved && end == 1 && closed && i == spans - 1) {
          rings [i][1] = rings [0][0];
          continue;
        }
        double scale = taper [0] + (taper [1] - taper [0]) * (total > 0 ? distances [i + end] / total : 0);
        double [] plane = planes [point];
        double slope = dot(directions [i], plane);
        if (slope < 0.2) {
          // Too sharp a turn to be cut at an angle
          plane = directions [i];
          slope = 1;
        }
        // In a curve, the section turns with the middle of its two spans
        double [] u = axisU [i];
        double [] v = axisV [i];
        if (curved && end == 1 && (closed || i < spans - 1)) {
          int next = (i + 1) % spans;
          u = unit(add(axisU [i], axisU [next], 1));
          v = unit(add(axisV [i], axisV [next], 1));
          if (u == null || v == null) {
            u = axisU [i];
            v = axisV [i];
          }
        }
        int [] ring = new int [round ? sides : 2 * sides];
        for (int side = 0; side < ring.length; side++) {
          // The sides of a section with edges don't share their corners
          double [] corner = section [round ? side : ((side + 1) / 2) % sides];
          double [] offset = add(new double [] {u [0] * corner [0] * scale, u [1] * corner [0] * scale, u [2] * corner [0] * scale},
              v, corner [1] * scale);
          if (!curved) {
            // Slide along the segment to the plane where it meets the next one
            offset = add(offset, directions [i], -dot(offset, plane) / slope);
          }
          ring [side] = addVertex(mesh, add(points.get(point), offset, 1));
        }
        rings [i][end] = ring;
      }
    }
    // The sides, a texture running along the path and around the section
    double [] around = new double [sides + 1];
    double meanScale = (taper [0] + taper [1]) / 2;
    for (int side = 0; side < sides; side++) {
      double [] corner = section [side];
      double [] next = section [(side + 1) % sides];
      around [side + 1] = around [side] + Math.hypot(next [0] - corner [0], next [1] - corner [1]) * meanScale;
    }
    for (int i = 0; i < spans; i++) {
      double [] middle = mix(points.get(i), points.get((i + 1) % count), 0, 1, 0.5);
      for (int side = 0; side < sides; side++) {
        int first = round ? side : 2 * side;
        int second = round ? (side + 1) % sides : 2 * side + 1;
        addFaceAround(mesh, new int [] {rings [i][0][first], rings [i][0][second], rings [i][1][second], rings [i][1][first]},
            new double [][] {{distances [i], around [side]}, {distances [i], around [side + 1]},
                             {distances [i + 1], around [side + 1]}, {distances [i + 1], around [side]}},
            round ? around [sides] : 0, material, curved || round, middle);
      }
    }
    // The ends
    if (flatCaps || roundCaps) {
      for (int end = 0; end < 2; end++) {
        int span = end == 0 ? 0 : spans - 1;
        double [] center = points.get(end == 0 ? 0 : count - 1);
        double [] outward = end == 0 ? new double [] {-directions [0][0], -directions [0][1], -directions [0][2]} : directions [span];
        double scale = taper [end];
        if (scale < 1E-3) {
          continue;
        }
        if (roundCaps) {
          double radius = Double.MAX_VALUE;
          for (double [] corner : section) {
            radius = Math.min(radius, Math.hypot(corner [0], corner [1]) * scale);
          }
          int [] previous = rings [span][end];
          for (int step = 1; step <= 3; step++) {
            double angle = Math.PI / 2 * step / 4;
            int [] ring = new int [sides];
            for (int side = 0; side < sides; side++) {
              double [] corner = section [side];
              double [] offset = add(new double [] {axisU [span][0] * corner [0], axisU [span][1] * corner [0], axisU [span][2] * corner [0]},
                  axisV [span], corner [1]);
              ring [side] = addVertex(mesh, add(add(center, offset, scale * Math.cos(angle)), outward, radius * Math.sin(angle)));
            }
            for (int side = 0; side < sides; side++) {
              addFaceAround(mesh, new int [] {previous [side], previous [(side + 1) % sides], ring [(side + 1) % sides], ring [side]},
                  material, true, center);
            }
            previous = ring;
          }
          int pole = addVertex(mesh, add(center, outward, radius));
          for (int side = 0; side < sides; side++) {
            addFaceAround(mesh, new int [] {previous [side], previous [(side + 1) % sides], pole}, material, true, center);
          }
        } else {
          int [] cap = new int [sides];
          for (int side = 0; side < sides; side++) {
            float [] vertex = mesh.getVertex(rings [span][end][round ? side : 2 * side]);
            cap [side] = mesh.addVertex(vertex [0], vertex [1], vertex [2]);
          }
          addFace(mesh, cap, material, false, outward);
        }
      }
    }
    return true;
  }

  /**
   * Returns the points of a section around a path: a circle or an ellipse, a rectangle, or a profile.
   */
  static double [][] getSection(double width, double height, boolean round) {
    if (round) {
      int sides = Math.max(width, height) > 10 ? 16 : 12;
      double [][] section = new double [sides][];
      for (int i = 0; i < sides; i++) {
        double angle = 2 * Math.PI * i / sides;
        section [i] = new double [] {Math.cos(angle) * width / 2, Math.sin(angle) * height / 2};
      }
      return section;
    }
    return new double [][] {{-width / 2, -height / 2}, {width / 2, -height / 2}, {width / 2, height / 2}, {-width / 2, height / 2}};
  }

  // ---- Lathe ----

  /**
   * Adds a profile turned around the axis of a part.
   * @param profile  the points (radius, height) of the profile, from one end to the other
   * @param curved   <code>true</code> if the profile is the curve through its points
   * @param segments the count of faces around the axis
   * @param angle    the part of a turn that is built, in degrees
   * @param caps     <code>true</code> to close the ends of the profile that aren't on the axis
   * @param axis     x, y or z: the axis the profile turns around
   */
  static boolean addLathe(AssistantMeshBuilder mesh, AssistantMeshBuilder.Material material, List<double []> profile,
                          boolean curved, int segments, double angle, boolean caps, String axis) {
    List<double []> points = new ArrayList<double []>();
    for (double [] point : profile) {
      if (points.isEmpty() || Math.hypot(point [0] - points.get(points.size() - 1) [0], point [1] - points.get(points.size() - 1) [1]) > 0.01) {
        points.add(new double [] {Math.max(0, point [0]), point [1], 0});
      }
    }
    if (points.size() < 2) {
      return false;
    }
    boolean ring = points.size() > 3 && Math.hypot(points.get(0) [0] - profile.get(profile.size() - 1) [0],
        points.get(0) [1] - profile.get(profile.size() - 1) [1]) <= 0.01;
    // The strips of the profile that share their rings: the curve, or each of its straight segments
    List<List<double []>> strips = new ArrayList<List<double []>>();
    if (curved && points.size() > 2) {
      int steps = Math.max(1, Math.min(6, 120 / points.size()));
      List<double []> curve = getCurve(points, ring, steps);
      for (int i = 0; i < curve.size(); i++) {
        // Between the two points it joins, where a curve would go past them: no neck thinner than drawn
        double [] start = points.get(Math.min(i / steps, points.size() - 1));
        double [] end = points.get(ring ? (i / steps + 1) % points.size() : Math.min(i / steps + 1, points.size() - 1));
        double [] point = curve.get(i).clone();
        for (int k = 0; k < 2; k++) {
          point [k] = Math.max(Math.min(start [k], end [k]), Math.min(Math.max(start [k], end [k]), point [k]));
        }
        curve.set(i, point);
      }
      if (ring) {
        curve.add(curve.get(0));
      }
      strips.add(curve);
    } else if (curved) {
      strips.add(points);
    } else {
      for (int i = 0; i + 1 < points.size(); i++) {
        strips.add(points.subList(i, i + 2));
      }
    }
    if (caps && !ring) {
      double [] first = points.get(0);
      double [] last = points.get(points.size() - 1);
      if (first [0] > 0.01) {
        List<double []> cap = new ArrayList<double []>();
        cap.add(new double [] {0, first [1], 0});
        cap.add(first);
        strips.add(0, cap);
      }
      if (last [0] > 0.01) {
        List<double []> cap = new ArrayList<double []>();
        cap.add(last);
        cap.add(new double [] {0, last [1], 0});
        strips.add(cap);
      }
    }
    segments = Math.max(3, Math.min(96, segments));
    boolean whole = angle >= 359.99;
    int columns = whole ? segments : segments + 1;
    double turn = Math.toRadians(Math.max(1, Math.min(360, angle)));
    // A texture runs around the axis at the mean radius of the profile, and along the profile
    double radius = 0;
    double profileLength = 0;
    for (int i = 0; i + 1 < points.size(); i++) {
      double length = Math.hypot(points.get(i + 1) [0] - points.get(i) [0], points.get(i + 1) [1] - points.get(i) [1]);
      radius += (points.get(i + 1) [0] + points.get(i) [0]) / 2 * length;
      profileLength += length;
    }
    radius = profileLength > 0 ? radius / profileLength : 0;
    double along = 0;
    for (List<double []> strip : strips) {
      boolean cap = strip.size() == 2 && Math.abs(strip.get(0) [1] - strip.get(1) [1]) < 1E-6
          && (strip.get(0) [0] < 1E-4 || strip.get(1) [0] < 1E-4);
      int [][] stripRings = new int [strip.size()][];
      for (int i = 0; i < strip.size(); i++) {
        double [] point = strip.get(i);
        if (point [0] < 1E-4) {
          stripRings [i] = new int [] {addVertex(mesh, map(new double [] {0, 0, point [1]}, axis))};
        } else {
          stripRings [i] = new int [columns];
          for (int column = 0; column < columns; column++) {
            double around = turn * column / segments;
            stripRings [i][column] = addVertex(mesh,
                map(new double [] {point [0] * Math.cos(around), point [0] * Math.sin(around), point [1]}, axis));
          }
        }
      }
      for (int i = 0; i + 1 < strip.size(); i++) {
        double [] start = strip.get(i);
        double [] end = strip.get(i + 1);
        // Seen from the right of the profile as it is drawn
        double outward = end [1] - start [1];
        double upward = -(end [0] - start [0]);
        double length = Math.hypot(outward, upward);
        for (int column = 0; column < segments; column++) {
          int next = (column + 1) % columns;
          double around = turn * (column + 0.5) / segments;
          double [] normal = map(new double [] {outward * Math.cos(around), outward * Math.sin(around), upward}, axis);
          int [] lower = stripRings [i];
          int [] upper = stripRings [i + 1];
          int [] face;
          if (lower.length == 1 && upper.length == 1) {
            continue;
          } else if (lower.length == 1) {
            face = new int [] {lower [0], upper [column], upper [next]};
          } else if (upper.length == 1) {
            face = new int [] {lower [column], lower [next], upper [0]};
          } else {
            face = new int [] {lower [column], lower [next], upper [next], upper [column]};
          }
          if (cap || !(radius > 0)) {
            addFace(mesh, face, material, true, normal);
          } else {
            addFace(mesh, face, getPlaces(face.length, lower.length == 1, -radius * turn * column / segments,
                -radius * turn * (column + 1) / segments, along, along + length), whole ? 2 * Math.PI * radius : 0, 0,
                material, true, normal);
          }
        }
        if (!cap) {
          along += length;
        }
      }
    }
    return true;
  }

  /**
   * Returns the places on a surface of the vertices of a face between two rings and two columns:
   * a quadrilateral, or a triangle whose lower or upper ring is one point.
   */
  private static double [][] getPlaces(int count, boolean lowerPoint, double left, double right, double bottom, double top) {
    if (count == 4) {
      return new double [][] {{left, bottom}, {right, bottom}, {right, top}, {left, top}};
    } else if (lowerPoint) {
      return new double [][] {{(left + right) / 2, bottom}, {left, top}, {right, top}};
    } else {
      return new double [][] {{left, bottom}, {right, bottom}, {(left + right) / 2, top}};
    }
  }

  /**
   * Returns a point of a shape built around the z axis for a part whose axis is x or y.
   */
  private static double [] map(double [] point, String axis) {
    if ("x".equals(axis)) {
      return new double [] {point [2], point [1], point [0]};
    } else if ("y".equals(axis)) {
      return new double [] {point [0], point [2], point [1]};
    }
    return point;
  }

  /**
   * Adds a ring centered at the origin.
   * @param diameter the diameter of the circle in the middle of its tube
   * @param tube     the diameter of its tube
   */
  static boolean addTorus(AssistantMeshBuilder mesh, AssistantMeshBuilder.Material material, double diameter, double tube, String axis) {
    List<double []> profile = new ArrayList<double []>();
    int sides = tube > 6 ? 16 : 12;
    for (int i = 0; i <= sides; i++) {
      double angle = 2 * Math.PI * i / sides;
      profile.add(new double [] {diameter / 2 + Math.cos(angle) * tube / 2, Math.sin(angle) * tube / 2});
    }
    List<double []> strip = new ArrayList<double []>(profile);
    return addStrip(mesh, material, strip, true, diameter > 40 ? 48 : 32, axis, diameter / 2);
  }

  /**
   * Adds a rod with round ends centered at the origin.
   */
  static boolean addCapsule(AssistantMeshBuilder mesh, AssistantMeshBuilder.Material material, double diameter, double length, String axis) {
    List<double []> profile = new ArrayList<double []>();
    double radius = diameter / 2;
    double straight = Math.max(0, length / 2 - radius);
    for (int i = 0; i <= 6; i++) {
      double angle = -Math.PI / 2 + Math.PI / 2 * i / 6;
      profile.add(new double [] {i == 0 ? 0 : radius * Math.cos(angle), -straight + radius * Math.sin(angle)});
    }
    for (int i = 0; i <= 6; i++) {
      double angle = Math.PI / 2 * i / 6;
      profile.add(new double [] {i == 6 ? 0 : radius * Math.cos(angle), straight + radius * Math.sin(angle)});
    }
    return addStrip(mesh, material, profile, false, diameter > 12 ? 24 : 16, axis, radius);
  }

  /**
   * Adds a profile turned around the axis, whose points share their rings.
   */
  private static boolean addStrip(AssistantMeshBuilder mesh, AssistantMeshBuilder.Material material, List<double []> strip,
                                  boolean ring, int segments, String axis, double radius) {
    int [][] rings = new int [strip.size()][];
    for (int i = 0; i < strip.size(); i++) {
      double [] point = strip.get(i);
      if (ring && i == strip.size() - 1) {
        rings [i] = rings [0];
      } else if (point [0] < 1E-4) {
        rings [i] = new int [] {addVertex(mesh, map(new double [] {0, 0, point [1]}, axis))};
      } else {
        rings [i] = new int [segments];
        for (int column = 0; column < segments; column++) {
          double around = 2 * Math.PI * column / segments;
          rings [i][column] = addVertex(mesh, map(new double [] {point [0] * Math.cos(around), point [0] * Math.sin(around), point [1]}, axis));
        }
      }
    }
    double along = 0;
    for (int i = 0; i + 1 < strip.size(); i++) {
      double outward = strip.get(i + 1) [1] - strip.get(i) [1];
      double upward = -(strip.get(i + 1) [0] - strip.get(i) [0]);
      double length = Math.hypot(outward, upward);
      for (int column = 0; column < segments; column++) {
        int next = (column + 1) % segments;
        double around = 2 * Math.PI * (column + 0.5) / segments;
        double [] normal = map(new double [] {outward * Math.cos(around), outward * Math.sin(around), upward}, axis);
        int [] lower = rings [i];
        int [] upper = rings [i + 1];
        if (lower.length == 1 && upper.length == 1) {
          continue;
        }
        int [] face = lower.length == 1 ? new int [] {lower [0], upper [column], upper [next]}
            : upper.length == 1 ? new int [] {lower [column], lower [next], upper [0]}
            : new int [] {lower [column], lower [next], upper [next], upper [column]};
        // A texture runs around the axis and along the profile
        addFace(mesh, face, getPlaces(face.length, lower.length == 1, -2 * Math.PI * radius * column / segments,
            -2 * Math.PI * radius * (column + 1) / segments, along, along + length), 2 * Math.PI * radius, 0,
            material, true, normal);
      }
      along += length;
    }
    return true;
  }

  // ---- Rounded box and cushion ----

  /**
   * Adds a box centered at the origin whose edges are rounded, or a cushion if it bulges.
   * @param radius the radius of its edges
   * @param bulge  how much thicker than its edges its middle is, from 0 (flat) to 1 (twice)
   */
  static boolean addRoundedBox(AssistantMeshBuilder mesh, AssistantMeshBuilder.Material material,
                               double width, double depth, double height, double radius, double bulge) {
    double [] half = {width / 2, depth / 2, height / 2};
    radius = Math.max(0.01, Math.min(radius, Math.min(half [0], Math.min(half [1], half [2]))));
    boolean soft = bulge > 0;
    // Along each axis: an edge, the flat between the edges, the other edge
    double [][] samples = new double [3][];
    for (int axis = 0; axis < 3; axis++) {
      double flat = half [axis] - radius;
      int inner = !soft || axis == 2 ? 1 : Math.max(1, Math.min(10, (int)Math.round(2 * flat / 12)));
      if (flat < 1E-3) {
        inner = 0;
      }
      List<Double> list = new ArrayList<Double>();
      for (int step = 0; step < 3; step++) {
        list.add(Double.valueOf(-flat - radius * Math.tan(Math.PI / 4 * (3 - step) / 3)));
      }
      for (int step = 0; step <= inner; step++) {
        list.add(Double.valueOf(inner == 0 ? 0 : -flat + 2 * flat * step / inner));
      }
      for (int step = 1; step <= 3; step++) {
        list.add(Double.valueOf(flat + radius * Math.tan(Math.PI / 4 * step / 3)));
      }
      samples [axis] = new double [list.size()];
      for (int i = 0; i < list.size(); i++) {
        samples [axis][i] = list.get(i).doubleValue();
      }
    }
    Map<String, Integer> vertices = new HashMap<String, Integer>();
    for (int fixed = 0; fixed < 3; fixed++) {
      int a = (fixed + 1) % 3;
      int b = (fixed + 2) % 3;
      for (int sign = -1; sign <= 1; sign += 2) {
        int [][] grid = new int [samples [a].length][samples [b].length];
        boolean [][] flat = new boolean [samples [a].length][samples [b].length];
        double [][][] normals = new double [samples [a].length][samples [b].length][];
        for (int i = 0; i < samples [a].length; i++) {
          for (int j = 0; j < samples [b].length; j++) {
            double [] point = new double [3];
            point [fixed] = sign * half [fixed];
            point [a] = samples [a][i];
            point [b] = samples [b][j];
            double [] core = new double [3];
            for (int axis = 0; axis < 3; axis++) {
              core [axis] = Math.max(-(half [axis] - radius), Math.min(half [axis] - radius, point [axis]));
            }
            double [] normal = unit(sub(point, core));
            flat [i][j] = Math.abs(normal [fixed]) > 0.9999;
            normals [i][j] = normal;
            double [] vertex = add(core, normal, radius);
            if (soft) {
              // Thicker in its middle than at its edges
              double share = (1 - Math.pow(vertex [0] / half [0], 2)) * (1 - Math.pow(vertex [1] / half [1], 2));
              vertex [2] *= (1 + bulge * Math.max(0, share)) / (1 + bulge);
            }
            String key = Math.round(vertex [0] * 500) + " " + Math.round(vertex [1] * 500) + " " + Math.round(vertex [2] * 500);
            Integer index = vertices.get(key);
            if (index == null) {
              index = Integer.valueOf(addVertex(mesh, vertex));
              vertices.put(key, index);
            }
            grid [i][j] = index.intValue();
          }
        }
        for (int i = 0; i + 1 < samples [a].length; i++) {
          for (int j = 0; j + 1 < samples [b].length; j++) {
            int [] face = {grid [i][j], grid [i + 1][j], grid [i + 1][j + 1], grid [i][j + 1]};
            int [][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
            // Without the corners that the edges of the box bring together
            List<Integer> distinct = new ArrayList<Integer>();
            List<double []> places = new ArrayList<double []>();
            for (int k = 0; k < face.length; k++) {
              if (!distinct.contains(Integer.valueOf(face [k]))) {
                distinct.add(Integer.valueOf(face [k]));
                // Each side laid flat with half of the round edges around it, the texture upright
                double alongA = getUnfolded(samples [a][corners [k][0]], half [a] - radius, radius);
                double alongB = getUnfolded(samples [b][corners [k][1]], half [b] - radius, radius);
                places.add(fixed == 2 ? new double [] {alongA, -sign * alongB}
                    : fixed == 0 ? new double [] {-sign * alongA, alongB}
                    : new double [] {sign * alongB, alongA});
              }
            }
            if (distinct.size() < 3) {
              continue;
            }
            int [] indices = new int [distinct.size()];
            for (int k = 0; k < indices.length; k++) {
              indices [k] = distinct.get(k).intValue();
            }
            double [] normal = unit(add(add(normals [i][j], normals [i + 1][j], 1), add(normals [i + 1][j + 1], normals [i][j + 1], 1), 1));
            boolean flatFace = flat [i][j] && flat [i + 1][j] && flat [i + 1][j + 1] && flat [i][j + 1];
            addFace(mesh, indices, places.toArray(new double [places.size()][]), 0, 0, material, soft || !flatFace, normal);
          }
        }
      }
    }
    return true;
  }

  /**
   * Returns how far from the middle of a side of a rounded box a sample is, once its round edge is laid flat.
   */
  private static double getUnfolded(double sample, double flat, double radius) {
    double beyond = Math.abs(sample) - flat;
    return beyond <= 0 ? sample : Math.signum(sample) * (flat + radius * Math.atan(beyond / radius));
  }
}

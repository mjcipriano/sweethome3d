/*
 * AssistantGlazing.java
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

import java.awt.BasicStroke;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The shapes drawn on the front of the doors and the windows that the design assistant builds - the
 * lite cut in a leaf, the outline of a window with a round top - and the glass that fills them:
 * clear, frosted, leaded with its lattice of came, or beveled with its border and its diamonds.
 * A shape is drawn with x to the right and the height upward, in centimeters.
 * @author Sweet Home 3D
 */
final class AssistantGlazing {
  /** The names of the nodes of a model that the 3D view reads: glass, and the leaves on their hinges. */
  static final String PANE_GROUP = "sweethome3d_window_pane";
  static final String HINGE_GROUP = "sweethome3d_hinge_";
  static final String LEAF_GROUP = "sweethome3d_opening_on_hinge_";
  static final String LEAF_PANE_GROUP = "sweethome3d_window_pane_on_hinge_";

  static final List<String> GLASSES = Arrays.asList("clear", "frosted", "leaded", "beveled");
  static final List<String> LITE_SHAPES = Arrays.asList("oval", "arch", "rect", "half_round");
  /** The count of sides that draw half a circle. */
  static final int HALF_CIRCLE_SIDES = 48;

  private static final String CLEAR_COLOR = "#BFD9E6";
  private static final String LEAD_COLOR = "#4B4B48";
  private static final String ZINC_COLOR = "#B4B6B2";

  private AssistantGlazing() {
  }

  /**
   * Returns the glass a value names, or <code>null</code> if it isn't one.
   */
  static String getGlass(Object value) {
    String glass = String.valueOf(value).trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    glass = "plain".equals(glass) || "true".equals(glass) ? "clear" : "obscure".equals(glass) || "privacy".equals(glass) ? "frosted"
        : "lead".equals(glass) || "decorative".equals(glass) ? "leaded" : "bevelled".equals(glass) || "bevel".equals(glass) ? "beveled" : glass;
    return GLASSES.contains(glass) ? glass : null;
  }

  /**
   * Returns the shape of a lite a value names, or <code>null</code> if it isn't one.
   */
  static String getLiteShape(Object value) {
    String shape = String.valueOf(value).trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    shape = "ellipse".equals(shape) || "round".equals(shape) ? "oval"
        : "arched".equals(shape) || "arch_top".equals(shape) || "round_top".equals(shape) ? "arch"
        : "rectangle".equals(shape) || "rectangular".equals(shape) || "square".equals(shape) ? "rect"
        : "halfround".equals(shape) || "half_circle".equals(shape) || "fan".equals(shape) ? "half_round" : shape;
    return LITE_SHAPES.contains(shape) ? shape : null;
  }

  static Area getPolygon(List<double []> points) {
    Path2D.Double path = new Path2D.Double();
    for (int i = 0; i < points.size(); i++) {
      if (i == 0) {
        path.moveTo(points.get(i) [0], points.get(i) [1]);
      } else {
        path.lineTo(points.get(i) [0], points.get(i) [1]);
      }
    }
    path.closePath();
    return new Area(path);
  }

  static Area getRectangle(double x1, double z1, double x2, double z2) {
    if (x2 - x1 < 1E-3 || z2 - z1 < 1E-3) {
      return new Area();
    }
    return getPolygon(Arrays.asList(new double [] {x1, z1}, new double [] {x2, z1}, new double [] {x2, z2}, new double [] {x1, z2}));
  }

  /**
   * Adds the points of an arc of a circle, its two ends included, the angles in radians from the
   * right and turning toward the top.
   */
  static void addArc(List<double []> points, double cx, double cz, double radius, double start, double end, int sides) {
    for (int i = 0; i <= sides; i++) {
      double angle = start + (end - start) * i / sides;
      points.add(new double [] {cx + radius * Math.cos(angle), cz + radius * Math.sin(angle)});
    }
  }

  /**
   * Returns the shape of a lite <code>width</code> wide and <code>height</code> high around its
   * center, grown by <code>grow</code> cm all around it (or shrunk, if negative): an oval, a rectangle,
   * a rectangle under half a circle, or half a circle on its diameter.
   */
  static Area getShape(String shape, double cx, double cz, double width, double height, double grow) {
    if (width / 2 + grow < 0.05 || height / 2 + grow < 0.05) {
      return new Area();
    }
    List<double []> points = new ArrayList<double []>();
    if ("oval".equals(shape)) {
      for (int i = 0; i < 2 * HALF_CIRCLE_SIDES; i++) {
        double angle = Math.PI * i / HALF_CIRCLE_SIDES;
        points.add(new double [] {cx + (width / 2 + grow) * Math.cos(angle), cz + (height / 2 + grow) * Math.sin(angle)});
      }
    } else if ("arch".equals(shape)) {
      double radius = width / 2;
      double spring = cz + height / 2 - radius;
      points.add(new double [] {cx - radius - grow, cz - height / 2 - grow});
      points.add(new double [] {cx + radius + grow, cz - height / 2 - grow});
      addArc(points, cx, spring, radius + grow, 0, Math.PI, HALF_CIRCLE_SIDES);
    } else if ("half_round".equals(shape)) {
      double radius = width / 2;
      double base = cz - height / 2;
      if (grow >= 0) {
        points.add(new double [] {cx - radius - grow, base - grow});
        points.add(new double [] {cx + radius + grow, base - grow});
        addArc(points, cx, base, radius + grow, 0, Math.PI, HALF_CIRCLE_SIDES);
      } else {
        if (radius + grow <= -grow) {
          return new Area();
        }
        double start = Math.asin(-grow / (radius + grow));
        addArc(points, cx, base, radius + grow, start, Math.PI - start, HALF_CIRCLE_SIDES);
      }
    } else {
      return getRectangle(cx - width / 2 - grow, cz - height / 2 - grow, cx + width / 2 + grow, cz + height / 2 + grow);
    }
    return getPolygon(points);
  }

  /**
   * Returns the band <code>width</code> wide along a segment.
   */
  static Area getBar(double x1, double z1, double x2, double z2, double width) {
    return new Area(new BasicStroke((float)width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER)
        .createStrokedShape(new Line2D.Double(x1, z1, x2, z2)));
  }

  /**
   * Returns the part of a door or a window that stands upright on the shape <code>area</code>,
   * <code>depth</code> thick around the ordinate <code>y</code>.
   * @param group the node of the model it belongs to, or <code>null</code>
   */
  static Map<String, Object> getPlate(Area area, double y, double depth, String color, double opacity, String group) {
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", AssistantFurnitureBuilder.PLATE_SHAPE);
    part.put(AssistantFurnitureBuilder.AREA_KEY, area);
    part.put("x", Double.valueOf(0));
    part.put("y", Double.valueOf(y));
    part.put("z", Double.valueOf(0));
    part.put("depth", Double.valueOf(depth));
    part.put("color", color);
    if (opacity < 1) {
      part.put("opacity", Double.valueOf(opacity));
    }
    if (group != null) {
      part.put(AssistantFurnitureBuilder.GROUP_KEY, group);
    }
    return part;
  }

  static void addPlate(List<Object> parts, Area area, double y, double depth, String color, double opacity, String group) {
    if (!area.isEmpty() && depth >= 0.05) {
      parts.add(getPlate(area, y, depth, color, opacity, group));
    }
  }

  /**
   * Adds the glass that fills a lite: a pane, and for a leaded or a beveled glass the came that
   * holds its pieces - a lattice of diamonds for the first one, a border around a chain of diamonds
   * with the bright edges of their bevels for the second one.
   * @param paneGroup the node of the model that the glass belongs to
   * @param cameGroup the node that the came belongs to, or <code>null</code>
   */
  static void addGlass(List<Object> parts, String shape, double cx, double cz, double width, double height, String glass,
                       double y, String paneGroup, String cameGroup) {
    Area pane = getShape(shape, cx, cz, width, height, 0);
    if (pane.isEmpty()) {
      return;
    }
    boolean leaded = "leaded".equals(glass);
    boolean beveled = "beveled".equals(glass);
    if ("frosted".equals(glass)) {
      addPlate(parts, pane, y, 0.5, "#F3F6F6", 0.85, paneGroup);
    } else if (leaded) {
      addPlate(parts, pane, y, 0.5, "#D2E2DF", 0.36, paneGroup);
    } else if (beveled) {
      addPlate(parts, pane, y, 0.5, "#D5E6EC", 0.3, paneGroup);
    } else {
      addPlate(parts, pane, y, 0.5, CLEAR_COLOR, 0.3, paneGroup);
    }
    if (!leaded && !beveled) {
      return;
    }
    double smallest = Math.min(width, height);
    double edge = leaded ? 0.9 : 1;
    double line = leaded ? 0.7 : 0.8;
    double band = leaded ? Math.min(5, 0.13 * smallest) : Math.min(4.5, 0.15 * smallest);
    // The came along its edge, and the one around its field
    Area came = new Area(pane);
    came.subtract(getShape(shape, cx, cz, width, height, -edge));
    Area field = getShape(shape, cx, cz, width, height, -band);
    Area ring = new Area(field);
    ring.subtract(getShape(shape, cx, cz, width, height, -band - line));
    came.add(ring);
    double fieldWidth = width - 2 * band;
    double fieldHeight = height - 2 * band;
    double fieldMiddle = cz;
    Area lines = new Area();
    Area ties = new Area();
    if (fieldWidth > 6 && fieldHeight > 6) {
      if (leaded) {
        // Diamonds higher than wide, one of their crossings at the center
        long count = Math.max(2, Math.round(fieldWidth / 9));
        double diamondWidth = fieldWidth / count;
        double diamondHeight = diamondWidth * 1.6;
        double slope = diamondHeight / diamondWidth;
        int rows = (int)Math.ceil((fieldHeight / 2 + slope * fieldWidth) / diamondHeight) + 1;
        for (int i = -rows; i <= rows; i++) {
          double z = fieldMiddle + i * diamondHeight;
          lines.add(getBar(cx - fieldWidth, z - slope * fieldWidth, cx + fieldWidth, z + slope * fieldWidth, line));
          lines.add(getBar(cx - fieldWidth, z + slope * fieldWidth, cx + fieldWidth, z - slope * fieldWidth, line));
        }
      } else {
        // A chain of diamonds from its top to its bottom
        long count = Math.max(1, Math.round(fieldHeight / (1.7 * fieldWidth)));
        double cell = fieldHeight / count;
        double left = cx - fieldWidth / 2;
        double right = cx + fieldWidth / 2;
        for (int i = 0; i < count; i++) {
          double top = fieldMiddle + fieldHeight / 2 - i * cell;
          double middle = top - cell / 2;
          double bottom = top - cell;
          lines.add(getBar(cx, top, right, middle, line));
          lines.add(getBar(right, middle, cx, bottom, line));
          lines.add(getBar(cx, bottom, left, middle, line));
          lines.add(getBar(left, middle, cx, top, line));
          if ("rect".equals(shape)) {
            // The strips of its border are cut where the diamonds touch it
            ties.add(getBar(cx - width / 2, middle, left, middle, line));
            ties.add(getBar(right, middle, cx + width / 2, middle, line));
            if (i > 0) {
              ties.add(getBar(cx - width / 2, top, left, top, line));
              ties.add(getBar(right, top, cx + width / 2, top, line));
            }
          }
        }
        if ("rect".equals(shape)) {
          // And at its corners
          double x1 = cx - width / 2;
          double x2 = cx + width / 2;
          double z1 = cz - height / 2;
          double z2 = cz + height / 2;
          ties.add(getBar(x1, z1, x1 + band, z1 + band, line));
          ties.add(getBar(x2, z1, x2 - band, z1 + band, line));
          ties.add(getBar(x1, z2, x1 + band, z2 - band, line));
          ties.add(getBar(x2, z2, x2 - band, z2 - band, line));
        }
      }
    }
    lines.intersect(field);
    came.add(lines);
    ties.intersect(pane);
    ties.subtract(field);
    came.add(ties);
    came.intersect(pane);
    addPlate(parts, came, y, 1.1, leaded ? LEAD_COLOR : ZINC_COLOR, 1, cameGroup);
    if (beveled) {
      // The slopes ground along the edges of each piece catch the light
      Area bevels = new Area(new BasicStroke(2.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL).createStrokedShape(came));
      bevels.subtract(came);
      bevels.intersect(pane);
      addPlate(parts, bevels, y, 0.8, "#FFFFFF", 0.6, paneGroup);
    }
  }
}

/*
 * AssistantWindowStyles.java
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

import java.awt.geom.Area;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.Wall;

/**
 * The windows that the design assistant builds at their size: a fixed or a double-hung window in
 * one piece, with a flat top or a top that is half a circle, a segment of a circle or a pointed
 * arch, and the muntins of its grille. The top is drawn from the width of the window, so that it
 * keeps its shape at any size, and the opening that the window cuts in its wall has the same outline.
 * @author Sweet Home 3D
 */
class AssistantWindowStyles {
  /** The property of a window that holds the style it got. */
  static final String STYLE_PROPERTY = "assistantWindowStyle";

  static final List<String> KEYS = Arrays.asList("top", "grille", "arch_grille");
  private static final List<String> TYPES = Arrays.asList("fixed", "double_hung");
  private static final List<String> TOPS = Arrays.asList("flat", "half_round", "segment", "gothic");
  private static final String DEFAULT_COLOR = "#F4F2EC";
  /** How far the frame stands out of each face of its wall. */
  private static final double PROUD = 1.2;
  /** The width of a muntin. */
  private static final double MUNTIN = 2.2;
  /** The size that a window with a top gets when none is given. */
  static final float ARCH_TOP_WIDTH = 91;
  static final float ARCH_TOP_HEIGHT = 183;

  private AssistantWindowStyles() {
  }

  /**
   * Returns the type of window a value names: <code>fixed</code>, <code>double_hung</code> or
   * <code>arch_top</code> (a fixed window under half a circle), or <code>null</code> if it isn't one.
   */
  static String getType(Object value) {
    if (value == null) {
      return null;
    }
    String type = String.valueOf(value).trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    type = "picture".equals(type) || "fixed_window".equals(type) ? "fixed"
        : "doublehung".equals(type) || "hung".equals(type) || "double_hung_window".equals(type) ? "double_hung"
        : "round_top".equals(type) || "arched".equals(type) || "arch".equals(type) || "arch_top_window".equals(type) ? "arch_top" : type;
    return TYPES.contains(type) || "arch_top".equals(type) ? type : null;
  }

  /**
   * Returns <code>true</code> if a command gives one of the keys of the style of a window.
   */
  static boolean hasStyle(AssistantCommand command) {
    for (String key : KEYS) {
      if (command.has(key)) {
        return true;
      }
    }
    return command.has("type") && getType(command.getParameters().get("type")) != null;
  }

  /**
   * Returns <code>true</code> if a piece is a window that got a style.
   */
  static boolean isStyled(HomePieceOfFurniture piece) {
    return piece.getProperty(STYLE_PROPERTY) != null;
  }

  static Map<String, Object> getStoredStyle(HomePieceOfFurniture piece) {
    Map<String, Object> style = new LinkedHashMap<String, Object>();
    String stored = piece.getProperty(STYLE_PROPERTY);
    if (stored != null) {
      try {
        Object parsed = JSONParser.parse(stored);
        if (parsed instanceof Map) {
          for (Map.Entry<?, ?> entry : ((Map<?, ?>)parsed).entrySet()) {
            style.put(String.valueOf(entry.getKey()), entry.getValue());
          }
        }
      } catch (RuntimeException ex) {
        // A new style
      }
    }
    return style;
  }

  /**
   * Returns the style of a window after a command: the one it has, changed by the keys of the command.
   * @throws IOException if the piece can't get a style or if a value isn't one of a style
   */
  static Map<String, Object> getStyle(HomePieceOfFurniture piece, AssistantCommand command, String id) throws IOException {
    if (!(piece instanceof HomeDoorOrWindow)) {
      throw new IOException(id + " isn't a window: \"top\", \"grille\" and \"arch_grille\" are the style of a window "
          + "built by add_door_or_window");
    } else if (AssistantDoorStyles.isStyled(piece)) {
      throw new IOException(id + " is a door built by add_door_or_window: \"top\" and \"grille\" are for a window, "
          + "\"lite\" cuts a glass in the leaf of a door");
    }
    Map<String, Object> style = getStoredStyle(piece);
    if (command.has("type")) {
      String type = getType(command.getParameters().get("type"));
      if (type == null) {
        throw new IOException("the \"type\" of a window built at its size is one of [fixed, double_hung, arch_top]");
      }
      if ("arch_top".equals(type)) {
        // A fixed window under half a circle
        type = "fixed";
        if (!command.has("top") && (style.get("top") == null || "flat".equals(style.get("top")))) {
          style.put("top", "half_round");
        }
      }
      style.put("type", type);
    }
    if (style.get("type") == null) {
      style.put("type", piece.getName() != null && piece.getName().toLowerCase(Locale.ENGLISH).contains("hung") ? "double_hung" : "fixed");
    }
    if (command.has("top")) {
      Object value = command.getParameters().get("top");
      String top = Boolean.FALSE.equals(value) ? "flat" : String.valueOf(value).trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
      top = "none".equals(top) || "square".equals(top) || "straight".equals(top) ? "flat"
          : "round".equals(top) || "arch".equals(top) || "halfround".equals(top) || "half_circle".equals(top) || "semicircle".equals(top) ? "half_round"
          : "segmental".equals(top) || "eyebrow".equals(top) ? "segment" : "pointed".equals(top) || "lancet".equals(top) ? "gothic" : top;
      if (!TOPS.contains(top)) {
        throw new IOException("the \"top\" of a window is one of " + TOPS);
      }
      style.put("top", top);
    }
    if (style.get("top") == null) {
      style.put("top", "flat");
    }
    if (command.has("grille")) {
      Object value = command.getParameters().get("grille");
      String grille = Boolean.FALSE.equals(value) ? "none" : String.valueOf(value).trim().toLowerCase(Locale.ENGLISH).replace(" ", "");
      java.util.regex.Matcher grid = java.util.regex.Pattern.compile("(\\d+)[x*×](\\d+)").matcher(grille);
      if (grid.matches()) {
        int columns = Integer.parseInt(grid.group(1));
        int rows = Integer.parseInt(grid.group(2));
        if (columns < 1 || rows < 1 || columns > 12 || rows > 12) {
          throw new IOException("a \"grille\" has from 1 to 12 lites in its width and in its height");
        }
        grille = columns == 1 && rows == 1 ? "none" : columns + "x" + rows;
      } else if (!"none".equals(grille) && !"colonial".equals(grille) && !"prairie".equals(grille)) {
        throw new IOException("\"grille\" is \"NxM\" (N lites in the width, M in the height, as \"3x3\"), colonial, prairie or none");
      }
      style.put("grille", grille);
    }
    if (style.get("grille") == null) {
      style.put("grille", "none");
    }
    if (command.has("arch_grille")) {
      Object value = command.getParameters().get("arch_grille");
      String archGrille = Boolean.FALSE.equals(value) ? "none" : String.valueOf(value).trim().toLowerCase(Locale.ENGLISH);
      archGrille = "sunburst".equals(archGrille) || "fan".equals(archGrille) || "true".equals(archGrille) ? "radial" : archGrille;
      if (!"radial".equals(archGrille) && !"none".equals(archGrille)) {
        throw new IOException("\"arch_grille\" is radial (muntins like the rays of the sun in the top of the window) or none");
      } else if ("radial".equals(archGrille) && ("flat".equals(style.get("top")) || "segment".equals(style.get("top")))) {
        throw new IOException("\"arch_grille\":\"radial\" is for a window with a \"top\" half_round or gothic");
      }
      style.put("arch_grille", archGrille);
    }
    if ("flat".equals(style.get("top")) || "segment".equals(style.get("top"))) {
      style.remove("arch_grille");
    }
    if (command.has("color")) {
      String color = command.getString("color");
      if (color == null || AssistantCommandExecutor.parseColor(color) == null) {
        throw new IOException("\"color\" must be written #RRGGBB");
      }
      style.put("color", color);
    } else if (style.get("color") == null && piece.getColor() != null) {
      style.put("color", String.format("#%06X", piece.getColor().intValue() & 0xFFFFFF));
    }
    return style;
  }

  /**
   * Returns the height of the top of a window above the top of its straight sides.
   */
  private static double getRise(String top, double width) {
    return "half_round".equals(top) ? width / 2 : "segment".equals(top) ? width * 0.2
        : "gothic".equals(top) ? width * Math.sqrt(3) / 2 : 0;
  }

  /**
   * Returns the outline of a window <code>width</code> wide and <code>height</code> high, its
   * bottom at 0 and its middle at the abscissa 0, drawn <code>inset</code> cm inside it.
   */
  static List<double []> getOutline(String top, double width, double height, double inset) {
    List<double []> points = new ArrayList<double []>();
    double half = width / 2 - inset;
    points.add(new double [] {-half, inset});
    points.add(new double [] {half, inset});
    double rise = getRise(top, width);
    int sides = AssistantGlazing.HALF_CIRCLE_SIDES;
    if ("half_round".equals(top)) {
      AssistantGlazing.addArc(points, 0, height - rise, half, 0, Math.PI, sides);
    } else if ("segment".equals(top)) {
      // The arc of a circle through the tops of its sides and the middle of its top
      double radius = (width * width / 4 + rise * rise) / (2 * rise);
      double start = Math.acos(half / (radius - inset));
      AssistantGlazing.addArc(points, 0, height - radius, radius - inset, start, Math.PI - start, sides / 2);
    } else if ("gothic".equals(top)) {
      // Two arcs as wide as the window, each one around the top of the opposite side
      double end = Math.acos(width / 2 / (width - inset));
      AssistantGlazing.addArc(points, -width / 2, height - rise, width - inset, 0, end, sides / 2);
      AssistantGlazing.addArc(points, width / 2, height - rise, width - inset, Math.PI - end, Math.PI, sides / 2);
    } else {
      points.add(new double [] {half, height - inset});
      points.add(new double [] {-half, height - inset});
    }
    return points;
  }

  /**
   * Returns the shape of the opening that a window cuts in its wall, drawn in a square of side 1 from its top left corner.
   */
  private static String getCutOutShape(String top, double width, double height) {
    if ("flat".equals(top)) {
      return "M0,0 v1 h1 v-1 z";
    }
    StringBuilder path = new StringBuilder();
    for (double [] point : getOutline(top, width, height, 0)) {
      path.append(path.length() == 0 ? "M" : " L").append(Math.round((point [0] + width / 2) / width * 10000) / 10000.)
          .append(',').append(Math.round((1 - point [1] / height) * 10000) / 10000.);
    }
    return path.append(" z").toString();
  }

  /**
   * Returns what a window becomes with a style: its frame as deep as the wall it stands in, its
   * sashes, its glass and its grille.
   * @throws IOException if the window is too low for its top
   */
  static AssistantDoorStyles.Fit getFit(Home home, HomeDoorOrWindow window, Map<String, Object> style) throws IOException {
    boolean styled = isStyled(window);
    String type = String.valueOf(style.get("type"));
    String top = String.valueOf(style.get("top"));
    String color = style.get("color") != null ? style.get("color").toString() : DEFAULT_COLOR;
    double width = window.getWidth();
    double height = window.getHeight();
    double rise = getRise(top, width);
    if (width < 20 || height < 20) {
      throw new IOException("a window built at its size is 20 cm wide and high at least");
    } else if (rise > 0 && height < rise + 10) {
      throw new IOException("a " + top.replace('_', ' ') + " top " + format(width) + " cm wide is " + format(rise)
          + " cm high" + ("half_round".equals(top) ? ", half its width" : "") + ": the window must be " + format(rise + 10)
          + " cm high at least, and it is " + format(height) + " cm high");
    }
    AssistantDoorStyles.Fit fit = new AssistantDoorStyles.Fit();
    fit.x = window.getX();
    fit.y = window.getY();
    // The wall it stands in
    double cos = Math.cos(window.getAngle());
    double sin = Math.sin(window.getAngle());
    double wallThickness = styled ? window.getDepth() - 2 * PROUD : Math.max(8, Math.min(20, window.getDepth() - 2 * PROUD));
    for (Wall wall : home.getWalls()) {
      double length = wall.getLength();
      if (wall.getLevel() != window.getLevel() || length < 1 || wall.getArcExtent() != null && wall.getArcExtent().floatValue() != 0) {
        continue;
      }
      double ux = (wall.getXEnd() - wall.getXStart()) / length;
      double uy = (wall.getYEnd() - wall.getYStart()) / length;
      if (Math.abs(ux * cos + uy * sin) > 0.95 && wall.containsPoint(window.getX(), window.getY(), window.getDepth() / 2 + 2)) {
        wallThickness = wall.getThickness();
        double along = (window.getX() - wall.getXStart()) * ux + (window.getY() - wall.getYStart()) * uy;
        fit.x = (float)(wall.getXStart() + along * ux);
        fit.y = (float)(wall.getYStart() + along * uy);
        break;
      }
    }
    wallThickness = Math.max(4, wallThickness);
    double depth = wallThickness + 2 * PROUD;
    fit.width = (float)width;
    fit.height = (float)height;
    fit.depth = (float)depth;
    fit.wallDistance = (float)(PROUD / depth);
    fit.wallThickness = (float)(wallThickness / depth);
    fit.sashes = new Sash [0];
    fit.cutOutShape = getCutOutShape(top, width, height);
    fit.fitted = true;

    List<Object> parts = fit.parts;
    double frame = Math.min(5, width * 0.1);
    Area frameShape = AssistantGlazing.getPolygon(getOutline(top, width, height, 0));
    frameShape.subtract(AssistantGlazing.getPolygon(getOutline(top, width, height, frame)));
    AssistantGlazing.addPlate(parts, frameShape, 0, depth, color, 1, null);
    String grille = String.valueOf(style.get("grille"));
    boolean arched = rise > 0;
    boolean radial = arched && !"segment".equals(top) && (style.get("arch_grille") != null
        ? "radial".equals(style.get("arch_grille")) : !"none".equals(grille));
    double spring = height - rise;
    int [] lites;
    if ("double_hung".equals(type)) {
      // Two sashes one behind the other: the lower one at the front, the upper one with the top of the window
      double rail = Math.min(4.5, width * 0.09);
      double thickness = Math.min(3.5, wallThickness * 0.3);
      double meeting = arched ? Math.min(height / 2, spring - 2 * rail) : height / 2;
      Area hole = AssistantGlazing.getPolygon(getOutline(top, width, height, frame));
      Area lower = AssistantGlazing.getRectangle(-width / 2 + frame, frame, width / 2 - frame, meeting + rail / 2);
      Area lowerGlass = AssistantGlazing.getRectangle(-width / 2 + frame + rail, frame + rail * 1.5, width / 2 - frame - rail, meeting - rail / 2);
      lower.subtract(lowerGlass);
      AssistantGlazing.addPlate(parts, lower, thickness / 2 + 0.1, thickness, color, 1, null);
      Area upper = new Area(hole);
      upper.intersect(AssistantGlazing.getRectangle(-width, meeting - rail / 2, width, height + 1));
      Area upperGlass = AssistantGlazing.getPolygon(getOutline(top, width, height, frame + rail));
      upperGlass.intersect(AssistantGlazing.getRectangle(-width, meeting + rail / 2, width, height + 1));
      upper.subtract(upperGlass);
      AssistantGlazing.addPlate(parts, upper, -thickness / 2 - 0.1, thickness, color, 1, null);
      AssistantGlazing.addPlate(parts, lowerGlass, thickness / 2 + 0.1, 0.5, "#BFD9E6", 0.3, AssistantGlazing.PANE_GROUP + "_1");
      AssistantGlazing.addPlate(parts, upperGlass, -thickness / 2 - 0.1, 0.5, "#BFD9E6", 0.3, AssistantGlazing.PANE_GROUP + "_2");
      int [] lowerLites = addGrille(parts, lowerGlass, -width / 2 + frame + rail, frame + rail * 1.5, width / 2 - frame - rail,
          meeting - rail / 2, grille, false, "flat", 0, thickness / 2 + 0.1, color);
      int [] upperLites = addGrille(parts, upperGlass, -width / 2 + frame + rail, meeting + rail / 2, width / 2 - frame - rail,
          arched ? spring : height - frame - rail, grille, radial, top, height - frame - rail - spring, -thickness / 2 - 0.1, color);
      lites = new int [] {lowerLites [0] + upperLites [0], upperLites [1], lowerLites [2], lowerLites [3], upperLites [4]};
    } else {
      // A sash that doesn't open, in the middle of the frame
      double rail = Math.min(3.2, width * 0.07);
      Area sash = AssistantGlazing.getPolygon(getOutline(top, width, height, frame));
      Area glass = AssistantGlazing.getPolygon(getOutline(top, width, height, frame + rail));
      sash.subtract(glass);
      AssistantGlazing.addPlate(parts, sash, 0, Math.min(4.5, wallThickness * 0.5), color, 1, null);
      AssistantGlazing.addPlate(parts, glass, 0, 0.5, "#BFD9E6", 0.3, AssistantGlazing.PANE_GROUP + "_1");
      lites = addGrille(parts, glass, -width / 2 + frame + rail, frame + rail, width / 2 - frame - rail,
          arched ? spring : height - frame - rail, grille, radial, top, height - frame - rail - spring, 0, color);
    }
    style.put("_lites", Arrays.asList(Integer.valueOf(lites [0]), Integer.valueOf(lites [1]), Integer.valueOf(lites [2]),
        Integer.valueOf(lites [3]), Integer.valueOf(lites [4])));
    return fit;
  }

  /**
   * Adds the muntins of a grille in front of a glass and behind it: the ones of the rectangle from
   * (<code>x1</code>, <code>z1</code>) to (<code>x2</code>, <code>z2</code>), and the ones of the top
   * above it, around the middle of the line where the top starts.
   * @param archHeight the height of the glass above <code>z2</code>
   * @return the count of lites in the rectangle, the count of lites in the top, the columns and
   *         the rows of the rectangle, and the count of radial muntins
   */
  private static int [] addGrille(List<Object> parts, Area glass, double x1, double z1, double x2, double z2, String grille,
                                  boolean radial, String top, double archHeight, double y, String color) {
    boolean arched = !"flat".equals(top);
    double width = x2 - x1;
    double height = z2 - z1;
    int columns = 1;
    int rows = 1;
    Area bars = new Area();
    double far = 4 * (width + height + archHeight);
    // A window with the top of a segment has no line under its top: its muntins go up to it
    double barTop = "segment".equals(top) ? far : z2;
    int rectangleLites = 1;
    if ("prairie".equals(grille)) {
      // Two muntins near each side, which leave a large lite in the middle
      double offset = Math.min(12, 0.22 * Math.min(width, height));
      bars.add(AssistantGlazing.getBar(x1 + offset, z1 - 1, x1 + offset, barTop, MUNTIN));
      bars.add(AssistantGlazing.getBar(x2 - offset, z1 - 1, x2 - offset, barTop, MUNTIN));
      bars.add(AssistantGlazing.getBar(x1 - 1, z1 + offset, x2 + 1, z1 + offset, MUNTIN));
      bars.add(AssistantGlazing.getBar(x1 - 1, z2 - offset, x2 + 1, z2 - offset, MUNTIN));
      columns = 3;
      rows = 3;
      rectangleLites = 9;
    } else if (!"none".equals(grille)) {
      if ("colonial".equals(grille)) {
        // Lites a little higher than wide
        columns = (int)Math.max(2, Math.round(width / 26));
        rows = (int)Math.max(2, Math.round(height / 32));
      } else {
        columns = Integer.parseInt(grille.substring(0, grille.indexOf('x')));
        rows = Integer.parseInt(grille.substring(grille.indexOf('x') + 1));
      }
      for (int i = 1; i < columns; i++) {
        double x = x1 + i * width / columns;
        bars.add(AssistantGlazing.getBar(x, z1 - 1, x, barTop, MUNTIN));
      }
      for (int i = 1; i < rows; i++) {
        double z = z1 + i * height / rows;
        bars.add(AssistantGlazing.getBar(x1 - 1, z, x2 + 1, z, MUNTIN));
      }
      rectangleLites = columns * rows;
    }
    int archLites = 0;
    int spokes = 0;
    if (arched && !"segment".equals(top) && (radial || !"none".equals(grille))) {
      // The line where the top starts
      bars.add(AssistantGlazing.getBar(x1 - far, z2, x2 + far, z2, MUNTIN));
      archLites = 1;
      if (radial) {
        // Lites about as wide at the edge of the top as the ones under it, around half a circle at its center
        double cx = (x1 + x2) / 2;
        double radius = width / 2;
        double lite = columns > 1 ? width / columns : 26;
        int sectors = (int)Math.max(3, Math.min(9, Math.round(Math.PI * radius / lite)));
        if ("gothic".equals(top) && sectors % 2 == 1) {
          // A muntin up to its point
          sectors++;
        }
        double hub = Math.max(5, radius * 0.27);
        List<double []> ring = new ArrayList<double []>();
        AssistantGlazing.addArc(ring, cx, z2, hub + MUNTIN / 2, 0, Math.PI, 24);
        AssistantGlazing.addArc(ring, cx, z2, hub - MUNTIN / 2, Math.PI, 0, 24);
        bars.add(AssistantGlazing.getPolygon(ring));
        for (int i = 1; i < sectors; i++) {
          double angle = Math.PI * i / sectors;
          bars.add(AssistantGlazing.getBar(cx + hub * Math.cos(angle), z2 + hub * Math.sin(angle),
              cx + far * Math.cos(angle), z2 + far * Math.sin(angle), MUNTIN));
        }
        spokes = sectors - 1;
        archLites = sectors + 1;
      }
    }
    bars.intersect(glass);
    AssistantGlazing.addPlate(parts, bars, y, 1.8, color, 1, null);
    return new int [] {rectangleLites, archLites, columns, rows, spokes};
  }

  private static String format(double value) {
    return AssistantStructureCommands.format((float)value);
  }

  /**
   * Returns the words that tell the style of a window built at the size of <code>fit</code>.
   */
  static String describe(Map<String, Object> style, AssistantDoorStyles.Fit fit) {
    String type = String.valueOf(style.get("type"));
    String top = String.valueOf(style.get("top"));
    String grille = String.valueOf(style.get("grille"));
    double rise = getRise(top, fit.width);
    StringBuilder text = new StringBuilder("double_hung".equals(type) ? "a double-hung window" : "a fixed window");
    text.append(" in one piece ").append(style.get("color") != null ? style.get("color") : DEFAULT_COLOR).append(", ")
        .append(format(fit.width)).append(" x ").append(format(fit.height)).append(" cm");
    if (rise > 0) {
      text.append(", with a ").append("half_round".equals(top) ? "top that is half a circle of " + format(fit.width / 2) + " cm of radius"
              : "segment".equals(top) ? "top that is a segment of a circle " + format(rise) + " cm high"
              : "pointed top of two arcs, " + format(rise) + " cm high")
          .append(" above straight sides of ").append(format(fit.height - rise)).append(" cm");
    }
    List<?> lites = style.get("_lites") instanceof List ? (List<?>)style.get("_lites") : null;
    if (lites != null && lites.size() >= 5) {
      int rectangleLites = ((Number)lites.get(0)).intValue();
      int archLites = ((Number)lites.get(1)).intValue();
      int spokes = ((Number)lites.get(4)).intValue();
      if ("none".equals(grille)) {
        text.append(spokes > 0 ? "" : ", without grille");
      } else {
        text.append(", a ").append("prairie".equals(grille) ? "prairie" : "colonial".equals(grille)
                ? "colonial " + lites.get(2) + "x" + lites.get(3) : grille)
            .append(" grille of ").append("double_hung".equals(type) ? rectangleLites / 2 : rectangleLites).append(" lites")
            .append("double_hung".equals(type) ? " in each sash" : "");
      }
      if (spokes > 0) {
        text.append(" and ").append(spokes).append(" radial muntins in its top, around half a circle at its center (")
            .append(archLites).append(" lites)");
      }
    }
    text.append("; its frame is as deep as its wall, and the opening it cuts in the wall has ")
        .append(rise > 0 ? "the outline of its top" : "its size");
    return text.toString();
  }
}

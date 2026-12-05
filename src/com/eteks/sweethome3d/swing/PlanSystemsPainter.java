/*
 * PlanSystemsPainter.java 3 dec. 2026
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
package com.eteks.sweethome3d.swing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.Icon;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.viewcontroller.HomeRunLanes;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * Draws in a plan what joins the devices of the building systems: the switch legs, dashed curves
 * from a switch to the lights it controls, the circuit written beside each device, and the legend
 * of the devices shown.
 * @author Sweet Home 3D
 */
final class PlanSystemsPainter {
  private static final Color ELECTRICAL_COLOR = new Color(0xA93226);
  private static final Color PLUMBING_COLOR = new Color(0x1F618D);
  private static final Color HVAC_COLOR = new Color(0x1E8449);
  private static final Color LOW_VOLTAGE_COLOR = new Color(0x6C3483);

  /** The sizes of the legend in cm of the plan. */
  private static final float LEGEND_ROW = 30;
  private static final float LEGEND_WIDTH = 400;
  private static final float LEGEND_MARGIN = 60;

  private PlanSystemsPainter() {
  }

  private static Color getColor(HomePieceOfFurniture device) {
    String category = HomeSystems.getCategory(device);
    return "plumbing".equals(category) ? PLUMBING_COLOR : "hvac".equals(category) ? HVAC_COLOR
        : "lowvoltage".equals(category) ? LOW_VOLTAGE_COLOR : ELECTRICAL_COLOR;
  }

  // ---- The line of each system ----

  /**
   * Returns the color the runs of a system are drawn with when its layer has none of its own.
   * @param system a system as <code>lowvoltage.data</code>, with <code>.hot</code> at its end for a hot supply line
   */
  static Color getRunColor(String system) {
    if (system == null) {
      return ELECTRICAL_COLOR;
    } else if (system.startsWith("hvac")) {
      return HVAC_COLOR;
    } else if (system.equals("plumbing.dwv")) {
      return new Color(0x1E8449);
    } else if (system.equals("plumbing.gas")) {
      return new Color(0xC79A00);
    } else if (system.startsWith("plumbing.supply")) {
      return system.endsWith(".hot") ? new Color(0xC0392B) : new Color(0x2E86C1);
    } else if (system.equals("lowvoltage.phone")) {
      return new Color(0x8D6E63);
    } else if (system.equals("lowvoltage.coax")) {
      return new Color(0x37474F);
    } else if (system.equals("lowvoltage.fiber")) {
      return new Color(0xE67E22);
    } else if (system.equals("lowvoltage.security")) {
      return new Color(0xC2185B);
    } else if (system.equals("lowvoltage.audio")) {
      return new Color(0x00897B);
    } else if (system.equals("lowvoltage.control")) {
      return new Color(0x827717);
    } else if (system.startsWith("lowvoltage") || system.equals("electrical.low_voltage")) {
      return LOW_VOLTAGE_COLOR;
    }
    return ELECTRICAL_COLOR;
  }

  /**
   * Returns the stroke the runs of a system are drawn with: power cables solid, each low voltage system
   * with its own dashes, drains thick, gas in dashes, ducts as wide as a duct.
   * @param unit the size of a pixel or of a point in the plan
   */
  static BasicStroke getRunStroke(String system, float unit) {
    float [] dashes = null;
    float width = 1.2f;
    if (system == null) {
      // A cable
    } else if (system.startsWith("hvac")) {
      return new BasicStroke(Math.max(15, 5 * unit), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    } else if (system.equals("plumbing.dwv")) {
      return new BasicStroke(3 * unit, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    } else if (system.equals("plumbing.gas")) {
      width = 1.6f;
      dashes = new float [] {8, 5};
    } else if (system.startsWith("plumbing.supply")) {
      width = 1.6f;
    } else if (system.equals("lowvoltage.phone")) {
      dashes = new float [] {6, 4};
    } else if (system.equals("lowvoltage.coax")) {
      dashes = new float [] {13, 4};
    } else if (system.equals("lowvoltage.fiber")) {
      dashes = new float [] {2, 3.5f};
    } else if (system.equals("lowvoltage.security")) {
      dashes = new float [] {9, 3, 2, 3, 2, 3};
    } else if (system.equals("lowvoltage.audio")) {
      dashes = new float [] {4, 3};
    } else if (system.equals("lowvoltage.control")) {
      dashes = new float [] {6, 3, 2, 3};
    } else if (system.startsWith("lowvoltage") || system.equals("electrical.low_voltage")) {
      dashes = new float [] {9, 4, 2, 4};
    }
    if (dashes == null) {
      return new BasicStroke(width * unit, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }
    for (int i = 0; i < dashes.length; i++) {
      dashes [i] *= unit;
    }
    return new BasicStroke(width * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, dashes, 0);
  }

  private static java.awt.geom.Path2D getRunPath(float [][] points) {
    java.awt.geom.Path2D path = new java.awt.geom.Path2D.Float();
    path.moveTo(points [0][0], points [0][1]);
    for (int i = 1; i < points.length; i++) {
      path.lineTo(points [i][0], points [i][1]);
    }
    return path;
  }

  /**
   * Paints what shows that a run is selected: a halo along its line, where an other piece gets a frame.
   */
  static void paintRunOutline(Graphics2D g2D, Home home, Level level, HomePieceOfFurniture run, java.awt.Paint outlinePaint,
                              java.awt.Stroke outlineStroke, float planScale) {
    // Along its lane, where the plan draws it among the runs of the same wall
    float [][] points = HomeRunLanes.getInstance(home, level, planScale).getPath(run);
    if (points == null) {
      points = HomeSystems.getRunPoints(run);
    }
    String system = HomeSystems.getRunSystem(run);
    if (points != null && points.length >= 2 && system != null) {
      java.awt.geom.Path2D path = getRunPath(points);
      g2D.setPaint(outlinePaint);
      g2D.setStroke(outlineStroke);
      g2D.draw(path);
      // Its own line over the halo, to keep telling what it is
      Graphics2D g = (Graphics2D)g2D.create();
      paintRun(g, home, run, system, path, 1 / planScale);
      g.dispose();
    }
  }

  /**
   * Paints the handles of a run: a square at each of its points, the one of <code>activeIndex</code> filled,
   * and a dot at the middle of each segment long enough, where a point may be pulled out of it.
   * @param points the points {x, y} of the run, two at the same place being drawn once
   */
  static void paintRunHandles(Graphics2D g2D, float [][] points, Color color, int activeIndex, float planScale) {
    Graphics2D g = (Graphics2D)g2D.create();
    g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
    float unit = 1 / planScale;
    g.setStroke(new BasicStroke(1.3f * unit));
    for (int i = 1; i < points.length; i++) {
      double length = Math.hypot(points [i][0] - points [i - 1][0], points [i][1] - points [i - 1][1]);
      if (length > 36 * unit) {
        float x = (points [i][0] + points [i - 1][0]) / 2;
        float y = (points [i][1] + points [i - 1][1]) / 2;
        java.awt.geom.Ellipse2D dot = new java.awt.geom.Ellipse2D.Float(x - 3 * unit, y - 3 * unit, 6 * unit, 6 * unit);
        g.setColor(new Color(255, 255, 255, 230));
        g.fill(dot);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 150));
        g.draw(dot);
      }
    }
    for (int i = 0; i < points.length; i++) {
      if (i > 0 && Math.abs(points [i][0] - points [i - 1][0]) + Math.abs(points [i][1] - points [i - 1][1]) < 0.5f
          && i != activeIndex) {
        continue;
      }
      float half = (i == activeIndex ? 5 : 4) * unit;
      Rectangle2D square = new Rectangle2D.Float(points [i][0] - half, points [i][1] - half, 2 * half, 2 * half);
      g.setColor(i == activeIndex ? color : Color.WHITE);
      g.fill(square);
      g.setColor(i == activeIndex ? Color.WHITE : color);
      g.draw(square);
      if (i == activeIndex) {
        g.setColor(color);
        g.draw(new Rectangle2D.Float(points [i][0] - half - unit, points [i][1] - half - unit, 2 * half + 2 * unit, 2 * half + 2 * unit));
      }
    }
    g.dispose();
  }

  /**
   * Writes a text on a white tag whose left bottom corner is at a point of the plan, at the same size
   * on the screen whatever the scale.
   */
  static void paintTag(Graphics2D g2D, String text, double x, double y, Color color, float planScale) {
    Graphics2D g = (Graphics2D)g2D.create();
    g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    float unit = 1 / planScale;
    g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 100).deriveFont(11.5f * unit));
    Rectangle2D bounds = g.getFontMetrics().getStringBounds(text, g);
    java.awt.geom.RoundRectangle2D tag = new java.awt.geom.RoundRectangle2D.Double(x, y - bounds.getHeight() - 5 * unit,
        bounds.getWidth() + 10 * unit, bounds.getHeight() + 5 * unit, 6 * unit, 6 * unit);
    g.setColor(new Color(255, 255, 255, 235));
    g.fill(tag);
    g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 140));
    g.setStroke(new BasicStroke(unit));
    g.draw(tag);
    g.setColor(new Color(0x202428));
    g.drawString(text, (float)(x + 5 * unit), (float)(y - 2.5f * unit - g.getFontMetrics().getDescent()));
    g.dispose();
  }

  /** The longest name written beside a device in the plan. */
  static final int MAX_LABEL_LENGTH = 24;

  /**
   * Returns the name written beside a device in the plan: the part of a long name before its first
   * parenthesis or comma, of {@value #MAX_LABEL_LENGTH} characters at most, as "Main panel" for
   * "Main panel (GE PowerMark Plus load center, 40 spaces, laundry room)". The whole name stays in
   * the lists, the schedules and the tip of the piece.
   */
  static String getShortName(String name) {
    String text = name.trim();
    if (text.length() <= MAX_LABEL_LENGTH) {
      return text;
    }
    int cut = text.length();
    for (char separator : new char [] {'(', ',', '\n', ';'}) {
      int index = text.indexOf(separator);
      if (index >= 3 && index < cut) {
        cut = index;
      }
    }
    text = text.substring(0, cut).trim();
    if (text.endsWith("-") || text.endsWith(":")) {
      text = text.substring(0, text.length() - 1).trim();
    }
    if (text.length() > MAX_LABEL_LENGTH) {
      // At the end of a word
      int space = text.lastIndexOf(' ', MAX_LABEL_LENGTH - 1);
      text = text.substring(0, space >= MAX_LABEL_LENGTH / 2 ? space : MAX_LABEL_LENGTH - 1).trim() + "\u2026";
    }
    return text;
  }

  /**
   * Returns where to write the name of a device so that it covers no name of a room and no name of
   * another device: its own place if it's free, otherwise the closest free place around the device,
   * or <code>null</code> if there's none.
   * @param bounds   the rectangle of the name written at the point (0, 0)
   * @param x        where the name is written now
   * @param reach    half the size of the device, with the gap between it and its name
   * @param occupied the rectangles of the names that are written already
   * @return the point where to write the name
   */
  static float [] getFreeLabelPlace(Rectangle2D bounds, float x, float y, float deviceX, float deviceY, float reach,
                                    List<Rectangle2D> occupied) {
    float width = (float)bounds.getWidth();
    float height = (float)bounds.getHeight();
    float sideX = reach + width / 2 + height * 0.3f;
    // Under the device, over it, at its sides, then farther
    float [][] places = {{x, y}, {deviceX, deviceY + reach + height}, {deviceX, deviceY - reach - height * 0.3f},
        {deviceX + sideX, deviceY + height * 0.3f}, {deviceX - sideX, deviceY + height * 0.3f},
        {deviceX + sideX, deviceY + reach + height}, {deviceX - sideX, deviceY + reach + height},
        {deviceX + sideX, deviceY - reach - height * 0.3f}, {deviceX - sideX, deviceY - reach - height * 0.3f},
        {deviceX, deviceY + reach + height * 2.3f}, {deviceX, deviceY - reach - height * 1.6f},
        {deviceX + sideX, deviceY + reach + height * 2.3f}, {deviceX - sideX, deviceY + reach + height * 2.3f},
        {deviceX + sideX, deviceY - reach - height * 1.6f}, {deviceX - sideX, deviceY - reach - height * 1.6f}};
    float margin = height * 0.15f;
    for (float [] place : places) {
      Rectangle2D label = new Rectangle2D.Double(bounds.getX() + place [0] - margin, bounds.getY() + place [1] - margin,
          bounds.getWidth() + 2 * margin, bounds.getHeight() + 2 * margin);
      boolean free = true;
      for (Rectangle2D other : occupied) {
        if (other.intersects(label)) {
          free = false;
          break;
        }
      }
      if (free) {
        return place;
      }
    }
    return null;
  }

  /**
   * Returns the devices of a level that a plan with a preset shows.
   */
  static List<HomePieceOfFurniture> getShownDevices(Home home, Level level, String preset) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : HomeSystems.getDevices(home)) {
      if (device.isVisible() && device.isAtLevel(level) && HomeSystems.isShown(device, preset)
          && !HomeSystems.isLayerHidden(home, device, true)) {
        devices.add(device);
      }
    }
    return devices;
  }

  /** The size under which the symbol of a device isn't read: 5 mm on paper, 14 pixels on the screen. */
  static final float MIN_SYMBOL_SIZE = 14;

  /**
   * Returns the devices drawn too small to be read at a scale, with the factor that draws each one
   * at {@value #MIN_SYMBOL_SIZE} pixels or points, the same size on paper whatever the scale of the
   * plan. The selected ones are left as they are, under their handles.
   */
  static Map<HomePieceOfFurniture, Float> getEnlargedDevices(List<HomePieceOfFurniture> devices, List<? extends Object> selectedItems,
                                                              float planScale) {
    Map<HomePieceOfFurniture, Float> enlarged = new java.util.IdentityHashMap<HomePieceOfFurniture, Float>();
    for (HomePieceOfFurniture device : devices) {
      float size = Math.max(device.getWidth(), device.getDepth());
      if (device.getPlanIcon() != null && !selectedItems.contains(device) && size > 0 && size <= 60
          && size * planScale < MIN_SYMBOL_SIZE) {
        // Three times at most, not to hide a room at the scale of a site plan
        enlarged.put(device, Float.valueOf(Math.min(3, MIN_SYMBOL_SIZE / (size * planScale))));
      }
    }
    return enlarged;
  }

  /**
   * Paints the runs - cables, pipes and ducts - of a level as lines: cables solid, low voltage in
   * dashes and dots, cold blue and hot red, drains thick and green, gas in yellow dashes, ducts as
   * a double line.
   */
  static void paintRuns(Graphics2D g2D, Home home, Level level, String preset, float planScale) {
    paintRuns(g2D, home, level, preset, planScale, null);
  }

  /** How much of the devices and of the runs out of the highlighted circuit shows. */
  static final float DIMMED_ALPHA = 0.22f;
  private static final Color HALO_COLOR = new Color(255, 196, 0, 170);

  /**
   * Paints a halo under the devices of the circuit that is highlighted.
   * @param enlargedDevices the devices drawn larger than they are with their factor, or <code>null</code>
   */
  static void paintDeviceHalos(Graphics2D g2D, List<HomePieceOfFurniture> devices, Map<HomePieceOfFurniture, Float> enlargedDevices,
                               float planScale) {
    Graphics2D g = (Graphics2D)g2D.create();
    g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
    g.setColor(HALO_COLOR);
    for (HomePieceOfFurniture device : devices) {
      Float factor = enlargedDevices != null ? enlargedDevices.get(device) : null;
      double size = Math.max(device.getWidth(), device.getDepth()) * (factor != null ? factor.floatValue() : 1) + 12 / planScale;
      g.fill(new java.awt.geom.Ellipse2D.Double(device.getX() - size / 2, device.getY() - size / 2, size, size));
    }
    g.dispose();
  }

  /**
   * Paints the runs of a level, the ones of an other circuit than <code>highlightedCircuit</code> dimmed
   * and its own ones over a halo, if it isn't <code>null</code>.
   */
  static void paintRuns(Graphics2D g2D, Home home, Level level, String preset, float planScale, String highlightedCircuit) {
    Graphics2D g = (Graphics2D)g2D.create();
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>(home.getFurniture());
    // The runs of the same wall side by side, each in its lane
    HomeRunLanes lanes = HomeRunLanes.getInstance(home, level, planScale);
    // Under the runs of a bundle, a light band that keeps their dashes apart from the hatch of the wall
    g.setColor(new Color(255, 255, 255, 215));
    g.setStroke(new BasicStroke((HomeRunLanes.LANE_PIXELS + 0.5f) / planScale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
    for (HomePieceOfFurniture piece : pieces) {
      if (HomeSystems.isRun(piece) && lanes.isShifted(piece)) {
        g.draw(getRunPath(lanes.getPath(piece)));
      }
    }
    java.awt.Composite composite = g.getComposite();
    java.awt.Composite dimmedComposite = java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, DIMMED_ALPHA);
    if (highlightedCircuit != null) {
      g.setColor(HALO_COLOR);
      g.setStroke(new BasicStroke(9 / planScale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      for (HomePieceOfFurniture piece : pieces) {
        if (HomeSystems.isRun(piece) && lanes.getPath(piece) != null && highlightedCircuit.equalsIgnoreCase(HomeSystems.getRunCircuit(piece))) {
          g.draw(getRunPath(lanes.getPath(piece)));
        }
      }
    }
    for (HomePieceOfFurniture piece : pieces) {
      if (!HomeSystems.isRun(piece) || !piece.isVisible() || !piece.isAtLevel(level)) {
        continue;
      }
      float [][] points = lanes.getPath(piece);
      if (points == null || points.length < 2) {
        continue;
      }
      String system = HomeSystems.getRunSystem(piece);
      g.setComposite(highlightedCircuit != null && !highlightedCircuit.equalsIgnoreCase(HomeSystems.getRunCircuit(piece))
          ? dimmedComposite : composite);
      paintRun(g, home, piece, system, getRunPath(points), 1 / planScale);
    }
    g.dispose();
  }

  private static void paintRun(Graphics2D g, Home home, HomePieceOfFurniture piece, String system, java.awt.geom.Path2D path, float unit) {
    g.setColor(getRunColor(system));
    g.setStroke(getRunStroke(system, unit));
    applyLayerStyle(g, home, piece, system, unit);
    g.draw(path);
    if (system.startsWith("hvac")) {
      // Two lines, the width of the duct apart
      g.setColor(Color.WHITE);
      g.setStroke(new BasicStroke(Math.max(15, 5 * unit) - 2.4f * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
      g.draw(path);
    }
  }

  /**
   * Returns the systems of the runs of a level that a plan with a preset shows, a hot supply line apart
   * from a cold one, in the order of the layers.
   */
  static List<String> getShownRunSystems(Home home, Level level, String preset) {
    List<String> systems = new ArrayList<String>();
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (HomeSystems.isRun(piece) && piece.isVisible() && piece.isAtLevel(level) && HomeSystems.isRunShown(piece, preset)
          && !HomeSystems.isLayerHidden(home, piece, true)) {
        String system = HomeSystems.getRunSystem(piece);
        if (system != null && !systems.contains(system)) {
          systems.add(system);
        }
      }
    }
    final List<String> layers = HomeSystems.getLayers();
    java.util.Collections.sort(systems, new java.util.Comparator<String>() {
        public int compare(String system1, String system2) {
          int index1 = layers.indexOf(system1.replace(".hot", ""));
          int index2 = layers.indexOf(system2.replace(".hot", ""));
          return index1 != index2 ? index1 - index2 : system1.compareTo(system2);
        }
      });
    return systems;
  }

  /**
   * Paints a sample of the line of a system between two points, with the color and the line type of its layer.
   */
  static void paintRunSample(Graphics2D g2D, Home home, String system, float x1, float x2, float y, float unit) {
    Graphics2D g = (Graphics2D)g2D.create();
    g.setColor(getRunColor(system));
    g.setStroke(getRunStroke(system, unit));
    boolean duct = system.startsWith("hvac");
    if (duct) {
      g.setStroke(new BasicStroke(7 * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
    }
    if (home != null && home.getProperty(HomeSystems.LAYER_STYLES_PROPERTY) != null) {
      applyLayerStyle(g, home, system.replace(".hot", ""), system, unit);
    }
    g.draw(new Line2D.Float(x1, y, x2, y));
    if (duct) {
      g.setColor(Color.WHITE);
      g.setStroke(new BasicStroke(4.6f * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
      g.draw(new Line2D.Float(x1, y, x2, y));
    }
    g.dispose();
  }

  /**
   * Gives the color and the line type chosen for the layer of a run, if it has any: a hot supply
   * line stays red, and the line keeps its width.
   */
  private static void applyLayerStyle(Graphics2D g, Home home, HomePieceOfFurniture run, String system, float unit) {
    if (home.getProperty(HomeSystems.LAYER_STYLES_PROPERTY) == null) {
      return;
    }
    applyLayerStyle(g, home, HomeSystems.getLayer(run), system, unit);
  }

  private static void applyLayerStyle(Graphics2D g, Home home, String layer, String system, float unit) {
    Integer color = HomeSystems.getLayerColor(home, layer);
    if (color != null && !system.endsWith(".hot")) {
      g.setColor(new Color(color.intValue()));
    }
    String lineType = HomeSystems.getLayerLineType(home, layer);
    if (lineType != null && g.getStroke() instanceof BasicStroke) {
      float width = ((BasicStroke)g.getStroke()).getLineWidth();
      float dash = Math.max(8 * unit, width * 2);
      float [] dashes = "dashed".equals(lineType) ? new float [] {dash, dash * 0.6f}
          : "dotted".equals(lineType) ? new float [] {dash * 0.25f, dash * 0.5f}
          : "dash_dot".equals(lineType) ? new float [] {dash, dash * 0.45f, dash * 0.25f, dash * 0.45f} : null;
      g.setStroke(dashes != null
          ? new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, dashes, 0)
          : new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    }
  }

  /**
   * Paints the switch legs and the circuits of the devices.
   */
  static void paintLinks(Graphics2D g2D, Home home, List<HomePieceOfFurniture> devices, float planScale) {
    if (devices.isEmpty()) {
      return;
    }
    Graphics2D g = (Graphics2D)g2D.create();
    // Switch legs
    float dash = 7 / planScale;
    g.setStroke(new BasicStroke(1.3f / planScale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1,
        new float [] {dash, dash * 0.7f}, 0));
    g.setColor(ELECTRICAL_COLOR);
    for (HomePieceOfFurniture device : devices) {
      if (!HomeSystems.isSwitch(device)) {
        continue;
      }
      for (HomePieceOfFurniture light : HomeSystems.getControlled(home, device)) {
        if (!light.isVisible() || light.getLevel() != device.getLevel()) {
          continue;
        }
        double dx = light.getX() - device.getX();
        double dy = light.getY() - device.getY();
        double length = Math.hypot(dx, dy);
        if (length < 1) {
          continue;
        }
        // An arc that bows a sixth of its length to its side
        double bow = length / 6;
        g.draw(new QuadCurve2D.Double(device.getX(), device.getY(),
            device.getX() + dx / 2 - dy / length * bow, device.getY() + dy / 2 + dx / length * bow,
            light.getX(), light.getY()));
      }
    }
    // The circuit of each device, beside it: read at any zoom, never under 7 cm of the plan
    float size = Math.max(7, 10 / planScale);
    Font font = new Font(Font.SANS_SERIF, Font.BOLD, 100).deriveFont(size);
    g.setFont(font);
    FontMetrics metrics = g.getFontMetrics();
    for (HomePieceOfFurniture device : devices) {
      String circuit = HomeSystems.getCircuit(device);
      if (circuit == null) {
        continue;
      }
      // In front of the device, toward the room
      double frontX = -Math.sin(device.getAngle());
      double frontY = Math.cos(device.getAngle());
      double distance = device.getDepth() / 2 + size * 0.9;
      Rectangle2D bounds = metrics.getStringBounds(circuit, g);
      float x = (float)(device.getX() + frontX * (distance + Math.abs(frontX) * bounds.getWidth() / 2) - bounds.getWidth() / 2);
      float y = (float)(device.getY() + frontY * distance + size * 0.35);
      g.setColor(new Color(255, 255, 255, 190));
      g.fill(new Rectangle2D.Double(x - size * 0.15, y - size * 0.85, bounds.getWidth() + size * 0.3, size * 1.1));
      g.setColor(getColor(device));
      g.drawString(circuit, x, y);
    }
    // The home run of each circuit: an arrow from the device the closest to its panel, toward it
    java.util.Map<String, HomePieceOfFurniture> closestDevices = new LinkedHashMap<String, HomePieceOfFurniture>();
    java.util.Map<String, HomePieceOfFurniture> panels = new LinkedHashMap<String, HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : devices) {
      String circuit = HomeSystems.getCircuit(device);
      if (circuit == null || "panel".equals(HomeSystems.getTypeName(device))) {
        continue;
      }
      HomePieceOfFurniture panel = panels.get(circuit);
      if (panel == null && !panels.containsKey(circuit)) {
        panel = HomeSystems.getPanel(home, device);
        panels.put(circuit, panel);
      }
      if (panel != null && panel.getLevel() == device.getLevel()) {
        HomePieceOfFurniture closest = closestDevices.get(circuit);
        if (closest == null || Math.hypot(device.getX() - panel.getX(), device.getY() - panel.getY())
                < Math.hypot(closest.getX() - panel.getX(), closest.getY() - panel.getY())) {
          closestDevices.put(circuit, device);
        }
      }
    }
    g.setColor(ELECTRICAL_COLOR);
    g.setStroke(new BasicStroke(1.3f / planScale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    for (java.util.Map.Entry<String, HomePieceOfFurniture> entry : closestDevices.entrySet()) {
      HomePieceOfFurniture device = entry.getValue();
      HomePieceOfFurniture panel = panels.get(entry.getKey());
      double dx = panel.getX() - device.getX();
      double dy = panel.getY() - device.getY();
      double length = Math.hypot(dx, dy);
      if (length < 40) {
        continue;
      }
      dx /= length;
      dy /= length;
      double start = Math.max(device.getWidth(), device.getDepth()) / 2 + 2;
      double arrow = Math.min(length - start, Math.max(30, 26 / planScale));
      double tipX = device.getX() + dx * (start + arrow);
      double tipY = device.getY() + dy * (start + arrow);
      double head = Math.max(7, 6 / planScale);
      g.draw(new Line2D.Double(device.getX() + dx * start, device.getY() + dy * start, tipX, tipY));
      g.draw(new Line2D.Double(tipX, tipY, tipX - dx * head - dy * head * 0.5, tipY - dy * head + dx * head * 0.5));
      g.draw(new Line2D.Double(tipX, tipY, tipX - dx * head + dy * head * 0.5, tipY - dy * head - dx * head * 0.5));
    }
    g.dispose();
  }

  /**
   * Returns the rows of the legend: for each type of device shown, the first device of that type and their count.
   */
  private static Map<String, Object []> getLegendRows(List<HomePieceOfFurniture> devices) {
    Map<String, Object []> rows = new LinkedHashMap<String, Object []>();
    for (String category : new String [] {"electrical", "lowvoltage", "plumbing", "hvac"}) {
      for (HomePieceOfFurniture device : devices) {
        if (category.equals(HomeSystems.getCategory(device))) {
          String key = HomeSystems.getTypeName(device)
              + ("dimmer".equals(device.getProperty("deviceStyle")) ? "/dimmer" : "");
          Object [] row = rows.get(key);
          if (row == null) {
            rows.put(key, new Object [] {device, Integer.valueOf(1)});
          } else {
            row [1] = Integer.valueOf(((Integer)row [1]).intValue() + 1);
          }
        }
      }
    }
    return rows;
  }

  /**
   * Returns what the runs of a system are called in a legend, as "Low voltage: data cable".
   */
  static String getRunLabel(String system) {
    boolean hot = system.endsWith(".hot");
    String layer = hot ? system.substring(0, system.length() - 4) : system;
    return HomeSystems.getLayerLabel(layer) + (system.startsWith("plumbing.supply") ? (hot ? ", hot line" : ", cold line")
        : system.startsWith("hvac") ? " duct" : system.startsWith("plumbing") ? " pipe" : " cable");
  }

  private static boolean hasSwitchLegs(Home home, List<HomePieceOfFurniture> devices) {
    for (HomePieceOfFurniture device : devices) {
      if (HomeSystems.isSwitch(device) && !HomeSystems.getControlled(home, device).isEmpty()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the place of the legend at the right of the items of a plan, or <code>null</code> if it has nothing to list.
   */
  static Rectangle2D getLegendBounds(Home home, List<HomePieceOfFurniture> devices, List<String> runSystems, Rectangle2D itemsBounds) {
    int rows = getLegendRows(devices).size() + runSystems.size();
    if (rows == 0 || itemsBounds == null) {
      return null;
    }
    if (hasSwitchLegs(home, devices)) {
      rows++;
    }
    double x = itemsBounds.getMaxX() + LEGEND_MARGIN;
    double y = itemsBounds.getMinY();
    // A place given for a picture of a part of the plan
    String place = home.getProperty(HomeSystems.LEGEND_PROPERTY);
    if (place != null && place.indexOf(';') > 0) {
      try {
        x = Double.parseDouble(place.substring(0, place.indexOf(';')));
        y = Double.parseDouble(place.substring(place.indexOf(';') + 1));
      } catch (NumberFormatException ex) {
        // At the right of the plan
      }
    }
    return new Rectangle2D.Double(x, y, LEGEND_WIDTH, (rows + 1.6) * LEGEND_ROW);
  }

  /**
   * Paints the legend of the devices: their symbol, what they are and their count.
   */
  static void paintLegend(Graphics2D g2D, Home home, List<HomePieceOfFurniture> devices, List<String> runSystems, Rectangle2D bounds,
                          Color backgroundColor, Color foregroundColor, Component component, float planScale) {
    if (bounds == null) {
      return;
    }
    Graphics2D g = (Graphics2D)g2D.create();
    g.setColor(backgroundColor);
    g.fill(bounds);
    g.setColor(foregroundColor);
    g.setStroke(new BasicStroke(1.5f / planScale));
    g.draw(bounds);
    Font titleFont = new Font(Font.SANS_SERIF, Font.BOLD, 100).deriveFont(LEGEND_ROW * 0.55f);
    Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 100).deriveFont(LEGEND_ROW * 0.45f);
    g.setFont(titleFont);
    float x = (float)bounds.getX() + LEGEND_ROW * 0.4f;
    float y = (float)bounds.getY() + LEGEND_ROW;
    g.drawString("Legend", x, y);
    g.setFont(font);
    for (Object [] row : getLegendRows(devices).values()) {
      y += LEGEND_ROW;
      HomePieceOfFurniture device = (HomePieceOfFurniture)row [0];
      if (device.getPlanIcon() != null) {
        Icon icon = IconManager.getInstance().getIcon(device.getPlanIcon(), 128, null);
        if (icon.getIconWidth() > 0 && icon.getIconHeight() > 0) {
          AffineTransform transform = g.getTransform();
          // Drawn in a square of 0.8 row, at the proportions of the device
          float side = LEGEND_ROW * 0.8f;
          float size = Math.max(device.getWidth(), device.getDepth());
          boolean proportions = size > 0 && device.getWidth() > 0 && device.getDepth() > 0
              && Math.max(device.getWidth(), device.getDepth()) <= 2.2f * Math.min(device.getWidth(), device.getDepth());
          g.translate(x + side / 2, y - LEGEND_ROW * 0.3f);
          if (proportions) {
            g.scale(side * device.getWidth() / size / icon.getIconWidth(), side * device.getDepth() / size / icon.getIconHeight());
          } else {
            // A long device keeps the look of its symbol, a little flatter than a square
            g.scale(side / icon.getIconWidth(), side * 0.62f / icon.getIconHeight());
          }
          icon.paintIcon(component, g, -icon.getIconWidth() / 2, -icon.getIconHeight() / 2);
          g.setTransform(transform);
        }
      }
      g.setColor(foregroundColor);
      String style = device.getProperty("deviceStyle");
      g.drawString(HomeSystems.getTypeLabel(HomeSystems.getTypeName(device))
          + ("dimmer".equals(style) ? " (dimmer)" : "") + "  x " + row [1], x + LEGEND_ROW * 1.3f, y - LEGEND_ROW * 0.15f);
    }
    if (hasSwitchLegs(home, devices)) {
      y += LEGEND_ROW;
      float dash = LEGEND_ROW * 0.16f;
      g.setColor(ELECTRICAL_COLOR);
      g.setStroke(new BasicStroke(LEGEND_ROW * 0.05f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1,
          new float [] {dash, dash * 0.7f}, 0));
      g.draw(new Line2D.Float(x, y - LEGEND_ROW * 0.3f, x + LEGEND_ROW * 0.9f, y - LEGEND_ROW * 0.3f));
      g.setColor(foregroundColor);
      g.drawString("Switch leg, from a switch to its lights", x + LEGEND_ROW * 1.3f, y - LEGEND_ROW * 0.15f);
    }
    // The line of each system that has runs
    for (String system : runSystems) {
      y += LEGEND_ROW;
      paintRunSample(g, home, system, x, x + LEGEND_ROW * 0.95f, y - LEGEND_ROW * 0.3f, LEGEND_ROW * 0.045f);
      g.setColor(foregroundColor);
      g.drawString(getRunLabel(system), x + LEGEND_ROW * 1.3f, y - LEGEND_ROW * 0.15f);
    }
    g.dispose();
  }
}

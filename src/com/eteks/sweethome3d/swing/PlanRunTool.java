/*
 * PlanRunTool.java 4 dec. 2026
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
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * The tool that draws a run - a cable, a pipe or a duct - in the plan point by point: each click adds
 * a point, on a device to attach an end to it, in a wall to follow it, at a right angle from the point
 * before unless Shift is held. A double-click or Enter ends the run, Backspace removes its last point
 * and Escape gives it up. The run is created by the command <code>add_run</code> with its points.
 * @author Sweet Home 3D
 */
public class PlanRunTool implements PlanComponent.DragPointerTool {
  /**
   * Gets what the tool tells while it draws.
   */
  public interface Listener {
    /**
     * The tool has something to tell about what the next click does.
     */
    public void hintChanged(String hint);

    /**
     * A run was drawn, or couldn't be: <code>answer</code> is what the command answered.
     */
    public void runDrawn(String answer);

    /**
     * Escape was pressed with no run being drawn: the tool asks to be put away.
     */
    public void stopAsked();
  }

  /**
   * Where the pointer goes once it snapped.
   */
  static final class Snap {
    double  x;
    double  y;
    /** The device the point is attached to, or <code>null</code>. */
    HomePieceOfFurniture device;
    /** <code>true</code> if the point is on the center line of a wall. */
    boolean wall;
  }

  /** How far in pixels a device or the center line of a wall pulls the pointer. */
  private static final float SNAP_PIXELS = 10;

  private final Home                         home;
  private final PlanComponent                plan;
  private final SystemsPalette.CommandRunner runner;
  private final Listener                     listener;
  private final List<double []>              points = new ArrayList<double []>();
  private String               system = "electrical.power";
  private String               size;
  /** ceiling, floor or height. */
  private String               place = "ceiling";
  private double               height = 30;
  private String               status = "as_built";
  private String               circuit;
  private HomePieceOfFurniture startDevice;
  private Snap                 hover;

  public PlanRunTool(Home home, PlanComponent plan, SystemsPalette.CommandRunner runner, Listener listener) {
    this.home = home;
    this.plan = plan;
    this.runner = runner;
    this.listener = listener;
  }

  /**
   * Sets what the runs drawn from now on are.
   * @param place   <code>ceiling</code>, <code>floor</code> or <code>height</code>
   * @param height  the height of the run above the floor when <code>place</code> is <code>height</code>
   * @param circuit its circuit, or <code>null</code>
   */
  public void setOptions(String system, String size, String place, double height, String status, String circuit) {
    this.system = system;
    this.size = size != null && size.trim().length() > 0 ? size.trim() : null;
    this.place = place;
    this.height = height;
    this.status = status;
    this.circuit = circuit != null && circuit.trim().length() > 0 ? circuit.trim() : null;
  }

  /**
   * Returns the count of points of the run being drawn.
   */
  public int getPointCount() {
    return this.points.size();
  }

  /**
   * Returns the height above the floor the run travels at.
   */
  double getTravelHeight() {
    return "height".equals(this.place) ? this.height
        : HomeSystems.getRunHeight(this.home, this.home.getSelectedLevel(), this.place);
  }

  // ---- Snapping, shared with the handles of a run ----

  /**
   * Returns where a point of a run goes when the pointer is at (<code>x</code>, <code>y</code>): on the
   * device under it, otherwise at a right angle from <code>previous</code> unless <code>free</code>, and
   * on the center line of the wall it reaches.
   * @param previous the point {x, y} before this one, or <code>null</code>
   * @param ignored  a device that doesn't pull the pointer, or <code>null</code>
   */
  static Snap snap(Home home, Level level, float x, float y, double [] previous, boolean free, float planScale,
                   String system, HomePieceOfFurniture ignored) {
    Snap snap = new Snap();
    double margin = Math.max(4, SNAP_PIXELS / planScale);
    HomePieceOfFurniture device = HomeSystems.getDeviceAt(home, level, x, y, margin);
    if (device != null && device != ignored) {
      double [] anchor = HomeSystems.getRunAnchor(home, device, system);
      snap.x = anchor [0];
      snap.y = anchor [1];
      snap.device = device;
      return snap;
    }
    snap.x = x;
    snap.y = y;
    if (previous != null && !free) {
      // Along x or along y from the point before
      boolean alongX = Math.abs(x - previous [0]) >= Math.abs(y - previous [1]);
      if (alongX) {
        snap.y = previous [1];
      } else {
        snap.x = previous [0];
      }
      // Up to the center line of the wall it reaches
      for (int i = 0; i < 2; i++) {
        double [] inWall = HomeSystems.getPointInWall(home, level, snap.x, snap.y, margin);
        if (inWall == null) {
          break;
        }
        snap.wall = true;
        if (alongX) {
          if (Math.abs(inWall [1] - snap.y) < 0.5) {
            break;
          }
          snap.x = inWall [0];
        } else {
          if (Math.abs(inWall [0] - snap.x) < 0.5) {
            break;
          }
          snap.y = inWall [1];
        }
      }
    } else {
      double [] inWall = HomeSystems.getPointInWall(home, level, x, y, margin);
      if (inWall != null) {
        snap.x = inWall [0];
        snap.y = inWall [1];
        snap.wall = true;
      }
    }
    // To the centimeter out of the walls, to the millimeter in the middle of a wall
    snap.x = snap.wall ? Math.round(snap.x * 10) / 10. : Math.round(snap.x);
    snap.y = snap.wall ? Math.round(snap.y * 10) / 10. : Math.round(snap.y);
    return snap;
  }

  static String formatLength(double length) {
    return String.format(Locale.US, "%.2f m", length / 100);
  }

  // ---- The pointer ----

  private Snap snap(float x, float y, boolean shiftDown) {
    return snap(this.home, this.home.getSelectedLevel(), x, y,
        this.points.isEmpty() ? null : this.points.get(this.points.size() - 1), shiftDown, this.plan.getScale(), this.system,
        this.points.isEmpty() ? null : this.startDevice);
  }

  public void pointerMoved(float x, float y) {
    pointerMoved(x, y, false, false);
  }

  public boolean pointerMoved(float x, float y, boolean pressed, boolean shiftDown) {
    this.hover = snap(x, y, shiftDown);
    updateHint();
    return true;
  }

  public void pointerPressed(float x, float y) {
    pointerPressed(x, y, 1, false);
  }

  public boolean pointerPressed(float x, float y, int clickCount, boolean shiftDown) {
    Snap snap = snap(x, y, shiftDown);
    this.hover = snap;
    double [] last = this.points.isEmpty() ? null : this.points.get(this.points.size() - 1);
    boolean samePoint = last != null && Math.hypot(last [0] - snap.x, last [1] - snap.y) < Math.max(1, 3 / this.plan.getScale());
    if (clickCount >= 2 && this.points.isEmpty()) {
      // The second click of a double-click that ended a run on a device
    } else if (clickCount >= 2) {
      // The first click of a double-click added its point
      if (!samePoint && this.points.size() >= 1) {
        this.points.add(new double [] {snap.x, snap.y});
      }
      finish(snap.device);
    } else if (this.points.isEmpty()) {
      this.startDevice = snap.device;
      this.points.add(new double [] {snap.x, snap.y});
      updateHint();
    } else if (!samePoint) {
      this.points.add(new double [] {snap.x, snap.y});
      if (snap.device != null) {
        // A run that reaches a device ends there
        finish(snap.device);
      } else {
        updateHint();
      }
    }
    return true;
  }

  public void pointerReleased(float x, float y) {
  }

  public boolean pointerSecondaryPressed(float x, float y) {
    // The contextual menu of the plan stays
    return false;
  }

  public boolean keyPressed(int keyCode) {
    if (keyCode == KeyEvent.VK_ENTER) {
      finish(null);
    } else if (keyCode == KeyEvent.VK_BACK_SPACE || keyCode == KeyEvent.VK_DELETE) {
      if (!this.points.isEmpty()) {
        this.points.remove(this.points.size() - 1);
        if (this.points.isEmpty()) {
          this.startDevice = null;
        }
      }
      updateHint();
    } else if (keyCode == KeyEvent.VK_ESCAPE) {
      if (this.points.isEmpty()) {
        this.listener.stopAsked();
      } else {
        cancel();
      }
    } else {
      return false;
    }
    return true;
  }

  /**
   * Forgets the run being drawn.
   */
  public void cancel() {
    this.points.clear();
    this.startDevice = null;
    updateHint();
    this.plan.repaint();
  }

  /**
   * Returns the points {x, y, height} of the run with a point more, or without if <code>next</code> is
   * <code>null</code>: up or down in the wall from the device it starts from and to the one it ends at.
   */
  private List<double []> getPath(Snap next, HomePieceOfFurniture endDevice) {
    double travelHeight = getTravelHeight();
    List<double []> path = new ArrayList<double []>();
    if (this.startDevice != null && !this.points.isEmpty()) {
      path.add(HomeSystems.getRunAnchor(this.home, this.startDevice, this.system));
    }
    for (double [] point : this.points) {
      path.add(new double [] {point [0], point [1], travelHeight});
    }
    if (next != null) {
      path.add(new double [] {next.x, next.y, travelHeight});
      endDevice = next.device;
    }
    if (endDevice != null && path.size() > 1) {
      path.add(HomeSystems.getRunAnchor(this.home, endDevice, this.system));
    }
    return path;
  }

  private static double getLength(List<double []> path) {
    double length = 0;
    for (int i = 1; i < path.size(); i++) {
      length += Math.sqrt(Math.pow(path.get(i) [0] - path.get(i - 1) [0], 2) + Math.pow(path.get(i) [1] - path.get(i - 1) [1], 2)
          + Math.pow(path.get(i) [2] - path.get(i - 1) [2], 2));
    }
    return length;
  }

  private String describe(HomePieceOfFurniture device) {
    HomeItemIds.ensureIds(this.home);
    return device.getName() + " " + HomeItemIds.getId(device);
  }

  private void updateHint() {
    String kind = this.system.startsWith("hvac") ? "duct" : this.system.startsWith("plumbing") ? "pipe" : "cable";
    StringBuilder hint = new StringBuilder();
    if (this.points.isEmpty()) {
      if (this.hover != null && this.hover.device != null) {
        hint.append("Click to start the ").append(kind).append(" at ").append(describe(this.hover.device)).append(".");
      } else {
        hint.append("Click where the ").append(kind).append(" starts: on a device to attach it, in a wall to follow it, or anywhere.");
      }
      hint.append(" Escape puts the tool away.");
    } else {
      List<double []> path = getPath(this.hover, null);
      double [] last = this.points.get(this.points.size() - 1);
      if (this.hover != null) {
        hint.append("Segment ").append(formatLength(Math.hypot(this.hover.x - last [0], this.hover.y - last [1]))).append(", ")
            .append(formatLength(getLength(path))).append(" in all. ");
        if (this.hover.device != null) {
          hint.append("Click to end it at ").append(describe(this.hover.device)).append(". ");
        }
      }
      hint.append("Double-click or Enter ends the ").append(kind)
          .append(", Backspace removes the last point, Shift frees the angle, Escape gives it up.");
    }
    this.listener.hintChanged(hint.toString());
  }

  /**
   * Creates the run through the points clicked, as one change that Edit &gt; Undo takes back.
   */
  private void finish(HomePieceOfFurniture endDevice) {
    if (this.points.size() < 2) {
      this.listener.hintChanged("A run needs two points: click the next one, or Escape gives it up.");
      return;
    }
    HomeItemIds.ensureIds(this.home);
    List<Object> pathPoints = new ArrayList<Object>();
    for (double [] point : getPath(null, endDevice)) {
      List<Object> coordinates = new ArrayList<Object>();
      for (double coordinate : point) {
        coordinates.add(Double.valueOf(Math.round(coordinate * 10) / 10.));
      }
      pathPoints.add(coordinates);
    }
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "add_run");
    command.put("system", this.system);
    if (this.size != null) {
      command.put("size", this.size);
    }
    command.put("points", pathPoints);
    if (this.startDevice != null) {
      command.put("from", HomeItemIds.getId(this.startDevice));
    }
    if (endDevice != null) {
      command.put("to", HomeItemIds.getId(endDevice));
    }
    if (this.circuit != null) {
      command.put("circuit", this.circuit);
    }
    command.put("status", this.status);
    command.put("outside", Boolean.TRUE);
    if (this.home.getSelectedLevel() != null) {
      command.put("level", this.home.getSelectedLevel().getName());
    }
    String answer = this.runner.run(command);
    this.points.clear();
    this.startDevice = null;
    this.hover = null;
    this.plan.systemsChanged();
    this.listener.runDrawn(answer);
  }

  // ---- What it draws ----

  public void paint(Graphics2D g2D, Level level, float planScale) {
    if (this.hover == null && this.points.isEmpty()) {
      return;
    }
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    float unit = 1 / planScale;
    Color color = PlanSystemsPainter.getRunColor(this.system);
    if (!this.points.isEmpty()) {
      Path2D path = new Path2D.Double();
      path.moveTo(this.points.get(0) [0], this.points.get(0) [1]);
      for (int i = 1; i < this.points.size(); i++) {
        path.lineTo(this.points.get(i) [0], this.points.get(i) [1]);
      }
      g2D.setColor(color);
      g2D.setStroke(new BasicStroke(2.2f * unit, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g2D.draw(path);
      double [] last = this.points.get(this.points.size() - 1);
      if (this.hover != null) {
        // The segment the next click adds
        g2D.setStroke(new BasicStroke(1.6f * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float [] {6 * unit, 4 * unit}, 0));
        g2D.draw(new Line2D.Double(last [0], last [1], this.hover.x, this.hover.y));
      }
      for (double [] point : this.points) {
        Rectangle2D square = new Rectangle2D.Double(point [0] - 3.5 * unit, point [1] - 3.5 * unit, 7 * unit, 7 * unit);
        g2D.setColor(Color.WHITE);
        g2D.fill(square);
        g2D.setColor(color);
        g2D.setStroke(new BasicStroke(1.3f * unit));
        g2D.draw(square);
      }
    }
    if (this.hover != null) {
      // Where the next point goes: a ring around a device, a diamond in a wall, a cross elsewhere
      g2D.setColor(color);
      g2D.setStroke(new BasicStroke(1.6f * unit));
      if (this.hover.device != null) {
        double radius = Math.max(this.hover.device.getWidth(), this.hover.device.getDepth()) / 2 + 5 * unit;
        g2D.draw(new Ellipse2D.Double(this.hover.device.getX() - radius, this.hover.device.getY() - radius, 2 * radius, 2 * radius));
        g2D.fill(new Ellipse2D.Double(this.hover.x - 3 * unit, this.hover.y - 3 * unit, 6 * unit, 6 * unit));
      } else if (this.hover.wall) {
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(this.hover.x - 5 * unit, this.hover.y);
        diamond.lineTo(this.hover.x, this.hover.y - 5 * unit);
        diamond.lineTo(this.hover.x + 5 * unit, this.hover.y);
        diamond.lineTo(this.hover.x, this.hover.y + 5 * unit);
        diamond.closePath();
        g2D.setColor(Color.WHITE);
        g2D.fill(diamond);
        g2D.setColor(color);
        g2D.draw(diamond);
      } else {
        g2D.draw(new Line2D.Double(this.hover.x - 5 * unit, this.hover.y, this.hover.x + 5 * unit, this.hover.y));
        g2D.draw(new Line2D.Double(this.hover.x, this.hover.y - 5 * unit, this.hover.x, this.hover.y + 5 * unit));
      }
      // The length of the segment and of the whole run, beside the pointer
      String tag;
      if (this.points.isEmpty()) {
        tag = this.hover.device != null ? "Start at " + this.hover.device.getName() : this.hover.wall ? "Start in the wall" : "Start here";
      } else {
        double [] last = this.points.get(this.points.size() - 1);
        tag = formatLength(Math.hypot(this.hover.x - last [0], this.hover.y - last [1])) + "   total "
            + formatLength(getLength(getPath(this.hover, null)))
            + (this.hover.device != null ? "   end at " + this.hover.device.getName() : "");
      }
      PlanSystemsPainter.paintTag(g2D, tag, this.hover.x + 12 * unit, this.hover.y - 10 * unit, color, planScale);
    }
  }
}

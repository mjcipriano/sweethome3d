/*
 * PlanRunEditor.java 4 dec. 2026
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
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Path2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeRunLanes;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.PlanController;

/**
 * The handles of the run selected in a plan: a square at each of its points, dragged to move the
 * point, and its segments, dragged to pull a new point out of them. Delete removes the point whose
 * handle was clicked, a double-click shows the properties of the run, and the menu of the plan gets
 * the items that split it and show its properties. Each change runs the command
 * <code>modify_run</code> or <code>split_run</code> as one change that Edit &gt; Undo takes back.
 * @author Sweet Home 3D
 */
public class PlanRunEditor implements PlanComponent.DragPointerTool {
  /** How far in pixels from a handle or from the line of a run a click still gets it. */
  private static final float HANDLE_PIXELS = 7;
  private static final float LINE_PIXELS = 5;

  private final Home                         home;
  private final PlanComponent                plan;
  private final PlanController               controller;
  private final SystemsPalette.CommandRunner runner;

  /** The index of the point whose handle was clicked last, or -1. */
  private int         selectedPoint = -1;
  private HomePieceOfFurniture selectedPointRun;
  /** The point being dragged, or -1. */
  private int         draggedPoint = -1;
  /** The index of the point the segment being pulled starts from, or -1. */
  private int         pulledSegment = -1;
  private float []    pressPoint;
  private boolean     moved;
  private PlanRunTool.Snap dragSnap;
  private int         hoverPoint = -1;
  private final List<JMenuItem> popupItems = new ArrayList<JMenuItem>();
  private JPopupMenu.Separator  popupSeparator;
  private float []    popupPoint;

  public PlanRunEditor(Home home, PlanComponent plan, PlanController controller, SystemsPalette.CommandRunner runner) {
    this.home = home;
    this.plan = plan;
    this.controller = controller;
    this.runner = runner;
  }

  /**
   * Gives a plan the handles of its runs, and its menu the items about the selected run.
   */
  public static PlanRunEditor install(Home home, final PlanComponent plan, PlanController controller,
                                      SystemsPalette.CommandRunner runner) {
    final PlanRunEditor editor = new PlanRunEditor(home, plan, controller, runner);
    plan.setItemEditor(editor);
    // The menu of the plan may be set later
    plan.addPropertyChangeListener("componentPopupMenu", new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (ev.getNewValue() instanceof JPopupMenu) {
            editor.installPopupItems((JPopupMenu)ev.getNewValue());
          }
        }
      });
    if (plan.getComponentPopupMenu() != null) {
      editor.installPopupItems(plan.getComponentPopupMenu());
    }
    return editor;
  }

  // ---- The selected run ----

  /**
   * Returns the run whose handles are shown: the only selected item, if it's a run of the level shown.
   */
  public HomePieceOfFurniture getSelectedRun() {
    List<Selectable> selectedItems = this.home.getSelectedItems();
    if (selectedItems.size() == 1 && selectedItems.get(0) instanceof HomePieceOfFurniture) {
      HomePieceOfFurniture piece = (HomePieceOfFurniture)selectedItems.get(0);
      if (HomeSystems.isRun(piece) && piece.isVisible() && piece.isAtLevel(this.home.getSelectedLevel())
          && !HomeSystems.isLayerHidden(this.home, piece, true)) {
        return piece;
      }
    }
    return null;
  }

  private boolean isSelectionMode() {
    return this.controller == null || this.controller.getMode() == PlanController.Mode.SELECTION;
  }

  private float getUnit() {
    return 1 / this.plan.getScale();
  }

  private HomeRunLanes getLanes() {
    return HomeRunLanes.getInstance(this.home, this.home.getSelectedLevel(), this.plan.getScale());
  }

  /**
   * Returns where the plan shows the points of a run: in its lane when it shares a wall with other runs.
   */
  private float [][] getShownPoints(HomePieceOfFurniture run) {
    float [][] points = getLanes().getPoints(run);
    return points != null ? points : HomeSystems.getRunPoints(run);
  }

  /**
   * Returns <code>true</code> if the line drawn for a run is the one under a point: among the runs of
   * a bundle, a click beside the selected one goes to its neighbor.
   */
  private boolean isRunAt(HomePieceOfFurniture run, float x, float y, float margin) {
    HomeRunLanes lanes = getLanes();
    return lanes.getPoints(run) == null ? HomeSystems.isRunAt(run, x, y, margin) : lanes.getRunAt(x, y, margin) == run;
  }

  private double [] getClosestSegment(HomePieceOfFurniture run, float x, float y) {
    double [] segment = getLanes().getClosestSegment(run, x, y);
    return segment != null ? segment : HomeSystems.getClosestRunSegment(run, x, y);
  }

  /**
   * Returns the index of the point of a run whose handle is at a point of the plan, or -1.
   */
  private int getPointAt(float [][] points, float x, float y) {
    int closest = -1;
    double closestDistance = HANDLE_PIXELS * getUnit();
    for (int i = 0; i < points.length; i++) {
      double distance = Math.max(Math.abs(points [i][0] - x), Math.abs(points [i][1] - y));
      if (distance <= closestDistance) {
        closestDistance = distance;
        closest = i;
      }
    }
    return closest;
  }

  /**
   * Returns the indexes of the points that stand at the same place as a point of a run, itself among
   * them: the two ends of the part of a run that goes up in a wall move together.
   */
  private static List<Integer> getPointsAt(float [][] points, int index) {
    List<Integer> indexes = new ArrayList<Integer>();
    int first = index;
    while (first > 0 && isSamePlace(points [first - 1], points [index])) {
      first--;
    }
    for (int i = first; i < points.length && isSamePlace(points [i], points [index]); i++) {
      indexes.add(Integer.valueOf(i));
    }
    return indexes;
  }

  private static boolean isSamePlace(float [] point1, float [] point2) {
    return Math.abs(point1 [0] - point2 [0]) + Math.abs(point1 [1] - point2 [1]) < 0.5f;
  }

  /**
   * Shows the properties of devices of the building systems.
   */
  public interface DeviceListener {
    public void showProperties(List<HomePieceOfFurniture> devices);
  }

  private DeviceListener deviceListener;

  /**
   * Sets what a double click on a device of a building system shows in place of the properties of a
   * piece of furniture, or <code>null</code> to leave it to the plan.
   */
  public void setDeviceListener(DeviceListener deviceListener) {
    this.deviceListener = deviceListener;
  }

  /**
   * Returns the selected devices if they are all devices and one of them is at a point of the plan,
   * otherwise an empty list.
   */
  private List<HomePieceOfFurniture> getSelectedDevicesAt(float x, float y) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    boolean atPoint = false;
    float margin = 3 * getUnit();
    for (Selectable item : this.home.getSelectedItems()) {
      if (!(item instanceof HomePieceOfFurniture) || !HomeSystems.isDevice((HomePieceOfFurniture)item)
          || HomeSystems.isRun((HomePieceOfFurniture)item)) {
        return new ArrayList<HomePieceOfFurniture>();
      }
      HomePieceOfFurniture device = (HomePieceOfFurniture)item;
      devices.add(device);
      // A device may be drawn larger than it is
      atPoint |= device.isAtLevel(this.home.getSelectedLevel())
          && (device.containsPoint(x, y, margin)
              || Math.hypot(device.getX() - x, device.getY() - y) <= PlanSystemsPainter.MIN_SYMBOL_SIZE / 2 * getUnit());
    }
    return atPoint ? devices : new ArrayList<HomePieceOfFurniture>();
  }

  // ---- The pointer ----

  public void pointerPressed(float x, float y) {
    pointerPressed(x, y, 1, false);
  }

  public boolean pointerPressed(float x, float y, int clickCount, boolean shiftDown) {
    this.draggedPoint = -1;
    this.pulledSegment = -1;
    this.dragSnap = null;
    this.moved = false;
    final HomePieceOfFurniture run = getSelectedRun();
    if (run == null && clickCount >= 2 && !shiftDown && isSelectionMode() && this.deviceListener != null) {
      // A double click on a selected device of a building system shows its own properties
      final List<HomePieceOfFurniture> devices = getSelectedDevicesAt(x, y);
      if (!devices.isEmpty()) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
              deviceListener.showProperties(devices);
            }
          });
        return true;
      }
    }
    if (run == null || shiftDown || !isSelectionMode()) {
      this.selectedPoint = -1;
      return false;
    }
    int point = getPointAt(getShownPoints(run), x, y);
    boolean onLine = isRunAt(run, x, y, LINE_PIXELS * getUnit());
    if (point < 0 && !onLine) {
      this.selectedPoint = -1;
      return false;
    }
    if (clickCount >= 2) {
      // Once the click is over
      SwingUtilities.invokeLater(new Runnable() {
          public void run() {
            showProperties(run);
          }
        });
      return true;
    }
    this.pressPoint = new float [] {x, y};
    if (point >= 0) {
      this.draggedPoint = point;
      this.selectedPoint = point;
      this.selectedPointRun = run;
    } else {
      this.pulledSegment = (int)getClosestSegment(run, x, y) [0];
      this.selectedPoint = -1;
    }
    return true;
  }

  public void pointerMoved(float x, float y) {
    pointerMoved(x, y, false, false);
  }

  public boolean pointerMoved(float x, float y, boolean pressed, boolean shiftDown) {
    HomePieceOfFurniture run = getSelectedRun();
    if (run == null) {
      this.hoverPoint = -1;
      return false;
    }
    float [][] points = HomeSystems.getRunPoints(run);
    if (!pressed) {
      this.hoverPoint = isSelectionMode() ? getPointAt(getShownPoints(run), x, y) : -1;
      return this.hoverPoint >= 0 || isSelectionMode() && isRunAt(run, x, y, LINE_PIXELS * getUnit());
    } else if (this.draggedPoint < 0 && this.pulledSegment < 0 || this.pressPoint == null) {
      return false;
    }
    if (!this.moved && Math.hypot(x - this.pressPoint [0], y - this.pressPoint [1]) < 3 * getUnit()) {
      // Not a drag yet
      return true;
    }
    this.moved = true;
    // The points before and after the one that moves
    float [] before;
    float [] after;
    if (this.draggedPoint >= 0) {
      List<Integer> group = getPointsAt(points, this.draggedPoint);
      before = group.get(0).intValue() > 0 ? points [group.get(0).intValue() - 1] : null;
      after = group.get(group.size() - 1).intValue() + 1 < points.length ? points [group.get(group.size() - 1).intValue() + 1] : null;
    } else {
      before = points [this.pulledSegment];
      after = points [this.pulledSegment + 1];
    }
    HomeSystems.Run description = HomeSystems.getRun(this.home, run);
    // On a device for an end, in the wall under the pointer for the other points
    PlanRunTool.Snap snap = PlanRunTool.snap(this.home, this.home.getSelectedLevel(), x, y, null, true, this.plan.getScale(),
        description.system, null);
    if (snap.device != null && !isEnd(points, this.draggedPoint)) {
      // Only an end is attached to a device
      snap = PlanRunTool.snap(this.home, this.home.getSelectedLevel(), x, y, null, true, this.plan.getScale(),
          description.system, snap.device);
    }
    if (snap.device == null && !shiftDown) {
      // Brought in line with its neighbors when it comes close, to keep the turns at right angles
      double reach = ALIGN_PIXELS * getUnit();
      for (float [] neighbor : new float [][] {before, after}) {
        if (neighbor != null) {
          if (Math.abs(snap.x - neighbor [0]) <= reach) {
            snap.x = neighbor [0];
          }
          if (Math.abs(snap.y - neighbor [1]) <= reach) {
            snap.y = neighbor [1];
          }
        }
      }
    }
    this.dragSnap = snap;
    return true;
  }

  /** How close in pixels a point dragged comes to the line of a neighbor before it is brought on it. */
  private static final float ALIGN_PIXELS = 8;

  private static boolean isEnd(float [][] points, int index) {
    if (index < 0) {
      return false;
    }
    List<Integer> group = getPointsAt(points, index);
    return group.get(0).intValue() == 0 || group.get(group.size() - 1).intValue() == points.length - 1;
  }

  public void pointerReleased(float x, float y) {
    HomePieceOfFurniture run = getSelectedRun();
    int point = this.draggedPoint;
    int segment = this.pulledSegment;
    PlanRunTool.Snap snap = this.dragSnap;
    this.draggedPoint = -1;
    this.pulledSegment = -1;
    this.dragSnap = null;
    if (run != null && !this.moved && point >= 0) {
      // A click on the handle of an end that stands on its device selects the device, as without handles
      HomePieceOfFurniture device = HomeSystems.getDeviceAt(this.home, this.home.getSelectedLevel(), x, y, 0);
      if (device != null) {
        this.selectedPoint = -1;
        this.home.setSelectedItems(java.util.Arrays.asList(new Selectable [] {device}));
      }
    }
    if (run == null || !this.moved || snap == null) {
      return;
    }
    this.moved = false;
    float [][] points = HomeSystems.getRunPoints(run);
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "modify_run");
    command.put("id", getId(run));
    if (point >= 0) {
      List<Integer> group = getPointsAt(points, point);
      boolean start = group.get(0).intValue() == 0;
      boolean end = group.get(group.size() - 1).intValue() == points.length - 1;
      HomeSystems.Run description = HomeSystems.getRun(this.home, run);
      List<Object> moves = new ArrayList<Object>();
      for (Integer index : group) {
        Map<String, Object> move = new LinkedHashMap<String, Object>();
        move.put("index", Integer.valueOf(index.intValue() + 1));
        move.put("x", Double.valueOf(snap.x));
        move.put("y", Double.valueOf(snap.y));
        moves.add(move);
      }
      command.put("move_point", moves);
      // An end brought on a device is attached to it, and taken away from its device it leaves it
      if (start && !end) {
        if (snap.device != null) {
          command.put("from", getId(snap.device));
        } else if (description.from != null) {
          command.put("from", Boolean.FALSE);
        }
      } else if (end && !start) {
        if (snap.device != null) {
          command.put("to", getId(snap.device));
        } else if (description.to != null) {
          command.put("to", Boolean.FALSE);
        }
      }
      this.selectedPoint = point;
      this.selectedPointRun = run;
    } else if (segment >= 0) {
      Map<String, Object> insert = new LinkedHashMap<String, Object>();
      insert.put("after", Integer.valueOf(segment + 1));
      insert.put("x", Double.valueOf(snap.x));
      insert.put("y", Double.valueOf(snap.y));
      command.put("insert_point", insert);
      this.selectedPoint = segment + 1;
      this.selectedPointRun = run;
    } else {
      return;
    }
    run(command);
  }

  public boolean pointerSecondaryPressed(float x, float y) {
    // The contextual menu of the plan stays
    return false;
  }

  public boolean keyPressed(int keyCode) {
    if ((keyCode == KeyEvent.VK_DELETE || keyCode == KeyEvent.VK_BACK_SPACE) && this.selectedPoint >= 0) {
      HomePieceOfFurniture run = getSelectedRun();
      if (run != null && run == this.selectedPointRun) {
        removePoint(run, this.selectedPoint);
        return true;
      }
    } else if (keyCode == KeyEvent.VK_ESCAPE && (this.draggedPoint >= 0 || this.pulledSegment >= 0)) {
      this.draggedPoint = -1;
      this.pulledSegment = -1;
      this.dragSnap = null;
      this.moved = false;
      return true;
    } else if (keyCode == KeyEvent.VK_ESCAPE && this.selectedPoint >= 0) {
      this.selectedPoint = -1;
      return true;
    }
    return false;
  }

  /**
   * Returns the index of the point whose handle was clicked last, the one Delete removes, or -1.
   */
  public int getSelectedPoint() {
    return getSelectedRun() != null && getSelectedRun() == this.selectedPointRun ? this.selectedPoint : -1;
  }

  // ---- Commands ----

  private String getId(Object item) {
    HomeItemIds.ensureIds(this.home);
    return HomeItemIds.getId(item);
  }

  private String run(Map<String, Object> command) {
    String answer = this.runner.run(command);
    this.plan.systemsChanged();
    for (String line : answer.split("\n")) {
      if (line.startsWith("Couldn't") || line.startsWith("Ignored")) {
        showMessage(line);
        break;
      }
    }
    return answer;
  }

  /**
   * Tells what couldn't be done. A test may override it.
   */
  protected void showMessage(String message) {
    JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.plan), "<html><body style='width: 380px'>"
        + message.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>", "Run", JOptionPane.INFORMATION_MESSAGE);
  }

  /**
   * Removes a point of a run, with the ones that stand at the same place.
   */
  private void removePoint(HomePieceOfFurniture run, int point) {
    float [][] points = HomeSystems.getRunPoints(run);
    if (point >= points.length) {
      return;
    }
    List<Object> indexes = new ArrayList<Object>();
    for (Integer index : getPointsAt(points, point)) {
      indexes.add(Integer.valueOf(index.intValue() + 1));
    }
    this.selectedPoint = -1;
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "modify_run");
    command.put("id", getId(run));
    command.put("remove_point", indexes);
    run(command);
  }

  /**
   * Cuts a run in two at the point of its line the closest to a point of the plan.
   */
  public void split(HomePieceOfFurniture run, float x, float y) {
    double [] segment = getClosestSegment(run, x, y);
    HomeSystems.Run description = HomeSystems.getRun(this.home, run);
    if (segment == null || description == null) {
      return;
    }
    // The distance from its start along its way, in the plan and up and down
    double [][] points = description.points;
    double at = 0;
    int index = (int)segment [0];
    for (int i = 1; i <= index; i++) {
      at += getDistance(points [i - 1], points [i]);
    }
    double planLength = Math.hypot(points [index + 1][0] - points [index][0], points [index + 1][1] - points [index][1]);
    if (planLength > 0) {
      at += getDistance(points [index], points [index + 1]) * Math.hypot(segment [2] - points [index][0], segment [3] - points [index][1]) / planLength;
    }
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "split_run");
    command.put("id", getId(run));
    command.put("at", Double.valueOf(Math.round(at)));
    run(command);
  }

  private static double getDistance(double [] point1, double [] point2) {
    return Math.sqrt(Math.pow(point1 [0] - point2 [0], 2) + Math.pow(point1 [1] - point2 [1], 2) + Math.pow(point1 [2] - point2 [2], 2));
  }

  /**
   * Shows the properties of a run, and changes it if they are confirmed.
   */
  public void showProperties(HomePieceOfFurniture run) {
    if (RunPropertiesPanel.showDialog(SwingUtilities.getRootPane(this.plan), this.home, run, this.runner)) {
      this.plan.systemsChanged();
    }
  }

  // ---- The menu of the plan ----

  private void installPopupItems(final JPopupMenu popup) {
    popup.addPopupMenuListener(new PopupMenuListener() {
        public void popupMenuWillBecomeVisible(PopupMenuEvent ev) {
          removePopupItems(popup);
          final HomePieceOfFurniture run = getSelectedRun();
          if (run == null || popup.getInvoker() != null && popup.getInvoker() != plan) {
            return;
          }
          Point mouse = plan.getMousePosition();
          popupPoint = mouse != null
              ? new float [] {plan.convertXPixelToModel(mouse.x), plan.convertYPixelToModel(mouse.y)} : null;
          boolean onLine = popupPoint != null && isRunAt(run, popupPoint [0], popupPoint [1], 2 * HANDLE_PIXELS * getUnit());
          final int point = popupPoint != null ? getPointAt(getShownPoints(run), popupPoint [0], popupPoint [1]) : -1;
          popupItems.add(new JMenuItem(new AbstractAction("Run properties...") {
              public void actionPerformed(ActionEvent ev) {
                showProperties(run);
              }
            }));
          JMenuItem splitItem = new JMenuItem(new AbstractAction("Split the run here") {
              public void actionPerformed(ActionEvent ev) {
                split(run, popupPoint [0], popupPoint [1]);
              }
            });
          splitItem.setEnabled(onLine);
          popupItems.add(splitItem);
          JMenuItem removeItem = new JMenuItem(new AbstractAction("Remove this point of the run") {
              public void actionPerformed(ActionEvent ev) {
                removePoint(run, point);
              }
            });
          removeItem.setEnabled(point >= 0 && HomeSystems.getRunPoints(run).length > 2);
          popupItems.add(removeItem);
          for (int i = 0; i < popupItems.size(); i++) {
            popup.insert(popupItems.get(i), i);
          }
          popupSeparator = new JPopupMenu.Separator();
          popup.insert(popupSeparator, popupItems.size());
        }

        public void popupMenuWillBecomeInvisible(PopupMenuEvent ev) {
        }

        public void popupMenuCanceled(PopupMenuEvent ev) {
        }
      });
  }

  private void removePopupItems(JPopupMenu popup) {
    for (JMenuItem item : this.popupItems) {
      popup.remove(item);
    }
    this.popupItems.clear();
    if (this.popupSeparator != null) {
      popup.remove(this.popupSeparator);
      this.popupSeparator = null;
    }
  }

  /**
   * Returns the items the menu of the plan shows about the selected run, for a test.
   */
  List<JMenuItem> getPopupItems() {
    return this.popupItems;
  }

  // ---- What it draws ----

  public void paint(Graphics2D g2D, Level level, float planScale) {
    HomePieceOfFurniture run = getSelectedRun();
    if (run == null || level != this.home.getSelectedLevel()) {
      return;
    }
    float [][] points = HomeSystems.getRunPoints(run);
    if (points == null || points.length < 2) {
      return;
    }
    // The handles where the plan draws the run, in its lane
    float [][] shownPoints = HomeRunLanes.getInstance(this.home, level, planScale).getPoints(run);
    if (shownPoints == null || shownPoints.length != points.length) {
      shownPoints = points;
    }
    float unit = 1 / planScale;
    Color color = PlanComponent.getDefaultSelectionColor(this.plan);
    if (this.dragSnap != null && this.moved) {
      // The run as it would be
      List<float []> preview = new ArrayList<float []>();
      List<float []> stored = new ArrayList<float []>();
      List<Integer> group = this.draggedPoint >= 0 ? getPointsAt(points, this.draggedPoint) : null;
      for (int i = 0; i < points.length; i++) {
        preview.add(group != null && group.contains(Integer.valueOf(i))
            ? new float [] {(float)this.dragSnap.x, (float)this.dragSnap.y} : shownPoints [i]);
        stored.add(group != null && group.contains(Integer.valueOf(i)) ? preview.get(preview.size() - 1) : points [i]);
        if (i == this.pulledSegment) {
          preview.add(new float [] {(float)this.dragSnap.x, (float)this.dragSnap.y});
          stored.add(preview.get(preview.size() - 1));
        }
      }
      Path2D path = new Path2D.Float();
      path.moveTo(preview.get(0) [0], preview.get(0) [1]);
      double length = 0;
      for (int i = 1; i < preview.size(); i++) {
        path.lineTo(preview.get(i) [0], preview.get(i) [1]);
        // The length of the run itself, not of the line drawn in its lane
        length += Math.hypot(stored.get(i) [0] - stored.get(i - 1) [0], stored.get(i) [1] - stored.get(i - 1) [1]);
      }
      g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2D.setColor(color);
      g2D.setStroke(new BasicStroke(1.6f * unit, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float [] {6 * unit, 4 * unit}, 0));
      g2D.draw(path);
      float [][] previewPoints = preview.toArray(new float [preview.size()][]);
      int active = this.draggedPoint >= 0 ? this.draggedPoint : this.pulledSegment + 1;
      PlanSystemsPainter.paintRunHandles(g2D, previewPoints, color, active, planScale);
      PlanSystemsPainter.paintTag(g2D, PlanRunTool.formatLength(length) + " in the plan"
          + (this.dragSnap.device != null ? "   attached to " + this.dragSnap.device.getName()
              : this.dragSnap.wall ? "   in the wall" : ""),
          this.dragSnap.x + 12 * unit, this.dragSnap.y - 10 * unit, color, planScale);
    } else {
      int active = getSelectedPoint() >= 0 ? getSelectedPoint() : this.hoverPoint;
      PlanSystemsPainter.paintRunHandles(g2D, shownPoints, color, active < points.length ? active : -1, planScale);
    }
  }

  /**
   * Returns the plan this editor works in.
   */
  Component getPlan() {
    return this.plan;
  }
}

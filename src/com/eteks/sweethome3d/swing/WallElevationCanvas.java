/*
 * WallElevationCanvas.java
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
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.LengthUnit;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation.Item;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * The drawing of one side of a wall that is edited with the pointer: the elevation that
 * {@link HomeWallElevation} draws - the one MCP clients get as a picture - with, over it, what is
 * selected, what the pointer would do and the distances that go with it. A device is dragged along
 * the wall and up or down, a stud is added, moved and removed as with the stud tool of the plan,
 * blocks are dragged between studs, and Shift measures between two points. Each action is one
 * command of the assistant, so one step of Edit &gt; Undo, and the same change as an MCP client makes.
 * @author Sweet Home 3D contributors
 */
public class WallElevationCanvas extends JComponent {
  /**
   * What the pointer does in the drawing.
   */
  public enum Tool {SELECT, STUD, BLOCK, PLACE}

  /**
   * Gives the command that moves a point of a run to a place in the wall. With one, the points of
   * the selected run show handles that can be dragged.
   */
  public interface RunPointHandler {
    /**
     * Returns the command that moves the point <code>pointIndex</code> of <code>run</code> to
     * <code>offset</code> cm from the start point of <code>wall</code>, <code>height</code> cm above
     * its floor, or <code>null</code> to leave the run as it is.
     */
    public Map<String, Object> createMoveCommand(HomePieceOfFurniture run, int pointIndex, Wall wall, double offset, double height);
  }

  private static final Color  TOOL_COLOR = new Color(0x1F6FD0);
  private static final Color  WARNING_COLOR = new Color(0xB03A2E);
  private static final Color  GUIDE_COLOR = new Color(0xD81B8C);
  private static final Color  INK_COLOR = new Color(0x1B2B3F);
  private static final double SNAP = 0.5;
  private static final float  FONT_SIZE = 12;
  private static final int    SNAP_PIXELS = 6;
  private static final int    DRAG_PIXELS = 3;

  private enum Drag {NONE, DEVICE, STUD, BLOCK, PAN, MEASURE, RUN_POINT}

  private final Home                         home;
  private final UserPreferences              preferences;
  private final SystemsPalette.CommandRunner runner;
  private Runnable                           stateListener;
  private Runnable                           formListener;
  private RunPointHandler                    runPointHandler;

  private Wall    wall;
  private boolean left;
  private boolean showStuds = true;
  private boolean showRuns = true;
  private boolean showDevices = true;
  private boolean showDimensions = true;
  private boolean showGuides = true;
  private boolean snapToStuds;
  private Tool    tool = Tool.SELECT;
  private HomeSystems.DeviceType placeType;
  private float [] placeSize = {7, 11.5f};

  // The drawing
  private HomeWallElevation          elevation;
  private List<Object []>            shapes = new ArrayList<Object []>();
  private List<Item>                 items = Collections.emptyList();
  private List<HomeWallStuds.Member> members = Collections.emptyList();
  private boolean                    dirty = true;
  private int                        drawnWidth;
  private int                        drawnHeight;
  private double                     zoom = 1;
  private double                     panX;
  private double                     panY;

  // What is selected: a device, a run, a door or a window by its piece, a stud by its place, a block by its ends and its height
  private HomePieceOfFurniture selectedPiece;
  private double               selectedStud = Double.NaN;
  private double []            selectedBlock;

  // The pointer
  private Drag      drag = Drag.NONE;
  private boolean   dragStarted;
  private int       pressX;
  private int       pressY;
  private int       pointerX = -1;
  private int       pointerY = -1;
  private double    dragOffset;
  private double    dragHeight;
  private double    grabOffset;
  private double    grabHeight;
  private double    snapLineOffset = Double.NaN;
  private double    snapLineHeight = Double.NaN;
  private double    pressPanX;
  private double    pressPanY;
  private double [] measure;
  private int       runPointIndex = -1;
  private Item      hoverItem;
  private String    message;
  private boolean   warning;
  private String    readout = "";

  /**
   * @param runner runs the commands that change the home, each as one change that can be undone
   */
  public WallElevationCanvas(Home home, UserPreferences preferences, SystemsPalette.CommandRunner runner) {
    this.home = home;
    this.preferences = preferences;
    this.runner = runner;
    setOpaque(true);
    setFocusable(true);
    setPreferredSize(new Dimension(1060, 500));
    MouseAdapter mouseListener = new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent ev) {
          requestFocusInWindow();
          pointerPressed(ev);
        }

        @Override
        public void mouseDragged(MouseEvent ev) {
          pointerDragged(ev);
        }

        @Override
        public void mouseReleased(MouseEvent ev) {
          pointerReleased(ev);
        }

        @Override
        public void mouseMoved(MouseEvent ev) {
          pointerMoved(ev.getX(), ev.getY());
        }

        @Override
        public void mouseExited(MouseEvent ev) {
          if (drag == Drag.NONE) {
            pointerX = -1;
            hoverItem = null;
            readout = "";
            fireStateChanged();
            repaint();
          }
        }

        @Override
        public void mouseWheelMoved(MouseWheelEvent ev) {
          zoom(Math.pow(1.15, -ev.getPreciseWheelRotation()), ev.getX(), ev.getY());
        }
      };
    addMouseListener(mouseListener);
    addMouseMotionListener(mouseListener);
    addMouseWheelListener(mouseListener);
    for (String key : new String [] {"DELETE", "BACK_SPACE"}) {
      getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key), "deleteSelection");
    }
    getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ESCAPE"), "cancel");
    getActionMap().put("deleteSelection", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          deleteSelection();
        }
      });
    getActionMap().put("cancel", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          cancel();
        }
      });
  }

  // ---- What is shown ----

  /**
   * Sets what runs when the tool, the selection or what this drawing tells changed.
   */
  public void setStateListener(Runnable stateListener) {
    this.stateListener = stateListener;
  }

  /**
   * Sets what runs when the properties of the selected device are asked for with a double click.
   */
  public void setFormListener(Runnable formListener) {
    this.formListener = formListener;
  }

  /**
   * Sets what gives the command that moves a point of a run, or <code>null</code> if the points of
   * runs can't be dragged.
   */
  public void setRunPointHandler(RunPointHandler runPointHandler) {
    this.runPointHandler = runPointHandler;
    repaint();
  }

  private void fireStateChanged() {
    if (this.stateListener != null) {
      this.stateListener.run();
    }
  }

  /**
   * Shows a side of a wall, whole.
   */
  public void setWall(Wall wall, boolean left) {
    if (wall != this.wall || left != this.left) {
      this.wall = wall;
      this.left = left;
      this.zoom = 1;
      this.panX = 0;
      this.panY = 0;
      this.selectedPiece = null;
      this.selectedStud = Double.NaN;
      this.selectedBlock = null;
      this.measure = null;
      this.hoverItem = null;
      this.drag = Drag.NONE;
      this.message = null;
      this.readout = "";
      homeChanged();
      fireStateChanged();
    }
  }

  public Wall getWall() {
    return this.wall;
  }

  /**
   * Returns <code>true</code> if the left side of the wall is shown: its start point is then at the right.
   */
  public boolean isLeft() {
    return this.left;
  }

  /**
   * Returns <code>true</code> if the wall shown is a straight wall of the home.
   */
  public boolean isWallDrawn() {
    return this.wall != null && this.home.getWalls().contains(this.wall) && this.wall.getLength() >= 1
        && (this.wall.getArcExtent() == null || this.wall.getArcExtent().floatValue() == 0);
  }

  /**
   * Tells that the home changed: the wall is drawn again.
   */
  public void homeChanged() {
    this.dirty = true;
    repaint();
  }

  public void setShown(boolean studs, boolean runs, boolean devices, boolean dimensions, boolean guides) {
    this.showStuds = studs;
    this.showRuns = runs;
    this.showDevices = devices;
    this.showDimensions = dimensions;
    this.showGuides = guides;
    homeChanged();
  }

  public boolean isStudsShown() {
    return this.showStuds;
  }

  public void setSnapToStuds(boolean snapToStuds) {
    this.snapToStuds = snapToStuds;
  }

  public Tool getTool() {
    return this.tool;
  }

  /**
   * Gives the pointer to a tool.
   */
  public void setTool(Tool tool) {
    if (tool == Tool.PLACE && this.placeType == null) {
      tool = Tool.SELECT;
    }
    this.tool = tool;
    this.drag = Drag.NONE;
    this.message = null;
    this.readout = "";
    this.hoverItem = null;
    if ((tool == Tool.STUD || tool == Tool.BLOCK) && !this.showStuds) {
      // What the tool edits is shown
      this.showStuds = true;
      homeChanged();
    }
    setCursor(Cursor.getPredefinedCursor(tool == Tool.SELECT ? Cursor.DEFAULT_CURSOR : Cursor.CROSSHAIR_CURSOR));
    fireStateChanged();
    repaint();
  }

  /**
   * Gives the pointer to the tool that places a device of a type at the next click.
   */
  public void placeDevice(HomeSystems.DeviceType type) {
    this.placeType = type;
    this.placeSize = new float [] {7, 11.5f};
    if (type != null) {
      HomePieceOfFurniture preview = HomeSystems.createPreviewPiece(type.name);
      if (preview != null) {
        this.placeSize = new float [] {preview.getWidth(), preview.getHeight()};
      }
    }
    setTool(type != null ? Tool.PLACE : Tool.SELECT);
  }

  /**
   * Returns the type of device the next click places, or <code>null</code>.
   */
  public HomeSystems.DeviceType getPlacedType() {
    return this.tool == Tool.PLACE ? this.placeType : null;
  }

  /**
   * Returns what the pointer does with the tool it has, in one line.
   */
  public String getHint() {
    if (!isWallDrawn()) {
      return "Select a straight wall in the plan.";
    }
    switch (this.tool) {
      case STUD :
        return "Stud tool: click the wall to add a stud as built, drag a stud to move it, right-click or Delete removes it. "
            + "Escape goes back to Select.";
      case BLOCK :
        return "Blocking tool: drag from one stud to another at the height of the blocks, or click between two studs. "
            + "Right-click removes a block. Escape goes back to Select.";
      case PLACE :
        return "Click the wall where the " + this.placeType.label.toLowerCase() + " goes: it snaps to the usual heights and "
            + "aligns with the other devices. Escape cancels.";
      default :
        return "Select: drag a device to move it, double-click it for its properties, Delete removes it. "
            + "Drag the background to pan, turn the wheel to zoom, Shift-drag to measure.";
    }
  }

  /**
   * Returns what the last action did, or why it did nothing, or <code>null</code>.
   */
  public String getMessage() {
    return this.message;
  }

  public boolean isWarning() {
    return this.warning;
  }

  /**
   * Returns the distances of what the pointer holds or is over, or an empty string.
   */
  public String getReadout() {
    return this.readout;
  }

  /**
   * Returns the selected device, run, door or window, or <code>null</code>.
   */
  public HomePieceOfFurniture getSelectedPiece() {
    return this.selectedPiece;
  }

  /**
   * Returns the distance from the start point of the wall of the selected stud, or NaN.
   */
  public double getSelectedStud() {
    return this.selectedStud;
  }

  /**
   * Selects a device or a run that this drawing shows, as the plan did.
   */
  public void setSelectedPiece(HomePieceOfFurniture piece) {
    updateDrawing();
    if (piece != null && findItem(piece) == null) {
      piece = null;
    }
    if (piece != this.selectedPiece) {
      this.selectedPiece = piece;
      if (piece != null) {
        this.selectedStud = Double.NaN;
        this.selectedBlock = null;
      }
      fireStateChanged();
      repaint();
    }
  }

  /**
   * Returns the drawing of the wall, laid out as this component shows it: it gives the place in
   * this component of a point of the wall.
   */
  public HomeWallElevation getElevation() {
    updateDrawing();
    return this.elevation;
  }

  // ---- Drawing ----

  private void updateDrawing() {
    int width = Math.max(1, getWidth());
    int height = Math.max(1, getHeight());
    if (!isWallDrawn()) {
      this.elevation = null;
      this.items = Collections.emptyList();
      this.members = Collections.emptyList();
      this.shapes = new ArrayList<Object []>();
      return;
    }
    if (!this.dirty && this.elevation != null && width == this.drawnWidth && height == this.drawnHeight) {
      return;
    }
    HomeItemIds.ensureIds(this.home);
    HomeWallElevation elevation = new HomeWallElevation(this.home, this.wall, this.left);
    elevation.setFontSize(FONT_SIZE);
    HomeWallElevation.Options options = new HomeWallElevation.Options();
    options.studs = this.showStuds;
    options.runs = this.showRuns;
    options.devices = this.showDevices;
    options.otherSide = this.showDevices;
    options.dimensions = this.showDimensions;
    options.guides = this.showGuides;
    options.title = false;
    options.unit = this.preferences.getLengthUnit();
    // The whole wall, then the part that the zoom shows
    elevation.layout(width, height, options);
    elevation.setView(elevation.getScale() / this.zoom,
        width / 2. + (elevation.getOriginX() - width / 2.) * this.zoom + this.panX,
        height / 2. + (elevation.getFloorY() - height / 2.) * this.zoom + this.panY);
    List<Object []> shapes = new ArrayList<Object []>();
    elevation.draw(width, height, options, shapes);
    this.elevation = elevation;
    this.shapes = shapes;
    this.items = elevation.getItems();
    this.members = HomeWallStuds.isFramed(this.home, this.wall)
        ? HomeWallStuds.getMembers(this.home, this.wall, HomeWallStuds.DEFAULT_SPACING)
        : Collections.<HomeWallStuds.Member>emptyList();
    this.drawnWidth = width;
    this.drawnHeight = height;
    this.dirty = false;
    if (this.selectedPiece != null && findItem(this.selectedPiece) == null) {
      this.selectedPiece = null;
    }
  }

  private Item findItem(HomePieceOfFurniture piece) {
    for (Item item : this.items) {
      if (item.getPiece() == piece && item.getKind() != Item.Kind.CROSSING) {
        return item;
      }
    }
    for (Item item : this.items) {
      if (item.getPiece() == piece) {
        return item;
      }
    }
    return null;
  }

  private void viewChanged() {
    this.dirty = true;
    repaint();
  }

  /**
   * Shows the whole wall.
   */
  public void fit() {
    this.zoom = 1;
    this.panX = 0;
    this.panY = 0;
    viewChanged();
  }

  /**
   * Zooms by a factor around a point of this component.
   */
  public void zoom(double factor, int x, int y) {
    double newZoom = Math.max(1, Math.min(40, this.zoom * factor));
    double centerX = getWidth() / 2.;
    double centerY = getHeight() / 2.;
    this.panX = x - centerX - (x - this.panX - centerX) * newZoom / this.zoom;
    this.panY = y - centerY - (y - this.panY - centerY) * newZoom / this.zoom;
    this.zoom = newZoom;
    if (newZoom == 1) {
      this.panX = 0;
      this.panY = 0;
    }
    viewChanged();
  }

  /**
   * Zooms by a factor around the middle of this component.
   */
  public void zoom(double factor) {
    zoom(factor, getWidth() / 2, getHeight() / 2);
  }

  public double getZoom() {
    return this.zoom;
  }

  private String format(double length) {
    LengthUnit unit = this.preferences.getLengthUnit();
    return unit.getFormatWithUnit().format(Float.valueOf((float)(Math.abs(length) < 0.05 ? 0 : length)));
  }

  private float x(double offset) {
    return this.elevation.getXAt(offset);
  }

  private float y(double height) {
    return this.elevation.getYAt(height);
  }

  /**
   * Returns the rectangle of an item in this component, large enough to be pointed at.
   */
  private Rectangle2D getBounds(Item item) {
    double x1 = Math.min(x(item.getStart()), x(item.getEnd()));
    double x2 = Math.max(x(item.getStart()), x(item.getEnd()));
    double y1 = Math.min(y(item.getBottom()), y(item.getTop()));
    double y2 = Math.max(y(item.getBottom()), y(item.getTop()));
    double minimum = item.getKind() == Item.Kind.DEVICE ? 8 : 0;
    if (x2 - x1 < minimum) {
      x1 = (x1 + x2 - minimum) / 2;
      x2 = x1 + minimum;
    }
    if (y2 - y1 < minimum) {
      y1 = (y1 + y2 - minimum) / 2;
      y2 = y1 + minimum;
    }
    return new Rectangle2D.Double(x1, y1, x2 - x1, y2 - y1);
  }

  /**
   * Returns the item under a point of this component, or <code>null</code>: a device first, then,
   * with the tools of the framing, a block or a stud; otherwise a run, a block, a stud, a door or a window.
   */
  private Item getItemAt(int x, int y) {
    Item.Kind [] kinds = this.tool == Tool.STUD ? new Item.Kind [] {Item.Kind.STUD}
        : this.tool == Tool.BLOCK ? new Item.Kind [] {Item.Kind.BLOCK}
        : new Item.Kind [] {Item.Kind.DEVICE, Item.Kind.CROSSING, Item.Kind.RUN, Item.Kind.BLOCK, Item.Kind.STUD, Item.Kind.OPENING};
    for (Item.Kind kind : kinds) {
      Item closest = null;
      double closestDistance = Double.MAX_VALUE;
      for (Item item : this.items) {
        if (item.getKind() != kind || item.isOtherSide()) {
          continue;
        }
        double distance;
        if (kind == Item.Kind.RUN) {
          distance = Double.MAX_VALUE;
          for (double [] segment : item.getSegments()) {
            distance = Math.min(distance, Line2D.ptSegDist(x(segment [0]), y(segment [1]), x(segment [3]), y(segment [4]), x, y));
          }
          distance = distance <= 5 ? distance : Double.MAX_VALUE;
        } else if (kind == Item.Kind.CROSSING) {
          distance = Math.hypot(x - x(item.getOffset()), y - y(item.getHeight()));
          distance = distance <= 8 ? distance : Double.MAX_VALUE;
        } else {
          Rectangle2D bounds = getBounds(item);
          double margin = kind == Item.Kind.OPENING ? 0 : 3;
          distance = x >= bounds.getMinX() - margin && x <= bounds.getMaxX() + margin
                  && y >= bounds.getMinY() - margin && y <= bounds.getMaxY() + margin
              ? Math.abs(x - bounds.getCenterX()) : Double.MAX_VALUE;
        }
        if (distance < closestDistance) {
          closest = item;
          closestDistance = distance;
        }
      }
      if (closest != null) {
        return closest;
      }
    }
    return null;
  }

  private boolean isInWall(double offset, double height) {
    return offset >= 0 && offset <= this.elevation.getLength() && height >= 0 && height <= this.elevation.getTopAt(offset);
  }

  private static double round(double value) {
    return Math.rint(value / SNAP) * SNAP;
  }

  /**
   * Returns the places of the studs as high as the wall, from its start point.
   */
  private List<Double> getStudPositions() {
    return HomeWallStuds.getStudPositions(this.members);
  }

  // ---- Snapping and distances ----

  /**
   * Returns {offset, height} of the middle of a device moved to a place of the wall: beside the
   * closest stud if asked, under or above an other device, at a usual height, or every half centimeter.
   */
  private double [] snapDevice(double offset, double height, double width, double deviceHeight, String typeName,
                               HomePieceOfFurniture moved) {
    double tolerance = SNAP_PIXELS * this.elevation.getScale();
    double length = this.elevation.getLength();
    this.snapLineOffset = Double.NaN;
    this.snapLineHeight = Double.NaN;
    double snappedOffset = Double.NaN;
    if (this.snapToStuds) {
      // Beside the closest stud, as add_device does with "snap":"studs"
      // A box too wide for the space between two studs has its side against the stud
      double beside = HomeWallStuds.STUD_THICKNESS / 2 + (HomeWallStuds.isFramedBoxType(typeName, width)
          ? width : Math.min(HomeSystems.getPlanSize(typeName) [0], 12)) / 2;
      for (Double stud : getStudPositions()) {
        for (double candidate : new double [] {stud.doubleValue() - beside, stud.doubleValue() + beside}) {
          if (candidate >= 0 && candidate <= length
              && (Double.isNaN(snappedOffset) || Math.abs(candidate - offset) < Math.abs(snappedOffset - offset))) {
            snappedOffset = candidate;
          }
        }
      }
    }
    List<Double> heights = new ArrayList<Double>();
    for (HomeSystems.DeviceType type : HomeSystems.getDeviceTypes()) {
      if (type.name.equals(typeName) && !Float.isNaN(type.height)) {
        heights.add(Double.valueOf(type.height));
      }
    }
    for (double usual : HomeWallElevation.getUsualHeights(this.preferences.getLengthUnit())) {
      heights.add(Double.valueOf(usual));
    }
    for (Item item : this.items) {
      if (item.getKind() == Item.Kind.DEVICE && !item.isOtherSide() && item.getPiece() != moved) {
        heights.add(Double.valueOf(item.getHeight()));
        if (Double.isNaN(snappedOffset) && Math.abs(item.getOffset() - offset) < tolerance
            && (Double.isNaN(this.snapLineOffset) || Math.abs(item.getOffset() - offset) < Math.abs(this.snapLineOffset - offset))) {
          this.snapLineOffset = item.getOffset();
        }
      }
    }
    if (Double.isNaN(snappedOffset)) {
      snappedOffset = !Double.isNaN(this.snapLineOffset) ? this.snapLineOffset : round(offset);
    }
    snappedOffset = Math.max(Math.min(width / 2, length / 2), Math.min(length - Math.min(width / 2, length / 2), snappedOffset));
    double snappedHeight = Double.NaN;
    for (Double usual : heights) {
      if (Math.abs(usual.doubleValue() - height) < tolerance
          && (Double.isNaN(snappedHeight) || Math.abs(usual.doubleValue() - height) < Math.abs(snappedHeight - height))) {
        snappedHeight = usual.doubleValue();
      }
    }
    if (Double.isNaN(snappedHeight)) {
      snappedHeight = round(height);
    } else {
      this.snapLineHeight = snappedHeight;
    }
    double top = this.elevation.getTopAt(snappedOffset);
    snappedHeight = Math.max(Math.min(deviceHeight / 2, top / 2), Math.min(top - Math.min(deviceHeight / 2, top / 2), snappedHeight));
    return new double [] {snappedOffset, snappedHeight};
  }

  /**
   * Returns {distance to the middle of the closest stud, its place} from a place along the wall, or <code>null</code>.
   */
  private double [] getClosestStud(double offset) {
    double [] closest = null;
    for (Double stud : getStudPositions()) {
      if (closest == null || Math.abs(stud.doubleValue() - offset) < closest [0]) {
        closest = new double [] {Math.abs(stud.doubleValue() - offset), stud.doubleValue()};
      }
    }
    return closest;
  }

  /**
   * Returns the door or the window closest to a place along the wall, or <code>null</code>.
   */
  private Item getClosestOpening(double offset) {
    Item closest = null;
    double closestDistance = Double.MAX_VALUE;
    for (Item item : this.items) {
      if (item.getKind() == Item.Kind.OPENING) {
        double distance = getDistance(item, offset);
        if (distance < closestDistance) {
          closest = item;
          closestDistance = distance;
        }
      }
    }
    return closest;
  }

  private static double getDistance(Item opening, double offset) {
    return offset < opening.getStart() ? opening.getStart() - offset : offset > opening.getEnd() ? offset - opening.getEnd() : 0;
  }

  /**
   * Returns the sentence that gives where the middle of a device is in the wall.
   */
  private String describePlace(String label, double offset, double height) {
    double fromLeft = this.elevation.getAbscissa(offset);
    StringBuilder text = new StringBuilder(label + ": " + format(fromLeft) + " from the left end, "
        + format(this.elevation.getLength() - fromLeft) + " from the right end, " + format(height) + " above the floor");
    double [] stud = getClosestStud(offset);
    if (stud != null) {
      text.append("; closest stud at ").append(format(stud [0]));
    }
    Item opening = getClosestOpening(offset);
    if (opening != null) {
      double distance = getDistance(opening, offset);
      text.append(distance == 0 ? "; in the opening of \"" : "; " + format(distance) + " from \"")
          .append(opening.getPiece().getName()).append('"');
    }
    return text.append('.').toString();
  }

  // ---- Pointer ----

  private void pointerMoved(int x, int y) {
    updateDrawing();
    this.pointerX = x;
    this.pointerY = y;
    if (this.elevation == null) {
      return;
    }
    Item item = getItemAt(x, y);
    this.hoverItem = item;
    double offset = this.elevation.getOffsetAt(x);
    double height = this.elevation.getHeightAt(y);
    String readout = "";
    int cursor = this.tool == Tool.SELECT ? Cursor.DEFAULT_CURSOR : Cursor.CROSSHAIR_CURSOR;
    if (this.tool == Tool.PLACE) {
      if (isInWall(offset, height)) {
        double [] place = snapDevice(offset, height, this.placeSize [0], this.placeSize [1], this.placeType.name, null);
        this.dragOffset = place [0];
        this.dragHeight = place [1];
        readout = describePlace(this.placeType.label, place [0], place [1]);
      }
    } else if (this.tool == Tool.STUD) {
      if (item != null) {
        cursor = item.getMember().isEditable() ? Cursor.E_RESIZE_CURSOR : Cursor.DEFAULT_CURSOR;
        readout = describeStud(item.getMember().getPosition());
      } else if (isInWall(offset, height)) {
        readout = describeStud(snapStud(offset));
      }
    } else if (this.tool == Tool.BLOCK) {
      double [] bay = item == null && isInWall(offset, height) ? getBay(offset) : null;
      if (bay != null) {
        double first = this.elevation.getAbscissa(bay [2]);
        double second = this.elevation.getAbscissa(bay [3]);
        readout = "Block " + format(round(height)) + " above the floor, between the studs at " + format(Math.min(first, second))
            + " and " + format(Math.max(first, second)) + " from the left end.";
      }
    } else if (item != null) {
      if (item.getKind() == Item.Kind.DEVICE) {
        cursor = Cursor.MOVE_CURSOR;
        readout = describePlace(getLabel(item.getPiece()), item.getOffset(), item.getHeight());
      } else if (item.getKind() == Item.Kind.STUD) {
        readout = describeStud(item.getMember().getPosition());
      } else if (item.getKind() == Item.Kind.OPENING) {
        readout = "\"" + item.getPiece().getName() + "\": " + format(item.getEnd() - item.getStart()) + " wide, from "
            + format(item.getBottom()) + " to " + format(item.getTop()) + " above the floor.";
      } else if (item.getKind() == Item.Kind.RUN || item.getKind() == Item.Kind.CROSSING) {
        cursor = Cursor.HAND_CURSOR;
        readout = "\"" + item.getPiece().getName() + "\"" + (HomeSystems.getRunSystem(item.getPiece()) != null
            ? " (" + HomeSystems.getRunSystem(item.getPiece()) + ")" : "")
            + (item.getKind() == Item.Kind.CROSSING ? " goes through the wall here." : " runs in the wall.");
      } else if (item.getKind() == Item.Kind.BLOCK) {
        readout = "Block " + format(item.getHeight()) + " above the floor.";
      }
    }
    if (this.tool == Tool.SELECT && getRunPointAt(x, y) >= 0) {
      cursor = Cursor.MOVE_CURSOR;
    }
    setCursor(Cursor.getPredefinedCursor(cursor));
    if (!readout.equals(this.readout)) {
      this.readout = readout;
      fireStateChanged();
    }
    repaint();
  }

  private static String getLabel(HomePieceOfFurniture device) {
    String label = HomeSystems.getTypeLabel(HomeSystems.getTypeName(device));
    return label != null ? label : device.getName();
  }

  private double snapStud(double offset) {
    double length = this.elevation.getLength();
    return Math.max(HomeWallStuds.STUD_THICKNESS / 2, Math.min(length - HomeWallStuds.STUD_THICKNESS / 2, round(offset)));
  }

  private String describeStud(double position) {
    double fromLeft = this.elevation.getAbscissa(position);
    HomeWallStuds.Member stud = HomeWallStuds.getStudAt(this.members, position, SNAP);
    return (stud == null ? "New stud" : stud.isAsBuilt() ? "Stud as built" : "Assumed stud") + ": " + format(fromLeft)
        + " from the left end, " + format(this.elevation.getLength() - fromLeft) + " from the right end.";
  }

  /**
   * Returns the space between two studs around a place of the wall as {start, end, place of the
   * stud before, place of the stud after}, or <code>null</code> if a stud is there.
   */
  private double [] getBay(double offset) {
    double before = Double.NaN;
    double after = Double.NaN;
    double half = HomeWallStuds.STUD_THICKNESS / 2;
    for (HomeWallStuds.Member member : this.members) {
      if (member.isFullStud()) {
        double position = member.getPosition();
        if (Math.abs(position - offset) <= half) {
          return null;
        } else if (position < offset && (Double.isNaN(before) || position > before)) {
          before = position;
        } else if (position > offset && (Double.isNaN(after) || position < after)) {
          after = position;
        }
      }
    }
    return Double.isNaN(before) || Double.isNaN(after) || after - before < HomeWallStuds.STUD_THICKNESS + 1 ? null
        : new double [] {before + half, after - half, before, after};
  }

  /**
   * Returns the blocks that a drag from a place to an other one adds, one in each space between
   * two studs: each one is {start, end, height}.
   */
  private List<double []> getDraggedBlocks(double from, double to, double height) {
    List<double []> blocks = new ArrayList<double []>();
    List<Double> studs = getStudPositions();
    double half = HomeWallStuds.STUD_THICKNESS / 2;
    double first = Math.min(from, to);
    double last = Math.max(from, to);
    for (int i = 0; i + 1 < studs.size(); i++) {
      double start = studs.get(i).doubleValue() + half;
      double end = studs.get(i + 1).doubleValue() - half;
      if (end - start > 1 && end > first && start < last) {
        blocks.add(new double [] {start, end, height});
      }
    }
    return blocks;
  }

  private int getRunPointAt(int x, int y) {
    Item run = this.runPointHandler != null && this.selectedPiece != null ? findItem(this.selectedPiece) : null;
    if (run != null && run.getKind() == Item.Kind.RUN) {
      for (double [] segment : run.getSegments()) {
        for (int i = 0; i < 6; i += 3) {
          // An end cut at the top of the wall isn't a point of the run
          if (segment [i + 2] >= 0 && Math.hypot(x - x(segment [i]), y - y(segment [i + 1])) <= 6) {
            return (int)segment [i + 2];
          }
        }
      }
    }
    return -1;
  }

  private void pointerPressed(MouseEvent ev) {
    updateDrawing();
    if (this.elevation == null) {
      return;
    }
    int x = ev.getX();
    int y = ev.getY();
    this.pressX = x;
    this.pressY = y;
    this.pointerX = x;
    this.pointerY = y;
    this.dragStarted = false;
    this.drag = Drag.NONE;
    this.message = null;
    this.warning = false;
    this.snapLineOffset = Double.NaN;
    this.snapLineHeight = Double.NaN;
    double offset = this.elevation.getOffsetAt(x);
    double height = this.elevation.getHeightAt(y);
    Item item = getItemAt(x, y);
    if (SwingUtilities.isMiddleMouseButton(ev)) {
      startPan();
    } else if (SwingUtilities.isRightMouseButton(ev)) {
      // As in the plan: the secondary button removes the stud or the block under the pointer
      if (item != null && this.tool == Tool.STUD) {
        removeStud(item.getMember());
      } else if (item != null && this.tool == Tool.BLOCK) {
        removeBlock(item.getMember());
      }
    } else if ((ev.getModifiersEx() & InputEvent.SHIFT_DOWN_MASK) != 0) {
      this.drag = Drag.MEASURE;
      this.measure = new double [] {round(offset), round(height), round(offset), round(height)};
    } else if (this.tool == Tool.PLACE) {
      this.measure = null;
      if (isInWall(offset, height)) {
        double [] place = snapDevice(offset, height, this.placeSize [0], this.placeSize [1], this.placeType.name, null);
        addDevice(place [0], place [1]);
      }
    } else if (this.tool == Tool.STUD) {
      this.measure = null;
      this.selectedPiece = null;
      this.selectedBlock = null;
      if (item != null) {
        // Selects the stud, and holds it if it can move
        this.selectedStud = item.getMember().getPosition();
        if (item.getMember().isEditable()) {
          this.drag = Drag.STUD;
          this.dragOffset = this.selectedStud;
        } else {
          this.message = getFixedStudMessage(item.getMember());
        }
      } else if (isInWall(offset, height)) {
        double position = snapStud(offset);
        if (changeStuds(null, Double.valueOf(position))) {
          this.selectedStud = position;
        }
      } else {
        this.selectedStud = Double.NaN;
      }
    } else if (this.tool == Tool.BLOCK) {
      this.measure = null;
      this.selectedPiece = null;
      this.selectedStud = Double.NaN;
      if (item != null) {
        this.selectedBlock = new double [] {item.getStart(), item.getEnd(), item.getHeight()};
      } else if (isInWall(offset, height)) {
        this.selectedBlock = null;
        this.drag = Drag.BLOCK;
        this.grabOffset = offset;
        this.dragOffset = offset;
        this.dragHeight = round(height);
      } else {
        this.selectedBlock = null;
      }
    } else {
      this.measure = null;
      int runPoint = getRunPointAt(x, y);
      if (runPoint >= 0) {
        // The point of the selected run that a later command moves
        this.drag = Drag.RUN_POINT;
        this.runPointIndex = runPoint;
        this.dragOffset = round(offset);
        this.dragHeight = round(height);
      } else if (item == null) {
        this.selectedPiece = null;
        this.selectedStud = Double.NaN;
        this.selectedBlock = null;
        startPan();
      } else if (item.getKind() == Item.Kind.STUD) {
        this.selectedPiece = null;
        this.selectedBlock = null;
        this.selectedStud = item.getMember().getPosition();
      } else if (item.getKind() == Item.Kind.BLOCK) {
        this.selectedPiece = null;
        this.selectedStud = Double.NaN;
        this.selectedBlock = new double [] {item.getStart(), item.getEnd(), item.getHeight()};
      } else {
        this.selectedStud = Double.NaN;
        this.selectedBlock = null;
        selectInHome(item.getPiece());
        if (item.getKind() == Item.Kind.DEVICE) {
          if (ev.getClickCount() == 2) {
            if (this.formListener != null) {
              this.formListener.run();
            }
          } else if (!item.getPiece().isMovable()) {
            this.message = "The devices are locked: Plan > Building systems > Lock the devices and the runs unlocks them.";
          } else {
            this.drag = Drag.DEVICE;
            this.grabOffset = offset - item.getOffset();
            this.grabHeight = height - item.getHeight();
            this.dragOffset = item.getOffset();
            this.dragHeight = item.getHeight();
          }
        }
      }
    }
    fireStateChanged();
    repaint();
  }

  private void startPan() {
    this.drag = Drag.PAN;
    this.pressPanX = this.panX;
    this.pressPanY = this.panY;
  }

  /**
   * Selects a piece of this drawing in the home, so the plan and the 3D view show it too.
   */
  private void selectInHome(HomePieceOfFurniture piece) {
    this.selectedPiece = piece;
    if (this.home.getFurniture().contains(piece)) {
      List<Selectable> selection = this.home.getSelectedItems();
      if (selection.size() != 1 || selection.get(0) != piece) {
        this.home.setSelectedItems(Arrays.asList(new Selectable [] {piece}));
      }
    }
  }

  private void pointerDragged(MouseEvent ev) {
    if (this.elevation == null || this.drag == Drag.NONE) {
      return;
    }
    int x = ev.getX();
    int y = ev.getY();
    this.pointerX = x;
    this.pointerY = y;
    if (!this.dragStarted && Math.abs(x - this.pressX) < DRAG_PIXELS && Math.abs(y - this.pressY) < DRAG_PIXELS) {
      return;
    }
    this.dragStarted = true;
    if (this.drag == Drag.PAN) {
      this.panX = this.pressPanX + x - this.pressX;
      this.panY = this.pressPanY + y - this.pressY;
      viewChanged();
      return;
    }
    double offset = this.elevation.getOffsetAt(x);
    double height = this.elevation.getHeightAt(y);
    String readout = this.readout;
    if (this.drag == Drag.DEVICE && this.selectedPiece != null) {
      double [] place = snapDevice(offset - this.grabOffset, height - this.grabHeight, this.selectedPiece.getWidth(),
          this.selectedPiece.getHeight(), HomeSystems.getTypeName(this.selectedPiece), this.selectedPiece);
      this.dragOffset = place [0];
      this.dragHeight = place [1];
      readout = describePlace(getLabel(this.selectedPiece), place [0], place [1]);
    } else if (this.drag == Drag.STUD) {
      this.dragOffset = snapStud(offset);
      readout = describeStud(this.dragOffset);
    } else if (this.drag == Drag.BLOCK) {
      this.dragOffset = offset;
      int count = getDraggedBlocks(this.grabOffset, this.dragOffset, this.dragHeight).size();
      readout = count + (count == 1 ? " block " : " blocks ") + format(this.dragHeight) + " above the floor.";
    } else if (this.drag == Drag.MEASURE) {
      this.measure [2] = round(offset);
      this.measure [3] = round(height);
      readout = describeMeasure();
    } else if (this.drag == Drag.RUN_POINT) {
      this.dragOffset = round(offset);
      this.dragHeight = round(height);
      readout = "Point of the run: " + format(this.elevation.getAbscissa(this.dragOffset)) + " from the left end, "
          + format(this.dragHeight) + " above the floor.";
    }
    if (!readout.equals(this.readout)) {
      this.readout = readout;
      fireStateChanged();
    }
    repaint();
  }

  private String describeMeasure() {
    double dx = Math.abs(this.measure [2] - this.measure [0]);
    double dy = Math.abs(this.measure [3] - this.measure [1]);
    return "Measure: " + format(dx) + " along the wall, " + format(dy) + " in height, " + format(Math.hypot(dx, dy)) + " between the two points.";
  }

  private void pointerReleased(MouseEvent ev) {
    Drag drag = this.drag;
    this.drag = Drag.NONE;
    if (this.elevation == null || drag == Drag.NONE) {
      return;
    }
    boolean moved = this.dragStarted;
    this.dragStarted = false;
    if (drag == Drag.DEVICE && moved && this.selectedPiece != null) {
      moveDevice(this.selectedPiece, this.dragOffset, this.dragHeight);
    } else if (drag == Drag.STUD && moved && !Double.isNaN(this.selectedStud)) {
      if (Math.abs(this.dragOffset - this.selectedStud) >= SNAP / 2
          && changeStuds(Double.valueOf(this.selectedStud), Double.valueOf(this.dragOffset))) {
        this.selectedStud = this.dragOffset;
      }
    } else if (drag == Drag.BLOCK) {
      addBlocks(getDraggedBlocks(this.grabOffset, moved ? this.dragOffset : this.grabOffset, this.dragHeight));
    } else if (drag == Drag.MEASURE && !moved) {
      this.measure = null;
    } else if (drag == Drag.RUN_POINT && moved && this.runPointHandler != null && this.selectedPiece != null) {
      Map<String, Object> command = this.runPointHandler.createMoveCommand(this.selectedPiece, this.runPointIndex, this.wall,
          this.dragOffset, this.dragHeight);
      if (command != null) {
        setAnswer(this.runner.run(command), null);
      }
    }
    this.snapLineOffset = Double.NaN;
    this.snapLineHeight = Double.NaN;
    homeChanged();
    pointerMoved(ev.getX(), ev.getY());
    fireStateChanged();
  }

  /**
   * Leaves what the pointer holds, then the tool.
   */
  public void cancel() {
    if (this.drag != Drag.NONE) {
      this.drag = Drag.NONE;
      this.dragStarted = false;
      this.snapLineOffset = Double.NaN;
      this.snapLineHeight = Double.NaN;
    } else if (this.measure != null) {
      this.measure = null;
    } else if (this.tool != Tool.SELECT) {
      setTool(Tool.SELECT);
    }
    fireStateChanged();
    repaint();
  }

  // ---- Commands ----

  private static Map<String, Object> command(String action, Object... fields) {
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", action);
    for (int i = 0; i + 1 < fields.length; i += 2) {
      if (fields [i + 1] != null) {
        command.put((String)fields [i], fields [i + 1]);
      }
    }
    return command;
  }

  /**
   * Keeps what a command answered when it changed nothing, or what it did.
   */
  public void setAnswer(String answer, String done) {
    this.message = done;
    this.warning = false;
    if (done == null && answer != null) {
      for (String line : answer.split("\n")) {
        if (line.startsWith("Note: ") || line.startsWith("Couldn't") || line.startsWith("Ignored")) {
          this.message = line.startsWith("Note: ") ? line.substring(6) : line;
          this.warning = true;
          break;
        }
      }
    }
    homeChanged();
    fireStateChanged();
  }

  private String getSide() {
    return this.left ? "left" : "right";
  }

  /**
   * Moves a device to a place of this side of the wall, with the command modify_device.
   */
  private void moveDevice(HomePieceOfFurniture device, double offset, double height) {
    HomeItemIds.ensureIds(this.home);
    String before = Arrays.toString(HomeWallElevation.getHost(device)) + device.getElevation();
    String answer = this.runner.run(command("modify_device", "id", HomeItemIds.getId(device), "wall", HomeItemIds.getId(this.wall),
        "side", getSide(), "offset", Double.valueOf(offset), "height", Double.valueOf(height)));
    boolean changed = !before.equals(Arrays.toString(HomeWallElevation.getHost(device)) + device.getElevation());
    setAnswer(answer, changed ? "Moved the " + getLabel(device).toLowerCase() + " to " + format(this.elevation.getAbscissa(offset))
        + " from the left end, " + format(height) + " above the floor." : null);
  }

  /**
   * Adds a device of the type chosen on this side of the wall, with the command add_device.
   */
  private void addDevice(double offset, double height) {
    HomeItemIds.ensureIds(this.home);
    List<HomePieceOfFurniture> before = new ArrayList<HomePieceOfFurniture>(this.home.getFurniture());
    String answer = this.runner.run(command("add_device", "type", this.placeType.name, "wall", HomeItemIds.getId(this.wall),
        "side", getSide(), "offset", Double.valueOf(offset), "height", Double.valueOf(height)));
    HomePieceOfFurniture added = null;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (!before.contains(piece) && HomeSystems.isDevice(piece)) {
        added = piece;
      }
    }
    String label = this.placeType.label.toLowerCase();
    this.tool = Tool.SELECT;
    setCursor(Cursor.getDefaultCursor());
    setAnswer(answer, added != null ? "Placed the " + label + " " + format(this.elevation.getAbscissa(offset))
        + " from the left end, " + format(height) + " above the floor." : null);
    if (added != null) {
      updateDrawing();
      selectInHome(added);
    }
  }

  /**
   * Removes what is selected: a device with the command delete, a stud or a block with set_wall_studs.
   */
  public void deleteSelection() {
    updateDrawing();
    if (this.elevation == null || this.drag != Drag.NONE) {
      return;
    }
    this.message = null;
    this.warning = false;
    if (this.selectedPiece != null) {
      Item item = findItem(this.selectedPiece);
      if (item != null && item.getKind() == Item.Kind.DEVICE && this.home.getFurniture().contains(this.selectedPiece)) {
        HomeItemIds.ensureIds(this.home);
        HomePieceOfFurniture device = this.selectedPiece;
        String answer = this.runner.run(command("delete", "ids", Arrays.asList(HomeItemIds.getId(device))));
        boolean deleted = !this.home.getFurniture().contains(device);
        if (deleted) {
          this.selectedPiece = null;
        }
        setAnswer(answer, deleted ? "Removed the " + getLabel(device).toLowerCase() + "." : null);
      } else {
        this.message = "Runs, doors and windows are removed in the plan.";
      }
    } else if (!Double.isNaN(this.selectedStud)) {
      HomeWallStuds.Member stud = HomeWallStuds.getStudAt(this.members, this.selectedStud, SNAP);
      if (stud == null) {
        this.selectedStud = Double.NaN;
      } else {
        removeStud(stud);
      }
    } else if (this.selectedBlock != null) {
      for (Item item : this.items) {
        if (item.getKind() == Item.Kind.BLOCK && Math.abs(item.getStart() - this.selectedBlock [0]) < 0.6
            && Math.abs(item.getEnd() - this.selectedBlock [1]) < 0.6 && Math.abs(item.getHeight() - this.selectedBlock [2]) < 0.6) {
          removeBlock(item.getMember());
          break;
        }
      }
    }
    fireStateChanged();
    repaint();
  }

  private static String getFixedStudMessage(HomeWallStuds.Member stud) {
    return stud.getKind() == HomeWallStuds.Kind.KING_STUD
        ? "A king stud follows its door or window: it can't be moved or removed."
        : "The stud at the end of a wall is always there: it can't be moved or removed.";
  }

  private void removeStud(HomeWallStuds.Member stud) {
    if (!stud.isEditable()) {
      this.message = getFixedStudMessage(stud);
      this.warning = false;
    } else if (changeStuds(Double.valueOf(stud.getPosition()), null)) {
      if (Math.abs(this.selectedStud - stud.getPosition()) < SNAP) {
        this.selectedStud = Double.NaN;
      }
    }
  }

  /**
   * Runs the command that removes a stud of the wall and adds one, at distances from its start
   * point: the command of the stud tool of the plan.
   * @return <code>true</code> if the wall changed
   */
  private boolean changeStuds(Double removed, Double added) {
    String before = this.wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    String answer = this.runner.run(WallStudsTool.createCommand(this.home, this.wall, removed, added));
    String after = this.wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    boolean changed = before == null ? after != null : !before.equals(after);
    setAnswer(answer, !changed ? null
        : removed != null && added != null
            ? "Moved the stud to " + format(this.elevation.getAbscissa(added.doubleValue())) + " from the left end."
        : added != null ? "Added a stud as built " + format(this.elevation.getAbscissa(added.doubleValue())) + " from the left end."
        : "Removed the stud at " + format(this.elevation.getAbscissa(removed.doubleValue())) + " from the left end.");
    updateDrawing();
    return changed;
  }

  /**
   * Returns the command that stores the blocks of the wall, given from its start point.
   */
  private Map<String, Object> createBlockingCommand(List<double []> blocks) {
    HomeItemIds.ensureIds(this.home);
    HomeWallStuds.Layout layout = HomeWallStuds.getLayout(this.wall, HomeWallStuds.DEFAULT_SPACING);
    double length = this.wall.getLength();
    List<Object> blocking = new ArrayList<Object>();
    for (double [] block : blocks) {
      // In the layout, from the end that its studs are measured from
      double from = layout.isFromEnd() ? length - block [1] : block [0];
      double to = layout.isFromEnd() ? length - block [0] : block [1];
      Map<String, Object> map = new LinkedHashMap<String, Object>();
      map.put("from", Double.valueOf(Math.round(from * 100) / 100.));
      map.put("to", Double.valueOf(Math.round(to * 100) / 100.));
      map.put("height", Double.valueOf(block [2]));
      blocking.add(map);
    }
    return command("set_wall_studs", "wall", HomeItemIds.getId(this.wall), "blocking", blocking);
  }

  /**
   * Returns the blocks that the wall has, from its start point.
   */
  private List<double []> getBlocks() {
    HomeWallStuds.Layout layout = HomeWallStuds.getLayout(this.wall, HomeWallStuds.DEFAULT_SPACING);
    double length = this.wall.getLength();
    List<double []> blocks = new ArrayList<double []>();
    for (double [] block : layout.getBlocking()) {
      double from = layout.toStart(block [0], length);
      double to = layout.toStart(block [1], length);
      blocks.add(new double [] {Math.min(from, to), Math.max(from, to), block [2]});
    }
    return blocks;
  }

  private void addBlocks(List<double []> added) {
    if (added.isEmpty()) {
      this.message = "A block goes between two studs: start and end the drag in the wall, away from its studs.";
      this.warning = false;
      return;
    }
    List<double []> blocks = getBlocks();
    blocks.addAll(added);
    String before = this.wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    String answer = this.runner.run(createBlockingCommand(blocks));
    String after = this.wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    boolean changed = before == null ? after != null : !before.equals(after);
    setAnswer(answer, changed ? "Added " + added.size() + (added.size() == 1 ? " block " : " blocks ") + format(added.get(0) [2])
        + " above the floor." : null);
    if (changed) {
      this.selectedBlock = added.get(added.size() - 1);
    }
  }

  private void removeBlock(HomeWallStuds.Member member) {
    List<double []> blocks = getBlocks();
    double middle = (member.getBottom() + member.getTop()) / 2;
    for (int i = 0; i < blocks.size(); i++) {
      double [] block = blocks.get(i);
      if (Math.abs(block [0] - member.getStart()) < 0.6 && Math.abs(block [1] - member.getEnd()) < 0.6
          && Math.abs(block [2] - middle) < HomeWallStuds.STUD_THICKNESS) {
        blocks.remove(i);
        String before = this.wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
        String answer = this.runner.run(createBlockingCommand(blocks));
        boolean changed = !String.valueOf(before).equals(String.valueOf(this.wall.getProperty(HomeWallStuds.STUDS_PROPERTY)));
        setAnswer(answer, changed ? "Removed the block." : null);
        if (changed) {
          this.selectedBlock = null;
        }
        return;
      }
    }
  }

  // ---- Painting ----

  @Override
  protected void paintComponent(Graphics g) {
    Graphics2D g2D = (Graphics2D)g.create();
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2D.setColor(Color.WHITE);
    g2D.fillRect(0, 0, getWidth(), getHeight());
    g2D.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, (int)FONT_SIZE));
    updateDrawing();
    if (this.elevation == null) {
      String text = this.wall != null && this.home.getWalls().contains(this.wall)
          ? "The elevation of a round wall can't be drawn."
          : "Select a wall in the plan to see what is on it and in it.";
      g2D.setColor(new Color(0x707070));
      g2D.drawString(text, (getWidth() - g2D.getFontMetrics().stringWidth(text)) / 2, getHeight() / 2);
      g2D.dispose();
      return;
    }
    HomePane.paintShapes(g2D, this.shapes);
    if (this.showDimensions) {
      // Not over the rulers, when they are drawn over a wall larger than this component
      int left = this.elevation.getOriginX() - 1.1f * FONT_SIZE < 4.3f * FONT_SIZE ? Math.round(4.8f * FONT_SIZE) : 0;
      int bottom = this.elevation.getFloorY() + 1.1f * FONT_SIZE > getHeight() - 3.9f * FONT_SIZE
          ? Math.round(getHeight() - 4.4f * FONT_SIZE) : getHeight();
      g2D.clipRect(left, 0, getWidth() - left, bottom);
    }
    paintSelection(g2D);
    paintTool(g2D);
    paintMeasure(g2D);
    g2D.dispose();
  }

  private static Color alpha(Color color, int alpha) {
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
  }

  private static BasicStroke dashes(float width) {
    return new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float [] {4, 3}, 0);
  }

  /**
   * Paints a frame around an item: wide and light, then thin.
   */
  private void paintFrame(Graphics2D g2D, Rectangle2D bounds, Color color, boolean strong) {
    RoundRectangle2D frame = new RoundRectangle2D.Double(bounds.getX() - 3, bounds.getY() - 3, bounds.getWidth() + 6,
        bounds.getHeight() + 6, 5, 5);
    if (strong) {
      g2D.setColor(alpha(color, 60));
      g2D.setStroke(new BasicStroke(5));
      g2D.draw(frame);
    }
    g2D.setColor(color);
    g2D.setStroke(new BasicStroke(strong ? 1.8f : 1.2f));
    g2D.draw(frame);
  }

  private void paintRun(Graphics2D g2D, Item run, Color color, float width) {
    g2D.setColor(color);
    g2D.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    for (double [] segment : run.getSegments()) {
      g2D.draw(new Line2D.Double(x(segment [0]), y(segment [1]), x(segment [3]), y(segment [4])));
    }
    if (run.getKind() == Item.Kind.CROSSING) {
      g2D.draw(new Ellipse2D.Double(x(run.getOffset()) - 8, y(run.getHeight()) - 8, 16, 16));
    }
  }

  private Rectangle2D getStudBounds(double position) {
    double half = HomeWallStuds.STUD_THICKNESS / 2;
    double x1 = Math.min(x(position - half), x(position + half));
    double x2 = Math.max(x(position - half), x(position + half));
    double top = this.elevation.getTopAt(position) - 2 * HomeWallStuds.STUD_THICKNESS;
    return new Rectangle2D.Double(Math.min(x1, (x1 + x2) / 2 - 1.5), y(top), Math.max(x2 - x1, 3),
        y(HomeWallStuds.STUD_THICKNESS) - y(top));
  }

  private void paintSelection(Graphics2D g2D) {
    boolean dragging = this.dragStarted && this.drag != Drag.NONE;
    // What the pointer is over
    if (this.hoverItem != null && !dragging && this.tool != Tool.PLACE && this.items.contains(this.hoverItem)) {
      Item item = this.hoverItem;
      if (item.getKind() == Item.Kind.RUN || item.getKind() == Item.Kind.CROSSING) {
        paintRun(g2D, item, alpha(TOOL_COLOR, 90), 7);
      } else if (item.getKind() != Item.Kind.OPENING) {
        paintFrame(g2D, item.getKind() == Item.Kind.STUD ? getStudBounds(item.getMember().getPosition()) : getBounds(item),
            item.getKind() == Item.Kind.STUD && !item.getMember().isEditable() ? new Color(0x707070) : TOOL_COLOR, false);
      }
    }
    if (this.selectedPiece != null) {
      Item item = findItem(this.selectedPiece);
      if (item != null && item.getKind() == Item.Kind.DEVICE) {
        Rectangle2D bounds = getBounds(item);
        if (dragging && this.drag == Drag.DEVICE) {
          // Where it was, then where it goes
          g2D.setColor(new Color(255, 255, 255, 170));
          g2D.fill(new Rectangle2D.Double(bounds.getX() - 2, bounds.getY() - 2, bounds.getWidth() + 4, bounds.getHeight() + 4));
          g2D.setColor(alpha(TOOL_COLOR, 150));
          g2D.setStroke(dashes(1.2f));
          g2D.draw(bounds);
          paintDevice(g2D, this.dragOffset, this.dragHeight, bounds.getWidth(), bounds.getHeight());
        } else {
          paintFrame(g2D, bounds, TOOL_COLOR, true);
          if (this.tool == Tool.SELECT) {
            paintDistances(g2D, bounds, item.getOffset(), item.getHeight());
          }
        }
      } else if (item != null && item.getKind() == Item.Kind.OPENING) {
        paintFrame(g2D, getBounds(item), TOOL_COLOR, true);
      } else if (item != null) {
        for (Item part : this.items) {
          if (part.getPiece() == this.selectedPiece) {
            paintRun(g2D, part, alpha(TOOL_COLOR, 120), 8);
          }
        }
        if (this.runPointHandler != null) {
          // The points that can be dragged
          for (double [] segment : item.getSegments()) {
            for (int i = 0; i < 6; i += 3) {
              if (segment [i + 2] < 0) {
                continue;
              }
              Rectangle2D handle = new Rectangle2D.Double(x(segment [i]) - 4, y(segment [i + 1]) - 4, 8, 8);
              g2D.setColor(Color.WHITE);
              g2D.fill(handle);
              g2D.setColor(TOOL_COLOR);
              g2D.setStroke(new BasicStroke(1.5f));
              g2D.draw(handle);
            }
          }
          if (dragging && this.drag == Drag.RUN_POINT) {
            g2D.setColor(alpha(TOOL_COLOR, 200));
            g2D.fill(new Ellipse2D.Double(x(this.dragOffset) - 5, y(this.dragHeight) - 5, 10, 10));
          }
        }
      }
    }
    if (!Double.isNaN(this.selectedStud)) {
      Rectangle2D bounds = getStudBounds(this.selectedStud);
      if (dragging && this.drag == Drag.STUD && Math.abs(this.dragOffset - this.selectedStud) >= SNAP / 2) {
        g2D.setColor(alpha(TOOL_COLOR, 150));
        g2D.setStroke(dashes(1.2f));
        g2D.draw(bounds);
        paintStud(g2D, this.dragOffset);
      } else {
        g2D.setColor(alpha(TOOL_COLOR, 70));
        g2D.fill(bounds);
        paintFrame(g2D, bounds, TOOL_COLOR, true);
        paintStudDistances(g2D, this.selectedStud);
      }
    }
    if (this.selectedBlock != null) {
      double half = HomeWallStuds.STUD_THICKNESS / 2;
      double x1 = Math.min(x(this.selectedBlock [0]), x(this.selectedBlock [1]));
      double x2 = Math.max(x(this.selectedBlock [0]), x(this.selectedBlock [1]));
      paintFrame(g2D, new Rectangle2D.Double(x1, y(this.selectedBlock [2] + half), x2 - x1,
          y(this.selectedBlock [2] - half) - y(this.selectedBlock [2] + half)), TOOL_COLOR, true);
    }
  }

  /**
   * Paints the stud that a click adds or that a drag moves, with its distances to the ends of the wall.
   */
  private void paintStud(Graphics2D g2D, double position) {
    Rectangle2D bounds = getStudBounds(position);
    g2D.setColor(new Color(0xD9, 0xB2, 0x7C, 190));
    g2D.fill(bounds);
    g2D.setColor(TOOL_COLOR);
    g2D.setStroke(new BasicStroke(1.6f));
    g2D.draw(bounds);
    paintStudDistances(g2D, position);
  }

  private void paintStudDistances(Graphics2D g2D, double position) {
    float lineY = Math.max(14, y(Math.max(this.elevation.getTopAt(0), this.elevation.getTopAt(this.elevation.getLength()))) - 14);
    float studX = x(position);
    float leftX = (float)this.elevation.getOriginX();
    float rightX = (float)(leftX + this.elevation.getLength() / this.elevation.getScale());
    double fromLeft = this.elevation.getAbscissa(position);
    g2D.setColor(TOOL_COLOR);
    g2D.setStroke(dashes(1));
    g2D.draw(new Line2D.Float(studX, lineY, studX, y(this.elevation.getTopAt(position))));
    paintDimension(g2D, leftX, lineY, studX, lineY, format(fromLeft));
    paintDimension(g2D, studX, lineY, rightX, lineY, format(this.elevation.getLength() - fromLeft));
  }

  /**
   * Paints a device where the pointer would put it, with the lines it's aligned on and its distances.
   */
  private void paintDevice(Graphics2D g2D, double offset, double height, double width, double deviceHeight) {
    Rectangle2D bounds = new Rectangle2D.Double(x(offset) - width / 2, y(height) - deviceHeight / 2, width, deviceHeight);
    float leftX = (float)this.elevation.getOriginX();
    float rightX = (float)(leftX + this.elevation.getLength() / this.elevation.getScale());
    g2D.setColor(GUIDE_COLOR);
    g2D.setStroke(dashes(1));
    if (!Double.isNaN(this.snapLineHeight)) {
      g2D.draw(new Line2D.Float(leftX, y(this.snapLineHeight), rightX, y(this.snapLineHeight)));
    }
    if (!Double.isNaN(this.snapLineOffset)) {
      g2D.draw(new Line2D.Float(x(this.snapLineOffset), y(0), x(this.snapLineOffset), y(this.elevation.getTopAt(this.snapLineOffset))));
    }
    Item opening = getClosestOpening(offset);
    boolean inOpening = opening != null && getDistance(opening, offset) == 0
        && height > opening.getBottom() && height < opening.getTop();
    Color color = inOpening ? WARNING_COLOR : TOOL_COLOR;
    g2D.setColor(alpha(color, 50));
    g2D.setStroke(new BasicStroke(6));
    g2D.draw(bounds);
    g2D.setColor(new Color(255, 255, 255, 235));
    g2D.fill(bounds);
    g2D.setColor(alpha(color, 60));
    g2D.fill(bounds);
    g2D.setColor(color);
    g2D.setStroke(new BasicStroke(2));
    g2D.draw(bounds);
    paintDistances(g2D, bounds, offset, height);
  }

  /**
   * Paints the distances from the middle of a device to the two ends of the wall and to the floor,
   * and what is the closest to it.
   */
  private void paintDistances(Graphics2D g2D, Rectangle2D bounds, double offset, double height) {
    float centerX = x(offset);
    float centerY = y(height);
    float leftX = (float)this.elevation.getOriginX();
    float rightX = (float)(leftX + this.elevation.getLength() / this.elevation.getScale());
    float floorY = y(0);
    double fromLeft = this.elevation.getAbscissa(offset);
    // Under the device, or above it when it's close to the floor
    float lineY = (float)bounds.getMaxY() + 18;
    if (lineY > floorY - 8) {
      lineY = (float)bounds.getMinY() - 18;
    }
    float lineX = (float)bounds.getMinX() - 20;
    if (lineX < leftX + 30) {
      lineX = (float)bounds.getMaxX() + 20;
    }
    g2D.setColor(alpha(TOOL_COLOR, 160));
    g2D.setStroke(dashes(1));
    g2D.draw(new Line2D.Float(centerX, lineY > centerY ? (float)bounds.getMaxY() : (float)bounds.getMinY(), centerX, lineY));
    g2D.draw(new Line2D.Float(lineX < centerX ? (float)bounds.getMinX() : (float)bounds.getMaxX(), centerY, lineX, centerY));
    paintDimension(g2D, leftX, lineY, centerX, lineY, format(fromLeft));
    paintDimension(g2D, centerX, lineY, rightX, lineY, format(this.elevation.getLength() - fromLeft));
    paintDimension(g2D, lineX, floorY, lineX, centerY, format(height));
    // The closest stud and the closest opening
    List<String> lines = new ArrayList<String>();
    double [] stud = getClosestStud(offset);
    if (stud != null) {
      lines.add("stud " + format(stud [0]));
    }
    Item opening = getClosestOpening(offset);
    if (opening != null) {
      double distance = getDistance(opening, offset);
      String name = opening.getPiece().getName() != null ? opening.getPiece().getName() : "opening";
      lines.add(distance == 0 ? "in " + name : name + " " + format(distance));
    }
    if (!lines.isEmpty()) {
      float tagX = lineX < centerX ? (float)bounds.getMaxX() + 10 : (float)bounds.getMinX() - 10;
      paintTag(g2D, lines, tagX, (float)bounds.getMinY() - 6, lineX >= centerX);
    }
  }

  /**
   * Paints a line between two points with a mark at each end and a length at its middle.
   */
  private void paintDimension(Graphics2D g2D, float x1, float y1, float x2, float y2, String text) {
    boolean horizontal = Math.abs(y2 - y1) < Math.abs(x2 - x1);
    g2D.setColor(alpha(TOOL_COLOR, 190));
    g2D.setStroke(new BasicStroke(1));
    g2D.draw(new Line2D.Float(x1, y1, x2, y2));
    g2D.setColor(TOOL_COLOR);
    for (float [] end : new float [][] {{x1, y1}, {x2, y2}}) {
      g2D.draw(horizontal ? new Line2D.Float(end [0], end [1] - 4, end [0], end [1] + 4)
          : new Line2D.Float(end [0] - 4, end [1], end [0] + 4, end [1]));
    }
    Font font = g2D.getFont();
    g2D.setFont(font.deriveFont(Font.BOLD, 11.5f));
    FontMetrics metrics = g2D.getFontMetrics();
    int width = metrics.stringWidth(text);
    // In the part of the line that shows
    float middleX = horizontal ? (Math.max(Math.min(x1, x2), 4) + Math.min(Math.max(x1, x2), getWidth() - 4)) / 2 : x1;
    float middleY = horizontal ? y1 : (Math.max(Math.min(y1, y2), 4) + Math.min(Math.max(y1, y2), getHeight() - 4)) / 2;
    float textX = Math.max(3, Math.min(getWidth() - width - 3, middleX - width / 2f));
    float textY = middleY + metrics.getAscent() / 2f - 1;
    g2D.setColor(new Color(255, 255, 255, 235));
    g2D.fill(new RoundRectangle2D.Float(textX - 4, textY - metrics.getAscent() - 1, width + 8, metrics.getAscent() + 5, 7, 7));
    g2D.setColor(TOOL_COLOR);
    g2D.drawString(text, textX, textY);
    g2D.setFont(font);
  }

  /**
   * Paints lines of text in a box, at the right of a point or at its left.
   */
  private void paintTag(Graphics2D g2D, List<String> lines, float x, float y, boolean atLeft) {
    Font font = g2D.getFont();
    g2D.setFont(font.deriveFont(11f));
    FontMetrics metrics = g2D.getFontMetrics();
    int width = 0;
    for (String line : lines) {
      width = Math.max(width, metrics.stringWidth(line));
    }
    int height = lines.size() * metrics.getHeight();
    float boxX = atLeft ? x - width - 12 : x;
    boxX = Math.max(3, Math.min(getWidth() - width - 15, boxX));
    float boxY = Math.max(3, Math.min(getHeight() - height - 9, y - height - 6));
    RoundRectangle2D box = new RoundRectangle2D.Float(boxX, boxY, width + 12, height + 6, 8, 8);
    g2D.setColor(new Color(255, 255, 255, 240));
    g2D.fill(box);
    g2D.setColor(alpha(TOOL_COLOR, 150));
    g2D.setStroke(new BasicStroke(1));
    g2D.draw(box);
    g2D.setColor(INK_COLOR);
    for (int i = 0; i < lines.size(); i++) {
      g2D.drawString(lines.get(i), boxX + 6, boxY + 3 + metrics.getAscent() + i * metrics.getHeight());
    }
    g2D.setFont(font);
  }

  /**
   * Paints what the tool would do where the pointer is.
   */
  private void paintTool(Graphics2D g2D) {
    if (this.pointerX < 0 || this.drag == Drag.PAN || this.drag == Drag.MEASURE) {
      return;
    }
    double offset = this.elevation.getOffsetAt(this.pointerX);
    double height = this.elevation.getHeightAt(this.pointerY);
    if (this.tool == Tool.PLACE && isInWall(offset, height)) {
      double scale = this.elevation.getScale();
      paintDevice(g2D, this.dragOffset, this.dragHeight, Math.max(8, this.placeSize [0] / scale), Math.max(8, this.placeSize [1] / scale));
    } else if (this.tool == Tool.STUD && this.drag == Drag.NONE && this.hoverItem == null && isInWall(offset, height)) {
      paintStud(g2D, snapStud(offset));
    } else if (this.tool == Tool.BLOCK && this.hoverItem == null) {
      double half = HomeWallStuds.STUD_THICKNESS / 2;
      List<double []> blocks = new ArrayList<double []>();
      if (this.drag == Drag.BLOCK) {
        blocks = getDraggedBlocks(this.grabOffset, this.dragStarted ? this.dragOffset : this.grabOffset, this.dragHeight);
      } else if (isInWall(offset, height)) {
        double [] bay = getBay(offset);
        if (bay != null) {
          blocks.add(new double [] {bay [0], bay [1], round(height)});
        }
      }
      for (double [] block : blocks) {
        double x1 = Math.min(x(block [0]), x(block [1]));
        double x2 = Math.max(x(block [0]), x(block [1]));
        // The space between the two studs, then the block
        g2D.setColor(alpha(TOOL_COLOR, 22));
        g2D.fill(new Rectangle2D.Double(x1, y(this.elevation.getTopAt(block [0])), x2 - x1, y(0) - y(this.elevation.getTopAt(block [0]))));
        Rectangle2D shape = new Rectangle2D.Double(x1, y(block [2] + half), x2 - x1, Math.max(3, y(block [2] - half) - y(block [2] + half)));
        g2D.setColor(new Color(0xC2, 0x90, 0x5A, 200));
        g2D.fill(shape);
        g2D.setColor(TOOL_COLOR);
        g2D.setStroke(new BasicStroke(1.6f));
        g2D.draw(shape);
      }
      if (!blocks.isEmpty()) {
        float lineX = (float)Math.min(x(blocks.get(0) [0]), x(blocks.get(0) [1])) - 14;
        paintDimension(g2D, lineX, y(0), lineX, y(blocks.get(0) [2]), format(blocks.get(0) [2]));
      }
    }
  }

  private void paintMeasure(Graphics2D g2D) {
    if (this.measure == null) {
      return;
    }
    float x1 = x(this.measure [0]);
    float y1 = y(this.measure [1]);
    float x2 = x(this.measure [2]);
    float y2 = y(this.measure [3]);
    double dx = Math.abs(this.measure [2] - this.measure [0]);
    double dy = Math.abs(this.measure [3] - this.measure [1]);
    g2D.setColor(GUIDE_COLOR);
    g2D.setStroke(new BasicStroke(1.6f));
    g2D.draw(new Line2D.Float(x1, y1, x2, y2));
    for (float [] end : new float [][] {{x1, y1}, {x2, y2}}) {
      g2D.setColor(Color.WHITE);
      g2D.fill(new Ellipse2D.Float(end [0] - 3.5f, end [1] - 3.5f, 7, 7));
      g2D.setColor(GUIDE_COLOR);
      g2D.draw(new Ellipse2D.Float(end [0] - 3.5f, end [1] - 3.5f, 7, 7));
    }
    if (dx > 0 && dy > 0) {
      // Along the wall, then up
      paintDimension(g2D, x1, y1, x2, y1, format(dx));
      paintDimension(g2D, x2, y1, x2, y2, format(dy));
    }
    if (dx > 0 || dy > 0) {
      List<String> lines = new ArrayList<String>();
      lines.add(dx > 0 && dy > 0 ? format(Math.hypot(dx, dy)) + " between the points" : format(Math.hypot(dx, dy)));
      paintTag(g2D, lines, (x1 + x2) / 2 + 10, (y1 + y2) / 2 - (dx > 0 && dy > 0 ? 8 : 12), false);
    }
  }
}

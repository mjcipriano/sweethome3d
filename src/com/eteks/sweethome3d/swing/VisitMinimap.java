/*
 * VisitMinimap.java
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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.swing.JComponent;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * A small map of the level where the virtual visitor stands, shown in a corner of the 3D view: its
 * walls, its rooms, its doors and its stairs, with the visitor and the field they see. The map
 * stays centered on the visitor, the top of the plan up. A click on it moves the visitor there, a
 * drag turns them toward the pointer, and the wheel zooms.
 * <p>It is drawn in a window of its own above the 3D view, which may be drawn by the graphics
 * card: nothing is added to the 3D scene, and the map costs no 3D rendering.
 * @author Sweet Home 3D contributors
 */
public class VisitMinimap {
  /** The corners of the 3D view where the map may be shown. */
  public static final List<String> CORNERS = Arrays.asList("top_right", "top_left");
  /** The sizes of the map. */
  public static final List<String> SIZES = Arrays.asList("small", "medium", "large");
  /** The share of the height of the 3D view that each size takes. */
  private static final float [] SIZE_SHARES = {0.15f, 0.22f, 0.30f};

  private static final String ON_PREFERENCE = "visitMinimap";
  private static final String CORNER_PREFERENCE = "visitMinimapCorner";
  private static final String SIZE_PREFERENCE = "visitMinimapSize";
  private static final String ROTATED_PREFERENCE = "visitMinimapRotated";
  private static final String FURNITURE_PREFERENCE = "visitMinimapFurniture";
  private static final String OPACITY_PREFERENCE = "visitMinimapOpacity";
  private static final String INFORMATION_PREFERENCE = "visitInformation";
  /** The opacities of the map that its menu item goes through. */
  private static final float [] OPACITIES = {0.88f, 1f, 0.6f};

  private final Home       home;
  private final JComponent view3D;
  private boolean          on;
  private String           corner = CORNERS.get(0);
  private String           size = SIZES.get(1);
  /** The width of the plan that the map shows, in centimeters. */
  private float            span = 1400;
  private boolean          rotated;
  private boolean          furnitureShown;
  private float            opacity = OPACITIES [0];
  private boolean          informationShown;
  private JWindow          window;
  private JWindow          informationWindow;
  private Timer            timer;
  private int              ticksOutOfWindow;

  /**
   * Creates the map of the visit of <code>home</code> shown over <code>view3D</code>, as the user left it.
   */
  public VisitMinimap(Home home, JComponent view3D) {
    this.home = home;
    this.view3D = view3D;
    try {
      java.util.prefs.Preferences preferences = java.util.prefs.Preferences.userNodeForPackage(VisitMinimap.class);
      this.on = preferences.getBoolean(ON_PREFERENCE, false);
      String corner = preferences.get(CORNER_PREFERENCE, this.corner);
      if (CORNERS.contains(corner)) {
        this.corner = corner;
      }
      String size = preferences.get(SIZE_PREFERENCE, this.size);
      if (SIZES.contains(size)) {
        this.size = size;
      }
      this.rotated = preferences.getBoolean(ROTATED_PREFERENCE, false);
      this.furnitureShown = preferences.getBoolean(FURNITURE_PREFERENCE, false);
      this.opacity = Math.max(0.3f, Math.min(1, preferences.getFloat(OPACITY_PREFERENCE, this.opacity)));
      this.informationShown = preferences.getBoolean(INFORMATION_PREFERENCE, false);
    } catch (RuntimeException ex) {
      // Preferences that can't be read: the map is off
    }
    if (this.on || this.informationShown) {
      start();
    }
  }

  private void save() {
    try {
      java.util.prefs.Preferences preferences = java.util.prefs.Preferences.userNodeForPackage(VisitMinimap.class);
      preferences.putBoolean(ON_PREFERENCE, this.on);
      preferences.put(CORNER_PREFERENCE, this.corner);
      preferences.put(SIZE_PREFERENCE, this.size);
      preferences.putBoolean(ROTATED_PREFERENCE, this.rotated);
      preferences.putBoolean(FURNITURE_PREFERENCE, this.furnitureShown);
      preferences.putFloat(OPACITY_PREFERENCE, this.opacity);
      preferences.putBoolean(INFORMATION_PREFERENCE, this.informationShown);
    } catch (RuntimeException ex) {
      // Kept for this session only
    }
  }

  public boolean isOn() {
    return this.on;
  }

  /**
   * Shows or hides the map. It shows during a virtual visit, while the 3D view does.
   */
  public void setOn(boolean on) {
    if (on != this.on) {
      this.on = on;
      save();
      if (on || this.informationShown) {
        start();
        update();
      } else {
        stop();
      }
    }
  }

  public boolean isRotated() {
    return this.rotated;
  }

  /**
   * Chooses whether the map turns with the visitor, what they look at up, or keeps the top of the plan up.
   */
  public void setRotated(boolean rotated) {
    if (rotated != this.rotated) {
      this.rotated = rotated;
      save();
      update();
    }
  }

  public boolean isFurnitureShown() {
    return this.furnitureShown;
  }

  /**
   * Chooses whether the furniture of the level shows on the map, in light gray.
   */
  public void setFurnitureShown(boolean furnitureShown) {
    if (furnitureShown != this.furnitureShown) {
      this.furnitureShown = furnitureShown;
      save();
      update();
    }
  }

  public float getOpacity() {
    return this.opacity;
  }

  /**
   * Sets the opacity of the map, from 0.3 to 1.
   */
  public void setOpacity(float opacity) {
    opacity = Math.max(0.3f, Math.min(1, opacity));
    if (opacity != this.opacity) {
      this.opacity = opacity;
      save();
      if (this.window != null) {
        try {
          this.window.setOpacity(opacity);
        } catch (RuntimeException ex) {
          // No translucent windows on this screen
        }
      }
    }
  }

  /**
   * Gives the map its next opacity: 88 %, 100 %, then 60 %.
   */
  public void cycleOpacity() {
    int index = 0;
    for (int i = 0; i < OPACITIES.length; i++) {
      if (Math.abs(OPACITIES [i] - this.opacity) < 0.02f) {
        index = (i + 1) % OPACITIES.length;
      }
    }
    setOpacity(OPACITIES [index]);
  }

  public boolean isInformationShown() {
    return this.informationShown;
  }

  /**
   * Shows or hides the line at the bottom of the 3D view that tells the level and the room of the visitor,
   * and the height of their eyes.
   */
  public void setInformationShown(boolean informationShown) {
    if (informationShown != this.informationShown) {
      this.informationShown = informationShown;
      save();
      if (informationShown || this.on) {
        start();
        update();
      } else {
        stop();
      }
    }
  }

  public String getCorner() {
    return this.corner;
  }

  /**
   * Sets the corner of the 3D view where the map shows: <code>top_right</code> or <code>top_left</code>.
   */
  public void setCorner(String corner) {
    if (CORNERS.contains(corner) && !corner.equals(this.corner)) {
      this.corner = corner;
      save();
      update();
    }
  }

  /**
   * Moves the map to the other corner.
   */
  public void cycleCorner() {
    setCorner(CORNERS.get((CORNERS.indexOf(this.corner) + 1) % CORNERS.size()));
  }

  public String getSize() {
    return this.size;
  }

  /**
   * Sets the size of the map: <code>small</code>, <code>medium</code> or <code>large</code>.
   */
  public void setSize(String size) {
    if (SIZES.contains(size) && !size.equals(this.size)) {
      this.size = size;
      save();
      update();
    }
  }

  /**
   * Returns the state of the map, as the tools tell it.
   */
  public String describe() {
    return (this.on ? "on (" + this.corner + ", " + this.size + (this.rotated ? ", turns with the view" : ", top of the plan up")
            + (this.furnitureShown ? ", with furniture" : "") + ", opacity " + Math.round(this.opacity * 100) + " %)"
        : "off") + "; line of information of the visit: " + (this.informationShown ? "on" : "off");
  }

  /**
   * Returns the width of the plan that the map shows, in centimeters.
   */
  public float getSpan() {
    return this.span;
  }

  /**
   * Removes the window of the map and stops following the 3D view.
   */
  public void dispose() {
    stop();
  }

  private void start() {
    if (this.timer == null) {
      // The 3D view moves, changes of window and goes full screen: its place is read again a few times a second
      this.timer = new Timer(150, new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            update();
          }
        });
      this.timer.start();
    }
    update();
  }

  private void stop() {
    if (this.timer != null) {
      this.timer.stop();
      this.timer = null;
    }
    if (this.window != null) {
      this.window.dispose();
      this.window = null;
    }
    if (this.informationWindow != null) {
      this.informationWindow.dispose();
      this.informationWindow = null;
    }
  }

  /**
   * Returns the place of the map on the screen, in a corner of a 3D view.
   * @param viewBounds the bounds of the 3D view on the screen
   */
  static Rectangle getBounds(Rectangle viewBounds, String corner, String size) {
    float share = SIZE_SHARES [Math.max(0, SIZES.indexOf(size))];
    int side = Math.max(90, Math.min(Math.round(viewBounds.height * share), viewBounds.width / 2));
    int margin = 10;
    return new Rectangle("top_left".equals(corner) ? viewBounds.x + margin : viewBounds.x + viewBounds.width - side - margin,
        viewBounds.y + margin, side, side);
  }

  /**
   * Returns the yaw of a camera at a point that looks at another point of the plan: 0 looks down the plan.
   */
  static float getYaw(float x, float y, float targetX, float targetY) {
    return (float)Math.atan2(-(targetX - x), targetY - y);
  }

  /**
   * Returns the point of the plan drawn at a pixel of a map centered on a camera.
   * @param side the width and the height of the map in pixels
   * @param span the width of the plan it shows in centimeters
   */
  static float [] getPlanPoint(Camera camera, int side, float span, int x, int y) {
    return getPlanPoint(camera, side, span, x, y, false);
  }

  /**
   * Returns the point of the plan drawn at a pixel of a map centered on a camera.
   * @param rotated <code>true</code> if what the camera looks at is up the map
   */
  static float [] getPlanPoint(Camera camera, int side, float span, int x, int y, boolean rotated) {
    float scale = span / side;
    double dx = (x - side / 2f) * scale;
    double dy = (y - side / 2f) * scale;
    if (rotated) {
      // Back from the map to the plan
      double angle = -getRotation(camera);
      double rotatedX = dx * Math.cos(angle) - dy * Math.sin(angle);
      dy = dx * Math.sin(angle) + dy * Math.cos(angle);
      dx = rotatedX;
    }
    return new float [] {(float)(camera.getX() + dx), (float)(camera.getY() + dy)};
  }

  /**
   * Returns the angle the plan is turned by on a map where what a camera looks at is up.
   */
  static double getRotation(Camera camera) {
    // The direction of the look in the plan, where y grows down
    double direction = Math.atan2(Math.cos(camera.getYaw()), -Math.sin(camera.getYaw()));
    return -Math.PI / 2 - direction;
  }

  /**
   * Returns the line that tells where a visitor is: the level, the room, and the height of their eyes.
   */
  static String getInformation(Home home, Camera camera) {
    Level level = home.getSelectedLevel();
    Room visitedRoom = null;
    for (Room room : home.getRooms()) {
      if (room.getPointCount() >= 3 && room.isFloorVisible() && (level == null || room.isAtLevel(level))
          && room.containsPoint(camera.getX(), camera.getY(), 0)) {
        visitedRoom = room;
      }
    }
    return (level != null ? level.getName() + " - " : "")
        + (visitedRoom != null && visitedRoom.getName() != null ? visitedRoom.getName() + " - " : "")
        + "eyes " + Math.round(camera.getZ() - (level != null ? level.getElevation() : 0)) + " cm";
  }

  /**
   * Shows the map at its place if a virtual visit is under way in a 3D view that shows, and hides it otherwise.
   */
  private void update() {
    boolean visit = (this.on || this.informationShown) && this.view3D.isShowing() && this.home.getCamera() == this.home.getObserverCamera()
        // Not above the windows of the other programs
        && KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow() != null;
    if (!visit) {
      if (this.window != null && this.window.isVisible()) {
        this.window.setVisible(false);
      }
      if (this.informationWindow != null && this.informationWindow.isVisible()) {
        this.informationWindow.setVisible(false);
      }
      // A 3D view out of any window for a while is the one of a home that was closed
      this.ticksOutOfWindow = SwingUtilities.getWindowAncestor(this.view3D) == null ? this.ticksOutOfWindow + 1 : 0;
      if (this.ticksOutOfWindow > 60 && this.timer != null) {
        this.timer.stop();
        this.timer = null;
        if (this.window != null) {
          this.window.dispose();
          this.window = null;
        }
      }
      return;
    }
    this.ticksOutOfWindow = 0;
    Window owner = SwingUtilities.getWindowAncestor(this.view3D);
    Point location = this.view3D.getLocationOnScreen();
    Rectangle viewBounds = new Rectangle(location.x, location.y, this.view3D.getWidth(), this.view3D.getHeight());
    if (this.window != null && (this.window.getOwner() != owner || !this.on)) {
      // The 3D view changed of window
      this.window.dispose();
      this.window = null;
    }
    if (this.on) {
      if (this.window == null) {
        this.window = new JWindow(owner);
        this.window.setFocusableWindowState(false);
        this.window.setContentPane(new MapComponent());
        try {
          this.window.setOpacity(this.opacity);
        } catch (RuntimeException ex) {
          // No translucent windows on this screen
        }
      }
      Rectangle bounds = getBounds(viewBounds, this.corner, this.size);
      if (!bounds.equals(this.window.getBounds())) {
        this.window.setBounds(bounds);
      }
      if (!this.window.isVisible()) {
        this.window.setVisible(true);
      }
      this.window.getContentPane().repaint();
    }
    if (this.informationWindow != null && (this.informationWindow.getOwner() != owner || !this.informationShown)) {
      this.informationWindow.dispose();
      this.informationWindow = null;
    }
    if (this.informationShown) {
      String information = getInformation(this.home, this.home.getObserverCamera());
      if (this.informationWindow == null) {
        this.informationWindow = new JWindow(owner);
        this.informationWindow.setFocusableWindowState(false);
        javax.swing.JLabel label = new javax.swing.JLabel(information);
        label.setOpaque(true);
        label.setBackground(new Color(0x202020));
        label.setForeground(Color.WHITE);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        label.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 8, 3, 8));
        this.informationWindow.setContentPane(label);
        try {
          this.informationWindow.setOpacity(0.8f);
        } catch (RuntimeException ex) {
          // No translucent windows on this screen
        }
      }
      javax.swing.JLabel label = (javax.swing.JLabel)this.informationWindow.getContentPane();
      if (!information.equals(label.getText())) {
        label.setText(information);
      }
      Dimension size = label.getPreferredSize();
      Rectangle bounds = new Rectangle(viewBounds.x + (viewBounds.width - size.width) / 2,
          viewBounds.y + viewBounds.height - size.height - 8, size.width, size.height);
      if (!bounds.equals(this.informationWindow.getBounds())) {
        this.informationWindow.setBounds(bounds);
      }
      if (!this.informationWindow.isVisible()) {
        this.informationWindow.setVisible(true);
      }
    }
  }

  /**
   * Paints the map of the level of a home where its visitor stands, centered on the visitor.
   * @param side the width and the height of the map in pixels
   * @param span the width of the plan it shows in centimeters
   */
  static void paintMap(Graphics2D g2D, Home home, int side, float span) {
    paintMap(g2D, home, home.getObserverCamera(), side, span, false, false);
  }

  /**
   * Paints the map of the level of a home where a visitor stands, centered on the visitor.
   * @param camera    the visitor
   * @param rotated   <code>true</code> to draw what the visitor looks at up the map, <code>false</code> for the top of the plan
   * @param furniture <code>true</code> to draw the furniture of the level
   */
  static void paintMap(Graphics2D g2D, Home home, Camera camera, int side, float span, boolean rotated, boolean furniture) {
    Level level = home.getSelectedLevel();
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2D.setColor(new Color(0xF4F4F0));
    g2D.fillRect(0, 0, side, side);
    Graphics2D map = (Graphics2D)g2D.create();
    float scale = side / span;
    map.translate(side / 2., side / 2.);
    if (rotated) {
      map.rotate(getRotation(camera));
    }
    map.scale(scale, scale);
    map.translate(-camera.getX(), -camera.getY());
    // Turned, the map shows what is in the circle around its square
    float shownSpan = rotated ? span * 1.42f : span;
    Rectangle2D shown = new Rectangle2D.Float(camera.getX() - shownSpan / 2, camera.getY() - shownSpan / 2, shownSpan, shownSpan);
    Font nameFont = new Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(10 / scale);
    Room visitedRoom = null;
    for (Room room : home.getRooms()) {
      if (room.getPointCount() >= 3 && (level == null || room.isAtLevel(level))) {
        Path2D path = getPath(room.getPoints());
        if (room.containsPoint(camera.getX(), camera.getY(), 0) && room.isFloorVisible()) {
          visitedRoom = room;
        }
        if (path.intersects(shown) && room.isFloorVisible()) {
          map.setColor(new Color(0xE2E6EA));
          map.fill(path);
        }
      }
    }
    if (furniture) {
      map.setColor(new Color(0xCDD1D6));
      for (HomePieceOfFurniture piece : home.getFurniture()) {
        // What stands on the floor, not a roof nor a ceiling
        if (piece.isVisible() && (level == null || piece.isAtLevel(level)) && !piece.isDoorOrWindow()
            && piece.getStaircaseCutOutShape() == null && piece.getElevation() < 150
            && piece.getWidth() < 500 && piece.getDepth() < 500) {
          Path2D path = getPath(piece.getPoints());
          if (path.intersects(shown)) {
            map.fill(path);
          }
        }
      }
    }
    // The doors, the windows and the stairs, then the walls over them
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (piece.isVisible() && (level == null || piece.isAtLevel(level))
          && (piece.isDoorOrWindow() || piece.getStaircaseCutOutShape() != null)) {
        Path2D path = getPath(piece.getPoints());
        if (path.intersects(shown)) {
          map.setColor(piece.isDoorOrWindow() ? new Color(0x7FB2E5) : new Color(0xB9B4A6));
          map.fill(path);
        }
      }
    }
    map.setColor(new Color(0x4A4E55));
    for (Wall wall : home.getWalls()) {
      if (level == null || wall.isAtLevel(level)) {
        Path2D path = getPath(wall.getPoints());
        if (path.intersects(shown)) {
          map.fill(path);
        }
      }
    }
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (piece.isVisible() && piece.isDoorOrWindow() && (level == null || piece.isAtLevel(level))) {
        Path2D path = getPath(piece.getPoints());
        if (path.intersects(shown)) {
          // An opening in its wall
          map.setColor(new Color(0x9CC8F0));
          map.fill(path);
        }
      }
    }
    // The names of the rooms wide enough for them
    map.setFont(nameFont);
    FontMetrics metrics = map.getFontMetrics();
    map.setColor(new Color(0x5A5F66));
    for (Room room : home.getRooms()) {
      if (room.getName() != null && room.getPointCount() >= 3 && room.isFloorVisible() && (level == null || room.isAtLevel(level))) {
        Rectangle2D bounds = getPath(room.getPoints()).getBounds2D();
        Rectangle2D nameBounds = metrics.getStringBounds(room.getName(), map);
        if (nameBounds.getWidth() <= Math.max(bounds.getWidth(), rotated ? bounds.getHeight() : 0) - 10
            && shown.contains(room.getXCenter(), room.getYCenter())) {
          Graphics2D text = (Graphics2D)map.create();
          text.translate(room.getXCenter(), room.getYCenter());
          if (rotated) {
            // Names stay upright
            text.rotate(-getRotation(camera));
          }
          text.drawString(room.getName(), (float)(-nameBounds.getWidth() / 2), 0);
          text.dispose();
        }
      }
    }
    map.dispose();

    // What the visitor sees, then the visitor
    float center = side / 2f;
    double direction = rotated ? 90 : Math.toDegrees(Math.atan2(-Math.cos(camera.getYaw()), -Math.sin(camera.getYaw())));
    double fieldOfView = Math.toDegrees(camera.getFieldOfView());
    float reach = side * 0.3f;
    g2D.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
    g2D.setColor(new Color(0xE0492F));
    g2D.fill(new Arc2D.Float(center - reach, center - reach, 2 * reach, 2 * reach,
        (float)(direction - fieldOfView / 2), (float)fieldOfView, Arc2D.PIE));
    g2D.setComposite(AlphaComposite.SrcOver);
    g2D.fill(new Ellipse2D.Float(center - 4.5f, center - 4.5f, 9, 9));
    g2D.setColor(Color.WHITE);
    g2D.setStroke(new BasicStroke(1.5f));
    g2D.draw(new Ellipse2D.Float(center - 4.5f, center - 4.5f, 9, 9));

    // The level and the room of the visitor
    String place = (level != null ? level.getName() : "")
        + (visitedRoom != null && visitedRoom.getName() != null ? (level != null ? " - " : "") + visitedRoom.getName() : "");
    if (place.length() > 0) {
      g2D.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
      FontMetrics placeMetrics = g2D.getFontMetrics();
      while (place.length() > 4 && placeMetrics.stringWidth(place) > side - 8) {
        place = place.substring(0, place.length() - 2);
      }
      g2D.setColor(new Color(0x20, 0x20, 0x20, 200));
      g2D.fillRect(0, side - 17, side, 17);
      g2D.setColor(Color.WHITE);
      g2D.drawString(place, 4, side - 5);
    }
    g2D.setColor(new Color(0x4A4E55));
    g2D.setStroke(new BasicStroke(1));
    g2D.drawRect(0, 0, side - 1, side - 1);
  }

  private static Path2D getPath(float [][] points) {
    Path2D path = new Path2D.Float();
    for (int i = 0; i < points.length; i++) {
      if (i == 0) {
        path.moveTo(points [i][0], points [i][1]);
      } else {
        path.lineTo(points [i][0], points [i][1]);
      }
    }
    path.closePath();
    return path;
  }

  /**
   * The component that draws the map and moves the visitor.
   */
  private class MapComponent extends JComponent {
    private Point pressPoint;
    private boolean dragged;

    MapComponent() {
      setPreferredSize(new Dimension(160, 160));
      setToolTipText(null);
      MouseAdapter mouseListener = new MouseAdapter() {
          @Override
          public void mousePressed(MouseEvent ev) {
            pressPoint = ev.getPoint();
            dragged = false;
          }

          @Override
          public void mouseDragged(MouseEvent ev) {
            if (pressPoint != null && pressPoint.distance(ev.getPoint()) > 4) {
              // The visitor turns toward the pointer
              dragged = true;
              Camera camera = home.getObserverCamera();
              float [] target = getPlanPoint(camera, getWidth(), span, ev.getX(), ev.getY(), rotated);
              if (Math.hypot(target [0] - camera.getX(), target [1] - camera.getY()) > 1) {
                camera.setYaw(getYaw(camera.getX(), camera.getY(), target [0], target [1]));
                repaint();
              }
            }
          }

          @Override
          public void mouseReleased(MouseEvent ev) {
            if (pressPoint != null && !dragged) {
              Camera camera = home.getObserverCamera();
              float [] target = getPlanPoint(camera, getWidth(), span, ev.getX(), ev.getY(), rotated);
              if (SwingUtilities.isRightMouseButton(ev)) {
                // The visitor looks at that point
                camera.setYaw(getYaw(camera.getX(), camera.getY(), target [0], target [1]));
              } else {
                // The visitor goes there, facing the same way
                camera.setX(target [0]);
                camera.setY(target [1]);
              }
              repaint();
            }
            pressPoint = null;
          }

          @Override
          public void mouseWheelMoved(MouseWheelEvent ev) {
            span = Math.max(400, Math.min(6000, span * (ev.getWheelRotation() > 0 ? 1.15f : 1 / 1.15f)));
            repaint();
          }
        };
      addMouseListener(mouseListener);
      addMouseMotionListener(mouseListener);
      addMouseWheelListener(mouseListener);
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2D = (Graphics2D)g.create();
      paintMap(g2D, home, home.getObserverCamera(), Math.min(getWidth(), getHeight()), span, rotated, furnitureShown);
      g2D.dispose();
    }
  }

  @Override
  public String toString() {
    return "Minimap " + describe().toLowerCase(Locale.ENGLISH);
  }
}

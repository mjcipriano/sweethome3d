/*
 * WallStudsTool.java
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
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * The tool of the plan that edits the studs of the walls with the pointer: a click on a wall adds a
 * stud as built at that place, a click on a stud selects it, dragging moves it along its wall, and
 * Delete or the secondary button removes it. The distances to the two ends of the wall follow the
 * pointer. Each action is one command, so one step of Edit &gt; Undo.
 * @author Sweet Home 3D contributors
 */
public class WallStudsTool implements PlanComponent.DragPointerTool {
  private static final Color  TOOL_COLOR = new Color(0x1F6FD0);
  private static final Color  WARNING_COLOR = new Color(0xB03A2E);
  private static final double SNAP = 0.5;
  private static final String [] KEYS = {"ESCAPE", "DELETE", "BACK_SPACE"};
  private static final String HINT = "Stud tool: click a wall to add a stud, drag a stud to move it, "
      + "right-click or Delete removes it, Escape ends.";

  private final PlanComponent                plan;
  private final Home                         home;
  private final SystemsPalette.CommandRunner runner;
  private final HomeWallStuds.Cache          cache;
  private final Object []                    planKeyActions = new Object [KEYS.length];
  private final boolean []                   planKeysOwned = new boolean [KEYS.length];
  private Runnable                           endListener;

  /** The wall under the pointer, and the place of the pointer along it, snapped. */
  private Wall                 hoverWall;
  private double               hoverPosition;
  /** The stud under the pointer, or <code>null</code>. */
  private HomeWallStuds.Member hoverStud;
  private Wall                 selectedWall;
  private double               selectedPosition = Double.NaN;
  private boolean              dragging;
  private double               dragPosition;
  private String               message;
  private boolean              warning;

  /**
   * @param runner runs the commands that change the studs, each as one change that can be undone
   */
  public WallStudsTool(PlanComponent plan, Home home, SystemsPalette.CommandRunner runner) {
    this.plan = plan;
    this.home = home;
    this.runner = runner;
    this.cache = new HomeWallStuds.Cache(home);
  }

  /**
   * Sets what runs when the tool gives the pointer back to the plan.
   */
  public void setEndListener(Runnable endListener) {
    this.endListener = endListener;
  }

  /**
   * Returns <code>true</code> while this tool has the pointer of the plan.
   */
  public boolean isInstalled() {
    return this.plan.getPointerTool() == this;
  }

  /**
   * Gives the pointer of the plan to this tool, and shows the studs in the plan.
   */
  public void install() {
    if (isInstalled()) {
      return;
    }
    if (!HomeWallStuds.isShown(this.home)) {
      Map<String, Object> command = new LinkedHashMap<String, Object>();
      command.put("action", "set_plan_preset");
      command.put("studs", Boolean.TRUE);
      this.runner.run(command);
    }
    InputMap inputMap = this.plan.getInputMap(JComponent.WHEN_FOCUSED);
    List<KeyStroke> ownKeys = inputMap.keys() != null ? Arrays.asList(inputMap.keys()) : Arrays.<KeyStroke>asList();
    for (int i = 0; i < KEYS.length; i++) {
      KeyStroke key = KeyStroke.getKeyStroke(KEYS [i]);
      this.planKeysOwned [i] = ownKeys.contains(key);
      this.planKeyActions [i] = inputMap.get(key);
      inputMap.put(key, i == 0 ? "endWallStudsTool" : "deleteWallStud");
    }
    this.plan.getActionMap().put("endWallStudsTool", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          uninstall();
        }
      });
    this.plan.getActionMap().put("deleteWallStud", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          deleteSelectedStud();
        }
      });
    this.hoverWall = null;
    this.hoverStud = null;
    this.selectedWall = null;
    this.dragging = false;
    this.message = null;
    this.plan.setPointerTool(this);
  }

  /**
   * Gives the pointer and the keys back to the plan.
   */
  public void uninstall() {
    if (!isInstalled()) {
      return;
    }
    InputMap inputMap = this.plan.getInputMap(JComponent.WHEN_FOCUSED);
    for (int i = 0; i < KEYS.length; i++) {
      KeyStroke key = KeyStroke.getKeyStroke(KEYS [i]);
      if (this.planKeysOwned [i]) {
        inputMap.put(key, this.planKeyActions [i]);
      } else {
        inputMap.remove(key);
      }
    }
    this.plan.setPointerTool(null);
    if (this.endListener != null) {
      this.endListener.run();
    }
  }

  // ---- Pointer ----

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
  }

  /**
   * Finds the wall and the stud under a point of the plan.
   */
  private void updateHover(float x, float y) {
    this.cache.update();
    float scale = this.plan.getScale();
    Level level = this.home.getSelectedLevel();
    Wall closestWall = null;
    double closestDistance = Double.MAX_VALUE;
    double closestPlace = 0;
    for (Wall wall : this.home.getWalls()) {
      if (!wall.isAtLevel(level) || !HomeWallStuds.isFramed(this.home, wall)) {
        continue;
      }
      double length = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      double place = (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy;
      double distance = Math.abs((x - wall.getXStart()) * dy - (y - wall.getYStart()) * dx) - wall.getThickness() / 2;
      double reach = 6 / scale;
      if (place >= -reach && place <= length + reach && distance <= reach && distance < closestDistance) {
        closestWall = wall;
        closestDistance = distance;
        closestPlace = place;
      }
    }
    this.hoverWall = closestWall;
    this.hoverStud = null;
    if (closestWall != null) {
      double length = closestWall.getLength();
      // In a corner that is the one of the other wall, the stud of the end is the closest one
      double [] insets = HomeWallStuds.getEndInsets(closestWall);
      closestPlace = Math.max(insets [0] + HomeWallStuds.STUD_THICKNESS / 2,
          Math.min(length - insets [1] - HomeWallStuds.STUD_THICKNESS / 2, closestPlace));
      this.hoverStud = HomeWallStuds.getStudAt(this.cache.getMembers(closestWall), closestPlace,
          Math.max(HomeWallStuds.STUD_THICKNESS / 2 + 0.6, 5 / scale));
      this.hoverPosition = snap(closestPlace, length);
    }
  }

  private static double snap(double position, double length) {
    return Math.max(HomeWallStuds.STUD_THICKNESS / 2,
        Math.min(length - HomeWallStuds.STUD_THICKNESS / 2, Math.rint(position / SNAP) * SNAP));
  }

  public void pointerMoved(float x, float y) {
    pointerMoved(x, y, false, false);
  }

  public boolean pointerMoved(float x, float y, boolean pressed, boolean shiftDown) {
    if (pressed) {
      pointerDragged(x, y);
    } else if (!this.dragging) {
      updateHover(x, y);
    }
    return this.dragging || this.hoverStud != null;
  }

  public void pointerPressed(float x, float y) {
    pointerPressed(x, y, 1, false);
  }

  public boolean pointerPressed(float x, float y, int clickCount, boolean shiftDown) {
    updateHover(x, y);
    this.message = null;
    this.warning = false;
    this.dragging = false;
    if (this.hoverWall == null) {
      this.selectedWall = null;
    } else if (this.hoverStud != null) {
      // Selects the stud, and holds it if it can move
      this.selectedWall = this.hoverWall;
      this.selectedPosition = this.hoverStud.getPosition();
      if (this.hoverStud.isEditable()) {
        this.dragging = true;
        this.dragPosition = this.selectedPosition;
      } else {
        this.message = getFixedStudMessage(this.hoverStud);
      }
    } else {
      Wall wall = this.hoverWall;
      double position = this.hoverPosition;
      if (run(wall, null, Double.valueOf(position))) {
        this.selectedWall = wall;
        this.selectedPosition = position;
      }
      updateHover(x, y);
    }
    return true;
  }

  /**
   * Escape, Delete and Backspace are bindings of the plan this tool replaces while it is installed.
   */
  public boolean keyPressed(int keyCode) {
    return false;
  }

  private static String getFixedStudMessage(HomeWallStuds.Member stud) {
    return stud.getKind() == HomeWallStuds.Kind.KING_STUD
        ? "A king stud follows its door or window: it can't be moved or removed."
        : "The stud at the end of a wall is always there: it can't be moved or removed.";
  }

  private void pointerDragged(float x, float y) {
    if (this.dragging && this.selectedWall != null) {
      Wall wall = this.selectedWall;
      double length = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      this.dragPosition = snap((x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy, length);
    }
  }

  public void pointerReleased(float x, float y) {
    if (this.dragging && this.selectedWall != null) {
      this.dragging = false;
      if (Math.abs(this.dragPosition - this.selectedPosition) >= SNAP / 2) {
        // Moved: one command removes it from its place and adds it at the new one
        if (run(this.selectedWall, Double.valueOf(this.selectedPosition), Double.valueOf(this.dragPosition))) {
          this.selectedPosition = this.dragPosition;
        }
      }
      updateHover(x, y);
    }
  }

  public boolean pointerSecondaryPressed(float x, float y) {
    updateHover(x, y);
    this.dragging = false;
    if (this.hoverWall == null || this.hoverStud == null) {
      return false;
    }
    this.message = null;
    this.warning = false;
    if (!this.hoverStud.isEditable()) {
      this.message = getFixedStudMessage(this.hoverStud);
    } else {
      run(this.hoverWall, Double.valueOf(this.hoverStud.getPosition()), null);
      if (this.selectedWall == this.hoverWall && Math.abs(this.selectedPosition - this.hoverStud.getPosition()) < SNAP) {
        this.selectedWall = null;
      }
      updateHover(x, y);
    }
    return true;
  }

  /**
   * Removes the selected stud.
   */
  void deleteSelectedStud() {
    if (this.selectedWall == null || this.dragging) {
      return;
    }
    this.cache.update();
    HomeWallStuds.Member stud = HomeWallStuds.getStudAt(this.cache.getMembers(this.selectedWall), this.selectedPosition, SNAP);
    this.message = null;
    this.warning = false;
    if (stud == null) {
      this.selectedWall = null;
    } else if (!stud.isEditable()) {
      this.message = getFixedStudMessage(stud);
    } else if (run(this.selectedWall, Double.valueOf(this.selectedPosition), null)) {
      this.selectedWall = null;
      this.hoverStud = null;
    }
    this.plan.repaint();
  }

  /**
   * Runs the command that removes a stud of a wall and adds one, at distances from its start point.
   * @return <code>true</code> if the wall changed
   */
  private boolean run(Wall wall, Double removed, Double added) {
    if (!this.home.getWalls().contains(wall)) {
      return false;
    }
    Map<String, Object> command = createCommand(this.home, wall, removed, added);
    String before = wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    String answer = this.runner.run(command);
    String after = wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
    boolean changed = before == null ? after != null : !before.equals(after);
    if (!changed && answer != null) {
      // Why nothing changed
      for (String line : answer.split("\n")) {
        if (line.startsWith("Note: ") || line.startsWith("Couldn't")) {
          this.message = line.startsWith("Note: ") ? line.substring(6) : line;
          this.warning = true;
          break;
        }
      }
    } else if (changed) {
      this.message = removed != null && added != null
          ? "Moved the stud of " + HomeItemIds.getId(wall) + " to " + format(added.doubleValue()) + " cm from its start."
          : added != null ? "Added a stud to " + HomeItemIds.getId(wall) + ", " + format(added.doubleValue()) + " cm from its start."
          : "Removed the stud of " + HomeItemIds.getId(wall) + " at " + format(removed.doubleValue()) + " cm.";
    }
    this.cache.update();
    this.plan.repaint();
    return changed;
  }

  /**
   * Returns the command that removes a stud of a wall and adds one, at distances from its start
   * point: the one of this tool and of the elevation of a wall.
   */
  static Map<String, Object> createCommand(Home home, Wall wall, Double removed, Double added) {
    HomeItemIds.ensureIds(home);
    HomeWallStuds.Layout layout = HomeWallStuds.getLayout(wall, HomeWallStuds.DEFAULT_SPACING);
    double length = wall.getLength();
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "set_wall_studs");
    command.put("wall", HomeItemIds.getId(wall));
    if (removed != null) {
      command.put("remove", Arrays.asList(Double.valueOf(layout.toStart(removed.doubleValue(), length))));
    }
    if (added != null) {
      command.put("add", Arrays.asList(Double.valueOf(layout.toStart(added.doubleValue(), length))));
    }
    return command;
  }

  /**
   * Returns what the tool tells about the place of the pointer, or <code>null</code>.
   */
  public String getMessage() {
    return this.message;
  }

  // ---- Painting ----

  public void paint(Graphics2D g2D, Level level, float planScale) {
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    Wall measuredWall = null;
    double measuredPosition = 0;
    if (this.selectedWall != null && this.home.getWalls().contains(this.selectedWall) && this.selectedWall.isAtLevel(level)) {
      // The selected stud, and where it is dragged to
      if (this.dragging && Math.abs(this.dragPosition - this.selectedPosition) >= SNAP / 2) {
        paintStud(g2D, this.selectedWall, this.selectedPosition, planScale, null, new Color(TOOL_COLOR.getRed(), TOOL_COLOR.getGreen(),
            TOOL_COLOR.getBlue(), 110), true);
        paintStud(g2D, this.selectedWall, this.dragPosition, planScale, new Color(TOOL_COLOR.getRed(), TOOL_COLOR.getGreen(),
            TOOL_COLOR.getBlue(), 150), TOOL_COLOR, false);
        measuredPosition = this.dragPosition;
      } else {
        paintStud(g2D, this.selectedWall, this.selectedPosition, planScale, new Color(TOOL_COLOR.getRed(), TOOL_COLOR.getGreen(),
            TOOL_COLOR.getBlue(), 120), TOOL_COLOR, false);
        measuredPosition = this.selectedPosition;
      }
      measuredWall = this.selectedWall;
    }
    if (!this.dragging && this.hoverWall != null && this.home.getWalls().contains(this.hoverWall) && this.hoverWall.isAtLevel(level)) {
      if (this.hoverStud != null) {
        paintStud(g2D, this.hoverWall, this.hoverStud.getPosition(), planScale, null,
            this.hoverStud.isEditable() ? TOOL_COLOR : new Color(0x707070), false);
        measuredPosition = this.hoverStud.getPosition();
      } else {
        // The stud a click would add
        paintStud(g2D, this.hoverWall, this.hoverPosition, planScale, new Color(PlanStudsPainter.AS_BUILT_COLOR.getRed(),
            PlanStudsPainter.AS_BUILT_COLOR.getGreen(), PlanStudsPainter.AS_BUILT_COLOR.getBlue(), 150), TOOL_COLOR, false);
        measuredPosition = this.hoverPosition;
      }
      measuredWall = this.hoverWall;
    }
    if (measuredWall != null) {
      paintDistances(g2D, measuredWall, measuredPosition, planScale);
    }
    paintBanner(g2D, planScale);
  }

  private void paintStud(Graphics2D g2D, Wall wall, double position, float planScale, Color fill, Color outline, boolean dashed) {
    double depth = HomeWallStuds.getDepth(wall, HomeWallStuds.getLayout(wall));
    double margin = 1.5 / planScale;
    AffineTransform transform = g2D.getTransform();
    g2D.translate(wall.getXStart(), wall.getYStart());
    g2D.rotate(Math.atan2(wall.getYEnd() - wall.getYStart(), wall.getXEnd() - wall.getXStart()));
    Rectangle2D shape = new Rectangle2D.Double(position - HomeWallStuds.STUD_THICKNESS / 2 - margin, -depth / 2 - margin,
        HomeWallStuds.STUD_THICKNESS + 2 * margin, depth + 2 * margin);
    if (fill != null) {
      g2D.setColor(fill);
      g2D.fill(shape);
    }
    g2D.setColor(outline);
    float dash = 3 / planScale;
    g2D.setStroke(dashed
        ? new BasicStroke(1.2f / planScale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float [] {dash, dash}, 0)
        : new BasicStroke(1.8f / planScale));
    g2D.draw(shape);
    g2D.setTransform(transform);
  }

  /**
   * Paints a line along the wall from each of its ends to a place, with the two lengths.
   */
  private void paintDistances(Graphics2D g2D, Wall wall, double position, float planScale) {
    double length = wall.getLength();
    double dx = (wall.getXEnd() - wall.getXStart()) / length;
    double dy = (wall.getYEnd() - wall.getYStart()) / length;
    double normalX = dy;
    double normalY = -dx;
    double distance = wall.getThickness() / 2 + 16 / planScale;
    double startX = wall.getXStart() + normalX * distance;
    double startY = wall.getYStart() + normalY * distance;
    double endX = wall.getXEnd() + normalX * distance;
    double endY = wall.getYEnd() + normalY * distance;
    double middleX = startX + dx * position;
    double middleY = startY + dy * position;
    g2D.setColor(TOOL_COLOR);
    g2D.setStroke(new BasicStroke(1 / planScale));
    g2D.draw(new Line2D.Double(startX, startY, endX, endY));
    double tick = 5 / planScale;
    for (double [] point : new double [][] {{startX, startY}, {middleX, middleY}, {endX, endY}}) {
      g2D.draw(new Line2D.Double(point [0] - normalX * tick, point [1] - normalY * tick,
          point [0] + normalX * tick, point [1] + normalY * tick));
    }
    // From the stud to the dimension line
    float dash = 2 / planScale;
    g2D.setStroke(new BasicStroke(1 / planScale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float [] {dash, dash}, 0));
    g2D.draw(new Line2D.Double(middleX - normalX * (distance - wall.getThickness() / 2), middleY - normalY * (distance - wall.getThickness() / 2),
        middleX - normalX * tick, middleY - normalY * tick));
    g2D.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 100).deriveFont(11.5f / planScale));
    paintLength(g2D, format(position) + " cm", (startX + middleX) / 2, (startY + middleY) / 2, normalX, normalY, planScale);
    paintLength(g2D, format(length - position) + " cm", (middleX + endX) / 2, (middleY + endY) / 2, normalX, normalY, planScale);
  }

  private static void paintLength(Graphics2D g2D, String text, double x, double y, double normalX, double normalY, float planScale) {
    Rectangle2D bounds = g2D.getFontMetrics().getStringBounds(text, g2D);
    double distance = 11 / planScale;
    float textX = (float)(x + normalX * (distance + Math.abs(normalX) * bounds.getWidth() / 2) - bounds.getWidth() / 2);
    float textY = (float)(y + normalY * distance + bounds.getHeight() * 0.3);
    Color color = g2D.getColor();
    g2D.setColor(new Color(255, 255, 255, 225));
    double padding = 3 / planScale;
    g2D.fill(new RoundRectangle2D.Double(textX - padding, textY - bounds.getHeight() * 0.8 - padding / 2, bounds.getWidth() + 2 * padding,
        bounds.getHeight() + padding, 2 * padding, 2 * padding));
    g2D.setColor(color);
    g2D.drawString(text, textX, textY);
  }

  /**
   * Paints what the tool does, and what it just did, at the top of the part of the plan on screen.
   */
  private void paintBanner(Graphics2D g2D, float planScale) {
    Rectangle visible = this.plan.getVisibleRect();
    AffineTransform transform = g2D.getTransform();
    g2D.translate(this.plan.convertXPixelToModel(visible.x), this.plan.convertYPixelToModel(visible.y));
    g2D.scale(1 / planScale, 1 / planScale);
    Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    g2D.setFont(font);
    FontMetrics metrics = g2D.getFontMetrics();
    String text = this.message != null ? this.message : HINT;
    int width = metrics.stringWidth(text) + 20;
    int height = metrics.getHeight() + 8;
    RoundRectangle2D box = new RoundRectangle2D.Double(10, 10, width, height, 10, 10);
    g2D.setColor(new Color(255, 255, 255, 235));
    g2D.fill(box);
    g2D.setColor(this.warning ? WARNING_COLOR : TOOL_COLOR);
    g2D.setStroke(new BasicStroke(1));
    g2D.draw(box);
    g2D.setColor(this.warning ? WARNING_COLOR : new Color(0x1B2B3F));
    g2D.drawString(text, 20, 10 + 4 + metrics.getAscent());
    g2D.setTransform(transform);
  }
}

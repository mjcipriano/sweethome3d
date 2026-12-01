/*
 * MouseLookCapture.java 25 nov. 2026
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

import java.awt.Component;
import java.awt.Cursor;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Captures the pointer of the mouse in a view, as the programs where the mouse turns
 * the head of a visitor do: the pointer is hidden, each of its moves is reported, then
 * it's brought back to the center of the view. The mouse can thus go on in a direction
 * without end, and its pointer never leaves the view.
 * <br>The pointer is read at regular intervals rather than at each mouse event: a pointer
 * that left the view wouldn't send it any event, and couldn't be brought back.
 * @author Sweet Home 3D contributors
 */
public class MouseLookCapture {
  /**
   * The pointer of the mouse.
   */
  public static interface Pointer {
    /**
     * Returns the location of the pointer on screen, or <code>null</code> if it's unknown.
     */
    Point getLocation();

    /**
     * Moves the pointer to the given location on screen, if the system allows it.
     */
    void moveTo(int x, int y);

    /**
     * Returns <code>false</code> if the pointer mustn't be kept in the given view anymore.
     */
    boolean isAvailableTo(Component view);
  }

  /**
   * The object told of the moves of the captured pointer.
   */
  public static interface Listener {
    /**
     * Called when the pointer moved by the given count of pixels.
     */
    void pointerMoved(int dx, int dy);

    /**
     * Called when the capture ended, whether it was {@linkplain MouseLookCapture#stop() stopped}
     * or the view couldn't keep the pointer.
     */
    void captureStopped();
  }

  // The tries to move a pointer that a system keeps where it is
  private static final int MAX_FAILED_MOVES = 20;

  private final Component view;
  private final Listener  listener;
  private final Timer     timer;
  private Pointer         pointer;
  private boolean         started;
  private Point           lastLocation;
  private Cursor          previousCursor;
  private int             failedMoves;
  // The jump of the pointer to where it was sent, while the system didn't tell yet that it made it
  private Point           pendingMove;
  private int             pendingTicks;
  // How long the jump of the pointer is waited for: 200 ms. A move of the hand as long as that jump and
  // against it isn't made in that time
  private static final int PENDING_TICKS = 25;
  // The jump back to the place the pointer left, that a system may tell right after it was brought to the center
  private Point           echoMove;
  private int             echoTicks;

  /**
   * Creates the capture of the pointer in the given <code>view</code>.
   */
  public MouseLookCapture(Component view, Listener listener) {
    this.view = view;
    this.listener = listener;
    this.timer = new Timer(8, new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          update();
        }
      });
  }

  /**
   * Sets the pointer that is captured, the one of the system by default.
   */
  public void setPointer(Pointer pointer) {
    this.pointer = pointer;
  }

  /**
   * Returns the view that keeps the pointer.
   */
  public Component getView() {
    return this.view;
  }

  /**
   * Returns <code>true</code> while the pointer is captured.
   */
  public boolean isStarted() {
    return this.started;
  }

  /**
   * Hides the pointer, brings it at the center of the view and starts reporting its moves.
   */
  public void start() {
    if (!this.started) {
      if (this.pointer == null) {
        this.pointer = new SystemPointer();
      }
      this.started = true;
      this.failedMoves = 0;
      this.pendingMove = null;
      this.echoMove = null;
      this.previousCursor = this.view.isCursorSet() ? this.view.getCursor() : null;
      try {
        this.view.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(
            new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), new Point(0, 0), "hidden"));
      } catch (RuntimeException ex) {
        // The pointer stays visible
      }
      // The moves are counted from the center of the view
      Point center = getCenter();
      if (center != null) {
        this.pointer.moveTo(center.x, center.y);
      }
      this.lastLocation = this.pointer.getLocation();
      this.timer.start();
    }
  }

  /**
   * Gives the pointer back.
   */
  public void stop() {
    if (this.started) {
      this.started = false;
      this.timer.stop();
      this.lastLocation = null;
      this.view.setCursor(this.previousCursor);
      this.listener.captureStopped();
    }
  }

  /**
   * Returns the center of the view on screen, or <code>null</code> if it isn't displayed.
   */
  private Point getCenter() {
    if (!this.view.isShowing()) {
      return null;
    }
    try {
      Point origin = this.view.getLocationOnScreen();
      return new Point(origin.x + this.view.getWidth() / 2, origin.y + this.view.getHeight() / 2);
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Reports the move of the pointer since the last call, then brings the pointer
   * back to the center of the view. Called at regular intervals during the capture.
   */
  public void update() {
    if (!this.started) {
      return;
    }
    Point center = getCenter();
    if (center == null || !this.pointer.isAvailableTo(this.view)) {
      // The pointer is given back as soon as the user works elsewhere
      stop();
      return;
    }
    Point location = this.pointer.getLocation();
    if (location == null) {
      return;
    }
    int dx = this.lastLocation != null ? location.x - this.lastLocation.x : 0;
    int dy = this.lastLocation != null ? location.y - this.lastLocation.y : 0;
    if (this.pendingMove != null) {
      // A system may move the pointer a moment after it was asked to. The jump of the pointer to the place
      // it was sent to isn't a move of the user, and would turn the view back: it's taken out of what
      // the pointer moved by, and what remains is the move of the hand
      int restX = dx - this.pendingMove.x;
      int restY = dy - this.pendingMove.y;
      if (Math.hypot(restX, restY) < Math.hypot(dx, dy) - 0.5 * Math.hypot(this.pendingMove.x, this.pendingMove.y)) {
        NavigationLog.record("recenter", this.pendingMove.x, this.pendingMove.y, 0, 0, 0, 0);
        dx = restX;
        dy = restY;
        this.pendingMove = null;
        this.failedMoves = 0;
      } else if (++this.pendingTicks >= PENDING_TICKS) {
        this.pendingMove = null;
      }
    }
    if (this.echoMove != null) {
      // The pointer told back where it was before it was brought to the center: the pointer will come back
      int restX = dx - this.echoMove.x;
      int restY = dy - this.echoMove.y;
      if (Math.hypot(restX, restY) < Math.hypot(dx, dy) - 0.5 * Math.hypot(this.echoMove.x, this.echoMove.y)) {
        NavigationLog.record("ignored", this.echoMove.x, this.echoMove.y, 0, 0, 0, 0);
        dx = restX;
        dy = restY;
        this.pendingMove = new Point(-this.echoMove.x, -this.echoMove.y);
        this.pendingTicks = 0;
        this.echoMove = null;
      } else if (++this.echoTicks >= 4) {
        this.echoMove = null;
      }
    }
    if (dx != 0 || dy != 0) {
      this.listener.pointerMoved(dx, dy);
      if (!this.started) {
        return;
      }
    }
    this.lastLocation = location;
    // The pointer is brought back once it's a quarter of the view away from its center, not at each move:
    // each time, a system that moves it late could report a move that the user didn't make
    double reach = Math.max(20, Math.min(this.view.getWidth(), this.view.getHeight()) / 4.);
    if (this.failedMoves < MAX_FAILED_MOVES && this.pendingMove == null && location.distance(center) > reach) {
      this.pointer.moveTo(center.x, center.y);
      // Counted from where the pointer really is: a system may round its location
      Point moved = this.pointer.getLocation();
      if (moved != null) {
        this.lastLocation = moved;
        if (moved.distance(center) <= 3) {
          NavigationLog.record("recenter", moved.x - location.x, moved.y - location.y, 0, 0, 0, 0);
          this.failedMoves = 0;
          // A system may still tell the place the pointer left at the next read, then the one it was sent to:
          // both jumps are watched for
          this.echoMove = new Point(location.x - moved.x, location.y - moved.y);
          this.echoTicks = 0;
        } else {
          // Moved later, or a system that doesn't let programs move the pointer: after some tries,
          // the mouse is followed as far as the pointer can go
          this.failedMoves++;
          this.pendingMove = new Point(center.x - moved.x, center.y - moved.y);
          this.pendingTicks = 0;
        }
      }
    }
  }

  /**
   * The pointer of the system, moved by a robot.
   */
  private static class SystemPointer implements Pointer {
    private Robot robot;

    public SystemPointer() {
      try {
        this.robot = new Robot();
      } catch (Exception ex) {
        // The pointer can't be moved
      }
    }

    public Point getLocation() {
      try {
        PointerInfo info = MouseInfo.getPointerInfo();
        return info != null ? info.getLocation() : null;
      } catch (RuntimeException ex) {
        return null;
      }
    }

    public void moveTo(int x, int y) {
      if (this.robot != null) {
        try {
          this.robot.mouseMove(x, y);
        } catch (RuntimeException ex) {
          this.robot = null;
        }
      }
    }

    public boolean isAvailableTo(Component view) {
      // Not while the user works in an other window
      Window window = SwingUtilities.getWindowAncestor(view);
      return window == null || window.isActive();
    }
  }
}

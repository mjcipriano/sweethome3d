/*
 * PluginListenerGuard.java
 *
 * Sweet Home 3D, Copyright (c) 2026 Emmanuel PUYBARET / eTeks <info@eteks.com>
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

import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;

import com.eteks.sweethome3d.tools.PluginFailures;

/**
 * Calls the mouse listeners that plug-ins add to the 3D view, and stops calling the ones that
 * throw an exception: a plug-in which expects the Java 3D canvas would otherwise throw one at each
 * move of the mouse in the OpenGL view, each written with its stack trace.
 * The listeners of this program are called as usual and their exceptions aren't caught
 * (see {@link PluginFailures#isPluginObject(Object)}).
 */
public final class PluginListenerGuard {
  public static final String JAVA_3D_VIEW = "the 3D view";
  public static final String OPENGL_VIEW = "the OpenGL 3D view";

  private PluginListenerGuard() {
  }

  /**
   * Calls the method of <code>listener</code> that matches the id of the given event,
   * unless this listener belongs to a plug-in and failed before.
   * @param view the view the event comes from, named if the listener fails
   */
  public static void dispatch(MouseListener listener, MouseEvent ev, String view) {
    if (!PluginFailures.isDisabled(listener)) {
      try {
        switch (ev.getID()) {
          case MouseEvent.MOUSE_PRESSED :
            listener.mousePressed(ev);
            break;
          case MouseEvent.MOUSE_RELEASED :
            listener.mouseReleased(ev);
            break;
          case MouseEvent.MOUSE_CLICKED :
            listener.mouseClicked(ev);
            break;
          case MouseEvent.MOUSE_ENTERED :
            listener.mouseEntered(ev);
            break;
          case MouseEvent.MOUSE_EXITED :
            listener.mouseExited(ev);
            break;
        }
      } catch (RuntimeException ex) {
        if (!PluginFailures.report(listener, "mouse listener", view, ex)) {
          throw ex;
        }
      } catch (LinkageError ex) {
        if (!PluginFailures.report(listener, "mouse listener", view, ex)) {
          throw ex;
        }
      }
    }
  }

  /**
   * Calls the method of <code>listener</code> that matches the id of the given event,
   * unless this listener belongs to a plug-in and failed before.
   */
  public static void dispatch(MouseMotionListener listener, MouseEvent ev, String view) {
    if (!PluginFailures.isDisabled(listener)) {
      try {
        if (ev.getID() == MouseEvent.MOUSE_DRAGGED) {
          listener.mouseDragged(ev);
        } else if (ev.getID() == MouseEvent.MOUSE_MOVED) {
          listener.mouseMoved(ev);
        }
      } catch (RuntimeException ex) {
        if (!PluginFailures.report(listener, "mouse motion listener", view, ex)) {
          throw ex;
        }
      } catch (LinkageError ex) {
        if (!PluginFailures.report(listener, "mouse motion listener", view, ex)) {
          throw ex;
        }
      }
    }
  }

  /**
   * Calls <code>listener</code> with the given event, unless this listener belongs to a plug-in and failed before.
   */
  public static void dispatch(MouseWheelListener listener, MouseWheelEvent ev, String view) {
    if (!PluginFailures.isDisabled(listener)) {
      try {
        listener.mouseWheelMoved(ev);
      } catch (RuntimeException ex) {
        if (!PluginFailures.report(listener, "mouse wheel listener", view, ex)) {
          throw ex;
        }
      } catch (LinkageError ex) {
        if (!PluginFailures.report(listener, "mouse wheel listener", view, ex)) {
          throw ex;
        }
      }
    }
  }

  /**
   * Returns <code>listener</code> itself if it's a listener of this program, or an object that calls it
   * with {@link #dispatch(MouseListener, MouseEvent, String) dispatch} if it belongs to a plug-in.
   */
  public static MouseListener guard(MouseListener listener, String view) {
    return PluginFailures.isPluginObject(listener) ? new GuardedListener(listener, view) : listener;
  }

  /**
   * Returns <code>listener</code> itself if it's a listener of this program, or an object that calls it
   * with {@link #dispatch(MouseMotionListener, MouseEvent, String) dispatch} if it belongs to a plug-in.
   */
  public static MouseMotionListener guard(MouseMotionListener listener, String view) {
    return PluginFailures.isPluginObject(listener) ? new GuardedListener(listener, view) : listener;
  }

  /**
   * Returns <code>listener</code> itself if it's a listener of this program, or an object that calls it
   * with {@link #dispatch(MouseWheelListener, MouseWheelEvent, String) dispatch} if it belongs to a plug-in.
   */
  public static MouseWheelListener guard(MouseWheelListener listener, String view) {
    return PluginFailures.isPluginObject(listener) ? new GuardedListener(listener, view) : listener;
  }

  /**
   * Returns <code>true</code> if <code>guard</code> was returned by a <code>guard</code> method for the given listener.
   */
  public static boolean isGuardOf(Object guard, Object listener) {
    return guard instanceof GuardedListener && ((GuardedListener)guard).listener == listener;
  }

  /**
   * A listener of a plug-in called until it fails.
   */
  private static final class GuardedListener implements MouseListener, MouseMotionListener, MouseWheelListener {
    private final Object listener;
    private final String view;

    GuardedListener(Object listener, String view) {
      this.listener = listener;
      this.view = view;
    }

    public void mousePressed(MouseEvent ev) {
      dispatch((MouseListener)this.listener, ev, this.view);
    }

    public void mouseReleased(MouseEvent ev) {
      dispatch((MouseListener)this.listener, ev, this.view);
    }

    public void mouseClicked(MouseEvent ev) {
      dispatch((MouseListener)this.listener, ev, this.view);
    }

    public void mouseEntered(MouseEvent ev) {
      dispatch((MouseListener)this.listener, ev, this.view);
    }

    public void mouseExited(MouseEvent ev) {
      dispatch((MouseListener)this.listener, ev, this.view);
    }

    public void mouseDragged(MouseEvent ev) {
      dispatch((MouseMotionListener)this.listener, ev, this.view);
    }

    public void mouseMoved(MouseEvent ev) {
      dispatch((MouseMotionListener)this.listener, ev, this.view);
    }

    public void mouseWheelMoved(MouseWheelEvent ev) {
      dispatch((MouseWheelListener)this.listener, ev, this.view);
    }
  }
}

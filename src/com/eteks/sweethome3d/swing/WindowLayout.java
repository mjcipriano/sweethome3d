/*
 * WindowLayout.java 29 nov. 2026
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
import java.awt.Frame;
import java.awt.Window;

import javax.swing.SwingUtilities;

/**
 * The rules about the layout of a window that is kept with a home: the places of the dividers
 * between its panes, the widths of the columns of the furniture list and the scroll position of the plan.
 * <p>These values are numbers of pixels written each time they change. A window reduced to an icon,
 * not shown yet or squeezed to a few pixels lays out its panes at sizes nobody chose: recorded
 * then, they would come back at the next opening of the home, with a pane 0 pixel high.</p>
 * @author Sweet Home 3D contributors
 */
public final class WindowLayout {
  /** The size of a window under which its layout isn't the one of its user. */
  public static final int MINIMUM_WINDOW_WIDTH = 400;
  public static final int MINIMUM_WINDOW_HEIGHT = 300;
  /** The least width of a column of a table in Swing: every column at this width was squeezed. */
  private static final int MINIMUM_COLUMN_WIDTH = 15;

  private WindowLayout() {
    // Utility class
  }

  /**
   * Returns <code>true</code> if the layout of a component is worth keeping with its home:
   * the component is shown, in a window that isn't reduced to an icon and is large enough to be used.
   */
  public static boolean isRecordable(Component component) {
    Window window = component instanceof Window ? (Window)component : SwingUtilities.getWindowAncestor(component);
    return window != null && window.isShowing() && component.isShowing()
        && !(window instanceof Frame && (((Frame)window).getExtendedState() & Frame.ICONIFIED) != 0)
        && window.getWidth() >= MINIMUM_WINDOW_WIDTH && window.getHeight() >= MINIMUM_WINDOW_HEIGHT
        // An empty table has no height
        && component.getWidth() > 0;
  }

  /**
   * Returns <code>true</code> if the divider of a split pane was against its far edge when its
   * place was recorded: the pane after it was hidden on purpose.
   * @param recordedPaneSize the size the split pane had then, or 0 if it's unknown
   */
  public static boolean isCollapsedAtEnd(int location, int recordedPaneSize, int dividerSize) {
    return recordedPaneSize > 0 && location + dividerSize >= recordedPaneSize - 1;
  }

  /**
   * Returns where to put the divider of a split pane from the place recorded with a home:
   * <ul><li>the recorded place if the split pane is large enough for it;</li>
   * <li>the far edge if the pane after the divider was hidden when the place was recorded;</li>
   * <li>-1 if the recorded place is beyond the split pane: it was recorded in a larger window, or by a
   * window that wasn't laid out, and the split pane keeps its default proportion.</li></ul>
   * @param location         the recorded place of the divider
   * @param recordedPaneSize the size the split pane had when the place was recorded, or 0 if it's unknown
   * @param paneSize         the size of the split pane now, along its divider's way
   */
  public static int getDividerLocation(int location, int recordedPaneSize, int paneSize, int dividerSize) {
    if (paneSize <= 0) {
      return -1;
    } else if (isCollapsedAtEnd(location, recordedPaneSize, dividerSize)) {
      return Math.max(0, paneSize - dividerSize);
    } else if (location < 0 || location + dividerSize > paneSize) {
      return -1;
    } else {
      return location;
    }
  }

  /**
   * Returns <code>true</code> if the widths of columns recorded with a home, separated by commas,
   * are all the least width of a column: the table was squeezed to nothing when they were recorded.
   */
  public static boolean isSqueezed(String columnWidths) {
    if (columnWidths == null || columnWidths.trim().length() == 0) {
      return false;
    }
    String [] widths = columnWidths.split(",");
    if (widths.length < 2) {
      return false;
    }
    for (String width : widths) {
      try {
        if (Integer.parseInt(width.trim()) > MINIMUM_COLUMN_WIDTH) {
          return false;
        }
      } catch (NumberFormatException ex) {
        return false;
      }
    }
    return true;
  }
}

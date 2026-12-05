/*
 * WallStudsMenu.java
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
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;
import com.eteks.sweethome3d.viewcontroller.View;

/**
 * The items of the menu Plan &gt; Building systems about the studs of the walls: the option that draws
 * them in the plan, the form of the studs of the selected walls and the tool that edits them with the pointer.
 * @author Sweet Home 3D contributors
 */
public final class WallStudsMenu {
  static final String SHOW_ITEM = "Studs in the plan";
  static final String FORM_ITEM = "Studs of the selected walls...";
  static final String TOOL_ITEM = "Stud tool: add, move and remove studs in the plan";

  private WallStudsMenu() {
  }

  /**
   * Adds the items of the studs to a menu.
   * @param runner runs a command of the assistant as one change that Edit &gt; Undo reverts
   */
  public static void addItems(JMenu menu, final JComponent parent, final Home home, final HomeController controller,
                              final SystemsPalette.CommandRunner runner) {
    final JCheckBoxMenuItem showItem = new JCheckBoxMenuItem(SHOW_ITEM);
    showItem.setToolTipText("Draws the studs inside the walls of the plan, and the framing in the 3D view when its walls are seen through.");
    showItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Map<String, Object> command = new LinkedHashMap<String, Object>();
          command.put("action", "set_plan_preset");
          command.put("studs", Boolean.valueOf(showItem.isSelected()));
          runner.run(command);
        }
      });
    final WallStudsTool [] tool = {null};
    final JCheckBoxMenuItem toolItem = new JCheckBoxMenuItem(TOOL_ITEM);
    toolItem.setToolTipText("Click a wall to add a stud, drag a stud to move it, right-click or Delete removes it, Escape ends.");
    toolItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (tool [0] == null) {
            View planView = controller.getPlanController().getView();
            PlanComponent plan = planView instanceof Component ? SystemsPalette.findPlanComponent((Component)planView) : null;
            if (plan == null) {
              return;
            }
            tool [0] = new WallStudsTool(plan, home, runner);
          }
          if (toolItem.isSelected()) {
            tool [0].install();
          } else {
            tool [0].uninstall();
          }
        }
      });
    menu.addSeparator();
    menu.add(showItem);
    JMenuItem formItem = new JMenuItem(new AbstractAction(FORM_ITEM) {
        public void actionPerformed(ActionEvent ev) {
          showForm(parent, home, runner);
        }
      });
    formItem.setToolTipText("Spacing, first stud and lumber of the studs of the selected walls, and the list of the studs of one wall.");
    menu.add(formItem);
    menu.add(toolItem);
    menu.addMenuListener(new MenuListener() {
        public void menuSelected(MenuEvent ev) {
          showItem.setSelected(HomeWallStuds.isShown(home));
          toolItem.setSelected(tool [0] != null && tool [0].isInstalled());
        }

        public void menuDeselected(MenuEvent ev) {
        }

        public void menuCanceled(MenuEvent ev) {
        }
      });
  }

  /**
   * Shows the form of the studs of the selected walls, and stores what it shows once confirmed.
   */
  static void showForm(JComponent parent, Home home, SystemsPalette.CommandRunner runner) {
    List<Wall> walls = new ArrayList<Wall>();
    int roundWalls = 0;
    for (Selectable item : home.getSelectedItems()) {
      if (item instanceof Wall) {
        if (HomeWallStuds.isFramed(home, (Wall)item)) {
          walls.add((Wall)item);
        } else {
          roundWalls++;
        }
      }
    }
    if (walls.isEmpty()) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), roundWalls > 0
          ? "Round walls have no studs: select straight walls."
          : "Select one or more walls first.");
      return;
    }
    WallStudsPanel panel = new WallStudsPanel(home, walls);
    if (panel.showDialog(parent)) {
      runner.run(panel.getCommand());
      if (!HomeWallStuds.isShown(home)) {
        // What was just typed is shown
        Map<String, Object> command = new LinkedHashMap<String, Object>();
        command.put("action", "set_plan_preset");
        command.put("studs", Boolean.TRUE);
        runner.run(command);
      }
    }
  }
}

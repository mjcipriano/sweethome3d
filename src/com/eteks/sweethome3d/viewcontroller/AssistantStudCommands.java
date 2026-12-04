/*
 * AssistantStudCommands.java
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
package com.eteks.sweethome3d.viewcontroller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands of the design assistant about the studs of walls: where they are as built or as they
 * are assumed, kept with each wall (see {@link HomeWallStuds}).
 * @author Sweet Home 3D contributors
 */
class AssistantStudCommands {
  private static final List<String> SET_KEYS = Arrays.asList("action", "id", "ids", "target", "where", "wall", "all", "spacing",
      "offset", "from", "size", "studs", "add", "remove", "blocking", "status", "source", "reset", "unit");
  private static final List<String> LIST_KEYS = Arrays.asList("action", "id", "ids", "target", "where", "wall", "all");
  /** A stud to remove is the one closer than this to the position given. */
  private static final double REMOVE_TOLERANCE = 2.5;

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;

  AssistantStudCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("set_wall_studs".equals(action)) {
        setWallStuds(command, tally, notes);
      } else if ("list_wall_studs".equals(action)) {
        listWallStuds(command, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    }
    return true;
  }

  static String getReference() {
    return "  {\"action\":\"set_wall_studs\",\"ids\":[\"W1\"],\"spacing\":40.64,\"offset\":1.9,\"from\":\"start|end\",\"size\":\"2x4|2x6\","
        + "\"status\":\"as_built|assumed\",\"source\":\"stud finder, 2026-12\"}  (stores where the studs of walls are, with the home: "
        + "\"spacing\" is the distance between their centers in cm (40.64 = 16 in, 60.96 = 24 in), \"offset\" the distance from "
        + "the end of the wall given by \"from\" to the center of the first one, \"size\" the lumber. \"studs\":[12,52.6,93.3] gives "
        + "the positions of a wall measured stud by stud, which REPLACE the regular ones (\"studs\":[] goes back to the regular ones); "
        + "\"add\":[75] and \"remove\":[82.5] add and remove studs on top of the regular layout, a stud to remove being the one "
        + "less than 2.5 cm from the position given; \"blocking\":[{\"from\":40,\"to\":81,\"height\":120}] puts horizontal blocks "
        + "between studs. Every position is in cm from the \"from\" end, or in inches with \"unit\":\"in\". \"status\":\"as_built\" "
        + "says the regular studs were checked on site; the studs given one by one are always as built. \"reset\":true forgets the "
        + "layout of the walls. The walls are given by \"ids\", \"wall\" or \"where\", or \"all\":true. The plan draws the studs "
        + "with set_plan_preset \"studs\":true - as-built ones solid, assumed ones outlined - and the 3D view shows the framing "
        + "through X-ray walls; add_device \"snap\":\"studs\", framing_estimate, get_elevation_image and get_3d_image \"studs\":true "
        + "use the stored layout. Round walls have no studs. A stud at each end of a wall, king studs at the sides of each door "
        + "and window, their header and their sill are always computed)\n"
        + "  {\"action\":\"list_wall_studs\",\"ids\":[\"W1\"]}  (the studs of walls: status, spacing, offset, count and the "
        + "position of each stud in cm from the start of its wall. Without ids, the walls that have a stored layout; \"all\":true "
        + "for every wall. Changes nothing)\n";
  }

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
    return text.equals("-0") ? "0" : text;
  }

  /**
   * Returns the walls a command designates, or <code>null</code> if it designates none.
   */
  private List<Wall> getWalls(AssistantCommand command) throws IOException {
    List<Wall> walls = new ArrayList<Wall>();
    boolean designated = command.has("id") || command.has("ids") || command.has("target") || command.has("where");
    if (designated) {
      for (Selectable item : this.executor.resolveTargets(command)) {
        if (item instanceof Wall) {
          walls.add((Wall)item);
        }
      }
    }
    if (command.getString("wall") != null) {
      Object item = HomeItemIds.find(this.home, command.getString("wall").trim());
      if (!(item instanceof Wall) || !this.home.getWalls().contains(item)) {
        throw new IOException("no wall " + command.getString("wall").trim());
      }
      if (!walls.contains(item)) {
        walls.add((Wall)item);
      }
      designated = true;
    }
    if (command.getBoolean("all", false)) {
      walls.clear();
      walls.addAll(this.home.getWalls());
      designated = true;
    }
    if (designated && walls.isEmpty()) {
      throw new IOException("no wall is designated: give \"ids\":[\"W#\",...], \"wall\":\"W#\" or \"all\":true");
    }
    return designated ? walls : null;
  }

  /**
   * Returns the numbers of a parameter that is a number or a list of numbers, in cm.
   */
  private static List<Double> getPositions(AssistantCommand command, String name, double unit) throws IOException {
    Object value = command.getParameters().get(name);
    List<Double> positions = new ArrayList<Double>();
    List<?> values = value instanceof List ? (List<?>)value : value != null ? Arrays.asList(value) : new ArrayList<Object>();
    for (Object item : values) {
      if (!(item instanceof Number) || !(((Number)item).doubleValue() >= 0) || ((Number)item).doubleValue() * unit > 100000) {
        throw new IOException("\"" + name + "\" is a list of distances from the end of the wall, as [12,52.6,93.3]");
      }
      positions.add(Double.valueOf(((Number)item).doubleValue() * unit));
    }
    return positions;
  }

  /**
   * Stores the layout of the studs of walls.
   */
  private void setWallStuds(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, SET_KEYS);
    List<Wall> walls = getWalls(command);
    if (walls == null) {
      throw new IOException("give the walls: \"ids\":[\"W#\",...], \"wall\":\"W#\", \"where\" or \"all\":true");
    }
    double unit = 1;
    if (command.getString("unit") != null) {
      String unitName = command.getString("unit").trim().toLowerCase(Locale.ENGLISH);
      if (unitName.matches("in|inch|inches")) {
        unit = 2.54;
      } else if (!unitName.equals("cm")) {
        throw new IOException("\"unit\" is cm or in");
      }
    }
    boolean reset = command.getBoolean("reset", false);
    double spacing = command.getDouble("spacing", Double.NaN) * unit;
    if (command.has("spacing") && !(spacing >= 10 && spacing <= 200)) {
      throw new IOException("\"spacing\" goes from 10 to 200 cm (40.64 is 16 in, 60.96 is 24 in)");
    }
    double offset = command.getDouble("offset", Double.NaN) * unit;
    if (command.has("offset") && !(offset >= 0 && offset <= 400)) {
      throw new IOException("\"offset\" is the distance from the end of the wall to the center of its first stud, from 0 to 400 cm");
    }
    String from = command.getString("from") != null ? command.getString("from").trim().toLowerCase(Locale.ENGLISH) : null;
    if (from != null && !from.equals("start") && !from.equals("end")) {
      throw new IOException("\"from\" is start or end: the end of the wall the positions are measured from");
    }
    String size = command.getString("size") != null ? command.getString("size").trim().toLowerCase(Locale.ENGLISH).replace(" ", "") : null;
    if (size != null && !size.equals("2x4") && !size.equals("2x6")) {
      throw new IOException("\"size\" is 2x4 or 2x6");
    }
    String status = command.getString("status") != null
        ? command.getString("status").trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_') : null;
    if (status != null && !status.matches("as_built|built|asbuilt|assumed")) {
      throw new IOException("\"status\" is as_built (checked on site) or assumed");
    }
    List<Double> studs = command.has("studs") ? getPositions(command, "studs", unit) : null;
    List<Double> added = getPositions(command, "add", unit);
    List<Double> removed = getPositions(command, "remove", unit);
    List<double []> blocking = null;
    if (command.has("blocking")) {
      blocking = new ArrayList<double []>();
      Object value = command.getParameters().get("blocking");
      for (Object item : value instanceof List ? (List<?>)value : Arrays.asList(value)) {
        Map<?, ?> block = item instanceof Map ? (Map<?, ?>)item : null;
        if (block == null || !(block.get("from") instanceof Number) || !(block.get("to") instanceof Number)
            || !(block.get("height") instanceof Number)) {
          throw new IOException("\"blocking\" is a list of blocks as {\"from\":40,\"to\":81,\"height\":120}: two distances from "
              + "the end of the wall and the height of the middle of the block above the floor");
        }
        blocking.add(new double [] {((Number)block.get("from")).doubleValue() * unit, ((Number)block.get("to")).doubleValue() * unit,
                                    ((Number)block.get("height")).doubleValue() * unit});
      }
    }
    boolean layoutGiven = command.has("spacing") || command.has("offset") || from != null || size != null || status != null
        || studs != null || !added.isEmpty() || !removed.isEmpty() || blocking != null || command.has("source");
    if (!reset && !layoutGiven) {
      throw new IOException("give what changes: \"spacing\", \"offset\", \"from\", \"size\", \"studs\", \"add\", \"remove\", "
          + "\"blocking\", \"status\", \"source\" or \"reset\":true");
    }

    final List<Wall> changedWalls = new ArrayList<Wall>();
    final List<String> oldValues = new ArrayList<String>();
    final List<String> newValues = new ArrayList<String>();
    List<String> lines = new ArrayList<String>();
    List<String> skipped = new ArrayList<String>();
    List<String> remarks = new ArrayList<String>();
    for (Wall wall : walls) {
      String id = this.executor.getId(wall);
      if (!HomeWallStuds.isFramed(this.home, wall)) {
        skipped.add(id);
        continue;
      }
      double length = wall.getLength();
      HomeWallStuds.Layout layout = reset ? null : HomeWallStuds.getLayout(wall);
      if (layoutGiven) {
        if (layout == null) {
          layout = new HomeWallStuds.Layout();
        }
        if (from != null && from.equals("end") != layout.isFromEnd()) {
          // What was measured from the other end stays where it is
          layout.setFromEnd(from.equals("end"), length);
        }
        if (command.has("spacing")) {
          layout.setSpacing(spacing);
        }
        if (command.has("offset")) {
          layout.setOffset(offset);
        }
        if (size != null) {
          layout.setSize(size);
        }
        if (status != null) {
          layout.setAsBuilt(!status.equals("assumed"));
        }
        if (command.has("source")) {
          layout.setSource(command.getString("source"));
        }
        if (studs != null) {
          layout.setStuds(studs.isEmpty() ? null : studs);
          for (Double stud : studs) {
            if (stud.doubleValue() > length + 0.5) {
              remarks.add("the stud at " + format(stud.doubleValue()) + " cm is past the end of " + id + ", "
                  + format(length) + " cm long: it isn't drawn");
            }
          }
        }
        for (Double stud : removed) {
          HomeWallStuds.Layout changed = HomeWallStuds.removeStud(layout, length, layout.toStart(stud.doubleValue(), length),
              REMOVE_TOLERANCE);
          if (changed == null) {
            remarks.add(id + " has no stud to remove at " + format(stud.doubleValue())
                + " cm (the studs of its ends and the king studs of its openings stay)");
          } else {
            layout = changed;
          }
        }
        for (Double stud : added) {
          if (stud.doubleValue() > length + 0.5) {
            remarks.add("no stud is added at " + format(stud.doubleValue()) + " cm: " + id + " is " + format(length) + " cm long");
            continue;
          }
          HomeWallStuds.Layout changed = HomeWallStuds.addStud(layout, length, layout.toStart(stud.doubleValue(), length));
          if (changed == null) {
            remarks.add(id + " has a stud at " + format(stud.doubleValue()) + " cm already");
          } else {
            layout = changed;
          }
        }
        if (blocking != null) {
          layout.setBlocking(blocking);
        }
      }
      String oldValue = wall.getProperty(HomeWallStuds.STUDS_PROPERTY);
      String newValue = layout != null ? layout.toJson() : null;
      if (oldValue == null ? newValue != null : !oldValue.equals(newValue)) {
        changedWalls.add(wall);
        oldValues.add(oldValue);
        newValues.add(newValue);
        wall.setProperty(HomeWallStuds.STUDS_PROPERTY, newValue);
      }
      lines.add(id + ": " + HomeWallStuds.describe(this.home, wall));
    }
    if (!changedWalls.isEmpty()) {
      this.executor.beginTurnUpdate();
      this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
          @Override
          public void undo() {
            super.undo();
            for (int i = 0; i < changedWalls.size(); i++) {
              changedWalls.get(i).setProperty(HomeWallStuds.STUDS_PROPERTY, oldValues.get(i));
            }
          }

          @Override
          public void redo() {
            super.redo();
            for (int i = 0; i < changedWalls.size(); i++) {
              changedWalls.get(i).setProperty(HomeWallStuds.STUDS_PROPERTY, newValues.get(i));
            }
          }

          @Override
          public String getPresentationName() {
            return "AI assistant edit";
          }
        });
      tally [4] += changedWalls.size();
    }
    StringBuilder text = new StringBuilder();
    if (lines.isEmpty()) {
      text.append("No wall was changed");
    } else {
      text.append(reset && !layoutGiven ? "Forgot the layout of the studs of " : "Stored the studs of ")
          .append(lines.size()).append(lines.size() == 1 ? " wall" : " walls")
          .append(changedWalls.size() < lines.size() ? " (" + changedWalls.size() + " changed)" : "").append(":");
      for (int i = 0; i < lines.size() && i < 30; i++) {
        text.append("\n- ").append(lines.get(i));
      }
      if (lines.size() > 30) {
        text.append("\n- ... and ").append(lines.size() - 30).append(" more walls (list_wall_studs gives them)");
      }
    }
    if (!skipped.isEmpty()) {
      text.append("\nNo studs for ").append(skipped).append(": a round wall or a wall too small isn't framed");
    }
    for (String remark : remarks) {
      text.append("\nNote: ").append(remark);
    }
    if (!lines.isEmpty() && !HomeWallStuds.isShown(this.home)) {
      text.append("\nThe plan doesn't draw the studs: {\"action\":\"set_plan_preset\",\"studs\":true} shows them");
    }
    notes.add(text.toString());
  }

  /**
   * Lists the studs of walls.
   */
  private void listWallStuds(AssistantCommand command, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, LIST_KEYS);
    List<Wall> walls = getWalls(command);
    boolean stored = walls == null;
    if (stored) {
      walls = new ArrayList<Wall>();
      for (Wall wall : this.home.getWalls()) {
        if (wall.getProperty(HomeWallStuds.STUDS_PROPERTY) != null) {
          walls.add(wall);
        }
      }
    }
    if (walls.isEmpty()) {
      notes.add("No wall has a stored layout of studs: they are assumed every " + format(HomeWallStuds.DEFAULT_SPACING)
          + " cm from the start of each straight wall. set_wall_studs stores where they are, and \"all\":true lists every wall");
      return;
    }
    StringBuilder text = new StringBuilder("Studs of " + walls.size() + (walls.size() == 1 ? " wall" : " walls")
        + (stored ? " with a stored layout" : "") + " (positions in cm from the start point of each wall, to the center of each stud):");
    for (int i = 0; i < walls.size() && i < 60; i++) {
      Wall wall = walls.get(i);
      text.append("\n- ").append(this.executor.getId(wall)).append(", ").append(format(wall.getLength())).append(" cm long: ")
          .append(HomeWallStuds.describe(this.home, wall));
    }
    if (walls.size() > 60) {
      text.append("\n- ... and ").append(walls.size() - 60).append(" more walls: give their ids");
    }
    text.append("\nThe plan ").append(HomeWallStuds.isShown(this.home) ? "draws the studs" : "doesn't draw the studs (set_plan_preset "
        + "with \"studs\":true shows them)");
    notes.add(text.toString());
  }
}

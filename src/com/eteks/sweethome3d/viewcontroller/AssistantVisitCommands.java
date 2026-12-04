/*
 * AssistantVisitCommands.java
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
package com.eteks.sweethome3d.viewcontroller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;

/**
 * The commands about what a visitor may change in a home from inside it: <code>use_piece</code> does
 * what the key of the visit does, and <code>set_visit_action</code> chooses what it does on a piece.
 * @author Sweet Home 3D
 */
class AssistantVisitCommands {
  private static final List<String> SET_KEYS = Arrays.asList("action", "id", "ids", "names", "where", "target", "cycle", "angle", "reach");
  private static final List<String> USE_KEYS = Arrays.asList("action", "id", "ids", "names", "where", "target", "back", "state");

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;
  private HomeVisitActions               actions;

  AssistantVisitCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  HomeVisitActions getActions() {
    if (this.actions == null) {
      this.actions = new HomeVisitActions(this.home, this.executor);
    }
    return this.actions;
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and
   * returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("set_visit_action".equals(action)) {
        setVisitAction(command, tally, notes);
      } else if ("use_piece".equals(action) || "use_item".equals(action)) {
        usePiece(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    } catch (IllegalArgumentException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    }
    return true;
  }

  /**
   * Returns the lines of the reference of commands that describe the commands of this class.
   */
  static String getReference() {
    return "  {\"action\":\"use_piece\",\"ids\":[\"F12\"]}  "
        + "(does what the key of the virtual visit does on the piece the visitor looks at - E in the 3D view during a visit, "
        + "in the game mode and in the walk-through of start_visit: a door or a window with leaves on hinges opens by 90 "
        + "degrees then closes; a sliding, pocket, barn or bifold door of add_door_or_window slides open then closed; a piece "
        + "with states takes its next state, in the order they were added; a switch turns its lights on then off, as "
        + "set_device_state does; a light without a switch is lit then dark. \"back\":true goes to the previous state, as "
        + "Shift with the key, and \"state\":\"open\" goes to one state of the cycle. Each piece changes in one undo step named "
        + "after it, as \"Open Front door\". The key reaches 250 cm; a wall hides what is behind it, but not what is seen "
        + "through its doors and windows)\n"
        + "  {\"action\":\"set_visit_action\",\"ids\":[\"F12\"],\"cycle\":[\"closed\",\"open\"]}  "
        + "(chooses what the key does on a piece: \"cycle\" lists the states it goes through, in their order - some of the "
        + "states of a piece that has states, \"closed\" and \"open\" for a door or a window, \"off\" and \"on\" for a switch or "
        + "a light. \"cycle\":\"none\" makes the piece inert, as a door that stays closed, and \"cycle\":\"default\" gives back "
        + "what the key did. \"angle\":-90 opens the leaves of a door the other way, or less. Without ids, \"reach\":300 "
        + "changes how far the visitor reaches in cm, for the whole home. describe_item tells what the key does on a piece, "
        + "and get_home marks with \"visit:\" the pieces of the home it changes)\n";
  }

  private List<HomePieceOfFurniture> getPieces(AssistantCommand command) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof HomePieceOfFurniture && !pieces.contains(item)) {
        pieces.add((HomePieceOfFurniture)item);
      }
    }
    return pieces;
  }

  private String describe(HomePieceOfFurniture piece) {
    String id = this.executor.getId(piece);
    return (id != null ? id + " " : "") + "\"" + piece.getName() + "\"";
  }

  private static void checkKeys(AssistantCommand command, List<String> keys) throws IOException {
    for (String key : command.getParameters().keySet()) {
      if (!keys.contains(key) && !"dry_run".equals(key)) {
        throw new IOException("\"" + key + "\" isn't a key of " + command.getAction() + ", which reads " + keys.subList(1, keys.size()));
      }
    }
  }

  /**
   * Returns what the key of the visit does on a piece for <code>describe_item</code>, or <code>null</code>
   * if it does nothing and nobody said so.
   */
  String describeVisitAction(HomePieceOfFurniture piece) {
    if ("none".equals(HomeVisitActions.getSetting(piece))) {
      return "the key of the visit does nothing on it (set_visit_action)";
    }
    HomeVisitActions.Target target = getActions().getTarget(piece);
    return target == null ? null
        : "in a visit the key E does \"" + target.getLabel(false) + "\" (" + target.getCurrent() + " of " + target.getCycle() + ")";
  }

  /**
   * Returns the word that marks in <code>get_home</code> a piece that a visitor may change, or
   * <code>null</code>. The models of the doors aren't read for this: a door is marked when it was opened
   * once or when it slides, and <code>describe_item</code> tells about the others.
   */
  static String getBrief(HomePieceOfFurniture piece) {
    Object setting = HomeVisitActions.getSetting(piece);
    if ("none".equals(setting)) {
      return "none";
    }
    AssistantSymbols.Type type = AssistantDeviceCommands.getType(piece);
    if (type != null && AssistantDevices.isSwitch(type)) {
      return HomeVisitActions.SWITCH;
    } else if (HomeFurnitureStates.getStateNames(piece).size() >= 2) {
      return HomeVisitActions.STATES;
    } else if (piece instanceof com.eteks.sweethome3d.model.HomeDoorOrWindow) {
      String style = piece.getProperty(AssistantDoorStyles.STYLE_PROPERTY);
      return style != null && style.contains("\"type\"") && !style.contains("\"swing\"") ? HomeVisitActions.SLIDING_DOOR
          : piece.getProperty(AssistantSceneCommands.OPENING_ANGLE_PROPERTY) != null || setting != null ? HomeVisitActions.DOOR : null;
    } else if (piece instanceof com.eteks.sweethome3d.model.HomeLight) {
      return HomeVisitActions.LIGHT;
    }
    return null;
  }

  private void usePiece(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    checkKeys(command, USE_KEYS);
    List<HomePieceOfFurniture> pieces = getPieces(command);
    if (pieces.isEmpty()) {
      throw new IOException("give the pieces with \"ids\"");
    }
    boolean backwards = command.getBoolean("back", false);
    String state = command.getString("state");
    List<String> done = new ArrayList<String>();
    List<String> inert = new ArrayList<String>();
    for (HomePieceOfFurniture piece : pieces) {
      HomeVisitActions.Target target = getActions().getTarget(piece);
      if (target == null) {
        inert.add(describe(piece));
        continue;
      }
      String next = target.getNext(backwards);
      if (state != null) {
        next = null;
        for (String name : target.getCycle()) {
          if (name.equalsIgnoreCase(state.trim())) {
            next = name;
          }
        }
        if (next == null) {
          throw new IOException(describe(piece) + " goes through " + target.getCycle() + ", not \"" + state + "\"");
        }
      }
      if (next.equals(target.getCurrent())) {
        done.add(describe(piece) + " is already " + next);
        continue;
      }
      for (Map<String, Object> step : getActions().getSteps(target, next)) {
        this.executor.applyCommand(new AssistantCommand((String)step.get("action"), step), tally, new ArrayList<String>(), notes);
      }
      done.add(describe(piece) + ": " + target.getCurrent() + " -> " + next);
    }
    if (!done.isEmpty()) {
      notes.add("Used as in a visit: " + join(done));
    }
    if (!inert.isEmpty()) {
      notes.add("The key of the visit does nothing on " + join(inert) + ": a visitor changes doors and windows with leaves "
          + "on hinges, sliding doors, pieces with two states or more, switches and lights");
    }
  }

  private static String join(List<String> texts) {
    StringBuilder text = new StringBuilder();
    for (String item : texts) {
      text.append(text.length() > 0 ? ", " : "").append(item);
    }
    return text.toString();
  }

  private void setVisitAction(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    checkKeys(command, SET_KEYS);
    List<String> done = new ArrayList<String>();
    final List<Object []> changes = new ArrayList<Object []>();
    if (command.has("reach")) {
      double reach = command.getDouble("reach", Double.NaN);
      if (!(reach >= 30 && reach <= 2000)) {
        throw new IOException("\"reach\" goes from 30 to 2000 cm");
      }
      changes.add(new Object [] {null, this.home.getProperty(HomeVisitActions.REACH_PROPERTY),
          reach == HomeVisitActions.DEFAULT_REACH ? null : AssistantStructureCommands.format((float)reach)});
      done.add("the visitor reaches " + AssistantStructureCommands.format((float)reach) + " cm");
    }
    List<HomePieceOfFurniture> pieces = getPieces(command);
    boolean setting = command.has("cycle") || command.has("angle");
    if (pieces.isEmpty() ? setting || !command.has("reach") : !setting) {
      throw new IOException(pieces.isEmpty() ? "give the pieces with \"ids\", or \"reach\" alone"
          : "give \"cycle\" (a list of states, \"none\" or \"default\") or \"angle\"");
    }
    Object cycle = command.getParameters().get("cycle");
    if (command.has("cycle") && !(cycle instanceof List) && !"none".equals(cycle) && !"default".equals(cycle) && cycle != null
        && !Boolean.FALSE.equals(cycle)) {
      throw new IOException("\"cycle\" is a list of states, \"none\" or \"default\"");
    }
    double angle = command.getDouble("angle", Double.NaN);
    if (command.has("angle") && !(Math.abs(angle) >= 1 && Math.abs(angle) <= 180)) {
      throw new IOException("\"angle\" goes from -180 to 180 degrees, and isn't 0");
    }
    for (HomePieceOfFurniture piece : pieces) {
      Object old = HomeVisitActions.getSetting(piece);
      Map<String, Object> map = new LinkedHashMap<String, Object>();
      if (old instanceof Map) {
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)old).entrySet()) {
          map.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
      String value;
      if ("none".equals(cycle) || Boolean.FALSE.equals(cycle)) {
        value = "none";
      } else {
        List<String> states = getActions().getDefaultCycle(piece);
        if (states.isEmpty()) {
          throw new IOException("the key of the visit does nothing on " + describe(piece) + ": it has no leaf on hinges, "
              + "no state, and is neither a switch nor a light");
        }
        if (cycle instanceof List) {
          List<String> names = new ArrayList<String>();
          for (Object name : (List<?>)cycle) {
            String found = null;
            for (String state : states) {
              if (state.equalsIgnoreCase(String.valueOf(name).trim())) {
                found = state;
              }
            }
            if (found == null) {
              throw new IOException(describe(piece) + " has no state \"" + name + "\": its states are " + states);
            } else if (!names.contains(found)) {
              names.add(found);
            }
          }
          if (names.size() < 2) {
            throw new IOException("a cycle has two states or more; \"cycle\":\"none\" makes a piece inert");
          }
          map.put("cycle", names);
        } else if (command.has("cycle")) {
          map.remove("cycle");
        }
        if (command.has("angle")) {
          if (!states.contains("open")) {
            throw new IOException(describe(piece) + " has no leaf to open by an angle");
          }
          map.put("angle", Double.valueOf(angle));
        }
        value = map.isEmpty() ? null : JSONParser.toJSON(map);
      }
      changes.add(new Object [] {piece, piece.getProperty(HomeVisitActions.ACTION_PROPERTY), value});
      piece.setProperty(HomeVisitActions.ACTION_PROPERTY, value);
      HomeVisitActions.Target target = getActions().getTarget(piece);
      done.add(describe(piece) + (target == null ? " is inert" : " goes through " + target.getCycle()
          + (map.get("angle") != null && value != null && !"none".equals(value) ? ", opened by "
              + AssistantStructureCommands.format(((Number)map.get("angle")).floatValue()) + " degrees" : "")));
      tally [4]++;
    }
    if (changes.size() > 0 && changes.get(0) [0] == null) {
      this.home.setProperty(HomeVisitActions.REACH_PROPERTY, (String)changes.get(0) [2]);
    }
    final Home home = this.home;
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          set(1);
        }

        @Override
        public void redo() {
          super.redo();
          set(2);
        }

        private void set(int index) {
          for (Object [] change : changes) {
            if (change [0] == null) {
              home.setProperty(HomeVisitActions.REACH_PROPERTY, (String)change [index]);
            } else {
              ((HomePieceOfFurniture)change [0]).setProperty(HomeVisitActions.ACTION_PROPERTY, (String)change [index]);
            }
          }
        }

        @Override
        public String getPresentationName() {
          return "Set the actions of the visit";
        }
      });
    notes.add("In a visit: " + join(done));
  }
}

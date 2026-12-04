/*
 * AssistantLayerCommands.java 16 Nov 2026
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

import java.util.ArrayList;
import java.util.List;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;

/**
 * The commands of the design assistant about the tags of furniture and the
 * layers they make (see {@link HomeItemTags}).
 * @author Sweet Home 3D
 */
class AssistantLayerCommands {
  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;

  AssistantLayerCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and
   * returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    if ("add_tags".equals(action) || "add_tag".equals(action) || "tag".equals(action)) {
      changeTags(command, tally, notes, command.getStringList(command.has("tags") ? "tags" : "tag"), null, false);
    } else if ("remove_tags".equals(action) || "remove_tag".equals(action) || "untag".equals(action)) {
      changeTags(command, tally, notes, null, command.getStringList(command.has("tags") ? "tags" : "tag"), false);
    } else if ("set_tags".equals(action)) {
      changeTags(command, tally, notes, command.getStringList("tags"), null, true);
    } else if ("show_layer".equals(action) || "hide_layer".equals(action) || "set_layer_visible".equals(action)) {
      boolean visible = "show_layer".equals(action)
          || "set_layer_visible".equals(action) && command.getBoolean("visible", true);
      if (command.getString("system") != null) {
        setSystemLayerVisible(command, visible, tally, notes);
      } else {
        setLayerVisible(command, visible, tally, notes);
      }
    } else if ("select_layer".equals(action)) {
      List<HomePieceOfFurniture> furniture = command.getString("system") == null ? getLayer(command, notes, action)
          : HomeSystems.parseLayer(command.getString("system")) != null
              ? HomeSystems.getLayerPieces(this.home, HomeSystems.parseLayer(command.getString("system")))
              : null;
      if (furniture == null && command.getString("system") != null) {
        notes.add("Ignored " + action + ": unknown system \"" + command.getString("system") + "\" (" + HomeSystems.getLayers() + ")");
      }
      if (furniture != null) {
        this.home.setSelectedItems(new ArrayList<Selectable>(furniture));
        notes.add("Selected " + furniture.size() + (furniture.size() == 1 ? " piece" : " pieces"));
      }
    } else if ("layer_preset".equals(action) || "layer_presets".equals(action)) {
      // What the plan and the 3D view show of the building systems, kept under a name with the home
      this.executor.warnUnknownKeys(command, java.util.Arrays.asList("action", "save", "apply", "delete"));
      if (command.getString("save") != null && command.getString("save").trim().length() > 0) {
        this.executor.beginTurnUpdate();
        HomeSystems.saveLayerPreset(this.home, this.homeController.getUndoableEditSupport(), command.getString("save"));
        notes.add("Saved the layer preset \"" + command.getString("save").trim() + "\": the layers of the building systems the plan "
            + "and the 3D view show now, and the preset of the plan. {\"action\":\"layer_preset\",\"apply\":\""
            + command.getString("save").trim() + "\"} shows them again");
        tally [4]++;
      } else if (command.getString("apply") != null) {
        this.executor.beginTurnUpdate();
        if (HomeSystems.applyLayerPreset(this.home, this.homeController.getUndoableEditSupport(), command.getString("apply"))) {
          notes.add("Applied the layer preset \"" + command.getString("apply").trim() + "\". " + describeSystemLayers(this.home));
          tally [4]++;
        } else {
          notes.add("Ignored layer_preset: no preset \"" + command.getString("apply") + "\" (presets: "
              + HomeSystems.getLayerPresetNames(this.home) + ")");
        }
      } else if (command.getString("delete") != null) {
        this.executor.beginTurnUpdate();
        notes.add(HomeSystems.deleteLayerPreset(this.home, this.homeController.getUndoableEditSupport(), command.getString("delete"))
            ? "Deleted the layer preset \"" + command.getString("delete").trim() + "\""
            : "Ignored layer_preset: no preset \"" + command.getString("delete") + "\" (presets: "
                + HomeSystems.getLayerPresetNames(this.home) + ")");
      } else {
        notes.add("Layer presets: " + HomeSystems.getLayerPresetNames(this.home) + " (\"save\":\"<name>\" keeps what the plan "
            + "and the 3D view show now, \"apply\" shows it again, \"delete\" removes it)");
      }
    } else if ("set_layer_style".equals(action) || "layer_style".equals(action)) {
      setLayerStyle(command, tally, notes);
    } else if ("list_layers".equals(action) || "list_tags".equals(action)) {
      notes.add(describeLayers(this.home));
    } else {
      return false;
    }
    return true;
  }

  /**
   * Returns the pieces a command designates: the ones with a tag and / or of
   * a type when it has a <code>tag</code> or <code>type</code> filter,
   * otherwise its targets (ids, names, selection).
   */
  private List<HomePieceOfFurniture> getTargets(AssistantCommand command, String filterTagParameter,
                                                List<String> notes, String action) {
    String type = command.getString("type");
    String filterTag = filterTagParameter != null ? command.getString(filterTagParameter) : null;
    if (type != null || filterTag != null) {
      String parsedType = HomeItemTags.parseType(type);
      if (type != null && parsedType == null) {
        notes.add("Ignored " + action + ": unknown type \"" + type + "\" (types: "
            + HomeItemTags.getTypes() + ")");
        return null;
      }
      return HomeItemTags.getFurniture(this.home, filterTag, parsedType);
    }
    List<HomePieceOfFurniture> furniture = new ArrayList<HomePieceOfFurniture>();
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof HomePieceOfFurniture) {
        furniture.add((HomePieceOfFurniture)item);
      }
    }
    return furniture;
  }

  private void changeTags(AssistantCommand command, int [] tally, List<String> notes,
                          List<String> added, List<String> removed, boolean replace) {
    String action = command.getAction();
    // "with_tag" filters the pieces to change, as "tag" is the tag to add or remove
    List<HomePieceOfFurniture> furniture = getTargets(command, "with_tag", notes, action);
    if (furniture == null) {
      return;
    }
    if (furniture.isEmpty()) {
      notes.add("No furniture matches " + action + " (tags apply to furniture, doors and windows)");
      return;
    }
    if (!replace && (added == null || added.isEmpty()) && (removed == null || removed.isEmpty())) {
      notes.add("Ignored " + action + " without \"tags\"");
      return;
    }
    this.executor.beginTurnUpdate();
    int changed = HomeItemTags.changeTags(this.home, this.homeController.getUndoableEditSupport(),
        furniture, added, removed, replace);
    tally [4] += changed;
    notes.add("Tags changed on " + changed + (changed == 1 ? " piece" : " pieces")
        + "; tags of the home: " + HomeItemTags.getAllTags(this.home));
  }

  private List<HomePieceOfFurniture> getLayer(AssistantCommand command, List<String> notes, String action) {
    if (command.getString("tag") == null && command.getString("type") == null) {
      notes.add("Ignored " + action + " without \"tag\" or \"type\"");
      return null;
    }
    return getTargets(command, "tag", notes, action);
  }

  private void setLayerVisible(AssistantCommand command, boolean visible, int [] tally, List<String> notes) {
    String action = command.getAction();
    List<HomePieceOfFurniture> furniture = getLayer(command, notes, action);
    if (furniture == null) {
      return;
    }
    if (furniture.isEmpty()) {
      notes.add("The layer of " + action + " is empty; " + describeLayers(this.home));
      return;
    }
    this.executor.beginTurnUpdate();
    int changed = HomeItemTags.setVisible(this.homeController.getUndoableEditSupport(), furniture, visible);
    tally [4] += changed;
    notes.add((visible ? "Shown " : "Hidden ") + changed + " of the " + furniture.size()
        + (furniture.size() == 1 ? " piece" : " pieces") + " of the layer");
  }

  /**
   * Shows or hides the devices and the runs of a layer of the building systems, in the plan, in the
   * 3D view or in both. The pieces themselves stay visible: each view leaves out the layers hidden in it.
   */
  private void setSystemLayerVisible(AssistantCommand command, boolean visible, int [] tally, List<String> notes) {
    String action = command.getAction();
    String layer = HomeSystems.parseLayer(command.getString("system"));
    if (layer == null) {
      notes.add("Ignored " + action + ": unknown system \"" + command.getString("system") + "\" (" + HomeSystems.getLayers() + ")");
      return;
    }
    this.executor.warnUnknownKeys(command, java.util.Arrays.asList("action", "system", "in", "visible"));
    String view = command.getString("in") != null ? command.getString("in").trim().toLowerCase(java.util.Locale.ENGLISH) : "both";
    boolean plan = view.equals("plan") || view.equals("2d") || view.equals("plan_only") || view.equals("both") || view.equals("all");
    boolean view3D = view.equals("3d") || view.equals("3d_only") || view.equals("both") || view.equals("all");
    if (!plan && !view3D) {
      notes.add("Ignored " + action + ": \"in\" is \"plan\", \"3d\" or \"both\"");
      return;
    }
    if (visible && command.getString("in") != null && (view.equals("plan_only") || view.equals("3d_only"))) {
      // Shown in one view, hidden in the other one
      changeHiddenLayers(layer, view.equals("plan_only"), true);
      changeHiddenLayers(layer, !view.equals("plan_only"), false);
    } else {
      if (plan) {
        changeHiddenLayers(layer, true, visible);
      }
      if (view3D) {
        changeHiddenLayers(layer, false, visible);
      }
    }
    int count = HomeSystems.getLayerPieces(this.home, layer).size();
    tally [4] += count;
    notes.add("The layer " + layer + " (" + count + (count == 1 ? " device or run" : " devices and runs") + ") is "
        + describeViews(layer) + ". " + describeSystemLayers(this.home));
  }

  /**
   * Gives the runs of a layer of the building systems a color and a line type, in the plan and in the
   * elevations of walls.
   */
  private void setLayerStyle(AssistantCommand command, int [] tally, List<String> notes) {
    this.executor.warnUnknownKeys(command, java.util.Arrays.asList("action", "system", "color", "line"));
    String layer = HomeSystems.parseLayer(command.getString("system"));
    if (layer == null) {
      notes.add("Ignored set_layer_style: \"system\" is one of " + HomeSystems.getLayers());
      return;
    }
    Object colorValue = command.getParameters().get("color");
    Object lineValue = command.getParameters().get("line");
    boolean noColor = command.has("color") && (colorValue == null || Boolean.FALSE.equals(colorValue));
    boolean noLine = command.has("line") && (lineValue == null || Boolean.FALSE.equals(lineValue));
    Integer color = !command.has("color") || noColor ? null : AssistantCommandExecutor.parseColor(String.valueOf(colorValue));
    String line = !command.has("line") || noLine ? null : HomeSystems.parseLineType(String.valueOf(lineValue));
    if (command.has("color") && !noColor && color == null) {
      notes.add("Ignored set_layer_style: \"color\" is a color as \"#8E44AD\", or false for the usual color of the layer");
      return;
    } else if (command.has("line") && !noLine && line == null) {
      notes.add("Ignored set_layer_style: \"line\" is one of " + HomeSystems.getLineTypes() + ", or false for the usual line of the layer");
      return;
    } else if (!command.has("color") && !command.has("line")) {
      notes.add("Ignored set_layer_style: give \"color\" and / or \"line\" (" + HomeSystems.getLineTypes() + ")");
      return;
    }
    this.executor.beginTurnUpdate();
    HomeSystems.setProperties(this.home, this.homeController.getUndoableEditSupport(), HomeSystems.LAYER_STYLES_PROPERTY,
        HomeSystems.getLayerStyles(this.home, layer, noColor ? Integer.valueOf(-1) : color, noLine ? "" : line));
    tally [4]++;
    Integer layerColor = HomeSystems.getLayerColor(this.home, layer);
    String layerLine = HomeSystems.getLayerLineType(this.home, layer);
    notes.add("The runs of the layer " + layer + " are drawn "
        + (layerColor != null ? "in " + String.format("#%06X", layerColor.intValue()) : "in their usual color") + ", "
        + (layerLine != null ? "with a " + layerLine.replace('_', ' ') + " line" : "with their usual line")
        + ", in the plan and in the elevations of walls. The symbols of the devices keep the color of their trade"
        + (layer.equals("plumbing.supply") || layer.equals("plumbing") ? ", and hot supply lines stay red" : ""));
  }

  private String describeViews(String layer) {
    boolean plan = !HomeSystems.isLayerHidden(this.home, layer, true);
    boolean view3D = !HomeSystems.isLayerHidden(this.home, layer, false);
    return plan && view3D ? "shown in the plan and in the 3D view"
        : plan ? "shown in the plan only"
        : view3D ? "shown in the 3D view only"
        : "hidden in the plan and in the 3D view";
  }

  private void changeHiddenLayers(String layer, boolean plan, boolean visible) {
    final String name = plan ? HomeSystems.HIDDEN_IN_PLAN_PROPERTY : HomeSystems.HIDDEN_IN_3D_PROPERTY;
    final String oldValue = this.home.getProperty(name);
    final String value = HomeSystems.getHiddenLayers(this.home, layer, plan, visible);
    if (value == null ? oldValue == null : value.equals(oldValue)) {
      return;
    }
    this.home.setProperty(name, value);
    this.executor.beginTurnUpdate();
    final Home home = this.home;
    this.homeController.getUndoableEditSupport().postEdit(new javax.swing.undo.AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          home.setProperty(name, oldValue);
        }

        @Override
        public void redo() {
          super.redo();
          home.setProperty(name, value);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
  }

  /**
   * Returns the layers of the building systems of a home that have devices or runs, with the views
   * that leave them out, or an empty text if it has none.
   */
  static String describeSystemLayers(Home home) {
    StringBuilder text = new StringBuilder();
    for (String layer : HomeSystems.getLayers()) {
      int count = layer.indexOf('.') > 0 ? HomeSystems.getLayerPieces(home, layer).size() : 0;
      if (count > 0) {
        boolean plan = !HomeSystems.isLayerHidden(home, layer, true);
        boolean view3D = !HomeSystems.isLayerHidden(home, layer, false);
        text.append(text.length() == 0 ? "Layers of the building systems: " : ", ").append(layer).append(" (").append(count)
            .append(plan && view3D ? "" : plan ? ", plan only" : view3D ? ", 3D only" : ", hidden")
            .append(HomeSystems.isLayerLocked(home, layer) ? ", locked" : "")
            .append(HomeSystems.getLayerColor(home, layer) != null
                ? String.format(", color #%06X", HomeSystems.getLayerColor(home, layer).intValue()) : "")
            .append(HomeSystems.getLayerLineType(home, layer) != null ? ", " + HomeSystems.getLayerLineType(home, layer) + " line" : "")
            .append(')');
      }
    }
    return text.toString();
  }

  /**
   * Returns the layers of <code>home</code> with the count of their pieces
   * and of the hidden ones.
   */
  static String describeLayers(Home home) {
    String systems = describeSystemLayers(home);
    if (!HomeSystems.getLayerPresetNames(home).isEmpty()) {
      systems += (systems.length() > 0 ? "; " : "") + "layer presets: " + HomeSystems.getLayerPresetNames(home);
    }
    StringBuilder text = new StringBuilder((systems.length() > 0 ? systems + "; " : "") + "Layers by tag: ");
    List<String> tags = HomeItemTags.getAllTags(home);
    if (tags.isEmpty()) {
      text.append("none");
    }
    for (int i = 0; i < tags.size(); i++) {
      appendLayer(text, i, tags.get(i), HomeItemTags.getFurniture(home, tags.get(i), null));
    }
    text.append("; by type: ");
    int index = 0;
    for (String type : HomeItemTags.getTypes()) {
      List<HomePieceOfFurniture> furniture = HomeItemTags.getFurniture(home, null, type);
      if (!furniture.isEmpty()) {
        appendLayer(text, index++, type, furniture);
      }
    }
    if (index == 0) {
      text.append("none");
    }
    return text.toString();
  }

  private static void appendLayer(StringBuilder text, int index, String name, List<HomePieceOfFurniture> furniture) {
    int hidden = 0;
    for (HomePieceOfFurniture piece : furniture) {
      if (!piece.isVisible()) {
        hidden++;
      }
    }
    if (index > 0) {
      text.append(", ");
    }
    text.append(name).append(" (").append(furniture.size());
    if (hidden > 0) {
      text.append(", ").append(hidden == furniture.size() ? "hidden" : hidden + " hidden");
    }
    text.append(')');
  }
}

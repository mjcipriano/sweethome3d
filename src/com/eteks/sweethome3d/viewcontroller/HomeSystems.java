/*
 * HomeSystems.java 3 dec. 2026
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

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;

/**
 * What the views need to know about the devices of the building systems of a home - outlets, switches,
 * lights, plumbing connections, registers: which pieces are devices, what a plan preset shows, the
 * lights a switch turns on, and where a device goes on a wall under the pointer.
 * @author Sweet Home 3D
 */
public final class HomeSystems {
  /** The property of a home that keeps the preset of its plan: one of {@link #getPresets()}, or none. */
  public static final String PRESET_PROPERTY = "systemsPlanPreset";
  /** The property of a home set to <code>"true"</code> when its plan shows the legend of its devices. */
  public static final String LEGEND_PROPERTY = "systemsPlanLegend";

  /** The property of a home that keeps the layers of its systems its plan doesn't show, separated by spaces. */
  public static final String HIDDEN_IN_PLAN_PROPERTY = "systemsHiddenInPlan";
  /** The property of a home that keeps the layers of its systems its 3D view doesn't show, separated by spaces. */
  public static final String HIDDEN_IN_3D_PROPERTY = "systemsHiddenIn3D";

  /** The property of a home that keeps its layer presets: what the plan and the 3D view show, under a name. */
  public static final String LAYER_PRESETS_PROPERTY = "systemsLayerPresets";

  /** The property of a home that keeps the color and the line type its plan draws the runs of a layer with. */
  public static final String LAYER_STYLES_PROPERTY = "systemsLayerStyles";

  private static final List<String> LINE_TYPES = Arrays.asList("solid", "dashed", "dotted", "dash_dot");

  private static final List<String> PRESETS = Arrays.asList("architectural", "electrical", "lowvoltage", "plumbing", "hvac", "everything");

  private HomeSystems() {
  }

  /**
   * Returns the presets of a plan: <code>architectural</code> hides the devices, <code>electrical</code>,
   * <code>lowvoltage</code>, <code>plumbing</code> and <code>hvac</code> show the ones of a trade over faded furniture, and
   * <code>everything</code> shows them all.
   */
  public static List<String> getPresets() {
    return PRESETS;
  }

  /**
   * Returns the name of a preset, or <code>null</code> if it's unknown or the one of a plain plan.
   */
  public static String getPreset(String name) {
    if (name == null) {
      return null;
    }
    String text = name.trim().toLowerCase(Locale.ENGLISH).replace(' ', '_');
    if (text.endsWith("_plan")) {
      text = text.substring(0, text.length() - 5);
    }
    if (text.equals("all") || text.equals("systems")) {
      text = "everything";
    } else if (text.equals("architecture") || text.equals("none_of_the_systems")) {
      text = "architectural";
    } else if (text.equals("low_voltage") || text.equals("data")) {
      text = "lowvoltage";
    }
    return PRESETS.contains(text) ? text : null;
  }

  private static AssistantSymbols.Type getType(HomePieceOfFurniture piece) {
    return AssistantSymbols.getType(piece.getProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY));
  }

  /**
   * Returns <code>true</code> if a piece is a device of a building system.
   */
  /** The property of a home set, for the time of a picture, to the circuit that the plan highlights. */
  public static final String HIGHLIGHT_PROPERTY = "systemsHighlightedCircuit";

  public static boolean isDevice(HomePieceOfFurniture piece) {
    return piece.getProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY) != null && getType(piece) != null;
  }

  /**
   * Returns the trade of a device: electrical, plumbing or hvac, or <code>null</code>.
   */
  public static String getCategory(HomePieceOfFurniture piece) {
    AssistantSymbols.Type type = getType(piece);
    return type != null ? type.category : null;
  }

  /**
   * Returns the name of the type of a device, as <code>gfci_outlet</code>, or <code>null</code>.
   */
  public static String getTypeName(HomePieceOfFurniture piece) {
    AssistantSymbols.Type type = getType(piece);
    return type != null ? type.name : null;
  }

  /**
   * Returns what a type of device is called, as "GFCI outlet".
   */
  public static String getTypeLabel(String typeName) {
    AssistantSymbols.Type type = AssistantSymbols.getType(typeName);
    return type != null ? type.label : typeName;
  }

  public static boolean isSwitch(HomePieceOfFurniture piece) {
    AssistantSymbols.Type type = getType(piece);
    return type != null && AssistantDevices.isSwitch(type);
  }

  /**
   * Returns the circuit of a device, or <code>null</code>.
   */
  public static String getCircuit(HomePieceOfFurniture piece) {
    return piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY);
  }

  /**
   * Returns <code>true</code> if the plan of a home with a preset shows a piece: every piece that
   * isn't a device, and the devices of the trade of the preset.
   */
  public static boolean isShown(HomePieceOfFurniture piece, String preset) {
    AssistantSymbols.Type type = getType(piece);
    if (type == null || preset == null || "everything".equals(preset)) {
      return true;
    } else if ("architectural".equals(preset)) {
      return false;
    } else if ("hvac".equals(preset)) {
      return AssistantSymbols.HVAC.equals(type.category) || "thermostat".equals(type.name) || "exhaust_fan".equals(type.name);
    } else if ("electrical".equals(preset) && AssistantDevices.OLD_LOW_VOLTAGE.equals(AssistantDevices.getSystem(piece, type))) {
      // A device of the low voltage layer of the electrical trade, as the homes made before had them
      return true;
    } else if ("electrical".equals(preset) && "smoke_detector".equals(type.name) && getCircuit(piece) != null) {
      // A smoke alarm wired on a circuit of a panel is a 120 V device too
      return true;
    }
    return preset.equals(type.category);
  }

  /**
   * Returns the layers of the building systems: each trade, as <code>electrical</code>, followed
   * by its own layers, as <code>electrical.lighting</code>.
   */
  public static List<String> getLayers() {
    List<String> layers = new ArrayList<String>();
    for (String system : AssistantDevices.SYSTEMS) {
      String trade = system.substring(0, system.indexOf('.'));
      if (!layers.contains(trade)) {
        layers.add(trade);
      }
      layers.add(system);
    }
    return layers;
  }

  /**
   * Returns the layer a text names, as <code>electrical.lighting</code> for "Electrical / Lighting",
   * or <code>null</code> if it isn't one.
   */
  public static String parseLayer(String text) {
    if (text == null) {
      return null;
    }
    String layer = text.trim().toLowerCase(Locale.ENGLISH).replace(" / ", ".").replace('/', '.').replace(' ', '_');
    return getLayers().contains(layer) ? layer : null;
  }

  /**
   * Returns the layer of a device or of a run, as <code>plumbing.dwv</code>, or <code>null</code>
   * for an other piece.
   */
  public static String getLayer(HomePieceOfFurniture piece) {
    if (isRun(piece)) {
      Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
      return run != null && run.get("system") != null ? run.get("system").toString() : null;
    }
    AssistantSymbols.Type type = getType(piece);
    return type != null ? AssistantDevices.getSystem(piece, type) : null;
  }

  /**
   * Returns the devices and the runs of a layer, or of the layers of a trade.
   */
  public static List<HomePieceOfFurniture> getLayerPieces(Home home, String layer) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(home.getFurniture(), pieces);
    for (int i = pieces.size() - 1; i >= 0; i--) {
      String pieceLayer = getLayer(pieces.get(i));
      if (pieceLayer == null || !pieceLayer.equals(layer) && !pieceLayer.startsWith(layer + ".")) {
        pieces.remove(i);
      }
    }
    return pieces;
  }

  private static List<String> getHiddenLayers(Home home, boolean plan) {
    String hidden = home.getProperty(plan ? HIDDEN_IN_PLAN_PROPERTY : HIDDEN_IN_3D_PROPERTY);
    List<String> layers = new ArrayList<String>();
    if (hidden != null) {
      for (String layer : hidden.trim().split("\\s+")) {
        if (layer.length() > 0) {
          layers.add(layer);
        }
      }
    }
    return layers;
  }

  /**
   * Returns <code>true</code> if a layer, or the trade it belongs to, isn't shown in the plan
   * (or in the 3D view) of a home.
   */
  public static boolean isLayerHidden(Home home, String layer, boolean plan) {
    if (layer == null || home.getProperty(plan ? HIDDEN_IN_PLAN_PROPERTY : HIDDEN_IN_3D_PROPERTY) == null) {
      return false;
    }
    for (String hidden : getHiddenLayers(home, plan)) {
      if (layer.equals(hidden) || layer.startsWith(hidden + ".")) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns <code>true</code> if a piece is a device or a run of a layer that the plan (or the
   * 3D view) of a home doesn't show. The piece itself stays visible: the other view shows it.
   */
  public static boolean isLayerHidden(Home home, HomePieceOfFurniture piece, boolean plan) {
    return home.getProperty(plan ? HIDDEN_IN_PLAN_PROPERTY : HIDDEN_IN_3D_PROPERTY) != null
        && isLayerHidden(home, getLayer(piece), plan);
  }

  /**
   * Returns the value of the property of the hidden layers once a layer, or a trade with all
   * its layers, is shown or hidden in the plan (or in the 3D view), or <code>null</code> if none
   * is hidden any more.
   */
  public static String getHiddenLayers(Home home, String layer, boolean plan, boolean visible) {
    List<String> hidden = getHiddenLayers(home, plan);
    if (visible) {
      String trade = layer.indexOf('.') > 0 ? layer.substring(0, layer.indexOf('.')) : null;
      if (trade != null && hidden.remove(trade)) {
        // The other layers of the trade stay hidden
        for (String other : getLayers()) {
          if (other.startsWith(trade + ".") && !other.equals(layer) && !hidden.contains(other)) {
            hidden.add(other);
          }
        }
      }
      for (int i = hidden.size() - 1; i >= 0; i--) {
        if (hidden.get(i).equals(layer) || hidden.get(i).startsWith(layer + ".")) {
          hidden.remove(i);
        }
      }
    } else if (!isLayerHidden(home, layer, plan)) {
      for (int i = hidden.size() - 1; i >= 0; i--) {
        if (hidden.get(i).startsWith(layer + ".")) {
          hidden.remove(i);
        }
      }
      hidden.add(layer);
    }
    StringBuilder text = new StringBuilder();
    for (String hiddenLayer : hidden) {
      text.append(text.length() > 0 ? " " : "").append(hiddenLayer);
    }
    return text.length() > 0 ? text.toString() : null;
  }

  /**
   * Gives a value to properties of a home as one change that Edit &gt; Undo takes back.
   * @param undoSupport where the change is posted, or <code>null</code> for a change that isn't undone
   * @param properties  names followed by their values
   */
  public static void setProperties(final Home home, javax.swing.undo.UndoableEditSupport undoSupport, final String ... properties) {
    final String [] oldValues = new String [properties.length / 2];
    boolean changed = false;
    for (int i = 0; i < oldValues.length; i++) {
      oldValues [i] = home.getProperty(properties [2 * i]);
      String value = properties [2 * i + 1];
      changed |= value == null ? oldValues [i] != null : !value.equals(oldValues [i]);
      home.setProperty(properties [2 * i], value);
    }
    if (!changed) {
      return;
    }
    home.setModified(true);
    if (undoSupport != null) {
      undoSupport.postEdit(new javax.swing.undo.AbstractUndoableEdit() {
          @Override
          public void undo() {
            super.undo();
            for (int i = 0; i < oldValues.length; i++) {
              home.setProperty(properties [2 * i], oldValues [i]);
            }
          }

          @Override
          public void redo() {
            super.redo();
            for (int i = 0; i < oldValues.length; i++) {
              home.setProperty(properties [2 * i], properties [2 * i + 1]);
            }
          }

          @Override
          public String getPresentationName() {
            return "Layers of the building systems";
          }
        });
    }
  }

  /**
   * Locks or frees the devices and the runs of a layer as one change that Edit &gt; Undo takes back.
   */
  public static void setLayerLocked(Home home, javax.swing.undo.UndoableEditSupport undoSupport, String layer, final boolean locked) {
    final List<HomePieceOfFurniture> changed = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : getLayerPieces(home, layer)) {
      if (piece.isMovable() == locked) {
        piece.setMovable(!locked);
        changed.add(piece);
      }
    }
    if (!changed.isEmpty()) {
      home.setModified(true);
      if (undoSupport != null) {
        undoSupport.postEdit(new javax.swing.undo.AbstractUndoableEdit() {
            @Override
            public void undo() {
              super.undo();
              for (HomePieceOfFurniture piece : changed) {
                piece.setMovable(locked);
              }
            }

            @Override
            public void redo() {
              super.redo();
              for (HomePieceOfFurniture piece : changed) {
                piece.setMovable(!locked);
              }
            }

            @Override
            public String getPresentationName() {
              return "Layers of the building systems";
            }
          });
      }
    }
  }

  /**
   * Returns the line types a layer may be drawn with.
   */
  public static List<String> getLineTypes() {
    return LINE_TYPES;
  }

  /**
   * Returns the line type a text names, or <code>null</code>.
   */
  public static String parseLineType(String text) {
    if (text == null) {
      return null;
    }
    String line = text.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    line = line.equals("dash") || line.equals("dashes") ? "dashed" : line.equals("dot") || line.equals("dots") ? "dotted"
        : line.equals("dashdot") || line.equals("dash_dotted") ? "dash_dot" : line.equals("continuous") || line.equals("plain") ? "solid" : line;
    return LINE_TYPES.contains(line) ? line : null;
  }

  private static Object getLayerStyle(Home home, String layer, String key) {
    String text = layer != null ? home.getProperty(LAYER_STYLES_PROPERTY) : null;
    if (text == null) {
      return null;
    }
    try {
      Object styles = JSONParser.parse(text);
      // The style of the layer, otherwise the one of its trade
      for (String name = layer; name != null && styles instanceof Map;
           name = name.indexOf('.') > 0 ? name.substring(0, name.lastIndexOf('.')) : null) {
        Object style = ((Map<?, ?>)styles).get(name);
        if (style instanceof Map && ((Map<?, ?>)style).get(key) != null) {
          return ((Map<?, ?>)style).get(key);
        }
      }
    } catch (RuntimeException ex) {
      // No style to read
    }
    return null;
  }

  /**
   * Returns the color (RGB) the plan and the elevations draw the runs of a layer with, the one
   * of its trade if it has none of its own, or <code>null</code> for its usual color.
   */
  public static Integer getLayerColor(Home home, String layer) {
    Object color = getLayerStyle(home, layer, "color");
    Integer parsed = color != null ? AssistantCommandExecutor.parseColor(color.toString()) : null;
    return parsed != null ? Integer.valueOf(parsed.intValue() & 0xFFFFFF) : null;
  }

  /**
   * Returns the line type the runs of a layer are drawn with: one of {@link #getLineTypes()}, or
   * <code>null</code> for its usual one.
   */
  public static String getLayerLineType(Home home, String layer) {
    Object line = getLayerStyle(home, layer, "line");
    return line != null ? parseLineType(line.toString()) : null;
  }

  /**
   * Returns the value of the property of the styles once a layer has a color and a line type.
   * @param color     an RGB color, <code>null</code> to leave the one it has, or a negative value for its usual color
   * @param lineType  a line type, <code>null</code> to leave the one it has, or an empty text for its usual one
   */
  @SuppressWarnings("unchecked")
  public static String getLayerStyles(Home home, String layer, Integer color, String lineType) {
    Map<String, Object> styles = new java.util.LinkedHashMap<String, Object>();
    String text = home.getProperty(LAYER_STYLES_PROPERTY);
    if (text != null) {
      try {
        Object parsed = JSONParser.parse(text);
        if (parsed instanceof Map) {
          styles.putAll((Map<String, Object>)parsed);
        }
      } catch (RuntimeException ex) {
        // Styles that can't be read are replaced
      }
    }
    Map<String, Object> style = new java.util.LinkedHashMap<String, Object>();
    if (styles.get(layer) instanceof Map) {
      style.putAll((Map<String, Object>)styles.get(layer));
    }
    if (color != null) {
      if (color.intValue() < 0) {
        style.remove("color");
      } else {
        style.put("color", String.format("#%06X", color.intValue() & 0xFFFFFF));
      }
    }
    if (lineType != null) {
      if (lineType.length() == 0) {
        style.remove("line");
      } else {
        style.put("line", lineType);
      }
    }
    if (style.isEmpty()) {
      styles.remove(layer);
    } else {
      styles.put(layer, style);
    }
    return styles.isEmpty() ? null : JSONParser.toJSON(styles);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> readLayerPresets(Home home) {
    Map<String, Object> presets = new java.util.LinkedHashMap<String, Object>();
    String text = home.getProperty(LAYER_PRESETS_PROPERTY);
    if (text != null) {
      try {
        Object parsed = JSONParser.parse(text);
        if (parsed instanceof Map) {
          presets.putAll((Map<String, Object>)parsed);
        }
      } catch (RuntimeException ex) {
        // No preset to read
      }
    }
    return presets;
  }

  /**
   * Returns the names of the layer presets of a home.
   */
  public static List<String> getLayerPresetNames(Home home) {
    return new ArrayList<String>(readLayerPresets(home).keySet());
  }

  /**
   * Keeps under a name what the plan and the 3D view of a home show of its building systems now:
   * the layers left out of each one, and the preset of the plan.
   */
  public static void saveLayerPreset(Home home, String name) {
    saveLayerPreset(home, null, name);
  }

  /**
   * @param undoSupport where the change is posted to be undone, or <code>null</code>
   */
  public static void saveLayerPreset(Home home, javax.swing.undo.UndoableEditSupport undoSupport, String name) {
    Map<String, Object> presets = readLayerPresets(home);
    Map<String, Object> preset = new java.util.LinkedHashMap<String, Object>();
    for (String property : new String [] {HIDDEN_IN_PLAN_PROPERTY, HIDDEN_IN_3D_PROPERTY, PRESET_PROPERTY}) {
      if (home.getProperty(property) != null) {
        preset.put(property, home.getProperty(property));
      }
    }
    presets.put(name.trim(), preset);
    setProperties(home, undoSupport, LAYER_PRESETS_PROPERTY, JSONParser.toJSON(presets));
  }

  /**
   * Shows in the plan and in the 3D view of a home what a layer preset kept, and returns
   * <code>false</code> if it has no preset of that name.
   */
  public static boolean applyLayerPreset(Home home, String name) {
    return applyLayerPreset(home, null, name);
  }

  /**
   * @param undoSupport where the change is posted to be undone, or <code>null</code>
   */
  public static boolean applyLayerPreset(Home home, javax.swing.undo.UndoableEditSupport undoSupport, String name) {
    Object preset = name != null ? readLayerPresets(home).get(name.trim()) : null;
    if (!(preset instanceof Map)) {
      return false;
    }
    String [] properties = {HIDDEN_IN_PLAN_PROPERTY, null, HIDDEN_IN_3D_PROPERTY, null, PRESET_PROPERTY, null};
    for (int i = 0; i < properties.length; i += 2) {
      Object value = ((Map<?, ?>)preset).get(properties [i]);
      properties [i + 1] = value != null ? value.toString() : null;
    }
    setProperties(home, undoSupport, properties);
    return true;
  }

  /**
   * Removes a layer preset of a home, and returns <code>false</code> if it has none of that name.
   */
  public static boolean deleteLayerPreset(Home home, String name) {
    return deleteLayerPreset(home, null, name);
  }

  /**
   * @param undoSupport where the change is posted to be undone, or <code>null</code>
   */
  public static boolean deleteLayerPreset(Home home, javax.swing.undo.UndoableEditSupport undoSupport, String name) {
    Map<String, Object> presets = readLayerPresets(home);
    if (name == null || presets.remove(name.trim()) == null) {
      return false;
    }
    setProperties(home, undoSupport, LAYER_PRESETS_PROPERTY, presets.isEmpty() ? null : JSONParser.toJSON(presets));
    return true;
  }

  /**
   * Returns <code>true</code> if every device and run of a layer is locked: the pointer doesn't move them.
   */
  public static boolean isLayerLocked(Home home, String layer) {
    List<HomePieceOfFurniture> pieces = getLayerPieces(home, layer);
    for (HomePieceOfFurniture piece : pieces) {
      if (piece.isMovable()) {
        return false;
      }
    }
    return !pieces.isEmpty();
  }

  /**
   * Returns <code>true</code> if a piece is a run: a cable, a pipe or a duct.
   */
  public static boolean isRun(HomePieceOfFurniture piece) {
    return piece.getProperty(AssistantDeviceCommands.RUN_PROPERTY) != null;
  }

  /**
   * Returns the system of a run, as <code>plumbing.dwv</code>, with <code>.hot</code> at the end of
   * the one of a hot supply, or <code>null</code>.
   */
  public static String getRunSystem(HomePieceOfFurniture piece) {
    Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
    return run == null || run.get("system") == null ? null
        : run.get("system") + ("hot".equals(run.get("temperature")) ? ".hot" : "");
  }

  /**
   * Returns the points {x, y} of a run in the plan, or <code>null</code>.
   */
  public static float [][] getRunPoints(HomePieceOfFurniture piece) {
    Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
    if (run == null || !(run.get("points") instanceof List)) {
      return null;
    }
    List<float []> points = new ArrayList<float []>();
    for (Object point : (List<?>)run.get("points")) {
      if (point instanceof List && ((List<?>)point).size() >= 2 && ((List<?>)point).get(0) instanceof Number
          && ((List<?>)point).get(1) instanceof Number) {
        points.add(new float [] {((Number)((List<?>)point).get(0)).floatValue(), ((Number)((List<?>)point).get(1)).floatValue()});
      }
    }
    return points.toArray(new float [points.size()][]);
  }

  /**
   * Returns <code>true</code> if the plan of a home with a preset draws a run.
   */
  public static boolean isRunShown(HomePieceOfFurniture piece, String preset) {
    String system = getRunSystem(piece);
    if (system == null || "architectural".equals(preset)) {
      return false;
    }
    return preset == null || "everything".equals(preset) || system.startsWith(preset)
        || "lowvoltage".equals(preset) && system.startsWith(AssistantDevices.OLD_LOW_VOLTAGE);
  }

  /**
   * Returns the panel that feeds the circuit of a device, or <code>null</code>.
   */
  public static HomePieceOfFurniture getPanel(Home home, HomePieceOfFurniture device) {
    String circuit = getCircuit(device);
    String text = home.getProperty(AssistantDeviceCommands.CIRCUITS_PROPERTY);
    if (circuit == null || text == null) {
      return null;
    }
    try {
      Object parsed = JSONParser.parse(text);
      if (parsed instanceof List) {
        for (Object item : (List<?>)parsed) {
          if (item instanceof Map && circuit.equalsIgnoreCase(String.valueOf(((Map<?, ?>)item).get("name")))
              && ((Map<?, ?>)item).get("panel") != null) {
            List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
            collect(home.getFurniture(), pieces);
            for (HomePieceOfFurniture piece : pieces) {
              if (piece.getId().equals(((Map<?, ?>)item).get("panel"))) {
                return piece;
              }
            }
          }
        }
      }
    } catch (RuntimeException ex) {
      // No panel
    }
    return null;
  }

  /**
   * Returns <code>true</code> if a preset fades the furniture, to let the devices of a trade be read.
   */
  public static boolean isFurnitureFaded(String preset) {
    return "electrical".equals(preset) || "plumbing".equals(preset) || "hvac".equals(preset) || "lowvoltage".equals(preset);
  }

  private static void collect(List<HomePieceOfFurniture> furniture, List<HomePieceOfFurniture> pieces) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof HomeFurnitureGroup) {
        collect(((HomeFurnitureGroup)piece).getFurniture(), pieces);
      } else {
        pieces.add(piece);
      }
    }
  }

  /**
   * Returns the devices of a home.
   */
  public static List<HomePieceOfFurniture> getDevices(Home home) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(home.getFurniture(), pieces);
    for (int i = pieces.size() - 1; i >= 0; i--) {
      if (!isDevice(pieces.get(i))) {
        pieces.remove(i);
      }
    }
    return pieces;
  }

  /**
   * Returns the pieces a switch turns on.
   */
  public static List<HomePieceOfFurniture> getControlled(Home home, HomePieceOfFurniture device) {
    List<HomePieceOfFurniture> controlled = new ArrayList<HomePieceOfFurniture>();
    String controls = device.getProperty(AssistantDeviceCommands.CONTROLS_PROPERTY);
    if (controls != null) {
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
      collect(home.getFurniture(), pieces);
      List<String> ids = Arrays.asList(controls.split(" "));
      for (HomePieceOfFurniture piece : pieces) {
        if (ids.contains(piece.getId())) {
          controlled.add(piece);
        }
      }
    }
    return controlled;
  }

  /**
   * Returns <code>true</code> if a piece is a light that a switch may turn on: a light or a fan of the
   * building systems, or a lamp of the furniture.
   */
  public static boolean isLight(HomePieceOfFurniture piece) {
    AssistantSymbols.Type type = getType(piece);
    return type != null ? AssistantDevices.isLight(type) : piece instanceof com.eteks.sweethome3d.model.HomeLight;
  }

  /**
   * Returns the circuit of a run, or <code>null</code>.
   */
  public static String getRunCircuit(HomePieceOfFurniture piece) {
    Map<?, ?> run = AssistantDeviceCommands.getRun(piece);
    return run != null && run.get("circuit") != null ? run.get("circuit").toString() : null;
  }

  /**
   * What a device is, for a view that shows and changes it.
   */
  public static final class Device {
    public String  typeName;
    public String  typeLabel;
    /** electrical, lowvoltage, plumbing or hvac. */
    public String  category;
    /** wall, ceiling or floor. */
    public String  mount;
    /** The wall it stands on, or <code>null</code>. */
    public Wall    wall;
    public boolean left;
    /** The distance in cm from the start of its wall to its center. */
    public double  offset;
    /** As modify_device takes it: its center on a wall, its top under a ceiling, its bottom otherwise. */
    public double  height;
    public boolean hasPlate;
    public boolean hasStyles;
    public String  plate;
    public String  style;
    public int     gang = 1;
    public boolean onCircuit;
    public String  circuit;
    /** The load given to it in VA, or <code>null</code> if it counts for the usual one of its type. */
    public Double  load;
    public double  defaultLoad;
    /** <code>null</code>, true or load. */
    public String  gfci;
    public String  status;
    public String  source;
    public String  notes;
    public boolean isSwitch;
    public boolean on;
    public boolean isPanel;
    public String  panelAmps;
    public String  panelSpaces;
  }

  /**
   * Returns what a piece that is a device tells about it, or <code>null</code> if it isn't one.
   */
  public static Device getDevice(Home home, HomePieceOfFurniture piece) {
    AssistantSymbols.Type type = getType(piece);
    if (type == null) {
      return null;
    }
    Device device = new Device();
    device.typeName = type.name;
    device.typeLabel = type.label;
    device.category = type.category;
    device.mount = type.mount == AssistantSymbols.WALL ? "wall" : type.mount == AssistantSymbols.CEILING ? "ceiling" : "floor";
    String host = piece.getProperty(AssistantDeviceCommands.HOST_PROPERTY);
    if (host != null && home != null) {
      String [] parts = host.split(";");
      for (Wall wall : home.getWalls()) {
        if (wall.getId().equals(parts [0])) {
          device.wall = wall;
        }
      }
      try {
        device.left = parts.length > 1 && "left".equals(parts [1]);
        device.offset = parts.length > 2 ? Double.parseDouble(parts [2]) : 0;
      } catch (NumberFormatException ex) {
        device.wall = null;
      }
    }
    device.height = type.mount == AssistantSymbols.WALL ? piece.getElevation() + piece.getHeight() / 2
        : type.mount == AssistantSymbols.CEILING ? piece.getElevation() + piece.getHeight() : piece.getElevation();
    device.hasPlate = AssistantDevices.hasPlate(type);
    device.hasStyles = AssistantDevices.isSwitch(type);
    device.plate = piece.getProperty(AssistantDeviceCommands.PLATE_PROPERTY);
    device.style = piece.getProperty(AssistantDeviceCommands.STYLE_PROPERTY);
    try {
      device.gang = piece.getProperty(AssistantDeviceCommands.GANG_PROPERTY) != null
          ? Integer.parseInt(piece.getProperty(AssistantDeviceCommands.GANG_PROPERTY)) : 1;
    } catch (NumberFormatException ex) {
      device.gang = 1;
    }
    device.onCircuit = AssistantDevices.isOnCircuit(type) && !"panel".equals(type.name);
    device.circuit = getCircuit(piece);
    try {
      device.load = piece.getProperty(AssistantDeviceCommands.LOAD_PROPERTY) != null
          ? Double.valueOf(piece.getProperty(AssistantDeviceCommands.LOAD_PROPERTY)) : null;
    } catch (NumberFormatException ex) {
      device.load = null;
    }
    device.defaultLoad = AssistantDevices.getDefaultLoad(type, device.gang);
    device.gfci = piece.getProperty(AssistantDeviceCommands.GFCI_PROPERTY);
    device.status = piece.getProperty(AssistantDeviceCommands.STATUS_PROPERTY);
    device.source = piece.getProperty(AssistantDeviceCommands.SOURCE_PROPERTY);
    device.notes = piece.getProperty(AssistantDeviceCommands.NOTES_PROPERTY);
    device.isSwitch = AssistantDevices.isSwitch(type);
    device.on = "on".equals(piece.getProperty(AssistantDeviceCommands.STATE_PROPERTY));
    device.isPanel = "panel".equals(type.name);
    device.panelAmps = piece.getProperty(AssistantDeviceCommands.PANEL_AMPS_PROPERTY);
    device.panelSpaces = piece.getProperty(AssistantDeviceCommands.PANEL_SPACES_PROPERTY);
    return device;
  }

  /**
   * Returns the names of the circuits of a home: the ones <code>add_circuit</code> defined, then the
   * ones its devices name.
   */
  public static List<String> getCircuitNames(Home home) {
    List<String> names = new ArrayList<String>();
    String text = home.getProperty(AssistantDeviceCommands.CIRCUITS_PROPERTY);
    if (text != null) {
      try {
        Object parsed = JSONParser.parse(text);
        if (parsed instanceof List) {
          for (Object circuit : (List<?>)parsed) {
            if (circuit instanceof Map && ((Map<?, ?>)circuit).get("name") != null) {
              names.add(String.valueOf(((Map<?, ?>)circuit).get("name")));
            }
          }
        }
      } catch (RuntimeException ex) {
        // No circuit
      }
    }
    for (HomePieceOfFurniture device : getDevices(home)) {
      String circuit = getCircuit(device);
      if (circuit != null && !names.contains(circuit)) {
        names.add(circuit);
      }
    }
    return names;
  }

  /**
   * A type of device, for a palette.
   */
  public static final class DeviceType {
    public final String  name;
    public final String  label;
    /** electrical, plumbing or hvac. */
    public final String  category;
    /** As <code>electrical.power</code>. */
    public final String  system;
    /** wall, ceiling or floor. */
    public final String  mount;
    /** The default height of its center on a wall, or NaN. */
    public final float   height;
    public final boolean plate;
    public final boolean switchStyles;

    private DeviceType(AssistantSymbols.Type type) {
      this.name = type.name;
      this.label = type.label;
      this.category = type.category;
      this.system = AssistantDevices.getSystem(type);
      this.mount = type.mount == AssistantSymbols.WALL ? "wall" : type.mount == AssistantSymbols.CEILING ? "ceiling" : "floor";
      this.height = type.mount == AssistantSymbols.WALL ? type.height : Float.NaN;
      this.plate = AssistantDevices.hasPlate(type);
      this.switchStyles = AssistantDevices.isSwitch(type);
    }

    @Override
    public String toString() {
      return this.label;
    }
  }

  /**
   * Returns the types of devices, sorted by system.
   */
  public static List<DeviceType> getDeviceTypes() {
    List<DeviceType> types = new ArrayList<DeviceType>();
    for (String system : AssistantDevices.SYSTEMS) {
      for (AssistantSymbols.Type type : AssistantSymbols.getTypes()) {
        if (system.equals(AssistantDevices.getSystem(type))) {
          types.add(new DeviceType(type));
        }
      }
    }
    return types;
  }

  public static List<String> getPlates() {
    return AssistantDevices.PLATES;
  }

  public static List<String> getSwitchStyles() {
    return AssistantDevices.SWITCH_STYLES;
  }

  /**
   * Returns the picture that draws a type of device in a plan, or <code>null</code>.
   */
  public static Content createPlanIcon(String typeName, String style) {
    AssistantSymbols.Type type = AssistantSymbols.getType(typeName);
    try {
      return type != null ? AssistantSymbols.createPlanIcon(type, style) : null;
    } catch (IOException ex) {
      return null;
    }
  }

  /**
   * Returns a piece with the 3D model of a type of device, as add_device builds it with a white
   * plate, to draw a picture of it. It belongs to no home. <code>null</code> if it can't be built.
   */
  public static HomePieceOfFurniture createPreviewPiece(String typeName) {
    AssistantSymbols.Type type = AssistantSymbols.getType(typeName);
    if (type == null) {
      return null;
    }
    try {
      List<Map<String, Object>> parts = AssistantDevices.getParts(type, new AssistantDevices.Options(null, null, 1, false));
      if (parts == null) {
        parts = AssistantSymbols.getParts(type);
      }
      AssistantGeneratedModel model = AssistantFurnitureBuilder.build(parts, new ArrayList<String>());
      HomePieceOfFurniture piece = new HomePieceOfFurniture(new com.eteks.sweethome3d.model.CatalogPieceOfFurniture(
          type.label, model.getIcon(), model.getModel(), model.getWidth(), model.getDepth(), model.getHeight(), 0, true,
          null, null, null, 0, null, null, (float)Math.PI / 8, -(float)Math.PI / 16, 1, true));
      piece.setX(0);
      piece.setY(0);
      piece.setElevation(0);
      return piece;
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns {width, depth} of the drawing of a type of device in a plan.
   */
  public static float [] getPlanSize(String typeName) {
    AssistantSymbols.Type type = AssistantSymbols.getType(typeName);
    return type != null ? new float [] {type.width, type.depth} : new float [] {16, 12};
  }

  // ---- Runs: what the views that draw and edit them need ----

  /**
   * Returns the systems a run may belong to, as <code>lowvoltage.data</code>.
   */
  public static List<String> getRunSystems() {
    List<String> systems = new ArrayList<String>();
    for (String system : AssistantDevices.SYSTEMS) {
      if (!system.equals("electrical.panels") && !system.equals("hvac.equipment") && !system.equals(AssistantDevices.OLD_LOW_VOLTAGE)) {
        systems.add(system);
      }
    }
    return systems;
  }

  /**
   * Returns the usual sizes of the runs of a system, the one a run gets by default first.
   */
  public static List<String> getRunSizes(String system) {
    return AssistantDevices.getRunSizes(system);
  }

  /**
   * Returns what a trade or a layer is called, as "Low voltage: data" for <code>lowvoltage.data</code>.
   */
  public static String getLayerLabel(String layer) {
    if (layer == null) {
      return "";
    }
    int dot = layer.indexOf('.');
    String trade = dot > 0 ? layer.substring(0, dot) : layer;
    String label = "hvac".equals(trade) ? "HVAC" : "lowvoltage".equals(trade) ? "Low voltage"
        : Character.toUpperCase(trade.charAt(0)) + trade.substring(1);
    if (dot > 0) {
      String name = layer.substring(dot + 1);
      label += ": " + ("dwv".equals(name) ? "drain, waste and vent" : "low_voltage".equals(name) ? "low voltage (older homes)"
          : "coax".equals(name) ? "coax and TV" : name.replace('_', ' '));
    }
    return label;
  }

  /**
   * Returns where the runs of a system usually go: <code>ceiling</code> or <code>floor</code>.
   */
  public static String getRunPlace(String system) {
    return system != null && system.startsWith("plumbing") ? "floor" : "ceiling";
  }

  /**
   * Returns the height above the floor of a level of a run drawn over its ceiling or in its floor.
   * @param place <code>ceiling</code> or <code>floor</code>
   */
  public static double getRunHeight(Home home, Level level, String place) {
    if ("floor".equals(place)) {
      return -10;
    }
    return (level != null && level.getHeight() > 0 ? level.getHeight() : home.getWallHeight()) + 10;
  }

  /**
   * What a run is: its system, its size, its ends and its points.
   */
  public static final class Run {
    public String  system;
    public String  size;
    /** hot or cold for a supply line, otherwise <code>null</code>. */
    public String  temperature;
    /** as_built, proposed or assumed. */
    public String  status;
    public String  circuit;
    /** The devices its ends are attached to, or <code>null</code>. */
    public HomePieceOfFurniture from;
    public HomePieceOfFurniture to;
    /** Its length in cm, along its way. */
    public double  length;
    /** Its points {x, y, height above the floor of its level}. */
    public double [][] points;
    /** <code>true</code> if it stays where it is when a device moves. */
    public boolean fixed;
  }

  /**
   * Returns what a piece that is a run tells about it, or <code>null</code> if it isn't one.
   */
  public static Run getRun(Home home, HomePieceOfFurniture piece) {
    Map<?, ?> map = AssistantDeviceCommands.getRun(piece);
    if (map == null) {
      return null;
    }
    Run run = new Run();
    run.system = map.get("system") != null ? map.get("system").toString() : null;
    run.size = map.get("size") != null ? map.get("size").toString() : null;
    run.temperature = map.get("temperature") != null ? map.get("temperature").toString() : null;
    run.status = map.get("status") != null ? map.get("status").toString() : "assumed";
    run.circuit = map.get("circuit") != null ? map.get("circuit").toString() : null;
    run.length = map.get("length") instanceof Number ? ((Number)map.get("length")).doubleValue() : 0;
    run.fixed = Boolean.TRUE.equals(map.get(AssistantRunCommands.FIXED_KEY)) || !"assumed".equals(run.status);
    List<double []> points = AssistantDeviceCommands.getRunPoints(map);
    run.points = points.toArray(new double [points.size()][]);
    if (home != null && (map.get("from") != null || map.get("to") != null)) {
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
      collect(home.getFurniture(), pieces);
      for (HomePieceOfFurniture other : pieces) {
        if (other.getId().equals(map.get("from"))) {
          run.from = other;
        }
        if (other.getId().equals(map.get("to"))) {
          run.to = other;
        }
      }
    }
    return run;
  }

  /**
   * Returns the segment of a run the closest to a point of the plan as {index of the point it starts
   * from, distance to the point, x and y of the closest point of the segment}, or <code>null</code>.
   */
  public static double [] getClosestRunSegment(HomePieceOfFurniture piece, double x, double y) {
    float [][] points = getRunPoints(piece);
    if (points == null || points.length < 2) {
      return null;
    }
    double [] closest = null;
    for (int i = 1; i < points.length; i++) {
      double dx = points [i][0] - points [i - 1][0];
      double dy = points [i][1] - points [i - 1][1];
      double lengthSquare = dx * dx + dy * dy;
      double t = lengthSquare > 0 ? Math.max(0, Math.min(1, ((x - points [i - 1][0]) * dx + (y - points [i - 1][1]) * dy) / lengthSquare)) : 0;
      double closestX = points [i - 1][0] + t * dx;
      double closestY = points [i - 1][1] + t * dy;
      double distance = Math.hypot(closestX - x, closestY - y);
      if (closest == null || distance < closest [1]) {
        closest = new double [] {i - 1, distance, closestX, closestY};
      }
    }
    return closest;
  }

  /**
   * Returns <code>true</code> if a point of the plan is on the line of a run, at <code>margin</code> cm at most:
   * a run is picked by its line, not by the box around it.
   */
  public static boolean isRunAt(HomePieceOfFurniture piece, double x, double y, double margin) {
    double [] segment = getClosestRunSegment(piece, x, y);
    return segment != null && segment [1] <= margin;
  }

  /**
   * Returns the run of a level whose line is the closest to a point of the plan, at <code>margin</code> cm
   * at most, among the ones the plan shows, or <code>null</code>.
   */
  public static HomePieceOfFurniture getRunAt(Home home, Level level, double x, double y, double margin) {
    String preset = getPreset(home.getProperty(PRESET_PROPERTY));
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(home.getFurniture(), pieces);
    HomePieceOfFurniture closest = null;
    double closestDistance = margin;
    for (HomePieceOfFurniture piece : pieces) {
      if (isRun(piece) && piece.isVisible() && piece.isAtLevel(level) && isRunShown(piece, preset)
          && !isLayerHidden(home, piece, true)) {
        double [] segment = getClosestRunSegment(piece, x, y);
        if (segment != null && segment [1] <= closestDistance) {
          closestDistance = segment [1];
          closest = piece;
        }
      }
    }
    return closest;
  }

  /**
   * Returns the run the closest to a ray of a 3D view among the ones it shows, or <code>null</code>: a
   * cable is too thin to be clicked, so it is picked a few pixels around it.
   * @param origin      where the ray starts: {x, y} as in the plan and its height above the ground
   * @param direction   the direction of the ray, along the same axes
   * @param tolerance   the tangent of the largest angle between the ray and a point of a run that is picked
   * @param maxDistance how far along the ray a run is still picked, where something hides what is behind
   */
  public static HomePieceOfFurniture getRunOnRay(Home home, double [] origin, double [] direction, double tolerance,
                                                 double maxDistance) {
    double length = Math.sqrt(direction [0] * direction [0] + direction [1] * direction [1] + direction [2] * direction [2]);
    if (!(length > 0)) {
      return null;
    }
    double [] u = {direction [0] / length, direction [1] / length, direction [2] / length};
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(home.getFurniture(), pieces);
    HomePieceOfFurniture closest = null;
    double closestAngle = Double.MAX_VALUE;
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = isRun(piece) && piece.isVisible() ? AssistantDeviceCommands.getRun(piece) : null;
      Level level = piece.getLevel();
      if (run == null || level != null && !level.isViewableAndVisible() || isLayerHidden(home, piece, false)) {
        continue;
      }
      List<double []> points = AssistantDeviceCommands.getRunPoints(run);
      double elevation = level != null ? level.getElevation() : 0;
      for (int i = 1; i < points.size(); i++) {
        double [] a = {points.get(i - 1) [0], points.get(i - 1) [1], points.get(i - 1) [2] + elevation};
        double [] v = {points.get(i) [0] - a [0], points.get(i) [1] - a [1], points.get(i) [2] + elevation - a [2]};
        double [] w = {origin [0] - a [0], origin [1] - a [1], origin [2] - a [2]};
        // The points of the ray and of the segment the closest to each other
        double b = u [0] * v [0] + u [1] * v [1] + u [2] * v [2];
        double c = v [0] * v [0] + v [1] * v [1] + v [2] * v [2];
        double d = u [0] * w [0] + u [1] * w [1] + u [2] * w [2];
        double e = v [0] * w [0] + v [1] * w [1] + v [2] * w [2];
        double denominator = c - b * b;
        double s = denominator > 1E-9 ? (e - b * d) / denominator : 0;
        s = Math.max(0, Math.min(1, s));
        double t = b * s - d;
        if (t < 0) {
          t = 0;
          s = c > 0 ? Math.max(0, Math.min(1, e / c)) : 0;
        }
        double distance = Math.sqrt(Math.pow(w [0] + t * u [0] - s * v [0], 2) + Math.pow(w [1] + t * u [1] - s * v [1], 2)
            + Math.pow(w [2] + t * u [2] - s * v [2], 2));
        if (t > 1 && t <= maxDistance && distance <= tolerance * t + 1 && distance / t < closestAngle) {
          closestAngle = distance / t;
          closest = piece;
        }
      }
    }
    return closest;
  }

  /**
   * Returns the point {x, y, height above the floor} where a run of a system meets a device: in the
   * wall behind it, at the height of its center.
   */
  public static double [] getRunAnchor(Home home, HomePieceOfFurniture device, String system) {
    return AssistantDeviceCommands.getAnchor(home, device, system);
  }

  /**
   * Returns the device of a level under a point of the plan, or the closest one at <code>margin</code> cm
   * at most from it, among the ones the plan shows, or <code>null</code>.
   */
  public static HomePieceOfFurniture getDeviceAt(Home home, Level level, double x, double y, double margin) {
    String preset = getPreset(home.getProperty(PRESET_PROPERTY));
    HomePieceOfFurniture closest = null;
    double closestDistance = Double.MAX_VALUE;
    for (HomePieceOfFurniture device : getDevices(home)) {
      if (device.isVisible() && device.isAtLevel(level) && isShown(device, preset) && !isLayerHidden(home, device, true)) {
        double distance = Math.hypot(device.getX() - x, device.getY() - y);
        if ((distance <= margin || device.containsPoint((float)x, (float)y, (float)Math.min(margin, 4))) && distance < closestDistance) {
          closestDistance = distance;
          closest = device;
        }
      }
    }
    return closest;
  }

  /**
   * Returns the point {x, y} of the center line of the straight wall of a level the closest to a point of
   * the plan, at <code>margin</code> cm at most from its faces, or <code>null</code>: a cable follows its wall.
   */
  public static double [] getPointInWall(Home home, Level level, double x, double y, double margin) {
    double [] closest = null;
    double closestDistance = Double.MAX_VALUE;
    for (Wall wall : home.getWalls()) {
      if (wall.isAtLevel(level) && HomeQuantities.isStraight(wall) && wall.getLength() >= 1) {
        double length = wall.getLength();
        double dx = (wall.getXEnd() - wall.getXStart()) / length;
        double dy = (wall.getYEnd() - wall.getYStart()) / length;
        double along = Math.max(0, Math.min(length, (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy));
        double pointX = wall.getXStart() + dx * along;
        double pointY = wall.getYStart() + dy * along;
        double distance = Math.hypot(pointX - x, pointY - y);
        if (distance <= wall.getThickness() / 2 + margin && distance < closestDistance) {
          closestDistance = distance;
          closest = new double [] {pointX, pointY};
        }
      }
    }
    return closest;
  }

  /**
   * Where a device goes on a wall.
   */
  public static final class Place {
    public Wall    wall;
    /** <code>true</code> at the left of the wall seen from its start to its end. */
    public boolean left;
    /** The distance from the start of the wall. */
    public double  offset;
    public double  x;
    public double  y;
    public double  angle;
    public double  fromEnd;
    /** The door or the window the closest along the wall, with the distance from its casing, or <code>null</code>. */
    public HomePieceOfFurniture opening;
    public double  fromCasing;
    /** <code>true</code> if the device was brought to the latch side of a door. */
    public boolean atLatch;
    /** <code>true</code> if the device stands in the opening of a door or of a window. */
    public boolean inOpening;
  }

  /**
   * Returns the place on the closest wall of a level of a device of a type brought near a point, or
   * <code>null</code> if no straight wall is closer than <code>maxDistance</code> cm from its faces.
   * A switch near a door snaps to the latch side of the door, 15 cm from its casing.
   */
  public static Place getPlaceOnWall(Home home, Level level, String typeName, float x, float y, float maxDistance) {
    AssistantSymbols.Type type = AssistantSymbols.getType(typeName);
    if (type == null) {
      return null;
    }
    Wall closest = null;
    double closestDistance = Double.MAX_VALUE;
    for (Wall wall : home.getWalls()) {
      if (wall.isAtLevel(level) && HomeQuantities.isStraight(wall) && wall.getLength() >= 1) {
        double distance = java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(), x, y)
            - wall.getThickness() / 2;
        if (distance < closestDistance && distance <= maxDistance) {
          closestDistance = distance;
          closest = wall;
        }
      }
    }
    if (closest == null) {
      return null;
    }
    Place place = new Place();
    place.wall = closest;
    double length = closest.getLength();
    double dx = (closest.getXEnd() - closest.getXStart()) / length;
    double dy = (closest.getYEnd() - closest.getYStart()) / length;
    place.offset = Math.max(0, Math.min(length, (x - closest.getXStart()) * dx + (y - closest.getYStart()) * dy));
    place.left = (x - closest.getXStart()) * dy - (y - closest.getYStart()) * dx > 0;
    place.offset = Math.rint(place.offset);
    // The doors and the windows of the wall
    double height = type.height;
    place.fromCasing = Double.MAX_VALUE;
    for (HomePieceOfFurniture piece : home.getFurniture()) {
      if (!piece.isDoorOrWindow() || !piece.isAtLevel(level)
          || java.awt.geom.Line2D.ptSegDist(closest.getXStart(), closest.getYStart(), closest.getXEnd(), closest.getYEnd(),
                 piece.getX(), piece.getY()) > closest.getThickness() / 2 + piece.getDepth() / 2 + 3) {
        continue;
      }
      double center = (piece.getX() - closest.getXStart()) * dx + (piece.getY() - closest.getYStart()) * dy;
      double start = center - piece.getWidth() / 2;
      double end = center + piece.getWidth() / 2;
      boolean door = AssistantScheduleCommands.isDoor(piece);
      if (door && AssistantDevices.isSwitch(type)) {
        double [] beside = AssistantDeviceCommands.getPlaceBesideDoor(closest, piece, 15, 0, length);
        if (beside != null && Math.abs(beside [0] - place.offset) < 30) {
          place.offset = beside [0];
          place.atLatch = beside [1] > 0;
        }
      }
      boolean atHeight = piece.getElevation() < height + 10 && piece.getElevation() + piece.getHeight() > height - 10;
      if (place.offset > start && place.offset < end && atHeight && type.mount == AssistantSymbols.WALL) {
        place.inOpening = true;
        place.opening = piece;
        place.fromCasing = 0;
      } else if (!place.inOpening) {
        double distance = place.offset <= start ? start - place.offset : place.offset - end;
        if (distance >= 0 && distance < place.fromCasing) {
          place.fromCasing = distance;
          place.opening = piece;
        }
      }
    }
    if (place.opening == null) {
      place.fromCasing = Double.NaN;
    }
    place.fromEnd = length - place.offset;
    double [] wallPlace = AssistantDeviceCommands.getPlaceOnWall(closest, place.offset, place.left, type.depth);
    place.x = wallPlace [0];
    place.y = wallPlace [1];
    place.angle = wallPlace [2];
    return place;
  }
}

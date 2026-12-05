/*
 * HomeToolsMenus.java 13 Nov 2026
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package com.eteks.sweethome3d.swing;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Polyline;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeFurnitureStates;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.View;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * The menu items that run by hand what the design assistant and the MCP server do with
 * commands: garden, symbols, schedules, furnishing a room, the sun, doors, measures.
 * Each one builds a command from the selection and a few choices, and runs it as one
 * change that Edit &gt; Undo reverts.
 * @author Sweet Home 3D
 */
public class HomeToolsMenus {
  private static final String [] SYMBOL_TYPES = {"outlet", "double_outlet", "switch", "three_way_switch",
      "ceiling_light", "wall_light", "fan", "smoke_detector", "thermostat", "data", "tv", "panel",
      "sink", "toilet_rough", "shower_drain", "hose_bib", "water_heater", "floor_drain",
      "ceiling_register", "return_grille", "ceiling_return", "air_handler", "furnace", "condenser", "attic_ladder",
      "junction_box", "media_panel", "patch_panel", "network_switch", "router", "access_point", "phone", "demarc", "fiber", "ont",
      "keypad", "motion_sensor", "contact", "camera", "ceiling_camera", "speaker", "ceiling_speaker", "volume_control",
      "doorbell", "chime"};
  private static final String [] ROOM_TYPES = {"(guessed from the name of the room)", "bedroom", "living_room",
      "dining_room", "kitchen", "office", "bathroom", "kids_room", "entry"};

  private final JComponent               parent;
  private final Home                     home;
  private final HomeController           controller;
  private final UserPreferences          preferences;
  private final AssistantCommandExecutor executor;

  public HomeToolsMenus(JComponent parent, Home home, UserPreferences preferences, HomeController controller) {
    this.parent = parent;
    this.home = home;
    this.controller = controller;
    this.preferences = preferences;
    this.executor = new AssistantCommandExecutor(home, preferences, controller);
    this.executor.setModelSizeProvider(new AssistantModelSizeProvider());
    this.executor.setModelInspector(new AssistantModelInspector());
  }

  // ---- Running commands ----

  private static Map<String, Object> command(String action, Object... fields) {
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", action);
    for (int i = 0; i + 1 < fields.length; i += 2) {
      if (fields [i + 1] != null) {
        command.put((String)fields [i], fields [i + 1]);
      }
    }
    return command;
  }

  /**
   * Runs commands as one change and returns what they answer.
   */
  private String runCommands(Map<String, Object>... commands) {
    HomeItemIds.ensureIds(this.home);
    Map<String, Object> request = new LinkedHashMap<String, Object>();
    request.put("commands", new ArrayList<Object>(Arrays.asList(commands)));
    String summary = this.executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
    return summary != null ? summary : "Nothing was changed.";
  }

  private void showMessage(String title, String text) {
    // What is written for the assistant isn't for the user: the sentence about Undo, the tally, the ids created
    StringBuilder message = new StringBuilder();
    for (String line : text.replace(" Use Edit > Undo to revert.", "").split("\n")) {
      if (!line.startsWith("Applied changes:") && !line.startsWith("Ids of what was created:")
          && line.trim().length() > 0) {
        message.append(message.length() > 0 ? "\n" : "").append(line);
      }
    }
    text = message.length() > 0 ? message.toString() : "Done.";
    if (text.length() < 900 && text.split("\n").length <= 6) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent), "<html><body style='width: 420px'>"
          + text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>") + "</body></html>",
          title, JOptionPane.INFORMATION_MESSAGE);
    } else {
      showText(title, text, null);
    }
  }

  /**
   * Shows a long answer, with a button that writes the schedule <code>csvType</code> in a file if it isn't <code>null</code>.
   */
  private void showText(final String title, String text, final String csvType) {
    final JTextArea area = new JTextArea(text.replace(" Use Edit > Undo to revert.", "").trim(), 22, 96);
    area.setEditable(false);
    area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, area.getFont().getSize()));
    area.setCaretPosition(0);
    JPanel panel = new JPanel(new BorderLayout(0, 6));
    panel.add(new JScrollPane(area), BorderLayout.CENTER);
    if (csvType != null) {
      JButton exportButton = new JButton("Export as CSV...");
      exportButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            File file = chooseFile(title, ".csv");
            if (file != null) {
              showMessage(title, runCommands(command("export_schedule", "type", csvType, "path", file.getPath(), "replace", Boolean.TRUE)));
            }
          }
        });
      JPanel south = new JPanel(new BorderLayout());
      south.add(exportButton, BorderLayout.WEST);
      panel.add(south, BorderLayout.SOUTH);
    }
    JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent), panel, title, JOptionPane.PLAIN_MESSAGE);
  }

  private File chooseFile(String title, String extension) {
    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle(title);
    if (this.home.getName() != null) {
      File homeFile = new File(this.home.getName());
      chooser.setSelectedFile(new File(homeFile.getParentFile(),
          homeFile.getName().replaceFirst("\\.[^.]*$", "") + extension));
    }
    if (chooser.showSaveDialog(SwingUtilities.getRootPane(this.parent)) != JFileChooser.APPROVE_OPTION) {
      return null;
    }
    File file = chooser.getSelectedFile();
    if (!file.getName().toLowerCase().endsWith(extension)) {
      file = new File(file.getPath() + extension);
    }
    if (file.exists() && JOptionPane.showConfirmDialog(SwingUtilities.getRootPane(this.parent),
        file.getName() + " exists. Replace it?", title, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
      return null;
    }
    return file;
  }

  private boolean confirm(String title, JComponent form) {
    return JOptionPane.showConfirmDialog(SwingUtilities.getRootPane(this.parent), form, title,
        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
  }

  private static JPanel form(Object... labelsAndFields) {
    JPanel panel = new JPanel(new GridLayout(0, 2, 8, 6));
    for (int i = 0; i + 1 < labelsAndFields.length; i += 2) {
      panel.add(labelsAndFields [i] instanceof JComponent ? (JComponent)labelsAndFields [i] : new JLabel((String)labelsAndFields [i]));
      panel.add((JComponent)labelsAndFields [i + 1]);
    }
    return panel;
  }

  private static Double number(JTextField field, double minimum, double maximum) {
    try {
      double value = Double.parseDouble(field.getText().trim().replace(',', '.'));
      return value >= minimum && value <= maximum ? Double.valueOf(value) : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private JMenuItem item(String name, String toolTip, Runnable action) {
    JMenuItem item = item(name, action);
    item.setToolTipText(toolTip);
    return item;
  }

  private JMenuItem item(String name, final Runnable action) {
    return new JMenuItem(new AbstractAction(name) {
        public void actionPerformed(ActionEvent ev) {
          action.run();
        }
      });
  }

  // ---- Selection ----

  private <T> List<T> getSelected(Class<T> type) {
    List<T> items = new ArrayList<T>();
    for (Selectable item : this.home.getSelectedItems()) {
      if (type.isInstance(item)) {
        items.add(type.cast(item));
      }
    }
    return items;
  }

  private List<String> getIds(List<?> items) {
    HomeItemIds.ensureIds(this.home);
    List<String> ids = new ArrayList<String>();
    for (Object item : items) {
      String id = HomeItemIds.getId(item);
      if (id != null) {
        ids.add(id);
      }
    }
    return ids;
  }

  private static List<Object> toList(float [][] points) {
    List<Object> list = new ArrayList<Object>();
    for (float [] point : points) {
      list.add(Arrays.asList(new Object [] {Double.valueOf(point [0]), Double.valueOf(point [1])}));
    }
    return list;
  }

  // ---- Garden ----

  /**
   * Returns the menu that builds fences, hedges, paths and planting beds along the selected line.
   */
  public JMenu createGardenMenu() {
    JMenu menu = new JMenu("Garden");
    menu.add(item("Fence along the selected line...", new Runnable() {
        public void run() {
          addGardenPiece("add_fence", "Fence");
        }
      }));
    menu.add(item("Hedge along the selected line...", new Runnable() {
        public void run() {
          addGardenPiece("add_hedge", "Hedge");
        }
      }));
    menu.add(item("Path along the selected line...", new Runnable() {
        public void run() {
          addGardenPiece("add_path", "Path");
        }
      }));
    menu.add(item("Planting bed in the selected line or room...", new Runnable() {
        public void run() {
          addGardenPiece("add_planting_bed", "Planting bed");
        }
      }));
    return menu;
  }

  private void addGardenPiece(String action, String title) {
    List<Polyline> lines = getSelected(Polyline.class);
    List<Room> rooms = getSelected(Room.class);
    boolean bed = "add_planting_bed".equals(action);
    if (lines.size() + (bed ? rooms.size() : 0) != 1) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent),
          "<html>Draw a line where the " + title.toLowerCase() + " goes with <b>Plan &gt; Create polylines</b>"
          + (bed ? " (around the bed), or a room," : ",") + "<br>select it, then choose this item again.</html>",
          title, JOptionPane.INFORMATION_MESSAGE);
      return;
    }
    final Polyline line = lines.isEmpty() ? null : lines.get(0);
    float [][] points = line != null ? line.getPoints() : rooms.get(0).getPoints();
    if (points.length < (bed ? 3 : 2)) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent),
          bed ? "A planting bed needs a line of 3 points at least." : "The line needs 2 points at least.");
      return;
    }
    JCheckBox deleteLineCheckBox = new JCheckBox("Delete the line it is built from", true);
    Map<String, Object> command = command(action, "points", toList(points));
    if (line != null && line.isClosedPath() && !bed) {
      command.put("closed", Boolean.TRUE);
    }
    if ("add_fence".equals(action)) {
      final String [][] styles = com.eteks.sweethome3d.viewcontroller.HomeAssistantContext.getFenceStyles();
      String [] styleNames = new String [styles.length];
      int picket = 0;
      for (int i = 0; i < styles.length; i++) {
        styleNames [i] = styles [i][0];
        if (styles [i][0].equals("picket")) {
          picket = i;
        }
      }
      final JComboBox styleComboBox = new JComboBox(styleNames);
      styleComboBox.setMaximumRowCount(20);
      final JTextField heightField = new JTextField(styles [picket][3], 6);
      final JTextField spacingField = new JTextField(styles [picket][4], 6);
      final JLabel styleLabel = new JLabel(styles [picket][1] + ": " + styles [picket][2]);
      styleComboBox.setSelectedIndex(picket);
      // Each style comes with its usual sizes
      styleComboBox.addActionListener(new java.awt.event.ActionListener() {
          public void actionPerformed(java.awt.event.ActionEvent ev) {
            String [] style = styles [Math.max(0, styleComboBox.getSelectedIndex())];
            heightField.setText(style [3]);
            spacingField.setText(style [4]);
            String description = style [1] + ": " + style [2];
            styleLabel.setText(description.length() > 90 ? description.substring(0, 88) + "..." : description);
          }
        });
      if (!confirm(title, form("Style", styleComboBox, "", styleLabel, "Height (cm)", heightField,
          "Distance between posts (cm)", spacingField, deleteLineCheckBox, new JLabel()))) {
        return;
      }
      command.put("style", styleComboBox.getSelectedItem());
      command.put("height", number(heightField, 5, 800));
      command.put("post_spacing", number(spacingField, 20, 1500));
    } else if ("add_hedge".equals(action)) {
      JTextField heightField = new JTextField("150", 6);
      JTextField widthField = new JTextField("60", 6);
      if (!confirm(title, form("Height (cm)", heightField, "Width (cm)", widthField, deleteLineCheckBox, new JLabel()))) {
        return;
      }
      command.put("height", number(heightField, 20, 600));
      command.put("width", number(widthField, 10, 400));
    } else if ("add_path".equals(action)) {
      JTextField widthField = new JTextField("100", 6);
      JCheckBox stonesCheckBox = new JCheckBox("Stepping stones");
      JCheckBox edgingCheckBox = new JCheckBox("Edging");
      if (!confirm(title, form("Width (cm)", widthField, stonesCheckBox, edgingCheckBox, deleteLineCheckBox, new JLabel()))) {
        return;
      }
      command.put("width", number(widthField, 20, 1000));
      if (stonesCheckBox.isSelected()) {
        command.put("stepping_stones", new LinkedHashMap<String, Object>());
      }
      if (edgingCheckBox.isSelected()) {
        command.put("edging", Boolean.TRUE);
      }
    } else {
      JCheckBox borderCheckBox = new JCheckBox("Edging around it", true);
      if (line == null) {
        deleteLineCheckBox.setSelected(false);
        deleteLineCheckBox.setEnabled(false);
      }
      if (!confirm(title, form(borderCheckBox, new JLabel(), deleteLineCheckBox, new JLabel()))) {
        return;
      }
      if (borderCheckBox.isSelected()) {
        command.put("border", Boolean.TRUE);
      }
    }
    String summary;
    if (line != null && deleteLineCheckBox.isSelected()) {
      summary = runCommands(command, command("delete", "ids", getIds(lines)));
    } else {
      summary = runCommands(command);
    }
    showMessage(title, summary);
  }

  // ---- Symbols ----

  /**
   * Returns the menu that adds electrical and plumbing symbols.
   */
  public JMenu createSymbolsMenu() {
    final JMenu menu = new JMenu("Building systems");
    // The devices
    menu.add(item("Device palette...", "Outlets, switches, lights, plumbing and registers to place on the walls with a click", new Runnable() {
        public void run() {
          showPalette();
        }
      }));
    menu.add(item("Add a symbol...", "A device on the selected wall at a distance from its start, or in the selected room", new Runnable() {
        public void run() {
          addSymbol();
        }
      }));
    menu.add(createWallElevationItem());
    menu.add(item("Outlets along the walls of the selected rooms...", "Outlets at a regular distance, leaving the doors free", new Runnable() {
        public void run() {
          addOutlets();
        }
      }));
    menu.add(item("Rough-in of the selected rooms...", "Shows the devices the usual rules would place in the rooms, then places them", new Runnable() {
        public void run() {
          layoutRooms();
        }
      }));
    menu.add(item("Connect the selected switches and lights", "The selected switches turn the selected lights on", new Runnable() {
        public void run() {
          connectSelection();
        }
      }));
    menu.add(item("Device properties...", "Place, cover plate, circuit, load and notes of the selected devices; a double click on a device shows them too",
        new Runnable() {
          public void run() {
            showDeviceProperties(getSelected(HomePieceOfFurniture.class));
          }
        }));
    menu.addSeparator();
    // The cables, the pipes and the ducts
    menu.add(item("Draw a run...", "A cable, a pipe or a duct drawn point by point in the plan", new Runnable() {
        public void run() {
          // A cable, a pipe or a duct drawn point by point in the plan
          showPalette();
          palette.showRuns();
        }
      }));
    installRunEditor();
    menu.add(item("Route the circuit of the selected device", "Joins the devices of its circuit by cables from its panel, along the walls", new Runnable() {
        public void run() {
          for (HomePieceOfFurniture piece : getSelected(HomePieceOfFurniture.class)) {
            if (HomeSystems.getCircuit(piece) != null) {
              showMessage("Route a circuit", runCommands(command("route_circuit", "circuit", HomeSystems.getCircuit(piece))));
              return;
            }
          }
          JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), "Select a device that has a circuit first.");
        }
      }));
    // The studs of the walls: drawn in the plan, the form of the selected walls and the tool of the plan
    WallStudsMenu.addItems(menu, this.parent, this.home, this.controller, new SystemsPalette.CommandRunner() {
        public String run(Map<String, Object> command) {
          return runCommands(command);
        }
      });
    menu.addSeparator();
    // The circuits and the panels
    menu.add(item("Circuits and panels...", "The directory of each panel: its breakers, their circuits, their devices and their loads", new Runnable() {
        public void run() {
          showCircuitDirectory(null);
        }
      }));
    final JMenuItem highlightItem = item("Highlight the circuit of the selected device",
        "Keeps the colors of the devices and of the cables of its circuit and dims the other systems in the plan; Escape ends it", new Runnable() {
          public void run() {
            highlightSelectedCircuit();
          }
        });
    menu.add(highlightItem);
    menu.addSeparator();
    // What the plan shows of the systems
    final JMenu presetMenu = new JMenu("Plan preset");
    presetMenu.setToolTipText("The plan of one trade over faded furniture, or a plan without devices");
    final String [] presets = {null, "architectural", "electrical", "lowvoltage", "plumbing", "hvac", "everything"};
    final String [] presetNames = {"Plan as usual", "Architectural: no device", "Electrical plan", "Low voltage plan",
                                   "Plumbing plan", "HVAC plan", "Every system"};
    final javax.swing.JRadioButtonMenuItem [] presetItems = new javax.swing.JRadioButtonMenuItem [presets.length];
    javax.swing.ButtonGroup group = new javax.swing.ButtonGroup();
    for (int i = 0; i < presets.length; i++) {
      final String preset = presets [i];
      presetItems [i] = new javax.swing.JRadioButtonMenuItem(new AbstractAction(presetNames [i]) {
          public void actionPerformed(ActionEvent ev) {
            runCommands(command("set_plan_preset", "preset", preset != null ? preset : "none"));
          }
        });
      group.add(presetItems [i]);
      presetMenu.add(presetItems [i]);
    }
    menu.add(presetMenu);
    final javax.swing.JCheckBoxMenuItem legendItem = new javax.swing.JCheckBoxMenuItem("Legend of the devices in the plan");
    legendItem.setToolTipText("Draws at the right of the plan the symbols and the lines it shows, with their count");
    legendItem.addActionListener(new java.awt.event.ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          runCommands(command("set_plan_preset", "legend", Boolean.valueOf(legendItem.isSelected())));
        }
      });
    menu.add(legendItem);
    final javax.swing.JCheckBoxMenuItem lockItem = new javax.swing.JCheckBoxMenuItem("Lock the devices and the runs");
    lockItem.setToolTipText("Keeps the pointer from moving the devices and the runs");
    lockItem.addActionListener(new java.awt.event.ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          runCommands(command("set_plan_preset", "lock", Boolean.valueOf(lockItem.isSelected())));
        }
      });
    menu.add(lockItem);
    final javax.swing.JCheckBoxMenuItem xrayItem = new javax.swing.JCheckBoxMenuItem("X-ray walls in the 3D view");
    xrayItem.setToolTipText("Shows the cables, the pipes and the ducts through the walls of the 3D view");
    xrayItem.addActionListener(new java.awt.event.ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          // The walls seen through, to show the cables, the pipes and the ducts inside them
          home.getEnvironment().setWallsAlpha(xrayItem.isSelected() ? 0.75f : 0);
        }
      });
    menu.add(xrayItem);
    menu.addMenuListener(new javax.swing.event.MenuListener() {
        public void menuSelected(javax.swing.event.MenuEvent ev) {
          xrayItem.setSelected(home.getEnvironment().getWallsAlpha() > 0);
          boolean locked = false;
          for (HomePieceOfFurniture device : HomeSystems.getDevices(home)) {
            locked |= !device.isMovable();
          }
          lockItem.setSelected(locked);
          String preset = HomeSystems.getPreset(home.getProperty(HomeSystems.PRESET_PROPERTY));
          for (int i = 0; i < presets.length; i++) {
            presetItems [i].setSelected(preset == null ? presets [i] == null : preset.equals(presets [i]));
          }
          legendItem.setSelected(home.getProperty(HomeSystems.LEGEND_PROPERTY) != null);
          highlightItem.setText(getPlan() != null && getPlan().getHighlightedCircuit() != null && getSelectedCircuit() == null
              ? "End the highlight of the circuit \"" + getPlan().getHighlightedCircuit() + "\""
              : "Highlight the circuit of the selected device");
        }

        public void menuDeselected(javax.swing.event.MenuEvent ev) {
        }

        public void menuCanceled(javax.swing.event.MenuEvent ev) {
        }
      });
    menu.addSeparator();
    menu.add(item("Check the systems", "Advice about the devices and the runs: a room without switch, a circuit over 80 %, a run across a door", new Runnable() {
        public void run() {
          showText("Check of the systems", runCommands(command("check_systems")), null);
        }
      }));
    menu.add(item("Panel schedule", "The breakers of each panel with their circuit, their rooms and their load", new Runnable() {
        public void run() {
          showText("Panel schedule", runCommands(command("system_schedule", "type", "panel")), "panel");
        }
      }));
    menu.add(item("Materials of the systems", "The devices to buy and the lengths of cables, pipes and ducts", new Runnable() {
        public void run() {
          showText("Materials of the systems", runCommands(command("system_schedule", "type", "materials")), "materials");
        }
      }));
    menu.add(item("Low voltage schedule", "The data, TV, security and audio devices with their cables", new Runnable() {
        public void run() {
          showText("Low voltage schedule", runCommands(command("system_schedule", "type", "low_voltage")), "low_voltage");
        }
      }));
    return menu;
  }

  private PlanRunEditor runEditor;
  private javax.swing.JDialog circuitDialog;

  /** Runs the commands of the dialog boxes of the building systems, several ones as one change. */
  private final SystemsPalette.CommandsRunner commandsRunner = new SystemsPalette.CommandsRunner() {
      public String run(Map<String, Object> command) {
        return runCommands(command);
      }

      @SuppressWarnings("unchecked")
      public String run(List<Map<String, Object>> commands) {
        return runCommands(commands.toArray(new Map [commands.size()]));
      }
    };

  private PlanComponent getPlan() {
    if (this.controller.getPlanController() == null) {
      return null;
    }
    View planView = this.controller.getPlanController().getView();
    return planView instanceof Component ? SystemsPalette.findPlanComponent((Component)planView) : null;
  }

  /**
   * Shows the properties of the devices among pieces: the place, the look, the circuit and the record
   * of one device, or what several devices share.
   */
  private void showDeviceProperties(List<HomePieceOfFurniture> pieces) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : pieces) {
      if (HomeSystems.isDevice(piece) && !HomeSystems.isRun(piece)) {
        devices.add(piece);
      }
    }
    if (devices.isEmpty()) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent),
          "Select an outlet, a switch, a light or an other device of the building systems first.");
      return;
    }
    if (DevicePropertiesPanel.showDialog(SwingUtilities.getRootPane(this.parent), this.home, this.preferences, pieces, this.commandsRunner)
        && getPlan() != null) {
      getPlan().systemsChanged();
    }
  }

  /**
   * Shows the directory of the panels, on the one of a panel if it's given.
   */
  private void showCircuitDirectory(HomePieceOfFurniture panel) {
    if (this.circuitDialog == null) {
      this.circuitDialog = CircuitDirectoryPanel.createDialog(SwingUtilities.getWindowAncestor(this.parent), this.home, getPlan(),
          this.commandsRunner, new CircuitDirectoryPanel.Host() {
            public void placePanel(Map<String, Object> options) {
              // The palette places it at a click on a wall, then the directory shows it
              showPalette();
              palette.placeOnce("panel", options, new Runnable() {
                  public void run() {
                    CircuitDirectoryPanel directory = (CircuitDirectoryPanel)circuitDialog.getContentPane();
                    directory.refresh();
                    List<HomePieceOfFurniture> panels = com.eteks.sweethome3d.viewcontroller.HomeCircuits.getPanels(home);
                    directory.setPanel(panels.get(panels.size() - 1));
                    circuitDialog.toFront();
                  }
                });
            }
          });
    }
    CircuitDirectoryPanel directory = (CircuitDirectoryPanel)this.circuitDialog.getContentPane();
    directory.refresh();
    if (panel != null) {
      directory.setPanel(panel);
    }
    this.circuitDialog.setVisible(true);
    this.circuitDialog.toFront();
  }

  /**
   * Returns the circuit of the first selected device or run that has one, or <code>null</code>.
   */
  private String getSelectedCircuit() {
    for (HomePieceOfFurniture piece : getSelected(HomePieceOfFurniture.class)) {
      String circuit = HomeSystems.isRun(piece) ? HomeSystems.getRunCircuit(piece) : HomeSystems.getCircuit(piece);
      if (circuit != null) {
        return circuit;
      }
    }
    return null;
  }

  /**
   * Highlights in the plan the circuit of the selected device and selects what is on it, or ends the
   * highlight if the selection has no circuit.
   */
  private void highlightSelectedCircuit() {
    PlanComponent plan = getPlan();
    String circuit = getSelectedCircuit();
    if (plan == null) {
      return;
    } else if (circuit == null) {
      if (plan.getHighlightedCircuit() != null) {
        plan.setHighlightedCircuit(null);
      } else {
        JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent), "Select a device or a cable that has a circuit first.");
      }
      return;
    }
    plan.setHighlightedCircuit(circuit);
    // In the 3D view too, where the selected pieces are outlined
    List<Selectable> items = new ArrayList<Selectable>();
    items.addAll(com.eteks.sweethome3d.viewcontroller.HomeCircuits.getDevices(this.home, circuit));
    items.addAll(com.eteks.sweethome3d.viewcontroller.HomeCircuits.getRuns(this.home, circuit));
    this.home.setSelectedItems(items);
  }

  /**
   * Gives the plan the handles of the selected run, and its menu the items that split it and show its properties.
   */
  private void installRunEditor() {
    if (this.runEditor == null && this.controller.getPlanController() != null) {
      View planView = this.controller.getPlanController().getView();
      PlanComponent plan = planView instanceof Component ? SystemsPalette.findPlanComponent((Component)planView) : null;
      if (plan != null) {
        this.runEditor = PlanRunEditor.install(this.home, plan, this.controller.getPlanController(),
            new SystemsPalette.CommandRunner() {
              public String run(Map<String, Object> command) {
                return runCommands(command);
              }
            });
        this.runEditor.setDeviceListener(new PlanRunEditor.DeviceListener() {
            public void showProperties(List<HomePieceOfFurniture> devices) {
              if (devices.size() == 1 && "panel".equals(HomeSystems.getTypeName(devices.get(0)))) {
                // The breakers of a panel are what is looked for in it
                showCircuitDirectory(devices.get(0));
              } else {
                showDeviceProperties(devices);
              }
            }
          });
      }
    }
  }

  /**
   * Returns the item that opens the window where what is on and in the selected wall is edited
   * in elevation. A home has one such window.
   */
  public JMenuItem createWallElevationItem() {
    return item("Elevation of the selected wall...", "One side of the wall with its devices, runs and studs, moved and added there", new Runnable() {
        public void run() {
          String key = WallElevationEditor.class.getName();
          WallElevationEditor editor = (WallElevationEditor)parent.getClientProperty(key);
          if (editor == null) {
            editor = new WallElevationEditor(SwingUtilities.getWindowAncestor(parent), home, preferences,
                new SystemsPalette.CommandRunner() {
                  public String run(Map<String, Object> command) {
                    return runCommands(command);
                  }
                });
            // Undo and Redo with their keys in that window too
            editor.setUndoActions(new Runnable() {
                public void run() {
                  controller.undo();
                }
              }, new Runnable() {
                public void run() {
                  controller.redo();
                }
              });
            parent.putClientProperty(key, editor);
          }
          editor.display();
        }
      });
  }

  private SystemsPalette palette;

  /**
   * Shows the palette of the devices, which places them in the plan at each click.
   */
  private void showPalette() {
    if (this.palette == null) {
      View planView = this.controller.getPlanController().getView();
      PlanComponent plan = planView instanceof Component ? SystemsPalette.findPlanComponent((Component)planView) : null;
      this.palette = new SystemsPalette(SwingUtilities.getWindowAncestor(this.parent), this.home, this.preferences, plan,
          new SystemsPalette.CommandRunner() {
            public String run(Map<String, Object> command) {
              return runCommands(command);
            }
          });
    }
    this.palette.display();
  }

  /**
   * Places the devices of the selected rooms by the usual rules, once what would be placed was shown.
   */
  private void layoutRooms() {
    List<Room> rooms = getSelected(Room.class);
    if (rooms.isEmpty()) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent), "Select the rooms first (double-click in a room selects it).");
      return;
    }
    List<String> ids = getIds(rooms);
    String preview = runCommands(command("auto_layout_systems", "rooms", ids, "dry_run", Boolean.TRUE));
    JTextArea area = new JTextArea(preview.trim(), 18, 80);
    area.setEditable(false);
    area.setCaretPosition(0);
    JTextField circuitField = new JTextField(10);
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.add(new JScrollPane(area), BorderLayout.CENTER);
    panel.add(form("Circuit of the electrical devices (optional)", circuitField), BorderLayout.SOUTH);
    if (!confirm("Rough-in of the selected rooms", panel)) {
      return;
    }
    showMessage("Rough-in of the selected rooms", runCommands(command("auto_layout_systems", "rooms", ids,
        "circuit", circuitField.getText().trim().length() > 0 ? circuitField.getText().trim() : null)));
  }

  /**
   * Makes the selected switches control the selected lights.
   */
  private void connectSelection() {
    List<HomePieceOfFurniture> switches = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> lights = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : getSelected(HomePieceOfFurniture.class)) {
      if (HomeSystems.isSwitch(piece)) {
        switches.add(piece);
      } else {
        lights.add(piece);
      }
    }
    if (switches.isEmpty() || lights.isEmpty()) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent),
          "Select one or more switches and the lights they turn on, then choose this item again.");
      return;
    }
    showMessage("Connect switches and lights", runCommands(command("connect", "switches", getIds(switches), "lights", getIds(lights))));
  }

  /**
   * Makes a click on a switch during a virtual visit in a 3D view turn its lights on or off.
   */
  public void installVisitSwitches(View view3D) {
    if (view3D instanceof HomeComponent3D) {
      ((HomeComponent3D)view3D).setItemClickListener(new HomeComponent3D.ItemClickListener() {
          public void itemClicked(Selectable item) {
            if (item instanceof HomePieceOfFurniture && HomeSystems.isSwitch((HomePieceOfFurniture)item)) {
              HomeItemIds.ensureIds(home);
              runCommands(command("set_device_state", "id", HomeItemIds.getId(item), "on", "toggle"));
            }
          }
        });
    }
  }

  private void addSymbol() {
    List<Wall> walls = getSelected(Wall.class);
    List<Room> rooms = getSelected(Room.class);
    Wall wall = walls.size() == 1 ? walls.get(0) : null;
    JComboBox typeComboBox = new JComboBox(SYMBOL_TYPES);
    JTextField labelField = new JTextField(10);
    JTextField circuitField = new JTextField(10);
    JTextField offsetField = new JTextField(wall != null ? String.valueOf(Math.round(wall.getLength() / 2)) : "", 6);
    JComboBox sideComboBox = new JComboBox(new String [] {"(the side of the room)", "left", "right"});
    JPanel form = wall != null
        ? form("Symbol", typeComboBox, "Distance from the start of the selected wall (cm)", offsetField,
            "Side of the wall", sideComboBox, "Text beside it (optional)", labelField, "Circuit (optional)", circuitField)
        : form("Symbol", typeComboBox, "Text beside it (optional)", labelField, "Circuit (optional)", circuitField);
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.add(form, BorderLayout.CENTER);
    panel.add(new JLabel(wall != null ? "The symbol goes on the selected wall."
        : !rooms.isEmpty() ? "The symbol goes at the middle of the selected room: move it as any piece of furniture."
        : "<html>The symbol goes at the middle of the plan: move it as any piece of furniture.<br>"
            + "Select a wall first to put it on that wall.</html>"), BorderLayout.SOUTH);
    if (!confirm("Add a symbol", panel)) {
      return;
    }
    Map<String, Object> command = command("add_symbol", "type", typeComboBox.getSelectedItem(),
        "label", labelField.getText().trim().length() > 0 ? labelField.getText().trim() : null,
        "circuit", circuitField.getText().trim().length() > 0 ? circuitField.getText().trim() : null);
    if (wall != null) {
      command.put("wall", HomeItemIds.getId(wall) != null ? HomeItemIds.getId(wall) : getIds(walls).get(0));
      Double offset = number(offsetField, 0, wall.getLength());
      command.put("offset", offset != null ? offset : Double.valueOf(wall.getLength() / 2));
      if (sideComboBox.getSelectedIndex() > 0) {
        command.put("side", sideComboBox.getSelectedItem());
      }
    } else if (!rooms.isEmpty()) {
      command.put("x", Double.valueOf(rooms.get(0).getXCenter()));
      command.put("y", Double.valueOf(rooms.get(0).getYCenter()));
    } else {
      float [] center = getPlanCenter();
      command.put("x", Double.valueOf(center [0]));
      command.put("y", Double.valueOf(center [1]));
    }
    showMessage("Add a symbol", runCommands(command));
  }

  private float [] getPlanCenter() {
    float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
    for (Wall wall : this.home.getWalls()) {
      if (wall.isAtLevel(this.home.getSelectedLevel())) {
        minX = Math.min(minX, Math.min(wall.getXStart(), wall.getXEnd()));
        maxX = Math.max(maxX, Math.max(wall.getXStart(), wall.getXEnd()));
        minY = Math.min(minY, Math.min(wall.getYStart(), wall.getYEnd()));
        maxY = Math.max(maxY, Math.max(wall.getYStart(), wall.getYEnd()));
      }
    }
    return minX > maxX ? new float [] {0, 0} : new float [] {(minX + maxX) / 2, (minY + maxY) / 2};
  }

  private void addOutlets() {
    List<Room> rooms = getSelected(Room.class);
    if (rooms.isEmpty()) {
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent), "Select the rooms first (double-click in a room selects it).");
      return;
    }
    JComboBox typeComboBox = new JComboBox(new String [] {"outlet", "double_outlet", "data"});
    JTextField spacingField = new JTextField("360", 6);
    if (!confirm("Outlets along walls", form("Symbol", typeComboBox, "Distance between them (cm)", spacingField))) {
      return;
    }
    List<Map<String, Object>> commands = new ArrayList<Map<String, Object>>();
    for (String id : getIds(rooms)) {
      commands.add(command("add_symbols", "room", id, "type", typeComboBox.getSelectedItem(),
          "spacing", number(spacingField, 50, 2000)));
    }
    showMessage("Outlets along walls", runCommands(commands.toArray(new Map [commands.size()])));
  }

  // ---- Schedules and reports ----

  /**
   * Returns the menu of the schedules.
   */
  public JMenu createSchedulesMenu() {
    JMenu menu = new JMenu("Schedules");
    String [][] schedules = {{"Doors and windows...", "doors_and_windows"}, {"Rooms...", "rooms"},
        {"Furniture...", "furniture"}, {"Symbols...", "symbols"}};
    for (final String [] schedule : schedules) {
      menu.add(item(schedule [0], new Runnable() {
          public void run() {
            showText("Schedule: " + schedule [0].replace("...", ""), runCommands(command("schedule", "type", schedule [1])), schedule [1]);
          }
        }));
    }
    menu.addSeparator();
    menu.add(item("Write door and window marks in the plan", new Runnable() {
        public void run() {
          showMessage("Door and window marks", runCommands(command("schedule", "type", "doors_and_windows",
              "tag_marks", Boolean.TRUE, "labels", Boolean.TRUE)));
        }
      }));
    return menu;
  }

  public JMenuItem createFramingEstimateItem() {
    return item("Framing estimate...", new Runnable() {
        public void run() {
          List<Wall> walls = getSelected(Wall.class);
          JTextField spacingField = new JTextField("40.64", 6);
          JComboBox studComboBox = new JComboBox(new String [] {"2x4", "2x6"});
          JPanel panel = new JPanel(new BorderLayout(0, 8));
          panel.add(form("Distance between studs (cm; 40.64 = 16 in)", spacingField, "Studs", studComboBox), BorderLayout.CENTER);
          panel.add(new JLabel(walls.isEmpty() ? "For every straight wall of the home (select walls first to count only them)."
              : "For the " + walls.size() + " selected walls."), BorderLayout.SOUTH);
          if (confirm("Framing estimate", panel)) {
            showText("Framing estimate", runCommands(command("framing_estimate", "ids", walls.isEmpty() ? null : getIds(walls),
                "stud_spacing", number(spacingField, 10, 200), "stud", studComboBox.getSelectedItem())), null);
          }
        }
      });
  }

  public JMenuItem createCheckPlanItem() {
    return item("Check the plan...", new Runnable() {
        public void run() {
          HomeItemIds.ensureIds(home);
          String report = executor.checkHome();
          if (!report.contains("fix_home")) {
            showText("Check the plan", report, null);
            return;
          }
          JTextArea area = new JTextArea(report.replaceAll("\\{\"action\":\"fix_home\"\\}", "the button Fix"), 18, 90);
          area.setEditable(false);
          area.setCaretPosition(0);
          Object [] options = {"Fix what can be fixed", "Close"};
          if (JOptionPane.showOptionDialog(SwingUtilities.getRootPane(parent), new JScrollPane(area), "Check the plan",
              JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options [1]) == 0) {
            showMessage("Check the plan", runCommands(command("fix_home")));
          }
        }
      });
  }

  public JMenuItem createMeasureItem() {
    return item("Measure the selection", new Runnable() {
        public void run() {
          List<Selectable> selection = new ArrayList<Selectable>(home.getSelectedItems());
          List<String> ids = getIds(selection);
          String summary;
          if (ids.size() == 2) {
            summary = runCommands(command("measure", "from", ids.get(0), "to", ids.get(1)));
          } else if (ids.size() == 1 && selection.get(0) instanceof HomePieceOfFurniture
                     && !(selection.get(0) instanceof HomeDoorOrWindow)) {
            summary = runCommands(command("measure", "clearance", ids.get(0)));
          } else if (!ids.isEmpty()) {
            summary = runCommands(command("measure", "ids", ids));
          } else {
            summary = "Select one piece of furniture to know the free space around it, two items to know the "
                + "distance between them, or more for the size of what they take together.";
          }
          showMessage("Measure", summary);
        }
      });
  }

  // ---- Furniture ----

  public JMenuItem createFurnishRoomItem() {
    return item("Furnish the selected room...", new Runnable() {
        public void run() {
          List<Room> rooms = getSelected(Room.class);
          if (rooms.size() != 1) {
            JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent),
                "Select one room first (double-click in a room selects it).");
            return;
          }
          JComboBox typeComboBox = new JComboBox(ROOM_TYPES);
          JCheckBox replaceCheckBox = new JCheckBox("Remove the furniture that is in the room first");
          JPanel panel = new JPanel(new BorderLayout(0, 8));
          panel.add(form("Kind of room", typeComboBox, replaceCheckBox, new JLabel()), BorderLayout.CENTER);
          panel.add(new JLabel("<html>Places catalog furniture against the free walls, clear of doors, windows and passages.<br>"
              + "A starting point to arrange by hand: Edit &gt; Undo removes it.</html>"), BorderLayout.SOUTH);
          if (confirm("Furnish a room", panel)) {
            showMessage("Furnish a room", runCommands(command("furnish_room", "room", getIds(rooms).get(0),
                "type", typeComboBox.getSelectedIndex() > 0 ? typeComboBox.getSelectedItem() : null,
                "replace", Boolean.valueOf(replaceCheckBox.isSelected()))));
          }
        }
      });
  }

  public JMenuItem createOpenDoorsItem(final boolean open) {
    return item(open ? "Open the selected doors and windows..." : "Close the selected doors and windows", new Runnable() {
        public void run() {
          List<HomePieceOfFurniture> pieces = getSelected(HomePieceOfFurniture.class);
          if (pieces.isEmpty()) {
            JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), "Select doors or windows first.");
            return;
          }
          Double angle = Double.valueOf(0);
          if (open) {
            String answer = JOptionPane.showInputDialog(SwingUtilities.getRootPane(parent),
                "Angle in degrees (a negative angle opens the other way):", "90");
            if (answer == null) {
              return;
            }
            angle = number(new JTextField(answer), -180, 180);
            if (angle == null) {
              JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), "The angle goes from -180 to 180.");
              return;
            }
          }
          String summary = runCommands(command("open_door", "ids", getIds(pieces), "angle", angle));
          if (summary.contains("can't be opened") || summary.contains("Couldn't")) {
            showMessage(open ? "Open doors and windows" : "Close doors and windows", summary);
          }
        }
      });
  }

  // ---- States of furniture ----

  /**
   * Returns the menu that puts the selected furniture in one of its states, and keeps, renames
   * or deletes a state of the selected piece. Its items follow the selection.
   */
  public JMenu createStateMenu() {
    final JMenu menu = new JMenu("State");
    final Runnable update = new Runnable() {
        public void run() {
          updateStateMenu(menu);
        }
      };
    this.home.addSelectionListener(new com.eteks.sweethome3d.model.SelectionListener() {
        public void selectionChanged(com.eteks.sweethome3d.model.SelectionEvent ev) {
          update.run();
        }
      });
    menu.addMenuListener(new javax.swing.event.MenuListener() {
        public void menuSelected(javax.swing.event.MenuEvent ev) {
          update.run();
        }

        public void menuDeselected(javax.swing.event.MenuEvent ev) {
        }

        public void menuCanceled(javax.swing.event.MenuEvent ev) {
        }
      });
    update.run();
    return menu;
  }

  private void updateStateMenu(JMenu menu) {
    menu.removeAll();
    final List<HomePieceOfFurniture> pieces = getSelected(HomePieceOfFurniture.class);
    // The states of the selected pieces, the ones of the pieces of the selected groups included
    List<String> states = new ArrayList<String>();
    List<String> currentStates = new ArrayList<String>();
    for (HomePieceOfFurniture piece : HomeFurnitureStates.getAllFurniture(pieces)) {
      for (String state : HomeFurnitureStates.getStateNames(piece)) {
        if (!states.contains(state)) {
          states.add(state);
        }
      }
      String current = HomeFurnitureStates.getCurrentState(piece);
      if (current != null && !currentStates.contains(current)) {
        currentStates.add(current);
      }
    }
    for (final String state : states) {
      javax.swing.JRadioButtonMenuItem stateItem = new javax.swing.JRadioButtonMenuItem(new AbstractAction(state) {
          public void actionPerformed(ActionEvent ev) {
            String summary = runCommands(command("set_state", "ids", getIds(pieces), "state", state));
            if (summary.contains("Couldn't") || summary.contains("incomplete")) {
              showMessage("State of furniture", summary);
            }
          }
        });
      stateItem.setSelected(currentStates.size() == 1 && currentStates.contains(state));
      menu.add(stateItem);
    }
    final HomePieceOfFurniture piece = pieces.size() == 1 && !(pieces.get(0) instanceof com.eteks.sweethome3d.model.HomeFurnitureGroup)
        ? pieces.get(0) : null;
    if (!states.isEmpty()) {
      menu.addSeparator();
    }
    JMenuItem keepItem = item("Keep the shape shown as a state...", new Runnable() {
        public void run() {
          String name = askStateName("Name of the state that keeps the shape the piece shows\n"
              + "(turn its doors or change its size first, with Modify furniture):",
              HomeFurnitureStates.getStateNames(piece).isEmpty() ? "closed" : "open");
          if (name != null) {
            String summary = runCommands(command("add_state", "id", getIds(pieces).get(0), "name", name, "switch", Boolean.TRUE));
            if (summary.contains("Couldn't")) {
              showMessage("State of furniture", summary);
            }
          }
        }
      });
    keepItem.setEnabled(piece != null);
    menu.add(keepItem);
    final String current = piece != null ? HomeFurnitureStates.getCurrentState(piece) : null;
    JMenuItem renameItem = item(current != null ? "Rename the state \"" + current + "\"..." : "Rename the state...", new Runnable() {
        public void run() {
          String name = askStateName("New name of the state \"" + current + "\":", current);
          if (name != null && !name.equals(current)) {
            String summary = runCommands(command("rename_state", "id", getIds(pieces).get(0), "state", current, "new_name", name));
            if (summary.contains("Couldn't")) {
              showMessage("State of furniture", summary);
            }
          }
        }
      });
    renameItem.setEnabled(current != null);
    menu.add(renameItem);
    JMenuItem deleteItem = item(current != null ? "Delete the state \"" + current + "\"" : "Delete the state", new Runnable() {
        public void run() {
          String summary = runCommands(command("remove_state", "id", getIds(pieces).get(0), "state", current));
          if (summary.contains("Couldn't")) {
            showMessage("State of furniture", summary);
          }
        }
      });
    deleteItem.setEnabled(current != null);
    menu.add(deleteItem);
    JMenuItem placeItem = item(current != null ? "Place of the state \"" + current + "\"..." : "Place of the state...", new Runnable() {
        public void run() {
          HomeFurnitureStates.State stored = HomeFurnitureStates.getStoredState(piece, current);
          if (stored == null) {
            return;
          }
          float [] move = stored.move != null ? stored.move : new float [3];
          JTextField rightField = new JTextField(formatNumber(move [0]), 6);
          JTextField frontField = new JTextField(formatNumber(move [1]), 6);
          JTextField upField = new JTextField(formatNumber(move [2]), 6);
          JTextField angleField = new JTextField(formatNumber(stored.turn), 6);
          JTextField pitchField = new JTextField(formatNumber(stored.pitch), 6);
          JTextField rollField = new JTextField(formatNumber(stored.roll), 6);
          boolean tiltable = piece.isHorizontallyRotatable();
          pitchField.setEnabled(tiltable);
          rollField.setEnabled(tiltable);
          JPanel form = form(
              new JLabel("<html>Where the piece is in the state \"" + current + "\", from its<br>place of reference "
                  + "(its place in its first state):</html>"), new JLabel(),
              "To its right (cm, negative to its left)", rightField,
              "To its front (cm, negative to its back)", frontField,
              "Up (cm, negative down)", upField,
              "Turned by (degrees)", angleField,
              "Pitch added (degrees)", pitchField,
              "Roll added (degrees)", rollField,
              new JLabel(stored.fixedPlace || stored.fixedElevation
                  ? "<html>This state has a fixed place or elevation,<br>which this replaces.</html>" : ""), new JLabel());
          while (confirm("State of furniture", form)) {
            Map<String, Object> placeCommand = createStatePlaceCommand(getIds(pieces).get(0), current,
                number(rightField, -100000, 100000), number(frontField, -100000, 100000), number(upField, -100000, 100000),
                number(angleField, -3600, 3600), tiltable ? number(pitchField, -360, 360) : Double.valueOf(0),
                tiltable ? number(rollField, -360, 360) : Double.valueOf(0), tiltable);
            if (placeCommand == null) {
              JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), "Give a number in each field.");
              continue;
            }
            String summary = runCommands(placeCommand);
            if (summary.contains("Couldn't") || summary.contains("Ignored")) {
              showMessage("State of furniture", summary);
            }
            break;
          }
        }
      });
    placeItem.setEnabled(current != null);
    menu.add(placeItem);
  }

  private static String formatNumber(float value) {
    return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.valueOf(Math.round(value * 100) / 100f);
  }

  /**
   * Returns the command that gives its place to a state of a piece, from its place of reference,
   * or <code>null</code> if a number is missing.
   */
  static Map<String, Object> createStatePlaceCommand(String id, String state, Double right, Double front, Double up,
                                                     Double angle, Double pitch, Double roll, boolean tiltable) {
    if (right == null || front == null || up == null || angle == null || pitch == null || roll == null) {
      return null;
    }
    Map<String, Object> offset = new LinkedHashMap<String, Object>();
    offset.put("right", right);
    offset.put("front", front);
    offset.put("up", up);
    Map<String, Object> placeCommand = command("modify_state", "id", id, "state", state, "position", "relative",
        "offset", offset, "angle", angle);
    if (tiltable) {
      placeCommand.put("pitch", pitch);
      placeCommand.put("roll", roll);
    }
    return placeCommand;
  }

  // ---- Openings of stairs ----

  /**
   * Returns the item that sets the opening that the selected staircase cuts in the floors above it.
   */
  public JMenuItem createCutOutItem() {
    return item("Opening of stairs...", new Runnable() {
        public void run() {
          List<HomePieceOfFurniture> pieces = getSelected(HomePieceOfFurniture.class);
          if (pieces.size() != 1 || pieces.get(0).isDoorOrWindow()
              || pieces.get(0) instanceof com.eteks.sweethome3d.model.HomeFurnitureGroup) {
            showMessage("Opening of stairs", "Select the staircase, or the piece that cuts the floors above it.");
            return;
          }
          HomePieceOfFurniture piece = pieces.get(0);
          // An outline drawn in the plan with the tools of rooms or of polylines, and selected with the piece
          float [][] drawnOutline = null;
          List<Room> selectedRooms = getSelected(Room.class);
          List<Polyline> selectedPolylines = getSelected(Polyline.class);
          if (selectedRooms.size() + selectedPolylines.size() == 1) {
            drawnOutline = selectedRooms.size() == 1 ? selectedRooms.get(0).getPoints() : selectedPolylines.get(0).getPoints();
            if (drawnOutline.length < 3) {
              drawnOutline = null;
            }
          }
          final float [][] planOutline = drawnOutline;
          String [] choices = planOutline != null
              ? new String [] {"Its whole footprint", "Over the steps that need headroom (stairs made by Add stairs)",
                  "A rectangle from its center", "No opening",
                  "The outline of the " + (selectedRooms.size() == 1 ? "room" : "line") + " selected with it"}
              : new String [] {"Its whole footprint", "Over the steps that need headroom (stairs made by Add stairs)",
                  "A rectangle from its center", "No opening"};
          JComboBox shapeComboBox = new JComboBox(choices);
          shapeComboBox.setSelectedIndex(planOutline != null ? 4 : piece.getStaircaseCutOutShape() == null ? 3 : 0);
          JTextField leftField = new JTextField(formatNumber(piece.getWidth() / 2), 6);
          JTextField rightField = new JTextField(formatNumber(piece.getWidth() / 2), 6);
          JTextField frontField = new JTextField(formatNumber(piece.getDepth() / 2), 6);
          JTextField backField = new JTextField(formatNumber(piece.getDepth() / 2), 6);
          JTextField headroomField = new JTextField("203.2", 6);
          JTextField bottomField = new JTextField(piece.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_BOTTOM_PROPERTY) != null
              ? piece.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_BOTTOM_PROPERTY) : "", 6);
          JTextField topField = new JTextField(piece.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_TOP_PROPERTY) != null
              ? piece.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_TOP_PROPERTY) : "", 6);
          String parts = piece.getProperty(com.eteks.sweethome3d.j3d.Room3D.CUT_OUT_PARTS_PROPERTY);
          JCheckBox floorsCheckBox = new JCheckBox("Floors", parts == null || parts.indexOf("floor") >= 0);
          JCheckBox ceilingsCheckBox = new JCheckBox("Ceilings", parts == null || parts.indexOf("ceiling") >= 0);
          JPanel form = form(new JLabel("<html>Opening cut in the floors and the ceilings.<br>To draw it by hand, draw a room or a "
                  + "closed line<br>in the plan and select it with the piece first.</html>"), shapeComboBox,
              "Rectangle: to the left of the center (cm)", leftField,
              "Rectangle: to its right (cm)", rightField,
              "Rectangle: to its front (cm)", frontField,
              "Rectangle: to its back (cm)", backField,
              "Headroom over the steps (cm)", headroomField,
              "Cuts from (cm above the bottom of the piece; empty = its bottom)", bottomField,
              "Cuts up to (cm above its bottom; empty = its top)", topField,
              floorsCheckBox, ceilingsCheckBox);
          while (confirm("Opening of stairs", form)) {
            String [] message = new String [1];
            Map<String, Object> cutOutCommand = createCutOutCommand(getIds(pieces).get(0), shapeComboBox.getSelectedIndex(),
                new String [] {leftField.getText(), rightField.getText(), frontField.getText(), backField.getText()},
                headroomField.getText(), bottomField.getText(), topField.getText(),
                floorsCheckBox.isSelected(), ceilingsCheckBox.isSelected(), message);
            if (cutOutCommand != null && shapeComboBox.getSelectedIndex() == 4 && planOutline != null) {
              cutOutCommand.remove("mode");
              List<Object> planPoints = new ArrayList<Object>();
              for (float [] point : planOutline) {
                planPoints.add(Arrays.asList(new Object [] {Double.valueOf(point [0]), Double.valueOf(point [1])}));
              }
              cutOutCommand.put("plan_points", planPoints);
            }
            if (cutOutCommand == null) {
              JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), message [0]);
              continue;
            }
            showMessage("Opening of stairs", runCommands(cutOutCommand));
            break;
          }
        }
      });
  }

  private static Double parseNumber(String text) {
    try {
      return Double.valueOf(text.trim().replace(',', '.'));
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  /**
   * Returns the command that sets the opening of a piece, or <code>null</code> with the reason in <code>message [0]</code>.
   * @param shape 0 for the footprint, 1 for the headroom over the steps, 2 for a rectangle, 3 for no opening
   * @param sides the distances from the center to the left, the right, the front and the back of a rectangle
   */
  static Map<String, Object> createCutOutCommand(String id, int shape, String [] sides, String headroom, String bottom, String top,
                                                 boolean floors, boolean ceilings, String [] message) {
    Map<String, Object> cutOutCommand = command("set_cutout", "id", id);
    if (shape == 3) {
      cutOutCommand.put("mode", "none");
      return cutOutCommand;
    } else if (shape == 1) {
      Double value = parseNumber(headroom);
      if (value == null || value < 100 || value > 400) {
        message [0] = "The headroom is a height from 100 to 400 cm.";
        return null;
      }
      cutOutCommand.put("mode", "headroom");
      cutOutCommand.put("headroom", value);
    } else if (shape == 2) {
      Map<String, Object> rect = new LinkedHashMap<String, Object>();
      String [] names = {"left", "right", "front", "back"};
      for (int i = 0; i < names.length; i++) {
        Double value = parseNumber(sides [i]);
        if (value == null || Math.abs(value) > 100000) {
          message [0] = "Give the four distances of the rectangle in cm.";
          return null;
        }
        rect.put(names [i], value);
      }
      cutOutCommand.put("rect", rect);
    } else {
      cutOutCommand.put("mode", "footprint");
    }
    String [] keys = {"bottom", "top"};
    String [] texts = {bottom, top};
    for (int i = 0; i < keys.length; i++) {
      if (texts [i] == null || texts [i].trim().length() == 0) {
        cutOutCommand.put(keys [i], null);
      } else {
        Double value = parseNumber(texts [i]);
        if (value == null || Math.abs(value) > 5000) {
          message [0] = "The heights between which the opening cuts are in cm above the bottom of the piece, or empty.";
          return null;
        }
        cutOutCommand.put(keys [i], value);
      }
    }
    if (!floors && !ceilings) {
      message [0] = "Check floors, ceilings or both: \"No opening\" stops the piece from cutting anything.";
      return null;
    }
    List<Object> cuts = new ArrayList<Object>();
    if (floors) {
      cuts.add("floors");
    }
    if (ceilings) {
      cuts.add("ceilings");
    }
    cutOutCommand.put("cuts", cuts);
    return cutOutCommand;
  }

  /**
   * Asks for the name of a state, and returns it or <code>null</code> if the user gave up.
   */
  private String askStateName(String message, String proposedName) {
    while (true) {
      String answer = (String)JOptionPane.showInputDialog(SwingUtilities.getRootPane(this.parent), message, "State of furniture",
          JOptionPane.QUESTION_MESSAGE, null, null, proposedName);
      if (answer == null) {
        return null;
      }
      String name = answer.trim().replace(' ', '_');
      if (HomeFurnitureStates.isValidName(name)) {
        return name;
      }
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(this.parent),
          "The name of a state is made of letters, digits, _ and -, 40 at most.");
      proposedName = name;
    }
  }

  // ---- 3D view ----

  public JMenuItem createSunItem() {
    return item("Sun and shadows...", new Runnable() {
        public void run() {
          Object view3D = controller.getHomeController3D().getView();
          SunStudyPanel.showDialog(parent, home, view3D instanceof HomeComponent3D ? (HomeComponent3D)view3D : null);
        }
      });
  }

  /**
   * What draws the elevation picture of a side of the building.
   */
  public interface ElevationRenderer {
    /**
     * Returns the PNG picture of the given side, or <code>null</code> with the reason in <code>message [0]</code>.
     */
    byte [] render(String side, boolean dimensions, String [] message);
  }

  public JMenuItem createElevationPictureItem(final ElevationRenderer renderer) {
    return item("Export elevation picture...", new Runnable() {
        public void run() {
          JComboBox sideComboBox = new JComboBox(new String [] {"south", "north", "east", "west"});
          JCheckBox dimensionsCheckBox = new JCheckBox("Width of the building and heights of its levels", true);
          if (!confirm("Elevation picture", form("Side the building is seen from", sideComboBox, dimensionsCheckBox, new JLabel()))) {
            return;
          }
          String [] message = {null};
          byte [] image = renderer.render((String)sideComboBox.getSelectedItem(), dimensionsCheckBox.isSelected(), message);
          if (image == null) {
            JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent),
                message [0] != null ? message [0] : "The elevation couldn't be drawn.");
            return;
          }
          File file = chooseFile("Elevation picture", ".png");
          if (file != null) {
            try {
              java.io.OutputStream out = new java.io.FileOutputStream(file);
              try {
                out.write(image);
              } finally {
                out.close();
              }
            } catch (java.io.IOException ex) {
              JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent), "Couldn't write " + file + ": " + ex.getMessage());
            }
          }
        }
      });
  }
}

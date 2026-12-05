/*
 * DevicePropertiesPanel.java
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

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeCircuits;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * The properties of a device of a building system - an outlet, a switch, a light, a panel... - or the
 * ones that several devices share: where it is on its wall, its look, its circuit and its load, what
 * is known about it, the lights a switch controls and the size of a panel. What is changed is applied
 * by the commands <code>modify_device</code> and <code>set_device_state</code>, as one change that
 * Edit &gt; Undo takes back.
 * @author Sweet Home 3D
 */
public class DevicePropertiesPanel extends JPanel {
  private static final String [] STATUSES = {"as_built", "proposed", "assumed"};
  private static final String [] STATUS_LABELS = {"As built: seen or measured", "Proposed: to be done", "Assumed: where it may be"};
  private static final String [] GFCI_VALUES = {null, "true", "load"};
  private static final String [] GFCI_LABELS = {"No", "GFCI device", "Protected by a GFCI before it"};
  private static final String UNCHANGED = "(unchanged)";
  private static final String NO_CIRCUIT = "(no circuit)";
  private static final Color HINT_COLOR = new Color(0x5F6368);

  private final Home                          home;
  private final UserPreferences               preferences;
  private final List<HomePieceOfFurniture>    pieces;
  private final List<HomeSystems.Device>      devices = new ArrayList<HomeSystems.Device>();
  private final SystemsPalette.CommandsRunner runner;
  private final List<HomePieceOfFurniture>    selectedLights;
  private final boolean        single;
  private final JTextField     nameField = new JTextField(18);
  private final JComboBox      wallComboBox = new JComboBox();
  private final JComboBox      sideComboBox = new JComboBox(new Object [] {"left", "right"});
  private final JTextField     offsetField = new JTextField(6);
  private final JComboBox      fromComboBox = new JComboBox(new Object [] {"start", "end"});
  private final JLabel         wallLabel = new JLabel();
  private final JTextField     xField = new JTextField(6);
  private final JTextField     yField = new JTextField(6);
  private final JTextField     heightField = new JTextField(6);
  private final JComboBox      plateComboBox = new JComboBox();
  private final JComboBox      styleComboBox = new JComboBox();
  private final JSpinner       gangSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 4, 1));
  private final JComboBox      circuitComboBox = new JComboBox();
  private final JButton        newCircuitButton = new JButton("New circuit...");
  private final JTextField     loadField = new JTextField(6);
  private final JComboBox      gfciComboBox = new JComboBox(GFCI_LABELS);
  private final JComboBox      statusComboBox = new JComboBox();
  private final JTextField     sourceField = new JTextField(18);
  private final JTextArea      notesArea = new JTextArea(2, 18);
  private final DefaultListModel controlsModel = new DefaultListModel();
  private final JList          controlsList = new JList(this.controlsModel);
  private final JComboBox      lightComboBox = new JComboBox();
  private final JButton        addLightButton = new JButton("Add");
  private final JButton        removeLightButton = new JButton("Remove");
  private final JButton        addSelectedLightsButton = new JButton("Add the lights selected in the plan");
  private final JCheckBox      onCheckBox = new JCheckBox("On");
  private final JTextField     ampsField = new JTextField(6);
  private final JTextField     spacesField = new JTextField(6);
  private Map<String, Object>  newCircuit;
  private double               shownOffset;
  private boolean              updating;

  /**
   * A light in the lists of the ones a switch controls.
   */
  private static final class Light {
    final HomePieceOfFurniture piece;

    Light(HomePieceOfFurniture piece) {
      this.piece = piece;
    }

    @Override
    public String toString() {
      return this.piece.getName() + "  " + HomeItemIds.getId(this.piece);
    }
  }

  /**
   * A wall in the list of the walls of the level of a device.
   */
  private static final class WallItem {
    final Wall wall;

    WallItem(Wall wall) {
      this.wall = wall;
    }

    @Override
    public String toString() {
      return HomeItemIds.getId(this.wall) + "   " + format(this.wall.getLength()) + " cm long";
    }
  }

  /**
   * @param pieces         the devices shown: one with all it has, or several with what they share
   * @param selectedLights the lights selected in the plan with a switch, which a button gives to it, or <code>null</code>
   */
  public DevicePropertiesPanel(Home home, UserPreferences preferences, List<HomePieceOfFurniture> pieces,
                               SystemsPalette.CommandsRunner runner, List<HomePieceOfFurniture> selectedLights) {
    super(new GridBagLayout());
    this.home = home;
    this.preferences = preferences;
    this.pieces = new ArrayList<HomePieceOfFurniture>(pieces);
    this.runner = runner;
    this.selectedLights = selectedLights != null ? selectedLights : new ArrayList<HomePieceOfFurniture>();
    this.single = pieces.size() == 1;
    HomeItemIds.ensureIds(home);
    for (HomePieceOfFurniture piece : pieces) {
      this.devices.add(HomeSystems.getDevice(home, piece));
    }
    fillFields();
    layoutComponents();
    setNames();
  }

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
  }

  private HomeSystems.Device getDevice() {
    return this.devices.get(0);
  }

  private boolean all(String what) {
    for (HomeSystems.Device device : this.devices) {
      if (what.equals("plate") ? !device.hasPlate
          : what.equals("style") ? !device.hasStyles
          : what.equals("wall") ? !"wall".equals(device.mount)
          : what.equals("circuit") ? !device.onCircuit
          : false) {
        return false;
      }
    }
    return true;
  }

  /**
   * Returns the value all the devices have, or <code>null</code> if they differ.
   */
  private Object common(String what) {
    Object value = null;
    for (int i = 0; i < this.devices.size(); i++) {
      HomeSystems.Device device = this.devices.get(i);
      Object other = what.equals("plate") ? (device.plate != null ? device.plate : "white")
          : what.equals("style") ? (device.style != null ? device.style : "toggle")
          : what.equals("gang") ? Integer.valueOf(device.gang)
          : what.equals("circuit") ? (device.circuit != null ? device.circuit : "")
          : what.equals("status") ? (device.status != null ? device.status : "")
          : what.equals("height") ? (Object)format(device.height) : null;
      if (i > 0 && !other.equals(value)) {
        return null;
      }
      value = other;
    }
    return value;
  }

  private void fillFields() {
    this.updating = true;
    HomeSystems.Device device = getDevice();
    if (this.single) {
      HomePieceOfFurniture piece = this.pieces.get(0);
      this.nameField.setText(piece.getName());
      if (device.wall != null) {
        DefaultComboBoxModel walls = new DefaultComboBoxModel();
        for (Wall wall : this.home.getWalls()) {
          if (wall.getLevel() == piece.getLevel() && wall.getArcExtent() == null || wall == device.wall) {
            WallItem item = new WallItem(wall);
            walls.addElement(item);
            if (wall == device.wall) {
              walls.setSelectedItem(item);
            }
          }
        }
        this.wallComboBox.setModel(walls);
        this.wallComboBox.setMaximumRowCount(14);
        this.sideComboBox.setSelectedItem(device.left ? "left" : "right");
        this.shownOffset = device.offset;
        this.offsetField.setText(format(device.offset));
        this.fromComboBox.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent ev) {
              // The same place, measured from the other end
              Double offset = parse(offsetField.getText());
              Wall wall = getWall();
              if (offset != null && wall != null && !updating) {
                offsetField.setText(format(wall.getLength() - offset.doubleValue()));
              }
            }
          });
      } else {
        this.xField.setText(format(piece.getX()));
        this.yField.setText(format(piece.getY()));
      }
      this.loadField.setText(device.load != null ? format(device.load.doubleValue()) : "");
      this.gfciComboBox.setSelectedIndex(Math.max(0, Arrays.asList(GFCI_VALUES).indexOf(device.gfci)));
      this.sourceField.setText(device.source != null ? device.source : "");
      this.notesArea.setText(device.notes != null ? device.notes : "");
      this.notesArea.setLineWrap(true);
      this.notesArea.setWrapStyleWord(true);
      if (device.isSwitch) {
        for (HomePieceOfFurniture light : HomeSystems.getControlled(this.home, piece)) {
          this.controlsModel.addElement(new Light(light));
        }
        this.controlsList.setVisibleRowCount(4);
        updateLights();
        this.onCheckBox.setSelected(device.on);
        this.addLightButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent ev) {
              if (lightComboBox.getSelectedItem() instanceof Light) {
                controlsModel.addElement(lightComboBox.getSelectedItem());
                updateLights();
              }
            }
          });
        this.removeLightButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent ev) {
              int [] indices = controlsList.getSelectedIndices();
              for (int i = indices.length - 1; i >= 0; i--) {
                controlsModel.remove(indices [i]);
              }
              if (indices.length == 0 && controlsModel.size() > 0) {
                controlsModel.remove(controlsModel.size() - 1);
              }
              updateLights();
            }
          });
        this.addSelectedLightsButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent ev) {
              addSelectedLights();
            }
          });
      }
      if (device.isPanel) {
        this.ampsField.setText(device.panelAmps != null ? device.panelAmps : "");
        this.spacesField.setText(device.panelSpaces != null ? device.panelSpaces : "");
      }
    }
    Object height = common("height");
    this.heightField.setText(height != null ? (String)height : "");

    fillComboBox(this.plateComboBox, HomeSystems.getPlates(), common("plate"));
    fillComboBox(this.styleComboBox, HomeSystems.getSwitchStyles(), common("style"));
    Object gang = common("gang");
    this.gangSpinner.setValue(gang != null ? gang : Integer.valueOf(1));

    DefaultComboBoxModel circuits = new DefaultComboBoxModel();
    Object circuit = common("circuit");
    if (circuit == null) {
      circuits.addElement(UNCHANGED);
    }
    circuits.addElement(NO_CIRCUIT);
    List<String> names = HomeSystems.getCircuitNames(this.home);
    for (String name : names) {
      circuits.addElement(name);
    }
    this.circuitComboBox.setModel(circuits);
    this.circuitComboBox.setMaximumRowCount(16);
    this.circuitComboBox.setSelectedItem(circuit == null ? UNCHANGED : "".equals(circuit) ? NO_CIRCUIT : circuit);
    this.newCircuitButton.setToolTipText("A circuit with its breaker, added when these properties are confirmed");
    this.newCircuitButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          askNewCircuit();
        }
      });

    DefaultComboBoxModel statuses = new DefaultComboBoxModel();
    Object status = common("status");
    if (status == null || "".equals(status)) {
      statuses.addElement(this.single ? "(not told)" : UNCHANGED);
    }
    for (String label : STATUS_LABELS) {
      statuses.addElement(label);
    }
    this.statusComboBox.setModel(statuses);
    int statusIndex = status != null ? Arrays.asList(STATUSES).indexOf(status) : -1;
    this.statusComboBox.setSelectedIndex(statusIndex >= 0 ? statusIndex + statuses.getSize() - STATUSES.length : 0);
    this.updating = false;
  }

  private void fillComboBox(JComboBox comboBox, List<String> values, Object selected) {
    DefaultComboBoxModel comboBoxModel = new DefaultComboBoxModel();
    if (selected == null) {
      comboBoxModel.addElement(UNCHANGED);
    }
    for (String value : values) {
      comboBoxModel.addElement(value);
    }
    if (selected != null && !values.contains(selected)) {
      comboBoxModel.addElement(selected);
    }
    comboBox.setModel(comboBoxModel);
    comboBox.setSelectedItem(selected != null ? selected : UNCHANGED);
  }

  /**
   * Lists the lights of the level that the switch doesn't control yet.
   */
  private void updateLights() {
    HomePieceOfFurniture piece = this.pieces.get(0);
    List<HomePieceOfFurniture> controlled = getControlled();
    DefaultComboBoxModel lights = new DefaultComboBoxModel();
    for (HomePieceOfFurniture other : this.home.getFurniture()) {
      if (other != piece && other.getLevel() == piece.getLevel() && HomeSystems.isLight(other) && !controlled.contains(other)) {
        lights.addElement(new Light(other));
      }
    }
    this.lightComboBox.setModel(lights);
    this.lightComboBox.setMaximumRowCount(14);
    this.addLightButton.setEnabled(lights.getSize() > 0);
    this.removeLightButton.setEnabled(!controlled.isEmpty());
    int count = 0;
    for (HomePieceOfFurniture light : this.selectedLights) {
      count += controlled.contains(light) ? 0 : 1;
    }
    this.addSelectedLightsButton.setEnabled(count > 0);
    this.addSelectedLightsButton.setText(count > 0 ? "Add the " + count + (count == 1 ? " light" : " lights") + " selected in the plan"
        : "Add the lights selected in the plan");
  }

  /**
   * Returns the lights the switch controls, as the list shows them.
   */
  public List<HomePieceOfFurniture> getControlled() {
    List<HomePieceOfFurniture> controlled = new ArrayList<HomePieceOfFurniture>();
    for (int i = 0; i < this.controlsModel.size(); i++) {
      controlled.add(((Light)this.controlsModel.get(i)).piece);
    }
    return controlled;
  }

  /**
   * Gives the switch the lights that were selected in the plan with it.
   */
  public void addSelectedLights() {
    List<HomePieceOfFurniture> controlled = getControlled();
    for (HomePieceOfFurniture light : this.selectedLights) {
      if (!controlled.contains(light)) {
        this.controlsModel.addElement(new Light(light));
      }
    }
    updateLights();
  }

  private Wall getWall() {
    return this.wallComboBox.getSelectedItem() instanceof WallItem ? ((WallItem)this.wallComboBox.getSelectedItem()).wall : null;
  }

  private static Double parse(String text) {
    try {
      return text.trim().length() > 0 ? Double.valueOf(text.trim().replace(',', '.')) : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  /**
   * Asks the name and the breaker of a circuit, added with the changes of this panel.
   */
  private void askNewCircuit() {
    JTextField circuitNameField = new JTextField(10);
    JComboBox ampsComboBox = new JComboBox(new Object [] {"15", "20", "30", "40", "50"});
    ampsComboBox.setEditable(true);
    JComboBox panelComboBox = new JComboBox();
    List<HomePieceOfFurniture> panels = HomeCircuits.getPanels(this.home);
    for (HomePieceOfFurniture panel : panels) {
      panelComboBox.addItem(panel.getName() + "  " + HomeItemIds.getId(panel));
    }
    JTextField descriptionField = new JTextField(18);
    JPanel form = new JPanel(new GridBagLayout());
    Object [][] rows = panels.isEmpty()
        ? new Object [][] {{"Name", circuitNameField}, {"Breaker (A)", ampsComboBox}, {"Feeds", descriptionField}}
        : new Object [][] {{"Name", circuitNameField}, {"Breaker (A)", ampsComboBox}, {"Panel", panelComboBox}, {"Feeds", descriptionField}};
    for (int i = 0; i < rows.length; i++) {
      form.add(new JLabel((String)rows [i][0]), new GridBagConstraints(0, i, 1, 1, 0, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 8, 10), 0, 0));
      form.add((Component)rows [i][1], new GridBagConstraints(1, i, 1, 1, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.HORIZONTAL, new Insets(0, 0, 8, 0), 0, 0));
    }
    if (JOptionPane.showConfirmDialog(this, form, "New circuit", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
        == JOptionPane.OK_OPTION) {
      Double amps = parse(String.valueOf(ampsComboBox.getEditor().getItem()));
      setNewCircuit(circuitNameField.getText(), amps != null ? amps.doubleValue() : 15,
          panels.isEmpty() ? null : panels.get(Math.max(0, panelComboBox.getSelectedIndex())), descriptionField.getText());
    }
  }

  /**
   * Chooses for the devices a circuit that is added with the changes of this panel.
   */
  public void setNewCircuit(String name, double amps, HomePieceOfFurniture panel, String description) {
    if (name == null || name.trim().length() == 0 || HomeSystems.getCircuitNames(this.home).contains(name.trim())) {
      if (name != null && name.trim().length() > 0) {
        this.circuitComboBox.setSelectedItem(name.trim());
      }
      return;
    }
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "add_circuit");
    command.put("name", name.trim());
    command.put("amps", Double.valueOf(amps));
    if (panel != null) {
      command.put("panel", HomeItemIds.getId(panel));
    }
    if (description != null && description.trim().length() > 0) {
      command.put("description", description.trim());
    }
    if (this.newCircuit != null) {
      ((DefaultComboBoxModel)this.circuitComboBox.getModel()).removeElement(this.newCircuit.get("name"));
    }
    this.newCircuit = command;
    ((DefaultComboBoxModel)this.circuitComboBox.getModel()).addElement(name.trim());
    this.circuitComboBox.setSelectedItem(name.trim());
  }

  private void setNames() {
    this.nameField.setName("name");
    this.wallComboBox.setName("wall");
    this.sideComboBox.setName("side");
    this.offsetField.setName("offset");
    this.fromComboBox.setName("from");
    this.xField.setName("x");
    this.yField.setName("y");
    this.heightField.setName("height");
    this.plateComboBox.setName("plate");
    this.styleComboBox.setName("style");
    this.gangSpinner.setName("gang");
    this.circuitComboBox.setName("circuit");
    this.newCircuitButton.setName("newCircuit");
    this.loadField.setName("load");
    this.gfciComboBox.setName("gfci");
    this.statusComboBox.setName("status");
    this.sourceField.setName("source");
    this.notesArea.setName("notes");
    this.controlsList.setName("controls");
    this.lightComboBox.setName("light");
    this.addLightButton.setName("addLight");
    this.removeLightButton.setName("removeLight");
    this.addSelectedLightsButton.setName("addSelectedLights");
    this.onCheckBox.setName("on");
    this.ampsField.setName("amps");
    this.spacesField.setName("spaces");
  }

  // ---- Layout ----

  private int row;

  private void addTitle(String title) {
    JLabel label = new JLabel(title);
    label.setFont(label.getFont().deriveFont(Font.BOLD));
    label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xD5D8DC)),
        BorderFactory.createEmptyBorder(0, 0, 2, 0)));
    add(label, new GridBagConstraints(0, this.row++, 3, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(this.row > 1 ? 8 : 0, 0, 8, 0), 0, 0));
  }

  private void addRow(String label, Component field, Component beside) {
    add(new JLabel(label), new GridBagConstraints(0, this.row, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 8, 6, 12), 0, 0));
    // The fields where a text is typed take the width, a list or a number its own
    boolean wide = field instanceof JTextField && ((JTextField)field).getColumns() > 10 || field instanceof JScrollPane
        || beside instanceof JButton;
    add(field, new GridBagConstraints(1, this.row, beside != null ? 1 : 2, 1, beside != null ? 0 : 1, 0, GridBagConstraints.LINE_START,
        wide ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE, new Insets(0, 0, 6, beside != null ? 8 : 0), 0, 0));
    if (beside != null) {
      add(beside, new GridBagConstraints(2, this.row, 1, 1, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 6, 0), 0, 0));
    }
    this.row++;
  }

  private static JLabel hint(String text) {
    JLabel label = new JLabel(text);
    label.setForeground(HINT_COLOR);
    return label;
  }

  private void layoutComponents() {
    HomeSystems.Device device = getDevice();
    add(createHeader(), new GridBagConstraints(0, this.row++, 3, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(0, 0, 10, 0), 0, 0));
    if (this.single) {
      addTitle("Place");
      addRow("Name", this.nameField, null);
      if (device.wall != null) {
        addRow("Wall", this.wallComboBox, hint("as its id shows in the plan"));
        addRow("Side of the wall", this.sideComboBox, hint("seen from its start to its end"));
        JPanel offsetPanel = new JPanel(new GridBagLayout());
        offsetPanel.add(hint("cm from the"), new GridBagConstraints(0, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
            GridBagConstraints.NONE, new Insets(0, 0, 0, 6), 0, 0));
        offsetPanel.add(this.fromComboBox, new GridBagConstraints(1, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
            GridBagConstraints.NONE, new Insets(0, 0, 0, 6), 0, 0));
        offsetPanel.add(hint("of the wall"), new GridBagConstraints(2, 0, 1, 1, 1, 0, GridBagConstraints.LINE_START,
            GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
        addRow("Distance", this.offsetField, offsetPanel);
      } else {
        addRow("X", this.xField, hint("cm, in the plan"));
        addRow("Y", this.yField, hint("cm, in the plan"));
      }
    }
    boolean wallMount = all("wall");
    if (this.single || wallMount) {
      if (!this.single) {
        addTitle("Place");
      }
      addRow("Height", this.heightField, hint(wallMount ? "cm from the floor to its center"
          : "ceiling".equals(device.mount) ? "cm from the floor to its top" : "cm above the floor"));
    }
    if (all("plate") || all("style")) {
      addTitle("Look");
      if (all("plate")) {
        addRow("Cover plate", this.plateComboBox, null);
        addRow("Gangs", this.gangSpinner, hint("devices under the plate"));
      }
      if (all("style")) {
        addRow("Switch", this.styleComboBox, null);
      }
    }
    if (all("circuit")) {
      addTitle("Electrical");
      addRow("Circuit", this.circuitComboBox, this.newCircuitButton);
      if (this.single) {
        if (device.defaultLoad > 0 || device.load != null) {
          addRow("Load", this.loadField, hint("VA  -  empty for the usual " + format(device.defaultLoad) + " VA of its type"));
        }
        if (device.typeName.contains("outlet") || device.gfci != null) {
          addRow("GFCI", this.gfciComboBox, null);
        }
      }
    }
    if (this.single && device.isPanel) {
      addTitle("Panel");
      addRow("Main breaker", this.ampsField, hint("A"));
      addRow("Spaces", this.spacesField, hint("breakers it holds"));
    }
    if (this.single && device.isSwitch) {
      addTitle("Lights it controls");
      JScrollPane scrollPane = new JScrollPane(this.controlsList);
      scrollPane.setPreferredSize(new Dimension(260, 78));
      add(scrollPane, new GridBagConstraints(0, this.row, 2, 2, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.HORIZONTAL, new Insets(0, 8, 6, 8), 0, 0));
      add(this.removeLightButton, new GridBagConstraints(2, this.row, 1, 1, 0, 0, GridBagConstraints.FIRST_LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 6, 0), 0, 0));
      add(this.onCheckBox, new GridBagConstraints(2, this.row + 1, 1, 1, 0, 0, GridBagConstraints.FIRST_LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 6, 0), 0, 0));
      this.onCheckBox.setToolTipText("The lever of the switch and the power of its lights, as the 3D view and the photos show them");
      this.row += 2;
      add(this.lightComboBox, new GridBagConstraints(0, this.row, 2, 1, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.HORIZONTAL, new Insets(0, 8, 6, 8), 0, 0));
      add(this.addLightButton, new GridBagConstraints(2, this.row++, 1, 1, 0, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 6, 0), 0, 0));
      if (!this.selectedLights.isEmpty()) {
        add(this.addSelectedLightsButton, new GridBagConstraints(0, this.row++, 3, 1, 0, 0, GridBagConstraints.LINE_START,
            GridBagConstraints.NONE, new Insets(0, 8, 6, 0), 0, 0));
      }
    }
    addTitle("Record");
    addRow("Status", this.statusComboBox, null);
    if (this.single) {
      addRow("Source", this.sourceField, null);
      this.sourceField.setToolTipText("Where it is known from: a photo, a measure, a drawing");
      JScrollPane notesPane = new JScrollPane(this.notesArea);
      addRow("Notes", notesPane, null);
    }
  }

  /**
   * Returns the label that tells what is shown: the picture and the symbol of a type with its name, or
   * the count of devices of each type.
   */
  private JLabel createHeader() {
    final HomeSystems.Device device = getDevice();
    final JLabel header = new JLabel();
    header.setName("type");
    header.setIconTextGap(12);
    if (this.single) {
      header.setText("<html><b>" + device.typeLabel + "</b> &nbsp;<font color='#5F6368'>" + HomeItemIds.getId(this.pieces.get(0))
          + " &nbsp;&middot;&nbsp; " + device.category + ", on a " + device.mount + "</font></html>");
      Content content = HomeSystems.createPlanIcon(device.typeName, device.style);
      final Icon planIcon = content != null ? IconManager.getInstance().getIcon(content, 30, header) : null;
      final boolean thumbnails = this.preferences != null && !Boolean.getBoolean("com.eteks.sweethome3d.no3D");
      header.setIcon(new Icon() {
          public int getIconWidth() {
            return (thumbnails ? 52 : 0) + (planIcon != null ? planIcon.getIconWidth() : 0);
          }

          public int getIconHeight() {
            return thumbnails ? 48 : planIcon != null ? planIcon.getIconHeight() : 0;
          }

          public void paintIcon(Component component, Graphics g, int x, int y) {
            if (thumbnails) {
              // The picture of its 3D model, as the palette shows it
              java.awt.Image thumbnail = SystemsPalette.getThumbnail(device.typeName, device.mount, preferences, header);
              if (thumbnail != null) {
                Graphics2D g2D = (Graphics2D)g.create();
                g2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2D.drawImage(thumbnail, x, y, 48, 48, null);
                g2D.dispose();
              }
            }
            if (planIcon != null) {
              planIcon.paintIcon(component, g, x + (thumbnails ? 52 : 0), y + (getIconHeight() - planIcon.getIconHeight()) / 2);
            }
          }
        });
    } else {
      Map<String, Integer> counts = new TreeMap<String, Integer>();
      for (HomeSystems.Device other : this.devices) {
        counts.put(other.typeLabel, Integer.valueOf(counts.get(other.typeLabel) != null ? counts.get(other.typeLabel).intValue() + 1 : 1));
      }
      StringBuilder text = new StringBuilder();
      for (Map.Entry<String, Integer> count : counts.entrySet()) {
        text.append(text.length() > 0 ? ", " : "").append(count.getValue()).append(" x ").append(count.getKey());
      }
      header.setText("<html><b>" + this.devices.size() + " devices</b> &nbsp;<font color='#5F6368'>" + text
          + "<br>What is changed here is given to all of them.</font></html>");
    }
    return header;
  }

  // ---- Applying ----

  /**
   * Returns the commands that give the devices what this panel shows, none if nothing changed.
   * @throws IllegalArgumentException if a field isn't a number, with what to tell
   */
  public List<Map<String, Object>> getCommands() {
    List<Map<String, Object>> commands = new ArrayList<Map<String, Object>>();
    HomeSystems.Device device = getDevice();
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "modify_device");
    List<Object> ids = new ArrayList<Object>();
    for (HomePieceOfFurniture piece : this.pieces) {
      ids.add(HomeItemIds.getId(piece));
    }
    command.put("ids", ids);
    int base = command.size();
    if (this.single) {
      HomePieceOfFurniture piece = this.pieces.get(0);
      String name = this.nameField.getText().trim();
      if (name.length() > 0 && !name.equals(piece.getName())) {
        command.put("label", name);
      }
      if (device.wall != null) {
        Wall wall = getWall();
        Double offset = parse(this.offsetField.getText());
        if (offset == null) {
          throw new IllegalArgumentException("The distance along the wall is a number of centimeters.");
        }
        boolean fromEnd = "end".equals(this.fromComboBox.getSelectedItem());
        boolean left = "left".equals(this.sideComboBox.getSelectedItem());
        double fromStart = fromEnd && wall != null ? wall.getLength() - offset.doubleValue() : offset.doubleValue();
        boolean moved = Math.abs(fromStart - this.shownOffset) > 0.05;
        if (wall != device.wall) {
          command.put("wall", HomeItemIds.getId(wall));
          moved = true;
        }
        if (moved) {
          command.put("offset", offset);
          if (fromEnd) {
            command.put("from", "end");
          }
        }
        if (left != device.left || wall != device.wall) {
          command.put("side", left ? "left" : "right");
        }
      } else {
        Double x = parse(this.xField.getText());
        Double y = parse(this.yField.getText());
        if (x == null || y == null) {
          throw new IllegalArgumentException("X and Y are numbers of centimeters.");
        }
        if (Math.abs(x.doubleValue() - piece.getX()) > 0.05 || Math.abs(y.doubleValue() - piece.getY()) > 0.05) {
          command.put("x", x);
          command.put("y", y);
          if ("wall".equals(device.mount)) {
            command.put("free", Boolean.TRUE);
          }
        }
      }
      String load = this.loadField.getText().trim();
      if (load.length() == 0) {
        if (device.load != null) {
          command.put("load", Boolean.FALSE);
        }
      } else if (parse(load) == null) {
        throw new IllegalArgumentException("The load is a number of VA (watts).");
      } else if (device.load == null || Math.abs(parse(load).doubleValue() - device.load.doubleValue()) > 0.05) {
        command.put("load", parse(load));
      }
      String gfci = GFCI_VALUES [this.gfciComboBox.getSelectedIndex()];
      if (gfci == null ? device.gfci != null : !gfci.equals(device.gfci)) {
        command.put("gfci", gfci == null ? (Object)Boolean.FALSE : "true".equals(gfci) ? (Object)Boolean.TRUE : "load");
      }
      if (!this.sourceField.getText().trim().equals(device.source != null ? device.source : "")) {
        command.put("source", this.sourceField.getText().trim());
      }
      if (!this.notesArea.getText().trim().equals(device.notes != null ? device.notes : "")) {
        command.put("notes", this.notesArea.getText().trim());
      }
      if (device.isPanel) {
        for (Object [] field : new Object [][] {{"amps", this.ampsField, device.panelAmps}, {"spaces", this.spacesField, device.panelSpaces}}) {
          String text = ((JTextField)field [1]).getText().trim();
          if (text.length() > 0 && !text.equals(field [2])) {
            Double value = parse(text);
            if (value == null || value.doubleValue() < 1) {
              throw new IllegalArgumentException("The main breaker and the spaces of a panel are numbers.");
            }
            command.put((String)field [0], value);
          }
        }
      }
      if (device.isSwitch) {
        List<HomePieceOfFurniture> controlled = getControlled();
        if (!controlled.equals(HomeSystems.getControlled(this.home, piece))) {
          List<Object> lights = new ArrayList<Object>();
          for (HomePieceOfFurniture light : controlled) {
            lights.add(HomeItemIds.getId(light));
          }
          command.put("controls", lights);
        }
      }
    }
    if (this.single || all("wall")) {
      String height = this.heightField.getText().trim();
      if (height.length() > 0 && !height.equals(common("height"))) {
        if (parse(height) == null) {
          throw new IllegalArgumentException("The height is a number of centimeters.");
        }
        command.put("height", parse(height));
      }
    }
    if (all("plate")) {
      Object plate = this.plateComboBox.getSelectedItem();
      if (!UNCHANGED.equals(plate) && !plate.equals(common("plate"))) {
        command.put("plate", plate);
      }
      Object gang = this.gangSpinner.getValue();
      if (common("gang") != null ? !gang.equals(common("gang")) : ((Integer)gang).intValue() != 1) {
        command.put("gang", gang);
      }
    }
    if (all("style")) {
      Object style = this.styleComboBox.getSelectedItem();
      if (!UNCHANGED.equals(style) && !style.equals(common("style"))) {
        command.put("style", style);
      }
    }
    if (all("circuit")) {
      Object circuit = this.circuitComboBox.getSelectedItem();
      if (!UNCHANGED.equals(circuit)) {
        String name = NO_CIRCUIT.equals(circuit) ? "" : circuit.toString();
        if (!name.equals(common("circuit"))) {
          command.put("circuit", name);
          if (this.newCircuit != null && name.equals(this.newCircuit.get("name"))) {
            commands.add(this.newCircuit);
          }
        }
      }
    }
    int statusIndex = this.statusComboBox.getSelectedIndex() - (this.statusComboBox.getItemCount() - STATUSES.length);
    if (statusIndex >= 0 && !STATUSES [statusIndex].equals(common("status"))) {
      command.put("status", STATUSES [statusIndex]);
    }
    if (command.size() > base) {
      commands.add(command);
    }
    if (this.single && device.isSwitch && this.onCheckBox.isSelected() != device.on) {
      Map<String, Object> state = new LinkedHashMap<String, Object>();
      state.put("action", "set_device_state");
      state.put("id", ids.get(0));
      state.put("on", Boolean.valueOf(this.onCheckBox.isSelected()));
      commands.add(state);
    }
    return commands;
  }

  /**
   * Changes the devices as this panel shows them.
   * @return what couldn't be done, or <code>null</code> if the devices were changed or had nothing to change
   */
  public String apply() {
    List<Map<String, Object>> commands;
    try {
      commands = getCommands();
    } catch (IllegalArgumentException ex) {
      return ex.getMessage();
    }
    if (!commands.isEmpty()) {
      String answer = this.runner.run(commands);
      for (String line : answer.split("\n")) {
        if (line.startsWith("Couldn't") || line.startsWith("Ignored")) {
          return line;
        }
      }
    }
    return null;
  }

  /**
   * Shows the properties of devices in a dialog box, and changes them if they are confirmed. With one
   * switch and lights, the properties are the ones of the switch, and a button gives it these lights.
   * @return <code>true</code> if a device was changed
   */
  public static boolean showDialog(Component parent, Home home, UserPreferences preferences, List<HomePieceOfFurniture> pieces,
                                   SystemsPalette.CommandsRunner runner) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : pieces) {
      if (HomeSystems.isDevice(piece) && !HomeSystems.isRun(piece)) {
        devices.add(piece);
      }
    }
    if (devices.isEmpty()) {
      return false;
    }
    DevicePropertiesPanel panel = createPanel(home, preferences, pieces, runner);
    HomeItemIds.ensureIds(home);
    String title = panel.single ? panel.pieces.get(0).getName() + " " + HomeItemIds.getId(panel.pieces.get(0)) + " - Device properties"
        : "Properties of " + devices.size() + " devices";
    while (JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
        == JOptionPane.OK_OPTION) {
      boolean changed;
      try {
        changed = !panel.getCommands().isEmpty();
      } catch (IllegalArgumentException ex) {
        changed = false;
      }
      String problem = panel.apply();
      if (problem == null) {
        return changed;
      }
      JOptionPane.showMessageDialog(parent, "<html><body style='width: 380px'>"
          + problem.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>", title, JOptionPane.WARNING_MESSAGE);
    }
    return false;
  }

  /**
   * Returns the panel that shows the devices among pieces: one switch selected with lights is shown
   * alone, with the lights as the ones it may control.
   */
  public static DevicePropertiesPanel createPanel(Home home, UserPreferences preferences, List<HomePieceOfFurniture> pieces,
                                                  SystemsPalette.CommandsRunner runner) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> switches = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> lights = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture piece : pieces) {
      if (HomeSystems.isRun(piece)) {
        continue;
      } else if (HomeSystems.isDevice(piece)) {
        devices.add(piece);
        if (HomeSystems.isSwitch(piece)) {
          switches.add(piece);
        }
      }
      if (HomeSystems.isLight(piece)) {
        lights.add(piece);
      }
    }
    if (switches.size() == 1 && !lights.isEmpty() && lights.size() + 1 == pieces.size()) {
      return new DevicePropertiesPanel(home, preferences, switches, runner, lights);
    }
    return new DevicePropertiesPanel(home, preferences, devices, runner, null);
  }
}

/*
 * WallElevationDeviceForm.java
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
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.LengthUnit;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation;

/**
 * The form of a device that stands on a wall: its type, its label, its place on the wall, its
 * plate, its circuit, its status and its notes. What was changed in it makes one command
 * modify_device.
 * @author Sweet Home 3D contributors
 */
public class WallElevationDeviceForm extends JPanel {
  private static final String NOT_SET = "(not set)";

  private final Home                 home;
  private final HomePieceOfFurniture device;
  private final HomeWallElevation    elevation;
  private final LengthUnit           unit;
  private final JComboBox            typeComboBox = new JComboBox();
  private final JTextField           labelField = new JTextField(18);
  private final JTextField           distanceField = new JTextField(8);
  private final JTextField           heightField = new JTextField(8);
  private final JComboBox            plateComboBox = new JComboBox(HomeSystems.getPlates().toArray());
  private final JComboBox            styleComboBox = new JComboBox(HomeSystems.getSwitchStyles().toArray());
  private final JSpinner             gangSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 4, 1));
  private final JComboBox            circuitComboBox = new JComboBox();
  private final JComboBox            statusComboBox = new JComboBox(new String [] {NOT_SET, "proposed", "as_built", "assumed"});
  private final JTextArea            notesArea = new JTextArea(3, 18);
  private final Map<String, Object>  initialValues;

  /**
   * @param elevation the drawing of the side of the wall the device stands on
   */
  public WallElevationDeviceForm(Home home, UserPreferences preferences, HomePieceOfFurniture device, HomeWallElevation elevation) {
    super(new GridBagLayout());
    this.home = home;
    this.device = device;
    this.elevation = elevation;
    this.unit = preferences.getLengthUnit();
    String typeName = HomeSystems.getTypeName(device);
    HomeSystems.DeviceType deviceType = null;
    List<HomeSystems.DeviceType> types = new ArrayList<HomeSystems.DeviceType>();
    for (HomeSystems.DeviceType type : HomeSystems.getDeviceTypes()) {
      // A device on a wall stays one
      if ("wall".equals(type.mount)) {
        types.add(type);
        if (type.name.equals(typeName)) {
          deviceType = type;
        }
      }
    }
    this.typeComboBox.setModel(new DefaultComboBoxModel(types.toArray()));
    this.typeComboBox.setMaximumRowCount(16);
    if (deviceType != null) {
      this.typeComboBox.setSelectedItem(deviceType);
    }
    Map<String, String> facts = HomeWallElevation.getDeviceFacts(device);
    this.labelField.setText(device.getName() != null ? device.getName() : "");
    String [] host = HomeWallElevation.getHost(device);
    double offset = host != null ? Double.parseDouble(host [2]) : 0;
    this.distanceField.setText(format(elevation.getAbscissa(offset)));
    this.heightField.setText(format(device.getElevation() + device.getHeight() / 2));
    if (facts.get("plate") != null) {
      this.plateComboBox.setSelectedItem(facts.get("plate"));
    }
    if (facts.get("style") != null) {
      this.styleComboBox.setSelectedItem(facts.get("style"));
    }
    try {
      this.gangSpinner.setValue(Integer.valueOf(facts.get("gang") != null ? Integer.parseInt(facts.get("gang")) : 1));
    } catch (RuntimeException ex) {
      // One gang
    }
    List<String> circuits = new ArrayList<String>();
    circuits.add("");
    circuits.addAll(HomeSystems.getCircuitNames(home));
    this.circuitComboBox.setModel(new DefaultComboBoxModel(circuits.toArray()));
    this.circuitComboBox.setEditable(true);
    this.circuitComboBox.setSelectedItem(facts.get("circuit") != null ? facts.get("circuit") : "");
    this.statusComboBox.setSelectedItem(facts.get("status") != null ? facts.get("status") : NOT_SET);
    this.notesArea.setText(facts.get("notes") != null ? facts.get("notes") : "");
    this.notesArea.setLineWrap(true);
    this.notesArea.setWrapStyleWord(true);
    this.typeComboBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          updateEnabledFields();
        }
      });

    String unitName = this.unit.getName();
    HomeItemIds.ensureIds(home);
    JLabel title = new JLabel(HomeItemIds.getId(device) + " on the wall " + getWallId()
        + ", " + (elevation.isLeft() ? "left" : "right") + " side");
    title.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
    GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridx = 0;
    constraints.gridy = 0;
    constraints.gridwidth = 2;
    constraints.anchor = GridBagConstraints.LINE_START;
    add(title, constraints);
    addRow(1, "Type", this.typeComboBox);
    addRow(2, "Label", this.labelField);
    addRow(3, "Distance from the left end (" + unitName + ")", this.distanceField);
    addRow(4, "Height of its center (" + unitName + ")", this.heightField);
    addRow(5, "Cover plate", this.plateComboBox);
    addRow(6, "Switch", this.styleComboBox);
    addRow(7, "Gangs under the plate", this.gangSpinner);
    addRow(8, "Circuit", this.circuitComboBox);
    addRow(9, "Status", this.statusComboBox);
    addRow(10, "Notes", new JScrollPane(this.notesArea));
    updateEnabledFields();
    this.initialValues = getValues();
  }

  private String getWallId() {
    String [] host = HomeWallElevation.getHost(this.device);
    for (com.eteks.sweethome3d.model.Wall wall : this.home.getWalls()) {
      if (wall.getId().equals(host [0])) {
        return HomeItemIds.getId(wall);
      }
    }
    return "";
  }

  private void addRow(int row, String label, JComponent field) {
    GridBagConstraints constraints = new GridBagConstraints();
    constraints.gridy = row;
    constraints.gridx = 0;
    constraints.anchor = row == 10 ? GridBagConstraints.FIRST_LINE_END : GridBagConstraints.LINE_END;
    constraints.insets = new Insets(3, 0, 3, 8);
    add(new JLabel(label), constraints);
    constraints.gridx = 1;
    constraints.anchor = GridBagConstraints.LINE_START;
    constraints.fill = field instanceof JSpinner || field == this.distanceField || field == this.heightField
        ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
    constraints.weightx = 1;
    constraints.insets = new Insets(3, 0, 3, 0);
    add(field, constraints);
  }

  private void updateEnabledFields() {
    HomeSystems.DeviceType type = (HomeSystems.DeviceType)this.typeComboBox.getSelectedItem();
    this.plateComboBox.setEnabled(type != null && type.plate);
    this.gangSpinner.setEnabled(type != null && type.plate);
    this.styleComboBox.setEnabled(type != null && type.switchStyles);
    this.circuitComboBox.setEnabled(type != null && "electrical".equals(type.category));
  }

  private String format(double length) {
    return this.unit.getFormat().format(Float.valueOf((float)(Math.round(length * 10) / 10.)));
  }

  /**
   * Returns the length in cm written in a field in the unit of the preferences, or <code>null</code>.
   */
  private Double parse(JTextField field) {
    String text = field.getText().trim();
    try {
      return Double.valueOf(((Number)this.unit.getFormat().parseObject(text)).doubleValue());
    } catch (ParseException ex) {
      try {
        return Double.valueOf(this.unit.unitToCentimeter(Float.parseFloat(text.replace(',', '.'))));
      } catch (NumberFormatException ex2) {
        return null;
      }
    }
  }

  public JComboBox getTypeComboBox() {
    return this.typeComboBox;
  }

  public JTextField getLabelField() {
    return this.labelField;
  }

  public JTextField getDistanceField() {
    return this.distanceField;
  }

  public JTextField getHeightField() {
    return this.heightField;
  }

  public JComboBox getPlateComboBox() {
    return this.plateComboBox;
  }

  public JComboBox getCircuitComboBox() {
    return this.circuitComboBox;
  }

  public JComboBox getStatusComboBox() {
    return this.statusComboBox;
  }

  public JTextArea getNotesArea() {
    return this.notesArea;
  }

  /**
   * Returns what the fields give, as the keys of the command modify_device.
   */
  private Map<String, Object> getValues() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    HomeSystems.DeviceType type = (HomeSystems.DeviceType)this.typeComboBox.getSelectedItem();
    values.put("type", type != null ? type.name : null);
    values.put("label", this.labelField.getText().trim());
    values.put("offset", parse(this.distanceField));
    values.put("height", parse(this.heightField));
    if (type != null && type.plate) {
      values.put("plate", this.plateComboBox.getSelectedItem());
      values.put("gang", this.gangSpinner.getValue());
    }
    if (type != null && type.switchStyles) {
      values.put("style", this.styleComboBox.getSelectedItem());
    }
    if (type != null && "electrical".equals(type.category)) {
      Object circuit = this.circuitComboBox.getEditor().getItem();
      values.put("circuit", circuit != null ? circuit.toString().trim() : "");
    }
    values.put("status", NOT_SET.equals(this.statusComboBox.getSelectedItem()) ? null : this.statusComboBox.getSelectedItem());
    values.put("notes", this.notesArea.getText().trim());
    return values;
  }

  /**
   * Returns <code>true</code> if the distance and the height are lengths that fit in the wall.
   */
  public boolean isValidInput() {
    Double distance = parse(this.distanceField);
    Double height = parse(this.heightField);
    return distance != null && distance.doubleValue() >= 0 && distance.doubleValue() <= this.elevation.getLength()
        && height != null && height.doubleValue() >= 0 && height.doubleValue() <= 1000;
  }

  /**
   * Returns the command that gives the device what was changed in this form, or <code>null</code>
   * if nothing was changed.
   */
  public Map<String, Object> getCommand() {
    Map<String, Object> values = getValues();
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "modify_device");
    HomeItemIds.ensureIds(this.home);
    command.put("id", HomeItemIds.getId(this.device));
    for (Map.Entry<String, Object> value : values.entrySet()) {
      Object initial = this.initialValues.get(value.getKey());
      if (value.getValue() == null || value.getValue().equals(initial)) {
        continue;
      }
      if (value.getKey().equals("offset")) {
        // From the left end of the drawing: the end point of the wall seen from its left side
        command.put("wall", getWallId());
        command.put("side", this.elevation.isLeft() ? "left" : "right");
        command.put("offset", value.getValue());
        command.put("from", this.elevation.isLeft() ? "end" : "start");
      } else if (value.getKey().equals("label") && value.getValue().toString().length() == 0) {
        continue;
      } else {
        command.put(value.getKey(), value.getValue());
      }
    }
    return command.size() > 2 ? command : null;
  }

  /**
   * Shows this form in a dialog and returns <code>true</code> if the user confirmed it with lengths that are right.
   */
  public boolean showDialog(Component parent) {
    while (JOptionPane.showConfirmDialog(parent, this, "Properties of the " + HomeSystems.getTypeLabel(
               HomeSystems.getTypeName(this.device)).toLowerCase(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
           == JOptionPane.OK_OPTION) {
      if (isValidInput()) {
        return true;
      }
      JOptionPane.showMessageDialog(parent, "The distance goes from 0 to the length of the wall, and the height is above the floor.");
    }
    return false;
  }
}

/*
 * RunPropertiesPanel.java 4 dec. 2026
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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * The properties of a run - a cable, a pipe or a duct: its system, its size, its status, its circuit,
 * the devices its ends are attached to, its length and the table of its points. What is changed is
 * applied by the command <code>modify_run</code>, as one change that Edit &gt; Undo takes back.
 * @author Sweet Home 3D
 */
public class RunPropertiesPanel extends JPanel {
  private static final String [] STATUSES = {"as_built", "proposed", "assumed"};
  private static final String [] STATUS_LABELS = {"As built: seen or measured", "Proposed: to be done", "Assumed: where it may be"};

  private final Home                         home;
  private final HomePieceOfFurniture         piece;
  private final HomeSystems.Run              run;
  private final SystemsPalette.CommandRunner runner;
  private final JComboBox         systemComboBox;
  private final JComboBox         sizeComboBox = new JComboBox();
  private final JComboBox         statusComboBox = new JComboBox(STATUS_LABELS);
  private final JComboBox         circuitComboBox = new JComboBox();
  private final JComboBox         fromComboBox = new JComboBox();
  private final JComboBox         toComboBox = new JComboBox();
  private final JLabel            lengthLabel = new JLabel();
  private final DefaultTableModel pointsModel;
  private final JTable            pointsTable;
  private final JTextField        heightField = new JTextField(6);
  private final JButton           heightButton = new JButton("Set");
  private final JButton           addButton = new JButton("Add a point");
  private final JButton           removeButton = new JButton("Remove");
  private boolean                 statusChosen;
  private boolean                 updating;

  /**
   * A device in the list of the ends, or no device.
   */
  private final class End {
    final HomePieceOfFurniture device;

    End(HomePieceOfFurniture device) {
      this.device = device;
    }

    @Override
    public String toString() {
      return this.device == null ? "Not attached to a device" : this.device.getName() + "  " + HomeItemIds.getId(this.device);
    }
  }

  public RunPropertiesPanel(Home home, HomePieceOfFurniture piece, SystemsPalette.CommandRunner runner) {
    super(new GridBagLayout());
    this.home = home;
    this.piece = piece;
    this.runner = runner;
    this.run = HomeSystems.getRun(home, piece);
    HomeItemIds.ensureIds(home);

    List<String> systems = new ArrayList<String>(HomeSystems.getRunSystems());
    if (!systems.contains(this.run.system)) {
      // The low voltage layer of a home made before low voltage had its systems
      systems.add(0, this.run.system);
    }
    this.systemComboBox = new JComboBox(systems.toArray());
    this.systemComboBox.setMaximumRowCount(18);
    this.systemComboBox.setRenderer(createSystemRenderer(home));
    this.systemComboBox.setSelectedItem(this.run.system);
    this.sizeComboBox.setEditable(true);
    updateSizes(this.run.size);
    this.systemComboBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          // The usual size of the system chosen
          updateSizes(null);
        }
      });
    this.statusComboBox.setSelectedIndex(Math.max(0, java.util.Arrays.asList(STATUSES).indexOf(this.run.status)));
    this.statusComboBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (!updating) {
            statusChosen = true;
          }
        }
      });
    List<String> circuits = new ArrayList<String>();
    circuits.add("");
    circuits.addAll(HomeSystems.getCircuitNames(home));
    if (this.run.circuit != null && !circuits.contains(this.run.circuit)) {
      circuits.add(this.run.circuit);
    }
    this.circuitComboBox.setModel(new DefaultComboBoxModel(circuits.toArray()));
    this.circuitComboBox.setEditable(true);
    this.circuitComboBox.setSelectedItem(this.run.circuit != null ? this.run.circuit : "");
    fillEnds(this.fromComboBox, this.run.from);
    fillEnds(this.toComboBox, this.run.to);

    this.pointsModel = new DefaultTableModel(new Object [] {"#", "X (cm)", "Y (cm)", "Height (cm)"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
          return column > 0;
        }

        @Override
        public Class<?> getColumnClass(int column) {
          return column == 0 ? Integer.class : Double.class;
        }
      };
    for (int i = 0; i < this.run.points.length; i++) {
      this.pointsModel.addRow(new Object [] {Integer.valueOf(i + 1), Double.valueOf(this.run.points [i][0]),
          Double.valueOf(this.run.points [i][1]), Double.valueOf(this.run.points [i][2])});
    }
    this.pointsTable = new JTable(this.pointsModel);
    this.pointsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    this.pointsTable.setRowHeight(this.pointsTable.getRowHeight() + 4);
    this.pointsTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
    this.pointsTable.getColumnModel().getColumn(0).setMaxWidth(36);
    DefaultTableCellRenderer numberRenderer = new DefaultTableCellRenderer() {
        @Override
        protected void setValue(Object value) {
          setText(value instanceof Double ? format(((Double)value).doubleValue()) : value != null ? value.toString() : "");
        }
      };
    numberRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
    for (int i = 1; i < 4; i++) {
      this.pointsTable.getColumnModel().getColumn(i).setCellRenderer(numberRenderer);
    }
    DefaultTableCellRenderer indexRenderer = new DefaultTableCellRenderer();
    indexRenderer.setHorizontalAlignment(SwingConstants.CENTER);
    indexRenderer.setForeground(Color.GRAY);
    this.pointsTable.getColumnModel().getColumn(0).setCellRenderer(indexRenderer);
    this.pointsModel.addTableModelListener(new TableModelListener() {
        public void tableChanged(TableModelEvent ev) {
          pointsChanged();
        }
      });
    this.addButton.setToolTipText("Adds a point after the selected one, halfway to the next one");
    this.addButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          addPoint();
        }
      });
    this.removeButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          removePoint();
        }
      });
    this.heightButton.setToolTipText("Puts every point at this height above the floor");
    this.heightButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          setHeights();
        }
      });
    this.heightField.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          setHeights();
        }
      });
    updateLength();
    layoutComponents();
    setNames();
  }

  private void setNames() {
    this.systemComboBox.setName("system");
    this.sizeComboBox.setName("size");
    this.statusComboBox.setName("status");
    this.circuitComboBox.setName("circuit");
    this.fromComboBox.setName("from");
    this.toComboBox.setName("to");
    this.lengthLabel.setName("length");
    this.pointsTable.setName("points");
    this.heightField.setName("height");
  }

  /**
   * Returns a renderer that draws each system with the line the plan draws its runs with.
   */
  static DefaultListCellRenderer createSystemRenderer(final Home home) {
    return new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean selected, boolean focus) {
          JLabel label = (JLabel)super.getListCellRendererComponent(list, value, index, selected, focus);
          final String system = (String)value;
          if (system != null) {
            label.setText(HomeSystems.getLayerLabel(system));
            label.setIconTextGap(8);
            label.setIcon(new Icon() {
                public int getIconWidth() {
                  return 34;
                }

                public int getIconHeight() {
                  return 12;
                }

                public void paintIcon(Component component, Graphics g, int x, int y) {
                  Graphics2D g2D = (Graphics2D)g.create();
                  g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                  PlanSystemsPainter.paintRunSample(g2D, home, system, x + 1, x + 33, y + 6, 1.5f);
                  g2D.dispose();
                }
              });
          }
          return label;
        }
      };
  }

  private void fillEnds(JComboBox comboBox, HomePieceOfFurniture attached) {
    DefaultComboBoxModel model = new DefaultComboBoxModel();
    model.addElement(new End(null));
    End selected = (End)model.getElementAt(0);
    for (HomePieceOfFurniture device : HomeSystems.getDevices(this.home)) {
      if (device.getLevel() == this.piece.getLevel() || device == attached) {
        End end = new End(device);
        model.addElement(end);
        if (device == attached) {
          selected = end;
        }
      }
    }
    comboBox.setModel(model);
    comboBox.setSelectedItem(selected);
    comboBox.setMaximumRowCount(16);
  }

  private void updateSizes(String size) {
    String system = (String)this.systemComboBox.getSelectedItem();
    List<String> sizes = new ArrayList<String>(HomeSystems.getRunSizes(system));
    if (size != null && !sizes.contains(size)) {
      sizes.add(0, size);
    }
    this.sizeComboBox.setModel(new DefaultComboBoxModel(sizes.toArray()));
    this.sizeComboBox.setSelectedItem(size != null ? size : sizes.get(0));
  }

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
  }

  private void layoutComponents() {
    Insets labelInsets = new Insets(0, 0, 8, 10);
    Insets fieldInsets = new Insets(0, 0, 8, 0);
    Object [][] rows = {{"System", this.systemComboBox}, {"Size", this.sizeComboBox}, {"Status", this.statusComboBox},
                        {"Circuit", this.circuitComboBox}, {"Starts at", this.fromComboBox}, {"Ends at", this.toComboBox},
                        {"Length", this.lengthLabel}};
    int row = 0;
    for (; row < rows.length; row++) {
      add(new JLabel((String)rows [row][0]), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.NONE, labelInsets, 0, 0));
      add((Component)rows [row][1], new GridBagConstraints(1, row, 2, 1, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.HORIZONTAL, fieldInsets, 0, 0));
    }
    add(new JLabel("Points"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.FIRST_LINE_START,
        GridBagConstraints.NONE, new Insets(4, 0, 8, 10), 0, 0));
    JScrollPane scrollPane = new JScrollPane(this.pointsTable);
    scrollPane.setPreferredSize(new Dimension(300, 8 * this.pointsTable.getRowHeight() + 24));
    add(scrollPane, new GridBagConstraints(1, row, 1, 3, 1, 1, GridBagConstraints.LINE_START,
        GridBagConstraints.BOTH, new Insets(0, 0, 8, 8), 0, 0));
    add(this.addButton, new GridBagConstraints(2, row, 1, 1, 0, 0, GridBagConstraints.FIRST_LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(0, 0, 6, 0), 0, 0));
    add(this.removeButton, new GridBagConstraints(2, row + 1, 1, 1, 0, 0, GridBagConstraints.FIRST_LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(0, 0, 6, 0), 0, 0));
    add(new JLabel(), new GridBagConstraints(2, row + 2, 1, 1, 0, 1, GridBagConstraints.FIRST_LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
    row += 3;
    add(new JLabel("Height of all the points"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, labelInsets, 0, 0));
    JPanel heightPanel = new JPanel(new GridBagLayout());
    heightPanel.add(this.heightField, new GridBagConstraints(0, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 6), 0, 0));
    heightPanel.add(new JLabel("cm"), new GridBagConstraints(1, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 10), 0, 0));
    heightPanel.add(this.heightButton, new GridBagConstraints(2, 0, 1, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
    add(heightPanel, new GridBagConstraints(1, row, 2, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, fieldInsets, 0, 0));
    row++;
    JLabel note = new JLabel("<html><body style='width: 330px'>The heights are measured from the floor of the level, negative "
        + "under it. A run whose points are changed stays where it is when a device moves.</body></html>");
    note.setForeground(Color.GRAY);
    note.setFont(note.getFont().deriveFont(note.getFont().getSize2D() - 1));
    add(note, new GridBagConstraints(0, row, 3, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(2, 0, 0, 0), 0, 0));
    setBorder(BorderFactory.createEmptyBorder(4, 2, 2, 2));
  }

  // ---- The table of the points ----

  private double [][] getPoints() {
    double [][] points = new double [this.pointsModel.getRowCount()][3];
    for (int i = 0; i < points.length; i++) {
      for (int j = 0; j < 3; j++) {
        Object value = this.pointsModel.getValueAt(i, j + 1);
        points [i][j] = value instanceof Number ? ((Number)value).doubleValue() : 0;
      }
    }
    return points;
  }

  private boolean isPointsChanged() {
    double [][] points = getPoints();
    if (points.length != this.run.points.length) {
      return true;
    }
    for (int i = 0; i < points.length; i++) {
      for (int j = 0; j < 3; j++) {
        if (Math.abs(points [i][j] - this.run.points [i][j]) > 0.05) {
          return true;
        }
      }
    }
    return false;
  }

  private void updateLength() {
    double [][] points = getPoints();
    double length = 0;
    for (int i = 1; i < points.length; i++) {
      length += Math.sqrt(Math.pow(points [i][0] - points [i - 1][0], 2) + Math.pow(points [i][1] - points [i - 1][1], 2)
          + Math.pow(points [i][2] - points [i - 1][2], 2));
    }
    this.lengthLabel.setText(String.format(Locale.US, "%.2f m", length / 100) + "  (" + points.length + " points)");
    this.removeButton.setEnabled(points.length > 2);
  }

  private void pointsChanged() {
    if (this.updating) {
      return;
    }
    updateLength();
    if (!this.statusChosen && isPointsChanged() && this.statusComboBox.getSelectedIndex() == 2) {
      // Points given by hand aren't assumed any more
      this.updating = true;
      this.statusComboBox.setSelectedIndex(0);
      this.updating = false;
    }
  }

  private void renumber() {
    this.updating = true;
    for (int i = 0; i < this.pointsModel.getRowCount(); i++) {
      this.pointsModel.setValueAt(Integer.valueOf(i + 1), i, 0);
    }
    this.updating = false;
    pointsChanged();
  }

  private void stopEditing() {
    if (this.pointsTable.isEditing()) {
      this.pointsTable.getCellEditor().stopCellEditing();
    }
  }

  private void addPoint() {
    stopEditing();
    int row = this.pointsTable.getSelectedRow();
    int count = this.pointsModel.getRowCount();
    if (row < 0) {
      row = count - 1;
    }
    double [][] points = getPoints();
    // Halfway to the next point, or a little farther than the last one
    double [] point = row + 1 < count
        ? new double [] {(points [row][0] + points [row + 1][0]) / 2, (points [row][1] + points [row + 1][1]) / 2,
                         (points [row][2] + points [row + 1][2]) / 2}
        : new double [] {points [row][0] + 50, points [row][1], points [row][2]};
    this.updating = true;
    this.pointsModel.insertRow(row + 1, new Object [] {Integer.valueOf(row + 2), Double.valueOf(Math.round(point [0] * 10) / 10.),
        Double.valueOf(Math.round(point [1] * 10) / 10.), Double.valueOf(Math.round(point [2] * 10) / 10.)});
    this.updating = false;
    renumber();
    this.pointsTable.getSelectionModel().setSelectionInterval(row + 1, row + 1);
  }

  private void removePoint() {
    stopEditing();
    int row = this.pointsTable.getSelectedRow();
    if (row < 0) {
      row = this.pointsModel.getRowCount() - 1;
    }
    if (this.pointsModel.getRowCount() > 2) {
      this.updating = true;
      this.pointsModel.removeRow(row);
      this.updating = false;
      renumber();
      int selected = Math.min(row, this.pointsModel.getRowCount() - 1);
      this.pointsTable.getSelectionModel().setSelectionInterval(selected, selected);
    }
  }

  private void setHeights() {
    stopEditing();
    try {
      double height = Double.parseDouble(this.heightField.getText().trim().replace(',', '.'));
      if (height < -1000 || height > 3000) {
        throw new NumberFormatException();
      }
      this.updating = true;
      for (int i = 0; i < this.pointsModel.getRowCount(); i++) {
        this.pointsModel.setValueAt(Double.valueOf(height), i, 3);
      }
      this.updating = false;
      pointsChanged();
    } catch (NumberFormatException ex) {
      this.heightField.requestFocusInWindow();
      this.heightField.selectAll();
    }
  }

  // ---- Applying ----

  /**
   * Returns the command that gives the run what this panel shows, or <code>null</code> if nothing changed.
   */
  public Map<String, Object> getCommand() {
    stopEditing();
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "modify_run");
    command.put("id", HomeItemIds.getId(this.piece));
    String system = (String)this.systemComboBox.getSelectedItem();
    boolean systemChanged = !system.equals(this.run.system);
    if (systemChanged) {
      command.put("system", system);
    }
    Object size = this.sizeComboBox.getEditor().getItem();
    String sizeText = size != null ? size.toString().trim() : "";
    if (sizeText.length() > 0 && (systemChanged || !sizeText.equals(this.run.size))) {
      command.put("size", sizeText);
    }
    boolean pointsChanged = isPointsChanged();
    String status = STATUSES [this.statusComboBox.getSelectedIndex()];
    if (!status.equals(this.run.status) || pointsChanged) {
      command.put("status", status);
    }
    Object circuit = this.circuitComboBox.getEditor().getItem();
    String circuitText = circuit != null ? circuit.toString().trim() : "";
    if (!circuitText.equals(this.run.circuit != null ? this.run.circuit : "")) {
      command.put("circuit", circuitText.length() > 0 ? (Object)circuitText : Boolean.FALSE);
    }
    End from = (End)this.fromComboBox.getSelectedItem();
    if (from != null && from.device != this.run.from) {
      command.put("from", from.device != null ? (Object)HomeItemIds.getId(from.device) : Boolean.FALSE);
    }
    End to = (End)this.toComboBox.getSelectedItem();
    if (to != null && to.device != this.run.to) {
      command.put("to", to.device != null ? (Object)HomeItemIds.getId(to.device) : Boolean.FALSE);
    }
    if (pointsChanged) {
      List<Object> points = new ArrayList<Object>();
      for (double [] point : getPoints()) {
        List<Object> coordinates = new ArrayList<Object>();
        for (double coordinate : point) {
          coordinates.add(Double.valueOf(coordinate));
        }
        points.add(coordinates);
      }
      command.put("points", points);
    }
    return command.size() > 2 ? command : null;
  }

  /**
   * Changes the run as this panel shows it.
   * @return what couldn't be done, or <code>null</code> if the run was changed or had nothing to change
   */
  public String apply() {
    Map<String, Object> command = getCommand();
    if (command != null) {
      String answer = this.runner.run(command);
      for (String line : answer.split("\n")) {
        if (line.startsWith("Couldn't") || line.startsWith("Ignored")) {
          return line;
        }
      }
    }
    return null;
  }

  /**
   * Shows the properties of a run in a dialog box, and changes the run if they are confirmed.
   * @return <code>true</code> if the run was changed
   */
  public static boolean showDialog(Component parent, Home home, HomePieceOfFurniture piece, SystemsPalette.CommandRunner runner) {
    if (HomeSystems.getRun(home, piece) == null) {
      return false;
    }
    RunPropertiesPanel panel = new RunPropertiesPanel(home, piece, runner);
    String title = "Run " + HomeItemIds.getId(piece) + " - " + piece.getName();
    while (JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
        == JOptionPane.OK_OPTION) {
      boolean changed = panel.getCommand() != null;
      String problem = panel.apply();
      if (problem == null) {
        return changed;
      }
      JOptionPane.showMessageDialog(parent, "<html><body style='width: 380px'>"
          + problem.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>", title, JOptionPane.WARNING_MESSAGE);
    }
    return false;
  }
}

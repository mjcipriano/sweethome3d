/*
 * CircuitDirectoryPanel.java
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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumn;

import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.SelectionEvent;
import com.eteks.sweethome3d.model.SelectionListener;
import com.eteks.sweethome3d.viewcontroller.HomeCircuits;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * The circuits of a panel, laid out as the directory card of its door: the odd spaces at the left and the
 * even ones at the right, each with its circuit, its breaker, its devices and its load. A circuit is
 * added by typing in a free space and changed in its cells; the buttons put the devices selected in the
 * plan on a circuit, route its cables, enter a directory that was typed or pasted and print the card.
 * Each change is a command of the assistant, undone by Edit &gt; Undo.
 * @author Sweet Home 3D
 */
public class CircuitDirectoryPanel extends JPanel {
  /**
   * What this panel asks to the window that shows it.
   */
  public interface Host {
    /**
     * Lets the user place a panel on a wall of the plan with a click.
     * @param options the amperes, the spaces and the label of the panel, as <code>add_device</code> takes them
     */
    public void placePanel(Map<String, Object> options);
  }

  private static final int HALF_COLUMNS = 8;
  private static final int SPACE = 0;
  private static final int NAME = 1;
  private static final int DESCRIPTION = 2;
  private static final int AMPS = 3;
  private static final int POLES = 4;
  private static final int PROTECTION = 5;
  private static final int DEVICES = 6;
  private static final int LOAD = 7;
  private static final String [] COLUMN_NAMES = {"#", "Circuit", "Description", "Amps", "Poles", "Protection", "Dev.", "Load"};
  private static final String [] COLUMN_TIPS = {
      "The space of the breaker in the panel; two numbers as 5/7 for a breaker with two poles",
      "The name of the circuit, as the devices and the cables name it",
      "What the circuit feeds, as it is written on the door of the panel",
      "The size of the breaker in amperes",
      "1 pole (120 V) or 2 poles (240 V, two spaces)",
      "Arc fault (AFCI) or ground fault (GFCI) protection of the breaker",
      "The count of devices on the circuit",
      "The load of its devices in VA and in percent of the breaker; over 80 % is marked"};
  private static final int [] COLUMN_WIDTHS = {34, 64, 170, 48, 44, 78, 40, 126};
  private static final String [] PROTECTIONS = {"", "AFCI", "GFCI", "AFCI/GFCI"};
  private static final Color FREE_COLOR = new Color(0x9AA0A6);
  private static final Color OVER_COLOR = new Color(0xB3261E);
  private static final Color OVER_BACKGROUND = new Color(0xFDECEA);
  private static final Color TWO_POLES_BACKGROUND = new Color(0xEEF3FB);
  private static final Color SEPARATOR_COLOR = new Color(0xD5D8DC);
  private static final String HINT = "Type in a free space to add a circuit there. Double-click a cell to change it.";

  private final Home                          home;
  private final PlanComponent                 plan;
  private final SystemsPalette.CommandsRunner runner;
  private final Host                          host;
  private final JComboBox      panelComboBox = new JComboBox();
  private final JButton        addPanelButton = new JButton("Add a panel...");
  private final JLabel         summaryLabel = new JLabel(" ");
  private final DirectoryModel model = new DirectoryModel();
  private final JTable         table = new JTable(this.model);
  private final JLabel         statusLabel = new JLabel(HINT);
  private final JButton        addButton = new JButton("Add a circuit");
  private final JButton        deleteButton = new JButton("Delete");
  private final JButton        assignButton = new JButton("Assign selected devices");
  private final JButton        routeButton = new JButton("Route this circuit");
  private final JComboBox      highlightComboBox = new JComboBox();
  private final JButton        importButton = new JButton("Import a directory...");
  private final JButton        printButton = new JButton("Print / copy...");
  private boolean              updating;

  /**
   * A panel of the home in the list of the panels, or the circuits that have none.
   */
  private static final class PanelItem {
    final HomePieceOfFurniture panel;

    PanelItem(HomePieceOfFurniture panel) {
      this.panel = panel;
    }

    @Override
    public String toString() {
      if (this.panel == null) {
        return "Circuits without panel";
      }
      int amps = HomeCircuits.getPanelAmps(this.panel);
      int spaces = HomeCircuits.getPanelSpaces(this.panel);
      return this.panel.getName() + "  (" + HomeItemIds.getId(this.panel) + ")"
          + (amps > 0 ? "  -  " + amps + " A" : "") + (spaces > 0 ? (amps > 0 ? ", " : "  -  ") + spaces + " spaces" : "");
    }
  }

  /**
   * The card: a row for an odd space and the even one beside it, then the circuits that have no space.
   */
  private final class DirectoryModel extends AbstractTableModel {
    private List<HomeCircuits.Slot []>  rows = new ArrayList<HomeCircuits.Slot []>();
    private List<HomeCircuits.Circuit>  withoutSpace = new ArrayList<HomeCircuits.Circuit>();

    void update() {
      HomePieceOfFurniture panel = getPanel();
      this.rows = HomeCircuits.getDirectory(home, panel);
      this.withoutSpace = HomeCircuits.getCircuitsWithoutSpace(home, panel);
      fireTableDataChanged();
    }

    public int getRowCount() {
      return this.rows.size() + this.withoutSpace.size();
    }

    public int getColumnCount() {
      return 2 * HALF_COLUMNS + 1;
    }

    @Override
    public String getColumnName(int column) {
      return column == HALF_COLUMNS ? "" : COLUMN_NAMES [getField(column)];
    }

    int getField(int column) {
      return column < HALF_COLUMNS ? column : column - HALF_COLUMNS - 1;
    }

    /**
     * Returns the space shown in a cell, or <code>null</code> between the two halves and beside a circuit without space.
     */
    HomeCircuits.Slot getSlot(int row, int column) {
      if (column == HALF_COLUMNS || row < 0 || row >= this.rows.size()) {
        return null;
      }
      return this.rows.get(row) [column < HALF_COLUMNS ? 0 : 1];
    }

    HomeCircuits.Circuit getCircuit(int row, int column) {
      if (row >= this.rows.size() && row < getRowCount()) {
        return column < HALF_COLUMNS ? this.withoutSpace.get(row - this.rows.size()) : null;
      }
      HomeCircuits.Slot slot = getSlot(row, column);
      return slot != null ? slot.circuit : null;
    }

    public Object getValueAt(int row, int column) {
      if (column == HALF_COLUMNS) {
        return "";
      }
      int field = getField(column);
      HomeCircuits.Slot slot = getSlot(row, column);
      HomeCircuits.Circuit circuit = getCircuit(row, column);
      if (field == SPACE) {
        return slot != null ? String.valueOf(slot.space) : circuit != null ? "-" : "";
      } else if (circuit == null) {
        return field == NAME && slot != null ? "free" : "";
      }
      switch (field) {
        case NAME :
          return circuit.name;
        case DESCRIPTION :
          String description = circuit.description != null ? circuit.description : "";
          if (slot != null && circuit.spaces.length > 1) {
            description += (description.length() > 0 ? "  " : "") + "(2-pole " + circuit.spaces [0] + "/" + circuit.spaces [1] + ")";
          }
          if (slot != null) {
            for (HomeCircuits.Circuit other : slot.sharing) {
              description += "  & " + (other.description != null ? other.description : other.name) + " [" + other.name + "]";
            }
          }
          return description;
        case AMPS :
          return format(circuit.amps) + " A";
        case POLES :
          return String.valueOf(circuit.poles);
        case PROTECTION :
          return circuit.getProtection();
        case DEVICES :
          return String.valueOf(circuit.deviceCount);
        default :
          return format(circuit.load) + " VA   " + circuit.getLoadPercent() + " %";
      }
    }

    @Override
    public boolean isCellEditable(int row, int column) {
      if (column == HALF_COLUMNS) {
        return false;
      }
      int field = getField(column);
      HomeCircuits.Circuit circuit = getCircuit(row, column);
      return circuit != null ? field <= PROTECTION : getSlot(row, column) != null && (field == NAME || field == DESCRIPTION);
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
      String text = value != null ? value.toString().trim() : "";
      int field = getField(column);
      HomeCircuits.Slot slot = getSlot(row, column);
      HomeCircuits.Circuit circuit = getCircuit(row, column);
      if (circuit == null) {
        if (slot != null && text.length() > 0 && !(field == NAME && text.equals("free"))) {
          // A circuit in a free space, named as typed or by its space
          addCircuit(slot.space, field == NAME ? text : null, field == DESCRIPTION ? text : null);
        }
        return;
      }
      Map<String, Object> command = new LinkedHashMap<String, Object>();
      command.put("action", "modify_circuit");
      command.put("name", circuit.name);
      switch (field) {
        case SPACE :
          if (text.equals(getValueAt(row, column)) || text.equals("-") && circuit.spaces.length == 0) {
            return;
          } else if (!text.matches("\\d{1,3}(\\s*[/,&+-]\\s*\\d{1,3})?")) {
            setStatus("A space is a number, or two as 5/7 for a breaker with two poles.", true);
            return;
          }
          command.put("breaker", text);
          command.put("poles", Integer.valueOf(text.matches("\\d+") ? 1 : 2));
          break;
        case NAME :
          if (text.length() == 0 || text.equals(circuit.name)) {
            return;
          }
          command.put("rename", text);
          break;
        case DESCRIPTION :
          // What the cell adds about the poles and the other circuits of the space isn't its description
          text = text.replaceFirst("\\s*\\(2-pole \\d+/\\d+\\).*$", "").replaceFirst("\\s+& .*\\[.*\\]$", "").trim();
          if (text.equals(circuit.description != null ? circuit.description : "")) {
            return;
          }
          command.put("description", text);
          break;
        case AMPS :
          try {
            double amps = Double.parseDouble(text.replaceAll("(?i)\\s*a(mps?)?$", "").replace(',', '.'));
            if (amps == circuit.amps) {
              return;
            }
            command.put("amps", Double.valueOf(amps));
          } catch (NumberFormatException ex) {
            setStatus("The amperes of a breaker are a number, as 20.", true);
            return;
          }
          break;
        case POLES :
          int poles = text.startsWith("2") ? 2 : 1;
          if (poles == circuit.poles) {
            return;
          }
          command.put("poles", Integer.valueOf(poles));
          if (circuit.spaces.length > 0) {
            if (poles == 2) {
              // The second pole takes the space under the first one, at the same side
              int second = circuit.spaces [0] + 2;
              if (!isFree(second)) {
                setStatus("A breaker with two poles takes the space " + second + " too, which isn't free.", true);
                return;
              }
              command.put("breaker", circuit.spaces [0] + "/" + second);
            } else {
              command.put("breaker", Integer.valueOf(circuit.spaces [0]));
            }
          }
          break;
        case PROTECTION :
          if (text.equals(circuit.getProtection())) {
            return;
          }
          command.put("afci", Boolean.valueOf(text.contains("AFCI")));
          command.put("gfci", Boolean.valueOf(text.contains("GFCI")));
          break;
        default :
          return;
      }
      run(command);
    }

    boolean isFree(int space) {
      for (HomeCircuits.Slot [] row : this.rows) {
        for (HomeCircuits.Slot slot : row) {
          if (slot.space == space) {
            return slot.isFree();
          }
        }
      }
      // Beyond the last row of the card
      return HomeCircuits.getPanelSpaces(getPanel()) == 0 || space <= HomeCircuits.getPanelSpaces(getPanel());
    }

    int getFirstFreeSpace() {
      for (HomeCircuits.Slot [] row : this.rows) {
        for (HomeCircuits.Slot slot : row) {
          if (slot.isFree()) {
            return slot.space;
          }
        }
      }
      return this.rows.size() * 2 + 1;
    }
  }

  /**
   * Draws the cells of the card: free spaces in gray, the second space of a breaker with two poles as
   * the first one, and the load of a circuit over a bar that turns red over 80 %.
   */
  private final class DirectoryRenderer extends DefaultTableCellRenderer {
    private int     percent = -1;
    private boolean separator;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
      super.getTableCellRendererComponent(table, value, false, false, row, column);
      int field = model.getField(column);
      HomeCircuits.Slot slot = model.getSlot(row, column);
      HomeCircuits.Circuit circuit = model.getCircuit(row, column);
      this.separator = column == HALF_COLUMNS;
      this.percent = -1;
      setFont(table.getFont());
      setForeground(table.getForeground());
      setBackground(table.getBackground());
      setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
      setHorizontalAlignment(field == SPACE || field == POLES || field == DEVICES ? SwingConstants.CENTER
          : field == AMPS || field == LOAD ? SwingConstants.RIGHT : SwingConstants.LEFT);
      setToolTipText(null);
      if (this.separator) {
        setBackground(SEPARATOR_COLOR);
        return this;
      }
      if (field == SPACE) {
        setFont(table.getFont().deriveFont(Font.BOLD));
      }
      boolean selectedHalf = isSelectedCircuit(row, column);
      if (circuit == null) {
        setForeground(FREE_COLOR);
        if (field == NAME) {
          setFont(table.getFont().deriveFont(Font.ITALIC));
        }
      } else {
        if (circuit.poles == 2) {
          setBackground(TWO_POLES_BACKGROUND);
        }
        if (slot != null && slot.secondPole && field != SPACE) {
          // The same breaker as the space over it
          setForeground(FREE_COLOR);
        }
        if (field == LOAD) {
          this.percent = circuit.getLoadPercent();
        }
        if (circuit.isOverloaded()) {
          setBackground(OVER_BACKGROUND);
          if (field == LOAD || field == NAME) {
            setForeground(OVER_COLOR);
            setFont(table.getFont().deriveFont(Font.BOLD));
          }
          setToolTipText("Over " + HomeCircuits.MAX_LOAD_PERCENT + " % of its " + format(circuit.amps) + " A breaker: "
              + format(circuit.load) + " of " + format(circuit.amps * circuit.voltage) + " VA");
        }
        if (field == DESCRIPTION && value != null && value.toString().length() > 24) {
          setToolTipText(value.toString());
        }
      }
      if (selectedHalf) {
        setBackground(table.getSelectionBackground());
        setForeground(circuit != null && circuit.isOverloaded() && (field == LOAD || field == NAME) ? OVER_COLOR
            : table.getSelectionForeground());
      }
      return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      if (this.percent >= 0) {
        // The part of the breaker that is used, along the bottom of the cell
        int width = getWidth() - 12;
        g.setColor(new Color(0xE3E6EA));
        g.fillRect(6, getHeight() - 5, width, 3);
        g.setColor(this.percent > HomeCircuits.MAX_LOAD_PERCENT ? OVER_COLOR : new Color(0x3C8D5A));
        g.fillRect(6, getHeight() - 5, Math.min(width, Math.round(width * this.percent / 100f)), 3);
        g.setColor(new Color(0x80868B));
        int limit = 6 + Math.round(width * HomeCircuits.MAX_LOAD_PERCENT / 100f);
        g.drawLine(limit, getHeight() - 7, limit, getHeight() - 2);
      }
    }
  }

  /**
   * @param plan   the plan that highlights the circuit chosen, or <code>null</code>
   * @param runner runs the commands that change the circuits
   * @param host   places a panel in the plan, or <code>null</code>
   */
  public CircuitDirectoryPanel(Home home, PlanComponent plan, SystemsPalette.CommandsRunner runner, Host host) {
    super(new GridBagLayout());
    this.home = home;
    this.plan = plan;
    this.runner = runner;
    this.host = host;
    HomeItemIds.ensureIds(home);
    createComponents();
    layoutComponents();
    refresh();
  }

  private void createComponents() {
    this.table.setRowHeight(this.table.getRowHeight() + 12);
    this.table.setCellSelectionEnabled(true);
    this.table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    this.table.getTableHeader().setReorderingAllowed(false);
    this.table.setShowVerticalLines(false);
    this.table.setGridColor(new Color(0xE3E6EA));
    this.table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
    this.table.setFillsViewportHeight(true);
    DirectoryRenderer renderer = new DirectoryRenderer();
    JComboBox ampsEditor = new JComboBox(new Object [] {"15", "20", "25", "30", "40", "50", "60", "100"});
    ampsEditor.setEditable(true);
    for (int column = 0; column < this.table.getColumnCount(); column++) {
      TableColumn tableColumn = this.table.getColumnModel().getColumn(column);
      tableColumn.setCellRenderer(renderer);
      if (column == HALF_COLUMNS) {
        tableColumn.setMinWidth(5);
        tableColumn.setMaxWidth(5);
        continue;
      }
      int field = this.model.getField(column);
      tableColumn.setPreferredWidth(COLUMN_WIDTHS [field]);
      if (field != DESCRIPTION) {
        tableColumn.setMinWidth(COLUMN_WIDTHS [field] - 6);
        tableColumn.setMaxWidth(field == NAME ? 140 : COLUMN_WIDTHS [field] + 30);
      }
      DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
          @Override
          public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            Component component = table.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(table, value, selected, focus, row, column);
            if (component instanceof JLabel) {
              int field = model.getField(column);
              ((JLabel)component).setHorizontalAlignment(field == NAME || field == DESCRIPTION || field == PROTECTION
                  ? SwingConstants.LEFT : SwingConstants.CENTER);
              ((JComponent)component).setToolTipText(COLUMN_TIPS [field]);
            }
            return component;
          }
        };
      tableColumn.setHeaderRenderer(headerRenderer);
      if (field == AMPS) {
        tableColumn.setCellEditor(new DefaultCellEditor(ampsEditor) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean selected, int row, int column) {
              return super.getTableCellEditorComponent(table, value != null ? value.toString().replace(" A", "") : "", selected, row, column);
            }
          });
      } else if (field == POLES) {
        tableColumn.setCellEditor(new DefaultCellEditor(new JComboBox(new Object [] {"1", "2"})));
      } else if (field == PROTECTION) {
        tableColumn.setCellEditor(new DefaultCellEditor(new JComboBox(PROTECTIONS)));
      } else {
        JTextField field1 = new JTextField();
        DefaultCellEditor editor = new DefaultCellEditor(field1) {
            @Override
            public Component getTableCellEditorComponent(JTable table, Object value, boolean selected, int row, int column) {
              // A free space starts empty
              return super.getTableCellEditorComponent(table, model.getCircuit(row, column) == null && !"-".equals(value)
                  && model.getField(column) != SPACE ? "" : value, selected, row, column);
            }
          };
        editor.setClickCountToStart(2);
        tableColumn.setCellEditor(editor);
      }
    }
    ListSelectionListener selectionListener = new ListSelectionListener() {
        public void valueChanged(ListSelectionEvent ev) {
          if (!ev.getValueIsAdjusting() && !updating) {
            circuitSelected();
          }
        }
      };
    this.table.getSelectionModel().addListSelectionListener(selectionListener);
    this.table.getColumnModel().getSelectionModel().addListSelectionListener(selectionListener);
    this.table.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteCircuit");
    this.table.getActionMap().put("deleteCircuit", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          deleteCircuit();
        }
      });

    this.panelComboBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (!updating) {
            refresh();
          }
        }
      });
    this.addPanelButton.setToolTipText("Asks the amperes and the spaces of a panel, then a click on a wall of the plan places it");
    this.addPanelButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          addPanel();
        }
      });
    this.addButton.setToolTipText("Starts a circuit in the selected free space, or in the first one that is free");
    this.addButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          startCircuit();
        }
      });
    this.deleteButton.setToolTipText("Deletes the selected circuit; its devices stay, without circuit");
    this.deleteButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          deleteCircuit();
        }
      });
    this.assignButton.setToolTipText("Puts the devices selected in the plan on the selected circuit");
    this.assignButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          assignSelectedDevices();
        }
      });
    this.routeButton.setToolTipText("Joins the devices of the selected circuit by cables from its panel, along the walls");
    this.routeButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          routeCircuit();
        }
      });
    this.highlightComboBox.setToolTipText("The plan keeps the colors of the devices and of the cables of this circuit and dims "
        + "the other systems; Escape in the plan ends it");
    this.highlightComboBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (!updating) {
            Object circuit = highlightComboBox.getSelectedItem();
            setHighlightedCircuit(highlightComboBox.getSelectedIndex() > 0 && circuit != null ? circuit.toString() : null, false);
          }
        }
      });
    this.importButton.setToolTipText("Enters the lines of a directory typed or pasted, after showing what they would change");
    this.importButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          importDirectory();
        }
      });
    this.printButton.setToolTipText("The directory in two columns, as on the door of the panel, to copy or to print");
    this.printButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          showDirectoryText();
        }
      });

    // What changes out of this panel: the circuits, the devices and the selection of the plan
    this.home.addPropertyChangeListener(HomeCircuits.CIRCUITS_PROPERTY, new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          refreshLater();
        }
      });
    this.home.addFurnitureListener(new CollectionListener<HomePieceOfFurniture>() {
        public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
          refreshLater();
        }
      });
    this.home.addSelectionListener(new SelectionListener() {
        public void selectionChanged(SelectionEvent ev) {
          updateButtons();
        }
      });
    if (this.plan != null) {
      this.plan.addPropertyChangeListener("highlightedCircuit", new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            // Escape in the plan ended it, or the menu chose an other one
            updateHighlightComboBox();
          }
        });
    }
    setNames();
  }

  private void setNames() {
    this.panelComboBox.setName("panel");
    this.addPanelButton.setName("addPanel");
    this.summaryLabel.setName("summary");
    this.table.setName("directory");
    this.statusLabel.setName("status");
    this.addButton.setName("addCircuit");
    this.deleteButton.setName("deleteCircuit");
    this.assignButton.setName("assignDevices");
    this.routeButton.setName("routeCircuit");
    this.highlightComboBox.setName("highlight");
    this.importButton.setName("importDirectory");
    this.printButton.setName("printDirectory");
  }

  private void layoutComponents() {
    setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    JPanel north = new JPanel(new GridBagLayout());
    north.add(new JLabel("Panel"), new GridBagConstraints(0, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 8), 0, 0));
    this.panelComboBox.setPrototypeDisplayValue("Main panel  (F1234)  -  200 A, 40 spaces");
    north.add(this.panelComboBox, new GridBagConstraints(1, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 8), 0, 0));
    north.add(this.addPanelButton, new GridBagConstraints(2, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, 0, 16), 0, 0));
    this.summaryLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    north.add(this.summaryLabel, new GridBagConstraints(3, 0, 1, 1, 1, 0, GridBagConstraints.LINE_END,
        GridBagConstraints.HORIZONTAL, new Insets(0, 0, 0, 0), 0, 0));
    add(north, new GridBagConstraints(0, 0, 1, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(0, 0, 8, 0), 0, 0));

    JScrollPane scrollPane = new JScrollPane(this.table);
    int width = 5 + 24;
    for (int columnWidth : COLUMN_WIDTHS) {
      width += 2 * columnWidth;
    }
    scrollPane.setPreferredSize(new Dimension(width, 12 * this.table.getRowHeight() + 26));
    add(scrollPane, new GridBagConstraints(0, 1, 1, 1, 1, 1, GridBagConstraints.CENTER,
        GridBagConstraints.BOTH, new Insets(0, 0, 6, 0), 0, 0));

    this.statusLabel.setForeground(new Color(0x5F6368));
    add(this.statusLabel, new GridBagConstraints(0, 2, 1, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(0, 2, 8, 0), 0, 0));

    JPanel circuitButtons = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    circuitButtons.add(this.addButton);
    circuitButtons.add(this.deleteButton);
    circuitButtons.add(Box.createHorizontalStrut(10));
    circuitButtons.add(this.assignButton);
    circuitButtons.add(this.routeButton);
    JPanel otherButtons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
    otherButtons.add(new JLabel("Highlight in the plan"));
    this.highlightComboBox.setPrototypeDisplayValue("No circuit      ");
    otherButtons.add(this.highlightComboBox);
    otherButtons.add(Box.createHorizontalStrut(10));
    otherButtons.add(this.importButton);
    otherButtons.add(this.printButton);
    JPanel south = new JPanel(new BorderLayout());
    south.add(circuitButtons, BorderLayout.WEST);
    south.add(otherButtons, BorderLayout.EAST);
    add(south, new GridBagConstraints(0, 3, 1, 1, 1, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.HORIZONTAL, new Insets(0, -6, 0, -6), 0, 0));
  }

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
  }

  // ---- What is shown ----

  /**
   * Returns the panel whose directory is shown, or <code>null</code> for the circuits without panel.
   */
  public HomePieceOfFurniture getPanel() {
    Object item = this.panelComboBox.getSelectedItem();
    return item instanceof PanelItem ? ((PanelItem)item).panel : null;
  }

  /**
   * Shows the directory of a panel of the home.
   */
  public void setPanel(HomePieceOfFurniture panel) {
    for (int i = 0; i < this.panelComboBox.getItemCount(); i++) {
      if (((PanelItem)this.panelComboBox.getItemAt(i)).panel == panel) {
        this.panelComboBox.setSelectedIndex(i);
        return;
      }
    }
  }

  public JTable getTable() {
    return this.table;
  }

  private boolean refreshAsked;
  private boolean running;

  private void refreshLater() {
    // A change of this panel shows at once
    if (!this.refreshAsked && !this.running) {
      this.refreshAsked = true;
      javax.swing.SwingUtilities.invokeLater(new Runnable() {
          public void run() {
            refreshAsked = false;
            if (!table.isEditing()) {
              refresh();
            }
          }
        });
    }
  }

  /**
   * Reads the panels and the circuits of the home again, and keeps the space that was selected.
   */
  public void refresh() {
    if (this.table.isEditing()) {
      this.table.getCellEditor().cancelCellEditing();
    }
    int selectedRow = this.table.getSelectedRow();
    int selectedColumn = this.table.getSelectedColumn();
    this.updating = true;
    try {
      HomePieceOfFurniture panel = getPanel();
      boolean hadItems = this.panelComboBox.getItemCount() > 0;
      List<HomePieceOfFurniture> panels = HomeCircuits.getPanels(this.home);
      DefaultComboBoxModel comboBoxModel = new DefaultComboBoxModel();
      PanelItem selected = null;
      for (HomePieceOfFurniture other : panels) {
        PanelItem item = new PanelItem(other);
        comboBoxModel.addElement(item);
        if (other == panel && hadItems) {
          selected = item;
        }
      }
      if (panels.isEmpty() || !HomeCircuits.getCircuits(this.home, null).isEmpty()) {
        PanelItem item = new PanelItem(null);
        comboBoxModel.addElement(item);
        if (panel == null && hadItems) {
          selected = item;
        }
      }
      this.panelComboBox.setModel(comboBoxModel);
      this.panelComboBox.setSelectedItem(selected != null ? selected : comboBoxModel.getElementAt(0));
      this.model.update();
      if (selectedRow >= 0 && selectedRow < this.table.getRowCount() && selectedColumn >= 0) {
        this.table.changeSelection(selectedRow, selectedColumn, false, false);
      }
      updateSummary();
      updateHighlightComboBox();
    } finally {
      this.updating = false;
    }
    updateButtons();
  }

  private void updateSummary() {
    HomePieceOfFurniture panel = getPanel();
    int spaces = this.model.rows.size() * 2;
    int used = 0;
    for (HomeCircuits.Slot [] row : this.model.rows) {
      used += (row [0].isFree() ? 0 : 1) + (row [1].isFree() ? 0 : 1);
    }
    double load = 0;
    int over = 0;
    List<HomeCircuits.Circuit> circuits = HomeCircuits.getCircuits(this.home, panel);
    for (HomeCircuits.Circuit circuit : circuits) {
      load += circuit.load;
      over += circuit.isOverloaded() ? 1 : 0;
    }
    this.summaryLabel.setText("<html>" + circuits.size() + (circuits.size() == 1 ? " circuit" : " circuits") + " &nbsp;&middot;&nbsp; "
        + (spaces > 0 ? used + " of " + spaces + " spaces used &nbsp;&middot;&nbsp; " : "")
        + format(load) + " VA connected"
        + (over > 0 ? " &nbsp;&middot;&nbsp; <font color='#B3261E'><b>" + over + " over " + HomeCircuits.MAX_LOAD_PERCENT + " %</b></font>" : "")
        + "</html>");
  }

  private void updateHighlightComboBox() {
    boolean wasUpdating = this.updating;
    this.updating = true;
    DefaultComboBoxModel comboBoxModel = new DefaultComboBoxModel();
    comboBoxModel.addElement("No circuit");
    String highlighted = this.plan != null ? this.plan.getHighlightedCircuit() : null;
    Object selected = comboBoxModel.getElementAt(0);
    for (String name : HomeSystems.getCircuitNames(this.home)) {
      comboBoxModel.addElement(name);
      if (name.equalsIgnoreCase(highlighted)) {
        selected = name;
      }
    }
    this.highlightComboBox.setModel(comboBoxModel);
    this.highlightComboBox.setSelectedItem(selected);
    this.highlightComboBox.setEnabled(this.plan != null);
    this.updating = wasUpdating;
  }

  private void setStatus(String text, boolean problem) {
    this.statusLabel.setForeground(problem ? OVER_COLOR : new Color(0x5F6368));
    this.statusLabel.setText(text);
    this.statusLabel.setToolTipText(text.length() > 110 ? text : null);
  }

  /**
   * Returns what this panel tells under its table: a hint, or what the last change did.
   */
  public String getStatus() {
    return this.statusLabel.getText();
  }

  // ---- The selected circuit ----

  /**
   * Returns the circuit of the selected cell, or <code>null</code>.
   */
  public HomeCircuits.Circuit getSelectedCircuit() {
    int row = this.table.getSelectedRow();
    int column = this.table.getSelectedColumn();
    return row >= 0 && column >= 0 ? this.model.getCircuit(row, column) : null;
  }

  /**
   * Returns the space of the selected cell, or 0.
   */
  public int getSelectedSpace() {
    int row = this.table.getSelectedRow();
    int column = this.table.getSelectedColumn();
    HomeCircuits.Slot slot = row >= 0 && column >= 0 ? this.model.getSlot(row, column) : null;
    return slot != null ? slot.space : 0;
  }

  private boolean isSelectedCircuit(int row, int column) {
    int selectedRow = this.table.getSelectedRow();
    int selectedColumn = this.table.getSelectedColumn();
    if (selectedRow < 0 || selectedColumn < 0 || selectedColumn == HALF_COLUMNS || column == HALF_COLUMNS
        || selectedColumn < HALF_COLUMNS != column < HALF_COLUMNS) {
      return false;
    }
    // The two spaces of a breaker with two poles are selected together
    HomeCircuits.Circuit selected = this.model.getCircuit(selectedRow, selectedColumn);
    return row == selectedRow || selected != null && selected == this.model.getCircuit(row, column);
  }

  private void selectCell(int row, int column) {
    this.table.changeSelection(row, column, false, false);
  }

  /**
   * Selects the space of a number in the card.
   */
  public void selectSpace(int space) {
    for (int row = 0; row < this.model.rows.size(); row++) {
      for (int side = 0; side < 2; side++) {
        if (this.model.rows.get(row) [side].space == space) {
          selectCell(row, side * (HALF_COLUMNS + 1) + NAME);
          return;
        }
      }
    }
  }

  /**
   * Selects the cell of a circuit in the card.
   */
  public void selectCircuit(String name) {
    for (int row = 0; row < this.table.getRowCount(); row++) {
      for (int side = 0; side < 2; side++) {
        HomeCircuits.Circuit circuit = this.model.getCircuit(row, side * (HALF_COLUMNS + 1) + NAME);
        if (circuit != null && circuit.name.equalsIgnoreCase(name)) {
          selectCell(row, side * (HALF_COLUMNS + 1) + NAME);
          return;
        }
      }
    }
  }

  /**
   * Selects the devices and the cables of the circuit chosen in the plan and in the 3D view, and
   * highlights it in the plan.
   */
  private void circuitSelected() {
    this.table.repaint();
    HomeCircuits.Circuit circuit = getSelectedCircuit();
    if (circuit != null) {
      List<Selectable> items = new ArrayList<Selectable>();
      items.addAll(HomeCircuits.getDevices(this.home, circuit.name));
      items.addAll(HomeCircuits.getRuns(this.home, circuit.name));
      this.home.setSelectedItems(items);
      setHighlightedCircuit(circuit.name, true);
      int runs = HomeCircuits.getRuns(this.home, circuit.name).size();
      setStatus("\"" + circuit.name + "\": " + circuit.deviceCount + (circuit.deviceCount == 1 ? " device" : " devices")
          + (runs > 0 ? " and " + runs + (runs == 1 ? " cable" : " cables") : "") + " selected and highlighted in the plan."
          + (circuit.isOverloaded() ? "  Over " + HomeCircuits.MAX_LOAD_PERCENT + " % of its breaker." : ""), circuit.isOverloaded());
    } else {
      setStatus(HINT, false);
    }
    updateButtons();
  }

  private void setHighlightedCircuit(String circuit, boolean fromTable) {
    if (this.plan != null) {
      this.plan.setHighlightedCircuit(circuit);
    }
    if (fromTable) {
      updateHighlightComboBox();
    }
  }

  /**
   * Returns the devices selected in the plan that may be put on the selected circuit.
   */
  private List<HomePieceOfFurniture> getAssignableDevices() {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    HomeCircuits.Circuit circuit = getSelectedCircuit();
    if (circuit != null) {
      for (Selectable item : this.home.getSelectedItems()) {
        if (item instanceof HomePieceOfFurniture && HomeSystems.isDevice((HomePieceOfFurniture)item)
            && !"panel".equals(HomeSystems.getTypeName((HomePieceOfFurniture)item))
            && !circuit.name.equalsIgnoreCase(HomeSystems.getCircuit((HomePieceOfFurniture)item))) {
          devices.add((HomePieceOfFurniture)item);
        }
      }
    }
    return devices;
  }

  private void updateButtons() {
    HomeCircuits.Circuit circuit = getSelectedCircuit();
    int count = getAssignableDevices().size();
    this.deleteButton.setEnabled(circuit != null);
    this.routeButton.setEnabled(circuit != null && circuit.deviceCount > 0);
    this.assignButton.setEnabled(count > 0);
    this.assignButton.setText(count > 0 ? "Assign the " + count + " selected " + (count == 1 ? "device" : "devices")
        : "Assign selected devices");
    this.assignButton.setToolTipText(circuit == null ? "Select a circuit, then devices in the plan"
        : count > 0 ? "Puts the devices selected in the plan on the circuit \"" + circuit.name + "\""
        : "Select in the plan the devices to put on the circuit \"" + circuit.name + "\"");
    this.importButton.setEnabled(getPanel() != null || HomeCircuits.getPanels(this.home).isEmpty());
  }

  // ---- Changes ----

  /**
   * Runs a command and shows what it answers under the table.
   * @return <code>true</code> if it was done
   */
  private boolean run(Map<String, Object> command) {
    int row = this.table.getSelectedRow();
    int column = this.table.getSelectedColumn();
    String answer;
    this.running = true;
    try {
      answer = this.runner.run(command);
    } finally {
      this.running = false;
    }
    String problem = getProblem(answer);
    refresh();
    if (row >= 0 && row < this.table.getRowCount() && column >= 0) {
      this.updating = true;
      selectCell(row, column);
      this.updating = false;
      updateButtons();
    }
    if (problem != null) {
      setStatus(problem, true);
      return false;
    }
    setStatus(getSummary(answer), false);
    return true;
  }

  static String getProblem(String answer) {
    for (String line : answer.split("\n")) {
      if (line.startsWith("Couldn't") || line.startsWith("Ignored")) {
        return line;
      }
    }
    return null;
  }

  /**
   * Returns the sentence of an answer that tells what was done.
   */
  static String getSummary(String answer) {
    for (String line : answer.replace(" Use Edit > Undo to revert.", "").split("\n")) {
      if (line.trim().length() > 0 && !line.startsWith("Applied changes:") && !line.startsWith("Ids of what was created:")) {
        return line.trim();
      }
    }
    return "Done.";
  }

  /**
   * Adds a circuit whose breaker is in a space of the panel shown.
   * @param name        its name, or <code>null</code> to name it by its space
   * @param description what it feeds, or <code>null</code>
   * @return <code>true</code> if it was added
   */
  public boolean addCircuit(int space, String name, String description) {
    HomePieceOfFurniture panel = getPanel();
    if (name == null || name.trim().length() == 0) {
      // By its space, after the letter of its panel if the home has several: B-12
      List<HomePieceOfFurniture> panels = HomeCircuits.getPanels(this.home);
      String prefix = panels.size() > 1 && panel != null ? (char)('A' + panels.indexOf(panel)) + "-" : "";
      name = prefix + space;
      List<String> names = HomeSystems.getCircuitNames(this.home);
      for (char suffix = 'b'; names.contains(name) && suffix <= 'z'; suffix++) {
        name = prefix + space + suffix;
      }
    }
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "add_circuit");
    command.put("name", name.trim());
    if (panel != null) {
      command.put("panel", HomeItemIds.getId(panel));
    }
    command.put("breaker", Integer.valueOf(space));
    if (description != null && description.trim().length() > 0) {
      command.put("description", description.trim());
    }
    boolean added = run(command);
    if (added) {
      selectCircuit(name.trim());
    }
    return added;
  }

  /**
   * Starts typing the description of a circuit in the selected space if it's free, or in the first free one.
   */
  private void startCircuit() {
    int space = getSelectedSpace();
    if (space == 0 || getSelectedCircuit() != null) {
      space = this.model.getFirstFreeSpace();
    }
    if (space > this.model.rows.size() * 2) {
      // A card without free space gets a row
      addCircuit(space, null, null);
      return;
    }
    selectSpace(space);
    int row = this.table.getSelectedRow();
    int column = this.table.getSelectedColumn() - NAME + DESCRIPTION;
    if (row >= 0 && this.table.editCellAt(row, column)) {
      this.table.changeSelection(row, column, false, false);
      Component editor = this.table.getEditorComponent();
      if (editor != null) {
        editor.requestFocusInWindow();
      }
      setStatus("Type what the circuit of the space " + space + " feeds, then Enter.", false);
    }
  }

  /**
   * Deletes the selected circuit.
   */
  public void deleteCircuit() {
    HomeCircuits.Circuit circuit = getSelectedCircuit();
    if (circuit != null) {
      Map<String, Object> command = new LinkedHashMap<String, Object>();
      command.put("action", "delete_circuit");
      command.put("name", circuit.name);
      if (run(command) && this.plan != null && circuit.name.equalsIgnoreCase(this.plan.getHighlightedCircuit())) {
        setHighlightedCircuit(null, true);
      }
    }
  }

  /**
   * Puts the devices selected in the plan on the selected circuit.
   */
  public void assignSelectedDevices() {
    HomeCircuits.Circuit circuit = getSelectedCircuit();
    List<HomePieceOfFurniture> devices = getAssignableDevices();
    if (circuit != null && !devices.isEmpty()) {
      List<Object> ids = new ArrayList<Object>();
      for (HomePieceOfFurniture device : devices) {
        ids.add(HomeItemIds.getId(device));
      }
      Map<String, Object> command = new LinkedHashMap<String, Object>();
      command.put("action", "modify_circuit");
      command.put("name", circuit.name);
      command.put("devices", ids);
      run(command);
    }
  }

  /**
   * Joins the devices of the selected circuit by cables.
   */
  public void routeCircuit() {
    HomeCircuits.Circuit circuit = getSelectedCircuit();
    if (circuit != null) {
      Map<String, Object> command = new LinkedHashMap<String, Object>();
      command.put("action", "route_circuit");
      command.put("circuit", circuit.name);
      if (run(command)) {
        // Its new cables with it
        circuitSelected();
      }
    }
  }

  private void addPanel() {
    JTextField nameField = new JTextField(HomeCircuits.getPanels(this.home).isEmpty() ? "Main panel" : "Subpanel", 14);
    JComboBox ampsComboBox = new JComboBox(new Object [] {"100", "125", "150", "200", "225", "400"});
    ampsComboBox.setEditable(true);
    ampsComboBox.setSelectedItem(HomeCircuits.getPanels(this.home).isEmpty() ? "200" : "100");
    JComboBox spacesComboBox = new JComboBox(new Object [] {"12", "20", "24", "30", "40", "42"});
    spacesComboBox.setEditable(true);
    spacesComboBox.setSelectedItem(HomeCircuits.getPanels(this.home).isEmpty() ? "40" : "20");
    JPanel form = new JPanel(new GridBagLayout());
    Object [][] rows = {{"Name", nameField}, {"Main breaker (A)", ampsComboBox}, {"Spaces", spacesComboBox}};
    for (int i = 0; i < rows.length; i++) {
      form.add(new JLabel((String)rows [i][0]), new GridBagConstraints(0, i, 1, 1, 0, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 8, 10), 0, 0));
      form.add((Component)rows [i][1], new GridBagConstraints(1, i, 1, 1, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.HORIZONTAL, new Insets(0, 0, 8, 0), 0, 0));
    }
    form.add(new JLabel("Then click a wall of the plan to place it."), new GridBagConstraints(0, rows.length, 2, 1, 1, 0,
        GridBagConstraints.LINE_START, GridBagConstraints.NONE, new Insets(4, 0, 0, 0), 0, 0));
    if (JOptionPane.showConfirmDialog(this, form, "Add a panel", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
        != JOptionPane.OK_OPTION) {
      return;
    }
    Map<String, Object> options = createPanelOptions(nameField.getText(), String.valueOf(ampsComboBox.getEditor().getItem()),
        String.valueOf(spacesComboBox.getEditor().getItem()));
    if (options == null) {
      setStatus("The amperes and the spaces of a panel are numbers.", true);
    } else if (this.host != null) {
      setStatus("Click a wall of the plan to place the panel. Escape gives up.", false);
      this.host.placePanel(options);
    }
  }

  /**
   * Returns the options <code>add_device</code> takes for a panel, or <code>null</code> if its amperes
   * or its spaces aren't numbers.
   */
  static Map<String, Object> createPanelOptions(String name, String amps, String spaces) {
    try {
      Map<String, Object> options = new LinkedHashMap<String, Object>();
      if (name != null && name.trim().length() > 0) {
        options.put("label", name.trim());
      }
      int ampsValue = Integer.parseInt(amps.trim());
      int spacesValue = Integer.parseInt(spaces.trim());
      if (ampsValue < 15 || ampsValue > 1200 || spacesValue < 2 || spacesValue > 200) {
        return null;
      }
      options.put("amps", Integer.valueOf(ampsValue));
      options.put("spaces", Integer.valueOf(spacesValue));
      return options;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  // ---- A directory typed or pasted ----

  /**
   * Returns the command that enters the lines of a directory in the panel shown, or <code>null</code>
   * if no line could be read.
   * @param text     the lines, as "1  Kitchen counter 20A", or the entries of <code>import_directory</code> in JSON
   * @param assign   <code>true</code> to put on each circuit the devices without circuit of the rooms its label names
   * @param dryRun   <code>true</code> to tell what would change without changing it
   * @param problems gets the lines that couldn't be read
   */
  public Map<String, Object> createImportCommand(String text, boolean assign, boolean dryRun, List<String> problems) {
    List<Map<String, Object>> entries = HomeCircuits.parseDirectory(text, problems);
    if (entries.isEmpty()) {
      return null;
    }
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "import_directory");
    if (getPanel() != null) {
      command.put("panel", HomeItemIds.getId(getPanel()));
    }
    command.put("entries", entries);
    if (assign) {
      command.put("assign", Boolean.TRUE);
    }
    if (dryRun) {
      command.put("dry_run", Boolean.TRUE);
    }
    return command;
  }

  /**
   * Returns what the lines of a directory would add and change, without changing anything.
   */
  public String previewImport(String text, boolean assign) {
    List<String> problems = new ArrayList<String>();
    Map<String, Object> command = createImportCommand(text, assign, true, problems);
    StringBuilder preview = new StringBuilder();
    if (command == null) {
      preview.append("No line could be read. A line starts with the number of its space, as:\n"
          + "1  Kitchen counter 20A\n2/4  Heat upstairs 40A");
    } else {
      String answer = this.runner.run(command);
      String problem = getProblem(answer);
      if (problem != null) {
        preview.append(problem);
      } else {
        for (String line : answer.replace(" Use Edit > Undo to revert.", "").split("\n")) {
          if (!line.startsWith("Applied changes:") && !line.startsWith("Ids of what was created:") && line.trim().length() > 0) {
            // Without what is told to the assistant about its commands
            preview.append(preview.length() > 0 ? "\n" : "").append(line.replace("Dry run of import_directory: ", "")
                .replace(" (\"rooms\":[\"R#\"] in the entry gives them)", "")
                .replace(": \"rooms\":[\"R#\"] in the entry chooses among them", ""));
          }
        }
      }
    }
    for (String problem : problems) {
      preview.append("\n").append(problem);
    }
    return preview.toString();
  }

  /**
   * Enters the lines of a directory in the panel shown.
   * @return <code>true</code> if circuits were added or changed
   */
  public boolean applyImport(String text, boolean assign) {
    Map<String, Object> command = createImportCommand(text, assign, false, null);
    return command != null && run(command);
  }

  /**
   * The form where a directory is typed or pasted, with the preview of what it would change.
   */
  public final class ImportForm extends JPanel {
    private final JTextArea textArea = new JTextArea(10, 62);
    private final JTextArea previewArea = new JTextArea(9, 62);
    private final JCheckBox assignCheckBox = new JCheckBox("Put on each circuit the devices without circuit of the rooms its label names");
    private final JButton   previewButton = new JButton("Preview");
    private String          previewed;

    private ImportForm() {
      super(new GridBagLayout());
      this.textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, this.textArea.getFont().getSize()));
      this.previewArea.setEditable(false);
      this.previewArea.setLineWrap(true);
      this.previewArea.setWrapStyleWord(true);
      this.previewArea.setBackground(new Color(0xF4F5F7));
      this.previewArea.setText("What the lines would add and change shows here before anything is changed.");
      this.previewButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            preview();
          }
        });
      add(new JLabel("<html>The lines of the directory, one breaker each: its space, its label and its amperes.<br>"
          + "<font color='#5F6368'>1&nbsp;&nbsp;Kitchen counter 20A &nbsp;&nbsp;&nbsp; 2/4&nbsp;&nbsp;Heat upstairs 40A &nbsp;&nbsp;&nbsp; "
          + "or the entries of import_directory in JSON</font></html>"),
          new GridBagConstraints(0, 0, 2, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL, new Insets(0, 0, 6, 0), 0, 0));
      add(new JScrollPane(this.textArea), new GridBagConstraints(0, 1, 2, 1, 1, 1, GridBagConstraints.CENTER,
          GridBagConstraints.BOTH, new Insets(0, 0, 6, 0), 0, 0));
      add(this.assignCheckBox, new GridBagConstraints(0, 2, 1, 1, 1, 0, GridBagConstraints.LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 6, 0), 0, 0));
      add(this.previewButton, new GridBagConstraints(1, 2, 1, 1, 0, 0, GridBagConstraints.LINE_END,
          GridBagConstraints.NONE, new Insets(0, 0, 6, 0), 0, 0));
      add(new JScrollPane(this.previewArea), new GridBagConstraints(0, 3, 2, 1, 1, 1, GridBagConstraints.CENTER,
          GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0));
    }

    public void setText(String text) {
      this.textArea.setText(text);
    }

    public String getPreview() {
      return this.previewArea.getText();
    }

    /**
     * Shows what the lines would add and change.
     */
    public void preview() {
      this.previewArea.setText(previewImport(this.textArea.getText(), this.assignCheckBox.isSelected()));
      this.previewArea.setCaretPosition(0);
      this.previewed = this.textArea.getText() + this.assignCheckBox.isSelected();
    }

    /**
     * Enters the lines if their preview was shown; otherwise shows it, to be read first.
     * @return <code>true</code> if the lines were entered
     */
    public boolean apply() {
      if (!(this.textArea.getText() + this.assignCheckBox.isSelected()).equals(this.previewed)) {
        preview();
        this.previewArea.setText(this.previewArea.getText() + "\n\nApply again to enter these circuits.");
        this.previewArea.setCaretPosition(0);
        return false;
      }
      applyImport(this.textArea.getText(), this.assignCheckBox.isSelected());
      return true;
    }
  }

  public ImportForm createImportForm() {
    return new ImportForm();
  }

  private void importDirectory() {
    ImportForm form = createImportForm();
    String title = "Import a directory" + (getPanel() != null ? " - " + getPanel().getName() : "");
    Object [] options = {"Apply", "Cancel"};
    while (JOptionPane.showOptionDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null,
               options, options [0]) == 0) {
      // What would change is read before it changes
      if (form.apply()) {
        return;
      }
    }
  }

  // ---- The card as a text ----

  /**
   * Returns the directory in two columns, as <code>system_schedule</code> writes it.
   */
  public String getDirectoryText() {
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "system_schedule");
    command.put("type", "directory");
    List<String []> rows = new ArrayList<String []>();
    List<String> lines = new ArrayList<String>();
    int [] widths = new int [8];
    for (String line : this.runner.run(command).replace(" Use Edit > Undo to revert.", "").split("\n")) {
      if (line.startsWith("Applied changes:") || line.startsWith("Ids of what was created:") || line.startsWith("Odd spaces at the left")) {
        continue;
      }
      String [] cells = line.split(" \\| ");
      if (cells.length == 7) {
        // A row of the card: its columns are set in line
        rows.add(cells);
        for (int i = 0; i < cells.length; i++) {
          widths [i] = Math.max(widths [i], cells [i].trim().length());
        }
        lines.add(null);
      } else {
        lines.add(line);
      }
    }
    StringBuilder text = new StringBuilder();
    int row = 0;
    for (String line : lines) {
      if (line == null) {
        String [] cells = rows.get(row++);
        // The panel is told under the card
        for (int i = 1; i < cells.length; i++) {
          String cell = cells [i].trim();
          boolean number = i == 1 || i == 3 || i == 4 || i == 6;
          StringBuilder padding = new StringBuilder();
          for (int j = cell.length(); j < widths [i]; j++) {
            padding.append(' ');
          }
          text.append(number ? padding + cell : cell + padding).append(i == 3 ? "   |   " : i < cells.length - 1 ? "  " : "");
        }
        text.append('\n');
        if (row == 1) {
          // Under the titles of the columns
          int length = text.length() - 1 - text.lastIndexOf("\n", text.length() - 2) - 1;
          for (int j = 0; j < length; j++) {
            text.append('-');
          }
          text.append('\n');
        }
      } else {
        text.append(line).append('\n');
      }
    }
    return text.toString().trim();
  }

  private void showDirectoryText() {
    final JTextArea area = new JTextArea(getDirectoryText(), 24, 100);
    area.setEditable(false);
    area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, area.getFont().getSize()));
    area.setCaretPosition(0);
    JButton copyButton = new JButton("Copy");
    copyButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(area.getText()), null);
        }
      });
    JButton printTextButton = new JButton("Print...");
    printTextButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          try {
            area.print();
          } catch (java.awt.print.PrinterException ex) {
            JOptionPane.showMessageDialog(area, "The directory couldn't be printed: " + ex.getMessage());
          }
        }
      });
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    buttons.add(copyButton);
    buttons.add(printTextButton);
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.add(new JScrollPane(area), BorderLayout.CENTER);
    panel.add(buttons, BorderLayout.SOUTH);
    JOptionPane.showMessageDialog(this, panel, "Panel directory", JOptionPane.PLAIN_MESSAGE);
  }

  // ---- The window ----

  /**
   * Returns a window that shows the directory of the panels of a home beside its plan. It isn't modal:
   * the devices to put on a circuit are selected in the plan while it is shown. Closing it ends the
   * highlight of the plan.
   */
  public static JDialog createDialog(Window owner, Home home, final PlanComponent plan, SystemsPalette.CommandsRunner runner,
                                     Host host) {
    final JDialog dialog = new JDialog(owner, "Circuits and panels");
    dialog.setModalityType(JDialog.ModalityType.MODELESS);
    final CircuitDirectoryPanel panel = new CircuitDirectoryPanel(home, plan, runner, host);
    panel.setName("circuitDirectory");
    dialog.setContentPane(panel);
    dialog.setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
    dialog.addWindowListener(new WindowAdapter() {
        @Override
        public void windowClosing(WindowEvent ev) {
          if (plan != null) {
            plan.setHighlightedCircuit(null);
          }
        }

        @Override
        public void windowActivated(WindowEvent ev) {
          // The loads and the counts of devices changed in the plan meanwhile
          if (!panel.getTable().isEditing()) {
            panel.refresh();
          }
        }
      });
    dialog.pack();
    dialog.setMinimumSize(new Dimension(760, 320));
    dialog.setLocationRelativeTo(owner);
    return dialog;
  }
}

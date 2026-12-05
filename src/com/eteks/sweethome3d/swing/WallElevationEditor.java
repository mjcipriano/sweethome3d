/*
 * WallElevationEditor.java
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
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.SelectionEvent;
import com.eteks.sweethome3d.model.SelectionListener;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.HomeWallElevation;

/**
 * The window that shows one side of a wall and edits what is on it and in it: the devices of the
 * building systems, the studs and their blocks, with the runs in the wall. It follows the home -
 * a change made in the plan, by an MCP client or by Edit &gt; Undo shows at once - and the wall
 * selected in the plan, unless this wall is pinned. Every edit runs a command of the assistant.
 * @author Sweet Home 3D contributors
 */
public class WallElevationEditor extends JDialog {
  private static final Color HINT_COLOR = new Color(0x5A6470);
  private static final Color MESSAGE_COLOR = new Color(0x1B2B3F);
  private static final Color WARNING_COLOR = new Color(0xB03A2E);

  private final Home                         home;
  private final UserPreferences              preferences;
  private final SystemsPalette.CommandRunner runner;
  private final WallElevationCanvas          canvas;
  private final JLabel                       wallLabel = new JLabel(" ");
  private final JToggleButton                sideAButton = new JToggleButton("Side A");
  private final JToggleButton                sideBButton = new JToggleButton("Side B");
  private final JToggleButton                pinButton = new JToggleButton("Pin this wall");
  private final JButton                      previousButton = new JButton("\u25C0");
  private final JButton                      nextButton = new JButton("\u25B6");
  private final JToggleButton                selectButton = new JToggleButton("Select");
  private final JToggleButton                studButton = new JToggleButton("Stud");
  private final JToggleButton                blockButton = new JToggleButton("Blocking");
  private final JButton                      addButton = new JButton("Add device \u25BE");
  private final ButtonGroup                  toolGroup = new ButtonGroup();
  private final JCheckBox                    studsCheckBox = new JCheckBox("Studs", true);
  private final JCheckBox                    runsCheckBox = new JCheckBox("Runs", true);
  private final JCheckBox                    devicesCheckBox = new JCheckBox("Devices", true);
  private final JCheckBox                    dimensionsCheckBox = new JCheckBox("Dimensions", true);
  private final JCheckBox                    guidesCheckBox = new JCheckBox("Usual heights", true);
  private final JCheckBox                    snapCheckBox = new JCheckBox("Snap to studs");
  private final JLabel                       statusLabel = new JLabel(" ");
  private final JLabel                       hintLabel = new JLabel(" ");
  private final JPopupMenu                   typePopup = new JPopupMenu();
  private final JTextField                   typeSearchField = new JTextField(16);
  private final DefaultListModel             typeListModel = new DefaultListModel();
  private final JList                        typeList = new JList(this.typeListModel);
  private final PropertyChangeListener       changeListener;
  private boolean                            adjusting;
  private Runnable                           undoAction;
  private Runnable                           redoAction;

  /**
   * @param runner runs a command of the assistant as one change that Edit &gt; Undo reverts
   */
  /**
   * Returns the <code>modify_run</code> command that moves a point of a run to a place in a wall:
   * <code>offset</code> cm from the start of the wall along its middle, <code>height</code> cm above its floor.
   * @param pointIndex the index of the point, from 0
   */
  static Map<String, Object> createRunPointCommand(com.eteks.sweethome3d.model.HomePieceOfFurniture run, int pointIndex,
                                                   com.eteks.sweethome3d.model.Wall wall, double offset, double height) {
    double dx = wall.getXEnd() - wall.getXStart();
    double dy = wall.getYEnd() - wall.getYStart();
    double length = Math.hypot(dx, dy);
    String id = com.eteks.sweethome3d.viewcontroller.HomeItemIds.getId(run);
    if (length < 0.01 || id == null || pointIndex < 0) {
      return null;
    }
    // The heights of a run are told from the floor of its own level
    double wallElevation = wall.getLevel() != null ? wall.getLevel().getElevation() : 0;
    double runElevation = run.getLevel() != null ? run.getLevel().getElevation() : 0;
    Map<String, Object> point = new java.util.LinkedHashMap<String, Object>();
    point.put("index", Integer.valueOf(pointIndex + 1));
    point.put("x", Double.valueOf(Math.round((wall.getXStart() + dx * offset / length) * 10) / 10.));
    point.put("y", Double.valueOf(Math.round((wall.getYStart() + dy * offset / length) * 10) / 10.));
    point.put("height", Double.valueOf(Math.round((height + wallElevation - runElevation) * 10) / 10.));
    Map<String, Object> command = new java.util.LinkedHashMap<String, Object>();
    command.put("action", "modify_run");
    command.put("id", id);
    command.put("move_point", point);
    return command;
  }

  public WallElevationEditor(Window owner, Home home, UserPreferences preferences, SystemsPalette.CommandRunner runner) {
    super(owner, "Elevation of a wall");
    this.home = home;
    this.preferences = preferences;
    this.runner = runner;
    setModalityType(ModalityType.MODELESS);
    this.canvas = new WallElevationCanvas(home, preferences, runner);
    // A point of the selected run dragged in the wall is moved by modify_run, as in the plan
    this.canvas.setRunPointHandler(new WallElevationCanvas.RunPointHandler() {
        public Map<String, Object> createMoveCommand(com.eteks.sweethome3d.model.HomePieceOfFurniture run, int pointIndex,
                                                     com.eteks.sweethome3d.model.Wall wall, double offset, double height) {
          return createRunPointCommand(run, pointIndex, wall, offset, height);
        }
      });
    this.canvas.setStateListener(new Runnable() {
        public void run() {
          updateState();
        }
      });
    this.canvas.setFormListener(new Runnable() {
        public void run() {
          showDeviceForm();
        }
      });
    this.changeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          homeChanged();
        }
      };
    createComponents();
    addUndoKeys();
    addHomeListeners();
    updateWall();
    updateState();
    pack();
    setMinimumSize(new Dimension(640, 420));
    setLocationRelativeTo(owner);
  }

  /**
   * Sets what undoes and redoes the last change of the home: the keys of Edit &gt; Undo and
   * Edit &gt; Redo run them while this window has the keyboard.
   */
  public void setUndoActions(Runnable undoAction, Runnable redoAction) {
    this.undoAction = undoAction;
    this.redoAction = redoAction;
  }

  private void addUndoKeys() {
    int shortcut = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();
    JComponent root = getRootPane();
    root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcut), "undo");
    root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, shortcut), "redo");
    root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
        KeyStroke.getKeyStroke(KeyEvent.VK_Z, shortcut | KeyEvent.SHIFT_DOWN_MASK), "redo");
    for (final String name : new String [] {"undo", "redo"}) {
      root.getActionMap().put(name, new AbstractAction() {
          public void actionPerformed(ActionEvent ev) {
            Runnable action = name.equals("undo") ? undoAction : redoAction;
            if (action != null) {
              try {
                action.run();
                canvas.setAnswer(null, name.equals("undo") ? "Undid the last change." : "Did the change again.");
              } catch (RuntimeException ex) {
                // Nothing to undo or to redo
              }
            }
          }
        });
    }
  }

  // ---- Components ----

  /**
   * A row of components that goes on at the next line when the row is narrower than them.
   */
  private static class WrapLayout extends FlowLayout {
    WrapLayout() {
      super(FlowLayout.LEFT, 6, 3);
    }

    @Override
    public Dimension preferredLayoutSize(java.awt.Container target) {
      synchronized (target.getTreeLock()) {
        // In the width of the row, or of what contains it before it's laid out
        int width = target.getWidth() > 0 ? target.getWidth()
            : target.getParent() != null && target.getParent().getWidth() > 0 ? target.getParent().getWidth() : Integer.MAX_VALUE;
        java.awt.Insets insets = target.getInsets();
        int available = width - insets.left - insets.right - 2 * getHgap();
        int rowWidth = 0;
        int rowHeight = 0;
        int totalWidth = 0;
        int totalHeight = 0;
        for (Component component : target.getComponents()) {
          if (component.isVisible()) {
            Dimension size = component.getPreferredSize();
            if (rowWidth > 0 && rowWidth + getHgap() + size.width > available) {
              totalWidth = Math.max(totalWidth, rowWidth);
              totalHeight += rowHeight + getVgap();
              rowWidth = 0;
              rowHeight = 0;
            }
            rowWidth += (rowWidth > 0 ? getHgap() : 0) + size.width;
            rowHeight = Math.max(rowHeight, size.height);
          }
        }
        totalWidth = Math.max(totalWidth, rowWidth);
        totalHeight += rowHeight;
        return new Dimension(totalWidth + insets.left + insets.right + 2 * getHgap(),
            totalHeight + insets.top + insets.bottom + 2 * getVgap());
      }
    }

    @Override
    public Dimension minimumLayoutSize(java.awt.Container target) {
      Dimension size = preferredLayoutSize(target);
      return new Dimension(100, size.height);
    }
  }

  private static JSeparator createSeparator() {
    JSeparator separator = new JSeparator(SwingConstants.VERTICAL);
    separator.setPreferredSize(new Dimension(2, 22));
    return separator;
  }

  private void createComponents() {
    this.previousButton.setToolTipText("The wall before this one around the room");
    this.nextButton.setToolTipText("The next wall around the room");
    this.previousButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          showNextWall(-1);
        }
      });
    this.nextButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          showNextWall(1);
        }
      });
    this.wallLabel.setFont(this.wallLabel.getFont().deriveFont(Font.BOLD));
    ButtonGroup sideGroup = new ButtonGroup();
    sideGroup.add(this.sideAButton);
    sideGroup.add(this.sideBButton);
    this.sideAButton.setToolTipText("The left side of the wall, seen from its start point to its end point");
    this.sideBButton.setToolTipText("The right side of the wall, seen from its start point to its end point");
    ActionListener sideListener = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (canvas.getWall() != null) {
            showWall(canvas.getWall(), sideAButton.isSelected());
          }
        }
      };
    this.sideAButton.addActionListener(sideListener);
    this.sideBButton.addActionListener(sideListener);
    this.pinButton.setToolTipText("Keeps this wall when an other one is selected in the plan");
    JButton fitButton = new JButton("Fit");
    fitButton.setToolTipText("Shows the whole wall");
    fitButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.fit();
        }
      });
    JButton zoomOutButton = new JButton("\u2212");
    zoomOutButton.setToolTipText("Zoom out");
    zoomOutButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.zoom(1 / 1.4);
        }
      });
    JButton zoomInButton = new JButton("+");
    zoomInButton.setToolTipText("Zoom in (or the wheel of the mouse)");
    zoomInButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.zoom(1.4);
        }
      });

    JPanel wallPanel = new JPanel(new WrapLayout());
    wallPanel.add(this.previousButton);
    wallPanel.add(this.nextButton);
    wallPanel.add(this.wallLabel);
    wallPanel.add(createSeparator());
    wallPanel.add(this.sideAButton);
    wallPanel.add(this.sideBButton);
    wallPanel.add(createSeparator());
    wallPanel.add(this.pinButton);
    wallPanel.add(createSeparator());
    wallPanel.add(fitButton);
    wallPanel.add(zoomOutButton);
    wallPanel.add(zoomInButton);

    // The tools
    this.toolGroup.add(this.selectButton);
    this.toolGroup.add(this.studButton);
    this.toolGroup.add(this.blockButton);
    this.selectButton.setToolTipText("Selects and moves the devices");
    this.studButton.setToolTipText("Adds, moves and removes studs, as the stud tool of the plan");
    this.blockButton.setToolTipText("Adds blocks between studs");
    this.addButton.setToolTipText("Chooses a device, then a click in the wall places it");
    this.selectButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.setTool(WallElevationCanvas.Tool.SELECT);
        }
      });
    this.studButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.setTool(WallElevationCanvas.Tool.STUD);
        }
      });
    this.blockButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.setTool(WallElevationCanvas.Tool.BLOCK);
        }
      });
    this.addButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          showTypePopup();
        }
      });
    ActionListener shownListener = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.setShown(studsCheckBox.isSelected(), runsCheckBox.isSelected(), devicesCheckBox.isSelected(),
              dimensionsCheckBox.isSelected(), guidesCheckBox.isSelected());
        }
      };
    JPanel toolPanel = new JPanel(new WrapLayout());
    toolPanel.add(this.selectButton);
    toolPanel.add(this.studButton);
    toolPanel.add(this.blockButton);
    toolPanel.add(this.addButton);
    toolPanel.add(createSeparator());
    toolPanel.add(new JLabel("Show"));
    for (JCheckBox checkBox : new JCheckBox [] {this.studsCheckBox, this.runsCheckBox, this.devicesCheckBox,
                                                this.dimensionsCheckBox, this.guidesCheckBox}) {
      checkBox.addActionListener(shownListener);
      toolPanel.add(checkBox);
    }
    this.guidesCheckBox.setToolTipText("The heights where outlets and switches usually are");
    toolPanel.add(createSeparator());
    this.snapCheckBox.setToolTipText("A device that is moved or placed goes beside the closest stud");
    this.snapCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          canvas.setSnapToStuds(snapCheckBox.isSelected());
        }
      });
    toolPanel.add(this.snapCheckBox);

    final JPanel topPanel = new JPanel(new BorderLayout());
    topPanel.add(wallPanel, BorderLayout.NORTH);
    topPanel.add(toolPanel, BorderLayout.CENTER);
    topPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xC8C8C8)));

    this.statusLabel.setName("status");
    this.hintLabel.setName("hint");
    this.hintLabel.setForeground(HINT_COLOR);
    this.hintLabel.setFont(this.hintLabel.getFont().deriveFont(Font.PLAIN, 11.5f));
    this.statusLabel.setFont(this.statusLabel.getFont().deriveFont(Font.PLAIN));
    this.hintLabel.setVerticalAlignment(SwingConstants.TOP);
    java.awt.FontMetrics hintMetrics = this.hintLabel.getFontMetrics(this.hintLabel.getFont());
    this.hintLabel.setPreferredSize(new Dimension(200, 2 * hintMetrics.getHeight()));
    JPanel bottomPanel = new JPanel(new BorderLayout(0, 2));
    bottomPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xC8C8C8)),
        BorderFactory.createEmptyBorder(4, 8, 5, 8)));
    bottomPanel.add(this.statusLabel, BorderLayout.NORTH);
    bottomPanel.add(this.hintLabel, BorderLayout.SOUTH);

    JPanel content = new JPanel(new BorderLayout());
    content.add(topPanel, BorderLayout.NORTH);
    content.add(this.canvas, BorderLayout.CENTER);
    content.add(bottomPanel, BorderLayout.SOUTH);
    setContentPane(content);
    // The rows of buttons take more lines in a narrow window
    content.addComponentListener(new java.awt.event.ComponentAdapter() {
        @Override
        public void componentResized(java.awt.event.ComponentEvent ev) {
          topPanel.revalidate();
        }
      });
    createTypePopup();
  }

  // ---- The devices to add ----

  private static String getSystemTitle(String system) {
    String [] parts = system.split("\\.");
    String trade = "hvac".equals(parts [0]) ? "HVAC" : Character.toUpperCase(parts [0].charAt(0)) + parts [0].substring(1);
    return trade + (parts.length > 1 ? ": " + parts [1].replace('_', ' ') : "");
  }

  private void createTypePopup() {
    final java.util.Map<String, Icon> icons = new java.util.HashMap<String, Icon>();
    this.typeList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    this.typeList.setVisibleRowCount(14);
    this.typeList.setCellRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean selected, boolean focus) {
          boolean header = value instanceof String;
          JLabel label = (JLabel)super.getListCellRendererComponent(list, value, index, selected && !header, false);
          if (header) {
            label.setFont(label.getFont().deriveFont(Font.BOLD));
            label.setIcon(null);
            label.setBorder(BorderFactory.createEmptyBorder(7, 4, 2, 4));
          } else {
            HomeSystems.DeviceType type = (HomeSystems.DeviceType)value;
            label.setText(type.label);
            Icon icon = icons.get(type.name);
            if (icon == null) {
              Content content = HomeSystems.createPlanIcon(type.name, null);
              if (content != null) {
                icon = IconManager.getInstance().getIcon(content, 20, typeList);
                icons.put(type.name, icon);
              }
            }
            label.setIcon(icon);
            label.setIconTextGap(8);
            label.setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 8));
          }
          return label;
        }
      });
    this.typeList.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseReleased(MouseEvent ev) {
          int index = typeList.locationToIndex(ev.getPoint());
          if (index >= 0 && typeListModel.get(index) instanceof HomeSystems.DeviceType) {
            chooseDeviceType(((HomeSystems.DeviceType)typeListModel.get(index)).name);
          }
        }
      });
    this.typeSearchField.getDocument().addDocumentListener(new DocumentListener() {
        public void insertUpdate(DocumentEvent ev) {
          updateTypeList();
        }

        public void removeUpdate(DocumentEvent ev) {
          updateTypeList();
        }

        public void changedUpdate(DocumentEvent ev) {
          updateTypeList();
        }
      });
    // Enter takes the type selected in the list, the arrows change it
    this.typeSearchField.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (typeList.getSelectedValue() instanceof HomeSystems.DeviceType) {
            chooseDeviceType(((HomeSystems.DeviceType)typeList.getSelectedValue()).name);
          }
        }
      });
    for (final int direction : new int [] {-1, 1}) {
      String name = direction < 0 ? "previousType" : "nextType";
      this.typeSearchField.getInputMap().put(KeyStroke.getKeyStroke(direction < 0 ? KeyEvent.VK_UP : KeyEvent.VK_DOWN, 0), name);
      this.typeSearchField.getActionMap().put(name, new AbstractAction() {
          public void actionPerformed(ActionEvent ev) {
            for (int i = typeList.getSelectedIndex() + direction; i >= 0 && i < typeListModel.size(); i += direction) {
              if (typeListModel.get(i) instanceof HomeSystems.DeviceType) {
                typeList.setSelectedIndex(i);
                typeList.ensureIndexIsVisible(i);
                break;
              }
            }
          }
        });
    }
    JPanel searchPanel = new JPanel(new BorderLayout(6, 0));
    searchPanel.add(new JLabel("Search"), BorderLayout.WEST);
    searchPanel.add(this.typeSearchField, BorderLayout.CENTER);
    JScrollPane scrollPane = new JScrollPane(this.typeList);
    scrollPane.setPreferredSize(new Dimension(250, 330));
    JPanel panel = new JPanel(new BorderLayout(0, 6));
    panel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
    panel.add(searchPanel, BorderLayout.NORTH);
    panel.add(scrollPane, BorderLayout.CENTER);
    this.typePopup.add(panel);
    updateTypeList();
  }

  /**
   * Lists the types of devices that go on a wall whose name, label or system contains the words
   * searched, under the title of their system.
   */
  private void updateTypeList() {
    String [] words = this.typeSearchField.getText().trim().toLowerCase(Locale.ENGLISH).split("\\s+");
    this.typeListModel.clear();
    String system = null;
    int first = -1;
    for (HomeSystems.DeviceType type : HomeSystems.getDeviceTypes()) {
      if (!"wall".equals(type.mount)) {
        continue;
      }
      String text = (type.name + " " + type.label + " " + type.system).toLowerCase(Locale.ENGLISH).replace('_', ' ');
      boolean matches = true;
      for (String word : words) {
        matches &= text.contains(word);
      }
      if (matches) {
        if (!type.system.equals(system)) {
          system = type.system;
          this.typeListModel.addElement(getSystemTitle(system));
        }
        this.typeListModel.addElement(type);
        if (first < 0) {
          first = this.typeListModel.size() - 1;
        }
      }
    }
    if (first >= 0) {
      this.typeList.setSelectedIndex(first);
    }
  }

  /**
   * Returns the list of the types of devices under the button that adds one.
   */
  public JPopupMenu getTypePopup() {
    return this.typePopup;
  }

  /**
   * Returns the field that searches the types of devices to add.
   */
  public JTextField getTypeSearchField() {
    return this.typeSearchField;
  }

  /**
   * Returns the list of the types of devices to add.
   */
  public JList getTypeList() {
    return this.typeList;
  }

  private void showTypePopup() {
    if (!this.canvas.isWallDrawn()) {
      return;
    }
    this.typeSearchField.setText("");
    this.typePopup.show(this.addButton, 0, this.addButton.getHeight());
    this.typeSearchField.requestFocusInWindow();
  }

  /**
   * Gives the pointer of the drawing to the tool that places a device of a type at the next click.
   */
  public void chooseDeviceType(String typeName) {
    this.typePopup.setVisible(false);
    for (HomeSystems.DeviceType type : HomeSystems.getDeviceTypes()) {
      if (type.name.equals(typeName) && "wall".equals(type.mount)) {
        this.canvas.placeDevice(type);
        this.canvas.requestFocusInWindow();
        return;
      }
    }
  }

  // ---- The properties of a device ----

  /**
   * Returns the form of the selected device, or <code>null</code> if no device is selected.
   */
  public WallElevationDeviceForm createDeviceForm() {
    HomePieceOfFurniture piece = this.canvas.getSelectedPiece();
    if (piece == null || !HomeSystems.isDevice(piece) || HomeWallElevation.getHost(piece) == null) {
      return null;
    }
    return new WallElevationDeviceForm(this.home, this.preferences, piece, this.canvas.getElevation());
  }

  /**
   * Gives the device of a form what was changed in it, as one change.
   */
  public void applyDeviceForm(WallElevationDeviceForm form) {
    Map<String, Object> command = form.getCommand();
    if (command != null) {
      String answer = this.runner.run(command);
      String done = null;
      for (String line : answer.split("\n")) {
        if (line.startsWith("Modified")) {
          done = "Changed the properties of the device.";
        }
      }
      this.canvas.setAnswer(answer, done);
    }
  }

  private void showDeviceForm() {
    WallElevationDeviceForm form = createDeviceForm();
    if (form != null && form.showDialog(this)) {
      applyDeviceForm(form);
    }
  }

  // ---- The wall ----

  public WallElevationCanvas getCanvas() {
    return this.canvas;
  }

  /**
   * Shows this window, with the wall selected in the plan if there is one.
   */
  public void display() {
    Wall wall = getSelectedWall();
    if (wall != null && wall != this.canvas.getWall()) {
      showWall(wall, getDefaultSide(wall));
    }
    setVisible(true);
    toFront();
  }

  private static boolean isStraight(Wall wall) {
    return wall.getLength() >= 1 && (wall.getArcExtent() == null || wall.getArcExtent().floatValue() == 0);
  }

  private Wall getSelectedWall() {
    for (Selectable item : this.home.getSelectedItems()) {
      if (item instanceof Wall && isStraight((Wall)item)) {
        return (Wall)item;
      }
    }
    return null;
  }

  /**
   * Returns the side of a wall shown first: the one of a room, or the one with the most devices.
   */
  private boolean getDefaultSide(Wall wall) {
    boolean roomAtLeft = HomeWallElevation.getRoom(this.home, wall, true) != null;
    boolean roomAtRight = HomeWallElevation.getRoom(this.home, wall, false) != null;
    return roomAtLeft != roomAtRight ? roomAtLeft : HomeWallElevation.getFace(this.home, wall, null);
  }

  /**
   * Shows a side of a wall.
   */
  public void showWall(Wall wall, boolean left) {
    this.canvas.setWall(wall, left);
    updateWall();
  }

  public boolean isPinned() {
    return this.pinButton.isSelected();
  }

  /**
   * Keeps the wall shown when an other one is selected in the plan, or follows the plan again.
   */
  public void setPinned(boolean pinned) {
    this.pinButton.setSelected(pinned);
  }

  private static String getRoomName(Room room) {
    return room == null ? "no room" : room.getName() != null && room.getName().trim().length() > 0 ? room.getName().trim() : "a room";
  }

  /**
   * Updates the name of the wall and of its sides.
   */
  private void updateWall() {
    Wall wall = this.canvas.getWall();
    boolean drawn = this.canvas.isWallDrawn();
    if (drawn) {
      HomeItemIds.ensureIds(this.home);
      String id = HomeItemIds.getId(wall);
      this.wallLabel.setText("Wall " + id + "  \u00B7  " + this.preferences.getLengthUnit().getFormatWithUnit().format(
          Float.valueOf((float)wall.getLength())) + (wall.getLevel() != null ? "  \u00B7  " + wall.getLevel().getName() : ""));
      this.sideAButton.setText("Side A: " + getRoomName(HomeWallElevation.getRoom(this.home, wall, true)));
      this.sideBButton.setText("Side B: " + getRoomName(HomeWallElevation.getRoom(this.home, wall, false)));
      setTitle("Elevation of the wall " + id);
    } else {
      this.wallLabel.setText("No wall");
      this.sideAButton.setText("Side A");
      this.sideBButton.setText("Side B");
      setTitle("Elevation of a wall");
    }
    (this.canvas.isLeft() ? this.sideAButton : this.sideBButton).setSelected(true);
    for (JComponent component : new JComponent [] {this.sideAButton, this.sideBButton, this.previousButton, this.nextButton,
                                                   this.selectButton, this.studButton, this.blockButton, this.addButton}) {
      component.setEnabled(drawn);
    }
  }

  /**
   * Returns {wall, Boolean left} for each side of a wall that faces a room, in their order around it.
   */
  private List<Object []> getSidesAround(final Room room) {
    List<Object []> sides = new ArrayList<Object []>();
    float [][] points = room.getPoints();
    double sumX = 0;
    double sumY = 0;
    for (float [] point : points) {
      sumX += point [0];
      sumY += point [1];
    }
    final double centerX = sumX / points.length;
    final double centerY = sumY / points.length;
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() == room.getLevel() && isStraight(wall)) {
        for (boolean left : new boolean [] {true, false}) {
          if (HomeWallElevation.getRoom(this.home, wall, left) == room) {
            sides.add(new Object [] {wall, Boolean.valueOf(left)});
            break;
          }
        }
      }
    }
    Collections.sort(sides, new Comparator<Object []>() {
        public int compare(Object [] side1, Object [] side2) {
          return Double.compare(getAngle((Wall)side1 [0]), getAngle((Wall)side2 [0]));
        }

        private double getAngle(Wall wall) {
          return Math.atan2((wall.getYStart() + wall.getYEnd()) / 2 - centerY, (wall.getXStart() + wall.getXEnd()) / 2 - centerX);
        }
      });
    return sides;
  }

  /**
   * Shows the next wall around the room that the side shown faces, or the wall joined to this one.
   * @param direction 1 for the next wall, -1 for the one before
   */
  public void showNextWall(int direction) {
    Wall wall = this.canvas.getWall();
    if (!this.canvas.isWallDrawn()) {
      return;
    }
    boolean left = this.canvas.isLeft();
    Room room = HomeWallElevation.getRoom(this.home, wall, left);
    Wall next = null;
    boolean nextLeft = left;
    if (room != null) {
      List<Object []> sides = getSidesAround(room);
      for (int i = 0; i < sides.size(); i++) {
        if (sides.get(i) [0] == wall && sides.size() > 1) {
          Object [] side = sides.get((i + direction + sides.size()) % sides.size());
          next = (Wall)side [0];
          nextLeft = ((Boolean)side [1]).booleanValue();
        }
      }
    }
    if (next == null) {
      // Without room, the wall joined to this one
      Wall joined = direction > 0 ? wall.getWallAtEnd() : wall.getWallAtStart();
      if (joined != null && isStraight(joined)) {
        next = joined;
        boolean sameDirection = direction > 0 ? joined.getWallAtStart() == wall : joined.getWallAtEnd() == wall;
        nextLeft = sameDirection ? left : !left;
      }
    }
    if (next != null) {
      showWall(next, nextLeft);
    }
  }

  // ---- The home ----

  private void addHomeListeners() {
    this.home.addSelectionListener(new SelectionListener() {
        public void selectionChanged(SelectionEvent ev) {
          WallElevationEditor.this.selectionChanged();
        }
      });
    for (Wall wall : this.home.getWalls()) {
      wall.addPropertyChangeListener(this.changeListener);
    }
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      piece.addPropertyChangeListener(this.changeListener);
    }
    for (Room room : this.home.getRooms()) {
      room.addPropertyChangeListener(this.changeListener);
    }
    this.home.addWallsListener(new CollectionListener<Wall>() {
        public void collectionChanged(CollectionEvent<Wall> ev) {
          itemAddedOrDeleted(ev.getItem(), ev.getType());
        }
      });
    this.home.addFurnitureListener(new CollectionListener<HomePieceOfFurniture>() {
        public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
          itemAddedOrDeleted(ev.getItem(), ev.getType());
        }
      });
    this.home.addRoomsListener(new CollectionListener<Room>() {
        public void collectionChanged(CollectionEvent<Room> ev) {
          itemAddedOrDeleted(ev.getItem(), ev.getType());
        }
      });
    this.preferences.addPropertyChangeListener(UserPreferences.Property.UNIT, this.changeListener);
  }

  private void itemAddedOrDeleted(com.eteks.sweethome3d.model.HomeObject item, CollectionEvent.Type type) {
    if (type == CollectionEvent.Type.ADD) {
      item.addPropertyChangeListener(this.changeListener);
    } else {
      item.removePropertyChangeListener(this.changeListener);
    }
    homeChanged();
  }

  /**
   * Draws the wall again after a change of the home, whatever made it.
   */
  private void homeChanged() {
    this.canvas.homeChanged();
    updateWall();
  }

  /**
   * Follows the selection of the plan: its wall unless the wall shown is pinned, and its device
   * or its run if this drawing shows it.
   */
  private void selectionChanged() {
    if (this.adjusting) {
      return;
    }
    this.adjusting = true;
    try {
      List<Selectable> items = this.home.getSelectedItems();
      Wall wall = getSelectedWall();
      if (wall != null && !isPinned() && wall != this.canvas.getWall()) {
        showWall(wall, getDefaultSide(wall));
      }
      this.canvas.setSelectedPiece(items.size() == 1 && items.get(0) instanceof HomePieceOfFurniture
          ? (HomePieceOfFurniture)items.get(0) : null);
    } finally {
      this.adjusting = false;
    }
  }

  /**
   * Updates the buttons of the tools and what the bottom of the window tells.
   */
  private void updateState() {
    WallElevationCanvas.Tool tool = this.canvas.getTool();
    if (tool == WallElevationCanvas.Tool.PLACE) {
      this.toolGroup.clearSelection();
    } else {
      (tool == WallElevationCanvas.Tool.STUD ? this.studButton
          : tool == WallElevationCanvas.Tool.BLOCK ? this.blockButton : this.selectButton).setSelected(true);
    }
    this.addButton.setText(tool == WallElevationCanvas.Tool.PLACE
        ? "Adding: " + this.canvas.getPlacedType().label + " \u25BE" : "Add device \u25BE");
    this.studsCheckBox.setSelected(this.canvas.isStudsShown());
    String message = this.canvas.getMessage();
    String readout = this.canvas.getReadout();
    String text = message != null ? message : readout;
    this.statusLabel.setText(text != null && text.length() > 0 ? text : " ");
    this.statusLabel.setForeground(message != null && this.canvas.isWarning() ? WARNING_COLOR : MESSAGE_COLOR);
    // On two lines in a narrow window
    this.hintLabel.setText("<html>" + this.canvas.getHint().replace("&", "&amp;").replace("<", "&lt;") + "</html>");
  }

  /**
   * Returns what the bottom of this window tells: what the last action did, or the distances of
   * what the pointer is over.
   */
  public String getStatusText() {
    return this.statusLabel.getText();
  }

  /**
   * Returns the line that tells what the pointer does with the tool it has.
   */
  public String getHintText() {
    return this.canvas.getHint();
  }
}

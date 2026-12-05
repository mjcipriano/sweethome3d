/*
 * SystemsPalette.java 3 dec. 2026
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

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;

/**
 * The palette of the building systems. Its first tab lists the types of devices by system, with their
 * symbol and a search box, the look and the circuit of the ones to place, and a tool that places a
 * device on the wall under the pointer at each click in the plan, with its distances to the ends of
 * the wall and to the closest door while the pointer moves. Its second tab chooses the system, the
 * size and the height of a run - a cable, a pipe or a duct - and draws it in the plan point by point.
 * @author Sweet Home 3D
 */
public class SystemsPalette extends JDialog {
  /**
   * Runs a command of the assistant and returns its answer.
   */
  public interface CommandRunner {
    public String run(Map<String, Object> command);
  }

  /**
   * Runs one command, or several ones as a single change that Edit &gt; Undo takes back at once.
   */
  public interface CommandsRunner extends CommandRunner {
    public String run(List<Map<String, Object>> commands);
  }

  /** How far from the face of a wall the pointer still places a device on it. */
  private static final float WALL_REACH = 60;

  private final Home             home;
  private final com.eteks.sweethome3d.model.UserPreferences preferences;
  private final PlanComponent    plan;
  private final CommandRunner    runner;
  private final JTextField       searchField = new JTextField(14);
  private final DefaultListModel listModel = new DefaultListModel();
  private final JList            list = new JList(this.listModel);
  private final JComboBox        plateComboBox = new JComboBox(HomeSystems.getPlates().toArray());
  private final JComboBox        styleComboBox = new JComboBox(HomeSystems.getSwitchStyles().toArray());
  private final JSpinner         gangSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 4, 1));
  private final JTextField       heightField = new JTextField(5);
  private final JComboBox        circuitComboBox = new JComboBox();
  private final JComboBox        statusComboBox = new JComboBox(new String [] {"proposed", "as_built", "assumed"});
  private final JToggleButton    placeButton = new JToggleButton("Place in the plan");
  private final JLabel           statusLabel = new JLabel(" ");
  private final Map<String, Icon> icons = new HashMap<String, Icon>();
  // The tab of the runs
  private static final String [] RUN_PLACES = {"ceiling", "floor", "height"};
  private final javax.swing.JTabbedPane tabbedPane = new javax.swing.JTabbedPane();
  private final JComboBox        runSystemComboBox = new JComboBox(HomeSystems.getRunSystems().toArray());
  private final JComboBox        runSizeComboBox = new JComboBox();
  private final JComboBox        runPlaceComboBox = new JComboBox(new String [] {"Over the ceiling", "In the floor", "At a height"});
  private final JTextField       runHeightField = new JTextField(6);
  private final JComboBox        runCircuitComboBox = new JComboBox();
  private final JComboBox        runStatusComboBox = new JComboBox(new String [] {"as_built", "proposed", "assumed"});
  private final JToggleButton    drawButton = new JToggleButton("Draw in the plan");
  private final JLabel           runHintLabel = new JLabel(" ");
  private PlanRunTool            runTool;

  private boolean           updatingList;
  private boolean           escapeTaken;
  private Object            planEscapeAction;
  private HomeSystems.Place place;
  private float []          point;
  private Map<String, Object> onceOptions;
  private Runnable            onceListener;

  /**
   * Lets the user place one device of a type with a click in the plan, then gives the pointer back.
   * @param options  what <code>add_device</code> gets more than what this palette tells, as the amperes of a panel
   * @param listener run once the device is placed, or <code>null</code>
   */
  public void placeOnce(String typeName, Map<String, Object> options, Runnable listener) {
    this.searchField.setText("");
    for (int i = 0; i < this.listModel.size(); i++) {
      Object element = this.listModel.get(i);
      if (element instanceof HomeSystems.DeviceType && ((HomeSystems.DeviceType)element).name.equals(typeName)) {
        this.tabbedPane.setSelectedIndex(0);
        this.list.setSelectedIndex(i);
        this.list.ensureIndexIsVisible(i);
        this.onceOptions = options;
        this.onceListener = listener;
        if (!this.placeButton.isSelected()) {
          this.placeButton.doClick();
        }
        return;
      }
    }
  }

  public SystemsPalette(Window owner, Home home, PlanComponent plan, CommandRunner runner) {
    this(owner, home, null, plan, runner);
  }

  /**
   * @param preferences the preferences used to draw the pictures of the 3D models of the devices,
   *                    or <code>null</code> to show the symbols of the plan only
   */
  public SystemsPalette(Window owner, Home home, com.eteks.sweethome3d.model.UserPreferences preferences,
                        PlanComponent plan, CommandRunner runner) {
    super(owner, "Building systems");
    this.preferences = preferences;
    this.home = home;
    this.plan = plan;
    this.runner = runner;
    setModalityType(ModalityType.MODELESS);

    this.list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    this.list.setVisibleRowCount(14);
    this.list.setCellRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean selected, boolean focus) {
          boolean header = value instanceof String;
          JLabel label = (JLabel)super.getListCellRendererComponent(list, value, index, selected && !header, focus && !header);
          if (header) {
            label.setFont(label.getFont().deriveFont(Font.BOLD));
            label.setIcon(null);
            label.setBorder(BorderFactory.createEmptyBorder(6, 2, 2, 2));
          } else {
            HomeSystems.DeviceType type = (HomeSystems.DeviceType)value;
            label.setText("<html>" + type.label + " <font color='#808080'>&nbsp;" + type.mount + "</font></html>");
            label.setIcon(getTypeIcon(type));
            label.setBorder(BorderFactory.createEmptyBorder(1, 14, 1, 2));
          }
          return label;
        }
      });
    this.list.addListSelectionListener(new ListSelectionListener() {
        public void valueChanged(ListSelectionEvent ev) {
          if (updatingList) {
            return;
          }
          if (list.getSelectedValue() instanceof String) {
            // A title isn't chosen
            list.clearSelection();
          }
          updateOptions();
        }
      });
    this.searchField.getDocument().addDocumentListener(new DocumentListener() {
        public void insertUpdate(DocumentEvent ev) {
          updateList();
        }

        public void removeUpdate(DocumentEvent ev) {
          updateList();
        }

        public void changedUpdate(DocumentEvent ev) {
          updateList();
        }
      });
    this.circuitComboBox.setEditable(true);
    this.statusComboBox.setSelectedItem("as_built");
    this.placeButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          updateTool();
        }
      });

    JPanel searchPanel = new JPanel(new BorderLayout(6, 0));
    searchPanel.add(new JLabel("Search"), BorderLayout.WEST);
    searchPanel.add(this.searchField, BorderLayout.CENTER);
    JPanel optionsPanel = new JPanel(new GridLayout(0, 2, 8, 4));
    optionsPanel.add(new JLabel("Cover plate"));
    optionsPanel.add(this.plateComboBox);
    optionsPanel.add(new JLabel("Switch"));
    optionsPanel.add(this.styleComboBox);
    optionsPanel.add(new JLabel("Gangs under the plate"));
    optionsPanel.add(this.gangSpinner);
    optionsPanel.add(new JLabel("Height of its center (cm)"));
    optionsPanel.add(this.heightField);
    optionsPanel.add(new JLabel("Circuit"));
    optionsPanel.add(this.circuitComboBox);
    optionsPanel.add(new JLabel("Status"));
    optionsPanel.add(this.statusComboBox);
    this.statusLabel.setName("status");
    this.statusLabel.setVerticalAlignment(JLabel.TOP);
    this.statusLabel.setPreferredSize(new java.awt.Dimension(330, 62));
    JPanel bottomPanel = new JPanel(new BorderLayout(0, 6));
    bottomPanel.add(optionsPanel, BorderLayout.NORTH);
    bottomPanel.add(this.placeButton, BorderLayout.CENTER);
    bottomPanel.add(this.statusLabel, BorderLayout.SOUTH);
    JPanel content = new JPanel(new BorderLayout(0, 8));
    content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    content.add(searchPanel, BorderLayout.NORTH);
    content.add(new JScrollPane(this.list), BorderLayout.CENTER);
    content.add(bottomPanel, BorderLayout.SOUTH);
    this.tabbedPane.addTab("Devices", content);
    this.tabbedPane.addTab("Runs", createRunsPanel());
    this.tabbedPane.addChangeListener(new javax.swing.event.ChangeListener() {
        public void stateChanged(javax.swing.event.ChangeEvent ev) {
          // The tool of a tab stops with it
          stopPlacing();
          stopDrawing();
        }
      });
    setContentPane(this.tabbedPane);
    addWindowListener(new WindowAdapter() {
        @Override
        public void windowClosing(WindowEvent ev) {
          stopPlacing();
          stopDrawing();
        }

        @Override
        public void windowClosed(WindowEvent ev) {
          stopPlacing();
          stopDrawing();
        }
      });
    updateList();
    updateOptions();
    pack();
    setLocationRelativeTo(owner);
  }

  /**
   * Shows this palette, with the circuits the home has now.
   */
  public void display() {
    Object circuit = this.circuitComboBox.getEditor().getItem();
    List<String> circuits = new ArrayList<String>();
    circuits.add("");
    circuits.addAll(HomeSystems.getCircuitNames(this.home));
    this.circuitComboBox.setModel(new DefaultComboBoxModel(circuits.toArray()));
    this.circuitComboBox.setSelectedItem(circuit != null ? circuit : "");
    Object runCircuit = this.runCircuitComboBox.getEditor().getItem();
    this.runCircuitComboBox.setModel(new DefaultComboBoxModel(circuits.toArray()));
    this.runCircuitComboBox.setSelectedItem(runCircuit != null ? runCircuit : "");
    updateRunOptions(false);
    setVisible(true);
    toFront();
  }

  /**
   * Gives the pointer of the plan back to its modes.
   */
  public void stopPlacing() {
    this.onceOptions = null;
    this.onceListener = null;
    this.placeButton.setSelected(false);
    updateTool();
  }

  private Icon getTypeIcon(final HomeSystems.DeviceType type) {
    Icon icon = this.icons.get(type.name);
    if (icon == null) {
      Content content = HomeSystems.createPlanIcon(type.name, null);
      if (content != null) {
        final Icon planIcon = IconManager.getInstance().getIcon(content, 24, this.list);
        // The picture of its 3D model, then the symbol the plan draws
        icon = new Icon() {
            public int getIconWidth() {
              return (preferences != null ? THUMBNAIL_SIZE + 4 : 0) + planIcon.getIconWidth();
            }

            public int getIconHeight() {
              return preferences != null ? THUMBNAIL_SIZE : planIcon.getIconHeight();
            }

            public void paintIcon(Component component, java.awt.Graphics g, int x, int y) {
              java.awt.Image thumbnail = getThumbnail(type);
              if (thumbnail != null) {
                Graphics2D g2D = (Graphics2D)g.create();
                g2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2D.drawImage(thumbnail, x, y, THUMBNAIL_SIZE, THUMBNAIL_SIZE, null);
                g2D.dispose();
              }
              if (preferences != null) {
                planIcon.paintIcon(component, g, x + THUMBNAIL_SIZE + 4, y + (THUMBNAIL_SIZE - planIcon.getIconHeight()) / 2);
              } else {
                planIcon.paintIcon(component, g, x, y);
              }
            }
          };
        this.icons.put(type.name, icon);
      }
    }
    return icon;
  }

  /** The size of the pictures of the 3D models in the list. */
  private static final int THUMBNAIL_SIZE = 36;
  // The pictures of the 3D models of the types of devices, drawn once for all the palettes
  private static final Map<String, java.awt.Image> THUMBNAILS = new HashMap<String, java.awt.Image>();
  private static final java.util.Set<String> ASKED_THUMBNAILS = new java.util.HashSet<String>();
  private static java.util.concurrent.ExecutorService thumbnailsExecutor;

  /**
   * Returns the picture of the 3D model of a type of device if it's drawn already. Otherwise, it's
   * drawn in an other thread and the list is painted again once it's ready.
   */
  private java.awt.Image getThumbnail(final HomeSystems.DeviceType type) {
    return getThumbnail(type.name, type.mount, this.preferences, this.list);
  }

  private static final java.util.Set<Component> THUMBNAIL_VIEWS =
      java.util.Collections.newSetFromMap(new java.util.WeakHashMap<Component, Boolean>());

  /**
   * Returns the picture of the 3D model of a type of device if it's drawn already. Otherwise, it's
   * drawn in an other thread and the components that asked for one are painted again once it's ready.
   * @param mount wall, ceiling or floor
   * @param view  the component that shows the picture
   */
  static java.awt.Image getThumbnail(final String typeName, final String mount,
                                     final com.eteks.sweethome3d.model.UserPreferences preferences, Component view) {
    synchronized (THUMBNAILS) {
      java.awt.Image thumbnail = THUMBNAILS.get(typeName);
      if (thumbnail == null && view != null) {
        THUMBNAIL_VIEWS.add(view);
      }
      if (thumbnail != null || preferences == null || Boolean.getBoolean("com.eteks.sweethome3d.no3D")
          || !ASKED_THUMBNAILS.add(typeName)) {
        return thumbnail;
      }
      if (thumbnailsExecutor == null) {
        thumbnailsExecutor = java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
            public Thread newThread(Runnable runnable) {
              Thread thread = new Thread(runnable, "Device thumbnails");
              thread.setDaemon(true);
              thread.setPriority(Thread.MIN_PRIORITY);
              return thread;
            }
          });
      }
    }
    thumbnailsExecutor.execute(new Runnable() {
        public void run() {
          java.awt.Image thumbnail = null;
          try {
            thumbnail = createThumbnail(typeName, mount, THUMBNAIL_SIZE * 2, preferences);
          } catch (RuntimeException ex) {
            // The symbol of the plan stays alone
          } catch (LinkageError ex) {
            // No 3D here
          }
          if (thumbnail != null) {
            final List<Component> views;
            synchronized (THUMBNAILS) {
              THUMBNAILS.put(typeName, thumbnail);
              views = new ArrayList<Component>(THUMBNAIL_VIEWS);
            }
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                  for (Component component : views) {
                    component.repaint();
                  }
                }
              });
          }
        }
      });
    return null;
  }

  /**
   * Returns a square picture of the 3D model of a type of device seen from the room, a little from
   * the side, or <code>null</code> if it can't be drawn here.
   * @param mount wall, ceiling or floor
   */
  public static java.awt.image.BufferedImage createThumbnail(String typeName, String mount, int size,
                                                             com.eteks.sweethome3d.model.UserPreferences preferences) {
    com.eteks.sweethome3d.model.HomePieceOfFurniture piece = HomeSystems.createPreviewPiece(typeName);
    if (piece == null) {
      return null;
    }
    Home scratchHome = new Home(250);
    // Above a ground of the color of the sky, to draw the device alone
    scratchHome.getEnvironment().setGroundColor(0x9FB0C0);
    scratchHome.getEnvironment().setSkyColor(0xDAF1FF);
    scratchHome.getEnvironment().setGroundTexture(null);
    scratchHome.getEnvironment().setSkyTexture(null);
    scratchHome.getEnvironment().setLightColor(0xD0D0D0);
    piece.setElevation(100);
    scratchHome.addPieceOfFurniture(piece);
    boolean ceiling = "ceiling".equals(mount);
    boolean floor = "floor".equals(mount);
    // What shows of a device on a wall is its plate, at the back of its box
    float extent = ceiling || floor
        ? Math.max(piece.getWidth(), Math.max(piece.getDepth(), piece.getHeight()))
        : Math.max(piece.getWidth(), piece.getHeight());
    double targetY = ceiling || floor || piece.getDepth() > extent ? 0 : -piece.getDepth() / 2 + 1;
    float distance = Math.max(20, extent * 4);
    float centerZ = 100 + piece.getHeight() / 2;
    com.eteks.sweethome3d.model.ObserverCamera camera = scratchHome.getObserverCamera();
    scratchHome.setCamera(camera);
    // The front of a device on a wall faces the room, toward the positive ordinates
    double side = distance * 0.45;
    double front = distance * 0.85;
    double rise = ceiling ? -distance * 0.55 : floor ? distance * 0.6 : distance * 0.3;
    camera.setX((float)side);
    camera.setY((float)(targetY + front));
    camera.setZ((float)(centerZ + rise));
    camera.setYaw((float)(Math.PI - Math.atan2(side, front)));
    camera.setPitch((float)Math.atan2(rise, Math.hypot(side, front)));
    camera.setFieldOfView((float)(2 * Math.atan(extent * 0.8 / Math.sqrt(side * side + front * front + rise * rise))));
    return HomeComponent3D.createOpenGLImage(scratchHome, preferences, size, size, false, false);
  }

  private static String getSystemTitle(String system) {
    return HomeSystems.getLayerLabel(system);
  }

  // ---- The tab of the runs ----

  private JPanel createRunsPanel() {
    this.runSystemComboBox.setName("runSystem");
    this.runSizeComboBox.setName("runSize");
    this.runPlaceComboBox.setName("runPlace");
    this.runHeightField.setName("runHeight");
    this.runCircuitComboBox.setName("runCircuit");
    this.runStatusComboBox.setName("runStatus");
    this.drawButton.setName("drawRun");
    this.runHintLabel.setName("runHint");
    this.runSystemComboBox.setMaximumRowCount(18);
    this.runSystemComboBox.setRenderer(RunPropertiesPanel.createSystemRenderer(this.home));
    this.runSizeComboBox.setEditable(true);
    this.runCircuitComboBox.setEditable(true);
    this.runCircuitComboBox.setModel(new DefaultComboBoxModel(new Object [] {""}));
    this.runStatusComboBox.setSelectedItem("as_built");
    ActionListener optionsListener = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          updateRunOptions(ev.getSource() == runSystemComboBox);
        }
      };
    this.runSystemComboBox.addActionListener(optionsListener);
    this.runPlaceComboBox.addActionListener(optionsListener);
    this.runSizeComboBox.addActionListener(optionsListener);
    this.runStatusComboBox.addActionListener(optionsListener);
    this.runCircuitComboBox.addActionListener(optionsListener);
    this.runHeightField.getDocument().addDocumentListener(new DocumentListener() {
        public void insertUpdate(DocumentEvent ev) {
          updateRunTool();
        }

        public void removeUpdate(DocumentEvent ev) {
          updateRunTool();
        }

        public void changedUpdate(DocumentEvent ev) {
          updateRunTool();
        }
      });
    this.drawButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (drawButton.isSelected()) {
            startDrawing();
          } else {
            stopDrawing();
          }
        }
      });

    JPanel form = new JPanel(new java.awt.GridBagLayout());
    Object [][] rows = {{"System", this.runSystemComboBox}, {"Size", this.runSizeComboBox}, {"Where it runs", this.runPlaceComboBox},
                        {"Height above the floor (cm)", this.runHeightField}, {"Circuit", this.runCircuitComboBox},
                        {"Status", this.runStatusComboBox}};
    for (int row = 0; row < rows.length; row++) {
      form.add(new JLabel((String)rows [row][0]), new java.awt.GridBagConstraints(0, row, 1, 1, 0, 0,
          java.awt.GridBagConstraints.LINE_START, java.awt.GridBagConstraints.NONE, new java.awt.Insets(0, 0, 6, 10), 0, 0));
      form.add((Component)rows [row][1], new java.awt.GridBagConstraints(1, row, 1, 1, 1, 0,
          java.awt.GridBagConstraints.LINE_START, java.awt.GridBagConstraints.HORIZONTAL, new java.awt.Insets(0, 0, 6, 0), 0, 0));
    }
    JLabel help = new JLabel("<html><body style='width: 290px'>"
        + "<b>Drawing a run</b><br>"
        + "Click its points in the plan, one after the other.<br>"
        + "&bull; On a device, the run is attached to it.<br>"
        + "&bull; In a wall, the run follows the middle of the wall.<br>"
        + "&bull; It turns at right angles: hold Shift for any angle.<br>"
        + "&bull; Double-click or Enter ends it, Backspace removes its last point, Escape gives it up.<br><br>"
        + "<b>Changing a run</b><br>"
        + "Select it in the plan with the arrow tool, then drag its square handles, or drag one of its segments "
        + "to pull a new point out of it. Delete removes the handle clicked last. A double-click on its line "
        + "shows its properties and the table of its points.</body></html>");
    help.setVerticalAlignment(JLabel.TOP);
    help.setFont(help.getFont().deriveFont(Font.PLAIN));
    help.setForeground(new Color(0x505050));
    this.runHintLabel.setFont(this.runHintLabel.getFont().deriveFont(Font.PLAIN));
    this.runStatusComboBox.setRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean selected, boolean focus) {
          return super.getListCellRendererComponent(list, "as_built".equals(value) ? "As built: seen or measured"
              : "proposed".equals(value) ? "Proposed: to be done" : "Assumed: where it may be", index, selected, focus);
        }
      });
    help.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xD0D0D0)),
        BorderFactory.createEmptyBorder(10, 0, 0, 0)));
    this.runHintLabel.setVerticalAlignment(JLabel.TOP);
    this.runHintLabel.setPreferredSize(new java.awt.Dimension(330, 62));
    JPanel drawPanel = new JPanel(new BorderLayout(0, 6));
    drawPanel.add(this.drawButton, BorderLayout.NORTH);
    drawPanel.add(this.runHintLabel, BorderLayout.CENTER);
    JPanel top = new JPanel(new BorderLayout(0, 10));
    top.add(form, BorderLayout.NORTH);
    top.add(help, BorderLayout.CENTER);
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    panel.add(top, BorderLayout.CENTER);
    panel.add(drawPanel, BorderLayout.SOUTH);
    updateRunOptions(true);
    return panel;
  }

  private String getRunSystem() {
    return (String)this.runSystemComboBox.getSelectedItem();
  }

  /**
   * Returns the height a run drawn at a height has by default: the one of the outlets, of the stubs and of the registers.
   */
  private static int getDefaultRunHeight(String system) {
    return system.startsWith("plumbing.supply") ? 50 : system.startsWith("plumbing") ? 20 : 30;
  }

  private boolean updatingRunOptions;

  /**
   * Shows the sizes and the usual place of the system chosen, and gives the options to the tool.
   */
  private void updateRunOptions(boolean systemChanged) {
    if (this.updatingRunOptions) {
      return;
    }
    this.updatingRunOptions = true;
    try {
      String system = getRunSystem();
      if (systemChanged) {
        List<String> sizes = HomeSystems.getRunSizes(system);
        this.runSizeComboBox.setModel(new DefaultComboBoxModel(sizes.toArray()));
        this.runSizeComboBox.setSelectedItem(sizes.get(0));
        this.runPlaceComboBox.setSelectedIndex("floor".equals(HomeSystems.getRunPlace(system)) ? 1 : 0);
      }
      String place = RUN_PLACES [this.runPlaceComboBox.getSelectedIndex()];
      boolean custom = "height".equals(place);
      if (!custom) {
        this.runHeightField.setText(String.valueOf(Math.round(HomeSystems.getRunHeight(this.home, this.home.getSelectedLevel(), place))));
      } else if (!this.runHeightField.isEnabled()) {
        this.runHeightField.setText(String.valueOf(getDefaultRunHeight(system)));
      }
      this.runHeightField.setEnabled(custom);
      this.runCircuitComboBox.setEnabled(system.startsWith("electrical"));
      this.drawButton.setEnabled(this.plan != null);
    } finally {
      this.updatingRunOptions = false;
    }
    updateRunTool();
    if (!this.drawButton.isSelected()) {
      setRunHint("\"Draw in the plan\" draws a " + getRunKind() + " through the points you click.");
    }
  }

  private String getRunKind() {
    String system = getRunSystem();
    return system.startsWith("hvac") ? "duct" : system.startsWith("plumbing") ? "pipe" : "cable";
  }

  private void setRunHint(String text) {
    this.runHintLabel.setText("<html><body style='width: 290px'>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
  }

  /**
   * Gives the tool that draws the runs the options chosen.
   */
  private void updateRunTool() {
    if (this.runTool == null || this.updatingRunOptions) {
      return;
    }
    double height = getDefaultRunHeight(getRunSystem());
    try {
      height = Double.parseDouble(this.runHeightField.getText().trim().replace(',', '.'));
    } catch (NumberFormatException ex) {
      // Its usual height
    }
    Object size = this.runSizeComboBox.getEditor().getItem();
    Object circuit = this.runCircuitComboBox.getEditor().getItem();
    this.runTool.setOptions(getRunSystem(), size != null ? size.toString() : null,
        RUN_PLACES [this.runPlaceComboBox.getSelectedIndex()], Math.max(-1000, Math.min(3000, height)),
        (String)this.runStatusComboBox.getSelectedItem(),
        this.runCircuitComboBox.isEnabled() && circuit != null ? circuit.toString() : null);
  }

  /**
   * Shows the tab of the runs.
   */
  public void showRuns() {
    this.tabbedPane.setSelectedIndex(1);
  }

  /**
   * Gives the pointer of the plan to the tool that draws a run.
   */
  private void startDrawing() {
    if (this.plan == null) {
      return;
    }
    stopPlacing();
    if (this.runTool == null) {
      this.runTool = new PlanRunTool(this.home, this.plan, this.runner, new PlanRunTool.Listener() {
          public void hintChanged(String hint) {
            setRunHint(hint);
          }

          public void runDrawn(String answer) {
            // The sentence about what was added
            String result = "Nothing was drawn.";
            for (String line : answer.split("\n")) {
              if (line.startsWith("Added") || line.startsWith("Couldn't") || line.startsWith("Ignored")) {
                result = line;
                break;
              }
            }
            int end = result.indexOf(". It is inside the walls");
            setRunHint(result.substring(0, end > 0 ? end : result.length()).replace("Added the run ", "Drew the run ")
                + ". Click to start an other one.");
          }

          public void stopAsked() {
            stopDrawing();
          }
        });
    }
    this.drawButton.setSelected(true);
    updateRunTool();
    this.plan.setPointerTool(this.runTool);
    setRunHint("Click where the " + getRunKind() + " starts: on a device to attach it, in a wall to follow it, or anywhere. "
        + "Escape puts the tool away.");
  }

  /**
   * Gives the pointer of the plan back to its modes if the tool that draws a run has it.
   */
  public void stopDrawing() {
    this.drawButton.setSelected(false);
    if (this.runTool != null && this.plan != null && this.plan.getPointerTool() == this.runTool) {
      this.runTool.cancel();
      this.plan.setPointerTool(null);
      setRunHint("\"Draw in the plan\" draws a " + getRunKind() + " through the points you click.");
    }
  }

  /**
   * Lists the types whose name, label or system contains the words searched, under the title of their system.
   */
  private void updateList() {
    Object selected = this.list.getSelectedValue();
    // The type chosen changes once, when the list is whole again
    this.updatingList = true;
    try {
      fillList(selected);
    } finally {
      this.updatingList = false;
    }
    updateOptions();
  }

  private void fillList(Object selected) {
    String [] words = this.searchField.getText().trim().toLowerCase(Locale.ENGLISH).split("\\s+");
    this.listModel.clear();
    String system = null;
    HomeSystems.DeviceType first = null;
    for (HomeSystems.DeviceType type : HomeSystems.getDeviceTypes()) {
      String text = (type.name + " " + type.label + " " + type.system + " " + type.mount).toLowerCase(Locale.ENGLISH).replace('_', ' ');
      boolean matches = true;
      for (String word : words) {
        matches &= text.contains(word);
      }
      if (matches) {
        if (!type.system.equals(system)) {
          system = type.system;
          this.listModel.addElement(getSystemTitle(system));
        }
        this.listModel.addElement(type);
        if (first == null) {
          first = type;
        }
      }
    }
    // The type that was chosen if it's still listed, else the first one
    for (int i = 0; i < this.listModel.size(); i++) {
      Object element = this.listModel.get(i);
      if (element instanceof HomeSystems.DeviceType && selected instanceof HomeSystems.DeviceType
          && ((HomeSystems.DeviceType)element).name.equals(((HomeSystems.DeviceType)selected).name)) {
        this.list.setSelectedIndex(i);
        return;
      }
    }
    if (first != null) {
      this.list.setSelectedValue(first, true);
    }
  }

  private HomeSystems.DeviceType getSelectedType() {
    Object value = this.list.getSelectedValue();
    return value instanceof HomeSystems.DeviceType ? (HomeSystems.DeviceType)value : null;
  }

  private void updateOptions() {
    HomeSystems.DeviceType type = getSelectedType();
    this.plateComboBox.setEnabled(type != null && type.plate);
    this.gangSpinner.setEnabled(type != null && type.plate);
    this.styleComboBox.setEnabled(type != null && type.switchStyles);
    this.heightField.setEnabled(type != null && "wall".equals(type.mount));
    this.heightField.setText(type != null && "wall".equals(type.mount) ? String.valueOf(Math.round(type.height)) : "");
    this.circuitComboBox.setEnabled(type != null && "electrical".equals(type.category));
    this.placeButton.setEnabled(type != null && this.plan != null);
    if (type == null) {
      this.placeButton.setSelected(false);
    }
    updateTool();
  }

  private void setStatus(String text) {
    this.statusLabel.setText("<html><body style='width: 240px'>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
  }

  /**
   * Gives the pointer of the plan to the tool that places the chosen type, or back to the plan.
   */
  private void updateTool() {
    if (this.plan == null) {
      return;
    }
    final HomeSystems.DeviceType type = getSelectedType();
    if (!this.placeButton.isSelected() || type == null) {
      if (this.plan.getPointerTool() != null && this.plan.getPointerTool() != this.runTool) {
        this.plan.setPointerTool(null);
      }
      if (this.escapeTaken) {
        // The Escape key of the plan is its own again
        this.plan.getInputMap(JComponent.WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("ESCAPE"), this.planEscapeAction);
        this.escapeTaken = false;
      }
      this.place = null;
      this.point = null;
      setStatus(type == null ? "Choose a device."
          : "\"Place in the plan\" puts a " + type.label.toLowerCase(Locale.ENGLISH) + " at each click"
              + ("wall".equals(type.mount) ? " on the wall under the pointer." : " where the pointer is."));
      return;
    }
    stopDrawing();
    setStatus("Move over " + ("wall".equals(type.mount) ? "a wall" : "the plan") + " and click. Escape or the button stops.");
    if (!this.escapeTaken) {
      // Escape in the plan stops placing
      javax.swing.KeyStroke escape = javax.swing.KeyStroke.getKeyStroke("ESCAPE");
      this.planEscapeAction = this.plan.getInputMap(JComponent.WHEN_FOCUSED).get(escape);
      this.plan.getInputMap(JComponent.WHEN_FOCUSED).put(escape, "stopPlacingDevices");
      this.plan.getActionMap().put("stopPlacingDevices", new javax.swing.AbstractAction() {
          public void actionPerformed(ActionEvent ev) {
            stopPlacing();
          }
        });
      this.escapeTaken = true;
    }
    this.plan.setPointerTool(new PlanComponent.PointerTool() {
        public void pointerMoved(float x, float y) {
          movePointer(type, x, y);
        }

        public void pointerPressed(float x, float y) {
          movePointer(type, x, y);
          placeDevice(type);
        }

        public void paint(Graphics2D g2D, Level level, float planScale) {
          paintPreview(g2D, type, planScale);
        }
      });
  }

  private static String format(double value) {
    return String.valueOf(Math.round(value));
  }

  private Double getDeviceHeight() {
    try {
      double height = Double.parseDouble(this.heightField.getText().trim().replace(',', '.'));
      return height >= 0 && height <= 1000 ? Double.valueOf(height) : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  /**
   * Finds where the device would go and tells its distances.
   */
  private void movePointer(HomeSystems.DeviceType type, float x, float y) {
    this.point = new float [] {x, y};
    if (!"wall".equals(type.mount)) {
      this.place = null;
      setStatus(type.label + " at x " + format(x) + ", y " + format(y) + " cm, " + type.mount + ".");
      return;
    }
    this.place = HomeSystems.getPlaceOnWall(this.home, this.home.getSelectedLevel(), type.name, x, y, WALL_REACH);
    if (this.place == null) {
      setStatus("No straight wall under the pointer.");
      return;
    }
    HomeItemIds.ensureIds(this.home);
    StringBuilder text = new StringBuilder(type.label + " on " + HomeItemIds.getId(this.place.wall) + ", "
        + (this.place.left ? "left" : "right") + " side: " + format(this.place.offset) + " cm from its start, "
        + format(this.place.fromEnd) + " from its end");
    Double height = getDeviceHeight();
    if (height != null) {
      text.append(", center ").append(format(height.doubleValue())).append(" cm high");
    }
    if (this.place.inOpening) {
      text.append(". In the opening of \"").append(this.place.opening.getName()).append("\": move it beside");
    } else if (this.place.opening != null) {
      text.append(". ").append(format(this.place.fromCasing)).append(" cm from the edge of \"")
          .append(this.place.opening.getName()).append("\"").append(this.place.atLatch ? ", at its latch side" : "");
    }
    setStatus(text + ".");
  }

  private void placeDevice(HomeSystems.DeviceType type) {
    if ("wall".equals(type.mount) && this.place == null) {
      return;
    }
    HomeItemIds.ensureIds(this.home);
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "add_device");
    command.put("type", type.name);
    if (this.place != null) {
      command.put("wall", HomeItemIds.getId(this.place.wall));
      command.put("offset", Double.valueOf(this.place.offset));
      command.put("side", this.place.left ? "left" : "right");
      Double height = getDeviceHeight();
      if (height != null) {
        command.put("height", height);
      }
    } else {
      command.put("x", Double.valueOf(this.point [0]));
      command.put("y", Double.valueOf(this.point [1]));
      if (this.home.getSelectedLevel() != null) {
        command.put("level", this.home.getSelectedLevel().getName());
      }
    }
    if (type.plate) {
      command.put("plate", this.plateComboBox.getSelectedItem());
      command.put("gang", this.gangSpinner.getValue());
    }
    if (type.switchStyles) {
      command.put("style", this.styleComboBox.getSelectedItem());
    }
    Object circuit = this.circuitComboBox.getEditor().getItem();
    if ("electrical".equals(type.category) && circuit != null && circuit.toString().trim().length() > 0) {
      command.put("circuit", circuit.toString().trim());
    }
    command.put("status", this.statusComboBox.getSelectedItem());
    Runnable placedListener = this.onceListener;
    boolean once = this.onceOptions != null;
    if (once) {
      command.putAll(this.onceOptions);
    }
    String answer = this.runner.run(command);
    // The sentence about what was added
    String result = "Nothing was placed.";
    for (String line : answer.split("\n")) {
      if (line.startsWith("Added") || line.startsWith("Couldn't") || line.startsWith("Ignored")) {
        result = line;
        break;
      }
    }
    setStatus(result.replace("Added the ", "Placed the "));
    this.plan.systemsChanged();
    if (once) {
      // The one device that was asked is placed
      stopPlacing();
      if (placedListener != null && result.startsWith("Added")) {
        placedListener.run();
      }
    }
  }

  /**
   * Paints the device where it would go, with its distances to the two ends of its wall.
   */
  private void paintPreview(Graphics2D g2D, HomeSystems.DeviceType type, float planScale) {
    if (this.point == null) {
      return;
    }
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    float [] size = HomeSystems.getPlanSize(type.name);
    double x = this.place != null ? this.place.x : this.point [0];
    double y = this.place != null ? this.place.y : this.point [1];
    if ("wall".equals(type.mount) && this.place == null) {
      return;
    }
    Color color = this.place != null && this.place.inOpening ? new Color(0xC0392B)
        : "plumbing".equals(type.category) ? new Color(0x1F618D)
        : "hvac".equals(type.category) ? new Color(0x1E8449)
        : "lowvoltage".equals(type.category) ? new Color(0x6C3483) : new Color(0xA93226);
    AffineTransform transform = g2D.getTransform();
    g2D.translate(x, y);
    g2D.rotate(this.place != null ? this.place.angle : 0);
    Rectangle2D shape = new Rectangle2D.Double(-size [0] / 2, -size [1] / 2, size [0], size [1]);
    g2D.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 70));
    g2D.fill(shape);
    g2D.setColor(color);
    g2D.setStroke(new BasicStroke(1.5f / planScale));
    g2D.draw(shape);
    g2D.setTransform(transform);
    if (this.place == null) {
      return;
    }
    // A line along the wall from each of its ends to the device, with its length
    double length = this.place.wall.getLength();
    double dx = (this.place.wall.getXEnd() - this.place.wall.getXStart()) / length;
    double dy = (this.place.wall.getYEnd() - this.place.wall.getYStart()) / length;
    double normalX = this.place.left ? dy : -dy;
    double normalY = this.place.left ? -dx : dx;
    double distance = this.place.wall.getThickness() / 2 + size [1] + 14 / planScale;
    double startX = this.place.wall.getXStart() + normalX * distance;
    double startY = this.place.wall.getYStart() + normalY * distance;
    double endX = this.place.wall.getXEnd() + normalX * distance;
    double endY = this.place.wall.getYEnd() + normalY * distance;
    double middleX = startX + dx * this.place.offset;
    double middleY = startY + dy * this.place.offset;
    float dash = 4 / planScale;
    g2D.setStroke(new BasicStroke(1 / planScale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float [] {dash, dash}, 0));
    g2D.draw(new Line2D.Double(startX, startY, endX, endY));
    g2D.setStroke(new BasicStroke(1 / planScale));
    double tick = 5 / planScale;
    for (double [] end : new double [][] {{startX, startY}, {middleX, middleY}, {endX, endY}}) {
      g2D.draw(new Line2D.Double(end [0] - normalX * tick, end [1] - normalY * tick, end [0] + normalX * tick, end [1] + normalY * tick));
    }
    g2D.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 100).deriveFont(11 / planScale));
    paintLength(g2D, format(this.place.offset), (startX + middleX) / 2, (startY + middleY) / 2, normalX, normalY, planScale);
    paintLength(g2D, format(this.place.fromEnd), (middleX + endX) / 2, (middleY + endY) / 2, normalX, normalY, planScale);
  }

  private static void paintLength(Graphics2D g2D, String text, double x, double y, double normalX, double normalY, float planScale) {
    Rectangle2D bounds = g2D.getFontMetrics().getStringBounds(text, g2D);
    double distance = 10 / planScale;
    float textX = (float)(x + normalX * (distance + Math.abs(normalX) * bounds.getWidth() / 2) - bounds.getWidth() / 2);
    float textY = (float)(y + normalY * distance + bounds.getHeight() * 0.3);
    Color color = g2D.getColor();
    g2D.setColor(new Color(255, 255, 255, 200));
    g2D.fill(new Rectangle2D.Double(textX - 2 / planScale, textY - bounds.getHeight() * 0.8, bounds.getWidth() + 4 / planScale,
        bounds.getHeight()));
    g2D.setColor(color);
    g2D.drawString(text, textX, textY);
  }

  /**
   * Returns the component of the plan among <code>component</code> and its children, or <code>null</code>.
   */
  public static PlanComponent findPlanComponent(Component component) {
    if (component instanceof PlanComponent) {
      return (PlanComponent)component;
    } else if (component instanceof java.awt.Container) {
      for (Component child : ((java.awt.Container)component).getComponents()) {
        PlanComponent planComponent = findPlanComponent(child);
        if (planComponent != null) {
          return planComponent;
        }
      }
    }
    return null;
  }

  /**
   * Returns the window of a component, to own a palette.
   */
  static Window getWindow(JComponent component) {
    return SwingUtilities.getWindowAncestor(component);
  }
}

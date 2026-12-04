/*
 * WallStudsPanel.java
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
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * The form of the studs of the selected walls: their spacing, the place of the first one, the end
 * they are measured from, the lumber, whether they were checked on site, and for one wall the list
 * of its studs with a drawing of the wall that follows what is typed.
 * {@link #getCommand()} gives the <code>set_wall_studs</code> command that stores what the form shows.
 * @author Sweet Home 3D contributors
 */
public class WallStudsPanel extends JPanel {
  private static final Color TOOL_COLOR = new Color(0x1F6FD0);

  private final Home                 home;
  private final List<Wall>           walls;
  private final Wall                 wall;
  private final double               length;
  private HomeWallStuds.Layout       layout;
  private boolean                    reset;
  private boolean                    updating;

  final JTextField       spacingField = new JTextField(6);
  final JTextField       offsetField = new JTextField(6);
  final JComboBox        fromComboBox = new JComboBox(new String [] {"the start of the wall", "the end of the wall"});
  final JComboBox        sizeComboBox = new JComboBox(new String [] {"2x4", "2x6"});
  final JCheckBox        asBuiltCheckBox = new JCheckBox("As built: the studs were checked on site");
  final JTextField       sourceField = new JTextField(24);
  final DefaultListModel studsModel = new DefaultListModel();
  final JList            studsList = new JList(this.studsModel);
  final JTextField       positionField = new JTextField(6);
  final JButton          addButton = new JButton("Add");
  final JButton          removeButton = new JButton("Remove");
  final JCheckBox        explicitCheckBox = new JCheckBox("Only the studs listed (wall measured stud by stud)");
  final JButton          resetButton = new JButton("Reset to regular spacing");
  final JCheckBox        resetCheckBox = new JCheckBox("Reset to regular spacing: forget the studs measured one by one");
  final JLabel           countLabel = new JLabel(" ");
  final Preview          preview = new Preview();

  /**
   * A stud of the list.
   */
  private static final class StudItem {
    private final HomeWallStuds.Member member;
    private final String               text;

    private StudItem(HomeWallStuds.Member member, String text) {
      this.member = member;
      this.text = text;
    }

    @Override
    public String toString() {
      return this.text;
    }
  }

  /**
   * @param walls the walls the form is about: the list of studs and the drawing are the ones of the first wall
   */
  public WallStudsPanel(Home home, List<Wall> walls) {
    super(new GridBagLayout());
    this.home = home;
    this.walls = new ArrayList<Wall>(walls);
    this.wall = walls.get(0);
    this.length = this.wall.getLength();
    this.layout = HomeWallStuds.getLayout(this.wall, HomeWallStuds.DEFAULT_SPACING);
    createComponents();
    layoutComponents();
    updateFields();
    updateStuds();
  }

  private static String format(double value) {
    String text = String.format(Locale.US, "%.2f", value);
    text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
    return text.equals("-0") ? "0" : text;
  }

  private static Double parse(JTextField field, double minimum, double maximum) {
    try {
      String text = field.getText().trim().replace(',', '.');
      double unit = 1;
      if (text.toLowerCase(Locale.ENGLISH).matches(".*(in|\")$")) {
        // Inches typed as 16 in or 16"
        unit = 2.54;
        text = text.replaceAll("(?i)\\s*(in|\")$", "");
      } else if (text.toLowerCase(Locale.ENGLISH).endsWith("cm")) {
        text = text.substring(0, text.length() - 2).trim();
      }
      double value = Double.parseDouble(text) * unit;
      return value >= minimum && value <= maximum ? Double.valueOf(value) : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private boolean isSingleWall() {
    return this.walls.size() == 1;
  }

  private void createComponents() {
    DocumentListener fieldListener = new DocumentListener() {
        public void insertUpdate(DocumentEvent ev) {
          fieldsChanged();
        }

        public void removeUpdate(DocumentEvent ev) {
          fieldsChanged();
        }

        public void changedUpdate(DocumentEvent ev) {
          fieldsChanged();
        }
      };
    this.spacingField.getDocument().addDocumentListener(fieldListener);
    this.offsetField.getDocument().addDocumentListener(fieldListener);
    ActionListener choiceListener = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          fieldsChanged();
        }
      };
    this.fromComboBox.addActionListener(choiceListener);
    this.sizeComboBox.addActionListener(choiceListener);
    this.asBuiltCheckBox.addActionListener(choiceListener);
    this.spacingField.setToolTipText("The distance between the centers of the studs, in cm. 16 in is typed as it is.");
    this.offsetField.setToolTipText("The distance from the end of the wall to the center of its first stud, in cm.");
    this.sourceField.setToolTipText("Where the layout comes from: a stud finder, a photo of the open wall, the plans...");
    this.positionField.setToolTipText("The distance from the end of the wall to the center of the stud to add, in cm.");

    this.studsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    this.studsList.setVisibleRowCount(7);
    this.studsList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, this.studsList.getFont().getSize()));
    this.studsList.setCellRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean selected, boolean focus) {
          JLabel label = (JLabel)super.getListCellRendererComponent(list, value, index, selected, focus);
          if (value instanceof StudItem && !((StudItem)value).member.isEditable() && !selected) {
            label.setForeground(Color.GRAY);
          }
          return label;
        }
      });
    this.studsList.addListSelectionListener(new ListSelectionListener() {
        public void valueChanged(ListSelectionEvent ev) {
          updateButtons();
          preview.repaint();
        }
      });
    ActionListener addListener = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          addStud();
        }
      };
    this.addButton.addActionListener(addListener);
    this.positionField.addActionListener(addListener);
    this.removeButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          removeStud();
        }
      });
    this.explicitCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          setExplicit(explicitCheckBox.isSelected());
        }
      });
    this.resetButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          resetStuds();
        }
      });
    this.explicitCheckBox.setToolTipText("The regular studs are left out: the wall has the studs of the list, its end studs "
        + "and the ones beside its doors and windows.");
  }

  private JButton createSpacingButton(String text, final double spacing) {
    JButton button = new JButton(text);
    button.setMargin(new Insets(1, 6, 1, 6));
    button.setFocusable(false);
    button.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          spacingField.setText(format(spacing));
        }
      });
    return button;
  }

  private void layoutComponents() {
    int row = 0;
    Insets labelInsets = new Insets(4, 0, 4, 8);
    Insets fieldInsets = new Insets(4, 0, 4, 0);
    this.preview.setPreferredSize(new Dimension(560, 118));
    add(this.preview, new GridBagConstraints(0, row++, 2, 1, 1, 0, GridBagConstraints.CENTER, GridBagConstraints.HORIZONTAL,
        new Insets(0, 0, 10, 0), 0, 0));

    JPanel spacingPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
    spacingPanel.add(this.spacingField);
    spacingPanel.add(new JLabel(" cm   "));
    for (JButton button : new JButton [] {createSpacingButton("16 in", 40.64), createSpacingButton("24 in", 60.96),
                                          createSpacingButton("40 cm", 40), createSpacingButton("60 cm", 60)}) {
      spacingPanel.add(button);
      spacingPanel.add(new JLabel(" "));
    }
    add(new JLabel("Spacing on center:"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_END,
        GridBagConstraints.NONE, labelInsets, 0, 0));
    add(spacingPanel, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.NONE,
        fieldInsets, 0, 0));

    JPanel offsetPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
    offsetPanel.add(this.offsetField);
    offsetPanel.add(new JLabel(" cm from  "));
    offsetPanel.add(this.fromComboBox);
    add(new JLabel("First stud at:"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_END,
        GridBagConstraints.NONE, labelInsets, 0, 0));
    add(offsetPanel, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.NONE,
        fieldInsets, 0, 0));

    add(new JLabel("Lumber:"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_END,
        GridBagConstraints.NONE, labelInsets, 0, 0));
    add(this.sizeComboBox, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.NONE,
        fieldInsets, 0, 0));

    add(this.asBuiltCheckBox, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.NONE,
        fieldInsets, 0, 0));

    add(new JLabel("Source:"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.LINE_END,
        GridBagConstraints.NONE, labelInsets, 0, 0));
    add(this.sourceField, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL,
        fieldInsets, 0, 0));

    if (isSingleWall()) {
      JPanel studsPanel = new JPanel(new GridBagLayout());
      JScrollPane scrollPane = new JScrollPane(this.studsList);
      scrollPane.setPreferredSize(new Dimension(250, 150));
      studsPanel.add(scrollPane, new GridBagConstraints(0, 0, 1, 4, 0, 1, GridBagConstraints.LINE_START, GridBagConstraints.VERTICAL,
          new Insets(0, 0, 0, 12), 0, 0));
      JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
      addPanel.add(this.positionField);
      addPanel.add(new JLabel(" cm  "));
      addPanel.add(this.addButton);
      addPanel.add(new JLabel("  "));
      addPanel.add(this.removeButton);
      studsPanel.add(addPanel, new GridBagConstraints(1, 0, 1, 1, 1, 0, GridBagConstraints.FIRST_LINE_START, GridBagConstraints.NONE,
          new Insets(0, 0, 8, 0), 0, 0));
      studsPanel.add(this.explicitCheckBox, new GridBagConstraints(1, 1, 1, 1, 1, 0, GridBagConstraints.FIRST_LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 8, 0), 0, 0));
      studsPanel.add(this.resetButton, new GridBagConstraints(1, 2, 1, 1, 1, 0, GridBagConstraints.FIRST_LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 8, 0), 0, 0));
      studsPanel.add(this.countLabel, new GridBagConstraints(1, 3, 1, 1, 1, 1, GridBagConstraints.LAST_LINE_START,
          GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
      add(new JLabel("Studs:"), new GridBagConstraints(0, row, 1, 1, 0, 0, GridBagConstraints.FIRST_LINE_END,
          GridBagConstraints.NONE, new Insets(8, 0, 4, 8), 0, 0));
      add(studsPanel, new GridBagConstraints(1, row++, 1, 1, 1, 1, GridBagConstraints.LINE_START, GridBagConstraints.BOTH,
          new Insets(6, 0, 0, 0), 0, 0));
    } else {
      add(this.resetCheckBox, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.NONE,
          fieldInsets, 0, 0));
      JLabel note = new JLabel("<html><body style='width: 400px'>These choices go to the " + this.walls.size()
          + " selected walls. The drawing shows the first one; the studs of a wall are listed and edited one by one "
          + "when it is selected alone, or with the stud tool of the plan.</body></html>");
      note.setForeground(Color.DARK_GRAY);
      add(note, new GridBagConstraints(1, row++, 1, 1, 1, 0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL,
          new Insets(6, 0, 0, 0), 0, 0));
      this.resetCheckBox.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            if (resetCheckBox.isSelected()) {
              resetStuds();
            }
          }
        });
    }
  }

  /**
   * Shows the layout in the fields.
   */
  private void updateFields() {
    this.updating = true;
    this.spacingField.setText(format(this.layout.getSpacing()));
    this.offsetField.setText(format(this.layout.getOffset()));
    this.fromComboBox.setSelectedIndex(this.layout.isFromEnd() ? 1 : 0);
    this.sizeComboBox.setSelectedItem(this.layout.getSize());
    this.asBuiltCheckBox.setSelected(this.layout.isAsBuilt());
    this.sourceField.setText(this.layout.getSource() != null ? this.layout.getSource() : "");
    this.explicitCheckBox.setSelected(this.layout.getStuds() != null);
    this.updating = false;
  }

  /**
   * Reads the fields into the layout, and draws the wall again.
   */
  private void fieldsChanged() {
    if (this.updating) {
      return;
    }
    Double spacing = parse(this.spacingField, 10, 200);
    this.spacingField.setForeground(spacing != null ? this.sourceField.getForeground() : Color.RED);
    if (spacing != null) {
      this.layout.setSpacing(spacing.doubleValue());
    }
    Double offset = parse(this.offsetField, 0, 400);
    this.offsetField.setForeground(offset != null ? this.sourceField.getForeground() : Color.RED);
    if (offset != null) {
      this.layout.setOffset(offset.doubleValue());
    }
    this.layout.setFromEnd(this.fromComboBox.getSelectedIndex() == 1, this.length);
    this.layout.setSize((String)this.sizeComboBox.getSelectedItem());
    this.layout.setAsBuilt(this.asBuiltCheckBox.isSelected());
    updateStuds();
  }

  /**
   * Returns <code>true</code> if the numbers typed are ones the command takes.
   */
  public boolean isValidInput() {
    return parse(this.spacingField, 10, 200) != null && parse(this.offsetField, 0, 400) != null;
  }

  /**
   * Lists the studs of the wall with the layout of the form, and draws them.
   */
  private void updateStuds() {
    List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, this.wall, this.layout);
    Object selected = this.studsList.getSelectedValue();
    double selectedPosition = selected instanceof StudItem ? ((StudItem)selected).member.getPosition() : Double.NaN;
    this.studsModel.clear();
    int count = 0;
    int asBuilt = 0;
    // From the end of the wall the studs are measured from
    List<HomeWallStuds.Member> listedMembers = new ArrayList<HomeWallStuds.Member>(members);
    if (this.layout.isFromEnd()) {
      java.util.Collections.reverse(listedMembers);
    }
    for (HomeWallStuds.Member member : listedMembers) {
      if (member.isFullStud()) {
        double position = this.layout.toStart(member.getPosition(), this.length);
        String kind = member.getKind() == HomeWallStuds.Kind.END_STUD ? "end of the wall"
            : member.getKind() == HomeWallStuds.Kind.KING_STUD ? "beside an opening"
            : member.getSource() == HomeWallStuds.Source.REGULAR ? "regular" : "measured";
        this.studsModel.addElement(new StudItem(member, String.format(Locale.US, "%7.1f cm   %s", position, kind)));
        if (Math.abs(member.getPosition() - selectedPosition) < 0.01) {
          this.studsList.setSelectedIndex(this.studsModel.size() - 1);
        }
        count++;
        if (member.isAsBuilt()) {
          asBuilt++;
        }
      }
    }
    this.countLabel.setText(count + (count == 1 ? " stud, " : " studs, ") + (asBuilt == count ? "as built" : asBuilt == 0 ? "assumed"
        : asBuilt + " as built"));
    this.preview.members = members;
    this.preview.repaint();
    updateButtons();
  }

  private void updateButtons() {
    Object selected = this.studsList.getSelectedValue();
    this.removeButton.setEnabled(selected instanceof StudItem && ((StudItem)selected).member.isEditable());
    boolean regular = this.layout.getStuds() == null;
    this.spacingField.setEnabled(regular);
    this.offsetField.setEnabled(regular);
  }

  /**
   * Adds the stud typed in the field of positions.
   */
  void addStud() {
    Double position = parse(this.positionField, 0, this.length);
    if (position == null) {
      this.positionField.requestFocusInWindow();
      this.positionField.selectAll();
      return;
    }
    HomeWallStuds.Layout changed = HomeWallStuds.addStud(this.layout, this.length, this.layout.toStart(position.doubleValue(), this.length));
    if (changed != null) {
      this.layout = changed;
      this.reset = false;
      this.positionField.setText("");
      updateStuds();
      // Shows the new stud
      double added = this.layout.toStart(position.doubleValue(), this.length);
      for (int i = 0; i < this.studsModel.size(); i++) {
        if (Math.abs(((StudItem)this.studsModel.get(i)).member.getPosition() - added) < 2) {
          this.studsList.setSelectedIndex(i);
          this.studsList.ensureIndexIsVisible(i);
        }
      }
    }
  }

  /**
   * Removes the stud selected in the list.
   */
  void removeStud() {
    Object selected = this.studsList.getSelectedValue();
    if (selected instanceof StudItem) {
      int index = this.studsList.getSelectedIndex();
      HomeWallStuds.Layout changed = HomeWallStuds.removeStud(this.layout, this.length, ((StudItem)selected).member.getPosition(), 0.6);
      if (changed != null) {
        this.layout = changed;
        updateStuds();
        if (!this.studsModel.isEmpty()) {
          this.studsList.setSelectedIndex(Math.min(index, this.studsModel.size() - 1));
        }
      }
    }
  }

  /**
   * Keeps the studs of the list as the only ones of the wall, or goes back to the regular ones with them added.
   */
  void setExplicit(boolean explicit) {
    if (explicit && this.layout.getStuds() == null) {
      List<Double> studs = new ArrayList<Double>();
      for (HomeWallStuds.Member member : HomeWallStuds.getMembers(this.home, this.wall, this.layout)) {
        if (member.isFullStud() && member.getSource() != HomeWallStuds.Source.AUTOMATIC) {
          studs.add(Double.valueOf(this.layout.toStart(member.getPosition(), this.length)));
        }
      }
      this.layout.setStuds(studs);
      this.layout.setAdded(null);
      this.layout.setRemoved(null);
    } else if (!explicit && this.layout.getStuds() != null) {
      this.layout.setStuds(null);
    }
    updateStuds();
  }

  /**
   * Forgets the studs given one by one.
   */
  void resetStuds() {
    this.layout.setStuds(null);
    this.layout.setAdded(null);
    this.layout.setRemoved(null);
    this.layout.setBlocking(null);
    this.reset = true;
    this.explicitCheckBox.setSelected(false);
    updateStuds();
  }

  /**
   * Returns the command that stores what this form shows for its walls.
   */
  public Map<String, Object> getCommand() {
    HomeItemIds.ensureIds(this.home);
    Map<String, Object> command = new LinkedHashMap<String, Object>();
    command.put("action", "set_wall_studs");
    List<String> ids = new ArrayList<String>();
    for (Wall selectedWall : this.walls) {
      ids.add(HomeItemIds.getId(selectedWall));
    }
    command.put("ids", ids);
    if (isSingleWall() || this.reset) {
      // The whole layout of the wall is the one of the form
      command.put("reset", Boolean.TRUE);
    }
    command.put("from", this.layout.isFromEnd() ? "end" : "start");
    command.put("spacing", Double.valueOf(this.layout.getSpacing()));
    command.put("offset", Double.valueOf(this.layout.getOffset()));
    command.put("size", this.layout.getSize());
    command.put("status", this.layout.isAsBuilt() ? "as_built" : "assumed");
    command.put("source", this.sourceField.getText().trim());
    if (isSingleWall()) {
      if (this.layout.getStuds() != null) {
        command.put("studs", this.layout.getStuds());
      }
      if (!this.layout.getRemoved().isEmpty()) {
        command.put("remove", this.layout.getRemoved());
      }
      if (!this.layout.getAdded().isEmpty()) {
        command.put("add", this.layout.getAdded());
      }
      if (!this.layout.getBlocking().isEmpty()) {
        List<Object> blocks = new ArrayList<Object>();
        for (double [] block : this.layout.getBlocking()) {
          Map<String, Object> blockMap = new LinkedHashMap<String, Object>();
          blockMap.put("from", Double.valueOf(block [0]));
          blockMap.put("to", Double.valueOf(block [1]));
          blockMap.put("height", Double.valueOf(block [2]));
          blocks.add(blockMap);
        }
        command.put("blocking", blocks);
      }
    }
    return command;
  }

  /**
   * Returns the title of the dialog of this form.
   */
  public String getTitle() {
    HomeItemIds.ensureIds(this.home);
    return isSingleWall() ? "Studs of the wall " + HomeItemIds.getId(this.wall) : "Studs of " + this.walls.size() + " walls";
  }

  /**
   * Shows this form in a dialog and returns <code>true</code> if the user confirmed it with numbers that are right.
   */
  public boolean showDialog(JComponent parent) {
    while (JOptionPane.showConfirmDialog(SwingUtilities.getRootPane(parent), this, getTitle(),
               JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
      if (isValidInput()) {
        return true;
      }
      JOptionPane.showMessageDialog(SwingUtilities.getRootPane(parent),
          "The spacing goes from 10 to 200 cm, and the first stud is 0 to 400 cm from the end of the wall.");
    }
    return false;
  }

  /**
   * The drawing of the wall seen from above, with its openings and its studs.
   */
  final class Preview extends JComponent {
    private List<HomeWallStuds.Member> members = new ArrayList<HomeWallStuds.Member>();

    Preview() {
      setOpaque(true);
      setBorder(BorderFactory.createLineBorder(new Color(0xC8C8C8)));
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2D = (Graphics2D)g.create();
      g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      int width = getWidth();
      int height = getHeight();
      g2D.setColor(Color.WHITE);
      g2D.fillRect(0, 0, width, height);
      g2D.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
      FontMetrics metrics = g2D.getFontMetrics();
      double margin = 30;
      double scale = (width - 2 * margin) / length;
      double thickness = Math.max(14, Math.min(34, wall.getThickness() * scale));
      double depth = Math.max(8, Math.min(thickness - 4, HomeWallStuds.getDepth(wall, layout) * scale));
      double middle = 50;
      double top = middle - thickness / 2;
      // The wall
      Rectangle2D wallShape = new Rectangle2D.Double(margin, top, length * scale, thickness);
      g2D.setColor(new Color(0xEDEDED));
      g2D.fill(wallShape);
      g2D.setColor(new Color(0x555555));
      g2D.setStroke(new BasicStroke(1.2f));
      g2D.draw(wallShape);
      // Its doors and windows
      for (double [] opening : HomeWallStuds.getOpenings(home, wall)) {
        Rectangle2D openingShape = new Rectangle2D.Double(margin + opening [0] * scale, top, (opening [1] - opening [0]) * scale, thickness);
        g2D.setColor(Color.WHITE);
        g2D.fill(openingShape);
        g2D.setColor(new Color(0x555555));
        g2D.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float [] {3, 2}, 0));
        g2D.draw(openingShape);
        String text = "opening";
        if (metrics.stringWidth(text) + 6 < openingShape.getWidth()) {
          g2D.setColor(new Color(0x808080));
          g2D.drawString(text, (float)(openingShape.getCenterX() - metrics.stringWidth(text) / 2.), (float)(middle + metrics.getAscent() / 2. - 1));
        }
      }
      // Its studs and its blocking
      Object selected = studsList.getSelectedValue();
      double selectedPosition = selected instanceof StudItem ? ((StudItem)selected).member.getPosition() : Double.NaN;
      double studWidth = Math.max(2.5, HomeWallStuds.STUD_THICKNESS * scale);
      g2D.setStroke(new BasicStroke(1));
      for (HomeWallStuds.Member member : this.members) {
        if (member.getKind() == HomeWallStuds.Kind.BLOCKING) {
          g2D.setColor(PlanStudsPainter.AS_BUILT_COLOR);
          g2D.setStroke(new BasicStroke(1.6f));
          g2D.draw(new Line2D.Double(margin + member.getStart() * scale, middle, margin + member.getEnd() * scale, middle));
          g2D.setStroke(new BasicStroke(1));
        }
      }
      for (HomeWallStuds.Member member : this.members) {
        if (member.isFullStud()) {
          Rectangle2D stud = new Rectangle2D.Double(margin + member.getPosition() * scale - studWidth / 2, middle - depth / 2, studWidth, depth);
          if (member.isAsBuilt()) {
            g2D.setColor(PlanStudsPainter.AS_BUILT_COLOR);
            g2D.fill(stud);
            g2D.setColor(PlanStudsPainter.AS_BUILT_OUTLINE_COLOR);
            g2D.draw(stud);
          } else {
            g2D.setColor(new Color(0xFBF3E6));
            g2D.fill(stud);
            g2D.setColor(PlanStudsPainter.ASSUMED_COLOR);
            g2D.draw(stud);
          }
          if (Math.abs(member.getPosition() - selectedPosition) < 0.01) {
            g2D.setColor(TOOL_COLOR);
            g2D.setStroke(new BasicStroke(2));
            g2D.draw(new Rectangle2D.Double(stud.getX() - 2.5, stud.getY() - 2.5, stud.getWidth() + 5, stud.getHeight() + 5));
            g2D.setStroke(new BasicStroke(1));
          }
        }
      }
      // The ends of the wall, and the one the studs are measured from
      g2D.setColor(new Color(0x333333));
      String startText = "start";
      String endText = "end";
      float labelY = (float)(top - 7);
      g2D.drawString(startText, (float)margin, labelY);
      g2D.drawString(endText, (float)(margin + length * scale - metrics.stringWidth(endText)), labelY);
      String lengthText = String.format(Locale.US, "%.2f m", length / 100) + ", " + format(wall.getThickness()) + " cm thick";
      g2D.setColor(new Color(0x808080));
      g2D.drawString(lengthText, (float)(width / 2. - metrics.stringWidth(lengthText) / 2.), labelY);
      // An arrow from the end the positions are measured from
      double arrowY = top + thickness + 12;
      double from = layout.isFromEnd() ? margin + length * scale : margin;
      double direction = layout.isFromEnd() ? -1 : 1;
      g2D.setColor(TOOL_COLOR);
      g2D.draw(new Line2D.Double(from, arrowY - 5, from, arrowY + 5));
      g2D.draw(new Line2D.Double(from, arrowY, from + direction * 46, arrowY));
      g2D.draw(new Line2D.Double(from + direction * 46, arrowY, from + direction * 41, arrowY - 3.5));
      g2D.draw(new Line2D.Double(from + direction * 46, arrowY, from + direction * 41, arrowY + 3.5));
      String measureText = "measured from here";
      g2D.drawString(measureText, (float)(layout.isFromEnd() ? from - 52 - metrics.stringWidth(measureText) : from + 52),
          (float)(arrowY + metrics.getAscent() / 2. - 1.5));
      // What the colors mean
      float legendY = height - 10;
      float legendX = (float)margin;
      Rectangle2D swatch = new Rectangle2D.Double(legendX, legendY - 9, 5, 10);
      g2D.setColor(PlanStudsPainter.AS_BUILT_COLOR);
      g2D.fill(swatch);
      g2D.setColor(PlanStudsPainter.AS_BUILT_OUTLINE_COLOR);
      g2D.draw(swatch);
      g2D.setColor(new Color(0x333333));
      g2D.drawString("as built", legendX + 11, legendY);
      legendX += 11 + metrics.stringWidth("as built") + 18;
      swatch = new Rectangle2D.Double(legendX, legendY - 9, 5, 10);
      g2D.setColor(new Color(0xFBF3E6));
      g2D.fill(swatch);
      g2D.setColor(PlanStudsPainter.ASSUMED_COLOR);
      g2D.draw(swatch);
      g2D.setColor(new Color(0x333333));
      g2D.drawString("assumed", legendX + 11, legendY);
      g2D.dispose();
    }
  }
}

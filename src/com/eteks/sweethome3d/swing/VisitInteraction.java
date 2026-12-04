/*
 * VisitInteraction.java
 *
 * Sweet Home 3D, Copyright (c) 2024 Space Mushrooms <info@sweethome3d.com>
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
import java.awt.Font;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JWindow;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeVisitActions;

/**
 * What a visitor changes in the home during a virtual visit in the 3D view: a cross at the center of
 * the view, a label that names the door, the switch, the light or the piece with states under it and
 * what the key E does on it, and the key itself. A door turns or slides in a few pictures; the other
 * pieces change at once. Each change is one undo step.
 * @author Sweet Home 3D
 */
public class VisitInteraction {
  private static final String RESET_PREFERENCE = "visitReset";
  private static final String DOORS_BLOCK_PREFERENCE = "visitDoorsBlock";
  /** The pictures of a door that opens, and the time between two of them in milliseconds: 0.4 s in all. */
  private static final int    ANIMATION_STEPS = 6;
  private static final int    ANIMATION_DELAY = 66;
  /** A longer step of the visitor is a jump to an other place, which no door stops. */
  private static final float  LONGEST_STEP = 80;

  private final Home            home;
  private final UserPreferences preferences;
  private final HomeController  controller;
  private final JComponent      view3D;
  private HomeVisitActions      actions;
  private Timer                 timer;
  private Timer                 animation;
  private JWindow               crossWindow;
  private JWindow               labelWindow;
  private JLabel                label;
  private HomeVisitActions.Target target;
  private boolean               visiting;
  private boolean               keyDown;
  private Timer                 keyReleaseTimer;
  private boolean               reset;
  private boolean               doorsBlock;
  private float                 lastX;
  private float                 lastY;
  private boolean               movingBack;
  private int                   ticksOutOfWindow;

  /**
   * Creates the interaction of the visitor of <code>home</code> with what is shown in <code>view3D</code>.
   */
  public VisitInteraction(Home home, UserPreferences preferences, HomeController controller, JComponent view3D) {
    this.home = home;
    this.preferences = preferences;
    this.controller = controller;
    this.view3D = view3D;
    try {
      java.util.prefs.Preferences node = java.util.prefs.Preferences.userNodeForPackage(VisitInteraction.class);
      this.reset = node.getBoolean(RESET_PREFERENCE, false);
      this.doorsBlock = node.getBoolean(DOORS_BLOCK_PREFERENCE, false);
    } catch (RuntimeException ex) {
      // Changes are kept and doors stop no one
    }
    installKeys();
    Camera visitor = home.getObserverCamera();
    this.lastX = visitor.getX();
    this.lastY = visitor.getY();
    visitor.addPropertyChangeListener(new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (Camera.Property.X.name().equals(ev.getPropertyName())
              || Camera.Property.Y.name().equals(ev.getPropertyName())) {
            visitorMoved();
          }
        }
      });
    this.timer = new Timer(150, new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          update();
        }
      });
    this.timer.start();
  }

  /**
   * Returns <code>true</code> if what a visit changed is put back when the visit ends.
   */
  public boolean isReset() {
    return this.reset;
  }

  public void setReset(boolean reset) {
    this.reset = reset;
    save(RESET_PREFERENCE, reset);
    if (this.actions != null) {
      if (reset && this.visiting && !this.actions.isVisitRecorded()) {
        this.actions.beginVisit();
      } else if (!reset && this.actions.isVisitRecorded()) {
        // What was changed so far stays
        this.actions.beginVisit();
      }
    }
  }

  /**
   * Returns <code>true</code> if the doors that are closed stop the visitor.
   */
  public boolean isDoorsBlock() {
    return this.doorsBlock;
  }

  public void setDoorsBlock(boolean doorsBlock) {
    this.doorsBlock = doorsBlock;
    save(DOORS_BLOCK_PREFERENCE, doorsBlock);
  }

  /**
   * Keeps an option of the visits for the next time the program runs.
   */
  protected void save(String preference, boolean value) {
    try {
      java.util.prefs.Preferences.userNodeForPackage(VisitInteraction.class).putBoolean(preference, value);
    } catch (RuntimeException ex) {
      // Kept until the program ends
    }
  }

  /**
   * Returns what the visitors of the home may change, created at the first visit.
   */
  private HomeVisitActions getActions() {
    if (this.actions == null) {
      AssistantCommandExecutor executor = new AssistantCommandExecutor(this.home, this.preferences, this.controller);
      executor.setModelSizeProvider(new AssistantModelSizeProvider());
      executor.setModelInspector(new AssistantModelInspector());
      this.actions = executor.getVisitActions();
    }
    return this.actions;
  }

  /**
   * Returns what the key would change now, or <code>null</code>.
   */
  public HomeVisitActions.Target getTarget() {
    return this.target;
  }

  // ---- Keys ----

  private void installKeys() {
    if (this.view3D instanceof HomeComponent3D) {
      // The 3D view reads its keys itself, before the keys bound to actions
      ((HomeComponent3D)this.view3D).setVisitKeyHandler(new HomeComponent3D.VisitKeyHandler() {
          public boolean visitKeyPressed(boolean backwards) {
            return keyPressed(backwards);
          }

          public void visitKeyReleased() {
            keyReleased();
          }
        });
    }
    javax.swing.InputMap inputMap = this.view3D.getInputMap(JComponent.WHEN_FOCUSED);
    javax.swing.ActionMap actionMap = this.view3D.getActionMap();
    // E moved the camera: it still does when the visitor looks at nothing to change
    final Object [] moves = {inputMap.get(KeyStroke.getKeyStroke("E")), inputMap.get(KeyStroke.getKeyStroke("shift E"))};
    for (int i = 0; i < 2; i++) {
      final boolean backwards = i == 1;
      final Object move = moves [i];
      String name = backwards ? "VISIT_USE_BACK" : "VISIT_USE";
      inputMap.put(KeyStroke.getKeyStroke(backwards ? "shift E" : "E"), name);
      inputMap.put(KeyStroke.getKeyStroke(backwards ? "shift ENTER" : "ENTER"), name);
      actionMap.put(name, new AbstractAction() {
          public void actionPerformed(ActionEvent ev) {
            if (!keyPressed(backwards)) {
              Action moveAction = move != null && "E".equalsIgnoreCase(ev.getActionCommand()) ? view3D.getActionMap().get(move) : null;
              if (moveAction != null) {
                moveAction.actionPerformed(ev);
              }
            }
          }
        });
    }
    for (String key : new String [] {"released E", "shift released E", "released ENTER", "shift released ENTER"}) {
      inputMap.put(KeyStroke.getKeyStroke(key), "VISIT_USE_RELEASED");
    }
    actionMap.put("VISIT_USE_RELEASED", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          keyReleased();
        }
      });
    this.view3D.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent ev) {
          if (SwingUtilities.isLeftMouseButton(ev) && ev.getClickCount() == 2) {
            use(ev.isShiftDown());
          }
        }
      });
  }

  /**
   * Uses what the visitor looks at when the key of the visit is pressed, once for a key kept down.
   * @return <code>false</code> if the visitor looks at nothing to change
   */
  boolean keyPressed(boolean backwards) {
    if (!this.visiting || this.target == null && this.animation == null && !this.keyDown) {
      return false;
    }
    if (!this.keyDown) {
      this.keyDown = true;
      use(backwards);
    }
    if (this.keyReleaseTimer != null) {
      this.keyReleaseTimer.stop();
    }
    return true;
  }

  /**
   * Lets the key be used again a moment after it was released: some systems repeat a key kept down as
   * keys released and pressed again.
   */
  void keyReleased() {
    if (this.keyReleaseTimer == null) {
      this.keyReleaseTimer = new Timer(90, new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            keyDown = false;
          }
        });
      this.keyReleaseTimer.setRepeats(false);
    }
    this.keyReleaseTimer.restart();
  }

  /**
   * Puts what the visitor looks at in its next state, or in the previous one.
   * @return <code>true</code> if something changes
   */
  public boolean use(boolean backwards) {
    if (!this.visiting || this.animation != null) {
      return false;
    }
    final HomeVisitActions visitActions = getActions();
    final HomeVisitActions.Target used = visitActions.findTarget(this.home.getObserverCamera(), HomeVisitActions.getReach(this.home));
    if (used == null) {
      return false;
    }
    final List<Map<String, Object>> steps = visitActions.getSteps(used, backwards, ANIMATION_STEPS);
    if (steps.size() == 1) {
      visitActions.use(used, backwards);
      update();
      return true;
    }
    final boolean begun = visitActions.beginUse(used, backwards);
    final int [] index = {0};
    this.animation = new Timer(ANIMATION_DELAY, new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          runStep(visitActions, steps, index, begun);
        }
      });
    this.animation.start();
    runStep(visitActions, steps, index, begun);
    return true;
  }

  private void runStep(HomeVisitActions visitActions, List<Map<String, Object>> steps, int [] index, boolean begun) {
    try {
      visitActions.run(Collections.singletonList(steps.get(index [0]++)));
    } catch (RuntimeException ex) {
      index [0] = steps.size();
    }
    if (index [0] >= steps.size()) {
      if (this.animation != null) {
        this.animation.stop();
        this.animation = null;
      }
      visitActions.endUse(begun);
      update();
    }
  }

  // ---- Doors that stop the visitor ----

  private void visitorMoved() {
    Camera visitor = this.home.getObserverCamera();
    if (this.movingBack) {
      return;
    }
    float x = visitor.getX();
    float y = visitor.getY();
    if (this.doorsBlock && this.visiting && (x != this.lastX || y != this.lastY)
        && Point.distance(x, y, this.lastX, this.lastY) <= LONGEST_STEP
        && getActions().getClosedDoorBetween(this.lastX, this.lastY, x, y) != null) {
      this.movingBack = true;
      try {
        visitor.setX(this.lastX);
        visitor.setY(this.lastY);
      } finally {
        this.movingBack = false;
      }
      return;
    }
    this.lastX = x;
    this.lastY = y;
  }

  // ---- The cross and its label ----

  /**
   * Returns <code>true</code> if a virtual visit is under way in a 3D view that shows, in a window of this program.
   */
  protected boolean isVisitShown() {
    return this.view3D.isShowing() && this.home.getCamera() == this.home.getObserverCamera()
        // Not above the windows of the other programs
        && KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow() != null;
  }

  /**
   * Shows the cross and the label of what the visitor looks at during a virtual visit in a 3D view that
   * shows, and hides them otherwise.
   */
  void update() {
    boolean visit = isVisitShown();
    if (visit && !this.visiting) {
      Camera visitor = this.home.getObserverCamera();
      this.lastX = visitor.getX();
      this.lastY = visitor.getY();
      if (this.reset && !getActions().isVisitRecorded()) {
        getActions().beginVisit();
      }
    }
    this.visiting = visit;
    if (this.actions != null && this.actions.isVisitRecorded() && this.animation == null
        && this.home.getCamera() != this.home.getObserverCamera()) {
      // The visit ended: an other window in front of this one doesn't end it
      this.actions.resetVisit();
    }
    if (!visit) {
      this.target = null;
      if (this.crossWindow != null && this.crossWindow.isVisible()) {
        this.crossWindow.setVisible(false);
      }
      if (this.labelWindow != null && this.labelWindow.isVisible()) {
        this.labelWindow.setVisible(false);
      }
      // A 3D view out of any window for a while is the one of a home that was closed
      this.ticksOutOfWindow = SwingUtilities.getWindowAncestor(this.view3D) == null ? this.ticksOutOfWindow + 1 : 0;
      if (this.ticksOutOfWindow > 60) {
        dispose();
      }
      return;
    }
    this.ticksOutOfWindow = 0;
    if (this.animation == null) {
      this.target = getActions().findTarget(this.home.getObserverCamera(), HomeVisitActions.getReach(this.home));
    }
    if (!this.view3D.isShowing()) {
      return;
    }
    Window owner = SwingUtilities.getWindowAncestor(this.view3D);
    Point location = this.view3D.getLocationOnScreen();
    int centerX = location.x + this.view3D.getWidth() / 2;
    int centerY = location.y + this.view3D.getHeight() / 2;
    if (this.crossWindow != null && this.crossWindow.getOwner() != owner) {
      // The 3D view changed of window
      this.crossWindow.dispose();
      this.crossWindow = null;
      this.labelWindow.dispose();
      this.labelWindow = null;
    }
    if (this.crossWindow == null) {
      // A small square, which shows on any screen
      this.crossWindow = new JWindow(owner);
      this.crossWindow.setFocusableWindowState(false);
      JPanel cross = new JPanel();
      cross.setBackground(Color.WHITE);
      cross.setBorder(BorderFactory.createLineBorder(new Color(0x202020)));
      this.crossWindow.setContentPane(cross);
      this.labelWindow = new JWindow(owner);
      this.labelWindow.setFocusableWindowState(false);
      this.label = new JLabel();
      this.label.setOpaque(true);
      this.label.setBackground(new Color(0x202020));
      this.label.setForeground(Color.WHITE);
      this.label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
      this.label.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
      this.labelWindow.setContentPane(this.label);
      try {
        this.crossWindow.setOpacity(0.8f);
        this.labelWindow.setOpacity(0.85f);
      } catch (RuntimeException ex) {
        // No translucent windows on this screen
      }
    }
    Rectangle crossBounds = new Rectangle(centerX - 3, centerY - 3, 6, 6);
    if (!crossBounds.equals(this.crossWindow.getBounds())) {
      this.crossWindow.setBounds(crossBounds);
    }
    if (!this.crossWindow.isVisible()) {
      this.crossWindow.setVisible(true);
    }
    if (this.target != null) {
      String text = getLabel(this.target);
      if (!text.equals(this.label.getText())) {
        this.label.setText(text);
      }
      java.awt.Dimension size = this.label.getPreferredSize();
      Rectangle labelBounds = new Rectangle(centerX - size.width / 2, centerY + 18, size.width, size.height);
      if (!labelBounds.equals(this.labelWindow.getBounds())) {
        this.labelWindow.setBounds(labelBounds);
      }
      if (!this.labelWindow.isVisible()) {
        this.labelWindow.setVisible(true);
      }
    } else if (this.labelWindow.isVisible()) {
      this.labelWindow.setVisible(false);
    }
  }

  /**
   * Returns the text shown under the cross for a target, as <code>E: open Front door</code>.
   */
  static String getLabel(HomeVisitActions.Target target) {
    return "E: " + target.getLabel(false);
  }

  /**
   * Removes the cross and its label, and stops following the 3D view.
   */
  public void dispose() {
    if (this.timer != null) {
      this.timer.stop();
      this.timer = null;
    }
    if (this.animation != null) {
      this.animation.stop();
      this.animation = null;
    }
    if (this.crossWindow != null) {
      this.crossWindow.dispose();
      this.crossWindow = null;
    }
    if (this.labelWindow != null) {
      this.labelWindow.dispose();
      this.labelWindow = null;
    }
  }
}

/*
 * HomePane.java 15 mai 2006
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

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.EventQueue;
import java.awt.FocusTraversalPolicy;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.Window;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.FlavorEvent;
import java.awt.datatransfer.FlavorListener;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DragSource;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.AdjustmentEvent;
import java.awt.event.AdjustmentListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.im.InputContext;
import java.awt.print.PageFormat;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.security.AccessControlException;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import javax.media.j3d.Node;
import javax.media.j3d.VirtualUniverse;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.DefaultButtonModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListSelectionModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSeparator;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.LayoutFocusTraversalPolicy;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.MenuElement;
import javax.swing.RootPaneContainer;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import javax.swing.TransferHandler;
import javax.swing.UIManager;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import javax.swing.event.MouseInputAdapter;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.event.SwingPropertyChangeSupport;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.text.JTextComponent;

import com.eteks.sweethome3d.j3d.Ground3D;
import com.eteks.sweethome3d.j3d.OBJWriter;
import com.eteks.sweethome3d.j3d.Object3DBranchFactory;
import com.eteks.sweethome3d.j3d.ModelLODGenerator;
import com.eteks.sweethome3d.j3d.ModelManager;
import com.eteks.sweethome3d.model.BackgroundImage;
import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.CatalogTexture;
import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Compass;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.DimensionLine;
import com.eteks.sweethome3d.model.Elevatable;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDescriptor;
import com.eteks.sweethome3d.model.HomeEnvironment;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.InterruptedRecorderException;
import com.eteks.sweethome3d.model.Label;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Library;
import com.eteks.sweethome3d.model.ModelLOD;
import com.eteks.sweethome3d.model.ObjectProperty;
import com.eteks.sweethome3d.model.Polyline;
import com.eteks.sweethome3d.model.RecorderException;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.TexturesCategory;
import com.eteks.sweethome3d.model.SelectionEvent;
import com.eteks.sweethome3d.model.SelectionListener;
import com.eteks.sweethome3d.model.TextStyle;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.plugin.HomePluginController;
import com.eteks.sweethome3d.plugin.Plugin;
import com.eteks.sweethome3d.plugin.PluginAction;
import com.eteks.sweethome3d.plugin.PluginManager;
import com.eteks.sweethome3d.j3d.PhotoRenderer;
import com.eteks.sweethome3d.tools.OperatingSystem;
import com.eteks.sweethome3d.tools.URLContent;
import com.eteks.sweethome3d.viewcontroller.ContentManager;
import com.eteks.sweethome3d.viewcontroller.ExportableView;
import com.eteks.sweethome3d.viewcontroller.FurnitureController;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.BlenderSceneScript;
import com.eteks.sweethome3d.viewcontroller.HomeMCPHandler;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeScreenshots;
import com.eteks.sweethome3d.viewcontroller.HomeController3D;
import com.eteks.sweethome3d.viewcontroller.HomeView;
import com.eteks.sweethome3d.viewcontroller.Object3DFactory;
import com.eteks.sweethome3d.viewcontroller.PlanController;
import com.eteks.sweethome3d.viewcontroller.PlanController.Mode;
import com.eteks.sweethome3d.viewcontroller.PlanView;
import com.eteks.sweethome3d.viewcontroller.View;
import com.eteks.sweethome3d.viewcontroller.View3D;

/**
 * The MVC view that edits a home.
 * @author Emmanuel Puybaret
 */
public class HomePane extends JRootPane implements HomeView {
  private enum MenuActionType {FILE_MENU, EDIT_MENU, FURNITURE_MENU, PLAN_MENU, VIEW_3D_MENU, HELP_MENU,
      OPEN_RECENT_HOME_MENU, ALIGN_OR_DISTRIBUTE_MENU, SORT_HOME_FURNITURE_MENU, DISPLAY_HOME_FURNITURE_PROPERTY_MENU,
      MODIFY_TEXT_STYLE, LEVELS_MENU, GO_TO_POINT_OF_VIEW, SELECT_OBJECT_MENU, TOGGLE_SELECTION_MENU}

  private static final String MAIN_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY     = "com.eteks.sweethome3d.SweetHome3D.MainPaneDividerLocation";
  private static final String CATALOG_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY  = "com.eteks.sweethome3d.SweetHome3D.CatalogPaneDividerLocation";
  private static final String PLAN_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY     = "com.eteks.sweethome3d.SweetHome3D.PlanPaneDividerLocation";
  private static final String PLAN_VIEWPORT_X_VISUAL_PROPERTY                = "com.eteks.sweethome3d.SweetHome3D.PlanViewportX";
  private static final String PLAN_VIEWPORT_Y_VISUAL_PROPERTY                = "com.eteks.sweethome3d.SweetHome3D.PlanViewportY";
  private static final String FURNITURE_VIEWPORT_Y_VISUAL_PROPERTY           = "com.eteks.sweethome3d.SweetHome3D.FurnitureViewportY";
  private static final String DETACHED_VIEW_VISUAL_PROPERTY                  = ".detachedView";
  private static final String DETACHED_VIEW_DIVIDER_LOCATION_VISUAL_PROPERTY = ".detachedViewDividerLocation";
  /** Added to the name of the property of a divider: the size its split pane had when its place was recorded. */
  private static final String PANE_SIZE_VISUAL_PROPERTY_SUFFIX               = "PaneSize";
  private static final String COLUMN_WIDTHS_VISUAL_PROPERTY                  = "com.eteks.sweethome3d.SweetHome3D.ColumnWidths";
  /** How long the recorded places of dividers are put back while a window opens, in milliseconds. */
  private static final int    LAYOUT_RESTORE_DELAY                           = 1500;
  private static final String DETACHED_VIEW_X_VISUAL_PROPERTY                = ".detachedViewX";
  private static final String DETACHED_VIEW_Y_VISUAL_PROPERTY                = ".detachedViewY";
  private static final String DETACHED_VIEW_WIDTH_VISUAL_PROPERTY            = ".detachedViewWidth";
  private static final String DETACHED_VIEW_HEIGHT_VISUAL_PROPERTY           = ".detachedViewHeight";

  private static final int    DEFAULT_SMALL_ICON_HEIGHT = Math.round(16 * SwingTools.getResolutionScale());

  private final Home            home;
  private final UserPreferences preferences;
  private final HomeController  controller;
  private JComponent            lastFocusedComponent;
  private PlanController.Mode   previousPlanControllerMode;
  private TransferHandler       catalogTransferHandler;
  private TransferHandler       furnitureTransferHandler;
  private TransferHandler       planTransferHandler;
  private TransferHandler       view3DTransferHandler;
  private JSplitPane            planView3DSplitPane;
  private int                   lastView3DDividerLocation;
  private boolean               transferHandlerEnabled;
  private MouseInputAdapter     furnitureCatalogDragAndDropListener;
  private boolean               clipboardEmpty = true;
  private boolean               exportAllToOBJ = true;
  private ActionMap             menuActionMap;
  private List<Action>          pluginActions;
  private final Set<Content>    generatingModelLODs = Collections.synchronizedSet(new HashSet<Content>());
  // Models for which the automatic generation produced no LOD (too small or not simplifiable)
  private final Set<Content>    modelsWithoutLOD = Collections.synchronizedSet(new HashSet<Content>());

  /**
   * Creates home view associated with its controller.
   */
  public HomePane(Home home, UserPreferences preferences,
                  final HomeController controller) {
    this.home = home;
    this.preferences = preferences;
    this.controller = controller;
    HOME_PANES.put(home, this);
    this.home.addFurnitureListener(new CollectionListener<HomePieceOfFurniture>() {
        public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
          if (ev.getType() == CollectionEvent.Type.ADD) {
            generateModelLODs(Collections.singleton(ev.getItem()), false);
          }
        }
      });
    if (!home.getFurniture().isEmpty()
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.j3d.generateModelLODsAtOpening"))) {
      // Prepare in the background the reduced models of the heavy furniture of an
      // existing home, once its views had time to be displayed
      javax.swing.Timer modelLODsTimer = new javax.swing.Timer(4000, new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            Set<Content> models = new HashSet<Content>();
            collectLODModels(HomePane.this.home.getFurniture(), models);
            generateModelLODs(models, null, false, true);
          }
        });
      modelLODsTimer.setRepeats(false);
      modelLODsTimer.start();
    }

    if (!Boolean.getBoolean("com.eteks.sweethome3d.j3d.useOffScreen3DView")) {
      JPopupMenu.setDefaultLightWeightPopupEnabled(false);
      ToolTipManager.sharedInstance().setLightWeightPopupEnabled(false);
    }

    createActions(home, preferences, controller);
    createMenuActions(preferences, controller);
    createPluginActions(controller instanceof HomePluginController
        ? ((HomePluginController)controller).getPlugins()
        : null);
    initActions(preferences);
    createTransferHandlers(home, controller);
    addLevelVisibilityListener(home);
    addUserPreferencesListener(preferences);
    addPlanControllerListener(controller.getPlanController());
    addFocusListener();
    updateFocusTraversalPolicy();
    addClipboardListener();
    JMenuBar homeMenuBar = createMenuBar(home, preferences, controller);
    setJMenuBar(homeMenuBar);
    addHomeListeners(home, controller);
    Container contentPane = getContentPane();
    contentPane.add(createToolBar(home, preferences), BorderLayout.NORTH);
    contentPane.add(createMainPane(home, preferences, controller));
    if (OperatingSystem.isMacOSXLeopardOrSuperior()) {
      // Under Mac OS X 10.5, add some dummy labels at left and right borders
      // to avoid the tool bar to be attached on these borders
      // (segmented buttons created on this system aren't properly rendered
      // when they are aligned vertically)
      contentPane.add(new JLabel(), BorderLayout.WEST);
      contentPane.add(new JLabel(), BorderLayout.EAST);
    }

    disableMenuItemsDuringDragAndDrop(controller.getPlanController().getView(), homeMenuBar);
    // Change component orientation
    applyComponentOrientation(ComponentOrientation.getOrientation(Locale.getDefault()));
    // Share the home with MCP clients once it's displayed, if the user asked for it
    addAncestorListener(new javax.swing.event.AncestorListener() {
        public void ancestorAdded(javax.swing.event.AncestorEvent ev) {
          removeAncestorListener(this);
          try {
            File applicationFolder = OperatingSystem.getDefaultApplicationFolder();
            // The permissions this home had before a restart asked by a client, given once, or the ones the user keeps
            AppSession.Permissions permissions = AppSession.takeRestoredPermissions(home.getName());
            boolean restored = permissions != null;
            if (permissions == null) {
              permissions = AppSession.getRememberedPermissions(applicationFolder, home.getName());
            }
            if ((HomeMCPServer.isAutoStart(applicationFolder) || AppSession.isAutoStartForced() || restored)
                && mcpServer == null
                // A scratch home doesn't take over the connection of the clients
                && home.getProperty(HomeController.SCRATCH_HOME_PROPERTY) == null) {
              startMCPServer();
            }
            if (permissions != null && home.getProperty(HomeController.SCRATCH_HOME_PROPERTY) == null) {
              HomeMCPHandler handler = getMCPHandler();
              handler.setEditingAllowed(permissions.editing);
              handler.setSavingAllowed(permissions.editing && permissions.saving);
              handler.setWebAccessAllowed(permissions.webAccess);
            }
            showUpdateNotice(AppSession.takeNotice(applicationFolder));
          } catch (IOException ex) {
            // The server can still be started from the menu
          } catch (RuntimeException ex) {
            // Same
          }
        }

        public void ancestorRemoved(javax.swing.event.AncestorEvent ev) {
        }

        public void ancestorMoved(javax.swing.event.AncestorEvent ev) {
        }
      });
  }

  /**
   * Creates the action map of this component.
   */
  private void createActions(Home home,
                             UserPreferences preferences,
                             final HomeController controller) {
    createAction(ActionType.NEW_HOME, preferences, controller, "newHome");
    createAction(ActionType.NEW_HOME_FROM_EXAMPLE, preferences, controller, "newHomeFromExample");
    createAction(ActionType.OPEN, preferences, controller, "open");
    createAction(ActionType.DELETE_RECENT_HOMES, preferences, controller, "deleteRecentHomes");
    createAction(ActionType.CLOSE, preferences, controller, "close");
    createAction(ActionType.SAVE, preferences, controller, "save");
    createAction(ActionType.SAVE_AS, preferences, controller, "saveAs");
    createAction(ActionType.SAVE_AND_COMPRESS, preferences, controller, "saveAndCompress");
    createAction(ActionType.PAGE_SETUP, preferences, controller, "setupPage");
    createAction(ActionType.PRINT_PREVIEW, preferences, controller, "previewPrint");
    createAction(ActionType.PRINT, preferences, controller, "print");
    createAction(ActionType.PRINT_TO_PDF, preferences, controller, "printToPDF");
    createAction(ActionType.PREFERENCES, preferences, controller, "editPreferences");
    createAction(ActionType.EXIT, preferences, controller, "exit");

    createAction(ActionType.UNDO, preferences, controller, "undo");
    createAction(ActionType.REDO, preferences, controller, "redo");
    createClipboardAction(ActionType.CUT, preferences, TransferHandler.getCutAction(), true);
    createClipboardAction(ActionType.COPY, preferences, TransferHandler.getCopyAction(), true);
    createClipboardAction(ActionType.PASTE, preferences, TransferHandler.getPasteAction(), false);
    createAction(ActionType.PASTE_TO_GROUP, preferences, controller, "pasteToGroup");
    createAction(ActionType.PASTE_STYLE, preferences, controller, "pasteStyle");
    createAction(ActionType.DELETE, preferences, controller, "delete");
    createAction(ActionType.SELECT_ALL, preferences, controller, "selectAll");

    createAction(ActionType.ADD_HOME_FURNITURE, preferences, controller, "addHomeFurniture");
    createAction(ActionType.ADD_FURNITURE_TO_GROUP, preferences, controller, "addFurnitureToGroup");
    final FurnitureController furnitureController = controller.getFurnitureController();
    createAction(ActionType.DELETE_HOME_FURNITURE, preferences, furnitureController, "deleteSelection");
    createAction(ActionType.MODIFY_FURNITURE, preferences, controller, "modifySelectedFurniture");
    createAction(ActionType.GROUP_FURNITURE, preferences, furnitureController, "groupSelectedFurniture");
    createAction(ActionType.UNGROUP_FURNITURE, preferences, furnitureController, "ungroupSelectedFurniture");
    createAction(ActionType.ALIGN_FURNITURE_ON_TOP, preferences, furnitureController, "alignSelectedFurnitureOnTop");
    createAction(ActionType.ALIGN_FURNITURE_ON_BOTTOM, preferences, furnitureController, "alignSelectedFurnitureOnBottom");
    createAction(ActionType.ALIGN_FURNITURE_ON_LEFT, preferences, furnitureController, "alignSelectedFurnitureOnLeft");
    createAction(ActionType.ALIGN_FURNITURE_ON_RIGHT, preferences, furnitureController, "alignSelectedFurnitureOnRight");
    createAction(ActionType.ALIGN_FURNITURE_ON_FRONT_SIDE, preferences, furnitureController, "alignSelectedFurnitureOnFrontSide");
    createAction(ActionType.ALIGN_FURNITURE_ON_BACK_SIDE, preferences, furnitureController, "alignSelectedFurnitureOnBackSide");
    createAction(ActionType.ALIGN_FURNITURE_ON_LEFT_SIDE, preferences, furnitureController, "alignSelectedFurnitureOnLeftSide");
    createAction(ActionType.ALIGN_FURNITURE_ON_RIGHT_SIDE, preferences, furnitureController, "alignSelectedFurnitureOnRightSide");
    createAction(ActionType.ALIGN_FURNITURE_SIDE_BY_SIDE, preferences, furnitureController, "alignSelectedFurnitureSideBySide");
    createAction(ActionType.DISTRIBUTE_FURNITURE_HORIZONTALLY, preferences, furnitureController, "distributeSelectedFurnitureHorizontally");
    createAction(ActionType.DISTRIBUTE_FURNITURE_VERTICALLY, preferences, furnitureController, "distributeSelectedFurnitureVertically");
    createAction(ActionType.RESET_FURNITURE_ELEVATION, preferences, furnitureController, "resetFurnitureElevation");
    final HomeController3D homeController3D = controller.getHomeController3D();
    if (homeController3D.getView() != null) {
      createAction(ActionType.IMPORT_FURNITURE, preferences, controller, "importFurniture");
    }
    createAction(ActionType.IMPORT_FURNITURE_LIBRARY, preferences, controller, "importFurnitureLibrary");
    createAction(ActionType.IMPORT_TEXTURE, preferences, controller, "importTexture");
    createAction(ActionType.IMPORT_TEXTURES_LIBRARY, preferences, controller, "importTexturesLibrary");
    createAction(ActionType.SORT_HOME_FURNITURE_BY_CATALOG_ID, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.CATALOG_ID.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_NAME, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.NAME.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_DESCRIPTION, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.DESCRIPTION.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_CREATOR, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.CREATOR.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_LICENSE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.LICENSE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_WIDTH, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.WIDTH.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_DEPTH, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.DEPTH.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_HEIGHT, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.HEIGHT.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_X, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.X.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_Y, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.Y.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_ELEVATION, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.ELEVATION.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_ANGLE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.ANGLE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_LEVEL, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.LEVEL.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_MODEL_SIZE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.MODEL_SIZE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_COLOR, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.COLOR.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_TEXTURE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.TEXTURE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_MOVABILITY, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.MOVABLE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_TYPE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.DOOR_OR_WINDOW.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_VISIBILITY, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.VISIBLE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_PRICE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.PRICE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX_PERCENTAGE, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX_PERCENTAGE.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_PRICE_VALUE_ADDED_TAX_INCLUDED, preferences,
        furnitureController, "toggleFurnitureSort", HomePieceOfFurniture.SortableProperty.PRICE_VALUE_ADDED_TAX_INCLUDED.name());
    createAction(ActionType.SORT_HOME_FURNITURE_BY_DESCENDING_ORDER, preferences,
        furnitureController, "toggleFurnitureSortOrder");
    createAction(ActionType.DISPLAY_HOME_FURNITURE_CATALOG_ID, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.CATALOG_ID.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_NAME, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.NAME.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_DESCRIPTION, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.DESCRIPTION.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_CREATOR, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.CREATOR.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_LICENSE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.LICENSE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_WIDTH, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.WIDTH.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_DEPTH, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.DEPTH.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_HEIGHT, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.HEIGHT.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_X, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.X.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_Y, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.Y.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_ELEVATION, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.ELEVATION.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_ANGLE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.ANGLE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_LEVEL, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.LEVEL.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_MODEL_SIZE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.MODEL_SIZE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_VERTICES, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.VERTICES.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_COLOR, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.COLOR.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_TEXTURE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.TEXTURE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_MOVABLE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.MOVABLE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_DOOR_OR_WINDOW, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.DOOR_OR_WINDOW.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_VISIBLE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.VISIBLE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_PRICE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.PRICE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX_PERCENTAGE, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX_PERCENTAGE.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX.name());
    createAction(ActionType.DISPLAY_HOME_FURNITURE_PRICE_VALUE_ADDED_TAX_INCLUDED, preferences,
        furnitureController, "toggleFurnitureVisibleProperty", HomePieceOfFurniture.SortableProperty.PRICE_VALUE_ADDED_TAX_INCLUDED.name());
    createAction(ActionType.EXPORT_TO_CSV, preferences, controller, "exportToCSV");

    PlanController planController = controller.getPlanController();
    if (planController.getView() != null) {
      createAction(ActionType.SELECT_ALL_AT_ALL_LEVELS, preferences, planController, "selectAllAtAllLevels");
      ButtonGroup modeGroup = new ButtonGroup();
      createToggleAction(ActionType.SELECT, planController.getMode() == PlanController.Mode.SELECTION, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.SELECTION);
      createToggleAction(ActionType.PAN, planController.getMode() == PlanController.Mode.PANNING, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.PANNING);
      createToggleAction(ActionType.CREATE_WALLS, planController.getMode() == PlanController.Mode.WALL_CREATION, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.WALL_CREATION);
      createToggleAction(ActionType.CREATE_ROOMS, planController.getMode() == PlanController.Mode.ROOM_CREATION, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.ROOM_CREATION);
      createToggleAction(ActionType.CREATE_POLYLINES, planController.getMode() == PlanController.Mode.POLYLINE_CREATION, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.POLYLINE_CREATION);
      createToggleAction(ActionType.CREATE_DIMENSION_LINES, planController.getMode() == PlanController.Mode.DIMENSION_LINE_CREATION, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.DIMENSION_LINE_CREATION);
      createToggleAction(ActionType.CREATE_LABELS, planController.getMode() == PlanController.Mode.LABEL_CREATION, modeGroup,
          preferences, controller, "setMode", PlanController.Mode.LABEL_CREATION);
      createAction(ActionType.DELETE_SELECTION, preferences, planController, "deleteSelection");
      createAction(ActionType.LOCK_BASE_PLAN, preferences, planController, "lockBasePlan");
      createAction(ActionType.UNLOCK_BASE_PLAN, preferences, planController, "unlockBasePlan");
      createAction(ActionType.ENABLE_MAGNETISM, preferences, controller, "enableMagnetism");
      createAction(ActionType.DISABLE_MAGNETISM, preferences, controller, "disableMagnetism");
      createAction(ActionType.FLIP_HORIZONTALLY, preferences, planController, "flipHorizontally");
      createAction(ActionType.FLIP_VERTICALLY, preferences, planController, "flipVertically");
      createAction(ActionType.MODIFY_COMPASS, preferences, planController, "modifyCompass");
      createAction(ActionType.MODIFY_WALL, preferences, planController, "modifySelectedWalls");
      createAction(ActionType.JOIN_WALLS, preferences, planController, "joinSelectedWalls");
      createAction(ActionType.REVERSE_WALL_DIRECTION, preferences, planController, "reverseSelectedWallsDirection");
      createAction(ActionType.SPLIT_WALL, preferences, planController, "splitSelectedWall");
      createAction(ActionType.MODIFY_ROOM, preferences, planController, "modifySelectedRooms");
      // ADD_ROOM_POINT, DELETE_ROOM_POINT and RECOMPUTE_ROOM_POINTS actions are actually defined later in updateRoomActions
      createAction(ActionType.ADD_ROOM_POINT, preferences);
      createAction(ActionType.DELETE_ROOM_POINT, preferences);
      createAction(ActionType.RECOMPUTE_ROOM_POINTS, preferences);
      createAction(ActionType.MODIFY_POLYLINE, preferences, planController, "modifySelectedPolylines");
      createAction(ActionType.MODIFY_DIMENSION_LINE, preferences, planController, "modifySelectedDimensionLines");
      createAction(ActionType.MODIFY_LABEL, preferences, planController, "modifySelectedLabels");
      createAction(ActionType.INCREASE_TEXT_SIZE, preferences, planController, "increaseTextSize");
      createAction(ActionType.DECREASE_TEXT_SIZE, preferences, planController, "decreaseTextSize");
      // Use special toggle models for bold and italic check box menu items and tool bar buttons
      // that are selected texts in home selected items are all bold or italic
      Action toggleBoldAction = createAction(ActionType.TOGGLE_BOLD_STYLE, preferences, planController, "toggleBoldStyle");
      toggleBoldAction.putValue(ResourceAction.TOGGLE_BUTTON_MODEL, createBoldStyleToggleModel(home, preferences));
      Action toggleItalicAction = createAction(ActionType.TOGGLE_ITALIC_STYLE, preferences, planController, "toggleItalicStyle");
      toggleItalicAction.putValue(ResourceAction.TOGGLE_BUTTON_MODEL, createItalicStyleToggleModel(home, preferences));
      createAction(ActionType.IMPORT_BACKGROUND_IMAGE, preferences, controller, "importBackgroundImage");
      createAction(ActionType.MODIFY_BACKGROUND_IMAGE, preferences, controller, "modifyBackgroundImage");
      createAction(ActionType.HIDE_BACKGROUND_IMAGE, preferences, controller, "hideBackgroundImage");
      createAction(ActionType.SHOW_BACKGROUND_IMAGE, preferences, controller, "showBackgroundImage");
      createAction(ActionType.DELETE_BACKGROUND_IMAGE, preferences, controller, "deleteBackgroundImage");
      createAction(ActionType.ADD_LEVEL, preferences, planController, "addLevel");
      createAction(ActionType.ADD_LEVEL_AT_SAME_ELEVATION, preferences, planController, "addLevelAtSameElevation");
      createAction(ActionType.MAKE_LEVEL_VIEWABLE, preferences, planController, "toggleSelectedLevelViewability");
      createAction(ActionType.MAKE_LEVEL_UNVIEWABLE, preferences, planController, "toggleSelectedLevelViewability");
      createAction(ActionType.MAKE_LEVEL_ONLY_VIEWABLE_ONE, preferences, planController, "setSelectedLevelOnlyViewable");
      createAction(ActionType.MAKE_ALL_LEVELS_VIEWABLE, preferences, planController, "setAllLevelsViewable");
      createAction(ActionType.MODIFY_LEVEL, preferences, planController, "modifySelectedLevel");
      createAction(ActionType.DELETE_LEVEL, preferences, planController, "deleteSelectedLevel");
      createAction(ActionType.ZOOM_IN, preferences, controller, "zoomIn");
      createAction(ActionType.ZOOM_OUT, preferences, controller, "zoomOut");
      createAction(ActionType.EXPORT_TO_SVG, preferences, controller, "exportToSVG");
    }

    if (homeController3D.getView() != null) {
      // SELECT_OBJECT and TOGGLE_SELECTION actions are actually defined later in updatePickingActions
      createAction(ActionType.SELECT_OBJECT, preferences);
      createAction(ActionType.TOGGLE_SELECTION, preferences);

      ButtonGroup viewGroup = new ButtonGroup();
      createToggleAction(ActionType.VIEW_FROM_TOP, home.getCamera() == home.getTopCamera(), viewGroup,
          preferences, homeController3D, "viewFromTop");
      createToggleAction(ActionType.VIEW_FROM_OBSERVER, home.getCamera() == home.getObserverCamera(), viewGroup,
          preferences, homeController3D, "viewFromObserver");
      createAction(ActionType.MODIFY_OBSERVER, preferences, planController, "modifyObserverCamera");
      createAction(ActionType.STORE_POINT_OF_VIEW, preferences, controller, "storeCamera");
      createAction(ActionType.DELETE_POINTS_OF_VIEW, preferences, controller, "deleteCameras");
      createAction(ActionType.DETACH_3D_VIEW, preferences, controller, "detachView", controller.getHomeController3D().getView());
      createAction(ActionType.ATTACH_3D_VIEW, preferences, controller, "attachView", controller.getHomeController3D().getView());

      ButtonGroup displayLevelGroup = new ButtonGroup();
      boolean allLevelsVisible = home.getEnvironment().isAllLevelsVisible();
      createToggleAction(ActionType.DISPLAY_ALL_LEVELS, allLevelsVisible, displayLevelGroup, preferences,
          homeController3D, "displayAllLevels");
      createToggleAction(ActionType.DISPLAY_SELECTED_LEVEL, !allLevelsVisible, displayLevelGroup, preferences,
          homeController3D, "displaySelectedLevel");
      createAction(ActionType.MODIFY_3D_ATTRIBUTES, preferences, homeController3D, "modifyAttributes");
      createAction(ActionType.CREATE_PHOTO, preferences, controller, "createPhoto");
      createAction(ActionType.CREATE_PHOTOS_AT_POINTS_OF_VIEW, preferences, controller, "createPhotos");
      createAction(ActionType.CREATE_VIDEO, preferences, controller, "createVideo");
      createAction(ActionType.EXPORT_TO_OBJ, preferences, controller, "exportToOBJ");
      createAction(ActionType.GENERATE_MODEL_LODS, preferences, this, "generateModelLODs");
    }

    createAction(ActionType.HELP, preferences, controller, "help");
    createAction(ActionType.ABOUT, preferences, controller, "about");

    createAdditionalActions(home, controller);
  }

  /**
   * Adds to the action map of this component actions created from additional properties.
   */
  private void createAdditionalActions(Home home, final HomeController controller) {
    ActionMap actionMap = getActionMap();
    final FurnitureController furnitureController = controller.getFurnitureController();
    for (final ObjectProperty property : home.getFurnitureAdditionalProperties()) {
      AbstractAction menuItemAction = new AbstractAction(property.getDisplayedName()) {
          public void actionPerformed(ActionEvent ev) {
            furnitureController.toggleFurnitureSort(property.getName());
          }
        };
      menuItemAction.putValue(ResourceAction.RESOURCE_PREFIX, SORT_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX);
      actionMap.put(SORT_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX + property.getName(), menuItemAction);

      menuItemAction = new AbstractAction(property.getDisplayedName()) {
          public void actionPerformed(ActionEvent ev) {
            furnitureController.toggleFurnitureVisibleProperty(property.getName());
          }
        };
      menuItemAction.putValue(ResourceAction.RESOURCE_PREFIX, DISPLAY_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX);
      actionMap.put(DISPLAY_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX + property.getName(), menuItemAction);
    }
  }

  /**
   * Returns a new <code>ControllerAction</code> object that calls on <code>controller</code> a given
   * <code>method</code> with its <code>parameters</code>. This action is added to the action map of this component.
   */
  private Action createAction(ActionType actionType,
                              UserPreferences preferences,
                              Object controller,
                              String method,
                              Object ... parameters) {
    try {
      ControllerAction action = new ControllerAction(
          preferences, HomePane.class, actionType.name(), controller, method, parameters);
      getActionMap().put(actionType, action);
      return action;
    } catch (NoSuchMethodException ex) {
      throw new RuntimeException(ex);
    }
  }

  /**
   * Returns a new <code>ResourceAction</code> object that does nothing.
   * This action is added to the action map of this component.
   */
  private Action createAction(ActionType actionType,
                              UserPreferences preferences) {
    ResourceAction action = new ResourceAction(preferences, HomePane.class, actionType.name()) {
        @Override
        public void actionPerformed(ActionEvent ev) {
        }
      };
    getActionMap().put(actionType, action);
    return action;
  }

  /**
   * Returns a new <code>ControllerAction</code> object associated with a <code>ToggleButtonModel</code> instance
   * set as selected or not.
   */
  private Action createToggleAction(ActionType actionType,
                                    boolean selected,
                                    ButtonGroup group,
                                    UserPreferences preferences,
                                    Object controller,
                                    String method,
                                    Object ... parameters) {
    Action action = createAction(actionType, preferences, controller, method, parameters);
    JToggleButton.ToggleButtonModel toggleButtonModel = new JToggleButton.ToggleButtonModel();
    if (group != null) {
      toggleButtonModel.setGroup(group);
    }
    toggleButtonModel.setSelected(selected);
    action.putValue(ResourceAction.TOGGLE_BUTTON_MODEL, toggleButtonModel);
    return action;
  }

  /**
   * Creates a <code>ReourceAction</code> object that calls
   * <code>actionPerfomed</code> method on a given
   * existing <code>clipboardAction</code> with a source equal to focused component.
   */
  private void createClipboardAction(ActionType actionType,
                                     UserPreferences preferences,
                                     final Action clipboardAction,
                                     final boolean copyAction) {
    getActionMap().put(actionType,
        new ResourceAction (preferences, HomePane.class, actionType.name()) {
          public void actionPerformed(ActionEvent ev) {
            if (copyAction) {
              clipboardEmpty = false;
            }
            ev = new ActionEvent(lastFocusedComponent, ActionEvent.ACTION_PERFORMED, null);
            clipboardAction.actionPerformed(ev);
          }
        });
  }

  /**
   * Create the actions map used to create menus of this component.
   */
  private void createMenuActions(UserPreferences preferences,
                                 HomeController controller) {
    this.menuActionMap = new ActionMap();
    createMenuAction(preferences, MenuActionType.FILE_MENU, "File");
    createMenuAction(preferences, MenuActionType.EDIT_MENU, "Edit");
    createMenuAction(preferences, MenuActionType.FURNITURE_MENU, "Furniture");
    createMenuAction(preferences, MenuActionType.PLAN_MENU, "Plan");
    createMenuAction(preferences, MenuActionType.VIEW_3D_MENU, "3D view");
    createMenuAction(preferences, MenuActionType.HELP_MENU, "Help");
    createMenuAction(preferences, MenuActionType.OPEN_RECENT_HOME_MENU, null);
    createMenuAction(preferences, MenuActionType.SORT_HOME_FURNITURE_MENU, null);
    createMenuAction(preferences, MenuActionType.ALIGN_OR_DISTRIBUTE_MENU, null);
    createMenuAction(preferences, MenuActionType.DISPLAY_HOME_FURNITURE_PROPERTY_MENU, null);
    createMenuAction(preferences, MenuActionType.MODIFY_TEXT_STYLE, null);
    createMenuAction(preferences, MenuActionType.LEVELS_MENU, null);
    createMenuAction(preferences, MenuActionType.GO_TO_POINT_OF_VIEW, null);
    createMenuAction(preferences, MenuActionType.SELECT_OBJECT_MENU, null);
    createMenuAction(preferences, MenuActionType.TOGGLE_SELECTION_MENU, null);
  }

  /**
   * Creates a <code>ResourceAction</code> object stored in menu action map.
   */
  private void createMenuAction(UserPreferences preferences,
                                MenuActionType action,
                                String unlocalizedName) {
    ResourceAction menuAction = new ResourceAction(preferences, HomePane.class, action.name(), true);
    menuAction.putValue(ResourceAction.UNLOCALIZED_NAME, unlocalizedName);
    this.menuActionMap.put(action, menuAction);
  }

  /**
   * Creates the Swing actions matching each actions available in <code>plugins</code>.
   */
  private void createPluginActions(List<Plugin> plugins) {
    this.pluginActions = new ArrayList<Action>();
    if (plugins != null) {
      for (Plugin plugin : plugins) {
        for (final PluginAction pluginAction : plugin.getActions()) {
          // Create a Swing action adapter to plug-in action
          this.pluginActions.add(new ActionAdapter(pluginAction));
        }
      }
    }
  }

  /**
   * Creates components transfer handlers.
   */
  private void createTransferHandlers(Home home,
                                      HomeController controller) {
    this.catalogTransferHandler =
        new FurnitureCatalogTransferHandler(controller.getContentManager(),
            controller.getFurnitureCatalogController(), controller.getFurnitureController());
    this.furnitureTransferHandler =
        new FurnitureTransferHandler(home, controller.getContentManager(), controller);
    this.planTransferHandler =
        new PlanTransferHandler(home, controller.getContentManager(), controller);
    this.view3DTransferHandler = new Component3DTransferHandler(home, controller);
  }

  /**
   * Adds property change listeners to <code>home</code> to update
   * View from top and View from observer toggle models according to used camera
   * as well as display and sort furniture menu items.
   */
  private void addHomeListeners(final Home home, final HomeController controller) {
    home.addPropertyChangeListener(Home.Property.CAMERA,
        new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            setToggleButtonModelSelected(ActionType.VIEW_FROM_TOP, home.getCamera() == home.getTopCamera());
            setToggleButtonModelSelected(ActionType.VIEW_FROM_OBSERVER, home.getCamera() == home.getObserverCamera());
          }
        });

    // Retrieve menu bar now because it moves to parent's view under macOS
    final JMenuBar menuBar = getJMenuBar();
    home.addPropertyChangeListener(Home.Property.FURNITURE_ADDITIONAL_PROPERTIES,
        new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            createAdditionalActions(home, controller);
            // Update menus
            updateFurnitureSortMenu(findMenu(menuBar, MenuActionType.SORT_HOME_FURNITURE_MENU), home);
            updateDisplayPropertyMenu(findMenu(menuBar, MenuActionType.DISPLAY_HOME_FURNITURE_PROPERTY_MENU), home);
            JComponent furnitureView = (JComponent)controller.getFurnitureController().getView();
            if (furnitureView != null) {
              JPopupMenu furniturePopupMenu = furnitureView.getComponentPopupMenu();
              if (furniturePopupMenu != null) {
                updateFurnitureSortMenu(findMenu(furniturePopupMenu, MenuActionType.SORT_HOME_FURNITURE_MENU), home);
                updateDisplayPropertyMenu(findMenu(furniturePopupMenu, MenuActionType.DISPLAY_HOME_FURNITURE_PROPERTY_MENU), home);
              }
            }
          }

          private JMenu findMenu(MenuElement menu, MenuActionType actionType) {
            if (menu instanceof JMenu
                && ((JMenu)menu).getAction() != null
                && actionType.name().equals(((JMenu)menu).getAction().getValue(ResourceAction.RESOURCE_PREFIX))) {
              return (JMenu)menu;
            } else {
              for (MenuElement element : menu.getSubElements()) {
                JMenu menuComponent = findMenu(element, actionType);
                if (menuComponent != null) {
                  return menuComponent;
                }
              }
              return null;
            }
          }
        });
  }

  /**
   * Changes the selection of the toggle model matching the given action.
   */
  private void setToggleButtonModelSelected(ActionType actionType, boolean selected) {
    Action action = getActionMap().get(actionType);
    // The actions of the 3D view don't exist when it isn't available
    if (action != null && action.getValue(ResourceAction.TOGGLE_BUTTON_MODEL) != null) {
      ((JToggleButton.ToggleButtonModel)action.getValue(ResourceAction.TOGGLE_BUTTON_MODEL)).setSelected(selected);
    }
  }

  /**
   * Adds listener to <code>home</code> to update
   * Display all levels and Display selected level toggle models
   * according their visibility.
   */
  private void addLevelVisibilityListener(final Home home) {
    home.getEnvironment().addPropertyChangeListener(HomeEnvironment.Property.ALL_LEVELS_VISIBLE,
        new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            boolean allLevelsVisible = home.getEnvironment().isAllLevelsVisible();
            setToggleButtonModelSelected(ActionType.DISPLAY_ALL_LEVELS, allLevelsVisible);
            setToggleButtonModelSelected(ActionType.DISPLAY_SELECTED_LEVEL, !allLevelsVisible);
          }
        });
  }

  /**
   * Adds a property change listener to <code>preferences</code> to update
   * actions when some preferences change.
   */
  private void addUserPreferencesListener(UserPreferences preferences) {
    UserPreferencesChangeListener listener = new UserPreferencesChangeListener(this);
    preferences.addPropertyChangeListener(UserPreferences.Property.LANGUAGE, listener);
    preferences.addPropertyChangeListener(UserPreferences.Property.CURRENCY, listener);
    preferences.addPropertyChangeListener(UserPreferences.Property.VALUE_ADDED_TAX_ENABLED, listener);
    preferences.addPropertyChangeListener(UserPreferences.Property.EDITING_IN_3D_VIEW_ENABLED, listener);
  }

  /**
   * Preferences property listener bound to this component with a weak reference to avoid
   * strong link between preferences and this component.
   */
  private static class UserPreferencesChangeListener implements PropertyChangeListener {
    private WeakReference<HomePane> homePane;

    public UserPreferencesChangeListener(HomePane homePane) {
      this.homePane = new WeakReference<HomePane>(homePane);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from preferences
      HomePane homePane = this.homePane.get();
      UserPreferences preferences = (UserPreferences)ev.getSource();
      UserPreferences.Property property = UserPreferences.Property.valueOf(ev.getPropertyName());
      if (homePane == null) {
        preferences.removePropertyChangeListener(property, this);
      } else {
        ActionMap actionMap = homePane.getActionMap();
        switch (property) {
          case LANGUAGE :
            SwingTools.updateSwingResourceLanguage((UserPreferences)ev.getSource());
            if (!OperatingSystem.isMacOSX()) {
              if (((String)ev.getOldValue()).startsWith("th") || ((String)ev.getNewValue()).startsWith("th")) {
                // Update menu bar font to ensure it uses a correct font
                Font menuFont = UIManager.getFont("Menu.font");
                JMenuBar menuBar = homePane.getJMenuBar();
                if (menuBar == null) {
                  // Find menu bar among parents (probably HomeFramePane)
                  Container parent = homePane;
                  while ((parent = parent.getParent()) != null
                      && (!(parent instanceof JRootPane)
                          || (menuBar = ((JRootPane)parent).getJMenuBar()) == null)) {
                  }
                }
                if (menuBar != null) {
                  for (int i = 0; i < menuBar.getMenuCount(); i++) {
                    menuBar.getMenu(i).setFont(menuFont);
                  }
                }
              }
            }
            break;
          case CURRENCY :
            actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_PRICE).putValue(ResourceAction.VISIBLE, ev.getNewValue() != null);
            actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_PRICE).putValue(ResourceAction.VISIBLE, ev.getNewValue() != null);
            break;
          case VALUE_ADDED_TAX_ENABLED :
            actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX_PERCENTAGE).putValue(ResourceAction.VISIBLE, Boolean.TRUE.equals(ev.getNewValue()));
            actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX).putValue(ResourceAction.VISIBLE, Boolean.TRUE.equals(ev.getNewValue()));
            actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_PRICE_VALUE_ADDED_TAX_INCLUDED).putValue(ResourceAction.VISIBLE, Boolean.TRUE.equals(ev.getNewValue()));
            actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX_PERCENTAGE).putValue(ResourceAction.VISIBLE, Boolean.TRUE.equals(ev.getNewValue()));
            actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX).putValue(ResourceAction.VISIBLE, Boolean.TRUE.equals(ev.getNewValue()));
            actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_PRICE_VALUE_ADDED_TAX_INCLUDED).putValue(ResourceAction.VISIBLE, Boolean.TRUE.equals(ev.getNewValue()));
            break;
          case EDITING_IN_3D_VIEW_ENABLED :
            JComponent view3D = (JComponent)homePane.controller.getHomeController3D().getView();
            if (view3D != null) {
              view3D.setTransferHandler(preferences.isEditingIn3DViewEnabled() ? homePane.view3DTransferHandler : null);
            }
            break;
        }
      }
    }
  }

  /**
   * Sets whether some actions should be visible or not.
   */
  private void initActions(UserPreferences preferences) {
    ActionMap actionMap = getActionMap();
    actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_CATALOG_ID).putValue(ResourceAction.VISIBLE, Boolean.FALSE);
    actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_CATALOG_ID).putValue(ResourceAction.VISIBLE, Boolean.FALSE);
    actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_PRICE).putValue(ResourceAction.VISIBLE, preferences.getCurrency() != null);
    actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_PRICE).putValue(ResourceAction.VISIBLE, preferences.getCurrency() != null);
    actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX_PERCENTAGE).putValue(ResourceAction.VISIBLE, preferences.isValueAddedTaxEnabled());
    actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX).putValue(ResourceAction.VISIBLE, preferences.isValueAddedTaxEnabled());
    actionMap.get(ActionType.DISPLAY_HOME_FURNITURE_PRICE_VALUE_ADDED_TAX_INCLUDED).putValue(ResourceAction.VISIBLE, preferences.isValueAddedTaxEnabled());
    actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX_PERCENTAGE).putValue(ResourceAction.VISIBLE, preferences.isValueAddedTaxEnabled());
    actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX).putValue(ResourceAction.VISIBLE, preferences.isValueAddedTaxEnabled());
    actionMap.get(ActionType.SORT_HOME_FURNITURE_BY_PRICE_VALUE_ADDED_TAX_INCLUDED).putValue(ResourceAction.VISIBLE, preferences.isValueAddedTaxEnabled());
  }

  /**
   * Adds a property change listener to <code>planController</code> to update
   * Select and Create walls toggle models according to current mode.
   */
  private void addPlanControllerListener(final PlanController planController) {
    planController.addPropertyChangeListener(PlanController.Property.MODE,
        new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            Mode mode = planController.getMode();
            setToggleButtonModelSelected(ActionType.SELECT, mode == PlanController.Mode.SELECTION);
            setToggleButtonModelSelected(ActionType.PAN, mode == PlanController.Mode.PANNING);
            setToggleButtonModelSelected(ActionType.CREATE_WALLS, mode == PlanController.Mode.WALL_CREATION);
            setToggleButtonModelSelected(ActionType.CREATE_ROOMS, mode == PlanController.Mode.ROOM_CREATION);
            setToggleButtonModelSelected(ActionType.CREATE_POLYLINES, mode == PlanController.Mode.POLYLINE_CREATION);
            setToggleButtonModelSelected(ActionType.CREATE_DIMENSION_LINES, mode == PlanController.Mode.DIMENSION_LINE_CREATION);
            setToggleButtonModelSelected(ActionType.CREATE_LABELS, mode == PlanController.Mode.LABEL_CREATION);
          }
        });
  }

  /**
   * Adds a focus change listener to report to controller focus changes.
   */
  private void addFocusListener() {
    KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("currentFocusCycleRoot",
        new FocusCycleRootChangeListener(this));
  }

  /**
   * Property listener bound to this component with a weak reference to avoid
   * strong link between KeyboardFocusManager and this component.
   */
  private static class FocusCycleRootChangeListener implements PropertyChangeListener {
    private WeakReference<HomePane> homePane;
    private PropertyChangeListener  focusChangeListener;

    public FocusCycleRootChangeListener(HomePane homePane) {
      this.homePane = new WeakReference<HomePane>(homePane);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from KeyboardFocusManager
      final HomePane homePane = this.homePane.get();
      if (homePane == null) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().
            removePropertyChangeListener("currentFocusCycleRoot", this);
      } else {
        if (SwingUtilities.isDescendingFrom(homePane, (Component)ev.getOldValue())) {
          KeyboardFocusManager.getCurrentKeyboardFocusManager().removePropertyChangeListener("focusOwner",
              this.focusChangeListener);
          this.focusChangeListener = null;
        } else if (SwingUtilities.isDescendingFrom(homePane, (Component)ev.getNewValue())) {
          this.focusChangeListener = new FocusOwnerChangeListener(homePane);
          KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner",
              this.focusChangeListener);
        }
      }
    }
  }

  /**
   * Property listener bound to this component with a weak reference to avoid
   * strong link between KeyboardFocusManager and this component.
   */
  private static class FocusOwnerChangeListener implements PropertyChangeListener {
    private WeakReference<HomePane> homePane;

    private FocusOwnerChangeListener(HomePane homePane) {
      this.homePane = new WeakReference<HomePane>(homePane);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from KeyboardFocusManager
      final HomePane homePane = this.homePane.get();
      if (homePane == null) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removePropertyChangeListener("focusOwner", this);
      } else {
        if (homePane.lastFocusedComponent != null) {
          // Update component which lost focused
          JComponent lostFocusedComponent = homePane.lastFocusedComponent;
          if (SwingUtilities.isDescendingFrom(lostFocusedComponent, SwingUtilities.getWindowAncestor(homePane))) {
            lostFocusedComponent.removeKeyListener(homePane.specialKeysListener);
            // Restore previous plan mode if plan view had focus and window is deactivated
            if (homePane.previousPlanControllerMode != null
                && (lostFocusedComponent == homePane.controller.getPlanController().getView()
                || ev.getNewValue() == null)) {
              homePane.controller.getPlanController().setMode(homePane.previousPlanControllerMode);
              homePane.previousPlanControllerMode = null;
            }
          }
        }

        if (ev.getNewValue() != null) {
          // Retrieve component which gained focused
          Component gainedFocusedComponent = (Component)ev.getNewValue();
          if (SwingUtilities.isDescendingFrom(gainedFocusedComponent, SwingUtilities.getWindowAncestor(homePane))
              && gainedFocusedComponent instanceof JComponent) {
            View [] focusableViews = {homePane.controller.getFurnitureCatalogController().getView(),
                                      homePane.controller.getFurnitureController().getView(),
                                      homePane.controller.getPlanController().getView(),
                                      homePane.controller.getHomeController3D().getView()};
            // Notify controller that active view changed
            for (View view : focusableViews) {
              if (view != null && SwingUtilities.isDescendingFrom(gainedFocusedComponent, (JComponent)view)) {
                homePane.controller.focusedViewChanged(view);
                gainedFocusedComponent.addKeyListener(homePane.specialKeysListener);
                // Update the component used by clipboard actions
                homePane.lastFocusedComponent = (JComponent)gainedFocusedComponent;
                break;
              }
            }
          }
        }
      }
    }
  }

  private KeyListener specialKeysListener = new KeyAdapter() {
      public void keyPressed(KeyEvent ev) {
        // Temporarily toggle plan controller mode to panning mode when space bar is pressed
        PlanController planController = controller.getPlanController();
        if (ev.getKeyCode() == KeyEvent.VK_SPACE
            && (ev.getModifiers() & (KeyEvent.ALT_MASK | KeyEvent.CTRL_MASK | KeyEvent.META_MASK)) == 0
            && getActionMap().get(ActionType.PAN).getValue(Action.NAME) != null
            && planController.getMode() != PlanController.Mode.PANNING
            && !planController.isModificationState()
            && SwingUtilities.isDescendingFrom(lastFocusedComponent, HomePane.this)
            && !isSpaceUsedByComponent(lastFocusedComponent)) {
          previousPlanControllerMode = planController.getMode();
          planController.setMode(PlanController.Mode.PANNING);
          ev.consume();
        } else if (OperatingSystem.isMacOSX()
                   && OperatingSystem.isJavaVersionGreaterOrEqual("1.7")) {
          // Manage events with cmd key + special key from keyPressed because keyTyped won't be called
          keyTyped(ev);
        }
      }

      private boolean isSpaceUsedByComponent(JComponent component) {
        return component instanceof JTextComponent
            || component instanceof JComboBox;
      }

      public void keyReleased(KeyEvent ev) {
        if (ev.getKeyCode() == KeyEvent.VK_SPACE
            && previousPlanControllerMode != null) {
          controller.getPlanController().setMode(previousPlanControllerMode);
          previousPlanControllerMode = null;
          ev.consume();
        }
      }

      @Override
      public void keyTyped(KeyEvent ev) {
        char typedKey = ev.getKeyChar();
        if (typedKey != KeyEvent.CHAR_UNDEFINED) {
          // This listener manages accelerator keys that may require the use of shift key
          // depending on keyboard layout (like + - or ?)
          ActionMap actionMap = getActionMap();
          List<Action> specialKeyActions = Arrays.asList(actionMap.get(ActionType.ZOOM_IN),
              actionMap.get(ActionType.ZOOM_OUT),
              actionMap.get(ActionType.INCREASE_TEXT_SIZE),
              actionMap.get(ActionType.DECREASE_TEXT_SIZE),
              actionMap.get(ActionType.HELP));
          if (!Boolean.getBoolean("apple.laf.useScreenMenuBar")
              && Boolean.getBoolean("sweethome3d.bundle")) {
            // Manage preferences accelerator only for bundle applications without screen menu bar
            specialKeyActions = new ArrayList<Action>(specialKeyActions);
            specialKeyActions.add(actionMap.get(ActionType.PREFERENCES));
          }
          int modifiersMask = KeyEvent.ALT_MASK | KeyEvent.CTRL_MASK | KeyEvent.META_MASK;
          if (OperatingSystem.isMacOSX()
              && ev.isMetaDown()) {
            Locale inputLocale = InputContext.getInstance().getLocale();
            if (inputLocale != null) {
              // Fix + and - typed key according to keyboards layout
              boolean shiftDown = ev.isShiftDown();
              boolean controlDown = ev.isControlDown();
              if (typedKey == '=' && shiftDown && Arrays.binarySearch(new String [] {"en", "es", "ja", "ko", "lv", "nl", "pt", "ro", "uk"}, inputLocale.getLanguage()) >= 0
                  || typedKey == '3' && shiftDown && ev.getKeyCode() != KeyEvent.VK_NUMPAD3 && Arrays.binarySearch(new String [] {"bg", "hu"}, inputLocale.getLanguage()) >= 0
                  || typedKey == '1' && !shiftDown && ev.getKeyCode() != KeyEvent.VK_NUMPAD1 && Arrays.binarySearch(new String [] {"cs", "sk"}, inputLocale.getLanguage()) >= 0
                  || typedKey == '5' && shiftDown  && ev.getKeyCode() != KeyEvent.VK_NUMPAD5 && "pl".equals(inputLocale.getLanguage())
                  || typedKey == '=' && !shiftDown && "sr".equals(inputLocale.getLanguage())
                  || (controlDown
                      && (typedKey == '=' && shiftDown && Arrays.binarySearch(new String [] {"ar", "fr", "ru", "vi", "zh"}, inputLocale.getLanguage()) >= 0
                          || typedKey == '=' && !shiftDown && Arrays.binarySearch(new String [] {"hr", "sl"}, inputLocale.getLanguage()) >= 0
                          || typedKey == 0x1d && !shiftDown && "it".equals(inputLocale.getLanguage())
                          || typedKey == '/' && shiftDown && "nl".equals(inputLocale.getLanguage())))) {
                typedKey = '+';
              } else if (controlDown
                  && (typedKey == 0x1f && Arrays.binarySearch(new String [] {"ar", "bg", "cs", "en", "es", "el", "fi", "fr", "hr", "ja", "ko", "lt", "lv", "nl", "pt", "ro", "ru", "sk", "sv", "uk", "vi", "zh"}, inputLocale.getLanguage()) >= 0
                      || typedKey == '/' && Arrays.binarySearch(new String [] {"hr", "hu", "pl", "sl", "sr"}, inputLocale.getLanguage()) >= 0
                      || typedKey == '!' && "it".equals(inputLocale.getLanguage())
                      || typedKey == '=' && "nl".equals(inputLocale.getLanguage()))) {
                typedKey = '-';
              }
            }
          }
          for (Action specialKeyAction : specialKeyActions) {
            KeyStroke actionKeyStroke = (KeyStroke)specialKeyAction.getValue(Action.ACCELERATOR_KEY);
            if (actionKeyStroke != null
                && typedKey == actionKeyStroke.getKeyChar()
                && (ev.getModifiers() & modifiersMask) == (actionKeyStroke.getModifiers() & modifiersMask)
                && specialKeyAction.isEnabled()) {
              specialKeyAction.actionPerformed(new ActionEvent(HomePane.this,
                  ActionEvent.ACTION_PERFORMED, (String)specialKeyAction.getValue(Action.ACTION_COMMAND_KEY)));
              ev.consume();
            }
          }
        }
      }
    };

  /**
   * Sets a focus traversal policy that ignores invisible split pane components.
   */
  private void updateFocusTraversalPolicy() {
    setFocusTraversalPolicy(new LayoutFocusTraversalPolicy() {
        @Override
        protected boolean accept(Component component) {
          if (super.accept(component)) {
            for (JSplitPane splitPane;
                 (splitPane = (JSplitPane)SwingUtilities.getAncestorOfClass(JSplitPane.class, component)) != null;
                 component = splitPane) {
              if (isChildComponentInvisible(splitPane, component)) {
                return false;
              }
            }
            return true;
          } else {
            return false;
          }
        }
      });
    setFocusTraversalPolicyProvider(true);
  }

  /**
   * Returns <code>true</code> if the top or the bottom component of the <code>splitPane</code>
   * is a parent of the given child component and is too small enough to show it.
   */
  private boolean isChildComponentInvisible(JSplitPane splitPane, Component childComponent) {
    return (SwingUtilities.isDescendingFrom(childComponent, splitPane.getTopComponent())
           && (splitPane.getTopComponent().getWidth() == 0
              || splitPane.getTopComponent().getHeight() == 0))
        || (SwingUtilities.isDescendingFrom(childComponent, splitPane.getBottomComponent())
           && (splitPane.getBottomComponent().getWidth() == 0
              || splitPane.getBottomComponent().getHeight() == 0));
  }

  /**
   * Returns the menu bar displayed in this pane.
   */
  private JMenuBar createMenuBar(final Home home,
                                 UserPreferences preferences,
                                 final HomeController controller) {
    // Create File menu
    JMenu fileMenu = new JMenu(this.menuActionMap.get(MenuActionType.FILE_MENU));
    addActionToMenu(ActionType.NEW_HOME, fileMenu);
    if (preferences.getHomeExamples().size() > 0) {
      addActionToMenu(ActionType.NEW_HOME_FROM_EXAMPLE, fileMenu);
    }
    addActionToMenu(ActionType.OPEN, fileMenu);


    Action openRecentHomeAction = this.menuActionMap.get(MenuActionType.OPEN_RECENT_HOME_MENU);
    if (openRecentHomeAction.getValue(Action.NAME) != null) {
      final JMenu openRecentHomeMenu = new JMenu(
          new ResourceAction.MenuItemAction(openRecentHomeAction));
      addActionToMenu(ActionType.DELETE_RECENT_HOMES, openRecentHomeMenu);
      openRecentHomeMenu.addMenuListener(new MenuListener() {
          public void menuSelected(MenuEvent ev) {
            updateOpenRecentHomeMenu(openRecentHomeMenu, controller);
          }

          public void menuCanceled(MenuEvent ev) {
          }

          public void menuDeselected(MenuEvent ev) {
          }
        });

      fileMenu.add(openRecentHomeMenu);
    }
    fileMenu.addSeparator();
    addActionToMenu(ActionType.CLOSE, fileMenu);
    addActionToMenu(ActionType.SAVE, fileMenu);
    addActionToMenu(ActionType.SAVE_AS, fileMenu);
    addActionToMenu(ActionType.SAVE_AND_COMPRESS, fileMenu);
    // Where the versions and the exports go, once their items are created
    final int saveItemsEnd = fileMenu.getMenuComponentCount();
    fileMenu.addSeparator();
    addActionToMenu(ActionType.PAGE_SETUP, fileMenu);
    addActionToMenu(ActionType.PRINT_PREVIEW, fileMenu);
    addActionToMenu(ActionType.PRINT, fileMenu);
    // Don't add PRINT_TO_PDF, PREFERENCES and EXIT menu items under Mac OS X when screen menu bar is used,
    // because PREFERENCES and EXIT items are displayed in application menu
    // and PRINT_TO_PDF is available in standard Mac OS X Print dialog
    if (!OperatingSystem.isMacOSX()) {
      addActionToMenu(ActionType.PRINT_TO_PDF, fileMenu);
    }
    if (!OperatingSystem.isMacOSX()
        || !Boolean.getBoolean("apple.laf.useScreenMenuBar")) {
      fileMenu.addSeparator();
      addActionToMenu(ActionType.PREFERENCES, fileMenu);
    }

    // Create Edit menu
    JMenu editMenu = new JMenu(this.menuActionMap.get(MenuActionType.EDIT_MENU));
    addActionToMenu(ActionType.UNDO, editMenu);
    addActionToMenu(ActionType.REDO, editMenu);
    editMenu.addSeparator();
    addActionToMenu(ActionType.CUT, editMenu);
    addActionToMenu(ActionType.COPY, editMenu);
    addActionToMenu(ActionType.PASTE, editMenu);
    addActionToMenu(ActionType.PASTE_TO_GROUP, editMenu);
    addActionToMenu(ActionType.PASTE_STYLE, editMenu);
    editMenu.addSeparator();
    addActionToMenu(ActionType.DELETE, editMenu);
    addActionToMenu(ActionType.SELECT_ALL, editMenu);
    addActionToMenu(ActionType.SELECT_ALL_AT_ALL_LEVELS, editMenu);

    // Create Furniture menu
    JMenu furnitureMenu = new JMenu(this.menuActionMap.get(MenuActionType.FURNITURE_MENU));
    addActionToMenu(ActionType.ADD_HOME_FURNITURE, furnitureMenu);
    addActionToMenu(ActionType.ADD_FURNITURE_TO_GROUP, furnitureMenu);
    addActionToMenu(ActionType.MODIFY_FURNITURE, furnitureMenu);
    // Replacement of the selected furniture by the piece selected in the catalog
    furnitureMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "replaceFurniture")) {
        public void actionPerformed(ActionEvent ev) {
          HomeDesignToolsView.replaceSelectedFurniture(HomePane.this, home, HomePane.this.preferences, controller);
        }
      }));
    addActionToMenu(ActionType.GROUP_FURNITURE, furnitureMenu);
    addActionToMenu(ActionType.UNGROUP_FURNITURE, furnitureMenu);
    furnitureMenu.addSeparator();
    // What places furniture: in a submenu, as its twelve items hid the rest of the menu
    JMenu alignMenu = new JMenu("Align and distribute");
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_TOP, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_BOTTOM, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_LEFT, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_RIGHT, alignMenu);
    alignMenu.addSeparator();
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_FRONT_SIDE, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_BACK_SIDE, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_LEFT_SIDE, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_RIGHT_SIDE, alignMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_SIDE_BY_SIDE, alignMenu);
    alignMenu.addSeparator();
    addActionToMenu(ActionType.DISTRIBUTE_FURNITURE_HORIZONTALLY, alignMenu);
    addActionToMenu(ActionType.DISTRIBUTE_FURNITURE_VERTICALLY, alignMenu);
    alignMenu.addSeparator();
    addActionToMenu(ActionType.RESET_FURNITURE_ELEVATION, alignMenu);
    furnitureMenu.add(alignMenu);
    final HomeToolsMenus toolsMenus = new HomeToolsMenus(this, home, preferences, controller);
    furnitureMenu.add(toolsMenus.createOpenDoorsItem(true));
    furnitureMenu.add(toolsMenus.createOpenDoorsItem(false));
    furnitureMenu.add(toolsMenus.createStateMenu());
    furnitureMenu.add(toolsMenus.createCutOutItem());
    furnitureMenu.add(toolsMenus.createFurnishRoomItem());
    furnitureMenu.addSeparator();
    JMenu importMenu = new JMenu("Import");
    addActionToMenu(ActionType.IMPORT_FURNITURE, importMenu);
    addActionToMenu(ActionType.IMPORT_FURNITURE_LIBRARY, importMenu);
    addActionToMenu(ActionType.IMPORT_TEXTURE, importMenu);
    addActionToMenu(ActionType.IMPORT_TEXTURES_LIBRARY, importMenu);
    furnitureMenu.add(importMenu);
    furnitureMenu.addSeparator();
    furnitureMenu.add(createFurnitureSortMenu(home, preferences));
    furnitureMenu.add(createFurnitureDisplayPropertyMenu(home, preferences));
    // Everything written in files is in File > Export
    JMenu exportMenu = new JMenu("Export");
    addActionToMenu(ActionType.EXPORT_TO_SVG, exportMenu);
    addActionToMenu(ActionType.EXPORT_TO_CSV, exportMenu);
    addActionToMenu(ActionType.EXPORT_TO_OBJ, exportMenu);
    exportMenu.addSeparator();

    // Create Plan menu
    JMenu planMenu = new JMenu(this.menuActionMap.get(MenuActionType.PLAN_MENU));
    addToggleActionToMenu(ActionType.SELECT, true, planMenu);
    addToggleActionToMenu(ActionType.PAN, true, planMenu);
    addToggleActionToMenu(ActionType.CREATE_WALLS, true, planMenu);
    addToggleActionToMenu(ActionType.CREATE_ROOMS, true, planMenu);
    addToggleActionToMenu(ActionType.CREATE_POLYLINES, true, planMenu);
    addToggleActionToMenu(ActionType.CREATE_DIMENSION_LINES, true, planMenu);
    addToggleActionToMenu(ActionType.CREATE_LABELS, true, planMenu);
    planMenu.addSeparator();
    JMenuItem lockUnlockBasePlanMenuItem = createLockUnlockBasePlanMenuItem(home, false);
    if (lockUnlockBasePlanMenuItem != null) {
      planMenu.add(lockUnlockBasePlanMenuItem);
    }
    addActionToMenu(ActionType.FLIP_HORIZONTALLY, planMenu);
    addActionToMenu(ActionType.FLIP_VERTICALLY, planMenu);
    // What modifies the selected items, in a submenu to keep the menu short
    JMenu modifyMenu = new JMenu("Modify");
    addActionToMenu(ActionType.MODIFY_WALL, modifyMenu);
    addActionToMenu(ActionType.JOIN_WALLS, modifyMenu);
    addActionToMenu(ActionType.REVERSE_WALL_DIRECTION, modifyMenu);
    addActionToMenu(ActionType.SPLIT_WALL, modifyMenu);
    modifyMenu.addSeparator();
    addActionToMenu(ActionType.MODIFY_ROOM, modifyMenu);
    addActionToMenu(ActionType.MODIFY_POLYLINE, modifyMenu);
    addActionToMenu(ActionType.MODIFY_DIMENSION_LINE, modifyMenu);
    addActionToMenu(ActionType.MODIFY_LABEL, modifyMenu);
    modifyMenu.add(createTextStyleMenu(home, preferences, false));
    planMenu.add(modifyMenu);
    addActionToMenu(ActionType.MODIFY_COMPASS, planMenu);
    planMenu.addSeparator();
    JMenuItem importModifyBackgroundImageMenuItem = createImportModifyBackgroundImageMenuItem(home, false);
    if (importModifyBackgroundImageMenuItem != null) {
      planMenu.add(importModifyBackgroundImageMenuItem);
    }
    JMenuItem hideShowBackgroundImageMenuItem = createHideShowBackgroundImageMenuItem(home, false);
    if (hideShowBackgroundImageMenuItem != null) {
      planMenu.add(hideShowBackgroundImageMenuItem);
    }
    addActionToMenu(ActionType.DELETE_BACKGROUND_IMAGE, planMenu);
    planMenu.addSeparator();
    planMenu.add(createLevelsMenu(home, preferences));
    planMenu.addSeparator();
    // Tools of comparable design programs: room shapes, styles, report
    planMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "addRoomShape")) {
        public void actionPerformed(ActionEvent ev) {
          HomeDesignToolsView.showRoomShapeDialog(HomePane.this, home, HomePane.this.preferences, controller);
        }
      }));
    planMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "applyStyle")) {
        public void actionPerformed(ActionEvent ev) {
          HomeDesignToolsView.showStyleDialog(HomePane.this, home, HomePane.this.preferences, controller);
        }
      }));
    exportMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "exportElevation")) {
        public void actionPerformed(ActionEvent ev) {
          HomeDesignToolsView.showElevationDialog(HomePane.this, home);
        }
      }));
    exportMenu.add(toolsMenus.createElevationPictureItem(new HomeToolsMenus.ElevationRenderer() {
        public byte [] render(String side, boolean dimensions, String [] message) {
          return createElevationPicture(side, dimensions, message);
        }
      }));
    // Dimension lines of the rooms in one step
    planMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "addRoomDimensions")) {
        public void actionPerformed(ActionEvent ev) {
          int count = controller.addRoomDimensions();
          if (count == 0) {
            JOptionPane.showMessageDialog(HomePane.this,
                HomePane.this.preferences.getLocalizedString(HomePane.class, "addRoomDimensions.none"));
          }
        }
      }));
    planMenu.add(toolsMenus.createGardenMenu());
    planMenu.add(toolsMenus.createSymbolsMenu());
    // A click on a switch during a virtual visit turns its lights on or off
    toolsMenus.installVisitSwitches(controller.getHomeController3D().getView());
    planMenu.add(toolsMenus.createMeasureItem());
    planMenu.addSeparator();
    addActionToMenu(ActionType.ZOOM_IN, planMenu);
    addActionToMenu(ActionType.ZOOM_OUT, planMenu);

    // Create 3D Preview menu
    JMenu preview3DMenu = new JMenu(this.menuActionMap.get(MenuActionType.VIEW_3D_MENU));
    addToggleActionToMenu(ActionType.VIEW_FROM_TOP, true, preview3DMenu);
    addToggleActionToMenu(ActionType.VIEW_FROM_OBSERVER, true, preview3DMenu);
    addActionToMenu(ActionType.MODIFY_OBSERVER, preview3DMenu);
    addActionToMenu(ActionType.STORE_POINT_OF_VIEW, preview3DMenu);
    JMenu goToPointOfViewMenu = createGoToPointOfViewMenu(home, preferences, controller);
    if (goToPointOfViewMenu != null) {
      preview3DMenu.add(goToPointOfViewMenu);
    }
    addActionToMenu(ActionType.DELETE_POINTS_OF_VIEW, preview3DMenu);
    preview3DMenu.addSeparator();
    JMenuItem attachDetach3DViewMenuItem = createAttachDetach3DViewMenuItem(controller, false);
    if (attachDetach3DViewMenuItem != null) {
      preview3DMenu.add(attachDetach3DViewMenuItem);
    }
    // Toggle that collapses/restores the plan/3D split: collapsing disposes the 3D
    // universe and stops updating it, so editing is faster when 3D isn't needed.
    final JCheckBoxMenuItem displayView3DMenuItem = new JCheckBoxMenuItem(
        preferences.getLocalizedString(HomePane.class, "displayView3D"));
    displayView3DMenuItem.setSelected(true);
    displayView3DMenuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          setView3DPaneVisible(displayView3DMenuItem.isSelected());
        }
      });
    preview3DMenu.addMenuListener(new MenuListener() {
        public void menuSelected(MenuEvent ev) {
          displayView3DMenuItem.setSelected(isView3DPaneVisible());
        }
        public void menuDeselected(MenuEvent ev) {
        }
        public void menuCanceled(MenuEvent ev) {
        }
      });
    preview3DMenu.add(displayView3DMenuItem);
    addToggleActionToMenu(ActionType.DISPLAY_ALL_LEVELS, true, preview3DMenu);
    addToggleActionToMenu(ActionType.DISPLAY_SELECTED_LEVEL, true, preview3DMenu);
    // Toggle that temporarily shows the original high detail models in the 3D
    // view for the pieces displayed with reduced detail
    final JCheckBoxMenuItem showFullDetailMenuItem = new JCheckBoxMenuItem(
        preferences.getLocalizedString(HomePane.class, "showFullDetailInView"));
    showFullDetailMenuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          setModelLODsUsedInView(!showFullDetailMenuItem.isSelected());
        }
      });
    preview3DMenu.addMenuListener(new MenuListener() {
        public void menuSelected(MenuEvent ev) {
          showFullDetailMenuItem.setSelected(!isModelLODsUsedInView());
        }
        public void menuDeselected(MenuEvent ev) {
        }
        public void menuCanceled(MenuEvent ev) {
        }
      });
    preview3DMenu.add(showFullDetailMenuItem);
    // Choice of the reduced model for all the heavy furniture or only for the pieces opted in
    final JCheckBoxMenuItem automaticModelLODsMenuItem = new JCheckBoxMenuItem(
        preferences.getLocalizedString(HomePane.class, "automaticModelLODs"));
    automaticModelLODsMenuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          setModelLODsAutomatic(automaticModelLODsMenuItem.isSelected());
        }
      });
    preview3DMenu.addMenuListener(new MenuListener() {
        public void menuSelected(MenuEvent ev) {
          automaticModelLODsMenuItem.setSelected(ModelLOD.isAutomatic(home));
        }
        public void menuDeselected(MenuEvent ev) {
        }
        public void menuCanceled(MenuEvent ev) {
        }
      });
    preview3DMenu.add(automaticModelLODsMenuItem);
    // Choice of the renderer of the 3D view
    final JCheckBoxMenuItem openGLRendererMenuItem = new JCheckBoxMenuItem(
        preferences.getLocalizedString(HomePane.class, "openGLRenderer"));
    openGLRendererMenuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          HomeComponent3D.setOpenGLRendererSelected(openGLRendererMenuItem.isSelected());
          View view3D = controller.getHomeController3D().getView();
          if (view3D instanceof HomeComponent3D) {
            ((HomeComponent3D)view3D).updateRenderer();
          }
        }
      });
    // Options of the OpenGL renderer
    final String [] openGLOptions = {"openGLAntialiasing", "openGLShadows", "openGLAmbientOcclusion"};
    final JCheckBoxMenuItem [] openGLOptionMenuItems = new JCheckBoxMenuItem [openGLOptions.length];
    final JMenu openGLQualityMenu = new JMenu(preferences.getLocalizedString(HomePane.class, "openGLQuality"));
    for (int i = 0; i < openGLOptions.length; i++) {
      final int option = i;
      openGLOptionMenuItems [i] = new JCheckBoxMenuItem(
          preferences.getLocalizedString(HomePane.class, openGLOptions [i]));
      openGLOptionMenuItems [i].addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            boolean selected = openGLOptionMenuItems [option].isSelected();
            switch (option) {
              case 0 :
                HomeComponent3D.setOpenGLAntialiasingSelected(selected);
                break;
              case 1 :
                HomeComponent3D.setOpenGLShadowsSelected(selected);
                break;
              default :
                HomeComponent3D.setOpenGLAmbientOcclusionSelected(selected);
                break;
            }
            View view3D = controller.getHomeController3D().getView();
            if (view3D instanceof HomeComponent3D) {
              ((HomeComponent3D)view3D).updateRenderer();
            }
          }
        });
      openGLQualityMenu.add(openGLOptionMenuItems [i]);
    }
    preview3DMenu.addMenuListener(new MenuListener() {
        public void menuSelected(MenuEvent ev) {
          openGLRendererMenuItem.setSelected(HomeComponent3D.isOpenGLRendererSelected());
          openGLQualityMenu.setEnabled(HomeComponent3D.isOpenGLRendererSelected());
          openGLOptionMenuItems [0].setSelected(HomeComponent3D.isOpenGLAntialiasingSelected());
          openGLOptionMenuItems [1].setSelected(HomeComponent3D.isOpenGLShadowsSelected());
          openGLOptionMenuItems [2].setSelected(HomeComponent3D.isOpenGLAmbientOcclusionSelected());
        }
        public void menuDeselected(MenuEvent ev) {
        }
        public void menuCanceled(MenuEvent ev) {
        }
      });
    preview3DMenu.add(openGLRendererMenuItem);
    preview3DMenu.add(openGLQualityMenu);
    // Doll house display: the walls in front of the camera are left out of the aerial view
    final JCheckBoxMenuItem dollHouseMenuItem = new JCheckBoxMenuItem(
        preferences.getLocalizedString(HomePane.class, "dollHouseView"));
    dollHouseMenuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          View view3D = controller.getHomeController3D().getView();
          if (view3D instanceof HomeComponent3D) {
            ((HomeComponent3D)view3D).setDollHouseView(dollHouseMenuItem.isSelected());
          }
        }
      });
    preview3DMenu.add(dollHouseMenuItem);
    final JCheckBoxMenuItem sunMenuItem = new JCheckBoxMenuItem(
        preferences.getLocalizedString(HomePane.class, "sunFollowsTime"),
        "true".equals(home.getProperty(HomeComponent3D.SUN_FOLLOWS_TIME_PROPERTY)));
    sunMenuItem.setToolTipText("<html>Lights the 3D view from where the sun is at the date and time of the camera<br>"
        + "(the ones of 3D view > Create photo...), with the compass of the plan.</html>");
    sunMenuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          home.setProperty(HomeComponent3D.SUN_FOLLOWS_TIME_PROPERTY, sunMenuItem.isSelected() ? "true" : null);
        }
      });
    home.addPropertyChangeListener(HomeComponent3D.SUN_FOLLOWS_TIME_PROPERTY, new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          sunMenuItem.setSelected("true".equals(home.getProperty(HomeComponent3D.SUN_FOLLOWS_TIME_PROPERTY)));
        }
      });
    preview3DMenu.add(sunMenuItem);
    putClientProperty(SunStudyPanel.PICTURE_RENDERER_PROPERTY, new SunStudyPanel.PictureRenderer() {
        public byte [] render(String sweep, String [] message) {
          return createSunStudyPicture(sweep, message);
        }
      });
    preview3DMenu.add(toolsMenus.createSunItem());
    addActionToMenu(ActionType.MODIFY_3D_ATTRIBUTES, preview3DMenu);
    JMenu standardViewsMenu = createStandardViewsMenu();
    preview3DMenu.addSeparator();
    preview3DMenu.add(standardViewsMenu);
    // Zoom of the 3D view
    preview3DMenu.add(createZoom3DMenuItem(preferences.getLocalizedString(HomePane.class, "zoomIn3D"), 2));
    preview3DMenu.add(createZoom3DMenuItem(preferences.getLocalizedString(HomePane.class, "zoomOut3D"), -2));
    preview3DMenu.add(createZoom3DMenuItem(preferences.getLocalizedString(HomePane.class, "zoomToFit3D"), 0));
    // The 3D view on the whole screen, and the map of the virtual visit
    preview3DMenu.addSeparator();
    JMenuItem fullScreenMenuItem = createVisitMenuItem("fullScreen3D", 0);
    fullScreenMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
    preview3DMenu.add(fullScreenMenuItem);
    preview3DMenu.add(createVisitMenuItem("visitMinimap", 1));
    preview3DMenu.add(createVisitMenuItem("visitMinimapCorner", 2));
    preview3DMenu.add(createVisitMenuItem("visitMinimapSize", 3));
    preview3DMenu.add(createVisitMenuItem("visitMinimapRotated", 4));
    preview3DMenu.add(createVisitMenuItem("visitMinimapFurniture", 5));
    preview3DMenu.add(createVisitMenuItem("visitMinimapOpacity", 6));
    preview3DMenu.add(createVisitMenuItem("visitInformation", 7));
    preview3DMenu.add(createVisitMenuItem("visitKeys", 8));
    // What the visitor changes with the key E
    preview3DMenu.add(createVisitInteractionMenuItem("visitReset", true));
    preview3DMenu.add(createVisitInteractionMenuItem("visitDoorsBlock", false));
    preview3DMenu.addSeparator();
    // A picture of the 3D view kept with the place it was taken from
    JMenuItem locatedScreenshotMenuItem = createLocatedScreenshotMenuItem(
        preferences.getLocalizedString(HomePane.class, "locatedScreenshot"), false);
    locatedScreenshotMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F9, 0));
    preview3DMenu.add(locatedScreenshotMenuItem);
    preview3DMenu.add(new JMenuItem(new AbstractAction(preferences.getLocalizedString(HomePane.class, "locatedScreenshotOptions")) {
        public void actionPerformed(ActionEvent ev) {
          showLocatedScreenshotOptions();
        }
      }));
    addActionToMenu(ActionType.CREATE_PHOTO, preview3DMenu);
    addActionToMenu(ActionType.CREATE_PHOTOS_AT_POINTS_OF_VIEW, preview3DMenu);
    addActionToMenu(ActionType.CREATE_VIDEO, preview3DMenu);
    preview3DMenu.addSeparator();
    exportMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "exportPanorama")) {
        public void actionPerformed(ActionEvent ev) {
          PanoramaExporter.showExportDialog(HomePane.this, home);
        }
      }));
    // High quality rendering in Blender
    exportMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "exportToBlender")) {
        public void actionPerformed(ActionEvent ev) {
          showExportToBlenderDialog();
        }
      }));
    addActionToMenu(ActionType.GENERATE_MODEL_LODS, preview3DMenu);

    // Create Help menu
    JMenu helpMenu = new JMenu(this.menuActionMap.get(MenuActionType.HELP_MENU));
    addActionToMenu(ActionType.HELP, helpMenu);
    if (!OperatingSystem.isMacOSX()
        || !Boolean.getBoolean("apple.laf.useScreenMenuBar")) {
      addActionToMenu(ActionType.ABOUT, helpMenu);
    }
    // 3D rendering diagnostics (active GPU and frame rate) to help tune 3D performance
    Action renderingInformationAction = new AbstractAction("3D rendering information...") {
        public void actionPerformed(ActionEvent ev) {
          showRenderingInformationDialog();
        }
      };
    JMenuItem renderingInformationMenuItem = new JMenuItem(renderingInformationAction);
    helpMenu.add(renderingInformationMenuItem);
    // The assistant, the reports and, after them, the plug-ins
    JMenu toolsMenu = new JMenu("Tools");
    // AI design assistant (multi-provider, configured in its settings)
    Action assistantAction = new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "designAssistant")) {
        public void actionPerformed(ActionEvent ev) {
          showAssistantDialog();
        }
      };
    toolsMenu.add(new JMenuItem(assistantAction));
    Action assistantExamplesAction = new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "assistantExamples")) {
        public void actionPerformed(ActionEvent ev) {
          showAssistantExamplesDialog();
        }
      };
    toolsMenu.add(new JMenuItem(assistantExamplesAction));
    // Local MCP server letting Claude read and edit this home
    Action mcpServerAction = new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "mcpServer")) {
        public void actionPerformed(ActionEvent ev) {
          showMCPServerDialog();
        }
      };
    toolsMenu.add(new JMenuItem(mcpServerAction));
    toolsMenu.addSeparator();
    toolsMenu.add(toolsMenus.createCheckPlanItem());
    toolsMenu.add(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "homeReport")) {
        public void actionPerformed(ActionEvent ev) {
          HomeDesignToolsView.showReportDialog(HomePane.this, home);
        }
      }));
    toolsMenu.add(toolsMenus.createSchedulesMenu());
    toolsMenu.add(toolsMenus.createFramingEstimateItem());

    // Tags of furniture and layers
    furnitureMenu.addSeparator();
    furnitureMenu.add(FurnitureLayersView.createTagsMenu(
        preferences.getLocalizedString(HomePane.class, "tagsMenu"),
        preferences.getLocalizedString(HomePane.class, "layersAndTags"),
        this, home, controller));
    Action layersAction = new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "layersAndTags")) {
        public void actionPerformed(ActionEvent ev) {
          FurnitureLayersView.showLayersDialog(HomePane.this, home, controller);
        }
      };
    furnitureMenu.add(new JMenuItem(layersAction));

    // Named versions of the home
    fileMenu.insert(new JMenuItem(new AbstractAction(
        preferences.getLocalizedString(HomePane.class, "homeVersions")) {
        public void actionPerformed(ActionEvent ev) {
          HomeDesignToolsView.showVersionsDialog(HomePane.this, home, controller);
        }
      }), saveItemsEnd);
    fileMenu.insertSeparator(saveItemsEnd + 1);
    fileMenu.insert(exportMenu, saveItemsEnd + 2);

    // Add menus to menu bar
    JMenuBar menuBar = new JMenuBar();
    menuBar.add(fileMenu);
    menuBar.add(editMenu);
    menuBar.add(furnitureMenu);
    if (controller.getPlanController().getView() != null) {
      menuBar.add(planMenu);
    }
    if (controller.getHomeController3D().getView() != null) {
      menuBar.add(preview3DMenu);
    }
    menuBar.add(toolsMenu);
    menuBar.add(helpMenu);

    // Add plugin actions menu items, the ones of a menu after one separator
    java.util.Set<JMenu> menusWithPluginActions = new java.util.HashSet<JMenu>();
    for (Action pluginAction : this.pluginActions) {
      String pluginMenu = (String)pluginAction.getValue(PluginAction.Property.MENU.name());
      if (pluginMenu != null) {
        boolean pluginActionAdded = false;
        for (int i = 0; i < menuBar.getMenuCount(); i++) {
          JMenu menu = menuBar.getMenu(i);
          if ("Export 3D web page...".equals(pluginAction.getValue(Action.NAME))) {
            // With the other exports
            exportMenu.add(new ResourceAction.MenuItemAction(pluginAction));
            pluginActionAdded = true;
            break;
          } else if (pluginMenu.equalsIgnoreCase(menu.getText())) {
            // Add menu item to existing menu
            if (menusWithPluginActions.add(menu)) {
              menu.addSeparator();
            }
            menu.add(new ResourceAction.MenuItemAction(pluginAction));
            pluginActionAdded = true;
            break;
          }
        }

        if (!pluginActionAdded) {
          // Search if menu matches an unlocalized menu name
          for (int i = 0; i < menuBar.getMenuCount(); i++) {
            JMenu menu = menuBar.getMenu(i);
            if (menu.getAction() != null
                && pluginMenu.equalsIgnoreCase((String)menu.getAction().getValue(ResourceAction.UNLOCALIZED_NAME))) {
              if (menusWithPluginActions.add(menu)) {
                menu.addSeparator();
              }
              menu.add(new ResourceAction.MenuItemAction(pluginAction));
              pluginActionAdded = true;
              break;
            }
          }

          if (!pluginActionAdded) {
            // Create missing menu before last menu
            JMenu menu = new JMenu(pluginMenu);
            menu.add(new ResourceAction.MenuItemAction(pluginAction));
            menuBar.add(menu, menuBar.getMenuCount() - 1);
          }
        }
      }
    }

    // Add EXIT action at end to ensure it's the last item of file menu
    if (!OperatingSystem.isMacOSX()
        || !Boolean.getBoolean("apple.laf.useScreenMenuBar")) {
      fileMenu.addSeparator();
      addActionToMenu(ActionType.EXIT, fileMenu);
    }

    removeUselessSeparatorsAndEmptyMenus(menuBar);
    return menuBar;
  }

  /**
   * Adds the given action to <code>menu</code>.
   */
  private void addActionToMenu(ActionType actionType, JMenu menu) {
    addActionToMenu(actionType, false, menu);
  }

  /**
   * Adds the given action to <code>menu</code>.
   */
  private void addActionToMenu(ActionType actionType,
                               boolean popup,
                               JMenu menu) {
    Action action = getActionMap().get(actionType);
    if (action != null && action.getValue(Action.NAME) != null) {
      menu.add(popup
          ? new ResourceAction.PopupMenuItemAction(action)
          : new ResourceAction.MenuItemAction(action));
    }
  }

  /**
   * Adds to <code>menu</code> the menu item matching the given <code>actionType</code>.
   */
  private void addToggleActionToMenu(ActionType actionType,
                                     boolean radioButton,
                                     JMenu menu) {
    addToggleActionToMenu(actionType, false, radioButton, menu);
  }

  /**
   * Adds to <code>menu</code> the menu item matching the given <code>actionType</code>.
   */
  private void addToggleActionToMenu(ActionType actionType,
                                     boolean popup,
                                     boolean radioButton,
                                     JMenu menu) {
    Action action = getActionMap().get(actionType);
    if (action != null && action.getValue(Action.NAME) != null) {
      menu.add(createToggleMenuItem(action, popup, radioButton));
    }
  }

  /**
   * Creates a menu item for a toggle action.
   */
  private JMenuItem createToggleMenuItem(Action action,
                                         boolean popup,
                                         boolean radioButton) {
    JMenuItem menuItem;
    if (radioButton) {
      menuItem = new JRadioButtonMenuItem();
    } else {
      menuItem = new JCheckBoxMenuItem();
    }
    // Configure model
    menuItem.setModel((JToggleButton.ToggleButtonModel)action.getValue(ResourceAction.TOGGLE_BUTTON_MODEL));
    // Configure menu item action after setting its model to avoid losing its mnemonic
    menuItem.setAction(popup
        ? new ResourceAction.PopupMenuItemAction(action)
        : new ResourceAction.MenuItemAction(action));
    return menuItem;
  }

  /**
   * Adds the given action to <code>menu</code>.
   */
  private JMenuItem addActionToPopupMenu(ActionType actionType, JPopupMenu menu) {
    Action action = getActionMap().get(actionType);
    if (action != null && action.getValue(Action.NAME) != null) {
      menu.add(new ResourceAction.PopupMenuItemAction(action));
      return (JMenuItem)menu.getComponent(menu.getComponentCount() - 1);
    }
    return null;
  }

  /**
   * Adds to <code>menu</code> the menu item matching the given <code>actionType</code>
   * and returns <code>true</code> if it was added.
   */
  private void addToggleActionToPopupMenu(ActionType actionType,
                                          boolean radioButton,
                                          JPopupMenu menu) {
    Action action = getActionMap().get(actionType);
    if (action != null && action.getValue(Action.NAME) != null) {
      menu.add(createToggleMenuItem(action, true, radioButton));
    }
  }

  /**
   * Removes the useless separators and empty menus among children of component.
   */
  private void removeUselessSeparatorsAndEmptyMenus(JComponent component) {
    for (int i = component.getComponentCount() - 1; i >= 0; i--) {
      Component child = component.getComponent(i);
      if (child instanceof JSeparator
          && (i == component.getComponentCount() - 1
              || i > 0 && component.getComponent(i - 1) instanceof JSeparator)) {
        component.remove(i);
      } else if (child instanceof JMenu) {
        removeUselessSeparatorsAndEmptyMenus(((JMenu)child).getPopupMenu());
      }
      if (child instanceof JMenu
          && (((JMenu)child).getMenuComponentCount() == 0
              || ((JMenu)child).getMenuComponentCount() == 1
                  && ((JMenu)child).getMenuComponent(0) instanceof JSeparator)) {
        component.remove(i);
      }
    }
    // Don't let a menu start with a separator
    if (component.getComponentCount() > 0
        && component.getComponent(0) instanceof JSeparator) {
      component.remove(0);
    }
  }

  /**
   * Returns align or distribute menu.
   */
  private JMenu createAlignOrDistributeMenu(final Home home,
                                            final UserPreferences preferences,
                                            boolean popup) {
    JMenu alignOrDistributeMenu = new JMenu(this.menuActionMap.get(MenuActionType.ALIGN_OR_DISTRIBUTE_MENU));
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_TOP, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_BOTTOM, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_LEFT, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_RIGHT, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_FRONT_SIDE, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_BACK_SIDE, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_LEFT_SIDE, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_ON_RIGHT_SIDE, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.ALIGN_FURNITURE_SIDE_BY_SIDE, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.DISTRIBUTE_FURNITURE_HORIZONTALLY, popup, alignOrDistributeMenu);
    addActionToMenu(ActionType.DISTRIBUTE_FURNITURE_VERTICALLY, popup, alignOrDistributeMenu);
    return alignOrDistributeMenu;
  }

  /**
   * Returns furniture sort menu.
   */
  private JMenu createFurnitureSortMenu(final Home home, UserPreferences preferences) {
    // Create Furniture Sort submenu
    JMenu sortMenu = new JMenu(new ResourceAction.MenuItemAction(
        this.menuActionMap.get(MenuActionType.SORT_HOME_FURNITURE_MENU)));
    // Map sort furniture properties to sort actions
    Map<Object, Action> sortActions = new LinkedHashMap<Object, Action>();
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_CATALOG_ID,
        sortActions, HomePieceOfFurniture.SortableProperty.CATALOG_ID.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_NAME,
        sortActions, HomePieceOfFurniture.SortableProperty.NAME.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_DESCRIPTION,
        sortActions, HomePieceOfFurniture.SortableProperty.DESCRIPTION.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_CREATOR,
        sortActions, HomePieceOfFurniture.SortableProperty.CREATOR.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_LICENSE,
        sortActions, HomePieceOfFurniture.SortableProperty.LICENSE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_WIDTH,
        sortActions, HomePieceOfFurniture.SortableProperty.WIDTH.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_DEPTH,
        sortActions, HomePieceOfFurniture.SortableProperty.DEPTH.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_HEIGHT,
        sortActions, HomePieceOfFurniture.SortableProperty.HEIGHT.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_X,
        sortActions, HomePieceOfFurniture.SortableProperty.X.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_Y,
        sortActions, HomePieceOfFurniture.SortableProperty.Y.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_ELEVATION,
        sortActions, HomePieceOfFurniture.SortableProperty.ELEVATION.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_ANGLE,
        sortActions, HomePieceOfFurniture.SortableProperty.ANGLE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_LEVEL,
        sortActions, HomePieceOfFurniture.SortableProperty.LEVEL.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_MODEL_SIZE,
        sortActions, HomePieceOfFurniture.SortableProperty.MODEL_SIZE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_COLOR,
        sortActions, HomePieceOfFurniture.SortableProperty.COLOR.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_TEXTURE,
        sortActions, HomePieceOfFurniture.SortableProperty.TEXTURE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_MOVABILITY,
        sortActions, HomePieceOfFurniture.SortableProperty.MOVABLE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_TYPE,
        sortActions, HomePieceOfFurniture.SortableProperty.DOOR_OR_WINDOW.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_VISIBILITY,
        sortActions, HomePieceOfFurniture.SortableProperty.VISIBLE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_PRICE,
        sortActions, HomePieceOfFurniture.SortableProperty.PRICE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX_PERCENTAGE,
        sortActions, HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX_PERCENTAGE.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_VALUE_ADDED_TAX,
        sortActions, HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX.name());
    addActionToMap(ActionType.SORT_HOME_FURNITURE_BY_PRICE_VALUE_ADDED_TAX_INCLUDED,
        sortActions, HomePieceOfFurniture.SortableProperty.PRICE_VALUE_ADDED_TAX_INCLUDED.name());

    // Add radio button menu items to sub menu and make them share the same radio button group
    ButtonGroup sortButtonGroup = new ButtonGroup();
    for (Map.Entry<Object, Action> entry : sortActions.entrySet()) {
      final Object furnitureProperty = entry.getKey();
      Action sortAction = entry.getValue();
      final JRadioButtonMenuItem sortMenuItem = new JRadioButtonMenuItem();
      // Use a special model for sort radio button menu item that is selected if
      // home is sorted on furnitureProperty criterion
      sortMenuItem.setModel(new JToggleButton.ToggleButtonModel() {
          @Override
          public boolean isSelected() {
            return furnitureProperty.equals(home.getFurnitureSortedPropertyName());
          }
        });

      final Action menuItemAction = new ResourceAction.MenuItemAction(sortAction);
      // Configure check box menu item action after setting its model to avoid losing its mnemonic
      sortMenuItem.setAction(menuItemAction);

      if (sortAction instanceof ResourceAction) {
        sortMenuItem.setVisible(Boolean.TRUE.equals(sortAction.getValue(ResourceAction.VISIBLE)));
        // Add listener on action visibility to update menu item and furniture sort
        sortAction.addPropertyChangeListener(new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              if (ResourceAction.VISIBLE.equals(ev.getPropertyName())) {
                Boolean visible = (Boolean)ev.getNewValue();
                sortMenuItem.setVisible(visible);
                if (furnitureProperty.equals(home.getFurnitureSortedPropertyName())) {
                  menuItemAction.actionPerformed(null);
                }
              }
            }
          });
      }

      sortMenu.add(sortMenuItem);
      sortButtonGroup.add(sortMenuItem);
    }
    Action sortOrderAction = getActionMap().get(ActionType.SORT_HOME_FURNITURE_BY_DESCENDING_ORDER);
    if (sortOrderAction.getValue(Action.NAME) != null) {
      sortMenu.addSeparator();
      JCheckBoxMenuItem sortOrderCheckBoxMenuItem = new JCheckBoxMenuItem();
      // Use a special model for sort order check box menu item that is selected depending on
      // home sort order property
      sortOrderCheckBoxMenuItem.setModel(new JToggleButton.ToggleButtonModel() {
          @Override
          public boolean isSelected() {
            return home.isFurnitureDescendingSorted();
          }
        });
      sortOrderCheckBoxMenuItem.setAction(new ResourceAction.MenuItemAction(sortOrderAction));
      sortMenu.add(sortOrderCheckBoxMenuItem);
    }

    updateFurnitureSortMenu(sortMenu, home);

    return sortMenu;
  }

  /**
   * Updates additional properties in furniture sort menu.
   */
  private void updateFurnitureSortMenu(JMenu sortMenu, final Home home) {
    // Remove existing menu items
    int lastRemovedMenuItem = -1;
    for (int i = sortMenu.getMenuComponentCount() - 1; i > 0; i--) {
      JComponent menuComponent = (JComponent)sortMenu.getMenuComponent(i);
      if (menuComponent instanceof JMenuItem) {
        // Items added without action (fork additions) aren't additional properties
        Action menuItemAction = ((JMenuItem)menuComponent).getAction();
        String actionPrefix = menuItemAction != null
            ? (String)menuItemAction.getValue(ResourceAction.RESOURCE_PREFIX) : null;
        if (actionPrefix != null && actionPrefix.startsWith(SORT_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX)) {
          sortMenu.remove(menuComponent);
          lastRemovedMenuItem = i;
        }
      }
    }

    List<ObjectProperty> furnitureAdditionalProperties = home.getFurnitureAdditionalProperties();
    if (furnitureAdditionalProperties.size() > 0) {
      if (lastRemovedMenuItem == -1) {
        sortMenu.add(new JPopupMenu.Separator(), sortMenu.getMenuComponentCount() - 2);
      }
      // Add radio button menu items to sub menu and make them share the same radio button group as the other menu items
      ButtonGroup sortButtonGroup = ((DefaultButtonModel)((AbstractButton)sortMenu.getMenuComponent(0)).getModel()).getGroup();
      for (final ObjectProperty property : furnitureAdditionalProperties) {
        if (property.isDisplayable()) {
          final JRadioButtonMenuItem sortMenuItem = new JRadioButtonMenuItem();
          // Use a special model for sort radio button menu item that is selected if
          // home is sorted on furnitureProperty criterion
          sortMenuItem.setModel(new JToggleButton.ToggleButtonModel() {
            @Override
            public boolean isSelected() {
              return property.getName().equals(home.getFurnitureSortedPropertyName());
            }
          });
          // Configure check box menu item action after setting its model to avoid losing its mnemonic
          sortMenuItem.setAction(new ResourceAction.MenuItemAction(
              getActionMap().get(SORT_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX + property.getName())));
          sortMenu.add(sortMenuItem, sortMenu.getMenuComponentCount() - 2);
          sortButtonGroup.add(sortMenuItem);
        }
      }
    } else {
      // Remove separator
      sortMenu.remove(sortMenu.getMenuComponentCount() - 3);
    }
  }

  /**
   * Adds to <code>actions</code> the action matching <code>actionType</code>.
   */
  private void addActionToMap(ActionType actionType,
                              Map<Object, Action> actions,
                              Object key) {
    Action action = getActionMap().get(actionType);
    if (action != null && action.getValue(Action.NAME) != null) {
      actions.put(key, action);
    }
  }

  /**
   * Returns furniture display property menu.
   */
  private JMenu createFurnitureDisplayPropertyMenu(final Home home, UserPreferences preferences) {
    // Create Furniture Display property submenu
    JMenu displayPropertyMenu = new JMenu(new ResourceAction.MenuItemAction(
        this.menuActionMap.get(MenuActionType.DISPLAY_HOME_FURNITURE_PROPERTY_MENU)));
    // Map displayProperty furniture properties to displayProperty actions
    Map<Object, Action> displayPropertyActions = new LinkedHashMap<Object, Action>();
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_CATALOG_ID,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.CATALOG_ID.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_NAME,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.NAME.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_DESCRIPTION,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.DESCRIPTION.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_CREATOR,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.CREATOR.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_LICENSE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.LICENSE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_WIDTH,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.WIDTH.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_DEPTH,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.DEPTH.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_HEIGHT,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.HEIGHT.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_X,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.X.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_Y,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.Y.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_ELEVATION,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.ELEVATION.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_ANGLE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.ANGLE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_LEVEL,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.LEVEL.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_MODEL_SIZE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.MODEL_SIZE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_VERTICES,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.VERTICES.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_COLOR,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.COLOR.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_TEXTURE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.TEXTURE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_MOVABLE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.MOVABLE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_DOOR_OR_WINDOW,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.DOOR_OR_WINDOW.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_VISIBLE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.VISIBLE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_PRICE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.PRICE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX_PERCENTAGE,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX_PERCENTAGE.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_VALUE_ADDED_TAX,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.VALUE_ADDED_TAX.name());
    addActionToMap(ActionType.DISPLAY_HOME_FURNITURE_PRICE_VALUE_ADDED_TAX_INCLUDED,
        displayPropertyActions, HomePieceOfFurniture.SortableProperty.PRICE_VALUE_ADDED_TAX_INCLUDED.name());

    // Add check box menu items to sub menu
    for (Map.Entry<Object, Action> entry : displayPropertyActions.entrySet()) {
      final Object furnitureProperty = entry.getKey();
      final Action displayPropertyAction = entry.getValue();
      final JCheckBoxMenuItem displayPropertyMenuItem = new JCheckBoxMenuItem();
      // Use a special model for displayProperty check box menu item that is selected if
      // home furniture visible properties contains furnitureProperty
      displayPropertyMenuItem.setModel(new JToggleButton.ToggleButtonModel() {
          @Override
          public boolean isSelected() {
            return home.getFurnitureVisiblePropertyNames().contains(furnitureProperty);
          }
        });

      // Configure check box menu item action after setting its model to avoid losing its mnemonic
      displayPropertyMenuItem.setAction(displayPropertyAction);

      if (displayPropertyAction instanceof ResourceAction) {
        displayPropertyMenuItem.setVisible(Boolean.TRUE.equals(displayPropertyAction.getValue(ResourceAction.VISIBLE)));
        // Add listener on action visibility to update menu item and furniture property visibility
        displayPropertyAction.addPropertyChangeListener(new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              if (ResourceAction.VISIBLE.equals(ev.getPropertyName())) {
                Boolean visible = (Boolean)ev.getNewValue();
                displayPropertyMenuItem.setVisible(visible);
                if (!visible
                    && home.getFurnitureVisiblePropertyNames().contains(furnitureProperty)) {
                  displayPropertyAction.actionPerformed(null);
                }
              }
            }
          });
      }

      displayPropertyMenu.add(displayPropertyMenuItem);
    }

    updateDisplayPropertyMenu(displayPropertyMenu, home);

    return displayPropertyMenu;
  }

  /**
   * Updates additional properties in display property menu.
   */
  private void updateDisplayPropertyMenu(JMenu displayPropertyMenu, final Home home) {
    // Remove existing menu items
    int lastRemovedMenuItem = -1;
    for (int i = displayPropertyMenu.getMenuComponentCount() - 1; i > 0; i--) {
      JComponent menuComponent = (JComponent)displayPropertyMenu.getMenuComponent(i);
      if (menuComponent instanceof JMenuItem) {
        // Items added without action (fork additions) aren't additional properties
        Action menuItemAction = ((JMenuItem)menuComponent).getAction();
        String actionPrefix = menuItemAction != null
            ? (String)menuItemAction.getValue(ResourceAction.RESOURCE_PREFIX) : null;
        if (actionPrefix != null && actionPrefix.startsWith(DISPLAY_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX)) {
          displayPropertyMenu.remove(menuComponent);
          lastRemovedMenuItem = i;
        }
      }
    }

    List<ObjectProperty> furnitureAdditionalProperties = home.getFurnitureAdditionalProperties();
    if (furnitureAdditionalProperties.size() > 0) {
      if (lastRemovedMenuItem == -1) {
        displayPropertyMenu.addSeparator();
      }
      // Add check box menuitems to sub menu
      for (final ObjectProperty property : furnitureAdditionalProperties) {
        if (property.isDisplayable()) {
          final JCheckBoxMenuItem displayPropertyMenuItem = new JCheckBoxMenuItem();
          // Use a special model for sort radio button menu item that is selected if
          // home is sorted on furnitureProperty criterion
          displayPropertyMenuItem.setModel(new JToggleButton.ToggleButtonModel() {
            @Override
            public boolean isSelected() {
              return home.getFurnitureVisiblePropertyNames().contains(property.getName());
            }
          });
          // Configure check box menu item action after setting its model to avoid losing its mnemonic
          displayPropertyMenuItem.setAction(
              getActionMap().get(DISPLAY_HOME_FURNITURE_ADDITIONAL_PROPERTY_ACTION_PREFIX + property.getName()));
          displayPropertyMenu.add(displayPropertyMenuItem);
        }
      }
    } else {
      // Remove separator
      displayPropertyMenu.remove(displayPropertyMenu.getMenuComponentCount() - 1);
    }
  }

  /**
   * Returns Lock / Unlock base plan menu item.
   */
  private JMenuItem createLockUnlockBasePlanMenuItem(final Home home,
                                                       final boolean popup) {
    ActionMap actionMap = getActionMap();
    final Action unlockBasePlanAction = actionMap.get(ActionType.UNLOCK_BASE_PLAN);
    final Action lockBasePlanAction = actionMap.get(ActionType.LOCK_BASE_PLAN);
    if (unlockBasePlanAction != null
        && unlockBasePlanAction.getValue(Action.NAME) != null
        && lockBasePlanAction.getValue(Action.NAME) != null) {
      final JMenuItem lockUnlockBasePlanMenuItem = new JMenuItem(
          createLockUnlockBasePlanAction(home, popup));
      // Add a listener to home on basePlanLocked property change to
      // switch action according to basePlanLocked change
      home.addPropertyChangeListener(Home.Property.BASE_PLAN_LOCKED,
          new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              lockUnlockBasePlanMenuItem.setAction(
                  createLockUnlockBasePlanAction(home, popup));
            }
          });
      return lockUnlockBasePlanMenuItem;
    } else {
      return null;
    }
  }

  /**
   * Returns the action active on Lock / Unlock base plan menu item.
   */
  private Action createLockUnlockBasePlanAction(Home home, boolean popup) {
    ActionType actionType = home.isBasePlanLocked()
        ? ActionType.UNLOCK_BASE_PLAN
        : ActionType.LOCK_BASE_PLAN;
    Action action = getActionMap().get(actionType);
    return popup
        ? new ResourceAction.PopupMenuItemAction(action)
        : new ResourceAction.MenuItemAction(action);
  }

  /**
   * Returns Lock / Unlock base plan button.
   */
  private JComponent createLockUnlockBasePlanButton(final Home home) {
    ActionMap actionMap = getActionMap();
    final Action unlockBasePlanAction = actionMap.get(ActionType.UNLOCK_BASE_PLAN);
    final Action lockBasePlanAction = actionMap.get(ActionType.LOCK_BASE_PLAN);
    if (unlockBasePlanAction != null
        && unlockBasePlanAction.getValue(Action.NAME) != null
        && lockBasePlanAction.getValue(Action.NAME) != null) {
      final JButton lockUnlockBasePlanButton = new JButton(
          new ResourceAction.ToolBarAction(home.isBasePlanLocked()
              ? unlockBasePlanAction
              : lockBasePlanAction));
      lockUnlockBasePlanButton.setBorderPainted(false);
      lockUnlockBasePlanButton.setContentAreaFilled(false);
      lockUnlockBasePlanButton.setFocusable(false);
      // Add a listener to home on basePlanLocked property change to
      // switch action according to basePlanLocked change
      home.addPropertyChangeListener(Home.Property.BASE_PLAN_LOCKED,
          new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              lockUnlockBasePlanButton.setAction(
                  new ResourceAction.ToolBarAction(home.isBasePlanLocked()
                      ? unlockBasePlanAction
                      : lockBasePlanAction));
            }
          });
      return lockUnlockBasePlanButton;
    } else {
      return null;
    }
  }

  /**
   * Returns Enable / Disable magnetism button.
   */
  private JComponent createEnableDisableMagnetismButton(final UserPreferences preferences) {
    ActionMap actionMap = getActionMap();
    final Action disableMagnetismAction = actionMap.get(ActionType.DISABLE_MAGNETISM);
    final Action enableMagnetismAction = actionMap.get(ActionType.ENABLE_MAGNETISM);
    if (disableMagnetismAction != null
        && disableMagnetismAction.getValue(Action.NAME) != null
        && enableMagnetismAction.getValue(Action.NAME) != null) {
      final JButton enableDisableMagnetismButton = new JButton(
          new ResourceAction.ToolBarAction(preferences.isMagnetismEnabled()
              ? disableMagnetismAction
              : enableMagnetismAction));
      // Add a listener to preferences on magnestismEnabled property change to
      // switch action according to magnestismEnabled change
      preferences.addPropertyChangeListener(UserPreferences.Property.MAGNETISM_ENABLED,
          new MagnetismChangeListener(this, enableDisableMagnetismButton));
      return enableDisableMagnetismButton;
    } else {
      return null;
    }
  }

  /**
   * Preferences property listener bound to this component with a weak reference to avoid
   * strong link between preferences and this component.
   */
  private static class MagnetismChangeListener implements PropertyChangeListener {
    private WeakReference<HomePane> homePane;
    private WeakReference<JButton>  enableDisableMagnetismButton;

    public MagnetismChangeListener(HomePane homePane, JButton enableDisableMagnetismButton) {
      this.enableDisableMagnetismButton = new WeakReference<JButton>(enableDisableMagnetismButton);
      this.homePane = new WeakReference<HomePane>(homePane);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from preferences
      HomePane homePane = this.homePane.get();
      JButton enableDisableMagnetismButton = this.enableDisableMagnetismButton.get();
      UserPreferences preferences = (UserPreferences)ev.getSource();
      UserPreferences.Property property = UserPreferences.Property.valueOf(ev.getPropertyName());
      if (homePane == null || enableDisableMagnetismButton == null) {
        preferences.removePropertyChangeListener(property, this);
      } else {
        enableDisableMagnetismButton.setAction(
            new ResourceAction.ToolBarAction(preferences.isMagnetismEnabled()
                ? homePane.getActionMap().get(ActionType.DISABLE_MAGNETISM)
                : homePane.getActionMap().get(ActionType.ENABLE_MAGNETISM)));
      }
    }
  }

  /**
   * Returns text style menu.
   */
  private JMenu createTextStyleMenu(final Home home,
                                    final UserPreferences preferences,
                                    boolean popup) {
    JMenu modifyTextStyleMenu = new JMenu(new ResourceAction.MenuItemAction(
        this.menuActionMap.get(MenuActionType.MODIFY_TEXT_STYLE)));

    addActionToMenu(ActionType.INCREASE_TEXT_SIZE, popup, modifyTextStyleMenu);
    addActionToMenu(ActionType.DECREASE_TEXT_SIZE, popup, modifyTextStyleMenu);
    modifyTextStyleMenu.addSeparator();
    addToggleActionToMenu(ActionType.TOGGLE_BOLD_STYLE, popup, false, modifyTextStyleMenu);
    addToggleActionToMenu(ActionType.TOGGLE_ITALIC_STYLE, popup, false, modifyTextStyleMenu);
    return modifyTextStyleMenu;
  }

  /**
   * Returns levels menu.
   */
  private JMenu createLevelsMenu(final Home home,
                                 final UserPreferences preferences) {
    JMenu levelsMenu = new JMenu(new ResourceAction.MenuItemAction(
        this.menuActionMap.get(MenuActionType.LEVELS_MENU)));

    addActionToMenu(ActionType.ADD_LEVEL, levelsMenu);
    addActionToMenu(ActionType.ADD_LEVEL_AT_SAME_ELEVATION, levelsMenu);
    JMenuItem makeLevelUnviewableViewableMenuItem = createMakeLevelUnviewableViewableMenuItem(home, false);
    if (makeLevelUnviewableViewableMenuItem != null) {
      levelsMenu.add(makeLevelUnviewableViewableMenuItem);
    }
    addActionToMenu(ActionType.MAKE_LEVEL_ONLY_VIEWABLE_ONE, levelsMenu);
    addActionToMenu(ActionType.MAKE_ALL_LEVELS_VIEWABLE, levelsMenu);
    addActionToMenu(ActionType.MODIFY_LEVEL, levelsMenu);
    addActionToMenu(ActionType.DELETE_LEVEL, levelsMenu);
    return levelsMenu;
  }

  /**
   * Creates a toggle button model that is selected when all the text of the
   * selected items in <code>home</code> use bold style.
   */
  private JToggleButton.ToggleButtonModel createBoldStyleToggleModel(final Home home,
                                                                     final UserPreferences preferences) {
    return new JToggleButton.ToggleButtonModel() {
      {
        home.addSelectionListener(new SelectionListener() {
          public void selectionChanged(SelectionEvent ev) {
            fireStateChanged();
          }
        });
      }

      @Override
      public boolean isSelected() {
        // Find if selected items are all bold or not
        Boolean selectionBoldStyle = null;
        for (Selectable item : home.getSelectedItems()) {
          Boolean bold;
          if (item instanceof Label) {
            bold = isItemTextBold(item, ((Label)item).getStyle());
          } else if (item instanceof HomePieceOfFurniture
              && ((HomePieceOfFurniture)item).isVisible()) {
            bold = isItemTextBold(item, ((HomePieceOfFurniture)item).getNameStyle());
          } else if (item instanceof Room) {
            Room room = (Room)item;
            bold = isItemTextBold(room, room.getNameStyle());
            if (bold != isItemTextBold(room, room.getAreaStyle())) {
              bold = null;
            }
          } else if (item instanceof DimensionLine) {
            bold = isItemTextBold(item, ((DimensionLine)item).getLengthStyle());
          } else {
            continue;
          }
          if (selectionBoldStyle == null) {
            selectionBoldStyle = bold;
          } else if (bold == null || !selectionBoldStyle.equals(bold)) {
            selectionBoldStyle = null;
            break;
          }
        }
        return selectionBoldStyle != null && selectionBoldStyle;
      }

      private boolean isItemTextBold(Selectable item, TextStyle textStyle) {
        if (textStyle == null) {
          textStyle = preferences.getDefaultTextStyle(item.getClass());
        }

        return textStyle.isBold();
      }
    };
  }

  /**
   * Creates a toggle button model that is selected when all the text of the
   * selected items in <code>home</code> use italic style.
   */
  private JToggleButton.ToggleButtonModel createItalicStyleToggleModel(final Home home,
                                                                       final UserPreferences preferences) {
    return new JToggleButton.ToggleButtonModel() {
      {
        home.addSelectionListener(new SelectionListener() {
          public void selectionChanged(SelectionEvent ev) {
            fireStateChanged();
          }
        });
      }

      @Override
      public boolean isSelected() {
        // Find if selected items are all italic or not
        Boolean selectionItalicStyle = null;
        for (Selectable item : home.getSelectedItems()) {
          Boolean italic;
          if (item instanceof Label) {
            italic = isItemTextItalic(item, ((Label)item).getStyle());
          } else if (item instanceof HomePieceOfFurniture
              && ((HomePieceOfFurniture)item).isVisible()) {
            italic = isItemTextItalic(item, ((HomePieceOfFurniture)item).getNameStyle());
          } else if (item instanceof Room) {
            Room room = (Room)item;
            italic = isItemTextItalic(room, room.getNameStyle());
            if (italic != isItemTextItalic(room, room.getAreaStyle())) {
              italic = null;
            }
          } else if (item instanceof DimensionLine) {
            italic = isItemTextItalic(item, ((DimensionLine)item).getLengthStyle());
          } else {
            continue;
          }
          if (selectionItalicStyle == null) {
            selectionItalicStyle = italic;
          } else if (italic == null || !selectionItalicStyle.equals(italic)) {
            selectionItalicStyle = null;
            break;
          }
        }
        return selectionItalicStyle != null && selectionItalicStyle;
      }

      private boolean isItemTextItalic(Selectable item, TextStyle textStyle) {
        if (textStyle == null) {
          textStyle = preferences.getDefaultTextStyle(item.getClass());
        }
        return textStyle.isItalic();
      }
    };
  }

  /**
   * Returns Import / Modify background image menu item.
   */
  private JMenuItem createImportModifyBackgroundImageMenuItem(final Home home,
                                                                final boolean popup) {
    ActionMap actionMap = getActionMap();
    Action importBackgroundImageAction = actionMap.get(ActionType.IMPORT_BACKGROUND_IMAGE);
    Action modifyBackgroundImageAction = actionMap.get(ActionType.MODIFY_BACKGROUND_IMAGE);
    if (importBackgroundImageAction != null
        && importBackgroundImageAction.getValue(Action.NAME) != null
        && modifyBackgroundImageAction.getValue(Action.NAME) != null) {
      final JMenuItem importModifyBackgroundImageMenuItem = new JMenuItem(
          createImportModifyBackgroundImageAction(home, popup));
      // Add a listener to home and levels on backgroundImage property change to
      // switch action according to backgroundImage change
      addBackgroundImageChangeListener(home, new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            importModifyBackgroundImageMenuItem.setAction(
                createImportModifyBackgroundImageAction(home, popup));
          }
        });
      return importModifyBackgroundImageMenuItem;
    } else {
      return null;
    }
  }

  /**
   * Adds to home and levels the given listener to follow background image changes.
   */
  private void addBackgroundImageChangeListener(final Home home, final PropertyChangeListener listener) {
    home.addPropertyChangeListener(Home.Property.BACKGROUND_IMAGE, listener);
    home.addPropertyChangeListener(Home.Property.SELECTED_LEVEL, listener);
    final PropertyChangeListener levelChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (Level.Property.BACKGROUND_IMAGE.name().equals(ev.getPropertyName())) {
            listener.propertyChange(ev);
          }
        }
      };
    for (Level level : this.home.getLevels()) {
      level.addPropertyChangeListener(levelChangeListener);
    }
    this.home.addLevelsListener(new CollectionListener<Level>() {
        public void collectionChanged(CollectionEvent<Level> ev) {
          switch (ev.getType()) {
            case ADD :
              ev.getItem().addPropertyChangeListener(levelChangeListener);
              break;
            case DELETE :
              ev.getItem().removePropertyChangeListener(levelChangeListener);
              break;
          }
        }
      });
  }

  /**
   * Returns the action active on Import / Modify menu item.
   */
  private Action createImportModifyBackgroundImageAction(Home home, boolean popup) {
    BackgroundImage backgroundImage = home.getSelectedLevel() != null
        ? home.getSelectedLevel().getBackgroundImage()
        : home.getBackgroundImage();
    ActionType backgroundImageActionType = backgroundImage == null
        ? ActionType.IMPORT_BACKGROUND_IMAGE
        : ActionType.MODIFY_BACKGROUND_IMAGE;
    Action backgroundImageAction = getActionMap().get(backgroundImageActionType);
    return popup
        ? new ResourceAction.PopupMenuItemAction(backgroundImageAction)
        : new ResourceAction.MenuItemAction(backgroundImageAction);
  }

  /**
   * Returns Hide / Show background image menu item.
   */
  private JMenuItem createHideShowBackgroundImageMenuItem(final Home home,
                                                          final boolean popup) {
    ActionMap actionMap = getActionMap();
    Action hideBackgroundImageAction = actionMap.get(ActionType.HIDE_BACKGROUND_IMAGE);
    Action showBackgroundImageAction = actionMap.get(ActionType.SHOW_BACKGROUND_IMAGE);
    if (hideBackgroundImageAction != null
        && hideBackgroundImageAction.getValue(Action.NAME) != null
        && showBackgroundImageAction.getValue(Action.NAME) != null) {
      final JMenuItem hideShowBackgroundImageMenuItem = new JMenuItem(
          createHideShowBackgroundImageAction(home, popup));
      // Add a listener to home and levels on backgroundImage property change to
      // switch action according to backgroundImage change
      addBackgroundImageChangeListener(home, new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            hideShowBackgroundImageMenuItem.setAction(
                createHideShowBackgroundImageAction(home, popup));
          }
        });
      return hideShowBackgroundImageMenuItem;
    } else {
      return null;
    }
  }

  /**
   * Returns the action active on Hide / Show menu item.
   */
  private Action createHideShowBackgroundImageAction(Home home, boolean popup) {
    BackgroundImage backgroundImage = home.getSelectedLevel() != null
        ? home.getSelectedLevel().getBackgroundImage()
        : home.getBackgroundImage();
    ActionType backgroundImageActionType = backgroundImage == null || backgroundImage.isVisible()
        ? ActionType.HIDE_BACKGROUND_IMAGE
        : ActionType.SHOW_BACKGROUND_IMAGE;
    Action backgroundImageAction = getActionMap().get(backgroundImageActionType);
    return popup
        ? new ResourceAction.PopupMenuItemAction(backgroundImageAction)
        : new ResourceAction.MenuItemAction(backgroundImageAction);
  }

  /**
   * Returns Make level unviewable / viewable menu item.
   */
  private JMenuItem createMakeLevelUnviewableViewableMenuItem(final Home home,
                                                              final boolean popup) {
    ActionMap actionMap = getActionMap();
    Action makeLevelUnviewableAction = actionMap.get(ActionType.MAKE_LEVEL_UNVIEWABLE);
    Action makeLevelViewableAction = actionMap.get(ActionType.MAKE_LEVEL_VIEWABLE);
    if (makeLevelUnviewableAction != null
        && makeLevelUnviewableAction.getValue(Action.NAME) != null
        && makeLevelViewableAction.getValue(Action.NAME) != null) {
      final JMenuItem makeLevelUnviewableViewableMenuItem = new JMenuItem(
          createMakeLevelUnviewableViewableAction(home, popup));
      // Add a listener to home and selected level on viewable property change to switch action
      final PropertyChangeListener viewabilityChangeListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            makeLevelUnviewableViewableMenuItem.setAction(
                createMakeLevelUnviewableViewableAction(home, popup));
          }
        };
      Level selectedLevel = home.getSelectedLevel();
      if (selectedLevel != null) {
        selectedLevel.addPropertyChangeListener(viewabilityChangeListener);
      }
      home.addPropertyChangeListener(Home.Property.SELECTED_LEVEL,
          new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              makeLevelUnviewableViewableMenuItem.setAction(
                  createMakeLevelUnviewableViewableAction(home, popup));
              if (ev.getOldValue() != null) {
                ((Level)ev.getOldValue()).removePropertyChangeListener(viewabilityChangeListener);
              }
              if (ev.getNewValue() != null) {
                ((Level)ev.getNewValue()).addPropertyChangeListener(viewabilityChangeListener);
              }
            }
          });
      return makeLevelUnviewableViewableMenuItem;
    } else {
      return null;
    }
  }

  /**
   * Returns the action active on Make level unviewable / viewable  menu item.
   */
  private Action createMakeLevelUnviewableViewableAction(Home home, boolean popup) {
    Level selectedLevel = home.getSelectedLevel();
    ActionType levelViewabilityActionType = selectedLevel == null || selectedLevel.isViewable()
        ? ActionType.MAKE_LEVEL_UNVIEWABLE
        : ActionType.MAKE_LEVEL_VIEWABLE;
    Action levelViewabilityAction = getActionMap().get(levelViewabilityActionType);
    return popup
        ? new ResourceAction.PopupMenuItemAction(levelViewabilityAction)
        : new ResourceAction.MenuItemAction(levelViewabilityAction);
  }

  /**
   * Returns Go to point of view menu.
   */
  private JMenu createGoToPointOfViewMenu(final Home home,
                                          UserPreferences preferences,
                                          final HomeController controller) {
    Action goToPointOfViewAction = this.menuActionMap.get(MenuActionType.GO_TO_POINT_OF_VIEW);
    if (goToPointOfViewAction.getValue(Action.NAME) != null) {
      final JMenu goToPointOfViewMenu = new JMenu(
          new ResourceAction.MenuItemAction(goToPointOfViewAction));
      updateGoToPointOfViewMenu(goToPointOfViewMenu, home, controller);
      home.addPropertyChangeListener(Home.Property.STORED_CAMERAS,
          new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              updateGoToPointOfViewMenu(goToPointOfViewMenu, home, controller);
            }
          });
      return goToPointOfViewMenu;
    } else {
      return null;
    }
  }

  /**
   * Updates Go to point of view menu items from the cameras stored in home.
   */
  private void updateGoToPointOfViewMenu(final JMenu goToPointOfViewMenu,
                                         Home home,
                                         final HomeController controller) {
    List<Camera> storedCameras = home.getStoredCameras();
    goToPointOfViewMenu.removeAll();
    if (storedCameras.isEmpty()) {
      goToPointOfViewMenu.setEnabled(false);
      goToPointOfViewMenu.add(new ResourceAction(preferences, HomePane.class, "NoStoredPointOfView", false));
    } else {
      goToPointOfViewMenu.setEnabled(true);
      for (final Camera camera : storedCameras) {
        goToPointOfViewMenu.add(
            new AbstractAction(camera.getName()) {
              public void actionPerformed(ActionEvent e) {
                controller.getHomeController3D().goToCamera(camera);
              }
            });
      }
      if (!OperatingSystem.isMacOSX()
          || !Boolean.getBoolean("apple.laf.useScreenMenuBar")) {
        // Add up and down arrows to let user scroll menu if too long
        final int menuItemHeight = goToPointOfViewMenu.getMenuComponent(0).getPreferredSize().height;
        final int fontSize = UIManager.getFont("MenuItem.font").getSize();
        final JLabel upLabel = new JLabel(new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
              // Draw a large up arrow
              Graphics2D g2d = (Graphics2D)g;
              g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
              g2d.setStroke(new BasicStroke(2));
              g2d.drawPolyline(new int [] {fontSize + 2, fontSize + (getIconWidth() - fontSize - 2) / 2, getIconWidth() - 4}, new int [] {fontSize, 6, fontSize}, 3);
            }

            public int getIconWidth() {
              return menuItemHeight * 3 / 2 + fontSize;
            }

            public int getIconHeight() {
              return menuItemHeight;
            }
          });
        upLabel.setVisible(false);

        final JLabel downLabel = new JLabel(new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
              // Draw a large down arrow
              Graphics2D g2d = (Graphics2D)g;
              g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
              g2d.setStroke(new BasicStroke(2));
              g2d.drawPolyline(new int [] {fontSize + 2, fontSize + (getIconWidth() - fontSize - 2) / 2, getIconWidth() - 4}, new int [] {6, fontSize, 6}, 3);
            }

            public int getIconWidth() {
              return menuItemHeight * 3 / 2 + fontSize;
            }

            public int getIconHeight() {
              return menuItemHeight;
            }
          });

        upLabel.addMouseListener(new MouseAdapter() {
            private Timer timer;

            @Override
            public void mouseEntered(MouseEvent ev) {
              this.timer = new Timer(100, new ActionListener() {
                  public void actionPerformed(ActionEvent ev) {
                    // Hide last visible menu item and show the first one before the visible ones
                    int i = goToPointOfViewMenu.getMenuComponentCount() - 1;
                    while (--i > 1
                           && !goToPointOfViewMenu.getMenuComponent(i).isVisible()) {
                    }
                    if (!goToPointOfViewMenu.getMenuComponent(1).isVisible()) {
                      if (!downLabel.isVisible()) {
                        downLabel.setVisible(true);
                        goToPointOfViewMenu.getMenuComponent(i--).setVisible(false);
                      }
                      goToPointOfViewMenu.getMenuComponent(i).setVisible(false);
                      int j = i;
                      while (--j > 1
                             && goToPointOfViewMenu.getMenuComponent(j).isVisible()) {
                      }
                      if (j > 0) {
                        goToPointOfViewMenu.getMenuComponent(j).setVisible(true);
                        if (j == 1) {
                          upLabel.setVisible(false);
                          goToPointOfViewMenu.getMenuComponent(i).setVisible(true);
                          ((JMenuItem)goToPointOfViewMenu.getMenuComponent(j)).setArmed(true);
                        }
                      }
                    }
                  }
                });
              this.timer.start();
            }

            @Override
            public void mouseExited(MouseEvent ev) {
              this.timer.stop();
              this.timer = null;
            }
          });
        downLabel.addMouseListener(new MouseAdapter() {
            private Timer timer;

            @Override
            public void mouseEntered(MouseEvent ev) {
              this.timer = new Timer(100, new ActionListener() {
                  public void actionPerformed(ActionEvent ev) {
                    // Hide first visible menu item and show the first one after the visible ones
                    int i = 0;
                    while (++i < goToPointOfViewMenu.getMenuComponentCount() - 1
                           && !goToPointOfViewMenu.getMenuComponent(i).isVisible()) {
                    }
                    if (!goToPointOfViewMenu.getMenuComponent(goToPointOfViewMenu.getMenuComponentCount() - 2).isVisible()) {
                      if (!upLabel.isVisible()) {
                        upLabel.setVisible(true);
                        goToPointOfViewMenu.getMenuComponent(i++).setVisible(false);
                      }
                      goToPointOfViewMenu.getMenuComponent(i).setVisible(false);
                      int j = i;
                      while (++j < goToPointOfViewMenu.getMenuComponentCount() - 1
                             && goToPointOfViewMenu.getMenuComponent(j).isVisible()) {
                      }
                      if (j < goToPointOfViewMenu.getMenuComponentCount() - 1) {
                        goToPointOfViewMenu.getMenuComponent(j).setVisible(true);
                        if (j == goToPointOfViewMenu.getMenuComponentCount() - 2) {
                          downLabel.setVisible(false);
                          goToPointOfViewMenu.getMenuComponent(i).setVisible(true);
                          ((JMenuItem)goToPointOfViewMenu.getMenuComponent(j)).setArmed(true);
                        }
                      }
                    }
                  }
                });
              this.timer.start();
            }

            @Override
            public void mouseExited(MouseEvent ev) {
              this.timer.stop();
              this.timer = null;
            }
          });

        EventQueue.invokeLater(new Runnable() {
            public void run() {
              Dimension screenSize = getToolkit().getScreenSize();
              GraphicsConfiguration configuration = getGraphicsConfiguration();
              Insets screenInsets = configuration != null
                  ? getToolkit().getScreenInsets(configuration)
                  : new Insets(0, 0, 0, 0);
              screenSize.height -= screenInsets.top + screenInsets.bottom;
              if (goToPointOfViewMenu.getMenuComponentCount() > screenSize.height / menuItemHeight) {
                goToPointOfViewMenu.add(upLabel, 0);
                goToPointOfViewMenu.add(downLabel);
                for (int i = screenSize.height / menuItemHeight; i < goToPointOfViewMenu.getMenuComponentCount() - 1; i++) {
                  goToPointOfViewMenu.getMenuComponent(i).setVisible(false);
                }
              }
            }
          });
      }
    }
  }

  /**
   * Returns Attach / Detach menu item for the 3D view.
   */
  private JMenuItem createAttachDetach3DViewMenuItem(final HomeController controller,
                                                     final boolean popup) {
    ActionMap actionMap = getActionMap();
    Action display3DViewInSeparateWindowAction = actionMap.get(ActionType.DETACH_3D_VIEW);
    Action display3DViewInMainWindowAction = actionMap.get(ActionType.ATTACH_3D_VIEW);
    if (display3DViewInSeparateWindowAction != null
        && display3DViewInSeparateWindowAction.getValue(Action.NAME) != null
        && display3DViewInMainWindowAction.getValue(Action.NAME) != null) {
      final JMenuItem attachDetach3DViewMenuItem = new JMenuItem(
          createAttachDetach3DViewAction(controller, popup));
      // Add a listener to 3D view to switch action when its parent changes
      JComponent view3D = (JComponent)controller.getHomeController3D().getView();
      view3D.addAncestorListener(new AncestorListener() {
          public void ancestorAdded(AncestorEvent ev) {
            attachDetach3DViewMenuItem.setAction(
                createAttachDetach3DViewAction(controller, popup));
          }

          public void ancestorRemoved(AncestorEvent ev) {
          }

          public void ancestorMoved(AncestorEvent ev) {
          }
        });
      return attachDetach3DViewMenuItem;
    } else {
      return null;
    }
  }

  /**
   * Returns the action Attach / Detach menu item.
   */
  private Action createAttachDetach3DViewAction(HomeController controller, boolean popup) {
    JRootPane view3DRootPane = SwingUtilities.getRootPane((JComponent)controller.getHomeController3D().getView());
    ActionType display3DViewActionType = view3DRootPane == this
        ? ActionType.DETACH_3D_VIEW
        : ActionType.ATTACH_3D_VIEW;
    Action attachmentAction = getActionMap().get(display3DViewActionType);
    return popup
        ? new ResourceAction.PopupMenuItemAction(attachmentAction)
        : new ResourceAction.MenuItemAction(attachmentAction);
  }

  /**
   * Updates <code>openRecentHomeMenu</code> from current recent homes in preferences.
   */
  protected void updateOpenRecentHomeMenu(JMenu openRecentHomeMenu,
                                          final HomeController controller) {
    openRecentHomeMenu.removeAll();
    for (final String homeName : controller.getRecentHomes()) {
      openRecentHomeMenu.add(
          new AbstractAction(controller.getContentManager().getPresentationName(
                  homeName, ContentManager.ContentType.SWEET_HOME_3D)) {
            public void actionPerformed(ActionEvent e) {
              controller.open(homeName);
            }
          });
    }
    if (openRecentHomeMenu.getMenuComponentCount() > 0) {
      openRecentHomeMenu.addSeparator();
    }
    addActionToMenu(ActionType.DELETE_RECENT_HOMES, openRecentHomeMenu);
  }

  // The standard views in the order of their menu, with their number: the key that shows
  // each one in the 3D view, at its place on a numeric keypad laid over the plan
  private static final String [] STANDARD_VIEW_NAMES = {"top", "south", "north", "east", "west",
                                                        "southEast", "southWest", "northEast", "northWest"};
  private static final int []    STANDARD_VIEW_DIRECTIONS = {5, 2, 8, 6, 4, 3, 1, 9, 7};

  /**
   * Returns the menu of the standard views of the home: from the top, its four sides and its four corners.
   */
  private JMenu createStandardViewsMenu() {
    JMenu standardViewsMenu = new JMenu(this.preferences.getLocalizedString(HomePane.class, "standardViews"));
    for (int i = 0; i < STANDARD_VIEW_NAMES.length; i++) {
      final int direction = STANDARD_VIEW_DIRECTIONS [i];
      standardViewsMenu.add(new JMenuItem(new AbstractAction(
          this.preferences.getLocalizedString(HomePane.class, "standardViews." + STANDARD_VIEW_NAMES [i])
          + "   [" + direction + "]") {
          public void actionPerformed(ActionEvent ev) {
            controller.getHomeController3D().viewFromStandardDirection(direction, false);
          }
        }));
      if (i == 0 || i == 4) {
        standardViewsMenu.addSeparator();
      }
    }
    return standardViewsMenu;
  }

  /**
   * Returns a button that shows a pad of nine buttons laid out as the plan: the one
   * at the bottom shows the building from the front, the one at the top left from its
   * back left corner, the one in the middle from the top.
   */
  private JButton createStandardViewsButton() {
    final JButton button = new JButton(this.preferences.getLocalizedString(HomePane.class, "standardViews.button"));
    button.setToolTipText(this.preferences.getLocalizedString(HomePane.class, "standardViews.button.tooltip"));
    button.setFocusable(false);
    button.setMargin(new Insets(2, 4, 2, 4));
    final JPopupMenu popup = new JPopupMenu();
    JPanel pad = new JPanel(new java.awt.GridLayout(3, 3, 2, 2));
    pad.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
    // The rows of a keypad from the top: 7 8 9, 4 5 6, 1 2 3
    for (final int direction : new int [] {7, 8, 9, 4, 5, 6, 1, 2, 3}) {
      String name = null;
      for (int i = 0; i < STANDARD_VIEW_DIRECTIONS.length; i++) {
        if (STANDARD_VIEW_DIRECTIONS [i] == direction) {
          name = STANDARD_VIEW_NAMES [i];
        }
      }
      JButton viewButton = new JButton(this.preferences.getLocalizedString(HomePane.class, "standardViews.short." + name));
      viewButton.setToolTipText(this.preferences.getLocalizedString(HomePane.class, "standardViews." + name)
          + " - " + this.preferences.getLocalizedString(HomePane.class, "standardViews.keyTip", direction));
      viewButton.setFocusable(false);
      viewButton.setMargin(new Insets(4, 6, 4, 6));
      viewButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            // Shift click looks from higher
            controller.getHomeController3D().viewFromStandardDirection(direction,
                (ev.getModifiers() & ActionEvent.SHIFT_MASK) != 0);
            popup.setVisible(false);
          }
        });
      pad.add(viewButton);
    }
    popup.add(pad);
    button.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          popup.show(button, 0, button.getHeight());
        }
      });
    return button;
  }

  /** The map shown in a corner of the 3D view during a virtual visit. */
  private VisitMinimap visitMinimap;
  /** The cross, the label and the key that change what the visitor looks at. */
  private VisitInteraction visitInteraction;

  /**
   * Returns a check box menu item that chooses if what a visit changed is put back when it ends, or if
   * the closed doors stop the visitor.
   */
  private JMenuItem createVisitInteractionMenuItem(String key, final boolean reset) {
    final javax.swing.JCheckBoxMenuItem menuItem = new javax.swing.JCheckBoxMenuItem(
        this.preferences.getLocalizedString(HomePane.class, key));
    menuItem.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (visitInteraction != null) {
            if (reset) {
              visitInteraction.setReset(menuItem.isSelected());
            } else {
              visitInteraction.setDoorsBlock(menuItem.isSelected());
            }
          }
        }
      });
    // Checked as the option is when the menu shows
    menuItem.addPropertyChangeListener("ancestor", new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (visitInteraction != null) {
            menuItem.setSelected(reset ? visitInteraction.isReset() : visitInteraction.isDoorsBlock());
          }
        }
      });
    return menuItem;
  }
  /** Whether the 3D view fills the screen, whether it was in a window of its own before, and the bounds of that window. */
  private boolean      fullScreenView3D;
  private boolean      fullScreenViewWasDetached;
  private Rectangle    fullScreenViewPreviousBounds;

  /**
   * Returns a menu item for the virtual visit: the 3D view on the whole screen (0), its map shown or
   * hidden (1), moved to the other corner (2) or drawn at its next size (3).
   */
  private JMenuItem createVisitMenuItem(String key, final int choice) {
    return new JMenuItem(new AbstractAction(this.preferences.getLocalizedString(HomePane.class, key)) {
        public void actionPerformed(ActionEvent ev) {
          if (choice == 0) {
            setFullScreenView3D(!fullScreenView3D);
          } else if (visitMinimap != null) {
            if (choice == 1) {
              visitMinimap.setOn(!visitMinimap.isOn());
              if (visitMinimap.isOn() && home.getCamera() != home.getObserverCamera()) {
                // The map shows where the visitor is: the visit starts
                controller.getHomeController3D().viewFromObserver();
              }
            } else if (choice == 2) {
              visitMinimap.cycleCorner();
            } else if (choice == 3) {
              visitMinimap.setSize(VisitMinimap.SIZES.get(
                  (VisitMinimap.SIZES.indexOf(visitMinimap.getSize()) + 1) % VisitMinimap.SIZES.size()));
            } else if (choice == 4) {
              visitMinimap.setRotated(!visitMinimap.isRotated());
            } else if (choice == 5) {
              visitMinimap.setFurnitureShown(!visitMinimap.isFurnitureShown());
            } else if (choice == 6) {
              visitMinimap.cycleOpacity();
            } else if (choice == 7) {
              visitMinimap.setInformationShown(!visitMinimap.isInformationShown());
            } else {
              View view3D = controller.getHomeController3D().getView();
              if (view3D instanceof JComponent) {
                showTransientMessage((JComponent)view3D, preferences.getLocalizedString(HomePane.class, "visitKeys.text"), 9000);
              }
            }
          }
        }
      });
  }

  /**
   * Returns <code>true</code> if the 3D view fills the screen.
   */
  public boolean isFullScreenView3D() {
    return this.fullScreenView3D;
  }

  /**
   * Shows the 3D view on the whole screen of the window of this home, without the frame of a window, or
   * brings it back where it was: in this window, or in a window of its own. The camera doesn't change.
   * Escape and F11 leave the full screen.
   */
  public void setFullScreenView3D(boolean fullScreen) {
    setFullScreenView3D(fullScreen, -1);
  }

  /**
   * Shows the 3D view on the whole of a screen, or brings it back where it was.
   * @param screen the number of the screen from 0, or -1 for the one of the window of this home
   */
  public void setFullScreenView3D(boolean fullScreen, int screen) {
    final View view = this.controller.getHomeController3D().getView();
    if (!(view instanceof JComponent) || fullScreen == this.fullScreenView3D) {
      return;
    }
    JComponent component = (JComponent)view;
    if (fullScreen) {
      Window mainWindow = SwingUtilities.getWindowAncestor(component);
      if (mainWindow == null || mainWindow.getGraphicsConfiguration() == null) {
        return;
      }
      Rectangle screenBounds = mainWindow.getGraphicsConfiguration().getBounds();
      try {
        GraphicsDevice [] devices = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        if (screen >= 0 && screen < devices.length) {
          screenBounds = devices [screen].getDefaultConfiguration().getBounds();
        }
      } catch (RuntimeException ex) {
        // The screen of the window
      }
      this.fullScreenViewWasDetached = Boolean.parseBoolean(this.home.getProperty(view.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY));
      // From now on, the window of the view doesn't record its place
      this.fullScreenView3D = true;
      if (!this.fullScreenViewWasDetached) {
        detachView(view);
      }
      Window window = SwingUtilities.getWindowAncestor(component);
      if (window == null || window == SwingUtilities.getWindowAncestor(this)) {
        this.fullScreenView3D = false;
        return;
      }
      this.fullScreenViewPreviousBounds = this.fullScreenViewWasDetached ? window.getBounds() : null;
      window.dispose();
      if (window instanceof java.awt.Dialog) {
        ((java.awt.Dialog)window).setUndecorated(true);
      } else if (window instanceof Frame) {
        ((Frame)window).setUndecorated(true);
      }
      window.setBounds(screenBounds);
      window.setVisible(true);
      if (window instanceof RootPaneContainer) {
        // Escape and F11 bring the view back
        JRootPane rootPane = ((RootPaneContainer)window).getRootPane();
        InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "leaveFullScreen3D");
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "leaveFullScreen3D");
        if (rootPane.getActionMap() != null) {
          rootPane.getActionMap().put("leaveFullScreen3D", new AbstractAction() {
              public void actionPerformed(ActionEvent ev) {
                setFullScreenView3D(false);
              }
            });
        }
      }
      component.requestFocusInWindow();
    } else {
      Window window = SwingUtilities.getWindowAncestor(component);
      if (window instanceof RootPaneContainer) {
        InputMap inputMap = ((RootPaneContainer)window).getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        inputMap.remove(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
        inputMap.remove(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
      }
      if (!this.fullScreenViewWasDetached) {
        this.fullScreenView3D = false;
        this.controller.attachView(view);
      } else if (window != null) {
        window.dispose();
        if (window instanceof java.awt.Dialog) {
          ((java.awt.Dialog)window).setUndecorated(false);
        } else if (window instanceof Frame) {
          ((Frame)window).setUndecorated(false);
        }
        if (this.fullScreenViewPreviousBounds != null) {
          window.setBounds(this.fullScreenViewPreviousBounds);
        }
        window.setVisible(true);
        this.fullScreenView3D = false;
      }
      this.fullScreenView3D = false;
      component.requestFocusInWindow();
    }
  }

  /**
   * Changes how the 3D view shows from the options of the <code>set_view</code> tool, and returns what it shows now.
   */
  private String setView3DOptions(Map<String, Object> options) {
    if (options.get("fullscreen") instanceof Boolean) {
      setFullScreenView3D(((Boolean)options.get("fullscreen")).booleanValue(),
          options.get("screen") instanceof Number ? ((Number)options.get("screen")).intValue() : -1);
    }
    if (this.visitMinimap != null && options.get("information") instanceof Boolean) {
      this.visitMinimap.setInformationShown(((Boolean)options.get("information")).booleanValue());
    }
    Object minimap = options.get("minimap");
    if (this.visitMinimap != null && minimap != null) {
      if (minimap instanceof Boolean) {
        this.visitMinimap.setOn(((Boolean)minimap).booleanValue());
      } else if (minimap instanceof Map) {
        Map<?, ?> minimapOptions = (Map<?, ?>)minimap;
        if (minimapOptions.get("corner") != null) {
          this.visitMinimap.setCorner(String.valueOf(minimapOptions.get("corner")));
        }
        if (minimapOptions.get("size") != null) {
          this.visitMinimap.setSize(String.valueOf(minimapOptions.get("size")));
        }
        if (minimapOptions.get("rotate") instanceof Boolean) {
          this.visitMinimap.setRotated(((Boolean)minimapOptions.get("rotate")).booleanValue());
        }
        if (minimapOptions.get("furniture") instanceof Boolean) {
          this.visitMinimap.setFurnitureShown(((Boolean)minimapOptions.get("furniture")).booleanValue());
        }
        if (minimapOptions.get("opacity") instanceof Number) {
          this.visitMinimap.setOpacity(((Number)minimapOptions.get("opacity")).floatValue());
        }
        if (minimapOptions.get("on") instanceof Boolean) {
          this.visitMinimap.setOn(((Boolean)minimapOptions.get("on")).booleanValue());
        }
      }
    }
    return describeView3DOptions();
  }

  private String describeView3DOptions() {
    return "3D view: " + (this.fullScreenView3D ? "full screen" : "in its window") + "; minimap of the virtual visit: "
        + (this.visitMinimap != null ? this.visitMinimap.describe() : "none")
        + (this.home.getCamera() == this.home.getObserverCamera() ? "" : " (it shows during a virtual visit, and the view is aerial now)");
  }

  /** Where the menu of the 3D view was shown, in that view. */
  private Point locatedScreenshotPoint;

  private JMenuItem createLocatedScreenshotMenuItem(String text, final boolean atClick) {
    return new JMenuItem(new AbstractAction(text) {
        public void actionPerformed(ActionEvent ev) {
          takeLocatedScreenshot(atClick ? locatedScreenshotPoint : null);
        }
      });
  }

  /**
   * Saves a picture of the 3D view with the place it was taken from: the camera, the level, and what is
   * drawn at its center and at <code>point</code>, in a PNG file and a JSON file beside the file of the home.
   * @param point a point of the 3D view, or <code>null</code>
   */
  private void takeLocatedScreenshot(Point point) {
    com.eteks.sweethome3d.viewcontroller.View view3D = this.controller.getHomeController3D().getView();
    if (!(view3D instanceof JComponent)) {
      return;
    }
    File folder = HomeScreenshots.getFolder(this.home);
    if (folder == null) {
      JOptionPane.showMessageDialog(this, this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.noFile"),
          this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.title"), JOptionPane.INFORMATION_MESSAGE);
      return;
    }
    // A few words of the user about what the picture shows
    String typedNote = null;
    if (getScreenshotOption(SCREENSHOT_NOTE_OPTION, false)) {
      typedNote = JOptionPane.showInputDialog(this, this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.note"),
          this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.title"), JOptionPane.QUESTION_MESSAGE);
      if (typedNote == null) {
        return;
      }
    }
    final String note = typedNote;
    JComponent component = (JComponent)view3D;
    int viewWidth = Math.max(160, component.getWidth());
    int viewHeight = Math.max(120, component.getHeight());
    // At the size of the view or at twice that size, 1920 or 3840 pixels wide at most
    boolean twice = getScreenshotOption(SCREENSHOT_TWICE_OPTION, false);
    float scale = Math.min(twice ? 2 : 1, (twice ? 3840f : 1920f) / viewWidth);
    int width = Math.round(viewWidth * scale);
    int height = Math.round(viewHeight * scale);
    List<int []> pixels = new ArrayList<int []>();
    pixels.add(new int [] {width / 2, height / 2});
    int [] clickedPixel = null;
    if (point != null) {
      clickedPixel = new int [] {Math.max(0, Math.min(width - 1, Math.round(point.x * scale))),
          Math.max(0, Math.min(height - 1, Math.round(point.y * scale)))};
      pixels.add(clickedPixel);
    }
    // The camera as it is now: the picture is drawn apart, while the user may go on moving
    final Camera camera = this.home.getCamera().clone();
    final boolean aerial = this.home.getCamera() == this.home.getTopCamera();
    com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose pose = new com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose(
        camera.getX(), camera.getY(), camera.getZ(), camera.getYaw(), camera.getPitch(), camera.getFieldOfView(), aerial);
    final HomeMCPHandler.Image3DRequest request = new HomeMCPHandler.Image3DRequest(width, height, HomeMCPHandler.Image3DRequest.OPENGL,
        false, false, false, pose, this.home.getSelectedLevel(), this.home.getEnvironment().isAllLevelsVisible(), 0);
    request.setIdentifiedPixels(pixels);
    final List<int []> identifiedPixels = pixels;
    final HomeComponent3D component3D = view3D instanceof HomeComponent3D ? (HomeComponent3D)view3D : null;
    // The picture shows no selection: the view of the home itself draws it when it can, without the items selected now
    final List<Selectable> selectedItems = new ArrayList<Selectable>(this.home.getSelectedItems());
    final boolean selectionEmptied = component3D != null && component3D.isOpenGLViewImageAvailable() && !selectedItems.isEmpty();
    if (selectionEmptied) {
      List<Selectable> emptySelection = Collections.emptyList();
      this.home.setSelectedItems(emptySelection);
    }
    final int pictureWidth = width;
    final int pictureHeight = height;
    final int [] clicked = clickedPixel;
    final File screenshotFolder = folder;
    final JComponent view = component;
    final Date date = new Date();
    // Told at once, as the picture is drawn apart and may take seconds: without it, the user asks again
    final javax.swing.JWindow progressNote = showLocatedScreenshotProgress(view);
    // What the view describes of its scene in this thread, for the other one to draw
    final Object [] preparedImage = {null};
    final Thread thread = new Thread("Sweet Home 3D located screenshot") {
        @Override
        public void run() {
          HomeMCPHandler.Image3D createdImage = null;
          final List<HomeComponent3D.DrawnItem> drawnItems = new ArrayList<HomeComponent3D.DrawnItem>();
          try {
            // The view on screen first: its scene is already in the graphics card,
            // where an other picture needs a copy of the whole home that takes seconds to build
            createdImage = preparedImage [0] != null
                ? createViewImage(component3D, preparedImage [0], pictureWidth, pictureHeight, identifiedPixels, drawnItems)
                : null;
            if (createdImage == null) {
              drawnItems.clear();
              createdImage = create3DImage(request);
            }
          } finally {
            final HomeMCPHandler.Image3D image = createdImage;
            EventQueue.invokeLater(new Runnable() {
                public void run() {
                  hideLocatedScreenshotProgress(view, progressNote);
                  if (selectionEmptied && home.getSelectedItems().isEmpty()) {
                    // Selected again, but what was deleted meanwhile
                    List<Selectable> items = new ArrayList<Selectable>(selectedItems);
                    items.retainAll(home.getSelectableViewableItems());
                    home.setSelectedItems(items);
                  }
                  if (image != null && !drawnItems.isEmpty()) {
                    List<HomeMCPHandler.IdentifiedItem> identifiedItems = new ArrayList<HomeMCPHandler.IdentifiedItem>();
                    for (HomeComponent3D.DrawnItem drawnItem : drawnItems) {
                      identifiedItems.add(createIdentifiedItem(home, drawnItem));
                    }
                    image.setIdentifiedItems(identifiedItems);
                  }
                  saveLocatedScreenshot(image, camera, aerial, pictureWidth, pictureHeight, clicked, screenshotFolder, view, date, note);
                }
              });
          }
        }
      };
    thread.setDaemon(true);
    // Started once the 3D view took the change of the selection into account
    EventQueue.invokeLater(new Runnable() {
        public void run() {
          if (component3D != null) {
            preparedImage [0] = component3D.prepareOpenGLViewImage(pictureWidth, pictureHeight);
          }
          thread.start();
        }
      });
  }

  /**
   * Returns the picture of the 3D view on screen drawn by its own OpenGL renderer, or <code>null</code>
   * if this view can't draw it. May be called from an other thread than the event dispatch thread.
   * @param preparedImage the scene of the view described in the event dispatch thread
   */
  private static HomeMCPHandler.Image3D createViewImage(HomeComponent3D component3D, Object preparedImage, int width, int height,
                                                        List<int []> pixels, List<HomeComponent3D.DrawnItem> drawnItems) {
    try {
      BufferedImage image = component3D.createOpenGLViewImage(preparedImage, width, height, pixels, drawnItems);
      if (image == null) {
        return null;
      }
      if (image.getType() != BufferedImage.TYPE_INT_RGB) {
        // No transparency in the pictures
        BufferedImage opaqueImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2D = opaqueImage.createGraphics();
        g2D.drawImage(image, 0, 0, null);
        g2D.dispose();
        image = opaqueImage;
      }
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(image, "png", out);
      return new HomeMCPHandler.Image3D(out.toByteArray(), null, "Drawn by the OpenGL renderer of the 3D view (antialiasing"
          + (component3D.isOpenGLViewImageWithShadows() ? ", shadows" : "")
          + (component3D.isOpenGLViewImageWithAmbientOcclusion() ? ", ambient occlusion" : "") + ")");
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    } catch (LinkageError ex) {
      return null;
    }
  }

  /** The count of located screenshots being drawn. */
  private int locatedScreenshotsInProgress;

  /**
   * Shows in the 3D view that a located screenshot is being taken: a wait cursor and a note that stay
   * until {@link #hideLocatedScreenshotProgress(JComponent, javax.swing.JWindow) hideLocatedScreenshotProgress}
   * is called.
   * @return the window of the note, or <code>null</code> if the view isn't on screen
   */
  javax.swing.JWindow showLocatedScreenshotProgress(JComponent view) {
    this.locatedScreenshotsInProgress++;
    view.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
    return showTransientMessage(view, this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.taking"), 0);
  }

  /**
   * Removes the note of a located screenshot, and the wait cursor once no other one is being taken.
   */
  void hideLocatedScreenshotProgress(JComponent view, javax.swing.JWindow progressNote) {
    if (progressNote != null) {
      progressNote.dispose();
    }
    if (--this.locatedScreenshotsInProgress <= 0) {
      this.locatedScreenshotsInProgress = 0;
      view.setCursor(null);
    }
  }

  /**
   * Saves the picture of a located screenshot with its description, and tells it in the 3D view.
   */
  private void saveLocatedScreenshot(HomeMCPHandler.Image3D image, Camera camera, boolean aerial, int width, int height,
                                     int [] clickedPixel, File folder, JComponent component, Date date, String note) {
    String title = this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.title");
    if (image == null || image.getImage() == null) {
      JOptionPane.showMessageDialog(this, image != null && image.getDescription() != null ? image.getDescription()
          : this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.error"), title, JOptionPane.ERROR_MESSAGE);
      return;
    }
    List<HomeMCPHandler.IdentifiedItem> identified = image.getIdentifiedItems();
    HomeMCPHandler.IdentifiedItem center = identified != null && identified.size() > 0 ? getHomeItem(identified.get(0)) : null;
    HomeMCPHandler.IdentifiedItem clicked = clickedPixel != null && identified != null && identified.size() > 1
        ? getHomeItem(identified.get(1)) : null;
    Map<String, Object> description = HomeScreenshots.describe(this.home, camera, aerial,
        this.controller != null ? this.controller.getVersion() : null, width, height,
        image.getDescription(), center, clicked, clickedPixel, note, date);
    try {
      byte [] picture = image.getImage();
      // The map of the visit in its corner, as on the screen
      boolean map = !aerial && this.visitMinimap != null && this.visitMinimap.isOn()
          && getScreenshotOption(SCREENSHOT_MINIMAP_OPTION, true);
      if (map) {
        picture = addScreenshotMinimap(picture, camera);
        description.put("minimap", Boolean.TRUE);
      }
      if (!"false".equals(this.home.getProperty(LOCATED_SCREENSHOT_STRIP_PROPERTY))
          && getScreenshotOption(SCREENSHOT_STRIP_OPTION, true)) {
        picture = addScreenshotStrip(picture, HomeScreenshots.getSummary(description), clickedPixel);
      }
      File file = HomeScreenshots.save(folder, picture, description);
      if (getScreenshotOption(SCREENSHOT_CLIPBOARD_OPTION, true)) {
        copyImageToClipboard(picture);
      }
      if (getScreenshotOption(SCREENSHOT_POINT_OF_VIEW_OPTION, false)) {
        // Among the points of view of the home, to come back there with one click
        Camera storedCamera = camera.clone();
        storedCamera.setName("Screenshot " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date));
        List<Camera> storedCameras = new ArrayList<Camera>(this.home.getStoredCameras());
        storedCameras.add(0, storedCamera);
        this.home.setStoredCameras(storedCameras);
      }
      updateScreenshotGlyphs();
      showTransientMessage(component, this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.saved", file.getPath()));
    } catch (IOException ex) {
      JOptionPane.showMessageDialog(this, this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.error")
          + "\n" + com.eteks.sweethome3d.tools.SavingAccess.describeFailure(ex, new File(folder, "screenshot.png")),
          title, JOptionPane.ERROR_MESSAGE);
    }
  }

  private static final String SCREENSHOT_STRIP_OPTION = "screenshotStrip";
  private static final String SCREENSHOT_TWICE_OPTION = "screenshotTwice";
  private static final String SCREENSHOT_CLIPBOARD_OPTION = "screenshotClipboard";
  private static final String SCREENSHOT_NOTE_OPTION = "screenshotNote";
  private static final String SCREENSHOT_POINT_OF_VIEW_OPTION = "screenshotPointOfView";
  private static final String SCREENSHOT_MINIMAP_OPTION = "screenshotMinimap";
  private static final String SCREENSHOT_GLYPHS_OPTION = "screenshotGlyphs";

  private static boolean getScreenshotOption(String option, boolean defaultValue) {
    // A system property first, for tests which mustn't depend on the choices of the user nor change the clipboard
    String property = System.getProperty("com.eteks.sweethome3d." + option);
    if (property != null) {
      return Boolean.parseBoolean(property);
    }
    try {
      return java.util.prefs.Preferences.userNodeForPackage(HomePane.class).getBoolean(option, defaultValue);
    } catch (RuntimeException ex) {
      return defaultValue;
    }
  }

  private static void setScreenshotOption(String option, boolean value) {
    try {
      java.util.prefs.Preferences.userNodeForPackage(HomePane.class).putBoolean(option, value);
    } catch (RuntimeException ex) {
      // Kept for nothing
    }
  }

  /**
   * Shows the options of the located screenshots: where they are saved, their size and what goes with them.
   */
  private void showLocatedScreenshotOptions() {
    File defaultFolder = this.home.getName() != null ? new File(this.home.getName() + ".screenshots") : null;
    File folder = HomeScreenshots.getFolder(this.home);
    final JTextField folderField = new JTextField(folder != null ? folder.getPath() : "", 34);
    JButton browseButton = new JButton(this.preferences.getLocalizedString(HomePane.class, "locatedScreenshotOptions.browse"));
    browseButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          javax.swing.JFileChooser chooser = new javax.swing.JFileChooser(folderField.getText());
          chooser.setFileSelectionMode(javax.swing.JFileChooser.DIRECTORIES_ONLY);
          if (chooser.showOpenDialog(HomePane.this) == javax.swing.JFileChooser.APPROVE_OPTION) {
            folderField.setText(chooser.getSelectedFile().getPath());
          }
        }
      });
    JPanel folderPanel = new JPanel(new java.awt.BorderLayout(5, 0));
    folderPanel.add(folderField, java.awt.BorderLayout.CENTER);
    folderPanel.add(browseButton, java.awt.BorderLayout.EAST);
    String [] keys = {SCREENSHOT_TWICE_OPTION, SCREENSHOT_STRIP_OPTION, SCREENSHOT_MINIMAP_OPTION, SCREENSHOT_NOTE_OPTION,
        SCREENSHOT_CLIPBOARD_OPTION, SCREENSHOT_POINT_OF_VIEW_OPTION, SCREENSHOT_GLYPHS_OPTION};
    boolean [] defaults = {false, true, true, false, true, false, false};
    javax.swing.JCheckBox [] boxes = new javax.swing.JCheckBox [keys.length];
    JPanel panel = new JPanel(new java.awt.GridLayout(0, 1, 0, 3));
    panel.add(new JLabel(this.preferences.getLocalizedString(HomePane.class, "locatedScreenshotOptions.folder")));
    panel.add(folderPanel);
    for (int i = 0; i < keys.length; i++) {
      boxes [i] = new javax.swing.JCheckBox(this.preferences.getLocalizedString(HomePane.class, "locatedScreenshotOptions." + keys [i]),
          getScreenshotOption(keys [i], defaults [i]));
      panel.add(boxes [i]);
    }
    if (JOptionPane.showConfirmDialog(this, panel, this.preferences.getLocalizedString(HomePane.class, "locatedScreenshot.title"),
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
      for (int i = 0; i < keys.length; i++) {
        setScreenshotOption(keys [i], boxes [i].isSelected());
      }
      String chosen = folderField.getText().trim();
      // The folder beside the file of the home isn't a choice to keep
      boolean custom = chosen.length() > 0 && new File(chosen).isAbsolute()
          && (defaultFolder == null || !new File(chosen).equals(defaultFolder));
      String current = this.home.getProperty(HomeScreenshots.FOLDER_PROPERTY);
      if (custom ? !chosen.equals(current) : current != null) {
        this.controller.setHomeProperty(HomeScreenshots.FOLDER_PROPERTY, custom ? chosen : null);
      }
      updateScreenshotGlyphs();
    }
  }

  /**
   * Shows in the plan where the located screenshots of the home were taken from, if the user asked for it.
   * A double click on one of these marks opens its picture.
   */
  private void updateScreenshotGlyphs() {
    View planView = this.controller.getPlanController().getView();
    if (!(planView instanceof PlanComponent)) {
      return;
    }
    final PlanComponent plan = (PlanComponent)planView;
    if (!getScreenshotOption(SCREENSHOT_GLYPHS_OPTION, false)) {
      plan.setOverlay(null);
      return;
    }
    final List<Map<String, Object>> screenshots = HomeScreenshots.list(this.home);
    plan.setOverlay(new PlanComponent.Overlay() {
        public void paint(Graphics2D g2D, Level level, float planScale) {
          g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
          for (Map<String, Object> screenshot : screenshots) {
            if (level != null && screenshot.get("level") != null && !level.getName().equals(screenshot.get("level"))) {
              continue;
            }
            com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose pose = HomeScreenshots.getPose(screenshot);
            if (pose != null) {
              // A camera: a body, and the direction it looked at
              float size = 9 / planScale;
              double directionX = -Math.sin(pose.getYaw());
              double directionY = Math.cos(pose.getYaw());
              g2D.setColor(new Color(0x2F6FE0));
              g2D.setStroke(new BasicStroke(2 / planScale));
              g2D.draw(new java.awt.geom.Line2D.Double(pose.getX(), pose.getY(),
                  pose.getX() + directionX * size * 2.2, pose.getY() + directionY * size * 2.2));
              g2D.fill(new java.awt.geom.Ellipse2D.Double(pose.getX() - size / 2, pose.getY() - size / 2, size, size));
              g2D.setColor(Color.WHITE);
              g2D.setStroke(new BasicStroke(1 / planScale));
              g2D.draw(new java.awt.geom.Ellipse2D.Double(pose.getX() - size / 2, pose.getY() - size / 2, size, size));
            }
          }
        }
      });
    if (!Boolean.TRUE.equals(plan.getClientProperty("screenshotGlyphsListener"))) {
      plan.putClientProperty("screenshotGlyphsListener", Boolean.TRUE);
      plan.addMouseListener(new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent ev) {
            if (ev.getClickCount() == 2 && getScreenshotOption(SCREENSHOT_GLYPHS_OPTION, false)) {
              float x = plan.convertXPixelToModel(ev.getX());
              float y = plan.convertYPixelToModel(ev.getY());
              float reach = 9 / plan.getScale();
              for (Map<String, Object> screenshot : HomeScreenshots.list(home)) {
                com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose pose = HomeScreenshots.getPose(screenshot);
                Level level = home.getSelectedLevel();
                if (pose != null && Math.hypot(pose.getX() - x, pose.getY() - y) <= reach
                    && (level == null || screenshot.get("level") == null || level.getName().equals(screenshot.get("level")))) {
                  try {
                    java.awt.Desktop.getDesktop().open(HomeScreenshots.getPictureFile(home, screenshot));
                  } catch (Exception ex) {
                    // No program opens pictures here
                  }
                  break;
                }
              }
            }
          }
        });
    }
  }

  private static void copyImageToClipboard(byte [] png) {
    try {
      final BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(png));
      Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.Transferable() {
          public java.awt.datatransfer.DataFlavor [] getTransferDataFlavors() {
            return new java.awt.datatransfer.DataFlavor [] {java.awt.datatransfer.DataFlavor.imageFlavor};
          }

          public boolean isDataFlavorSupported(java.awt.datatransfer.DataFlavor flavor) {
            return java.awt.datatransfer.DataFlavor.imageFlavor.equals(flavor);
          }

          public Object getTransferData(java.awt.datatransfer.DataFlavor flavor) throws java.awt.datatransfer.UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) {
              throw new java.awt.datatransfer.UnsupportedFlavorException(flavor);
            }
            return image;
          }
        }, null);
    } catch (IOException ex) {
      // The picture is in its file
    } catch (RuntimeException ex) {
      // No clipboard here
    }
  }

  /**
   * Returns a PNG picture of a virtual visit with the map of the visit drawn in its corner.
   */
  private byte [] addScreenshotMinimap(byte [] png, Camera camera) throws IOException {
    BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(png));
    if (image == null) {
      return png;
    }
    Rectangle bounds = VisitMinimap.getBounds(new Rectangle(0, 0, image.getWidth(), image.getHeight()),
        this.visitMinimap.getCorner(), this.visitMinimap.getSize());
    Graphics2D g2D = image.createGraphics();
    g2D.translate(bounds.x, bounds.y);
    VisitMinimap.paintMap(g2D, this.home, camera, bounds.width, this.visitMinimap.getSpan(),
        this.visitMinimap.isRotated(), this.visitMinimap.isFurnitureShown());
    g2D.dispose();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(image, "png", out);
    return out.toByteArray();
  }

  /** The property of a home set to <code>false</code> to save its screenshots without the strip that tells their place. */
  private static final String LOCATED_SCREENSHOT_STRIP_PROPERTY = "com.eteks.sweethome3d.screenshotStrip";

  /**
   * Returns what was identified in a picture of a copy of the home, with the item of this home it stands for.
   */
  private HomeMCPHandler.IdentifiedItem getHomeItem(HomeMCPHandler.IdentifiedItem identified) {
    Object item = identified.getItem();
    String id = item != null ? HomeItemIds.getId(item) : null;
    Object homeItem = id != null ? HomeItemIds.find(this.home, id) : null;
    return homeItem == null || homeItem == item ? identified
        : new HomeMCPHandler.IdentifiedItem(identified.getX(), identified.getY(), homeItem, identified.getPieceName(),
            identified.getMaterialName(), identified.getPoint(), identified.getDistance());
  }

  /**
   * Returns a PNG picture with a strip of text under it, and a mark at a pixel.
   */
  private static byte [] addScreenshotStrip(byte [] png, String text, int [] markedPixel) throws IOException {
    BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(png));
    if (image == null) {
      return png;
    }
    int stripHeight = 20;
    BufferedImage picture = new BufferedImage(image.getWidth(), image.getHeight() + stripHeight, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = picture.createGraphics();
    g2D.drawImage(image, 0, 0, null);
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    if (markedPixel != null) {
      // A ring around the pixel, which stays as it is
      g2D.setColor(Color.BLACK);
      g2D.setStroke(new BasicStroke(3));
      g2D.drawOval(markedPixel [0] - 9, markedPixel [1] - 9, 18, 18);
      g2D.setColor(Color.YELLOW);
      g2D.setStroke(new BasicStroke(1.5f));
      g2D.drawOval(markedPixel [0] - 9, markedPixel [1] - 9, 18, 18);
    }
    g2D.setColor(new Color(0x202020));
    g2D.fillRect(0, image.getHeight(), image.getWidth(), stripHeight);
    g2D.setColor(Color.WHITE);
    Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    // Smaller letters for a text wider than the picture
    while (font.getSize() > 8 && g2D.getFontMetrics(font).stringWidth(text) > image.getWidth() - 8) {
      font = font.deriveFont(font.getSize() - 1f);
    }
    g2D.setFont(font);
    g2D.drawString(text, 4, image.getHeight() + 14);
    g2D.dispose();
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ImageIO.write(picture, "png", out);
    return out.toByteArray();
  }

  /**
   * Shows a message for a few seconds at the bottom of a component, without taking the focus.
   */
  private static void showTransientMessage(JComponent component, String message) {
    showTransientMessage(component, message, 3500);
  }

  /**
   * Shows a note at the bottom of <code>component</code> during <code>duration</code> milliseconds,
   * or until the returned window is disposed if <code>duration</code> is 0.
   */
  private static javax.swing.JWindow showTransientMessage(JComponent component, String message, int duration) {
    if (!component.isShowing()) {
      return null;
    }
    final javax.swing.JWindow window = new javax.swing.JWindow(SwingUtilities.getWindowAncestor(component));
    JLabel label = new JLabel(message);
    label.setOpaque(true);
    label.setBackground(new Color(0x202020));
    label.setForeground(Color.WHITE);
    label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
    window.getContentPane().add(label);
    window.setFocusableWindowState(false);
    window.pack();
    Point location = component.getLocationOnScreen();
    window.setLocation(location.x + 8, location.y + component.getHeight() - window.getHeight() - 8);
    window.setVisible(true);
    if (duration > 0) {
      Timer timer = new Timer(duration, new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            window.dispose();
          }
        });
      timer.setRepeats(false);
      timer.start();
    }
    return window;
  }

  private JMenuItem createZoom3DMenuItem(String text, final int steps) {
    return new JMenuItem(new AbstractAction(text) {
        public void actionPerformed(ActionEvent ev) {
          if (steps == 0) {
            controller.getHomeController3D().zoomCameraToFit();
          } else {
            controller.getHomeController3D().zoomCamera(steps);
          }
        }
      });
  }

  /**
   * Returns a button that zooms the 3D view of <code>steps</code> each time
   * it's clicked and as long as it's kept pressed, or shows the whole home
   * if <code>steps</code> is 0.
   */
  private JButton createZoom3DButton(String text, String toolTip, final int steps) {
    final JButton button = new JButton(text);
    button.setToolTipText(toolTip);
    button.setFocusable(false);
    button.setMargin(new Insets(2, 4, 2, 4));
    final ActionListener zoomListener = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (steps == 0) {
            controller.getHomeController3D().zoomCameraToFit();
          } else {
            controller.getHomeController3D().zoomCamera(steps);
          }
        }
      };
    if (steps == 0) {
      button.addActionListener(zoomListener);
    } else {
      // Zooms at once when pressed, then repeatedly while the button is kept pressed
      final javax.swing.Timer repeatTimer = new javax.swing.Timer(60, zoomListener);
      repeatTimer.setInitialDelay(350);
      button.addMouseListener(new MouseAdapter() {
          @Override
          public void mousePressed(MouseEvent ev) {
            if (button.isEnabled() && SwingUtilities.isLeftMouseButton(ev)) {
              zoomListener.actionPerformed(null);
              repeatTimer.restart();
            }
          }

          @Override
          public void mouseReleased(MouseEvent ev) {
            repeatTimer.stop();
          }

          @Override
          public void mouseExited(MouseEvent ev) {
            repeatTimer.stop();
          }
        });
    }
    return button;
  }

  /**
   * Returns the tool bar displayed in this pane.
   */
  private JToolBar createToolBar(Home home, UserPreferences preferences) {
    final JToolBar toolBar = new UnfocusableToolBar();
    addActionToToolBar(ActionType.NEW_HOME, toolBar);
    addActionToToolBar(ActionType.OPEN, toolBar);
    addActionToToolBar(ActionType.SAVE, toolBar);
    if (!OperatingSystem.isMacOSX()) {
      addActionToToolBar(ActionType.PREFERENCES, toolBar);
    }
    toolBar.addSeparator();

    int previousCount = toolBar.getComponentCount();
    addActionToToolBar(ActionType.UNDO, toolBar);
    addActionToToolBar(ActionType.REDO, toolBar);
    if (previousCount != toolBar.getComponentCount()) {
      toolBar.add(Box.createRigidArea(new Dimension(2, 2)));
    }
    addActionToToolBar(ActionType.CUT, toolBar);
    addActionToToolBar(ActionType.COPY, toolBar);
    addActionToToolBar(ActionType.PASTE, toolBar);
    toolBar.addSeparator();

    addActionToToolBar(ActionType.ADD_HOME_FURNITURE, toolBar);
    toolBar.addSeparator();

    previousCount = toolBar.getComponentCount();
    addToggleActionToToolBar(ActionType.SELECT, toolBar);
    addToggleActionToToolBar(ActionType.PAN, toolBar);
    addToggleActionToToolBar(ActionType.CREATE_WALLS, toolBar);
    addToggleActionToToolBar(ActionType.CREATE_ROOMS, toolBar);
    addToggleActionToToolBar(ActionType.CREATE_POLYLINES, toolBar);
    addToggleActionToToolBar(ActionType.CREATE_DIMENSION_LINES, toolBar);
    addToggleActionToToolBar(ActionType.CREATE_LABELS, toolBar);
    if (previousCount != toolBar.getComponentCount()) {
      toolBar.add(Box.createRigidArea(new Dimension(2, 2)));
      previousCount = toolBar.getComponentCount();
    }

    addActionToToolBar(ActionType.INCREASE_TEXT_SIZE, toolBar);
    addActionToToolBar(ActionType.DECREASE_TEXT_SIZE, toolBar);
    addToggleActionToToolBar(ActionType.TOGGLE_BOLD_STYLE, toolBar);
    addToggleActionToToolBar(ActionType.TOGGLE_ITALIC_STYLE, toolBar);
    if (previousCount != toolBar.getComponentCount()) {
      toolBar.add(Box.createRigidArea(new Dimension(2, 2)));
    }

    addActionToToolBar(ActionType.ZOOM_IN, toolBar);
    addActionToToolBar(ActionType.ZOOM_OUT, toolBar);
    // Zoom of the 3D view
    if (this.controller.getHomeController3D().getView() != null) {
      toolBar.add(Box.createRigidArea(new Dimension(2, 2)));
      toolBar.add(createZoom3DButton("3D +", preferences.getLocalizedString(HomePane.class, "zoomIn3D.tooltip"), 1));
      toolBar.add(createZoom3DButton("3D \u2212", preferences.getLocalizedString(HomePane.class, "zoomOut3D.tooltip"), -1));
      toolBar.add(createZoom3DButton("3D fit", preferences.getLocalizedString(HomePane.class, "zoomToFit3D.tooltip"), 0));
      toolBar.add(createStandardViewsButton());
      JButton locatedScreenshotButton = new JButton("3D \u25CE");
      locatedScreenshotButton.setToolTipText(preferences.getLocalizedString(HomePane.class, "locatedScreenshot.tooltip"));
      locatedScreenshotButton.setFocusable(false);
      locatedScreenshotButton.setMargin(new Insets(2, 4, 2, 4));
      locatedScreenshotButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            takeLocatedScreenshot(null);
          }
        });
      toolBar.add(locatedScreenshotButton);
      toolBar.add(Box.createRigidArea(new Dimension(2, 2)));
    }

    if (!OperatingSystem.isMacOSX() || getToolkit().getScreenSize().width >= 1024) {
      JComponent enableDisableMagnetismButton = createEnableDisableMagnetismButton(preferences);
      if (enableDisableMagnetismButton != null) {
        toolBar.add(Box.createRigidArea(new Dimension(2, 2)));
        toolBar.add(enableDisableMagnetismButton);
      }
    }

    toolBar.addSeparator();
    addActionToToolBar(ActionType.CREATE_PHOTO, toolBar);
    addActionToToolBar(ActionType.CREATE_VIDEO, toolBar);
    toolBar.addSeparator();

    // Add plugin actions buttons
    boolean pluginActionsAdded = false;
    for (Action pluginAction : this.pluginActions) {
      if (Boolean.TRUE.equals(pluginAction.getValue(PluginAction.Property.TOOL_BAR.name()))) {
        addActionToToolBar(new ResourceAction.ToolBarAction(pluginAction), toolBar);
        pluginActionsAdded = true;
      }
    }
    if (pluginActionsAdded) {
      toolBar.addSeparator();
    }

    addActionToToolBar(ActionType.HELP, toolBar);

    // Remove useless separators
    for (int i = toolBar.getComponentCount() - 1; i > 0; i--) {
      Component child = toolBar.getComponent(i);
      if (child instanceof JSeparator
          && (i == toolBar.getComponentCount() - 1
              || i > 0 && toolBar.getComponent(i - 1) instanceof JSeparator)) {
        toolBar.remove(i);
      }
    }

    if (OperatingSystem.isMacOSXLeopardOrSuperior() && OperatingSystem.isJavaVersionBetween("1.7", "1.7.0_40")) {
      // Reduce tool bar height to balance segmented buttons with higher insets
      toolBar.setPreferredSize(new Dimension(0, toolBar.getPreferredSize().height - 4));
    }

    return toolBar;
  }

  /**
   * Adds to tool bar the button matching the given <code>actionType</code>
   * and returns <code>true</code> if it was added.
   */
  private void addToggleActionToToolBar(ActionType actionType,
                                        JToolBar toolBar) {
    Action action = getActionMap().get(actionType);
    if (action!= null && action.getValue(Action.NAME) != null) {
      Action toolBarAction = new ResourceAction.ToolBarAction(action);
      JToggleButton toggleButton;
      if (OperatingSystem.isMacOSXLeopardOrSuperior() && OperatingSystem.isJavaVersionBetween("1.7", "1.7.0_40")) {
        // Use higher insets to ensure the top and bottom of segmented buttons are correctly drawn
        toggleButton = new JToggleButton(toolBarAction) {
            @Override
            public Insets getInsets() {
              Insets insets = super.getInsets();
              insets.top += 3;
              insets.bottom += 3;
              return insets;
            }
          };
      } else {
        toggleButton = new JToggleButton(toolBarAction);
      }
      toggleButton.setModel((JToggleButton.ToggleButtonModel)action.getValue(ResourceAction.TOGGLE_BUTTON_MODEL));
      toolBar.add(toggleButton);
    }
  }

  /**
   * Adds to tool bar the button matching the given <code>actionType</code>.
   */
  private void addActionToToolBar(ActionType actionType,
                                  JToolBar toolBar) {
    Action action = getActionMap().get(actionType);
    if (action!= null && action.getValue(Action.NAME) != null) {
      addActionToToolBar(new ResourceAction.ToolBarAction(action), toolBar);
    }
  }

  /**
   * Adds to tool bar the button matching the given <code>action</code>.
   */
  private void addActionToToolBar(Action action,
                                  JToolBar toolBar) {
    if (OperatingSystem.isMacOSXLeopardOrSuperior() && OperatingSystem.isJavaVersionBetween("1.7", "1.7.0_40")) {
      // Add a button with higher insets to ensure the top and bottom of segmented buttons are correctly drawn
      toolBar.add(new JButton(new ResourceAction.ToolBarAction(action)) {
          @Override
          public Insets getInsets() {
            Insets insets = super.getInsets();
            insets.top += 3;
            insets.bottom += 3;
            return insets;
          }
        });
    } else {
      toolBar.add(new JButton(new ResourceAction.ToolBarAction(action)));
    }
  }

  /**
   * Enables or disables the action matching <code>actionType</code>.
   */
  public void setEnabled(ActionType actionType,
                         boolean enabled) {
    Action action = getActionMap().get(actionType);
    if (action != null) {
      action.setEnabled(enabled);
    }
  }

  /**
   * Enables or disables the action matching <code>actionKey</code>.
   */
  public void setActionEnabled(String actionKey,
                               boolean enabled) {
    Action action = getActionMap().get(actionKey);
    if (action != null) {
      action.setEnabled(enabled);
    }
  }

  /**
   * Sets the <code>NAME</code> and <code>SHORT_DESCRIPTION</code> properties value
   * of undo and redo actions. If a parameter is null,
   * the properties will be reset to their initial values.
   */
  public void setUndoRedoName(String undoText, String redoText) {
    setNameAndShortDescription(ActionType.UNDO, undoText);
    setNameAndShortDescription(ActionType.REDO, redoText);
  }

  /**
   * Sets the <code>NAME</code> and <code>SHORT_DESCRIPTION</code> properties value
   * matching <code>actionType</code>. If <code>name</code> is null,
   * the properties will be reset to their initial values.
   */
  private void setNameAndShortDescription(ActionType actionType, String name) {
    Action action = getActionMap().get(actionType);
    if (action != null) {
      if (name == null) {
        name = (String)action.getValue(Action.DEFAULT);
      }
      action.putValue(Action.NAME, name);
      action.putValue(Action.SHORT_DESCRIPTION, name);
    }
  }

  /**
   * Enables or disables transfer between components.
   */
  public void setTransferEnabled(boolean enabled) {
    boolean dragAndDropWithTransferHandlerSupported;
    try {
      // Don't use transfer handlers for drag and drop with Plugin2 under Mac OS X or when in an unsigned applet
      dragAndDropWithTransferHandlerSupported = !Boolean.getBoolean("com.eteks.sweethome3d.dragAndDropWithoutTransferHandler");
    } catch (AccessControlException ex) {
      dragAndDropWithTransferHandlerSupported = false;
    }

    JComponent catalogView = (JComponent)this.controller.getFurnitureCatalogController().getView();
    JComponent furnitureView = (JComponent)this.controller.getFurnitureController().getView();
    JComponent planView = (JComponent)this.controller.getPlanController().getView();
    JComponent view3D = (JComponent)this.controller.getHomeController3D().getView();
    if (enabled) {
      if (catalogView != null) {
        catalogView.setTransferHandler(this.catalogTransferHandler);
      }
      if (furnitureView != null) {
        furnitureView.setTransferHandler(this.furnitureTransferHandler);
        if (furnitureView instanceof Scrollable) {
          ((JViewport)furnitureView.getParent()).setTransferHandler(this.furnitureTransferHandler);
        }
      }
      if (planView != null) {
        planView.setTransferHandler(this.planTransferHandler);
      }
      if (view3D != null && this.preferences.isEditingIn3DViewEnabled()) {
        view3D.setTransferHandler(this.view3DTransferHandler);
      }
      if (!dragAndDropWithTransferHandlerSupported) {
        if (catalogView != null) {
          // Check if furniture catalog is handled by a subcomponent
          List<JViewport> viewports = SwingTools.findChildren(catalogView, JViewport.class);
          JComponent catalogComponent;
          if (viewports.size() > 0) {
            catalogComponent = (JComponent)viewports.get(0).getView();
          } else {
            catalogComponent = catalogView;
          }
          if (this.furnitureCatalogDragAndDropListener == null) {
            this.furnitureCatalogDragAndDropListener = createFurnitureCatalogMouseListener();
          }
          catalogComponent.addMouseListener(this.furnitureCatalogDragAndDropListener);
          catalogComponent.addMouseMotionListener(this.furnitureCatalogDragAndDropListener);
        }
      }
    } else {
      if (catalogView != null) {
        catalogView.setTransferHandler(null);
      }
      if (furnitureView != null) {
        furnitureView.setTransferHandler(null);
        if (furnitureView instanceof Scrollable) {
          ((JViewport)furnitureView.getParent()).setTransferHandler(null);
        }
      }
      if (planView != null) {
        planView.setTransferHandler(null);
      }
      if (view3D != null ) {
        view3D.setTransferHandler(null);
      }
      if (!dragAndDropWithTransferHandlerSupported) {
        if (catalogView != null) {
          List<JViewport> viewports = SwingTools.findChildren(catalogView, JViewport.class);
          JComponent catalogComponent;
          if (viewports.size() > 0) {
            catalogComponent = (JComponent)viewports.get(0).getView();
          } else {
            catalogComponent = catalogView;
          }
          catalogComponent.removeMouseListener(this.furnitureCatalogDragAndDropListener);
          catalogComponent.removeMouseMotionListener(this.furnitureCatalogDragAndDropListener);
        }
      }
    }
    this.transferHandlerEnabled = enabled;
  }

  /**
   * Returns a mouse listener for catalog that acts as catalog view, furniture view and plan transfer handlers
   * for drag and drop operations.
   */
  private MouseInputAdapter createFurnitureCatalogMouseListener() {
    return new MouseInputAdapter() {
        private CatalogPieceOfFurniture selectedPiece;
        private TransferHandler         transferHandler;
        private boolean                 autoscrolls;
        private Cursor                  previousCursor;
        private View                    previousView;
        private boolean                 escaped;

        {
          getActionMap().put("EscapeDragFromFurnitureCatalog", new AbstractAction() {
              public void actionPerformed(ActionEvent ev) {
                if (!escaped) {
                  if (previousView != null) {
                    if (previousView == controller.getPlanController().getView()) {
                      controller.getPlanController().stopDraggedItems();
                    }
                    if (previousCursor != null) {
                      JComponent component = (JComponent)previousView;
                      component.setCursor(previousCursor);
                      if (component.getParent() instanceof JViewport) {
                        component.getParent().setCursor(previousCursor);
                      }
                    }
                  }
                  escaped = true;
                }
              }
            });
        }

        @Override
        public void mousePressed(MouseEvent ev) {
          if (SwingUtilities.isLeftMouseButton(ev)) {
            List<CatalogPieceOfFurniture> selectedFurniture = controller.getFurnitureCatalogController().getSelectedFurniture();
            if (selectedFurniture.size() > 0) {
              JComponent source = (JComponent)ev.getSource();
              this.transferHandler = source.getTransferHandler();
              source.setTransferHandler(null);
              this.autoscrolls = source.getAutoscrolls();
              source.setAutoscrolls(false);
              this.selectedPiece = selectedFurniture.get(0);
              this.previousCursor = null;
              this.previousView = null;
              this.escaped = false;
              InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
              inputMap.put(KeyStroke.getKeyStroke("ESCAPE"), "EscapeDragFromFurnitureCatalog");
              setInputMap(WHEN_IN_FOCUSED_WINDOW, inputMap);
            }
          }
        }

        @Override
        public void mouseDragged(MouseEvent ev) {
          if (SwingUtilities.isLeftMouseButton(ev)
              && this.selectedPiece != null) {
            // Force selection again
            List<CatalogPieceOfFurniture> emptyList = Collections.emptyList();
            controller.getFurnitureCatalogController().setSelectedFurniture(emptyList);
            controller.getFurnitureCatalogController().setSelectedFurniture(Arrays.asList(new CatalogPieceOfFurniture [] {this.selectedPiece}));

            Level selectedLevel = home.getSelectedLevel();
            if (selectedLevel == null || selectedLevel.isViewable()) {
              List<Selectable> transferredFurniture = Arrays.asList(
                  new Selectable [] {controller.getFurnitureController().createHomePieceOfFurniture(this.selectedPiece)});
              View view;
              float [] pointInView = getPointInPlanView(ev, transferredFurniture);
              if (pointInView != null) {
                view = controller.getPlanController().getView();
              } else {
                view = controller.getFurnitureController().getView();
                pointInView = getPointInFurnitureView(ev);
              }

              if (this.previousView != view) {
                if (this.previousView != null) {
                  if (this.previousView == controller.getPlanController().getView()
                      && !this.escaped) {
                    controller.getPlanController().stopDraggedItems();
                  }
                  JComponent component = (JComponent)this.previousView;
                  component.setCursor(this.previousCursor);
                  if (component.getParent() instanceof JViewport) {
                    component.setCursor(this.previousCursor);
                  }
                  this.previousCursor = null;
                  this.previousView = null;
                }
                if (view != null) {
                  JComponent component = (JComponent)view;
                  this.previousCursor = component.getCursor();
                  this.previousView = view;
                  if (!escaped) {
                    component.setCursor(DragSource.DefaultCopyDrop);
                    if (component.getParent() instanceof JViewport) {
                      ((JViewport)component.getParent()).setCursor(DragSource.DefaultCopyDrop);
                    }
                    if (view == controller.getPlanController().getView()) {
                      controller.getPlanController().startDraggedItems(transferredFurniture, pointInView [0], pointInView [1]);
                    }
                  }
                }
              } else if (pointInView != null) {
                controller.getPlanController().moveMouse(pointInView [0], pointInView [1]);
              }
            }
          }
        }

        private float [] getPointInPlanView(MouseEvent ev, List<Selectable> transferredFurniture) {
          PlanView planView = controller.getPlanController().getView();
          if (planView != null) {
            JComponent planComponent = (JComponent)planView;
            Point pointInPlanComponent = SwingUtilities.convertPoint(ev.getComponent(), ev.getPoint(), planComponent);
            if (planComponent.getParent() instanceof JViewport
                    && ((JViewport)planComponent.getParent()).contains(
                        SwingUtilities.convertPoint(ev.getComponent(), ev.getPoint(), planComponent.getParent()))
                || !(planComponent.getParent() instanceof JViewport)
                    && planView.canImportDraggedItems(transferredFurniture, pointInPlanComponent.x, pointInPlanComponent.y)) {
              return new float [] {planView.convertXPixelToModel(pointInPlanComponent.x), planView.convertYPixelToModel(pointInPlanComponent.y)};
            }
          }
          return null;
        }

        private float [] getPointInFurnitureView(MouseEvent ev) {
          View furnitureView = controller.getFurnitureController().getView();
          if (furnitureView != null) {
            JComponent furnitureComponent = (JComponent)furnitureView;
            Point point = SwingUtilities.convertPoint(ev.getComponent(), ev.getX(), ev.getY(),
                furnitureComponent.getParent() instanceof JViewport
                   ? furnitureComponent.getParent()
                   : furnitureComponent);
            if (furnitureComponent.getParent() instanceof JViewport
                    && ((JViewport)furnitureComponent.getParent()).contains(point)
                || !(furnitureComponent.getParent() instanceof JViewport)
                    && furnitureComponent.contains(point)) {
              return new float [] {0, 0};
            }
          }
          return null;
        }

        @Override
        public void mouseReleased(MouseEvent ev) {
          if (SwingUtilities.isLeftMouseButton(ev)) {
            if (this.selectedPiece != null) {
              if (!this.escaped) {
                Level selectedLevel = home.getSelectedLevel();
                if (selectedLevel == null || selectedLevel.isViewable()) {
                  List<Selectable> transferredFurniture = Arrays.asList(
                          new Selectable [] {controller.getFurnitureController().createHomePieceOfFurniture(this.selectedPiece)});
                  View view;
                  float [] pointInView = getPointInPlanView(ev, transferredFurniture);
                  if (pointInView != null) {
                    controller.getPlanController().stopDraggedItems();
                    view = controller.getPlanController().getView();
                  } else {
                    view = controller.getFurnitureController().getView();
                    pointInView = getPointInFurnitureView(ev);
                  }
                  if (pointInView != null) {
                    controller.drop(transferredFurniture, view, pointInView [0], pointInView [1]);
                    JComponent component = (JComponent)this.previousView;
                    component.setCursor(this.previousCursor);
                    if (component.getParent() instanceof JViewport) {
                      component.getParent().setCursor(this.previousCursor);
                    }
                  }
                  this.selectedPiece = null;
                }
              }

              JComponent source = (JComponent)ev.getSource();
              source.setTransferHandler(this.transferHandler);
              source.setAutoscrolls(this.autoscrolls);
              InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
              inputMap.remove(KeyStroke.getKeyStroke("ESCAPE"));
              setInputMap(WHEN_IN_FOCUSED_WINDOW, inputMap);
            }
          }
        }
      };
  }

  /**
   * Returns the main pane with catalog tree, furniture table and plan pane.
   */
  private JComponent createMainPane(Home home, UserPreferences preferences,
                                    HomeController controller) {
    final JComponent catalogFurniturePane = createCatalogFurniturePane(home, preferences, controller);
    final JComponent planView3DPane = createPlanView3DPane(home, preferences, controller);

    if (catalogFurniturePane == null) {
      return planView3DPane;
    } else if (planView3DPane == null) {
      return catalogFurniturePane;
    } else {
      boolean leftToRightOrientation = ComponentOrientation.getOrientation(Locale.getDefault()).isLeftToRight();
      final JSplitPane mainPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
          leftToRightOrientation ? catalogFurniturePane  : planView3DPane,
          leftToRightOrientation ? planView3DPane  : catalogFurniturePane);
      // Set default divider location
      mainPane.setDividerLocation((int)((leftToRightOrientation ? 360 : 670) * SwingTools.getResolutionScale()));
      configureSplitPane(mainPane, home, MAIN_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY,
          leftToRightOrientation ? 0.3 : 0.7,
          true, controller);
      mainPane.addPropertyChangeListener("componentOrientation", new PropertyChangeListener () {
          public void propertyChange(PropertyChangeEvent ev) {
            if (mainPane.getComponentOrientation().isLeftToRight()) {
              mainPane.setRightComponent(null); // Needed to avoid twice the same child component
              mainPane.setLeftComponent(catalogFurniturePane);
              mainPane.setRightComponent(planView3DPane);
            } else {
              mainPane.setRightComponent(null);
              mainPane.setLeftComponent(planView3DPane);
              mainPane.setRightComponent(catalogFurniturePane);
            }
            if (mainPane.isShowing()) {
              mainPane.setDividerLocation(mainPane.getWidth() - mainPane.getDividerLocation());
            }
          }
        });
      return mainPane;
    }
  }

  /**
   * Configures <code>splitPane</code> divider location.
   * If <code>dividerLocationProperty</code> visual property exists in <code>home</code>,
   * its value will be used, otherwise the given resize weight will be used.
   */
  private void configureSplitPane(final JSplitPane splitPane,
                                  Home home,
                                  final String dividerLocationProperty,
                                  final double defaultResizeWeight,
                                  boolean showBorder,
                                  final HomeController controller) {
    splitPane.setContinuousLayout(true);
    splitPane.setOneTouchExpandable(true);
    splitPane.setResizeWeight(defaultResizeWeight);
    if (!showBorder) {
      splitPane.setBorder(null);
    }
    // Add a listener to the divider that will keep invisible components hidden when the split pane is resized
    final PropertyChangeListener resizeWeightUpdater = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (splitPane.getDividerLocation() <= 0) {
            splitPane.setResizeWeight(0);
          } else if (splitPane.getDividerLocation() + splitPane.getDividerSize() >=
              (splitPane.getOrientation() == JSplitPane.HORIZONTAL_SPLIT
                  ? splitPane.getWidth() - splitPane.getInsets().left
                  : splitPane.getHeight() - splitPane.getInsets().top)) {
            splitPane.setResizeWeight(1);
          } else {
            splitPane.setResizeWeight(defaultResizeWeight);
          }
        }
      };
    splitPane.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY, resizeWeightUpdater);

    // Restore divider location previously set
    final String paneSizeProperty = dividerLocationProperty + PANE_SIZE_VISUAL_PROPERTY_SUFFIX;
    // A furniture list recorded with all its columns squeezed tells that the layout of the home was
    // recorded from a window reduced to nothing: its dividers aren't the ones the user chose
    final Number dividerLocation = WindowLayout.isSqueezed(home.getProperty(COLUMN_WIDTHS_VISUAL_PROPERTY))
        ? null : home.getNumericProperty(dividerLocationProperty);
    // The recorded place is put back at each size the split pane takes while its window opens:
    // a window opened at its normal size then maximized lays out its panes twice
    final boolean [] restoring = {dividerLocation != null};
    if (dividerLocation != null) {
      final Number recordedPaneSize = home.getNumericProperty(paneSizeProperty);
      final Runnable restorer = new Runnable() {
          public void run() {
            int paneSize = splitPane.getOrientation() == JSplitPane.HORIZONTAL_SPLIT
                ? splitPane.getWidth() : splitPane.getHeight();
            if (paneSize <= 0) {
              return;
            }
            int location = WindowLayout.getDividerLocation(dividerLocation.intValue(),
                recordedPaneSize != null ? recordedPaneSize.intValue() : 0, paneSize, splitPane.getDividerSize());
            if (location >= 0) {
              splitPane.setDividerLocation(location);
            } else {
              // Recorded in a larger window, or by a window that wasn't laid out
              splitPane.setResizeWeight(defaultResizeWeight);
              splitPane.setDividerLocation(defaultResizeWeight > 0 && defaultResizeWeight < 1 ? defaultResizeWeight : 0.5);
            }
          }
        };
      splitPane.setDividerLocation(dividerLocation.intValue());
      final ComponentAdapter restoreListener = new ComponentAdapter() {
          @Override
          public void componentResized(ComponentEvent ev) {
            if (restoring [0]) {
              restorer.run();
              resizeWeightUpdater.propertyChange(null);
            }
          }
        };
      splitPane.addComponentListener(restoreListener);
      // Update resize weight once split pane location is set
      splitPane.addAncestorListener(new AncestorListener() {
          public void ancestorAdded(AncestorEvent ev) {
            restorer.run();
            resizeWeightUpdater.propertyChange(null);
            splitPane.removeAncestorListener(this);
            // Once its window is open, the divider is the one of the user
            Timer timer = new Timer(LAYOUT_RESTORE_DELAY, new ActionListener() {
                public void actionPerformed(ActionEvent timerEvent) {
                  restoring [0] = false;
                  splitPane.removeComponentListener(restoreListener);
                  // What was put back replaces a place recorded for a window that wasn't this one
                  if (WindowLayout.isRecordable(splitPane)) {
                    controller.setHomeProperty(dividerLocationProperty, String.valueOf(splitPane.getDividerLocation()));
                    controller.setHomeProperty(paneSizeProperty, String.valueOf(
                        splitPane.getOrientation() == JSplitPane.HORIZONTAL_SPLIT ? splitPane.getWidth() : splitPane.getHeight()));
                  }
                }
              });
            timer.setRepeats(false);
            timer.start();
          }

          public void ancestorRemoved(AncestorEvent ev) {
          }

          public void ancestorMoved(AncestorEvent ev) {
          }
        });
    }
    splitPane.addPropertyChangeListener(JSplitPane.DIVIDER_LOCATION_PROPERTY,
        new PropertyChangeListener() {
          public void propertyChange(final PropertyChangeEvent ev) {
            EventQueue.invokeLater(new Runnable() {
                public void run() {
                  Component focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                  if (focusOwner != null && isChildComponentInvisible(splitPane, focusOwner)) {
                    FocusTraversalPolicy focusTraversalPolicy = getFocusTraversalPolicy();
                    Component focusedComponent = focusTraversalPolicy.getComponentAfter(HomePane.this, focusOwner);
                    if (focusedComponent == null) {
                      focusedComponent = focusTraversalPolicy.getComponentBefore(HomePane.this, focusOwner);
                    }
                    if (focusedComponent != null) {
                      focusedComponent.requestFocusInWindow();
                    }
                  }
                  // Not while the window opens, is reduced to an icon or is squeezed: such a place isn't the user's choice
                  if (!restoring [0] && WindowLayout.isRecordable(splitPane)) {
                    controller.setHomeProperty(dividerLocationProperty, String.valueOf(splitPane.getDividerLocation()));
                    controller.setHomeProperty(paneSizeProperty, String.valueOf(
                        splitPane.getOrientation() == JSplitPane.HORIZONTAL_SPLIT ? splitPane.getWidth() : splitPane.getHeight()));
                  }
                }
              });
          }
        });
  }

  /**
   * Returns the catalog tree and furniture table pane.
   */
  private JComponent createCatalogFurniturePane(Home home,
                                                UserPreferences preferences,
                                                final HomeController controller) {
    JComponent catalogView = (JComponent)controller.getFurnitureCatalogController().getView();
    if (catalogView != null) {
      // Create catalog view popup menu
      JPopupMenu catalogViewPopup = new JPopupMenu();
      addActionToPopupMenu(ActionType.COPY, catalogViewPopup);
      catalogViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.DELETE, catalogViewPopup);
      catalogViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.ADD_HOME_FURNITURE, catalogViewPopup);
      addActionToPopupMenu(ActionType.ADD_FURNITURE_TO_GROUP, catalogViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_FURNITURE, catalogViewPopup);
      catalogViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.IMPORT_FURNITURE, catalogViewPopup);
      SwingTools.hideDisabledMenuItems(catalogViewPopup);
      catalogView.setComponentPopupMenu(catalogViewPopup);

      preferences.addPropertyChangeListener(UserPreferences.Property.FURNITURE_CATALOG_VIEWED_IN_TREE,
          new FurnitureCatalogViewChangeListener(this, catalogView));
      if (catalogView instanceof Scrollable) {
        catalogView = SwingTools.createScrollPane(catalogView);
      }
    }

    // Configure furniture view
    JComponent furnitureView = (JComponent)controller.getFurnitureController().getView();
    if (furnitureView != null) {
      // Create furniture view popup menu
      JPopupMenu furnitureViewPopup = new JPopupMenu();
      addActionToPopupMenu(ActionType.UNDO, furnitureViewPopup);
      addActionToPopupMenu(ActionType.REDO, furnitureViewPopup);
      furnitureViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.CUT, furnitureViewPopup);
      addActionToPopupMenu(ActionType.COPY, furnitureViewPopup);
      addActionToPopupMenu(ActionType.PASTE, furnitureViewPopup);
      addActionToPopupMenu(ActionType.PASTE_TO_GROUP, furnitureViewPopup);
      addActionToPopupMenu(ActionType.PASTE_STYLE, furnitureViewPopup);
      furnitureViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.DELETE, furnitureViewPopup);
      addActionToPopupMenu(ActionType.SELECT_ALL, furnitureViewPopup);
      furnitureViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.MODIFY_FURNITURE, furnitureViewPopup);
      HomeToolsMenus furnitureViewPopupTools = new HomeToolsMenus(this, home, preferences, controller);
      furnitureViewPopup.add(furnitureViewPopupTools.createStateMenu());
      // Beside Modify furniture: the opening that the selected stairs cut in the floors
      furnitureViewPopup.add(furnitureViewPopupTools.createCutOutItem());
      addActionToPopupMenu(ActionType.GROUP_FURNITURE, furnitureViewPopup);
      addActionToPopupMenu(ActionType.UNGROUP_FURNITURE, furnitureViewPopup);
      furnitureViewPopup.add(createAlignOrDistributeMenu(home, preferences, true));
      addActionToPopupMenu(ActionType.RESET_FURNITURE_ELEVATION, furnitureViewPopup);
      furnitureViewPopup.addSeparator();
      furnitureViewPopup.add(createFurnitureSortMenu(home, preferences));
      furnitureViewPopup.add(createFurnitureDisplayPropertyMenu(home, preferences));
      furnitureViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.EXPORT_TO_CSV, furnitureViewPopup);
      // Multi-select visibility toggles
      final JComponent furnitureTableView = furnitureView;
      JMenuItem visibleOnItem = new JMenuItem(
          this.preferences.getLocalizedString(HomePane.class, "visibleOn", "Visible On"));
      visibleOnItem.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            setSelectedFurnitureVisible(furnitureTableView, true);
          }
        });
      furnitureViewPopup.add(visibleOnItem);
      JMenuItem visibleOffItem = new JMenuItem(
          this.preferences.getLocalizedString(HomePane.class, "visibleOff", "Visible Off"));
      visibleOffItem.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            setSelectedFurnitureVisible(furnitureTableView, false);
          }
        });
      furnitureViewPopup.add(visibleOffItem);
      // Tags of the selected furniture and layers they make
      furnitureViewPopup.add(FurnitureLayersView.createTagsMenu(
          this.preferences.getLocalizedString(HomePane.class, "tagsMenu"),
          this.preferences.getLocalizedString(HomePane.class, "layersAndTags"),
          furnitureTableView, home, controller));
      // Reduced detail (low poly) toggles for the 3D view
      furnitureViewPopup.addSeparator();
      JMenuItem reducedDetailItem = new JMenuItem(
          this.preferences.getLocalizedString(HomePane.class, "reduceDetailInView"));
      reducedDetailItem.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            setSelectedFurnitureReducedDetailInView(true);
          }
        });
      furnitureViewPopup.add(reducedDetailItem);
      JMenuItem fullDetailItem = new JMenuItem(
          this.preferences.getLocalizedString(HomePane.class, "fullDetailInView"));
      fullDetailItem.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            setSelectedFurnitureReducedDetailInView(false);
          }
        });
      furnitureViewPopup.add(fullDetailItem);
      JMenuItem reduceModelDetailItem = new JMenuItem(
          this.preferences.getLocalizedString(HomePane.class, "reduceModelDetail"));
      reduceModelDetailItem.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            reduceSelectedFurnitureModelDetail();
          }
        });
      furnitureViewPopup.add(reduceModelDetailItem);
      SwingTools.hideDisabledMenuItems(furnitureViewPopup);
      furnitureView.setComponentPopupMenu(furnitureViewPopup);

      if (furnitureView instanceof Scrollable) {
        // Set default traversal keys of furniture view
        KeyboardFocusManager focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        furnitureView.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
            focusManager.getDefaultFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS));
        furnitureView.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS,
            focusManager.getDefaultFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS));

        JScrollPane furnitureScrollPane = SwingTools.createScrollPane(furnitureView);
        // Add a mouse listener that gives focus to furniture view when
        // user clicks in its viewport (tables don't spread vertically if their row count is too small)
        final JViewport viewport = furnitureScrollPane.getViewport();
        viewport.addMouseListener(
            new MouseAdapter() {
              @Override
              public void mouseClicked(MouseEvent ev) {
                viewport.getView().requestFocusInWindow();
              }
            });
        Number viewportY = home.getNumericProperty(FURNITURE_VIEWPORT_Y_VISUAL_PROPERTY);
        if (viewportY != null) {
          viewport.setViewPosition(new Point(0, viewportY.intValue()));
        }
        viewport.addChangeListener(new ChangeListener() {
            public void stateChanged(ChangeEvent ev) {
              controller.setHomeProperty(FURNITURE_VIEWPORT_Y_VISUAL_PROPERTY, String.valueOf(viewport.getViewPosition().y));
            }
          });
        ((JViewport)furnitureView.getParent()).setComponentPopupMenu(furnitureViewPopup);

        if (OperatingSystem.isMacOSXHighSierraOrSuperior()
            && !OperatingSystem.isJavaVersionGreaterOrEqual("1.7")) {
          // Add missing repaint calls on viewport when scroll bar is moved
          furnitureScrollPane.getVerticalScrollBar().addAdjustmentListener(new AdjustmentListener() {
              public void adjustmentValueChanged(AdjustmentEvent ev) {
                viewport.repaint();
              }
            });
        }
        furnitureView = furnitureScrollPane;
      }
    }

    if (catalogView == null) {
      return furnitureView;
    } else if (furnitureView == null) {
      return catalogView;
    } else {
      // Create a split pane that displays both components
      JSplitPane catalogFurniturePane = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
          catalogView, furnitureView);
      catalogFurniturePane.setBorder(null);
      catalogFurniturePane.setMinimumSize(new Dimension());
      configureSplitPane(catalogFurniturePane, home,
          CATALOG_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY, 0.5, false, controller);
      return catalogFurniturePane;
    }
  }

  /**
   * Preferences property listener bound to this component with a weak reference to avoid
   * strong link between preferences and this component.
   */
  private static class FurnitureCatalogViewChangeListener implements PropertyChangeListener {
    private WeakReference<HomePane>   homePane;
    private WeakReference<JComponent> furnitureCatalogView;

    public FurnitureCatalogViewChangeListener(HomePane homePane, JComponent furnitureCatalogView) {
      this.homePane = new WeakReference<HomePane>(homePane);
      this.furnitureCatalogView = new WeakReference<JComponent>(furnitureCatalogView);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from preferences
      HomePane homePane = this.homePane.get();
      if (homePane == null) {
        ((UserPreferences)ev.getSource()).removePropertyChangeListener(
            UserPreferences.Property.FURNITURE_CATALOG_VIEWED_IN_TREE, this);
      } else {
        // Replace previous furniture catalog view by the new one
        JComponent oldFurnitureCatalogView = this.furnitureCatalogView.get();
        if (oldFurnitureCatalogView != null) {
          boolean transferHandlerEnabled = homePane.transferHandlerEnabled;
          homePane.setTransferEnabled(false);
          JComponent newFurnitureCatalogView = (JComponent)homePane.controller.getFurnitureCatalogController().getView();
          newFurnitureCatalogView.setComponentPopupMenu(oldFurnitureCatalogView.getComponentPopupMenu());
          homePane.setTransferEnabled(transferHandlerEnabled);
          JComponent splitPaneTopComponent = newFurnitureCatalogView;
          if (newFurnitureCatalogView instanceof Scrollable) {
            splitPaneTopComponent = SwingTools.createScrollPane(newFurnitureCatalogView);
          } else {
            splitPaneTopComponent = newFurnitureCatalogView;
          }
          ((JSplitPane)SwingUtilities.getAncestorOfClass(JSplitPane.class, oldFurnitureCatalogView)).
              setTopComponent(splitPaneTopComponent);
          newFurnitureCatalogView.applyComponentOrientation(ComponentOrientation.getOrientation(Locale.getDefault()));
          this.furnitureCatalogView = new WeakReference<JComponent>(newFurnitureCatalogView);
        }
      }
    }
  }

  /**
   * Returns the plan view and 3D view pane.
   */
  private JComponent createPlanView3DPane(final Home home, UserPreferences preferences,
                                          final HomeController controller) {
    JComponent planView = (JComponent)controller.getPlanController().getView();
    if (planView != null) {
      // Create plan view popup menu
      JPopupMenu planViewPopup = new JPopupMenu();
      addActionToPopupMenu(ActionType.UNDO, planViewPopup);
      addActionToPopupMenu(ActionType.REDO, planViewPopup);
      planViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.CUT, planViewPopup);
      addActionToPopupMenu(ActionType.COPY, planViewPopup);
      addActionToPopupMenu(ActionType.PASTE, planViewPopup);
      addActionToPopupMenu(ActionType.PASTE_STYLE, planViewPopup);
      planViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.DELETE, planViewPopup);
      Action selectObjectAction = this.menuActionMap.get(MenuActionType.SELECT_OBJECT_MENU);
      final JMenu selectObjectMenu;
      if (selectObjectAction.getValue(Action.NAME) != null) {
        selectObjectMenu = new JMenu(selectObjectAction);
        planViewPopup.add(selectObjectMenu);
        Action toggleObjectSelectionAction = this.menuActionMap.get(MenuActionType.TOGGLE_SELECTION_MENU);
        if (toggleObjectSelectionAction.getValue(Action.NAME) != null) {
          // Change "Select object" menu to "Toggle object selection" when shift key is pressed
          final KeyEventDispatcher shiftKeyListener = new KeyEventDispatcher() {
              public boolean dispatchKeyEvent(KeyEvent ev) {
                selectObjectMenu.setAction(menuActionMap.get(ev.isShiftDown()
                    ? MenuActionType.TOGGLE_SELECTION_MENU
                    : MenuActionType.SELECT_OBJECT_MENU));
                return false;
              }
            };
          addAncestorListener(new AncestorListener() {
              public void ancestorAdded(AncestorEvent event) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(shiftKeyListener);
              }
              public void ancestorRemoved(AncestorEvent event) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(shiftKeyListener);
              }

              public void ancestorMoved(AncestorEvent event) {
              }
            });
        }
      } else {
        selectObjectMenu = null;
      }
      addActionToPopupMenu(ActionType.SELECT_ALL, planViewPopup);
      addActionToPopupMenu(ActionType.SELECT_ALL_AT_ALL_LEVELS, planViewPopup);
      planViewPopup.addSeparator();
      addToggleActionToPopupMenu(ActionType.SELECT, true, planViewPopup);
      addToggleActionToPopupMenu(ActionType.PAN, true, planViewPopup);
      addToggleActionToPopupMenu(ActionType.CREATE_WALLS, true, planViewPopup);
      addToggleActionToPopupMenu(ActionType.CREATE_ROOMS, true, planViewPopup);
      addToggleActionToPopupMenu(ActionType.CREATE_POLYLINES, true, planViewPopup);
      addToggleActionToPopupMenu(ActionType.CREATE_DIMENSION_LINES, true, planViewPopup);
      addToggleActionToPopupMenu(ActionType.CREATE_LABELS, true, planViewPopup);
      planViewPopup.addSeparator();
      JMenuItem lockUnlockBasePlanMenuItem = createLockUnlockBasePlanMenuItem(home, true);
      if (lockUnlockBasePlanMenuItem != null) {
        planViewPopup.add(lockUnlockBasePlanMenuItem);
      }
      addActionToPopupMenu(ActionType.FLIP_HORIZONTALLY, planViewPopup);
      addActionToPopupMenu(ActionType.FLIP_VERTICALLY, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_FURNITURE, planViewPopup);
      HomeToolsMenus planViewPopupTools = new HomeToolsMenus(this, home, preferences, controller);
      planViewPopup.add(planViewPopupTools.createStateMenu());
      // Beside Modify furniture: the opening that the selected stairs cut in the floors
      planViewPopup.add(planViewPopupTools.createCutOutItem());
      planViewPopup.add(FurnitureLayersView.createTagsMenu(
          this.preferences.getLocalizedString(HomePane.class, "tagsMenu"),
          this.preferences.getLocalizedString(HomePane.class, "layersAndTags"),
          planView, home, controller));
      addActionToPopupMenu(ActionType.GROUP_FURNITURE, planViewPopup);
      addActionToPopupMenu(ActionType.UNGROUP_FURNITURE, planViewPopup);
      planViewPopup.add(createAlignOrDistributeMenu(home, preferences, true));
      addActionToPopupMenu(ActionType.RESET_FURNITURE_ELEVATION, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_COMPASS, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_WALL, planViewPopup);
      addActionToPopupMenu(ActionType.JOIN_WALLS, planViewPopup);
      addActionToPopupMenu(ActionType.REVERSE_WALL_DIRECTION, planViewPopup);
      addActionToPopupMenu(ActionType.SPLIT_WALL, planViewPopup);
      // What is on and in the selected wall, edited in elevation
      planViewPopup.add(planViewPopupTools.createWallElevationItem());
      addActionToPopupMenu(ActionType.MODIFY_ROOM, planViewPopup);
      JMenuItem addRoomPointMenuItem = addActionToPopupMenu(ActionType.ADD_ROOM_POINT, planViewPopup);
      JMenuItem deleteRoomPointMenuItem = addActionToPopupMenu(ActionType.DELETE_ROOM_POINT, planViewPopup);
      JMenuItem recomputeRoomPointsMenuItem = addActionToPopupMenu(ActionType.RECOMPUTE_ROOM_POINTS, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_POLYLINE, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_DIMENSION_LINE, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_LABEL, planViewPopup);
      planViewPopup.add(createTextStyleMenu(home, preferences, true));
      planViewPopup.addSeparator();
      JMenuItem importModifyBackgroundImageMenuItem = createImportModifyBackgroundImageMenuItem(home, true);
      if (importModifyBackgroundImageMenuItem != null) {
        planViewPopup.add(importModifyBackgroundImageMenuItem);
      }
      JMenuItem hideShowBackgroundImageMenuItem = createHideShowBackgroundImageMenuItem(home, true);
      if (hideShowBackgroundImageMenuItem != null) {
        planViewPopup.add(hideShowBackgroundImageMenuItem);
      }
      addActionToPopupMenu(ActionType.DELETE_BACKGROUND_IMAGE, planViewPopup);
      planViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.ADD_LEVEL, planViewPopup);
      addActionToPopupMenu(ActionType.ADD_LEVEL_AT_SAME_ELEVATION, planViewPopup);
      JMenuItem makeLevelUnviewableViewableMenuItem = createMakeLevelUnviewableViewableMenuItem(home, true);
      if (makeLevelUnviewableViewableMenuItem != null) {
        planViewPopup.add(makeLevelUnviewableViewableMenuItem);
      }
      addActionToPopupMenu(ActionType.MAKE_LEVEL_ONLY_VIEWABLE_ONE, planViewPopup);
      addActionToPopupMenu(ActionType.MAKE_ALL_LEVELS_VIEWABLE, planViewPopup);
      addActionToPopupMenu(ActionType.MODIFY_LEVEL, planViewPopup);
      addActionToPopupMenu(ActionType.DELETE_LEVEL, planViewPopup);
      planViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.ZOOM_OUT, planViewPopup);
      addActionToPopupMenu(ActionType.ZOOM_IN, planViewPopup);
      planViewPopup.addSeparator();
      addActionToPopupMenu(ActionType.EXPORT_TO_SVG, planViewPopup);
      SwingTools.hideDisabledMenuItems(planViewPopup);
      if (selectObjectMenu != null) {
        // Add a popup listener to manage Select object sub menu before the menu is hidden when empty
        addSelectObjectMenuItems(selectObjectMenu, controller.getPlanController(), preferences);
      }
      if (addRoomPointMenuItem != null || deleteRoomPointMenuItem != null || recomputeRoomPointsMenuItem != null) {
        // Add a popup listener to manage ADD_ROOM_POINT, DELETE_ROOM_POINT and RECOMPUTE_ROOM_POINTS actions according to selection
        updateRoomActions(addRoomPointMenuItem, deleteRoomPointMenuItem, recomputeRoomPointsMenuItem,
            controller.getPlanController(), preferences);
      }
      planView.setComponentPopupMenu(planViewPopup);

      final JScrollPane planScrollPane;
      if (planView instanceof Scrollable) {
        planView = planScrollPane
                 = SwingTools.createScrollPane(planView);
      } else {
        List<JScrollPane> scrollPanes = SwingTools.findChildren(planView, JScrollPane.class);
        if (scrollPanes.size() == 1) {
          planScrollPane = scrollPanes.get(0);
        } else {
          planScrollPane = null;
        }
      }

      if (planScrollPane != null) {
        setPlanRulersVisible(planScrollPane, controller, preferences.isRulersVisible());
        if (planScrollPane.getCorner(JScrollPane.UPPER_LEADING_CORNER) == null) {
          final JComponent lockUnlockBasePlanButton = createLockUnlockBasePlanButton(home);
          if (lockUnlockBasePlanButton != null) {
            planScrollPane.setCorner(JScrollPane.UPPER_LEADING_CORNER, lockUnlockBasePlanButton);
            planScrollPane.addPropertyChangeListener("componentOrientation", new PropertyChangeListener() {
              public void propertyChange(PropertyChangeEvent ev) {
                if (lockUnlockBasePlanButton.getParent() != null) {
                  planScrollPane.setCorner(JScrollPane.UPPER_LEADING_CORNER, lockUnlockBasePlanButton);
                }
              }
            });
          }
        }
        // Add a listener to update rulers visibility in preferences
        preferences.addPropertyChangeListener(UserPreferences.Property.RULERS_VISIBLE,
            new RulersVisibilityChangeListener(this, planScrollPane, controller));
        // Restore viewport position if it exists
        final JViewport viewport = planScrollPane.getViewport();
        Number viewportX = home.getNumericProperty(PLAN_VIEWPORT_X_VISUAL_PROPERTY);
        Number viewportY = home.getNumericProperty(PLAN_VIEWPORT_Y_VISUAL_PROPERTY);
        if (viewportX != null && viewportY != null) {
          viewport.setViewPosition(new Point(viewportX.intValue(), viewportY.intValue()));
        }
        viewport.addChangeListener(new ChangeListener() {
            public void stateChanged(ChangeEvent ev) {
              if (!WindowLayout.isRecordable(viewport)) {
                // The scroll position of a window reduced to an icon or squeezed isn't the user's choice
                return;
              }
              Point viewportPosition = viewport.getViewPosition();
              controller.setHomeProperty(PLAN_VIEWPORT_X_VISUAL_PROPERTY, String.valueOf(viewportPosition.x));
              controller.setHomeProperty(PLAN_VIEWPORT_Y_VISUAL_PROPERTY, String.valueOf(viewportPosition.y));
            }
          });
      }
    }

    // Configure 3D view
    JComponent view3D = (JComponent)controller.getHomeController3D().getView();
    if (view3D != null) {
      view3D.setPreferredSize(planView != null
          ? planView.getPreferredSize()
          : new Dimension(400, 400));
      view3D.setMinimumSize(new Dimension());

      // Create 3D view popup menu
      JPopupMenu view3DPopup = new JPopupMenu();
      final JMenuItem selectObjectMenuItem = addActionToPopupMenu(ActionType.SELECT_OBJECT, view3DPopup);
      if (selectObjectMenuItem != null) {
        Action toggleSelectionAction = getActionMap().get(ActionType.TOGGLE_SELECTION);
        if (toggleSelectionAction.getValue(Action.NAME) != null) {
          // Change "Select object" menu to "Toggle selection" when shift key is pressed
          final KeyEventDispatcher shiftKeyListener = new KeyEventDispatcher() {
              public boolean dispatchKeyEvent(KeyEvent ev) {
                selectObjectMenuItem.setAction(getActionMap().get(ev.isShiftDown()
                    ? ActionType.TOGGLE_SELECTION
                    : ActionType.SELECT_OBJECT));
                return false;
              }
            };
          addAncestorListener(new AncestorListener() {
              public void ancestorAdded(AncestorEvent event) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(shiftKeyListener);
              }
              public void ancestorRemoved(AncestorEvent event) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(shiftKeyListener);
              }

              public void ancestorMoved(AncestorEvent event) {
              }
            });
        }
      }
      // The states of the selected furniture
      HomeToolsMenus view3DPopupTools = new HomeToolsMenus(this, home, preferences, controller);
      view3DPopup.add(view3DPopupTools.createStateMenu());
      // Beside Modify furniture: the opening that the selected stairs cut in the floors
      view3DPopup.add(view3DPopupTools.createCutOutItem());
      view3DPopup.addSeparator();
      addToggleActionToPopupMenu(ActionType.VIEW_FROM_TOP, true, view3DPopup);
      addToggleActionToPopupMenu(ActionType.VIEW_FROM_OBSERVER, true, view3DPopup);
      view3DPopup.add(createStandardViewsMenu());
      addActionToPopupMenu(ActionType.MODIFY_OBSERVER, view3DPopup);
      addActionToPopupMenu(ActionType.STORE_POINT_OF_VIEW, view3DPopup);
      JMenu goToPointOfViewMenu = createGoToPointOfViewMenu(home, preferences, controller);
      if (goToPointOfViewMenu != null) {
        view3DPopup.add(goToPointOfViewMenu);
      }
      addActionToPopupMenu(ActionType.DELETE_POINTS_OF_VIEW, view3DPopup);
      view3DPopup.addSeparator();
      JMenuItem attachDetach3DViewMenuItem = createAttachDetach3DViewMenuItem(controller, true);
      if (attachDetach3DViewMenuItem != null) {
        view3DPopup.add(attachDetach3DViewMenuItem);
      }
      addToggleActionToPopupMenu(ActionType.DISPLAY_ALL_LEVELS, true, view3DPopup);
      addToggleActionToPopupMenu(ActionType.DISPLAY_SELECTED_LEVEL, true, view3DPopup);
      addActionToPopupMenu(ActionType.MODIFY_3D_ATTRIBUTES, view3DPopup);
      // Zoom of the 3D view
      view3DPopup.addSeparator();
      view3DPopup.add(createZoom3DMenuItem(this.preferences.getLocalizedString(HomePane.class, "zoomIn3D"), 2));
      view3DPopup.add(createZoom3DMenuItem(this.preferences.getLocalizedString(HomePane.class, "zoomOut3D"), -2));
      view3DPopup.add(createZoom3DMenuItem(this.preferences.getLocalizedString(HomePane.class, "zoomToFit3D"), 0));
      view3DPopup.addSeparator();
      view3DPopup.add(createVisitMenuItem("fullScreen3D", 0));
      view3DPopup.add(createVisitMenuItem("visitMinimap", 1));
      // The map of the level where the visitor stands, as the user left it
      this.visitMinimap = new VisitMinimap(home, view3D);
      this.visitInteraction = new VisitInteraction(home, this.preferences, controller, view3D);
      updateScreenshotGlyphs();
      view3D.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_P, 0), "visitMinimap");
      view3D.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
          KeyStroke.getKeyStroke(KeyEvent.VK_P, KeyEvent.SHIFT_DOWN_MASK), "visitMinimapCorner");
      view3D.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "fullScreen3D");
      view3D.getActionMap().put("visitMinimap", createVisitMenuItem("visitMinimap", 1).getAction());
      view3D.getActionMap().put("visitMinimapCorner", createVisitMenuItem("visitMinimapCorner", 2).getAction());
      view3D.getActionMap().put("fullScreen3D", createVisitMenuItem("fullScreen3D", 0).getAction());
      view3D.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_H, 0), "visitInformation");
      view3D.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
          KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, KeyEvent.SHIFT_DOWN_MASK), "visitKeys");
      view3D.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "visitKeys");
      view3D.getActionMap().put("visitInformation", createVisitMenuItem("visitInformation", 7).getAction());
      view3D.getActionMap().put("visitKeys", createVisitMenuItem("visitKeys", 8).getAction());
      view3DPopup.addSeparator();
      // A picture of the 3D view that tells what is at the place of the click
      view3DPopup.add(createLocatedScreenshotMenuItem(
          this.preferences.getLocalizedString(HomePane.class, "locatedScreenshotHere"), true));
      view3DPopup.add(new JMenuItem(new AbstractAction(this.preferences.getLocalizedString(HomePane.class, "copyCameraAsJson")) {
          public void actionPerformed(ActionEvent ev) {
            try {
              Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                  new java.awt.datatransfer.StringSelection(HomeScreenshots.getCameraJson(home)), null);
            } catch (RuntimeException ex) {
              // No clipboard here
            }
          }
        }));
      final JComponent screenshotView = view3D;
      view3DPopup.addPopupMenuListener(new PopupMenuListener() {
          public void popupMenuWillBecomeVisible(PopupMenuEvent ev) {
            // The pointer is still where the click that shows the menu was made
            locatedScreenshotPoint = null;
            try {
              java.awt.PointerInfo pointer = java.awt.MouseInfo.getPointerInfo();
              if (pointer != null && screenshotView.isShowing()) {
                Point point = pointer.getLocation();
                SwingUtilities.convertPointFromScreen(point, screenshotView);
                if (screenshotView.contains(point)) {
                  locatedScreenshotPoint = point;
                }
              }
            } catch (RuntimeException ex) {
              // No pointer on this screen: the picture is taken without it
            }
          }

          public void popupMenuWillBecomeInvisible(PopupMenuEvent ev) {
          }

          public void popupMenuCanceled(PopupMenuEvent ev) {
          }
        });
      addActionToPopupMenu(ActionType.CREATE_PHOTO, view3DPopup);
      addActionToPopupMenu(ActionType.CREATE_PHOTOS_AT_POINTS_OF_VIEW, view3DPopup);
      addActionToPopupMenu(ActionType.CREATE_VIDEO, view3DPopup);
      view3DPopup.addSeparator();
      addActionToPopupMenu(ActionType.EXPORT_TO_OBJ, view3DPopup);
      SwingTools.hideDisabledMenuItems(view3DPopup);
      if (selectObjectMenuItem != null) {
        // Add a popup listener to manage SELECT_OBJECT and TOGGLE_SELECTION actions according to picked point
        updatePickingActions(selectObjectMenuItem, controller.getHomeController3D(), controller.getPlanController(), preferences);
      }
      view3D.setComponentPopupMenu(view3DPopup);

      if (view3D instanceof Scrollable) {
        view3D = SwingTools.createScrollPane(view3D);
      }

      final JComponent planView3DPane;
      boolean detachedView3D = Boolean.parseBoolean(home.getProperty(view3D.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY));
      if (planView != null) {
        // Create a split pane that displays both components
        final JSplitPane planView3DSplitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, planView, view3D);
        planView3DSplitPane.setMinimumSize(new Dimension());
        configureSplitPane((JSplitPane)planView3DSplitPane, home,
            PLAN_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY, 0.5, false, controller);

        final Number dividerLocation = home.getNumericProperty(PLAN_PANE_DIVIDER_LOCATION_VISUAL_PROPERTY);
        if (OperatingSystem.isMacOSX()
            && !OperatingSystem.isJavaVersionGreaterOrEqual("1.7")
            && !detachedView3D && dividerLocation != null && dividerLocation.intValue() > 2
            && !Boolean.getBoolean("com.eteks.sweethome3d.j3d.useOffScreen3DView")) {
          // Under Mac OS X, ensure that the 3D view of an existing home will be displayed during a while
          // to avoid a freeze when the 3D view was saved as hidden and then the window displaying the 3D view is enlarged
          // (this issue happens with on screen canvas under Java3D 1.5.2 and 1.6)
          planView3DSplitPane.addAncestorListener(new AncestorListener() {
              public void ancestorAdded(AncestorEvent event) {
                planView3DSplitPane.removeAncestorListener(this);
                if (planView3DSplitPane.getRightComponent().getHeight() == 0) {
                  // If the 3D view is invisible, make it appear during a while
                  planView3DSplitPane.setDividerLocation(dividerLocation.intValue() - 2);
                  new Timer(1000, new ActionListener() {
                      public void actionPerformed(ActionEvent ev) {
                        ((Timer)ev.getSource()).stop();
                        planView3DSplitPane.setDividerLocation(dividerLocation.intValue());
                      }
                    }).start();
                }
              }

              public void ancestorRemoved(AncestorEvent event) {
              }

              public void ancestorMoved(AncestorEvent event) {
              }
            });
        }

        planView3DPane = planView3DSplitPane;
        this.planView3DSplitPane = planView3DSplitPane;
      } else {
        planView3DPane = view3D;
      }

      // Detach 3D view if it was detached when saved and its dialog can be viewed in one of the screen devices
      if (detachedView3D) {
        final Number dialogX = this.home.getNumericProperty(view3D.getClass().getName() + DETACHED_VIEW_X_VISUAL_PROPERTY);
        final Number dialogY = this.home.getNumericProperty(view3D.getClass().getName() + DETACHED_VIEW_Y_VISUAL_PROPERTY);
        final Number dialogWidth = home.getNumericProperty(view3D.getClass().getName() + DETACHED_VIEW_WIDTH_VISUAL_PROPERTY);
        final Number dialogHeight = home.getNumericProperty(view3D.getClass().getName() + DETACHED_VIEW_HEIGHT_VISUAL_PROPERTY);
        if (dialogX != null && dialogY != null && dialogWidth != null && dialogHeight != null) {
          new Timer(500, new ActionListener() {
              public void actionPerformed(ActionEvent ev) {
                ((Timer)ev.getSource()).stop();
                View view3D = controller.getHomeController3D().getView();
                // Check 3D view can be viewed in one of the available screens
                if (getActionMap().get(ActionType.DETACH_3D_VIEW).isEnabled()
                    && isRectanglePartiallyVisible(dialogX.intValue(), dialogY.intValue(), dialogWidth.intValue(), dialogHeight.intValue())) {
                  detachView(view3D, dialogX.intValue(), dialogY.intValue(), dialogWidth.intValue(), dialogHeight.intValue());
                } else if (planView3DPane instanceof JSplitPane) {
                  // Restore the divider location of the split pane displaying the 3D view
                  final JSplitPane splitPane = ((JSplitPane)planView3DPane);
                  final Number dividerLocation = home.getNumericProperty(
                      view3D.getClass().getName() + DETACHED_VIEW_DIVIDER_LOCATION_VISUAL_PROPERTY);
                  if (dividerLocation != null
                      && dividerLocation.floatValue() != -1f) {
                    splitPane.setDividerLocation(dividerLocation.floatValue());
                  }
                  controller.setHomeProperty(view3D.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY, String.valueOf(false));
                }
              }
            }).start();
          return planView3DPane;
        }
        controller.setHomeProperty(view3D.getClass().getName() + DETACHED_VIEW_X_VISUAL_PROPERTY, null);
      }

      return planView3DPane;
    } else {
      return planView;
    }
  }

  /**
   * Adds to the menu a listener that updates the actions that allow to
   * add or delete points in the selected room.
   */
  private void updateRoomActions(final JMenuItem       addRoomPointMenuItem,
                                 final JMenuItem       deleteRoomPointMenuItem,
                                 final JMenuItem       recomputeRoomPointsMenuItem,
                                 final PlanController  planController,
                                 final UserPreferences preferences) {
    JPopupMenu popupMenu = (JPopupMenu)(addRoomPointMenuItem != null
        ? addRoomPointMenuItem
        : deleteRoomPointMenuItem).getParent();
    popupMenu.addPopupMenuListener(new PopupMenuListenerWithMouseLocation((JComponent)planController.getView()) {
        {
          // Replace ADD_ROOM_POINT, DELETE_ROOM_POINT and RECOMPUTE_ROOM_POINTS actions by ones
          // that will use the mouse location when the popup is displayed
          ActionMap actionMap = getActionMap();
          if (addRoomPointMenuItem != null) {
            ResourceAction addRoomPointAction =
                new ResourceAction(preferences, HomePane.class, ActionType.ADD_ROOM_POINT.name()) {
                  @Override
                  public void actionPerformed(ActionEvent ev) {
                    PlanView planView = planController.getView();
                    planController.addPointToSelectedRoom(
                        planView.convertXPixelToModel(getMouseLocation().x),
                        planView.convertYPixelToModel(getMouseLocation().y));
                  }
                };
            actionMap.put(ActionType.ADD_ROOM_POINT, addRoomPointAction);
            addRoomPointMenuItem.setAction(new ResourceAction.PopupMenuItemAction(addRoomPointAction));
          }
          if (deleteRoomPointMenuItem != null) {
            ResourceAction deleteRoomPointAction =
                new ResourceAction(preferences, HomePane.class, ActionType.DELETE_ROOM_POINT.name()) {
                  @Override
                  public void actionPerformed(ActionEvent ev) {
                    PlanView planView = planController.getView();
                    planController.deletePointFromSelectedRoom(
                        planView.convertXPixelToModel(getMouseLocation().x),
                        planView.convertYPixelToModel(getMouseLocation().y));
                  }
                };
            actionMap.put(ActionType.DELETE_ROOM_POINT, deleteRoomPointAction);
            deleteRoomPointMenuItem.setAction(new ResourceAction.PopupMenuItemAction(deleteRoomPointAction));
          }
          if (recomputeRoomPointsMenuItem != null) {
            ResourceAction recomputeRoomPointsAction =
                new ResourceAction(preferences, HomePane.class, ActionType.RECOMPUTE_ROOM_POINTS.name()) {
                  @Override
                  public void actionPerformed(ActionEvent ev) {
                    PlanView planView = planController.getView();
                    planController.recomputeSelectedRoomPoints(
                        planView.convertXPixelToModel(getMouseLocation().x),
                        planView.convertYPixelToModel(getMouseLocation().y));
                  }
                };
            actionMap.put(ActionType.RECOMPUTE_ROOM_POINTS, recomputeRoomPointsAction);
            recomputeRoomPointsMenuItem.setAction(new ResourceAction.PopupMenuItemAction(recomputeRoomPointsAction));
          }
        }

        private boolean deleteRoomPointActionEnabled;
        private boolean recomputeRoomPointsActionEnabled;

        public void popupMenuWillBecomeVisible(PopupMenuEvent ev) {
          super.popupMenuWillBecomeVisible(ev);
          Point mouseLocation = getMouseLocation();
          if (mouseLocation != null
              && deleteRoomPointMenuItem != null) {
            Action deleteRoomPointAction = getActionMap().get(ActionType.DELETE_ROOM_POINT);
            this.deleteRoomPointActionEnabled = deleteRoomPointAction.isEnabled();
            if (this.deleteRoomPointActionEnabled) {
              // Check mouse location is over a point of the room
              Room selectedRoom = (Room)home.getSelectedItems().get(0);
              float x = planController.getView().convertXPixelToModel(mouseLocation.x);
              float y = planController.getView().convertYPixelToModel(mouseLocation.y);
              deleteRoomPointAction.setEnabled(planController.isRoomPointDeletableAt(selectedRoom, x, y));
            }
            Action recomputeRoomPointsAction = getActionMap().get(ActionType.RECOMPUTE_ROOM_POINTS);
            this.recomputeRoomPointsActionEnabled = recomputeRoomPointsAction.isEnabled();
            if (this.recomputeRoomPointsActionEnabled) {
              // Check room can recomputed at mouse location
              Room selectedRoom = (Room)home.getSelectedItems().get(0);
              float x = planController.getView().convertXPixelToModel(mouseLocation.x);
              float y = planController.getView().convertYPixelToModel(mouseLocation.y);
              recomputeRoomPointsAction.setEnabled(planController.isRoomPointsComputableAt(selectedRoom, x, y));
            }
          }
        }

        public void popupMenuWillBecomeInvisible(PopupMenuEvent ev) {
          EventQueue.invokeLater(new Runnable() {
              public void run() {
                // Reset action to previous state
                getActionMap().get(ActionType.DELETE_ROOM_POINT).setEnabled(deleteRoomPointActionEnabled);
                getActionMap().get(ActionType.RECOMPUTE_ROOM_POINTS).setEnabled(recomputeRoomPointsActionEnabled);
              }
            });
        }

        public void popupMenuCanceled(PopupMenuEvent ev) {
          popupMenuWillBecomeInvisible(ev);
        }
      });
  }

  /**
   * Adds to the menu a popup listener that will update the menu items able to select
   * the selectable items in plan at the location where the menu will be triggered.
   */
  private void addSelectObjectMenuItems(final JMenu           selectObjectMenu,
                                        final PlanController  planController,
                                        final UserPreferences preferences) {
    ((JPopupMenu)selectObjectMenu.getParent()).addPopupMenuListener(
        new PopupMenuListenerWithMouseLocation((JComponent)planController.getView()) {
          @SuppressWarnings({"rawtypes", "unchecked"})
          public void popupMenuWillBecomeVisible(PopupMenuEvent ev) {
            super.popupMenuWillBecomeVisible(ev);
            Point mouseLocation = getMouseLocation();
            if (mouseLocation != null
                && !planController.isModificationState()) {
              final List<Selectable> items = planController.getSelectableItemsAt(
                  planController.getView().convertXPixelToModel(mouseLocation.x),
                  planController.getView().convertYPixelToModel(mouseLocation.y));
              // Prepare localized formatters
              Map<Class<? extends Selectable>, SelectableFormat> formatters =
                  new HashMap<Class<? extends Selectable>, SelectableFormat>();
              formatters.put(Compass.class, new SelectableFormat<Compass>() {
                  public String format(Compass compass) {
                    return preferences.getLocalizedString(HomePane.class, "selectObject.compass");
                  }
                });
              formatters.put(HomePieceOfFurniture.class, new SelectableFormat<HomePieceOfFurniture>() {
                  public String format(HomePieceOfFurniture piece) {
                    if (piece.getName().length() > 0) {
                      return piece.getName();
                    } else {
                      return preferences.getLocalizedString(HomePane.class, "selectObject.furniture");
                    }
                  }
                });
              formatters.put(Wall.class, new SelectableFormat<Wall>() {
                  public String format(Wall wall) {
                    return preferences.getLocalizedString(HomePane.class, "selectObject.wall",
                        preferences.getLengthUnit().getFormatWithUnit().format(wall.getLength()));
                  }
                });
              formatters.put(Room.class, new SelectableFormat<Room>() {
                  public String format(Room room) {
                    String roomInfo = room.getName() != null && room.getName().length() > 0
                        ? room.getName()
                        : (room.isAreaVisible()
                              ? preferences.getLengthUnit().getAreaFormatWithUnit().format(room.getArea())
                              : "");
                    if (room.isFloorVisible() && !room.isCeilingVisible()) {
                      return preferences.getLocalizedString(HomePane.class, "selectObject.floor", roomInfo);
                    } else if (!room.isFloorVisible() && room.isCeilingVisible()) {
                      return preferences.getLocalizedString(HomePane.class, "selectObject.ceiling", roomInfo);
                    } else {
                      return preferences.getLocalizedString(HomePane.class, "selectObject.room", roomInfo);
                    }
                  }
                });
              formatters.put(Polyline.class, new SelectableFormat<Polyline>() {
                  public String format(Polyline polyline) {
                    return preferences.getLocalizedString(HomePane.class, "selectObject.polyline",
                        preferences.getLengthUnit().getFormatWithUnit().format(polyline.getLength()));
                  }
                });
              formatters.put(DimensionLine.class, new SelectableFormat<DimensionLine>() {
                  public String format(DimensionLine dimensionLine) {
                    return preferences.getLocalizedString(HomePane.class, "selectObject.dimensionLine",
                        preferences.getLengthUnit().getFormatWithUnit().format(dimensionLine.getLength()));
                  }
                });
              formatters.put(Label.class, new SelectableFormat<Label>() {
                  public String format(Label label) {
                    if (label.getText().length() > 0) {
                      return label.getText();
                    } else {
                      return preferences.getLocalizedString(HomePane.class, "selectObject.label");
                    }
                  }
                });

              for (final Selectable item : items) {
                String format = null;
                for (Map.Entry<Class<? extends Selectable>, SelectableFormat> entry : formatters.entrySet()) {
                  if (entry.getKey().isInstance(item)) {
                    format = entry.getValue().format(item);
                    break;
                  }
                }
                if (format != null) {
                  selectObjectMenu.add(new JMenuItem(new AbstractAction(format) {
                      public void actionPerformed(ActionEvent ev) {
                        if ((ev.getModifiers() & ActionEvent.SHIFT_MASK) == ActionEvent.SHIFT_MASK) {
                          planController.toggleItemSelection(item);
                        } else {
                          planController.selectItem(item);
                        }
                      }
                    }));
                }
              }
            }
          }

          public void popupMenuWillBecomeInvisible(PopupMenuEvent ev) {
            selectObjectMenu.removeAll();
          }

          public void popupMenuCanceled(PopupMenuEvent ev) {
          }
        });
  }

  /**
   * Adds to the menu a listener that updates the actions that allow to
   * pick and select an object.
   */
  private void updatePickingActions(final JMenuItem        selectObjectMenuItem,
                                    final HomeController3D homeController3D,
                                    final PlanController   planController,
                                    final UserPreferences  preferences) {
    JPopupMenu popupMenu = (JPopupMenu)selectObjectMenuItem.getParent();
    popupMenu.addPopupMenuListener(new PopupMenuListenerWithMouseLocation((JComponent)homeController3D.getView()) {
        {
          selectObjectMenuItem.addActionListener(new ActionListener() {
              public void actionPerformed(ActionEvent ev) {
                if ((ev.getModifiers() & ActionEvent.SHIFT_MASK) == ActionEvent.SHIFT_MASK) {
                  planController.toggleItemSelection(selectableItem);
                } else {
                  planController.selectItem(selectableItem);
                  if (selectableItem instanceof Elevatable
                      && !((Elevatable)selectableItem).isAtLevel(home.getSelectedLevel())) {
                    planController.setSelectedLevel(((Elevatable)selectableItem).getLevel());
                  }
                  planController.getView().makeSelectionVisible();
                }
              }
            });
        }

        private Selectable selectableItem;

        public void popupMenuWillBecomeVisible(PopupMenuEvent ev) {
          super.popupMenuWillBecomeVisible(ev);
          Point mouseLocation = getMouseLocation();
          if (mouseLocation != null
              && planController != null
              && !planController.isModificationState()) {
            this.selectableItem = homeController3D.getView() instanceof View3D
                ? ((View3D)homeController3D.getView()).getClosestSelectableItemAt(mouseLocation.x, mouseLocation.y)
                : null;
          } else {
            this.selectableItem = null;
          }
          getActionMap().get(ActionType.SELECT_OBJECT).setEnabled(this.selectableItem != null);
          getActionMap().get(ActionType.TOGGLE_SELECTION).setEnabled(this.selectableItem != null);
        }

        public void popupMenuWillBecomeInvisible(PopupMenuEvent ev) {
        }

        public void popupMenuCanceled(PopupMenuEvent ev) {
        }
      });
  }

  /**
   * Preferences property listener bound to this component with a weak reference to avoid
   * strong link between preferences and this component.
   */
  private static class RulersVisibilityChangeListener implements PropertyChangeListener {
    private WeakReference<HomePane>       homePane;
    private WeakReference<JScrollPane>    planScrollPane;
    private WeakReference<HomeController> controller;

    public RulersVisibilityChangeListener(HomePane homePane,
                                          JScrollPane planScrollPane,
                                          HomeController controller) {
      this.homePane = new WeakReference<HomePane>(homePane);
      this.planScrollPane = new WeakReference<JScrollPane>(planScrollPane);
      this.controller = new WeakReference<HomeController>(controller);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from preferences
      HomePane homePane = this.homePane.get();
      JScrollPane planScrollPane = this.planScrollPane.get();
      HomeController controller = this.controller.get();
      if (homePane == null
          || planScrollPane == null
          || controller == null) {
        ((UserPreferences)ev.getSource()).removePropertyChangeListener(
            UserPreferences.Property.RULERS_VISIBLE, this);
      } else {
        homePane.setPlanRulersVisible(planScrollPane, controller, (Boolean)ev.getNewValue());
      }
    }
  }

  /**
   * Sets the rulers visible in plan view.
   */
  private void setPlanRulersVisible(JScrollPane planScrollPane,
                                    HomeController controller, boolean visible) {
    if (visible) {
      // Change column and row header views
      planScrollPane.setColumnHeaderView(
          (JComponent)controller.getPlanController().getHorizontalRulerView());
      planScrollPane.setRowHeaderView(
          (JComponent)controller.getPlanController().getVerticalRulerView());
    } else {
      planScrollPane.setColumnHeaderView(null);
      planScrollPane.setRowHeaderView(null);
    }
  }

  /**
   * Adds to <code>view</code> a mouse listener that disables all menu items of
   * <code>menuBar</code> during a drag and drop operation in <code>view</code>.
   */
  private void disableMenuItemsDuringDragAndDrop(View view,
                                                 final JMenuBar menuBar) {
    class MouseAndFocusListener extends MouseAdapter implements FocusListener {
      @Override
      public void mousePressed(MouseEvent ev) {
        if (SwingUtilities.isLeftMouseButton(ev)) {
          setMenusEnabled(menuBar, false);
        }
      }

      @Override
      public void mouseReleased(MouseEvent ev) {
        if (SwingUtilities.isLeftMouseButton(ev)) {
          setMenusEnabled(menuBar, true);
        }
      }

      // Need to take into account focus events because a mouse released event
      // isn't dispatched when the component loses focus
      public void focusGained(FocusEvent ev) {
        setMenusEnabled(menuBar, true);
      }

      public void focusLost(FocusEvent ev) {
        setMenusEnabled(menuBar, true);
      }

      /**
       * Enables or disables the menu items of the given menu bar.
       */
      private void setMenusEnabled(final JMenuBar menuBar, final boolean enabled) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
              for (int i = 0, n = menuBar.getMenuCount(); i < n; i++) {
                setMenuItemsEnabled(menuBar.getMenu(i), enabled);
              }
            }
          });
      }

      /**
       * Enables or disables the menu items of the given <code>menu</code>.
       */
      private void setMenuItemsEnabled(JMenu menu, boolean enabled) {
        for (int i = 0, n = menu.getItemCount(); i < n; i++) {
          JMenuItem item = menu.getItem(i);
          if (item instanceof JMenu) {
            setMenuItemsEnabled((JMenu)item, enabled);
          } else if (item != null) {
            // Some menu items (e.g. the Display 3D view toggle) are driven by a
            // listener rather than an Action; getAction() is null for those, so
            // re-enable them directly instead of throwing and aborting the loop,
            // which would leave every later menu (Tools, Help) stuck disabled.
            Action action = item.getAction();
            item.setEnabled(enabled
                ? action == null || action.isEnabled()
                : false);
          }
        }
      }
    };

    MouseAndFocusListener listener = new MouseAndFocusListener();
    if (view != null) {
      ((JComponent)view).addMouseListener(listener);
      ((JComponent)view).addFocusListener(listener);
    }
  }

  /**
   * Detaches the given <code>view</code> from home view.
   */
  public void detachView(final View view) {
    if (!Boolean.parseBoolean(home.getProperty(view.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY))) {
      JComponent component = (JComponent)view;
      Container parent = component.getParent();
      if (parent instanceof JViewport) {
        component = (JComponent)parent.getParent();
        parent = component.getParent();
      }

      float dividerLocation;
      if (parent instanceof JSplitPane) {
        JSplitPane splitPane = (JSplitPane)parent;
        if (splitPane.getOrientation() == JSplitPane.VERTICAL_SPLIT) {
          dividerLocation = (float)splitPane.getDividerLocation()
              / (splitPane.getHeight() - splitPane.getDividerSize());
        } else {
          dividerLocation = (float)splitPane.getDividerLocation()
            / (splitPane.getWidth() - splitPane.getDividerSize());
        }
      } else {
        dividerLocation = -1;
      }

      Number dialogX = this.home.getNumericProperty(view.getClass().getName() + DETACHED_VIEW_X_VISUAL_PROPERTY);
      Number dialogY = this.home.getNumericProperty(view.getClass().getName() + DETACHED_VIEW_Y_VISUAL_PROPERTY);
      Number dialogWidth = this.home.getNumericProperty(view.getClass().getName() + DETACHED_VIEW_WIDTH_VISUAL_PROPERTY);
      Number dialogHeight = this.home.getNumericProperty(view.getClass().getName() + DETACHED_VIEW_HEIGHT_VISUAL_PROPERTY);
      if (dialogX != null && dialogY != null && dialogWidth != null && dialogHeight != null) {
        detachView(view, dialogX.intValue(), dialogY.intValue(), dialogWidth.intValue(), dialogHeight.intValue());
      } else {
        Point componentLocation = new Point();
        Dimension componentSize = component.getSize();
        Dimension preferredSize = component.getPreferredSize();
        SwingUtilities.convertPointToScreen(componentLocation, component);

        Insets insets = new JDialog().getInsets();
        detachView(view, componentLocation.x - insets.left,
            componentLocation.y - insets.top,
            (componentSize.width == 0 || componentSize.height == 0 ? Math.max(preferredSize.width, componentSize.width) : componentSize.width) + insets.left + insets.right,
            (componentSize.width == 0 || componentSize.height == 0 ? Math.max(preferredSize.height, componentSize.height) : componentSize.height) + insets.top + insets.bottom);
      }
      if (dividerLocation != -1) {
        this.controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_DIVIDER_LOCATION_VISUAL_PROPERTY, String.valueOf(dividerLocation));
      }
    }
  }

  /**
   * Detaches a <code>view</code> at the given location and size.
   */
  private void detachView(final View view, int x, int y, int width, int height) {
    JComponent component = (JComponent)view;
    Container parent = component.getParent();
    if (parent instanceof JViewport) {
      component = (JComponent)parent.getParent();
      parent = component.getParent();
    }

    // Replace component by a dummy panel to find easily where to attach back the component
    final JPanel dummyPanel = new JPanel();
    dummyPanel.setMaximumSize(new Dimension());
    dummyPanel.setMinimumSize(new Dimension());
    dummyPanel.setName(view.getClass().getName());
    dummyPanel.setBorder(component.getBorder());

    if (parent instanceof JSplitPane) {
      final JSplitPane splitPane = (JSplitPane)parent;
      splitPane.setDividerSize(0);
      final float dividerLocation;
      if (splitPane.getLeftComponent() == component) {
        splitPane.setLeftComponent(dummyPanel);
        dividerLocation = 0f;
      } else {
        splitPane.setRightComponent(dummyPanel);
        dividerLocation = 1f;
      }
      splitPane.setDividerLocation(dividerLocation);
      dummyPanel.addComponentListener(new ComponentAdapter() {
          @Override
          public void componentResized(ComponentEvent ev) {
            // Force divider location even if maximum size is set to zero
            // to ensure the dummy panel won't appear
            dummyPanel.removeComponentListener(this);
            splitPane.setDividerLocation(dividerLocation);
            dummyPanel.addComponentListener(this);
          }
        });
    } else {
      int componentIndex = parent.getComponentZOrder(component);
      parent.remove(componentIndex);
      parent.add(dummyPanel, componentIndex);
    }

    // Display view in a separate non modal dialog
    Window window = SwingUtilities.getWindowAncestor(this);
    if (!(window instanceof Frame)) {
      window = JOptionPane.getRootFrame();
    }
    Frame defaultFrame = (Frame)window;
    // Create a dialog with the same title as home frame
    final Window separateWindow;
    if (OperatingSystem.isMacOSX()
        && OperatingSystem.isJavaVersionGreaterOrEqual("1.7")
        && GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices().length > 1) {
      // Under Mac OS X, handle separate window with a JFrame in multiple screens environment
      // because a separate JDialog instance displaying a 3D view jumps back to the screen
      // where the main window is displayed when a modification dialog is opened
      final JFrame separateFrame = new JFrame(defaultFrame.getTitle(), defaultFrame.getGraphicsConfiguration());
      separateFrame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
      if (defaultFrame instanceof JFrame) {
        separateFrame.setJMenuBar(createMenuBar(this.home, this.preferences, this.controller));
      }
      try {
        // Call Java 1.6 setIconImages by reflection to ensure the iconnable frame will have a good icon
        JFrame.class.getMethod("setIconImages", List.class).invoke(separateFrame,
            JFrame.class.getMethod("getIconImages").invoke(defaultFrame));
      } catch (Exception ex) {
        ex.printStackTrace();
      }
      // Close separate frame when main frame is closed
      defaultFrame.addWindowListener(new WindowAdapter() {
          @Override
          public void windowClosed(WindowEvent ev) {
            separateFrame.dispose();
            ev.getWindow().removeWindowListener(this);
          }
        });
      separateWindow = separateFrame;
    } else {
      JDialog separateDialog = new JDialog(defaultFrame, defaultFrame.getTitle(), false);
      separateDialog.setResizable(true);
      separateDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
      // Copy action map and input map to enable shortcuts in the window
      ActionMap actionMap = getActionMap();
      separateDialog.getRootPane().setActionMap(actionMap);
      InputMap inputMap = separateDialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
      for (Object key : actionMap.allKeys()) {
        Action action = actionMap.get(key);
        KeyStroke accelerator = (KeyStroke)action.getValue(Action.ACCELERATOR_KEY);
        if (key != ActionType.CLOSE
            && key != ActionType.DETACH_3D_VIEW
            && (key != ActionType.EXIT || !OperatingSystem.isMacOSX())
            && accelerator != null) {
          inputMap.put(accelerator, key);
        }
      }
      separateWindow = separateDialog;
    }

    defaultFrame.addPropertyChangeListener("title", new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (separateWindow instanceof JFrame) {
            ((JFrame)separateWindow).setTitle((String)ev.getNewValue());
          } else {
            ((JDialog)separateWindow).setTitle((String)ev.getNewValue());
          }
        }
      });
    final JRootPane separateRootPane = ((RootPaneContainer)separateWindow).getRootPane();
    if (defaultFrame instanceof RootPaneContainer) {
      // Use same document modified indicator
      if (OperatingSystem.isMacOSXLeopardOrSuperior()) {
        ((RootPaneContainer)defaultFrame).getRootPane().addPropertyChangeListener("Window.documentModified", new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            separateRootPane.putClientProperty("Window.documentModified", ev.getNewValue());
          }
        });
      } else if (OperatingSystem.isMacOSX()) {
        ((RootPaneContainer)defaultFrame).getRootPane().addPropertyChangeListener("windowModified", new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              separateRootPane.putClientProperty("windowModified", ev.getNewValue());
            }
          });
      }
    }

    separateRootPane.setContentPane(component);
    separateWindow.addWindowListener(new WindowAdapter() {
        @Override
        public void windowClosing(WindowEvent ev) {
          controller.attachView(view);
        }
      });
    separateWindow.addComponentListener(new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent ev) {
          if (fullScreenView3D) {
            // The place of the window when it isn't full screen is the one to keep
            return;
          }
          controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_WIDTH_VISUAL_PROPERTY, String.valueOf(separateWindow.getWidth()));
          controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_HEIGHT_VISUAL_PROPERTY, String.valueOf(separateWindow.getHeight()));
        }

        @Override
        public void componentMoved(ComponentEvent ev) {
          if (fullScreenView3D) {
            return;
          }
          controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_X_VISUAL_PROPERTY, String.valueOf(separateWindow.getX()));
          controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_Y_VISUAL_PROPERTY, String.valueOf(separateWindow.getY()));
        }
      });

    // Keep the window large enough to be grabbed and resized
    Dimension minimumSize = new Dimension(200, 150);
    separateWindow.setMinimumSize(minimumSize);
    width = Math.max(width, minimumSize.width);
    height = Math.max(height, minimumSize.height);
    separateWindow.setBounds(x, y, width, height);
    separateWindow.setLocationByPlatform(!isRectanglePartiallyVisible(x, y, width, height));
    separateWindow.setVisible(true);

    this.controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY, Boolean.TRUE.toString());
  }

  /**
   * Returns <code>true</code> if at least 10% of the given rectangle is partially visible at screen.
   */
  private boolean isRectanglePartiallyVisible(int x, int y, int width, int height) {
    Area rectangle = new Area(new Rectangle(x, y, width, height));
    GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
    for (GraphicsDevice device : environment.getScreenDevices()) {
      Area intersectionArea = new Area(device.getDefaultConfiguration().getBounds());
      intersectionArea.intersect(rectangle);
      Rectangle intersectionBounds = intersectionArea.getBounds();
      if (intersectionBounds.getWidth() * intersectionBounds.getHeight() >= width * height / 10) {
        return true;
      }
    }
    return false;
  }

  /**
   * Attaches the given <code>view</code> to home view.
   */
  public void attachView(final View view) {
    if (Boolean.parseBoolean(home.getProperty(view.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY))) {
      this.controller.setHomeProperty(view.getClass().getName() + DETACHED_VIEW_VISUAL_PROPERTY, String.valueOf(false));

      JComponent dummyComponent = (JComponent)findChild(this, view.getClass().getName());
      if (dummyComponent != null) {
        // First dispose detached view window to avoid possible issues on multiple screens graphics environment
        JComponent component = (JComponent)view;
        Window window = SwingUtilities.getWindowAncestor(component);
        ((RootPaneContainer)window).getRootPane().setActionMap(null);
        window.dispose();
        // Replace dummy component by attached view
        component.setBorder(dummyComponent.getBorder());
        Container parent = dummyComponent.getParent();
        if (parent instanceof JSplitPane) {
          JSplitPane splitPane = (JSplitPane)parent;
          splitPane.setDividerSize(UIManager.getInt("SplitPane.dividerSize"));
          Number dividerLocation = this.home.getNumericProperty(
              view.getClass().getName() + DETACHED_VIEW_DIVIDER_LOCATION_VISUAL_PROPERTY);
          if (dividerLocation != null) {
            splitPane.setDividerLocation(dividerLocation.floatValue());
          }
          if (splitPane.getLeftComponent() == dummyComponent) {
            splitPane.setLeftComponent(component);
          } else {
            splitPane.setRightComponent(component);
          }
        } else {
          int componentIndex = parent.getComponentZOrder(dummyComponent);
          parent.remove(componentIndex);
          parent.add(component, componentIndex);
        }
      }
    }
  }

  /**
   * Returns among <code>parent</code> children the first child with the given name.
   */
  private Component findChild(Container parent, String childName) {
    for (int i = 0; i < parent.getComponentCount(); i++) {
      Component child = parent.getComponent(i);
      if (childName.equals(child.getName())) {
        return child;
      } else if (child instanceof Container) {
        child = findChild((Container)child, childName);
        if (child != null) {
          return child;
        }
      }
    }
    return null;
  }

  /**
   * Displays a content chooser open dialog to choose the name of a home.
   */
  public String showOpenDialog() {
    return this.controller.getContentManager().showOpenDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "openHomeDialog.title"),
        ContentManager.ContentType.SWEET_HOME_3D);
  }

  /**
   * Displays a dialog to let the user choose a home example.
   */
  public String showNewHomeFromExampleDialog() {
    String message = this.preferences.getLocalizedString(HomePane.class, "newHomeFromExample.message");
    String title = this.preferences.getLocalizedString(HomePane.class, "newHomeFromExample.title");
    final String useSelectedHome = this.preferences.getLocalizedString(HomePane.class, "newHomeFromExample.useSelectedExample");
    String findMoreExamples = this.preferences.getLocalizedString(HomePane.class, "newHomeFromExample.findMoreExamples");
    String cancel = this.preferences.getLocalizedString(HomePane.class, "newHomeFromExample.cancel");
    final JList homeExamplesList = new JList(this.preferences.getHomeExamples().toArray()) {
        @Override
        public String getToolTipText(MouseEvent ev) {
          int index = locationToIndex(ev.getPoint());
          // Display full name in tool tip in case label renderer is too short
          return index != -1
              ? ((HomeDescriptor)getModel().getElementAt(index)).getName()
              : null;
        }
      };
    homeExamplesList.setSelectionModel(new DefaultListSelectionModel() {
        @Override
        public void removeSelectionInterval(int index0, int index1) {
          // Do nothing, to avoid empty selection in case of Ctrl or cmd + click
        }
      });
    homeExamplesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    homeExamplesList.setSelectedIndex(0);
    homeExamplesList.setLayoutOrientation(JList.HORIZONTAL_WRAP);
    homeExamplesList.setVisibleRowCount(3);
    final int iconWidth = (int)(192 * SwingTools.getResolutionScale());
    homeExamplesList.setFixedCellWidth(iconWidth + 8);
    homeExamplesList.setCellRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected,
                                                      boolean cellHasFocus) {
          HomeDescriptor home = (HomeDescriptor)value;
          super.getListCellRendererComponent(list, home.getName(), index, isSelected, cellHasFocus);
          setIcon(IconManager.getInstance().getIcon(home.getIcon(), iconWidth * 3 / 4, homeExamplesList));
          setHorizontalAlignment(CENTER);
          setHorizontalTextPosition(CENTER);
          setVerticalTextPosition(BOTTOM);
          setBorder(BorderFactory.createCompoundBorder(getBorder(), BorderFactory.createEmptyBorder(2, 0, 2, 0)));
          return this;
        }
      });
    homeExamplesList.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent ev) {
          if (ev.getClickCount() == 2) {
            ((JOptionPane)SwingUtilities.getAncestorOfClass(JOptionPane.class, ev.getComponent())).setValue(useSelectedHome);
          }
        }
      });

    JPanel panel = new JPanel(new GridBagLayout());
    panel.add(new JLabel(message), new GridBagConstraints(
        0, 0, 1, 1, 0, 0, GridBagConstraints.LINE_START,
        GridBagConstraints.NONE, new Insets(0, 0, (int)(5 * SwingTools.getResolutionScale()), 0), 0, 0));
    panel.add(new JScrollPane(homeExamplesList), new GridBagConstraints(
        0, 1, 1, 1, 0, 0, GridBagConstraints.CENTER,
        GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0));

    Object [] options = findMoreExamples.length() > 0
        ? new Object [] {useSelectedHome, findMoreExamples, cancel}
        : new Object [] {useSelectedHome, cancel};
    int option = JOptionPane.showOptionDialog(this, panel, title,
        findMoreExamples.length() > 0 ? JOptionPane.YES_NO_CANCEL_OPTION : JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE,
        null, options, useSelectedHome);
    switch (option) {
      // Convert showOptionDialog answer to SaveAnswer enum constants
      case JOptionPane.YES_OPTION :
        Content homeContent = ((HomeDescriptor)homeExamplesList.getSelectedValue()).getContent();
        return homeContent instanceof URLContent
            ? ((URLContent)homeContent).getURL().toString()
            : null;
      case JOptionPane.NO_OPTION :
        if (findMoreExamples.length() > 0) {
          String findModelsUrl = preferences.getLocalizedString(HomePane.class, "findMoreExamples.url");
          boolean documentShown = false;
          try {
            // Display Find more demos (gallery) page in browser
            documentShown = SwingTools.showDocumentInBrowser(new URL(findModelsUrl));
          } catch (MalformedURLException ex) {
            // Document isn't shown
          }
          if (!documentShown) {
            // If the document wasn't shown, display a message
            // with a copiable URL in a message box
            JTextArea findMoreExamplesMessageTextArea = new JTextArea(preferences.getLocalizedString(
                HomePane.class, "findMoreExamplesMessage.text"));
            String findMoreExamplesTitle = preferences.getLocalizedString(
                HomePane.class, "findMoreExamplesMessage.title");
            findMoreExamplesMessageTextArea.setEditable(false);
            findMoreExamplesMessageTextArea.setOpaque(false);
            SwingTools.showMessageDialog(this,
                findMoreExamplesMessageTextArea, findMoreExamplesTitle, JOptionPane.INFORMATION_MESSAGE);
          }
        }
        // No break
      default :
        return null;
    }
  }

  /**
   * Displays a dialog that lets user choose what he wants to do with a damaged home he tries to open it.
   * @return {@link com.eteks.sweethome3d.viewcontroller.HomeView.OpenDamagedHomeAnswer#REMOVE_DAMAGED_ITEMS}
   * if the user chose to remove damaged items,
   * {@link com.eteks.sweethome3d.viewcontroller.HomeView.OpenDamagedHomeAnswer#REPLACE_DAMAGED_ITEMS}
   * if he doesn't want to replace damaged items by red images and red boxes,
   * or {@link com.eteks.sweethome3d.viewcontroller.HomeView.OpenDamagedHomeAnswer#DO_NOT_OPEN_HOME}
   * if he doesn't want to open damaged home.
   */
  public OpenDamagedHomeAnswer confirmOpenDamagedHome(String homeName,
                                                      Home damagedHome,
                                                      List<Content> invalidContent) {
    // Retrieve displayed text in buttons and message
    String message = this.preferences.getLocalizedString(HomePane.class, "openDamagedHome.message",
        homeName, Math.max(1, invalidContent.size()));
    String title = this.preferences.getLocalizedString(HomePane.class, "openDamagedHome.title");
    String removeDamagedItems = this.preferences.getLocalizedString(HomePane.class, "openDamagedHome.removeDamagedItems");
    String replaceDamagedItems = this.preferences.getLocalizedString(HomePane.class, "openDamagedHome.replaceDamagedItems");
    String doNotOpenHome = this.preferences.getLocalizedString(HomePane.class, "openDamagedHome.doNotOpenHome");

    switch (SwingTools.showOptionDialog(this, message, title,
        JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE,
        new Object [] {removeDamagedItems, replaceDamagedItems, doNotOpenHome}, doNotOpenHome)) {
      // Convert showOptionDialog answer to SaveAnswer enum constants
      case JOptionPane.YES_OPTION:
        return OpenDamagedHomeAnswer.REMOVE_DAMAGED_ITEMS;
      case JOptionPane.NO_OPTION:
        return OpenDamagedHomeAnswer.REPLACE_DAMAGED_ITEMS;
      default : return OpenDamagedHomeAnswer.DO_NOT_OPEN_HOME;
    }
  }

  /**
   * Displays a content chooser open dialog to choose a language library.
   */
  public String showImportLanguageLibraryDialog() {
    return this.controller.getContentManager().showOpenDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "importLanguageLibraryDialog.title"),
        ContentManager.ContentType.LANGUAGE_LIBRARY);
  }

  /**
   * Displays a dialog that lets user choose whether he wants to overwrite
   * an existing language library or not.
   */
  public boolean confirmReplaceLanguageLibrary(String languageLibraryName) {
    // Retrieve displayed text in buttons and message
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceLanguageLibrary.message",
        this.controller.getContentManager().getPresentationName(languageLibraryName, ContentManager.ContentType.LANGUAGE_LIBRARY));
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceLanguageLibrary.title");
    String replace = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceLanguageLibrary.replace");
    String doNotReplace = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceLanguageLibrary.doNotReplace");

    return SwingTools.showOptionDialog(this,
        message, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {replace, doNotReplace}, doNotReplace) == JOptionPane.OK_OPTION;
  }

  /**
   * Displays a content chooser open dialog to choose a furniture library.
   */
  public String showImportFurnitureLibraryDialog() {
    return this.controller.getContentManager().showOpenDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "importFurnitureLibraryDialog.title"),
        ContentManager.ContentType.FURNITURE_LIBRARY);
  }

  /**
   * Displays a dialog that lets user choose whether he wants to overwrite
   * an existing furniture library or not.
   */
  public boolean confirmReplaceFurnitureLibrary(String furnitureLibraryName) {
    // Retrieve displayed text in buttons and message
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceFurnitureLibrary.message",
        this.controller.getContentManager().getPresentationName(furnitureLibraryName, ContentManager.ContentType.FURNITURE_LIBRARY));
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceFurnitureLibrary.title");
    String replace = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceFurnitureLibrary.replace");
    String doNotReplace = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceFurnitureLibrary.doNotReplace");

    return SwingTools.showOptionDialog(this,
        message, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {replace, doNotReplace}, doNotReplace) == JOptionPane.OK_OPTION;
  }

  /**
   * Displays a content chooser open dialog to choose a textures library.
   */
  public String showImportTexturesLibraryDialog() {
    return this.controller.getContentManager().showOpenDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "importTexturesLibraryDialog.title"),
        ContentManager.ContentType.TEXTURES_LIBRARY);
  }

  /**
   * Displays a dialog that lets user choose whether he wants to overwrite
   * an existing textures library or not.
   */
  public boolean confirmReplaceTexturesLibrary(String texturesLibraryName) {
    // Retrieve displayed text in buttons and message
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceTexturesLibrary.message",
        this.controller.getContentManager().getPresentationName(texturesLibraryName, ContentManager.ContentType.TEXTURES_LIBRARY));
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceTexturesLibrary.title");
    String replace = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceTexturesLibrary.replace");
    String doNotReplace = this.preferences.getLocalizedString(HomePane.class, "confirmReplaceTexturesLibrary.doNotReplace");

    return SwingTools.showOptionDialog(this,
        message, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {replace, doNotReplace}, doNotReplace) == JOptionPane.OK_OPTION;
  }

  /**
   * Displays a dialog that lets user choose whether he wants to overwrite
   * an existing plug-in or not.
   */
  public boolean confirmReplacePlugin(String pluginName) {
    // Retrieve displayed text in buttons and message
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmReplacePlugin.message",
        this.controller.getContentManager().getPresentationName(pluginName, ContentManager.ContentType.PLUGIN));
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmReplacePlugin.title");
    String replace = this.preferences.getLocalizedString(HomePane.class, "confirmReplacePlugin.replace");
    String doNotReplace = this.preferences.getLocalizedString(HomePane.class, "confirmReplacePlugin.doNotReplace");

    return SwingTools.showOptionDialog(this,
        message, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {replace, doNotReplace}, doNotReplace) == JOptionPane.OK_OPTION;
  }

  /**
   * Displays a content chooser save dialog to choose the name of a home.
   */
  public String showSaveDialog(String homeName) {
    return this.controller.getContentManager().showSaveDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "saveHomeDialog.title"),
        ContentManager.ContentType.SWEET_HOME_3D, homeName);
  }

  /**
   * Displays <code>message</code> in an error message box.
   */
  public void showError(String message) {
    String title = this.preferences.getLocalizedString(HomePane.class, "error.title");
    SwingTools.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
  }

  /**
   * Displays <code>message</code> in a message box.
   */
  public void showMessage(String message) {
    String title = this.preferences.getLocalizedString(HomePane.class, "message.title");
    SwingTools.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
  }

  /**
   * Displays the tip matching <code>actionTipKey</code> and
   * returns <code>true</code> if the user chose not to display again the tip.
   */
  public boolean showActionTipMessage(String actionTipKey) {
    String title = this.preferences.getLocalizedString(HomePane.class, actionTipKey + ".tipTitle");
    String message = this.preferences.getLocalizedString(HomePane.class, actionTipKey + ".tipMessage");
    if (message.length() > 0) {
      JPanel tipPanel = new JPanel(new GridBagLayout());

      JLabel messageLabel = new JLabel(message);
      tipPanel.add(messageLabel, new GridBagConstraints(
          0, 0, 1, 1, 0, 0, GridBagConstraints.NORTH,
          GridBagConstraints.NONE, new Insets(0, 0, 10, 0), 0, 0));

      // Add a check box that lets user choose whether he wants to display again the tip or not
      JCheckBox doNotDisplayTipCheckBox = new JCheckBox(
          SwingTools.getLocalizedLabelText(this.preferences, HomePane.class, "doNotDisplayTipCheckBox.text"));
      if (!OperatingSystem.isMacOSX()) {
        doNotDisplayTipCheckBox.setMnemonic(KeyStroke.getKeyStroke(
            this.preferences.getLocalizedString(HomePane.class, "doNotDisplayTipCheckBox.mnemonic")).getKeyCode());
      }
      tipPanel.add(doNotDisplayTipCheckBox, new GridBagConstraints(
          0, 1, 1, 1, 0, 1, GridBagConstraints.CENTER,
          GridBagConstraints.NONE, new Insets(0, 0, (int)(5 * SwingTools.getResolutionScale()), 0), 0, 0));

      SwingTools.showMessageDialog(this, tipPanel, title,
          JOptionPane.INFORMATION_MESSAGE, doNotDisplayTipCheckBox);
      return doNotDisplayTipCheckBox.isSelected();
    } else {
      // Ignore untranslated tips
      return true;
    }
  }

  /**
   * Displays a dialog that lets user choose whether he wants to save
   * the current home or not.
   * @return {@link com.eteks.sweethome3d.viewcontroller.HomeView.SaveAnswer#SAVE}
   * if the user chose to save home,
   * {@link com.eteks.sweethome3d.viewcontroller.HomeView.SaveAnswer#DO_NOT_SAVE}
   * if he doesn't want to save home,
   * or {@link com.eteks.sweethome3d.viewcontroller.HomeView.SaveAnswer#CANCEL}
   * if he doesn't want to continue current operation.
   */
  public SaveAnswer confirmSave(String homeName) {
    // Retrieve displayed text in buttons and message
    String message;
    if (homeName != null) {
      message = this.preferences.getLocalizedString(HomePane.class, "confirmSave.message",
          "\"" + this.controller.getContentManager().getPresentationName(
              homeName, ContentManager.ContentType.SWEET_HOME_3D) + "\"");
    } else {
      message = this.preferences.getLocalizedString(HomePane.class, "confirmSave.message", "");
    }

    String title = this.preferences.getLocalizedString(HomePane.class, "confirmSave.title");
    String save = this.preferences.getLocalizedString(HomePane.class, "confirmSave.save");
    String doNotSave = this.preferences.getLocalizedString(HomePane.class, "confirmSave.doNotSave");
    String cancel = this.preferences.getLocalizedString(HomePane.class, "confirmSave.cancel");

    switch (SwingTools.showOptionDialog(this, message, title,
        JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {save, doNotSave, cancel}, save)) {
      // Convert showOptionDialog answer to SaveAnswer enum constants
      case JOptionPane.YES_OPTION:
        return SaveAnswer.SAVE;
      case JOptionPane.NO_OPTION:
        return SaveAnswer.DO_NOT_SAVE;
      default : return SaveAnswer.CANCEL;
    }
  }

  /**
   * Displays a dialog that let user choose whether he wants to save
   * a home that was created with a newer version of Sweet Home 3D.
   * @return <code>true</code> if user confirmed to save.
   */
  public boolean confirmSaveNewerHome(String homeName) {
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmSaveNewerHome.message",
        this.controller.getContentManager().getPresentationName(
            homeName, ContentManager.ContentType.SWEET_HOME_3D));
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmSaveNewerHome.title");
    String save = this.preferences.getLocalizedString(HomePane.class, "confirmSaveNewerHome.save");
    String doNotSave = this.preferences.getLocalizedString(HomePane.class, "confirmSaveNewerHome.doNotSave");

    return SwingTools.showOptionDialog(this, message, title,
        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {save, doNotSave}, doNotSave) == JOptionPane.YES_OPTION;
  }

  /**
   * Displays a dialog that let user choose whether he wants to exit
   * application or not.
   * @return <code>true</code> if user confirmed to exit.
   */
  public boolean confirmExit() {
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmExit.message");
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmExit.title");
    String quit = this.preferences.getLocalizedString(HomePane.class, "confirmExit.quit");
    String doNotQuit = this.preferences.getLocalizedString(HomePane.class, "confirmExit.doNotQuit");

    return SwingTools.showOptionDialog(this, message, title,
        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {quit, doNotQuit}, doNotQuit) == JOptionPane.YES_OPTION;
  }

  /**
   * Displays 3D rendering diagnostics: the active GPU/OpenGL device and a live
   * frame rate, plus a toggle for the on-canvas overlay. Helps confirm whether
   * the 3D view runs on the discrete GPU and how fast it renders.
   */
  private void showRenderingInformationDialog() {
    HomeComponent3D.RenderingStatistics statistics = HomeComponent3D.getRenderingStatistics();
    final JLabel framesPerSecondLabel = new JLabel();
    Object message;
    if (statistics == null) {
      message = "The 3D view hasn't rendered yet.\n"
          + "Open or switch to the 3D view, rotate it, then reopen this dialog.";
    } else {
      JLabel informationLabel = new JLabel("<html><table>"
          + "<tr><td><b>OpenGL vendor:</b></td><td>" + statistics.getOpenGLVendor() + "</td></tr>"
          + "<tr><td><b>OpenGL renderer (GPU):</b></td><td>" + statistics.getOpenGLRenderer() + "</td></tr>"
          + "<tr><td><b>OpenGL version:</b></td><td>" + statistics.getOpenGLVersion() + "</td></tr>"
          + "<tr><td><b>Scene antialiasing:</b></td><td>"
          + (statistics.isSceneAntialiasing() ? "available" : "unavailable") + "</td></tr>"
          + "</table></html>");
      final JCheckBox overlayCheckBox = new JCheckBox(
          "Show GPU/FPS overlay on the 3D view", HomeComponent3D.isStatisticsOverlayVisible());
      overlayCheckBox.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            HomeComponent3D.setStatisticsOverlayVisible(overlayCheckBox.isSelected());
          }
        });
      message = new Object [] {informationLabel, framesPerSecondLabel, overlayCheckBox};
    }

    // Refresh the frame rate while the dialog is open
    final Timer framesPerSecondTimer = new Timer(250, null);
    framesPerSecondTimer.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          HomeComponent3D.RenderingStatistics currentStatistics = HomeComponent3D.getRenderingStatistics();
          framesPerSecondLabel.setText("Frames per second: "
              + (currentStatistics != null ? Math.round(currentStatistics.getFramesPerSecond()) : 0));
        }
      });
    framesPerSecondTimer.start();
    try {
      JOptionPane.showMessageDialog(this, message, "3D rendering information",
          JOptionPane.INFORMATION_MESSAGE);
    } finally {
      framesPerSecondTimer.stop();
    }
  }

  private JDialog assistantDialog;

  /**
   * Displays the AI design assistant chat in a non-modal dialog.
   */
  private void showAssistantDialog() {
    if (this.assistantDialog != null && this.assistantDialog.isDisplayable()) {
      // Reuse the open assistant, so two conversations never edit the same home
      this.assistantDialog.setVisible(true);
      this.assistantDialog.toFront();
      return;
    }
    final AssistantPanel assistantPanel = new AssistantPanel(this.home, this.preferences, this.controller);
    final JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
        this.preferences.getLocalizedString(HomePane.class, "designAssistant"));
    dialog.add(assistantPanel);
    dialog.pack();
    dialog.setLocationRelativeTo(this);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    // Closing the assistant (or its home window) stops the request in progress
    dialog.addWindowListener(new WindowAdapter() {
        @Override
        public void windowClosed(WindowEvent ev) {
          assistantPanel.cancel();
          if (assistantDialog == dialog) {
            assistantDialog = null;
          }
        }
      });
    this.assistantDialog = dialog;
    dialog.setVisible(true);
  }

  private HomeMCPServer  mcpServer;
  private HomeMCPHandler mcpHandler;

  /**
   * Displays a dialog to start or stop the local MCP server that lets an MCP
   * client such as Claude read and edit this home, and shows how to connect to it.
   */
  private void showMCPServerDialog() {
    showMCPServerDialog(getMCPHandler());
  }

  /**
   * Shows what the program that supervises the application left to tell the user about an update,
   * in a window that doesn't stop the application: the MCP server must answer while it's shown.
   */
  private void showUpdateNotice(final String notice) {
    if (notice == null) {
      return;
    }
    EventQueue.invokeLater(new Runnable() {
        public void run() {
          JOptionPane optionPane = new JOptionPane("<html><body style='width: 380px'>"
              + notice.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>") + "</body></html>",
              JOptionPane.INFORMATION_MESSAGE);
          javax.swing.JDialog dialog = optionPane.createDialog(SwingUtilities.getRootPane(HomePane.this), "Sweet Home 3D");
          dialog.setModal(false);
          dialog.setVisible(true);
        }
      });
  }

  /**
   * Returns the handler of the requests of MCP clients for this home.
   */
  private HomeMCPHandler getMCPHandler() {
    if (this.mcpHandler == null) {
      this.mcpHandler = new HomeMCPHandler(this.home, this.preferences, this.controller,
          this.controller != null ? this.controller.getVersion() : null);
      this.mcpHandler.setImageProvider(new HomeMCPHandler.ImageProvider() {
          public byte [] getPlanImage(int maxSize, Level level, float [] area) {
            return level == null && area == null
                ? createPlanImage(maxSize)
                : createPlanImage(home, maxSize, level, area);
          }

          public byte [] getPlanImage(Home drawnHome, int maxSize, Level level, float [] area) {
            return createPlanImage(drawnHome, maxSize, level, area);
          }

          public HomeMCPHandler.Image3D get3DImage(HomeMCPHandler.Image3DRequest request) {
            return create3DImage(request);
          }

          @Override
          public List<List<HomeMCPHandler.IdentifiedItem>> identifyViews(List<com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose> poses,
                                                                         Level level, int width, int height, List<List<int []>> pixels) {
            return identify3DViews(poses, level, width, height, pixels);
          }

          public byte [] getCatalogImage(String name, boolean texture) {
            return createCatalogImage(name, texture);
          }

          public String get3DInfo() {
            return describe3DRenderers() + "\n" + describeView3DOptions();
          }

          @Override
          public String getNavigationLog(int count) {
            return NavigationLog.describe(count);
          }

          @Override
          public String setView(final Map<String, Object> options) {
            if (EventQueue.isDispatchThread()) {
              return setView3DOptions(options);
            }
            final String [] result = {null};
            try {
              EventQueue.invokeAndWait(new Runnable() {
                  public void run() {
                    result [0] = setView3DOptions(options);
                  }
                });
            } catch (InterruptedException ex) {
              Thread.currentThread().interrupt();
            } catch (java.lang.reflect.InvocationTargetException ex) {
              return null;
            }
            return result [0];
          }
        });
      this.mcpHandler.setImageComposer(new HomeMCPHandler.ImageComposer() {
          public byte [] compose(byte [] image, byte [] reference, boolean overlay, float opacity) {
            return composeImages(image, reference, overlay, opacity);
          }
        });
      this.mcpHandler.setTileComposer(new com.eteks.sweethome3d.viewcontroller.AssistantGisCommands.TileComposer() {
          public byte [] compose(byte [][] tiles, int columns, int rows, int tileSize, int [] crop, double rotation) throws IOException {
            return composeTiles(tiles, columns, rows, tileSize, crop, rotation);
          }
        });
      this.mcpHandler.setPlanOverlayPainter(new HomeMCPHandler.PlanOverlayPainter() {
          public byte [] paint(byte [] image, List<Object []> shapes) {
            return paintPlanOverlay(image, shapes);
          }

          public byte [] paint(int width, int height, List<Object []> shapes) {
            return paintDrawing(width, height, shapes);
          }
        });
      this.mcpHandler.setModelSizeProvider(new AssistantModelSizeProvider());
      this.mcpHandler.setModelInspector(new AssistantModelInspector());
      this.mcpHandler.setImageAnnotator(new HomeMCPHandler.ImageAnnotator() {
          public byte [] annotate(byte [] image, float [][] lines, String [] texts, float [][] textPlaces) {
            try {
              BufferedImage picture = ImageIO.read(new java.io.ByteArrayInputStream(image));
              Graphics2D g2D = picture.createGraphics();
              g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
              g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
              g2D.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.max(11, picture.getWidth() / 90)));
              java.awt.FontMetrics metrics = g2D.getFontMetrics();
              // White under black, to be read over any color
              for (int pass = 0; pass < 2; pass++) {
                g2D.setColor(pass == 0 ? new Color(255, 255, 255, 220) : new Color(20, 20, 20));
                g2D.setStroke(new java.awt.BasicStroke(pass == 0 ? 4f : 1.4f));
                for (float [] line : lines) {
                  g2D.draw(new java.awt.geom.Line2D.Float(line [0], line [1], line [2], line [3]));
                }
              }
              for (int i = 0; i < texts.length; i++) {
                int textWidth = metrics.stringWidth(texts [i]);
                float x = textPlaces [i][0] - textWidth / 2f;
                float y = textPlaces [i][1] + metrics.getAscent() / 2f - 1;
                g2D.setColor(new Color(255, 255, 255, 215));
                g2D.fill(new java.awt.geom.Rectangle2D.Float(x - 3, y - metrics.getAscent(), textWidth + 6, metrics.getHeight()));
                g2D.setColor(new Color(20, 20, 20));
                g2D.drawString(texts [i], x, y);
              }
              g2D.dispose();
              ByteArrayOutputStream out = new ByteArrayOutputStream();
              ImageIO.write(picture, "png", out);
              return out.toByteArray();
            } catch (IOException ex) {
              return null;
            }
          }
        });
      this.mcpHandler.setSunStudyView(new HomeMCPHandler.SunStudyView() {
          private HomeComponent3D getView3D() {
            Object view3D = controller != null ? controller.getHomeController3D().getView() : null;
            return view3D instanceof HomeComponent3D ? (HomeComponent3D)view3D : null;
          }

          public void showWindow(boolean visible) {
            if (visible) {
              SunStudyPanel.showDialog(HomePane.this, home, getView3D());
            } else {
              SunStudyPanel.closeDialog(HomePane.this);
            }
          }

          public void play(String animation) throws IOException {
            if (animation != null) {
              // The animation is the one of the window
              SunStudyPanel.showDialog(HomePane.this, home, getView3D());
            }
            SunStudyPanel panel = SunStudyPanel.getDisplayedPanel(HomePane.this);
            if (panel != null) {
              panel.play(animation);
            } else if (animation != null) {
              throw new IOException("The window of the sun couldn't be shown");
            }
          }

          public void setDisplay(Boolean openGL, Boolean shadows) {
            if (openGL != null) {
              HomeComponent3D.setOpenGLRendererSelected(openGL.booleanValue());
            }
            if (shadows != null) {
              HomeComponent3D.setOpenGLShadowsSelected(shadows.booleanValue());
            }
            HomeComponent3D view3D = getView3D();
            if (view3D != null) {
              view3D.updateRenderer();
            }
            SunStudyPanel panel = SunStudyPanel.getDisplayedPanel(HomePane.this);
            if (panel != null) {
              panel.update();
            }
          }

          public String describe() {
            SunStudyPanel panel = SunStudyPanel.getDisplayedPanel(HomePane.this);
            String animation = panel != null ? panel.getPlayedAnimation() : null;
            HomeComponent3D view3D = getView3D();
            String text = "The window \"Sun and shadows\" is " + (panel != null ? "open" : "closed")
                + (animation != null ? " and plays the " + animation : panel != null ? ", without animation" : "") + ". ";
            if (view3D == null) {
              text += "The 3D view isn't displayed.";
            } else if (view3D.isOpenGLRendererUsed()) {
              text += "The 3D view on screen is drawn by the OpenGL renderer, "
                  + (HomeComponent3D.isOpenGLShadowsSelected() ? "with shadows"
                      : "without shadows (\"shadows\":true shows them)")
                  + (home.getProperty(HomeComponent3D.SUN_FOLLOWS_TIME_PROPERTY) != null ? ", lit from the sun"
                      : ", with its own lights (the set_sun command with \"follow\":true lights it from the sun)")
                  + (home.getProperty(HomeComponent3D.SUN_FALSE_COLORS_PROPERTY) != null ? ", in false colors." : ".");
            } else {
              text += "The 3D view on screen is drawn by Java 3D, which shows no shadow and no false colors"
                  + (HomeComponent3D.isOpenGLRendererSelected() ? ": the OpenGL renderer is chosen but isn't available here."
                      : " (\"renderer\":\"opengl\" shows them).");
            }
            return text;
          }

          public byte [] createContactSheet(byte [][] images, String [] captions, int columns) {
            return HomePane.createContactSheet(images, captions, columns);
          }

          public byte [] createSunHoursImage(byte [][] masks, byte [] shading, double stepHours, double maximumHours,
                                             String title, float [] shares) {
            return HomePane.createSunHoursImage(masks, shading, stepHours, maximumHours, title, shares);
          }
        });
      this.mcpHandler.setSceneExporter(new HomeMCPHandler.SceneExporter() {
          public String exportForBlender(File folder) throws Exception {
            return HomePane.this.exportForBlender(folder).getAbsolutePath();
          }
        });
      this.mcpHandler.setHomeOperations(new HomeMCPHandler.HomeOperations() {
          public String export(String format, File target, Map<String, Object> options) throws Exception {
            return exportForMCP(format, target, options);
          }

          public String serve(Home otherHome) throws Exception {
            return serveWithMCP(otherHome);
          }

          public String startVisit(String mode) throws Exception {
            return startVisitForMCP(mode);
          }

          public boolean isShutdownAllowed() {
            try {
              return AppSession.isUpdateAllowed(OperatingSystem.getDefaultApplicationFolder());
            } catch (IOException ex) {
              return false;
            }
          }

          public boolean isServed(Home otherHome) {
            HomePane otherPane = HOME_PANES.get(otherHome);
            return otherPane != null && otherPane.mcpServer != null && otherPane.mcpServer.isRunning();
          }

          public HomeMCPHandler getHandler(Home otherHome) throws Exception {
            HomePane otherPane = HOME_PANES.get(otherHome);
            return otherPane != null ? otherPane.getMCPHandler() : null;
          }

          public void scratchHomeCreated() {
            watchScratchHomes();
          }
        });
    }
    return this.mcpHandler;
  }

  /**
   * Returns the PNG picture of the sun through a <code>day</code> or a <code>year</code>, or of the
   * <code>hours</code> of sun of the day, seen from the camera of the home and drawn as for MCP clients.
   */
  @SuppressWarnings("unchecked")
  private byte [] createSunStudyPicture(String sweep, String [] message) {
    try {
      Map<String, Object> response = (Map<String, Object>)com.eteks.sweethome3d.viewcontroller.JSONParser.parse(
          getMCPHandler().handle("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":"
              + "\"get_sun_study_image\",\"arguments\":{\"sweep\":\"" + sweep + "\","
              + ("hours".equals(sweep) ? "\"width\":1200,\"height\":750" : "\"width\":560,\"height\":350") + "}}}"));
      Map<String, Object> result = (Map<String, Object>)response.get("result");
      byte [] image = null;
      for (Object content : (List<Object>)result.get("content")) {
        Map<String, Object> item = (Map<String, Object>)content;
        if ("image".equals(item.get("type"))) {
          image = java.util.Base64.getDecoder().decode((String)item.get("data"));
        } else {
          message [0] = (String)item.get("text");
        }
      }
      return image;
    } catch (RuntimeException ex) {
      message [0] = "The picture couldn't be drawn: " + ex;
      return null;
    }
  }

  /**
   * Returns the PNG picture of the elevation of a side of the building, drawn as for MCP clients.
   */
  @SuppressWarnings("unchecked")
  private byte [] createElevationPicture(String side, boolean dimensions, String [] message) {
    try {
      Map<String, Object> response = (Map<String, Object>)com.eteks.sweethome3d.viewcontroller.JSONParser.parse(
          getMCPHandler().handle("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":"
              + "\"get_elevation_image\",\"arguments\":{\"side\":\"" + side + "\",\"width\":1600,\"height\":900,"
              + "\"dimensions\":" + dimensions + "}}}"));
      Map<String, Object> result = (Map<String, Object>)response.get("result");
      byte [] image = null;
      for (Object content : (List<Object>)result.get("content")) {
        Map<String, Object> item = (Map<String, Object>)content;
        if ("image".equals(item.get("type"))) {
          image = java.util.Base64.getDecoder().decode((String)item.get("data"));
        } else if (image == null) {
          message [0] = (String)item.get("text");
        }
      }
      return image;
    } catch (RuntimeException ex) {
      message [0] = "The elevation couldn't be drawn: " + ex;
      return null;
    }
  }

  /** The panes of the homes displayed, to find the one of a home. */
  private static final Map<Home, HomePane> HOME_PANES =
      java.util.Collections.synchronizedMap(new java.util.WeakHashMap<Home, HomePane>());

  /**
   * Writes the home in a file or a folder for an MCP client.
   */
  private String exportForMCP(String format, File target, Map<String, Object> options) throws Exception {
    if ("pdf".equals(format)) {
      printToPDF(target.getPath());
      return "Wrote the pages of the home (as File > Print to PDF) to " + target + ".";
    } else if ("svg".equals(format)) {
      exportToSVG(target.getPath());
      return "Wrote the plan of the selected level to " + target + ".";
    } else if ("csv".equals(format)) {
      exportToCSV(target.getPath());
      return "Wrote the furniture list to " + target + ".";
    } else if ("obj".equals(format)) {
      exportToOBJ(target.getPath());
      return "Wrote the 3D model to " + target + ", with its .mtl file and its textures beside it.";
    } else if ("panorama".equals(format)) {
      int width = options.get("width") instanceof Number
          ? Math.max(1024, Math.min(8192, ((Number)options.get("width")).intValue())) : 4096;
      String title = this.home.getName() != null
          ? new File(this.home.getName()).getName().replaceFirst("\\.[^.]*$", "") : "home";
      File folder = new File(target, title.replaceAll("[^A-Za-z0-9_-]+", "-") + "-panorama");
      for (int i = 2; folder.exists(); i++) {
        folder = new File(target, title.replaceAll("[^A-Za-z0-9_-]+", "-") + "-panorama-" + i);
      }
      if (!folder.mkdir()) {
        throw new IOException("Can't create " + folder);
      }
      PanoramaExporter.write(PanoramaExporter.render(this.home, width, false), folder, title);
      return "Wrote the 360 degree picture seen from the place of the virtual visitor, and its page, to " + folder + ".";
    } else {
      // The plug-in that exports the page is found by its name, as this package doesn't know it
      Object plugin = findPlugin("WebXRPreviewPlugin");
      if (plugin == null) {
        throw new IOException("The plug-in that exports web pages isn't loaded");
      }
      java.lang.reflect.Method method = plugin.getClass().getMethod("exportWebPage", Home.class, File.class);
      try {
        File folder = (File)method.invoke(plugin, this.home, target);
        return "Wrote the 3D web page of the home to " + folder + ": the folder shows the visit in a browser "
            + "with the launcher it holds, or once put on a web site.";
      } catch (java.lang.reflect.InvocationTargetException ex) {
        throw ex.getCause() instanceof Exception ? (Exception)ex.getCause() : ex;
      }
    }
  }

  /**
   * Returns the plug-in of this home whose class has the given simple name, or <code>null</code>.
   */
  private Object findPlugin(String className) {
    try {
      Object plugins = this.controller.getClass().getMethod("getPlugins").invoke(this.controller);
      if (plugins instanceof List) {
        for (Object plugin : (List<?>)plugins) {
          if (plugin.getClass().getSimpleName().equals(className)) {
            return plugin;
          }
        }
      }
    } catch (Exception ex) {
      // A controller without plug-ins
    }
    return null;
  }

  /**
   * Starts the visit of the home in the browser, as the items of the Tools menu do.
   */
  private String startVisitForMCP(String mode) throws Exception {
    Object plugin = findPlugin("WebXRPreviewPlugin");
    if (plugin == null) {
      throw new IOException("The plug-in of the visits isn't loaded");
    }
    String actionName = "game".equals(mode) ? "Game mode..." : "WebXR Preview...";
    Object actions = plugin.getClass().getMethod("getActions").invoke(plugin);
    for (int i = 0; i < java.lang.reflect.Array.getLength(actions); i++) {
      Object action = java.lang.reflect.Array.get(actions, i);
      Class<?> actionClass = Class.forName("com.eteks.sweethome3d.plugin.PluginAction");
      Object name = actionClass.getMethod("getPropertyValue",
          Class.forName("com.eteks.sweethome3d.plugin.PluginAction$Property")).invoke(action,
              Enum.valueOf((Class<Enum>)Class.forName("com.eteks.sweethome3d.plugin.PluginAction$Property"), "NAME"));
      if (actionName.equals(name)) {
        actionClass.getMethod("execute").invoke(action);
        return "Started " + ("game".equals(mode) ? "the game mode" : "the walk-through")
            + ": Sweet Home 3D prepares the visit and opens it in the web browser of the user, which takes some seconds.";
      }
    }
    throw new IOException("This visit isn't available");
  }

  private static javax.swing.Timer scratchHomesTimer;

  /**
   * Closes from time to time the scratch homes that MCP clients left without any call.
   */
  private static void watchScratchHomes() {
    if (scratchHomesTimer == null) {
      scratchHomesTimer = new javax.swing.Timer(60000, new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            if (HomeMCPHandler.closeIdleScratchHomes() == 0) {
              scratchHomesTimer.stop();
            }
          }
        });
    }
    if (!scratchHomesTimer.isRunning()) {
      scratchHomesTimer.start();
    }
  }

  /**
   * Makes the MCP server answer for another home open in the application.
   */
  private String serveWithMCP(Home otherHome) throws IOException {
    HomePane otherPane = HOME_PANES.get(otherHome);
    if (otherPane == null) {
      throw new IOException("The window of that home isn't displayed yet: try again");
    }
    HomeMCPHandler otherHandler = otherPane.getMCPHandler();
    otherHandler.setEditingAllowed(this.mcpHandler.isEditingAllowed());
    otherHandler.setSavingAllowed(this.mcpHandler.isSavingAllowed());
    otherHandler.setWebAccessAllowed(this.mcpHandler.isWebAccessAllowed());
    if (otherPane.mcpServer == null || !otherPane.mcpServer.isRunning()) {
      otherPane.startMCPServer();
    } else {
      // The program launched by the clients follows the port written last
      HomeMCPServer.writePort(OperatingSystem.getDefaultApplicationFolder(), otherPane.mcpServer.getPort());
    }
    return "This connection now reads and edits "
        + (otherHome.getName() != null ? otherHome.getName() : "the new home") + ", from your next call.";
  }

  private void showMCPServerDialog(final HomeMCPHandler mcpHandler) {
    File folder;
    try {
      folder = OperatingSystem.getDefaultApplicationFolder();
    } catch (IOException ex) {
      folder = new File(System.getProperty("user.home"));
    }
    final File applicationFolder = folder;
    final JLabel statusLabel = new JLabel();
    final JTextArea commandArea = new JTextArea(4, 48);
    commandArea.setEditable(false);
    commandArea.setLineWrap(true);
    commandArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, commandArea.getFont().getSize()));
    final JButton startStopButton = new JButton();
    final JButton copyButton = new JButton("Copy command");
    final JCheckBox editingCheckBox = new JCheckBox("Allow changes to this home (each one can be undone)",
        mcpHandler.isEditingAllowed());
    editingCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          mcpHandler.setEditingAllowed(editingCheckBox.isSelected());
        }
      });
    final JCheckBox savingCheckBox = new JCheckBox("Allow saving this home in its file, and replacing files",
        mcpHandler.isSavingAllowed());
    savingCheckBox.setToolTipText("<html>Without it, Claude can only save versions (File > Versions...) and copies in new files:<br>"
        + "the file of the home is written by you alone.</html>");
    savingCheckBox.setEnabled(editingCheckBox.isSelected());
    savingCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          mcpHandler.setSavingAllowed(savingCheckBox.isSelected());
        }
      });
    editingCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          savingCheckBox.setEnabled(editingCheckBox.isSelected());
        }
      });
    final JCheckBox webCheckBox = new JCheckBox("Allow web services (elevation, parcels, OpenStreetMap, aerial pictures)",
        mcpHandler.isWebAccessAllowed());
    webCheckBox.setToolTipText("<html>With it, Claude can ask the USGS, OpenStreetMap, a county parcel server or a map server<br>"
        + "for data around this home: the place of the home is sent to the service asked, and nothing else.<br>"
        + "Without it, Claude reads only the files you give it.</html>");
    webCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          mcpHandler.setWebAccessAllowed(webCheckBox.isSelected());
        }
      });
    // The permissions of this home are kept for its next opening when the user asks for it
    final ActionListener permissionsRecorder = new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          AppSession.rememberPermissions(applicationFolder, home.getName(), new AppSession.Permissions(
              mcpHandler.isEditingAllowed(), mcpHandler.isSavingAllowed(), mcpHandler.isWebAccessAllowed()));
        }
      };
    editingCheckBox.addActionListener(permissionsRecorder);
    savingCheckBox.addActionListener(permissionsRecorder);
    webCheckBox.addActionListener(permissionsRecorder);
    final JCheckBox rememberCheckBox = new JCheckBox("Remember these permissions for each home",
        AppSession.isPermissionsRemembered(applicationFolder));
    rememberCheckBox.setToolTipText("<html>Without it, \"Allow saving\" and the web services are off each time a home is opened by hand.<br>"
        + "After a restart or an update asked by Claude, a home gets back the permissions it had in any case.</html>");
    rememberCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          try {
            AppSession.setPermissionsRemembered(applicationFolder, rememberCheckBox.isSelected());
            permissionsRecorder.actionPerformed(ev);
          } catch (IOException ex) {
            rememberCheckBox.setSelected(false);
          }
        }
      });
    final JCheckBox updatesCheckBox = new JCheckBox("Allow Claude to update and restart Sweet Home 3D",
        AppSession.isUpdateAllowed(applicationFolder));
    updatesCheckBox.setToolTipText("<html>With it, Claude can start Sweet Home 3D when it's closed, quit it, restart it and, once it's<br>"
        + "installed for automatic updates, install a newer release and restart in it.<br>"
        + "A home with changes is saved first if \"Allow saving\" is ticked for it; otherwise nothing is quit.<br>"
        + "Kept until you untick it.</html>");
    updatesCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          try {
            AppSession.setUpdateAllowed(applicationFolder, updatesCheckBox.isSelected());
          } catch (IOException ex) {
            updatesCheckBox.setSelected(false);
          }
        }
      });
    final Runnable updater = new Runnable() {
        public void run() {
          boolean running = mcpServer != null && mcpServer.isRunning();
          if (running) {
            statusLabel.setText("Running at " + mcpServer.getUrl() + " (this computer only)");
          } else {
            statusLabel.setText("Stopped");
          }
          // The command of the bridge program contains no secret and no port
          commandArea.setText(HomeMCPBridge.getClaudeCodeCommandLine(applicationFolder));
          commandArea.setCaretPosition(0);
          startStopButton.setText(running ? "Stop server" : "Start server");
        }
      };
    startStopButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (mcpServer != null && mcpServer.isRunning()) {
            stopMCPServer();
          } else {
            try {
              startMCPServer();
            } catch (IOException ex) {
              JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(startStopButton),
                  "Couldn't start the MCP server: " + ex.getMessage(),
                  preferences.getLocalizedString(HomePane.class, "mcpServer"), JOptionPane.ERROR_MESSAGE);
            }
          }
          updater.run();
        }
      });
    copyButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
              new StringSelection(commandArea.getText()), null);
        }
      });
    updater.run();
    final JCheckBox autoStartCheckBox = new JCheckBox("Start this server each time a home is opened",
        HomeMCPServer.isAutoStart(applicationFolder));
    autoStartCheckBox.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          try {
            HomeMCPServer.setAutoStart(applicationFolder, autoStartCheckBox.isSelected());
          } catch (IOException ex) {
            autoStartCheckBox.setSelected(false);
          }
        }
      });
    final String dialogTitle = this.preferences.getLocalizedString(HomePane.class, "mcpServer").replace("...", "");
    final JButton desktopButton = new JButton("Connect Claude Desktop");
    desktopButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Window window = SwingUtilities.getWindowAncestor(desktopButton);
          List<File> configFiles = HomeMCPBridge.getClaudeDesktopConfigFiles();
          StringBuilder files = new StringBuilder();
          for (File configFile : configFiles) {
            files.append("<br>").append(configFile);
          }
          if (configFiles.isEmpty()) {
            JOptionPane.showMessageDialog(window, "Claude Desktop doesn't seem to be installed for this user.",
                dialogTitle, JOptionPane.WARNING_MESSAGE);
          } else if (JOptionPane.showConfirmDialog(window,
                "<html>This adds Sweet Home 3D to the servers of Claude Desktop in" + files
                + "<br>(a copy of each current file is kept beside it). Continue?</html>",
                dialogTitle, JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
              HomeMCPBridge.installInClaudeDesktop(applicationFolder, configFiles);
              JOptionPane.showMessageDialog(window,
                  "Done. Quit Claude Desktop completely (from its icon near the clock too) and open it again "
                  + "to see the Sweet Home 3D tools.",
                  dialogTitle, JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
              JOptionPane.showMessageDialog(window, "Couldn't change the settings of Claude Desktop: " + ex.getMessage(),
                  dialogTitle, JOptionPane.ERROR_MESSAGE);
            }
          }
        }
      });
    final JButton codeButton = new JButton("Connect Claude Code");
    codeButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Window window = SwingUtilities.getWindowAncestor(codeButton);
          try {
            HomeMCPBridge.installInClaudeCode(applicationFolder);
            JOptionPane.showMessageDialog(window,
                "Done. Start a new Claude Code session to see the Sweet Home 3D tools.",
                dialogTitle, JOptionPane.INFORMATION_MESSAGE);
          } catch (IOException ex) {
            JOptionPane.showMessageDialog(window,
                "<html>Couldn't run the claude command (" + ex.getMessage() + ").<br>"
                + "Copy the command of this dialog and run it in a terminal instead.</html>",
                dialogTitle, JOptionPane.WARNING_MESSAGE);
          }
        }
      });

    JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    buttonsPanel.add(startStopButton);
    buttonsPanel.add(desktopButton);
    buttonsPanel.add(codeButton);
    buttonsPanel.add(copyButton);
    final JButton releaseButton = new JButton("Release program folder");
    releaseButton.setToolTipText("<html>Stops the programs Claude launched from the folder of this application,<br>"
        + "which keep it busy: do it before deleting that folder or replacing it by a new version.</html>");
    releaseButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Window window = SwingUtilities.getWindowAncestor(releaseButton);
          try {
            HomeMCPBridge.requestStop(applicationFolder);
            JOptionPane.showMessageDialog(window,
                "<html>The programs Claude launched from the folder of Sweet Home 3D stop within a few seconds:<br>"
                + "once this application is closed too, its folder can be deleted or replaced.<br><br>"
                + "Claude shows Sweet Home 3D as disconnected until Claude is started again.</html>",
                dialogTitle, JOptionPane.INFORMATION_MESSAGE);
          } catch (IOException ex) {
            JOptionPane.showMessageDialog(window, "Couldn't ask these programs to stop (" + ex.getMessage() + ").",
                dialogTitle, JOptionPane.WARNING_MESSAGE);
          }
        }
      });
    buttonsPanel.add(releaseButton);
    // Versions installed side by side, which Claude can update
    final File installRoot = AppSupervisor.getInstallRootOfRunningImage();
    // An installation made by an older version, or in the folders of a packaged application, is made again
    Map<String, Object> runningApplication = AppSession.readRunning(applicationFolder);
    final String reinstallReason = installRoot != null ? AppSupervisor.getReinstallReason(installRoot,
        runningApplication != null && runningApplication.get("version") != null ? runningApplication.get("version").toString() : "") : null;
    final JButton installButton = new JButton(reinstallReason != null ? "Install again for automatic updates..."
        : installRoot != null ? "Installed for automatic updates" : "Install for automatic updates...");
    installButton.setEnabled((installRoot == null || reinstallReason != null) && AppSupervisor.getRunningImage() != null);
    installButton.setToolTipText("<html>Copies this version in a folder where versions are installed side by side, and connects Claude<br>"
        + "to a program of that folder which no update replaces. After it, Claude can install a newer release<br>"
        + "and restart Sweet Home 3D in it, when you allow it with the box above."
        + (reinstallReason != null ? "<br>" + reinstallReason + "." : "") + "</html>");
    installButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          installForUpdates(SwingUtilities.getWindowAncestor(installButton), applicationFolder, dialogTitle);
        }
      });
    final JButton rollBackButton = new JButton("Roll back...");
    final String previousVersion = installRoot != null ? new AppSupervisor(applicationFolder, installRoot).getPreviousVersion() : null;
    rollBackButton.setEnabled(previousVersion != null);
    rollBackButton.setToolTipText("Restarts Sweet Home 3D in the version installed before the last update");
    rollBackButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          Window window = SwingUtilities.getWindowAncestor(rollBackButton);
          if (!AppSession.isUpdateAllowed(applicationFolder)) {
            JOptionPane.showMessageDialog(window, "Tick \"Allow Claude to update and restart Sweet Home 3D\" first: "
                + "the same program does it.", dialogTitle, JOptionPane.INFORMATION_MESSAGE);
          } else if (JOptionPane.showConfirmDialog(window, "<html>Restart Sweet Home 3D in the version " + previousVersion + "?<br>"
                         + "The homes with changes are saved first where \"Allow saving\" is ticked;<br>"
                         + "if one can't be saved, nothing is done.</html>", dialogTitle,
                         JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
              List<String> command = new ArrayList<String>(HomeMCPBridge.getCommand(applicationFolder));
              command.addAll(Arrays.asList("--call", "app_rollback", "{}"));
              ProcessBuilder builder = new ProcessBuilder(command);
              builder.redirectErrorStream(true);
              builder.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(applicationFolder, "app-launch.log")));
              builder.start();
            } catch (IOException ex) {
              JOptionPane.showMessageDialog(window, "Couldn't roll back (" + ex.getMessage() + ").",
                  dialogTitle, JOptionPane.WARNING_MESSAGE);
            }
          }
        }
      });
    JPanel updateButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
    updateButtonsPanel.add(installButton);
    updateButtonsPanel.add(rollBackButton);
    // The tokens of the libraries of 3D models are typed by the user here: Claude never sees them
    JButton modelLibrariesButton = new JButton("Model libraries...");
    modelLibrariesButton.setToolTipText("<html>The API token of your Sketchfab account, for the models that Claude imports from it.<br>"
        + "You type it here: it isn't given to Claude.</html>");
    modelLibrariesButton.addActionListener(new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          showModelLibrariesDialog(SwingUtilities.getWindowAncestor((Component)ev.getSource()), mcpHandler);
        }
      });
    updateButtonsPanel.add(modelLibrariesButton);
    JPanel allButtonsPanel = new JPanel(new java.awt.GridLayout(0, 1, 0, 4));
    allButtonsPanel.add(buttonsPanel);
    allButtonsPanel.add(updateButtonsPanel);
    JPanel northPanel = new JPanel(new BorderLayout(0, 6));
    northPanel.add(new JLabel("<html>Lets Claude (or another MCP client on this computer) read this home,<br>"
        + "search the furniture catalog and edit the home.</html>"), BorderLayout.NORTH);
    northPanel.add(statusLabel, BorderLayout.CENTER);
    JPanel checkBoxesPanel = new JPanel(new java.awt.GridLayout(0, 1));
    checkBoxesPanel.add(editingCheckBox);
    checkBoxesPanel.add(savingCheckBox);
    checkBoxesPanel.add(webCheckBox);
    checkBoxesPanel.add(rememberCheckBox);
    checkBoxesPanel.add(autoStartCheckBox);
    checkBoxesPanel.add(updatesCheckBox);
    checkBoxesPanel.add(new JLabel("Connect Claude once with a button below, or with this command for Claude Code:"));
    northPanel.add(checkBoxesPanel, BorderLayout.SOUTH);
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.add(northPanel, BorderLayout.NORTH);
    panel.add(new JScrollPane(commandArea), BorderLayout.CENTER);
    panel.add(allButtonsPanel, BorderLayout.SOUTH);
    JOptionPane.showMessageDialog(this, panel, dialogTitle, JOptionPane.PLAIN_MESSAGE);
  }

  /**
   * Shows the dialog where the user types the tokens of the libraries of 3D models that ask for an account.
   * A token is kept in the folder of the preferences and sent to its library only: no tool gives it back.
   */
  private void showModelLibrariesDialog(Window window, HomeMCPHandler mcpHandler) {
    final com.eteks.sweethome3d.viewcontroller.AssistantOnlineModels models = mcpHandler.getOnlineModels();
    JPanel panel = new JPanel(new java.awt.GridBagLayout());
    java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
    constraints.gridx = 0;
    constraints.gridy = 0;
    constraints.gridwidth = 4;
    constraints.anchor = java.awt.GridBagConstraints.LINE_START;
    constraints.insets = new Insets(2, 2, 6, 2);
    panel.add(new JLabel("<html><body style='width: 430px'>Some libraries of 3D models download their models with a token of your "
        + "account. Type it here: it is kept on this computer, sent to its library only, and never shown to Claude.</body></html>"),
        constraints);
    for (final String [] library : models.getTokenLibraries()) {
      final String name = library [0].substring(0, 1).toUpperCase(Locale.ENGLISH) + library [0].substring(1);
      final javax.swing.JPasswordField tokenField = new javax.swing.JPasswordField(26);
      final JLabel stateLabel = new JLabel(models.isTokenSet(library [0]) ? "A token is set." : "No token is set.");
      JButton saveButton = new JButton("Save");
      JButton testButton = new JButton("Test");
      JButton forgetButton = new JButton("Forget");
      saveButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            try {
              String token = new String(tokenField.getPassword()).trim();
              if (token.length() == 0) {
                stateLabel.setText("Type the token first.");
                return;
              }
              models.setLibraryToken(library [0], token);
              tokenField.setText("");
              stateLabel.setText("The token is set. Test it to see whose account it is.");
            } catch (IOException ex) {
              stateLabel.setText("Not kept: " + ex.getMessage() + ".");
            }
          }
        });
      forgetButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            try {
              models.setLibraryToken(library [0], null);
              tokenField.setText("");
              stateLabel.setText("No token is set.");
            } catch (IOException ex) {
              stateLabel.setText("Not forgotten: " + ex.getMessage() + ".");
            }
          }
        });
      testButton.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            // The token typed if there is one, the one kept otherwise
            final String typed = new String(tokenField.getPassword()).trim();
            stateLabel.setText("Asking " + library [1] + "...");
            Thread thread = new Thread("Sweet Home 3D token test") {
                @Override
                public void run() {
                  String result;
                  try {
                    result = "Accepted: the account is " + models.testToken(library [0], typed.length() > 0 ? typed : null) + "."
                        + (typed.length() > 0 ? " Save it to keep it." : "");
                  } catch (IOException ex) {
                    result = "Refused: " + ex.getMessage() + ".";
                  } catch (RuntimeException ex) {
                    result = "Refused: " + ex + ".";
                  }
                  final String text = result;
                  EventQueue.invokeLater(new Runnable() {
                      public void run() {
                        stateLabel.setText("<html><body style='width: 430px'>" + text.replace("<", "&lt;") + "</body></html>");
                      }
                    });
                }
              };
            thread.setDaemon(true);
            thread.start();
          }
        });
      constraints.gridy++;
      constraints.gridwidth = 1;
      constraints.gridx = 0;
      constraints.insets = new Insets(2, 2, 2, 2);
      panel.add(new JLabel(name + " API token:"), constraints);
      constraints.gridx = 1;
      panel.add(tokenField, constraints);
      JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 0));
      buttons.add(saveButton);
      buttons.add(testButton);
      buttons.add(forgetButton);
      constraints.gridx = 2;
      panel.add(buttons, constraints);
      constraints.gridy++;
      constraints.gridx = 1;
      constraints.gridwidth = 3;
      panel.add(stateLabel, constraints);
      if (library [2] != null) {
        // Where the token is found: opened in the browser when the user clicks it
        final JLabel pageLabel = new JLabel("<html>Found at <a href=''>" + library [2] + "</a></html>");
        pageLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        pageLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent ev) {
              try {
                java.awt.Desktop.getDesktop().browse(new java.net.URI(library [2]));
              } catch (Exception ex) {
                pageLabel.setText(library [2]);
              }
            }
          });
        constraints.gridy++;
        panel.add(pageLabel, constraints);
      }
    }
    constraints.gridy++;
    constraints.gridx = 0;
    constraints.gridwidth = 4;
    constraints.insets = new Insets(8, 2, 2, 2);
    panel.add(new JLabel("<html><body style='width: 430px'>The tokens are kept in the file <b>"
        + com.eteks.sweethome3d.viewcontroller.AssistantOnlineModels.TOKEN_FILE + "</b> of the folder of the preferences, one line "
        + "for each library, as sketchfab=&lt;token&gt;. Poly Haven needs none.</body></html>"), constraints);
    JOptionPane.showMessageDialog(window, panel, "Model libraries", JOptionPane.PLAIN_MESSAGE);
  }

  /**
   * Installs this application in the folder where its versions stand side by side, and connects
   * Claude to the program of that folder, after the user agreed.
   */
  private void installForUpdates(final Window window, final File applicationFolder, final String dialogTitle) {
    final File root = AppSupervisor.getDefaultInstallRoot();
    // The version this application recorded when it started
    Map<String, Object> running = AppSession.readRunning(applicationFolder);
    final String version = running != null && running.get("version") != null ? running.get("version").toString() : "";
    if (JOptionPane.showConfirmDialog(window, "<html><body style='width: 430px'>This copies Sweet Home 3D " + version + " twice in<br><b>"
            + root + "</b><br>(once as the version that runs, once for the program Claude launches, which no update replaces), "
            + "and connects Claude Desktop and Claude Code to that program.<br><br>"
            + "The folder this application runs from is left as it is: you may delete it later.<br>"
            + "After it, start Sweet Home 3D from the launcher written in that folder.<br><br>"
            + "Its program will be <b>" + new File(new File(root, "app"), OperatingSystem.isWindows() ? "Sweet Home 3D.exe" : "")
            + "</b> for every version: if Windows \"Controlled folder access\" is on, allow it once.<br>"
            + "If Claude runs, quit it first: the program it launches can't be replaced while it runs.</body></html>",
            dialogTitle, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
      return;
    }
    window.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));
    new Thread("Sweet Home 3D install for updates") {
        @Override
        public void run() {
          final StringBuilder report = new StringBuilder();
          boolean done = false;
          try {
            List<String> command = AppSupervisor.install(root, applicationFolder, version);
            done = true;
            report.append("Installed in ").append(root).append(".<br>");
            List<File> configFiles = HomeMCPBridge.getClaudeDesktopConfigFiles();
            if (!configFiles.isEmpty()) {
              try {
                HomeMCPBridge.installInClaudeDesktop(command, configFiles);
                report.append("Claude Desktop is connected to it: quit and start Claude Desktop again.<br>");
              } catch (IOException ex) {
                report.append("Claude Desktop couldn't be connected (").append(ex.getMessage()).append(").<br>");
              }
            }
            try {
              HomeMCPBridge.installInClaudeCode(command);
              report.append("Claude Code is connected to it: start a new session.<br>");
            } catch (IOException ex) {
              StringBuilder line = new StringBuilder("claude mcp add --scope user " + HomeMCPBridge.SERVER_NAME + " --");
              for (String argument : command) {
                line.append(' ').append(argument.indexOf(' ') >= 0 ? '"' + argument + '"' : argument);
              }
              report.append("Claude Code wasn't connected by itself. Its command:<br><tt>").append(line).append("</tt><br>");
            }
            report.append("<br>From now on, start Sweet Home 3D with <b>")
                .append(new File(root, OperatingSystem.isWindows() ? "Sweet Home 3D.vbs" : "sweethome3d.sh")).append("</b>.<br>")
                .append("Tick \"Allow Claude to update and restart Sweet Home 3D\" to let Claude update it.");
          } catch (IOException ex) {
            report.append("Couldn't install for automatic updates: ").append(ex.getMessage()).append(".");
          }
          final boolean installed = done;
          EventQueue.invokeLater(new Runnable() {
              public void run() {
                window.setCursor(java.awt.Cursor.getDefaultCursor());
                JOptionPane.showMessageDialog(window, "<html><body style='width: 430px'>" + report + "</body></html>", dialogTitle,
                    installed ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
              }
            });
        }
      }.start();
  }

  /**
   * Returns a PNG image of the plan no larger than <code>maxSize</code> pixels,
   * or <code>null</code> if the plan is empty or isn't a plan component.
   */
  private byte [] createPlanImage(int maxSize) {
    View planView = this.controller != null ? this.controller.getPlanController().getView() : null;
    // The plan may be shown in a panel with the tabs of the levels
    PlanComponent planComponent = planView instanceof Component
        ? findPlanComponent((Component)planView) : null;
    if (planComponent == null) {
      return null;
    }
    try {
      // Paint the whole plan as displayed (grid, items and their names), fitted to the asked size
      int planWidth = planComponent.getWidth();
      int planHeight = planComponent.getHeight();
      if (planWidth <= 0 || planHeight <= 0) {
        return null;
      }
      float scale = Math.min(1f, (float)maxSize / Math.max(planWidth, planHeight));
      int width = Math.max(1, Math.round(planWidth * scale));
      int height = Math.max(1, Math.round(planHeight * scale));
      BufferedImage scaledImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
      Graphics2D g2D = scaledImage.createGraphics();
      g2D.setColor(Color.WHITE);
      g2D.fillRect(0, 0, width, height);
      g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2D.scale(scale, scale);
      planComponent.paint(g2D);
      g2D.dispose();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(scaledImage, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns a PNG image of a level of the plan or of a part of it, drawn by a plan
   * which isn't displayed, or <code>null</code> if it can't be drawn.
   * @param level the level to draw, or <code>null</code> for the selected one
   * @param area  the part of the plan to draw as <code>{x, y, width, height}</code>, or <code>null</code>
   */
  private byte [] createPlanImage(Home sourceHome, int maxSize, Level level, float [] area) {
    try {
      Home drawnHome = sourceHome.clone();
      if (level != null) {
        int levelIndex = sourceHome.getLevels().indexOf(level);
        if (levelIndex < 0 || levelIndex >= drawnHome.getLevels().size()) {
          return null;
        }
        drawnHome.setSelectedLevel(drawnHome.getLevels().get(levelIndex));
      }
      List<Selectable> emptySelection = Collections.emptyList();
      drawnHome.setSelectedItems(emptySelection);
      PlanComponent plan = new PlanComponent(drawnHome, this.preferences, null);
      // The plan is painted once: icons loaded in the background would show as clocks
      plan.setIconsLoadedBeforePainting(true);
      // Dark lines on a white background, whatever the theme
      plan.setOpaque(true);
      plan.setBackground(Color.WHITE);
      plan.setForeground(Color.BLACK);
      plan.setScale(1);
      Dimension planSize = plan.getPreferredSize();
      plan.setSize(planSize);
      // The place of the model in the pixels of the plan at scale 1
      float originX = plan.convertXPixelToModel(0);
      float originY = plan.convertYPixelToModel(0);
      float pixelLength = plan.convertXPixelToModel(1000) / 1000f - originX / 1000f;
      if (!(pixelLength > 0)) {
        return null;
      }
      float x = area != null ? (area [0] - originX) / pixelLength : 0;
      float y = area != null ? (area [1] - originY) / pixelLength : 0;
      float drawnWidth = area != null ? area [2] / pixelLength : planSize.width;
      float drawnHeight = area != null ? area [3] / pixelLength : planSize.height;
      if (drawnWidth < 1 || drawnHeight < 1) {
        return null;
      }
      // At most 6 times larger than the plan at its default scale
      float scale = Math.min(6f, maxSize / Math.max(drawnWidth, drawnHeight));
      plan.setScale(scale);
      planSize = plan.getPreferredSize();
      plan.setSize(planSize);
      originX = plan.convertXPixelToModel(0);
      originY = plan.convertYPixelToModel(0);
      pixelLength = plan.convertXPixelToModel(1000) / 1000f - originX / 1000f;
      x = area != null ? (area [0] - originX) / pixelLength : 0;
      y = area != null ? (area [1] - originY) / pixelLength : 0;
      int width = Math.max(1, Math.min(maxSize, Math.round(area != null ? area [2] / pixelLength : planSize.width)));
      int height = Math.max(1, Math.min(maxSize, Math.round(area != null ? area [3] / pixelLength : planSize.height)));
      BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
      Graphics2D g2D = image.createGraphics();
      g2D.setColor(Color.WHITE);
      g2D.fillRect(0, 0, width, height);
      g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2D.translate(-Math.round(x), -Math.round(y));
      g2D.setClip(Math.round(x), Math.round(y), width, height);
      plan.paint(g2D);
      g2D.dispose();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(image, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns a PNG image showing the given PNG images of the same size in a grid of
   * <code>columns</code> columns, each with its caption under it, or <code>null</code>
   * if one of them can't be read.
   */
  static byte [] createContactSheet(byte [][] images, String [] captions, int columns) {
    try {
      BufferedImage [] pictures = new BufferedImage [images.length];
      for (int i = 0; i < images.length; i++) {
        pictures [i] = ImageIO.read(new java.io.ByteArrayInputStream(images [i]));
        if (pictures [i] == null) {
          return null;
        }
      }
      if (pictures.length == 0 || columns < 1) {
        return null;
      }
      int width = pictures [0].getWidth();
      int height = pictures [0].getHeight();
      int gap = 4;
      int captionHeight = 22;
      int rows = (pictures.length + columns - 1) / columns;
      BufferedImage sheet = new BufferedImage(columns * width + (columns - 1) * gap,
          rows * (height + captionHeight) + (rows - 1) * gap, BufferedImage.TYPE_INT_RGB);
      Graphics2D g2D = sheet.createGraphics();
      g2D.setColor(Color.WHITE);
      g2D.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
      g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2D.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
      java.awt.FontMetrics metrics = g2D.getFontMetrics();
      for (int i = 0; i < pictures.length; i++) {
        int x = i % columns * (width + gap);
        int y = i / columns * (height + captionHeight + gap);
        g2D.drawImage(pictures [i], x, y, width, height, null);
        g2D.setColor(new Color(34, 34, 34));
        g2D.fillRect(x, y + height, width, captionHeight);
        g2D.setColor(Color.WHITE);
        if (captions != null && i < captions.length && captions [i] != null) {
          g2D.drawString(captions [i], x + Math.max(4, (width - metrics.stringWidth(captions [i])) / 2),
              y + height + (captionHeight + metrics.getAscent() - metrics.getDescent()) / 2);
        }
      }
      g2D.dispose();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(sheet, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    }
  }

  /**
   * Returns a PNG image which shows with false colors how many hours the sun reaches each point,
   * from the pictures of instants <code>stepHours</code> apart, red where the sun reaches a surface,
   * black where it doesn't and green where the sky shows.
   */
  static byte [] createSunHoursImage(byte [][] masks, byte [] shading, double stepHours, double maximumHours,
                                     String title, float [] shares) {
    try {
      BufferedImage shadingImage = ImageIO.read(new java.io.ByteArrayInputStream(shading));
      if (shadingImage == null || masks.length == 0) {
        return null;
      }
      int width = shadingImage.getWidth();
      int height = shadingImage.getHeight();
      float [] hours = new float [width * height];
      float [] sky = new float [width * height];
      int [] row = new int [width];
      for (byte [] mask : masks) {
        BufferedImage maskImage = ImageIO.read(new java.io.ByteArrayInputStream(mask));
        if (maskImage == null || maskImage.getWidth() != width || maskImage.getHeight() != height) {
          return null;
        }
        for (int y = 0; y < height; y++) {
          maskImage.getRGB(0, y, width, 1, row, 0, width);
          for (int x = 0; x < width; x++) {
            hours [y * width + x] += ((row [x] >> 16) & 0xFF) / 255f * (float)stepHours;
            sky [y * width + x] += ((row [x] >> 8) & 0xFF) / 255f / masks.length;
          }
        }
      }
      int legendHeight = 46;
      BufferedImage map = new BufferedImage(width, height + legendHeight, BufferedImage.TYPE_INT_RGB);
      int [] counts = new int [3];
      for (int y = 0; y < height; y++) {
        shadingImage.getRGB(0, y, width, 1, row, 0, width);
        for (int x = 0; x < width; x++) {
          int i = y * width + x;
          int red = (row [x] >> 16) & 0xFF;
          int green = (row [x] >> 8) & 0xFF;
          int blue = row [x] & 0xFF;
          // The color of the hours, with the relief of the usual picture
          float [] color = com.eteks.sweethome3d.j3d.SunLight.getFalseColor((float)Math.min(1, hours [i] / maximumHours));
          float relief = 0.45f + 0.55f * Math.min(1, (0.3f * red + 0.59f * green + 0.11f * blue) / 200f);
          float skyPart = Math.min(1, sky [i]);
          row [x] = 0xFF000000
              | Math.round(color [0] * relief * 255 * (1 - skyPart) + red * skyPart) << 16
              | Math.round(color [1] * relief * 255 * (1 - skyPart) + green * skyPart) << 8
              | Math.round(color [2] * relief * 255 * (1 - skyPart) + blue * skyPart);
          if (skyPart < 0.5f) {
            counts [hours [i] < 2 ? 0 : hours [i] <= 6 ? 1 : 2]++;
          }
        }
        map.setRGB(0, y, width, 1, row, 0, width);
      }
      int surface = Math.max(1, counts [0] + counts [1] + counts [2]);
      if (shares != null && shares.length >= 3) {
        for (int i = 0; i < 3; i++) {
          shares [i] = (float)counts [i] / surface;
        }
      }
      // The title and the scale of the colors
      Graphics2D g2D = map.createGraphics();
      g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2D.setColor(new Color(34, 34, 34));
      g2D.fillRect(0, height, width, legendHeight);
      g2D.setColor(Color.WHITE);
      g2D.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
      java.awt.FontMetrics metrics = g2D.getFontMetrics();
      int titleWidth = title != null ? metrics.stringWidth(title) + 24 : 0;
      if (title != null) {
        g2D.drawString(title, 10, height + legendHeight / 2 + metrics.getAscent() / 2 - 1);
      }
      g2D.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
      metrics = g2D.getFontMetrics();
      int barX = Math.min(Math.max(titleWidth, width / 3), Math.max(10, width - 220));
      int barWidth = width - barX - 30;
      for (int x = 0; x < barWidth; x++) {
        float [] color = com.eteks.sweethome3d.j3d.SunLight.getFalseColor(x / (float)Math.max(1, barWidth - 1));
        g2D.setColor(new Color(color [0], color [1], color [2]));
        g2D.drawLine(barX + x, height + 8, barX + x, height + 21);
      }
      g2D.setColor(Color.WHITE);
      for (int i = 0; i <= 4; i++) {
        int x = barX + (barWidth - 1) * i / 4;
        g2D.drawLine(x, height + 21, x, height + 25);
        double value = maximumHours * i / 4;
        String label = (value == Math.rint(value) ? String.valueOf((int)value) : String.format(Locale.US, "%.1f", value)) + " h";
        g2D.drawString(label, x - metrics.stringWidth(label) / 2, height + 26 + metrics.getAscent());
      }
      g2D.dispose();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(map, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    }
  }

  /**
   * Returns a picture of the plan with shapes drawn over it.
   */
  /**
   * Returns a white PNG image of the given size with shapes drawn on it.
   */
  public static byte [] paintDrawing(int width, int height, List<Object []> shapes) {
    try {
      BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
      Graphics2D g2D = picture.createGraphics();
      g2D.setColor(Color.WHITE);
      g2D.fillRect(0, 0, width, height);
      g2D.dispose();
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      ImageIO.write(picture, "png", out);
      return paintPlanOverlay(out.toByteArray(), shapes);
    } catch (IOException ex) {
      return null;
    }
  }

  static byte [] paintPlanOverlay(byte [] image, List<Object []> shapes) {
    try {
      BufferedImage source = ImageIO.read(new java.io.ByteArrayInputStream(image));
      BufferedImage picture = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
      Graphics2D g2D = picture.createGraphics();
      g2D.drawImage(source, 0, 0, null);
      g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2D.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, Math.max(11, picture.getWidth() / 85)));
      paintShapes(g2D, shapes);
      g2D.dispose();
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      ImageIO.write(picture, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Draws shapes with a graphics, in its coordinates and with its font: each one is {kind, points, fill color,
   * stroke color, stroke width, text}, as the drawings of the MCP server and
   * {@link com.eteks.sweethome3d.viewcontroller.HomeWallElevation the elevation of a wall} give them.
   */
  public static void paintShapes(Graphics2D g2D, List<Object []> shapes) {
    java.awt.FontMetrics metrics = g2D.getFontMetrics();
    for (Object [] shape : shapes) {
      String kind = (String)shape [0];
      float [] points = (float [])shape [1];
      Integer fill = (Integer)shape [2];
      Integer stroke = (Integer)shape [3];
      float width = shape [4] != null ? ((Float)shape [4]).floatValue() : 1;
      String text = (String)shape [5];
      if (kind.equals("text") || kind.equals("label") || kind.equals("rlabel")) {
        // Centered on its point, at its right or at its left
        int textWidth = metrics.stringWidth(text);
        float x = kind.equals("text") ? points [0] - textWidth / 2f : kind.equals("rlabel") ? points [0] - textWidth : points [0];
        float y = points [1] + metrics.getAscent() / 2f - 1;
        // White around the letters, to be read over any color
        g2D.setColor(new Color(255, 255, 255, 220));
        for (int [] offset : new int [][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
          g2D.drawString(text, x + offset [0], y + offset [1]);
        }
        g2D.setColor(new Color(stroke != null ? stroke.intValue() : 0xFF000000, true));
        g2D.drawString(text, x, y);
        continue;
      }
      java.awt.Shape drawn;
      if (kind.equals("circle")) {
        double radius = Math.hypot(points [2] - points [0], points [3] - points [1]);
        drawn = new java.awt.geom.Ellipse2D.Double(points [0] - radius, points [1] - radius, radius * 2, radius * 2);
      } else {
        java.awt.geom.GeneralPath path = new java.awt.geom.GeneralPath();
        path.moveTo(points [0], points [1]);
        for (int i = 2; i + 1 < points.length; i += 2) {
          path.lineTo(points [i], points [i + 1]);
        }
        if (kind.equals("polygon")) {
          path.closePath();
        }
        drawn = path;
      }
      if (fill != null && !kind.equals("line") && !kind.equals("dashed")) {
        g2D.setColor(new Color(fill.intValue(), true));
        g2D.fill(drawn);
      }
      if (stroke != null) {
        g2D.setColor(new Color(stroke.intValue(), true));
        g2D.setStroke(kind.equals("dashed")
            ? new java.awt.BasicStroke(width, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_ROUND, 1, new float [] {5, 4}, 0)
            : new java.awt.BasicStroke(width, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        g2D.draw(drawn);
      }
    }
  }

  /**
   * Returns the JPEG picture of the tiles of a map put side by side, cut, then turned around its middle.
   */
  static byte [] composeTiles(byte [][] tiles, int columns, int rows, int tileSize, int [] crop, double rotation) throws IOException {
    BufferedImage mosaic = new BufferedImage(columns * tileSize, rows * tileSize, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = mosaic.createGraphics();
    g2D.setColor(new Color(0xE8E6E0));
    g2D.fillRect(0, 0, mosaic.getWidth(), mosaic.getHeight());
    int drawn = 0;
    for (int row = 0; row < rows; row++) {
      for (int column = 0; column < columns; column++) {
        byte [] tile = tiles [row * columns + column];
        BufferedImage image = tile != null ? ImageIO.read(new java.io.ByteArrayInputStream(tile)) : null;
        if (image != null) {
          g2D.drawImage(image, column * tileSize, row * tileSize, tileSize, tileSize, null);
          drawn++;
        }
      }
    }
    g2D.dispose();
    if (drawn == 0) {
      return null;
    }
    int x = Math.max(0, Math.min(mosaic.getWidth() - 1, crop [0]));
    int y = Math.max(0, Math.min(mosaic.getHeight() - 1, crop [1]));
    int width = Math.max(1, Math.min(mosaic.getWidth() - x, crop [2]));
    int height = Math.max(1, Math.min(mosaic.getHeight() - y, crop [3]));
    BufferedImage picture = mosaic.getSubimage(x, y, width, height);
    if (Math.abs(rotation) > 0.01) {
      // Turned in a picture large enough for its corners
      double radians = Math.toRadians(rotation);
      int turnedWidth = (int)Math.ceil(Math.abs(width * Math.cos(radians)) + Math.abs(height * Math.sin(radians)));
      int turnedHeight = (int)Math.ceil(Math.abs(width * Math.sin(radians)) + Math.abs(height * Math.cos(radians)));
      BufferedImage turned = new BufferedImage(turnedWidth, turnedHeight, BufferedImage.TYPE_INT_RGB);
      Graphics2D turnedG2D = turned.createGraphics();
      turnedG2D.setColor(new Color(0xE8E6E0));
      turnedG2D.fillRect(0, 0, turnedWidth, turnedHeight);
      turnedG2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      turnedG2D.translate(turnedWidth / 2., turnedHeight / 2.);
      turnedG2D.rotate(radians);
      turnedG2D.drawImage(picture, -width / 2, -height / 2, null);
      turnedG2D.dispose();
      picture = turned;
    }
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    ImageIO.write(picture, "jpg", out);
    return out.toByteArray();
  }

  /**
   * Returns an image turned or mirrored as the orientation its camera wrote tells, from 1 to 8.
   */
  static BufferedImage orientImage(BufferedImage image, int orientation) {
    if (orientation < 2 || orientation > 8) {
      return image;
    }
    int width = image.getWidth();
    int height = image.getHeight();
    java.awt.geom.AffineTransform transform = new java.awt.geom.AffineTransform();
    switch (orientation) {
      case 2 :
        transform.setTransform(-1, 0, 0, 1, width, 0);
        break;
      case 3 :
        transform.setTransform(-1, 0, 0, -1, width, height);
        break;
      case 4 :
        transform.setTransform(1, 0, 0, -1, 0, height);
        break;
      case 5 :
        transform.setTransform(0, 1, 1, 0, 0, 0);
        break;
      case 6 :
        transform.setTransform(0, 1, -1, 0, height, 0);
        break;
      case 7 :
        transform.setTransform(0, -1, -1, 0, height, width);
        break;
      default :
        transform.setTransform(0, -1, 1, 0, 0, width);
        break;
    }
    BufferedImage orientedImage = orientation >= 5
        ? new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB)
        : new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = orientedImage.createGraphics();
    g2D.drawImage(image, transform, null);
    g2D.dispose();
    return orientedImage;
  }

  /**
   * Returns a PNG image showing <code>reference</code> at the right of <code>image</code>
   * at the same height, or over it with the given opacity, or <code>null</code>
   * if one of them can't be read.
   */
  static byte [] composeImages(byte [] image, byte [] reference, boolean overlay, float opacity) {
    try {
      BufferedImage renderedImage = ImageIO.read(new java.io.ByteArrayInputStream(image));
      BufferedImage referenceImage = ImageIO.read(new java.io.ByteArrayInputStream(reference));
      if (renderedImage == null || referenceImage == null
          || referenceImage.getWidth() < 1 || referenceImage.getHeight() < 1) {
        return null;
      }
      // A photo is shown the way its camera was held
      referenceImage = orientImage(referenceImage,
          com.eteks.sweethome3d.viewcontroller.AssistantPhotoCommands.getOrientation(reference));
      int width = renderedImage.getWidth();
      int height = renderedImage.getHeight();
      BufferedImage composedImage;
      Graphics2D g2D;
      if (overlay) {
        composedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        g2D = composedImage.createGraphics();
        g2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2D.drawImage(renderedImage, 0, 0, null);
        g2D.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, opacity));
        g2D.drawImage(referenceImage, 0, 0, width, height, null);
      } else {
        int referenceWidth = Math.max(1, Math.min(4 * width,
            Math.round((float)referenceImage.getWidth() * height / referenceImage.getHeight())));
        composedImage = new BufferedImage(width + 4 + referenceWidth, height, BufferedImage.TYPE_INT_RGB);
        g2D = composedImage.createGraphics();
        g2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2D.setColor(Color.WHITE);
        g2D.fillRect(0, 0, composedImage.getWidth(), height);
        g2D.drawImage(renderedImage, 0, 0, null);
        g2D.drawImage(referenceImage, width + 4, 0, referenceWidth, height, null);
      }
      g2D.dispose();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(composedImage, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns a PNG image of the icon of a piece of the furniture catalog or of a
   * texture of the textures catalog, or <code>null</code> if it doesn't exist.
   */
  private byte [] createCatalogImage(String name, boolean texture) {
    Content icon = null;
    if (texture) {
      for (TexturesCategory category : this.preferences.getTexturesCatalog().getCategories()) {
        for (CatalogTexture catalogTexture : category.getTextures()) {
          if (icon == null && name.equalsIgnoreCase(catalogTexture.getName())) {
            icon = catalogTexture.getImage();
          }
        }
      }
    } else {
      // The catalog id of a piece, or its name with its rank among the pieces of that name, designates it alone
      CatalogPieceOfFurniture designated = this.mcpHandler != null ? this.mcpHandler.findCatalogPieceByHandle(name) : null;
      if (designated != null) {
        icon = designated.getIcon();
      }
      for (FurnitureCategory category : this.preferences.getFurnitureCatalog().getCategories()) {
        for (CatalogPieceOfFurniture piece : category.getFurniture()) {
          if (icon == null && name.equalsIgnoreCase(piece.getName())) {
            icon = piece.getIcon();
          }
        }
      }
    }
    if (icon == null) {
      return null;
    }
    try {
      InputStream in = icon.openStream();
      BufferedImage image;
      try {
        image = ImageIO.read(in);
      } finally {
        in.close();
      }
      if (image == null) {
        return null;
      }
      // Small enough to send a few of them
      int maxSize = 256;
      float scale = Math.min(1f, (float)maxSize / Math.max(image.getWidth(), image.getHeight()));
      int width = Math.max(1, Math.round(image.getWidth() * scale));
      int height = Math.max(1, Math.round(image.getHeight() * scale));
      BufferedImage scaledImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
      Graphics2D g2D = scaledImage.createGraphics();
      g2D.setColor(Color.WHITE);
      g2D.fillRect(0, 0, width, height);
      g2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g2D.drawImage(image, 0, 0, width, height, null);
      g2D.dispose();
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(scaledImage, "png", out);
      return out.toByteArray();
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns the renderers which create the 3D images of the MCP server.
   */
  private String describe3DRenderers() {
    if (Boolean.getBoolean("com.eteks.sweethome3d.no3D")) {
      return "Renderers: no 3D picture is available here.";
    }
    return "Renderers of get_3d_image:\n"
        + "- opengl: drawn by the graphics card with 8 samples per pixel, in a few seconds (more for the first picture "
        + "of a home, while its models are sent to the graphics card). Options \"shadows\" and \"ambient_occlusion\" (both true by default). "
        + "The light sources of lamps light their room; no reflection.\n"
        + "- raytrace: computed by the processor, \"quality\":\"low\" in seconds for a small home and minutes for a large one, "
        + "\"high\" much longer, with soft shadows, reflections and the light of the lamps.\n"
        + "\"timeout\":N stops it after N seconds with an error.\n"
        + "- auto (default): opengl, whichever renderer the 3D view of the user uses. "
        + "If OpenGL can't draw, the ray tracer is used and the answer says so.\n"
        + "For a final render of the best quality, export_blender prepares a Blender scene.";
  }

  /**
   * Returns an image of the home in 3D as <code>request</code> describes it, or
   * <code>null</code> if it can't be rendered. The home is drawn by the OpenGL
   * renderer or by the photo renderer. Called in the event dispatch thread,
   * it keeps the application responsive while the image is computed.
   */
  /**
   * Returns what the OpenGL renderer draws at pixels of pictures of the home seen from several places,
   * or <code>null</code> if it can't.
   */
  private List<List<HomeMCPHandler.IdentifiedItem>> identify3DViews(
        final List<com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose> poses, Level level,
        final int width, final int height, final List<List<int []>> pixels) {
    if (Boolean.getBoolean("com.eteks.sweethome3d.no3D")) {
      return null;
    }
    final Home renderedHome;
    try {
      renderedHome = this.home.clone();
      List<Level> levels = renderedHome.getLevels();
      int levelIndex = level != null ? this.home.getLevels().indexOf(level) : -1;
      if (levelIndex >= 0 && levelIndex < levels.size()) {
        renderedHome.setSelectedLevel(levels.get(levelIndex));
      }
      renderedHome.getEnvironment().setAllLevelsVisible(true);
      for (Level renderedLevel : levels) {
        renderedLevel.setVisible(true);
      }
    } catch (RuntimeException ex) {
      return null;
    }
    final List<List<HomeMCPHandler.IdentifiedItem>> result = new ArrayList<List<HomeMCPHandler.IdentifiedItem>>();
    final boolean [] failed = {false};
    final SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    Thread renderer = new Thread("Sweet Home 3D MCP 3D views") {
        @Override
        public void run() {
          try {
            List<List<HomeComponent3D.DrawnItem>> views = HomeComponent3D.identifyOpenGLViews(
                renderedHome, preferences, poses, width, height, pixels);
            if (views == null || views.size() != poses.size()) {
              failed [0] = true;
            } else {
              for (List<HomeComponent3D.DrawnItem> view : views) {
                List<HomeMCPHandler.IdentifiedItem> items = new ArrayList<HomeMCPHandler.IdentifiedItem>();
                for (HomeComponent3D.DrawnItem drawnItem : view) {
                  items.add(createIdentifiedItem(renderedHome, drawnItem));
                }
                result.add(items);
              }
            }
          } catch (Throwable ex) {
            failed [0] = true;
          } finally {
            EventQueue.invokeLater(new Runnable() {
                public void run() {
                  loop.exit();
                }
              });
          }
        }
      };
    renderer.setDaemon(true);
    renderer.start();
    if (EventQueue.isDispatchThread()) {
      loop.enter();
    } else {
      try {
        renderer.join();
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
      }
    }
    return failed [0] ? null : result;
  }

  private HomeMCPHandler.Image3D create3DImage(final HomeMCPHandler.Image3DRequest request) {
    if (Boolean.getBoolean("com.eteks.sweethome3d.no3D")) {
      return null;
    }
    final Home renderedHome;
    try {
      renderedHome = request.getDrawnHome() != null ? request.getDrawnHome().clone() : this.home.clone();
      List<Level> levels = renderedHome.getLevels();
      if (request.getLevel() != null && request.getDrawnHome() == null) {
        int levelIndex = this.home.getLevels().indexOf(request.getLevel());
        if (levelIndex >= 0 && levelIndex < levels.size()) {
          renderedHome.setSelectedLevel(levels.get(levelIndex));
        }
      }
      // Every level, as the roof and upper floors are part of the picture,
      // or the selected level and the ones under it
      renderedHome.getEnvironment().setAllLevelsVisible(request.isAllLevels());
      boolean visible = true;
      for (Level level : levels) {
        level.setVisible(visible);
        if (level == renderedHome.getSelectedLevel() && !request.isAllLevels()) {
          visible = false;
        }
      }
      List<Selectable> emptySelection = Collections.emptyList();
      renderedHome.setSelectedItems(emptySelection);
      if (request.getPose() != null) {
        request.getPose().applyTo(renderedHome);
      }
    } catch (RuntimeException ex) {
      return null;
    }
    final boolean openGL = HomeMCPHandler.Image3DRequest.OPENGL.equals(request.getRenderer())
        || HomeMCPHandler.Image3DRequest.AUTO.equals(request.getRenderer());
    final HomeMCPHandler.Image3D [] result = new HomeMCPHandler.Image3D [1];
    final PhotoRenderer [] photoRenderer = new PhotoRenderer [1];
    final boolean [] timedOut = {false};
    final boolean [] done = {false};
    final SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    Thread renderer = new Thread("Sweet Home 3D MCP 3D picture") {
        @Override
        public void run() {
          try {
            int width = request.getWidth();
            int height = request.getHeight();
            BufferedImage image = null;
            String description = null;
            List<int []> pixels = null;
            List<HomeComponent3D.DrawnItem> drawnItems = null;
            int identifiedCount = request.getIdentifiedPixels() != null ? request.getIdentifiedPixels().size() : 0;
            if (identifiedCount > 0 || request.isLabels()) {
              pixels = new ArrayList<int []>();
              drawnItems = new ArrayList<HomeComponent3D.DrawnItem>();
              if (identifiedCount > 0) {
                pixels.addAll(request.getIdentifiedPixels());
              }
              if (request.isLabels()) {
                // A grid of pixels, to find the items in sight
                int step = Math.max(10, Math.round(Math.max(width, height) / 40f));
                for (int y = step / 2; y < height; y += step) {
                  for (int x = step / 2; x < width; x += step) {
                    pixels.add(new int [] {x, y});
                  }
                }
              }
            }
            if (openGL) {
              image = HomeComponent3D.createOpenGLImage(renderedHome, preferences, width, height,
                  request.isShadows(), request.isAmbientOcclusion(), pixels, drawnItems);
              if (image == null) {
                drawnItems = null;
              }
              if (image != null) {
                description = "Drawn by the OpenGL renderer (antialiasing"
                    + (request.isShadows() ? ", shadows" : "")
                    + (request.isAmbientOcclusion() ? ", ambient occlusion" : "") + ")";
              }
            }
            if (image == null) {
              image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
              PhotoRenderer rayTracer = new PhotoRenderer(renderedHome, request.isHighQuality()
                      ? PhotoRenderer.Quality.HIGH
                      : PhotoRenderer.Quality.LOW);
              synchronized (timedOut) {
                photoRenderer [0] = rayTracer;
              }
              if (!timedOut [0]) {
                rayTracer.render(image, renderedHome.getCamera(), null);
              }
              synchronized (timedOut) {
                done [0] = true;
                if (timedOut [0]) {
                  result [0] = new HomeMCPHandler.Image3D(null, null, "The ray tracer didn't finish in "
                      + request.getTimeout() + " s and was stopped. Ask for \"renderer\":\"opengl\", "
                      + "a smaller picture, or a longer \"timeout\".");
                  return;
                }
              }
              description = (openGL ? "OpenGL couldn't draw this picture: computed" : "Computed")
                  + " by the ray tracer (" + (request.isHighQuality() ? "high" : "low") + " quality)";
            }
            if (image.getType() != BufferedImage.TYPE_INT_RGB) {
              // No transparency in the pictures
              BufferedImage opaqueImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
              Graphics2D g2D = opaqueImage.createGraphics();
              g2D.drawImage(image, 0, 0, null);
              g2D.dispose();
              image = opaqueImage;
            }
            // What is drawn at the pixels to identify, and the labels of the items in sight
            List<HomeMCPHandler.IdentifiedItem> identifiedItems = null;
            List<HomeMCPHandler.IdentifiedItem> labeledItems = null;
            if (openGL && drawnItems != null && drawnItems.size() == (pixels != null ? pixels.size() : -1)) {
              if (identifiedCount > 0) {
                identifiedItems = new ArrayList<HomeMCPHandler.IdentifiedItem>();
                for (HomeComponent3D.DrawnItem drawnItem : drawnItems.subList(0, identifiedCount)) {
                  identifiedItems.add(createIdentifiedItem(renderedHome, drawnItem));
                }
              }
              if (request.isLabels()) {
                labeledItems = paintItemLabels(image, renderedHome, drawnItems.subList(identifiedCount, drawnItems.size()));
              }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            byte [] preview = null;
            if (request.getPreviewWidth() > 0 && request.getPreviewWidth() < image.getWidth()) {
              int previewWidth = request.getPreviewWidth();
              int previewHeight = Math.max(1, Math.round((float)image.getHeight() * previewWidth / image.getWidth()));
              BufferedImage previewImage = new BufferedImage(previewWidth, previewHeight, BufferedImage.TYPE_INT_RGB);
              Graphics2D g2D = previewImage.createGraphics();
              g2D.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
              g2D.drawImage(image.getScaledInstance(previewWidth, previewHeight, Image.SCALE_AREA_AVERAGING), 0, 0, null);
              g2D.dispose();
              ByteArrayOutputStream previewOut = new ByteArrayOutputStream();
              ImageIO.write(previewImage, "png", previewOut);
              preview = previewOut.toByteArray();
            }
            result [0] = new HomeMCPHandler.Image3D(out.toByteArray(), preview, description);
            if (identifiedItems != null) {
              result [0].setIdentifiedItems(identifiedItems);
            }
            if (labeledItems != null) {
              result [0].setLabeledItems(labeledItems);
            }
          } catch (Exception ex) {
            // No picture, with the reason for the client
            result [0] = new HomeMCPHandler.Image3D(null, null, "The 3D picture couldn't be created: " + ex + ".");
          } catch (LinkageError ex) {
            // 3D libraries not available, or a class needed by a plug-in
            result [0] = new HomeMCPHandler.Image3D(null, null, "The 3D picture couldn't be created: " + ex
                + ". A class or a library can't be loaded: it may be needed by a plug-in written for another "
                + "version of Sweet Home 3D.");
          } catch (OutOfMemoryError ex) {
            // Home too large to render
            result [0] = new HomeMCPHandler.Image3D(null, null, "The 3D picture couldn't be created: there isn't "
                + "enough memory left. Ask for a smaller picture, or close the other homes.");
          } finally {
            EventQueue.invokeLater(new Runnable() {
                public void run() {
                  loop.exit();
                }
              });
          }
        }
      };
    renderer.setDaemon(true);
    renderer.start();
    if (request.getTimeout() > 0) {
      Thread watchdog = new Thread("Sweet Home 3D MCP 3D picture timeout") {
          @Override
          public void run() {
            try {
              Thread.sleep(request.getTimeout() * 1000L);
            } catch (InterruptedException ex) {
              return;
            }
            synchronized (timedOut) {
              // Only the ray tracer is stopped: an OpenGL picture takes seconds
              if (!done [0] && (!openGL || photoRenderer [0] != null)) {
                timedOut [0] = true;
                if (photoRenderer [0] != null) {
                  photoRenderer [0].stop();
                }
              }
            }
          }
        };
      watchdog.setDaemon(true);
      watchdog.start();
    }
    if (EventQueue.isDispatchThread()) {
      loop.enter();
    } else {
      try {
        renderer.join();
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
      }
    }
    return result [0];
  }

  /**
   * Draws in <code>image</code> the id of each item of <code>drawnHome</code> found at the given pixels,
   * once per item, near the middle of the pixels where it's seen, and returns the items labeled
   * with the pixel of their label.
   */
  private static List<HomeMCPHandler.IdentifiedItem> paintItemLabels(BufferedImage image, Home drawnHome,
                                                                    List<HomeComponent3D.DrawnItem> drawnItems) {
    // The pixels of each item, by its id
    Map<String, List<HomeComponent3D.DrawnItem>> itemsPixels = new java.util.LinkedHashMap<String, List<HomeComponent3D.DrawnItem>>();
    for (HomeComponent3D.DrawnItem drawnItem : drawnItems) {
      String id = drawnItem.getItem() != null ? HomeMCPHandler.getDrawnItemId(drawnHome, drawnItem.getItem()) : null;
      if (id != null && !(drawnItem.getItem() instanceof Level)) {
        List<HomeComponent3D.DrawnItem> itemPixels = itemsPixels.get(id);
        if (itemPixels == null) {
          itemPixels = new ArrayList<HomeComponent3D.DrawnItem>();
          itemsPixels.put(id, itemPixels);
        }
        itemPixels.add(drawnItem);
      }
    }
    List<HomeMCPHandler.IdentifiedItem> labeledItems = new ArrayList<HomeMCPHandler.IdentifiedItem>();
    Graphics2D g2D = image.createGraphics();
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2D.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2D.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, image.getWidth() / 75)));
    java.awt.FontMetrics metrics = g2D.getFontMetrics();
    List<Rectangle> labelsBounds = new ArrayList<Rectangle>();
    for (Map.Entry<String, List<HomeComponent3D.DrawnItem>> entry : itemsPixels.entrySet()) {
      List<HomeComponent3D.DrawnItem> itemPixels = entry.getValue();
      // The pixel of the item the closest to the middle of its pixels: a point where it's seen
      double centerX = 0;
      double centerY = 0;
      for (HomeComponent3D.DrawnItem pixel : itemPixels) {
        centerX += pixel.getX();
        centerY += pixel.getY();
      }
      centerX /= itemPixels.size();
      centerY /= itemPixels.size();
      HomeComponent3D.DrawnItem labelPixel = itemPixels.get(0);
      for (HomeComponent3D.DrawnItem pixel : itemPixels) {
        if (Math.hypot(pixel.getX() - centerX, pixel.getY() - centerY)
            < Math.hypot(labelPixel.getX() - centerX, labelPixel.getY() - centerY)) {
          labelPixel = pixel;
        }
      }
      String id = entry.getKey();
      int textWidth = metrics.stringWidth(id);
      Rectangle bounds = new Rectangle(labelPixel.getX() - textWidth / 2 - 3, labelPixel.getY() - metrics.getAscent() / 2 - 2,
          textWidth + 6, metrics.getHeight() + 2);
      // Under the labels it would cover
      for (int tries = 0; tries < 6; tries++) {
        boolean covered = false;
        for (Rectangle other : labelsBounds) {
          if (other.intersects(bounds)) {
            bounds.y = other.y + other.height + 1;
            covered = true;
          }
        }
        if (!covered) {
          break;
        }
      }
      bounds.x = Math.max(0, Math.min(image.getWidth() - bounds.width, bounds.x));
      bounds.y = Math.max(0, Math.min(image.getHeight() - bounds.height, bounds.y));
      labelsBounds.add(bounds);
      // A dot where the item is, tied to its label when the label was moved
      g2D.setColor(new Color(20, 20, 20));
      g2D.fillOval(labelPixel.getX() - 2, labelPixel.getY() - 2, 5, 5);
      if (!bounds.contains(labelPixel.getX(), labelPixel.getY())) {
        g2D.drawLine(labelPixel.getX(), labelPixel.getY(), bounds.x + bounds.width / 2, bounds.y);
      }
      g2D.setColor(new Color(255, 255, 255, 215));
      g2D.fill(bounds);
      g2D.setColor(new Color(20, 20, 20));
      g2D.drawString(id, bounds.x + 3, bounds.y + metrics.getAscent() + 1);
      labeledItems.add(createIdentifiedItem(drawnHome, labelPixel));
    }
    g2D.dispose();
    return labeledItems;
  }

  /**
   * Returns what is drawn at a pixel of a picture of <code>drawnHome</code>, a piece of a group
   * of furniture being replaced by its group, which has an id.
   */
  private static HomeMCPHandler.IdentifiedItem createIdentifiedItem(Home drawnHome, HomeComponent3D.DrawnItem drawnItem) {
    Object item = drawnItem.getItem();
    Object homeItem = item != null ? HomeMCPHandler.getDrawnItem(drawnHome, item) : null;
    return new HomeMCPHandler.IdentifiedItem(drawnItem.getX(), drawnItem.getY(), homeItem,
        homeItem != item && item instanceof HomePieceOfFurniture ? ((HomePieceOfFurniture)item).getName() : null,
        drawnItem.getMaterialName(), drawnItem.getPoint(), drawnItem.getDistance());
  }

  /**
   * Exports the home at OBJ format in <code>folder</code> with the script
   * that turns it into a Blender scene ready to render, and returns that script.
   * May be called from an other thread than the event dispatch thread.
   */
  public File exportForBlender(File folder) throws RecorderException, IOException {
    if (!folder.isDirectory() && !folder.mkdirs()) {
      throw new IOException("Can't create the folder " + folder);
    }
    this.exportAllToOBJ = true;
    exportToOBJ(new File(folder, "scene.obj").getAbsolutePath());
    File script = new File(folder, "render_blender.py");
    final String [] scriptText = new String [1];
    Runnable scriptWriter = new Runnable() {
        public void run() {
          scriptText [0] = BlenderSceneScript.create(home, "scene.obj");
        }
      };
    if (EventQueue.isDispatchThread()) {
      scriptWriter.run();
    } else {
      try {
        EventQueue.invokeAndWait(scriptWriter);
      } catch (InterruptedException ex) {
        throw new InterruptedRecorderException(ex.getMessage());
      } catch (InvocationTargetException ex) {
        throw new RecorderException("Couldn't describe the home", ex.getCause());
      }
    }
    OutputStream out = new FileOutputStream(script);
    try {
      out.write(scriptText [0].getBytes("UTF-8"));
    } finally {
      out.close();
    }
    return script;
  }

  /**
   * Asks for a folder and exports the home for Blender in it.
   */
  private void showExportToBlenderDialog() {
    JFileChooser fileChooser = new JFileChooser();
    fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
    fileChooser.setDialogTitle("Export to Blender: choose an empty folder");
    if (fileChooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
      return;
    }
    final File folder = fileChooser.getSelectedFile();
    final JDialog progressDialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Export to Blender");
    JLabel progressLabel = new JLabel("Exporting the home to " + folder.getName() + "...");
    progressLabel.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
    progressDialog.add(progressLabel);
    progressDialog.pack();
    progressDialog.setLocationRelativeTo(this);
    progressDialog.setVisible(true);
    Thread exporter = new Thread("Sweet Home 3D Blender export") {
        @Override
        public void run() {
          String message;
          int messageType = JOptionPane.INFORMATION_MESSAGE;
          try {
            File script = exportForBlender(folder);
            message = "The home was exported to\n" + folder + "\n\n"
                + "To render it with Blender (blender.org), run in a terminal:\n"
                + "    blender -b -P \"" + script + "\"\n"
                + "The picture is written to render.png in that folder.\n\n"
                + "To open the scene in Blender instead and adjust it:\n"
                + "    blender -P \"" + script + "\"\n\n"
                + "The script takes the camera, the sun and the lamps from this home;\n"
                + "its first lines list the options and the values you can edit.";
          } catch (Exception ex) {
            message = "Couldn't export the home: " + ex.getMessage();
            messageType = JOptionPane.ERROR_MESSAGE;
          }
          final String shownMessage = message;
          final int shownMessageType = messageType;
          EventQueue.invokeLater(new Runnable() {
              public void run() {
                progressDialog.dispose();
                JOptionPane.showMessageDialog(HomePane.this, shownMessage, "Export to Blender", shownMessageType);
              }
            });
        }
      };
    exporter.setDaemon(true);
    exporter.start();
  }

  private static PlanComponent findPlanComponent(Component component) {
    if (component instanceof PlanComponent) {
      return (PlanComponent)component;
    } else if (component instanceof Container) {
      for (Component child : ((Container)component).getComponents()) {
        PlanComponent planComponent = findPlanComponent(child);
        if (planComponent != null) {
          return planComponent;
        }
      }
    }
    return null;
  }

  /**
   * Starts the MCP server of this home, stopped when its window is closed.
   */
  private void startMCPServer() throws IOException {
    File applicationFolder = OperatingSystem.getDefaultApplicationFolder();
    String token = HomeMCPServer.getOrCreateToken(applicationFolder);
    HomeMCPServer server = new HomeMCPServer(getMCPHandler(), token, HomeMCPServer.getConfiguredPort());
    server.start();
    this.mcpServer = server;
    // Where the bridge program launched by MCP clients finds this server
    HomeMCPServer.writePort(applicationFolder, server.getPort());
    final Window window = SwingUtilities.getWindowAncestor(this);
    if (window != null) {
      window.addWindowListener(new WindowAdapter() {
          @Override
          public void windowClosed(WindowEvent ev) {
            window.removeWindowListener(this);
            stopMCPServer();
          }
        });
    }
  }

  private void stopMCPServer() {
    if (this.mcpServer != null) {
      try {
        HomeMCPServer.clearPort(OperatingSystem.getDefaultApplicationFolder(), this.mcpServer.getPort());
      } catch (IOException ex) {
        // The bridge program will find no server at this port
      }
      this.mcpServer.stop();
      this.mcpServer = null;
    }
  }

  /**
   * Shows example prompts the design assistant currently understands. Keep this
   * list in sync with the commands handled by AssistantCommandExecutor.
   */
  private void showAssistantExamplesDialog() {
    String examples =
        "The design assistant reads your current home and selection, and can answer\n"
        + "questions or make edits. After an edit, use Edit > Undo to revert it.\n"
        + "Tip: select an object first when you say \"this\" or \"the current object\".\n\n"
        + "Ask questions:\n"
        + "  - What is the total floor area, and how many rooms?\n"
        + "  - List the rooms and their areas.\n"
        + "  - Which 3D models are the heaviest, and which should I reduce?\n\n"
        + "Make edits:\n"
        + "  - Add a chair to the right of the current object.\n"
        + "  - Place a tree 2 meters in front of the selected piece.\n"
        + "  - Add a square room connected to this room that is 100 sq ft,\n"
        + "    with 2 doors and 2 windows in appropriate places.\n"
        + "  - Create a 4m by 3m bedroom next to the living room.\n"
        + "  - Add a wall from (0,0) to (400,0).\n"
        + "  - Add a door in the middle of the south wall.\n"
        + "  - Add a 2m wide window centered on the front wall.\n"
        + "  - Select the kitchen.\n\n"
        + "Change what already exists:\n"
        + "  - Move the selected sofa 50 cm to the left.\n"
        + "  - Rotate the dining table by 90 degrees.\n"
        + "  - Make the coffee table 120 cm wide.\n"
        + "  - Paint the selected chair #336699.\n"
        + "  - Hide the current object.\n"
        + "  - Rename this room to Office.\n"
        + "  - Delete all the chairs.\n"
        + "  - Paint the walls of the kitchen light yellow and give it a tiled floor.\n"
        + "  - Show the selected trees with reduced detail.\n\n"
        + "Build the house:\n"
        + "  - Add a 5m by 4m garage against the east side of the living room.\n"
        + "  - Add a hip roof with a 35 degree pitch.\n"
        + "  - Add a first floor with two bedrooms and a bathroom.\n"
        + "  - Label each room and add a dimension line along the front wall.\n"
        + "  - Put the virtual visitor in the hall, looking at the kitchen.\n\n"
        + "Stairs, pictures and imports:\n"
        + "  - Add stairs along the east wall of the hall up to the first floor.\n"
        + "  - Add U-shaped stairs with handrails in the corner of the hall.\n"
        + "  - Move the desk and the bookcase to the first floor.\n"
        + "  - Show /home/me/plan.png behind the plan, it is 12 m wide, and trace its rooms.\n"
        + "  - How many square meters of floor and wall paint do I need?\n"
        + "  - Hang this picture above the sofa, 120 cm wide.   (use the Picture... button)\n"
        + "  - Make a rug from this picture in the middle of the living room.\n"
        + "  - Use this picture as the floor texture of the kitchen, the tiles are 30 cm wide.\n"
        + "  - This is a photo of my armchair: add the closest piece and match its size and color.\n"
        + "  - Import /home/me/models/lamp.obj next to the bed, 150 cm high.\n\n"
        + "Roofs, garden and site:\n"
        + "  - Add two gable dormers with windows on the south slope of the roof.\n"
        + "  - Make the roof 35 degrees and cut the walls of the first floor to it.\n"
        + "  - Give the bedrooms under the roof a ceiling that follows it. How much headroom is there?\n"
        + "  - Draw the lot 25 m by 22 m around the house with a 3 m setback, and check the house respects it.\n"
        + "  - Put a picket fence around the lot with a gate in front of the driveway, and a hedge along the north side.\n"
        + "  - Add a path of stepping stones from the gate to the front door.\n\n"
        + "Arrange, light and measure:\n"
        + "  - Furnish the selected room as a bedroom.\n"
        + "  - Align these pieces against the north wall and space them evenly.\n"
        + "  - How much free space is there around the dining table?\n"
        + "  - Open the front door at 80 degrees.\n"
        + "  - Make the fabric of the sofa dark blue, not its legs.\n"
        + "  - Show the sun on June 21 at 5 pm in the 3D view.\n\n"
        + "Lists and documents:\n"
        + "  - Give me the door and window schedule, and save it as a CSV file.\n"
        + "  - Put outlets every 3.6 m along the walls of the living room.\n"
        + "  - Estimate the studs needed for the walls of the first floor.\n"
        + "  - Flooring costs 45 in the kitchen and 30 elsewhere: what is the budget?\n\n"
        + "Check and repair:\n"
        + "  - Check my home for problems.\n"
        + "  - Fix the walls that don't meet.\n\n"
        + "With Claude through the MCP server (not in this chat):\n"
        + "  - Save a version before you start, and tell me what changed when you are done.\n"
        + "  - Go back to the version from before the new roof.\n"
        + "  - Try this on a copy of my home.\n"
        + "  - Export the south elevation with its dimensions, and the home as a PDF.\n"
        + "  - What did I change by hand since you last looked?\n\n"
        + "Claude can do the same from outside the application: see Tools > Claude MCP server.";
    JTextArea textArea = new JTextArea(examples);
    textArea.setEditable(false);
    textArea.setOpaque(false);
    JScrollPane scrollPane = new JScrollPane(textArea);
    scrollPane.setPreferredSize(new Dimension(520, 360));
    JOptionPane.showMessageDialog(this, scrollPane,
        this.preferences.getLocalizedString(HomePane.class, "assistantExamples"),
        JOptionPane.INFORMATION_MESSAGE);
  }

  /**
   * Displays an about dialog.
   */
  public void showAboutDialog() {
    final JTextComponent messagePane = createEditorPane(getAboutMessage());
    messagePane.setOpaque(false);
    // Run a timer that will update About message after a garbage collection
    Timer updateTimer = new Timer(1000, new ActionListener() {
        public void actionPerformed(ActionEvent ev) {
          if (messagePane.isShowing()) {
            System.gc();
            messagePane.setText(getAboutMessage());
          }
        }
      });
    updateTimer.start();

    String title = this.preferences.getLocalizedString(HomePane.class, "about.title");
    Icon   icon  = new ImageIcon(HomePane.class.getResource(
        this.preferences.getLocalizedString(HomePane.class, "about.icon")));
    try {
      String close = this.preferences.getLocalizedString(HomePane.class, "about.close");
      String showLibraries = this.preferences.getLocalizedString(HomePane.class, "about.showLibraries");
      List<Library> libraries = this.preferences.getLibraries();
      if (!libraries.isEmpty()) {
        int option = JOptionPane.showOptionDialog(this, messagePane, title,
              JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE,
              icon, new Object [] {close, showLibraries}, close);
        updateTimer.stop();
        if (option == JOptionPane.NO_OPTION) {
          showLibrariesDialog(libraries);
        }
        return;
      }
    } catch (UnsupportedOperationException ex) {
      // Environment doesn't support libraries
    } catch (IllegalArgumentException ex) {
      // Unknown about.close or about.libraries libraries
    }
    JOptionPane.showMessageDialog(this, messagePane, title, JOptionPane.INFORMATION_MESSAGE, icon);
    updateTimer.stop();
  }

  /**
   * Returns the message displayed in the about dialog.
   */
  private String getAboutMessage() {
    String messageFormat = this.preferences.getLocalizedString(HomePane.class, "about.message");
    String aboutVersion = this.controller.getVersion();
    String javaVersion = System.getProperty("java.version");
    String javaRuntimeName = System.getProperty("java.runtime.name", "Java").split("\\W") [0];
    String javaVendor = System.getProperty("java.vendor", "Oracle");
    String javaVendorUrl = System.getProperty("java.vendor.url");
    if (javaVendorUrl != null) {
      javaVendor = "<a href='" + javaVendorUrl + "'>" + javaVendor + "</a>";
    }
    try {
      String dataModel = System.getProperty("sun.arch.data.model");
      if (dataModel != null) {
        javaVersion += " - <span>" + Integer.parseInt(dataModel) + "bit</span>"; // Glue "bit" to int value to avoid rendering issues in RTL
        if (System.getProperty("os.arch").startsWith("aarch")) {
          javaVersion += " - ARM";
        }
      }
    } catch (NumberFormatException ex) {
      // Don't display data model
    } catch (AccessControlException ex) {
    }
    Runtime runtime = Runtime.getRuntime();
    float usedMemoryGigaByte = Math.max(0.1f, (runtime.totalMemory() - runtime.freeMemory()) / 1073741824f);
    float maxMemoryGigaByte = Math.max(0.1f, (runtime.maxMemory()) / 1073741824f);
    DecimalFormat format = new DecimalFormat("#.#");
    javaVersion += " - " + format.format(usedMemoryGigaByte)
        + " / " + format.format(maxMemoryGigaByte) + " "
        + (Locale.FRENCH.getLanguage().equals(Locale.getDefault().getLanguage()) ? "Go" : "GB");
    String java3dVersion = "<i>not available</i>";
    try {
      if (!Boolean.getBoolean("com.eteks.sweethome3d.no3D")) {
        Map java3dProperties = VirtualUniverse.getProperties();
        java3dVersion = (String)java3dProperties.get("j3d.version");
        if (java3dVersion != null) {
          java3dVersion = java3dVersion.split("\\s") [0];
        }
        String pipeline = (String)java3dProperties.get("j3d.pipeline");
        java3dVersion += " - " + pipeline;
        if ("JOGL".equals(pipeline)) {
          // Call com.jogamp.opengl.JoglVersion.getInstance().getAttribute(java.util.jar.Attributes.Name) by reflection
          Object joglVersionInstance = Class.forName("com.jogamp.opengl.JoglVersion").getMethod("getInstance").invoke(null);
          Method getAttributeMethod = joglVersionInstance.getClass().getMethod("getAttribute", java.util.jar.Attributes.Name.class);
          String joglVersion = (String)getAttributeMethod.invoke(joglVersionInstance, java.util.jar.Attributes.Name.IMPLEMENTATION_VERSION);
          if (joglVersion != null) {
            java3dVersion += " " + joglVersion;
          }
          String joglVendor = (String)getAttributeMethod.invoke(joglVersionInstance, java.util.jar.Attributes.Name.IMPLEMENTATION_VENDOR);
          String joglVendorUrl = (String)getAttributeMethod.invoke(joglVersionInstance, java.util.jar.Attributes.Name.IMPLEMENTATION_URL);
          if (joglVendor != null && joglVendorUrl != null) {
            String joglProvider = this.preferences.getLocalizedString(HomePane.class, "about.java3DProvider",
                "<a href='" + joglVendorUrl + "'>" + joglVendor + "</a>");
            if (joglProvider != null && joglProvider.trim().length() > 0) {
              java3dVersion += "<br>" + joglProvider;
            }
          }
        }
      }
    } catch (Throwable ex) {
      // No Java 3D libraries or refused reflection calls
    }
    return String.format(messageFormat, aboutVersion, javaVersion, java3dVersion, javaRuntimeName, javaVendor);
  }

  /**
   * Returns a component able to display message with active links.
   */
  private JTextComponent createEditorPane(String message) {
    // Use an uneditable editor pane to let user select text in dialog
    JEditorPane messagePane = new JEditorPane("text/html", message);
    messagePane.setEditable(false);
    if (SwingTools.getResolutionScale() != 1) {
      messagePane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
    }
    // Add a listener that displays hyperlinks content in browser
    messagePane.addHyperlinkListener(new HyperlinkListener() {
        public void hyperlinkUpdate(HyperlinkEvent ev) {
          if (ev.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
            SwingTools.showDocumentInBrowser(ev.getURL());
          }
        }
      });
    return messagePane;
  }

  /**
   * Displays the given <code>libraries</code> in a dialog.
   */
  private void showLibrariesDialog(List<Library> libraries) {
    String title = this.preferences.getLocalizedString(HomePane.class, "libraries.title");
    Map<String, String> librariesLabels = new LinkedHashMap<String, String>();
    librariesLabels.put(UserPreferences.FURNITURE_LIBRARY_TYPE,
        this.preferences.getLocalizedString(HomePane.class, "libraries.furnitureLibraries"));
    librariesLabels.put(UserPreferences.TEXTURES_LIBRARY_TYPE,
        this.preferences.getLocalizedString(HomePane.class, "libraries.texturesLibraries"));
    librariesLabels.put(UserPreferences.LANGUAGE_LIBRARY_TYPE,
        this.preferences.getLocalizedString(HomePane.class, "libraries.languageLibraries"));
    librariesLabels.put(PluginManager.PLUGIN_LIBRARY_TYPE,
        this.preferences.getLocalizedString(HomePane.class, "libraries.plugins"));

    JPanel messagePanel = new JPanel(new GridBagLayout());
    int row = 0;
    for (Map.Entry<String, String> librariesEntry : librariesLabels.entrySet()) {
      final List<Library> typeLibraries = new ArrayList<Library>();
      for (Library library : libraries) {
        if (librariesEntry.getKey().equals(library.getType())) {
          typeLibraries.add(library);
        }
      }
      // If there's some library of the given type
      if (!typeLibraries.isEmpty()) {
        // Add a label
        messagePanel.add(new JLabel(librariesEntry.getValue()), new GridBagConstraints(
            0, row++, 1, 1, 0, 0, GridBagConstraints.LINE_START,
            GridBagConstraints.NONE, new Insets(row == 0 ? 0 : 5, 2, 2, 0), 0, 0));
        // Add a description table
        JTable librariesTable = createLibrariesTable(typeLibraries);
        JScrollPane librariesScrollPane = SwingTools.createScrollPane(librariesTable);
        librariesScrollPane.setPreferredSize(new Dimension(
            Math.round(500 * SwingTools.getResolutionScale()),
            librariesTable.getTableHeader().getPreferredSize().height + librariesTable.getRowHeight() * 5 + 3));
        messagePanel.add(librariesScrollPane, new GridBagConstraints(
            0, row++, 1, 1, 1, 1, GridBagConstraints.CENTER,
            GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0));
      }
    }
    SwingTools.showMessageDialog(this, messagePanel, title, JOptionPane.PLAIN_MESSAGE);
  }

  /**
   * Returns a table describing each library of the given collection.
   */
  private JTable createLibrariesTable(final List<Library> libraries) {
    AbstractTableModel librariesTableModel = new AbstractTableModel() {
        private String [] columnNames = {
            preferences.getLocalizedString(HomePane.class, "libraries.libraryFileColumn"),
            preferences.getLocalizedString(HomePane.class, "libraries.libraryNameColumn"),
            preferences.getLocalizedString(HomePane.class, "libraries.libraryVersionColumn"),
            preferences.getLocalizedString(HomePane.class, "libraries.libraryLicenseColumn"),
            preferences.getLocalizedString(HomePane.class, "libraries.libraryProviderColumn")};

        public int getRowCount() {
          return libraries.size();
        }

        public int getColumnCount() {
          return columnNames.length;
        }

        @Override
        public String getColumnName(int column) {
          return columnNames [column];
        }

        public Object getValueAt(int rowIndex, int columnIndex) {
          Library library = libraries.get(rowIndex);
          switch (columnIndex) {
            case 0 : return library.getLocation();
            case 1 : return library.getName() != null
                ? library.getName()
                : library.getDescription();
            case 2 : return library.getVersion();
            case 3 : return library.getLicense();
            case 4 : return library.getProvider();
            default : throw new IllegalArgumentException();
          }
        }
      };

    final JTable librariesTable = new JTable(librariesTableModel) {
        @Override
        public String getToolTipText(MouseEvent ev) {
          if (columnAtPoint(ev.getPoint()) == 0) {
            int row = rowAtPoint(ev.getPoint());
            if (row >= 0) {
              // Display the full path of the library as a tool tip
              return libraries.get(row).getLocation();
            }
          }
          return null;
        }
      };

    float resolutionScale = SwingTools.getResolutionScale();
    if (resolutionScale != 1) {
      // Adapt row height to specified resolution scale
      librariesTable.setRowHeight(Math.round(librariesTable.getRowHeight() * resolutionScale));
    }
    // Set column widths
    librariesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    TableColumnModel columnModel = librariesTable.getColumnModel();
    int [] columnMinWidths = {15, 20, 7, 50, 20};
    Font defaultFont = new DefaultTableCellRenderer().getFont();
    int charWidth;
    if (defaultFont != null) {
      charWidth = getFontMetrics(defaultFont).getWidths() ['A'];
    } else {
      charWidth = 10;
    }
    for (int i = 0; i < columnMinWidths.length; i++) {
      columnModel.getColumn(i).setPreferredWidth(columnMinWidths [i] * charWidth);
    }

    // Check if it's possible to show a folder
    boolean desktopOpenSupport = false;
    if (OperatingSystem.isJavaVersionGreaterOrEqual("1.6")) {
      try {
        // Check Java SE 6 java.awt.Desktop may be used by reflection to
        // ensure Java SE 5 compatibility
        Class<?> desktopClass = Class.forName("java.awt.Desktop");
        Object desktopInstance = desktopClass.getMethod("getDesktop").invoke(null);
        Class<?> desktopActionClass = Class.forName("java.awt.Desktop$Action");
        Method isSupportedMethod = desktopClass.getMethod("isSupported", desktopActionClass);
        desktopOpenSupport = (Boolean)isSupportedMethod.invoke(desktopInstance,
            desktopActionClass.getMethod("valueOf", String.class).invoke(null, "OPEN"));
      } catch (Exception ex) {
        // For any exception, let's consider simply the open method isn't supported
      }
    }
    final boolean canOpenFolder = desktopOpenSupport || OperatingSystem.isMacOSX() || OperatingSystem.isLinux();

    // Display first column as a link
    columnModel.getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
        {
          if (canOpenFolder) {
            setForeground(Color.BLUE);
          }
        }

        public Component getTableCellRendererComponent(JTable table, Object value,
                              boolean isSelected, boolean hasFocus, int row, int column) {
          String location = (String)value;
          try {
            location = new URL(location).getFile().substring(location.lastIndexOf('/') + 1);
          } catch (MalformedURLException ex) {
            // Must be a file
            location = location.substring(location.lastIndexOf(File.separatorChar) + 1);
          }
          super.getTableCellRendererComponent(table, location, isSelected, hasFocus, row, column);
          return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
          super.paintComponent(g);
          if (canOpenFolder) {
            // Paint underline
            Insets insets = getInsets();
            g.drawLine(insets.left, getHeight() - 1 - insets.bottom,
                Math.min(getPreferredSize().width, getWidth()) - insets.right,
                getHeight() - 1 - insets.bottom);
          }
        }
      });
    if (canOpenFolder) {
      librariesTable.addMouseListener(new MouseAdapter() {
          @Override
          public void mouseClicked(MouseEvent ev) {
            if (librariesTable.columnAtPoint(ev.getPoint()) == 0) {
              int row = librariesTable.rowAtPoint(ev.getPoint());
              if (row >= 0) {
                String location = libraries.get(row).getLocation();
                try {
                  new URL(location);
                } catch (MalformedURLException ex) {
                  showLibraryFolderInSystem(location);
                }
              }
            }
          }
        });
    }
    return librariesTable;
  }

  /**
   * Opens the folder containing the given library in a system window if possible.
   */
  protected void showLibraryFolderInSystem(String libraryLocation) {
    File folder = new File(libraryLocation).getParentFile();

    Object desktopInstance = null;
    Method openMethod = null;
    if (OperatingSystem.isJavaVersionGreaterOrEqual("1.6")) {
      try {
        // Call Java SE 6 java.awt.Desktop open method by reflection to
        // ensure Java SE 5 compatibility
        Class<?> desktopClass = Class.forName("java.awt.Desktop");
        desktopInstance = desktopClass.getMethod("getDesktop").invoke(null);
        Class<?> desktopActionClass = Class.forName("java.awt.Desktop$Action");
        Method isSupportedMethod = desktopClass.getMethod("isSupported", desktopActionClass);
        if ((Boolean)isSupportedMethod.invoke(desktopInstance,
            desktopActionClass.getMethod("valueOf", String.class).invoke(null, "OPEN"))) {
          openMethod = desktopClass.getMethod("open", File.class);
        }
      } catch (Exception ex) {
        // For any exception, let's consider simply the open method isn't available
      }
    }

    try {
      if (openMethod != null) {
        openMethod.invoke(desktopInstance, folder);
      } else if (OperatingSystem.isMacOSX()) {
        Runtime.getRuntime().exec(new String [] {"open", folder.getAbsolutePath()});
      } else { // Linux
        Runtime.getRuntime().exec(new String [] {"xdg-open", folder.getAbsolutePath()});
      }
    } catch (Exception ex2) {
      ex2.printStackTrace();
    }
  }

  /**
   * Displays the given message and returns <code>false</code> if the user
   * doesn't want to be informed of the shown updates anymore.
   * @param updatesMessage the message to display
   * @param showOnlyMessage if <code>false</code> a check box proposing not to display
   *                    again shown updates will be shown.
   */
  public boolean showUpdatesMessage(String updatesMessage,
                                    boolean showOnlyMessage) {
    if (!showOnlyMessage) {
      // Ignore the request if a frame in the program different from the ancestor of this pane
      // is already showing a dialog box
      for (Frame frame : Frame.getFrames()) {
        if (frame != SwingUtilities.getWindowAncestor(this)) {
          for (Window window : frame.getOwnedWindows()) {
            if (window.isShowing() && window instanceof Dialog) {
              return true;
            }
          }
        }
      }
    }

    JPanel updatesPanel = new JPanel(new GridBagLayout());
    final JScrollPane messageScrollPane = new JScrollPane(createEditorPane(updatesMessage));
    messageScrollPane.setPreferredSize(new Dimension(500, 400));
    messageScrollPane.addAncestorListener(new AncestorListener() {
        public void ancestorAdded(AncestorEvent ev) {
          // Force view position to the origin
          messageScrollPane.getViewport().setViewPosition(new Point(0, 0));
        }

        public void ancestorRemoved(AncestorEvent ev) {
        }

        public void ancestorMoved(AncestorEvent ev) {
        }
      });
    updatesPanel.add(messageScrollPane, new GridBagConstraints(
        0, 0, 1, 1, 1, 1, GridBagConstraints.CENTER,
        GridBagConstraints.BOTH, new Insets(0, 0, (int)(5 * SwingTools.getResolutionScale()), 0), 0, 0));

    // Add a check box that lets user choose whether he wants to display the update again at next program launch
    JCheckBox doNotDisplayShownUpdatesCheckBox = new JCheckBox(
        SwingTools.getLocalizedLabelText(this.preferences, HomePane.class, "doNotDisplayShownUpdatesCheckBox.text"));
    if (!OperatingSystem.isMacOSX()) {
      doNotDisplayShownUpdatesCheckBox.setMnemonic(KeyStroke.getKeyStroke(
          this.preferences.getLocalizedString(HomePane.class, "doNotDisplayShownUpdatesCheckBox.mnemonic")).getKeyCode());
    }
    if (!showOnlyMessage) {
      updatesPanel.add(doNotDisplayShownUpdatesCheckBox, new GridBagConstraints(
          0, 1, 1, 1, 1, 1, GridBagConstraints.CENTER,
          GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
    }

    SwingTools.showMessageDialog(this, updatesPanel,
        this.preferences.getLocalizedString(HomePane.class, "showUpdatesMessage.title"),
        JOptionPane.PLAIN_MESSAGE, doNotDisplayShownUpdatesCheckBox);
    return !doNotDisplayShownUpdatesCheckBox.isSelected();
  }

  /**
   * Shows a print dialog to print the home displayed by this pane.
   * @return a print task to execute or <code>null</code> if the user canceled print.
   *    The <code>call</code> method of the returned task may throw a
   *    {@link RecorderException RecorderException} exception if print failed
   *    or an {@link InterruptedRecorderException InterruptedRecorderException}
   *    exception if it was interrupted.
   */
  public Callable<Void> showPrintDialog() {
    PageFormat pageFormat = HomePrintableComponent.getPageFormat(this.home.getPrint());
    final PrinterJob printerJob = PrinterJob.getPrinterJob();
    printerJob.setPrintable(new HomePrintableComponent(this.home, this.controller, getFont()), pageFormat);
    String jobName = this.preferences.getLocalizedString(HomePane.class, "print.jobName");
    if (this.home.getName() != null) {
      jobName += " - " + this.controller.getContentManager().getPresentationName(
          this.home.getName(), ContentManager.ContentType.SWEET_HOME_3D);
    }
    printerJob.setJobName(jobName);
    if (printerJob.printDialog()) {
      return new Callable<Void>() {
          private List<Selectable> selectedItems;

          public Void call() throws RecorderException, InterruptedPrinterException {
            this.selectedItems = home.getSelectedItems();
            // Ensure to print 3D view image without selection
            boolean emptySelection = (home.getPrint() == null || home.getPrint().isView3DPrinted())
                && preferences.isEditingIn3DViewEnabled()
                && !selectedItems.isEmpty();
            if (emptySelection) {
              EventQueue.invokeLater(new Runnable() {
                  public void run() {
                    List<Selectable> emptyList = Collections.emptyList();
                    home.setSelectedItems(emptyList);
                  }
                });

              try {
                // Wait selection change is processed
                EventQueue.invokeAndWait(new Runnable() {
                    public void run() {
                    }
                  });
              } catch (InvocationTargetException ex) {
              } catch (InterruptedException ex) {
                throw new InterruptedRecorderException("Print interrupted");
              }
            }

            try {
              printerJob.print();
            } catch (InterruptedPrinterException ex) {
              throw new InterruptedRecorderException("Print interrupted");
            } catch (PrinterException ex) {
              throw new RecorderException("Couldn't print", ex);
            }

            if (emptySelection) {
              EventQueue.invokeLater(new Runnable() {
                  public void run() {
                    home.setSelectedItems(selectedItems);
                  }
                });
            }
            return null;
          }
        };
    } else {
      return null;
    }
  }

  /**
   * Shows a content chooser save dialog to print a home in a PDF file.
   */
  public String showPrintToPDFDialog(String homeName) {
    return this.controller.getContentManager().showSaveDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "printToPDFDialog.title"),
        ContentManager.ContentType.PDF, homeName);
  }

  /**
   * Prints a home to a given PDF file. This method may be overridden
   * to write to another kind of output stream.
   * Caution !!! This method may be called from an other thread than EDT.
   */
  public void printToPDF(String pdfFile) throws RecorderException {
    final List<Selectable> selectedItems = home.getSelectedItems();
    boolean emptySelection = (home.getPrint() == null || home.getPrint().isView3DPrinted())
        && preferences.isEditingIn3DViewEnabled()
        && !selectedItems.isEmpty();
    if (emptySelection) {
      if (EventQueue.isDispatchThread()) {
        System.out.println("Can't avoid printing selection!");
      } else {
        // Print 3D view image without selection
        EventQueue.invokeLater(new Runnable() {
            public void run() {
              List<Selectable> emptySelection = Collections.emptyList();
              home.setSelectedItems(emptySelection);
            }
          });

        try {
          // Wait selection change is processed
          EventQueue.invokeAndWait(new Runnable() {
              public void run() {
              }
            });
        } catch (InvocationTargetException ex) {
        } catch (InterruptedException ex) {
          throw new InterruptedRecorderException("Print interrupted");
        }
      }
    }

    OutputStream outputStream = null;
    boolean printInterrupted = false;
    try {
      outputStream = new FileOutputStream(pdfFile);
      new HomePDFPrinter(this.home, this.preferences, this.controller, getFont())
          .write(outputStream);
    } catch (InterruptedIOException ex) {
      printInterrupted = true;
      throw new InterruptedRecorderException("Print interrupted");
    } catch (IOException ex) {
      throw new RecorderException("Couldn't export to PDF", ex);
    } finally {
      if (emptySelection
          && !EventQueue.isDispatchThread()) {
        EventQueue.invokeLater(new Runnable() {
            public void run() {
              home.setSelectedItems(selectedItems);
            }
          });
      }

      try {
        if (outputStream != null) {
          outputStream.close();
        }
        // Delete the file if printing is interrupted
        if (printInterrupted) {
          new File(pdfFile).delete();
        }
      } catch (IOException ex) {
        throw new RecorderException("Couldn't export to PDF", ex);
      }
    }
  }

  /**
   * Shows a content chooser save dialog to export furniture list in a CSV file.
   */
  public String showExportToCSVDialog(String homeName) {
    return this.controller.getContentManager().showSaveDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "exportToCSVDialog.title"),
        ContentManager.ContentType.CSV, homeName);
  }

  /**
   * Exports furniture list to a given CSV file.
   * Caution !!! This method may be called from an other thread than EDT.
   */
  public void exportToCSV(String csvFile) throws RecorderException {
    View view = this.controller.getFurnitureController().getView();
    ExportableView furnitureView;
    if (view instanceof ExportableView
        && ((ExportableView)view).isFormatTypeSupported(ExportableView.FormatType.CSV)) {
      furnitureView = (ExportableView)view;
    } else {
      furnitureView = new FurnitureTable(this.home, this.preferences);
    }

    OutputStream out = null;
    boolean exportInterrupted = false;
    try {
      out = new BufferedOutputStream(new FileOutputStream(csvFile));
      furnitureView.exportData(out, ExportableView.FormatType.CSV, null);
    } catch (InterruptedIOException ex) {
      exportInterrupted = true;
      throw new InterruptedRecorderException("Export to " + csvFile + " interrupted");
    } catch (IOException ex) {
      throw new RecorderException("Couldn't export to CSV in " + csvFile, ex);
    } finally {
      if (out != null) {
        try {
          out.close();
          // Delete the file if exporting is interrupted
          if (exportInterrupted) {
            new File(csvFile).delete();
          }
        } catch (IOException ex) {
          throw new RecorderException("Couldn't export to CSV in " + csvFile, ex);
        }
      }
    }
  }

  /**
   * Shows a content chooser save dialog to export a home plan in a SVG file.
   */
  public String showExportToSVGDialog(String homeName) {
    return this.controller.getContentManager().showSaveDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "exportToSVGDialog.title"),
        ContentManager.ContentType.SVG, homeName);
  }

  /**
   * Exports the plan objects to a given SVG file.
   * Caution !!! This method may be called from an other thread than EDT.
   */
  public void exportToSVG(String svgFile) throws RecorderException {
    View view = this.controller.getPlanController().getView();
    final ExportableView planView;
    if (view instanceof ExportableView
        && ((ExportableView)view).isFormatTypeSupported(ExportableView.FormatType.SVG)) {
      planView = (ExportableView)view;
    } else {
      planView = new PlanComponent(cloneHomeInEventDispatchThread(this.home), this.preferences, null);
    }

    OutputStream outputStream = null;
    boolean exportInterrupted = false;
    try {
      outputStream = new BufferedOutputStream(new FileOutputStream(svgFile));
      planView.exportData(outputStream, ExportableView.FormatType.SVG, null);
    } catch (InterruptedIOException ex) {
      exportInterrupted = true;
      throw new InterruptedRecorderException("Export to " + svgFile + " interrupted");
    } catch (IOException ex) {
      throw new RecorderException("Couldn't export to SVG in " + svgFile, ex);
    } finally {
      if (outputStream != null) {
        try {
          outputStream.close();
          // Delete the file if exporting is interrupted
          if (exportInterrupted) {
            new File(svgFile).delete();
          }
        } catch (IOException ex) {
          throw new RecorderException("Couldn't export to SVG in " + svgFile, ex);
        }
      }
    }
  }

  /**
   * Shows a content chooser save dialog to export a 3D home in a OBJ file.
   */
  public String showExportToOBJDialog(String homeName) {
    homeName = this.controller.getContentManager().showSaveDialog(this,
        this.preferences.getLocalizedString(HomePane.class, "exportToOBJDialog.title"),
        ContentManager.ContentType.OBJ, homeName);

    this.exportAllToOBJ = true;
    List<Selectable> selectedItems = this.home.getSelectedItems();
    if (homeName != null
        && !selectedItems.isEmpty()
        && (selectedItems.size() > 1
            || !(selectedItems.get(0) instanceof Camera))
        && Home.getDimensionLinesSubList(selectedItems).size() < selectedItems.size()) {
      // Ask if all home items or selected items should be exported
      String message = this.preferences.getLocalizedString(HomePane.class, "confirmExportAllToOBJ.message");
      String title = this.preferences.getLocalizedString(HomePane.class, "confirmExportAllToOBJ.title");
      String exportAll = this.preferences.getLocalizedString(HomePane.class, "confirmExportAllToOBJ.exportAll");
      String exportSelection = this.preferences.getLocalizedString(HomePane.class, "confirmExportAllToOBJ.exportSelection");
      String cancel = this.preferences.getLocalizedString(HomePane.class, "confirmExportAllToOBJ.cancel");
      int response = SwingTools.showOptionDialog(this, message, title, JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
          new Object [] {exportAll, exportSelection, cancel}, exportAll);
      if (response == JOptionPane.NO_OPTION) {
        this.exportAllToOBJ = false;
      } else if (response != JOptionPane.YES_OPTION) {
        return null;
      }
    }
    return homeName;
  }

  /**
   * Exports the objects of the 3D view to the given OBJ file.
   * Caution !!! This method may be called from an other thread than EDT.
   */
  public void exportToOBJ(String objFile) throws RecorderException {
    // Export the original high detail models, never the reduced viewport LODs
    Object3DBranchFactory object3dFactory = new Object3DBranchFactory(this.preferences);
    object3dFactory.setUseModelLODs(false);
    exportToOBJ(objFile, object3dFactory);
  }

  /**
   * Exports to an OBJ file the objects of the 3D view created with the given factory.
   * Caution !!! This method may be called from an other thread than EDT.
   */
  protected void exportToOBJ(String objFile, Object3DFactory object3dFactory) throws RecorderException {
    String header = this.preferences != null
        ? this.preferences.getLocalizedString(HomePane.class,
                                              "exportToOBJ.header", new Date())
        : "";

    // Use a clone of home to ignore selection and for thread safety
    OBJExporter.exportHomeToFile(cloneHomeInEventDispatchThread(this.home),
        objFile, header, this.exportAllToOBJ, object3dFactory);
  }

  /**
   * Generates persistent LOD models for all high-complexity furniture in this home.
   */
  public void generateModelLODs() {
    generateModelLODs(this.home.getFurniture(), true);
  }

  private void generateModelLODs(Collection<HomePieceOfFurniture> furniture, final boolean showStatus) {
    final Set<Content> models = new HashSet<Content>();
    collectLODModels(furniture, models);
    generateModelLODs(models, null, showStatus);
  }

  /**
   * Generates LOD models for the given <code>models</code>. A non-null
   * <code>targetRatio</code> (0&nbsp;&lt;&nbsp;ratio&nbsp;&le;&nbsp;1) forces a
   * manual reduction level and regenerates even existing LODs; a null ratio uses
   * the automatic level and skips models below the size threshold.
   */
  private void generateModelLODs(Set<Content> models, final Float targetRatio, final boolean showStatus) {
    generateModelLODs(models, targetRatio, showStatus, false);
  }

  /**
   * Generates LOD models for the given <code>models</code>. If
   * <code>keepHomeUnmodified</code> is <code>true</code>, a home that wasn't
   * modified remains so: the generated models are saved with the next
   * modification, and generated again otherwise.
   */
  private void generateModelLODs(Set<Content> models, final Float targetRatio, final boolean showStatus,
                                 final boolean keepHomeUnmodified) {
    if (models.isEmpty()) {
      if (showStatus) {
        JOptionPane.showMessageDialog(this,
            "All furniture models already have an LOD cache or don't use a 3D model.",
            "Generate model LOD cache", JOptionPane.INFORMATION_MESSAGE);
      }
      return;
    }
    if (!ModelLODGenerator.isAvailable()) {
      if (showStatus) {
        JOptionPane.showMessageDialog(this,
            "Model LOD generation requires the native sweethome3d_model_lod library.",
            "Generate model LOD cache", JOptionPane.ERROR_MESSAGE);
      }
      return;
    }

    // Automatic generation (at furniture addition) works silently and ignores
    // the models already known to be too small to deserve a simplified version
    final boolean automatic = !showStatus && targetRatio == null;
    final List<Content> queuedModels = new ArrayList<Content>();
    synchronized (this.generatingModelLODs) {
      for (Content model : models) {
        if (automatic) {
          int vertexCount = ModelManager.getInstance().getModelVertexCount(model);
          if (this.modelsWithoutLOD.contains(model)
              || vertexCount > 0 && vertexCount <= ModelLODGenerator.DEFAULT_VERTEX_THRESHOLD) {
            continue;
          }
        }
        if (!this.generatingModelLODs.contains(model)) {
          this.generatingModelLODs.add(model);
          queuedModels.add(model);
        }
      }
    }
    if (queuedModels.isEmpty()) {
      return;
    }

    // Show non-modal progress feedback so the user knows the LOD engine is busy
    final int totalModels = queuedModels.size();
    final JProgressBar progressBar = new JProgressBar(0, totalModels);
    progressBar.setStringPainted(true);
    final JLabel progressLabel = new JLabel(this.preferences.getLocalizedString(
        HomePane.class, "generateModelLODsProgress.label"));
    JPanel progressPanel = new JPanel(new BorderLayout(0, 8));
    progressPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
    progressPanel.add(progressLabel, BorderLayout.NORTH);
    progressPanel.add(progressBar, BorderLayout.CENTER);
    final JDialog progressDialog = new JDialog(SwingUtilities.getWindowAncestor(this),
        this.preferences.getLocalizedString(HomePane.class, "generateModelLODsProgress.title"));
    progressDialog.add(progressPanel);
    progressDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
    progressDialog.pack();
    progressDialog.setLocationRelativeTo(this);
    if (!automatic) {
      progressDialog.setVisible(true);
    }

    Thread generatorThread = new Thread("Sweet Home 3D model LOD generator") {
        @Override
        public void run() {
          final java.util.concurrent.atomic.AtomicInteger generatedCount = new java.util.concurrent.atomic.AtomicInteger();
          final java.util.concurrent.atomic.AtomicInteger processedCount = new java.util.concurrent.atomic.AtomicInteger();
          final Exception [] lastError = {null};
          // Simplify a few models at the same time, each one keeping its vertices in memory meanwhile
          int threadCount = Math.max(1, Math.min(Math.min(4, queuedModels.size()),
              Runtime.getRuntime().availableProcessors() - 1));
          java.util.concurrent.ExecutorService generatorsExecutor =
              java.util.concurrent.Executors.newFixedThreadPool(threadCount, new java.util.concurrent.ThreadFactory() {
                  public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "Sweet Home 3D model LOD generator");
                    thread.setDaemon(true);
                    if (automatic) {
                      // Leave the processor to the views
                      thread.setPriority(Thread.MIN_PRIORITY);
                    }
                    return thread;
                  }
                });
          try {
          for (final Content model : queuedModels) {
            generatorsExecutor.execute(new Runnable() {
              public void run() {
            try {
              ModelLODGenerator generator = new ModelLODGenerator();
              final ModelLOD modelLOD = targetRatio != null
                  ? generator.generate(model, targetRatio.floatValue())
                  : generator.generate(model);
              if (modelLOD != null) {
                EventQueue.invokeLater(new Runnable() {
                    public void run() {
                      boolean modified = home.isModified();
                      home.setModelLOD(model, modelLOD);
                      if (keepHomeUnmodified && !modified) {
                        home.setModified(false);
                      }
                    }
                  });
                generatedCount.incrementAndGet();
              } else if (targetRatio == null) {
                modelsWithoutLOD.add(model);
              }
            } catch (Exception ex) {
              lastError [0] = ex;
            } catch (OutOfMemoryError ex) {
              // A huge model mustn't prevent the other ones from being simplified
              lastError [0] = new RuntimeException("Not enough memory to simplify a model");
            } finally {
              synchronized (generatingModelLODs) {
                generatingModelLODs.remove(model);
              }
              final int processed = processedCount.incrementAndGet();
              EventQueue.invokeLater(new Runnable() {
                  public void run() {
                    if (processed > progressBar.getValue()) {
                      progressBar.setValue(processed);
                      progressLabel.setText(preferences.getLocalizedString(
                          HomePane.class, "generateModelLODsProgress.message", processed, totalModels));
                    }
                  }
                });
            }
              }
            });
          }
          generatorsExecutor.shutdown();
          try {
            generatorsExecutor.awaitTermination(1, java.util.concurrent.TimeUnit.DAYS);
          } catch (InterruptedException ex) {
            generatorsExecutor.shutdownNow();
          }
          } finally {
            generatorsExecutor.shutdown();
            // Whatever happened, never leave the undismissable progress dialog
            // on screen or models marked as being generated
            synchronized (generatingModelLODs) {
              generatingModelLODs.removeAll(queuedModels);
            }
            EventQueue.invokeLater(new Runnable() {
                public void run() {
                  progressDialog.dispose();
                }
              });
          }
          if (showStatus) {
            EventQueue.invokeLater(new Runnable() {
                public void run() {
                  if (lastError [0] != null && generatedCount.get() == 0) {
                    JOptionPane.showMessageDialog(HomePane.this,
                        "No model LOD cache was generated:\n" + lastError [0].getMessage(),
                        "Generate model LOD cache", JOptionPane.ERROR_MESSAGE);
                  } else {
                    JOptionPane.showMessageDialog(HomePane.this,
                        "Generated " + generatedCount.get() + " model LOD cache entr"
                            + (generatedCount.get() == 1 ? "y." : "ies."),
                        "Generate model LOD cache", JOptionPane.INFORMATION_MESSAGE);
                  }
                }
              });
          }
        }
      };
    generatorThread.setDaemon(true);
    if (automatic) {
      // Leave the processor to the views
      generatorThread.setPriority(Thread.MIN_PRIORITY);
    }
    generatorThread.start();
  }

  private void collectLODModels(Collection<HomePieceOfFurniture> furniture, Set<Content> models) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof HomeFurnitureGroup) {
        collectLODModels(((HomeFurnitureGroup)piece).getFurniture(), models);
      } else {
        Content model = piece.getModel();
        if (model != null && this.home.getModelLOD(model) == null) {
          models.add(model);
        }
      }
    }
  }

  /**
   * Sets the visibility of all selected furniture items in the given furniture view.
   */
  /**
   * Returns whether the 3D view pane is currently shown (not collapsed).
   */
  private boolean isView3DPaneVisible() {
    return this.planView3DSplitPane == null
        || this.planView3DSplitPane.getBottomComponent() == null
        || this.planView3DSplitPane.getBottomComponent().getHeight() > 0;
  }

  /**
   * Shows or collapses the 3D view pane. Collapsing it to a zero-height 3D view
   * makes {@code HomeComponent3D} dispose its universe and stop listening to home
   * changes, so editing no longer updates the 3D scene; restoring it rebuilds the
   * scene from the current home.
   */
  private void setView3DPaneVisible(boolean visible) {
    final JSplitPane splitPane = this.planView3DSplitPane;
    if (splitPane == null) {
      return;
    }
    if (visible) {
      int location = this.lastView3DDividerLocation > 0
          ? this.lastView3DDividerLocation
          : splitPane.getHeight() / 2;
      splitPane.setDividerLocation(location);
    } else {
      if (isView3DPaneVisible()) {
        this.lastView3DDividerLocation = splitPane.getDividerLocation();
      }
      splitPane.setDividerLocation(1.0);
    }
  }

  private void setSelectedFurnitureVisible(JComponent furnitureView, boolean visible) {
    // The furniture table selection mirrors the home selection; getValueAt returns
    // display values, not pieces, so read the selected pieces from the home.
    if (this.controller != null) {
      // Go through the controller, so the change is undoable and marks the home as modified
      this.controller.getFurnitureController().setSelectedFurnitureVisible(visible);
    } else {
      for (Selectable item : this.home.getSelectedItems()) {
        if (item instanceof HomePieceOfFurniture) {
          setPieceVisible((HomePieceOfFurniture)item, visible);
        }
      }
    }
  }

  /**
   * Recursively sets visibility on a piece and its children if it's a group.
   */
  private void setPieceVisible(HomePieceOfFurniture piece, boolean visible) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture child : ((HomeFurnitureGroup)piece).getFurniture()) {
        setPieceVisible(child, visible);
      }
    }
    piece.setVisible(visible);
  }

  /**
   * Returns <code>true</code> if the 3D view currently displays reduced models
   * for the pieces opted into reduced detail.
   */
  private boolean isModelLODsUsedInView() {
    View view3D = this.controller.getHomeController3D().getView();
    return !(view3D instanceof HomeComponent3D)
        || ((HomeComponent3D)view3D).isModelLODsUsedInView();
  }

  /**
   * Sets whether the 3D view displays reduced models for opted-in pieces (the
   * default) or always shows the original high detail models.
   */
  private void setModelLODsUsedInView(boolean used) {
    View view3D = this.controller.getHomeController3D().getView();
    if (view3D instanceof HomeComponent3D) {
      ((HomeComponent3D)view3D).setModelLODsUsedInView(used);
    }
  }

  /**
   * Returns the leaf pieces of the selected furniture, descending into groups.
   */
  private List<HomePieceOfFurniture> getSelectedLeafPieces() {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (Selectable item : this.home.getSelectedItems()) {
      if (item instanceof HomePieceOfFurniture) {
        collectLeafPieces((HomePieceOfFurniture)item, pieces);
      }
    }
    return pieces;
  }

  private void collectLeafPieces(HomePieceOfFurniture piece, List<HomePieceOfFurniture> pieces) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture child : ((HomeFurnitureGroup)piece).getFurniture()) {
        collectLeafPieces(child, pieces);
      }
    } else {
      pieces.add(piece);
    }
  }

  /**
   * Sets whether the selected furniture is displayed with reduced detail (low
   * poly) in the 3D view. When turning reduced detail on, the reduced model is
   * auto-generated for any model that doesn't have one yet. The original model
   * is always kept for rendering and exports.
   */
  private void setSelectedFurnitureReducedDetailInView(boolean reduced) {
    Set<Content> modelsToGenerate = new HashSet<Content>();
    List<HomePieceOfFurniture> pieces = getSelectedLeafPieces();
    setFurnitureReducedDetail(pieces, reduced);
    for (HomePieceOfFurniture piece : pieces) {
      Content model = piece.getModel();
      if (reduced && model != null && this.home.getModelLOD(model) == null) {
        modelsToGenerate.add(model);
      }
    }
    if (!modelsToGenerate.isEmpty()) {
      generateModelLODs(modelsToGenerate, null, false);
    }
  }

  /**
   * Switches the reduced detail display of the given pieces with an undoable
   * edit when a furniture controller is available.
   */
  private void setFurnitureReducedDetail(List<HomePieceOfFurniture> pieces, boolean reduced) {
    if (this.controller != null && this.controller.getFurnitureController() != null) {
      this.controller.getFurnitureController().setFurnitureReducedDetail(pieces, reduced);
    } else {
      for (HomePieceOfFurniture piece : pieces) {
        piece.setProperty(ModelLOD.LOW_POLY_PROPERTY, reduced ? "true" : "false");
      }
    }
  }

  /**
   * Sets whether the furniture of the home that has a reduced model displays it
   * in the 3D view without being asked to.
   */
  private void setModelLODsAutomatic(boolean automatic) {
    this.home.setProperty(ModelLOD.AUTOMATIC_PROPERTY, automatic ? null : "false");
    View view3D = this.controller.getHomeController3D().getView();
    if (view3D instanceof HomeComponent3D) {
      ((HomeComponent3D)view3D).updateFurnitureModels();
    }
  }

  /**
   * Asks for a reduction level then regenerates the reduced model of the
   * selected furniture at that level and opts those pieces into reduced detail.
   */
  private void reduceSelectedFurnitureModelDetail() {
    List<HomePieceOfFurniture> pieces = getSelectedLeafPieces();
    final Set<Content> models = new HashSet<Content>();
    for (HomePieceOfFurniture piece : pieces) {
      if (piece.getModel() != null) {
        models.add(piece.getModel());
      }
    }
    if (models.isEmpty()) {
      return;
    }
    if (!ModelLODGenerator.isAvailable()) {
      JOptionPane.showMessageDialog(this,
          "Model LOD generation requires the native sweethome3d_model_lod library.",
          "Reduce model detail", JOptionPane.ERROR_MESSAGE);
      return;
    }
    // Logarithmic slider so the whole 0.1% - 75% range is easy to dial in: the
    // position maps to a kept-detail percentage of MIN_PERCENT * (MAX/MIN)^(pos/1000)
    final double minPercent = 0.1;
    final double maxPercent = 75;
    final JSlider detailSlider = new JSlider(0, 1000,
        (int)Math.round(1000 * Math.log(25 / minPercent) / Math.log(maxPercent / minPercent)));
    final NumberFormat percentFormat = NumberFormat.getNumberInstance();
    percentFormat.setMaximumFractionDigits(2);
    final JLabel valueLabel = new JLabel();
    valueLabel.setHorizontalAlignment(JLabel.CENTER);
    final double[] sliderRatio = {0};
    ChangeListener detailListener = new ChangeListener() {
        public void stateChanged(ChangeEvent ev) {
          double percent = minPercent * Math.pow(maxPercent / minPercent, detailSlider.getValue() / 1000.0);
          sliderRatio[0] = percent / 100;
          valueLabel.setText(percentFormat.format(percent) + " %");
        }
      };
    detailSlider.addChangeListener(detailListener);
    detailListener.stateChanged(null);
    JPanel detailPanel = new JPanel(new BorderLayout(0, 5));
    detailPanel.add(new JLabel(this.preferences.getLocalizedString(
        HomePane.class, "reduceModelDetailDialog.message")), BorderLayout.NORTH);
    detailPanel.add(detailSlider, BorderLayout.CENTER);
    detailPanel.add(valueLabel, BorderLayout.SOUTH);
    if (SwingTools.showConfirmDialog(this, detailPanel,
            this.preferences.getLocalizedString(HomePane.class, "reduceModelDetailDialog.title"),
            detailSlider) == JOptionPane.OK_OPTION) {
      float targetRatio = (float)sliderRatio[0];
      setFurnitureReducedDetail(pieces, true);
      generateModelLODs(models, Float.valueOf(targetRatio), false);
    }
  }

  /**
   * Returns a clone of the given <code>home</code> safely cloned in the EDT.
   */
  private Home cloneHomeInEventDispatchThread(final Home home) throws RecorderException {
    if (EventQueue.isDispatchThread()) {
      return home.clone();
    } else {
      try {
        final AtomicReference<Home> clonedHome = new AtomicReference<Home>();
        EventQueue.invokeAndWait(new Runnable() {
            public void run() {
              clonedHome.set(home.clone());
            }
          });
        return clonedHome.get();
      } catch (InterruptedException ex) {
        throw new InterruptedRecorderException(ex.getMessage());
      } catch (InvocationTargetException ex) {
        throw new RecorderException("Couldn't clone home", ex.getCause());
      }
    }
  }

  /**
   * Export to OBJ in a separate class to be able to run HomePane without Java 3D classes.
   */
  private static class OBJExporter {
    public static void exportHomeToFile(Home home, String objFile, String header,
                                        boolean exportAllToOBJ, Object3DFactory object3dFactory) throws RecorderException {
      OBJWriter writer = null;
      boolean exportInterrupted = false;
      try {
        writer = new OBJWriter(objFile, header, -1);

        List<Selectable> exportedItems = new ArrayList<Selectable>(exportAllToOBJ
            ? home.getSelectableViewableItems()
            : home.getSelectedItems());
        // Search furniture in groups
        List<Selectable> furnitureInGroups = new ArrayList<Selectable>();
        for (Iterator<Selectable> it = exportedItems.iterator(); it.hasNext();) {
          Selectable selectable = (Selectable)it.next();
          if (selectable instanceof HomeFurnitureGroup) {
            it.remove();
            for (HomePieceOfFurniture piece : ((HomeFurnitureGroup)selectable).getAllFurniture()) {
              if (!(piece instanceof HomeFurnitureGroup)) {
                furnitureInGroups.add(piece);
              }
            }
          }
        }
        exportedItems.addAll(furnitureInGroups);

        List<Selectable> emptySelection = Collections.emptyList();
        home.setSelectedItems(emptySelection);
        if (exportAllToOBJ) {
          // Create a not alive new ground to be able to explore its coordinates without setting capabilities
          Rectangle2D homeBounds = getExportedHomeBounds(home);
          if (homeBounds != null) {
            Ground3D groundNode = new Ground3D(home,
                (float)homeBounds.getX(), (float)homeBounds.getY(),
                (float)homeBounds.getWidth(), (float)homeBounds.getHeight(), true);
            writer.writeNode(groundNode, "ground");
          }
        } else if (home.isAllLevelsSelection()) {
          // Make viewable levels visible when all levels are selected
          for (Level level : home.getLevels()) {
            if (level.isViewable()) {
              level.setVisible(true);
            }
          }
        }

        // Write 3D objects
        int i = 0;
        for (Selectable item : exportedItems) {
          // Create a not alive new node to be able to explore its coordinates without setting capabilities
          Node node = (Node)object3dFactory.createObject3D(home, item, true);
          if (node != null) {
            if (item instanceof HomePieceOfFurniture) {
              writer.writeNode(node);
            } else if (!(item instanceof DimensionLine)) {
              writer.writeNode(node, item.getClass().getSimpleName().toLowerCase() + "_" + ++i);
            }
          }
        }
      } catch (InterruptedIOException ex) {
        exportInterrupted = true;
        throw new InterruptedRecorderException("Export to " + objFile + " interrupted");
      } catch (IOException ex) {
        throw new RecorderException("Couldn't export to OBJ in " + objFile, ex);
      } finally {
        if (writer != null) {
          try {
            writer.close();
            // Delete the file if exporting is interrupted
            if (exportInterrupted) {
              new File(objFile).delete();
            }
          } catch (IOException ex) {
            throw new RecorderException("Couldn't export to OBJ in " + objFile, ex);
          }
        }
      }
    }

    /**
     * Returns <code>home</code> bounds.
     */
    private static Rectangle2D getExportedHomeBounds(Home home) {
      // Compute bounds that include walls and furniture
      Rectangle2D homeBounds = updateObjectsBounds(null, home.getWalls());
      for (HomePieceOfFurniture piece : getVisibleFurniture(home.getFurniture())) {
        for (float [] point : piece.getPoints()) {
          if (homeBounds == null) {
            homeBounds = new Rectangle2D.Float(point [0], point [1], 0, 0);
          } else {
            homeBounds.add(point [0], point [1]);
          }
        }
      }
      return updateObjectsBounds(homeBounds, home.getRooms());
    }

    /**
     * Returns all the visible pieces in the given <code>furniture</code>.
     */
    private static List<HomePieceOfFurniture> getVisibleFurniture(List<HomePieceOfFurniture> furniture) {
      List<HomePieceOfFurniture> visibleFurniture = new ArrayList<HomePieceOfFurniture>(furniture.size());
      for (HomePieceOfFurniture piece : furniture) {
        if (piece.isVisible()
            && (piece.getLevel() == null
                || piece.getLevel().isViewable())) {
          if (piece instanceof HomeFurnitureGroup) {
            visibleFurniture.addAll(getVisibleFurniture(((HomeFurnitureGroup)piece).getFurniture()));
          } else {
            visibleFurniture.add(piece);
          }
        }
      }
      return visibleFurniture;
    }

    /**
     * Updates <code>objectBounds</code> to include the bounds of <code>items</code>.
     */
    private static Rectangle2D updateObjectsBounds(Rectangle2D objectBounds,
                                            Collection<? extends Selectable> items) {
      for (Selectable item : items) {
        if (!(item instanceof Elevatable)
            || ((Elevatable)item).getLevel() == null
            || ((Elevatable)item).getLevel().isViewableAndVisible()) {
          for (float [] point : item.getPoints()) {
            if (objectBounds == null) {
              objectBounds = new Rectangle2D.Float(point [0], point [1], 0, 0);
            } else {
              objectBounds.add(point [0], point [1]);
            }
          }
        }
      }
      return objectBounds;
    }
  }

  /**
   * Displays a dialog that let user choose whether he wants to delete
   * the selected furniture from catalog or not.
   * @return <code>true</code> if user confirmed to delete.
   */
  public boolean confirmDeleteCatalogSelection() {
    // Retrieve displayed text in buttons and message
    String message = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCatalogSelection.message");
    String title = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCatalogSelection.title");
    String delete = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCatalogSelection.delete");
    String cancel = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCatalogSelection.cancel");

    return SwingTools.showOptionDialog(this, message, title,
        JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
        new Object [] {delete, cancel}, cancel) == JOptionPane.OK_OPTION;
  }

  /**
   * Displays a dialog that lets the user choose a name for the current camera.
   * @return the chosen name or <code>null</code> if the user canceled.
   */
  public String showStoreCameraDialog(String cameraName) {
    // Retrieve displayed text in dialog
    String message = this.preferences.getLocalizedString(HomePane.class, "showStoreCameraDialog.message");
    String title = this.preferences.getLocalizedString(HomePane.class, "showStoreCameraDialog.title");

    List<Camera> storedCameras = this.home.getStoredCameras();
    JComponent cameraNameChooser;
    JTextComponent cameraNameTextComponent;
    if (storedCameras.isEmpty()) {
      cameraNameChooser = cameraNameTextComponent = new JTextField(cameraName, 20);
    } else {
      // If cameras are already stored in home propose an editable combo box to user
      // to let him choose more easily an existing one if he want to overwrite it
      String [] storedCameraNames = new String [storedCameras.size()];
      for (int i = 0; i < storedCameraNames.length; i++) {
        storedCameraNames [i] = storedCameras.get(i).getName();
      }
      JComboBox cameraNameComboBox = new JComboBox(storedCameraNames);
      cameraNameComboBox.setEditable(true);
      cameraNameComboBox.getEditor().setItem(cameraName);
      Component editorComponent = cameraNameComboBox.getEditor().getEditorComponent();
      if (editorComponent instanceof JTextComponent) {
        cameraNameTextComponent = (JTextComponent)editorComponent;
        cameraNameChooser = cameraNameComboBox;
      } else {
        cameraNameChooser = cameraNameTextComponent = new JTextField(cameraName, 20);
      }
    }
    if (!OperatingSystem.isMacOSXLeopardOrSuperior()) {
      SwingTools.addAutoSelectionOnFocusGain(cameraNameTextComponent);
    }
    JPanel cameraNamePanel = new JPanel(new BorderLayout(2, 2));
    cameraNamePanel.add(new JLabel(message), BorderLayout.NORTH);
    cameraNamePanel.add(cameraNameChooser, BorderLayout.SOUTH);
    if (SwingTools.showConfirmDialog(this, cameraNamePanel,
        title, cameraNameTextComponent) == JOptionPane.OK_OPTION) {
      cameraName = cameraNameTextComponent.getText().trim();
      if (cameraName.length() > 0) {
        return cameraName;
      }
    }

    return null;
  }

  /**
   * Displays a dialog showing the list of cameras stored in home
   * and returns the ones selected by the user to be deleted.
   */
  public List<Camera> showDeletedCamerasDialog() {
    // Build stored cameras list
    List<Camera> storedCameras = this.home.getStoredCameras();
    final List<Camera> selectedCameras = new ArrayList<Camera>();
    final JList camerasList = new JList(storedCameras.toArray());
    camerasList.setCellRenderer(new ListCellRenderer() {
        private JCheckBox cameraCheckBox = new JCheckBox();

        public Component getListCellRendererComponent(JList list, Object value, int index, boolean isSelected,
                                                      boolean cellHasFocus) {
          this.cameraCheckBox.setText(((Camera)value).getName());
          this.cameraCheckBox.setSelected(selectedCameras.contains(value));
          this.cameraCheckBox.setOpaque(true);
          if (isSelected && list.hasFocus()) {
            this.cameraCheckBox.setBackground(list.getSelectionBackground());
            this.cameraCheckBox.setForeground(list.getSelectionForeground());
          }
          else {
            this.cameraCheckBox.setBackground(list.getBackground());
            this.cameraCheckBox.setForeground(list.getForeground());
          }
          return this.cameraCheckBox;
        }
      });
    camerasList.getInputMap().put(KeyStroke.getKeyStroke("pressed SPACE"), "toggleSelection");
    final AbstractAction toggleSelectionAction = new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          Camera selectedCamera = (Camera)camerasList.getSelectedValue();
          if (selectedCamera != null) {
            int index = selectedCameras.indexOf(selectedCamera);
            if (index >= 0) {
              selectedCameras.remove(index);
            } else {
              selectedCameras.add(selectedCamera);
            }
            camerasList.repaint();
          }
        }
      };
    camerasList.getActionMap().put("toggleSelection", toggleSelectionAction);
    camerasList.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent ev) {
          toggleSelectionAction.actionPerformed(null);
        }
      });
    camerasList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    camerasList.setSelectedIndex(0);

    // Retrieve displayed text in dialog
    String message = this.preferences.getLocalizedString(HomePane.class, "showDeletedCamerasDialog.message");
    String title = this.preferences.getLocalizedString(HomePane.class, "showDeletedCamerasDialog.title");

    JPanel camerasPanel = new JPanel(new BorderLayout(0, (int)(5 * SwingTools.getResolutionScale())));
    camerasPanel.add(new JLabel(message), BorderLayout.NORTH);
    camerasPanel.add(SwingTools.createScrollPane(camerasList), BorderLayout.CENTER);

    if (SwingTools.showConfirmDialog(this, camerasPanel, title, camerasList) == JOptionPane.OK_OPTION
        && selectedCameras.size() > 0) {
      String confirmMessage = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCameras.message");
      String delete = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCameras.delete");
      String cancel = this.preferences.getLocalizedString(HomePane.class, "confirmDeleteCameras.cancel");
      if (SwingTools.showOptionDialog(this, confirmMessage, title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
            new Object [] {delete, cancel}, cancel) == JOptionPane.OK_OPTION) {
        return selectedCameras;
      }
    }
    return null;
  }

  /**
   * Adds a listener to clipboard to follow the changes of its content.
   */
  private void addClipboardListener() {
    if (!OperatingSystem.isMacOSX() || OperatingSystem.isJavaVersionGreaterOrEqual("1.8.0_60")) {
      try {
        final FlavorListener flavorListener = new FlavorListener() {
            public void flavorsChanged(FlavorEvent ev) {
              checkClipboardContainsHomeItemsOrFiles();
            }
          };
        flavorListener.flavorsChanged(null);
        // Bind listener after access control check and only
        // when needed to avoid permanent link to global clipboard
        addAncestorListener(new AncestorListener() {
            public void ancestorAdded(AncestorEvent event) {
              getToolkit().getSystemClipboard().addFlavorListener(flavorListener);
            }

            public void ancestorRemoved(AncestorEvent event) {
              getToolkit().getSystemClipboard().removeFlavorListener(flavorListener);
            }

            public void ancestorMoved(AncestorEvent event) {
            }
          });
      } catch (AccessControlException ex) {
        // If clipboard can't be accessed, update clipboardEmpty only when explicit copy actions are performed
      }
    }
  }

  /**
   * Returns <code>true</code> if clipboard doesn't contain data that
   * components are able to handle.
   */
  public boolean isClipboardEmpty() {
    if (OperatingSystem.isMacOSX() && !OperatingSystem.isJavaVersionGreaterOrEqual("1.8.0_60")) {
      try {
        checkClipboardContainsHomeItemsOrFiles();
      } catch (AccessControlException ex) {
        // If clipboard can't be accessed, update clipboardEmpty only when explicit copy actions are performed
      }
    }
    return this.clipboardEmpty;
  }

  private void checkClipboardContainsHomeItemsOrFiles() {
    Clipboard clipboard = getToolkit().getSystemClipboard();
    this.clipboardEmpty = !(clipboard.isDataFlavorAvailable(HomeTransferableList.HOME_FLAVOR)
        || clipboard.isDataFlavorAvailable(DataFlavor.javaFileListFlavor));
  }

  /**
   * Returns the list of selectable items that are currently in clipboard
   * or <code>null</code> if clipboard doesn't contain any selectable item.
   */
  @SuppressWarnings("unchecked")
  public List<Selectable> getClipboardItems() {
    try {
      Clipboard clipboard = getToolkit().getSystemClipboard();
      if (clipboard.isDataFlavorAvailable(HomeTransferableList.HOME_FLAVOR)) {
        return (List<Selectable>)clipboard.getData(HomeTransferableList.HOME_FLAVOR);
      }
    } catch (AccessControlException ex) {
    } catch (UnsupportedFlavorException ex) {
    } catch (IOException ex) {
    }
    return null;
  }

  /**
   * Execute <code>runnable</code> asynchronously in the thread
   * that manages toolkit events.
   */
  public void invokeLater(Runnable runnable) {
    EventQueue.invokeLater(runnable);
  }

  /**
   * A Swing action adapter to a plug-in action.
   */
  private class ActionAdapter implements Action {
    private PluginAction               pluginAction;
    private SwingPropertyChangeSupport propertyChangeSupport;

    private ActionAdapter(PluginAction pluginAction) {
      this.pluginAction = pluginAction;
      this.propertyChangeSupport = new SwingPropertyChangeSupport(this);
      this.pluginAction.addPropertyChangeListener(new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            String propertyName = ev.getPropertyName();
            Object oldValue = ev.getOldValue();
            Object newValue = ev.getNewValue();
            if (PluginAction.Property.ENABLED.name().equals(propertyName)) {
              propertyChangeSupport.firePropertyChange(
                  new PropertyChangeEvent(ev.getSource(), "enabled", oldValue, newValue));
            } else {
              // In case a property value changes, fire the new value decorated in subclasses
              // unless new value is null (most Swing listeners don't check new value is null !)
              if (newValue != null) {
                if (PluginAction.Property.NAME.name().equals(propertyName)) {
                  propertyChangeSupport.firePropertyChange(new PropertyChangeEvent(ev.getSource(),
                      Action.NAME, oldValue, newValue));
                } else if (PluginAction.Property.SHORT_DESCRIPTION.name().equals(propertyName)) {
                  propertyChangeSupport.firePropertyChange(new PropertyChangeEvent(ev.getSource(),
                      Action.SHORT_DESCRIPTION, oldValue, newValue));
                } else if (PluginAction.Property.MNEMONIC.name().equals(propertyName)) {
                  propertyChangeSupport.firePropertyChange(new PropertyChangeEvent(ev.getSource(),
                      Action.MNEMONIC_KEY,
                      oldValue != null
                          ? new Integer((Character)oldValue)
                          : null, newValue));
                } else if (PluginAction.Property.SMALL_ICON.name().equals(propertyName)) {
                  propertyChangeSupport.firePropertyChange(new PropertyChangeEvent(ev.getSource(),
                      Action.SMALL_ICON,
                      oldValue != null
                         ? IconManager.getInstance().getIcon((Content)oldValue, DEFAULT_SMALL_ICON_HEIGHT, HomePane.this)
                         : null, newValue));
                } else {
                  propertyChangeSupport.firePropertyChange(new PropertyChangeEvent(ev.getSource(),
                      propertyName, oldValue, newValue));
                }
              }
            }
          }
        });
    }

    public void actionPerformed(ActionEvent ev) {
      this.pluginAction.execute();
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
      this.propertyChangeSupport.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
      this.propertyChangeSupport.removePropertyChangeListener(listener);
    }

    public Object getValue(String key) {
      if (NAME.equals(key)) {
        return this.pluginAction.getPropertyValue(PluginAction.Property.NAME);
      } else if (SHORT_DESCRIPTION.equals(key)) {
        return this.pluginAction.getPropertyValue(PluginAction.Property.SHORT_DESCRIPTION);
      } else if (SMALL_ICON.equals(key)) {
        Content smallIcon = (Content)this.pluginAction.getPropertyValue(PluginAction.Property.SMALL_ICON);
        return smallIcon != null
            ? IconManager.getInstance().getIcon(smallIcon, DEFAULT_SMALL_ICON_HEIGHT, HomePane.this)
            : null;
      } else if (MNEMONIC_KEY.equals(key)) {
        Character mnemonic = (Character)this.pluginAction.getPropertyValue(PluginAction.Property.MNEMONIC);
        return mnemonic != null
            ? new Integer(mnemonic)
            : null;
      } else if (PluginAction.Property.TOOL_BAR.name().equals(key)) {
        return this.pluginAction.getPropertyValue(PluginAction.Property.TOOL_BAR);
      } else if (PluginAction.Property.MENU.name().equals(key)) {
        return this.pluginAction.getPropertyValue(PluginAction.Property.MENU);
      } else {
        return null;
      }
    }

    public void putValue(String key, Object value) {
      if (NAME.equals(key)) {
        this.pluginAction.putPropertyValue(PluginAction.Property.NAME, value);
      } else if (SHORT_DESCRIPTION.equals(key)) {
        this.pluginAction.putPropertyValue(PluginAction.Property.SHORT_DESCRIPTION, value);
      } else if (SMALL_ICON.equals(key)) {
        // Ignore icon change
      } else if (MNEMONIC_KEY.equals(key)) {
        this.pluginAction.putPropertyValue(PluginAction.Property.MNEMONIC,
            new Character((char)((Integer)value).intValue()));
      } else if (PluginAction.Property.TOOL_BAR.name().equals(key)) {
        this.pluginAction.putPropertyValue(PluginAction.Property.TOOL_BAR, value);
      } else if (PluginAction.Property.MENU.name().equals(key)) {
        this.pluginAction.putPropertyValue(PluginAction.Property.MENU, value);
      }
    }

    public boolean isEnabled() {
      return this.pluginAction.isEnabled();
    }

    public void setEnabled(boolean enabled) {
      this.pluginAction.setEnabled(enabled);
    }
  }

  /**
   * An object able to format a selectable item.
   */
  private abstract interface SelectableFormat<T extends Selectable> {
    public abstract String format(T item);
  }

  /**
   * A popup listener that stores the location of the mouse.
   */
  private static abstract class PopupMenuListenerWithMouseLocation implements PopupMenuListener {
    private Point mouseLocation;
    private Point lastMouseMoveLocation;

    public PopupMenuListenerWithMouseLocation(JComponent component) {
      component.addMouseMotionListener(new MouseMotionAdapter() {
          @Override
          public void mouseMoved(MouseEvent ev) {
            lastMouseMoveLocation = ev.getPoint();
          }
        });
      component.addMouseListener(new MouseAdapter() {
          @Override
          public void mouseExited(MouseEvent ev) {
            lastMouseMoveLocation = null;
          }

          @Override
          public void mouseEntered(MouseEvent ev) {
            lastMouseMoveLocation = ev.getPoint();
          }
       });
    }

    protected Point getMouseLocation() {
      return this.mouseLocation;
    }

    public void popupMenuWillBecomeVisible(PopupMenuEvent ev) {
      // Copy last mouse move location in case mouseExited is called while popup menu is displayed
      this.mouseLocation = this.lastMouseMoveLocation;
    }
  }
}

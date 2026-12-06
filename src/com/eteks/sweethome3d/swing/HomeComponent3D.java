/*
 * HomeComponent3D.java 24 ao?t 2006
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

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.ComponentOrientation;
import java.awt.Composite;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.KeyEventPostProcessor;
import java.awt.KeyboardFocusManager;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Area;
import java.awt.geom.GeneralPath;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.FilteredImageSource;
import java.awt.image.RGBImageFilter;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.media.j3d.Alpha;
import javax.media.j3d.AmbientLight;
import javax.media.j3d.Appearance;
import javax.media.j3d.Background;
import javax.media.j3d.BoundingBox;
import javax.media.j3d.BoundingSphere;
import javax.media.j3d.Bounds;
import javax.media.j3d.BranchGroup;
import javax.media.j3d.Canvas3D;
import javax.media.j3d.ColoringAttributes;
import javax.media.j3d.DirectionalLight;
import javax.media.j3d.Geometry;
import javax.media.j3d.GraphicsConfigTemplate3D;
import javax.media.j3d.Group;
import javax.media.j3d.IllegalRenderingStateException;
import javax.media.j3d.J3DGraphics2D;
import javax.media.j3d.Light;
import javax.media.j3d.Link;
import javax.media.j3d.Material;
import javax.media.j3d.Node;
import javax.media.j3d.PointArray;
import javax.media.j3d.RenderingAttributes;
import javax.media.j3d.Shape3D;
import javax.media.j3d.TexCoordGeneration;
import javax.media.j3d.Texture;
import javax.media.j3d.TextureAttributes;
import javax.media.j3d.Transform3D;
import javax.media.j3d.TransformGroup;
import javax.media.j3d.TransformInterpolator;
import javax.media.j3d.TransparencyAttributes;
import javax.media.j3d.View;
import javax.media.j3d.VirtualUniverse;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.MouseInputAdapter;
import javax.vecmath.Color3f;
import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Point3f;
import javax.vecmath.TexCoord2f;
import javax.vecmath.Vector3d;
import javax.vecmath.Vector3f;
import javax.vecmath.Vector4f;

import com.eteks.sweethome3d.j3d.Component3DManager;
import com.eteks.sweethome3d.j3d.Ground3D;
import com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D;
import com.eteks.sweethome3d.j3d.ModelManager;
import com.eteks.sweethome3d.j3d.Object3DBranch;
import com.eteks.sweethome3d.j3d.Object3DBranchFactory;
import com.eteks.sweethome3d.j3d.SunLight;
import com.eteks.sweethome3d.j3d.TextureManager;
import com.eteks.sweethome3d.j3d.Wall3D;
import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.CollectionEvent;
import com.eteks.sweethome3d.model.CollectionListener;
import com.eteks.sweethome3d.model.Compass;
import com.eteks.sweethome3d.model.DimensionLine;
import com.eteks.sweethome3d.model.Elevatable;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeEnvironment;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.HomeTexture;
import com.eteks.sweethome3d.model.Label;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.ModelLOD;
import com.eteks.sweethome3d.model.Polyline;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.SunPosition;
import com.eteks.sweethome3d.model.SelectionEvent;
import com.eteks.sweethome3d.model.SelectionListener;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.tools.GraphicsEnvironmentConfiguration;
import com.eteks.sweethome3d.tools.OperatingSystem;
import com.eteks.sweethome3d.viewcontroller.HomeController3D;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.Object3DFactory;
import com.eteks.sweethome3d.viewcontroller.View3D;
import com.sun.j3d.exp.swing.JCanvas3D;
import com.sun.j3d.utils.geometry.GeometryInfo;
import com.sun.j3d.utils.picking.PickCanvas;
import com.sun.j3d.utils.picking.PickResult;
import com.sun.j3d.utils.universe.SimpleUniverse;
import com.sun.j3d.utils.universe.Viewer;
import com.sun.j3d.utils.universe.ViewingPlatform;

/**
 * A component that displays home walls, rooms and furniture with Java 3D.
 * @author Emmanuel Puybaret
 */
public class HomeComponent3D extends JComponent implements View3D, Printable {
  public enum Projection {
    PERSPECTIVE, SIDE_VIEW
  }

  private enum ActionType {MOVE_CAMERA_FORWARD, MOVE_CAMERA_FAST_FORWARD, MOVE_CAMERA_BACKWARD, MOVE_CAMERA_FAST_BACKWARD,
      MOVE_CAMERA_LEFT, MOVE_CAMERA_FAST_LEFT, MOVE_CAMERA_RIGHT, MOVE_CAMERA_FAST_RIGHT,
      ROTATE_CAMERA_YAW_LEFT, ROTATE_CAMERA_YAW_FAST_LEFT, ROTATE_CAMERA_YAW_RIGHT, ROTATE_CAMERA_YAW_FAST_RIGHT,
      ROTATE_CAMERA_PITCH_UP, ROTATE_CAMERA_PITCH_FAST_UP, ROTATE_CAMERA_PITCH_DOWN, ROTATE_CAMERA_PITCH_FAST_DOWN,
      ELEVATE_CAMERA_UP, ELEVATE_CAMERA_FAST_UP, ELEVATE_CAMERA_DOWN, ELEVATE_CAMERA_FAST_DOWN,
      ESCAPE, TOGGLE_MAGNETISM_ON, TOGGLE_MAGNETISM_OFF,
      ACTIVATE_ALIGNMENT, DEACTIVATE_ALIGNMENT,
      ACTIVATE_DUPLICATION, DEACTIVATE_DUPLICATION}

  private static final boolean JAVA3D_1_5 = VirtualUniverse.getProperties().get("j3d.version") != null
      && ((String)VirtualUniverse.getProperties().get("j3d.version")).startsWith("1.5");

  private final Home                               home;
  private UserPreferences                          preferences;
  private final boolean                            displayShadowOnFloor;
  private final Object3DFactory                    object3dFactory;
  private Projection                               projection;
  private final Map<Selectable, Object3DBranch>    homeObjects = new HashMap<Selectable, Object3DBranch>();
  private Light []                                 sceneLights;
  private Collection<Selectable>                   homeObjectsToUpdate;
  private Collection<Selectable>                   lightScopeObjectsToUpdate;
  private Component                                component3D;
  private SimpleUniverse                           onscreenUniverse;
  // OpenGL renderer used instead of Java 3D to display the scene, and its scene
  private final boolean                            openGLRendererAllowed;
  private OpenGLView3D                             openGLView;
  private BranchGroup                              openGLSceneRoot;
  private Object3DBranch.ChangeObserver            openGLObjectObserver;
  private OpenGLCameraAnimator                     openGLCameraAnimator;
  // true while the camera follows the mouse or the keys at each frame: the view shows it where it is
  private boolean                                  directNavigation;
  // The pixels of an off screen image to identify, and what is drawn there
  private List<int []>                             identifiedPixels;
  private List<DrawnItem>                          identifiedItems;
  private SmoothNavigator                          smoothNavigator;
  private final boolean                            openGLImagesAllowed;
  private OpenGLOffscreen3D                        openGLOffscreen;
  private BranchGroup                              openGLOffscreenSceneRoot;
  private Runnable                                 openGLTextureListener;
  private AncestorListener                         component3DAncestorListener;
  private Camera                                   camera;
  // Listeners bound to home that updates 3D scene objects
  private PropertyChangeListener                   cameraChangeListener;
  private PropertyChangeListener                   homeCameraListener;
  private PropertyChangeListener                   backgroundChangeListener;
  private PropertyChangeListener                   groundChangeListener;
  private PropertyChangeListener                   backgroundLightColorListener;
  private PropertyChangeListener                   lightColorListener;
  private PropertyChangeListener                   sunListener;
  /** The property of a home whose 3D view is lit by the sun at the date and time of its camera. */
  public static final String SUN_FOLLOWS_TIME_PROPERTY = "sunFollowsTime";
  /**
   * The property of a home whose 3D view shows with false colors the light received by clear sky
   * from the sun and the sky: the illuminance in lux of the last color.
   */
  public static final String SUN_FALSE_COLORS_PROPERTY = "sunFalseColorsMaximum";

  /**
   * The property of a home set to <code>true</code> to draw its 3D view in red where the sun
   * reaches a surface and in black where it doesn't: the pictures added to count the hours of sun.
   */
  public static final String SUN_MASK_PROPERTY = "sunMask";

  /**
   * Returns the illuminance in lux shown by the last false color of the 3D view of <code>home</code>,
   * 0 if its 3D view is displayed with its own colors, or -1 if it shows where the sun reaches.
   */
  public static float getFalseColorsMaximum(Home home) {
    if (getSunDirection(home) != null) {
      if ("true".equals(home.getProperty(SUN_MASK_PROPERTY))) {
        return -1;
      }
      try {
        String maximum = home.getProperty(SUN_FALSE_COLORS_PROPERTY);
        if (maximum != null) {
          return Math.max(0, Float.parseFloat(maximum));
        }
      } catch (NumberFormatException ex) {
        // No false colors
      }
    }
    return 0;
  }

  /**
   * Returns the position of the sun in the sky of <code>home</code> at the date and time of its camera.
   */
  public static SunPosition getSunPosition(Home home) {
    Compass compass = home.getCompass();
    long time = Camera.convertTimeToTimeZone(home.getCamera().getTime(), compass.getTimeZone());
    return SunPosition.getInstance(time, Math.toDegrees(compass.getLatitude()), Math.toDegrees(compass.getLongitude()));
  }

  /**
   * Returns the direction of the sun seen from <code>home</code> at the date and time of its camera,
   * in the frame of the 3D view (y upward), or <code>null</code> if its 3D view isn't lit by the sun.
   */
  public static float [] getSunDirection(Home home) {
    if (!"true".equals(home.getProperty(SUN_FOLLOWS_TIME_PROPERTY))) {
      return null;
    }
    Compass compass = home.getCompass();
    long time = Camera.convertTimeToTimeZone(home.getCamera().getTime(), compass.getTimeZone());
    float elevation = compass.getSunElevation(time);
    float azimuth = (float)(compass.getSunAzimuth(time) + compass.getNorthDirection() - Math.PI / 2f);
    return new float [] {(float)(Math.cos(azimuth) * Math.cos(elevation)),
                         (float)Math.sin(elevation),
                         (float)(Math.sin(azimuth) * Math.cos(elevation))};
  }
  private PropertyChangeListener                   subpartSizeListener;
  private PropertyChangeListener                   elevationChangeListener;
  private PropertyChangeListener                   wallsAlphaListener;
  private PropertyChangeListener                   drawingModeListener;
  private PropertyChangeListener                   systemLayersListener;
  private PropertyChangeListener                   modelLODListener;
  private SelectionListener                        selectionListener;
  private CollectionListener<Level>                levelListener;
  private PropertyChangeListener                   levelChangeListener;
  private CollectionListener<Wall>                 wallListener;
  private PropertyChangeListener                   wallChangeListener;
  private CollectionListener<HomePieceOfFurniture> furnitureListener;
  private PropertyChangeListener                   furnitureChangeListener;
  private CollectionListener<Room>                 roomListener;
  private PropertyChangeListener                   roomChangeListener;
  private CollectionListener<Polyline>             polylineListener;
  private PropertyChangeListener                   polylineChangeListener;
  private CollectionListener<DimensionLine>        dimensionLineListener;
  private PropertyChangeListener                   dimensionLineChangeListener;
  private CollectionListener<Label>                labelListener;
  private PropertyChangeListener                   labelChangeListener;
  // Offscreen printed image cache
  // Creating an offscreen buffer is a quite lengthy operation so we keep the last printed image in this field
  // This image should be set to null each time the 3D view changes
  private BufferedImage                            printedImageCache;
  private BoundingBox                              approximateHomeBoundsCache;
  private Float                                    homeHeightCache;
  private SimpleUniverse                           offscreenUniverse;

  private JComponent                               navigationPanel;
  private ComponentListener                        navigationPanelListener;
  private BufferedImage                            navigationPanelImage;
  private Area                                     lightScopeOutsideWallsAreaCache;

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture,
   * with no controller.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home) {
    this(home, null);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home, HomeController3D controller) {
    this(home, null, controller);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture,
   * with shadows on the floor.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home,
                         UserPreferences  preferences,
                         boolean displayShadowOnFloor) {
    this(home, preferences, null, Projection.PERSPECTIVE, displayShadowOnFloor, null);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home,
                         UserPreferences  preferences,
                         HomeController3D controller) {
    this(home, preferences, null, Projection.PERSPECTIVE, false, controller);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture.
   * @param home the home to display in this component
   * @param preferences user preferences
   * @param object3dFactory a factory able to create 3D objects from <code>home</code> items.
   *            The {@link Object3DFactory#createObject3D(Home, Selectable, boolean) createObject3D} of
   *            this factory is expected to return an instance of {@link Object3DBranch} in current implementation.
   * @param controller the controller that manages modifications in <code>home</code>.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home,
                         UserPreferences  preferences,
                         Object3DFactory  object3dFactory,
                         HomeController3D controller) {
    this(home, preferences, object3dFactory, Projection.PERSPECTIVE, false, controller);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home,
                         UserPreferences  preferences,
                         Object3DFactory  object3dFactory,
                         boolean          displayShadowOnFloor,
                         HomeController3D controller) {
    this(home, preferences, object3dFactory, Projection.PERSPECTIVE, displayShadowOnFloor, controller);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  public HomeComponent3D(Home home,
                         UserPreferences  preferences,
                         Object3DFactory  object3dFactory,
                         Projection       projection,
                         HomeController3D controller) {
    this(home, preferences, object3dFactory, projection, false, controller);
  }

  /**
   * Creates a 3D component that displays <code>home</code> walls, rooms and furniture.
   * @throws IllegalStateException  if the 3D component couldn't be created.
   */
  private HomeComponent3D(Home home,
                         UserPreferences  preferences,
                         Object3DFactory  object3dFactory,
                         Projection       projection,
                         boolean          displayShadowOnFloor,
                         HomeController3D controller) {
    this.home = home;
    this.preferences = preferences;
    this.displayShadowOnFloor = displayShadowOnFloor;
    this.object3dFactory = object3dFactory != null
        ? object3dFactory
        : new Object3DBranchFactory(preferences, this);
    this.projection = projection;
    // The OpenGL renderer replaces Java 3D only in the interactive view of a home
    // (or in any view when the renderer is forced with its system property, for benchmarks)
    this.openGLRendererAllowed = (controller != null
            || "opengl".equalsIgnoreCase(System.getProperty(RENDERER_PROPERTY)))
        && object3dFactory == null
        && projection == Projection.PERSPECTIVE
        && !displayShadowOnFloor;
    // It may also create the images of the views which aren't displayed
    this.openGLImagesAllowed = object3dFactory == null
        && projection == Projection.PERSPECTIVE;

    if (controller != null) {
      createActions(controller);
      installKeyboardActions();
      // Let this component manage focus
      setFocusable(true);
      SwingTools.installFocusBorder(this);
    }

    GraphicsEnvironment graphicsEnvironment = GraphicsEnvironment.getLocalGraphicsEnvironment();
    if (graphicsEnvironment.getScreenDevices().length == 1) {
      // If only one screen device is available, create canvas 3D immediately,
      // otherwise create it once the screen device of the parent is known
      createComponent3D(graphicsEnvironment.getDefaultScreenDevice().getDefaultConfiguration(), preferences, controller);
    }

    // Add an ancestor listener to create canvas 3D and its universe once this component is made visible
    // and clean up universe once its parent frame is disposed
    addAncestorListener(preferences, controller, displayShadowOnFloor);
  }

  /**
   * Adds an ancestor listener to this component to manage the creation of the canvas and its universe
   * and clean up the universe.
   */
  private void addAncestorListener(final UserPreferences preferences,
                                   final HomeController3D controller,
                                   final boolean displayShadowOnFloor) {
    final AncestorListener ancestorListener = new AncestorListener() {
        public void ancestorAdded(AncestorEvent ev) {
          if (offscreenUniverse != null) {
            throw new IllegalStateException("Can't listen to home changes offscreen and onscreen at the same time");
          }

          // Create component 3D once the graphics configuration of its parent is known and only if it's visible
          Insets insets = getInsets();
          if (getHeight() > insets.top + insets.bottom
              && getWidth() > insets.left + insets.right) {
            if (component3D == null) {
              // Use always default local graphics configuration of this component with Java 3D 1.6
              // to avoid blocking the program when the 3D view is attached to a main window displayed on a second monitor
              GraphicsConfiguration graphicsConfiguration = JAVA3D_1_5
                  ? getGraphicsConfiguration()
                  : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
              createComponent3D(graphicsConfiguration, preferences, controller);
            }
            if (openGLView != null) {
              if (openGLSceneRoot == null) {
                createOpenGLScene();
                updateNavigationPanelImage();
              }
            } else if (onscreenUniverse == null) {
              onscreenUniverse = createUniverse(displayShadowOnFloor, true, false);
              // Bind universe to canvas3D
              onscreenUniverse.getViewer().getView().addCanvas3D(getCanvas3D());
              component3D.setFocusable(false);
              updateNavigationPanelImage();
            }
          }
        }

        public void ancestorRemoved(AncestorEvent ev) {
          if (onscreenUniverse != null) {
            onscreenUniverse.cleanup();
            removeHomeListeners();
            onscreenUniverse = null;
          }
          if (openGLSceneRoot != null) {
            removeHomeListeners();
            Object3DBranch.removeChangeObserver(openGLObjectObserver);
            for (HomeEnvironment.Property property : HomeEnvironment.Property.values()) {
              home.getEnvironment().removePropertyChangeListener(property, openGLEnvironmentListener);
            }
            com.eteks.sweethome3d.j3d.TextureManager.removeTextureLoadingListener(openGLTextureListener);
            homeObjects.clear();
            openGLSceneRoot = null;
          }
          if (openGLView != null) {
            openGLCameraAnimator.stop();
            openGLView.dispose();
            openGLView = null;
          }
          if (component3D != null) {
            removeAll();
            for (MouseListener l : component3D.getMouseListeners()) {
              component3D.removeMouseListener(l);
            }
            for (MouseMotionListener l : component3D.getMouseMotionListeners()) {
              component3D.removeMouseMotionListener(l);
            }
            for (MouseWheelListener l : component3D.getMouseWheelListeners()) {
              component3D.removeMouseWheelListener(l);
            }
            component3D = null;
            navigationPanel = null;
          }
        }

        public void ancestorMoved(AncestorEvent ev) {
        }
      };

    this.component3DAncestorListener = ancestorListener;
    addAncestorListener(ancestorListener);
    addComponentListener(new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent ev) {
          Insets insets = getInsets();
          if (getHeight() > insets.top + insets.bottom
              && getWidth() > insets.left + insets.right) {
            Component root = SwingUtilities.getRoot(HomeComponent3D.this);
            if (root != null && onscreenUniverse == null && openGLSceneRoot == null) {
              ancestorListener.ancestorAdded(null);
              // Force a resize event to make the component 3D appear
              root.dispatchEvent(new ComponentEvent(root, ComponentEvent.COMPONENT_RESIZED));
            }
          } else {
            // Remove 3D component and universe to spare resources
            ancestorListener.ancestorRemoved(null);
          }
        }
      });
  }

  // 3D rendering diagnostics: which GPU drives the 3D view and how fast it renders.
  private static volatile boolean            statisticsOverlayVisible =
      Boolean.getBoolean("com.eteks.sweethome3d.j3d.showStatistics");
  private static volatile RenderingStatistics renderingStatistics;
  // Total frames swapped since startup, for deterministic frame-rate benchmarking.
  private static volatile long               renderedFrameCount;

  /**
   * Snapshot of 3D rendering diagnostics: the active OpenGL device reported by the
   * driver and the most recently measured frame rate. Used by the on-canvas overlay
   * and the Help &gt; 3D rendering information dialog so a user can confirm which GPU
   * drives the 3D view (for example the discrete NVIDIA card versus an integrated
   * GPU on a switchable-graphics laptop) and how fast it renders.
   */
  public static class RenderingStatistics {
    private final String  openGLVendor;
    private final String  openGLRenderer;
    private final String  openGLVersion;
    private final boolean sceneAntialiasing;
    private volatile float framesPerSecond;

    RenderingStatistics(String openGLVendor, String openGLRenderer,
                        String openGLVersion, boolean sceneAntialiasing) {
      this.openGLVendor = openGLVendor;
      this.openGLRenderer = openGLRenderer;
      this.openGLVersion = openGLVersion;
      this.sceneAntialiasing = sceneAntialiasing;
    }

    public String getOpenGLVendor() {
      return this.openGLVendor;
    }

    public String getOpenGLRenderer() {
      return this.openGLRenderer;
    }

    public String getOpenGLVersion() {
      return this.openGLVersion;
    }

    public boolean isSceneAntialiasing() {
      return this.sceneAntialiasing;
    }

    public float getFramesPerSecond() {
      return this.framesPerSecond;
    }
  }

  /**
   * Returns the latest 3D rendering statistics, or <code>null</code> if the 3D view
   * hasn't rendered yet.
   */
  public static RenderingStatistics getRenderingStatistics() {
    return renderingStatistics;
  }

  /**
   * Returns the total number of frames the 3D view has swapped since startup.
   * Dividing a delta of this counter by elapsed time gives a deterministic frame
   * rate for benchmarking, independent of the rolling FPS sampling window.
   */
  public static long getRenderedFrameCount() {
    return renderedFrameCount;
  }

  /**
   * Returns whether the GPU and frame-rate overlay is drawn on the 3D view.
   */
  public static boolean isStatisticsOverlayVisible() {
    return statisticsOverlayVisible;
  }

  /**
   * Sets whether a small GPU and frame-rate overlay is drawn on the 3D view.
   */
  public static void setStatisticsOverlayVisible(boolean visible) {
    statisticsOverlayVisible = visible;
  }

  /**
   * Captures the active OpenGL device of <code>canvas3D</code> once, storing it in
   * {@link #renderingStatistics} and logging it (the packaged application has no
   * console, so it is also appended to a graphics log file).
   */
  private static void initRenderingStatistics(Canvas3D canvas3D) {
    if (renderingStatistics == null
        || renderingStatistics.getOpenGLRenderer().endsWith(OPENGL_RENDERER_SUFFIX)) {
      Map<?, ?> properties = canvas3D.queryProperties();
      RenderingStatistics statistics = new RenderingStatistics(
          String.valueOf(properties.get("native.vendor")),
          String.valueOf(properties.get("native.renderer")),
          String.valueOf(properties.get("native.version")),
          Boolean.TRUE.equals(properties.get("sceneAntialiasingAvailable")));
      renderingStatistics = statistics;
      logRenderingStatistics(statistics);
    }
  }

  private static void logRenderingStatistics(RenderingStatistics statistics) {
    String message = "3D view OpenGL device: vendor=" + statistics.getOpenGLVendor()
        + ", renderer=" + statistics.getOpenGLRenderer()
        + ", version=" + statistics.getOpenGLVersion()
        + ", sceneAntialiasingAvailable=" + statistics.isSceneAntialiasing()
        + ", renderingQuality=" + getRenderingQualityName();
    System.out.println(message);
    try {
      File applicationFolder = OperatingSystem.getDefaultApplicationFolder();
      applicationFolder.mkdirs();
      FileWriter writer = new FileWriter(new File(applicationFolder, "graphics.log"), true);
      try {
        writer.write(new Date() + "  " + message + System.getProperty("line.separator"));
      } finally {
        writer.close();
      }
    } catch (IOException ex) {
      // Logging to a file is best effort; the console message above is enough
    }
  }

  private static String getRenderingQualityName() {
    return "speed".equalsIgnoreCase(
        System.getProperty(GraphicsEnvironmentConfiguration.RENDERING_QUALITY_PROPERTY))
            ? "speed" : "quality";
  }

  /**
   * Draws a small GPU and frame-rate overlay in the corner of the 3D view.
   */
  private static void drawStatisticsOverlay(Canvas3D canvas3D) {
    RenderingStatistics statistics = renderingStatistics;
    if (statistics == null) {
      return;
    }
    String gpuLine = "GPU: " + statistics.getOpenGLRenderer();
    String fpsLine = "FPS: " + Math.round(statistics.getFramesPerSecond())
        + "    rendering: " + getRenderingQualityName();
    J3DGraphics2D g2D = canvas3D.getGraphics2D();
    g2D.setFont(new Font("Dialog", Font.BOLD, 12));
    FontMetrics metrics = g2D.getFontMetrics();
    int textWidth = Math.max(metrics.stringWidth(gpuLine), metrics.stringWidth(fpsLine));
    int boxWidth = textWidth + 16;
    int boxHeight = metrics.getHeight() * 2 + 12;
    g2D.setColor(new Color(0, 0, 0, 170));
    g2D.fillRect(8, 8, boxWidth, boxHeight);
    g2D.setColor(Color.WHITE);
    int textX = 16;
    int firstBaseline = 8 + 6 + metrics.getAscent();
    g2D.drawString(gpuLine, textX, firstBaseline);
    g2D.drawString(fpsLine, textX, firstBaseline + metrics.getHeight());
    g2D.flush(true);
  }

  /**
   * Creates the 3D component associated with the given <code>configuration</code> device.
   */
  private void createComponent3D(GraphicsConfiguration configuration,
                                 UserPreferences  preferences,
                                 HomeController3D controller) {
    if (this.openGLRendererAllowed && isOpenGLRendererSelected()) {
      try {
        this.openGLView = new OpenGLView3D(new OpenGLView3D.Client() {
            public Transform3D getCameraTransform() {
              return openGLCameraAnimator.getTransform();
            }

            public String [] getStatistics() {
              RenderingStatistics statistics = renderingStatistics;
              return statisticsOverlayVisible && statistics != null
                  ? new String [] {"GPU: " + statistics.getOpenGLRenderer(),
                        "FPS: " + Math.round(statistics.getFramesPerSecond())
                        + "    rendering: " + getRenderingQualityName()}
                  : null;
            }

            public double getFieldOfView() {
              float fieldOfView = home.getCamera().getFieldOfView();
              return fieldOfView != 0
                  ? fieldOfView
                  : Math.PI * 63 / 180;
            }

            public double [] getClipDistances(int width, int height) {
              return HomeComponent3D.this.getClipDistances(home.getCamera(), width, height, 24);
            }

            public void frameRendered(OpenGLView3D view) {
              renderedFrameCount++;
              RenderingStatistics statistics = renderingStatistics;
              if (statistics == null
                  || !statistics.getOpenGLRenderer().endsWith(OPENGL_RENDERER_SUFFIX)) {
                renderingStatistics = statistics = new RenderingStatistics(view.getVendor(),
                    view.getRendererName() + OPENGL_RENDERER_SUFFIX, view.getVersion(), view.isAntialiasing());
                logRenderingStatistics(statistics);
              }
              statistics.framesPerSecond = view.getFramesPerSecond();
            }
          });
        this.openGLCameraAnimator = new OpenGLCameraAnimator();
        this.openGLView.setQuality(isOpenGLAntialiasingSelected(),
            isOpenGLShadowsSelected(), isOpenGLAmbientOcclusionSelected());
        this.component3D = this.openGLView.getComponent();
      } catch (Throwable ex) {
        // JOGL classes or an OpenGL context aren't available: use Java 3D
        System.err.println("OpenGL renderer unavailable, Java 3D used instead: " + ex);
        this.openGLView = null;
      }
    }
    if (this.openGLView != null) {
      // Component 3D created
    } else if (Boolean.getBoolean("com.eteks.sweethome3d.j3d.useOffScreen3DView")) {
      GraphicsConfigTemplate3D template = new GraphicsConfigTemplate3D();
      template.setSceneAntialiasing(GraphicsConfigTemplate3D.PREFERRED);
      // Request depth size equal to 24 if supported
      int defaultDepthSize = template.getDepthSize();
      template.setDepthSize(24);
      if (!template.isGraphicsConfigSupported(
          GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration())) {
        template.setDepthSize(defaultDepthSize);
      }
      try {
        // Instantiate JCanvas3DWithNavigationPanel inner class by reflection
        // to be able to run under Java 3D 1.3
        this.component3D = (Component)Class.forName(getClass().getName() + "$JCanvas3DWithNavigationPanel").
            getConstructor(getClass(), GraphicsConfigTemplate3D.class).newInstance(this, template);
        this.component3D.setSize(1, 1);
      } catch (ClassNotFoundException ex) {
        throw new UnsupportedOperationException("Java 3D 1.5 required to display an offscreen 3D view");
      } catch (Exception ex) {
        UnsupportedOperationException ex2 = new UnsupportedOperationException();
        ex2.initCause(ex);
        throw ex2;
      }
    } else {
      this.component3D = Component3DManager.getInstance().getOnscreenCanvas3D(configuration,
          new Component3DManager.RenderingObserver() {
              private Shape3D dummyShape;
              private long    framesWindowStartTime;
              private int     framesSinceWindowStart;

              public void canvas3DSwapped(Canvas3D canvas3D) {
                // Identify the GPU once and keep a rolling frame-rate measurement
                initRenderingStatistics(canvas3D);
                renderedFrameCount++;
                RenderingStatistics statistics = renderingStatistics;
                if (statistics != null) {
                  long now = System.nanoTime();
                  if (this.framesWindowStartTime == 0) {
                    this.framesWindowStartTime = now;
                  }
                  this.framesSinceWindowStart++;
                  long elapsed = now - this.framesWindowStartTime;
                  if (elapsed >= 500000000L) {
                    statistics.framesPerSecond = (float)(this.framesSinceWindowStart * 1E9 / elapsed);
                    this.framesSinceWindowStart = 0;
                    this.framesWindowStartTime = now;
                  }
                }
              }

              public void canvas3DPreRendered(Canvas3D canvas3D) {
              }

              public void canvas3DPostRendered(Canvas3D canvas3D) {
                if (statisticsOverlayVisible) {
                  drawStatisticsOverlay(canvas3D);
                }
                // Copy reference to navigation panel image to avoid concurrency problems
                // if it's modified in the EDT while this method draws it
                BufferedImage navigationPanelImage = HomeComponent3D.this.navigationPanelImage;
                // Render navigation panel upon canvas 3D if it exists
                if (navigationPanelImage != null) {
                  if (JAVA3D_1_5) {
                    // Render trivial transparent shape to reset the possible transformation set on the last rendered texture
                    // See https://jogamp.org/bugzilla/show_bug.cgi?id=1006#c1
                    if (this.dummyShape == null) {
                      PointArray dummyGeometry = new PointArray(1, PointArray.COORDINATES);
                      dummyGeometry.setCoordinates(0, new float [] {0, 0, 0});
                      Appearance appearance = new Appearance();
                      appearance.setTransparencyAttributes(new TransparencyAttributes(TransparencyAttributes.FASTEST, 1));
                      this.dummyShape = new Shape3D(dummyGeometry, appearance);
                    }
                    canvas3D.getGraphicsContext3D().draw(this.dummyShape);
                  }
                  J3DGraphics2D g2D = canvas3D.getGraphics2D();
                  g2D.drawImage(navigationPanelImage, null, 0, 0);
                  g2D.flush(true);
                }
              }
            });
    }
    this.component3D.setBackground(new Color(230, 230, 230));

    JPanel canvasPanel = new JPanel(new LayoutManager() {
        public void addLayoutComponent(String name, Component comp) {
        }

        public void removeLayoutComponent(Component comp) {
        }

        public Dimension preferredLayoutSize(Container parent) {
          return component3D.getPreferredSize();
        }

        public Dimension minimumLayoutSize(Container parent) {
          return component3D.getMinimumSize();
        }

        public void layoutContainer(Container parent) {
          component3D.setBounds(0, 0, Math.max(1, parent.getWidth()), Math.max(1, parent.getHeight()));
          if (navigationPanel != null
              && navigationPanel.isVisible()) {
            // Ensure that navigationPanel is always in top corner
            Dimension preferredSize = navigationPanel.getPreferredSize();
            navigationPanel.setBounds(0, 0, preferredSize.width, preferredSize.height);
          }
        }
      });

    canvasPanel.add(this.component3D);
    setLayout(new GridLayout());
    add(canvasPanel);
    UserPreferencesChangeListener preferencesChangeListener = new UserPreferencesChangeListener(this);
    if (controller != null) {
      addMouseListeners(controller, this.component3D);
      // Add mouse listeners again to ensure 3D component will receive events
      for (MouseListener l : getMouseListeners()) {
        super.removeMouseListener(l);
        addMouseListener(l);
      }
      for (MouseMotionListener l : getMouseMotionListeners()) {
        super.removeMouseMotionListener(l);
        addMouseMotionListener(l);
      }
      if (preferences != null) {
        if (this.projection == Projection.PERSPECTIVE
            && (!OperatingSystem.isMacOSX()
                || OperatingSystem.isMacOSXLeopardOrSuperior())) {
          // No support for navigation panel under Mac OS X Tiger
          // (too unstable, may crash system at 3D view resizing)
          this.navigationPanel = createNavigationPanel(this.home, preferences, controller);
          setNavigationPanelVisible(preferences.isNavigationPanelVisible() && isVisible());
          preferences.addPropertyChangeListener(UserPreferences.Property.NAVIGATION_PANEL_VISIBLE,
              preferencesChangeListener);
        }
        preferences.addPropertyChangeListener(UserPreferences.Property.EDITING_IN_3D_VIEW_ENABLED,
            preferencesChangeListener);
      }
      createActions(controller);
      installKeyboardActions();
      // Let this component manage focus
      setFocusable(true);
      SwingTools.installFocusBorder(this);
    }

    if (preferences != null) {
      preferences.addPropertyChangeListener(UserPreferences.Property.UNIT,
          preferencesChangeListener);
      preferences.addPropertyChangeListener(UserPreferences.Property.DEFAULT_FONT_NAME,
          preferencesChangeListener);
    }
  }

  /**
   * A <code>JCanvas</code> canvas that displays the navigation panel of a home component 3D upon it.
   */
  private static class JCanvas3DWithNavigationPanel extends JCanvas3D {
    private final HomeComponent3D homeComponent3D;

    public JCanvas3DWithNavigationPanel(HomeComponent3D homeComponent3D,
                                        GraphicsConfigTemplate3D template) {
      super(template);
      this.homeComponent3D = homeComponent3D;
    }

    public void paintComponent(Graphics g) {
      super.paintComponent(g);
      g.drawImage(this.homeComponent3D.navigationPanelImage, 0, 0, this);
    }
  }

  /**
   * Returns the <code>Canvas3D</code> instance displayed by this component.
   */
  private Canvas3D getCanvas3D() {
    if (this.component3D instanceof Canvas3D) {
      return (Canvas3D)this.component3D;
    } else {
      try {
        // Call JCanvas3D#getOffscreenCanvas3D by reflection to be able to run under Java 3D 1.3
        return (Canvas3D)Class.forName("com.sun.j3d.exp.swing.JCanvas3D").getMethod("getOffscreenCanvas3D").invoke(this.component3D);
      } catch (Exception ex) {
        UnsupportedOperationException ex2 = new UnsupportedOperationException();
        ex2.initCause(ex);
        throw ex2;
      }
    }
  }

  @Override
  public void setVisible(boolean visible) {
    super.setVisible(visible);
    if (this.component3D != null) {
      this.component3D.setVisible(visible);
    }
  }

  /**
   * Returns the component displayed as navigation panel by this 3D view.
   */
  private JComponent createNavigationPanel(Home home,
                                           UserPreferences preferences,
                                           HomeController3D controller) {
    JPanel navigationPanel = new JPanel(new GridBagLayout()) {
        @Override
        public void applyComponentOrientation(ComponentOrientation o) {
          // Ignore orientation
        }
      };
    String navigationPanelIconPath = preferences.getLocalizedString(HomeComponent3D.class, "navigationPanel.icon");
    final ImageIcon nagivationPanelIcon = navigationPanelIconPath.length() > 0
        ? new ImageIcon(HomeComponent3D.class.getResource(navigationPanelIconPath))
        : null;
    navigationPanel.setBorder(new Border() {
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
          if (nagivationPanelIcon != null) {
            nagivationPanelIcon.paintIcon(c, g, x, y);
          } else {
            // Draw a surrounding oval if no navigation panel icon is defined
            Graphics2D g2D = (Graphics2D)g;
            g2D.setColor(Color.BLACK);
            g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2D.drawOval(x + 3, y + 3, width - 6, height - 6);
          }
        }

        public Insets getBorderInsets(Component c) {
          return new Insets(2, 2, 2, 2);
        }

        public boolean isBorderOpaque() {
          return false;
        }
      });
    navigationPanel.setOpaque(false);
    navigationPanel.add(new NavigationButton(0, -(float)Math.PI / 36, 0, "TURN_LEFT", preferences, controller),
        new GridBagConstraints(0, 1, 1, 2, 0, 0,
            GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(0, 3, 0, 0), 0, 0));
    navigationPanel.add(new NavigationButton(12.5f, 0, 0, "GO_FORWARD", preferences, controller),
        new GridBagConstraints(1, 0, 1, 1, 0, 0,
            GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(3, 0, 0, 0), 0, 0));
    navigationPanel.add(new NavigationButton(0, (float)Math.PI / 36, 0, "TURN_RIGHT", preferences, controller),
        new GridBagConstraints(2, 1, 1, 2, 0, 0,
            GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(0, 0, 0, 2), 0, 0));
    navigationPanel.add(new NavigationButton(-12.5f, 0, 0, "GO_BACKWARD", preferences, controller),
        new GridBagConstraints(1, 3, 1, 1, 0, 0,
            GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(0, 0, 2, 0), 0, 0));
    navigationPanel.add(new NavigationButton(0, 0, -(float)Math.PI / 100, "TURN_UP", preferences, controller),
        new GridBagConstraints(1, 1, 1, 1, 0, 0,
            GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(1, 1, 1, 1), 0, 0));
    navigationPanel.add(new NavigationButton(0, 0, (float)Math.PI / 100, "TURN_DOWN", preferences, controller),
        new GridBagConstraints(1, 2, 1, 1, 0, 0,
            GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(0, 0, 1, 0), 0, 0));
    return navigationPanel;
  }

  /**
   * An icon button that changes camera location and angles when pressed.
   */
  private static class NavigationButton extends JButton {
    private boolean shiftDown;

    public NavigationButton(final float moveDelta,
                            final float yawDelta,
                            final float pitchDelta,
                            String actionName,
                            UserPreferences preferences,
                            final HomeController3D controller) {
      super(new ResourceAction(preferences, HomeComponent3D.class, actionName, true) {
          @Override
          public void actionPerformed(ActionEvent ev) {
            // Manage auto repeat button with mouse listener
          }
        });
      // Create a darker press icon
      setPressedIcon(new ImageIcon(createImage(new FilteredImageSource(
          ((ImageIcon)getIcon()).getImage().getSource(),
          new RGBImageFilter() {
            {
              canFilterIndexColorModel = true;
            }

            public int filterRGB (int x, int y, int rgb) {
              // Return darker color
              int alpha = rgb & 0xFF000000;
              int darkerRed = ((rgb & 0xFF0000) >> 1) & 0xFF0000;
              int darkerGreen  = ((rgb & 0x00FF00) >> 1) & 0x00FF00;
              int darkerBlue  = (rgb & 0x0000FF) >> 1;
              return alpha | darkerRed | darkerGreen | darkerBlue;
            }
          }))));

      // Track shift key press
      addMouseMotionListener(new MouseMotionAdapter() {
          @Override
          public void mouseDragged(MouseEvent ev) {
            shiftDown = ev.isShiftDown();
          }
        });
      addMouseListener(new MouseAdapter() {
          @Override
          public void mousePressed(MouseEvent ev) {
            shiftDown = ev.isShiftDown();
            SwingUtilities.getAncestorOfClass(HomeComponent3D.class,
                NavigationButton.this).requestFocusInWindow();
          }
        });

      // Create a timer that will update camera angles and location
      final Timer timer = new Timer(50, new ActionListener() {
          public void actionPerformed(ActionEvent ev) {
            controller.moveCamera(shiftDown ? moveDelta : moveDelta / 5);
            controller.rotateCameraYaw(shiftDown ? yawDelta : yawDelta / 5);
            controller.rotateCameraPitch(pitchDelta);
          }
        });
      timer.setInitialDelay(0);

      // Update camera when button is armed
      addChangeListener(new ChangeListener() {
          public void stateChanged(ChangeEvent ev) {
            if (getModel().isArmed()
                && !timer.isRunning()) {
              timer.restart();
            } else if (!getModel().isArmed()
                       && timer.isRunning()) {
              timer.stop();
            }
          }
        });
      setFocusable(false);
      setBorder(null);
      setContentAreaFilled(false);
      // Force preferred size to ensure button isn't larger
      setPreferredSize(new Dimension(getIcon().getIconWidth(), getIcon().getIconHeight()));
      addPropertyChangeListener(JButton.ICON_CHANGED_PROPERTY, new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            // Reset border when icon is reset after a resource action change
            setBorder(null);
          }
        });
    }
  }

  /**
   * Sets the component that will be drawn upon the heavyweight 3D component shown by this component.
   * Mouse events will targeted to the navigation panel when needed.
   * Supports transparent components.
   */
  private void setNavigationPanelVisible(boolean visible) {
    if (this.navigationPanel != null) {
      this.navigationPanel.setVisible(visible);
      if (visible) {
        // Add a component listener that updates navigation panel image
        this.navigationPanelListener = new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent ev) {
              updateNavigationPanelImage();
            }

            @Override
            public void componentMoved(ComponentEvent e) {
              updateNavigationPanelImage();
            }
          };
        this.navigationPanel.addComponentListener(this.navigationPanelListener);
        // Add the navigation panel to this component to be able to paint it
        // but show it behind canvas 3D
        this.component3D.getParent().add(this.navigationPanel);
      } else {
        this.navigationPanel.removeComponentListener(this.navigationPanelListener);
        if (this.navigationPanel.getParent() != null) {
          this.navigationPanel.getParent().remove(this.navigationPanel);
        }
      }
      revalidate();
      updateNavigationPanelImage();
      this.component3D.repaint();
    }
  }

  /**
   * Updates the image of the components that may overlap canvas 3D
   * (with a Z order smaller than the one of the canvas 3D).
   */
  private void updateNavigationPanelImage() {
    if (this.navigationPanel != null
        && this.navigationPanel.isVisible()) {
      Rectangle componentBounds = this.navigationPanel.getBounds();
      Rectangle imageSize = new Rectangle(this.component3D.getX(), this.component3D.getY());
      imageSize.add(componentBounds.x + componentBounds.width,
          componentBounds.y + componentBounds.height);
      if (!imageSize.isEmpty()) {
        BufferedImage updatedImage = this.navigationPanelImage;
        // Consider that no navigation panel image is available
        // while it's updated
        this.navigationPanelImage = null;
        Graphics2D g2D;
        if (updatedImage == null
            || updatedImage.getWidth() != imageSize.width
            || updatedImage.getHeight() != imageSize.height) {
          updatedImage = new BufferedImage(
              imageSize.width, imageSize.height, BufferedImage.TYPE_INT_ARGB);
          g2D = (Graphics2D)updatedImage.getGraphics();
        } else {
          // Clear image
          g2D = (Graphics2D)updatedImage.getGraphics();
          Composite oldComposite = g2D.getComposite();
          g2D.setComposite(AlphaComposite.getInstance(AlphaComposite.CLEAR, 0));
          g2D.fill(new Rectangle2D.Double(0, 0, imageSize.width, imageSize.height));
          g2D.setComposite(oldComposite);
        }
        this.navigationPanel.paintAll(g2D);
        g2D.dispose();
        // Navigation panel image ready to be displayed
        this.navigationPanelImage = updatedImage;
        if (this.openGLView != null) {
          this.openGLView.setOverlayImage(updatedImage);
        }
        return;
      }
    }
    this.navigationPanelImage = null;
    if (this.openGLView != null) {
      this.openGLView.setOverlayImage(null);
    }
  }

  private static final String OPENGL_RENDERER_SUFFIX = " (OpenGL renderer)";
  private static final String RENDERER_PROPERTY = "com.eteks.sweethome3d.j3d.renderer";
  private static final String RENDERER_PREFERENCE = "renderer3D";

  /**
   * Returns <code>true</code> if the 3D view of homes should be displayed by the
   * OpenGL renderer rather than by Java 3D. The system property
   * <code>com.eteks.sweethome3d.j3d.renderer</code> set to <code>opengl</code>
   * or <code>java3d</code> has the priority on the choice of the user.
   */
  public static boolean isOpenGLRendererSelected() {
    try {
      String renderer = System.getProperty(RENDERER_PROPERTY);
      if (renderer == null) {
        renderer = java.util.prefs.Preferences.userNodeForPackage(HomeComponent3D.class).get(RENDERER_PREFERENCE, null);
      }
      return "opengl".equalsIgnoreCase(renderer);
    } catch (RuntimeException ex) {
      return false;
    }
  }

  /**
   * Sets whether the 3D view of homes should be displayed by the OpenGL renderer.
   * Call {@link #updateRenderer() updateRenderer} to apply this choice to a displayed view.
   */
  public static void setOpenGLRendererSelected(boolean selected) {
    try {
      java.util.prefs.Preferences.userNodeForPackage(HomeComponent3D.class).put(
          RENDERER_PREFERENCE, selected ? "opengl" : "java3d");
    } catch (RuntimeException ex) {
      // The choice lasts until the program is quit
      System.setProperty(RENDERER_PROPERTY, selected ? "opengl" : "java3d");
    }
  }

  private static final String OPENGL_ANTIALIASING = "antialiasing";
  private static final String OPENGL_SHADOWS = "shadows";
  private static final String OPENGL_AMBIENT_OCCLUSION = "ambientOcclusion";

  /**
   * Returns the choice of the user for an option of the OpenGL renderer. The system property
   * <code>com.eteks.sweethome3d.opengl.<i>option</i></code> has the priority on this choice.
   */
  private static boolean isOpenGLOptionSelected(String option, boolean defaultValue) {
    try {
      String value = System.getProperty("com.eteks.sweethome3d.opengl." + option);
      if (value == null) {
        value = java.util.prefs.Preferences.userNodeForPackage(HomeComponent3D.class).get(
            RENDERER_PREFERENCE + "." + option, null);
      }
      return value != null
          ? Boolean.parseBoolean(value)
          : defaultValue;
    } catch (RuntimeException ex) {
      return defaultValue;
    }
  }

  private static void setOpenGLOptionSelected(String option, boolean selected) {
    try {
      java.util.prefs.Preferences.userNodeForPackage(HomeComponent3D.class).put(
          RENDERER_PREFERENCE + "." + option, String.valueOf(selected));
    } catch (RuntimeException ex) {
      // The choice lasts until the program is quit
      System.setProperty("com.eteks.sweethome3d.opengl." + option, String.valueOf(selected));
    }
  }

  /**
   * Returns <code>true</code> if the OpenGL renderer smooths the edges of the objects.
   */
  public static boolean isOpenGLAntialiasingSelected() {
    // Selected by default, whatever the rendering quality chosen for Java 3D,
    // which is set to speed under Windows to spare integrated graphics cards
    return isOpenGLOptionSelected(OPENGL_ANTIALIASING, true);
  }

  /**
   * Sets whether the OpenGL renderer smooths the edges of the objects.
   * Call {@link #updateRenderer() updateRenderer} to apply this choice to a displayed view.
   */
  public static void setOpenGLAntialiasingSelected(boolean selected) {
    setOpenGLOptionSelected(OPENGL_ANTIALIASING, selected);
  }

  /**
   * Returns <code>true</code> if the objects displayed by the OpenGL renderer cast shadows.
   */
  public static boolean isOpenGLShadowsSelected() {
    return isOpenGLOptionSelected(OPENGL_SHADOWS, false);
  }

  /**
   * Sets whether the objects displayed by the OpenGL renderer cast shadows.
   * Call {@link #updateRenderer() updateRenderer} to apply this choice to a displayed view.
   */
  public static void setOpenGLShadowsSelected(boolean selected) {
    setOpenGLOptionSelected(OPENGL_SHADOWS, selected);
  }

  /**
   * Returns <code>true</code> if the OpenGL renderer darkens corners
   * and the surfaces close to an other one.
   */
  public static boolean isOpenGLAmbientOcclusionSelected() {
    return isOpenGLOptionSelected(OPENGL_AMBIENT_OCCLUSION, false);
  }

  /**
   * Sets whether the OpenGL renderer darkens corners and the surfaces close to an other one.
   * Call {@link #updateRenderer() updateRenderer} to apply this choice to a displayed view.
   */
  public static void setOpenGLAmbientOcclusionSelected(boolean selected) {
    setOpenGLOptionSelected(OPENGL_AMBIENT_OCCLUSION, selected);
  }

  /**
   * Moves smoothly the point of view of the OpenGL renderer to the camera of the home,
   * like the interpolator of the Java 3D view.
   */
  private class OpenGLCameraAnimator implements ActionListener {
    private static final int DURATION = 150;

    private final javax.swing.Timer timer = new javax.swing.Timer(10, this);
    private float [] initialLocation;
    private float [] finalLocation;
    private float [] location;
    private long     startTime;

    private float [] getLocation(Camera camera) {
      return new float [] {camera.getX(), camera.getY(), camera.getZ(), camera.getYaw(), camera.getPitch()};
    }

    /**
     * Moves the point of view to the given camera.
     */
    public void moveCamera(Camera camera, boolean animated) {
      float [] cameraLocation = getLocation(camera);
      if (!animated || this.location == null || !isShowing()) {
        this.timer.stop();
        this.initialLocation =
        this.finalLocation =
        this.location = cameraLocation;
      } else if (!Arrays.equals(cameraLocation, this.finalLocation)) {
        float alpha = getAlpha();
        if (!this.timer.isRunning() || alpha >= 1) {
          this.initialLocation = this.location;
        } else if (alpha < 0.3f) {
          // Jump directly to the previous final location
          this.initialLocation = this.finalLocation;
        } else {
          this.initialLocation = this.location;
        }
        this.finalLocation = cameraLocation;
        this.startTime = System.currentTimeMillis();
        this.timer.start();
      }
    }

    private float getAlpha() {
      return Math.max(0, Math.min(1, (System.currentTimeMillis() - this.startTime) / (float)DURATION));
    }

    public void actionPerformed(ActionEvent ev) {
      float alpha = getAlpha();
      if (alpha >= 1) {
        this.timer.stop();
        this.location = this.finalLocation;
      } else {
        float [] location = new float [5];
        for (int i = 0; i < location.length; i++) {
          location [i] = this.initialLocation [i] + (this.finalLocation [i] - this.initialLocation [i]) * alpha;
        }
        this.location = location;
      }
      if (openGLView != null) {
        openGLView.repaint();
      } else {
        this.timer.stop();
      }
    }

    public void stop() {
      this.timer.stop();
    }

    /**
     * Returns the transformation of the point of view at this moment.
     */
    public Transform3D getTransform() {
      if (this.location == null) {
        this.location = getLocation(home.getCamera());
        this.finalLocation = this.location;
      }
      Transform3D transform = new Transform3D();
      updateViewPlatformTransform(transform, this.location [0], this.location [1],
          this.location [2], this.location [3], this.location [4]);
      return transform;
    }
  }

  /**
   * Returns <code>true</code> if this view is displayed by the OpenGL renderer.
   */
  public boolean isOpenGLRendererUsed() {
    return this.openGLView != null;
  }

  /**
   * Displays this view with the renderer chosen by the user if it changed.
   */
  public void updateRenderer() {
    if (this.openGLRendererAllowed
        && this.component3D != null
        && (this.openGLView != null) != isOpenGLRendererSelected()) {
      this.component3DAncestorListener.ancestorRemoved(null);
      this.component3DAncestorListener.ancestorAdded(null);
      revalidate();
      repaint();
    }
    if (this.openGLView != null) {
      this.openGLView.setQuality(isOpenGLAntialiasingSelected(),
          isOpenGLShadowsSelected(), isOpenGLAmbientOcclusionSelected());
      clearPrintedImageCache();
    }
  }

  /**
   * Returns an image of the frame displayed by the OpenGL renderer,
   * or <code>null</code> if this view isn't displayed by this renderer.
   */
  BufferedImage getOpenGLImage() {
    return this.openGLView != null
        ? this.openGLView.createImage()
        : null;
  }

  /**
   * Returns information about the last frame drawn by the OpenGL renderer.
   */
  String getOpenGLFrameInformation() {
    return this.openGLView != null
        ? "items=" + this.openGLView.getDrawnItemCount()
            + " culled=" + this.openGLView.getCulledItemCount()
            + " missing=" + this.openGLView.getMissingItemCount()
            + " vertices=" + this.openGLView.getDrawnVertexCount()
            + " frameMs=" + this.openGLView.getLastFrameDuration()
            + " pending=" + this.openGLView.isFramePending()
        : null;
  }

  /**
   * Creates the scene displayed by the OpenGL renderer. Its nodes are the ones
   * that Java 3D would display, but they aren't attached to a universe: they are
   * updated by the same listeners, and read by the renderer.
   */
  private void createOpenGLScene() {
    this.openGLSceneRoot = createSceneTree(false, true, false);
    this.openGLView.setScene(this.openGLSceneRoot, (Group)this.openGLSceneRoot.getChild(0));
    this.component3D.setFocusable(false);

    this.cameraChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (dollHouseView) {
            updateDollHouseView();
          }
          if (openGLView != null) {
            openGLCameraAnimator.moveCamera(home.getCamera(), !directNavigation);
            openGLView.repaint();
          }
          clearPrintedImageCache();
        }
      };
    this.home.getCamera().addPropertyChangeListener(this.cameraChangeListener);
    this.homeCameraListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          ((Camera)ev.getOldValue()).removePropertyChangeListener(cameraChangeListener);
          home.getCamera().addPropertyChangeListener(cameraChangeListener);
          cameraChangeListener.propertyChange(null);
        }
      };
    this.home.addPropertyChangeListener(Home.Property.CAMERA, this.homeCameraListener);

    // Models and textures are loaded in the background
    this.openGLObjectObserver = new Object3DBranch.ChangeObserver() {
        public void object3DChanged(Object3DBranch object3D) {
          if (openGLView != null) {
            openGLView.markObjectDirty(object3D);
            openGLView.repaint();
          }
        }
      };
    Object3DBranch.addChangeObserver(this.openGLObjectObserver);
    this.openGLTextureListener = new Runnable() {
        public void run() {
          if (openGLView != null) {
            openGLView.markAllObjectsDirty();
            openGLView.repaint();
          }
        }
      };
    com.eteks.sweethome3d.j3d.TextureManager.addTextureLoadingListener(this.openGLTextureListener);
    // Sky, ground and light colors
    for (HomeEnvironment.Property property : HomeEnvironment.Property.values()) {
      this.home.getEnvironment().addPropertyChangeListener(property, this.openGLEnvironmentListener);
    }
  }

  private final PropertyChangeListener openGLEnvironmentListener = new PropertyChangeListener() {
      public void propertyChange(PropertyChangeEvent ev) {
        if (openGLView != null) {
          openGLView.repaint();
        }
      }
    };

  /**
   * Returns a new 3D universe that displays <code>home</code> objects.
   */
  private SimpleUniverse createUniverse(boolean displayShadowOnFloor,
                                        boolean listenToHomeUpdates,
                                        boolean waitForLoading) {
    // Create a universe bound to no canvas 3D
    ViewingPlatform viewingPlatform = new ViewingPlatform();
    // Add an interpolator to view transform to get smooth transition
    TransformGroup viewPlatformTransform = viewingPlatform.getViewPlatformTransform();
    CameraInterpolator cameraInterpolator = new CameraInterpolator(viewPlatformTransform);
    cameraInterpolator.setSchedulingBounds(new BoundingSphere(new Point3d(), 1E7));
    viewPlatformTransform.addChild(cameraInterpolator);
    viewPlatformTransform.setCapability(TransformGroup.ALLOW_CHILDREN_READ);

    Viewer viewer = new Viewer(new Canvas3D [0]);
    SimpleUniverse universe = new SimpleUniverse(viewingPlatform, viewer);

    View view = viewer.getView();
    // Sorting transparent geometry by depth is done on the CPU every frame and is
    // costly on complex scenes. It's skipped only where the graphics configuration
    // (WSLg) or the user asked for it
    view.setTransparencySortingPolicy(
        "none".equalsIgnoreCase(System.getProperty(GraphicsEnvironmentConfiguration.TRANSPARENCY_SORTING_PROPERTY))
            ? View.TRANSPARENCY_SORT_NONE
            : View.TRANSPARENCY_SORT_GEOMETRY);

    // Parallel or perspective projection
    view.setProjectionPolicy(this.projection == Projection.PERSPECTIVE
        ? View.PERSPECTIVE_PROJECTION
        : View.PARALLEL_PROJECTION);

    // Update field of view from current camera
    updateView(view, this.home.getCamera());

    // Update point of view from current camera
    updateViewPlatformTransform(viewPlatformTransform, this.home.getCamera(), false);

    // Add camera listeners to update later point of view from camera
    if (listenToHomeUpdates) {
      addCameraListeners(view, viewPlatformTransform);
    }

    // Link scene matching home to universe. Compiling the branch optimizes its
    // static parts (flattens transforms, merges shapes, builds display lists) and
    // speeds up rendering of complex homes, but only a scene that won't be edited
    // can be compiled: compiling the live, interactive scene (listenToHomeUpdates)
    // broke runtime edits - toggling a piece's visibility no longer updated the 3D
    // view, and the detached "separate window" view rendered nothing. So compile
    // only the static off-screen scenes (photo, export) used for one-shot images.
    // Set com.eteks.sweethome3d.j3d.compileScene=false to disable even that.
    BranchGroup sceneTree = createSceneTree(
        displayShadowOnFloor, listenToHomeUpdates, waitForLoading);
    if (!listenToHomeUpdates
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.j3d.compileScene"))) {
      sceneTree.compile();
    }
    universe.addBranchGraph(sceneTree);

    return universe;
  }

  /**
   * Remove all listeners bound to home that updates 3D scene objects.
   */
  private void removeHomeListeners() {
    this.home.removePropertyChangeListener(Home.Property.CAMERA, this.homeCameraListener);
    this.home.removePropertyChangeListener(Home.Property.MODEL_LODS, this.modelLODListener);
    HomeEnvironment homeEnvironment = this.home.getEnvironment();
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.SKY_COLOR, this.backgroundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.SKY_TEXTURE, this.backgroundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.GROUND_COLOR, this.backgroundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.GROUND_TEXTURE, this.backgroundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.GROUND_COLOR, this.groundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.GROUND_TEXTURE, this.groundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.BACKGROUND_IMAGE_VISIBLE_ON_GROUND_3D, this.groundChangeListener);
    this.home.removePropertyChangeListener(Home.Property.BACKGROUND_IMAGE, this.groundChangeListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.LIGHT_COLOR, this.backgroundLightColorListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.LIGHT_COLOR, this.lightColorListener);
    if (this.sunListener != null) {
      this.home.removePropertyChangeListener(SUN_FOLLOWS_TIME_PROPERTY, this.sunListener);
      this.home.removePropertyChangeListener(SUN_FALSE_COLORS_PROPERTY, this.sunListener);
      this.home.removePropertyChangeListener(Home.Property.CAMERA, this.sunListener);
      this.home.getCompass().removePropertyChangeListener(this.sunListener);
      this.home.getTopCamera().removePropertyChangeListener(this.sunListener);
      this.home.getObserverCamera().removePropertyChangeListener(this.sunListener);
    }
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.WALLS_ALPHA, this.wallsAlphaListener);
    if (this.wallFraming != null) {
      this.wallFraming.dispose();
      this.wallFraming = null;
    }
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.DRAWING_MODE, this.drawingModeListener);
    this.home.removePropertyChangeListener(com.eteks.sweethome3d.viewcontroller.HomeSystems.HIDDEN_IN_3D_PROPERTY, this.systemLayersListener);
    homeEnvironment.removePropertyChangeListener(HomeEnvironment.Property.SUBPART_SIZE_UNDER_LIGHT, this.subpartSizeListener);
    this.home.getCamera().removePropertyChangeListener(this.cameraChangeListener);
    this.home.removePropertyChangeListener(Home.Property.CAMERA, this.elevationChangeListener);
    this.home.getCamera().removePropertyChangeListener(this.elevationChangeListener);
    this.home.removeSelectionListener(this.selectionListener);
    this.home.removeLevelsListener(this.levelListener);
    for (Level level : this.home.getLevels()) {
      level.removePropertyChangeListener(this.levelChangeListener);
    }
    this.home.removeWallsListener(this.wallListener);
    for (Wall wall : this.home.getWalls()) {
      wall.removePropertyChangeListener(this.wallChangeListener);
    }
    this.home.removeFurnitureListener(this.furnitureListener);
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      removePropertyChangeListener(piece, this.furnitureChangeListener);
    }
    this.home.removeRoomsListener(this.roomListener);
    for (Room room : this.home.getRooms()) {
      room.removePropertyChangeListener(this.roomChangeListener);
    }
    this.home.removePolylinesListener(this.polylineListener);
    for (Polyline polyline : this.home.getPolylines()) {
      polyline.removePropertyChangeListener(this.polylineChangeListener);
    }
    this.home.removeDimensionLinesListener(this.dimensionLineListener);
    for (DimensionLine dimensionLine : this.home.getDimensionLines()) {
      dimensionLine.removePropertyChangeListener(this.dimensionLineChangeListener);
    }
    this.home.removeLabelsListener(this.labelListener);
    for (Label label : this.home.getLabels()) {
      label.removePropertyChangeListener(this.labelChangeListener);
    }
  }

  /**
   * Preferences property listener bound to this component with a weak reference to avoid
   * strong link between preferences and this component.
   */
  private static class EditingIn3DViewChangeListener implements PropertyChangeListener {
    private final WeakReference<HomeComponent3D>  homeComponent3D;

    public EditingIn3DViewChangeListener(HomeComponent3D homeComponent3D) {
      this.homeComponent3D = new WeakReference<HomeComponent3D>(homeComponent3D);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from preferences
      HomeComponent3D homeComponent3D = this.homeComponent3D.get();
      if (homeComponent3D == null) {
        ((UserPreferences)ev.getSource()).removePropertyChangeListener(
            UserPreferences.Property.EDITING_IN_3D_VIEW_ENABLED, this);
      } else {

      }
    }
  }

  /**
   * Preferences property listener bound to this component with a weak reference to avoid
   * strong link between preferences and this component.
   */
  private static class UserPreferencesChangeListener implements PropertyChangeListener {
    private final WeakReference<HomeComponent3D>  homeComponent3D;

    public UserPreferencesChangeListener(HomeComponent3D homeComponent3D) {
      this.homeComponent3D = new WeakReference<HomeComponent3D>(homeComponent3D);
    }

    public void propertyChange(PropertyChangeEvent ev) {
      // If home pane was garbage collected, remove this listener from preferences
      HomeComponent3D homeComponent3D = this.homeComponent3D.get();
      UserPreferences.Property property = UserPreferences.Property.valueOf(ev.getPropertyName());
      if (homeComponent3D == null) {
        ((UserPreferences)ev.getSource()).removePropertyChangeListener(property, this);
      } else {
        switch (property) {
          case DEFAULT_FONT_NAME :
          case UNIT :
            homeComponent3D.updateObjects(homeComponent3D.home.getDimensionLines());
            break;
          case EDITING_IN_3D_VIEW_ENABLED :
            homeComponent3D.updateObjectsAndFurnitureGroups(homeComponent3D.home.getSelectedItems());
            break;
          case NAVIGATION_PANEL_VISIBLE :
            homeComponent3D.setNavigationPanelVisible((Boolean)ev.getNewValue() && homeComponent3D.isVisible());
            break;
          default:
            break;
        }
      }
    }
  }

  /**
   * Prints this component to make it fill <code>pageFormat</code> imageable size.
   */
  public int print(Graphics g, PageFormat pageFormat, int pageIndex) {
    if (pageIndex == 0) {
      // Compute printed image size to render 3D view in 150 dpi
      double printSize = Math.min(pageFormat.getImageableWidth(),
          pageFormat.getImageableHeight());
      int printedImageSize = (int)(printSize / 72 * 150);
      if (this.printedImageCache == null
          || this.printedImageCache.getWidth() != printedImageSize) {
        try {
          this.printedImageCache = getOffScreenImage(printedImageSize, printedImageSize);
        } catch (IllegalRenderingStateException ex) {
          // If off screen canvas failed, consider that 3D view page doesn't exist
          return NO_SUCH_PAGE;
        }
      }

      Graphics2D g2D = (Graphics2D)g.create();
      // Center the 3D view in component
      g2D.translate(pageFormat.getImageableX() + (pageFormat.getImageableWidth() - printSize) / 2,
          pageFormat.getImageableY() + (pageFormat.getImageableHeight() - printSize) / 2);
      double scale = printSize / printedImageSize;
      g2D.scale(scale, scale);
      g2D.drawImage(this.printedImageCache, 0, 0, this);
      g2D.dispose();

      return PAGE_EXISTS;
    } else {
      return NO_SUCH_PAGE;
    }
  }

  /**
   * Optimizes this component for the creation of a sequence of multiple off screen images.
   * Once off screen images are generated with {@link #getOffScreenImage(int, int) getOffScreenImage},
   * call {@link #endOffscreenImagesCreation() endOffscreenImagesCreation} method to free resources.
   */
  public void startOffscreenImagesCreation() {
    if (this.openGLSceneRoot != null) {
      // The images will be created by the OpenGL renderer of this view or with a universe
      // of their own, to keep the scene displayed by this renderer and its listeners
      return;
    }
    if (this.openGLImagesAllowed
        && isOpenGLRendererSelected()
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.opengl.images"))
        && this.openGLOffscreen == null
        && this.offscreenUniverse == null
        && this.onscreenUniverse == null) {
      try {
        this.openGLOffscreenSceneRoot = createSceneTree(false, true, true);
        this.openGLOffscreen = new OpenGLOffscreen3D(
            this.openGLOffscreenSceneRoot, (Group)this.openGLOffscreenSceneRoot.getChild(0));
        return;
      } catch (Throwable ex) {
        // Create images with Java 3D
        System.err.println("OpenGL renderer unavailable for images, Java 3D used instead: " + ex);
        removeHomeListeners();
        this.homeObjects.clear();
        this.openGLOffscreen = null;
        this.openGLOffscreenSceneRoot = null;
      }
    }
    if (this.offscreenUniverse == null) {
      if (this.onscreenUniverse != null) {
        throw new IllegalStateException("Can't listen to home changes offscreen and onscreen at the same time");
      }
      this.offscreenUniverse = createUniverse(this.displayShadowOnFloor, true, true);
      // Replace textures by clones because Java 3D doesn't accept all the time
      // to share textures between offscreen and onscreen environments
      Map<Texture, Texture> replacedTextures = new HashMap<Texture, Texture>();
      for (Enumeration it = this.offscreenUniverse.getLocale().getAllBranchGraphs(); it.hasMoreElements(); ) {
        cloneTexture((Node)it.nextElement(), replacedTextures);
      }
    }
  }

  /**
   * Returns an image of the home viewed by this component at the given size.
   */
  public BufferedImage getOffScreenImage(int width, int height) {
    if (this.openGLImagesAllowed
        && isOpenGLRendererSelected()
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.opengl.images"))) {
      BufferedImage image = getOpenGLOffScreenImage(width, height);
      if (image != null) {
        return image;
      }
    }
    List<Selectable> selectedItems = this.home.getSelectedItems();
    SimpleUniverse offScreenImageUniverse = null;
    try {
      View view;
      if (this.offscreenUniverse == null) {
        offScreenImageUniverse = createUniverse(this.displayShadowOnFloor, false, true);
        view = offScreenImageUniverse.getViewer().getView();
        // Replace textures by clones because Java 3D doesn't accept all the time
        // to share textures between offscreen and onscreen environments
        Map<Texture, Texture> replacedTextures = new HashMap<Texture, Texture>();
        for (Enumeration it = offScreenImageUniverse.getLocale().getAllBranchGraphs(); it.hasMoreElements(); ) {
          cloneTexture((Node)it.nextElement(), replacedTextures);
        }
      } else {
        view = this.offscreenUniverse.getViewer().getView();
      }

      updateView(view, this.home.getCamera(), width, height);
      // Empty temporarily selection to create the off screen image
      List<Selectable> emptySelection = Collections.emptyList();
      this.home.setSelectedItems(emptySelection);
      return Component3DManager.getInstance().getOffScreenImage(view, width, height);
    } finally {
      // Restore selection
      this.home.setSelectedItems(selectedItems);
      if (offScreenImageUniverse != null) {
        offScreenImageUniverse.cleanup();
      }
    }
  }

  // OpenGL context shared by the images of the views which aren't displayed,
  // kept for a while after its last use
  private static final Object       OPENGL_IMAGES_LOCK = new Object();
  private static final long         OPENGL_IMAGES_CONTEXT_LIFE = 120000;
  private static OpenGLOffscreen3D  openGLImagesOffscreen;
  private static long               openGLImagesUseTime;
  private static java.util.Timer    openGLImagesTimer;

  /**
   * Returns an image of the home created by the OpenGL renderer,
   * or <code>null</code> if this renderer can't create it.
   */
  private BufferedImage getOpenGLOffScreenImage(int width, int height) {
    return getOpenGLOffScreenImage(width, height,
        this.displayShadowOnFloor || isOpenGLShadowsSelected(),
        this.displayShadowOnFloor || isOpenGLAmbientOcclusionSelected());
  }

  /**
   * Returns an image of <code>home</code> seen from its camera created by the OpenGL renderer,
   * whichever renderer the 3D view uses, or <code>null</code> if this renderer can't create it.
   * The OpenGL context of the image is kept for a while, so the next images of homes which
   * share the same models are created faster.
   * @param shadows          <code>true</code> if objects cast shadows
   * @param ambientOcclusion <code>true</code> if corners are darkened
   */
  public static BufferedImage createOpenGLImage(Home home, UserPreferences preferences,
                                                int width, int height,
                                                boolean shadows, boolean ambientOcclusion) {
    return createOpenGLImage(home, preferences, width, height, shadows, ambientOcclusion, null, null);
  }

  /**
   * What is drawn at a pixel of an image of a home.
   */
  public static final class DrawnItem {
    private final int       x;
    private final int       y;
    private final Object    item;
    private final String    materialName;
    private final float []  point;
    private final float     distance;

    DrawnItem(int x, int y, Object item, String materialName, float [] point, float distance) {
      this.x = x;
      this.y = y;
      this.item = item;
      this.materialName = materialName;
      this.point = point;
      this.distance = distance;
    }

    /**
     * Returns the abscissa of the pixel.
     */
    public int getX() {
      return this.x;
    }

    /**
     * Returns the ordinate of the pixel, going down.
     */
    public int getY() {
      return this.y;
    }

    /**
     * Returns the wall, the room or the piece of furniture of the drawn home at the pixel,
     * an other object for what isn't an item of the home (its ground), or <code>null</code>
     * if nothing is drawn there but the sky.
     */
    public Object getItem() {
      return this.item;
    }

    /**
     * Returns the name of the material of the shape drawn at the pixel, or <code>null</code> if it has none.
     */
    public String getMaterialName() {
      return this.materialName;
    }

    /**
     * Returns the point drawn at the pixel as {x, y, elevation} in the centimeters of the home,
     * or <code>null</code> if nothing is drawn there.
     */
    public float [] getPoint() {
      return this.point;
    }

    /**
     * Returns the distance from the camera to that point in centimeters.
     */
    public float getDistance() {
      return this.distance;
    }
  }

  /**
   * Returns an image of <code>home</code> drawn by the OpenGL renderer as {@link
   * #createOpenGLImage(Home, UserPreferences, int, int, boolean, boolean) createOpenGLImage} does,
   * and adds to <code>drawnItems</code> what is drawn at each of the given <code>pixels</code>.
   * The item of each pixel is found by a ray cast in the triangles of the scene
   * once the image is drawn, at the cost of some milliseconds per pixel in a large home.
   * @param pixels     the {x, y} coordinates of the pixels to identify, or <code>null</code>
   * @param drawnItems the list filled with an object for each pixel, in the same order
   */
  public static BufferedImage createOpenGLImage(Home home, UserPreferences preferences,
                                                int width, int height,
                                                boolean shadows, boolean ambientOcclusion,
                                                List<int []> pixels, List<DrawnItem> drawnItems) {
    if ("false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.opengl.images"))) {
      return null;
    }
    try {
      HomeComponent3D component = new HomeComponent3D(home, preferences, null, false, null);
      component.identifiedPixels = pixels;
      component.identifiedItems = drawnItems;
      return component.getOpenGLOffScreenImage(width, height, shadows, ambientOcclusion);
    } catch (RuntimeException ex) {
      System.err.println("OpenGL renderer unavailable for images: " + ex);
      return null;
    } catch (LinkageError ex) {
      System.err.println("OpenGL renderer unavailable for images: " + ex);
      return null;
    }
  }

  /**
   * Returns an image of the home as this view shows it now, drawn at the given size by the OpenGL
   * renderer of this view itself, or <code>null</code> if this view isn't displayed on screen by that
   * renderer or can't draw the image now. Where {@link #createOpenGLImage(Home, UserPreferences, int, int,
   * boolean, boolean, List, List) createOpenGLImage} builds a second scene and copies it to the graphics card,
   * which takes seconds for the first image of a large home, this image costs one frame: the geometries
   * and the textures of the view are already there. Shadows and ambient occlusion are the ones of the view.
   * The selection of the home isn't changed. The image is drawn in the calling thread, which may be any thread,
   * from the scene {@link #prepareOpenGLViewImage(int, int) prepareOpenGLViewImage} described.
   * @param preparedImage what <code>prepareOpenGLViewImage</code> returned for the same size
   * @param pixels        the {x, y} coordinates of the pixels to identify, or <code>null</code>
   * @param drawnItems    the list filled with an object for each pixel, in the same order
   */
  public BufferedImage createOpenGLViewImage(Object preparedImage, int width, int height,
                                             List<int []> pixels, List<DrawnItem> drawnItems) {
    OpenGLView3D view = this.openGLView;
    if (view == null || preparedImage == null || !isOpenGLViewImageAvailable()) {
      return null;
    }
    try {
      List<com.eteks.sweethome3d.j3d.OpenGLSceneRenderer.PickedShape> shapes =
          new ArrayList<com.eteks.sweethome3d.j3d.OpenGLSceneRenderer.PickedShape>();
      BufferedImage image = view.createImage(preparedImage, width, height, 8, isOpenGLViewImageWithShadows(),
          isOpenGLViewImageWithAmbientOcclusion(), pixels, shapes);
      if (image != null && pixels != null && drawnItems != null) {
        if (shapes.size() != pixels.size()) {
          return null;
        }
        addDrawnItems(pixels, shapes, drawnItems);
      }
      return image;
    } catch (RuntimeException ex) {
      System.err.println("OpenGL view unavailable for images: " + ex);
      return null;
    }
  }

  /**
   * Describes the scene of this view as it is now for an image of the given size, and returns what
   * {@link #createOpenGLViewImage createOpenGLViewImage} needs to draw it, or <code>null</code> if this view
   * can't draw images. As the scene of the view is described in the event dispatch thread,
   * this method must be called from that thread.
   */
  public Object prepareOpenGLViewImage(int width, int height) {
    OpenGLView3D view = this.openGLView;
    if (view == null || !isOpenGLViewImageAvailable()) {
      return null;
    }
    try {
      return view.prepareImage(width, height);
    } catch (RuntimeException ex) {
      System.err.println("OpenGL view unavailable for images: " + ex);
      return null;
    }
  }

  /**
   * Returns <code>true</code> if {@link #createOpenGLViewImage createOpenGLViewImage} may return an image.
   */
  public boolean isOpenGLViewImageAvailable() {
    return this.openGLView != null
        && this.openGLSceneRoot != null
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.opengl.images"))
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.opengl.viewImages"));
  }

  /**
   * Returns <code>true</code> if the images of {@link #createOpenGLViewImage createOpenGLViewImage} show shadows.
   */
  public boolean isOpenGLViewImageWithShadows() {
    return this.displayShadowOnFloor || isOpenGLShadowsSelected();
  }

  /**
   * Returns <code>true</code> if the images of {@link #createOpenGLViewImage createOpenGLViewImage} darken corners.
   */
  public boolean isOpenGLViewImageWithAmbientOcclusion() {
    return this.displayShadowOnFloor || isOpenGLAmbientOcclusionSelected();
  }

  /**
   * Returns what the OpenGL renderer draws at the given <code>pixels</code> of pictures of <code>home</code>
   * seen from each of the given places, in the same order. The scene is built once for all of them,
   * where {@link #createOpenGLImage(Home, UserPreferences, int, int, boolean, boolean, List, List)
   * createOpenGLImage} builds it for each picture.
   * @param home   a home that this method may change: its camera takes each place in turn
   * @param poses  the places the home is seen from
   * @param pixels the pixels to identify from each place
   * @return a list of items for each place, or <code>null</code> if the OpenGL renderer isn't available
   */
  public static List<List<DrawnItem>> identifyOpenGLViews(Home home, UserPreferences preferences,
                                                          List<com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose> poses,
                                                          int width, int height, List<List<int []>> pixels) {
    if ("false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.opengl.images"))) {
      return null;
    }
    HomeComponent3D component = null;
    try {
      component = new HomeComponent3D(home, preferences, null, false, null);
      if (component.openGLView != null || component.onscreenUniverse != null || component.offscreenUniverse != null
          || component.openGLOffscreen != null) {
        return null;
      }
      List<Selectable> emptySelection = Collections.emptyList();
      home.setSelectedItems(emptySelection);
      long sceneStart = System.currentTimeMillis();
      BranchGroup sceneRoot = component.createSceneTree(false, false, true);
      long sceneTime = System.currentTimeMillis() - sceneStart;
      long drawTime = 0;
      long pickTime = 0;
      List<List<DrawnItem>> views = new ArrayList<List<DrawnItem>>();
      synchronized (OPENGL_IMAGES_LOCK) {
        if (openGLImagesOffscreen == null) {
          openGLImagesOffscreen = new OpenGLOffscreen3D(sceneRoot, (Group)sceneRoot.getChild(0));
        } else {
          openGLImagesOffscreen.setScene(sceneRoot, (Group)sceneRoot.getChild(0));
        }
        try {
          for (com.eteks.sweethome3d.viewcontroller.HomeViewpoints.Pose pose : poses) {
            pose.applyTo(home);
            Camera camera = home.getCamera();
            Transform3D transform = new Transform3D();
            component.updateViewPlatformTransform(transform, camera.getX(), camera.getY(),
                camera.getZ(), camera.getYaw(), camera.getPitch());
            float fieldOfView = camera.getFieldOfView();
            double [] clipDistances = component.getClipDistances(camera, width, height, 24);
            long drawStart = System.currentTimeMillis();
            if (views.isEmpty()) {
              // The shapes of the scene are read once; nothing is drawn, as only what each view would show is asked
              openGLImagesOffscreen.prepareShapes(transform, fieldOfView != 0 ? fieldOfView : Math.PI * 63 / 180,
                  clipDistances [0], clipDistances [1]);
            }
            openGLImagesOffscreen.prepareView(transform, fieldOfView != 0 ? fieldOfView : Math.PI * 63 / 180,
                clipDistances [0], clipDistances [1], width, height);
            long pickStart = System.currentTimeMillis();
            drawTime += pickStart - drawStart;
            if (views.isEmpty() && Boolean.getBoolean("com.eteks.sweethome3d.viewsTiming")) {
              System.err.println("Shapes read in " + (pickStart - drawStart) + " ms");
            }
            List<DrawnItem> items = new ArrayList<DrawnItem>();
            pickPixels(pixels.get(views.size()), items);
            pickTime += System.currentTimeMillis() - pickStart;
            views.add(items);
          }
          if (Boolean.getBoolean("com.eteks.sweethome3d.viewsTiming")) {
            int pixelCount = 0;
            for (List<int []> viewPixels : pixels) {
              pixelCount += viewPixels.size();
            }
            System.err.println("Views identified: scene " + sceneTime + " ms, " + poses.size() + " views prepared in " + drawTime
                + " ms, " + pixelCount + " pixels identified in " + pickTime + " ms");
          }
        } catch (RuntimeException ex) {
          openGLImagesOffscreen.dispose();
          openGLImagesOffscreen = null;
          throw ex;
        } finally {
          if (openGLImagesOffscreen != null) {
            openGLImagesOffscreen.setScene(null, null);
            final long useTime = openGLImagesUseTime = System.currentTimeMillis();
            if (openGLImagesTimer == null) {
              openGLImagesTimer = new java.util.Timer("OpenGL images context disposal", true);
            }
            openGLImagesTimer.schedule(new java.util.TimerTask() {
                @Override
                public void run() {
                  synchronized (OPENGL_IMAGES_LOCK) {
                    if (openGLImagesOffscreen != null && openGLImagesUseTime == useTime) {
                      openGLImagesOffscreen.dispose();
                      openGLImagesOffscreen = null;
                    }
                  }
                }
              }, OPENGL_IMAGES_CONTEXT_LIFE);
          }
        }
      }
      return views;
    } catch (Throwable ex) {
      System.err.println("OpenGL renderer unavailable to identify views: " + ex);
      return null;
    } finally {
      if (component != null) {
        component.homeObjects.clear();
      }
    }
  }

  /**
   * Adds to <code>items</code> what the last image of the OpenGL context of images shows at pixels.
   */
  private static void pickPixels(List<int []> pixels, List<DrawnItem> items) {
    addDrawnItems(pixels, openGLImagesOffscreen.pickShapes(pixels), items);
  }

  /**
   * Adds to <code>items</code> what the given shapes picked at <code>pixels</code> show.
   */
  private static void addDrawnItems(List<int []> pixels,
                                    List<com.eteks.sweethome3d.j3d.OpenGLSceneRenderer.PickedShape> shapes,
                                    List<DrawnItem> items) {
    for (int i = 0; i < pixels.size(); i++) {
      int [] pixel = pixels.get(i);
      com.eteks.sweethome3d.j3d.OpenGLSceneRenderer.PickedShape shape = shapes.get(i);
      if (shape == null) {
        items.add(new DrawnItem(pixel [0], pixel [1], null, null, null, 0));
      } else {
        Appearance appearance = shape.getShape() != null ? shape.getShape().getAppearance() : null;
        Object item = shape.getObject() != null ? shape.getObject().getUserData() : null;
        // In the scene, the elevation is along the y axis
        double [] point = shape.getPoint();
        items.add(new DrawnItem(pixel [0], pixel [1],
            item != null ? item : shape.getObject() != null ? shape.getObject() : shape,
            appearance != null ? appearance.getName() : null,
            new float [] {(float)point [0], (float)point [2], (float)point [1]}, (float)shape.getDistance()));
      }
    }
  }

  private BufferedImage getOpenGLOffScreenImage(int width, int height,
                                                boolean shadows, boolean ambientOcclusion) {
    // Images of better quality than the displayed view
    int samples = 8;
    List<Selectable> selectedItems = this.home.getSelectedItems();
    boolean sceneTreeCreated = false;
    try {
      // Empty temporarily selection to create the off screen image
      List<Selectable> emptySelection = Collections.emptyList();
      Camera camera = this.home.getCamera();
      if (this.openGLView != null) {
        if (!selectedItems.isEmpty()) {
          this.home.setSelectedItems(emptySelection);
        }
        return this.openGLView.createImage(width, height, samples, shadows, ambientOcclusion);
      } else if (this.onscreenUniverse != null || this.offscreenUniverse != null) {
        return null;
      } else {
        if (!selectedItems.isEmpty()) {
          this.home.setSelectedItems(emptySelection);
        }
        Transform3D transform = new Transform3D();
        updateViewPlatformTransform(transform, camera.getX(), camera.getY(),
            camera.getZ(), camera.getYaw(), camera.getPitch());
        float fieldOfView = camera.getFieldOfView();
        double [] clipDistances = getClipDistances(camera, width, height, 24);
        if (this.openGLOffscreen != null) {
          this.openGLOffscreen.markAllObjectsDirty();
          return this.openGLOffscreen.createImage(transform, fieldOfView != 0 ? fieldOfView : Math.PI * 63 / 180,
              clipDistances [0], clipDistances [1], width, height, samples, shadows, ambientOcclusion);
        } else {
          BranchGroup sceneRoot = createSceneTree(false, false, true);
          sceneTreeCreated = true;
          synchronized (OPENGL_IMAGES_LOCK) {
            // Reuse the OpenGL context of the previous image if it's recent: the models
            // of the furniture it shares with this image are still in the graphics card
            if (openGLImagesOffscreen == null) {
              openGLImagesOffscreen = new OpenGLOffscreen3D(sceneRoot, (Group)sceneRoot.getChild(0));
            } else {
              openGLImagesOffscreen.setScene(sceneRoot, (Group)sceneRoot.getChild(0));
            }
            try {
              BufferedImage image = openGLImagesOffscreen.createImage(transform, fieldOfView != 0 ? fieldOfView : Math.PI * 63 / 180,
                  clipDistances [0], clipDistances [1], width, height, samples, shadows, ambientOcclusion);
              if (this.identifiedPixels != null && this.identifiedItems != null) {
                // The scene is still the one of the image
                pickPixels(this.identifiedPixels, this.identifiedItems);
              }
              return image;
            } catch (RuntimeException ex) {
              openGLImagesOffscreen.dispose();
              openGLImagesOffscreen = null;
              throw ex;
            } finally {
              if (openGLImagesOffscreen != null) {
                // Don't keep a reference on the scene of this component
                openGLImagesOffscreen.setScene(null, null);
                final long useTime = openGLImagesUseTime = System.currentTimeMillis();
                if (openGLImagesTimer == null) {
                  openGLImagesTimer = new java.util.Timer("OpenGL images context disposal", true);
                }
                openGLImagesTimer.schedule(new java.util.TimerTask() {
                    @Override
                    public void run() {
                      synchronized (OPENGL_IMAGES_LOCK) {
                        if (openGLImagesOffscreen != null && openGLImagesUseTime == useTime) {
                          openGLImagesOffscreen.dispose();
                          openGLImagesOffscreen = null;
                        }
                      }
                    }
                  }, OPENGL_IMAGES_CONTEXT_LIFE);
              }
            }
          }
        }
      }
    } catch (Throwable ex) {
      System.err.println("OpenGL renderer unavailable for images, Java 3D used instead: " + ex);
      return null;
    } finally {
      if (!selectedItems.isEmpty()) {
        this.home.setSelectedItems(selectedItems);
      }
      if (sceneTreeCreated) {
        this.homeObjects.clear();
      }
    }
  }

  /**
   * Replace the textures set on node shapes by clones.
   */
  private void cloneTexture(Node node, Map<Texture, Texture> replacedTextures) {
    if (node instanceof Group) {
      // Enumerate children
      Enumeration<?> enumeration = ((Group)node).getAllChildren();
      while (enumeration.hasMoreElements()) {
        cloneTexture((Node)enumeration.nextElement(), replacedTextures);
      }
    } else if (node instanceof Link) {
      cloneTexture(((Link)node).getSharedGroup(), replacedTextures);
    } else if (node instanceof Shape3D) {
      Appearance appearance = ((Shape3D)node).getAppearance();
      if (appearance != null) {
        Texture texture = appearance.getTexture();
        if (texture != null) {
          Texture replacedTexture = replacedTextures.get(texture);
          if (replacedTexture == null) {
            replacedTexture = (Texture)texture.cloneNodeComponent(false);
            replacedTextures.put(texture, replacedTexture);
          }
          appearance.setTexture(replacedTexture);
        }
      }
    }
  }

  /**
   * Frees unnecessary resources after the creation of a sequence of multiple offscreen images.
   */
  public void endOffscreenImagesCreation() {
    if (this.openGLOffscreen != null) {
      this.openGLOffscreen.dispose();
      removeHomeListeners();
      this.homeObjects.clear();
      this.openGLOffscreen = null;
      this.openGLOffscreenSceneRoot = null;
    }
    if (this.offscreenUniverse != null) {
      this.offscreenUniverse.cleanup();
      removeHomeListeners();
      this.offscreenUniverse = null;
    }
  }

  /**
   * Adds listeners to home to update point of view from current camera.
   */
  private void addCameraListeners(final View view,
                                  final TransformGroup viewPlatformTransform) {
    this.cameraChangeListener = new PropertyChangeListener() {
        private Runnable updater;
        public void propertyChange(PropertyChangeEvent ev) {
          if (this.updater == null) {
            // Update view transform later to avoid flickering in case of multiple camera changes
            EventQueue.invokeLater(this.updater = new Runnable () {
                public void run() {
                  updateView(view, home.getCamera());
                  updateViewPlatformTransform(viewPlatformTransform, home.getCamera(), true);
                  if (dollHouseView) {
                    updateDollHouseView();
                  }
                  updater = null;
                }
              });
          }
        }
      };
    this.home.getCamera().addPropertyChangeListener(this.cameraChangeListener);
    this.homeCameraListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          updateView(view, home.getCamera());
          updateViewPlatformTransform(viewPlatformTransform, home.getCamera(), false);
          if (dollHouseView) {
            updateDollHouseView();
          }
          // Add camera change listener to new active camera
          ((Camera)ev.getOldValue()).removePropertyChangeListener(cameraChangeListener);
          home.getCamera().addPropertyChangeListener(cameraChangeListener);
        }
      };
    this.home.addPropertyChangeListener(Home.Property.CAMERA, this.homeCameraListener);
  }

  /**
   * Updates <code>view</code> from <code>camera</code> field of view.
   */
  private void updateView(View view, Camera camera) {
    if (this.component3D != null) {
      updateView(view, camera, this.component3D.getWidth(), this.component3D.getHeight());
    } else {
      updateView(view, camera, 0, 0);
    }
  }

  private void updateView(View view, Camera camera, int width, int height) {
    float fieldOfView = camera.getFieldOfView();
    if (fieldOfView == 0) {
      fieldOfView = (float)(Math.PI * 63 / 180);
    }
    view.setFieldOfView(fieldOfView);
    if (this.projection != Projection.PERSPECTIVE) {
      view.setFrontClipDistance(0.001f);
      view.setBackClipDistance(5000);
    } else {
      double [] clipDistances = getClipDistances(camera, width, height, Component3DManager.getInstance().getDepthSize());
      // Update front and back clip distance
      view.setFrontClipDistance(clipDistances [0]);
      view.setBackClipDistance(clipDistances [1]);
    }
    clearPrintedImageCache();
  }

  /**
   * Returns the front and back clip distances of a perspective view
   * of the given size seen from <code>camera</code>.
   */
  private double [] getClipDistances(Camera camera, int width, int height, int depthSize) {
    float fieldOfView = camera.getFieldOfView();
    if (fieldOfView == 0) {
      fieldOfView = (float)(Math.PI * 63 / 180);
    }
    double frontClipDistance = 2.5f;
    float frontBackDistanceRatio = 500000; // More than 10 km for a 2.5 cm front distance
    if (depthSize <= 16) {
      // It's recommended to keep ratio between back and front clip distances under 3000 for a 16 bit Z-buffer
      frontBackDistanceRatio = 3000;
      BoundingBox approximateHomeBounds = getApproximateHomeBounds();
      // If camera is out of home bounds, adjust the front clip distance to the distance to home bounds
      if (approximateHomeBounds != null
          && !approximateHomeBounds.intersect(new Point3d(camera.getX(), camera.getY(), camera.getZ()))) {
        float distanceToClosestBoxSide = getDistanceToBox(camera.getX(), camera.getY(), camera.getZ(), approximateHomeBounds);
        if (!Float.isNaN(distanceToClosestBoxSide)) {
          frontClipDistance = Math.max(frontClipDistance, 0.1f * distanceToClosestBoxSide);
        }
      }
    } else {
      float homeHeight = getHomeHeight();
      if (camera.getZ() > homeHeight) {
        frontClipDistance = Math.max(frontClipDistance, (camera.getZ() - homeHeight) / 10);
      }
      // Seen from very far, as for an elevation, nothing is close to the camera:
      // a front distance of a few centimeters would leave no precision to sort what is far
      BoundingBox approximateHomeBounds = getApproximateHomeBounds();
      if (approximateHomeBounds != null
          && !approximateHomeBounds.intersect(new Point3d(camera.getX(), camera.getY(), camera.getZ()))) {
        float distanceToClosestBoxSide = getDistanceToBox(camera.getX(), camera.getY(), camera.getZ(), approximateHomeBounds);
        if (!Float.isNaN(distanceToClosestBoxSide) && distanceToClosestBoxSide > 10000) {
          frontClipDistance = Math.max(frontClipDistance, 0.5f * distanceToClosestBoxSide);
        }
      }
    }
    if (camera.getZ() > 0 && width != 0 && height != 0) {
      float halfVerticalFieldOfView = (float)Math.atan(Math.tan(fieldOfView / 2) * height / width);
      float fieldOfViewBottomAngle = camera.getPitch() + halfVerticalFieldOfView;
      // If the horizon is above the frustrum bottom, take into account the distance to the ground
      if (fieldOfViewBottomAngle > 0) {
        float distanceToGroundAtFieldOfViewBottomAngle = (float)(camera.getZ() / Math.sin(fieldOfViewBottomAngle));
        frontClipDistance = Math.min(frontClipDistance, 0.35f * distanceToGroundAtFieldOfViewBottomAngle);
        if (frontClipDistance * frontBackDistanceRatio < distanceToGroundAtFieldOfViewBottomAngle) {
          // Ensure the ground is always visible at the back clip distance
          frontClipDistance = distanceToGroundAtFieldOfViewBottomAngle / frontBackDistanceRatio;
        }
      }
    }
    return new double [] {frontClipDistance, frontClipDistance * frontBackDistanceRatio};
  }

  /**
   * Returns quickly computed bounds of the objects in home.
   */
  private BoundingBox getApproximateHomeBounds() {
    if (this.approximateHomeBoundsCache == null) {
      BoundingBox approximateHomeBounds = null;
      for (HomePieceOfFurniture piece : this.home.getFurniture()) {
        if (piece.isVisible()
            && (piece.getLevel() == null
                || piece.getLevel().isViewable())) {
          float halfMaxDimension = Math.max(piece.getWidthInPlan(), piece.getDepthInPlan()) / 2;
          float elevation = piece.getGroundElevation();
          Point3d pieceLocation = new Point3d(
              piece.getX() - halfMaxDimension, piece.getY() - halfMaxDimension, elevation);
          if (approximateHomeBounds == null) {
            approximateHomeBounds = new BoundingBox(pieceLocation, pieceLocation);
          } else {
            approximateHomeBounds.combine(pieceLocation);
          }
          approximateHomeBounds.combine(new Point3d(
              piece.getX() + halfMaxDimension, piece.getY() + halfMaxDimension, elevation + piece.getHeightInPlan()));
        }
      }
      for (Wall wall : this.home.getWalls()) {
        if (wall.getLevel() == null
            || wall.getLevel().isViewable()) {
          Point3d startPoint = new Point3d(wall.getXStart(), wall.getYStart(),
              wall.getLevel() != null ? wall.getLevel().getElevation() : 0);
          if (approximateHomeBounds == null) {
            approximateHomeBounds = new BoundingBox(startPoint, startPoint);
          } else {
            approximateHomeBounds.combine(startPoint);
          }
          approximateHomeBounds.combine(new Point3d(wall.getXEnd(), wall.getYEnd(),
              startPoint.z + (wall.getHeight() != null ? wall.getHeight() : this.home.getWallHeight())));
        }
      }
      for (Room room : this.home.getRooms()) {
        if (this.projection == Projection.SIDE_VIEW) {
          // Ignore rooms with a 0 thickness
          if (room.getLevel() != null
              && room.getLevel().isViewable()) {
            for (float [] point : room.getPoints()) {
              Point3d point3d = new Point3d(point [0], point [1],
                  room.getLevel() != null ? room.getLevel().getElevation() : 0);
              if (approximateHomeBounds == null) {
                approximateHomeBounds = new BoundingBox(point3d, point3d);
              } else {
                approximateHomeBounds.combine(point3d);
              }
            }
          }
        } else {
          if (room.getLevel() == null
              || room.getLevel().isViewable()) {
            Point3d center = new Point3d(room.getXCenter(), room.getYCenter(),
                room.getLevel() != null ? room.getLevel().getElevation() : 0);
            if (approximateHomeBounds == null) {
              approximateHomeBounds = new BoundingBox(center, center);
            } else {
              approximateHomeBounds.combine(center);
            }
          }
        }
      }
      for (DimensionLine dimensionLine : this.home.getDimensionLines()) {
        if ((dimensionLine.getLevel() == null
              || dimensionLine.getLevel().isViewable())
            && dimensionLine.isVisibleIn3D()) {
          float levelElevation = dimensionLine.getLevel() != null ? dimensionLine.getLevel().getElevation() : 0;
          Point3d startPoint = new Point3d(dimensionLine.getXStart(), dimensionLine.getYStart(),
              levelElevation + dimensionLine.getElevationStart());
          if (approximateHomeBounds == null) {
            approximateHomeBounds = new BoundingBox(startPoint, startPoint);
          } else {
            approximateHomeBounds.combine(startPoint);
          }
          approximateHomeBounds.combine(new Point3d(dimensionLine.getXEnd(), dimensionLine.getYEnd(),
              levelElevation + dimensionLine.getElevationEnd()));
        }
      }
      for (Label label : this.home.getLabels()) {
        if ((label.getLevel() == null
              || label.getLevel().isViewable())
            && label.getPitch() != null) {
          Point3d center = new Point3d(label.getX(), label.getY(), label.getGroundElevation());
          if (approximateHomeBounds == null) {
            approximateHomeBounds = new BoundingBox(center, center);
          } else {
            approximateHomeBounds.combine(center);
          }
        }
      }
      for (Polyline polyline : this.home.getPolylines()) {
        if ((polyline.getLevel() == null
              || polyline.getLevel().isViewable())
            && polyline.isVisibleIn3D()) {
          for (float [] point : polyline.getPoints()) {
            Point3d point3d = new Point3d(point [0], point [1], polyline.getGroundElevation());
            if (approximateHomeBounds == null) {
              approximateHomeBounds = new BoundingBox(point3d, point3d);
            } else {
              approximateHomeBounds.combine(point3d);
            }
          }
        }
      }
      this.approximateHomeBoundsCache = approximateHomeBounds;
    }
    return this.approximateHomeBoundsCache;
  }

  /**
   * Returns the distance between the point at the given coordinates (x,y,z) and the closest side of <code>box</code>.
   */
  private float getDistanceToBox(float x, float y, float z, BoundingBox box) {
    Point3f point = new Point3f(x, y, z);
    Point3d lower = new Point3d();
    box.getLower(lower);
    Point3d upper = new Point3d();
    box.getUpper(upper);
    Point3f [] boxVertices = {
      new Point3f((float)lower.x, (float)lower.y, (float)lower.z),
      new Point3f((float)upper.x, (float)lower.y, (float)lower.z),
      new Point3f((float)lower.x, (float)upper.y, (float)lower.z),
      new Point3f((float)upper.x, (float)upper.y, (float)lower.z),
      new Point3f((float)lower.x, (float)lower.y, (float)upper.z),
      new Point3f((float)upper.x, (float)lower.y, (float)upper.z),
      new Point3f((float)lower.x, (float)upper.y, (float)upper.z),
      new Point3f((float)upper.x, (float)upper.y, (float)upper.z)};
    float [] distancesToVertex = new float [boxVertices.length];
    for (int i = 0; i < distancesToVertex.length; i++) {
      distancesToVertex [i] = point.distanceSquared(boxVertices [i]);
    }
    float [] distancesToSide = {
        getDistanceToSide(point, boxVertices, distancesToVertex, 0, 1, 3, 2, 2),
        getDistanceToSide(point, boxVertices, distancesToVertex, 0, 1, 5, 4, 1),
        getDistanceToSide(point, boxVertices, distancesToVertex, 0, 2, 6, 4, 0),
        getDistanceToSide(point, boxVertices, distancesToVertex, 4, 5, 7, 6, 2),
        getDistanceToSide(point, boxVertices, distancesToVertex, 2, 3, 7, 6, 1),
        getDistanceToSide(point, boxVertices, distancesToVertex, 1, 3, 7, 5, 0)};
    float distance = distancesToSide [0];
    for (int i = 1; i < distancesToSide.length; i++) {
      distance = Math.min(distance, distancesToSide [i]);
    }
    return distance;
  }

  /**
   * Returns the distance between the given <code>point</code> and the plane defined by four vertices.
   */
  private float getDistanceToSide(Point3f point, Point3f [] boxVertices, float [] distancesSquaredToVertex,
                                  int index1, int index2, int index3, int index4, int axis) {
    switch (axis) {
      case 0 : // Normal along x axis
        if (point.y <= boxVertices [index1].y) {
          if (point.z <= boxVertices [index1].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index1]);
          } else if (point.z >= boxVertices [index4].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index4]);
          } else {
            return getDistanceToLine(point, boxVertices [index1], boxVertices [index4]);
          }
        } else if (point.y >= boxVertices [index2].y) {
          if (point.z <= boxVertices [index2].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index2]);
          } else if (point.z >= boxVertices [index3].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index3]);
          } else {
            return getDistanceToLine(point, boxVertices [index2], boxVertices [index3]);
          }
        } else if (point.z <= boxVertices [index1].z) {
          return getDistanceToLine(point, boxVertices [index1], boxVertices [index2]);
        } else if (point.z >= boxVertices [index4].z) {
          return getDistanceToLine(point, boxVertices [index3], boxVertices [index4]);
        }
        break;
      case 1 : // Normal along y axis
        if (point.x <= boxVertices [index1].x) {
          if (point.z <= boxVertices [index1].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index1]);
          } else if (point.z >= boxVertices [index4].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index4]);
          } else {
            return getDistanceToLine(point, boxVertices [index1], boxVertices [index4]);
          }
        } else if (point.x >= boxVertices [index2].x) {
          if (point.z <= boxVertices [index2].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index2]);
          } else if (point.z >= boxVertices [index3].z) {
            return (float)Math.sqrt(distancesSquaredToVertex [index3]);
          } else {
            return getDistanceToLine(point, boxVertices [index2], boxVertices [index3]);
          }
        } else if (point.z <= boxVertices [index1].z) {
          return getDistanceToLine(point, boxVertices [index1], boxVertices [index2]);
        } else if (point.z >= boxVertices [index4].z) {
          return getDistanceToLine(point, boxVertices [index3], boxVertices [index4]);
        }
        break;
      case 2 : // Normal along z axis
        if (point.x <= boxVertices [index1].x) {
          if (point.y <= boxVertices [index1].y) {
            return (float)Math.sqrt(distancesSquaredToVertex [index1]);
          } else if (point.y >= boxVertices [index4].y) {
            return (float)Math.sqrt(distancesSquaredToVertex [index4]);
          } else {
            return getDistanceToLine(point, boxVertices [index1], boxVertices [index4]);
          }
        } else if (point.x >= boxVertices [index2].x) {
          if (point.y <= boxVertices [index2].y) {
            return (float)Math.sqrt(distancesSquaredToVertex [index2]);
          } else if (point.y >= boxVertices [index3].y) {
            return (float)Math.sqrt(distancesSquaredToVertex [index3]);
          } else {
            return getDistanceToLine(point, boxVertices [index2], boxVertices [index3]);
          }
        } else if (point.y <= boxVertices [index1].y) {
          return getDistanceToLine(point, boxVertices [index1], boxVertices [index2]);
        } else if (point.y >= boxVertices [index4].y) {
          return getDistanceToLine(point, boxVertices [index3], boxVertices [index4]);
        }
        break;
    }

    // Return distance to plane
    // from https://fr.wikipedia.org/wiki/Distance_d%27un_point_à_un_plan
    Vector3f vector1 = new Vector3f(boxVertices [index2].x - boxVertices [index1].x,
        boxVertices [index2].y - boxVertices [index1].y,
        boxVertices [index2].z - boxVertices [index1].z);
    Vector3f vector2 = new Vector3f(boxVertices [index3].x - boxVertices [index1].x,
        boxVertices [index3].y - boxVertices [index1].y,
        boxVertices [index3].z - boxVertices [index1].z);
    Vector3f normal = new Vector3f();
    normal.cross(vector1, vector2);
    return Math.abs(normal.dot(new Vector3f(boxVertices [index1].x - point.x, boxVertices [index1].y - point.y, boxVertices [index1].z - point.z))) /
        normal.length();
  }

  /**
   * Returns the distance between the given <code>point</code> and the line defined by two points.
   */
  private float getDistanceToLine(Point3f point, Point3f point1, Point3f point2) {
    // From https://fr.wikipedia.org/wiki/Distance_d%27un_point_à_une_droite#Dans_l.27espace
    Vector3f lineDirection = new Vector3f(point2.x - point1.x, point2.y - point1.y, point2.z - point1.z);
    Vector3f vector = new Vector3f(point.x - point1.x, point.y - point1.y, point.z - point1.z);
    Vector3f crossProduct = new Vector3f();
    crossProduct.cross(lineDirection, vector);
    return crossProduct.length() / lineDirection.length();
  }

  /**
   * Returns quickly computed height of the home.
   */
  private float getHomeHeight() {
    if (this.homeHeightCache == null) {
      float homeHeight = 0;
      for (HomePieceOfFurniture piece : this.home.getFurniture()) {
        if (piece.isVisible()
            && (piece.getLevel() == null
                || piece.getLevel().isViewable())) {
          homeHeight = Math.max(homeHeight, piece.getGroundElevation() + piece.getHeight());
        }
      }
      for (Wall wall : this.home.getWalls()) {
        if (wall.getLevel() == null
            || wall.getLevel().isViewable()) {
          float wallElevation = wall.getLevel() != null ? wall.getLevel().getElevation() : 0;
          if (wall.getHeight() != null) {
            homeHeight = Math.max(homeHeight, wallElevation + wall.getHeight());
            if (wall.getHeightAtEnd() != null) {
              homeHeight = Math.max(homeHeight, wallElevation + wall.getHeightAtEnd());
            }
          } else {
            homeHeight = Math.max(homeHeight, wallElevation + this.home.getWallHeight());
          }
        }
      }
      for (Room room : this.home.getRooms()) {
        if (room.getLevel() != null
            && room.getLevel().isViewable()) {
          homeHeight = Math.max(homeHeight, room.getLevel().getElevation());
        }
      }
      for (Polyline polyline : this.home.getPolylines()) {
        if (polyline.isVisibleIn3D()
            && (polyline.getLevel() == null
                || polyline.getLevel().isViewable())) {
          homeHeight = Math.max(homeHeight, polyline.getGroundElevation());
        }
      }
      for (DimensionLine dimensionLine : this.home.getDimensionLines()) {
        if (dimensionLine.isVisibleIn3D()
            && (dimensionLine.getLevel() == null
                || dimensionLine.getLevel().isViewable())) {
          float levelElevation = dimensionLine.getLevel() != null ? dimensionLine.getLevel().getElevation() : 0;
          homeHeight = Math.max(homeHeight,
              levelElevation + Math.max(dimensionLine.getElevationStart(), dimensionLine.getElevationEnd()));
        }
      }
      for (Label label : this.home.getLabels()) {
        if (label.getPitch() != null
            && (label.getLevel() == null
                || label.getLevel().isViewable())) {
          homeHeight = Math.max(homeHeight, label.getGroundElevation());
        }
      }
      this.homeHeightCache = homeHeight;
    }
    return this.homeHeightCache;
  }

  /**
   * Frees printed image kept in cache.
   */
  private void clearPrintedImageCache() {
    this.printedImageCache = null;
  }

  /**
   * Updates <code>viewPlatformTransform</code> transform from <code>camera</code> angles and location.
   */
  private void updateViewPlatformTransform(TransformGroup viewPlatformTransform,
                                           Camera camera, boolean updateWithAnimation) {
    // Get the camera interpolator
    CameraInterpolator cameraInterpolator =
        (CameraInterpolator)viewPlatformTransform.getChild(viewPlatformTransform.numChildren() - 1);
    if (updateWithAnimation) {
      cameraInterpolator.moveCamera(camera);
    } else {
      cameraInterpolator.stop();
      Transform3D transform = new Transform3D();
      updateViewPlatformTransform(transform, camera.getX(), camera.getY(),
          camera.getZ(), camera.getYaw(), camera.getPitch());
      viewPlatformTransform.setTransform(transform);
    }
    clearPrintedImageCache();
  }

  /**
   * An interpolator that computes smooth camera moves.
   */
  private class CameraInterpolator extends TransformInterpolator {
    private final ScheduledExecutorService scheduledExecutor;
    private Camera initialCamera;
    private Camera finalCamera;

    public CameraInterpolator(TransformGroup transformGroup) {
      this.scheduledExecutor = Executors.newSingleThreadScheduledExecutor();
      setTarget(transformGroup);
    }

    /**
     * Moves the camera to a new location.
     */
    public void moveCamera(Camera finalCamera) {
      if (this.finalCamera == null
          || this.finalCamera.getX() != finalCamera.getX()
          || this.finalCamera.getY() != finalCamera.getY()
          || this.finalCamera.getZ() != finalCamera.getZ()
          || this.finalCamera.getYaw() != finalCamera.getYaw()
          || this.finalCamera.getPitch() != finalCamera.getPitch()) {
        synchronized (this) {
          Alpha alpha = getAlpha();
          if (alpha == null || alpha.finished()) {
            this.initialCamera = new Camera(camera.getX(), camera.getY(), camera.getZ(),
                camera.getYaw(), camera.getPitch(), camera.getFieldOfView());
          } else if (alpha.value() < 0.3) {
            Transform3D finalTransformation = new Transform3D();
            // Jump directly to final location
            updateViewPlatformTransform(finalTransformation, this.finalCamera.getX(), this.finalCamera.getY(), this.finalCamera.getZ(),
                this.finalCamera.getYaw(), this.finalCamera.getPitch());
            getTarget().setTransform(finalTransformation);
            this.initialCamera = this.finalCamera;
          } else {
            // Compute initial location from current alpha value
            this.initialCamera = new Camera(this.initialCamera.getX() + (this.finalCamera.getX() - this.initialCamera.getX()) * alpha.value(),
                this.initialCamera.getY() + (this.finalCamera.getY() - this.initialCamera.getY()) * alpha.value(),
                this.initialCamera.getZ() + (this.finalCamera.getZ() - this.initialCamera.getZ()) * alpha.value(),
                this.initialCamera.getYaw() + (this.finalCamera.getYaw() - this.initialCamera.getYaw()) * alpha.value(),
                this.initialCamera.getPitch() + (this.finalCamera.getPitch() - this.initialCamera.getPitch()) * alpha.value(),
                finalCamera.getFieldOfView());
          }
          this.finalCamera = new Camera(finalCamera.getX(), finalCamera.getY(), finalCamera.getZ(),
              finalCamera.getYaw(), finalCamera.getPitch(), finalCamera.getFieldOfView());

          // Create an animation that will interpolate camera location
          // between initial camera and final camera in 150 ms
          if (alpha == null) {
            alpha = new Alpha(1, 150);
            setAlpha(alpha);
          }
          // Start animation now
          alpha.setStartTime(System.currentTimeMillis());
          // In case system is overloaded computeTransform won't be called
          // ensure final location will always be set after 150 ms
          this.scheduledExecutor.schedule(new Runnable() {
              public void run() {
                if (getAlpha().value() == 1) {
                  Transform3D transform = new Transform3D();
                  computeTransform(1, transform);
                  getTarget().setTransform(transform);
                }
              }
            }, 150, TimeUnit.MILLISECONDS);
        }
      } else if (projection != Projection.PERSPECTIVE) {
        Transform3D finalTransformation = new Transform3D();
        // Jump directly to final location because changing scene bounds could move the point of view
        updateViewPlatformTransform(finalTransformation, this.finalCamera.getX(), this.finalCamera.getY(), this.finalCamera.getZ(),
            this.finalCamera.getYaw(), this.finalCamera.getPitch());
        getTarget().setTransform(finalTransformation);
        this.initialCamera = this.finalCamera;
      }
    }

    @Override
    public synchronized void computeTransform(float alpha, Transform3D transform) {
      updateViewPlatformTransform(transform,
          this.initialCamera.getX() + (this.finalCamera.getX() - this.initialCamera.getX()) * alpha,
          this.initialCamera.getY() + (this.finalCamera.getY() - this.initialCamera.getY()) * alpha,
          this.initialCamera.getZ() + (this.finalCamera.getZ() - this.initialCamera.getZ()) * alpha,
          this.initialCamera.getYaw() + (this.finalCamera.getYaw() - this.initialCamera.getYaw()) * alpha,
          this.initialCamera.getPitch() + (this.finalCamera.getPitch() - this.initialCamera.getPitch()) * alpha);
    }

    public synchronized void stop() {
      setAlpha(null);
      this.finalCamera = null;
    }
  }

  /**
   * Updates <code>viewPlatformTransform</code> transform from camera angles and location.
   */
  private void updateViewPlatformTransform(Transform3D transform,
                                           float cameraX, float cameraY, float cameraZ,
                                           float cameraYaw, float cameraPitch) {
    Transform3D yawRotation = new Transform3D();
    yawRotation.rotY(-cameraYaw + Math.PI);

    Transform3D pitchRotation = new Transform3D();
    pitchRotation.rotX(-cameraPitch);
    yawRotation.mul(pitchRotation);

    transform.setIdentity();
    transform.setTranslation(new Vector3f(cameraX, cameraZ, cameraY));
    transform.mul(yawRotation);

    this.camera = new Camera(cameraX, cameraY, cameraZ, cameraYaw, cameraPitch, 0);

    if (this.projection == Projection.SIDE_VIEW) {
      BoundingBox homeBounds = getApproximateHomeBounds();
      if (homeBounds != null) {
        Point3d lower = new Point3d();
        homeBounds.getLower(lower);
        Point3d upper = new Point3d();
        homeBounds.getUpper(upper);
        yawRotation = new Transform3D();
        yawRotation.rotY(-cameraYaw + Math.PI);
        transform.setIdentity();
        double scale = Math.sqrt((upper.x - lower.x) * (upper.x - lower.x) + (upper.y - lower.y) * (upper.y - lower.y)) * 0.48f;
        transform.setScale(scale);
        transform.setTranslation(new Vector3d(cameraX, (lower.z + upper.z) / 2, cameraY));
        transform.mul(yawRotation);
      }
    }
  }

  /**
   * Adds AWT mouse listeners to <code>component3D</code> that calls back <code>controller</code> methods.
   */
  private void addMouseListeners(final HomeController3D controller, final Component component3D) {
    // The controller needs the shape of the view to show a home entirely
    ComponentAdapter aspectRatioListener = new ComponentAdapter() {
        @Override
        public void componentResized(ComponentEvent ev) {
          if (getWidth() > 0 && getHeight() > 0) {
            controller.setViewAspectRatio((float)getWidth() / getHeight());
          }
        }
      };
    addComponentListener(aspectRatioListener);
    aspectRatioListener.componentResized(null);
    MouseInputAdapter mouseListener = new MouseInputAdapter() {
        private int        xLastMouseMove;
        private int        yLastMouseMove;
        private Component  grabComponent;
        private Component  previousMouseEventTarget;
        private KeyEventPostProcessor windowsAltPostProcessor;
        private boolean    panned;
        private boolean    popupAtRelease;

        @Override
        public void mousePressed(MouseEvent ev) {
          if (smoothNavigator != null) {
            smoothNavigator.stopMouseLook();
          }
          if (!retargetMouseEventToNavigationPanelChildren(ev)) {
            this.panned = false;
            this.popupAtRelease = false;
            if (ev.isPopupTrigger() && !SwingUtilities.isRightMouseButton(ev)) {
              mouseReleased(ev);
            } else if (ev.isPopupTrigger()) {
              // The right button moves the view sideways: its menu waits to know if the mouse moves
              this.popupAtRelease = true;
              this.xLastMouseMove = ev.getXOnScreen();
              this.yLastMouseMove = ev.getYOnScreen();
            } else if (isEnabled()) {
              // Brings the keys back to this view, even after a dialog left the keyboard to no one
              SwingTools.requestFocusAtMousePress(HomeComponent3D.this);
              this.xLastMouseMove = ev.getXOnScreen();
              this.yLastMouseMove = ev.getYOnScreen();

              if (SwingUtilities.isLeftMouseButton(ev)) {
                boolean alignmentActivated = OperatingSystem.isWindows() || OperatingSystem.isMacOSX()
                    ? ev.isShiftDown()
                    : ev.isShiftDown() && !ev.isAltDown();
                boolean duplicationActivated = OperatingSystem.isMacOSX()
                    ? ev.isAltDown()
                    : ev.isControlDown();
                boolean magnetismToggled = OperatingSystem.isWindows()
                    ? ev.isAltDown()
                    : (OperatingSystem.isMacOSX()
                           ? ev.isMetaDown()
                           : ev.isShiftDown() && ev.isAltDown());
                controller.pressMouse(ev.getX(), ev.getY(),
                    ev.getClickCount(), ev.isShiftDown() && !ev.isControlDown() && !ev.isAltDown() && !ev.isMetaDown(),
                    alignmentActivated, duplicationActivated, magnetismToggled, null);

                if (OperatingSystem.isWindows()) {
                  // While mouse is pressed, prevent Alt released event from transferring focus to menu bar and toggling magnetism
                  // See https://stackoverflow.com/questions/56339708/disable-single-alt-type-to-activate-the-menu
                  KeyboardFocusManager currentManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
                  try {
                    Method method = KeyboardFocusManager.class.getDeclaredMethod("getKeyEventPostProcessors");
                    method.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    List<KeyEventPostProcessor> processors = (List<KeyEventPostProcessor>)method.invoke(currentManager);
                    for (KeyEventPostProcessor processor : processors) {
                      if ("AltProcessor".equals(processor.getClass().getSimpleName())) {
                        this.windowsAltPostProcessor = processor;
                        currentManager.removeKeyEventPostProcessor(this.windowsAltPostProcessor);
                        break;
                      }
                    }
                  } catch (Exception ex) {
                    ex.printStackTrace();
                  }
                }
              }
            }
          }
        }

        @Override
        public void mouseClicked(MouseEvent ev) {
          if (!retargetMouseEventToNavigationPanelChildren(ev)
              && itemClickListener != null
              && SwingUtilities.isLeftMouseButton(ev)
              && ev.getClickCount() == 1
              && home.getCamera() == home.getObserverCamera()) {
            // In a virtual visit, a click on a switch turns its lights on or off
            Selectable item = getClosestSelectableItemAt(ev.getX(), ev.getY());
            if (item != null) {
              itemClickListener.itemClicked(item);
            }
          }
        }

        @Override
        public void mouseMoved(MouseEvent ev) {
          if (smoothNavigator != null && smoothNavigator.lookWithMouse(ev)) {
            return;
          }
          if (!retargetMouseEventToNavigationPanelChildren(ev)) {
            controller.moveMouse(ev.getX(), ev.getY());
          }
        }

        @Override
        public void mouseDragged(MouseEvent ev) {
          if (smoothNavigator != null && smoothNavigator.lookWithMouse(ev)) {
            // The pointer brought back to the center of the view during the mouse look isn't a drag
            return;
          }
          // Counted on the screen: the place of an event in its component depends on the component that sends it
          int xMouse = ev.getXOnScreen();
          int yMouse = ev.getYOnScreen();
          if (retargetMouseEventToNavigationPanelChildren(ev)) {
            // A drag that passes over the navigation panel goes on from where it leaves it
            this.xLastMouseMove = xMouse;
            this.yLastMouseMove = yMouse;
          } else {
            if (isEnabled()
                && !ev.isPopupTrigger()) {
              if (controller.isEditingState()) {
                controller.moveMouse(ev.getX(), ev.getY());
              } else if (SwingUtilities.isMiddleMouseButton(ev)
                           && !Boolean.getBoolean("com.eteks.sweethome3d.interpretMiddleButtonAsLeftButtonWithAltKey")
                         || SwingUtilities.isRightMouseButton(ev)) {
                int dx = xMouse - this.xLastMouseMove;
                int dy = yMouse - this.yLastMouseMove;
                if (this.panned || Math.abs(dx) + Math.abs(dy) > 3) {
                  this.panned = true;
                  directNavigation = true;
                  if (ev.isControlDown()) {
                    // Closer or farther, as with the wheel
                    controller.zoomCamera(-dy * 0.05f);
                  } else {
                    // What is shown follows the mouse
                    controller.panCamera(dx, dy, component3D.getHeight());
                  }
                } else {
                  return;
                }
              } else if (ev.isAltDown()
                  || (SwingUtilities.isMiddleMouseButton(ev)
                      && Boolean.getBoolean("com.eteks.sweethome3d.interpretMiddleButtonAsLeftButtonWithAltKey"))) {
                // Mouse move along Y axis while alt is down changes camera location
                float delta = 1.25f * (this.yLastMouseMove - yMouse);
                // Mouse move along X axis moves the camera sideways: the home follows the mouse
                float sidewaysDelta = 0.5f * (this.xLastMouseMove - xMouse);
                // Multiply delta by 5 if shift is down
                if (ev.isShiftDown()) {
                  delta *= 5;
                  sidewaysDelta *= 5;
                }
                if (delta != 0) {
                  controller.moveCamera(delta);
                }
                if (sidewaysDelta != 0) {
                  controller.moveCameraSideways(sidewaysDelta);
                }
              } else {
                final float ANGLE_FACTOR = 0.005f;
                directNavigation = true;
                float yawBefore = home.getCamera().getYaw();
                float pitchBefore = home.getCamera().getPitch();
                // Mouse move along X axis changes camera yaw
                float yawDelta = ANGLE_FACTOR * (xMouse - this.xLastMouseMove);
                // Multiply yaw delta by 5 if shift is down
                if (ev.isShiftDown()) {
                  yawDelta *= 5;
                }
                controller.rotateCameraYaw(yawDelta);

                // Mouse move along Y axis changes camera pitch
                float pitchDelta = ANGLE_FACTOR * (yMouse - this.yLastMouseMove);
                controller.rotateCameraPitch(pitchDelta);
                NavigationLog.record("drag", xMouse - this.xLastMouseMove, yMouse - this.yLastMouseMove,
                    yawBefore, pitchBefore, home.getCamera().getYaw(), home.getCamera().getPitch());
              }

              this.xLastMouseMove = xMouse;
              this.yLastMouseMove = yMouse;
            }
          }
        }

        @Override
        public void mouseReleased(MouseEvent ev) {
          directNavigation = false;
          if (!retargetMouseEventToNavigationPanelChildren(ev)) {
            if (this.panned) {
              // The mouse moved the view
              this.panned = false;
              this.popupAtRelease = false;
            } else if (ev.isPopupTrigger() || this.popupAtRelease) {
              this.popupAtRelease = false;
              JPopupMenu componentPopupMenu = getComponentPopupMenu();
              if (componentPopupMenu != null) {
                componentPopupMenu.show(HomeComponent3D.this, ev.getX(), ev.getY());
              }
            } else {
              controller.releaseMouse(ev.getX(), ev.getY());

              if (this.windowsAltPostProcessor != null) {
                // Restore Alt release event behavior later to avoid focus issues when user pressed Alt key before moving an item
                EventQueue.invokeLater(new Runnable() {
                    public void run() {
                      KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventPostProcessor(windowsAltPostProcessor);
                    }
                  });
                this.windowsAltPostProcessor = null;
              }
            }
          }
        }

        /**
         * Retargets to the first component of navigation panel able to manage the given event
         * and returns <code>true</code> if a component consumed the event
         * or needs to be repainted (meaning its state changed).
         * This implementation doesn't cover all the possible cases (mouseEntered and mouseExited
         * events are managed only during mouseDragged event).
         */
        private boolean retargetMouseEventToNavigationPanelChildren(MouseEvent ev) {
          if (navigationPanel != null
              && navigationPanel.isVisible()) {
            if (this.grabComponent != null
                && (ev.getID() == MouseEvent.MOUSE_RELEASED
                    || ev.getID() == MouseEvent.MOUSE_DRAGGED)) {
              Point point = SwingUtilities.convertPoint(ev.getComponent(), ev.getPoint(), this.grabComponent);
              dispatchRetargetedEvent(deriveEvent(ev, this.grabComponent, ev.getID(), point.x, point.y));
              if (ev.getID() == MouseEvent.MOUSE_RELEASED) {
                this.grabComponent = null;
              } else {
                if (this.previousMouseEventTarget == null
                    && this.grabComponent.contains(point)) {
                  dispatchRetargetedEvent(deriveEvent(ev, this.grabComponent, MouseEvent.MOUSE_ENTERED, point.x, point.y));
                  this.previousMouseEventTarget = this.grabComponent;
                } else if (this.previousMouseEventTarget != null
                    && !this.grabComponent.contains(point)) {
                  dispatchRetargetedEvent(deriveEvent(ev, this.grabComponent, MouseEvent.MOUSE_EXITED, point.x, point.y));
                  this.previousMouseEventTarget = null;
                }
              }
              return true;
            } else {
              Component mouseEventTarget = retargetMouseEvent(navigationPanel, ev);
              if (mouseEventTarget != null) {
                this.previousMouseEventTarget = mouseEventTarget;
                return true;
              }
            }
          }
          return false;
        }

        private Component retargetMouseEvent(Component component, MouseEvent ev) {
          if (component.getBounds().contains(ev.getPoint())) {
            if (component instanceof Container) {
              Container container = (Container)component;
              for (int i = container.getComponentCount() - 1; i >= 0; i--) {
                Component c = container.getComponent(i);
                MouseEvent retargetedEvent = deriveEvent(ev, component, ev.getID(),
                    ev.getX() - component.getX(), ev.getY() - component.getY());
                Component mouseEventTarget = retargetMouseEvent(c, retargetedEvent);
                if (mouseEventTarget != null) {
                  return mouseEventTarget;
                }
              }
            }
            int newX = ev.getX() - component.getX();
            int newY = ev.getY() - component.getY();
            if (dispatchRetargetedEvent(deriveEvent(ev, component, ev.getID(), newX, newY))) {
              if (ev.getID() == MouseEvent.MOUSE_PRESSED) {
                this.grabComponent = component;
              }
              return component;
            }
          }
          return null;
        }

        /**
         * Dispatches the given event to its component and returns <code>true</code> if component needs to be redrawn.
         */
        private boolean dispatchRetargetedEvent(MouseEvent ev) {
          ev.getComponent().dispatchEvent(ev);
          if (!RepaintManager.currentManager(ev.getComponent()).getDirtyRegion((JComponent)ev.getComponent()).isEmpty()) {
            updateNavigationPanelImage();
            component3D.repaint();
            return true;
          }
          return false;
        }

        /**
         * Returns a new <code>MouseEvent</code> derived from the one given in parameter.
         */
        private MouseEvent deriveEvent(MouseEvent ev, Component component, int id, int x, int y) {
          return new MouseEvent(component, id, ev.getWhen(),
              ev.getModifiersEx() | ev.getModifiers(), x, y,
              ev.getClickCount(), ev.isPopupTrigger(), ev.getButton());
        }
      };
    MouseWheelListener mouseWheelListener = new MouseWheelListener() {
        public void mouseWheelMoved(MouseWheelEvent ev) {
          if (isEnabled()
              && !controller.isEditingState()) {
            // Mouse wheel zooms: each notch changes the distance to the home by a ratio
            // in the aerial view, and moves the visitor 25 cm in the virtual visit
            float steps = (float)-ev.getPreciseWheelRotation();
            // Three times faster if shift is down
            if (ev.isShiftDown()) {
              steps *= 3;
            }
            if (steps != 0) {
              // What is under the mouse stays under it
              controller.zoomCameraAt(Math.max(-6, Math.min(6, steps)),
                  ev.getX() - component3D.getWidth() / 2f, ev.getY() - component3D.getHeight() / 2f, component3D.getHeight());
            }
          }
        }
      };

    component3D.addMouseListener(mouseListener);
    component3D.addMouseMotionListener(mouseListener);
    component3D.addMouseWheelListener(mouseWheelListener);
    // Add a mouse listener to this component to request focus in case user clicks in component border
    super.addMouseListener(new MouseInputAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
          requestFocusInWindow();
        }
      });
  }

  /**
   * Installs keys bound to actions.
   */
  private void installKeyboardActions() {
    InputMap inputMap = getInputMap(WHEN_FOCUSED);
    // Tolerate alt modifier for forward and backward moves with UP and DOWN keys to avoid
    // the user to release the alt key when he wants to alternate forward/backward and sideways moves
    inputMap.put(KeyStroke.getKeyStroke("shift UP"), ActionType.MOVE_CAMERA_FAST_FORWARD);
    inputMap.put(KeyStroke.getKeyStroke("shift alt UP"), ActionType.MOVE_CAMERA_FAST_FORWARD);
    inputMap.put(KeyStroke.getKeyStroke("shift W"), ActionType.MOVE_CAMERA_FAST_FORWARD);
    inputMap.put(KeyStroke.getKeyStroke("ADD"), "ZOOM_CAMERA_IN");
    inputMap.put(KeyStroke.getKeyStroke("EQUALS"), "ZOOM_CAMERA_IN");
    inputMap.put(KeyStroke.getKeyStroke("PLUS"), "ZOOM_CAMERA_IN");
    inputMap.put(KeyStroke.getKeyStroke("SUBTRACT"), "ZOOM_CAMERA_OUT");
    inputMap.put(KeyStroke.getKeyStroke("MINUS"), "ZOOM_CAMERA_OUT");
    inputMap.put(KeyStroke.getKeyStroke("shift ADD"), "ZOOM_CAMERA_FAST_IN");
    inputMap.put(KeyStroke.getKeyStroke("shift EQUALS"), "ZOOM_CAMERA_FAST_IN");
    inputMap.put(KeyStroke.getKeyStroke("shift SUBTRACT"), "ZOOM_CAMERA_FAST_OUT");
    inputMap.put(KeyStroke.getKeyStroke("shift MINUS"), "ZOOM_CAMERA_FAST_OUT");
    // The keys 1 to 9 show the building from the direction of their place on a numeric keypad
    for (int direction = 1; direction <= 9; direction++) {
      inputMap.put(KeyStroke.getKeyStroke(String.valueOf(direction)), "STANDARD_VIEW_" + direction);
      inputMap.put(KeyStroke.getKeyStroke("NUMPAD" + direction), "STANDARD_VIEW_" + direction);
      inputMap.put(KeyStroke.getKeyStroke("shift " + direction), "STANDARD_VIEW_HIGHER_" + direction);
      inputMap.put(KeyStroke.getKeyStroke("shift NUMPAD" + direction), "STANDARD_VIEW_HIGHER_" + direction);
    }
    inputMap.put(KeyStroke.getKeyStroke("0"), "ZOOM_CAMERA_TO_FIT");
    inputMap.put(KeyStroke.getKeyStroke("NUMPAD0"), "ZOOM_CAMERA_TO_FIT");
    inputMap.put(KeyStroke.getKeyStroke("UP"), ActionType.MOVE_CAMERA_FORWARD);
    inputMap.put(KeyStroke.getKeyStroke("alt UP"), ActionType.MOVE_CAMERA_FORWARD);
    inputMap.put(KeyStroke.getKeyStroke("W"), ActionType.MOVE_CAMERA_FORWARD);
    inputMap.put(KeyStroke.getKeyStroke("shift DOWN"), ActionType.MOVE_CAMERA_FAST_BACKWARD);
    inputMap.put(KeyStroke.getKeyStroke("shift alt DOWN"), ActionType.MOVE_CAMERA_FAST_BACKWARD);
    inputMap.put(KeyStroke.getKeyStroke("shift S"), ActionType.MOVE_CAMERA_FAST_BACKWARD);
    inputMap.put(KeyStroke.getKeyStroke("DOWN"), ActionType.MOVE_CAMERA_BACKWARD);
    inputMap.put(KeyStroke.getKeyStroke("alt DOWN"), ActionType.MOVE_CAMERA_BACKWARD);
    inputMap.put(KeyStroke.getKeyStroke("S"), ActionType.MOVE_CAMERA_BACKWARD);
    inputMap.put(KeyStroke.getKeyStroke("shift alt LEFT"), ActionType.MOVE_CAMERA_FAST_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("alt LEFT"), ActionType.MOVE_CAMERA_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("shift alt RIGHT"), ActionType.MOVE_CAMERA_FAST_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("alt RIGHT"), ActionType.MOVE_CAMERA_RIGHT);
    // Q and E move sideways, beside A and D that turn
    inputMap.put(KeyStroke.getKeyStroke("Q"), ActionType.MOVE_CAMERA_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("shift Q"), ActionType.MOVE_CAMERA_FAST_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("E"), ActionType.MOVE_CAMERA_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("shift E"), ActionType.MOVE_CAMERA_FAST_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("shift LEFT"), ActionType.ROTATE_CAMERA_YAW_FAST_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("shift A"), ActionType.ROTATE_CAMERA_YAW_FAST_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("LEFT"), ActionType.ROTATE_CAMERA_YAW_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("A"), ActionType.ROTATE_CAMERA_YAW_LEFT);
    inputMap.put(KeyStroke.getKeyStroke("shift RIGHT"), ActionType.ROTATE_CAMERA_YAW_FAST_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("shift D"), ActionType.ROTATE_CAMERA_YAW_FAST_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("RIGHT"), ActionType.ROTATE_CAMERA_YAW_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("D"), ActionType.ROTATE_CAMERA_YAW_RIGHT);
    inputMap.put(KeyStroke.getKeyStroke("shift PAGE_UP"), ActionType.ROTATE_CAMERA_PITCH_FAST_UP);
    inputMap.put(KeyStroke.getKeyStroke("PAGE_UP"), ActionType.ROTATE_CAMERA_PITCH_UP);
    inputMap.put(KeyStroke.getKeyStroke("shift PAGE_DOWN"), ActionType.ROTATE_CAMERA_PITCH_FAST_DOWN);
    inputMap.put(KeyStroke.getKeyStroke("PAGE_DOWN"), ActionType.ROTATE_CAMERA_PITCH_DOWN);
    inputMap.put(KeyStroke.getKeyStroke("shift HOME"), ActionType.ELEVATE_CAMERA_FAST_UP);
    inputMap.put(KeyStroke.getKeyStroke("HOME"), ActionType.ELEVATE_CAMERA_UP);
    inputMap.put(KeyStroke.getKeyStroke("shift END"), ActionType.ELEVATE_CAMERA_FAST_DOWN);
    inputMap.put(KeyStroke.getKeyStroke("END"), ActionType.ELEVATE_CAMERA_DOWN);

    inputMap.put(KeyStroke.getKeyStroke("ESCAPE"), ActionType.ESCAPE);
    inputMap.put(KeyStroke.getKeyStroke("shift ESCAPE"), ActionType.ESCAPE);
    if (OperatingSystem.isMacOSX()) {
      // Under Mac OS X, duplication with Alt key
      inputMap.put(KeyStroke.getKeyStroke("alt pressed ALT"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("released ALT"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift alt pressed ALT"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift released ALT"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("meta alt pressed ALT"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("meta released ALT"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift meta alt pressed ALT"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift meta released ALT"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("alt ESCAPE"), ActionType.ESCAPE);
    } else {
      // Under other systems, duplication with Ctrl key
      inputMap.put(KeyStroke.getKeyStroke("control pressed CONTROL"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("released CONTROL"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift control pressed CONTROL"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift released CONTROL"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("meta control pressed CONTROL"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("meta released CONTROL"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift meta control pressed CONTROL"), ActionType.ACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("shift meta released CONTROL"), ActionType.DEACTIVATE_DUPLICATION);
      inputMap.put(KeyStroke.getKeyStroke("control ESCAPE"), ActionType.ESCAPE);
    }
    if (OperatingSystem.isWindows()) {
      // Under Windows, magnetism toggled with Alt key
      inputMap.put(KeyStroke.getKeyStroke("alt pressed ALT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("released ALT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("shift alt pressed ALT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("shift released ALT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("control alt pressed ALT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("control released ALT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("shift control alt pressed ALT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("shift control released ALT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("alt ESCAPE"), ActionType.ESCAPE);
    } else if (OperatingSystem.isMacOSX()) {
      // Under Mac OS X, magnetism toggled with cmd key
      inputMap.put(KeyStroke.getKeyStroke("meta pressed META"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("released META"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("shift meta pressed META"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("shift released META"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("alt meta pressed META"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("alt released META"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("shift alt meta pressed META"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("shift alt released META"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("meta ESCAPE"), ActionType.ESCAPE);
    } else {
      // Under other Unix systems, magnetism toggled with Alt + Shift key
      inputMap.put(KeyStroke.getKeyStroke("shift alt pressed ALT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("alt shift pressed SHIFT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("alt released SHIFT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("shift released ALT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("control shift alt pressed ALT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("control alt shift pressed SHIFT"), ActionType.TOGGLE_MAGNETISM_ON);
      inputMap.put(KeyStroke.getKeyStroke("control alt released SHIFT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("control shift released ALT"), ActionType.TOGGLE_MAGNETISM_OFF);
      inputMap.put(KeyStroke.getKeyStroke("alt shift ESCAPE"), ActionType.ESCAPE);
      inputMap.put(KeyStroke.getKeyStroke("control alt shift ESCAPE"), ActionType.ESCAPE);
    }

    inputMap.put(KeyStroke.getKeyStroke("shift pressed SHIFT"), ActionType.ACTIVATE_ALIGNMENT);
    inputMap.put(KeyStroke.getKeyStroke("released SHIFT"), ActionType.DEACTIVATE_ALIGNMENT);
    if (OperatingSystem.isWindows()) {
      inputMap.put(KeyStroke.getKeyStroke("control shift pressed SHIFT"), ActionType.ACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("control released SHIFT"), ActionType.DEACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("alt shift pressed SHIFT"), ActionType.ACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("alt released SHIFT"), ActionType.DEACTIVATE_ALIGNMENT);
    } else if (OperatingSystem.isMacOSX()) {
      inputMap.put(KeyStroke.getKeyStroke("alt shift pressed SHIFT"), ActionType.ACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("alt released SHIFT"), ActionType.DEACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("meta shift pressed SHIFT"), ActionType.ACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("meta released SHIFT"), ActionType.DEACTIVATE_ALIGNMENT);
    } else {
      inputMap.put(KeyStroke.getKeyStroke("control shift pressed SHIFT"), ActionType.ACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("control released SHIFT"), ActionType.DEACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("shift released ALT"), ActionType.ACTIVATE_ALIGNMENT);
      inputMap.put(KeyStroke.getKeyStroke("control shift released ALT"), ActionType.ACTIVATE_ALIGNMENT);
    }
  }

  /**
   * Moves the camera at each frame while keys are held, at speeds that start and stop
   * smoothly, and turns the visitor with the mouse in the mouse look mode of the virtual visit.
   * <ul><li>W / S or the up and down arrows: forward and backward (closer and farther in the aerial view)
   * <li>A / D: to the left and to the right
   * <li>Q / E, End / Home: down and up
   * <li>the left and right arrows: turn; Page up / Page down: look up and down
   * <li>Shift: faster
   * <li>M: mouse look in the virtual visit, until M, Escape or a click</ul>
   */
  /**
   * What the keys E and Enter do in a virtual visit on what the visitor looks at.
   */
  public interface VisitKeyHandler {
    /**
     * Uses what the visitor looks at, once for a key kept down, and returns <code>false</code> if the
     * key has nothing to change and keeps the use it had.
     * @param backwards <code>true</code> if the Shift key is down
     */
    boolean visitKeyPressed(boolean backwards);

    void visitKeyReleased();
  }

  private VisitKeyHandler visitKeyHandler;

  /**
   * Sets what the keys E and Enter do in a virtual visit before they move the camera.
   */
  public void setVisitKeyHandler(VisitKeyHandler visitKeyHandler) {
    this.visitKeyHandler = visitKeyHandler;
  }

  private class SmoothNavigator extends java.awt.event.KeyAdapter implements ActionListener {
    private static final int FORWARD = 0;
    private static final int SIDEWAYS = 1;
    private static final int UPWARD = 2;
    private static final int YAW = 3;
    private static final int PITCH = 4;
    // Centimeters and radians per second in the virtual visit
    private final float [] SPEEDS = {260, 220, 150, 1.9f, 1.1f};
    // What is left to the keys repeated by the system before they are taken as released
    private static final long RELEASE_DELAY = 45000000L;

    private final HomeController3D controller;
    private final Timer            timer = new Timer(15, this);
    private final Map<Integer, Long> pressedKeys = new HashMap<Integer, Long>();
    private final float []         speeds = new float [5];
    private boolean                fast;
    private boolean                arrowsMoveSideways;
    private long                   lastTime;
    // Mouse look
    private boolean                mouseLook;
    private MouseLookCapture       mouseLookCapture;

    public SmoothNavigator(HomeController3D controller) {
      this.controller = controller;
    }

    private int getAxis(KeyEvent ev) {
      if (ev.isControlDown() || ev.isMetaDown()) {
        return -1;
      }
      switch (ev.getKeyCode()) {
        case KeyEvent.VK_W :
        case KeyEvent.VK_S :
        case KeyEvent.VK_UP :
        case KeyEvent.VK_DOWN :
          return FORWARD;
        case KeyEvent.VK_A :
        case KeyEvent.VK_D :
          return SIDEWAYS;
        case KeyEvent.VK_LEFT :
        case KeyEvent.VK_RIGHT :
          return ev.isAltDown() ? SIDEWAYS : YAW;
        case KeyEvent.VK_Q :
        case KeyEvent.VK_E :
        case KeyEvent.VK_HOME :
        case KeyEvent.VK_END :
          return UPWARD;
        case KeyEvent.VK_PAGE_UP :
        case KeyEvent.VK_PAGE_DOWN :
          return PITCH;
        default :
          return -1;
      }
    }

    private boolean isNavigationPossible() {
      return isEnabled() && !this.controller.isEditingState();
    }

    @Override
    public void keyPressed(KeyEvent ev) {
      if (ev.getKeyCode() == KeyEvent.VK_M && !ev.isControlDown() && !ev.isMetaDown() && !ev.isAltDown()
          && isNavigationPossible()) {
        if (this.mouseLook) {
          stopMouseLook();
        } else {
          startMouseLook();
        }
        ev.consume();
      } else if (ev.getKeyCode() == KeyEvent.VK_ESCAPE && this.mouseLook) {
        stopMouseLook();
        ev.consume();
      } else if ((ev.getKeyCode() == KeyEvent.VK_E || ev.getKeyCode() == KeyEvent.VK_ENTER)
                 && !ev.isControlDown() && !ev.isMetaDown() && !ev.isAltDown()
                 && visitKeyHandler != null && isNavigationPossible()
                 && visitKeyHandler.visitKeyPressed(ev.isShiftDown())) {
        // The visitor used what they look at: E doesn't raise them
        ev.consume();
      } else if (getAxis(ev) >= 0 && isNavigationPossible()) {
        this.fast = ev.isShiftDown();
        if (ev.getKeyCode() == KeyEvent.VK_LEFT || ev.getKeyCode() == KeyEvent.VK_RIGHT) {
          this.arrowsMoveSideways = ev.isAltDown();
        }
        this.pressedKeys.put(Integer.valueOf(ev.getKeyCode()), Long.valueOf(Long.MAX_VALUE));
        if (!this.timer.isRunning()) {
          this.lastTime = System.nanoTime();
          this.timer.start();
        }
        // The camera moves at each frame, not at each time the system repeats the key
        ev.consume();
      } else if (ev.getKeyCode() == KeyEvent.VK_SHIFT) {
        this.fast = true;
      }
    }

    @Override
    public void keyReleased(KeyEvent ev) {
      if ((ev.getKeyCode() == KeyEvent.VK_E || ev.getKeyCode() == KeyEvent.VK_ENTER) && visitKeyHandler != null) {
        visitKeyHandler.visitKeyReleased();
      }
      Integer key = Integer.valueOf(ev.getKeyCode());
      if (this.pressedKeys.containsKey(key)) {
        // Some systems release a held key before each time they repeat it
        this.pressedKeys.put(key, Long.valueOf(System.nanoTime()));
        ev.consume();
      } else if (ev.getKeyCode() == KeyEvent.VK_SHIFT) {
        this.fast = false;
      }
    }

    private boolean isPressed(int keyCode, long time) {
      Long released = this.pressedKeys.get(Integer.valueOf(keyCode));
      return released != null && time - released.longValue() < RELEASE_DELAY;
    }

    private float getDirection(long time, int [] positiveKeys, int [] negativeKeys) {
      float direction = 0;
      for (int key : positiveKeys) {
        if (isPressed(key, time)) {
          direction = 1;
        }
      }
      for (int key : negativeKeys) {
        if (isPressed(key, time)) {
          direction -= 1;
        }
      }
      return direction;
    }

    public void actionPerformed(ActionEvent ev) {
      long time = System.nanoTime();
      float elapsed = Math.min(0.1f, (time - this.lastTime) / 1E9f);
      this.lastTime = time;
      if (!isNavigationPossible() || !isShowing()) {
        stop();
        return;
      }
      // Forget the keys released for long enough
      for (Iterator<Map.Entry<Integer, Long>> it = this.pressedKeys.entrySet().iterator(); it.hasNext(); ) {
        if (time - it.next().getValue().longValue() >= RELEASE_DELAY) {
          it.remove();
        }
      }
      float [] targets = new float [5];
      targets [FORWARD] = getDirection(time, new int [] {KeyEvent.VK_W, KeyEvent.VK_UP}, new int [] {KeyEvent.VK_S, KeyEvent.VK_DOWN});
      targets [SIDEWAYS] = getDirection(time, new int [] {KeyEvent.VK_D}, new int [] {KeyEvent.VK_A});
      targets [UPWARD] = getDirection(time, new int [] {KeyEvent.VK_E, KeyEvent.VK_HOME}, new int [] {KeyEvent.VK_Q, KeyEvent.VK_END});
      targets [this.arrowsMoveSideways ? SIDEWAYS : YAW] += getDirection(time, new int [] {KeyEvent.VK_RIGHT}, new int [] {KeyEvent.VK_LEFT});
      targets [PITCH] = getDirection(time, new int [] {KeyEvent.VK_PAGE_DOWN}, new int [] {KeyEvent.VK_PAGE_UP});
      boolean moving = false;
      // Speeds reach their value in about a fifth of a second
      float share = Math.min(1, elapsed / 0.07f);
      for (int i = 0; i < this.speeds.length; i++) {
        float target = targets [i] * (this.fast ? 3 : 1);
        this.speeds [i] += (target - this.speeds [i]) * share;
        if (Math.abs(this.speeds [i]) < 0.01f && target == 0) {
          this.speeds [i] = 0;
        } else {
          moving = true;
        }
      }
      if (!moving) {
        stop();
        return;
      }
      boolean aerialView = home.getCamera() == home.getTopCamera();
      directNavigation = true;
      try {
        if (this.speeds [FORWARD] != 0) {
          if (aerialView) {
            // Closer or farther by a share of the distance
            this.controller.zoomCamera(this.speeds [FORWARD] * 5 * elapsed);
          } else {
            this.controller.moveCamera(this.speeds [FORWARD] * SPEEDS [FORWARD] * elapsed);
          }
        }
        if (this.speeds [SIDEWAYS] != 0) {
          this.controller.moveCameraSideways(this.speeds [SIDEWAYS] * (aerialView ? 130 : SPEEDS [SIDEWAYS]) * elapsed);
        }
        if (this.speeds [UPWARD] != 0) {
          this.controller.elevateCamera(this.speeds [UPWARD] * (aerialView ? 100 : SPEEDS [UPWARD]) * elapsed);
        }
        if (this.speeds [YAW] != 0) {
          this.controller.rotateCameraYaw(this.speeds [YAW] * SPEEDS [YAW] * elapsed / (this.fast ? 1.5f : 1));
        }
        if (this.speeds [PITCH] != 0) {
          this.controller.rotateCameraPitch(this.speeds [PITCH] * SPEEDS [PITCH] * elapsed / (this.fast ? 1.5f : 1));
        }
      } finally {
        directNavigation = this.mouseLook;
      }
    }

    /**
     * Stops the moves in progress and the mouse look.
     */
    public void stop() {
      this.timer.stop();
      this.pressedKeys.clear();
      java.util.Arrays.fill(this.speeds, 0);
      this.fast = false;
      if (!this.mouseLook) {
        directNavigation = false;
      }
    }

    /**
     * Lets the mouse turn the visitor without any button: its pointer is hidden and
     * captured in the view, so the visitor can turn without end.
     */
    private void startMouseLook() {
      if (home.getCamera() == home.getTopCamera()) {
        // Turning around the home is done with the mouse dragged
        return;
      }
      // The component that draws the home is created again when the view changes of window, as it does to fill
      // the screen: the pointer is kept in the one that shows now
      Component lookView = component3D != null ? component3D : HomeComponent3D.this;
      if (this.mouseLookCapture == null || this.mouseLookCapture.getView() != lookView) {
        this.mouseLookCapture = new MouseLookCapture(lookView,
            new MouseLookCapture.Listener() {
              public void pointerMoved(int dx, int dy) {
                if (!isNavigationPossible() || home.getCamera() == home.getTopCamera()) {
                  stopMouseLook();
                } else {
                  final float ANGLE_FACTOR = 0.0028f;
                  float yawBefore = home.getCamera().getYaw();
                  float pitchBefore = home.getCamera().getPitch();
                  if (dx != 0) {
                    controller.rotateCameraYaw(dx * ANGLE_FACTOR);
                  }
                  if (dy != 0) {
                    controller.rotateCameraPitch(dy * ANGLE_FACTOR);
                  }
                  NavigationLog.record("look", dx, dy, yawBefore, pitchBefore, home.getCamera().getYaw(), home.getCamera().getPitch());
                }
              }

              public void captureStopped() {
                mouseLook = false;
                directNavigation = false;
              }
            });
      }
      this.mouseLook = true;
      directNavigation = true;
      this.mouseLookCapture.start();
    }

    public void stopMouseLook() {
      if (this.mouseLook) {
        this.mouseLookCapture.stop();
      }
    }

    /**
     * Returns <code>true</code> in the mouse look mode, where the moves of the
     * mouse received by the view mustn't be handled as usual.
     */
    public boolean lookWithMouse(MouseEvent ev) {
      return this.mouseLook;
    }
  }

  /**
   * Creates actions that calls back <code>controller</code> methods.
   */
  private void createActions(final HomeController3D controller) {
    if (this.smoothNavigator == null) {
      this.smoothNavigator = new SmoothNavigator(controller);
      addKeyListener(this.smoothNavigator);
      addFocusListener(new java.awt.event.FocusAdapter() {
          @Override
          public void focusLost(java.awt.event.FocusEvent ev) {
            smoothNavigator.stop();
            // The pointer isn't kept by a view that the keyboard left
            smoothNavigator.stopMouseLook();
          }
        });
    }
    // Move camera action mapped to arrow keys
    class MoveCameraAction extends AbstractAction {
      private final float delta;

      public MoveCameraAction(float delta) {
        this.delta = delta;
      }

      public void actionPerformed(ActionEvent e) {
        controller.moveCamera(this.delta);
      }
    }
    // Move camera sideways action mapped to arrow keys
    class MoveCameraSidewaysAction extends AbstractAction {
      private final float delta;

      public MoveCameraSidewaysAction(float delta) {
        this.delta = delta;
      }

      public void actionPerformed(ActionEvent e) {
        controller.moveCameraSideways(this.delta);
      }
    }
    // Elevate camera action mapped to arrow keys
    class ElevateCameraAction extends AbstractAction {
      private final float delta;

      public ElevateCameraAction(float delta) {
        this.delta = delta;
      }

      public void actionPerformed(ActionEvent e) {
        controller.elevateCamera(this.delta);
      }
    }
    // Rotate camera yaw action mapped to arrow keys
    class RotateCameraYawAction extends AbstractAction {
      private final float delta;

      public RotateCameraYawAction(float delta) {
        this.delta = delta;
      }

      public void actionPerformed(ActionEvent e) {
        controller.rotateCameraYaw(this.delta);
      }
    }
    // Rotate camera pitch action mapped to arrow keys
    class RotateCameraPitchAction extends AbstractAction {
      private final float delta;

      public RotateCameraPitchAction(float delta) {
        this.delta = delta;
      }

      public void actionPerformed(ActionEvent e) {
        controller.rotateCameraPitch(this.delta);
      }
    }
    ActionMap actionMap = getActionMap();
    // Zoom with the + and - keys
    class ZoomCameraAction extends AbstractAction {
      private final float steps;

      public ZoomCameraAction(float steps) {
        this.steps = steps;
      }

      public void actionPerformed(ActionEvent ev) {
        controller.zoomCamera(this.steps);
      }
    }
    actionMap.put("ZOOM_CAMERA_IN", new ZoomCameraAction(1));
    actionMap.put("ZOOM_CAMERA_OUT", new ZoomCameraAction(-1));
    actionMap.put("ZOOM_CAMERA_FAST_IN", new ZoomCameraAction(3));
    actionMap.put("ZOOM_CAMERA_FAST_OUT", new ZoomCameraAction(-3));
    for (int i = 1; i <= 9; i++) {
      final int direction = i;
      actionMap.put("STANDARD_VIEW_" + direction, new AbstractAction() {
          public void actionPerformed(ActionEvent ev) {
            controller.viewFromStandardDirection(direction, false);
          }
        });
      actionMap.put("STANDARD_VIEW_HIGHER_" + direction, new AbstractAction() {
          public void actionPerformed(ActionEvent ev) {
            controller.viewFromStandardDirection(direction, true);
          }
        });
    }
    actionMap.put("ZOOM_CAMERA_TO_FIT", new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.zoomCameraToFit();
        }
      });
    actionMap.put(ActionType.MOVE_CAMERA_FORWARD, new MoveCameraAction(6.5f));
    actionMap.put(ActionType.MOVE_CAMERA_FAST_FORWARD, new MoveCameraAction(32.5f));
    actionMap.put(ActionType.MOVE_CAMERA_BACKWARD, new MoveCameraAction(-6.5f));
    actionMap.put(ActionType.MOVE_CAMERA_FAST_BACKWARD, new MoveCameraAction(-32.5f));
    actionMap.put(ActionType.MOVE_CAMERA_LEFT, new MoveCameraSidewaysAction(-2.5f));
    actionMap.put(ActionType.MOVE_CAMERA_FAST_LEFT, new MoveCameraSidewaysAction(-10f));
    actionMap.put(ActionType.MOVE_CAMERA_RIGHT, new MoveCameraSidewaysAction(2.5f));
    actionMap.put(ActionType.MOVE_CAMERA_FAST_RIGHT, new MoveCameraSidewaysAction(10f));
    actionMap.put(ActionType.ELEVATE_CAMERA_DOWN, new ElevateCameraAction(-2.5f));
    actionMap.put(ActionType.ELEVATE_CAMERA_FAST_DOWN, new ElevateCameraAction(-10f));
    actionMap.put(ActionType.ELEVATE_CAMERA_UP, new ElevateCameraAction(2.5f));
    actionMap.put(ActionType.ELEVATE_CAMERA_FAST_UP, new ElevateCameraAction(10f));
    actionMap.put(ActionType.ROTATE_CAMERA_YAW_LEFT, new RotateCameraYawAction(-(float)Math.PI / 60));
    actionMap.put(ActionType.ROTATE_CAMERA_YAW_FAST_LEFT, new RotateCameraYawAction(-(float)Math.PI / 12));
    actionMap.put(ActionType.ROTATE_CAMERA_YAW_RIGHT, new RotateCameraYawAction((float)Math.PI / 60));
    actionMap.put(ActionType.ROTATE_CAMERA_YAW_FAST_RIGHT, new RotateCameraYawAction((float)Math.PI / 12));
    actionMap.put(ActionType.ROTATE_CAMERA_PITCH_UP, new RotateCameraPitchAction(-(float)Math.PI / 120));
    actionMap.put(ActionType.ROTATE_CAMERA_PITCH_FAST_UP, new RotateCameraPitchAction(-(float)Math.PI / 24));
    actionMap.put(ActionType.ROTATE_CAMERA_PITCH_DOWN, new RotateCameraPitchAction((float)Math.PI / 120));
    actionMap.put(ActionType.ROTATE_CAMERA_PITCH_FAST_DOWN, new RotateCameraPitchAction((float)Math.PI / 24));
    actionMap.put(ActionType.ESCAPE, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.escape();
        }
      });
    actionMap.put(ActionType.ACTIVATE_ALIGNMENT, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.setAlignmentActivated(true);
        }
      });
    actionMap.put(ActionType.DEACTIVATE_ALIGNMENT, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.setAlignmentActivated(false);
        }
      });
    actionMap.put(ActionType.TOGGLE_MAGNETISM_ON, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.toggleMagnetism(true);
        }
      });
    actionMap.put(ActionType.TOGGLE_MAGNETISM_OFF, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.toggleMagnetism(false);
        }
      });
    actionMap.put(ActionType.ACTIVATE_DUPLICATION, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.setDuplicationActivated(true);
        }
      });
    actionMap.put(ActionType.DEACTIVATE_DUPLICATION, new AbstractAction() {
        public void actionPerformed(ActionEvent ev) {
          controller.setDuplicationActivated(false);
        }
      });
  }

  @Override
  public void addMouseMotionListener(final MouseMotionListener l) {
    super.addMouseMotionListener(l);
    if (this.component3D != null) {
      this.component3D.addMouseMotionListener(new Component3DMouseMotionListenerProxy(l));
    }
  }

  @Override
  public void removeMouseMotionListener(final MouseMotionListener l) {
    if (this.component3D != null) {
      for (MouseMotionListener listener : this.component3D.getMouseMotionListeners()) {
        if (listener instanceof Component3DMouseMotionListenerProxy
            && ((Component3DMouseMotionListenerProxy)listener).getListener() == l) {
          this.component3D.removeMouseMotionListener(listener);
        }
      }
    }
    super.removeMouseMotionListener(l);
  }

  /**
   * A proxy class which delegates mouse motion events to the listener given at its constructor.
   */
  private class Component3DMouseMotionListenerProxy implements MouseMotionListener {
    private final MouseMotionListener listener;

    private Component3DMouseMotionListenerProxy(MouseMotionListener listener) {
      this.listener = listener;
    }

    public void mouseMoved(MouseEvent ev) {
      dispatch(ev);
    }

    public void mouseDragged(MouseEvent ev) {
      dispatch(ev);
    }

    /**
     * Calls the listener, unless it's the one of a plug-in that threw an exception before.
     */
    private void dispatch(MouseEvent ev) {
      PluginListenerGuard.dispatch(this.listener,
          SwingUtilities.convertMouseEvent(component3D, ev, HomeComponent3D.this), getGuardedViewName());
    }

    public MouseMotionListener getListener() {
      return this.listener;
    }
  }

  @Override
  public void addMouseListener(final MouseListener l) {
    super.addMouseListener(l);
    if (this.component3D != null) {
      this.component3D.addMouseListener(new Component3DMouseListenerProxy(l));
    }
  }

  @Override
  public void removeMouseListener(final MouseListener l) {
    if (this.component3D != null) {
      for (MouseListener listener : this.component3D.getMouseListeners()) {
        if (listener instanceof Component3DMouseListenerProxy
            && ((Component3DMouseListenerProxy)listener).getListener() == l) {
          this.component3D.removeMouseListener(listener);
        }
      }
      this.component3D.removeMouseListener(l);
    }
    super.removeMouseListener(l);
  }

  /**
   * A proxy class which delegates mouse events to the listener given at its constructor.
   */
  private class Component3DMouseListenerProxy implements MouseListener {
    private final MouseListener listener;

    private Component3DMouseListenerProxy(MouseListener listener) {
      this.listener = listener;
    }

    public void mousePressed(MouseEvent ev) {
      dispatch(ev);
    }

    public void mouseClicked(MouseEvent ev) {
      dispatch(ev);
    }

    public void mouseReleased(MouseEvent ev) {
      dispatch(ev);
    }

    public void mouseExited(MouseEvent ev) {
      dispatch(ev);
    }

    public void mouseEntered(MouseEvent ev) {
      dispatch(ev);
    }

    /**
     * Calls the listener, unless it's the one of a plug-in that threw an exception before.
     */
    private void dispatch(MouseEvent ev) {
      PluginListenerGuard.dispatch(this.listener,
          SwingUtilities.convertMouseEvent(component3D, ev, HomeComponent3D.this), getGuardedViewName());
    }

    public MouseListener getListener() {
      return this.listener;
    }
  }

  /**
   * Returns how the view is named in the line logged when the listener of a plug-in fails.
   */
  private String getGuardedViewName() {
    return this.openGLView != null
        ? PluginListenerGuard.OPENGL_VIEW
        : PluginListenerGuard.JAVA_3D_VIEW;
  }

  private Point2d scalePoint(int x, int y) {
    if (OperatingSystem.isJavaVersionGreaterOrEqual("1.9")) {
      try {
        // Dirty hack that scales mouse coordinates with xcale and yscale private fields of Canvas3D
        Field xscaleField = Canvas3D.class.getDeclaredField("xscale");
        xscaleField.setAccessible(true);
        double xscale = (Double)(xscaleField.get(this.component3D));
        Field yscaleField = Canvas3D.class.getDeclaredField("yscale");
        yscaleField.setAccessible(true);
        double yscale = (Double)(yscaleField.get(this.component3D));
        return new Point2d(x * xscale, y * yscale);
      } catch (Exception ex) {
      }
    }
    return new Point2d(x, y);
  }

  /**
   * What is told of the items clicked during a virtual visit.
   */
  public interface ItemClickListener {
    /**
     * An item of the home was clicked once with the left button, the camera being the one of the visitor.
     */
    public void itemClicked(Selectable item);
  }

  private ItemClickListener itemClickListener;

  /**
   * Sets the listener told of the items clicked during a virtual visit, as the switches that turn
   * their lights on, or <code>null</code>.
   */
  public void setItemClickListener(ItemClickListener itemClickListener) {
    this.itemClickListener = itemClickListener;
  }

  /**
   * Returns the closest {@link Selectable} object at component coordinates (x, y),
   * or <code>null</code> if not found.
   * @deprecated Use rather {@linkplain getClosestSelectableItemAt}.
   */
  public Selectable getClosestItemAt(int x, int y) {
    return getClosestSelectableItemAt(x, y);
  }

  /**
   * Returns the closest {@link Selectable} object at component coordinates (x, y),
   * or <code>null</code> if not found.
   */
  public Selectable getClosestSelectableItemAt(int x, int y) {
    Selectable item = getClosestPickedItemAt(x, y);
    if (item instanceof HomePieceOfFurniture && HomeSystems.isRun((HomePieceOfFurniture)item)) {
      return item;
    }
    // A cable is a thread on the screen: it is picked a few pixels around it too
    for (int i = 0; i < 4; i++) {
      Selectable neighbor = getClosestPickedItemAt(x + (i == 0 ? -RUN_PICK_PIXELS / 2 : i == 1 ? RUN_PICK_PIXELS / 2 : 0),
          y + (i == 2 ? -RUN_PICK_PIXELS / 2 : i == 3 ? RUN_PICK_PIXELS / 2 : 0));
      if (neighbor instanceof HomePieceOfFurniture && HomeSystems.isRun((HomePieceOfFurniture)neighbor)) {
        return neighbor;
      }
    }
    if (item == null || item instanceof Wall && this.home.getEnvironment().getWallsAlpha() > 0) {
      // Where nothing hides it, or behind a wall seen through: the run the closest to the pointer
      double [] ray = getPickRay(x, y);
      if (ray != null) {
        double tolerance = RUN_PICK_PIXELS * 2 * Math.tan(this.home.getCamera().getFieldOfView() / 2) / Math.max(1, getWidth());
        HomePieceOfFurniture run = HomeSystems.getRunOnRay(this.home, new double [] {ray [0], ray [1], ray [2]},
            new double [] {ray [3], ray [4], ray [5]}, tolerance, Double.POSITIVE_INFINITY);
        if (run != null) {
          return run;
        }
      }
    }
    return item;
  }

  /** How far in pixels from a run a click still picks it. */
  private static final int RUN_PICK_PIXELS = 8;

  /**
   * Returns the ray that goes from the eye through a point of this component as {x, y, height} of its
   * origin and of its direction, x and y as in the plan, or <code>null</code>.
   */
  private double [] getPickRay(int x, int y) {
    if (this.openGLView != null) {
      Point canvasPoint = SwingUtilities.convertPoint(this, x, y, this.component3D);
      double [] ray = this.openGLView.getPixelRay(canvasPoint.x, canvasPoint.y);
      return ray != null ? new double [] {ray [0], ray [2], ray [1], ray [3], ray [5], ray [4]} : null;
    } else if (this.component3D == null) {
      return null;
    }
    Point3d point = convertPixelLocationToVirtualWorldPoint(x, y);
    Camera camera = this.home.getCamera();
    double [] direction = {point.getX() - camera.getX(), point.getZ() - camera.getY(), point.getY() - camera.getZ()};
    if (Math.abs(direction [0]) + Math.abs(direction [1]) + Math.abs(direction [2]) < 1E-9) {
      return null;
    }
    return new double [] {camera.getX(), camera.getY(), camera.getZ(), direction [0], direction [1], direction [2]};
  }

  private Selectable getClosestPickedItemAt(int x, int y) {
    if (this.openGLView != null) {
      Point canvasPoint = SwingUtilities.convertPoint(this, x, y, this.component3D);
      Node pickedNode = this.openGLView.pickObject(canvasPoint.x, canvasPoint.y);
      if (pickedNode != null) {
        for (Map.Entry<Selectable, Object3DBranch> entry : this.homeObjects.entrySet()) {
          if (entry.getValue() == pickedNode) {
            return entry.getKey();
          }
        }
      }
      return null;
    }
    if (this.component3D != null) {
      Canvas3D canvas3D = getCanvas3D();
      PickCanvas pickCanvas = new PickCanvas(canvas3D, this.onscreenUniverse.getLocale());
      pickCanvas.setMode(PickCanvas.GEOMETRY);
      Point2d point = scalePoint(x, y);
      Point canvasPoint = SwingUtilities.convertPoint(this, (int)Math.round(point.getX()), (int)Math.round(point.getY()), this.component3D);
      pickCanvas.setShapeLocation(canvasPoint.x, canvasPoint.y);
      PickResult result = pickCanvas.pickClosest();
      if (result != null) {
        Node pickedNode = result.getNode(PickResult.SHAPE3D);
        while (!this.homeObjects.containsValue(pickedNode)
               && pickedNode.getParent() != null) {
          pickedNode = pickedNode.getParent();
        }
        if (pickedNode != null) {
          for (Map.Entry<Selectable, Object3DBranch> entry : this.homeObjects.entrySet()) {
            if (entry.getValue() == pickedNode) {
              return entry.getKey();
            }
          }
        }
      }
    }
    return null;
  }

  /**
   * Returns the 3D point matching the point (x, y) in component coordinates space.
   */
  private Point3d convertPixelLocationToVirtualWorldPoint(int x, int y) {
    if (this.openGLView != null) {
      Point canvasPoint = SwingUtilities.convertPoint(this, x, y, this.component3D);
      double [] ray = this.openGLView.getPixelRay(canvasPoint.x, canvasPoint.y);
      if (ray != null) {
        return new Point3d(ray [0], ray [1], ray [2]);
      } else {
        Camera camera = this.home.getCamera();
        return new Point3d(camera.getX(), camera.getZ(), camera.getY());
      }
    }
    Canvas3D canvas3D = getCanvas3D();
    Transform3D transform = new Transform3D();
    canvas3D.getImagePlateToVworld(transform);
    Point2d point = scalePoint(x, y);
    Point3d point3D = new Point3d();
    canvas3D.getPixelLocationInImagePlate(point, point3D);
    transform.transform(point3D);
    return point3D;
  }

  /**
   * Returns the 3D point matching the point (x, y) in component coordinates space.
   */
  public float [] convertPixelLocationToVirtualWorld(int x, int y) {
    Point3d point = convertPixelLocationToVirtualWorldPoint(x, y);
    return new float [] {(float)point.getX(), (float)point.getZ(), (float)point.getY()};
  }

  /**
   * Returns the coordinates intersecting the floor of the selected level in the direction
   * joining camera location and component coordinates (x, y).
   */
  public float [] getVirtualWorldPointAt(int x, int y, float elevation) {
    Point3d point = convertPixelLocationToVirtualWorldPoint(x, y);
    Camera camera = this.home.getCamera();
    Point3d eye = new Point3d(camera.getX(), camera.getZ(), camera.getY());
    Vector3d eyePointDirection = new Vector3d(point);
    eyePointDirection.sub(eye);
    // If direction points to the sky, negate it to point to the ground
    if (eyePointDirection.y > 0) {
      eyePointDirection.y = -eyePointDirection.y;
    }

    // Compute coordinates of the intersection point between the line joining
    // eye and the given point with the plan y = elevation
    // Parametric equation of the line
    // x = point.x + t . direction.x
    // y = point.y + t . direction.y
    // z = point.z + t . direction.z
    float t = (float)((elevation - point.y) / eyePointDirection.y);
    float xFloor = (float)(point.x + t * eyePointDirection.x);
    float zFloor = (float)(point.z + t * eyePointDirection.z);
    return new float [] {xFloor, zFloor, elevation};
  }

  /**
   * Returns a new scene tree root.
   */
  private BranchGroup createSceneTree(boolean displayShadowOnFloor,
                                      boolean listenToHomeUpdates,
                                      boolean waitForLoading) {
    BranchGroup root = new BranchGroup();
    // Build scene tree
    root.addChild(createHomeTree(displayShadowOnFloor, listenToHomeUpdates, waitForLoading));
    Node backgroundNode = createBackgroundNode(listenToHomeUpdates, waitForLoading);
    root.addChild(backgroundNode);
    Node groundNode;
    if (this.projection == Projection.PERSPECTIVE) {
      groundNode = createGroundNode(-0.5E7f, -0.5E7f, 1E7f, 1E7f, listenToHomeUpdates, waitForLoading);
      root.addChild(groundNode);
    } else {
      groundNode = null;
      this.groundChangeListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            // Dummy listener
          }
        };
    }

    this.sceneLights = createLights(groundNode, listenToHomeUpdates);
    for (Light light : this.sceneLights) {
      root.addChild(light);
    }

    return root;
  }

  /**
   * Returns a new background node.
   */
  private Node createBackgroundNode(boolean listenToHomeUpdates, final boolean waitForLoading) {
    if (this.projection == Projection.SIDE_VIEW) {
      final Background background = new Background();
      background.setApplicationBounds(new BoundingBox(
          new Point3d(-1E7, -1E7, -1E7),
          new Point3d(1E7, 1E7, 1E7)));
      background.setColor(new Color3f(1, 1, 1));
      return background;
    } else {
      final Appearance skyBackgroundAppearance = new Appearance();
      ColoringAttributes skyBackgroundColoringAttributes = new ColoringAttributes();
      skyBackgroundAppearance.setColoringAttributes(skyBackgroundColoringAttributes);
      TextureAttributes skyBackgroundTextureAttributes = new TextureAttributes();
      skyBackgroundAppearance.setTextureAttributes(skyBackgroundTextureAttributes);
      // Allow sky color and texture to change
      Object3DBranch.setCapabilityInfrequent(skyBackgroundAppearance, Appearance.ALLOW_TEXTURE_WRITE);
      skyBackgroundAppearance.setCapability(Appearance.ALLOW_COLORING_ATTRIBUTES_READ);
      Object3DBranch.setCapabilityInfrequent(skyBackgroundColoringAttributes, ColoringAttributes.ALLOW_COLOR_WRITE);
      skyBackgroundAppearance.setCapability(Appearance.ALLOW_TEXTURE_ATTRIBUTES_READ);
      Object3DBranch.setCapabilityInfrequent(skyBackgroundTextureAttributes, TextureAttributes.ALLOW_TRANSFORM_WRITE);

      Geometry topHalfSphereGeometry = createHalfSphereGeometry(true);
      final Shape3D topHalfSphere = new Shape3D(topHalfSphereGeometry, skyBackgroundAppearance);
      BranchGroup backgroundBranch = new BranchGroup();
      backgroundBranch.addChild(topHalfSphere);

      final Appearance bottomAppearance = new Appearance();
      final RenderingAttributes bottomRenderingAttributes = new RenderingAttributes();
      bottomRenderingAttributes.setVisible(false);
      bottomAppearance.setRenderingAttributes(bottomRenderingAttributes);
      Object3DBranch.setCapabilityInfrequent(bottomRenderingAttributes, RenderingAttributes.ALLOW_VISIBLE_WRITE);
      Shape3D bottomHalfSphere = new Shape3D(createHalfSphereGeometry(false), bottomAppearance);
      backgroundBranch.addChild(bottomHalfSphere);

      // Add two planes at ground level to complete landscape at the horizon when camera is above horizon
      // (one at y = -0.01 to fill the horizon and a lower one to fill the lower part of the scene)
      final Appearance groundBackgroundAppearance = new Appearance();
      TextureAttributes groundBackgroundTextureAttributes = new TextureAttributes();
      groundBackgroundTextureAttributes.setTextureMode(TextureAttributes.MODULATE);
      groundBackgroundAppearance.setTextureAttributes(groundBackgroundTextureAttributes);
      groundBackgroundAppearance.setTexCoordGeneration(
          new TexCoordGeneration(TexCoordGeneration.OBJECT_LINEAR, TexCoordGeneration.TEXTURE_COORDINATE_2,
              new Vector4f(1E5f, 0, 0, 0), new Vector4f(0, 0, 1E5f, 0)));
      final RenderingAttributes groundRenderingAttributes = new RenderingAttributes();
      groundBackgroundAppearance.setRenderingAttributes(groundRenderingAttributes);
      // Allow ground color and texture to change
      Object3DBranch.setCapabilityInfrequent(groundBackgroundAppearance, Appearance.ALLOW_TEXTURE_WRITE);
      Object3DBranch.setCapabilityInfrequent(groundBackgroundAppearance, Appearance.ALLOW_MATERIAL_WRITE);
      Object3DBranch.setCapabilityInfrequent(groundRenderingAttributes, RenderingAttributes.ALLOW_VISIBLE_WRITE);

      GeometryInfo geometryInfo = new GeometryInfo (GeometryInfo.QUAD_ARRAY);
      geometryInfo.setCoordinates(new Point3f [] {
            new Point3f(-1f, -0.01f, -1f),
            new Point3f(-1f, -0.01f, 1f),
            new Point3f(1f, -0.01f, 1f),
            new Point3f(1f, -0.01f, -1f),
            new Point3f(-1f, -0.1f, -1f),
            new Point3f(-1f, -0.1f, 1f),
            new Point3f(1f, -0.1f, 1f),
            new Point3f(1f, -0.1f, -1f)});
      geometryInfo.setCoordinateIndices(new int [] {0, 1, 2, 3, 4, 5, 6, 7});
      geometryInfo.setNormals(new Vector3f [] {new Vector3f(0, 1, 0)});
      geometryInfo.setNormalIndices(new int [] {0, 0, 0, 0, 0, 0, 0, 0});
      Shape3D groundBackground = new Shape3D(geometryInfo.getIndexedGeometryArray(), groundBackgroundAppearance);
      backgroundBranch.addChild(groundBackground);

      // Add its own lights to background to ensure they have an effect
      for (Light light : createBackgroundLights(listenToHomeUpdates)) {
        backgroundBranch.addChild(light);
      }

      final Background background = new Background(backgroundBranch);
      updateBackgroundColorAndTexture(skyBackgroundAppearance, groundBackgroundAppearance, this.home, waitForLoading);
      background.setApplicationBounds(new BoundingBox(
          new Point3d(-1E7, -1E7, -1E7),
          new Point3d(1E7, 1E7, 1E7)));

      if (listenToHomeUpdates) {
        // Add a listener on sky color and texture properties change
        this.backgroundChangeListener = new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              updateBackgroundColorAndTexture(skyBackgroundAppearance, groundBackgroundAppearance, home, waitForLoading);
            }
          };
        this.home.getEnvironment().addPropertyChangeListener(
            HomeEnvironment.Property.SKY_COLOR, this.backgroundChangeListener);
        this.home.getEnvironment().addPropertyChangeListener(
            HomeEnvironment.Property.SKY_TEXTURE, this.backgroundChangeListener);
        this.home.getEnvironment().addPropertyChangeListener(
            HomeEnvironment.Property.GROUND_COLOR, this.backgroundChangeListener);
        this.home.getEnvironment().addPropertyChangeListener(
            HomeEnvironment.Property.GROUND_TEXTURE, this.backgroundChangeListener);
        // Make groundBackground invisible and bottom half sphere visible if camera is below the ground
        this.elevationChangeListener = new PropertyChangeListener() {
            public void propertyChange(PropertyChangeEvent ev) {
              if (ev.getSource() == home) {
                // Move listener to the new camera
                ((Camera)ev.getOldValue()).removePropertyChangeListener(this);
                home.getCamera().addPropertyChangeListener(this);
              }
              if (ev.getSource() == home
                  || Camera.Property.Z.name().equals(ev.getPropertyName())) {
                groundRenderingAttributes.setVisible(home.getCamera().getZ() >= 0);
                bottomRenderingAttributes.setVisible(home.getCamera().getZ() < 0);
              }
            }
          };
        this.home.getCamera().addPropertyChangeListener(this.elevationChangeListener);
        this.home.addPropertyChangeListener(Home.Property.CAMERA, this.elevationChangeListener);
      }
      return background;
    }
  }

  /**
   * Returns a half sphere oriented inward and with texture ordinates
   * that spread along an hemisphere.
   */
  private Geometry createHalfSphereGeometry(boolean top) {
    final int divisionCount = 48;
    Point3f [] coords = new Point3f [divisionCount * divisionCount];
    TexCoord2f [] textureCoords = top ? new TexCoord2f [divisionCount * divisionCount] : null;
    Color3f [] colors = top ? null : new Color3f [divisionCount * divisionCount];
    for (int i = 0, k = 0; i < divisionCount; i++) {
      double alpha = i * 2 * Math.PI / divisionCount;
      float cosAlpha = (float)Math.cos(alpha);
      float sinAlpha = (float)Math.sin(alpha);
      double nextAlpha = (i  + 1) * 2 * Math.PI / divisionCount;
      float cosNextAlpha = (float)Math.cos(nextAlpha);
      float sinNextAlpha = (float)Math.sin(nextAlpha);
      for (int j = 0, max = divisionCount / 4; j < max; j++) {
        double beta = 2 * j * Math.PI / divisionCount;
        float cosBeta = (float)Math.cos(beta);
        float sinBeta = (float)Math.sin(beta);
        // Correct the bottom of the hemisphere to avoid seeing a bottom hemisphere at the horizon
        float y = j != 0 ? (top ? sinBeta : -sinBeta) : -0.01f;
        double nextBeta = 2 * (j + 1) * Math.PI / divisionCount;
        if (!top) {
          nextBeta = -nextBeta;
        }
        float cosNextBeta = (float)Math.cos(nextBeta);
        float sinNextBeta = (float)Math.sin(nextBeta);
        if (top) {
          coords [k] = new Point3f(cosAlpha * cosBeta, y, sinAlpha * cosBeta);
          textureCoords [k++] = new TexCoord2f((float)i / divisionCount, (float)j / max);

          coords [k] = new Point3f(cosNextAlpha * cosBeta, y, sinNextAlpha * cosBeta);
          textureCoords [k++] = new TexCoord2f((float)(i + 1) / divisionCount, (float)j / max);

          coords [k] = new Point3f(cosNextAlpha * cosNextBeta, sinNextBeta, sinNextAlpha * cosNextBeta);
          textureCoords [k++] = new TexCoord2f((float)(i + 1) / divisionCount, (float)(j + 1) / max);

          coords [k] = new Point3f(cosAlpha * cosNextBeta, sinNextBeta, sinAlpha * cosNextBeta);
          textureCoords [k++] = new TexCoord2f((float)i / divisionCount, (float)(j + 1) / max);
        } else {
          coords [k] = new Point3f(cosAlpha * cosBeta, y, sinAlpha * cosBeta);
          float color1 = .9f + y * .5f;
          colors [k++] = new Color3f(color1, color1, color1);

          coords [k] = new Point3f(cosAlpha * cosNextBeta, sinNextBeta, sinAlpha * cosNextBeta);
          float color2 = .9f + sinNextBeta * .5f;
          colors [k++] = new Color3f(color2, color2, color2);

          coords [k] = new Point3f(cosNextAlpha * cosNextBeta, sinNextBeta, sinNextAlpha * cosNextBeta);
          colors [k++] = new Color3f(color2, color2, color2);

          coords [k] = new Point3f(cosNextAlpha * cosBeta, y, sinNextAlpha * cosBeta);
          colors [k++] = new Color3f(color1, color1, color1);
        }
      }
    }

    GeometryInfo geometryInfo = new GeometryInfo(GeometryInfo.QUAD_ARRAY);
    geometryInfo.setCoordinates(coords);
    if (textureCoords != null) {
      geometryInfo.setTextureCoordinateParams(1, 2);
      geometryInfo.setTextureCoordinates(0, textureCoords);
    }
    if (colors != null) {
      geometryInfo.setColors(colors);
    }
    geometryInfo.indexify();
    geometryInfo.compact();
    Geometry halfSphereGeometry = geometryInfo.getIndexedGeometryArray();
    return halfSphereGeometry;
  }

  /**
   * Updates <code>backgroundAppearance</code> color and texture from <code>home</code> sky color and texture.
   */
  private void updateBackgroundColorAndTexture(final Appearance skyBackgroundAppearance,
                                               final Appearance groundBackgroundAppearance,
                                               Home home,
                                               boolean waitForLoading) {
    Color3f skyColor = new Color3f(new Color(home.getEnvironment().getSkyColor()));
    skyBackgroundAppearance.getColoringAttributes().setColor(skyColor);
    HomeTexture skyTexture = home.getEnvironment().getSkyTexture();
    if (skyTexture != null) {
      final Transform3D transform = new Transform3D();
      transform.setTranslation(new Vector3f(-skyTexture.getXOffset(), 0, 0));
      TextureManager textureManager = TextureManager.getInstance();
      if (waitForLoading) {
        // Don't share the background texture otherwise if might not be rendered correctly
        skyBackgroundAppearance.setTexture(textureManager.loadTexture(skyTexture.getImage()));
        skyBackgroundAppearance.getTextureAttributes().setTextureTransform(transform);
      } else {
        textureManager.loadTexture(skyTexture.getImage(), waitForLoading,
            new TextureManager.TextureObserver() {
                public void textureUpdated(Texture texture) {
                  // Use a copy of the texture in case it's used in an other universe
                  skyBackgroundAppearance.setTexture((Texture)texture.cloneNodeComponent(false));
                  skyBackgroundAppearance.getTextureAttributes().setTextureTransform(transform);
                }
              });
      }
    } else {
      skyBackgroundAppearance.setTexture(null);
    }

    HomeTexture groundTexture = home.getEnvironment().getGroundTexture();
    if (groundTexture != null) {
      groundBackgroundAppearance.setMaterial(new Material(
          new Color3f(1, 1, 1), new Color3f(), new Color3f(1, 1, 1), new Color3f(0, 0, 0), 1));
      TextureManager textureManager = TextureManager.getInstance();
      if (waitForLoading) {
        groundBackgroundAppearance.setTexture(textureManager.loadTexture(groundTexture.getImage()));
      } else {
        textureManager.loadTexture(groundTexture.getImage(), waitForLoading,
            new TextureManager.TextureObserver() {
                public void textureUpdated(Texture texture) {
                  // Use a copy of the texture in case it's used in an other universe
                  groundBackgroundAppearance.setTexture((Texture)texture.cloneNodeComponent(false));
                }
              });
      }
    } else {
      int groundColor = home.getEnvironment().getGroundColor();
      Color3f color = new Color3f(((groundColor >>> 16) & 0xFF) / 255.f,
                                  ((groundColor >>> 8) & 0xFF) / 255.f,
                                   (groundColor & 0xFF) / 255.f);
      groundBackgroundAppearance.setMaterial(new Material(color, new Color3f(), color, new Color3f(0, 0, 0), 1));
      groundBackgroundAppearance.setTexture(null);
    }

    clearPrintedImageCache();
  }

  /**
   * Returns a new ground node.
   */
  private Node createGroundNode(final float groundOriginX,
                                final float groundOriginY,
                                final float groundWidth,
                                final float groundDepth,
                                boolean listenToHomeUpdates,
                                boolean waitForLoading) {
    final Ground3D ground3D = new Ground3D(this.home, this.preferences, this,
        groundOriginX, groundOriginY, groundWidth, groundDepth, waitForLoading);
    Transform3D translation = new Transform3D();
    translation.setTranslation(new Vector3f(0, -0.2f, 0));
    TransformGroup transformGroup = new TransformGroup(translation);
    transformGroup.addChild(ground3D);

    if (listenToHomeUpdates) {
      // Add a listener on ground color and texture properties change
      this.groundChangeListener = new PropertyChangeListener() {
          private Runnable updater;
          public void propertyChange(PropertyChangeEvent ev) {
            if (this.updater == null) {
              // Group updates
              EventQueue.invokeLater(this.updater = new Runnable () {
                public void run() {
                  ground3D.update();
                  updater = null;
                }
              });
            }
            clearPrintedImageCache();
          }
        };
      HomeEnvironment homeEnvironment = this.home.getEnvironment();
      homeEnvironment.addPropertyChangeListener(
          HomeEnvironment.Property.GROUND_COLOR, this.groundChangeListener);
      homeEnvironment.addPropertyChangeListener(
          HomeEnvironment.Property.GROUND_TEXTURE, this.groundChangeListener);
      homeEnvironment.addPropertyChangeListener(
          HomeEnvironment.Property.BACKGROUND_IMAGE_VISIBLE_ON_GROUND_3D, this.groundChangeListener);
      this.home.addPropertyChangeListener(Home.Property.BACKGROUND_IMAGE, this.groundChangeListener);
    }

    return transformGroup;
  }

  /**
   * Returns the lights used for the background.
   */
  private Light [] createBackgroundLights(boolean listenToHomeUpdates) {
    final Light [] lights = {
        // Use just one direct light for background because only one horizontal plane is under light
        new DirectionalLight(new Color3f(1.435f, 1.435f, 1.435f), new Vector3f(0f, -1f, 0f)),
        new AmbientLight(new Color3f(0.2f, 0.2f, 0.2f))};
    for (int i = 0; i < lights.length - 1; i++) {
      // Allow directional lights color and influencing bounds to change
      lights [i].setCapability(DirectionalLight.ALLOW_COLOR_WRITE);
      // Store default color in user data
      Color3f defaultColor = new Color3f();
      lights [i].getColor(defaultColor);
      lights [i].setUserData(defaultColor);
      updateLightColor(lights [i]);
    }

    final Bounds defaultInfluencingBounds = new BoundingSphere(new Point3d(), 2);
    for (Light light : lights) {
      light.setInfluencingBounds(defaultInfluencingBounds);
    }

    if (listenToHomeUpdates) {
      // Add a listener on light color property change to home
      this.backgroundLightColorListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            updateLightColor(lights [0]);
          }
        };
      this.home.getEnvironment().addPropertyChangeListener(
          HomeEnvironment.Property.LIGHT_COLOR, this.backgroundLightColorListener);
    }

    return lights;
  }

  /**
   * Returns the lights of the scene.
   */
  private Light [] createLights(final Node groundNode, boolean listenToHomeUpdates) {
    final Light [] lights = {
        new SunLight(new Color3f(1, 1, 1), new Vector3f(1.5f, -0.8f, -1)),
        new DirectionalLight(new Color3f(1, 1, 1), new Vector3f(-1.5f, -0.8f, -1)),
        new DirectionalLight(new Color3f(1, 1, 1), new Vector3f(0, -0.8f, 1)),
        new DirectionalLight(new Color3f(0.7f, 0.7f, 0.7f), new Vector3f(0, 1f, 0)),
        new AmbientLight(new Color3f(0.2f, 0.2f, 0.2f))};
    for (int i = 0; i < lights.length - 1; i++) {
      // Allow directional lights color and influencing bounds to change
      lights [i].setCapability(DirectionalLight.ALLOW_COLOR_WRITE);
      lights [i].setCapability(DirectionalLight.ALLOW_SCOPE_WRITE);
      lights [i].setCapability(DirectionalLight.ALLOW_DIRECTION_WRITE);
      // Store default color in user data
      Color3f defaultColor = new Color3f();
      lights [i].getColor(defaultColor);
      lights [i].setUserData(defaultColor);
      updateLightColor(lights [i]);
    }

    final Bounds defaultInfluencingBounds = new BoundingSphere(new Point3d(), 1E7);
    for (Light light : lights) {
      light.setInfluencingBounds(defaultInfluencingBounds);
    }

    // The first light is the sun at the date and time of the camera, if the home asks for it
    final Runnable sunUpdater = new Runnable() {
        public void run() {
          float [] sun = HomeComponent3D.getSunDirection(home);
          float [][] directions = {{1.5f, -0.8f, -1}, {-1.5f, -0.8f, -1}, {0, -0.8f, 1}};
          float [] intensities = {1, 1, 1};
          SunLight sunLight = (SunLight)lights [0];
          sunLight.setSun(sun != null && sun [1] > 0.005f);
          sunLight.setFalseColorsMaximum(getFalseColorsMaximum(home));
          if (sun != null) {
            SunPosition sunPosition = getSunPosition(home);
            sunLight.setIlluminance((float)sunPosition.getDirectNormalIlluminance(),
                (float)sunPosition.getDiffuseHorizontalIlluminance());
            if (sun [1] > 0.005f) {
              // By day: the sun, and two weaker lights from the other sides
              // which keep what is in the shadow readable, the more as the sun is low
              directions [0] = new float [] {-sun [0], -sun [1], -sun [2]};
              double horizontalLength = Math.max(1E-4, Math.sqrt(sun [0] * sun [0] + sun [2] * sun [2]));
              double x = sun [0] / horizontalLength;
              double z = sun [2] / horizontalLength;
              double cos = -0.5;
              double sin = Math.sqrt(3) / 2;
              directions [1] = new float [] {(float)-(x * cos - z * sin), -1, (float)-(x * sin + z * cos)};
              directions [2] = new float [] {(float)-(x * cos + z * sin), -1, (float)-(-x * sin + z * cos)};
              float height = Math.min(1, sun [1] * 3);
              float fill = 0.9f - 0.35f * height;
              intensities = new float [] {0.6f + 0.5f * height, fill, fill};
            } else {
              intensities = new float [] {0.3f, 0.3f, 0.3f};
            }
          }
          for (int i = 0; i < 3; i++) {
            ((DirectionalLight)lights [i]).setDirection(new Vector3f(directions [i][0], directions [i][1], directions [i][2]));
            lights [i].setUserData(new Color3f(intensities [i], intensities [i], intensities [i]));
            updateLightColor(lights [i]);
          }
          if (openGLView != null) {
            openGLView.repaint();
          }
        }
      };
    if (getSunDirection(this.home) != null) {
      sunUpdater.run();
    }

    if (listenToHomeUpdates) {
      this.sunListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            if (ev.getSource() instanceof Camera
                && !Camera.Property.TIME.name().equals(ev.getPropertyName())) {
              return;
            }
            if (Home.Property.CAMERA.name().equals(ev.getPropertyName())
                && getSunDirection(home) == null) {
              return;
            }
            sunUpdater.run();
          }
        };
      this.home.addPropertyChangeListener(SUN_FOLLOWS_TIME_PROPERTY, this.sunListener);
      this.home.addPropertyChangeListener(SUN_FALSE_COLORS_PROPERTY, this.sunListener);
      this.home.addPropertyChangeListener(Home.Property.CAMERA, this.sunListener);
      this.home.getCompass().addPropertyChangeListener(this.sunListener);
      this.home.getTopCamera().addPropertyChangeListener(this.sunListener);
      this.home.getObserverCamera().addPropertyChangeListener(this.sunListener);

      // Add a listener on light color property change to home
      this.lightColorListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            for (int i = 0; i < lights.length - 1; i++) {
              updateLightColor(lights [i]);
            }
            updateObjects(getHomeObjects(HomeLight.class));
          }
        };
      this.home.getEnvironment().addPropertyChangeListener(
          HomeEnvironment.Property.LIGHT_COLOR, this.lightColorListener);

      // Add a listener on subpart size property change to home
      this.subpartSizeListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            if (ev != null) {
              // Update 3D objects if not at initialization
              Collection<Selectable> homeItems = new ArrayList<Selectable>(home.getWalls());
              homeItems.addAll(home.getRooms());
              homeItems.addAll(getHomeObjects(HomeLight.class));
              updateObjects(homeItems);
              clearPrintedImageCache();
            }

            // Update default lights scope
            List<Group> scope = null;
            if (home.getEnvironment().getSubpartSizeUnderLight() > 0) {
              Area lightScopeOutsideWallsArea = getLightScopeOutsideWallsArea();
              scope = new ArrayList<Group>();
              for (Wall wall : home.getWalls()) {
                Object3DBranch wall3D = homeObjects.get(wall);
                if (wall3D instanceof Wall3D) {
                  // Add left and/or right side of the wall to scope
                  float [][] points = wall.getPoints();
                  if (!lightScopeOutsideWallsArea.contains(points [0][0], points [0][1])) {
                    scope.add((Group)wall3D.getChild(1));
                  }
                  if (!lightScopeOutsideWallsArea.contains(points [points.length - 1][0], points [points.length - 1][1])) {
                    scope.add((Group)wall3D.getChild(4));
                  }
                }
                // Add wall top and bottom groups to scope
                scope.add((Group)wall3D.getChild(0));
                scope.add((Group)wall3D.getChild(2));
                scope.add((Group)wall3D.getChild(3));
                scope.add((Group)wall3D.getChild(5));
              }
              List<Selectable> otherItems = new ArrayList<Selectable>(home.getRooms());
              otherItems.addAll(getHomeObjects(HomePieceOfFurniture.class));
              for (Selectable item : otherItems) {
                // Add item to scope if one of its points don't belong to lightScopeWallsArea
                for (float [] point : item.getPoints()) {
                  if (!lightScopeOutsideWallsArea.contains(point [0], point [1])) {
                    Group object3D = homeObjects.get(item);
                    if (object3D instanceof HomePieceOfFurniture3D) {
                      // Add the direct parent of the shape that will be added once loaded
                      // otherwise scope won't be updated automatically
                      object3D = (Group)object3D.getChild(0);
                    }
                    scope.add(object3D);
                    break;
                  }
                }
              }
            } else {
              lightScopeOutsideWallsAreaCache = null;
            }

            for (Light light : lights) {
              if (light instanceof DirectionalLight) {
                light.removeAllScopes();
                if (scope != null) {
                  light.addScope((Group)groundNode);
                  for (Group group : scope) {
                    light.addScope(group);
                  }
                }
              }
            }
          }
        };

      this.home.getEnvironment().addPropertyChangeListener(
          HomeEnvironment.Property.SUBPART_SIZE_UNDER_LIGHT, this.subpartSizeListener);
      this.subpartSizeListener.propertyChange(null);
    }

    return lights;
  }

  /**
   * Returns the home objects displayed by this component of the given class.
   */
  private <T> List<T> getHomeObjects(Class<T> objectClass) {
    return Home.getSubList(new ArrayList<Selectable>(homeObjects.keySet()), objectClass);
  }

  /**
   * Updates<code>light</code> color from <code>home</code> light color.
   */
  private void updateLightColor(Light light) {
    Color3f defaultColor = (Color3f)light.getUserData();
    int lightColor = this.home.getEnvironment().getLightColor();
    light.setColor(new Color3f(((lightColor >>> 16) & 0xFF) / 255f * defaultColor.x,
                                ((lightColor >>> 8) & 0xFF) / 255f * defaultColor.y,
                                        (lightColor & 0xFF) / 255f * defaultColor.z));
    clearPrintedImageCache();
  }

  /**
   * Returns walls area used for light scope outside.
   */
  private Area getLightScopeOutsideWallsArea() {
    if (this.lightScopeOutsideWallsAreaCache == null) {
      // Compute a smaller area surrounding all walls at all levels
      Area wallsPath = new Area();
      for (Wall wall : this.home.getWalls()) {
        Wall thinnerWall = wall.clone();
        thinnerWall.setThickness(Math.max(thinnerWall.getThickness() - 0.1f, 0.08f));
        wallsPath.add(new Area(getShape(thinnerWall.getPoints())));
      }
      Area lightScopeOutsideWallsArea = new Area();
      List<float []> points = new ArrayList<float[]>();
      for (PathIterator it = wallsPath.getPathIterator(null, 1); !it.isDone(); it.next()) {
        float [] point = new float[2];
        switch (it.currentSegment(point)) {
          case PathIterator.SEG_MOVETO :
          case PathIterator.SEG_LINETO :
            points.add(point);
            break;
          case PathIterator.SEG_CLOSE :
            if (points.size() > 2) {
              float [][] pointsArray = points.toArray(new float [points.size()][]);
              if (new Room(pointsArray).isClockwise()) {
                lightScopeOutsideWallsArea.add(new Area(getShape(pointsArray)));
              }
            }
            points.clear();
            break;
        }
      }
      this.lightScopeOutsideWallsAreaCache = lightScopeOutsideWallsArea;
    }
    return this.lightScopeOutsideWallsAreaCache;
  }

  /**
   * Returns a <code>home</code> new tree node, with branches for each wall
   * and piece of furniture of <code>home</code>.
   */
  private Node createHomeTree(boolean displayShadowOnFloor,
                              boolean listenToHomeUpdates,
                              boolean waitForLoading) {
    Group homeRoot = createHomeRoot();
    // Add walls, pieces, rooms, polylines, dimension lines and labels already available
    for (Label label : this.home.getLabels()) {
      addObject(homeRoot, label, listenToHomeUpdates, waitForLoading);
    }
    for (DimensionLine dimensionLine : this.home.getDimensionLines()) {
      addObject(homeRoot, dimensionLine, listenToHomeUpdates, waitForLoading);
    }
    for (Polyline polyline : this.home.getPolylines()) {
      addObject(homeRoot, polyline, listenToHomeUpdates, waitForLoading);
    }
    for (Room room : this.home.getRooms()) {
      addObject(homeRoot, room, listenToHomeUpdates, waitForLoading);
    }
    for (Wall wall : this.home.getWalls()) {
      addObject(homeRoot, wall, listenToHomeUpdates, waitForLoading);
    }
    if (waitForLoading
        && !"false".equalsIgnoreCase(System.getProperty("com.eteks.sweethome3d.j3d.preloadModels"))) {
      // When pieces are loaded synchronously (e.g. for off-screen image creation),
      // pre-load their distinct models in parallel so the loop below hits the model
      // cache instead of parsing each model one after the other on this thread.
      // Set com.eteks.sweethome3d.j3d.preloadModels=false to disable this fast path.
      Set<Content> modelContents = new HashSet<Content>();
      for (HomePieceOfFurniture piece : this.home.getFurniture()) {
        collectModelContents(piece, this.home, isModelLODsUsedInView(), modelContents);
      }
      ModelManager.getInstance().preloadModels(modelContents);
    }
    Map<HomePieceOfFurniture, Node> pieces3D = new HashMap<HomePieceOfFurniture, Node>();
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (piece instanceof HomeFurnitureGroup) {
        for (HomePieceOfFurniture childPiece : ((HomeFurnitureGroup)piece).getAllFurniture()) {
          if (!(childPiece instanceof HomeFurnitureGroup)) {
            pieces3D.put(childPiece, addObject(homeRoot, childPiece, listenToHomeUpdates, waitForLoading));
          }
        }
      } else {
        pieces3D.put(piece, addObject(homeRoot, piece, listenToHomeUpdates, waitForLoading));
      }
    }

    if (displayShadowOnFloor) {
      addShadowOnFloor(homeRoot, pieces3D);
    }

    if (listenToHomeUpdates) {
      // Add level, wall, furniture, room listeners to home for further update
      addLevelListener(homeRoot);
      addWallListener(homeRoot);
      addFurnitureListener(homeRoot);
      this.modelLODListener = new PropertyChangeListener() {
          public void propertyChange(PropertyChangeEvent ev) {
            // Update only the pieces which use the model that got or lost its reduced version
            List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
            for (HomePieceOfFurniture piece : getHomeObjects(HomePieceOfFurniture.class)) {
              ModelLOD modelLOD = piece.getModel() != null
                  ? home.getModelLOD(piece.getModel())
                  : null;
              if (ev.getOldValue() == null && ev.getNewValue() == null
                  || modelLOD != null && modelLOD == ev.getNewValue()
                  || ev.getNewValue() == null && modelLOD == null && piece.getModel() != null) {
                pieces.add(piece);
              }
            }
            updateObjects(pieces);
          }
        };
      this.home.addPropertyChangeListener(Home.Property.MODEL_LODS, this.modelLODListener);
      addRoomListener(homeRoot);
      addPolylineListener(homeRoot);
      addDimensionLineListener(homeRoot);
      addLabelListener(homeRoot);
      this.selectionListener = new SelectionListener() {
          public void selectionChanged(SelectionEvent ev) {
            updateObjectsAndFurnitureGroups((Collection<? extends Selectable>)ev.getOldSelectedItems());
            updateObjectsAndFurnitureGroups((Collection<? extends Selectable>)ev.getSelectedItems());
          }
        };
      this.home.addSelectionListener(this.selectionListener);
      // Add environment listeners
      addEnvironmentListeners();
      // The framing of the walls, shown behind the walls seen through when the studs are shown:
      // shapes of the scene only, the home gets no piece for them
      this.wallFraming = new WallFraming3D(this.home, homeRoot, new Runnable() {
          public void run() {
            if (openGLView != null) {
              openGLView.repaint();
            }
            clearPrintedImageCache();
          }
        });
      // Should update shadow on floor too but in the facts
      // User Interface doesn't propose to modify the furniture of a home
      // that displays shadow on floor yet
    }
    return homeRoot;
  }

  /**
   * Adds the model content of the given <code>piece</code> (or of every piece it contains
   * if it's a group) to <code>modelContents</code>, so distinct models can be preloaded.
   */
  private static void collectModelContents(HomePieceOfFurniture piece, Home home, boolean useModelLODs,
                                           Set<Content> modelContents) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture childPiece : ((HomeFurnitureGroup)piece).getAllFurniture()) {
        collectModelContents(childPiece, home, useModelLODs, modelContents);
      }
    } else {
      // Preload the model the piece will really display: its reduced model only
      // if the piece uses it, otherwise the original one would be loaded later
      // sequentially and the reduced one for nothing
      Content model = com.eteks.sweethome3d.model.ModelLOD.getDisplayedModel(piece, home, useModelLODs);
      if (model != null) {
        modelContents.add(model);
      }
    }
  }

  /**
   * Returns a new group at home subtree root.
   */
  private Group createHomeRoot() {
    Group homeGroup = new Group();
    //  Allow group to have new children
    homeGroup.setCapability(Group.ALLOW_CHILDREN_WRITE);
    homeGroup.setCapability(Group.ALLOW_CHILDREN_EXTEND);
    return homeGroup;
  }

  /**
   * Adds a level listener to home levels that updates the children of the given
   * <code>group</code>, each time a level is added, updated or deleted.
   */
  private void addLevelListener(final Group group) {
    this.levelChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          if (Level.Property.VISIBLE.name().equals(ev.getPropertyName())
              || Level.Property.VIEWABLE.name().equals(ev.getPropertyName())) {
            Set<Selectable> objects = homeObjects.keySet();
            ArrayList<Selectable> updatedItems = new ArrayList<Selectable>(objects.size());
            for (Selectable item : objects) {
              if (item instanceof Room // 3D rooms depend on rooms at other levels
                  || !(item instanceof Elevatable)
                  || ((Elevatable)item).isAtLevel((Level)ev.getSource())) {
                updatedItems.add(item);
              }
            }
            updateObjects(updatedItems);
            groundChangeListener.propertyChange(null);
          } else if (Level.Property.ELEVATION.name().equals(ev.getPropertyName())
                     || Level.Property.ELEVATION_INDEX.name().equals(ev.getPropertyName())) {
            updateObjects(homeObjects.keySet());
            groundChangeListener.propertyChange(null);
          } else if (Level.Property.BACKGROUND_IMAGE.name().equals(ev.getPropertyName())) {
            groundChangeListener.propertyChange(null);
          } else if (Level.Property.FLOOR_THICKNESS.name().equals(ev.getPropertyName())) {
            updateObjects(home.getWalls());
            updateObjects(home.getRooms());
          } else if (Level.Property.HEIGHT.name().equals(ev.getPropertyName())) {
            updateObjects(home.getRooms());
          }
        }
      };
    for (Level level : this.home.getLevels()) {
      level.addPropertyChangeListener(this.levelChangeListener);
    }
    this.levelListener = new CollectionListener<Level>() {
        public void collectionChanged(CollectionEvent<Level> ev) {
          Level level = ev.getItem();
          switch (ev.getType()) {
            case ADD :
              level.addPropertyChangeListener(levelChangeListener);
              break;
            case DELETE :
              level.removePropertyChangeListener(levelChangeListener);
              break;
          }
          updateObjects(home.getRooms());
        }
      };
    this.home.addLevelsListener(this.levelListener);
  }

  /**
   * Adds a wall listener to home walls that updates the children of the given
   * <code>group</code>, each time a wall is added, updated or deleted.
   */
  private void addWallListener(final Group group) {
    this.wallChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          String propertyName = ev.getPropertyName();
          if (!Wall.Property.PATTERN.name().equals(propertyName)
              && !HomeItemIds.ID_PROPERTY.equals(propertyName)) {
            Wall updatedWall = (Wall)ev.getSource();
            updateWall(updatedWall);
            List<Level> levels = home.getLevels();
            if (updatedWall.getLevel() == null
                || updatedWall.isAtLevel(levels.get(levels.size() - 1))) {
              // Update rooms which ceiling height may need an update at last level
              updateObjects(home.getRooms());
            }
            if (updatedWall.getLevel() != null && updatedWall.getLevel().getElevation() < 0) {
              groundChangeListener.propertyChange(null);
            }
            if (home.getEnvironment().getSubpartSizeUnderLight() > 0) {
              if (Wall.Property.X_START.name().equals(propertyName)
                  || Wall.Property.Y_START.name().equals(propertyName)
                  || Wall.Property.X_END.name().equals(propertyName)
                  || Wall.Property.Y_END.name().equals(propertyName)
                  || Wall.Property.ARC_EXTENT.name().equals(propertyName)
                  || Wall.Property.THICKNESS.name().equals(propertyName)) {
                lightScopeOutsideWallsAreaCache = null;
                updateObjectsLightScope(null);
              }
            }
            if (projection != Projection.PERSPECTIVE
                && (Wall.Property.X_START.name().equals(propertyName)
                    || Wall.Property.Y_START.name().equals(propertyName)
                    || Wall.Property.X_END.name().equals(propertyName)
                    || Wall.Property.Y_END.name().equals(propertyName)
                    || Wall.Property.HEIGHT.name().equals(propertyName)
                    || Wall.Property.LEVEL.name().equals(propertyName))) {
              cameraChangeListener.propertyChange(null);
            }
          }
        }
      };
    for (Wall wall : this.home.getWalls()) {
      wall.addPropertyChangeListener(this.wallChangeListener);
    }
    this.wallListener = new CollectionListener<Wall>() {
        public void collectionChanged(CollectionEvent<Wall> ev) {
          Wall wall = ev.getItem();
          switch (ev.getType()) {
            case ADD :
              addObject(group, wall, true, false);
              wall.addPropertyChangeListener(wallChangeListener);
              break;
            case DELETE :
              deleteObject(wall);
              wall.removePropertyChangeListener(wallChangeListener);
              break;
          }
          lightScopeOutsideWallsAreaCache = null;
          updateObjects(home.getRooms());
          groundChangeListener.propertyChange(null);
          cameraChangeListener.propertyChange(null);
          updateObjectsLightScope(null);
        }
      };
    this.home.addWallsListener(this.wallListener);
  }

  /**
   * Adds a furniture listener to home that updates the children of the given <code>group</code>,
   * each time a piece of furniture is added, updated or deleted.
   */
  private void addFurnitureListener(final Group group) {
    this.furnitureChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          HomePieceOfFurniture updatedPiece = (HomePieceOfFurniture)ev.getSource();
          String propertyName = ev.getPropertyName();
          if (HomePieceOfFurniture.Property.X.name().equals(propertyName)
              || HomePieceOfFurniture.Property.Y.name().equals(propertyName)
              || HomePieceOfFurniture.Property.WIDTH.name().equals(propertyName)
              || HomePieceOfFurniture.Property.DEPTH.name().equals(propertyName)) {
            updatePieceOfFurnitureGeometry(updatedPiece, propertyName, (Float)ev.getOldValue());
            if (projection != Projection.PERSPECTIVE) {
              cameraChangeListener.propertyChange(null);
            }
            updateObjectsLightScope(Collections.singletonList(updatedPiece));
          } else if (HomePieceOfFurniture.Property.ANGLE.name().equals(propertyName)
              || HomePieceOfFurniture.Property.ROLL.name().equals(propertyName)
              || HomePieceOfFurniture.Property.PITCH.name().equals(propertyName)) {
            updatePieceOfFurnitureGeometry(updatedPiece, propertyName, (Float)ev.getOldValue());
            updateObjectsLightScope(Collections.singletonList(updatedPiece));
          } else if (HomePieceOfFurniture.Property.HEIGHT.name().equals(propertyName)
              || HomePieceOfFurniture.Property.ELEVATION.name().equals(propertyName)
              || HomePieceOfFurniture.Property.LEVEL.name().equals(propertyName)
              || HomePieceOfFurniture.Property.VISIBLE.name().equals(propertyName)) {
            updatePieceOfFurnitureGeometry(updatedPiece, null, null);
            if (projection != Projection.PERSPECTIVE) {
              cameraChangeListener.propertyChange(null);
            }
          } else if (HomePieceOfFurniture.Property.MODEL.name().equals(propertyName)
              || HomePieceOfFurniture.Property.MODEL_ROTATION.name().equals(propertyName)
              || HomePieceOfFurniture.Property.MODEL_MIRRORED.name().equals(propertyName)
              || HomePieceOfFurniture.Property.MODEL_FLAGS.name().equals(propertyName)
              || HomePieceOfFurniture.Property.MODEL_TRANSFORMATIONS.name().equals(propertyName)
              || HomePieceOfFurniture.Property.STAIRCASE_CUT_OUT_SHAPE.name().equals(propertyName)
              || com.eteks.sweethome3d.j3d.Room3D.isCutOutProperty(propertyName)
              || ModelLOD.LOW_POLY_PROPERTY.equals(propertyName)) {
            // The last property swaps a piece between its reduced and original model
            updatePieceOfFurnitureGeometry(updatedPiece, null, null);
          } else if (HomeDoorOrWindow.Property.CUT_OUT_SHAPE.name().equals(propertyName)
              || HomeDoorOrWindow.Property.WALL_CUT_OUT_ON_BOTH_SIDES.name().equals(propertyName)
              || HomeDoorOrWindow.Property.WALL_WIDTH.name().equals(propertyName)
              || HomeDoorOrWindow.Property.WALL_LEFT.name().equals(propertyName)
              || HomeDoorOrWindow.Property.WALL_HEIGHT.name().equals(propertyName)
              || HomeDoorOrWindow.Property.WALL_TOP.name().equals(propertyName)) {
            if (containsDoorsAndWindows(updatedPiece)) {
              updateIntersectingWalls(updatedPiece);
            }
          } else if (HomePieceOfFurniture.Property.COLOR.name().equals(propertyName)
              || HomePieceOfFurniture.Property.TEXTURE.name().equals(propertyName)
              || HomePieceOfFurniture.Property.MODEL_MATERIALS.name().equals(propertyName)
              || HomePieceOfFurniture.Property.SHININESS.name().equals(propertyName)
              || (HomeLight.Property.POWER.name().equals(propertyName)
                  && home.getEnvironment().getSubpartSizeUnderLight() > 0)) {
            updateObjects(Collections.singletonList(updatedPiece));
          }
        }

        private void updatePieceOfFurnitureGeometry(HomePieceOfFurniture piece, String propertyName, Float oldValue) {
          updateObjects(Collections.singletonList(piece));
          if (containsDoorsAndWindows(piece)) {
            if (oldValue != null) {
              HomePieceOfFurniture oldPiece = piece.clone();
              // Reset the modified property to its old value
              if (HomePieceOfFurniture.Property.X.name().equals(propertyName)) {
                oldPiece.setX(oldValue);
              } else if (HomePieceOfFurniture.Property.Y.name().equals(propertyName)) {
                oldPiece.setY(oldValue);
              } else if (HomePieceOfFurniture.Property.ANGLE.name().equals(propertyName)) {
                oldPiece.setAngle(oldValue);
              } else if (HomePieceOfFurniture.Property.WIDTH.name().equals(propertyName)) {
                oldPiece.setWidth(oldValue);
              } else if (HomePieceOfFurniture.Property.DEPTH.name().equals(propertyName)) {
                oldPiece.setDepth(oldValue);
              }
              // For doors and windows, propertyName can't be equal to ROLL or PITCH

              // Update walls which intersect the piece with its old property value and the one with the new value
              updateIntersectingWalls(oldPiece, piece);
            } else {
              // Property value change won't influence the walls that intersect the door or window
              updateIntersectingWalls(piece);
            }
          } else if (containsStaircases(piece)) {
            updateObjects(home.getRooms());
          }
          if (piece.getLevel() != null && piece.getLevel().getElevation() < 0) {
            groundChangeListener.propertyChange(null);
          }
        }
      };
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      addPropertyChangeListener(piece, this.furnitureChangeListener);
    }
    this.furnitureListener = new CollectionListener<HomePieceOfFurniture>() {
        public void collectionChanged(CollectionEvent<HomePieceOfFurniture> ev) {
          HomePieceOfFurniture piece = (HomePieceOfFurniture)ev.getItem();
          switch (ev.getType()) {
            case ADD :
              addPieceOfFurniture(group, piece, true, false);
              addPropertyChangeListener(piece, furnitureChangeListener);
              break;
            case DELETE :
              deletePieceOfFurniture(piece);
              removePropertyChangeListener(piece, furnitureChangeListener);
              break;
          }
          // If piece is or contains a door or a window, update walls that intersect with piece
          if (containsDoorsAndWindows(piece)) {
            updateIntersectingWalls(piece);
          } else if (containsStaircases(piece)) {
            updateObjects(home.getRooms());
          } else {
            approximateHomeBoundsCache = null;
            homeHeightCache = null;
          }
          groundChangeListener.propertyChange(null);
          if (projection != Projection.PERSPECTIVE) {
            cameraChangeListener.propertyChange(null);
          }
          updateObjectsLightScope(Collections.singletonList(piece));
        }
      };
    this.home.addFurnitureListener(this.furnitureListener);
  }

  /**
   * Adds the given <code>listener</code> to <code>piece</code> and its children.
   */
  private void addPropertyChangeListener(HomePieceOfFurniture piece, PropertyChangeListener listener) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture child : ((HomeFurnitureGroup)piece).getFurniture()) {
        addPropertyChangeListener(child, listener);
      }
    } else {
      piece.addPropertyChangeListener(listener);
    }
  }

  /**
   * Removes the given <code>listener</code> from <code>piece</code> and its children.
   */
  private void removePropertyChangeListener(HomePieceOfFurniture piece, PropertyChangeListener listener) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture child : ((HomeFurnitureGroup)piece).getFurniture()) {
        removePropertyChangeListener(child, listener);
      }
    } else {
      piece.removePropertyChangeListener(listener);
    }
  }

  /**
   * Returns <code>true</code> if the given <code>piece</code> is or contains a door or window.
   */
  private boolean containsDoorsAndWindows(HomePieceOfFurniture piece) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture groupPiece : ((HomeFurnitureGroup)piece).getFurniture()) {
        if (containsDoorsAndWindows(groupPiece)) {
          return true;
        }
      }
      return false;
    } else {
      return piece.isDoorOrWindow();
    }
  }

  /**
   * Returns <code>true</code> if the given <code>piece</code> is or contains a staircase
   * with a top cut out shape.
   */
  private boolean containsStaircases(HomePieceOfFurniture piece) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture groupPiece : ((HomeFurnitureGroup)piece).getFurniture()) {
        if (containsStaircases(groupPiece)) {
          return true;
        }
      }
      return false;
    } else {
      return piece.getStaircaseCutOutShape() != null;
    }
  }

  /**
   * Adds a room listener to home rooms that updates the children of the given
   * <code>group</code>, each time a room is added, updated or deleted.
   */
  private void addRoomListener(final Group group) {
    this.roomChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          Room updatedRoom = (Room)ev.getSource();
          String propertyName = ev.getPropertyName();
          if (Room.Property.FLOOR_COLOR.name().equals(propertyName)
              || Room.Property.FLOOR_TEXTURE.name().equals(propertyName)
              || Room.Property.FLOOR_SHININESS.name().equals(propertyName)
              || Room.Property.CEILING_COLOR.name().equals(propertyName)
              || Room.Property.CEILING_TEXTURE.name().equals(propertyName)
              || Room.Property.CEILING_SHININESS.name().equals(propertyName)
              || Room.Property.CEILING_FLAT.name().equals(propertyName)) {
            updateObjects(Collections.singletonList(updatedRoom));
          } else if (com.eteks.sweethome3d.j3d.Room3D.CEILING_HEIGHT_PROPERTY.equals(propertyName)
              || com.eteks.sweethome3d.j3d.Room3D.CEILING_THICKNESS_PROPERTY.equals(propertyName)) {
            // The ceilings at the top of the level may show again where this one was
            updateObjects(home.getRooms());
          } else if (Room.Property.FLOOR_VISIBLE.name().equals(propertyName)
              || Room.Property.CEILING_VISIBLE.name().equals(propertyName)
              || Room.Property.LEVEL.name().equals(propertyName)) {
            updateObjects(home.getRooms());
            groundChangeListener.propertyChange(null);
            if (projection != Projection.PERSPECTIVE) {
              cameraChangeListener.propertyChange(null);
            }
          } else if (Room.Property.POINTS.name().equals(propertyName)) {
            if (homeObjectsToUpdate != null) {
              // Don't try to optimize if more than one room to update
              updateObjects(home.getRooms());
            } else {
              updateObjects(Collections.singletonList(updatedRoom));
              updateObjects(getHomeObjects(HomeLight.class));
              // Search the rooms that overlap the updated one
              Area oldArea = new Area(getShape((float [][])ev.getOldValue()));
              Area newArea = new Area(getShape((float [][])ev.getNewValue()));
              Level updatedRoomLevel = updatedRoom.getLevel();
              for (Room room : home.getRooms()) {
                Level roomLevel = room.getLevel();
                if (room != updatedRoom
                    && (roomLevel == null
                        || Math.abs(updatedRoomLevel.getElevation() + updatedRoomLevel.getHeight() - (roomLevel.getElevation() + roomLevel.getHeight())) < 1E-5
                        || Math.abs(updatedRoomLevel.getElevation() + updatedRoomLevel.getHeight() - (roomLevel.getElevation() - roomLevel.getFloorThickness())) < 1E-5)) {
                  Area roomAreaIntersectionWithOldArea = new Area(getShape(room.getPoints()));
                  Area roomAreaIntersectionWithNewArea = new Area(roomAreaIntersectionWithOldArea);
                  roomAreaIntersectionWithNewArea.intersect(newArea);
                  if (!roomAreaIntersectionWithNewArea.isEmpty()) {
                    updateObjects(Collections.singletonList(room));
                  } else {
                    roomAreaIntersectionWithOldArea.intersect(oldArea);
                    if (!roomAreaIntersectionWithOldArea.isEmpty()) {
                      updateObjects(Collections.singletonList(room));
                    }
                  }
                }
              }
            }
            groundChangeListener.propertyChange(null);
            if (projection != Projection.PERSPECTIVE) {
              cameraChangeListener.propertyChange(null);
            }
            updateObjectsLightScope(Collections.singletonList(updatedRoom));
            updateObjectsLightScope(getHomeObjects(HomeLight.class));
          }
        }
      };
    for (Room room : this.home.getRooms()) {
      room.addPropertyChangeListener(this.roomChangeListener);
    }
    this.roomListener = new CollectionListener<Room>() {
        public void collectionChanged(CollectionEvent<Room> ev) {
          Room room = ev.getItem();
          switch (ev.getType()) {
            case ADD :
              // Add room to its group at the index indicated by the event
              // to ensure the 3D rooms are drawn in the same order as in the plan
              addObject(group, room, ev.getIndex(), true, false);
              room.addPropertyChangeListener(roomChangeListener);
              break;
            case DELETE :
              deleteObject(room);
              room.removePropertyChangeListener(roomChangeListener);
              break;
          }
          updateObjects(home.getRooms());
          groundChangeListener.propertyChange(null);
          if (projection != Projection.PERSPECTIVE) {
            cameraChangeListener.propertyChange(null);
          }
          updateObjectsLightScope(Collections.singletonList(room));
          updateObjectsLightScope(getHomeObjects(HomeLight.class));
        }
      };
    this.home.addRoomsListener(this.roomListener);
  }

  /**
   * Returns the path matching points.
   */
  private GeneralPath getShape(float [][] points) {
    GeneralPath path = new GeneralPath();
    path.moveTo(points [0][0], points [0][1]);
    for (int i = 1; i < points.length; i++) {
      path.lineTo(points [i][0], points [i][1]);
    }
    path.closePath();
    return path;
  }

  /**
   * Adds a polyline listener to home polylines that updates the children of the given
   * <code>group</code>, each time a polyline is added, updated or deleted.
   */
  private void addPolylineListener(final Group group) {
    this.polylineChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          Polyline updatedPolyline = (Polyline)ev.getSource();
          updateObjects(Collections.singletonList(updatedPolyline));
          if (projection != Projection.PERSPECTIVE) {
            String propertyName = ev.getPropertyName();
            if (Polyline.Property.POINTS.name().equals(propertyName)
                || Polyline.Property.ELEVATION.name().equals(propertyName)
                || Polyline.Property.VISIBLE_IN_3D.name().equals(propertyName)
                || Polyline.Property.LEVEL.name().equals(propertyName)) {
              cameraChangeListener.propertyChange(null);
            }
          }
        }
      };
    for (Polyline polyline : this.home.getPolylines()) {
      polyline.addPropertyChangeListener(this.polylineChangeListener);
    }
    this.polylineListener = new CollectionListener<Polyline>() {
        public void collectionChanged(CollectionEvent<Polyline> ev) {
          Polyline polyline = ev.getItem();
          switch (ev.getType()) {
            case ADD :
              addObject(group, polyline, true, false);
              polyline.addPropertyChangeListener(polylineChangeListener);
              break;
            case DELETE :
              deleteObject(polyline);
              polyline.removePropertyChangeListener(polylineChangeListener);
              break;
          }
          if (projection != Projection.PERSPECTIVE) {
            cameraChangeListener.propertyChange(null);
          }
        }
      };
    this.home.addPolylinesListener(this.polylineListener);
  }

  /**
   * Adds a dimension line listener to home dimension lines that updates the children of the given
   * <code>group</code>, each time a dimension line is added, updated or deleted.
   */
  private void addDimensionLineListener(final Group group) {
    this.dimensionLineChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          DimensionLine updatedDimensionLine = (DimensionLine)ev.getSource();
          updateObjects(Collections.singletonList(updatedDimensionLine));
          if (projection != Projection.PERSPECTIVE) {
            String propertyName = ev.getPropertyName();
            if (DimensionLine.Property.X_START.name().equals(propertyName)
                || DimensionLine.Property.X_END.name().equals(propertyName)
                || DimensionLine.Property.Y_START.name().equals(propertyName)
                || DimensionLine.Property.Y_END.name().equals(propertyName)
                || DimensionLine.Property.ELEVATION_START.name().equals(propertyName)
                || DimensionLine.Property.ELEVATION_END.name().equals(propertyName)
                || DimensionLine.Property.VISIBLE_IN_3D.name().equals(propertyName)
                || DimensionLine.Property.LEVEL.name().equals(propertyName)) {
              cameraChangeListener.propertyChange(null);
            }
          }
        }
      };
    for (DimensionLine dimensionLine : this.home.getDimensionLines()) {
      dimensionLine.addPropertyChangeListener(this.dimensionLineChangeListener);
    }
    this.dimensionLineListener = new CollectionListener<DimensionLine>() {
        public void collectionChanged(CollectionEvent<DimensionLine> ev) {
          DimensionLine dimensionLine = ev.getItem();
          switch (ev.getType()) {
            case ADD :
              addObject(group, dimensionLine, true, false);
              dimensionLine.addPropertyChangeListener(dimensionLineChangeListener);
              break;
            case DELETE :
              deleteObject(dimensionLine);
              dimensionLine.removePropertyChangeListener(dimensionLineChangeListener);
              break;
          }
          if (projection != Projection.PERSPECTIVE) {
            cameraChangeListener.propertyChange(null);
          }
        }
      };
    this.home.addDimensionLinesListener(this.dimensionLineListener);
  }

  /**
   * Adds a label listener to home labels that updates the children of the given
   * <code>group</code>, each time a label is added, updated or deleted.
   */
  private void addLabelListener(final Group group) {
    this.labelChangeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          Label updatedLabel = (Label)ev.getSource();
          updateObjects(Collections.singletonList(updatedLabel));
          if (projection != Projection.PERSPECTIVE) {
            String propertyName = ev.getPropertyName();
            if (Label.Property.X.name().equals(propertyName)
                || Label.Property.Y.name().equals(propertyName)
                || Label.Property.ELEVATION.name().equals(propertyName)
                || Label.Property.PITCH.name().equals(propertyName)
                || Label.Property.LEVEL.name().equals(propertyName)) {
              cameraChangeListener.propertyChange(null);
            }
          }
        }
      };
    for (Label label : this.home.getLabels()) {
      label.addPropertyChangeListener(this.labelChangeListener);
    }
    this.labelListener = new CollectionListener<Label>() {
        public void collectionChanged(CollectionEvent<Label> ev) {
          Label label = ev.getItem();
          switch (ev.getType()) {
            case ADD :
              addObject(group, label, true, false);
              label.addPropertyChangeListener(labelChangeListener);
              break;
            case DELETE :
              deleteObject(label);
              label.removePropertyChangeListener(labelChangeListener);
              break;
          }
          if (projection != Projection.PERSPECTIVE) {
            cameraChangeListener.propertyChange(null);
          }
        }
      };
    this.home.addLabelsListener(this.labelListener);
  }

  /**
   * Adds a walls alpha change listener and drawing mode change listener to home
   * environment that updates the home scene objects appearance.
   */
  private void addEnvironmentListeners() {
    this.wallsAlphaListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          updateObjects(home.getWalls());
          updateObjects(home.getRooms());
        }
      };
    this.home.getEnvironment().addPropertyChangeListener(
        HomeEnvironment.Property.WALLS_ALPHA, this.wallsAlphaListener);
    this.drawingModeListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          updateObjects(home.getWalls());
          updateObjects(home.getRooms());
          updateObjects(getHomeObjects(HomePieceOfFurniture.class));
        }
      };
    this.home.getEnvironment().addPropertyChangeListener(
        HomeEnvironment.Property.DRAWING_MODE, this.drawingModeListener);
    // The layers of the building systems shown in the plan only
    this.systemLayersListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          updateDollHouseView();
        }
      };
    this.home.addPropertyChangeListener(com.eteks.sweethome3d.viewcontroller.HomeSystems.HIDDEN_IN_3D_PROPERTY, this.systemLayersListener);
  }

  /**
   * Adds to <code>group</code> a branch matching <code>homeObject</code>.
   */
  private Node addObject(Group group, Selectable homeObject, boolean listenToHomeUpdates, boolean waitForLoading) {
    return addObject(group, homeObject, -1, listenToHomeUpdates, waitForLoading);
  }

  /**
   * Adds to <code>group</code> a branch matching <code>homeObject</code> at a given <code>index</code>.
   * If <code>index</code> is equal to -1, <code>homeObject</code> will be added at the end of the group.
   */
  private Node addObject(Group group, Selectable homeObject, int index,
                         boolean listenToHomeUpdates, boolean waitForLoading) {
    // Clone textures to avoid conflicts with the ones already used in the main 3D view
    Object3DBranch object3D = createObject3D(homeObject, waitForLoading);
    if (listenToHomeUpdates) {
      this.homeObjects.put(homeObject, object3D);
    }
    if (this.dollHouseView) {
      // An object created while the doll house display is on
      if (object3D instanceof com.eteks.sweethome3d.j3d.Wall3D) {
        ((com.eteks.sweethome3d.j3d.Wall3D)object3D).setHiddenInView(
            com.eteks.sweethome3d.viewcontroller.DollHouseView.getHiddenWalls(this.home, this.home.getCamera()).contains(homeObject));
      } else if (object3D instanceof com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D
                 && homeObject instanceof HomePieceOfFurniture
                 && ((HomePieceOfFurniture)homeObject).isDoorOrWindow()) {
        java.util.Set<HomePieceOfFurniture> hiddenFurniture = new java.util.HashSet<HomePieceOfFurniture>();
        com.eteks.sweethome3d.viewcontroller.DollHouseView.addHiddenDoorsAndWindows(
            java.util.Collections.singletonList((HomePieceOfFurniture)homeObject),
            com.eteks.sweethome3d.viewcontroller.DollHouseView.getHiddenWalls(this.home, this.home.getCamera()),
            hiddenFurniture);
        ((com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D)object3D).setHiddenInView(!hiddenFurniture.isEmpty());
      }
    }
    if (object3D instanceof com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D
        && homeObject instanceof HomePieceOfFurniture
        && com.eteks.sweethome3d.viewcontroller.HomeSystems.isLayerHidden(this.home, (HomePieceOfFurniture)homeObject, false)) {
      // A device or a run of a layer shown in the plan only
      ((com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D)object3D).setHiddenInView(true);
    }
    if (index == -1) {
      group.addChild(object3D);
    } else {
      group.insertChild(object3D, index);
    }
    if (this.wallFraming != null && listenToHomeUpdates) {
      this.wallFraming.scheduleUpdate();
    }
    if (this.openGLView != null) {
      this.openGLView.repaint();
    }
    clearPrintedImageCache();
    return object3D;
  }

  /**
   * Adds to <code>group</code> a branch matching <code>homeObject</code> or its children if the piece is a group of furniture.
   */
  private void addPieceOfFurniture(Group group, HomePieceOfFurniture piece, boolean listenToHomeUpdates, boolean waitForLoading) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture child : ((HomeFurnitureGroup)piece).getFurniture()) {
        addPieceOfFurniture(group, child, listenToHomeUpdates, waitForLoading);
      }
    } else {
      addObject(group, piece, listenToHomeUpdates, waitForLoading);
    }
  }

  /**
   * Returns the 3D object matching the given home object. If <code>waitForLoading</code>
   * is <code>true</code> the resources used by the returned 3D object should be ready to be displayed.
   * @deprecated Subclasses which used to override this method must be updated to create an instance of
   *    a {@link Object3DFactory factory} and give it as parameter to the constructor of this class.
   */
  private Object3DBranch createObject3D(Selectable homeObject,
                                        boolean waitForLoading) {
    return (Object3DBranch)getObject3DFactory().createObject3D(this.home, homeObject, waitForLoading);
  }

  /**
   * Returns the object factory used to create 3D objects.
   */
  public Object3DFactory getObject3DFactory() {
    return this.object3dFactory;
  }

  private boolean       dollHouseView;
  private WallFraming3D wallFraming;

  /**
   * Returns <code>true</code> if the aerial view leaves out the walls that
   * stand between the camera and the rooms.
   */
  public boolean isDollHouseView() {
    return this.dollHouseView;
  }

  /**
   * Sets whether the aerial view leaves out the walls that stand between the
   * camera and the rooms, with their doors and windows. The home isn't changed.
   */
  public void setDollHouseView(boolean dollHouseView) {
    if (dollHouseView != this.dollHouseView) {
      this.dollHouseView = dollHouseView;
      updateDollHouseView();
    }
  }

  /**
   * Updates the walls, doors and windows left out by the doll house display
   * for the current camera.
   */
  private void updateDollHouseView() {
    if (this.home == null) {
      return;
    }
    java.util.Set<Wall> hiddenWalls = this.dollHouseView
        ? com.eteks.sweethome3d.viewcontroller.DollHouseView.getHiddenWalls(this.home, this.home.getCamera())
        : new java.util.HashSet<Wall>();
    java.util.Set<HomePieceOfFurniture> hiddenFurniture = new java.util.HashSet<HomePieceOfFurniture>();
    com.eteks.sweethome3d.viewcontroller.DollHouseView.addHiddenDoorsAndWindows(
        this.home.getFurniture(), hiddenWalls, hiddenFurniture);
    for (Map.Entry<Selectable, Object3DBranch> entry : this.homeObjects.entrySet()) {
      if (entry.getValue() instanceof com.eteks.sweethome3d.j3d.Wall3D) {
        ((com.eteks.sweethome3d.j3d.Wall3D)entry.getValue()).setHiddenInView(hiddenWalls.contains(entry.getKey()));
      } else if (entry.getValue() instanceof com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D) {
        ((com.eteks.sweethome3d.j3d.HomePieceOfFurniture3D)entry.getValue()).setHiddenInView(
            hiddenFurniture.contains(entry.getKey())
            || entry.getKey() instanceof HomePieceOfFurniture
                && com.eteks.sweethome3d.viewcontroller.HomeSystems.isLayerHidden(this.home, (HomePieceOfFurniture)entry.getKey(), false));
      }
      if (this.openGLView != null
          && (entry.getKey() instanceof Wall
              || entry.getKey() instanceof HomePieceOfFurniture
                  && (((HomePieceOfFurniture)entry.getKey()).isDoorOrWindow()
                      || com.eteks.sweethome3d.viewcontroller.HomeSystems.getLayer((HomePieceOfFurniture)entry.getKey()) != null))) {
        this.openGLView.markObjectDirty(entry.getValue());
      }
    }
    if (this.openGLView != null) {
      this.openGLView.repaint();
    }
  }

  /**
   * Returns <code>true</code> if this 3D view may display reduced (low poly)
   * models for the pieces opted into reduced detail.
   */
  public boolean isModelLODsUsedInView() {
    return !(this.object3dFactory instanceof Object3DBranchFactory)
        || ((Object3DBranchFactory)this.object3dFactory).isUseModelLODs();
  }

  /**
   * Sets whether this 3D view displays reduced models for opted-in pieces (the
   * default) or always shows the original high detail models. Changing the value
   * rebuilds the furniture so the change is visible immediately.
   */
  public void setModelLODsUsedInView(boolean used) {
    if (this.object3dFactory instanceof Object3DBranchFactory
        && ((Object3DBranchFactory)this.object3dFactory).isUseModelLODs() != used) {
      ((Object3DBranchFactory)this.object3dFactory).setUseModelLODs(used);
      if (this.home != null) {
        updateObjects(getHomeObjects(HomePieceOfFurniture.class));
      }
    }
  }

  /**
   * Updates the furniture of the 3D view, after a change of the way their
   * displayed model is chosen.
   */
  public void updateFurnitureModels() {
    if (this.home != null && !this.homeObjects.isEmpty()) {
      updateObjects(getHomeObjects(HomePieceOfFurniture.class));
    }
  }

  /**
   * Detaches from the scene the branch matching <code>homeObject</code>.
   */
  private void deleteObject(Selectable homeObject) {
    this.homeObjects.get(homeObject).detach();
    this.homeObjects.remove(homeObject);
    if (this.wallFraming != null) {
      this.wallFraming.scheduleUpdate();
    }
    if (this.homeObjectsToUpdate != null
        && this.homeObjectsToUpdate.contains(homeObject)) {
      this.homeObjectsToUpdate.remove(homeObject);
    }
    if (this.openGLView != null) {
      this.openGLView.repaint();
    }
    clearPrintedImageCache();
  }

  /**
   * Detaches from the scene the branches matching <code>piece</code> or its children if it's a group.
   */
  private void deletePieceOfFurniture(HomePieceOfFurniture piece) {
    if (piece instanceof HomeFurnitureGroup) {
      for (HomePieceOfFurniture child : ((HomeFurnitureGroup)piece).getFurniture()) {
        deletePieceOfFurniture(child);
      }
    } else {
      deleteObject(piece);
    }
  }

  /**
   * Updates 3D <code>objects</code> later. Should be invoked from Event Dispatch Thread.
   */
  private void updateObjects(Collection<? extends Selectable> objects) {
    if (this.wallFraming != null) {
      // The framing follows the walls, their doors and their windows
      this.wallFraming.scheduleUpdate();
    }
    if (this.homeObjectsToUpdate != null) {
      this.homeObjectsToUpdate.addAll(objects);
    } else {
      this.homeObjectsToUpdate = new HashSet<Selectable>(objects);
      // Invoke later the update of objects of homeObjectsToUpdate
      EventQueue.invokeLater(new Runnable () {
        public void run() {
          for (Selectable object : homeObjectsToUpdate) {
            Object3DBranch objectBranch = homeObjects.get(object);
            // Check object wasn't deleted since updateObjects call
            if (objectBranch != null) {
              objectBranch.update();
              if (openGLView != null) {
                openGLView.markObjectDirty(objectBranch);
              }
            }
          }
          if (openGLView != null) {
            openGLView.repaint();
          }
          homeObjectsToUpdate = null;
        }
      });
    }

    clearPrintedImageCache();
    this.approximateHomeBoundsCache = null;
    this.homeHeightCache = null;
  }

  /**
   * Updates 3D objects and furniture groups children, if <code>objects</code> contains some groups.
   */
  private void updateObjectsAndFurnitureGroups(Collection<? extends Selectable> objects) {
    updateObjects(objects);
    for (Object item : objects) {
      if (item instanceof HomeFurnitureGroup) {
        updateObjects(((HomeFurnitureGroup)item).getAllFurniture());
      }
    }
  }

  /**
   * Updates walls that may intersect from the given doors or window.
   */
  private void updateIntersectingWalls(HomePieceOfFurniture ... doorOrWindows) {
    Collection<Wall> walls = this.home.getWalls();
    int wallCount = 0;
    if (this.homeObjectsToUpdate != null) {
      for (Selectable object : this.homeObjectsToUpdate) {
        if (object instanceof Wall) {
          wallCount++;
        }
      }
    }
    // Check if some more walls may require an update
    if (wallCount != walls.size()) {
      List<Wall> updatedWalls = new ArrayList<Wall>();
      Rectangle2D doorOrWindowBounds = null;
      // Compute the approximate bounds of the doors and windows
      for (HomePieceOfFurniture doorOrWindow : doorOrWindows) {
        float [][] points = doorOrWindow.getPoints();
        if (doorOrWindowBounds == null) {
          doorOrWindowBounds = new Rectangle2D.Float(points [0][0], points [0][1], 0, 0);
        } else {
          doorOrWindowBounds.add(points [0][0], points [0][1]);
        }
        for (int i = 1; i < points.length; i++) {
          doorOrWindowBounds.add(points [i][0], points [i][1]);
        }
      }
      // Search walls that intersect the bounds
      for (Wall wall : walls) {
        if (wall.intersectsRectangle((float)doorOrWindowBounds.getX(), (float)doorOrWindowBounds.getY(),
            (float)doorOrWindowBounds.getX() + (float)doorOrWindowBounds.getWidth(),
            (float)doorOrWindowBounds.getY() + (float)doorOrWindowBounds.getHeight())) {
          updatedWalls.add(wall);
        }
      }
      updateObjects(updatedWalls);
    }
  }

  /**
   * Updates <code>wall</code> geometry and the walls at its end or start.
   */
  private void updateWall(Wall wall) {
    Collection<Wall> wallsToUpdate = new ArrayList<Wall>(3);
    wallsToUpdate.add(wall);
    if (wall.getWallAtStart() != null) {
      wallsToUpdate.add(wall.getWallAtStart());
    }
    if (wall.getWallAtEnd() != null) {
      wallsToUpdate.add(wall.getWallAtEnd());
    }
    updateObjects(wallsToUpdate);
  }

  /**
   * Updates the <code>object</code> scope under light later. Should be invoked from Event Dispatch Thread.
   */
  private void updateObjectsLightScope(Collection<? extends Selectable> objects) {
    if (home.getEnvironment().getSubpartSizeUnderLight() > 0) {
      if (this.lightScopeObjectsToUpdate != null) {
        if (objects == null) {
          this.lightScopeObjectsToUpdate.clear();
          this.lightScopeObjectsToUpdate.add(null);
        } else if (!this.lightScopeObjectsToUpdate.contains(null)) {
          this.lightScopeObjectsToUpdate.addAll(objects);
        }
      } else {
        this.lightScopeObjectsToUpdate = new HashSet<Selectable>();
        if (objects == null) {
          this.lightScopeObjectsToUpdate.add(null);
        } else {
          this.lightScopeObjectsToUpdate.addAll(objects);
        }
        // Invoke later the update of objects of lightScopeObjectsToUpdate
        EventQueue.invokeLater(new Runnable () {
          public void run() {
            if (lightScopeObjectsToUpdate.contains(null)) {
              subpartSizeListener.propertyChange(null);
            } else if (home.getEnvironment().getSubpartSizeUnderLight() > 0) {
              Area lightScopeOutsideWallsArea = getLightScopeOutsideWallsArea();
              for (Selectable object : lightScopeObjectsToUpdate) {
                Group object3D = homeObjects.get(object);
                if (object3D instanceof HomePieceOfFurniture3D) {
                  // Add the direct parent of the shape that will be added once loaded
                  // otherwise scope won't be updated automatically
                  object3D = (Group)object3D.getChild(0);
                }
                // Check object wasn't deleted since updateObjects call
                if (object3D != null) {
                  // Add item to scope if one of its points don't belong to lightScopeOutsideWallsArea
                  boolean objectInOutsideLightScope = false;
                  for (float [] point : object.getPoints()) {
                    if (!lightScopeOutsideWallsArea.contains(point [0], point [1])) {
                      objectInOutsideLightScope = true;
                      break;
                    }
                  }
                  for (Light light : sceneLights) {
                    if (light instanceof DirectionalLight) {
                      if (objectInOutsideLightScope && light.indexOfScope(object3D) == -1) {
                        light.addScope(object3D);
                      } else if (!objectInOutsideLightScope && light.indexOfScope(object3D) != -1) {
                        light.removeScope(object3D);
                      }
                    }
                  }
                }
              }
            }
            lightScopeObjectsToUpdate = null;
          }
        });
      }
    }
  }

  /**
   * Adds to <code>homeRoot</code> shapes matching the shadow of furniture at their level.
   */
  private void addShadowOnFloor(Group homeRoot, Map<HomePieceOfFurniture, Node> pieces3D) {
    Comparator<Level> levelComparator = new Comparator<Level>() {
        public int compare(Level level1, Level level2) {
          return Float.compare(level1.getElevation(), level2.getElevation());
        }
      };
    Map<Level, Area> areasOnLevel = new TreeMap<Level, Area>(levelComparator);
    // Compute union of the areas of pieces at ground level that are not lights, doors or windows
    for (Map.Entry<HomePieceOfFurniture, Node> object3DEntry : pieces3D.entrySet()) {
      if (object3DEntry.getKey() instanceof HomePieceOfFurniture) {
        HomePieceOfFurniture piece = object3DEntry.getKey();
        // This operation can be lengthy, so give up if thread is interrupted
        if (Thread.currentThread().isInterrupted()) {
          return;
        }
        if (piece.getElevation() == 0
            && !piece.isDoorOrWindow()
            && !(piece instanceof com.eteks.sweethome3d.model.Light)) {
          Area pieceAreaOnFloor = ModelManager.getInstance().getAreaOnFloor(object3DEntry.getValue());
          Level level = piece.getLevel();
          if (piece.getLevel() == null) {
            level = new Level("Dummy", 0, 0, 0);
          }
          if (level.isViewableAndVisible()) {
            Area areaOnLevel = areasOnLevel.get(level);
            if (areaOnLevel == null) {
              areaOnLevel = new Area();
              areasOnLevel.put(level, areaOnLevel);
            }
            areaOnLevel.add(pieceAreaOnFloor);
          }
        }
      }
    }

    // Create the 3D shape matching computed areas
    Shape3D shadow = new Shape3D();
    for (Map.Entry<Level, Area> levelArea : areasOnLevel.entrySet()) {
      List<Point3f> coords = new ArrayList<Point3f>();
      List<Integer> stripCounts = new ArrayList<Integer>();
      int pointsCount = 0;
      float [] modelPoint = new float[2];
      for (PathIterator it = levelArea.getValue().getPathIterator(null); !it.isDone(); ) {
        if (it.currentSegment(modelPoint) == PathIterator.SEG_CLOSE) {
          stripCounts.add(pointsCount);
          pointsCount = 0;
        } else {
          coords.add(new Point3f(modelPoint [0], levelArea.getKey().getElevation() + 0.49f, modelPoint [1]));
          pointsCount++;
        }
        it.next();
      }

      if (coords.size() > 0) {
        GeometryInfo geometryInfo = new GeometryInfo(GeometryInfo.POLYGON_ARRAY);
        geometryInfo.setCoordinates (coords.toArray(new Point3f [coords.size()]));
        int [] stripCountsArray = new int [stripCounts.size()];
        for (int i = 0; i < stripCountsArray.length; i++) {
          stripCountsArray [i] = stripCounts.get(i);
        }
        geometryInfo.setStripCounts(stripCountsArray);
        shadow.addGeometry(geometryInfo.getIndexedGeometryArray());
      }
    }

    Appearance shadowAppearance = new Appearance();
    shadowAppearance.setColoringAttributes(new ColoringAttributes(new Color3f(), ColoringAttributes.SHADE_FLAT));
    shadowAppearance.setTransparencyAttributes(new TransparencyAttributes(TransparencyAttributes.NICEST, 0.7f));
    shadow.setAppearance(shadowAppearance);
    homeRoot.addChild(shadow);
  }
}

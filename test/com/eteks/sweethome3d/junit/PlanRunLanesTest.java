/*
 * PlanRunLanesTest.java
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
package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.PlanComponent;
import com.eteks.sweethome3d.swing.PlanRunEditor;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.SystemsPalette;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeRunLanes;
import com.eteks.sweethome3d.viewcontroller.HomeSystems;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the runs that share a wall: the plan draws them side by side, each in its lane, keeps their
 * order around a corner, and a click on the line drawn for one of them picks that one.
 */
public class PlanRunLanesTest {
  private static final int POWER_COLOR = 0xA93226;
  private static final int COLD_COLOR = 0x2E86C1;

  private Home                     home;
  private HomeController           homeController;
  private AssistantCommandExecutor executor;
  private PlanComponent            plan;
  private String                   previousNo3D;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.home = new Home(250);
    UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    this.executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    this.plan = SystemsPalette.findPlanComponent((Component)this.homeController.getPlanController().getView());
    assertNotNull(this.plan);
    this.plan.setIconsLoadedBeforePainting(true);
    // A room of 5 m x 4 m inside walls 10 cm thick: the line of its top wall is y = -5, of its right wall x = 505
    run("{\"action\":\"add_rectangular_room\",\"name\":\"Office\",\"x\":0,\"y\":0,\"width\":500,\"depth\":400,"
        + "\"thickness\":10,\"height\":250}");
    this.plan.setScale(1);
    this.plan.setSize(this.plan.getPreferredSize());
  }

  @After
  public void tearDown() {
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private String run(String commands) {
    return this.executor.execute(AssistantCommandParser.parse("{\"commands\":[" + commands + "]}").getCommands());
  }

  private HomePieceOfFurniture addRun(String system, String points) {
    String answer = run("{\"action\":\"add_run\",\"system\":\"" + system + "\",\"points\":" + points + "}");
    assertTrue(answer, answer.contains("Added the run"));
    return this.home.getFurniture().get(this.home.getFurniture().size() - 1);
  }

  private HomeRunLanes getLanes() {
    return HomeRunLanes.getInstance(this.home, this.home.getSelectedLevel(), this.plan.getScale());
  }

  private int pixelX(double x) {
    float origin = this.plan.convertXPixelToModel(0);
    float step = this.plan.convertXPixelToModel(1000) - origin;
    return (int)Math.round((x - origin) * 1000 / step);
  }

  private int pixelY(double y) {
    float origin = this.plan.convertYPixelToModel(0);
    float step = this.plan.convertYPixelToModel(1000) - origin;
    return (int)Math.round((y - origin) * 1000 / step);
  }

  private void mouse(int id, double x, double y) {
    this.plan.dispatchEvent(new MouseEvent(this.plan, id, System.currentTimeMillis(),
        id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_DRAGGED ? InputEvent.BUTTON1_DOWN_MASK : 0,
        pixelX(x), pixelY(y), id == MouseEvent.MOUSE_PRESSED || id == MouseEvent.MOUSE_RELEASED ? 1 : 0, false,
        id == MouseEvent.MOUSE_MOVED || id == MouseEvent.MOUSE_DRAGGED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1));
  }

  private void click(double x, double y) {
    mouse(MouseEvent.MOUSE_MOVED, x, y);
    mouse(MouseEvent.MOUSE_PRESSED, x, y);
    mouse(MouseEvent.MOUSE_RELEASED, x, y);
  }

  private BufferedImage paintPlan() {
    // Without the halo and the handles of a selected run
    this.home.setSelectedItems(new ArrayList<Selectable>());
    Dimension size = this.plan.getPreferredSize();
    this.plan.setSize(size);
    BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
    Graphics2D g2D = image.createGraphics();
    g2D.setColor(Color.WHITE);
    g2D.fillRect(0, 0, size.width, size.height);
    this.plan.paint(g2D);
    g2D.dispose();
    return image;
  }

  /**
   * Returns <code>true</code> if a pixel has the hue of the red of a power cable or of the blue of a cold
   * line, even mixed with the white under the edge of a line.
   */
  private static boolean isClose(int rgb, int color) {
    int red = (rgb >> 16) & 0xFF;
    int green = (rgb >> 8) & 0xFF;
    int blue = rgb & 0xFF;
    return color == POWER_COLOR ? red - green > 45 && red - blue > 45 : blue - red > 45;
  }

  /**
   * Returns the rows of a column of pixels of an image that have a color, between two rows.
   */
  private static List<Integer> getRows(BufferedImage image, int x, int yMin, int yMax, int color) {
    List<Integer> rows = new ArrayList<Integer>();
    for (int y = yMin; y <= yMax; y++) {
      if (isClose(image.getRGB(x, y), color)) {
        rows.add(Integer.valueOf(y));
      }
    }
    return rows;
  }

  @Test
  public void testRunsOfTheSameWallAreDrawnSideBySide() {
    // A cable and a pipe on the line of the top wall
    HomePieceOfFurniture cable = addRun("electrical.power", "[[50,-5,230],[450,-5,230]]");
    BufferedImage cableAlone = paintPlan();
    // Alone, a run is drawn where its points are
    assertFalse(getLanes().isShifted(cable));
    assertFalse(getRows(cableAlone, pixelX(230), pixelY(-5) - 1, pixelY(-5) + 1, POWER_COLOR).isEmpty());

    HomePieceOfFurniture pipe = addRun("plumbing.supply", "[[100,-5,30],[400,-5,30]]");
    HomeRunLanes lanes = getLanes();
    assertTrue(lanes.isShifted(cable));
    assertTrue(lanes.isShifted(pipe));
    // The points stored with the runs didn't move
    assertEquals(-5, HomeSystems.getRunPoints(cable) [0][1], 0);
    assertEquals(-5, HomeSystems.getRunPoints(pipe) [1][1], 0);
    // Each one in its lane, 4 pixels apart on each side of the line of the wall
    float [][] cablePath = lanes.getPath(cable);
    float [][] pipePath = lanes.getPath(pipe);
    assertEquals(4, cablePath.length);
    assertEquals(HomeRunLanes.LANE_PIXELS, Math.abs(cablePath [1][1] - pipePath [1][1]), 0.01);
    assertEquals(-5, (cablePath [1][1] + pipePath [1][1]) / 2, 0.01);
    // The ends stay where they are, and the handles of the other points follow the lanes
    assertEquals(-5, cablePath [0][1], 0);
    assertEquals(50, cablePath [0][0], 0);
    assertEquals(2, lanes.getPoints(cable).length);

    // Both show in the picture of the plan, at different rows of the same column
    BufferedImage image = paintPlan();
    int column = pixelX(230);
    List<Integer> cableRows = getRows(image, column, pixelY(-5) - 8, pixelY(-5) + 8, POWER_COLOR);
    List<Integer> pipeRows = getRows(image, column, pixelY(-5) - 8, pixelY(-5) + 8, COLD_COLOR);
    assertFalse("The cable isn't drawn", cableRows.isEmpty());
    assertFalse("The pipe isn't drawn", pipeRows.isEmpty());
    assertTrue(cableRows + " " + pipeRows, Math.abs(cableRows.get(0).intValue() - pipeRows.get(0).intValue()) >= 3);
    assertEquals(pixelY(cablePath [1][1]), cableRows.get(cableRows.size() / 2).intValue(), 1);
    assertEquals(pixelY(pipePath [1][1]), pipeRows.get(pipeRows.size() / 2).intValue(), 1);

    // A click on the line drawn for each of them selects that one
    click(250, cablePath [1][1]);
    assertEquals(1, this.home.getSelectedItems().size());
    assertSame(cable, this.home.getSelectedItems().get(0));
    click(250, pipePath [1][1]);
    assertEquals(1, this.home.getSelectedItems().size());
    assertSame(pipe, this.home.getSelectedItems().get(0));
    click(250, cablePath [1][1]);
    assertSame(cable, this.home.getSelectedItems().get(0));
    // Where only the cable runs, it is the one picked on either side of the line
    click(70, -5);
    assertSame(cable, this.home.getSelectedItems().get(0));

    // The lanes are computed once as long as nothing changes, and again at an other scale
    assertSame(lanes, getLanes());
    this.plan.setScale(2);
    HomeRunLanes closerLanes = getLanes();
    assertNotSame(lanes, closerLanes);
    // The same distance on the screen: half as many centimeters
    assertEquals(HomeRunLanes.LANE_PIXELS / 2, Math.abs(closerLanes.getPath(cable) [1][1] - closerLanes.getPath(pipe) [1][1]), 0.01);
  }

  @Test
  public void testBundleKeepsItsOrderAroundCorners() {
    // Four runs of different systems along the top wall and down the right wall, one of them the other way
    HomePieceOfFurniture power = addRun("electrical.power", "[[50,-5,230],[505,-5,230],[505,300,230]]");
    HomePieceOfFurniture data = addRun("lowvoltage.data", "[[80,-5,230],[505,-5,230],[505,350,230]]");
    HomePieceOfFurniture cold = addRun("plumbing.supply", "[[505,380,30],[505,-5,30],[120,-5,30]]");
    HomePieceOfFurniture coax = addRun("lowvoltage.coax", "[[60,-5,230],[505,-5,230],[505,330,230]]");
    HomeRunLanes lanes = getLanes();
    HomePieceOfFurniture [] runs = {power, data, coax, cold};
    // In the order of the systems across the top wall, and the same order across the right wall
    double [] topRows = new double [runs.length];
    double [] rightColumns = new double [runs.length];
    for (int i = 0; i < runs.length; i++) {
      float [][] points = lanes.getPoints(runs [i]);
      assertEquals(3, points.length);
      // The corner of each one, where its two lines meet
      topRows [i] = points [1][1];
      rightColumns [i] = points [1][0];
    }
    for (int i = 1; i < runs.length; i++) {
      assertEquals("The lanes are 4 pixels apart in the top wall", HomeRunLanes.LANE_PIXELS, Math.abs(topRows [i] - topRows [i - 1]), 0.01);
      assertEquals("The lanes are 4 pixels apart in the right wall", HomeRunLanes.LANE_PIXELS, Math.abs(rightColumns [i] - rightColumns [i - 1]), 0.01);
    }
    // The run inside the corner in a wall is inside it in the other one: no line crosses an other
    boolean firstInsideTop = topRows [0] > topRows [runs.length - 1];
    boolean firstInsideRight = rightColumns [0] < rightColumns [runs.length - 1];
    assertEquals(firstInsideTop, firstInsideRight);

    // A click on the line of each one in the right wall picks it
    for (int i = 0; i < runs.length; i++) {
      click(rightColumns [i], 150);
      assertEquals(1, this.home.getSelectedItems().size());
      assertSame("Run " + i, runs [i], this.home.getSelectedItems().get(0));
    }

    // The handle of the corner of a run is where its line turns: dragged from there, its point moves
    final List<Map<String, Object>> commands = new ArrayList<Map<String, Object>>();
    this.plan.setItemEditor(new PlanRunEditor(this.home, this.plan, this.homeController.getPlanController(),
        new SystemsPalette.CommandRunner() {
          public String run(Map<String, Object> command) {
            commands.add(command);
            Map<String, Object> request = new LinkedHashMap<String, Object>();
            request.put("commands", java.util.Collections.singletonList(command));
            return executor.execute(AssistantCommandParser.parse(JSONParser.toJSON(request)).getCommands());
          }
        }));
    List<Selectable> selection = new ArrayList<Selectable>();
    selection.add(cold);
    this.home.setSelectedItems(selection);
    float [] corner = getLanes().getPoints(cold) [1];
    assertTrue(Math.abs(corner [0] - 505) > 3);
    mouse(MouseEvent.MOUSE_MOVED, corner [0], corner [1]);
    mouse(MouseEvent.MOUSE_PRESSED, corner [0], corner [1]);
    mouse(MouseEvent.MOUSE_DRAGGED, 480, 60);
    mouse(MouseEvent.MOUSE_DRAGGED, 450, 100);
    mouse(MouseEvent.MOUSE_RELEASED, 450, 100);
    assertEquals(1, commands.size());
    assertEquals("modify_run", commands.get(0).get("action"));
    float [][] moved = HomeSystems.getRunPoints(cold);
    assertEquals(450, moved [1][0], 1.5);
    assertEquals(100, moved [1][1], 1.5);
  }

  @Test
  public void testLanesOfManyRunsAreFast() {
    // 120 cables, most of them along the same walls
    StringBuilder commands = new StringBuilder();
    String [] systems = {"electrical.power", "lowvoltage.data", "lowvoltage.coax", "plumbing.supply", "lowvoltage.security"};
    for (int i = 0; i < 120; i++) {
      if (commands.length() > 0) {
        commands.append(',');
      }
      int start = 20 + (i % 12) * 30;
      commands.append("{\"action\":\"add_run\",\"system\":\"" + systems [i % systems.length] + "\",\"points\":[[" + start
          + ",-5,230],[505,-5,230],[505," + (40 + (i % 10) * 30) + ",230]]}");      if (i % 40 == 39) {
        // Fewer commands at once than a turn may run
        run(commands.toString());
        commands.setLength(0);
      }
    }
    int count = 0;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (HomeSystems.isRun(piece)) {
        count++;
      }
    }
    assertEquals(120, count);
    getLanes();
    this.plan.setScale(1.5f);
    long start = System.nanoTime();
    HomeRunLanes lanes = getLanes();
    long computed = System.nanoTime() - start;
    start = System.nanoTime();
    for (int i = 0; i < 100; i++) {
      assertSame(lanes, getLanes());
      lanes.getRunAt(300 + i, -5, 8);
    }
    long reused = System.nanoTime() - start;
    assertTrue("Lanes computed in " + computed / 1000000 + " ms", computed < 500000000L);
    assertTrue("Lanes asked 100 times in " + reused / 1000000 + " ms", reused < 500000000L);
    // A bundle that wide keeps under its largest width: its lanes come closer
    double min = Double.MAX_VALUE;
    double max = -Double.MAX_VALUE;
    for (HomePieceOfFurniture piece : this.home.getFurniture()) {
      if (HomeSystems.isRun(piece)) {
        min = Math.min(min, lanes.getPoints(piece) [1][1]);
        max = Math.max(max, lanes.getPoints(piece) [1][1]);
      }
    }
    assertTrue("Bundle " + (max - min) + " cm wide", (max - min) * 1.5 >= 44 && (max - min) * 1.5 < 280);
  }
}

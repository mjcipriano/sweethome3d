/*
 * VisitInteractionTest.java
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
package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.EventQueue;
import java.awt.event.ActionEvent;
import java.io.File;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.Camera;
import com.eteks.sweethome3d.model.CatalogDoorOrWindow;
import com.eteks.sweethome3d.model.CatalogLight;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.LightSource;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.swing.VisitInteraction;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.HomeItemIds;

/**
 * Tests the key of the virtual visit in a 3D view: a door that slides open in a few pictures and in
 * one undo step, a light, the key kept down, and the closed doors that stop the visitor.
 */
public class VisitInteractionTest {
  private Home             home;
  private HomeController   homeController;
  private JFrame           frame;
  private JPanel           view;
  private VisitInteraction interaction;
  private HomeDoorOrWindow door;
  private HomeLight        lamp;
  private String           previousNo3D;

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          try {
            createHome();
          } catch (Exception ex) {
            throw new RuntimeException(ex);
          }
        }
      });
  }

  private void createHome() throws Exception {
    this.home = new Home(250);
    UserPreferences preferences = AssistantCannedProtocolTest.createCatalogPreferences();
    this.homeController = new HomeController(this.home, preferences, new SwingViewFactory());
    this.homeController.getView();
    Content content = new com.eteks.sweethome3d.tools.URLContent(new File("dummy.png").toURI().toURL());
    this.home.addWall(new Wall(0, 0, 400, 0, 10, 250));
    this.door = new HomeDoorOrWindow(new CatalogDoorOrWindow("Pantry door", null, content, 80, 10, 200, 0, true,
        1, 0, new Sash [0], null, new float [][] {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}, true, 0, true));
    this.door.setX(200);
    this.door.setY(0);
    this.home.addPieceOfFurniture(this.door);
    this.lamp = new HomeLight(new CatalogLight(null, "Lamp", null, content, content, 30f, 30f, 150f, 0f, true,
        new LightSource [0], null, null, false, null, null));
    this.lamp.setX(50);
    this.lamp.setY(100);
    this.home.addPieceOfFurniture(this.lamp);
    // A door that slides in its wall needs no model with hinges
    AssistantCommandExecutor executor = new AssistantCommandExecutor(this.home, preferences, this.homeController);
    HomeItemIds.ensureIds(this.home);
    executor.execute(AssistantCommandParser.parse("{\"commands\":[{\"action\":\"modify_furniture\",\"ids\":[\""
        + HomeItemIds.getId(this.door) + "\"],\"type\":\"pocket\"}]}").getCommands());

    this.view = new JPanel();
    this.frame = new JFrame("Visit");
    this.frame.add(this.view);
    this.frame.setSize(400, 300);
    this.frame.setVisible(true);
    look(200, 150, true);
    this.home.setCamera(this.home.getObserverCamera());
    this.interaction = new VisitInteraction(this.home, preferences, this.homeController, this.view) {
        @Override
        protected boolean isVisitShown() {
          // Whatever window is active on the screen of the tests
          return home.getCamera() == home.getObserverCamera();
        }

        @Override
        protected void save(String preference, boolean value) {
          // The options of the user aren't the ones of a test
        }
      };
  }

  @After
  public void tearDown() throws Exception {
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          interaction.dispose();
          frame.dispose();
        }
      });
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private void look(float x, float y, boolean towardTop) {
    Camera camera = this.home.getObserverCamera();
    camera.setX(x);
    camera.setY(y);
    camera.setZ(150);
    camera.setYaw(towardTop ? (float)Math.PI : 0);
    camera.setPitch(0);
  }

  private void pressKey(final String key) throws Exception {
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          Object name = view.getInputMap(JPanel.WHEN_FOCUSED).get(KeyStroke.getKeyStroke(key));
          view.getActionMap().get(name).actionPerformed(new ActionEvent(view, ActionEvent.ACTION_PERFORMED, key));
        }
      });
  }

  private String getDoorState() throws Exception {
    final String [] state = new String [1];
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          state [0] = door.getProperty("assistantDoorStyle");
        }
      });
    return state [0];
  }

  @Test
  public void testKeyOpensTheDoorInAFewPictures() throws Exception {
    // The time for the visit to be seen
    Thread.sleep(400);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          interaction.setDoorsBlock(true);
          // The visitor walks against the closed door, and stays in front of it
          home.getObserverCamera().setY(120);
          home.getObserverCamera().setY(90);
          home.getObserverCamera().setY(60);
          home.getObserverCamera().setY(30);
          home.getObserverCamera().setY(-10);
          assertEquals(30, home.getObserverCamera().getY(), 0.01f);
        }
      });
    Thread.sleep(400);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          assertNotNull(interaction.getTarget());
          assertEquals("open Pantry door", interaction.getTarget().getLabel(false));
        }
      });
    pressKey("E");
    // Kept down, the key is one use of the door
    pressKey("E");
    pressKey("E");
    Thread.sleep(150);
    String moving = getDoorState();
    assertTrue(moving, moving.contains("\"open\":0.") );
    Thread.sleep(900);
    assertTrue(getDoorState(), getDoorState().contains("\"open\":1"));
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          assertEquals("close Pantry door", interaction.getTarget().getLabel(false));
          // The open door lets the visitor through
          home.getObserverCamera().setY(-10);
          assertEquals(-10, home.getObserverCamera().getY(), 0.01f);
          home.getObserverCamera().setY(30);
          // One undo step for all its pictures
          homeController.undo();
        }
      });
    assertFalse(getDoorState(), getDoorState().contains("\"open\":"));
  }

  @Test
  public void testVisitPutsBackWhatItChanged() throws Exception {
    final float [] power = new float [1];
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          power [0] = lamp.getPower();
          interaction.setReset(true);
          // In front of the lamp
          look(50, 250, true);
        }
      });
    Thread.sleep(400);
    pressKey("ENTER");
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          assertEquals(0, lamp.getPower(), 0.001f);
          assertEquals("Lamp on", interaction.getTarget().getLabel(false));
          // Nothing under the cross: the key moves the camera as it did
          look(350, 150, false);
        }
      });
    Thread.sleep(400);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          assertNull(interaction.getTarget());
          assertFalse(interaction.use(false));
          // The visit ends
          home.setCamera(home.getTopCamera());
        }
      });
    Thread.sleep(400);
    EventQueue.invokeAndWait(new Runnable() {
        public void run() {
          assertEquals(power [0], lamp.getPower(), 0.001f);
        }
      });
  }
}

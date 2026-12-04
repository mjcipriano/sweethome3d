/*
 * WebXRSceneDescriptionTest.java
 *
 * Sweet Home 3D, Copyright (c) 2026 Space Mushrooms <info@sweethome3d.com>
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 */
package com.eteks.sweethome3d.junit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.eteks.sweethome3d.model.CatalogDoorOrWindow;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Library;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.plugin.PluginManager;
import com.eteks.sweethome3d.plugin.webxr.WebXRPreviewPlugin;
import com.eteks.sweethome3d.plugin.webxr.WebXRSceneDescription;
import com.eteks.sweethome3d.tools.URLContent;
import com.eteks.sweethome3d.viewcontroller.JSONParser;

/**
 * Tests the description of the plan given to the WebXR viewer and the files
 * the viewer is made of.
 */
public class WebXRSceneDescriptionTest {
  @Test
  @SuppressWarnings("unchecked")
  public void testHomeWithoutLevels() throws Exception {
    Home home = new Home(250);
    home.addWall(new Wall(0, 200, 400, 200, 10, 250));
    home.addPieceOfFurniture(createDoor(200, 200));
    home.getObserverCamera().setX(100);
    home.getObserverCamera().setY(50);
    home.getObserverCamera().setZ(170);
    home.getObserverCamera().setYaw(1.5f);

    Map<String, Object> scene = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home));
    List<Object> levels = (List<Object>)scene.get("levels");
    assertEquals("One implicit level", 1, levels.size());
    assertEquals(2.5, number(levels.get(0), "height"), 1e-4);
    assertEquals(Boolean.TRUE, ((Map<String, Object>)levels.get(0)).get("floor"));

    // Lengths are in meters, the plan y axis is z
    List<Object> walls = (List<Object>)scene.get("walls");
    assertEquals(1, walls.size());
    assertEquals(0, number(walls.get(0), "x1"), 1e-4);
    assertEquals(2, number(walls.get(0), "z1"), 1e-4);
    assertEquals(4, number(walls.get(0), "x2"), 1e-4);
    assertEquals(0.1, number(walls.get(0), "thickness"), 1e-4);
    assertEquals(0, number(walls.get(0), "level"), 0);

    List<Object> openings = (List<Object>)scene.get("openings");
    assertEquals(1, openings.size());
    assertEquals(2, number(openings.get(0), "x"), 1e-4);
    assertEquals(2, number(openings.get(0), "z"), 1e-4);
    assertEquals(0.9, number(openings.get(0), "width"), 1e-4);
    assertEquals(2.1, number(openings.get(0), "height"), 1e-4);
    assertEquals(0, number(openings.get(0), "sill"), 1e-4);

    assertEquals(1, number(scene.get("start"), "x"), 1e-4);
    assertEquals(0.5, number(scene.get("start"), "z"), 1e-4);
    assertEquals(1.5, number(scene.get("start"), "yaw"), 1e-4);
    assertEquals(1.7, number(scene.get("start"), "eyeHeight"), 1e-4);
  }

  @Test
  @SuppressWarnings("unchecked")
  public void testLevels() throws Exception {
    Home home = new Home(250);
    Level ground = new Level("Ground \"floor\"", 0, 12, 250);
    Level first = new Level("First", 270, 12, 250);
    Level hidden = new Level("Hidden", 540, 12, 250);
    Level roof = new Level("Roof", 540, 12, 250);
    home.addLevel(ground);
    home.addLevel(first);
    home.addLevel(hidden);
    home.addLevel(roof);
    hidden.setViewable(false);

    home.setSelectedLevel(ground);
    home.addWall(new Wall(0, 0, 400, 0, 10, 250));
    home.addRoom(new Room(new float [][] {{0, 0}, {400, 0}, {400, 300}, {0, 300}}));
    home.setSelectedLevel(first);
    home.addWall(new Wall(0, 0, 0, 300, 20, 250));
    home.addRoom(new Room(new float [][] {{0, 0}, {400, 0}, {400, 300}, {0, 300}}));
    home.setSelectedLevel(hidden);
    home.addWall(new Wall(0, 0, 100, 100, 10, 250));
    home.setSelectedLevel(first);
    home.getObserverCamera().setZ(270 + 165);
    // As the export does, show every viewable level
    for (Level level : home.getLevels()) {
      if (level.isViewable()) {
        level.setVisible(true);
      }
    }

    // Stairs generated with the description of their flight, then made twice as wide
    com.eteks.sweethome3d.model.HomePieceOfFurniture stairs = new com.eteks.sweethome3d.model.HomePieceOfFurniture(
        new com.eteks.sweethome3d.model.CatalogPieceOfFurniture("Stairs", null, null, 200, 400, 270, true, false));
    stairs.setProperty(com.eteks.sweethome3d.viewcontroller.AssistantGeneratedModel.STAIRS_FLIGHTS_PROPERTY,
        "100.00,400.00,270.00|-50.00,-200.00,50.00,200.00,0,-1,0.00,270.00");
    stairs.setX(300);
    stairs.setY(150);
    home.addPieceOfFurniture(stairs);
    stairs.setLevel(ground);

    Map<String, Object> scene = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home));
    List<Object> levels = (List<Object>)scene.get("levels");
    assertEquals("Hidden level not exported", 3, levels.size());
    assertEquals("Ground \"floor\"", ((Map<String, Object>)levels.get(0)).get("name"));
    assertEquals(2.7, number(levels.get(1), "elevation"), 1e-4);
    assertEquals(Boolean.TRUE, ((Map<String, Object>)levels.get(1)).get("floor"));
    assertEquals("A level without room has no floor", Boolean.FALSE, ((Map<String, Object>)levels.get(2)).get("floor"));

    List<Object> allStairs = (List<Object>)scene.get("stairs");
    assertEquals(1, allStairs.size());
    assertEquals(0, number(allStairs.get(0), "level"), 0);
    assertEquals("Stairs lead to the level at their top", 1, number(allStairs.get(0), "topLevel"), 0);
    assertEquals(3, number(allStairs.get(0), "x"), 1e-4);
    assertEquals(2.7, number(allStairs.get(0), "rise"), 1e-4);
    Object flight = ((List<Object>)((Map<String, Object>)allStairs.get(0)).get("flights")).get(0);
    assertEquals("Flights follow the size of the piece", 1, number(flight, "x2"), 1e-4);
    assertEquals(-2, number(flight, "z1"), 1e-4);
    assertEquals(-1, number(flight, "uz"), 0);
    assertEquals(2.7, number(flight, "h1"), 1e-4);

    // A staircase of the catalog has no description: it's walked as one flight from its front to its back
    com.eteks.sweethome3d.model.HomePieceOfFurniture catalogStairs = new com.eteks.sweethome3d.model.HomePieceOfFurniture(
        new com.eteks.sweethome3d.model.CatalogPieceOfFurniture("Catalog staircase", null, null, 90, 300, 270, true, false));
    catalogStairs.setStaircaseCutOutShape("M0,0 v1 h1 v-1 z");
    catalogStairs.setX(600);
    catalogStairs.setY(150);
    home.addPieceOfFurniture(catalogStairs);
    catalogStairs.setLevel(ground);
    Map<String, Object> sceneWithCatalogStairs = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home));
    List<Object> bothStairs = (List<Object>)sceneWithCatalogStairs.get("stairs");
    assertEquals(2, bothStairs.size());
    assertEquals(1, number(bothStairs.get(1), "topLevel"), 0);
    List<Object> catalogFlights = (List<Object>)((Map<String, Object>)bothStairs.get(1)).get("flights");
    assertEquals(1, catalogFlights.size());
    assertEquals(0.45, number(catalogFlights.get(0), "x2"), 1e-4);
    assertEquals(1.5, number(catalogFlights.get(0), "z2"), 1e-4);
    assertEquals(-1, number(catalogFlights.get(0), "uz"), 0);
    assertEquals(0, number(catalogFlights.get(0), "h0"), 1e-4);
    assertEquals(2.7, number(catalogFlights.get(0), "h1"), 1e-4);
    home.deletePieceOfFurniture(catalogStairs);

    // What the game mode needs: the boxes of the furniture, the rooms, and keys shared with the model
    List<Object> furniture = (List<Object>)scene.get("furniture");
    assertEquals(1, furniture.size());
    assertEquals(Boolean.TRUE, ((Map<String, Object>)furniture.get(0)).get("stairs"));
    assertEquals(2, number(furniture.get(0), "width"), 1e-4);
    assertEquals(2.7, number(furniture.get(0), "height"), 1e-4);
    assertEquals(WebXRSceneDescription.getKey(stairs), ((Map<String, Object>)furniture.get(0)).get("key"));
    assertEquals(WebXRSceneDescription.getKey(stairs), ((Map<String, Object>)allStairs.get(0)).get("key"));
    assertEquals(Boolean.FALSE, ((Map<String, Object>)furniture.get(0)).get("shell"));
    // A roof or the ground built by the assistant commands isn't a box that stops the player
    catalogStairs.setProperty("assistantStructure", "roof");
    home.addPieceOfFurniture(catalogStairs);
    List<Object> furnitureWithRoof = (List<Object>)((Map<String, Object>)JSONParser.parse(
        WebXRSceneDescription.toJSON(home))).get("furniture");
    assertEquals(2, furnitureWithRoof.size());
    assertEquals(Boolean.TRUE, ((Map<String, Object>)furnitureWithRoof.get(1)).get("shell"));
    home.deletePieceOfFurniture(catalogStairs);
    catalogStairs.setProperty("assistantStructure", null);
    assertTrue(WebXRSceneDescription.getKey(stairs).matches("[A-Za-z0-9]+"));
    List<Object> rooms = (List<Object>)scene.get("rooms");
    assertEquals(2, rooms.size());
    assertEquals(1, number(rooms.get(1), "level"), 0);
    List<Object> roomPoints = (List<Object>)((Map<String, Object>)rooms.get(0)).get("points");
    assertEquals(4, roomPoints.size());
    assertEquals(4, ((Number)((List<Object>)roomPoints.get(1)).get(0)).doubleValue(), 1e-4);
    com.eteks.sweethome3d.model.HomePieceOfFurniture door = new com.eteks.sweethome3d.model.HomeDoorOrWindow(
        new com.eteks.sweethome3d.model.CatalogDoorOrWindow("Door", null, null, 90, 10, 200, 0, true, 1, 0,
            new com.eteks.sweethome3d.model.Sash [0], null, null, false, 0f, true));
    com.eteks.sweethome3d.model.HomePieceOfFurniture window = door.clone();
    window.setElevation(90);
    window.setHeight(120);
    home.addPieceOfFurniture(door);
    home.addPieceOfFurniture(window);
    door.setLevel(ground);
    window.setLevel(ground);
    List<Object> openings = (List<Object>)((Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home))).get("openings");
    assertEquals(2, openings.size());
    assertEquals(Boolean.TRUE, ((Map<String, Object>)openings.get(0)).get("door"));
    assertEquals(Boolean.FALSE, ((Map<String, Object>)openings.get(1)).get("door"));
    assertEquals(WebXRSceneDescription.getKey(door), ((Map<String, Object>)openings.get(0)).get("key"));
    home.deletePieceOfFurniture(door);
    home.deletePieceOfFurniture(window);

    List<Object> walls = (List<Object>)scene.get("walls");
    assertEquals("Wall of the hidden level not exported", 2, walls.size());
    assertEquals(0, number(walls.get(0), "level"), 0);
    assertEquals(1, number(walls.get(1), "level"), 0);
    assertEquals(2.5, number(walls.get(0), "height"), 1e-4);
    assertTrue(((Map<String, Object>)walls.get(0)).get("key").toString().startsWith("wall"));
    assertEquals("Visitor starts at the selected level", 1, number(scene.get("start"), "level"), 0);
    assertEquals("Eye height is relative to the level", 1.65, number(scene.get("start"), "eyeHeight"), 1e-4);
  }

  @Test
  @SuppressWarnings("unchecked")
  public void testWhatTheVisitKeyDoesIsDescribed() throws Exception {
    Home home = new Home(250);
    home.addWall(new Wall(0, 200, 400, 200, 10, 250));
    com.eteks.sweethome3d.model.HomePieceOfFurniture door = createDoor(200, 200);
    home.addPieceOfFurniture(door);
    // A page that can't change the home tells nothing about the key
    Map<String, Object> scene = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home));
    assertNull(scene.get("useReach"));
    assertNull(((Map<String, Object>)((List<Object>)scene.get("openings")).get(0)).get("use"));

    Map<String, String> labels = new java.util.HashMap<String, String>();
    labels.put(WebXRSceneDescription.getKey(door), "open Door");
    scene = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home, labels, 250));
    assertEquals(2.5, ((Number)scene.get("useReach")).doubleValue(), 1e-4);
    assertEquals("open Door", ((Map<String, Object>)((List<Object>)scene.get("openings")).get(0)).get("use"));
  }

  @Test
  @SuppressWarnings("unchecked")
  public void testDoorwaysLightsAndRoomNamesAreDescribed() throws Exception {
    Home home = new Home(250);
    home.addWall(new Wall(0, 200, 400, 200, 10, 250));
    com.eteks.sweethome3d.model.HomePieceOfFurniture door = createDoor(200, 200);
    home.addPieceOfFurniture(door);
    com.eteks.sweethome3d.model.Room room = new com.eteks.sweethome3d.model.Room(new float [][] {{0, 0}, {400, 0}, {400, 200}, {0, 200}});
    room.setName("Hall");
    home.addRoom(room);
    Map<String, Object> scene = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home));
    Map<String, Object> opening = (Map<String, Object>)((List<Object>)scene.get("openings")).get(0);
    // A door without sash is a doorway that is walked through, closed in the home
    assertEquals(Boolean.valueOf(((com.eteks.sweethome3d.model.HomeDoorOrWindow)door).getSashes().length == 0), opening.get("passage"));
    assertEquals(Boolean.FALSE, opening.get("open"));
    assertEquals("Hall", ((Map<String, Object>)((List<Object>)scene.get("rooms")).get(0)).get("name"));
    assertTrue(((List<Object>)scene.get("lights")).isEmpty());
    // Opened in the home, it is open in the game
    door.setProperty("assistantOpeningAngle", "90");
    scene = (Map<String, Object>)JSONParser.parse(WebXRSceneDescription.toJSON(home));
    assertEquals(Boolean.TRUE, ((Map<String, Object>)((List<Object>)scene.get("openings")).get(0)).get("open"));
  }

  @Test
  public void testViewerFilesAreWritten() throws Exception {
    File folder = Files.createTempDirectory("sh3d-webxr-test").toFile();
    try {
      File page = WebXRPreviewPlugin.writeViewer(folder, new Home());
      assertEquals("index.html", page.getName());
      String html = new String(Files.readAllBytes(page.toPath()), "UTF-8");
      assertTrue(html.contains("webxr-viewer.js"));
      // The game mode comes with the viewer
      assertTrue(html.contains("game.html"));
      String game = new String(Files.readAllBytes(new File(folder, "game.html").toPath()), "UTF-8");
      assertTrue(game.contains("webxr-game.js"));
      String gameScript = new String(Files.readAllBytes(new File(folder, "webxr-game.js").toPath()), "UTF-8");
      assertTrue(gameScript.contains("./webxr-game-physics.js"));
      assertTrue(new File(folder, "webxr-game-physics.js").isFile());
      assertTrue(gameScript.contains("./webxr-notes-ui.js"));
      assertTrue(new File(folder, "webxr-notes-ui.js").isFile());
      assertTrue(new File(folder, "webxr-notes.js").isFile());
      // What the key of the visit changes
      assertTrue(gameScript.contains("./webxr-use.js"));
      assertTrue(gameScript.contains("./webxr-game-play.js"));
      assertTrue(new File(folder, "webxr-game-play.js").isFile());
      assertTrue(gameScript.contains("./webxr-game-avatar.js"));
      assertTrue(new File(folder, "webxr-game-avatar.js").isFile());
      assertTrue(new File(folder, "webxr-use.js").isFile());
      String viewer = new String(Files.readAllBytes(new File(folder, "webxr-viewer.js").toPath()), "UTF-8");
      assertTrue(viewer.contains("./webxr-walk.js"));
      assertTrue(viewer.contains("./webxr-use.js"));
      assertTrue(new File(folder, "webxr-walk.js").length() > 0);
      assertTrue(viewer.contains("./webxr-merge.js"));
      assertTrue(new File(folder, "webxr-merge.js").length() > 0);
      JSONParser.parse(new String(Files.readAllBytes(new File(folder, "scene.json").toPath()), "UTF-8"));
    } finally {
      File [] files = folder.listFiles();
      if (files != null) {
        for (File file : files) {
          file.delete();
        }
      }
      folder.delete();
    }
  }

  /**
   * The preview is part of the application, and an older copy of the
   * plug-in left in the plug-ins folder of the user mustn't replace it.
   */
  @Test
  public void testPreviewIsBuiltIn() throws Exception {
    File folder = Files.createTempDirectory("sh3d-plugins-test").toFile();
    File oldPlugin = new File(folder, "WebXRPreview.sh3p");
    try {
      // A plug-in file with the same name as the built-in one
      java.util.zip.ZipOutputStream zip = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(oldPlugin));
      zip.putNextEntry(new java.util.zip.ZipEntry("old/ApplicationPlugin.properties"));
      zip.write(("name=WebXR Preview\nclass=com.eteks.sweethome3d.plugin.webxr.WebXRPreviewPlugin\ndescription=Old\nversion=0.0.1\n"
          + "license=GNU GPL\nprovider=Test\napplicationMinimumVersion=1.5\njavaMinimumVersion=1.5\n").getBytes("ISO-8859-1"));
      zip.closeEntry();
      zip.close();

      PluginManager manager = new PluginManager(new File [] {folder});
      int count = 0;
      for (Library library : manager.getPluginLibraries()) {
        if ("WebXR Preview".equals(library.getName())) {
          count++;
          assertEquals(PluginManager.BUILT_IN_PLUGIN_LOCATION, library.getLocation());
          // Deleting it from the preferences leaves it in place
          manager.deletePlugins(java.util.Collections.singletonList(library));
        }
      }
      assertEquals(1, count);
      assertEquals(1, manager.getPluginLibraries().size());
      assertTrue(oldPlugin.exists());
    } finally {
      oldPlugin.delete();
      folder.delete();
    }
  }

  private static HomeDoorOrWindow createDoor(float x, float y) throws Exception {
    Content content = new URLContent(new File("dummy.obj").toURI().toURL());
    HomeDoorOrWindow door = new HomeDoorOrWindow(new CatalogDoorOrWindow(null, "Door", null, content, content,
        90, 10, 210, 0, true, 0.5f, 0.5f, new Sash [0], null, null, false, null, null));
    door.setX(x);
    door.setY(y);
    return door;
  }

  @SuppressWarnings("unchecked")
  private static double number(Object map, String key) {
    return ((Number)((Map<String, Object>)map).get(key)).doubleValue();
  }
}

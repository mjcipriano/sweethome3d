/*
 * AssistantCatalogSearchTest.java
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.swing.SwingViewFactory;
import com.eteks.sweethome3d.tools.URLContent;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandExecutor;
import com.eteks.sweethome3d.viewcontroller.AssistantCommandParser;
import com.eteks.sweethome3d.viewcontroller.HomeController;

/**
 * Tests the search of the furniture catalog: letters don't match every query, and pieces with the same
 * name can be told apart.
 */
public class AssistantCatalogSearchTest {
  private String                   previousNo3D;
  private UserPreferences          preferences;
  private AssistantCommandExecutor executor;
  private List<CatalogPieceOfFurniture> bookcases = new ArrayList<CatalogPieceOfFurniture>();

  @Before
  public void setUp() throws Exception {
    this.previousNo3D = System.getProperty("com.eteks.sweethome3d.no3D");
    System.setProperty("com.eteks.sweethome3d.no3D", "true");
    this.preferences = new DefaultUserPreferences();
    Content dummy = new URLContent(new File("dummy.png").toURI().toURL());
    FurnitureCategory letters = new FurnitureCategory("Zz Letters&Numbers");
    for (String letter : new String [] {"A", "C", "E", "I", "N", "R", "T", "a", "7"}) {
      this.preferences.getFurnitureCatalog().add(letters, new CatalogPieceOfFurniture(letter, dummy, dummy, 20, 5, 30, true, false));
    }
    FurnitureCategory storage = new FurnitureCategory("Zz Storage");
    for (int i = 0; i < 3; i++) {
      CatalogPieceOfFurniture bookcase = new CatalogPieceOfFurniture(i == 2 ? null : "test#zzShelves" + i, "Zz shelves", null,
          dummy, dummy, 80 + 10 * i, 30, 180, 0, true, null, null, true, null, null);
      this.preferences.getFurnitureCatalog().add(storage, bookcase);
      this.bookcases.add(bookcase);
    }
    this.preferences.getFurnitureCatalog().add(storage, new CatalogPieceOfFurniture("test#hamper", "Zz hamper",
        "A wicker basket for the laundry", dummy, dummy, 40, 40, 60, 0, true, null, null, true, null, null));
    Home home = new Home(250);
    HomeController controller = new HomeController(home, this.preferences, new SwingViewFactory());
    controller.getView();
    this.executor = new AssistantCommandExecutor(home, this.preferences, controller);
  }

  @After
  public void tearDown() {
    if (this.previousNo3D == null) {
      System.clearProperty("com.eteks.sweethome3d.no3D");
    } else {
      System.setProperty("com.eteks.sweethome3d.no3D", this.previousNo3D);
    }
  }

  private String search(String query) {
    return this.executor.execute(AssistantCommandParser.parse(
        "{\"commands\":[{\"action\":\"search_catalog\",\"query\":\"" + query + "\"}]}").getCommands());
  }

  private boolean hasLetter(String query) {
    for (AssistantCommandExecutor.CatalogMatch match : this.executor.searchCatalog(query, false, 50)) {
      if ("Zz Letters&Numbers".equals(matchCategory(match))) {
        return true;
      }
    }
    return false;
  }

  private static String matchCategory(AssistantCommandExecutor.CatalogMatch match) {
    return match.getPiece().getCategory().getName();
  }

  @Test
  public void testLettersDontMatchEveryQuery() {
    // A letter is in most words: it isn't a match for them
    for (String query : new String [] {"rug fur sheepskin shag", "ceiling fan light", "curtain", "bypass closet sliding door panel white",
                                       "dresser drawers door", "art", "tin can"}) {
      assertFalse(query + ": " + search(query), hasLetter(query));
    }
    assertTrue(search("rug fur sheepskin shag"), search("rug fur sheepskin shag").contains("no piece of the catalog matches"));
    assertTrue(search("rug fur sheepskin shag").contains("create_furniture"));
    // Asked by its name, a letter is found, first
    assertEquals("A", this.executor.searchCatalog("A", false, 5).get(0).getPiece().getName());
    assertEquals("A", this.executor.searchCatalog("letter A", false, 5).get(0).getPiece().getName());
    assertEquals("7", this.executor.searchCatalog("7", false, 5).get(0).getPiece().getName());
  }

  @Test
  public void testWordsOfNamesThenOfDescriptions() {
    // Whole words of the name, a plural ignored, then words that start with a word of the query
    assertEquals("Zz shelves", this.executor.searchCatalog("zz shelf shelves", false, 5).get(0).getPiece().getName());
    assertEquals("Zz hamper", this.executor.searchCatalog("hamper", false, 5).get(0).getPiece().getName());
    assertEquals("Zz hamper", this.executor.searchCatalog("zz ham", false, 5).get(0).getPiece().getName());
    // The more words of the query in the name, the higher
    List<AssistantCommandExecutor.CatalogMatch> matches = this.executor.searchCatalog("big zz hamper", false, 5);
    assertEquals("Zz hamper", matches.get(0).getPiece().getName());
    assertEquals("Zz shelves", matches.get(1).getPiece().getName());
    // No name matches: the description and the tags are searched
    matches = this.executor.searchCatalog("wicker laundry basket", false, 5);
    assertEquals(1, matches.size());
    assertEquals("Zz hamper", matches.get(0).getPiece().getName());
  }

  @Test
  public void testPiecesWithTheSameNameAreToldApart() {
    String answer = search("zz shelves");
    assertTrue(answer, answer.contains("\"Zz shelves\" [\"test#zzShelves0\"]"));
    assertTrue(answer, answer.contains("\"Zz shelves\" [\"test#zzShelves1\"]"));
    // Without catalog id, its rank among the pieces of that name
    String rankedHandle = this.executor.getCatalogHandle(this.bookcases.get(2));
    assertTrue(rankedHandle, rankedHandle.matches("Zz shelves \\([123]\\)"));
    assertTrue(answer, answer.contains("\"Zz shelves\" [\"" + rankedHandle + "\"]"));
    assertTrue(answer, answer.contains("give the text between brackets as the name to get that one"));
    assertSame(this.bookcases.get(1), this.executor.findCatalogPiece("test#zzShelves1", false));
    assertSame(this.bookcases.get(0), this.executor.findCatalogPiece("TEST#zzshelves0", false));
    assertSame(this.bookcases.get(2), this.executor.findCatalogPiece(rankedHandle, false));
    // The whole form the search prints
    assertSame(this.bookcases.get(1), this.executor.findCatalogPiece("\"Zz shelves\" [\"test#zzShelves1\"]", false));
    assertSame(this.bookcases.get(0), this.executor.findCatalogPieceByHandle("Zz shelves [test#zzShelves0]"));
    assertSame(this.bookcases.get(2), this.executor.findCatalogPieceByHandle("Zz shelves [\"" + rankedHandle + "\"]"));
    assertNull(this.executor.findCatalogPieceByHandle("Zz shelves [\"test#none\"]"));
    assertNull(this.executor.findCatalogPieceByHandle("Zz shelves (7)"));
    assertNull(this.executor.findCatalogPieceByHandle("Zz hamper (1)"));
    // A piece alone with its name needs nothing more
    assertFalse(search("hamper"), search("hamper").contains("["));
    // add_furniture takes them
    String added = this.executor.execute(AssistantCommandParser.parse(
        "{\"commands\":[{\"action\":\"add_furniture\",\"name\":\"" + rankedHandle + "\",\"x\":100,\"y\":100}]}").getCommands());
    assertTrue(added, added.contains("added 1 piece of furniture"));
  }
}

/*
 * SavingAccessTest.java 29 nov. 2026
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.file.Files;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.eteks.sweethome3d.model.RecorderException;
import com.eteks.sweethome3d.tools.SavingAccess;

/**
 * Tests what is told when a file can't be written, and where the system keeps the files of a program
 * started by an application installed as a package.
 * @author Sweet Home 3D contributors
 */
public class SavingAccessTest {
  private File folder;

  @Before
  public void setUp() throws Exception {
    this.folder = Files.createTempDirectory("saving").toFile();
  }

  @After
  public void tearDown() {
    delete(this.folder);
  }

  private static void delete(File file) {
    file.setWritable(true);
    if (file.isDirectory() && !Files.isSymbolicLink(file.toPath())) {
      for (File child : file.listFiles()) {
        delete(child);
      }
    }
    file.delete();
  }

  @Test
  public void testFailureTellsItsCauseAndTheProgramToAllow() throws Exception {
    File homes = new File(this.folder, "homes");
    assertTrue(homes.mkdir());
    File home = new File(homes, "house.sh3d");
    assertNull(SavingAccess.testWrite(homes));
    assertEquals(0, homes.list().length);
    RecorderException exception = new RecorderException("Can't save file " + home,
        new FileNotFoundException(home + " (Access is denied)"));
    // The folder can be written: only the cause is told
    String text = SavingAccess.describeFailure(exception, home);
    assertEquals("Can't save file " + home + ": " + home + " (Access is denied)", text);
    assertEquals("Can't save", SavingAccess.describeFailure(new RecorderException("Can't save"), null));

    if (homes.setWritable(false) && SavingAccess.testWrite(homes) != null) {
      // Not run by an administrator, who writes everywhere
      text = SavingAccess.describeFailure(exception, home);
      assertTrue(text, text.startsWith("Can't save file " + home + ": " + home + " (Access is denied). No file can be written in " + homes));
      // Windows is told which program to allow
      assertTrue(text, text.contains(System.getProperty("os.name").startsWith("Windows")
          ? SavingAccess.getProgramFile().getPath() : "save_home with copy_to"));
      assertNotNull(SavingAccess.testWrite(new File(this.folder, "missing")));
    }
  }

  @Test
  public void testProgramOfOneVersionIsNotTheOneToAllow() {
    File root = new File(this.folder, "SweetHome3D-fork");
    // The program of a version installed beside the others has a path that changes at each update
    assertEquals(new File(root, "app/Sweet Home 3D.exe"),
        SavingAccess.getStableProgramFile(new File(root, "versions/7.41.0/Sweet Home 3D.exe")));
    assertNull(SavingAccess.getStableProgramFile(new File(root, "app/Sweet Home 3D.exe")));
    assertNull(SavingAccess.getStableProgramFile(new File("Sweet Home 3D.exe")));
    assertNull(SavingAccess.getStableProgramFile(null));
  }

  @Test
  public void testRealFileOfPackagedApplication() throws Exception {
    File localAppData = new File(this.folder, "Local");
    File root = new File(localAppData, "SweetHome3D-fork");
    File program = new File(root, "app/Sweet Home 3D.exe");
    assertTrue(program.getParentFile().mkdirs());
    Files.write(program.toPath(), new byte [] {1});
    // No package: the file is where it's seen
    assertEquals(program, SavingAccess.getRealFile(program, localAppData));
    // A package that holds another copy of that folder isn't where the file is
    File packageLocal = new File(localAppData, "Packages/Claude_1234/LocalCache/Local");
    File otherRoot = new File(packageLocal, "SweetHome3D-fork");
    assertTrue(new File(otherRoot, "app").mkdirs());
    Files.write(new File(otherRoot, "app/Sweet Home 3D.exe").toPath(), new byte [] {1});
    assertEquals(program, SavingAccess.getRealFile(program, localAppData));
    assertEquals(root, SavingAccess.getRealFile(root, localAppData));
    assertEquals(1, program.getParentFile().list().length);
    assertFalse(SavingAccess.isInPackageFolder(root));
    assertTrue(SavingAccess.isInPackageFolder(new File("C:\\Users\\me\\AppData\\Local\\Packages\\Claude_1234\\LocalCache\\Local\\SweetHome3D-fork")));
    // A file out of that folder, or in the folders of the packages, is itself
    assertEquals(this.folder, SavingAccess.getRealFile(this.folder, localAppData));
    assertEquals(otherRoot, SavingAccess.getRealFile(otherRoot, localAppData));

    // The folder seen is the one of the package, as for a program started by a packaged application
    delete(otherRoot);
    try {
      Files.createSymbolicLink(otherRoot.toPath(), root.toPath());
    } catch (Exception ex) {
      // No links here
      return;
    }
    assertEquals(new File(otherRoot, "app/Sweet Home 3D.exe"), SavingAccess.getRealFile(program, localAppData));
    assertEquals(otherRoot, SavingAccess.getRealFile(root, localAppData));
    // As a folder that doesn't exist yet
    assertEquals(new File(otherRoot, "versions/7.39.0"), SavingAccess.getRealFile(new File(root, "versions/7.39.0"), localAppData));
    assertEquals(1, program.getParentFile().list().length);
  }
}

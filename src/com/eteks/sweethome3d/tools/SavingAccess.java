/*
 * SavingAccess.java 29 nov. 2026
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
package com.eteks.sweethome3d.tools;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.UUID;

/**
 * Tells why a file couldn't be written, and which program the system should let write it.
 * <p>Under Windows, <em>Controlled folder access</em> lets only the programs it was told write in the
 * protected folders (Documents, OneDrive...), each known by the full path of its file. And a program
 * started by an application installed as a package, as Claude, sees <code>AppData\Local</code> where the
 * system keeps a copy of it for that package only: the files written there are in
 * <code>AppData\Local\Packages\<i>package</i>\LocalCache\Local</code>.</p>
 * @author Sweet Home 3D contributors
 */
public class SavingAccess {
  private SavingAccess() {
  }

  /**
   * Returns the program that runs: the launcher of a packaged application, or the one of Java.
   */
  public static File getProgramFile() {
    String applicationPath = System.getProperty("jpackage.app-path");
    if (applicationPath != null && new File(applicationPath).isFile()) {
      return new File(applicationPath);
    }
    return new File(new File(System.getProperty("java.home"), "bin"), OperatingSystem.isWindows() ? "javaw.exe" : "java");
  }

  /**
   * Returns the place where the system really keeps <code>file</code>: the same file, unless this
   * program runs under Windows from an application installed as a package and the file is in the copy
   * of <code>AppData\Local</code> kept for that package.
   */
  public static File getRealFile(File file) {
    String localAppData = OperatingSystem.isWindows() ? System.getenv("LOCALAPPDATA") : null;
    return localAppData != null ? getRealFile(file, new File(localAppData)) : file;
  }

  /**
   * Returns the place of <code>file</code> in the folder of a package of <code>localAppData</code>
   * if it's kept there, or <code>file</code>.
   */
  public static File getRealFile(File file, File localAppData) {
    String path = file.getAbsolutePath();
    String localPath = localAppData.getAbsolutePath();
    File packages = new File(localAppData, "Packages");
    if (path.length() <= localPath.length() + 1
        || !path.regionMatches(true, 0, localPath + File.separator, 0, localPath.length() + 1)
        || path.regionMatches(true, 0, packages.getAbsolutePath() + File.separator, 0, packages.getAbsolutePath().length() + 1)) {
      return file;
    }
    String relativePath = path.substring(localPath.length() + 1);
    File [] packageFolders = packages.listFiles();
    if (packageFolders == null) {
      return file;
    }
    // The closest folder that exists, where a file is written to see where the system puts it
    File folder = file.isDirectory() ? file : file.getAbsoluteFile().getParentFile();
    while (folder != null && !folder.isDirectory()) {
      folder = folder.getParentFile();
    }
    if (folder == null || folder.getAbsolutePath().length() < localPath.length()) {
      return file;
    }
    String relativeFolder = folder.getAbsolutePath().length() > localPath.length()
        ? folder.getAbsolutePath().substring(localPath.length() + 1) : "";
    File probe = new File(folder, ".sh3d-" + UUID.randomUUID() + ".tmp");
    try {
      try {
        new FileOutputStream(probe).close();
      } catch (IOException ex) {
        // Not a folder to write in: the copy that holds the same as the place seen is that place
        for (File packageFolder : packageFolders) {
          File candidate = new File(packageFolder, PACKAGE_LOCAL_FOLDER + File.separator + relativePath);
          if (file.exists() && candidate.exists() && isSameContent(file, candidate)) {
            return candidate;
          }
        }
        return file;
      }
      // The file shows in the folder of a package only if that folder is the place this program sees
      for (File packageFolder : packageFolders) {
        File local = new File(packageFolder, PACKAGE_LOCAL_FOLDER);
        if (new File(relativeFolder.length() > 0 ? new File(local, relativeFolder) : local, probe.getName()).exists()) {
          return new File(local, relativePath);
        }
      }
      return file;
    } finally {
      probe.delete();
    }
  }

  private static final String PACKAGE_LOCAL_FOLDER = "LocalCache" + File.separator + "Local";

  /**
   * Returns <code>true</code> if this program runs under Windows from an application installed as a
   * package, which sees a copy of <code>AppData\Local</code> of its own.
   */
  public static boolean isLocalAppDataRedirected() {
    String localAppData = OperatingSystem.isWindows() ? System.getenv("LOCALAPPDATA") : null;
    if (localAppData == null) {
      return false;
    }
    File probe = new File(localAppData, "sh3d-probe-" + UUID.randomUUID());
    return !getRealFile(probe, new File(localAppData)).equals(probe);
  }

  private static boolean isSameContent(File file, File other) {
    if (file.isDirectory() != other.isDirectory()) {
      return false;
    } else if (!file.isDirectory()) {
      return file.length() == other.length() && file.lastModified() == other.lastModified();
    }
    String [] names = file.list();
    String [] otherNames = other.list();
    if (names == null || otherNames == null || names.length != otherNames.length) {
      return false;
    }
    java.util.Arrays.sort(names);
    java.util.Arrays.sort(otherNames);
    return java.util.Arrays.equals(names, otherNames);
  }

  /**
   * Returns <code>true</code> if <code>file</code> is under Windows in the folders of an application
   * installed as a package: what is there is deleted with that application.
   */
  public static boolean isInPackageFolder(File file) {
    String path = file.getAbsolutePath().replace('/', '\\').toLowerCase(java.util.Locale.ENGLISH);
    return path.contains("\\appdata\\local\\packages\\") && path.contains("\\localcache\\");
  }

  /**
   * Tries to write a file in <code>folder</code>.
   * @return <code>null</code> if the file was written and deleted, why it wasn't otherwise
   */
  public static String testWrite(File folder) {
    if (folder == null || !folder.isDirectory()) {
      return "the folder " + folder + " doesn't exist";
    }
    File probe = new File(folder, ".sh3d-" + UUID.randomUUID() + ".tmp");
    try {
      new FileOutputStream(probe).close();
      return null;
    } catch (IOException ex) {
      return ex.getMessage() != null ? ex.getMessage() : ex.toString();
    } catch (SecurityException ex) {
      return ex.getMessage() != null ? ex.getMessage() : ex.toString();
    } finally {
      probe.delete();
    }
  }

  /**
   * Returns what to tell when a file couldn't be written: the messages of the exception and of its
   * causes, then, if no file can be written in the folder of <code>target</code>, what refuses it
   * and the program to allow.
   * @param target the file that couldn't be written, or <code>null</code>
   */
  public static String describeFailure(Throwable exception, File target) {
    StringBuilder text = new StringBuilder();
    for (Throwable cause = exception; cause != null && cause != cause.getCause(); cause = cause.getCause()) {
      String message = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
      if (text.indexOf(message) < 0) {
        text.append(text.length() > 0 ? ": " : "").append(message);
      }
      if (cause.getCause() == null) {
        break;
      }
    }
    File folder = target != null ? target.getAbsoluteFile().getParentFile() : null;
    if (folder != null && folder.isDirectory()) {
      String refusal = testWrite(folder);
      if (refusal != null) {
        text.append(". ").append(describeRefusal(folder, refusal));
      }
    }
    return text.toString();
  }

  /**
   * Returns the program at the path that stays the same at each update, if <code>program</code> runs from
   * the folder of one version among the ones installed side by side (<code>versions/&lt;version&gt;</code>
   * beside <code>app</code>), or <code>null</code>.
   */
  public static File getStableProgramFile(File program) {
    File versionFolder = program != null ? program.getParentFile() : null;
    File versionsFolder = versionFolder != null ? versionFolder.getParentFile() : null;
    if (versionsFolder != null && "versions".equalsIgnoreCase(versionsFolder.getName()) && versionsFolder.getParentFile() != null) {
      return new File(new File(versionsFolder.getParentFile(), "app"), program.getName());
    }
    return null;
  }

  /**
   * Returns what to tell when no file can be written in <code>folder</code>.
   * @param refusal what {@link #testWrite(File) testWrite} returned
   */
  public static String describeRefusal(File folder, String refusal) {
    File program = getRealFile(getProgramFile());
    if (OperatingSystem.isWindows()) {
      File stableProgram = getStableProgramFile(program);
      if (stableProgram != null) {
        // The path of this program changes at each update: the one to allow is the one that stays
        return "No file can be written in " + folder + " by this program (" + refusal + "). If the folder isn't read-only, "
            + "Windows \"Controlled folder access\" blocks it: it lets only the programs it was told write in Documents, "
            + "OneDrive and the other protected folders. This program runs from the folder of one version (" + program
            + "), a path that changes at each update: don't allow it. Restart the client that launches Sweet Home 3D (Claude "
            + "Desktop), then run app_restart: the application moves to " + stableProgram + ", a path that stays the same "
            + "at each update. The user allows that one once in Windows Security > Virus & threat protection > Ransomware "
            + "protection > Allow an app through Controlled folder access (or, in PowerShell run as administrator: "
            + "Add-MpPreference -ControlledFolderAccessAllowedApplications \"" + stableProgram + "\"). Then save again";
      }
      return "No file can be written in " + folder + " by this program (" + refusal + "). If the folder isn't read-only, "
          + "Windows \"Controlled folder access\" blocks it: it lets only the programs it was told write in Documents, "
          + "OneDrive and the other protected folders. The user allows this program once in Windows Security > Virus & "
          + "threat protection > Ransomware protection > Allow an app through Controlled folder access: " + program
          + " (or, in PowerShell run as administrator: Add-MpPreference -ControlledFolderAccessAllowedApplications \""
          + program + "\"). Then save again";
    } else {
      return "No file can be written in " + folder + " by this program (" + refusal + "): the user gives the right to "
          + "write in that folder, or the home is saved elsewhere (save_home with copy_to)";
    }
  }
}

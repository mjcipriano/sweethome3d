/*
 * PluginFailures.java
 *
 * Sweet Home 3D, Copyright (c) 2026 Emmanuel PUYBARET / eTeks <info@eteks.com>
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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The classes of plug-ins that failed while this program called them and that it stopped
 * calling: a plug-in written for the Java 3D view may throw an exception at each event
 * of the mouse in an other view. Each class is logged once, in one line, and listed for the user.
 * <p>A class belongs to a plug-in when it's loaded by an other class loader than the one of
 * this program and its parents, as the classes of the <code>.sh3p</code> files are. The classes
 * of this program, of its libraries and of Java are never reported here: their exceptions
 * are bugs that must show.
 */
public final class PluginFailures {
  // The description of each failure, by name of the class that failed
  private static final Map<String, String> FAILURES = new LinkedHashMap<String, String>();

  private PluginFailures() {
  }

  /**
   * Returns <code>true</code> if the class of the given <code>object</code> was loaded
   * from a plug-in.
   */
  public static boolean isPluginObject(Object object) {
    if (object == null) {
      return false;
    }
    ClassLoader classLoader = object.getClass().getClassLoader();
    if (classLoader == null) {
      // A class of Java
      return false;
    }
    for (ClassLoader loader = PluginFailures.class.getClassLoader(); loader != null; loader = loader.getParent()) {
      if (loader == classLoader) {
        return false;
      }
    }
    return true;
  }

  /**
   * Returns <code>true</code> if the class of the given <code>object</code> failed and mustn't be called anymore.
   */
  public static boolean isDisabled(Object object) {
    synchronized (FAILURES) {
      return !FAILURES.isEmpty() && object != null && FAILURES.containsKey(object.getClass().getName());
    }
  }

  /**
   * Records that the given <code>object</code> of a plug-in threw <code>ex</code>, and logs it
   * in one line the first time its class fails.
   * @param object  the object of the plug-in that was called
   * @param role    what this object is, like "mouse listener"
   * @param context where it fails, like "the OpenGL 3D view"
   * @return <code>false</code> if <code>object</code> doesn't belong to a plug-in: nothing is
   *         recorded and the caller should throw <code>ex</code> again.
   */
  public static boolean report(Object object, String role, String context, Throwable ex) {
    if (!isPluginObject(object)) {
      return false;
    }
    String className = object.getClass().getName();
    String message = null;
    synchronized (FAILURES) {
      if (!FAILURES.containsKey(className)) {
        String cause = ex.getClass().getName() + (ex.getMessage() != null ? ": " + ex.getMessage() : "");
        if (cause.length() > 200) {
          cause = cause.substring(0, 200) + "...";
        }
        message = getPluginName(className) + " fails with " + context + ": its " + role + " " + className
            + " is disabled (" + cause.replace('\n', ' ') + ")";
        FAILURES.put(className, message);
      }
    }
    if (message != null) {
      System.err.println(message);
    }
    return true;
  }

  /**
   * Returns a short name for the plug-in of a class: the name of its outer class.
   */
  private static String getPluginName(String className) {
    String name = className.substring(className.lastIndexOf('.') + 1);
    int innerClassIndex = name.indexOf('$');
    return "Plug-in " + (innerClassIndex > 0 ? name.substring(0, innerClassIndex) : name);
  }

  /**
   * Returns a line for each class of plug-in that failed, in the order they failed.
   */
  public static List<String> getFailures() {
    synchronized (FAILURES) {
      return new ArrayList<String>(FAILURES.values());
    }
  }

  /**
   * Returns the failures in a text for the user, or <code>null</code> if no plug-in failed.
   */
  public static String describe() {
    List<String> failures = getFailures();
    if (failures.isEmpty()) {
      return null;
    }
    StringBuilder text = new StringBuilder("Plug-ins that failed and are partly disabled until Sweet Home 3D starts again "
        + "(the user may remove or update them in the plugins folder):");
    for (String failure : failures) {
      text.append("\n- ").append(failure);
    }
    return text.toString();
  }

  /**
   * Forgets the failures. For tests.
   */
  public static void clear() {
    synchronized (FAILURES) {
      FAILURES.clear();
    }
  }
}

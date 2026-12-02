/*
 * AssistantFinishes.java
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
package com.eteks.sweethome3d.viewcontroller;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The finishes of the materials of furniture: what tells a mirror from polished or brushed metal,
 * glass, gloss paint and a matte surface. A piece keeps the finishes of the materials of its model
 * in a property, which the ray tracer reads to reflect the home in them.
 * @author Sweet Home 3D
 */
final class AssistantFinishes {
  /**
   * The property of a piece that holds the finishes of the materials of its model:
   * <code>name=finish,reflectivity,roughness</code> for each one, separated by semicolons.
   */
  static final String PROPERTY = "assistantFinishes";

  static final List<String> NAMES = Arrays.asList("mirror", "chrome", "polished_metal", "brushed_metal", "satin_metal",
      "glass", "frosted_glass", "gloss_paint", "ceramic", "matte", "fabric");
  /** For each finish: its reflectivity, its roughness, its shininess in the 3D view and its opacity. */
  private static final double [][] PRESETS = {
      {0.95, 0, 1, 1}, {0.85, 0.02, 1, 1}, {0.8, 0.04, 0.95, 1}, {0.6, 0.3, 0.6, 1}, {0.45, 0.5, 0.4, 1},
      {0.1, 0, 1, 0.2}, {0.05, 0.5, 0.3, 0.6}, {0.12, 0.05, 0.8, 1}, {0.18, 0.03, 0.9, 1}, {0, 1, 0, 1}, {0, 1, 0, 1}};
  /** The color of a finish that has one of its own. */
  private static final Integer [] COLORS = {0xE8ECEE, 0xD8DCE0, null, null, null, 0xDDEBEF, 0xE6EEF0, null, null, null, null};

  private AssistantFinishes() {
  }

  /**
   * Returns the name of a finish as it is kept, or <code>null</code> if it isn't one.
   */
  static String getName(Object finish) {
    if (finish == null) {
      return null;
    }
    String name = finish.toString().trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    name = "metal".equals(name) || "polished".equals(name) || "brass".equals(name) || "gold".equals(name) || "copper".equals(name)
        ? "polished_metal"
        : "brushed".equals(name) || "stainless".equals(name) || "stainless_steel".equals(name) ? "brushed_metal"
        : "satin".equals(name) ? "satin_metal" : "frosted".equals(name) ? "frosted_glass"
        : "gloss".equals(name) || "glossy".equals(name) ? "gloss_paint" : "mat".equals(name) || "flat".equals(name) ? "matte"
        : "porcelain".equals(name) ? "ceramic" : name;
    return NAMES.contains(name) || "custom".equals(name) ? name : null;
  }

  /**
   * Returns {reflectivity, roughness, shininess in the 3D view, opacity} of a finish.
   */
  static double [] getPreset(String name) {
    int index = NAMES.indexOf(name);
    return index >= 0 ? PRESETS [index].clone() : new double [] {0, 1, 0, 1};
  }

  /**
   * Returns the color a finish gives to a material that has none, or <code>null</code>.
   */
  static Integer getColor(String name) {
    int index = NAMES.indexOf(name);
    return index >= 0 ? COLORS [index] : null;
  }

  /**
   * Returns the finishes kept in a property: for the name of each material, <code>finish,reflectivity,roughness</code>.
   */
  static Map<String, String> parse(String property) {
    Map<String, String> finishes = new LinkedHashMap<String, String>();
    if (property != null) {
      for (String finish : property.split(";")) {
        int equal = finish.lastIndexOf('=');
        if (equal > 0) {
          finishes.put(finish.substring(0, equal), finish.substring(equal + 1));
        }
      }
    }
    return finishes;
  }

  /**
   * Returns the property that keeps finishes, or <code>null</code> if there is none.
   */
  static String format(Map<String, String> finishes) {
    StringBuilder property = new StringBuilder();
    for (Map.Entry<String, String> finish : finishes.entrySet()) {
      property.append(property.length() > 0 ? ";" : "").append(finish.getKey().replace(';', ' ')).append('=').append(finish.getValue());
    }
    return property.length() > 0 ? property.toString() : null;
  }

  /**
   * Returns what is kept for a finish.
   */
  static String format(String name, double reflectivity, double roughness) {
    return name + "," + Math.round(reflectivity * 1000) / 1000. + "," + Math.round(roughness * 1000) / 1000.;
  }

  /**
   * Returns the words that tell what a renderer does with a finish.
   */
  static String describe(String name, double reflectivity, double roughness) {
    return roughness <= 0.06 && reflectivity >= 0.75 ? "reflects the home as a mirror in a ray-traced picture"
        : reflectivity >= 0.3 ? "reflects the home, blurred, in a ray-traced picture"
        : reflectivity > 0 ? "shines a little in a ray-traced picture" : "doesn't shine";
  }
}

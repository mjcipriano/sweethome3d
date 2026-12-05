/*
 * AssistantDevices.java 3 dec. 2026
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
package com.eteks.sweethome3d.viewcontroller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The devices of the building systems of a home - outlets, switches, lights, low voltage, plumbing
 * connections, registers: the system each type of symbol belongs to, the load it counts for, and the
 * parts of the model that shows an outlet or a switch as the real thing, with its cover plate.
 * @author Sweet Home 3D
 */
final class AssistantDevices {
  /** The systems, each one a layer: a device has the tag of its system and the one of its trade. */
  static final List<String> SYSTEMS = Arrays.asList("electrical.power", "electrical.lighting", "electrical.low_voltage",
      "electrical.panels", "lowvoltage.data", "lowvoltage.phone", "lowvoltage.coax", "lowvoltage.fiber", "lowvoltage.security",
      "lowvoltage.audio", "lowvoltage.control", "plumbing.supply", "plumbing.dwv", "plumbing.gas", "hvac.supply", "hvac.return",
      "hvac.equipment");
  /** The layer of the low voltage of the homes made before it had its own systems: still read, not given to new work. */
  static final String OLD_LOW_VOLTAGE = "electrical.low_voltage";

  /** The colors of the cover plates. */
  static final List<String> PLATES = Arrays.asList("white", "ivory", "almond", "gray", "black", "brass", "nickel", "bronze", "stainless");
  /** The styles of a switch. */
  static final List<String> SWITCH_STYLES = Arrays.asList("toggle", "rocker", "dimmer");

  /** The distance between the centers of two devices under the same plate. */
  private static final double GANG_SPACING = 4.6;

  private AssistantDevices() {
  }

  /**
   * How a device looks: its plate, its style and the count of devices side by side under its plate.
   */
  static final class Options {
    final String  plate;
    final String  style;
    final int     gang;
    final boolean on;

    Options(String plate, String style, int gang, boolean on) {
      this.plate = plate != null ? plate : "white";
      this.style = style;
      this.gang = Math.max(1, Math.min(4, gang));
      this.on = on;
    }

    /**
     * Returns the text that tells two looks apart.
     */
    String getKey() {
      return this.plate + "/" + this.style + "/" + this.gang + "/" + this.on;
    }
  }

  /**
   * Returns the name of a plate, or <code>null</code> if it's unknown.
   */
  static String getPlate(String name) {
    if (name == null) {
      return null;
    }
    String text = name.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    if (text.equals("polished_brass") || text.equals("gold")) {
      text = "brass";
    } else if (text.equals("satin_nickel") || text.equals("brushed_nickel") || text.equals("chrome")) {
      text = "nickel";
    } else if (text.equals("oil_rubbed_bronze") || text.equals("brown")) {
      text = "bronze";
    } else if (text.equals("stainless_steel") || text.equals("steel")) {
      text = "stainless";
    } else if (text.equals("grey")) {
      text = "gray";
    } else if (text.equals("light_almond")) {
      text = "almond";
    }
    return PLATES.contains(text) ? text : null;
  }

  /**
   * Returns the style of a switch, or <code>null</code> if it's unknown.
   */
  static String getSwitchStyle(String name) {
    if (name == null) {
      return null;
    }
    String text = name.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    if (text.equals("decora") || text.equals("paddle")) {
      text = "rocker";
    } else if (text.equals("slide_dimmer") || text.equals("slider")) {
      text = "dimmer";
    }
    return SWITCH_STYLES.contains(text) ? text : null;
  }

  /**
   * Returns the system of a type of symbol, as <code>electrical.power</code>.
   */
  static String getSystem(AssistantSymbols.Type type) {
    String name = type.name;
    if (AssistantSymbols.LOW_VOLTAGE.equals(type.category)) {
      return getLowVoltageSystem(name);
    } else if (name.equals("panel")) {
      return "electrical.panels";
    } else if (name.contains("outlet") || name.equals("junction_box")) {
      return "electrical.power";
    } else if (name.contains("switch") || name.contains("light") || name.equals("fan") || name.equals("exhaust_fan")) {
      return "electrical.lighting";
    } else if (AssistantSymbols.ELECTRICAL.equals(type.category)) {
      return "electrical.power";
    } else if (name.equals("gas_stub")) {
      return "plumbing.gas";
    } else if (name.contains("drain") || name.equals("toilet_rough") || name.equals("cleanout")) {
      return "plumbing.dwv";
    } else if (AssistantSymbols.PLUMBING.equals(type.category)) {
      return "plumbing.supply";
    } else if (name.equals("return_grille") || name.equals("ceiling_return")) {
      return "hvac.return";
    } else if (isEquipment(type)) {
      return "hvac.equipment";
    } else {
      return "hvac.supply";
    }
  }

  // ---- Low voltage: data, phone, coax, fiber, security, audio and control ----

  private static String getLowVoltageSystem(String name) {
    if (name.equals("phone") || name.equals("demarc")) {
      return "lowvoltage.phone";
    } else if (name.equals("tv")) {
      return "lowvoltage.coax";
    } else if (name.equals("fiber") || name.equals("ont")) {
      return "lowvoltage.fiber";
    } else if (name.equals("keypad") || name.equals("motion_sensor") || name.equals("contact") || name.endsWith("camera")
               || name.equals("smoke_detector")) {
      return "lowvoltage.security";
    } else if (name.endsWith("speaker") || name.equals("volume_control")) {
      return "lowvoltage.audio";
    } else if (name.equals("thermostat") || name.equals("doorbell") || name.equals("chime")) {
      return "lowvoltage.control";
    }
    return "lowvoltage.data";
  }

  /**
   * Returns the system of a device of a home: the one of its type, or the low voltage layer of the
   * electrical trade for a device placed before low voltage had its own systems, which keeps it.
   */
  static String getSystem(com.eteks.sweethome3d.model.HomePieceOfFurniture piece, AssistantSymbols.Type type) {
    List<String> tags = HomeItemTags.getTags(piece);
    if (AssistantSymbols.LOW_VOLTAGE.equals(type.category) && tags.contains(OLD_LOW_VOLTAGE)) {
      return OLD_LOW_VOLTAGE;
    }
    // The system of its trade that modify_device gave it
    for (String tag : tags) {
      if (SYSTEMS.contains(tag) && tag.startsWith(type.category + ".")) {
        return tag;
      }
    }
    return getSystem(type);
  }

  /**
   * Returns the system a text names for a device of a type, or <code>null</code> if it isn't a system
   * of its trade: <code>control</code> is enough for <code>lowvoltage.control</code>.
   */
  static String getDeviceSystem(String name, AssistantSymbols.Type type) {
    String text = name.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    if (text.startsWith("low_voltage.")) {
      text = "lowvoltage." + text.substring("low_voltage.".length());
    }
    if (!text.contains(".")) {
      text = type.category + "." + text;
    }
    return SYSTEMS.contains(text) && text.startsWith(type.category + ".") && !text.equals(OLD_LOW_VOLTAGE) ? text : null;
  }

  /**
   * Returns the systems of the trade of a type of device.
   */
  static List<String> getDeviceSystems(AssistantSymbols.Type type) {
    List<String> systems = new java.util.ArrayList<String>();
    for (String system : SYSTEMS) {
      if (system.startsWith(type.category + ".") && !system.equals(OLD_LOW_VOLTAGE)) {
        systems.add(system);
      }
    }
    return systems;
  }

  /**
   * Returns <code>true</code> if a system carries low voltage.
   */
  static boolean isLowVoltage(String system) {
    return system != null && (system.startsWith("lowvoltage.") || system.startsWith(OLD_LOW_VOLTAGE));
  }

  /**
   * Returns <code>true</code> if a type of device is counted on a circuit of a panel: the electrical ones,
   * and the low voltage ones that homes fed from a circuit before they had their own systems.
   */
  static boolean isOnCircuit(AssistantSymbols.Type type) {
    return AssistantSymbols.ELECTRICAL.equals(type.category)
        || type.name.matches("smoke_detector|thermostat|doorbell|data|tv");
  }

  /**
   * Returns the usual sizes of the runs of a system, the default one first.
   */
  static List<String> getRunSizes(String system) {
    if ("lowvoltage.data".equals(system)) {
      return Arrays.asList("Cat6", "Cat6A", "Cat5e");
    } else if ("lowvoltage.phone".equals(system)) {
      return Arrays.asList("Cat3 2-pair", "Cat3 4-pair");
    } else if ("lowvoltage.coax".equals(system)) {
      return Arrays.asList("RG6", "RG6 quad", "RG11");
    } else if ("lowvoltage.fiber".equals(system)) {
      return Arrays.asList("single-mode", "multimode OM3", "multimode OM4", "duplex LC");
    } else if ("lowvoltage.security".equals(system)) {
      return Arrays.asList("alarm 22/4", "alarm 22/2", "camera Cat6");
    } else if ("lowvoltage.audio".equals(system)) {
      return Arrays.asList("speaker 16/2", "speaker 14/2", "speaker 16/4");
    } else if ("lowvoltage.control".equals(system)) {
      return Arrays.asList("thermostat 18/5", "doorbell 18/2");
    } else if (OLD_LOW_VOLTAGE.equals(system)) {
      return Arrays.asList("Cat6", "RG6", "18/2");
    } else if ("electrical.lighting".equals(system)) {
      return Arrays.asList("14/2 NM", "14/3 NM", "12/2 NM");
    } else if (system != null && system.startsWith("electrical")) {
      return Arrays.asList("14/2 NM", "12/2 NM", "14/3 NM", "12/3 NM", "10/2 NM", "10/3 NM", "8/3 NM", "6/3 NM");
    } else if ("plumbing.supply".equals(system)) {
      return Arrays.asList("1/2 in PEX", "3/4 in PEX", "1 in PEX", "1/2 in copper", "3/4 in copper");
    } else if ("plumbing.dwv".equals(system)) {
      return Arrays.asList("2 in PVC", "1 1/2 in PVC", "3 in PVC", "4 in PVC", "2 in ABS", "3 in ABS");
    } else if ("plumbing.gas".equals(system)) {
      return Arrays.asList("1/2 in gas", "3/4 in gas", "1 in gas");
    } else if ("hvac.return".equals(system)) {
      return Arrays.asList("6 in duct", "10 in duct", "12 in duct", "14 in duct", "16 in duct");
    }
    return Arrays.asList("6 in duct", "4 in duct", "8 in duct", "10 in duct", "6 in flex", "8 in flex");
  }

  /**
   * Returns {diameter in cm, color} of a low voltage cable.
   */
  static Object [] getLowVoltageCable(String system, String size) {
    String text = size != null ? size.toLowerCase(Locale.ENGLISH) : "";
    if ("lowvoltage.phone".equals(system)) {
      return new Object [] {Double.valueOf(0.5), Integer.valueOf(0xD8D2C0)};
    } else if ("lowvoltage.coax".equals(system)) {
      return new Object [] {Double.valueOf(text.contains("11") ? 1 : 0.7), Integer.valueOf(text.contains("quad") ? 0x3A3A3A : 0x1E1E1E)};
    } else if ("lowvoltage.fiber".equals(system)) {
      // Yellow for single-mode, aqua for the multimode of 50 microns
      return new Object [] {Double.valueOf(0.5), Integer.valueOf(text.contains("multi") || text.contains("om") ? 0x00B8C4 : 0xF2C200)};
    } else if ("lowvoltage.security".equals(system)) {
      return new Object [] {Double.valueOf(text.contains("cat") ? 0.6 : 0.5), Integer.valueOf(text.contains("cat") ? 0x2E6FD0 : 0xE9E9E4)};
    } else if ("lowvoltage.audio".equals(system)) {
      return new Object [] {Double.valueOf(text.contains("14") || text.contains("/4") ? 0.8 : 0.7), Integer.valueOf(0xB9B2A3)};
    } else if ("lowvoltage.control".equals(system)) {
      return new Object [] {Double.valueOf(0.5), Integer.valueOf(0x8B5A2B)};
    }
    return new Object [] {Double.valueOf(text.contains("6a") ? 0.75 : 0.6), Integer.valueOf(0x2E6FD0)};
  }

  /**
   * Returns <code>true</code> if a type of symbol is a piece of equipment of the heating and the cooling.
   */
  static boolean isEquipment(AssistantSymbols.Type type) {
    return type.name.equals("air_handler") || type.name.equals("furnace") || type.name.equals("condenser")
        || type.name.equals("attic_ladder");
  }

  /**
   * Returns <code>true</code> if a type of symbol is a switch.
   */
  static boolean isSwitch(AssistantSymbols.Type type) {
    return type.name.endsWith("switch") && !AssistantSymbols.LOW_VOLTAGE.equals(type.category);
  }

  /**
   * Returns <code>true</code> if a type of symbol is an outlet.
   */
  static boolean isOutlet(AssistantSymbols.Type type) {
    return type.name.endsWith("outlet") || type.name.startsWith("outlet");
  }

  /**
   * Returns <code>true</code> if a type of symbol is a light that a switch turns on.
   */
  static boolean isLight(AssistantSymbols.Type type) {
    return type.name.endsWith("light") || type.name.equals("fan");
  }

  /**
   * Returns <code>true</code> if a type of symbol has a cover plate whose look can be chosen.
   */
  static boolean hasPlate(AssistantSymbols.Type type) {
    return isSwitch(type) || isOutlet(type) && !type.name.equals("floor_outlet")
        || type.name.equals("data") || type.name.equals("tv") || type.name.equals("phone") || type.name.equals("fiber")
        || type.name.equals("volume_control");
  }

  /**
   * Returns the load in volt-amperes a device of a type counts for on its circuit, when it gives none:
   * 180 VA for a receptacle, as load calculations count them, and the usual power of the other ones.
   */
  static double getDefaultLoad(AssistantSymbols.Type type, int gang) {
    String name = type.name;
    if (name.equals("outlet_240")) {
      return 5000;
    } else if (isOutlet(type)) {
      return 180 * Math.max(1, name.equals("double_outlet") ? 2 : gang);
    } else if (name.equals("recessed_light")) {
      return 12;
    } else if (name.equals("ceiling_light") || name.equals("wall_light")) {
      return 60;
    } else if (name.equals("fan")) {
      return 75;
    } else if (name.equals("exhaust_fan")) {
      return 50;
    } else if (name.equals("smoke_detector") || name.equals("doorbell") || name.equals("thermostat")) {
      return 5;
    }
    return 0;
  }

  private static Map<String, Object> part(String shape, double x, double y, double z,
                                          double width, double depth, double height, int color) {
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", shape);
    part.put("x", Double.valueOf(x));
    part.put("y", Double.valueOf(y));
    part.put("z", Double.valueOf(z));
    part.put("width", Double.valueOf(width));
    part.put("depth", Double.valueOf(depth));
    part.put("height", Double.valueOf(height));
    part.put("color", String.format("#%06X", color));
    return part;
  }

  /**
   * Returns a cylinder whose axis comes out of the wall.
   */
  private static Map<String, Object> disc(double x, double y, double z, double diameter, double length, int color) {
    Map<String, Object> part = part("cylinder", x, y, z - diameter / 2, diameter, length, diameter, color);
    part.put("axis", "y");
    return part;
  }

  /**
   * Returns the color of a plate.
   */
  static int getPlateColor(String plate) {
    if ("ivory".equals(plate)) {
      return 0xEFE6CC;
    } else if ("almond".equals(plate)) {
      return 0xE4D7BC;
    } else if ("gray".equals(plate)) {
      return 0x9A9DA1;
    } else if ("black".equals(plate)) {
      return 0x1D1D1F;
    } else if ("brass".equals(plate)) {
      return 0xC9A24A;
    } else if ("nickel".equals(plate)) {
      return 0xB9BDC2;
    } else if ("bronze".equals(plate)) {
      return 0x4A3A2B;
    } else if ("stainless".equals(plate)) {
      return 0xC4C7CA;
    }
    return 0xF5F4EF;
  }

  /**
   * Returns the finish of a plate made of metal, or <code>null</code>.
   */
  private static String getPlateFinish(String plate) {
    return "brass".equals(plate) ? "polished_metal"
        : "nickel".equals(plate) || "stainless".equals(plate) ? "brushed_metal"
        : "bronze".equals(plate) ? "satin_metal" : null;
  }

  /**
   * Returns the color of the device under a plate: the one of a plastic plate, ivory or white under a metal one.
   */
  private static int getDeviceColor(String plate) {
    if ("brass".equals(plate) || "bronze".equals(plate)) {
      return 0xEFE6CC;
    } else if ("nickel".equals(plate) || "stainless".equals(plate)) {
      return 0xF5F4EF;
    }
    return getPlateColor(plate);
  }

  /**
   * Returns the parts of the model of an outlet, of a switch or of a data or TV plate as the real thing:
   * a cover plate with its screws, and under it receptacles with their slots, a toggle, a rocker or
   * a dimmer, one for each gang. <code>null</code> for the other types, shown by the parts of
   * {@link AssistantSymbols#getParts}.
   */
  static List<Map<String, Object>> getParts(AssistantSymbols.Type type, Options options) {
    if (!hasPlate(type)) {
      return null;
    }
    String name = type.name;
    List<Map<String, Object>> parts = new ArrayList<Map<String, Object>>();
    double back = -type.depth / 2;
    int gang = "double_outlet".equals(name) ? Math.max(2, options.gang) : options.gang;
    double plateWidth = 7 + GANG_SPACING * (gang - 1);
    double plateHeight = 11.5;
    double front = back + 0.5;
    int plateColor = getPlateColor(options.plate);
    int deviceColor = getDeviceColor(options.plate);
    int dark = "black".equals(options.plate) ? 0x6A6A6E : 0x2A2A2C;
    Map<String, Object> plate = part("box", 0, back + 0.25, 0, plateWidth, 0.5, plateHeight, plateColor);
    if (getPlateFinish(options.plate) != null) {
      plate.put("finish", getPlateFinish(options.plate));
      plate.put("tint", String.format("#%06X", plateColor));
    }
    parts.add(plate);
    double middle = plateHeight / 2;
    String style = isSwitch(type) ? options.style != null ? options.style : "toggle" : null;
    for (int i = 0; i < gang; i++) {
      double x = (i - (gang - 1) / 2.) * GANG_SPACING;
      boolean decora = "gfci_outlet".equals(name) || "usb_outlet".equals(name) || "rocker".equals(style) || "dimmer".equals(style);
      if (decora) {
        // The rectangular opening of a rocker, a dimmer or a GFCI receptacle
        parts.add(part("box", x, front + 0.1, middle - 3.35, 3.3, 0.2, 6.7, deviceColor));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, plateColor == deviceColor ? 0xD9D8D2 : plateColor));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, plateColor == deviceColor ? 0xD9D8D2 : plateColor));
      }
      if ("outlet".equals(name) || "double_outlet".equals(name) || "weatherproof_outlet".equals(name)) {
        // A duplex receptacle: two faces, each with two slots and the hole of the ground
        for (int j = -1; j <= 1; j += 2) {
          double center = middle + j * 1.95;
          parts.add(part("box", x, front + 0.15, center - 1.45, 3.3, 0.3, 2.9, deviceColor));
          addSlots(parts, x, front + 0.3, center, dark);
        }
        parts.add(disc(x, front + 0.05, middle, 0.6, 0.1, 0xB8B8B4));
      } else if ("gfci_outlet".equals(name)) {
        addSlots(parts, x, front + 0.2, middle + 2.15, dark);
        addSlots(parts, x, front + 0.2, middle - 2.15, dark);
        // TEST and RESET
        parts.add(part("box", x, front + 0.3, middle + 0.1, 1.5, 0.2, 0.55, 0x2A2A2C));
        parts.add(part("box", x, front + 0.3, middle - 0.65, 1.5, 0.2, 0.55, 0xB5382C));
        parts.add(part("box", x + 1.25, front + 0.25, middle - 0.1, 0.25, 0.1, 0.25, 0x3FA34D));
      } else if ("usb_outlet".equals(name)) {
        addSlots(parts, x, front + 0.2, middle + 2.15, dark);
        parts.add(part("box", x - 0.75, front + 0.25, middle - 2.3, 0.5, 0.1, 1.2, dark));
        parts.add(part("box", x + 0.75, front + 0.25, middle - 2.3, 0.5, 0.1, 1.2, dark));
      } else if ("outlet_240".equals(name)) {
        // A round receptacle with three slanted slots
        parts.add(disc(x, front + 0.2, middle, 5.4, 0.4, 0x2A2A2C));
        Map<String, Object> slot = part("box", x - 1.1, front + 0.42, middle + 0.2, 0.25, 0.05, 1.2, 0x9A9A9A);
        slot.put("roll", Double.valueOf(25));
        parts.add(slot);
        slot = part("box", x + 1.1, front + 0.42, middle + 0.2, 0.25, 0.05, 1.2, 0x9A9A9A);
        slot.put("roll", Double.valueOf(-25));
        parts.add(slot);
        parts.add(part("box", x, front + 0.42, middle - 1.7, 0.25, 0.05, 1, 0x9A9A9A));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, 0xB8B8B4));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, 0xB8B8B4));
      } else if ("data".equals(name)) {
        // A jack
        parts.add(part("box", x, front + 0.2, middle - 0.8, 1.9, 0.4, 1.6, deviceColor));
        parts.add(part("box", x, front + 0.42, middle - 0.45, 1.2, 0.05, 0.9, dark));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, 0xB8B8B4));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, 0xB8B8B4));
      } else if ("tv".equals(name)) {
        // A coaxial connector
        parts.add(disc(x, front + 0.15, middle, 1.6, 0.3, 0xB8B8B4));
        parts.add(disc(x, front + 0.6, middle, 0.9, 0.9, 0xC9A24A));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, 0xB8B8B4));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, 0xB8B8B4));
      } else if ("phone".equals(name)) {
        // A smaller jack with its tab at the bottom
        parts.add(part("box", x, front + 0.2, middle - 0.7, 1.5, 0.4, 1.4, deviceColor));
        parts.add(part("box", x, front + 0.42, middle - 0.4, 0.95, 0.05, 0.8, dark));
        parts.add(part("box", x, front + 0.42, middle - 0.62, 0.4, 0.05, 0.25, dark));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, 0xB8B8B4));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, 0xB8B8B4));
      } else if ("fiber".equals(name)) {
        // A duplex LC adapter, two square ports side by side in a blue body
        parts.add(part("box", x, front + 0.3, middle - 0.75, 2, 0.6, 1.5, 0x2F6FB5));
        parts.add(part("box", x - 0.48, front + 0.62, middle - 0.4, 0.62, 0.05, 0.8, dark));
        parts.add(part("box", x + 0.48, front + 0.62, middle - 0.4, 0.62, 0.05, 0.8, dark));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, 0xB8B8B4));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, 0xB8B8B4));
      } else if ("volume_control".equals(name)) {
        // A knob in the opening of a rocker
        parts.add(part("box", x, front + 0.1, middle - 3.35, 3.3, 0.2, 6.7, deviceColor));
        parts.add(disc(x, front + 0.75, middle, 2.4, 1.1, deviceColor));
        parts.add(part("box", x, front + 1.32, middle + 0.45, 0.22, 0.05, 0.7, dark));
        parts.add(disc(x, front + 0.05, middle + 4.2, 0.55, 0.1, plateColor == deviceColor ? 0xD9D8D2 : plateColor));
        parts.add(disc(x, front + 0.05, middle - 4.2, 0.55, 0.1, plateColor == deviceColor ? 0xD9D8D2 : plateColor));
      } else if ("toggle".equals(style)) {
        parts.add(part("box", x, front + 0.08, middle - 1.2, 1.05, 0.16, 2.4, deviceColor));
        // The lever, up when the switch is on
        Map<String, Object> lever = part("box", x, front + 0.6, middle - 0.4 + (options.on ? 0.35 : -0.35), 0.62, 1.1, 0.8, deviceColor);
        lever.put("pitch", Double.valueOf(options.on ? -24 : 24));
        parts.add(lever);
        parts.add(disc(x, front + 0.05, middle + 3, 0.55, 0.1, plateColor == deviceColor ? 0xD9D8D2 : plateColor));
        parts.add(disc(x, front + 0.05, middle - 3, 0.55, 0.1, plateColor == deviceColor ? 0xD9D8D2 : plateColor));
      } else if ("rocker".equals(style)) {
        Map<String, Object> rocker = part("box", x, front + 0.32, middle - 3.05, 2.9, 0.3, 6.1, deviceColor);
        rocker.put("pitch", Double.valueOf(options.on ? -3.5 : 3.5));
        parts.add(rocker);
      } else if ("dimmer".equals(style)) {
        parts.add(part("box", x, front + 0.22, middle - 2.4, 0.35, 0.05, 4.8, dark));
        parts.add(part("box", x, front + 0.45, middle - 0.3 + (options.on ? 1.2 : -1.6), 1.6, 0.5, 0.6, deviceColor));
      }
    }
    if ("weatherproof_outlet".equals(name)) {
      // The cover that keeps the rain out while a cord is plugged in
      Map<String, Object> cover = part("box", 0, front + 2.2, 0.4, plateWidth - 0.6, 4.4, plateHeight - 0.8, 0xCFD8DC);
      cover.put("opacity", Double.valueOf(0.35));
      parts.add(cover);
    }
    // A plate is too thin to be read in the plan: four specks give the piece the size of its drawing
    double speck = 0.06;
    for (int i = 0; i < 4; i++) {
      parts.add(part("box", (i % 2 == 0 ? -1 : 1) * (Math.max(type.width, plateWidth + 2) / 2 - speck / 2),
          (i < 2 ? -1 : 1) * (type.depth / 2 - speck / 2), middle, speck, speck, speck, plateColor));
    }
    return parts;
  }

  /**
   * Adds the two slots and the hole of the ground of a receptacle centered at the height <code>center</code>.
   */
  private static void addSlots(List<Map<String, Object>> parts, double x, double y, double center, int color) {
    parts.add(part("box", x - 0.62, y, center - 0.1, 0.16, 0.05, 0.85, color));
    parts.add(part("box", x + 0.62, y, center - 0.2, 0.16, 0.05, 1.05, color));
    parts.add(disc(x, y, center - 0.75, 0.48, 0.05, color));
  }
}

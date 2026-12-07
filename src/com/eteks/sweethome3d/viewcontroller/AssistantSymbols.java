/*
 * AssistantSymbols.java 21 nov. 2026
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

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Content;

/**
 * The electrical and plumbing symbols of the design assistant: for each type, the parts of the
 * small model that shows it in 3D, and the drawing that shows it in the plan.
 * @author Sweet Home 3D
 */
final class AssistantSymbols {
  /** A symbol fixed on a wall, its back against it: its height is the one of its center. */
  static final int WALL = 0;
  /** A symbol under the ceiling: its height is the one of its top. */
  static final int CEILING = 1;
  /** A symbol on the floor: its height is the one of its bottom. */
  static final int FLOOR = 2;

  static final String ELECTRICAL = "electrical";
  static final String PLUMBING = "plumbing";
  static final String HVAC = "hvac";
  /** The trade of the data, phone, coax, fiber, security, audio and control devices. */
  static final String LOW_VOLTAGE = "lowvoltage";

  private static final int ELECTRICAL_COLOR = 0xA93226;
  private static final int PLUMBING_COLOR = 0x1F618D;
  private static final int HVAC_COLOR = 0x1E8449;
  private static final int LOW_VOLTAGE_COLOR = 0x6C3483;
  private static final int ICON_SIZE = 96;

  /**
   * A type of symbol.
   */
  static final class Type {
    final String name;
    final String label;
    final String category;
    final int    mount;
    /** The default height in cm, or NaN for the ceiling. */
    final float  height;
    /** The size of the symbol in the plan. */
    final float  width;
    final float  depth;

    private Type(String name, String label, String category, int mount, float height, float width, float depth) {
      this.name = name;
      this.label = label;
      this.category = category;
      this.mount = mount;
      this.height = height;
      this.width = width;
      this.depth = depth;
    }
  }

  private static final Type [] TYPES = {
      new Type("outlet", "Outlet", ELECTRICAL, WALL, 30, 16, 12),
      new Type("double_outlet", "Double outlet", ELECTRICAL, WALL, 30, 16, 12),
      new Type("switch", "Switch", ELECTRICAL, WALL, 110, 16, 12),
      new Type("three_way_switch", "Three-way switch", ELECTRICAL, WALL, 110, 16, 12),
      new Type("ceiling_light", "Ceiling light", ELECTRICAL, CEILING, Float.NaN, 22, 22),
      new Type("wall_light", "Wall light", ELECTRICAL, WALL, 180, 16, 12),
      new Type("fan", "Ceiling fan", ELECTRICAL, CEILING, Float.NaN, 122, 122),
      new Type("smoke_detector", "Smoke detector", LOW_VOLTAGE, CEILING, Float.NaN, 14, 14),
      new Type("thermostat", "Thermostat", LOW_VOLTAGE, WALL, 150, 16, 10),
      new Type("data", "Data outlet", LOW_VOLTAGE, WALL, 30, 16, 12),
      new Type("tv", "TV / coax outlet", LOW_VOLTAGE, WALL, 30, 16, 12),
      new Type("panel", "Electrical panel", ELECTRICAL, WALL, 150, 36, 10),
      new Type("sink", "Sink rough-in", PLUMBING, WALL, 50, 40, 12),
      new Type("toilet_rough", "Toilet rough-in", PLUMBING, FLOOR, 0, 20, 20),
      new Type("shower_drain", "Shower drain", PLUMBING, FLOOR, 0, 14, 14),
      new Type("hose_bib", "Hose bib", PLUMBING, WALL, 45, 16, 12),
      new Type("water_heater", "Water heater", PLUMBING, FLOOR, 0, 55, 55),
      new Type("floor_drain", "Floor drain", PLUMBING, FLOOR, 0, 16, 16),
      new Type("gfci_outlet", "GFCI outlet", ELECTRICAL, WALL, 30, 16, 12),
      new Type("usb_outlet", "USB outlet", ELECTRICAL, WALL, 30, 16, 12),
      new Type("outlet_240", "240 V outlet", ELECTRICAL, WALL, 30, 16, 12),
      new Type("weatherproof_outlet", "Weatherproof outlet", ELECTRICAL, WALL, 45, 16, 12),
      new Type("floor_outlet", "Floor outlet", ELECTRICAL, FLOOR, 0, 14, 14),
      new Type("four_way_switch", "Four-way switch", ELECTRICAL, WALL, 110, 16, 12),
      new Type("recessed_light", "Recessed light", ELECTRICAL, CEILING, Float.NaN, 16, 16),
      new Type("exhaust_fan", "Exhaust fan", ELECTRICAL, CEILING, Float.NaN, 28, 28),
      new Type("doorbell", "Doorbell button", LOW_VOLTAGE, WALL, 110, 12, 10),
      new Type("supply_stub", "Hot and cold supply", PLUMBING, WALL, 50, 32, 12),
      new Type("cold_stub", "Cold supply", PLUMBING, WALL, 20, 16, 12),
      new Type("drain_stub", "Drain", PLUMBING, WALL, 45, 16, 12),
      new Type("washer_box", "Washer box", PLUMBING, WALL, 107, 28, 12),
      new Type("shower_valve", "Shower valve", PLUMBING, WALL, 122, 18, 12),
      new Type("shower_head", "Shower head", PLUMBING, WALL, 203, 16, 22),
      new Type("gas_stub", "Gas valve", PLUMBING, WALL, 20, 16, 12),
      new Type("main_shutoff", "Main water shutoff", PLUMBING, WALL, 60, 16, 12),
      new Type("cleanout", "Cleanout", PLUMBING, FLOOR, 0, 14, 14),
      new Type("manifold", "Supply manifold", PLUMBING, WALL, 120, 46, 12),
      new Type("register", "Floor register", HVAC, FLOOR, 0, 30, 10),
      new Type("wall_register", "Wall register", HVAC, WALL, 20, 30, 12),
      new Type("ceiling_register", "Ceiling register", HVAC, CEILING, Float.NaN, 30, 30),
      new Type("return_grille", "Return grille", HVAC, WALL, 35, 50, 12),
      new Type("ceiling_return", "Ceiling return grille", HVAC, CEILING, Float.NaN, 51, 36),
      new Type("air_handler", "Air handler", HVAC, FLOOR, 0, 125, 56),
      new Type("furnace", "Furnace", HVAC, FLOOR, 0, 45, 75),
      new Type("condenser", "Condenser", HVAC, FLOOR, 0, 76, 76),
      new Type("attic_ladder", "Attic ladder", HVAC, CEILING, Float.NaN, 64, 137),
      new Type("junction_box", "Junction box", ELECTRICAL, CEILING, Float.NaN, 10, 10),
      // Low voltage: the head end, then what the cables of each system end at
      new Type("media_panel", "Structured media panel", LOW_VOLTAGE, WALL, 150, 38, 10),
      new Type("patch_panel", "Patch panel", LOW_VOLTAGE, WALL, 150, 48, 12),
      new Type("network_switch", "Network switch", LOW_VOLTAGE, WALL, 140, 30, 20),
      new Type("router", "Router", LOW_VOLTAGE, WALL, 140, 26, 18),
      new Type("access_point", "Wireless access point", LOW_VOLTAGE, CEILING, Float.NaN, 20, 20),
      new Type("phone", "Phone jack", LOW_VOLTAGE, WALL, 30, 16, 12),
      new Type("demarc", "Network interface box", LOW_VOLTAGE, WALL, 120, 24, 12),
      new Type("fiber", "Fiber outlet", LOW_VOLTAGE, WALL, 30, 16, 12),
      new Type("ont", "Optical network terminal", LOW_VOLTAGE, WALL, 150, 22, 10),
      new Type("keypad", "Security keypad", LOW_VOLTAGE, WALL, 140, 14, 10),
      new Type("motion_sensor", "Motion sensor", LOW_VOLTAGE, WALL, 210, 10, 10),
      new Type("contact", "Door or window contact", LOW_VOLTAGE, WALL, 200, 10, 8),
      new Type("camera", "Camera", LOW_VOLTAGE, WALL, 240, 12, 18),
      new Type("ceiling_camera", "Ceiling camera", LOW_VOLTAGE, CEILING, Float.NaN, 14, 14),
      new Type("speaker", "Wall speaker", LOW_VOLTAGE, WALL, 150, 24, 10),
      new Type("ceiling_speaker", "Ceiling speaker", LOW_VOLTAGE, CEILING, Float.NaN, 24, 24),
      new Type("volume_control", "Volume control", LOW_VOLTAGE, WALL, 122, 16, 12),
      new Type("chime", "Doorbell chime", LOW_VOLTAGE, WALL, 200, 22, 10)};

  private AssistantSymbols() {
  }

  static Type [] getTypes() {
    return TYPES.clone();
  }

  /**
   * Returns the type with the given name, or <code>null</code>.
   */
  static Type getType(String name) {
    if (name == null) {
      return null;
    }
    String text = name.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    if (text.equals("receptacle") || text.equals("socket") || text.equals("outlets")) {
      text = "outlet";
    } else if (text.equals("quad_outlet") || text.equals("double_receptacle")) {
      text = "double_outlet";
    } else if (text.equals("3_way_switch") || text.equals("two_way_switch") || text.equals("3way_switch")) {
      text = "three_way_switch";
    } else if (text.equals("light") || text.equals("ceiling_lamp")) {
      text = "ceiling_light";
    } else if (text.equals("sconce")) {
      text = "wall_light";
    } else if (text.equals("ceiling_fan")) {
      text = "fan";
    } else if (text.equals("smoke") || text.equals("smoke_alarm")) {
      text = "smoke_detector";
    } else if (text.equals("ethernet") || text.equals("network")) {
      text = "data";
    } else if (text.equals("breaker_panel") || text.equals("electrical_panel")) {
      text = "panel";
    } else if (text.equals("sink_rough") || text.equals("sink_rough_in")) {
      text = "sink";
    } else if (text.equals("toilet") || text.equals("toilet_rough_in")) {
      text = "toilet_rough";
    } else if (text.equals("hose_bibb") || text.equals("spigot")) {
      text = "hose_bib";
    } else if (text.equals("gfci") || text.equals("gfi") || text.equals("gfi_outlet") || text.equals("gfci_receptacle")) {
      text = "gfci_outlet";
    } else if (text.equals("usb")) {
      text = "usb_outlet";
    } else if (text.equals("240v_outlet") || text.equals("dryer_outlet") || text.equals("range_outlet") || text.equals("240_outlet")) {
      text = "outlet_240";
    } else if (text.equals("exterior_outlet") || text.equals("outdoor_outlet") || text.equals("wp_outlet")) {
      text = "weatherproof_outlet";
    } else if (text.equals("floor_box")) {
      text = "floor_outlet";
    } else if (text.equals("4_way_switch") || text.equals("4way_switch")) {
      text = "four_way_switch";
    } else if (text.equals("can") || text.equals("can_light") || text.equals("recessed_can") || text.equals("downlight")) {
      text = "recessed_light";
    } else if (text.equals("bath_fan") || text.equals("bath_exhaust_fan")) {
      text = "exhaust_fan";
    } else if (text.equals("doorbell_button")) {
      text = "doorbell";
    } else if (text.equals("coax")) {
      text = "tv";
    } else if (text.equals("supply") || text.equals("supply_stubs") || text.equals("shutoffs")) {
      text = "supply_stub";
    } else if (text.equals("toilet_supply") || text.equals("cold_supply") || text.equals("ice_maker")) {
      text = "cold_stub";
    } else if (text.equals("drain") || text.equals("trap_arm")) {
      text = "drain_stub";
    } else if (text.equals("washer") || text.equals("washer_outlet_box")) {
      text = "washer_box";
    } else if (text.equals("gas") || text.equals("gas_valve")) {
      text = "gas_stub";
    } else if (text.equals("main_water_shutoff") || text.equals("water_shutoff")) {
      text = "main_shutoff";
    } else if (text.equals("floor_register") || text.equals("supply_register")) {
      text = "register";
    } else if (text.equals("return") || text.equals("return_air") || text.equals("return_air_grille")) {
      text = "return_grille";
    } else if (text.equals("ceiling_return_grille") || text.equals("return_ceiling") || text.equals("ceiling_grille")) {
      text = "ceiling_return";
    } else if (text.equals("ahu") || text.equals("air_handling_unit") || text.equals("fan_coil")) {
      text = "air_handler";
    } else if (text.equals("condensing_unit") || text.equals("heat_pump") || text.equals("ac_unit") || text.equals("outdoor_unit")) {
      text = "condenser";
    } else if (text.equals("attic_stair") || text.equals("attic_stairs") || text.equals("attic_hatch")
               || text.equals("pull_down_stair") || text.equals("pull_down_stairs") || text.equals("attic_access")) {
      text = "attic_ladder";
    } else if (text.equals("supply_manifold") || text.equals("pex_manifold")) {
      text = "manifold";
    } else if (text.equals("j_box") || text.equals("jbox") || text.equals("junction")) {
      text = "junction_box";
    } else {
      text = getLowVoltageAlias(text);
    }
    for (Type type : TYPES) {
      if (type.name.equals(text)) {
        return type;
      }
    }
    return null;
  }

  private static String getLowVoltageAlias(String text) {
    if (text.matches("phone_jack|telephone|telephone_jack|rj11")) {
      return "phone";
    } else if (text.matches("coax_outlet|tv_outlet|cable_tv|catv")) {
      return "tv";
    } else if (text.matches("fiber_outlet|fibre|fibre_outlet|fiber_jack")) {
      return "fiber";
    } else if (text.matches("optical_network_terminal|fiber_terminal")) {
      return "ont";
    } else if (text.matches("nid|network_interface|network_interface_box|network_interface_device|demarcation|demarc_box")) {
      return "demarc";
    } else if (text.matches("structured_media_panel|media_enclosure|media_box|structured_wiring_panel|low_voltage_panel|smp")) {
      return "media_panel";
    } else if (text.matches("ethernet_switch|lan_switch")) {
      return "network_switch";
    } else if (text.matches("wifi_router|modem|gateway")) {
      return "router";
    } else if (text.matches("wap|ap|wireless_access_point|wifi|wifi_access_point")) {
      return "access_point";
    } else if (text.matches("security_keypad|alarm_keypad")) {
      return "keypad";
    } else if (text.matches("motion|motion_detector|pir")) {
      return "motion_sensor";
    } else if (text.matches("door_contact|window_contact|door_sensor|window_sensor|door_window_contact")) {
      return "contact";
    } else if (text.matches("security_camera|wall_camera|cctv")) {
      return "camera";
    } else if (text.matches("dome_camera|camera_ceiling")) {
      return "ceiling_camera";
    } else if (text.matches("wall_speaker|in_wall_speaker")) {
      return "speaker";
    } else if (text.matches("in_ceiling_speaker|speaker_ceiling")) {
      return "ceiling_speaker";
    } else if (text.matches("volume|volume_knob")) {
      return "volume_control";
    } else if (text.matches("doorbell_chime|door_chime")) {
      return "chime";
    }
    return text;
  }

  static String describeTypes() {
    StringBuilder text = new StringBuilder();
    for (Type type : TYPES) {
      text.append(text.length() > 0 ? ", " : "").append(type.name);
    }
    return text.toString();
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

  private static Map<String, Object> pipe(double x, double y, double z, double diameter, double length, int color) {
    // A cylinder that comes out of the wall
    Map<String, Object> part = part("cylinder", x, y, z, diameter, length, diameter, color);
    part.put("axis", "y");
    return part;
  }

  /** The height of the motor of a ceiling fan, under its rod. */
  static final double FAN_MOTOR_HEIGHT = 12;
  /** The height of the top of the blades of a ceiling fan above its bottom. */
  static final double FAN_BLADES_TOP = 6.2;
  /** The rod of a ceiling fan under a level ceiling. */
  static final double FAN_ROD = 20;
  /** The diameter of the ball a ceiling fan hangs from under a ceiling that slopes: its upper half is in the ceiling. */
  static final double FAN_MOUNT = 12;

  /**
   * Returns the parts of a ceiling fan: its motor, its four blades and the rod it hangs from.
   * @param rod   the length of the rod from the top of the motor to the ceiling
   * @param mount <code>true</code> to end the rod in a ball whose middle is at the top of the rod, the
   *          mount of a fan under a ceiling that slopes, which shows as a dome under the slope whatever its direction
   */
  static List<Map<String, Object>> getFanParts(double rod, boolean mount) {
    List<Map<String, Object>> parts = new ArrayList<Map<String, Object>>();
    parts.add(part("cylinder", 0, 0, 0, 18, 18, FAN_MOTOR_HEIGHT, 0x8B8B8B));
    parts.add(part("cylinder", 0, 0, FAN_MOTOR_HEIGHT, 3, 3, rod, 0x8B8B8B));
    parts.add(part("box", 35, 0, 5, 52, 13, 1.2, 0x8B5E3C));
    parts.add(part("box", -35, 0, 5, 52, 13, 1.2, 0x8B5E3C));
    parts.add(part("box", 0, 35, 5, 13, 52, 1.2, 0x8B5E3C));
    parts.add(part("box", 0, -35, 5, 13, 52, 1.2, 0x8B5E3C));
    if (mount) {
      parts.add(part("sphere", 0, 0, FAN_MOTOR_HEIGHT + rod - FAN_MOUNT / 2, FAN_MOUNT, FAN_MOUNT, FAN_MOUNT, 0x8B8B8B));
    }
    return parts;
  }

  /**
   * Returns the parts of the model of a type of symbol, in the frame of a piece of furniture:
   * x to its right, y toward its front and z upward, its back at <code>-depth / 2</code>.
   */
  static List<Map<String, Object>> getParts(Type type) {
    List<Map<String, Object>> parts = new ArrayList<Map<String, Object>>();
    String name = type.name;
    double back = -type.depth / 2;
    int plate = 0xF2EFE6;
    // The height where the size of the symbol in the plan is marked
    double middle = 0;
    if ("outlet".equals(name) || "data".equals(name) || "tv".equals(name) || "phone".equals(name) || "fiber".equals(name)
        || "volume_control".equals(name)) {
      plate = "data".equals(name) ? 0xE8EEF5 : "tv".equals(name) ? 0xEDEDED : 0xF2EFE6;
      parts.add(part("box", 0, back + 0.6, 0, 7, 1.2, 11.5, plate));
      middle = 5.75;
    } else if ("double_outlet".equals(name)) {
      parts.add(part("box", 0, back + 0.6, 0, 14.5, 1.2, 11.5, plate));
      middle = 5.75;
    } else if ("switch".equals(name) || "three_way_switch".equals(name)) {
      parts.add(part("box", 0, back + 0.6, 0, 7, 1.2, 11.5, plate));
      parts.add(part("box", 0, back + 1.6, 4.25, 1.5, 0.8, 3, 0xDDDAD0));
      middle = 5.75;
    } else if ("wall_light".equals(name)) {
      plate = 0xD9D9D9;
      parts.add(part("box", 0, back + 0.75, 0, 10, 1.5, 10, plate));
      parts.add(part("sphere", 0, back + 5.5, 1, 8, 8, 8, 0xFFF6D5));
      middle = 5;
    } else if ("thermostat".equals(name)) {
      plate = 0xFAFAFA;
      parts.add(part("box", 0, back + 1.25, 0, 12, 2.5, 8, plate));
      middle = 4;
    } else if ("panel".equals(name)) {
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 60, 0x9AA0A6));
      return parts;
    } else if ("sink".equals(name)) {
      plate = 0xDADADA;
      parts.add(part("box", 0, back + 0.5, 0, 30, 1, 16, plate));
      parts.add(pipe(-10, back + 3.5, 11, 2, 5, 0xC0392B));
      parts.add(pipe(10, back + 3.5, 11, 2, 5, 0x2E86C1));
      parts.add(pipe(0, back + 4, 2, 4, 6, 0xEEEEEE));
      middle = 8;
    } else if ("hose_bib".equals(name)) {
      plate = 0xB8B8B8;
      parts.add(part("box", 0, back + 0.5, 0, 6, 1, 6, plate));
      parts.add(pipe(0, back + 5, 1.5, 3, 8, 0xB08D3C));
      parts.add(part("box", 0, back + 6, 5, 6, 1, 1, 0xC0392B));
      middle = 3;
    } else if ("ceiling_light".equals(name)) {
      parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 5, 0xFFFBEA));
      return parts;
    } else if ("fan".equals(name)) {
      return getFanParts(FAN_ROD, false);
    } else if ("smoke_detector".equals(name)) {
      parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 4, 0xFAFAFA));
      return parts;
    } else if ("toilet_rough".equals(name)) {
      parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 1, 0xF4F4F4));
      parts.add(part("cylinder", 0, 0, 0, 10, 10, 1.6, 0x333333));
      return parts;
    } else if ("shower_drain".equals(name)) {
      parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 0.6, 0xC8CCD0));
      parts.add(part("cylinder", 0, 0, 0, 5, 5, 0.8, 0x444444));
      return parts;
    } else if ("floor_drain".equals(name)) {
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 0.6, 0xC8CCD0));
      parts.add(part("cylinder", 0, 0, 0, 10, 10, 0.8, 0x555555));
      return parts;
    } else if ("water_heater".equals(name)) {
      parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 150, 0xE4E7EA));
      parts.add(part("cylinder", -12, 0, 150, 3, 3, 6, 0x2E86C1));
      parts.add(part("cylinder", 12, 0, 150, 3, 3, 6, 0xC0392B));
      return parts;
    } else if ("doorbell".equals(name)) {
      plate = 0xE6E6E2;
      parts.add(part("box", 0, back + 0.5, 0, 3.2, 1, 8, plate));
      Map<String, Object> button = pipe(0, back + 1.2, 3.2, 1.6, 0.5, 0xFFF3C4);
      button.put("glow", Double.valueOf(0.6));
      parts.add(button);
      middle = 4;
    } else if ("supply_stub".equals(name) || "cold_stub".equals(name)) {
      plate = 0xC8CCD0;
      // An escutcheon, a stub and a quarter-turn valve for each supply: hot at the left, cold at the right
      double [] places = "cold_stub".equals(name) ? new double [] {0} : new double [] {-10, 10};
      for (int i = 0; i < places.length; i++) {
        int color = places.length == 2 && i == 0 ? 0xC0392B : 0x2E86C1;
        parts.add(pipe(places [i], back + 0.2, 2.2, 5.6, 0.4, plate));
        parts.add(pipe(places [i], back + 3, 4.2, 1.6, 6, 0xB87333));
        parts.add(part("box", places [i], back + 6.5, 3.2, 2.6, 2.6, 3.6, plate));
        parts.add(part("box", places [i], back + 6.5, 6.8, 3.6, 1, 0.8, color));
      }
      middle = 5;
    } else if ("drain_stub".equals(name)) {
      plate = 0xC8CCD0;
      parts.add(pipe(0, back + 0.2, 0, 8, 0.4, plate));
      parts.add(pipe(0, back + 4, 1.9, 4.2, 8, 0xF2F2EE));
      middle = 4;
    } else if ("washer_box".equals(name)) {
      plate = 0xF0F0EC;
      parts.add(part("box", 0, back + 0.4, 0, 25, 0.8, 18, plate));
      parts.add(part("box", 0, back + 0.9, 1.5, 21, 0.2, 15, 0xD8D8D2));
      parts.add(pipe(-7, back + 2.5, 9, 2.2, 3, 0xC0392B));
      parts.add(pipe(7, back + 2.5, 9, 2.2, 3, 0x2E86C1));
      parts.add(pipe(0, back + 1.4, 3, 5, 1, 0x3A3A3A));
      middle = 9;
    } else if ("shower_valve".equals(name)) {
      plate = 0xC8CCD0;
      parts.add(pipe(0, back + 0.4, 0, 17, 0.8, plate));
      parts.add(pipe(0, back + 2.4, 5.5, 6, 3.2, plate));
      parts.add(part("box", 0, back + 4.6, 7.7, 1.6, 1.2, 8, plate));
      middle = 8.5;
    } else if ("shower_head".equals(name)) {
      plate = 0xC8CCD0;
      parts.add(pipe(0, back + 0.3, 3, 6, 0.6, plate));
      Map<String, Object> arm = pipe(0, back + 8, 4.5, 1.8, 15, plate);
      arm.put("pitch", Double.valueOf(-20));
      parts.add(arm);
      Map<String, Object> head = part("cylinder", 0, back + 16.5, 0, 10, 10, 2.4, plate);
      head.put("pitch", Double.valueOf(-25));
      parts.add(head);
      return parts;
    } else if ("gas_stub".equals(name)) {
      plate = 0xC8CCD0;
      parts.add(pipe(0, back + 0.2, 1, 5.6, 0.4, plate));
      parts.add(pipe(0, back + 3.5, 2.8, 2.2, 7, 0xE0B020));
      parts.add(part("box", 0, back + 7.5, 5, 4.2, 1.2, 1, 0xE0B020));
      middle = 4;
    } else if ("main_shutoff".equals(name)) {
      plate = 0xB87333;
      parts.add(pipe(0, back + 3, 3, 3, 6, plate));
      parts.add(part("box", 0, back + 6, 1.5, 4.5, 4.5, 6, 0xB08D3C));
      parts.add(part("box", 0, back + 9, 8, 9, 1.4, 1.2, 0xC0392B));
      middle = 5;
    } else if ("manifold".equals(name)) {
      // Two bars with their ports: hot at the left, cold at the right
      plate = 0xC8CCD0;
      parts.add(part("box", 0, back + 0.4, 0, 44, 0.8, 30, 0xE6E6E2));
      parts.add(part("box", -11, back + 2.2, 4, 3.2, 3, 22, 0xC0392B));
      parts.add(part("box", 11, back + 2.2, 4, 3.2, 3, 22, 0x2E86C1));
      for (int i = 0; i < 4; i++) {
        parts.add(pipe(-11, back + 5, 6 + i * 5, 1.6, 3, 0xB87333));
        parts.add(pipe(11, back + 5, 6 + i * 5, 1.6, 3, 0xB87333));
      }
      middle = 15;
    } else if ("cleanout".equals(name)) {
      parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 0.8, 0xF4F4F0));
      parts.add(part("box", 0, 0, 0.8, 4, 4, 0.8, 0xDDDDD8));
      return parts;
    } else if ("floor_outlet".equals(name)) {
      Map<String, Object> cover = part("cylinder", 0, 0, 0, type.width, type.depth, 0.5, 0xC9A24A);
      cover.put("finish", "brushed_metal");
      cover.put("tint", "#C9A24A");
      parts.add(cover);
      parts.add(part("cylinder", -3, 0, 0.5, 4.2, 4.2, 0.12, 0x8A6E2F));
      parts.add(part("cylinder", 3, 0, 0.5, 4.2, 4.2, 0.12, 0x8A6E2F));
      return parts;
    } else if ("recessed_light".equals(name)) {
      // A trim ring flush under the ceiling around its lamp
      parts.add(part("cylinder", 0, 0, 0.1, type.width, type.depth, 0.5, 0xFAFAF7));
      Map<String, Object> lens = part("cylinder", 0, 0, 0, 11, 11, 0.3, 0xFFF4D6);
      lens.put("glow", Double.valueOf(0.9));
      parts.add(lens);
      return parts;
    } else if ("exhaust_fan".equals(name)) {
      parts.add(part("box", 0, 0, 0.2, type.width, type.depth, 1, 0xFAFAF7));
      for (int i = -4; i <= 4; i++) {
        parts.add(part("box", 0, i * 2.6, 0, type.width - 6, 0.9, 0.3, 0xC9C9C4));
      }
      return parts;
    } else if ("register".equals(name) || "ceiling_register".equals(name)) {
      boolean ceiling = "ceiling_register".equals(name);
      parts.add(part("box", 0, 0, ceiling ? 0.2 : 0, type.width, type.depth, 0.6, ceiling ? 0xFAFAF7 : 0x8C7B62));
      int count = (int)(type.depth / 2) - 1;
      for (int i = 0; i < count; i++) {
        parts.add(part("box", 0, (i - (count - 1) / 2.) * 2, ceiling ? 0 : 0.6, type.width - 4, 0.8, 0.25, ceiling ? 0xB9B9B4 : 0x4E4436));
      }
      return parts;
    } else if ("ceiling_return".equals(name)) {
      // A grille of 20 x 14 in under the ceiling
      parts.add(part("box", 0, 0, 0.2, type.width, type.depth, 0.8, 0xFAFAF7));
      for (double y = -type.depth / 2 + 3; y < type.depth / 2 - 2; y += 2.2) {
        parts.add(part("box", 0, y, 0, type.width - 5, 0.9, 0.3, 0xC9C9C4));
      }
      return parts;
    } else if ("air_handler".equals(name)) {
      // A cabinet laid on its side: the return at its left end, the supply plenum at its right end
      parts.add(part("box", 0, 0, 0, type.width - 20, type.depth, 56, 0xD5D8DC));
      parts.add(part("box", type.width / 2 - 5, 0, 3, 10, type.depth - 6, 50, 0xA8ADB3));
      parts.add(part("box", -type.width / 2 + 5, 0, 3, 10, type.depth - 6, 50, 0x8F959C));
      parts.add(part("box", 0, type.depth / 2 - 0.3, 8, 60, 0.6, 40, 0xBFC4CA));
      return parts;
    } else if ("furnace".equals(name)) {
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 110, 0xD5D8DC));
      parts.add(part("box", 0, type.depth / 2 - 0.3, 10, type.width - 8, 0.6, 45, 0xBFC4CA));
      parts.add(part("cylinder", 0, -type.depth / 4, 110, 10, 10, 25, 0xA8ADB3));
      return parts;
    } else if ("condenser".equals(name)) {
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 78, 0x6F757B));
      parts.add(part("box", 0, 0, 78, type.width + 2, type.depth + 2, 2, 0x4F555B));
      parts.add(part("cylinder", 0, 0, 80, 56, 56, 1.2, 0x2E3236));
      return parts;
    } else if ("attic_ladder".equals(name)) {
      // The panel of the hatch under the ceiling, in its frame
      parts.add(part("box", 0, 0, 0.6, type.width + 8, type.depth + 8, 1.4, 0xF2EFE6));
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 1.2, 0xFAFAF7));
      parts.add(part("cylinder", 0, type.depth / 2 - 10, -1.2, 2.4, 2.4, 1.2, 0xB8B8B8));
      return parts;
    } else if ("junction_box".equals(name)) {
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 5.4, 0x9AA0A6));
      parts.add(part("box", 0, 0, -0.2, type.width + 1.5, type.depth + 1.5, 0.2, 0xC8CCD0));
      return parts;
    } else if (LOW_VOLTAGE.equals(type.category) && !"thermostat".equals(name) && !"doorbell".equals(name)) {
      double [] result = addLowVoltageParts(parts, type);
      if (result == null) {
        return parts;
      }
      plate = (int)result [0];
      middle = result [1];
    } else if ("wall_register".equals(name) || "return_grille".equals(name)) {
      plate = 0xF5F4EF;
      double height = "return_grille".equals(name) ? 35 : 15;
      parts.add(part("box", 0, back + 0.4, 0, type.width, 0.8, height, plate));
      for (double z = 2.5; z < height - 2; z += 2.2) {
        Map<String, Object> louver = part("box", 0, back + 1, z, type.width - 5, 0.5, 1.2, 0xDADAD4);
        louver.put("pitch", Double.valueOf(-30));
        parts.add(louver);
      }
      middle = height / 2;
    }
    // A plate on a wall is too thin to be read in the plan: four specks of half a millimeter
    // give the piece the size of its drawing
    double speck = 0.06;
    for (int i = 0; i < 4; i++) {
      parts.add(part("box", (i % 2 == 0 ? -1 : 1) * (type.width / 2 - speck / 2),
          (i < 2 ? -1 : 1) * (type.depth / 2 - speck / 2), middle, speck, speck, speck, plate));
    }
    return parts;
  }

  /**
   * Adds the parts of a low voltage device that has no cover plate.
   * @return {the color of its body, the height where its size is marked}, or <code>null</code> if its model
   *         has the size of its drawing
   */
  private static double [] addLowVoltageParts(List<Map<String, Object>> parts, Type type) {
    String name = type.name;
    double back = -type.depth / 2;
    int white = 0xF4F4F0;
    if ("media_panel".equals(name)) {
      // A steel enclosure between two studs, with its door, its vents and its latch
      parts.add(part("box", 0, 0, 0, 36, 9, 76, 0xEDEDE8));
      parts.add(part("box", 0, 4.6, 2, 33, 0.3, 72, 0xFAFAF7));
      for (int i = 0; i < 5; i++) {
        parts.add(part("box", 0, 4.8, 6 + i * 1.6, 22, 0.1, 0.6, 0xB9BDC2));
        parts.add(part("box", 0, 4.8, 63 + i * 1.6, 22, 0.1, 0.6, 0xB9BDC2));
      }
      parts.add(part("box", 14, 4.9, 36, 1.2, 0.5, 4, 0x9AA0A6));
      return null;
    } else if ("patch_panel".equals(name)) {
      // A panel of 12 ports on a wall bracket
      parts.add(part("box", 0, back + 0.5, 0, 48, 1, 9, 0x2A2A2C));
      parts.add(part("box", 0, back + 5, 2.3, 44, 8, 4.4, 0x1D1D1F));
      for (int i = 0; i < 12; i++) {
        parts.add(part("box", (i - 5.5) * 3.3 + (i < 6 ? -0.8 : 0.8), back + 9.05, 3.5, 1.6, 0.1, 1.4, 0xC8CCD0));
        parts.add(part("box", (i - 5.5) * 3.3 + (i < 6 ? -0.8 : 0.8), back + 9.05, 5.4, 1.6, 0.1, 0.6, 0xF4F4F0));
      }
      return new double [] {0x2A2A2C, 4.5};
    } else if ("network_switch".equals(name) || "router".equals(name)) {
      // On a small shelf
      boolean router = "router".equals(name);
      parts.add(part("box", 0, 0, 0, type.width, type.depth, 1.2, 0xE6E6E2));
      double width = type.width - 4;
      double depth = type.depth - 5;
      parts.add(part("box", 0, 0.5, 1.2, width, depth, router ? 3.4 : 4.4, router ? 0x26282B : 0x2E3A46));
      double front = 0.5 + depth / 2;
      if (router) {
        parts.add(part("box", -width / 2 + 1.5, 0.5 - depth / 2 + 1, 4.6, 1, 1, 13, 0x26282B));
        parts.add(part("box", width / 2 - 1.5, 0.5 - depth / 2 + 1, 4.6, 1, 1, 13, 0x26282B));
        for (int i = 0; i < 4; i++) {
          Map<String, Object> led = part("box", -4.5 + i * 3, front + 0.05, 2.7, 0.8, 0.1, 0.4, 0x4FD06A);
          led.put("glow", Double.valueOf(0.8));
          parts.add(led);
        }
      } else {
        for (int i = 0; i < 8; i++) {
          parts.add(part("box", -width / 2 + 3 + i * 2.6, front + 0.05, 2.2, 1.7, 0.1, 1.5, 0xC8CCD0));
          Map<String, Object> led = part("box", -width / 2 + 3 + i * 2.6, front + 0.05, 4.2, 0.6, 0.1, 0.4, 0x4FD06A);
          led.put("glow", Double.valueOf(0.8));
          parts.add(led);
        }
      }
      return null;
    } else if ("access_point".equals(name)) {
      // A disc under the ceiling with its light
      parts.add(part("cylinder", 0, 0, 0.6, type.width, type.depth, 2.8, 0xFAFAF7));
      parts.add(part("cylinder", 0, 0, 0.1, 17, 17, 0.5, 0xF1F1EC));
      Map<String, Object> led = part("cylinder", 0, 5, 0, 1.4, 1.4, 0.1, 0x6FB7F0);
      led.put("glow", Double.valueOf(0.9));
      parts.add(led);
      return null;
    } else if ("ceiling_camera".equals(name)) {
      // A dark dome under its base
      parts.add(part("cylinder", 0, 0, 4.2, 13, 13, 2.6, 0xFAFAF7));
      Map<String, Object> dome = part("sphere", 0, 0, 0, 9.5, 9.5, 8, 0x23272B);
      dome.put("finish", "polished_metal");
      dome.put("tint", "#23272B");
      parts.add(dome);
      return null;
    } else if ("ceiling_speaker".equals(name)) {
      // A round grille flush under the ceiling
      parts.add(part("cylinder", 0, 0, 0.15, type.width, type.depth, 0.7, 0xFAFAF7));
      parts.add(part("cylinder", 0, 0, 0, 20.5, 20.5, 0.2, 0xDCDCD6));
      parts.add(part("cylinder", 0, 0, -0.05, 6, 6, 0.1, 0xCDCDC7));
      return null;
    } else if ("demarc".equals(name)) {
      // A gray box with its lid, its latch and the conduit that comes from the street
      parts.add(part("box", 0, back + 4, 4, 22, 8, 28, 0x9AA0A6));
      parts.add(part("box", 0, back + 8.1, 6, 19.5, 0.3, 24, 0xA8ADB3));
      parts.add(part("box", 8.4, back + 8.4, 17, 1, 0.5, 3, 0x6F757B));
      parts.add(part("cylinder", -5, back + 4, 0, 2.6, 2.6, 4, 0x8B9197));
      return new double [] {0x9AA0A6, 18};
    } else if ("ont".equals(name)) {
      // A white box with its lights, the fiber that comes in and the cable that leaves
      parts.add(part("box", 0, back + 2, 3, 20, 4, 26, white));
      parts.add(part("box", 0, back + 4.05, 20, 13, 0.1, 4.5, 0xE2E2DC));
      for (int i = 0; i < 4; i++) {
        Map<String, Object> led = part("box", -4.5 + i * 3, back + 4.05, 15, 0.9, 0.1, 0.9, 0x4FD06A);
        led.put("glow", Double.valueOf(0.8));
        parts.add(led);
      }
      parts.add(part("cylinder", -6, back + 2, 0, 0.7, 0.7, 3, 0xF2C200));
      parts.add(part("cylinder", 5, back + 2, 0, 0.9, 0.9, 3, 0x2E6FD0));
      return new double [] {white, 16};
    } else if ("keypad".equals(name)) {
      parts.add(part("box", 0, back + 1.2, 0, 12, 2.4, 14, white));
      parts.add(part("box", 0, back + 2.45, 9.2, 9.4, 0.1, 3.4, 0x26323A));
      for (int row = 0; row < 4; row++) {
        for (int column = 0; column < 3; column++) {
          parts.add(part("box", (column - 1) * 3, back + 2.5, 1.2 + row * 1.9, 2.1, 0.2, 1.3, 0xC9CCD0));
        }
      }
      return new double [] {white, 7};
    } else if ("motion_sensor".equals(name)) {
      parts.add(part("box", 0, back + 2, 0, 6.5, 4, 9.5, white));
      parts.add(part("box", 0, back + 4.1, 1.2, 4.6, 0.3, 4.2, 0xD5DDE5));
      Map<String, Object> led = part("box", 0, back + 4.05, 7.2, 0.7, 0.1, 0.7, 0xD9483B);
      led.put("glow", Double.valueOf(0.6));
      parts.add(led);
      return new double [] {white, 4.75};
    } else if ("contact".equals(name)) {
      // The switch on the frame and its magnet on the leaf
      parts.add(part("box", -2.2, back + 0.65, 0, 5, 1.3, 1.5, white));
      parts.add(part("box", 2.7, back + 0.65, 0, 3.4, 1.3, 1.5, white));
      return new double [] {white, 0.75};
    } else if ("camera".equals(name)) {
      // A bullet camera on its arm
      parts.add(pipe(0, back + 0.4, 3, 7, 0.8, white));
      parts.add(pipe(0, back + 2.8, 5.7, 1.6, 4.4, 0xDADAD4));
      parts.add(pipe(0, back + 10, 3.5, 6, 11, white));
      parts.add(pipe(0, back + 15.6, 4.3, 4.4, 0.3, 0x1D1D1F));
      parts.add(part("box", 0, back + 11.5, 9.3, 6.6, 9, 0.4, 0xE6E6E2));
      return new double [] {white, 6.5};
    } else if ("speaker".equals(name)) {
      // An in-wall speaker: its frame and its grille
      parts.add(part("box", 0, back + 0.4, 0, 22, 0.8, 32, 0xFAFAF7));
      parts.add(part("box", 0, back + 0.9, 1.5, 19, 0.3, 29, 0xE2E2DC));
      parts.add(pipe(0, back + 1.1, 4, 14, 0.15, 0xD3D3CD));
      parts.add(pipe(0, back + 1.1, 22, 5, 0.15, 0xD3D3CD));
      return new double [] {0xFAFAF7, 16};
    } else if ("chime".equals(name)) {
      parts.add(part("box", 0, back + 2.5, 0, 20, 5, 13, 0xF4F1E8));
      for (int i = 0; i < 5; i++) {
        parts.add(part("box", 0, back + 5.05, 3 + i * 1.8, 14, 0.1, 0.7, 0xCFC9B8));
      }
      return new double [] {0xF4F1E8, 6.5};
    }
    // A smoke detector
    parts.add(part("cylinder", 0, 0, 0, type.width, type.depth, 4, 0xFAFAFA));
    return null;
  }

  /**
   * Draws a low voltage device in the plan, and returns <code>false</code> if a type isn't one of them.
   */
  private static boolean drawLowVoltage(Canvas canvas, Type type) {
    String name = type.name;
    float back = -type.depth / 2;
    if ("phone".equals(name)) {
      // A filled triangle, where a data outlet is an empty one
      canvas.triangle(-5.5f, back + 0.4f, 5.5f, back + 0.4f, 0, 4.5f);
    } else if ("fiber".equals(name)) {
      canvas.line(-7.4f, back + 0.4f, -0.6f, back + 0.4f);
      canvas.line(-0.6f, back + 0.4f, -4, 2.6f);
      canvas.line(-4, 2.6f, -7.4f, back + 0.4f);
      canvas.text("F", 1.6f, -4.2f, 6);
    } else if ("volume_control".equals(name)) {
      canvas.line(0, back, 0, -3.6f);
      canvas.ring(0, 0.9f, 4.5f);
      canvas.stroke = 0.75f;
      canvas.text("V", -1.5f, -1.4f, 4.6f);
    } else if ("media_panel".equals(name)) {
      // The box where the cables come home: a panel cut in three bays
      canvas.stroke = 1.5f;
      canvas.rectangle(-18, -4, 18, 4);
      canvas.line(-6, -4, -6, 4);
      canvas.line(6, -4, 6, 4);
      canvas.disc(-12, 0, 1.5f);
      canvas.disc(0, 0, 1.5f);
      canvas.disc(12, 0, 1.5f);
    } else if ("patch_panel".equals(name)) {
      // A row of ports
      canvas.stroke = 1.5f;
      canvas.rectangle(-23, back + 0.8f, 23, back + 9.2f);
      for (int i = 0; i < 6; i++) {
        canvas.disc(-17.5f + i * 7, back + 5, 1.5f);
      }
    } else if ("network_switch".equals(name) || "router".equals(name)) {
      canvas.rectangle(-type.width / 2 + 1, -type.depth / 2 + 1, type.width / 2 - 1, type.depth / 2 - 1);
      if ("router".equals(name)) {
        canvas.text("R", -2.7f, -4, 8);
      } else {
        canvas.text("SW", -6.3f, -4, 8);
      }
    } else if ("access_point".equals(name)) {
      canvas.ring(0, 0, 9);
      canvas.text("AP", -4.7f, -3, 6);
    } else if ("demarc".equals(name)) {
      canvas.stroke = 1;
      canvas.rectangle(-11, back + 0.6f, 11, 4.8f);
      canvas.text("NID", -6.6f, -3.1f, 5.4f);
    } else if ("ont".equals(name)) {
      canvas.stroke = 0.9f;
      canvas.rectangle(-10, back + 0.5f, 10, 4.2f);
      canvas.text("ONT", -5.9f, -2.6f, 4.8f);
    } else if ("keypad".equals(name)) {
      canvas.rectangle(-6, back + 0.4f, 6, 4.2f);
      canvas.text("K", -1.7f, -2.8f, 5);
    } else if ("motion_sensor".equals(name)) {
      // What it watches: a sector from its lens
      canvas.disc(0, back + 1.6f, 1.5f);
      canvas.line(0, back + 1.6f, -4.3f, 4.2f);
      canvas.line(0, back + 1.6f, 4.3f, 4.2f);
      canvas.line(-4.3f, 4.2f, 4.3f, 4.2f);
    } else if ("contact".equals(name)) {
      canvas.rectangle(-4.5f, back + 0.5f, 0.3f, 0.4f);
      canvas.rectangle(1.2f, back + 0.5f, 4.5f, 0.4f);
    } else if ("camera".equals(name)) {
      canvas.line(0, back, 0, -5);
      canvas.rectangle(-3.6f, -5, 3.6f, 1.5f);
      canvas.line(-1.5f, 1.5f, -5, 8);
      canvas.line(1.5f, 1.5f, 5, 8);
    } else if ("ceiling_camera".equals(name)) {
      canvas.ring(0, 0, 6.2f);
      canvas.rectangle(-3.4f, -1.8f, 0.6f, 1.8f);
      canvas.triangle(0.6f, 0, 3.6f, -2.2f, 3.6f, 2.2f);
    } else if ("speaker".equals(name)) {
      canvas.stroke = 1;
      canvas.rectangle(-11, back + 0.4f, 11, 4.2f);
      canvas.text("SP", -3.9f, -2.8f, 5);
    } else if ("ceiling_speaker".equals(name)) {
      canvas.ring(0, 0, 11);
      canvas.text("SP", -6.3f, -4, 8);
    } else if ("chime".equals(name)) {
      canvas.stroke = 1;
      canvas.rectangle(-10, back + 0.4f, 10, 4.2f);
      canvas.text("CH", -3.9f, -2.8f, 5);
    } else {
      return false;
    }
    return true;
  }

  /**
   * Returns the picture that draws a type of symbol in the plan, seen from the top,
   * the back of the symbol at its top.
   */
  static Content createPlanIcon(Type type) throws IOException {
    return createPlanIcon(type, null);
  }

  /**
   * Returns the picture that draws a type of symbol in the plan.
   * @param style the style of a switch, a dimmer being drawn with its own letters, or <code>null</code>
   */
  static Content createPlanIcon(Type type, String style) throws IOException {
    return createPlanIcon(type, style, false);
  }

  /**
   * Returns the picture that draws a type of symbol in the plan.
   * @param flippedText <code>true</code> to write its letters upside down, for a symbol turned half a
   *        turn in the plan, where they are read upright
   */
  static Content createPlanIcon(Type type, String style, boolean flippedText) throws IOException {
    Canvas canvas = new Canvas(type.width, type.depth, PLUMBING.equals(type.category) ? PLUMBING_COLOR
        : HVAC.equals(type.category) ? HVAC_COLOR : LOW_VOLTAGE.equals(type.category) ? LOW_VOLTAGE_COLOR : ELECTRICAL_COLOR);
    canvas.flippedText = flippedText;
    String name = type.name;
    float back = -type.depth / 2;
    if (drawLowVoltage(canvas, type)) {
      // Drawn
    } else if ("outlet".equals(name) || "double_outlet".equals(name)) {
      canvas.ring(0, 0, 5);
      canvas.line(-1.8f, back, -1.8f, 5.2f);
      canvas.line(1.8f, back, 1.8f, 5.2f);
      if ("double_outlet".equals(name)) {
        canvas.line(-4.6f, -1.8f, 4.6f, -1.8f);
        canvas.line(-4.6f, 1.8f, 4.6f, 1.8f);
      }
    } else if ("gfci_outlet".equals(name) || "usb_outlet".equals(name) || "weatherproof_outlet".equals(name)
               || "outlet_240".equals(name)) {
      // A receptacle with the letters that tell its kind beside it
      canvas.ring(-3.6f, -0.6f, 3.6f);
      canvas.line(-4.9f, back, -4.9f, 3.2f);
      canvas.line(-2.3f, back, -2.3f, 3.2f);
      if ("outlet_240".equals(name)) {
        canvas.line(-3.6f, back, -3.6f, 3.2f);
      }
      canvas.text("gfci_outlet".equals(name) ? "GFI" : "usb_outlet".equals(name) ? "USB"
          : "outlet_240".equals(name) ? "240" : "WP", 0.6f, -2.6f, 4.4f);
    } else if ("floor_outlet".equals(name)) {
      canvas.rectangle(-6, -6, 6, 6);
      canvas.ring(0, 0, 4);
      canvas.line(-1.4f, -3.8f, -1.4f, 3.8f);
      canvas.line(1.4f, -3.8f, 1.4f, 3.8f);
    } else if (name.endsWith("switch")) {
      // S, S3, S4 or SD as on an electrical drawing, on a tick that stands on the wall
      String letters = "dimmer".equals(style) ? "SD" : "three_way_switch".equals(name) ? "S3"
          : "four_way_switch".equals(name) ? "S4" : "S";
      canvas.line(0, back, 0, back + 2);
      canvas.text(letters, letters.length() == 1 ? -2.2f : -4.6f, -3.2f, 7);
    } else if ("recessed_light".equals(name)) {
      canvas.ring(0, 0, 7);
      canvas.ring(0, 0, 4);
    } else if ("exhaust_fan".equals(name)) {
      canvas.rectangle(-13, -13, 13, 13);
      canvas.ring(0, 0, 8.5f);
      canvas.line(-6, -6, 6, 6);
      canvas.line(-6, 6, 6, -6);
    } else if ("doorbell".equals(name)) {
      canvas.line(0, back, 0, -3);
      canvas.ring(0, 0, 3);
      canvas.disc(0, 0, 1.2f);
    } else if ("supply_stub".equals(name) || "cold_stub".equals(name)) {
      canvas.line(-type.width / 2 + 1, back + 0.6f, type.width / 2 - 1, back + 0.6f);
      if ("supply_stub".equals(name)) {
        canvas.ring(-10, 0, 3);
        canvas.text("H", -11.6f, -2.2f, 4.4f);
        canvas.ring(10, 0, 3);
        canvas.text("C", 8.5f, -2.2f, 4.4f);
      } else {
        canvas.ring(0, 0, 3.6f);
        canvas.text("C", -1.5f, -2.2f, 4.4f);
      }
    } else if ("drain_stub".equals(name)) {
      canvas.line(-6, back + 0.6f, 6, back + 0.6f);
      canvas.ring(0, 0.5f, 4);
      canvas.disc(0, 0.5f, 1.6f);
    } else if ("washer_box".equals(name)) {
      canvas.rectangle(-12.5f, back + 0.6f, 12.5f, 4.5f);
      canvas.text("W", -2.4f, -3, 6);
    } else if ("shower_valve".equals(name)) {
      canvas.line(0, back, 0, -4.5f);
      canvas.ring(0, 0, 4.5f);
      canvas.line(-4.5f, 0, 4.5f, 0);
    } else if ("shower_head".equals(name)) {
      canvas.line(0, back, 0, 2);
      canvas.ring(0, 5.5f, 4.5f);
      canvas.disc(0, 5.5f, 1.2f);
    } else if ("gas_stub".equals(name)) {
      canvas.line(0, back, 0, -4.5f);
      canvas.ring(0, 0, 4.5f);
      canvas.text("G", -1.6f, -2.4f, 4.8f);
    } else if ("main_shutoff".equals(name)) {
      // The two triangles of a valve
      canvas.line(-6, -3.5f, 6, 3.5f);
      canvas.line(6, 3.5f, 6, -3.5f);
      canvas.line(6, -3.5f, -6, 3.5f);
      canvas.line(-6, 3.5f, -6, -3.5f);
      canvas.line(0, 0, 0, back);
    } else if ("manifold".equals(name)) {
      canvas.rectangle(-22, back + 0.6f, 22, 5);
      canvas.text("M", -3, -3, 6.5f);
    } else if ("cleanout".equals(name)) {
      canvas.ring(0, 0, 6);
      canvas.text("CO", -4, -2.4f, 4.8f);
    } else if ("register".equals(name) || "wall_register".equals(name) || "ceiling_register".equals(name)) {
      // A supply register: a rectangle with its two diagonals
      float halfWidth = type.width / 2 - 1;
      float halfDepth = Math.min(type.depth / 2 - 1, "ceiling_register".equals(name) ? 14 : 4);
      float center = "wall_register".equals(name) ? back + halfDepth + 0.6f : 0;
      canvas.rectangle(-halfWidth, center - halfDepth, halfWidth, center + halfDepth);
      canvas.line(-halfWidth, center - halfDepth, halfWidth, center + halfDepth);
      canvas.line(-halfWidth, center + halfDepth, halfWidth, center - halfDepth);
    } else if ("return_grille".equals(name)) {
      // A return: a rectangle with one diagonal
      canvas.rectangle(-24, back + 0.6f, 24, back + 8.6f);
      canvas.line(-24, back + 8.6f, 24, back + 0.6f);
    } else if ("ceiling_return".equals(name)) {
      canvas.rectangle(-type.width / 2 + 1, -type.depth / 2 + 1, type.width / 2 - 1, type.depth / 2 - 1);
      canvas.line(-type.width / 2 + 1, type.depth / 2 - 1, type.width / 2 - 1, -type.depth / 2 + 1);
    } else if ("air_handler".equals(name) || "furnace".equals(name) || "condenser".equals(name)) {
      canvas.rectangle(-type.width / 2 + 1, -type.depth / 2 + 1, type.width / 2 - 1, type.depth / 2 - 1);
      if ("condenser".equals(name)) {
        canvas.ring(0, 0, 28);
      }
      canvas.text("air_handler".equals(name) ? "AH" : "furnace".equals(name) ? "F" : "CU",
          "furnace".equals(name) ? -5 : -11, -8, 16);
    } else if ("attic_ladder".equals(name)) {
      canvas.rectangle(-type.width / 2 + 1, -type.depth / 2 + 1, type.width / 2 - 1, type.depth / 2 - 1);
      for (float y = -type.depth / 2 + 16; y < type.depth / 2 - 8; y += 15) {
        canvas.line(-type.width / 2 + 9, y, type.width / 2 - 9, y);
      }
      canvas.line(-type.width / 2 + 9, -type.depth / 2 + 8, -type.width / 2 + 9, type.depth / 2 - 8);
      canvas.line(type.width / 2 - 9, -type.depth / 2 + 8, type.width / 2 - 9, type.depth / 2 - 8);
    } else if ("junction_box".equals(name)) {
      canvas.rectangle(-4.4f, -4.4f, 4.4f, 4.4f);
      canvas.text("J", -1.3f, -2.6f, 5.2f);
    } else if ("wall_light".equals(name)) {
      canvas.line(0, back, 0, -4.5f);
      canvas.ring(0, 0, 4.5f);
      canvas.line(-3.2f, -3.2f, 3.2f, 3.2f);
      canvas.line(-3.2f, 3.2f, 3.2f, -3.2f);
    } else if ("thermostat".equals(name)) {
      canvas.rectangle(-6, back + 0.4f, 6, 3);
      canvas.line(-2.5f, -2.6f, 2.5f, -2.6f);
      canvas.line(0, -2.6f, 0, 1.4f);
    } else if ("data".equals(name)) {
      canvas.line(-5.5f, back + 0.4f, 5.5f, back + 0.4f);
      canvas.line(5.5f, back + 0.4f, 0, 4.5f);
      canvas.line(0, 4.5f, -5.5f, back + 0.4f);
    } else if ("tv".equals(name)) {
      canvas.rectangle(-5, back + 0.4f, 5, 1.5f);
      canvas.line(0, 1.5f, -3.5f, 5.5f);
      canvas.line(0, 1.5f, 3.5f, 5.5f);
    } else if ("panel".equals(name)) {
      canvas.triangle(-17, -4, 17, -4, -17, 4);
      canvas.rectangle(-17, -4, 17, 4);
    } else if ("sink".equals(name)) {
      canvas.line(-19, back + 0.6f, 19, back + 0.6f);
      canvas.ring(-10, -1, 2.5f);
      canvas.ring(10, -1, 2.5f);
      canvas.ring(0, 1, 3.5f);
      canvas.line(-2.5f, 1, 2.5f, 1);
      canvas.line(0, -1.5f, 0, 3.5f);
    } else if ("hose_bib".equals(name)) {
      canvas.line(0, back, 0, -2);
      canvas.ring(0, 1, 3);
      canvas.line(0, 4, 0, 5.2f);
      canvas.line(-4, 5.2f, 4, 5.2f);
    } else if ("ceiling_light".equals(name)) {
      canvas.ring(0, 0, 9.5f);
      canvas.line(-6.7f, -6.7f, 6.7f, 6.7f);
      canvas.line(-6.7f, 6.7f, 6.7f, -6.7f);
    } else if ("fan".equals(name)) {
      canvas.line(12, 0, 57, 0);
      canvas.line(-12, 0, -57, 0);
      canvas.line(0, 12, 0, 57);
      canvas.line(0, -12, 0, -57);
      canvas.ring(0, 0, 10);
    } else if ("smoke_detector".equals(name)) {
      canvas.ring(0, 0, 6.3f);
      canvas.disc(0, 0, 2);
    } else if ("toilet_rough".equals(name)) {
      canvas.ring(0, 0, 9);
      canvas.ring(0, 0, 4.5f);
      canvas.disc(-6.8f, 0, 1);
      canvas.disc(6.8f, 0, 1);
    } else if ("shower_drain".equals(name)) {
      canvas.ring(0, 0, 6.2f);
      canvas.line(-4.4f, -4.4f, 4.4f, 4.4f);
      canvas.line(-4.4f, 4.4f, 4.4f, -4.4f);
    } else if ("floor_drain".equals(name)) {
      canvas.rectangle(-7.4f, -7.4f, 7.4f, 7.4f);
      canvas.ring(0, 0, 5);
      canvas.disc(0, 0, 1.5f);
    } else if ("water_heater".equals(name)) {
      canvas.ring(0, 0, 26);
      canvas.ring(0, 0, 6);
      canvas.ring(-12, -14, 3);
      canvas.ring(12, -14, 3);
    }
    return AssistantGeneratedModel.storeFile("symbol", ".png", canvas.toPng());
  }

  /**
   * A drawing made of lines, circles and filled shapes, in the frame of a piece seen from the top.
   */
  private static final class Canvas {
    private final float          width;
    private final float          depth;
    private float                stroke;
    private final int            color;
    private final List<float []> shapes = new ArrayList<float []>();
    private boolean              flippedText;

    Canvas(float width, float depth, int color) {
      this.width = width;
      this.depth = depth;
      this.color = color;
      this.stroke = Math.max(0.7f, Math.max(width, depth) * 0.055f);
    }

    void line(float x1, float y1, float x2, float y2) {
      this.shapes.add(new float [] {0, x1, y1, x2, y2});
    }

    void ring(float x, float y, float radius) {
      this.shapes.add(new float [] {1, x, y, radius});
    }

    void disc(float x, float y, float radius) {
      this.shapes.add(new float [] {2, x, y, radius});
    }

    void triangle(float x1, float y1, float x2, float y2, float x3, float y3) {
      this.shapes.add(new float [] {3, x1, y1, x2, y2, x3, y3});
    }

    /**
     * Writes capital letters and digits with strokes, from the left of their top.
     * @param size the height of the letters
     */
    void text(String text, float x, float y, float size) {
      float unit = size / 6;
      // Turned half a turn around its middle
      float centerX = x + ((text.length() - 1) * 5.4f + 4) * unit / 2;
      float centerY = y + size / 2;
      int sign = this.flippedText ? -1 : 1;
      for (int i = 0; i < text.length(); i++) {
        String strokes = getStrokes(text.charAt(i));
        if (strokes != null) {
          for (String stroke : strokes.split("\\|")) {
            String [] points = stroke.trim().split(" ");
            for (int j = 0; j + 1 < points.length; j++) {
              String [] point = points [j].split(",");
              String [] next = points [j + 1].split(",");
              line(centerX + sign * (x + Float.parseFloat(point [0]) * unit - centerX),
                  centerY + sign * (y + Float.parseFloat(point [1]) * unit - centerY),
                  centerX + sign * (x + Float.parseFloat(next [0]) * unit - centerX),
                  centerY + sign * (y + Float.parseFloat(next [1]) * unit - centerY));
            }
          }
        }
        x += 5.4f * unit;
      }
    }

    /**
     * Returns the strokes of a character in a grid 4 wide and 6 high, each one a list of points.
     */
    private static String getStrokes(char c) {
      switch (c) {
        case 'S' : return "4,1 3,0 1,0 0,1 0,2 1,3 3,3 4,4 4,5 3,6 1,6 0,5";
        case '3' : return "0,1 1,0 3,0 4,1 4,2 3,3 1.5,3|3,3 4,4 4,5 3,6 1,6 0,5";
        case '4' : return "3,6 3,0 0,4 4,4";
        case 'D' : return "0,0 0,6 2.5,6 4,4.5 4,1.5 2.5,0 0,0";
        case 'G' : return "4,1 3,0 1,0 0,1 0,5 1,6 3,6 4,5 4,3 2,3";
        case 'F' : return "4,0 0,0 0,6|0,3 3,3";
        case 'I' : return "2,0 2,6|1,0 3,0|1,6 3,6";
        case 'W' : return "0,0 1,6 2,2 3,6 4,0";
        case 'P' : return "0,6 0,0 3,0 4,1 4,2 3,3 0,3";
        case 'T' : return "0,0 4,0|2,0 2,6";
        case 'U' : return "0,0 0,5 1,6 3,6 4,5 4,0";
        case 'B' : return "0,0 0,6 3,6 4,5 4,4 3,3 0,3|3,3 4,2 4,1 3,0 0,0";
        case '2' : return "0,1 1,0 3,0 4,1 4,2 0,6 4,6";
        case '0' :
        case 'O' : return "1,0 3,0 4,1 4,5 3,6 1,6 0,5 0,1 1,0";
        case 'C' : return "4,1 3,0 1,0 0,1 0,5 1,6 3,6 4,5";
        case 'H' : return "0,0 0,6|4,0 4,6|0,3 4,3";
        case 'M' : return "0,6 0,0 2,3.5 4,0 4,6";
        case 'N' : return "0,6 0,0 4,6 4,0";
        case 'A' : return "0,6 2,0 4,6|1,3.8 3,3.8";
        case 'K' : return "0,0 0,6|4,0 0,3.2 4,6";
        case 'R' : return "0,6 0,0 3,0 4,1 4,2 3,3 0,3|2,3 4,6";
        case 'V' : return "0,0 2,6 4,0";
        default : return null;
      }
    }

    void rectangle(float x1, float y1, float x2, float y2) {
      line(x1, y1, x2, y1);
      line(x2, y1, x2, y2);
      line(x2, y2, x1, y2);
      line(x1, y2, x1, y1);
    }

    private boolean contains(float [] shape, float x, float y) {
      float half = this.stroke / 2;
      switch ((int)shape [0]) {
        case 0 : {
          float dx = shape [3] - shape [1];
          float dy = shape [4] - shape [2];
          float lengthSquare = dx * dx + dy * dy;
          float t = lengthSquare > 0 ? ((x - shape [1]) * dx + (y - shape [2]) * dy) / lengthSquare : 0;
          t = Math.max(0, Math.min(1, t));
          float px = shape [1] + t * dx - x;
          float py = shape [2] + t * dy - y;
          return px * px + py * py <= half * half;
        }
        case 1 :
          return Math.abs(Math.hypot(x - shape [1], y - shape [2]) - shape [3]) <= half;
        case 2 :
          return Math.hypot(x - shape [1], y - shape [2]) <= shape [3];
        default : {
          float d1 = (x - shape [3]) * (shape [2] - shape [4]) - (shape [1] - shape [3]) * (y - shape [4]);
          float d2 = (x - shape [5]) * (shape [4] - shape [6]) - (shape [3] - shape [5]) * (y - shape [6]);
          float d3 = (x - shape [1]) * (shape [6] - shape [2]) - (shape [5] - shape [1]) * (y - shape [2]);
          boolean negative = d1 < 0 || d2 < 0 || d3 < 0;
          boolean positive = d1 > 0 || d2 > 0 || d3 > 0;
          return !(negative && positive);
        }
      }
    }

    byte [] toPng() throws IOException {
      int size = ICON_SIZE;
      int sampling = 3;
      byte [] pixels = new byte [size * (1 + 4 * size)];
      for (int row = 0; row < size; row++) {
        for (int column = 0; column < size; column++) {
          int covered = 0;
          for (int i = 0; i < sampling * sampling; i++) {
            float x = (column + (i % sampling + 0.5f) / sampling) / size * this.width - this.width / 2;
            float y = (row + (i / sampling + 0.5f) / sampling) / size * this.depth - this.depth / 2;
            for (float [] shape : this.shapes) {
              if (contains(shape, x, y)) {
                covered++;
                break;
              }
            }
          }
          int offset = row * (1 + 4 * size) + 1 + column * 4;
          pixels [offset] = (byte)((this.color >> 16) & 0xFF);
          pixels [offset + 1] = (byte)((this.color >> 8) & 0xFF);
          pixels [offset + 2] = (byte)(this.color & 0xFF);
          pixels [offset + 3] = (byte)(255 * covered / (sampling * sampling));
        }
      }
      return AssistantGeneratedModel.encodePng(pixels, size);
    }
  }
}

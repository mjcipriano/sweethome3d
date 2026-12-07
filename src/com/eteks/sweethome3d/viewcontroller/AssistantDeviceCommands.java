/*
 * AssistantDeviceCommands.java 3 dec. 2026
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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.swing.undo.AbstractUndoableEdit;

import com.eteks.sweethome3d.model.CatalogLight;
import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomeObject;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.LightSource;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Sash;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.model.TextStyle;
import com.eteks.sweethome3d.model.Wall;

/**
 * The commands of the building systems of a home: devices - outlets, switches, lights, low voltage,
 * plumbing connections and registers - that stand on the face of their wall and follow it, the circuits
 * and the panels that feed them, the switches that turn lights on, the layout of a room by the usual
 * rules and the checks of what was placed.
 * @author Sweet Home 3D
 */
final class AssistantDeviceCommands {
  /** The wall a device stands on: its id, its side, the distance from its start, and where the wall was. */
  static final String HOST_PROPERTY = "deviceHost";
  static final String PLATE_PROPERTY = "devicePlate";
  static final String STYLE_PROPERTY = "deviceStyle";
  static final String GANG_PROPERTY = "deviceGang";
  /** The ids of the pieces a switch turns on. */
  static final String CONTROLS_PROPERTY = "deviceControls";
  static final String STATE_PROPERTY = "deviceState";
  /** The power a light had when it was turned off. */
  static final String POWER_PROPERTY = "devicePower";
  /** The load of a device on its circuit in volt-amperes. */
  static final String LOAD_PROPERTY = "deviceLoad";
  /** as_built, proposed or assumed. */
  static final String STATUS_PROPERTY = "deviceStatus";
  /** Where the place of a device comes from: a photo, a measure, a report. */
  static final String SOURCE_PROPERTY = "deviceSource";
  static final String GFCI_PROPERTY = "deviceGfci";
  static final String NOTES_PROPERTY = "deviceNotes";
  /** The size of a panel: its main breaker in amperes and its count of spaces. */
  static final String PANEL_AMPS_PROPERTY = "panelAmps";
  static final String PANEL_SPACES_PROPERTY = "panelSpaces";
  /** The circuits of a home, kept as a JSON list in a property of the home. */
  static final String CIRCUITS_PROPERTY = "assistantCircuits";
  /** The description of a run - a cable, a pipe or a duct - kept as JSON in its piece. */
  static final String RUN_PROPERTY = "systemsRun";

  private static final String [] DEVICE_PROPERTIES = {HOST_PROPERTY, PLATE_PROPERTY, STYLE_PROPERTY, GANG_PROPERTY,
      CONTROLS_PROPERTY, STATE_PROPERTY, POWER_PROPERTY, LOAD_PROPERTY, STATUS_PROPERTY, SOURCE_PROPERTY, GFCI_PROPERTY,
      NOTES_PROPERTY, PANEL_AMPS_PROPERTY, PANEL_SPACES_PROPERTY, AssistantCommandExecutor.BELOW_FLOOR_PROPERTY,
      AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY,
      AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, HomeItemTags.TAGS_PROPERTY,
      AssistantDeviceMount.TILT_PROPERTY, AssistantDeviceMount.ROD_PROPERTY};

  static final List<String> STATUSES = Arrays.asList("as_built", "proposed", "assumed");
  /** The casing of a door, and the distance from it to the center of a switch. */
  private static final double CASING = 9;
  private static final double SWITCH_DISTANCE = 15;
  /** No point of a wall is farther than this from an outlet: the 6 ft of the usual rule. */
  private static final double OUTLET_REACH = 183;
  /** A piece of wall narrower than this gets no outlet: 2 ft. */
  private static final double MIN_WALL_SPACE = 61;
  private static final int    MAX_DEVICES_PER_COMMAND = 200;

  private final Home                     home;
  private final HomeController           homeController;
  private final AssistantCommandExecutor executor;
  private final Map<String, Object []>   models = new HashMap<String, Object []>();

  AssistantDeviceCommands(Home home, HomeController homeController, AssistantCommandExecutor executor) {
    this.home = home;
    this.homeController = homeController;
    this.executor = executor;
  }

  /**
   * Returns the lines of the reference of commands that describe the commands of this class.
   */
  static String getReference() {
    return "  {\"action\":\"add_device\",\"type\":\"switch\",\"wall\":\"W3\",\"offset\":120,\"from\":\"start|end\",\"side\":\"left|right\","
        + "\"height\":122,\"gang\":2,\"style\":\"toggle|rocker|dimmer\",\"plate\":\"white|ivory|almond|gray|black|brass|nickel|bronze|"
        + "stainless\",\"circuit\":\"B-12\",\"controls\":[\"F5\"],\"status\":\"as_built|proposed|assumed\",\"source\":\"<photo or measure>\","
        + "\"load\":N,\"gfci\":true,\"label\":\"<text>\"}  (a device of a building system: an outlet with its receptacles, a switch with "
        + "its toggle, rocker or dimmer under a cover plate of 1 to 4 gangs, a light, a low-voltage plate, a plumbing connection or a "
        + "register. It stands on the face of its wall and follows it when the wall moves; \"beside\":\"F66\" in place of \"offset\" "
        + "puts it at the latch side of that door, \"distance\" cm from its casing (15 by default). With \"x\" and \"y\" and no wall, "
        + "a device of a wall joins the wall whose face is at 30 cm at most from that point, on the side of the point, and follows "
        + "it; \"free\":true leaves it at the point on no wall, and no wall in reach is an error. A device of a ceiling given by "
        + "\"x\" and \"y\" hangs under the ceiling of its room at that point - its own height, the slope of the roof it follows "
        + "or the slopes it got with ceiling_slopes - and the answer tells which. Under a ceiling that slopes it lies on the "
        + "slope: tilted to it, its top in the plane of the ceiling, at the same place and with the same symbol in the plan; "
        + "the answer gives the angle. A fan stays plumb: it hangs from a mount on the slope by a rod long enough for its "
        + "blades to stay 25 cm under the ceiling where it comes the closest, and the answer gives the rod. Over a break of "
        + "the ceiling, as a ridge, a device stays level under its lowest side. modify_device with \"x\" and \"y\" mounts it "
        + "again where it goes; a \"height\" puts it level at that height. A device of a wall whose usual height "
        + "passes the top of its wall (a switch on a knee wall), the roof over it (under the eaves) or the ceiling of its room "
        + "is put 2 cm under it, and the answer says so; a \"height\" that is given is kept and told (device_above_wall). \"height\" may be negative, down to -300, on the outer side of a wall, for a hose bib or an "
        + "outlet over a ground lower than the floor; \"height_from\":\"grade\" measures it from the ground. \"gfci\":\"load\" "
        + "marks an outlet protected from the load side of a GFCI before it. A device given by \"x\" and \"y\" goes to the "
        + "selected level if it has a room there, else to the only level that has one, and the answer names it; out of "
        + "the rooms and the walls of its level it gets a warning unless \"outside\":true. \"snap\":\"studs\" puts a device of "
        + "a wall beside the closest stud of the layout stored by set_wall_studs, or counted every \"stud_spacing\" cm (40.64 by default) from the start of a wall that has none; "
        + "a panel, a media_panel or any box wider than 30 cm goes with its side against a stud, never across a stud that was measured, and is framed as an opening. Equipment: ceiling_return (or "
        + "return_grille with \"mount\":\"ceiling\"), air_handler, furnace, condenser, attic_ladder, junction_box, manifold. "
        + "Types and default heights: "
        + "list_devices. It has the tags of its trade and of its system, as electrical and electrical.power, which hide_layer, "
        + "show_layer and select_layer take. add_symbol is the same command)\n"
        + "  {\"action\":\"modify_device\",\"ids\":[\"F12\"],\"offset\":150,\"height\":110,\"side\":\"right\",\"wall\":\"W4\",\"gang\":2,"
        + "\"style\":\"rocker\",\"plate\":\"brass\",\"type\":\"gfci_outlet\",\"system\":\"lowvoltage.control\",\"circuit\":\"B-12\",\"status\":\"proposed\",\"load\":N}  "
        + "(moves a device along its wall or to another one, or changes its look, its type, its circuit and what is kept about it; "
        + "\"load\":false gives it back the usual load of its type. \"system\" puts it on another system of its trade, as "
        + "lowvoltage.control or electrical.lighting: its layer, its tags and the schedules follow. A device of a home made before "
        + "low voltage had its own systems stays on electrical.low_voltage until \"system\" or its \"type\" given again - the same "
        + "one too - moves it to the system of its type; migrate_low_voltage moves them all. "
        + "\"x\" and \"y\" move it as add_device places it: on the wall beside the point, or under the ceiling there; the "
        + "command fails if no wall is in reach. The assumed runs that end at a device that moves are routed again with the "
        + "options they had, unless \"reroute\":false; the answer gives the ids of the runs that stay where they are because "
        + "they were edited by hand or are as built, which reroute routes again)\n"
        + "  {\"action\":\"adopt_device\",\"id\":\"F1390\",\"type\":\"switch\",\"gang\":2,\"plate\":\"brass\",\"circuit\":\"B-12\"}  "
        + "(makes a piece of the catalog or built by hand a device: it keeps its model and its place, gets its type, its tags and "
        + "its circuit, and follows the wall it stands against)\n"
        + "  {\"action\":\"connect\",\"switches\":[\"F12\"],\"lights\":[\"F5\",\"F6\"]}  (the lights that switches turn on; two switches "
        + "for the same lights are a three-way pair. \"replace\":false adds to what they control, \"lights\":[] disconnects them)\n"
        + "  {\"action\":\"set_device_state\",\"id\":\"F12\",\"on\":true}  (turns a switch on or off, or toggles it with \"on\":\"toggle\": "
        + "its lever moves and the lights it controls get their power back or none, as photos show them)\n"
        + "  {\"action\":\"add_circuit\",\"name\":\"B-12\",\"panel\":\"F40\",\"breaker\":12,\"amps\":20,\"poles\":1,\"afci\":true,\"gfci\":false,"
        + "\"description\":\"Master bedroom outlets\",\"devices\":[\"F12\",\"F13\"]}  (a circuit of the home, with the breaker that feeds "
        + "it; \"devices\" puts devices on it. \"breaker\":\"1/3\" or [1,3] is a breaker with two poles, and several circuits "
        + "may name the same space. modify_circuit changes it by its name, with \"rename\" for a new name, and "
        + "\"keepout\":[\"Family Room\"] or \"strategy\" for what route_circuit routes it with (false removes it); delete_circuit "
        + "removes it and leaves its devices without circuit; list_circuits lists them)\n"
        + "  {\"action\":\"import_directory\",\"panel\":\"F40\",\"entries\":[{\"breaker\":25,\"label\":\"up bath & hall & foyer\","
        + "\"amps\":15},{\"breaker\":\"2/4\",\"label\":\"Heat upstairs\",\"amps\":40}],\"assign\":true,\"dry_run\":true}  (enters "
        + "the directory of a panel as it reads: a line changes the circuit that is in its space, its amps kept unless given, or adds "
        + "one named by its space, with the rooms its label names - up and down at its start for the floor of all its rooms, "
        + "foyer for an entry - or the ones "
        + "\"rooms\":[\"R18\"] gives in an entry; "
        + "\"assign\" puts on it the electrical devices of those rooms that have no circuit)\n"
        + "  {\"action\":\"add_panel\",\"wall\":\"W9\",\"offset\":60,\"label\":\"Main panel\",\"amps\":200,\"spaces\":40}  (an electrical panel, "
        + "a device of type panel that circuits name with \"panel\")\n"
        + "  {\"action\":\"system_schedule\",\"type\":\"panel|directory|devices\",\"level\":\"<level>\"}  (directory: the spaces "
        + "of each panel in two columns, odd at the left and even at the right, with the free ones, as on its door; panel: for each panel its breakers with "
        + "their circuit, amperes, poles, protection, rooms, count of devices, load in VA and part of their capacity, a circuit over "
        + "80 % being told; devices: the symbols by type, room and circuit. export_schedule writes them as CSV with the same type)\n"
        + "  {\"action\":\"auto_layout_systems\",\"room\":\"R10\",\"dry_run\":true,\"circuit\":\"B-12\",\"systems\":[\"electrical\",\"plumbing\"]}  "
        + "(places the devices of a room by the usual rules, at the heights of the types or the ones of \"heights\":\"us|ada|metric\": outlets so that no point of a wall space 61 cm wide or more is more than "
        + "183 cm from one along the walls, around a corner too, raised over the counter or the vanity that stands there, and one every 122 cm over the counters of a kitchen; "
        + "in a bathroom, one by each basin and none along the walls; in a wet room one GFCI outlet, the others marked as protected "
        + "from its load side; a 240 V outlet behind an electric dryer or a range; a switch at the latch side of each door, "
        + "three-way when the room has two doors or more, none if the room has switches; a ceiling light, or a grid of recessed "
        + "lights in a kitchen or a living room, connected to the switches, none if a chandelier, a pendant or any light hangs "
        + "there already; a smoke detector in a bedroom and a hall; an exhaust fan in a bathroom; supplies and drains at the sinks, "
        + "toilets, tubs and washers found by their name, their size and their place, so that a toilet paper holder isn't a toilet. "
        + "What the room already has is kept. \"dry_run\":true lists what would be placed, each with its reason, and what was left "
        + "out and why, and adds nothing)\n"
        + "  {\"action\":\"check_systems\",\"rooms\":[\"R10\"],\"severity\":\"warning|info\"}  (advice about the devices, not a check of a code; "
        + "\"severity\":\"warning\" lists the warnings only, the first line still counts everything: a device in a door or "
        + "a window, one hidden behind furniture, one that passes the top of its wall, the roof over it or the ceiling of its room "
        + "(device_above_wall), one of a ceiling whose top is above its ceiling, that was left level and enters a ceiling that "
        + "slopes by more than 6 cm, or whose tilt or rod no longer fits its ceiling (device_above_ceiling), each with the "
        + "modify_device that puts it back, a switch far from any door, a room without switch or whose lights no switch "
        + "controls, a wall space farther than 183 cm from an outlet, an outlet without GFCI in a wet room, a bedroom without smoke "
        + "detector, a device on a circuit that isn't defined, a circuit whose known loads - the ones given with \"load\", its lights "
        + "and its fixed devices - are over 80 % of its breaker, with what the figure is made of (receptacles at a nominal 180 VA "
        + "are an info, circuit_load_nominal, not an overload), and the runs that cross a door or a window (run_through_opening), "
        + "show in a room out of the walls (run_in_room), follow no wall (run_diagonal, not for ducts and cables over the "
        + "ceiling of the top level nor drains under the lowest floor), hang under the ceiling of the level below "
        + "(run_below_ceiling), come out of a roof or lie in its thickness, with the roof, by how much and between which points "
        + "(run_through_roof; a wall that sticks out of its roof, as wall_above_roof tells, doesn't hide a run above "
        + "the roof), go back over themselves (run_doubles_back) or no longer end at their device, which moved "
        + "(run_detached, a run edited by hand too); a drain with a part that rises toward its outlet, its last point as add_run "
        + "lays it or its lower end (drain_uphill); a device whose box overlaps a stud that isn't cut for it, with the stud and "
        + "by how much - a warning for a stud that was measured, an info for an assumed one (device_on_stud; a box beside "
        + "its stud isn't told); a low voltage cable beside a power "
        + "cable for more than 2 m in the same wall is an info (lowvoltage_beside_power), a data cable longer than 90 m a warning "
        + "(data_run_too_long))\n"
        + "  {\"action\":\"set_plan_preset\",\"preset\":\"architectural|electrical|lowvoltage|plumbing|hvac|everything|none\",\"legend\":true}  "
        + "(what the plan shows of the building systems: no device, the devices of one trade over faded furniture - lowvoltage "
        + "for the data, phone, coax, fiber, security, audio and control ones - or all of them; "
        + "\"legend\" draws the legend of the devices shown at the right of the plan; \"lock\":true keeps the devices and "
        + "the runs from being moved with the pointer, the ones of one trade or layer with \"system\":\"electrical\"; \"xray_walls\":true makes the walls of the 3D view three quarters "
        + "transparent, in the application and in the pictures, until \"xray_walls\":false; \"studs\":true draws the studs of the walls in the plan, and the framing in the 3D view while its walls are seen through, until \"studs\":false. Switch legs - dashed curves from a switch to "
        + "the lights it controls - and the circuit of each device are drawn with the devices)\n"
        + "  {\"action\":\"add_run\",\"from\":\"F12\",\"to\":\"F40\",\"system\":\"electrical.power\",\"size\":\"12/2 NM\","
        + "\"via\":\"ceiling|floor|vent\",\"circuit\":\"B-12\",\"status\":\"assumed\"}  (a cable, a pipe or a duct inside the walls, "
        + "the floor or the ceiling, from a device to a device or to a point [x,y] or [x,y,height]: up or down in the wall behind "
        + "the device, beside a door or a window that is over or under it, then along the walls by the shortest way, over the "
        + "ceiling or under the floor, turning where the walls turn, and to its end; an end out of the walls, as a light of a "
        + "ceiling, is joined straight from the closest wall. \"keepout\":[\"Garage\",[x1,y1,x2,y2]] lists the rooms and the "
        + "boxes it stays out of, and pipes avoid the walls of a garage; \"strategy\":\"direct\" goes straight across along x "
        + "then y as before. The answer tells a door or a window it crosses and a part that shows in a room. A drain falls by \"slope\" "
        + "(0.0208, 1/4 in per foot) and ends under its second end. \"temp\":\"hot|cold|pair\" chooses the line of a supply: "
        + "without it a run from or to a water_heater is hot, one from or to a supply_stub, a shower_valve, a washer_box or a "
        + "sink is a pair, any other is cold. Under an upper floor \"via\":\"floor\" stays inside the floor, over the ceiling "
        + "below, and a drain that can't get its fall there is laid flatter and told (drain_fall). Between two levels the run "
        + "goes up or down in a wall that stands on both, the one that makes it the shortest, named in the answer; "
        + "\"riser\":[x,y] or \"riser\":\"W#\" chooses it, and \"from_level\" and \"to_level\" give the level of an end that is "
        + "a point. Over the ceiling a run travels 10 cm above the height of the level, or 5 cm above the ceilings of the rooms "
        + "beside its way when all of them have a lower ceiling of their own, and it stays under the roof: where a roof comes "
        + "lower, it follows the slope a little under it, or between the rafters over a ceiling that follows the roof or "
        + "leaves no place under it. If the run lowered that way crosses a door or a window, or shows in a room, it takes "
        + "an other way: along other walls, or under the floor unless \"via\" or \"height\" is given; the answer tells which, "
        + "or why none hides it (run_no_hidden_way). "
        + "A duct over the ceiling of the top level goes straight across the attic, and \"flex\" in its size draws "
        + "insulated flex. An end out of the rooms and the walls of its level is told unless \"outside\":true; "
        + "\"via\":\"vent\" goes straight up through the roof. \"points\":[[x,y,height],...] draws a run that was seen, as built. "
        + "Colors follow the trades: 14 AWG cable white, 12 AWG yellow, hot red, cold blue, PVC white, gas yellow, ducts "
        + "galvanized. Low voltage has its own systems, each a layer with its color and its line in the plan: lowvoltage.data "
        + "(Cat6 by default, Cat6A, Cat5e), lowvoltage.phone (Cat3 2-pair, Cat3 4-pair), lowvoltage.coax (RG6, RG6 quad, RG11), "
        + "lowvoltage.fiber (single-mode, multimode OM3, multimode OM4, duplex LC), lowvoltage.security (alarm 22/4, alarm 22/2, "
        + "camera Cat6), lowvoltage.audio (speaker 16/2, speaker 14/2, speaker 16/4) and lowvoltage.control (thermostat 18/5, "
        + "doorbell 18/2); \"system\":\"data\" is enough. Such a cable without \"to\" goes home to the closest media_panel, "
        + "the head end where the low voltage cables meet; electrical.low_voltage is kept for the homes that have it. "
        + "route_circuit with \"circuit\" joins the devices of a circuit by assumed cables from its panel, the same "
        + "way, with \"keepout\" and \"strategy\", and up in a wall to the devices of the level above. "
        + "The plan draws the runs as lines, the get_3d_image tool with \"xray_walls\":true (or set_plan_preset with "
        + "\"xray_walls\":true for every picture) shows them through the walls, and "
        + "system_schedule with \"type\":\"materials\" sums their lengths)\n"
        + "  {\"action\":\"route_circuit\",\"circuit\":\"B-12\",\"keepout\":[\"Garage\"],\"strategy\":\"walls|direct\"}  (lays the "
        + "cables of a circuit: from its panel to the closest of its devices, then from each device to the closest one that isn't "
        + "fed yet, up in the walls beside the doors and the windows, along the walls over the ceiling, and up in a wall to the "
        + "devices of the level above. The assumed runs the circuit had are replaced; the runs as built and the ones edited by "
        + "hand stay. \"keepout\" and \"strategy\" are as in add_run and are kept with the circuit for the next time. The cables "
        + "are assumed runs, sized from the amps of the circuit. reroute routes one of them again and keeps its id)\n"
        + "  {\"action\":\"reroute\",\"ids\":[\"F60\"],\"circuit\":\"B-12\",\"strategy\":\"walls|direct\",\"keepout\":[\"Garage\"]}  "
        + "(routes runs again between the ends they have - their devices where they are now, or their end points - with the rules of "
        + "add_run as they are now: the runs given by \"ids\", or every run of a \"circuit\", one by one. Each run keeps its id, "
        + "its name, its tags, its system, its size, its circuit and its status, and the options it was routed with unless "
        + "\"strategy\", \"keepout\" or \"via\" give others. A run edited by hand or as built is routed too, as it is asked "
        + "for, and an edited one follows its devices again. The answer gives the length and the count of points before and "
        + "after, and what check_systems tells about each run)\n"
        + "  {\"action\":\"list_devices\"}  (the types of devices with their system, where each one is fixed and its default height)\n"
        + "  {\"action\":\"add_bath_accessory\",\"type\":\"towel_ring|towel_bar|robe_hook\",\"wall\":\"W3\",\"offset\":120,"
        + "\"side\":\"left|right\",\"height\":122,\"towel\":\"#7FA6C9\",\"color\":\"#RRGGBB\",\"finish\":\"chrome\",\"length\":61}  "
        + "(a towel ring, a towel bar of \"length\" cm or a robe hook on a wall, its mounting plate at \"height\"; with \"x\" and \"y\" "
        + "in place of \"wall\" it joins the wall beside that point. Chrome unless a \"color\" or an other \"finish\" is given; "
        + "\"towel\":true or a color hangs a towel on a ring or a bar. It is a piece of furniture, not a device)\n";
  }

  /**
   * Runs <code>command</code> if it's one of the commands of this class and returns <code>true</code> in that case.
   */
  boolean apply(String action, AssistantCommand command, int [] tally, List<String> notes) {
    try {
      if ("add_device".equals(action) || "add_symbol".equals(action)) {
        addDevice(command, null, tally, notes);
      } else if ("add_panel".equals(action)) {
        addDevice(command, "panel", tally, notes);
      } else if ("modify_device".equals(action) || "modify_symbol".equals(action)) {
        modifyDevices(command, tally, notes);
      } else if ("adopt_device".equals(action)) {
        adoptDevice(command, tally, notes);
      } else if ("connect".equals(action) || "connect_devices".equals(action)) {
        connect(command, tally, notes);
      } else if ("set_device_state".equals(action)) {
        setDeviceState(command, tally, notes);
      } else if ("add_circuit".equals(action) || "modify_circuit".equals(action) || "delete_circuit".equals(action)) {
        changeCircuit(action, command, tally, notes);
      } else if ("list_circuits".equals(action)) {
        notes.add(describeCircuits());
      } else if ("import_directory".equals(action)) {
        importDirectory(command, tally, notes);
      } else if ("add_bath_accessory".equals(action) || "add_accessory".equals(action)) {
        addAccessory(command, tally, notes);
      } else if ("auto_layout_systems".equals(action)) {
        layoutRoom(command, tally, notes);
      } else if ("check_systems".equals(action)) {
        checkSystems(command, notes);
      } else if ("list_devices".equals(action) || "list_symbols".equals(action)) {
        listDevices(notes);
      } else if ("set_plan_preset".equals(action)) {
        setPlanPreset(command, tally, notes);
      } else if ("add_run".equals(action) || "route_run".equals(action)) {
        addRun(command, tally, notes);
      } else if ("route_circuit".equals(action)) {
        routeCircuit(command, tally, notes);
      } else if ("reroute".equals(action) || "reroute_runs".equals(action) || "reroute_run".equals(action)) {
        reroute(command, tally, notes);
      } else {
        return false;
      }
    } catch (IOException ex) {
      notes.add("Couldn't run " + action + " (" + ex.getMessage() + ")");
    } catch (RuntimeException ex) {
      notes.add("Couldn't run " + action + " (" + ex + ")");
    }
    return true;
  }

  /**
   * Chooses what the plan shows of the building systems.
   */
  private void setPlanPreset(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    if (!command.has("preset") && !command.has("legend") && !command.has("lock") && !command.has("xray_walls") && !command.has("studs")) {
      throw new IOException("give the \"preset\" (" + join(HomeSystems.getPresets(), ", ") + ", or \"none\"), \"legend\":true|false, "
          + "\"lock\":true|false, \"xray_walls\":true|false or \"studs\":true|false");
    }
    List<String> done = new ArrayList<String>();
    if (command.has("studs")) {
      // The studs of the walls, in the plan and behind the walls seen through of the 3D view
      boolean studs = command.getBoolean("studs", true);
      changeHomeProperty(HomeWallStuds.SHOWN_PROPERTY, studs ? "true" : null);
      done.add(studs ? "the plan draws the studs of the walls, as-built ones solid and assumed ones outlined, and the 3D view "
          + "shows the framing while its walls are seen through (\"xray_walls\":true)" : "the studs of the walls aren't drawn");
    }
    if (command.has("xray_walls")) {
      // The walls of the 3D view seen through, to show what add_run put in them
      Object value = command.getParameters().get("xray_walls");
      final float alpha = value instanceof Number ? (float)Math.max(0, Math.min(0.95, ((Number)value).doubleValue()))
          : command.getBoolean("xray_walls", true) ? 0.75f : 0;
      final float oldAlpha = this.home.getEnvironment().getWallsAlpha();
      this.home.getEnvironment().setWallsAlpha(alpha);
      this.executor.beginTurnUpdate();
      this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
          @Override
          public void undo() {
            super.undo();
            home.getEnvironment().setWallsAlpha(oldAlpha);
          }

          @Override
          public void redo() {
            super.redo();
            home.getEnvironment().setWallsAlpha(alpha);
          }

          @Override
          public String getPresentationName() {
            return "AI assistant edit";
          }
        });
      done.add(alpha > 0 ? "the walls of the 3D view are seen through (" + Math.round(alpha * 100) + " % transparent), in the "
          + "application and in the pictures of get_3d_image, until \"xray_walls\":false" : "the walls of the 3D view are opaque again");
    }
    if (command.has("lock")) {
      // Locked, the devices and the runs aren't grabbed while furniture is moved
      final boolean lock = command.getBoolean("lock", true);
      int count = 0;
      // The ones of a trade or of one of its layers only, with "system"
      String lockedLayer = HomeSystems.parseLayer(command.getString("system"));
      if (command.getString("system") != null && lockedLayer == null) {
        throw new IOException("unknown system \"" + command.getString("system") + "\" (" + HomeSystems.getLayers() + ")");
      }
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
      collect(this.home.getFurniture(), pieces);
      for (final HomePieceOfFurniture piece : pieces) {
        String layer = HomeSystems.getLayer(piece);
        if ((getType(piece) != null || piece.getProperty(RUN_PROPERTY) != null) && piece.isMovable() == lock
            && (lockedLayer == null || layer != null && (layer.equals(lockedLayer) || layer.startsWith(lockedLayer + ".")))) {
          change(piece, new Runnable() {
              public void run() {
                piece.setMovable(!lock);
              }
            });
          count++;
        }
      }
      done.add(count + (count == 1 ? " device or run" : " devices and runs") + (lockedLayer != null ? " of the layer " + lockedLayer : "")
          + (count == 1 ? " is " : " are ") + (lock ? "locked: the pointer doesn't move them"
          : "free to move again"));
    }
    if (command.has("preset")) {
      String name = command.getString("preset");
      String preset = HomeSystems.getPreset(name);
      if (preset == null && name != null && !name.trim().toLowerCase(Locale.ENGLISH).matches("none|default|plain|false|")) {
        throw new IOException("\"preset\" is one of " + join(HomeSystems.getPresets(), ", ") + ", or \"none\" for the plan as it is drawn without preset");
      }
      changeHomeProperty(HomeSystems.PRESET_PROPERTY, preset);
      done.add(preset == null ? "the plan has no preset: it shows the furniture and every device"
          : "architectural".equals(preset) ? "the plan shows no device of the building systems (they stay in the 3D view)"
          : "everything".equals(preset) ? "the plan shows the devices of every system"
          : "the plan shows the " + preset + " devices over faded furniture, with their switch legs and their circuits");
    }
    if (command.has("legend")) {
      boolean legend = command.getBoolean("legend", true);
      changeHomeProperty(HomeSystems.LEGEND_PROPERTY, legend ? "true" : null);
      done.add(legend ? "the legend of the devices is drawn at the right of the plan" : "the legend isn't drawn");
    }
    tally [4]++;
    notes.add("Plan preset: " + join(done, "; ") + ". It is kept with the home; get_plan_image also takes \"preset\" and "
        + "\"legend\" for one picture");
  }

  static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
    return text.equals("-0") ? "0" : text;
  }

  private String getId(Object item) {
    return this.executor.getId(item);
  }

  String describe(HomePieceOfFurniture piece) {
    return getId(piece) + " \"" + piece.getName() + "\"";
  }

  // ---- Devices of the home ----

  /**
   * Returns the type of a device, or <code>null</code> if <code>piece</code> isn't one.
   */
  static AssistantSymbols.Type getType(HomePieceOfFurniture piece) {
    return AssistantSymbols.getType(piece.getProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY));
  }

  static void collect(List<HomePieceOfFurniture> furniture, List<HomePieceOfFurniture> pieces) {
    for (HomePieceOfFurniture piece : furniture) {
      if (piece instanceof HomeFurnitureGroup) {
        collect(((HomeFurnitureGroup)piece).getFurniture(), pieces);
      } else {
        pieces.add(piece);
      }
    }
  }

  /**
   * Returns the devices of the home.
   */
  List<HomePieceOfFurniture> getDevices() {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    for (int i = pieces.size() - 1; i >= 0; i--) {
      if (getType(pieces.get(i)) == null) {
        pieces.remove(i);
      }
    }
    return pieces;
  }

  private void listDevices(List<String> notes) {
    StringBuilder text = new StringBuilder("Devices of add_device (type: what it is, its system, where it is fixed, default height in cm):");
    for (AssistantSymbols.Type type : AssistantSymbols.getTypes()) {
      text.append("\n- ").append(type.name).append(": ").append(type.label).append(", ").append(AssistantDevices.getSystem(type)).append(", ");
      if (type.mount == AssistantSymbols.WALL) {
        text.append("on a wall, center at ").append(format(type.height));
      } else if (type.mount == AssistantSymbols.CEILING) {
        text.append("under the ceiling");
      } else {
        text.append("on the floor");
      }
    }
    text.append("\nOutlets, switches, data, phone, fiber, tv and volume_control take \"plate\" (").append(join(AssistantDevices.PLATES, ", "))
        .append(") and \"gang\" (1 to 4); switches take \"style\" (").append(join(AssistantDevices.SWITCH_STYLES, ", ")).append(")");
    notes.add(text.toString());
  }

  static String join(Iterable<String> values, String separator) {
    StringBuilder text = new StringBuilder();
    for (String value : values) {
      text.append(text.length() > 0 ? separator : "").append(value);
    }
    return text.toString();
  }

  // ---- Models ----

  /**
   * Returns the model and the plan icon of a type of device with a look, built once.
   */
  private Object [] getModel(AssistantSymbols.Type type, AssistantDevices.Options options) throws IOException {
    return getModel(type, options, 0);
  }

  /**
   * Returns the model and the plan icon of a device turned by <code>angle</code> in the plan: the letters
   * of its symbol are read upright on a wall where it is turned half a turn.
   */
  private Object [] getModel(AssistantSymbols.Type type, AssistantDevices.Options options, double angle) throws IOException {
    boolean flipped = Math.cos(angle) < -0.7;
    String key = type.name + "/" + (AssistantDevices.hasPlate(type) ? options.getKey() : "") + (flipped ? "/flipped" : "");
    Object [] model = this.models.get(key);
    if (model == null) {
      List<Map<String, Object>> parts = AssistantDevices.getParts(type, options);
      if (parts == null) {
        parts = AssistantSymbols.getParts(type);
      }
      model = new Object [] {AssistantFurnitureBuilder.build(parts, new ArrayList<String>()),
                             AssistantSymbols.createPlanIcon(type, options.style, flipped)};
      this.models.put(key, model);
    }
    return model;
  }

  /**
   * Returns the look a command gives to a device, the one of <code>piece</code> for what it doesn't give.
   */
  private AssistantDevices.Options getOptions(AssistantCommand command, AssistantSymbols.Type type,
                                              HomePieceOfFurniture piece) throws IOException {
    String plate = piece != null ? piece.getProperty(PLATE_PROPERTY) : null;
    if (command != null && command.getString("plate") != null) {
      plate = AssistantDevices.getPlate(command.getString("plate"));
      if (plate == null) {
        throw new IOException("\"plate\" is one of " + join(AssistantDevices.PLATES, ", "));
      }
    }
    String style = piece != null ? piece.getProperty(STYLE_PROPERTY) : null;
    if (command != null && command.getString("style") != null) {
      style = AssistantDevices.getSwitchStyle(command.getString("style"));
      if (style == null) {
        throw new IOException("\"style\" is one of " + join(AssistantDevices.SWITCH_STYLES, ", ") + ", for a switch");
      }
    }
    if (!AssistantDevices.isSwitch(type)) {
      style = null;
    } else if (style == null) {
      style = "toggle";
    }
    int gang = 1;
    try {
      gang = piece != null && piece.getProperty(GANG_PROPERTY) != null ? Integer.parseInt(piece.getProperty(GANG_PROPERTY)) : 1;
    } catch (NumberFormatException ex) {
      // One gang
    }
    if (command != null && command.has("gang")) {
      double value = command.getDouble("gang", 1);
      if (value != Math.rint(value) || value < 1 || value > 4) {
        throw new IOException("\"gang\" is the count of devices side by side under the plate, from 1 to 4");
      }
      gang = (int)value;
    }
    boolean on = piece != null && "on".equals(piece.getProperty(STATE_PROPERTY));
    return new AssistantDevices.Options(plate, style, gang, on);
  }

  /**
   * Creates the piece of a device.
   * @param height the height of the center of a wall device, of the top of a ceiling one or of the
   *               bottom of a floor one, or NaN for its default height
   * @param ceiling the height of the ceiling over it
   * @param normal the direction the device faces, or <code>null</code>
   */
  HomePieceOfFurniture createDevice(AssistantSymbols.Type type, AssistantDevices.Options options, Level level,
                                    double x, double y, double angle, double height, double ceiling,
                                    double [] normal, String label, String circuit) throws IOException {
    if (options == null) {
      options = getOptions(null, type, null);
    }
    Object [] deviceModel = getModel(type, options, angle);
    AssistantGeneratedModel model = (AssistantGeneratedModel)deviceModel [0];
    String name = label != null ? label : type.label;
    HomePieceOfFurniture piece;
    if (type.name.endsWith("light")) {
      // A light that photos show lit, under its model or in front of it
      float [] bounds = model.getBounds();
      LightSource source = type.mount == AssistantSymbols.WALL
          ? new LightSource(0.5f, 0.85f, 0.5f, 0xFFF1D6, Float.valueOf(0.5f))
          : new LightSource(0.5f, 0.5f, -2f / Math.max(0.5f, model.getHeight()), 0xFFF1D6, Float.valueOf(0.6f));
      piece = new HomeLight(new CatalogLight(null, name, null, model.getIcon(), null, model.getModel(),
          model.getWidth(), model.getDepth(), model.getHeight(), bounds [1], true, new LightSource [] {source},
          new float [][] {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}, null, true, true, true, null, null));
      ((HomeLight)piece).setPower(0.5f);
      piece.setLevel(level);
      piece.setProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY, "symbol");
    } else {
      piece = this.executor.getShapeCommands().createPiece(name, model, level, true, "symbol");
    }
    piece.setPlanIcon((Content)deviceModel [1]);
    piece.setX((float)x);
    piece.setY((float)y);
    piece.setAngle((float)angle);
    double elevation = getElevation(type, model.getHeight(), height, ceiling);
    // Under the floor only where it was asked for, as outdoors over a lower ground
    piece.setElevation((float)(height < 0 ? elevation : Math.max(0, elevation)));
    if (piece.getElevation() < 0) {
      piece.setProperty(AssistantCommandExecutor.BELOW_FLOOR_PROPERTY, "true");
    }
    piece.setProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY, type.name);
    if (circuit != null && circuit.trim().length() > 0) {
      piece.setProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, circuit.trim());
    }
    piece.setProperty(HomeItemTags.TAGS_PROPERTY, type.category + "," + AssistantDevices.getSystem(type));
    if (AssistantDevices.hasPlate(type)) {
      piece.setProperty(PLATE_PROPERTY, options.plate);
      piece.setProperty(GANG_PROPERTY, options.gang > 1 ? String.valueOf(options.gang) : null);
      piece.setProperty(STYLE_PROPERTY, options.style);
    }
    piece.setDescription(describeKind(type, piece));
    if (label != null) {
      // Written in the plan beside the device
      float distance = Math.max(type.width, type.depth) / 2 + 12;
      piece.setNameVisible(true);
      piece.setNameStyle(new TextStyle(12));
      piece.setNameXOffset(normal != null ? (float)(normal [0] * distance) : 0);
      piece.setNameYOffset(normal != null ? (float)(normal [1] * distance) : distance);
    }
    return piece;
  }

  private static double getElevation(AssistantSymbols.Type type, double modelHeight, double height, double ceiling) {
    if (type.mount == AssistantSymbols.WALL) {
      return (Double.isNaN(height) ? type.height : height) - modelHeight / 2;
    } else if (type.mount == AssistantSymbols.CEILING) {
      return (Double.isNaN(height) ? ceiling : height) - modelHeight;
    } else {
      return Double.isNaN(height) ? type.height : height;
    }
  }

  /**
   * Returns what a device is, for its description: its type, its plate and its circuit.
   */
  private static String describeKind(AssistantSymbols.Type type, HomePieceOfFurniture piece) {
    StringBuilder text = new StringBuilder(type.label);
    String gang = piece.getProperty(GANG_PROPERTY);
    if (AssistantDevices.hasPlate(type)) {
      text.append(" (").append(piece.getProperty(PLATE_PROPERTY) != null ? piece.getProperty(PLATE_PROPERTY) : "white");
      if (piece.getProperty(STYLE_PROPERTY) != null) {
        text.append(", ").append(gang != null ? gang + " " + piece.getProperty(STYLE_PROPERTY) + "s" : piece.getProperty(STYLE_PROPERTY));
      } else if (gang != null) {
        text.append(", ").append(gang).append(" gangs");
      }
      text.append(')');
    }
    String circuit = piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY);
    if (circuit != null) {
      text.append(", circuit ").append(circuit);
    }
    return text.toString();
  }

  double getCeilingHeight(Level level, Wall wall) {
    if (wall != null) {
      return HomeQuantities.getHeight(this.home, wall);
    }
    return level != null && level.getHeight() > 0 ? level.getHeight() : this.home.getWallHeight();
  }

  /**
   * Returns the room of a level around a point, the smallest one, or <code>null</code>.
   */
  Room getRoomAt(Level level, double x, double y) {
    Room found = null;
    for (Room room : this.home.getRooms()) {
      if (room.getLevel() == level && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)
          && room.containsPoint((float)x, (float)y, 0) && (found == null || room.getArea() < found.getArea())) {
        found = room;
      }
    }
    return found;
  }

  /**
   * Returns the height above the floor of the ceiling over a point: the one of its room if it has its
   * own, the underside of the roof where the ceiling of the room follows it, or the height of the level.
   * @param source if not <code>null</code>, gets what the height was read from
   */
  double getCeilingHeightAt(Level level, double x, double y, String [] source) {
    Room room = getRoomAt(level, x, y);
    if (room != null) {
      String label = getId(room) + " \"" + getRoomName(room) + "\"";
      String kind = room.getProperty(AssistantShapeCommands.ROOM_CEILING_PROPERTY);
      double flat = Double.NaN;
      if (kind != null && kind.indexOf(':') > 0) {
        try {
          flat = Double.parseDouble(kind.substring(kind.indexOf(':') + 1));
        } catch (NumberFormatException ex) {
          // No flat part
        }
      }
      if (kind != null && kind.startsWith("follow_roof")) {
        double floor = HomeDefects.getElevation(level);
        double underside = Double.NaN;
        for (HomeRoofs.Roof roof : HomeRoofs.get(this.home)) {
          double height = roof.model.getGeometry().getCeilingHeight(x, y) + roof.elevation - floor;
          if (height > 0 && !(height >= underside)) {
            underside = height;
          }
        }
        if (!Double.isNaN(underside)) {
          if (source != null) {
            source [0] = !Double.isNaN(flat) && flat < underside ? "the flat part of the ceiling of " + label
                : "the ceiling of " + label + " under the slope of the roof";
          }
          return !Double.isNaN(flat) ? Math.min(flat, underside) : underside;
        }
      }
      double sloped = HomeRoofs.getSlopedCeilingHeight(room, x, y);
      if (!Double.isNaN(sloped) && sloped > 0) {
        // The slopes the room got with ceiling_slopes
        if (source != null) {
          source [0] = !Double.isNaN(flat) && sloped >= flat - 0.05 ? "the flat part of the ceiling of " + label
              : "the ceiling of " + label + " under its slope";
        }
        return sloped;
      }
      if (kind != null && !Double.isNaN(flat) && flat > 0) {
        if (source != null) {
          source [0] = "the flat part of the ceiling of " + label + " (lower under its slopes)";
        }
        return flat;
      }
      double own = AssistantCeilingCommands.getCeilingHeight(room);
      if (!Double.isNaN(own)) {
        if (source != null) {
          source [0] = "the ceiling of " + label;
        }
        return own;
      }
    }
    if (source != null) {
      source [0] = "the height of the level";
    }
    return getCeilingHeight(level, null);
  }

  // ---- Devices under a sloped ceiling or a low wall ----

  /** A device of a ceiling that stays level enters a ceiling that slopes by this much at most, in cm. */
  static final double CEILING_EMBED = 6;
  /** A device of a wall stays this far under the top of its wall, in cm. */
  static final double WALL_TOP_MARGIN = 2;

  /**
   * Returns the roofs built by add_roof, the hidden ones too, which devices stay under.
   */
  List<HomeRoofs.Roof> getDeviceRoofs() {
    return HomeRoofs.get(this.home, true);
  }

  /**
   * Returns the height above the floor of a level of the underside of the lowest roof over a point,
   * or NaN if no roof is over it at least 30 cm above the floor.
   */
  private static double getRoofUnderside(List<HomeRoofs.Roof> roofs, Level level, double x, double y) {
    if (roofs.isEmpty()) {
      return Double.NaN;
    }
    double floor = HomeDefects.getElevation(level);
    return HomeRoofs.getCeilingElevation(roofs, x, y, floor + 30) - floor;
  }

  /**
   * Returns the height above the floor of the top of a device of a ceiling at a point: the ceiling
   * over its middle, lowered where the ceiling slopes or a roof comes lower so that the device, which
   * stays level, enters the ceiling by {@link #CEILING_EMBED} cm at most at the lowest side of its box -
   * it would come out of the roof behind the ceiling otherwise.
   * @param angle the angle of the device in radians
   * @param source if not <code>null</code>, gets what the height was read from
   */
  double getCeilingMountHeight(Level level, double x, double y, double width, double depth, double angle, String [] source) {
    double ceiling = getCeilingHeightAt(level, x, y, source);
    double lowest = getLowestCeilingOver(level, x, y, width, depth, angle, getDeviceRoofs(), true);
    if (lowest + CEILING_EMBED < ceiling - 0.05) {
      if (source != null) {
        source [0] += "; it stays level, " + format(Math.round((ceiling - lowest - CEILING_EMBED) * 10) / 10.)
            + " cm under the ceiling at its middle, as the ceiling or the roof over it comes down to "
            + format(Math.round(lowest * 10) / 10.) + " cm over its lowest side";
      }
      return lowest + CEILING_EMBED;
    }
    return ceiling;
  }

  /** The blades of a fan that hangs under a ceiling that slopes stay this far under the ceiling at their closest, in cm. */
  static final double FAN_CLEARANCE = 25;

  /**
   * Returns the lowest height of the ceiling of the room around a point over a circle around it: its
   * middle and 16 points of its edge that are in the room.
   */
  double getLowestCeilingAround(Level level, double x, double y, double radius) {
    double lowest = getCeilingHeightAt(level, x, y, null);
    Room room = getRoomAt(level, x, y);
    for (int i = 0; i < 16; i++) {
      double sampleX = x + radius * Math.cos(i * Math.PI / 8);
      double sampleY = y + radius * Math.sin(i * Math.PI / 8);
      if (room != null && getRoomAt(level, sampleX, sampleY) == room) {
        lowest = Math.min(lowest, getCeilingHeightAt(level, sampleX, sampleY, null));
      }
    }
    return lowest;
  }

  /**
   * Puts back a device of a ceiling as it is under a level ceiling: not tilted, and for a fan on its
   * usual rod. Its elevation isn't changed.
   */
  private void unmount(HomePieceOfFurniture piece, AssistantSymbols.Type type, AssistantDevices.Options options) {
    if (piece.isHorizontallyRotated()) {
      piece.setPitch(0);
      piece.setRoll(0);
    }
    piece.setWidthInPlan(piece.getWidth());
    piece.setDepthInPlan(piece.getDepth());
    piece.setHeightInPlan(piece.getHeight());
    piece.setProperty(AssistantDeviceMount.TILT_PROPERTY, null);
    if (piece.getProperty(AssistantDeviceMount.ROD_PROPERTY) != null) {
      piece.setProperty(AssistantDeviceMount.ROD_PROPERTY, null);
      try {
        AssistantGeneratedModel model = (AssistantGeneratedModel)getModel(type, options, piece.getAngle()) [0];
        piece.setModel(model.getModel());
        piece.setIcon(model.getIcon());
        piece.setHeight(model.getHeight());
        piece.setHeightInPlan(model.getHeight());
      } catch (IOException ex) {
        // The model it has
      }
    }
  }

  /**
   * Mounts a device of a ceiling, which was just created or moved, on the ceiling over it. Under a
   * level ceiling its top is at the ceiling. Under a ceiling that slopes - one that follows a roof, or
   * the slopes of ceiling_slopes - it is tilted to the slope, its top in the plane of the ceiling, with the
   * pitch and the roll of the piece; its place and its size in the plan don't change. A fan stays plumb:
   * its mount is on the slope, and its rod is long enough for its blades to stay {@link #FAN_CLEARANCE}
   * cm under the ceiling at their closest. Over a break of the ceiling, as a ridge or the line where a
   * slope meets the flat part, a device stays level under its lowest side.
   * @return what to tell about its height: where the ceiling was read from, and what was done
   */
  String mountOnCeiling(HomePieceOfFurniture piece, AssistantSymbols.Type type, AssistantDevices.Options options) {
    Level level = piece.getLevel();
    double x = piece.getX();
    double y = piece.getY();
    if (options == null) {
      try {
        options = getOptions(null, type, piece);
      } catch (IOException ex) {
        options = new AssistantDevices.Options(null, null, 1, false);
      }
    }
    unmount(piece, type, options);
    String [] source = {null};
    double ceiling = getCeilingHeightAt(level, x, y, source);
    Room room = getRoomAt(level, x, y);
    boolean fan = "fan".equals(type.name);
    if (room == null) {
      piece.setElevation((float)Math.max(0, ceiling - piece.getHeight()));
      return ", " + source [0];
    }
    if (fan) {
      double lowest = getLowestCeilingAround(level, x, y, piece.getWidth() / 2);
      if (lowest >= ceiling - 0.5) {
        piece.setElevation((float)Math.max(0, ceiling - piece.getHeight()));
        return ", " + source [0];
      }
      // Plumb, its blades under the lowest of the ceiling around it
      double bottom = Math.max(0, lowest - FAN_CLEARANCE - AssistantSymbols.FAN_BLADES_TOP);
      double rod = Math.round(Math.max(AssistantSymbols.FAN_ROD, ceiling - bottom - AssistantSymbols.FAN_MOTOR_HEIGHT) * 10) / 10.;
      bottom = ceiling - rod - AssistantSymbols.FAN_MOTOR_HEIGHT;
      try {
        String key = "fan/rod/" + rod;
        Object [] model = this.models.get(key);
        if (model == null) {
          model = new Object [] {AssistantFurnitureBuilder.build(AssistantSymbols.getFanParts(rod, true), new ArrayList<String>())};
          this.models.put(key, model);
        }
        AssistantGeneratedModel generatedModel = (AssistantGeneratedModel)model [0];
        piece.setModel(generatedModel.getModel());
        piece.setIcon(generatedModel.getIcon());
        piece.setHeight(generatedModel.getHeight());
        piece.setHeightInPlan(generatedModel.getHeight());
        piece.setWidthInPlan(piece.getWidth());
        piece.setDepthInPlan(piece.getDepth());
      } catch (IOException ex) {
        piece.setElevation((float)Math.max(0, lowest + CEILING_EMBED - piece.getHeight()));
        return ", " + source [0];
      }
      piece.setElevation((float)Math.max(0, bottom));
      piece.setProperty(AssistantDeviceMount.ROD_PROPERTY, format(rod));
      return ", " + source [0] + "; it hangs plumb on a rod of " + format(rod) + " cm from a mount on the slope, its blades "
          + format(Math.round((piece.getElevation() + AssistantSymbols.FAN_BLADES_TOP) * 10) / 10.) + " cm above the floor, "
          + format(Math.round((lowest - piece.getElevation() - AssistantSymbols.FAN_BLADES_TOP) * 10) / 10.)
          + " cm under the ceiling where it comes the closest to them";
    }
    // The slope of the ceiling over its box, and whether it is one plane there
    double reach = Math.max(5, Math.max(piece.getWidth(), piece.getDepth()) / 2);
    double [][] samples = {{reach, 0}, {-reach, 0}, {0, reach}, {0, -reach}};
    double [] heights = new double [4];
    boolean inRoom = true;
    for (int i = 0; i < 4; i++) {
      inRoom &= getRoomAt(level, x + samples [i][0], y + samples [i][1]) == room;
      heights [i] = getCeilingHeightAt(level, x + samples [i][0], y + samples [i][1], null);
    }
    double slopeX = (heights [0] - heights [1]) / (2 * reach);
    double slopeY = (heights [2] - heights [3]) / (2 * reach);
    boolean plane = inRoom;
    double cos = Math.cos(piece.getAngle());
    double sin = Math.sin(piece.getAngle());
    for (int i = 0; i < 9 && plane; i++) {
      double dx = (i % 3 - 1) * piece.getWidth() / 2;
      double dy = (i / 3 - 1) * piece.getDepth() / 2;
      double sampleX = dx * cos - dy * sin;
      double sampleY = dx * sin + dy * cos;
      plane = getRoomAt(level, x + sampleX, y + sampleY) == room
          && Math.abs(getCeilingHeightAt(level, x + sampleX, y + sampleY, null) - ceiling - slopeX * sampleX - slopeY * sampleY) <= 1;
    }
    double slope = Math.toDegrees(Math.atan(Math.hypot(slopeX, slopeY)));
    if (plane && slope < 1) {
      piece.setElevation((float)Math.max(0, ceiling - piece.getHeight()));
      return ", " + source [0];
    } else if (!plane || !piece.isHorizontallyRotatable()) {
      // Over a break of the ceiling, or near a wall: level, under its lowest side
      String [] lowestSource = {null};
      double top = getCeilingMountHeight(level, x, y, piece.getWidth(), piece.getDepth(), piece.getAngle(), lowestSource);
      piece.setElevation((float)Math.max(0, top - piece.getHeight()));
      return ", " + lowestSource [0] + (plane ? "" : " (the ceiling isn't one slope over it, so it isn't tilted)");
    }
    double [] tilt = AssistantDeviceMount.getTilt(piece.getAngle(), slopeX, slopeY);
    double [] place = AssistantDeviceMount.getPlace(AssistantDeviceMount.getVertices(piece.getModel()), piece.getWidth(), piece.getHeight(),
        piece.getDepth(), tilt [0], tilt [1], piece.getAngle(), ceiling, slopeX, slopeY);
    piece.setPitch((float)tilt [0]);
    piece.setRoll((float)tilt [1]);
    // Its symbol keeps its size in the plan
    piece.setWidthInPlan(piece.getWidth());
    piece.setDepthInPlan(piece.getDepth());
    piece.setHeightInPlan((float)place [1]);
    piece.setElevation((float)Math.max(0, place [0]));
    piece.setProperty(AssistantDeviceMount.TILT_PROPERTY, format(Math.round(slope * 10) / 10.));
    return ", " + source [0] + "; it is tilted " + format(Math.round(slope * 10) / 10.) + " degrees to the slope and lies on it";
  }

  /**
   * Returns the lowest height of the ceiling of the room around a point, and of the roofs, over the box
   * of a device: its middle, its corners and the points between them that are in the room.
   * @param roomCeiling <code>false</code> to read the roofs only, for a room that has no ceiling of its
   *          own and may be open to the level above; the height is infinite if no roof is over the device
   */
  double getLowestCeilingOver(Level level, double x, double y, double width, double depth, double angle, List<HomeRoofs.Roof> roofs,
                              boolean roomCeiling) {
    double lowest = roomCeiling ? getCeilingHeightAt(level, x, y, null) : Double.POSITIVE_INFINITY;
    Room room = getRoomAt(level, x, y);
    double cos = Math.cos(angle);
    double sin = Math.sin(angle);
    for (int i = 0; i <= 4; i++) {
      for (int j = 0; j <= 4; j++) {
        double dx = (i - 2) * width / 4;
        double dy = (j - 2) * depth / 4;
        double sampleX = x + dx * cos - dy * sin;
        double sampleY = y + dx * sin + dy * cos;
        if (roomCeiling && room != null && getRoomAt(level, sampleX, sampleY) == room) {
          lowest = Math.min(lowest, getCeilingHeightAt(level, sampleX, sampleY, null));
        }
        if (room == null || room.containsPoint((float)sampleX, (float)sampleY, 0)) {
          double underside = getRoofUnderside(roofs, level, sampleX, sampleY);
          if (underside < lowest) {
            lowest = underside;
          }
        }
      }
    }
    return lowest;
  }

  /**
   * Returns what a device of a wall stays under: {the height above the floor, 0 for the top of the wall,
   * 1 for the underside of a roof or 2 for the ceiling of its room}. It's the lowest top of the wall along
   * the device, the underside of the roof over the device if it's lower, as under the eaves at the outer
   * side of a wall, or the ceiling of the room in front of the wall if it's lower still, as a ceiling
   * with slopes or a lowered one.
   * @param offset the distance from the start of the wall to the middle of the device
   */
  double [] getWallMountLimit(HomePieceOfFurniture piece, Wall wall, double offset, List<HomeRoofs.Roof> roofs) {
    double limit = Math.min(getWallTop(wall, Math.max(0, offset - piece.getWidth() / 2)),
        getWallTop(wall, Math.min(wall.getLength(), offset + piece.getWidth() / 2)));
    double roof = 0;
    if (!roofs.isEmpty()) {
      List<float []> points = new ArrayList<float []>(Arrays.asList(piece.getPoints()));
      points.add(new float [] {piece.getX(), piece.getY()});
      for (float [] point : points) {
        double underside = getRoofUnderside(roofs, wall.getLevel(), point [0], point [1]);
        if (underside < limit - 0.05) {
          limit = underside;
          roof = 1;
        }
      }
    }
    if (getRoomAt(wall.getLevel(), piece.getX(), piece.getY()) != null) {
      // The ceiling a room has of its own: a room open to the level above keeps the height of its level
      String [] source = {null};
      double ceiling = getCeilingHeightAt(wall.getLevel(), piece.getX(), piece.getY(), source);
      if (ceiling < limit - 0.05 && !"the height of the level".equals(source [0])) {
        limit = ceiling;
        roof = 2;
      }
    }
    return new double [] {limit, roof};
  }

  /**
   * Lowers a device or an accessory that was just put on a wall at the usual height if its top passes
   * the top of the wall there, as on a knee wall under a roof, or the roof over it: it would show above
   * the wall, on the roof. A piece that got its height from the command stays where it is.
   * @param asked <code>true</code> if the command gave the height
   * @return what to tell about it, or an empty string
   */
  String fitUnderWallTop(HomePieceOfFurniture piece, Wall wall, double offset, boolean asked) {
    if (wall == null || !HomeQuantities.isStraight(wall) || wall.getLength() < 1) {
      return "";
    }
    double [] limit = getWallMountLimit(piece, wall, offset, getDeviceRoofs());
    double top = piece.getElevation() + piece.getHeight();
    if (top <= limit [0] - WALL_TOP_MARGIN + 0.05) {
      return "";
    }
    String limitText = (limit [1] == 0 ? "the top of the wall " + getId(wall) : limit [1] == 1 ? "the underside of the roof over it"
        : "the ceiling of the room in front of the wall " + getId(wall)) + ", " + format(Math.round(limit [0] * 10) / 10.) + " cm high there";
    if (asked) {
      return top > limit [0] + 0.5 ? ". Warning [device_above_wall]: its top, " + format(Math.round(top * 10) / 10.)
          + " cm above the floor, passes " + limitText + ": it shows above the wall, or on the roof over it" : "";
    }
    double usual = piece.getElevation() + piece.getHeight() / 2;
    double elevation = Math.max(0, limit [0] - WALL_TOP_MARGIN - piece.getHeight());
    piece.setElevation((float)elevation);
    if (elevation + piece.getHeight() > limit [0] + 0.05) {
      return ". Warning [device_above_wall]: it is " + format(Math.round(piece.getHeight() * 10) / 10.) + " cm high and stands on the floor, but "
          + "passes " + limitText + ": it shows above the wall, or on the roof over it";
    }
    return ", lowered from the usual " + format(Math.round(usual * 10) / 10.) + " cm to stay under " + limitText
        + " (\"height\" puts it elsewhere)";
  }

  // ---- Walls ----

  private Wall getWall(String token) throws IOException {
    HomeObject item = HomeItemIds.find(this.home, token.trim());
    if (!(item instanceof Wall)) {
      throw new IOException("no wall has the id \"" + token + "\"");
    }
    if (!HomeQuantities.isStraight((Wall)item) || ((Wall)item).getLength() < 1) {
      throw new IOException("a symbol is placed on a straight wall; on the round wall " + token
          + " give \"x\", \"y\" and \"angle\" in place of \"wall\"");
    }
    return (Wall)item;
  }

  /**
   * Returns {x, y, angle, normal x, normal y} of a device <code>depth</code> cm deep standing on a side of a wall.
   */
  static double [] getPlaceOnWall(Wall wall, double offset, boolean left, double depth) {
    double length = wall.getLength();
    double dx = (wall.getXEnd() - wall.getXStart()) / length;
    double dy = (wall.getYEnd() - wall.getYStart()) / length;
    double normalX = left ? dy : -dy;
    double normalY = left ? -dx : dx;
    double distance = wall.getThickness() / 2 + depth / 2;
    return new double [] {wall.getXStart() + dx * offset + normalX * distance,
                          wall.getYStart() + dy * offset + normalY * distance,
                          Math.atan2(-normalX, normalY), normalX, normalY};
  }

  static String formatHost(Wall wall, boolean left, double offset) {
    return wall.getId() + ";" + (left ? "left" : "right") + ";" + (float)offset + ";" + wall.getXStart() + ";" + wall.getYStart()
        + ";" + wall.getXEnd() + ";" + wall.getYEnd() + ";" + wall.getThickness();
  }

  /**
   * Returns {offset along the wall, 1 for its left side or 0} if a piece stands against a face of a wall, or <code>null</code>.
   */
  private static double [] getPlaceAgainst(Wall wall, HomePieceOfFurniture piece, double tolerance) {
    double length = wall.getLength();
    if (length < 1 || !HomeQuantities.isStraight(wall) || wall.getLevel() != piece.getLevel()) {
      return null;
    }
    double dx = (wall.getXEnd() - wall.getXStart()) / length;
    double dy = (wall.getYEnd() - wall.getYStart()) / length;
    double along = (piece.getX() - wall.getXStart()) * dx + (piece.getY() - wall.getYStart()) * dy;
    // Positive at the left of the wall
    double side = (piece.getX() - wall.getXStart()) * dy - (piece.getY() - wall.getYStart()) * dx;
    if (along < -1 || along > length + 1
        || Math.abs(Math.abs(side) - wall.getThickness() / 2 - piece.getDepth() / 2) > tolerance) {
      return null;
    }
    return new double [] {Math.max(0, Math.min(length, along)), side > 0 ? 1 : 0};
  }

  /**
   * Returns the wall of the host of a device, or <code>null</code>.
   */
  private Wall getHostWall(String host) {
    return getHostWall(this.home, host);
  }

  private static Wall getHostWall(Home home, String host) {
    if (host != null) {
      String id = host.substring(0, Math.max(0, host.indexOf(';')));
      for (Wall wall : home.getWalls()) {
        if (wall.getId().equals(id)) {
          return wall;
        }
      }
    }
    return null;
  }

  // ---- Undo ----

  /**
   * Runs a change of a device in an undoable way: its place, its size, its model, its name, its power
   * and the properties of a device are put back.
   */
  private void change(final HomePieceOfFurniture piece, Runnable change) {
    final Object [] before = getState(piece);
    change.run();
    final Object [] after = getState(piece);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          setState(piece, before);
        }

        @Override
        public void redo() {
          super.redo();
          setState(piece, after);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
  }

  private static Object [] getState(HomePieceOfFurniture piece) {
    String [] properties = new String [DEVICE_PROPERTIES.length];
    for (int i = 0; i < properties.length; i++) {
      properties [i] = piece.getProperty(DEVICE_PROPERTIES [i]);
    }
    return new Object [] {piece.getModel(), piece.getIcon(), piece.getPlanIcon(), piece.getWidth(), piece.getDepth(),
                          piece.getHeight(), piece.getX(), piece.getY(), piece.getElevation(), piece.getAngle(), piece.getName(),
                          piece.getDescription(), piece instanceof HomeLight ? Float.valueOf(((HomeLight)piece).getPower()) : null,
                          properties, piece.getLevel(), Boolean.valueOf(piece.isMovable()),
                          piece.getPitch(), piece.getRoll(), piece.getWidthInPlan(), piece.getDepthInPlan(), piece.getHeightInPlan()};
  }

  private static void setState(HomePieceOfFurniture piece, Object [] state) {
    piece.setModel((Content)state [0]);
    piece.setIcon((Content)state [1]);
    piece.setPlanIcon((Content)state [2]);
    piece.setWidth((Float)state [3]);
    piece.setDepth((Float)state [4]);
    piece.setHeight((Float)state [5]);
    piece.setX((Float)state [6]);
    piece.setY((Float)state [7]);
    piece.setElevation((Float)state [8]);
    piece.setAngle((Float)state [9]);
    piece.setName((String)state [10]);
    piece.setDescription((String)state [11]);
    if (state [12] != null) {
      ((HomeLight)piece).setPower((Float)state [12]);
    }
    String [] properties = (String [])state [13];
    for (int i = 0; i < properties.length; i++) {
      piece.setProperty(DEVICE_PROPERTIES [i], properties [i]);
    }
    if (piece.getLevel() != state [14]) {
      piece.setLevel((Level)state [14]);
    }
    piece.setMovable(((Boolean)state [15]).booleanValue());
    if (piece.isHorizontallyRotatable()) {
      // The tilt of a device of a ceiling that slopes, then its sizes in the plan, which the tilt doesn't change
      piece.setPitch((Float)state [16]);
      piece.setRoll((Float)state [17]);
      piece.setWidthInPlan((Float)state [18]);
      piece.setDepthInPlan((Float)state [19]);
      piece.setHeightInPlan((Float)state [20]);
    }
  }

  private void changeHomeProperty(final String name, final String value) {
    final String oldValue = this.home.getProperty(name);
    this.home.setProperty(name, value);
    this.executor.beginTurnUpdate();
    this.homeController.getUndoableEditSupport().postEdit(new AbstractUndoableEdit() {
        @Override
        public void undo() {
          super.undo();
          home.setProperty(name, oldValue);
        }

        @Override
        public void redo() {
          super.redo();
          home.setProperty(name, value);
        }

        @Override
        public String getPresentationName() {
          return "AI assistant edit";
        }
      });
  }

  // ---- add_device ----

  private AssistantSymbols.Type getType(AssistantCommand command, String defaultType) throws IOException {
    String name = command.getString("type") != null ? command.getString("type") : defaultType;
    AssistantSymbols.Type type = AssistantSymbols.getType(name);
    if (type != null && command.getString("mount") != null) {
      // A return grille in a ceiling
      String mount = command.getString("mount").trim().toLowerCase(Locale.ENGLISH);
      AssistantSymbols.Type mounted = mount.equals("ceiling") && type.name.equals("return_grille") ? AssistantSymbols.getType("ceiling_return")
          : mount.equals("ceiling") && type.name.matches("register|wall_register") ? AssistantSymbols.getType("ceiling_register")
          : mount.equals("wall") && type.name.equals("ceiling_return") ? AssistantSymbols.getType("return_grille")
          : mount.equals("wall") && type.name.matches("register|ceiling_register") ? AssistantSymbols.getType("wall_register")
          : mount.equals("floor") && type.name.matches("wall_register|ceiling_register") ? AssistantSymbols.getType("register")
          : type;
      if (!mount.matches("wall|ceiling|floor")
          || mounted.mount != (mount.equals("wall") ? AssistantSymbols.WALL : mount.equals("ceiling") ? AssistantSymbols.CEILING : AssistantSymbols.FLOOR)) {
        throw new IOException("\"mount\" is wall, ceiling or floor, for a return grille (wall or ceiling) and a register: a "
            + type.name + " is fixed " + describeMount(type));
      }
      type = mounted;
    }
    if (type == null) {
      throw new IOException((name == null ? "\"type\" is required" : "unknown type \"" + name + "\"") + "; types: "
          + AssistantSymbols.describeTypes());
    }
    return type;
  }

  static String getStatus(AssistantCommand command) throws IOException {
    String status = command.getString("status");
    if (status == null) {
      return null;
    }
    status = status.trim().toLowerCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
    if (!STATUSES.contains(status)) {
      throw new IOException("\"status\" is as_built, proposed or assumed");
    }
    return status;
  }

  /**
   * Gives a device what a command tells about it and that isn't seen: its status, its source, its load...
   */
  private void setFacts(AssistantCommand command, HomePieceOfFurniture piece) throws IOException {
    String status = getStatus(command);
    if (status != null) {
      piece.setProperty(STATUS_PROPERTY, status);
    }
    if (command.has("source")) {
      piece.setProperty(SOURCE_PROPERTY, command.getString("source") != null && command.getString("source").trim().length() > 0
          ? command.getString("source").trim() : null);
    }
    if (command.has("notes")) {
      piece.setProperty(NOTES_PROPERTY, command.getString("notes") != null && command.getString("notes").trim().length() > 0
          ? command.getString("notes").trim() : null);
    }
    if (command.has("gfci")) {
      // true for a device with its own protection, "load" for one fed from the load side of a GFCI before it
      Object gfci = command.getParameters().get("gfci");
      String text = gfci != null ? gfci.toString().trim().toLowerCase(Locale.ENGLISH) : "false";
      if (!text.matches("true|false|load|protected")) {
        throw new IOException("\"gfci\" is true, false, or \"load\" for a device that a GFCI before it on its circuit protects");
      }
      piece.setProperty(GFCI_PROPERTY, text.equals("false") ? null : text.equals("true") ? "true" : "load");
    }
    String loadKey = command.has("load") ? "load" : command.has("watts") ? "watts" : null;
    if (loadKey != null && (command.getParameters().get(loadKey) == null || Boolean.FALSE.equals(command.getParameters().get(loadKey)))) {
      // The usual load of its type again
      piece.setProperty(LOAD_PROPERTY, null);
    } else if (loadKey != null) {
      double load = command.getDouble(loadKey, Double.NaN);
      if (!(load >= 0 && load <= 100000)) {
        throw new IOException("\"load\" is the load of the device on its circuit in volt-amperes (watts), from 0 to 100000");
      }
      piece.setProperty(LOAD_PROPERTY, format(load));
    }
    if (command.has("amps")) {
      piece.setProperty(PANEL_AMPS_PROPERTY, format(command.getDouble("amps", 0)));
    }
    if (command.has("spaces")) {
      piece.setProperty(PANEL_SPACES_PROPERTY, format(command.getDouble("spaces", 0)));
    }
  }

  /**
   * Returns the offset along its wall of the latch side of a door, <code>distance</code> cm from its casing,
   * as {offset, 1 if it's the latch side that was found from the hinges of the door or 0}.
   */
  static double [] getPlaceBesideDoor(Wall wall, HomePieceOfFurniture door, double distance, double from, double to) {
    double length = wall.getLength();
    double dx = (wall.getXEnd() - wall.getXStart()) / length;
    double dy = (wall.getYEnd() - wall.getYStart()) / length;
    double center = (door.getX() - wall.getXStart()) * dx + (door.getY() - wall.getYStart()) * dy;
    double start = center - door.getWidth() / 2;
    double end = center + door.getWidth() / 2;
    // The hinges of the door: at the left or at the right of its model, then along the wall
    int hinge = 0;
    if (door instanceof HomeDoorOrWindow && ((HomeDoorOrWindow)door).getSashes().length == 1) {
      Sash sash = ((HomeDoorOrWindow)door).getSashes() [0];
      double hingeX = (sash.getXAxis() - 0.5) * (door.isModelMirrored() ? -1 : 1);
      double along = hingeX * (Math.cos(door.getAngle()) * dx + Math.sin(door.getAngle()) * dy);
      if (Math.abs(along) > 0.1) {
        hinge = along > 0 ? 1 : -1;
      }
    }
    double before = start - CASING - distance;
    double after = end + CASING + distance;
    boolean beforeFree = before >= from + 4;
    boolean afterFree = after <= to - 4;
    if (hinge != 0) {
      // The latch is at the other side
      if (hinge > 0 && beforeFree) {
        return new double [] {before, 1};
      } else if (hinge < 0 && afterFree) {
        return new double [] {after, 1};
      }
    }
    if (beforeFree && (!afterFree || before - from >= to - after)) {
      return new double [] {before, 0};
    } else if (afterFree) {
      return new double [] {after, 0};
    }
    return null;
  }

  /**
   * Returns the door a command names with <code>beside</code>, and the wall it stands in.
   */
  private Object [] getDoorAndWall(String token, Wall wall) throws IOException {
    HomeObject item = HomeItemIds.find(this.home, token.trim());
    if (!(item instanceof HomePieceOfFurniture) || !((HomePieceOfFurniture)item).isDoorOrWindow()) {
      throw new IOException("\"beside\" is the id of a door: no door has the id \"" + token + "\"");
    }
    HomePieceOfFurniture door = (HomePieceOfFurniture)item;
    if (wall == null) {
      double best = Double.MAX_VALUE;
      for (Wall other : this.home.getWalls()) {
        if (other.getLevel() == door.getLevel() && HomeQuantities.isStraight(other) && other.getLength() >= 1) {
          double distance = java.awt.geom.Line2D.ptSegDist(other.getXStart(), other.getYStart(), other.getXEnd(), other.getYEnd(),
              door.getX(), door.getY());
          if (distance < best && distance <= other.getThickness() / 2 + door.getDepth() / 2 + 3) {
            best = distance;
            wall = other;
          }
        }
      }
      if (wall == null) {
        throw new IOException("the door " + token.trim() + " stands in no straight wall: give \"wall\" and \"offset\"");
      }
    }
    return new Object [] {door, wall};
  }

  /** A device given by a point joins a wall whose face is closer than this. */
  private static final double WALL_REACH = 30;
  /** The lowest a device goes under the floor of its level, outdoors. */
  private static final double MIN_HEIGHT = -300;

  /**
   * Returns the straight wall of a level whose face is the closest to a point, at {@value #WALL_REACH} cm
   * at most, as {wall, distance along it, distance from its middle line with its sign (positive at its left)},
   * or <code>null</code>.
   */
  private Object [] getWallNear(Level level, double x, double y) {
    Object [] best = null;
    double bestDistance = WALL_REACH;
    for (Wall wall : this.home.getWalls()) {
      double length = wall.getLength();
      if (wall.getLevel() != level || !HomeQuantities.isStraight(wall) || length < 1) {
        continue;
      }
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      double along = (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy;
      double side = (x - wall.getXStart()) * dy - (y - wall.getYStart()) * dx;
      if (along < 0 || along > length) {
        continue;
      }
      double distance = Math.abs(Math.abs(side) - wall.getThickness() / 2);
      if (Math.abs(side) <= wall.getThickness() / 2) {
        // In the wall: its closest face
        distance = 0;
      }
      if (distance < bestDistance || distance == bestDistance && best != null && Math.abs(side) < Math.abs((Double)best [2])) {
        bestDistance = distance;
        best = new Object [] {wall, Double.valueOf(along), Double.valueOf(side)};
      }
    }
    return best;
  }

  /**
   * Returns <code>true</code> if a room of the level of a wall is at a side of it, at a distance from its start.
   */
  private boolean hasRoomAt(Wall wall, double offset, boolean left) {
    double [] place = getPlaceOnWall(wall, offset, left, 12);
    for (Room room : this.home.getRooms()) {
      if (room.getLevel() == wall.getLevel() && room.getPointCount() >= 3 && room.containsPoint((float)place [0], (float)place [1], 0)
          && !HomeDefects.isOutdoorRoom(this.home, room)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the height of a device above the floor of its level that a command gives, or NaN: the one
   * of <code>height</code>, measured from the floor or, with <code>"height_from":"grade"</code>, from the ground.
   * @param place {x, y} of the device, or <code>null</code> if it isn't known yet
   * @param reason gets how the height was worked out
   */
  private double getHeight(AssistantCommand command, Level level, double [] place, String [] reason) throws IOException {
    double height = command.getDouble("height", command.getDouble("elevation", Double.NaN));
    String from = command.getString("height_from") != null ? command.getString("height_from").trim().toLowerCase(Locale.ENGLISH) : "floor";
    if (!from.equals("floor") && !from.equals("grade") && !from.equals("ground")) {
      throw new IOException("\"height_from\" is floor (the floor of the level, by default) or grade (the ground outdoors)");
    }
    if (!from.equals("floor")) {
      if (Double.isNaN(height)) {
        throw new IOException("\"height_from\":\"grade\" comes with a \"height\" above the ground");
      }
      Float ground = place != null ? this.executor.getShapeCommands().getTerrainHeight((float)place [0], (float)place [1]) : null;
      double grade = ground != null ? ground.doubleValue() : 0;
      double floor = HomeDefects.getElevation(level);
      reason [0] = " (" + format(height) + " cm above the ground, which is " + (ground != null ? "" : "taken ")
          + "at " + format(grade) + " cm there, " + format(Math.abs(grade - floor)) + " cm " + (grade <= floor ? "under" : "over")
          + " the floor of the level)";
      height += grade - floor;
    }
    if (!Double.isNaN(height) && (height < MIN_HEIGHT || !AssistantCommandExecutor.sizeSane(Math.abs(height) + 1))) {
      throw new IOException("\"height\" is out of range");
    }
    return height;
  }

  /**
   * Throws an exception if a device gets a height under the floor elsewhere than at the outer side of a wall.
   */
  private void checkHeight(double height, AssistantSymbols.Type type, Wall wall, double offset, boolean left) throws IOException {
    if (height < 0) {
      if (type.mount != AssistantSymbols.WALL || wall == null) {
        throw new IOException("a \"height\" under the floor is for a device on the outer side of a wall, over a lower ground");
      } else if (hasRoomAt(wall, offset, left)) {
        throw new IOException("\"height\" is negative, and a room is at the " + (left ? "left" : "right") + " side of the wall "
            + getId(wall) + ": a device goes under the floor of its level only outdoors (give \"side\":\""
            + (left ? "right" : "left") + "\" for the other side)");
      }
    }
  }

  private static final String TILTED_REMARK = "the devices of a ceiling that slopes are tilted to the slope and lie on it";
  private static final String LOWERED_REMARK = "the devices of a wall lower than their usual height are under its top";
  private static final List<String> ADD_DEVICE_KEYS = Arrays.asList("action", "type", "wall", "offset", "from", "side", "height",
      "elevation", "height_from", "gang", "style", "plate", "circuit", "controls", "status", "source", "load", "watts", "gfci",
      "label", "beside", "distance", "x", "y", "free", "angle", "level", "notes", "amps", "spaces", "mount", "outside", "snap",
      "stud_spacing");
  private static final List<String> MODIFY_DEVICE_KEYS = Arrays.asList("action", "id", "ids", "target", "where", "names", "type",
      "wall", "offset", "from", "side", "height", "elevation", "height_from", "gang", "style", "plate", "circuit", "controls",
      "status", "source", "load", "watts", "gfci", "label", "beside", "distance", "x", "y", "free", "level", "notes", "amps",
      "spaces", "mount", "reroute", "outside", "system");
  private static final List<String> CHECK_SYSTEMS_KEYS = Arrays.asList("action", "rooms", "room", "id", "ids", "target", "where",
      "severity");

  /**
   * Returns the level of a device given by a point: the one a command names, the selected one if a
   * room of it is at that point, or the only level that has a room there.
   * @param reason gets what to tell about the choice
   */
  private Level getPointLevel(AssistantCommand command, double x, double y, List<String> notes, String [] reason) throws IOException {
    Level level = this.executor.getShapeCommands().getLevel(command, command.getAction(), notes);
    if (command.getString("level") != null || Double.isNaN(x) || Double.isNaN(y)) {
      return level;
    }
    List<Level> levels = new ArrayList<Level>();
    for (Room room : this.home.getRooms()) {
      if (room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room) && room.containsPoint((float)x, (float)y, 0)
          && !levels.contains(room.getLevel())) {
        levels.add(room.getLevel());
      }
    }
    if (levels.contains(level)) {
      levels.remove(level);
      if (!levels.isEmpty() && levels.get(0) != null) {
        reason [0] = ". A room of the level " + levels.get(0).getName() + " is at that point too: \"level\":\""
            + levels.get(0).getName() + "\" puts it there";
      }
      return level;
    } else if (levels.size() == 1 && levels.get(0) != null) {
      reason [0] = ". It went to the level " + levels.get(0).getName() + ", the only one that has a room at that point"
          + (level != null ? " (the selected level is " + level.getName() + ")" : "") + ": \"level\" puts it on an other one";
      return levels.get(0);
    }
    return level;
  }

  /**
   * Returns the distance from a point to the rooms and the walls of a level, 0 if it is in one of them
   * or if the level has no room.
   */
  double getDistanceOutside(Level level, double x, double y) {
    double distance = Double.MAX_VALUE;
    for (Room room : this.home.getRooms()) {
      if (room.getLevel() == level && room.getPointCount() >= 3) {
        if (room.containsPoint((float)x, (float)y, 0)) {
          return 0;
        }
        float [][] points = room.getPoints();
        for (int i = 0; i < points.length; i++) {
          float [] next = points [(i + 1) % points.length];
          distance = Math.min(distance, java.awt.geom.Line2D.ptSegDist(points [i][0], points [i][1], next [0], next [1], x, y));
        }
      }
    }
    if (distance == Double.MAX_VALUE) {
      return 0;
    }
    for (Wall wall : this.home.getWalls()) {
      if (wall.getLevel() == level) {
        double wallDistance = java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(), x, y)
            - wall.getThickness() / 2;
        if (wallDistance <= 1) {
          return 0;
        }
        distance = Math.min(distance, wallDistance);
      }
    }
    return distance;
  }

  private void addDevice(AssistantCommand command, String defaultType, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, ADD_DEVICE_KEYS);
    AssistantSymbols.Type type = getType(command, defaultType);
    AssistantDevices.Options options = getOptions(command, type, null);
    double x = command.getDouble("x", Double.NaN);
    double y = command.getDouble("y", Double.NaN);
    double height;
    String [] heightReason = {""};
    String wallTopReason = "";
    String label = command.getString("label") != null && command.getString("label").trim().length() > 0
        ? command.getString("label").trim() : null;
    getStatus(command);
    HomePieceOfFurniture piece;
    String place;
    // A device of a wall given by a point joins the wall beside that point
    Wall nearWall = null;
    String nearReason = "";
    String [] levelReason = {""};
    boolean free = command.getBoolean("free", false);
    if (command.getString("wall") == null && command.getString("beside") == null && type.mount == AssistantSymbols.WALL && !free
        && !Double.isNaN(x) && !Double.isNaN(y) && AssistantCommandExecutor.coordinateSane(x) && AssistantCommandExecutor.coordinateSane(y)) {
      Level pointLevel = getPointLevel(command, x, y, notes, levelReason);
      Object [] near = getWallNear(pointLevel, x, y);
      if (near == null && command.getString("level") == null) {
        // The only other level that has a wall there
        Level found = null;
        int count = 0;
        for (Level other : this.home.getLevels()) {
          if (other != pointLevel && other.isViewable() && getWallNear(other, x, y) != null) {
            found = other;
            count++;
          }
        }
        if (count == 1) {
          levelReason [0] = ". It went to the level " + found.getName() + ", the only one that has a wall at that point"
              + (pointLevel != null ? " (the selected level is " + pointLevel.getName() + ")" : "") + ": \"level\" puts it on an other one";
          pointLevel = found;
          near = getWallNear(pointLevel, x, y);
        }
      }
      if (near != null) {
        nearWall = (Wall)near [0];
        nearReason = ", the wall the closest to (" + format(x) + ", " + format(y) + ")";
      } else if (!command.has("angle")) {
        throw new IOException("no straight wall has a face at less than " + format(WALL_REACH) + " cm from (" + format(x) + ", "
            + format(y) + ")" + (pointLevel != null ? " on the level " + pointLevel.getName() : "") + ": a " + type.name
            + " stands on a wall. Give \"wall\":\"W#\" with \"offset\", a point closer to its wall, or \"free\":true "
            + "to leave it at that point, on no wall");
      }
    }
    if (command.getString("wall") != null || command.getString("beside") != null || nearWall != null) {
      Wall wall = nearWall != null ? nearWall : command.getString("wall") != null ? getWall(command.getString("wall")) : null;
      HomePieceOfFurniture door = null;
      if (command.getString("beside") != null) {
        Object [] doorAndWall = getDoorAndWall(command.getString("beside"), wall);
        door = (HomePieceOfFurniture)doorAndWall [0];
        wall = (Wall)doorAndWall [1];
      }
      double length = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      boolean pointGiven = !Double.isNaN(x) && !Double.isNaN(y);
      double offset;
      String offsetReason = "";
      if (door != null && !command.has("offset")) {
        double distance = command.getDouble("distance", SWITCH_DISTANCE);
        if (!(distance >= 0 && distance <= 300)) {
          throw new IOException("\"distance\" is the distance from the casing of the door to the center of the device, from 0 to 300 cm");
        }
        double [] beside = getPlaceBesideDoor(wall, door, distance, 0, length);
        if (beside == null) {
          throw new IOException("the wall " + getId(wall) + " has no room for a device " + format(distance)
              + " cm beside the door " + command.getString("beside").trim());
        }
        offset = beside [0];
        offsetReason = beside [1] > 0 ? ", at the latch side of the door " + getId(door)
            : ", beside the door " + getId(door) + " (its hinges aren't known, or its latch side has no room)";
      } else {
        offset = command.getDouble("offset", pointGiven
            ? Math.max(0, Math.min(length, (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy)) : length / 2);
        if (offset < 0 || offset > length) {
          throw new IOException("\"offset\" goes from 0 to " + format(length) + " cm, the length of the wall " + getId(wall));
        }
        if (command.getString("from") != null) {
          String from = command.getString("from").trim().toLowerCase(Locale.ENGLISH);
          if (!from.equals("start") && !from.equals("end")) {
            throw new IOException("\"from\" is start or end: the end of the wall that \"offset\" is measured from");
          } else if (from.equals("end")) {
            offset = length - offset;
          }
        }
      }
      if (command.getString("snap") != null) {
        // Beside a stud: a box is nailed to the side of one, and studs are counted from the start of the wall
        String snap = command.getString("snap").trim().toLowerCase(Locale.ENGLISH);
        if (!snap.matches("studs?|stud_bays?")) {
          throw new IOException("\"snap\" is \"studs\": the device goes beside the closest stud, counted every \"stud_spacing\" cm "
              + "(40.64, 16 in, by default) from the start of the wall");
        }
        double spacing = command.getDouble("stud_spacing", STUD_SPACING);
        if (!(spacing >= 20 && spacing <= 122)) {
          throw new IOException("\"stud_spacing\" goes from 20 to 122 cm: 40.64 for 16 in, 61 for 24 in");
        }
        // The closest stud of the layout of the wall, or of the regular one when it has none
        HomeWallStuds.Layout studLayout = HomeWallStuds.getLayout(wall);
        double stud = Math.rint((offset - STUD_WIDTH / 2) / spacing) * spacing + STUD_WIDTH / 2;
        if (studLayout != null) {
          double closest = Double.NaN;
          for (Double position : HomeWallStuds.getStudPositions(HomeWallStuds.getMembers(this.home, wall, spacing))) {
            if (Double.isNaN(closest) || Math.abs(position.doubleValue() - offset) < Math.abs(closest - offset)) {
              closest = position.doubleValue();
            }
          }
          if (!Double.isNaN(closest)) {
            stud = closest;
          }
        }
        double beside = STUD_WIDTH / 2 + Math.min(type.width, 12) / 2;
        double snapped = offset >= stud ? stud + beside : stud - beside;
        if (snapped < 0 || snapped > length) {
          snapped = offset >= stud ? stud - beside : stud + beside;
        }
        if (HomeWallStuds.isFramedBoxType(type.name, type.width)) {
          // A box too wide for the space between two studs: its side against a stud, never across a stud
          // that was measured. The assumed studs behind it are cut once it stands there
          List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, wall, spacing);
          double best = Double.NaN;
          double bestStud = Double.NaN;
          for (Double position : HomeWallStuds.getStudPositions(members)) {
            for (double candidate : new double [] {position.doubleValue() - STUD_WIDTH / 2 - type.width / 2,
                                                   position.doubleValue() + STUD_WIDTH / 2 + type.width / 2}) {
              boolean clear = candidate - type.width / 2 >= -0.01 && candidate + type.width / 2 <= length + 0.01;
              for (HomeWallStuds.Member member : members) {
                if (member.isFullStud() && member.isAsBuilt()
                    && Math.min(member.getEnd(), candidate + type.width / 2) - Math.max(member.getStart(), candidate - type.width / 2)
                        > HomeWallStuds.BOX_OVERLAP) {
                  clear = false;
                }
              }
              if (clear && (Double.isNaN(best) || Math.abs(candidate - offset) < Math.abs(best - offset))) {
                best = candidate;
                bestStud = position.doubleValue();
              }
            }
          }
          if (Double.isNaN(best)) {
            snapped = Double.NaN;
            offsetReason += ", where it was asked: its box of " + format(type.width) + " cm fits between no two measured studs of "
                + getId(wall) + " (list_wall_studs tells the ones it overlaps)";
          } else {
            snapped = best;
            stud = bestStud;
            offsetReason += ", its box of " + format(type.width) + " cm against the side of a stud and framed as an opening "
                + "(the assumed studs behind it are cut, a stud at each side, a block over and under it)";
          }
        }
        if (snapped >= 0 && snapped <= length) {
          offset = snapped;
          offsetReason += ", beside the stud " + format(Math.max(0, stud)) + " cm from the start of the wall ("
              + (studLayout != null ? "the layout of studs stored with the wall, " + (studLayout.isAsBuilt() ? "as built"
                  : studLayout.hasMeasuredStuds() ? "partly measured" : "assumed") + ")"
                  : "studs counted every " + format(spacing) + " cm from there: where they would be, not where they are)");
        }
      }
      String side = command.getString("side");
      boolean left;
      String sideReason = "";
      if (side != null) {
        side = side.trim().toLowerCase(Locale.ENGLISH);
        if (!side.equals("left") && !side.equals("right")) {
          throw new IOException("\"side\" is left or right: the side of the wall seen from its start to its end");
        }
        left = side.equals("left");
      } else {
        // Left of the wall: dy, -dx
        double pointSide = pointGiven ? (x - wall.getXStart()) * dy - (y - wall.getYStart()) * dx : 0;
        if (Math.abs(pointSide) > 0.5) {
          left = pointSide > 0;
          sideReason = nearWall != null ? "" : ", the side of the point given";
        } else {
          double [] leftPlace = getPlaceOnWall(wall, offset, true, type.depth);
          double [] rightPlace = getPlaceOnWall(wall, offset, false, type.depth);
          boolean roomAtLeft = false;
          boolean roomAtRight = false;
          for (Room room : this.home.getRooms()) {
            if (room.getLevel() == wall.getLevel()) {
              roomAtLeft |= room.containsPoint((float)leftPlace [0], (float)leftPlace [1], 0);
              roomAtRight |= room.containsPoint((float)rightPlace [0], (float)rightPlace [1], 0);
            }
          }
          left = roomAtLeft || !roomAtRight;
          sideReason = roomAtLeft != roomAtRight ? ", the side of a room"
              : "; give \"side\":\"right\" for the other side";
        }
      }
      double [] wallPlace = getPlaceOnWall(wall, offset, left, type.depth);
      height = getHeight(command, wall.getLevel(), wallPlace, heightReason);
      checkHeight(height, type, wall, offset, left);
      piece = createDevice(type, options, wall.getLevel(), wallPlace [0], wallPlace [1], wallPlace [2], height,
          getCeilingHeight(wall.getLevel(), wall), new double [] {wallPlace [3], wallPlace [4]}, label, command.getString("circuit"));
      piece.setProperty(HOST_PROPERTY, formatHost(wall, left, offset));
      place = "on the " + (left ? "left" : "right") + " side of the wall " + getId(wall) + nearReason + sideReason + ", "
          + format(offset) + " cm from its start" + offsetReason + (nearWall != null ? ", which it follows" : "");
      if (type.mount == AssistantSymbols.WALL) {
        wallTopReason = fitUnderWallTop(piece, wall, offset, !Double.isNaN(height));
      }
    } else {
      if (!AssistantCommandExecutor.coordinateSane(x) || !AssistantCommandExecutor.coordinateSane(y)
          || Double.isNaN(x) || Double.isNaN(y)) {
        throw new IOException("give \"wall\":\"W#\" and \"offset\", or \"x\" and \"y\"");
      }
      Level level = getPointLevel(command, x, y, notes, levelReason);
      height = getHeight(command, level, new double [] {x, y}, heightReason);
      checkHeight(height, type, null, 0, false);
      double outside = getDistanceOutside(level, x, y);
      if (outside > WALL_REACH && !command.getBoolean("outside", false) && !"condenser".equals(type.name)) {
        levelReason [0] += ". Warning: (" + format(x) + ", " + format(y) + ") is " + format(Math.round(outside))
            + " cm outside the rooms and the walls of " + (level != null ? "the level " + level.getName() : "the home")
            + ": check the point (the pixels of a picture aren't centimeters), or give \"outside\":true if it is meant";
      }
      String [] ceilingSource = {null};
      double ceiling = getCeilingHeightAt(level, x, y, ceilingSource);
      piece = createDevice(type, options, level, x, y, Math.toRadians(command.getDouble("angle", 0)), height,
          ceiling, null, label, command.getString("circuit"));
      place = "at (" + format(x) + ", " + format(y) + ")"
          + (type.mount == AssistantSymbols.WALL ? ", on no wall: it follows none" : "");
      if (type.mount == AssistantSymbols.CEILING && Double.isNaN(height)) {
        // On its ceiling: tilted to its slope, or hung plumb from it
        heightReason [0] = mountOnCeiling(piece, type, options);
      }
    }
    setFacts(command, piece);
    this.executor.getShapeCommands().add(piece);
    HomeItemTags.showTagsColumn(this.home);
    tally [0]++;
    String controls = "";
    if (command.has("controls")) {
      controls = "; " + setControls(Collections.singletonList(piece), command.getStringList("controls"), true, notes);
    }
    notes.add("Added the " + type.category + " symbol " + getId(piece) + " \"" + piece.getName() + "\" (" + type.name + ") "
        + place + ", " + describeHeight(type, piece) + heightReason [0] + wallTopReason
        + (piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) != null
            ? ", circuit \"" + piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) + "\"" : "")
        + (AssistantDevices.hasPlate(type) && (command.has("plate") || command.has("gang") || command.has("style"))
            ? ": " + describeKind(type, piece) : "")
        + controls + describeUnknownCircuit(piece) + levelReason [0]);
  }

  /**
   * Returns what check_systems tells about a device that passes the top of its wall or the roof over it
   * (device_above_wall), as a switch at its usual height on a knee wall, or the ceiling over it
   * (device_above_ceiling), as a light put at the height of the level in a room whose ceiling is lower
   * or slopes; <code>null</code> otherwise.
   * @param roofs the roofs of {@link #getDeviceRoofs()}
   */
  String getAboveProblem(HomePieceOfFurniture device, AssistantSymbols.Type type, Wall wall, List<HomeRoofs.Roof> roofs) {
    double top = device.getElevation() + device.getHeight();
    if (type.mount == AssistantSymbols.WALL && wall != null && HomeQuantities.isStraight(wall) && wall.getLength() >= 1
        && wall.getLevel() == device.getLevel()) {
      double offset;
      try {
        offset = Double.parseDouble(device.getProperty(HOST_PROPERTY).split(";") [2]);
      } catch (RuntimeException ex) {
        return null;
      }
      double [] limit = getWallMountLimit(device, wall, offset, roofs);
      // A little into the underside of the eaves isn't told
      if (top > limit [0] + (limit [1] == 0 ? 0.5 : 3)) {
        double center = Math.max(device.getHeight() / 2, limit [0] - WALL_TOP_MARGIN - device.getHeight() / 2);
        return "[device_above_wall] " + describe(device) + " passes "
            + (limit [1] == 0 ? "the top of the wall " + getId(wall) : limit [1] == 1 ? "the underside of the roof over it, on the wall " + getId(wall) + ","
                : "the ceiling of the room in front of the wall " + getId(wall))
            + " by " + format(Math.round((top - limit [0]) * 10) / 10.) + " cm: its top is " + format(Math.round(top * 10) / 10.)
            + " cm above the floor and " + (limit [1] == 0 ? "the wall is " : limit [1] == 1 ? "that roof is " : "that ceiling is ")
            + format(Math.round(limit [0] * 10) / 10.) + " cm high there, so it shows above the wall, on the roof over it, or is hidden "
            + "behind the ceiling - {\"action\":\"modify_device\",\"id\":\""
            + getId(device) + "\",\"height\":" + format(Math.floor(center * 10) / 10.) + "} puts it under it";
      }
    } else if (type.mount == AssistantSymbols.CEILING && device.getLevel() != null
               && getRoomAt(device.getLevel(), device.getX(), device.getY()) != null
               && (device.isHorizontallyRotated() || device.getProperty(AssistantDeviceMount.ROD_PROPERTY) != null)) {
      Room room = getRoomAt(device.getLevel(), device.getX(), device.getY());
      double excess = 0;
      if (device.isHorizontallyRotated()) {
        // Tilted to its slope: the corners and the middle of its top against the ceiling over them
        for (double [] point : AssistantDeviceMount.getMountFace(device)) {
          if (getRoomAt(device.getLevel(), point [0], point [1]) == room) {
            excess = Math.max(excess, point [2] - getCeilingHeightAt(device.getLevel(), point [0], point [1], null));
          }
        }
      } else {
        // Hung on a rod: its mount against the ceiling over it, and its blades against the ceiling over them
        excess = Math.max(top - AssistantSymbols.FAN_MOUNT / 2 - getCeilingHeightAt(device.getLevel(), device.getX(), device.getY(), null),
            device.getElevation() + AssistantSymbols.FAN_BLADES_TOP - getLowestCeilingAround(device.getLevel(), device.getX(), device.getY(),
                device.getWidth() / 2));
      }
      if (excess > 2) {
        return "[device_above_ceiling] " + describe(device) + " passes its ceiling by " + format(Math.round(excess * 10) / 10.) + " cm: "
            + (device.isHorizontallyRotated() ? "it is tilted " + format(Math.round(AssistantDeviceMount.getTiltAngle(device) * 10) / 10.)
                + " degrees, and the ceiling over it has another slope or another height now"
                : "the ceiling over its mount or over its blades is lower now")
            + ", so it is hidden in the ceiling, or comes out of the roof behind it - {\"action\":\"modify_device\",\"id\":\""
            + getId(device) + "\",\"x\":" + format(device.getX()) + ",\"y\":" + format(device.getY()) + "} puts it on its ceiling again";
      }
    } else if (type.mount == AssistantSymbols.CEILING && device.getLevel() != null
               && getRoomAt(device.getLevel(), device.getX(), device.getY()) != null) {
      String [] source = {null};
      double ceiling = getCeilingHeightAt(device.getLevel(), device.getX(), device.getY(), source);
      // A room without a ceiling of its own may be open to the level above: the roofs are its limit
      boolean ownCeiling = !"the height of the level".equals(source [0]);
      double lowest = getLowestCeilingOver(device.getLevel(), device.getX(), device.getY(), device.getWidth(), device.getDepth(),
          device.getAngle(), roofs, ownCeiling);
      double allowed = ownCeiling ? Math.min(ceiling, lowest + CEILING_EMBED) : lowest + CEILING_EMBED;
      if (top > allowed + 1) {
        return "[device_above_ceiling] " + describe(device) + " is above its ceiling: its top is " + format(Math.round(top * 10) / 10.)
            + " cm above the floor, and " + (ownCeiling
                ? source [0] + " is " + format(Math.round(ceiling * 10) / 10.) + " cm high over its middle"
                    + (lowest < ceiling - 0.5 ? ", the ceiling or the roof coming down to " + format(Math.round(lowest * 10) / 10.)
                        + " cm over its lowest side" : "")
                : "the underside of the roof over it comes down to " + format(Math.round(lowest * 10) / 10.) + " cm over its lowest side")
            + ", so it is hidden in the ceiling, or comes out of the roof behind it - {\"action\":\"modify_device\",\"id\":\""
            + getId(device) + (ownCeiling && lowest < ceiling - 0.5
                // Under a slope: mounted again, tilted to it
                ? "\",\"x\":" + format(device.getX()) + ",\"y\":" + format(device.getY()) + "} puts it on its ceiling again"
                : "\",\"height\":" + format(Math.floor(allowed * 10) / 10.) + "} puts its top there");
      }
    }
    return null;
  }

  /**
   * Returns a remark if the circuit of a device isn't one of the circuits of the home, when it has some.
   */
  private String describeUnknownCircuit(HomePieceOfFurniture piece) {
    String circuit = piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY);
    List<Map<String, Object>> circuits = getCircuits();
    if (circuit != null && !circuits.isEmpty() && findCircuit(circuits, circuit) == null) {
      return ". No circuit is named \"" + circuit + "\": add_circuit gives it its breaker";
    }
    return "";
  }

  static String describeHeight(AssistantSymbols.Type type, HomePieceOfFurniture piece) {
    if (type.mount == AssistantSymbols.WALL) {
      double center = piece.getElevation() + piece.getHeight() / 2;
      return "its center " + format(Math.abs(center)) + " cm " + (center < 0 ? "under" : "above") + " the floor";
    } else if (type.mount == AssistantSymbols.CEILING && piece.getProperty(AssistantDeviceMount.ROD_PROPERTY) != null) {
      return "its mount " + format(Math.round((piece.getElevation() + piece.getHeight() - AssistantSymbols.FAN_MOUNT / 2) * 10) / 10.)
          + " cm above the floor";
    } else if (type.mount == AssistantSymbols.CEILING && piece.isHorizontallyRotated()) {
      return "the middle of its top " + format(Math.round(AssistantDeviceMount.getMountFace(piece) [4][2] * 10) / 10.) + " cm above the floor";
    } else if (type.mount == AssistantSymbols.CEILING) {
      return "its top " + format(piece.getElevation() + piece.getHeight()) + " cm above the floor";
    } else {
      return piece.getElevation() == 0 ? "on the floor" : format(piece.getElevation()) + " cm above the floor";
    }
  }

  // ---- modify_device and adopt_device ----

  private List<HomePieceOfFurniture> getPieces(AssistantCommand command) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (Selectable item : this.executor.resolveTargets(command)) {
      if (item instanceof HomePieceOfFurniture && !pieces.contains(item)) {
        pieces.add((HomePieceOfFurniture)item);
      }
    }
    return pieces;
  }

  private void modifyDevices(final AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<HomePieceOfFurniture> pieces = getPieces(command);
    for (HomePieceOfFurniture piece : pieces) {
      if (getType(piece) == null) {
        throw new IOException(describe(piece) + " isn't a device: adopt_device makes it one");
      }
    }
    if (pieces.isEmpty()) {
      throw new IOException("give the devices with \"id\" or \"ids\"");
    }
    this.executor.warnUnknownKeys(command, MODIFY_DEVICE_KEYS);
    boolean movedOnWall = command.has("offset") || command.has("side") || command.has("wall") || command.has("beside");
    final boolean pointGiven = command.has("x") || command.has("y");
    if ((movedOnWall || pointGiven) && pieces.size() > 1) {
      throw new IOException("\"wall\", \"offset\", \"side\", \"beside\", \"x\" and \"y\" move one device, not " + pieces.size());
    }
    List<String> rerouted = new ArrayList<String>();
    getStatus(command);
    List<String> done = new ArrayList<String>();
    for (final HomePieceOfFurniture piece : pieces) {
      final String [] heightReason = {""};
      final double height = getHeight(command, piece.getLevel(), new double [] {piece.getX(), piece.getY()}, heightReason);
      final AssistantSymbols.Type oldType = getType(piece);
      final AssistantSymbols.Type type = command.getString("type") != null ? getType(command, null) : oldType;
      if (type.mount != oldType.mount) {
        throw new IOException("a device fixed " + describeMount(oldType) + " doesn't become one fixed " + describeMount(type)
            + ": delete it and add the other one");
      }
      final AssistantDevices.Options options = getOptions(command, type, piece);
      final boolean look = type != oldType || command.has("plate") || command.has("gang") || command.has("style");
      // Its system: the one given, the one of its new type, or the one of its type for a device that had the
      // low voltage layer of the electrical trade and whose type is given again
      final String oldSystem = AssistantDevices.getSystem(piece, oldType);
      String givenSystem = null;
      if (command.has("system")) {
        givenSystem = command.getString("system") != null ? AssistantDevices.getDeviceSystem(command.getString("system"), type) : null;
        if (givenSystem == null) {
          throw new IOException("\"system\" is one of " + join(AssistantDevices.getDeviceSystems(type), ", ") + " for "
              + describe(piece) + ", a " + type.name + " (the systems of its trade; \"type\" changes what it is)");
        }
      }
      final String newSystem = givenSystem != null ? givenSystem
          : type != oldType || command.getString("type") != null && AssistantDevices.OLD_LOW_VOLTAGE.equals(oldSystem)
              ? AssistantDevices.getSystem(type)
              : oldSystem;
      // Where it goes
      Wall wall = getHostWall(piece.getProperty(HOST_PROPERTY));
      String [] host = piece.getProperty(HOST_PROPERTY) != null ? piece.getProperty(HOST_PROPERTY).split(";") : null;
      double offset = host != null && wall != null ? Double.parseDouble(host [2]) : Double.NaN;
      boolean left = host == null || "left".equals(host [1]);
      String place = "";
      boolean moved = movedOnWall;
      double [] newPoint = null;
      Level newLevel = command.getString("level") != null
          ? this.executor.getShapeCommands().getLevel(command, command.getAction(), notes) : piece.getLevel();
      double newCeiling = Double.NaN;
      if (pointGiven) {
        double x = command.getDouble("x", piece.getX());
        double y = command.getDouble("y", piece.getY());
        if (!AssistantCommandExecutor.coordinateSane(x) || !AssistantCommandExecutor.coordinateSane(y)) {
          throw new IOException("\"x\" or \"y\" is out of range");
        }
        if (type.mount == AssistantSymbols.WALL && !command.getBoolean("free", false) && !movedOnWall) {
          // As add_device does: on the wall beside the point, at the side of the point
          Object [] near = getWallNear(newLevel, x, y);
          if (near == null) {
            throw new IOException("no straight wall has a face at less than " + format(WALL_REACH) + " cm from (" + format(x)
                + ", " + format(y) + ")" + (newLevel != null ? " on the level " + newLevel.getName() : "") + ": " + describe(piece)
                + " wasn't moved. Give \"wall\" with \"offset\", a point closer to its wall, or \"free\":true to leave it on no wall");
          }
          wall = (Wall)near [0];
          offset = ((Double)near [1]).doubleValue();
          if (Math.abs(((Double)near [2]).doubleValue()) > 0.5) {
            left = ((Double)near [2]).doubleValue() > 0;
          }
          moved = true;
        } else if (!movedOnWall) {
          newPoint = new double [] {x, y};
          if (type.mount == AssistantSymbols.CEILING && Double.isNaN(height)) {
            String [] ceilingSource = {null};
            newCeiling = getCeilingHeightAt(newLevel, x, y, ceilingSource);
          }
          place = ", at (" + format(x) + ", " + format(y) + ")"
              + (type.mount == AssistantSymbols.WALL ? ", on no wall: it follows none" : "");
        }
      } else if (command.getString("level") != null && newLevel != piece.getLevel() && !movedOnWall) {
        newPoint = new double [] {piece.getX(), piece.getY()};
        place = ", on the level " + (newLevel != null ? newLevel.getName() : "");
      }
      if (moved) {
        if (command.getString("wall") != null) {
          Wall newWall = getWall(command.getString("wall"));
          if (newWall != wall) {
            wall = newWall;
            offset = Double.isNaN(offset) ? wall.getLength() / 2 : Math.min(offset, wall.getLength());
          }
        }
        if (command.getString("beside") != null) {
          Object [] doorAndWall = getDoorAndWall(command.getString("beside"), command.getString("wall") != null ? wall : null);
          wall = (Wall)doorAndWall [1];
          double [] beside = getPlaceBesideDoor(wall, (HomePieceOfFurniture)doorAndWall [0],
              command.getDouble("distance", SWITCH_DISTANCE), 0, wall.getLength());
          if (beside == null) {
            throw new IOException("the wall " + getId(wall) + " has no room for a device beside the door "
                + command.getString("beside").trim());
          }
          offset = beside [0];
        }
        if (wall == null) {
          throw new IOException(describe(piece) + " stands on no wall: give \"wall\"");
        }
        if (command.has("offset")) {
          offset = command.getDouble("offset", offset);
          if ("end".equalsIgnoreCase(command.getString("from"))) {
            offset = wall.getLength() - offset;
          }
        }
        if (!(offset >= 0 && offset <= wall.getLength())) {
          throw new IOException("\"offset\" goes from 0 to " + format(wall.getLength()) + " cm, the length of the wall " + getId(wall));
        }
        if (command.getString("side") != null) {
          String side = command.getString("side").trim().toLowerCase(Locale.ENGLISH);
          if (!side.equals("left") && !side.equals("right")) {
            throw new IOException("\"side\" is left or right: the side of the wall seen from its start to its end");
          }
          left = side.equals("left");
        }
        place = ", on the " + (left ? "left" : "right") + " side of the wall " + getId(wall) + " " + format(offset) + " cm from its start";
      }
      if (height < 0) {
        checkHeight(height, type, wall, Double.isNaN(offset) ? 0 : offset, left);
      }
      final Object [] model = look ? getModel(type, options) : null;
      final Wall newWall = wall;
      final double newOffset = offset;
      final boolean newLeft = left;
      final boolean move = moved;
      final double [] movedPoint = newPoint;
      final Level movedLevel = newLevel;
      final double movedCeiling = newCeiling;
      final float [] oldPlace = {piece.getX(), piece.getY(), piece.getElevation()};
      final Level oldLevel = piece.getLevel();
      final IOException [] failure = {null};
      final String [] wallTopReason = {""};
      final String [] mountReason = {null};
      change(piece, new Runnable() {
          public void run() {
            try {
              double center = piece.getElevation() + piece.getHeight() / 2;
              double top = !Double.isNaN(movedCeiling) ? movedCeiling : piece.getElevation() + piece.getHeight();
              if (model != null) {
                AssistantGeneratedModel generatedModel = (AssistantGeneratedModel)model [0];
                piece.setModel(generatedModel.getModel());
                piece.setIcon(generatedModel.getIcon());
                piece.setPlanIcon((Content)model [1]);
                piece.setWidth(generatedModel.getWidth());
                piece.setDepth(generatedModel.getDepth());
                piece.setHeight(generatedModel.getHeight());
                if (piece.getName() != null && piece.getName().equals(oldType.label)) {
                  piece.setName(type.label);
                }
                piece.setProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY, type.name);
                if (AssistantDevices.hasPlate(type)) {
                  piece.setProperty(PLATE_PROPERTY, options.plate);
                  piece.setProperty(GANG_PROPERTY, options.gang > 1 ? String.valueOf(options.gang) : null);
                  piece.setProperty(STYLE_PROPERTY, options.style);
                }
              }
              if (type != oldType || !newSystem.equals(oldSystem)) {
                // The tags of its trade and of its system, which are its layers
                List<String> tags = HomeItemTags.getTags(piece);
                tags.remove(oldSystem);
                tags.remove(AssistantDevices.getSystem(oldType));
                tags.remove(oldType.category);
                if (tags.remove(AssistantDevices.OLD_LOW_VOLTAGE) || AssistantDevices.OLD_LOW_VOLTAGE.equals(oldSystem)) {
                  tags.remove(AssistantSymbols.ELECTRICAL);
                }
                tags.remove(newSystem);
                tags.remove(type.category);
                tags.add(0, newSystem);
                tags.add(0, type.category);
                piece.setProperty(HomeItemTags.TAGS_PROPERTY, HomeItemTags.formatTags(tags));
              }
              // At the same height, or at the new one
              if (type.mount == AssistantSymbols.WALL) {
                double elevation = (Double.isNaN(height) ? center : height) - piece.getHeight() / 2;
                piece.setElevation((float)(height < 0 || Double.isNaN(height) && center < 0 ? elevation : Math.max(0, elevation)));
                piece.setProperty(AssistantCommandExecutor.BELOW_FLOOR_PROPERTY, piece.getElevation() < 0 ? "true" : null);
              } else if (type.mount == AssistantSymbols.CEILING) {
                if (!Double.isNaN(height)) {
                  // A height that is asked: level, at that height
                  unmount(piece, type, options);
                }
                piece.setElevation((float)Math.max(0, (Double.isNaN(height) ? top : height) - piece.getHeight()));
              } else if (!Double.isNaN(height)) {
                piece.setElevation((float)height);
              }
              if (move) {
                double [] wallPlace = getPlaceOnWall(newWall, newOffset, newLeft, piece.getDepth());
                piece.setX((float)wallPlace [0]);
                piece.setY((float)wallPlace [1]);
                piece.setAngle((float)wallPlace [2]);
                if (piece.getLevel() != newWall.getLevel()) {
                  piece.setLevel(newWall.getLevel());
                }
                piece.setProperty(HOST_PROPERTY, formatHost(newWall, newLeft, newOffset));
                if (type.mount == AssistantSymbols.WALL) {
                  // Under the top of the wall it moved to, or told if its height was asked
                  wallTopReason [0] = fitUnderWallTop(piece, newWall, newOffset, !Double.isNaN(height));
                }
              } else if (movedPoint != null) {
                piece.setX((float)movedPoint [0]);
                piece.setY((float)movedPoint [1]);
                if (piece.getLevel() != movedLevel) {
                  piece.setLevel(movedLevel);
                }
                if (type.mount == AssistantSymbols.WALL) {
                  piece.setProperty(HOST_PROPERTY, null);
                }
              }
              if (type.mount == AssistantSymbols.CEILING && Double.isNaN(height) && piece.getProperty(HOST_PROPERTY) == null
                  && (movedPoint != null || model != null)) {
                // On the ceiling of its new place: the tilt follows the slope, and goes under a level ceiling
                mountReason [0] = mountOnCeiling(piece, type, options);
              }
              if (command.has("circuit")) {
                piece.setProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, command.getString("circuit") != null
                    && command.getString("circuit").trim().length() > 0 ? command.getString("circuit").trim() : null);
              }
              if (command.getString("label") != null && command.getString("label").trim().length() > 0) {
                piece.setName(command.getString("label").trim());
              }
              setFacts(command, piece);
              piece.setDescription(describeKind(type, piece));
            } catch (IOException ex) {
              failure [0] = ex;
            }
          }
        });
      if (failure [0] != null) {
        throw failure [0];
      }
      tally [4]++;
      if (wallTopReason [0].length() == 0 && !Double.isNaN(height) && type.mount == AssistantSymbols.WALL
          && getHostWall(piece.getProperty(HOST_PROPERTY)) != null) {
        // A height asked above the top of the wall it stays on
        String above = getAboveProblem(piece, type, getHostWall(piece.getProperty(HOST_PROPERTY)), getDeviceRoofs());
        if (above != null) {
          wallTopReason [0] = ". Warning " + above.substring(0, above.indexOf(" - {"));
        }
      }
      if (mountReason [0] != null) {
        heightReason [0] = ", " + describeHeight(type, piece) + mountReason [0];
      }
      done.add(describe(piece) + " (" + describeKind(type, piece) + place
          + (Double.isNaN(height) ? heightReason [0] : ", " + describeHeight(type, piece) + heightReason [0])
          + (wallTopReason [0].startsWith(",") ? ", " + describeHeight(type, piece) + wallTopReason [0] : wallTopReason [0])
          + (newSystem.equals(oldSystem) ? "" : ", moved from the system " + oldSystem + " to " + newSystem
              + ": its layer, its tags and the schedules follow") + ")"
          + describeUnknownCircuit(piece));
      if (!newSystem.equals(oldSystem)) {
        HomeItemTags.showTagsColumn(this.home);
      }
      if (Math.abs(piece.getX() - oldPlace [0]) + Math.abs(piece.getY() - oldPlace [1]) + Math.abs(piece.getElevation() - oldPlace [2]) > 0.5
          || piece.getLevel() != oldLevel) {
        // The runs that end at it
        String runs = rerouteRuns(piece, command.getBoolean("reroute", true), tally, notes);
        if (runs != null) {
          rerouted.add(runs);
        }
      }
    }
    if (command.has("controls")) {
      done.add(setControls(pieces, command.getStringList("controls"), true, notes));
    }
    notes.add("Modified the " + (done.size() == 1 ? "device " : "devices ") + join(done, ", ")
        + (rerouted.isEmpty() ? "" : ". " + join(rerouted, ". ")));
  }

  private static String describeMount(AssistantSymbols.Type type) {
    return type.mount == AssistantSymbols.WALL ? "on a wall" : type.mount == AssistantSymbols.CEILING ? "under the ceiling" : "on the floor";
  }

  /**
   * Makes a piece of the home a device, with the model and the place it has.
   */
  private void adoptDevice(final AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<HomePieceOfFurniture> pieces = getPieces(command);
    if (pieces.isEmpty()) {
      throw new IOException("give the piece with \"id\"");
    }
    final AssistantSymbols.Type type = getType(command, null);
    getStatus(command);
    List<String> done = new ArrayList<String>();
    for (final HomePieceOfFurniture piece : pieces) {
      if (piece.isDoorOrWindow() || piece instanceof HomeFurnitureGroup) {
        throw new IOException(describe(piece) + " is a door, a window or a group: a device is one piece of furniture");
      }
      final AssistantDevices.Options options = getOptions(command, type, piece);
      // The wall it stands against
      Wall hostWall = null;
      double [] hostPlace = null;
      if (type.mount == AssistantSymbols.WALL) {
        if (command.getString("wall") != null) {
          hostWall = getWall(command.getString("wall"));
          hostPlace = getPlaceAgainst(hostWall, piece, 25);
          if (hostPlace == null) {
            throw new IOException(describe(piece) + " doesn't stand against the wall " + command.getString("wall").trim());
          }
        } else {
          double best = 4;
          for (Wall wall : this.home.getWalls()) {
            for (double tolerance = 0.5; tolerance <= best; tolerance += 0.5) {
              double [] place = getPlaceAgainst(wall, piece, tolerance);
              if (place != null) {
                best = tolerance - 0.5;
                hostWall = wall;
                hostPlace = place;
                break;
              }
            }
          }
        }
      }
      final Wall wall = hostWall;
      final double [] wallPlace = hostPlace;
      final IOException [] failure = {null};
      change(piece, new Runnable() {
          public void run() {
            try {
              piece.setProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY, type.name);
              List<String> tags = HomeItemTags.getTags(piece);
              if (!tags.contains(AssistantDevices.getSystem(type))) {
                tags.add(0, AssistantDevices.getSystem(type));
              }
              if (!tags.contains(type.category)) {
                tags.add(0, type.category);
              }
              piece.setProperty(HomeItemTags.TAGS_PROPERTY, HomeItemTags.formatTags(tags));
              if (AssistantDevices.hasPlate(type)) {
                piece.setProperty(PLATE_PROPERTY, command.getString("plate") != null ? options.plate : null);
                piece.setProperty(GANG_PROPERTY, options.gang > 1 ? String.valueOf(options.gang) : null);
                piece.setProperty(STYLE_PROPERTY, options.style);
              }
              if (command.getString("circuit") != null && command.getString("circuit").trim().length() > 0) {
                piece.setProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, command.getString("circuit").trim());
              }
              piece.setProperty(HOST_PROPERTY, wall != null ? formatHost(wall, wallPlace [1] > 0, wallPlace [0]) : null);
              setFacts(command, piece);
            } catch (IOException ex) {
              failure [0] = ex;
            }
          }
        });
      if (failure [0] != null) {
        throw failure [0];
      }
      tally [4]++;
      done.add(describe(piece) + " is a " + type.category + " device now (" + type.name + ", " + AssistantDevices.getSystem(type) + ")"
          + (wall != null
              ? ", on the " + (wallPlace [1] > 0 ? "left" : "right") + " side of the wall " + getId(wall) + " "
                  + format(wallPlace [0]) + " cm from its start, which it follows"
              : type.mount == AssistantSymbols.WALL ? ", against no wall: it follows none" : "")
          + (piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) != null
              ? ", circuit \"" + piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) + "\"" : "")
          + describeUnknownCircuit(piece));
    }
    if (command.has("controls")) {
      done.add(setControls(pieces, command.getStringList("controls"), true, notes));
    }
    HomeItemTags.showTagsColumn(this.home);
    notes.add(join(done, ". ") + ". It keeps its model and its place");
  }

  // ---- Switches and lights ----

  HomePieceOfFurniture findPiece(String token) {
    HomeObject item = HomeItemIds.find(this.home, token.trim());
    return item instanceof HomePieceOfFurniture ? (HomePieceOfFurniture)item : null;
  }

  HomePieceOfFurniture findPieceById(String id) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    for (HomePieceOfFurniture piece : pieces) {
      if (piece.getId().equals(id)) {
        return piece;
      }
    }
    return null;
  }

  /**
   * Returns the pieces a switch turns on.
   */
  List<HomePieceOfFurniture> getControlled(HomePieceOfFurniture device) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    String controls = device.getProperty(CONTROLS_PROPERTY);
    if (controls != null) {
      for (String id : controls.split(" ")) {
        HomePieceOfFurniture piece = findPieceById(id);
        if (piece != null) {
          pieces.add(piece);
        }
      }
    }
    return pieces;
  }

  /**
   * Sets the pieces that switches turn on and returns a description of them.
   */
  private String setControls(List<HomePieceOfFurniture> switches, List<String> tokens, boolean replace,
                             List<String> notes) throws IOException {
    final List<HomePieceOfFurniture> lights = new ArrayList<HomePieceOfFurniture>();
    for (String token : tokens) {
      HomePieceOfFurniture light = findPiece(token);
      if (light == null) {
        throw new IOException("no piece has the id \"" + token + "\"");
      } else if (switches.contains(light)) {
        throw new IOException(describe(light) + " can't control itself");
      }
      lights.add(light);
    }
    for (final HomePieceOfFurniture device : switches) {
      final List<HomePieceOfFurniture> controlled = replace ? new ArrayList<HomePieceOfFurniture>() : getControlled(device);
      for (HomePieceOfFurniture light : lights) {
        if (!controlled.contains(light)) {
          controlled.add(light);
        }
      }
      change(device, new Runnable() {
          public void run() {
            StringBuilder ids = new StringBuilder();
            for (HomePieceOfFurniture light : controlled) {
              ids.append(ids.length() > 0 ? " " : "").append(light.getId());
            }
            device.setProperty(CONTROLS_PROPERTY, ids.length() > 0 ? ids.toString() : null);
          }
        });
    }
    List<String> switchIds = new ArrayList<String>();
    for (HomePieceOfFurniture device : switches) {
      switchIds.add(getId(device));
    }
    if (lights.isEmpty() && replace) {
      return join(switchIds, ", ") + (switchIds.size() == 1 ? " controls" : " control") + " nothing any more";
    }
    List<String> lightIds = new ArrayList<String>();
    int plain = 0;
    for (HomePieceOfFurniture light : lights) {
      lightIds.add(getId(light));
      if (!(light instanceof HomeLight)) {
        plain++;
      }
    }
    return join(switchIds, ", ") + (switchIds.size() == 1 ? " controls " : " control ") + join(lightIds, ", ")
        + (switches.size() == 2 ? " as a three-way pair" : switches.size() > 2 ? " from " + switches.size() + " places" : "")
        + (plain > 0 ? " (" + plain + (plain == 1 ? " of them isn't" : " of them aren't") + " a light with a power: the link is kept, "
            + "and set_device_state changes nothing that shows on it)" : "");
  }

  private void connect(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<String> switchTokens = new ArrayList<String>();
    for (String key : new String [] {"switches", "switch", "from", "id", "ids"}) {
      if (command.has(key)) {
        switchTokens.addAll(command.getStringList(key));
        break;
      }
    }
    String lightKey = command.has("lights") ? "lights" : command.has("light") ? "light" : command.has("to") ? "to"
        : command.has("controls") ? "controls" : null;
    if (switchTokens.isEmpty() || lightKey == null) {
      throw new IOException("give the \"switches\" and the \"lights\" they turn on, as {\"switches\":[\"F12\"],\"lights\":[\"F5\",\"F6\"]}");
    }
    List<HomePieceOfFurniture> switches = new ArrayList<HomePieceOfFurniture>();
    for (String token : switchTokens) {
      HomePieceOfFurniture device = findPiece(token);
      if (device == null) {
        throw new IOException("no piece has the id \"" + token + "\"");
      }
      AssistantSymbols.Type type = getType(device);
      if (type == null || !AssistantDevices.isSwitch(type)) {
        throw new IOException(describe(device) + " isn't a switch: adopt_device with \"type\":\"switch\" makes a piece one");
      }
      switches.add(device);
    }
    String text = setControls(switches, command.getStringList(lightKey), command.getBoolean("replace", true), notes);
    tally [4] += switches.size();
    notes.add("Connected: " + text);
  }

  private void setDeviceState(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<HomePieceOfFurniture> pieces = getPieces(command);
    if (pieces.isEmpty()) {
      throw new IOException("give the switch or the light with \"id\"");
    }
    Object value = command.getParameters().get("on") != null ? command.getParameters().get("on") : command.getParameters().get("state");
    String text = value != null ? value.toString().trim().toLowerCase(Locale.ENGLISH) : "toggle";
    if (!text.matches("true|false|on|off|toggle")) {
      throw new IOException("\"on\" is true, false or \"toggle\"");
    }
    List<String> done = new ArrayList<String>();
    for (HomePieceOfFurniture piece : pieces) {
      AssistantSymbols.Type type = getType(piece);
      boolean isSwitch = type != null && AssistantDevices.isSwitch(type);
      if (!isSwitch && !(piece instanceof HomeLight)) {
        throw new IOException(describe(piece) + " is neither a switch nor a light");
      }
      List<HomePieceOfFurniture> lights = isSwitch ? getControlled(piece) : Collections.singletonList(piece);
      // A switch of a three-way pair toggles lights that an other switch may have turned on
      boolean wasOn = isSwitch ? "on".equals(piece.getProperty(STATE_PROPERTY)) : ((HomeLight)piece).getPower() > 0;
      boolean lit = false;
      for (HomePieceOfFurniture light : lights) {
        lit |= light instanceof HomeLight && ((HomeLight)light).getPower() > 0;
      }
      final boolean on = text.equals("toggle") ? !(lights.isEmpty() ? wasOn : lit) : text.equals("true") || text.equals("on");
      if (isSwitch) {
        setSwitchState(piece, type, text.equals("toggle") || lights.isEmpty() ? !wasOn || on != lit && !lights.isEmpty() ? on : on : on);
      }
      int changed = 0;
      List<String> plain = new ArrayList<String>();
      for (final HomePieceOfFurniture light : lights) {
        if (!(light instanceof HomeLight)) {
          plain.add(describe(light));
        } else {
          change(light, new Runnable() {
              public void run() {
                HomeLight homeLight = (HomeLight)light;
                if (on) {
                  if (homeLight.getPower() <= 0) {
                    float power = 0.5f;
                    try {
                      power = light.getProperty(POWER_PROPERTY) != null ? Float.parseFloat(light.getProperty(POWER_PROPERTY)) : 0.5f;
                    } catch (NumberFormatException ex) {
                      // Half power
                    }
                    homeLight.setPower(power > 0 ? power : 0.5f);
                  }
                  light.setProperty(STATE_PROPERTY, "on");
                } else {
                  if (homeLight.getPower() > 0) {
                    light.setProperty(POWER_PROPERTY, String.valueOf(homeLight.getPower()));
                    homeLight.setPower(0);
                  }
                  light.setProperty(STATE_PROPERTY, "off");
                }
              }
            });
          changed++;
        }
      }
      tally [4]++;
      done.add(describe(piece) + " is " + (on ? "on" : "off")
          + (isSwitch ? lights.isEmpty() ? " (it controls no light: connect links it to some)"
              : ": " + changed + (changed == 1 ? " light is " : " lights are ") + (on ? "lit" : "dark") : "")
          + (plain.isEmpty() ? "" : "; nothing shows on " + join(plain, ", ") + ", which " + (plain.size() == 1 ? "is" : "are")
              + " no light with a power but " + (plain.size() == 1 ? "a piece" : "pieces") + " of furniture: the state of the switch "
              + "is kept, and a light of the catalog or add_device with \"type\":\"ceiling_light\" at that place gives one that is lit"));
    }
    notes.add(join(done, "; "));
  }

  /**
   * Moves the lever of a switch.
   */
  private void setSwitchState(final HomePieceOfFurniture piece, final AssistantSymbols.Type type, final boolean on) throws IOException {
    final boolean generated = "symbol".equals(piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY));
    final Object [] model;
    if (generated) {
      AssistantDevices.Options options = getOptions(null, type, piece);
      model = getModel(type, new AssistantDevices.Options(options.plate, options.style, options.gang, on));
    } else {
      // An adopted piece keeps its model
      model = null;
    }
    change(piece, new Runnable() {
        public void run() {
          piece.setProperty(STATE_PROPERTY, on ? "on" : "off");
          if (model != null) {
            double center = piece.getElevation() + piece.getHeight() / 2;
            AssistantGeneratedModel generatedModel = (AssistantGeneratedModel)model [0];
            piece.setModel(generatedModel.getModel());
            piece.setIcon(generatedModel.getIcon());
            piece.setHeight(generatedModel.getHeight());
            piece.setElevation((float)Math.max(0, center - piece.getHeight() / 2));
          }
        }
      });
  }

  // ---- Circuits ----

  /**
   * Returns the circuits of the home, each one a map with its <code>name</code>.
   */
  @SuppressWarnings("unchecked")
  List<Map<String, Object>> getCircuits() {
    List<Map<String, Object>> circuits = new ArrayList<Map<String, Object>>();
    String text = this.home.getProperty(CIRCUITS_PROPERTY);
    if (text != null) {
      try {
        Object parsed = JSONParser.parse(text);
        if (parsed instanceof List) {
          for (Object circuit : (List<?>)parsed) {
            if (circuit instanceof Map && ((Map<?, ?>)circuit).get("name") != null) {
              circuits.add(new LinkedHashMap<String, Object>((Map<String, Object>)circuit));
            }
          }
        }
      } catch (RuntimeException ex) {
        // No circuit
      }
    }
    return circuits;
  }

  private static Map<String, Object> findCircuit(List<Map<String, Object>> circuits, String name) {
    for (Map<String, Object> circuit : circuits) {
      if (String.valueOf(circuit.get("name")).equalsIgnoreCase(name.trim())) {
        return circuit;
      }
    }
    return null;
  }

  private static double getNumber(Map<String, Object> map, String key, double defaultValue) {
    return map.get(key) instanceof Number ? ((Number)map.get(key)).doubleValue() : defaultValue;
  }

  private void changeCircuit(String action, AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    String name = command.getString("name") != null ? command.getString("name").trim() : "";
    if (name.length() == 0) {
      throw new IOException("give the \"name\" of the circuit, as \"B-12\"");
    }
    List<Map<String, Object>> circuits = getCircuits();
    Map<String, Object> circuit = findCircuit(circuits, name);
    if ("delete_circuit".equals(action)) {
      if (circuit == null) {
        throw new IOException("no circuit is named \"" + name + "\"; " + describeCircuits());
      }
      circuits.remove(circuit);
      int count = 0;
      for (final HomePieceOfFurniture device : getDevices()) {
        if (name.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY))) {
          final AssistantSymbols.Type type = getType(device);
          change(device, new Runnable() {
              public void run() {
                device.setProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, null);
                device.setDescription(describeKind(type, device));
              }
            });
          count++;
        }
      }
      changeHomeProperty(CIRCUITS_PROPERTY, circuits.isEmpty() ? null : AssistantShapeCommands.toJson(circuits));
      tally [5]++;
      notes.add("Deleted the circuit \"" + name + "\"" + (count > 0 ? ": its " + count + (count == 1 ? " device has" : " devices have")
          + " no circuit any more" : ""));
      return;
    }
    if ("add_circuit".equals(action) && circuit != null) {
      throw new IOException("a circuit is named \"" + circuit.get("name") + "\" already: modify_circuit changes it");
    } else if ("modify_circuit".equals(action) && circuit == null) {
      throw new IOException("no circuit is named \"" + name + "\"; " + describeCircuits());
    }
    if (circuit == null) {
      circuit = new LinkedHashMap<String, Object>();
      circuit.put("name", name);
      circuits.add(circuit);
    }
    final String oldName = String.valueOf(circuit.get("name"));
    if (command.getString("rename") != null && command.getString("rename").trim().length() > 0) {
      String newName = command.getString("rename").trim();
      Map<String, Object> other = findCircuit(circuits, newName);
      if (other != null && other != circuit) {
        throw new IOException("a circuit is named \"" + newName + "\" already");
      }
      circuit.put("name", newName);
    }
    if (command.has("panel")) {
      String token = command.getString("panel");
      if (token == null || token.trim().length() == 0) {
        circuit.remove("panel");
      } else {
        HomePieceOfFurniture panel = findPanel(token);
        if (panel == null) {
          throw new IOException("no panel has the id or the name \"" + token + "\": add_panel adds one");
        }
        circuit.put("panel", panel.getId());
      }
    }
    if (command.has("breaker")) {
      Object breaker = command.getParameters().get("breaker");
      List<Object> breakers = new ArrayList<Object>();
      if (breaker instanceof String && ((String)breaker).trim().matches("\\d+(\\s*[/,&+-]\\s*\\d+)?")) {
        // "1/3": the two spaces of a breaker with two poles, as a directory writes them
        List<Object> numbers = new ArrayList<Object>();
        for (String number : ((String)breaker).trim().split("\\s*[/,&+-]\\s*")) {
          numbers.add(Integer.valueOf(number));
        }
        breaker = numbers;
      }
      for (Object value : breaker instanceof List ? (List<?>)breaker : Collections.singletonList(breaker)) {
        if (!(value instanceof Number) || ((Number)value).doubleValue() < 1 || ((Number)value).doubleValue() > 200
            || ((Number)value).doubleValue() != Math.rint(((Number)value).doubleValue())) {
          throw new IOException("\"breaker\" is the number of the space of the breaker in its panel, or two numbers for a "
              + "breaker with two poles, as [14,16] or \"14/16\"");
        }
        breakers.add(Integer.valueOf(((Number)value).intValue()));
      }
      circuit.put("breaker", breakers);
      if (breakers.size() == 2 && !command.has("poles")) {
        circuit.put("poles", Integer.valueOf(2));
      }
    }
    if (command.has("amps")) {
      double amps = command.getDouble("amps", 0);
      if (!(amps >= 1 && amps <= 400)) {
        throw new IOException("\"amps\" is the size of the breaker in amperes, from 1 to 400");
      }
      circuit.put("amps", Double.valueOf(amps));
    } else if (circuit.get("amps") == null) {
      circuit.put("amps", Double.valueOf(15));
    }
    if (command.has("poles")) {
      double poles = command.getDouble("poles", 1);
      if (poles != 1 && poles != 2) {
        throw new IOException("\"poles\" is 1 (120 V) or 2 (240 V)");
      }
      circuit.put("poles", Integer.valueOf((int)poles));
    }
    if (command.has("voltage")) {
      double voltage = command.getDouble("voltage", 120);
      if (!(voltage >= 12 && voltage <= 600)) {
        throw new IOException("\"voltage\" is in volts, from 12 to 600");
      }
      circuit.put("voltage", Double.valueOf(voltage));
    }
    for (String key : new String [] {"afci", "gfci"}) {
      if (command.has(key)) {
        if (command.getBoolean(key, true)) {
          circuit.put(key, Boolean.TRUE);
        } else {
          circuit.remove(key);
        }
      }
    }
    if (command.has("description")) {
      if (command.getString("description") != null && command.getString("description").trim().length() > 0) {
        circuit.put("description", command.getString("description").trim());
      } else {
        circuit.remove("description");
      }
    }
    // What route_circuit routes it with, kept with it
    for (String key : new String [] {"keepout", "strategy"}) {
      if (command.has(key)) {
        Object value = command.getParameters().get(key);
        if (value == null || Boolean.FALSE.equals(value) || value instanceof List && ((List<?>)value).isEmpty()) {
          circuit.remove(key);
        } else {
          if (key.equals("keepout")) {
            getKeepout(command, null, new ArrayList<Room>());
          } else {
            getStrategy(command);
          }
          circuit.put(key, value);
        }
      }
    }
    final String newName = String.valueOf(circuit.get("name"));
    // The devices put on it, and the ones that follow its new name
    List<HomePieceOfFurniture> moved = new ArrayList<HomePieceOfFurniture>();
    if (command.has("devices")) {
      for (String token : command.getStringList("devices")) {
        HomePieceOfFurniture device = findPiece(token);
        if (device == null || getType(device) == null) {
          throw new IOException("no device has the id \"" + token + "\"");
        }
        moved.add(device);
      }
    }
    int assigned = moved.size();
    if (!newName.equals(oldName)) {
      for (HomePieceOfFurniture device : getDevices()) {
        if (oldName.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY)) && !moved.contains(device)) {
          moved.add(device);
        }
      }
    }
    for (final HomePieceOfFurniture device : moved) {
      final AssistantSymbols.Type type = getType(device);
      change(device, new Runnable() {
          public void run() {
            device.setProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, newName);
            device.setDescription(describeKind(type, device));
          }
        });
    }
    changeHomeProperty(CIRCUITS_PROPERTY, AssistantShapeCommands.toJson(circuits));
    tally [4]++;
    notes.add(("add_circuit".equals(action) ? "Added" : "Modified") + " the circuit " + describeCircuit(circuit)
        + (assigned > 0 ? "; " + assigned + (assigned == 1 ? " device was" : " devices were") + " put on it" : ""));
  }

  private HomePieceOfFurniture findPanel(String token) {
    HomePieceOfFurniture found = findPiece(token);
    if (found != null && getType(found) != null && "panel".equals(getType(found).name)) {
      return found;
    }
    for (HomePieceOfFurniture device : getDevices()) {
      if ("panel".equals(getType(device).name)
          && (token.trim().equalsIgnoreCase(device.getName()) || token.trim().equals(device.getId()))) {
        return device;
      }
    }
    return null;
  }

  private static double getVoltage(Map<String, Object> circuit) {
    return getNumber(circuit, "voltage", getNumber(circuit, "poles", 1) == 2 ? 240 : 120);
  }

  private static String describeProtection(Map<String, Object> circuit) {
    boolean afci = Boolean.TRUE.equals(circuit.get("afci"));
    boolean gfci = Boolean.TRUE.equals(circuit.get("gfci"));
    return afci && gfci ? "AFCI/GFCI" : afci ? "AFCI" : gfci ? "GFCI" : "-";
  }

  private static String describeBreaker(Map<String, Object> circuit) {
    if (circuit.get("breaker") instanceof List && !((List<?>)circuit.get("breaker")).isEmpty()) {
      StringBuilder text = new StringBuilder();
      for (Object breaker : (List<?>)circuit.get("breaker")) {
        text.append(text.length() > 0 ? "/" : "").append(format(((Number)breaker).doubleValue()));
      }
      return text.toString();
    }
    return "-";
  }

  private String describeCircuit(Map<String, Object> circuit) {
    HomePieceOfFurniture panel = circuit.get("panel") != null ? findPieceById(String.valueOf(circuit.get("panel"))) : null;
    return "\"" + circuit.get("name") + "\": " + format(getNumber(circuit, "amps", 15)) + " A, "
        + (getNumber(circuit, "poles", 1) == 2 ? "2 poles, " : "") + format(getVoltage(circuit)) + " V"
        + (!"-".equals(describeProtection(circuit)) ? ", " + describeProtection(circuit) : "")
        + (panel != null ? ", breaker " + describeBreaker(circuit) + " of the panel " + describe(panel)
            : !"-".equals(describeBreaker(circuit)) ? ", breaker " + describeBreaker(circuit) + " (no panel)" : ", no panel")
        + (circuit.get("description") != null ? ", " + circuit.get("description") : "")
        + (circuit.get("keepout") != null ? ", routed out of " + AssistantShapeCommands.toJson(circuit.get("keepout")) : "")
        + (circuit.get("strategy") != null ? ", strategy " + circuit.get("strategy") : "");
  }

  private String describeCircuits() {
    List<Map<String, Object>> circuits = getCircuits();
    if (circuits.isEmpty()) {
      return "The home has no circuit: add_circuit adds one";
    }
    StringBuilder text = new StringBuilder("Circuits of the home:");
    for (Map<String, Object> circuit : circuits) {
      double [] load = getLoad(String.valueOf(circuit.get("name")));
      text.append("\n- ").append(describeCircuit(circuit)).append("; ").append((int)load [1])
          .append(load [1] == 1 ? " device, " : " devices, ").append(format(load [0])).append(" VA");
    }
    return text.toString();
  }

  /**
   * Returns the load in volt-amperes a device counts for on its circuit.
   */
  static double getLoad(HomePieceOfFurniture device) {
    String load = device.getProperty(LOAD_PROPERTY);
    if (load != null) {
      try {
        return Double.parseDouble(load);
      } catch (NumberFormatException ex) {
        // The usual load of its type
      }
    }
    AssistantSymbols.Type type = getType(device);
    int gang = 1;
    try {
      gang = device.getProperty(GANG_PROPERTY) != null ? Integer.parseInt(device.getProperty(GANG_PROPERTY)) : 1;
    } catch (NumberFormatException ex) {
      // One gang
    }
    return type != null ? AssistantDevices.getDefaultLoad(type, gang) : 0;
  }

  /**
   * Returns <code>true</code> if a device is a receptacle for whatever is plugged in it, whose load isn't known.
   */
  private static boolean isGeneralOutlet(HomePieceOfFurniture device) {
    AssistantSymbols.Type type = getType(device);
    return type != null && AssistantDevices.isOutlet(type) && !"outlet_240".equals(type.name)
        && device.getProperty(LOAD_PROPERTY) == null;
  }

  /**
   * Returns the loads of a circuit: {the ones given with <code>load</code>, the ones of its lights, the ones
   * of its other devices from their type, the nominal load of its receptacles, the count of these receptacles,
   * the count of the lights}.
   */
  private double [] getLoadParts(String circuit) {
    double [] parts = new double [6];
    for (HomePieceOfFurniture device : getDevices()) {
      if (circuit.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY))) {
        AssistantSymbols.Type type = getType(device);
        if (isGeneralOutlet(device)) {
          parts [3] += getLoad(device);
          parts [4]++;
        } else if (device.getProperty(LOAD_PROPERTY) != null) {
          parts [0] += getLoad(device);
        } else if (AssistantDevices.isLight(type)) {
          parts [1] += getLoad(device);
          parts [5]++;
        } else {
          parts [2] += getLoad(device);
        }
      }
    }
    return parts;
  }

  /**
   * Returns what the load of a circuit is made of.
   */
  private static String describeLoadParts(double [] parts) {
    List<String> texts = new ArrayList<String>();
    if (parts [0] > 0) {
      texts.add(format(parts [0]) + " VA given with \"load\"");
    }
    if (parts [5] > 0) {
      texts.add(format(parts [1]) + " VA for " + (int)parts [5] + (parts [5] == 1 ? " light" : " lights") + " at the power of its type");
    }
    if (parts [2] > 0) {
      texts.add(format(parts [2]) + " VA for the other devices at the power of their type");
    }
    if (parts [4] > 0) {
      texts.add(format(parts [3]) + " VA nominal for " + (int)parts [4] + (parts [4] == 1 ? " receptacle" : " receptacles")
          + " at 180 VA each");
    }
    return texts.isEmpty() ? "no load" : join(texts, ", ");
  }

  /**
   * Returns {load in VA, count of devices} of a circuit.
   */
  private double [] getLoad(String circuit) {
    double load = 0;
    int count = 0;
    for (HomePieceOfFurniture device : getDevices()) {
      if (circuit.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY))) {
        load += getLoad(device);
        count++;
      }
    }
    return new double [] {load, count};
  }

  /**
   * Returns the room where a piece is, or <code>null</code>.
   */
  Room getRoom(HomePieceOfFurniture piece) {
    Room found = null;
    for (Room room : this.home.getRooms()) {
      if (room.getLevel() == piece.getLevel() && room.getPointCount() >= 3 && room.containsPoint(piece.getX(), piece.getY(), 0)
          && (found == null || room.getArea() < found.getArea())) {
        found = room;
      }
    }
    return found;
  }

  String getRoomName(Room room) {
    return room == null ? "-" : room.getName() != null && room.getName().length() > 0 ? room.getName() : getId(room);
  }

  /**
   * Returns the panel schedule: for each panel, its breakers with their circuit and their load.
   */
  AssistantScheduleCommands.Table createPanelSchedule(List<Level> levels) {
    AssistantScheduleCommands.Table table = new AssistantScheduleCommands.Table("Panel schedule",
        "Panel", "Breaker", "Circuit", "Amps", "Poles", "Protection", "Rooms", "Devices", "Load (VA)", "% of capacity", "Description");
    List<Map<String, Object>> circuits = getCircuits();
    List<HomePieceOfFurniture> devices = getDevices();
    List<HomePieceOfFurniture> panels = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : devices) {
      if ("panel".equals(getType(device).name) && (levels == null || levels.contains(device.getLevel()))) {
        panels.add(device);
      }
    }
    panels.add(null);
    double total = 0;
    for (HomePieceOfFurniture panel : panels) {
      // The circuits of the panel by the number of their breaker
      TreeMap<String, Map<String, Object>> sorted = new TreeMap<String, Map<String, Object>>();
      for (Map<String, Object> circuit : circuits) {
        HomePieceOfFurniture circuitPanel = circuit.get("panel") != null ? findPieceById(String.valueOf(circuit.get("panel"))) : null;
        if (circuitPanel == panel || panel == null && !panels.contains(circuitPanel)) {
          double breaker = circuit.get("breaker") instanceof List && !((List<?>)circuit.get("breaker")).isEmpty()
              ? ((Number)((List<?>)circuit.get("breaker")).get(0)).doubleValue() : 9999;
          sorted.put(String.format(Locale.US, "%05d %s", (int)breaker, circuit.get("name")), circuit);
        }
      }
      double panelLoad = 0;
      for (Map<String, Object> circuit : sorted.values()) {
        String name = String.valueOf(circuit.get("name"));
        double load = 0;
        int count = 0;
        List<String> rooms = new ArrayList<String>();
        for (HomePieceOfFurniture device : devices) {
          if (name.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY))) {
            load += getLoad(device);
            count++;
            String room = getRoomName(getRoom(device));
            if (!rooms.contains(room) && !"-".equals(room)) {
              rooms.add(room);
            }
          }
        }
        double capacity = getNumber(circuit, "amps", 15) * getVoltage(circuit);
        double percent = capacity > 0 ? load * 100 / capacity : 0;
        table.rows.add(new String [] {panel != null ? panel.getName() : "-", describeBreaker(circuit), name,
            format(getNumber(circuit, "amps", 15)), format(getNumber(circuit, "poles", 1)), describeProtection(circuit),
            rooms.isEmpty() ? "-" : join(rooms, "; "), String.valueOf(count), format(load), String.valueOf(Math.round(percent)),
            circuit.get("description") != null ? String.valueOf(circuit.get("description")) : ""});
        if (percent > 80) {
          double [] parts = getLoadParts(name);
          boolean known = capacity > 0 && (parts [0] + parts [1] + parts [2]) > capacity * 0.8;
          table.remarks.add("The circuit \"" + name + "\" is at " + Math.round(percent) + " % of its " + format(getNumber(circuit, "amps", 15))
              + " A breaker (" + format(load) + " of " + format(capacity) + " VA: " + describeLoadParts(parts) + ")"
              + (known ? ": over the 80 % a circuit is kept under"
                  : ": only with the nominal 180 VA of each receptacle, which is no load that is plugged in; \"load\" on a device gives its real one"));
        }
        panelLoad += load;
      }
      if (panel != null) {
        String amps = panel.getProperty(PANEL_AMPS_PROPERTY);
        String spaces = panel.getProperty(PANEL_SPACES_PROPERTY);
        table.remarks.add("Panel " + describe(panel) + (amps != null ? ", " + amps + " A" : "")
            + (spaces != null ? ", " + spaces + " spaces" : "") + ": " + sorted.size()
            + (sorted.size() == 1 ? " circuit, " : " circuits, ") + format(panelLoad) + " VA connected");
      }
      total += panelLoad;
    }
    // The devices whose circuit isn't one of the home
    Map<String, Integer> unknown = new LinkedHashMap<String, Integer>();
    int without = 0;
    for (HomePieceOfFurniture device : devices) {
      String circuit = device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY);
      if (!AssistantDevices.isOnCircuit(getType(device)) || "panel".equals(getType(device).name)) {
        continue;
      } else if (circuit == null) {
        without++;
      } else if (findCircuit(circuits, circuit) == null) {
        unknown.put(circuit, Integer.valueOf(unknown.get(circuit) != null ? unknown.get(circuit).intValue() + 1 : 1));
      }
    }
    if (!unknown.isEmpty()) {
      table.remarks.add("Circuits named by devices and not defined (add_circuit gives them a breaker): " + unknown);
    }
    if (without > 0) {
      table.remarks.add(without + (without == 1 ? " electrical device has" : " electrical devices have") + " no circuit");
    }
    table.remarks.add("Total: " + format(total) + " VA connected. Loads are the ones given with \"load\", else 180 VA for each "
        + "receptacle and the usual power of the other devices: an estimate, not a load calculation");
    return table;
  }

  /**
   * Returns the directory of the panels as it is written on their door: the odd spaces at the left,
   * the even ones at the right, with the spaces that are free.
   */
  AssistantScheduleCommands.Table createDirectory(List<Level> levels) {
    AssistantScheduleCommands.Table table = new AssistantScheduleCommands.Table("Panel directory",
        "Panel", "Space", "Circuit", "Amps", "Space", "Circuit", "Amps");
    List<Map<String, Object>> circuits = getCircuits();
    List<HomePieceOfFurniture> panels = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : getDevices()) {
      if ("panel".equals(getType(device).name) && (levels == null || levels.contains(device.getLevel()))) {
        panels.add(device);
      }
    }
    if (panels.isEmpty()) {
      panels.add(null);
    }
    for (HomePieceOfFurniture panel : panels) {
      Map<Integer, List<Map<String, Object>>> spaces = new TreeMap<Integer, List<Map<String, Object>>>();
      int count = 0;
      List<String> unnumbered = new ArrayList<String>();
      for (Map<String, Object> circuit : circuits) {
        HomePieceOfFurniture circuitPanel = circuit.get("panel") != null ? findPieceById(String.valueOf(circuit.get("panel"))) : null;
        if (circuitPanel != panel && !(panels.size() == 1 && circuitPanel == null)) {
          continue;
        }
        if (!(circuit.get("breaker") instanceof List) || ((List<?>)circuit.get("breaker")).isEmpty()) {
          unnumbered.add(String.valueOf(circuit.get("name")));
          continue;
        }
        for (Object space : (List<?>)circuit.get("breaker")) {
          Integer number = Integer.valueOf(((Number)space).intValue());
          if (spaces.get(number) == null) {
            spaces.put(number, new ArrayList<Map<String, Object>>());
          }
          spaces.get(number).add(circuit);
          count = Math.max(count, number.intValue());
        }
      }
      try {
        count = Math.max(count, panel != null && panel.getProperty(PANEL_SPACES_PROPERTY) != null
            ? (int)Double.parseDouble(panel.getProperty(PANEL_SPACES_PROPERTY)) : 0);
      } catch (NumberFormatException ex) {
        // The spaces that are used
      }
      count = Math.min(200, count + count % 2);
      int used = 0;
      for (int space = 1; space <= count; space += 2) {
        String [] row = new String [7];
        row [0] = panel != null ? panel.getName() : "-";
        for (int side = 0; side < 2; side++) {
          List<Map<String, Object>> spaceCircuits = spaces.get(Integer.valueOf(space + side));
          row [1 + side * 3] = String.valueOf(space + side);
          if (spaceCircuits == null) {
            row [2 + side * 3] = "-";
            row [3 + side * 3] = "-";
          } else {
            used++;
            StringBuilder label = new StringBuilder();
            for (Map<String, Object> circuit : spaceCircuits) {
              String description = circuit.get("description") != null ? String.valueOf(circuit.get("description")) : null;
              label.append(label.length() > 0 ? " & " : "").append(description != null ? description : String.valueOf(circuit.get("name")));
              if (description != null && !description.equalsIgnoreCase(String.valueOf(circuit.get("name")))) {
                label.append(" [").append(circuit.get("name")).append(']');
              }
              List<?> breakers = (List<?>)circuit.get("breaker");
              if (breakers.size() > 1) {
                // The two handles of a breaker with two poles, tied
                label.append(" (2-pole ").append(((Number)breakers.get(0)).intValue()).append('/')
                    .append(((Number)breakers.get(1)).intValue()).append(')');
              }
            }
            row [2 + side * 3] = label.toString();
            row [3 + side * 3] = format(getNumber(spaceCircuits.get(0), "amps", 15));
          }
        }
        table.rows.add(row);
      }
      table.remarks.add((panel != null ? "Panel " + describe(panel) : "Circuits without panel") + ": " + count + " spaces, " + used
          + " used, " + (count - used) + " free (-)"
          + (unnumbered.isEmpty() ? "" : "; without breaker number: " + join(unnumbered, ", ")));
    }
    table.remarks.add("Odd spaces at the left and even ones at the right, as on the door of a panel. Several circuits may name the "
        + "same space, as \"up bath & hall & foyer\"; import_directory enters a directory as it reads");
    return table;
  }

  private static final String [][] ROOM_WORDS = {{"bath", "bathroom"}, {"ba", "bathroom"}, {"br", "bedroom"}, {"bed", "bedroom"},
      {"bdrm", "bedroom"}, {"kit", "kitchen"}, {"lr", "living"}, {"liv", "living"}, {"dr", "dining"}, {"din", "dining"},
      {"gar", "garage"}, {"fam", "family"}, {"mbr", "master bedroom"}, {"mstr", "master"}, {"ldry", "laundry"}, {"lndry", "laundry"},
      {"util", "utility"}, {"bsmt", "basement"}, {"ofc", "office"}, {"clos", "closet"}};

  /** The words that name the same room in a directory and in a plan. */
  private static final String [][] ROOM_SYNONYMS = {{"foyer", "entry", "entryway", "entrance", "vestibule"},
      {"hall", "hallway", "corridor"}, {"den", "study", "office"}, {"closet", "wardrobe"}};

  /**
   * Returns <code>true</code> if the name of a room in lower case has a word of a label: a number as a
   * number of its own, an other word as a part of the name, the start of one of its words or a synonym.
   */
  private static boolean hasLabelWord(String name, String word) {
    if (word.matches("\\d+")) {
      return name.matches(".*(^|\\D)" + word + "($|\\D).*");
    } else if (name.contains(word)) {
      return true;
    }
    for (String token : name.split("[^a-z0-9]+")) {
      if (token.length() >= 3 && word.startsWith(token)) {
        return true;
      }
    }
    for (String [] group : ROOM_SYNONYMS) {
      if (Arrays.asList(group).contains(word)) {
        for (String other : group) {
          if (name.contains(other)) {
            return true;
          }
        }
      }
    }
    return false;
  }

  private static boolean hasLabelWords(String name, String words) {
    for (String word : words.split("\\s+")) {
      if (!hasLabelWord(name, word)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Returns the rooms a label of a panel directory names, as "up bath &amp; hall &amp; foyer".
   * @param remarks gets the words that name several rooms
   */
  private List<Room> getLabelRooms(String label, List<String> remarks) {
    List<Room> rooms = new ArrayList<Room>();
    String text = label.toLowerCase(Locale.ENGLISH);
    // The rooms a label may name, and the highest level of the rooms of the house
    List<Room> named = new ArrayList<Room>();
    double lowest = Double.MAX_VALUE;
    double highest = -Double.MAX_VALUE;
    for (Room room : this.home.getRooms()) {
      if (room.getName() == null || room.getName().trim().length() == 0 || room.getPointCount() < 3 || HomeCeilingGaps.isCeilingOnly(room)
          || room.getName().toLowerCase(Locale.ENGLISH).contains("ceiling") && !text.contains("ceiling")) {
        continue;
      }
      named.add(room);
      if (!room.getName().toLowerCase(Locale.ENGLISH).matches(".*(attic|crawl|roof).*") && !HomeDefects.isOutdoorRoom(this.home, room)) {
        double elevation = HomeDefects.getElevation(room.getLevel());
        lowest = Math.min(lowest, elevation);
        highest = Math.max(highest, elevation);
      }
    }
    // "up" and "down" at the start tell the level of what follows
    int floor = 0;
    for (String part : text.split("\\s*(&|,|/|;|\\+|\\band\\b)\\s*")) {
      String words = part.trim();
      if (words.matches("(up|upper|upstairs|2nd|second)\\b.*")) {
        floor = 1;
        words = words.replaceFirst("^(upstairs|upper|up|2nd floor|2nd|second floor|second)\\s*", "");
      } else if (words.matches("(down|dn|lower|downstairs|1st|first|main)\\b.*")) {
        floor = -1;
        words = words.replaceFirst("^(downstairs|down|dn|lower|1st floor|1st|first floor|first|main floor|main)\\s*", "");
      }
      words = words.replaceAll("\\b(outlets?|recepts?|receptacles?|lights?|lts|ltg|lighting|plugs?|room|rm|circuit|gfci|gfi)\\b", " ").trim();
      if (words.length() == 0) {
        continue;
      }
      for (String [] abbreviation : ROOM_WORDS) {
        words = words.replaceAll("\\b" + abbreviation [0] + "\\b\\.?", abbreviation [1]);
      }
      words = words.replaceAll("[^a-z0-9]+", " ").trim();
      if (words.length() == 0) {
        continue;
      }
      // The rooms of the floor that the label tells whose name tells it too, then the other ones of that floor,
      // then the ones of an other floor whose name tells it, then the ones of any floor: a "Hallway Front (under
      // upstairs hallway)" of the ground floor isn't upstairs when an "Upstairs Hallway" is
      List<Room> found = new ArrayList<Room>();
      boolean oneFloor = highest < lowest + 1;
      for (int pass = floor != 0 ? 0 : 3; pass < 5 && found.isEmpty(); pass++) {
        for (Room room : named) {
          String name = room.getName().toLowerCase(Locale.ENGLISH);
          double elevation = HomeDefects.getElevation(room.getLevel());
          boolean told = pass < 3
              && name.matches(floor > 0 ? ".*\\b(up|upper|upstairs|2nd|second)\\b.*" : ".*\\b(down|lower|downstairs|1st|first|main)\\b.*");
          boolean onFloor = !oneFloor && (floor > 0 ? elevation >= highest - 1 : elevation <= highest - 1);
          if (pass == 0 && !(told && (oneFloor || onFloor))
              || pass == 1 && !onFloor
              || pass == 2 && !told) {
            continue;
          }
          // "bedroom 2" may be a room named "Room 2"
          if (pass < 4 ? hasLabelWords(name, words)
              : words.matches("bedroom \\d+") && name.matches(".*\\broom\\b.*") && hasLabelWord(name, words.substring(8))) {
            found.add(room);
          }
        }
      }
      if (found.size() > 1 && remarks != null) {
        remarks.add("\"" + part.trim() + "\" names " + found.size() + " rooms");
      }
      for (Room room : found) {
        if (!rooms.contains(room)) {
          rooms.add(room);
        }
      }
    }
    return rooms;
  }

  /**
   * Enters the directory of a panel as it reads: a circuit for each line, with the rooms its label names.
   */
  private void importDirectory(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Object value = command.getParameters().get("entries") != null ? command.getParameters().get("entries")
        : command.getParameters().get("directory");
    if (!(value instanceof List) || ((List<?>)value).isEmpty()) {
      throw new IOException("give \"entries\":[{\"breaker\":25,\"label\":\"up bath & hall & foyer\",\"amps\":15}], a line of the "
          + "directory each; \"breaker\":\"1/3\" is a breaker with two poles");
    }
    HomePieceOfFurniture panel = null;
    if (command.getString("panel") != null) {
      panel = findPanel(command.getString("panel"));
      if (panel == null) {
        throw new IOException("no panel has the id or the name \"" + command.getString("panel") + "\": add_panel adds one");
      }
    } else {
      for (HomePieceOfFurniture device : getDevices()) {
        if ("panel".equals(getType(device).name)) {
          if (panel != null) {
            throw new IOException("the home has several panels: give \"panel\"");
          }
          panel = device;
        }
      }
    }
    boolean dryRun = command.getBoolean("dry_run", false);
    boolean assign = command.getBoolean("assign", false);
    List<Map<String, Object>> circuits = getCircuits();
    List<String> lines = new ArrayList<String>();
    List<Object []> assignments = new ArrayList<Object []>();
    int added = 0;
    int changed = 0;
    for (Object item : (List<?>)value) {
      if (!(item instanceof Map)) {
        throw new IOException("an entry of the directory is an object, as {\"breaker\":25,\"label\":\"up bath & hall & foyer\"}");
      }
      Map<?, ?> entry = (Map<?, ?>)item;
      Object breaker = entry.get("breaker") != null ? entry.get("breaker") : entry.get("space");
      List<Object> numbers = new ArrayList<Object>();
      if (breaker instanceof Number) {
        numbers.add(Integer.valueOf(((Number)breaker).intValue()));
      } else if (breaker instanceof List) {
        for (Object number : (List<?>)breaker) {
          if (number instanceof Number) {
            numbers.add(Integer.valueOf(((Number)number).intValue()));
          }
        }
      } else if (breaker instanceof String && ((String)breaker).trim().matches("\\d+(\\s*[/,&+-]\\s*\\d+)?")) {
        for (String number : ((String)breaker).trim().split("\\s*[/,&+-]\\s*")) {
          numbers.add(Integer.valueOf(number));
        }
      }
      if (numbers.isEmpty() || numbers.size() > 2) {
        throw new IOException("an entry of the directory has its \"breaker\": the number of its space, or \"1/3\" for two poles");
      }
      for (Object number : numbers) {
        if (((Integer)number).intValue() < 1 || ((Integer)number).intValue() > 200) {
          throw new IOException("the space of a breaker goes from 1 to 200");
        }
      }
      String label = entry.get("label") != null ? entry.get("label").toString().trim()
          : entry.get("description") != null ? entry.get("description").toString().trim() : "";
      String entryName = entry.get("name") != null && entry.get("name").toString().trim().length() > 0 ? entry.get("name").toString().trim()
          : numbers.size() == 2 ? numbers.get(0) + "/" + numbers.get(1) : String.valueOf(numbers.get(0));
      String name = entryName;
      Map<String, Object> circuit = findCircuit(circuits, name);
      if (circuit == null && !(entry.get("name") != null && entry.get("name").toString().trim().length() > 0)) {
        // The circuit that is in that space of the panel already
        List<Map<String, Object>> inSpace = new ArrayList<Map<String, Object>>();
        List<String> inSpaceNames = new ArrayList<String>();
        for (Map<String, Object> other : circuits) {
          boolean samePanel = panel == null || other.get("panel") == null || panel.getId().equals(String.valueOf(other.get("panel")));
          if (samePanel && other.get("breaker") instanceof List) {
            for (Object space : (List<?>)other.get("breaker")) {
              if (space instanceof Number && ((Number)space).intValue() == ((Integer)numbers.get(0)).intValue()) {
                inSpace.add(other);
                inSpaceNames.add("\"" + other.get("name") + "\"");
                break;
              }
            }
          }
        }
        if (inSpace.size() > 1) {
          throw new IOException("the space " + numbers.get(0) + " holds the circuits " + join(inSpaceNames, " and ")
              + ": give \"name\" in its entry to tell which one it changes, or a new name to add an other one");
        } else if (inSpace.size() == 1) {
          circuit = inSpace.get(0);
          name = String.valueOf(circuit.get("name"));
        }
      }
      boolean existing = circuit != null;
      if (circuit == null) {
        circuit = new LinkedHashMap<String, Object>();
        circuit.put("name", name);
        circuits.add(circuit);
        added++;
      } else {
        changed++;
      }
      if (panel != null) {
        circuit.put("panel", panel.getId());
      }
      // A line that names one space of a breaker with two poles leaves its two spaces
      boolean inBreaker = existing && circuit.get("breaker") instanceof List && numbers.size() == 1;
      if (inBreaker) {
        inBreaker = false;
        for (Object space : (List<?>)circuit.get("breaker")) {
          inBreaker |= space instanceof Number && ((Number)space).intValue() == ((Integer)numbers.get(0)).intValue();
        }
      }
      if (!inBreaker) {
        circuit.put("breaker", numbers);
      }
      int poles = entry.get("poles") instanceof Number ? ((Number)entry.get("poles")).intValue() : numbers.size();
      if (!inBreaker || entry.get("poles") instanceof Number) {
        circuit.put("poles", Integer.valueOf(poles == 2 ? 2 : 1));
      }
      if (entry.get("amps") instanceof Number) {
        circuit.put("amps", Double.valueOf(((Number)entry.get("amps")).doubleValue()));
      } else if (circuit.get("amps") == null) {
        circuit.put("amps", Double.valueOf(poles == 2 ? 30 : 15));
      }
      for (String key : new String [] {"afci", "gfci"}) {
        if (Boolean.TRUE.equals(entry.get(key))) {
          circuit.put(key, Boolean.TRUE);
        }
      }
      if (label.length() > 0) {
        circuit.put("description", label);
      }
      List<String> roomRemarks = new ArrayList<String>();
      List<Room> rooms = new ArrayList<Room>();
      String roomsSource = "";
      if (entry.get("rooms") != null) {
        // The rooms of the circuit, given by their id or their name
        for (Object token : entry.get("rooms") instanceof List ? (List<?>)entry.get("rooms") : Collections.singletonList(entry.get("rooms"))) {
          HomeObject object = HomeItemIds.find(this.home, String.valueOf(token).trim());
          int count = rooms.size();
          if (object instanceof Room) {
            rooms.add((Room)object);
          } else {
            for (Room room : this.home.getRooms()) {
              if (room.getName() != null && room.getName().trim().equalsIgnoreCase(String.valueOf(token).trim()) && !rooms.contains(room)) {
                rooms.add(room);
              }
            }
          }
          if (rooms.size() == count) {
            throw new IOException("\"rooms\" of the entry of the space " + numbers.get(0) + ": no room has the id or the name \"" + token + "\"");
          }
        }
        roomsSource = " (given with \"rooms\")";
      } else if (!label.toLowerCase(Locale.ENGLISH).matches("spare|space|blank|unused|")) {
        rooms = getLabelRooms(label, roomRemarks);
        if (rooms.isEmpty() && existing) {
          // The rooms of the devices that are on the circuit
          for (Room room : this.home.getRooms()) {
            if (room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)) {
              for (HomePieceOfFurniture device : getDevices(room)) {
                if (name.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY))) {
                  rooms.add(room);
                  roomsSource = " (the rooms of the devices that are on it)";
                  break;
                }
              }
            }
          }
        }
      }
      List<String> roomNames = new ArrayList<String>();
      List<String> deviceIds = new ArrayList<String>();
      int devices = 0;
      for (Room room : rooms) {
        roomNames.add(getId(room) + " \"" + getRoomName(room) + "\"");
        for (HomePieceOfFurniture device : getDevices(room)) {
          AssistantSymbols.Type type = getType(device);
          if (AssistantDevices.isOnCircuit(type) && !"panel".equals(type.name) && !"outlet_240".equals(type.name)
              && device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) == null) {
            devices++;
            if (deviceIds.size() < 20) {
              deviceIds.add(getId(device));
            }
            if (assign) {
              assignments.add(new Object [] {device, name});
            }
          }
        }
      }
      lines.add((existing ? "changed: " : "added: ") + describeBreaker(circuit) + " \"" + name + "\" "
          + format(getNumber(circuit, "amps", 15)) + " A" + (label.length() > 0 ? " \"" + label + "\"" : "") + ": "
          + (rooms.isEmpty() ? "no room matched (\"rooms\":[\"R#\"] in the entry gives them)" : join(roomNames, ", ") + roomsSource
              + (roomRemarks.isEmpty() ? "" : " - " + join(roomRemarks, ", ") + ": \"rooms\":[\"R#\"] in the entry chooses among them")
              + (devices > 0 ? " (" + devices
              + (devices == 1 ? " electrical device" : " electrical devices") + " without circuit" + (assign ? ", put on it" : "")
              + ": " + join(deviceIds, ", ") + (devices > deviceIds.size() ? " and " + (devices - deviceIds.size()) + " more" : "") + ")" : "")));
    }
    if (dryRun) {
      notes.add("Dry run of import_directory: " + added + (added == 1 ? " circuit" : " circuits") + " would be added and " + changed
          + " changed" + (panel != null ? " on the panel " + describe(panel) : "") + ":\n- " + join(lines, "\n- ")
          + "\nNothing was changed");
      return;
    }
    for (Object [] assignment : assignments) {
      final HomePieceOfFurniture device = (HomePieceOfFurniture)assignment [0];
      final String name = (String)assignment [1];
      final AssistantSymbols.Type type = getType(device);
      change(device, new Runnable() {
          public void run() {
            device.setProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, name);
            device.setDescription(describeKind(type, device));
          }
        });
    }
    changeHomeProperty(CIRCUITS_PROPERTY, AssistantShapeCommands.toJson(circuits));
    tally [4]++;
    notes.add("Entered the directory" + (panel != null ? " of the panel " + describe(panel) : "") + ": " + added
        + (added == 1 ? " circuit" : " circuits") + " added, " + changed + " changed. A line changes the circuit that is in its space, and adds one named "
        + "by its space if it's free; the rooms its label names are matched by their name" + (assign ? "" : ", and \"assign\":true puts on each circuit the electrical "
            + "devices of its rooms that have none") + ":\n- " + join(lines, "\n- ")
        + "\nsystem_schedule with \"type\":\"directory\" prints it in two columns, to check it against the door of the panel");
  }

  // ---- Devices that follow their wall ----

  /**
   * Puts back against their wall the devices whose wall moved, and keeps the wall and the place of the
   * ones that were moved along a wall by hand.
   */
  void sync(int [] tally, List<String> notes) {
    int followed = 0;
    List<HomePieceOfFurniture> followers = new ArrayList<HomePieceOfFurniture>();
    List<String> orphans = new ArrayList<String>();
    for (final HomePieceOfFurniture piece : getDevices()) {
      final String host = piece.getProperty(HOST_PROPERTY);
      if (host == null) {
        continue;
      }
      final Wall wall = getHostWall(host);
      String [] values = host.split(";");
      if (wall == null || values.length < 8 || !HomeQuantities.isStraight(wall) || wall.getLength() < 1) {
        // Its wall was deleted: the device stays where it is
        change(piece, new Runnable() {
            public void run() {
              piece.setProperty(HOST_PROPERTY, null);
            }
          });
        orphans.add(describe(piece));
        continue;
      }
      try {
        final boolean left = "left".equals(values [1]);
        final double offset = Double.parseDouble(values [2]);
        boolean wallMoved = Math.abs(Float.parseFloat(values [3]) - wall.getXStart()) > 0.01
            || Math.abs(Float.parseFloat(values [4]) - wall.getYStart()) > 0.01
            || Math.abs(Float.parseFloat(values [5]) - wall.getXEnd()) > 0.01
            || Math.abs(Float.parseFloat(values [6]) - wall.getYEnd()) > 0.01
            || Math.abs(Float.parseFloat(values [7]) - wall.getThickness()) > 0.01;
        double [] expected = getPlaceOnWall(wall, Math.min(offset, wall.getLength()), left, piece.getDepth());
        boolean inPlace = Math.hypot(piece.getX() - expected [0], piece.getY() - expected [1]) < 0.3
            && piece.getLevel() == wall.getLevel();
        if (!wallMoved && inPlace) {
          continue;
        }
        // The wall it stands against now: its own if a part of it still passes there, as a wall that was
        // lengthened, or an other one, as the other part of a wall that was split
        Wall against = null;
        double [] place = getPlaceAgainst(wall, piece, 1.5);
        if (place != null) {
          against = wall;
        } else {
          for (Wall other : this.home.getWalls()) {
            place = getPlaceAgainst(other, piece, 1.5);
            if (place != null) {
              against = other;
              break;
            }
          }
        }
        final Wall newWall = against != null ? against : wall;
        final double [] newPlace = place;
        if (against == null && !wallMoved) {
          // Moved away from its wall by hand
          change(piece, new Runnable() {
              public void run() {
                piece.setProperty(HOST_PROPERTY, null);
              }
            });
          continue;
        }
        final boolean follow = against == null;
        change(piece, new Runnable() {
            public void run() {
              if (follow) {
                double newOffset = Math.min(offset, newWall.getLength());
                double [] wallPlace = getPlaceOnWall(newWall, newOffset, left, piece.getDepth());
                piece.setX((float)wallPlace [0]);
                piece.setY((float)wallPlace [1]);
                piece.setAngle((float)wallPlace [2]);
                piece.setProperty(HOST_PROPERTY, formatHost(newWall, left, newOffset));
              } else {
                piece.setProperty(HOST_PROPERTY, formatHost(newWall, newPlace [1] > 0, newPlace [0]));
              }
            }
          });
        if (follow) {
          followed++;
          followers.add(piece);
        }
      } catch (RuntimeException ex) {
        // A host that can't be read: the device stays where it is
      }
    }
    if (followed > 0) {
      tally [4] += followed;
      notes.add(followed + (followed == 1 ? " device followed its wall" : " devices followed their wall"));
      // Their assumed runs follow them
      List<String> rerouted = new ArrayList<String>();
      for (HomePieceOfFurniture device : followers) {
        try {
          String runs = rerouteRuns(device, true, tally, notes);
          if (runs != null) {
            rerouted.add(runs);
          }
        } catch (RuntimeException ex) {
          rerouted.add("The runs of " + describe(device) + " couldn't be routed again (" + ex + ")");
        }
      }
      if (!rerouted.isEmpty()) {
        notes.add(join(rerouted, ". "));
      }
    }
    if (!orphans.isEmpty()) {
      notes.add("Warning: the wall of " + join(orphans, ", ") + " is gone: " + (orphans.size() == 1 ? "it stays" : "they stay")
          + " where " + (orphans.size() == 1 ? "it was" : "they were") + ", and " + (orphans.size() == 1 ? "follows" : "follow")
          + " no wall (modify_device with \"wall\" puts a device on an other one, delete removes it)");
    }
  }

  // ---- Runs: cables, pipes and ducts ----

  /**
   * Returns {default size, diameter in cm, color, finish or null} of the runs of a system.
   */
  static Object [] getRunStyle(String system, String size, String temperature) {
    if ("electrical.low_voltage".equals(system)) {
      return new Object [] {"Cat6", Double.valueOf(0.6), Integer.valueOf(0x2E6FD0), null};
    } else if (system.startsWith("lowvoltage.")) {
      Object [] cable = AssistantDevices.getLowVoltageCable(system, size);
      return new Object [] {AssistantDevices.getRunSizes(system).get(0), cable [0], cable [1], null};
    } else if (system.startsWith("electrical")) {
      // A cable of 12 AWG is yellow, one of 14 AWG white
      boolean heavy = size != null && size.trim().startsWith("12");
      return new Object [] {"14/2 NM", Double.valueOf(heavy ? 1.1 : 1), Integer.valueOf(heavy ? 0xE8C21F : 0xF2F1EA), null};
    } else if ("plumbing.supply".equals(system)) {
      return new Object [] {"1/2 in PEX", Double.valueOf(size != null && size.contains("3/4") ? 2.2 : 1.6),
                            Integer.valueOf("hot".equals(temperature) ? 0xC0392B : 0x2E86C1), null};
    } else if ("plumbing.dwv".equals(system)) {
      double diameter = size != null && size.trim().startsWith("3") ? 8.9 : size != null && size.trim().startsWith("1") ? 4.8
          : size != null && size.trim().startsWith("4") ? 11.4 : 6;
      return new Object [] {"2 in PVC", Double.valueOf(diameter),
                            Integer.valueOf(size != null && size.toUpperCase(Locale.ENGLISH).contains("ABS") ? 0x1E1E1E : 0xF4F4F0), null};
    } else if ("plumbing.gas".equals(system)) {
      return new Object [] {"1/2 in gas", Double.valueOf(2.1), Integer.valueOf(0xE0B020), null};
    } else {
      double diameter = 15;
      if (size != null) {
        try {
          diameter = Double.parseDouble(size.trim().split("[^0-9.]") [0]) * 2.54;
        } catch (RuntimeException ex) {
          // 6 in
        }
      }
      // The silver jacket of insulated flex, or galvanized sheet metal
      boolean flex = size != null && size.toLowerCase(Locale.ENGLISH).contains("flex");
      return new Object [] {"6 in duct", Double.valueOf(Math.max(5, Math.min(60, diameter))), Integer.valueOf(flex ? 0xDCE0E4 : 0xA8ADB3),
                            flex ? "polished_metal" : "brushed_metal"};
    }
  }

  /**
   * Returns the point {x, y, height above the floor} where a run meets a device: in the middle of
   * the wall behind it, at the height of its center.
   */
  double [] getAnchor(HomePieceOfFurniture device, String system) {
    return getAnchor(this.home, device, system);
  }

  static double [] getAnchor(Home home, HomePieceOfFurniture device, String system) {
    AssistantSymbols.Type type = getType(device);
    if (type != null && system != null && system.startsWith("hvac") && type.name.matches("air_handler|furnace")) {
      // The collars of the equipment: the supply at its right end or on its top, the return at its left end or at its foot
      boolean supply = !system.equals("hvac.return");
      if (type.name.equals("furnace")) {
        return new double [] {device.getX(), device.getY(), device.getElevation() + (supply ? device.getHeight() : 20)};
      }
      double distance = (device.getWidth() / 2 - 2) * (supply ? 1 : -1);
      return new double [] {device.getX() + Math.cos(device.getAngle()) * distance, device.getY() + Math.sin(device.getAngle()) * distance,
                            device.getElevation() + device.getHeight() / 2};
    }
    return getAnchor(home, device);
  }

  private double [] getAnchor(HomePieceOfFurniture device) {
    return getAnchor(this.home, device);
  }

  private static double [] getAnchor(Home home, HomePieceOfFurniture device) {
    double z = device.getElevation() + device.getHeight() / 2;
    Wall wall = getHostWall(home, device.getProperty(HOST_PROPERTY));
    if (wall != null && wall.getLength() >= 1) {
      try {
        double offset = Math.min(wall.getLength(), Double.parseDouble(device.getProperty(HOST_PROPERTY).split(";") [2]));
        double dx = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
        double dy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
        return new double [] {wall.getXStart() + dx * offset, wall.getYStart() + dy * offset, z};
      } catch (RuntimeException ex) {
        // Where the device is
      }
    }
    AssistantSymbols.Type type = getType(device);
    if (type != null && type.mount == AssistantSymbols.CEILING && device.getProperty(AssistantDeviceMount.ROD_PROPERTY) != null) {
      // The mount of a fan that hangs from a ceiling that slopes
      z = device.getElevation() + device.getHeight() - AssistantSymbols.FAN_MOUNT / 2;
    } else if (type != null && type.mount == AssistantSymbols.CEILING && device.isHorizontallyRotated()) {
      // The middle of the top of a device tilted to its ceiling
      return AssistantDeviceMount.getMountFace(device) [4];
    } else if (type != null && type.mount == AssistantSymbols.CEILING) {
      z = device.getElevation() + device.getHeight();
    } else if (type != null && type.mount == AssistantSymbols.FLOOR) {
      z = device.getElevation();
    }
    return new double [] {device.getX(), device.getY(), z};
  }

  /**
   * Returns the end of a run a command gives with a key: a device, or a point.
   * @return {x, y, z, device or null}
   */
  private Object [] getRunEnd(AssistantCommand command, String key) throws IOException {
    Object value = command.getParameters().get(key);
    if (value instanceof List && ((List<?>)value).size() >= 2 && ((List<?>)value).get(0) instanceof Number) {
      List<?> point = (List<?>)value;
      return new Object [] {new double [] {((Number)point.get(0)).doubleValue(), ((Number)point.get(1)).doubleValue(),
          point.size() > 2 && point.get(2) instanceof Number ? ((Number)point.get(2)).doubleValue() : Double.NaN}, null};
    } else if (value != null) {
      HomePieceOfFurniture piece = findPiece(value.toString());
      if (piece == null) {
        throw new IOException("\"" + key + "\": no piece has the id \"" + value + "\"");
      }
      return new Object [] {getAnchor(piece), piece};
    }
    return null;
  }

  static List<Object> toList(double [] point) {
    List<Object> list = new ArrayList<Object>();
    for (double value : point) {
      list.add(Double.valueOf(Math.round(value * 10) / 10.));
    }
    return list;
  }

  /**
   * Creates the piece of a run through points {x, y, height above the floor of the level}.
   */
  HomePieceOfFurniture createRun(Level level, List<double []> points, String system, String size, String temperature,
                                         String circuit, String status, HomePieceOfFurniture from, HomePieceOfFurniture to)
      throws IOException {
    // Without points twice
    List<double []> path = new ArrayList<double []>();
    for (double [] point : points) {
      if (path.isEmpty() || Math.abs(path.get(path.size() - 1) [0] - point [0]) + Math.abs(path.get(path.size() - 1) [1] - point [1])
              + Math.abs(path.get(path.size() - 1) [2] - point [2]) > 0.5) {
        path.add(point);
      }
    }
    if (path.size() < 2) {
      throw new IOException("a run joins two points at least 1 cm apart");
    }
    Object [] style = getRunStyle(system, size, temperature);
    if (size == null) {
      size = (String)style [0];
    }
    double length = 0;
    List<Object> pathList = new ArrayList<Object>();
    for (int i = 0; i < path.size(); i++) {
      pathList.add(toList(path.get(i)));
      if (i > 0) {
        length += Math.sqrt(Math.pow(path.get(i) [0] - path.get(i - 1) [0], 2) + Math.pow(path.get(i) [1] - path.get(i - 1) [1], 2)
            + Math.pow(path.get(i) [2] - path.get(i - 1) [2], 2));
      }
    }
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "extrude");
    part.put("path", pathList);
    part.put("diameter", style [1]);
    part.put("color", String.format("#%06X", ((Integer)style [2]).intValue()));
    if (style [3] != null) {
      part.put("finish", style [3]);
      part.put("tint", String.format("#%06X", ((Integer)style [2]).intValue()));
    }
    List<String> buildNotes = new ArrayList<String>();
    AssistantGeneratedModel model = AssistantFurnitureBuilder.build(Collections.singletonList(part), buildNotes);
    String trade = system.substring(0, system.indexOf('.'));
    String name = ("plumbing.supply".equals(system) ? ("hot".equals(temperature) ? "Hot" : "Cold") + " supply "
        : "plumbing.dwv".equals(system) ? "Drain " : "plumbing.gas".equals(system) ? "Gas line "
        : "hvac".equals(trade) ? (size.toLowerCase(Locale.ENGLISH).contains("flex") ? "Flex duct " : "Duct ")
        : "lowvoltage.fiber".equals(system) ? "Fiber cable " : "Cable ") + size;
    HomePieceOfFurniture piece = this.executor.getShapeCommands().createPiece(name, model, level, false, "symbol");
    Map<String, Object> run = new LinkedHashMap<String, Object>();
    run.put("system", system);
    run.put("size", size);
    if (temperature != null) {
      run.put("temperature", temperature);
    }
    run.put("points", pathList);
    run.put("length", Double.valueOf(Math.round(length)));
    if (from != null) {
      run.put("from", from.getId());
    }
    if (to != null) {
      run.put("to", to.getId());
    }
    if (circuit != null) {
      run.put("circuit", circuit);
    }
    run.put("status", status != null ? status : "assumed");
    piece.setProperty(RUN_PROPERTY, AssistantShapeCommands.toJson(run));
    piece.setProperty(HomeItemTags.TAGS_PROPERTY, trade + "," + system + "," + trade + ".runs");
    if (piece.getElevation() < 0) {
      piece.setProperty(AssistantCommandExecutor.BELOW_FLOOR_PROPERTY, "true");
    }
    piece.setDescription(name + ", " + format(length / 100) + " m" + (circuit != null ? ", circuit " + circuit : "")
        + ", " + run.get("status"));
    return piece;
  }

  /**
   * Returns the model that draws a run thicker and lit for an X-ray picture, where a cable of 1 cm
   * wouldn't show, as {model, the size it adds to the piece}, or <code>null</code> if a piece isn't a run.
   */
  Object [] getPictureRun(HomePieceOfFurniture piece, double minDiameter) {
    return getPictureRun(piece, minDiameter, null);
  }

  /**
   * @param circuit if not <code>null</code>, the circuit whose runs are drawn in magenta, the other ones gray
   */
  Object [] getPictureRun(HomePieceOfFurniture piece, double minDiameter, String circuit) {
    Map<?, ?> run = getRun(piece);
    if (run == null || !(run.get("points") instanceof List) || ((List<?>)run.get("points")).size() < 2) {
      return null;
    }
    try {
      String system = String.valueOf(run.get("system"));
      Object [] style = getRunStyle(system, run.get("size") != null ? String.valueOf(run.get("size")) : null,
          run.get("temperature") != null ? String.valueOf(run.get("temperature")) : null);
      double diameter = ((Double)style [1]).doubleValue();
      boolean highlighted = circuit != null && circuit.trim().equalsIgnoreCase(String.valueOf(run.get("circuit")));
      double drawn = Math.max(diameter, highlighted ? minDiameter * 1.6 : minDiameter);
      Map<String, Object> part = new LinkedHashMap<String, Object>();
      part.put("shape", "extrude");
      part.put("path", run.get("points"));
      part.put("diameter", Double.valueOf(drawn));
      // The color of its trade, bright enough to show through a wall
      int color = system.startsWith("electrical") ? (system.endsWith("low_voltage") ? 0x2E6FD0 : ((Integer)style [2]).intValue() == 0xE8C21F ? 0xFFC400 : 0xFF7A00)
          : ((Integer)style [2]).intValue();
      if (circuit != null) {
        color = highlighted ? 0xFF00C8 : 0x9A9A9A;
      }
      part.put("color", String.format("#%06X", color));
      if (circuit == null || highlighted) {
        part.put("glow", Double.valueOf(highlighted ? 1 : 0.6));
      }
      AssistantGeneratedModel model = AssistantFurnitureBuilder.build(Collections.singletonList(part), new ArrayList<String>());
      return new Object [] {model.getModel(), Double.valueOf(drawn - diameter), Boolean.valueOf(highlighted)};
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  // ---- Bath accessories ----

  private static final List<String> ACCESSORY_KEYS = Arrays.asList("action", "type", "wall", "offset", "from", "side", "x", "y",
      "level", "height", "color", "finish", "towel", "length", "name");
  private static final List<String> ACCESSORIES = Arrays.asList("towel_ring", "towel_bar", "robe_hook");

  private static Map<String, Object> accessoryPart(String shape, double x, double y, double z, double width, double depth,
                                                   double height, int color, String finish) {
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", shape);
    part.put("x", Double.valueOf(x));
    part.put("y", Double.valueOf(y));
    part.put("z", Double.valueOf(z));
    part.put("width", Double.valueOf(width));
    part.put("depth", Double.valueOf(depth));
    part.put("height", Double.valueOf(height));
    part.put("color", String.format("#%06X", color));
    if (finish != null) {
      part.put("finish", finish);
      part.put("tint", String.format("#%06X", color));
    }
    return part;
  }

  /**
   * Adds a towel ring, a towel bar or a robe hook on a wall, with a towel of a color if asked.
   */
  private void addAccessory(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, ACCESSORY_KEYS);
    String type = command.getString("type") != null ? command.getString("type").trim().toLowerCase(Locale.ENGLISH).replace(' ', '_').replace('-', '_') : "";
    if (type.equals("towel_rack") || type.equals("towel_rail")) {
      type = "towel_bar";
    } else if (type.equals("hook") || type.equals("coat_hook")) {
      type = "robe_hook";
    }
    if (!ACCESSORIES.contains(type)) {
      throw new IOException("\"type\" is one of " + join(ACCESSORIES, ", "));
    }
    // The wall it hangs on
    Wall wall;
    double offset;
    boolean left;
    double x = command.getDouble("x", Double.NaN);
    double y = command.getDouble("y", Double.NaN);
    String placeReason = "";
    if (command.getString("wall") != null) {
      wall = getWall(command.getString("wall"));
      double length = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      offset = command.getDouble("offset", !Double.isNaN(x) && !Double.isNaN(y)
          ? Math.max(0, Math.min(length, (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy)) : length / 2);
      if ("end".equalsIgnoreCase(command.getString("from"))) {
        offset = length - offset;
      }
      if (!(offset >= 0 && offset <= length)) {
        throw new IOException("\"offset\" goes from 0 to " + format(length) + " cm, the length of the wall " + getId(wall));
      }
      left = true;
      if (command.getString("side") != null) {
        String side = command.getString("side").trim().toLowerCase(Locale.ENGLISH);
        if (!side.equals("left") && !side.equals("right")) {
          throw new IOException("\"side\" is left or right: the side of the wall seen from its start to its end");
        }
        left = side.equals("left");
      } else {
        left = hasRoomAt(wall, offset, true) || !hasRoomAt(wall, offset, false);
      }
    } else {
      if (Double.isNaN(x) || Double.isNaN(y) || !AssistantCommandExecutor.coordinateSane(x) || !AssistantCommandExecutor.coordinateSane(y)) {
        throw new IOException("give \"wall\":\"W#\" and \"offset\", or \"x\" and \"y\" beside a wall");
      }
      String [] levelReason = {""};
      Level level = getPointLevel(command, x, y, notes, levelReason);
      Object [] near = getWallNear(level, x, y);
      if (near == null) {
        throw new IOException("no straight wall has a face at less than " + format(WALL_REACH) + " cm from (" + format(x) + ", "
            + format(y) + ")" + (level != null ? " on the level " + level.getName() : "") + ": a " + type + " hangs on a wall");
      }
      wall = (Wall)near [0];
      offset = ((Double)near [1]).doubleValue();
      left = ((Double)near [2]).doubleValue() > 0;
      placeReason = ", the wall the closest to (" + format(x) + ", " + format(y) + ")" + levelReason [0];
    }
    double height = command.getDouble("height", type.equals("robe_hook") ? 168 : 122);
    if (!(height >= 20 && height <= 260)) {
      throw new IOException("\"height\" is the height of its mounting plate above the floor, from 20 to 260 cm");
    }
    // Chrome unless a color or an other finish is given
    Integer color = command.getString("color") != null ? AssistantCommandExecutor.parseColor(command.getString("color")) : null;
    if (command.getString("color") != null && color == null) {
      throw new IOException("\"" + command.getString("color") + "\" isn't a color: give \"#RRGGBB\"");
    }
    String finish = command.getString("finish") != null ? command.getString("finish").trim().toLowerCase(Locale.ENGLISH)
        : color == null ? "chrome" : null;
    if (finish != null && !AssistantFinishes.NAMES.contains(finish)) {
      throw new IOException("\"finish\" is one of " + join(AssistantFinishes.NAMES, ", "));
    }
    int metal = color != null ? color.intValue() & 0xFFFFFF : 0xC8CCD0;
    Integer towel = null;
    Object towelValue = command.getParameters().get("towel");
    if (towelValue != null && !Boolean.FALSE.equals(towelValue)) {
      towel = Boolean.TRUE.equals(towelValue) ? Integer.valueOf(0xF4F1EA) : AssistantCommandExecutor.parseColor(towelValue.toString());
      if (towel == null) {
        throw new IOException("\"towel\" is true or the color of the towel, as \"#7FA6C9\"");
      }
      towel = Integer.valueOf(towel.intValue() & 0xFFFFFF);
    }
    if (towel != null && type.equals("robe_hook")) {
      throw new IOException("a towel hangs on a towel_ring or a towel_bar");
    }
    // Built from the wall toward the room: y is the distance from the wall, z the height under the plate
    List<Map<String, Object>> parts = new ArrayList<Map<String, Object>>();
    double plate = 5.5;
    // The height of the center of the mounting plate above the bottom of the model
    double plateCenter;
    String described;
    if (type.equals("towel_ring")) {
      double ring = 15;
      // What hangs under the plate: the ring, or the towel folded through it
      double low = towel != null ? ring + 33 : ring + 0.6;
      plateCenter = low;
      Map<String, Object> rose = accessoryPart("cylinder", 0, 0.6, plateCenter - plate / 2, plate, 1.2, plate, metal, finish);
      rose.put("axis", "y");
      parts.add(rose);
      Map<String, Object> arm = accessoryPart("cylinder", 0, 3.2, plateCenter - 0.8, 1.6, 4, 1.6, metal, finish);
      arm.put("axis", "y");
      parts.add(arm);
      Map<String, Object> hoop = accessoryPart("torus", 0, 5.4, plateCenter - ring - 0.6, 0, 0, 0, metal, finish);
      hoop.put("diameter", Double.valueOf(ring));
      hoop.put("tube", Double.valueOf(1.1));
      hoop.put("axis", "y");
      parts.add(hoop);
      if (towel != null) {
        // A hand towel folded through the ring: two sides that hang, and the fold over the ring
        double top = plateCenter - ring + 1;
        parts.add(accessoryPart("box", 0, 6.4, top - 34, 14, 1, 34, towel.intValue(), null));
        parts.add(accessoryPart("box", 0, 4.4, top - 27, 14, 1, 27, towel.intValue(), null));
        parts.add(accessoryPart("box", 0, 5.4, top - 0.5, 14, 3, 1.2, towel.intValue(), null));
      }
      described = "a ring of 15 cm" + (towel != null ? " with a hand towel" : "");
    } else if (type.equals("towel_bar")) {
      double length = command.getDouble("length", 61);
      if (!(length >= 20 && length <= 150)) {
        throw new IOException("\"length\" is the length of the bar, from 20 to 150 cm: 46 for 18 in, 61 for 24 in");
      }
      plateCenter = towel != null ? 42 : plate / 2;
      for (int side = -1; side <= 1; side += 2) {
        Map<String, Object> rose = accessoryPart("cylinder", side * (length / 2 - plate / 2), 0.6, plateCenter - plate / 2, plate, 1.2, plate, metal, finish);
        rose.put("axis", "y");
        parts.add(rose);
        Map<String, Object> post = accessoryPart("cylinder", side * (length / 2 - plate / 2), 3.6, plateCenter - 1, 2, 5, 2, metal, finish);
        post.put("axis", "y");
        parts.add(post);
      }
      Map<String, Object> bar = accessoryPart("cylinder", 0, 6.2, plateCenter - 0.9, length - plate, 1.8, 1.8, metal, finish);
      bar.put("axis", "x");
      parts.add(bar);
      if (towel != null) {
        // A bath towel over the bar: the long side in front, the short one behind
        double width = Math.min(length - plate - 6, 50);
        double top = plateCenter + 1;
        parts.add(accessoryPart("box", 0, 7.7, top - 43, width, 1.1, 43, towel.intValue(), null));
        parts.add(accessoryPart("box", 0, 4.7, top - 28, width, 1.1, 28, towel.intValue(), null));
        parts.add(accessoryPart("box", 0, 6.2, top - 0.3, width, 4.1, 1.2, towel.intValue(), null));
      }
      described = "a bar of " + format(length) + " cm" + (towel != null ? " with a bath towel" : "");
    } else {
      plateCenter = plate / 2;
      Map<String, Object> rose = accessoryPart("cylinder", 0, 0.6, 0, plate, 1.2, plate, metal, finish);
      rose.put("axis", "y");
      parts.add(rose);
      Map<String, Object> stem = accessoryPart("cylinder", 0, 3.4, plateCenter - 0.7, 1.4, 4.4, 1.4, metal, finish);
      stem.put("axis", "y");
      parts.add(stem);
      parts.add(accessoryPart("sphere", 0, 6, plateCenter - 1.4, 2.8, 2.8, 2.8, metal, finish));
      described = "a hook";
    }
    List<String> buildNotes = new ArrayList<String>();
    AssistantGeneratedModel model = AssistantFurnitureBuilder.build(parts, buildNotes);
    String name = command.getString("name") != null && command.getString("name").trim().length() > 0 ? command.getString("name").trim()
        : type.equals("towel_ring") ? "Towel ring" : type.equals("towel_bar") ? "Towel bar" : "Robe hook";
    HomePieceOfFurniture piece = this.executor.getShapeCommands().createPiece(name, model, wall.getLevel(), true, null);
    double [] place = getPlaceOnWall(wall, offset, left, model.getDepth());
    piece.setX((float)place [0]);
    piece.setY((float)place [1]);
    piece.setAngle((float)place [2]);
    piece.setElevation((float)Math.max(0, height - plateCenter));
    String wallTopReason = fitUnderWallTop(piece, wall, offset, command.has("height"));
    height = piece.getElevation() + plateCenter;
    piece.setProperty(HomeItemTags.TAGS_PROPERTY, "bath_accessory");
    piece.setDescription(name + ": " + described);
    this.executor.getShapeCommands().add(piece);
    tally [0]++;
    notes.add("Added the " + type.replace('_', ' ') + " " + getId(piece) + " \"" + piece.getName() + "\": " + described + ", on the "
        + (left ? "left" : "right") + " side of the wall " + getId(wall) + placeReason + ", " + format(offset)
        + " cm from its start, its mounting plate " + format(Math.round(height * 10) / 10.) + " cm above the floor" + wallTopReason
        + (finish != null ? ", " + finish : "") + ". It is a piece of furniture: move, set_color and delete change it");
  }

  /** Studs 16 in on center, of 2x4: 38 x 89 mm. */
  private static final double STUD_SPACING = 40.64;
  private static final double STUD_WIDTH = 3.8;

  /**
   * Returns pieces that show the framing of the straight walls for an X-ray picture: plates, the studs
   * of the layout stored with each wall or every <code>spacing</code> cm from the start of a wall that
   * has none, and around each door and window its king studs, its header and its sill.
   * The members are the ones of {@link HomeWallStuds}.
   */
  List<HomePieceOfFurniture> createFraming(double spacing) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    for (HomeQuantities.WallQuantity quantity : new HomeQuantities(this.home).getWallQuantities()) {
      Wall wall = quantity.wall;
      double length = wall.getLength();
      if (wall.getLevel() != null && !wall.getLevel().isViewable() || pieces.size() >= 600) {
        continue;
      }
      HomeWallStuds.Layout layout = HomeWallStuds.getLayout(wall, spacing);
      double depth = HomeWallStuds.getDepth(wall, layout);
      List<Map<String, Object>> parts = new ArrayList<Map<String, Object>>();
      for (HomeWallStuds.Member member : HomeWallStuds.getMembers(wall, layout, quantity)) {
        // Under the top of a wall that slopes: {bottom at its start, bottom at its end, top at its start, top at its end}
        double [] heights = HomeWallStuds.getHeights(this.home, wall, member);
        double memberLength = member.getEnd() - member.getStart();
        int color = member.getKind() == HomeWallStuds.Kind.HEADER ? 0xC9A56A : 0xD9B77E;
        if (Math.abs(heights [1] - heights [0]) > 0.05 && memberLength > 1) {
          // The top plate along the slope: a board turned around its middle, its right side up where the wall rises
          double angle = Math.atan2(heights [1] - heights [0], memberLength);
          double thickness = (heights [2] - heights [0]) * Math.cos(angle);
          Map<String, Object> part = framingPart(member.getPosition() - length / 2,
              (heights [0] + heights [1] + heights [2] + heights [3]) / 4 - thickness / 2, memberLength / Math.cos(angle), depth, thickness, color);
          part.put("roll", Double.valueOf(-Math.toDegrees(angle)));
          parts.add(part);
        } else {
          double top = Math.min(heights [2], heights [3]);
          if (top - heights [0] > 0.5) {
            parts.add(framingPart(member.getPosition() - length / 2, heights [0], memberLength, depth, top - heights [0], color));
          }
        }
      }
      if (parts.isEmpty()) {
        // A round wall, or a wall too small
        continue;
      }
      try {
        AssistantGeneratedModel model = AssistantFurnitureBuilder.build(parts, new ArrayList<String>());
        HomePieceOfFurniture piece = this.executor.getShapeCommands().createPiece("Framing of " + getId(wall), model, wall.getLevel(),
            false, "framing");
        piece.setX((wall.getXStart() + wall.getXEnd()) / 2);
        piece.setY((wall.getYStart() + wall.getYEnd()) / 2);
        piece.setAngle((float)Math.atan2(wall.getYEnd() - wall.getYStart(), wall.getXEnd() - wall.getXStart()));
        piece.setElevation(0);
        pieces.add(piece);
      } catch (IOException ex) {
        // No framing for this wall
      } catch (RuntimeException ex) {
        // No framing for this wall
      }
    }
    return pieces;
  }

  private static Map<String, Object> framingPart(double x, double z, double width, double depth, double height, int color) {
    Map<String, Object> part = new LinkedHashMap<String, Object>();
    part.put("shape", "box");
    part.put("x", Double.valueOf(x));
    part.put("y", Double.valueOf(0));
    part.put("z", Double.valueOf(z));
    part.put("width", Double.valueOf(width));
    part.put("depth", Double.valueOf(depth));
    part.put("height", Double.valueOf(height));
    part.put("color", String.format("#%06X", color));
    return part;
  }

  /**
   * Returns the way of a run between two points: out of the first one up to the ceiling or down under
   * the floor, across at that height along x then along y, then to the second one.
   * @param slope the fall of the part across, as 0.02 for a drain, in which case the run ends under its second point
   */
  private static List<double []> route(double [] start, double [] end, double height, double slope) {
    List<double []> points = new ArrayList<double []>();
    points.add(start);
    points.add(new double [] {start [0], start [1], height});
    double fall = slope * Math.abs(end [0] - start [0]);
    points.add(new double [] {end [0], start [1], height - fall});
    fall += slope * Math.abs(end [1] - start [1]);
    points.add(new double [] {end [0], end [1], height - fall});
    if (slope == 0 && !Double.isNaN(end [2])) {
      points.add(end);
    }
    return points;
  }

  // ---- Runs along the walls ----

  /**
   * An end of a run: its point {x, y, height above the floor}, and the place of its wall if it's in one.
   */
  private static final class RunEnd {
    double [] point;
    Wall      wall;
    double    offset;
    /** The height a run leaves an end out of the walls at, or NaN for the one over its ceiling. */
    double    freeHeight = Double.NaN;
    /** <code>true</code> for the place where a run changes of level, whose point is at the height the run travels at. */
    boolean   riser;
  }

  private RunEnd getRunEnd(double [] point, HomePieceOfFurniture device) {
    RunEnd end = new RunEnd();
    end.point = point;
    if (device != null) {
      Wall wall = getHostWall(device.getProperty(HOST_PROPERTY));
      if (wall != null && HomeQuantities.isStraight(wall) && wall.getLength() >= 1) {
        try {
          end.offset = Math.max(0, Math.min(wall.getLength(), Double.parseDouble(device.getProperty(HOST_PROPERTY).split(";") [2])));
          end.wall = wall;
        } catch (RuntimeException ex) {
          // Out of the walls
        }
      }
    }
    return end;
  }

  /**
   * What the runs of a level are routed with: its walls, their openings, and what the runs keep out of.
   */
  private final class RunPlan implements AssistantRunRouter.Rules {
    final Level                          level;
    final List<Wall>                     walls = new ArrayList<Wall>();
    final Map<Wall, HomeQuantities.WallQuantity> quantities = new HashMap<Wall, HomeQuantities.WallQuantity>();
    final List<Room>                     rooms = new ArrayList<Room>();
    final java.awt.geom.Area             keepout;
    final List<Room>                     keptRooms;
    final boolean                        conditioned;
    /** The height a run leaves the walls at to an end, under which the open air of a higher room isn't crossed, or NaN. */
    double                               openHeight = Double.NaN;
    /** <code>true</code> while a run along the walls may travel lower than the height asked, just over the ceilings on its way. */
    boolean                              fitCeilings;
    /** The height the last run routed with {@link #routeRun} travels at. */
    double                               travelHeight = Double.NaN;
    /** The walls a run follows only if no other one joins its ends, while an other way is looked for, or <code>null</code>. */
    Set<Wall>                            avoidedWalls;
    private List<RunRoof>                roofs;
    private List<Wall>                   wallsAboveRoof;

    /**
     * Returns <code>true</code> if the top of a wall passes the roof that covers it, as a wall that was
     * never fitted to its roof: the roof is the limit of what is in it, not its top.
     */
    boolean isAboveRoof(Wall wall) {
      if (this.wallsAboveRoof == null) {
        this.wallsAboveRoof = HomeDefects.getWallsAboveRoof(home, this.walls);
      }
      return this.wallsAboveRoof.contains(wall);
    }

    /**
     * Returns the roofs of the home that can be measured, read once: the hidden ones too, as a roof
     * hidden to look inside the house is still over its runs.
     */
    List<RunRoof> getRoofs() {
      if (this.roofs == null) {
        this.roofs = new ArrayList<RunRoof>();
        for (HomeRoofs.Roof roof : HomeRoofs.get(home, true)) {
          this.roofs.add(new RunRoof(roof.piece, roof.model.getGeometry(), roof.elevation, false));
        }
        for (HomeRoofs.Roof roof : HomeRoofs.getAutoRoofs(home, true)) {
          this.roofs.add(new RunRoof(roof.piece, roof.model.getGeometry(), roof.elevation, true));
        }
      }
      return this.roofs;
    }

    /**
     * @param keepout the area that the runs keep out of, or <code>null</code>
     * @param conditioned <code>true</code> if the runs avoid the walls of a garage, as the pipes do
     */
    RunPlan(Level level, java.awt.geom.Area keepout, List<Room> keptRooms, boolean conditioned) {
      this.level = level;
      this.keepout = keepout;
      this.keptRooms = keptRooms;
      this.conditioned = conditioned;
      for (HomeQuantities.WallQuantity quantity : new HomeQuantities(home).getWallQuantities()) {
        if (quantity.wall.getLevel() == level && HomeQuantities.isStraight(quantity.wall) && quantity.wall.getLength() >= 1) {
          this.walls.add(quantity.wall);
          this.quantities.put(quantity.wall, quantity);
        }
      }
      for (Room room : home.getRooms()) {
        if (room.getLevel() == level && room.getPointCount() >= 3) {
          this.rooms.add(room);
        }
      }
    }

    public boolean isKeptOut(double x, double y) {
      // The open air of a room with a ceiling higher than the run, as a vaulted room, isn't a way either
      return inKeepout(x, y)
          || !Double.isNaN(this.openHeight) && getRoomAt(this.level, x, y) != null
              && getCeilingHeightAt(this.level, x, y, null) > this.openHeight + 1;
    }

    boolean inKeepout(double x, double y) {
      return this.keepout != null && this.keepout.contains(x, y);
    }

    /**
     * Returns 2 if a point is in the area to keep out of, 1 if it's in a garage that pipes avoid,
     * 0 if it's in an other room, and -1 out of the rooms.
     */
    private int getSide(double x, double y) {
      if (inKeepout(x, y)) {
        return 2;
      }
      int side = -1;
      for (Room room : this.rooms) {
        if (room.containsPoint((float)x, (float)y, 0)) {
          if (this.conditioned && matches(room, "garage|carport|porch|shed")) {
            side = Math.max(side, 1);
          } else {
            return 0;
          }
        }
      }
      return side;
    }

    public double getCost(Wall wall, double x, double y) {
      double cost = this.avoidedWalls != null && this.avoidedWalls.contains(wall) ? AVOIDED_WALL_COST : 1;
      if (this.keepout == null && !this.conditioned) {
        return cost;
      }
      double length = wall.getLength();
      double normalX = (wall.getYEnd() - wall.getYStart()) / length;
      double normalY = -(wall.getXEnd() - wall.getXStart()) / length;
      double distance = wall.getThickness() / 2 + 6;
      int left = getSide(x + normalX * distance, y + normalY * distance);
      int right = getSide(x - normalX * distance, y - normalY * distance);
      // A wall between a room to keep out of and a room that isn't can be followed
      if (left == 2 && right != 0 || right == 2 && left != 0) {
        return -1;
      } else if (left == 1 && right != 0 || right == 1 && left != 0) {
        return 5 * cost;
      }
      return cost;
    }

    /**
     * Returns the distance from the start of a wall where a run can go up or down in it between two
     * heights without crossing a door or a window: <code>offset</code>, or the closest side of the opening there.
     */
    double getRiser(Wall wall, double offset, double from, double to) {
      HomeQuantities.WallQuantity quantity = this.quantities.get(wall);
      if (quantity == null) {
        return offset;
      }
      double low = Math.min(from, to);
      double high = Math.max(from, to);
      double riser = offset;
      for (int pass = 0; pass < 4; pass++) {
        boolean moved = false;
        for (HomeQuantities.Opening opening : quantity.openings) {
          if (!Double.isNaN(opening.start) && riser > opening.start - 8 && riser < opening.end + 8
              && opening.bottom < high - 1 && opening.top > low + 1) {
            double before = opening.start - 12;
            double after = opening.end + 12;
            boolean beforeFree = before >= 2;
            boolean afterFree = after <= wall.getLength() - 2;
            if (beforeFree && (!afterFree || offset - before <= after - offset)) {
              riser = before;
              moved = true;
            } else if (afterFree) {
              riser = after;
              moved = true;
            }
          }
        }
        if (!moved) {
          break;
        }
      }
      return riser;
    }

    /**
     * Returns <code>true</code> if a run that goes up or down in a wall at <code>offset</code> from its start
     * between two heights crosses no door and no window.
     */
    boolean isRiserFree(Wall wall, double offset, double from, double to) {
      HomeQuantities.WallQuantity quantity = this.quantities.get(wall);
      if (quantity != null) {
        for (HomeQuantities.Opening opening : quantity.openings) {
          if (!Double.isNaN(opening.start) && offset > opening.start + 1 && offset < opening.end - 1
              && opening.bottom < Math.max(from, to) - 1 && opening.top > Math.min(from, to) + 1) {
            return false;
          }
        }
      }
      return true;
    }
  }

  /**
   * Returns the area a command tells runs to keep out of with <code>keepout</code>: rooms given by their
   * id or their name, and boxes [x1, y1, x2, y2]. The rooms are added to <code>keptRooms</code>.
   */
  private java.awt.geom.Area getKeepout(AssistantCommand command, Level level, List<Room> keptRooms) throws IOException {
    Object value = command.getParameters().get("keepout");
    if (value == null) {
      return null;
    }
    List<?> items = value instanceof List && !(((List<?>)value).size() == 4 && ((List<?>)value).get(0) instanceof Number)
        ? (List<?>)value : Collections.singletonList(value);
    java.awt.geom.Area area = new java.awt.geom.Area();
    for (Object item : items) {
      if (item instanceof List && ((List<?>)item).size() == 4 && ((List<?>)item).get(0) instanceof Number
          && ((List<?>)item).get(1) instanceof Number && ((List<?>)item).get(2) instanceof Number
          && ((List<?>)item).get(3) instanceof Number) {
        List<?> box = (List<?>)item;
        double x1 = ((Number)box.get(0)).doubleValue();
        double y1 = ((Number)box.get(1)).doubleValue();
        double x2 = ((Number)box.get(2)).doubleValue();
        double y2 = ((Number)box.get(3)).doubleValue();
        area.add(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(Math.min(x1, x2), Math.min(y1, y2),
            Math.abs(x2 - x1), Math.abs(y2 - y1))));
      } else if (item instanceof String) {
        String token = ((String)item).trim();
        List<Room> found = new ArrayList<Room>();
        HomeObject object = HomeItemIds.find(this.home, token);
        if (object instanceof Room) {
          found.add((Room)object);
        } else {
          for (Room room : this.home.getRooms()) {
            if (room.getName() != null && room.getName().trim().equalsIgnoreCase(token)) {
              found.add(room);
            }
          }
        }
        if (found.isEmpty()) {
          throw new IOException("\"keepout\": no room has the id or the name \"" + token + "\"");
        }
        for (Room room : found) {
          if (room.getLevel() == level && room.getPointCount() >= 3) {
            java.awt.geom.GeneralPath path = new java.awt.geom.GeneralPath();
            float [][] points = room.getPoints();
            path.moveTo(points [0][0], points [0][1]);
            for (int i = 1; i < points.length; i++) {
              path.lineTo(points [i][0], points [i][1]);
            }
            path.closePath();
            area.add(new java.awt.geom.Area(path));
            keptRooms.add(room);
          }
        }
      } else {
        throw new IOException("\"keepout\" lists the rooms (their id or their name) and the boxes [x1,y1,x2,y2] that the runs keep out of");
      }
    }
    return area;
  }

  /**
   * Returns the way of a run between two ends along the walls of a level: in its wall up or down
   * to <code>height</code> beside the doors and the windows, along the walls at that height by the
   * shortest way, then in the wall of its other end. An end out of the walls, as a light in the
   * middle of a ceiling, is joined straight from the closest wall.
   * @param slope the fall of the part along the walls, as 0.02 for a drain, in which case the run ends under its second end
   * @return the points, or <code>null</code> if the walls don't join the two ends
   */
  private List<double []> routeAlongWalls(RunPlan plan, RunEnd from, RunEnd to, double height, double slope) {
    List<double []> points = new ArrayList<double []>();
    RunEnd [] ends = {from, to};
    AssistantRunRouter.End [] routerEnds = new AssistantRunRouter.End [2];
    double [] risers = new double [2];
    for (int i = 0; i < 2; i++) {
      RunEnd end = ends [i];
      if (end.wall != null) {
        risers [i] = plan.getRiser(end.wall, end.offset, Double.isNaN(end.point [2]) ? height : end.point [2], height);
        routerEnds [i] = new AssistantRunRouter.End(end.wall, risers [i]);
      } else {
        routerEnds [i] = new AssistantRunRouter.End(end.point [0], end.point [1]);
      }
    }
    List<double []> way = AssistantRunRouter.route(plan.walls, routerEnds [0], routerEnds [1], plan, 1200);
    if (way == null || way.size() < 1) {
      return null;
    }
    // Out of the first end, over the ceilings between it and the walls
    double fromFreeHeight = from.wall == null ? getFreeHeight(plan, from, height) : height;
    if (from.wall == null && height > 0 && Double.isNaN(from.freeHeight) && way.size() > 1) {
      fromFreeHeight = Math.max(fromFreeHeight, getClearHeight(plan.level, from.point [0], from.point [1], way.get(1) [0], way.get(1) [1]));
    }
    points.add(from.point);
    if (from.wall != null) {
      if (Math.abs(risers [0] - from.offset) > 0.5) {
        points.add(new double [] {routerEnds [0].x, routerEnds [0].y, from.point [2]});
      }
    } else {
      points.add(new double [] {from.point [0], from.point [1], fromFreeHeight});
      double freeHeight = fromFreeHeight;
      if (way.size() > 1 && Math.abs(freeHeight - height) > 0.5) {
        points.add(new double [] {way.get(1) [0], way.get(1) [1], freeHeight});
      }
    }
    // Along the walls
    double toFreeHeight = to.wall == null ? getFreeHeight(plan, to, height) : height;
    if (to.wall == null && height > 0 && Double.isNaN(to.freeHeight) && way.size() > 1) {
      toFreeHeight = Math.max(toFreeHeight, getClearHeight(plan.level, to.point [0], to.point [1],
          way.get(way.size() - 2) [0], way.get(way.size() - 2) [1]));
    }
    double fall = 0;
    int first = from.wall == null && way.size() > 1 && Math.abs(fromFreeHeight - height) > 0.5 ? 1 : 0;
    int last = to.wall == null && slope == 0 && way.size() > 1 && Math.abs(toFreeHeight - height) > 0.5 ? way.size() - 2 : way.size() - 1;
    for (int i = first; i <= last; i++) {
      if (i > 0) {
        fall += slope * Math.hypot(way.get(i) [0] - way.get(i - 1) [0], way.get(i) [1] - way.get(i - 1) [1]);
      }
      points.add(new double [] {way.get(i) [0], way.get(i) [1], height - fall});
    }
    // To the second end
    if (slope == 0) {
      if (to.wall == null) {
        if (last < way.size() - 1) {
          points.add(new double [] {way.get(last) [0], way.get(last) [1], toFreeHeight});
          points.add(new double [] {to.point [0], to.point [1], toFreeHeight});
        }
        if (!Double.isNaN(to.point [2])) {
          points.add(to.point);
        }
      } else if (!Double.isNaN(to.point [2])) {
        points.add(new double [] {routerEnds [1].x, routerEnds [1].y, to.point [2]});
        if (Math.abs(risers [1] - to.offset) > 0.5) {
          points.add(to.point);
        }
      }
    }
    return points;
  }

  /**
   * Returns the height a run crosses at from a wall to an end out of the walls: over the ceiling
   * above that end for a run that goes high, at the height of the run for one under the floor.
   */
  private double getFreeHeight(RunPlan plan, RunEnd end, double height) {
    if (!Double.isNaN(end.freeHeight)) {
      return end.freeHeight;
    } else if (height <= 0) {
      return height;
    }
    return Math.max(height, getCeilingHeightAt(plan.level, end.point [0], end.point [1], null) + 10);
  }

  /**
   * Returns the way between two ends out of the walls, as two lights of a ceiling: across at
   * <code>height</code> along the direction of the closest wall, then square to it.
   */
  private List<double []> routeAcross(RunPlan plan, RunEnd from, RunEnd to, double height) {
    double dx = 1;
    double dy = 0;
    double closest = Double.MAX_VALUE;
    for (Wall wall : plan.walls) {
      double distance = java.awt.geom.Line2D.ptSegDist(wall.getXStart(), wall.getYStart(), wall.getXEnd(), wall.getYEnd(),
          from.point [0], from.point [1]);
      if (distance < closest) {
        closest = distance;
        dx = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
        dy = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
      }
    }
    double along = (to.point [0] - from.point [0]) * dx + (to.point [1] - from.point [1]) * dy;
    double [][] corners = {{from.point [0] + dx * along, from.point [1] + dy * along},
                           {to.point [0] - dx * along, to.point [1] - dy * along}};
    for (double [] corner : corners) {
      boolean keptOut = false;
      for (int i = 0; i <= 20 && !keptOut; i++) {
        keptOut = plan.inKeepout(from.point [0] + (corner [0] - from.point [0]) * i / 20, from.point [1] + (corner [1] - from.point [1]) * i / 20)
            || plan.inKeepout(corner [0] + (to.point [0] - corner [0]) * i / 20, corner [1] + (to.point [1] - corner [1]) * i / 20);
      }
      if (!keptOut && height > 0) {
        // Over the ceilings it passes, the one of a vaulted room of the level below too
        double clear = Math.max(getClearHeight(plan.level, from.point [0], from.point [1], corner [0], corner [1]),
            getClearHeight(plan.level, corner [0], corner [1], to.point [0], to.point [1]));
        if (clear > height + 60) {
          // Along the walls rather than over a much higher ceiling
          keptOut = true;
        } else if (clear > height) {
          height = clear;
        }
      }
      if (!keptOut) {
        List<double []> points = new ArrayList<double []>();
        points.add(from.point);
        points.add(new double [] {from.point [0], from.point [1], height});
        points.add(new double [] {corner [0], corner [1], height});
        points.add(new double [] {to.point [0], to.point [1], height});
        if (!Double.isNaN(to.point [2])) {
          points.add(to.point);
        }
        return points;
      }
    }
    return null;
  }

  /**
   * Returns the way of a run between two ends: along the walls, across a ceiling between two ends out
   * of the walls, or <code>null</code> if the walls don't join them.
   */
  private List<double []> routeRun(RunPlan plan, RunEnd from, RunEnd to, double height, double slope) {
    plan.travelHeight = height;
    if (from.wall == null && to.wall == null && slope == 0 && height > 0
        && Math.hypot(to.point [0] - from.point [0], to.point [1] - from.point [1]) < 500) {
      double across = Math.max(getFreeHeight(plan, from, height), getFreeHeight(plan, to, height));
      List<double []> points = routeAcross(plan, from, to, across);
      if (points != null) {
        return points;
      }
    }
    List<double []> points = routeAlongWalls(plan, from, to, height, slope);
    if (points != null && plan.fitCeilings && height > 0 && slope == 0) {
      // Just over the ceilings of the rooms on its way, if all of them have a ceiling of their own lower than that
      double lower = getHeightOverCeilings(plan, points, height);
      if (lower < height - 0.5) {
        List<double []> lowerPoints = routeAlongWalls(plan, getEndAt(from, lower), getEndAt(to, lower), lower, slope);
        if (lowerPoints != null) {
          plan.travelHeight = lower;
          return lowerPoints;
        }
      }
    }
    return points;
  }

  private static RunEnd getEndAt(RunEnd end, double height) {
    if (!end.riser) {
      return end;
    }
    RunEnd lower = new RunEnd();
    lower.point = new double [] {end.point [0], end.point [1], height};
    lower.wall = end.wall;
    lower.offset = end.offset;
    lower.freeHeight = end.freeHeight;
    lower.riser = true;
    return lower;
  }

  // ---- Runs, ceilings and roofs ----

  /** A run stays this far under the underside of a roof, in cm. */
  private static final double ROOF_CLEARANCE = 3;
  /** Over a ceiling that follows a roof, a run lies this far above the underside of the roof, between its rafters. */
  private static final double RAFTER_DEPTH = 2;
  /** A run travels this far over the ceiling of a room that has a ceiling height of its own, in cm. */
  private static final double CEILING_CLEARANCE = 5;
  /** What a cm costs along a wall where a run shows under a roof, while an other way is looked for. */
  private static final double AVOIDED_WALL_COST = 12;

  /**
   * A roof a run is checked with.
   */
  private static final class RunRoof {
    final HomePieceOfFurniture  piece;
    final AssistantRoofGeometry geometry;
    final double                elevation;
    /** <code>true</code> for a roof built by auto_roof, full under its top. */
    final boolean               solid;

    RunRoof(HomePieceOfFurniture piece, AssistantRoofGeometry geometry, double elevation, boolean solid) {
      this.piece = piece;
      this.geometry = geometry;
      this.elevation = elevation;
      this.solid = solid;
    }
  }

  /**
   * What covers a point of a level: the top and the underside of the roofs over it, above the floor of the level.
   */
  private static final class RoofCover {
    double               top = Double.NEGATIVE_INFINITY;
    double               underside = Double.NEGATIVE_INFINITY;
    HomePieceOfFurniture piece;
  }

  /**
   * Returns the roofs over a point of the level of a plan, or <code>null</code> if none is: the highest
   * top and the highest underside where roofs overlap, as the lower one is under the other there. A roof
   * that is under the floor of the level, or comes down to it, doesn't count.
   */
  private RoofCover getRoofCover(RunPlan plan, double x, double y) {
    List<RunRoof> roofs = plan.getRoofs();
    if (roofs.isEmpty()) {
      return null;
    }
    double floor = HomeDefects.getElevation(plan.level);
    RoofCover cover = null;
    for (RunRoof roof : roofs) {
      double top = roof.geometry.getHeight(x, y, true);
      if (Double.isNaN(top)) {
        continue;
      }
      top += roof.elevation - floor;
      if (top <= 30) {
        continue;
      }
      double underside = roof.solid ? Double.NaN : roof.geometry.getCeilingHeight(x, y);
      underside = Double.isNaN(underside) ? top - 1 : underside + roof.elevation - floor;
      if (cover == null) {
        cover = new RoofCover();
      }
      if (top > cover.top) {
        cover.top = top;
        cover.piece = roof.piece;
      }
      cover.underside = Math.max(cover.underside, underside);
    }
    return cover;
  }

  /**
   * Returns <code>true</code> if a room of a level above the one of a plan stands over a point, its floor
   * at the top of a roof or above it: that roof is under the upper floor there, not over the run.
   */
  private boolean isUnderUpperFloor(RunPlan plan, double x, double y, double top) {
    double floor = HomeDefects.getElevation(plan.level);
    for (Room room : this.home.getRooms()) {
      Level other = room.getLevel();
      if (other != null && other != plan.level && other.isViewable() && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)
          && HomeDefects.getElevation(other) > floor + 1 && HomeDefects.getElevation(other) + 1 >= floor + top
          && room.containsPoint((float)x, (float)y, 0)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the height of the top of the walls of a plan around a point, or NaN if it's in none.
   */
  private double getWallTopAt(RunPlan plan, double x, double y) {
    return getWallTopAt(plan, x, y, false);
  }

  /**
   * @param underRoof <code>true</code> to leave out the walls that stick out of the roof over them, as they
   *          were never fitted to it: what is in them is under that roof, or out of it
   */
  private double getWallTopAt(RunPlan plan, double x, double y, boolean underRoof) {
    double top = Double.NaN;
    for (Wall wall : plan.walls) {
      if (underRoof && plan.isAboveRoof(wall)) {
        continue;
      }
      double wallLength = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / wallLength;
      double dy = (wall.getYEnd() - wall.getYStart()) / wallLength;
      double along = (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy;
      double aside = Math.abs((x - wall.getXStart()) * dy - (y - wall.getYStart()) * dx);
      if (along >= -wall.getThickness() / 2 && along <= wallLength + wall.getThickness() / 2 && aside <= wall.getThickness() / 2 + 1) {
        double wallTop = getWallTop(wall, along);
        if (!(wallTop <= top)) {
          top = wallTop;
        }
      }
    }
    return top;
  }

  private double getWallTop(Wall wall, double along) {
    double start = wall.getHeight() != null ? wall.getHeight().doubleValue() : this.home.getWallHeight();
    double end = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd().doubleValue() : start;
    return start + (end - start) * Math.max(0, Math.min(1, along / wall.getLength()));
  }

  /**
   * Returns the roofs over a point of the level of a plan that a run <code>height</code> above its floor
   * has to stay under, or <code>null</code> if no roof is over it, if the run is inside a wall that rises
   * higher than it, or under an upper floor.
   */
  private RoofCover getRoofOver(RunPlan plan, double x, double y, double height) {
    RoofCover roofs = getRoofCover(plan, x, y);
    if (roofs == null || height + 30 < roofs.underside) {
      return null;
    }
    // A wall that sticks out of its roof doesn't enclose a run above the roof
    double wallTop = getWallTopAt(plan, x, y, true);
    return wallTop >= height || isUnderUpperFloor(plan, x, y, roofs.top) ? null : roofs;
  }

  /**
   * Returns <code>true</code> if the ceiling over a point of a room, out of the walls, is the underside of
   * the roof or leaves no place under it for a run of that radius, as a ceiling that follows the roof or
   * a flat one near the eaves: a run is laid between the rafters there, as under the roof it would show
   * in the room.
   */
  private boolean isCeilingOnRoof(RunPlan plan, double x, double y, RoofCover roofs, double radius) {
    return getRoomAt(plan.level, x, y) != null && Double.isNaN(getWallTopAt(plan, x, y))
        && getCeilingHeightAt(plan.level, x, y, null) >= roofs.underside - ROOF_CLEARANCE - radius - 1;
  }

  /**
   * Returns <code>true</code> if a point <code>height</code> above the floor of the level of a plan is in
   * the thickness of a roof, where it shows neither in the room under it nor from outside.
   */
  private boolean isInRoof(RunPlan plan, double x, double y, double height) {
    RoofCover roofs = getRoofCover(plan, x, y);
    return roofs != null && height >= roofs.underside - 0.05 && height <= roofs.top;
  }

  /**
   * Returns the height a run along the walls travels at: <code>height</code>, or just over the ceilings of
   * the rooms beside its way if each of them has a ceiling of its own and all are lower than that.
   */
  private double getHeightOverCeilings(RunPlan plan, List<double []> points, double height) {
    double needed = Double.NEGATIVE_INFINITY;
    String [] source = new String [1];
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
      if (flat < 1 || Math.abs(start [2] - height) > 0.5 || Math.abs(end [2] - height) > 0.5) {
        continue;
      }
      double normalX = (end [1] - start [1]) / flat;
      double normalY = -(end [0] - start [0]) / flat;
      int steps = Math.max(1, (int)Math.ceil(flat / 10));
      for (int step = 0; step <= steps; step++) {
        double x = start [0] + (end [0] - start [0]) * step / steps;
        double y = start [1] + (end [1] - start [1]) * step / steps;
        for (double aside : new double [] {0, -12, 12, -24, 24}) {
          double sideX = x + normalX * aside;
          double sideY = y + normalY * aside;
          if (getRoomAt(plan.level, sideX, sideY) == null) {
            continue;
          }
          source [0] = null;
          double ceiling = getCeilingHeightAt(plan.level, sideX, sideY, source);
          if ("the height of the level".equals(source [0])) {
            // As before
            return height;
          }
          needed = Math.max(needed, ceiling + CEILING_CLEARANCE);
        }
      }
    }
    return needed > 0 ? Math.min(height, needed) : height;
  }

  /**
   * Lowers the parts of the way of a run that would come out of a roof, or lie in it: they follow the
   * slope a little under its underside. The two ends of the way stay where they are.
   * @param upperPlan the plan of the level above that the run goes up to, or <code>null</code>
   * @param rise the elevation of that level above the one of the run
   * @param lowered gets the roofs the run was lowered under
   */
  private List<double []> fitUnderRoofs(List<double []> points, RunPlan lowerPlan, RunPlan upperPlan, double rise,
                                        double diameter, List<HomePieceOfFurniture> lowered) {
    if (points.size() < 2 || lowerPlan.getRoofs().isEmpty()) {
      return points;
    }
    double radius = Math.max(0, diameter / 2 - 0.5);
    List<double []> fitted = new ArrayList<double []>();
    boolean changed = false;
    fitted.add(points.get(0));
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      if (Double.isNaN(start [2]) || Double.isNaN(end [2])) {
        fitted.add(end);
        continue;
      }
      RunPlan plan = upperPlan != null && Math.min(start [2], end [2]) >= rise - 30 ? upperPlan : lowerPlan;
      double planRise = plan == upperPlan ? rise : 0;
      double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
      int steps = flat < 1 ? 1 : (int)Math.ceil(flat / 2);
      double [][] samples = new double [steps + 1][];
      boolean segmentChanged = false;
      for (int step = 0; step <= steps; step++) {
        double t = (double)step / steps;
        double x = start [0] + (end [0] - start [0]) * t;
        double y = start [1] + (end [1] - start [1]) * t;
        double z = start [2] + (end [2] - start [2]) * t;
        boolean keptEnd = step == 0 && i == 1 || step == steps && i == points.size() - 1;
        RoofCover roofs = keptEnd ? null : getRoofOver(plan, x, y, z - planRise);
        if (roofs != null) {
          // A little under the roof, or between its rafters over a ceiling that follows it
          double limit = roofs.underside - ROOF_CLEARANCE - radius;
          if (isCeilingOnRoof(plan, x, y, roofs, radius)) {
            // Between the ceiling and the roof while it fits there, between the rafters where it doesn't
            double squeezed = Math.max(limit, getCeilingHeightAt(plan.level, x, y, null) + 1);
            limit = squeezed + radius <= roofs.underside - 0.5 ? squeezed
                : roofs.underside + Math.min(RAFTER_DEPTH, (roofs.top - roofs.underside) / 3);
          }
          if (z - planRise > limit + 0.05) {
            z = Math.floor((limit + planRise) * 10) / 10;
            segmentChanged = true;
            if (lowered != null && !lowered.contains(roofs.piece)) {
              lowered.add(roofs.piece);
            }
          }
        }
        samples [step] = new double [] {x, y, z};
      }
      if (!segmentChanged) {
        fitted.add(end);
        continue;
      }
      changed = true;
      // The points where its slope changes
      double [] last = fitted.get(fitted.size() - 1);
      if (Math.abs(samples [0][2] - last [2]) > 0.05) {
        fitted.add(samples [0]);
        last = samples [0];
      }
      int kept = 0;
      for (int step = 1; step <= steps; step++) {
        if (step == steps) {
          fitted.add(samples [step]);
          break;
        }
        // Kept if the points since the last one kept aren't on the line to the next one
        boolean straight = true;
        for (int k = kept + 1; k <= step && straight; k++) {
          double t = (double)(k - kept) / (step + 1 - kept);
          straight = Math.abs(samples [kept][2] + (samples [step + 1][2] - samples [kept][2]) * t - samples [k][2]) <= 0.15;
        }
        if (!straight) {
          fitted.add(samples [step]);
          kept = step;
        }
      }
    }
    return changed ? fitted : points;
  }

  /**
   * Returns how far a run is out of the roofs over a point of the level of a plan, <code>height</code>
   * above its floor: above their top, or in the upper half of their thickness, as a cable laid between
   * the rafters just above the underside is where it may be. 0 if it isn't.
   */
  private double getRoofExcess(RunPlan plan, double x, double y, double height, double radius) {
    RoofCover roofs = getRoofOver(plan, x, y, height);
    if (roofs == null) {
      return 0;
    }
    double allowed = Math.min(roofs.top + 0.5, roofs.underside + Math.max(ROOF_CLEARANCE, (roofs.top - roofs.underside) / 2));
    return Math.max(0, height + radius - allowed);
  }

  /**
   * Returns what is wrong with a run that comes out of a roof, or lies in its thickness.
   */
  private List<String> getRoofProblems(HomePieceOfFurniture piece, List<double []> points, RunPlan lowerPlan, RunPlan upperPlan,
                                       double rise) {
    List<String> problems = new ArrayList<String>();
    if (points.size() < 2 || lowerPlan.getRoofs().isEmpty()) {
      return problems;
    }
    Map<?, ?> run = getRun(piece);
    String system = run != null ? String.valueOf(run.get("system")) : "";
    double radius = 0;
    try {
      radius = Math.max(0, ((Double)getRunStyle(system, run != null && run.get("size") != null ? String.valueOf(run.get("size")) : null,
          null) [1]).doubleValue() / 2 - 0.5);
    } catch (RuntimeException ex) {
      // A run of an unknown system: its axis
    }
    // For each roof: {above its top, above its underside, first point, last point, length}
    Map<HomePieceOfFurniture, double []> roofs = new LinkedHashMap<HomePieceOfFurniture, double []>();
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      double length = Math.sqrt(Math.pow(end [0] - start [0], 2) + Math.pow(end [1] - start [1], 2) + Math.pow(end [2] - start [2], 2));
      double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
      if (length < 1 || (system.equals("plumbing.dwv") || system.startsWith("hvac")) && flat * 3 < Math.abs(end [2] - start [2])) {
        // A vent or the flue of an appliance goes out through the roof
        continue;
      }
      RunPlan plan = upperPlan != null && Math.min(start [2], end [2]) >= rise - 30 ? upperPlan : lowerPlan;
      double planRise = plan == upperPlan ? rise : 0;
      int steps = Math.max(1, (int)Math.ceil(length / 5));
      for (int step = 0; step < steps; step++) {
        double t = (step + 0.5) / steps;
        double x = start [0] + (end [0] - start [0]) * t;
        double y = start [1] + (end [1] - start [1]) * t;
        double z = start [2] + (end [2] - start [2]) * t - planRise;
        RoofCover cover = getRoofExcess(plan, x, y, z, radius) > 0 ? getRoofCover(plan, x, y) : null;
        if (cover != null) {
          // From the first of its points that is out to the last one, or the ends of the part if they are under the roof
          boolean startOut = getRoofExcess(plan, start [0], start [1], start [2] - planRise, radius) > 0;
          boolean endOut = getRoofExcess(plan, end [0], end [1], end [2] - planRise, radius) > 0;
          int first = startOut || !endOut ? i : i + 1;
          int last = endOut || !startOut ? i + 1 : i;
          double [] found = roofs.get(cover.piece);
          if (found == null) {
            found = new double [] {0, 0, first, last, 0};
            roofs.put(cover.piece, found);
          }
          found [0] = Math.max(found [0], z + radius - cover.top);
          found [1] = Math.max(found [1], z + radius - cover.underside);
          found [3] = Math.max(found [3], last);
          found [4] += length / steps;
        }
      }
    }
    for (Map.Entry<HomePieceOfFurniture, double []> entry : roofs.entrySet()) {
      double [] found = entry.getValue();
      if (found [4] >= 5) {
        problems.add("[run_through_roof] " + describe(piece) + (found [0] > 0.5
                ? " is " + format(Math.round(found [0] * 10) / 10.) + " cm above the top of the roof " + describe(entry.getKey())
                : " lies inside the roof " + describe(entry.getKey()) + ", up to " + format(Math.round(found [1] * 10) / 10.)
                    + " cm above its underside,")
            + (found [2] == found [3] ? " at point " + (int)found [2] : " from point " + (int)found [2] + " to point " + (int)found [3]));
      }
    }
    return problems;
  }

  /**
   * Returns the length of a way that shows: across a door or a window, in a room out of the walls and
   * under its ceiling and, if <code>roofs</code> is <code>true</code>, out of a roof - what check_systems
   * tells as run_through_opening, run_in_room and run_through_roof.
   * @param walls if not <code>null</code>, gets the walls where the way shows, or that it leaves or joins where it shows
   */
  private double getShownLength(List<double []> points, RunPlan lowerPlan, RunPlan upperPlan, double rise, double radius,
                                boolean roofs, Set<Wall> walls, boolean [] kinds) {
    double shown = 0;
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      if (Double.isNaN(start [2]) || Double.isNaN(end [2])) {
        continue;
      }
      double length = Math.sqrt(Math.pow(end [0] - start [0], 2) + Math.pow(end [1] - start [1], 2) + Math.pow(end [2] - start [2], 2));
      if (length < 1) {
        continue;
      }
      RunPlan plan = upperPlan != null && Math.min(start [2], end [2]) >= rise - 30 ? upperPlan : lowerPlan;
      double planRise = plan == upperPlan ? rise : 0;
      int steps = Math.max(1, (int)Math.ceil(length / 5));
      double partShown = 0;
      for (int step = 0; step < steps; step++) {
        double t = (step + 0.5) / steps;
        double x = start [0] + (end [0] - start [0]) * t;
        double y = start [1] + (end [1] - start [1]) * t;
        double z = start [2] + (end [2] - start [2]) * t - planRise;
        boolean inWall = false;
        boolean bad = false;
        for (Wall wall : plan.walls) {
          double [] place = getPlaceIn(wall, x, y);
          if (place == null) {
            continue;
          }
          inWall = true;
          for (HomeQuantities.Opening opening : plan.quantities.get(wall).openings) {
            if (!Double.isNaN(opening.start) && place [0] > opening.start + 1 && place [0] < opening.end - 1
                && z > opening.bottom + 1 && z < opening.top - 1) {
              bad = true;
              if (walls != null) {
                walls.add(wall);
              }
              if (kinds != null) {
                kinds [0] = true;
              }
            }
          }
        }
        if (!bad && !inWall && z > 1) {
          for (Room room : plan.rooms) {
            if (room.containsPoint((float)x, (float)y, 0) && !HomeCeilingGaps.isCeilingOnly(room)) {
              bad = z < getCeilingHeightAt(plan.level, x, y, null) - 1
                  && z + planRise < (upperPlan != null && plan == lowerPlan ? rise - 30 : Double.MAX_VALUE)
                  && !isInRoof(plan, x, y, z);
              if (bad && kinds != null) {
                kinds [1] = true;
              }
              break;
            }
          }
        }
        if (!bad && roofs && getRoofExcess(plan, x, y, z, radius) > 0) {
          bad = true;
          if (kinds != null) {
            kinds [2] = true;
          }
        }
        if (bad) {
          partShown += length / steps;
        }
      }
      if (partShown > 0) {
        shown += partShown;
        if (walls != null) {
          // The walls of its part that shows, the ones it leaves or joins
          for (Wall wall : plan.walls) {
            if (getPlaceIn(wall, start [0], start [1]) != null || getPlaceIn(wall, end [0], end [1]) != null) {
              walls.add(wall);
            }
          }
        }
      }
    }
    return shown;
  }

  /**
   * Returns {the distance from the start of a wall, the distance from its middle line} of a point that
   * is in the wall, or <code>null</code> if it's out of it.
   */
  private static double [] getPlaceIn(Wall wall, double x, double y) {
    double wallLength = wall.getLength();
    double dx = (wall.getXEnd() - wall.getXStart()) / wallLength;
    double dy = (wall.getYEnd() - wall.getYStart()) / wallLength;
    double along = (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy;
    double aside = Math.abs((x - wall.getXStart()) * dy - (y - wall.getYStart()) * dx);
    return along < -wall.getThickness() / 2 || along > wallLength + wall.getThickness() / 2 || aside > wall.getThickness() / 2 + 1
        ? null : new double [] {along, aside};
  }

  /**
   * Returns what is wrong with the way of a run: the doors and the windows it crosses, the rooms it
   * shows in, and its parts that follow no wall.
   */
  private List<String> getRunProblems(HomePieceOfFurniture piece, List<double []> points, RunPlan plan) {
    return getRunProblems(piece, points, plan, null, 0);
  }

  /**
   * @param upperPlan the plan of the level above that the run goes up to, or <code>null</code>
   * @param rise the elevation of that level above the one of the run
   */
  private List<String> getRunProblems(HomePieceOfFurniture piece, List<double []> points, RunPlan lowerPlan, RunPlan upperPlan,
                                      double rise) {
    List<String> problems = new ArrayList<String>();
    Map<?, ?> run = getRun(piece);
    String system = run != null ? String.valueOf(run.get("system")) : "";
    // Where a run crosses freely: ducts and cables in an attic, drains under the lowest floor
    boolean atticRun = system.startsWith("hvac") || system.startsWith("electrical");
    boolean drain = system.equals("plumbing.dwv");
    Map<Room, Boolean> outdoorRooms = new java.util.IdentityHashMap<Room, Boolean>();
    List<String> openings = new ArrayList<String>();
    Map<Room, Double> shown = new LinkedHashMap<Room, Double>();
    double diagonal = 0;
    for (int i = 1; i < points.size(); i++) {
      double [] start = points.get(i - 1);
      double [] end = points.get(i);
      double length = Math.sqrt(Math.pow(end [0] - start [0], 2) + Math.pow(end [1] - start [1], 2) + Math.pow(end [2] - start [2], 2));
      double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
      if (length < 1) {
        continue;
      }
      RunPlan plan = upperPlan != null && Math.min(start [2], end [2]) >= rise - 30 ? upperPlan : lowerPlan;
      double planRise = plan == upperPlan ? rise : 0;
      double middleX = (start [0] + end [0]) / 2;
      double middleY = (start [1] + end [1]) / 2;
      // Under a floor with no room of the house below it at that place: outdoor rooms, the ground and the levels
      // beside it don't count. Over the ceilings with no room of the house above: an attic
      boolean free = drain && plan == lowerPlan && Math.max(start [2], end [2]) < 0
              && !isIndoorRoomBeside(plan.level, middleX, middleY, false, outdoorRooms)
          || atticRun && !isIndoorRoomBeside(plan.level, middleX, middleY, true, outdoorRooms)
              && Math.min(start [2], end [2]) - planRise >= getClearHeight(plan.level, start [0], start [1], end [0], end [1]) - 11;
      if (flat > 40 && flat > 3 * Math.abs(end [2] - start [2]) && !free) {
        // Along a wall, or square to one
        boolean aligned = false;
        for (Wall wall : plan.walls) {
          double cross = Math.abs(((end [0] - start [0]) * (wall.getYEnd() - wall.getYStart())
              - (end [1] - start [1]) * (wall.getXEnd() - wall.getXStart())) / (flat * wall.getLength()));
          if (cross < 0.06 || cross > 0.998) {
            aligned = true;
            break;
          }
        }
        if (!aligned && !plan.walls.isEmpty()) {
          diagonal += flat;
        }
      }
      int steps = Math.max(1, (int)Math.ceil(length / 5));
      for (int step = 0; step < steps; step++) {
        double t = (step + 0.5) / steps;
        double x = start [0] + (end [0] - start [0]) * t;
        double y = start [1] + (end [1] - start [1]) * t;
        double z = start [2] + (end [2] - start [2]) * t - planRise;
        boolean inWall = false;
        for (Wall wall : plan.walls) {
          double wallLength = wall.getLength();
          double dx = (wall.getXEnd() - wall.getXStart()) / wallLength;
          double dy = (wall.getYEnd() - wall.getYStart()) / wallLength;
          double along = (x - wall.getXStart()) * dx + (y - wall.getYStart()) * dy;
          double aside = Math.abs((x - wall.getXStart()) * dy - (y - wall.getYStart()) * dx);
          if (along < -wall.getThickness() / 2 || along > wallLength + wall.getThickness() / 2 || aside > wall.getThickness() / 2 + 1) {
            continue;
          }
          inWall = true;
          for (HomeQuantities.Opening opening : plan.quantities.get(wall).openings) {
            if (!Double.isNaN(opening.start) && along > opening.start + 1 && along < opening.end - 1
                && z > opening.bottom + 1 && z < opening.top - 1 && !openings.contains(describe(opening.piece))) {
              openings.add(describe(opening.piece));
            }
          }
        }
        if (!inWall && z > 1) {
          for (Room room : plan.rooms) {
            if (room.containsPoint((float)x, (float)y, 0) && !HomeCeilingGaps.isCeilingOnly(room)) {
              if (z < getCeilingHeightAt(plan.level, x, y, null) - 1 && z + planRise < (upperPlan != null && plan == lowerPlan ? rise - 30 : Double.MAX_VALUE)
                  && !isInRoof(plan, x, y, z)) {
                shown.put(room, Double.valueOf((shown.get(room) != null ? shown.get(room).doubleValue() : 0) + length / steps));
              }
              break;
            }
          }
        }
      }
    }
    if (!openings.isEmpty()) {
      problems.add("[run_through_opening] " + describe(piece) + " crosses the opening of " + join(openings, ", "));
    }
    for (Map.Entry<Room, Double> entry : shown.entrySet()) {
      if (entry.getValue().doubleValue() >= 15) {
        problems.add("[run_in_room] " + describe(piece) + " shows in " + getId(entry.getKey()) + " \"" + getRoomName(entry.getKey())
            + "\" along " + format(Math.round(entry.getValue().doubleValue())) + " cm, out of the walls and under the ceiling");
      }
    }
    if (diagonal >= 40) {
      problems.add("[run_diagonal] " + describe(piece) + " runs " + format(Math.round(diagonal))
          + " cm neither along a wall nor square to one");
    }
    // Under the ceiling of a room of the level below
    Level below = getLevelBelow(lowerPlan.level);
    if (below != null) {
      double hung = 0;
      double deepest = 0;
      Room hungRoom = null;
      for (int i = 1; i < points.size(); i++) {
        double [] start = points.get(i - 1);
        double [] end = points.get(i);
        double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
        if (flat < 5 || flat < Math.abs(end [2] - start [2])) {
          continue;
        }
        int steps = Math.max(1, (int)Math.ceil(flat / 5));
        for (int step = 0; step < steps; step++) {
          double t = (step + 0.5) / steps;
          double x = start [0] + (end [0] - start [0]) * t;
          double y = start [1] + (end [1] - start [1]) * t;
          double z = start [2] + (end [2] - start [2]) * t;
          if (z >= 0) {
            continue;
          }
          Room room = getRoomAt(below, x, y);
          if (room != null) {
            double ceiling = HomeDefects.getElevation(below) + getCeilingHeightAt(below, x, y, null) - HomeDefects.getElevation(lowerPlan.level);
            if (z < ceiling - 1 && z > ceiling - 60) {
              hung += flat / steps;
              if (ceiling - z > deepest) {
                deepest = ceiling - z;
                hungRoom = room;
              }
            }
          }
        }
      }
      if (hung >= 15 && hungRoom != null) {
        problems.add("[run_below_ceiling] " + describe(piece) + " hangs " + format(Math.round(deepest * 10) / 10.) + " cm under the ceiling of "
            + getId(hungRoom) + " \"" + getRoomName(hungRoom) + "\" of the level below along " + format(Math.round(hung))
            + " cm: the floor is too thin for it there");
      }
    }
    problems.addAll(getRoofProblems(piece, points, lowerPlan, upperPlan, rise));
    return problems;
  }

  /**
   * Returns what check_systems tells about a run: an end away from its device ([run_detached]), then what
   * {@link #getRunProblems(HomePieceOfFurniture, List, RunPlan, RunPlan, double) getRunProblems} finds on its level
   * and on the level above that it goes up to. All of them are warnings, except [run_diagonal], an information.
   * A circuit that is routed again compares its cables with this too, so the two can't disagree.
   * @param plans the plans of the levels, completed with the ones that miss
   */
  private List<String> getRunCheck(HomePieceOfFurniture piece, Map<Level, RunPlan> plans) {
    List<String> problems = new ArrayList<String>();
    Map<?, ?> run = getRun(piece);
    if (run == null) {
      return problems;
    }
    RunPlan plan = plans.get(piece.getLevel());
    if (plan == null) {
      plan = new RunPlan(piece.getLevel(), null, null, false);
      plans.put(piece.getLevel(), plan);
    }
    // A run whose device moved away from its end
    List<double []> runPoints = getRunPoints(run);
    String [] endKeys = {"from", "to"};
    for (int i = 0; i < 2 && runPoints.size() >= 2; i++) {
      if (run.get(endKeys [i]) != null) {
        HomePieceOfFurniture device = findPieceById(String.valueOf(run.get(endKeys [i])));
        double [] end = runPoints.get(i == 0 ? 0 : runPoints.size() - 1);
        if (device == null) {
          problems.add("[run_detached] " + describe(piece) + " " + (i == 0 ? "starts" : "ends")
              + " at a device that is gone: delete it or route it again");
        } else {
          double [] anchor = getAnchor(device, String.valueOf(run.get("system")));
          double distance = Math.hypot(anchor [0] - end [0], anchor [1] - end [1]);
          if (distance > 30) {
            problems.add("[run_detached] " + describe(piece) + " " + (i == 0 ? "starts " : "ends ") + format(Math.round(distance))
                + " cm from " + describe(device) + ", which moved: "
                + (Boolean.TRUE.equals(run.get("fixed")) ? "it was edited by hand and stays where it is - {\"action\":\"reroute\",\"ids\":[\""
                        + getId(piece) + "\"]} routes it again to the device, modify_run with \"move_point\" moves its end"
                    : "assumed".equals(run.get("status")) ? "route it again (reroute with its id, route_circuit, or add_run after deleting it)"
                    : "it is as built - draw it again with add_run and \"points\" if the device really moved, or reroute it"));
          }
        }
      }
    }
    // The level above that a run goes up to, where its upper part is in the walls of that level
    RunPlan upperPlan = null;
    double rise = 0;
    for (int i = 0; i < 2; i++) {
      HomePieceOfFurniture device = run.get(endKeys [i]) != null ? findPieceById(String.valueOf(run.get(endKeys [i]))) : null;
      if (device != null && device.getLevel() != null && piece.getLevel() != null && device.getLevel() != piece.getLevel()
          && HomeDefects.getElevation(device.getLevel()) > HomeDefects.getElevation(piece.getLevel()) + 1) {
        upperPlan = plans.get(device.getLevel());
        if (upperPlan == null) {
          upperPlan = new RunPlan(device.getLevel(), null, null, false);
          plans.put(device.getLevel(), upperPlan);
        }
        rise = HomeDefects.getElevation(device.getLevel()) - HomeDefects.getElevation(piece.getLevel());
      }
    }
    problems.addAll(getPathProblems(piece, run, runPoints));
    problems.addAll(getRunProblems(piece, runPoints, plan, upperPlan, rise));
    return problems;
  }

  /**
   * Returns what check_systems would tell about a run.
   */
  List<String> getRunCheck(HomePieceOfFurniture piece) {
    return getRunCheck(piece, new HashMap<Level, RunPlan>());
  }

  static List<double []> getRunPoints(Map<?, ?> run) {
    List<double []> points = new ArrayList<double []>();
    if (run != null && run.get("points") instanceof List) {
      for (Object value : (List<?>)run.get("points")) {
        if (value instanceof List && ((List<?>)value).size() >= 3 && ((List<?>)value).get(0) instanceof Number
            && ((List<?>)value).get(1) instanceof Number && ((List<?>)value).get(2) instanceof Number) {
          List<?> point = (List<?>)value;
          points.add(new double [] {((Number)point.get(0)).doubleValue(), ((Number)point.get(1)).doubleValue(),
                                    ((Number)point.get(2)).doubleValue()});
        }
      }
    }
    return points;
  }

  private static String getStrategy(AssistantCommand command) throws IOException {
    String strategy = command.getString("strategy") != null ? command.getString("strategy").trim().toLowerCase(Locale.ENGLISH) : "walls";
    if (!strategy.equals("walls") && !strategy.equals("direct")) {
      throw new IOException("\"strategy\" is walls (in the walls and along them, beside the doors and the windows) or direct "
          + "(up or down in the wall, then straight across along x and y)");
    }
    return strategy;
  }

  private static final List<String> ADD_RUN_KEYS = Arrays.asList("action", "from", "to", "system", "size", "via", "circuit", "status",
      "temperature", "temp", "points", "height", "slope", "above", "keepout", "strategy", "level", "from_level", "to_level",
      "riser", "outside");
  /** A pipe, a cable or a duct farther than this from the rooms and the walls of its level is told. */
  private static final double OUTSIDE_REACH = 30;

  /**
   * What routing a run between two ends gives.
   */
  private static final class RunRoute {
    List<double []> points;
    /** The level the run is drawn on: the lower one of its ends. */
    Level           level;
    RunPlan         plan;
    RunPlan         upperPlan;
    double          rise;
    double          height;
    boolean         alongWalls = true;
    String          way;
    List<String>    remarks = new ArrayList<String>();
  }

  /**
   * Returns the level with rooms right under a level, or <code>null</code>.
   */
  private Level getLevelBelow(Level level) {
    return getLevelBeside(level, false);
  }

  private Level getLevelBeside(Level level, boolean above) {
    Level found = null;
    if (level != null) {
      for (Room room : this.home.getRooms()) {
        Level other = room.getLevel();
        if (other != null && other != level && other.isViewable() && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)
            && (above ? other.getElevation() > level.getElevation() + 1 : other.getElevation() < level.getElevation() - 1)
            && (found == null || (above ? other.getElevation() < found.getElevation() : other.getElevation() > found.getElevation()))) {
          found = other;
        }
      }
    }
    return found;
  }

  /**
   * Returns <code>true</code> if a room of the house of a level above (or below) a level covers a point:
   * a patio, a planting bed or an other outdoor room doesn't count.
   */
  private boolean isIndoorRoomBeside(Level level, double x, double y, boolean above, Map<Room, Boolean> outdoorRooms) {
    double elevation = HomeDefects.getElevation(level);
    for (Room room : this.home.getRooms()) {
      Level other = room.getLevel();
      if (other != null && other != level && other.isViewable() && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)
          && (above ? HomeDefects.getElevation(other) > elevation + 1 : HomeDefects.getElevation(other) < elevation - 1)
          && room.containsPoint((float)x, (float)y, 0)) {
        Boolean outdoor = outdoorRooms.get(room);
        if (outdoor == null) {
          outdoor = Boolean.valueOf(HomeDefects.isOutdoorRoom(this.home, room));
          outdoorRooms.put(room, outdoor);
        }
        if (!outdoor.booleanValue()) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Returns the depth of the floor of a level a run can lie in at a point: the thickness of the floor,
   * or the gap down to the ceiling of the room below if it's deeper; infinite on the lowest level,
   * over a crawlspace or the ground.
   */
  double getFloorCavity(Level level, double x, double y) {
    Level below = getLevelBelow(level);
    if (below == null) {
      return Double.POSITIVE_INFINITY;
    }
    double cavity = level.getFloorThickness();
    Room room = getRoomAt(below, x, y);
    if (room != null) {
      double gap = level.getElevation() - (HomeDefects.getElevation(below) + getCeilingHeightAt(below, x, y, null));
      if (gap > cavity) {
        cavity = gap;
      }
    }
    return Math.max(2, cavity);
  }

  /**
   * Returns the height above the floor of a level that clears the ceilings between two points, the ones
   * of its rooms and the ones of the rooms of the levels below that rise higher, as a vaulted room.
   */
  private double getClearHeight(Level level, double x1, double y1, double x2, double y2) {
    double clear = Double.NEGATIVE_INFINITY;
    double floor = HomeDefects.getElevation(level);
    int steps = Math.max(1, (int)(Math.hypot(x2 - x1, y2 - y1) / 10));
    List<Room> lowerRooms = new ArrayList<Room>();
    for (Room room : this.home.getRooms()) {
      Level other = room.getLevel();
      if (other != null && other != level && other.isViewable() && room.getPointCount() >= 3 && !HomeCeilingGaps.isCeilingOnly(room)
          && HomeDefects.getElevation(other) < floor - 1) {
        lowerRooms.add(room);
      }
    }
    for (int i = 0; i <= steps; i++) {
      double x = x1 + (x2 - x1) * i / steps;
      double y = y1 + (y2 - y1) * i / steps;
      if (getRoomAt(level, x, y) != null) {
        clear = Math.max(clear, getCeilingHeightAt(level, x, y, null) + 10);
      }
      for (Room room : lowerRooms) {
        if (room.containsPoint((float)x, (float)y, 0)) {
          double ceiling = HomeDefects.getElevation(room.getLevel()) + getCeilingHeightAt(room.getLevel(), x, y, null) - floor;
          if (ceiling > 0) {
            clear = Math.max(clear, ceiling + 10);
          }
        }
      }
    }
    return clear;
  }

  private RunPlan getPlan(Map<Level, RunPlan> plans, AssistantCommand command, Level level, boolean conditioned) throws IOException {
    RunPlan plan = plans.get(level);
    if (plan == null) {
      List<Room> keptRooms = new ArrayList<Room>();
      plan = new RunPlan(level, getKeepout(command, level, keptRooms), keptRooms, conditioned);
      plans.put(level, plan);
    }
    return plan;
  }

  /**
   * Returns the place where a run goes from a level to the one above: a point of a wall of the lower
   * level under a wall of the upper one, the one that makes the run the shortest, the one the closest to
   * the point of <code>riser</code>, or one of the wall it names.
   * @return {wall of the lower level, distance from its start, wall of the upper level, distance from its start}, or <code>null</code>
   */
  private Object [] findRiser(AssistantCommand command, Level lower, Level upper, double [] a, double [] b) throws IOException {
    Object forced = command.getParameters().get("riser");
    double [] forcedPoint = null;
    Wall forcedWall = null;
    if (forced instanceof List && ((List<?>)forced).size() >= 2 && ((List<?>)forced).get(0) instanceof Number
        && ((List<?>)forced).get(1) instanceof Number) {
      forcedPoint = new double [] {((Number)((List<?>)forced).get(0)).doubleValue(), ((Number)((List<?>)forced).get(1)).doubleValue()};
    } else if (forced != null) {
      HomeObject item = HomeItemIds.find(this.home, forced.toString().trim());
      if (!(item instanceof Wall)) {
        throw new IOException("\"riser\" is the point [x,y] or the wall \"W#\" where the run goes from a level to the other");
      }
      forcedWall = (Wall)item;
    }
    Object [] best = null;
    double bestCost = Double.MAX_VALUE;
    for (Wall low : this.home.getWalls()) {
      if (low.getLevel() != lower || !HomeQuantities.isStraight(low) || low.getLength() < 10) {
        continue;
      }
      double length = low.getLength();
      double dx = (low.getXEnd() - low.getXStart()) / length;
      double dy = (low.getYEnd() - low.getYStart()) / length;
      for (Wall high : this.home.getWalls()) {
        if (high.getLevel() != upper || !HomeQuantities.isStraight(high) || high.getLength() < 10
            || forcedWall != null && forcedWall != low && forcedWall != high) {
          continue;
        }
        double highLength = high.getLength();
        double cross = Math.abs(dx * (high.getYEnd() - high.getYStart()) - dy * (high.getXEnd() - high.getXStart())) / highLength;
        double aside = Math.abs((high.getXStart() - low.getXStart()) * dy - (high.getYStart() - low.getYStart()) * dx);
        double asideEnd = Math.abs((high.getXEnd() - low.getXStart()) * dy - (high.getYEnd() - low.getYStart()) * dx);
        double reach = (low.getThickness() + high.getThickness()) / 2 - 2;
        if (cross > 0.05 || aside > reach || asideEnd > reach) {
          continue;
        }
        double start = (high.getXStart() - low.getXStart()) * dx + (high.getYStart() - low.getYStart()) * dy;
        double end = (high.getXEnd() - low.getXStart()) * dx + (high.getYEnd() - low.getYStart()) * dy;
        double from = Math.max(5, Math.min(start, end) + 5);
        double to = Math.min(length - 5, Math.max(start, end) - 5);
        if (to < from) {
          continue;
        }
        // The points of the overlap the closest to the ends, and its middle
        double [] candidates = {(a [0] - low.getXStart()) * dx + (a [1] - low.getYStart()) * dy,
                                (b [0] - low.getXStart()) * dx + (b [1] - low.getYStart()) * dy, (from + to) / 2,
                                forcedPoint != null ? (forcedPoint [0] - low.getXStart()) * dx + (forcedPoint [1] - low.getYStart()) * dy : (from + to) / 2};
        for (double candidate : candidates) {
          double offset = Math.max(from, Math.min(to, candidate));
          double x = low.getXStart() + dx * offset;
          double y = low.getYStart() + dy * offset;
          double cost = forcedPoint != null ? Math.hypot(x - forcedPoint [0], y - forcedPoint [1])
              : Math.abs(x - a [0]) + Math.abs(y - a [1]) + Math.abs(x - b [0]) + Math.abs(y - b [1]);
          if (cost < bestCost) {
            double highOffset = ((x - high.getXStart()) * (high.getXEnd() - high.getXStart())
                + (y - high.getYStart()) * (high.getYEnd() - high.getYStart())) / highLength;
            bestCost = cost;
            best = new Object [] {low, Double.valueOf(offset), high, Double.valueOf(Math.max(0, Math.min(highLength, highOffset)))};
          }
        }
      }
    }
    if (forced != null && (best == null || forcedPoint != null && bestCost > 100)) {
      throw new IOException("\"riser\": no wall of the level " + upper.getName() + " stands over a wall of the level "
          + lower.getName() + (forcedPoint != null ? " at less than 1 m from that point" : " along the wall " + forced)
          + (best != null ? "; the closest place where two walls line up is (" + format(((Wall)best [0]).getXStart()
              + (((Wall)best [0]).getXEnd() - ((Wall)best [0]).getXStart()) * ((Double)best [1]).doubleValue() / ((Wall)best [0]).getLength())
              + ", " + format(((Wall)best [0]).getYStart() + (((Wall)best [0]).getYEnd() - ((Wall)best [0]).getYStart())
                  * ((Double)best [1]).doubleValue() / ((Wall)best [0]).getLength()) + ")" : ""));
    }
    return best;
  }

  /**
   * Returns the lowest height of the points of a way.
   */
  private static double getLowest(List<double []> points) {
    double lowest = Double.MAX_VALUE;
    for (double [] point : points) {
      if (!Double.isNaN(point [2])) {
        lowest = Math.min(lowest, point [2]);
      }
    }
    return lowest;
  }

  /**
   * Routes a leg of a run on a level, along its walls or straight across.
   * @param route gets what is told about it
   */
  private List<double []> routeLeg(RunPlan plan, boolean walls, RunEnd from, RunEnd to, double height, double slope,
                                   double cavity, double diameter, RunRoute route) {
    List<double []> points = walls ? routeRun(plan, from, to, height, slope) : null;
    boolean along = points != null;
    if (points == null) {
      points = route(from.point, to.point, height, slope);
    }
    if (slope > 0 && !Double.isInfinite(cavity)) {
      // A drain inside a floor: its fall has to fit over the ceiling below
      double fall = height - getLowest(points);
      double available = height - diameter / 2 + cavity - 0.5;
      if (fall > available + 0.05) {
        double fitted = Math.max(1E-6, slope * Math.max(0, available) / fall);
        List<double []> fittedPoints = walls && along ? routeRun(plan, from, to, height, fitted) : null;
        points = fittedPoints != null ? fittedPoints : route(from.point, to.point, height, fitted);
        route.remarks.add("[drain_fall] the drain needs " + format(fall) + " cm of fall at " + format(slope * 100)
            + " cm per meter, and the floor of " + format(cavity) + " cm leaves " + format(Math.max(0, available))
            + " cm under a pipe of " + format(diameter) + " cm: it is laid at " + format(fitted * 100)
            + " cm per meter to stay in the floor - deepen the floor, shorten the drain, bring a stack closer or add a soffit under it");
      }
    }
    route.alongWalls &= along || !walls;
    return points;
  }

  /**
   * Returns the height a run travels at on a level.
   */
  private double getTravelHeight(AssistantCommand command, Level level, boolean high, double [] place, int index, int count,
                                 boolean drain, double diameter) {
    if (high) {
      return command.getDouble("height", getCeilingHeightAt(level, place [0], place [1], null) + 10) - index * 5;
    }
    double cavity = getFloorCavity(level, place [0], place [1]);
    if (command.has("height")) {
      return command.getDouble("height", -15) - index * 5;
    } else if (Double.isInfinite(cavity)) {
      return -15 - index * 5;
    } else if (drain) {
      // Under the floor boards, with what is left for its fall
      return -Math.min(cavity / 2, diameter / 2 + 0.5);
    }
    return -cavity * (index + 1) / (count + 1);
  }

  /**
   * Routes a run between two ends, on a level or from a level to an other one.
   */
  private RunRoute routeEnds(AssistantCommand command, String system, boolean high, boolean walls, Level fromLevel, RunEnd from,
                             Level toLevel, RunEnd to, int index, int count, double slope, double diameter,
                             Map<Level, RunPlan> plans) throws IOException {
    RunRoute route = new RunRoute();
    boolean conditioned = system.startsWith("plumbing");
    boolean drain = "plumbing.dwv".equals(system);
    if (fromLevel == toLevel || fromLevel == null || toLevel == null
        || Math.abs(fromLevel.getElevation() - toLevel.getElevation()) < 1) {
      Level level = fromLevel;
      route.level = level;
      route.plan = getPlan(plans, command, level, conditioned);
      double cavity = high ? Double.POSITIVE_INFINITY : getFloorCavity(level, from.point [0], from.point [1]);
      double height = getTravelHeight(command, level, high, from.point, index, count, drain, diameter);
      route.height = height;
      if (system.startsWith("hvac") && high && getLevelBeside(level, true) == null && command.getString("strategy") == null) {
        // A duct in an attic: straight from its start to over its end, as flex is laid
        List<double []> points = new ArrayList<double []>();
        points.add(from.point);
        double clear = Math.max(height, getClearHeight(level, from.point [0], from.point [1], to.point [0], to.point [1]));
        if (from.wall != null || from.point [2] < clear - 1) {
          points.add(new double [] {from.point [0], from.point [1], clear});
        }
        double startHeight = points.get(points.size() - 1) [2];
        double length = Math.hypot(to.point [0] - from.point [0], to.point [1] - from.point [1]);
        if (length > 150) {
          // It sags a little between its hangers
          points.add(new double [] {(from.point [0] + to.point [0]) / 2, (from.point [1] + to.point [1]) / 2,
              Math.max(clear, (startHeight + clear) / 2 - Math.min(8, 0.03 * length))});
        }
        points.add(new double [] {to.point [0], to.point [1], clear});
        if (!Double.isNaN(to.point [2])) {
          points.add(to.point);
        }
        route.points = points;
        route.height = clear;
        route.way = "straight across the attic, " + format(clear) + " cm above the floor, over the ceiling, as a flex duct is "
            + "laid (\"strategy\":\"walls\" makes it follow the walls)";
        return route;
      }
      route.plan.fitCeilings = high && !command.has("height");
      try {
        route.points = routeLeg(route.plan, walls, from, to, height, slope, cavity, diameter, route);
      } finally {
        route.plan.fitCeilings = false;
      }
      if (high && walls && route.alongWalls && !Double.isNaN(route.plan.travelHeight) && route.plan.travelHeight < height) {
        // Just over the ceilings of the rooms on its way
        height = route.plan.travelHeight;
        route.height = height;
      }
      route.way = (high ? "up in the wall, " + (route.alongWalls && walls ? "along the walls " : "across ") + format(height) + " cm above the floor, over the ceiling"
          : "down in the wall, " + (route.alongWalls && walls ? "along the walls " : "across ") + format(-height) + " cm under the floor"
              + (Double.isInfinite(cavity) ? "" : ", inside the floor of " + format(cavity) + " cm over the level below"))
          + (slope > 0 ? ", falling " + format(slope * 100) + " cm per meter" : "")
          + (walls && !route.alongWalls ? " (the walls don't join its two ends" + (route.plan.keepout != null ? " out of the area to keep out of" : "")
              + ": it goes straight across, along x then y)" : "");
      return route;
    }
    // From a level to an other one, in a wall that stands on both
    boolean up = fromLevel.getElevation() < toLevel.getElevation();
    Level lower = up ? fromLevel : toLevel;
    Level upper = up ? toLevel : fromLevel;
    RunEnd lowerEnd = up ? from : to;
    RunEnd upperEnd = up ? to : from;
    route.level = lower;
    route.rise = upper.getElevation() - lower.getElevation();
    route.plan = getPlan(plans, command, lower, conditioned);
    route.upperPlan = getPlan(plans, command, upper, conditioned);
    Object [] riser = findRiser(command, lower, upper, lowerEnd.point, upperEnd.point);
    if (riser == null) {
      return null;
    }
    Wall lowerWall = (Wall)riser [0];
    Wall upperWall = (Wall)riser [2];
    double lowerHeight = getTravelHeight(command, lower, high, lowerEnd.point, index, count, drain, diameter);
    double upperHeight = getTravelHeight(command, upper, high, upperEnd.point, index, count, drain, diameter);
    // Beside the doors and the windows of the two walls
    double lowerOffset = route.plan.getRiser(lowerWall, ((Double)riser [1]).doubleValue(), Math.min(0, lowerHeight), route.rise);
    double upperOffset = ((Double)riser [3]).doubleValue();
    if (Math.abs(lowerOffset - ((Double)riser [1]).doubleValue()) > 0.5) {
      // The same point of the plan in the upper wall
      double x = lowerWall.getXStart() + (lowerWall.getXEnd() - lowerWall.getXStart()) * lowerOffset / lowerWall.getLength();
      double y = lowerWall.getYStart() + (lowerWall.getYEnd() - lowerWall.getYStart()) * lowerOffset / lowerWall.getLength();
      upperOffset = Math.max(0, Math.min(upperWall.getLength(), ((x - upperWall.getXStart()) * (upperWall.getXEnd() - upperWall.getXStart())
          + (y - upperWall.getYStart()) * (upperWall.getYEnd() - upperWall.getYStart())) / upperWall.getLength()));
    }
    upperOffset = route.upperPlan.getRiser(upperWall, upperOffset, Math.min(0, upperHeight), Math.max(0, upperHeight));
    RunEnd lowerRiser = new RunEnd();
    lowerRiser.riser = true;
    lowerRiser.wall = lowerWall;
    lowerRiser.offset = lowerOffset;
    lowerRiser.point = new double [] {lowerWall.getXStart() + (lowerWall.getXEnd() - lowerWall.getXStart()) * lowerOffset / lowerWall.getLength(),
        lowerWall.getYStart() + (lowerWall.getYEnd() - lowerWall.getYStart()) * lowerOffset / lowerWall.getLength(), lowerHeight};
    RunEnd upperRiser = new RunEnd();
    upperRiser.riser = true;
    upperRiser.wall = upperWall;
    upperRiser.offset = upperOffset;
    upperRiser.point = new double [] {upperWall.getXStart() + (upperWall.getXEnd() - upperWall.getXStart()) * upperOffset / upperWall.getLength(),
        upperWall.getYStart() + (upperWall.getYEnd() - upperWall.getYStart()) * upperOffset / upperWall.getLength(), upperHeight};
    double upperCavity = high ? Double.POSITIVE_INFINITY : getFloorCavity(upper, upperEnd.point [0], upperEnd.point [1]);
    double lowerCavity = high ? Double.POSITIVE_INFINITY : getFloorCavity(lower, lowerEnd.point [0], lowerEnd.point [1]);
    List<double []> lowerLeg;
    List<double []> upperLeg;
    route.plan.fitCeilings = route.upperPlan.fitCeilings = high && !command.has("height");
    try {
      if (up) {
        // No fall on the way up
        lowerLeg = routeLeg(route.plan, walls, lowerEnd, lowerRiser, lowerHeight, 0, lowerCavity, diameter, route);
        upperLeg = routeLeg(route.upperPlan, walls, upperRiser, upperEnd, upperHeight, 0, upperCavity, diameter, route);
      } else {
        upperLeg = routeLeg(route.upperPlan, walls, upperEnd, upperRiser, upperHeight, slope, upperCavity, diameter, route);
        // The foot of the stack, under the fall of the upper leg
        lowerLeg = routeLeg(route.plan, walls, lowerRiser, lowerEnd, lowerHeight, slope, lowerCavity, diameter, route);
      }
    } finally {
      route.plan.fitCeilings = route.upperPlan.fitCeilings = false;
    }
    List<double []> points = new ArrayList<double []>();
    for (double [] point : up ? lowerLeg : upperLeg) {
      points.add(up ? point : new double [] {point [0], point [1], point [2] + route.rise});
    }
    for (double [] point : up ? upperLeg : lowerLeg) {
      points.add(up ? new double [] {point [0], point [1], point [2] + route.rise} : point);
    }
    route.points = points;
    route.height = lowerHeight;
    String place = "(" + format(lowerRiser.point [0]) + ", " + format(lowerRiser.point [1]) + ")";
    route.way = (up ? "up" : "down") + " from the level " + fromLevel.getName() + " to the level " + toLevel.getName()
        + " in the wall " + getId(upperWall) + " (" + upper.getName() + ") that stands over the wall " + getId(lowerWall)
        + " (" + lower.getName() + "), at " + place + (command.has("riser") ? "" : ", the riser that makes it the shortest; \"riser\":[x,y] or \"riser\":\"W#\" chooses an other one")
        + "; " + (walls && route.alongWalls ? "along the walls" : "across") + " of each level, "
        + (high ? "over their ceilings" : format(-upperHeight) + " cm under the floor of " + upper.getName()
            + (Double.isInfinite(upperCavity) ? "" : ", inside it,") + " and " + format(-lowerHeight) + " cm under the floor of " + lower.getName())
        + (slope > 0 && !up ? ", falling " + format(slope * 100) + " cm per meter" : "")
        + (walls && !route.alongWalls ? " (the walls of a level don't join the riser and its end: that part goes straight across)" : "");
    return route;
  }

  private static Set<Wall> newWallSet() {
    return Collections.newSetFromMap(new IdentityHashMap<Wall, Boolean>());
  }

  /**
   * Looks for an other way for a run that shows once it is lowered under a roof - across a door or a
   * window, in a room, or still out of the roof: along other walls than the ones where it shows, then
   * under the floor if the command lets the run go there.
   * @param unfitted the way of the route before it was lowered under the roofs
   * @param roofLabel the roofs the route was lowered under
   * @param remarks gets why the route is kept, if no other way hides the run
   * @return the other route, or <code>null</code> if the route is kept
   */
  private RunRoute getOtherWay(AssistantCommand command, String system, String size, boolean walls, Level fromLevel, RunEnd from,
                               Level toLevel, RunEnd to, int index, int count, double slope, double diameter,
                               Map<Level, RunPlan> plans, RunRoute route, List<double []> unfitted, String roofLabel,
                               List<String> remarks) throws IOException {
    double radius = Math.max(0, diameter / 2 - 0.5);
    Set<Wall> trouble = newWallSet();
    boolean [] kinds = new boolean [3];
    double shown = getShownLength(route.points, route.plan, route.upperPlan, route.rise, radius, true, trouble, kinds);
    double before = getShownLength(unfitted, route.plan, route.upperPlan, route.rise, radius, false, null, null);
    if (shown <= before + 10) {
      // The roof isn't what makes it show
      return null;
    }
    List<String> does = new ArrayList<String>();
    if (kinds [0]) {
      does.add("cross a door or a window");
    }
    if (kinds [1]) {
      does.add("show in a room");
    }
    if (kinds [2]) {
      does.add("come out of the roof");
    }
    String reason = join(does, " and ");
    List<String> tried = new ArrayList<String>();
    if (walls && route.alongWalls) {
      Set<Wall> avoided = newWallSet();
      for (int pass = 0; pass < 3 && avoided.addAll(trouble); pass++) {
        RunRoute other;
        for (RunPlan plan : plans.values()) {
          plan.avoidedWalls = avoided;
        }
        try {
          other = routeEnds(command, system, true, walls, fromLevel, from, toLevel, to, index, count, slope, diameter, plans);
        } finally {
          for (RunPlan plan : plans.values()) {
            plan.avoidedWalls = null;
          }
        }
        if (other == null || !other.alongWalls) {
          break;
        }
        List<HomePieceOfFurniture> roofs = new ArrayList<HomePieceOfFurniture>();
        other.points = fitUnderRoofs(other.points, other.plan, other.upperPlan, other.rise, diameter, roofs);
        trouble = newWallSet();
        if (getShownLength(other.points, other.plan, other.upperPlan, other.rise, radius, true, trouble, null) <= before + 1) {
          List<String> wallIds = new ArrayList<String>();
          for (Wall wall : other.plan.walls) {
            if (avoided.contains(wall)) {
              wallIds.add(getId(wall));
            }
          }
          if (other.upperPlan != null) {
            for (Wall wall : other.upperPlan.walls) {
              if (avoided.contains(wall)) {
                wallIds.add(getId(wall));
              }
            }
          }
          other.way += (roofs.isEmpty() ? "" : ", and under the slope of the roof " + describeAll(roofs) + " where it comes lower than that")
              + "; it takes an other way than the shortest one, away from the " + (wallIds.size() == 1 ? "wall " : "walls ")
              + join(wallIds, ", ") + ", where under the roof " + roofLabel + " it would " + reason;
          return other;
        }
      }
      tried.add("along the other walls it would too");
    }
    if (!command.has("via") && !command.has("height")) {
      RunRoute other = routeEnds(command, system, false, walls, fromLevel, from, toLevel, to, index, count, slope, diameter, plans);
      String problem = null;
      if (other == null) {
        problem = "no wall takes it from a level to the other";
      } else if (!other.remarks.isEmpty()) {
        problem = "the floor is too thin for it";
      } else {
        HomePieceOfFurniture piece = createRun(other.level, other.points, system, size, null, null, "assumed", null, null);
        for (String check : getRunProblems(piece, getRunPoints(getRun(piece)), other.plan, other.upperPlan, other.rise)) {
          if (!check.startsWith("[run_diagonal]")) {
            problem = check.startsWith("[run_below_ceiling]") ? "it would hang under the ceiling of the level below"
                : check.startsWith("[run_in_room]") ? "it would show in a room too"
                : check.startsWith("[run_through_opening]") ? "it would cross a door or a window too" : "it would show too";
            break;
          }
        }
      }
      if (problem == null) {
        other.way += "; under the floor and not over the ceiling, where under the roof " + roofLabel + " it would " + reason
            + " (\"via\":\"ceiling\" keeps it over the ceiling)";
        return other;
      }
      tried.add("under the floor " + problem);
    } else {
      tried.add("the command gives its \"" + (command.has("via") ? "via" : "height") + "\", so it isn't laid under the floor");
    }
    remarks.add("[run_no_hidden_way] lowered under the roof " + roofLabel + ", the run has to " + reason
        + ", and no other way hides it: " + join(tried, "; ") + ". It is left under the slope: modify_run with \"points\" "
        + "draws it where it really goes");
    return null;
  }

  private String describeAll(List<HomePieceOfFurniture> pieces) {
    List<String> labels = new ArrayList<String>();
    for (HomePieceOfFurniture piece : pieces) {
      labels.add(describe(piece));
    }
    return join(labels, " and ");
  }

  /**
   * Returns a remark if an end of a run given by a point is out of the rooms and the walls of its level.
   */
  private String describeOutside(AssistantCommand command, Level level, double [] point, HomePieceOfFurniture device) {
    if (device == null && !command.getBoolean("outside", false)) {
      double distance = getDistanceOutside(level, point [0], point [1]);
      if (distance > OUTSIDE_REACH) {
        return "[run_outside] the end [" + format(point [0]) + "," + format(point [1]) + "] is " + format(Math.round(distance))
            + " cm outside the rooms and the walls of " + (level != null ? "the level " + level.getName() : "the home")
            + ": check the point (the pixels of a picture aren't centimeters), or give \"outside\":true if the run goes out";
      }
    }
    return null;
  }

  private Level getEndLevel(AssistantCommand command, String key, HomePieceOfFurniture device, Level defaultLevel, List<String> notes)
      throws IOException {
    if (device != null) {
      return device.getLevel();
    } else if (command.getString(key) != null) {
      Level level = this.executor.getStructureCommands().getLevel(command, command.getAction(), notes, key);
      if (level == null) {
        throw new IOException("\"" + key + "\": no level has that name");
      }
      return level;
    }
    return defaultLevel;
  }

  /**
   * Returns <code>true</code> if a device gets a hot and a cold line.
   */
  private static boolean isPairDevice(HomePieceOfFurniture device) {
    AssistantSymbols.Type type = device != null ? getType(device) : null;
    return type != null && type.name.matches("supply_stub|shower_valve|washer_box|sink");
  }

  private void addRun(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.routeRemark = null;
    this.executor.warnUnknownKeys(command, ADD_RUN_KEYS);
    Object [] from = getRunEnd(command, "from");
    Object [] to = getRunEnd(command, "to");
    HomePieceOfFurniture fromDevice = from != null ? (HomePieceOfFurniture)from [1] : null;
    HomePieceOfFurniture toDevice = to != null ? (HomePieceOfFurniture)to [1] : null;
    // Its system: given, or the one of the device it starts from
    String system = command.getString("system");
    if (system == null) {
      HomePieceOfFurniture device = fromDevice != null && getType(fromDevice) != null
          && !"hvac.equipment".equals(AssistantDevices.getSystem(getType(fromDevice))) || toDevice == null || getType(toDevice) == null
              ? fromDevice : toDevice;
      if (device == null || getType(device) == null) {
        throw new IOException("give the \"system\" of the run: " + join(AssistantDevices.SYSTEMS, ", "));
      }
      system = AssistantDevices.getSystem(getType(device));
      if ("electrical.panels".equals(system)) {
        system = "electrical.power";
      }
    }
    system = system.trim().toLowerCase(Locale.ENGLISH);
    if (system.equals("electrical")) {
      system = "electrical.power";
    } else if (system.equals("hvac") || system.equals("hvac.equipment")) {
      system = "hvac.supply";
    } else if (system.equals("plumbing")) {
      system = "plumbing.supply";
    } else {
      system = AssistantRunCommands.getRunSystem(system);
    }
    if (!AssistantDevices.SYSTEMS.contains(system) || system.equals("electrical.panels")) {
      throw new IOException("\"system\" is one of " + join(AssistantDevices.SYSTEMS, ", "));
    }
    // A low voltage cable without end goes home to the media panel, as the cable of a circuit goes to its panel
    String homeRun = "";
    if (to == null && fromDevice != null && system.startsWith("lowvoltage.") && !(command.getParameters().get("points") instanceof List)) {
      HomePieceOfFurniture panel = this.executor.getRunCommands().findMediaPanel(fromDevice);
      if (panel == null) {
        throw new IOException("give \"to\": the device or the point where the cable ends. Without it a low voltage cable goes "
            + "home to the structured media panel of the home (add_device with \"type\":\"media_panel\"), and it has none");
      }
      toDevice = panel;
      to = new Object [] {getAnchor(panel), panel};
      homeRun = "; it goes home to the media panel " + describe(panel) + ", as it has no \"to\"";
    }
    // A duct joins the collar of the equipment it starts from or ends at
    if (fromDevice != null) {
      from [0] = getAnchor(fromDevice, system);
    }
    if (toDevice != null) {
      to [0] = getAnchor(toDevice, system);
    }
    String size = command.getString("size") != null && command.getString("size").trim().length() > 0
        ? command.getString("size").trim() : null;
    String circuit = command.getString("circuit") != null ? command.getString("circuit").trim()
        : fromDevice != null ? fromDevice.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) : null;
    if (size == null && system.startsWith("electrical") && !system.endsWith("low_voltage") && circuit != null) {
      // 12 AWG on a circuit of 20 A
      Map<String, Object> definition = findCircuit(getCircuits(), circuit);
      if (definition != null && getNumber(definition, "amps", 15) >= 20) {
        size = getNumber(definition, "amps", 15) >= 30 ? "10/2 NM" : "12/2 NM";
      }
    }
    String status = getStatus(command);
    String temperatureKey = command.getString("temperature") != null ? "temperature" : "temp";
    String temperature = command.getString(temperatureKey) != null ? command.getString(temperatureKey).trim().toLowerCase(Locale.ENGLISH) : null;
    if (temperature != null && !temperature.matches("hot|cold|pair|both")) {
      throw new IOException("\"temp\" is hot, cold, or pair for a hot and a cold line side by side");
    }
    String temperatureReason = "";
    if ("plumbing.supply".equals(system) && size != null && size.toLowerCase(Locale.ENGLISH).matches(".*\\b(hot|cold)\\b.*")) {
      // "3/4 PEX hot": the word tells the line, and isn't part of the size
      if (temperature == null) {
        temperature = size.toLowerCase(Locale.ENGLISH).matches(".*\\bhot\\b.*") ? "hot" : "cold";
      }
      size = size.replaceAll("(?i)\\s*\\b(hot|cold)\\b", "").trim();
      if (size.length() == 0) {
        size = null;
      }
    }
    if ("plumbing.supply".equals(system) && temperature == null) {
      boolean heater = fromDevice != null && getType(fromDevice) != null && "water_heater".equals(getType(fromDevice).name)
          || toDevice != null && getType(toDevice) != null && "water_heater".equals(getType(toDevice).name);
      if (isPairDevice(fromDevice) || isPairDevice(toDevice)) {
        temperature = "pair";
        HomePieceOfFurniture pairDevice = isPairDevice(fromDevice) ? fromDevice : toDevice;
        temperatureReason = "; a hot and a cold line, as " + describe(pairDevice) + " takes both (\"temp\":\"hot\" or \"cold\" draws one)";
      } else if (heater) {
        temperature = "hot";
        temperatureReason = "; a hot line, as it " + (fromDevice != null && "water_heater".equals(getType(fromDevice).name)
            ? "leaves" : "ends at") + " the water heater (\"temp\":\"cold\" draws its cold inlet)";
      } else {
        temperature = "cold";
        temperatureReason = "; a cold line (\"temp\":\"hot\" or \"pair\" draws the hot one or both)";
      }
    } else if (!"plumbing.supply".equals(system)) {
      temperature = null;
    }
    boolean pair = "pair".equals(temperature) || "both".equals(temperature);
    Level defaultLevel = fromDevice != null ? fromDevice.getLevel() : toDevice != null ? toDevice.getLevel()
        : this.executor.getShapeCommands().getLevel(command, command.getAction(), notes);
    Level fromLevel = getEndLevel(command, "from_level", fromDevice, defaultLevel, notes);
    Level toLevel = getEndLevel(command, "to_level", toDevice, fromLevel, notes);
    Level level = fromLevel;
    List<List<double []>> paths = new ArrayList<List<double []>>();
    List<String> temperatures = new ArrayList<String>();
    List<String> problems = new ArrayList<String>();
    RunRoute checkedRoute = null;
    boolean routed = false;
    String way;
    if (command.getParameters().get("points") instanceof List) {
      List<double []> points = new ArrayList<double []>();
      for (Object value : (List<?>)command.getParameters().get("points")) {
        if (!(value instanceof List) || ((List<?>)value).size() < 3 || !(((List<?>)value).get(0) instanceof Number)
            || !(((List<?>)value).get(1) instanceof Number) || !(((List<?>)value).get(2) instanceof Number)) {
          throw new IOException("\"points\" are [x,y,height] each, the height above the floor of the level in cm");
        }
        List<?> point = (List<?>)value;
        double [] coordinates = {((Number)point.get(0)).doubleValue(), ((Number)point.get(1)).doubleValue(), ((Number)point.get(2)).doubleValue()};
        if (!AssistantCommandExecutor.coordinateSane(coordinates [0]) || !AssistantCommandExecutor.coordinateSane(coordinates [1])
            || !(coordinates [2] >= -1000 && coordinates [2] <= 3000)) {
          throw new IOException("a point of the run is out of range");
        }
        points.add(coordinates);
      }
      if (points.size() > 200) {
        throw new IOException("a run has 200 points at most");
      }
      if (pair) {
        throw new IOException("\"points\" draw one line: give \"temp\":\"hot\" or \"cold\", and the points of the other line in an other run");
      }
      if (!points.isEmpty()) {
        for (double [] end : new double [][] {points.get(0), points.get(points.size() - 1)}) {
          String outside = describeOutside(command, level, end, null);
          if (outside != null) {
            problems.add(outside);
          }
        }
      }
      paths.add(points);
      temperatures.add(temperature);
      way = "through the " + points.size() + " points given";
    } else {
      if (from == null) {
        throw new IOException("give the \"points\" [[x,y,height],...] of the run, or \"from\" a device and \"to\" a device "
            + "or a point, or \"via\":\"vent\" from a drain");
      }
      double [] start = (double [])from [0];
      if (Double.isNaN(start [2])) {
        start [2] = 30;
      }
      String via = command.getString("via") != null ? command.getString("via").trim().toLowerCase(Locale.ENGLISH)
          : system.startsWith("electrical") || system.startsWith("hvac") || system.startsWith("lowvoltage") ? "ceiling" : "floor";
      if (!via.matches("ceiling|floor|vent|attic|joists|crawlspace|slab")) {
        throw new IOException("\"via\" is ceiling (up in the wall, then across over the ceiling), floor (down in the wall, then "
            + "across under the floor) or vent (straight up through the roof, from a drain)");
      }
      if (via.equals("vent")) {
        // Up in the wall and out of the roof
        double ceiling = getCeilingHeight(level, fromDevice != null ? getHostWall(fromDevice.getProperty(HOST_PROPERTY)) : null);
        List<double []> points = new ArrayList<double []>();
        points.add(start);
        points.add(new double [] {start [0], start [1], ceiling + command.getDouble("above", 60)});
        paths.add(points);
        temperatures.add(null);
        system = "plumbing.dwv";
        if (size == null) {
          size = "1 1/2 in PVC";
        }
        way = "straight up in the wall to " + format(ceiling + command.getDouble("above", 60)) + " cm, as a vent";
      } else {
        if (to == null) {
          throw new IOException("give \"to\": the device, or the point [x,y] or [x,y,height], where the run ends");
        }
        routed = true;
        double [] end = (double [])to [0];
        boolean high = via.equals("ceiling") || via.equals("attic");
        boolean walls = getStrategy(command).equals("walls");
        double slope = "plumbing.dwv".equals(system) ? command.getDouble("slope", 0.0208) : 0;
        if (!(slope >= 0 && slope <= 0.5)) {
          throw new IOException("\"slope\" is the fall of a drain, as 0.0208 for 1/4 in per foot");
        }
        double diameter = ((Double)getRunStyle(system, size, null) [1]).doubleValue();
        Map<Level, RunPlan> plans = new HashMap<Level, RunPlan>();
        for (String outside : new String [] {describeOutside(command, fromLevel, start, fromDevice), describeOutside(command, toLevel, end, toDevice)}) {
          if (outside != null) {
            problems.add(outside);
          }
        }
        way = null;
        int count = pair ? 2 : 1;
        // The device whose wall tells where the hot and the cold stand
        HomePieceOfFurniture pairDevice = isPairDevice(fromDevice) ? fromDevice : isPairDevice(toDevice) ? toDevice : fromDevice;
        Wall pairWall = pairDevice != null ? getHostWall(pairDevice.getProperty(HOST_PROPERTY)) : null;
        double dx = pairWall != null ? (pairWall.getXEnd() - pairWall.getXStart()) / pairWall.getLength() : 1;
        double dy = pairWall != null ? (pairWall.getYEnd() - pairWall.getYStart()) / pairWall.getLength() : 0;
        for (int index = 0; index < count; index++) {
          double [] runStart = start;
          double [] runEnd = end;
          RunEnd fromEnd = getRunEnd(start, fromDevice);
          RunEnd toEnd = getRunEnd(end, toDevice);
          String runTemperature = temperature;
          if (pair) {
            int side = index == 0 ? -1 : 1;
            // Hot at the left of who faces the wall
            boolean hot = pairDevice != null ? side * (dx * Math.cos(pairDevice.getAngle()) + dy * Math.sin(pairDevice.getAngle())) < 0 : index == 0;
            runTemperature = hot ? "hot" : "cold";
            double spacing = pairDevice != null && getType(pairDevice) != null && "washer_box".equals(getType(pairDevice).name) ? 7 : 10;
            if (pairDevice == fromDevice || fromDevice == null) {
              runStart = new double [] {start [0] + dx * spacing * side, start [1] + dy * spacing * side, start [2]};
              fromEnd = getRunEnd(runStart, fromDevice);
              fromEnd.offset = Math.max(0, Math.min(pairWall != null ? pairWall.getLength() : 0, fromEnd.offset + spacing * side));
            }
            if (pairDevice == toDevice && toDevice != null) {
              runEnd = new double [] {end [0] + dx * spacing * side, end [1] + dy * spacing * side, end [2]};
              toEnd = getRunEnd(runEnd, toDevice);
              toEnd.offset = Math.max(0, Math.min(pairWall != null ? pairWall.getLength() : 0, toEnd.offset + spacing * side));
            } else if (toDevice == null) {
              runEnd = new double [] {end [0] + (hot ? 0 : 6), end [1] + (hot ? 0 : 6), end [2]};
              toEnd = getRunEnd(runEnd, null);
            }
          }
          RunRoute route = routeEnds(command, system, high, walls, fromLevel, fromEnd, toLevel, toEnd, index, count, slope, diameter, plans);
          boolean routedByEnds = route != null;
          if (route == null) {
            // No wall stands on both levels: across on the level it starts from, as before
            route = new RunRoute();
            route.level = fromLevel;
            route.plan = getPlan(plans, command, fromLevel, system.startsWith("plumbing"));
            double height = getTravelHeight(command, fromLevel, high, runStart, index, count, slope > 0, diameter);
            double rise = toLevel.getElevation() - fromLevel.getElevation();
            route.points = route(runStart, new double [] {runEnd [0], runEnd [1], Double.isNaN(runEnd [2]) ? Double.NaN : runEnd [2] + rise}, height, slope);
            route.way = "straight across " + format(Math.abs(height)) + " cm " + (high ? "above" : "under") + " the floor of "
                + fromLevel.getName() + ": no wall of " + toLevel.getName() + " stands over a wall of " + fromLevel.getName()
                + " to go from a level to the other. \"riser\":[x,y] gives the place of a chase";
            problems.add("[run_no_riser] no wall lines up on the levels " + fromLevel.getName() + " and " + toLevel.getName()
                + " to take the run from one to the other");
          }
          level = route.level;
          checkedRoute = route;
          if (high) {
            // Under the roof where it comes lower than the way
            List<HomePieceOfFurniture> roofs = new ArrayList<HomePieceOfFurniture>();
            List<double []> unfitted = route.points;
            route.points = fitUnderRoofs(route.points, route.plan, route.upperPlan, route.rise, diameter, roofs);
            RunRoute other = null;
            if (!roofs.isEmpty() && routedByEnds) {
              // An other way if under the roof it crosses a door or a window, or shows in a room
              List<String> remarks = new ArrayList<String>();
              other = getOtherWay(command, system, size, walls, fromLevel, fromEnd, toLevel, toEnd, index, count, slope, diameter,
                  plans, route, unfitted, describeAll(roofs), remarks);
              for (String remark : remarks) {
                this.routeRemark = remark;
                if (!problems.contains(remark)) {
                  problems.add(remark);
                }
              }
            }
            if (other != null) {
              route = other;
              level = route.level;
              checkedRoute = route;
            } else if (!roofs.isEmpty()) {
              route.way += ", and under the slope of the roof " + describeAll(roofs) + " where it comes lower than that";
            }
          }
          paths.add(route.points);
          temperatures.add(runTemperature);
          if (way == null) {
            way = route.way;
          }
          for (String remark : route.remarks) {
            if (!problems.contains(remark)) {
              problems.add(remark);
            }
          }
        }
      }
    }
    List<String> done = new ArrayList<String>();
    double total = 0;
    for (int i = 0; i < paths.size(); i++) {
      HomePieceOfFurniture piece = createRun(level, paths.get(i), system, size, temperatures.get(i), circuit,
          status != null ? status : command.getParameters().get("points") != null ? "as_built" : "assumed", fromDevice, toDevice);
      if (routed) {
        // What it was routed with, to route it again when a device or a wall moves
        Map<String, Object> run = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : getRun(piece).entrySet()) {
          run.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        Map<String, Object> parameters = new LinkedHashMap<String, Object>(command.getParameters());
        parameters.remove("action");
        run.put("command", parameters);
        piece.setProperty(RUN_PROPERTY, AssistantShapeCommands.toJson(run));
      }
      if (this.builtRuns != null) {
        // Routed for a run of the home, which takes its way
        this.builtRuns.add(piece);
        continue;
      }
      this.executor.getShapeCommands().add(piece);
      tally [0]++;
      done.add(getId(piece) + " \"" + piece.getName() + "\"");
      total += getRunLength(piece);
      RunPlan plan = checkedRoute != null ? checkedRoute.plan : new RunPlan(level, null, null, false);
      for (String problem : getRunProblems(piece, getRunPoints(getRun(piece)), plan,
               checkedRoute != null ? checkedRoute.upperPlan : null, checkedRoute != null ? checkedRoute.rise : 0)) {
        problems.add(problem);
      }
    }
    if (this.builtRuns != null) {
      return;
    }
    HomeItemTags.showTagsColumn(this.home);
    notes.add("Added the " + (done.size() == 1 ? "run " : "runs ") + join(done, " and ") + " (" + system + "), " + way + ": "
        + format(total / 100) + " m" + (circuit != null ? ", circuit \"" + circuit + "\"" : "") + temperatureReason + homeRun
        + ". It is inside the walls, the floor or the ceiling: get_3d_image with \"xray_walls\":true or set_plan_preset with "
        + "\"xray_walls\":true shows it, the plan draws it as a line, and modify_device routes it again when its device moves"
        + (problems.isEmpty() ? "" : ". To look at: " + join(problems, "; ")));
  }

  /**
   * Routes again the assumed runs that end at a device that moved, with what they were routed with.
   * @return what to tell about them, or <code>null</code> if no run ends at the device
   */
  private String rerouteRuns(HomePieceOfFurniture device, boolean reroute, int [] tally, List<String> notes) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    List<Selectable> oldRuns = new ArrayList<Selectable>();
    Map<String, Map<String, Object>> commands = new LinkedHashMap<String, Map<String, Object>>();
    List<String> circuits = new ArrayList<String>();
    List<String> editedIds = new ArrayList<String>();
    List<String> asBuiltIds = new ArrayList<String>();
    int assumed = 0;
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = getRun(piece);
      if (run == null || !device.getId().equals(run.get("from")) && !device.getId().equals(run.get("to"))) {
        continue;
      }
      if (Boolean.TRUE.equals(run.get("fixed"))) {
        editedIds.add(getId(piece));
        continue;
      } else if (!"assumed".equals(run.get("status"))) {
        asBuiltIds.add(getId(piece));
        continue;
      }
      assumed++;
      Map<String, Object> parameters = null;
      if (run.get("command") instanceof Map) {
        parameters = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> entry : ((Map<?, ?>)run.get("command")).entrySet()) {
          parameters.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      } else if (run.get("circuit") != null && String.valueOf(run.get("system")).startsWith("electrical")
                 && run.get("from") != null && run.get("to") != null) {
        // A cable of route_circuit
        if (!circuits.contains(String.valueOf(run.get("circuit")))) {
          circuits.add(String.valueOf(run.get("circuit")));
        }
        continue;
      } else {
        // A run of an older version: from what it tells
        List<double []> points = getRunPoints(run);
        HomePieceOfFurniture fromDevice = run.get("from") != null ? findPieceById(String.valueOf(run.get("from"))) : null;
        HomePieceOfFurniture toDevice = run.get("to") != null ? findPieceById(String.valueOf(run.get("to"))) : null;
        if (points.size() < 2 || fromDevice == null && run.get("from") != null || toDevice == null && run.get("to") != null) {
          continue;
        }
        parameters = new LinkedHashMap<String, Object>();
        parameters.put("from", fromDevice != null ? (Object)getId(fromDevice) : toList(points.get(0)));
        parameters.put("to", toDevice != null ? (Object)getId(toDevice) : toList(points.get(points.size() - 1)));
        parameters.put("system", run.get("system"));
        parameters.put("size", run.get("size"));
        if (run.get("circuit") != null) {
          parameters.put("circuit", run.get("circuit"));
        }
        double lowest = Double.MAX_VALUE;
        for (int i = 1; i < points.size() - 1; i++) {
          lowest = Math.min(lowest, points.get(i) [2]);
        }
        parameters.put("via", lowest < 0 ? "floor" : "ceiling");
        if (run.get("temperature") != null && !isPairDevice(fromDevice) && !isPairDevice(toDevice)) {
          parameters.put("temp", run.get("temperature"));
        }
      }
      oldRuns.add(piece);
      commands.put(AssistantShapeCommands.toJson(parameters), parameters);
    }
    int asBuilt = editedIds.size() + asBuiltIds.size();
    // The runs that don't follow the device, with their ids
    List<String> keptIds = new ArrayList<String>(editedIds);
    keptIds.addAll(asBuiltIds);
    StringBuilder stay = new StringBuilder();
    if (!editedIds.isEmpty()) {
      stay.append(editedIds.size()).append(editedIds.size() == 1 ? " run edited by hand stays where it is: " : " runs edited by hand stay where they are: ")
          .append(join(editedIds, ", "));
    }
    if (!asBuiltIds.isEmpty()) {
      stay.append(stay.length() > 0 ? "; " : "").append(asBuiltIds.size())
          .append(asBuiltIds.size() == 1 ? " run as built or proposed stays where it is: " : " runs as built or proposed stay where they are: ")
          .append(join(asBuiltIds, ", "));
    }
    if (stay.length() > 0) {
      stay.append(" - {\"action\":\"reroute\",\"ids\":[\"").append(join(keptIds, "\",\"")).append("\"]} routes ")
          .append(asBuilt == 1 ? "it" : "them").append(" again to the device, check_systems tells the ones whose end is away from it "
              + "(run_detached)").append(editedIds.isEmpty() ? "" : ", and modify_run with \"keep_route\":false lets an edited run follow its devices again");
    }
    if (assumed + asBuilt == 0) {
      return null;
    } else if (!reroute || assumed == 0) {
      return (assumed + asBuilt) + (assumed + asBuilt == 1 ? " run still ends" : " runs still end") + " where " + describe(device) + " was"
          + (assumed > 0 ? ": modify_device without \"reroute\":false routes the assumed ones again" : "")
          + (stay.length() > 0 ? ". " + stay : "");
    }
    if (!oldRuns.isEmpty()) {
      this.executor.beginTurnUpdate();
      this.homeController.getPlanController().deleteItems(oldRuns);
      tally [5] += oldRuns.size();
    }
    List<String> subNotes = new ArrayList<String>();
    int failed = 0;
    int deletedBefore = tally [5];
    List<String> routedCircuits = new ArrayList<String>();
    List<String> keptCircuits = new ArrayList<String>();
    for (Map<String, Object> parameters : commands.values()) {
      try {
        addRun(new AssistantCommand("add_run", parameters), tally, subNotes);
      } catch (IOException ex) {
        failed++;
        subNotes.add("To look at: a run couldn't be routed again (" + ex.getMessage() + ")");
      }
    }
    for (String circuit : circuits) {
      try {
        Map<String, Object> parameters = new LinkedHashMap<String, Object>();
        parameters.put("circuit", circuit);
        String kept = routeCircuit(new AssistantCommand("route_circuit", parameters), tally, subNotes, true);
        if (kept != null) {
          keptCircuits.add("the circuit \"" + circuit + "\" keeps the runs it had, which still end where "
              + describe(device) + " was: " + kept);
        } else {
          routedCircuits.add(circuit);
        }
      } catch (IOException ex) {
        failed++;
        subNotes.add("To look at: the circuit \"" + circuit + "\" couldn't be routed again (" + ex.getMessage() + ")");
      }
    }
    List<String> remarks = new ArrayList<String>();
    for (String note : subNotes) {
      int index = note.indexOf("To look at: ");
      if (index >= 0) {
        remarks.add(note.substring(index + "To look at: ".length()));
      }
    }
    int circuitRuns = tally [5] - deletedBefore;
    int runs = oldRuns.size() + circuitRuns;
    // The runs deleted and added are one change of the assistant in the list of Undo
    this.executor.postEditName();
    return "The runs that end at " + describe(device) + " were routed again with the options they had: " + runs
        + (runs == 1 ? " run" : " runs") + (routedCircuits.isEmpty() ? ""
            : (oldRuns.isEmpty() ? " of " : ", " + circuitRuns + " of them of ") + routedCircuits.size()
                + (routedCircuits.size() == 1 ? " circuit (" : " circuits (") + join(routedCircuits, ", ") + "), with the keepout and the "
                + "strategy kept with " + (routedCircuits.size() == 1 ? "it" : "each of them") + " if it has some")
        + (keptCircuits.isEmpty() ? "" : "; " + join(keptCircuits, "; "))
        + " (\"reroute\":false leaves them)" + (stay.length() > 0 ? ". " + stay : "")
        + (remarks.isEmpty() ? "" : ". To look at: " + join(remarks, "; "));
  }

  // ---- reroute ----

  private static final List<String> REROUTE_KEYS = Arrays.asList("action", "id", "ids", "circuit", "strategy", "keepout", "via");
  /** While it isn't <code>null</code>, the runs that add_run builds are kept here in place of being added to the home. */
  private List<HomePieceOfFurniture> builtRuns;
  /** Why the last run routed by add_run was left where it shows under a roof, or <code>null</code>. */
  private String routeRemark;

  /**
   * Returns the parameters of the add_run command that routes a run between the ends it has now, with what
   * it was routed with if it is kept, or <code>null</code> if one of its ends is a device that is gone.
   */
  private Map<String, Object> getRouteParameters(Map<?, ?> run) {
    List<double []> points = getRunPoints(run);
    HomePieceOfFurniture fromDevice = run.get("from") != null ? findPieceById(String.valueOf(run.get("from"))) : null;
    HomePieceOfFurniture toDevice = run.get("to") != null ? findPieceById(String.valueOf(run.get("to"))) : null;
    if (points.size() < 2 || fromDevice == null && run.get("from") != null || toDevice == null && run.get("to") != null) {
      return null;
    }
    Map<String, Object> parameters = new LinkedHashMap<String, Object>();
    if (run.get("command") instanceof Map) {
      for (Map.Entry<?, ?> entry : ((Map<?, ?>)run.get("command")).entrySet()) {
        parameters.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      parameters.remove("points");
    } else {
      double lowest = Double.MAX_VALUE;
      for (int i = 1; i < points.size() - 1; i++) {
        lowest = Math.min(lowest, points.get(i) [2]);
      }
      if (points.size() == 2) {
        lowest = Math.min(points.get(0) [2], points.get(1) [2]);
      }
      parameters.put("via", lowest < 0 ? "floor" : "ceiling");
    }
    parameters.put("from", fromDevice != null ? (Object)getId(fromDevice) : toList(points.get(0)));
    parameters.put("to", toDevice != null ? (Object)getId(toDevice) : toList(points.get(points.size() - 1)));
    for (String key : new String [] {"system", "size", "circuit", "status"}) {
      if (run.get(key) != null) {
        parameters.put(key, run.get(key));
      } else {
        parameters.remove(key);
      }
    }
    if (run.get("temperature") != null) {
      // One line, not the pair of a supply
      parameters.put("temp", run.get("temperature"));
    }
    return parameters;
  }

  /**
   * Routes runs again between the ends they have, with the rules of add_run as they are now. Each run
   * keeps its id, its name, its tags, its size, its circuit and its status; a run edited by hand is
   * routed too, as it is asked for.
   */
  private void reroute(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, REROUTE_KEYS);
    List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();
    List<String> tokens = new ArrayList<String>(command.getStringList("ids"));
    if (command.getString("id") != null) {
      tokens.add(0, command.getString("id"));
    }
    for (String token : tokens) {
      HomePieceOfFurniture piece = findPiece(token);
      if (piece == null) {
        throw new IOException("no piece has the id \"" + token + "\"");
      } else if (getRun(piece) == null) {
        throw new IOException(describe(piece) + " isn't a run: list_runs lists the cables, the pipes and the ducts");
      } else if (!runs.contains(piece)) {
        runs.add(piece);
      }
    }
    String circuit = command.getString("circuit") != null ? command.getString("circuit").trim() : null;
    if (circuit != null) {
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
      collect(this.home.getFurniture(), pieces);
      int count = runs.size();
      for (HomePieceOfFurniture piece : pieces) {
        Map<?, ?> run = getRun(piece);
        if (run != null && circuit.equalsIgnoreCase(String.valueOf(run.get("circuit"))) && !runs.contains(piece)) {
          runs.add(piece);
        }
      }
      if (runs.size() == count && tokens.isEmpty()) {
        throw new IOException("no run is on the circuit \"" + circuit + "\": route_circuit lays its cables");
      }
    }
    if (runs.isEmpty()) {
      throw new IOException("give the runs to route again: \"ids\":[\"F#\",...], or the \"circuit\" whose runs are");
    }
    if (command.has("strategy")) {
      getStrategy(command);
    }
    List<String> done = new ArrayList<String>();
    List<String> failed = new ArrayList<String>();
    int warnings = 0;
    for (HomePieceOfFurniture piece : runs) {
      Map<?, ?> run = getRun(piece);
      String label = describe(piece);
      Map<String, Object> parameters = getRouteParameters(run);
      if (parameters == null) {
        failed.add(label + " (an end is a device that is gone: modify_run with \"from\" or \"to\" gives it one, or false detaches it)");
        continue;
      }
      for (String key : new String [] {"strategy", "keepout", "via"}) {
        if (command.has(key)) {
          parameters.put(key, command.getParameters().get(key));
        }
      }
      List<HomePieceOfFurniture> built = new ArrayList<HomePieceOfFurniture>();
      this.builtRuns = built;
      try {
        addRun(new AssistantCommand("add_run", parameters), new int [tally.length], new ArrayList<String>());
      } catch (IOException ex) {
        failed.add(label + " (" + ex.getMessage() + ")");
        continue;
      } finally {
        this.builtRuns = null;
      }
      if (built.size() != 1) {
        failed.add(label + " (its ends give " + built.size() + " runs)");
        continue;
      }
      boolean edited = Boolean.TRUE.equals(run.get(AssistantRunCommands.FIXED_KEY));
      double oldLength = getRunLength(piece);
      int oldCount = getRunPoints(run).size();
      this.executor.getRunCommands().replace(piece, built.get(0));
      tally [4]++;
      Map<?, ?> newRun = getRun(piece);
      List<String> checks = getRunCheck(piece);
      for (String check : checks) {
        warnings += check.startsWith("[run_diagonal]") ? 0 : 1;
      }
      if (this.routeRemark != null && !checks.isEmpty()) {
        // Why it is left where it shows under a roof
        checks.add(this.routeRemark);
      }
      done.add(label + " (" + newRun.get("system") + ", " + newRun.get("size")
          + (newRun.get("circuit") != null ? ", circuit \"" + newRun.get("circuit") + "\"" : "") + ", " + newRun.get("status") + "): "
          + format(getRunLength(piece) / 100) + " m and " + getRunPoints(newRun).size() + " points (it was " + format(oldLength / 100)
          + " m and " + oldCount + " points" + (edited ? ", edited by hand: it follows its devices again" : "") + ")"
          + (checks.isEmpty() ? ", nothing to report" : ". To look at: " + join(checks, "; ")));
    }
    StringBuilder text = new StringBuilder();
    if (!done.isEmpty()) {
      text.append("Routed again ").append(done.size()).append(done.size() == 1 ? " run" : " runs")
          .append(" between the ends ").append(done.size() == 1 ? "it has" : "they have").append(", with the rules of add_run as they are now")
          .append(circuit != null ? ", for the circuit \"" + circuit + "\"" : "").append(". ")
          .append(done.size() == 1 ? "It keeps its id" : "They keep their ids").append(", name, size, circuit and status:");
      for (String line : done) {
        text.append("\n- ").append(line);
      }
      text.append("\n").append(warnings == 0 ? "check_systems has no warning about " + (done.size() == 1 ? "it" : "them")
          : warnings + (warnings == 1 ? " warning" : " warnings") + " of check_systems to look at above");
    }
    if (!failed.isEmpty()) {
      text.append(text.length() > 0 ? "\n" : "").append("Not routed, left as ").append(failed.size() == 1 ? "it was" : "they were")
          .append(": ").append(join(failed, "; "));
    }
    notes.add(text.toString());
  }

  /**
   * Returns what makes a smoke detector a 120 V alarm - the circuit of a panel it is on, or a power
   * cable that ends at it - or <code>null</code> for one that isn't wired on the power, or for another device.
   */
  String getPowerFeed(HomePieceOfFurniture device, List<HomePieceOfFurniture> pieces) {
    AssistantSymbols.Type type = getType(device);
    if (type == null || !"smoke_detector".equals(type.name)) {
      return null;
    }
    String circuit = device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY);
    if (circuit != null && circuit.trim().length() > 0) {
      return "circuit \"" + circuit.trim() + "\"";
    }
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = getRun(piece);
      if (run != null && (device.getId().equals(run.get("from")) || device.getId().equals(run.get("to")))) {
        String system = String.valueOf(run.get("system"));
        if (system.startsWith("electrical") && !AssistantDevices.isLowVoltage(system)) {
          return "power cable " + getId(piece) + " " + run.get("size");
        }
      }
    }
    return null;
  }

  /**
   * Returns what is wrong with the path of a run whatever is around it: a part that goes back over the
   * one before it ([run_doubles_back]) and, for a drain, a part that rises toward its outlet ([drain_uphill]).
   * The outlet of a drain is its last point, as add_run lays it falling from its first end to its second
   * one, unless its first point is the lower one.
   */
  private List<String> getPathProblems(HomePieceOfFurniture piece, Map<?, ?> run, List<double []> points) {
    List<String> problems = new ArrayList<String>();
    List<String> back = new ArrayList<String>();
    for (int i = 2; i < points.size(); i++) {
      double [] a = points.get(i - 2);
      double [] b = points.get(i - 1);
      double [] c = points.get(i);
      double firstLength = Math.sqrt(Math.pow(b [0] - a [0], 2) + Math.pow(b [1] - a [1], 2) + Math.pow(b [2] - a [2], 2));
      double secondLength = Math.sqrt(Math.pow(c [0] - b [0], 2) + Math.pow(c [1] - b [1], 2) + Math.pow(c [2] - b [2], 2));
      if (firstLength >= 1 && secondLength >= 1) {
        double cosine = ((b [0] - a [0]) * (c [0] - b [0]) + (b [1] - a [1]) * (c [1] - b [1]) + (b [2] - a [2]) * (c [2] - b [2]))
            / (firstLength * secondLength);
        if (cosine < -0.95) {
          back.add("from point " + i + " to point " + (i + 1) + " over " + format(Math.round(Math.min(firstLength, secondLength) * 10) / 10.)
              + " cm of the part from point " + (i - 1) + " to point " + i);
        }
      }
    }
    if (!back.isEmpty()) {
      problems.add("[run_doubles_back] " + describe(piece) + " goes back over itself " + join(back, ", and ")
          + ": modify_run with \"remove_point\" or \"move_point\" straightens it");
    }
    Object via = run.get("command") instanceof Map ? ((Map<?, ?>)run.get("command")).get("via") : null;
    if ("plumbing.dwv".equals(run.get("system")) && points.size() >= 2 && !"vent".equals(via)) {
      boolean fromOutlet = points.get(0) [2] < points.get(points.size() - 1) [2] - 0.5;
      List<String> rises = new ArrayList<String>();
      for (int i = 1; i < points.size(); i++) {
        // Walked toward the outlet
        double [] start = fromOutlet ? points.get(i) : points.get(i - 1);
        double [] end = fromOutlet ? points.get(i - 1) : points.get(i);
        double rise = end [2] - start [2];
        double flat = Math.hypot(end [0] - start [0], end [1] - start [1]);
        // A part more upright than flat is a stack or a vent
        if (rise > 0.05 && flat >= 5 && flat > rise) {
          rises.add(format(Math.round(rise * 10) / 10. >= 0.1 ? Math.round(rise * 10) / 10. : Math.round(rise * 100) / 100.)
              + " cm from point " + (fromOutlet ? i + 1 : i) + " to point " + (fromOutlet ? i : i + 1));
        }
      }
      if (!rises.isEmpty()) {
        problems.add("[drain_uphill] " + describe(piece) + " rises " + join(rises, ", ") + " toward its outlet, its "
            + (fromOutlet ? "first point (the lower end)" : "last point (add_run lays a drain falling to its second end)")
            + ": a drain falls all the way - modify_run with \"move_point\" lowers "
            + (rises.size() == 1 ? "that point" : "these points"));
      }
    }
    return problems;
  }

  /**
   * Returns the description of a run, or <code>null</code> if a piece isn't one.
   */
  static Map<?, ?> getRun(HomePieceOfFurniture piece) {
    String text = piece.getProperty(RUN_PROPERTY);
    if (text != null) {
      try {
        Object parsed = JSONParser.parse(text);
        return parsed instanceof Map ? (Map<?, ?>)parsed : null;
      } catch (RuntimeException ex) {
        // Not a run
      }
    }
    return null;
  }

  static double getRunLength(HomePieceOfFurniture piece) {
    Map<?, ?> run = getRun(piece);
    return run != null && run.get("length") instanceof Number ? ((Number)run.get("length")).doubleValue() : 0;
  }

  /**
   * Joins the devices of a circuit by cables, from its panel to the closest device and from each
   * device to the closest one that isn't fed yet.
   */
  private void routeCircuit(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    routeCircuit(command, tally, notes, false);
  }

  /**
   * Counts a problem of a run as check_systems does: a warning in <code>counts [0]</code>, or an information
   * ([run_diagonal]) in <code>counts [1]</code>.
   */
  private static void countRunProblem(String problem, int [] counts) {
    counts [problem.startsWith("[run_diagonal]") ? 1 : 0]++;
  }

  /**
   * @param keepIfWorse if <code>true</code>, a circuit whose new cables would get more warnings of check_systems
   *          than the ones it has (an opening crossed on their level or on the one they go up to, a room they
   *          show in, a ceiling they hang under, an end away from its device), or as many warnings and more
   *          parts that follow no wall, keeps the ones it has
   * @return why the circuit kept its cables, or <code>null</code> if it was routed
   */
  private String routeCircuit(AssistantCommand command, int [] tally, List<String> notes, boolean keepIfWorse) throws IOException {
    String name = command.getString("circuit") != null ? command.getString("circuit").trim()
        : command.getString("name") != null ? command.getString("name").trim() : "";
    if (name.length() == 0) {
      throw new IOException("give the \"circuit\" to route");
    }
    List<Map<String, Object>> circuits = getCircuits();
    Map<String, Object> circuit = findCircuit(circuits, name);
    if (circuit != null) {
      // Its keepout and its strategy are kept with it, and used when it is routed again
      if (command.has("keepout") || command.has("strategy")) {
        getStrategy(command);
        for (String key : new String [] {"keepout", "strategy"}) {
          if (command.has(key)) {
            circuit.put(key, command.getParameters().get(key));
          }
        }
        changeHomeProperty(CIRCUITS_PROPERTY, AssistantShapeCommands.toJson(circuits));
      }
      if (!command.has("keepout") && circuit.get("keepout") != null || !command.has("strategy") && circuit.get("strategy") != null) {
        Map<String, Object> parameters = new LinkedHashMap<String, Object>(command.getParameters());
        for (String key : new String [] {"keepout", "strategy"}) {
          if (!parameters.containsKey(key) && circuit.get(key) != null) {
            parameters.put(key, circuit.get(key));
          }
        }
        command = new AssistantCommand(command.getAction(), parameters);
      }
    }
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : getDevices()) {
      if (name.equalsIgnoreCase(device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY))
          && !"panel".equals(getType(device).name)) {
        devices.add(device);
      }
    }
    if (devices.isEmpty()) {
      throw new IOException("no device is on the circuit \"" + name + "\"");
    }
    // The runs it already has are replaced
    List<Selectable> oldRuns = new ArrayList<Selectable>();
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = getRun(piece);
      if (run != null && name.equalsIgnoreCase(String.valueOf(run.get("circuit"))) && "assumed".equals(run.get("status"))
          && !Boolean.TRUE.equals(run.get("fixed"))) {
        oldRuns.add(piece);
      }
    }
    HomePieceOfFurniture panel = circuit != null && circuit.get("panel") != null ? findPieceById(String.valueOf(circuit.get("panel"))) : null;
    String size = command.getString("size") != null ? command.getString("size").trim()
        : circuit != null && getNumber(circuit, "amps", 15) >= 30 ? "10/2 NM"
        : circuit != null && getNumber(circuit, "amps", 15) >= 20 ? "12/2 NM" : "14/2 NM";
    String strategy = getStrategy(command);
    Map<Level, RunPlan> plans = new HashMap<Level, RunPlan>();
    // From the panel, on the level of the panel first
    List<HomePieceOfFurniture> left = new ArrayList<HomePieceOfFurniture>(devices);
    HomePieceOfFurniture last = panel;
    double total = 0;
    int count = 0;
    int straight = 0;
    int risers = 0;
    int around = 0;
    int otherWays = 0;
    List<String> problems = new ArrayList<String>();
    List<HomePieceOfFurniture> newRuns = new ArrayList<HomePieceOfFurniture>();
    if (last == null) {
      last = left.remove(0);
    }
    while (!left.isEmpty()) {
      HomePieceOfFurniture closest = null;
      double closestDistance = Double.MAX_VALUE;
      for (HomePieceOfFurniture device : left) {
        double distance = device.getLevel() != last.getLevel() ? 1E7 + Math.hypot(device.getX() - last.getX(), device.getY() - last.getY())
            : Math.abs(device.getX() - last.getX()) + Math.abs(device.getY() - last.getY());
        if (distance < closestDistance) {
          closestDistance = distance;
          closest = device;
        }
      }
      left.remove(closest);
      // The run is drawn on the lower of the levels of its two ends
      HomePieceOfFurniture lower = HomeDefects.getElevation(closest.getLevel()) < HomeDefects.getElevation(last.getLevel()) ? closest : last;
      HomePieceOfFurniture upper = lower == last ? closest : last;
      Level level = lower.getLevel();
      double rise = HomeDefects.getElevation(upper.getLevel()) - HomeDefects.getElevation(level);
      double height = getCeilingHeight(level, null) + 10;
      RunPlan plan = plans.get(level);
      if (plan == null) {
        List<Room> keptRooms = new ArrayList<Room>();
        plan = new RunPlan(level, getKeepout(command, level, keptRooms), keptRooms, false);
        plans.put(level, plan);
      }
      RunEnd from = getRunEnd(getAnchor(lower), lower);
      double [] upperAnchor = getAnchor(upper);
      RunEnd to;
      List<double []> upperPoints = new ArrayList<double []>();
      if (upper.getLevel() == level) {
        to = getRunEnd(upperAnchor, upper);
      } else if (getHostWall(upper.getProperty(HOST_PROPERTY)) != null) {
        // Up through the floor of the upper level, in the wall of the device, beside the door or the window
        // of that level that is under the device
        double [] foot = {upperAnchor [0], upperAnchor [1]};
        RunEnd upperEnd = getRunEnd(upperAnchor, upper);
        if (upperEnd.wall != null) {
          Wall wall = upperEnd.wall;
          double riser = getPlan(plans, command, upper.getLevel(), false).getRiser(wall, upperEnd.offset, height - rise, upperAnchor [2]);
          if (Math.abs(riser - upperEnd.offset) > 0.5) {
            foot = new double [] {upperAnchor [0] + (wall.getXEnd() - wall.getXStart()) / wall.getLength() * (riser - upperEnd.offset),
                                  upperAnchor [1] + (wall.getYEnd() - wall.getYStart()) / wall.getLength() * (riser - upperEnd.offset)};
            upperPoints.add(new double [] {upperAnchor [0], upperAnchor [1], upperAnchor [2] + rise});
          }
        }
        to = getRunEnd(new double [] {foot [0], foot [1], upperAnchor [2] + rise}, null);
        to.freeHeight = height;
        risers++;
      } else {
        // Up in the wall of the upper level the closest to the device, beside its doors and its windows as on
        // the lower level, then over its ceiling
        double over = rise + Math.max(getCeilingHeight(upper.getLevel(), null),
            getCeilingHeightAt(upper.getLevel(), upperAnchor [0], upperAnchor [1], null)) + 10;
        RunPlan upperPlan = getPlan(plans, command, upper.getLevel(), false);
        double [] foot = {upperAnchor [0], upperAnchor [1]};
        double [] above = null;
        double closestWall = Double.MAX_VALUE;
        boolean closestFree = false;
        for (Wall wall : upperPlan.walls) {
          double directionX = (wall.getXEnd() - wall.getXStart()) / wall.getLength();
          double directionY = (wall.getYEnd() - wall.getYStart()) / wall.getLength();
          double along = Math.max(0, Math.min(wall.getLength(),
              (upperAnchor [0] - wall.getXStart()) * directionX + (upperAnchor [1] - wall.getYStart()) * directionY));
          double x = wall.getXStart() + directionX * along;
          double y = wall.getYStart() + directionY * along;
          // Where the cable goes up in that wall: at the closest point, or at the side of the opening that is there
          double riser = upperPlan.getRiser(wall, along, height - rise, over - rise);
          boolean free = upperPlan.isRiserFree(wall, riser, height - rise, over - rise);
          double distance = Math.hypot(x - upperAnchor [0], y - upperAnchor [1]) + Math.abs(riser - along);
          if (free && !closestFree || free == closestFree && distance < closestWall) {
            closestWall = distance;
            closestFree = free;
            foot = new double [] {wall.getXStart() + directionX * riser, wall.getYStart() + directionY * riser};
            above = Math.abs(riser - along) > 0.5 ? new double [] {x, y} : null;
          }
        }
        to = getRunEnd(new double [] {foot [0], foot [1], over}, null);
        to.freeHeight = height;
        if (above != null) {
          // Over the opening along its wall, then square to it
          upperPoints.add(new double [] {above [0], above [1], over});
        }
        upperPoints.add(new double [] {upperAnchor [0], upperAnchor [1], over});
        upperPoints.add(new double [] {upperAnchor [0], upperAnchor [1], upperAnchor [2] + rise});
        risers++;
      }
      // A cable that goes up to an other level leaves the walls at the height of the ceiling: it doesn't
      // cross the open air of a room that is higher, as a vaulted room
      plan.openHeight = upper.getLevel() != level ? height : Double.NaN;
      List<double []> points;
      // On one level, just over the ceilings of the rooms on its way
      plan.fitCeilings = upper.getLevel() == level;
      try {
        points = strategy.equals("walls") ? routeRun(plan, from, to, height, 0) : null;
      } finally {
        plan.openHeight = Double.NaN;
        plan.fitCeilings = false;
      }
      boolean alongWalls = points != null;
      RunRoute levelsRoute = null;
      if (points == null && strategy.equals("walls") && upper.getLevel() != level) {
        // In a wall that stands on the two levels, then along the walls of the upper one
        levelsRoute = routeEnds(command, "electrical.power", true, true, level, getRunEnd(getAnchor(lower), lower),
            upper.getLevel(), getRunEnd(upperAnchor, upper), 0, 1, 0, 1, plans);
        if (levelsRoute != null && levelsRoute.alongWalls) {
          points = levelsRoute.points;
          upperPoints.clear();
          around++;
        } else {
          levelsRoute = null;
        }
      }
      if (points == null) {
        // Straight across, over the ceilings on its way, the one of a vaulted room too
        double across = Math.max(height, Math.max(getClearHeight(level, from.point [0], from.point [1], to.point [0], from.point [1]),
            getClearHeight(level, to.point [0], from.point [1], to.point [0], to.point [1])));
        points = route(from.point, to.point, across, 0);
        if (strategy.equals("walls")) {
          straight++;
        }
      }
      points.addAll(upperPoints);
      // Under the roof where it comes lower than the way
      RunPlan upperPlan = upper.getLevel() != level ? getPlan(plans, command, upper.getLevel(), false) : null;
      List<double []> unfitted = points;
      points = fitUnderRoofs(points, plan, upperPlan, rise, 1, null);
      if (points != unfitted && alongWalls) {
        // An other way if under the roof it crosses a door or a window, or shows in a room
        Set<Wall> trouble = newWallSet();
        double shown = getShownLength(points, plan, upperPlan, rise, 0, true, trouble, null);
        double before = getShownLength(unfitted, plan, upperPlan, rise, 0, false, null, null);
        Set<Wall> avoided = newWallSet();
        for (int pass = 0; shown > before + 10 && pass < 3 && avoided.addAll(trouble); pass++) {
          List<double []> other;
          plan.avoidedWalls = avoided;
          plan.openHeight = upper.getLevel() != level ? height : Double.NaN;
          plan.fitCeilings = upper.getLevel() == level;
          try {
            other = routeRun(plan, from, to, height, 0);
          } finally {
            plan.avoidedWalls = null;
            plan.openHeight = Double.NaN;
            plan.fitCeilings = false;
          }
          if (other == null) {
            break;
          }
          other.addAll(upperPoints);
          other = fitUnderRoofs(other, plan, upperPlan, rise, 1, null);
          trouble = newWallSet();
          if (getShownLength(other, plan, upperPlan, rise, 0, true, trouble, null) <= before + 1) {
            points = other;
            otherWays++;
            break;
          }
        }
      }
      if (lower != last) {
        Collections.reverse(points);
      }
      AssistantSymbols.Type type = getType(closest);
      HomePieceOfFurniture piece = createRun(level, points,
          AssistantDevices.isLight(type) || AssistantDevices.isSwitch(type) ? "electrical.lighting" : "electrical.power",
          size, null, name, "assumed", last, closest);
      newRuns.add(piece);
      count++;
      total += getRunLength(piece);
      last = closest;
    }
    // Checked as check_systems does, on the level of each cable and on the one it goes up to
    Map<Level, RunPlan> checkPlans = new HashMap<Level, RunPlan>(plans);
    if (keepIfWorse && !oldRuns.isEmpty()) {
      // Routed again because a device moved: not for a way with more warnings than the one it has
      int [] newCounts = new int [2];
      List<String> newWarnings = new ArrayList<String>();
      List<String> newInfos = new ArrayList<String>();
      for (HomePieceOfFurniture piece : newRuns) {
        // The new cables aren't in the home and have no id yet: what is wrong is told without them
        String label = describe(piece) + " ";
        for (String problem : getRunCheck(piece, checkPlans)) {
          countRunProblem(problem, newCounts);
          int index = problem.indexOf(label);
          String text = index >= 0 ? problem.substring(0, index) + problem.substring(index + label.length()) : problem;
          (problem.startsWith("[run_diagonal]") ? newInfos : newWarnings).add(text);
        }
      }
      if (newCounts [0] > 0) {
        int [] oldCounts = new int [2];
        for (Selectable oldRun : oldRuns) {
          for (String problem : getRunCheck((HomePieceOfFurniture)oldRun, checkPlans)) {
            // Their ends away from the device that moved are why they are routed again
            if (!problem.startsWith("[run_detached]")) {
              countRunProblem(problem, oldCounts);
            }
          }
        }
        boolean tie = newCounts [0] == oldCounts [0];
        if (newCounts [0] > oldCounts [0] || tie && newCounts [1] > oldCounts [1]) {
          if (tie) {
            newWarnings.addAll(newInfos);
          }
          return "its new way " + join(newWarnings, " and ")
              + (circuit != null && circuit.get("keepout") != null ? "" : "; it has no keepout kept with it: modify_circuit with \"name\":\""
                  + name + "\" and \"keepout\":[\"a room\"] gives it one")
              + ", then route_circuit with \"circuit\":\"" + name + "\" routes it";
        }
      }
    }
    if (!oldRuns.isEmpty()) {
      this.executor.beginTurnUpdate();
      this.homeController.getPlanController().deleteItems(oldRuns);
      tally [5] += oldRuns.size();
    }
    for (HomePieceOfFurniture piece : newRuns) {
      this.executor.getShapeCommands().add(piece);
      tally [0]++;
    }
    if (!oldRuns.isEmpty()) {
      // Cables replaced, not only added
      this.executor.postEditName();
    }
    // The cables get their ids before what is to look at names them, as check_systems will
    HomeItemIds.ensureIds(this.home);
    for (HomePieceOfFurniture piece : newRuns) {
      problems.addAll(getRunCheck(piece, checkPlans));
    }
    notes.add("Routed the circuit \"" + name + "\": " + count + (count == 1 ? " cable " : " cables ") + size + ", " + format(total / 100)
        + " m, " + (panel != null ? "from the panel " + describe(panel) + " " : "")
        + "from device to device, " + (strategy.equals("walls")
            ? "up in the walls beside the doors and the windows, then along the walls over the ceiling; a light of a ceiling is "
                + "joined straight from the closest wall, or from the light before it"
            : "up in the walls and straight across over the ceiling")
        + (command.has("keepout") ? "; it keeps out of what \"keepout\" lists, which is kept with the circuit" : "")
        + (risers > 0 ? "; " + risers + (risers == 1 ? " cable goes" : " cables go") + " up through the floor to the level above" : "")
        + (around > 0 ? "; " + around + " of them in a wall that stands on the two levels, then along the walls of the upper one, "
            + "as the open air of a room with a higher ceiling isn't a way" : "")
        + (straight > 0 ? "; " + straight + (straight == 1 ? " cable goes" : " cables go") + " straight across, as the walls don't join its ends" : "")
        + (otherWays > 0 ? "; " + otherWays + (otherWays == 1 ? " cable takes" : " cables take") + " an other way than the shortest one, "
            + "as under a roof that one would cross a door or a window, or show in a room" : "")
        + (oldRuns.isEmpty() ? "" : "; its " + oldRuns.size() + " assumed runs were replaced")
        + ". They are assumed runs, where a cable may be, not where it is: add_run with \"points\" draws one that was seen"
        + (problems.isEmpty() ? "" : ". To look at: " + join(problems, "; ")));
    return null;
  }

  /**
   * Returns the materials of the systems: the devices by type and plate, and the runs by system and size.
   */
  AssistantScheduleCommands.Table createMaterialsSchedule(List<Level> levels) {
    AssistantScheduleCommands.Table table = new AssistantScheduleCommands.Table("Materials of the building systems",
        "Item", "System", "Size or plate", "Count", "Length (m)");
    Map<String, double []> rows = new TreeMap<String, double []>();
    for (HomePieceOfFurniture device : getDevices()) {
      if (levels == null || levels.contains(device.getLevel())) {
        AssistantSymbols.Type type = getType(device);
        String plate = AssistantDevices.hasPlate(type)
            ? (device.getProperty(PLATE_PROPERTY) != null ? device.getProperty(PLATE_PROPERTY) : "white") + " plate, "
                + (device.getProperty(GANG_PROPERTY) != null ? device.getProperty(GANG_PROPERTY) : "1") + " gang" : "-";
        String key = "1|" + type.label + "|" + AssistantDevices.getSystem(type) + "|" + plate;
        double [] row = rows.get(key);
        if (row == null) {
          rows.put(key, row = new double [2]);
        }
        row [0]++;
      }
    }
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    double total = 0;
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = getRun(piece);
      if (run != null && (levels == null || levels.contains(piece.getLevel()))) {
        String key = "2|" + (String.valueOf(run.get("system")).startsWith("electrical")
                || String.valueOf(run.get("system")).startsWith("lowvoltage") ? "Cable"
            : String.valueOf(run.get("system")).startsWith("hvac") ? "Duct" : "Pipe")
            + ("hot".equals(run.get("temperature")) ? ", hot" : "cold".equals(run.get("temperature")) ? ", cold" : "")
            + "|" + run.get("system") + "|" + run.get("size");
        double [] row = rows.get(key);
        if (row == null) {
          rows.put(key, row = new double [2]);
        }
        row [0]++;
        row [1] += getRunLength(piece) / 100;
        total += getRunLength(piece) / 100;
      }
    }
    for (Map.Entry<String, double []> row : rows.entrySet()) {
      String [] key = row.getKey().split("\\|");
      table.rows.add(new String [] {key [1], key [2], key [3], String.valueOf((int)row.getValue() [0]),
          row.getValue() [1] > 0 ? format(row.getValue() [1]) : "-"});
    }
    table.remarks.add("Runs: " + format(total) + " m in all, measured along their way without waste: add 10 to 15 % to buy");
    return table;
  }

  // ---- Rooms ----

  Room getRoom(String token) throws IOException {
    HomeObject item = HomeItemIds.find(this.home, token.trim());
    if (item instanceof Room) {
      return (Room)item;
    }
    for (Room room : this.home.getRooms()) {
      if (token.trim().equalsIgnoreCase(room.getName())) {
        return room;
      }
    }
    throw new IOException("no room has the id or the name \"" + token + "\"");
  }

  private List<Room> getRooms(AssistantCommand command, boolean required) throws IOException {
    List<Room> rooms = new ArrayList<Room>();
    if (command.getString("room") != null && !(command.getParameters().get("room") instanceof List)) {
      rooms.add(getRoom(command.getString("room")));
    } else if (command.has("rooms") || command.has("room")) {
      for (String token : command.getStringList(command.has("rooms") ? "rooms" : "room")) {
        rooms.add(getRoom(token));
      }
    } else {
      for (Selectable item : this.executor.resolveTargets(command)) {
        if (item instanceof Room) {
          rooms.add((Room)item);
        }
      }
    }
    if (rooms.isEmpty() && required) {
      throw new IOException("give the room with \"room\":\"R#\"");
    }
    return rooms;
  }

  private static boolean matches(Room room, String words) {
    return room.getName() != null && room.getName().toLowerCase(Locale.ENGLISH).matches(".*(" + words + ").*");
  }

  /**
   * Returns <code>true</code> if a room is a bathroom, where the outlets are asked for by the basins
   * and not along the walls.
   */
  private static boolean isBathroom(Room room) {
    return matches(room, "bath|shower|powder|toilet|\\bwc\\b|restroom|ensuite|en-suite|lavatory");
  }

  private static boolean isWetRoom(Room room) {
    return matches(room, "bath|shower|powder|toilet|wc|restroom|kitchen|laundry|utility|garage|mud");
  }

  /**
   * Returns the devices of a room.
   */
  private List<HomePieceOfFurniture> getDevices(Room room) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : getDevices()) {
      if (device.getLevel() == room.getLevel() && room.containsPoint(device.getX(), device.getY(), 1)) {
        devices.add(device);
      }
    }
    return devices;
  }

  /**
   * Returns the furniture that stands in front of a point of a wall at a height, hiding a device there.
   */
  private HomePieceOfFurniture getCover(Level level, double x, double y, double height, HomePieceOfFurniture except) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    for (HomePieceOfFurniture piece : pieces) {
      if (piece != except && piece.isVisible() && piece.getLevel() == level && !piece.isDoorOrWindow() && getType(piece) == null
          && piece.getProperty(AssistantCommandExecutor.STRUCTURE_PROPERTY) == null
          && piece.getElevation() < height - 2 && piece.getElevation() + piece.getHeight() > height + 2
          && piece.containsPoint((float)x, (float)y, 0)) {
        return piece;
      }
    }
    return null;
  }

  /**
   * Returns the parts {from, to} of a wall side that a room faces where a device can stand at a height:
   * what is left once the doors, and the windows that come down to that height, are taken out.
   */
  /**
   * Returns {wall, whether it's on its left side, distance from its start} of a device that stands on a wall, or <code>null</code>.
   */
  private Object [] getOutletPlace(HomePieceOfFurniture device) {
    AssistantSymbols.Type type = getType(device);
    String host = device.getProperty(HOST_PROPERTY);
    Wall wall = getHostWall(host);
    if (type == null || !AssistantDevices.isOutlet(type) || wall == null) {
      return null;
    }
    try {
      String [] values = host.split(";");
      return new Object [] {wall, Boolean.valueOf("left".equals(values [1])), Double.valueOf(values [2])};
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Returns the distance along the walls from a point of a wall space to an outlet: on the same wall
   * space, or around the corners where wall spaces meet up to the one of the outlet, as wall space
   * continues around corners. A door between them makes it infinite.
   * @param outletPlace {wall, whether it's on its left side, distance from its start}
   */
  private static double getDistanceAlongWalls(HomeQuantities.Facing facing, double [] space, double at, Object [] outletPlace,
                                              List<HomeQuantities.Facing> facings, double height) {
    return getDistanceAlongWalls(facing, space, at, outletPlace, facings, height, 900, new ArrayList<String>());
  }

  /**
   * @param budget  the distance in cm beyond which an outlet is of no use
   * @param visited the wall spaces already followed
   */
  private static double getDistanceAlongWalls(HomeQuantities.Facing facing, double [] space, double at, Object [] outletPlace,
                                              List<HomeQuantities.Facing> facings, double height, double budget,
                                              List<String> visited) {
    Wall outletWall = (Wall)outletPlace [0];
    boolean outletLeft = ((Boolean)outletPlace [1]).booleanValue();
    double outletOffset = ((Double)outletPlace [2]).doubleValue();
    if (facing.wallQuantity.wall == outletWall && facing.left == outletLeft
        && outletOffset >= space [0] - CASING - 1 && outletOffset <= space [1] + CASING + 1) {
      return Math.abs(at - outletOffset);
    }
    if (visited.size() >= 8) {
      return Double.MAX_VALUE;
    }
    visited.add(System.identityHashCode(facing.wallQuantity.wall) + (facing.left ? "L" : "R") + Math.round(space [0]));
    double best = Double.MAX_VALUE;
    for (double end : space) {
      if (Math.abs(end - facing.start) > 2 && Math.abs(end - facing.end) > 2 || Math.abs(at - end) > budget) {
        // A door ends this wall space, or the corner is too far
        continue;
      }
      double [] corner = getPlaceOnWall(facing.wallQuantity.wall, end, facing.left, 0);
      for (HomeQuantities.Facing other : facings) {
        if (other == facing || other.wallQuantity.wall == facing.wallQuantity.wall && other.left == facing.left) {
          continue;
        }
        for (double [] otherSpace : getWallSpaces(other, height)) {
          if (visited.contains(System.identityHashCode(other.wallQuantity.wall) + (other.left ? "L" : "R") + Math.round(otherSpace [0]))) {
            continue;
          }
          for (double otherEnd : otherSpace) {
            if (Math.abs(otherEnd - other.start) > 2 && Math.abs(otherEnd - other.end) > 2) {
              continue;
            }
            double [] otherCorner = getPlaceOnWall(other.wallQuantity.wall, otherEnd, other.left, 0);
            if (Math.hypot(corner [0] - otherCorner [0], corner [1] - otherCorner [1]) < 35) {
              double beyond = getDistanceAlongWalls(other, otherSpace, otherEnd, outletPlace, facings, height,
                  budget - Math.abs(at - end), new ArrayList<String>(visited));
              if (beyond < Double.MAX_VALUE) {
                best = Math.min(best, Math.abs(at - end) + beyond);
              }
            }
          }
        }
      }
    }
    return best;
  }

  private static List<double []> getWallSpaces(HomeQuantities.Facing facing, double height) {
    List<double []> spaces = new ArrayList<double []>();
    spaces.add(new double [] {facing.start, facing.end});
    for (HomeQuantities.Opening opening : facing.wallQuantity.openings) {
      if (Double.isNaN(opening.start) || !(opening.bottom < height + 10 && opening.top > height - 10)) {
        continue;
      }
      double from = opening.start - CASING;
      double to = opening.end + CASING;
      for (int i = spaces.size() - 1; i >= 0; i--) {
        double [] space = spaces.get(i);
        if (to <= space [0] || from >= space [1]) {
          continue;
        }
        spaces.remove(i);
        if (from > space [0]) {
          spaces.add(i, new double [] {space [0], from});
        }
        if (to < space [1]) {
          spaces.add(from > space [0] ? i + 1 : i, new double [] {to, space [1]});
        }
      }
    }
    return spaces;
  }

  /**
   * A device that the layout of a room proposes.
   */
  private static final class Proposal {
    AssistantSymbols.Type type;
    Wall                  wall;
    boolean               left;
    double                offset;
    double                x;
    double                y;
    double                angle;
    double                height = Double.NaN;
    String                reason;
    String                style;
    /** "load" for an outlet that the GFCI before it protects. */
    String                gfci;
    HomePieceOfFurniture  piece;
  }

  /** The words of the name of a piece that hangs on a wall or stands on a fixture, and isn't a fixture. */
  private static final String ACCESSORY_WORDS = ".*(holder|paper|brush|roll|dispenser|seat|lid|cover|mat\\b|rug|rack|\\bbar\\b|ring|hook|"
      + "mirror|faucet|\\btap\\b|mixer|shelf|caddy|curtain|\\brod\\b|towel|soap|sign|sticker|light|lamp|plunger|bin\\b|basket|"
      + "hose|door|screen|head|valve|trim|handle|cabinet light).*";

  /**
   * Returns the kind of fixture a piece is, from its name, its size and where it stands: sink, toilet,
   * washer, dryer, range, tub, shower or cold (an appliance fed with cold water), or <code>null</code>.
   * A piece named after a fixture that is too small to be one, as a toilet paper holder, isn't one.
   */
  static String getFixtureKind(HomePieceOfFurniture piece) {
    if (piece.getName() == null || piece.isDoorOrWindow() || piece instanceof HomeLight) {
      return null;
    }
    String name = piece.getName().toLowerCase(Locale.ENGLISH);
    double width = Math.max(piece.getWidth(), piece.getDepth());
    double depth = Math.min(piece.getWidth(), piece.getDepth());
    boolean accessory = name.matches(ACCESSORY_WORDS);
    if (name.matches(".*(toilet|\\bwc\\b|water closet).*")) {
      // A toilet stands on the floor or hangs low, and is 30 cm wide at least
      return !accessory && depth >= 28 && width >= 40 && piece.getElevation() < 45 && piece.getHeight() >= 30 ? "toilet" : null;
    } else if (name.matches(".*(washing machine|\\bwasher\\b|clothes washer).*") && !name.contains("dish")) {
      return !accessory && depth >= 40 ? "washer" : null;
    } else if (name.matches(".*\\bdryer\\b.*") && !name.matches(".*(hair|hand|towel|rack|line).*")) {
      return depth >= 40 ? "dryer" : null;
    } else if (name.matches(".*(sink|vanity|lavatory|washbasin|basin).*")) {
      return !accessory && depth >= 25 && width >= 30 ? "sink" : null;
    } else if (name.matches(".*(bathtub|\\btub\\b).*")) {
      return !accessory && width >= 100 ? "tub" : null;
    } else if (name.matches(".*shower.*")) {
      return !accessory && depth >= 60 ? "shower" : null;
    } else if (name.matches(".*(dishwasher|ice maker|refrigerator|fridge).*")) {
      return depth >= 40 ? "cold" : null;
    } else if (name.matches(".*(\\brange\\b|cooker|\\bstove\\b|\\boven\\b).*") && !name.matches(".*(hood|microwave|toaster).*")) {
      return depth >= 45 && piece.getElevation() < 30 ? "range" : null;
    }
    return null;
  }

  /**
   * Returns <code>true</code> if a piece lights a room from its ceiling or high on a wall: a light, or
   * a piece named as one, that hangs over 150 cm.
   */
  private static boolean isLightFixture(HomePieceOfFurniture piece) {
    if (getType(piece) != null) {
      return AssistantDevices.isLight(getType(piece));
    } else if (piece.isDoorOrWindow() || piece.getElevation() + piece.getHeight() < 170) {
      return false;
    }
    String name = piece.getName() != null ? piece.getName().toLowerCase(Locale.ENGLISH) : "";
    return piece instanceof HomeLight && piece.getElevation() > 120
        || name.matches(".*(chandelier|pendant|ceiling light|ceiling lamp|light fixture|sconce|ceiling fan|\\blight\\b|luminaire|"
            + "track light|spotlight|downlight|lantern).*") && piece.getElevation() > 120;
  }

  private Proposal propose(AssistantSymbols.Type type, HomeQuantities.Facing facing, double offset, String reason) {
    Proposal proposal = new Proposal();
    proposal.type = type;
    proposal.wall = facing.wallQuantity.wall;
    proposal.left = facing.left;
    proposal.offset = offset;
    double [] place = getPlaceOnWall(proposal.wall, offset, facing.left, type.depth);
    proposal.x = place [0];
    proposal.y = place [1];
    proposal.angle = place [2];
    proposal.reason = reason;
    return proposal;
  }

  private static Proposal propose(AssistantSymbols.Type type, double x, double y, String reason) {
    Proposal proposal = new Proposal();
    proposal.type = type;
    proposal.x = x;
    proposal.y = y;
    proposal.reason = reason;
    return proposal;
  }

  /**
   * Returns <code>true</code> if a device of one of some types stands less than <code>distance</code> cm from a point.
   */
  private static boolean hasDeviceNear(List<HomePieceOfFurniture> devices, List<Proposal> proposals, double x, double y,
                                       double distance, String... types) {
    List<String> names = Arrays.asList(types);
    for (HomePieceOfFurniture device : devices) {
      if (names.contains(getType(device).name) && Math.hypot(device.getX() - x, device.getY() - y) < distance) {
        return true;
      }
    }
    for (Proposal proposal : proposals) {
      if (names.contains(proposal.type.name) && Math.hypot(proposal.x - x, proposal.y - y) < distance) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns a point in the middle of a room: its center if it's in the room, else the middle of the
   * longest run of the room along the line through its center.
   */
  private static double [] getMiddle(Room room) {
    float [][] points = room.getPoints();
    float minX = Float.MAX_VALUE;
    float minY = Float.MAX_VALUE;
    float maxX = -Float.MAX_VALUE;
    float maxY = -Float.MAX_VALUE;
    for (float [] point : points) {
      minX = Math.min(minX, point [0]);
      minY = Math.min(minY, point [1]);
      maxX = Math.max(maxX, point [0]);
      maxY = Math.max(maxY, point [1]);
    }
    double x = (minX + maxX) / 2;
    double y = (minY + maxY) / 2;
    if (room.containsPoint((float)x, (float)y, 0)) {
      return new double [] {x, y, minX, minY, maxX, maxY};
    }
    double bestStart = Double.NaN;
    double bestLength = 0;
    double start = Double.NaN;
    for (double runX = minX; runX <= maxX + 5; runX += 5) {
      boolean inside = runX <= maxX && room.containsPoint((float)runX, (float)y, 0);
      if (inside && Double.isNaN(start)) {
        start = runX;
      } else if (!inside && !Double.isNaN(start)) {
        if (runX - start > bestLength) {
          bestLength = runX - start;
          bestStart = start;
        }
        start = Double.NaN;
      }
    }
    return new double [] {Double.isNaN(bestStart) ? x : bestStart + bestLength / 2, y, minX, minY, maxX, maxY};
  }

  private double getCeilingHeight(Room room) {
    double height = AssistantCeilingCommands.getCeilingHeight(room);
    return !Double.isNaN(height) ? height : getCeilingHeight(room.getLevel(), null);
  }

  /**
   * Returns the devices the usual rules put in a room, without the ones it already has.
   */
  private List<Proposal> getProposals(Room room, List<String> systems, List<String> remarks) {
    List<Proposal> proposals = new ArrayList<Proposal>();
    List<HomePieceOfFurniture> devices = getDevices(room);
    List<HomeQuantities.Facing> facings = new HomeQuantities(this.home).getFacings(room);
    boolean outdoors = HomeDefects.isOutdoorRoom(this.home, room);
    boolean electrical = systems == null || systems.contains("electrical");
    boolean plumbing = systems == null || systems.contains("plumbing");
    List<HomePieceOfFurniture> roomPieces = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> allPieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), allPieces);
    for (HomePieceOfFurniture piece : allPieces) {
      if (piece.getLevel() == room.getLevel() && piece.isVisible() && getType(piece) == null && getRun(piece) == null
          && room.containsPoint(piece.getX(), piece.getY(), 0)) {
        roomPieces.add(piece);
      }
    }
    if (electrical && !outdoors) {
      // Outlets: no point of a wall space farther than 183 cm from one
      boolean wet = isWetRoom(room);
      AssistantSymbols.Type outlet = AssistantSymbols.getType("outlet");
      String [] outletTypes = {"outlet", "double_outlet", "gfci_outlet", "usb_outlet", "weatherproof_outlet", "outlet_240"};
      // Over the counters of a kitchen: no point of a counter farther than 61 cm from an outlet
      if (matches(room, "kitchen")) {
        AssistantSymbols.Type counterOutlet = outlet;
        for (HomePieceOfFurniture piece : roomPieces) {
          if (piece.getName() == null
              || !piece.getName().toLowerCase(Locale.ENGLISH).matches(".*(counter|worktop|base cabinet|kitchen cabinet|sink cabinet|base unit).*")
              || piece.getElevation() + piece.getHeight() > 110) {
            continue;
          }
          for (HomeQuantities.Facing facing : facings) {
            Wall wall = facing.wallQuantity.wall;
            double length = wall.getLength();
            double dx = (wall.getXEnd() - wall.getXStart()) / length;
            double dy = (wall.getYEnd() - wall.getYStart()) / length;
            double along = (piece.getX() - wall.getXStart()) * dx + (piece.getY() - wall.getYStart()) * dy;
            double distance = Math.abs((piece.getX() - wall.getXStart()) * dy - (piece.getY() - wall.getYStart()) * dx);
            // The size of the piece along the wall
            double parallel = Math.abs(Math.cos(piece.getAngle()) * dx + Math.sin(piece.getAngle()) * dy);
            double size = parallel > 0.7 ? piece.getWidth() : piece.getDepth();
            double depth = parallel > 0.7 ? piece.getDepth() : piece.getWidth();
            if (distance > wall.getThickness() / 2 + depth / 2 + 8 || along - size / 2 < facing.start - 2 || along + size / 2 > facing.end + 2
                || size < 30) {
              continue;
            }
            int count = (int)Math.ceil(size / 122 - 1E-6);
            double counterHeight = Math.round(Math.max(107, piece.getElevation() + piece.getHeight() + 15));
            for (int i = 0; i < count; i++) {
              Proposal proposal = propose(counterOutlet, facing, along - size / 2 + (i + 0.5) * size / count,
                  "over the counter " + describe(piece));
              proposal.height = counterHeight;
              boolean taken = false;
              for (Proposal other : proposals) {
                taken |= other.height > 85 && Math.hypot(other.x - proposal.x, other.y - proposal.y) < 61;
              }
              for (HomePieceOfFurniture device : devices) {
                taken |= AssistantDevices.isOutlet(getType(device)) && device.getElevation() > 85
                    && Math.hypot(device.getX() - proposal.x, device.getY() - proposal.y) < 61;
              }
              if (!taken) {
                proposals.add(proposal);
              }
            }
            break;
          }
        }
      }
      if (isBathroom(room)) {
        // In a bathroom, an outlet by each basin, over its vanity
        for (HomePieceOfFurniture piece : roomPieces) {
          Object [] behind = "sink".equals(getFixtureKind(piece)) ? getFacingBehind(facings, piece) : null;
          if (behind != null) {
            HomeQuantities.Facing facing = (HomeQuantities.Facing)behind [0];
            double top = piece.getElevation() + piece.getHeight();
            // Beside the basin rather than over its faucet, if the vanity is wide enough
            double along = ((Double)behind [1]).doubleValue();
            double half = Math.max(piece.getWidth(), piece.getDepth()) / 2;
            double offset = half >= 40 ? along + half - 15 : along + half + 15;
            if (offset > facing.end - 10) {
              offset = half >= 40 ? along - half + 15 : along - half - 15;
            }
            offset = Math.max(facing.start + 5, Math.min(facing.end - 5, offset));
            Proposal proposal = propose(outlet, facing, offset, "by the basin " + describe(piece));
            proposal.height = Math.round(Math.max(107, Math.min(130, top + 15)));
            proposal.reason += ", " + format(proposal.height) + " cm high over its top (" + format(top) + " cm)";
            boolean taken = false;
            for (HomePieceOfFurniture device : devices) {
              taken |= AssistantDevices.isOutlet(getType(device)) && Math.hypot(device.getX() - piece.getX(), device.getY() - piece.getY()) < 120;
            }
            if (!taken && !hasDeviceNear(devices, proposals, proposal.x, proposal.y, 60, outletTypes)) {
              proposals.add(proposal);
            }
          }
        }
        boolean anyOutlet = false;
        for (Proposal proposal : proposals) {
          anyOutlet |= AssistantDevices.isOutlet(proposal.type);
        }
        for (HomePieceOfFurniture device : devices) {
          anyOutlet |= AssistantDevices.isOutlet(getType(device));
        }
        if (!anyOutlet) {
          remarks.add("no basin was found in the room: no outlet was placed (a bathroom takes one by each basin, not along its walls)");
        }
      }
      // Along the walls, the longest wall spaces first: a short one beside a corner may be in reach of
      // the outlet of the wall around that corner, as wall space continues around a corner
      List<Object []> wallSpaces = new ArrayList<Object []>();
      for (HomeQuantities.Facing facing : isBathroom(room) ? Collections.<HomeQuantities.Facing>emptyList() : facings) {
        for (double [] space : getWallSpaces(facing, outlet.height)) {
          if (space [1] - space [0] >= MIN_WALL_SPACE) {
            wallSpaces.add(new Object [] {facing, space});
          }
        }
      }
      Collections.sort(wallSpaces, new java.util.Comparator<Object []>() {
          public int compare(Object [] space1, Object [] space2) {
            return Double.compare(((double [])space2 [1]) [1] - ((double [])space2 [1]) [0], ((double [])space1 [1]) [1] - ((double [])space1 [1]) [0]);
          }
        });
      for (Object [] wallSpace : wallSpaces) {
        HomeQuantities.Facing facing = (HomeQuantities.Facing)wallSpace [0];
        {
          double [] space = (double [])wallSpace [1];
          double length = space [1] - space [0];
          // In reach of the outlets placed so far, measured along the walls
          List<Object []> placed = new ArrayList<Object []>();
          for (HomePieceOfFurniture device : devices) {
            Object [] place = getOutletPlace(device);
            if (place != null) {
              placed.add(place);
            }
          }
          for (Proposal proposal : proposals) {
            if (AssistantDevices.isOutlet(proposal.type) && proposal.wall != null) {
              placed.add(new Object [] {proposal.wall, Boolean.valueOf(proposal.left), Double.valueOf(proposal.offset)});
            }
          }
          double worst = 0;
          for (double at = space [0]; at <= space [1] + 0.01 && !placed.isEmpty(); at += 10) {
            double closest = Double.MAX_VALUE;
            for (Object [] place : placed) {
              closest = Math.min(closest, getDistanceAlongWalls(facing, space, at, place, facings, outlet.height));
            }
            worst = Math.max(worst, closest);
          }
          if (!placed.isEmpty() && worst <= OUTLET_REACH) {
            remarks.add("the wall space of " + format(length) + " cm of " + getId(facing.wallQuantity.wall) + " gets no outlet: every "
                + "point of it is " + format(Math.round(worst)) + " cm at most along the walls from an outlet, around the corner");
            continue;
          }
          int count = (int)Math.ceil(length / (2 * OUTLET_REACH) - 1E-6);
          for (int i = 0; i < count; i++) {
            Proposal proposal = propose(outlet, facing, space [0] + (i + 0.5) * length / count,
                "wall space of " + format(length) + " cm");
            // Over the counter or the vanity that stands there, not behind it
            HomePieceOfFurniture counter = getCover(room.getLevel(), proposal.x, proposal.y, outlet.height, null);
            if (counter != null && counter.getElevation() + counter.getHeight() >= 70 && counter.getElevation() + counter.getHeight() <= 110) {
              proposal.height = Math.round(Math.max(107, counter.getElevation() + counter.getHeight() + 15));
              proposal.reason += ", " + format(proposal.height) + " cm high over " + describe(counter)
                  + " (" + format(counter.getElevation() + counter.getHeight()) + " cm)";
            }
            // Not beside an outlet of the same wall space, or of the one around the corner
            boolean near = false;
            for (Object [] place : placed) {
              near |= getDistanceAlongWalls(facing, space, proposal.offset, place, facings, outlet.height) < OUTLET_REACH * 0.6;
            }
            for (HomePieceOfFurniture device : devices) {
              // An outlet that stands on no wall, by its distance in the room
              near |= getType(device) != null && AssistantDevices.isOutlet(getType(device)) && getOutletPlace(device) == null
                  && Math.hypot(device.getX() - proposal.x, device.getY() - proposal.y) < OUTLET_REACH * 0.6;
            }
            if (!near) {
              proposals.add(proposal);
            }
          }
        }
      }
      // The outlet of an electric dryer or of a range: 240 V, on a circuit of its own
      for (HomePieceOfFurniture piece : roomPieces) {
        String kind = getFixtureKind(piece);
        if (!"dryer".equals(kind) && !"range".equals(kind)) {
          continue;
        }
        Object [] behind = getFacingBehind(facings, piece);
        if (behind == null) {
          remarks.add("no wall of the room is behind " + describe(piece) + ": its 240 V outlet wasn't placed");
          continue;
        }
        Proposal proposal = propose(AssistantSymbols.getType("outlet_240"), (HomeQuantities.Facing)behind [0],
            ((Double)behind [1]).doubleValue(), "behind " + describe(piece) + ": an electric " + kind + " takes 240 V on its own "
            + ("dryer".equals(kind) ? "30" : "40 or 50") + " A 2-pole circuit (add_circuit with \"amps\" and \"poles\":2; a gas one "
            + "takes a 120 V outlet: modify_device with \"type\":\"outlet\")");
        for (int i = proposals.size() - 1; i >= 0; i--) {
          // In place of the outlet of the wall space behind it
          if (proposals.get(i).wall != null && Double.isNaN(proposals.get(i).height)
              && Math.hypot(proposals.get(i).x - proposal.x, proposals.get(i).y - proposal.y) < 90) {
            proposals.remove(i);
          }
        }
        if (!hasDeviceNear(devices, proposals, proposal.x, proposal.y, 120, "outlet_240")) {
          proposals.add(proposal);
        }
      }
      if (wet) {
        // One GFCI outlet first, which protects the others of the room from its load side
        boolean protectedRoom = false;
        for (HomePieceOfFurniture device : devices) {
          protectedRoom |= "gfci_outlet".equals(getType(device).name);
        }
        Proposal first = null;
        for (Proposal proposal : proposals) {
          if ("outlet".equals(proposal.type.name)) {
            if (first == null && !protectedRoom) {
              first = proposal;
              proposal.type = AssistantSymbols.getType("gfci_outlet");
              proposal.reason += "; the GFCI of the room";
            } else {
              proposal.gfci = "load";
              proposal.reason += "; protected from the load side of " + (first != null ? "that GFCI" : "the GFCI the room has");
            }
          }
        }
      }
      // Switches: at the latch side of each door
      List<Object []> doors = new ArrayList<Object []>();
      for (HomeQuantities.Facing facing : facings) {
        for (HomeQuantities.Opening opening : facing.wallQuantity.openings) {
          if (!Double.isNaN(opening.start) && opening.start >= facing.start - 1 && opening.end <= facing.end + 1
              && AssistantScheduleCommands.isDoor(opening.piece)) {
            doors.add(new Object [] {facing, opening});
          }
        }
      }
      AssistantSymbols.Type switchType = AssistantSymbols.getType(doors.size() >= 2 ? "three_way_switch" : "switch");
      List<Proposal> switches = new ArrayList<Proposal>();
      boolean hasSwitch = false;
      for (HomePieceOfFurniture device : devices) {
        hasSwitch |= AssistantDevices.isSwitch(getType(device));
      }
      for (Object [] door : doors) {
        HomeQuantities.Facing facing = (HomeQuantities.Facing)door [0];
        HomeQuantities.Opening opening = (HomeQuantities.Opening)door [1];
        double [] beside = getPlaceBesideDoor(facing.wallQuantity.wall, opening.piece, SWITCH_DISTANCE, facing.start, facing.end);
        if (beside == null) {
          remarks.add("no room for a switch beside the door " + getId(opening.piece));
          continue;
        }
        Proposal proposal = propose(switchType, facing, beside [0], (beside [1] > 0 ? "latch side of the door " : "beside the door ")
            + getId(opening.piece) + (doors.size() >= 2 ? ", one of the " + doors.size() + " doors of the room" : ""));
        if (hasSwitch) {
          // The room is switched already: what its other doors lack is told, not placed
          if (!hasDeviceNear(devices, proposals, proposal.x, proposal.y, 80, "switch", "three_way_switch", "four_way_switch")) {
            remarks.add("no switch by the door " + getId(opening.piece) + " (the room has switches already: none was added)");
          }
        } else if (!hasDeviceNear(devices, proposals, proposal.x, proposal.y, 80, "switch", "three_way_switch", "four_way_switch")) {
          proposals.add(proposal);
          switches.add(proposal);
        }
      }
      if (doors.isEmpty() && !hasSwitch) {
        remarks.add("no door was found in the walls of the room: no switch was placed");
      }
      // Lights
      boolean hasLight = false;
      for (HomePieceOfFurniture piece : allPieces) {
        if (piece.getLevel() == room.getLevel() && piece.isVisible() && room.containsPoint(piece.getX(), piece.getY(), 0)
            && isLightFixture(piece)) {
          if (!hasLight) {
            remarks.add("no general lighting was added: " + describe(piece) + " lights the room already");
          }
          hasLight = true;
        }
      }
      double [] middle = getMiddle(room);
      double ceiling = getCeilingHeight(room);
      if (!hasLight) {
        if (matches(room, "kitchen|living|family|great|dining|den|rec")) {
          // A grid of recessed lights about half the height of the ceiling apart
          AssistantSymbols.Type can = AssistantSymbols.getType("recessed_light");
          double spacing = Math.max(100, Math.min(180, ceiling / 2));
          int columns = Math.max(1, (int)Math.round((middle [4] - middle [2]) / spacing));
          int rows = Math.max(1, (int)Math.round((middle [5] - middle [3]) / spacing));
          while (columns * rows > 24) {
            if (columns >= rows) {
              columns--;
            } else {
              rows--;
            }
          }
          for (int i = 0; i < columns; i++) {
            for (int j = 0; j < rows; j++) {
              double x = middle [2] + (i + 0.5) * (middle [4] - middle [2]) / columns;
              double y = middle [3] + (j + 0.5) * (middle [5] - middle [3]) / rows;
              if (room.containsPoint((float)x, (float)y, 0) && room.containsPoint((float)(x - 40), (float)y, 0)
                  && room.containsPoint((float)(x + 40), (float)y, 0) && room.containsPoint((float)x, (float)(y - 40), 0)
                  && room.containsPoint((float)x, (float)(y + 40), 0)) {
                proposals.add(propose(can, x, y, "grid of " + columns + " x " + rows));
              }
            }
          }
        } else {
          proposals.add(propose(AssistantSymbols.getType("ceiling_light"), middle [0], middle [1], "middle of the room"));
        }
      }
      for (Proposal proposal : switches) {
        proposal.style = "connect";
      }
      // A smoke detector in a bedroom and a hall
      if (matches(room, "bed|hall|corridor|landing|nursery|guest") && !isBathroom(room) && !hasDeviceNear(devices, proposals, middle [0], middle [1], 5000, "smoke_detector")) {
        double x = middle [0] + 60 <= middle [4] - 30 && room.containsPoint((float)(middle [0] + 60), (float)middle [1], 0)
            ? middle [0] + 60 : middle [0];
        proposals.add(propose(AssistantSymbols.getType("smoke_detector"), x, middle [1], "sleeping area"));
      }
      if (matches(room, "bath|shower|powder") && !hasDeviceNear(devices, proposals, middle [0], middle [1], 5000, "exhaust_fan")) {
        double y = middle [1] + 60 <= middle [5] - 30 && room.containsPoint((float)middle [0], (float)(middle [1] + 60), 0)
            ? middle [1] + 60 : middle [1] - 40;
        proposals.add(propose(AssistantSymbols.getType("exhaust_fan"), middle [0], y, "bathroom"));
      }
    } else if (electrical) {
      // Outdoors: an outlet under a cover by each door
      for (HomeQuantities.Facing facing : facings) {
        for (HomeQuantities.Opening opening : facing.wallQuantity.openings) {
          if (!Double.isNaN(opening.start) && AssistantScheduleCommands.isDoor(opening.piece)) {
            double [] beside = getPlaceBesideDoor(facing.wallQuantity.wall, opening.piece, 30, facing.start, facing.end);
            if (beside != null) {
              Proposal proposal = propose(AssistantSymbols.getType("weatherproof_outlet"), facing, beside [0],
                  "by the door " + getId(opening.piece));
              if (!hasDeviceNear(devices, proposals, proposal.x, proposal.y, 200, "weatherproof_outlet", "gfci_outlet")) {
                proposals.add(proposal);
              }
            }
          }
        }
      }
    }
    if (plumbing) {
      List<String> skipped = new ArrayList<String>();
      // Supplies and drains at the fixtures of the room, found by their name, their size and their place
      for (HomePieceOfFurniture piece : roomPieces) {
        String kind = getFixtureKind(piece);
        String [] types;
        if ("sink".equals(kind)) {
          types = new String [] {"supply_stub", "drain_stub"};
        } else if ("toilet".equals(kind)) {
          types = new String [] {"cold_stub", "toilet_rough"};
        } else if ("washer".equals(kind)) {
          types = new String [] {"washer_box"};
        } else if ("tub".equals(kind) || "shower".equals(kind)) {
          types = new String [] {"shower_valve", "shower_head"};
        } else if ("cold".equals(kind)) {
          types = new String [] {"cold_stub"};
        } else {
          if (kind == null && piece.getName() != null
              && piece.getName().toLowerCase(Locale.ENGLISH).matches(".*(toilet|sink|vanity|basin|bathtub|\\btub\\b|shower|washer).*")) {
            skipped.add(describe(piece));
          }
          continue;
        }
        Object [] behind = getFacingBehind(facings, piece);
        HomeQuantities.Facing closest = behind != null ? (HomeQuantities.Facing)behind [0] : null;
        double closestOffset = behind != null ? ((Double)behind [1]).doubleValue() : 0;
        if (closest == null) {
          remarks.add("no wall of the room is behind " + describe(piece) + ": its connections weren't placed");
          continue;
        }
        for (String typeName : types) {
          AssistantSymbols.Type type = AssistantSymbols.getType(typeName);
          Proposal proposal;
          if (type.mount == AssistantSymbols.FLOOR) {
            // The flange of a toilet, 30.5 cm from the wall
            proposal = propose(type, 0, 0, "under " + describe(piece));
            double [] place = getPlaceOnWall(closest.wallQuantity.wall, closestOffset, closest.left, 0);
            proposal.x = place [0] + place [3] * 30.5;
            proposal.y = place [1] + place [4] * 30.5;
          } else {
            double offset = closestOffset + ("cold_stub".equals(typeName) && types.length == 2 ? -15 : 0);
            offset = Math.max(closest.start + 5, Math.min(closest.end - 5, offset));
            proposal = propose(type, closest, offset, "behind " + describe(piece));
            if ("drain_stub".equals(typeName)) {
              proposal.height = 40;
            } else if ("supply_stub".equals(typeName)) {
              proposal.height = 52;
            }
          }
          if (!hasDeviceNear(devices, proposals, proposal.x, proposal.y, 60, typeName)) {
            proposals.add(proposal);
          }
        }
      }
      if (!skipped.isEmpty()) {
        remarks.add("not taken for fixtures, as they are too small or hang on a wall: " + join(skipped, ", "));
      }
    }
    return proposals;
  }

  /**
   * Returns the wall side of a room the closest behind a piece, at 2 m at most, as {facing, distance
   * along its wall}, or <code>null</code>.
   */
  private static Object [] getFacingBehind(List<HomeQuantities.Facing> facings, HomePieceOfFurniture piece) {
    HomeQuantities.Facing closest = null;
    double closestDistance = 200;
    double closestOffset = 0;
    for (HomeQuantities.Facing facing : facings) {
      Wall wall = facing.wallQuantity.wall;
      double length = wall.getLength();
      double dx = (wall.getXEnd() - wall.getXStart()) / length;
      double dy = (wall.getYEnd() - wall.getYStart()) / length;
      double along = (piece.getX() - wall.getXStart()) * dx + (piece.getY() - wall.getYStart()) * dy;
      double distance = Math.abs((piece.getX() - wall.getXStart()) * dy - (piece.getY() - wall.getYStart()) * dx);
      if (along >= facing.start + 5 && along <= facing.end - 5 && distance < closestDistance) {
        closestDistance = distance;
        closest = facing;
        closestOffset = along;
      }
    }
    return closest != null ? new Object [] {closest, Double.valueOf(closestOffset)} : null;
  }

  private String describe(Proposal proposal) {
    return proposal.type.name + (proposal.wall != null
        ? " on the " + (proposal.left ? "left" : "right") + " side of " + getId(proposal.wall) + " at " + format(proposal.offset) + " cm"
        : " at (" + format(proposal.x) + ", " + format(proposal.y) + ")") + " (" + proposal.reason + ")";
  }

  private void layoutRoom(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    List<Room> rooms = getRooms(command, true);
    boolean dryRun = command.getBoolean("dry_run", false);
    List<String> systems = null;
    if (command.has("systems") || command.has("system")) {
      systems = new ArrayList<String>();
      for (String system : command.getStringList(command.has("systems") ? "systems" : "system")) {
        String name = system.trim().toLowerCase(Locale.ENGLISH);
        if (!name.equals("electrical") && !name.equals("plumbing")) {
          throw new IOException("\"systems\" are electrical and plumbing");
        }
        systems.add(name);
      }
    }
    AssistantDevices.Options options = new AssistantDevices.Options(
        command.getString("plate") != null ? AssistantDevices.getPlate(command.getString("plate")) : null,
        command.getString("style") != null ? AssistantDevices.getSwitchStyle(command.getString("style")) : null, 1, false);
    if (command.getString("plate") != null && AssistantDevices.getPlate(command.getString("plate")) == null) {
      throw new IOException("\"plate\" is one of " + join(AssistantDevices.PLATES, ", "));
    }
    String status = getStatus(command);
    // The heights of the switches and of the outlets: the ones of the types, or the ones of a practice
    double switchHeight = Double.NaN;
    double outletHeight = Double.NaN;
    if (command.getString("heights") != null) {
      String heights = command.getString("heights").trim().toLowerCase(Locale.ENGLISH);
      if (heights.equals("us")) {
        switchHeight = 122;
        outletHeight = 30;
      } else if (heights.equals("ada") || heights.equals("accessible")) {
        switchHeight = 107;
        outletHeight = 46;
      } else if (heights.equals("metric") || heights.equals("eu")) {
        switchHeight = 105;
        outletHeight = 30;
      } else {
        throw new IOException("\"heights\" is us (switches at 122 cm, outlets at 30), ada (107 and 46) or metric (105 and 30)");
      }
    }
    StringBuilder text = new StringBuilder();
    int total = 0;
    for (Room room : rooms) {
      List<String> remarks = new ArrayList<String>();
      List<Proposal> proposals = getProposals(room, systems, remarks);
      if (total + proposals.size() > MAX_DEVICES_PER_COMMAND) {
        proposals = proposals.subList(0, Math.max(0, MAX_DEVICES_PER_COMMAND - total));
        remarks.add("a command places " + MAX_DEVICES_PER_COMMAND + " devices at most");
      }
      total += proposals.size();
      List<String> lines = new ArrayList<String>();
      List<String> covered = new ArrayList<String>();
      double ceiling = getCeilingHeight(room);
      for (Proposal proposal : proposals) {
        if (Double.isNaN(proposal.height) && proposal.wall != null) {
          proposal.height = AssistantDevices.isSwitch(proposal.type) ? switchHeight
              : AssistantDevices.isOutlet(proposal.type) && !"weatherproof_outlet".equals(proposal.type.name) ? outletHeight : Double.NaN;
        }
        double height = !Double.isNaN(proposal.height) ? proposal.height : proposal.type.height;
        HomePieceOfFurniture cover = proposal.wall != null ? getCover(room.getLevel(), proposal.x, proposal.y, height, null) : null;
        if (!dryRun) {
          double [] normal = proposal.wall != null ? getPlaceOnWall(proposal.wall, proposal.offset, proposal.left, 0) : null;
          AssistantDevices.Options deviceOptions = AssistantDevices.isSwitch(proposal.type)
              ? new AssistantDevices.Options(options.plate, options.style != null ? options.style : "toggle", 1, false)
              : new AssistantDevices.Options(options.plate, null, 1, false);
          proposal.piece = createDevice(proposal.type, deviceOptions, room.getLevel(), proposal.x, proposal.y, proposal.angle,
              proposal.height, ceiling, normal != null ? new double [] {normal [3], normal [4]} : null, null,
              AssistantDevices.isOnCircuit(proposal.type) ? command.getString("circuit") : null);
          if (proposal.wall == null && proposal.type.mount == AssistantSymbols.CEILING && Double.isNaN(proposal.height)) {
            // On the ceiling over it, which may follow a roof or have slopes: tilted to its slope, or hung plumb from it
            String mount = mountOnCeiling(proposal.piece, proposal.type, deviceOptions);
            if (proposal.piece.isHorizontallyRotated() && !remarks.contains(TILTED_REMARK)) {
              remarks.add(TILTED_REMARK);
            } else if (proposal.piece.getProperty(AssistantDeviceMount.ROD_PROPERTY) != null) {
              remarks.add(describe(proposal.piece) + mount.substring(mount.indexOf("; it hangs") + 1));
            }
          }
          if (proposal.wall != null) {
            proposal.piece.setProperty(HOST_PROPERTY, formatHost(proposal.wall, proposal.left, proposal.offset));
            if (proposal.type.mount == AssistantSymbols.WALL) {
              String lowered = fitUnderWallTop(proposal.piece, proposal.wall, proposal.offset, false);
              if (lowered.length() > 0 && !remarks.contains(LOWERED_REMARK)) {
                remarks.add(LOWERED_REMARK);
              }
            }
          }
          proposal.piece.setProperty(STATUS_PROPERTY, status != null ? status : "proposed");
          if (proposal.gfci != null) {
            proposal.piece.setProperty(GFCI_PROPERTY, proposal.gfci);
          }
          this.executor.getShapeCommands().add(proposal.piece);
          tally [0]++;
        }
        lines.add((proposal.piece != null ? getId(proposal.piece) + " " : "") + describe(proposal));
        if (cover != null) {
          covered.add((proposal.piece != null ? getId(proposal.piece) : proposal.type.name + " at " + format(proposal.offset) + " cm of "
              + getId(proposal.wall)) + " behind " + describe(cover));
        }
      }
      // The switches turn on the lights of the room
      String connected = "";
      if (!dryRun) {
        List<HomePieceOfFurniture> switches = new ArrayList<HomePieceOfFurniture>();
        List<String> lights = new ArrayList<String>();
        for (Proposal proposal : proposals) {
          if ("connect".equals(proposal.style)) {
            switches.add(proposal.piece);
          }
        }
        for (HomePieceOfFurniture device : getDevices(room)) {
          if (AssistantDevices.isLight(getType(device))) {
            lights.add(getId(device));
          }
        }
        if (lights.isEmpty()) {
          // The fixtures of the catalog that light the room
          List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
          collect(this.home.getFurniture(), pieces);
          for (HomePieceOfFurniture piece : pieces) {
            if (piece.getLevel() == room.getLevel() && piece.isVisible() && getType(piece) == null
                && room.containsPoint(piece.getX(), piece.getY(), 0) && isLightFixture(piece)) {
              lights.add(getId(piece));
            }
          }
        }
        if (!switches.isEmpty() && !lights.isEmpty()) {
          connected = ". " + setControls(switches, lights, true, notes);
        }
      }
      text.append(text.length() > 0 ? "\n" : "").append(dryRun ? "Would place " : "Placed ").append(proposals.size())
          .append(proposals.size() == 1 ? " device in " : " devices in ").append(getId(room)).append(" \"").append(getRoomName(room))
          .append("\"").append(proposals.isEmpty() ? " (it has what the rules ask for)" : ":");
      for (String line : lines) {
        text.append("\n- ").append(line);
      }
      text.append(connected);
      if (!covered.isEmpty()) {
        text.append("\nBehind furniture: ").append(join(covered, "; "));
      }
      if (!remarks.isEmpty()) {
        text.append("\nNot placed, and why: ").append(join(remarks, "; "));
      }
    }
    if (!dryRun && total > 0) {
      HomeItemTags.showTagsColumn(this.home);
      text.append("\nThey are marked as proposed (modify_device with \"status\":\"as_built\" once they are checked). ")
          .append("Wall space is followed around one corner, not two, and the loads of the circuits aren't worked out: ")
          .append("check_systems reports what is left");
    }
    notes.add(text.toString());
  }

  // ---- check_systems ----

  /**
   * Returns a line for check_home about the warnings of the building systems, or <code>null</code>
   * if the home has no device or nothing to warn about.
   */
  String getCheckSummary() {
    if (getDevices().isEmpty()) {
      return null;
    }
    try {
      List<String> notes = new ArrayList<String>();
      checkSystems(new AssistantCommand("check_systems", new LinkedHashMap<String, Object>()), notes);
      int warnings = 0;
      StringBuilder text = new StringBuilder();
      for (String line : notes.get(0).split("\n")) {
        if (line.startsWith("- warning ")) {
          warnings++;
          text.append("\n").append(line);
        }
      }
      return warnings == 0 ? null : "Building systems: " + warnings + (warnings == 1 ? " warning" : " warnings")
          + " (check_systems gives the advice in full)" + text;
    } catch (IOException ex) {
      return null;
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private void checkSystems(AssistantCommand command, List<String> notes) throws IOException {
    this.executor.warnUnknownKeys(command, CHECK_SYSTEMS_KEYS);
    // The least that is listed: everything is counted
    String severity = command.getString("severity") != null ? command.getString("severity").trim().toLowerCase(Locale.ENGLISH) : "info";
    if (severity.matches("warnings?|warn")) {
      severity = "warning";
    } else if (severity.matches("infos?|information|all")) {
      severity = "info";
    } else {
      throw new IOException("\"severity\" is warning or info: the least that is listed (everything is counted)");
    }
    List<Room> rooms = getRooms(command, false);
    boolean allRooms = rooms.isEmpty();
    if (allRooms) {
      for (Room room : this.home.getRooms()) {
        if (room.getPointCount() >= 3 && (room.getLevel() == null || room.getLevel().isViewable())) {
          rooms.add(room);
        }
      }
    }
    List<String> warnings = new ArrayList<String>();
    List<String> infos = new ArrayList<String>();
    List<Map<String, Object>> circuits = getCircuits();
    List<HomePieceOfFurniture> allDevices = getDevices();
    List<HomeRoofs.Roof> deviceRoofs = getDeviceRoofs();
    HomeQuantities quantities = new HomeQuantities(this.home);
    Map<Room, List<HomeQuantities.Facing>> roomFacings = new LinkedHashMap<Room, List<HomeQuantities.Facing>>();
    for (Room room : rooms) {
      roomFacings.put(room, quantities.getFacings(room));
    }
    for (HomePieceOfFurniture device : allDevices) {
      AssistantSymbols.Type type = getType(device);
      Room room = getRoom(device);
      if (!allRooms && !rooms.contains(room)) {
        continue;
      }
      String id = describe(device);
      Wall wall = getHostWall(device.getProperty(HOST_PROPERTY));
      double center = device.getElevation() + device.getHeight() / 2;
      if (wall != null && type.mount == AssistantSymbols.WALL) {
        double offset = Double.parseDouble(device.getProperty(HOST_PROPERTY).split(";") [2]);
        // In the opening of a door or of a window
        for (HomeQuantities.WallQuantity wallQuantity : quantities.getWallQuantities()) {
          if (wallQuantity.wall == wall) {
            for (HomeQuantities.Opening opening : wallQuantity.openings) {
              if (!Double.isNaN(opening.start) && offset > opening.start && offset < opening.end
                  && center > opening.bottom && center < opening.top) {
                warnings.add("[device_in_opening] " + id + " stands in the opening of " + describe(opening.piece) + " in the wall "
                    + getId(wall) + ": modify_device with \"offset\" moves it along the wall");
              }
            }
          }
        }
      }
      if (type.mount == AssistantSymbols.WALL) {
        HomePieceOfFurniture cover = getCover(device.getLevel(), device.getX(), device.getY(), center, device);
        if (cover != null) {
          infos.add("[device_covered] " + id + " is behind " + describe(cover));
        }
      }
      String above = getAboveProblem(device, type, wall, deviceRoofs);
      if (above != null) {
        warnings.add(above);
      }
      String circuit = device.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY);
      if (circuit != null && !circuits.isEmpty() && findCircuit(circuits, circuit) == null) {
        warnings.add("[circuit_undefined] " + id + " is on the circuit \"" + circuit + "\", which add_circuit didn't define");
      }
      if (AssistantDevices.isSwitch(type) && room != null && roomFacings.get(room) != null) {
        // A switch is expected by a door
        double closest = Double.MAX_VALUE;
        for (HomeQuantities.Facing facing : roomFacings.get(room)) {
          for (HomeQuantities.Opening opening : facing.wallQuantity.openings) {
            if (AssistantScheduleCommands.isDoor(opening.piece)) {
              closest = Math.min(closest, Math.hypot(opening.piece.getX() - device.getX(), opening.piece.getY() - device.getY())
                  - opening.piece.getWidth() / 2);
            }
          }
        }
        if (closest != Double.MAX_VALUE && closest > 90) {
          infos.add("[switch_far_from_door] " + id + " is " + format(closest) + " cm from the closest door of " + getId(room) + " \""
              + getRoomName(room) + "\": a switch is expected at the latch side of a door (modify_device with \"beside\":\"<door id>\")");
        }
      }
      if (AssistantDevices.isOutlet(type) && room != null && isWetRoom(room) && !"gfci_outlet".equals(type.name)
          && !"weatherproof_outlet".equals(type.name) && !"outlet_240".equals(type.name)
          && device.getProperty(GFCI_PROPERTY) == null
          && !(circuit != null && findCircuit(circuits, circuit) != null
               && Boolean.TRUE.equals(findCircuit(circuits, circuit).get("gfci")))) {
        warnings.add("[gfci_missing] " + id + " in " + getId(room) + " \"" + getRoomName(room) + "\" has no GFCI protection: "
            + "modify_device with \"type\":\"gfci_outlet\", or \"gfci\":true if an other device or its breaker protects it");
      }
    }
    for (Room room : rooms) {
      if (HomeDefects.isOutdoorRoom(this.home, room)) {
        continue;
      }
      String roomLabel = getId(room) + " \"" + getRoomName(room) + "\"";
      List<HomePieceOfFurniture> devices = getDevices(room);
      boolean anySwitch = false;
      boolean anySmoke = false;
      List<HomePieceOfFurniture> lights = new ArrayList<HomePieceOfFurniture>();
      List<HomePieceOfFurniture> outlets = new ArrayList<HomePieceOfFurniture>();
      for (HomePieceOfFurniture device : devices) {
        AssistantSymbols.Type type = getType(device);
        anySwitch |= AssistantDevices.isSwitch(type);
        anySmoke |= "smoke_detector".equals(type.name);
        if (AssistantDevices.isLight(type)) {
          lights.add(device);
        } else if (AssistantDevices.isOutlet(type)) {
          outlets.add(device);
        }
      }
      if (devices.isEmpty()) {
        // A room nothing was placed in yet isn't checked
        continue;
      }
      if (!anySwitch) {
        infos.add("[room_without_switch] " + roomLabel + " has no switch");
      }
      // The lights no switch turns on
      List<HomePieceOfFurniture> controlled = new ArrayList<HomePieceOfFurniture>();
      for (HomePieceOfFurniture device : allDevices) {
        if (AssistantDevices.isSwitch(getType(device))) {
          controlled.addAll(getControlled(device));
        }
      }
      List<String> free = new ArrayList<String>();
      for (HomePieceOfFurniture light : lights) {
        if (!controlled.contains(light)) {
          free.add(getId(light));
        }
      }
      if (!free.isEmpty()) {
        infos.add("[light_without_switch] no switch controls " + join(free, ", ") + " in " + roomLabel + " (connect links them)");
      }
      if (matches(room, "bed|nursery|guest") && !anySmoke) {
        warnings.add("[smoke_detector_missing] " + roomLabel + " has no smoke detector");
      }
      // The wall spaces farther than 183 cm from an outlet, which a bathroom isn't asked for
      if ((!outlets.isEmpty() || anySwitch) && !isBathroom(room)) {
        List<String> gaps = new ArrayList<String>();
        for (HomeQuantities.Facing facing : roomFacings.get(room)) {
          Wall wall = facing.wallQuantity.wall;
          double length = wall.getLength();
          double dx = (wall.getXEnd() - wall.getXStart()) / length;
          double dy = (wall.getYEnd() - wall.getYStart()) / length;
          for (double [] space : getWallSpaces(facing, 30)) {
            if (space [1] - space [0] < MIN_WALL_SPACE) {
              continue;
            }
            double worst = 0;
            for (double at = space [0]; at <= space [1]; at += 10) {
              double [] place = getPlaceOnWall(wall, at, facing.left, 12);
              double closest = Double.MAX_VALUE;
              for (HomePieceOfFurniture outlet : outlets) {
                // Along the walls, around a corner too; an outlet on no wall, by the distance in the room
                Object [] outletPlace = getOutletPlace(outlet);
                closest = Math.min(closest, outletPlace != null
                    ? getDistanceAlongWalls(facing, space, at, outletPlace, roomFacings.get(room), 30)
                    : Math.hypot(outlet.getX() - place [0], outlet.getY() - place [1]));
              }
              worst = Math.max(worst, closest);
            }
            if (worst > OUTLET_REACH + 15) {
              gaps.add(getId(wall) + " " + (facing.left ? "left" : "right") + " from " + format(space [0]) + " to " + format(space [1])
                  + " cm (" + (worst == Double.MAX_VALUE ? "no outlet" : "up to " + format(worst) + " cm from one") + ")");
            }
          }
        }
        if (!gaps.isEmpty()) {
          infos.add("[outlet_spacing] " + roomLabel + " has wall space farther than " + format(OUTLET_REACH) + " cm from an outlet: "
              + join(gaps, "; "));
        }
      }
    }
    // The boxes of the devices where a stud stands
    for (HomeQuantities.WallQuantity wallQuantity : quantities.getWallQuantities()) {
      if (wallQuantity.boxes.isEmpty()) {
        continue;
      }
      for (HomeWallStuds.BoxConflict conflict : HomeWallStuds.getBoxConflicts(this.home, wallQuantity.wall, wallQuantity)) {
        if (!allRooms && !rooms.contains(getRoom(conflict.getDevice()))) {
          continue;
        }
        String text = "[device_on_stud] " + conflict.describe().replace(" cm by ", " cm of the wall " + getId(wallQuantity.wall) + " by ")
            + " (modify_device with \"offset\" moves it" + (conflict.isFramedBox() ? "" : ", \"snap\":\"studs\" on add_device puts a box beside a stud")
            + "; set_wall_studs with \"remove\" and \"add\" moves the stud)";
        if (conflict.isCertain() || conflict.isFramedBox()) {
          warnings.add(text);
        } else {
          infos.add(text);
        }
      }
    }
    // The circuits over 80 % of their breaker
    for (Map<String, Object> circuit : circuits) {
      double [] parts = getLoadParts(String.valueOf(circuit.get("name")));
      double known = parts [0] + parts [1] + parts [2];
      double capacity = getNumber(circuit, "amps", 15) * getVoltage(circuit);
      if (capacity > 0 && known > capacity * 0.8) {
        // The loads that are known are over the breaker, whatever is plugged in
        warnings.add("[circuit_overloaded] the circuit \"" + circuit.get("name") + "\" carries " + format(known) + " VA, "
            + Math.round(known * 100 / capacity) + " % of its " + format(getNumber(circuit, "amps", 15)) + " A breaker ("
            + describeLoadParts(new double [] {parts [0], parts [1], parts [2], 0, 0, parts [5]})
            + (parts [4] > 0 ? "; its " + (int)parts [4] + " receptacles aren't counted" : "")
            + "): modify_device with \"load\" gives the real load of a device");
      } else if (capacity > 0 && known + parts [3] > capacity * 0.8) {
        infos.add("[circuit_load_nominal] the circuit \"" + circuit.get("name") + "\" is at "
            + Math.round((known + parts [3]) * 100 / capacity) + " % of its " + format(getNumber(circuit, "amps", 15))
            + " A breaker only if each receptacle is counted at a nominal 180 VA (" + describeLoadParts(parts)
            + "); the loads that are known make " + Math.round(known * 100 / capacity) + " %. A receptacle of a dwelling carries "
            + "what is plugged in it: \"load\" on a device gives it");
      }
    }
    // The runs that cross an opening, show in a room or follow no wall
    Map<Level, RunPlan> plans = new HashMap<Level, RunPlan>();
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    collect(this.home.getFurniture(), pieces);
    int runCount = 0;
    for (HomePieceOfFurniture piece : pieces) {
      Map<?, ?> run = getRun(piece);
      if (run == null || !piece.isVisible()) {
        continue;
      }
      runCount++;
      for (String problem : getRunCheck(piece, plans)) {
        if (problem.startsWith("[run_diagonal]")) {
          infos.add(problem + ": add_run and route_circuit follow the walls unless \"strategy\":\"direct\"");
        } else if (problem.startsWith("[run_detached]") || problem.startsWith("[drain_uphill]") || problem.startsWith("[run_doubles_back]")) {
          warnings.add(problem);
        } else if (problem.startsWith("[run_through_roof]")) {
          warnings.add(problem + ": {\"action\":\"reroute\",\"ids\":[\"" + getId(piece) + "\"]} routes it again under the roof, "
              + "or modify_run gives its \"points\"");
        } else {
          warnings.add(problem + ": delete it and route it again (add_run, route_circuit), or give its \"points\"");
        }
      }
    }
    this.executor.getRunCommands().checkLowVoltage(pieces, warnings, infos);
    StringBuilder text = new StringBuilder("Systems check: " + allDevices.size() + (allDevices.size() == 1 ? " device, " : " devices, ")
        + circuits.size() + (circuits.size() == 1 ? " circuit, " : " circuits, ") + runCount + (runCount == 1 ? " run; " : " runs; ")
        + (warnings.isEmpty() && infos.isEmpty() ? "nothing to report"
            : warnings.size() + (warnings.size() == 1 ? " warning, " : " warnings, ") + infos.size() + " info"));
    for (String warning : warnings) {
      text.append("\n- warning ").append(warning);
    }
    if (severity.equals("warning")) {
      if (!infos.isEmpty()) {
        text.append("\nThe ").append(infos.size()).append(" info ").append(infos.size() == 1 ? "line isn't" : "lines aren't")
            .append(" listed (\"severity\":\"warning\"): \"severity\":\"info\", or no \"severity\", lists ")
            .append(infos.size() == 1 ? "it" : "them").append('.');
      }
    } else {
      for (String info : infos) {
        text.append("\n- info ").append(info);
      }
    }
    text.append("\nThis is advice from the usual rules, not a check of an electrical or plumbing code.");
    notes.add(text.toString());
  }
}

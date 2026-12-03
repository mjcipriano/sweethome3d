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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
      AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY, HomeItemTags.TAGS_PROPERTY};

  private static final List<String> STATUSES = Arrays.asList("as_built", "proposed", "assumed");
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
        + "\"x\" and \"y\" hangs under the ceiling of its room at that point - its own height, or the slope of the roof it follows - "
        + "and the answer tells which. \"height\" may be negative, down to -300, on the outer side of a wall, for a hose bib or an "
        + "outlet over a ground lower than the floor; \"height_from\":\"grade\" measures it from the ground. \"gfci\":\"load\" "
        + "marks an outlet protected from the load side of a GFCI before it. Types and default heights: "
        + "list_devices. It has the tags of its trade and of its system, as electrical and electrical.power, which hide_layer, "
        + "show_layer and select_layer take. add_symbol is the same command)\n"
        + "  {\"action\":\"modify_device\",\"ids\":[\"F12\"],\"offset\":150,\"height\":110,\"side\":\"right\",\"wall\":\"W4\",\"gang\":2,"
        + "\"style\":\"rocker\",\"plate\":\"brass\",\"type\":\"gfci_outlet\",\"circuit\":\"B-12\",\"status\":\"proposed\",\"load\":N}  "
        + "(moves a device along its wall or to another one, or changes its look, its type, its circuit and what is kept about it)\n"
        + "  {\"action\":\"adopt_device\",\"id\":\"F1390\",\"type\":\"switch\",\"gang\":2,\"plate\":\"brass\",\"circuit\":\"B-12\"}  "
        + "(makes a piece of the catalog or built by hand a device: it keeps its model and its place, gets its type, its tags and "
        + "its circuit, and follows the wall it stands against)\n"
        + "  {\"action\":\"connect\",\"switches\":[\"F12\"],\"lights\":[\"F5\",\"F6\"]}  (the lights that switches turn on; two switches "
        + "for the same lights are a three-way pair. \"replace\":false adds to what they control, \"lights\":[] disconnects them)\n"
        + "  {\"action\":\"set_device_state\",\"id\":\"F12\",\"on\":true}  (turns a switch on or off, or toggles it with \"on\":\"toggle\": "
        + "its lever moves and the lights it controls get their power back or none, as photos show them)\n"
        + "  {\"action\":\"add_circuit\",\"name\":\"B-12\",\"panel\":\"F40\",\"breaker\":12,\"amps\":20,\"poles\":1,\"afci\":true,\"gfci\":false,"
        + "\"description\":\"Master bedroom outlets\",\"devices\":[\"F12\",\"F13\"]}  (a circuit of the home, with the breaker that feeds "
        + "it; \"devices\" puts devices on it. modify_circuit changes it by its name, with \"rename\" for a new name; delete_circuit "
        + "removes it and leaves its devices without circuit; list_circuits lists them)\n"
        + "  {\"action\":\"add_panel\",\"wall\":\"W9\",\"offset\":60,\"label\":\"Main panel\",\"amps\":200,\"spaces\":40}  (an electrical panel, "
        + "a device of type panel that circuits name with \"panel\")\n"
        + "  {\"action\":\"system_schedule\",\"type\":\"panel|devices\",\"level\":\"<level>\"}  (panel: for each panel its breakers with "
        + "their circuit, amperes, poles, protection, rooms, count of devices, load in VA and part of their capacity, a circuit over "
        + "80 % being told; devices: the symbols by type, room and circuit. export_schedule writes them as CSV with the same type)\n"
        + "  {\"action\":\"auto_layout_systems\",\"room\":\"R10\",\"dry_run\":true,\"circuit\":\"B-12\",\"systems\":[\"electrical\",\"plumbing\"]}  "
        + "(places the devices of a room by the usual rules, at the heights of the types or the ones of \"heights\":\"us|ada|metric\": outlets so that no point of a wall space 61 cm wide or more is more than "
        + "183 cm from one, raised over the counter or the vanity that stands there, and one every 122 cm over the counters of a kitchen; "
        + "in a bathroom, one by each basin and none along the walls; in a wet room one GFCI outlet, the others marked as protected "
        + "from its load side; a 240 V outlet behind an electric dryer or a range; a switch at the latch side of each door, "
        + "three-way when the room has two doors or more, none if the room has switches; a ceiling light, or a grid of recessed "
        + "lights in a kitchen or a living room, connected to the switches, none if a chandelier, a pendant or any light hangs "
        + "there already; a smoke detector in a bedroom and a hall; an exhaust fan in a bathroom; supplies and drains at the sinks, "
        + "toilets, tubs and washers found by their name, their size and their place, so that a toilet paper holder isn't a toilet. "
        + "What the room already has is kept. \"dry_run\":true lists what would be placed, each with its reason, and what was left "
        + "out and why, and adds nothing)\n"
        + "  {\"action\":\"check_systems\",\"rooms\":[\"R10\"]}  (advice about the devices, not a check of a code: a device in a door or "
        + "a window, one hidden behind furniture, a switch far from any door, a room without switch or whose lights no switch "
        + "controls, a wall space farther than 183 cm from an outlet, an outlet without GFCI in a wet room, a bedroom without smoke "
        + "detector, a device on a circuit that isn't defined, a circuit whose known loads - the ones given with \"load\", its lights "
        + "and its fixed devices - are over 80 % of its breaker, with what the figure is made of (receptacles at a nominal 180 VA "
        + "are an info, circuit_load_nominal, not an overload), and the runs that cross a door or a window (run_through_opening), "
        + "show in a room out of the walls (run_in_room) or follow no wall (run_diagonal))\n"
        + "  {\"action\":\"set_plan_preset\",\"preset\":\"architectural|electrical|plumbing|hvac|everything|none\",\"legend\":true}  "
        + "(what the plan shows of the building systems: no device, the devices of one trade over faded furniture, or all of them; "
        + "\"legend\" draws the legend of the devices shown at the right of the plan; \"lock\":true keeps the devices and "
        + "the runs from being moved with the pointer; \"xray_walls\":true makes the walls of the 3D view three quarters "
        + "transparent, in the application and in the pictures, until \"xray_walls\":false. Switch legs - dashed curves from a switch to "
        + "the lights it controls - and the circuit of each device are drawn with the devices)\n"
        + "  {\"action\":\"add_run\",\"from\":\"F12\",\"to\":\"F40\",\"system\":\"electrical.power\",\"size\":\"12/2 NM\","
        + "\"via\":\"ceiling|floor|vent\",\"circuit\":\"B-12\",\"status\":\"assumed\"}  (a cable, a pipe or a duct inside the walls, "
        + "the floor or the ceiling, from a device to a device or to a point [x,y] or [x,y,height]: up or down in the wall behind "
        + "the device, beside a door or a window that is over or under it, then along the walls by the shortest way, over the "
        + "ceiling or under the floor, turning where the walls turn, and to its end; an end out of the walls, as a light of a "
        + "ceiling, is joined straight from the closest wall. \"keepout\":[\"Garage\",[x1,y1,x2,y2]] lists the rooms and the "
        + "boxes it stays out of, and pipes avoid the walls of a garage; \"strategy\":\"direct\" goes straight across along x "
        + "then y as before. The answer tells a door or a window it crosses and a part that shows in a room. A drain falls by \"slope\" "
        + "(0.0208, 1/4 in per foot) and ends under its second end; from a supply_stub the hot and the cold run as a pair; "
        + "\"via\":\"vent\" goes straight up through the roof. \"points\":[[x,y,height],...] draws a run that was seen, as built. "
        + "Colors follow the trades: 14 AWG cable white, 12 AWG yellow, hot red, cold blue, PVC white, gas yellow, ducts "
        + "galvanized. route_circuit with \"circuit\" joins the devices of a circuit by assumed cables from its panel, the same "
        + "way, with \"keepout\" and \"strategy\", and up in a wall to the devices of the level above. "
        + "The plan draws the runs as lines, get_3d_image with \"xray_walls\":true shows them through the walls, and "
        + "system_schedule with \"type\":\"materials\" sums their lengths)\n"
        + "  {\"action\":\"list_devices\"}  (the types of devices with their system, where each one is fixed and its default height)\n";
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
    if (!command.has("preset") && !command.has("legend") && !command.has("lock") && !command.has("xray_walls")) {
      throw new IOException("give the \"preset\" (" + join(HomeSystems.getPresets(), ", ") + ", or \"none\"), \"legend\":true|false, "
          + "\"lock\":true|false or \"xray_walls\":true|false");
    }
    List<String> done = new ArrayList<String>();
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
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
      collect(this.home.getFurniture(), pieces);
      for (final HomePieceOfFurniture piece : pieces) {
        if ((getType(piece) != null || piece.getProperty(RUN_PROPERTY) != null) && piece.isMovable() == lock) {
          change(piece, new Runnable() {
              public void run() {
                piece.setMovable(!lock);
              }
            });
          count++;
        }
      }
      done.add(count + (count == 1 ? " device or run is " : " devices and runs are ") + (lock ? "locked: the pointer doesn't move them"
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

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
    return text.equals("-0") ? "0" : text;
  }

  private String getId(Object item) {
    return this.executor.getId(item);
  }

  private String describe(HomePieceOfFurniture piece) {
    return getId(piece) + " \"" + piece.getName() + "\"";
  }

  // ---- Devices of the home ----

  /**
   * Returns the type of a device, or <code>null</code> if <code>piece</code> isn't one.
   */
  static AssistantSymbols.Type getType(HomePieceOfFurniture piece) {
    return AssistantSymbols.getType(piece.getProperty(AssistantScheduleCommands.SYMBOL_TYPE_PROPERTY));
  }

  private static void collect(List<HomePieceOfFurniture> furniture, List<HomePieceOfFurniture> pieces) {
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
    text.append("\nOutlets, switches, data and tv take \"plate\" (").append(join(AssistantDevices.PLATES, ", "))
        .append(") and \"gang\" (1 to 4); switches take \"style\" (").append(join(AssistantDevices.SWITCH_STYLES, ", ")).append(")");
    notes.add(text.toString());
  }

  private static String join(Iterable<String> values, String separator) {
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
  private Room getRoomAt(Level level, double x, double y) {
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
    if (host != null) {
      String id = host.substring(0, Math.max(0, host.indexOf(';')));
      for (Wall wall : this.home.getWalls()) {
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
                          properties, piece.getLevel(), Boolean.valueOf(piece.isMovable())};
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
    if (type == null) {
      throw new IOException((name == null ? "\"type\" is required" : "unknown type \"" + name + "\"") + "; types: "
          + AssistantSymbols.describeTypes());
    }
    return type;
  }

  private static String getStatus(AssistantCommand command) throws IOException {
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
    if (loadKey != null) {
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

  private void addDevice(AssistantCommand command, String defaultType, int [] tally, List<String> notes) throws IOException {
    AssistantSymbols.Type type = getType(command, defaultType);
    AssistantDevices.Options options = getOptions(command, type, null);
    double x = command.getDouble("x", Double.NaN);
    double y = command.getDouble("y", Double.NaN);
    double height;
    String [] heightReason = {""};
    String label = command.getString("label") != null && command.getString("label").trim().length() > 0
        ? command.getString("label").trim() : null;
    getStatus(command);
    HomePieceOfFurniture piece;
    String place;
    // A device of a wall given by a point joins the wall beside that point
    Wall nearWall = null;
    String nearReason = "";
    boolean free = command.getBoolean("free", false);
    if (command.getString("wall") == null && command.getString("beside") == null && type.mount == AssistantSymbols.WALL && !free
        && !Double.isNaN(x) && !Double.isNaN(y) && AssistantCommandExecutor.coordinateSane(x) && AssistantCommandExecutor.coordinateSane(y)) {
      Level pointLevel = this.executor.getShapeCommands().getLevel(command, command.getAction(), notes);
      Object [] near = getWallNear(pointLevel, x, y);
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
    } else {
      if (!AssistantCommandExecutor.coordinateSane(x) || !AssistantCommandExecutor.coordinateSane(y)
          || Double.isNaN(x) || Double.isNaN(y)) {
        throw new IOException("give \"wall\":\"W#\" and \"offset\", or \"x\" and \"y\"");
      }
      Level level = this.executor.getShapeCommands().getLevel(command, command.getAction(), notes);
      height = getHeight(command, level, new double [] {x, y}, heightReason);
      checkHeight(height, type, null, 0, false);
      String [] ceilingSource = {null};
      double ceiling = getCeilingHeightAt(level, x, y, ceilingSource);
      piece = createDevice(type, options, level, x, y, Math.toRadians(command.getDouble("angle", 0)), height,
          ceiling, null, label, command.getString("circuit"));
      place = "at (" + format(x) + ", " + format(y) + ")"
          + (type.mount == AssistantSymbols.WALL ? ", on no wall: it follows none" : "");
      if (type.mount == AssistantSymbols.CEILING && Double.isNaN(height)) {
        heightReason [0] = ", " + ceilingSource [0];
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
        + place + ", " + describeHeight(type, piece) + heightReason [0]
        + (piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) != null
            ? ", circuit \"" + piece.getProperty(AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY) + "\"" : "")
        + (AssistantDevices.hasPlate(type) && (command.has("plate") || command.has("gang") || command.has("style"))
            ? ": " + describeKind(type, piece) : "")
        + controls + describeUnknownCircuit(piece));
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
    boolean moved = command.has("offset") || command.has("side") || command.has("wall") || command.has("beside");
    if (moved && pieces.size() > 1) {
      throw new IOException("\"wall\", \"offset\", \"side\" and \"beside\" move one device, not " + pieces.size());
    }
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
      // Where it goes
      Wall wall = getHostWall(piece.getProperty(HOST_PROPERTY));
      String [] host = piece.getProperty(HOST_PROPERTY) != null ? piece.getProperty(HOST_PROPERTY).split(";") : null;
      double offset = host != null && wall != null ? Double.parseDouble(host [2]) : Double.NaN;
      boolean left = host == null || "left".equals(host [1]);
      String place = "";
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
      final IOException [] failure = {null};
      change(piece, new Runnable() {
          public void run() {
            try {
              double center = piece.getElevation() + piece.getHeight() / 2;
              double top = piece.getElevation() + piece.getHeight();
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
                List<String> tags = HomeItemTags.getTags(piece);
                tags.remove(AssistantDevices.getSystem(oldType));
                tags.remove(oldType.category);
                tags.add(0, AssistantDevices.getSystem(type));
                tags.add(0, type.category);
                piece.setProperty(HomeItemTags.TAGS_PROPERTY, HomeItemTags.formatTags(tags));
                if (AssistantDevices.hasPlate(type)) {
                  piece.setProperty(PLATE_PROPERTY, options.plate);
                  piece.setProperty(GANG_PROPERTY, options.gang > 1 ? String.valueOf(options.gang) : null);
                  piece.setProperty(STYLE_PROPERTY, options.style);
                }
              }
              // At the same height, or at the new one
              if (type.mount == AssistantSymbols.WALL) {
                double elevation = (Double.isNaN(height) ? center : height) - piece.getHeight() / 2;
                piece.setElevation((float)(height < 0 || Double.isNaN(height) && center < 0 ? elevation : Math.max(0, elevation)));
                piece.setProperty(AssistantCommandExecutor.BELOW_FLOOR_PROPERTY, piece.getElevation() < 0 ? "true" : null);
              } else if (type.mount == AssistantSymbols.CEILING) {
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
      done.add(describe(piece) + " (" + describeKind(type, piece) + place
          + (Double.isNaN(height) ? "" : ", " + describeHeight(type, piece) + heightReason [0]) + ")" + describeUnknownCircuit(piece));
    }
    if (command.has("controls")) {
      done.add(setControls(pieces, command.getStringList("controls"), true, notes));
    }
    notes.add("Modified the " + (done.size() == 1 ? "device " : "devices ") + join(done, ", "));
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

  private HomePieceOfFurniture findPiece(String token) {
    HomeObject item = HomeItemIds.find(this.home, token.trim());
    return item instanceof HomePieceOfFurniture ? (HomePieceOfFurniture)item : null;
  }

  private HomePieceOfFurniture findPieceById(String id) {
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
      for (Object value : breaker instanceof List ? (List<?>)breaker : Collections.singletonList(breaker)) {
        if (!(value instanceof Number) || ((Number)value).doubleValue() < 1 || ((Number)value).doubleValue() > 200
            || ((Number)value).doubleValue() != Math.rint(((Number)value).doubleValue())) {
          throw new IOException("\"breaker\" is the number of the space of the breaker in its panel, or two numbers for a "
              + "breaker with two poles, as [14,16]");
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
        + (circuit.get("description") != null ? ", " + circuit.get("description") : "");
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
  private Room getRoom(HomePieceOfFurniture piece) {
    Room found = null;
    for (Room room : this.home.getRooms()) {
      if (room.getLevel() == piece.getLevel() && room.getPointCount() >= 3 && room.containsPoint(piece.getX(), piece.getY(), 0)
          && (found == null || room.getArea() < found.getArea())) {
        found = room;
      }
    }
    return found;
  }

  private String getRoomName(Room room) {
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
      if (!AssistantSymbols.ELECTRICAL.equals(getType(device).category) || "panel".equals(getType(device).name)) {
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

  // ---- Devices that follow their wall ----

  /**
   * Puts back against their wall the devices whose wall moved, and keeps the wall and the place of the
   * ones that were moved along a wall by hand.
   */
  void sync(int [] tally, List<String> notes) {
    int followed = 0;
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
        }
      } catch (RuntimeException ex) {
        // A host that can't be read: the device stays where it is
      }
    }
    if (followed > 0) {
      tally [4] += followed;
      notes.add(followed + (followed == 1 ? " device followed its wall" : " devices followed their wall"));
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
  private static Object [] getRunStyle(String system, String size, String temperature) {
    if ("electrical.low_voltage".equals(system)) {
      return new Object [] {"Cat6", Double.valueOf(0.6), Integer.valueOf(0x2E6FD0), null};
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
      return new Object [] {"6 in duct", Double.valueOf(Math.max(5, Math.min(60, diameter))), Integer.valueOf(0xA8ADB3), "brushed_metal"};
    }
  }

  /**
   * Returns the point {x, y, height above the floor} where a run meets a device: in the middle of
   * the wall behind it, at the height of its center.
   */
  private double [] getAnchor(HomePieceOfFurniture device) {
    double z = device.getElevation() + device.getHeight() / 2;
    Wall wall = getHostWall(device.getProperty(HOST_PROPERTY));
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
    if (type != null && type.mount == AssistantSymbols.CEILING) {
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

  private static List<Object> toList(double [] point) {
    List<Object> list = new ArrayList<Object>();
    for (double value : point) {
      list.add(Double.valueOf(Math.round(value * 10) / 10.));
    }
    return list;
  }

  /**
   * Creates the piece of a run through points {x, y, height above the floor of the level}.
   */
  private HomePieceOfFurniture createRun(Level level, List<double []> points, String system, String size, String temperature,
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
        : "hvac".equals(trade) ? "Duct " : "Cable ") + size;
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
      return this.keepout != null && this.keepout.contains(x, y);
    }

    /**
     * Returns 2 if a point is in the area to keep out of, 1 if it's in a garage that pipes avoid,
     * 0 if it's in an other room, and -1 out of the rooms.
     */
    private int getSide(double x, double y) {
      if (isKeptOut(x, y)) {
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
      if (this.keepout == null && !this.conditioned) {
        return 1;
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
        return 5;
      }
      return 1;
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
    // Out of the first end
    points.add(from.point);
    if (from.wall != null) {
      if (Math.abs(risers [0] - from.offset) > 0.5) {
        points.add(new double [] {routerEnds [0].x, routerEnds [0].y, from.point [2]});
      }
    } else {
      double freeHeight = getFreeHeight(plan, from, height);
      points.add(new double [] {from.point [0], from.point [1], freeHeight});
      if (way.size() > 1 && Math.abs(freeHeight - height) > 0.5) {
        points.add(new double [] {way.get(1) [0], way.get(1) [1], freeHeight});
      }
    }
    // Along the walls
    double toFreeHeight = to.wall == null ? getFreeHeight(plan, to, height) : height;
    double fall = 0;
    int first = from.wall == null && way.size() > 1 && Math.abs(getFreeHeight(plan, from, height) - height) > 0.5 ? 1 : 0;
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
        keptOut = plan.isKeptOut(from.point [0] + (corner [0] - from.point [0]) * i / 20, from.point [1] + (corner [1] - from.point [1]) * i / 20)
            || plan.isKeptOut(corner [0] + (to.point [0] - corner [0]) * i / 20, corner [1] + (to.point [1] - corner [1]) * i / 20);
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
    if (from.wall == null && to.wall == null && slope == 0 && height > 0
        && Math.hypot(to.point [0] - from.point [0], to.point [1] - from.point [1]) < 500) {
      double across = Math.max(getFreeHeight(plan, from, height), getFreeHeight(plan, to, height));
      List<double []> points = routeAcross(plan, from, to, across);
      if (points != null) {
        return points;
      }
    }
    return routeAlongWalls(plan, from, to, height, slope);
  }

  /**
   * Returns what is wrong with the way of a run: the doors and the windows it crosses, the rooms it
   * shows in, and its parts that follow no wall.
   */
  private List<String> getRunProblems(HomePieceOfFurniture piece, List<double []> points, RunPlan plan) {
    List<String> problems = new ArrayList<String>();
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
      if (flat > 40 && flat > 3 * Math.abs(end [2] - start [2])) {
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
        double z = start [2] + (end [2] - start [2]) * t;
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
              if (z < getCeilingHeightAt(plan.level, x, y, null) - 1) {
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
    return problems;
  }

  private static List<double []> getRunPoints(Map<?, ?> run) {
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

  private void addRun(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    Object [] from = getRunEnd(command, "from");
    Object [] to = getRunEnd(command, "to");
    HomePieceOfFurniture fromDevice = from != null ? (HomePieceOfFurniture)from [1] : null;
    HomePieceOfFurniture toDevice = to != null ? (HomePieceOfFurniture)to [1] : null;
    // Its system: given, or the one of the device it starts from
    String system = command.getString("system");
    if (system == null) {
      HomePieceOfFurniture device = fromDevice != null && getType(fromDevice) != null ? fromDevice : toDevice;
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
    }
    if (!AssistantDevices.SYSTEMS.contains(system) || system.equals("electrical.panels")) {
      throw new IOException("\"system\" is one of " + join(AssistantDevices.SYSTEMS, ", "));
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
    String temperature = command.getString("temperature") != null ? command.getString("temperature").trim().toLowerCase(Locale.ENGLISH) : null;
    if (temperature != null && !temperature.equals("hot") && !temperature.equals("cold")) {
      throw new IOException("\"temperature\" is hot or cold");
    }
    Level level = fromDevice != null ? fromDevice.getLevel() : toDevice != null ? toDevice.getLevel()
        : this.executor.getShapeCommands().getLevel(command, command.getAction(), notes);
    List<List<double []>> paths = new ArrayList<List<double []>>();
    List<String> temperatures = new ArrayList<String>();
    RunPlan checkedPlan = null;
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
      double ceiling = getCeilingHeight(level, fromDevice != null ? getHostWall(fromDevice.getProperty(HOST_PROPERTY)) : null);
      String via = command.getString("via") != null ? command.getString("via").trim().toLowerCase(Locale.ENGLISH)
          : system.startsWith("electrical") || system.startsWith("hvac") ? "ceiling" : "floor";
      if (!via.matches("ceiling|floor|vent|attic|joists|crawlspace|slab")) {
        throw new IOException("\"via\" is ceiling (up in the wall, then across over the ceiling), floor (down in the wall, then "
            + "across under the floor) or vent (straight up through the roof, from a drain)");
      }
      if (via.equals("vent")) {
        // Up in the wall and out of the roof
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
        double [] end = (double [])to [0];
        boolean high = via.equals("ceiling") || via.equals("attic");
        String strategy = getStrategy(command);
        List<Room> keptRooms = new ArrayList<Room>();
        RunPlan plan = strategy.equals("walls")
            ? new RunPlan(level, getKeepout(command, level, keptRooms), keptRooms, system.startsWith("plumbing")) : null;
        boolean alongWalls = plan != null;
        double height = command.getDouble("height", high ? ceiling + 10 : -15);
        double slope = "plumbing.dwv".equals(system) ? command.getDouble("slope", 0.0208) : 0;
        if (!(slope >= 0 && slope <= 0.5)) {
          throw new IOException("\"slope\" is the fall of a drain, as 0.0208 for 1/4 in per foot");
        }
        if ("plumbing.supply".equals(system) && temperature == null && fromDevice != null && getType(fromDevice) != null
            && "supply_stub".equals(getType(fromDevice).name)) {
          // The hot and the cold of a pair of stubs, side by side
          Wall wall = getHostWall(fromDevice.getProperty(HOST_PROPERTY));
          double dx = wall != null ? (wall.getXEnd() - wall.getXStart()) / wall.getLength() : 1;
          double dy = wall != null ? (wall.getYEnd() - wall.getYStart()) / wall.getLength() : 0;
          for (int side = -1; side <= 1; side += 2) {
            // Hot at the left of who faces the wall
            boolean hot = side * (dx * Math.cos(fromDevice.getAngle()) + dy * Math.sin(fromDevice.getAngle())) < 0;
            double [] pairStart = {start [0] + dx * 10 * side, start [1] + dy * 10 * side, start [2]};
            double [] pairEnd = {end [0] + (hot ? 0 : 6), end [1] + (hot ? 0 : 6), end [2]};
            List<double []> points = null;
            if (plan != null) {
              RunEnd pairFrom = getRunEnd(pairStart, fromDevice);
              pairFrom.offset = Math.max(0, Math.min(wall != null ? wall.getLength() : 0, pairFrom.offset + 10 * side));
              points = routeRun(plan, pairFrom, getRunEnd(toDevice != null ? end : pairEnd, toDevice), height - (hot ? 0 : 5), 0);
            }
            if (points == null) {
              alongWalls = false;
              points = route(pairStart, pairEnd, height - (hot ? 0 : 5), 0);
            }
            paths.add(points);
            temperatures.add(hot ? "hot" : "cold");
          }
        } else {
          List<double []> points = plan != null ? routeRun(plan, getRunEnd(start, fromDevice), getRunEnd(end, toDevice), height, slope) : null;
          if (points == null) {
            alongWalls = false;
            points = route(start, end, height, slope);
          }
          paths.add(points);
          temperatures.add("plumbing.supply".equals(system) && temperature == null ? "cold" : temperature);
        }
        way = (high ? "up in the wall, " + (alongWalls ? "along the walls " : "across ") + format(height) + " cm above the floor, over the ceiling"
            : "down in the wall, " + (alongWalls ? "along the walls " : "across ") + format(-height) + " cm under the floor")
            + (slope > 0 ? ", falling " + format(slope * 100) + " cm per meter" : "")
            + (plan != null && !alongWalls ? " (the walls don't join its two ends" + (plan.keepout != null ? " out of the area to keep out of" : "")
                + ": it goes straight across, along x then y)" : "");
        if (plan != null) {
          checkedPlan = plan;
        }
      }
    }
    List<String> done = new ArrayList<String>();
    List<String> problems = new ArrayList<String>();
    double total = 0;
    for (int i = 0; i < paths.size(); i++) {
      HomePieceOfFurniture piece = createRun(level, paths.get(i), system, size, temperatures.get(i), circuit,
          status != null ? status : command.getParameters().get("points") != null ? "as_built" : "assumed", fromDevice, toDevice);
      this.executor.getShapeCommands().add(piece);
      tally [0]++;
      done.add(getId(piece) + " \"" + piece.getName() + "\"");
      total += getRunLength(piece);
      problems.addAll(getRunProblems(piece, getRunPoints(getRun(piece)), checkedPlan != null ? checkedPlan : new RunPlan(level, null, null, false)));
    }
    HomeItemTags.showTagsColumn(this.home);
    notes.add("Added the " + (done.size() == 1 ? "run " : "runs ") + join(done, " and ") + " (" + system + "), " + way + ": "
        + format(total / 100) + " m" + (circuit != null ? ", circuit \"" + circuit + "\"" : "")
        + ". It is inside the walls, the floor or the ceiling: get_3d_image with \"xray_walls\":true shows it, the plan draws it "
        + "as a line, and it doesn't follow the walls or the devices that move"
        + (problems.isEmpty() ? "" : ". To look at: " + join(problems, "; ")));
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

  private static double getRunLength(HomePieceOfFurniture piece) {
    Map<?, ?> run = getRun(piece);
    return run != null && run.get("length") instanceof Number ? ((Number)run.get("length")).doubleValue() : 0;
  }

  /**
   * Joins the devices of a circuit by cables, from its panel to the closest device and from each
   * device to the closest one that isn't fed yet.
   */
  private void routeCircuit(AssistantCommand command, int [] tally, List<String> notes) throws IOException {
    String name = command.getString("circuit") != null ? command.getString("circuit").trim()
        : command.getString("name") != null ? command.getString("name").trim() : "";
    if (name.length() == 0) {
      throw new IOException("give the \"circuit\" to route");
    }
    Map<String, Object> circuit = findCircuit(getCircuits(), name);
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
      if (run != null && name.equalsIgnoreCase(String.valueOf(run.get("circuit"))) && "assumed".equals(run.get("status"))) {
        oldRuns.add(piece);
      }
    }
    if (!oldRuns.isEmpty()) {
      this.executor.beginTurnUpdate();
      this.homeController.getPlanController().deleteItems(oldRuns);
      tally [5] += oldRuns.size();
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
    List<String> problems = new ArrayList<String>();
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
        // Up through the floor of the upper level, in the wall of the device
        to = getRunEnd(new double [] {upperAnchor [0], upperAnchor [1], upperAnchor [2] + rise}, null);
        to.freeHeight = height;
        risers++;
      } else {
        // Up in the wall of the upper level the closest to the device, then over its ceiling
        double [] foot = {upperAnchor [0], upperAnchor [1]};
        double closestWall = Double.MAX_VALUE;
        for (Wall wall : this.home.getWalls()) {
          if (wall.getLevel() == upper.getLevel() && HomeQuantities.isStraight(wall) && wall.getLength() >= 1) {
            double along = Math.max(0, Math.min(1, ((upperAnchor [0] - wall.getXStart()) * (wall.getXEnd() - wall.getXStart())
                + (upperAnchor [1] - wall.getYStart()) * (wall.getYEnd() - wall.getYStart())) / (wall.getLength() * wall.getLength())));
            double x = wall.getXStart() + (wall.getXEnd() - wall.getXStart()) * along;
            double y = wall.getYStart() + (wall.getYEnd() - wall.getYStart()) * along;
            if (Math.hypot(x - upperAnchor [0], y - upperAnchor [1]) < closestWall) {
              closestWall = Math.hypot(x - upperAnchor [0], y - upperAnchor [1]);
              foot = new double [] {x, y};
            }
          }
        }
        double over = rise + Math.max(getCeilingHeight(upper.getLevel(), null),
            getCeilingHeightAt(upper.getLevel(), upperAnchor [0], upperAnchor [1], null)) + 10;
        to = getRunEnd(new double [] {foot [0], foot [1], over}, null);
        to.freeHeight = height;
        upperPoints.add(new double [] {upperAnchor [0], upperAnchor [1], over});
        upperPoints.add(new double [] {upperAnchor [0], upperAnchor [1], upperAnchor [2] + rise});
        risers++;
      }
      List<double []> points = strategy.equals("walls") ? routeRun(plan, from, to, height, 0) : null;
      if (points == null) {
        points = route(from.point, to.point, height, 0);
        if (strategy.equals("walls")) {
          straight++;
        }
      }
      points.addAll(upperPoints);
      if (lower != last) {
        Collections.reverse(points);
      }
      AssistantSymbols.Type type = getType(closest);
      HomePieceOfFurniture piece = createRun(level, points,
          AssistantDevices.isLight(type) || AssistantDevices.isSwitch(type) ? "electrical.lighting" : "electrical.power",
          size, null, name, "assumed", last, closest);
      this.executor.getShapeCommands().add(piece);
      tally [0]++;
      count++;
      total += getRunLength(piece);
      problems.addAll(getRunProblems(piece, getRunPoints(getRun(piece)), plan));
      last = closest;
    }
    notes.add("Routed the circuit \"" + name + "\": " + count + (count == 1 ? " cable " : " cables ") + size + ", " + format(total / 100)
        + " m, " + (panel != null ? "from the panel " + describe(panel) + " " : "")
        + "from device to device, " + (strategy.equals("walls")
            ? "up in the walls beside the doors and the windows, then along the walls over the ceiling; a light of a ceiling is "
                + "joined straight from the closest wall, or from the light before it"
            : "up in the walls and straight across over the ceiling")
        + (risers > 0 ? "; " + risers + (risers == 1 ? " cable goes" : " cables go") + " up through the floor to the level above" : "")
        + (straight > 0 ? "; " + straight + (straight == 1 ? " cable goes" : " cables go") + " straight across, as the walls don't join its ends" : "")
        + (oldRuns.isEmpty() ? "" : "; its " + oldRuns.size() + " assumed runs were replaced")
        + ". They are assumed runs, where a cable may be, not where it is: add_run with \"points\" draws one that was seen"
        + (problems.isEmpty() ? "" : ". To look at: " + join(problems, "; ")));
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
        String key = "2|" + (String.valueOf(run.get("system")).startsWith("electrical") ? "Cable"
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

  private Room getRoom(String token) throws IOException {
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
      // Along the walls
      for (HomeQuantities.Facing facing : isBathroom(room) ? Collections.<HomeQuantities.Facing>emptyList() : facings) {
        for (double [] space : getWallSpaces(facing, outlet.height)) {
          double length = space [1] - space [0];
          if (length < MIN_WALL_SPACE) {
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
            if (!hasDeviceNear(devices, proposals, proposal.x, proposal.y, OUTLET_REACH * 0.6, outletTypes)) {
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
              AssistantSymbols.ELECTRICAL.equals(proposal.type.category) ? command.getString("circuit") : null);
          if (proposal.wall != null) {
            proposal.piece.setProperty(HOST_PROPERTY, formatHost(proposal.wall, proposal.left, proposal.offset));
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
          .append("The wall space that goes on around a corner and the loads of the circuits aren't worked out: ")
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
                // Along the walls: the distance in the room is the least it can be
                closest = Math.min(closest, Math.hypot(outlet.getX() - place [0], outlet.getY() - place [1]));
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
      RunPlan plan = plans.get(piece.getLevel());
      if (plan == null) {
        plan = new RunPlan(piece.getLevel(), null, null, false);
        plans.put(piece.getLevel(), plan);
      }
      for (String problem : getRunProblems(piece, getRunPoints(run), plan)) {
        if (problem.startsWith("[run_diagonal]")) {
          infos.add(problem + ": add_run and route_circuit follow the walls unless \"strategy\":\"direct\"");
        } else {
          warnings.add(problem + ": delete it and route it again (add_run, route_circuit), or give its \"points\"");
        }
      }
    }
    StringBuilder text = new StringBuilder("Systems check: " + allDevices.size() + (allDevices.size() == 1 ? " device, " : " devices, ")
        + circuits.size() + (circuits.size() == 1 ? " circuit, " : " circuits, ") + runCount + (runCount == 1 ? " run; " : " runs; ")
        + (warnings.isEmpty() && infos.isEmpty() ? "nothing to report"
            : warnings.size() + (warnings.size() == 1 ? " warning, " : " warnings, ") + infos.size() + " info"));
    for (String warning : warnings) {
      text.append("\n- warning ").append(warning);
    }
    for (String info : infos) {
      text.append("\n- info ").append(info);
    }
    text.append("\nThis is advice from the usual rules, not a check of an electrical or plumbing code.");
    notes.add(text.toString());
  }
}

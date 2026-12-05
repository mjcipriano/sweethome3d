/*
 * HomeCircuits.java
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeFurnitureGroup;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;

/**
 * The circuits and the panels of a home as a view shows them: the directory of a panel laid out as the
 * card of its door, odd spaces at the left and even ones at the right, each circuit with its breaker,
 * its devices and its load. The circuits are changed by the commands <code>add_circuit</code>,
 * <code>modify_circuit</code>, <code>delete_circuit</code> and <code>import_directory</code>.
 * @author Sweet Home 3D
 */
public final class HomeCircuits {
  /** The property of a home that keeps its circuits. */
  public static final String CIRCUITS_PROPERTY = AssistantDeviceCommands.CIRCUITS_PROPERTY;
  /** The part of the capacity of its breaker a circuit is kept under, in percent. */
  public static final int MAX_LOAD_PERCENT = 80;

  /** The sizes of breakers a trailing number of a line of a directory is read as. */
  private static final List<Integer> BREAKER_SIZES = Arrays.asList(15, 20, 25, 30, 35, 40, 45, 50, 60, 70, 80, 90, 100, 125, 150, 200);

  private HomeCircuits() {
  }

  /**
   * A circuit with its breaker and what is on it.
   */
  public static final class Circuit {
    public String  name;
    /** The id of its panel, or <code>null</code>. */
    public String  panelId;
    /** The spaces of its breaker in its panel: none, one, or two for a breaker with two poles. */
    public int []  spaces = {};
    public double  amps = 15;
    public int     poles = 1;
    public double  voltage = 120;
    public boolean afci;
    public boolean gfci;
    public String  description;
    public int     deviceCount;
    /** The load of its devices in VA. */
    public double  load;

    /**
     * Returns the load of this circuit in percent of what its breaker carries.
     */
    public int getLoadPercent() {
      double capacity = this.amps * this.voltage;
      return capacity > 0 ? (int)Math.round(this.load * 100 / capacity) : 0;
    }

    /**
     * Returns <code>true</code> if this circuit is over the 80 % a circuit is kept under.
     */
    public boolean isOverloaded() {
      return getLoadPercent() > MAX_LOAD_PERCENT;
    }

    /**
     * Returns AFCI, GFCI, AFCI/GFCI or an empty string.
     */
    public String getProtection() {
      return this.afci && this.gfci ? "AFCI/GFCI" : this.afci ? "AFCI" : this.gfci ? "GFCI" : "";
    }

    @Override
    public String toString() {
      return this.name;
    }
  }

  /**
   * A space of a panel: free, or with the breaker of a circuit.
   */
  public static final class Slot {
    public final int      space;
    /** The circuit whose breaker is in this space, or <code>null</code> if it's free. */
    public final Circuit  circuit;
    /** The other circuits that name the same space, as "bath &amp; hall" on one breaker. */
    public final List<Circuit> sharing;
    /** <code>true</code> for the second space of a breaker with two poles. */
    public final boolean  secondPole;

    Slot(int space, Circuit circuit, List<Circuit> sharing, boolean secondPole) {
      this.space = space;
      this.circuit = circuit;
      this.sharing = sharing;
      this.secondPole = secondPole;
    }

    public boolean isFree() {
      return this.circuit == null;
    }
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
   * Returns the electrical panels of a home.
   */
  public static List<HomePieceOfFurniture> getPanels(Home home) {
    List<HomePieceOfFurniture> panels = new ArrayList<HomePieceOfFurniture>();
    for (HomePieceOfFurniture device : HomeSystems.getDevices(home)) {
      if ("panel".equals(HomeSystems.getTypeName(device))) {
        panels.add(device);
      }
    }
    return panels;
  }

  /**
   * Returns the count of spaces of a panel as it was given to it, or 0.
   */
  public static int getPanelSpaces(HomePieceOfFurniture panel) {
    try {
      return panel != null && panel.getProperty(AssistantDeviceCommands.PANEL_SPACES_PROPERTY) != null
          ? (int)Double.parseDouble(panel.getProperty(AssistantDeviceCommands.PANEL_SPACES_PROPERTY)) : 0;
    } catch (NumberFormatException ex) {
      return 0;
    }
  }

  /**
   * Returns the size of the main breaker of a panel in amperes, or 0.
   */
  public static int getPanelAmps(HomePieceOfFurniture panel) {
    try {
      return panel != null && panel.getProperty(AssistantDeviceCommands.PANEL_AMPS_PROPERTY) != null
          ? (int)Double.parseDouble(panel.getProperty(AssistantDeviceCommands.PANEL_AMPS_PROPERTY)) : 0;
    } catch (NumberFormatException ex) {
      return 0;
    }
  }

  /**
   * Returns the circuits defined in a home, with the count and the load of their devices.
   */
  public static List<Circuit> getCircuits(Home home) {
    List<Circuit> circuits = new ArrayList<Circuit>();
    String text = home.getProperty(AssistantDeviceCommands.CIRCUITS_PROPERTY);
    if (text == null) {
      return circuits;
    }
    List<HomePieceOfFurniture> devices = HomeSystems.getDevices(home);
    try {
      Object parsed = JSONParser.parse(text);
      if (parsed instanceof List) {
        for (Object item : (List<?>)parsed) {
          if (!(item instanceof Map) || ((Map<?, ?>)item).get("name") == null) {
            continue;
          }
          Map<?, ?> map = (Map<?, ?>)item;
          Circuit circuit = new Circuit();
          circuit.name = String.valueOf(map.get("name"));
          circuit.panelId = map.get("panel") != null ? String.valueOf(map.get("panel")) : null;
          if (map.get("breaker") instanceof List) {
            List<?> breakers = (List<?>)map.get("breaker");
            circuit.spaces = new int [breakers.size()];
            for (int i = 0; i < circuit.spaces.length; i++) {
              circuit.spaces [i] = breakers.get(i) instanceof Number ? ((Number)breakers.get(i)).intValue() : 0;
            }
          }
          circuit.amps = map.get("amps") instanceof Number ? ((Number)map.get("amps")).doubleValue() : 15;
          circuit.poles = map.get("poles") instanceof Number && ((Number)map.get("poles")).intValue() == 2 ? 2 : 1;
          circuit.voltage = map.get("voltage") instanceof Number ? ((Number)map.get("voltage")).doubleValue()
              : circuit.poles == 2 ? 240 : 120;
          circuit.afci = Boolean.TRUE.equals(map.get("afci"));
          circuit.gfci = Boolean.TRUE.equals(map.get("gfci"));
          circuit.description = map.get("description") != null ? String.valueOf(map.get("description")) : null;
          for (HomePieceOfFurniture device : devices) {
            if (circuit.name.equalsIgnoreCase(HomeSystems.getCircuit(device))) {
              circuit.deviceCount++;
              circuit.load += AssistantDeviceCommands.getLoad(device);
            }
          }
          circuits.add(circuit);
        }
      }
    } catch (RuntimeException ex) {
      // No circuit
    }
    return circuits;
  }

  /**
   * Returns the circuit of a home with a name, or <code>null</code>.
   */
  public static Circuit getCircuit(Home home, String name) {
    if (name != null) {
      for (Circuit circuit : getCircuits(home)) {
        if (circuit.name.equalsIgnoreCase(name.trim())) {
          return circuit;
        }
      }
    }
    return null;
  }

  /**
   * Returns the circuits of a panel: the ones that name it, and the ones that name none when the home
   * has one panel at most.
   * @param panel a panel, or <code>null</code> for the circuits without panel
   */
  public static List<Circuit> getCircuits(Home home, HomePieceOfFurniture panel) {
    List<HomePieceOfFurniture> panels = getPanels(home);
    List<String> panelIds = new ArrayList<String>();
    for (HomePieceOfFurniture other : panels) {
      panelIds.add(other.getId());
    }
    List<Circuit> circuits = new ArrayList<Circuit>();
    for (Circuit circuit : getCircuits(home)) {
      boolean known = circuit.panelId != null && panelIds.contains(circuit.panelId);
      if (panel != null ? known && circuit.panelId.equals(panel.getId()) || !known && panels.size() == 1 : !known) {
        circuits.add(circuit);
      }
    }
    return circuits;
  }

  /**
   * Returns the directory of a panel as the card of its door: a row for two spaces, the odd one at the
   * left and the even one at the right, with the free ones, up to the count of spaces of the panel or
   * the last one that is used.
   * @param panel a panel, or <code>null</code> for the circuits without panel
   */
  public static List<Slot []> getDirectory(Home home, HomePieceOfFurniture panel) {
    Map<Integer, List<Object []>> used = new LinkedHashMap<Integer, List<Object []>>();
    int count = getPanelSpaces(panel);
    for (Circuit circuit : getCircuits(home, panel)) {
      for (int i = 0; i < circuit.spaces.length; i++) {
        Integer space = Integer.valueOf(circuit.spaces [i]);
        if (space.intValue() < 1) {
          continue;
        }
        if (used.get(space) == null) {
          used.put(space, new ArrayList<Object []>());
        }
        used.get(space).add(new Object [] {circuit, Boolean.valueOf(i > 0)});
        count = Math.max(count, space.intValue());
      }
    }
    count = Math.min(200, count + count % 2);
    List<Slot []> rows = new ArrayList<Slot []>();
    for (int space = 1; space <= count; space += 2) {
      Slot [] row = new Slot [2];
      for (int side = 0; side < 2; side++) {
        List<Object []> circuits = used.get(Integer.valueOf(space + side));
        if (circuits == null) {
          row [side] = new Slot(space + side, null, new ArrayList<Circuit>(), false);
        } else {
          List<Circuit> sharing = new ArrayList<Circuit>();
          for (int i = 1; i < circuits.size(); i++) {
            sharing.add((Circuit)circuits.get(i) [0]);
          }
          row [side] = new Slot(space + side, (Circuit)circuits.get(0) [0], sharing, ((Boolean)circuits.get(0) [1]).booleanValue());
        }
      }
      rows.add(row);
    }
    return rows;
  }

  /**
   * Returns the circuits of a panel whose breaker has no space yet.
   */
  public static List<Circuit> getCircuitsWithoutSpace(Home home, HomePieceOfFurniture panel) {
    List<Circuit> circuits = new ArrayList<Circuit>();
    for (Circuit circuit : getCircuits(home, panel)) {
      if (circuit.spaces.length == 0 || circuit.spaces [0] < 1) {
        circuits.add(circuit);
      }
    }
    return circuits;
  }

  /**
   * Returns the devices on a circuit.
   */
  public static List<HomePieceOfFurniture> getDevices(Home home, String circuit) {
    List<HomePieceOfFurniture> devices = new ArrayList<HomePieceOfFurniture>();
    if (circuit != null) {
      for (HomePieceOfFurniture device : HomeSystems.getDevices(home)) {
        if (circuit.equalsIgnoreCase(HomeSystems.getCircuit(device))) {
          devices.add(device);
        }
      }
    }
    return devices;
  }

  /**
   * Returns the cables of a circuit.
   */
  public static List<HomePieceOfFurniture> getRuns(Home home, String circuit) {
    List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>();
    List<HomePieceOfFurniture> runs = new ArrayList<HomePieceOfFurniture>();
    if (circuit != null) {
      collect(home.getFurniture(), pieces);
      for (HomePieceOfFurniture piece : pieces) {
        if (HomeSystems.isRun(piece) && circuit.equalsIgnoreCase(HomeSystems.getRunCircuit(piece))) {
          runs.add(piece);
        }
      }
    }
    return runs;
  }

  /**
   * Returns <code>true</code> if a device or a run belongs to a circuit: it is on it, or it is its panel.
   */
  public static boolean isOnCircuit(Home home, HomePieceOfFurniture piece, String circuit) {
    if (circuit == null) {
      return false;
    } else if (HomeSystems.isRun(piece)) {
      return circuit.equalsIgnoreCase(HomeSystems.getRunCircuit(piece));
    } else if (circuit.equalsIgnoreCase(HomeSystems.getCircuit(piece))) {
      return true;
    } else if ("panel".equals(HomeSystems.getTypeName(piece))) {
      Circuit description = getCircuit(home, circuit);
      return description != null && (piece.getId().equals(description.panelId)
          || description.panelId == null && getPanels(home).size() == 1);
    }
    return false;
  }

  private static final Pattern LINE_PATTERN = Pattern.compile(
      "^\\s*#?(\\d{1,3}(?:\\s*[/&,+-]\\s*\\d{1,3})?)\\s*[:.)\\]-]?\\s+(.+?)\\s*$");
  private static final Pattern AMPS_PATTERN = Pattern.compile(
      "^(.*?)[\\s,;:(-]+(\\d{1,3})\\s*(a|amp|amps|ampere|amperes)?\\)?$", Pattern.CASE_INSENSITIVE);

  /**
   * Reads the directory of a panel as it is typed or pasted: a line for each breaker with the number
   * of its space, or two numbers for a breaker with two poles, its label and its amperes, as
   * "1  Kitchen counter 20A" or "2/4 Heat upstairs 40 A"; or the <code>entries</code> of the command
   * <code>import_directory</code> written in JSON.
   * @param problems gets the lines that couldn't be read
   * @return the entries <code>import_directory</code> takes
   */
  public static List<Map<String, Object>> parseDirectory(String text, List<String> problems) {
    List<Map<String, Object>> entries = new ArrayList<Map<String, Object>>();
    String trimmed = text.trim();
    if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
      try {
        Object parsed = JSONParser.parse(trimmed);
        if (parsed instanceof Map && ((Map<?, ?>)parsed).get("entries") != null) {
          parsed = ((Map<?, ?>)parsed).get("entries");
        }
        if (parsed instanceof Map) {
          parsed = java.util.Collections.singletonList(parsed);
        }
        if (parsed instanceof List) {
          for (Object entry : (List<?>)parsed) {
            if (entry instanceof Map && ((Map<?, ?>)entry).get("breaker") != null) {
              Map<String, Object> copy = new LinkedHashMap<String, Object>();
              for (Map.Entry<?, ?> field : ((Map<?, ?>)entry).entrySet()) {
                copy.put(String.valueOf(field.getKey()), field.getValue());
              }
              entries.add(copy);
            } else if (problems != null) {
              problems.add("An entry without \"breaker\": " + JSONParser.toJSON(entry));
            }
          }
          return entries;
        }
      } catch (RuntimeException ex) {
        if (problems != null) {
          problems.add("This isn't the JSON of the entries of a directory: " + ex.getMessage());
        }
        return entries;
      }
    }
    for (String line : text.split("\\r?\\n")) {
      // The cells of a line copied from a sheet are apart by tabs or bars, and a line may hold the two
      // breakers of a row of the card: a cell that starts with a space number after a label starts a breaker
      StringBuilder part = new StringBuilder();
      boolean labelRead = false;
      boolean ampsRead = false;
      for (String cell : line.split("\\t+|\\s*\\|\\s*")) {
        cell = cell.trim();
        if (cell.length() == 0) {
          continue;
        }
        boolean space = cell.matches("#?\\d{1,3}(\\s*[/&,+-]\\s*\\d{1,3})?[:.)]?");
        Matcher matcher = LINE_PATTERN.matcher(cell);
        boolean breaker = matcher.matches();
        Matcher ampsMatcher = Pattern.compile("(\\d{1,3})\\s*(a|amp|amps)?", Pattern.CASE_INSENSITIVE).matcher(cell);
        boolean amps = ampsMatcher.matches()
            && (ampsMatcher.group(2) != null || BREAKER_SIZES.contains(Integer.valueOf(ampsMatcher.group(1))));
        if (part.length() > 0 && labelRead && !ampsRead && amps) {
          part.append(' ').append(cell);
          ampsRead = true;
        } else if (part.length() > 0 && labelRead && (space || breaker)) {
          addEntry(part.toString(), entries, problems);
          part.setLength(0);
          part.append(cell);
          labelRead = breaker;
          ampsRead = breaker && getAmps(matcher.group(2)) != null;
        } else {
          boolean first = part.length() == 0;
          part.append(first ? "" : " ").append(cell);
          labelRead |= first ? breaker : !space;
          ampsRead |= first && breaker && getAmps(matcher.group(2)) != null;
        }
      }
      if (part.length() > 0) {
        addEntry(part.toString(), entries, problems);
      }
    }
    return entries;
  }

  /**
   * Returns the amperes at the end of a label, or <code>null</code>: "Bedroom 2" keeps its 2, a number
   * without unit being amperes if it's the size of a breaker.
   */
  private static Integer getAmps(String label) {
    Matcher matcher = AMPS_PATTERN.matcher(label.trim());
    if (matcher.matches()) {
      int number = Integer.parseInt(matcher.group(2));
      if (matcher.group(3) != null ? number >= 1 && number <= 400 : BREAKER_SIZES.contains(Integer.valueOf(number))) {
        return Integer.valueOf(number);
      }
    }
    return null;
  }

  private static void addEntry(String part, List<Map<String, Object>> entries, List<String> problems) {
    Matcher matcher = LINE_PATTERN.matcher(part);
    if (!matcher.matches()) {
      if (problems != null && !part.trim().matches("#?\\d{1,3}(\\s*[/&,+-]\\s*\\d{1,3})?[:.)]?")) {
        problems.add("Not read, no space number at its start: \"" + part.trim() + "\"");
      }
      return;
    }
    String breaker = matcher.group(1).replaceAll("\\s*[/&,+-]\\s*", "/");
    String label = matcher.group(2).trim();
    Integer amps = getAmps(label);
    if (amps != null) {
      Matcher ampsMatcher = AMPS_PATTERN.matcher(label);
      ampsMatcher.matches();
      label = ampsMatcher.group(1).trim();
    }
    label = label.replaceAll("[\\s,;:-]+$", "");
    if (label.toLowerCase(Locale.ENGLISH).matches("(spare|space|blank|empty|unused|free|-+|\\.+)?")) {
      // A space that is free
      return;
    }
    Map<String, Object> entry = new LinkedHashMap<String, Object>();
    entry.put("breaker", breaker.indexOf('/') > 0 ? (Object)breaker : (Object)Integer.valueOf(breaker));
    entry.put("label", label);
    if (amps != null) {
      entry.put("amps", amps);
    }
    entries.add(entry);
  }
}

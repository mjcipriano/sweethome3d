/*
 * HomeWallElevation.java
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.LengthUnit;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * The elevation of one side of a wall, seen square on from the room: its doors and its windows, the
 * devices of the building systems that stand on it at their height, the runs in the wall and the
 * ones that cross it, its studs, and rulers along its floor and its side. It is the drawing that
 * tells where a wall can be drilled, the one of the picture MCP clients get and of the window that
 * edits what is on a wall. {@link #draw(int, int, Options, List) draw} lays the wall out in a
 * rectangle of pixels and returns shapes to paint; after it, {@link #getOffsetAt(double) getOffsetAt}
 * and {@link #getHeightAt(double) getHeightAt} give back the place in the wall of a point of the
 * drawing, and {@link #getItems() getItems} what was drawn with its place in the wall.
 */
public final class HomeWallElevation {
  private static final int ELECTRICAL_COLOR = 0xFFA93226;
  private static final int PLUMBING_COLOR = 0xFF1F618D;
  private static final int HOT_COLOR = 0xFFC0392B;
  private static final int DRAIN_COLOR = 0xFF1E8449;
  private static final int GAS_COLOR = 0xFFB7950B;
  private static final int HVAC_COLOR = 0xFF7D3C98;
  private static final int LINE_COLOR = 0xFF202020;
  private static final int RULER_COLOR = 0xFF4A4A4A;
  private static final int GUIDE_COLOR = 0xFF4F7CAC;
  /** A part of a run shorter than this in the elevation is a point: a cable that goes through the thickness of the wall. */
  private static final double MINIMUM_RUN_PART = 1;
  /** A point of a run farther than this from the middle of a wall is at one of its sides. */
  private static final double CROSSING_SIDE = 1;

  /**
   * What an elevation draws.
   */
  public static final class Options {
    /** The devices that stand on the side drawn. */
    public boolean    devices = true;
    /** The outline of the devices that stand on the other side of the wall. */
    public boolean    otherSide = true;
    /** The runs in the wall and the ones that go through it. */
    public boolean    runs = true;
    /** The studs, the plates, the headers and the blocks of the wall. */
    public boolean    studs;
    /** The distance in cm between the studs of a wall that has no stored layout. */
    public double     studSpacing = HomeWallStuds.DEFAULT_SPACING;
    /** The rulers along the floor and at the side, and the size of the wall. */
    public boolean    dimensions = true;
    /** The usual heights of outlets and of switches. */
    public boolean    guides = true;
    /** The name of the wall at the top of the drawing. */
    public boolean    title = true;
    /** The unit of the rulers, or <code>null</code> for centimeters. */
    public LengthUnit unit;
  }

  /**
   * Something an elevation draws, with its place in the wall: distances in cm from the start
   * point of the wall, and heights above its floor.
   */
  public static final class Item {
    /** The kinds of items. */
    public enum Kind {DEVICE, OPENING, STUD, BLOCK, RUN, CROSSING}

    private final Kind                 kind;
    private final HomePieceOfFurniture piece;
    private final HomeWallStuds.Member member;
    private final double               start;
    private final double               end;
    private final double               bottom;
    private final double               top;
    private final boolean              otherSide;
    private final List<double []>      segments = new ArrayList<double []>();

    Item(Kind kind, HomePieceOfFurniture piece, HomeWallStuds.Member member, double start, double end,
         double bottom, double top, boolean otherSide) {
      this.kind = kind;
      this.piece = piece;
      this.member = member;
      this.start = start;
      this.end = end;
      this.bottom = bottom;
      this.top = top;
      this.otherSide = otherSide;
    }

    public Kind getKind() {
      return this.kind;
    }

    /**
     * Returns the device, the door, the window or the run, or <code>null</code> for a stud or a block.
     */
    public HomePieceOfFurniture getPiece() {
      return this.piece;
    }

    /**
     * Returns the framing member of a stud or of a block, or <code>null</code>.
     */
    public HomeWallStuds.Member getMember() {
      return this.member;
    }

    /**
     * Returns the distance from the start point of the wall where this item starts.
     */
    public double getStart() {
      return this.start;
    }

    public double getEnd() {
      return this.end;
    }

    /**
     * Returns the distance from the start point of the wall of the middle of this item.
     */
    public double getOffset() {
      return (this.start + this.end) / 2;
    }

    /**
     * Returns the height of the bottom of this item above the floor.
     */
    public double getBottom() {
      return this.bottom;
    }

    public double getTop() {
      return this.top;
    }

    /**
     * Returns the height of the middle of this item above the floor.
     */
    public double getHeight() {
      return (this.bottom + this.top) / 2;
    }

    /**
     * Returns <code>true</code> if this device stands on the side of the wall that isn't drawn.
     */
    public boolean isOtherSide() {
      return this.otherSide;
    }

    /**
     * Returns the parts of a run that are in the wall: each one is {distance of its first end, its
     * height, its index among the points of the run, distance of its second end, its height, its index,
     * then the distance and the height of the two points of the run it lies between}. An end cut at
     * the floor or at the top of the wall has the index -1: the point of the run is under or over it.
     */
    public List<double []> getSegments() {
      return this.segments;
    }
  }

  private final Home       home;
  private final Wall       wall;
  private final boolean    left;
  private final double     length;
  private final float      wallHeight;
  private final float      wallHeightAtEnd;
  private final List<Item> items = new ArrayList<Item>();
  private double           fontSize;
  private boolean          viewSet;
  private double           scale;
  private double           originX;
  private double           floorY;

  public HomeWallElevation(Home home, Wall wall, boolean left) {
    this.home = home;
    this.wall = wall;
    this.left = left;
    this.length = wall.getLength();
    this.wallHeight = wall.getHeight() != null ? wall.getHeight() : home.getWallHeight();
    this.wallHeightAtEnd = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : this.wallHeight;
  }

  /**
   * Sets the size in pixels of the letters the drawing is painted with, which gives the room it
   * keeps for its rulers and its labels. By default, the one of the pictures of the MCP server:
   * the 85th of the width of the drawing, 11 at least.
   */
  public void setFontSize(double fontSize) {
    this.fontSize = fontSize;
  }

  private double getFontSize(int width) {
    return this.fontSize > 0 ? this.fontSize : Math.max(11, width / 85);
  }

  /**
   * Lays the whole wall out in a drawing of the given size, without drawing it.
   */
  public void layout(int width, int height) {
    layout(width, height, null);
  }

  /**
   * Lays the whole wall out in a drawing of the given size, without drawing it, with the room that
   * what <code>options</code> draws around the wall needs.
   */
  public void layout(int width, int height, Options options) {
    double font = getFontSize(width);
    double top = getTop();
    boolean dimensions = options == null || options.dimensions;
    boolean guides = options == null || options.guides;
    double marginLeft = (dimensions ? 5.6 : 2.6) * font;
    // The names of the usual heights are at the right of the wall
    double marginRight = (guides ? 7.2 : 2.6) * font;
    double marginTop = 3.6 * font;
    double marginBottom = (dimensions ? 5.2 : 2.6) * font;
    double availableWidth = Math.max(40, width - marginLeft - marginRight);
    double availableHeight = Math.max(40, height - marginTop - marginBottom);
    this.scale = Math.max(this.length / availableWidth, top / availableHeight);
    this.originX = marginLeft + (availableWidth - this.length / this.scale) / 2;
    this.floorY = marginTop + availableHeight - (availableHeight - top / this.scale) / 2;
    this.viewSet = false;
  }

  /**
   * Sets the part of the wall that the next drawings show, in place of the whole wall.
   * @param scale   the count of cm a pixel shows
   * @param originX the abscissa of the left end of the wall in the drawing
   * @param floorY  the ordinate of the floor of the wall in the drawing
   */
  public void setView(double scale, double originX, double floorY) {
    this.scale = scale;
    this.originX = originX;
    this.floorY = floorY;
    this.viewSet = true;
  }

  /**
   * Returns the abscissa of the left end of the wall in the drawing.
   */
  public double getOriginX() {
    return this.originX;
  }

  /**
   * Returns the ordinate of the floor of the wall in the drawing.
   */
  public double getFloorY() {
    return this.floorY;
  }

  private double getTop() {
    return Math.max(this.wallHeight, this.wallHeightAtEnd);
  }

  /**
   * Returns the length of the wall.
   */
  public double getLength() {
    return this.length;
  }

  /**
   * Returns the height of the wall at a distance from its start point.
   */
  public double getTopAt(double offset) {
    return this.wallHeight + (this.wallHeightAtEnd - this.wallHeight) * Math.max(0, Math.min(1, offset / this.length));
  }

  /**
   * Returns the count of cm a pixel of the drawing shows.
   */
  public double getScale() {
    return this.scale;
  }

  /**
   * Returns <code>true</code> if the drawing shows the left side of the wall: its start point is then at the right.
   */
  public boolean isLeft() {
    return this.left;
  }

  /**
   * Returns the abscissa in the drawing of a point of the wall at a distance from its start point.
   */
  public float getXAt(double offset) {
    return getX(offset);
  }

  /**
   * Returns the ordinate in the drawing of a height above the floor of the wall.
   */
  public float getYAt(double height) {
    return getY(height);
  }

  /**
   * Returns the distance from the start point of the wall of the point drawn at an abscissa.
   */
  public double getOffsetAt(double x) {
    double abscissa = (x - this.originX) * this.scale;
    return this.left ? this.length - abscissa : abscissa;
  }

  /**
   * Returns the height above the floor of the wall of the point drawn at an ordinate.
   */
  public double getHeightAt(double y) {
    return (this.floorY - y) * this.scale;
  }

  /**
   * Returns what the last drawing shows, with its place in the wall.
   */
  public List<Item> getItems() {
    return Collections.unmodifiableList(this.items);
  }

  /**
   * Returns the side of a wall that faces a room, the one with the most devices if <code>room</code>
   * is <code>null</code>, or the left one.
   */
  public static boolean getFace(Home home, Wall wall, Room room) {
    if (room != null) {
      double [] place = AssistantDeviceCommands.getPlaceOnWall(wall, wall.getLength() / 2, true, 30);
      return room.containsPoint((float)place [0], (float)place [1], 1);
    }
    int leftCount = 0;
    int rightCount = 0;
    for (HomePieceOfFurniture device : HomeSystems.getDevices(home)) {
      String [] host = getHost(device);
      if (host != null && host [0].equals(wall.getId())) {
        if ("left".equals(host [1])) {
          leftCount++;
        } else {
          rightCount++;
        }
      }
    }
    return leftCount >= rightCount;
  }

  /**
   * Returns the room that a side of a wall faces, or <code>null</code> if no room is at that side.
   */
  public static Room getRoom(Home home, Wall wall, boolean left) {
    double length = wall.getLength();
    for (double ratio : new double [] {0.5, 0.25, 0.75, 0.1, 0.9}) {
      double [] place = AssistantDeviceCommands.getPlaceOnWall(wall, length * ratio, left, 30);
      for (Room room : home.getRooms()) {
        if (room.getLevel() == wall.getLevel() && room.containsPoint((float)place [0], (float)place [1], 1)) {
          return room;
        }
      }
    }
    return null;
  }

  /**
   * Returns what a device keeps that isn't seen in its model: its <code>plate</code>, its
   * <code>style</code>, its <code>gang</code>, its <code>circuit</code>, its <code>status</code>
   * and its <code>notes</code>, without the ones it doesn't have.
   */
  public static Map<String, String> getDeviceFacts(HomePieceOfFurniture device) {
    Map<String, String> facts = new LinkedHashMap<String, String>();
    String [][] properties = {{"plate", AssistantDeviceCommands.PLATE_PROPERTY}, {"style", AssistantDeviceCommands.STYLE_PROPERTY},
        {"gang", AssistantDeviceCommands.GANG_PROPERTY}, {"circuit", AssistantScheduleCommands.SYMBOL_CIRCUIT_PROPERTY},
        {"status", AssistantDeviceCommands.STATUS_PROPERTY}, {"notes", AssistantDeviceCommands.NOTES_PROPERTY}};
    for (String [] property : properties) {
      String value = device.getProperty(property [1]);
      if (value != null && value.length() > 0) {
        facts.put(property [0], value);
      }
    }
    return facts;
  }

  /**
   * Returns {id of the wall, left or right, distance from the start point of the wall} of a device
   * that stands on a wall, or <code>null</code>.
   */
  public static String [] getHost(HomePieceOfFurniture device) {
    String host = device.getProperty(AssistantDeviceCommands.HOST_PROPERTY);
    String [] values = host != null ? host.split(";") : null;
    return values != null && values.length >= 3 ? values : null;
  }

  /**
   * Returns the part of a segment of the elevation between two heights as {distance of its first end,
   * its height, distance of its second end, its height, 1 if the first end was cut or 0, 1 if the second
   * one was cut or 0}, or <code>null</code> if the segment is over or under these heights.
   * @param start {distance along the wall, distance from its axis, height}
   */
  private static double [] clipToHeights(double [] start, double [] end, double low, double high) {
    if (Math.max(start [2], end [2]) < low || Math.min(start [2], end [2]) > high) {
      return null;
    }
    double [] part = {start [0], start [2], end [0], end [2], 0, 0};
    for (int i = 0; i < 2; i++) {
      double height = part [2 * i + 1];
      double limit = height < low ? low : height > high ? high : height;
      if (limit != height) {
        double otherHeight = i == 0 ? end [2] : start [2];
        double ratio = (limit - height) / (otherHeight - height);
        part [2 * i] += ((i == 0 ? end [0] : start [0]) - part [2 * i]) * ratio;
        part [2 * i + 1] = limit;
        part [4 + i] = 1;
      }
    }
    return part;
  }

  /**
   * Returns the distance from the left end of the drawing of a point of the wall.
   * Seen from its left side, the start of a wall is at the right.
   */
  public double getAbscissa(double offset) {
    return this.left ? this.length - offset : offset;
  }

  private float getX(double offset) {
    return (float)(this.originX + getAbscissa(offset) / this.scale);
  }

  private float getY(double height) {
    return (float)(this.floorY - height / this.scale);
  }

  private static Object [] shape(String kind, float [] points, Integer fill, Integer stroke, float width, String text) {
    return new Object [] {kind, points, fill, stroke, Float.valueOf(width), text};
  }

  /**
   * Returns the rectangle of a part of the wall, given along it and by its heights.
   */
  private Object [] box(double start, double end, double bottom, double top, Integer fill, Integer stroke, float width) {
    return shape("polygon", new float [] {getX(start), getY(bottom), getX(end), getY(bottom), getX(end), getY(top), getX(start), getY(top)},
        fill, stroke, width, null);
  }

  private static String format(double value) {
    return String.valueOf(Math.round(value));
  }

  /**
   * Returns a length written in the unit of the rulers, without its unit.
   */
  private static String formatLength(LengthUnit unit, double length) {
    if (unit == null) {
      return String.valueOf(Math.round(length * 10) / 10.).replaceAll("\\.0$", "");
    }
    return unit.getFormat().format(Float.valueOf((float)length));
  }

  /**
   * Returns a height written with its unit: centimeters when the rulers have no unit.
   */
  private static String formatHeight(LengthUnit unit, double height) {
    return unit == null ? formatLength(unit, height) + " cm" : unit.getFormatWithUnit().format(Float.valueOf((float)height));
  }

  private static String formatLengthWithUnit(LengthUnit unit, double length) {
    if (unit == null) {
      return String.format(Locale.US, "%.2f m", length / 100);
    }
    return unit.getFormatWithUnit().format(Float.valueOf((float)length));
  }

  private static int getColor(String layer, boolean hot) {
    return layer == null ? LINE_COLOR
        : layer.startsWith("electrical") ? ELECTRICAL_COLOR
        : layer.startsWith("lowvoltage") ? 0xFF6C3483
        : layer.equals("plumbing.dwv") ? DRAIN_COLOR
        : layer.equals("plumbing.gas") ? GAS_COLOR
        : layer.startsWith("plumbing") ? (hot ? HOT_COLOR : PLUMBING_COLOR)
        : HVAC_COLOR;
  }

  /**
   * Returns the color an elevation draws a device or a run with.
   */
  public static int getColor(Home home, HomePieceOfFurniture piece) {
    Map<?, ?> run = HomeSystems.isRun(piece) ? AssistantDeviceCommands.getRun(piece) : null;
    boolean hot = run != null && "hot".equals(run.get("temperature"));
    String layer = HomeSystems.getLayer(piece);
    int color = getColor(layer, hot);
    if (run != null && HomeSystems.getLayerColor(home, layer) != null && !hot) {
      color = 0xFF000000 | HomeSystems.getLayerColor(home, layer).intValue();
    }
    return color;
  }

  /**
   * Returns the usual heights of the devices of a wall, in the unit of the rulers:
   * {bottom of the outlets, top of the outlets, switches}.
   */
  public static double [] getUsualHeights(LengthUnit unit) {
    return unit != null && !unit.isMetric()
        ? new double [] {12 * 2.54, 18 * 2.54, 48 * 2.54}
        : new double [] {30, 45, 122};
  }

  /**
   * Adds the shapes of the elevation to <code>shapes</code>, for a picture of the given size, and
   * returns what it shows.
   * @param xray        <code>true</code> to draw the runs in the wall and the devices of its other side
   * @param studSpacing the distance in cm between the studs of a wall that has no stored layout, or 0 to draw no stud
   */
  public String draw(int width, int height, boolean xray, double studSpacing, List<Object []> shapes) {
    Options options = new Options();
    options.runs = xray;
    options.otherSide = xray;
    options.studs = studSpacing >= 10;
    options.studSpacing = studSpacing;
    return draw(width, height, options, shapes);
  }

  /**
   * Adds the shapes of the elevation to <code>shapes</code>, for a picture of the given size, and
   * returns what it shows. The wall fills the picture, unless {@link #setView(double, double, double)
   * setView} gave the part to show.
   */
  public String draw(int width, int height, Options options, List<Object []> shapes) {
    float wallHeight = this.wallHeight;
    float wallHeightAtEnd = this.wallHeightAtEnd;
    double top = getTop();
    if (!this.viewSet) {
      layout(width, height, options);
    }
    float font = (float)getFontSize(width);
    this.items.clear();
    float levelElevation = this.wall.getLevel() != null ? this.wall.getLevel().getElevation() : 0;
    String wallId = HomeItemIds.getId(this.wall);
    StringBuilder text = new StringBuilder("Elevation of the " + (this.left ? "left" : "right") + " side of the wall " + wallId
        + ", seen square on from the room it faces, " + width + " x " + height + " pixels, "
        + String.format(Locale.US, "%.2f", this.scale) + " cm for a pixel. The wall is " + format(this.length) + " cm long and "
        + format(top) + " cm high; the left end of the drawing is its " + (this.left ? "end" : "start") + " point ("
        + format(this.left ? this.wall.getXEnd() : this.wall.getXStart()) + ", "
        + format(this.left ? this.wall.getYEnd() : this.wall.getYStart()) + "). Distances are from that left end, heights above the floor.");
    float wallLeftX = (float)this.originX;
    float wallRightX = (float)(this.originX + this.length / this.scale);

    // The wall and the floor
    shapes.add(shape("polygon", new float [] {getX(0), getY(0), getX(this.length), getY(0),
        getX(this.length), getY(wallHeightAtEnd), getX(0), getY(wallHeight)}, 0xFFF6F3EC, LINE_COLOR, 1.5f, null));

    // The usual heights of outlets and switches
    if (options.guides) {
      double [] usual = getUsualHeights(options.unit);
      double lowest = Math.min(wallHeight, wallHeightAtEnd);
      if (usual [1] < lowest) {
        shapes.add(box(0, this.length, usual [0], usual [1], 0x1C4F7CAC, null, 1));
        float middleY = (getY(usual [0]) + getY(usual [1])) / 2;
        shapes.add(shape("label", new float [] {wallRightX + 0.7f * font, middleY - 0.6f * font}, null, GUIDE_COLOR, 1, "outlets"));
        shapes.add(shape("label", new float [] {wallRightX + 0.7f * font, middleY + 0.6f * font}, null, GUIDE_COLOR, 1,
            formatLength(options.unit, usual [0]) + " - " + formatHeight(options.unit, usual [1])));
      }
      if (usual [2] < lowest) {
        shapes.add(shape("dashed", new float [] {wallLeftX, getY(usual [2]), wallRightX, getY(usual [2])}, null, 0xB04F7CAC, 1, null));
        shapes.add(shape("label", new float [] {wallRightX + 0.7f * font, getY(usual [2]) - 0.6f * font}, null, GUIDE_COLOR, 1, "switches"));
        shapes.add(shape("label", new float [] {wallRightX + 0.7f * font, getY(usual [2]) + 0.6f * font}, null, GUIDE_COLOR, 1,
            formatHeight(options.unit, usual [2])));
      }
    }

    // Its studs, as the framing estimate lays them: from the start of the wall, and at the sides of its openings
    HomeQuantities.WallQuantity quantity = new HomeQuantities(this.home).get(this.wall);
    List<HomeQuantities.Opening> openings = new ArrayList<HomeQuantities.Opening>();
    if (quantity != null) {
      for (HomeQuantities.Opening opening : quantity.openings) {
        if (!Double.isNaN(opening.start)) {
          openings.add(opening);
        }
      }
    }
    if (options.studs && options.studSpacing >= 10) {
      // The studs of the layout stored with the wall, or the regular ones: the same members as the plan and the 3D view
      HomeWallStuds.Layout layout = HomeWallStuds.getLayout(this.wall);
      List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, this.wall, options.studSpacing);
      double meanTop = (wallHeight + wallHeightAtEnd) / 2 - 2 * HomeWallStuds.STUD_THICKNESS;
      int count = 0;
      int asBuiltCount = 0;
      for (HomeWallStuds.Member member : members) {
        // As in the plan: the studs as built are solid, the assumed ones outlined
        Integer fill = member.isAsBuilt() ? 0xFFD9B27C : 0x40E3CFAE;
        Integer stroke = member.isAsBuilt() ? 0xFF85562A : 0xC0A47C54;
        HomeWallStuds.Kind kind = member.getKind();
        if (member.isFullStud() || kind == HomeWallStuds.Kind.CRIPPLE) {
          double offset = member.getPosition();
          // Under the top of a wall that slopes
          double studTop = member.getTop() >= meanTop - 0.01
              ? getTopAt(offset) - 2 * HomeWallStuds.STUD_THICKNESS
              : member.getTop();
          if ((member.getEnd() - member.getStart()) / this.scale < 2.5) {
            shapes.add(shape("line", new float [] {getX(offset), getY(member.getBottom()), getX(offset), getY(studTop)},
                null, stroke, (float)Math.max(1, (member.getEnd() - member.getStart()) / this.scale), null));
          } else {
            shapes.add(box(member.getStart(), member.getEnd(), member.getBottom(), studTop, fill, stroke, 1));
          }
          this.items.add(new Item(Item.Kind.STUD, null, member, member.getStart(), member.getEnd(), member.getBottom(), studTop, false));
          if (member.isFullStud()) {
            count++;
            if (member.isAsBuilt()) {
              asBuiltCount++;
            }
          }
        } else if (kind == HomeWallStuds.Kind.TOP_PLATE) {
          double plates = 2 * HomeWallStuds.STUD_THICKNESS;
          shapes.add(shape("polygon", new float [] {getX(member.getStart()), getY(getTopAt(member.getStart()) - plates),
              getX(member.getEnd()), getY(getTopAt(member.getEnd()) - plates), getX(member.getEnd()), getY(getTopAt(member.getEnd())),
              getX(member.getStart()), getY(getTopAt(member.getStart()))}, fill, stroke, 1, null));
        } else if (kind == HomeWallStuds.Kind.HEADER || kind == HomeWallStuds.Kind.SILL || kind == HomeWallStuds.Kind.BLOCKING
                   || kind == HomeWallStuds.Kind.BOTTOM_PLATE) {
          boolean block = kind == HomeWallStuds.Kind.BLOCKING;
          shapes.add(box(member.getStart(), member.getEnd(), member.getBottom(), member.getTop(),
              block ? Integer.valueOf(0xFFC2905A) : fill, block ? Integer.valueOf(0xFF6E4520) : stroke, 1));
          if (block) {
            this.items.add(new Item(Item.Kind.BLOCK, null, member, member.getStart(), member.getEnd(), member.getBottom(),
                member.getTop(), false));
          }
        }
      }
      text.append(" Studs: ").append(count).append(" drawn");
      if (layout != null) {
        text.append(", the layout stored with the wall (").append(asBuiltCount == count ? "as built" : asBuiltCount > 0
            ? asBuiltCount + " as built, drawn solid, the other ones assumed" : "assumed").append(")");
      } else {
        text.append(" every ").append(String.valueOf(Math.round(options.studSpacing * 10) / 10.))
            .append(" cm from the start point of the wall (the ").append(this.left ? "right" : "left").append(" end of the drawing)");
      }
      text.append(", with the ones at the sides of the openings, their headers and their sills");
      if (count > 0 && count <= 40) {
        List<Double> positions = new ArrayList<Double>();
        for (Double position : HomeWallStuds.getStudPositions(members)) {
          positions.add(Double.valueOf(getAbscissa(position.doubleValue())));
        }
        Collections.sort(positions);
        text.append(", at ").append(HomeWallStuds.formatPositions(positions)).append(" cm from the left end");
      }
      text.append(asBuiltCount == count && count > 0 ? "." : ". " + (layout != null ? "The assumed studs are" : "It is")
          + " the layout of the framing estimate, not a survey: check with a stud finder before drilling.");
      String boxes = HomeWallStuds.describeBoxes(this.home, this.wall);
      if (boxes.length() > 0) {
        text.append(boxes.substring(1)).append('.');
      }
    }

    // Doors and windows
    for (HomeQuantities.Opening opening : openings) {
      shapes.add(box(opening.start, opening.end, opening.bottom, opening.top, 0xFFFFFFFF, LINE_COLOR, 1.4f));
      double inset = Math.min(5, Math.min(opening.end - opening.start, opening.top - opening.bottom) * 0.12);
      if (inset / this.scale >= 2) {
        if (opening.bottom > 5) {
          // The glass of a window
          shapes.add(box(opening.start + inset, opening.end - inset, opening.bottom + inset, opening.top - inset,
              0xFFE6F1F8, 0xFF8FA9BD, 1));
        } else {
          // The leaf of a door
          shapes.add(shape("line", new float [] {getX(opening.start + inset), getY(opening.bottom), getX(opening.start + inset),
              getY(opening.top - inset), getX(opening.end - inset), getY(opening.top - inset), getX(opening.end - inset),
              getY(opening.bottom)}, null, 0xFFA8A8A8, 1, null));
        }
      }
      float middleX = (getX(opening.start) + getX(opening.end)) / 2;
      float middleY = (getY(opening.bottom) + getY(opening.top)) / 2;
      String name = opening.piece.getName() != null ? opening.piece.getName() : "";
      float openingWidth = Math.abs(getX(opening.end) - getX(opening.start));
      if (name.length() * 0.56f * font > openingWidth - 4 && name.length() > 3) {
        // What fits in the opening
        int letters = Math.max(0, (int)((openingWidth - 4) / (0.56f * font)) - 1);
        name = letters >= 3 ? name.substring(0, Math.min(name.length(), letters)).trim() + "\u2026" : "";
      }
      if (name.length() > 0) {
        shapes.add(shape("text", new float [] {middleX, options.dimensions ? middleY - 0.65f * font : middleY}, null, 0xFF505050, 1, name));
      }
      if (options.dimensions && openingWidth > 5.5f * font) {
        shapes.add(shape("text", new float [] {middleX, name.length() > 0 ? middleY + 0.65f * font : middleY}, null, 0xFF808080, 1,
            formatLength(options.unit, opening.end - opening.start) + " x " + formatLength(options.unit, opening.top - opening.bottom)));
      }
      this.items.add(new Item(Item.Kind.OPENING, opening.piece, null, opening.start, opening.end, opening.bottom, opening.top, false));
      double from = Math.min(getAbscissa(opening.start), getAbscissa(opening.end));
      text.append(' ').append(HomeItemIds.getId(opening.piece)).append(" \"").append(opening.piece.getName()).append("\" from ")
          .append(format(from)).append(" to ").append(format(from + opening.end - opening.start)).append(" cm, ")
          .append(format(opening.bottom)).append(" to ").append(format(opening.top)).append(" cm high.");
    }

    // The runs in the wall and the ones that cross it
    double dx = (this.wall.getXEnd() - this.wall.getXStart()) / this.length;
    double dy = (this.wall.getYEnd() - this.wall.getYStart()) / this.length;
    double reach = this.wall.getThickness() / 2 + 2;
    int runsInWall = 0;
    int crossings = 0;
    if (options.runs) {
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>(this.home.getFurniture());
      for (HomePieceOfFurniture piece : pieces) {
        Map<?, ?> run = HomeSystems.isRun(piece) ? AssistantDeviceCommands.getRun(piece) : null;
        if (run == null || !(run.get("points") instanceof List)) {
          continue;
        }
        float runElevation = (piece.getLevel() != null ? piece.getLevel().getElevation() : 0) - levelElevation;
        String layer = HomeSystems.getLayer(piece);
        int color = getColor(this.home, piece);
        double [] previous = null;
        int previousIndex = -1;
        Item item = null;
        boolean crosses = false;
        int index = -1;
        // The last point at a side of the wall, out of its middle, and whether the run was in the wall since
        double [] sidePoint = null;
        boolean inWallSinceSide = false;
        List<Item> crossingItems = new ArrayList<Item>();
        List<String> crossingTexts = new ArrayList<String>();
        for (Object value : (List<?>)run.get("points")) {
          index++;
          if (!(value instanceof List) || ((List<?>)value).size() < 3 || !(((List<?>)value).get(0) instanceof Number)
              || !(((List<?>)value).get(1) instanceof Number) || !(((List<?>)value).get(2) instanceof Number)) {
            previous = null;
            sidePoint = null;
            continue;
          }
          double x = ((Number)((List<?>)value).get(0)).doubleValue() - this.wall.getXStart();
          double y = ((Number)((List<?>)value).get(1)).doubleValue() - this.wall.getYStart();
          // {distance along the wall, distance from its axis, height above its floor}
          double [] point = {x * dx + y * dy, -x * dy + y * dx, ((Number)((List<?>)value).get(2)).doubleValue() + runElevation};
          if (previous != null) {
            boolean previousInside = Math.abs(previous [1]) <= reach && previous [0] >= -5 && previous [0] <= this.length + 5;
            boolean inside = Math.abs(point [1]) <= reach && point [0] >= -5 && point [0] <= this.length + 5;
            // The part of a segment in the wall that is between its floor and its top: a cable that goes up
            // from a panel or a switch has no length in the plan, and goes on over the top of the wall
            double [] part = previousInside && inside ? clipToHeights(previous, point, -5, top + 5) : null;
            if (part != null && Math.hypot(part [2] - part [0], part [3] - part [1]) >= MINIMUM_RUN_PART) {
              shapes.add(shape("line", new float [] {getX(part [0]), getY(part [1]), getX(part [2]), getY(part [3])},
                  null, color, 3, null));
              if (item == null) {
                item = new Item(Item.Kind.RUN, piece, null, part [0], part [2], part [1], part [3], false);
              }
              // An end cut at the floor or at the top of the wall isn't a point of the run
              item.segments.add(new double [] {part [0], part [1], part [4] == 0 ? previousIndex : -1,
                  part [2], part [3], part [5] == 0 ? index : -1, previous [0], previous [2], point [0], point [2]});
              inWallSinceSide = true;
            }
          }
          if (Math.abs(point [1]) > CROSSING_SIDE) {
            if (sidePoint != null && previous != null && sidePoint [1] * point [1] < 0 && !inWallSinceSide) {
              // Through the wall: from one of its sides to the other one, without a part along it
              double offset = previous [0];
              double crossHeight = previous [2];
              if (previous [1] * point [1] < 0) {
                double ratio = previous [1] / (previous [1] - point [1]);
                offset = previous [0] + (point [0] - previous [0]) * ratio;
                crossHeight = previous [2] + (point [2] - previous [2]) * ratio;
              }
              if (offset >= 0 && offset <= this.length && crossHeight >= -5 && crossHeight <= top + 5) {
                shapes.add(shape("circle", new float [] {getX(offset), getY(crossHeight), getX(offset) + 5, getY(crossHeight)},
                    0xFFFFFFFF, color, 2.5f, null));
                crossingItems.add(new Item(Item.Kind.CROSSING, piece, null, offset, offset, crossHeight, crossHeight, false));
                crossingTexts.add(" " + HomeItemIds.getId(piece) + " \"" + piece.getName() + "\" goes through the wall at "
                    + format(getAbscissa(offset)) + " cm, " + format(crossHeight) + " cm high (circle).");
              }
            }
            sidePoint = point;
            inWallSinceSide = false;
          }
          previous = point;
          previousIndex = index;
        }
        for (int i = 0; i < crossingItems.size(); i++) {
          // A run in the wall isn't told again where it leaves it, at the same place
          Item crossing = crossingItems.get(i);
          boolean atRun = false;
          if (item != null) {
            for (double [] segment : item.segments) {
              atRun |= java.awt.geom.Line2D.ptSegDist(segment [0], segment [1], segment [3], segment [4],
                  crossing.getOffset(), crossing.getHeight()) < 5;
            }
          }
          if (!atRun) {
            this.items.add(crossing);
            text.append(crossingTexts.get(i));
            crosses = true;
          }
        }
        if (item != null) {
          this.items.add(item);
          runsInWall++;
          text.append(' ').append(HomeItemIds.getId(piece)).append(" \"").append(piece.getName()).append("\" runs in the wall")
              .append(layer != null ? " (" + layer + ")" : "");
          boolean vertical = true;
          for (double [] segment : item.segments) {
            vertical &= Math.abs(segment [3] - segment [0]) < 0.5;
          }
          if (vertical) {
            // Where to keep the drill away from
            double low = Double.MAX_VALUE;
            double high = -Double.MAX_VALUE;
            for (double [] segment : item.segments) {
              low = Math.min(low, Math.min(segment [1], segment [4]));
              high = Math.max(high, Math.max(segment [1], segment [4]));
            }
            text.append(", straight up at ").append(format(getAbscissa(item.segments.get(0) [0]))).append(" cm, from ")
                .append(format(Math.max(0, low))).append(" to ").append(format(Math.min(top, high))).append(" cm high");
          }
          text.append('.');
        }
        if (crosses) {
          crossings++;
        }
      }
    }

    // The devices that stand on the wall
    int devices = 0;
    List<float []> labels = new ArrayList<float []>();
    for (HomePieceOfFurniture device : HomeSystems.getDevices(this.home)) {
      String [] host = getHost(device);
      if (host == null || !host [0].equals(this.wall.getId())) {
        continue;
      }
      boolean sameFace = "left".equals(host [1]) == this.left;
      if (sameFace ? !options.devices : !options.otherSide) {
        continue;
      }
      double offset;
      try {
        offset = Double.parseDouble(host [2]);
      } catch (NumberFormatException ex) {
        continue;
      }
      // At its size, or large enough to be seen
      double halfWidth = Math.max(device.getWidth() / 2, 4 * this.scale);
      double halfHeight = Math.max(device.getHeight() / 2, 4 * this.scale);
      double middle = device.getElevation() + device.getHeight() / 2;
      String typeName = HomeSystems.getTypeName(device);
      String layer = HomeSystems.getLayer(device);
      int color = getColor(layer, false);
      if (sameFace) {
        shapes.add(box(offset - halfWidth, offset + halfWidth, middle - halfHeight, middle + halfHeight, 0xFFFFFFFF, color, 1.6f));
        drawSymbol(typeName, layer, getX(offset), getY(middle), (float)(halfWidth / this.scale), (float)(halfHeight / this.scale),
            color, shapes);
      } else {
        shapes.add(shape("dashed", new float [] {getX(offset - halfWidth), getY(middle - halfHeight), getX(offset + halfWidth),
            getY(middle - halfHeight), getX(offset + halfWidth), getY(middle + halfHeight), getX(offset - halfWidth),
            getY(middle + halfHeight), getX(offset - halfWidth), getY(middle - halfHeight)}, null, color & 0x00FFFFFF | 0xB0000000, 1, null));
      }
      this.items.add(new Item(Item.Kind.DEVICE, device, null, offset - device.getWidth() / 2, offset + device.getWidth() / 2,
          device.getElevation(), device.getElevation() + device.getHeight(), !sameFace));
      String label = HomeSystems.getTypeLabel(typeName)
          + (HomeSystems.getCircuit(device) != null ? " " + HomeSystems.getCircuit(device) : "");
      if (sameFace) {
        // Above the device, or higher if the label of an other device is there
        float labelX = getX(offset);
        float labelY = getY(middle + halfHeight) - 0.85f * font;
        float labelHalfWidth = label.length() * 0.28f * font + 3;
        for (int i = 0; i < 4; i++) {
          boolean free = true;
          for (float [] other : labels) {
            free &= Math.abs(other [1] - labelY) >= 1.15f * font || Math.abs(other [0] - labelX) >= other [2] + labelHalfWidth;
          }
          if (free) {
            break;
          }
          labelY -= 1.2f * font;
        }
        labels.add(new float [] {labelX, labelY, labelHalfWidth});
        if (getY(middle + halfHeight) - labelY > 1.5f * font) {
          shapes.add(shape("line", new float [] {labelX, getY(middle + halfHeight) - 1, labelX, labelY + 0.6f * font}, null,
              color & 0x00FFFFFF | 0x80000000, 1, null));
        }
        shapes.add(shape("text", new float [] {labelX, labelY}, null, color, 1, label));
      }
      text.append(' ').append(HomeItemIds.getId(device)).append(' ').append(label).append(" at ").append(format(getAbscissa(offset)))
          .append(" cm, ").append(format(middle)).append(" cm high").append(sameFace ? "" : " on the other side of the wall (outline)").append('.');
      devices++;
    }
    if (devices == 0) {
      text.append(" No device of the building systems stands on this wall.");
    }
    if (options.runs && runsInWall == 0 && crossings == 0) {
      text.append(" No run is in this wall or goes through it.");
    }

    // The floor, over what goes down to it
    shapes.add(shape("line", new float [] {wallLeftX - 1.2f * font, getY(0), wallRightX + 1.2f * font, getY(0)},
        null, LINE_COLOR, 2.4f, null));
    if (options.dimensions) {
      drawRulers(width, height, font, options.unit, shapes);
    }
    if (options.title) {
      shapes.add(shape("label", new float [] {0.9f * font, 1.1f * font}, null, LINE_COLOR, 1,
          "Wall " + wallId + ", " + (this.left ? "left" : "right") + " side"
              + (this.wall.getLevel() != null ? ", level " + this.wall.getLevel().getName() : "")));
    }
    return text.toString();
  }

  /**
   * Draws in the plate of a device what tells its kind: the slots of an outlet, the lever of a
   * switch, the rays of a light, the holes of pipes, the louvers of a grille.
   * @param x          the middle of the plate
   * @param halfWidth  half its width in pixels
   */
  private static void drawSymbol(String typeName, String layer, float x, float y, float halfWidth, float halfHeight,
                                 int color, List<Object []> shapes) {
    String name = typeName != null ? typeName : "";
    float size = Math.min(halfWidth, halfHeight);
    if (size < 3) {
      return;
    }
    float stroke = size < 6 ? 1 : 1.3f;
    if (name.equals("panel")) {
      // A door with two rows of breakers
      shapes.add(shape("polygon", new float [] {x - halfWidth * 0.7f, y - halfHeight * 0.8f, x + halfWidth * 0.7f, y - halfHeight * 0.8f,
          x + halfWidth * 0.7f, y + halfHeight * 0.8f, x - halfWidth * 0.7f, y + halfHeight * 0.8f}, null, color, 1, null));
      shapes.add(shape("line", new float [] {x, y - halfHeight * 0.8f, x, y + halfHeight * 0.8f}, null, color, 1, null));
      for (int i = -2; i <= 2; i++) {
        shapes.add(shape("line", new float [] {x - halfWidth * 0.7f, y + i * halfHeight * 0.27f, x + halfWidth * 0.7f,
            y + i * halfHeight * 0.27f}, null, color, 1, null));
      }
    } else if (name.contains("switch") || name.equals("doorbell")) {
      // The lever, or the button
      if (name.equals("doorbell")) {
        shapes.add(shape("circle", new float [] {x, y, x + size * 0.4f, y}, color, color, 1, null));
      } else {
        shapes.add(shape("polygon", new float [] {x - halfWidth * 0.3f, y - halfHeight * 0.42f, x + halfWidth * 0.3f, y - halfHeight * 0.42f,
            x + halfWidth * 0.3f, y + halfHeight * 0.42f, x - halfWidth * 0.3f, y + halfHeight * 0.42f}, null, color, stroke, null));
        shapes.add(shape("polygon", new float [] {x - halfWidth * 0.3f, y - halfHeight * 0.42f, x + halfWidth * 0.3f, y - halfHeight * 0.42f,
            x + halfWidth * 0.3f, y, x - halfWidth * 0.3f, y}, color, color, 1, null));
      }
    } else if (name.contains("outlet") || name.equals("data") || name.equals("tv")) {
      if (name.equals("data") || name.equals("tv")) {
        // A jack
        shapes.add(shape("polygon", new float [] {x - size * 0.4f, y - size * 0.35f, x + size * 0.4f, y - size * 0.35f,
            x + size * 0.4f, y + size * 0.35f, x - size * 0.4f, y + size * 0.35f}, name.equals("tv") ? null : Integer.valueOf(color),
            color, stroke, null));
        if (name.equals("tv")) {
          shapes.add(shape("circle", new float [] {x, y, x + size * 0.14f, y}, color, color, 1, null));
        }
      } else {
        // Two slots for each receptacle, one above the other
        boolean two = halfHeight > halfWidth * 1.25f;
        for (int i = two ? -1 : 0; i <= (two ? 1 : 0); i += 2) {
          float centerY = y + i * halfHeight * 0.45f;
          float slot = Math.min(halfHeight * (two ? 0.2f : 0.35f), size * 0.45f);
          shapes.add(shape("line", new float [] {x - halfWidth * 0.3f, centerY - slot, x - halfWidth * 0.3f, centerY + slot},
              null, color, stroke, null));
          shapes.add(shape("line", new float [] {x + halfWidth * 0.3f, centerY - slot, x + halfWidth * 0.3f, centerY + slot},
              null, color, stroke, null));
        }
      }
    } else if (name.contains("light")) {
      shapes.add(shape("circle", new float [] {x, y, x + size * 0.45f, y}, null, color, stroke, null));
      shapes.add(shape("line", new float [] {x - size * 0.32f, y - size * 0.32f, x + size * 0.32f, y + size * 0.32f}, null, color, 1, null));
      shapes.add(shape("line", new float [] {x - size * 0.32f, y + size * 0.32f, x + size * 0.32f, y - size * 0.32f}, null, color, 1, null));
    } else if (name.equals("thermostat")) {
      shapes.add(shape("circle", new float [] {x, y, x + size * 0.5f, y}, null, color, stroke, null));
      shapes.add(shape("line", new float [] {x, y, x + size * 0.3f, y - size * 0.3f}, null, color, stroke, null));
    } else if (layer != null && layer.startsWith("hvac") || name.contains("register") || name.contains("grille")) {
      // Louvers
      for (int i = -1; i <= 1; i++) {
        shapes.add(shape("line", new float [] {x - halfWidth * 0.7f, y + i * halfHeight * 0.45f, x + halfWidth * 0.7f,
            y + i * halfHeight * 0.45f}, null, color, 1, null));
      }
    } else if (name.equals("supply_stub")) {
      // Hot at the left, cold at the right
      shapes.add(shape("circle", new float [] {x - halfWidth * 0.45f, y, x - halfWidth * 0.45f + size * 0.32f, y}, HOT_COLOR, HOT_COLOR, 1, null));
      shapes.add(shape("circle", new float [] {x + halfWidth * 0.45f, y, x + halfWidth * 0.45f + size * 0.32f, y}, PLUMBING_COLOR, PLUMBING_COLOR, 1, null));
    } else if (layer != null && layer.startsWith("plumbing")) {
      // The end of a pipe
      shapes.add(shape("circle", new float [] {x, y, x + size * 0.45f, y}, null, color, stroke, null));
      shapes.add(shape("circle", new float [] {x, y, x + size * 0.15f, y}, color, color, 1, null));
    }
  }

  /**
   * Returns the distance between two labelled marks of a ruler whose labels are at least
   * <code>minimum</code> cm apart, and in <code>parts [0]</code> the count of marks from one to the next.
   */
  private static double getRulerStep(LengthUnit unit, double minimum, int [] parts) {
    double [] steps;
    int [] counts;
    if (unit != null && !unit.isMetric()) {
      // 3 in, 6 in, 1 ft, 2 ft, 4 ft, 8 ft...
      steps = new double [] {7.62, 15.24, 30.48, 60.96, 121.92, 243.84, 487.68, 1219.2};
      counts = new int [] {3, 2, 4, 2, 4, 2, 4, 5};
    } else {
      steps = new double [] {1, 2, 5, 10, 20, 50, 100, 200, 500, 1000};
      counts = new int [] {2, 2, 5, 5, 4, 5, 5, 4, 5, 5};
    }
    for (int i = 0; i < steps.length; i++) {
      if (steps [i] >= minimum || i == steps.length - 1) {
        parts [0] = counts [i];
        return steps [i];
      }
    }
    return steps [steps.length - 1];
  }

  /**
   * Draws a ruler along the floor, from the left end of the drawing, and one at the left for the
   * heights above the floor. They stay in the drawing when the wall is larger than it.
   */
  private void drawRulers(int width, int height, float font, LengthUnit unit, List<Object []> shapes) {
    float wallLeftX = (float)this.originX;
    float wallRightX = (float)(this.originX + this.length / this.scale);
    double leftHeight = this.left ? this.wallHeightAtEnd : this.wallHeight;
    double rightHeight = this.left ? this.wallHeight : this.wallHeightAtEnd;
    int [] parts = {1};

    // Along the floor
    float rulerY = getY(0) + 1.1f * font;
    if (rulerY > height - 3.9f * font) {
      rulerY = height - 3.9f * font;
      shapes.add(shape("polygon", new float [] {0, rulerY - 0.5f * font, width, rulerY - 0.5f * font, width, height, 0, height},
          0xECFFFFFF, null, 1, null));
    }
    float visibleLeft = Math.max(wallLeftX, -2);
    float visibleRight = Math.min(wallRightX, width + 2);
    if (visibleRight > visibleLeft) {
      shapes.add(shape("line", new float [] {visibleLeft, rulerY, visibleRight, rulerY}, null, RULER_COLOR, 1, null));
      boolean imperial = unit != null && !unit.isMetric();
      double step = getRulerStep(unit, (imperial ? 5.2 : 3.6) * font * this.scale, parts);
      double mark = step / parts [0];
      int count = (int)Math.floor(this.length / mark + 1E-6);
      float lastLabelX = Float.NEGATIVE_INFINITY;
      float endX = wallRightX;
      for (int i = 0; i <= count; i++) {
        float x = (float)(this.originX + i * mark / this.scale);
        if (x < -2 || x > width + 2) {
          continue;
        }
        boolean labelled = i % parts [0] == 0;
        shapes.add(shape("line", new float [] {x, rulerY, x, rulerY + (labelled ? 0.65f : 0.35f) * font}, null, RULER_COLOR, 1, null));
        // The label of the end of the wall takes the place of a label too close to it
        if (labelled && endX - x > (imperial ? 4.2f : 3) * font) {
          shapes.add(shape("text", new float [] {x, rulerY + 1.4f * font}, null, RULER_COLOR, 1, formatLength(unit, i * mark)));
          lastLabelX = x;
        }
      }
      if (endX >= -2 && endX <= width + 2 && endX - lastLabelX > 2 * font) {
        shapes.add(shape("line", new float [] {endX, rulerY, endX, rulerY + 0.65f * font}, null, RULER_COLOR, 1, null));
        shapes.add(shape("text", new float [] {endX, rulerY + 1.4f * font}, null, LINE_COLOR, 1, formatLength(unit, this.length)));
      }
      shapes.add(shape("text", new float [] {(Math.max(wallLeftX, 0) + Math.min(wallRightX, width)) / 2, rulerY + 2.8f * font}, null,
          LINE_COLOR, 1, formatLengthWithUnit(unit, this.length)));
    }

    // At the left, the heights
    float rulerX = wallLeftX - 1.1f * font;
    if (rulerX < 4.3f * font) {
      rulerX = 4.3f * font;
      shapes.add(shape("polygon", new float [] {0, 0, rulerX + 0.5f * font, 0, rulerX + 0.5f * font, height, 0, height},
          0xECFFFFFF, null, 1, null));
    }
    float topY = getY(leftHeight);
    float visibleTop = Math.max(topY, -2);
    float visibleBottom = Math.min(getY(0), height + 2);
    if (visibleBottom > visibleTop) {
      shapes.add(shape("line", new float [] {rulerX, visibleTop, rulerX, visibleBottom}, null, RULER_COLOR, 1, null));
      double step = getRulerStep(unit, 1.9 * font * this.scale, parts);
      double mark = step / parts [0];
      int count = (int)Math.floor(leftHeight / mark + 1E-6);
      float lastLabelY = Float.POSITIVE_INFINITY;
      for (int i = 0; i <= count; i++) {
        float y = getY(i * mark);
        if (y < -2 || y > height + 2) {
          continue;
        }
        boolean labelled = i % parts [0] == 0;
        shapes.add(shape("line", new float [] {rulerX - (labelled ? 0.65f : 0.35f) * font, y, rulerX, y}, null, RULER_COLOR, 1, null));
        if (labelled && y - topY > 1.5f * font) {
          shapes.add(shape("rlabel", new float [] {rulerX - 0.9f * font, y}, null, RULER_COLOR, 1, formatLength(unit, i * mark)));
          lastLabelY = y;
        }
      }
      if (topY >= -2 && topY <= height + 2 && lastLabelY - topY > 1.1f * font) {
        shapes.add(shape("line", new float [] {rulerX - 0.65f * font, topY, rulerX, topY}, null, RULER_COLOR, 1, null));
        shapes.add(shape("rlabel", new float [] {rulerX - 0.9f * font, topY}, null, LINE_COLOR, 1, formatLength(unit, leftHeight)));
      }
    }
    if (Math.abs(rightHeight - leftHeight) > 0.5) {
      // The other end of a wall that slopes
      shapes.add(shape("rlabel", new float [] {wallRightX, getY(rightHeight) - 0.9f * font}, null, LINE_COLOR, 1,
          formatLengthWithUnit(unit, rightHeight)));
    }
  }
}

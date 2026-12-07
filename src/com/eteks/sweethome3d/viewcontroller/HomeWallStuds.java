/*
 * HomeWallStuds.java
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Wall;

/**
 * The studs of the walls of a home, as they were built or as they are assumed to be. The layout of a
 * wall is kept as JSON in a property of the wall, so it is saved with the home and ignored by the
 * programs that don't know it. This class is the only place that computes the framing members of a
 * wall - plates, studs, king studs, headers, sills and blocking - for the plan, the 3D view, the
 * elevation of a wall, the snap of devices and the framing estimate.
 * @author Sweet Home 3D contributors
 */
public final class HomeWallStuds {
  /** The property of a wall that keeps the layout of its studs, as JSON. */
  public static final String STUDS_PROPERTY = "wallStuds";
  /** The property of a home set when the plan draws the studs of its walls. */
  public static final String SHOWN_PROPERTY = "wallStudsShown";
  /** The distance between studs when nothing says it: 16 in on center. */
  public static final double DEFAULT_SPACING = 40.64;
  /** The thickness of a stud of 2x4 or 2x6 along its wall: 38 mm. */
  public static final double STUD_THICKNESS = 3.8;
  /** The height drawn for the header over an opening. */
  public static final double HEADER_HEIGHT = 14;
  /** The shortest straight wall that gets framing. */
  public static final double MINIMUM_LENGTH = 10;
  private static final double MINIMUM_HEIGHT = 30;
  /** Two studs closer than this are the same one. */
  private static final double SAME_STUD = 0.5;
  /** A box recessed in a wall wider than this doesn't fit beside a stud as a device box does: it is framed. */
  public static final double FRAMED_BOX_WIDTH = 30.5;
  /** A box and a stud that share more than this along the wall are in the same place. */
  public static final double BOX_OVERLAP = 0.5;
  /** The width of the box of one device behind its plate, and what each more gang adds to it. */
  private static final double DEVICE_BOX_WIDTH = 5.7;
  private static final double GANG_WIDTH = 4.6;

  /**
   * The kinds of framing members of a wall.
   */
  public enum Kind {BOTTOM_PLATE, TOP_PLATE, STUD, END_STUD, KING_STUD, CRIPPLE, HEADER, SILL, BLOCKING}

  /**
   * Where a stud comes from in the layout of its wall.
   */
  public enum Source {REGULAR, EXPLICIT, ADDED, AUTOMATIC}

  /**
   * The layout of the studs of a wall. Its positions are in cm from the end of the wall
   * they are measured from: its start point, or its end point when {@link #isFromEnd()}.
   */
  public static final class Layout {
    private double          spacing = DEFAULT_SPACING;
    private double          offset = STUD_THICKNESS / 2;
    private boolean         fromEnd;
    private String          size = "2x4";
    private List<Double>    studs;
    private List<Double>    added = new ArrayList<Double>();
    private List<Double>    removed = new ArrayList<Double>();
    private List<double []> blocking = new ArrayList<double []>();
    private boolean         asBuilt;
    private String          source;

    public Layout() {
    }

    /**
     * Returns a copy of this layout.
     */
    public Layout copy() {
      Layout layout = new Layout();
      layout.spacing = this.spacing;
      layout.offset = this.offset;
      layout.fromEnd = this.fromEnd;
      layout.size = this.size;
      layout.studs = this.studs != null ? new ArrayList<Double>(this.studs) : null;
      layout.added = new ArrayList<Double>(this.added);
      layout.removed = new ArrayList<Double>(this.removed);
      for (double [] block : this.blocking) {
        layout.blocking.add(block.clone());
      }
      layout.asBuilt = this.asBuilt;
      layout.source = this.source;
      return layout;
    }

    /**
     * Returns the distance between the centers of the regular studs, in cm.
     */
    public double getSpacing() {
      return this.spacing;
    }

    public void setSpacing(double spacing) {
      this.spacing = spacing;
    }

    /**
     * Returns the distance from the end the studs are measured from to the center of the first regular stud.
     */
    public double getOffset() {
      return this.offset;
    }

    public void setOffset(double offset) {
      this.offset = offset;
    }

    /**
     * Returns <code>true</code> if the positions are measured from the end point of the wall.
     */
    public boolean isFromEnd() {
      return this.fromEnd;
    }

    public void setFromEnd(boolean fromEnd) {
      this.fromEnd = fromEnd;
    }

    /**
     * Changes the end of the wall the positions are measured from, in a wall of the given length:
     * the studs given one by one and the blocks stay where they are.
     */
    public void setFromEnd(boolean fromEnd, double length) {
      if (fromEnd != this.fromEnd) {
        this.fromEnd = fromEnd;
        this.studs = mirror(this.studs, length);
        this.added = mirror(this.added, length);
        this.removed = mirror(this.removed, length);
        for (double [] block : this.blocking) {
          block [0] = length - block [0];
          block [1] = length - block [1];
        }
      }
    }

    private static List<Double> mirror(List<Double> positions, double length) {
      if (positions == null) {
        return null;
      }
      List<Double> mirrored = new ArrayList<Double>();
      for (Double position : positions) {
        mirrored.add(Double.valueOf(length - position.doubleValue()));
      }
      return sorted(mirrored);
    }

    /**
     * Returns the size of the lumber: 2x4 or 2x6.
     */
    public String getSize() {
      return this.size;
    }

    public void setSize(String size) {
      this.size = "2x6".equals(size) ? "2x6" : "2x4";
    }

    /**
     * Returns the positions of the studs of a wall measured stud by stud, which replace the
     * regular ones, or <code>null</code> if the studs are the regular ones.
     */
    public List<Double> getStuds() {
      return this.studs;
    }

    public void setStuds(List<Double> studs) {
      this.studs = studs != null ? sorted(studs) : null;
    }

    /**
     * Returns the positions of the studs added to the regular ones.
     */
    public List<Double> getAdded() {
      return this.added;
    }

    public void setAdded(List<Double> added) {
      this.added = added != null ? sorted(added) : new ArrayList<Double>();
    }

    /**
     * Returns the positions of the regular studs that aren't there.
     */
    public List<Double> getRemoved() {
      return this.removed;
    }

    public void setRemoved(List<Double> removed) {
      this.removed = removed != null ? sorted(removed) : new ArrayList<Double>();
    }

    /**
     * Returns the horizontal blocks between studs: each one is {from, to, height of its middle}.
     */
    public List<double []> getBlocking() {
      return this.blocking;
    }

    public void setBlocking(List<double []> blocking) {
      this.blocking = blocking != null ? new ArrayList<double []>(blocking) : new ArrayList<double []>();
    }

    /**
     * Returns <code>true</code> if the regular studs were checked on site, <code>false</code>
     * if they are where the usual rules put them.
     */
    public boolean isAsBuilt() {
      return this.asBuilt;
    }

    public void setAsBuilt(boolean asBuilt) {
      this.asBuilt = asBuilt;
    }

    /**
     * Returns the note that tells where the layout comes from, or <code>null</code>.
     */
    public String getSource() {
      return this.source;
    }

    public void setSource(String source) {
      this.source = source != null && source.trim().length() > 0 ? source.trim() : null;
    }

    /**
     * Returns <code>true</code> if a stud of this layout was measured: the wall is as built,
     * or has studs given one by one.
     */
    public boolean hasMeasuredStuds() {
      return this.asBuilt || this.studs != null || !this.added.isEmpty();
    }

    /**
     * Returns the distance from the start point of a wall of a position of this layout.
     */
    public double toStart(double position, double length) {
      return this.fromEnd ? length - position : position;
    }

    /**
     * Returns the JSON text of this layout.
     */
    public String toJson() {
      Map<String, Object> map = new LinkedHashMap<String, Object>();
      map.put("spacing", Double.valueOf(this.spacing));
      map.put("offset", Double.valueOf(this.offset));
      map.put("from", this.fromEnd ? "end" : "start");
      map.put("size", this.size);
      if (this.studs != null) {
        map.put("studs", this.studs);
      }
      if (!this.added.isEmpty()) {
        map.put("added", this.added);
      }
      if (!this.removed.isEmpty()) {
        map.put("removed", this.removed);
      }
      if (!this.blocking.isEmpty()) {
        List<Object> blocks = new ArrayList<Object>();
        for (double [] block : this.blocking) {
          Map<String, Object> blockMap = new LinkedHashMap<String, Object>();
          blockMap.put("from", Double.valueOf(block [0]));
          blockMap.put("to", Double.valueOf(block [1]));
          blockMap.put("height", Double.valueOf(block [2]));
          blocks.add(blockMap);
        }
        map.put("blocking", blocks);
      }
      map.put("status", this.asBuilt ? "as_built" : "assumed");
      if (this.source != null) {
        map.put("source", this.source);
      }
      return AssistantShapeCommands.toJson(map);
    }

    private static List<Double> sorted(List<Double> values) {
      List<Double> sorted = new ArrayList<Double>();
      for (Double value : values) {
        if (value != null && !value.isNaN() && !value.isInfinite()) {
          sorted.add(Double.valueOf(Math.round(value.doubleValue() * 100) / 100.));
        }
      }
      Collections.sort(sorted);
      return sorted;
    }
  }

  /**
   * A framing member of a wall: a box given along the wall from its start point, and by its heights.
   */
  public static final class Member {
    private final Kind    kind;
    private final double  start;
    private final double  end;
    private final double  bottom;
    private final double  top;
    private final boolean asBuilt;
    private final Source  source;

    Member(Kind kind, double start, double end, double bottom, double top, boolean asBuilt, Source source) {
      this.kind = kind;
      this.start = start;
      this.end = end;
      this.bottom = bottom;
      this.top = top;
      this.asBuilt = asBuilt;
      this.source = source;
    }

    public Kind getKind() {
      return this.kind;
    }

    /**
     * Returns the distance from the start point of the wall where this member starts.
     */
    public double getStart() {
      return this.start;
    }

    public double getEnd() {
      return this.end;
    }

    /**
     * Returns the distance from the start point of the wall of the middle of this member.
     */
    public double getPosition() {
      return (this.start + this.end) / 2;
    }

    /**
     * Returns the height of the bottom of this member above the floor.
     */
    public double getBottom() {
      return this.bottom;
    }

    public double getTop() {
      return this.top;
    }

    /**
     * Returns <code>true</code> if this member was checked on site, <code>false</code> if it's assumed.
     */
    public boolean isAsBuilt() {
      return this.asBuilt;
    }

    /**
     * Returns where this member comes from in the layout of its wall.
     */
    public Source getSource() {
      return this.source;
    }

    /**
     * Returns <code>true</code> if this member is a stud as high as its wall: a stud, an end stud or a king stud.
     */
    public boolean isFullStud() {
      return this.kind == Kind.STUD || this.kind == Kind.END_STUD || this.kind == Kind.KING_STUD;
    }

    /**
     * Returns <code>true</code> if this stud can be moved or removed in the layout of its wall.
     */
    public boolean isEditable() {
      return this.source != Source.AUTOMATIC && (isFullStud() || this.kind == Kind.CRIPPLE);
    }
  }

  /**
   * The framing members of the walls of a home, computed again only for the walls that changed:
   * their points, their size, the layout of their studs or their doors and windows.
   */
  public static final class Cache {
    private final Home               home;
    private final Map<Wall, Entry>   entries = new WeakHashMap<Wall, Entry>();
    private int                      computedCount;

    private static final class Entry {
      private long         signature;
      private String       property;
      private List<Member> members;
      private double       depth;
      private int          version;
    }

    public Cache(Home home) {
      this.home = home;
    }

    /**
     * Checks the walls of the home and computes again the members of the ones that changed.
     * Call it before a drawing reads {@link #getMembers(Wall) the members} of walls.
     */
    public void update() {
      HomeQuantities quantities = new HomeQuantities(this.home);
      for (HomeQuantities.WallQuantity quantity : quantities.getWallQuantities()) {
        Wall wall = quantity.wall;
        String property = wall.getProperty(STUDS_PROPERTY);
        long signature = hash(17, wall.getXStart());
        signature = hash(signature, wall.getYStart());
        signature = hash(signature, wall.getXEnd());
        signature = hash(signature, wall.getYEnd());
        signature = hash(signature, wall.getThickness());
        signature = hash(signature, quantity.height);
        signature = hash(signature, wall.getArcExtent() != null ? wall.getArcExtent().floatValue() : 0);
        if (quantity.length >= MINIMUM_LENGTH) {
          signature = hash(signature, getInset(wall, wall.getWallAtStart(), quantity.length));
          signature = hash(signature, getInset(wall, wall.getWallAtEnd(), quantity.length));
        }
        for (HomeQuantities.Opening opening : quantity.openings) {
          signature = hash(signature, opening.start);
          signature = hash(signature, opening.end);
          signature = hash(signature, opening.bottom);
          signature = hash(signature, opening.top);
        }
        for (HomeQuantities.Opening box : quantity.boxes) {
          if (isFramedBox(box.piece)) {
            signature = hash(signature, box.start);
            signature = hash(signature, box.end);
            signature = hash(signature, box.bottom);
            signature = hash(signature, box.top);
          }
        }
        Entry entry = this.entries.get(wall);
        if (entry == null) {
          entry = new Entry();
          entry.signature = ~signature;
          this.entries.put(wall, entry);
        }
        if (entry.signature != signature || (property == null ? entry.property != null : !property.equals(entry.property))) {
          entry.signature = signature;
          entry.property = property;
          Layout layout = getLayout(wall, DEFAULT_SPACING);
          entry.members = HomeWallStuds.getMembers(wall, layout, quantity);
          entry.depth = HomeWallStuds.getDepth(wall, layout);
          entry.version++;
          this.computedCount++;
        }
      }
    }

    private static long hash(long hash, double value) {
      return hash * 31 + Double.doubleToLongBits(value);
    }

    /**
     * Returns the members of a wall as of the last {@link #update()}, an empty list for a wall without framing.
     */
    public List<Member> getMembers(Wall wall) {
      Entry entry = this.entries.get(wall);
      return entry != null ? entry.members : Collections.<Member>emptyList();
    }

    /**
     * Returns the size across the wall of the studs of a wall, as of the last {@link #update()}.
     */
    public double getDepth(Wall wall) {
      Entry entry = this.entries.get(wall);
      return entry != null ? entry.depth : 0;
    }

    /**
     * Returns a number that changes each time the members of a wall are computed again.
     */
    public int getVersion(Wall wall) {
      Entry entry = this.entries.get(wall);
      return entry != null ? entry.version : 0;
    }

    /**
     * Returns how many times the members of a wall were computed since this cache was created.
     */
    public int getComputedCount() {
      return this.computedCount;
    }
  }

  private HomeWallStuds() {
  }

  // ---- The option of the plan ----

  /**
   * Returns <code>true</code> if the plan of a home draws the studs of its walls.
   */
  public static boolean isShown(Home home) {
    return home.getProperty(SHOWN_PROPERTY) != null;
  }

  // ---- Layout of a wall ----

  /**
   * Returns <code>true</code> if a wall gets framing: a straight wall long and high enough.
   */
  public static boolean isFramed(Home home, Wall wall) {
    return HomeQuantities.isStraight(wall) && wall.getLength() >= MINIMUM_LENGTH
        && HomeQuantities.getHeight(home, wall) >= MINIMUM_HEIGHT;
  }

  /**
   * Returns the layout stored with a wall, or <code>null</code> if it has none.
   */
  public static Layout getLayout(Wall wall) {
    String text = wall.getProperty(STUDS_PROPERTY);
    return text != null ? parse(text) : null;
  }

  /**
   * Returns the layout stored with a wall, or the regular one with the given spacing, assumed.
   */
  public static Layout getLayout(Wall wall, double defaultSpacing) {
    Layout layout = getLayout(wall);
    if (layout == null) {
      layout = new Layout();
      layout.setSpacing(defaultSpacing);
    }
    return layout;
  }

  /**
   * Stores the layout of the studs of a wall, or removes it if <code>layout</code> is <code>null</code>.
   */
  public static void setLayout(Wall wall, Layout layout) {
    wall.setProperty(STUDS_PROPERTY, layout != null ? layout.toJson() : null);
  }

  /**
   * Returns the layout written in a JSON text, or <code>null</code> if it isn't one.
   */
  public static Layout parse(String json) {
    Object parsed;
    try {
      parsed = JSONParser.parse(json);
    } catch (RuntimeException ex) {
      return null;
    }
    if (!(parsed instanceof Map)) {
      return null;
    }
    Map<?, ?> map = (Map<?, ?>)parsed;
    Layout layout = new Layout();
    if (map.get("spacing") instanceof Number && ((Number)map.get("spacing")).doubleValue() >= 5) {
      layout.spacing = ((Number)map.get("spacing")).doubleValue();
    }
    if (map.get("offset") instanceof Number && ((Number)map.get("offset")).doubleValue() >= 0) {
      layout.offset = ((Number)map.get("offset")).doubleValue();
    }
    layout.fromEnd = "end".equals(map.get("from"));
    layout.setSize(String.valueOf(map.get("size")));
    if (map.get("studs") instanceof List) {
      layout.setStuds(numbers((List<?>)map.get("studs")));
    }
    if (map.get("added") instanceof List) {
      layout.setAdded(numbers((List<?>)map.get("added")));
    }
    if (map.get("removed") instanceof List) {
      layout.setRemoved(numbers((List<?>)map.get("removed")));
    }
    if (map.get("blocking") instanceof List) {
      for (Object value : (List<?>)map.get("blocking")) {
        if (value instanceof Map) {
          Map<?, ?> block = (Map<?, ?>)value;
          if (block.get("from") instanceof Number && block.get("to") instanceof Number && block.get("height") instanceof Number) {
            layout.blocking.add(new double [] {((Number)block.get("from")).doubleValue(), ((Number)block.get("to")).doubleValue(),
                                               ((Number)block.get("height")).doubleValue()});
          }
        }
      }
    }
    layout.asBuilt = "as_built".equals(map.get("status"));
    layout.setSource(map.get("source") instanceof String ? (String)map.get("source") : null);
    return layout;
  }

  private static List<Double> numbers(List<?> values) {
    List<Double> numbers = new ArrayList<Double>();
    for (Object value : values) {
      if (value instanceof Number) {
        numbers.add(Double.valueOf(((Number)value).doubleValue()));
      }
    }
    return numbers;
  }

  /**
   * Returns the size across the wall of the studs of a layout: 8.9 cm for 2x4 and 14 cm for 2x6,
   * less in a wall too thin for them.
   */
  public static double getDepth(Wall wall, Layout layout) {
    double lumber = layout != null && "2x6".equals(layout.getSize()) ? 14 : 8.9;
    return Math.max(3, Math.min(lumber, wall.getThickness() - 2.5));
  }

  // ---- Studs of a layout ----

  /**
   * A stud of a layout before the openings of its wall cut it.
   */
  private static final class Place {
    private final double position;
    private final double layoutPosition;
    private final Source source;
    private final boolean asBuilt;

    private Place(double position, double layoutPosition, Source source, boolean asBuilt) {
      this.position = position;
      this.layoutPosition = layoutPosition;
      this.source = source;
      this.asBuilt = asBuilt;
    }
  }

  private static final Comparator<Place> PLACE_ORDER = new Comparator<Place>() {
      public int compare(Place place1, Place place2) {
        return Double.compare(place1.position, place2.position);
      }
    };

  /**
   * Returns the studs of a layout in a wall of the given length, sorted from its start, without its end studs.
   */
  private static List<Place> getPlaces(Layout layout, double length) {
    List<Place> places = new ArrayList<Place>();
    double half = STUD_THICKNESS / 2;
    if (layout.studs != null) {
      for (Double stud : layout.studs) {
        addPlace(places, new Place(clamp(layout.toStart(stud.doubleValue(), length), length), stud.doubleValue(), Source.EXPLICIT, true),
            stud.doubleValue(), length);
      }
    } else {
      double spacing = Math.max(5, layout.spacing);
      for (double position = layout.offset; position <= length - half + 1E-6; position += spacing) {
        boolean removed = false;
        for (Double removedPosition : layout.removed) {
          removed |= Math.abs(removedPosition.doubleValue() - position) <= half + 1E-6;
        }
        if (!removed) {
          addPlace(places, new Place(clamp(layout.toStart(position, length), length), position, Source.REGULAR, layout.asBuilt),
              position, length);
        }
      }
    }
    for (Double stud : layout.added) {
      addPlace(places, new Place(clamp(layout.toStart(stud.doubleValue(), length), length), stud.doubleValue(), Source.ADDED, true),
          stud.doubleValue(), length);
    }
    Collections.sort(places, PLACE_ORDER);
    return places;
  }

  private static double clamp(double position, double length) {
    return Math.max(STUD_THICKNESS / 2, Math.min(length - STUD_THICKNESS / 2, position));
  }

  private static void addPlace(List<Place> places, Place place, double layoutPosition, double length) {
    if (layoutPosition < -SAME_STUD || layoutPosition > length + SAME_STUD) {
      // Out of the wall as it is now
      return;
    }
    for (int i = 0; i < places.size(); i++) {
      if (Math.abs(places.get(i).position - place.position) < SAME_STUD) {
        if (place.asBuilt && !places.get(i).asBuilt) {
          places.set(i, place);
        }
        return;
      }
    }
    places.add(place);
  }

  // ---- Members ----

  /**
   * Returns the framing members of a wall: its plates, its studs, and at each door and window its
   * king studs, its header and its sill. The list is empty for a round wall or a wall too small.
   * @param defaultSpacing the distance between the studs of a wall that has no layout
   */
  public static List<Member> getMembers(Home home, Wall wall, double defaultSpacing) {
    HomeQuantities.WallQuantity quantity = new HomeQuantities(home).get(wall);
    return quantity != null ? getMembers(wall, getLayout(wall, defaultSpacing), quantity) : new ArrayList<Member>();
  }

  /**
   * Returns the framing members a wall would have with a layout, which isn't stored.
   */
  public static List<Member> getMembers(Home home, Wall wall, Layout layout) {
    HomeQuantities.WallQuantity quantity = new HomeQuantities(home).get(wall);
    return quantity != null ? getMembers(wall, layout, quantity) : new ArrayList<Member>();
  }

  /**
   * Returns the {start, end} along a wall, from its start point, of its doors and windows.
   */
  public static List<double []> getOpenings(Home home, Wall wall) {
    List<double []> openings = new ArrayList<double []>();
    HomeQuantities.WallQuantity quantity = new HomeQuantities(home).get(wall);
    if (quantity != null) {
      for (HomeQuantities.Opening opening : quantity.openings) {
        if (!Double.isNaN(opening.start)) {
          openings.add(new double [] {opening.start, opening.end});
        }
      }
    }
    return openings;
  }

  /**
   * Returns the heights above the floor of a member of the framing of a wall, under the top of the wall
   * where it slopes, as the wall of a gable fitted to its roof: {bottom at its start, bottom at its end,
   * top at its start, top at its end}. The members are worked out for the mean height of the wall; its
   * top plate follows the slope, and the studs and the cripples that reach the plate stop under it. A
   * member that the slope leaves no height for has its top at its bottom.
   */
  public static double [] getHeights(Home home, Wall wall, Member member) {
    double bottom = member.getBottom();
    double top = member.getTop();
    double startHeight = wall.getHeight() != null ? wall.getHeight() : home.getWallHeight();
    double endHeight = wall.getHeightAtEnd() != null ? wall.getHeightAtEnd() : startHeight;
    double length = wall.getLength();
    if (Math.abs(endHeight - startHeight) < 0.05 || length < MINIMUM_LENGTH) {
      return new double [] {bottom, bottom, top, top};
    }
    double mean = (startHeight + endHeight) / 2;
    // How much the top of the wall is above its mean height at the two ends of the member
    double startRise = startHeight + (endHeight - startHeight) * Math.max(0, Math.min(1, member.getStart() / length)) - mean;
    double endRise = startHeight + (endHeight - startHeight) * Math.max(0, Math.min(1, member.getEnd() / length)) - mean;
    if (member.getKind() == Kind.TOP_PLATE) {
      return new double [] {bottom + startRise, bottom + endRise, top + startRise, top + endRise};
    } else if (top >= mean - 2 * STUD_THICKNESS - 0.01 && bottom < top) {
      return new double [] {bottom, bottom, Math.max(bottom, top + startRise), Math.max(bottom, top + endRise)};
    }
    return new double [] {bottom, bottom, top, top};
  }

  /**
   * Returns the framing members of a wall with a layout.
   */
  static List<Member> getMembers(Wall wall, Layout layout, HomeQuantities.WallQuantity quantity) {
    List<Member> members = new ArrayList<Member>();
    double length = quantity.length;
    double height = quantity.height;
    if (!HomeQuantities.isStraight(wall) || length < MINIMUM_LENGTH || height < MINIMUM_HEIGHT) {
      return members;
    }
    double thickness = STUD_THICKNESS;
    double half = thickness / 2;
    double studBottom = thickness;
    double studTop = height - 2 * thickness;
    boolean asBuilt = layout.asBuilt;
    // {start, end, bottom, top} of the openings, sorted along the wall
    List<double []> openings = new ArrayList<double []>();
    for (HomeQuantities.Opening opening : quantity.openings) {
      if (!Double.isNaN(opening.start) && opening.end - opening.start > 10) {
        openings.add(new double [] {Math.max(0, opening.start), Math.min(length, opening.end), Math.max(0, opening.bottom),
                                    Math.min(studTop, opening.top)});
      }
    }
    // The boxes recessed in the wall that are wider than what fits beside a stud are framed as small
    // openings, unless a stud that was measured stands behind one: that stud stays, and is told
    List<Place> places = getPlaces(layout, length);
    for (HomeQuantities.Opening box : quantity.boxes) {
      if (!isFramedBox(box.piece) || box.end - box.start < 10) {
        continue;
      }
      double [] framed = {Math.max(0, box.start), Math.min(length, box.end), Math.max(thickness, box.bottom),
                          Math.min(studTop, box.top), 1};
      boolean free = framed [1] - framed [0] >= 10 && framed [3] - framed [2] >= 5 && framed [3] < studTop - 1;
      for (double [] opening : openings) {
        // Not in a door or a window, nor over or under another box: these are framed already
        free &= framed [1] <= opening [0] - thickness || framed [0] >= opening [1] + thickness;
      }
      for (Place place : places) {
        if (place.asBuilt && Math.min(place.position + half, framed [1]) - Math.max(place.position - half, framed [0]) > BOX_OVERLAP) {
          free = false;
        }
      }
      if (free) {
        openings.add(framed);
      }
    }
    Collections.sort(openings, new Comparator<double []>() {
        public int compare(double [] opening1, double [] opening2) {
          return Double.compare(opening1 [0], opening2 [0]);
        }
      });

    // The bottom plate, cut at the doors, and the double top plate
    double plateStart = 0;
    for (double [] opening : openings) {
      if (opening [2] <= thickness && opening.length == 4) {
        if (opening [0] - plateStart > 1) {
          members.add(new Member(Kind.BOTTOM_PLATE, plateStart, opening [0], 0, thickness, asBuilt, Source.AUTOMATIC));
        }
        plateStart = Math.max(plateStart, opening [1]);
      }
    }
    if (length - plateStart > 1) {
      members.add(new Member(Kind.BOTTOM_PLATE, plateStart, length, 0, thickness, asBuilt, Source.AUTOMATIC));
    }
    members.add(new Member(Kind.TOP_PLATE, 0, length, studTop, height, asBuilt, Source.AUTOMATIC));

    // Where the wall meets another one, the stud of its end stands against the face of the other wall
    // unless the corner is its own
    double startInset = getInset(wall, wall.getWallAtStart(), length);
    double endInset = getInset(wall, wall.getWallAtEnd(), length);
    // The king studs at the sides of the openings: a stud of the layout at that place is the king stud
    for (int i = places.size() - 1; i >= 0; i--) {
      Place place = places.get(i);
      if (place.source == Source.REGULAR
          && (startInset > 0 && place.position < startInset + half || endInset > 0 && place.position > length - endInset - half)) {
        // In the thickness of the other wall
        places.remove(i);
      }
    }
    List<double []> kings = new ArrayList<double []>();
    for (double [] opening : openings) {
      for (double side : new double [] {opening [0] - half, opening [1] + half}) {
        if (side > thickness && side < length - thickness) {
          kings.add(new double [] {side});
        }
      }
    }
    boolean [] kingDone = new boolean [kings.size()];
    List<Member> studs = new ArrayList<Member>();
    for (Place place : places) {
      int king = -1;
      for (int i = 0; i < kings.size(); i++) {
        if (!kingDone [i] && Math.abs(kings.get(i) [0] - place.position) <= thickness
            && (king < 0 || Math.abs(kings.get(i) [0] - place.position) < Math.abs(kings.get(king) [0] - place.position))) {
          king = i;
        }
      }
      if (king >= 0 && (place.source != Source.REGULAR || !isInOpening(place.position, openings, 0))) {
        kingDone [king] = true;
        // A measured stud stays where it was measured
        double position = place.source == Source.REGULAR ? kings.get(king) [0] : place.position;
        studs.add(new Member(Kind.KING_STUD, position - half, position + half, studBottom, studTop, place.asBuilt,
            place.source == Source.REGULAR ? Source.AUTOMATIC : place.source));
      } else if (king >= 0) {
        // A regular stud in the opening, beside its king stud: the king stud replaces it
        continue;
      } else {
        addStud(studs, place, studBottom, studTop, openings);
      }
    }
    for (int i = 0; i < kings.size(); i++) {
      if (!kingDone [i]) {
        double position = kings.get(i) [0];
        studs.add(new Member(Kind.KING_STUD, position - half, position + half, studBottom, studTop, asBuilt, Source.AUTOMATIC));
      }
    }
    // A stud at each end of the wall, unless one is already there
    for (double end : new double [] {startInset + half, length - endInset - half}) {
      int same = -1;
      for (int i = 0; i < studs.size(); i++) {
        if (studs.get(i).isFullStud() && Math.abs(studs.get(i).getPosition() - end) < thickness) {
          same = i;
        }
      }
      if (same >= 0) {
        Member stud = studs.get(same);
        if (stud.kind == Kind.STUD && stud.source == Source.REGULAR) {
          // The regular stud that falls on the end of the wall is its end stud
          studs.set(same, new Member(Kind.END_STUD, end - half, end + half, stud.bottom, stud.top, stud.asBuilt, Source.AUTOMATIC));
        } else if (stud.kind == Kind.STUD) {
          // A measured stud stays where it was measured
          studs.set(same, new Member(Kind.END_STUD, stud.start, stud.end, stud.bottom, stud.top, stud.asBuilt, stud.source));
        }
      } else if (!isInOpening(end, openings, half)) {
        studs.add(new Member(Kind.END_STUD, end - half, end + half, studBottom, studTop, asBuilt, Source.AUTOMATIC));
      }
    }
    Collections.sort(studs, new Comparator<Member>() {
        public int compare(Member member1, Member member2) {
          return Double.compare(member1.start, member2.start);
        }
      });
    members.addAll(studs);

    // A header over each opening, and a sill under each window
    for (double [] opening : openings) {
      if (opening [3] < studTop - 1) {
        members.add(new Member(Kind.HEADER, opening [0], opening [1], opening [3],
            opening [3] + Math.min(getHeaderHeight(opening), studTop - opening [3]), asBuilt, Source.AUTOMATIC));
      }
      if (opening [2] > thickness + 5) {
        members.add(new Member(Kind.SILL, opening [0], opening [1], opening [2] - thickness, opening [2], asBuilt, Source.AUTOMATIC));
      }
    }
    // The blocks between studs
    for (double [] block : layout.blocking) {
      double from = Math.max(0, Math.min(length, layout.toStart(block [0], length)));
      double to = Math.max(0, Math.min(length, layout.toStart(block [1], length)));
      double middle = Math.max(studBottom + half, Math.min(studTop - half, block [2]));
      if (Math.abs(to - from) > 1) {
        members.add(new Member(Kind.BLOCKING, Math.min(from, to), Math.max(from, to), middle - half, middle + half, true, Source.ADDED));
      }
    }
    return members;
  }

  /**
   * Returns how far from an end of a wall the stud of that end stands: 0 at a free end and at a corner
   * that is the one of this wall, half the thickness of the other wall where this wall stops against
   * its side or at a corner that is the one of the other wall. Of the two walls of a corner, the one
   * whose id comes first has its stud in the corner.
   */
  static double getInset(Wall wall, Wall other, double length) {
    if (other == null || other == wall || !HomeQuantities.isStraight(other) || other.getLength() < 1) {
      return 0;
    }
    double otherLength = other.getLength();
    double cross = ((wall.getXEnd() - wall.getXStart()) * (other.getYEnd() - other.getYStart())
        - (wall.getYEnd() - wall.getYStart()) * (other.getXEnd() - other.getXStart())) / length / otherLength;
    if (Math.abs(cross) < 0.2) {
      // The other wall goes on in the same direction
      return 0;
    }
    boolean corner = other.getWallAtStart() == wall || other.getWallAtEnd() == wall;
    if (corner && wall.getId().compareTo(other.getId()) < 0) {
      return 0;
    }
    return Math.min(other.getThickness() / 2, length / 4);
  }

  /**
   * Returns how far from the start and from the end of a wall the studs of its ends stand: 0, or half
   * the thickness of the wall it meets there when the corner is the one of the other wall.
   */
  public static double [] getEndInsets(Wall wall) {
    double length = wall.getLength();
    return length < MINIMUM_LENGTH || !HomeQuantities.isStraight(wall) ? new double [] {0, 0}
        : new double [] {getInset(wall, wall.getWallAtStart(), length), getInset(wall, wall.getWallAtEnd(), length)};
  }

  private static boolean isInOpening(double position, List<double []> openings, double margin) {
    for (double [] opening : openings) {
      if (position > opening [0] - margin && position < opening [1] + margin) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the height of the header over an opening: the one of a door or a window, or a flat block over a box.
   */
  private static double getHeaderHeight(double [] opening) {
    return opening.length > 4 ? STUD_THICKNESS : HEADER_HEIGHT;
  }

  // ---- Boxes of devices ----

  /**
   * Returns <code>true</code> if a device that stands on a wall has a box recessed in it too wide to fit
   * beside a stud: an electrical panel, a structured media panel, and any box wider than
   * {@value #FRAMED_BOX_WIDTH} cm, as a manifold or a return grille. Such a box is framed as a small
   * opening: the studs behind it are cut, with a stud at each of its sides, a block over it and one under it.
   * The rough-ins of pipes and the equipment that hangs on the face of a wall aren't boxes.
   */
  public static boolean isFramedBox(HomePieceOfFurniture device) {
    String type = HomeSystems.getTypeName(device);
    return type != null && HomeWallElevation.getHost(device) != null && isFramedBoxType(type, device.getWidth());
  }

  /**
   * Returns <code>true</code> if a device of a type and a width has a box that is framed once it stands on a wall.
   */
  public static boolean isFramedBoxType(String type, double width) {
    if (type == null) {
      return false;
    } else if (type.equals("panel") || type.equals("media_panel")) {
      return true;
    }
    return width > FRAMED_BOX_WIDTH
        && !type.matches("sink|supply_stub|patch_panel|network_switch|router|shower_head|chime|speaker");
  }

  /**
   * Returns the width along its wall of the box of a device: its own width for a box that is framed,
   * the one of a device box with its gangs behind a cover plate, which is wider than it, and 10 cm
   * at most for the other devices.
   */
  public static double getBoxWidth(HomePieceOfFurniture device) {
    if (isFramedBox(device)) {
      return device.getWidth();
    }
    AssistantSymbols.Type type = AssistantDeviceCommands.getType(device);
    if (type != null && AssistantDevices.hasPlate(type)) {
      int gang = 1;
      try {
        gang = device.getProperty(AssistantDeviceCommands.GANG_PROPERTY) != null
            ? Integer.parseInt(device.getProperty(AssistantDeviceCommands.GANG_PROPERTY)) : 1;
      } catch (NumberFormatException ex) {
        // One gang
      }
      return Math.min(device.getWidth(), DEVICE_BOX_WIDTH + GANG_WIDTH * (Math.max(1, gang) - 1));
    }
    return Math.min(device.getWidth(), 10);
  }

  /**
   * A device whose box is where a stud stands.
   */
  public static final class BoxConflict {
    private final HomePieceOfFurniture device;
    private final Member               stud;
    private final double               overlap;
    private final boolean              framedBox;

    private BoxConflict(HomePieceOfFurniture device, Member stud, double overlap, boolean framedBox) {
      this.device = device;
      this.stud = stud;
      this.overlap = overlap;
      this.framedBox = framedBox;
    }

    public HomePieceOfFurniture getDevice() {
      return this.device;
    }

    public Member getStud() {
      return this.stud;
    }

    /**
     * Returns how much of the thickness of the stud the box covers, in cm.
     */
    public double getOverlap() {
      return this.overlap;
    }

    /**
     * Returns <code>true</code> if the box is one that is framed, and that a measured stud keeps from it.
     */
    public boolean isFramedBox() {
      return this.framedBox;
    }

    /**
     * Returns <code>true</code> if the stud was checked on site: the box or the stud isn't where it is told.
     */
    public boolean isCertain() {
      return this.stud.isAsBuilt();
    }

    /**
     * Returns the sentence that tells this conflict, with the id of the device and the place of the stud.
     */
    public String describe() {
      return HomeItemIds.getId(this.device) + " \"" + this.device.getName() + "\" overlaps the "
          + (this.stud.isAsBuilt() ? "as-built " : "assumed ") + "stud at " + format(this.stud.getPosition())
          + " cm by " + format(this.overlap) + " cm"
          + (this.framedBox ? ": a stud that was measured isn't cut for a box, so the box isn't framed there"
              : this.stud.isAsBuilt() ? ": a box is nailed beside a stud, not in it"
              : ": the stud is assumed, so the box or the layout of the studs is off");
    }
  }

  /**
   * Returns the devices of a wall whose box shares more than {@value #BOX_OVERLAP} cm with a stud that
   * isn't cut for it: an ordinary box set on a stud in place of beside it, or a wide box behind which a
   * stud that was measured stands. A box that just touches the stud it is nailed to isn't one of them.
   */
  public static List<BoxConflict> getBoxConflicts(Home home, Wall wall) {
    return getBoxConflicts(home, wall, new HomeQuantities(home).get(wall));
  }

  static List<BoxConflict> getBoxConflicts(Home home, Wall wall, HomeQuantities.WallQuantity quantity) {
    List<BoxConflict> conflicts = new ArrayList<BoxConflict>();
    if (quantity == null || quantity.boxes.isEmpty() || !isFramed(home, wall)) {
      return conflicts;
    }
    List<Member> members = getMembers(wall, getLayout(wall, DEFAULT_SPACING), quantity);
    for (HomeQuantities.Opening box : quantity.boxes) {
      BoxConflict worst = null;
      for (Member member : members) {
        if (!member.isFullStud() && member.getKind() != Kind.CRIPPLE) {
          continue;
        }
        double overlap = Math.min(member.getEnd(), box.end) - Math.max(member.getStart(), box.start);
        if (overlap > BOX_OVERLAP && member.getTop() > box.bottom + 0.5 && member.getBottom() < box.top - 0.5
            && (worst == null || overlap > worst.overlap)) {
          worst = new BoxConflict(box.piece, member, overlap, isFramedBox(box.piece));
        }
      }
      if (worst != null) {
        conflicts.add(worst);
      }
    }
    return conflicts;
  }

  /**
   * Adds a stud, cut in cripples where a door or a window opens.
   */
  private static void addStud(List<Member> members, Place place, double bottom, double top, List<double []> openings) {
    List<double []> spans = new ArrayList<double []>();
    spans.add(new double [] {bottom, top});
    boolean cut = false;
    for (double [] opening : openings) {
      if (place.position > opening [0] - STUD_THICKNESS && place.position < opening [1] + STUD_THICKNESS) {
        if (opening.length > 4 && place.asBuilt) {
          // A stud that was measured beside a box stays whole
          continue;
        }
        List<double []> cutSpans = new ArrayList<double []>();
        for (double [] span : spans) {
          if (opening [2] > span [0] + 1) {
            cutSpans.add(new double [] {span [0], Math.min(span [1], opening [2] - (opening [2] > STUD_THICKNESS + 5 ? STUD_THICKNESS : 0))});
          }
          if (opening [3] + getHeaderHeight(opening) < span [1] - 1) {
            cutSpans.add(new double [] {Math.max(span [0], opening [3] + getHeaderHeight(opening)), span [1]});
          }
        }
        spans = cutSpans;
        cut = true;
      }
    }
    double half = STUD_THICKNESS / 2;
    for (double [] span : spans) {
      if (span [1] - span [0] > 2) {
        members.add(new Member(cut ? Kind.CRIPPLE : Kind.STUD, place.position - half, place.position + half, span [0], span [1],
            place.asBuilt, place.source));
      }
    }
  }

  /**
   * Returns the distances from the start point of their wall of the centers of the studs as high
   * as the wall among <code>members</code>, sorted.
   */
  public static List<Double> getStudPositions(List<Member> members) {
    List<Double> positions = new ArrayList<Double>();
    for (Member member : members) {
      if (member.isFullStud()) {
        positions.add(Double.valueOf(member.getPosition()));
      }
    }
    Collections.sort(positions);
    return positions;
  }

  /**
   * Returns the count of the studs as high as the wall among <code>members</code>.
   */
  public static int getStudCount(List<Member> members) {
    int count = 0;
    for (Member member : members) {
      if (member.isFullStud()) {
        count++;
      }
    }
    return count;
  }

  /**
   * Returns the stud among <code>members</code> the closest to a distance from the start of the wall,
   * or <code>null</code> if none is closer than <code>tolerance</code>.
   */
  public static Member getStudAt(List<Member> members, double position, double tolerance) {
    Member closest = null;
    for (Member member : members) {
      if ((member.isFullStud() || member.getKind() == Kind.CRIPPLE)
          && Math.abs(member.getPosition() - position) <= tolerance
          && (closest == null || Math.abs(member.getPosition() - position) < Math.abs(closest.getPosition() - position))) {
        closest = member;
      }
    }
    return closest;
  }

  // ---- Changes of a layout ----

  /**
   * Returns a copy of <code>layout</code> with one more stud at a distance from the start point of a
   * wall of the given length, or <code>null</code> if a stud is already there.
   */
  public static Layout addStud(Layout layout, double length, double position) {
    position = clamp(position, length);
    for (Place place : getPlaces(layout, length)) {
      if (Math.abs(place.position - position) < SAME_STUD) {
        return null;
      }
    }
    Layout changed = layout.copy();
    double layoutPosition = Math.round(layout.toStart(position, length) * 100) / 100.;
    for (int i = 0; i < changed.removed.size(); i++) {
      if (Math.abs(changed.removed.get(i).doubleValue() - layoutPosition) < SAME_STUD) {
        // The regular stud is there after all
        changed.removed.remove(i);
        return changed;
      }
    }
    List<Double> list = changed.studs != null ? changed.studs : changed.added;
    list.add(Double.valueOf(layoutPosition));
    Collections.sort(list);
    return changed;
  }

  /**
   * Returns a copy of <code>layout</code> without the stud the closest to a distance from the start
   * point of a wall of the given length, or <code>null</code> if no stud of the layout is closer
   * than <code>tolerance</code>. The studs at the ends of a wall and the king studs that the
   * openings bring can't be removed.
   */
  public static Layout removeStud(Layout layout, double length, double position, double tolerance) {
    Place closest = null;
    for (Place place : getPlaces(layout, length)) {
      if (Math.abs(place.position - position) <= tolerance
          && (closest == null || Math.abs(place.position - position) < Math.abs(closest.position - position))) {
        closest = place;
      }
    }
    if (closest == null) {
      return null;
    }
    Layout changed = layout.copy();
    if (closest.source == Source.REGULAR) {
      changed.removed.add(Double.valueOf(Math.round(closest.layoutPosition * 100) / 100.));
      Collections.sort(changed.removed);
    } else {
      List<Double> list = closest.source == Source.EXPLICIT ? changed.studs : changed.added;
      for (int i = 0; i < list.size(); i++) {
        if (Math.abs(list.get(i).doubleValue() - closest.layoutPosition) < 1E-6) {
          list.remove(i);
          break;
        }
      }
    }
    return changed;
  }

  /**
   * Returns the layout of a part of a wall that had <code>layout</code>, so its studs stay where
   * they are once the wall is cut.
   * @param length    the length of the wall before it's cut
   * @param partStart the distance from the start point of the wall where the part starts
   * @param partEnd   the distance from the start point of the wall where the part ends
   */
  public static Layout getPartLayout(Layout layout, double length, double partStart, double partEnd) {
    Layout part = layout.copy();
    double partLength = partEnd - partStart;
    // How far the end the studs are measured from moves
    double shift = layout.fromEnd ? length - partEnd : partStart;
    if (layout.studs != null) {
      part.studs = shift(layout.studs, shift, partLength);
    }
    part.added = shift(layout.added, shift, partLength);
    part.removed = shift(layout.removed, shift, partLength);
    part.blocking = new ArrayList<double []>();
    for (double [] block : layout.blocking) {
      double from = Math.max(0, Math.min(partLength, Math.min(block [0], block [1]) - shift));
      double to = Math.max(0, Math.min(partLength, Math.max(block [0], block [1]) - shift));
      if (to - from > 1) {
        part.blocking.add(new double [] {from, to, block [2]});
      }
    }
    // The regular studs go on at the same places
    double spacing = Math.max(5, layout.spacing);
    double offset = layout.offset - shift;
    if (offset < 0) {
      offset += Math.ceil(-offset / spacing - 1E-9) * spacing;
    }
    part.offset = Math.round(offset * 100) / 100.;
    return part;
  }

  private static List<Double> shift(List<Double> positions, double shift, double partLength) {
    List<Double> shifted = new ArrayList<Double>();
    for (Double position : positions) {
      double value = position.doubleValue() - shift;
      if (value >= -SAME_STUD && value <= partLength + SAME_STUD) {
        shifted.add(Double.valueOf(Math.round(Math.max(0, value) * 100) / 100.));
      }
    }
    return shifted;
  }

  // ---- Words ----

  private static String format(double value) {
    String text = String.format(Locale.US, "%.1f", value);
    text = text.replaceAll("0+$", "").replaceAll("\\.$", "");
    return text.equals("-0") ? "0" : text;
  }

  /**
   * Returns the positions of a list as text, as "1.9, 42.5, 83.2".
   */
  public static String formatPositions(List<Double> positions) {
    StringBuilder text = new StringBuilder();
    for (Double position : positions) {
      text.append(text.length() > 0 ? ", " : "").append(format(position.doubleValue()));
    }
    return text.toString();
  }

  /**
   * Returns a sentence about the studs of a wall: whether they are as built, their layout and their count.
   */
  public static String describe(Home home, Wall wall) {
    if (!isFramed(home, wall)) {
      return "no studs (a round wall or a wall too small isn't framed)";
    }
    Layout layout = getLayout(wall);
    List<Member> members = getMembers(home, wall, DEFAULT_SPACING);
    int count = getStudCount(members);
    String boxes = describeBoxes(home, wall);
    if (layout == null) {
      return "studs assumed, 2x4 every " + format(DEFAULT_SPACING) + " cm, the first one " + format(STUD_THICKNESS / 2)
          + " cm from its start: " + count + (count == 1 ? " stud" : " studs") + " at "
          + formatPositions(getStudPositions(members)) + " cm from its start (nothing is stored: set_wall_studs stores where they are)"
          + boxes;
    }
    StringBuilder text = new StringBuilder("studs ");
    text.append(layout.isAsBuilt() ? "as built" : layout.hasMeasuredStuds() ? "partly measured" : "assumed").append(", ")
        .append(layout.getSize()).append(", ");
    if (layout.getStuds() != null) {
      text.append("measured one by one");
    } else {
      text.append("every ").append(format(layout.getSpacing())).append(" cm, the first one ").append(format(layout.getOffset()))
          .append(" cm");
    }
    text.append(" from its ").append(layout.isFromEnd() ? "end" : "start").append(": ").append(count)
        .append(count == 1 ? " stud" : " studs").append(" at ").append(formatPositions(getStudPositions(members)))
        .append(" cm from its start");
    if (!layout.getBlocking().isEmpty()) {
      text.append(", ").append(layout.getBlocking().size()).append(layout.getBlocking().size() == 1 ? " block" : " blocks");
    }
    if (layout.getSource() != null) {
      text.append(" (").append(layout.getSource()).append(")");
    }
    text.append(boxes);
    return text.toString();
  }

  /**
   * Returns what to tell about the boxes of the devices of a wall: the ones that are framed with the
   * studs at their sides, and the ones that overlap a stud, or an empty text.
   */
  public static String describeBoxes(Home home, Wall wall) {
    HomeQuantities.WallQuantity quantity = new HomeQuantities(home).get(wall);
    if (quantity == null || quantity.boxes.isEmpty() || !isFramed(home, wall)) {
      return "";
    }
    StringBuilder text = new StringBuilder();
    List<BoxConflict> conflicts = getBoxConflicts(home, wall);
    for (HomeQuantities.Opening box : quantity.boxes) {
      boolean conflict = false;
      for (BoxConflict boxConflict : conflicts) {
        conflict |= boxConflict.getDevice() == box.piece;
      }
      if (isFramedBox(box.piece) && !conflict && box.end - box.start >= 10) {
        text.append(". The box of ").append(HomeItemIds.getId(box.piece)).append(" \"").append(box.piece.getName())
            .append("\", from ").append(format(box.start)).append(" to ").append(format(box.end))
            .append(" cm, is framed as an opening: a stud at each of its sides, a block over it and one under it, "
                + "and the studs behind it cut");
      }
    }
    for (BoxConflict conflict : conflicts) {
      text.append(". [device_on_stud] ").append(conflict.describe());
    }
    return text.toString();
  }
}

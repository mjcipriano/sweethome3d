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
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

/**
 * The elevation of one side of a wall, seen square on from the room: its doors and its windows, the
 * devices of the building systems that stand on it at their height, the runs in the wall and the
 * ones that cross it, and its studs. It is the drawing that tells where a wall can be drilled.
 * {@link #draw(int, int, boolean, double, List) draw} lays the wall out in a rectangle of pixels and
 * returns shapes to paint; after it, {@link #getOffsetAt(double) getOffsetAt} and
 * {@link #getHeightAt(double) getHeightAt} give back the place in the wall of a point of the drawing.
 */
public final class HomeWallElevation {
  private static final int ELECTRICAL_COLOR = 0xFFA93226;
  private static final int PLUMBING_COLOR = 0xFF1F618D;
  private static final int HOT_COLOR = 0xFFC0392B;
  private static final int DRAIN_COLOR = 0xFF1E8449;
  private static final int GAS_COLOR = 0xFFB7950B;
  private static final int HVAC_COLOR = 0xFF7D3C98;
  private static final int LINE_COLOR = 0xFF202020;

  private final Home    home;
  private final Wall    wall;
  private final boolean left;
  private final double  length;
  private double        scale;
  private double        originX;
  private double        floorY;

  public HomeWallElevation(Home home, Wall wall, boolean left) {
    this.home = home;
    this.wall = wall;
    this.left = left;
    this.length = wall.getLength();
  }

  /**
   * Lays the wall out in a drawing of the given size, without drawing it.
   */
  public void layout(int width, int height) {
    double top = getTop();
    this.scale = Math.max(this.length * 1.25 / width, top * 1.5 / height);
    this.originX = (width - this.length / this.scale) / 2;
    this.floorY = height / 2. + top / this.scale / 2;
  }

  private double getTop() {
    float wallHeight = this.wall.getHeight() != null ? this.wall.getHeight() : this.home.getWallHeight();
    float wallHeightAtEnd = this.wall.getHeightAtEnd() != null ? this.wall.getHeightAtEnd() : wallHeight;
    return Math.max(wallHeight, wallHeightAtEnd);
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

  private static String [] getHost(HomePieceOfFurniture device) {
    String host = device.getProperty(AssistantDeviceCommands.HOST_PROPERTY);
    String [] values = host != null ? host.split(";") : null;
    return values != null && values.length >= 3 ? values : null;
  }

  /**
   * Returns the distance from the left end of the drawing of a point of the wall.
   * Seen from its left side, the start of a wall is at the right.
   */
  private double getAbscissa(double offset) {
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

  private static String format(double value) {
    return String.valueOf(Math.round(value));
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
   * Adds the shapes of the elevation to <code>shapes</code>, for a picture of the given size, and
   * returns what it shows.
   * @param xray        <code>true</code> to draw the runs in the wall and the devices of its other side
   * @param studSpacing the distance in cm between the studs of a wall that has no stored layout, or 0 to draw no stud
   */
  public String draw(int width, int height, boolean xray, double studSpacing, List<Object []> shapes) {
    float wallHeight = this.wall.getHeight() != null ? this.wall.getHeight() : this.home.getWallHeight();
    float wallHeightAtEnd = this.wall.getHeightAtEnd() != null ? this.wall.getHeightAtEnd() : wallHeight;
    double top = Math.max(wallHeight, wallHeightAtEnd);
    layout(width, height);
    float levelElevation = this.wall.getLevel() != null ? this.wall.getLevel().getElevation() : 0;
    String wallId = HomeItemIds.getId(this.wall);
    StringBuilder text = new StringBuilder("Elevation of the " + (this.left ? "left" : "right") + " side of the wall " + wallId
        + ", seen square on from the room it faces, " + width + " x " + height + " pixels, "
        + String.format(Locale.US, "%.2f", this.scale) + " cm for a pixel. The wall is " + format(this.length) + " cm long and "
        + format(top) + " cm high; the left end of the drawing is its " + (this.left ? "end" : "start") + " point ("
        + format(this.left ? this.wall.getXEnd() : this.wall.getXStart()) + ", "
        + format(this.left ? this.wall.getYEnd() : this.wall.getYStart()) + "). Distances are from that left end, heights above the floor.");

    // The wall and the floor
    shapes.add(shape("polygon", new float [] {getX(0), getY(0), getX(this.length), getY(0),
        getX(this.length), getY(wallHeightAtEnd), getX(0), getY(wallHeight)}, 0xFFF4F1EA, LINE_COLOR, 1.6f, null));
    shapes.add(shape("line", new float [] {(float)(this.originX - 40), getY(0), (float)(this.originX + this.length / this.scale + 40), getY(0)},
        null, LINE_COLOR, 2.4f, null));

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
    if (studSpacing >= 10) {
      // The studs of the layout stored with the wall, or the regular ones: the same members as the plan and the 3D view
      HomeWallStuds.Layout layout = HomeWallStuds.getLayout(this.wall);
      List<HomeWallStuds.Member> members = HomeWallStuds.getMembers(this.home, this.wall, studSpacing);
      double meanTop = (wallHeight + wallHeightAtEnd) / 2 - 2 * HomeWallStuds.STUD_THICKNESS;
      float studWidth = (float)Math.max(1, HomeWallStuds.STUD_THICKNESS / this.scale);
      int count = 0;
      int asBuiltCount = 0;
      for (HomeWallStuds.Member member : members) {
        int color = member.isAsBuilt() ? 0xD08A5A2B : 0x80A67C52;
        HomeWallStuds.Kind kind = member.getKind();
        if (member.isFullStud() || kind == HomeWallStuds.Kind.CRIPPLE) {
          double offset = member.getPosition();
          // Under the top of a wall that slopes
          double studTop = member.getTop() >= meanTop - 0.01
              ? wallHeight + (wallHeightAtEnd - wallHeight) * offset / this.length - 2 * HomeWallStuds.STUD_THICKNESS
              : member.getTop();
          shapes.add(shape("line", new float [] {getX(offset), getY(member.getBottom()), getX(offset), getY(studTop)}, null, color, studWidth, null));
          if (member.isFullStud()) {
            count++;
            if (member.isAsBuilt()) {
              asBuiltCount++;
            }
          }
        } else if (kind == HomeWallStuds.Kind.HEADER || kind == HomeWallStuds.Kind.SILL || kind == HomeWallStuds.Kind.BLOCKING
                   || kind == HomeWallStuds.Kind.BOTTOM_PLATE) {
          double middle = (member.getBottom() + member.getTop()) / 2;
          shapes.add(shape("line", new float [] {getX(member.getStart()), getY(middle), getX(member.getEnd()), getY(middle)},
              null, color, (float)Math.max(kind == HomeWallStuds.Kind.HEADER ? 2 : 1, (member.getTop() - member.getBottom()) / this.scale), null));
        }
      }
      text.append(" Studs: ").append(count).append(" drawn");
      if (layout != null) {
        text.append(", the layout stored with the wall (").append(asBuiltCount == count ? "as built" : asBuiltCount > 0
            ? asBuiltCount + " as built, drawn darker, the other ones assumed" : "assumed").append(")");
      } else {
        text.append(" every ").append(String.valueOf(Math.round(studSpacing * 10) / 10.))
            .append(" cm from the start point of the wall (the ").append(this.left ? "right" : "left").append(" end of the drawing)");
      }
      text.append(", with the ones at the sides of the openings, their headers and their sills");
      if (count > 0 && count <= 40) {
        List<Double> positions = new ArrayList<Double>();
        for (Double position : HomeWallStuds.getStudPositions(members)) {
          positions.add(Double.valueOf(getAbscissa(position.doubleValue())));
        }
        java.util.Collections.sort(positions);
        text.append(", at ").append(HomeWallStuds.formatPositions(positions)).append(" cm from the left end");
      }
      text.append(asBuiltCount == count && count > 0 ? "." : ". " + (layout != null ? "The assumed studs are" : "It is")
          + " the layout of the framing estimate, not a survey: check with a stud finder before drilling.");
    }

    // Doors and windows
    for (HomeQuantities.Opening opening : openings) {
      shapes.add(shape("polygon", new float [] {getX(opening.start), getY(opening.bottom), getX(opening.end), getY(opening.bottom),
          getX(opening.end), getY(opening.top), getX(opening.start), getY(opening.top)}, 0xFFFFFFFF, LINE_COLOR, 1.4f, null));
      shapes.add(shape("text", new float [] {(getX(opening.start) + getX(opening.end)) / 2, (getY(opening.bottom) + getY(opening.top)) / 2},
          null, 0xFF505050, 1, opening.piece.getName()));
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
    if (xray) {
      List<HomePieceOfFurniture> pieces = new ArrayList<HomePieceOfFurniture>(this.home.getFurniture());
      for (HomePieceOfFurniture piece : pieces) {
        Map<?, ?> run = HomeSystems.isRun(piece) ? AssistantDeviceCommands.getRun(piece) : null;
        if (run == null || !(run.get("points") instanceof List)) {
          continue;
        }
        float runElevation = (piece.getLevel() != null ? piece.getLevel().getElevation() : 0) - levelElevation;
        String layer = HomeSystems.getLayer(piece);
        int color = getColor(layer, "hot".equals(run.get("temperature")));
        if (HomeSystems.getLayerColor(this.home, layer) != null && !"hot".equals(run.get("temperature"))) {
          color = 0xFF000000 | HomeSystems.getLayerColor(this.home, layer).intValue();
        }
        double [] previous = null;
        boolean inWall = false;
        boolean crosses = false;
        for (Object value : (List<?>)run.get("points")) {
          if (!(value instanceof List) || ((List<?>)value).size() < 3 || !(((List<?>)value).get(0) instanceof Number)
              || !(((List<?>)value).get(1) instanceof Number) || !(((List<?>)value).get(2) instanceof Number)) {
            previous = null;
            continue;
          }
          double x = ((Number)((List<?>)value).get(0)).doubleValue() - this.wall.getXStart();
          double y = ((Number)((List<?>)value).get(1)).doubleValue() - this.wall.getYStart();
          // {distance along the wall, distance from its axis, height above its floor}
          double [] point = {x * dx + y * dy, -x * dy + y * dx, ((Number)((List<?>)value).get(2)).doubleValue() + runElevation};
          if (previous != null) {
            boolean previousInside = Math.abs(previous [1]) <= reach && previous [0] >= -5 && previous [0] <= this.length + 5;
            boolean inside = Math.abs(point [1]) <= reach && point [0] >= -5 && point [0] <= this.length + 5;
            if (previousInside && inside && point [2] < top + 5 && previous [2] > -5) {
              shapes.add(shape("line", new float [] {getX(previous [0]), getY(previous [2]), getX(point [0]), getY(point [2])},
                  null, color, 3, null));
              inWall = true;
            } else if (previous [1] * point [1] < 0 && !(previousInside && inside)) {
              // Through the wall
              double ratio = previous [1] / (previous [1] - point [1]);
              double offset = previous [0] + (point [0] - previous [0]) * ratio;
              double crossHeight = previous [2] + (point [2] - previous [2]) * ratio;
              if (offset >= 0 && offset <= this.length && crossHeight >= -5 && crossHeight <= top + 5) {
                shapes.add(shape("circle", new float [] {getX(offset), getY(crossHeight), getX(offset) + 5, getY(crossHeight)},
                    0xFFFFFFFF, color, 2.5f, null));
                text.append(' ').append(HomeItemIds.getId(piece)).append(" \"").append(piece.getName()).append("\" goes through the wall at ")
                    .append(format(getAbscissa(offset))).append(" cm, ").append(format(crossHeight)).append(" cm high (circle).");
                crosses = true;
              }
            }
          }
          previous = point;
        }
        if (inWall) {
          runsInWall++;
          text.append(' ').append(HomeItemIds.getId(piece)).append(" \"").append(piece.getName()).append("\" runs in the wall")
              .append(layer != null ? " (" + layer + ")" : "").append('.');
        }
        if (crosses) {
          crossings++;
        }
      }
    }

    // The devices that stand on the wall
    int devices = 0;
    for (HomePieceOfFurniture device : HomeSystems.getDevices(this.home)) {
      String [] host = getHost(device);
      if (host == null || !host [0].equals(this.wall.getId())) {
        continue;
      }
      boolean sameFace = "left".equals(host [1]) == this.left;
      if (!sameFace && !xray) {
        continue;
      }
      double offset;
      try {
        offset = Double.parseDouble(host [2]);
      } catch (NumberFormatException ex) {
        continue;
      }
      double halfWidth = Math.max(device.getWidth() / 2, 3 * this.scale);
      double bottom = device.getElevation();
      double deviceTop = device.getElevation() + Math.max(device.getHeight(), 6 * this.scale);
      String layer = HomeSystems.getLayer(device);
      int color = getColor(layer, false);
      shapes.add(shape("polygon", new float [] {getX(offset - halfWidth), getY(bottom), getX(offset + halfWidth), getY(bottom),
          getX(offset + halfWidth), getY(deviceTop), getX(offset - halfWidth), getY(deviceTop)},
          sameFace ? Integer.valueOf(color & 0x00FFFFFF | 0xB0000000) : null, color, sameFace ? 1.6f : 1, null));
      String label = HomeSystems.getTypeLabel(HomeSystems.getTypeName(device))
          + (HomeSystems.getCircuit(device) != null ? " " + HomeSystems.getCircuit(device) : "");
      if (sameFace) {
        shapes.add(shape("text", new float [] {getX(offset), getY(deviceTop) - 9}, null, color, 1, label));
      }
      double middle = device.getElevation() + device.getHeight() / 2;
      text.append(' ').append(HomeItemIds.getId(device)).append(' ').append(label).append(" at ").append(format(getAbscissa(offset)))
          .append(" cm, ").append(format(middle)).append(" cm high").append(sameFace ? "" : " on the other side of the wall (outline)").append('.');
      devices++;
    }
    if (devices == 0) {
      text.append(" No device of the building systems stands on this wall.");
    }
    if (xray && runsInWall == 0 && crossings == 0) {
      text.append(" No run is in this wall or goes through it.");
    }

    // The length under the floor, and the height at the left
    float lengthY = Math.min(height - 16, getY(0) + 30);
    shapes.add(shape("line", new float [] {getX(this.left ? this.length : 0), lengthY, getX(this.left ? 0 : this.length), lengthY}, null, LINE_COLOR, 1, null));
    shapes.add(shape("line", new float [] {(float)this.originX, lengthY - 6, (float)this.originX, lengthY + 6}, null, LINE_COLOR, 1, null));
    shapes.add(shape("line", new float [] {(float)(this.originX + this.length / this.scale), lengthY - 6,
        (float)(this.originX + this.length / this.scale), lengthY + 6}, null, LINE_COLOR, 1, null));
    shapes.add(shape("text", new float [] {(float)(this.originX + this.length / this.scale / 2), lengthY + 12}, null, LINE_COLOR, 1,
        String.format(Locale.US, "%.2f m", this.length / 100)));
    float heightX = (float)Math.max(40, this.originX - 26);
    double leftHeight = this.left ? wallHeightAtEnd : wallHeight;
    shapes.add(shape("line", new float [] {heightX, getY(0), heightX, getY(leftHeight)}, null, LINE_COLOR, 1, null));
    shapes.add(shape("line", new float [] {heightX - 6, getY(leftHeight), heightX + 6, getY(leftHeight)}, null, LINE_COLOR, 1, null));
    shapes.add(shape("text", new float [] {heightX, getY(leftHeight) - 12}, null, LINE_COLOR, 1,
        String.format(Locale.US, "%.2f m", leftHeight / 100)));
    shapes.add(shape("label", new float [] {12, 14}, null, LINE_COLOR, 1,
        "Wall " + wallId + ", " + (this.left ? "left" : "right") + " side"
            + (this.wall.getLevel() != null ? ", level " + this.wall.getLevel().getName() : "")));
    return text.toString();
  }
}

/*
 * AssistantDeviceMount.java 8 dec. 2026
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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import com.eteks.sweethome3d.model.Content;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;

/**
 * The geometry of a device of a ceiling that lies on a ceiling that slopes: the pitch and the roll
 * that turn its top to the slope, and the elevation that puts its top on the ceiling. The 3D view turns
 * the model of a piece around its width then around its depth, centers the box of the turned model on
 * the place of the piece and stands it on its elevation: the same is worked out here from the points
 * of the model, so that the top of the device ends in the plane of the ceiling.
 * @author Sweet Home 3D
 */
public final class AssistantDeviceMount {
  /** The angle in degrees a device of a ceiling is tilted by to lie on its slope. */
  public static final String TILT_PROPERTY = "deviceTilt";
  /** The length in cm of the rod a fan hangs from under a ceiling that slopes. */
  public static final String ROD_PROPERTY = "deviceRod";

  private AssistantDeviceMount() {
  }

  /**
   * Returns the points of a model written as lines of vertices, or an empty list if it can't be read.
   */
  static List<float []> getVertices(Content model) {
    List<float []> vertices = new ArrayList<float []>();
    if (model == null) {
      return vertices;
    }
    try {
      BufferedReader reader = new BufferedReader(new InputStreamReader(model.openStream(), "ISO-8859-1"));
      try {
        for (String line = reader.readLine(); line != null && vertices.size() < 200000; line = reader.readLine()) {
          if (line.startsWith("v ")) {
            String [] values = line.trim().split("\\s+");
            vertices.add(new float [] {Float.parseFloat(values [1]), Float.parseFloat(values [2]), Float.parseFloat(values [3])});
          }
        }
      } finally {
        reader.close();
      }
    } catch (IOException ex) {
      vertices.clear();
    } catch (RuntimeException ex) {
      vertices.clear();
    }
    return vertices;
  }

  /**
   * Returns {pitch, roll} in radians that turn the top of a piece at an angle to a plane that rises by
   * <code>slopeX</code> per cm along x and by <code>slopeY</code> per cm along y of the plan.
   */
  public static double [] getTilt(double angle, double slopeX, double slopeY) {
    // The normal of the plane in the frame of the 3D view: x, up, y of the plan
    double length = Math.sqrt(slopeX * slopeX + 1 + slopeY * slopeY);
    double nx = -slopeX / length;
    double ny = 1 / length;
    double nz = -slopeY / length;
    // In the frame of the piece
    double mx = Math.cos(angle) * nx + Math.sin(angle) * nz;
    double mz = -Math.sin(angle) * nx + Math.cos(angle) * nz;
    double pitch = Math.asin(Math.max(-1, Math.min(1, -mz)));
    double roll = Math.atan2(mx, ny);
    // One angle where the slope follows an axis of the piece
    return new double [] {Math.abs(pitch) < 1E-4 ? 0 : pitch, Math.abs(roll) < 1E-4 ? 0 : roll};
  }

  /**
   * Returns a point of the model of a piece, given in the frame of its box before it is tilted (x to its
   * right, y up, z to its front, from the middle of the box), after its pitch and its roll.
   */
  private static double [] tilt(double x, double y, double z, double pitch, double roll) {
    // Around its width by -pitch
    double cosPitch = Math.cos(-pitch);
    double sinPitch = Math.sin(-pitch);
    double y1 = y * cosPitch - z * sinPitch;
    double z1 = y * sinPitch + z * cosPitch;
    // Around its depth by -roll
    double cosRoll = Math.cos(-roll);
    double sinRoll = Math.sin(-roll);
    return new double [] {x * cosRoll - y1 * sinRoll, x * sinRoll + y1 * cosRoll, z1};
  }

  /**
   * Returns the box of the model of a piece once tilted: {min x, min y, min z, max x, max y, max z}
   * around the middle of its box before it is tilted.
   * @param vertices the points of its model, or an empty list for a model that fills its box
   */
  private static double [] getTiltedBounds(List<float []> vertices, double width, double height, double depth, double pitch, double roll) {
    double [] bounds = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
    float [] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
    float [] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
    for (float [] vertex : vertices) {
      for (int i = 0; i < 3; i++) {
        min [i] = Math.min(min [i], vertex [i]);
        max [i] = Math.max(max [i], vertex [i]);
      }
    }
    List<double []> points = new ArrayList<double []>();
    if (!vertices.isEmpty() && max [0] > min [0] && max [1] > min [1] && max [2] > min [2]) {
      for (float [] vertex : vertices) {
        points.add(new double [] {((vertex [0] - min [0]) / (max [0] - min [0]) - 0.5) * width,
            ((vertex [1] - min [1]) / (max [1] - min [1]) - 0.5) * height, ((vertex [2] - min [2]) / (max [2] - min [2]) - 0.5) * depth});
      }
    } else {
      for (int i = 0; i < 8; i++) {
        points.add(new double [] {((i & 1) - 0.5) * width, (((i >> 1) & 1) - 0.5) * height, (((i >> 2) & 1) - 0.5) * depth});
      }
    }
    for (double [] point : points) {
      double [] tilted = tilt(point [0], point [1], point [2], pitch, roll);
      for (int i = 0; i < 3; i++) {
        bounds [i] = Math.min(bounds [i], tilted [i]);
        bounds [3 + i] = Math.max(bounds [3 + i], tilted [i]);
      }
    }
    return bounds;
  }

  /**
   * Returns {x, y, height above the floor} in the plan of a point of a piece given in the frame of its
   * box before it is tilted, from the middle of the box.
   * @param bounds the box of its tilted model
   */
  private static double [] getPoint(double [] point, double pitch, double roll, double angle, double [] bounds,
                                    double pieceX, double pieceY, double elevation) {
    double [] tilted = tilt(point [0], point [1], point [2], pitch, roll);
    double x = tilted [0] - (bounds [0] + bounds [3]) / 2;
    double y = tilted [1] - (bounds [1] + bounds [4]) / 2;
    double z = tilted [2] - (bounds [2] + bounds [5]) / 2;
    // Around the vertical by the angle of the piece
    return new double [] {pieceX + x * Math.cos(angle) - z * Math.sin(angle), pieceY + x * Math.sin(angle) + z * Math.cos(angle),
                          elevation + (bounds [4] - bounds [1]) / 2 + y};
  }

  /**
   * Returns {elevation, height once tilted} that put the top of a tilted piece in the plane of a ceiling.
   * @param vertices the points of its model
   * @param ceiling  the height of the ceiling above the floor over the place (x, y) of the piece
   */
  static double [] getPlace(List<float []> vertices, double width, double height, double depth, double pitch, double roll,
                            double angle, double ceiling, double slopeX, double slopeY) {
    double [] bounds = getTiltedBounds(vertices, width, height, depth, pitch, roll);
    // The middle of its top, for an elevation of 0 at the place (0, 0)
    double [] top = getPoint(new double [] {0, height / 2, 0}, pitch, roll, angle, bounds, 0, 0, 0);
    return new double [] {ceiling + slopeX * top [0] + slopeY * top [1] - top [2], bounds [4] - bounds [1]};
  }

  /**
   * Returns the corners and the middle of the top of a device of a ceiling, the face it is mounted by:
   * five points {x, y, height above the floor of its level}, as the 3D view draws it, tilted or not.
   */
  public static double [][] getMountFace(HomePieceOfFurniture piece) {
    double width = piece.getWidth();
    double height = piece.getHeight();
    double depth = piece.getDepth();
    double pitch = piece.getPitch();
    double roll = piece.getRoll();
    double [] bounds = pitch == 0 && roll == 0
        ? new double [] {-width / 2, -height / 2, -depth / 2, width / 2, height / 2, depth / 2}
        : getTiltedBounds(getVertices(piece.getModel()), width, height, depth, pitch, roll);
    double [][] face = new double [5][];
    for (int i = 0; i < 4; i++) {
      face [i] = getPoint(new double [] {((i & 1) - 0.5) * width, height / 2, (((i >> 1) & 1) - 0.5) * depth}, pitch, roll,
          piece.getAngle(), bounds, piece.getX(), piece.getY(), piece.getElevation());
    }
    face [4] = getPoint(new double [] {0, height / 2, 0}, pitch, roll, piece.getAngle(), bounds, piece.getX(), piece.getY(),
        piece.getElevation());
    return face;
  }

  /**
   * Returns the angle in degrees between the top of a piece and the horizontal.
   */
  public static double getTiltAngle(HomePieceOfFurniture piece) {
    return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, Math.cos(piece.getPitch()) * Math.cos(piece.getRoll())))));
  }
}

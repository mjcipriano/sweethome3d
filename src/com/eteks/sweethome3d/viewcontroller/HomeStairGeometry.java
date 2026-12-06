/*
 * HomeStairGeometry.java 6 dec. 2026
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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The steps of a staircase: the top of each tread and of each landing, in the frame of the piece
 * (x across, the height above its bottom, z toward its front, in centimeters from its center).
 * They are read from the flights that <code>add_stairs</code> keeps, or found in the shapes of a
 * model: the ones named after treads, or failing that its flat faces grouped by height.
 * @author Sweet Home 3D contributors
 */
final class HomeStairGeometry {
  /**
   * The top of a tread or of a landing.
   */
  static final class Tread {
    float   x1;
    float   z1;
    float   x2;
    float   z2;
    /** The height of its top above the bottom of the piece. */
    float   top;
    /** The direction in which the steps climb there, along x or z, or (0, 0) if it isn't known. */
    int     ux;
    int     uz;
    boolean landing;

    Tread(float x1, float z1, float x2, float z2, float top) {
      this.x1 = Math.min(x1, x2);
      this.z1 = Math.min(z1, z2);
      this.x2 = Math.max(x1, x2);
      this.z2 = Math.max(z1, z2);
      this.top = top;
    }

    /** Returns the place of its edge which is met first along (ux, uz). */
    float getFront(int ux, int uz) {
      return ux > 0 ? this.x1 : ux < 0 ? -this.x2 : uz > 0 ? this.z1 : -this.z2;
    }

    /** Returns the place of its edge which is met last along (ux, uz). */
    float getBack(int ux, int uz) {
      return ux > 0 ? this.x2 : ux < 0 ? -this.x1 : uz > 0 ? this.z2 : -this.z1;
    }

    /** Returns the place of its left and right edges across (ux, uz), the right of who climbs being positive. */
    float [] getSides(int ux, int uz) {
      // The right of who climbs is (-uz, ux)
      return uz != 0
          ? (uz < 0 ? new float [] {this.x1, this.x2} : new float [] {-this.x2, -this.x1})
          : (ux > 0 ? new float [] {this.z1, this.z2} : new float [] {-this.z2, -this.z1});
    }
  }

  private static final Pattern TREAD_NAMES = Pattern.compile("tread|step|marche|stufe|pelda", Pattern.CASE_INSENSITIVE);
  private static final Pattern RISER_NAMES = Pattern.compile("riser|contremarche", Pattern.CASE_INSENSITIVE);
  private static final Pattern RAILING_NAMES = Pattern.compile(
      "rail|baluster|balustr|banister|bannister|spindle|newel|rod|support|post|rampe|garde", Pattern.CASE_INSENSITIVE);

  private final List<Tread> treads = new ArrayList<Tread>();
  private float   riser;
  private boolean named;
  private boolean topRiser;
  private boolean irregular;
  private boolean topUncertain;
  private final List<String> stepMaterials = new ArrayList<String>();
  private final List<String> railingMaterials = new ArrayList<String>();
  private final List<String> sharedRailingMaterials = new ArrayList<String>();
  private int     railingSide;
  private boolean ownRailing;

  private HomeStairGeometry() {
  }

  /**
   * Returns the treads and the landings from the lowest one.
   */
  List<Tread> getTreads() {
    return this.treads;
  }

  /**
   * Returns the height of a riser.
   */
  float getRiser() {
    return this.riser;
  }

  /**
   * Returns the height of the top tread.
   */
  float getTop() {
    return this.treads.get(this.treads.size() - 1).top;
  }

  /**
   * Returns <code>true</code> if the treads were found by the name of their shapes or of their material.
   */
  boolean isNamed() {
    return this.named;
  }

  /**
   * Returns <code>true</code> if the staircase ends with a riser above its top tread: the floor it
   * reaches is then its last step.
   */
  boolean isTopRiser() {
    return this.topRiser;
  }

  /**
   * Returns <code>true</code> if the model has faces named after treads above the top tread found,
   * as the steps of spiral stairs which aren't all recognized: the height it climbs isn't known.
   */
  boolean isTopUncertain() {
    return this.topUncertain;
  }

  /**
   * Returns <code>true</code> if some steps turn or climb in a direction which isn't the one of the sides of the piece.
   */
  boolean isIrregular() {
    return this.irregular;
  }

  /** Returns the materials of the treads and of the risers that no other part uses. */
  List<String> getStepMaterials() {
    return this.stepMaterials;
  }

  /** Returns the materials of the handrail, of its balusters and of its posts that no other part uses. */
  List<String> getRailingMaterials() {
    return this.railingMaterials;
  }

  /** Returns the materials that the handrail shares with the steps. */
  List<String> getSharedRailingMaterials() {
    return this.sharedRailingMaterials;
  }

  /** Returns <code>true</code> if the model has shapes named after a handrail. */
  boolean hasOwnRailing() {
    return this.ownRailing;
  }

  /**
   * Returns the side of who climbs where the handrail of the model stands: -1 at the left, 1 at the right,
   * 0 on both sides or if it has none.
   */
  int getRailingSide() {
    return this.railingSide;
  }

  /**
   * Returns the flights and the landings as <code>add_stairs</code> describes them:
   * <code>{x1, z1, x2, z2, ux, uz, h0, h1}</code>.
   */
  List<float []> getFlights() {
    List<float []> flights = new ArrayList<float []>();
    float [] flight = null;
    for (Tread tread : this.treads) {
      if (tread.landing || tread.ux == 0 && tread.uz == 0) {
        flights.add(new float [] {tread.x1, tread.z1, tread.x2, tread.z2, 0, 0, tread.top, tread.top});
        flight = null;
      } else if (flight != null && flight [4] == tread.ux && flight [5] == tread.uz) {
        flight [0] = Math.min(flight [0], tread.x1);
        flight [1] = Math.min(flight [1], tread.z1);
        flight [2] = Math.max(flight [2], tread.x2);
        flight [3] = Math.max(flight [3], tread.z2);
        flight [7] = tread.top;
      } else {
        flight = new float [] {tread.x1, tread.z1, tread.x2, tread.z2, tread.ux, tread.uz, tread.top - this.riser, tread.top};
        flights.add(flight);
      }
    }
    return flights;
  }

  /**
   * Returns the distance between the front edges of a tread and of the next one of its flight.
   */
  float getGoing(int index) {
    Tread tread = this.treads.get(index);
    if (index + 1 < this.treads.size() && (tread.ux != 0 || tread.uz != 0)) {
      Tread next = this.treads.get(index + 1);
      float going = next.getFront(tread.ux, tread.uz) - tread.getFront(tread.ux, tread.uz);
      if (going > 3) {
        return going;
      }
    }
    if (index > 0 && !tread.landing) {
      Tread previous = this.treads.get(index - 1);
      if (!previous.landing && previous.ux == tread.ux && previous.uz == tread.uz) {
        return getGoing(index - 1);
      }
    }
    return tread.getBack(tread.ux, tread.uz) - tread.getFront(tread.ux, tread.uz);
  }

  /**
   * Returns a copy of this geometry seen in a mirror across x.
   */
  HomeStairGeometry getMirrored() {
    HomeStairGeometry mirrored = new HomeStairGeometry();
    for (Tread tread : this.treads) {
      Tread copy = new Tread(-tread.x2, tread.z1, -tread.x1, tread.z2, tread.top);
      copy.ux = -tread.ux;
      copy.uz = tread.uz;
      copy.landing = tread.landing;
      mirrored.treads.add(copy);
    }
    mirrored.riser = this.riser;
    mirrored.named = this.named;
    mirrored.topRiser = this.topRiser;
    mirrored.irregular = this.irregular;
    mirrored.topUncertain = this.topUncertain;
    mirrored.stepMaterials.addAll(this.stepMaterials);
    mirrored.railingMaterials.addAll(this.railingMaterials);
    mirrored.sharedRailingMaterials.addAll(this.sharedRailingMaterials);
    mirrored.ownRailing = this.ownRailing;
    mirrored.railingSide = -this.railingSide;
    return mirrored;
  }

  /**
   * Returns the numbers that describe the treads in the box of the piece, to keep them with what is built on them:
   * for each one <code>{x1, z1, x2, z2, top, ux, uz, landing}</code>, x and z from -0.5 to 0.5 and the top from 0 to 1.
   */
  List<Object> toUnitBox(float width, float depth, float height) {
    List<Object> list = new ArrayList<Object>();
    for (Tread tread : this.treads) {
      List<Object> values = new ArrayList<Object>();
      values.add(round(tread.x1 / width));
      values.add(round(tread.z1 / depth));
      values.add(round(tread.x2 / width));
      values.add(round(tread.z2 / depth));
      values.add(round(tread.top / height));
      values.add(Double.valueOf(tread.ux));
      values.add(Double.valueOf(tread.uz));
      values.add(Double.valueOf(tread.landing ? 1 : 0));
      list.add(values);
    }
    return list;
  }

  private static Double round(double value) {
    return Double.valueOf(Math.round(value * 100000) / 100000.);
  }

  /**
   * Returns the treads kept by {@link #toUnitBox}, at the size of a piece.
   */
  static HomeStairGeometry fromUnitBox(Object list, float width, float depth, float height) throws IOException {
    HomeStairGeometry geometry = new HomeStairGeometry();
    if (list instanceof List) {
      for (Object item : (List<?>)list) {
        if (item instanceof List && ((List<?>)item).size() >= 8) {
          List<?> values = (List<?>)item;
          float [] numbers = new float [8];
          for (int i = 0; i < 8; i++) {
            if (!(values.get(i) instanceof Number)) {
              throw new IOException("its steps can't be read");
            }
            numbers [i] = ((Number)values.get(i)).floatValue();
          }
          Tread tread = new Tread(numbers [0] * width, numbers [1] * depth, numbers [2] * width, numbers [3] * depth,
              numbers [4] * height);
          tread.ux = (int)numbers [5];
          tread.uz = (int)numbers [6];
          tread.landing = numbers [7] != 0;
          geometry.treads.add(tread);
        }
      }
    }
    if (geometry.treads.size() < 2) {
      throw new IOException("its steps can't be read");
    }
    geometry.riser = getMedianRiser(geometry.treads);
    return geometry;
  }

  /**
   * Returns the steps of stairs made by <code>add_stairs</code>, from the flights they keep, at the size of the piece.
   */
  static HomeStairGeometry fromFlights(String description, float width, float depth, float height) throws IOException {
    if (description == null || description.indexOf('|') < 0) {
      throw new IOException("its flights are unknown");
    }
    float scaleX = 1;
    float scaleZ = 1;
    float scaleY = 1;
    try {
      String [] size = description.substring(0, description.indexOf('|')).split(",");
      if (size.length >= 3) {
        scaleX = width / Float.parseFloat(size [0].trim());
        scaleZ = depth / Float.parseFloat(size [1].trim());
        scaleY = height / Float.parseFloat(size [2].trim());
      }
    } catch (NumberFormatException ex) {
      // At the size they were built
    }
    List<float []> flights = new ArrayList<float []>();
    float rise = 0;
    for (String text : description.substring(description.indexOf('|') + 1).split(";")) {
      String [] values = text.split(",");
      if (values.length >= 8) {
        float [] flight = new float [8];
        try {
          for (int i = 0; i < 8; i++) {
            flight [i] = Float.parseFloat(values [i].trim());
          }
        } catch (NumberFormatException ex) {
          continue;
        }
        flights.add(flight);
        rise = Math.max(rise, flight [7]);
      }
    }
    if (flights.isEmpty() || rise <= 0) {
      throw new IOException("its flights are unknown");
    }
    HomeStairGeometry geometry = new HomeStairGeometry();
    float stepHeight = rise / AssistantGeneratedModel.getStepCount(rise);
    int landings = 0;
    for (float [] flight : flights) {
      int ux = (int)flight [4];
      int uz = (int)flight [5];
      if (ux == 0 && uz == 0) {
        Tread tread = new Tread(flight [0] * scaleX, flight [1] * scaleZ, flight [2] * scaleX, flight [3] * scaleZ, flight [7] * scaleY);
        tread.landing = true;
        geometry.treads.add(tread);
        landings++;
      } else {
        int steps = Math.max(1, Math.round((flight [7] - flight [6]) / stepHeight));
        for (int i = 0; i < steps; i++) {
          float start = (float)i / steps;
          float end = (float)(i + 1) / steps;
          float x1 = flight [0];
          float z1 = flight [1];
          float x2 = flight [2];
          float z2 = flight [3];
          if (ux > 0) {
            x1 = flight [0] + (flight [2] - flight [0]) * start;
            x2 = flight [0] + (flight [2] - flight [0]) * end;
          } else if (ux < 0) {
            x1 = flight [2] - (flight [2] - flight [0]) * end;
            x2 = flight [2] - (flight [2] - flight [0]) * start;
          } else if (uz > 0) {
            z1 = flight [1] + (flight [3] - flight [1]) * start;
            z2 = flight [1] + (flight [3] - flight [1]) * end;
          } else {
            z1 = flight [3] - (flight [3] - flight [1]) * end;
            z2 = flight [3] - (flight [3] - flight [1]) * start;
          }
          Tread tread = new Tread(x1 * scaleX, z1 * scaleZ, x2 * scaleX, z2 * scaleZ,
              (flight [6] + (flight [7] - flight [6]) * end) * scaleY);
          tread.ux = ux;
          tread.uz = uz;
          geometry.treads.add(tread);
        }
      }
    }
    // The steps of spiral stairs are kept as landings
    geometry.irregular = landings > 2 && landings == geometry.treads.size();
    if (geometry.irregular) {
      for (Tread tread : geometry.treads) {
        tread.landing = false;
      }
    }
    geometry.riser = stepHeight * scaleY;
    geometry.named = true;
    return geometry;
  }

  private static float getMedianRiser(List<Tread> treads) {
    List<Float> differences = new ArrayList<Float>();
    for (int i = 0; i + 1 < treads.size(); i++) {
      differences.add(Float.valueOf(treads.get(i + 1).top - treads.get(i).top));
    }
    Collections.sort(differences);
    return differences.get(differences.size() / 2).floatValue();
  }

  private static boolean matches(Pattern pattern, AssistantCommandExecutor.ModelPart part) {
    return part.name != null && pattern.matcher(part.name).find()
        || part.material != null && pattern.matcher(part.material).find();
  }

  /**
   * A group of flat faces at the same height.
   */
  private static final class Cluster {
    float  height;
    double area;
    float  x1 = Float.MAX_VALUE;
    float  z1 = Float.MAX_VALUE;
    float  x2 = -Float.MAX_VALUE;
    float  z2 = -Float.MAX_VALUE;
  }

  /**
   * Finds the treads of the model of a staircase.
   * @param parts the shapes of the model in its box, from -0.5 to 0.5
   * @throws IOException if it has no treads that can be recognized, with the reason
   */
  static HomeStairGeometry detect(List<AssistantCommandExecutor.ModelPart> parts,
                                  float width, float depth, float height) throws IOException {
    HomeStairGeometry geometry = new HomeStairGeometry();
    boolean named = false;
    for (AssistantCommandExecutor.ModelPart part : parts) {
      if (matches(TREAD_NAMES, part) && !matches(RISER_NAMES, part)) {
        named = true;
      }
    }
    geometry.named = named;
    // The flat faces turned up: {height, area, x1, z1, x2, z2}
    List<float []> faces = new ArrayList<float []>();
    for (AssistantCommandExecutor.ModelPart part : parts) {
      boolean railing = matches(RAILING_NAMES, part) && !matches(TREAD_NAMES, part);
      if (named ? !matches(TREAD_NAMES, part) || matches(RISER_NAMES, part) : railing) {
        continue;
      }
      float [] t = part.triangles;
      for (int i = 0; i + 8 < t.length; i += 9) {
        float ax = t [i] * width;
        float ay = (t [i + 1] + 0.5f) * height;
        float az = t [i + 2] * depth;
        float bx = t [i + 3] * width;
        float by = (t [i + 4] + 0.5f) * height;
        float bz = t [i + 5] * depth;
        float cx = t [i + 6] * width;
        float cy = (t [i + 7] + 0.5f) * height;
        float cz = t [i + 8] * depth;
        double nx = (by - ay) * (cz - az) - (bz - az) * (cy - ay);
        double ny = (bz - az) * (cx - ax) - (bx - ax) * (cz - az);
        double nz = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        // Models don't all turn their faces outward: a flat face counts whatever its side,
        // the underside of a tread being a few centimeters under its top
        if (length < 1E-4 || Math.abs(ny) / length < 0.97) {
          continue;
        }
        faces.add(new float [] {(ay + by + cy) / 3, (float)(length / 2), Math.min(ax, Math.min(bx, cx)),
            Math.min(az, Math.min(bz, cz)), Math.max(ax, Math.max(bx, cx)), Math.max(az, Math.max(bz, cz)),
            ny > 0 ? 1 : -1});
      }
    }
    if (faces.isEmpty()) {
      throw new IOException("its model has no flat face that could be a tread");
    }
    Collections.sort(faces, new Comparator<float []>() {
        public int compare(float [] face1, float [] face2) {
          return Float.compare(face1 [0], face2 [0]);
        }
      });
    List<Cluster> clusters = new ArrayList<Cluster>();
    Cluster cluster = null;
    for (float [] face : faces) {
      if (cluster == null || face [0] - cluster.height > 0.6f) {
        cluster = new Cluster();
        cluster.height = face [0];
        clusters.add(cluster);
      }
      cluster.area += face [1];
      cluster.x1 = Math.min(cluster.x1, face [2]);
      cluster.z1 = Math.min(cluster.z1, face [3]);
      cluster.x2 = Math.max(cluster.x2, face [4]);
      cluster.z2 = Math.max(cluster.z2, face [5]);
    }
    // The faces that are large enough to walk on
    List<Cluster> walked = new ArrayList<Cluster>();
    for (Cluster candidate : clusters) {
      double boxArea = (candidate.x2 - candidate.x1) * (candidate.z2 - candidate.z1);
      float small = Math.min(candidate.x2 - candidate.x1, candidate.z2 - candidate.z1);
      float large = Math.max(candidate.x2 - candidate.x1, candidate.z2 - candidate.z1);
      if (small >= 10 && large >= 35 && candidate.area >= 0.55 * boxArea && candidate.height > 2) {
        walked.add(candidate);
      }
    }
    // The top of a tread and its underside make two groups a few centimeters apart: the top one is kept
    List<Cluster> tops = new ArrayList<Cluster>();
    for (Cluster candidate : walked) {
      Cluster last = tops.isEmpty() ? null : tops.get(tops.size() - 1);
      if (last != null && candidate.height - last.height < 7.5f
          && Math.abs((candidate.x1 + candidate.x2) - (last.x1 + last.x2)) < 6
          && Math.abs((candidate.z1 + candidate.z2) - (last.z1 + last.z2)) < 6) {
        tops.set(tops.size() - 1, candidate);
      } else {
        tops.add(candidate);
      }
    }
    if (tops.size() < 3) {
      throw new IOException(named
          ? "its model has less than 3 treads large enough to walk on"
          : "no shape of its model is named after a tread or a step, and its flat faces don't make 3 steps");
    }
    // The longest run of steps a riser apart
    List<Float> differences = new ArrayList<Float>();
    for (int i = 0; i + 1 < tops.size(); i++) {
      differences.add(Float.valueOf(tops.get(i + 1).height - tops.get(i).height));
    }
    List<Float> sorted = new ArrayList<Float>(differences);
    Collections.sort(sorted);
    float riser = sorted.get(sorted.size() / 2).floatValue();
    if (riser < 7.5f || riser > 40) {
      throw new IOException("the flat faces of its model are " + AssistantStructureCommands.format(riser)
          + " cm apart in height, which isn't the riser of steps");
    }
    int bestStart = 0;
    int bestLength = 1;
    int start = 0;
    for (int i = 0; i < differences.size(); i++) {
      float difference = differences.get(i).floatValue();
      if (difference < riser * 0.7f || difference > riser * 1.3f) {
        start = i + 1;
      } else if (i + 2 - start > bestLength) {
        bestLength = i + 2 - start;
        bestStart = start;
      }
    }
    if (bestLength < 3 || !named && bestLength < tops.size() - 2) {
      throw new IOException("the flat faces of its model don't climb by even steps");
    }
    for (int i = bestStart; i < bestStart + bestLength; i++) {
      Cluster top = tops.get(i);
      geometry.treads.add(new Tread(top.x1, top.z1, top.x2, top.z2, top.height));
    }
    geometry.riser = getMedianRiser(geometry.treads);
    for (Cluster candidate : clusters) {
      if (named && candidate.area >= 150 && candidate.height > geometry.getTop() + 0.5f * geometry.riser) {
        geometry.topUncertain = true;
      }
    }
    geometry.findDirections();
    geometry.readMaterials(parts, width, depth, height);
    return geometry;
  }

  /**
   * Finds which treads are landings and the direction in which each flight climbs.
   */
  private void findDirections() {
    int count = this.treads.size();
    List<Float> areas = new ArrayList<Float>();
    for (Tread tread : this.treads) {
      areas.add(Float.valueOf((tread.x2 - tread.x1) * (tread.z2 - tread.z1)));
    }
    List<Float> sortedAreas = new ArrayList<Float>(areas);
    Collections.sort(sortedAreas);
    float medianArea = sortedAreas.get(sortedAreas.size() / 2).floatValue();
    for (int i = 0; i < count; i++) {
      Tread tread = this.treads.get(i);
      // A landing is as deep as it is wide, or twice a tread at least
      tread.landing = i > 0 && i < count - 1 && areas.get(i).floatValue() > 1.7f * medianArea
          && Math.min(tread.x2 - tread.x1, tread.z2 - tread.z1) > 0.6f * Math.max(tread.x2 - tread.x1, tread.z2 - tread.z1);
    }
    int index = 0;
    while (index < count) {
      if (this.treads.get(index).landing) {
        index++;
        continue;
      }
      int end = index;
      while (end + 1 < count && !this.treads.get(end + 1).landing) {
        end++;
      }
      // From the first to the last tread of the flight, or from the landing before a single tread
      Tread first = this.treads.get(end > index ? index : Math.max(0, index - 1));
      Tread last = this.treads.get(end > index || index > 0 ? end : Math.min(count - 1, end + 1));
      float dx = (last.x1 + last.x2 - first.x1 - first.x2) / 2;
      float dz = (last.z1 + last.z2 - first.z1 - first.z2) / 2;
      int ux = 0;
      int uz = 0;
      if (Math.abs(dx) > 4 * Math.abs(dz) && Math.abs(dx) > 5) {
        ux = dx > 0 ? 1 : -1;
      } else if (Math.abs(dz) > 4 * Math.abs(dx) && Math.abs(dz) > 5) {
        uz = dz > 0 ? 1 : -1;
      } else {
        this.irregular = true;
      }
      for (int i = index; i <= end; i++) {
        Tread tread = this.treads.get(i);
        tread.ux = ux;
        tread.uz = uz;
        // The treads of a flight are one behind the other
        if (i > index && (ux != 0 || uz != 0)) {
          float going = tread.getFront(ux, uz) - this.treads.get(i - 1).getFront(ux, uz);
          if (going < 5) {
            this.irregular = true;
          }
        }
      }
      index = end + 1;
    }
  }

  /**
   * Finds the materials of the steps and of the handrail, the side of the handrail and the riser over the top tread.
   */
  private void readMaterials(List<AssistantCommandExecutor.ModelPart> parts, float width, float depth, float height) {
    List<String> otherMaterials = new ArrayList<String>();
    Tread first = this.treads.get(0);
    // The first flight, beside which the side of the handrail is read
    Tread flightEnd = first;
    for (int i = 1; i < this.treads.size() && !this.treads.get(i).landing
         && this.treads.get(i).ux == first.ux && this.treads.get(i).uz == first.uz; i++) {
      flightEnd = this.treads.get(i);
    }
    float top = getTop();
    double sideSum = 0;
    int sideCount = 0;
    for (AssistantCommandExecutor.ModelPart part : parts) {
      boolean step = matches(TREAD_NAMES, part) || matches(RISER_NAMES, part);
      boolean railing = !step && matches(RAILING_NAMES, part);
      List<String> materials = step ? this.stepMaterials : railing ? this.railingMaterials : otherMaterials;
      if (part.material != null && !materials.contains(part.material)) {
        materials.add(part.material);
      }
      float [] t = part.triangles;
      if (railing) {
        this.ownRailing = true;
        if (first.ux != 0 || first.uz != 0) {
          // Its side beside the first flight
          float [] sides = first.getSides(first.ux, first.uz);
          float middle = (sides [0] + sides [1]) / 2;
          for (int i = 0; i + 2 < t.length; i += 3) {
            float x = t [i] * width;
            float z = t [i + 2] * depth;
            float across = first.uz != 0 ? (first.uz < 0 ? x : -x) : (first.ux > 0 ? z : -z);
            float along = first.ux * x + first.uz * z;
            if (along >= first.getFront(first.ux, first.uz) && along <= flightEnd.getBack(first.ux, first.uz)) {
              sideSum += across > middle ? 1 : -1;
              sideCount++;
            }
          }
        }
      } else {
        // A riser over the top tread: an upright face as wide as the steps that ends a riser above it
        Tread last = this.treads.get(this.treads.size() - 1);
        if (last.ux != 0 || last.uz != 0) {
          float [] sides = last.getSides(last.ux, last.uz);
          for (int i = 0; i + 8 < t.length && !this.topRiser; i += 9) {
            float low = Float.MAX_VALUE;
            float high = -Float.MAX_VALUE;
            float left = Float.MAX_VALUE;
            float right = -Float.MAX_VALUE;
            for (int j = i; j < i + 9; j += 3) {
              float x = t [j] * width;
              float y = (t [j + 1] + 0.5f) * height;
              float z = t [j + 2] * depth;
              float across = last.uz != 0 ? (last.uz < 0 ? x : -x) : (last.ux > 0 ? z : -z);
              low = Math.min(low, y);
              high = Math.max(high, y);
              left = Math.min(left, across);
              right = Math.max(right, across);
            }
            this.topRiser = high > top + 0.6f * this.riser && high < top + 1.4f * this.riser && low > top - 0.5f * this.riser
                && high - low > 0.3f * this.riser && right - left > 0.6f * (sides [1] - sides [0])
                && left > sides [0] - 3 && right < sides [1] + 3;
          }
        }
      }
    }
    this.sharedRailingMaterials.clear();
    for (String material : new ArrayList<String>(this.railingMaterials)) {
      if (this.stepMaterials.contains(material) || otherMaterials.contains(material)) {
        this.railingMaterials.remove(material);
        this.sharedRailingMaterials.add(material);
      }
    }
    for (String material : new ArrayList<String>(this.stepMaterials)) {
      if (otherMaterials.contains(material) || this.sharedRailingMaterials.contains(material)) {
        this.stepMaterials.remove(material);
      }
    }
    this.railingSide = sideCount == 0 ? 0 : sideSum > 0.7 * sideCount ? 1 : sideSum < -0.7 * sideCount ? -1 : 0;
  }

  /**
   * Returns a description of the steps found.
   */
  String describe() {
    int landings = 0;
    for (Tread tread : this.treads) {
      if (tread.landing) {
        landings++;
      }
    }
    return String.format(Locale.ENGLISH, "%d treads", this.treads.size() - landings)
        + (landings > 0 ? " and " + landings + (landings == 1 ? " landing" : " landings") : "")
        + ", risers of " + AssistantStructureCommands.format(this.riser) + " cm";
  }
}

/*
 * WallFraming3D.java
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
package com.eteks.sweethome3d.swing;

import java.awt.EventQueue;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.media.j3d.Appearance;
import javax.media.j3d.BranchGroup;
import javax.media.j3d.GeometryArray;
import javax.media.j3d.Group;
import javax.media.j3d.Material;
import javax.media.j3d.PolygonAttributes;
import javax.media.j3d.QuadArray;
import javax.media.j3d.Shape3D;
import javax.vecmath.Color3f;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * The framing of the walls in the 3D view of a home on screen: plates, studs, headers and sills drawn
 * as boxes behind the walls while they are seen through and the studs are shown. The boxes are shapes
 * of the scene only: no piece of furniture is added to the home, so nothing of it is saved, listed with
 * the furniture or counted in a schedule.
 * @author Sweet Home 3D contributors
 */
public class WallFraming3D {
  private static final int AS_BUILT_COLOR = 0xC9954F;
  private static final int ASSUMED_COLOR = 0xE6D7B4;

  private final Home                     home;
  private final Group                    root;
  private final Runnable                 sceneListener;
  private final HomeWallStuds.Cache      cache;
  private final Map<Wall, BranchGroup>   branches = new IdentityHashMap<Wall, BranchGroup>();
  private final Map<Wall, Long>          states = new IdentityHashMap<Wall, Long>();
  private final Appearance               asBuiltAppearance = createAppearance(AS_BUILT_COLOR);
  private final Appearance               assumedAppearance = createAppearance(ASSUMED_COLOR);
  private final PropertyChangeListener   shownListener;
  private boolean                        updateScheduled;

  /**
   * @param root          the group of the scene that gets the framing of each wall as a child
   * @param sceneListener runs after the framing in the scene changed, or <code>null</code>
   */
  public WallFraming3D(Home home, Group root, Runnable sceneListener) {
    this.home = home;
    this.root = root;
    this.sceneListener = sceneListener;
    this.cache = new HomeWallStuds.Cache(home);
    this.shownListener = new PropertyChangeListener() {
        public void propertyChange(PropertyChangeEvent ev) {
          scheduleUpdate();
        }
      };
    home.addPropertyChangeListener(HomeWallStuds.SHOWN_PROPERTY, this.shownListener);
    scheduleUpdate();
  }

  /**
   * Stops following the home.
   */
  public void dispose() {
    this.home.removePropertyChangeListener(HomeWallStuds.SHOWN_PROPERTY, this.shownListener);
  }

  /**
   * Returns <code>true</code> if the framing is to be seen: the studs are shown and the walls are seen through.
   */
  public boolean isFramingShown() {
    return HomeWallStuds.isShown(this.home) && this.home.getEnvironment().getWallsAlpha() > 0;
  }

  /**
   * Returns the count of walls whose framing is in the scene.
   */
  public int getFramedWallCount() {
    return this.branches.size();
  }

  /**
   * Updates the framing later, once for all the changes of the home under way.
   * It costs nothing while no framing is shown.
   */
  public void scheduleUpdate() {
    if (!this.updateScheduled && (isFramingShown() || !this.branches.isEmpty())) {
      this.updateScheduled = true;
      EventQueue.invokeLater(new Runnable() {
          public void run() {
            update();
          }
        });
    }
  }

  /**
   * Updates the framing in the scene: the one of the walls that changed is built again.
   */
  public void update() {
    this.updateScheduled = false;
    boolean changed = false;
    if (!isFramingShown()) {
      changed = !this.branches.isEmpty();
      for (BranchGroup branch : this.branches.values()) {
        branch.detach();
      }
      this.branches.clear();
      this.states.clear();
    } else {
      this.cache.update();
      // The walls that left the home
      for (Iterator<Map.Entry<Wall, BranchGroup>> it = this.branches.entrySet().iterator(); it.hasNext(); ) {
        Map.Entry<Wall, BranchGroup> entry = it.next();
        if (!this.home.getWalls().contains(entry.getKey())) {
          entry.getValue().detach();
          this.states.remove(entry.getKey());
          it.remove();
          changed = true;
        }
      }
      for (Wall wall : this.home.getWalls()) {
        Level level = wall.getLevel();
        List<HomeWallStuds.Member> members = level == null || level.isViewableAndVisible()
            ? this.cache.getMembers(wall)
            : null;
        BranchGroup branch = this.branches.get(wall);
        if (members == null || members.isEmpty()) {
          if (branch != null) {
            branch.detach();
            this.branches.remove(wall);
            this.states.remove(wall);
            changed = true;
          }
          continue;
        }
        float elevation = level != null ? level.getElevation() : 0;
        Long state = Long.valueOf(((long)this.cache.getVersion(wall) << 32) ^ Float.floatToIntBits(elevation));
        if (branch != null && state.equals(this.states.get(wall))) {
          continue;
        }
        if (branch != null) {
          branch.detach();
        }
        branch = createBranch(wall, members, this.cache.getDepth(wall), elevation);
        this.root.addChild(branch);
        this.branches.put(wall, branch);
        this.states.put(wall, state);
        changed = true;
      }
    }
    if (changed && this.sceneListener != null) {
      this.sceneListener.run();
    }
  }

  private static Appearance createAppearance(int color) {
    Color3f materialColor = new Color3f(((color >>> 16) & 0xFF) / 255f, ((color >>> 8) & 0xFF) / 255f, (color & 0xFF) / 255f);
    Appearance appearance = new Appearance();
    Material material = new Material(materialColor, new Color3f(), materialColor, new Color3f(), 1);
    material.setCapability(Material.ALLOW_COMPONENT_READ);
    appearance.setMaterial(material);
    PolygonAttributes polygonAttributes = new PolygonAttributes(PolygonAttributes.POLYGON_FILL, PolygonAttributes.CULL_NONE, 0);
    polygonAttributes.setCapability(PolygonAttributes.ALLOW_CULL_FACE_READ);
    polygonAttributes.setCapability(PolygonAttributes.ALLOW_NORMAL_FLIP_READ);
    appearance.setPolygonAttributes(polygonAttributes);
    appearance.setCapability(Appearance.ALLOW_MATERIAL_READ);
    appearance.setCapability(Appearance.ALLOW_POLYGON_ATTRIBUTES_READ);
    appearance.setCapability(Appearance.ALLOW_RENDERING_ATTRIBUTES_READ);
    appearance.setCapability(Appearance.ALLOW_TEXTURE_READ);
    appearance.setCapability(Appearance.ALLOW_TEXTURE_ATTRIBUTES_READ);
    appearance.setCapability(Appearance.ALLOW_TEXGEN_READ);
    appearance.setCapability(Appearance.ALLOW_TRANSPARENCY_ATTRIBUTES_READ);
    return appearance;
  }

  /**
   * Returns the framing of a wall: the boxes of its members, the ones checked on site in the color of
   * wood and the assumed ones paler.
   */
  private BranchGroup createBranch(Wall wall, List<HomeWallStuds.Member> members, double depth, float elevation) {
    BranchGroup branch = new BranchGroup();
    branch.setCapability(BranchGroup.ALLOW_DETACH);
    branch.setCapability(Group.ALLOW_CHILDREN_READ);
    branch.setPickable(false);
    List<HomeWallStuds.Member> asBuiltMembers = new ArrayList<HomeWallStuds.Member>();
    List<HomeWallStuds.Member> assumedMembers = new ArrayList<HomeWallStuds.Member>();
    for (HomeWallStuds.Member member : members) {
      (member.isAsBuilt() ? asBuiltMembers : assumedMembers).add(member);
    }
    if (!asBuiltMembers.isEmpty()) {
      branch.addChild(createShape(this.home, wall, asBuiltMembers, depth, elevation, this.asBuiltAppearance));
    }
    if (!assumedMembers.isEmpty()) {
      branch.addChild(createShape(this.home, wall, assumedMembers, depth, elevation, this.assumedAppearance));
    }
    return branch;
  }

  private static Shape3D createShape(Home home, Wall wall, List<HomeWallStuds.Member> members, double depth, float elevation,
                                     Appearance appearance) {
    double length = wall.getLength();
    double dx = (wall.getXEnd() - wall.getXStart()) / length;
    double dy = (wall.getYEnd() - wall.getYStart()) / length;
    QuadArray geometry = new QuadArray(members.size() * 24, GeometryArray.COORDINATES | GeometryArray.NORMALS);
    float [] coordinates = new float [members.size() * 24 * 3];
    float [] normals = new float [members.size() * 24 * 3];
    // The faces of a box by the indices of its corners: bit 0 along the wall, bit 1 up, bit 2 across the wall
    int [][] faces = {{0, 2, 6, 4}, {1, 5, 7, 3}, {0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}};
    // Their normals: along the wall, up, across the wall
    float [][] faceNormals = {{-1, 0, 0}, {1, 0, 0}, {0, 0, -1}, {0, 0, 1}, {0, -1, 0}, {0, 1, 0}};
    int index = 0;
    for (HomeWallStuds.Member member : members) {
      // Under the top of a wall that slopes: {bottom at its start, bottom at its end, top at its start, top at its end}
      double [] heights = HomeWallStuds.getHeights(home, wall, member);
      for (int face = 0; face < faces.length; face++) {
        for (int corner : faces [face]) {
          double along = (corner & 1) == 0 ? member.getStart() : member.getEnd();
          double height = heights [(corner & 2) + (corner & 1)];
          double across = (corner & 4) == 0 ? -depth / 2 : depth / 2;
          // The plan is the plane x z of the scene, and the heights are along y
          coordinates [index] = (float)(wall.getXStart() + along * dx - across * dy);
          coordinates [index + 1] = (float)(elevation + height);
          coordinates [index + 2] = (float)(wall.getYStart() + along * dy + across * dx);
          float [] normal = faceNormals [face];
          normals [index] = (float)(normal [0] * dx - normal [2] * dy);
          normals [index + 1] = normal [1];
          normals [index + 2] = (float)(normal [0] * dy + normal [2] * dx);
          index += 3;
        }
      }
    }
    geometry.setCoordinates(0, coordinates);
    geometry.setNormals(0, normals);
    geometry.setCapability(GeometryArray.ALLOW_FORMAT_READ);
    geometry.setCapability(GeometryArray.ALLOW_COUNT_READ);
    geometry.setCapability(GeometryArray.ALLOW_COORDINATE_READ);
    geometry.setCapability(GeometryArray.ALLOW_NORMAL_READ);
    Shape3D shape = new Shape3D(geometry, appearance);
    shape.setCapability(Shape3D.ALLOW_GEOMETRY_READ);
    shape.setCapability(Shape3D.ALLOW_APPEARANCE_READ);
    shape.setPickable(false);
    return shape;
  }
}

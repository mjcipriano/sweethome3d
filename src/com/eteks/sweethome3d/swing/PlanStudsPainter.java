/*
 * PlanStudsPainter.java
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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.Level;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.viewcontroller.HomeWallStuds;

/**
 * Draws the studs of the walls in the plan, at their size inside their wall: the ones that were
 * checked on site solid, the assumed ones lighter and outlined, and blocking as a thin line.
 * @author Sweet Home 3D contributors
 */
final class PlanStudsPainter {
  static final Color AS_BUILT_COLOR = new Color(0x8A5A2B);
  static final Color AS_BUILT_OUTLINE_COLOR = new Color(0x4E3113);
  static final Color ASSUMED_COLOR = new Color(0xB98A52);
  static final Color ASSUMED_SMALL_COLOR = new Color(0xDDBE94);

  private PlanStudsPainter() {
  }

  /**
   * Paints the studs of the walls of a level, in the coordinates of the plan.
   * @param cache the members of the walls, {@linkplain HomeWallStuds.Cache#update() updated} here
   */
  static void paintStuds(Graphics2D g2D, Home home, Level level, float planScale, HomeWallStuds.Cache cache, Color backgroundColor) {
    if (HomeWallStuds.STUD_THICKNESS * planScale < 0.6f) {
      // Too small to be told from the wall
      return;
    }
    cache.update();
    Rectangle clip = g2D.getClipBounds();
    AffineTransform transform = g2D.getTransform();
    Stroke stroke = g2D.getStroke();
    Object antialiasing = g2D.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
    g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    // A stud narrower than this on screen is a plain mark
    boolean small = HomeWallStuds.STUD_THICKNESS * planScale < 3.5f;
    Stroke outlineStroke = new BasicStroke(1 / planScale);
    Stroke blockingStroke = new BasicStroke(1.6f / planScale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    Color assumedFill = new Color((backgroundColor.getRed() * 3 + ASSUMED_SMALL_COLOR.getRed()) / 4,
        (backgroundColor.getGreen() * 3 + ASSUMED_SMALL_COLOR.getGreen()) / 4,
        (backgroundColor.getBlue() * 3 + ASSUMED_SMALL_COLOR.getBlue()) / 4);
    Rectangle2D.Double rectangle = new Rectangle2D.Double();
    Line2D.Double line = new Line2D.Double();
    for (Wall wall : home.getWalls()) {
      if (!wall.isAtLevel(level)) {
        continue;
      }
      List<HomeWallStuds.Member> members = cache.getMembers(wall);
      if (members.isEmpty()) {
        continue;
      }
      float thickness = wall.getThickness();
      if (clip != null
          && (Math.max(wall.getXStart(), wall.getXEnd()) + thickness < clip.getMinX()
              || Math.min(wall.getXStart(), wall.getXEnd()) - thickness > clip.getMaxX()
              || Math.max(wall.getYStart(), wall.getYEnd()) + thickness < clip.getMinY()
              || Math.min(wall.getYStart(), wall.getYEnd()) - thickness > clip.getMaxY())) {
        continue;
      }
      double depth = cache.getDepth(wall);
      g2D.translate(wall.getXStart(), wall.getYStart());
      g2D.rotate(Math.atan2(wall.getYEnd() - wall.getYStart(), wall.getXEnd() - wall.getXStart()));
      // Blocking under the studs
      for (int i = 0, n = members.size(); i < n; i++) {
        HomeWallStuds.Member member = members.get(i);
        if (member.getKind() == HomeWallStuds.Kind.BLOCKING) {
          g2D.setColor(AS_BUILT_COLOR);
          g2D.setStroke(blockingStroke);
          line.setLine(member.getStart(), 0, member.getEnd(), 0);
          g2D.draw(line);
        }
      }
      g2D.setStroke(outlineStroke);
      for (int i = 0, n = members.size(); i < n; i++) {
        HomeWallStuds.Member member = members.get(i);
        if (!member.isFullStud()) {
          continue;
        }
        rectangle.setRect(member.getStart(), -depth / 2, member.getEnd() - member.getStart(), depth);
        if (member.isAsBuilt()) {
          g2D.setColor(AS_BUILT_COLOR);
          g2D.fill(rectangle);
          if (!small) {
            g2D.setColor(AS_BUILT_OUTLINE_COLOR);
            g2D.draw(rectangle);
          }
        } else if (small) {
          g2D.setColor(ASSUMED_SMALL_COLOR);
          g2D.fill(rectangle);
        } else {
          g2D.setColor(assumedFill);
          g2D.fill(rectangle);
          g2D.setColor(ASSUMED_COLOR);
          g2D.draw(rectangle);
        }
      }
      g2D.setTransform(transform);
    }
    g2D.setStroke(stroke);
    if (antialiasing != null) {
      g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
    }
  }
}

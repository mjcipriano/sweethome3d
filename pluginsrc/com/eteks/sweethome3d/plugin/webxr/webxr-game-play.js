// What the game mode adds to its physics: the room the player is in, the map, the lights of the
// night and the doors that open by themselves.
// No three.js here: tested with Node (test/webxr/play.test.mjs).

function inPolygon(points, x, z) {
  let inside = false;
  for (let i = 0, j = points.length - 1; i < points.length; j = i++) {
    const [xi, zi] = points[i];
    const [xj, zj] = points[j];
    if ((zi > z) !== (zj > z) && x < (xj - xi) * (z - zi) / (zj - zi) + xi) {
      inside = !inside;
    }
  }
  return inside;
}

/**
 * Returns the index of the level someone stands on at a height, the highest one under their feet.
 */
export function levelAt(scene, y) {
  let best = 0;
  (scene.levels || []).forEach((level, index) => {
    if (level.elevation <= y + 0.5 && level.elevation >= scene.levels[best].elevation) {
      best = index;
    }
  });
  return best;
}

/**
 * Returns the room of a level that a point of the plan is in, the smallest one, or null.
 */
export function roomAt(scene, x, z, levelIndex) {
  let best = null;
  let bestArea = Infinity;
  for (const room of scene.rooms || []) {
    if (room.level === levelIndex && room.points && room.points.length >= 3 && inPolygon(room.points, x, z)) {
      const area = Math.abs(polygonArea(room.points));
      if (area < bestArea) {
        bestArea = area;
        best = room;
      }
    }
  }
  return best;
}

function polygonArea(points) {
  let area = 0;
  for (let i = 0, j = points.length - 1; i < points.length; j = i++) {
    area += points[j][0] * points[i][1] - points[i][0] * points[j][1];
  }
  return area / 2;
}

/**
 * Returns the lights that shine at night around a point: the lit ones of the level, the nearest first.
 */
export function nearestLights(scene, x, z, levelIndex, count = 6) {
  return (scene.lights || []).filter(light => light.on && light.level === levelIndex)
      .map(light => ({...light, distance: Math.hypot(light.x - x, light.z - z)}))
      .sort((light1, light2) => light1.distance - light2.distance).slice(0, count);
}

/**
 * Returns the doors that should be open and the ones that should be closed when doors open by
 * themselves: open within 1.6 m of the player, closed again past 2.6 m.
 */
export function automaticDoors(panels, player) {
  const open = [];
  const close = [];
  for (const panel of panels) {
    if (panel.kind !== 'door' || !panel.active || panel.homeOpen
        || panel.y1 < player.y + 0.3 || panel.y0 > player.y + 1.75) {
      continue;
    }
    const distance = Math.hypot(panel.cx - player.x, panel.cz - player.z);
    if (!panel.open && distance < 1.6) {
      open.push(panel);
    } else if (panel.open && panel.automatic && distance > 2.6) {
      close.push(panel);
    }
  }
  return {open, close};
}

/**
 * Returns the function that gives the pixel of a map for a point of the plan: the map is a square of
 * the given size centered on the player, that shows the given width of the plan in meters, north up.
 */
/**
 * Returns the width of the plan that the map shows, in meters: enough for the whole of a small home,
 * 12 to 30 m around the player otherwise.
 */
export function mapSpan(scene) {
  let min = Infinity;
  let max = -Infinity;
  for (const wall of scene.walls || []) {
    min = Math.min(min, wall.x1, wall.x2, wall.z1, wall.z2);
    max = Math.max(max, wall.x1, wall.x2, wall.z1, wall.z2);
  }
  return max > min ? Math.max(12, Math.min(30, (max - min) * 1.6)) : 20;
}

export function mapProjection(player, size, span) {
  const scale = size / span;
  return (x, z) => [size / 2 + (x - player.x) * scale, size / 2 + (z - player.z) * scale];
}

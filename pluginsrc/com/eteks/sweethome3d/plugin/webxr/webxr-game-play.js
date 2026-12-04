// What makes the game mode a game, apart from its physics: the room the player is in, the coins of
// the coin hunt, the map, the lights of the night and the doors that open by themselves.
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

// A generator of numbers that gives the same coins for the same home
function random(seed) {
  let state = seed >>> 0 || 1;
  return () => {
    state = Math.imul(state ^ state >>> 15, 2246822507) + 0x9e3779b9 >>> 0;
    return (state >>> 8) / 16777216;
  };
}

function inBox(piece, x, z, margin) {
  const cos = Math.cos(piece.angle || 0);
  const sin = Math.sin(piece.angle || 0);
  const dx = x - piece.x;
  const dz = z - piece.z;
  return Math.abs(dx * cos + dz * sin) < piece.width / 2 + margin && Math.abs(-dx * sin + dz * cos) < piece.depth / 2 + margin;
}

/**
 * Returns the coins of a coin hunt: {x, y, z, level, room} for points spread in the rooms of the
 * home, away from the walls of the room and from the furniture, more of them in the large rooms.
 */
export function placeCoins(scene, count = 0, seed = 7) {
  const next = random(seed);
  const rooms = (scene.rooms || []).filter(room => room.points && room.points.length >= 3
      && Math.abs(polygonArea(room.points)) > 1.5);
  if (rooms.length === 0) {
    return [];
  }
  const total = rooms.reduce((sum, room) => sum + Math.abs(polygonArea(room.points)), 0);
  // One coin for 6 square meters of floor, from 3 to 15, unless a count is given
  count = count > 0 ? count : Math.max(3, Math.min(15, Math.round(total / 6)));
  const coins = [];
  for (let tries = 0; coins.length < count && tries < count * 60; tries++) {
    // A room taken by its share of the floor
    let pick = next() * total;
    let room = rooms[rooms.length - 1];
    for (const candidate of rooms) {
      pick -= Math.abs(polygonArea(candidate.points));
      if (pick <= 0) {
        room = candidate;
        break;
      }
    }
    const xs = room.points.map(point => point[0]);
    const zs = room.points.map(point => point[1]);
    const x = Math.min(...xs) + next() * (Math.max(...xs) - Math.min(...xs));
    const z = Math.min(...zs) + next() * (Math.max(...zs) - Math.min(...zs));
    const margin = 0.35;
    if (![[0, 0], [margin, 0], [-margin, 0], [0, margin], [0, -margin]].every(([dx, dz]) => inPolygon(room.points, x + dx, z + dz))) {
      continue;
    }
    if ((scene.furniture || []).some(piece => piece.level === room.level && !piece.shell && piece.elevation < 1.2
          && inBox(piece, x, z, 0.3))
        || (scene.walls || []).some(wall => wall.level === room.level && segmentDistance(wall, x, z) < (wall.thickness || 0.1) / 2 + 0.3)
        || coins.some(coin => coin.level === room.level && Math.hypot(coin.x - x, coin.z - z) < 1.5)) {
      continue;
    }
    const level = scene.levels && scene.levels[room.level];
    coins.push({x, z, y: (level ? level.elevation : 0) + 0.9, level: room.level, room: room.name || ''});
  }
  return coins;
}

function segmentDistance(wall, x, z) {
  const dx = wall.x2 - wall.x1;
  const dz = wall.z2 - wall.z1;
  const length = dx * dx + dz * dz;
  const t = length > 0 ? Math.max(0, Math.min(1, ((x - wall.x1) * dx + (z - wall.z1) * dz) / length)) : 0;
  return Math.hypot(x - wall.x1 - t * dx, z - wall.z1 - t * dz);
}

/**
 * Takes the coins that the player touches and returns how many were taken.
 */
export function collectCoins(coins, player, reach = 0.7) {
  let taken = 0;
  for (const coin of coins) {
    if (!coin.taken && Math.hypot(coin.x - player.x, coin.z - player.z) < reach && Math.abs(coin.y - 0.9 - player.y) < 1.6) {
      coin.taken = true;
      taken++;
    }
  }
  return taken;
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

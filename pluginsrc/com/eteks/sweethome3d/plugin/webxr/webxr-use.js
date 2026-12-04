// What the visitor of a page may change in the home: the door, the switch, the light or the piece with
// states under the center of the view, which the description of the plan marks with a "use" - what the
// key does on it. Sweet Home 3D makes the change and exports the home again; the page then loads again
// where the visitor stands. No three.js here: tested with Node (test/webxr/use.test.mjs).

export const DEFAULT_REACH = 2.5;
const POSE_KEY = 'sweetHome3DVisitPose';

// The distance at which a ray enters the box of a piece or of an opening, or -1
function boxDistance(entry, base, top, eye, direction, margin = 0.03) {
  const cos = Math.cos(entry.angle || 0);
  const sin = Math.sin(entry.angle || 0);
  const dx = eye.x - entry.x;
  const dz = eye.z - entry.z;
  const origin = [dx * cos + dz * sin, -dx * sin + dz * cos, eye.y];
  const ray = [direction.x * cos + direction.z * sin, -direction.x * sin + direction.z * cos, direction.y];
  const lower = [-entry.width / 2 - margin, -entry.depth / 2 - margin, base - margin];
  const upper = [entry.width / 2 + margin, entry.depth / 2 + margin, top + margin];
  let near = 0;
  let far = Infinity;
  for (let i = 0; i < 3; i++) {
    if (Math.abs(ray[i]) < 1e-9) {
      if (origin[i] < lower[i] || origin[i] > upper[i]) {
        return -1;
      }
    } else {
      const t1 = (lower[i] - origin[i]) / ray[i];
      const t2 = (upper[i] - origin[i]) / ray[i];
      near = Math.max(near, Math.min(t1, t2));
      far = Math.min(far, Math.max(t1, t2));
      if (near > far) {
        return -1;
      }
    }
  }
  return near;
}

// The distance at which a ray crosses the line of a straight wall, or -1
function wallDistance(wall, base, eye, direction) {
  if (wall.arcExtent) {
    return -1;
  }
  const ex = wall.x2 - wall.x1;
  const ez = wall.z2 - wall.z1;
  const denominator = direction.x * ez - direction.z * ex;
  if (Math.abs(denominator) < 1e-9) {
    return -1;
  }
  const t = ((wall.x1 - eye.x) * ez - (wall.z1 - eye.z) * ex) / denominator;
  const s = ((wall.x1 - eye.x) * direction.z - (wall.z1 - eye.z) * direction.x) / denominator;
  if (t < 0 || s < 0 || s > 1) {
    return -1;
  }
  const y = eye.y + direction.y * t;
  return y >= base && y <= base + (wall.height || 2.5) ? t : -1;
}

function levelElevation(scene, index) {
  const level = scene.levels && scene.levels[index];
  return level ? level.elevation : 0;
}

/**
 * Returns what the visitor looks at and may change: {key, label, name, distance}, or null.
 * eye and direction are in meters, y upward, the direction being of length 1; a wall hides what is
 * behind it, but not what is seen through its doors and its windows.
 */
export function findUse(scene, eye, direction, reach = scene && scene.useReach || DEFAULT_REACH) {
  if (!scene) {
    return null;
  }
  const hits = [];
  const openingDistances = [];
  for (const opening of scene.openings || []) {
    const base = levelElevation(scene, opening.level) + (opening.sill || 0);
    const distance = boxDistance(opening, base, base + opening.height, eye, direction);
    if (distance >= 0 && distance <= reach) {
      openingDistances.push(distance);
      if (opening.use) {
        hits.push({key: opening.key, label: opening.use, name: opening.name || '', distance, opening: true, door: !!opening.door});
      }
    }
  }
  for (const piece of scene.furniture || []) {
    if (piece.use) {
      const base = levelElevation(scene, piece.level) + (piece.elevation || 0);
      const distance = boxDistance(piece, base, base + piece.height, eye, direction);
      if (distance >= 0 && distance <= reach) {
        hits.push({key: piece.key, label: piece.use, name: piece.name || '', distance, opening: false});
      }
    }
  }
  if (hits.length === 0) {
    return null;
  }
  let hidden = Infinity;
  for (const wall of scene.walls || []) {
    const distance = wallDistance(wall, levelElevation(scene, wall.level), eye, direction);
    const thickness = wall.thickness || 0.1;
    if (distance >= 0 && distance + thickness / 2 < hidden
        && !openingDistances.some(opening => Math.abs(opening - distance) <= thickness + 0.1)) {
      hidden = distance + thickness / 2;
    }
  }
  hits.sort((hit1, hit2) => hit1.distance - hit2.distance);
  // What is on a wall is a little in it
  return hits[0].distance <= hidden + 0.1 ? hits[0] : null;
}

/**
 * Asks Sweet Home 3D to put a piece in its next state, or in the previous one. Returns its answer
 * ({done, reload}) or null if the home can't be changed from this page: only the page of the computer
 * that runs Sweet Home 3D may.
 */
export async function postUse(key, back = false, fetchFunction = fetch) {
  try {
    const response = await fetchFunction('use', {method: 'POST',
        headers: {'Content-Type': 'application/json', 'X-SweetHome3D-Notes': '1'},
        body: JSON.stringify({key, back})});
    return response.ok ? await response.json() : null;
  } catch (ex) {
    return null;
  }
}

/**
 * Keeps where the visitor stands while the page loads the changed home again.
 */
export function savePose(pose, storage = globalThis.sessionStorage) {
  try {
    storage.setItem(POSE_KEY, JSON.stringify(pose));
  } catch (ex) {
    // The visit starts again from its first place
  }
}

/**
 * Returns the place kept by savePose, once, or null.
 */
export function takePose(storage = globalThis.sessionStorage) {
  try {
    const pose = storage.getItem(POSE_KEY);
    storage.removeItem(POSE_KEY);
    return pose ? JSON.parse(pose) : null;
  } catch (ex) {
    return null;
  }
}

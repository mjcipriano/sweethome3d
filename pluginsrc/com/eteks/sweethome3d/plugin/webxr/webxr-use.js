// What the visitor of a page may change in the home: the door, the switch, the light or the piece with
// states under the center of the view, which the description of the plan marks with a "use" - what the
// key does on it. Sweet Home 3D makes the change and writes the model of that piece alone, which the
// page shows in place of the one it had: nothing is loaded again. No three.js here: tested with Node (test/webxr/use.test.mjs).

export const DEFAULT_REACH = 2.5;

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
 * ({done, next, key, entries, model}) or null if the home can't be changed from this page: only the page of the computer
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
 * Returns the answers that tell how the pieces changed since the home was exported, for a page that
 * loads it now: an empty array if none did or if the program doesn't tell.
 */
export async function getChanges(fetchFunction = fetch) {
  try {
    const response = await fetchFunction('use', {cache: 'no-store'});
    const changes = response.ok ? await response.json() : [];
    return Array.isArray(changes) ? changes : [];
  } catch (ex) {
    return [];
  }
}

/**
 * Returns the key of the item of the home that a shape of the model belongs to, or null.
 */
export function keyOf(name) {
  const match = /^(?:piece|wall)_([A-Za-z0-9]+)(?:_|$)/.exec(name || '');
  return match ? match[1] : null;
}

/**
 * Brings the description of the plan up to date with the answer of the program: where the changed
 * pieces are now, and what the key does next on the piece that was used. Returns the changed entries.
 */
export function applyAnswer(scene, answer) {
  const changed = [];
  for (const place of answer.entries || []) {
    for (const entry of scene.furniture || []) {
      if (entry.key === place.key) {
        Object.assign(entry, {x: place.x, z: place.z, width: place.width, depth: place.depth, angle: place.angle,
            elevation: place.elevation, height: place.height});
        changed.push(entry);
      }
    }
    for (const entry of scene.openings || []) {
      if (entry.key === place.key) {
        Object.assign(entry, {x: place.x, z: place.z, width: place.width, depth: place.depth, angle: place.angle,
            sill: place.elevation, height: place.height});
        changed.push(entry);
      }
    }
  }
  for (const state of answer.lights || []) {
    for (const light of scene.lights || []) {
      if (light.key === state.key) {
        light.on = !!state.on;
      }
    }
  }
  for (const entry of [...(scene.furniture || []), ...(scene.openings || [])]) {
    if (entry.key === answer.key) {
      if (answer.next) {
        entry.use = answer.next;
      } else {
        delete entry.use;
      }
    }
  }
  return changed;
}

/**
 * Loads the model of the pieces that changed, written by the program beside the model of the home.
 */
export function loadPieces(model, MTLLoader, OBJLoader) {
  return new Promise((resolve, reject) => {
    new MTLLoader().setPath('./').load(model + '.mtl', materials => {
      materials.preload();
      new OBJLoader().setMaterials(materials).setPath('./').load(model + '.obj', resolve, undefined, reject);
    }, undefined, reject);
  });
}

/**
 * Shows the shapes of a loaded model in place of the ones of the pieces with the given keys.
 * groups maps the key of a piece to the group of its shapes; createGroup makes the group of a
 * piece that had none.
 */
export function swapPieces(loaded, keys, groups, createGroup) {
  for (const key of keys) {
    let group = groups.get(key);
    if (!group) {
      group = createGroup(key);
      groups.set(key, group);
    }
    group.traverse(node => {
      if (node.isMesh && node.geometry) {
        node.geometry.dispose();
      }
    });
    group.clear();
  }
  const meshes = [];
  loaded.traverse(node => {
    if (node.isMesh) {
      meshes.push(node);
    }
  });
  for (const mesh of meshes) {
    const group = groups.get(keyOf(mesh.name));
    if (group) {
      group.add(mesh);
    }
  }
}

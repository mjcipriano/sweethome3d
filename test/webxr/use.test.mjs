import assert from 'node:assert';
import {findUse, postUse, savePose, takePose}
    from '../../pluginsrc/com/eteks/sweethome3d/plugin/webxr/webxr-use.js';

const scene = {
  useReach: 2.5,
  levels: [{name: 'Ground', elevation: 0, height: 2.5}, {name: 'First', elevation: 2.7, height: 2.5}],
  walls: [{x1: 0, z1: 0, x2: 6, z2: 0, thickness: 0.2, arcExtent: 0, height: 2.5, key: 'north', level: 0}],
  openings: [{x: 3, z: 0, width: 0.9, depth: 0.2, angle: 0, sill: 0, height: 2.1, door: true, key: 'door', name: 'Front door',
              use: 'open Front door', level: 0},
             {x: 5, z: 0, width: 1, depth: 0.2, angle: 0, sill: 0.9, height: 1.2, door: false, key: 'window', name: 'Window', level: 0}],
  furniture: [{x: 1, z: -1, width: 0.3, depth: 0.3, angle: 0, elevation: 0, height: 1.5, name: 'Lamp', key: 'lamp', use: 'Lamp off', level: 0},
              {x: 5, z: -1, width: 1.2, depth: 0.2, angle: 0, elevation: 0.8, height: 0.7, name: 'TV', key: 'tv', use: 'TV down', level: 0},
              {x: 3, z: 2, width: 1.6, depth: 0.9, angle: 0, elevation: 0, height: 0.75, name: 'Table', key: 'table', level: 0},
              {x: 1, z: 2, width: 0.3, depth: 0.3, angle: Math.PI / 4, elevation: 0, height: 1.5, name: 'Lamp up', key: 'lampUp',
               use: 'Lamp up off', level: 1}]
};
const north = {x: 0, y: 0, z: -1};
const south = {x: 0, y: 0, z: 1};

// The door in front, within reach only
let use = findUse(scene, {x: 3, y: 1.6, z: 1.5}, north);
assert.strictEqual(use.key, 'door');
assert.strictEqual(use.label, 'open Front door');
assert.ok(Math.abs(use.distance - 1.37) < 0.01, String(use.distance));
assert.strictEqual(findUse(scene, {x: 3, y: 1.6, z: 3.5}, north), null, 'too far');
assert.strictEqual(findUse(scene, {x: 3, y: 1.6, z: 3.5}, north, 4).key, 'door', 'a longer reach');
assert.strictEqual(findUse(scene, {x: 3, y: 1.6, z: 1.5}, south), null, 'looking away');

// A wall hides the lamp behind it, a window doesn't hide the TV
assert.strictEqual(findUse(scene, {x: 1, y: 1.2, z: 1}, north), null, 'behind the wall');
assert.strictEqual(findUse(scene, {x: 1, y: 1.2, z: -2.5}, south).key, 'lamp');
assert.strictEqual(findUse(scene, {x: 5, y: 1.2, z: 1}, north).key, 'tv', 'through the window');
// What has no "use" is nothing to change, and each level has its own heights
assert.strictEqual(findUse(scene, {x: 3, y: 0.5, z: 4}, north), null, 'a table');
assert.strictEqual(findUse(scene, {x: 1, y: 1.2, z: 3.5}, north), null, 'the lamp of the level above');
assert.strictEqual(findUse(scene, {x: 1, y: 3.9, z: 3.5}, north).key, 'lampUp');
// Looking down at the lamp from above it
const down = {x: 0, y: -Math.SQRT1_2, z: -Math.SQRT1_2};
assert.strictEqual(findUse(scene, {x: 1, y: 2.2, z: -0.1}, down).key, 'lamp');
assert.strictEqual(findUse(null, {x: 0, y: 0, z: 0}, north), null);

// The request to the program, and its refusal for a page of an other computer
let request = null;
let answer = await postUse('tv', true, async (path, options) => {
  request = {path, options};
  return {ok: true, json: async () => ({done: 'TV down', reload: true})};
});
assert.strictEqual(request.path, 'use');
assert.strictEqual(request.options.method, 'POST');
assert.ok(request.options.headers['X-SweetHome3D-Notes']);
assert.deepStrictEqual(JSON.parse(request.options.body), {key: 'tv', back: true});
assert.deepStrictEqual(answer, {done: 'TV down', reload: true});
assert.strictEqual(await postUse('tv', false, async () => ({ok: false})), null);
assert.strictEqual(await postUse('tv', false, async () => { throw new Error('offline'); }), null);

// The place of the visitor, kept for one load of the page
const stored = new Map();
const storage = {setItem: (key, value) => stored.set(key, value), getItem: key => stored.get(key) || null,
    removeItem: key => stored.delete(key)};
savePose({x: 1, z: 2, yaw: 0.5}, storage);
assert.deepStrictEqual(takePose(storage), {x: 1, z: 2, yaw: 0.5});
assert.strictEqual(takePose(storage), null);
assert.strictEqual(takePose(undefined), null);

console.log('use.test.mjs: all tests passed');

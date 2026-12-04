import assert from 'node:assert';
import {levelAt, roomAt, placeCoins, collectCoins, nearestLights, automaticDoors, mapProjection, mapSpan}
    from '../../pluginsrc/com/eteks/sweethome3d/plugin/webxr/webxr-game-play.js';
import {createWorld, createPlayer, step, findDoor, rebuild}
    from '../../pluginsrc/com/eteks/sweethome3d/plugin/webxr/webxr-game-physics.js';

const scene = {
  levels: [{name: 'Ground', elevation: 0, height: 2.5, floor: true}, {name: 'First', elevation: 2.7, height: 2.5, floor: true}],
  walls: [{x1: 0, z1: 0, x2: 8, z2: 0, thickness: 0.2, arcExtent: 0, height: 2.5, key: 'north', level: 0},
          {x1: 4, z1: 0, x2: 4, z2: 5, thickness: 0.2, arcExtent: 0, height: 2.5, key: 'middle', level: 0}],
  openings: [
    // A narrow door, a doorway without leaf and a door left open in the home, all in the middle wall
    {x: 4, z: 1, width: 0.62, depth: 0.2, angle: Math.PI / 2, sill: 0, height: 2.0, door: true, key: 'narrow', level: 0},
    {x: 4, z: 2.5, width: 0.9, depth: 0.2, angle: Math.PI / 2, sill: 0, height: 2.1, door: true, passage: true, key: 'arch', level: 0},
    {x: 4, z: 4, width: 0.9, depth: 0.2, angle: Math.PI / 2, sill: 0, height: 2.1, door: true, open: true, key: 'left open', level: 0}],
  furniture: [{x: 2, z: 2.5, width: 1.6, depth: 0.9, angle: 0, elevation: 0, height: 0.75, name: 'Table', key: 'table', level: 0}],
  lights: [{key: 'lamp', level: 0, x: 1, z: 1, y: 1.4, on: true}, {key: 'far', level: 0, x: 7, z: 4, y: 2.3, on: true},
           {key: 'dark', level: 0, x: 1, z: 2, y: 1.4, on: false}, {key: 'up', level: 1, x: 1, z: 1, y: 1.4, on: true}],
  rooms: [{level: 0, key: 'living', name: 'Living room', points: [[0, 0], [4, 0], [4, 5], [0, 5]]},
          {level: 0, key: 'kitchen', name: 'Kitchen', points: [[4, 0], [8, 0], [8, 5], [4, 5]]},
          {level: 0, key: 'nook', name: 'Nook', points: [[0, 0], [1, 0], [1, 1], [0, 1]]},
          {level: 1, key: 'bedroom', name: 'Bedroom', points: [[0, 0], [8, 0], [8, 5], [0, 5]]}],
  start: {x: 1, z: 2.5, yaw: 0, level: 0}
};

// Where the player is
assert.strictEqual(levelAt(scene, 0.1), 0);
assert.strictEqual(levelAt(scene, 2.8), 1);
assert.strictEqual(roomAt(scene, 2, 2, 0).name, 'Living room');
assert.strictEqual(roomAt(scene, 0.5, 0.5, 0).name, 'Nook', 'the smallest room at a point');
assert.strictEqual(roomAt(scene, 6, 2, 1).name, 'Bedroom');
assert.strictEqual(roomAt(scene, 20, 2, 0), null);

// Coins: in the rooms, away from walls and furniture, apart from each other, the same each time
const coins = placeCoins(scene, 10);
assert.strictEqual(coins.length, 10);
assert.deepStrictEqual(placeCoins(scene, 10), coins);
for (const coin of coins) {
  assert.ok(roomAt(scene, coin.x, coin.z, coin.level), 'a coin in a room');
  assert.ok(!(coin.level === 0 && Math.abs(coin.x - 2) < 1.05 && Math.abs(coin.z - 2.5) < 0.7), 'not in the table');
  assert.ok(coin.level !== 0 || Math.abs(coin.x - 4) > 0.35, 'not in the wall');
  assert.ok(Math.abs(coin.y - (coin.level === 0 ? 0.9 : 3.6)) < 1e-9);
}
assert.ok(coins.some(coin => coin.level === 1), 'on each level');
assert.strictEqual(collectCoins(coins, {x: coins[0].x + 0.3, y: coins[0].y - 0.9, z: coins[0].z}), 1);
assert.strictEqual(collectCoins(coins, {x: coins[0].x, y: coins[0].y - 0.9, z: coins[0].z}), 0, 'taken once');
assert.strictEqual(collectCoins(coins, {x: coins[1].x, y: coins[1].y + 3, z: coins[1].z}), 0, 'not from the level above');
assert.deepStrictEqual(placeCoins({rooms: []}), []);
// One coin for 6 square meters of floor: 80 square meters here, the nook being too small
assert.strictEqual(placeCoins(scene).length, 13);

// The lights of the night: lit, on the level, the nearest first
assert.deepStrictEqual(nearestLights(scene, 1.5, 1, 0).map(light => light.key), ['lamp', 'far']);
assert.deepStrictEqual(nearestLights(scene, 1.5, 1, 0, 1).map(light => light.key), ['lamp']);
assert.deepStrictEqual(nearestLights(scene, 1.5, 1, 1).map(light => light.key), ['up']);

// The map
const project = mapProjection({x: 2, z: 2}, 200, 20);
assert.deepStrictEqual(project(2, 2), [100, 100]);
assert.deepStrictEqual(project(3, 0), [110, 80]);
assert.strictEqual(mapSpan(scene), 12.8);
assert.strictEqual(mapSpan({walls: []}), 20);

// Doorways: people fit through a narrow door once it is open, walk through a doorway without leaf
// and through a door left open in the home, and the closed door stops them
const world = createWorld(scene);
const run = (player, input, seconds) => { for (let t = 0; t < seconds; t += 0.02) { step(world, player, input, 0.02); } };
const through = z => { const player = createPlayer(world, 3, z, 0, Math.PI / 2); run(player, {forward: 1}, 1.2); return player.x; };
assert.ok(through(1) < 3.8, 'the closed narrow door stops the player: ' + through(1));
assert.ok(through(2.5) > 5, 'the doorway without leaf is walked through: ' + through(2.5));
assert.ok(through(4) > 5, 'the door left open in the home is walked through: ' + through(4));
let player = createPlayer(world, 3, 1, 0, Math.PI / 2);
const narrow = findDoor(world, player);
assert.strictEqual(narrow.key, 'narrow');
assert.strictEqual(world.panels.some(panel => panel.key === 'arch'), false, 'a doorway has no door');
assert.strictEqual(findDoor(world, createPlayer(world, 3, 4, 0, Math.PI / 2)), null, 'a door left open has nothing to open');

// Doors that open by themselves, and close behind
let doors = automaticDoors(world.panels, player);
assert.deepStrictEqual(doors.open.map(panel => panel.key), ['narrow']);
narrow.open = true;
narrow.automatic = true;
assert.ok(through(1) > 5, 'a 62 cm door is wide enough: ' + through(1));
doors = automaticDoors(world.panels, {x: 7, y: 0, z: 1});
assert.deepStrictEqual(doors.close.map(panel => panel.key), ['narrow']);
doors = automaticDoors(world.panels, {x: 3, y: 2.7, z: 1});
assert.deepStrictEqual([doors.open.length, doors.close.length], [0, 0], 'not from the level above');
rebuild(world);
assert.strictEqual(world.panels.find(panel => panel.key === 'left open').open, true, 'rebuilding leaves it open');
assert.strictEqual(narrow.open, false);

console.log('play tests OK');

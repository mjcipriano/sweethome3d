// The player of the game mode seen in the third person: a figure with a head, a torso, arms with
// elbows and legs with knees, that walks, runs, jumps, climbs and flies. It stands at its origin,
// its feet on the ground, and looks toward -z.
import * as THREE from 'three';

const HIP_HEIGHT = 0.9;

function part(parent, geometry, material, x, y, z) {
  const mesh = new THREE.Mesh(geometry, material);
  mesh.position.set(x, y, z);
  mesh.castShadow = true;
  parent.add(mesh);
  return mesh;
}

function pivot(parent, x, y, z) {
  const group = new THREE.Group();
  group.position.set(x, y, z);
  parent.add(group);
  return group;
}

/**
 * Returns the figure: {group, update(state, delta)} where state tells what the player does:
 * speed in meters per second, running, grounded, flying, climbing, and its vertical speed.
 */
export function createAvatar() {
  const skin = new THREE.MeshStandardMaterial({color: 0xe7b58f, roughness: 0.75});
  const shirt = new THREE.MeshStandardMaterial({color: 0x2d6fc4, roughness: 0.85});
  const trousers = new THREE.MeshStandardMaterial({color: 0x2b3448, roughness: 0.9});
  const shoes = new THREE.MeshStandardMaterial({color: 0xf2f2f0, roughness: 0.6});
  const hair = new THREE.MeshStandardMaterial({color: 0x3a2a1c, roughness: 0.95});
  const dark = new THREE.MeshStandardMaterial({color: 0x1c1c22, roughness: 0.5});

  const group = new THREE.Group();
  const body = pivot(group, 0, HIP_HEIGHT, 0);
  // Hips and torso, wider than deep
  part(body, new THREE.CapsuleGeometry(0.105, 0.14, 6, 14).rotateZ(Math.PI / 2), trousers, 0, 0.02, 0).scale.set(1, 1, 0.85);
  const spine = pivot(body, 0, 0.06, 0);
  part(spine, new THREE.CapsuleGeometry(0.15, 0.24, 8, 18), shirt, 0, 0.26, 0).scale.set(1.08, 1, 0.72);
  part(spine, new THREE.CapsuleGeometry(0.085, 0.27, 6, 14).rotateZ(Math.PI / 2), shirt, 0, 0.47, 0).scale.set(1, 1, 0.9);
  part(spine, new THREE.CylinderGeometry(0.048, 0.055, 0.09, 12), skin, 0, 0.585, 0);
  const head = pivot(spine, 0, 0.72, 0);
  part(head, new THREE.SphereGeometry(0.112, 24, 18), skin, 0, 0, 0).scale.set(0.95, 1.12, 1.02);
  // Hair over the top and the back of the head
  const hairCap = part(head, new THREE.SphereGeometry(0.119, 24, 14, 0, Math.PI * 2, 0, Math.PI * 0.55), hair, 0, 0.012, 0.012);
  hairCap.scale.set(0.97, 1.12, 1.05);
  hairCap.rotation.x = 0.28;
  for (const side of [-1, 1]) {
    part(head, new THREE.SphereGeometry(0.014, 10, 8), dark, side * 0.04, 0.015, -0.103);
    part(head, new THREE.SphereGeometry(0.022, 10, 8), skin, side * 0.108, 0, 0.005).scale.set(0.5, 1, 0.8);
  }
  part(head, new THREE.SphereGeometry(0.017, 10, 8), skin, 0, -0.02, -0.112);

  const joints = {body, spine, head};
  for (const [name, side] of [['left', -1], ['right', 1]]) {
    const shoulder = pivot(spine, side * 0.215, 0.47, 0);
    part(shoulder, new THREE.CapsuleGeometry(0.05, 0.19, 6, 12), shirt, 0, -0.13, 0);
    const elbow = pivot(shoulder, 0, -0.27, 0);
    part(elbow, new THREE.CapsuleGeometry(0.04, 0.18, 6, 12), skin, 0, -0.11, 0);
    part(elbow, new THREE.SphereGeometry(0.047, 12, 10), skin, 0, -0.255, 0).scale.set(0.8, 1.1, 1);
    const hip = pivot(body, side * 0.095, 0, 0);
    part(hip, new THREE.CapsuleGeometry(0.075, 0.28, 6, 12), trousers, 0, -0.2, 0);
    const knee = pivot(hip, 0, -0.43, 0);
    part(knee, new THREE.CapsuleGeometry(0.058, 0.27, 6, 12), trousers, 0, -0.19, 0);
    part(knee, new THREE.CapsuleGeometry(0.052, 0.13, 6, 12).rotateX(Math.PI / 2), shoes, 0, -0.415, -0.055).scale.set(1, 0.8, 1);
    Object.assign(joints, {[name + 'Shoulder']: shoulder, [name + 'Elbow']: elbow, [name + 'Hip']: hip, [name + 'Knee']: knee});
  }
  group.scale.setScalar(0.97);

  // The angles the joints go to, reached smoothly
  const pose = {};
  const set = (joint, axis, value) => { pose[joint + '.' + axis] = value; };
  let phase = 0;
  let time = 0;

  function update(state, delta) {
    time += delta;
    const speed = state.speed || 0;
    const stride = Math.min(1, speed / 3.2) * (state.running ? 1.05 : 0.62);
    phase += delta * (speed > 0.1 ? 5.2 + speed * 1.15 : 0);
    const swing = Math.sin(phase);
    const breath = Math.sin(time * 1.7) * 0.012;
    let bodyY = HIP_HEIGHT;
    let lean = 0;
    for (const [name, side] of [['left', 1], ['right', -1]]) {
      let hip = 0;
      let knee = 0;
      let shoulder = 0;
      let elbow = 0.12;
      let spread = side * -0.07;
      if (state.flying) {
        // Stretched forward when moving, upright when hovering
        hip = speed > 0.5 ? -0.12 + Math.sin(time * 5 + side) * 0.06 : 0.1;
        knee = speed > 0.5 ? -0.1 : -0.25;
        shoulder = speed > 0.5 ? 2.9 : 0.25;
        elbow = 0.1;
        spread = side * (speed > 0.5 ? -0.12 : -0.45);
      } else if (state.climbing) {
        const reach = Math.sin(time * 7 + (side > 0 ? 0 : Math.PI));
        hip = 0.7 + reach * 0.45;
        knee = -1.1 - reach * 0.4;
        shoulder = 2.5 + reach * 0.4;
        elbow = 0.5 - reach * 0.3;
      } else if (!state.grounded) {
        // In the air: knees up while rising, legs reaching down while falling
        const rising = (state.vy || 0) > 0;
        hip = rising ? (side > 0 ? 0.75 : 0.35) : 0.2;
        knee = rising ? -1.0 : -0.3;
        shoulder = rising ? 0.5 : -0.3;
        spread = side * (rising ? -0.5 : -0.8);
        elbow = 0.5;
      } else if (stride > 0.02) {
        const legSwing = side * swing;
        hip = legSwing * stride * 0.85;
        // The knee bends while its leg comes forward
        knee = -Math.max(0, Math.sin(phase * 1 + (side > 0 ? 0 : Math.PI) - 1.9)) * stride * 1.7 - 0.08;
        shoulder = -legSwing * stride * 0.8;
        elbow = 0.3 + stride * (state.running ? 1.0 : 0.25);
        bodyY += Math.abs(Math.cos(phase)) * 0.045 * stride - 0.03 * stride;
        lean = -stride * (state.running ? 0.2 : 0.07);
      } else {
        shoulder = breath * 2;
      }
      set(name + 'Hip', 'x', hip);
      set(name + 'Knee', 'x', knee);
      set(name + 'Shoulder', 'x', shoulder);
      set(name + 'Shoulder', 'z', spread);
      set(name + 'Elbow', 'x', elbow);
    }
    if (state.flying) {
      lean = speed > 0.5 ? -1.15 : -0.08;
      bodyY += Math.sin(time * 2.2) * 0.04;
    }
    set('body', 'x', lean);
    set('spine', 'x', state.flying && speed > 0.5 ? 0 : lean * 0.4 + breath);
    set('head', 'x', state.flying && speed > 0.5 ? 0.9 : -lean * 0.8);
    // Shoulders and hips turn against each other while walking
    set('spine', 'y', state.grounded && !state.climbing ? -swing * stride * 0.18 : 0);
    const ease = 1 - Math.exp(-delta * 14);
    for (const key in pose) {
      const [joint, axis] = key.split('.');
      joints[joint].rotation[axis] += (pose[key] - joints[joint].rotation[axis]) * ease;
    }
    body.position.y += (bodyY - body.position.y) * ease;
  }

  return {group, update};
}

// Procedural 3D chess pieces (lathe + extrusion). Units: one board square = 1.
import * as THREE from './three.module.min.js';

const SEG = 40;
const V2 = (a) => a.map((p) => new THREE.Vector2(p[0], p[1]));
const lathe = (pts) => new THREE.LatheGeometry(V2(pts), SEG);
const BASE = [[0, 0], [0.40, 0], [0.42, 0.03], [0.42, 0.07], [0.38, 0.10], [0.36, 0.13]];

const cache = {};
const geo = (key, make) => cache[key] || (cache[key] = make());

function bulb(y0, h, r, n = 16, pow = 0.85) {
  const out = [];
  for (let i = 1; i <= n; i++) {
    const t = (i / n) * Math.PI;
    out.push([r * Math.pow(Math.sin(t), pow), y0 + (h * (1 - Math.cos(t))) / 2]);
  }
  return out;
}

function knightShape() {
  const sc = 0.0125, ox = 50, oy = 84, lift = 0.15;
  const X = (x) => (x - ox) * sc, Y = (y) => (oy - y) * sc + lift;
  const s = new THREE.Shape();
  s.moveTo(X(28), Y(86));
  s.lineTo(X(28), Y(79));
  s.bezierCurveTo(X(29), Y(71), X(33), Y(66), X(38), Y(62));
  s.bezierCurveTo(X(42), Y(58), X(41), Y(53), X(36), Y(53));
  s.bezierCurveTo(X(31), Y(54), X(27), Y(55), X(22), Y(51));
  s.bezierCurveTo(X(18), Y(48), X(18), Y(43), X(22), Y(40));
  s.bezierCurveTo(X(26), Y(36), X(30), Y(28), X(37), Y(21));
  s.lineTo(X(38), Y(9));
  s.lineTo(X(46), Y(15));
  s.lineTo(X(52), Y(8));
  s.bezierCurveTo(X(54), Y(13), X(57), Y(15), X(60), Y(18));
  s.bezierCurveTo(X(72), Y(24), X(80), Y(44), X(76), Y(62));
  s.bezierCurveTo(X(74), Y(70), X(74), Y(76), X(74), Y(80));
  s.lineTo(X(74), Y(86));
  s.closePath();
  return s;
}

const BODY = {
  1: () => lathe([...BASE, [0.30, 0.16], [0.22, 0.24], [0.17, 0.42], [0.16, 0.52], [0.24, 0.56], [0.25, 0.60], [0.17, 0.64], [0.12, 0.70], [0, 0.70]]),
  4: () => lathe([...BASE, [0.33, 0.17], [0.27, 0.25], [0.24, 0.35], [0.24, 0.85], [0.30, 0.90], [0.34, 0.96], [0.34, 1.14], [0, 1.14]]),
  3: () => lathe([...BASE, [0.30, 0.16], [0.20, 0.26], [0.15, 0.42], [0.14, 0.50], [0.24, 0.54], [0.25, 0.58], [0.15, 0.62], ...bulb(0.60, 0.64, 0.235), [0, 1.24]]),
  5: () => lathe([...BASE, [0.31, 0.17], [0.22, 0.28], [0.17, 0.45], [0.15, 0.62], [0.23, 0.68], [0.24, 0.72], [0.16, 0.77], [0.21, 0.95], [0.29, 1.18], [0.31, 1.28], [0.0, 1.28]]),
  6: () => lathe([...BASE, [0.31, 0.17], [0.22, 0.28], [0.17, 0.48], [0.15, 0.68], [0.24, 0.74], [0.25, 0.78], [0.17, 0.83], [0.22, 1.02], [0.30, 1.28], [0.32, 1.38], [0.26, 1.46], [0.12, 1.52], [0, 1.54]]),
  2: () => lathe([...BASE, [0.37, 0.17], [0.35, 0.21], [0, 0.21]]),
};

/** Returns a THREE.Group for the piece type 1..6 using the given material(s). */
export function buildPiece(type, mat, darkMat) {
  const g = new THREE.Group();
  const add = (geometry, m = mat) => {
    const mesh = new THREE.Mesh(geometry, m);
    mesh.castShadow = true; mesh.receiveShadow = true;
    g.add(mesh); return mesh;
  };
  add(geo('body' + type, BODY[type]));
  if (type === 1) {
    const h = add(geo('pawnHead', () => new THREE.SphereGeometry(0.20, 28, 20)));
    h.position.y = 0.84;
  } else if (type === 4) {
    const m = geo('merlon', () => new THREE.BoxGeometry(0.15, 0.22, 0.13));
    for (let i = 0; i < 6; i++) {
      const a = (i / 6) * Math.PI * 2;
      const b = add(m);
      b.position.set(Math.cos(a) * 0.27, 1.25, Math.sin(a) * 0.27);
      b.rotation.y = -a;
    }
  } else if (type === 3) {
    const k = add(geo('bishopKnob', () => new THREE.SphereGeometry(0.075, 20, 14)));
    k.position.y = 1.29;
    const slit = add(geo('slit', () => new THREE.BoxGeometry(0.04, 0.24, 0.62)), darkMat || mat);
    slit.position.set(0, 1.0, 0);
    slit.rotation.x = 0.0; slit.rotation.z = -0.62;
    slit.scale.set(1, 1, 0.55);
  } else if (type === 5) {
    const cone = geo('crownCone', () => new THREE.ConeGeometry(0.055, 0.2, 12));
    for (let i = 0; i < 8; i++) {
      const a = (i / 8) * Math.PI * 2;
      const c = add(cone);
      c.position.set(Math.cos(a) * 0.255, 1.38, Math.sin(a) * 0.255);
    }
    const ball = add(geo('queenBall', () => new THREE.SphereGeometry(0.085, 20, 14)));
    ball.position.y = 1.36;
  } else if (type === 6) {
    const v = add(geo('crossV', () => new THREE.BoxGeometry(0.095, 0.36, 0.095)));
    v.position.y = 1.70;
    const h = add(geo('crossH', () => new THREE.BoxGeometry(0.27, 0.09, 0.095)));
    h.position.y = 1.74;
  } else if (type === 2) {
    const body = add(geo('knightBody', () => {
      const g2 = new THREE.ExtrudeGeometry(knightShape(), {
        depth: 0.30, bevelEnabled: true, bevelThickness: 0.045, bevelSize: 0.04, bevelSegments: 3, curveSegments: 14,
      });
      g2.translate(0, 0, -0.15);
      g2.computeVertexNormals();
      return g2;
    }));
    for (const z of [-0.205, 0.205]) {
      const eye = add(geo('eye', () => new THREE.SphereGeometry(0.032, 10, 8)), darkMat || mat);
      eye.position.set((36 - 50) * 0.0125, (84 - 30) * 0.0125 + 0.15, z);
    }
    void body;
  }
  return g;
}

export const PIECE_FACING = { w: -Math.PI / 2, b: Math.PI / 2 }; // knight rotation about Y
export const PIECE_H = { 1: 1.04, 2: 1.12, 3: 1.38, 4: 1.35, 5: 1.5, 6: 1.9 };

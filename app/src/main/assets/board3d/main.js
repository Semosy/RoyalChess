// Royal Chess 3D board. Driven from Kotlin through window.B3D.setState(json).
import * as THREE from './three.module.min.js';
import { RoomEnvironment } from './RoomEnvironment.js';
import { buildPiece, PIECE_FACING } from './pieces.js';

const bridge = window.Android || { ready() {}, onTap() {}, animDone() {}, fail() {}, log() {} };
const canvas = document.getElementById('c');

let renderer;
try {
  renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true, powerPreference: 'high-performance' });
} catch (e) {
  bridge.fail('webgl: ' + e);
  throw e;
}
renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFSoftShadowMap;
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.0;
renderer.setClearColor(0x000000, 0);

const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(36, 1, 0.1, 100);
const pmrem = new THREE.PMREMGenerator(renderer);
scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
scene.environmentIntensity = 0.55;

scene.add(new THREE.HemisphereLight(0xffffff, 0x1b2430, 0.5));
const key = new THREE.DirectionalLight(0xfff4e0, 2.4);
key.position.set(-5, 11, 6);
key.castShadow = true;
key.shadow.mapSize.set(1024, 1024);
Object.assign(key.shadow.camera, { left: -7, right: 7, top: 7, bottom: -7, near: 1, far: 30 });
key.shadow.bias = -0.0005;
key.shadow.radius = 3;
scene.add(key);
const rim = new THREE.DirectionalLight(0xffffff, 0.8);
rim.position.set(6, 5, -8);
scene.add(rim);

const boardGroup = new THREE.Group();
const piecesGroup = new THREE.Group();
const hiGroup = new THREE.Group();
scene.add(boardGroup, piecesGroup, hiGroup);

// ---------------------------------------------------------------- state
let theme = null, themeKey = '';
let flipped = null;
let lastAnimId = -1;
const meshes = new Array(64).fill(null);
const tweens = [];
let labels = [];
let checkMesh = null;
let needsRender = true;
let matW, matB, matDark;

const sqX = (sq) => (sq & 7) - 3.5;
const sqZ = (sq) => 3.5 - (sq >> 3);

function rnd(seed) {
  let a = seed >>> 0;
  return () => { a = (a + 0x6d2b79f5) >>> 0; let t = a; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
}

function makeTex(id, baseHex, isLight, seed) {
  const c = document.createElement('canvas');
  c.width = c.height = 256;
  const x = c.getContext('2d');
  const r = rnd(seed);
  x.fillStyle = baseHex;
  x.fillRect(0, 0, 256, 256);
  if (id === 'carrara') {
    for (let i = 0; i < 7; i++) {
      x.strokeStyle = isLight ? `rgba(90,100,105,${0.10 + r() * 0.15})` : `rgba(235,240,240,${0.06 + r() * 0.10})`;
      x.lineWidth = 0.6 + r() * 2.2;
      x.beginPath();
      let px = r() * 256, py = 0;
      x.moveTo(px, py);
      for (let s = 0; s < 4; s++) {
        px += (r() - 0.5) * 90; py += 64;
        x.bezierCurveTo(px + (r() - 0.5) * 60, py - 48, px + (r() - 0.5) * 60, py - 16, px, py);
      }
      x.stroke();
    }
  } else if (id === 'walnut') {
    for (let y = 0; y < 256; y += 2) {
      const a = 0.03 + r() * 0.10;
      x.strokeStyle = r() < 0.5 ? `rgba(40,20,5,${a})` : `rgba(255,235,200,${a * 0.6})`;
      x.lineWidth = 1 + r() * 1.5;
      x.beginPath();
      x.moveTo(0, y);
      for (let xx = 0; xx <= 256; xx += 32) x.lineTo(xx, y + Math.sin(xx * 0.05 + y * 0.2 + seed) * 2.5);
      x.stroke();
    }
  } else if (id === 'glacier') {
    const g = x.createLinearGradient(0, 0, 256, 256);
    g.addColorStop(0, 'rgba(255,255,255,0.22)'); g.addColorStop(1, 'rgba(0,40,80,0.10)');
    x.fillStyle = g; x.fillRect(0, 0, 256, 256);
    for (let i = 0; i < 40; i++) { x.fillStyle = `rgba(255,255,255,${r() * 0.12})`; x.fillRect(r() * 256, r() * 256, 1 + r() * 3, 1 + r() * 3); }
  } else {
    const g = x.createRadialGradient(128, 128, 10, 128, 128, 200);
    g.addColorStop(0, 'rgba(255,255,255,0.07)'); g.addColorStop(1, 'rgba(0,0,0,0.18)');
    x.fillStyle = g; x.fillRect(0, 0, 256, 256);
  }
  const t = new THREE.CanvasTexture(c);
  t.colorSpace = THREE.SRGBColorSpace;
  t.wrapS = t.wrapT = THREE.RepeatWrapping;
  t.anisotropy = 4;
  return t;
}

function labelTex(ch, color) {
  const c = document.createElement('canvas');
  c.width = c.height = 64;
  const x = c.getContext('2d');
  x.fillStyle = color; x.font = 'bold 44px sans-serif'; x.textAlign = 'center'; x.textBaseline = 'middle';
  x.fillText(ch, 32, 34);
  const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace; return t;
}

function disposeGroup(g) {
  for (const o of [...g.children]) {
    g.remove(o);
    o.traverse((n) => {
      if (n.material) { (n.material.map) && n.material.map.dispose(); n.material.dispose(); }
      if (n.geometry && n.userData.ownGeo) n.geometry.dispose();
    });
  }
}

const SURFACE = {
  carrara: { rough: 0.22, metal: 0.0 },
  walnut: { rough: 0.5, metal: 0.0 },
  obsidian: { rough: 0.16, metal: 0.25 },
  glacier: { rough: 0.12, metal: 0.0 },
};

function buildBoard(t) {
  disposeGroup(boardGroup);
  labels = [];
  const surf = SURFACE[t.id] || SURFACE.carrara;
  const sqGeo = new THREE.BoxGeometry(1, 0.2, 1);
  for (let sq = 0; sq < 64; sq++) {
    const light = (((sq & 7) + (sq >> 3)) & 1) === 1;
    const tex = makeTex(t.id, light ? t.l : t.d, light, 1000 + sq * 13);
    tex.offset.set(((sq * 37) % 10) / 10, ((sq * 53) % 10) / 10);
    const m = new THREE.MeshStandardMaterial({ map: tex, roughness: surf.rough, metalness: surf.metal });
    const mesh = new THREE.Mesh(sqGeo, m);
    mesh.position.set(sqX(sq), -0.1, sqZ(sq));
    mesh.receiveShadow = true;
    boardGroup.add(mesh);
  }
  const frameMat = new THREE.MeshStandardMaterial({ color: t.fo, roughness: 0.35, metalness: 0.55 });
  const slabMat = new THREE.MeshStandardMaterial({ color: t.fi, roughness: 0.6, metalness: 0.2 });
  const add = (geo, mat, x, y, z, shadow = true) => {
    const m = new THREE.Mesh(geo, mat);
    m.position.set(x, y, z); m.castShadow = shadow; m.receiveShadow = true; boardGroup.add(m); return m;
  };
  add(new THREE.BoxGeometry(9.2, 0.3, 0.55), frameMat, 0, -0.07, 4.275);
  add(new THREE.BoxGeometry(9.2, 0.3, 0.55), frameMat, 0, -0.07, -4.275);
  add(new THREE.BoxGeometry(0.55, 0.3, 8.0), frameMat, 4.275, -0.07, 0);
  add(new THREE.BoxGeometry(0.55, 0.3, 8.0), frameMat, -4.275, -0.07, 0);
  add(new THREE.BoxGeometry(9.7, 0.4, 9.7), slabMat, 0, -0.35, 0);
  const line = new THREE.MeshStandardMaterial({ color: t.ac, emissive: t.ac, emissiveIntensity: 0.9, roughness: 0.4 });
  add(new THREE.BoxGeometry(8.1, 0.03, 0.04), line, 0, 0.085, 4.02, false);
  add(new THREE.BoxGeometry(8.1, 0.03, 0.04), line, 0, 0.085, -4.02, false);
  add(new THREE.BoxGeometry(0.04, 0.03, 8.0), line, 4.02, 0.085, 0, false);
  add(new THREE.BoxGeometry(0.04, 0.03, 8.0), line, -4.02, 0.085, 0, false);
  const ground = new THREE.Mesh(new THREE.PlaneGeometry(40, 40), new THREE.ShadowMaterial({ opacity: 0.38 }));
  ground.rotation.x = -Math.PI / 2; ground.position.y = -0.56; ground.receiveShadow = true;
  boardGroup.add(ground);

  const files = 'abcdefgh';
  for (let i = 0; i < 8; i++) {
    for (const [ch, x, z] of [[files[i], i - 3.5, 4.3], [String(i + 1), -4.3, 3.5 - i]]) {
      const tx = labelTex(ch, t.ac);
      const p = new THREE.Mesh(new THREE.PlaneGeometry(0.34, 0.34), new THREE.MeshBasicMaterial({ map: tx, transparent: true, depthWrite: false }));
      p.rotation.x = -Math.PI / 2;
      p.position.set(x, 0.09, z);
      boardGroup.add(p);
      labels.push(p);
    }
  }
  applyLabelFlip();

  // piece materials
  matW = new THREE.MeshStandardMaterial({ color: t.wf, roughness: 0.3, metalness: 0.05 });
  matB = new THREE.MeshStandardMaterial({ color: new THREE.Color(t.bf).lerp(new THREE.Color(t.ac), 0.06), roughness: 0.26, metalness: 0.28 });
  matDark = new THREE.MeshStandardMaterial({ color: 0x15171c, roughness: 0.5 });
  for (let i = 0; i < 64; i++) { if (meshes[i]) { piecesGroup.remove(meshes[i]); meshes[i] = null; } }
}

function applyLabelFlip() {
  for (const p of labels) p.rotation.z = flipped ? Math.PI : 0;
}

// ---------------------------------------------------------------- pieces
function makePiece(code, sq) {
  const type = Math.abs(code), white = code > 0;
  const g = buildPiece(type, white ? matW : matB, matDark);
  if (type === 2) g.rotation.y = white ? PIECE_FACING.w : PIECE_FACING.b;
  g.position.set(sqX(sq), 0, sqZ(sq));
  g.userData = { sq, code };
  piecesGroup.add(g);
  return g;
}

function ease(t) { return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2; }

function startTween(obj, from, to, dur, hop, id) {
  tweens.push({ obj, from: from.clone(), to: to.clone(), t0: performance.now(), dur, hop, id, kind: 'move' });
  obj.position.copy(from);
}

function ghost(code, sq) {
  const type = Math.abs(code);
  const g = buildPiece(type, code > 0 ? matW : matB, matDark);
  if (type === 2) g.rotation.y = code > 0 ? PIECE_FACING.w : PIECE_FACING.b;
  g.position.set(sqX(sq), 0, sqZ(sq));
  piecesGroup.add(g);
  tweens.push({ obj: g, t0: performance.now(), dur: 320, kind: 'ghost' });
}

// ---------------------------------------------------------------- highlights
const hiMats = {};
function hiMat(color, opacity) {
  const k = color + opacity;
  return hiMats[k] || (hiMats[k] = new THREE.MeshBasicMaterial({
    color, transparent: true, opacity, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -2,
  }));
}
const planeGeo = new THREE.PlaneGeometry(1, 1);
const dotGeo = new THREE.CircleGeometry(0.17, 28);
const ringGeo = new THREE.RingGeometry(0.34, 0.44, 40);
const checkGeo = new THREE.CircleGeometry(0.62, 36);

function flat(geo, mat, sq, y) {
  const m = new THREE.Mesh(geo, mat);
  m.rotation.x = -Math.PI / 2;
  m.position.set(sqX(sq), y, sqZ(sq));
  hiGroup.add(m);
  return m;
}

function buildHighlights(s) {
  for (const o of [...hiGroup.children]) hiGroup.remove(o);
  checkMesh = null;
  const ac = theme.ac;
  if (s.lm) { flat(planeGeo, hiMat(ac, 0.28), s.lm[0], 0.012); flat(planeGeo, hiMat(ac, 0.42), s.lm[1], 0.012); }
  if (s.sel >= 0) flat(planeGeo, hiMat(ac, 0.62), s.sel, 0.016);
  for (const sq of s.tg) {
    if (s.b[sq] !== 0) flat(ringGeo, hiMat(ac, 0.95), sq, 0.02);
    else flat(dotGeo, hiMat(ac, 0.8), sq, 0.02);
  }
  if (s.chk >= 0) checkMesh = flat(checkGeo, new THREE.MeshBasicMaterial({ color: '#ff3b30', transparent: true, opacity: 0.8, depthWrite: false }), s.chk, 0.022);
  for (const a of s.ar) {
    const [from, to, color, alpha] = a;
    const p0 = new THREE.Vector3(sqX(from), 0.03, sqZ(from));
    const p1 = new THREE.Vector3(sqX(to), 0.03, sqZ(to));
    const len = p0.distanceTo(p1);
    const grp = new THREE.Group();
    grp.position.copy(p0);
    grp.lookAt(p1);
    const mat = new THREE.MeshBasicMaterial({ color, transparent: true, opacity: alpha, depthWrite: false });
    const head = 0.42;
    const shaft = new THREE.Mesh(new THREE.BoxGeometry(0.13, 0.02, Math.max(0.05, len - head)), mat);
    shaft.position.z = (len - head) / 2;
    const cone = new THREE.Mesh(new THREE.ConeGeometry(0.26, head, 20), mat);
    cone.rotation.x = Math.PI / 2;
    cone.scale.set(1, 1, 0.1);
    cone.position.z = len - head / 2;
    grp.add(shaft, cone);
    hiGroup.add(grp);
  }
}

// ---------------------------------------------------------------- camera
let yaw = 0, yawTarget = 0, pitch = 0.98, zoom = 1, radius = 12;
const lookAt = new THREE.Vector3(0, 0.15, 0);

function fitRadius() {
  const w = canvas.clientWidth || 1, h = canvas.clientHeight || 1;
  const aspect = w / h, vf = THREE.MathUtils.degToRad(camera.fov);
  const hf = 2 * Math.atan(Math.tan(vf / 2) * aspect);
  const rH = (9.7 / 2) / Math.tan(hf / 2) * 1.12;
  const needV = 9.7 * Math.sin(pitch) + 2.2 * Math.cos(pitch);
  const rV = (needV / 2) / Math.tan(vf / 2) * 1.05;
  return Math.max(rH, rV);
}

function updateCamera() {
  radius = fitRadius() * zoom;
  camera.position.set(
    lookAt.x + Math.sin(yaw) * Math.cos(pitch) * radius,
    lookAt.y + Math.sin(pitch) * radius,
    lookAt.z + Math.cos(yaw) * Math.cos(pitch) * radius,
  );
  camera.lookAt(lookAt);
}

function resize() {
  const w = canvas.clientWidth, h = canvas.clientHeight;
  if (!w || !h) return;
  renderer.setSize(w, h, false);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
  needsRender = true;
}
new ResizeObserver(resize).observe(canvas);
window.addEventListener('resize', resize);

// ---------------------------------------------------------------- input
const ray = new THREE.Raycaster();
const ndc = new THREE.Vector2();
const plane = new THREE.Plane(new THREE.Vector3(0, 1, 0), 0);
const pts = new Map();
let down = null, dragging = false, pinchD = 0;

function pick(cx, cy) {
  const r = canvas.getBoundingClientRect();
  ndc.set(((cx - r.left) / r.width) * 2 - 1, -((cy - r.top) / r.height) * 2 + 1);
  ray.setFromCamera(ndc, camera);
  const hits = ray.intersectObjects(piecesGroup.children, true);
  for (const h of hits) {
    let o = h.object;
    while (o && !(o.userData && o.userData.sq !== undefined)) o = o.parent;
    if (o && !o.userData.ghost) return o.userData.sq;
  }
  const p = new THREE.Vector3();
  if (!ray.ray.intersectPlane(plane, p)) return -1;
  const file = Math.floor(p.x + 4), rank = Math.floor(4 - p.z);
  if (file < 0 || file > 7 || rank < 0 || rank > 7) return -1;
  return rank * 8 + file;
}

canvas.addEventListener('pointerdown', (e) => {
  canvas.setPointerCapture(e.pointerId);
  pts.set(e.pointerId, { x: e.clientX, y: e.clientY });
  if (pts.size === 1) { down = { x: e.clientX, y: e.clientY, t: performance.now() }; dragging = false; }
  if (pts.size === 2) { const [a, b] = [...pts.values()]; pinchD = Math.hypot(a.x - b.x, a.y - b.y); dragging = true; }
});
canvas.addEventListener('pointermove', (e) => {
  const p = pts.get(e.pointerId);
  if (!p) return;
  const dx = e.clientX - p.x, dy = e.clientY - p.y;
  p.x = e.clientX; p.y = e.clientY;
  if (pts.size === 2) {
    const [a, b] = [...pts.values()];
    const d = Math.hypot(a.x - b.x, a.y - b.y);
    if (pinchD > 0) zoom = THREE.MathUtils.clamp(zoom * (pinchD / d), 0.6, 1.5);
    pinchD = d; needsRender = true; return;
  }
  if (down && !dragging && Math.hypot(e.clientX - down.x, e.clientY - down.y) > 10) dragging = true;
  if (dragging) {
    yaw -= dx * 0.008; yawTarget = yaw;
    pitch = THREE.MathUtils.clamp(pitch + dy * 0.005, 0.5, 1.42);
    needsRender = true;
  }
});
function up(e) {
  const had = pts.delete(e.pointerId);
  if (!had) return;
  if (pts.size === 0 && down && !dragging && performance.now() - down.t < 600) {
    const sq = pick(e.clientX, e.clientY);
    if (sq >= 0) bridge.onTap(sq);
  }
  if (pts.size === 0) { down = null; dragging = false; }
}
canvas.addEventListener('pointerup', up);
canvas.addEventListener('pointercancel', up);

// ---------------------------------------------------------------- state from Kotlin
function setState(s) {
  const tk = JSON.stringify(s.th);
  const newTheme = tk !== themeKey;
  if (newTheme) { theme = s.th; themeKey = tk; }
  if (flipped === null) { yaw = yawTarget = s.flip ? Math.PI : 0; }
  if (flipped !== s.flip) { flipped = s.flip; yawTarget = flipped ? Math.PI : 0; }
  if (newTheme) buildBoard(theme);
  applyLabelFlip();

  for (let sq = 0; sq < 64; sq++) {
    const code = s.b[sq];
    const cur = meshes[sq];
    if (cur && cur.userData.code === code) continue;
    if (cur) { piecesGroup.remove(cur); meshes[sq] = null; }
    if (code !== 0) meshes[sq] = makePiece(code, sq);
  }

  const an = s.an;
  if (an && an.id !== lastAnimId) {
    lastAnimId = an.id;
    const m = meshes[an.to];
    if (an.cap !== 0) ghost(an.cap, an.to);
    if (m) {
      const from = new THREE.Vector3(sqX(an.from), 0, sqZ(an.from));
      const to = new THREE.Vector3(sqX(an.to), 0, sqZ(an.to));
      startTween(m, from, to, Math.abs(an.piece) === 2 ? 380 : 300, Math.abs(an.piece) === 2 ? 0.9 : 0.28, an.id);
    } else bridge.animDone(an.id);
  }
  buildHighlights(s);
  needsRender = true;
}

window.B3D = {
  setState,
  resetView() { zoom = 1; pitch = 0.98; yawTarget = flipped ? Math.PI : 0; needsRender = true; },
};

// ---------------------------------------------------------------- loop
function frame(now) {
  requestAnimationFrame(frame);
  let active = false;
  for (let i = tweens.length - 1; i >= 0; i--) {
    const tw = tweens[i];
    const k = Math.min(1, (now - tw.t0) / tw.dur);
    if (tw.kind === 'move') {
      const e = ease(k);
      tw.obj.position.lerpVectors(tw.from, tw.to, e);
      tw.obj.position.y = Math.sin(Math.PI * e) * tw.hop;
    } else {
      const s = 1 - ease(k);
      tw.obj.scale.setScalar(Math.max(0.001, s));
      tw.obj.position.y = k * 0.25;
    }
    if (k >= 1) {
      tweens.splice(i, 1);
      if (tw.kind === 'move') { tw.obj.position.y = 0; bridge.animDone(tw.id); }
      else piecesGroup.remove(tw.obj);
    } else active = true;
  }
  if (Math.abs(yawTarget - yaw) > 0.001) { yaw += (yawTarget - yaw) * 0.14; active = true; }
  if (checkMesh) {
    checkMesh.material.opacity = 0.35 + 0.45 * (0.5 + 0.5 * Math.sin(now / 260));
    active = true;
  }
  if (active || needsRender) {
    updateCamera();
    renderer.render(scene, camera);
    needsRender = false;
  }
}
resize();
requestAnimationFrame(frame);
bridge.ready();

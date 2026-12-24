import * as THREE from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';

const CONFIG = Object.freeze({
  // Mobile-first profile: 3x3 chunks and a limited number of high-cost decorations.
  chunkSize: 32, viewRadius: 1, grassTextureSize: 1024, grassRepeat: 2,
  grassClumps: 112, stones: 5, pebbles: 12, bushes: 4, flowers: 5,
  spawnChance: 0.3, spawnMinRadius: 3.2, spawnMaxRadius: 4.7,
  moveSpeed: 6.5, cameraHeight: 25, minCameraHeight: 17,
  maxCameraHeight: 40, maxPixelRatio: 1.25,
});

const ui = {
  canvas: document.querySelector('#game-canvas'),
  loading: document.querySelector('#loading'),
  error: document.querySelector('#error-panel'),
  errorMessage: document.querySelector('#error-message'),
  chunkCount: document.querySelector('#chunk-count'),
  zoneCount: document.querySelector('#zone-count'),
  coordX: document.querySelector('#coord-x'),
  coordZ: document.querySelector('#coord-z'),
  joystick: document.querySelector('#joystick'),
  knob: document.querySelector('#joystick-knob'),
  zoneToggle: document.querySelector('#zone-toggle'),
  centerButton: document.querySelector('#center-button'),
  zoomValue: document.querySelector('#zoom-value'),
};

function mulberry32(seed) {
  return () => {
    let t = (seed += 0x6d2b79f5);
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function chunkSeed(x, z) {
  let h = Math.imul(x | 0, 0x45d9f3b) ^ Math.imul(z | 0, 0x119de1f3);
  h = Math.imul(h ^ (h >>> 16), 0x45d9f3b);
  return (h ^ (h >>> 16)) >>> 0;
}

function choose(random, values) {
  return values[Math.floor(random() * values.length)];
}

function drawWrapped(ctx, size, x, y, radius, draw) {
  const offsetsX = [0, ...(x < radius ? [size] : []), ...(x > size - radius ? [-size] : [])];
  const offsetsY = [0, ...(y < radius ? [size] : []), ...(y > size - radius ? [-size] : [])];
  for (const dx of offsetsX) for (const dy of offsetsY) {
    ctx.save(); ctx.translate(dx, dy); draw(); ctx.restore();
  }
}

function makeGrassTexture(renderer) {
  const size = CONFIG.grassTextureSize;
  const canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d', { alpha: false });
  if (!ctx) throw new Error('Canvas 2D tidak tersedia untuk tekstur rumput.');
  const random = mulberry32(0x51a7b00b);
  ctx.fillStyle = '#527d42';
  ctx.fillRect(0, 0, size, size);
  const palette = ['#a6c879', '#8ab465', '#719d50', '#4e7a3f', '#3c6938', '#b5cd82', '#6b9149'];
  for (let i = 0; i < 175; i += 1) {
    const x = random() * size;
    const y = random() * size;
    const radius = 20 + random() * 84;
    const light = random() > 0.47;
    drawWrapped(ctx, size, x, y, radius, () => {
      const gradient = ctx.createRadialGradient(x, y, 0, x, y, radius);
      gradient.addColorStop(0, light ? 'rgba(174,205,111,.19)' : 'rgba(28,67,34,.19)');
      gradient.addColorStop(1, 'rgba(54,103,54,0)');
      ctx.fillStyle = gradient;
      ctx.fillRect(x - radius, y - radius, radius * 2, radius * 2);
    });
  }
  for (let i = 0; i < 18500; i += 1) {
    const alpha = 0.13 + random() * 0.2;
    const color = choose(random, palette);
    const x = random() * size;
    const y = random() * size;
    const dot = 0.35 + random() * 1.05;
    drawWrapped(ctx, size, x, y, 2, () => { ctx.globalAlpha = alpha; ctx.fillStyle = color; ctx.fillRect(x, y, dot, dot); });
  }
  ctx.globalAlpha = 1;
  for (let i = 0; i < 3600; i += 1) {
    const x = random() * size;
    const y = random() * size;
    const length = 3 + random() * 11;
    const angle = -Math.PI / 2 + (random() - 0.5) * 1.35;
    const color = choose(random, palette);
    const alpha = 0.2 + random() * 0.32;
    const lineWidth = 0.6 + random();
    drawWrapped(ctx, size, x, y, 14, () => {
      ctx.beginPath(); ctx.moveTo(x, y);
      ctx.quadraticCurveTo(x + Math.cos(angle + 0.42) * length * 0.5, y + Math.sin(angle + 0.42) * length * 0.5, x + Math.cos(angle) * length, y + Math.sin(angle) * length);
      ctx.strokeStyle = color; ctx.globalAlpha = alpha; ctx.lineWidth = lineWidth; ctx.lineCap = 'round'; ctx.stroke();
    });
  }
  ctx.globalAlpha = 1;
  const texture = new THREE.CanvasTexture(canvas);
  texture.wrapS = THREE.RepeatWrapping;
  texture.wrapT = THREE.RepeatWrapping;
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.repeat.set(CONFIG.grassRepeat, CONFIG.grassRepeat);
  texture.anisotropy = Math.min(renderer.capabilities.getMaxAnisotropy(), 8);
  texture.minFilter = THREE.LinearMipmapLinearFilter;
  texture.magFilter = THREE.LinearFilter;
  texture.generateMipmaps = true;
  return texture;
}

function makeGrassGeometry() {
  const positions = [];
  const indices = [];
  for (let blade = 0; blade < 6; blade += 1) {
    const angle = (blade / 6) * Math.PI * 2 + (blade % 2) * 0.24;
    const dx = Math.cos(angle);
    const dz = Math.sin(angle);
    const sx = -dz;
    const sz = dx;
    const height = 0.2 + (blade % 3) * 0.045;
    const bend = 0.07 + (blade % 2) * 0.035;
    const base = positions.length / 3;
    for (let segment = 0; segment <= 3; segment += 1) {
      const t = segment / 3;
      const width = 0.047 * (1 - t) + 0.0015;
      const cx = dx * bend * t * t;
      const cz = dz * bend * t * t;
      positions.push(cx - sx * width, 0.012 + height * t, cz - sz * width, cx + sx * width, 0.012 + height * t, cz + sz * width);
      if (segment < 3) {
        const a = base + segment * 2;
        indices.push(a, a + 1, a + 2, a + 1, a + 3, a + 2);
      }
    }
  }
  const geometry = new THREE.BufferGeometry();
  geometry.setAttribute('position', new THREE.Float32BufferAttribute(positions, 3));
  geometry.setIndex(indices);
  geometry.computeVertexNormals();
  return geometry;
}

function makeBushGeometry() {
  const lobes = [
    [0, 0.3, 0, 0.32], [-0.25, 0.22, 0.05, 0.24], [0.23, 0.23, 0.03, 0.25],
    [0.02, 0.22, -0.23, 0.25], [0.02, 0.25, 0.23, 0.23], [-0.12, 0.42, -0.08, 0.21], [0.15, 0.4, 0.1, 0.22],
  ];
  const parts = lobes.map(([x, y, z, radius]) => {
    const geometry = new THREE.IcosahedronGeometry(radius, 1);
    geometry.translate(x, y, z);
    return geometry;
  });
  const merged = mergeGeometries(parts, false);
  parts.forEach((geometry) => geometry.dispose());
  if (!merged) throw new Error('Geometri semak gagal digabungkan.');
  merged.computeVertexNormals();
  return merged;
}

function isFarFromZones(x, z, zones, margin = 0.15) {
  return zones.every((zone) => Math.hypot(x - zone.x, z - zone.z) > zone.radius * 0.78 + margin);
}

function randomPoint(random, half = CONFIG.chunkSize / 2 - 1.25) {
  return { x: (random() * 2 - 1) * half, z: (random() * 2 - 1) * half };
}

function createChunkData(cx, cz) {
  const random = mulberry32(chunkSeed(cx, cz));
  const spawnZones = [];
  if ((cx !== 0 || cz !== 0) && random() < CONFIG.spawnChance) {
    const point = randomPoint(random, CONFIG.chunkSize / 2 - 8.5);
    const kind = choose(random, ['verdant', 'toxic', 'charged']);
    const settings = {
      verdant: { color: 0xa5e86b, allowedSlimeTypes: ['green', 'yellow'], maxAlive: 5, respawnSeconds: [7, 11] },
      toxic: { color: 0xbe83ef, allowedSlimeTypes: ['purple', 'red'], maxAlive: 4, respawnSeconds: [9, 13] },
      charged: { color: 0x73d9f7, allowedSlimeTypes: ['blue', 'electric'], maxAlive: 4, respawnSeconds: [8, 12] },
    }[kind];
    spawnZones.push({ ...point, kind, radius: CONFIG.spawnMinRadius + random() * (CONFIG.spawnMaxRadius - CONFIG.spawnMinRadius), ...settings });
  }
  const makeItems = (count, create) => {
    const items = [];
    for (let i = 0; i < count; i += 1) {
      let point = randomPoint(random);
      for (let attempt = 0; attempt < 14; attempt += 1) {
        point = randomPoint(random);
        if (isFarFromZones(point.x, point.z, spawnZones, 0.35)) break;
      }
      if (isFarFromZones(point.x, point.z, spawnZones)) items.push(create(point, random));
    }
    return items;
  };
  return {
    cx, cz, spawnZones,
    grass: makeItems(CONFIG.grassClumps, (p, r) => ({ ...p, rot: r() * Math.PI * 2, scale: 0.58 + r() * 0.86, color: choose(r, [0x8fbd63, 0x78a954, 0xa4c975, 0x668f49, 0xb0ce7d]) })),
    stones: makeItems(CONFIG.stones, (p, r) => ({ ...p, rot: r() * Math.PI * 2, sx: 0.72 + r() * 1.05, sy: 0.58 + r() * 0.72, sz: 0.7 + r() * 1.02, color: choose(r, [0x89917d, 0x717f70, 0xa5a18b, 0x667667]) })),
    pebbles: makeItems(CONFIG.pebbles, (p, r) => ({ ...p, rot: r() * Math.PI * 2, sx: 0.55 + r() * 1.25, sy: 0.42 + r() * 0.55, sz: 0.55 + r() * 1.15, color: choose(r, [0xa1a18f, 0x78816e, 0x969883, 0x697a68]) })),
    bushes: makeItems(CONFIG.bushes, (p, r) => ({ ...p, rot: r() * Math.PI * 2, scale: 0.72 + r() * 0.75, color: choose(r, [0x427b3c, 0x528b43, 0x376d37, 0x67964a]) })),
    flowers: makeItems(CONFIG.flowers, (p, r) => ({ ...p, rot: r() * Math.PI * 2, scale: 0.65 + r() * 0.7, color: choose(r, [0xf0df9a, 0xe6b8a8, 0xd7e7b1, 0xf1eef0]) })),
  };
}

function addBatch(group, geometry, material, items, transform, shadow = {}) {
  if (!items.length) return null;
  const batch = new THREE.InstancedMesh(geometry, material, items.length);
  const dummy = new THREE.Object3D();
  const color = new THREE.Color();
  items.forEach((item, index) => {
    transform(dummy, item);
    dummy.updateMatrix();
    batch.setMatrixAt(index, dummy.matrix);
    color.set(item.color);
    batch.setColorAt(index, color);
  });
  batch.instanceMatrix.needsUpdate = true;
  if (batch.instanceColor) batch.instanceColor.needsUpdate = true;
  // Thin decorative grass and pebbles do not cast shadows: this cuts mobile shadow work.
  batch.castShadow = false;
  batch.receiveShadow = false;
  group.add(batch);
  return batch;
}

class InfiniteWorld {
  constructor(scene, renderer) {
    this.scene = scene;
    this.renderer = renderer;
    this.active = new Map();
    this.centerX = Number.NaN;
    this.centerZ = Number.NaN;
    this.originX = 0;
    this.originZ = 0;
    this.zonesVisible = true;
    this.grassTexture = makeGrassTexture(renderer);
    this.groundGeometry = new THREE.PlaneGeometry(CONFIG.chunkSize, CONFIG.chunkSize);
    this.groundGeometry.rotateX(-Math.PI / 2);
    this.groundMaterial = new THREE.MeshStandardMaterial({ map: this.grassTexture, roughness: 1 });
    this.grassGeometry = makeGrassGeometry();
    this.grassMaterial = new THREE.MeshStandardMaterial({ color: 0xffffff, side: THREE.DoubleSide, roughness: 1 });
    this.stoneGeometry = new THREE.IcosahedronGeometry(0.22, 0);
    this.stoneMaterial = new THREE.MeshStandardMaterial({ roughness: 1 });
    this.pebbleGeometry = new THREE.DodecahedronGeometry(0.075, 0);
    this.pebbleMaterial = new THREE.MeshStandardMaterial({ roughness: 1 });
    this.bushGeometry = makeBushGeometry();
    this.bushMaterial = new THREE.MeshStandardMaterial({ roughness: 1 });
    this.flowerGeometry = new THREE.SphereGeometry(0.038, 7, 5);
    this.flowerMaterial = new THREE.MeshStandardMaterial({ roughness: 0.9 });
  }

  sync(worldX, worldZ) {
    const cx = Math.floor((worldX + CONFIG.chunkSize / 2) / CONFIG.chunkSize);
    const cz = Math.floor((worldZ + CONFIG.chunkSize / 2) / CONFIG.chunkSize);
    if (cx === this.centerX && cz === this.centerZ) return;

    // Rebase existing chunk groups instead of destroying/rebuilding all 25 chunks.
    // This keeps terrain stable and avoids a large CPU spike at chunk boundaries.
    const nextOriginX = cx * CONFIG.chunkSize;
    const nextOriginZ = cz * CONFIG.chunkSize;
    const shiftX = nextOriginX - this.originX;
    const shiftZ = nextOriginZ - this.originZ;
    this.centerX = cx;
    this.centerZ = cz;
    this.originX = nextOriginX;
    this.originZ = nextOriginZ;

    if (shiftX !== 0 || shiftZ !== 0) {
      for (const chunk of this.active.values()) {
        chunk.group.position.x -= shiftX;
        chunk.group.position.z -= shiftZ;
      }
    }

    const required = new Set();
    for (let dz = -CONFIG.viewRadius; dz <= CONFIG.viewRadius; dz += 1) {
      for (let dx = -CONFIG.viewRadius; dx <= CONFIG.viewRadius; dx += 1) {
        const chunkX = cx + dx;
        const chunkZ = cz + dz;
        const key = `${chunkX},${chunkZ}`;
        required.add(key);
        if (!this.active.has(key)) this.active.set(key, this.createChunk(chunkX, chunkZ));
      }
    }

    for (const [key, chunk] of this.active.entries()) {
      if (!required.has(key)) {
        this.disposeChunk(chunk);
        this.active.delete(key);
      }
    }
  }

  createChunk(cx, cz) {
    const data = createChunkData(cx, cz);
    const group = new THREE.Group();
    const localX = cx * CONFIG.chunkSize - this.originX;
    const localZ = cz * CONFIG.chunkSize - this.originZ;
    const ground = new THREE.Mesh(this.groundGeometry, this.groundMaterial);
    ground.position.set(localX, 0, localZ);
    ground.receiveShadow = false;
    group.add(ground);
    const offset = (item) => ({ x: localX + item.x, z: localZ + item.z });
    addBatch(group, this.grassGeometry, this.grassMaterial, data.grass, (obj, item) => {
      const p = offset(item); obj.position.set(p.x, 0, p.z); obj.rotation.y = item.rot; obj.scale.setScalar(item.scale);
    });
    addBatch(group, this.stoneGeometry, this.stoneMaterial, data.stones, (obj, item) => {
      const p = offset(item); obj.position.set(p.x, item.sy * 0.22, p.z); obj.rotation.y = item.rot; obj.scale.set(item.sx, item.sy, item.sz);
    }, { castShadow: true, receiveShadow: true });
    addBatch(group, this.pebbleGeometry, this.pebbleMaterial, data.pebbles, (obj, item) => {
      const p = offset(item); obj.position.set(p.x, item.sy * 0.075, p.z); obj.rotation.y = item.rot; obj.scale.set(item.sx, item.sy, item.sz);
    });
    addBatch(group, this.bushGeometry, this.bushMaterial, data.bushes, (obj, item) => {
      const p = offset(item); obj.position.set(p.x, 0.22 * item.scale, p.z); obj.rotation.y = item.rot; obj.scale.set(item.scale * 1.25, item.scale * 0.8, item.scale);
    }, { castShadow: true, receiveShadow: true });
    addBatch(group, this.flowerGeometry, this.flowerMaterial, data.flowers, (obj, item) => {
      const p = offset(item); obj.position.set(p.x, 0.08, p.z); obj.rotation.y = item.rot; obj.scale.setScalar(item.scale);
    });
    for (const zone of data.spawnZones) this.addSpawnMarker(group, zone, localX + zone.x, localZ + zone.z);
    this.scene.add(group);
    return { group, data, cx, cz };
  }

  addSpawnMarker(group, zone, x, z) {
    const material = new THREE.MeshBasicMaterial({ color: zone.color, transparent: true, opacity: 0.13, depthWrite: false, side: THREE.DoubleSide });
    const disk = new THREE.Mesh(new THREE.CircleGeometry(zone.radius, 48), material);
    disk.rotation.x = -Math.PI / 2; disk.position.set(x, 0.035, z); disk.visible = this.zonesVisible; group.add(disk);
    const ring = new THREE.Mesh(new THREE.TorusGeometry(zone.radius, 0.045, 8, 56), new THREE.MeshBasicMaterial({ color: zone.color, transparent: true, opacity: 0.88 }));
    ring.rotation.x = Math.PI / 2; ring.position.set(x, 0.08, z); ring.visible = this.zonesVisible; group.add(ring);
    for (let i = 0; i < 3; i += 1) {
      const angle = i * Math.PI * 2 / 3;
      const crystal = new THREE.Mesh(new THREE.OctahedronGeometry(0.2, 0), new THREE.MeshStandardMaterial({ color: zone.color, emissive: zone.color, emissiveIntensity: 0.35, roughness: 0.38 }));
      crystal.position.set(x + Math.cos(angle) * zone.radius * 0.72, 0.22, z + Math.sin(angle) * zone.radius * 0.72);
      crystal.rotation.y = angle; crystal.castShadow = true; crystal.visible = this.zonesVisible; group.add(crystal);
    }
  }

  disposeChunk(chunk) {
    this.scene.remove(chunk.group);
    chunk.group.traverse((object) => {
      if (object.isMesh && object.geometry !== this.groundGeometry && object.geometry !== this.grassGeometry && object.geometry !== this.stoneGeometry && object.geometry !== this.pebbleGeometry && object.geometry !== this.bushGeometry && object.geometry !== this.flowerGeometry) object.geometry.dispose();
      if (object.isMesh && object.material !== this.groundMaterial && object.material !== this.grassMaterial && object.material !== this.stoneMaterial && object.material !== this.pebbleMaterial && object.material !== this.bushMaterial && object.material !== this.flowerMaterial) object.material.dispose();
    });
  }

  worldToLocal(x, z) { return { x: x - this.originX, z: z - this.originZ }; }
  get spawnZoneCount() { let count = 0; for (const c of this.active.values()) count += c.data.spawnZones.length; return count; }

  getActiveSpawnZones() {
    const zones = [];
    for (const chunk of this.active.values()) {
      chunk.data.spawnZones.forEach((zone, index) => zones.push({
        ...zone,
        id: `zone:${chunk.cx},${chunk.cz}:${index}`,
        worldX: chunk.cx * CONFIG.chunkSize + zone.x,
        worldZ: chunk.cz * CONFIG.chunkSize + zone.z,
      }));
    }
    return zones;
  }

  findSpawnPoint(random = Math.random, minDistance = 0, maxDistance = Infinity) {
    const candidates = this.getActiveSpawnZones().filter((zone) => {
      const distance = Math.hypot(zone.worldX, zone.worldZ);
      return distance >= minDistance && distance <= maxDistance;
    });
    if (!candidates.length) return null;
    const zone = candidates[Math.floor(THREE.MathUtils.clamp(random(), 0, 0.999999) * candidates.length)];
    const angle = random() * Math.PI * 2;
    const distance = zone.radius * (0.18 + random() * 0.5);
    return {
      x: zone.worldX + Math.cos(angle) * distance,
      z: zone.worldZ + Math.sin(angle) * distance,
      zoneId: zone.id,
      zoneKind: zone.kind,
      allowedSlimeTypes: [...zone.allowedSlimeTypes],
    };
  }

  setZonesVisible(visible) {
    this.zonesVisible = visible;
    for (const chunk of this.active.values()) chunk.group.children.forEach((object) => { if (object.geometry?.type === 'CircleGeometry' || object.geometry?.type === 'TorusGeometry' || object.geometry?.type === 'OctahedronGeometry') object.visible = visible; });
  }
  dispose() {
    for (const chunk of this.active.values()) this.disposeChunk(chunk);
    this.active.clear();
    for (const resource of [this.grassTexture, this.groundGeometry, this.groundMaterial, this.grassGeometry, this.grassMaterial, this.stoneGeometry, this.stoneMaterial, this.pebbleGeometry, this.pebbleMaterial, this.bushGeometry, this.bushMaterial, this.flowerGeometry, this.flowerMaterial]) resource.dispose();
  }
}

class ShadowPlayer {
  constructor(scene) {
    this.worldX = 0; this.worldZ = 0; this.walkTime = 0;
    this.walkBlend = 0; this.idlePhase = 0;
    this.group = new THREE.Group();
    this.group.scale.setScalar(1.12);
    scene.add(this.group);
    this.resources = { geometries: new Set(), materials: new Set() };

    const mat = (options) => {
      const value = new THREE.MeshStandardMaterial(options);
      this.resources.materials.add(value); return value;
    };
    const geo = (value) => { this.resources.geometries.add(value); return value; };
    const part = (parent, shape, material, position, scale = [1,1,1], rotation = [0,0,0]) => {
      const mesh = new THREE.Mesh(geo(shape), material);
      mesh.position.set(...position); mesh.scale.set(...scale); mesh.rotation.set(...rotation);
      mesh.castShadow = false; mesh.receiveShadow = false; parent.add(mesh); return mesh;
    };

    const shadowMaterial = new THREE.MeshBasicMaterial({
      color: 0x142219, transparent: true, opacity: 0.34, depthWrite: false,
    });
    this.resources.materials.add(shadowMaterial);
    this.contactShadow = new THREE.Mesh(geo(new THREE.CircleGeometry(0.78, 24)), shadowMaterial);
    this.contactShadow.rotation.x = -Math.PI / 2;
    this.contactShadow.position.y = 0.012;
    this.contactShadow.scale.set(1.05, 1.35, 1);
    this.group.add(this.contactShadow);

    const body = mat({ color: 0x101918, roughness: 0.96, emissive: 0x071617, emissiveIntensity: 0.42 });
    const hood = mat({ color: 0x080e12, roughness: 0.9, metalness: 0.04, emissive: 0x061014, emissiveIntensity: 0.35 });
    const armor = mat({ color: 0x1b2a29, roughness: 0.72, metalness: 0.16, emissive: 0x071c1d, emissiveIntensity: 0.22 });
    const trim = mat({ color: 0x397c7b, roughness: 0.48, metalness: 0.3, emissive: 0x15565c, emissiveIntensity: 0.6 });
    const cloth = mat({ color: 0x111b1d, roughness: 1, emissive: 0x071012, emissiveIntensity: 0.2 });
    const boots = mat({ color: 0x05090c, roughness: 0.88, metalness: 0.08 });
    const face = mat({ color: 0x020609, roughness: 0.8, emissive: 0x071f27, emissiveIntensity: 0.32 });
    const eyes = new THREE.MeshBasicMaterial({ color: 0x9af7ff, toneMapped: false });
    const eyeGlow = new THREE.MeshBasicMaterial({ color: 0x2dc8d9, transparent: true, opacity: 0.22, depthWrite: false });
    this.resources.materials.add(eyes, eyeGlow);

    // Readable top-down anatomy: head +Z, feet -Z, arms spread on X.
    this.bodyRoot = new THREE.Group();
    this.group.add(this.bodyRoot);

    // Flowing shadow cloak, torso, layered chest plate and arcane emblem.
    part(this.bodyRoot, new THREE.SphereGeometry(0.34,10,7), cloth, [0,0.12,-0.31], [0.88,0.42,1.48]);
    part(this.bodyRoot, new THREE.ConeGeometry(0.28,0.2,8), hood, [0,0.18,-0.62], [0.9,0.42,1.15], [Math.PI,0,0]);
    part(this.bodyRoot, new THREE.CapsuleGeometry(0.23,0.42,3,8), body, [0,0.25,-0.02], [1,0.9,1], [Math.PI/2,0,0]);
    part(this.bodyRoot, new THREE.SphereGeometry(0.25,10,7), armor, [0,0.34,0.02], [0.94,0.62,1.02]);
    part(this.bodyRoot, new THREE.TorusGeometry(0.205,0.018,4,18), trim, [0,0.36,-0.13], [1,1,1], [Math.PI/2,0,0]);
    part(this.bodyRoot, new THREE.OctahedronGeometry(0.075,0), trim, [0,0.52,0.04], [0.78,0.58,0.85]);

    // Hood, face mask and luminous eyes make the facing direction obvious.
    part(this.bodyRoot, new THREE.SphereGeometry(0.265,12,8), hood, [0,0.28,0.47], [1,0.75,1.08]);
    part(this.bodyRoot, new THREE.SphereGeometry(0.18,10,7), face, [0,0.445,0.585], [0.95,0.42,0.56]);
    part(this.bodyRoot, new THREE.ConeGeometry(0.12,0.21,7), hood, [0,0.34,0.69], [0.9,0.8,0.8], [Math.PI/2,0,0]);
    for (const side of [-1,1]) {
      part(this.bodyRoot, new THREE.SphereGeometry(0.035,8,6), eyeGlow, [side*0.078,0.49,0.68], [1.9,0.7,1.9]);
      part(this.bodyRoot, new THREE.SphereGeometry(0.026,8,6), eyes, [side*0.078,0.5,0.69], [1.1,0.8,1.7]);
      part(this.bodyRoot, new THREE.SphereGeometry(0.13,8,6), armor, [side*0.245,0.27,0.11], [0.9,0.58,1.08]);
    }

    // Articulated arms, wrists and hands.
    const armShape = new THREE.CapsuleGeometry(0.065,0.24,3,6);
    const handShape = new THREE.SphereGeometry(0.082,8,6);
    this.armPivots = [];
    for (const side of [-1,1]) {
      const pivot = new THREE.Group();
      pivot.position.set(side*0.27,0.23,0.08); this.bodyRoot.add(pivot);
      part(pivot, armShape, body, [side*0.135,0,0], [1,1,1], [0,0,side*Math.PI/2]);
      part(pivot, handShape, hood, [side*0.31,0,0.015], [0.95,0.9,1.05]);
      part(pivot, new THREE.TorusGeometry(0.07,0.012,4,10), trim, [side*0.22,0,0], [1,1,1], [Math.PI/2,0,0]);
      this.armPivots.push({ pivot, side });
    }

    // Two separated legs and boots are animated in opposite phases.
    const legShape = new THREE.CapsuleGeometry(0.068,0.23,3,6);
    const bootShape = new THREE.SphereGeometry(0.105,8,6);
    this.legPivots = [];
    for (const side of [-1,1]) {
      const pivot = new THREE.Group();
      pivot.position.set(side*0.125,0.14,-0.34); this.bodyRoot.add(pivot);
      part(pivot, legShape, body, [0,0,-0.15], [1,1,1], [Math.PI/2,0,0]);
      part(pivot, bootShape, boots, [0,0.005,-0.31], [0.88,0.82,1.22]);
      part(pivot, new THREE.BoxGeometry(0.13,0.035,0.045), trim, [0,0.06,-0.33]);
      this.legPivots.push({ pivot, side });
    }
    part(this.bodyRoot, new THREE.SphereGeometry(0.1,8,6), trim, [0,0.23,-0.2], [1.15,0.38,0.72]);
  }

  update(delta, axes) {
    const length = Math.hypot(axes.x, axes.z);
    const moving = length > 0.06;
    this.walkBlend += ((moving ? 1 : 0) - this.walkBlend) * Math.min(1, delta*8);
    if (moving) {
      const divisor = Math.max(1,length);
      this.worldX += (axes.x/divisor) * CONFIG.moveSpeed * delta;
      this.worldZ += (axes.z/divisor) * CONFIG.moveSpeed * delta;
      this.group.rotation.y = Math.atan2(axes.x,axes.z);
      this.walkTime += delta * (7 + Math.min(length,1)*3);
    }
    const gait = Math.sin(this.walkTime) * this.walkBlend;
    this.legPivots.forEach(({pivot,side}) => { pivot.rotation.y = gait*side*0.42; });
    this.armPivots.forEach(({pivot,side}) => { pivot.rotation.y = -gait*side*0.27; });
    this.idlePhase += delta;
    this.bodyRoot.position.y = 0.012 + Math.sin(this.idlePhase*2.2)*0.008 + Math.abs(gait)*0.018;
    this.contactShadow.material.opacity = 0.34 - Math.abs(gait)*0.035;
  }
  place(x,z) { this.group.position.set(x,0,z); }
  reset() { this.worldX=0; this.worldZ=0; }
  dispose() {
    for (const geometry of this.resources.geometries) geometry.dispose();
    for (const material of this.resources.materials) material.dispose();
    this.group.removeFromParent();
  }
}

let renderer, scene, camera, world, player, clock, resizeObserver;
let viewHeight = CONFIG.cameraHeight;
const keys = new Set();
const joystickState = { pointerId: null, x: 0, z: 0, max: 31 };

function setupLights() {
  scene.add(new THREE.HemisphereLight(0xe4f4d6, 0x40583b, 1.5));
  scene.add(new THREE.AmbientLight(0xffffff, 0.32));
  const sun = new THREE.DirectionalLight(0xfff4d9, 2.0);
  sun.position.set(-18, 32, 16); sun.castShadow = false;
  scene.add(sun, sun.target);
}

function resize() {
  if (!renderer || !camera) return;
  const width = Math.max(1, ui.canvas.clientWidth), height = Math.max(1, ui.canvas.clientHeight), aspect = width / height;
  renderer.setSize(width, height, false);
  camera.left = -viewHeight * aspect / 2; camera.right = viewHeight * aspect / 2;
  camera.top = viewHeight / 2; camera.bottom = -viewHeight / 2; camera.updateProjectionMatrix();
}

function updateHud(local) {
  ui.coordX.textContent = `X ${player.worldX.toFixed(1)}`;
  ui.coordZ.textContent = `Z ${player.worldZ.toFixed(1)}`;
  ui.chunkCount.textContent = String(world.active.size);
  ui.zoneCount.textContent = String(world.spawnZoneCount);
  ui.zoomValue.textContent = `ZOOM ${Math.round((CONFIG.cameraHeight / viewHeight) * 100)}%`;
}

function keyboardAxes() {
  const left = keys.has('a') || keys.has('arrowleft'), right = keys.has('d') || keys.has('arrowright');
  const up = keys.has('w') || keys.has('arrowup'), down = keys.has('s') || keys.has('arrowdown');
  return { x: Number(right) - Number(left), z: Number(down) - Number(up) };
}
function movementAxes() {
  const keyboard = keyboardAxes();
  return Math.abs(joystickState.x) > 0.04 || Math.abs(joystickState.z) > 0.04 ? { x: joystickState.x, z: joystickState.z } : keyboard;
}
function updateCamera(local) {
  camera.position.set(local.x, 58, local.z + 14.5);
  camera.lookAt(local.x, 0, local.z);
}
function showError(error) {
  console.error(error);
  ui.errorMessage.textContent = error?.message || 'Periksa koneksi internet dan muat ulang halaman.';
  ui.error.hidden = false; ui.loading.classList.add('hidden');
}

function setupControls() {
  window.addEventListener('keydown', (event) => {
    const key = event.key.toLowerCase();
    if (['w', 'a', 's', 'd', 'arrowup', 'arrowdown', 'arrowleft', 'arrowright', ' '].includes(key)) event.preventDefault();
    keys.add(key);
  }, { passive: false });
  window.addEventListener('keyup', (event) => keys.delete(event.key.toLowerCase()));
  window.addEventListener('blur', () => keys.clear());
  ui.canvas.addEventListener('wheel', (event) => {
    event.preventDefault(); viewHeight = THREE.MathUtils.clamp(viewHeight + Math.sign(event.deltaY) * 1.8, CONFIG.minCameraHeight, CONFIG.maxCameraHeight); resize();
  }, { passive: false });
  ui.joystick.addEventListener('pointerdown', (event) => {
    if (joystickState.pointerId !== null) return;
    joystickState.pointerId = event.pointerId; ui.joystick.setPointerCapture?.(event.pointerId); moveJoystick(event);
  });
  window.addEventListener('pointermove', (event) => { if (event.pointerId === joystickState.pointerId) { event.preventDefault(); moveJoystick(event); } }, { passive: false });
  const release = (event) => {
    if (event.pointerId !== joystickState.pointerId) return;
    joystickState.pointerId = null; joystickState.x = 0; joystickState.z = 0; ui.knob.style.transform = 'translate(0,0)';
  };
  window.addEventListener('pointerup', release); window.addEventListener('pointercancel', release);
  ui.zoneToggle.addEventListener('click', () => {
    const visible = ui.zoneToggle.getAttribute('aria-pressed') !== 'true';
    world.setZonesVisible(visible); ui.zoneToggle.setAttribute('aria-pressed', String(visible));
    ui.zoneToggle.querySelector('span').textContent = visible ? 'ZONA ON' : 'ZONA OFF';
  });
  ui.centerButton.addEventListener('click', () => { player.reset(); world.sync(0, 0); const local = world.worldToLocal(0, 0); player.place(local.x, local.z); updateCamera(local); });
  resizeObserver = new ResizeObserver(resize); resizeObserver.observe(ui.canvas);
  window.addEventListener('orientationchange', resize);
}
function moveJoystick(event) {
  const rect = ui.joystick.getBoundingClientRect();
  let dx = event.clientX - (rect.left + rect.width / 2), dy = event.clientY - (rect.top + rect.height / 2);
  const length = Math.hypot(dx, dy);
  if (length > joystickState.max) { const factor = joystickState.max / length; dx *= factor; dy *= factor; }
  joystickState.x = dx / joystickState.max; joystickState.z = dy / joystickState.max;
  ui.knob.style.transform = `translate(${dx}px, ${dy}px)`;
}

function animate() {
  requestAnimationFrame(animate);
  const delta = Math.min(clock.getDelta(), 0.05);
  player.update(delta, movementAxes());
  world.sync(player.worldX, player.worldZ);
  const local = world.worldToLocal(player.worldX, player.worldZ);
  player.place(local.x, local.z); updateCamera(local); updateHud(local);
  renderer.render(scene, camera);
}

function boot() {
  try {
    scene = new THREE.Scene(); scene.background = new THREE.Color(0x789765); scene.fog = new THREE.Fog(0x789765, 55, 105);
    renderer = new THREE.WebGLRenderer({ antialias: false, alpha: false, powerPreference: 'high-performance' });
    const isTouchDevice = window.matchMedia('(pointer: coarse)').matches;
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, isTouchDevice ? 1.15 : CONFIG.maxPixelRatio));
    renderer.setSize(ui.canvas.clientWidth, ui.canvas.clientHeight, false);
    renderer.outputColorSpace = THREE.SRGBColorSpace; renderer.toneMapping = THREE.ACESFilmicToneMapping; renderer.toneMappingExposure = 1.08;
    renderer.shadowMap.enabled = false;
    ui.canvas.appendChild(renderer.domElement);
    camera = new THREE.OrthographicCamera(-10, 10, 10, -10, 0.1, 220);
    setupLights(); world = new InfiniteWorld(scene, renderer); player = new ShadowPlayer(scene); clock = new THREE.Clock();
    world.sync(0, 0); const local = world.worldToLocal(0, 0); player.place(local.x, local.z); resize(); updateCamera(local);
    setupControls(); ui.loading.classList.add('hidden'); animate();
    window.addEventListener('beforeunload', () => { resizeObserver?.disconnect(); player?.dispose(); world?.dispose(); renderer?.dispose(); });
  } catch (error) { showError(error); }
}
boot();

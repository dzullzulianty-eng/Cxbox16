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
  nosButton: document.querySelector('#nos-button'),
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

class AircraftPlayer {
  constructor(scene) {
    this.worldX = 0;
    this.worldZ = 0;
    this.heading = 0;
    this.idlePhase = 0;
    this.velocity = new THREE.Vector2();
    this.group = new THREE.Group();
    scene.add(this.group);
    this.resources = { geometries: new Set(), materials: new Set(), textures: new Set() };

    // Contact shadow: one small translucent disc, no real-time shadow map.
    const shadowGeometry = new THREE.CircleGeometry(0.84, 24);
    const shadowMaterial = new THREE.MeshBasicMaterial({
      color: 0x10233a, transparent: true, opacity: 0.2, depthWrite: false,
    });
    this.resources.geometries.add(shadowGeometry);
    this.resources.materials.add(shadowMaterial);
    this.contactShadow = new THREE.Mesh(shadowGeometry, shadowMaterial);
    this.contactShadow.rotation.x = -Math.PI / 2;
    this.contactShadow.position.y = 0.018;
    this.contactShadow.scale.set(0.9, 1.25, 1);
    this.group.add(this.contactShadow);

    // Clean transparent aircraft image lies flat on the X/Z ground plane.
    const texture = new THREE.TextureLoader().load('./assets/plane-player.webp');
    texture.colorSpace = THREE.SRGBColorSpace;
    texture.magFilter = THREE.LinearFilter;
    texture.minFilter = THREE.LinearMipmapLinearFilter;
    texture.generateMipmaps = true;
    texture.anisotropy = 1;
    this.resources.textures.add(texture);

    const geometry = new THREE.PlaneGeometry(2.55, 3.13);
    geometry.rotateX(-Math.PI / 2);
    this.resources.geometries.add(geometry);
    const material = new THREE.MeshBasicMaterial({
      map: texture, transparent: true, alphaTest: 0.035,
      depthWrite: false, side: THREE.DoubleSide, toneMapped: false,
    });
    this.resources.materials.add(material);
    this.aircraft = new THREE.Mesh(geometry, material);
    this.aircraft.position.y = 0.42;
    this.aircraft.renderOrder = 2;
    this.group.add(this.aircraft);

    // Three lightweight procedural blue exhaust trails; they grow when NOS is held.
    const flameCanvas = document.createElement('canvas');
    flameCanvas.width = 64;
    flameCanvas.height = 160;
    const ctx = flameCanvas.getContext('2d');
    if (!ctx) throw new Error('Canvas 2D tidak tersedia untuk efek mesin pesawat.');
    const flameGradient = ctx.createLinearGradient(0, 0, 0, 160);
    flameGradient.addColorStop(0, 'rgba(15,150,255,0)');
    flameGradient.addColorStop(0.24, 'rgba(20,165,255,0.18)');
    flameGradient.addColorStop(0.62, 'rgba(42,205,255,0.72)');
    flameGradient.addColorStop(0.88, 'rgba(180,250,255,0.96)');
    flameGradient.addColorStop(1, 'rgba(255,255,255,0.98)');
    ctx.fillStyle = flameGradient;
    ctx.beginPath();
    ctx.moveTo(32, 0);
    ctx.quadraticCurveTo(12, 52, 22, 108);
    ctx.quadraticCurveTo(27, 142, 32, 160);
    ctx.quadraticCurveTo(37, 142, 42, 108);
    ctx.quadraticCurveTo(52, 52, 32, 0);
    ctx.closePath();
    ctx.fill();
    const flameTexture = new THREE.CanvasTexture(flameCanvas);
    flameTexture.colorSpace = THREE.SRGBColorSpace;
    this.resources.textures.add(flameTexture);
    const flameGeometry = new THREE.PlaneGeometry(0.2, 0.82);
    flameGeometry.rotateX(Math.PI / 2);
    this.resources.geometries.add(flameGeometry);
    const flameMaterial = new THREE.MeshBasicMaterial({
      map: flameTexture, transparent: true, opacity: 0.22,
      depthWrite: false, side: THREE.DoubleSide,
      blending: THREE.AdditiveBlending, toneMapped: false,
    });
    this.resources.materials.add(flameMaterial);
    this.thrusterMeshes = [-0.61, 0, 0.61].map((offset, index) => {
      const mesh = new THREE.Mesh(flameGeometry, flameMaterial);
      mesh.position.set(offset, 0.435, 1.58);
      mesh.scale.z = 0.46;
      mesh.renderOrder = 1;
      mesh.userData.phase = index * 1.7;
      this.group.add(mesh);
      return mesh;
    });
  }

  update(delta, axes, boosting = false) {
    const inputLength = Math.hypot(axes.x, axes.z);
    const hasInput = inputLength > 0.06;
    const useNos = Boolean(boosting && hasInput);
    const inputScale = hasInput ? Math.min(1, inputLength) / inputLength : 0;
    const maxSpeed = CONFIG.moveSpeed * (useNos ? 1.85 : 1);
    const targetX = axes.x * inputScale * maxSpeed;
    const targetZ = axes.z * inputScale * maxSpeed;

    // Smooth acceleration and braking replace instant starts/stops.
    const responseRate = hasInput ? (useNos ? 12.5 : 8.5) : 7.5;
    const response = 1 - Math.exp(-responseRate * delta);
    this.velocity.x += (targetX - this.velocity.x) * response;
    this.velocity.y += (targetZ - this.velocity.y) * response;
    const speed = this.velocity.length();
    const moving = speed > 0.12;
    if (moving) {
      this.worldX += this.velocity.x * delta;
      this.worldZ += this.velocity.y * delta;
      const targetHeading = Math.atan2(-this.velocity.x, -this.velocity.y);
      const angleDifference = Math.atan2(
        Math.sin(targetHeading - this.heading),
        Math.cos(targetHeading - this.heading),
      );
      this.heading += angleDifference * (1 - Math.exp(-delta * 10.5));
      this.group.rotation.y = this.heading;
    }

    this.idlePhase += delta;
    const pulse = Math.sin(this.idlePhase * (useNos ? 24 : 10));
    this.aircraft.position.y = 0.42 + Math.sin(this.idlePhase * 3.2) * 0.008;
    this.contactShadow.material.opacity = 0.2 + Math.min(speed / maxSpeed, 1) * 0.035;

    const flameStrength = useNos ? 1 : moving ? 0.62 : 0.16;
    this.thrusterMeshes.forEach((mesh) => {
      mesh.visible = true;
      mesh.scale.z = (useNos ? 1.42 : moving ? 0.82 : 0.34) * (1 + pulse * (useNos ? 0.09 : 0.035));
    });
    this.thrusterMeshes[0].material.opacity = 0.16 + flameStrength * 0.66;
    this.aircraft.scale.set(1 + (useNos ? 0.012 : 0), 1, 1 + (useNos ? 0.018 : 0));
    this.isBoosting = useNos;
  }

  place(x, z) { this.group.position.set(x, 0, z); }
  reset() {
    this.worldX = 0;
    this.worldZ = 0;
    this.heading = 0;
    this.velocity.set(0, 0);
    this.group.rotation.y = 0;
  }

  dispose() {
    for (const geometry of this.resources.geometries) geometry.dispose();
    for (const material of this.resources.materials) material.dispose();
    for (const texture of this.resources.textures) texture.dispose();
    this.group.removeFromParent();
  }
}
let renderer, scene, camera, world, player, clock, resizeObserver;
let viewHeight = CONFIG.cameraHeight;
const keys = new Set();
const joystickState = { pointerId: null, x: 0, z: 0, max: 31 };
const nosState = { pointerId: null, active: false };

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
function isNosActive() { return nosState.active || keys.has('shift'); }
function setNosActive(active) {
  nosState.active = active;
  ui.nosButton.setAttribute('aria-pressed', String(active));
  ui.nosButton.querySelector('span').textContent = active ? 'NOS AKTIF' : 'NOS BOOST';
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
  window.addEventListener('blur', () => { keys.clear(); nosState.pointerId = null; setNosActive(false); });
  ui.nosButton.addEventListener('pointerdown', (event) => {
    event.preventDefault();
    nosState.pointerId = event.pointerId;
    setNosActive(true);
  });
  const releaseNos = (event) => {
    if (nosState.pointerId === null || (event && event.pointerId !== nosState.pointerId)) return;
    nosState.pointerId = null;
    setNosActive(false);
  };
  window.addEventListener('pointerup', releaseNos);
  window.addEventListener('pointercancel', releaseNos);
  ui.nosButton.addEventListener('contextmenu', (event) => event.preventDefault());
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
  player.update(delta, movementAxes(), isNosActive());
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
    setupLights(); world = new InfiniteWorld(scene, renderer); player = new AircraftPlayer(scene); clock = new THREE.Clock();
    world.sync(0, 0); const local = world.worldToLocal(0, 0); player.place(local.x, local.z); resize(); updateCamera(local);
    setupControls(); ui.loading.classList.add('hidden'); animate();
    window.addEventListener('beforeunload', () => { resizeObserver?.disconnect(); player?.dispose(); world?.dispose(); renderer?.dispose(); });
  } catch (error) { showError(error); }
}
boot();

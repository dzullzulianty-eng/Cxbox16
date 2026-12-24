import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';

const [html, css, js, pkg, vite, manifest, planeAsset] = await Promise.all([
  readFile(new URL('../index.html', import.meta.url), 'utf8'),
  readFile(new URL('../style.css', import.meta.url), 'utf8'),
  readFile(new URL('../src/main.js', import.meta.url), 'utf8'),
  readFile(new URL('../package.json', import.meta.url), 'utf8'),
  readFile(new URL('../vite.config.js', import.meta.url), 'utf8'),
  readFile(new URL('../app/src/main/AndroidManifest.xml', import.meta.url), 'utf8'),
  readFile(new URL('../public/assets/plane-player.webp', import.meta.url)),
]);

const referencedIds = [...js.matchAll(/document\.querySelector\('#([A-Za-z0-9_-]+)'\)/g)].map((match) => match[1]);
for (const id of referencedIds) {
  assert.ok(html.includes('id="' + id + '"') || html.includes("id='" + id + "'"), 'Missing HTML element #' + id);
}

const packageData = JSON.parse(pkg);
assert.equal(packageData.dependencies.three, '0.180.0', 'Three.js runtime must be bundled locally');
assert.ok(packageData.devDependencies.vite, 'Vite build dependency is missing');
assert.ok(html.includes('src="./src/main.js"'), 'HTML entry point is missing');
assert.ok(vite.includes("base: './'"), 'Vite base path must support app assets');
assert.ok(manifest.includes('android:screenOrientation="portrait"'), 'Android app must be locked to portrait');

for (const token of [
  'class InfiniteWorld',
  'chunkSize: 32',
  'viewRadius: 1',
  'new THREE.CanvasTexture',
  'new THREE.InstancedMesh',
  'allowedSlimeTypes',
  'getActiveSpawnZones',
  'findSpawnPoint',
  'class AircraftPlayer',
  'this.velocity = new THREE.Vector2()',
  'useNos ? 1.85 : 1',
  'createLinearGradient(0, 0, 0, 160)',
  "ui.nosButton.addEventListener('pointerdown'",
  "new THREE.TextureLoader().load('./assets/plane-player.webp')",
  'new THREE.PlaneGeometry(2.55, 3.13)',
  'angleDifference',
  'renderer.shadowMap.enabled = false',
]) assert.ok(js.includes(token), 'Missing expected map/character feature: ' + token);

assert.ok(css.includes('.joystick'), 'Touch joystick styles are missing');
assert.ok(css.includes('orientation: portrait'), 'Portrait HUD layout is missing');
assert.ok(html.includes('maximum-scale=1'), 'Touch viewport scaling should remain disabled');

assert.equal(planeAsset.toString('ascii', 0, 4), 'RIFF', 'Aircraft asset must be a WebP image');
assert.equal(planeAsset.toString('ascii', 8, 12), 'WEBP', 'Aircraft asset WebP signature is invalid');
assert.equal(planeAsset.readUInt32LE(4) + 8, planeAsset.length, 'Aircraft WebP RIFF length does not match the actual file size');
assert.ok(planeAsset.includes(Buffer.from('VP8L')) || planeAsset.includes(Buffer.from('VP8 ')) || planeAsset.includes(Buffer.from('VP8X')), 'Aircraft WebP has no valid image payload chunk');
assert.ok(planeAsset.length > 5000, 'Aircraft image asset is unexpectedly small');
assert.ok(!js.includes('class ShadowPlayer'), 'Legacy humanoid player must be removed');
assert.ok(html.includes('id="nos-button"'), 'NOS boost control is missing');
assert.ok(css.includes('#nos-button[aria-pressed="true"]'), 'NOS active-state styling is missing');
assert.ok(planeAsset.length > 5000 && planeAsset.length < 50000, 'Aircraft asset size is outside the mobile budget');

console.log('RIFT HUNTER validation passed: ' + referencedIds.length + ' HTML bindings, portrait Android lock, optimized 3x3 chunks, and detailed local 2D aircraft asset.');

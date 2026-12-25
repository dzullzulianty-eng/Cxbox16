import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';

const [html, css, js, pkg, vite, manifest] = await Promise.all([
  readFile(new URL('../index.html', import.meta.url), 'utf8'),
  readFile(new URL('../style.css', import.meta.url), 'utf8'),
  readFile(new URL('../src/main.js', import.meta.url), 'utf8'),
  readFile(new URL('../package.json', import.meta.url), 'utf8'),
  readFile(new URL('../vite.config.js', import.meta.url), 'utf8'),
  readFile(new URL('../app/src/main/AndroidManifest.xml', import.meta.url), 'utf8'),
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
  'class BlackOrbPlayer',
  'this.velocity = new THREE.Vector2()',
  'new THREE.SphereGeometry(0.56, 20, 16)',
  'color: 0x050607',
  'this.orb.position.y',
  'renderer.shadowMap.enabled = false',
]) assert.ok(js.includes(token), 'Missing expected map/player feature: ' + token);

assert.ok(css.includes('.joystick'), 'Touch joystick styles are missing');
assert.ok(css.includes('orientation: portrait'), 'Portrait HUD layout is missing');
assert.ok(html.includes('maximum-scale=1'), 'Touch viewport scaling should remain disabled');

assert.ok(!js.includes('class AircraftPlayer'), 'Legacy aircraft player must be removed');
assert.ok(!js.includes('nosButton') && !js.includes('isNosActive') && !js.includes('NOS'), 'NOS logic must be fully removed');
assert.ok(!html.includes('nos-button') && !html.includes('NOS BOOST'), 'NOS interface must be fully removed');
assert.ok(!css.includes('#nos-button'), 'NOS styling must be fully removed');
assert.ok(!js.includes('plane-player.webp'), 'Legacy aircraft texture must not be loaded');

console.log('RIFT HUNTER validation passed: ' + referencedIds.length + ' HTML bindings, portrait Android lock, optimized 3x3 chunks, plain black sphere player, and no NOS feature.');

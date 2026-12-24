import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';

const [html, css, js] = await Promise.all([
  readFile(new URL('../index.html', import.meta.url), 'utf8'),
  readFile(new URL('../style.css', import.meta.url), 'utf8'),
  readFile(new URL('../src/main.js', import.meta.url), 'utf8'),
]);

const idPattern = /document\.querySelector\('#([A-Za-z0-9_-]+)'\)/g;
const referencedIds = [...js.matchAll(idPattern)].map((match) => match[1]);
for (const id of referencedIds) {
  assert.match(html, new RegExp('id=["\\']' + id + '["\\']'), `Missing HTML element #${id}`);
}

const importMapMatch = html.match(/<script type="importmap">([\\s\\S]*?)<\\/script>/i);
assert.ok(importMapMatch, 'Missing Three.js import map');
const importMap = JSON.parse(importMapMatch[1]);
assert.ok(importMap.imports?.three, 'Three.js import alias is missing');
assert.ok(importMap.imports?.['three/addons/'], 'Three.js addons alias is missing');

for (const token of [
  'class InfiniteWorld',
  'chunkSize: 32',
  'viewRadius: 2',
  'new THREE.CanvasTexture',
  'new THREE.InstancedMesh',
  'allowedSlimeTypes',
  'getActiveSpawnZones',
  'findSpawnPoint',
  'class ShadowPlayer',
]) {
  assert.ok(js.includes(token), `Missing expected map feature: ${token}`);
}
assert.ok(css.includes('.joystick'), 'Touch joystick styles are missing');
assert.ok(css.includes('@media'), 'Responsive layout rules are missing');

console.log(`RIFT HUNTER source validation passed: ${referencedIds.length} HTML bindings, import map, infinite chunks, instancing, and spawn-zone API.`);

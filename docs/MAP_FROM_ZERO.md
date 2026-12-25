# Map From Zero — RIFT HUNTER

This project starts with an empty native Java Canvas. There are intentionally no inherited map elements or player entities.

## Current baseline

- Empty canvas only.
- No terrain, grass, rocks, trees, water, buildings, spawn areas, or decorations.
- No player or character.
- No enemy or NPC.
- No movement, combat, or NOS.
- Native Android Canvas, not Three.js.

## Planned map architecture

When map development begins, keep separate layers:
1. World coordinate and camera layer.
2. Base terrain layer.
3. Tile / terrain variation layer.
4. Static decoration layer.
5. Collision and navigation layer.
6. Spawn and gameplay layer.

Each layer will be introduced and audited independently. Do not restore any old map assets or character code automatically.

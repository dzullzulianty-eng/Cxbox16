# NEON VERDANT — Map Environment Plan

## Visual identity

A calm futuristic meadow at night. Most of the image remains natural dark green, with selective bioluminescent accents.

## Current environment

- Gently undulating terrain.
- Fine procedural ground grain.
- Dense but low-contrast green grass with selected glowing tips.
- 96 faceted natural stones.
- 190 broad-leaf shrub clusters.
- 130 subtle moss patches.
- Sparse floating green spores.
- Light distance fog and soft nighttime lighting.

## Color direction

| Element | Target color direction |
|---|---|
| Ground | Deep moss green |
| Grass base | Forest green |
| Grass tips | Soft leaf green |
| Rocks | Muted gray-green |
| Moss | Dark olive green |
| Glow | Muted lime, low intensity |
| Atmosphere | Dark green / muted teal |
| Particles | Sparse green-cyan |

Avoid pure #00FF00, full-screen bloom, hard white highlights, and dense particles.

## Environment layering

1. Terrain base mesh.
2. Procedural ground grain.
3. Grass cluster buffer.
4. Moss patches, rocks, and low shrubs in a batched scenery buffer.
5. Floating atmospheric particles.
6. Future optional water and wet surfaces.
7. Gameplay entities, separately from the environment.

## Performance architecture

- One ground draw call.
- One scenery draw call.
- One grass draw call.
- One particle draw call.
- Wind runs in the vertex shader.
- No CPU-side geometry rebuilds during normal frame updates.

## Current exclusions

No player, character, slime, enemy, combat, spawn zone, or old map objects are included.

## Technical architecture

Native Android Java with OpenGL ES 2.0. Do not reintroduce Three.js or WebView.

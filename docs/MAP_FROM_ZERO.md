# NEON VERDANT — Map Design From Zero

## Visual identity

A calm futuristic meadow at night. The environment is mostly natural dark green with selective bioluminescent accents. Neon is used as an accent, not as a dominant saturated fill.

## First prototype

- A small 84 × 84 world-space meadow.
- Smooth, gently undulating terrain.
- Tapered grass blades in clusters with variation in height and angle.
- Muted neon green tips.
- Subtle wind animation.
- Thin distance fog.
- Sparse floating spores.
- Perspective camera with touch orbit and pinch zoom.

## Color direction

| Element | Target color direction |
|---|---|
| Ground | deep moss green |
| Grass base | forest green |
| Grass tips | soft leaf green |
| Glow | muted lime, low intensity |
| Atmosphere | dark green / muted teal |
| Particles | sparse green-cyan |

Avoid pure #00FF00, full-screen bloom, bright white lights, or dense particles.

## Layering plan

1. Terrain base mesh.
2. Grass cluster geometry.
3. Low vegetation and rocks.
4. Tree and landmark silhouettes.
5. Water / wet ground accents.
6. Local light sources.
7. Gameplay entities, separately from environment.

## Current exclusions

No player, character, slime, enemy, combat, spawn zone, or old procedural objects are included in the current prototype.

## Technical architecture

Native Android Java with OpenGL ES 2.0. Do not reintroduce Three.js or WebView.

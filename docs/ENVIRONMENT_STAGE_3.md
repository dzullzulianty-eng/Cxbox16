# RIFT HUNTER — Environment Stage 3

## Scope
This stage expands the NEON VERDANT meadow without introducing a player or combat loop. All additions are procedural native OpenGL ES 2.0 geometry.

## Added environment details
- 32 layered conifer silhouettes with six-sided tapered trunks and three overlapping foliage tiers.
- 72 fern clusters, each with seven individually tapered fronds.
- 160 low-profile flower heads with five petals and a small pollen center.
- One winding creek, represented by 108 connected surface segments and 32 thin surface-ripple streaks.
- Creek surface vertices use a negative wind marker so the vertex shader animates small vertical ripples without bending grass or foliage in the same way.
- Grass placement avoids the creek corridor; larger plants are placed with clearance around the creek and previously registered scenery.

## Render and memory budget
All details join the existing scenery vertex buffer. The scene still uses four main draw groups: ground, scenery, grass, and spores. The source includes an exact generated-vertex-count guard before the scenery buffer is uploaded.

Expected scenery vertex reservation:
- Existing rocks: 96 × 8 × 9 vertices.
- Existing shrubs: 190 × 5 × 6 vertices.
- Existing moss: 130 × 6 × 3 vertices.
- Trees: 32 × 108 vertices.
- Ferns: 72 × 42 vertices.
- Flowers: 160 × 30 vertices.
- Creek: 108 × 6 vertices.
- Ripple streaks: 32 × 6 vertices.

## Verification boundary
CI verifies the source audit, Java compilation, and debug APK packaging. Shader compilation happens when the GL program is created on a device, so CI packaging alone is not visual or GPU-driver verification. A physical-device screenshot and frame-time check remain required before approving final visual quality.

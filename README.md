# RIFT HUNTER — NEON VERDANT

RIFT HUNTER is a native Android Java environment prototype rendered with OpenGL ES 2.0 through Android's GLSurfaceView. It does not use Three.js, WebView, HTML, CSS, or a JavaScript runtime.

## Current environment — Stage 3

- 84 × 84 world-space meadow with gently undulating procedural terrain.
- 92 × 92 terrain grid with vertex normals and soft directional lighting.
- 6,500 grass clusters with two crossed tapered blades per cluster.
- Muted forest-green grass bases, restrained luminous tips, and shader-driven breeze.
- 96 irregular low-poly stones with muted gray-green facets.
- 190 broad-leaf ground shrub clusters.
- 130 subtle moss patches.
- 32 layered conifer trees forming a broken forest line around the meadow.
- 72 fern clusters with seven tapered fronds each.
- 160 small flowers with restrained cyan, pale-lime, and warm pollen accents.
- One winding creek built from 108 surface segments and 32 slim animated ripple streaks.
- 48 sparse floating spores and fine procedural soil grain.
- Soft distance fog and perspective camera.
- Portrait Android layout; drag to orbit and pinch to zoom.
- No player, character, enemy, combat, or spawn system yet.

## Visual direction

A calm night meadow with natural forest greens, dark moss, muted stones, and a narrow teal creek. Neon remains an accent on selected grass tips, flowers, and particles; the environment should stay readable rather than becoming a bright neon wash. Tree canopies are layered low-poly forms, not scanned or photogrammetric assets.

## Performance architecture

- Terrain, grass, and all static environmental details are uploaded as GPU vertex buffers.
- Rocks, shrubs, moss, trees, ferns, flowers, creek surface, and ripples share one scenery buffer and one scenery draw call.
- The main scene keeps four draw groups: ground, scenery, grass, and spores.
- Wind and creek ripple displacement are calculated in the vertex shader; CPU vertex arrays are not rebuilt every frame.
- Vegetation placement metadata prevents grass and new plants from being placed directly over major objects or the creek.
- Scenery generation checks that the exact number of generated vertices matches the reserved buffer capacity before upload.
- No external runtime assets or network requests.

## Android build

Requirements: JDK 17, Android SDK platform 35, Gradle 8.9.

```bash
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions

Workflow: **Build RIFT HUNTER Neon Verdant Java OpenGL APK**.

Artifact: `RIFT-HUNTER-Neon-Verdant-Java-OpenGL-Debug`.

## Controls

- One finger drag: rotate camera.
- Pinch with two fingers: zoom in or out.

## Important test status

A successful Gradle build confirms Java compilation and APK packaging. It does not prove that the GLSL shaders render correctly on every phone or that frame rate is stable on physical hardware. The creek, foliage movement, color balance, and touch camera still need visual testing on an Android device.

## Next stages

1. Inspect this environment build on a physical Android phone and tune foliage density, brightness, and creek visibility.
2. Add terrain-region transitions and a second biome only after the current meadow is visually approved.
3. Add gameplay actors and interactions only after the environment pass is stable.

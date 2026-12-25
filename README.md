# RIFT HUNTER — NEON VERDANT

RIFT HUNTER is a native Android Java application rendered with OpenGL ES 2.0 through Android's GLSurfaceView. It does not use Three.js, WebView, HTML, CSS, or a JavaScript runtime.

## Current environment prototype

- 84 × 84 world-space meadow with gently undulating terrain.
- 92 × 92 terrain grid with vertex normals and soft directional lighting.
- 6,500 grass clusters with two crossed tapered blades per cluster.
- Muted forest-green grass bases and restrained luminous tips.
- Vertex-shader wind animation that bends the upper grass without moving the roots.
- 96 irregular low-poly stones with natural muted gray-green facets.
- 190 clusters of broad-leaf low vegetation.
- 130 subtle moss patches that break up the ground color.
- Very fine procedural soil grain in the fragment shader.
- Distance fog and 48 sparse floating green spores.
- Perspective 3D camera; drag to orbit and pinch to zoom.
- Portrait Android layout.
- No player, character, enemy, combat, or spawn system.

## Visual direction

A calm night meadow with natural dark moss and forest green. Neon is an accent on grass tips and a few particles, not a full-screen glow. No harsh white light, pure neon wash, or intense bloom.

## Performance architecture

- Terrain, grass, and scenery each use a static GPU buffer.
- Environment details are batched; the 96 rocks, 190 shrubs, and 130 moss patches are combined into a single scenery draw.
- Wind is animated in the vertex shader rather than by rebuilding vertex arrays on the CPU.
- Floating spores use a separate small point batch.
- No external runtime assets or network requests.

## Build APK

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

## Next stages

1. Verify color balance and frame pacing on physical Android hardware.
2. Add a second terrain region and natural transition between areas.
3. Add fallen branches, fern variations, and small flower groups.
4. Add optional water and wet-stone surfaces.
5. Keep gameplay entities separate until the environment has been approved.

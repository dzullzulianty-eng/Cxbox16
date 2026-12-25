# RIFT HUNTER — NEON VERDANT

RIFT HUNTER is a native Android Java environment prototype rendered with OpenGL ES 2.0 through Android's GLSurfaceView. It does not use Three.js, WebView, HTML, CSS, or a JavaScript runtime.

## Current environment — Stage 7: Advanced Creekside Details

- 84 × 84 world-space meadow with gently undulating procedural terrain.
- 92 × 92 terrain grid with vertex normals and soft directional lighting.
- 4,800 grass clusters, now three curved, tapered blades per clump with a four-triangle bend profile.
- Muted forest-green grass bases, varied middle/tip shades, and restrained emission.
- Broad gust plus fine leaf flutter calculated in the vertex shader.
- 96 irregular low-poly stones with one small moss fleck on each upper facet, 190 broad-leaf shrub clusters, and 130 ground-moss patches.
- 32 layered conifers with tapered eight-sided trunks, subtle branch forks, irregular ten-sided canopy tiers, with varied foliage facets and restrained bark shading.
- 72 fern clusters with seven tapered fronds each.
- 160 small flowers with restrained cyan, pale-lime, and warm pollen accents.
- 26 fallen logs with eight-sided bark geometry and visible cut ends.
- 420 scattered leaf-litter pieces in muted olive, ochre, and earth tones.
- 110 thin forest-floor twigs.
- Six low root buttresses per conifer, shaped to follow the terrain at each tree base.
- Vertex-gradient contact shadows under 32 trees, 96 stones, and 26 fallen logs.
- Procedural fine soil grain and subtle broad soil color variation applied only to ground and shadow material.
- Winding creek with 108 surface segments, two-tone shallow edges and a clearer center channel, 32 ripple streaks, and narrow wet gravel banks.
- 176 small, irregular low-poly pebbles placed along both banks, outside the animated water surface and wet gravel strip.
- Procedural moving reflection bands, subtle water glints, and separate edge/center water shading in the fragment shader.
- 48 sparse floating spores, fine soil grain, and distance fog.
- Portrait Android layout; drag to orbit and pinch to zoom.
- No player, character, enemy, combat, or spawn system yet.

## Visual direction

A calm night meadow with natural dark greens, varied foliage, muted stones, and a narrow cool-toned creek. Neon is restrained to selected tips, flowers, and particles. Water uses layered teal shading and small moving highlights rather than a flat bright strip. Trees and grass remain low-poly procedural geometry; they are not scanned photorealistic assets.

## Performance architecture

- Terrain, grass, and environmental details use static GPU vertex buffers.
- Rocks, shrubs, moss, trees, ferns, flowers, creek, wet banks, and ripples share one scenery buffer and one scenery draw call.
- The main scene retains four draw groups: ground, scenery, grass, and spores.
- Contact shadows are lightweight ground-hugging vertex-color fans inside the scenery batch; they are not dynamic shadow maps.
- Creekside pebbles and rock-top moss flecks share the existing scenery VBO; Stage 7 adds 3,456 vertices without increasing the four scene draw groups.
- Wind and water motion are shader-driven; CPU vertex arrays are not rebuilt every frame.
- Vegetation placement metadata avoids overlap with major scenery, fallen logs, and the creek corridor.
- Fallen logs, leaf litter, twigs, root flares, and contact shadows share the same scenery buffer; exact vertex reservations are checked at runtime.
- Terrain shader uses matched mediump precision for shared uniforms and varyings across GLES2 stages, with a reduced fragment instruction budget for broader mobile-driver compatibility.
- Grass and scenery generators verify exact vertex counts against reserved buffer capacity before upload.
- Shader compile/link failures identify the terrain or spore program and vertex/fragment stage, include the driver's diagnostic log, and are caught on the GL thread. The compact terrain fragment shader keeps soil grain, water ripples, and distance fog while reducing driver instruction pressure.
- EGL config is explicitly selected for RGBA8888 with a 16-bit depth buffer; the context is recreated after resume to avoid stale vendor-driver state.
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

A successful Gradle build confirms Java compilation and APK packaging. It does not prove that the GLSL shaders render correctly on every phone or that frame rate is stable on physical hardware. The new contact shadows, soil detail, water highlights, leaf movement, tree roots, and grass density still need visual testing on a physical Android device.

## Next stages

1. Check material readability, color balance, water-bank intersections, and frame pacing on device.
2. Refine terrain transitions and add more natural ground cover after the material pass is approved.
3. Add gameplay actors and interactions only after the environment is stable.

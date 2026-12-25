# NEON VERDANT — Native Java OpenGL Map

## Rendering architecture

- `MainActivity.java`: fullscreen portrait Android activity and lifecycle.
- `NeonMapView.java`: native `GLSurfaceView`, OpenGL ES 2.0 context, drag orbit and pinch zoom.
- `NeonMapRenderer.java`: procedural terrain, grass meshes, lighting, fog, wind animation and floating spores.
- No WebView, Three.js, HTML, CSS, JavaScript, or external runtime assets.

## Terrain

- 84 × 84 world-space patch.
- 92 × 92 terrain cells with small height variation.
- Vertex normals provide soft directional lighting.
- Forest-green / moss color palette with low contrast variation.

## Neon grass

- 6,500 grass clusters, each containing two crossed tapered blades.
- Procedural heights and widths.
- Muted green base colors and slightly brighter tips.
- Subtle vertex emission on blade tips only.
- Wind animation runs in the vertex shader to avoid updating CPU-side vertices each frame.

## Atmosphere and effects

- Low-intensity distance fog.
- 44 small floating spores with a soft radial glow.
- Calm dark green background.
- No full-screen bloom or high-intensity emissive lighting in this first pass.

## Camera and touch

- Perspective camera with a moderate field of view.
- One-finger drag adjusts yaw and pitch.
- Two-finger pinch adjusts camera distance.
- The first view is centered on the environment and contains no player or enemies.

## Performance notes

- Ground terrain is uploaded once to a vertex buffer and index buffer.
- Grass geometry is combined into one static vertex buffer.
- Spore points use one small vertex buffer.
- Continuous rendering uses a single terrain program and a small particle program.
- Android min SDK 23; OpenGL ES 2.0 required.

## Audit checklist

- [ ] Verify shader compilation on physical Android hardware.
- [ ] Check frame pacing and thermal behavior on low / mid-range GPUs.
- [ ] Adjust grass count only after measurement.
- [ ] Confirm that glow remains subtle on OLED screens.

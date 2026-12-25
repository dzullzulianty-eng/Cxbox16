# NEON VERDANT — Native Java OpenGL Environment

## Rendering architecture

- `MainActivity.java`: fullscreen portrait Android activity and lifecycle.
- `NeonMapView.java`: native `GLSurfaceView`, OpenGL ES 2.0 context, drag orbit and pinch zoom.
- `NeonMapRenderer.java`: terrain, grass, scenery batch, lighting, fog, wind animation, soil grain, and floating spores.
- No WebView, Three.js, HTML, CSS, JavaScript, or external runtime assets.

## Terrain and ground detail

- World-space patch: 84 × 84 units.
- Terrain resolution: 92 × 92 cells.
- Gentle procedural height variation and normals.
- Dark moss-green ground with fine procedural grain in the fragment shader.
- Distance fog blends into a dark green atmosphere.

## Vegetation

- 6,500 grass clusters, two crossed tapered blades per cluster.
- Muted green bases and softer luminous tips.
- Wind animation runs in the vertex shader. Root vertices use zero wind weight.
- 190 broad-leaf shrub clusters, five leaves per cluster.

## Scenery

- 96 irregular low-poly rocks with faceted gray-green colors.
- 130 low-contrast moss patches.
- Rocks, shrubs, and moss patches share one combined scenery VBO and one draw call.
- Scenery has no real-time shadow maps, keeping the mobile rendering path light.

## Atmosphere

- 48 small floating spores with restrained additive glow.
- No full-screen bloom or intense white highlights.

## Camera and touch

- Perspective camera with moderate field of view.
- One-finger drag adjusts yaw and pitch.
- Two-finger pinch adjusts camera distance.
- No player, character, enemy, spawn, or combat system.

## Performance notes

- Terrain uses a static vertex buffer and index buffer.
- Grass is combined into one static vertex buffer.
- Natural scenery is combined into one static vertex buffer.
- Spores use one small point buffer.
- Only four main scene draw calls are used: ground, scenery, grass, and spores.

## Audit checklist

- [ ] Verify shader compilation on physical Android hardware.
- [ ] Check frame pacing and thermal behavior on low / mid-range GPUs.
- [ ] Adjust grass count only after measurement.
- [ ] Confirm glow remains subtle on OLED screens.
- [ ] Inspect stone scale, shrub silhouettes, and terrain grain on device.

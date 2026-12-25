# RIFT HUNTER — Grounding, Contact Shadows & Soil Stage 6

## Stage goal
Make the procedural forest feel physically seated on the terrain. This pass adds low-cost root flares, contact-shadow gradients, and subtle ground surface variation while preserving the four existing render groups.

## Ground material classification
- Terrain vertices use material marker aWind = -2.
- Water vertices retain aWind = -1.
- Contact-shadow vertices use aWind = -3.
- The vertex shader derives separate water and ground masks so water ripple movement never affects soil or contact shadows.
- The fragment shader adds fine procedural grain, broad low-frequency soil variation, and sparse tiny flecks only where the ground mask is active.

## Lighting
- Ambient/hemisphere contribution is separated from direct directional contribution.
- Lighting remains restrained and close to the previous overall brightness, avoiding a sudden scene darkening.
- Shader values remain procedural; there are no texture assets or extra texture samples.

## Tree roots
- Every conifer gets six low root buttresses.
- Each root uses two triangles and terrain-sampled height values at the middle and tip.
- Per-tree budget: 36 vertices; 32 trees add 1,152 vertices.

## Contact shadows
- 32 tree shadows, each with 12 wedge triangles.
- 96 stone shadows, each with 8 wedge triangles.
- 26 fallen-log shadows, each with 12 wedge triangles.
- Shadows use vertex-color gradients from a darker center toward a terrain-matching edge color and follow the local terrain height.
- Total shadow geometry: 4,392 vertices.
- Shadows are static low-cost contact shading. They are not dynamic shadow maps and do not move with a changing light source.

## Geometry budget
- Tree roots: 1,152 vertices.
- Tree contact shadows: 1,152 vertices.
- Rock contact shadows: 2,304 vertices.
- Log contact shadows: 936 vertices.
- Total Stage 6 addition: 5,544 vertices.
- All additions remain in the existing scenery VBO and do not add draw calls.
- The renderer's exact scenery-buffer cursor guard checks the generated geometry before upload.

## Verification boundary
CI verifies the source markers, Java compilation, and debug APK packaging. It does not prove GLSL behavior across all Android GPU drivers or actual frame rate. Inspect shadow softness, ground speckle strength, root/ground intersections, and device frame pacing on a physical phone before approving the visual pass.

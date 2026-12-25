# RIFT HUNTER — Advanced Creekside Details Stage 7

## Stage goal
Add small-scale environmental details around the creek and make the existing rocks feel more integrated with the forest floor, while keeping the native Android Java / OpenGL ES 2.0 rendering architecture.

## Creekside pebbles
- Adds 176 low-profile pebbles distributed along both creek banks.
- Each pebble is a six-facet fan made from six triangles (18 vertices).
- Pebbles use restrained gray-green and earth-gray color variation and terrain-sampled edge heights.
- Placement samples the creek's local tangent and perpendicular so stones follow the winding banks.
- Candidate positions are checked against the existing scenery avoidance data; a bounded retry loop prevents an unbounded generation pass.
- Pebbles remain outside the animated water and wet-gravel strip.

## Moss on rocks
- Every one of the 96 larger rocks receives one small triangular moss fleck on an upper rock facet.
- Moss vertices are interpolated from the actual upper-ring and top vertices of that rock, then raised slightly to avoid depth fighting.
- The moss uses a subdued green material and remains part of the original rock mesh batch.

## Geometry and rendering budget
- Creek pebbles: 176 × 18 = 3,168 vertices.
- Rock moss: 96 × 3 = 288 vertices.
- Stage 7 total: 3,456 additional vertices.
- Both additions are stored in the existing scenery VBO.
- No texture assets, runtime network calls, shader programs, or draw calls are added.
- The dedicated creek-pebble cursor check validates the generated pebble count; the existing exact scenery-buffer guard validates the complete batch before upload.

## Compatibility and verification boundary
The renderer remains native Java with OpenGL ES 2.0 and retains the existing four scene draw groups. CI verifies the Stage 7 source markers, Java compilation, and debug APK packaging. It cannot guarantee shader-driver acceptance or frame rate on every physical Android GPU. The pebbles' scale, moss visibility, water-bank overlap, and actual frame pacing should still be checked on the target phone.

## Next review
Inspect the creek banks at close and medium zoom. Confirm that pebbles read as small rounded stones rather than bright specks, that the moss flecks are subtle, and that no object floats or intersects the water. Adjust material values only after an on-device screenshot review.

## Stability hotfix — 0.10.1
- Reduced grass clusters from 6,500 to 4,800 while preserving three curved blades per clump. This reduces grass vertex memory and per-frame vertex work by about 26%.
- Added explicit EGL RGBA8888 / depth16 configuration.
- GL context is recreated after activity resume rather than preserving potentially stale OEM driver state.
- Renderer initialization catches runtime and allocation failures, records the error through Android Logcat, stops scene rendering, and shows a Toast diagnostic rather than allowing an uncaught GL-thread exception to terminate the process.
- Required shader attributes and uniforms are validated before geometry generation.
- Float and index buffer uploads validate byte limits, generated GL buffer IDs, and GLES errors. Shader compile/link failures now release intermediate shader/program objects.
- The guard keeps the APK open when renderer initialization fails, but a visible diagnostic still means the scene has not initialized successfully. Use the Toast text and Logcat stack trace to isolate a device-specific GPU/driver issue.

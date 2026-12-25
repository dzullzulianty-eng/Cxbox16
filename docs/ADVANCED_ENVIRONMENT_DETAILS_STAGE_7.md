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

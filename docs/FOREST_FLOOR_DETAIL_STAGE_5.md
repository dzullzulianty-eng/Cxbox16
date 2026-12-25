# RIFT HUNTER — Forest Floor Detail Stage 5

## Goal
Give the NEON VERDANT meadow a more lived-in forest floor without increasing the number of main draw groups or adding runtime textures.

## Added details
- 26 fallen logs with an eight-sided tapered bark body, modest radius variation, irregular side facets, and contrasting cut-end wedges.
- 420 small leaf-litter pieces with varied orientation, length, width, and muted olive, ochre, and brown-green palettes.
- 110 thin broken twigs laid close to the terrain surface.
- Fallen logs are registered in the scenery avoidance data so nearby grass clusters do not grow through the wood.
- The procedural bark shader uses a narrow material marker shared by trunks, log bark, and twigs; ground, leaves, and cut-end faces are excluded.
- Log placement rejects locations too close to existing scenery and the creek. A deterministic fallback keeps generation complete if a random placement attempt cannot find a clear location.

## Geometry reservation
- Logs: 26 × 96 = 2,496 vertices.
  - 8 sides × 2 triangles × 3 vertices = 48 body vertices.
  - 2 ends × 8 triangles × 3 vertices = 48 cut-end vertices.
- Leaf litter: 420 × 9 = 3,780 vertices.
  - Two broad leaf faces plus one narrow central vein triangle.
- Twigs: 110 × 6 = 660 vertices.
  - Two triangles per twig.
- Total stage-5 addition: 6,936 vertices.

## Performance
All stage-5 geometry is appended to the existing scenery vertex buffer. The main draw groups remain ground, scenery, grass, and spores. No extra texture sampling, draw call, or external asset is introduced.

The largest geometry budget remains the grass buffer, which holds 234,000 vertices. Low- and mid-range Android frame pacing needs a real-device check.

## Verification boundary
CI checks stage-5 source markers, Java compilation, and APK packaging. It does not verify the final visual output, GPU shader behavior, or actual frame rate. Confirm wood/ground intersections, leaf scale, and vegetation density with a device screenshot before approving the final environment look.

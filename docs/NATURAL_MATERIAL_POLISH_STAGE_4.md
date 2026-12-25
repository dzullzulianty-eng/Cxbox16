# RIFT HUNTER — Natural Material Polish

## Stage goal
Improve visual readability and natural appearance of water, trees, and grass without introducing new render groups or a runtime asset dependency.

## Grass
- 6,500 clusters remain deterministic.
- Each cluster has three blades separated around 120 degrees with per-blade variation.
- Each blade uses a lower and upper surface section to create a subtle bend instead of a single straight quad.
- Blade height, width, lean, and tint vary by seed.
- Grass-tip emission is reduced; natural mid-green values are more prominent.
- Wind combines a broad gust and a smaller local flutter in the vertex shader.
- Grass geometry has an exact buffer-size guard.

## Trees
- 32 conifers remain part of the scenery batch.
- Trunks use an eight-sided tapered profile and lower-contrast bark colors.
- Two modest branch forks help break up the plain trunk silhouette.
- A low-cost world-space bark groove pattern is applied in the fragment shader to darken thin vertical irregular lines on low-emission trunk surfaces.
- Three foliage layers use ten irregular radial segments, slightly varied ring heights, randomized phase, and per-face shade.
- Tree vertex reservation is 150 vertices per tree: 48 trunk, 12 branch, and 90 foliage.

## Creek
- The creek remains 108 connected segments and 32 thin ripple streaks.
- The surface fragment shader adds two moving wave fields and very restrained specular-like glints.
- Both banks include a narrow wet-gravel strip blending the water edge into the terrain.
- The water surface is split into darker shallow margins and a slightly brighter center channel, giving it more depth than a single flat ribbon.
- Each bank segment contributes 12 vertices; water wave displacement is separate from plant wind.
- Creek material remains within the existing scenery buffer.
- Water surface reservation is 12 vertices per segment, plus 12 vertices per segment for both wet bank strips and 6 per ripple streak.

## Render budget
- Main draw groups remain ground, scenery, grass, and spores.
- Scenery vertex reservation includes both banks and is guarded against under/overwriting.
- The grass VBO grows to support three two-section blades per cluster; this is the largest geometry increase in the stage and needs frame-rate checks on low/mid-range phones.

## Verification boundary
CI checks source markers, Java compilation, and APK packaging. It cannot visually inspect the output or prove all GPU drivers compile and shade the GLSL identically. Device screenshots and frame-time checks remain necessary.

# RIFT HUNTER — NEON VERDANT

RIFT HUNTER is a native Android Java application. The map foundation now uses OpenGL ES 2.0 through Android's GLSurfaceView; it does not use Three.js, WebView, HTML, CSS, or a JavaScript runtime.

## Current map prototype

- Neon Verdant night meadow with calm bioluminescent green grass.
- Procedural undulating terrain mesh with vertex normals and soft directional lighting.
- Thousands of tapered grass blades with gentle wind animation.
- Restrained green emission on grass tips rather than full-screen neon.
- Soft distance fog and subtle floating green spores.
- Perspective 3D camera; drag to orbit and pinch to zoom.
- Portrait Android layout.
- No player, character, enemy, spawn areas, buildings, or inherited map objects.
- Java 17, Android Canvas is not used for 3D scene rendering; OpenGL ES 2.0 draws the terrain.

## Visual direction

The target is a realistic, calm night environment:
- dark moss and forest-green ground;
- medium green grass with selectively luminous tips;
- low-intensity ambient light;
- gentle wind, sparse floating particles, and distance fog;
- no harsh white light or over-saturated neon wash.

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

- One finger drag: rotate the map camera.
- Pinch with two fingers: zoom in or out.

## Next map stages

1. Audit camera and terrain rendering on a real Android device.
2. Refine grass density and natural color balance based on screenshots.
3. Add rocks, low plants, and small scenery groups as separate layers.
4. Add soft local light sources and optional water / stream areas.
5. Only after the environment is stable, design the gameplay character and enemies.

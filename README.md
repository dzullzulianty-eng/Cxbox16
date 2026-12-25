# RIFT HUNTER — Java Native Map Foundation

RIFT HUNTER has been reset to a native Android Java application. The old map, player character, aircraft, enemies, procedural terrain, Three.js runtime, JavaScript game, and WebView shell have been removed from the active application.

## Current state

- Native Android Activity written in Java.
- Native Android Canvas workspace written in Java.
- Portrait orientation.
- Empty map canvas: no terrain, props, spawn zones, player, character, or enemies.
- No Three.js, WebView, HTML, CSS, JavaScript runtime, CDN, or map assets.
- Min SDK 23, target SDK 35, Java 17.
- Android debug application ID: `com.rifthunter.survival.debug`.

## Build APK

Requirements: JDK 17, Android SDK platform 35, Gradle 8.9.

```bash
gradle --no-daemon :app:assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions

Workflow: **Build RIFT HUNTER Java Native Android APK**.

Artifact: `RIFT-HUNTER-Java-Native-Portrait-Debug`.

## Next development stage

Build the map from zero using native Java Canvas:
1. Define world coordinates and camera movement.
2. Add a grid / terrain layer only when the map design is ready.
3. Add terrain tiles and decoration systems.
4. Add player and enemies as separate future systems.

Nothing from the previous world is carried into the new empty workspace.

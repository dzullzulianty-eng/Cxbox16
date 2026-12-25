# Android Portrait Test App

The RIFT HUNTER Android test build uses a native Android WebView shell with portrait orientation locked.

## Device and rendering behavior

- Android Activity: `screenOrientation="portrait"`.
- Immersive fullscreen hides system bars during play.
- Screen stays awake during testing.
- Three.js 0.180.0 and game modules are bundled into the APK by Vite.
- WebView serves local assets through AndroidX WebViewAssetLoader.
- WebView file access is disabled.
- Minimum Android version: API 23.
- Debug package ID: `com.rifthunter.survival.debug`.

## Mobile performance profile

- Only a 3 × 3 chunk ring is active (9 chunks).
- 112 grass tufts, 5 stones, 12 pebbles, 4 bushes and 5 flowers per chunk.
- InstancedMesh batches repeated environment props.
- Real-time shadow maps are disabled; a simple contact shadow keeps the player grounded.
- Touch-device pixel ratio is capped at 1.15.
- Terrain fog and the reduced chunk radius limit work outside the visible play area.

## Black orb player

The player is a single plain black sphere:
- one `SphereGeometry` mesh with a near-black material;
- no 2D aircraft image, texture dependency, direction sprite, or exhaust mesh;
- one small translucent ground contact disc for readability;
- smooth joystick/keyboard movement with exponential acceleration and braking;
- no NOS button, boost multiplier, Shift boost, or engine-trail effects.

The player and its materials are generated locally by Three.js and do not require extra assets or runtime downloads.

## Build locally

Prerequisites: Node.js 22+, JDK 17, Android SDK platform 35 and Gradle 8.9.

```bash
npm install
npm run check
npm run build
mkdir -p app/src/main/assets/www
cp -R dist/. app/src/main/assets/www/
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions

The workflow **Build RIFT HUNTER Android Portrait Test APK** creates a debug APK and uploads artifact:

`RIFT-HUNTER-Android-Portrait-Debug`

Open the latest successful run in Actions and download the artifact ZIP, then extract the APK on Android.

## Controls

- Hold and move the left virtual joystick to walk.
- Toggle ZONA to show/hide spawn markers.
- TENGAH resets world coordinates to (0,0).

## Scope

This build focuses on portrait camera, world streaming performance, and the textured aircraft player. Slime combat, attacks, XP and wave progression remain future stages.

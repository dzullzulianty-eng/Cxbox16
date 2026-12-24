# RIFT HUNTER — Infinite Map Portrait Test App

Fondasi game survival shooter top-down dengan pesawat tempur 2D bergaya 3D dan dunia rumput tanpa batas.

## Current foundation

- Android test app locked to **portrait** orientation.
- Infinite world made from 32 × 32 unit chunks.
- 3 × 3 active chunk ring (9 chunks) with floating-origin reuse.
- Procedural 1024 × 1024 grass texture.
- Instanced grass tufts, stones, pebbles, bushes and flowers.
- Verdant, Toxic and Charged slime spawn-zone data/markers.
- Detailed 2D aircraft image asset (clean transparent WebP) with metallic body, blue cockpit and engine glow, rendered flat on the 3D ground.
- Mobile render profile: no real-time shadow maps, reduced draw load, touch DPR cap 1.15; three lightweight engine trails support NOS boost.
- Local Three.js bundle inside the APK.

## Run the web preview

Requires Node.js 22+:

```bash
npm install
npm run check
npm run dev
```

Production web bundle:

```bash
npm run build
```

## Build Android APK locally

Requirements: JDK 17, Android SDK platform 35, Gradle 8.9.

```bash
npm install
npm run check
npm run build
mkdir -p app/src/main/assets/www
cp -R dist/. app/src/main/assets/www/
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

Package ID: `com.rifthunter.survival.debug`.

## Automatic APK from GitHub

Workflow: **Build RIFT HUNTER Android Portrait Test APK**.

Artifact name: `RIFT-HUNTER-Android-Portrait-Debug`.

Open the latest successful build in [GitHub Actions](../../actions/workflows/android-debug.yml), then download its artifact ZIP and extract the APK.

## Controls

- Portrait orientation is fixed.
- Left joystick moves and smoothly turns the aircraft; hold NOS BOOST for a short high-speed thrust.
- ZONA ON/OFF shows/hides spawn markers.
- TENGAH resets the player to coordinate (0,0).
- WASD/arrow keys work in desktop web preview.

## Development scope

This APK focuses on map rendering and the aircraft player asset. Slime models, enemy AI, health, attacks, XP and wave progression are not included yet.

See [environment map architecture](docs/ENVIRONMENT_MAP.md) and [Android portrait test app](docs/ANDROID_TEST_APP.md).

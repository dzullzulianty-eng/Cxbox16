# Android Landscape Test App

RIFT HUNTER is packaged as a native Android application shell around a locally bundled Three.js game.

## App behavior

- The app locks to landscape orientation in AndroidManifest.xml.
- System bars are hidden using immersive fullscreen flags.
- Screen stays awake while testing.
- The Three.js runtime is bundled into the APK by Vite; the game does not fetch its engine from a CDN.
- WebView loads local assets through AndroidX WebViewAssetLoader over the appassets HTTPS origin.
- JavaScript and WebGL are enabled; file access is disabled.
- App minimum Android version: API 23 (Android 6.0).
- Debug package ID: com.rifthunter.survival.debug.

## Build locally

Prerequisites:
- Node.js 22+
- JDK 17
- Android SDK platform 35 and build tools
- Gradle 8.9

Build web assets:

```bash
npm install
npm run check
npm run build
mkdir -p app/src/main/assets/www
cp -R dist/. app/src/main/assets/www/
```

Build APK:

```bash
gradle --no-daemon :app:assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## Build from GitHub Actions

The workflow `.github/workflows/android-debug.yml` builds a debug APK and uploads the APK as an artifact named `RIFT-HUNTER-Android-Landscape-Debug`. Open the latest successful run in the Actions tab and download the artifact.

## Test controls

- Landscape orientation is enforced by the Android activity.
- Left virtual joystick moves the shadow player.
- The zone toggle displays or hides spawn-zone markers.
- Center returns the player to world coordinate (0, 0).
- Map coordinates and active chunk count are visible in the HUD.

## Known scope of this test build

This is an environment/map test application. It includes the shadow player placeholder, infinite chunk terrain, vegetation, rocks, and spawn-zone markers/data. Slime models, combat, XP, and wave progression are not yet included.

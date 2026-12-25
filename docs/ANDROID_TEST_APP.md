# RIFT HUNTER — Native Android Java App

## Architecture

The Android application is native Java:
- `MainActivity.java` owns the Activity lifecycle and fullscreen portrait window.
- `MapWorkspaceView.java` draws the empty workspace using Android Canvas and Paint.
- No WebView, JavaScript bridge, Three.js, HTML, CSS, Vite, or runtime CDN is used.

## Empty map workspace

The current screen is intentionally empty. It has:
- no old terrain or procedural map;
- no grass texture, stones, bushes, flowers, spawn markers, or zone visuals;
- no player, aircraft, black orb, slime, enemy, or character image;
- no joystick, movement system, NOS, or combat system.

The minimal header and empty-state label are application UI only. The map area contains no world geometry.

## Android configuration

- Language: Java 17.
- Min SDK: 23.
- Compile / target SDK: 35.
- Portrait orientation.
- Native Canvas view.
- No third-party runtime dependencies.

## Build

```bash
gradle --no-daemon :app:assembleDebug
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

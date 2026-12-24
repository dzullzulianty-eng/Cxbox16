# RIFT HUNTER — Infinite Map Test App

Fondasi game survival top-down dengan karakter bayangan, map rumput tanpa batas, dan zona spawn Slime. Repository ini sekarang berisi web preview dan project Android untuk uji coba landscape.

## Status

- Infinite map chunk 32 × 32 unit.
- 25 chunk aktif di sekitar pemain, dipakai ulang dengan floating origin.
- Tekstur rumput prosedural 1024 × 1024.
- Rumput 3D, batu, kerikil, semak, dan bunga instanced.
- Zona spawn Verdant, Toxic, dan Charged.
- Karakter bayangan placeholder dan joystick sentuh.
- Android WebView test app dengan orientasi landscape terkunci.
- Three.js dibundel lokal dalam APK, tidak diambil dari CDN saat bermain.

## Menjalankan preview web

Butuh Node.js 22+:

```bash
npm install
npm run check
npm run dev
```

Untuk produksi:

```bash
npm run build
```

Output web berada di folder `dist/`.

## Membangun APK Android

Butuh JDK 17, Android SDK platform 35, dan Gradle 8.9:

```bash
npm install
npm run check
npm run build
mkdir -p app/src/main/assets/www
cp -R dist/. app/src/main/assets/www/
gradle --no-daemon :app:assembleDebug
```

APK debug:

`app/build/outputs/apk/debug/app-debug.apk`

Package ID: `com.rifthunter.survival.debug`.

## APK otomatis dari GitHub

Workflow **Build RIFT HUNTER Android Test APK** akan:
1. Memasang dependency web.
2. Memeriksa source.
3. Membundel Three.js dengan Vite.
4. Menyalin hasil web ke aset lokal Android.
5. Membuat APK debug landscape.
6. Mengunggah artifact bernama `RIFT-HUNTER-Android-Landscape-Debug`.

Buka tab [Actions](../../actions/workflows/android-debug.yml), pilih run terbaru yang berhasil, lalu unduh artifact APK.

## Kontrol uji coba

- Orientasi Android: landscape.
- Joystick kiri: berjalan.
- Tombol ZONA ON/OFF: tampilkan atau sembunyikan penanda spawn.
- Tombol TENGAH: kembali ke koordinat dunia 0,0.
- Keyboard WASD/arrow untuk preview web desktop.

## Batasan versi uji coba ini

Ini masih aplikasi uji lingkungan map, belum game penuh. Model Slime, AI pengejaran, HP, damage, XP, senjata, dan gelombang musuh belum dimasukkan. Data spawn zone sudah disiapkan untuk tahap integrasi Slime selanjutnya.

## Dokumentasi

- [Arsitektur lingkungan map](docs/ENVIRONMENT_MAP.md)
- [Aplikasi Android landscape](docs/ANDROID_TEST_APP.md)

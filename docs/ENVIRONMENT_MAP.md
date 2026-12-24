# Arsitektur Lingkungan Map — RIFT HUNTER

## 1. Prinsip dunia

Map tidak menggunakan ukuran dunia tetap. Dunia dibagi menjadi chunk persegi berukuran **32 × 32 unit**. Hanya chunk yang berada dekat pemain yang dibuat di memori.

Konfigurasi awal:
- Radius streaming: 2 chunk dari chunk pemain.
- Area aktif: 5 × 5 = 25 chunk.
- Koordinat dunia: X/Z tanpa batas praktis untuk gameplay normal.
- Penempatan dekorasi: deterministic berdasarkan koordinat chunk.
- Koordinat render: floating origin agar objek tetap dekat kamera.

## 2. Streaming chunk

Ketika pemain melewati batas chunk:
1. Tentukan koordinat chunk pemain menggunakan `Math.floor`.
2. Hitung origin render baru.
3. Geser group chunk yang masih aktif ke posisi relatif yang baru.
4. Buat chunk yang masuk ke area 5 × 5.
5. Hapus chunk yang sudah keluar dari area aktif dan lepaskan resource marker lokalnya.

Chunk tidak dibuat ulang seluruhnya setiap kali pemain melewati satu batas. Ini mengurangi lonjakan kerja CPU dan menjaga dekorasi tetap konsisten.

## 3. Lantai dan tekstur rumput

Lantai memakai `PlaneGeometry` dan `CanvasTexture` prosedural 1024 × 1024. Tekstur berisi:
- variasi warna hijau,
- bercak terang dan gelap,
- butir kecil permukaan tanah,
- guratan helai rumput,
- pengulangan tekstur yang seamless.

Tekstur dipakai oleh material roughness tinggi untuk mengurangi kilau yang tidak alami.

## 4. Dekorasi per chunk

Jumlah awal tiap chunk:
- 190 rumpun rumput 3D, masing-masing berupa 6 bilah melengkung;
- 8 batu sedang/besar;
- 19 kerikil;
- 7 semak low-poly yang tersusun dari beberapa lobus;
- 9 bunga kecil sebagai aksen.

Objek berulang memakai `THREE.InstancedMesh` agar draw call lebih hemat. Nilai posisi, rotasi, ukuran, dan warna dihasilkan dari seed chunk.

## 5. Zona spawn Slime

Chunk selain titik awal berpeluang memiliki satu zona spawn. Zona awal:
- **Verdant** — Green / Yellow; maksimum 5 Slime; respawn 7–11 detik.
- **Toxic** — Purple / Red; maksimum 4 Slime; respawn 9–13 detik.
- **Charged** — Blue / Electric; maksimum 4 Slime; respawn 8–12 detik.

Zona mempunyai radius, penanda lantai transparan, cincin, dan tiga kristal. Dekorasi alami dihindarkan dari ruang kosong di sekitar pusat zona.

`getActiveSpawnZones()` memberi data zona yang sedang aktif beserta koordinat dunia dan ID stabil. `findSpawnPoint()` membantu memilih posisi di dalam zona.

**Catatan:** zona spawn saat ini adalah fondasi data dan visual. AI Slime, collision, HP, dan respawn aktual belum menjadi bagian tahap map ini.

## 6. Kontrol dan kamera

- Kamera orthographic top-down dengan sedikit elevasi.
- Keyboard: WASD atau tombol panah.
- Android: joystick sentuh kiri.
- Zoom: scroll mouse/trackpad.
- Tombol Zona: tampil/sembunyikan visual spawn.
- Tombol Tengah: kembalikan pemain ke koordinat awal.

## 7. Performa dan kualitas

- Pixel ratio dibatasi sampai 1.5.
- Shadow map 1024 × 1024.
- Texture anisotropy dibatasi sampai 8.
- Maksimum 25 chunk berada aktif sekaligus.
- Instancing digunakan untuk objek lingkungan berulang.
- Three.js 0.180.0 dimuat melalui CDN import map, jadi koneksi internet diperlukan ketika halaman dibuka.

Angka objek, jarak kamera, pencahayaan, dan jumlah chunk merupakan nilai awal dan perlu diprofilkan pada perangkat Android sasaran.

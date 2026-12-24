# Arsitektur Lingkungan Map — RIFT HUNTER

## 1. Prinsip dunia

Map tidak memiliki ukuran tetap. Dunia dibagi menjadi chunk persegi 32 × 32 unit. Hanya chunk di sekitar pemain yang disimpan dalam memori.

Profil mobile portrait saat ini:
- Radius streaming: 1 chunk dari chunk pemain.
- Area aktif: 3 × 3 = 9 chunk.
- Koordinat dunia: X/Z terus bertambah selama sesi berjalan.
- Penempatan dekorasi: deterministik berdasarkan koordinat chunk.
- Floating origin: chunk aktif digeser relatif terhadap pemain agar posisi render tetap dekat kamera.

## 2. Streaming chunk

Ketika pemain melewati batas chunk:
1. Hitung chunk pemain menggunakan `Math.floor`.
2. Hitung origin render baru.
3. Geser group chunk yang masih aktif ke posisi relatif yang baru.
4. Buat hanya chunk baru yang masuk ke area 3 × 3.
5. Lepas chunk yang keluar dari area aktif.

Sistem tidak membangun ulang semua chunk ketika pemain bergerak. Ini mengurangi lonjakan kerja CPU dan menjaga dekorasi stabil.

## 3. Lantai dan rumput

Lantai memakai `PlaneGeometry` dan `CanvasTexture` prosedural 1024 × 1024:
- variasi warna hijau;
- bercak terang dan gelap;
- butir permukaan tanah;
- guratan helai rumput;
- pengulangan tekstur seamless.

Rumpun rumput 3D dibuat dari geometri bilah melengkung dan digambar menggunakan `InstancedMesh`.

## 4. Dekorasi per chunk — profil mobile

| Elemen | Jumlah per chunk |
|---|---:|
| Rumpun rumput | 112 |
| Batu | 5 |
| Kerikil | 12 |
| Semak | 4 |
| Bunga | 5 |

Pengurangan kepadatan objek dibuat untuk menjaga kestabilan pada Android. Model tetap mempertahankan variasi bentuk, ukuran, rotasi, dan warna.

## 5. Zona spawn Slime

Chunk selain area awal berpeluang memiliki satu zona spawn:
- **Verdant** — Green / Yellow; maksimum 5 Slime.
- **Toxic** — Purple / Red; maksimum 4 Slime.
- **Charged** — Blue / Electric; maksimum 4 Slime.

Zona memiliki radius, penanda lantai, cincin, dan tiga kristal. Dekorasi alami dihindarkan dari ruang kosong di dekat pusat zona.

API data:
- `getActiveSpawnZones()` memberi data zona aktif dengan ID stabil dan koordinat dunia.
- `findSpawnPoint()` memilih posisi kandidat di dalam zona.

Zona spawn saat ini adalah fondasi data dan visual. AI Slime, collision, HP, dan respawn aktual belum menjadi bagian build ini.

## 6. Pesawat pemain 2D bergaya 3D

Karakter humanoid diganti dengan aset gambar pesawat 2D yang memiliki tampilan metalik 3D:
- badan putih-biru berlapis, kokpit biru mengilap, sayap lebar, dan tiga semburan mesin;
- file WebP transparan lokal berukuran 128 × 158 piksel;
- gambar dipasang pada `PlaneGeometry` horizontal di bidang X/Z, bukan billboard vertikal;
- hidung pesawat menghadap ke atas layar saat diam;
- rotasi arah dihaluskan saat joystick atau keyboard mengubah arah gerak;
- animasi idle hanya memakai gerakan hover yang sangat kecil;
- satu bayangan kontak transparan sederhana menggantikan real-time shadow map;
- kanal alpha dibersihkan dari matte biru gelap agar tidak muncul bidang persegi;
- gerak memakai interpolasi kecepatan dan rotasi agar mulai, berhenti, serta belok lebih halus;
- tombol tahan NOS memberi dorongan 1,85× dan memperpanjang tiga jejak api mesin biru.

Model pesawat tidak dibuat dari banyak mesh atau rig tulang. Tekstur lokal dibundel oleh Vite sehingga aplikasi Android tidak membutuhkan CDN maupun unduhan runtime.

## 7. Performa Android

- 9 chunk aktif, bukan 25.
- Objek lingkungan berulang memakai instancing.
- Real-time shadow maps dimatikan.
- Bayangan pemain memakai lingkaran transparan sederhana.
- Antialiasing WebGL dimatikan untuk mengurangi beban GPU.
- Pixel ratio perangkat sentuh dibatasi sampai 1.15.
- WebView tidak menggunakan offscreen pre-raster.
- Three.js dibundel dalam APK agar runtime tidak diunduh dari CDN.

## 8. Kamera dan kontrol

- Kamera orthographic top-down dengan elevasi ringan.
- Android: orientasi portrait terkunci.
- Joystick kiri: gerak analog.
- ZONA: tampil/sembunyikan penanda spawn.
- TENGAH: reset karakter ke koordinat (0,0).
- Preview desktop: WASD / tombol panah dan scroll untuk zoom.

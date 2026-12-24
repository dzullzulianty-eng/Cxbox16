# RIFT HUNTER — Infinite Grass Map

Fondasi lingkungan untuk game top-down survival dengan karakter bayangan dan musuh Slime.

## Fitur tahap map

- Dunia infinite berbasis chunk 32 × 32 unit.
- Streaming 5 × 5 chunk di sekitar pemain.
- Rebase/floating origin dan penggunaan ulang chunk yang masih relevan.
- Tekstur rumput prosedural 1024 × 1024.
- Rumpun rumput 3D, batu, kerikil, semak, dan bunga.
- Tiga keluarga zona spawn: Verdant, Toxic, dan Charged.
- Data zona siap diintegrasikan dengan sistem spawn Slime.
- Kamera orthographic top-down.
- Keyboard dan joystick sentuh untuk Android.
- HUD koordinat dunia, jumlah chunk aktif, dan zona spawn.

## Menjalankan secara lokal

Cara paling sederhana adalah memakai server web statis dari folder repository, misalnya:

```bash
python -m http.server 8000
```

Lalu buka `http://localhost:8000`.

Three.js 0.180.0 dimuat dari jsDelivr melalui import map, jadi koneksi internet diperlukan.

## Kontrol

- PC: WASD atau tombol panah.
- Android: joystick layar kiri.
- Zoom: scroll mouse/trackpad.
- ZONA ON/OFF: tampilkan atau sembunyikan penanda spawn.
- TENGAH: kembalikan karakter ke koordinat awal.

## GitHub Pages

Workflow deploy tersedia di `.github/workflows/pages.yml`.

1. Buka **Settings → Pages** pada repository.
2. Pilih **GitHub Actions** sebagai Build and deployment source.
3. Push ke branch `main` atau jalankan workflow secara manual dari tab Actions.
4. Setelah workflow berhasil, buka URL Pages yang ditampilkan GitHub.

## Struktur

```text
.
├── .github/workflows/
│   ├── pages.yml
│   └── validate.yml
├── docs/
│   └── ENVIRONMENT_MAP.md
├── scripts/
│   └── validate-source.mjs
├── src/
│   └── main.js
├── index.html
└── style.css
```

## Tahap berikutnya

1. Tambahkan model Slime kecil, sedang, dan besar.
2. Hubungkan Slime ke zona spawn.
3. Implementasikan AI pengejaran, HP, collision, dan respawn.
4. Buat gelombang musuh dan scaling kesulitan.

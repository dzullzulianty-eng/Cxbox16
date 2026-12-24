# RIFT HUNTER — Infinite Map Foundation

Repository khusus untuk pengembangan game top-down survival **RIFT HUNTER**.

## Status awal

Repositori kosong telah diinisialisasi pada branch `main`. Fondasi map tahap 2 tersedia sebagai arsip ZIP terpisah di percakapan ini, tetapi arsip biner belum tersimpan di repository.

## Isi paket tahap 2

- Infinite chunk world dengan floating origin.
- Tekstur rumput prosedural resolusi tinggi.
- Rumpun rumput 3D, batu, kerikil, semak, dan bunga.
- Zona spawn Verdant, Toxic, dan Charged.
- Virtual joystick untuk kontrol sentuh.
- Skrip pengujian logika lingkungan dan koordinat.
- Dokumentasi arsitektur map.

## Menjalankan proyek setelah arsip diekstrak

```bash
npm install
npm run dev
```

Untuk build produksi:

```bash
npm run build
```

Untuk pemeriksaan:

```bash
npm test
```

## Roadmap

1. Masukkan source code tahap 2 ke repository.
2. Integrasikan Slime kecil, sedang, dan besar.
3. Tambahkan AI pengejaran, collision, HP, damage, dan XP.
4. Kembangkan variasi gelombang serta peningkatan kesulitan.

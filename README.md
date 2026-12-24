# RIFT HUNTER — Infinite Map Foundation

Repository ini menyimpan fondasi lingkungan map untuk game top-down survival **RIFT HUNTER**.

## Paket tahap 2

Arsip lengkap source code dapat ditemukan di:

- [Rift-Hunter-Environment-HD-Stage2.zip](./Rift-Hunter-Environment-HD-Stage2.zip)

Paket mencakup:
- Infinite chunk world dengan floating origin.
- Tekstur rumput prosedural resolusi tinggi.
- Rumpun rumput 3D, batu, kerikil, semak, dan bunga.
- Zona spawn Verdant, Toxic, dan Charged.
- Virtual joystick untuk kontrol sentuh.
- Skrip pemeriksaan logika lingkungan dan koordinat.
- Dokumentasi arsitektur map.

## Menjalankan proyek

Ekstrak ZIP, kemudian jalankan:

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

## Catatan

- Dunia dibuat per chunk di sekitar pemain; seluruh dunia tidak dimuat sekaligus.
- Penempatan dekorasi bersifat deterministik berdasarkan koordinat chunk.
- Zona spawn memiliki area kosong untuk memberi ruang bagi kemunculan dan pergerakan Slime.
- Build produksi perlu dijalankan di lingkungan dengan dependency tersedia. Workflow validasi disertakan di dalam paket.

## Roadmap berikutnya

1. Integrasi Slime kecil, sedang, dan besar.
2. AI pengejaran dan collision.
3. Sistem HP, damage, dan XP.
4. Variasi gelombang serta peningkatan kesulitan.

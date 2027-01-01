---
name: repo-readme
description: "Pemeliharaan README.md dan diagram SVG Unimal One. Use when an agent finishes a task or PR in this repository that might change documented behavior, features, architecture, requirements, commands, permissions, APIs, security posture, or release distribution."
allowed-tools: Read, Write, Edit, Glob, Grep
---
# repo-readme

Skill ini menjaga `README.md` dan `.github/assets/*.svg` tetap cocok dengan kode live. Baca skill ini **sebelum menyelesaikan tugas atau PR apa pun** di repositori ini, lalu catat keputusannya di ringkasan PR.

## Auto-trigger

Evaluasi setiap kali agen menyelesaikan perubahan kode, konfigurasi, dependensi, dokumentasi pendukung, atau rilis. Bandingkan daftar berkas yang berubah dengan matriks di bawah, lalu pilih `MUST UPDATE` atau `SKIP`. Keputusan ini wajib ditulis di ringkasan PR sebagai `README: Updated (<bagian>)` atau `README: N/A (<alasan singkat>)`.

## Matriks klasifikasi perubahan

| Perubahan | Keputusan | Yang harus disentuh |
| --- | --- | --- |
| Fitur ditambah, dihapus, diganti nama, atau berpindah status eksperimental ke stabil (dan sebaliknya) | MUST UPDATE | Baris tabel `## Kapabilitas` dan ringkasan pembuka bila relevan |
| Arsitektur, modul/package, protokol, mesin penyimpanan, pipeline, atau alur data berubah | MUST UPDATE | `README.md` **dan** `.github/assets/arch-*.svg` atau `flow-*.svg` yang bersangkutan (pasangan `-dark.svg` dan `-light.svg`) |
| SDK / API level / target ABI / platform / versi toolchain build berubah | MUST UPDATE | Tabel `## Spesifikasi dan Privasi`, badge versi/SDK bila relevan |
| API publik, perintah build/test, flag, kunci konfigurasi, env var, izin Android, atau format artefak rilis berubah | MUST UPDATE | `## Build dan Pengujian`, `<details>` konfigurasi, atau tabel spesifikasi |
| Garansi keamanan/privasi, alur autentikasi, enkripsi, telemetri, disclaimer, lisensi, atau atribusi berubah | MUST UPDATE | `> [!IMPORTANT]`, tabel privasi, `<details>` atribusi, dan teks terkait |
| Milestone rilis atau `versionName`/`versionCode` berubah | MUST UPDATE | Badge versi dan tautan catatan rilis |
| Refaktor internal tanpa perubahan perilaku, API, modul, maupun arsitektur | SKIP | Tidak ada |
| Perbaikan bug yang mengembalikan perilaku yang sudah didokumentasikan, kecuali menghapus batasan yang tercantum di `## Batasan yang diketahui` | SKIP | Tidak ada (kecuali batasan di README ikut berubah) |
| Format kode, komentar, rename variabel internal, update test-only, penyesuaian pixel/padding minor, atau bump patch dependency tanpa perubahan persyaratan | SKIP | Tidak ada |
| Catatan WIP, penyesuaian cache CI, atau chore | SKIP | Tidak ada |

Bila ragu apakah perubahan bersifat high-signal, baca `AGENTS.md` dan file yang berubah, lalu pilih `MUST UPDATE` dengan edit sesempit mungkin.

## Aturan edit bedah

1. Ubah **hanya bagian yang terpengaruh** di `README.md` dan SVG terkait. Jangan menulis ulang seluruh README untuk satu perubahan fakta.
2. Verifikasi ulang setiap perintah, path relatif, `#anchor`, badge, dan pasangan SVG `-dark.svg` + `-light.svg` lewat `<picture>` dengan `prefers-color-scheme`.
3. Pertahankan disclaimer tidak resmi, notice pihak ketiga, atribusi data RAMA, dan tautan dokumen yang sudah ada.
4. Untuk perubahan arsitektur, jaga diagram tetap memiliki `<= 9` node, satu aksen, satu `<style>` berisi CSS `@keyframes` murni, `@media (prefers-reduced-motion: reduce)`, frame statis yang tetap terbaca, dan palet dari `DESIGN.md` (`#FFFFFF`/`#F4F4F5`/`#EAEAEF`/`#111113`/`#0B6E4F` untuk Light; `#09090B`/`#141417`/`#232329`/`#FAFAFA`/`#34D399` untuk Dark).
5. Jalankan `.github/workflows/readme-guard.yml` secara lokal bila memungkinkan: XML valid, tanpa `<script>`/`foreignObject`/`on*=`/referensi eksternal, ukuran `<= 80 KB`, dan tanpa tautan rusak.

## Daftar periksa anti-slop

- Nol screenshot, video, GIF, `#gh-dark-mode-only`, atau emoji dekoratif.
- Maksimal 4-5 badge monokrom/brand-tinted; gunakan GitHub Alerts hanya bila memang perlu.
- Tulis factual dan spesifik dalam Bahasa Indonesia: tanpa pembuka basa-basi, tanpa kata kembung (*revolutionary*, *seamless*, *robust*), tanpa em-dash berlebih, tanpa kontras "bukan X, tapi Y".
- Teks di README tidak mengulang paragraf yang sama di dalam SVG. Visual menunjukkan alur; README menjelaskan detailnya.
- Nilai anti-slop target `>= 38/50` (rubrik 5 dimensi: Directness, Rhythm, Trust, Authenticity, Density).

## Format ringkasan PR

Tambahkan satu baris berikut di deskripsi PR:

- `README: Updated (<daftar bagian/SVG>)` bila matriks menentukan `MUST UPDATE`, atau
- `README: N/A (<alasan singkat>)` bila `SKIP`.

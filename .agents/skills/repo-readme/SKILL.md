---
name: repo-readme
description: "Pemeliharaan README.md dan diagram SVG Unimal One. Use when an agent finishes a task or PR in this repository that might change documented behavior, features, architecture, requirements, commands, permissions, APIs, security posture, or release distribution."
allowed-tools: Read, Write, Edit, Glob, Grep
---
# repo-readme

Skill ini menjaga `README.md` dan `.github/assets/*.svg` tetap cocok dengan kode live **dan** tetap berbicara dengan suara Unimal One yang sama. Baca skill ini **sebelum menyelesaikan tugas atau PR apa pun** di repositori ini, lalu catat keputusannya di ringkasan PR.

## Sidik jari identitas repositori (terkunci)

Jangan mengubah arsitektur visual atau suara ini saat menyunting sebagian kecil README.

| Elemen | Nilai tetap |
| --- | --- |
| Layout Archetype | **Epistolary / Intimate Letter**: surat pembuka yang napasnya pendek-panjang, garis folio pemisah, lead-in hangat di atas tabel teknis yang tajam, referensi padat di `<details>` |
| SVG Visual Motif | **Folio & pita penanda (bookmark)**: dua halaman berpenggaris, garis margin, pita hijau yang melayang pelan; `arch-*.svg` membaca seperti baris halaman (kanan, turun, kiri), `flow-*.svg` memakai bar pita pada gerbang persetujuan/PII |
| Palet Dark (`DESIGN.md`) | Canvas `#09090B`, surface `#141417`, hairline `#232329`, ink `#FAFAFA`, aksen Unimal Emerald `#34D399` |
| Palet Light (`DESIGN.md`) | Canvas `#FFFFFF`, surface `#F4F4F5`, hairline `#EAEAEF`, ink `#111113`, aksen Unimal Emerald `#0B6E4F` |
| Voice Persona | *bucin* yang pelit, puitis yang rendah suara, melankolis malam hari, bercampur presisi teknis. Tak pernah berteriak, tak pernah memohon bintang |
| Pronoun | Tanpa kata `aku` sama sekali di README. Aplikasi dibicarakan sebagai `Unimal One` atau `ia`, pembaca disapa `kamu`. Santai, dekat, tidak menggurui |
| Core Domain Metaphors | Rak skripsi yang ikut pulang ke SQLite; `resumptionToken` sebagai titik henti yang diingat; HTTPS-first dan PII Guard sebagai pertanyaan izin sebelum menyentuh NIM; `UNVERIFIED_DEFAULT` sebagai ketidakmauan mengarang nilai; `BootRescheduleReceiver` sebagai pengingat yang tetap datang |

### Contoh suara DO / DON'T

- **DO:** "Ia punya satu sifat yang agak keras kepala. Sebelum data meninggalkan perangkat, ia berhenti sebentar dan bertanya dulu."
- **DON'T:** "Aplikasi ini memberikan pengalaman aman yang menyeluruh dengan pendekatan modern." (kaku, mengembung, tak menyebut mekanisme apa pun)
- **DO:** "Kalau jaringan putus di tengah jalan, datestamp dan `resumptionToken` menyimpan titik henti itu supaya kamu tak mengulang dari awal."
- **DON'T:** "Sinkronisasi yang andal menemani setiap langkah belajarmu tanpa batas." (klise gombal, tak ada bukti di kode)
- **DO:** "Raknya tetap di sini, meski wifi-mu belum kembali."
- **DON'T:** "Terus berkarya, jangan menyerah, dan jangan lupa beri bintang!" (CTA robotik)

### Protect-list seam (jangan diratakan saat anti-slop)

Pemeriksaan anti-slop boleh membuang kebiasaan mesin, tapi **wajib mempertahankan** frasa bernapas berikut: sapaan `kamu`, kalimat pendek yang sengaja dijatuhkan setelah kalimat panjang, ironi pelit soal NIM, dan penutup sunyi yang mengulang metafora rak. Yang **tidak** dilindungi: `"bukan sekadar X, melainkan Y"`, `"yang mana"`, `"di mana"` sebagai kata ganti relatif, `"secara keseluruhan"`, `"setia menemani setiap langkahmu"`, em-dash berulang, dan pujian tanpa mekanisme.

## Auto-trigger

Evaluasi setiap kali agen menyelesaikan perubahan kode, konfigurasi, dependensi, dokumentasi pendukung, atau rilis. Bandingkan daftar berkas yang berubah dengan matriks di bawah, lalu pilih `MUST UPDATE` atau `SKIP`. Keputusan ini wajib ditulis di ringkasan PR sebagai `README: Updated (<bagian>)` atau `README: N/A (<alasan singkat>)`.

## Matriks klasifikasi perubahan

| Perubahan | Keputusan | Yang harus disentuh |
| --- | --- | --- |
| Fitur ditambah, dihapus, diganti nama, atau berpindah status eksperimental ke stabil (dan sebaliknya) | MUST UPDATE | Baris tabel `## Isi raknya` dan `## Surat pembuka` bila relevan |
| Arsitektur, modul/package, protokol, mesin penyimpanan, pipeline, atau alur data berubah | MUST UPDATE | `README.md` **dan** `.github/assets/arch-*.svg` atau `flow-*.svg` yang bersangkutan (pasangan `-dark.svg` dan `-light.svg`) |
| SDK / API level / target ABI / platform / versi toolchain build berubah | MUST UPDATE | Tabel `## Yang kujaga`, badge versi/SDK bila relevan |
| API publik, perintah build/test, flag, kunci konfigurasi, env var, izin Android, atau format artefak rilis berubah | MUST UPDATE | `## Membangun dari sini`, `<details>` konfigurasi, atau tabel spesifikasi |
| Garansi keamanan/privasi, alur autentikasi, enkripsi, telemetri, disclaimer, lisensi, atau atribusi berubah | MUST UPDATE | `> [!IMPORTANT]`, tabel privasi, `<details>` atribusi, dan teks terkait |
| Milestone rilis atau `versionName`/`versionCode` berubah | MUST UPDATE | Badge versi dan tautan catatan rilis |
| Refaktor internal tanpa perubahan perilaku, API, modul, maupun arsitektur | SKIP | Tidak ada |
| Perbaikan bug yang mengembalikan perilaku yang sudah didokumentasikan, kecuali menghapus batasan yang tercantum di `## Yang belum beres` | SKIP | Tidak ada (kecuali batasan di README ikut berubah) |
| Format kode, komentar, rename variabel internal, update test-only, penyesuaian pixel/padding minor, atau bump patch dependency tanpa perubahan persyaratan | SKIP | Tidak ada |
| Catatan WIP, penyesuaian cache CI, atau chore | SKIP | Tidak ada |

Bila ragu apakah perubahan bersifat high-signal, baca `AGENTS.md` dan file yang berubah, lalu pilih `MUST UPDATE` dengan edit sesempit mungkin.

## Aturan edit bedah

1. Ubah **hanya bagian yang terpengaruh** di `README.md` dan SVG terkait. Jangan menulis ulang seluruh surat untuk satu perubahan fakta.
2. Verifikasi ulang setiap perintah, path relatif, `#anchor`, badge, dan pasangan SVG `-dark.svg` + `-light.svg` lewat `<picture>` dengan `prefers-color-scheme`.
3. Pertahankan disclaimer tidak resmi, notice pihak ketiga, atribusi data RAMA, dan tautan dokumen yang sudah ada.
4. **Badge di dalam `<p align="center">` wajib memakai `<img src="...">` HTML**, bukan `![alt](url)` Markdown. GitHub memperlakukan `<p>` sebagai HTML block sehingga Markdown di dalamnya tidak di-parse.
5. Untuk perubahan arsitektur, jaga diagram tetap memiliki `<= 9` node, satu aksen, satu `<style>` berisi CSS `@keyframes` murni, `@media (prefers-reduced-motion: reduce)`, frame statis yang tetap terbaca, dan 5 hex palet dari tabel di atas. `divider-*.svg` dipakai maksimal 2 kali.
6. Jalankan `.github/workflows/readme-guard.yml` secara lokal bila memungkinkan: XML valid, tanpa `<script>`/`foreignObject`/`on*=`/referensi eksternal, ukuran `<= 80 KB`, dan tanpa tautan rusak.

## Daftar periksa editorial

- Nol screenshot, video, GIF, `#gh-dark-mode-only`, atau emoji dekoratif. Maksimal 4-5 badge `flat-square` senada.
- Slop-strip: buang klise gombal, kalke birokratis, buzzword, kontras "bukan X, tapi Y", dan em-dash berulang. **Lindungi** sapaan `kamu`, kata ganti `ia` untuk aplikasi, dan metafora rak dari pembersihan berlebih (protect-list seam).
- Uji baca pelan: kalau satu kalimat terasa memalukan atau kaku dibaca di jam 2 pagi, perbaiki.
- Claim ledger: setiap angka, versi, perintah, izin, dan janji keamanan harus bisa ditunjuk ke berkas live. Tak boleh mengarang selector, nilai, atau metrik.
- Rubrik 5 dimensi (1–10 tiap dimensi, target `>= 40/50`, minimum `38/50`): Soul & Authentic Emotion, Project-Specific Metaphor Fit, Natural Non-Formal Indonesian Flow, Technical Accuracy & Scanability, Structural & Visual Distinctiveness.
- Visual menunjukkan alur; README menjelaskan detailnya. Jangan mengulang paragraf yang sama di kotak SVG.

## Format ringkasan PR

Tambahkan satu baris berikut di deskripsi PR:

- `README: Updated (<daftar bagian/SVG>)` bila matriks menentukan `MUST UPDATE`, atau
- `README: N/A (<alasan singkat>)` bila `SKIP`.

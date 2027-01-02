# Repository Rules & Conventions

## Wajib Header Lisensi + Catatan Dev Santai

Setiap file sumber baru maupun yang dimodifikasi signifikan di repositori ini **wajib** memuat header lisensi **Apache-2.0** dengan copyright **`2027 Sikik AAAA x CPPxCBBxADB`** serta 1–2 kalimat catatan dev bergaya bahasa gaul anak muda Indonesia yang kontekstual dengan isi file aslinya.

### 1. File `.kt` dan `.java`
Taruh blok lisensi di baris paling atas (di atas `@file:` jika ada dan di atas `package`), lalu taruh catatan dev KDoc tepat di bawah baris `package`:

```kotlin
/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.contoh

/**
 * <1-2 kalimat catatan santai kontekstual sesuai isi file asli.>
 */
```

### 2. File `.kts` (Gradle)
Gabungkan lisensi dan catatan dev di bagian paling atas file:

```kotlin
/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 *
 * <1-2 kalimat catatan santai kontekstual sesuai isi file asli.>
 */
```

### 3. File `.xml`
Taruh komentar tepat di bawah deklarasi `<?xml ...?>` (atau di baris paling atas bila tidak ada prolog XML):

```xml
<!--
  @license
  Copyright 2027 Sikik AAAA x CPPxCBBxADB
  SPDX-License-Identifier: Apache-2.0

  <1-2 kalimat catatan santai kontekstual sesuai isi file asli.>
-->
```

### Aturan Gaya Catatan Dev
- Wajib baca isi file (class, fungsi, XML tag, atau alur utamanya) sebelum menulis catatan; jangan mengarang dari nama file saja.
- Pakai gaya santai anak muda Indonesia yang natural dan bervariasi (tidak kaku, tidak memaksakan banyak slang dalam satu kalimat, hindari pembuka klise berulang seperti `"Si tukang..."` atau `"Pahlawan di balik..."`).
- Jangan duplikasi header pada file yang sudah memuat `SPDX-License-Identifier`.

### Cakupan & Pengecualian
- **Wajib:** Semua `.kt`, `.java`, `.xml` di `app/src/`, plus `build.gradle.kts`, `settings.gradle.kts`, dan `app/build.gradle.kts`.
- **Dikecualikan:** `build/`, `.gradle/`, `.idea/`, `gradle/wrapper/`, `gradlew`, `gradlew.bat`, file `.json`, `.properties`, `.pro`, `.toml`, aset di `app/src/main/assets/`, dan file biner.

## Pemisahan Data Contoh Sintetis
- Sumber live eksternal (Jurnal multi-sumber, Open Data/World Bank/BPS/WHO, RSS Berita, dan RAMA live) tidak boleh dipalsukan — hanya preset kueri asli.
- Data sintetis hanya untuk alat analisis lokal, wajib ditempatkan di `app/src/main/assets/samples/` (total `<= 1 MB`), memakai pengenal fiktif, diproses mesin komputasi asli, berlabel jelas, terisolasi dari data user, dan menyertakan penanda saat dikirim ke AI maupun opsi watermark pada ekspor grafik.

## Pemeliharaan README Otomatis (Wajib Dievaluasi)
- Setiap agen yang membaca, menyunting, atau menyelesaikan PR di repositori ini wajib memuat dan mengevaluasi [`.agents/skills/repo-readme/SKILL.md`](.agents/skills/repo-readme/SKILL.md), termasuk sidik jari suara dan matriks `MUST UPDATE` / `SKIP` di dalamnya.
- Bila perubahan menyangkut fitur, arsitektur, SDK/ABI, perintah build/test, izin, keamanan/privasi, disclaimer, lisensi, atau artefak rilis, perbarui `README.md` dan pasangan `.github/assets/*-dark.svg` + `*-light.svg` yang terpengaruh **di commit/PR yang sama**, dengan tetap menjaga suara percakapan Medan sehari-hari dari skill (percakapan langsung lowercase ala penutur Medan persis percakapan sehari-hari, dibuka dengan sapaan bujang tanpa pengenalan aplikasi dan tanpa klaim promosi, manfaat hanya sebagai pengalaman penutur berverba ku-, prosa nunjuk-saja yaitu tidak menjelaskan isi aplikasi maupun mekanisme internal karena tidak ada bagian fitur di README sama sekali dan gambar SVG dan animasinya wajib tetap tampil di README (hero, arch, flow, zona, jendela, divider) dan jangan dihapus dari README, dan fakta tinggal di tabel spesifikasi, gambar, kode, dan dokumen tautan, paling banyak satu sampai dua kalimat chat berantai koma per bagian, paragraf dinding dan layout per topik dilarang, ejaan chat bebas (jan, gausa, gada, kek, sampek, la, loh) dan verba ku- chat (kutulis, kujaga, kubuka) sah dipakai, sapaan `bujang` paling banyak empat kali di putaran obrolan, `kau`/`ko` hanya di pertanyaan langsung paling banyak dua kali dan vocative `wak` paling banyak satu kali di caption, register peringatan teman dan seruan kasar ringan situasional (bodat, bapakmu, sialan, bangsat, keparat, kampret, semak, paok) sah selama kena situasi atau diri sendiri, tidak menghina orang, dan tanpa SARA, kata `awak`, `kamu`, dan `aku` utuh nol, heading dan sel tabel lowercase telegrafis tanpa menghilangkan fakta, emosi situasional banal dengan fronting di puncak, partikel hemat hanya di puncak emosi, `tak` dan `nggak` bergantian natural, kata kerja chat bebas dipakai, tanpa adegan, slogan, pola formal manual, kapitalisasi formal di prosa, atau suasana dramatis/puitis, aplikasi disebut `Unimal One` atau aplikasi ini, blak-blakan tapi aman tanpa makian berat dan SARA) dan palet `DESIGN.md`.
- Perubahan internal trivial dengan perilaku terdokumentasi yang sama tidak perlu mengubah README; catat `README: N/A (<alasan>)` di ringkasan PR.
- Prosa README dan teks SVG dilarang memakai kata `aku` utuh dan titik dua malas. Gerak SVG terkunci di skill lewat `transform-box: fill-box` dan easing `cubic-bezier(0.37, 0, 0.63, 1)`, jadi jangan menggantinya dengan linear atau asal cepat tanpa memperbarui skill di PR yang sama.
- Aturan ini melengkapi, tidak menggantikan, aturan header lisensi dan isolasi data sintetis di atas.

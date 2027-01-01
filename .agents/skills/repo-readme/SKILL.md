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
| SVG Visual Motif | **Folio & pita penanda (bookmark)**: dua halaman berpenggaris, garis margin, pita hijau yang melayang pelan; seluruh suite kini memakai kanvas rapat `720` lebar (audit v11) dengan isi mengisi bidang, bukan kanvas `960` yang kotaknya mengecil di tengah. `arch-*.svg` `720x920` dan `flow-*.svg` `720x972` adalah satu kolom vertikal yang dibaca dari atas ke bawah dengan kartu selebar `552`, ikon chip di kiri tiap kartu dan nomor urut di kanan atas, `flow-*.svg` memakai bar gerbang di antara chip dan judul pada node persetujuan/PII. `hero-*.svg` adalah poster `720x620` dengan emblem folio di atas, orbit enam titik pastel radius `138`, wordmark, dan empat chip ringkasan di bawah. `katalog-*.svg` adalah kisi kartu dua kolom `720x856` berisi ikon, judul, dua baris isi, dan label tag. `relwaktu-*.svg` adalah garis waktu berselang `720x1016` dengan jam analog di kepalanya. `jendela-*.svg` adalah adegan jendela malam tanpa teks `720x520` dengan fasad penuh berisi jendela menyala. `zona-*.svg` adalah peta zona berlapis `720x1100` dengan kartu berikon dan label tepi antar zona, `kompas-*.svg` adalah dial kompas `720x760` dengan jarum berayun, huruf mata angin di luar dial, dan `laci-*.svg` adalah bingkai ponsel `720x880` berisi kisi ikon aplikasi plus strip ringkasan. `divider-*.svg` adalah garis `720x36` bersusun enam warna pastel. Topologi tiap aset wajib berbeda bentuk dasarnya, dilarang mengulang pola aset lain. Setiap teks wajib diukur lebarnya dengan metrik font paling lebar (DejaVu, faktor aman `1.14`) sebelum digambar dan wajib muat di dalam kotaknya dengan bantalan sekurangnya `12` unit, jarak antar baris teks dalam satu kartu sekurangnya `1.35` kali ukuran huruf baris bawahnya, dan tidak ada teks yang menempel pada tepi kartu, label jalur, atau elemen animasi mana pun |
| Palet Pastel Light (SVG README) | Canvas krem lembut `#FCF8F1`, node putih pucat `#FFFFFF`, hairline pasir `#EADBC6`, tinta espresso hangat `#544E42`, aksen sage lembut `#5E9C7F`. Teks sekunder memakai tinta yang sama pada opacity `0.85` |
| Palet Pastel Dark (SVG README) | Canvas slate lembut `#272D30`, surface `#333C40`, hairline `#475358`, tinta mutiara hangat `#F3EEE3`, aksen mint pastel `#A9D9BC`. Teks sekunder memakai tinta yang sama pada opacity `0.82` |
| Catatan palet aplikasi | Tema aplikasi di `DESIGN.md` tidak berubah. Palet pastel di atas hanya untuk imagery README supaya nyaman dilihat lama di layar HP maupun laptop. Warna badge mengikuti keluarga yang sama, sage badge `#43785D` dan tinta badge `#544E42` |
| Keluarga pastel node | Enam keluarga pastel lembut yang ditugaskan berurutan per node, tint sangat pucat untuk isi node dan titik jenuh lembut untuk aksennya. Light berurutan sage tint `#E4F0E8` titik `#5E9C7F`, sky `#E1EEF7` titik `#5B97BC`, butter `#FAF0D7` titik `#C79A3B`, peach `#FBEAD9` titik `#DE9A6B`, lavender `#ECE8F8` titik `#9B8CD4`, rose `#F9E4EA` titik `#D4879F`. Dark berurutan sage `#33423B` titik `#A9D9BC`, sky `#2F3D47` titik `#A5CDE8`, butter `#453F2E` titik `#EBCB8B`, peach `#473A30` titik `#F2BE9C`, lavender `#3B3648` titik `#C3B7EC`, rose `#45333B` titik `#EEB3C4`. Urutan arch adalah sage, sky, butter, peach, lavender, rose. Urutan flow adalah sky, butter, peach, lavender, rose, sage. Warna paket, jejak, denyut konektor, titik masuk, garis bawah judul, tepian node, nomor urut, dan glow selalu mengikuti keluarga node tujuan, bukan warna lain. Batas warna kini adalah netral terkunci ditambah enam keluarga ini, bukan lagi lima hex total, dan tidak boleh menambah keluarga ketujuh tanpa memperbarui baris ini |
| Ukuran huruf untuk layar HP | Judul header `30px` dan subjudul header `20px`, judul node `27-28px`, subjudul node `18-19px`, isi kartu katalog `18px` dengan judul kartu `25px`, isi kartu zona `18px` dengan judul dua baris `23px`, label jalur dan label tepi `15-17px`, legenda `14px`, pada viewBox `720` sehingga di layar HP `360px` huruf isi terbaca sekitar `9px` dan judul sekitar `12-14px`. Wordmark hero `68px`, subjudulnya `22px`, dan label kanan atas `15px`. Aturan tata letak layar ikut terkunci, diagram dilarang melebar horizontal lebih dari satu kolom node karena pada layar HP 360px bentuk landascape menyusut ke sekitar sepertiganya dan hurufnya mati. Bila alur baru muncul, susun vertikal dari atas ke bawah, jangan mengecilkan huruf demi menambah kata, pendekkan teksnya. Di `README.md` lebar tampil mengikuti aspek baru tiap aset (hero `720`, jendela `800`, arch dan flow dan zona `660`, katalog `680`, kompas `700`, laci `620`, relwaktu `640`) supaya posternya tidak membanjiri layar laptop, sementara di HP semuanya tetap mengikuti lebar kolom |
| Voice Persona | *bucin* yang pelit, puitis yang rendah suara, melankolis malam hari, bercampur presisi teknis. Tak pernah berteriak, tak pernah memohon bintang |
| Pronoun | Tanpa kata `aku` sama sekali di README. Aplikasi dibicarakan sebagai `Unimal One` atau `ia`, pembaca disapa `kamu`. Santai, dekat, tidak menggurui |
| Titik dua prosa | Dilarang di semua kalimat manusiawi README dan teks SVG (`Fitur utama`, `Catatan`, `Singkatnya` lalu titik dua). Titik dua hanya boleh hidup di URL, blok kode, inline code, YAML, dan sintaks mesin. Jam ditulis dengan titik, misalnya `02.00` |
| Emotion-to-Motion Spec | Napas malam yang pelan. Paket `arch-*.svg` dan `flow-*.svg` berjalan menurun di dalam satu kolom `8s` dengan `cubic-bezier(0.37, 0, 0.63, 1)` dan stagger lewat persentase keyframes, arch menempuh rel kiri sejauh `610px` selama `14s` dan flow menempuh `240px` per lajur selama `7s`, manik tiba di titik masuk node berikutnya dan titik masuknya berdenyut bergantian lewat jeda negatif berurutan, bukan serentak. Manik folio `bead` melayang `9s` di hero dan `16s` di divider dengan easing yang sama. Pita penanda `drift` naik turun `6s ease-in-out` sejauh `7px`. Tanda margin `breathe` berdenya `4s ease-in-out` hanya lewat opacity. Lapisan gerak yang diperkaya wajib tetap sinkron per lompatan lewat persentase keyframes yang sama, paket `p` yang memanjang `scale(1, 1.45)` saat berjalan, ring `r`, glow `g`, denyut konektor `w`, denyutan titik masuk `s`, garis bawah judul node `u` yang menyapu dari kosong ke penuh lalu memudar di akhir siklus, dan tepian node tujuan `b` yang menyala sage sesaat. Hero mendapat lukisan tinta halaman `drawL`, `drawR`, dan `drawS` selama `12s` dengan dash hanya di dalam keyframes sehingga frame statis dan reduced-motion tetap utuh, halo aksen yang bernapas `6s` di belakang emblem, empat mote ambient berdenyut bergantian, pita penanda yang ikut bergoyang `rotate(1.3deg)`, manik kedua yang berjalan berlawanan arah pada garis folio tengah, dan tanda margin `tw` yang berkedip bergiliran. Divider memakai ekor komet dari tiga manik dengan jeda negatif. Tanda tangan kreasi terakhir yang terkunci adalah orbit mote `orbit` selama `28s linear` mengelilingi emblem hero pada radius `138px`, garis bawah wordmark `wuline` yang menyapu sinkron dengan lukisan tinta `12s`, ekor jejak paket `pt` dan `ptt` di belakang paket utama diagram, nomor urut node `01` sampai `06` dalam lingkaran di pojok kanan atas tiap node, dan kunang-kunang berlian `spark` di divider. Kartu katalog `cardlift` terangkat `7px` bergelombang dengan jeda negatif berurutan dan titiknya `carddot` berdenyut seirama. Rel waktu memakai jarum jam `handH` selama `48s` dan `handM` selama `12s` linear mengelilingi pusat jam dari baut awal jam `10.10` yang tergambar di frame statis, manik relnya menempuh `534px` dalam `14s`, dan titik acaranya membesar sesaat lewat keyframes `evdot` dengan jeda negatif berurutan. Jendela malam memakai jendela menyala `win` berdenyut `5s` dengan jeda negatif berbeda, bintang `star`, bulan `moon` yang melayang `8s`, bintang jatuh `shoot` yang hanya melintas sesaat tiap `11s`, dan spanduk atap `sway` bergoyang dari poros atasnya. Zona memakai paket antar zona `zpacket` yang turun melewati celah antar panel selama `8s` dalam dua fase bergantian, kompas memakai jarum `needle` berayun enam belas derajat selama `7s` dan kartu arah `compcard` terangkat bergantian, laci memakai ubin `tilep` membesar sangat pelan bergantian dan titik dock `dockdot`. Glif ikon digambar sendiri sebagai garis sederhana di dalam chip keluarga pastelnya, satu jenis glif per kartu dan tidak ada dua kartu dalam satu aset yang memakai glif yang sama. Semua kelas yang bertransform wajib memakai `transform-box: fill-box; transform-origin: center;` di dalam `<g>` statis, dan semua kelas gerak baru wajib masuk daftar nonaktif di blok `prefers-reduced-motion` |
| Core Domain Metaphors | Rak skripsi yang ikut pulang ke SQLite; `resumptionToken` sebagai titik henti yang diingat; HTTPS-first dan PII Guard sebagai pertanyaan izin sebelum menyentuh NIM; `UNVERIFIED_DEFAULT` sebagai ketidakmauan mengarang nilai; `BootRescheduleReceiver` sebagai pengingat yang tetap datang |

### Contoh suara DO / DON'T

- **DO:** "Ia punya satu sifat yang agak keras kepala. Sebelum data meninggalkan perangkat, ia berhenti sebentar dan bertanya dulu."
- **DON'T:** "Aplikasi ini memberikan pengalaman aman yang menyeluruh dengan pendekatan modern." (kaku, mengembung, tak menyebut mekanisme apa pun)
- **DO:** "Kalau jaringan putus di tengah jalan, datestamp dan `resumptionToken` menyimpan titik henti itu supaya kamu tak mengulang dari awal."
- **DON'T:** "Sinkronisasi yang andal menemani setiap langkah belajarmu tanpa batas." (klise gombal, tak ada bukti di kode)
- **DO:** "Raknya tetap di sini, meski wifi-mu belum kembali."
- **DON'T:** "Terus berkarya, jangan menyerah, dan jangan lupa beri bintang!" (CTA robotik)
- **DO:** "Tanpa jawabanmu, tidak ada yang berangkat." (kalimat mengalir, tanpa titik dua prosa)
- **DON'T:** "Yang perlu kamu tahu: NIM tidak pernah dikirim ke AI." (titik dua malas, bunyinya seperti formulir)

### Protect-list seam (jangan diratakan saat anti-slop)

Pemeriksaan anti-slop boleh membuang kebiasaan mesin, tapi **wajib mempertahankan** frasa bernapas berikut: sapaan `kamu`, kalimat pendek yang sengaja dijatuhkan setelah kalimat panjang, ironi pelit soal NIM, dan penutup sunyi yang mengulang metafora rak. Yang **tidak** dilindungi: `"bukan sekadar X, melainkan Y"`, `"yang mana"`, `"di mana"` sebagai kata ganti relatif, `"secara keseluruhan"`, `"setia menemani setiap langkahmu"`, em-dash berulang, dan pujian tanpa mekanisme.

## Auto-trigger

Evaluasi setiap kali agen menyelesaikan perubahan kode, konfigurasi, dependensi, dokumentasi pendukung, atau rilis. Bandingkan daftar berkas yang berubah dengan matriks di bawah, lalu pilih `MUST UPDATE` atau `SKIP`. Keputusan ini wajib ditulis di ringkasan PR sebagai `README: Updated (<bagian>)` atau `README: N/A (<alasan singkat>)`.

## Matriks klasifikasi perubahan

| Perubahan | Keputusan | Yang harus disentuh |
| --- | --- | --- |
| Fitur ditambah, dihapus, diganti nama, atau berpindah status eksperimental ke stabil (dan sebaliknya) | MUST UPDATE | Baris tabel `## Isi rak ini` dan `## Malam yang belum selesai` bila relevan |
| Arsitektur, modul/package, protokol, mesin penyimpanan, pipeline, atau alur data berubah | MUST UPDATE | `README.md` **dan** `.github/assets/arch-*.svg`, `flow-*.svg`, `katalog-*.svg`, `relwaktu-*.svg`, atau `jendela-*.svg`, `zona-*.svg`, `kompas-*.svg`, atau `laci-*.svg` yang bersangkutan (pasangan `-dark.svg` dan `-light.svg`) |
| SDK / API level / target ABI / platform / versi toolchain build berubah | MUST UPDATE | Tabel `## Hal-hal yang dijaga`, badge versi/SDK bila relevan |
| API publik, perintah build/test, flag, kunci konfigurasi, env var, izin Android, atau format artefak rilis berubah | MUST UPDATE | `## Dari sini kamu bisa merakitnya`, `<details>` konfigurasi, atau tabel spesifikasi |
| Garansi keamanan/privasi, alur autentikasi, enkripsi, telemetri, disclaimer, lisensi, atau atribusi berubah | MUST UPDATE | `> [!IMPORTANT]`, tabel privasi, `<details>` atribusi, dan teks terkait |
| Milestone rilis atau `versionName`/`versionCode` berubah | MUST UPDATE | Badge versi dan tautan catatan rilis |
| Refaktor internal tanpa perubahan perilaku, API, modul, maupun arsitektur | SKIP | Tidak ada |
| Perbaikan bug yang mengembalikan perilaku yang sudah didokumentasikan, kecuali menghapus batasan yang tercantum di `## Yang belum selesai` | SKIP | Tidak ada (kecuali batasan di README ikut berubah) |
| Format kode, komentar, rename variabel internal, update test-only, penyesuaian pixel/padding minor, atau bump patch dependency tanpa perubahan persyaratan | SKIP | Tidak ada |
| Catatan WIP, penyesuaian cache CI, atau chore | SKIP | Tidak ada |

Bila ragu apakah perubahan bersifat high-signal, baca `AGENTS.md` dan file yang berubah, lalu pilih `MUST UPDATE` dengan edit sesempit mungkin.

## Aturan edit bedah

1. Ubah **hanya bagian yang terpengaruh** di `README.md` dan SVG terkait. Jangan menulis ulang seluruh surat untuk satu perubahan fakta.
2. Verifikasi ulang setiap perintah, path relatif, `#anchor`, badge, dan pasangan SVG `-dark.svg` + `-light.svg` lewat `<picture>` dengan `prefers-color-scheme`.
3. Pertahankan disclaimer tidak resmi, notice pihak ketiga, atribusi data RAMA, dan tautan dokumen yang sudah ada.
4. **Badge di dalam `<p align="center">` wajib memakai `<img src="...">` HTML**, bukan `![alt](url)` Markdown. GitHub memperlakukan `<p>` sebagai HTML block sehingga Markdown di dalamnya tidak di-parse.
5. Untuk perubahan arsitektur, jaga diagram tetap memiliki `<= 9` node, satu aksen, satu `<style>` berisi CSS `@keyframes` murni, `@media (prefers-reduced-motion: reduce)`, frame statis yang tetap terbaca, dan warna hanya dari netral terkunci ditambah enam keluarga pastel di tabel di atas. `divider-*.svg` dipakai maksimal 2 kali, dan bila warna inline ditambahkan ke elemen yang sudah punya atribut `style`, tulis ulang atribut itu sebagai satu style utuh agar tidak ada atribut ganda.
6. Jalankan `.github/workflows/readme-guard.yml` secara lokal bila memungkinkan: XML valid, tanpa `<script>`/`<animate>`/`foreignObject`/`on*=`/referensi eksternal, ukuran `<= 80 KB`, semua kelas bertransform memakai `transform-box: fill-box; transform-origin: center;` di dalam `<g>` statis, dan tanpa tautan rusak. Peringatan suara prosa di workflow bersifat saran (`::warning::`), bukan pemblokir, tetapi README yang diserahkan tetap wajib nol `aku` dan nol titik dua prosa.
7. Render SVG dengan renderer headless bila tersedia (misalnya `resvg-py` lewat `font_files` font repo) pada latar terang dan gelap, lalu perbaiki tabrakan teks, garis yang menembus node, atau kontras lemah sebelum menyerahkan PR. Jangan pernah menanam teks di `<desc>` dan `aria-label` dengan titik dua.

## Daftar periksa editorial

- Nol screenshot, video, GIF, `#gh-dark-mode-only`, atau emoji dekoratif. Maksimal 4-5 badge `flat-square` senada.
- Nol kata `aku` utuh (`\baku\b` di luar kode dan URL) dan nol titik dua di prosa README maupun teks SVG, termasuk `<title>`, `<desc>`, dan `aria-label`.
- Slop-strip: buang klise gombal, kalke birokratis, buzzword, kontras "bukan X, tapi Y", dan em-dash berulang. **Lindungi** sapaan `kamu`, kata ganti `ia` untuk aplikasi, dan metafora rak dari pembersihan berlebih (protect-list seam).
- Uji baca pelan: kalau satu kalimat terasa memalukan atau kaku dibaca tengah malam, perbaiki sampai bernapas alami.
- Claim ledger: setiap angka, versi, perintah, izin, dan janji keamanan harus bisa ditunjuk ke berkas live. Tak boleh mengarang selector, nilai, atau metrik.
- Rubrik 6 dimensi (1–10 tiap dimensi, target `>= 50/60`, minimum `46/60`): Nyawa dan kedalaman sastra (majas tumbuh dari mekanisme repo), Keterikatan konteks proyek (gagal bila nama repo ditukar), Kewajaran bahasa Indonesia non-formal (nol kalke, nol `aku`, nol titik dua prosa), Kejelasan teknis dan kejujuran fakta, Kualitas gerak dan seni SVG (easing pelan, `transform-box`, Light/Dark berimbang), Keunikan identitas (tak terasa kloningan repo lain).
- Visual menunjukkan alur; README menjelaskan detailnya. Jangan mengulang paragraf yang sama di kotak SVG.

## Catatan audit referensi

Sembilan belas repo referensi sudah diklon dangkal (`--depth 1`) untuk upgrade terakhir, `LICENSE`/`NOTICE` diperiksa lebih dulu di tiap repo, dan tidak ada kode, TS runtime, atau artwork pihak ketiga yang disalin. Puisi tinta di atas kertas dari `JDhruv14/line-art-animation` diterjemahkan bersih menjadi CSS murni di SVG mandiri, pola gerbang kualitas dari `coolbat/anidiagram` dan daftar periksa `bybit-exchange/svg-diagram` dipakai sebagai disiplin tata letak, dan pemetaan emosi ke gerak dari `LottieFiles/motion-design-skill` dipakai untuk memilih durasi serta easing. Folder clone di `/tmp/readme-design-refs/` wajib dihapus setelah audit selesai.

## Format ringkasan PR

Tambahkan satu baris berikut di deskripsi PR:

- `README: Updated (<daftar bagian/SVG>)` bila matriks menentukan `MUST UPDATE`, atau
- `README: N/A (<alasan singkat>)` bila `SKIP`.

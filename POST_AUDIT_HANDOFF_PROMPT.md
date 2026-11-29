# Ketentuan Pasca-Audit & Panduan Estafet Lintas Akun — KOSIN

Dokumen ini menjadi **aturan kerja wajib** bagi setiap sesi / akun AI yang melanjutkan pekerjaan setelah audit selesai, agar hasil audit dan progres perbaikan selalu terdokumentasi rapi dalam format **Markdown (`.md`)** dan **HTML siap PDF (`.html`)**, tanpa tumpang tindih atau kehilangan konteks saat kuota akun habis.

---

## 1. Arsitektur 3 Dokumen Tetap di Root Proyek

| Dokumen | Sifat | Fungsi Utama |
| :--- | :---: | :--- |
| [QA_AUDIT_REPORT.md](./QA_AUDIT_REPORT.md) & [QA_AUDIT_REPORT.html](./QA_AUDIT_REPORT.html) | **Tetap (Acuan Baku)** | Daftar sumber kebenaran seluruh temuan audit (`BUG-01..15`, `SEC-01..15`, `SYNC-01..10`, `UI-01..13`, `ERR-01..05`, dan `BLK-06`). |
| [HASIL_PERBAIKAN_AUDIT.md](./HASIL_PERBAIKAN_AUDIT.md) & [HASIL_PERBAIKAN_AUDIT.html](./HASIL_PERBAIKAN_AUDIT.html) | **Hidup (Diperbarui per Batch)** | Buku induk progres perbaikan (*single living ledger*): mencatat histori tiap sesi/commit, **Matriks Status 58 Temuan**, rincian file diubah, bukti verifikasi, dan titik estafet berikutnya. |
| [POST_AUDIT_HANDOFF_PROMPT.md](./POST_AUDIT_HANDOFF_PROMPT.md) *(dokumen ini)* | **Protokol & Prompt Master** | Ketentuan format `.md` / `.html`, aturan verifikasi, strategi *micro-batch* anti-putus kuota, dan template prompt siap salin untuk akun kedua. |

---

## 2. Ketentuan Wajib Setelah Melakukan Audit (Untuk Audit Baru maupun Lanjutan)

1. **Output Audit Wajib Berpasangan (`.md` + `.html`):**
   - Setiap hasil audit harus ditulis lengkap ke dokumen Markdown (`.md`) **dan** versi dokumen HTML (`.html`) yang langsung siap diubah ke PDF (`Ctrl + P` -> *Save as PDF* atau browser headless).
   - Standar dokumen `.html`:
     - Stand-alone (CSS tersemat di `<style>`, tidak bergantung asset lokal eksternal untuk layout dasar).
     - Memakai `@media print` yang rapi (`page-break-inside: avoid` pada kartu/blok temuan, warna tercetak dengan `-webkit-print-color-adjust: exact; print-color-adjust: exact;`).
     - **Dilarang** meninggalkan sintaks LaTeX/Markdown mentah di HTML (contoh: gunakan `&rarr;` bukan `$\rightarrow$`, gunakan `<strong>` / `<code>` bukan `**...**`).
     - Wajib memakai **tautan relatif repositori** (`./QA_AUDIT_REPORT.md`, `./app/src/...`), dilarang menulis path absolut laptop pribadi (`D:/folder-lokal/...`, `C:/Users/nama/...`, atau sejenisnya).
2. **Standar Identitas Temuan:**
   - Setiap temuan wajib diberi ID unik terklasifikasi (`SEC-*`, `BUG-*`, `SYNC-*`, `UI-*`, `ERR-*`, `BLK-*`), **Severity** (`CRITICAL`, `HIGH`, `MEDIUM`, `LOW`, `INFO`), **Status Verifikasi** (`CONFIRMED` / `SUSPECTED` / `BLOCKED`), **File & Simbol Target**, serta **Bukti Nyata**.

---

## 3. Aturan Wajib Saat Mengerjakan Perbaikan Lintas Akun

### A. Protokol Rekonsiliasi Sebelum Menulis Kode (Langkah 0)
Setiap kali akun baru mulai bekerja, AI **wajib** melakukan 4 langkah ini sebelum mengubah 1 baris kode pun:
1. Baca `POST_AUDIT_HANDOFF_PROMPT.md`, `HASIL_PERBAIKAN_AUDIT.md`, dan bagian terkait pada `QA_AUDIT_REPORT.md`.
2. Jalankan `git log -n 10 --stat` dan `git status -s` untuk melihat commit terbaru lintas akun/teman.
3. **Audit ulang kode aktual pada item yang berstatus `PARSIAL` atau baru dikerjakan di sesi lain** (jangan hanya percaya ringkasan teks di laporan—buka file `.kt` target untuk memastikan tidak ada hardcode, data mock, atau logika setengah jadi yang tertinggal).
4. Tentukan **1 Micro-Batch** terukur untuk dikerjakan pada sesi saat ini.

### B. Aturan *Micro-Batch* (Anti-Putus di Tengah Kuota)
- Kerjakan perbaikan dalam **batch kecil yang kohesif** (**3–5 temuan sejenis** atau **1 sub-fase** terukur, mis. `Fase 1A: SEC-01 + SEC-03` atau `BUG-01 MapScreen`).
- Jangan membuka terlalu banyak modul lintas domain dalam satu giliran tanpa kompilasi; setiap selesai 1 batch:
  1. Verifikasi build/test.
  2. Segera perbarui **`HASIL_PERBAIKAN_AUDIT.md`** dan **`HASIL_PERBAIKAN_AUDIT.html`**.
  3. Barulah lanjut ke batch berikutnya jika kuota masih memadai.
- Dengan pola ini, **jika kuota tiba-tiba habis setelah batch ke-N, repo tetap dalam keadaan terkompilasi bersih dan tercatat akurat**.

### C. Aturan Pemeliharaan Ledger (`HASIL_PERBAIKAN_AUDIT.md` & `.html`)
1. **Append, Jangan Timpa:** Histori sesi sebelumnya (seperti `428ef72` dan `67bde2a`) **tetap dipertahankan**. Tambahkan sesi/batch baru di atas atau secara kronologis jelas, lalu perbarui tabel **Matriks Status 58 Temuan** (`BELUM` / `PARSIAL` / `SELESAI` / `BLOCKED`).
2. **Format Pelaporan Wajib untuk Setiap Perubahan:**
   - **ID Temuan & Severity** (mis. `SEC-01 CRITICAL`)
   - **File Diubah** (path relatif + nama simbol/fungsi/composable)
   - **Ringkasan Sebelum vs Sesudah** (konkret, bukan generik)
   - **Hasil Verifikasi Aktual**
3. **Anti-Regresi Mock & Data Dummy:**
   - Dilarang menambah atau menyisakan data mock hardcoded (`Kos Putra Mandiri`, `defaultRooms`, `defaultInvoices`, nomor WA/rekening dummy, bypass akun demo/offline plaintext) saat memperbaiki atau menambah fitur.

### D. Aturan Kejujuran Verifikasi & Kebijakan Git
- **Pisahkan jelas tingkat pengujian yang benar-benar dijalankan setelah edit terakhir:**
  - `compileDebugKotlin` / `assembleDebug` -> hanya membuktikan **kompilasi APK lulus**.
  - `testDebugUnitTest` -> membuktikan **unit test lulus** (sebutkan jumlah & cakupannya).
  - **Maestro / Emulator Runtime + Logcat** -> membuktikan **UI & alur backend berjalan nyata**.
  - **Dilarang** mengklaim *"sudah berfungsi/lolos uji"* bila baru dikompilasi dan belum dijalankan pada device/unit test.
- **Kebijakan Git:** Jangan menjalankan `git commit` atau `git push` tanpa persetujuan eksplisit pengguna pada sesi berjalan; bila perubahan belum di-commit saat sesi berakhir, catat kondisi working tree (`git status -s`) pada bagian Checkpoint di `.md` dan `.html`.

---

## 4. Prompt Siap Pakai Saat Pindah Akun (Copy-Paste)

### Prompt A — Melanjutkan Perbaikan Audit KOSIN di Akun Baru

Salin teks di dalam blok ini ke chat akun AI berikutnya ketika kuota akun saat ini habis:

```text
Saya melanjutkan perbaikan bug hasil audit pada proyek Android KOSIN karena kuota akun sebelumnya habis.

Sebelum mengedit source code apa pun, lakukan langkah wajib berikut secara berurutan:
1. Baca `POST_AUDIT_HANDOFF_PROMPT.md`, `HASIL_PERBAIKAN_AUDIT.md`, dan daftar temuan terkait di `QA_AUDIT_REPORT.md`.
2. Jalankan `git status -s` dan `git log -n 10 --stat` untuk melihat pekerjaan sesi/commit terakhir, lalu cek isi file `.kt` target agar status `SELESAI` / `PARSIAL` / `BELUM` akurat sesuai kode aktual.
3. Sampaikan dulu secara singkat: batch mana berikutnya yang akan Anda kerjakan (pilih 1 micro-batch prioritas tertinggi sesuai urutan fase di `HASIL_PERBAIKAN_AUDIT.md`), lalu mulai eksekusi setelah konfirmasi saya (atau langsung eksekusi batch tersebut jika saya tulis "langsung kerjakan").

Aturan wajib selama eksekusi:
- Ikuti semua ketentuan di `POST_AUDIT_HANDOFF_PROMPT.md` (jangan menambah/menyisakan data mock atau bypass keamanan).
- Setelah kode selesai diperbaiki, jalankan verifikasi build/test yang relevan (`.\gradlew.bat testDebugUnitTest` / `.\gradlew.bat assembleDebug` dan/atau uji Maestro jika device tersedia) setelah edit terakhir.
- Perbarui `HASIL_PERBAIKAN_AUDIT.md` dan `HASIL_PERBAIKAN_AUDIT.html` (siap cetak PDF, pakai path relatif, pertahankan log sesi lama, update Matriks Status temuan & Checkpoint Lanjutan).
- Di jawaban akhir, laporkan per file yang diubah, simbol/perubahan spesifiknya, ID temuan yang diselesaikan, hasil verifikasi nyata, serta apakah masih ada sisa `PARSIAL` atau prasyarat manual (misal Firebase Console/Rules).
- Jangan melakukan `git commit` atau `git push` sebelum saya minta.
```

---

### Prompt B — Ketentuan Setelah Selesai Melakukan Audit Awal (Untuk Proyek / Audit Lain)

Jika suatu saat Anda baru menyelesaikan audit read-only pada aplikasi lain dan ingin menyusun dokumen serah terima yang sama sebelum perbaikan dimulai:

```text
Susun hasil audit ke dalam dua format dokumen yang saling sinkron di root proyek:
1. Dokumen Markdown (`QA_AUDIT_REPORT.md`) dan versi HTML siap cetak PDF (`QA_AUDIT_REPORT.html`) berisi rekapitulasi severity, status (`CONFIRMED` / `SUSPECTED` / `BLOCKED`), ID unik per temuan (`SEC-*`, `BUG-*`, `SYNC-*`, `UI-*`, `ERR-*`), path file + simbol, bukti log/screenshot, dan rekomendasi teknis.
2. Buku induk progres hidup berpasangan (`HASIL_PERBAIKAN_AUDIT.md` & `HASIL_PERBAIKAN_AUDIT.html`) berisi Matriks Status seluruh ID temuan serta Checkpoint awal urutan fase perbaikan (`P0` -> `P3`), menggunakan path relatif repositori dan HTML `@media print` bersih tanpa sintaks LaTeX mentah.
3. Sertakan `POST_AUDIT_HANDOFF_PROMPT.md` agar sesi/akun berikutnya langsung bisa melanjutkan perbaikan per micro-batch (3-5 temuan per putaran) tanpa mengulang audit dari awal.
```

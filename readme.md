# PRD KOSIN: Aplikasi Mobile Pencarian dan Manajemen Kos Madiun

*Product Requirements Document v3.2. Arsip kelompok mata kuliah Pemrograman Mobile, D-III Teknologi Informasi, Politeknik Negeri Madiun. Disusun ulang dengan klien Android Native (Kotlin & Jetpack Compose), Backend Supabase, dan Model Bisnis Freemium Early-Adopter (Promo Klaim Rp 0 pada Fase Peluncuran).*

---

## 0. Informasi Dokumen

| Item | Keterangan |
| --- | --- |
| **Nama produk** | KOSIN (Kos Madiun), aplikasi mobile pencarian kos dan manajemen properti kos |
| **Versi** | 3.2 (Pembaruan: Model Bisnis Freemium Early-Adopter Klaim Rp 0, Penajaman Logika Paket & Arsitektur Supabase) |
| **Status** | Final untuk acuan implementasi Database Supabase dan Aplikasi Android MVP |
| **Platform fase 1** | Android Native (minSdk 26 / Android 8.0 Oreo ke atas, targetSdk 35) |
| **Platform fase 2** | Web panel Vendor/Admin (dikerjakan setelah seluruh fitur MVP mobile selesai dan stabil) |
| **Model Layanan** | **Freemium Value-Driven (Promo Early-Adopter Rp 0)**. Paket Free (Rp 0 dasar) dan Paket Pro (Normal Rp 149.000/bln dicoret jadi **Rp 0** pada fase pilot Madiun). Tanpa biaya payment gateway pada MVP. |
| **Teknologi Klien** | Kotlin 2.x, Jetpack Compose, Material 3, Coroutines, Flow, Hilt DI, Room, DataStore, Coil, osmdroid |
| **Teknologi Backend** | Supabase (PostgreSQL 15+, Auth GoTrue, Storage, Realtime, Edge Functions/Deno, pg_cron) |
| **SDK Akses Backend** | `supabase-kt` (klien resmi komunitas Kotlin untuk Supabase) dengan Ktor Client Engine |
| **Penyusun** | Tim Kelompok 5 Orang (Pembagian peran dan tugas dirinci pada Bagian 14) |

---

## 1. Ringkasan Eksekutif

KOSIN mempertemukan pencari kos dengan pemilik kos di Madiun dalam satu aplikasi, lalu membantu pemilik mengelola properti, kamar, penghuni, tagihan sewa bulanan, dan penanganan pengaduan fasilitas. Dokumen ini dirancang sebagai panduan tunggal kebenaran (*single source of truth*) yang siap pakai untuk menyusun basis data PostgreSQL di Supabase dan mengimplementasikan aplikasi mobile Android secara terukur dengan infrastruktur berbiaya Rp0 pada tahap pilot.

### 1.1 Keputusan Utama Produk

1. **Model Bisnis Freemium & Strategi Early-Adopter (Klaim Rp 0):**
   Platform KOSIN menerapkan model komersial realistis namun ramah adopsi:
   * **Paket Free (Rp 0):** Fitur dasar pengelolaan kos s.d. 3 kamar, pencatatan sewa manual, visibilitas katalog standar.
   * **Paket Pro (Normal Rp 149.000 $\to$ Promo Rilis Rp 0):** Prioritas teratas algoritma pencarian katalog, badge mitra terverifikasi, otomatisasi pengingat sewa WhatsApp, dan ekspor laporan keuangan.
   * **Pencegahan Akun Ganda:** Keunikan divalidasi pada level aset riil: 1 Nomor WhatsApp, 1 Nomor Rekening Bank penerima sewa, dan 1 NIK hanya berlaku untuk 1 akun pemilik.
2. **Satu Akun, Dua Mode (Penyewa & Pemilik):**
   Setiap pengguna terdaftar berstatus awal sebagai Penyewa (Mode Umum). Pengguna dapat mengajukan diri menjadi pemilik kos via menu *Daftar sebagai Pemilik*. Setelah diverifikasi Vendor, akun memperoleh hak akses pemilik dan dapat beralih (*toggle mode*) antara **Mode Umum** dan **Mode Kelola Kos** tanpa perlu keluar-masuk akun.
3. **Backend & Basis Data: Supabase (PostgreSQL Relasional):**
   Data KOSIN bersifat relasional (Pemilik $\to$ Properti $\to$ Kamar $\to$ Hunian $\to$ Tagihan $\to$ Pengaduan). PostgreSQL menyediakan integritas data kuat, *Row Level Security* (RLS) untuk isolasi data antarpengguna, Storage berkas foto/bukti sewa, serta fungsi RPC transaksi atomik pada paket gratis Supabase tanpa memerlukan kartu kredit.
4. **Pembayaran Sewa Manual Langsung ke Pemilik:**
   Aplikasi tidak menggunakan *payment gateway* berbayar pada MVP. Pembayaran sewa bulanan kamar ditransfer penghuni langsung ke rekening bank pribadi pemilik kos, lalu diverifikasi oleh masing-masing Pemilik Kos via unggahan bukti transfer. Platform KOSIN sama sekali tidak menampung maupun memotong dana sewa.
5. **Operasi Vendor via Supabase Dashboard (Fase MVP):**
   Verifikasi pendaftaran pemilik kos dan pemantauan sistem dilakukan tim pengelola melalui antarmuka Supabase Dashboard dibantu fungsi SQL dan RPC tersimpan. Web panel mandiri dibangun pada Fase 2.
6. **Komunikasi Eksternal via WhatsApp:**
   Aplikasi tidak membangun modul chat kustom yang berat. Aplikasi memanfaatkan Android Intent (`ACTION_VIEW`) untuk membuka WhatsApp pemilik secara langsung dengan format draf pesan otomatis.
7. **Klien Android Native Murni (Kotlin):**
   Klien dibangun menggunakan teknologi modern Android resmi Google: Kotlin, Jetpack Compose, arsitektur MVVM (Model-View-ViewModel) + *Clean Architecture*, Coroutines/Flow untuk penanganan asinkron, dan pustaka `supabase-kt`.

### 1.2 Ringkasan Perubahan dari PRD v2.0 ke v3.2

| Aspek | PRD v2.0 (Lama) | PRD v3.2 (Kotlin Native & Freemium Early-Adopter) |
| --- | --- | --- |
| **Model Bisnis** | Paket langganan berbayar kaku (Free, Pro, Business) | **Freemium Early-Adopter**: Paket Pro (Normal Rp 149.000) diberikan **Rp 0** pada fase pilot untuk memaksimalkan adopsi pemilik kos Madiun |
| **Pencegahan Fraud** | Tidak dirinci | Validasi unik nomor WhatsApp & Rekening Bank penerima |
| **Klien Mobile** | Flutter (Dart, Riverpod, `flutter_map`) | **Kotlin Native** (Jetpack Compose, ViewModel, StateFlow, `osmdroid`) |
| **SDK Supabase** | `supabase_flutter` | `io.github.jan-tennert.supabase:*-kt` (Ktor Engine) |
| **Format & Injeksi** | `build_runner`, `dart-define` | Gradle Kotlin DSL (`build.gradle.kts`), Version Catalog, Hilt, `BuildConfig` |
| **Penyimpanan Lokal** | `shared_preferences` | Jetpack DataStore Preferences & Room Database (Cache Offline) |
| **Peta Digital** | `flutter_map` | `osmdroid` OpenStreetMap AndroidView Wrapper |

---

## 2. Latar Belakang dan Masalah

Pencarian kos di kawasan Kota Madiun (khususnya sekitar Politeknik Negeri Madiun, Universitas PGRI Madiun, dan area perkantoran) masih didominasi metode konvensional: penelusuran langsung di jalan, stiker/brosur fisik, dan grup media sosial.

| Pihak | Masalah Utama | Dampak Langsung |
| --- | --- | --- |
| **Pencari Kos** | Ketersediaan kamar tidak mutakhir, info fasilitas ambigu, harga tidak transparan | Menghabiskan waktu survei berhari-hari; risiko salah pilih lingkungan |
| **Pemilik Kos** | Pencatatan kamar dan penghuni manual di buku tulis/WhatsApp; promosi pasif | Kamar kosong lama terisi; tagihan sewa sering terlambat tanpa jejak rapi |
| **Penghuni** | Bukti bayar sewa tercecer di chat pribadi; komplain kerusakan lambat ditanggapi | Rentan salah paham pembukuan dan sengketa fasilitas rusak |
| **Pengelola Platform** | Sulit memvalidasi pemilik kos asli dan menjaga keaslian listing | Potensi listing fiktif dan penipuan |

---

## 3. Tujuan, Sasaran Terukur, dan Non-Tujuan

### 3.1 Tujuan Produk

- Memungkinkan pencari kos menemukan kos sesuai anggaran, tipe, dan fasilitas dalam waktu kurang dari 3 menit.
- Menyediakan sarana gratis bagi pemilik kos untuk mengunggah properti dan menerbitkan kamar perdana dalam waktu kurang dari 10 menit setelah disetujui.
- Digitalisasi pencatatan sewa, kode undangan hunian, bukti transfer, dan riwayat penanganan pengaduan fasilitas.
- Biaya operasional infrastruktur Rp0 selama fase uji coba pilot menggunakan kuota gratis Supabase.

### 3.2 Sasaran Terukur (Target Pilot di Madiun)

| Indikator | Target Pilot | Metode Pengukuran |
| --- | --- | --- |
| **Pemilik Kos Pilot** | 3 sampai 5 pemilik kos nyata di Madiun | Verifikasi akun di Supabase |
| **Katalog Terbit** | Minimal 10 properti kos dan 30 kamar aktif | Kueri tabel `properties` dan `rooms` |
| **Performa Katalog** | Waktu muat daftar $\le$ 2 detik pada koneksi 4G | Network Profiler Android Studio |
| **Stabilitas Klien** | Crash-free sessions $\ge$ 98% | Logcat / Firebase Crashlytics |
| **Isolasi Akses (RLS)** | 100% lulus skenario uji lintas penyewa dan pemilik | Skrip uji SQL `supabase/tests` |
| **Kepuasan Pengguna** | Skor SUS (*System Usability Scale*) $\ge$ 68 | Kuesioner pengujian akhir pilot |
| **Penggunaan Data** | Basis data $\le$ 300 MB, Storage gambar $\le$ 800 MB | Supabase Project Dashboard |

### 3.3 Non-Tujuan (Out of Scope untuk MVP)

- Sistem pembayaran langganan pemilik / monetisasi komisi (platform 100% gratis).
- Sistem *payment gateway* otomatis (Midtrans/Xendit) dan penarikan dana otomatis (*disbursement*).
- Modul chat teks dan video call *in-app* (dialihkan langsung ke WhatsApp).
- Fitur ulasan bintang dan testimoni publik (dialokasikan untuk Fase 3).
- Pembuatan kontrak digital dengan meterai elektronik/tanda tangan digital.
- Aplikasi iOS native/Swift dan panel web mandiri (dialokasikan untuk Fase 2).

---

## 4. Aktor, Persona, dan Matriks Hak Akses

### 4.1 Definisi Aktor

| Aktor | Penjelasan | Cara Mendapatkan Hak Akses |
| --- | --- | --- |
| **Tamu (Guest)** | Pengguna anonim yang baru membuka aplikasi Android | Membuka aplikasi tanpa login |
| **Penyewa (Tenant)** | Pengguna terdaftar yang mencari atau menyimpan kos favorit | Registrasi akun via email & password |
| **Penghuni (Resident)** | Penyewa yang menempati kamar aktif di kos tertentu | Memasukkan 8 digit Kode Undangan kamar yang valid |
| **Pemilik (Owner)** | Pengguna terdaftar yang disetujui mengelola properti | Mengisi formulir pendaftaran pemilik dan disetujui Vendor |
| **Vendor (Admin)** | Pengelola platform KOSIN | Ditetapkan melalui kolom `is_admin = true` pada tabel `profiles` |

### 4.2 Matriks Hak Akses Fitur

| Fitur / Kemampuan | Tamu | Penyewa | Penghuni | Pemilik | Vendor |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Jelajah Katalog Kos & Filter Lokasi/Harga | Ya | Ya | Ya | Ya | Ya |
| Lihat Detail Properti, Fasilitas & Kamar | Ya | Ya | Ya | Ya | Ya |
| Lihat Peta Kos Madiun (OpenStreetMap) | Ya | Ya | Ya | Ya | Ya |
| Simpan Kos ke Daftar Favorit | Tidak | Ya | Ya | Ya | Tidak |
| Buka Chat WhatsApp Pemilik | Tidak | Ya | Ya | Ya | Tidak |
| Kirim Formulir Minat Sewa (*Inquiry*) | Tidak | Ya | Ya | Ya | Tidak |
| Daftar Pengajuan Akun Pemilik | Tidak | Ya | Ya | Sudah | Tidak |
| Beralih Mode (*Toggle Switch Mode*) | Tidak | Tidak | Tidak | Ya | Tidak |
| Kelola Properti, Kamar, & Foto Kos (Gratis) | Tidak | Tidak | Tidak | Ya (Miliknya) | Tidak |
| Publikasi Kos Tanpa Biaya | Tidak | Tidak | Tidak | Ya (Miliknya) | Tidak |
| Buat Kode Undangan Kamar (8 Karakter) | Tidak | Tidak | Tidak | Ya (Miliknya) | Tidak |
| Tebus Kode Undangan Kamar | Tidak | Ya | Ya | Ya | Tidak |
| Buka Menu "Kos yang Dihuni" | Tidak | Tidak | Ya | Tidak | Tidak |
| Unggah Bukti Bayar Sewa Bulanan | Tidak | Tidak | Ya | Tidak | Tidak |
| Verifikasi Bukti Bayar Sewa | Tidak | Tidak | Tidak | Ya (Miliknya) | Tidak |
| Buat Pengaduan Fasilitas Rusak | Tidak | Tidak | Ya | Tidak | Tidak |
| Respon & Perbarui Status Pengaduan | Tidak | Tidak | Tidak | Ya (Miliknya) | Tidak |
| Verifikasi Pengajuan Akun Pemilik | Tidak | Tidak | Tidak | Tidak | Ya |
| Pantau Log Audit Sistem | Tidak | Tidak | Tidak | Tidak | Ya |

---

## 5. Ruang Lingkup dan Fase Pengembangan

```text
+-----------------------------------------------------------------------------------+
| FASE 1: MVP Android Native (Prioritas Utama - 8 Minggu)                            |
| - Klien Android (Kotlin + Jetpack Compose + MVVM)                                 |
| - Backend Supabase (Auth, PostgreSQL, Storage, RLS, Triggers, RPC, pg_cron sewa)  |
| - Fitur 100% Gratis untuk Pemilik & Penyewa (Tanpa Langganan)                     |
| - Verifikasi Pendaftaran Pemilik via Supabase Dashboard                           |
| - Uji Coba Pilot (3-5 Pemilik Kos Madiun)                                         |
+-----------------------------------------------------------------------------------+
                                          │
                                          ▼
+-----------------------------------------------------------------------------------+
| FASE 2: Web Backoffice Vendor & Stabilisasi                                       |
| - Web Admin Panel (Vue.js / React) untuk persetujuan akun pemilik kos             |
| - Integrasi Firebase Cloud Messaging (FCM) Push Notifications                      |
| - Ekspor Laporan Rekap Hunian & Keuangan Kos (CSV / PDF)                          |
+-----------------------------------------------------------------------------------+
                                          │
                                          ▼
+-----------------------------------------------------------------------------------+
| FASE 3: Skalabilitas Lanjutan                                                     |
| - Integrasi Payment Gateway Otomatis untuk sewa bulanan (opsional bagi pemilik)   |
| - Rating & Ulasan Terverifikasi dari Penghuni Asli                                |
| - Ekspansi multi-kota di Jawa Timur                                               |
+-----------------------------------------------------------------------------------+
```

---

## 6. Alur Pengguna Utama (*User Flow*)

### 6.1 Alur Jelajah & Kontak Pemilik (Tamu & Penyewa)

1. Pengguna membuka aplikasi $\to$ Masuk ke Beranda / Katalog Umum.
2. Pengguna mencari kos berdasarkan nama, memilih filter kecamatan (Kartoharjo, Manguharjo, Taman), jenis kos (putra/putri/campur), atau batas rentang harga sewa.
3. Mengetuk kartu kos $\to$ Tampil Layar Detail Kos (galeri foto, fasilitas, daftar kamar & status ketersediaan, titik peta).
4. Mengetuk tombol **Favorit**, **Kirim Minat**, atau **Hubungi Pemilik (WhatsApp)**:
   - Jika pengguna berstatus **Tamu (belum login)** $\to$ Aplikasi menampilkan dialog dan mengarahkan ke Layar Login/Register. Setelah autentikasi berhasil, aksi yang tertunda langsung dilanjutkan.
   - Jika sudah login $\to$ Tombol WhatsApp otomatis membuka aplikasi WhatsApp dengan draf pesan: *"Halo Pemilik [Nama Kos], saya melihat listing kos Anda di aplikasi KOSIN..."*

### 6.2 Alur Registrasi & Pengajuan Pemilik Kos

1. Pengguna mendaftar akun baru dengan nama lengkap, nomor HP, email, dan password.
2. Dari menu Profil, pengguna menekan menu **Daftar sebagai Pemilik Kos**.
3. Pengguna mengisi formulir: Nama Usaha/Kos, Nomor WhatsApp Bisnis, Nama Bank, Nomor Rekening, dan Nama Pemilik Rekening $\to$ Data disimpan dengan status `pending`.
4. Vendor memeriksa pengajuan di Supabase Dashboard $\to$ Menjalankan verifikasi (`rpc_review_owner_application`).
5. Saat disetujui: akun resmi menjadi pemilik aktif, dan tombol **Beralih ke Mode Kelola Kos** muncul pada menu Profil aplikasi pengguna. Pemilik dapat langsung mengelola properti secara gratis.

### 6.3 Alur Penerbitan Properti & Kamar (Mode Pemilik - 100% Gratis)

1. Pemilik mengaktifkan Mode Kelola Kos $\to$ Masuk ke Dashboard Pemilik.
2. Memilih **Tambah Properti** $\to$ Mengisi identitas kos, alamat, koordinat peta, fasilitas, dan mengunggah foto kos (foto dikompres otomatis oleh utilitas Kotlin sebelum diunggah). Status awal properti: `draft`.
3. Memilih properti $\to$ Masuk menu **Kelola Kamar** $\to$ Menambah data kamar (nomor/nama kamar, lantai, ukuran, harga sewa per bulan).
4. Pemilik menekan tombol **Publikasikan Kos**:
   - Sistem memeriksa kelengkapan data (alamat, koordinat, min. 1 foto, min. 1 kamar).
   - Sistem memastikan status akun pemilik aktif di sistem.
   - Jika valid $\to$ Status properti langsung berubah menjadi `published` dan seketika tayang di katalog publik secara gratis.

### 6.4 Alur Kode Undangan & Siklus Hunian (Penyewa $\leftrightarrow$ Pemilik)

1. Calon penghuni menyepakati sewa kamar secara langsung/WhatsApp dengan pemilik.
2. Pemilik membuka kamar yang bersangkutan di aplikasi $\to$ Menekan tombol **Buat Kode Undangan**.
3. Sistem membuat kode 8 karakter acak (berlaku 7 hari, sekali pakai) $\to$ Pemilik membagikan kode ke penyewa.
4. Penyewa membuka menu **Kos yang Saya Huni** di aplikasi $\to$ Memasukkan kode undangan.
5. Sistem memproses secara atomik via RPC:
   - Membuat baris hunian aktif di tabel `occupancies`.
   - Mengubah status kamar menjadi `occupied` (Terisi).
   - Menandai kode undangan menjadi `used`.
6. Dashboard "Kos yang Saya Huni" seketika terbuka bagi penghuni, memuat rincian kamar, kontak darurat pemilik, modul tagihan sewa, dan modul pengaduan.

### 6.5 Alur Tagihan Sewa & Pembayaran Bulanan

1. Setiap bulan (berdasarkan `due_day` hunian), fungsi terjadwal Supabase membuat data tagihan di tabel `invoices` berstatus `unpaid`.
2. Penghuni membuka modul Tagihan Sewa $\to$ Melihat detail nominal dan rekening transfer pemilik kos.
3. Penghuni melakukan transfer bank langsung ke rekening pemilik $\to$ Mengunggah foto struk/bukti bayar $\to$ Status tagihan berubah menjadi `awaiting_verification`.
4. Pemilik kos menerima notifikasi $\to$ Memeriksa foto bukti transfer pada dashboard pemilik:
   - **Disetujui:** Status tagihan berubah menjadi `paid` (Lunas) dan tercatat di riwayat pembayaran.
   - **Ditolak:** Pemilik mencantumkan alasan penolakan $\to$ Status tagihan kembali ke `unpaid` agar penghuni dapat mengunggah bukti yang benar.

### 6.6 Alur Penanganan Pengaduan Fasilitas (*Complaint*)

1. Penghuni membuka modul Pengaduan $\to$ Menekan **Buat Pengaduan**.
2. Mengisi kategori (fasilitas rusak, air/listrik, kebersihan, keamanan, lainnya), deskripsi kerusakan, serta lampiran 1–3 foto $\to$ Status: `new`.
3. Pemilik melihat daftar keluhan $\to$ Mengubah status menjadi `in_progress` (Sedang Ditangani) dan memberikan tanggapan estimasi perbaikan.
4. Setelah perbaikan fisik selesai $\to$ Pemilik mengubah status menjadi `resolved` (Selesai).

---

## 7. Kebutuhan Fungsional (*Functional Requirements*)

Tingkat Prioritas:

- **P0 (Must-Have):** Fitur vital MVP, wajib selesai sebelum pilot testing.
- **P1 (Should-Have):** Sangat dianjurkan untuk pengalaman pengguna yang baik.
- **P2 (Nice-to-Have):** Fitur pelengkap jika sisa waktu sprint memungkinkan.

### Modul M1: Autentikasi dan Profil Akun

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-AUTH-01** | Registrasi akun dengan nama, email, nomor HP, dan password | P0 | Akun terbentuk di Supabase Auth; trigger PostgreSQL otomatis membuat baris profil di tabel `profiles`. Email ganda ditolak dengan notifikasi jelas. |
| **FR-AUTH-02** | Login akun email dan password | P0 | Autentikasi berhasil mengembalikan JWT dan mengarahkan ke Beranda/Profil. Login gagal memberikan pesan kesalahan aman tanpa mengekspos eksistensi email. |
| **FR-AUTH-03** | Persistensi sesi login lokal di Android | P0 | Token sesi tersimpan aman di Android EncryptedDataStore. Aplikasi yang ditutup dan dibuka kembali tidak meminta login ulang. |
| **FR-AUTH-04** | Logout akun | P0 | Konfirmasi dialog ditampilkan; sesi dihapus dari perangkat dan layar diarahkan kembali ke Beranda Tamu. |
| **FR-AUTH-05** | Perbarui data profil (nama, telepon, avatar) | P1 | Pengguna dapat memperbarui nama dan mengunggah foto profil ke bucket `avatars`. |
| **FR-AUTH-06** | Penanganan aksi wajib login (*Auth Guard*) | P0 | Tombol Favorit, Minat, dan WhatsApp mengarahkan tamu ke layar Login, dan otomatis mengeksekusi aksi asal setelah berhasil login. |

### Modul M2: Penjelajahan Katalog, Detail Kos, & Peta Digital

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-CAT-01** | Tampilan katalog kos publik berpaginasi | P0 | Hanya properti berstatus `published` dari pemilik terverifikasi yang ditampilkan secara gratis. Paginasi memuat 10 item per batch. |
| **FR-CAT-02** | Pencarian kata kunci | P0 | Pencarian mencakup nama kos, alamat, dan deskripsi fasilitas; menampilkan hasil dalam waktu $\le$ 2 detik. |
| **FR-CAT-03** | Filter multi-kriteria | P0 | Pengguna dapat memfilter berdasarkan kecamatan di Madiun, tipe kos (putra/putri/campur), rentang harga slider, dan ketersediaan kamar. Tombol reset mengembalikan ke kondisi awal. |
| **FR-CAT-04** | Urutkan listing (*Sorting*) | P1 | Opsi pengurutan: termurah, termahal, dan listing terbaru. |
| **FR-CAT-05** | Halaman Detail Kos komprehensif | P0 | Memuat slider foto, badge harga terendah, fasilitas kos, aturan tinggal, titik lokasi peta, dan daftar seluruh kamar beserta status ketersediaannya. |
| **FR-CAT-06** | Peta Kos Interaktif Madiun | P0 | Menampilkan penanda (*marker*) kos menggunakan `osmdroid`. Mengetuk marker memunculkan kartu ringkas kos dan tombol panduan navigasi eksternal Google Maps. |

### Modul M3: Interaksi, Favorit, & Minat Sewa

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-INT-01** | Hubungi Pemilik via WhatsApp | P0 | Mengetuk tombol memicu Android Intent membuka tautan `https://wa.me/62...` dengan format pesan otomatis. Jika WhatsApp tidak terpasang, nomor disalin ke clipboard. |
| **FR-INT-02** | Kirim Minat Sewa (*Inquiry*) | P0 | Pengguna mengirim form minat sewa (pesan dan opsi kamar incaran). Data tersimpan di tabel `inquiries` dan pemilik menerima notifikasi. |
| **FR-FAV-01** | Simpan dan hapus favorit | P1 | Mengetuk ikon bookmark/hati seketika memperbarui tabel `favorites`. Layar Favorit menampilkan daftar kos yang disimpan. |

### Modul M4: Pendaftaran Pemilik & Pengalihan Mode

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-OWN-01** | Pengajuan pendaftaran pemilik kos | P0 | Form memvalidasi nama usaha, nomor WhatsApp, nama bank, dan nomor rekening. Tersimpan di `owner_applications` dengan status `pending`. |
| **FR-OWN-02** | Pemantauan status pengajuan | P0 | Pengguna dapat melihat status verifikasi (*Pending, Approved, Rejected*). Jika ditolak, alasan penolakan ditampilkan dan diperbolehkan daftar ulang. |
| **FR-OWN-03** | Pengalihan Mode (*Switch Mode*) | P0 | Pengguna yang telah menjadi pemilik dapat berpindah antara **Mode Umum (Penyewa)** dan **Mode Kelola Kos (Pemilik)** dengan navigasi bawah yang dinamis. |

### Modul M5 & M6: Manajemen Properti & Kamar Kos (Gratis Penuh)

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-PROP-01** | Tambah dan ubah data properti kos | P0 | Pemilik dapat mengisi identitas properti, koordinat GPS peta, aturan kos, memilih fasilitas, dan mengunggah 1–8 foto terkompres. Status awal: `draft`. |
| **FR-PROP-02** | Publikasi properti gratis tanpa biaya | P0 | Pemilik dapat mempublikasikan kos secara gratis setelah melengkapi data wajib (alamat, koordinat, min. 1 foto, min. 1 kamar). |
| **FR-PROP-03** | Pengarsipan properti kos | P0 | Properti dapat diarsipkan (`archived`) sehingga tidak muncul di katalog, namun riwayat hunian dan keuangan tetap utuh. |
| **FR-ROOM-01** | Manajemen data kamar | P0 | CRUD unit kamar (nama/nomor unik per kos, lantai, dimensi, kapasitas, harga bulanan, foto, dan status). |
| **FR-ROOM-02** | Sinkronisasi status kamar otomatis | P0 | Status kamar otomatis berubah menjadi `occupied` saat kode undangan ditebus, dan kembali `available` saat masa hunian diakhiri. |

### Modul M7: Hunian Aktif & Kode Undangan (*Occupancy*)

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-OCC-01** | Pembuatan Kode Undangan kamar | P0 | Pemilik dapat men-generate kode 8 karakter unik untuk kamar berstatus `available`. Masa berlaku 7 hari. |
| **FR-OCC-02** | Penebusan kode undangan secara atomik | P0 | Penyewa memasukkan kode; fungsi RPC memvalidasi kode, membuat baris `occupancies`, dan mengubah kamar menjadi `occupied` dalam 1 transaksi SQL. |
| **FR-OCC-03** | Dashboard "Kos yang Saya Huni" | P0 | Menampilkan rincian kamar yang ditinggali, nama pemilik, masa sewa, tombol darurat WhatsApp pemilik, dan ringkasan tagihan. |
| **FR-OCC-04** | Pengakhiran masa tinggal hunian | P0 | Pemilik dapat mengakhiri hunian penyewa; status kamar otomatis dipulihkan menjadi `available`. |

### Modul M8: Manajemen Tagihan Sewa Bulanan (*Billing*)

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-BILL-01** | Penerbitan tagihan bulanan otomatis | P0 | Fungsi `pg_cron` menerbitkan satu tagihan per hunian aktif setiap bulan sesuai tanggal jatuh tempo sewa. |
| **FR-BILL-02** | Daftar & detail tagihan sewa penghuni | P0 | Penghuni melihat tagihan belum dibayar, riwayat lunas, dan label otomatis `Terlambat` jika melewati tanggal jatuh tempo. |
| **FR-BILL-03** | Pembayaran sewa langsung ke rekening pemilik | P0 | Penghuni melihat nomor rekening bank pemilik kos, mentransfer dana langsung, dan mengunggah foto struk ke bucket `rent-proofs`. |
| **FR-BILL-04** | Verifikasi pembayaran oleh pemilik kos | P0 | Pemilik memeriksa foto bukti transfer dan menekan **Setujui (Lunas)** atau **Tolak (dengan alasan)**. |

### Modul M9: Pengaduan Fasilitas (*Complaints*)

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-CMP-01** | Pengajuan tiket komplain fasilitas | P0 | Penghuni mengirim laporan (kategori, rincian keluhan, 1–3 foto kerusakan); otomatis terhubung ke properti dan pemilik terkait. |
| **FR-CMP-02** | Pemantauan & tanggapan penanganan | P0 | Pemilik memperbarui status keluhan (*Baru $\to$ Diproses $\to$ Selesai*) disertai catatan tindak lanjut. |

### Modul M10 & M11: Notifikasi & Operasi Backoffice Vendor

| ID | Kebutuhan Fungsional | Prio | Kriteria Penerimaan (*Acceptance Criteria*) |
| --- | --- | :---: | --- |
| **FR-NTF-01** | Notifikasi in-app terintegrasi | P0 | Ikon lonceng menampilkan notifikasi tagihan baru, verifikasi sewa, status pengajuan pemilik, dan tanggapan komplain. |
| **FR-ADM-01** | Verifikasi pendaftaran pemilik kos oleh Vendor | P0 | Vendor meninjau data permohonan pemilik via Supabase Dashboard dengan pemanggilan fungsi RPC `rpc_review_owner_application`. |
| **FR-ADM-02** | Jejak audit (*Audit Logs*) | P0 | Semua aksi verifikasi admin, aktivasi akun pemilik, dan penolakan dicatat di tabel `audit_logs`. |

---

## 8. Aturan Bisnis (*Business Rules*)

| ID | Rumusan Aturan Bisnis |
| :--- | :--- |
| **BR-01** | Satu properti kos hanya dimiliki oleh satu pemilik kos. Satu kamar hanya terikat pada tepat satu properti kos. |
| **BR-02** | Properti yang baru dibuat selalu berstatus `draft`. Properti hanya dapat tampil di katalog umum jika berstatus `published` dan akun pemilik berstatus aktif (`is_active = true`). |
| **BR-03** | Publikasi properti mensyaratkan data lengkap (nama, alamat, koordinat peta, min. 1 foto, min. 1 kamar, nomor WhatsApp). |
| **BR-04** | **Layanan Bebas Biaya:** Platform KOSIN tidak memungut biaya pendaftaran, biaya langganan bulanan, maupun komisi sewa dari pemilik kos. |
| **BR-05** | Isolasi data ketat: Pemilik hanya dapat melihat dan mengelola properti, kamar, tagihan, dan pengaduan kos miliknya sendiri. Penghuni hanya dapat melihat kamar, tagihan, dan pengaduan miliknya sendiri. |
| **BR-06** | Pemisahan rekening finansial: Pembayaran sewa kamar ditransfer langsung oleh penghuni ke rekening bank pribadi masing-masing pemilik kos. Platform KOSIN tidak menampung, memotong, maupun memproses dana sewa. |
| **BR-07** | Kode Undangan kamar bersifat unik, sekali pakai (*one-time use*), berlaku maksimal 7 hari sejak dibuat, dan hanya dapat diterbitkan untuk kamar kosong. |
| **BR-08** | Satu kamar hanya boleh memiliki tepat satu baris hunian berstatus `active` pada waktu yang bersamaan. |
| **BR-09** | Properti dan kamar tidak dihapus secara permanen (*soft delete / archive* saja) guna menjaga integritas riwayat tagihan dan komplain masa lampau. |
| **BR-10** | Vendor dilarang mengakses berkas privat bukti transfer sewa atau foto komplain penghuni kecuali terdapat sengketa resmi yang tercatat di `audit_logs`. |
| **BR-11** | Pembatasan percobaan kode undangan: Maksimal 5 kali kegagalan per pengguna per jam untuk mencegah serangan *brute-force*. |

---

## 9. Kebutuhan Non-Fungsional (*Non-Functional Requirements*)

| Kategori | Parameter Kebutuhan |
| --- | --- |
| **Performa Klien** | Tampilan katalog utama harus ter-render dalam waktu $\le$ 2.0 detik pada jaringan seluler 4G. Gambar daftar kos memanfaatkan cache memori dan disk via pustaka Coil. |
| **Keamanan Autentikasi** | Komunikasi data wajib menggunakan enkripsi HTTPS/TLS 1.3. Kunci rahasia `service_role` dilarang keras disertakan dalam kode klien Android. Aplikasi hanya memegang `anon key`. |
| **Isolasi Basis Data** | Seluruh tabel pada schema `public` wajib mengaktifkan *Row Level Security* (RLS). Tidak boleh ada celah kueri bebas antarpengguna. |
| **Keamanan Penyimpanan** | Bucket `rent-proofs` dan `complaint-photos` bersifat privat (*private bucket*). Berkas hanya dapat dibaca melalui *Signed URL* dengan masa kedaluwarsa 60 menit. |
| **Privasi Data (UU PDP)** | KOSIN mematuhi UU No. 27 Tahun 2022 tentang Pelindungan Data Pribadi: tidak mengumpulkan KTP pada MVP, melarang pelacakan lokasi latar belakang, dan menyediakan alur penghapusan akun. |
| **Kompatibilitas Sistem** | Berjalan optimal pada Android 8.0 (API level 26) hingga Android 15 (API level 35). Responsif pada resolusi layar ponsel 360–430 dp dalam orientasi potret (*portrait*). |
| **Optimasi Kuota Gratis** | Gambar dikompresi di perangkat sebelum diunggah (resolusi maksimal 1280 piksel, ukuran file $\le$ 300 KB) untuk menjaga penggunaan storage $\le$ 1 GB dan egress $\le$ 5 GB per bulan. |
| **Ketahanan Jaringan** | Pustaka Room menyimpan cache katalog terakhir. Saat koneksi terputus, aplikasi menampilkan indikator offline tanpa mengalami *crash/force close*. |
| **Aksesibilitas & UI** | Mematuhi pedoman Google Material 3: ukuran target sentuh minimal 48 $\times$ 48 dp, rasio kontras teks minimal 4.5:1, seluruh teks antarmuka menggunakan Bahasa Indonesia baku. |

---

## 10. Arsitektur Sistem dan Teknologi Klien

### 10.1 Diagram Arsitektur Tingkat Tinggi

```text
+-----------------------------------------------------------------------------------+
|                        PERANGKAT ANDROID KLIEN (KOSIN APP)                        |
|                                                                                   |
|   +---------------------------------------------------------------------------+   |
|   |                      Jetpack Compose UI (Material 3)                      |   |
|   |         [Katalog]   [Detail]   [Peta OSM]   [Dashboard]   [Profil]        |   |
|   +-------------------------------------+-------------------------------------+   |
|                                         │ Observers (UiState / StateFlow)         |
|                                         ▼                                         |
|   +---------------------------------------------------------------------------+   |
|   |                     ViewModel Layer (StateFlow & Coroutines)              |   |
|   +-------------------------------------+-------------------------------------+   |
|                                         │ Use Cases / Interface Calls             |
|                                         ▼                                         |
|   +---------------------------------------------------------------------------+   |
|   |                         Repository & Data Layer                           |   |
|   |    - AuthRepository          - PropertyRepository     - BillingRepository |   |
|   +-------------------+-----------------------------------+-------------------+   |
|                       │                                   │                       |
|           Local Cache │                       Remote Calls│ (supabase-kt)         |
|                       ▼                                   ▼                       |
|        +----------------------------+       +----------------------------+        |
|        |   Room DB & DataStore      |       |  Supabase Ktor Client SDK  |        |
|        +----------------------------+       +--------------+-------------+        |
+------------------------------------------------------------│----------------------+
                                                             │ HTTPS / WSS (JWT)
                                                             ▼
+-----------------------------------------------------------------------------------+
|                         BACKEND PLATFORM (SUPABASE CLOUD)                         |
|                                                                                   |
|  +--------------------+  +--------------------+  +--------------------+           |
|  |    GoTrue Auth     |  | PostgREST REST API |  |  Realtime Engine   |           |
|  |  (Login & Tokens)  |  | (CRUD & RLS Gate)  |  | (Status Kamar/WSS) |           |
|  +--------------------+  +--------------------+  +--------------------+           |
|                                    │                                              |
|                                    ▼                                              |
|  +-----------------------------------------------------------------------------+  |
|  |                    PostgreSQL Relational Engine (v15+)                      |  |
|  |  - Row Level Security (RLS) Enforcement                                     |  |
|  |  - Stored Procedures & Business Logic RPC Functions                         |  |
|  |  - Automated Triggers (Touch room, price sync, block publish)               |  |
|  |  - pg_cron Extension (Penerbitan tagihan sewa bulanan otomatis)             |  |
|  +-----------------------------------------------------------------------------+  |
|                                    │                                              |
|  +--------------------+            ▼             +--------------------+           |
|  |  Supabase Storage  | <----------------------> | Edge Functions     |           |
|  | (Buckets: Photos)  |                          | (Deno Serverless)  |           |
|  +--------------------+                          +--------------------+           |
+-----------------------------------------------------------------------------------+
```

### 10.2 Spesifikasi Pustaka Android Native (Kotlin Stack)

| Kebutuhan Modul | Pustaka yang Digunakan | Penjelasan & Justifikasi |
| --- | --- | --- |
| **Bahasa & UI Framework** | Kotlin 2.0+ & Jetpack Compose | UI deklaratif resmi Google, tanpa XML, render performa tinggi. |
| **Komponen Tampilan** | Compose Material 3 (`androidx.compose.material3`) | Desain modern berstandar Material Design 3 dengan palet tema dinamis. |
| **Arsitektur & State** | Android Architecture Components (`ViewModel`, `StateFlow`) | Manajemen siklus hidup (*lifecycle-aware*) dan *state management* reaktif murni. |
| **Injeksi Dependensi** | Dagger Hilt (`com.google.dagger:hilt-android`) | Standar injeksi dependensi pada ekosistem Android modern. |
| **Navigasi Klien** | Jetpack Navigation Compose | Pengaturan alur navigasi deklaratif dengan dukungan *type-safe arguments*. |
| **Konektivitas Supabase** | `io.github.jan-tennert.supabase:*-kt` (versi 3.x) | Pustaka multiplatform resmi komunitas Kotlin (modul: `postgrest-kt`, `auth-kt`, `storage-kt`, `realtime-kt`). |
| **Klien HTTP Engine** | Ktor Client CIO Engine (`io.ktor:ktor-client-cio`) | Mesin HTTP non-blocking berbasis coroutine yang ringan dan cepat. |
| **Serialisasi Data** | `kotlinx.serialization` | Serialisasi JSON native Kotlin dengan performa tinggi tanpa refleksi lambat. |
| **Pemuatan Gambar** | Coil Compose (`io.coil-kt:coil-compose`) | Pustaka pemuat gambar berbasis coroutine dengan fitur caching cerdas. |
| **Peta Digital & Marker** | `osmdroid-android` (`org.osmdroid:osmdroid-android`) | Peta OpenStreetMap 100% gratis tanpa memerlukan kartu kredit atau lisensi Google Maps SDK. |
| **Pemilihan & Kompresi Foto** | Android Photo Picker (`PickVisualMedia`) + `Bitmap.compress` | Pemilih foto bawaan Android tanpa izin memori berbahaya, dipadukan utilitas kompresi resolusi 1280px. |
| **Penyimpanan Lokal** | Jetpack DataStore Preferences & Room DB | DataStore untuk token dan status mode, Room untuk cache katalog saat offline. |
| **Tautan Eksternal** | Android Native Intent (`Intent.ACTION_VIEW`) | Membuka WhatsApp (`wa.me`) dan Google Maps rute secara langsung. |
| **Pengujian Klien** | JUnit 5, MockK, Turbine, Compose UI Test | Fondasi pengujian logika bisnis dan antarmuka Jetpack Compose. |

---

## 11. Desain Basis Data Relasional (Supabase PostgreSQL)

### 11.1 Prinsip Desain Basis Data

1. **Model Relasional Murni & Ramping:** Menghapus seluruh tabel dan relasi yang berkaitan dengan transaksi langganan/biaya platform.
2. **Kunci Primer UUID:** Semua tabel utama menggunakan UUID v4 (`default gen_random_uuid()`) untuk mencegah serangan enumerasi data.
3. **Format Finansial Standar:** Kolom moneter selalu bernilai bilangan bulat rupiah (`integer`, dengan akhiran nama `_idr`) tanpa angka desimal.
4. **Data Mutakhir & Konsisten:** Setiap tabel operasional memiliki kolom `created_at` dan `updated_at` bertipe `timestamptz`.
5. **Keamanan Default Tertutup:** RLS aktif di seluruh 22 tabel pada skema `public`. Akses hanya terbuka bila terdapat kebijakan (*policy*) eksplisit.

### 11.2 Diagram Relasi Antar Entitas (*Entity Relationships*)

```text
auth.users (1) ── (1) profiles
                         │
                         ├── (1:N) ── owner_applications
                         ├── (1:1) ── owner_profiles
                         │                 │
                         │                 └── (1:N) ── properties
                         │                                  │
                         │                                  ├── (1:N) ── property_photos
                         │                                  ├── (M:N) ── property_facilities ── (N:M) ── facilities
                         │                                  ├── (1:N) ── rooms
                         │                                  │              │
                         │                                  │              ├── (1:N) ── room_photos
                         │                                  │              ├── (M:N) ── room_facilities
                         │                                  │              └── (1:N) ── occupancies
                         │                                  ├── (1:N) ── inquiries           │
                         │                                  └── (1:N) ── invitation_codes   │
                         │                                                                   │
                         ├── (1:N) ──────────────────────────────────────────────────────────┼── (1:N) ── invoices ── (1:N) ── rent_payments
                         ├── (1:N) ──────────────────────────────────────────────────────────┴── (1:N) ── complaints ── (1:N) ── complaint_photos
                         ├── (1:N) ── favorites
                         ├── (1:N) ── notifications
                         ├── (1:N) ── device_tokens
                         └── (1:N) ── audit_logs
```

### 11.3 Kamus Data (22 Tabel Inti KOSIN)

| No | Nama Tabel | Deskripsi & Tujuan | Kunci Utama (PK) | Relasi Kunci Luar (FK) |
| :---: | --- | --- | --- | --- |
| 1 | `profiles` | Data profil pengguna terdaftar | `id (UUID)` | `id` $\to$ `auth.users(id)` |
| 2 | `owner_applications` | Berkas permohonan menjadi pemilik kos | `id (UUID)` | `user_id` $\to$ `profiles(id)` |
| 3 | `owner_profiles` | Profil terverifikasi pemilik kos | `user_id (UUID)` | `user_id` $\to$ `profiles(id)` |
| 4 | `properties` | Data utama properti kos | `id (UUID)` | `owner_id` $\to$ `owner_profiles` |
| 5 | `property_photos` | Berkas foto galeri properti kos | `id (UUID)` | `property_id` $\to$ `properties` |
| 6 | `facilities` | Master data fasilitas kos dan kamar | `id (SMALLINT)` | - |
| 7 | `property_facilities` | Tabel perantara fasilitas properti | `(property_id, facility_id)` | `property_id` $\to$ `properties`, `facility_id` $\to$ `facilities` |
| 8 | `rooms` | Data detail kamar pada tiap kos | `id (UUID)` | `property_id` $\to$ `properties` |
| 9 | `room_photos` | Galeri foto khusus unit kamar | `id (UUID)` | `room_id` $\to$ `rooms` |
| 10 | `room_facilities` | Tabel perantara fasilitas kamar | `(room_id, facility_id)` | `room_id` $\to$ `rooms`, `facility_id` $\to$ `facilities` |
| 11 | `favorites` | Daftar kos yang disimpan penyewa | `(user_id, property_id)` | `user_id` $\to$ `profiles`, `property_id` $\to$ `properties` |
| 12 | `inquiries` | Form minat sewa dari calon penghuni | `id (UUID)` | `property_id` $\to$ `properties`, `sender_id` $\to$ `profiles` |
| 13 | `invitation_codes` | Token 8 karakter untuk klaim kamar | `id (UUID)` | `room_id` $\to$ `rooms`, `property_id` $\to$ `properties` |
| 14 | `invitation_attempts` | Log percobaan tebus kode undangan | `id (BIGINT)` | `user_id` $\to$ `profiles` |
| 15 | `occupancies` | Data kontrak hunian aktif kamar | `id (UUID)` | `room_id` $\to$ `rooms`, `tenant_id` $\to$ `profiles` |
| 16 | `invoices` | Lembar tagihan sewa bulanan | `id (UUID)` | `occupancy_id` $\to$ `occupancies`, `tenant_id` $\to$ `profiles` |
| 17 | `rent_payments` | Transaksi pembayaran tagihan sewa | `id (UUID)` | `invoice_id` $\to$ `invoices`, `tenant_id` $\to$ `profiles` |
| 18 | `complaints` | Tiket pengaduan masalah fasilitas | `id (UUID)` | `occupancy_id` $\to$ `occupancies`, `tenant_id` $\to$ `profiles` |
| 19 | `complaint_photos` | Foto lampiran bukti kerusakan komplain | `id (UUID)` | `complaint_id` $\to$ `complaints` |
| 20 | `notifications` | Notifikasi in-app untuk pengguna | `id (UUID)` | `user_id` $\to$ `profiles` |
| 21 | `device_tokens` | Token perangkat FCM untuk notifikasi push | `id (UUID)` | `user_id` $\to$ `profiles` |
| 22 | `audit_logs` | Jejak rekam aksi administratif vendor | `id (BIGINT)` | `actor_id` $\to$ `profiles` |

### 11.4 Tipe Data Kustom (PostgreSQL ENUM)

```sql
create type owner_app_status as enum ('pending', 'approved', 'rejected');
create type prop_type        as enum ('putra', 'putri', 'campur');
create type prop_status      as enum ('draft', 'published', 'archived');
create type room_status      as enum ('available', 'occupied', 'unavailable');
create type fac_scope        as enum ('property', 'room');
create type inq_status       as enum ('new', 'contacted', 'closed');
create type inv_code_status  as enum ('active', 'used', 'expired', 'revoked');
create type occ_status       as enum ('active', 'ended');
create type invoice_status   as enum ('unpaid', 'awaiting_verification', 'paid', 'void');
create type pay_method       as enum ('transfer', 'cash', 'ewallet');
create type rent_pay_status  as enum ('awaiting_verification', 'verified', 'rejected');
create type cmp_category     as enum ('fasilitas_rusak', 'kebersihan', 'keamanan', 'air_listrik', 'tetangga', 'lainnya');
create type cmp_status       as enum ('new', 'in_progress', 'resolved');
```

### 11.5 Matriks Kebijakan Row Level Security (RLS)

| Nama Tabel | SELECT (Baca) | INSERT (Tambah) | UPDATE (Ubah) | DELETE (Hapus) |
| --- | --- | --- | --- | --- |
| `profiles` | Publik (Info dasar) / Pemilik Akun | Otomatis via Trigger Auth | Pemilik Akun (Kecuali `is_admin`) | Dilarang |
| `owner_applications` | Pemohon / Admin | Pemohon Akun | Hanya Admin via RPC | Dilarang |
| `owner_profiles` | Publik (Bisnis) / Pemilik / Admin | Hanya via RPC Persetujuan | Pemilik yang Bersangkutan | Dilarang |
| `facilities` | Semua Pengguna (Publik) | Hanya Admin | Hanya Admin | Hanya Admin |
| `properties` | Publik (Jika `published`) / Pemilik | Pemilik Terdaftar | Pemilik yang Bersangkutan | Pemilik (Arsip saja) |
| `rooms`, `*_photos` | Publik (Mengikuti Properti) | Pemilik Properti Terkait | Pemilik Properti Terkait | Pemilik Properti |
| `favorites` | Pemilik Akun Sendiri | Pemilik Akun Sendiri | Dilarang | Pemilik Akun Sendiri |
| `inquiries` | Pengirim / Pemilik Properti | Pengguna Login | Pemilik Properti (Ubah Status) | Dilarang |
| `invitation_codes` | Pemilik Properti Terkait | Pemilik via RPC | Sistem via RPC Penebusan | Dilarang |
| `occupancies` | Penghuni Terkait / Pemilik Kos | Hanya via RPC Penebusan | Hanya via RPC Pengakhiran | Dilarang |
| `invoices` | Penghuni Terkait / Pemilik Kos | Otomatis via `pg_cron` | Sistem via RPC Pembayaran | Dilarang |
| `rent_payments` | Penghuni Terkait / Pemilik Kos | Penghuni yang Ditagih | Pemilik via RPC Verifikasi | Dilarang |
| `complaints` | Penghuni Pelapor / Pemilik Kos | Penghuni Hunian Aktif | Pemilik Kos (Status & Respon) | Dilarang |
| `notifications` | Pemilik Akun Penerima | Sistem / Admin | Pemilik Akun (`is_read`) | Pemilik Akun |
| `audit_logs` | Hanya Admin Vendor | Hanya Sistem / Trigger | Dilarang | Dilarang |

---

## 12. Desain API dan Integrasi SDK Kotlin (`supabase-kt`)

### 12.1 Format Pemanggilan di Android (Kotlin Code Snippets)

#### A. Inisialisasi Supabase Client (Singleton via Hilt)

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object SupabaseModule {

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth)
            install(Postgrest)
            install(Storage)
            install(Realtime)
        }
    }
}
```

#### B. Pencarian Katalog Kos Publik (RPC `rpc_search_properties`)

```kotlin
suspend fun searchProperties(
    query: String?,
    district: String?,
    minPrice: Int?,
    maxPrice: Int?,
    type: String?,
    facilityIds: List<Int>?,
    onlyAvailable: Boolean,
    page: Int
): List<PropertyCatalogDto> {
    return supabase.postgrest.rpc(
        function = "rpc_search_properties",
        parameters = buildJsonObject {
            put("p_query", query)
            put("p_district", district)
            put("p_min_price", minPrice)
            put("p_max_price", maxPrice)
            put("p_type", type)
            facilityIds?.let { ids ->
                put("p_facility_ids", buildJsonArray { ids.forEach { add(it) } })
            }
            put("p_only_available", onlyAvailable)
            put("p_limit", 10)
            put("p_offset", (page - 1) * 10)
        }
    ).decodeList<PropertyCatalogDto>()
}
```

#### C. Publikasi Properti Kos (RPC `rpc_publish_property`)

```kotlin
suspend fun publishProperty(propertyId: String) {
    supabase.postgrest.rpc(
        function = "rpc_publish_property",
        parameters = buildJsonObject {
            put("p_property_id", propertyId)
        }
    )
}
```

#### D. Tebus Kode Undangan Kamar (RPC `rpc_redeem_invitation`)

```kotlin
suspend fun redeemInvitationCode(code: String): RedeemResultDto {
    return supabase.postgrest.rpc(
        function = "rpc_redeem_invitation",
        parameters = buildJsonObject {
            put("p_code", code.trim().uppercase())
        }
    ).decodeSingle<RedeemResultDto>()
}
```

#### E. Kompresi Gambar & Unggah Bukti Bayar Sewa

```kotlin
suspend fun uploadRentPaymentProof(
    invoiceId: String,
    imageBytes: ByteArray
): String {
    val userId = supabase.auth.currentUserOrNull()?.id ?: throw IllegalStateException("Not authenticated")
    val fileName = "$userId/${invoiceId}-${UUID.randomUUID()}.jpg"
    
    val bucket = supabase.storage.from("rent-proofs")
    bucket.upload(path = fileName, data = imageBytes) {
        upsert = false
    }
    return fileName
}
```

### 12.2 Penanganan Kode Galat Standar (*Error Handling*)

Fungsi database melempar pengecualian SQLSTATE `P0001` dengan pesan teks pendek:

| Pesan Galat Database | Makna Bisnis | Aksi Tindak Lanjut pada UI Klien Android |
| --- | --- | --- |
| `PROPERTY_INCOMPLETE` | Kelengkapan data properti belum terpenuhi | Menampilkan daftar data yang belum lengkap (foto/kamar/koordinat) |
| `NOT_OWNER` | Bukan pemilik kos yang bersangkutan | Menampilkan notifikasi "Akses ditolak" |
| `INVITE_INVALID` | Kode undangan salah / tidak ada | Menampilkan notifikasi "Kode salah atau tidak terdaftar" |
| `INVITE_EXPIRED` | Kode telah lewat 7 hari | Menampilkan pesan "Kode telah kedaluwarsa, minta kode baru ke pemilik" |
| `INVITE_USED` | Kode telah digunakan sebelumnya | Menampilkan pesan "Kode sudah pernah dipakai" |
| `INVITE_RATE_LIMIT` | Terlalu banyak percobaan salah | Menonaktifkan tombol tebus selama 60 menit |
| `ROOM_OCCUPIED` | Kamar masih memiliki hunian aktif | Menolak pembuatan kode baru pada kamar bersangkutan |

---

## 13. Struktur Proyek Android Native (Kotlin MVVM)

```text
kosin/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/kosin/app/
│       │   │   ├── KosinApplication.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── core/
│       │   │   │   ├── di/                    (Hilt Injeksi: SupabaseModule, LocalModule)
│       │   │   │   ├── network/               (Ktor Config, Error Parser, NetworkHelper)
│       │   │   │   ├── theme/                 (Color, Theme, Type, Shape Material 3)
│       │   │   │   ├── util/                  (FormatCurrency, DateUtils, ImageCompressor)
│       │   │   │   └── components/            (TopBar, NavigationBar, KosCard, StateView)
│       │   │   ├── data/
│       │   │   │   ├── local/                 (Room DAO, Entities, DataStore SessionManager)
│       │   │   │   ├── remote/dto/            (kotlinx.serialization Data Transfer Objects)
│       │   │   │   └── repository/            (Implementasi interface repository Supabase)
│       │   │   ├── domain/
│       │   │   │   ├── model/                 (Domain Data Class bersih)
│       │   │   │   └── repository/            (Interface kontrak repository)
│       │   │   └── presentation/              (UI Jetpack Compose & ViewModel)
│       │   │       ├── auth/                  (LoginScreen, RegisterScreen, AuthViewModel)
│       │   │       ├── catalog/               (CatalogScreen, DetailScreen, FilterSheet)
│       │   │       ├── map/                   (MapScreen OSM wrapper AndroidView)
│       │   │       ├── favorites/             (FavoriteListScreen, FavoriteViewModel)
│       │   │       ├── owner/
│       │   │       │   ├── registration/      (ApplyOwnerScreen, StatusApplicationScreen)
│       │   │       │   ├── dashboard/         (OwnerDashboardScreen, ToggleModeSwitch)
│       │   │       │   ├── property/          (PropertyListScreen, AddEditPropertyScreen)
│       │   │       │   └── room/              (RoomListScreen, AddEditRoomScreen)
│       │   │       ├── resident/
│       │   │       │   ├── claim/             (RedeemInviteScreen, RedeemViewModel)
│       │   │       │   └── dashboard/         (ResidentDashboardScreen, ResidentViewModel)
│       │   │       ├── billing/               (InvoiceListScreen, PayInvoiceScreen)
│       │   │       ├── complaints/            (ComplaintListScreen, CreateComplaintScreen)
│       │   │       └── profile/               (ProfileScreen, AccountSettingsScreen)
│       │   └── res/                           (drawable, values, xml osmdroid)
│       └── test/                              (Unit Test ViewModel & Repository)
├── gradle/
│   └── libs.versions.toml                     (Gradle Version Catalog)
├── supabase/
│   ├── migrations/                            (Berkas SQL DDL bernomor)
│   └── seed.sql                               (Data awal fasilitas)
└── README.md
```

---

## 14. Rencana Implementasi & Pembagian Tugas Kelompok (5 Orang)

### 14.1 Matriks Pembagian Peran Tim

| Peran | Fokus Utama | Modul Tanggung Jawab | Anggota Tim (Isi Nama) |
| --- | --- | --- | --- |
| **Anggota 1** | **Backend, Database & Security** | Migrasi Database Supabase (22 tabel), RLS Policies, Stored Procedures/RPC, pg_cron sewa bulanan, Konfigurasi Storage, dan Supabase Dashboard Vendor Ops. | `[Nama Anggota 1]` |
| **Anggota 2** | **Android Lead & Core Architecture** | Setup Hilt, Navigasi Compose, Integrasi `supabase-kt`, SessionManager DataStore, Desain Sistem Material 3, Modul M1 (Autentikasi & Profil). | `[Nama Anggota 2]` |
| **Anggota 3** | **Mobile: Penjelajah & Pencari Kos** | Modul M2 (Katalog, Filter, Detail Kos, Peta `osmdroid`) dan Modul M3 (Favorit, WhatsApp Intent, Kirim Minat). | `[Nama Anggota 3]` |
| **Anggota 4** | **Mobile: Manajemen Pemilik Kos** | Modul M4 (Pendaftaran Pemilik, Toggle Mode), Modul M5 & M6 (Kelola Properti & Kamar, Kompresi Foto, Publikasi Gratis). | `[Nama Anggota 4]` |
| **Anggota 5** | **Mobile: Hunian, Tagihan Sewa & QA** | Modul M7 (Kode Undangan & Hunian), Modul M8 (Tagihan Sewa), Modul M9 (Pengaduan), Modul M10 (Notifikasi in-app), dan Pengujian UAT. | `[Nama Anggota 5]` |

### 14.2 Garis Waktu Pengembangan (Sprint 8 Minggu)

```text
Minggu 1: Fondasi Skema Database Supabase (22 Tabel), Setup Project Android Studio, Hilt & Tema
Minggu 2: Selesai M1 (Auth & Profil), Seed Data Fasilitas & Kos Madiun, M2 (Katalog Dasar)
Minggu 3: Selesai M2 (Peta OSM, Filter multi-kriteria), M3 (WhatsApp Intent & Favorit)
Minggu 4: Selesai M4 (Pendaftaran Pemilik & Switch Mode), M5 (Kelola Properti & Upload Foto)
Minggu 5: Selesai M6 (Kelola Kamar & Status Kamar), Publikasi Kos Gratis
Minggu 6: Selesai M7 (Kode Undangan & Hunian Aktif), M8 (Penerbitan Tagihan Sewa & Bukti Bayar)
Minggu 7: Selesai M9 (Pengaduan Berkas), M10 (Notifikasi In-App), Cache Offline Room
Minggu 8: Pengujian RLS Antar-Akun, UAT Pilot 3-5 Pemilik Kos Madiun, Pembuatan Laporan
```

---

## 15. Strategi Pengujian dan Skenario UAT

| ID | Skenario Pengujian | Hasil yang Diharapkan | Modul Terkait |
| :---: | --- | --- | :---: |
| **UAT-01** | Tamu membuka aplikasi, memfilter tipe kos 'Putri' di kecamatan 'Taman' | Tampil daftar kos yang relevan; nomor WhatsApp disembunyikan sampai login | M2 |
| **UAT-02** | Tamu menekan tombol 'Hubungi Pemilik' | Aplikasi membuka dialog login; setelah login berhasil, WhatsApp langsung terbuka | M1, M3 |
| **UAT-03** | Penyewa mengajukan diri sebagai pemilik kos | Berkas tersimpan `pending`; setelah disetujui Vendor, menu Beralih Mode muncul | M4 |
| **UAT-04** | Pemilik mempublikasikan properti kos secara gratis | Properti berubah `published` dan seketika tayang di katalog umum | M5, BR-02 |
| **UAT-05** | Pemilik membuat kode undangan untuk Kamar 01 | Kode 8 karakter terbit; berlaku 7 hari dan dapat disalin ke clipboard | M7 |
| **UAT-06** | Calon penyewa memasukkan kode undangan kamar | Status kamar otomatis berubah menjadi Terisi; dashboard hunian penyewa terbuka | M7, BR-07 |
| **UAT-07** | Penghuni mengunggah bukti transfer tagihan sewa ke pemilik | Status tagihan menjadi 'Menunggu Verifikasi'; pemilik dapat menyetujui menjadi Lunas | M8 |
| **UAT-08** | Penghuni mengirim tiket pengaduan keran bocor dengan foto | Tiket masuk ke dashboard pemilik; pemilik merespons status menjadi 'Diproses' | M9 |
| **UAT-09** | Pemilik A mencoba membaca data tagihan Pemilik B melalui API langsung | Permintaan ditolak seketika oleh kebijakan PostgreSQL RLS (403 Forbidden) | NFR, BR-05 |
| **UAT-10** | Aplikasi dibuka dalam mode pesawat (tanpa internet) | Menampilkan data katalog terakhir dari cache Room dengan label indikator offline | NFR |

---

## Lampiran A: Skema Lengkap SQL Supabase (Ready-to-Run DDL)

> **Panduan Penggunaan:** Salin dan jalankan seluruh blok skrip SQL berikut di menu **SQL Editor** pada Supabase Dashboard Anda secara berurutan.

```sql
-- =============================================================================
-- KOSIN DATABASE INITIALIZATION SCRIPT (SUPABASE POSTGRESQL)
-- Versi: 3.1 (Model 100% Gratis - Seluruh Fitur Berlangganan Dihapus)
-- =============================================================================

-- =============================================================================
-- A.1 EKSTENSI DAN ENUM TYPES
-- =============================================================================
create extension if not exists pgcrypto;

create type owner_app_status as enum ('pending', 'approved', 'rejected');
create type prop_type        as enum ('putra', 'putri', 'campur');
create type prop_status      as enum ('draft', 'published', 'archived');
create type room_status      as enum ('available', 'occupied', 'unavailable');
create type fac_scope        as enum ('property', 'room');
create type inq_status       as enum ('new', 'contacted', 'closed');
create type inv_code_status  as enum ('active', 'used', 'expired', 'revoked');
create type occ_status       as enum ('active', 'ended');
create type invoice_status   as enum ('unpaid', 'awaiting_verification', 'paid', 'void');
create type pay_method       as enum ('transfer', 'cash', 'ewallet');
create type rent_pay_status  as enum ('awaiting_verification', 'verified', 'rejected');
create type cmp_category     as enum ('fasilitas_rusak', 'kebersihan', 'keamanan', 'air_listrik', 'tetangga', 'lainnya');
create type cmp_status       as enum ('new', 'in_progress', 'resolved');

-- =============================================================================
-- A.2 DEFINISI TABEL RELASIONAL (22 TABEL)
-- =============================================================================

-- 1. Profiles (Terkoneksi ke auth.users)
create table profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default '',
  phone text,
  avatar_url text,
  is_admin boolean not null default false,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. Owner Applications (Pengajuan Calon Pemilik)
create table owner_applications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  business_name text not null,
  whatsapp_number text not null,
  bank_name text not null,
  bank_account_number text not null,
  bank_account_name text not null,
  status owner_app_status not null default 'pending',
  reject_reason text,
  reviewed_by uuid references profiles(id),
  reviewed_at timestamptz,
  created_at timestamptz not null default now()
);
create unique index idx_one_pending_app on owner_applications(user_id) where status = 'pending';

-- 3. Owner Profiles (Profil Pemilik yang Disetujui)
create table owner_profiles (
  user_id uuid primary key references profiles(id) on delete cascade,
  business_name text not null,
  whatsapp_number text not null,
  bank_name text not null,
  bank_account_number text not null,
  bank_account_name text not null,
  is_active boolean not null default true,
  approved_at timestamptz not null default now()
);

-- 4. Properties (Data Kosan)
create table properties (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references owner_profiles(user_id) on delete cascade,
  name text not null,
  property_type prop_type not null default 'campur',
  description text,
  rules text,
  address text not null,
  district text not null,
  city text not null default 'Madiun',
  latitude numeric(9,6) not null,
  longitude numeric(9,6) not null,
  contact_whatsapp text not null,
  min_price_idr integer not null default 0,
  status prop_status not null default 'draft',
  published_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index idx_properties_catalog on properties(status, district);
create index idx_properties_owner on properties(owner_id, status);

-- 5. Property Photos (Galeri Kosan)
create table property_photos (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references properties(id) on delete cascade,
  storage_path text not null,
  sort_order integer not null default 0,
  is_cover boolean not null default false
);

-- 6. Facilities (Master Data Fasilitas)
create table facilities (
  id smallint generated always as identity primary key,
  code text not null unique,
  name text not null,
  icon text,
  scope fac_scope not null
);

-- 7. Property Facilities (Relasi M:N Fasilitas Kos)
create table property_facilities (
  property_id uuid references properties(id) on delete cascade,
  facility_id smallint references facilities(id) on delete cascade,
  primary key (property_id, facility_id)
);

-- 8. Rooms (Data Unit Kamar)
create table rooms (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references properties(id) on delete cascade,
  name text not null,
  room_type text not null default 'Standar',
  floor integer not null default 1,
  size_m2 numeric(5,1),
  capacity integer not null default 1,
  price_idr integer not null check (price_idr > 0),
  description text,
  status room_status not null default 'available',
  status_updated_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (property_id, name)
);
create index idx_rooms_property on rooms(property_id, status);

-- 9. Room Photos (Foto Kamar)
create table room_photos (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references rooms(id) on delete cascade,
  storage_path text not null,
  sort_order integer not null default 0
);

-- 10. Room Facilities (Relasi M:N Fasilitas Kamar)
create table room_facilities (
  room_id uuid references rooms(id) on delete cascade,
  facility_id smallint references facilities(id) on delete cascade,
  primary key (room_id, facility_id)
);

-- 11. Favorites (Kos Simpanan Penyewa)
create table favorites (
  user_id uuid references profiles(id) on delete cascade,
  property_id uuid references properties(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, property_id)
);

-- 12. Inquiries (Minat Sewa dari Calon Penghuni)
create table inquiries (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references properties(id) on delete cascade,
  room_id uuid references rooms(id) on delete set null,
  sender_id uuid not null references profiles(id) on delete cascade,
  name text not null,
  contact text not null,
  message text,
  status inq_status not null default 'new',
  created_at timestamptz not null default now()
);

-- 13. Invitation Codes (Token 8 Digit untuk Kamar)
create table invitation_codes (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references rooms(id) on delete cascade,
  property_id uuid not null references properties(id) on delete cascade,
  code text not null unique,
  created_by uuid not null references profiles(id) on delete cascade,
  expires_at timestamptz not null default now() + interval '7 days',
  status inv_code_status not null default 'active',
  used_by uuid references profiles(id) on delete set null,
  used_at timestamptz,
  created_at timestamptz not null default now()
);

-- 14. Invitation Attempts (Pencegahan Brute-Force Kode)
create table invitation_attempts (
  id bigint generated always as identity primary key,
  user_id uuid not null references profiles(id) on delete cascade,
  success boolean not null,
  created_at timestamptz not null default now()
);
create index idx_inv_attempts on invitation_attempts(user_id, created_at desc);

-- 15. Occupancies (Hunian Aktif)
create table occupancies (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references rooms(id) on delete cascade,
  property_id uuid not null references properties(id) on delete cascade,
  tenant_id uuid not null references profiles(id) on delete cascade,
  invitation_id uuid references invitation_codes(id),
  start_date date not null default current_date,
  end_date date,
  monthly_rent_idr integer not null check (monthly_rent_idr > 0),
  due_day smallint not null default 1 check (due_day between 1 and 28),
  status occ_status not null default 'active',
  created_at timestamptz not null default now()
);
create unique index idx_one_active_occ_room on occupancies(room_id) where status = 'active';

-- 16. Invoices (Tagihan Sewa Bulanan)
create table invoices (
  id uuid primary key default gen_random_uuid(),
  occupancy_id uuid not null references occupancies(id) on delete cascade,
  property_id uuid not null references properties(id) on delete cascade,
  owner_id uuid not null references owner_profiles(user_id) on delete cascade,
  tenant_id uuid not null references profiles(id) on delete cascade,
  period date not null,
  amount_idr integer not null check (amount_idr > 0),
  due_date date not null,
  status invoice_status not null default 'unpaid',
  note text,
  created_at timestamptz not null default now(),
  unique (occupancy_id, period)
);
create index idx_invoices_tenant on invoices(tenant_id, period desc);
create index idx_invoices_owner on invoices(owner_id, status);

-- 17. Rent Payments (Pembayaran Sewa oleh Penghuni)
create table rent_payments (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references invoices(id) on delete cascade,
  tenant_id uuid not null references profiles(id) on delete cascade,
  amount_idr integer not null check (amount_idr > 0),
  paid_at timestamptz not null default now(),
  method pay_method not null default 'transfer',
  proof_path text,
  note text,
  status rent_pay_status not null default 'awaiting_verification',
  reject_reason text,
  verified_by uuid references profiles(id),
  verified_at timestamptz,
  created_at timestamptz not null default now()
);
create index idx_rent_payments_invoice on rent_payments(invoice_id);

-- 18. Complaints (Pengaduan Kerusakan/Keluhan)
create table complaints (
  id uuid primary key default gen_random_uuid(),
  occupancy_id uuid not null references occupancies(id) on delete cascade,
  property_id uuid not null references properties(id) on delete cascade,
  tenant_id uuid not null references profiles(id) on delete cascade,
  owner_id uuid not null references owner_profiles(user_id) on delete cascade,
  category cmp_category not null default 'lainnya',
  description text not null,
  status cmp_status not null default 'new',
  owner_response text,
  resolved_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 19. Complaint Photos (Foto Bukti Keluhan)
create table complaint_photos (
  id uuid primary key default gen_random_uuid(),
  complaint_id uuid not null references complaints(id) on delete cascade,
  storage_path text not null
);

-- 20. Notifications (Notifikasi Dalam Aplikasi)
create table notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  type text not null,
  title text not null,
  body text,
  data jsonb not null default '{}'::jsonb,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);
create index idx_notifications_user on notifications(user_id, is_read, created_at desc);

-- 21. Device Tokens (FCM Push Notifications)
create table device_tokens (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  token text not null unique,
  platform text not null default 'android',
  created_at timestamptz not null default now()
);

-- 22. Audit Logs (Log Aktivitas Administratif)
create table audit_logs (
  id bigint generated always as identity primary key,
  actor_id uuid references profiles(id) on delete set null,
  action text not null,
  entity_type text,
  entity_id uuid,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

-- =============================================================================
-- A.3 FUNGSI BANTU DAN TRIGGER BASIS DATA
-- =============================================================================

-- Fungsi cek hak akses admin
create or replace function is_admin() returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((select p.is_admin from profiles p where p.id = auth.uid()), false);
$$;

-- Trigger membuat profile otomatis saat registrasi di Supabase Auth
create or replace function handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into profiles (id, full_name, phone)
  values (
    new.id,
    coalesce(new.raw_user_meta_data->>'full_name', ''),
    new.raw_user_meta_data->>'phone'
  );
  return new;
end;
$$;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function handle_new_user();

-- Trigger mencegah pemilik publikasi langsung tanpa lewat RPC
create or replace function block_direct_publish() returns trigger
language plpgsql as $$
begin
  if new.status = 'published' and old.status is distinct from 'published'
     and coalesce(current_setting('app.allow_publish', true), '') <> 'on' then
    raise exception 'USE_PUBLISH_RPC';
  end if;
  new.updated_at := now();
  return new;
end;
$$;

create trigger trg_block_publish
  before update on properties
  for each row execute function block_direct_publish();

-- Trigger menyinkronkan status_updated_at pada kamar
create or replace function touch_room() returns trigger
language plpgsql as $$
begin
  if new.status is distinct from old.status then
    new.status_updated_at := now();
  end if;
  new.updated_at := now();
  return new;
end;
$$;

create trigger trg_touch_room
  before update on rooms
  for each row execute function touch_room();

-- Trigger menyinkronkan min_price_idr pada properti
create or replace function sync_min_price() returns trigger
language plpgsql security definer set search_path = public as $$
declare
  pid uuid := case when tg_op = 'DELETE' then old.property_id else new.property_id end;
begin
  update properties
  set min_price_idr = coalesce((select min(price_idr) from rooms where property_id = pid), 0)
  where id = pid;
  return null;
end;
$$;

create trigger trg_sync_price
  after insert or update of price_idr or delete on rooms
  for each row execute function sync_min_price();

-- =============================================================================
-- A.4 STORED PROCEDURES / RPC FUNCTIONS
-- =============================================================================

-- RPC 1: Cari Kos Berpaginasi dengan Multi-Filter
create or replace function rpc_search_properties(
  p_query text default null,
  p_district text default null,
  p_min_price int default null,
  p_max_price int default null,
  p_type text default null,
  p_facility_ids int[] default null,
  p_only_available boolean default false,
  p_limit int default 10,
  p_offset int default 0
)
returns table (
  id uuid,
  name text,
  property_type prop_type,
  district text,
  address text,
  latitude numeric,
  longitude numeric,
  min_price_idr int,
  cover_path text,
  available_rooms bigint
)
language sql stable security definer set search_path = public as $$
  select
    p.id,
    p.name,
    p.property_type,
    p.district,
    p.address,
    p.latitude,
    p.longitude,
    p.min_price_idr,
    (select pp.storage_path from property_photos pp where pp.property_id = p.id order by pp.is_cover desc, pp.sort_order asc limit 1) as cover_path,
    (select count(*) from rooms r where r.property_id = p.id and r.status = 'available') as available_rooms
  from properties p
  join owner_profiles op on op.user_id = p.owner_id
  where p.status = 'published'
    and op.is_active = true
    and (p_query is null or p.name ilike '%' || p_query || '%' or p.address ilike '%' || p_query || '%')
    and (p_district is null or p.district = p_district)
    and (p_type is null or p.property_type::text = p_type)
    and (p_min_price is null or p.min_price_idr >= p_min_price)
    and (p_max_price is null or p.min_price_idr <= p_max_price)
    and (
      p_facility_ids is null or
      p_facility_ids <@ (select coalesce(array_agg(pf.facility_id), '{}') from property_facilities pf where pf.property_id = p.id)
    )
    and (
      not p_only_available or
      exists (select 1 from rooms r where r.property_id = p.id and r.status = 'available')
    )
  order by p.published_at desc nulls last
  limit p_limit offset p_offset;
$$;

-- RPC 2: Ambil Kontak WhatsApp Pemilik (Hanya Pengguna Login)
create or replace function rpc_get_owner_contact(p_property_id uuid)
returns text
language plpgsql security definer set search_path = public as $$
declare
  w_contact text;
begin
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED';
  end if;
  select contact_whatsapp into w_contact from properties where id = p_property_id and status = 'published';
  if not found then
    raise exception 'PROPERTY_NOT_FOUND';
  end if;
  return w_contact;
end;
$$;

-- RPC 3: Pengajuan Pemilik Kos
create or replace function rpc_submit_owner_application(
  p_business_name text,
  p_whatsapp text,
  p_bank_name text,
  p_account_no text,
  p_account_name text
)
returns uuid
language plpgsql security definer set search_path = public as $$
declare
  v_app_id uuid;
begin
  if auth.uid() is null then raise exception 'AUTH_REQUIRED'; end if;
  if exists (select 1 from owner_applications where user_id = auth.uid() and status = 'pending') then
    raise exception 'PENDING_APPLICATION_EXISTS';
  end if;
  insert into owner_applications (
    user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name
  ) values (
    auth.uid(), p_business_name, p_whatsapp, p_bank_name, p_account_no, p_account_name
  ) returning id into v_app_id;
  return v_app_id;
end;
$$;

-- RPC 4: Verifikasi Pengajuan Pemilik oleh Vendor/Admin
create or replace function rpc_review_owner_application(
  p_application_id uuid,
  p_approve boolean,
  p_reason text default null
)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_app owner_applications%rowtype;
begin
  if not is_admin() then raise exception 'NOT_ADMIN'; end if;
  select * into v_app from owner_applications where id = p_application_id and status = 'pending';
  if not found then raise exception 'APPLICATION_NOT_FOUND'; end if;

  if p_approve then
    update owner_applications
    set status = 'approved', reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;

    insert into owner_profiles (
      user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name
    ) values (
      v_app.user_id, v_app.business_name, v_app.whatsapp_number, v_app.bank_name, v_app.bank_account_number, v_app.bank_account_name
    ) on conflict (user_id) do update set
      business_name = excluded.business_name,
      whatsapp_number = excluded.whatsapp_number,
      is_active = true;

    insert into notifications (user_id, type, title, body)
    values (v_app.user_id, 'owner_approved', 'Pengajuan Pemilik Disetujui', 'Selamat, akun Anda telah disetujui sebagai Pemilik Kos. Anda dapat langsung mengelola dan menerbitkan kos secara gratis.');
  else
    update owner_applications
    set status = 'rejected', reject_reason = p_reason, reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;

    insert into notifications (user_id, type, title, body)
    values (v_app.user_id, 'owner_rejected', 'Pengajuan Pemilik Ditolak', coalesce(p_reason, 'Pengajuan Anda belum memenuhi persyaratan.'));
  end if;
end;
$$;

-- RPC 5: Publikasi Properti Kos (Gratis)
create or replace function rpc_publish_property(p_property_id uuid)
returns void
language plpgsql security definer set search_path = public as $$
declare
  p properties%rowtype;
  photo_cnt int;
  room_cnt int;
begin
  select * into p from properties where id = p_property_id and owner_id = auth.uid();
  if not found then raise exception 'PROPERTY_NOT_FOUND'; end if;

  -- Cek kelengkapan
  select count(*) into photo_cnt from property_photos where property_id = p_property_id;
  select count(*) into room_cnt from rooms where property_id = p_property_id;
  if p.address is null or p.latitude is null or photo_cnt < 1 or room_cnt < 1 then
    raise exception 'PROPERTY_INCOMPLETE';
  end if;

  perform set_config('app.allow_publish', 'on', true);
  update properties set status = 'published', published_at = now() where id = p_property_id;
end;
$$;

-- RPC 6: Buat Kode Undangan Kamar
create or replace function rpc_create_invitation(p_room_id uuid)
returns text
language plpgsql security definer set search_path = public as $$
declare
  v_code text;
  v_prop_id uuid;
begin
  select p.id into v_prop_id
  from rooms r join properties p on p.id = r.property_id
  where r.id = p_room_id and p.owner_id = auth.uid();
  
  if not found then raise exception 'NOT_ROOM_OWNER'; end if;
  if exists (select 1 from occupancies where room_id = p_room_id and status = 'active') then
    raise exception 'ROOM_OCCUPIED';
  end if;

  -- Generate 8 karakter unik alfanumerik
  v_code := upper(substring(replace(encode(gen_random_bytes(6), 'base64'), '/', 'X') from 1 for 8));
  
  -- Nonaktifkan kode aktif lama pada kamar ini jika ada
  update invitation_codes set status = 'revoked' where room_id = p_room_id and status = 'active';

  insert into invitation_codes (room_id, property_id, code, created_by)
  values (p_room_id, v_prop_id, v_code, auth.uid());

  return v_code;
end;
$$;

-- RPC 7: Penebusan Kode Undangan Kamar (Atomik)
create or replace function rpc_redeem_invitation(p_code text)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  v_inv invitation_codes%rowtype;
  v_room rooms%rowtype;
  v_fail_cnt int;
  v_occ_id uuid;
begin
  if auth.uid() is null then raise exception 'AUTH_REQUIRED'; end if;

  -- Rate limit 5 gagal per jam
  select count(*) into v_fail_cnt
  from invitation_attempts
  where user_id = auth.uid() and not success and created_at > now() - interval '1 hour';
  
  if v_fail_cnt >= 5 then raise exception 'INVITE_RATE_LIMIT'; end if;

  select * into v_inv from invitation_codes where code = trim(p_code);
  if not found or v_inv.status <> 'active' then
    insert into invitation_attempts (user_id, success) values (auth.uid(), false);
    raise exception 'INVITE_INVALID';
  end if;

  if v_inv.expires_at < now() then
    update invitation_codes set status = 'expired' where id = v_inv.id;
    insert into invitation_attempts (user_id, success) values (auth.uid(), false);
    raise exception 'INVITE_EXPIRED';
  end if;

  select * into v_room from rooms where id = v_inv.room_id;
  if v_room.status = 'occupied' then
    raise exception 'ROOM_OCCUPIED';
  end if;

  -- Eksekusi Atomik Penebusan
  update invitation_codes
  set status = 'used', used_by = auth.uid(), used_at = now()
  where id = v_inv.id;

  update rooms set status = 'occupied', status_updated_at = now() where id = v_room.id;

  insert into occupancies (
    room_id, property_id, tenant_id, invitation_id, monthly_rent_idr, due_day
  ) values (
    v_room.id, v_inv.property_id, auth.uid(), v_inv.id, v_room.price_idr, 1
  ) returning id into v_occ_id;

  insert into invitation_attempts (user_id, success) values (auth.uid(), true);

  return jsonb_build_object(
    'occupancy_id', v_occ_id,
    'room_id', v_room.id,
    'property_id', v_inv.property_id
  );
end;
$$;

-- RPC 8: Akhiri Masa Hunian
create or replace function rpc_end_occupancy(p_occupancy_id uuid)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_occ occupancies%rowtype;
begin
  select o.* into v_occ
  from occupancies o join properties p on p.id = o.property_id
  where o.id = p_occupancy_id and p.owner_id = auth.uid() and o.status = 'active';
  
  if not found then raise exception 'OCCUPANCY_NOT_FOUND'; end if;

  update occupancies set status = 'ended', end_date = current_date where id = p_occupancy_id;
  update rooms set status = 'available', status_updated_at = now() where id = v_occ.room_id;
end;
$$;

-- RPC 9: Verifikasi Pembayaran Sewa oleh Pemilik Kos
create or replace function rpc_verify_rent_payment(
  p_payment_id uuid,
  p_approve boolean,
  p_reason text default null
)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_pay rent_payments%rowtype;
  v_inv invoices%rowtype;
begin
  select * into v_pay from rent_payments where id = p_payment_id and status = 'awaiting_verification';
  if not found then raise exception 'PAYMENT_NOT_FOUND'; end if;

  select * into v_inv from invoices where id = v_pay.invoice_id and owner_id = auth.uid();
  if not found then raise exception 'NOT_INVOICE_OWNER'; end if;

  if p_approve then
    update rent_payments set status = 'verified', verified_by = auth.uid(), verified_at = now() where id = p_payment_id;
    update invoices set status = 'paid' where id = v_pay.invoice_id;
    insert into notifications (user_id, type, title, body)
    values (v_pay.tenant_id, 'rent_verified', 'Pembayaran Sewa Diterima', 'Pembayaran tagihan sewa Anda telah diverifikasi lunas.');
  else
    update rent_payments set status = 'rejected', reject_reason = p_reason, verified_by = auth.uid(), verified_at = now() where id = p_payment_id;
    update invoices set status = 'unpaid' where id = v_pay.invoice_id;
    insert into notifications (user_id, type, title, body)
    values (v_pay.tenant_id, 'rent_rejected', 'Pembayaran Sewa Ditolak', coalesce(p_reason, 'Bukti transfer tidak valid. Silakan unggah ulang.'));
  end if;
end;
$$;

-- =============================================================================
-- A.5 ROW LEVEL SECURITY (RLS) POLICIES
-- =============================================================================

alter table profiles enable row level security;
alter table owner_applications enable row level security;
alter table owner_profiles enable row level security;
alter table properties enable row level security;
alter table property_photos enable row level security;
alter table facilities enable row level security;
alter table property_facilities enable row level security;
alter table rooms enable row level security;
alter table room_photos enable row level security;
alter table room_facilities enable row level security;
alter table favorites enable row level security;
alter table inquiries enable row level security;
alter table invitation_codes enable row level security;
alter table invitation_attempts enable row level security;
alter table occupancies enable row level security;
alter table invoices enable row level security;
alter table rent_payments enable row level security;
alter table complaints enable row level security;
alter table complaint_photos enable row level security;
alter table notifications enable row level security;
alter table device_tokens enable row level security;
alter table audit_logs enable row level security;

-- Policies: Profiles
create policy "Profiles visible to everyone" on profiles for select using (true);
create policy "Users can update their own profile" on profiles for update using (auth.uid() = id);

-- Policies: Facilities (Public Read)
create policy "Facilities read public" on facilities for select using (true);

-- Policies: Properties & Rooms (Public read if published)
create policy "Published properties visible to all" on properties for select
  using (status = 'published' or owner_id = auth.uid() or is_admin());

create policy "Owners manage own properties" on properties for all
  using (owner_id = auth.uid());

create policy "Rooms visible to all if property published" on rooms for select
  using (exists (select 1 from properties p where p.id = rooms.property_id and (p.status = 'published' or p.owner_id = auth.uid() or is_admin())));

create policy "Owners manage rooms" on rooms for all
  using (exists (select 1 from properties p where p.id = rooms.property_id and p.owner_id = auth.uid()));

-- Policies: Photos & Facilities Relation
create policy "Photos visible with parent" on property_photos for select
  using (exists (select 1 from properties p where p.id = property_photos.property_id and (p.status = 'published' or p.owner_id = auth.uid())));
create policy "Owners manage property photos" on property_photos for all
  using (exists (select 1 from properties p where p.id = property_photos.property_id and p.owner_id = auth.uid()));

create policy "Prop facilities visible" on property_facilities for select using (true);
create policy "Owners manage prop facilities" on property_facilities for all
  using (exists (select 1 from properties p where p.id = property_facilities.property_id and p.owner_id = auth.uid()));

create policy "Room photos visible" on room_photos for select using (true);
create policy "Owners manage room photos" on room_photos for all
  using (exists (select 1 from rooms r join properties p on p.id = r.property_id where r.id = room_photos.room_id and p.owner_id = auth.uid()));

create policy "Room facilities visible" on room_facilities for select using (true);
create policy "Owners manage room facilities" on room_facilities for all
  using (exists (select 1 from rooms r join properties p on p.id = r.property_id where r.id = room_facilities.room_id and p.owner_id = auth.uid()));

-- Policies: Favorites
create policy "Users view own favorites" on favorites for select using (user_id = auth.uid());
create policy "Users manage own favorites" on favorites for all using (user_id = auth.uid());

-- Policies: Inquiries
create policy "Inquiries visible to sender and owner" on inquiries for select
  using (sender_id = auth.uid() or exists (select 1 from properties p where p.id = inquiries.property_id and p.owner_id = auth.uid()));
create policy "Users can insert inquiry" on inquiries for insert with check (sender_id = auth.uid());

-- Policies: Invitation Codes
create policy "Owners manage invitation codes" on invitation_codes for all
  using (exists (select 1 from properties p where p.id = invitation_codes.property_id and p.owner_id = auth.uid()));

-- Policies: Occupancies
create policy "Occupancies visible to resident and owner" on occupancies for select
  using (tenant_id = auth.uid() or exists (select 1 from properties p where p.id = occupancies.property_id and p.owner_id = auth.uid()));

-- Policies: Invoices & Rent Payments
create policy "Invoices visible to tenant and owner" on invoices for select
  using (tenant_id = auth.uid() or owner_id = auth.uid());

create policy "Rent payments visible to tenant and owner" on rent_payments for select
  using (tenant_id = auth.uid() or exists (select 1 from invoices i where i.id = rent_payments.invoice_id and i.owner_id = auth.uid()));
create policy "Tenants insert rent payment" on rent_payments for insert
  with check (tenant_id = auth.uid());

-- Policies: Complaints
create policy "Complaints visible to tenant and owner" on complaints for select
  using (tenant_id = auth.uid() or owner_id = auth.uid());
create policy "Tenants create complaints" on complaints for insert
  with check (tenant_id = auth.uid());
create policy "Owners update complaints" on complaints for update
  using (owner_id = auth.uid());

create policy "Complaint photos visible" on complaint_photos for select
  using (exists (select 1 from complaints c where c.id = complaint_photos.complaint_id and (c.tenant_id = auth.uid() or c.owner_id = auth.uid())));
create policy "Tenants insert complaint photos" on complaint_photos for insert
  with check (exists (select 1 from complaints c where c.id = complaint_photos.complaint_id and c.tenant_id = auth.uid()));

-- Policies: Notifications & Device Tokens
create policy "Notifications self" on notifications for all using (user_id = auth.uid());
create policy "Device tokens self" on device_tokens for all using (user_id = auth.uid());

-- Policies: Admin Audit Logs
create policy "Audit logs admin view" on audit_logs for select using (is_admin());

-- =============================================================================
-- A.6 DATA AWAL PENGUJIAN (SEED DATA)
-- =============================================================================

-- Master Fasilitas Standar Kos dan Kamar
insert into facilities (code, name, icon, scope)
values
  ('wifi', 'WiFi Cepat', 'wifi', 'property'),
  ('parkir_motor', 'Parkir Motor Luas', 'two_wheeler', 'property'),
  ('parkir_mobil', 'Parkir Mobil', 'directions_car', 'property'),
  ('cctv', 'CCTV 24 Jam', 'videocam', 'property'),
  ('dapur', 'Dapur Bersama', 'kitchen', 'property'),
  ('mushola', 'Mushola', 'mosque', 'property'),
  ('ac', 'AC Dingin', 'ac_unit', 'room'),
  ('km_dalam', 'Kamar Mandi Dalam', 'bathtub', 'room'),
  ('kasur', 'Kasur Springbed', 'bed', 'room'),
  ('lemari', 'Lemari Pakaian', 'door_sliding', 'room'),
  ('meja', 'Meja & Kursi Kerja', 'desk', 'room'),
  ('listrik', 'Termasuk Listrik', 'bolt', 'room')
on conflict (code) do nothing;
```

---

## Lampiran B: Mapping User Flow ke Jetpack Compose State

Tabel berikut menjadi pedoman bagi pengembang Android untuk menyusun state tampilan (*UiState*) pada masing-masing layar:

| Kode Flow | Nama Layar Jetpack Compose | ViewModel StateFlow | Interaksi Backend Supabase |
| :---: | --- | --- | --- |
| **D01** | `LoginScreen.kt` | `LoginUiState(isLoading, error)` | `supabase.auth.signInWith(Email)` |
| **D02** | `RegisterScreen.kt` | `RegisterUiState(isLoading, isSuccess)` | `supabase.auth.signUpWith(Email)` $\to$ Trigger `profiles` |
| **D03** | `ProfileScreen.kt` | `ProfileUiState(user, isOwner, mode)` | Baca `profiles` & `owner_profiles` |
| **D04** | `CatalogScreen.kt` | `CatalogUiState(kosList, isRefreshing)` | RPC `rpc_search_properties` |
| **D05** | `DetailKosScreen.kt` | `DetailUiState(property, rooms, photos)` | PostgREST join `properties` + `rooms` |
| **D06** | `OwnerDashboardScreen.kt` | `OwnerDashboardUiState(stats, myProps)` | PostgREST kueri properti milik sendiri |
| **D07** | `AddPropertyScreen.kt` | `AddPropUiState(form, isUploading)` | PostgREST insert `properties` + Storage |
| **D08** | `RoomListScreen.kt` | `RoomListUiState(rooms, activeInvites)` | PostgREST kueri `rooms` |
| **D09** | `CreateInviteDialog.kt` | `InviteUiState(generatedCode, expiry)` | RPC `rpc_create_invitation` |
| **D10** | `ResidentDashboardScreen.kt` | `ResidentUiState(occupancy, bills)` | PostgREST kueri `occupancies` aktif |
| **D11** | `BillingScreen.kt` | `BillingUiState(invoices, isUploading)` | PostgREST kueri `invoices` + `rent_payments` |
| **D12** | `ComplaintScreen.kt` | `ComplaintUiState(complaints)` | PostgREST insert `complaints` + Storage |

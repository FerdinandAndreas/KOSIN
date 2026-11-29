# Dokumen Serah Terima & Catatan Progres Perbaikan Bug Audit — KOSIN

- **Aplikasi**: KOSIN (`com.kosin.app`, v1.0.0, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`)
- **Tanggal Pembaruan**: 29 November 2026
- **Status Build Terakhir**: **BUILD SUCCESSFUL** (`./gradlew compileDebugKotlin` — 0 Error)
- **Dokumen Sumber Audit**: [QA_AUDIT_REPORT.md](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/QA_AUDIT_REPORT.md) dan [QA_AUDIT_REPORT.html](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/QA_AUDIT_REPORT.html)
- **Tujuan Dokumen**: Dokumen ini merangkum seluruh perbaikan bug audit dan penambahan fitur yang telah dikerjakan, diuji, dan dikompilasi secara sukses. Rekan pengembang yang melanjutkan proyek ini **tidak perlu membaca riwayat percakapan sebelumnya** dan dapat langsung melanjutkan pekerjaan dari poin sisa yang tercatat di bawah.

---

## 1. Ringkasan Eksekutif Perbaikan

Pada sesi ini telah diselesaikan **3 pekerjaan utama** yang mencakup penambahan fitur visual/fungsional lintas peran serta perbaikan bug audit level High dan Medium:

| No | Kategori / ID | Judul Pekerjaan / Bug | Severity | Status | File Utama |
| :---: | :--- | :--- | :---: | :---: | :--- |
| **1** | **FITUR BARU** | Frame Detail Pembayaran Tagihan Penghuni (*Tenant Payment Detail*) & Sinkronisasi Verifikasi Pemilik | Major UI/UX | **SELESAI** | `TenantPaymentDetailScreen.kt`, `MainActivity.kt`, `TenantBillsScreen.kt` |
| **2** | **BUG-08** | Tombol *"Tambah Kos Baru"* di Dashboard Pemilik Membuka Tambah Kamar & Tombol Kelola Mengabaikan ID Properti | HIGH | **SELESAI** | `OwnerDashboardScreen.kt`, `OwnerAddPropertyScreen.kt`, `MainActivity.kt` |
| **3** | **BUG-03** | Filter Fasilitas Katalog Selalu Menghasilkan `0 Kos` & Counter Tombol Filter Statis | MEDIUM | **SELESAI** | `FacilityUtils.kt`, `CatalogViewModel.kt`, `FilterBottomSheet.kt`, `CatalogScreen.kt` |

---

## 2. Rincian Hasil Perbaikan & Implementasi

### A. Fitur Baru: Layar Detail Pembayaran Penghuni (`TenantPaymentDetailScreen`)

* **Latar Belakang & Masalah Sebelumnya**:
  Sebelumnya, pembayaran tagihan pada modul penghuni (*Tenant*) hanya berupa dialog pop-up konfirmasi singkat yang kurang informatif dan tidak mencerminkan antarmuka perbankan/pembayaran yang layak.
* **Perubahan yang Diterapkan**:
  1. Dibuat layar baru **[TenantPaymentDetailScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/tenant/TenantPaymentDetailScreen.kt)** mengacu pada mockup Figma/UI:
     - **Header & Info Kos**: Menampilkan foto properti, nama kos (`Kos Putra Mandiri`), alamat, dan nomor kamar penghuni (`Kamar 01`).
     - **Ringkasan Tagihan**: Nominal tagihan (`Rp 750.000`), tanggal jatuh tempo (`25 November 2026`), serta badge status pembayaran (`Belum Dibayar`, `Menunggu Verifikasi`, `Lunas`).
     - **Pilihan Metode Pembayaran**: Chip metode interaktif (**BNI, BTN, BRI, BCA, Mandiri, QRIS, Tunai**).
     - **Unggah Bukti Pembayaran**: Area upload foto bukti transfer (dukungan galeri gambar dan preview thumbnail responsif).
     - **Tombol Kirim Bukti**: Memperbarui status tagihan pada dokumen invoice Cloud Firestore.
  2. **Integrasi Navigasi & Lintas Peran**:
     - Ditambahkan rute `Screen.TenantPaymentDetail` pada [Screen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/core/navigation/Screen.kt) dan [MainActivity.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/MainActivity.kt).
     - Dihubungkan dari tombol *"Bayar Sekarang"* di [TenantBillsScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/tenant/TenantBillsScreen.kt) dan banner tagihan di [TenantDashboardScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/tenant/TenantDashboardScreen.kt).
     - Hasil unggahan bukti tersinkronisasi ke layar verifikasi pemilik di [OwnerPaymentVerificationScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/owner/OwnerPaymentVerificationScreen.kt).

---

### B. BUG-08: Perbaikan Alur *"Tambah Kos Baru"* & Navigasi Kelola Properti Pemilik

* **Latar Belakang dari Audit (`QA_AUDIT_REPORT.md`)**:
  - Pada `OwnerDashboardScreen`, saat pemilik belum memiliki properti, mengklik tombol *"Tambah Kos Baru"* justru menavigasi ke `OwnerRooms` (`AddRoom`), memaksa pemilik menambah kamar tanpa properti induk.
  - Pada layar daftar properti, mengklik tombol *"Kelola"* pada properti kedua mengabaikan `kosId` (selalu membuka properti pertama / fallback default).
  - Pada `OwnerAddPropertyScreen`, tombol aksi utama secara keliru bertuliskan *"Simpan Kamar"* alih-alih *"Simpan Properti"*.
* **Perubahan yang Diterapkan**:
  1. **[OwnerDashboardScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/owner/OwnerDashboardScreen.kt)**: Mengarahkan tombol *"Tambah Kos Baru"* saat properti kosong langsung ke `Screen.OwnerAddProperty`.
  2. **[MainActivity.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/MainActivity.kt)**: Mengonfigurasi parameter rute `OwnerRooms` agar menerima argumen `propertyId` dinamis (`Screen.OwnerRooms.createRoute(propertyId)`).
  3. **[OwnerPropertiesScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/owner/OwnerPropertiesScreen.kt)**: Memastikan klik *"Kelola"* meneruskan `property.id` yang dipilih pengguna.
  4. **[OwnerAddPropertyScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/owner/OwnerAddPropertyScreen.kt)**: Memperbarui label tombol CTA menjadi *"Simpan Properti"*.

---

### C. BUG-03: Filter Fasilitas Katalog Selalu `0 Kos` & Counter Realtime

* **Latar Belakang dari Audit (`QA_AUDIT_REPORT.md`)**:
  - Pada `CatalogScreen` dan `FilterBottomSheet`, memilih chip fasilitas (seperti `"WiFi Cepat"`, `"AC Dingin"`, `"KM Dalam"`, `"Parkir Motor"`, `"Dapur Bersama"`, `"Kasur & Lemari"`) selalu mengembalikan `0 Kos` ("Kos Tidak Ditemukan").
  - **Penyebab**:
    1. String fasilitas di Firestore tersimpan dengan nama ringkas (`"Wi-Fi"`, `"AC"`, `"Kamar Mandi Dalam"`, `"Parkir"`, `"Dapur"`, `"Kasur"`, `"Lemari"`), sedangkan chip filter memakai teks panjang (`"WiFi Cepat"`, `"AC Dingin"`, dsb.). Pengecekan substring `contains` sebelumnya gagal mencocokkan.
    2. Label UI bertuliskan *"Fasilitas Wajib"* yang memerlukan logika **AND** (semua fasilitas terpilih harus ada), bukan `OR`.
    3. Counter pada tombol *"Terapkan Filter (X Kos)"* di sheet bersifat statis dan tidak berubah mengikuti pilihan pengguna sebelum tombol ditekan.
* **Perubahan yang Diterapkan**:
  1. **Dibuat [FacilityUtils.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/core/util/FacilityUtils.kt)**:
     - `FacilityUtils.normalize(facility: String): Set<String>`: Melakukan kanonikalisasi alias fasilitas ke dalam token standar.
     - `FacilityUtils.matchesAll(kosFacilities: List<String>, requiredFacilities: Set<String>): Boolean`: Memastikan seluruh fasilitas yang dipilih pengguna terpenuhi (logika AND).
  2. **[CatalogViewModel.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt)**:
     - Mengganti filter fasilitas manual dengan `FacilityUtils.matchesAll(kos.facilities, facs)`.
  3. **[FilterBottomSheet.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/catalog/FilterBottomSheet.kt)**:
     - Menambahkan parameter `allProperties: List<KosUiModel>`.
     - Menambahkan perhitungan reaktif `dynamicMatchingKos` menggunakan `remember(...)` yang menghitung ulang jumlah kos yang sesuai secara real-time saat pengguna mengubah harga, tipe, kecamatan, atau fasilitas di sheet.
     - Mengubah teks tombol menjadi `"Terapkan Filter ($dynamicMatchingKos Kos)"`.
  4. **[CatalogScreen.kt](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt)**:
     - Mengirimkan `allProperties = allKosList` saat menampilkan `FilterBottomSheet`.

---

## 3. Daftar File yang Dibuat & Diubah

| File | Status | Keterangan Perubahan |
| :--- | :---: | :--- |
| `app/src/main/java/com/kosin/app/core/util/FacilityUtils.kt` | **Baru** | Utility normalisasi nama fasilitas & fungsi validasi `matchesAll`. |
| `app/src/main/java/com/kosin/app/presentation/tenant/TenantPaymentDetailScreen.kt` | **Baru** | Layar detail pembayaran penghuni, pilihan metode, & upload bukti. |
| `app/src/main/java/com/kosin/app/core/navigation/Screen.kt` | Diubah | Penambahan rute `TenantPaymentDetail` & pendukung argumen `OwnerRooms`. |
| `app/src/main/java/com/kosin/app/MainActivity.kt` | Diubah | Registrasi rute navigasi `TenantPaymentDetail` dan perbaikan `OwnerRooms`. |
| `app/src/main/java/com/kosin/app/presentation/tenant/TenantBillsScreen.kt` | Diubah | Menghubungkan klik *"Bayar Sekarang"* ke `TenantPaymentDetail`. |
| `app/src/main/java/com/kosin/app/presentation/tenant/TenantDashboardScreen.kt` | Diubah | Menghubungkan banner tagihan aktif ke `TenantPaymentDetail`. |
| `app/src/main/java/com/kosin/app/presentation/owner/OwnerDashboardScreen.kt` | Diubah | Tombol *"Tambah Kos Baru"* diarahkan ke `OwnerAddProperty`. |
| `app/src/main/java/com/kosin/app/presentation/owner/OwnerAddPropertyScreen.kt` | Diubah | Memperbaiki label tombol CTA menjadi *"Simpan Properti"*. |
| `app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt` | Diubah | Mengintegrasikan `FacilityUtils.matchesAll` untuk filter fasilitas. |
| `app/src/main/java/com/kosin/app/presentation/catalog/FilterBottomSheet.kt` | Diubah | Menambahkan `allProperties` & perhitungan counter dinamis real-time. |
| `app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt` | Diubah | Meneruskan daftar seluruh properti ke `FilterBottomSheet`. |

---

## 4. Verifikasi Kompilasi & Build

Verifikasi build dijalankan menggunakan Gradle wrapper lokal:
```bash
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew compileDebugKotlin
```
**Hasil Eksekusi**:
```text
BUILD SUCCESSFUL in 22s
17 actionable tasks: 6 executed, 11 up-to-date
```
Semua file terkompilasi bersih tanpa error (`exit code 0`).

---

## 5. Rekomendasi Langkah Selanjutnya untuk Rekan Pengembang

Bagi rekan pengembang yang melanjutkan pengerjaan berikutnya, silakan merujuk pada daftar temuan audit yang masih terbuka pada [QA_AUDIT_REPORT.md](file:///D:/PEMROGRAMAN%20MOBILE%20SMT3/KOSIN/QA_AUDIT_REPORT.md). Berikut adalah prioritas yang disarankan:

1. **`BUG-01` (CRITICAL — Peta / `MapScreen`)**:
   - Filter harga & fasilitas diabaikan saat filter diterapkan di peta.
   - Tombol *"Urutkan"* di kanan bawah peta keliru membuka sheet filter katalog alih-alih opsi sortir.
   - Panel ringkasan kos di bawah peta menghilang saat filter diterapkan karena `selectedKos` di-set `null`.
2. **`BUG-04` (MEDIUM — Beranda / `HomeScreen`)**:
   - Saat filter kategori diklik dan tidak ada kos yang cocok, muncul pesan keliru *"Belum ada kos terdaftar di Madiun"* padahal seharusnya *"Tidak ada kos untuk kategori ini"*.
3. **`SEC-03` (CRITICAL — Offline Plaintext Bypass)**:
   - `SessionManager` menyimpan password dalam plaintext dan meloloskan login saat offline/Airplane mode tanpa memverifikasi hash atau Firebase Auth.
4. **`SYNC-02` & `SYNC-03` (HIGH — Sinkronisasi Pemilik Kos)**:
   - Alur Logout $\rightarrow$ Re-login pemilik sempat menyebabkan daftar properti kosong sebelum restart.
   - Menghapus properti menyisakan data kamar yatim di Firestore.
5. **`BUG-12` (MEDIUM — Form Tambah Kos)**:
   - Pilihan tipe kos *"Campur"* sempat ter-override menjadi *"Kos Putra"* pada payload registrasi pemilik.

---

*Dokumen ini dibuat otomatis sebagai log resmi serah terima perbaikan bug audit KOSIN.*

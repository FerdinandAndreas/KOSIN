<div align="center">

<img src="app/src/main/res/drawable/logo_kosin.webp" alt="Logo KOSIN Madiun" width="112" />

# KOSIN: Pencarian & Manajemen Kos Kota Madiun

**Aplikasi Android native berbasis Kotlin & Jetpack Compose untuk membantu pencari kos, penghuni kos, dan pengelola kos di Kota Madiun dalam satu ekosistem terintegrasi.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.10.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android API](https://img.shields.io/badge/Android-API%2026%E2%80%9335-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Firebase](https://img.shields.io/badge/Firebase-BOM%2033.7.0-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com/)
[![Hilt](https://img.shields.io/badge/Dagger%20Hilt-2.52-EA4335?style=for-the-badge)](https://dagger.dev/hilt/)
[![OSMDroid](https://img.shields.io/badge/OpenStreetMap-OSMDroid%206.1.20-7EBC6F?style=for-the-badge&logo=openstreetmap&logoColor=white)](https://github.com/osmdroid/osmdroid)

[Fitur Utama](#fitur-utama) · [Alur Peran](#alur-peran-pengguna) · [Tech Stack](#tech-stack--spesifikasi) · [Cara Menjalankan](#cara-menjalankan-di-lokal) · [Pengujian](#pengujian-unit-test)

</div>

---

## Ringkasan Proyek

**KOSIN** (`com.kosin.app`) menyatukan proses pencarian kos hingga pengelolaan hunian harian:

* **Untuk Pencari Kos:** jelajahi kos tersedia di Kota Madiun lewat beranda kurasi, filter radius ke 7 kampus resmi, peta OpenStreetMap interaktif, simpan favorit, dan hubungi pemilik kos langsung via WhatsApp.
* **Untuk Penghuni Kos:** masuk ke kamar menggunakan kode undangan dari pengelola untuk memantau status hunian, tagihan bulanan, riwayat pembayaran, serta mengirim pengaduan fasilitas.
* **Untuk Pengelola Kos:** kelola properti, unit kamar, kode undangan penghuni, penagihan dan verifikasi bukti bayar, penanganan pengaduan, hingga percakapan dengan penghuni.

---

## Alur Peran Pengguna

```mermaid
flowchart LR
    Onboarding["Layar Pembuka (Motion Compose)"] --> Guest["Mode Pencari Kos (Tamu / Terdaftar)"]
    Guest -->|"Beranda · Katalog · Peta · Favorit"| Detail["Detail Kos & Kontak WhatsApp"]
    Guest -->|"Masuk / Daftar + Verifikasi Email"| Profile["Profil Pengguna"]
    Profile -->|"Input Kode Undangan Kamar"| Tenant["Mode Penghuni Kos (Auto-Restore Sesi)"]
    Profile -->|"Registrasi Pemilik 3 Langkah + KYC"| Owner["Mode Pengelola Kos"]
    Tenant --> TenantTools["Dashboard · Tagihan · Info Hunian · Pengaduan"]
    Owner --> OwnerTools["Properti · Kamar · Kode Undangan · Verifikasi Bayar · Chat"]
```

---

## Fitur Utama

### 1. Pencari Kos (Tamu & Pengguna Terdaftar)
* **Beranda & Pusat Notifikasi:** banner promosi, akses cepat kategori (*Lagi Populer*, *Dekat Kampus*, *Harga Bersahabat*, *Baru Ditambah*), serta panel `NotificationCenterFullFrame` untuk memantau informasi promo dan pembaruan kategori.
* **Katalog & Filter Kampus Madiun:** pencarian teks, filter tipe (*Putra*, *Putri*, *Campur*), rentang harga, fasilitas, ketersediaan kamar, serta perhitungan jarak Haversine dengan preset radius `100 m – 3000 m` dari **7 kampus di Kota Madiun**:
  * Universitas PGRI Madiun (`UNIPMA`)
  * Politeknik Negeri Madiun (`PNM` & `PNM Kampus 2`)
  * Universitas Merdeka Madiun (`UNMER`)
  * Universitas Bhakti Hasta Mulia Madiun
  * UKWMS Kampus Kota Madiun
  * Universitas Muhammadiyah Madiun
* **Peta OpenStreetMap:** eksplorasi sebaran kos di atas peta OSMDroid dengan dukungan pemilihan layer (*Standar*, *OpenStreetMap*, *Satelit*, *Medan*) serta kartu pratinjau properti.
* **Detail Properti & Favorit Sinkron:** informasi kamar tersedia, fasilitas, peraturan kos, tombol kontak **WhatsApp** pemilik, dan sinkronisasi daftar favorit antara `DataStore` lokal dan `Cloud Firestore`.
* **Autentikasi & Profil Modern:** registrasi & login berbasis `FirebaseAuth` dengan verifikasi email, overlay animasi centang interaktif (`AnimatedSuccessOverlay`), kartu profil Aurora beranimasi, editor crop/zoom/rotasi foto profil (`AvatarCropEditorDialog`), ubah kata sandi, bantuan/FAQ, dan informasi aplikasi.

### 2. Penghuni Kos (Mode Hunian)
* **Aktivasi Kode Undangan & Auto-Restore:** terhubung ke kamar lewat kode undangan unik; jika akun logout lalu login ulang, koneksi kamar aktif dipulihkan otomatis dari Firestore.
* **Dashboard & Tagihan Penghuni:** ringkasan informasi kamar, rincian tagihan aktif, detail pembayaran, serta riwayat bukti bayar.
* **Info Hunian & Pengaduan:** akses detail fasilitas kos/kamar dan pelaporan kendala fasilitas langsung ke pengelola.

### 3. Pengelola Kos (Mode Kelola)
* **Onboarding Pemilik 3 Langkah:** pengisian data diri, profil properti kos + lokasi, dan verifikasi dokumen KYC (`KTP` & `Selfie`) yang dilindungi enkripsi lokal AES-GCM (`AndroidKeystore`).
* **Manajemen Properti & Kamar:** tambah/edit properti kos, kelola daftar & status kamar (*Siap Huni* / *Terisi*), dan buat kode undangan kamar untuk penghuni.
* **Keuangan, Pengaduan, & Komunikasi:** kelola tagihan sewa, verifikasi bukti transfer pembayaran penghuni, tanggapi laporan pengaduan, dan daftar percakapan dengan penghuni.

---

## Tech Stack & Spesifikasi

| Komponen | Teknologi / Versi |
| :--- | :--- |
| **Bahasa & Runtime** | Kotlin `2.0.21` · Java `17` · Kotlin Coroutines `1.9.0` |
| **UI Framework** | Jetpack Compose (`compose-bom` `2024.10.01`) · Material 3 · Google Fonts (*Plus Jakarta Sans*, *Outfit*, *Rubik*) |
| **Navigasi & Arsitektur** | Navigation Compose `2.8.3` · MVVM + `StateFlow` |
| **Dependency Injection** | Dagger Hilt `2.52` · KSP `2.0.21-1.0.28` |
| **Backend & Cloud** | Firebase BOM `33.7.0` (`firebase-auth-ktx`, `firebase-firestore-ktx`) · Firestore & Storage Rules |
| **Peta & Media** | OSMDroid `6.1.20` (OpenStreetMap) · Coil Compose `2.7.0` · ImgBB Image Upload |
| **Penyimpanan & Keamanan** | Jetpack DataStore Preferences `1.1.1` · AES-GCM / Android Keystore · Kotlinx Serialization `1.7.3` |
| **Target SDK & Build** | Android Gradle Plugin `8.8.0` · Gradle `9.3.0` · `minSdk 26` · `compileSdk 35` · `targetSdk 35` |

---

## Cara Menjalankan di Lokal

### Prasyarat
* **Android Studio** (dengan Android SDK Platform 35)
* **JDK 17**
* File konfigurasi Firebase **`app/google-services.json`** aktif

### Konfigurasi `local.properties`
Tambahkan atau pastikan file `local.properties` di root proyek berisi lokasi Android SDK lokal (dan opsional `IMGBB_API_KEY` untuk unggah gambar ke cloud ImgBB):

```properties
sdk.dir=C:\\Users\\<Username>\\AppData\\Local\\Android\\Sdk
IMGBB_API_KEY=<opsional_api_key_imgbb_anda>
```

### Build & Jalankan
1. Buka folder proyek di Android Studio dan tunggu proses **Gradle Sync** selesai.
2. Pilih perangkat fisik Android (API 26+) atau Emulator, lalu klik **Run**.
3. Atau bangun APK debug melalui terminal:

   **Windows (PowerShell / CMD):**
   ```powershell
   .\gradlew.bat assembleDebug
   ```

   **macOS / Linux:**
   ```bash
   ./gradlew assembleDebug
   ```

---

## Pengujian (Unit Test)

Proyek dilengkapi **6 suite unit test JVM** (`28` kasus uji) di `app/src/test/java/com/kosin/app/`:

| Suite Test | Fokus Pengujian | Jumlah Uji |
| :--- | :--- | :---: |
| `SecurityHardeningTest` | Validasi aturan keamanan & enkripsi akun/PII | `5` |
| `CampusLocationUtilsTest` | Perhitungan jarak Haversine & pencocokan radius kampus Madiun | `5` |
| `Fase3ValidationAndFilterTest` | Validasi input & logika penyaringan katalog kos | `4` |
| `Fase4UiAndHardeningTest` | Hardening konfigurasi & utilitas antarmuka | `3` |
| `RoomStatsAndStatusTest` | Kalkulasi okupansi & status kamar kos | `8` |
| `TenantAvatarUtilsTest` | Pemetaan avatar & identitas penghuni | `3` |

Jalankan seluruh unit test dengan perintah:

```powershell
.\gradlew.bat testDebugUnitTest
```

---

<div align="center">

Dikembangkan sebagai proyek mata kuliah Pemrograman Mobile — **D-III Teknologi Informasi, Politeknik Negeri Madiun**.

</div>

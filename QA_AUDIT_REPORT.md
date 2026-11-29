# Laporan Audit QA & Keamanan Menyeluruh — KOSIN

- **Aplikasi**: KOSIN (`com.kosin.app`, v`1.0.0`, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`)
- **Tanggal Audit**: 2026-11-28
- **Sifat Audit**: **Read-Only / Non-Destruktif** (tanpa mengubah source code, tanpa refactor, tanpa menghapus data, tanpa mengubah konfigurasi/Security Rules Firebase, dan tanpa commit/push)
- **Lingkungan Pengujian**:
  1. **Audit Source Code & Konfigurasi Statis**: 68 file Kotlin di `app/src/main/java/com/kosin/app/`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`, `app/google-services.json`, `.gitignore`, serta resource & assets (`app/src/main/res/`, `app/src/main/assets/`).
  2. **Pengujian UI Maestro MCP & Logcat — Perangkat Fisik Android (`RR8T407DWXN`)**: Sesi **Seeker login (`Ferdinand`, PID `10278`)** sebelum pergantian device — [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt).
  3. **Pengujian UI Maestro MCP & Logcat — Emulator Android (`emulator-5554`)**:
     - Sesi awal **Guest / Non-Login (`Akses Terbatas`, PID `2387`)** — [logcat_emulator_pid2387.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_pid2387.txt).
     - Sesi lanjutan **QA Akun Pemilik (`qa.owner.1128a@example.com`), QA Akun Penghuni (`qa.tenant.1128a@example.com`), Auth E2E, & Offline/Reconnect** dengan izin eksplisit pengujian Firestore (`PID 10261/12453/13389/14578/15393`) — [logcat_emulator_qa_owner_tenant.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_qa_owner_tenant.txt). *(Catatan pembersihan: properti testing `[QA TEST] Kos Dua Uji` & `[QA TEST] Kos Melati Uji` sudah dihapus via UI Pemilik setelah pengujian selesai; sisa akun Auth testing & kamar yatim dirinci untuk pembersihan konsol Firebase.)*
  4. **Artefak Bukti**: Tersimpan di folder [QA_EVIDENCE](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/INDEX.md) (`53` screenshot JPG + `3` capture Logcat aktif).

---

## 1. Ringkasan Hasil Audit

Aplikasi Android **KOSIN** menggunakan arsitektur single-module Jetpack Compose dengan Hilt DI, Navigation Compose, Preferences DataStore, OSMDroid, Coil, serta backend Firebase Authentication dan Cloud Firestore (tanpa modul Firebase Storage). Secara visual, antarmuka utama Seeker sudah terbentuk baik pada layar Beranda, Katalog, Peta, Favorit, Detail Kos, Auth, dan Profil.

Namun, hasil audit statis dan pengujian UI **End-to-End (E2E)** lintas peran **Seeker – Pemilik Kos – Penghuni Kos – Guest – Offline** menemukan **kelemahan keamanan kritis**, **ketidaksinkronan data serius antara UI, ViewModel, Repository, dan Firestore**, serta **sejumlah bug fungsional dan UX yang memblokir operasional bisnis**. Khususnya:
1. Terdapat celah **bypass autentikasi & eskalasi role** (backdoor email substring `demo`/`kuswanto`/`naufal`, klaim kode kamar sintetis `KOS-*`, penyimpanan kata sandi plaintext di DataStore yang **terbukti langsung meloloskan login offline tanpa Firebase Auth saat Airplane Mode**, serta `android:allowBackup="true"`).
2. Banyak fitur inti (`Kirim Minat Kos`, `Ubah Kata Sandi Penghuni`, `TenantDashboard`/`TenantBills`/`TenantInvoiceHistory`/`TenantComplaint`/`TenantProfile` yang tetap menampilkan data mock `"Kos KOSIN"` Rp 750.000 meski terhubung ke kode kamar nyata `KOS-01-YPEG` Rp 850.000, `OwnerInvoices` yang tetap `Lunas: 12`, serta `OwnerChat` tanpa Firestore) masih berupa **state UI lokal atau mock hardcoded**.
3. Pengujian live alur **Pemilik, Penghuni, & Autentikasi** mengonfirmasi langsung cacat kritis tambahan: `"Tambah Kos Baru"` membuka **`Tambah Kamar`** (`BUG-08`), `"Kelola"` pada Properti #2 mengabaikan `kosId` (`BUG-08`), Logout->Re-login membuat daftar `"Properti Saya"` Pemilik kosong meski KPI masih tertinggal hingga cold restart (`SYNC-02`), menghapus properti menyisakan kamar yatim & tercampur 3 `defaultRooms` menjadi `10` kamar (`SYNC-03`/`SYNC-05`), properti bertipe `"Campur"` sempat tersimpan/tampil `"Kos Putra"` sebelum restart (`BUG-12`), kontradiksi status tagihan Oktober (`Berhasil` vs `Tertunda`) & chip `"Parkir"` ganda pada modul Penghuni (`BUG-15`), lockout 5x gagal (`53_...`), serta bug Seeker UI/Filter (`BUG-01`, `BUG-03`, `BUG-04`, `UI-01`..`UI-09`, `UI-13`).

### Rekapitulasi Temuan

| Kategori | CRITICAL | HIGH | MEDIUM | LOW | INFO | Total |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Keamanan & Autentikasi (`SEC-*`) | 4 | 5 | 3 | 2 | 1 | **15** |
| Bug Fungsional & Logika (`BUG-*`) | 2 | 6 | 5 | 2 | 0 | **15** |
| Sinkronisasi & Firebase (`SYNC-*`) | 1 | 6 | 3 | 0 | 0 | **10** |
| UI/UX & Navigasi (`UI-*`) | 0 | 1 | 7 | 4 | 1 | **13** |
| Error, Performa & Log (`ERR-*`) | 0 | 2 | 2 | 1 | 0 | **5** |
| **Total Temuan** | **7** | **20** | **20** | **9** | **2** | **58** |

*(Catatan status verifikasi: **39** temuan berstatus `CONFIRMED` penuh langsung lewat eksekusi UI Maestro / Logcat pada `RR8T407DWXN` & `emulator-5554` termasuk sesi Pemilik, Penghuni, Auth E2E, & Offline; **1** temuan berstatus campuran `CONFIRMED` / `SUSPECTED` (`UI-08`: pin menumpuk terbukti di UI, hardcoded `"Tersedia"` saat 0 kamar terverifikasi di kode); **18** temuan berstatus `SUSPECTED` terverifikasi pasti di source code namun skenario eksploitasi/edge-case tertentu tidak dieksekusi langsung demi menjaga batasan anti-eksploitasi atau belum dipicu; serta hanya **1** area utama `BLK-06` yang masih sepenuhnya `BLOCKED` karena tidak tersedianya akses Firebase Console / file `.rules`.)*

> **Kesimpulan Kesiapan Rilis**: **TIDAK SIAP RILIS / PERLU PERBAIKAN P0 TERLEBIH DAHULU.** Sebelum pengembangan fitur lanjutan atau publikasi ke pengguna nyata, celah autentikasi & offline plaintext bypass, klaim kamar sintetis, upload dokumen KTP publik ke ImgBB, inkonsistensi sinkronisasi Pemilik–Penghuni–Seeker di Firestore, serta kontrak nama fasilitas/status wajib diselesaikan terlebih dahulu.

---

## 2. Fitur yang Berhasil Diperiksa

### A. Audit Source Code & Konfigurasi Statis (100% Package Diperiksa)
- **Struktur Aplikasi & Build**: [AndroidManifest.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/AndroidManifest.xml), [build.gradle.kts](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/build.gradle.kts), [libs.versions.toml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/gradle/libs.versions.toml), [gradle.properties](file:///D:/KULIAH/SMST%203/kotlin%20kosin/gradle.properties), [google-services.json](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/google-services.json), [.gitignore](file:///D:/KULIAH/SMST%203/kotlin%20kosin/.gitignore), [themes.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/res/values/themes.xml), [themes.xml (v31)](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/res/values-v31/themes.xml).
- **Navigasi & DI**: [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt), [BottomNavBar.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/navigation/BottomNavBar.kt), [Screen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/navigation/Screen.kt), [FirebaseModule.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/di/FirebaseModule.kt), [KosinApplication.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/KosinApplication.kt).
- **Autentikasi, Sesi, Model & Utilitas**: [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt), [UserProfile.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/model/UserProfile.kt), [AuthSecurityException.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/security/AuthSecurityException.kt), [PasswordValidator.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/PasswordValidator.kt), [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt), [CurrencyUtils.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/CurrencyUtils.kt), [AuthScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt), [AuthViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthViewModel.kt), [OnboardingScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/onboarding/OnboardingScreen.kt).
- **Seeker, Firebase Property, Owner & Tenant**: [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt), [PropertyCatalogDto.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/remote/dto/PropertyCatalogDto.kt), seluruh file di `presentation/home/`, `presentation/catalog/`, `presentation/map/`, `presentation/detail/`, `presentation/favorite/`, `presentation/profile/`, `presentation/owner/` (termasuk [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt)), dan `presentation/tenant/`.

### B. Pengujian UI Live Menggunakan Maestro & Logcat
1. **`HomeScreen`, `CatalogScreen`, `FilterBottomSheet`, `MapScreen`, `FavoriteScreen`, & `DetailKosScreen` (`RR8T407DWXN` Seeker & `emulator-5554` Guest/User)**:
   - Memeriksa header `"KOSIN MADIUN"`, carousel, 4 kartu kategori, kartu kos populer, filter fasilitas (`"WiFi Cepat"` -> `0 kos`), slider harga, pengurutan `"Termurah"`, OSMDroid Peta + `"Urutkan"` + filter `"Putri"`, tab Favorit kosong + `"Bagikan"`, serta `DetailKosScreen` (`"Kos Mahall"` & `[QA TEST] Kos Melati Uji` sesudah `Kamar 01` dihuni tetap tampil `"4 Kosong"`).
2. **`AuthScreen`, Registrasi, Login, Logout, `Lupa Kata Sandi?`, Lockout 5x, & Offline (`emulator-5554`)**:
   - Registrasi nyata 2 akun QA ke Firebase Authentication & Firestore (`qa.owner.1128a@example.com` dan `qa.tenant.1128a@example.com`), validasi input daftar (8-digit HP lolos & checklist kata sandi), login valid, logout Pemilik & Penghuni, reset kata sandi untuk email belum terdaftar (`tidak.terdaftar.1128@example.com` -> sukses netral, membuktikan Email Enumeration Protection AKTIF di `kosin-mdn`) maupun email terdaftar (`qa.owner.1128a@example.com`), 5x gagal login berturut-turut -> lockout 5 menit + tombol `"Masuk"` non-aktif (`Terkunci`), serta Airplane Mode offline (`ping` gagal: login tetap tembus via cache DataStore plaintext `SEC-03`, reset password offline gagal dengan pesan jaringan ramah, dan Beranda/Katalog membaca cache Firestore).
3. **Alur Lengkap Pemilik Kos (`emulator-5554` Mode Kelola Kos — `QA Owner Uji`)**:
   - Menguji `OwnerOnboardingScreen`, `OwnerRegisterStep1Screen` s.d. `Step3` (`"Bank Jatim"` absen, checkbox pre-checked), `OwnerDashboardScreen` (sebelum restart, sesudah cold restart, & sesudah Logout -> Re-login), `OwnerPropertiesScreen`, `OwnerAddPropertyScreen` (`"Simpan Kamar"`, pembuatan `[QA TEST] Kos Melati Uji` & `[QA TEST] Kos Dua Uji`), `OwnerEditPropertyScreen` (edit tipe & hapus kedua properti QA), `OwnerRoomsScreen` & `OwnerAddRoomScreen`/`OwnerEditRoomScreen` (`Kamar 03 QA`, status `"Perbaikan"`, kode undangan, temuan `10` kamar yatim + `defaultRooms`, dan `BUG-08` klik `"Kelola"`), `OwnerInviteCodeScreen`, `OwnerInvoicesScreen`, `OwnerChatListScreen`, `OwnerChatDetailScreen`, dan `OwnerProfileScreen`.
4. **Alur Lengkap Penghuni Kos & Sinkronisasi Lintas Peran (`emulator-5554` — `QA Tenant Uji`)**:
   - Menguji `TenantLoginScreen` (penolakan kode invalid `"SALAH99"` -> `"Gagal Menghubungkan"` & klaim kode nyata **`KOS-01-YPEG`**), `TenantDashboardScreen` (tombol `"Pesan"` membuka Chrome eksternal & `"Lihat semua"` pengumuman), `TenantBillsScreen`, `TenantInvoiceHistoryScreen`, `TenantHousingInfoScreen`, `TenantComplaintScreen`, `TenantProfileScreen`, persistensi `AppMode.TENANT` saat cold restart, serta verifikasi sinkronisasi kembali ke `UserProfileScreen`, `DetailKosScreen`, `OwnerDashboardScreen`, `OwnerRoomsScreen` (`Dihuni: QA Tenant Uji`), `OwnerChatListScreen` (`"Chat Penghuni"` `1 kontak`), dan `OwnerInvoicesScreen`.
5. **Audit Logcat Sistem**:
   - Menganalisis penuh Logcat PID `10278` (`RR8T407DWXN`), PID `2387` (`emulator-5554` Guest), serta `102.537` baris Logcat (`PID 10261/12453/13389/14578/15393`) pada `logcat_emulator_qa_owner_tenant.txt`.

---

## 3. Status Pengujian Lanjutan pada Area Sebelumnya `BLOCKED`

Dengan adanya izin eksplisit pengujian data testing ke Firebase Auth & Firestore pada sesi lanjutan di `emulator-5554`, **5 dari 6 area (`BLK-01` s.d. `BLK-05`) berhasil diuji secara live**, dan hanya `BLK-06` yang tetap berstatus `BLOCKED`:

| ID Area | Fitur / Alur | Status Terbaru | Ringkasan Hasil Pengujian Live (`emulator-5554`) |
| :--- | :--- | :--- | :--- |
| `BLK-01` | Registrasi baru (`FirebaseAuth`), Login Owner/Tenant valid, Logout, & Rate Lockout 5x | **Selesai Diuji (`CONFIRMED`)** | Akun QA Pemilik & Penghuni berhasil daftar, login, dan logout berulang; 5x password salah memicu lockout 5 menit + tombol `"Masuk"` non-aktif (`53_...`, Logcat L101912). *(Eksploitasi backdoor `SEC-01` tetap tidak dijalankan sesuai aturan.)* |
| `BLK-02` | Pengiriman email Lupa Kata Sandi live via Firebase Auth | **Selesai Diuji (`CONFIRMED`)** | Diuji live dengan `qa.owner.1128a@example.com` (`51_...`) & `tidak.terdaftar.1128@example.com`. Keduanya mengembalikan sukses netral -> membuktikan **Email Enumeration Protection aktif** pada proyek `kosin-mdn` (`SEC-12`). |
| `BLK-03` | Alur lengkap Pemilik Kos (Onboarding, Step 1–3, Dashboard, CRUD Properti & Kamar, Kode Undangan, Tagihan, Chat) | **Selesai Diuji (`CONFIRMED`)** | Seluruh layar Pemilik diuji end-to-end (`24_...`–`37_...`, `47_...`–`50_...`). Terkonfirmasi bug `BUG-08`, `BUG-12`, `SYNC-02`, `SYNC-03`, `SYNC-05`, `SYNC-07`, `SYNC-10`, `UI-11`, `UI-13`. *(Unggah foto KTP/pembayaran nyata tidak dieksekusi.)* |
| `BLK-04` | Alur lengkap Penghuni Kos (`TenantLogin`, klaim `KOS-01-YPEG`, tagihan, riwayat, info hunian, aduan, profil, sinkronisasi) | **Selesai Diuji (`CONFIRMED`)** | Penolakan kode invalid (`SALAH99`), klaim kode nyata `KOS-01-YPEG`, persistensi `AppMode.TENANT`, & sinkronisasi `Dihuni: QA Tenant Uji` teruji (`38_...`–`49_...`). Terkonfirmasi `SYNC-07`, `SYNC-08`, `SYNC-04`, & `BUG-15`. |
| `BLK-05` | Kondisi Offline (Airplane Mode) & Reconnect pada Auth, Reset Sandi, & Katalog/Beranda | **Selesai Diuji (`CONFIRMED`)** | Airplane Mode (`ping` gagal): **login offline tetap tembus** lewat cache plaintext DataStore (`SEC-03`, Logcat `83677-83678`), Reset Sandi offline tampil pesan ramah (`52_...`), dan Katalog/Beranda menyajikan cache Firestore `5` kos tanpa indikator offline. |
| `BLK-06` | Audit Firebase Security Rules (`firestore.rules`, `storage.rules`), App Check, & Google Cloud Key | `BLOCKED` | Tidak ditemukan file `.rules` / `firebase.json` / `.firebaserc` lokal & tanpa akses Firebase Console; namun uji `BLK-02` memastikan Email Enumeration Protection server aktif. |

---

## 4. Daftar Bug Fungsional & Logika

> Catatan status: `CONFIRMED` = direproduksi langsung melalui Maestro UI pada device/emulator; `SUSPECTED` = teridentifikasi pasti di source code, namun eksekusi UI runtime belum dilakukan karena `BLOCKED`.

### BUG-01 — `MapScreen` Membuang Filter Harga/Fasilitas, Membaca `allProperties`, dan Menyembunyikan Counter/Urutkan Saat Filter Tidak Cocok
- **Judul**: Filter & Urutkan pada Halaman Peta Tidak Berfungsi dan Panel Ringkasan Menghilang
- **Kategori**: Bug / UI-UX / Sinkronisasi
- **Severity**: `CRITICAL`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L242-L319), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L734-L819)
- **Langkah reproduksi**:
  1. Buka tab **Peta** pada device `RR8T407DWXN`.
  2. Ketuk tombol **"Urutkan"** di kanan bawah peta -> sheet `"Filter Katalog"` terbuka (bukan menu urutan).
  3. Pilih tipe **"Putri"** lalu ketuk **"Terapkan Filter"**.
- **Expected result**: Pin di peta tersaring sesuai rentang harga, tipe `"Putri"`, kecamatan `"Kartoharjo"`, dan fasilitas; counter memperbarui jumlah pin yang cocok; tombol `"Urutkan"` tetap terlihat beserta opsi sortir yang valid.
- **Actual result**: `onApplyFilter` hanya menerima `{ _, _, type, district, _ -> ... }` (membuang `minPrice`, `maxPrice`, dan `facilities`), `kosPins` membaca `state.allProperties` sehingga pin `"650rb"` & `"1,0jt"` (kos Campur) tetap tampil di peta tanpa tersaring, sedangkan `selectedKos` menjadi `null` sehingga `AnimatedVisibility(visible = selectedKos != null)` menyembunyikan seluruh blok `"5 Kos tersedia di sekitar"`, `"Urutkan"`, dan kartu pratinjau bawah. Selain itu `onResetFilter` mereset ke `"Kartoharjo"` sedangkan sheet mereset internal ke `"Semua"`.
- **Bukti**: [08_peta_map_unfiltered_overlap_pins.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/08_peta_map_unfiltered_overlap_pins.jpg), [09_peta_urutkan_opens_filter_sheet.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/09_peta_urutkan_opens_filter_sheet.jpg), [10_peta_after_filter_preview_disappears.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/10_peta_after_filter_preview_disappears.jpg)
- **Rekomendasi perbaikan**: Pisahkan state filter khusus peta (`MapViewModel`) yang menyaring daftar berdasarkan harga min/maks, tipe, kecamatan, dan fasilitas dengan logika identik `CatalogViewModel`; ikat pin peta & counter ke daftar hasil filter; pisahkan modal `"Urutkan"` dari `"Filter Katalog"`; dan tampilkan bar counter + reset filter meski `selectedKos == null`.

---

### BUG-02 — `DetailKosScreen` Menampilkan Data Mock Hardcoded `"Kos Putra Mandiri"` Saat Loading / Data Kos Tidak Ada
- **Judul**: Layar Detail Kos Menampilkan Fallback Mock `"Kos Putra Mandiri"` Ketika Data Asli Loading atau Kosong
- **Kategori**: Bug / Sinkronisasi
- **Severity**: `CRITICAL`
- **Status**: `SUSPECTED` *(terverifikasi pada source code; UI offline/ID invalid tidak disuntikkan via deep link)*
- **Lokasi file dan baris kode**: [DetailKosScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L118-L162), [DetailViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailViewModel.kt#L22-L42)
- **Langkah reproduksi**:
  1. Buka rute `detail/{kosId}` pada jaringan lambat/offline atau ketika dokumen `properties/{kosId}` sudah dihapus oleh pemilik.
  2. `DetailKosScreen` tidak membaca `viewModel.isLoading` dan mengevaluasi `val kos = liveKos ?: defaultKos`.
- **Expected result**: Layar menampilkan indikator loading saat fetch berlangsung dan menampilkan error / `"Kos tidak ditemukan"` jika `liveKos == null`.
- **Actual result**: UI langsung merender kos fiktif `"Kos Putra Mandiri"` (`Jl. Anggrek No. 12`, `Rp 800.000`, `Pak Budi`, nomor `6287757771142`, foto Unsplash) dan mengizinkan interaksi Bagikan/WhatsApp/Kirim Minat atas nama kos palsu.
- **Bukti**: Pembacaan kode langsung [DetailKosScreen.kt#L126-L162](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L126-L162).
- **Rekomendasi perbaikan**: Hapus `defaultKos`; observasi `isLoading` untuk menampilkan loading state dan tampilkan `EmptyStateView` saat properti tidak ditemukan/gagal dimuat.

---

### BUG-03 — Ketidakcocokan Nama Fasilitas & Logika OR Menyebabkan Filter Fasilitas Katalog Selalu Mengembalikan `0 Kos`
- **Judul**: Filter `"WiFi Cepat"` (dan Fasilitas Lain) Menghasilkan `0 Kos` Akibat Mismatch Penamaan dengan Data Tersimpan
- **Kategori**: Bug / UI-UX
- **Severity**: `HIGH`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [FilterBottomSheet.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/FilterBottomSheet.kt#L526-L551), [CatalogViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt#L198-L200), [OwnerAddPropertyScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerAddPropertyScreen.kt#L120-L125)
- **Langkah reproduksi**:
  1. Buka tab **Katalog** pada `RR8T407DWXN` (menampilkan 5 kos, semuanya memiliki chip `"Wi-Fi"`, `"Parkir"`, `"AC"`).
  2. Buka modal **Filter Katalog** -> pilih **"WiFi Cepat"** -> ketuk **"Terapkan Filter"**.
- **Expected result**: Semua kos yang memiliki fasilitas Wi-Fi tampil dalam hasil filter, dan jika memilih lebih dari 1 pada bagian `"Fasilitas Wajib"`, semua fasilitas terpilih wajib terpenuhi (`AND`).
- **Actual result**: Katalog langsung menampilkan `"Menampilkan 0 kos di Madiun"` / `"Kos Tidak Ditemukan"`. Substring `"WiFi Cepat"` tidak cocok dengan `"Wi-Fi"` atau `"WiFi"`, `"AC Dingin"` tidak cocok dengan `"AC"`, `"KM Dalam"` tidak cocok dengan `"Kamar Mandi Dalam"`, `"Parkir Motor"` tidak cocok dengan `"Parkir"`, dan `"Dapur Bersama"` tidak cocok dengan `"Dapur"`. Selain itu `CatalogViewModel` menggunakan `facs.any { ... }` (OR) alih-alih `facs.all { ... }` (AND) meski judul UI bertuliskan `"Fasilitas Wajib"`.
- **Bukti**: [03_katalog_list_missing_type_badge.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/03_katalog_list_missing_type_badge.jpg), [05_filter_wifi_cepat_stale_badge_5_kos.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/05_filter_wifi_cepat_stale_badge_5_kos.jpg), [06_katalog_wifi_cepat_0_kos_mismatch.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/06_katalog_wifi_cepat_0_kos_mismatch.jpg)
- **Rekomendasi perbaikan**: Standarisasi enum/konstanta canonical fasilitas di seluruh layer Owner, Repository, dan Filter Seeker (atau lakukan normalisasi sinonim seperti `wifi`/`wi-fi`, `ac`, `kamar mandi dalam`/`km dalam`), lalu ganti logika `"Fasilitas Wajib"` ke `facs.all { ... }`.

---

### BUG-04 — Pesan Kosong Palsu (`"Belum ada kos terdaftar di Madiun"`) Saat Filter Kategori Beranda Menghasilkan 0 Hasil
- **Judul**: Filter `"Harga Bersahabat"` di Beranda Menampilkan Pesan Database Kosong Alih-Alih Pesan Filter Tidak Cocok
- **Kategori**: Bug / UI-UX
- **Severity**: `HIGH`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [HomeScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/home/HomeScreen.kt#L140-L143), [HomeScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/home/HomeScreen.kt#L463-L479), [HomeViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/home/HomeViewModel.kt#L144-L157)
- **Langkah reproduksi**:
  1. Buka tab **Beranda** pada `emulator-5554` (saat 4+ kos terpopuler tampil).
  2. Ketuk kartu kategori **"Harga Bersahabat"** (`priceIdr <= 600000`).
- **Expected result**: Karena tersedia 5 kos di database (`>= Rp 650.000`), layar menampilkan pesan `"Tidak ada kos yang cocok dengan kriteria filter."`.
- **Actual result**: Layar menampilkan `"Belum ada kos terdaftar di Madiun.\nDaftarkan kos Anda sekarang!"` karena `fullKosList` diisi `state.filteredProperties` (bukan `state.allProperties`), sehingga cabang `else` di baris 472 tidak pernah bisa tercapai.
- **Bukti**: [21_emu_beranda_guest_populer_kos_nyaman_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/21_emu_beranda_guest_populer_kos_nyaman_blank.jpg), [22_emu_beranda_harga_bersahabat_wrong_empty_msg.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/22_emu_beranda_harga_bersahabat_wrong_empty_msg.jpg)
- **Rekomendasi perbaikan**: Bandingkan `state.allProperties.isEmpty()` pada kondisi pesan kosong di `HomeScreen.kt:472`.

---

### BUG-05 — Tombol `"Segarkan"` Saat Katalog Kosong Tidak Memuat Ulang Firestore & Error Firestore Disembunyikan Sebagai State Kosong
- **Judul**: State Error Beranda/Katalog Tersembunyi dan Tombol `"Segarkan"` Hanya Mereset Filter
- **Kategori**: Bug / Firebase
- **Severity**: `HIGH`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L349-L352), [HomeViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/home/HomeViewModel.kt#L20-L90), [CatalogViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt#L20-L105), [CatalogScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt#L407-L445)
- **Langkah reproduksi**:
  1. Buka aplikasi tanpa cache Firestore dan koneksi terputus / rules ditolak.
  2. Ketika `allKosList.isEmpty()` muncul di Katalog, ketuk tombol `"Segarkan"`.
- **Expected result**: Pesan error koneksi/database tampil dengan aksi retry yang memanggil `loadCatalog()`.
- **Actual result**: `PropertyRepository.getPublishedProperties()` menelan exception dan mengembalikan list lokal kosong; `HomeUiState.Error` dan `CatalogUiState.Error` tidak pernah di-emit/di-render; tombol `"Segarkan"` hanya memanggil `viewModel.resetFilters()` sehingga tidak men-query ulang Firestore.
- **Bukti**: Pembacaan kode langsung [PropertyRepository.kt#L349-L352](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L349-L352).
- **Rekomendasi perbaikan**: Kembalikan `Result<List<KosUiModel>>` dari repository, emit `UiState.Error` dengan UI retry yang memanggil `loadCatalog()` / `loadProperties()`.

---

### BUG-06 — `BottomNavBar` Menggunakan `findStartDestination()` (`Onboarding` yang Sudah Di-pop), Menyebabkan Tab Menumpuk & Error Log `NavController`
- **Judul**: Back-Stack Tab BottomNavBar Mengarah ke Destinasi Onboarding yang Sudah Dihapus
- **Kategori**: Bug / Navigasi
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti berulang di Logcat kedua device)*
- **Lokasi file dan baris kode**: [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L95-L138), [BottomNavBar.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/navigation/BottomNavBar.kt#L179-L200)
- **Langkah reproduksi**:
  1. Jalankan aplikasi melewati layar Onboarding (destinasi awal `-1457927832` di-pop inclusive).
  2. Berpindah antar tab (`Beranda` -> `Katalog` -> `Peta` -> `Favorit` -> `Profil`).
- **Expected result**: `popUpTo` membuang rute tab sebelumnya ke `Screen.Home.route` dengan `saveState = true` tanpa error `NavController`.
- **Actual result**: `navController.graph.findStartDestination().id` tetap merujuk ke ID `Onboarding` (`-1457927832`) yang sudah tidak ada di back stack, sehingga tiap perpindahan tab mencatat `I/NavController: Ignoring popBackStack to destination -1457927832 as it was not found on the current back stack`, menumpuk tab pada back stack dan kehilangan state scroll/filter tab Home.
- **Bukti**: [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt) (`13:18:18`, `13:24:16`, `13:25:54`, `13:27:41`, `13:28:30`) & [logcat_emulator_pid2387.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_pid2387.txt) (`14:04:08`, `14:07:49`).
- **Rekomendasi perbaikan**: Ganti `popUpTo(Screen.Home.route) { saveState = true }` di `BottomNavBar.kt` dan tambahkan `saveState = true` pada pop ke Home jika diperlukan, atau jadikan `Screen.Home.route` sebagai `startDestination` NavGraph.

---

### BUG-07 — `OnboardingScreen` Ganda Memicu Navigasi & Layar `TenantLogin` Menjadi Jalan Buntu Saat Mode `TENANT` Belum Terhubung
- **Judul**: Navigasi Ganda Onboarding & Dead-End Kosong pada `TenantLoginScreen`
- **Kategori**: Bug / Navigasi
- **Severity**: `HIGH`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L100-L141), [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L538-L548), [OnboardingScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/onboarding/OnboardingScreen.kt#L170-L185)
- **Langkah reproduksi**:
  1. Jika `lastAppMode == AppMode.TENANT` namun `isTenantConnected == false`, buka aplikasi -> aplikasi langsung menavigasi ke `Screen.TenantLogin.route` dan melakukan `popUpTo(Screen.Onboarding.route) { inclusive = true }`.
  2. Ketuk tombol Kembali (`onNavigateBack = { navController.popBackStack() }`).
- **Expected result**: Aplikasi kembali ke `Screen.Home.route` (dan mode dikembalikan ke `SEEKER`).
- **Actual result**: `TenantLogin` adalah satu-satunya destinasi di back stack; `popBackStack()` mengosongkan NavHost dan meninggalkan layar kosong. Selain itu pada `OnboardingScreen`, `LaunchedEffect` dan `.clickable` dapat menembakkan `onOnboardingFinished()` dua kali secara paralel saat pengguna mengetuk mendekati akhir timer animasi.
- **Bukti**: Pembacaan kode langsung [MainActivity.kt#L119-L131,L538-L548](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L119-L131).
- **Rekomendasi perbaikan**: Guard `onOnboardingFinished` dengan flag boolean single-shot; fallback ke `Screen.Home.route` dan reset mode ke `SEEKER` jika `popBackStack()` bernilai `false` di `TenantLoginScreen`.

---

### BUG-08 — Tombol `"Tambah Kos Baru"` Saat Pemilik Belum Memiliki Properti Memicu `AddRoom` Tanpa Properti Induk & Mengabaikan `kosId`
- **Judul**: Kesalahan Rute `"Tambah Kos Baru"` & Parameter `kosId` Dibuang pada `OwnerPropertiesScreen`
- **Kategori**: Bug / UI-UX
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti langsung di `emulator-5554`: mengetuk `"Tambah Kos Baru"` membuka `Tambah Kamar`, mengetuk `"Kelola"` pada Properti #2 membuka Properti #1, & tombol `Tambah Properti` berlabel `"Simpan Kamar"`)*
- **Lokasi file dan baris kode**: [OwnerDashboardScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerDashboardScreen.kt#L628), [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L416-L418), [OwnerAddPropertyScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerAddPropertyScreen.kt#L770)
- **Langkah reproduksi**:
  1. Buka `Tambah Properti` (`OwnerAddPropertyScreen`) dan scroll ke bawah -> amati label tombol simpan `"Simpan Kamar"`.
  2. Buat properti ke-2 (`[QA TEST] Kos Dua Uji`), lalu di `OwnerPropertiesScreen` ketuk `"Kelola"` pada kartu properti lain (`[QA TEST] Kos Melati Uji`).
  3. Logout lalu login kembali sebagai Pemilik -> masuk Dashboard Pemilik (saat `"Properti Saya"` menampilkan `"Belum Ada Kos Terdaftar"`) -> ketuk `"Tambah Kos Baru"`.
- **Expected result**: `"Tambah Kos Baru"` membuka `OwnerAddPropertyScreen`, `"Kelola"` membuka daftar kamar milik properti yang diketuk, dan tombol tambah properti bertuliskan `"Simpan Properti"`.
- **Actual result**: Tapping `"Tambah Kos Baru"` langsung membuka halaman **`Tambah Kamar`** (`37_...`); tapping `"Kelola"` pada `[QA TEST] Kos Melati Uji` tetap membuka daftar kamar `[QA TEST] Kos Dua Uji` (`31_...`); dan tombol simpan di `OwnerAddPropertyScreen` berlabel `"Simpan Kamar"` (`27_...`).
- **Bukti**: [27_emu_owner_add_property_simpan_kamar_label.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/27_emu_owner_add_property_simpan_kamar_label.jpg), [31_emu_owner_bug08_kelola_wrong_property.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/31_emu_owner_bug08_kelola_wrong_property.jpg), [37_emu_owner_tambah_kos_opens_tambah_kamar.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/37_emu_owner_tambah_kos_opens_tambah_kamar.jpg), [MainActivity.kt#L416-L418](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L416-L418)
- **Rekomendasi perbaikan**: Tambahkan callback `onNavigateToAddProperty` ke `OwnerDashboardScreen`, teruskan `propertyId` ke rute `OwnerRooms`, dan perbaiki teks tombol menjadi `"Simpan Properti"`.

---

### BUG-09 — Default `maxPrice = 2_000_000` di Katalog Menyembunyikan Kos > Rp 2 Juta & Badge Hitung Filter Statis
- **Judul**: Kos Harga > Rp 2 Juta Tersembunyi Secara Default di Katalog dan Counter Sheet Filter Tidak Dinamis
- **Kategori**: Bug / UI-UX
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(counter statis terbukti live di UI; batas Rp 2 jt dikonfirmasi di kode & nilai slider)*
- **Lokasi file dan baris kode**: [CatalogViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt#L40-L44), [CatalogViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt#L170-L197), [CatalogScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt#L170-L287)
- **Langkah reproduksi**:
  1. Buka **Katalog** -> ketuk filter **Harga** -> pilih chip **"WiFi Cepat"**.
  2. Amati tombol `"Terapkan Filter"` di bawah modal.
- **Expected result**: Harga maksimum default mencakup seluruh rentang (`3.500.000` = `Rp 3,5 jt+`), dan teks jumlah pada tombol `"Terapkan Filter"` memperbarui hasil secara real-time sebelum ditekan.
- **Actual result**: Default `_maxPrice = 2000000` memotong semua kos di atas Rp 2 juta sejak awal, dan meski memilih `"WiFi Cepat"` (yang menghasilkan `0` kos), tombol `"Terapkan Filter"` tetap menampilkan `(5 Kos)` secara statis.
- **Bukti**: [04_filter_katalog_default_sync.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/04_filter_katalog_default_sync.jpg), [05_filter_wifi_cepat_stale_badge_5_kos.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/05_filter_wifi_cepat_stale_badge_5_kos.jpg)
- **Rekomendasi perbaikan**: Ubah default `maxPrice` & `resetFilters()` ke `3_500_000` dan hitung jumlah properti yang cocok secara dinamis berdasarkan state filter sementara di `FilterBottomSheet`.

---

### BUG-10 — Validasi Nomor Telepon & Kata Sandi Daftar Akun Tidak Konsisten (`+62` 8 Digit Lolos & `trim()` Pasca-Validasi)
- **Judul**: Nomor HP Lokal 8 Digit Lolos Validasi & Kata Sandi Berisi Spasi Dipotong Setelah Validasi
- **Kategori**: Bug / Autentikasi
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(8-digit HP dikonfirmasi live pada emulator; spasi `trim()` terverifikasi di kode)*
- **Lokasi file dan baris kode**: [AuthScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt#L601-L615), [AuthViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthViewModel.kt#L212-L240)
- **Langkah reproduksi**:
  1. Buka `AuthScreen` tab **Daftar** pada `emulator-5554`.
  2. Isi Nama `"Qa Test"`, Email `"qa@test.com"`, Nomor HP `"81234567"` (hanya 8 digit lokal), Kata Sandi `"abc"`, lalu ketuk `"Daftar Sekarang"`.
- **Expected result**: Validasi nomor HP menolak karena hanya 8 digit lokal (min. 10 digit nomor Indonesia) dan menolak karakter non-digit; validasi kata sandi menguji nilai yang sama dengan yang dikirim ke Firebase (tanpa silent `.trim()`).
- **Actual result**: `AuthScreen` menambahkan awalan `+62` sehingga `cleanPhone = "6281234567"` (panjang 10 karakter) **lolos validasi nomor HP** dan langsung melompat ke pesan validasi kata sandi `"Kata sandi minimal 8 karakter."`. Di `AuthViewModel.kt:223` validasi panjang dijalankan sebelum `.trim()` pada baris `239`, sehingga password berujung spasi 8 karakter dapat lolos namun tersimpan < 8 karakter.
- **Bukti**: [20_emu_auth_register_8digit_phone_accepted.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/20_emu_auth_register_8digit_phone_accepted.jpg)
- **Rekomendasi perbaikan**: Validasi jumlah digit murni (`all { it.isDigit() }`) setelah normalisasi prefix `62`/`0` (minimal 10–13 digit nomor valid), dan jangan men-`.trim()` kata sandi secara diam-diam.

---

### BUG-11 — Desinkronisasi UI Lockout, Overwrite oleh Reset Password & State `AuthScreen` Hilang Saat Rotasi
- **Judul**: Countdown Lockout 5 Menit Dapat Ter-reset dari UI Tab/Reset Password & Input Formulir Hilang Saat Rotasi
- **Kategori**: Bug / Autentikasi
- **Severity**: `MEDIUM`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [AuthViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthViewModel.kt#L124-L177), [AuthViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthViewModel.kt#L256-L259), [AuthScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt#L95-L106), [AuthScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt#L682-L685)
- **Langkah reproduksi**:
  1. Saat perangkat terkunci (`AuthUiState.Suspended`), beralih ke tab `Daftar` lalu kembali ke `Masuk`, atau kirim tautan `Lupa Kata Sandi`.
  2. Ketik isian di form Auth lalu rotasikan layar perangkat.
- **Expected result**: Status lockout di UI tidak boleh tertimpa `Idle`/`Success` sampai timer benar-benar habis; form non-sensitif bertahan melewati perubahan konfigurasi.
- **Actual result**: `resetState()` membatalkan `countdownJob` dan menyetel `Idle`; `sendPasswordReset` sukses menimpa `Suspended` dengan `Success`; loop `delay(60_000L)` dapat menunda pembukaan kunci hingga 60 detik ekstra; `remember` di `AuthScreen` menghilangkan state saat rotasi; dan `checkEmailSuspension` di `onValueChange` memicu baca DataStore di setiap ketikan karakter.
- **Bukti**: Pembacaan kode langsung [AuthViewModel.kt#L124-L177,L256-L259](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthViewModel.kt#L124-L177) dan [AuthScreen.kt#L95-L106](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt#L95-L106).
- **Rekomendasi perbaikan**: Pertahankan banner terpisah untuk reset password agar tidak menimpa `Suspended`, cegah `resetState()` menghapus `Suspended`, gunakan `rememberSaveable` untuk state non-sensitif, dan hentikan pembacaan DataStore per karakter.

---

### BUG-12 — Sortir `"Terbaru"` & `"Baru Ditambah"` Bersifat No-Op dan Tipe Properti `"Campur"` Dipaksa Menjadi `"Putra"` Saat Registrasi Pemilik
- **Judul**: Pengurutan `"Terbaru"` Tidak Memakai Timestamp dan Tipe Kos `"Campur"` Tertimpa `"Putra"` di Memori Sebelum Restart
- **Kategori**: Bug / Sinkronisasi
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(perubahan `"Campur" -> "Kos Putra"` sebelum restart lalu menjadi `"Kos Campur"` pasca-cold-restart terbukti live di `emulator-5554`; sortir `"Terbaru"` no-op terverifikasi di kode)*
- **Lokasi file dan baris kode**: [PropertyCatalogDto.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/remote/dto/PropertyCatalogDto.kt#L71-L95), [CatalogViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogViewModel.kt#L207-L212), [HomeViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/home/HomeViewModel.kt#L148), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L630-L635), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L277-L282)
- **Langkah reproduksi**:
  1. Daftarkan kos pemilik bertipe `"Campur"` bernama `"[QA TEST] Kos Melati Uji"` (tanpa kata `"Putra"`/`"Putri"`), lalu amati badge pada `OwnerDashboardScreen`.
  2. Lakukan cold restart aplikasi dan buka kembali `OwnerDashboardScreen`.
  3. Urutkan Katalog dengan `"Terbaru"` atau ketuk kategori `"Baru Ditambah"` di Beranda -> tidak ada sorting berdasarkan `createdAt`.
- **Expected result**: Tipe `"Campur"` langsung tampil sebagai `"Kos Campur"` baik sebelum maupun sesudah restart; `"Terbaru"` mengurutkan menurut `createdAt DESC`.
- **Actual result**: Pada `OwnerDashboardScreen` sesaat setelah registrasi, kartu properti menampilkan **`"Kos Putra"`** (`26_...`), lalu setelah cold restart berubah menjadi **`"Kos Campur"`** (`35_...`) karena `OwnerViewModel.kt:633` dan `SessionManager.kt:280-281` memaksa `"Campur"` menjadi `"putra"`/`"Putra"` di state lokal; selain itu `KosUiModel` tidak memiliki `createdAt` untuk sorting `"Terbaru"`.
- **Bukti**: [26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg), [35_emu_owner_dashboard_cold_restart_kos_campur.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/35_emu_owner_dashboard_cold_restart_kos_campur.jpg), [OwnerViewModel.kt#L630-L635](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L630-L635)
- **Rekomendasi perbaikan**: Tambahkan `createdAt: Long` ke `KosUiModel` + `mapDocumentToUiModel` + indeks komposit `(status, createdAt DESC)` Firestore, dan hapus cabang paksaan `"campur" -> "putra"`.

---

### BUG-13 — `CurrencyUtils` Memakai Konstruktor `Locale` Deprecated & `OwnerInviteCodeScreen` Mengabaikan Filter `"Semua Properti"`
- **Judul**: Formatting Mata Uang Rentan `"Rp  "`/ISO Code dan Generate Kode Undangan Massal Tidak Menunggu Firestore
- **Kategori**: Bug / UI-UX
- **Severity**: `LOW`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [CurrencyUtils.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/CurrencyUtils.kt#L11-L15), [OwnerInviteCodeScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerInviteCodeScreen.kt#L210-L562), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L1144-L1217)
- **Langkah reproduksi**:
  1. Jalankan `CurrencyUtils.formatRupiah()` pada konfigurasi ICU tertentu -> berpotensi muncul spasi ganda atau `"IDR"`.
  2. Pada `OwnerInviteCodeScreen`, pilih `"Semua Properti"` lalu ketuk `"Buat Kode Undangan"`.
- **Expected result**: Format `Rp ` konsisten dengan pemisah titik; pembuatan kode massal berlaku sesuai filter yang dipilih dan menunggu batch `.await()`.
- **Actual result**: `"Semua Properti"` masih mengarah ke `properties.firstOrNull()`, toast sukses muncul meski 0 kode dibuat atau tulis Firestore gagal (tanpa `.await()`).
- **Bukti**: Laporan audit kode subagen pada file terkait.
- **Rekomendasi perbaikan**: Gunakan `DecimalFormatSymbols(Locale.forLanguageTag("id-ID"))`, perbaiki cakupan `"Semua Properti"`, dan `.await()` batch write Firestore.

---

### BUG-14 — Kode Mati, DTO Supabase Tidak Terpakai, & `Filter`/`ProfileViewModel` Edge Cases
- **Judul**: Sisa DTO Supabase Legacy & Dead Code pada ViewModel / Komponen
- **Kategori**: Bug / INFO
- **Severity**: `LOW`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [PropertyCatalogDto.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/remote/dto/PropertyCatalogDto.kt#L6-L58), [ProfileViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/ProfileViewModel.kt#L52-L61), [FavoriteViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/favorite/FavoriteViewModel.kt#L59-L102), [KosTypeBadge.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/components/KosTypeBadge.kt), [SearchInputBar.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/components/SearchInputBar.kt)
- **Langkah reproduksi**: Inspeksi referensi kelas `PropertyCatalogDto`, `PropertyEntity`, `ProfileViewModel.loginDemoUser()`, `FavoriteViewModel` (`availableRooms == 0`), `KosTypeBadge`, dan `SearchInputBar`.
- **Expected result**: Kode produksi bersih dari skema backend usang dan dead loading state (`loginDemoUser` yang macet di `Loading` jika gagal).
- **Actual result**: Banyak komponen & DTO Supabase yang tidak lagi dipakai masih tertinggal; `FavoriteViewModel` mengecek `availableRooms == 0` alih-alih `<= 0` dan memanggil refresh ganda.
- **Bukti**: Laporan audit kode subagen & daftar file project.
- **Rekomendasi perbaikan**: Bersihkan DTO/helper usang dan tangani `Result.onFailure` atau hapus `loginDemoUser()`.

---

### BUG-15 — Kontradiksi Data Tagihan (`Oktober 2026` Berhasil vs Tertunda), Duplikasi `"Tagihan Juni 2026"` & Chip `"Parkir"`, serta Klaim Keamanan Palsu di Modul Penghuni
- **Judul**: Inkonsistensi Internal Data Mock Penghuni, Duplikasi Elemen UI, & Informasi Keamanan Perangkat Hardcoded
- **Kategori**: Bug / Inkonsistensi Data / UI-UX
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [TenantBillsScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantBillsScreen.kt#L845-L852), [TenantInvoiceHistoryScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantInvoiceHistoryScreen.kt#L139-L186), [TenantHousingInfoScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantHousingInfoScreen.kt#L98-L100), [TenantProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantProfileScreen.kt#L434-L448)
- **Langkah reproduksi**:
  1. Pada sesi Penghuni (`QA Tenant Uji`), buka `Tagihan Saya` -> catat status `"Tagihan Oktober 2026"`, lalu ketuk menuju `Riwayat Tagihan`.
  2. Buka `Info Hunian` (`TenantHousingInfoScreen`) dan periksa daftar chip fasilitas.
  3. Buka `Profil Penghuni` -> ketuk `Keamanan & Perangkat`.
- **Expected result**: Status tagihan antar-halaman konsisten tanpa bulan kembar, chip fasilitas tidak duplikat, dan info perangkat/keamanan mencerminkan kondisi sebenarnya.
- **Actual result**: `TenantBillsScreen` menampilkan `"Tagihan Oktober 2026"` berstatus **`Berhasil`**, sedangkan `TenantInvoiceHistoryScreen` menampilkan **`Tertunda`** sekaligus memuat dua entri **`"Tagihan Juni 2026"`** (`26 Jun` `Berhasil` dan `25 Jun` `Gagal`); `TenantHousingInfoScreen` merender chip **`"Parkir"`** dua kali berdampingan (`41_...`); dan `TenantProfileScreen` mengklaim `"Android 14 (Perangkat Ini)"`, `"Verifikasi Email Aktif"`, serta `"Enkripsi Sesi DataStore Aman"` secara hardcoded meski berjalan pada Android 15 dengan email belum terverifikasi dan DataStore tanpa enkripsi.
- **Bukti**: [40_emu_tenant_bills_mock.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/40_emu_tenant_bills_mock.jpg), [41_emu_tenant_housing_info_duplicate_parkir.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/41_emu_tenant_housing_info_duplicate_parkir.jpg), [43_emu_tenant_profile_hardcoded_security.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/43_emu_tenant_profile_hardcoded_security.jpg)
- **Rekomendasi perbaikan**: Hapus seluruh data mock terpisah antar-screen penghuni dan muat tagihan tunggal dari Firestore; bedakan label `"Parkir Mobil"` vs `"Parkir Motor"`; dan ikat dialog keamanan ke `Build.VERSION.RELEASE`, `firebaseUser.isEmailVerified`, serta status enkripsi asli.

---

## 5. Daftar Masalah Keamanan

### SEC-01 — Backdoor Login Berdasarkan Substring Email (`demo`, `kuswanto`, `naufal`) & Eskalasi Role Pemilik Tanpa Password
- **Judul**: Autentikasi Firebase Dilewati Oleh Cocok Substring Email & Memberikan Akses Pemilik (`isOwner = true`)
- **Kategori**: Security / Autentikasi
- **Severity**: `CRITICAL`
- **Status**: `SUSPECTED` *(terverifikasi jelas pada kode sumber; tidak dieksploitasi pada server live)*
- **Lokasi file dan baris kode**: [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L72-L101), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L317-L322)
- **Langkah reproduksi**:
  1. Buka tab **Masuk** di `AuthScreen`.
  2. Masukkan email apa saja yang mengandung `"demo"`, `"kuswanto"`, atau `"naufal"` ditambah `"owner"` (misal `attacker.demo.owner@example.com`) dan password acak apa pun -> ketuk **Masuk**.
- **Expected result**: Login ditolak dengan pesan error kredensial salah dari Firebase Authentication.
- **Actual result**: Kegagalan `firebaseAuth.signInWithEmailAndPassword` masuk ke blok `catch (e: Exception)`, lalu baris 86–101 mengembalikan `Result.success` dengan `id = "demo-user-123"` dan `isOwner = true`, mereset counter lockout, serta `SessionManager.saveSession` otomatis menyalakan `KEY_OWNER_REGISTERED = true` sehingga penyerang langsung masuk Dashboard Pemilik.
- **Bukti**: Pembacaan langsung [AuthRepository.kt#L72-L101](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L72-L101).
- **Rekomendasi perbaikan**: Hapus total blok fallback substring `demo`/`kuswanto`/`naufal` dan fallback password lokal di build produksi; autentikasi wajib 100% tervalidasi oleh Firebase Auth.

---

### SEC-02 — Pemalsuan Kode Kamar Bebas (`KOS-*`) & Pembajakan Kepemilikan Kamar Penyewa Tanpa Autentikasi/Otorisasi
- **Judul**: Siapa Pun Dapat Membuat Kode Kamar Sintetis (`KOS-*`), Menimpa Kamar Milik Orang Lain di Firestore, dan Masuk Mode Penghuni
- **Kategori**: Security / Otorisasi
- **Severity**: `CRITICAL`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L1222-L1263), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L1272-L1545)
- **Langkah reproduksi**:
  1. Buka `TenantLoginScreen` (atau klaim tanpa login Firebase yang sah).
  2. Masukkan nomor HP >= 9 digit apa saja dan kode kamar buatan mulai dari `"KOS-"` (mis. `"KOS-99-FAKE"`), atau salah satu `defaultRooms` (`"KOS-01-JFGS"`), atau kode kamar milik penghuni lain yang sudah terisi -> ketuk `"Hubungkan ke Kos"`.
- **Expected result**: Klaim ditolak kecuali pengguna terautentikasi, kode benar-benar terdaftar di server untuk kamar yang masih berstatus tersedia (`available`), dan pemilik menyetujui / nomor cocok.
- **Actual result**: Level 1–7 di `connectTenantWithRoomCode` tidak memeriksa apakah kamar sudah `"occupied"` (Level 3 & 4 bahkan men-set status in-memory ke `"Tersedia"` di L1333 & L1367), Level 4 mengunduh seluruh koleksi `properties` dan `rooms` ke client, Level 5 mencocokkan substring `roomId`, Level 7 (L1435–1454) **memalsukan objek kamar** untuk string apa pun berawalan `"KOS-"`, lalu baris 1508–1531 langsung menimpa `properties/{propId}/rooms/{roomId}` dan `room_codes/{cleanCode}` dengan `"status" to "occupied"`, `tenantName`, dan `tenantPhone` penyerang.
- **Bukti**: Pembacaan langsung [OwnerViewModel.kt#L1272-L1545](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L1434-L1531).
- **Rekomendasi perbaikan**: Hapus Level 1, 2, 4, 5, dan 7; pindahkan proses klaim kode kamar ke Firebase Cloud Function (atau Transaction dengan Security Rules ketat) yang mengecek `auth.uid != null`, eksistensi kode, dan status `available`.

---

### SEC-03 — Penyimpanan Kata Sandi Plaintext di DataStore Tanpa Enkripsi & Tetap Tersisa Setelah Logout
- **Judul**: Password Pengguna Disimpan Plaintext di Preferences DataStore (`reg_pwd_<email>`) dan Meloloskan Login Offline Tanpa Firebase Auth
- **Kategori**: Security / Storage
- **Severity**: `CRITICAL`
- **Status**: `CONFIRMED` *(login offline berhasil via `findLocalRegisteredUser` setelah Firebase gagal jaringan terbukti live di `emulator-5554` & terekam di Logcat baris `83677-83678` / `86874-86875`; penyimpanan plaintext `reg_pwd_*` terverifikasi di kode)*
- **Lokasi file dan baris kode**: [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L44), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L329-L425), [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L67-L83)
- **Langkah reproduksi**:
  1. Login sekali dengan `qa.owner.1128a@example.com` (menyimpan `reg_pwd_*`), lalu lakukan **Logout**.
  2. Aktifkan **Mode Pesawat** (pastikan `ping 8.8.8.8` gagal / jaringan mati total), kemudian login ulang dengan akun yang sama.
- **Expected result**: Login offline ditolak karena Firebase Auth SDK tidak dapat memverifikasi kredensial maupun menerbitkan token sesi; kata sandi tidak pernah disimpan di perangkat dan seluruh data akun dibersihkan saat logout.
- **Actual result**: Meskipun jaringan mati dan `firebaseAuth.signInWithEmailAndPassword` melempar network error, `AuthRepository` jatuh ke `findLocalRegisteredUser` (`Logcat:83677-83678`) dan **langsung meloloskan login ke Profil `QA Owner Uji`** memakai cache password plaintext DataStore. `clearSession()` juga tidak menghapus `reg_pwd_*`/`reg_name_*`/`reg_phone_*`/`reg_uid_*`. (Ironisnya, `TenantProfileScreen.kt:448` mengklaim `"Enkripsi Sesi DataStore Aman"`.)
- **Bukti**: [logcat_emulator_qa_owner_tenant.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_qa_owner_tenant.txt), [SessionManager.kt#L365-L425](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L391-L425), dan [AuthRepository.kt#L76-L83](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L76-L83).
- **Rekomendasi perbaikan**: Hapus total mekanisme `reg_pwd_*` / `findLocalRegisteredUser` dan gunakan enkripsi Keystore/Tink jika perlu menyimpan cache preferensi lokal.

---

### SEC-04 — Otorisasi Role (`isOwner`, `isAdmin`) Mengandalkan Sisi Klien & Registrasi Pemilik Dapat Dilakukan Tanpa Login
- **Judul**: Eskalasi Role Pemilik & Admin Hanya Diperiksa di Klien dan Guest Dapat Mengaktifkan Mode Pemilik
- **Kategori**: Security / Otorisasi
- **Severity**: `CRITICAL`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L208-L247), [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L190-L196), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L560-L603)
- **Langkah reproduksi**:
  1. Klien dapat menulis `"isOwner" to isOwnerRole` langsung saat `signUp` (`AuthRepository.kt:190`) atau melalui `submitCompleteRegistration` meski `firebaseAuth.currentUser == null` (memakai `"usr-${System.currentTimeMillis()}"`).
  2. `SessionManager.saveOwnerRegistration` langsung menyetel `KEY_IS_LOGGED_IN = true` dan `KEY_IS_OWNER = true` secara lokal.
- **Expected result**: Perubahan status pemilik wajib diautentikasi dengan UID Firebase valid dan diverifikasi/ditetapkan oleh server (Firebase Auth Custom Claims / admin approval).
- **Actual result**: Pengguna tanpa akun Firebase sah maupun penyewa biasa bisa mengklaim status pemilik di client dan langsung menulis koleksi `users` & `properties`.
- **Bukti**: Pembacaan langsung [OwnerViewModel.kt#L560-L599](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L560-L599) dan [AuthRepository.kt#L184-L196](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L184-L196).
- **Rekomendasi perbaikan**: Wajibkan sesi Firebase aktif sebelum registrasi pemilik; lindungi field `isOwner`/`isAdmin` pada Firestore Rules agar tidak dapat ditulis client, dan gunakan Cloud Functions + Custom Claims.

---

### SEC-05 — API Key ImgBB Hardcoded & Unggah Publik Dokumen KYC (KTP + Selfie) Tanpa Kontrol Akses
- **Judul**: Foto KTP & Selfie Pemilik Diunggah Secara Publik ke ImgBB Memakai API Key Hardcoded di Klien
- **Kategori**: Security / Privacy
- **Severity**: `HIGH`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L22-L105), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L564-L581)
- **Langkah reproduksi**:
  1. Decompile APK untuk membaca `DEFAULT_IMGBB_API_KEY`.
  2. Saat pemilik mendaftar dengan foto KTP dan Selfie (`OwnerRegisterStep1` & `Step3`), `ImageUploadHelper.uploadImage` mengirim Base64 gambar ke endpoint publik `https://api.imgbb.com/1/upload` yang menghasilkan URL publik tanpa autentikasi.
- **Expected result**: Dokumen sensitif KYC (KTP, Selfie KTP) disimpan pada storage privat terotentikasi (mis. Firebase Storage dengan Security Rules hanya dapat diakses pemilik/admin) tanpa secret pihak ketiga di APK.
- **Actual result**: URL ImgBB publik tersimpan di Firestore serta dicetak di Logcat; jika upload gagal, `file://` path lokal tersimpan ke Firestore.
- **Bukti**: Pembacaan langsung [ImageUploadHelper.kt#L22,L80-L105](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L22) dan [OwnerViewModel.kt#L564-L581](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L564-L581).
- **Rekomendasi perbaikan**: Migrasikan ke **Firebase Storage** dengan aturan akses privat berbasis `request.auth.uid` dan hapus `DEFAULT_IMGBB_API_KEY`.

---

### SEC-06 — Penyimpanan Plaintext PII (NIK, Rekening Bank, Kontak Penyewa) & Foto Lokal KTP
- **Judul**: NIK, Rekening Bank, dan Data Kontak Penyewa Tersimpan Tidak Terenkripsi di DataStore & `filesDir`
- **Kategori**: Security / Privacy
- **Severity**: `HIGH`
- **Status**: `SUSPECTED` *(dampak retensi lintas akun `KEY_ROOMS_REGISTRY` & penayangan NIK `3577012811010001` terbuka di UI terbukti live; pembacaan langsung berkas DataStore belum dieksekusi)*
- **Lokasi file dan baris kode**: [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L68-L83), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L208-L227), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L563-L608), [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L109-L113)
- **Langkah reproduksi**: Simpan registrasi pemilik / daftar kamar; `rooms_registry_json` (`KEY_ROOMS_REGISTRY`) bahkan sengaja tidak dihapus saat logout (`SessionManager.kt:564`).
- **Expected result**: PII sensitif (NIK, nomor rekening, kontak penghuni) tidak disimpan mentah di client DataStore atau terenkripsi dengan Android Keystore serta dibersihkan saat logout.
- **Actual result**: NIK, nomor rekening bank, nama/HP penghuni, dan salinan gambar lokal (`img_*.jpg`) berada dalam bentuk plaintext di internal storage.
- **Bukti**: [34_emu_owner_profile_nik_plaintext_wrong_addr.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/34_emu_owner_profile_nik_plaintext_wrong_addr.jpg) & [SessionManager.kt#L213-L227,L589-L608](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L213-L227).
- **Rekomendasi perbaikan**: Kurangi penyimpanan PII di perangkat dan enkripsi cache sensitif menggunakan EncryptedSharedPreferences / Tink DataStore.

---

### SEC-07 — `android:allowBackup="true"` Membuka Risiko Ekstraksi Kredensial & PII Melalui ADB / Auto Backup
- **Judul**: `allowBackup="true"` di Manifest Memungkinkan Ekstraksi DataStore & Berkas Gambar Lokal
- **Kategori**: Security / Config Android
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terverifikasi di Manifest & Logcat config)*
- **Lokasi file dan baris kode**: [AndroidManifest.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/AndroidManifest.xml#L11), [build.gradle.kts](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/build.gradle.kts#L17)
- **Langkah reproduksi**: Periksa `<application android:allowBackup="true">` tanpa `android:fullBackupContent` ataupun `android:dataExtractionRules`.
- **Expected result**: `android:allowBackup="false"` atau aturan eksklusi eksplisit untuk `datastore/` dan berkas pribadi pengguna.
- **Actual result**: Seluruh DataStore (termasuk `reg_pwd_*`, NIK, bank, UID, session) dan `files/img_*.jpg` tercakup dalam backup perangkat/ADB.
- **Bukti**: Laporan/verifikasi langsung [AndroidManifest.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/AndroidManifest.xml) dan daftar file konfigurasi.
- **Rekomendasi perbaikan**: Setel `android:allowBackup="false"` dan definisikan `data_extraction_rules.xml` serta `backup_rules.xml`.

---

### SEC-08 — Rate Limiting Hanya Di Klien (Bypassable), Tidak Mencakup Daftar / Reset Password / Klaim Kode Kamar
- **Judul**: Pembatasan Brute Force Login Hanya Lokal di DataStore & Mudah Di-Bypass
- **Kategori**: Security / Autentikasi
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(lockout 5x di UI/DataStore terbukti live pada `53_...` & Logcat baris `101912`; ketiadaan pembatasan server dan Daftar/Reset/Klaim Kode terverifikasi di kode)*
- **Lokasi file dan baris kode**: [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L440-L560), [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L47-L57), [AuthViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthViewModel.kt#L256-L259)
- **Langkah reproduksi**:
  1. Masukkan kata sandi salah 5 kali berturut-turut di `AuthScreen` (`qa.owner.1128a@example.com` / `SalahPass123!`) -> perangkat terkunci 5 menit (`DEVICE RATE LIMIT APPLIED`, `53_...`).
  2. Hapus data aplikasi / reset penyimpanan lokal untuk mengosongkan `dev_failed_attempts`/`dev_lockout_until`, atau uji fitur Daftar / Reset / `connectTenantWithRoomCode` tanpa batas percobaan di kode. Perhatikan `getDeviceId()` (baris 440) didefinisikan namun tidak pernah dikirim ke server.
- **Expected result**: Rate limit berjalan di sisi server (Firebase Auth protections / App Check / Cloud Functions) dan berlaku pula pada reset password dan verifikasi kode undangan.
- **Actual result**: Lockout bekerja di sisi klien DataStore (`53_...`), namun bersifat lokal semata pada perangkat; fitur Daftar, Lupa Kata Sandi, dan `connectTenantWithRoomCode` tidak memiliki rate limit tersendiri di aplikasi.
- **Bukti**: [53_emu_auth_lockout_5x_disabled_masuk.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/53_emu_auth_lockout_5x_disabled_masuk.jpg), [logcat_emulator_qa_owner_tenant.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_qa_owner_tenant.txt), [SessionManager.kt#L440-L560](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L471-L560).
- **Rekomendasi perbaikan**: Aktifkan proteksi brute-force di sisi Firebase Auth / App Check dan batasi percobaan klaim kode kamar di backend.

---

### SEC-09 — Dialog `"Ubah Kata Sandi"` di `TenantProfileScreen` Palsu & Melemahkan Aturan Kompleksitas
- **Judul**: Fitur Ganti Kata Sandi Penghuni Tidak Pernah Memverifikasi Password Lama Maupun Memperbarui Firebase
- **Kategori**: Security / Bug / Autentikasi
- **Severity**: `HIGH`
- **Status**: `SUSPECTED` *(layar `TenantProfileScreen` berhasil diaudit live `43_...`, namun skenario ubah sandi lemah tidak disubmit langsung; logika no-op 6-karakter terverifikasi di kode sumber)*
- **Lokasi file dan baris kode**: [TenantProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantProfileScreen.kt#L266-L332)
- **Langkah reproduksi**: Buka `TenantProfileScreen` -> `"Ubah Kata Sandi"` -> isi sandi lama sembarang dan sandi baru `123456` (6 karakter, tanpa simbol/kapital) -> simpan.
- **Expected result**: Re-autentikasi Firebase (`EmailAuthProvider.getCredential`), validasi ketat dengan `PasswordValidator`, lalu panggil `updatePassword()`.
- **Actual result**: Kode hanya mengecek `newPassword == confirmPassword && newPassword.length >= 6`, lalu menutup dialog dengan toast sukses tanpa mengubah kata sandi di Firebase maupun lokal.
- **Bukti**: [TenantProfileScreen.kt#L266-L332](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantProfileScreen.kt#L266-L332) dan [43_emu_tenant_profile_hardcoded_security.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/43_emu_tenant_profile_hardcoded_security.jpg).
- **Rekomendasi perbaikan**: Integrasikan ke `AuthRepository.changePassword()` memakai re-autentikasi Firebase dan `PasswordValidator`.

---

### SEC-10 — Pencatatan PII (Email, UID, Link Gambar KTP ImgBB) ke Logcat Tanpa Guard Release
- **Judul**: Data Sensitif Pengguna & URL Dokumen KTP Dicetak ke Android Logcat
- **Kategori**: Security / Logging
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(UID Firebase & email pendaftaran/login tercatat langsung di `logcat_pid10278.txt` baris 86 & `logcat_emulator_qa_owner_tenant.txt` baris 24960/25151/57654/57738)*
- **Lokasi file dan baris kode**: [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L60-L204), [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L99), [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L192)
- **Langkah reproduksi**: Jalankan aplikasi sambil menjalankan `adb logcat`. Amati log `FirebaseAuth` / `AuthRepository` / `ImageUploadHelper`.
- **Expected result**: Build rilis tidak mencetak UID pengguna, alamat email, pesan error kredensial internal, atau URL dokumen KYC ke log sistem.
- **Actual result**: Karena `isMinifyEnabled = false` dan tidak ada proguard strip log, seluruh `Log.d/i/w/e` ikut aktif; `logcat_pid10278.txt` dan `logcat_emulator_qa_owner_tenant.txt` mencatat email lengkap pengguna (`qa.owner.1128a@example.com`, `qa.tenant.1128a@example.com`) dan UID Firebase (`NYFJHHy...`, `YOjbFbc...`).
- **Bukti**: [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt), [logcat_emulator_qa_owner_tenant.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_qa_owner_tenant.txt), [AuthRepository.kt#L60,L79,L132,L177](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L60).
- **Rekomendasi perbaikan**: Bungkus seluruh logging debug dengan `if (BuildConfig.DEBUG)` dan tambahkan rule R8 `assumenosideeffects` pada `proguard-rules.pro` untuk menanggalkan `Log.*` di build rilis.

---

### SEC-11 — Release Build Tidak Mengaktifkan Obfuskasi (`isMinifyEnabled = false`) dan File `app/proguard-rules.pro` Hilang
- **Judul**: APK Release Tidak Di-minify/obfuscate & Konfigurasi ProGuard Tidak Ada
- **Kategori**: Security / Config Build
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(terverifikasi tidak adanya `app/proguard-rules.pro`)*
- **Lokasi file dan baris kode**: [build.gradle.kts](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/build.gradle.kts#L25-L33)
- **Langkah reproduksi**: Periksa blok `buildTypes.release` pada `app/build.gradle.kts` serta daftar file di folder `app/`.
- **Expected result**: `isMinifyEnabled = true`, `isShrinkResources = true`, dan tersedia `app/proguard-rules.pro` yang valid.
- **Actual result**: `isMinifyEnabled = false` sehingga seluruh nama kelas/simbol/logika termasuk API key & backdoor mudah dibaca lewat reverse engineering; `app/proguard-rules.pro` tidak ada di repositori.
- **Bukti**: Konfigurasi `app/build.gradle.kts:26-32`.
- **Rekomendasi perbaikan**: Buat `app/proguard-rules.pro` (untuk Hilt, Serialization, Firebase, OSMDroid, dan removal Log) lalu aktifkan `isMinifyEnabled = true` pada varian `release`.

---

### SEC-12 — Sisa Cabang Email Enumeration di `resetPassword()` & Client-Side Unauthenticated `delete()` pada Read Path Publik
- **Judul**: Cabang Kode Enumerasi Email di `AuthRepository` & Aksi `delete()` Firestore di Query Publik Seeker
- **Kategori**: Security / Firebase
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(cabang `FirebaseAuthInvalidUserException` & `delete()` di read path terbukti di kode; uji live `tidak.terdaftar.1128@example.com` pada proyek `kosin-mdn` mengonfirmasi Email Enumeration Protection server saat ini AKTIF mengembalikan pesan netral)*
- **Lokasi file dan baris kode**: [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L136-L140), [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L326-L332)
- **Langkah reproduksi**:
  1. Pada `Lupa Kata Sandi`, masukkan email tidak terdaftar (`tidak.terdaftar.1128@example.com`) dan email terdaftar (`qa.owner.1128a@example.com`) lalu ketuk `"Kirim Tautan"`.
  2. Periksa `PropertyRepository.kt:326-332` pada fungsi pembacaan publik `getPublishedProperties()`.
- **Expected result**: Reset password mengembalikan respons netral pada klien maupun server; operasi baca katalog publik bersifat read-only.
- **Actual result**: Secara positif, pengujian live pada `tidak.terdaftar.1128@example.com` mengembalikan pesan sukses netral (membuktikan Email Enumeration Protection di Firebase Console `kosin-mdn` **sedang aktif**), namun blok `catch (FirebaseAuthInvalidUserException)` di `AuthRepository.kt:136-140` tetap akan membocorkan status pendaftaran bila setelan Console berubah; sementara `getPublishedProperties()` tetap menyisipkan panggilan `firestore.collection("properties").document(doc.id).delete()` di jalur baca publik.
- **Bukti**: [51_emu_auth_forgot_password_sent.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/51_emu_auth_forgot_password_sent.jpg), [AuthRepository.kt#L136-L140](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L136-L140), [PropertyRepository.kt#L326-L332](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L326-L332).
- **Rekomendasi perbaikan**: Kembalikan respons netral seragam untuk setiap permintaan reset password di sisi klien dan hapus `delete()` dari `getPublishedProperties()`, lalu pastikan Firestore Rules menolak `write`/`delete` `properties` oleh non-owner.

---

### SEC-13 — Tidak Ada `network_security_config` (Memungkinkan Cleartext HTTP pada Android 8.0–8.1 / `minSdk = 26`)
- **Judul**: Traffic HTTP Cleartext Tidak Diblokir Eksplisit untuk API 26–27
- **Kategori**: Security / Config Jaringan
- **Severity**: `LOW`
- **Status**: `CONFIRMED` *(terverifikasi di Manifest & Logcat)*
- **Lokasi file dan baris kode**: [AndroidManifest.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/AndroidManifest.xml#L9-L16), [build.gradle.kts](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/build.gradle.kts#L17), [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L36)
- **Langkah reproduksi**: Amati logcat `D/NetworkSecurityConfig(10278): No Network Security Config specified, using platform default` dan `minSdk = 26`.
- **Expected result**: `cleartextTrafficPermitted="false"` diterapkan lintas seluruh versi Android yang didukung.
- **Actual result**: Pada perangkat API 26–27, default platform masih mengizinkan URL `http://` tidak terenkripsi.
- **Bukti**: [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt) & [ImageUploadHelper.kt#L36](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L36).
- **Rekomendasi perbaikan**: Tambahkan `res/xml/network_security_config.xml` dengan `<base-config cleartextTrafficPermitted="false"/>` dan daftarkan pada `<application>`.

---

### SEC-14 — Izin Lokasi Berlebih (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`) Tanpa Implementasi GPS
- **Judul**: Manifest Mendeklarasikan Izin Lokasi Presisi yang Tidak Pernah Diminta/Dipakai
- **Kategori**: Security / Privacy / Config
- **Severity**: `LOW`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [AndroidManifest.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/AndroidManifest.xml#L6-L7), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L654-L672)
- **Langkah reproduksi**: Periksa manifest vs implementasi `"Lokasi Saya"` pada `MapScreen` yang hanya menggeser kamera ke titik statis Madiun tanpa `FusedLocationProviderClient` / runtime permission check.
- **Expected result**: Hanya deklarasikan izin yang benar-benar digunakan.
- **Actual result**: Izin lokasi presisi tercantum di Manifest (dapat memicu pertanyaan tinjauan Play Store) namun tidak digunakan.
- **Bukti**: Konfigurasi Manifest & `MapScreen.kt:654-672`.
- **Rekomendasi perbaikan**: Implementasikan izin runtime + lokasi GPS nyata untuk tombol `"Lokasi Saya"`, atau hapus izin lokasi dari Manifest sampai fitur siap.

---

### SEC-15 — Konfigurasi Firebase (`google-services.json`), Ketiadaan Firebase App Check, & Kredensial Legacy di `local.properties`
- **Judul**: Tinjauan Konfigurasi Klien Firebase, Endpoint Tile Google Tidak Resmi, & Key Legacy di `local.properties`
- **Kategori**: Security / Config
- **Severity**: `INFO`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [google-services.json](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/google-services.json), [FirebaseModule.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/di/FirebaseModule.kt), [.gitignore](file:///D:/KULIAH/SMST%203/kotlin%20kosin/.gitignore#L3-L17), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L115-L167)
- **Langkah reproduksi**: Inspeksi `google-services.json` (proyek `kosin-mdn`, `oauth_client: []`), `FirebaseModule.kt`, `.gitignore`, dan `MapScreen.kt` (tile server `mt*.google.com`). *(Catatan: `local.properties` berisi URL/anon key Supabase legacy dan sudah masuk `.gitignore`; `MainActivity` merupakan satu-satunya komponen `exported="true"` tanpa deep link rentan.)*
- **Expected result**: Firebase App Check aktif untuk mencegah penyalahgunaan kuota, API Key Google Cloud dibatasi per SHA-1 + package `com.kosin.app`, dan tile peta memakai penyedia resmi berlisensi.
- **Actual result**: Tidak ada integrasi `firebase-appcheck` di Gradle/DI, dan OSMDroid memukul URL `mt*.google.com` langsung tanpa API key resmi.
- **Bukti**: Konfigurasi project dan [FirebaseModule.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/di/FirebaseModule.kt).
- **Rekomendasi perbaikan**: Aktifkan Firebase App Check (Play Integrity), verifikasi pembatasan Android API key di Google Cloud Console, bersihkan sisa key Supabase di `local.properties`, dan gunakan tile OSM/Mapbox/Google Maps SDK resmi.

---

## 6. Daftar Masalah Sinkronisasi Data & Firebase

### SYNC-01 — Pengajuan `"Kirim Minat Kos"` Hanya Dialog UI Lokal Palsu Tanpa Validasi & Tanpa Simpan Database
- **Judul**: Formulir Pengajuan Minat Sewa Tidak Menyimpan Data ke Firestore maupun Tampil di Riwayat
- **Kategori**: Sync / Bug
- **Severity**: `CRITICAL`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [DetailKosScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L169-L260), [UserProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L481-L486)
- **Langkah reproduksi**: Buka detail kos mana saja -> ketuk `"Kirim Minat Kos"` -> biarkan Nama & WhatsApp kosong -> ketuk `"Kirim Pengajuan Minat"`.
- **Expected result**: Input divalidasi, dokumen inquiry dikirim ke koleksi Firestore `inquiries` / subkoleksi pemilik, dan muncul pada menu `"Riwayat Pengajuan Kos"`.
- **Actual result**: `onClick` hanya menjalankan `showInquirySheet = false; showSuccessDialog = true` dan mengklaim pemilik telah menerima data, padahal tidak ada satu pun panggilan ViewModel/Repository/Firestore dan menu `"Riwayat Pengajuan Kos"` hanya lambda kosong `{}`.
- **Bukti**: Pembacaan langsung [DetailKosScreen.kt#L249-L253](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L249-L253) dan [UserProfileScreen.kt#L481-L486](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L481-L486).
- **Rekomendasi perbaikan**: Implementasikan koleksi `inquiries` di `PropertyRepository`, validasi nama & WhatsApp di UI/VM, dan hubungkan `"Riwayat Pengajuan Kos"` dengan data nyata pengguna.

---

### SYNC-02 — `OwnerViewModel` Menyimpan State Lintas Akun Setelah Logout & Tidak Pernah Memuat Ulang Saat Login Baru
- **Judul**: Data Pemilik Kosong / Desinkronisasi Setelah Logout & Login Ulang Tanpa Cold Restart, serta Risiko Kebocoran State Lintas Akun
- **Kategori**: Sync / Auth-Role
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti langsung di `emulator-5554`: setelah Logout -> Re-login ke `qa.owner.1128a@example.com`, `OwnerPropertiesScreen` menampilkan `0` properti & Dashboard `"Belum Ada Kos Terdaftar"`, sedangkan KPI masih menampilkan `Total Properti: 1 / Kamar Terisi: 8 / Tagihan: 5` hingga cold restart)*
- **Lokasi file dan baris kode**: [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L79), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L246-L276), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L469-L486), [ProfileViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/ProfileViewModel.kt#L44-L50), [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L358-L387)
- **Langkah reproduksi**: Login sebagai Owner A (`qa.owner.1128a@example.com`) -> logout -> login akun lain / re-login kembali ke `qa.owner.1128a@example.com` tanpa kill process -> ketuk `"Beralih ke Mode Kelola Kos"` -> buka `Kelola Properti` & `Kelola Kamar`.
- **Expected result**: Seluruh properti, kamar, tagihan, chat, dan cache repository dibersihkan bersih saat logout dan dimuat ulang penuh dari Firestore untuk UID yang sedang login.
- **Actual result**: `ownerViewModel` berskop Activity dan hanya memanggil `loadOwnerData` di `init`. Logout di `OwnerViewModel` mengosongkan `_ownerProperties`, namun tidak membersihkan `_featuredProperty`, `_roomsList` (`10` kamar masih tersisa), `_invoicesList`, `_chatConversations`, maupun `_createdProperties`; sebaliknya setelah re-login `loadOwnerData` tidak dipanggil otomatis sehingga `Properti Saya` kosong (`Belum Ada Kos Terdaftar`) sementara KPI menampilkan `Total Properti: 1` & `Kamar Terisi: 8` (`36_...`, `47_...`).
- **Bukti**: [36_emu_owner_dashboard_relogin_desync.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/36_emu_owner_dashboard_relogin_desync.jpg), [47_emu_owner_rooms_tenant_synced_and_10rooms.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/47_emu_owner_rooms_tenant_synced_and_10rooms.jpg), [PropertyRepository.kt#L358-L387](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L358-L387)
- **Rekomendasi perbaikan**: Observasi `sessionManager.userSession` di `OwnerViewModel` & `PropertyRepository`: hapus semua state in-memory + `rooms_registry` saat session `null`/logout dan muat ulang otomatis saat UID berubah.

---

### SYNC-03 — `updateRoom` & `deleteRoom` Menulis ke `_featuredProperty.id` (Salah Properti), Tidak Ada Hapus Kamar di UI, & Hapus Properti Menyisakan Kamar Yatim
- **Judul**: Hapus Kamar Hilang di UI, Hapus Properti Tidak Menghapus Kamar/`room_codes`, dan `updateRoom` Salah Properti Induk
- **Kategori**: Sync / Bug
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(ketiadaan tombol hapus kamar, menu `"Pilihan Kamar"` hanya Toast, serta 3 kamar yatim `[QA TEST] Kos Dua Uji` `KOS-01-8K68`, `KOS-02-6HK7`, `KOS-03-L9LV` tetap muncul pasca-hapus properti terbukti live di `emulator-5554`; bug `_featuredProperty.id` terverifikasi di kode)*
- **Lokasi file dan baris kode**: [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L943-L1123), [OwnerEditRoomScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerEditRoomScreen.kt#L92-L158), [OwnerRoomsScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerRoomsScreen.kt#L565-L573)
- **Langkah reproduksi**:
  1. Buka `Kelola Kamar` -> ketuk tombol `"..."` (`Pilihan Kamar`) dan periksa `Edit Kamar` -> tidak ada aksi hapus kamar (`deleteRoom` tanpa pemanggil UI).
  2. Hapus properti ke-2 (`[QA TEST] Kos Dua Uji`) lewat `OwnerEditPropertyScreen` -> kembali lihat `OwnerRoomsScreen` sebelum cold restart.
- **Expected result**: Operasi Firestore menggunakan `room.propertyId` yang benar, menghapus kamar/properti turut membersihkan subkoleksi `rooms`, `room_codes`, dan DataStore, serta menyediakan aksi hapus kamar di UI.
- **Actual result**: Setelah `[QA TEST] Kos Dua Uji` dihapus (`Total Properti: 1`), ketiga kamarnya (`KOS-01-8K68`, `KOS-02-6HK7`, `KOS-03-L9LV`) **tetap tampil di `OwnerRoomsScreen`** (`47_...`) karena `deleteProperty` (`OwnerViewModel.kt:943-944`) tidak membersihkan `_roomsList` maupun `room_codes`/DataStore; menu `"..."` hanya menampilkan Toast; dan `updateRoom`/`deleteRoom` memakai `_featuredProperty.value.id` bukan `room.propertyId`.
- **Bukti**: [29_emu_owner_rooms_kos_dua_added.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/29_emu_owner_rooms_kos_dua_added.jpg), [47_emu_owner_rooms_tenant_synced_and_10rooms.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/47_emu_owner_rooms_tenant_synced_and_10rooms.jpg), [OwnerViewModel.kt#L1066-L1122](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L1066-L1122).
- **Rekomendasi perbaikan**: Ambil `propertyId` dari objek kamar target, bersihkan subkoleksi `rooms` & `room_codes` saat hapus properti/kamar, perbarui cache lokal, dan tambahkan opsi hapus kamar dengan dialog konfirmasi.

---

### SYNC-04 — Data Kamar, Jumlah Kamar Tersedia, Ulasan, & Foto Tambahan di Detail/Katalog Dipalsukan / Tidak Tersinkronisasi
- **Judul**: `PropertyRepository` Mengabaikan Subkoleksi `rooms` & Menulis `totalRooms = 4` Hardcoded ke Firestore
- **Kategori**: Sync / Firebase
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti langsung di Detail `"Kos Mahall"` & `"[QA TEST] Kos Melati Uji"`: setelah `Kamar 01` (`KOS-01-YPEG`) diklaim penghuni, Detail tetap menulis `"4 Kosong"` & kamar dummy `A1..A2`)*
- **Lokasi file dan baris kode**: [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L424-L470), [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L491-L554), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L609-L645)
- **Langkah reproduksi**:
  1. Buka Detail `"Kos Mahall"` pada `RR8T407DWXN` dan scroll ke bagian `"Ketersediaan Kamar"`.
  2. Klaim kode kamar nyata `KOS-01-YPEG` pada `[QA TEST] Kos Melati Uji` lewat akun `QA Tenant Uji`, lalu kembali ke Mode Umum dan buka Detail `[QA TEST] Kos Melati Uji`.
- **Expected result**: Jumlah kamar kosong pada header berubah menjadi `"3 Kosong"` dan daftar kamar di Detail menampilkan kamar nyata dari `properties/{id}/rooms` (termasuk status `"Terisi"` pada `Kamar 01`), ulasan nyata, serta `additionalImages`.
- **Actual result**: `mapDocumentToUiModel` tidak pernah membaca subkoleksi `rooms`, mem-hardcode `reviewCount = 18` dan kamar palsu (`Kamar A1`..`A4`), serta mengabaikan `additionalImages`. Di `"Kos Mahall"`, `"4 Kosong"` bertentangan dengan 2 tersedia + 2 terisi; di `[QA TEST] Kos Melati Uji`, Detail tetap menulis `"4 Kosong"` & `Kamar A1`/`A2` `"Tersedia"` (`45_...`) padahal Pemilik sudah melihat `Kamar 01` dihuni `QA Tenant Uji`.
- **Bukti**: [13_detail_kos_mahall_4kosong_green_terisi.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/13_detail_kos_mahall_4kosong_green_terisi.jpg), [45_emu_detail_kos_melati_still_4kosong.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/45_emu_detail_kos_melati_still_4kosong.jpg), [PropertyRepository.kt#L468-L553](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L468-L553)
- **Rekomendasi perbaikan**: Ambil subkoleksi `rooms` pada `getPropertyDetail()`, simpan jumlah kamar asli ke Firestore saat `createProperty()`, hitung `availableRooms` & `totalRooms` secara sinkron pada setiap mutasi kamar/klaim penyewa, dan map `additionalImages`.

---

### SYNC-05 — Angka Dashboard Pemilik & Layar Kelola Kamar Tidak Konsisten (`1/3/8/5` Hardcoded & Kamar Default `"Kos Putra Mandiri"`)
- **Judul**: Angka Statistik Dashboard Pemilik & Daftar Kamar Mencampur Data Palsu Hardcoded dan Mengubah Status `"Perbaikan"`
- **Kategori**: Sync / Bug
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti langsung di `emulator-5554`: KPI `Kamar Terisi: 8` & Tagihan `5` saat 0 penghuni, status `"Perbaikan"` dihitung `Terisi: 1` di kartu kos, serta `OwnerRoomsScreen` mencampur 3 `defaultRooms` `KOS-01-JFGS` dll. menjadi `10` kamar)*
- **Lokasi file dan baris kode**: [OwnerDashboardScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerDashboardScreen.kt#L437-L440), [OwnerDashboardScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerDashboardScreen.kt#L744-L844), [OwnerPropertiesScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerPropertiesScreen.kt#L533), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L278-L338)
- **Langkah reproduksi**:
  1. Daftarkan kos pemilik baru tanpa penghuni (`[QA TEST] Kos Melati Uji`) dan amati KPI `Kamar Terisi` & kartu `Tagihan & Pembayaran`.
  2. Ubah status salah satu kamar menjadi `"Perbaikan"` (`30_...`) -> amati angka `Terisi` pada kartu kos.
  3. Buka `OwnerRoomsScreen` saat state belum memuat ulang subkoleksi `rooms` tunggal -> amati daftar 10 kamar (`47_...`).
- **Expected result**: Angka `0` tampil jujur sebagai `0`, seluruh properti memuat subkoleksi `rooms`-nya sendiri tanpa mencampur `defaultRooms`, dan status `"Perbaikan"` tidak dihitung sebagai `"Terisi"` ataupun ditimpa menjadi `"Tersedia"`.
- **Actual result**: `OwnerDashboardScreen` menampilkan `Kamar Terisi: 8` saat kartu kos menunjukkan `Terisi: 0` (`26_...`), lalu setelah restart kembali menjadi `1` (`50_...`), sementara kartu tagihan selalu bertahan di `"5 Tagihan belum lunas"` (`50_...`); mengubah status kamar ke `"Perbaikan"` memicu kartu `[QA TEST] Kos Dua Uji` menghitung `Terisi: 1` (lewat `totalRooms - availableRooms`); dan `OwnerRoomsScreen` menampilkan `Semua (10)` termasuk 3 `defaultRooms` (`KOS-01-JFGS`, `KOS-02-MDR2`, `KOS-03-PLT3`) (`47_...`).
- **Bukti**: [26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg), [30_emu_owner_edit_room_perbaikan.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/30_emu_owner_edit_room_perbaikan.jpg), [47_emu_owner_rooms_tenant_synced_and_10rooms.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/47_emu_owner_rooms_tenant_synced_and_10rooms.jpg), [50_emu_owner_dashboard_cold_restart_tenant_synced.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/50_emu_owner_dashboard_cold_restart_tenant_synced.jpg)
- **Rekomendasi perbaikan**: Hapus seluruh fallback angka statis & `defaultRooms`, muat subkoleksi `rooms` seluruh properti di `loadOwnerData`, pertahankan status `"Perbaikan"` (`L304`), dan hitung `occupiedRooms` secara eksplisit.

---

### SYNC-06 — Cache `_createdProperties` Menimpa Pembaruan/Penghapusan Properti di Beranda, Katalog, & Peta
- **Judul**: Edit atau Hapus Properti Tidak Tercermin di Beranda/Katalog/Peta Sampai Aplikasi Di-restart
- **Kategori**: Sync / Bug
- **Severity**: `HIGH`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L341-L342), [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L445-L480), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L885-L937)
- **Langkah reproduksi**: Tambah kos baru -> edit atau hapus kos tersebut -> pindah ke Mode Umum (`Beranda`/`Katalog`).
- **Expected result**: Perubahan/penghapusan langsung terlihat di seluruh aplikasi dan gagal simpan Firestore ditangani jelas.
- **Actual result**: `createProperty` memasukkan item ke `_createdProperties` sebelum write Firestore (dan tetap mengembalikan `Result.success` jika Firestore gagal). `updateProperty`/`deleteProperty` di `OwnerViewModel` menulis langsung ke Firestore tanpa memperbarui/menghapus `_createdProperties` di `PropertyRepository`, sehingga data lama terus mendominasi hasil `getPublishedProperties()`.
- **Bukti**: Pembacaan langsung [PropertyRepository.kt#L341-L342,L445-L480](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L445-L480).
- **Rekomendasi perbaikan**: Sentralisasi `updateProperty` dan `deleteProperty` di `PropertyRepository` untuk menyinkronkan cache lokal sekaligus Firestore; laporkan `Result.failure` bila operasi database gagal.

---

### SYNC-07 — Seluruh Alur Penghuni (`Tenant*`), Tagihan (`Bills/History`), Pengaduan, Tagihan Pemilik (`OwnerInvoices`), & Chat Menggunakan Data Statis / Lokal Saja
- **Judul**: Tagihan, Bukti Transfer, Pengaduan Fasilitas, Verifikasi Pembayaran, & Chat Pemilik Tidak Tersimpan ke Database
- **Kategori**: Sync / Bug / Firebase
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti live untuk seluruh layar Penghuni `39_...`–`43_...`, `OwnerInvoicesScreen` `32_...`/`49_...`, & `OwnerChatRoomScreen` `48_...` setelah klaim kode nyata `KOS-01-YPEG`)*
- **Lokasi file dan baris kode**: [OwnerInvoicesScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerInvoicesScreen.kt#L104-L151), `OwnerPaymentVerificationScreen.kt` (L110–120, L1375–1376), `OwnerChatListScreen.kt` (L111–131), `OwnerChatDetailScreen.kt` (L110–117, L445, L540–566), `TenantDashboardScreen.kt` (L160–204), `TenantBillsScreen.kt` (L102–212), `TenantInvoiceHistoryScreen.kt` (L137–188), `TenantComplaintScreen.kt` (L92–570)
- **Langkah reproduksi**:
  1. Hubungkan `QA Tenant Uji` memakai kode nyata `KOS-01-YPEG` (`[QA TEST] Kos Melati Uji`, Rp 850.000/bln) -> buka `TenantDashboardScreen`, `TenantBillsScreen`, `TenantHousingInfoScreen`, `TenantComplaintScreen`, & `TenantProfileScreen`.
  2. Login kembali sebagai Pemilik `QA Owner Uji` -> buka `Kelola Tagihan` & `Chat Penghuni -> QA Tenant Uji`.
- **Expected result**: Tagihan, nama properti (`[QA TEST] Kos Melati Uji`), harga sewa (`Rp 850.000`), bukti gambar, pengaduan, status verifikasi, dan pesan chat tersimpan di Firestore dan tersinkronisasi lintas peran Pemilik–Penghuni.
- **Actual result**: Meski terhubung dengan kamar nyata Rp 850.000, seluruh layar Penghuni tetap menampilkan mock **`"Kos KOSIN"`**, **`"Jl. Anggrek No. 12, Madiun"`**, **`"Rp 750.000 /bln"`**, dan **`"Pemilik Kos Putra Mandiri"`** (`39_...`–`43_...`); pengaduan hanya menampilkan dialog sukses lokal (`42_...`). Di sisi Pemilik, `OwnerInvoicesScreen` menampilkan `Kos Putra Mandiri` + `Lunas: 12` dengan daftar tagihan kosong dan tombol `"Verifikasi Pembayaran"` non-aktif bahkan setelah `QA Tenant Uji` menghuni `Kamar 01` (`49_...`); dan `OwnerChatRoomScreen` juga masih menulis `"Kos Putra Mandiri - Kamar 01"` (`48_...`).
- **Bukti**: [32_emu_owner_invoices_mock12_dead_verify.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/32_emu_owner_invoices_mock12_dead_verify.jpg), [39_emu_tenant_dashboard_mock_data.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/39_emu_tenant_dashboard_mock_data.jpg), [40_emu_tenant_bills_mock.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/40_emu_tenant_bills_mock.jpg), [42_emu_tenant_complaint_mock_dialog.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/42_emu_tenant_complaint_mock_dialog.jpg), [48_emu_owner_chat_room_wrong_kos_and_chips.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/48_emu_owner_chat_room_wrong_kos_and_chips.jpg), [49_emu_owner_invoices_after_tenant_joined.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/49_emu_owner_invoices_after_tenant_joined.jpg)
- **Rekomendasi perbaikan**: Bangun koleksi `invoices`, `complaints`, dan `chats` nyata di Firestore, hubungkan photo picker + storage upload nyata, serta tampilkan metadata kos/harga asli penghuni.

---

### SYNC-08 — Palsu/Salah Default Okupansi `"Kos Putra Mandiri Kamar 02"`, Drop `gender` di DataStore, & Leak Mode Saat Back di `TenantDashboard`
- **Judul**: Pengguna Baru Tampil Menghuni `"Kos Putra Mandiri Kamar 02"`, Penghuni Tetap Lihat `"Kos KOSIN"`, & Mode `TENANT`/`OWNER` Tercampur
- **Kategori**: Sync / Bug / Navigasi
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(terbukti live pada `Ferdinand`, akun baru `QA Owner Uji` `23_...`, `QA Tenant Uji` `46_...`, serta persistensi cold-restart `AppMode` `35_...`/`44_...`)*
- **Lokasi file dan baris kode**: [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L118-L119), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L420-L421), [UserProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L471-L475), [TenantDashboardScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantDashboardScreen.kt#L145-L158)
- **Langkah reproduksi**:
  1. Daftarkan akun baru (`QA Owner Uji`) lalu buka **Profil** -> lihat subjudul `"Kos yang Saya Huni"`.
  2. Hubungkan `QA Tenant Uji` ke `KOS-01-YPEG` (`[QA TEST] Kos Melati Uji`) lalu pilih `"Kembali ke Mode Umum"` dan buka **Profil** -> periksa `"Kos yang Saya Huni"` serta tombol `"Beralih ke Mode Kelola Kos"`.
- **Expected result**: Pengguna baru menampilkan `"Belum terhubung dengan kos"`, penghuni yang terhubung ke `[QA TEST] Kos Melati Uji` menampilkan `"[QA TEST] Kos Melati Uji Kamar 01"` & tidak disuguhi mode kelola pemilik tanpa peran pemilik, `gender` tersimpan di DataStore, dan `Back` di `TenantDashboard` aman.
- **Actual result**: Akun baru `QA Owner Uji` seketika menampilkan `"Kos Putra Mandiri Kamar 02"` (`23_...`); `QA Tenant Uji` sesudah klaim kamar menampilkan **`"Kos KOSIN Kamar 01"`** dan tetap menampilkan tombol `"Beralih ke Mode Kelola Kos"` (`46_...`); `gender` tidak memiliki `KEY_GENDER`; serta mode `OWNER` (`35_...`) & `TENANT` (`44_...`) tersimpan di DataStore untuk cold restart.
- **Bukti**: [02_profil_clipped_switch_button.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/02_profil_clipped_switch_button.jpg), [23_emu_qa_owner_registered_profile_sync08.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/23_emu_qa_owner_registered_profile_sync08.jpg), [44_emu_tenant_cold_restart_mode_persisted.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/44_emu_tenant_cold_restart_mode_persisted.jpg), [46_emu_seeker_profile_tenant_sync08.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/46_emu_seeker_profile_tenant_sync08.jpg)
- **Rekomendasi perbaikan**: Defaultkan okupansi ke `null` jika tidak terhubung, simpan nama kos asli pasca-klaim, simpan `KEY_GENDER`, dan tambahkan `BackHandler` di `TenantDashboardScreen`.

---

### SYNC-09 — Race Condition `toggleFavorite`, Isolasi Favorit Guest vs Login, & Penumpukan URI Gambar Lokal/Broken Image
- **Judul**: Potensi Balapan Sinkronisasi Favorit, Snapshot Tidak Dihapus Saat Kosong, dan URI Lokal/Rusak Membuat Kartu Blank
- **Kategori**: Sync / Bug
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(gambar `"Kos Nyaman"` dan `"Kos Seto Rawon"` tampil blank pada device/emulator; race condition `toggleFavorite` terverifikasi di kode)*
- **Lokasi file dan baris kode**: [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L211-L249), [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L109-L120), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L617-L759)
- **Langkah reproduksi**: Amati kartu `"Kos Nyaman"` pada Katalog (`RR8T407DWXN`) & Beranda (`emulator-5554`), serta `"Kos Seto Rawon"` pada Katalog emulator (`emulator-5554`). Juga ketuk cepat ikon favorit dua kali saat jaringan tidak stabil.
- **Expected result**: Seluruh kartu kos menampilkan gambar valid dari server HTTPS yang dapat diakses lintas device, dan tulis Firestore favorit diserialisasi di dalam lock.
- **Actual result**: `"Kos Nyaman"` tampil kosong (box abu-abu/lavender polos) pada kedua device, mengonfirmasi URI gambar lokal (`file://`/`content://`) atau URL tidak terjangkau yang ditulis ke Firestore; `toggleFavorite` menjalankan `pushFavoritesToFirestore` di luar `favoritesMutex`; dan `OwnerViewModel` meng-hardcode `district = "Taman"` untuk semua properti baru.
- **Bukti**: [07_katalog_termurah_kos_nyaman_blank_image.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/07_katalog_termurah_kos_nyaman_blank_image.jpg), [15_emu_katalog_white_statusbar_kos_seto_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/15_emu_katalog_white_statusbar_kos_seto_blank.jpg), [21_emu_beranda_guest_populer_kos_nyaman_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/21_emu_beranda_guest_populer_kos_nyaman_blank.jpg)
- **Rekomendasi perbaikan**: Tolak menyimpan URI lokal (`file://`/`content://`) ke Firestore, tampilkan placeholder/ikon kesalahan gambar saat muat gagal, jalankan push favorit berurutan dalam mutex/channel, dan sediakan pemilih kecamatan asli di formulir pemilik.

---

### SYNC-10 — Mutasi State Langsung pada `OwnerRegistrationData`, Error CRUD Tetap Memanggil `onSuccess`, & Ketidaksinkronan `ownerId` / Profil Pemilik
- **Judul**: Profil Pemilik Hilangkan Domisili/NIK Pasca-Hapus Properti & Kegagalan Firestore Masih Melaporkan Sukses
- **Kategori**: Sync / Bug
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(hilangnya NIK & alamat domisili asli di `OwnerProfileScreen` saat properti kosong — diganti alamat properti lalu fallback `"3519012345678001"` & `"Jl. Cokroaminoto No. 45 Madiun"` — terbukti live di `emulator-5554`; error CRUD & double-tap terverifikasi di kode)*
- **Lokasi file dan baris kode**: [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L561-L840), [OwnerProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerProfileScreen.kt#L325-L340), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L238-L240), `OwnerRegisterStep1Screen.kt:96`, `OwnerRegisterStep3Screen.kt:95`
- **Langkah reproduksi**:
  1. Daftarkan Pemilik dengan NIK `3577012811010001` & Domisili `Jl. QA Test Madiun No. 1` -> buka `OwnerProfileScreen`.
  2. Hapus properti kos -> buka kembali `OwnerProfileScreen`.
- **Expected result**: `OwnerProfileScreen` menampilkan alamat domisili pemilik yang didaftarkan serta NIK asli secara konsisten (tetap terpulihkan pasca-restart/hapus properti); error Firestore mencegah `onSuccess()`, dan tombol simpan dinonaktifkan saat `isSubmitting`.
- **Actual result**: Saat properti ada, `OwnerProfileScreen` keliru menampilkan **alamat kos** (`Jl. Pahlawan QA No. 99 Madiun`) menggantikan alamat domisili (`34_...`), dan setelah properti dihapus langsung jatuh ke data hardcoded **`"3519012345678001"`** dan **`"Jl. Cokroaminoto No. 45 Madiun"`** karena `OwnerViewModel.init` tidak memulihkan `getOwnerRegistration()`. Selain itu di kode, `catch (e: Exception)` tetap memanggil `onSuccess()`.
- **Bukti**: [34_emu_owner_profile_nik_plaintext_wrong_addr.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/34_emu_owner_profile_nik_plaintext_wrong_addr.jpg), [OwnerViewModel.kt#L558-L603,L1066-L1104](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L558-L603)
- **Rekomendasi perbaikan**: Wajibkan `.await()` & propagasi `onError`, nonaktifkan tombol saat loading, update `ktpPhotoUri`/`selfiePhotoUri` secara imutabel di ViewModel, dan pulihkan data registrasi (`nik` & `domicileAddress`) dari DataStore/Firestore saat inisialisasi.

---

## 7. Daftar Masalah UI/UX & Navigasi

### UI-01 — Warna Ikon Status Bar Putih di Atas Latar Putih + Tombol Kembali `AuthScreen` Bertumpuk dengan Jam Status Bar
- **Judul**: Kontras Status Bar Tak Terbaca (Putih-di-White) & Back Button `AuthScreen` Tertabrak Area Status Bar
- **Kategori**: UI-UX
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(terbukti langsung di `emulator-5554` API 35)*
- **Lokasi file dan baris kode**: [Theme.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/theme/Theme.kt#L23-L30), [themes.xml (v31)](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/res/values-v31/themes.xml#L5-L11), [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L61-L69), [AuthScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt#L125-L146)
- **Langkah reproduksi**: Jalankan aplikasi pada emulator Android 15 / API 35 (`emulator-5554`), buka **Katalog** / **Guest Profil** / **AuthScreen**, lalu buka dialog **Lupa Kata Sandi**.
- **Expected result**: Ikon status bar berwarna gelap (`isAppearanceLightStatusBars = true`) sehingga kontras jelas di latar terang, dan konten `AuthScreen` memiliki `statusBarsPadding()`.
- **Actual result**: Pada latar putih, teks jam/baterai/Wi-Fi di status bar nyaris tidak terlihat (putih-di-putih). Pada `AuthScreen` (tanpa `Scaffold` & tanpa `statusBarsPadding`), lingkaran tombol Back `[50,29][176,155]` tumpang tindih langsung dengan jam `2:10`.
- **Bukti**: [15_emu_katalog_white_statusbar_kos_seto_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/15_emu_katalog_white_statusbar_kos_seto_blank.jpg), [16_emu_guest_profile_akses_terbatas.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/16_emu_guest_profile_akses_terbatas.jpg), [18_emu_auth_forgot_password_back_overlap.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/18_emu_auth_forgot_password_back_overlap.jpg)
- **Rekomendasi perbaikan**: Aktifkan `enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(...))` di `MainActivity.onCreate()`, atur `android:windowLightStatusBar = true` pada tema terang, dan tambahkan `.statusBarsPadding()` pada root `AuthScreen` serta screen penuh lainnya.

---

### UI-02 — Tombol `"Beralih ke Mode Kelola Kos"` Terpotong Sebagian di Belakang Floating BottomNavBar pada Halaman Profil
- **Judul**: Layout Tombol Bawah Halaman Profil Terhalang/Terpotong oleh `BottomNavBar` Saat Belum Di-scroll
- **Kategori**: UI-UX
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [UserProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L530-L535)
- **Langkah reproduksi**: Buka tab **Profil** pada device fisik `RR8T407DWXN` (mode login Seeker) tanpa melakukan scroll.
- **Expected result**: Seluruh elemen yang berada pada bagian terlihat tidak terpotong tumpang tindih dengan bar navigasi mengambang.
- **Actual result**: Tombol `"Beralih ke Mode Kelola Kos"` berada di koordinat `[60,1953][1020,2018]` dan bagian bawah tombolnya terpotong tepat oleh tepi atas `BottomNavBar` (`[42,2042][1038,2240]`), sementara `"Keluar dari Akun"` tersembunyi di bawah lipatan layar.
- **Bukti**: [02_profil_clipped_switch_button.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/02_profil_clipped_switch_button.jpg), [14_profil_scrolled_bottom.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/14_profil_scrolled_bottom.jpg)
- **Rekomendasi perbaikan**: Sesuaikan padding vertikal / `contentPadding(bottom = ...)` serta tinggi item menu Profil sehingga konten di atas fold tidak tampak terpotong separuh di batas `BottomNavBar`.

---

### UI-03 — Badge Tipe Kos (`Putra`/`Putri`) Hilang di `CatalogScreen`, Padahal Tampil di `DetailKosScreen`
- **Judul**: Kartu Kos Bertipe Putra/Putri Tidak Menampilkan Badge Tipe di Halaman Katalog
- **Kategori**: UI-UX / Inkonsistensi Data
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(terbukti `"Kos Mahall"` bertipe `"♂ Kos Putra"` di Detail, tetapi tanpa badge tipe di Katalog)*
- **Lokasi file dan baris kode**: [CatalogScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt#L530-L545), [KosCard.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/components/KosCard.kt#L147-L154)
- **Langkah reproduksi**: Bandingkan kartu `"Kos Mahall"` di **Katalog** (hanya badge `"Tersedia"`) lalu ketuk untuk membuka **Detail Kos** (`"♂ Kos Putra"`).
- **Expected result**: Semua tipe kos (`Putra`, `Putri`, `Campur`) menampilkan badge tipe yang konsisten dengan warna sesuai (`BadgePutraBg`, `BadgePutriBg`, `BadgeCampurBg`).
- **Actual result**: `CatalogScreen.kt:530` hanya meng-render badge apabila `propertyType.equals("campur", ignoreCase = true)`, sehingga `"Kos Mahall"` (`Putra`) dan `"Kos Nyaman"` tidak memiliki badge tipe di Katalog. Sementara `KosCard.kt:147-154` mengarahkan tipe tidak dikenal ke `"Putri"`.
- **Bukti**: [03_katalog_list_missing_type_badge.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/03_katalog_list_missing_type_badge.jpg), [12_detail_kos_mahall_hardcoded_facilities.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/12_detail_kos_mahall_hardcoded_facilities.jpg)
- **Rekomendasi perbaikan**: Render badge untuk ketiga nilai (`Putra`, `Putri`, `Campur`) memakai komponen terpadu `KosTypeBadge`.

---

### UI-04 — Status Kamar/Kos `"Terisi"` & `"Penuh"` Tetap Memakai Warna Badge Hijau + Inkonsistensi Bagian Detail
- **Judul**: Badge `"Terisi"` di Detail Kos & `"Penuh"` di Katalog Menggunakan Warna Hijau dan Fasilitas Unggulan Detail Hardcoded
- **Kategori**: UI-UX / Bug
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(terbukti `"Terisi"` berwarna hijau & `"Fasilitas Unggulan"` hardcoded di `"Kos Mahall"`)*
- **Lokasi file dan baris kode**: [DetailKosScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L622-L1017), [CatalogScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt#L547-L560), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L886)
- **Langkah reproduksi**: Buka Detail `"Kos Mahall"` (yang di Katalog memiliki `Wi-Fi`, `Parkir`, `AC`) lalu scroll ke `"Fasilitas Unggulan"` dan `"Ketersediaan Kamar"`.
- **Expected result**: Badge `"Terisi"`/`"Penuh"` berwarna merah (`BadgeOccupiedBg`/`BadgeOccupiedText`), fasilitas unggulan mengikuti `kos.facilities`, dan foto galeri tidak terduplikasi.
- **Actual result**: `"Kamar A3"` & `"Kamar A4"` yang berstatus `"Terisi"` tetap berwarna hijau mint; `"Fasilitas Unggulan"` memaksa 4 item hardcoded (`WiFi Cepat`, `AC Dingin`, `KM Dalam`, `Parkir Motor`), `"Bebas Air"` dan `"Tipe Standar"` ikut hardcoded; `DetailKosScreen.kt:164-166` menduplikasi foto #1 jika `additionalImages` tidak kosong.
- **Bukti**: [12_detail_kos_mahall_hardcoded_facilities.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/12_detail_kos_mahall_hardcoded_facilities.jpg), [13_detail_kos_mahall_4kosong_green_terisi.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/13_detail_kos_mahall_4kosong_green_terisi.jpg)
- **Rekomendasi perbaikan**: Gunakan palet status merah untuk `"Terisi"`/`"Penuh"`, render `kos.facilities` secara dinamis, dan lakukan `.distinct()` pada daftar galeri foto.

---

### UI-05 — Banyak Tombol & Ikon Non-Fungsional (`Dead Controls`) di Beranda, Profil, Detail, Peta, Pemilik, & Penghuni
- **Judul**: Kontrol UI Dapat Diketuk Namun Tidak Memberikan Aksi (No-Op) atau Hanya Toast Placeholder
- **Kategori**: UI-UX / Navigasi
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(terbukti live di `RR8T407DWXN` & `emulator-5554` untuk `"Informasi Akun"`, `"Riwayat Pengajuan Kos"`, lonceng `"Pemberitahuan"`, `"Verifikasi Pembayaran"`, `"Edit Akun"`, `"Pilihan Kamar"`, & `"Pesan"` Penghuni yang membuka Google Chrome)*
- **Lokasi file dan baris kode**: [UserProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L307-L522), [HomeScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/home/HomeScreen.kt#L220), [DetailKosScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L836-L843), [OwnerInvoicesScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerInvoicesScreen.kt#L400-L520), [OwnerProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerProfileScreen.kt#L318), [TenantDashboardScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantDashboardScreen.kt#L746-L765), [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L148-L156)
- **Langkah reproduksi**:
  1. Pada `RR8T407DWXN` di tab **Profil**, ketuk `"Informasi Akun"` lalu `"Riwayat Pengajuan Kos"` -> layar diam.
  2. Pada `emulator-5554` mode Pemilik: ketuk `"Verifikasi Pembayaran"` pada `OwnerInvoicesScreen`, ikon pensil `"Edit Akun"` pada `OwnerProfileScreen`, atau `"..."` (`Pilihan Kamar`) pada `OwnerRoomsScreen`.
  3. Pada `emulator-5554` mode Penghuni: ketuk ikon `"Pesan"` di kanan atas `TenantDashboardScreen`.
- **Expected result**: Setiap tombol/menu yang terlihat aktif membuka layar/fitur terkait (atau disembunyikan bila belum siap), dan tombol `"Pesan"` Penghuni membuka chat internal Pemilik–Penghuni.
- **Actual result**: `"Informasi Akun"`, `"Riwayat Pengajuan Kos"`, roda gigi `"Pengaturan"` (`UserProfileScreen`), lonceng `"Pemberitahuan"` (`HomeScreen` & `TenantHousingInfoScreen`), `"Lihat Semua"` (`DetailKosScreen`), serta tombol `"Verifikasi Pembayaran"` di banner `OwnerInvoicesScreen` (`32_...`) tidak beraksi (no-op); `"Edit Akun"` (`OwnerProfileScreen`), `"Pilihan Kamar"` (`OwnerRoomsScreen`), `"Filter"` (`OwnerPropertiesScreen`), serta `"Ubah Informasi Akun"` / `"Pengaturan Notifikasi"` (`TenantProfileScreen`) hanya memicu Toast; sementara tombol `"Pesan"` di `TenantDashboardScreen` melempar intent eksternal hingga membuka **Google Chrome** alih-alih chat in-app.
- **Bukti**: Uji UI langsung pada `RR8T407DWXN` & `emulator-5554` ([14_profil_scrolled_bottom.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/14_profil_scrolled_bottom.jpg), [32_emu_owner_invoices_mock12_dead_verify.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/32_emu_owner_invoices_mock12_dead_verify.jpg), [TenantDashboardScreen.kt#L754](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/tenant/TenantDashboardScreen.kt#L754))
- **Rekomendasi perbaikan**: Implementasikan layar/aksi sebenarnya (termasuk hubungkan `"Pesan"` Penghuni ke obrolan internal) atau nonaktifkan/hapus kontrol placeholder sebelum rilis.

---

### UI-06 — Tombol `"Bagikan"` di Favorit Tetap Aktif Saat Daftar Kosong & Terpotong di Tepi Kanan + Shadow Kartu Ter-clip
- **Judul**: Tombol Bagikan Favorit Aktif Saat 0 Item (Mengirim Harga Mentah) & Clipping Visual Layout Kecil
- **Kategori**: UI-UX
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(posisi tombol Bagikan tertekan/oval pada Favorit kosong & tip terpotong di FilterSheet terbukti di screenshot)*
- **Lokasi file dan baris kode**: [FavoriteScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/favorite/FavoriteScreen.kt#L205-L221), [FilterBottomSheet.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/FilterBottomSheet.kt), [KosCard.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/components/KosCard.kt#L105-L107), [CatalogScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt#L461-L467)
- **Langkah reproduksi**: Buka **Favorit** dengan 0 item -> perhatikan ikon Bagikan di sebelah kanan chip `"Penuh 0"`. Buka **Filter Katalog** -> perhatikan banner `"Tip Madiun..."` di atas bar aksi bawah dan simbol `"♂ Putra"` vs `"Putri"`.
- **Expected result**: Tombol Bagikan disembunyikan atau disabled saat favorit = 0 (dan memakai format `CurrencyUtils.formatRupiah`); layout chip tidak tertekan di tepi kanan; urutan modifier `.shadow()` ditempatkan sebelum `.clip()`.
- **Actual result**: Lingkaran tombol `"Bagikan"` sedikit tertekan di tepi kanan dan tetap clickable saat 0 item; di `FilterBottomSheet`, banner `"Tip Madiun"` terpotong separuh di batas scroll atas tombol Reset/Terapkan; `"♂ Putra"` memiliki simbol gender sedangkan `"Putri"` di modal tidak memakainya; di tab Katalog chip `"Manguharj..."` peta terpotong di kanan dan di layar `"Kos Seto Rawon"` / `"Kos Nyaman"` seluruh kartu memakai `"Populer"` + `"5,0"` di Beranda (mengabaikan `"Baru Terdaftar"` di `KosGridCard`).
- **Bukti**: [11_favorit_empty_share_enabled.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/11_favorit_empty_share_enabled.jpg), [04_filter_katalog_default_sync.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/04_filter_katalog_default_sync.jpg), [08_peta_map_unfiltered_overlap_pins.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/08_peta_map_unfiltered_overlap_pins.jpg), [21_emu_beranda_guest_populer_kos_nyaman_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/21_emu_beranda_guest_populer_kos_nyaman_blank.jpg)
- **Rekomendasi perbaikan**: Disable/hide tombol bagikan saat kosong, tambahkan padding bawah ekstra dalam `ScrollView` modal filter, samakan label tipe kos (`♂ Putra`, `♀ Putri`), dan letakkan `.shadow()` sebelum `.clip()`.

---

### UI-07 — Teks `"Dengan mendaftar..."` Muncul di Tab Masuk `AuthScreen` & Teks Syarat/Privasi Tidak Bisa Diklik
- **Judul**: Copywriting Pendaftaran Tetap Muncul di Tab Login & Tautan Legal Bukan Link Interaktif
- **Kategori**: UI-UX
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [AuthScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/auth/AuthScreen.kt)
- **Langkah reproduksi**: Buka tab **Masuk** pada `AuthScreen` di `emulator-5554`.
- **Expected result**: Tab Masuk menampilkan copy yang relevan dengan login serta tautan Syarat & Ketentuan / Kebijakan Privasi yang benar-benar bisa diklik.
- **Actual result**: Tab **Masuk** menampilkan `"Dengan mendaftar, Anda menyetujui Syarat & Ketentuan..."` tepat di atas tombol `"Masuk"`, dan kedua frasa tersebut hanyalah `Text` statis tanpa `clickable`.
- **Bukti**: [17_emu_auth_login_tab_syarat_mendaftar.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/17_emu_auth_login_tab_syarat_mendaftar.jpg)
- **Rekomendasi perbaikan**: Sesuaikan copy pada mode login/register dan hubungkan Syarat & Privasi ke modal/halaman dokumen resmi.

---

### UI-08 — Pin Peta Saling Menumpuk Tanpa Clustering & Kartu Peta Tetap Menampilkan `"Tersedia"` Hardcoded
- **Judul**: Marker Harga Pada Peta Saling Bertumpuk & Preview Card Peta Selalu Menulis `"Tersedia"`
- **Kategori**: UI-UX / Peta
- **Severity**: `LOW`
- **Status**: `CONFIRMED` *(penumpukan pin terlihat jelas di Peta)* / `SUSPECTED` *(hardcoded `"Tersedia"` saat kamar 0 terverifikasi di `MapScreen.kt:886`)*
- **Lokasi file dan baris kode**: [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L886), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L1244-L1346)
- **Langkah reproduksi**: Buka tab **Peta** pada `RR8T407DWXN` -> perhatikan pin `"650rb"` menumpuk di sisi kiri atas balon `"1,0jt"`.
- **Expected result**: Pin yang berdekatan dikelompokkan (`RadiusMarkerClusterer`) atau diberi offset agar tidak saling menutup, dan badge status mencerminkan `availableRooms > 0`.
- **Actual result**: Marker tanpa clustering menumpuk saat koordinat berdekatan/default; badge pratinjau kartu peta mematok teks `"Tersedia"`.
- **Bukti**: [08_peta_map_unfiltered_overlap_pins.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/08_peta_map_unfiltered_overlap_pins.jpg)
- **Rekomendasi perbaikan**: Tambahkan marker clustering serta ikat teks & warna status ke `kos.availableRooms`.

---

### UI-09 — Tombol Pencarian Sistem `"Terbaru"` (Recent Apps) Android Bentrok dengan Tombol Urutkan `"Terbaru"` di Katalog pada Pengujian UI Otomatis
- **Judul**: Label Aksesibilitas / Teks `"Terbaru"` pada Katalog Sama dengan Label Tombol Recent Apps Android Bahasa Indonesia
- **Kategori**: UI-UX / Testability (A11y)
- **Severity**: `INFO`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [CatalogScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/catalog/CatalogScreen.kt)
- **Langkah reproduksi**: Pada sistem Android berbahasa Indonesia, tombol Recent Apps memiliki `content-desc: "Terbaru"`; di `CatalogScreen`, tombol urutkan juga bertuliskan `"Terbaru"` dengan ikon deskripsi `"Urutkan"`.
- **Expected result**: Komponen sortir memakai label `contentDescription` / `testTag` yang spesifik agar otomasi QA & screen reader tidak ambigu.
- **Actual result**: Query UI sederhana `tapOn: "Terbaru"` menyentuh tombol sistem Recent Apps alih-alih tombol urutkan di Katalog sebelum diberi batasan posisi `above`.
- **Bukti**: Observasi interaksi Maestro pada `RR8T407DWXN` (sebelum pemakaian selector `above: { text: "Beranda" }`).
- **Rekomendasi perbaikan**: Tambahkan `Modifier.semantics { contentDescription = "Urutkan Katalog: $sortLabel" }` atau `testTag` unik pada tombol sortir.

---

### UI-10 — `HomeViewModel` Mengabaikan Parameter `typeFilter` dari Beranda, Tidak Ada `key` di Banyak `LazyColumn` Pemilik, & `OwnerViewModel.activities` Non-Reaktif
- **Judul**: Navigasi Kategori Beranda ke Katalog Tidak Meneruskan Filter & Daftar Owner Tanpa Stable Key
- **Kategori**: UI-UX / Performa
- **Severity**: `LOW`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [MainActivity.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L148-L156), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L242)
- **Langkah reproduksi**: Inspeksi `onNavigateToCatalog(typeFilter)` di `MainActivity` dan pemakaian `LazyColumn items(...)` di layar Owner.
- **Expected result**: Parameter filter diteruskan ke Katalog (atau dihapus jika tidak digunakan), list memakai `key`, dan `activities` diekspos via `StateFlow`.
- **Actual result**: `typeFilter` tidak digunakan saat menavigasi ke `Screen.Catalog.route`; `LazyColumn` di layar properti/kamar/kode/tagihan/chat tidak memiliki `key`.
- **Bukti**: Pembacaan langsung [MainActivity.kt#L148-L156](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/MainActivity.kt#L148-L156).
- **Rekomendasi perbaikan**: Tambahkan parameter opsional pada rute Katalog jika perlu, expose `activities` sebagai `StateFlow`, dan pasang `key = { it.id }` pada semua `LazyColumn`.

---

### UI-11 — Sisa Ikon/Tab Draft Tidak Aktif (`OwnerPropertiesScreen`) & Profil Tanpa Fallback Avatar Awal Nama
- **Judul**: Tab `"Draft (0)"` Selalu Kosong & Avatar Kosong Tampil Polos Putih di `UserProfileScreen`
- **Kategori**: UI-UX
- **Severity**: `LOW`
- **Status**: `CONFIRMED` *(lingkaran avatar putih polos tanpa inisial/ikon terbukti live pada `UserProfileScreen` akun baru `QA Owner Uji` & `QA Tenant Uji`; tab `Draft (0)` di `OwnerPropertiesScreen` teruji selalu 0)*
- **Lokasi file dan baris kode**: `OwnerPropertiesScreen.kt:101-105, 266-270`, [UserProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L331-L355)
- **Langkah reproduksi**: Daftarkan akun baru (`QA Owner Uji` atau `QA Tenant Uji`) dan buka `UserProfileScreen`, atau buka tab `Draft (0)` di `OwnerPropertiesScreen`.
- **Expected result**: Avatar kosong menampilkan ikon/inisial profil (seperti `"Q"` di `TenantDashboardScreen`); tab `Draft` terhubung ke status draft Firestore.
- **Actual result**: `UserProfileScreen` menggambar lingkaran putih kosong polos saat `avatarUrl` kosong (`23_...`, `46_...`) dan menyimpan file `avatar_cam_*.jpg` sementara tanpa dihapus; `Draft` di `OwnerPropertiesScreen` selalu 0.
- **Bukti**: [23_emu_qa_owner_registered_profile_sync08.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/23_emu_qa_owner_registered_profile_sync08.jpg), [46_emu_seeker_profile_tenant_sync08.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/46_emu_seeker_profile_tenant_sync08.jpg), [UserProfileScreen.kt#L331-L355](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L331-L355)
- **Rekomendasi perbaikan**: Berikan fallback ikon `Icons.Default.Person` atau inisial, hapus berkas sementara kamera setelah upload, dan hubungkan status draft nyata.

---

### UI-12 — Argumen Navigasi (`kosId`, `chatId`, `propertyId`, `roomId`, `invoiceId`) Tidak Di-URL-Encode di `Screen.kt`
- **Judul**: Interpolasi Langsung Parameter Rute Navigasi Berisiko Crash Jika ID Mengandung Karakter Khusus/Spasi/Kosong
- **Kategori**: UI-UX / Navigasi
- **Severity**: `LOW`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [Screen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/navigation/Screen.kt#L22-L55)
- **Langkah reproduksi**: Panggil `createRoute()` dengan string mengandung `/`, `?`, atau string kosong `""`.
- **Expected result**: Semua parameter rute di-encode dengan `Uri.encode(...)` atau divalidasi tidak kosong sebelum navigasi.
- **Actual result**: Interpolasi mentah `"detail/$kosId"` berpotensi memecah route matching Navigation Compose atau melempar `IllegalArgumentException`.
- **Bukti**: Pembacaan langsung [Screen.kt#L22-L55](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/navigation/Screen.kt#L22-L55).
- **Rekomendasi perbaikan**: Gunakan `Uri.encode(id)` pada builder rute (atau hindari ID non-alfanumerik) dan cegah navigasi bila ID kosong.

---

### UI-13 — Cacat Layout & Copy Pemilik (`OwnerInviteCode` Overlap, Step 3 Hilang `Bank Jatim` & Checkbox Pre-Checked, & Copy Tertukar Pemilik–Penghuni)
- **Judul**: Tombol Sticky Menutupi Banner Peringatan, Opsi `"Bank Jatim"` Terpotong, Checkbox Pre-Checked, & Copy Obrolan Terbalik
- **Kategori**: UI-UX / Copywriting
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [OwnerInviteCodeScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerInviteCodeScreen.kt#L557-L585), [OwnerRegisterStep3Screen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerRegisterStep3Screen.kt#L88-L99), [OwnerRegisterStep3Screen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerRegisterStep3Screen.kt#L251), [OwnerChatListScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerChatListScreen.kt#L531), [OwnerChatDetailScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerChatDetailScreen.kt#L182-L183), [OwnerPropertiesScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerPropertiesScreen.kt#L467-L485)
- **Langkah reproduksi**:
  1. Buka `OwnerRegisterStep3Screen` -> cek chip bank dan status awal checkbox syarat pernyataan.
  2. Buka `OwnerInviteCodeScreen` -> scroll ke paling bawah dan perhatikan kotak peringatan terhadap tombol `"Buat Kode Undangan"`.
  3. Buka `OwnerChatListScreen`, ketuk `Chat Penghuni -> QA Tenant Uji`, dan periksa `OwnerPropertiesScreen` saat 0 properti.
- **Expected result**: Seluruh opsi bank (`Bank Jatim`) tampil; checkbox persetujuan awal harus tidak tercentang; elemen terbawah tidak tertindih tombol melayang; teks di layar Pemilik ditujukan ke Pemilik (bukan Pencari/Penghuni); dan empty state 0 properti tidak berbunyi pencarian kata kunci kosong.
- **Actual result**: `OwnerRegisterStep3Screen.kt:251` memanggil `bankOptions.take(4)` sehingga **`"Bank Jatim"` tidak pernah tampil** sementara `isAgreed` sudah tercentang default (`25_...`); `OwnerInviteCodeScreen` menumpuk tombol sticky di atas banner peringatan bawah (`28_...`); `OwnerChatListScreen` menulis `"obrolan dengan pemilik kos"` (`33_...`) dan `OwnerChatDetailScreen` menampilkan quick-reply pencari `"Minta Share Lokasi"` / `"Jadwalkan Survei Besok"` di UI Pemilik (`48_...`); serta `OwnerPropertiesScreen` menulis `"Tidak ada kos yang sesuai dengan kata kunci ''."` saat daftar kosong.
- **Bukti**: [25_emu_owner_reg_step3_no_bank_jatim_prechecked.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/25_emu_owner_reg_step3_no_bank_jatim_prechecked.jpg), [28_emu_owner_invite_code_overlap_sticky_btn.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/28_emu_owner_invite_code_overlap_sticky_btn.jpg), [33_emu_owner_chat_list_tenant_copy.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/33_emu_owner_chat_list_tenant_copy.jpg), [48_emu_owner_chat_room_wrong_kos_and_chips.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/48_emu_owner_chat_room_wrong_kos_and_chips.jpg)
- **Rekomendasi perbaikan**: Render seluruh 5 bank dengan `FlowRow`/grid, set default `OwnerRegistrationData.isAgreed = false`, tambah bottom spacer di `OwnerInviteCodeScreen`, perbaiki copy Pemilik vs Penghuni, dan bedakan empty state properti vs hasil pencarian kosong.

---

## 8. Daftar Error, Performa, Memori, & Logcat

### ERR-01 — Kebocoran Lifecycle `OSMDroid MapView`, Churn Marker/Bitmap Setiap Rekomposisi, & Jank Berat di Logcat (`Davey! 2,8 detik`, 30–155 Frame Terlewati)
- **Judul**: Frame Drops Parah pada UI Thread (`Davey! 708ms–2809ms` & `Skipped 155 frames`) dan Kebocoran `MapView`
- **Kategori**: Error / Performa / Memory Leak
- **Severity**: `HIGH`
- **Status**: `CONFIRMED` *(frame drops, GC pause, & duplicate fetches terbukti di Logcat kedua device; leak lifecycle `MapView` terverifikasi di kode)*
- **Lokasi file dan baris kode**: [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L448-L481), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L1244-L1347), `HomeScreen.kt:98-105`, `OwnerAddPropertyScreen.kt:269-283`, `OwnerEditPropertyScreen.kt:356-370`, `OwnerRegisterStep2Screen.kt:272-286`
- **Langkah reproduksi**: Buka **Beranda** -> **Katalog** -> **Peta** -> ketuk **Filter** sambil memantau `adb logcat`.
- **Expected result**: Render UI stabil < 16ms per frame, `MapView` dipasangi `onResume`/`onPause`/`onDetach`, asset tidak di-scan ulang di Main Thread, dan fetch Firestore hanya terjadi sekali sesuai siklus hidup data.
- **Actual result**: Logcat `RR8T407DWXN` (`PID 10278`) merekam puluhan `Davey! duration=708ms` hingga `2809ms` serta `I/Choreographer: Skipped 155 frames!`, `133 frames!`, `108 frames!`, `89 frames!`, dan emulator (`PID 2387`) merekam `143 frames!` & `95 frames!` serta `SystemUI ANR` saat start awal emulator. Selain itu `PropertyRepository: Fetching properties from Firebase Firestore...` dipanggil **2–3 kali berturut-turut** di setiap perpindahan layar; `MapView` pada 4 layar peta tidak pernah melepas listener/overlay (`onDetach()`) sehingga bocor bersama alokasi bitmap `ARGB_8888` per marker; `HomeScreen`/`MapScreen` juga memanggil `context.assets.list("")` sinkron di Main Thread.
- **Bukti**: [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt) & [logcat_emulator_pid2387.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_pid2387.txt).
- **Rekomendasi perbaikan**: Pasang `DisposableEffect(lifecycleOwner)` untuk `onResume`/`onPause`/`onDetach` semua `MapView`; cache drawable marker peta & hanya perbarui marker jika `kosPins`/`selectedKos` berubah; pindahkan decoding gambar/asset keluar Main Thread (gunakan Coil/`Dispatchers.IO`); serta deduplikasi `loadProperties()` memakai cache shared di `PropertyRepository`.

---

### ERR-02 — Pemanggilan Sinkron `Geocoder.getFromLocationName` (Deprecated) di Main Thread
- **Judul**: Pencarian Alamat Peta Memblokir UI Main Thread dan Memicu Risiko ANR
- **Kategori**: Error / Performa
- **Severity**: `HIGH`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L278-L295), [MapScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/map/MapScreen.kt#L1221-L1239)
- **Langkah reproduksi**: Cari alamat bebas yang tidak ada di `KNOWN_LOCATIONS` (mis. `"Jl. Sudirman Surabaya"`) dari bar pencarian Peta saat jaringan melambat.
- **Expected result**: Geocoding dijalankan di `Dispatchers.IO` menggunakan `Geocoder.GeocodeListener` pada API 33+.
- **Actual result**: `resolveLocationPoint()` memanggil `Geocoder(context).getFromLocationName(query, 1)` langsung di callback klik UI (Main Thread).
- **Bukti**: Laporan audit kode subagen pada `MapScreen.kt:1221-1239`.
- **Rekomendasi perbaikan**: Pindahkan geocoding ke coroutine `Dispatchers.IO` dan gunakan `GeocodeListener` pada API >= 33.

---

### ERR-03 — Kebocoran `HttpURLConnection`, Risiko `OutOfMemoryError` di `ImageUploadHelper`, & `CancellationException` Tertelan
- **Judul**: Koneksi HTTP Tidak Pernah Di-`disconnect()`, Dekode Bitmap Tanpa `inSampleSize`, dan Pembatalan Coroutine Tertelan
- **Kategori**: Error / Memori / Async
- **Severity**: `MEDIUM`
- **Status**: `CONFIRMED` *(tertelannya `CancellationException` terbukti live di Logcat `logcat_emulator_qa_owner_tenant.txt` baris `31186-31187` sebagai `E PropertyRepository: Error connecting to Firestore: Job was cancelled`; `HttpURLConnection`/`BitmapFactory` terverifikasi di kode)*
- **Lokasi file dan baris kode**: [ImageUploadHelper.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L42-L105), [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L72-L118), [PropertyRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/PropertyRepository.kt#L190-L195), [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L136-L475), [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L320-L1540)
- **Langkah reproduksi**:
  1. Buat properti kos baru lalu berpindah layar dengan cepat pada sesi Pemilik -> amati Logcat `PropertyRepository` (`17:48:24.050`).
  2. Unggah foto kamera beresolusi tinggi (12MP+) atau batalkan coroutine saat proses `signIn` Firestore sedang berjalan.
- **Expected result**: Subsampling dengan `inSampleSize`, daur ulang `originalBitmap`, `conn.disconnect()` di `finally`, dan rethrow `CancellationException` (tidak dicatat sebagai error koneksi Firestore atau menambah gagal login).
- **Actual result**: Pada sesi live Pemilik di `emulator-5554`, perpindahan layar mencatat `E PropertyRepository: Error connecting to Firestore: Job was cancelled` / `kotlinx.coroutines.JobCancellationException` (`logcat_emulator_qa_owner_tenant.txt:31186-31187`); selain itu di kode `BitmapFactory.decodeStream` memuat bitmap resolusi penuh tanpa `inSampleSize`, `conn.disconnect()` absen, dan `AuthRepository.signIn()` dapat menangkap `CancellationException` lalu menambah hitungan gagal login perangkat.
- **Bukti**: [logcat_emulator_qa_owner_tenant.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_qa_owner_tenant.txt), [ImageUploadHelper.kt#L45-L102](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/core/util/ImageUploadHelper.kt#L45-L102), dan [AuthRepository.kt#L72-L104](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L72-L104).
- **Rekomendasi perbaikan**: Implementasikan dua-pass `inJustDecodeBounds` + `inSampleSize`, tutup stream/koneksi pada blok `finally`, dan tambahkan `if (e is CancellationException) throw e` pada fungsi `suspend`.

---

### ERR-04 — Potensi Crash `ActivityNotFoundException` pada Intent WhatsApp / `geo:` / `tel:`
- **Judul**: Intent Eksternal WhatsApp, Google Maps, Dialer, & Chooser Tanpa Penanganan `ActivityNotFoundException`
- **Kategori**: Error / Crash
- **Severity**: `MEDIUM`
- **Status**: `SUSPECTED`
- **Lokasi file dan baris kode**: [DetailKosScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/detail/DetailKosScreen.kt#L355-L793), [UserProfileScreen.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L506-L510), `TenantLoginScreen.kt:477`, `TenantDashboardScreen.kt:757`, `TenantHousingInfoScreen.kt:565`, `OwnerProfileScreen.kt:403`, `OwnerChatDetailScreen.kt:372`
- **Langkah reproduksi**: Ketuk `"Hubungi Pemilik"`, `"Pusat Bantuan & FAQ"`, atau `"Buka Peta"` pada device/emulator tanpa browser, WhatsApp, atau aplikasi peta terpasang.
- **Expected result**: Aplikasi menampilkan pesan ramah bila aplikasi target tidak ditemukan.
- **Actual result**: `context.startActivity(...)` akan langsung crash dengan `ActivityNotFoundException`.
- **Bukti**: Pembacaan langsung [UserProfileScreen.kt#L506-L510](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/profile/UserProfileScreen.kt#L506-L510) dan laporan subagen.
- **Rekomendasi perbaikan**: Bungkus seluruh `startActivity()` dengan `try { ... } catch (e: ActivityNotFoundException)` dan tampilkan `Toast`.

---

### ERR-05 — Peringatan `OnBackInvokedCallback` Non-Aktif & `X-Firebase-Locale null` di Logcat
- **Judul**: Peringatan Predictive Back Gesture & Header Locale Firebase Null di Logcat
- **Kategori**: Error / Peringatan Logcat
- **Severity**: `LOW`
- **Status**: `CONFIRMED`
- **Lokasi file dan baris kode**: [AndroidManifest.xml](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/AndroidManifest.xml#L9-L16)
- **Langkah reproduksi**: Amati logcat pada `RR8T407DWXN` (`PID 10278`) & `emulator-5554` (`PID 2387`) saat membuka/menutup layar.
- **Expected result**: Manifest mendukung `android:enableOnBackInvokedCallback="true"` (wajib bertahap pada Android 14/15 `targetSdk = 35`).
- **Actual result**: Logcat berulang mencatat `W/OnBackInvokedCallback: Set 'android:enableOnBackInvokedCallback="true"' in the application manifest` dan `W/System: Ignoring header X-Firebase-Locale because its value was null.` (karena inisialisasi auth belum menyetel bahasa hingga reset password dipanggil).
- **Bukti**: [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt) & [logcat_emulator_pid2387.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_pid2387.txt).
- **Rekomendasi perbaikan**: Tambahkan `android:enableOnBackInvokedCallback="true"` di `AndroidManifest.xml` setelah memastikan seluruh navigasi balik (`BackHandler`) aman, dan atur `firebaseAuth.setLanguageCode("id")` saat startup DI jika diperlukan.

---

## 9. Screenshot Bukti & Indeks Log

Seluruh berkas tersimpan di folder [QA_EVIDENCE/](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/INDEX.md).

### A. Perangkat Fisik Android (`RR8T407DWXN` — Logged-in Seeker `Ferdinand`)

| File Bukti | Layar / Kondisi Uji | Temuan Terkait |
| :--- | :--- | :--- |
| [01_beranda_home.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/01_beranda_home.jpg) | Beranda awal & 4 ikon kategori `.webp` | Kartu menampilkan `"Populer"` & `"5,0"` |
| [02_profil_clipped_switch_button.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/02_profil_clipped_switch_button.jpg) | Profil sebelum di-scroll | `UI-02` (tombol terpotong navbar), `SYNC-08` (`"Kos Putra Mandiri Kamar 02"`), `UI-05` |
| [03_katalog_list_missing_type_badge.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/03_katalog_list_missing_type_badge.jpg) | Katalog awal (`5 kos`) | `UI-03` (`Kos Mahall` tanpa badge tipe), `SYNC-04` (`5,0 (18)`) |
| [04_filter_katalog_default_sync.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/04_filter_katalog_default_sync.jpg) | Modal Filter Katalog | `BUG-09` (`max = 2.000.000`), `UI-06` (`Tip` terpotong, `♂ Putra` vs `Putri`) |
| [05_filter_wifi_cepat_stale_badge_5_kos.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/05_filter_wifi_cepat_stale_badge_5_kos.jpg) | Filter `"WiFi Cepat"` terpilih | `BUG-09` (tombol tetap bertuliskan `(5 Kos)`) |
| [06_katalog_wifi_cepat_0_kos_mismatch.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/06_katalog_wifi_cepat_0_kos_mismatch.jpg) | Hasil terapkan `"WiFi Cepat"` | `BUG-03` (mengembalikan `0 kos`) |
| [07_katalog_termurah_kos_nyaman_blank_image.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/07_katalog_termurah_kos_nyaman_blank_image.jpg) | Katalog sortir `"Termurah"` | `SYNC-09` (gambar `"Kos Nyaman"` kosong), `UI-03` |
| [08_peta_map_unfiltered_overlap_pins.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/08_peta_map_unfiltered_overlap_pins.jpg) | Peta awal dengan chip `"Kartoharjo"` | `BUG-01` (tak tersaring), `UI-08` (pin bertumpuk), `UI-06` (`Manguharj...`) |
| [09_peta_urutkan_opens_filter_sheet.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/09_peta_urutkan_opens_filter_sheet.jpg) | Hasil klik `"Urutkan"` di Peta | `BUG-01` (membuka `"Filter Katalog"`) |
| [10_peta_after_filter_preview_disappears.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/10_peta_after_filter_preview_disappears.jpg) | Peta setelah filter `"Putri"` | `BUG-01` (pin Campur masih tampil, bar counter/urutkan hilang) |
| [11_favorit_empty_share_enabled.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/11_favorit_empty_share_enabled.jpg) | Favorit kosong (`Semua 0`) | `UI-06` (ikon Bagikan aktif & sedikit tertekan di tepi kanan) |
| [12_detail_kos_mahall_hardcoded_facilities.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/12_detail_kos_mahall_hardcoded_facilities.jpg) | Detail `"Kos Mahall"` atas | `UI-03` (`♂ Kos Putra`), `UI-04` (fasilitas hardcoded & `Bebas Air`) |
| [13_detail_kos_mahall_4kosong_green_terisi.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/13_detail_kos_mahall_4kosong_green_terisi.jpg) | Detail `"Kos Mahall"` daftar kamar | `SYNC-04` (`4 Kosong` vs 2 tersedia), `UI-04` (pil `"Terisi"` hijau) |
| [14_profil_scrolled_bottom.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/14_profil_scrolled_bottom.jpg) | Profil di-scroll ke bawah | `UI-05` (`Informasi Akun` & `Riwayat Pengajuan` mati), `SYNC-08` |
| [logcat_pid10278.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_pid10278.txt) | Logcat Android `PID 10278` (534 baris) | `BUG-06`, `ERR-01`, `ERR-05`, `SEC-10`, `SEC-13` |

### B. Emulator Android (`emulator-5554` — Guest Mode, API 35)

| File Bukti | Layar / Kondisi Uji | Temuan Terkait |
| :--- | :--- | :--- |
| [15_emu_katalog_white_statusbar_kos_seto_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/15_emu_katalog_white_statusbar_kos_seto_blank.jpg) | Katalog pada emulator | `UI-01` (status bar putih), `SYNC-09` (`Kos Seto Rawon` & `Kos Nyaman` kosong) |
| [16_emu_guest_profile_akses_terbatas.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/16_emu_guest_profile_akses_terbatas.jpg) | `GuestProfileScreen` | `UI-01` (status bar putih-di-atas-putih) |
| [17_emu_auth_login_tab_syarat_mendaftar.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/17_emu_auth_login_tab_syarat_mendaftar.jpg) | `AuthScreen` tab `Masuk` | `UI-07` (`"Dengan mendaftar..."` di tab Masuk, status bar putih) |
| [18_emu_auth_forgot_password_back_overlap.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/18_emu_auth_forgot_password_back_overlap.jpg) | Modal `"Lupa Kata Sandi"` | `UI-01` (panah Back bertumpuk langsung dengan jam `2:10`) |
| [19_emu_auth_register_password_checklist.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/19_emu_auth_register_password_checklist.jpg) | `AuthScreen` tab `Daftar` | Validasi dinamis persyaratan kata sandi |
| [20_emu_auth_register_8digit_phone_accepted.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/20_emu_auth_register_8digit_phone_accepted.jpg) | Uji validasi Daftar `81234567` + `abc` | `BUG-10` (nomor HP lokal 8 digit lolos ke tahap validasi sandi) |
| [21_emu_beranda_guest_populer_kos_nyaman_blank.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/21_emu_beranda_guest_populer_kos_nyaman_blank.jpg) | Beranda Guest | `SYNC-09` (`Kos Nyaman` kosong), `UI-06` (semua `"Populer"`) |
| [22_emu_beranda_harga_bersahabat_wrong_empty_msg.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/22_emu_beranda_harga_bersahabat_wrong_empty_msg.jpg) | Beranda setelah ketuk `"Harga Bersahabat"` | `BUG-04` (pesan salah `"Belum ada kos terdaftar di Madiun"`) |
| [logcat_emulator_pid2387.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_pid2387.txt) | Logcat Emulator `PID 2387` (179 baris) | `BUG-06`, `ERR-01`, `ERR-05` |

### C. Emulator Android (`emulator-5554` — Sesi QA Pemilik, Penghuni, Auth E2E, & Offline)

| File Bukti | Layar / Kondisi Uji | Temuan Terkait |
| :--- | :--- | :--- |
| [23_emu_qa_owner_registered_profile_sync08.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/23_emu_qa_owner_registered_profile_sync08.jpg) | Profil akun baru `QA Owner Uji` | `SYNC-08` (`Kos Putra Mandiri Kamar 02`), `UI-11` (avatar putih polos) |
| [24_emu_owner_onboarding_white_statusbar.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/24_emu_owner_onboarding_white_statusbar.jpg) | `OwnerOnboardingScreen` | `UI-01` (status bar putih di atas latar terang) |
| [25_emu_owner_reg_step3_no_bank_jatim_prechecked.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/25_emu_owner_reg_step3_no_bank_jatim_prechecked.jpg) | `OwnerRegisterStep3Screen` | `UI-13` (tanpa `"Bank Jatim"`, checkbox tercentang otomatis) |
| [26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg) | Dashboard Pemilik awal (`Kos Melati Uji`) | `BUG-12` (`Campur -> Kos Putra`), `SYNC-05` (KPI `8`, Tagihan `5`) |
| [27_emu_owner_add_property_simpan_kamar_label.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/27_emu_owner_add_property_simpan_kamar_label.jpg) | Bawah `Tambah Properti` | `BUG-08` (tombol berlabel `"Simpan Kamar"`) |
| [28_emu_owner_invite_code_overlap_sticky_btn.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/28_emu_owner_invite_code_overlap_sticky_btn.jpg) | `OwnerInviteCodeScreen` | `UI-13` (banner peringatan tertumpuk tombol sticky) |
| [29_emu_owner_rooms_kos_dua_added.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/29_emu_owner_rooms_kos_dua_added.jpg) | `OwnerRoomsScreen` pasca tambah kamar | `SYNC-03` (`Kamar 03 QA` `KOS-03-L9LV`) |
| [30_emu_owner_edit_room_perbaikan.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/30_emu_owner_edit_room_perbaikan.jpg) | `OwnerEditRoomScreen` status `"Perbaikan"` | `SYNC-05` (`Perbaikan` keliru dihitung `Terisi: 1`) |
| [31_emu_owner_bug08_kelola_wrong_property.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/31_emu_owner_bug08_kelola_wrong_property.jpg) | Klik `"Kelola"` Properti #2 | `BUG-08` (tetap membuka `[QA TEST] Kos Dua Uji`, `kosId` diabaikan) |
| [32_emu_owner_invoices_mock12_dead_verify.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/32_emu_owner_invoices_mock12_dead_verify.jpg) | `OwnerInvoicesScreen` awal | `SYNC-07` (`Lunas: 12`, empty), `UI-05` (`Verifikasi Pembayaran` mati) |
| [33_emu_owner_chat_list_tenant_copy.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/33_emu_owner_chat_list_tenant_copy.jpg) | `OwnerChatListScreen` | `UI-13` (copy salah `"obrolan dengan pemilik kos"`) |
| [34_emu_owner_profile_nik_plaintext_wrong_addr.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/34_emu_owner_profile_nik_plaintext_wrong_addr.jpg) | `OwnerProfileScreen` | `SEC-06` (NIK terbuka), `SYNC-10` (alamat properti menggantikan domisili) |
| [35_emu_owner_dashboard_cold_restart_kos_campur.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/35_emu_owner_dashboard_cold_restart_kos_campur.jpg) | Dashboard pasca cold restart | `BUG-12` (`Kos Campur` baru tampil usai restart), `AppMode.OWNER` persisten |
| [36_emu_owner_dashboard_relogin_desync.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/36_emu_owner_dashboard_relogin_desync.jpg) | Dashboard pasca Logout->Re-login | `SYNC-02` (`Total Properti: 1` vs `"Belum Ada Kos Terdaftar"`) |
| [37_emu_owner_tambah_kos_opens_tambah_kamar.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/37_emu_owner_tambah_kos_opens_tambah_kamar.jpg) | Hasil ketuk `"Tambah Kos Baru"` | `BUG-08` (membuka halaman `Tambah Kamar`) |
| [38_emu_tenant_login_invite_code.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/38_emu_tenant_login_invite_code.jpg) | `TenantLoginScreen` | Klaim kode kamar nyata `KOS-01-YPEG` (`BLK-04`) |
| [39_emu_tenant_dashboard_mock_data.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/39_emu_tenant_dashboard_mock_data.jpg) | `TenantDashboardScreen` | `SYNC-07` (`Kos KOSIN` & `Rp 750.000` mock meski kode Rp 850.000) |
| [40_emu_tenant_bills_mock.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/40_emu_tenant_bills_mock.jpg) | `TenantBillsScreen` | `SYNC-07`, `BUG-15` (`Oktober 2026: Berhasil` bertentangan dgn Riwayat) |
| [41_emu_tenant_housing_info_duplicate_parkir.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/41_emu_tenant_housing_info_duplicate_parkir.jpg) | `TenantHousingInfoScreen` | `BUG-15` (chip `"Parkir"` ganda & `"Pemilik Kos Putra Mandiri"` mock) |
| [42_emu_tenant_complaint_mock_dialog.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/42_emu_tenant_complaint_mock_dialog.jpg) | `TenantComplaintScreen` | `SYNC-07` (dialog `"Pengaduan Terkirim!"` tanpa tulis Firestore) |
| [43_emu_tenant_profile_hardcoded_security.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/43_emu_tenant_profile_hardcoded_security.jpg) | `TenantProfileScreen` | `BUG-15`, `SEC-09`, `SYNC-07` (`Kos KOSIN` & info keamanan palsu) |
| [44_emu_tenant_cold_restart_mode_persisted.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/44_emu_tenant_cold_restart_mode_persisted.jpg) | Cold restart di `AppMode.TENANT` | `SYNC-08` (mode Penghuni bertahan pasca restart) |
| [45_emu_detail_kos_melati_still_4kosong.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/45_emu_detail_kos_melati_still_4kosong.jpg) | `DetailKosScreen` `[QA TEST] Kos Melati Uji` | `SYNC-04` (masih `"4 Kosong"` meski `KOS-01-YPEG` terisi), `UI-01` |
| [46_emu_seeker_profile_tenant_sync08.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/46_emu_seeker_profile_tenant_sync08.jpg) | `UserProfileScreen` akun `QA Tenant Uji` | `SYNC-08` (`"Kos KOSIN Kamar 01"` & tombol Kelola Kos terlihat), `UI-11` |
| [47_emu_owner_rooms_tenant_synced_and_10rooms.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/47_emu_owner_rooms_tenant_synced_and_10rooms.jpg) | `OwnerRoomsScreen` pasca klaim penghuni | `Dihuni: QA Tenant Uji` tersinkron; `SYNC-03`/`SYNC-05` (`10` kamar yatim+mock) |
| [48_emu_owner_chat_room_wrong_kos_and_chips.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/48_emu_owner_chat_room_wrong_kos_and_chips.jpg) | `OwnerChatRoomScreen` dgn `QA Tenant Uji` | `SYNC-07` (`Kos Putra Mandiri - Kamar 01`), `UI-13` (chip `"Minta Share Lokasi"`) |
| [49_emu_owner_invoices_after_tenant_joined.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/49_emu_owner_invoices_after_tenant_joined.jpg) | `OwnerInvoicesScreen` pasca klaim penghuni | `SYNC-07` (tetap `"Kos Putra Mandiri"`, `Lunas: 12`, tanpa tagihan penghuni) |
| [50_emu_owner_dashboard_cold_restart_tenant_synced.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/50_emu_owner_dashboard_cold_restart_tenant_synced.jpg) | Dashboard pasca restart (penghuni aktif) | `Tersedia: 3 | Terisi: 1` & KPI `1` tersinkron; `SYNC-05` (`Tagihan: 5` tetap mock) |
| [51_emu_auth_forgot_password_sent.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/51_emu_auth_forgot_password_sent.jpg) | `Lupa Kata Sandi` (`qa.owner.1128a`) | `BLK-02`, `SEC-12` (Email Enumeration Protection server aktif) |
| [52_emu_auth_forgot_password_offline_error.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/52_emu_auth_forgot_password_offline_error.jpg) | `Lupa Kata Sandi` saat Mode Pesawat | `BLK-05` (pesan `"Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."`) |
| [53_emu_auth_lockout_5x_disabled_masuk.jpg](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/53_emu_auth_lockout_5x_disabled_masuk.jpg) | `AuthScreen` pasca 5x salah sandi | `BLK-01`, `SEC-08` (tombol `"Masuk"` terkunci `enabled = false` + pesan pembatasan) |
| [logcat_emulator_qa_owner_tenant.txt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/QA_EVIDENCE/logcat_emulator_qa_owner_tenant.txt) | Logcat sesi QA lengkap (`102.537` baris) | `SEC-03` (`L83677-83678`), `SEC-08` (`L101912`), `SEC-10`, `ERR-03` (`L31186-31187`) |

---

## 10. Ringkasan Langkah Reproduksi Prioritas (`CRITICAL` & `HIGH`)

1. **Reproduksi `BUG-01` (Filter Peta + Urutkan)**: Buka tab *Peta* -> ketuk *"Urutkan"* -> lihat judul *"Filter Katalog"* -> pilih *"Putri"* -> ketuk *"Terapkan Filter"* -> verifikasi pin *Campur* tidak berubah, sedangkan panel jumlah & tombol *"Urutkan"* hilang.
2. **Reproduksi `BUG-03` (Filter Fasilitas 0 Hasil)**: Buka tab *Katalog* -> pastikan kartu menampilkan chip `"Wi-Fi"` -> ketuk tombol filter -> pilih `"WiFi Cepat"` (tombol tetap bertuliskan `(5 Kos)`) -> ketuk *"Terapkan Filter"* -> muncul *"Menampilkan 0 kos"* / *"Kos Tidak Ditemukan"*.
3. **Reproduksi `BUG-04` (Pesan Kosong Beranda)**: Buka tab *Beranda* -> pastikan 4 kos tampil -> ketuk kategori *"Harga Bersahabat"* -> muncul pesan *"Belum ada kos terdaftar di Madiun. Daftarkan kos Anda sekarang!"*.
4. **Reproduksi `SYNC-04` & `UI-04` (Detail Kamar Palsu & Pil Hijau)**: Buka *"Kos Mahall"* di Katalog -> amati tidak ada badge *"Putra"*; di Detail amati badge *"♂ Kos Putra"*, fasilitas hardcoded, header *"4 Kosong"*, serta `"Kamar A3"` & `"Kamar A4"` bertuliskan *"Terisi"* dengan latar hijau; juga setelah klaim `KOS-01-YPEG` pada properti uji, Detail tetap menulis *"4 Kosong"*.
5. **Reproduksi `BUG-08` & `SYNC-02` / `SYNC-03` (Navigasi & State Pemilik)**: Daftarkan 2 kos -> ketuk `"Kelola"` pada properti ke-2 (tetap membuka properti ke-1) -> hapus properti ke-2 (3 kamarnya tertinggal bersama 3 `defaultRooms` menjadi 10 kamar) -> Logout Pemilik & Login kembali -> Dashboard menunjukkan `Total Properti: 1` & `"Belum Ada Kos Terdaftar"`, ketuk `"Tambah Kos Baru"` -> terbuka **`Tambah Kamar`**.
6. **Reproduksi `SYNC-07` & `BUG-15` (Mock Data & Kontradiksi Penghuni)**: Klaim kode nyata kamar `Rp 850.000` di `TenantLoginScreen` -> buka Dashboard/Tagihan/Info Hunian/Profil Penghuni -> seluruhnya tetap tampil `"Kos KOSIN"` & `"Rp 750.000"`, `Oktober 2026` tampil `Berhasil` vs `Tertunda` di Riwayat, chip `"Parkir"` tampil ganda, dan tombol `"Pesan"` membuka Chrome.
7. **Reproduksi `SEC-03` & `SEC-08` (Offline Login Plaintext Bypass & Lockout 5x)**: Login 1x -> Logout -> nyalakan Mode Pesawat -> login ulang akun terdaftar (tetap masuk `QA Owner Uji` tanpa Firebase Auth!) -> Logout & matikan Mode Pesawat -> masukkan password salah 5x -> tombol `"Masuk"` terkunci dengan ikon gembok.
8. **Reproduksi `SEC-01`, `SEC-02`, `SEC-04` (Verifikasi Kode / Staging Khusus)**: Uji di staging terisolasi untuk backdoor `demo.owner@test.com` (`AuthRepository.kt:86`), klaim kode sintetis `KOS-99-TEST` (`OwnerViewModel.kt:1435`), dan inspeksi ekstraksi DataStore.

---

## 11. Severity & Prioritas Perbaikan

| Prioritas | Severity Target | Daftar ID Temuan | Alasan Bisnis & Risiko |
| :---: | :--- | :--- | :--- |
| **P0 (Blocker Rilis)** | `CRITICAL` | `SEC-01`, `SEC-02`, `SEC-03`, `SEC-04`, `BUG-01`, `BUG-02`, `SYNC-01` | Membuka akses akun/pemilik tanpa password & tembus offline tanpa server (`SEC-03`), pembajakan kamar via kode buatan, kebocoran password plaintext, serta kegagalan fungsi inti pencarian Peta, Detail kos, dan Pengajuan Minat. |
| **P1 (Wajib Sprint Ini)** | `HIGH` | `SEC-05`, `SEC-06`, `SEC-07`, `SEC-08`, `SEC-09`, `BUG-03`, `BUG-04`, `BUG-05`, `BUG-06`, `BUG-07`, `BUG-08`, `SYNC-02`, `SYNC-03`, `SYNC-04`, `SYNC-05`, `SYNC-06`, `SYNC-07`, `UI-01`, `ERR-01`, `ERR-02` | Eksposur KTP/NIK/rekening via ImgBB & backup, rute rusak Pemilik (`BUG-08`), state kosong/yatim pasca logout & hapus properti (`SYNC-02`/`03`), desinkronisasi total Penghuni–Tagihan–Pemilik (`SYNC-05`/`07`), filter `0 kos`, serta jank/leak UI parah & status bar tak terbaca di Android 15. |
| **P2 (Menengah)** | `MEDIUM` | `SEC-10`, `SEC-11`, `SEC-12`, `BUG-09`, `BUG-10`, `BUG-11`, `BUG-12`, `BUG-15`, `SYNC-08`, `SYNC-09`, `SYNC-10`, `UI-02`, `UI-03`, `UI-04`, `UI-05`, `UI-06`, `UI-07`, `UI-13`, `ERR-03`, `ERR-04` | Kebocoran PII di Logcat & APK tanpa obfuskasi, badge `"Campur"` tertukar `"Putra"`, kontradiksi tagihan & duplikasi UI Penghuni/Pemilik, dead controls (`Pesan` ke Chrome, `Verifikasi Pembayaran`), gambar kosong, serta potensi crash intent/OOM. |
| **P3 (Hygiene / Backlog)** | `LOW` / `INFO` | `SEC-13`, `SEC-14`, `SEC-15`, `BUG-13`, `BUG-14`, `UI-08`, `UI-09`, `UI-10`, `UI-11`, `UI-12`, `ERR-05` | Pengerasan manifest (`network_security_config`, izin lokasi, predictive back), pembersihan DTO legacy, marker clustering peta, avatar fallback, dan App Check. |

---

## 12. Rekomendasi Perbaikan Terstruktur

*(Laporan ini disusun hanya sebagai hasil audit. Belum ada kode aplikasi atau konfigurasi Firebase yang diubah.)*

1. **Fase 1 — Penutupan Celah Keamanan Kritis (`P0`)**:
   - Hapus backdoor email substring di [AuthRepository.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/repository/AuthRepository.kt#L86-L101), mekanisme password plaintext DataStore (`reg_pwd_*` & `findLocalRegisteredUser`) di [SessionManager.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/data/local/SessionManager.kt#L391-L425), dan Level 1/2/4/5/7 klaim kode kamar sintetis di [OwnerViewModel.kt](file:///D:/KULIAH/SMST%203/kotlin%20kosin/app/src/main/java/com/kosin/app/presentation/owner/OwnerViewModel.kt#L1296-L1454).
   - Pindahkan upload KTP/Selfie & foto properti dari ImgBB ke **Firebase Storage** privat, matikan `allowBackup="false"`, dan siapkan `firestore.rules` + `storage.rules` berbasis `request.auth.uid`, kepemilikan `ownerId`, dan Custom Claims.
2. **Fase 2 — Sinkronisasi Backend & Konsistensi Fitur (`P0–P1`)**:
   - Jadikan Firestore satu-satunya sumber kebenaran untuk properti, subkoleksi `rooms`, `inquiries`, `invoices`, `complaints`, dan `chats`; hilangkan fallback data dummy (`"Kos Putra Mandiri"`, `"Kos KOSIN"`, `Rp 750.000`, `Kamar A1..A4`, `1/3/8/5`, `"12"`, `"Andi Pratama"`, `defaultRooms`).
   - Observasi `userSession` di `OwnerViewModel` & `PropertyRepository` untuk membersihkan + memuat ulang data saat logout/login baru, perbaiki `updateRoom`/`deleteRoom` memakai `room.propertyId`, dan bersihkan `rooms` & `room_codes` saat properti/kamar dihapus.
3. **Fase 3 — Perbaikan Filter, Peta, Navigasi & UI Android 15 (`P1–P2`)**:
   - Seragamkan daftar fasilitas kanonik & logika `AND` di `FilterBottomSheet`/`CatalogViewModel`/`OwnerAddPropertyScreen`; perbaiki filtering & tombol sortir di `MapScreen`; perbaiki `fullKosList` check di `HomeScreen`; perbaiki rute `"Tambah Kos Baru"` & `kosId` (`BUG-08`); serta selesaikan kontradiksi modul Penghuni & UI Step 3 / Chat (`BUG-15`, `UI-13`).
   - Aktifkan `enableEdgeToEdge(statusBarStyle = SystemBarStyle.light(...))`, tambahkan `statusBarsPadding()` pada `AuthScreen` & `DetailKosScreen`, rapikan clipping `UserProfileScreen`, perbaiki warna badge `"Terisi"`/`"Penuh"`, tampilkan badge `"Putra"`/`"Putri"` di Katalog, serta lengkapi/hapus kontrol non-aktif.
4. **Fase 4 — Stabilitas, Performa, Verifikasi Rules, & Pembersihan Data QA (`P1–P3`)**:
   - Tambahkan lifecycle `DisposableEffect` (`onResume`/`onPause`/`onDetach`) ke semua `MapView`, pindahkan `Geocoder` ke `Dispatchers.IO`, rethrow `CancellationException`, optimalkan `ImageUploadHelper`, aktifkan R8/ProGuard strip log di release, dan lakukan review manual **`firestore.rules` & `storage.rules` langsung di Firebase Console** (`BLK-06`).
   - **Catatan Pembersihan Data QA Testing (Firebase Console `kosin-mdn`)**: Properti testing `[QA TEST] Kos Dua Uji` & `[QA TEST] Kos Melati Uji` telah dihapus via UI Pemilik selama pengujian; silakan hapus sisa **2 akun Auth testing** (`qa.owner.1128a@example.com` / UID `NYFJHHyKEdUrXELNREVkrBl18Ot2` dan `qa.tenant.1128a@example.com` / UID `YOjbFbc2KvS6uYYi28wX90ZChzx2`), dokumen `users/{uid}` terkait, serta sisa dokumen `room_codes` yatim dari kedua properti uji (`KOS-01-YPEG`, `KOS-02-QEZN`, `KOS-03-75GL`, `KOS-04-TQM9`, `KOS-01-8K68`, `KOS-02-6HK7`, `KOS-03-L9LV`).

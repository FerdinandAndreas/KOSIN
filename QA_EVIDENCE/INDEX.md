# KOSIN QA Evidence Index

Folder ini berisi bukti visual (screenshot UI Maestro pada perangkat fisik `RR8T407DWXN` & emulator `emulator-5554`) serta log (`logcat`) yang dikumpulkan selama audit KOSIN pada 2026-11-28 (termasuk sesi lanjutan registrasi QA Pemilik, Penghuni, Auth E2E, & Offline).

## A. Perangkat Fisik Android (`RR8T407DWXN` — Logged-in Seeker `Ferdinand`)
- `01_beranda_home.jpg`: Kondisi awal halaman Beranda (`HomeScreen`) saat audit dimulai.
- `02_profil_clipped_switch_button.jpg`: Halaman Profil (`UserProfileScreen`) sebelum di-scroll — tombol `"Beralih ke Mode Kelola Kos"` terpotong oleh Floating BottomNavBar & `"Kos yang Saya Huni"` menampilkan `"Kos Putra Mandiri Kamar 02"`.
- `03_katalog_list_missing_type_badge.jpg`: Halaman Katalog (`CatalogScreen`) — `"Kos Mahall"` tidak menampilkan badge tipe `"Putra"` sedangkan `"kos bebas"` & `"Kos Seto Rawon"` menampilkan badge `"Campur"`.
- `04_filter_katalog_default_sync.jpg`: Modal `FilterBottomSheet` pada Katalog (`Rp 350 rb` - `Rp 2 jt` - `Rp 3,5 jt+`).
- `05_filter_wifi_cepat_stale_badge_5_kos.jpg`: Setelah memilih chip `"WiFi Cepat"` pada `FilterBottomSheet`, tombol `"Terapkan Filter"` masih menampilkan badge statis `(5 Kos)` dan tip bawah terpotong scroll.
- `06_katalog_wifi_cepat_0_kos_mismatch.jpg`: Hasil penerapan filter `"WiFi Cepat"` pada Katalog -> `Menampilkan 0 kos di Madiun` karena mismatch nama fasilitas (`"WiFi Cepat"` vs `"Wi-Fi"` pada kartu kos).
- `07_katalog_termurah_kos_nyaman_blank_image.jpg`: Katalog diurutkan `"Termurah"` -> `"Kos Nyaman"` menampilkan kotak gambar kosong (blank/gagal muat), tanpa badge tipe, dan semua kartu menampilkan rating identik `5,0 (18)`.
- `08_peta_map_unfiltered_overlap_pins.jpg`: Halaman Peta (`MapScreen`) menampilkan `"5 Kos tersedia di sekitar"`, pin `"650rb"` menumpuk pin `"1,0jt"` (tanpa clustering), dan tidak terfilter oleh kecamatan `"Kartoharjo"`.
- `09_peta_urutkan_opens_filter_sheet.jpg`: Mengetuk tombol `"Urutkan"` pada halaman Peta malah membuka modal `"Filter Katalog"` yang tidak memiliki opsi pengurutan.
- `10_peta_after_filter_preview_disappears.jpg`: Setelah menerapkan filter `"Putri"` dari Peta, pin `"650rb"` & `"1,0jt"` tetap tampil (unfiltered), namun counter, tombol `"Urutkan"`, dan kartu pratinjau bawah hilang (`selectedKos == null`).
- `11_favorit_empty_share_enabled.jpg`: Halaman Favorit kosong (`Semua 0`), namun ikon Bagikan di kanan atas tetap aktif dan sedikit terpotong di tepi kanan.
- `12_detail_kos_mahall_hardcoded_facilities.jpg`: Halaman `DetailKosScreen` untuk `"Kos Mahall"` menampilkan badge `"♂ Kos Putra"` (yang hilang di Katalog) dan `"Fasilitas Unggulan"` hardcoded (`WiFi Cepat`, `AC Dingin`, `KM Dalam`, `Parkir Motor`) + `"Bebas Air"`.
- `13_detail_kos_mahall_4kosong_green_terisi.jpg`: Daftar kamar `"Kos Mahall"` menampilkan header `"4 Kosong"` padahal hanya ada `Kamar A1`..`A4` (2 `Tersedia`, 2 `Terisi`) dengan badge `"Terisi"` masih berwarna hijau.
- `14_profil_scrolled_bottom.jpg`: Halaman Profil setelah di-scroll ke bawah (`Beralih ke Mode Kelola Kos` dan `Keluar dari Akun`).
- `logcat_pid10278.txt`: Output `adb logcat` untuk proses `com.kosin.app` (PID `10278`) selama sesi pengujian pada `RR8T407DWXN`.

## B. Emulator Android (`emulator-5554` — Guest Mode)
- `15_emu_katalog_white_statusbar_kos_seto_blank.jpg`: Halaman Katalog pada emulator — ikon status bar berwarna putih di atas latar putih (hampir tak terbaca) serta gambar `"Kos Seto Rawon"` dan `"Kos Nyaman"` tampak kosong.
- `16_emu_guest_profile_akses_terbatas.jpg`: Halaman `GuestProfileScreen` (`Akses Terbatas`, `Masuk ke Akun`, `Daftar Akun Baru`) dengan status bar putih-di-atas-putih.
- `17_emu_auth_login_tab_syarat_mendaftar.jpg`: Halaman `AuthScreen` tab `Masuk` tetap menampilkan teks statis `"Dengan mendaftar, Anda menyetujui Syarat & Ketentuan..."`.
- `18_emu_auth_forgot_password_back_overlap.jpg`: Modal `"Lupa Kata Sandi"` pada `AuthScreen` memperlihatkan tombol Back (`←`) di pojok kiri atas bertumpuk dengan jam status bar (`2:10`).
- `19_emu_auth_register_password_checklist.jpg`: Halaman `AuthScreen` tab `Daftar` menampilkan checklist ketentuan kata sandi.
- `20_emu_auth_register_8digit_phone_accepted.jpg`: Uji validasi daftar dengan nomor HP lokal 8 digit (`81234567` -> `+6281234567`) lolos validasi nomor HP dan berhenti di validasi kata sandi `"Kata sandi minimal 8 karakter."`.
- `21_emu_beranda_guest_populer_kos_nyaman_blank.jpg`: Halaman `HomeScreen` mode Guest — seluruh kartu berbadge `"Populer"`, rating `"5,0"`, dan `"Kos Nyaman"` tampil kosong gambarnya.
- `22_emu_beranda_harga_bersahabat_wrong_empty_msg.jpg`: Mengetuk kategori `"Harga Bersahabat"` menampilkan pesan salah `"Belum ada kos terdaftar di Madiun. Daftarkan kos Anda sekarang!"` padahal 5 kos tersedia.
- `logcat_emulator_pid2387.txt`: Output `adb logcat` untuk proses `com.kosin.app` (PID `2387`) pada `emulator-5554`.

## C. Emulator Android (`emulator-5554` — Sesi QA Pemilik, Penghuni, Auth E2E, & Offline)
- `23_emu_qa_owner_registered_profile_sync08.jpg`: Profil tepat setelah registrasi akun baru `QA Owner Uji` — menampilkan `"Kos Putra Mandiri Kamar 02"` (`SYNC-08`) dan lingkaran avatar kosong putih (`UI-11`).
- `24_emu_owner_onboarding_white_statusbar.jpg`: Layar `OwnerOnboardingScreen` dengan ikon status bar putih di atas latar putih (`UI-01`).
- `25_emu_owner_reg_step3_no_bank_jatim_prechecked.jpg`: Layar `OwnerRegisterStep3Screen` hanya merender 4 bank (tanpa `"Bank Jatim"` meski ada di `bankOptions`) dan checkbox pernyataan sudah tercentang default (`UI-13`).
- `26_emu_owner_dashboard_kos_putra_bug_kpi8.jpg`: `OwnerDashboardScreen` sesaat setelah registrasi `[QA TEST] Kos Melati Uji` bertipe `Campur` — badge tampil `"Kos Putra"` (`BUG-12`), KPI `Kamar Terisi: 8`, dan kartu tagihan `"5 Tagihan belum lunas"` (`SYNC-05`).
- `27_emu_owner_add_property_simpan_kamar_label.jpg`: Layar `Tambah Properti` menampilkan label tombol simpan yang salah yaitu `"Simpan Kamar"` (`BUG-08`).
- `28_emu_owner_invite_code_overlap_sticky_btn.jpg`: Layar `Kode Undangan` memperlihatkan kotak peringatan bawah tertumpuk/terpotong tombol sticky `"Buat Kode Undangan"` (`UI-13`).
- `29_emu_owner_rooms_kos_dua_added.jpg`: Daftar kamar pada `OwnerRoomsScreen` setelah menambah `Kamar 03 QA` (`KOS-03-L9LV`) untuk `[QA TEST] Kos Dua Uji`.
- `30_emu_owner_edit_room_perbaikan.jpg`: Layar `Edit Kamar` dengan status diubah ke `"Perbaikan"` (menyebabkan kartu induk di Dashboard/Properti keliru menghitungnya sebagai `Terisi: 1`).
- `31_emu_owner_bug08_kelola_wrong_property.jpg`: Mengetuk `"Kelola"` pada kartu `[QA TEST] Kos Melati Uji` tetap membuka daftar kamar `[QA TEST] Kos Dua Uji` (parameter `kosId` diabaikan, `BUG-08`).
- `32_emu_owner_invoices_mock12_dead_verify.jpg`: Layar `Kelola Tagihan` menampilkan fallback `"Kos Putra Mandiri"`, `Lunas: 12`, daftar kosong, dan tombol `"Verifikasi Pembayaran"` non-aktif (`SYNC-07`, `UI-05`).
- `33_emu_owner_chat_list_tenant_copy.jpg`: Layar `Pesan` Pemilik memuat copy `"obrolan dengan pemilik kos"` yang tertukar dari sisi Penghuni (`UI-13`).
- `34_emu_owner_profile_nik_plaintext_wrong_addr.jpg`: `OwnerProfileScreen` menampilkan 16-digit NIK `3577012811010001` secara terbuka dan memakai alamat properti kos alih-alih domisili pemilik (`SYNC-10`).
- `35_emu_owner_dashboard_cold_restart_kos_campur.jpg`: Setelah cold restart di `AppMode.OWNER`, mode bertahan, label properti berubah menjadi `"Kos Campur"` (`BUG-12`), dan `"Aktivitas Terbaru"` kembali kosong.
- `36_emu_owner_dashboard_relogin_desync.jpg`: Setelah Logout -> Login kembali sebagai `qa.owner.1128a@example.com`, KPI menunjukkan `Total Properti: 1` namun bagian `"Properti Saya"` kosong bertuliskan `"Belum Ada Kos Terdaftar"` (`SYNC-02`).
- `37_emu_owner_tambah_kos_opens_tambah_kamar.jpg`: Mengetuk tombol `"Tambah Kos Baru"` pada keadaan kosong tersebut langsung membuka halaman **`Tambah Kamar`** (`BUG-08`).
- `38_emu_tenant_login_invite_code.jpg`: Halaman `TenantLoginScreen` saat akun `QA Tenant Uji` memasukkan kode kamar undangan nyata `KOS-01-YPEG`.
- `39_emu_tenant_dashboard_mock_data.jpg`: `TenantDashboardScreen` setelah klaim `KOS-01-YPEG` (`[QA TEST] Kos Melati Uji`, Rp 850.000) tetap menampilkan mock `"Kos KOSIN"`, `"Jl. Anggrek No. 12, Madiun"`, dan `"Rp 750.000 /bln"` (`SYNC-07`).
- `40_emu_tenant_bills_mock.jpg`: `TenantBillsScreen` menampilkan `"Kos KOSIN"`, `"Tagihan Oktober 2026"` = `Berhasil`, serta instruksi rekening bank mock (`SYNC-07`, `BUG-15`).
- `41_emu_tenant_housing_info_duplicate_parkir.jpg`: `TenantHousingInfoScreen` menampilkan `"Pemilik Kos Putra Mandiri"` hardcoded dan chip fasilitas `"Parkir"` ganda (`BUG-15`).
- `42_emu_tenant_complaint_mock_dialog.jpg`: `TenantComplaintScreen` menampilkan dialog lokal `"Pengaduan Terkirim!"` tanpa menulis data ke Firestore (`SYNC-07`).
- `43_emu_tenant_profile_hardcoded_security.jpg`: `TenantProfileScreen` menampilkan `QA.tenant.1128a@example.com`, kartu `"Kos KOSIN"`, serta dialog keamanan hardcoded (`SYNC-07`, `BUG-15`).
- `44_emu_tenant_cold_restart_mode_persisted.jpg`: Setelah cold restart di `AppMode.TENANT`, aplikasi bertahan membuka `TenantDashboardScreen`.
- `45_emu_detail_kos_melati_still_4kosong.jpg`: `DetailKosScreen` untuk `[QA TEST] Kos Melati Uji` tetap menampilkan header `"4 Kosong"` dan `Kamar A1/A2` meski `Kamar 01` sudah dihuni `QA Tenant Uji`, plus overlap judul dengan jam status bar (`SYNC-04`, `UI-01`).
- `46_emu_seeker_profile_tenant_sync08.jpg`: `UserProfileScreen` untuk `QA Tenant Uji` menampilkan `"Kos KOSIN Kamar 01"` dan tetap menampilkan `"Beralih ke Mode Kelola Kos"` (`SYNC-08`, `UI-11`).
- `47_emu_owner_rooms_tenant_synced_and_10rooms.jpg`: `OwnerRoomsScreen` menampilkan `"Dihuni: QA Tenant Uji"` pada `Kamar 01` (`KOS-01-YPEG`), namun tercampur `10` kamar (kamar yatim `[QA TEST] Kos Dua Uji` yang sudah dihapus + 3 `defaultRooms` `KOS-01-JFGS` dll., `SYNC-02`, `SYNC-03`, `SYNC-05`).
- `48_emu_owner_chat_room_wrong_kos_and_chips.jpg`: `OwnerChatRoomScreen` menampilkan subjudul `"Kos Putra Mandiri - Kamar 01"` dan quick-reply chip pencari kos (`"Minta Share Lokasi"`, `"Jadwalkan Survei Besok"`) di sisi Pemilik (`SYNC-07`, `UI-13`).
- `49_emu_owner_invoices_after_tenant_joined.jpg`: `OwnerInvoicesScreen` setelah `QA Tenant Uji` bergabung tetap menampilkan `"Kos Putra Mandiri"` dan `Lunas: 12` tanpa tagihan nyata (`SYNC-07`).
- `50_emu_owner_dashboard_cold_restart_tenant_synced.jpg`: `OwnerDashboardScreen` setelah cold restart memperbarui `[QA TEST] Kos Melati Uji` (`Tersedia: 3 | Terisi: 1`) & KPI `Kamar Terisi: 1`, namun kartu Tagihan tetap hardcoded `5` (`SYNC-05`).
- `51_emu_auth_forgot_password_sent.jpg`: Konfirmasi pengiriman reset kata sandi Firebase Auth untuk `QA.owner.1128a@example.com` (ditambah temuan Email Enumeration Protection aktif pada `tidak.terdaftar.1128@example.com`, `SEC-12`).
- `52_emu_auth_forgot_password_offline_error.jpg`: Pengujian `Lupa Kata Sandi` dalam Mode Pesawat menampilkan pesan jaringan ramah `"Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."` (`BLK-05`).
- `53_emu_auth_lockout_5x_disabled_masuk.jpg`: Lockout 5x login gagal (`AuthUiState.Suspended`) menonaktifkan tombol `"Masuk"` dengan ikon gembok dan pesan pembatasan perangkat (`SEC-08`).
- `logcat_emulator_qa_owner_tenant.txt`: Output lengkap `adb logcat -d` sesi QA Pemilik, Penghuni, Offline, & Lockout pada `emulator-5554` (mencatat `AuthRepository` fallback offline L83677-83678, `DEVICE RATE LIMIT APPLIED` L101912, dan `PropertyRepository JobCancellationException` L31186-31187).

# Aturan Paket Langganan Kos Madiun

## 1. Tujuan
Paket langganan membatasi jumlah lokasi kos dan kamar yang dapat dikelola oleh satu akun pemilik. Batas dihitung berdasarkan total seluruh properti milik pemilik, bukan per lokasi.

## 2. Batas Paket

| Paket | Maksimal lokasi kos | Maksimal kamar total |
|---|---:|---:|
| Free | 1 | 15 |
| Pro | 2 | 30 |
| Business | Unlimited | Unlimited |

**Contoh paket Pro:** Kos A memiliki 13 kamar dan Kos B memiliki 17 kamar. Totalnya 30 kamar, sehingga kuota kamar sudah penuh. Pembagian kamar antar-lokasi bebas selama total tidak melebihi 30.

## 3. Logika dan Aturan Sistem

1. Setiap akun pemilik memiliki satu paket langganan aktif.
2. Batas lokasi dihitung dari seluruh properti milik pemilik, termasuk properti berstatus draft atau belum dipublikasikan.
3. Batas kamar dihitung dari seluruh kamar pada semua properti milik pemilik. Kamar tersedia maupun terisi tetap dihitung.
4. Sebelum menambah lokasi atau kamar, backend memeriksa paket aktif dan pemakaian saat ini.
5. Jika batas tercapai, sistem menolak penambahan dan menampilkan informasi batas paket serta opsi upgrade.
6. Business menggunakan nilai `NULL` pada batas lokasi dan kamar untuk menandakan unlimited. Sistem harus memperlakukan `NULL` sebagai tanpa batas, bukan nol.
7. Jika langganan berakhir atau pemilik downgrade ke paket dengan batas lebih kecil, data properti dan kamar tidak dihapus. Penambahan baru dan fitur premium dibatasi sampai pemakaian sesuai paket atau pemilik upgrade kembali.
8. Validasi wajib dilakukan di backend/database Supabase (menggunakan Database Triggers & Stored Procedures PostgreSQL). Menyembunyikan tombol di aplikasi mobile saja tidak cukup.

## 4. Rekomendasi Struktur Database

### Tabel `plans`
Menyimpan definisi paket.

| Kolom | Tipe data (contoh) | Keterangan |
|---|---|---|
| id | BIGINT, PK | ID paket |
| name | VARCHAR | Free, Pro, Business |
| max_properties | INT, NULL | Batas lokasi; `NULL` = unlimited |
| max_rooms | INT, NULL | Batas kamar total; `NULL` = unlimited |
| price | DECIMAL(12,2) | Harga paket |
| duration_days | INT, NULL | Durasi paket; dapat `NULL` untuk Free |
| is_active | BOOLEAN | Status paket |

### Tabel `subscriptions`
Menyimpan langganan pemilik.

| Kolom | Tipe data (contoh) | Keterangan |
|---|---|---|
| id | BIGINT, PK | ID langganan |
| owner_id | BIGINT, FK | Pemilik akun |
| plan_id | BIGINT, FK | Paket yang digunakan |
| starts_at | TIMESTAMP | Tanggal mulai |
| ends_at | TIMESTAMP, NULL | Tanggal berakhir |
| status | VARCHAR | pending, active, expired, cancelled |
| created_at | TIMESTAMP | Waktu dibuat |
| updated_at | TIMESTAMP | Waktu diperbarui |

### Tabel terkait
- `profiles` / `owner_profiles` (Supabase): menyimpan akun pengguna & profil terverifikasi pemilik kos.
- `properties`: menyimpan lokasi kos dan memiliki `owner_id` sebagai relasi ke pemilik.
- `rooms`: menyimpan kamar dan memiliki `property_id` sebagai relasi ke properti.
- `subscription_transactions`: menyimpan bukti pembayaran dan verifikasi langganan manual.

Relasi utama:
- `owner_profiles` 1 — banyak `properties`.
- `properties` 1 — banyak `rooms`.
- `owner_profiles` 1 — banyak `subscriptions` sepanjang riwayat langganan.
- `plans` 1 — banyak `subscriptions`.

## 5. Alur Validasi Penambahan

### Menambah lokasi
1. Ambil paket aktif pemilik.
2. Hitung jumlah seluruh properti milik pemilik.
3. Jika `max_properties` tidak `NULL` dan jumlah saat ini sudah mencapai batas, tolak penambahan.
4. Jika masih di bawah batas atau paket unlimited, izinkan.

### Menambah kamar
1. Ambil paket aktif pemilik.
2. Hitung seluruh kamar pada semua properti milik pemilik.
3. Jika `max_rooms` tidak `NULL` dan jumlah saat ini sudah mencapai batas, tolak penambahan.
4. Jika masih di bawah batas atau paket unlimited, izinkan.

**Catatan implementasi:** lakukan pemeriksaan dan penolakan langsung di tingkat database menggunakan PostgreSQL Triggers (`trg_validate_property_quota` dan `trg_validate_room_quota`) pada Supabase agar dua permintaan bersamaan tidak membuat pemilik melewati kuota. Pastikan query menghitung data milik pemilik yang sedang terautentikasi (`auth.uid()`).

## 6. Contoh Pesan Batas Paket

- Lokasi: `Batas lokasi paket Free sudah tercapai (1 dari 1). Upgrade paket untuk menambahkan lokasi kos.`
- Kamar: `Batas kamar paket Pro sudah tercapai (30 dari 30). Upgrade paket untuk menambahkan kamar.`

## 7. Ringkasan Keputusan

Kuota kamar adalah **kuota gabungan seluruh lokasi dalam satu akun pemilik**. Paket Pro bukan 30 kamar per lokasi, melainkan maksimal 30 kamar untuk maksimal 2 lokasi. Paket Business tidak memiliki batas lokasi maupun kamar.


## 8. Aturan Registrasi Akun: NIK dan Nomor HP Unik

Untuk mencegah satu orang membuat beberapa akun, data identitas dan kontak perlu divalidasi saat pendaftaran.

### Aturan yang disarankan

1. **NIK harus unik.** Satu NIK hanya boleh terhubung ke satu akun. Jika NIK sudah digunakan, pendaftaran ditolak.
2. **Nomor HP juga sebaiknya unik.** Satu nomor HP hanya boleh digunakan pada satu akun, terutama jika nomor tersebut dipakai untuk login atau verifikasi OTP.
3. Sebelum disimpan, nomor HP harus dinormalisasi ke format yang konsisten, misalnya `08xxxxxxxxxx` atau `+628xxxxxxxxxx`. Jangan sampai satu nomor yang sama dianggap berbeda hanya karena format penulisannya.
4. Jika pengguna mengganti nomor HP, sediakan proses perubahan nomor dengan verifikasi nomor baru.
5. Jika NIK atau nomor HP sudah terdaftar, tampilkan pesan yang jelas dan arahkan pengguna ke proses masuk atau pemulihan akun, bukan membuat akun baru.
6. Terapkan validasi di backend dan tambahkan unique constraint pada database. Validasi di tampilan aplikasi saja tidak cukup.

### Contoh pesan pada formulir pendaftaran

- NIK: `NIK sudah terdaftar. Silakan masuk menggunakan akun yang sudah ada.`
- Nomor HP: `Nomor HP sudah terdaftar. Silakan masuk atau gunakan nomor HP lain.`
- Format NIK tidak valid: `NIK harus terdiri dari 16 digit.`
- Format nomor HP tidak valid: `Masukkan nomor HP dengan format yang benar.`

### Rekomendasi kolom pada tabel `profiles` (Supabase)

| Kolom | Tipe data (contoh) | Keterangan |
|---|---|---|
| nik | VARCHAR(16) | NIK; harus unik jika disimpan langsung |
| phone | VARCHAR(20) | Nomor HP yang sudah dinormalisasi; harus unik |
| password | VARCHAR | Password yang sudah di-hash |
| email | VARCHAR, NULL | Email jika digunakan; dapat dibuat unik bila diwajibkan |

Tambahkan unique index pada `nik` dan `phone`. Jika menggunakan soft delete, tentukan kebijakan agar NIK dan nomor HP akun yang dihapus tidak otomatis dapat dipakai untuk membuat akun baru tanpa proses pemulihan atau administrasi.

### Catatan keamanan dan privasi

NIK merupakan data pribadi yang sensitif. Batasi akses NIK hanya untuk kebutuhan yang benar-benar diperlukan, jangan tampilkan NIK lengkap pada halaman profil atau log, dan jangan menyimpan NIK dalam bentuk teks biasa jika tidak diperlukan. Salah satu pendekatan adalah menyimpan NIK terenkripsi untuk kebutuhan yang sah serta menyimpan nilai hash terpisah untuk pemeriksaan keunikan. Kunci enkripsi harus dikelola dengan aman.

**Keputusan yang disarankan:** gunakan NIK unik sebagai identitas utama dan nomor HP unik sebagai kontak/login. Jika aplikasi mengizinkan satu nomor HP dipakai bersama oleh anggota keluarga, aturan unik nomor HP perlu ditinjau kembali; NIK tetap harus unik per akun.

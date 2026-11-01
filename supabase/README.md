# KOSIN Backend Guide (Supabase PostgreSQL)

Dokumentasi resmi backend untuk tim pengembang aplikasi **KOSIN (Kos Madiun)**.
Backend KOSIN dibangun di atas **Supabase (PostgreSQL 15+)** menggunakan model **100% Gratis**, menyediakan REST API otomatis (PostgREST), sistem Autentikasi (GoTrue), Berkas Storage, Notifikasi Realtime, dan Stored Procedures (RPC).

---

## 📁 Struktur Direktori Backend

```text
supabase/
├── full_schema.sql             # Skrip DDL gabungan all-in-one (One-Click Setup di SQL Editor)
├── seed.sql                    # Data demo realistis Kota Madiun (Kos, Kamar, Fasilitas, Akun Demo)
├── migrations/                 # Berkas migrasi termodularisasi (untuk Supabase CLI)
│   ├── 20261026000001_initial_schema.sql    # 22 Tabel & Tipe ENUM
│   ├── 20261026000002_triggers.sql          # Helper functions & database triggers
│   ├── 20261026000003_rpc_functions.sql     # Logika bisnis atomik (RPC Stored Procedures)
│   ├── 20261026000004_storage_and_rls.sql   # Storage buckets & Row Level Security policies
│   └── 20261026000005_realtime.sql          # Konfigurasi replikasi Realtime
├── tests/
│   └── rls_tests.sql           # Skrip pengujian otomatis isolasi keamanan RLS
└── README.md                   # Panduan integrasi Kotlin & referensi kontrak API
```

---

## 🚀 Panduan Setup Cepat (2 Menit)

### Cara 1: Lewat Supabase Web Dashboard (Direkomendasikan ⭐)

1. Buka [Supabase Dashboard](https://supabase.com/dashboard) dan buat proyek baru:
   - **Name:** `kosin-madiun`
   - **Database Password:** Buat password yang kuat dan catat
   - **Region:** **Singapore (`ap-southeast-1`)** *(wajib agar latensi dari Madiun minimal)*
2. Masuk ke menu **SQL Editor** pada sidebar kiri.
3. Buka file `supabase/full_schema.sql`, salin seluruh kodenya, tempel (*paste*) ke SQL Editor, lalu klik tombol **Run**.
4. Buka file `supabase/seed.sql`, salin seluruh kodenya, tempel ke SQL Editor, lalu klik **Run** untuk memasukkan data demo kos di Madiun.
5. Verifikasi Storage Buckets:
   - Masuk ke menu **Storage**. Pastikan 5 bucket berikut sudah terbentuk:
     - `property-photos` (Public)
     - `room-photos` (Public)
     - `avatars` (Public)
     - `rent-proofs` (Private)
     - `complaint-photos` (Private)

### Cara 2: Lewat Supabase CLI (Lokal / CI/CD)

```bash
# Login ke Supabase
supabase login

# Tautkan proyek lokal ke remote project
supabase link --project-ref <your-project-ref>

# Jalankan migrasi dan data seed
supabase db push
supabase db seed
```

---

## 🔑 Konfigurasi Kunci di Android (`local.properties`)

Di proyek Android Studio, buka file `local.properties` (jangan di-commit ke Git) dan tambahkan:

```properties
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

Dapatkan kedua nilai tersebut dari menu:
**Supabase Dashboard $\to$ Project Settings $\to$ API $\to$ Project URL & Project API keys (anon / public)**.

---

## 📡 Daftar Lengkap Stored Procedures (RPC Functions)

Seluruh logika bisnis penting dibungkus dalam fungsi RPC PostgreSQL bertransaksi atomik:

### 1. `rpc_search_properties`
Pencarian katalog kos publik berpaginasi dengan filter kecamatan, harga, jenis kos, dan fasilitas.

- **Akses:** Tamu & Login (`anon`, `authenticated`)
- **Parameter:**
  | Nama | Tipe | Default | Keterangan |
  | --- | --- | --- | --- |
  | `p_query` | `text` | `null` | Kata kunci nama kos atau alamat |
  | `p_district` | `text` | `null` | Nama kecamatan ('Kartoharjo', 'Manguharjo', 'Taman') |
  | `p_min_price` | `int` | `null` | Batas harga sewa minimal (Rupiah) |
  | `p_max_price` | `int` | `null` | Batas harga sewa maksimal (Rupiah) |
  | `p_type` | `text` | `null` | Tipe kos ('putra', 'putri', 'campur') |
  | `p_facility_ids` | `int[]` | `null` | Array ID fasilitas yang wajib ada, misal: `[1, 2]` |
  | `p_only_available`| `bool` | `false` | Hanya tampilkan kos yang memiliki kamar kosong |
  | `p_limit` | `int` | `10` | Jumlah data per halaman |
  | `p_offset` | `int` | `0` | Offset pagination: `(page - 1) * 10` |

- **Contoh Pemanggilan di Kotlin:**
  ```kotlin
  val result = supabase.postgrest.rpc(
      function = "rpc_search_properties",
      parameters = buildJsonObject {
          put("p_query", "Mandiri")
          put("p_district", "Taman")
          put("p_type", "putra")
          put("p_limit", 10)
          put("p_offset", 0)
      }
  ).decodeList<PropertyCatalogDto>()
  ```

---

### 2. `rpc_get_owner_contact`
Mengambil nomor WhatsApp pemilik kos secara aman.

- **Akses:** Wajib Login (`authenticated`)
- **Parameter:** `p_property_id: UUID`
- **Output:** Nomor WhatsApp berawalan `628...` (String)
- **Contoh Pemanggilan di Kotlin:**
  ```kotlin
  val whatsappNumber = supabase.postgrest.rpc(
      function = "rpc_get_owner_contact",
      parameters = buildJsonObject {
          put("p_property_id", propertyId)
      }
  ).decodeSingle<String>()
  ```

---

### 3. `rpc_submit_owner_application`
Penyewa mengajukan permohonan menjadi pemilik kos (Layanan 100% Gratis).

- **Akses:** Wajib Login (`authenticated`)
- **Parameter:**
  `p_business_name: text`, `p_whatsapp: text`, `p_bank_name: text`, `p_account_no: text`, `p_account_name: text`
- **Output:** `UUID` (ID berkas pengajuan di tabel `owner_applications`)
- **Kode Galat:** `PENDING_APPLICATION_EXISTS` (jika sudah ada pengajuan pending).

---

### 4. `rpc_review_owner_application`
Vendor menyetujui atau menolak permohonan pendaftaran pemilik kos.

- **Akses:** Admin Vendor Only (`profiles.is_admin = true`)
- **Parameter:**
  `p_application_id: UUID`, `p_approve: boolean`, `p_reason: text` (opsional jika ditolak)
- **Output:** `void`

---

### 5. `rpc_publish_property`
Menerbitkan kos ke katalog umum setelah kelengkapan data diverifikasi.

- **Akses:** Pemilik Properti Terkait
- **Parameter:** `p_property_id: UUID`
- **Output:** `void`
- **Kode Galat:** `PROPERTY_INCOMPLETE` (jika alamat, koordinat, foto, atau kamar belum lengkap).

---

### 6. `rpc_create_invitation`
Pemilik kos menerbitkan Kode Undangan 8 karakter acak untuk kamar kosong.

- **Akses:** Pemilik Kamar Terkait
- **Parameter:** `p_room_id: UUID`
- **Output:** Kode 8 karakter string (Contoh: `"KOSIN202"`)
- **Masa Berlaku:** 7 hari sejak dibuat.

---

### 7. `rpc_redeem_invitation`
Penyewa menebus kode undangan untuk mengklaim kamar kos secara atomik.

- **Akses:** Wajib Login (`authenticated`)
- **Parameter:** `p_code: text`
- **Output JSON:**
  ```json
  {
    "occupancy_id": "f0000000-0000-0000-0000-000000000001",
    "room_id": "e0000000-0000-0000-0000-000000000001",
    "property_id": "d0000000-0000-0000-0000-000000000001",
    "start_date": "2026-10-26"
  }
  ```
- **Kode Galat yang Ditangani:**
  - `INVITE_INVALID`: Kode salah atau tidak aktif.
  - `INVITE_EXPIRED`: Kode telah melewati 7 hari.
  - `INVITE_RATE_LIMIT`: Gagal 5 kali dalam 1 jam (proteksi brute-force).
  - `ROOM_OCCUPIED`: Kamar sudah terisi oleh penghuni lain.

---

### 8. `rpc_end_occupancy`
Pemilik kos mengakhiri masa sewa kamar penghuni.

- **Akses:** Pemilik Properti Terkait
- **Parameter:** `p_occupancy_id: UUID`
- **Output:** `void` (Kamar otomatis kembali berstatus `available`).

---

### 9. `rpc_verify_rent_payment`
Pemilik kos memverifikasi bukti bayar transfer sewa dari penghuni.

- **Akses:** Pemilik Properti Terkait
- **Parameter:**
  `p_payment_id: UUID`, `p_approve: boolean`, `p_reason: text`
- **Output:** `void` (Jika `approve = true`, tagihan berubah `paid`).

---

### 10. `rpc_generate_monthly_invoices`
Penjadwal otomatis untuk menerbitkan lembar tagihan sewa bulanan untuk semua hunian aktif.

- **Akses:** System / Service Role / Cron
- **Output:** Jumlah invoice baru yang berhasil diterbitkan (`integer`).

---

## 📦 Model Data Kotlin (DTO Siap Salin ke Proyek Android)

Salin data class berikut ke package `com.kosin.app.data.remote.dto` di proyek Android Anda:

```kotlin
package com.kosin.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class PropertyCatalogDto(
    val id: String,
    val name: String,
    @SerialName("property_type") val propertyType: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("min_price_idr") val minPriceIdr: Int,
    @SerialName("cover_path") val coverPath: String? = null,
    @SerialName("available_rooms") val availableRooms: Long = 0
)

@Serializable
data class PropertyDetailDto(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    val name: String,
    @SerialName("property_type") val propertyType: String,
    val description: String? = null,
    val rules: String? = null,
    val address: String,
    val district: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("min_price_idr") val minPriceIdr: Int,
    val status: String,
    @SerialName("published_at") val publishedAt: String? = null
)

@Serializable
data class RoomDto(
    val id: String,
    @SerialName("property_id") val propertyId: String,
    val name: String,
    @SerialName("room_type") val roomType: String,
    val floor: Int = 1,
    @SerialName("size_m2") val sizeM2: Double? = null,
    val capacity: Int = 1,
    @SerialName("price_idr") val priceIdr: Int,
    val description: String? = null,
    val status: String, // 'available', 'occupied', 'unavailable'
    @SerialName("status_updated_at") val statusUpdatedAt: String
)

@Serializable
data class OccupancyDto(
    val id: String,
    @SerialName("room_id") val roomId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("tenant_id") val tenantId: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("monthly_rent_idr") val monthlyRentIdr: Int,
    @SerialName("due_day") val dueDay: Int,
    val status: String
)

@Serializable
data class InvoiceDto(
    val id: String,
    @SerialName("occupancy_id") val occupancyId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("tenant_id") val tenantId: String,
    val period: String,
    @SerialName("amount_idr") val amountIdr: Int,
    @SerialName("due_date") val dueDate: String,
    val status: String, // 'unpaid', 'awaiting_verification', 'paid', 'void'
    val note: String? = null
)

@Serializable
data class ComplaintDto(
    val id: String,
    @SerialName("occupancy_id") val occupancyId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("tenant_id") val tenantId: String,
    @SerialName("owner_id") val ownerId: String,
    val category: String,
    val description: String,
    val status: String, // 'new', 'in_progress', 'resolved'
    @SerialName("owner_response") val ownerResponse: String? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class NotificationDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val type: String,
    val title: String,
    val body: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class RedeemResultDto(
    @SerialName("occupancy_id") val occupancyId: String,
    @SerialName("room_id") val roomId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("start_date") val startDate: String
)
```

---

## ⚡ Supabase Realtime di Android (Kotlin Flow)

Pantau perubahan data realtime (seperti status kamar yang langsung berubah dari *available* ke *occupied* atau notifikasi masuk) menggunakan `realtime-kt`:

```kotlin
// Pantau notifikasi masuk untuk user yang sedang login
suspend fun listenToNotifications(userId: String): Flow<NotificationDto> {
    val channel = supabase.realtime.channel("user-notif-$userId")
    val changeFlow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
        table = "notifications"
        filter = "user_id=eq.$userId"
    }
    channel.subscribe()
    return changeFlow.map { it.decodeRecord<NotificationDto>() }
}
```

---

## 🔒 Pengujian Keamanan & RLS

Jalankan skrip `supabase/tests/rls_tests.sql` di SQL Editor untuk memverifikasi bahwa:
1. Tamu anonim tidak bisa membaca nomor WhatsApp pemilik tanpa login.
2. Pemilik A tidak bisa memodifikasi atau menghapus properti Pemilik B.
3. Penyewa A tidak bisa membaca atau mengintip invoice tagihan sewa Penyewa B.
4. Publikasi properti langsung via PATCH ditolak (wajib lewat RPC kelengkapan data).
5. Sistem pencarian publik `rpc_search_properties` berfungsi normal.

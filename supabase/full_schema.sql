-- =============================================================================
-- KOSIN BACKEND SCHEMA (SUPABASE POSTGRESQL 15+)
-- File: supabase/full_schema.sql
-- Deskripsi: Skrip inisialisasi basis data lengkap dan mandiri (One-Click Setup)
-- Versi: 3.1 (Arsitektur 100% Gratis - Seluruh Fitur Berlangganan Dihapus)
-- =============================================================================

-- =============================================================================
-- 1. EKSTENSI POSTGRESQL
-- =============================================================================
create extension if not exists pgcrypto;
create extension if not exists "uuid-ossp";

-- =============================================================================
-- 2. TIPE DATA KUSTOM (POSTGRESQL ENUM)
-- =============================================================================
do $$ begin
  create type owner_app_status as enum ('pending', 'approved', 'rejected');
exception when duplicate_object then null; end $$;

do $$ begin
  create type prop_type as enum ('putra', 'putri', 'campur');
exception when duplicate_object then null; end $$;

do $$ begin
  create type prop_status as enum ('draft', 'published', 'archived');
exception when duplicate_object then null; end $$;

do $$ begin
  create type room_status as enum ('available', 'occupied', 'unavailable');
exception when duplicate_object then null; end $$;

do $$ begin
  create type fac_scope as enum ('property', 'room');
exception when duplicate_object then null; end $$;

do $$ begin
  create type inq_status as enum ('new', 'contacted', 'closed');
exception when duplicate_object then null; end $$;

do $$ begin
  create type inv_code_status as enum ('active', 'used', 'expired', 'revoked');
exception when duplicate_object then null; end $$;

do $$ begin
  create type occ_status as enum ('active', 'ended');
exception when duplicate_object then null; end $$;

do $$ begin
  create type invoice_status as enum ('unpaid', 'awaiting_verification', 'paid', 'void');
exception when duplicate_object then null; end $$;

do $$ begin
  create type pay_method as enum ('transfer', 'cash', 'ewallet');
exception when duplicate_object then null; end $$;

do $$ begin
  create type rent_pay_status as enum ('awaiting_verification', 'verified', 'rejected');
exception when duplicate_object then null; end $$;

do $$ begin
  create type cmp_category as enum ('fasilitas_rusak', 'kebersihan', 'keamanan', 'air_listrik', 'tetangga', 'lainnya');
exception when duplicate_object then null; end $$;

do $$ begin
  create type cmp_status as enum ('new', 'in_progress', 'resolved');
exception when duplicate_object then null; end $$;

do $$ begin
  create type sub_plan_code as enum ('free', 'pro', 'business');
exception when duplicate_object then null; end $$;

do $$ begin
  create type sub_status as enum ('pending', 'active', 'expired', 'cancelled');
exception when duplicate_object then null; end $$;

do $$ begin
  create type sub_pay_status as enum ('pending', 'paid', 'verified', 'rejected');
exception when duplicate_object then null; end $$;

-- =============================================================================
-- 3. DEFINISI 22 TABEL RELASIONAL
-- =============================================================================

-- 3.1 Profiles (Profil Publik & Pengguna Aplikasi)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default '',
  phone text,
  nik text,
  avatar_url text,
  is_admin boolean not null default false,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint chk_profiles_nik_format check (nik is null or nik ~ '^[0-9]{16}$')
);
create unique index if not exists idx_profiles_nik_unique on public.profiles(nik) where nik is not null;
create unique index if not exists idx_profiles_phone_unique on public.profiles(phone) where phone is not null and phone != '';

-- 3.2 Owner Applications (Pengajuan Menjadi Pemilik Kos)
create table if not exists public.owner_applications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  business_name text not null,
  whatsapp_number text not null,
  bank_name text not null,
  bank_account_number text not null,
  bank_account_name text not null,
  status owner_app_status not null default 'pending',
  reject_reason text,
  reviewed_by uuid references public.profiles(id) on delete set null,
  reviewed_at timestamptz,
  created_at timestamptz not null default now()
);
create unique index if not exists idx_one_pending_app on public.owner_applications(user_id) where status = 'pending';

-- 3.3 Owner Profiles (Profil Pemilik Kos yang Telah Disetujui)
create table if not exists public.owner_profiles (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  business_name text not null,
  whatsapp_number text not null,
  bank_name text not null,
  bank_account_number text not null,
  bank_account_name text not null,
  is_active boolean not null default true,
  approved_at timestamptz not null default now()
);

-- 3.4 Properties (Data Utama Kos-Kosan)
create table if not exists public.properties (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  name text not null,
  property_type prop_type not null default 'campur',
  description text,
  rules text,
  address text not null,
  district text not null, -- Kecamatan di Madiun: Kartoharjo, Manguharjo, Taman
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
create index if not exists idx_properties_catalog on public.properties(status, district);
create index if not exists idx_properties_owner on public.properties(owner_id, status);

-- 3.5 Property Photos (Foto Galeri Kos)
create table if not exists public.property_photos (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references public.properties(id) on delete cascade,
  storage_path text not null,
  sort_order integer not null default 0,
  is_cover boolean not null default false
);
create index if not exists idx_property_photos_parent on public.property_photos(property_id, sort_order asc);

-- 3.6 Facilities (Master Data Fasilitas Properti & Kamar)
create table if not exists public.facilities (
  id smallint generated always as identity primary key,
  code text not null unique,
  name text not null,
  icon text,
  scope fac_scope not null
);

-- 3.7 Property Facilities (Relasi Banyak-ke-Banyak Fasilitas Kos)
create table if not exists public.property_facilities (
  property_id uuid references public.properties(id) on delete cascade,
  facility_id smallint references public.facilities(id) on delete cascade,
  primary key (property_id, facility_id)
);

-- 3.8 Rooms (Unit Kamar Kos)
create table if not exists public.rooms (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references public.properties(id) on delete cascade,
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
create index if not exists idx_rooms_property on public.rooms(property_id, status);

-- 3.9 Room Photos (Foto Detail Unit Kamar)
create table if not exists public.room_photos (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.rooms(id) on delete cascade,
  storage_path text not null,
  sort_order integer not null default 0
);
create index if not exists idx_room_photos_parent on public.room_photos(room_id, sort_order asc);

-- 3.10 Room Facilities (Relasi Banyak-ke-Banyak Fasilitas Kamar)
create table if not exists public.room_facilities (
  room_id uuid references public.rooms(id) on delete cascade,
  facility_id smallint references public.facilities(id) on delete cascade,
  primary key (room_id, facility_id)
);

-- 3.11 Favorites (Koleksi Kos Disimpan Penyewa)
create table if not exists public.favorites (
  user_id uuid references public.profiles(id) on delete cascade,
  property_id uuid references public.properties(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, property_id)
);

-- 3.12 Inquiries (Minat Sewa Calon Penyewa ke Pemilik)
create table if not exists public.inquiries (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references public.properties(id) on delete cascade,
  room_id uuid references public.rooms(id) on delete set null,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  name text not null,
  contact text not null,
  message text,
  status inq_status not null default 'new',
  created_at timestamptz not null default now()
);
create index if not exists idx_inquiries_prop on public.inquiries(property_id, status);
create index if not exists idx_inquiries_sender on public.inquiries(sender_id);

-- 3.13 Invitation Codes (Kode Undangan 8 Karakter)
create table if not exists public.invitation_codes (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.rooms(id) on delete cascade,
  property_id uuid not null references public.properties(id) on delete cascade,
  code text not null unique,
  created_by uuid not null references public.profiles(id) on delete cascade,
  expires_at timestamptz not null default now() + interval '7 days',
  status inv_code_status not null default 'active',
  used_by uuid references public.profiles(id) on delete set null,
  used_at timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists idx_inv_codes_lookup on public.invitation_codes(code, status);

-- 3.14 Invitation Attempts (Pencegahan Serangan Brute-force Kode)
create table if not exists public.invitation_attempts (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  success boolean not null,
  created_at timestamptz not null default now()
);
create index if not exists idx_inv_attempts_user on public.invitation_attempts(user_id, created_at desc);

-- 3.15 Occupancies (Kontrak Hunian Kamar Aktif)
create table if not exists public.occupancies (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.rooms(id) on delete cascade,
  property_id uuid not null references public.properties(id) on delete cascade,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  invitation_id uuid references public.invitation_codes(id) on delete set null,
  start_date date not null default current_date,
  end_date date,
  monthly_rent_idr integer not null check (monthly_rent_idr > 0),
  due_day smallint not null default 1 check (due_day between 1 and 28),
  status occ_status not null default 'active',
  created_at timestamptz not null default now()
);
create unique index if not exists idx_one_active_occ_room on public.occupancies(room_id) where status = 'active';

-- 3.16 Invoices (Tagihan Sewa Bulanan Penghuni)
create table if not exists public.invoices (
  id uuid primary key default gen_random_uuid(),
  occupancy_id uuid not null references public.occupancies(id) on delete cascade,
  property_id uuid not null references public.properties(id) on delete cascade,
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  period date not null, -- Format tanggal awal bulan: 'YYYY-MM-01'
  amount_idr integer not null check (amount_idr > 0),
  due_date date not null,
  status invoice_status not null default 'unpaid',
  note text,
  created_at timestamptz not null default now(),
  unique (occupancy_id, period)
);
create index if not exists idx_invoices_tenant on public.invoices(tenant_id, period desc);
create index if not exists idx_invoices_owner on public.invoices(owner_id, status);

-- 3.17 Rent Payments (Pembayaran Sewa & Bukti Transfer)
create table if not exists public.rent_payments (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references public.invoices(id) on delete cascade,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  amount_idr integer not null check (amount_idr > 0),
  paid_at timestamptz not null default now(),
  method pay_method not null default 'transfer',
  proof_path text,
  note text,
  status rent_pay_status not null default 'awaiting_verification',
  reject_reason text,
  verified_by uuid references public.profiles(id) on delete set null,
  verified_at timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists idx_rent_payments_inv on public.rent_payments(invoice_id);

-- 3.18 Complaints (Tiket Pengaduan Masalah Fasilitas)
create table if not exists public.complaints (
  id uuid primary key default gen_random_uuid(),
  occupancy_id uuid not null references public.occupancies(id) on delete cascade,
  property_id uuid not null references public.properties(id) on delete cascade,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  category cmp_category not null default 'lainnya',
  description text not null,
  status cmp_status not null default 'new',
  owner_response text,
  resolved_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_complaints_owner on public.complaints(owner_id, status);
create index if not exists idx_complaints_tenant on public.complaints(tenant_id);

-- 3.19 Complaint Photos (Lampiran Foto Bukti Keluhan)
create table if not exists public.complaint_photos (
  id uuid primary key default gen_random_uuid(),
  complaint_id uuid not null references public.complaints(id) on delete cascade,
  storage_path text not null
);

-- 3.20 Notifications (Notifikasi Dalam Aplikasi)
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  type text not null,
  title text not null,
  body text,
  data jsonb not null default '{}'::jsonb,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);
create index if not exists idx_notifications_user on public.notifications(user_id, is_read, created_at desc);

-- 3.21 Device Tokens (FCM Push Notifications)
create table if not exists public.device_tokens (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  token text not null unique,
  platform text not null default 'android',
  created_at timestamptz not null default now()
);

-- 3.22 Audit Logs (Jejak Rekam Aktivitas Vendor/Admin)
create table if not exists public.audit_logs (
  id bigint generated always as identity primary key,
  actor_id uuid references public.profiles(id) on delete set null,
  action text not null,
  entity_type text,
  entity_id uuid,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

-- 3.23 Plans (Definisi Paket Langganan Pemilik Kos)
create table if not exists public.plans (
  id uuid primary key default gen_random_uuid(),
  code sub_plan_code not null unique,
  name text not null,
  description text,
  max_properties integer, -- NULL menandakan Unlimited lokasi
  max_rooms integer,      -- NULL menandakan Unlimited kamar gabungan
  price_idr integer not null default 0,
  duration_days integer,  -- NULL menandakan selamanya (misal untuk paket Free)
  features jsonb not null default '[]'::jsonb,
  is_active boolean not null default true,
  sort_order smallint not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3.24 Subscriptions (Langganan Aktif & Riwayat Pemilik)
create table if not exists public.subscriptions (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  plan_id uuid not null references public.plans(id) on delete restrict,
  starts_at timestamptz not null default now(),
  ends_at timestamptz, -- NULL menandakan tidak ada batas waktu (Free)
  status sub_status not null default 'active',
  auto_renew boolean not null default false,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_subscriptions_owner on public.subscriptions(owner_id, status);
create index if not exists idx_subscriptions_active on public.subscriptions(owner_id, ends_at) where status = 'active';

-- 3.25 Subscription Transactions (Transaksi Pembayaran Langganan)
create table if not exists public.subscription_transactions (
  id uuid primary key default gen_random_uuid(),
  subscription_id uuid references public.subscriptions(id) on delete set null,
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  plan_id uuid not null references public.plans(id) on delete restrict,
  amount_idr integer not null check (amount_idr >= 0),
  payment_method text not null default 'transfer',
  proof_path text,
  status sub_pay_status not null default 'pending',
  verified_by uuid references public.profiles(id) on delete set null,
  verified_at timestamptz,
  reject_reason text,
  created_at timestamptz not null default now()
);
create index if not exists idx_sub_trans_owner on public.subscription_transactions(owner_id, created_at desc);

-- 3.26 Login Attempts (Proteksi Brute Force 5x Gagal & Suspend 30 Menit)
create table if not exists public.login_attempts (
  id uuid primary key default gen_random_uuid(),
  email text not null unique,
  failed_count int not null default 0,
  locked_until timestamptz,
  last_attempt_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);
create index if not exists idx_login_attempts_email on public.login_attempts(email);
create index if not exists idx_login_attempts_locked on public.login_attempts(locked_until) where locked_until is not null;

-- =============================================================================
-- 4. FUNGSI BANTU DAN TRIGGER DATABASE
-- =============================================================================

-- Fungsi pembantu: Cek apakah user pemanggil adalah admin
create or replace function public.is_admin()
returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((select p.is_admin from public.profiles p where p.id = auth.uid()), false);
$$;

-- Trigger 1: Otomatis membuat baris profil saat akun baru terdaftar di auth.users
create or replace function public.handle_new_user()
returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, full_name, phone)
  values (
    new.id,
    coalesce(new.raw_user_meta_data->>'full_name', ''),
    new.raw_user_meta_data->>'phone'
  )
  on conflict (id) do update set
    full_name = coalesce(excluded.full_name, public.profiles.full_name),
    phone = coalesce(excluded.phone, public.profiles.phone);
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Trigger 2: Mencegah perubahan langsung status 'published' lewat PATCH sederhana
create or replace function public.block_direct_publish()
returns trigger
language plpgsql as $$
begin
  if new.status = 'published' and old.status is distinct from 'published'
     and coalesce(current_setting('app.allow_publish', true), '') <> 'on' then
    raise exception 'USE_PUBLISH_RPC' using hint = 'Gunakan RPC rpc_publish_property untuk menerbitkan kos.';
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_block_publish on public.properties;
create trigger trg_block_publish
  before update on public.properties
  for each row execute function public.block_direct_publish();

-- Trigger 3: Otomatis perbarui status_updated_at pada kamar
create or replace function public.touch_room()
returns trigger
language plpgsql as $$
begin
  if new.status is distinct from old.status then
    new.status_updated_at := now();
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_touch_room on public.rooms;
create trigger trg_touch_room
  before update on public.rooms
  for each row execute function public.touch_room();

-- Trigger 4: Otomatis sinkronisasi min_price_idr pada properti kos
create or replace function public.sync_min_price()
returns trigger
language plpgsql security definer set search_path = public as $$
declare
  pid uuid := case when tg_op = 'DELETE' then old.property_id else new.property_id end;
begin
  update public.properties
  set min_price_idr = coalesce((select min(price_idr) from public.rooms where property_id = pid), 0),
      updated_at = now()
  where id = pid;
  return null;
end;
$$;

drop trigger if exists trg_sync_price on public.rooms;
create trigger trg_sync_price
  after insert or update of price_idr or delete on public.rooms
  for each row execute function public.sync_min_price();

-- Trigger 5: Pengaduan baru otomatis mengisi tenant_id, property_id, dan owner_id dari hunian aktif
create or replace function public.fill_complaint_details()
returns trigger
language plpgsql security definer set search_path = public as $$
declare
  v_occ public.occupancies%rowtype;
begin
  if auth.uid() is not null then
    select * into v_occ
    from public.occupancies
    where id = new.occupancy_id and tenant_id = auth.uid() and status = 'active';

    if not found then
      raise exception 'NOT_ACTIVE_RESIDENT' using hint = 'Anda hanya dapat membuat pengaduan untuk kamar yang sedang aktif Anda huni.';
    end if;
  else
    select * into v_occ
    from public.occupancies
    where id = new.occupancy_id and status = 'active';

    if not found then
      raise exception 'NOT_ACTIVE_OCCUPANCY' using hint = 'Hunian aktif tidak ditemukan untuk pengaduan ini.';
    end if;
  end if;

  new.tenant_id := coalesce(new.tenant_id, v_occ.tenant_id);
  new.property_id := coalesce(new.property_id, v_occ.property_id);
  select owner_id into new.owner_id from public.properties where id = v_occ.property_id;
  return new;
end;
$$;

drop trigger if exists trg_fill_complaint on public.complaints;
create trigger trg_fill_complaint
  before insert on public.complaints
  for each row execute function public.fill_complaint_details();

-- -----------------------------------------------------------------------------
-- Trigger & Fungsi Manajemen Paket Langganan Pemilik Kos
-- -----------------------------------------------------------------------------

-- Dapatkan paket aktif pemilik kos
create or replace function public.fn_get_active_owner_plan(p_owner_id uuid)
returns table (
  plan_id uuid,
  code sub_plan_code,
  name text,
  max_properties integer,
  max_rooms integer,
  starts_at timestamptz,
  ends_at timestamptz,
  is_expired boolean
)
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  v_rec record;
begin
  select
    s.plan_id,
    p.code,
    p.name,
    p.max_properties,
    p.max_rooms,
    s.starts_at,
    s.ends_at,
    false as is_expired
  into v_rec
  from public.subscriptions s
  join public.plans p on p.id = s.plan_id
  where s.owner_id = p_owner_id
    and s.status = 'active'
    and (s.ends_at is null or s.ends_at >= now())
  order by s.created_at desc
  limit 1;

  if found then
    return query select
      v_rec.plan_id, v_rec.code, v_rec.name, v_rec.max_properties, v_rec.max_rooms,
      v_rec.starts_at, v_rec.ends_at, v_rec.is_expired;
    return;
  end if;

  -- Fallback ke Paket Free jika tidak ada langganan berbayar aktif
  select
    p.id as plan_id, p.code, p.name, p.max_properties, p.max_rooms,
    now() as starts_at, null::timestamptz as ends_at, true as is_expired
  into v_rec
  from public.plans p
  where p.code = 'free'
  limit 1;

  return query select
    v_rec.plan_id, v_rec.code, v_rec.name, v_rec.max_properties, v_rec.max_rooms,
    v_rec.starts_at, v_rec.ends_at, v_rec.is_expired;
end;
$$;

-- Validasi Kuota Lokasi Kos saat Menambah Properti
create or replace function public.trg_check_property_quota()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_plan record;
  v_current_count integer;
begin
  select * into v_plan from public.fn_get_active_owner_plan(new.owner_id);

  if v_plan.max_properties is not null then
    select count(*) into v_current_count
    from public.properties
    where owner_id = new.owner_id;

    if v_current_count >= v_plan.max_properties then
      raise exception 'Batas lokasi paket % sudah tercapai (% dari %). Upgrade paket untuk menambahkan lokasi kos.',
        v_plan.name, v_current_count, v_plan.max_properties
        using errcode = 'P0001';
    end if;
  end if;

  return new;
end;
$$;

drop trigger if exists trg_validate_property_quota on public.properties;
create trigger trg_validate_property_quota
  before insert on public.properties
  for each row execute function public.trg_check_property_quota();

-- Validasi Kuota Kamar Gabungan saat Menambah Kamar
create or replace function public.trg_check_room_quota()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_owner_id uuid;
  v_plan record;
  v_current_rooms integer;
begin
  select owner_id into v_owner_id from public.properties where id = new.property_id;
  if v_owner_id is null then
    raise exception 'Properti tidak ditemukan.' using errcode = 'P0002';
  end if;

  select * into v_plan from public.fn_get_active_owner_plan(v_owner_id);

  if v_plan.max_rooms is not null then
    select count(*) into v_current_rooms
    from public.rooms r
    join public.properties p on p.id = r.property_id
    where p.owner_id = v_owner_id;

    if v_current_rooms >= v_plan.max_rooms then
      raise exception 'Batas kamar paket % sudah tercapai (% dari %). Upgrade paket untuk menambahkan kamar.',
        v_plan.name, v_current_rooms, v_plan.max_rooms
        using errcode = 'P0003';
    end if;
  end if;

  return new;
end;
$$;

drop trigger if exists trg_validate_room_quota on public.rooms;
create trigger trg_validate_room_quota
  before insert on public.rooms
  for each row execute function public.trg_check_room_quota();

-- Otomatis Pasang Paket Free saat Akun Pemilik Didaftarkan
create or replace function public.trg_assign_default_free_plan()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_free_plan_id uuid;
begin
  select id into v_free_plan_id from public.plans where code = 'free' limit 1;
  if v_free_plan_id is not null then
    insert into public.subscriptions (owner_id, plan_id, starts_at, ends_at, status, notes)
    values (new.user_id, v_free_plan_id, now(), null, 'active', 'Paket Free Otomatis saat Pemilik Didaftarkan')
    on conflict do nothing;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_owner_auto_free_plan on public.owner_profiles;
create trigger trg_owner_auto_free_plan
  after insert on public.owner_profiles
  for each row execute function public.trg_assign_default_free_plan();

-- =============================================================================
-- 5. STORED PROCEDURES / RPC FUNCTIONS
-- =============================================================================

-- RPC 1: Cari Kos Berpaginasi dengan Multi-Filter Lengkap
create or replace function public.rpc_search_properties(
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
    (
      select pp.storage_path
      from public.property_photos pp
      where pp.property_id = p.id
      order by pp.is_cover desc, pp.sort_order asc
      limit 1
    ) as cover_path,
    (
      select count(*)
      from public.rooms r
      where r.property_id = p.id and r.status = 'available'
    ) as available_rooms
  from public.properties p
  join public.owner_profiles op on op.user_id = p.owner_id
  where p.status = 'published'
    and op.is_active = true
    and (
      p_query is null
      or p.name ilike '%' || p_query || '%'
      or p.address ilike '%' || p_query || '%'
    )
    and (p_district is null or p.district = p_district)
    and (p_type is null or p.property_type::text = p_type)
    and (p_min_price is null or p.min_price_idr >= p_min_price)
    and (p_max_price is null or p.min_price_idr <= p_max_price)
    and (
      p_facility_ids is null or
      p_facility_ids <@ (
        select coalesce(array_agg(pf.facility_id::int), '{}'::int[])
        from public.property_facilities pf
        where pf.property_id = p.id
      )
    )
    and (
      not p_only_available or
      exists (select 1 from public.rooms r where r.property_id = p.id and r.status = 'available')
    )
  order by p.published_at desc nulls last
  limit p_limit offset p_offset;
$$;

-- RPC 2: Ambil Kontak WhatsApp Pemilik (Hanya Pengguna yang Telah Login)
create or replace function public.rpc_get_owner_contact(p_property_id uuid)
returns text
language plpgsql security definer set search_path = public as $$
declare
  w_contact text;
begin
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED' using hint = 'Login terlebih dahulu untuk menghubungi pemilik.';
  end if;

  select contact_whatsapp into w_contact
  from public.properties
  where id = p_property_id and status = 'published';

  if not found then
    raise exception 'PROPERTY_NOT_FOUND' using hint = 'Properti tidak ditemukan atau belum dipublikasikan.';
  end if;

  return w_contact;
end;
$$;

-- RPC 3: Pengajuan Pendaftaran Pemilik Kos (Mode Gratis)
create or replace function public.rpc_submit_owner_application(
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
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED';
  end if;

  if exists (select 1 from public.owner_applications where user_id = auth.uid() and status = 'pending') then
    raise exception 'PENDING_APPLICATION_EXISTS' using hint = 'Anda telah memiliki pengajuan yang sedang menunggu verifikasi.';
  end if;

  insert into public.owner_applications (
    user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name
  ) values (
    auth.uid(), trim(p_business_name), trim(p_whatsapp), trim(p_bank_name), trim(p_account_no), trim(p_account_name)
  ) returning id into v_app_id;

  return v_app_id;
end;
$$;

-- RPC 4: Verifikasi Pengajuan Pemilik oleh Vendor/Admin
create or replace function public.rpc_review_owner_application(
  p_application_id uuid,
  p_approve boolean,
  p_reason text default null
)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_app public.owner_applications%rowtype;
begin
  if not public.is_admin() then
    raise exception 'NOT_ADMIN' using hint = 'Hanya administrator Vendor yang berhak menyetujui pengajuan.';
  end if;

  select * into v_app
  from public.owner_applications
  where id = p_application_id and status = 'pending';

  if not found then
    raise exception 'APPLICATION_NOT_FOUND';
  end if;

  if p_approve then
    update public.owner_applications
    set status = 'approved', reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;

    insert into public.owner_profiles (
      user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name, is_active
    ) values (
      v_app.user_id, v_app.business_name, v_app.whatsapp_number, v_app.bank_name, v_app.bank_account_number, v_app.bank_account_name, true
    ) on conflict (user_id) do update set
      business_name = excluded.business_name,
      whatsapp_number = excluded.whatsapp_number,
      bank_name = excluded.bank_name,
      bank_account_number = excluded.bank_account_number,
      bank_account_name = excluded.bank_account_name,
      is_active = true;

    insert into public.notifications (user_id, type, title, body)
    values (
      v_app.user_id,
      'owner_approved',
      'Pengajuan Pemilik Disetujui',
      'Selamat, akun Anda telah diverifikasi sebagai Pemilik Kos. Beralihlah ke Mode Kelola Kos untuk mulai menerbitkan kos secara gratis.'
    );

    insert into public.audit_logs (actor_id, action, entity_type, entity_id, metadata)
    values (auth.uid(), 'APPROVE_OWNER', 'owner_applications', p_application_id, jsonb_build_object('user_id', v_app.user_id));
  else
    update public.owner_applications
    set status = 'rejected', reject_reason = p_reason, reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;

    insert into public.notifications (user_id, type, title, body)
    values (
      v_app.user_id,
      'owner_rejected',
      'Pengajuan Pemilik Ditolak',
      coalesce(p_reason, 'Pengajuan Anda belum memenuhi persyaratan pendaftaran pemilik kos.')
    );

    insert into public.audit_logs (actor_id, action, entity_type, entity_id, metadata)
    values (auth.uid(), 'REJECT_OWNER', 'owner_applications', p_application_id, jsonb_build_object('reason', p_reason));
  end if;
end;
$$;

-- RPC 5: Publikasi Properti Kos (Validasi Kelengkapan Data)
create or replace function public.rpc_publish_property(p_property_id uuid)
returns void
language plpgsql security definer set search_path = public as $$
declare
  p public.properties%rowtype;
  photo_cnt int;
  room_cnt int;
begin
  select * into p
  from public.properties
  where id = p_property_id and owner_id = auth.uid();

  if not found then
    raise exception 'PROPERTY_NOT_FOUND';
  end if;

  select count(*) into photo_cnt from public.property_photos where property_id = p_property_id;
  select count(*) into room_cnt from public.rooms where property_id = p_property_id;

  if p.address is null or p.latitude is null or p.longitude is null or photo_cnt < 1 or room_cnt < 1 then
    raise exception 'PROPERTY_INCOMPLETE'
      using hint = 'Lengkapi alamat, koordinat peta GPS, minimal 1 foto kos, dan minimal 1 kamar sebelum publikasi.';
  end if;

  perform set_config('app.allow_publish', 'on', true);
  update public.properties
  set status = 'published', published_at = now(), updated_at = now()
  where id = p_property_id;
end;
$$;

-- RPC 6: Buat Kode Undangan Kamar (8 Karakter Acak)
create or replace function public.rpc_create_invitation(p_room_id uuid)
returns text
language plpgsql security definer set search_path = public as $$
declare
  v_code text;
  v_prop_id uuid;
begin
  select p.id into v_prop_id
  from public.rooms r
  join public.properties p on p.id = r.property_id
  where r.id = p_room_id and p.owner_id = auth.uid();

  if not found then
    raise exception 'NOT_ROOM_OWNER' using hint = 'Kamar tidak ditemukan atau bukan milik properti Anda.';
  end if;

  if exists (select 1 from public.occupancies where room_id = p_room_id and status = 'active') then
    raise exception 'ROOM_OCCUPIED' using hint = 'Kamar ini masih memiliki hunian aktif.';
  end if;

  -- Hasilkan 8 karakter alfanumerik kapital acak
  v_code := upper(substring(replace(replace(encode(gen_random_bytes(6), 'base64'), '/', 'X'), '+', 'Y') from 1 for 8));

  -- Nonaktifkan kode aktif lama pada kamar ini jika ada
  update public.invitation_codes
  set status = 'revoked'
  where room_id = p_room_id and status = 'active';

  insert into public.invitation_codes (room_id, property_id, code, created_by)
  values (p_room_id, v_prop_id, v_code, auth.uid());

  return v_code;
end;
$$;

-- RPC 7: Penebusan Kode Undangan Kamar (Transaksi Atomik)
create or replace function public.rpc_redeem_invitation(p_code text)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  v_inv public.invitation_codes%rowtype;
  v_room public.rooms%rowtype;
  v_fail_cnt int;
  v_occ_id uuid;
begin
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED';
  end if;

  -- Batasi percobaan brute-force: maksimal 5 kali gagal per jam
  select count(*) into v_fail_cnt
  from public.invitation_attempts
  where user_id = auth.uid() and not success and created_at > now() - interval '1 hour';

  if v_fail_cnt >= 5 then
    raise exception 'INVITE_RATE_LIMIT' using hint = 'Terlalu banyak percobaan kode salah. Coba lagi dalam 1 jam.';
  end if;

  select * into v_inv
  from public.invitation_codes
  where code = upper(trim(p_code));

  if not found or v_inv.status <> 'active' then
    insert into public.invitation_attempts (user_id, success) values (auth.uid(), false);
    raise exception 'INVITE_INVALID' using hint = 'Kode undangan salah atau sudah tidak aktif.';
  end if;

  if v_inv.expires_at < now() then
    update public.invitation_codes set status = 'expired' where id = v_inv.id;
    insert into public.invitation_attempts (user_id, success) values (auth.uid(), false);
    raise exception 'INVITE_EXPIRED' using hint = 'Masa berlaku kode undangan telah habis (7 hari). Minta kode baru ke pemilik.';
  end if;

  select * into v_room from public.rooms where id = v_inv.room_id;
  if v_room.status = 'occupied' then
    raise exception 'ROOM_OCCUPIED' using hint = 'Kamar ini sudah terisi.';
  end if;

  -- Eksekusi Atomik Penebusan
  update public.invitation_codes
  set status = 'used', used_by = auth.uid(), used_at = now()
  where id = v_inv.id;

  update public.rooms
  set status = 'occupied', status_updated_at = now()
  where id = v_room.id;

  insert into public.occupancies (
    room_id, property_id, tenant_id, invitation_id, monthly_rent_idr, due_day
  ) values (
    v_room.id, v_inv.property_id, auth.uid(), v_inv.id, v_room.price_idr, 1
  ) returning id into v_occ_id;

  insert into public.invitation_attempts (user_id, success) values (auth.uid(), true);

  -- Notifikasi ke pemilik kos
  insert into public.notifications (user_id, type, title, body, data)
  values (
    v_inv.created_by,
    'room_claimed',
    'Kamar Telah Dihuni',
    'Kode undangan kamar ' || v_room.name || ' telah berhasil ditebus oleh penghuni baru.',
    jsonb_build_object('occupancy_id', v_occ_id, 'room_id', v_room.id)
  );

  return jsonb_build_object(
    'occupancy_id', v_occ_id,
    'room_id', v_room.id,
    'property_id', v_inv.property_id,
    'start_date', current_date
  );
end;
$$;

-- RPC 8: Akhiri Masa Hunian Kamar
create or replace function public.rpc_end_occupancy(p_occupancy_id uuid)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_occ public.occupancies%rowtype;
begin
  select o.* into v_occ
  from public.occupancies o
  join public.properties p on p.id = o.property_id
  where o.id = p_occupancy_id and p.owner_id = auth.uid() and o.status = 'active';

  if not found then
    raise exception 'OCCUPANCY_NOT_FOUND' using hint = 'Data hunian tidak ditemukan atau bukan milik properti Anda.';
  end if;

  update public.occupancies
  set status = 'ended', end_date = current_date
  where id = p_occupancy_id;

  update public.rooms
  set status = 'available', status_updated_at = now()
  where id = v_occ.room_id;

  insert into public.notifications (user_id, type, title, body)
  values (v_occ.tenant_id, 'occupancy_ended', 'Masa Sewa Berakhir', 'Masa tinggal Anda di kamar kos telah diakhiri oleh pemilik.');
end;
$$;

-- RPC 9: Verifikasi Pembayaran Sewa Bulanan oleh Pemilik Kos
create or replace function public.rpc_verify_rent_payment(
  p_payment_id uuid,
  p_approve boolean,
  p_reason text default null
)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_pay public.rent_payments%rowtype;
  v_inv public.invoices%rowtype;
begin
  select * into v_pay
  from public.rent_payments
  where id = p_payment_id and status = 'awaiting_verification';

  if not found then
    raise exception 'PAYMENT_NOT_FOUND' using hint = 'Transaksi pembayaran tidak ditemukan atau sudah diproses.';
  end if;

  select * into v_inv
  from public.invoices
  where id = v_pay.invoice_id and owner_id = auth.uid();

  if not found then
    raise exception 'NOT_INVOICE_OWNER' using hint = 'Anda tidak berhak memverifikasi tagihan ini.';
  end if;

  if p_approve then
    update public.rent_payments
    set status = 'verified', verified_by = auth.uid(), verified_at = now()
    where id = p_payment_id;

    update public.invoices
    set status = 'paid'
    where id = v_pay.invoice_id;

    insert into public.notifications (user_id, type, title, body)
    values (v_pay.tenant_id, 'rent_verified', 'Pembayaran Sewa Diterima', 'Bukti pembayaran sewa Anda telah diverifikasi LUNAS oleh pemilik kos.');
  else
    update public.rent_payments
    set status = 'rejected', reject_reason = p_reason, verified_by = auth.uid(), verified_at = now()
    where id = p_payment_id;

    update public.invoices
    set status = 'unpaid'
    where id = v_pay.invoice_id;

    insert into public.notifications (user_id, type, title, body)
    values (v_pay.tenant_id, 'rent_rejected', 'Pembayaran Sewa Ditolak', coalesce(p_reason, 'Bukti transfer tidak valid. Silakan unggah bukti yang benar.'));
  end if;
end;
$$;

-- RPC 10: Generate Tagihan Sewa Bulanan Terjadwal (pg_cron / Supabase Edge Functions)
create or replace function public.rpc_generate_monthly_invoices()
returns integer
language plpgsql security definer set search_path = public as $$
declare
  v_count integer := 0;
  v_period date := date_trunc('month', current_date)::date;
  rec record;
begin
  for rec in (
    select
      o.id as occ_id,
      o.property_id as prop_id,
      p.owner_id as own_id,
      o.tenant_id as ten_id,
      o.monthly_rent_idr as rent_amount,
      make_date(extract(year from current_date)::int, extract(month from current_date)::int, o.due_day::int) as calc_due_date
    from public.occupancies o
    join public.properties p on p.id = o.property_id
    where o.status = 'active'
      and not exists (
        select 1 from public.invoices i
        where i.occupancy_id = o.id and i.period = v_period
      )
  ) loop
    insert into public.invoices (
      occupancy_id, property_id, owner_id, tenant_id, period, amount_idr, due_date, status
    ) values (
      rec.occ_id, rec.prop_id, rec.own_id, rec.ten_id, v_period, rec.rent_amount, rec.calc_due_date, 'unpaid'
    );

    insert into public.notifications (user_id, type, title, body)
    values (rec.ten_id, 'invoice_generated', 'Tagihan Sewa Baru', 'Tagihan sewa kos bulan ini telah diterbitkan. Silakan cek menu Tagihan.');

    v_count := v_count + 1;
  end loop;

  return v_count;
end;
$$;

-- RPC 11: Ambil Ringkasan Kuota Paket Langganan Pemilik Kos
create or replace function public.rpc_get_owner_subscription_usage(
  p_owner_id uuid default auth.uid()
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_plan record;
  v_props_count integer;
  v_rooms_count integer;
begin
  select * into v_plan from public.fn_get_active_owner_plan(p_owner_id);

  select count(*) into v_props_count
  from public.properties
  where owner_id = p_owner_id;

  select count(*) into v_rooms_count
  from public.rooms r
  join public.properties p on p.id = r.property_id
  where p.owner_id = p_owner_id;

  return jsonb_build_object(
    'plan_id', v_plan.plan_id,
    'plan_code', v_plan.code,
    'plan_name', v_plan.name,
    'max_properties', v_plan.max_properties,
    'used_properties', v_props_count,
    'is_properties_unlimited', (v_plan.max_properties is null),
    'max_rooms', v_plan.max_rooms,
    'used_rooms', v_rooms_count,
    'is_rooms_unlimited', (v_plan.max_rooms is null),
    'starts_at', v_plan.starts_at,
    'ends_at', v_plan.ends_at,
    'is_expired', v_plan.is_expired
  );
end;
$$;

-- =============================================================================
-- 6. PENGATURAN SUPABASE STORAGE BUCKETS
-- =============================================================================
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('property-photos', 'property-photos', true, 1048576, array['image/jpeg', 'image/png', 'image/webp']),
  ('room-photos', 'room-photos', true, 1048576, array['image/jpeg', 'image/png', 'image/webp']),
  ('avatars', 'avatars', true, 524288, array['image/jpeg', 'image/png', 'image/webp']),
  ('rent-proofs', 'rent-proofs', false, 2097152, array['image/jpeg', 'image/png', 'image/webp']),
  ('complaint-photos', 'complaint-photos', false, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- =============================================================================
-- 7. KEBIJAKAN ROW LEVEL SECURITY (RLS)
-- =============================================================================

-- Aktifkan RLS di seluruh tabel
alter table public.profiles enable row level security;
alter table public.owner_applications enable row level security;
alter table public.owner_profiles enable row level security;
alter table public.properties enable row level security;
alter table public.property_photos enable row level security;
alter table public.facilities enable row level security;
alter table public.property_facilities enable row level security;
alter table public.rooms enable row level security;
alter table public.room_photos enable row level security;
alter table public.room_facilities enable row level security;
alter table public.favorites enable row level security;
alter table public.inquiries enable row level security;
alter table public.invitation_codes enable row level security;
alter table public.invitation_attempts enable row level security;
alter table public.occupancies enable row level security;
alter table public.invoices enable row level security;
alter table public.rent_payments enable row level security;
alter table public.complaints enable row level security;
alter table public.complaint_photos enable row level security;
alter table public.notifications enable row level security;
alter table public.device_tokens enable row level security;
alter table public.audit_logs enable row level security;
alter table public.plans enable row level security;
alter table public.subscriptions enable row level security;
alter table public.subscription_transactions enable row level security;
alter table public.login_attempts enable row level security;

-- 7.1 Profiles
drop policy if exists "Profiles read public" on public.profiles;
create policy "Profiles read public" on public.profiles for select using (true);

drop policy if exists "Users update own profile" on public.profiles;
create policy "Users update own profile" on public.profiles for update
  using (auth.uid() = id)
  with check (auth.uid() = id and is_admin = (select p.is_admin from public.profiles p where p.id = auth.uid()));

-- 7.2 Owner Applications
drop policy if exists "Applicants and admin view applications" on public.owner_applications;
create policy "Applicants and admin view applications" on public.owner_applications for select
  using (user_id = auth.uid() or public.is_admin());

drop policy if exists "Users insert application" on public.owner_applications;
create policy "Users insert application" on public.owner_applications for insert
  with check (user_id = auth.uid());

-- 7.3 Owner Profiles
drop policy if exists "Owner profiles viewable" on public.owner_profiles;
create policy "Owner profiles viewable" on public.owner_profiles for select
  using (true);

drop policy if exists "Owners update own profile" on public.owner_profiles;
create policy "Owners update own profile" on public.owner_profiles for update
  using (user_id = auth.uid());

-- 7.4 Facilities & Perantara (Public Read)
drop policy if exists "Facilities read public" on public.facilities;
create policy "Facilities read public" on public.facilities for select using (true);

drop policy if exists "Property facilities read public" on public.property_facilities;
create policy "Property facilities read public" on public.property_facilities for select using (true);
drop policy if exists "Owners manage property facilities" on public.property_facilities;
create policy "Owners manage property facilities" on public.property_facilities for all
  using (exists (select 1 from public.properties p where p.id = property_facilities.property_id and p.owner_id = auth.uid()));

drop policy if exists "Room facilities read public" on public.room_facilities;
create policy "Room facilities read public" on public.room_facilities for select using (true);
drop policy if exists "Owners manage room facilities" on public.room_facilities;
create policy "Owners manage room facilities" on public.room_facilities for all
  using (exists (
    select 1 from public.rooms r
    join public.properties p on p.id = r.property_id
    where r.id = room_facilities.room_id and p.owner_id = auth.uid()
  ));

-- 7.5 Properties
drop policy if exists "Properties viewable" on public.properties;
create policy "Properties viewable" on public.properties for select
  using (status = 'published' or owner_id = auth.uid() or public.is_admin());

drop policy if exists "Owners insert properties" on public.properties;
create policy "Owners insert properties" on public.properties for insert
  with check (owner_id = auth.uid() and exists (select 1 from public.owner_profiles op where op.user_id = auth.uid() and op.is_active = true));

drop policy if exists "Owners update own properties" on public.properties;
create policy "Owners update own properties" on public.properties for update
  using (owner_id = auth.uid());

drop policy if exists "Owners archive properties" on public.properties;
create policy "Owners archive properties" on public.properties for delete
  using (owner_id = auth.uid());

-- 7.6 Property Photos
drop policy if exists "Property photos viewable" on public.property_photos;
create policy "Property photos viewable" on public.property_photos for select
  using (exists (
    select 1 from public.properties p
    where p.id = property_photos.property_id and (p.status = 'published' or p.owner_id = auth.uid() or public.is_admin())
  ));

drop policy if exists "Owners manage property photos" on public.property_photos;
create policy "Owners manage property photos" on public.property_photos for all
  using (exists (select 1 from public.properties p where p.id = property_photos.property_id and p.owner_id = auth.uid()));

-- 7.7 Rooms
drop policy if exists "Rooms viewable" on public.rooms;
create policy "Rooms viewable" on public.rooms for select
  using (exists (
    select 1 from public.properties p
    where p.id = rooms.property_id and (p.status = 'published' or p.owner_id = auth.uid() or public.is_admin())
  ));

drop policy if exists "Owners manage rooms" on public.rooms;
create policy "Owners manage rooms" on public.rooms for all
  using (exists (select 1 from public.properties p where p.id = rooms.property_id and p.owner_id = auth.uid()));

-- 7.8 Room Photos
drop policy if exists "Room photos viewable" on public.room_photos;
create policy "Room photos viewable" on public.room_photos for select
  using (exists (
    select 1 from public.rooms r
    join public.properties p on p.id = r.property_id
    where r.id = room_photos.room_id and (p.status = 'published' or p.owner_id = auth.uid() or public.is_admin())
  ));

drop policy if exists "Owners manage room photos" on public.room_photos;
create policy "Owners manage room photos" on public.room_photos for all
  using (exists (
    select 1 from public.rooms r
    join public.properties p on p.id = r.property_id
    where r.id = room_photos.room_id and p.owner_id = auth.uid()
  ));

-- 7.9 Favorites
drop policy if exists "Users view own favorites" on public.favorites;
create policy "Users view own favorites" on public.favorites for select using (user_id = auth.uid());
drop policy if exists "Users insert own favorites" on public.favorites;
create policy "Users insert own favorites" on public.favorites for insert with check (user_id = auth.uid());
drop policy if exists "Users delete own favorites" on public.favorites;
create policy "Users delete own favorites" on public.favorites for delete using (user_id = auth.uid());

-- 7.10 Inquiries
drop policy if exists "Inquiries visible to sender and owner" on public.inquiries;
create policy "Inquiries visible to sender and owner" on public.inquiries for select
  using (sender_id = auth.uid() or exists (select 1 from public.properties p where p.id = inquiries.property_id and p.owner_id = auth.uid()));

drop policy if exists "Users insert inquiry" on public.inquiries;
create policy "Users insert inquiry" on public.inquiries for insert
  with check (sender_id = auth.uid());

drop policy if exists "Owners update inquiry status" on public.inquiries;
create policy "Owners update inquiry status" on public.inquiries for update
  using (exists (select 1 from public.properties p where p.id = inquiries.property_id and p.owner_id = auth.uid()));

-- 7.11 Invitation Codes
drop policy if exists "Owners manage invitation codes" on public.invitation_codes;
create policy "Owners manage invitation codes" on public.invitation_codes for all
  using (exists (select 1 from public.properties p where p.id = invitation_codes.property_id and p.owner_id = auth.uid()));

-- 7.12 Occupancies
drop policy if exists "Occupancies visible to resident and owner" on public.occupancies;
create policy "Occupancies visible to resident and owner" on public.occupancies for select
  using (tenant_id = auth.uid() or exists (select 1 from public.properties p where p.id = occupancies.property_id and p.owner_id = auth.uid()));

-- 7.13 Invoices
drop policy if exists "Invoices visible to tenant and owner" on public.invoices;
create policy "Invoices visible to tenant and owner" on public.invoices for select
  using (tenant_id = auth.uid() or owner_id = auth.uid());

-- 7.14 Rent Payments
drop policy if exists "Rent payments visible to tenant and owner" on public.rent_payments;
create policy "Rent payments visible to tenant and owner" on public.rent_payments for select
  using (tenant_id = auth.uid() or exists (select 1 from public.invoices i where i.id = rent_payments.invoice_id and i.owner_id = auth.uid()));

drop policy if exists "Tenants insert rent payment" on public.rent_payments;
create policy "Tenants insert rent payment" on public.rent_payments for insert
  with check (tenant_id = auth.uid());

-- 7.15 Complaints & Complaint Photos
drop policy if exists "Complaints visible to tenant and owner" on public.complaints;
create policy "Complaints visible to tenant and owner" on public.complaints for select
  using (tenant_id = auth.uid() or owner_id = auth.uid());

drop policy if exists "Tenants create complaints" on public.complaints;
create policy "Tenants create complaints" on public.complaints for insert
  with check (tenant_id = auth.uid());

drop policy if exists "Owners update complaints" on public.complaints;
create policy "Owners update complaints" on public.complaints for update
  using (owner_id = auth.uid());

drop policy if exists "Complaint photos viewable" on public.complaint_photos;
create policy "Complaint photos viewable" on public.complaint_photos for select
  using (exists (
    select 1 from public.complaints c
    where c.id = complaint_photos.complaint_id and (c.tenant_id = auth.uid() or c.owner_id = auth.uid())
  ));

drop policy if exists "Tenants insert complaint photos" on public.complaint_photos;
create policy "Tenants insert complaint photos" on public.complaint_photos for insert
  with check (exists (select 1 from public.complaints c where c.id = complaint_photos.complaint_id and c.tenant_id = auth.uid()));

-- 7.16 Notifications & Device Tokens
drop policy if exists "Notifications own" on public.notifications;
create policy "Notifications own" on public.notifications for all using (user_id = auth.uid());

drop policy if exists "Device tokens own" on public.device_tokens;
create policy "Device tokens own" on public.device_tokens for all using (user_id = auth.uid());

-- 7.17 Audit Logs
drop policy if exists "Audit logs admin view" on public.audit_logs;
create policy "Audit logs admin view" on public.audit_logs for select using (public.is_admin());

-- 7.18 STORAGE RLS POLICIES (storage.objects)
drop policy if exists "Public read property photos" on storage.objects;
create policy "Public read property photos" on storage.objects for select
  using (bucket_id in ('property-photos', 'room-photos', 'avatars'));

drop policy if exists "Authenticated upload avatars" on storage.objects;
create policy "Authenticated upload avatars" on storage.objects for insert
  with check (bucket_id = 'avatars' and auth.uid() is not null);

drop policy if exists "Authenticated upload property photos" on storage.objects;
create policy "Authenticated upload property photos" on storage.objects for insert
  with check (bucket_id in ('property-photos', 'room-photos') and auth.uid() is not null);

drop policy if exists "Tenants upload rent proofs" on storage.objects;
create policy "Tenants upload rent proofs" on storage.objects for insert
  with check (bucket_id = 'rent-proofs' and auth.uid() is not null);

drop policy if exists "Tenants and owners view rent proofs" on storage.objects;
create policy "Tenants and owners view rent proofs" on storage.objects for select
  using (bucket_id = 'rent-proofs' and auth.uid() is not null);

drop policy if exists "Tenants upload complaint photos" on storage.objects;
create policy "Tenants upload complaint photos" on storage.objects for insert
  with check (bucket_id = 'complaint-photos' and auth.uid() is not null);

drop policy if exists "Tenants and owners view complaint photos" on storage.objects;
create policy "Tenants and owners view complaint photos" on storage.objects for select
  using (bucket_id = 'complaint-photos' and auth.uid() is not null);

-- 7.19 Plans, Subscriptions, & Transactions
drop policy if exists "Plans public view" on public.plans;
create policy "Plans public view" on public.plans for select using (true);

drop policy if exists "Owners view own subscriptions" on public.subscriptions;
create policy "Owners view own subscriptions" on public.subscriptions for select
  using (owner_id = auth.uid() or public.is_admin());

drop policy if exists "Admin manage subscriptions" on public.subscriptions;
create policy "Admin manage subscriptions" on public.subscriptions for all
  using (public.is_admin());

drop policy if exists "Owners view own transactions" on public.subscription_transactions;
create policy "Owners view own transactions" on public.subscription_transactions for select
  using (owner_id = auth.uid() or public.is_admin());

drop policy if exists "Owners create transaction" on public.subscription_transactions;
create policy "Owners create transaction" on public.subscription_transactions for insert
  with check (owner_id = auth.uid());

drop policy if exists "Admin manage transactions" on public.subscription_transactions;
create policy "Admin manage transactions" on public.subscription_transactions for all
  using (public.is_admin());

-- =============================================================================
-- 8. AKTIFKAN SUPABASE REALTIME REPLICATION
-- =============================================================================
do $$ begin
  alter publication supabase_realtime add table public.rooms;
exception when others then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.notifications;
exception when others then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.complaints;
exception when others then null; end $$;

-- =============================================================================
-- 9. DATA AWAL (SEED DATA: FASILITAS STANDAR MADIUN)
-- =============================================================================
insert into public.facilities (code, name, icon, scope)
values
  ('wifi', 'WiFi Cepat', 'wifi', 'property'),
  ('parkir_motor', 'Parkir Motor Luas', 'two_wheeler', 'property'),
  ('parkir_mobil', 'Parkir Mobil', 'directions_car', 'property'),
  ('cctv', 'CCTV 24 Jam', 'videocam', 'property'),
  ('dapur', 'Dapur Bersama', 'kitchen', 'property'),
  ('mushola', 'Mushola', 'mosque', 'property'),
  ('kulkas', 'Kulkas Bersama', 'kitchen', 'property'),
  ('laundry', 'Mesin Cuci Bersama', 'local_laundry_service', 'property'),
  ('ac', 'AC Dingin', 'ac_unit', 'room'),
  ('km_dalam', 'Kamar Mandi Dalam', 'bathtub', 'room'),
  ('kasur', 'Kasur Springbed', 'bed', 'room'),
  ('lemari', 'Lemari Pakaian', 'door_sliding', 'room'),
  ('meja', 'Meja & Kursi Belajar', 'desk', 'room'),
  ('listrik', 'Termasuk Listrik', 'bolt', 'room'),
  ('ventilasi', 'Jendela & Sirkulasi Baik', 'window', 'room')
on conflict (code) do nothing;

-- Paket Langganan Standar (Free, Pro, Business)
insert into public.plans (code, name, description, max_properties, max_rooms, price_idr, duration_days, features, sort_order)
values
  ('free', 'Paket Free', 'Maksimal 1 lokasi & 15 kamar', 1, 15, 0, null, jsonb_build_array('Maksimal 1 Lokasi Kos', 'Maksimal 15 Kamar Total', 'Pencatatan Tagihan & Pembayaran', 'Laporan Komplain Fasilitas'), 1),
  ('pro', 'Paket Pro', 'Maksimal 2 lokasi & 30 kamar', 2, 30, 99000, 30, jsonb_build_array('Maksimal 2 Lokasi Kos', 'Maksimal 30 Kamar Total', 'Prioritas Pencarian di Katalog', 'Statistik Okupansi Lengkap', 'Badge Pro Terverifikasi'), 2),
  ('business', 'Paket Business', 'Unlimited lokasi & kamar', null, null, 199000, 30, jsonb_build_array('Unlimited Lokasi Kos', 'Unlimited Kamar Total', 'Top Placement di Beranda Madiun', 'Dukungan CS Prioritas 24/7', 'Integrasi Multi-Admin & Pembukuan'), 3)
on conflict (code) do update set
  name = excluded.name,
  description = excluded.description,
  max_properties = excluded.max_properties,
  max_rooms = excluded.max_rooms,
  price_idr = excluded.price_idr,
  duration_days = excluded.duration_days,
  features = excluded.features;

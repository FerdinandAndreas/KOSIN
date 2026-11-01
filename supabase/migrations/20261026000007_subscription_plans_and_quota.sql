-- =============================================================================
-- Migration 7: Paket Langganan Pemilik Kos, Batas Kuota, & Identitas NIK/HP
-- Sesuai Dokumen Aturan: aturan_paket_langganan.md
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Penyesuaian Tabel Profiles (NIK & Nomor HP Unik)
-- -----------------------------------------------------------------------------
alter table public.profiles
  add column if not exists nik text;

-- Tambahkan constraint format NIK 16 digit dan unik jika belum ada
do $$ begin
  if not exists (
    select 1 from pg_constraint where conname = 'chk_profiles_nik_format'
  ) then
    alter table public.profiles
      add constraint chk_profiles_nik_format check (nik is null or nik ~ '^[0-9]{16}$');
  end if;
end $$;

create unique index if not exists idx_profiles_nik_unique on public.profiles(nik) where nik is not null;

-- Atasi nomor HP duplikat (misal dari data demo Budi Santoso & Hj Siti Rahayu) sebelum membuat unique index
with ranked as (
  select id, phone, row_number() over (partition by phone order by created_at) as rn
  from public.profiles
  where phone is not null and phone != ''
)
update public.profiles p
set phone = p.phone || '-' || ranked.rn
from ranked
where p.id = ranked.id and ranked.rn > 1;

create unique index if not exists idx_profiles_phone_unique on public.profiles(phone) where phone is not null and phone != '';

-- -----------------------------------------------------------------------------
-- 2. Tipe ENUM Paket Langganan
-- -----------------------------------------------------------------------------
do $$ begin
  create type sub_plan_code as enum ('free', 'pro', 'business');
exception when duplicate_object then null; end $$;

do $$ begin
  create type sub_status as enum ('pending', 'active', 'expired', 'cancelled');
exception when duplicate_object then null; end $$;

do $$ begin
  create type sub_pay_status as enum ('pending', 'paid', 'verified', 'rejected');
exception when duplicate_object then null; end $$;

-- -----------------------------------------------------------------------------
-- 3. Tabel Plans (Definisi Paket Langganan)
-- -----------------------------------------------------------------------------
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

-- -----------------------------------------------------------------------------
-- 4. Tabel Subscriptions (Status Langganan Pemilik)
-- -----------------------------------------------------------------------------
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

-- -----------------------------------------------------------------------------
-- 5. Tabel Subscription Transactions (Riwayat Transaksi Langganan)
-- -----------------------------------------------------------------------------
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

-- -----------------------------------------------------------------------------
-- 6. Fungsi Bantu: Dapatkan Paket Aktif Pemilik Kos
-- -----------------------------------------------------------------------------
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
  -- 1. Cari subscription aktif yang masa berlakunya masih valid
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
      v_rec.plan_id,
      v_rec.code,
      v_rec.name,
      v_rec.max_properties,
      v_rec.max_rooms,
      v_rec.starts_at,
      v_rec.ends_at,
      v_rec.is_expired;
    return;
  end if;

  -- 2. Jika tidak ada subscription aktif atau sudah kedaluwarsa, fallback ke Paket Free
  select
    p.id as plan_id,
    p.code,
    p.name,
    p.max_properties,
    p.max_rooms,
    now() as starts_at,
    null::timestamptz as ends_at,
    true as is_expired
  into v_rec
  from public.plans p
  where p.code = 'free'
  limit 1;

  return query select
    v_rec.plan_id,
    v_rec.code,
    v_rec.name,
    v_rec.max_properties,
    v_rec.max_rooms,
    v_rec.starts_at,
    v_rec.ends_at,
    v_rec.is_expired;
end;
$$;

-- -----------------------------------------------------------------------------
-- 7. Trigger Validasi Kuota Properti (Batas Lokasi Kos)
-- -----------------------------------------------------------------------------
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
  -- Ambil paket aktif pemilik
  select * into v_plan from public.fn_get_active_owner_plan(new.owner_id);

  -- Jika max_properties bernilai NULL, berarti Unlimited (Paket Business)
  if v_plan.max_properties is null then
    return new;
  end if;

  -- Hitung total seluruh properti yang dimiliki (termasuk draft/unpublished)
  select count(*) into v_current_count
  from public.properties
  where owner_id = new.owner_id;

  if v_current_count >= v_plan.max_properties then
    raise exception 'Batas lokasi paket % sudah tercapai (% dari %). Upgrade paket untuk menambahkan lokasi kos.',
      v_plan.name, v_current_count, v_plan.max_properties
      using errcode = 'P0001';
  end if;

  return new;
end;
$$;

drop trigger if exists trg_validate_property_quota on public.properties;
create trigger trg_validate_property_quota
  before insert on public.properties
  for each row
  execute function public.trg_check_property_quota();

-- -----------------------------------------------------------------------------
-- 8. Trigger Validasi Kuota Kamar (Batas Kamar Total Akumulatif)
-- -----------------------------------------------------------------------------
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
  -- Cari owner_id pemilik properti yang dituju
  select owner_id into v_owner_id
  from public.properties
  where id = new.property_id;

  if v_owner_id is null then
    raise exception 'Properti tidak ditemukan.' using errcode = 'P0002';
  end if;

  -- Ambil paket aktif pemilik
  select * into v_plan from public.fn_get_active_owner_plan(v_owner_id);

  -- Jika max_rooms bernilai NULL, berarti Unlimited (Paket Business)
  if v_plan.max_rooms is null then
    return new;
  end if;

  -- Hitung seluruh kamar pada semua properti milik pemilik (tersedia maupun terisi)
  select count(*) into v_current_rooms
  from public.rooms r
  join public.properties p on p.id = r.property_id
  where p.owner_id = v_owner_id;

  if v_current_rooms >= v_plan.max_rooms then
    raise exception 'Batas kamar paket % sudah tercapai (% dari %). Upgrade paket untuk menambahkan kamar.',
      v_plan.name, v_current_rooms, v_plan.max_rooms
      using errcode = 'P0003';
  end if;

  return new;
end;
$$;

drop trigger if exists trg_validate_room_quota on public.rooms;
create trigger trg_validate_room_quota
  before insert on public.rooms
  for each row
  execute function public.trg_check_room_quota();

-- -----------------------------------------------------------------------------
-- 9. Trigger Otomatis: Daftarkan Paket Free untuk Pemilik Baru
-- -----------------------------------------------------------------------------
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
    values (
      new.user_id,
      v_free_plan_id,
      now(),
      null, -- Tidak ada batas kedaluwarsa untuk Free
      'active',
      'Paket Free Otomatis saat Akun Pemilik Didaftarkan'
    )
    on conflict do nothing;
  end if;

  return new;
end;
$$;

drop trigger if exists trg_owner_auto_free_plan on public.owner_profiles;
create trigger trg_owner_auto_free_plan
  after insert on public.owner_profiles
  for each row
  execute function public.trg_assign_default_free_plan();

-- -----------------------------------------------------------------------------
-- 10. RPC: Ambil Ringkasan Kuota Pemakaian Pemilik (Untuk UI Portal Pemilik)
-- -----------------------------------------------------------------------------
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
  -- Ambil paket aktif
  select * into v_plan from public.fn_get_active_owner_plan(p_owner_id);

  -- Hitung pemakaian lokasi kos
  select count(*) into v_props_count
  from public.properties
  where owner_id = p_owner_id;

  -- Hitung pemakaian kamar gabungan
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

-- -----------------------------------------------------------------------------
-- 11. Row Level Security (RLS)
-- -----------------------------------------------------------------------------
alter table public.plans enable row level security;
alter table public.subscriptions enable row level security;
alter table public.subscription_transactions enable row level security;

-- Plans: dapat dibaca oleh publik
drop policy if exists "Plans public view" on public.plans;
create policy "Plans public view" on public.plans for select using (true);

-- Subscriptions: pemilik dapat melihat miliknya, admin bisa mengelola semua
drop policy if exists "Owners view own subscriptions" on public.subscriptions;
create policy "Owners view own subscriptions" on public.subscriptions for select
  using (owner_id = auth.uid() or public.is_admin());

drop policy if exists "Admin manage subscriptions" on public.subscriptions;
create policy "Admin manage subscriptions" on public.subscriptions for all
  using (public.is_admin());

-- Transactions: pemilik bisa insert dan view, admin manage
drop policy if exists "Owners view own transactions" on public.subscription_transactions;
create policy "Owners view own transactions" on public.subscription_transactions for select
  using (owner_id = auth.uid() or public.is_admin());

drop policy if exists "Owners create transaction" on public.subscription_transactions;
create policy "Owners create transaction" on public.subscription_transactions for insert
  with check (owner_id = auth.uid());

drop policy if exists "Admin manage transactions" on public.subscription_transactions;
create policy "Admin manage transactions" on public.subscription_transactions for all
  using (public.is_admin());

-- -----------------------------------------------------------------------------
-- 12. Seed Data 3 Paket Standar (Free, Pro, Business)
-- -----------------------------------------------------------------------------
insert into public.plans (code, name, description, max_properties, max_rooms, price_idr, duration_days, features, sort_order)
values
  (
    'free',
    'Paket Free',
    'Cocok untuk pemilik kos pemula dengan 1 lokasi kos.',
    1,
    15,
    0,
    null,
    jsonb_build_array('Maksimal 1 Lokasi Kos', 'Maksimal 15 Kamar Total', 'Pencatatan Tagihan & Pembayaran', 'Laporan Komplain Fasilitas'),
    1
  ),
  (
    'pro',
    'Paket Pro',
    'Solusi ideal untuk pemilik kos berkembang dengan hingga 2 lokasi.',
    2,
    30,
    99000,
    30,
    jsonb_build_array('Maksimal 2 Lokasi Kos', 'Maksimal 30 Kamar Total', 'Prioritas Pencarian di Katalog', 'Statistik Okupansi Lengkap', 'Badge Pro Terverifikasi'),
    2
  ),
  (
    'business',
    'Paket Business',
    'Tanpa batas lokasi dan kamar untuk juragan properti kos profesional.',
    null,
    null,
    199000,
    30,
    jsonb_build_array('Unlimited Lokasi Kos', 'Unlimited Kamar Total', 'Top Placement di Beranda Madiun', 'Dukungan CS Prioritas 24/7', 'Integrasi Multi-Admin & Pembukuan'),
    3
  )
on conflict (code) do update set
  name = excluded.name,
  description = excluded.description,
  max_properties = excluded.max_properties,
  max_rooms = excluded.max_rooms,
  price_idr = excluded.price_idr,
  duration_days = excluded.duration_days,
  features = excluded.features;

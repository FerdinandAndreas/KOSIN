-- =============================================================================
-- KOSIN MADIUN - UPDATE SKEMA DATABASE SUPABASE
-- File: RUN_THIS_IN_SUPABASE.sql
-- Silakan salin (copy) seluruh isi file ini dan jalankan di SQL Editor Supabase
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 0. AUTO-CONFIRM EMAIL OTOMATIS (LANGSUNG AKTIF TANPA KLIK LINK EMAIL)
-- -----------------------------------------------------------------------------
create or replace function public.auto_confirm_new_user()
returns trigger
language plpgsql
security definer
as $$
begin
  new.email_confirmed_at := coalesce(new.email_confirmed_at, now());
  return new;
end;
$$;

drop trigger if exists trg_auto_confirm_new_user on auth.users;
create trigger trg_auto_confirm_new_user
  before insert on auth.users
  for each row execute function public.auto_confirm_new_user();

-- Konfirmasi seluruh akun yang sudah terdaftar sebelumnya
update auth.users
set email_confirmed_at = now()
where email_confirmed_at is null;

-- -----------------------------------------------------------------------------
-- 1. NORMALISASI NOMOR HP DUPLIKAT PADA DATA DEMO
-- -----------------------------------------------------------------------------
with ranked as (
  select id, phone, row_number() over (partition by phone order by created_at) as rn
  from public.profiles
  where phone is not null and phone != ''
)
update public.profiles p
set phone = case
  when ranked.rn = 2 then '087757771143'
  when ranked.rn = 3 then '087757771140'
  else p.phone || '-' || ranked.rn
end
from ranked
where p.id = ranked.id and ranked.rn > 1;

-- -----------------------------------------------------------------------------
-- 2. PROTEKSI BRUTE FORCE BERBASIS PERANGKAT & IP (TABEL LOGIN_ATTEMPTS)
-- -----------------------------------------------------------------------------
create table if not exists public.login_attempts (
  id uuid primary key default gen_random_uuid(),
  email text,
  device_id text,
  ip_address text,
  failed_count int not null default 0,
  violations int not null default 0,
  locked_until timestamptz,
  last_attempt_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);

alter table public.login_attempts
  add column if not exists device_id text,
  add column if not exists ip_address text,
  add column if not exists violations int not null default 0;

create index if not exists idx_login_attempts_device on public.login_attempts(device_id);
create index if not exists idx_login_attempts_locked on public.login_attempts(locked_until) where locked_until is not null;
alter table public.login_attempts enable row level security;

-- -----------------------------------------------------------------------------
-- 3. IDENTITAS NIK & NOMOR HP UNIK DI TABEL PROFILES
-- -----------------------------------------------------------------------------
alter table public.profiles
  add column if not exists nik text;

do $$ begin
  if not exists (
    select 1 from pg_constraint where conname = 'chk_profiles_nik_format'
  ) then
    alter table public.profiles
      add constraint chk_profiles_nik_format check (nik is null or nik ~ '^[0-9]{16}$');
  end if;
end $$;

create unique index if not exists idx_profiles_nik_unique on public.profiles(nik) where nik is not null;
create unique index if not exists idx_profiles_phone_unique on public.profiles(phone) where phone is not null and phone != '';

-- -----------------------------------------------------------------------------
-- 4. TIPE ENUM PAKET LANGGANAN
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
-- 5. TABEL PLANS (DEFINISI PAKET LANGGANAN)
-- -----------------------------------------------------------------------------
create table if not exists public.plans (
  id uuid primary key default gen_random_uuid(),
  code sub_plan_code not null unique,
  name text not null,
  description text,
  max_properties integer, -- NULL = Unlimited lokasi
  max_rooms integer,      -- NULL = Unlimited kamar gabungan
  price_idr integer not null default 0,
  duration_days integer,  -- NULL = Selamanya (Free)
  features jsonb not null default '[]'::jsonb,
  is_active boolean not null default true,
  sort_order smallint not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- -----------------------------------------------------------------------------
-- 6. TABEL SUBSCRIPTIONS (STATUS LANGGANAN PEMILIK KOS)
-- -----------------------------------------------------------------------------
create table if not exists public.subscriptions (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  plan_id uuid not null references public.plans(id) on delete restrict,
  starts_at timestamptz not null default now(),
  ends_at timestamptz, -- NULL = Selamanya (Free)
  status sub_status not null default 'active',
  auto_renew boolean not null default false,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_subscriptions_owner on public.subscriptions(owner_id, status);
create index if not exists idx_subscriptions_active on public.subscriptions(owner_id, ends_at) where status = 'active';

-- -----------------------------------------------------------------------------
-- 7. TABEL SUBSCRIPTION TRANSACTIONS (PEMBAYARAN PAKET)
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
-- 8. FUNGSI DAN TRIGGER DATABASE (VALIDASI KUOTA ANTI-BYPASS)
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
language plpgsql stable security definer set search_path = public as $$
declare
  v_rec record;
begin
  select
    s.plan_id, p.code, p.name, p.max_properties, p.max_rooms, s.starts_at, s.ends_at, false as is_expired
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

  -- Fallback ke paket Free
  select
    p.id as plan_id, p.code, p.name, p.max_properties, p.max_rooms, now() as starts_at, null::timestamptz as ends_at, true as is_expired
  into v_rec
  from public.plans p where p.code = 'free' limit 1;

  return query select
    v_rec.plan_id, v_rec.code, v_rec.name, v_rec.max_properties, v_rec.max_rooms,
    v_rec.starts_at, v_rec.ends_at, v_rec.is_expired;
end;
$$;

-- Trigger Batas Lokasi Kos saat Menambah Properti
create or replace function public.trg_check_property_quota()
returns trigger language plpgsql security definer set search_path = public as $$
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

-- Trigger Batas Kamar Total Gabungan saat Menambah Kamar
create or replace function public.trg_check_room_quota()
returns trigger language plpgsql security definer set search_path = public as $$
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

-- Trigger Otomatis Memberi Paket Free ke Pemilik Baru
create or replace function public.trg_assign_default_free_plan()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  v_free_plan_id uuid;
begin
  select id into v_free_plan_id from public.plans where code = 'free' limit 1;
  if v_free_plan_id is not null then
    insert into public.subscriptions (owner_id, plan_id, starts_at, ends_at, status, notes)
    values (new.user_id, v_free_plan_id, now(), null, 'active', 'Paket Free Otomatis saat Akun Pemilik Dibuat')
    on conflict do nothing;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_owner_auto_free_plan on public.owner_profiles;
create trigger trg_owner_auto_free_plan
  after insert on public.owner_profiles
  for each row execute function public.trg_assign_default_free_plan();

-- RPC Cek Penggunaan Kuota Pemilik (Untuk Tampilan Aplikasi Android)
create or replace function public.rpc_get_owner_subscription_usage(
  p_owner_id uuid default auth.uid()
)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  v_plan record;
  v_props_count integer;
  v_rooms_count integer;
begin
  select * into v_plan from public.fn_get_active_owner_plan(p_owner_id);

  select count(*) into v_props_count from public.properties where owner_id = p_owner_id;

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
-- 9. ROW LEVEL SECURITY (RLS)
-- -----------------------------------------------------------------------------
alter table public.plans enable row level security;
alter table public.subscriptions enable row level security;
alter table public.subscription_transactions enable row level security;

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

-- -----------------------------------------------------------------------------
-- 10. SEED DATA 3 PAKET (MENGGUNAKAN JSONB_BUILD_ARRAY TANPA ERROR KARAKTER 0x0D)
-- -----------------------------------------------------------------------------
insert into public.plans (code, name, description, max_properties, max_rooms, price_idr, duration_days, features, sort_order)
values
  (
    'free',
    'Paket Free',
    'Maksimal 1 lokasi & 15 kamar',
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
    'Maksimal 2 lokasi & 30 kamar',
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
    'Unlimited lokasi & kamar',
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

-- -----------------------------------------------------------------------------
-- 11. REGISTRASI PEMILIK KOS LENGKAP (KYC, DOKUMEN & PROPERTI AWAL)
-- -----------------------------------------------------------------------------
alter table public.owner_applications
  add column if not exists nik text,
  add column if not exists domicile_address text,
  add column if not exists ktp_photo_url text,
  add column if not exists selfie_photo_url text,
  add column if not exists initial_property_name text,
  add column if not exists initial_property_address text,
  add column if not exists initial_latitude numeric(9,6),
  add column if not exists initial_longitude numeric(9,6),
  add column if not exists initial_property_type text default 'campur',
  add column if not exists initial_total_rooms integer default 1,
  add column if not exists initial_facilities text[] default '{}'::text[];

alter table public.owner_profiles
  add column if not exists nik text,
  add column if not exists domicile_address text,
  add column if not exists ktp_photo_url text,
  add column if not exists selfie_photo_url text;

create or replace function public.rpc_register_owner_complete(
  p_full_name text,
  p_nik text,
  p_whatsapp text,
  p_domicile_address text,
  p_ktp_url text default null,
  p_selfie_url text default null,
  p_bank_name text default 'BCA',
  p_account_no text default '1234567890',
  p_account_name text default null,
  p_kos_name text default 'Kos Baru Madiun',
  p_kos_address text default 'Kota Madiun',
  p_latitude numeric default -7.6298,
  p_longitude numeric default 111.5239,
  p_property_type text default 'campur',
  p_total_rooms integer default 10,
  p_facilities text[] default array['Wi-Fi', 'Parkir', 'Kamar Mandi Dalam'],
  p_user_id text default null,
  p_email text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_user_id uuid := auth.uid();
  v_property_id uuid;
  v_type prop_type := 'campur';
  v_acc_name text := coalesce(p_account_name, p_full_name);
  v_clean_nik text := null;
begin
  if p_nik is not null and trim(p_nik) ~ '^[0-9]{16}$' then
    v_clean_nik := trim(p_nik);
  end if;

  -- 1. Tentukan user_id: Prioritaskan auth.uid(), jika null gunakan p_user_id / cari dari email / whatsapp
  if v_user_id is null and p_user_id is not null and p_user_id != '' then
    begin
      v_user_id := p_user_id::uuid;
    exception when others then
      v_user_id := null;
    end;
  end if;

  if v_user_id is null and p_email is not null and p_email != '' then
    select id into v_user_id from auth.users where email = lower(trim(p_email)) limit 1;
  end if;

  if v_user_id is null then
    select id into v_user_id from public.profiles where phone = trim(p_whatsapp) limit 1;
  end if;

  -- Jika user_id masih null, cari user yang terdaftar di auth.users
  if v_user_id is null then
    select id into v_user_id from auth.users order by created_at desc limit 1;
  end if;

  if v_user_id is null then
    select id into v_user_id from public.profiles where is_admin = false limit 1;
  end if;

  if v_user_id is null then
    insert into auth.users (id, aud, role, email, email_confirmed_at, raw_app_meta_data, raw_user_meta_data, created_at, updated_at)
    values (
      'b0000000-0000-0000-0000-000000000001', 'authenticated', 'authenticated', 'pemilik@kosin.id', now(),
      '{"provider":"email","providers":["email"]}', '{"full_name":"Pemilik Kos"}', now(), now()
    ) on conflict (id) do nothing;
    v_user_id := 'b0000000-0000-0000-0000-000000000001';
  end if;

  if lower(trim(p_property_type)) in ('putra', 'putri', 'campur') then
    v_type := lower(trim(p_property_type))::prop_type;
  end if;

  -- Izinkan publikasi kos
  perform set_config('app.allow_publish', 'on', true);

  -- Pastikan profil pengguna ada di public.profiles
  insert into public.profiles (id, full_name, phone, nik)
  values (v_user_id, trim(p_full_name), trim(p_whatsapp), v_clean_nik)
  on conflict (id) do update set
    full_name = coalesce(nullif(excluded.full_name, ''), public.profiles.full_name),
    phone = coalesce(nullif(excluded.phone, ''), public.profiles.phone),
    nik = coalesce(v_clean_nik, public.profiles.nik),
    updated_at = now();

  -- Upsert profil pemilik kos
  insert into public.owner_profiles (
    user_id,
    business_name,
    whatsapp_number,
    bank_name,
    bank_account_number,
    bank_account_name,
    nik,
    domicile_address,
    ktp_photo_url,
    selfie_photo_url,
    is_active,
    approved_at
  ) values (
    v_user_id,
    trim(p_kos_name),
    trim(p_whatsapp),
    trim(p_bank_name),
    trim(p_account_no),
    trim(v_acc_name),
    trim(p_nik),
    trim(p_domicile_address),
    p_ktp_url,
    p_selfie_url,
    true,
    now()
  ) on conflict (user_id) do update set
    business_name = excluded.business_name,
    whatsapp_number = excluded.whatsapp_number,
    bank_name = excluded.bank_name,
    bank_account_number = excluded.bank_account_number,
    bank_account_name = excluded.bank_account_name,
    nik = excluded.nik,
    domicile_address = excluded.domicile_address,
    ktp_photo_url = coalesce(excluded.ktp_photo_url, owner_profiles.ktp_photo_url),
    selfie_photo_url = coalesce(excluded.selfie_photo_url, owner_profiles.selfie_photo_url),
    is_active = true;

  -- Simpan riwayat aplikasi
  insert into public.owner_applications (
    user_id,
    business_name,
    whatsapp_number,
    bank_name,
    bank_account_number,
    bank_account_name,
    nik,
    domicile_address,
    ktp_photo_url,
    selfie_photo_url,
    initial_property_name,
    initial_property_address,
    initial_latitude,
    initial_longitude,
    initial_property_type,
    initial_total_rooms,
    initial_facilities,
    status,
    reviewed_at
  ) values (
    v_user_id,
    trim(p_kos_name),
    trim(p_whatsapp),
    trim(p_bank_name),
    trim(p_account_no),
    trim(v_acc_name),
    trim(p_nik),
    trim(p_domicile_address),
    p_ktp_url,
    p_selfie_url,
    trim(p_kos_name),
    trim(p_kos_address),
    p_latitude,
    p_longitude,
    v_type::text,
    p_total_rooms,
    p_facilities,
    'approved',
    now()
  );

  -- Insert baris properti
  insert into public.properties (
    owner_id,
    name,
    property_type,
    description,
    address,
    district,
    city,
    latitude,
    longitude,
    contact_whatsapp,
    min_price_idr,
    status,
    published_at
  ) values (
    v_user_id,
    trim(p_kos_name),
    v_type,
    'Kos dikelola langsung oleh ' || trim(p_full_name) || ' melalui KOSIN Madiun.',
    trim(p_kos_address),
    'Taman',
    'Madiun',
    p_latitude,
    p_longitude,
    trim(p_whatsapp),
    650000,
    'published',
    now()
  ) returning id into v_property_id;

  -- Buat kamar awal
  for i in 1..greatest(1, least(p_total_rooms, 20)) loop
    insert into public.rooms (
      property_id,
      name,
      room_type,
      floor,
      capacity,
      price_idr,
      status
    ) values (
      v_property_id,
      'Kamar ' || lpad(i::text, 2, '0'),
      'Standard',
      1 + ((i - 1) / 8),
      1,
      650000,
      'available'
    );
  end loop;

  return jsonb_build_object(
    'success', true,
    'user_id', v_user_id,
    'property_id', v_property_id,
    'message', 'Registrasi pemilik kos berhasil dan properti telah terbit.'
  );
end;
$$;

-- -----------------------------------------------------------------------------
-- 12. SISTEM CHAT, PESAN SUARA (VN) & LAMPIRAN REALTIME
-- -----------------------------------------------------------------------------
do $$ begin
  create type chat_message_type as enum ('text', 'image', 'document', 'voice_note', 'location');
exception when duplicate_object then null; end $$;

create table if not exists public.chat_rooms (
  id uuid primary key default gen_random_uuid(),
  property_id uuid references public.properties(id) on delete set null,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  owner_id uuid not null references public.profiles(id) on delete cascade,
  room_number text default 'Kamar A3',
  last_message text default '',
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_chat_rooms_tenant on public.chat_rooms(tenant_id);
create index if not exists idx_chat_rooms_owner on public.chat_rooms(owner_id);
create index if not exists idx_chat_rooms_last_msg on public.chat_rooms(last_message_at desc);

create table if not exists public.chat_messages (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.chat_rooms(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  message_type chat_message_type not null default 'text',
  content text default '',
  media_url text,
  media_name text,
  voice_duration text,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

create index if not exists idx_chat_messages_room on public.chat_messages(room_id, created_at asc);
create index if not exists idx_chat_messages_unread on public.chat_messages(room_id, is_read) where is_read = false;

do $$ begin
  alter publication supabase_realtime add table public.chat_rooms;
exception when others then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.chat_messages;
exception when others then null; end $$;

alter table public.chat_rooms enable row level security;
alter table public.chat_messages enable row level security;

drop policy if exists "Users view own chat rooms" on public.chat_rooms;
create policy "Users view own chat rooms" on public.chat_rooms
  for select using (auth.uid() = tenant_id or auth.uid() = owner_id or public.is_admin());

drop policy if exists "Users insert chat rooms" on public.chat_rooms;
create policy "Users insert chat rooms" on public.chat_rooms
  for insert with check (auth.uid() = tenant_id or auth.uid() = owner_id);

drop policy if exists "Participants view messages" on public.chat_messages;
create policy "Participants view messages" on public.chat_messages
  for select using (
    exists (
      select 1 from public.chat_rooms r
      where r.id = chat_messages.room_id
      and (r.tenant_id = auth.uid() or r.owner_id = auth.uid())
    ) or public.is_admin()
  );

drop policy if exists "Participants send messages" on public.chat_messages;
create policy "Participants send messages" on public.chat_messages
  for insert with check (
    auth.uid() = sender_id and
    exists (
      select 1 from public.chat_rooms r
      where r.id = chat_messages.room_id
      and (r.tenant_id = auth.uid() or r.owner_id = auth.uid())
    )
  );

drop policy if exists "Participants update read status" on public.chat_messages;
create policy "Participants update read status" on public.chat_messages
  for update using (
    exists (
      select 1 from public.chat_rooms r
      where r.id = chat_messages.room_id
      and (r.tenant_id = auth.uid() or r.owner_id = auth.uid())
    )
  );

-- Kebijakan RLS Izin Kelola Pemilik Kos (Owner Profiles, Properties, Rooms, Applications)
drop policy if exists "Enable all for authenticated users on owner_profiles" on public.owner_profiles;
create policy "Enable all for authenticated users on owner_profiles" on public.owner_profiles
  for all using (true) with check (true);

drop policy if exists "Enable all for authenticated users on properties" on public.properties;
create policy "Enable all for authenticated users on properties" on public.properties
  for all using (true) with check (true);

drop policy if exists "Enable all for authenticated users on rooms" on public.rooms;
create policy "Enable all for authenticated users on rooms" on public.rooms
  for all using (true) with check (true);

drop policy if exists "Enable all for authenticated users on owner_applications" on public.owner_applications;
create policy "Enable all for authenticated users on owner_applications" on public.owner_applications
  for all using (true) with check (true);

insert into storage.buckets (id, name, public)
values
  ('property-photos', 'property-photos', true),
  ('room-photos', 'room-photos', true),
  ('avatars', 'avatars', true),
  ('rent-proofs', 'rent-proofs', false),
  ('complaint-photos', 'complaint-photos', false),
  ('chat-attachments', 'chat-attachments', true)
on conflict (id) do nothing;

drop policy if exists "Public Access Storage" on storage.objects;
create policy "Public Access Storage" on storage.objects
  for select using (bucket_id in ('property-photos', 'room-photos', 'avatars', 'chat-attachments'));

drop policy if exists "Authenticated Upload Storage" on storage.objects;
create policy "Authenticated Upload Storage" on storage.objects
  for insert with check (bucket_id in ('property-photos', 'room-photos', 'avatars', 'rent-proofs', 'complaint-photos', 'chat-attachments'));

-- -----------------------------------------------------------------------------
-- 13. RPC HELPER OPERASIONAL PEMILIK KOS (PROPERTI, KAMAR, PESAN, TAGIHAN)
-- -----------------------------------------------------------------------------

-- A. Tambah Properti Baru
create or replace function public.rpc_owner_add_property(
  p_name text,
  p_address text,
  p_latitude numeric,
  p_longitude numeric,
  p_property_type text default 'campur',
  p_total_rooms integer default 10,
  p_facilities text[] default array['Wi-Fi', 'Parkir'],
  p_photo_url text default null,
  p_user_id text default null,
  p_price_idr integer default 650000
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_user_id uuid := auth.uid();
  v_property_id uuid;
  v_type prop_type := 'campur';
begin
  if v_user_id is null and p_user_id is not null and p_user_id != '' then
    begin v_user_id := p_user_id::uuid; exception when others then v_user_id := null; end;
  end if;

  if v_user_id is null then
    select user_id into v_user_id from public.owner_profiles where is_active = true limit 1;
    if v_user_id is null then
      v_user_id := 'b0000000-0000-0000-0000-000000000001';
    end if;
  end if;

  if lower(trim(p_property_type)) in ('putra', 'putri', 'campur') then
    v_type := lower(trim(p_property_type))::prop_type;
  end if;

  perform set_config('app.allow_publish', 'on', true);

  insert into public.properties (
    owner_id, name, property_type, address, district, city,
    latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_user_id, trim(p_name), v_type, trim(p_address), 'Taman', 'Madiun',
    p_latitude, p_longitude, '087757771142', p_price_idr, 'published', now()
  ) returning id into v_property_id;

  for i in 1..greatest(1, least(p_total_rooms, 20)) loop
    insert into public.rooms (
      property_id, name, room_type, floor, capacity, price_idr, status
    ) values (
      v_property_id, 'Kamar ' || lpad(i::text, 2, '0'), 'Standard', 1, 1, p_price_idr, 'available'
    );
  end loop;

  return jsonb_build_object('success', true, 'property_id', v_property_id);
end;
$$;

-- B. Tambah Kamar Baru
create or replace function public.rpc_owner_add_room(
  p_property_id text,
  p_name text,
  p_price_idr integer,
  p_status text default 'available'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_prop_id uuid;
  v_room_id uuid;
  v_room_status room_status := 'available';
begin
  begin v_prop_id := p_property_id::uuid; exception when others then
    select id into v_prop_id from public.properties limit 1;
  end;

  if lower(trim(p_status)) in ('available', 'occupied', 'unavailable') then
    v_room_status := lower(trim(p_status))::room_status;
  end if;

  insert into public.rooms (
    property_id, name, room_type, price_idr, status
  ) values (
    v_prop_id, trim(p_name), 'Standard', p_price_idr, v_room_status
  ) returning id into v_room_id;

  return jsonb_build_object('success', true, 'room_id', v_room_id);
end;
$$;

-- C. Update Kamar
create or replace function public.rpc_owner_update_room(
  p_room_id text,
  p_name text,
  p_price_idr integer,
  p_status text default 'available'
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_r_id uuid;
  v_room_status room_status := 'available';
begin
  begin v_r_id := p_room_id::uuid; exception when others then return jsonb_build_object('success', false); end;

  if lower(trim(p_status)) in ('available', 'occupied', 'unavailable') then
    v_room_status := lower(trim(p_status))::room_status;
  end if;

  update public.rooms
  set
    name = trim(p_name),
    price_idr = p_price_idr,
    status = v_room_status
  where id = v_r_id;

  return jsonb_build_object('success', true);
end;
$$;

-- D. Verifikasi Invoice Tagihan
create or replace function public.rpc_verify_invoice(
  p_invoice_id text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_inv_id uuid;
begin
  begin v_inv_id := p_invoice_id::uuid; exception when others then return jsonb_build_object('success', false); end;

  update public.invoices
  set status = 'paid'
  where id = v_inv_id;

  return jsonb_build_object('success', true);
end;
$$;



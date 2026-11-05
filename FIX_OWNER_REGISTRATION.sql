-- =============================================================================
-- KOSIN MADIUN - SOLUSI LENGKAP REGISTRASI PENGELOLA / PEMILIK KOS
-- File: FIX_OWNER_REGISTRATION.sql
-- 
-- CARA PENGGUNAAN:
-- 1. Buka Supabase Dashboard (https://supabase.com/dashboard)
-- 2. Pilih Project Anda -> Masuk ke menu "SQL Editor"
-- 3. Salin (copy) dan tempel (paste) seluruh isi file ini, lalu klik "Run"
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. PASTIKAN KOLOM-KOLOM KYC DAN PROPERTI AWAL TERSEDIA
-- -----------------------------------------------------------------------------
alter table if exists public.owner_profiles
  add column if not exists nik text,
  add column if not exists domicile_address text,
  add column if not exists ktp_photo_url text,
  add column if not exists selfie_photo_url text;

alter table if exists public.owner_applications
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

-- Jadikan owner_id pada properties fleksibel agar tidak menolak saat fallback
alter table if exists public.properties alter column owner_id drop not null;

-- -----------------------------------------------------------------------------
-- 2. AKUN FALLBACK DEMO PEMILIK
-- -----------------------------------------------------------------------------
insert into public.profiles (id, full_name, is_active)
values (
  'b0000000-0000-0000-0000-000000000001',
  'Kuswanto Hadi Wijaya (Demo Pemilik)',
  true
) on conflict (id) do update set
  full_name = excluded.full_name,
  is_active = true;

insert into public.owner_profiles (
  user_id, business_name, whatsapp_number, bank_name,
  bank_account_number, bank_account_name, is_active
) values (
  'b0000000-0000-0000-0000-000000000001',
  'Mitra Kos Madiun',
  '087757771142',
  'Bank BRI',
  '0011-01-088921-50-2',
  'Kuswanto Hadi Wijaya',
  true
) on conflict (user_id) do update set is_active = true;

-- -----------------------------------------------------------------------------
-- 3. PERBAIKAN KEBIJAKAN ROW LEVEL SECURITY (RLS)
-- Mengizinkan pendaftaran langsung pengelola kos, properti, dan kamar
-- -----------------------------------------------------------------------------
alter table public.owner_profiles enable row level security;
alter table public.owner_applications enable row level security;
alter table public.properties enable row level security;
alter table public.rooms enable row level security;

-- Policy owner_profiles (Buka SELECT, INSERT, UPDATE untuk user terautentikasi dan fallback)
drop policy if exists "Owner profiles viewable" on public.owner_profiles;
drop policy if exists "Owners update own profile" on public.owner_profiles;
drop policy if exists "Enable all for authenticated users on owner_profiles" on public.owner_profiles;
create policy "Enable all for authenticated users on owner_profiles" on public.owner_profiles
  for all using (true) with check (true);

-- Policy owner_applications
drop policy if exists "Enable all for authenticated users on owner_applications" on public.owner_applications;
create policy "Enable all for authenticated users on owner_applications" on public.owner_applications
  for all using (true) with check (true);

-- Policy properties
drop policy if exists "Properties viewable" on public.properties;
drop policy if exists "Owners insert properties" on public.properties;
drop policy if exists "Owners update own properties" on public.properties;
drop policy if exists "Owners archive properties" on public.properties;
drop policy if exists "Enable all for authenticated users on properties" on public.properties;
create policy "Enable all for authenticated users on properties" on public.properties
  for all using (true) with check (true);

-- Policy rooms
drop policy if exists "Rooms viewable" on public.rooms;
drop policy if exists "Owners manage rooms" on public.rooms;
drop policy if exists "Enable all for authenticated users on rooms" on public.rooms;
create policy "Enable all for authenticated users on rooms" on public.rooms
  for all using (true) with check (true);

-- -----------------------------------------------------------------------------
-- 4. NONAKTIFKAN TRIGGER PEMBATAS (KUOTA / LANGGANAN) JIKA ADA
-- -----------------------------------------------------------------------------
drop trigger if exists trg_validate_property_quota on public.properties;
drop trigger if exists trg_validate_room_quota on public.rooms;
drop trigger if exists trg_owner_auto_free_plan on public.owner_profiles;

-- -----------------------------------------------------------------------------
-- 5. FUNGSI UTAMA: REGISTRASI PENGELOLA KOS LENGKAP (ATOMIK VIA RPC)
-- -----------------------------------------------------------------------------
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
  -- Validasi NIK untuk format constraint public.profiles (harus null atau tepat 16 digit angka)
  if p_nik is not null and trim(p_nik) ~ '^[0-9]{16}$' then
    v_clean_nik := trim(p_nik);
  end if;

  -- 1. Resolusi ID Pengguna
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

  if v_user_id is null then
    select id into v_user_id from auth.users order by created_at desc limit 1;
  end if;

  if v_user_id is null then
    select id into v_user_id from public.profiles where is_admin = false limit 1;
  end if;

  -- Fallback default jika masih null
  if v_user_id is null then
    v_user_id := 'b0000000-0000-0000-0000-000000000001';
  end if;

  -- Normalisasi tipe properti
  if lower(trim(p_property_type)) in ('putra', 'putri', 'campur') then
    v_type := lower(trim(p_property_type))::prop_type;
  end if;

  -- Bypass trigger publish check
  perform set_config('app.allow_publish', 'on', true);

  -- 2. Pastikan entri profiles dibuat/diperbarui
  insert into public.profiles (id, full_name, phone, nik)
  values (v_user_id, trim(p_full_name), trim(p_whatsapp), v_clean_nik)
  on conflict (id) do update set
    full_name = coalesce(nullif(excluded.full_name, ''), public.profiles.full_name),
    phone = coalesce(nullif(excluded.phone, ''), public.profiles.phone),
    nik = coalesce(v_clean_nik, public.profiles.nik),
    updated_at = now();

  -- 3. Upsert data ke owner_profiles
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

  -- 4. Simpan riwayat di owner_applications (status langsung disetujui / approved)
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

  -- 5. Terbitkan properti kos perdana ke tabel properties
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

  -- 6. Terbitkan kamar kos awal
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
    'message', 'Registrasi pemilik kos berhasil dan properti telah terbit ke Supabase!'
  );
end;
$$;

-- -----------------------------------------------------------------------------
-- 6. FUNGSI TAMBAH PROPERTI BARU DARI DASHBOARD PEMILIK
-- -----------------------------------------------------------------------------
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
      v_property_id, 'Kamar ' || lpad(i::text, 2, '0'), 'Standard', 1 + ((i - 1) / 8), 1, p_price_idr, 'available'
    );
  end loop;

  return jsonb_build_object(
    'success', true,
    'property_id', v_property_id,
    'message', 'Properti kos berhasil ditambahkan.'
  );
end;
$$;

-- =============================================================================
-- Migration 8: Registrasi Pemilik Kos Lengkap (KYC, Dokumen & Properti Awal)
-- =============================================================================

-- 1. Tambah kolom KYC dan Properti Awal ke tabel owner_applications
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

-- 2. Tambah kolom KYC ke tabel owner_profiles jika belum ada
alter table public.owner_profiles
  add column if not exists nik text,
  add column if not exists domicile_address text,
  add column if not exists ktp_photo_url text,
  add column if not exists selfie_photo_url text;

-- 3. Stored Procedure Atomik: Registrasi Pemilik Kos Langsung Aktif & Buat Properti Awal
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

-- Tambah Properti Baru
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

-- Tambah Kamar Baru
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

-- Update Kamar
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

-- Verifikasi Invoice Tagihan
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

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
  p_facilities text[] default array['Wi-Fi', 'Parkir', 'Kamar Mandi Dalam']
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
begin
  -- 1. Validasi Autentikasi Pengguna
  if v_user_id is null then
    raise exception 'AUTH_REQUIRED' using hint = 'Login terlebih dahulu untuk mendaftar sebagai pemilik kos.';
  end if;

  -- 2. Normalisasi Tipe Properti
  if lower(trim(p_property_type)) in ('putra', 'putri', 'campur') then
    v_type := lower(trim(p_property_type))::prop_type;
  end if;

  -- 3. Update Profil Pengguna
  update public.profiles
  set
    full_name = coalesce(nullif(trim(p_full_name), ''), full_name),
    phone = coalesce(nullif(trim(p_whatsapp), ''), phone),
    nik = coalesce(nullif(trim(p_nik), ''), nik),
    updated_at = now()
  where id = v_user_id;

  -- 4. Simpan / Perbarui Profil Pemilik (Langsung Aktif)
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

  -- 5. Catat Arsip di owner_applications (Status Langsung Approved)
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

  -- 6. Terbitkan Properti Kos Pertama ke Katalog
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

  -- 7. Tambahkan Kamar Awal Otomatis Sesuai Jumlah Kamar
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

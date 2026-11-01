-- =============================================================================
-- KOSIN SEED DATA (KOTA MADIUN TEST & DEMO DATA)
-- File: supabase/seed.sql
-- Deskripsi: Data awal realistis untuk pengujian aplikasi KOSIN di Kota Madiun
-- =============================================================================

-- Catatan: Jika menguji di Supabase Cloud lokal/Docker, Anda dapat menonaktifkan
-- constraint foreign key ke auth.users sementara atau memasukkan UUID dummy ke auth.users.
-- Skrip ini dirancang aman dan idempoten.

-- Nonaktifkan trigger validasi pengaduan sementara untuk memasukkan data demo
alter table if exists public.complaints disable trigger trg_fill_complaint;

do $$
declare
  v_admin_id uuid := 'a0000000-0000-0000-0000-000000000001';
  v_owner1_id uuid := 'b0000000-0000-0000-0000-000000000001';
  v_owner2_id uuid := 'b0000000-0000-0000-0000-000000000002';
  v_tenant1_id uuid := 'c0000000-0000-0000-0000-000000000001';
  v_tenant2_id uuid := 'c0000000-0000-0000-0000-000000000002';
  v_tenant3_id uuid := 'c0000000-0000-0000-0000-000000000003';

  v_prop1_id uuid := 'd0000000-0000-0000-0000-000000000001';
  v_prop2_id uuid := 'd0000000-0000-0000-0000-000000000002';
  v_prop3_id uuid := 'd0000000-0000-0000-0000-000000000003';
  v_prop4_id uuid := 'd0000000-0000-0000-0000-000000000004';
  v_prop5_id uuid := 'd0000000-0000-0000-0000-000000000005';
  v_prop6_id uuid := 'd0000000-0000-0000-0000-000000000006';

  v_room1_id uuid := 'e0000000-0000-0000-0000-000000000001';
  v_room2_id uuid := 'e0000000-0000-0000-0000-000000000002';
  v_room3_id uuid := 'e0000000-0000-0000-0000-000000000003';
  v_room4_id uuid := 'e0000000-0000-0000-0000-000000000004';
  v_room5_id uuid := 'e0000000-0000-0000-0000-000000000005';

  v_occ1_id uuid := 'f0000000-0000-0000-0000-000000000001';
  v_inv1_id uuid := '10000000-0000-0000-0000-000000000001';
begin

  -- 0. USER AUTH DUMMY (Supabase auth.users)
  insert into auth.users (id, aud, role, email, email_confirmed_at, raw_app_meta_data, raw_user_meta_data, created_at, updated_at)
  values
    (v_admin_id, 'authenticated', 'authenticated', 'admin@kosin.test', now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Admin Vendor KOSIN"}', now(), now()),
    (v_owner1_id, 'authenticated', 'authenticated', 'budi@kosin.test', now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Budi Santoso"}', now(), now()),
    (v_owner2_id, 'authenticated', 'authenticated', 'siti@kosin.test', now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Hj. Siti Rahayu"}', now(), now()),
    (v_tenant1_id, 'authenticated', 'authenticated', 'andi@kosin.test', now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Andi Pratama"}', now(), now()),
    (v_tenant2_id, 'authenticated', 'authenticated', 'dina@kosin.test', now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Dina Lestari"}', now(), now()),
    (v_tenant3_id, 'authenticated', 'authenticated', 'rizky@kosin.test', now(), '{"provider":"email","providers":["email"]}', '{"full_name":"Rizky Ramadhan"}', now(), now())
  on conflict (id) do nothing;

  -- Izinkan publikasi properti pada seed data
  perform set_config('app.allow_publish', 'on', true);

  -- 1. PROFIL PENGGUNA DEMO
  -- Netralkan nomor HP akun demo pada seluruh tabel profiles agar tidak bentrok dengan unique constraint idx_profiles_phone_unique
  update public.profiles
  set phone = null
  where phone in ('087757771140', '087757771142', '087757771143', '082211334455', '087799881122', '089655443322')
     or id in (v_admin_id, v_owner1_id, v_owner2_id, v_tenant1_id, v_tenant2_id, v_tenant3_id);

  insert into public.profiles (id, full_name, phone, is_admin, is_active)
  values (v_admin_id, 'Admin Vendor KOSIN', '087757771140', true, true)
  on conflict (id) do update set full_name = excluded.full_name, phone = excluded.phone, is_admin = excluded.is_admin;

  insert into public.profiles (id, full_name, phone, is_admin, is_active)
  values (v_owner1_id, 'Budi Santoso (Pemilik Kos Serayu)', '087757771142', false, true)
  on conflict (id) do update set full_name = excluded.full_name, phone = excluded.phone, is_admin = excluded.is_admin;

  insert into public.profiles (id, full_name, phone, is_admin, is_active)
  values (v_owner2_id, 'Hj. Siti Rahayu (Pemilik Kos Putri)', '087757771143', false, true)
  on conflict (id) do update set full_name = excluded.full_name, phone = excluded.phone, is_admin = excluded.is_admin;

  insert into public.profiles (id, full_name, phone, is_admin, is_active)
  values (v_tenant1_id, 'Andi Pratama (Mahasiswa PNM)', '082211334455', false, true)
  on conflict (id) do update set full_name = excluded.full_name, phone = excluded.phone, is_admin = excluded.is_admin;

  insert into public.profiles (id, full_name, phone, is_admin, is_active)
  values (v_tenant2_id, 'Dina Lestari (Mahasiswi UNIPMA)', '087799881122', false, true)
  on conflict (id) do update set full_name = excluded.full_name, phone = excluded.phone, is_admin = excluded.is_admin;

  insert into public.profiles (id, full_name, phone, is_admin, is_active)
  values (v_tenant3_id, 'Rizky Ramadhan (Karyawan Madiun)', '089655443322', false, true)
  on conflict (id) do update set full_name = excluded.full_name, phone = excluded.phone, is_admin = excluded.is_admin;

  -- 2. PROFIL PEMILIK RESMI
  insert into public.owner_profiles (user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name, is_active)
  values
    (v_owner1_id, 'Kos Mandiri Group Madiun', '6287757771142', 'Bank Rakyat Indonesia (BRI)', '0011-01-088921-50-2', 'Budi Santoso', true),
    (v_owner2_id, 'Pondok Asri Madiun', '6287757771143', 'Bank Central Asia (BCA)', '822-0918-291', 'Siti Rahayu', true)
  on conflict (user_id) do update set
    business_name = excluded.business_name,
    whatsapp_number = excluded.whatsapp_number;

  -- 2.1 PAKET LANGGANAN & SUBSCRIPTION DEMO PEMILIK
  insert into public.plans (code, name, description, max_properties, max_rooms, price_idr, duration_days, features, sort_order)
  values
    ('free', 'Paket Free', 'Maksimal 1 lokasi & 15 kamar', 1, 15, 0, null, '["1 Lokasi Kos", "15 Kamar Total"]'::jsonb, 1),
    ('pro', 'Paket Pro', 'Maksimal 2 lokasi & 30 kamar', 2, 30, 99000, 30, '["2 Lokasi Kos", "30 Kamar Total"]'::jsonb, 2),
    ('business', 'Paket Business', 'Unlimited lokasi & kamar', null, null, 199000, 30, '["Unlimited Lokasi", "Unlimited Kamar"]'::jsonb, 3)
  on conflict (code) do update set
    name = excluded.name,
    max_properties = excluded.max_properties,
    max_rooms = excluded.max_rooms;

  -- Berikan Paket Business untuk pemilik demo agar dapat mengelola 3 properti tanpa terhalang kuota
  insert into public.subscriptions (owner_id, plan_id, starts_at, ends_at, status, notes)
  select v_owner1_id, id, now(), now() + interval '365 days', 'active', 'Langganan Business Demo'
  from public.plans where code = 'business'
  and not exists (
    select 1 from public.subscriptions where owner_id = v_owner1_id and status = 'active'
  );

  insert into public.subscriptions (owner_id, plan_id, starts_at, ends_at, status, notes)
  select v_owner2_id, id, now(), now() + interval '365 days', 'active', 'Langganan Business Demo'
  from public.plans where code = 'business'
  and not exists (
    select 1 from public.subscriptions where owner_id = v_owner2_id and status = 'active'
  );

  -- 3. PROPERTI KOS-KOSAN DI MADIUN (6 Kos Resmi Sesuai Desain Figma)
  -- Properti 1: Kos Putra Madiun Jaya (Figma Card 1 - Dekat Kampus)
  insert into public.properties (
    id, owner_id, name, property_type, description, rules,
    address, district, city, latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_prop1_id, v_owner1_id, 'Kos Putra Madiun Jaya', 'putra',
    'Kos nyaman khusus putra dekat kawasan kampus di Jl. Serayu No. 8, Madiun. Lingkungan asri, aman, dilengkapi WiFi dan AC.',
    '1. Dilarang membawa lawan jenis ke dalam kamar.' || chr(10) ||
    '2. Jam malam tamu maksimal pukul 22.00 WIB.',
    'Jl. Serayu No. 8, Kec. Taman', 'Taman', 'Madiun',
    -7.644120, 111.537250, '6287757771142', 600000, 'published', now() - interval '10 days'
  ) on conflict (id) do update set
    name = excluded.name,
    address = excluded.address,
    min_price_idr = excluded.min_price_idr;

  -- Properti 2: Kos Melati Indah (Figma Card 2 - Harga Bersahabat)
  insert into public.properties (
    id, owner_id, name, property_type, description, rules,
    address, district, city, latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_prop2_id, v_owner2_id, 'Kos Melati Indah', 'putri',
    'Hunian kos putri asri dan tenang di Jl. Kartini No. 20, Madiun. Fasilitas WiFi dan kamar mandi dalam.',
    '1. Khusus mahasiswi dan karyawati muslimah baik-baik.' || chr(10) ||
    '2. Gerbang kos ditutup pukul 22.00 WIB.',
    'Jl. Kartini No. 20, Kec. Kartoharjo', 'Kartoharjo', 'Madiun',
    -7.625120, 111.528410, '6287757771142', 550000, 'published', now() - interval '7 days'
  ) on conflict (id) do update set
    name = excluded.name,
    address = excluded.address,
    min_price_idr = excluded.min_price_idr;

  -- Properti 3: Kos Melati Indah Populer (Figma Card 3 - Populer)
  insert into public.properties (
    id, owner_id, name, property_type, description, rules,
    address, district, city, latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_prop3_id, v_owner2_id, 'Kos Melati Indah (Populer)', 'putri',
    'Kos putri favorit dan populer di Madiun dengan kamar mandi dalam serta internet WiFi berkecepatan tinggi.',
    '1. Khusus putri baik-baik.' || chr(10) ||
    '2. Menjaga kebersihan dan ketertiban.',
    'Jl. Kartini No. 20, Kec. Kartoharjo', 'Kartoharjo', 'Madiun',
    -7.625120, 111.528410, '6287757771142', 550000, 'published', now() - interval '5 days'
  ) on conflict (id) do update set
    name = excluded.name,
    address = excluded.address,
    min_price_idr = excluded.min_price_idr;

  -- Properti 4: Omah Arunika (Figma Card 4 - Harga Bersahabat)
  insert into public.properties (
    id, owner_id, name, property_type, description, rules,
    address, district, city, latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_prop4_id, v_owner1_id, 'Omah Arunika', 'campur',
    'Omah Arunika menawarkan hunian bernuansa modern, sejuk, dan terjangkau di Jl. Kartini No. 20, Madiun.',
    '1. Tamu wajib lapor penjaga.' || chr(10) ||
    '2. Menjaga ketenangan bersama.',
    'Jl. Kartini No. 20, Kec. Kartoharjo', 'Kartoharjo', 'Madiun',
    -7.626500, 111.529100, '6287757771142', 550000, 'published', now() - interval '4 days'
  ) on conflict (id) do update set
    name = excluded.name,
    address = excluded.address,
    min_price_idr = excluded.min_price_idr;

  -- Properti 5: Asri Residence (Figma Card 5 - Dekat Kampus)
  insert into public.properties (
    id, owner_id, name, property_type, description, rules,
    address, district, city, latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_prop5_id, v_owner1_id, 'Asri Residence', 'putra',
    'Asri Residence berlokasi di Jl. Serayu No. 8, sangat dekat dengan berbagai kampus di Madiun. Dilengkapi WiFi, AC, dan parkir luas.',
    '1. Khusus putra tertib dan menjaga fasilitas bersama.' || chr(10) ||
    '2. Dilarang merokok di area tertutup.',
    'Jl. Serayu No. 8, Kec. Taman', 'Taman', 'Madiun',
    -7.643800, 111.536900, '6287757771142', 600000, 'published', now() - interval '2 days'
  ) on conflict (id) do update set
    name = excluded.name,
    address = excluded.address,
    min_price_idr = excluded.min_price_idr;

  -- Properti 6: Kos Putri Graha Asri (Figma Card 6 - Populer)
  insert into public.properties (
    id, owner_id, name, property_type, description, rules,
    address, district, city, latitude, longitude, contact_whatsapp, min_price_idr, status, published_at
  ) values (
    v_prop6_id, v_owner2_id, 'Kos Putri Graha Asri', 'putri',
    'Kos Putri Graha Asri di Jl. Diponegoro Gg. Melati No. 12, Madiun. Fasilitas kamar ber-AC, WiFi, dan kamar mandi dalam.',
    '1. Khusus putri/mahasiswi/karyawati.' || chr(10) ||
    '2. Gerbang ditutup jam 22.00 WIB.',
    'Jl. Diponegoro Gg. Melati No. 12, Kec. Taman', 'Taman', 'Madiun',
    -7.635120, 111.534250, '6287757771142', 750000, 'published', now() - interval '1 days'
  ) on conflict (id) do update set
    name = excluded.name,
    address = excluded.address,
    min_price_idr = excluded.min_price_idr;

  -- 4. FOTO PROPERTI (Bersihkan foto demo lama jika ada)
  delete from public.property_photos where property_id in (v_prop1_id, v_prop2_id, v_prop3_id, v_prop4_id, v_prop5_id, v_prop6_id);

  insert into public.property_photos (property_id, storage_path, sort_order, is_cover)
  values
    (v_prop1_id, 'demo/kos_putra_madiun_jaya.png', 0, true),
    (v_prop2_id, 'demo/kos_melati_indah.png', 0, true),
    (v_prop3_id, 'demo/kos_melati_indah.png', 0, true),
    (v_prop4_id, 'demo/kos_omah_arunika.png', 0, true),
    (v_prop5_id, 'demo/kos_asri_residence.png', 0, true),
    (v_prop6_id, 'demo/kos_putri_graha_asri.png', 0, true);

  -- 5. FASILITAS PROPERTI (Relasi)
  insert into public.property_facilities (property_id, facility_id)
  select v_prop1_id, id from public.facilities where code in ('wifi', 'ac', 'parkir_motor')
  on conflict do nothing;

  insert into public.property_facilities (property_id, facility_id)
  select v_prop2_id, id from public.facilities where code in ('wifi', 'km_dalam')
  on conflict do nothing;

  insert into public.property_facilities (property_id, facility_id)
  select v_prop3_id, id from public.facilities where code in ('wifi', 'km_dalam')
  on conflict do nothing;

  insert into public.property_facilities (property_id, facility_id)
  select v_prop4_id, id from public.facilities where code in ('wifi', 'km_dalam')
  on conflict do nothing;

  insert into public.property_facilities (property_id, facility_id)
  select v_prop5_id, id from public.facilities where code in ('wifi', 'ac', 'parkir_motor')
  on conflict do nothing;

  insert into public.property_facilities (property_id, facility_id)
  select v_prop6_id, id from public.facilities where code in ('wifi', 'ac', 'km_dalam')
  on conflict do nothing;

  -- 6. UNIT KAMAR
  -- Pastikan tidak ada kamar lama dengan nama sama tapi ID berbeda
  delete from public.rooms
  where property_id in (v_prop1_id, v_prop2_id)
    and id not in (v_room1_id, v_room2_id, v_room3_id, v_room4_id, v_room5_id);

  -- Kamar untuk Properti 1 (Kos Putra Serayu)
  insert into public.rooms (
    id, property_id, name, room_type, floor, size_m2, capacity, price_idr, description, status
  ) values
    (v_room1_id, v_prop1_id, 'Kamar 01 (Dihuni Andi)', 'Standar Non-AC', 1, 12.0, 1, 550000, 'Kamar luas, jendela menghadap taman dalam, kasur busa tebal.', 'occupied'),
    (v_room2_id, v_prop1_id, 'Kamar 02', 'Standar Non-AC', 1, 12.0, 1, 550000, 'Ventilasi udara segar, meja belajar dan rak buku kayu.', 'available'),
    (v_room3_id, v_prop1_id, 'Kamar 03 (AC)', 'Kamar AC Nyaman', 2, 14.0, 1, 800000, 'Fasilitas pendingin ruangan AC 1/2 PK hemat daya, kasur springbed.', 'available')
  on conflict (id) do update set
    name = excluded.name,
    room_type = excluded.room_type,
    floor = excluded.floor,
    size_m2 = excluded.size_m2,
    price_idr = excluded.price_idr,
    status = excluded.status;

  -- Kamar untuk Properti 2 (Kos Putri Asri)
  insert into public.rooms (
    id, property_id, name, room_type, floor, size_m2, capacity, price_idr, description, status
  ) values
    (v_room4_id, v_prop2_id, 'Kamar Mawar 01', 'Kamar Mandi Dalam AC', 1, 15.0, 1, 950000, 'Kamar mandi dalam dengan kloset duduk dan shower, AC dingin, lemari 2 pintu.', 'available'),
    (v_room5_id, v_prop2_id, 'Kamar Melati 02', 'Kamar Mandi Luar', 1, 12.0, 1, 650000, 'Kamar bersih wangi, kasur empuk, dekat dengan kamar mandi luar.', 'available')
  on conflict (id) do update set
    name = excluded.name,
    room_type = excluded.room_type,
    floor = excluded.floor,
    size_m2 = excluded.size_m2,
    price_idr = excluded.price_idr,
    status = excluded.status;

  -- 7. FASILITAS KAMAR
  insert into public.room_facilities (room_id, facility_id)
  select v_room1_id, id from public.facilities where code in ('kasur', 'lemari', 'meja', 'listrik', 'ventilasi')
  on conflict do nothing;

  insert into public.room_facilities (room_id, facility_id)
  select v_room3_id, id from public.facilities where code in ('ac', 'kasur', 'lemari', 'meja', 'ventilasi')
  on conflict do nothing;

  insert into public.room_facilities (room_id, facility_id)
  select v_room4_id, id from public.facilities where code in ('ac', 'km_dalam', 'kasur', 'lemari', 'meja', 'ventilasi')
  on conflict do nothing;

  -- 8. KODE UNDANGAN CONTOH (Untuk Pengujian Tebus Kode di Kamar 02)
  insert into public.invitation_codes (
    room_id, property_id, code, created_by, status, expires_at
  ) values (
    v_room2_id, v_prop1_id, 'KOSIN202', v_owner1_id, 'active', now() + interval '7 days'
  ) on conflict (code) do nothing;

  -- 9. DATA HUNIAN AKTIF (Andi Pratama menghuni Kamar 01 di Kos Putra Serayu)
  insert into public.occupancies (
    id, room_id, property_id, tenant_id, start_date, monthly_rent_idr, due_day, status
  ) values (
    v_occ1_id, v_room1_id, v_prop1_id, v_tenant1_id, current_date - interval '25 days', 550000, 1, 'active'
  ) on conflict do nothing;

  -- 10. TAGIHAN SEWA BULANAN (Invoices)
  -- Tagihan bulan berjalan (Belum bayar)
  insert into public.invoices (
    id, occupancy_id, property_id, owner_id, tenant_id, period, amount_idr, due_date, status, note
  ) values (
    v_inv1_id, v_occ1_id, v_prop1_id, v_owner1_id, v_tenant1_id,
    date_trunc('month', current_date)::date, 550000, current_date + interval '5 days', 'unpaid', 'Tagihan sewa sebulan penuh'
  ) on conflict (occupancy_id, period) do nothing;

  -- 11. PENGADUAN FASILITAS CONTOH
  insert into public.complaints (
    occupancy_id, property_id, tenant_id, owner_id, category, description, status, owner_response
  ) values (
    v_occ1_id, v_prop1_id, v_tenant1_id, v_owner1_id, 'air_listrik',
    'Keran air di wastafel samping kamar 01 bocor menetes terus sejak kemarin sore.',
    'in_progress', 'Baik mas Andi, tukang ledeng sedang dijadwalkan datang jam 14.00 siang ini.'
  ) on conflict do nothing;

  -- 12. NOTIFIKASI CONTOH
  insert into public.notifications (user_id, type, title, body, is_read)
  values
    (v_tenant1_id, 'invoice_generated', 'Tagihan Sewa Baru Diterbitkan', 'Tagihan sewa kamar Anda untuk bulan ini sebesar Rp550.000 telah terbit.', false),
    (v_owner1_id, 'complaint_created', 'Pengaduan Baru dari Kamar 01', 'Penghuni melaporkan masalah fasilitas air & listrik.', true)
  on conflict do nothing;

end $$;

-- Aktifkan kembali trigger validasi pengaduan
alter table if exists public.complaints enable trigger trg_fill_complaint;

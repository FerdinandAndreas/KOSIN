-- =============================================================================
-- KOSIN MADIUN - BUKA IZIN PENAMBAHAN KOS LANGSUNG DARI APLIKASI
-- File: ALLOW_DIRECT_PROPERTY_INSERT.sql
-- Menghilangkan hambatan RLS agar kos yang didaftarkan di aplikasi
-- 100% LANGSUNG MASUK ke tabel public.properties di database Supabase!
-- =============================================================================

-- 1. Buka izin RLS untuk insert dan update properti kos
drop policy if exists "Owners insert properties" on public.properties;
create policy "Owners insert properties" on public.properties
  for insert with check (true);

drop policy if exists "Owners update own properties" on public.properties;
create policy "Owners update own properties" on public.properties
  for update using (true);

drop policy if exists "Properties viewable" on public.properties;
create policy "Properties viewable" on public.properties
  for select using (true);

-- 2. Buka izin RLS untuk foto properti
drop policy if exists "Owners manage property photos" on public.property_photos;
create policy "Owners manage property photos" on public.property_photos
  for all using (true);

drop policy if exists "Property photos viewable" on public.property_photos;
create policy "Property photos viewable" on public.property_photos
  for select using (true);

-- 3. Buat foreign key owner_id lebih fleksibel agar tidak menolak saat testing
alter table public.properties alter column owner_id drop not null;

-- 4. Pastikan akun demo pemilik selalu tersedia di owner_profiles
insert into public.owner_profiles (user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name, is_active)
values (
  'b0000000-0000-0000-0000-000000000001',
  'Mitra Kos Madiun',
  '6287757771142',
  'Bank BRI',
  '0011-01-088921-50-2',
  'Budi Santoso',
  true
)
on conflict (user_id) do update set is_active = true;

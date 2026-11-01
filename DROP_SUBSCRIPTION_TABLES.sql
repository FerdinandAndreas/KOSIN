-- =============================================================================
-- KOSIN MADIUN - HAPUS TABEL & LOGIKA PAKET LANGGANAN
-- File: DROP_SUBSCRIPTION_TABLES.sql
-- Karena model bisnis KOSIN sekarang 100% bebas biaya (unlimited),
-- seluruh tabel dan fungsi langganan ini aman untuk dihapus dari Supabase.
-- =============================================================================

-- 1. Hapus trigger pembatas kuota pada properti dan kamar (jika masih ada)
drop trigger if exists trg_validate_property_quota on public.properties;
drop trigger if exists trg_validate_room_quota on public.rooms;
drop function if exists public.trg_check_property_quota();
drop function if exists public.trg_check_room_quota();
drop function if exists public.fn_get_active_owner_plan(uuid);

-- 2. Hapus 3 Tabel Langganan (Urutan berelasi: Transactions -> Subscriptions -> Plans)
drop table if exists public.subscription_transactions cascade;
drop table if exists public.subscriptions cascade;
drop table if exists public.plans cascade;

-- 3. Hapus tipe ENUM langganan yang sudah tidak dipakai
drop type if exists public.sub_pay_status cascade;
drop type if exists public.sub_status cascade;
drop type if exists public.sub_plan_code cascade;

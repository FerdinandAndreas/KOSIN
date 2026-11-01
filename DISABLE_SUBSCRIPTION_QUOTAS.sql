-- =============================================================================
-- KOSIN MADIUN - NONAKTIFKAN SELURUH ATURAN KUOTA & PAKET LANGGANAN
-- File: DISABLE_SUBSCRIPTION_QUOTAS.sql
-- Model Layanan: 100% Bebas & Gratis Tanpa Batasan (Unlimited)
-- Salin dan jalankan seluruh isi file ini di SQL Editor Supabase
-- =============================================================================

-- 1. Hapus trigger validasi kuota properti dan kamar
drop trigger if exists trg_validate_property_quota on public.properties;
drop trigger if exists trg_validate_room_quota on public.rooms;
drop function if exists public.trg_check_property_quota();
drop function if exists public.trg_check_room_quota();

-- 2. Jadikan fungsi pemeriksa paket selalu mengembalikan status Akses Penuh (Unlimited)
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
security definer
set search_path = public
as $$
begin
  return query select
    null::uuid as plan_id,
    'business'::sub_plan_code as code,
    'Akses Penuh Tanpa Batas (Gratis)'::text as name,
    null::integer as max_properties, -- NULL = Unlimited lokasi kos
    null::integer as max_rooms,      -- NULL = Unlimited kamar total
    now() as starts_at,
    null::timestamptz as ends_at,
    false as is_expired;
end;
$$;

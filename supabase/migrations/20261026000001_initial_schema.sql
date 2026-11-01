-- Migration 1: Extensions, Custom Types, and 22 Core Tables
create extension if not exists pgcrypto;
create extension if not exists "uuid-ossp";

-- Enums
do $$ begin create type owner_app_status as enum ('pending', 'approved', 'rejected'); exception when duplicate_object then null; end $$;
do $$ begin create type prop_type as enum ('putra', 'putri', 'campur'); exception when duplicate_object then null; end $$;
do $$ begin create type prop_status as enum ('draft', 'published', 'archived'); exception when duplicate_object then null; end $$;
do $$ begin create type room_status as enum ('available', 'occupied', 'unavailable'); exception when duplicate_object then null; end $$;
do $$ begin create type fac_scope as enum ('property', 'room'); exception when duplicate_object then null; end $$;
do $$ begin create type inq_status as enum ('new', 'contacted', 'closed'); exception when duplicate_object then null; end $$;
do $$ begin create type inv_code_status as enum ('active', 'used', 'expired', 'revoked'); exception when duplicate_object then null; end $$;
do $$ begin create type occ_status as enum ('active', 'ended'); exception when duplicate_object then null; end $$;
do $$ begin create type invoice_status as enum ('unpaid', 'awaiting_verification', 'paid', 'void'); exception when duplicate_object then null; end $$;
do $$ begin create type pay_method as enum ('transfer', 'cash', 'ewallet'); exception when duplicate_object then null; end $$;
do $$ begin create type rent_pay_status as enum ('awaiting_verification', 'verified', 'rejected'); exception when duplicate_object then null; end $$;
do $$ begin create type cmp_category as enum ('fasilitas_rusak', 'kebersihan', 'keamanan', 'air_listrik', 'tetangga', 'lainnya'); exception when duplicate_object then null; end $$;
do $$ begin create type cmp_status as enum ('new', 'in_progress', 'resolved'); exception when duplicate_object then null; end $$;

-- Tables
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default '',
  phone text,
  avatar_url text,
  is_admin boolean not null default false,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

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

create table if not exists public.properties (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  name text not null,
  property_type prop_type not null default 'campur',
  description text,
  rules text,
  address text not null,
  district text not null,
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

create table if not exists public.property_photos (
  id uuid primary key default gen_random_uuid(),
  property_id uuid not null references public.properties(id) on delete cascade,
  storage_path text not null,
  sort_order integer not null default 0,
  is_cover boolean not null default false
);

create table if not exists public.facilities (
  id smallint generated always as identity primary key,
  code text not null unique,
  name text not null,
  icon text,
  scope fac_scope not null
);

create table if not exists public.property_facilities (
  property_id uuid references public.properties(id) on delete cascade,
  facility_id smallint references public.facilities(id) on delete cascade,
  primary key (property_id, facility_id)
);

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

create table if not exists public.room_photos (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.rooms(id) on delete cascade,
  storage_path text not null,
  sort_order integer not null default 0
);

create table if not exists public.room_facilities (
  room_id uuid references public.rooms(id) on delete cascade,
  facility_id smallint references public.facilities(id) on delete cascade,
  primary key (room_id, facility_id)
);

create table if not exists public.favorites (
  user_id uuid references public.profiles(id) on delete cascade,
  property_id uuid references public.properties(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, property_id)
);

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

create table if not exists public.invitation_attempts (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  success boolean not null,
  created_at timestamptz not null default now()
);
create index if not exists idx_inv_attempts_user on public.invitation_attempts(user_id, created_at desc);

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

create table if not exists public.invoices (
  id uuid primary key default gen_random_uuid(),
  occupancy_id uuid not null references public.occupancies(id) on delete cascade,
  property_id uuid not null references public.properties(id) on delete cascade,
  owner_id uuid not null references public.owner_profiles(user_id) on delete cascade,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  period date not null,
  amount_idr integer not null check (amount_idr > 0),
  due_date date not null,
  status invoice_status not null default 'unpaid',
  note text,
  created_at timestamptz not null default now(),
  unique (occupancy_id, period)
);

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

create table if not exists public.complaint_photos (
  id uuid primary key default gen_random_uuid(),
  complaint_id uuid not null references public.complaints(id) on delete cascade,
  storage_path text not null
);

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

create table if not exists public.device_tokens (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  token text not null unique,
  platform text not null default 'android',
  created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id bigint generated always as identity primary key,
  actor_id uuid references public.profiles(id) on delete set null,
  action text not null,
  entity_type text,
  entity_id uuid,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

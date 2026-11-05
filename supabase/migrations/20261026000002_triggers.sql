-- Migration 2: Helper Functions and Database Triggers

-- Admin Checker
create or replace function public.is_admin()
returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce((select p.is_admin from public.profiles p where p.id = auth.uid()), false);
$$;

-- Trigger: New Auth User -> Profiles
create or replace function public.handle_new_user()
returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, full_name, phone)
  values (
    new.id,
    coalesce(new.raw_user_meta_data->>'full_name', ''),
    new.raw_user_meta_data->>'phone'
  )
  on conflict (id) do update set
    full_name = coalesce(excluded.full_name, public.profiles.full_name),
    phone = coalesce(excluded.phone, public.profiles.phone);
  return new;
end;
$$;

-- Trigger: Auto Confirm Email
create or replace function public.auto_confirm_new_user()
returns trigger language plpgsql security definer as $$
begin
  new.email_confirmed_at := coalesce(new.email_confirmed_at, now());
  return new;
end;
$$;

drop trigger if exists trg_auto_confirm_new_user on auth.users;
create trigger trg_auto_confirm_new_user
  before insert on auth.users
  for each row execute function public.auto_confirm_new_user();

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- Trigger: Block direct publish on properties
create or replace function public.block_direct_publish()
returns trigger
language plpgsql as $$
begin
  if new.status = 'published' and old.status is distinct from 'published'
     and coalesce(current_setting('app.allow_publish', true), '') <> 'on' then
    raise exception 'USE_PUBLISH_RPC' using hint = 'Gunakan RPC rpc_publish_property untuk menerbitkan kos.';
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_block_publish on public.properties;
create trigger trg_block_publish
  before update on public.properties
  for each row execute function public.block_direct_publish();

-- Trigger: Touch room status update timestamp
create or replace function public.touch_room()
returns trigger
language plpgsql as $$
begin
  if new.status is distinct from old.status then
    new.status_updated_at := now();
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_touch_room on public.rooms;
create trigger trg_touch_room
  before update on public.rooms
  for each row execute function public.touch_room();

-- Trigger: Sync min price on properties when rooms change
create or replace function public.sync_min_price()
returns trigger
language plpgsql security definer set search_path = public as $$
declare
  pid uuid := case when tg_op = 'DELETE' then old.property_id else new.property_id end;
begin
  update public.properties
  set min_price_idr = coalesce((select min(price_idr) from public.rooms where property_id = pid), 0),
      updated_at = now()
  where id = pid;
  return null;
end;
$$;

drop trigger if exists trg_sync_price on public.rooms;
create trigger trg_sync_price
  after insert or update of price_idr or delete on public.rooms
  for each row execute function public.sync_min_price();

-- Trigger: Auto-populate tenant & property in complaints
create or replace function public.fill_complaint_details()
returns trigger
language plpgsql security definer set search_path = public as $$
declare
  v_occ public.occupancies%rowtype;
begin
  select * into v_occ
  from public.occupancies
  where id = new.occupancy_id and tenant_id = auth.uid() and status = 'active';

  if not found then
    raise exception 'NOT_ACTIVE_RESIDENT' using hint = 'Anda hanya dapat membuat pengaduan untuk kamar yang sedang aktif Anda huni.';
  end if;

  new.tenant_id := v_occ.tenant_id;
  new.property_id := v_occ.property_id;
  select owner_id into new.owner_id from public.properties where id = v_occ.property_id;
  return new;
end;
$$;

drop trigger if exists trg_fill_complaint on public.complaints;
create trigger trg_fill_complaint
  before insert on public.complaints
  for each row execute function public.fill_complaint_details();

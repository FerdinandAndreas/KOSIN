-- Migration 4: Storage Buckets & Row Level Security Policies

-- Storage Buckets Setup
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  ('property-photos', 'property-photos', true, 1048576, array['image/jpeg', 'image/png', 'image/webp']),
  ('room-photos', 'room-photos', true, 1048576, array['image/jpeg', 'image/png', 'image/webp']),
  ('avatars', 'avatars', true, 524288, array['image/jpeg', 'image/png', 'image/webp']),
  ('rent-proofs', 'rent-proofs', false, 2097152, array['image/jpeg', 'image/png', 'image/webp']),
  ('complaint-photos', 'complaint-photos', false, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- Enable RLS across 22 tables
alter table public.profiles enable row level security;
alter table public.owner_applications enable row level security;
alter table public.owner_profiles enable row level security;
alter table public.properties enable row level security;
alter table public.property_photos enable row level security;
alter table public.facilities enable row level security;
alter table public.property_facilities enable row level security;
alter table public.rooms enable row level security;
alter table public.room_photos enable row level security;
alter table public.room_facilities enable row level security;
alter table public.favorites enable row level security;
alter table public.inquiries enable row level security;
alter table public.invitation_codes enable row level security;
alter table public.invitation_attempts enable row level security;
alter table public.occupancies enable row level security;
alter table public.invoices enable row level security;
alter table public.rent_payments enable row level security;
alter table public.complaints enable row level security;
alter table public.complaint_photos enable row level security;
alter table public.notifications enable row level security;
alter table public.device_tokens enable row level security;
alter table public.audit_logs enable row level security;

-- Policies: Profiles
create policy "Profiles read public" on public.profiles for select using (true);
create policy "Users update own profile" on public.profiles for update
  using (auth.uid() = id)
  with check (auth.uid() = id and is_admin = (select p.is_admin from public.profiles p where p.id = auth.uid()));

-- Policies: Owner Applications
create policy "Applicants and admin view applications" on public.owner_applications for select
  using (user_id = auth.uid() or public.is_admin());
create policy "Users insert application" on public.owner_applications for insert
  with check (user_id = auth.uid());

-- Policies: Owner Profiles
create policy "Owner profiles viewable" on public.owner_profiles for select using (true);
create policy "Owners update own profile" on public.owner_profiles for update using (user_id = auth.uid());

-- Policies: Facilities & Perantara (Public Read)
create policy "Facilities read public" on public.facilities for select using (true);
create policy "Property facilities read public" on public.property_facilities for select using (true);
create policy "Owners manage property facilities" on public.property_facilities for all
  using (exists (select 1 from public.properties p where p.id = property_facilities.property_id and p.owner_id = auth.uid()));

create policy "Room facilities read public" on public.room_facilities for select using (true);
create policy "Owners manage room facilities" on public.room_facilities for all
  using (exists (
    select 1 from public.rooms r
    join public.properties p on p.id = r.property_id
    where r.id = room_facilities.room_id and p.owner_id = auth.uid()
  ));

-- Policies: Properties
create policy "Properties viewable" on public.properties for select
  using (status = 'published' or owner_id = auth.uid() or public.is_admin());
create policy "Owners insert properties" on public.properties for insert
  with check (owner_id = auth.uid() and exists (select 1 from public.owner_profiles op where op.user_id = auth.uid() and op.is_active = true));
create policy "Owners update own properties" on public.properties for update using (owner_id = auth.uid());
create policy "Owners archive properties" on public.properties for delete using (owner_id = auth.uid());

-- Policies: Property Photos
create policy "Property photos viewable" on public.property_photos for select
  using (exists (
    select 1 from public.properties p
    where p.id = property_photos.property_id and (p.status = 'published' or p.owner_id = auth.uid() or public.is_admin())
  ));
create policy "Owners manage property photos" on public.property_photos for all
  using (exists (select 1 from public.properties p where p.id = property_photos.property_id and p.owner_id = auth.uid()));

-- Policies: Rooms
create policy "Rooms viewable" on public.rooms for select
  using (exists (
    select 1 from public.properties p
    where p.id = rooms.property_id and (p.status = 'published' or p.owner_id = auth.uid() or public.is_admin())
  ));
create policy "Owners manage rooms" on public.rooms for all
  using (exists (select 1 from public.properties p where p.id = rooms.property_id and p.owner_id = auth.uid()));

-- Policies: Room Photos
create policy "Room photos viewable" on public.room_photos for select
  using (exists (
    select 1 from public.rooms r
    join public.properties p on p.id = r.property_id
    where r.id = room_photos.room_id and (p.status = 'published' or p.owner_id = auth.uid() or public.is_admin())
  ));
create policy "Owners manage room photos" on public.room_photos for all
  using (exists (
    select 1 from public.rooms r
    join public.properties p on p.id = r.property_id
    where r.id = room_photos.room_id and p.owner_id = auth.uid()
  ));

-- Policies: Favorites
create policy "Users view own favorites" on favorites for select using (user_id = auth.uid());
create policy "Users insert own favorites" on favorites for insert with check (user_id = auth.uid());
create policy "Users delete own favorites" on favorites for delete using (user_id = auth.uid());

-- Policies: Inquiries
create policy "Inquiries visible to sender and owner" on public.inquiries for select
  using (sender_id = auth.uid() or exists (select 1 from public.properties p where p.id = inquiries.property_id and p.owner_id = auth.uid()));
create policy "Users insert inquiry" on public.inquiries for insert with check (sender_id = auth.uid());
create policy "Owners update inquiry status" on public.inquiries for update
  using (exists (select 1 from public.properties p where p.id = inquiries.property_id and p.owner_id = auth.uid()));

-- Policies: Invitation Codes
create policy "Owners manage invitation codes" on public.invitation_codes for all
  using (exists (select 1 from public.properties p where p.id = invitation_codes.property_id and p.owner_id = auth.uid()));

-- Policies: Occupancies
create policy "Occupancies visible to resident and owner" on public.occupancies for select
  using (tenant_id = auth.uid() or exists (select 1 from public.properties p where p.id = occupancies.property_id and p.owner_id = auth.uid()));

-- Policies: Invoices
create policy "Invoices visible to tenant and owner" on public.invoices for select
  using (tenant_id = auth.uid() or owner_id = auth.uid());

-- Policies: Rent Payments
create policy "Rent payments visible to tenant and owner" on public.rent_payments for select
  using (tenant_id = auth.uid() or exists (select 1 from public.invoices i where i.id = rent_payments.invoice_id and i.owner_id = auth.uid()));
create policy "Tenants insert rent payment" on public.rent_payments for insert
  with check (tenant_id = auth.uid());

-- Policies: Complaints & Photos
create policy "Complaints visible to tenant and owner" on public.complaints for select
  using (tenant_id = auth.uid() or owner_id = auth.uid());
create policy "Tenants create complaints" on public.complaints for insert
  with check (tenant_id = auth.uid());
create policy "Owners update complaints" on public.complaints for update
  using (owner_id = auth.uid());

create policy "Complaint photos viewable" on public.complaint_photos for select
  using (exists (
    select 1 from public.complaints c
    where c.id = complaint_photos.complaint_id and (c.tenant_id = auth.uid() or c.owner_id = auth.uid())
  ));
create policy "Tenants insert complaint photos" on public.complaint_photos for insert
  with check (exists (select 1 from public.complaints c where c.id = complaint_photos.complaint_id and c.tenant_id = auth.uid()));

-- Policies: Notifications & Device Tokens
create policy "Notifications own" on public.notifications for all using (user_id = auth.uid());
create policy "Device tokens own" on public.device_tokens for all using (user_id = auth.uid());

-- Policies: Audit Logs
create policy "Audit logs admin view" on public.audit_logs for select using (public.is_admin());

-- Storage Objects Policies (storage.objects)
create policy "Public read property photos" on storage.objects for select
  using (bucket_id in ('property-photos', 'room-photos', 'avatars'));

create policy "Authenticated upload avatars" on storage.objects for insert
  with check (bucket_id = 'avatars' and auth.uid() is not null);

create policy "Authenticated upload property photos" on storage.objects for insert
  with check (bucket_id in ('property-photos', 'room-photos') and auth.uid() is not null);

create policy "Tenants upload rent proofs" on storage.objects for insert
  with check (bucket_id = 'rent-proofs' and auth.uid() is not null);

create policy "Tenants and owners view rent proofs" on storage.objects for select
  using (bucket_id = 'rent-proofs' and auth.uid() is not null);

create policy "Tenants upload complaint photos" on storage.objects for insert
  with check (bucket_id = 'complaint-photos' and auth.uid() is not null);

create policy "Tenants and owners view complaint photos" on storage.objects for select
  using (bucket_id = 'complaint-photos' and auth.uid() is not null);

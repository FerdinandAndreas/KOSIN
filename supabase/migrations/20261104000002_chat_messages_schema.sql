-- =============================================================================
-- Migration 9: Sistem Pesan & Percakapan Realtime (Chat, VN, Lampiran Foto/Dokumen)
-- =============================================================================

-- 1. Tipe ENUM Jenis Pesan Chat
do $$ begin
  create type chat_message_type as enum ('text', 'image', 'document', 'voice_note', 'location');
exception when duplicate_object then null; end $$;

-- 2. Tabel Ruang Obrolan (Chat Rooms)
create table if not exists public.chat_rooms (
  id uuid primary key default gen_random_uuid(),
  property_id uuid references public.properties(id) on delete set null,
  tenant_id uuid not null references public.profiles(id) on delete cascade,
  owner_id uuid not null references public.profiles(id) on delete cascade,
  room_number text default 'Kamar A3',
  last_message text default '',
  last_message_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_chat_rooms_tenant on public.chat_rooms(tenant_id);
create index if not exists idx_chat_rooms_owner on public.chat_rooms(owner_id);
create index if not exists idx_chat_rooms_last_msg on public.chat_rooms(last_message_at desc);

-- 3. Tabel Pesan (Chat Messages)
create table if not exists public.chat_messages (
  id uuid primary key default gen_random_uuid(),
  room_id uuid not null references public.chat_rooms(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  message_type chat_message_type not null default 'text',
  content text default '',
  media_url text,
  media_name text,
  voice_duration text,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

create index if not exists idx_chat_messages_room on public.chat_messages(room_id, created_at asc);
create index if not exists idx_chat_messages_unread on public.chat_messages(room_id, is_read) where is_read = false;

-- 4. Aktifkan Supabase Realtime Replikasi untuk Chat Messages
do $$ begin
  alter publication supabase_realtime add table public.chat_rooms;
exception when others then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.chat_messages;
exception when others then null; end $$;

-- 5. Row Level Security (RLS) Isolasi Obrolan Antarpengguna
alter table public.chat_rooms enable row level security;
alter table public.chat_messages enable row level security;

-- Pengguna hanya bisa melihat ruang obrolan miliknya sendiri
drop policy if exists "Users view own chat rooms" on public.chat_rooms;
create policy "Users view own chat rooms" on public.chat_rooms
  for select using (auth.uid() = tenant_id or auth.uid() = owner_id or public.is_admin());

drop policy if exists "Users insert chat rooms" on public.chat_rooms;
create policy "Users insert chat rooms" on public.chat_rooms
  for insert with check (auth.uid() = tenant_id or auth.uid() = owner_id);

-- Pesan hanya bisa dilihat & dikirim oleh peserta room terkait
drop policy if exists "Participants view messages" on public.chat_messages;
create policy "Participants view messages" on public.chat_messages
  for select using (
    exists (
      select 1 from public.chat_rooms r
      where r.id = chat_messages.room_id
      and (r.tenant_id = auth.uid() or r.owner_id = auth.uid())
    ) or public.is_admin()
  );

drop policy if exists "Participants send messages" on public.chat_messages;
create policy "Participants send messages" on public.chat_messages
  for insert with check (
    auth.uid() = sender_id and
    exists (
      select 1 from public.chat_rooms r
      where r.id = chat_messages.room_id
      and (r.tenant_id = auth.uid() or r.owner_id = auth.uid())
    )
  );

-- Tandai pesan sudah dibaca (is_read = true)
drop policy if exists "Participants update read status" on public.chat_messages;
create policy "Participants update read status" on public.chat_messages
  for update using (
    exists (
      select 1 from public.chat_rooms r
      where r.id = chat_messages.room_id
      and (r.tenant_id = auth.uid() or r.owner_id = auth.uid())
    )
  );

-- 6. Storage Bucket untuk Lampiran Chat (Foto, Dokumen, Voice Note)
insert into storage.buckets (id, name, public)
values ('chat-attachments', 'chat-attachments', true)
on conflict (id) do nothing;

drop policy if exists "Public Access Chat Attachments" on storage.objects;
create policy "Public Access Chat Attachments" on storage.objects
  for select using (bucket_id = 'chat-attachments');

drop policy if exists "Authenticated Upload Chat Attachments" on storage.objects;
create policy "Authenticated Upload Chat Attachments" on storage.objects
  for insert with check (bucket_id = 'chat-attachments' and auth.role() = 'authenticated');

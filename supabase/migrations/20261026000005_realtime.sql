-- Migration 5: Enable Supabase Realtime Replication

do $$ begin
  alter publication supabase_realtime add table public.rooms;
exception when others then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.notifications;
exception when others then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.complaints;
exception when others then null; end $$;

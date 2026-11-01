-- Migration 6: Proteksi Brute Force & Kebijakan Keamanan Akun
-- 1. Penangguhan akun selama 30 menit setelah 5 kali gagal login berturut-turut.
-- 2. Pencatatan audit log & notifikasi keamanan ke email pemilik akun.

-- 1. Tabel Percobaan Login Pengguna
create table if not exists public.login_attempts (
  id uuid primary key default gen_random_uuid(),
  email text not null unique,
  failed_count int not null default 0,
  locked_until timestamptz,
  last_attempt_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);

create index if not exists idx_login_attempts_email on public.login_attempts(email);
create index if not exists idx_login_attempts_locked on public.login_attempts(locked_until) where locked_until is not null;

-- RLS: Hanya sistem/service_role yang dapat mengelola tabel ini
alter table public.login_attempts enable row level security;

-- 2. Fungsi Stored Procedure: Catat Percobaan Login
create or replace function public.rpc_record_login_attempt(
  p_email text,
  p_success boolean
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_normalized_email text := lower(trim(p_email));
  v_row public.login_attempts%rowtype;
  v_user_id uuid;
  v_lockout_interval interval := interval '30 minutes';
  v_now timestamptz := now();
begin
  if p_success then
    -- Reset counter jika login berhasil
    delete from public.login_attempts where email = v_normalized_email;
    return jsonb_build_object('is_locked', false, 'remaining_seconds', 0, 'failed_count', 0);
  end if;

  -- Jika gagal login:
  select * into v_row from public.login_attempts where email = v_normalized_email;

  if not found then
    insert into public.login_attempts (email, failed_count, last_attempt_at)
    values (v_normalized_email, 1, v_now)
    returning * into v_row;
  else
    -- Jika penangguhan sebelumnya sudah kadaluarsa, mulai counter dari 1
    if v_row.locked_until is not null and v_row.locked_until <= v_now then
      v_row.failed_count := 0;
      v_row.locked_until := null;
    end if;

    v_row.failed_count := v_row.failed_count + 1;
    v_row.last_attempt_at := v_now;

    -- Batas 5 kali kegagalan: Suspend selama 30 menit
    if v_row.failed_count >= 5 then
      v_row.locked_until := v_now + v_lockout_interval;

      -- Cari user id untuk notifikasi jika terdaftar
      select id into v_user_id from public.profiles where lower(email) = v_normalized_email limit 1;

      -- Buat notifikasi keamanan in-app & trigger email
      if v_user_id is not null then
        insert into public.notifications (user_id, type, title, body, data)
        values (
          v_user_id,
          'security_alert',
          '⚠️ Peringatan Keamanan: Terdeteksi Percobaan Brute Force',
          'Sistem mendeteksi 5 kali kegagalan login berturut-turut pada akun Anda (' || v_normalized_email || '). Demi keamanan, login ditangguhkan selama 30 menit.',
          jsonb_build_object(
            'event', 'brute_force_lockout',
            'locked_until', v_row.locked_until,
            'lockout_minutes', 30
          )
        );
      end if;

      -- Catat audit log keamanan
      insert into public.audit_logs (actor_id, action, entity_type, metadata)
      values (
        v_user_id,
        'BRUTE_FORCE_LOCKOUT_SUSPEND_30_MIN',
        'auth_security',
        jsonb_build_object(
          'email', v_normalized_email,
          'failed_count', v_row.failed_count,
          'locked_until', v_row.locked_until,
          'lockout_minutes', 30,
          'reason', '5 consecutive failed login attempts detected'
        )
      );
    end if;

    update public.login_attempts
    set failed_count = v_row.failed_count,
        locked_until = v_row.locked_until,
        last_attempt_at = v_row.last_attempt_at
    where email = v_normalized_email;
  end if;

  return jsonb_build_object(
    'is_locked', (v_row.locked_until is not null and v_row.locked_until > v_now),
    'remaining_seconds', greatest(0, extract(epoch from (v_row.locked_until - v_now))::int),
    'failed_count', v_row.failed_count
  );
end;
$$;

-- 3. Fungsi Memeriksa Status Lockout
create or replace function public.rpc_check_login_lockout(
  p_email text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_normalized_email text := lower(trim(p_email));
  v_row public.login_attempts%rowtype;
  v_now timestamptz := now();
begin
  select * into v_row from public.login_attempts where email = v_normalized_email;

  if not found or v_row.locked_until is null or v_row.locked_until <= v_now then
    return jsonb_build_object('is_locked', false, 'remaining_seconds', 0);
  end if;

  return jsonb_build_object(
    'is_locked', true,
    'remaining_seconds', greatest(0, extract(epoch from (v_row.locked_until - v_now))::int)
  );
end;
$$;

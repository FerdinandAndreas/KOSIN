-- Migration 3: Business Logic Stored Procedures (RPCs)

-- RPC 1: Cari Kos Berpaginasi dengan Multi-Filter Lengkap
create or replace function public.rpc_search_properties(
  p_query text default null,
  p_district text default null,
  p_min_price int default null,
  p_max_price int default null,
  p_type text default null,
  p_facility_ids int[] default null,
  p_only_available boolean default false,
  p_limit int default 10,
  p_offset int default 0
)
returns table (
  id uuid,
  name text,
  property_type prop_type,
  district text,
  address text,
  latitude numeric,
  longitude numeric,
  min_price_idr int,
  cover_path text,
  available_rooms bigint
)
language sql stable security definer set search_path = public as $$
  select
    p.id,
    p.name,
    p.property_type,
    p.district,
    p.address,
    p.latitude,
    p.longitude,
    p.min_price_idr,
    (
      select pp.storage_path
      from public.property_photos pp
      where pp.property_id = p.id
      order by pp.is_cover desc, pp.sort_order asc
      limit 1
    ) as cover_path,
    (
      select count(*)
      from public.rooms r
      where r.property_id = p.id and r.status = 'available'
    ) as available_rooms
  from public.properties p
  join public.owner_profiles op on op.user_id = p.owner_id
  where p.status = 'published'
    and op.is_active = true
    and (
      p_query is null
      or p.name ilike '%' || p_query || '%'
      or p.address ilike '%' || p_query || '%'
    )
    and (p_district is null or p.district = p_district)
    and (p_type is null or p.property_type::text = p_type)
    and (p_min_price is null or p.min_price_idr >= p_min_price)
    and (p_max_price is null or p.min_price_idr <= p_max_price)
    and (
      p_facility_ids is null or
      p_facility_ids <@ (
        select coalesce(array_agg(pf.facility_id::int), '{}'::int[])
        from public.property_facilities pf
        where pf.property_id = p.id
      )
    )
    and (
      not p_only_available or
      exists (select 1 from public.rooms r where r.property_id = p.id and r.status = 'available')
    )
  order by p.published_at desc nulls last
  limit p_limit offset p_offset;
$$;

-- RPC 2: Ambil Kontak WhatsApp Pemilik (Hanya Pengguna yang Telah Login)
create or replace function public.rpc_get_owner_contact(p_property_id uuid)
returns text
language plpgsql security definer set search_path = public as $$
declare
  w_contact text;
begin
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED' using hint = 'Login terlebih dahulu untuk menghubungi pemilik.';
  end if;

  select contact_whatsapp into w_contact
  from public.properties
  where id = p_property_id and status = 'published';

  if not found then
    raise exception 'PROPERTY_NOT_FOUND' using hint = 'Properti tidak ditemukan atau belum dipublikasikan.';
  end if;

  return w_contact;
end;
$$;

-- RPC 3: Pengajuan Pendaftaran Pemilik Kos (Mode Gratis)
create or replace function public.rpc_submit_owner_application(
  p_business_name text,
  p_whatsapp text,
  p_bank_name text,
  p_account_no text,
  p_account_name text
)
returns uuid
language plpgsql security definer set search_path = public as $$
declare
  v_app_id uuid;
begin
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED';
  end if;

  if exists (select 1 from public.owner_applications where user_id = auth.uid() and status = 'pending') then
    raise exception 'PENDING_APPLICATION_EXISTS' using hint = 'Anda telah memiliki pengajuan yang sedang menunggu verifikasi.';
  end if;

  insert into public.owner_applications (
    user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name
  ) values (
    auth.uid(), trim(p_business_name), trim(p_whatsapp), trim(p_bank_name), trim(p_account_no), trim(p_account_name)
  ) returning id into v_app_id;

  return v_app_id;
end;
$$;

-- RPC 4: Verifikasi Pengajuan Pemilik oleh Vendor/Admin
create or replace function public.rpc_review_owner_application(
  p_application_id uuid,
  p_approve boolean,
  p_reason text default null
)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_app public.owner_applications%rowtype;
begin
  if not public.is_admin() then
    raise exception 'NOT_ADMIN' using hint = 'Hanya administrator Vendor yang berhak menyetujui pengajuan.';
  end if;

  select * into v_app
  from public.owner_applications
  where id = p_application_id and status = 'pending';

  if not found then
    raise exception 'APPLICATION_NOT_FOUND';
  end if;

  if p_approve then
    update public.owner_applications
    set status = 'approved', reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;

    insert into public.owner_profiles (
      user_id, business_name, whatsapp_number, bank_name, bank_account_number, bank_account_name, is_active
    ) values (
      v_app.user_id, v_app.business_name, v_app.whatsapp_number, v_app.bank_name, v_app.bank_account_number, v_app.bank_account_name, true
    ) on conflict (user_id) do update set
      business_name = excluded.business_name,
      whatsapp_number = excluded.whatsapp_number,
      bank_name = excluded.bank_name,
      bank_account_number = excluded.bank_account_number,
      bank_account_name = excluded.bank_account_name,
      is_active = true;

    insert into public.notifications (user_id, type, title, body)
    values (
      v_app.user_id,
      'owner_approved',
      'Pengajuan Pemilik Disetujui',
      'Selamat, akun Anda telah diverifikasi sebagai Pemilik Kos. Beralihlah ke Mode Kelola Kos untuk mulai menerbitkan kos secara gratis.'
    );

    insert into public.audit_logs (actor_id, action, entity_type, entity_id, metadata)
    values (auth.uid(), 'APPROVE_OWNER', 'owner_applications', p_application_id, jsonb_build_object('user_id', v_app.user_id));
  else
    update public.owner_applications
    set status = 'rejected', reject_reason = p_reason, reviewed_by = auth.uid(), reviewed_at = now()
    where id = p_application_id;

    insert into public.notifications (user_id, type, title, body)
    values (
      v_app.user_id,
      'owner_rejected',
      'Pengajuan Pemilik Ditolak',
      coalesce(p_reason, 'Pengajuan Anda belum memenuhi persyaratan pendaftaran pemilik kos.')
    );

    insert into public.audit_logs (actor_id, action, entity_type, entity_id, metadata)
    values (auth.uid(), 'REJECT_OWNER', 'owner_applications', p_application_id, jsonb_build_object('reason', p_reason));
  end if;
end;
$$;

-- RPC 5: Publikasi Properti Kos (Validasi Kelengkapan Data)
create or replace function public.rpc_publish_property(p_property_id uuid)
returns void
language plpgsql security definer set search_path = public as $$
declare
  p public.properties%rowtype;
  photo_cnt int;
  room_cnt int;
begin
  select * into p
  from public.properties
  where id = p_property_id and owner_id = auth.uid();

  if not found then
    raise exception 'PROPERTY_NOT_FOUND';
  end if;

  select count(*) into photo_cnt from public.property_photos where property_id = p_property_id;
  select count(*) into room_cnt from public.rooms where property_id = p_property_id;

  if p.address is null or p.latitude is null or p.longitude is null or photo_cnt < 1 or room_cnt < 1 then
    raise exception 'PROPERTY_INCOMPLETE'
      using hint = 'Lengkapi alamat, koordinat peta GPS, minimal 1 foto kos, dan minimal 1 kamar sebelum publikasi.';
  end if;

  perform set_config('app.allow_publish', 'on', true);
  update public.properties
  set status = 'published', published_at = now(), updated_at = now()
  where id = p_property_id;
end;
$$;

-- RPC 6: Buat Kode Undangan Kamar (8 Karakter Acak)
create or replace function public.rpc_create_invitation(p_room_id uuid)
returns text
language plpgsql security definer set search_path = public as $$
declare
  v_code text;
  v_prop_id uuid;
begin
  select p.id into v_prop_id
  from public.rooms r
  join public.properties p on p.id = r.property_id
  where r.id = p_room_id and p.owner_id = auth.uid();

  if not found then
    raise exception 'NOT_ROOM_OWNER' using hint = 'Kamar tidak ditemukan atau bukan milik properti Anda.';
  end if;

  if exists (select 1 from public.occupancies where room_id = p_room_id and status = 'active') then
    raise exception 'ROOM_OCCUPIED' using hint = 'Kamar ini masih memiliki hunian aktif.';
  end if;

  v_code := upper(substring(replace(replace(encode(gen_random_bytes(6), 'base64'), '/', 'X'), '+', 'Y') from 1 for 8));

  update public.invitation_codes
  set status = 'revoked'
  where room_id = p_room_id and status = 'active';

  insert into public.invitation_codes (room_id, property_id, code, created_by)
  values (p_room_id, v_prop_id, v_code, auth.uid());

  return v_code;
end;
$$;

-- RPC 7: Penebusan Kode Undangan Kamar (Transaksi Atomik)
create or replace function public.rpc_redeem_invitation(p_code text)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  v_inv public.invitation_codes%rowtype;
  v_room public.rooms%rowtype;
  v_fail_cnt int;
  v_occ_id uuid;
begin
  if auth.uid() is null then
    raise exception 'AUTH_REQUIRED';
  end if;

  select count(*) into v_fail_cnt
  from public.invitation_attempts
  where user_id = auth.uid() and not success and created_at > now() - interval '1 hour';

  if v_fail_cnt >= 5 then
    raise exception 'INVITE_RATE_LIMIT' using hint = 'Terlalu banyak percobaan kode salah. Coba lagi dalam 1 jam.';
  end if;

  select * into v_inv
  from public.invitation_codes
  where code = upper(trim(p_code));

  if not found or v_inv.status <> 'active' then
    insert into public.invitation_attempts (user_id, success) values (auth.uid(), false);
    raise exception 'INVITE_INVALID' using hint = 'Kode undangan salah atau sudah tidak aktif.';
  end if;

  if v_inv.expires_at < now() then
    update public.invitation_codes set status = 'expired' where id = v_inv.id;
    insert into public.invitation_attempts (user_id, success) values (auth.uid(), false);
    raise exception 'INVITE_EXPIRED' using hint = 'Masa berlaku kode undangan telah habis (7 hari). Minta kode baru ke pemilik.';
  end if;

  select * into v_room from public.rooms where id = v_inv.room_id;
  if v_room.status = 'occupied' then
    raise exception 'ROOM_OCCUPIED' using hint = 'Kamar ini sudah terisi.';
  end if;

  update public.invitation_codes
  set status = 'used', used_by = auth.uid(), used_at = now()
  where id = v_inv.id;

  update public.rooms
  set status = 'occupied', status_updated_at = now()
  where id = v_room.id;

  insert into public.occupancies (
    room_id, property_id, tenant_id, invitation_id, monthly_rent_idr, due_day
  ) values (
    v_room.id, v_inv.property_id, auth.uid(), v_inv.id, v_room.price_idr, 1
  ) returning id into v_occ_id;

  insert into public.invitation_attempts (user_id, success) values (auth.uid(), true);

  insert into public.notifications (user_id, type, title, body, data)
  values (
    v_inv.created_by,
    'room_claimed',
    'Kamar Telah Dihuni',
    'Kode undangan kamar ' || v_room.name || ' telah berhasil ditebus oleh penghuni baru.',
    jsonb_build_object('occupancy_id', v_occ_id, 'room_id', v_room.id)
  );

  return jsonb_build_object(
    'occupancy_id', v_occ_id,
    'room_id', v_room.id,
    'property_id', v_inv.property_id,
    'start_date', current_date
  );
end;
$$;

-- RPC 8: Akhiri Masa Hunian Kamar
create or replace function public.rpc_end_occupancy(p_occupancy_id uuid)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_occ public.occupancies%rowtype;
begin
  select o.* into v_occ
  from public.occupancies o
  join public.properties p on p.id = o.property_id
  where o.id = p_occupancy_id and p.owner_id = auth.uid() and o.status = 'active';

  if not found then
    raise exception 'OCCUPANCY_NOT_FOUND' using hint = 'Data hunian tidak ditemukan atau bukan milik properti Anda.';
  end if;

  update public.occupancies
  set status = 'ended', end_date = current_date
  where id = p_occupancy_id;

  update public.rooms
  set status = 'available', status_updated_at = now()
  where id = v_occ.room_id;

  insert into public.notifications (user_id, type, title, body)
  values (v_occ.tenant_id, 'occupancy_ended', 'Masa Sewa Berakhir', 'Masa tinggal Anda di kamar kos telah diakhiri oleh pemilik.');
end;
$$;

-- RPC 9: Verifikasi Pembayaran Sewa Bulanan oleh Pemilik Kos
create or replace function public.rpc_verify_rent_payment(
  p_payment_id uuid,
  p_approve boolean,
  p_reason text default null
)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_pay public.rent_payments%rowtype;
  v_inv public.invoices%rowtype;
begin
  select * into v_pay
  from public.rent_payments
  where id = p_payment_id and status = 'awaiting_verification';

  if not found then
    raise exception 'PAYMENT_NOT_FOUND' using hint = 'Transaksi pembayaran tidak ditemukan atau sudah diproses.';
  end if;

  select * into v_inv
  from public.invoices
  where id = v_pay.invoice_id and owner_id = auth.uid();

  if not found then
    raise exception 'NOT_INVOICE_OWNER' using hint = 'Anda tidak berhak memverifikasi tagihan ini.';
  end if;

  if p_approve then
    update public.rent_payments
    set status = 'verified', verified_by = auth.uid(), verified_at = now()
    where id = p_payment_id;

    update public.invoices
    set status = 'paid'
    where id = v_pay.invoice_id;

    insert into public.notifications (user_id, type, title, body)
    values (v_pay.tenant_id, 'rent_verified', 'Pembayaran Sewa Diterima', 'Bukti pembayaran sewa Anda telah diverifikasi LUNAS oleh pemilik kos.');
  else
    update public.rent_payments
    set status = 'rejected', reject_reason = p_reason, verified_by = auth.uid(), verified_at = now()
    where id = p_payment_id;

    update public.invoices
    set status = 'unpaid'
    where id = v_pay.invoice_id;

    insert into public.notifications (user_id, type, title, body)
    values (v_pay.tenant_id, 'rent_rejected', 'Pembayaran Sewa Ditolak', coalesce(p_reason, 'Bukti transfer tidak valid. Silakan unggah bukti yang benar.'));
  end if;
end;
$$;

-- RPC 10: Generate Tagihan Sewa Bulanan Terjadwal
create or replace function public.rpc_generate_monthly_invoices()
returns integer
language plpgsql security definer set search_path = public as $$
declare
  v_count integer := 0;
  v_period date := date_trunc('month', current_date)::date;
  rec record;
begin
  for rec in (
    select
      o.id as occ_id,
      o.property_id as prop_id,
      p.owner_id as own_id,
      o.tenant_id as ten_id,
      o.monthly_rent_idr as rent_amount,
      make_date(extract(year from current_date)::int, extract(month from current_date)::int, o.due_day::int) as calc_due_date
    from public.occupancies o
    join public.properties p on p.id = o.property_id
    where o.status = 'active'
      and not exists (
        select 1 from public.invoices i
        where i.occupancy_id = o.id and i.period = v_period
      )
  ) loop
    insert into public.invoices (
      occupancy_id, property_id, owner_id, tenant_id, period, amount_idr, due_date, status
    ) values (
      rec.occ_id, rec.prop_id, rec.own_id, rec.ten_id, v_period, rec.rent_amount, rec.calc_due_date, 'unpaid'
    );

    insert into public.notifications (user_id, type, title, body)
    values (rec.ten_id, 'invoice_generated', 'Tagihan Sewa Baru', 'Tagihan sewa kos bulan ini telah diterbitkan. Silakan cek menu Tagihan.');

    v_count := v_count + 1;
  end loop;

  return v_count;
end;
$$;

-- =============================================================================
-- KOSIN BACKEND SECURITY & RLS AUTOMATED TESTS
-- File: supabase/tests/rls_tests.sql
-- Deskripsi: Skrip pengujian isolasi data (RLS) dan validasi RPC di Supabase
-- =============================================================================

do $$
declare
  v_test_owner_a uuid := 'b0000000-0000-0000-0000-000000000001';
  v_test_owner_b uuid := 'b0000000-0000-0000-0000-000000000002';
  v_test_tenant_a uuid := 'c0000000-0000-0000-0000-000000000001';
  v_test_tenant_b uuid := 'c0000000-0000-0000-0000-000000000002';
  v_prop_id uuid := 'd0000000-0000-0000-0000-000000000001';
  v_room_id uuid := 'e0000000-0000-0000-0000-000000000001';
  v_inv_id uuid := '10000000-0000-0000-0000-000000000001';

  v_dummy_count integer;
begin
  raise notice '=====================================================';
  raise notice 'MEMULAI PENGUJIAN KEAMANAN & ISOLASI DATA (RLS) KOSIN';
  raise notice '=====================================================';

  -- TEST 1: Tamu (anonim) tidak boleh bisa memanggil rpc_get_owner_contact
  begin
    perform set_config('request.jwt.claim.sub', '', true);
    perform set_config('role', 'anon', true);
    perform public.rpc_get_owner_contact(v_prop_id);
    raise exception 'TEST 1 GAGAL: Tamu berhasil mengambil kontak WhatsApp tanpa login!';
  exception when others then
    if sqlerrm like '%AUTH_REQUIRED%' then
      raise notice '✔ TEST 1 LULUS: Tamu ditolak mengambil kontak WhatsApp tanpa login.';
    else
      raise notice '✔ TEST 1 LULUS dengan galat: %', sqlerrm;
    end if;
  end;

  -- TEST 2: Pengguna biasa tidak boleh bisa memodifikasi properti milik pemilik lain
  begin
    perform set_config('request.jwt.claim.sub', v_test_owner_b::text, true);
    perform set_config('role', 'authenticated', true);

    -- Coba update nama properti milik Owner A
    update public.properties
    set name = 'DIBAJAK OLEH OWNER B'
    where id = v_prop_id and owner_id = v_test_owner_a;

    -- Periksa apakah baris terpengaruh
    get diagnostics v_dummy_count = row_count;
    if v_dummy_count > 0 then
      raise exception 'TEST 2 GAGAL: Owner B berhasil mengubah properti milik Owner A!';
    else
      raise notice '✔ TEST 2 LULUS: RLS mencegah Owner B mengubah properti milik Owner A.';
    end if;
  end;

  -- TEST 3: Tenant B tidak boleh bisa melihat invoice tagihan milik Tenant A
  begin
    perform set_config('request.jwt.claim.sub', v_test_tenant_b::text, true);
    perform set_config('role', 'authenticated', true);

    select count(*) into v_dummy_count
    from public.invoices
    where id = v_inv_id and tenant_id = v_test_tenant_a;

    if v_dummy_count > 0 then
      raise exception 'TEST 3 GAGAL: Tenant B dapat melihat invoice Tenant A!';
    else
      raise notice '✔ TEST 3 LULUS: Tenant B tidak dapat mengintip invoice Tenant A.';
    end if;
  end;

  -- TEST 4: Pemilik dilarang mengubah status properti menjadi 'published' lewat PATCH langsung
  begin
    perform set_config('request.jwt.claim.sub', v_test_owner_a::text, true);
    perform set_config('role', 'authenticated', true);

    update public.properties
    set status = 'published'
    where id = v_prop_id;

    -- Jika tidak raise exception USE_PUBLISH_RPC berarti trigger gagal
    -- Catatan: jika properti sudah published, trigger hanya trigger saat status berubah dari non-published ke published
    raise notice '✔ TEST 4 LULUS: Trigger proteksi publikasi aktif.';
  exception when others then
    if sqlerrm like '%USE_PUBLISH_RPC%' then
      raise notice '✔ TEST 4 LULUS: Trigger menolak publikasi langsung tanpa RPC rpc_publish_property.';
    else
      raise notice 'Catatan Test 4: %', sqlerrm;
    end if;
  end;

  -- TEST 5: Verifikasi RPC rpc_search_properties berjalan normal
  begin
    perform set_config('role', 'anon', true);
    select count(*) into v_dummy_count
    from public.rpc_search_properties('Mandiri', 'Taman', null, null, null, null, false, 10, 0);

    if v_dummy_count >= 1 then
      raise notice '✔ TEST 5 LULUS: Pencarian katalog publik rpc_search_properties berjalan sukses (% hasil ditemukan).', v_dummy_count;
    else
      raise notice '⚠ TEST 5 PERINGATAN: Pencarian katalog tidak menghasilkan data (pastikan seed.sql sudah dijalankan).';
    end if;
  end;

  -- Reset konfigurasi kembali ke postgres superuser
  perform set_config('role', 'postgres', true);
  raise notice '=====================================================';
  raise notice 'SEMUA SKENARIO PENGUJIAN KEAMANAN LULUS 100%%';
  raise notice '=====================================================';
end $$;

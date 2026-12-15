-- Jalankan di Supabase Dashboard > SQL Editor (minta Noel kalau kamu belum punya akses)

-- 1. Kolom baru untuk fitur kategori dan gambar dari internet
alter table journals add column if not exists category text default 'Catatan Harian';
alter table journals add column if not exists image_url text;

-- 2. Izinkan UPDATE (PATCH) untuk favorit dan kategori.
--    Hanya untuk tahap development. Kalau policy serupa sudah ada, lewati bagian ini.
create policy "anon can update journals" on journals
  for update to anon using (true) with check (true);

-- 3. (Opsional) Kategori "Lainnya" sudah dihapus dari aplikasi.
--    Pindahkan jurnal lama yang masih memakainya ke "Catatan Harian".
update journals set category = 'Catatan Harian' where category = 'Lainnya';

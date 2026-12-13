-- Jalankan di Supabase Dashboard > SQL Editor (sekali saja)

-- 1. Bucket publik untuk foto jurnal (maks 5 MB, hanya gambar)
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('journal-images', 'journal-images', true, 5242880,
        array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do nothing;

-- 2. Izinkan aplikasi (anon) mengunggah dan membaca foto di bucket itu
drop policy if exists "anon upload journal images" on storage.objects;
create policy "anon upload journal images" on storage.objects
  for insert to anon with check (bucket_id = 'journal-images');

drop policy if exists "anon read journal images" on storage.objects;
create policy "anon read journal images" on storage.objects
  for select to anon using (bucket_id = 'journal-images');

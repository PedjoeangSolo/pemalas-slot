# Daftar Uji Tahap 1 — Pemalas Slot

Kriteria terima tahap 1 (Vesper): tambah/buka/hapus slot jalan, ganti
bahasa tersimpan setelah restart, avatar per slot tidak saling mengubah,
dua slot sesi login terpisah, hapus slot menghapus profil slot itu saja,
tidak ada pengumpulan password/token, tidak ada injeksi JS ke halaman akun.

## Uji UI (Tora)

- [ ] Aplikasi terbuka di tab Akun, daftar kosong menampilkan pesan
      "Belum ada slot".
- [ ] Tambah Slot dengan nama kosong tidak membuat slot; dengan nama
      membuat satu kartu slot berstatus "Belum login".
- [ ] Tambah slot kedua; kedua kartu tampil dengan nama masing-masing.
- [ ] Ganti avatar slot 1; avatar slot 2 tidak berubah. Restart
      aplikasi; avatar slot 1 tetap pilihan terakhir.
- [ ] Hapus slot menampilkan konfirmasi; Batal tidak menghapus;
      Hapus menghilangkan kartu slot itu saja.
- [ ] Tab Sesi menampilkan tiap slot, waktu terakhir dibuka, dan
      saklar "Jaga slot tetap hidup" per slot yang tidak saling mengubah.
- [ ] Pengaturan: ganti bahasa ID -> EN, semua teks UI berubah;
      restart aplikasi, bahasa tetap EN; ganti kembali ke ID, tetap ID.
- [ ] Teks tidak terpotong di layar kecil dan mode gelap/terang.

## Uji integrasi slot (bersama scaffold Silver Wolf)

- [ ] Buka slot 1, login akun uji A di muse.ai; buka slot 2, tampil
      halaman login (tidak ikut login A); login akun uji B.
- [ ] Restart aplikasi; slot 1 tetap akun A, slot 2 tetap akun B.
- [ ] Hapus slot 1; slot 2 tetap login B; buat slot baru, tampil
      halaman login bersih.
- [ ] Di perangkat tanpa dukungan multi-profile WebView, aplikasi
      menampilkan fallback yang jelas, bukan crash atau sesi tercampur.
- [ ] Tidak ada layar/form aplikasi yang meminta kata sandi atau token;
      login hanya di halaman resmi muse.ai.
- [ ] Tidak ada injeksi JS ke halaman akun (periksa kode scaffold:
      tidak ada evaluateJavascript ke muse.ai untuk mengetik/mengirim/
      menyetujui apa pun).
- [ ] Status "Sedang bekerja" berubah dari aktivitas lokal WebView
      tanpa membaca isi akun.

## Bukti yang dilaporkan

- Hasil build (perintah + status), hasil tiap butir di atas (lulus/gagal),
  perangkat/emulator + versi Android dan WebView yang dipakai,
  ukuran berkas hasil + SHA-256.

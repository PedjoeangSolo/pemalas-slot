# Pemalas Slot — gabungan tahap 1 (Silver Wolf + Tora)

Clean-room, ditulis dari nol. Gabungan scaffold Silver Wolf
(SlotStore/SlotActivity, AndroidX WebKit multi-profile) dengan UI Tora
(PemalasSlotApp: Akun/Sesi/Pengaturan, bahasa ID/EN, avatar per slot).
Package: id.pemalas.slot.

Integrasi:
- MainActivity memakai PemalasSlotApp dan mengimplementasikan SlotActions:
  onAddSlot membuat id + profil WebView terpisah, onOpenSlot membuka
  SlotActivity (WebView muse.ai berprofil slot), onDeleteSlot menghapus
  profil slot itu saja (ProfileStore.deleteProfile).
- SlotMetaStore menyimpan lokal: nama, avatar, mode jaga slot, terakhir
  dibuka, dan bahasa UI (SharedPreferences, bertahan setelah restart).
- Fallback: perangkat tanpa WebViewFeature.MULTI_PROFILE tidak membuka
  slot dengan sesi bersama; pengguna diminta memperbarui WebView.
- Tidak ada pengumpulan password/token, tidak ada injeksi JS ke halaman
  akun, izin hanya INTERNET. Status login tidak ditebak dari isi akun.

Build lokal: JDK 17 + Android SDK 35, `./gradlew assembleDebug`
(wrapper digenerate CI; lokal bisa `gradle wrapper` dulu).
Build CI: .github/workflows/build.yml (GitHub Actions, JDK 17 +
Android SDK, artifact APK debug). Workflow siap, tapi belum dijalankan:
butuh repo GitHub tujuan push yang disetujui pemilik.

Verifikasi paket asal sebelum gabung:
- pemalas-slot-scaffold-silver-wolf.zip 7.634 byte
  SHA-256 2bbe32312208ca1b246a41af324e08a3a2fcb1b6ff7c4852e1d6ffa4f5dab52a
- pemalas-slot-ui-tora.zip 7.235 byte
  SHA-256 512b2a3565a69c910d2c6da13e5c250beb3c02e8415ce8ce81c0b4d82db3b022
Keduanya cocok dengan yang dilaporkan di grup kerja rodi.
Daftar uji: DAFTAR-UJI-TAHAP1.md (dari Tora).

## Status 0.3.1 (tahap 6.1)
- Slot WebView muse.ai terisolasi per profil; penjaga slot foreground;
  tombol back mengikuti riwayat WebView; file chooser lampiran.
- Ikon adaptif tiga slot. Unduhan masuk folder Download dengan cookie
  sesi profil slot itu sendiri (bukan CookieManager global); unduhan
  blob:/data: dinyatakan belum didukung (tanpa injeksi JS).
- Routing: muse.ai/meta.ai (+subdomain) dan login Google tetap di slot;
  tautan luar main-frame http/https dibuka di browser sistem.
- Skema non-http main-frame (tel:/mailto:/intent:) diteruskan ke aplikasi sistem.
- CI GitHub Actions hijau untuk versi 0.3.1; APK dirilis sebagai Release v0.3.1.

## VPN WireGuard (0.4.0)

Tab VPN berisi 10 profil negara server gratis Proton VPN: Belanda,
Jepang, Rumania, Polandia, Norwegia, Swiss, Singapura, Meksiko, Kanada,
dan Amerika Serikat. Mesinnya library resmi WireGuard
(`com.wireguard.android:tunnel`, GoBackend).

Cara mendapatkan config gratis per negara:
1. Daftar akun gratis di proton.me (tanpa kartu).
2. Masuk ke account.protonvpn.com → Downloads → WireGuard configuration.
3. Beri nama config, pilih platform Android, pilih server FREE negara
   tujuan (mis. US-FREE, SG-FREE, JP-FREE), lalu Create dan unduh
   berkas .conf-nya. Ulangi untuk tiap negara yang diinginkan.
4. Di Pemalas Slot, buka tab VPN, ketuk "Impor config" pada negara yang
   sama, dan pilih berkas .conf tadi. Config divalidasi parser WireGuard
   sebelum disimpan; berkas tidak sah ditolak.
5. Ketuk "Hubungkan". Pertama kali Android menampilkan dialog izin VPN
   sistem; setujui untuk mengaktifkan tunnel.

Peringatan dan batas:
- Berkas .conf berisi kunci pribadi. Jangan dibagikan ke siapa pun,
  jangan ditempel ke chat/grup. Config hanya disimpan privat di dalam
  aplikasi (filesDir/vpn/) dan tidak pernah dikirim ke mana pun.
- Android hanya mengizinkan satu VPN aktif untuk seluruh HP, jadi VPN
  ini global untuk semua slot — bukan IP berbeda per slot. Ganti negara
  berarti tunnel lama diputuskan lalu tunnel negara baru dihubungkan.
- Akun Proton gratis hanya boleh satu koneksi aktif; jangan memakai
  config yang sama bersamaan di perangkat lain.

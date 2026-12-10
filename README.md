# Noble Launcher v2.1.0

Launcher Android bergaya iPhone / iOS. Pengembang: **azribanyakyapping**
TikTok: @realajriinii · Telegram: @nobledevelopment

## Fitur
- Layar utama iOS: ikon squircle (semua app otomatis diubah), dock kaca, widget jam & baterai, titik halaman
- Dynamic Island (overlay): notifikasi, musik, charger; geser pil ke bawah = Control Center
- Control Center: Wi-Fi, Bluetooth, pesawat, data, rotasi, Jangan Ganggu, senter, lokasi, kecerahan, volume, pemutar musik, kalkulator, timer, kamera, setelan
- Layar kunci iOS (aktifkan di Setelan Noble)
- Pusat notifikasi (geser turun dari kiri atas), Spotlight (geser turun di layar utama), Pustaka App
- Menu tekan-lama ikon: dock, sembunyikan, info app, hapus
- Halaman Tentang (versi, pengembang, sosmed)

## Baru di 1.1.0
- Geser dari atas layar (kanan = Control Center, kiri = Notifikasi) menggantikan panel bawaan HP
- Layar kunci lebih mirip iOS, Setelan & Tentang gaya iOS Settings, logo baru

## Baru di 1.2.0
- Ikon app bawaan (Telepon, Pesan, Kamera, Kalkulator, Jam, Kalender, Foto, dll) digambar ulang persis iOS, sudut lebih bulat
- Cadangan Aksesibilitas: panel bawaan HP otomatis diganti Control Center iOS

## Baru di 1.3.0
- Ikon lebih bulat, CC +8 tile, musik+lirik di layar kunci, Dynamic Island banyak gaya

## Build
Push ke GitHub -> Actions -> artifact `NobleLauncher-APK`.

## Setelah dipasang
Buka app -> Setelan -> aktifkan semua izin (Launcher utama, Tampil di atas app, Akses notifikasi, dst).

## v1.4.0
- Setelan "Bentuk & ukuran ikon": 7 bentuk, kebulatan sudut, ukuran, zoom isi, warna (hitam putih/sepia/gelap/cerah), kilau, garis tepi, animasi tekan, ukuran dock, jarak baris, 3-6 kolom, nama ikon (ukuran/warna/tebal), pratinjau langsung, tombol reset.

## v2.0.0
- Liquid glass: blur latar asli (wallpaper di Home/Layar Kunci, tangkapan layar di Control Center lewat Aksesibilitas, Android 11+), kilau tepi specular.
- Badge notifikasi di ikon, Pustaka App berkategori, saklar iOS, foto wallpaper dari galeri.

## v2.1.0 - Efek kedalaman (depth effect)
- Jam layar kunci baru bergaya kaca: angka tinggi dan ramping, tepi terang, isi dari wallpaper buram. Tebal, tinggi, dan kebeningan bisa diatur.
- Efek kedalaman: jam tampak berada DI BELAKANG objek wallpaper (gunung, orang, bangunan). Tiga cara memotong objek: AI Google (ML Kit), langit/cakrawala (tanpa AI), atau PNG potongan sendiri.
- Foto wallpaper khusus layar kunci, widget baterai kaca (cincin persen + nama HP), penghitung notifikasi di tengah tombol senter/kamera.
- Gaya jam bisa dikembalikan ke Klasik di Setelan -> Efek kedalaman.

## v2.2.0
- Control Center ditata ulang ala Hiosly: pil lebar (putih saat nyala), tombol bulat, slider terang dan volume bentuk kapsul, kotak Sedang Diputar, tombol + dan daya di atas.
- Home: widget kaca persegi Baterai dan Kalender (bulan ini, hari ini dilingkari merah) dengan nama di bawahnya.
- Efek kedalaman: ada keterangan Status di Setelan yang menjelaskan kenapa efek belum jalan, AI Google punya batas waktu 15 detik lalu pindah ke cara langit.

## v2.2.1
- Home: wallpaper foto sekarang dicampur versi blurnya (gaya Hiosly), kekuatannya diatur di Setelan -> Tampilan -> Blur wallpaper Home.
- Kalau wallpaper sistem live/diproteksi (tidak bisa dibaca), Noble menawarkan pilih foto sekali saja. Tanpa foto, efek kaca dan efek kedalaman tidak bisa jalan.
- Kaca cadangan (saat tidak ada blur) dibuat lebih pekat supaya tidak tembus ke wallpaper ramai.

## v2.2.2
- Semua ikon jadi gaya iOS: Play Store -> App Store, Kontak, File, Perekam suara, Video, Tips, Radio, Kompas, Pengingat (dikenali lewat nama paket + label).
- Bentuk ikon default sekarang squircle iOS.

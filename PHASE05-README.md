# Phase 05 — Multi Voice Studio

Update dari Phase 04. Gunakan ZIP patch untuk menimpa file pada folder proyek lama (yang berisi gradlew.bat), bukan folder app saja. Backup terlebih dahulu. local.properties, pengaturan Java, riwayat dan API key tidak disertakan di patch. applicationId sama, versionCode 5. Install APK sebagai update jika tanda tangan sama; jangan uninstall aplikasi lama karena data lokal akan hilang.

Build di terminal proyek lama (JDK 17 dan SDK Android yang sudah berfungsi):

    .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug

Voice Studio: API Key tersimpan per provider; pilih Edit pada karakter, pilih provider, masukkan ID, Simpan & Tes, nyalakan saklar. Tambah hingga 20 slot Custom Voice. Pilih Acak (tanpa pengulangan berturut-turut jika >1 suara) atau Berurutan (urutan katalog). Satu pengumuman per pembayaran, tidak tumpang tindih. Tes rotasi tidak mengubah posisi rotasi pembayaran asli. Suara yang tidak dikonfigurasi tetap bisa memakai fallback Android. Data Voice ID dan API key Phase 04 tetap dibaca; karakter aktif lama menjadi pilihan awal. Pengaturan nama suara hanya mengubah label, bukan teks pengumuman. Tidak ada cloning langsung dalam aplikasi.

Verifikasi lingkungan ini: kompilasi Kotlin Core dan VoiceRotation, uji rotasi berurutan, 1000 pilihan acak, kasus pool kosong/tunggal/karakter hilang, 20 slot custom: PASS. Build Android dan uji API/perangkat belum dijalankan di lingkungan ini; lakukan di laptop.

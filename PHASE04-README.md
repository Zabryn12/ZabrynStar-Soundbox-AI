# Phase 04 — Custom Voice, draft integrasi

Build belum berhasil: lingkungan ChatGPT tidak memiliki Android SDK dan unduhan Gradle gagal. API provider dan playback perangkat belum diuji. Jangan gunakan sebagai satu-satunya konfirmasi pembayaran.

## Build Windows
Ekstrak ZIP. Buka folder zabrynstar-soundbox-ai di Android Studio; instal SDK 35 dan JDK 17, sync Gradle. Jalankan `gradlew.bat :app:testDebugUnitTest :app:assembleDebug` dari Command Prompt. APK: app/build/outputs/apk/debug/app-debug.apk. Update aplikasi lama memerlukan signing key yang sama; jangan uninstall sebelum mempertimbangkan data transaksi lokal.

## Tes
Menu Karakter: pilih provider, masukkan API key sendiri, Simpan key, lalu pilih provider pada kartu karakter, masukkan Voice ID/reference ID yang diizinkan, Simpan Voice ID, tekan Tes Suara. Periksa status apakah audio AI berhasil atau fallback. Android adalah default. Voice ID lama tidak dipakai otomatis karena provider dan izin belum dipastikan. Voice cloning dilakukan di layanan provider, belum tersedia di aplikasi. Uji offline, transaksi beruntun, cache, Bluetooth, layar mati dan transaksi GoPay Merchant sebelum dipakai produksi. Simulator berbunyi dengan awalan Simulasi. Cloud menerima teks pengumuman termasuk nominal, tanpa notifikasi mentah. Cache 100 file maksimal, belum ada batas kredit harian atau kontrol parameter/volume manual. Karakter lama dipertahankan; tambah Si Aa Sunda, ZabrynStar Host dan Custom Voice. Belum ada suara karakter bawaan baru, perlu ID masing-masing.

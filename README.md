# ZabrynStar Soundbox AI — Phase 03

Aplikasi Android (Kotlin + Jetpack Compose) yang membaca notifikasi pembayaran
**GoPay Merchant** (`com.gojek.gopaymerchant`) dan mengumumkan nominalnya dengan
suara TTS Bahasa Indonesia, tanpa perangkat soundbox tambahan dan tanpa root.

Merchant: **ZabrynStar** • Outlet pada notifikasi: **ZabrynStore.id, BLKMB**

## Format notifikasi yang didukung (terverifikasi dari HP pemilik)

- Judul: `Pembayaran QRIS statis diterima`
- Isi: `Rp {nominal} di ZabrynStore.id, BLKMB.`

Parser hanya menerima package GoPay Merchant, mengabaikan notifikasi ringkasan
grup, menolak promo/cashback/refund/pencairan/settlement/gagal/batal/tagihan,
dan anti-duplikat persisten (kunci notifikasi + waktu + nominal + judul + isi).
Dua pembayaran terpisah dengan nominal sama tetap dihitung dua kali.

## Tier nominal (batas QRIS toko Rp500.000)

| Tier | Nominal | Gaya |
|---|---|---|
| 1 | Rp1.000–20.000 | Ngeledek |
| 2 | Rp20.001–50.000 | Santai |
| 3 | Rp50.001–100.000 | Semangat + Pujian |
| 4 | Rp100.001–250.000 | Puji Bos |
| 5 | Rp250.001–400.000 | Jackpot |
| 6 | Rp400.001–500.000 | Sultan VIP |

Nominal di bawah Rp1.000 masuk Tier 1. Nominal di atas Rp500.000 tetap
diumumkan sebagai Tier 6 dan ditandai "DI ATAS BATAS TOKO" di riwayat
(tidak dipotong diam-diam).

## Cara build

Butuh JDK 17 dan Android SDK (platform 35, build-tools 35).

```bash
export JAVA_HOME=/path/ke/jdk17
export ANDROID_HOME=/path/ke/android-sdk
./gradlew testDebugUnitTest assembleDebug
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`

## Cara instal & aktivasi di HP

1. Salin APK ke HP, buka, izinkan instal dari sumber ini bila diminta.
2. Buka aplikasi **ZabrynStar Soundbox AI**.
3. Di Dashboard, tekan **Aktifkan Akses Notifikasi**, lalu aktifkan
   "ZabrynStar Soundbox - Pembaca Notifikasi GoPay Merchant".
4. Tekan **Pengaturan Baterai** dan matikan optimasi baterai untuk aplikasi
   ini (pilih "Tidak dibatasi"/"Jangan optimalkan"), supaya tidak dimatikan
   sistem saat layar mati/background. Langkah persisnya beda-beda tiap merek HP.
5. Pastikan notifikasi aplikasi GoPay Merchant aktif.
6. Tes dulu lewat tab **Simulator**, lalu tes pembayaran QRIS asli nominal kecil.

## Keamanan

- Aplikasi tidak pernah meminta PIN, OTP, atau password GoPay.
- Tidak ada API key di dalam aplikasi. Jangan pernah mengirim API key lewat chat.
- Riwayat transaksi tersimpan lokal di HP, tidak dikirim ke cloud.
- Transaksi simulasi ditandai SIMULASI dan tidak masuk total asli.
- Notifikasi pembayaran adalah pemicu suara, **bukan bukti final dana
  settlement**. Selalu cocokkan nominal dengan aplikasi GoPay Merchant.

## Suara & Phase 04

Phase 03 memakai TTS bawaan Android (Bahasa Indonesia) dengan antrean, jadi
pembayaran bersamaan dibacakan bergantian. Karakter spesial (Presiden, Artis
Viral) adalah gaya/parodi generik, bukan meniru orang asli tertentu.

API ElevenLabs dengan suara **ZabrynStar Host** sudah terverifikasi bekerja
di luar aplikasi (tes suara berhasil). Suara karakter **ZabrynStar Presiden**
juga sudah dibuat manual oleh pemilik dan terverifikasi lewat API, Voice ID
`C6dwsqRwssNY5c68AJcD` (Voice ID bukan rahasia; API key tetap tidak ada di aplikasi).
Fish Audio juga sudah terhubung dan teruji: suara library generik Bahasa
Indonesia **Host Muda Ceria** (`reference_id`
`a98b2dcb9a36460b8d1b617eff5bfcee`, model `s2.1-pro`) berhasil lewat API untuk
karakter Artis Viral (disetujui pemilik). Suara Fish Audio untuk karakter
Si Oren juga sudah dipilih pemilik dari alternatif yang lebih jelas,
`reference_id` `c638f308a7bb4e4fb6bb69bc69089d1a` (model `s2.1-pro`).
Hindari suara library Fish Audio yang meniru orang asli
bernama tertentu; pakai suara generik atau suara dengan izin pemiliknya.
Di layar Karakter, pemilik bisa mengisi/mengganti **Custom Voice ID /
reference_id** untuk tiap karakter; isian tersimpan lokal di HP dan
mengalahkan preset bawaan. Kosongkan/reset untuk kembali ke preset generik
(Presiden ElevenLabs, Artis Viral Fish Audio, Si Oren Fish Audio). Phase 04 akan menambah: API key yang
dimasukkan sendiri oleh pemilik dan tersimpan terenkripsi di HP, cache audio
permanen, mode Online/Offline/Hybrid, dan paket kalimat netizen yang
ter-update harian. Preset setting ElevenLabs per karakter sudah ada di layar
Karakter; idealnya tiap karakter punya Voice Design voice ID sendiri, karena
setting saja mengubah ekspresi/kecepatan, bukan identitas umur/gender suara.

## Batasan jujur Phase 03

- Belum dites dengan notifikasi GoPay Merchant asli di HP pemilik; parser
  dibuat dari format terverifikasi dan lulus unit test, tetapi bukti final
  adalah tes pembayaran asli nominal kecil.
- Layar mati/background bergantung pada kebijakan baterai merek HP; aplikasi
  ini belum memakai foreground service. Matikan optimasi baterai seperti di atas.
- Speaker Bluetooth mengikuti output audio Android; belum dites khusus.
- QRIS dinamis belum terverifikasi format notifikasinya; yang didukung adalah
  template QRIS statis di atas (judul mengandung "Pembayaran QRIS" + "diterima").

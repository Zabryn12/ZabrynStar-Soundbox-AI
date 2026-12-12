Phase 09 — offline license foundation. No issuer key included. Developer builds without public key retain all cloud functionality. Commercial build: generate your own key once, keep private key outside project, never send to customer; build after public DER exists. Activation is device-bound and signed; expiration uses local clock, not server. Offline license cannot revoke remotely, resist root/clock manipulation, or enforce subscription billing. Local payment announcements and history remain functional on expiry. Android ID may change after factory reset or signing-key change. Reissue manually when needed.

PowerShell from project root:
python -m pip install cryptography
python owner-tools/license.py --key "$env:USERPROFILE\ZabrynStar-private\issuer.pem" init --public app/src/main/assets/license-public.der
Build APK as usual. On customer device, Pengaturan > Lisensi pelanggan > Salin kode perangkat.
python owner-tools/license.py --key "$env:USERPROFILE\ZabrynStar-private\issuer.pem" issue --device KODE_PERANGKAT --days 30
Copy generated token into activation field. Keep same issuer key and public key across updates. Never regenerate casually. Back up private key securely; file itself is unencrypted. Do not distribute owner-tools or source to customers. No Android build/device tests in this environment.

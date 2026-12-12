# Phase 09 + 10 — Basic & Premium

Two plans only: BASIC (Rp15,000 / 30 days, Android TTS), PREMIUM (Rp35,000 / 30 days, cloud TTS including multiple voices/keys; API costs separate). The Android app retains local announcements and history even without a valid paid license; only cloud playback is gated. This is a deliberate safety fallback, not enforcement of Basic payment. No automated billing, payment verification, telemetry or remote API key management. Existing ZSB1 tokens require reissue. Development mode (no public key and no server asset) allows cloud features as before; NEVER distribute that build as a commercial license-controlled app. Private key must not be in Android project or APK. Online lease uses local clock and max 24 hours, so disabling or downgrading can take up to 24 hours to take effect; clock manipulation/root/repackaging are not prevented. No sensitive QRIS data sent to server, only hashed device identifier. Server's public lease endpoint returns device-bound signed tokens, not account or customer names. Add rate limiting / Cloudflare Access or equivalent for owner dashboard before real launch (Access must exclude /api/lease); token auth is implemented but not a full user/session system.

## Setup on Windows (owner only)
Prerequisites: JDK 17, Android SDK 35, Node.js, Python, Cloudflare account. Run from project root. Keep same private/public key and APK signing identity across releases.

```powershell
python -m pip install cryptography
python owner-tools/license.py --key "$env:USERPROFILE\ZabrynStar-private\issuer.pem" init --public app/src/main/assets/license-public.der
```

If you already generated a Phase 09 key, reuse it and its public DER instead; do not run init again. Private PEM is unencrypted on disk; restrict access and back up securely.

```powershell
cd owner-dashboard
npx wrangler login
npx wrangler d1 create zabrynstar-license
```
Copy returned database_id into wrangler.toml. Then:

```powershell
npx wrangler d1 execute zabrynstar-license --remote --file=./schema.sql
npx wrangler secret put ADMIN_TOKEN
```
Enter your own high-entropy random secret, minimum 32 characters, stored in a password manager. Do not share it or send it to ChatGPT.

```powershell
Get-Content "$env:USERPROFILE\ZabrynStar-private\issuer.pem" -Raw | npx wrangler secret put ISSUER_PRIVATE_KEY
npx wrangler deploy
```

Copy actual HTTPS worker URL from deployment output. Open it in browser for owner dashboard. Then from project root configure Android asset (replace URL with actual address):

```powershell
cd ..
Set-Content app/src/main/assets/license-server.txt -Value 'https://YOUR-ACTUAL-WORKER.workers.dev' -Encoding ASCII
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$sdk = $env:ANDROID_HOME.Replace('\','/')
Set-Content .\local.properties -Value "sdk.dir=$sdk" -Encoding ASCII
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Before distributing inspect APK assets for public DER and actual server URL, verify both plans on test phone, and use a protected release signing key for production. Update with same signing identity to preserve app data; changing signing identity requires a migration/reinstall. APK not built here.

## Customer workflow
App > Pengaturan > Lisensi pelanggan > Salin kode perangkat. Owner dashboard: enter store name, code, BASIC/PREMIUM and days, save. Customer taps Sinkronkan lisensi. App also refreshes every 15 minutes while open and opportunistically on announcement, without blocking payment speech. Extend via existing customer row. Save extends remaining days and changes plan for full remaining period; no prorating. Disable stops future leases. The dashboard lists up to 1000 customers. If expired or network failure persists beyond local lease, Android speech still works. Displayed app expiry is lease expiry, not subscription end date; dashboard shows subscription end date. Offline alternative: omit server asset and issue signed token with `owner-tools/license.py ... issue --device ... --days 30 --plan PREMIUM` (or BASIC). Offline codes are intentionally not accepted in online mode.

## Tests
`node owner-dashboard/test.mjs` passes auth, invalid plan, missing customer, Basic, RSA signature, renewal, Premium, lease cap, disable using mock D1; SQL upsert tested on local SQLite. Not deployed to Cloudflare, not built/tested on Android; real device behavior and commercial security audit outstanding. Prior PHASE09 instructions are superseded by this file.

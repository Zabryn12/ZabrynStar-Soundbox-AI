# Phase 11 / 1.1 — Owner & Merchant editions

Two Android flavors. Owner keeps original package `id.zabrynstar.soundbox` (update signed with same debug/release key preserves local data). Merchant is `id.zabrynstar.soundbox.merchant`, separate app/data, fresh device license; never distribute Owner. Owner bypasses customer license by design; Merchant cloud requires valid signed Premium license even in an unconfigured debug build. Local Android notification fallback remains available without license, so Basic fee enforcement is not implemented. No server deployment or production security audit.

Six default preset names from approved switches: TUAN BESAR, Vintage, Si Spongebob, Naruto, Sasule, Kakashi. The screenshots do not contain actual Voice IDs; preset JSON starts empty, so fresh installations cannot synthesize these voices until IDs are set. Owner preserves existing voice labels, IDs, keys, active selections and custom slots; inactive legacy built-ins are hidden unless they match a preset label. New installations start with one active preset, can activate more and add up to 20 custom slots. Merchant may edit presets and add its own slots. Use only voices/character names that you have rights to commercially distribute; switch state alone does not prove that. Do not distribute third-party character names or voices without relevant rights.

Owner > Pengaturan > Kalimat custom & tes bebas: save one intro per line (actual amount always appended), test a simulated amount or preview arbitrary text with a spoken test prefix, copy preset JSON (provider and Voice ID only, not API key). Paste JSON to PC file `app/src/merchant/assets/voice-presets.json` after verifying rights and entries. Customer supplies its own API key. JSON is bundled in Merchant APK, not confidential, no private keys or API keys allowed. Customer changes remain local. Owner phrase settings remain local and are not sent to customers. The web owner dashboard from Phase 10 is retained and must be deployed separately; owner Android is not a remote dashboard client.

Windows from this project root, JDK 17 and SDK 35 configured:
```
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$sdk = $env:ANDROID_HOME.Replace('\','/')
Set-Content .\local.properties -Value "sdk.dir=$sdk" -Encoding ASCII
.\gradlew.bat :app:testOwnerDebugUnitTest :app:assembleOwnerDebug
explorer .\app\build\outputs\apk\owner\debug
```
Merchant after Phase 10 server/public key setup and preset JSON:
```
.\gradlew.bat :app:testMerchantDebugUnitTest :app:assembleMerchantDebug
explorer .\app\build\outputs\apk\merchant\debug
```
Use same signing key as existing Owner app. Do not grant notification access to both editions simultaneously on one phone; separate listeners can each announce a payment. Merchant test installation has new identity and requires a new license. Do not sell debug APKs. Review provider rights and licensing enforcement, test both editions on real Android and deploy backend before launch. Build not performed here.

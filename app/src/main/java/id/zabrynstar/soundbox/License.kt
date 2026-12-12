package id.zabrynstar.soundbox

import android.content.Context
import android.provider.Settings
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

internal data class LicenseGrant(val plan: String, val end: Long)
internal object LicenseVerifier {
    fun grant(token: String, device: String, publicKey: ByteArray, now: Long, online: Boolean = false): LicenseGrant? = runCatching {
        require(token.length <= 4096)
        val parts = token.trim().split('.')
        require(parts.size == 2)
        val decoder = Base64.getUrlDecoder()
        val payload = decoder.decode(parts[0])
        val sig = decoder.decode(parts[1])
        val key = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(publicKey))
        val verifier = Signature.getInstance("SHA256withRSA")
        verifier.initVerify(key); verifier.update(payload); require(verifier.verify(sig))
        val fields = payload.toString(Charsets.UTF_8).split('|')
        require(fields.size == 4 && fields[0] == (if (online) "ZSB2O" else "ZSB2") && fields[1] == device)
        require(fields[2] in listOf("BASIC", "PREMIUM"))
        val end = fields[3].toLong(); require(end > now)
        LicenseGrant(fields[2], end)
    }.getOrNull()
}
class LicenseStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("license_v9", Context.MODE_PRIVATE)
    private val key = runCatching { app.assets.open("license-public.der").use { it.readBytes() } }.getOrNull()
    private val endpoint = runCatching { app.assets.open("license-server.txt").bufferedReader().use { it.readText().trim().trimEnd('/') } }.getOrDefault("")
    fun online() = endpoint.isNotBlank()
    fun configured() = key != null
    fun device(): String {
        val id = Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID) ?: "unavailable"
        return MessageDigest.getInstance("SHA-256").digest(("zsb1:" + id).toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    private fun grant(): LicenseGrant? = key?.let { LicenseVerifier.grant(prefs.getString("token", "") ?: "", device(), it, System.currentTimeMillis(), online()) }
    fun expiry() = grant()?.end
    fun plan() = grant()?.plan
    fun activate(token: String): Boolean {
        val k = key ?: return false
        if (LicenseVerifier.grant(token, device(), k, System.currentTimeMillis(), online()) == null) return false
        return prefs.edit().putString("token", token.trim()).commit()
    }
    fun cloudAllowed() = BuildConfig.IS_OWNER || (configured() && plan() == "PREMIUM")
    fun refreshAsync(force: Boolean = false, callback: (String) -> Unit = {}) {
        if (!online() || !configured()) { callback("Server atau kunci publik belum dikonfigurasi."); return }
        if (!force && System.currentTimeMillis() - prefs.getLong("last_attempt", 0) < 900000) return
        if (!busy.compareAndSet(false, true)) { callback("Sinkronisasi sedang berjalan."); return }
        prefs.edit().putLong("last_attempt", System.currentTimeMillis()).apply()
        executor.execute {
            var message = "Sinkronisasi gagal; lisensi tersimpan tetap berlaku sampai kedaluwarsa."
            try {
                val url = URL("$endpoint/api/lease")
                require(url.protocol == "https")
                val c = url.openConnection() as HttpsURLConnection
                try {
                    c.instanceFollowRedirects = false; c.connectTimeout = 5000; c.readTimeout = 5000
                    c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json")
                    c.outputStream.use { it.write(JSONObject().put("device", device()).toString().toByteArray()) }
                    if (c.responseCode == 200) {
                        val token = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getString("token")
                        if (activate(token)) message = "Lisensi berhasil disinkronkan."
                    } else if (c.responseCode == 404 || c.responseCode == 403) {
                        // A signed lease is retained until its short expiry; unsigned responses cannot revoke it.
                        message = "Lisensi tidak tersedia di server; akses AI berakhir saat lease kedaluwarsa."
                    }
                } finally { c.disconnect() }
            } catch (_: Exception) {} finally { busy.set(false); callback(message) }
        }
    }
    companion object { private val executor = Executors.newSingleThreadExecutor(); private val busy = AtomicBoolean(false) }
}

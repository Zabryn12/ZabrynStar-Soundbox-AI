package id.zabrynstar.soundbox

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object PinHash {
    fun valid(pin: String) = pin.length == 6 && pin.all { it in '0'..'9' }
    fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
}

class AdminSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("business_v8", Context.MODE_PRIVATE)
    fun enabled() = prefs.contains("hash")
    fun storeName() = prefs.getString("store_name", "ZabrynStar") ?: "ZabrynStar"
    fun saveStoreName(name: String) = prefs.edit().putString("store_name", name.trim().take(40)).commit()
    fun remainingSeconds() = ((prefs.getLong("locked_until", 0) - System.currentTimeMillis()).coerceAtLeast(0) + 999) / 1000
    @Synchronized fun verify(pin: String): Boolean {
        if (!enabled() || remainingSeconds() > 0) return false
        val ok = runCatching {
            val salt = Base64.decode(prefs.getString("salt", ""), Base64.NO_WRAP)
            val hash = Base64.decode(prefs.getString("hash", ""), Base64.NO_WRAP)
            PinHash.valid(pin) && MessageDigest.isEqual(hash, PinHash.derive(pin, salt))
        }.getOrDefault(false)
        if (ok) return prefs.edit().remove("failures").remove("locked_until").commit()
        val failures = prefs.getInt("failures", 0) + 1
        val edit = prefs.edit().putInt("failures", failures % 5)
        if (failures >= 5) edit.putLong("locked_until", System.currentTimeMillis() + 60000)
        edit.commit()
        return false
    }
    @Synchronized fun changePin(old: String, new: String): Boolean {
        if (!PinHash.valid(new) || (enabled() && !verify(old))) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return prefs.edit().putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", Base64.encodeToString(PinHash.derive(new, salt), Base64.NO_WRAP))
            .remove("failures").remove("locked_until").commit()
    }
    @Synchronized fun disable(old: String): Boolean = enabled() && verify(old) &&
        prefs.edit().remove("hash").remove("salt").remove("failures").remove("locked_until").commit()
}

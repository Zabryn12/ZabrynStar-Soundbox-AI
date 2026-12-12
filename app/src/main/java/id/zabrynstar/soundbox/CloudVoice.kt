package id.zabrynstar.soundbox

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection

class VoiceSettings(private val context: Context) {
    private val prefs = context.getSharedPreferences("voice_phase04", Context.MODE_PRIVATE)
    var provider: String
        get() = prefs.getString("provider", "Android") ?: "Android"
        set(v) { prefs.edit().putString("provider", v).apply() }
    fun providerFor(name: String): String = prefs.getString("provider:$name", null) ?: PresetPack.read(context, name, "provider").takeIf { it in listOf("Android", "ElevenLabs", "Fish Audio") } ?: provider
    fun saveProvider(name: String, value: String) { prefs.edit().putString("provider:$name", value).apply() }
    fun label(name: String): String = prefs.getString("label:$name", name).orEmpty().ifBlank { name }
    fun saveLabel(name: String, value: String) { prefs.edit().putString("label:$name", value.trim().take(40)).apply() }
    fun id(provider: String, name: String) = prefs.getString("id:$provider:$name", null) ?: if (PresetPack.read(context, name, "provider") == provider) PresetPack.read(context, name, "id") else ""
    fun saveId(provider: String, name: String, id: String) { prefs.edit().putString("id:$provider:$name", id.trim()).apply() }
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (ks.getKey("zabryn_voice_v1", null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("zabryn_voice_v1", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()); generateKey()
        }
    }
    private fun keyName(provider: String, slot: Int) = if (slot == 1) "key:$provider" else "key:$provider:$slot"
    fun saveKey(provider: String, value: String, slot: Int = 1) {
        require(slot in 1..10)
        if (value.isBlank()) { prefs.edit().remove(keyName(provider, slot)).apply(); return }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, key())
        val encoded = Base64.encodeToString(cipher.iv + cipher.doFinal(value.trim().toByteArray()), Base64.NO_WRAP)
        prefs.edit().putString(keyName(provider, slot), encoded).apply()
    }
    fun readKey(provider: String, slot: Int = 1): String = runCatching {
        val raw = Base64.decode(prefs.getString(keyName(provider, slot), ""), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw.copyOfRange(0,12)))
        String(cipher.doFinal(raw.copyOfRange(12,raw.size)), Charsets.UTF_8)
    }.getOrDefault("")
    fun configuredSlots(provider: String): List<Int> = (1..10).filter { readKey(provider, it).isNotBlank() }
    fun preferredSlot(name: String, provider: String): Int = prefs.getInt("slot:$provider:$name", 0).coerceIn(0,10)
    fun savePreferredSlot(name: String, provider: String, slot: Int) { prefs.edit().putInt("slot:$provider:$name", slot.coerceIn(0,10)).apply() }
    fun usage(provider: String, slot: Int): Long = prefs.getLong("requests:$provider:$slot", 0)
    fun recordRequest(provider: String, slot: Int) { prefs.edit().putLong("requests:$provider:$slot", usage(provider,slot)+1).apply() }
}

object CloudVoice {
    fun audio(context: Context, text: String, character: VoiceCharacter, selectedProvider: String? = null): File? {
        val settings = VoiceSettings(context)
        val provider = selectedProvider ?: settings.providerFor(character.name)
        if (provider !in listOf("ElevenLabs", "Fish Audio")) return null
        val id = settings.id(provider, character.name)
        require(id.matches(Regex("[A-Za-z0-9_-]{1,128}"))) { "Voice ID belum valid" }
        val body = JSONObject().put("text", text)
        val endpoint = if (provider == "ElevenLabs") {
            body.put("model_id", "eleven_multilingual_v2").put("voice_settings", JSONObject().put("stability", character.stability).put("similarity_boost", character.similarity).put("style", character.style).put("speed", character.speed))
            "https://api.elevenlabs.io/v1/text-to-speech/$id?output_format=mp3_44100_128"
        } else {
            body.put("reference_id", id).put("format", "mp3")
            "https://api.fish.audio/v1/tts"
        }
        val hash = MessageDigest.getInstance("SHA-256").digest("$provider|$id|$body".toByteArray()).joinToString("") { "%02x".format(it) }
        val dir = File(context.cacheDir, "voice_audio").apply { mkdirs() }
        val file = File(dir, "$hash.mp3")
        if (file.exists() && file.length() > 0) { file.setLastModified(System.currentTimeMillis()); return file }
        val slots = KeyPolicy.order(settings.configuredSlots(provider), settings.preferredSlot(character.name, provider))
        require(slots.isNotEmpty()) { "API key belum tersedia" }
        for (slot in slots) {
            val key = settings.readKey(provider, slot)
            if (key.isBlank()) continue
            val conn = URL(endpoint).openConnection() as HttpsURLConnection
            val tmp = File(dir, "$hash.tmp")
            try {
            conn.instanceFollowRedirects = false; conn.connectTimeout = 4000; conn.readTimeout = 7000; conn.requestMethod = "POST"; conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json"); conn.setRequestProperty("Accept", "audio/mpeg")
            if (provider == "ElevenLabs") conn.setRequestProperty("xi-api-key", key) else conn.setRequestProperty("Authorization", "Bearer $key")
            settings.recordRequest(provider, slot)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (KeyPolicy.tryBackup(code)) continue
            require(code in 200..299) { "HTTP $code" }
            conn.inputStream.use { input -> tmp.outputStream().use { output ->
                val buffer = ByteArray(8192); var total = 0
                while (true) { val n = input.read(buffer); if (n < 0) break; total += n; require(total <= 4_000_000); output.write(buffer, 0, n) }
            } }
            require(tmp.length() > 0 && tmp.renameTo(file)) { "Audio kosong atau cache gagal" }
            dir.listFiles()?.filter { it.extension == "mp3" }?.sortedByDescending { it.lastModified() }?.drop(100)?.forEach { it.delete() }
            return file
            } finally { conn.disconnect(); tmp.delete() }
        }
        return null
    }
}

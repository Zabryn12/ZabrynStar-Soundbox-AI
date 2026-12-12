package id.zabrynstar.soundbox

import android.content.Context
import android.content.SharedPreferences

data class Transaction(
    val timestamp: Long,
    val amount: Long,
    val simulation: Boolean,
    val overLimit: Boolean
) {
    val tier: Tier get() = Tier.forAmount(amount)
}

/**
 * Penyimpanan lokal saja (SharedPreferences), tanpa cloud.
 * Transaksi simulasi ditandai dan tidak masuk total transaksi asli.
 */
class Store(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("soundbox", Context.MODE_PRIVATE)

    @Synchronized
    fun transactions(): List<Transaction> {
        val raw = prefs.getString(KEY_TX, "").orEmpty()
        if (raw.isEmpty()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 4) null else Transaction(
                timestamp = p[0].toLongOrNull() ?: return@mapNotNull null,
                amount = p[1].toLongOrNull() ?: return@mapNotNull null,
                simulation = p[2] == "1",
                overLimit = p[3] == "1"
            )
        }.sortedByDescending { it.timestamp }
    }

    @Synchronized
    fun addTransaction(tx: Transaction) {
        val all = (listOf(tx) + transactions()).take(1000)
        val encoded = all.joinToString("\n") {
            "${it.timestamp}|${it.amount}|${if (it.simulation) 1 else 0}|${if (it.overLimit) 1 else 0}"
        }
        prefs.edit().putString(KEY_TX, encoded).apply()
    }

    /** Mengembalikan true bila kunci dedup ini baru (boleh diumumkan & dihitung). */
    @Synchronized
    fun tryAcceptDedup(key: String, now: Long): Boolean {
        val existing = dedupMap()
        if (!Dedup.shouldAccept(existing, key, now)) return false
        val updated = Dedup.prune(existing, now) + (key to now)
        val encoded = updated.entries.joinToString("\n") { "${it.key}|${it.value}" }
        prefs.edit().putString(KEY_DEDUP, encoded).apply()
        return true
    }

    private fun dedupMap(): Map<String, Long> {
        val raw = prefs.getString(KEY_DEDUP, "").orEmpty()
        if (raw.isEmpty()) return emptyMap()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 2) null else p[0] to (p[1].toLongOrNull() ?: return@mapNotNull null)
        }.toMap()
    }

    /** Custom Voice ID / reference_id per karakter, dimasukkan pemilik, tersimpan lokal. */
    fun customVoiceId(characterName: String): String =
        prefs.getString("voice_id_$characterName", "").orEmpty()

    fun setCustomVoiceId(characterName: String, voiceId: String) {
        prefs.edit().putString("voice_id_$characterName", voiceId.trim()).apply()
    }

    var characterName: String
        get() = prefs.getString(KEY_CHARACTER, null) ?: Characters.all[9].name
        set(value) = prefs.edit().putString(KEY_CHARACTER, value).apply()

    fun visibleCharacters(): List<VoiceCharacter> {
        val settings = VoiceSettings(contextApp)
        val saved = prefs.getStringSet("active_voices_v5", null).orEmpty()
        val legacy = if (BuildConfig.IS_OWNER) Characters.all.filter { it.name in saved || settings.label(it.name) in Characters.presetNames } else emptyList()
        val slots = (Characters.all.filter { it.name == "Custom Voice" } + Characters.customSlots).take(customCount)
        val existing = (legacy + slots).distinctBy { it.name }
        val presets = Characters.presets.filter { preset -> existing.none { settings.label(it.name) == preset.name } }
        return (presets + existing).distinctBy { it.name }
    }
    private val contextApp = context.applicationContext
    var activeNames: Set<String>
        get() = (prefs.getStringSet("active_voices_v5", null)?.toSet() ?: setOf(Characters.presetNames.first()))
            .intersect(visibleCharacters().map { it.name }.toSet()).ifEmpty { setOf(visibleCharacters().first().name) }
        set(value) { if (value.isNotEmpty()) prefs.edit().putStringSet("active_voices_v5", value.toSet()).apply() }

    var randomVoices: Boolean
        get() = prefs.getBoolean("random_voices_v5", true)
        set(value) { prefs.edit().putBoolean("random_voices_v5", value).apply() }

    var customCount: Int
        get() = prefs.getInt("custom_count_v5", if (BuildConfig.IS_OWNER && (VoiceSettings(contextApp).label("Custom Voice") != "Custom Voice" || "Custom Voice" in prefs.getStringSet("active_voices_v5", null).orEmpty())) 1 else 0).coerceIn(0, 20)
        set(value) { prefs.edit().putInt("custom_count_v5", value.coerceIn(0, 20)).apply() }

    fun nextCharacter(simulation: Boolean = false): VoiceCharacter = synchronized(rotationLock) {
        val key = if (simulation) "last_sim_voice_v5" else "last_real_voice_v5"
        val ordered = Characters.catalog.map { it.name }.filter { it in activeNames }
        val next = VoiceRotation.next(ordered, prefs.getString(key, null), randomVoices)
        prefs.edit().putString(key, next).apply()
        Characters.byName(next)
    }

    var themeName: String
        get() = prefs.getString(KEY_THEME, "Pixel Material You")!!
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var fontName: String
        get() = prefs.getString(KEY_FONT, "Pixel")!!
        set(value) = prefs.edit().putString(KEY_FONT, value).apply()

    var uiStyleName: String
        get() = prefs.getString(KEY_UI_STYLE, "Google Pixel")!!
        set(value) = prefs.edit().putString(KEY_UI_STYLE, value).apply()

    companion object {
        private val rotationLock = Any()
        private const val KEY_TX = "transactions_v1"
        private const val KEY_DEDUP = "dedup_v1"
        private const val KEY_CHARACTER = "character"
        private const val KEY_THEME = "theme"
        private const val KEY_FONT = "font"
        private const val KEY_UI_STYLE = "ui_style"
    }
}

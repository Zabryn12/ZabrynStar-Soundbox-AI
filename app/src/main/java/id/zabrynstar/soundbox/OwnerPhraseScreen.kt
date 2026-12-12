package id.zabrynstar.soundbox

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject

object CustomPhrases {
    private fun prefs(context: Context) = context.getSharedPreferences("owner_phrases_v11", Context.MODE_PRIVATE)
    fun read(context: Context) = if (BuildConfig.IS_OWNER) prefs(context).getString("lines", "").orEmpty() else ""
    fun save(context: Context, value: String) {
        if (BuildConfig.IS_OWNER) prefs(context).edit().putString("lines", value.take(4000)).apply()
    }
    fun announcement(context: Context, amount: Long, character: VoiceCharacter): String {
        val lines = read(context).lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        return if (lines.isEmpty()) Phrases.announcement(amount, character) else "${lines.random()} Pembayaran ${NumberWords.rupiahWords(amount)} diterima."
    }
}

object PresetPack {
    fun read(context: Context, name: String, field: String): String = runCatching {
        val json = context.assets.open("voice-presets.json").bufferedReader().use { JSONObject(it.readText()) }
        json.optJSONObject(name)?.optString(field).orEmpty()
    }.getOrDefault("")
    fun export(context: Context): String {
        require(BuildConfig.IS_OWNER)
        val settings = VoiceSettings(context)
        val json = JSONObject()
        for (name in Characters.presetNames) {
            val match = Store(context).visibleCharacters().firstOrNull { settings.label(it.name) == name } ?: continue
            val provider = settings.providerFor(match.name)
            val id = settings.id(provider, match.name)
            if (provider in listOf("ElevenLabs", "Fish Audio") && id.matches(Regex("[A-Za-z0-9_-]{1,128}"))) {
                json.put(name, JSONObject().put("provider", provider).put("id", id))
            }
        }
        return json.toString(2)
    }
}

@Composable
fun OwnerPhraseScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    if (!BuildConfig.IS_OWNER) return
    val store = remember { Store(context) }
    var phrases by remember { mutableStateOf(CustomPhrases.read(context)) }
    var test by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = onBack) { Text("‹ Pengaturan") }; Text("Studio Owner", style = MaterialTheme.typography.headlineSmall) }
        item { Text("Kalimat pembayaran (satu variasi per baris). Nominal asli selalu ditambahkan otomatis. Jangan tulis nominal palsu atau data pelanggan.") }
        item { OutlinedTextField(phrases, { phrases = it.take(4000) }, label = { Text("Kalimat custom") }, modifier = Modifier.fillMaxWidth(), minLines = 4) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { CustomPhrases.save(context, phrases); note = "Kalimat tersimpan" }) { Text("Simpan") }
            OutlinedButton(onClick = { val c = store.nextCharacter(true); Announcer.speak(context, "Simulasi. " + CustomPhrases.announcement(context, 50000, c), c) }) { Text("Tes Rp50.000") }
        } }
        item { HorizontalDivider(); Text("Tes teks bebas (bukan transaksi)") }
        item { OutlinedTextField(test, { test = it.take(500) }, label = { Text("Teks preview") }, modifier = Modifier.fillMaxWidth()) }
        item { Button(enabled = test.isNotBlank(), onClick = { Announcer.speak(context, "Tes suara. " + test, store.nextCharacter(true)) }) { Text("Putar preview") } }
        item { HorizontalDivider(); Text("Ekspor preset suara yang diizinkan untuk distribusi komersial. Hanya provider dan Voice ID, tanpa API key.") }
        item { OutlinedButton(onClick = {
            val data = PresetPack.export(context)
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("voice-presets.json", data))
            note = "JSON preset disalin. Simpan ke app/src/merchant/assets/voice-presets.json pada PC."
        }) { Text("Salin preset untuk Merchant") }; Text(note) }
    }
}

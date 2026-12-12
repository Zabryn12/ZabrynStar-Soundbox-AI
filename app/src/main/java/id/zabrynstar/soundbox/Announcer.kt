package id.zabrynstar.soundbox

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object Announcer {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    @Volatile var status = "Siap"; private set
    fun announce(context: Context, amount: Long, character: VoiceCharacter) = speak(context, CustomPhrases.announcement(context, amount, character), character)
    fun speak(context: Context, text: String, character: VoiceCharacter) {
        val app = context.applicationContext
        val provider = VoiceSettings(app).providerFor(character.name)
        worker.execute {
            try {
                val license = LicenseStore(app)
                license.refreshAsync()
                val file = runCatching { if (license.cloudAllowed()) CloudVoice.audio(app, text, character, provider) else null }.onFailure { status = "Cloud gagal; Android fallback" }.getOrNull()
                if (file != null && play(file.absolutePath)) status = "Audio AI berhasil: ${character.name} ($provider)"
                else { status = "Android TTS (fallback / lokal)"; local(app, text, character) }
            } catch (_: Exception) { status = "Audio gagal" }
        }
    }
    private fun play(path: String): Boolean {
        val done = CountDownLatch(1)
        val ok = java.util.concurrent.atomic.AtomicBoolean(false)
        var player: MediaPlayer? = null
        main.post {
            try {
                val p = MediaPlayer(); player = p
                p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                p.setDataSource(path)
                p.setOnCompletionListener { ok.set(true); done.countDown() }
                p.setOnErrorListener { _, _, _ -> done.countDown(); true }
                p.setOnPreparedListener { it.start() }
                p.prepareAsync()
            } catch (_: Exception) { done.countDown() }
        }
        return try { done.await(30, TimeUnit.SECONDS) && ok.get() }
        finally { main.post { player?.release() } }
    }

    private fun local(context: Context, text: String, character: VoiceCharacter) {
        val initialized = CountDownLatch(1); val completed = CountDownLatch(1)
        var engine: TextToSpeech? = null; var ready = false
        main.post { engine = TextToSpeech(context) { result -> ready = result == TextToSpeech.SUCCESS; initialized.countDown() } }
        try {
            if (!initialized.await(8, TimeUnit.SECONDS) || !ready) { status = "TTS Android tidak tersedia"; return }
            main.post {
                val tts = engine ?: return@post
                val language = tts.setLanguage(Locale("id", "ID"))
                if (language < 0) tts.language = Locale.getDefault()
                tts.setPitch(character.pitch); tts.setSpeechRate(character.rate)
                tts.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { completed.countDown() }
                    override fun onError(id: String?) { completed.countDown() }
                })
                if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice") == TextToSpeech.ERROR) completed.countDown()
            }
            completed.await(30, TimeUnit.SECONDS)
        } finally { main.post { engine?.stop(); engine?.shutdown() } }
    }
}

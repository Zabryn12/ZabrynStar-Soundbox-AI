package id.zabrynstar.soundbox

import java.security.MessageDigest

/** Tier nominal yang disetujui pemilik toko (batas QRIS toko Rp500.000). */
enum class Tier(val number: Int, val label: String, val rangeLabel: String) {
    T1(1, "Ngeledek", "Rp1.000–20.000"),
    T2(2, "Santai", "Rp20.001–50.000"),
    T3(3, "Semangat + Pujian", "Rp50.001–100.000"),
    T4(4, "Puji Bos", "Rp100.001–250.000"),
    T5(5, "Jackpot", "Rp250.001–400.000"),
    T6(6, "Sultan VIP", "Rp400.001–500.000");

    companion object {
        const val STORE_LIMIT = 500_000L
        fun forAmount(amount: Long): Tier = when {
            amount <= 20_000L -> T1
            amount <= 50_000L -> T2
            amount <= 100_000L -> T3
            amount <= 250_000L -> T4
            amount <= 400_000L -> T5
            else -> T6 // >500.000 tetap T6, ditandai over-limit, tidak dipotong diam-diam
        }
    }
}

object PaymentParser {
    const val GOPAY_MERCHANT_PACKAGE = "com.gojek.gopaymerchant"

    private val rejectKeywords = listOf(
        "promo", "cashback", "refund", "pencairan", "settlement",
        "gagal", "batal", "transfer keluar", "tagihan", "voucher",
        "tarik dana", "penarikan", "dibatalkan", "kedaluwarsa"
    )

    // Rp 50.000 / Rp50.000 / Rp 1.500.000 / Rp 5000 / Rp 50.000,00
    private val amountRegex = Regex("""Rp\s?([0-9]{1,3}(?:\.[0-9]{3})+|[0-9]+)(?:,00)?\b""")

    /**
     * Template terverifikasi dari HP pemilik:
     * judul "Pembayaran QRIS statis diterima", isi "Rp {nominal} di ZabrynStore.id, BLKMB."
     * Mengembalikan nominal, atau null bila bukan pembayaran QRIS masuk yang valid.
     */
    fun parse(title: String?, body: String?): Long? {
        val t = title?.trim().orEmpty()
        val b = body?.trim().orEmpty()
        if (t.isEmpty() || b.isEmpty()) return null
        val combined = "$t $b".lowercase()
        if (rejectKeywords.any { combined.contains(it) }) return null
        val tl = t.lowercase()
        if (!tl.contains("pembayaran qris") || !tl.contains("diterima")) return null
        val match = amountRegex.find(b) ?: return null
        val digits = match.groupValues[1].replace(".", "")
        val amount = digits.toLongOrNull() ?: return null
        return if (amount > 0) amount else null
    }
}

object Dedup {
    const val WINDOW_MS = 7L * 24 * 60 * 60 * 1000 // 7 hari

    fun key(
        notificationKey: String?,
        postTime: Long,
        amount: Long,
        title: String?,
        body: String?
    ): String {
        val raw = "${notificationKey.orEmpty()}|$postTime|$amount|${title.orEmpty()}|${body.orEmpty()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /** true bila kunci ini belum pernah diterima dalam jendela dedup. */
    fun shouldAccept(existing: Map<String, Long>, key: String, now: Long, windowMs: Long = WINDOW_MS): Boolean {
        val seenAt = existing[key] ?: return true
        return now - seenAt > windowMs
    }

    fun prune(existing: Map<String, Long>, now: Long, windowMs: Long = WINDOW_MS): Map<String, Long> =
        existing.filterValues { now - it <= windowMs }
}

/** Nominal ke kata Bahasa Indonesia, mis. 50000 -> "lima puluh ribu". */
object NumberWords {
    private val units = arrayOf(
        "", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan",
        "sepuluh", "sebelas", "dua belas", "tiga belas", "empat belas", "lima belas",
        "enam belas", "tujuh belas", "delapan belas", "sembilan belas"
    )

    fun toWords(value: Long): String {
        if (value == 0L) return "nol"
        if (value < 0) return "minus ${toWords(-value)}"
        val scales = listOf(
            1_000_000_000L to "miliar",
            1_000_000L to "juta",
            1_000L to "ribu"
        )
        var remaining = value
        val parts = mutableListOf<String>()
        for ((scale, name) in scales) {
            if (remaining >= scale) {
                val count = remaining / scale
                remaining %= scale
                if (scale == 1_000L && count == 1L) {
                    parts += "seribu"
                } else {
                    parts += "${toWords(count)} $name"
                }
            }
        }
        if (remaining > 0) parts += underThousand(remaining.toInt())
        return parts.joinToString(" ")
    }

    private fun underThousand(n: Int): String {
        val parts = mutableListOf<String>()
        var r = n
        if (r >= 100) {
            val h = r / 100
            parts += if (h == 1) "seratus" else "${units[h]} ratus"
            r %= 100
        }
        if (r >= 20) {
            parts += "${units[r / 10]} puluh"
            r %= 10
            if (r > 0) parts += units[r]
        } else if (r > 0) {
            parts += units[r]
        }
        return parts.joinToString(" ")
    }

    fun rupiahWords(amount: Long): String = "${toWords(amount)} rupiah"
}

data class VoiceCharacter(
    val name: String,
    val description: String,
    val pitch: Float,
    val rate: Float,
    val prefix: String,
    // Preset ElevenLabs untuk Phase 04 (stability, similarity, style, speed).
    val stability: Double,
    val similarity: Double,
    val style: Double,
    val speed: Double,
    // Voice ID ElevenLabs (bukan rahasia). API key tidak pernah ada di aplikasi.
    val elevenLabsVoiceId: String? = null,
    // Fish Audio reference_id (bukan rahasia). Hanya suara generik,
    // hindari suara library yang meniru orang asli bernama tertentu.
    val fishAudioReferenceId: String? = null
)

object Characters {
    // Karakter spesial adalah gaya/parodi generik, bukan meniru orang asli tertentu.
    // Idealnya tiap karakter punya Voice Design voice ID sendiri di Phase 04;
    // setting saja mengubah ekspresi/kecepatan, bukan identitas umur/gender suara.
    val all = listOf(
        VoiceCharacter("Presiden", "Gaya pidato resmi berwibawa (generik)", 0.85f, 0.92f, "Saudara-saudara,", 0.75, 0.85, 0.25, 0.92, "C6dwsqRwssNY5c68AJcD"),
        VoiceCharacter("Artis Viral", "Gaya seleb ceria heboh (generik)", 1.25f, 1.12f, "Bestie!", 0.30, 0.75, 0.85, 1.12, null, "a98b2dcb9a36460b8d1b617eff5bfcee"),
        VoiceCharacter("Si Preman", "Sangar tapi ramah pelanggan", 0.75f, 0.98f, "Woi bos,", 0.45, 0.80, 0.70, 0.98),
        VoiceCharacter("Si Oren", "Kucing oren manja", 1.4f, 1.15f, "Meong!", 0.25, 0.70, 0.90, 1.15, null, "c638f308a7bb4e4fb6bb69bc69089d1a"),
        VoiceCharacter("Mbah Misterius", "Pelan, dalam, penuh misteri", 0.65f, 0.85f, "Hmm...", 0.80, 0.85, 0.35, 0.85),
        VoiceCharacter("Cewek Gen Z", "Santai, slang anak muda", 1.3f, 1.10f, "Guys guys,", 0.30, 0.75, 0.80, 1.10),
        VoiceCharacter("Komentator Bola", "Heboh seperti gol menit akhir", 1.1f, 1.18f, "Dan... masuk!", 0.25, 0.75, 0.95, 1.18),
        VoiceCharacter("Sultan", "Mewah, tenang, berkelas", 0.9f, 0.95f, "Luar biasa,", 0.65, 0.85, 0.50, 0.95),
        VoiceCharacter("Robot AI", "Datar futuristik", 0.7f, 1.0f, "Sistem mendeteksi.", 0.90, 0.60, 0.10, 1.00),
        VoiceCharacter("Pedagang Kocak", "Warung vibes, selalu semangat", 1.05f, 1.08f, "Alhamdulillah!", 0.35, 0.80, 0.85, 1.08),
        VoiceCharacter("Si Aa Sunda", "Santai dan ramah, sapaan Sunda", 1.0f, 1.0f, "Hatur nuhun, Bos!", 0.5, 0.8, 0.5, 1.0),
        VoiceCharacter("ZabrynStar Host", "Host energik", 1.0f, 1.08f, "Mantap, Bos!", 0.5, 0.8, 0.5, 1.08),
        VoiceCharacter("Custom Voice", "Gunakan Voice ID milik sendiri atau yang diizinkan", 1.0f, 1.0f, "Terima kasih!", 0.5, 0.8, 0.4, 1.0),
        VoiceCharacter("Asisten Profesional", "Jelas dan sopan", 1.0f, 1.0f, "Pembayaran diterima.", 0.70, 0.90, 0.20, 1.00)
    )
    val customSlots = (2..20).map { n -> all.first { it.name == "Custom Voice" }.copy(name = "Custom Voice $n") }
    val presetNames = listOf("TUAN BESAR", "Vintage", "Si Spongebob", "Naruto", "Sasule", "Kakashi")
    val presets = presetNames.map { name -> all.first { it.name == "Custom Voice" }.copy(name = name) }
    val catalog = all + customSlots + presets
    fun byName(name: String?): VoiceCharacter = catalog.firstOrNull { it.name == name } ?: all[9]
}

object Phrases {
    // Kalimat netizen sehari-hari, tetap pantas didengar pelanggan.
    // Paket kalimat harian yang ter-update direncanakan di Phase 04.
    private val byTier: Map<Tier, List<String>> = mapOf(
        Tier.T1 to listOf(
            "Segini dulu? Gas lagi dong, bos!",
            "Receh tapi rezeki, tetap disyukuri!",
            "Kecil-kecil cabai rawit, masuk juga!",
            "Pemanasan dulu nih, yang gede menyusul!",
            "Cuan mini masuk, auto senyum tipis!"
        ),
        Tier.T2 to listOf(
            "Cuan masuk, bos! Santai tapi pasti.",
            "Rezeki anak soleh nih, alhamdulillah.",
            "Mantap jiwa, saldo nambah lagi.",
            "Gas terus, jangan kendor!",
            "Enak banget dengarnya, pembayaran masuk."
        ),
        Tier.T3 to listOf(
            "Rame parah hari ini, bos memang terbaik!",
            "Waduh, pelanggan idaman datang lagi!",
            "Semangat! Rezeki lagi deras-derasnya!",
            "Keren banget, pembayaran masuk dengan gaya!",
            "Auto senyum lebar, terima kasih bos!"
        ),
        Tier.T4 to listOf(
            "Bos besar datang! Hormat dulu semuanya!",
            "Ini baru pelanggan sultan beneran!",
            "Luar biasa bos, toko langsung meriah!",
            "Puji bos setinggi langit, pembayaran gede masuk!",
            "Bos memang beda kelas, terima kasih banyak!"
        ),
        Tier.T5 to listOf(
            "JACKPOT! Ini dia yang ditunggu-tunggu!",
            "Meledak! Pembayaran jackpot masuk!",
            "Menyala maksimal, jackpot hari ini!",
            "Semua tepuk tangan, jackpot masuk bos!"
        ),
        Tier.T6 to listOf(
            "SULTAN VIP TELAH TIBA! Semua minggir dulu!",
            "Perhatian, pelanggan sultan level tertinggi masuk!",
            "Ini bukan kaleng-kaleng, Sultan VIP datang!",
            "Karpet merah digelar, Sultan VIP membayar!"
        )
    )

    fun announcement(amount: Long, character: VoiceCharacter, seed: Long = System.currentTimeMillis()): String {
        val tier = Tier.forAmount(amount)
        val options = byTier.getValue(tier)
        val phrase = options[((seed % options.size) + options.size).toInt() % options.size]
        return "${character.prefix} $phrase ${NumberWords.rupiahWords(amount)} diterima."
    }
}

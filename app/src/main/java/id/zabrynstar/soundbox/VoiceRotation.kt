package id.zabrynstar.soundbox

object VoiceRotation {
    fun next(names: List<String>, last: String?, random: Boolean, choose: (Int) -> Int = { kotlin.random.Random.nextInt(it) }): String {
        val pool = names.distinct().ifEmpty { listOf("Pedagang Kocak") }
        if (pool.size == 1) return pool.first()
        if (!random) return pool[(pool.indexOf(last) + 1) % pool.size]
        val candidates = pool.filter { it != last }
        return candidates[choose(candidates.size)]
    }
}

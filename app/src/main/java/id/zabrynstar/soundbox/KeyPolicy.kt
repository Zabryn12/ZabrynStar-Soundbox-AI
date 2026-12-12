package id.zabrynstar.soundbox

object KeyPolicy {
    fun order(slots: List<Int>, preferred: Int): List<Int> = slots.distinct().sorted().let { if (preferred in it) listOf(preferred) + it.filter { s -> s != preferred } else it }.take(2)
    // Never rotate on rate limits, quota errors, permissions, or billing errors.
    fun tryBackup(code: Int): Boolean = code in listOf(401, 502, 503, 504)
}

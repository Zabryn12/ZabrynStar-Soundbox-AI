package id.zabrynstar.soundbox
import org.junit.Assert.*
import org.junit.Test
class VoiceRotationTest {
    @Test fun sequential() {
        val pool = listOf("A", "B", "C")
        var last: String? = null
        assertEquals(pool + pool, (1..6).map { VoiceRotation.next(pool, last, false).also { last = it } })
    }
    @Test fun randomNeverRepeatsImmediately() {
        val pool = listOf("A", "B", "C")
        var last: String? = null
        repeat(1000) { val next = VoiceRotation.next(pool, last, true); assertTrue(next in pool); assertNotEquals(last, next); last = next }
    }
    @Test fun edgeCases() {
        assertEquals("A", VoiceRotation.next(listOf("A"), "A", true))
        assertEquals("Pedagang Kocak", VoiceRotation.next(emptyList(), null, false))
        assertEquals("A", VoiceRotation.next(listOf("A", "B"), "removed", false))
        assertEquals(39, Characters.catalog.map { it.name }.distinct().size)
    }
}

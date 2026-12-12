package id.zabrynstar.soundbox
import org.junit.Test
import org.junit.Assert.*
class PinHashTest {
    @Test fun validates() { assertTrue(PinHash.valid("123456")); assertFalse(PinHash.valid("12345")); assertFalse(PinHash.valid("abcdef")) }
    @Test fun saltedHash() { val salt = ByteArray(16); val hash = PinHash.derive("123456", salt); assertArrayEquals(hash, PinHash.derive("123456", salt)); assertFalse(hash.contentEquals(PinHash.derive("123457",salt))); assertFalse(hash.contentEquals(PinHash.derive("123456",ByteArray(16){1}))) }
}

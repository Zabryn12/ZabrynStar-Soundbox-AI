package id.zabrynstar.soundbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserTest {
    private val title = "Pembayaran QRIS statis diterima"

    @Test fun verifiedTemplate() {
        assertEquals(50_000L, PaymentParser.parse(title, "Rp 50.000 di ZabrynStore.id, BLKMB."))
        assertEquals(5_000L, PaymentParser.parse(title, "Rp 5.000 di ZabrynStore.id, BLKMB."))
        assertEquals(400_000L, PaymentParser.parse(title, "Rp 400.000 di ZabrynStore.id, BLKMB."))
    }

    @Test fun amountFormats() {
        assertEquals(50_000L, PaymentParser.parse(title, "Rp50.000 di ZabrynStore.id, BLKMB."))
        assertEquals(1_500_000L, PaymentParser.parse(title, "Rp 1.500.000 di ZabrynStore.id, BLKMB."))
        assertEquals(5_000L, PaymentParser.parse(title, "Rp 5000 di ZabrynStore.id, BLKMB."))
    }

    @Test fun rejectsNonPayments() {
        assertNull(PaymentParser.parse("Promo cashback", "Rp 50.000 cashback untukmu"))
        assertNull(PaymentParser.parse(title, "Refund Rp 50.000 di ZabrynStore.id"))
        assertNull(PaymentParser.parse("Pencairan dana", "Rp 500.000 settlement"))
        assertNull(PaymentParser.parse("Pembayaran QRIS gagal", "Rp 50.000 gagal"))
        assertNull(PaymentParser.parse("Tagihan baru", "Rp 50.000"))
        assertNull(PaymentParser.parse(title, "Tidak ada nominal di sini"))
        assertNull(PaymentParser.parse(null, "Rp 50.000"))
        assertNull(PaymentParser.parse(title, null))
    }
}

class TierTest {
    @Test fun boundaries() {
        assertEquals(Tier.T1, Tier.forAmount(500))
        assertEquals(Tier.T1, Tier.forAmount(20_000))
        assertEquals(Tier.T2, Tier.forAmount(20_001))
        assertEquals(Tier.T2, Tier.forAmount(50_000))
        assertEquals(Tier.T3, Tier.forAmount(50_001))
        assertEquals(Tier.T3, Tier.forAmount(100_000))
        assertEquals(Tier.T4, Tier.forAmount(100_001))
        assertEquals(Tier.T4, Tier.forAmount(250_000))
        assertEquals(Tier.T5, Tier.forAmount(250_001))
        assertEquals(Tier.T5, Tier.forAmount(400_000))
        assertEquals(Tier.T6, Tier.forAmount(400_001))
        assertEquals(Tier.T6, Tier.forAmount(500_000))
        assertEquals(Tier.T6, Tier.forAmount(750_000)) // over-limit tetap T6
    }
}

class DedupTest {
    @Test fun duplicateRejectedSeparatePaymentsAccepted() {
        val now = 1_000_000L
        val key1 = Dedup.key("key-a", 900_000L, 50_000L, "t", "b")
        val sameAgain = Dedup.key("key-a", 900_000L, 50_000L, "t", "b")
        val separateSameAmount = Dedup.key("key-b", 950_000L, 50_000L, "t", "b")
        assertEquals(key1, sameAgain)
        val existing = mapOf(key1 to now)
        assertFalse(Dedup.shouldAccept(existing, sameAgain, now + 1000))
        assertTrue(Dedup.shouldAccept(existing, separateSameAmount, now + 1000))
        assertTrue(Dedup.shouldAccept(existing, key1, now + Dedup.WINDOW_MS + 1))
    }
}

class NumberWordsTest {
    @Test fun indonesianWords() {
        assertEquals("nol", NumberWords.toWords(0))
        assertEquals("seribu", NumberWords.toWords(1_000))
        assertEquals("lima ribu", NumberWords.toWords(5_000))
        assertEquals("lima puluh ribu", NumberWords.toWords(50_000))
        assertEquals("seratus lima puluh ribu", NumberWords.toWords(150_000))
        assertEquals("empat ratus ribu", NumberWords.toWords(400_000))
        assertEquals("lima ratus ribu rupiah", NumberWords.rupiahWords(500_000))
        assertEquals("satu juta lima ratus ribu", NumberWords.toWords(1_500_000))
        assertEquals("dua puluh sembilan ribu", NumberWords.toWords(29_000))
        assertEquals("sebelas ribu", NumberWords.toWords(11_000))
    }
}

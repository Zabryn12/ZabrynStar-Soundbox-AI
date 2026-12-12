package id.zabrynstar.soundbox
import org.junit.Test
import org.junit.Assert.*
class KeyPolicyTest {
 @Test fun order() { assertEquals(listOf(1,2), KeyPolicy.order(listOf(3,2,1),0)); assertEquals(listOf(3,1), KeyPolicy.order(listOf(1,2,3),3)); assertEquals(emptyList<Int>(),KeyPolicy.order(emptyList(),0)) }
 @Test fun failover() { assertTrue(KeyPolicy.tryBackup(401)); assertTrue(KeyPolicy.tryBackup(503)); for (code in listOf(400,402,403,429)) assertFalse(KeyPolicy.tryBackup(code)) }
}

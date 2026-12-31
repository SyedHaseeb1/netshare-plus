package app.netshareplus.util

import java.net.InetAddress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubnetTest {
    private fun ip(text: String) = InetAddress.getByName(text)

    @Test
    fun matchesOnlyTheSameNetwork() {
        assertTrue(ip("192.168.43.77").inSubnet(ip("192.168.43.1"), 24))
        assertFalse(ip("192.168.44.77").inSubnet(ip("192.168.43.1"), 24))
        assertFalse(ip("10.0.0.5").inSubnet(ip("192.168.43.1"), 24))
        assertFalse(ip("::1").inSubnet(ip("192.168.43.1"), 24))
        assertFalse(ip("8.8.8.8").inSubnet(ip("192.168.43.1"), 0))
    }
}

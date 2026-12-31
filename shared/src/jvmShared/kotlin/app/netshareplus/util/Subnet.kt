package app.netshareplus.util

import java.net.InetAddress

/** True if the first [prefixLength] bits of both addresses match. */
fun InetAddress.inSubnet(of: InetAddress, prefixLength: Int): Boolean {
    val a = address
    val b = of.address
    if (a.size != b.size || prefixLength !in 1..a.size * 8) return false
    return (0 until prefixLength).all { bit ->
        val mask = 0x80 shr (bit % 8)
        (a[bit / 8].toInt() and mask) == (b[bit / 8].toInt() and mask)
    }
}

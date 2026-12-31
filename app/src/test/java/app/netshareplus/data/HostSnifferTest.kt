package app.netshareplus.data

import app.netshareplus.data.proxy.HostSniffer
import app.netshareplus.data.proxy.HostSniffer.Result
import java.nio.ByteBuffer
import javax.net.ssl.SSLContext
import org.junit.Assert.assertEquals
import org.junit.Test

class HostSnifferTest {
    /** A real first TLS message, made by Java's own TLS client. */
    private fun clientHello(host: String): ByteArray {
        val engine = SSLContext.getDefault().createSSLEngine(host, 443).apply { useClientMode = true }
        val out = ByteBuffer.allocate(engine.session.packetBufferSize)
        engine.wrap(ByteBuffer.allocate(0), out)
        return out.array().copyOf(out.position())
    }

    @Test
    fun readsTheServerNameFromTls() {
        val hello = clientHello("www.youtube.com")
        assertEquals(Result.Found("www.youtube.com"), HostSniffer.sniff(hello))
        for (length in listOf(1, 5, 40, hello.size - 1)) {
            assertEquals("cut at $length", Result.NeedMore, HostSniffer.sniff(hello.copyOf(length)))
        }
    }

    @Test
    fun readsTheHostHeaderFromHttp() {
        val request = "GET / HTTP/1.1\r\nUser-Agent: x\r\nHost: Example.com:80\r\n\r\n"
        assertEquals(Result.Found("example.com"), HostSniffer.sniff(request.toByteArray()))
        assertEquals(Result.NeedMore, HostSniffer.sniff("GET / HTTP/1.1\r\nHos".toByteArray()))
    }

    @Test
    fun givesUpOnOtherData() {
        assertEquals(Result.None, HostSniffer.sniff("SSH-2.0-OpenSSH\r\n".toByteArray()))
        assertEquals(Result.None, HostSniffer.sniff(byteArrayOf(0x16, 3, 1, 0, 4, 2, 0, 0, 0)))
    }
}

package app.netshareplus.data.proxy

/**
 * Finds the domain in the first bytes a device sends: the server name of a TLS handshake
 * (RFC 6066) or the Host header of plain HTTP. Nothing else is read or kept.
 */
object HostSniffer {
    sealed interface Result {
        data class Found(val host: String) : Result
        data object NeedMore : Result
        data object None : Result
    }

    private const val LIMIT = 16 * 1024
    private val methods = listOf("GET ", "POST ", "HEAD ", "PUT ", "DELETE ", "OPTIONS ", "PATCH ")

    fun sniff(data: ByteArray): Result {
        if (data.isEmpty()) return Result.NeedMore
        val result = if (data[0] == 0x16.toByte()) tls(data) else http(data)
        return if (result == Result.NeedMore && data.size >= LIMIT) Result.None else result
    }

    private fun http(data: ByteArray): Result {
        val text = String(data, Charsets.ISO_8859_1)
        if (methods.none { text.startsWith(it) || it.startsWith(text) }) return Result.None
        val head = text.substringBefore("\r\n\r\n")
        val line = head.split("\r\n").drop(1).firstOrNull { it.startsWith("Host:", true) }
        if (line != null && (head != text || text.indexOf("\r\n", text.indexOf(line)) >= 0)) {
            return valid(line.substringAfter(':').trim().substringBefore(':'))
        }
        return if (head == text) Result.NeedMore else Result.None
    }

    private fun tls(data: ByteArray): Result {
        // The handshake may be split over several records: join their payloads first.
        var at = 0
        var hello = ByteArray(0)
        while (hello.size < 4 || hello.size < 4 + number(hello, 1, 3)) {
            if (at + 5 > data.size) return Result.NeedMore
            if (data[at] != 0x16.toByte()) return Result.None
            val length = number(data, at + 3, 2)
            val end = minOf(at + 5 + length, data.size)
            hello += data.copyOfRange(at + 5, end)
            if (end < at + 5 + length && hello.size < 4 + if (hello.size < 4) 0 else number(hello, 1, 3)) return Result.NeedMore
            at = end
            if (end == data.size && (hello.size < 4 || hello.size < 4 + number(hello, 1, 3))) return Result.NeedMore
        }
        if (hello[0] != 1.toByte()) return Result.None
        return try {
            var p = 4 + 2 + 32 // header, version, random
            p += 1 + number(hello, p, 1) // session id
            p += 2 + number(hello, p, 2) // cipher suites
            p += 1 + number(hello, p, 1) // compression
            val end = p + 2 + number(hello, p, 2)
            p += 2
            while (p + 4 <= end) {
                val type = number(hello, p, 2)
                val length = number(hello, p + 2, 2)
                if (type == 0) { // server_name: list length, name type, name length, name
                    val size = number(hello, p + 7, 2)
                    return valid(String(hello, p + 9, size, Charsets.US_ASCII))
                }
                p += 4 + length
            }
            Result.None
        } catch (_: IndexOutOfBoundsException) {
            Result.None
        }
    }

    private fun number(data: ByteArray, from: Int, size: Int): Int =
        (from until from + size).fold(0) { total, i -> (total shl 8) or (data[i].toInt() and 0xFF) }

    private fun valid(host: String): Result =
        if (host.length in 1..253 && host.all { it.isLetterOrDigit() || it in ".-_" }) Result.Found(host.lowercase())
        else Result.None
}

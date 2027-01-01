package app.netshareplus.data.proxy

import java.io.File
import java.io.OutputStream

/**
 * The page a browser gets when it opens the proxy's own address, for devices that joined
 * the Wi-Fi without the app. [app] is the Android app file to hand out, if there is one, downloaded
 * as [fileName].
 */
class Portal(private val app: File? = null, private val fileName: String = app?.name.orEmpty()) {

    fun serve(method: String, path: String, userAgent: String, host: String, port: Int, output: OutputStream) {
        if (method != "GET" && method != "HEAD") {
            return output.write(head("405 Method Not Allowed", "text/plain", 0))
        }
        if (path == HOST_ID_PATH) {
            output.write(head("200 OK", "text/plain", HOST_ID.length.toLong()))
            if (method == "GET") output.write(HOST_ID.encodeToByteArray())
            return output.flush()
        }
        val file = app?.takeIf { path == APP_PATH && it.canRead() }
        if (file != null) {
            val download = "Content-Disposition: attachment; filename=\"$fileName\"\r\n"
            output.write(head("200 OK", "application/vnd.android.package-archive", file.length(), download))
            if (method == "GET") file.inputStream().use { it.copyTo(output) }
        } else {
            val body = page(userAgent, host, port).encodeToByteArray()
            output.write(head("200 OK", "text/html; charset=utf-8", body.size.toLong()))
            if (method == "GET") output.write(body)
        }
        output.flush()
    }

    private fun head(status: String, type: String, length: Long, extra: String = "") =
        ("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: $length\r\n$extra" +
            "Cache-Control: no-store\r\nConnection: close\r\n\r\n").encodeToByteArray()

    private fun page(userAgent: String, host: String, port: Int): String {
        fun has(text: String) = text in userAgent
        val android = has("Android")
        val (name, steps) = when {
            android -> "Android" to "Hold this Wi-Fi's name in Settings, choose Modify, then set Proxy to Manual."
            has("iPhone") || has("iPad") -> "iPhone or iPad" to
                "Settings, Wi-Fi, tap the (i) beside this network, Configure Proxy, Manual."
            has("Windows") -> "Windows" to "Settings, Network &amp; internet, Proxy, Manual proxy setup."
            has("Macintosh") -> "Mac" to
                "System Settings, Wi-Fi, Details, Proxies. Turn on both Web proxy and Secure web proxy."
            has("Linux") || has("CrOS") -> "Linux" to "Settings, Network, Network Proxy, Manual. Fill in HTTP and HTTPS."
            else -> "your device" to "In this Wi-Fi's settings, set the proxy to Manual."
        }
        val setup = """
            <h2>Set up $name</h2>
            <p>$steps</p>
            <p>Server <code>$host</code><br>Port <code>$port</code></p>
            <p>Apps that ignore the system proxy will not connect.</p>
        """
        // With the app to give, that is the page; setting up by hand is kept out of the way.
        val content = if (android && app != null) {
            """
            <h2>Get the app</h2>
            <p><a class="button" href="$APP_PATH">Download NetShare+</a></p>
            <p>Open the file and allow the install. Then choose <b>Get internet</b> and scan the code
            on the sharing device.</p>
            <p>If the download does not start, open <code>http://$host:$port</code> in Chrome.</p>
            <details><summary>Cannot install it? Set up by hand</summary>$setup</details>
            """
        } else setup
        return """
            <!doctype html>
            <html lang="en"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>NetShare+</title>
            <style>
            body{font-family:system-ui,sans-serif;max-width:30rem;margin:0 auto;padding:1.5rem;line-height:1.5}
            .button{display:inline-block;padding:.8rem 1.4rem;border-radius:2rem;background:#6d4aff;color:#fff;text-decoration:none}
            code{font-size:1.2rem}
            summary{margin-top:2rem}
            </style></head><body>
            <h1>NetShare+</h1>
            <p>You are on the Wi-Fi. One more step gets you internet.</p>
            $content
            </body></html>
        """.trimIndent()
    }

    private companion object {
        const val APP_PATH = "/netshare.apk"
    }
}

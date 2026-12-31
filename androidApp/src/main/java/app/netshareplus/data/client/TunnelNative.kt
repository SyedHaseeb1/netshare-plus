package app.netshareplus.data.client

/** Native bridge to hev-socks5-tunnel, which turns VPN packets into SOCKS5 connections. */
class TunnelNative {
    @Suppress("FunctionName")
    private external fun TProxyStartService(configPath: String, fd: Int): Boolean

    @Suppress("FunctionName")
    private external fun TProxyStopService(): Boolean

    @Suppress("FunctionName")
    private external fun TProxyIsRunning(): Boolean

    @Suppress("FunctionName")
    private external fun TProxyGetStats(): LongArray

    fun start(configPath: String, fd: Int) = TProxyStartService(configPath, fd)

    /** Bytes received and sent since the start. */
    fun totals(): Pair<Long, Long> = TProxyGetStats().let { it[3] to it[1] }

    fun stop() {
        TProxyStopService()
    }

    companion object {
        init {
            System.loadLibrary("hev-socks5-tunnel")
        }
    }
}

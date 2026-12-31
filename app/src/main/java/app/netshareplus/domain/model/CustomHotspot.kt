package app.netshareplus.domain.model

/**
 * The name and password the user chose. A blank or invalid value means the automatic one is used.
 * Android requires Wi-Fi Direct names to start with "DIRECT-xy", so only the end can be chosen.
 */
data class CustomHotspot(val name: String = "", val password: String = "") {
    val nameIsValid get() = name.length <= MAX_NAME && name.all { it.isAsciiLetterOrDigit() || it in " -_" }
    val passwordIsValid get() = password.length in 8..63 && password.all { it in ' '..'~' }

    fun ssidOr(automatic: String) = if (name.isNotBlank() && nameIsValid) PREFIX + name else automatic

    fun passwordOr(automatic: String) = if (passwordIsValid) password else automatic

    private fun Char.isAsciiLetterOrDigit() = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'

    companion object {
        const val PREFIX = "DIRECT-ns-"
        const val MAX_NAME = 32 - PREFIX.length
    }
}

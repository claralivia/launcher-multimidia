package dev.claralivia.launcher.obd

/** Pure decoding of raw ELM327 answers. */
object ElmParser {
    private val VOLTAGE = Regex("""(\d+(\.\d+)?)\s*V""")
    private val HEX_LINE = Regex("^[0-9A-F ]+$")
    private val FRAME_PREFIX = Regex("^[0-9A-F]:")

    /** The [size] data bytes that follow the response [header] (such as "410C"), or null. */
    fun data(raw: String, header: String, size: Int): IntArray? {
        val hex = raw.filter { it.isLetterOrDigit() }.uppercase()
        val start = hex.indexOf(header)
        if (start < 0 || hex.length < start + header.length + size * 2) return null
        val bytes = IntArray(size)
        for (i in 0 until size) {
            val at = start + header.length + i * 2
            bytes[i] = hex.substring(at, at + 2).toIntOrNull(16) ?: return null
        }
        return bytes
    }

    fun voltage(raw: String): Double? = VOLTAGE.find(raw)?.groupValues?.get(1)?.toDoubleOrNull()

    /** Decodes a mode 03 answer into codes such as P0301. Empty means no stored codes; null means unreadable. */
    fun troubleCodes(raw: String): List<String>? {
        val hex = StringBuilder()
        for (line in raw.uppercase().split('\r', '\n')) {
            // Multi-frame answers prefix lines with "0:", "1:" and start with a three-digit length line.
            val content = line.trim().replace(FRAME_PREFIX, "").trim()
            if (content.isEmpty() || !HEX_LINE.matches(content)) continue
            val compact = content.replace(" ", "")
            if (compact.length != 3) hex.append(compact)
        }
        val start = hex.indexOf("43")
        if (start < 0) return if (raw.uppercase().contains("NO DATA")) emptyList() else null
        val bytes = hex.substring(start + 2).chunked(2).filter { it.length == 2 }.map { it.toInt(16) }
        // CAN answers carry a "number of codes" byte first, which makes the byte count odd.
        val pairs = if (bytes.size % 2 == 1) bytes.drop(1) else bytes
        return pairs.chunked(2)
            .filter { it.size == 2 && (it[0] != 0 || it[1] != 0) }
            .map { (a, b) -> "%c%d%X%02X".format("PCBU"[a shr 6], (a shr 4) and 3, a and 15, b) }
    }
}

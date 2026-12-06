package id.web.c2r.data.remote

/**
 * Parsing blok berbayar `[jual=harga]...[/jual]`.
 *
 * GOTCHA (api-contract.md §2.1.3 + §9 butir 6): server Rust TIDAK mem-parsing
 * `[jual]` dari `content`. Client WAJIB mem-parsing sebelum kirim:
 * - `content` = teks publik, tiap blok diganti marker
 *   `[[JUAL-LOCKED:{kind}:{refId}:{idx}:{price}]]`
 * - `contentRaw` = teks asli
 * - `jualPrices` = harga per blok
 * Logika ini disalin dari web client (`posko/src/firebase-client.ts`,
 * `extractJualBlocks`): harga valid 1–100.000, maks 10 blok; blok dengan harga
 * tidak valid dibiarkan sebagai teks biasa (isi di dalam tag tetap tampil).
 * `refId` adalah ID client-generated topik/balasan (lihat [genId]) supaya
 * marker cocok dengan ID sejak awal.
 */
object JualParser {
    private val JUAL_RE =
        Regex("""\[jual=(\d{1,7})\]([\s\S]*?)\[/jual\]""", RegexOption.IGNORE_CASE)
    private val MARKER_RE = Regex("""\[\[JUAL-(?:LOCKED|OPEN):[^\]]+\]\]""")
    private val MARKER_CLOSE_RE = Regex("""\[\[/JUAL-OPEN\]\]""")

    const val MAX_PRICE = 100000
    const val MAX_BLOCKS = 10

    data class Parsed(
        val publicContent: String,
        val prices: List<Int>
    )

    fun extract(raw: String, kind: String, refId: String): Parsed {
        val prices = mutableListOf<Int>()
        var idx = 0
        val publicContent = JUAL_RE.replace(raw) { match ->
            val price = match.groupValues[1].toIntOrNull() ?: 0
            val inner = match.groupValues[2]
            if (price < 1 || price > MAX_PRICE) return@replace inner
            if (prices.size >= MAX_BLOCKS) return@replace inner
            val curIdx = idx++
            prices += price
            "[[JUAL-LOCKED:$kind:$refId:$curIdx:$price]]"
        }
        return Parsed(publicContent = publicContent, prices = prices)
    }

    /** Tampilan daftar: marker (dan sisa tag mentah) jadi " [konten berbayar] ". */
    fun stripMarkers(content: String): String {
        return content
            .replace(MARKER_RE, " [konten berbayar] ")
            .replace(MARKER_CLOSE_RE, "")
            .replace(JUAL_RE) { match ->
                val price = match.groupValues[1].toIntOrNull() ?: 0
                if (price in 1..MAX_PRICE) " [konten berbayar] " else match.groupValues[2]
            }
    }

    /**
     * ID client-generated, format sama seperti web (`genId`):
     * `{prefix}_{millis base36}_{6 karakter acak [0-9a-z]}`.
     * Server memvalidasi format `{prefix}_...` (maks 64 karakter).
     */
    fun genId(prefix: String): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyz"
        val rand = (1..6).map { alphabet.random() }.joinToString("")
        return "${prefix}_${System.currentTimeMillis().toString(36)}_$rand"
    }
}

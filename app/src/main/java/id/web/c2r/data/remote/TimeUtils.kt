package id.web.c2r.data.remote

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Util waktu tanpa java.time (minSdk 24; java.time butuh API 26 tanpa
 * desugaring). Semua timestamp API berupa string ISO 8601 UTC.
 */
object TimeUtils {
    private fun isoParser(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private fun isoParserNoMillis(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    /** "2026-12-04T05:20:18.123Z" -> epoch ms; 0 bila tidak bisa diurai. */
    fun parseIsoToEpoch(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return try {
            isoParser().parse(iso)?.time ?: 0L
        } catch (_: Exception) {
            try {
                isoParserNoMillis().parse(iso)?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }
    }

    /** Label relatif Bahasa Indonesia: "Baru saja", "5 mnt lalu", "3 jam lalu", "Kemarin", "4 Des 2026". */
    fun relativeLabel(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        val diff = System.currentTimeMillis() - epochMs
        if (diff < 0) return "Baru saja"
        val minutes = diff / 60_000L
        if (minutes < 1) return "Baru saja"
        if (minutes < 60) return "$minutes mnt lalu"
        val hours = minutes / 60
        if (hours < 24) return "$hours jam lalu"
        if (hours < 48) return "Kemarin"
        val days = hours / 24
        if (days < 7) return "$days hari lalu"
        return SimpleDateFormat("d MMM yyyy", Locale("id")).format(Date(epochMs))
    }
}

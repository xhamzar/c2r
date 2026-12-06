package id.web.c2r.data.remote

/**
 * Helper murni untuk gambar di dalam konten topik/balasan C2R.
 *
 * Di web (c2r.web.id) gambar tampil inline di dalam konten: URL gambar
 * ditempel sebagai teks di `content`, mis.
 * `https://c2r.web.id/media/073dfe....png` atau path relatif
 * `/media/fc869b....jpg`. Ada juga URL media TANPA ekstensi
 * (`https://c2r.web.id/media/29af5bf6...`) — file-nya mungkin tidak ada di
 * server (404), tapi aplikasi harus tetap menanganinya dengan anggun
 * (disembunyikan di UI, bukan kotak rusak).
 *
 * Fungsi-fungsi di sini murni (tanpa dependensi Android) supaya gampang
 * dites dan dipakai ulang oleh repository maupun UI.
 */

/**
 * Pola URL gambar di dalam teks konten. Tiga bentuk yang dikenali:
 * (a) URL https absolut berakhiran ekstensi gambar (png/jpg/jpeg/gif/webp/
 *     avif), boleh diikuti query string;
 * (b) URL absolut `https://c2r.web.id/media/<token>` TANPA ekstensi;
 * (c) path relatif `/media/<token>` dengan atau tanpa ekstensi.
 *
 * Bentuk (c) memakai negative lookbehind supaya potongan `/media/...` di
 * dalam URL absolut dari host lain (mis. `https://cdn.example.com/media/x`)
 * tidak ikut tercocok sebagai path relatif.
 * URL non-gambar (mis. link topik `/t/...` atau halaman web biasa) tidak
 * cocok dengan pola ini.
 */
private val IMAGE_URL_RE = Regex(
    """https://[^\s"'<>)\]]+?\.(?:png|jpe?g|gif|webp|avif)(?:\?[^\s"'<>)\]]*)?""" +
        """|https://c2r\.web\.id/media/[^\s"'<>)\]/]+""" +
        """|(?<![^\s(\[{"'])/media/[^\s"'<>)\]/]+""",
    RegexOption.IGNORE_CASE
)

/** Tanda baca yang sering menempel di akhir URL dalam kalimat. */
private val TRAILING_PUNCTUATION = charArrayOf('.', ',', ')', ']', '"')

/**
 * Kembalikan SEMUA URL gambar dari [content], urutan dipertahankan, tanpa
 * duplikat, dinormalisasi ke absolut (path relatif `/media/...` diberi
 * prefix [C2rRemote.SITE_URL]).
 */
fun extractImageUrls(content: String): List<String> {
    if (content.isBlank()) return emptyList()
    return IMAGE_URL_RE.findAll(content)
        .map { it.value.trimEnd(*TRAILING_PUNCTUATION) }
        .map { if (it.startsWith("/media/")) C2rRemote.SITE_URL + it else it }
        .filter { it.isNotBlank() }
        .distinct()
        .toList()
}

/**
 * Hapus semua URL gambar (yang ditemukan [extractImageUrls]) dari teks,
 * lalu rapikan: spasi ganda jadi satu, spasi di ujung baris dibuang, dan
 * baris kosong berlebih diringkas (maksimal 1 baris kosong berurutan).
 */
fun stripImageUrls(content: String): String {
    if (content.isBlank()) return content
    return IMAGE_URL_RE.replace(content, "")
        .replace(Regex("[ \\t]{2,}"), " ")
        .replace(Regex("[ \\t]*\n[ \\t]*"), "\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}

/**
 * Normalisasi URL avatar dari API: null/blank -> null, path relatif
 * `/media/...` -> absolut dengan prefix [C2rRemote.SITE_URL], URL absolut
 * dikembalikan apa adanya.
 */
fun resolveAvatarUrl(avatar: String?): String? {
    val value = avatar?.trim().orEmpty()
    if (value.isBlank()) return null
    return if (value.startsWith("/")) C2rRemote.SITE_URL + value else value
}

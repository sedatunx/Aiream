package com.example.playback

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale

/**
 * Resolves `.m3u` and `.pls` playlist links into playable stream URLs while
 * passing HLS (`.m3u8`) and direct MP3/AAC/Icecast URLs straight through.
 */
object PlaylistResolver {

    fun sanitizeStreamUrl(rawUrl: String): String {
        return rawUrl.trim()
            .removeSuffix("%22")
            .removeSuffix("\"")
            .trim()
    }

    fun isHlsUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        val path = lower.substringBefore('?').substringBefore('#')
        return path.endsWith(".m3u8") || lower.contains(".m3u8?")
    }

    fun isPlaylistFile(url: String): Boolean {
        val lower = sanitizeStreamUrl(url).lowercase(Locale.ROOT)
        val path = lower.substringBefore('?').substringBefore('#')
        return path.endsWith(".pls") || path.endsWith(".m3u")
    }

    suspend fun resolve(rawUrl: String, client: OkHttpClient): String = withContext(Dispatchers.IO) {
        val clean = sanitizeStreamUrl(rawUrl)
        if (!isPlaylistFile(clean)) return@withContext clean

        runCatching {
            val req = Request.Builder()
                .url(clean)
                .header("User-Agent", "Aiream/1.0 (Android)")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext clean
                val body = resp.body?.string()?.take(16_384) ?: return@withContext clean
                parsePlaylist(body, clean) ?: clean
            }
        }.getOrDefault(clean)
    }

    private fun parsePlaylist(body: String, sourceUrl: String): String? {
        val isPls = sourceUrl.lowercase(Locale.ROOT).contains(".pls") ||
            body.contains("[playlist]", ignoreCase = true)

        val lines = body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
        if (isPls) {
            for (line in lines) {
                if (line.startsWith("File", ignoreCase = true) && line.contains('=')) {
                    val value = line.substringAfter('=').trim()
                    if (isHttpUrl(value)) return value
                }
            }
        }
        // Fallback / M3U parser
        for (line in lines) {
            if (!line.startsWith("#") && isHttpUrl(line)) {
                return line
            }
        }
        return null
    }

    private fun isHttpUrl(value: String): Boolean {
        val lower = value.lowercase(Locale.ROOT)
        return lower.startsWith("http://") || lower.startsWith("https://")
    }
}

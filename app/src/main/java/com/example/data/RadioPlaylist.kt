package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class RadioPlaylist(
    val id: String,
    val name: String,
    val stationUrls: List<String> = emptyList()
)

object PlaylistCodec {
    private const val KEY_ID = "id"
    private const val KEY_NAME = "name"
    private const val KEY_URLS = "urls"

    fun encode(playlists: List<RadioPlaylist>): String {
        val array = JSONArray()
        for (playlist in playlists) {
            val urlsArray = JSONArray()
            playlist.stationUrls.distinct().forEach { urlsArray.put(it) }
            val obj = JSONObject()
                .put(KEY_ID, playlist.id)
                .put(KEY_NAME, playlist.name)
                .put(KEY_URLS, urlsArray)
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(raw: String?): List<RadioPlaylist> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString(KEY_ID).trim()
                    val name = obj.optString(KEY_NAME).trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val urlsArray = obj.optJSONArray(KEY_URLS)
                    val urls = if (urlsArray != null) {
                        buildList(urlsArray.length()) {
                            for (j in 0 until urlsArray.length()) {
                                val url = urlsArray.optString(j).trim()
                                if (url.isNotEmpty()) add(url)
                            }
                        }.distinct()
                    } else {
                        emptyList()
                    }
                    add(RadioPlaylist(id = id, name = name, stationUrls = urls))
                }
            }
        }.getOrDefault(emptyList())
    }
}

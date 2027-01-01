package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class StationRepository(private val context: Context) {

    @Volatile
    private var cachedStations: List<RadioStation>? = null

    suspend fun getStations(): List<RadioStation> = withContext(Dispatchers.IO) {
        cachedStations?.let { return@withContext it }

        val jsonText = context.assets.open(ASSET_FILE).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val array = JSONArray(jsonText)
        val collator = turkishCollator()
        val list = ArrayList<RadioStation>(array.length())

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            val url = obj.optString("stream_url", "").trim()
            if (name.isNotEmpty() && url.isNotEmpty()) {
                list.add(RadioStation(name = name, streamUrl = url))
            }
        }

        val sorted = list.sortedWith { a, b ->
            val cmp = collator.compare(a.name, b.name)
            if (cmp != 0) cmp else a.streamUrl.compareTo(b.streamUrl)
        }
        cachedStations = sorted
        sorted
    }

    companion object {
        const val ASSET_FILE = "radyolar_tr.json"
    }
}

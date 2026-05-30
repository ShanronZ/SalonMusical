package com.shaun.salonmusical.data.remote

import android.text.Html
import com.shaun.salonmusical.BuildConfig
import com.shaun.salonmusical.data.model.Song
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Thrown when no YouTube Data API key is configured. */
class MissingApiKeyException : Exception("NO_KEY")

class YouTubeRepository {

    private val api: YouTubeApi = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(YouTubeApi::class.java)

    private val key: String get() = BuildConfig.YOUTUBE_API_KEY
    val hasApiKey: Boolean get() = key.isNotBlank()

    /** Search YouTube and return ready-to-queue songs (with durations). */
    suspend fun search(query: String): List<Song> {
        if (key.isBlank()) throw MissingApiKeyException()

        val results = api.search(query = query, apiKey = key)
        val ids = results.items.map { it.id.videoId }.filter { it.isNotBlank() }
        if (ids.isEmpty()) return emptyList()

        // One cheap extra call (1 quota unit) to get accurate durations.
        val durations: Map<String, Int> = runCatching {
            api.videoDetails(ids = ids.joinToString(","), apiKey = key)
                .items.associate { it.id to parseDuration(it.contentDetails.duration) }
        }.getOrDefault(emptyMap())

        return results.items.mapNotNull { item ->
            val vid = item.id.videoId
            if (vid.isBlank()) return@mapNotNull null
            Song(
                videoId = vid,
                title = decode(item.snippet.title),
                artist = decode(item.snippet.channelTitle),
                thumbnail = item.snippet.thumbnails.medium.url.ifBlank { thumbUrl(vid) },
                durationSec = durations[vid] ?: 0
            )
        }
    }

    /** Resolve a single video id (used by "add by link"). Falls back to a stub if no key. */
    suspend fun fetchVideo(videoId: String): Song {
        if (key.isBlank()) {
            return Song(videoId = videoId, title = "Lien YouTube", thumbnail = thumbUrl(videoId))
        }
        val item = api.videoDetails(ids = videoId, apiKey = key).items.firstOrNull()
            ?: return Song(videoId = videoId, title = "Lien YouTube", thumbnail = thumbUrl(videoId))
        return Song(
            videoId = videoId,
            title = decode(item.snippet.title),
            artist = decode(item.snippet.channelTitle),
            thumbnail = item.snippet.thumbnails.medium.url.ifBlank { thumbUrl(videoId) },
            durationSec = parseDuration(item.contentDetails.duration)
        )
    }

    private fun thumbUrl(id: String) = "https://i.ytimg.com/vi/$id/mqdefault.jpg"

    private fun decode(s: String): String =
        Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString()

    /** Parse ISO-8601 duration ("PT3M45S") into seconds (manual, avoids java.time / API 26). */
    private fun parseDuration(d: String): Int {
        val m = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").find(d) ?: return 0
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        val s = m.groupValues[3].toIntOrNull() ?: 0
        return h * 3600 + min * 60 + s
    }
}

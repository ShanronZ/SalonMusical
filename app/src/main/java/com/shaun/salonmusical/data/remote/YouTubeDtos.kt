package com.shaun.salonmusical.data.remote

// --- search endpoint ---
data class SearchResponse(val items: List<SearchItem> = emptyList())
data class SearchItem(val id: SearchId = SearchId(), val snippet: Snippet = Snippet())
data class SearchId(val videoId: String = "")

// --- videos endpoint ---
data class VideoListResponse(val items: List<VideoItem> = emptyList())
data class VideoItem(
    val id: String = "",
    val contentDetails: ContentDetails = ContentDetails(),
    val snippet: Snippet = Snippet()
)
data class ContentDetails(val duration: String = "") // ISO-8601, e.g. "PT3M45S"

// --- shared ---
data class Snippet(
    val title: String = "",
    val channelTitle: String = "",
    val thumbnails: Thumbnails = Thumbnails()
)
data class Thumbnails(
    val default: Thumb = Thumb(),
    val medium: Thumb = Thumb(),
    val high: Thumb = Thumb()
)
data class Thumb(val url: String = "")

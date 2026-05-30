package com.shaun.salonmusical.data.model

import com.google.firebase.firestore.DocumentId

/** A track in the shared queue. Platform-agnostic: we keep enough metadata
 * (title + artist + duration) so each client can find/play it on its own service. */
data class Song(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnail: String = "",
    val durationSec: Int = 0,
    val addedBy: String = "",
    val addedAt: Long = 0L
)

/** A music room. The room doc holds the shared "now playing" pointer used for loose sync. */
data class Room(
    @DocumentId val code: String = "",
    val name: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val currentSongId: String? = null,
    val isPlaying: Boolean = false,
    val startedAt: Long = 0L,   // epoch ms when the current song started playing
    val positionMs: Long = 0L   // saved position (ms) when paused
)

/** Someone who joined the room. */
data class Member(
    @DocumentId val uid: String = "",
    val name: String = "",
    val joinedAt: Long = 0L
)

package com.shaun.salonmusical.data.repository

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObject
import com.shaun.salonmusical.data.model.Member
import com.shaun.salonmusical.data.model.Room
import com.shaun.salonmusical.data.model.Song
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class RoomRepository {

    private val db = Firebase.firestore
    private val auth = Firebase.auth

    val myUid: String? get() = auth.currentUser?.uid

    suspend fun ensureSignedIn(): String {
        auth.currentUser?.let { return it.uid }
        return auth.signInAnonymously().await().user!!.uid
    }

    private fun roomDoc(code: String) = db.collection("rooms").document(code)
    private fun queueCol(code: String) = roomDoc(code).collection("queue")
    private fun memberCol(code: String) = roomDoc(code).collection("members")

    // --- room lifecycle ---

    suspend fun createRoom(name: String, displayName: String): String {
        val uid = ensureSignedIn()
        // Find a code that isn't already taken — stop as soon as a free one is found.
        var code = generateCode()
        var attempts = 0
        while (attempts++ < 5 && roomDoc(code).get().await().exists()) {
            code = generateCode()
        }
        val room = Room(
            code = code,
            name = name.ifBlank { "Salon de $displayName" },
            createdBy = uid,
            createdAt = System.currentTimeMillis()
        )
        roomDoc(code).set(room).await()
        joinAsMember(code, uid, displayName)
        return code
    }

    /** Returns true if the room exists and we joined it. */
    suspend fun joinRoom(code: String, displayName: String): Boolean {
        val uid = ensureSignedIn()
        if (!roomDoc(code).get().await().exists()) return false
        joinAsMember(code, uid, displayName)
        return true
    }

    private suspend fun joinAsMember(code: String, uid: String, displayName: String) {
        memberCol(code).document(uid)
            .set(Member(uid = uid, name = displayName, joinedAt = System.currentTimeMillis()))
            .await()
    }

    // --- queue ---

    /** Adds a song and returns its new document id. */
    suspend fun addSong(code: String, song: Song, addedBy: String): String {
        val doc = queueCol(code).document()
        doc.set(song.copy(id = doc.id, addedBy = addedBy, addedAt = System.currentTimeMillis())).await()
        return doc.id
    }

    suspend fun removeSong(code: String, songId: String) {
        queueCol(code).document(songId).delete().await()
    }

    // --- playback (the shared "now playing" pointer) ---

    suspend fun playSong(code: String, songId: String) {
        roomDoc(code).update(
            mapOf(
                "currentSongId" to songId,
                "isPlaying" to true,
                "startedAt" to System.currentTimeMillis(),
                "positionMs" to 0L
            )
        ).await()
    }

    suspend fun pause(code: String, room: Room) {
        val elapsed = (System.currentTimeMillis() - room.startedAt).coerceAtLeast(0L)
        roomDoc(code).update(mapOf("isPlaying" to false, "positionMs" to elapsed)).await()
    }

    suspend fun resume(code: String, room: Room) {
        roomDoc(code).update(
            mapOf(
                "isPlaying" to true,
                "startedAt" to (System.currentTimeMillis() - room.positionMs)
            )
        ).await()
    }

    suspend fun stop(code: String) {
        roomDoc(code).update(
            mapOf("isPlaying" to false, "currentSongId" to null, "positionMs" to 0L)
        ).await()
    }

    // --- real-time observers ---

    fun observeRoom(code: String): Flow<Room?> = callbackFlow {
        val reg = roomDoc(code).addSnapshotListener { snap, _ ->
            trySend(snap?.takeIf { it.exists() }?.toObject<Room>())
        }
        awaitClose { reg.remove() }
    }

    fun observeQueue(code: String): Flow<List<Song>> = callbackFlow {
        val reg = queueCol(code)
            .orderBy("addedAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                trySend(snap?.documents?.mapNotNull { it.toObject(Song::class.java) } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    fun observeMembers(code: String): Flow<List<Member>> = callbackFlow {
        val reg = memberCol(code).addSnapshotListener { snap, _ ->
            trySend(snap?.documents?.mapNotNull { it.toObject(Member::class.java) } ?: emptyList())
        }
        awaitClose { reg.remove() }
    }

    private fun generateCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // no easily-confused chars
        return (1..4).map { chars.random() }.joinToString("")
    }
}

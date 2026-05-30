package com.shaun.salonmusical.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Pull an 11-char YouTube video id out of a pasted link (watch / youtu.be / shorts / embed),
 * or accept a raw id. Returns null if nothing usable is found. */
fun extractVideoId(input: String): String? {
    val url = input.trim()
    val patterns = listOf(
        Regex("[?&]v=([\\w-]{11})"),
        Regex("youtu\\.be/([\\w-]{11})"),
        Regex("embed/([\\w-]{11})"),
        Regex("shorts/([\\w-]{11})")
    )
    for (p in patterns) p.find(url)?.let { return it.groupValues[1] }
    if (Regex("^[\\w-]{11}$").matches(url)) return url
    return null
}

/** Open the current track in Spotify (app if installed, else browser) via a search link. */
fun openInSpotify(context: Context, title: String, artist: String) {
    val q = Uri.encode(listOf(title, artist).filter { it.isNotBlank() }.joinToString(" "))
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/search/$q"))
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "Impossible d'ouvrir Spotify", Toast.LENGTH_SHORT).show() }
}

/** Share the room code so friends can join. */
fun shareRoomCode(context: Context, code: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Rejoins mon salon musical 🎵 Code : $code")
    }
    context.startActivity(Intent.createChooser(intent, "Partager le code"))
}

fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("code", text))
    Toast.makeText(context, "Code copié", Toast.LENGTH_SHORT).show()
}

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return ""
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

package com.shaun.salonmusical.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * Embedded YouTube player driven by the room's shared state.
 *
 * - When [videoId] changes, the new video is loaded (and seeked to the elapsed position).
 * - When [isPlaying] toggles for the same video, we play/pause and re-seek to stay aligned.
 * - [onEnded] fires when the current video finishes (the host uses it to advance the queue).
 *
 * This is best-effort "loose sync": everyone lands on the same song at roughly the same spot.
 */
@Composable
fun YouTubePlayer(
    videoId: String?,
    isPlaying: Boolean,
    startedAt: Long,
    positionMs: Long,
    onEnded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    var player by remember { mutableStateOf<YouTubePlayer?>(null) }
    var playerView by remember { mutableStateOf<YouTubePlayerView?>(null) }
    var loadedVideoId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            playerView?.let { view ->
                lifecycleOwner.lifecycle.removeObserver(view)
                view.release()
            }
        }
    }

    // React to shared state changes.
    LaunchedEffect(player, videoId, isPlaying, startedAt, positionMs) {
        val p = player ?: return@LaunchedEffect
        val vid = videoId
        if (vid.isNullOrBlank()) {
            p.pause()
            return@LaunchedEffect
        }
        val targetSeconds: Float = if (isPlaying) {
            ((System.currentTimeMillis() - startedAt).coerceAtLeast(0L)) / 1000f
        } else {
            (positionMs.coerceAtLeast(0L)) / 1000f
        }

        if (loadedVideoId != vid) {
            loadedVideoId = vid
            if (isPlaying) p.loadVideo(vid, targetSeconds) else p.cueVideo(vid, targetSeconds)
        } else {
            if (isPlaying) {
                p.seekTo(targetSeconds)
                p.play()
            } else {
                p.pause()
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            YouTubePlayerView(ctx).apply {
                enableAutomaticInitialization = false
                lifecycleOwner.lifecycle.addObserver(this)
                playerView = this
                val options = IFramePlayerOptions.Builder(ctx)
                    .controls(1)
                    .rel(0)
                    .build()
                initialize(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        player = youTubePlayer
                    }

                    override fun onStateChange(
                        youTubePlayer: YouTubePlayer,
                        state: PlayerConstants.PlayerState
                    ) {
                        if (state == PlayerConstants.PlayerState.ENDED) onEnded()
                    }
                }, true, options)
            }
        }
    )
}

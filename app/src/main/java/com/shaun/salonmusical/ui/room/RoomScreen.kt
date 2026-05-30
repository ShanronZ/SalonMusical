package com.shaun.salonmusical.ui.room

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.shaun.salonmusical.data.model.Song
import com.shaun.salonmusical.ui.components.YouTubePlayer
import com.shaun.salonmusical.util.copyToClipboard
import com.shaun.salonmusical.util.formatDuration
import com.shaun.salonmusical.util.openInSpotify
import com.shaun.salonmusical.util.shareRoomCode

@Composable
fun RoomScreen(
    code: String,
    displayName: String,
    onLeave: () -> Unit
) {
    val vm: RoomViewModel = viewModel(factory = RoomViewModelFactory(code, displayName))
    val context = LocalContext.current

    val room by vm.room.collectAsStateWithLifecycle()
    val queue by vm.queue.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()

    val current = remember(room, queue) { queue.find { it.id == room?.currentSongId } }

    var query by rememberSaveable { mutableStateOf("") }
    var showLinkDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 28.dp)
    ) {
        // Top bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onLeave) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quitter")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    room?.name ?: "Salon",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Code $code · ${members.size} ${if (members.size > 1) "membres" else "membre"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { copyToClipboard(context, code) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copier le code")
            }
            IconButton(onClick = { shareRoomCode(context, code) }) {
                Icon(Icons.Filled.Share, contentDescription = "Partager")
            }
        }

        // Now playing (player stays mounted here, outside the scrolling list)
        NowPlaying(
            current = current,
            isPlaying = room?.isPlaying == true,
            startedAt = room?.startedAt ?: 0L,
            positionMs = room?.positionMs ?: 0L,
            onEnded = vm::onSongEnded,
            onTogglePlay = vm::togglePlay,
            onSkip = vm::skipNext,
            onSpotify = { current?.let { openInSpotify(context, it.title, it.artist) } }
        )

        // Search bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (vm.hasYouTubeKey) "Chercher un son…" else "Ajoute par lien (icône) →") },
                singleLine = true,
                enabled = vm.hasYouTubeKey,
                trailingIcon = {
                    IconButton(onClick = { vm.search(query) }, enabled = vm.hasYouTubeKey) {
                        Icon(Icons.Filled.Search, contentDescription = "Chercher")
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = { showLinkDialog = true }) {
                Icon(Icons.Filled.Link, contentDescription = "Ajouter par lien")
            }
        }

        vm.searchError?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        // Scrollable list: search results then queue
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
        ) {
            if (vm.searchResults.isNotEmpty()) {
                item { SectionHeader("Résultats") }
                items(vm.searchResults, key = { it.videoId }) { song ->
                    SongRow(
                        song = song,
                        trailing = {
                            FilledIconButton(onClick = { vm.addSong(song) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Ajouter")
                            }
                        }
                    )
                }
                item {
                    TextButton(
                        onClick = { vm.clearSearch(); query = "" },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) { Text("Masquer les résultats") }
                }
            }

            item { SectionHeader("File d'attente (${queue.size})") }

            if (queue.isEmpty()) {
                item {
                    Text(
                        "Vide pour l'instant. Ajoute le premier titre !",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(queue, key = { it.id }) { song ->
                    val isCurrent = song.id == room?.currentSongId
                    SongRow(
                        song = song,
                        highlighted = isCurrent,
                        subtitle = "Ajouté par ${song.addedBy}",
                        onClick = { vm.playNow(song) },
                        leadingOverlay = { if (isCurrent) PlayingBadge() },
                        trailing = {
                            IconButton(onClick = { vm.removeFromQueue(song) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Retirer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    if (showLinkDialog) {
        var link by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Ajouter par lien YouTube") },
            text = {
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    placeholder = { Text("https://youtu.be/…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.addByUrl(link)
                    showLinkDialog = false
                }) { Text("Ajouter") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Annuler") }
            }
        )
    }
}

@Composable
private fun NowPlaying(
    current: Song?,
    isPlaying: Boolean,
    startedAt: Long,
    positionMs: Long,
    onEnded: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkip: () -> Unit,
    onSpotify: () -> Unit
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (current == null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Aucun son en cours",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            YouTubePlayer(
                videoId = current.videoId,
                isPlaying = isPlaying,
                startedAt = startedAt,
                positionMs = positionMs,
                onEnded = onEnded,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(10.dp))
            Text(
                current.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                current.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(onClick = onTogglePlay) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Lecture / pause"
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = onSkip) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Suivant")
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = onSpotify) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ouvrir dans Spotify")
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun PlayingBadge() {
    Box(
        Modifier
            .size(56.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.GraphicEq,
            contentDescription = "En cours",
            tint = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun SongRow(
    song: Song,
    subtitle: String? = null,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingOverlay: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .background(
                if (highlighted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.background
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.Center) {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            )
            leadingOverlay()
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val sub = subtitle ?: song.artist
            Row {
                Text(
                    sub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val dur = formatDuration(song.durationSec)
                if (dur.isNotBlank()) {
                    Text(
                        "  ·  $dur",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

package com.labobo.djmixer

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val Night = Color(0xFF080B14)
private val Panel = Color(0xFF11182A)
private val Cyan = Color(0xFF00D9FF)
private val Pink = Color(0xFFFF27C8)
private val Muted = Color(0xFF9BA8C5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DJMixerApp() }
    }
}

@Composable
private fun DJMixerApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val deckA = remember { ExoPlayer.Builder(context).build() }
    val deckB = remember { ExoPlayer.Builder(context).build() }
    var tracks by remember { mutableStateOf(listOf<Uri>()) }
    var names by remember { mutableStateOf(listOf<String>()) }
    var indexA by remember { mutableIntStateOf(0) }
    var indexB by remember { mutableIntStateOf(1) }
    var activeDeck by remember { mutableIntStateOf(0) }
    var autoMix by remember { mutableStateOf(false) }
    var transition by remember { mutableStateOf(false) }
    var cross by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("Add music to begin") }
    var volumeA by remember { mutableFloatStateOf(1f) }
    var volumeB by remember { mutableFloatStateOf(1f) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose { deckA.release(); deckB.release() }
    }

    fun load(player: ExoPlayer, index: Int) {
        if (tracks.isEmpty()) return
        val safe = ((index % tracks.size) + tracks.size) % tracks.size
        player.setMediaItem(MediaItem.fromUri(tracks[safe]))
        player.prepare()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            }
            tracks = uris
            names = uris.mapIndexed { i, uri -> uri.lastPathSegment?.substringAfterLast('/')?.take(34) ?: "Track ${i + 1}" }
            indexA = 0
            indexB = if (uris.size > 1) 1 else 0
            load(deckA, indexA)
            if (uris.size > 1) load(deckB, indexB)
            deckA.volume = 1f
            deckB.volume = 0f
            status = "${uris.size} tracks loaded"
        }
    }

    LaunchedEffect(autoMix, tracks.size) {
        while (isActive && autoMix && tracks.size >= 2) {
            val current = if (activeDeck == 0) deckA else deckB
            val standby = if (activeDeck == 0) deckB else deckA
            val standbyIndex = if (activeDeck == 0) indexB else indexA
            if (standby.mediaItemCount == 0) {
                if (activeDeck == 0) load(deckB, indexB) else load(deckA, indexA)
            }
            if (current.mediaItemCount > 0 && current.duration > 0) {
                val remaining = current.duration - current.currentPosition
                if (remaining <= 12000 && !transition) {
                    transition = true
                    standby.seekTo(0)
                    standby.playWhenReady = true
                    val from = if (activeDeck == 0) 1f else 0f
                    val to = 1f - from
                    for (step in 0..60) {
                        val t = step / 60f
                        val a = if (activeDeck == 0) (1f - t) else t
                        val b = 1f - a
                        deckA.volume = a
                        deckB.volume = b
                        cross = if (activeDeck == 0) t else 1f - t
                        delay(200)
                    }
                    current.pause()
                    activeDeck = 1 - activeDeck
                    val nextIndex = (standbyIndex + 1) % tracks.size
                    if (activeDeck == 0) {
                        indexA = nextIndex
                        load(deckA, indexA)
                        deckA.volume = 0f
                        deckB.volume = 1f
                    } else {
                        indexB = nextIndex
                        load(deckB, indexB)
                        deckB.volume = 0f
                        deckA.volume = 1f
                    }
                    transition = false
                    status = "Auto mix running • next track queued"
                }
            } else if (current.playbackState == Player.STATE_ENDED) {
                current.seekTo(0)
            }
            delay(300)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Pink, background = Night, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101A32), Night, Color(0xFF170D27)))).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.GraphicEq, null, tint = Cyan, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Text("DJ MIXER", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text("PRO CLUB", color = Pink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) { Icon(Icons.Default.LibraryMusic, "Add tracks", tint = Cyan) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeckCard("DECK A", names.getOrNull(indexA) ?: "No track loaded", deckA.isPlaying, Cyan, Modifier.weight(1f),
                    onPlay = { if (deckA.isPlaying) deckA.pause() else deckA.play() },
                    onCue = { deckA.seekTo(0) })
                DeckCard("DECK B", names.getOrNull(indexB) ?: "No track loaded", deckB.isPlaying, Pink, Modifier.weight(1f),
                    onPlay = { if (deckB.isPlaying) deckB.pause() else deckB.play() },
                    onCue = { deckB.seekTo(0) })
            }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AI AUTO MIX", color = Cyan, fontWeight = FontWeight.Black, fontSize = 19.sp)
                    Text(status, color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (tracks.size < 2) { picker.launch(arrayOf("audio/*")) }
                            else {
                                autoMix = !autoMix
                                if (autoMix) {
                                    indexA = 0; indexB = 1; activeDeck = 0; transition = false
                                    load(deckA, indexA); load(deckB, indexB)
                                    deckA.volume = 1f; deckB.volume = 0f
                                    deckA.play(); status = "AI auto mix is active"
                                } else {
                                    deckA.pause(); deckB.pause(); status = "Auto mix stopped"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (autoMix) Pink else Color(0xFF073C58)),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (autoMix) Icons.Default.Stop else Icons.Default.AutoAwesome, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (autoMix) "STOP AUTO MIX" else "START AI AUTO MIX", fontWeight = FontWeight.Black)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("CROSSFADER", color = Color.White, fontWeight = FontWeight.Bold)
                    Slider(value = cross, onValueChange = { cross = it; deckA.volume = (1f-it)*volumeA; deckB.volume = it*volumeB }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Cyan, inactiveTrackColor = Pink))
                    Row { Text("A", color = Cyan); Spacer(Modifier.weight(1f)); Text("B", color = Pink) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MASTER", color = Muted, fontSize = 11.sp)
                        Slider(value = (volumeA + volumeB)/2, onValueChange = { volumeA = it; volumeB = it; if (!autoMix) { deckA.volume = it*(1f-cross); deckB.volume = it*cross } }, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniControl("SYNC", Icons.Default.Sync, Modifier.weight(1f)) { status = "Tempo matching module is being prepared" }
                MiniControl("FX", Icons.Default.GraphicEq, Modifier.weight(1f)) { status = "Audio effects panel selected" }
                MiniControl("LOOP", Icons.Default.Loop, Modifier.weight(1f)) { (if (activeDeck == 0) deckA else deckB).seekTo(0) }
                MiniControl("CUE", Icons.Default.Bookmark, Modifier.weight(1f)) { (if (activeDeck == 0) deckA else deckB).seekTo(0) }
            }
            Spacer(Modifier.height(10.dp))
            Text("MUSIC LIBRARY • ${tracks.size} TRACKS", color = Color.White, fontWeight = FontWeight.Bold)
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                itemsIndexed(names) { i, name ->
                    Row(Modifier.fillMaxWidth().clickable {
                        if (i == indexA || tracks.size == 1) { indexA = i; load(deckA, i); deckA.play(); activeDeck = 0 }
                        else { indexB = i; load(deckB, i); deckB.play(); activeDeck = 1 }
                        autoMix = false
                    }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (i == indexA) "A" else if (i == indexB) "B" else "${i+1}", color = if (i == indexA) Cyan else if (i == indexB) Pink else Muted, modifier = Modifier.width(30.dp))
                        Text(name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                        Icon(Icons.Default.PlayArrow, null, tint = Muted)
                    }
                    HorizontalDivider(color = Color(0xFF27314A))
                }
            }
            Text("Dual-deck playback • Smooth volume crossfade • Local files stay on your phone", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DeckCard(title: String, track: String, playing: Boolean, accent: Color, modifier: Modifier, onPlay: () -> Unit, onCue: () -> Unit) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = accent, fontWeight = FontWeight.Black, fontSize = 12.sp)
            Box(Modifier.padding(vertical = 10.dp).size(112.dp).background(Brush.radialGradient(listOf(accent.copy(alpha=.45f), Color.Black, Color(0xFF080B14))), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(86.dp).background(Color(0xFF171C2C), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Album, null, tint = accent, modifier = Modifier.size(68.dp))
                }
                Icon(if (playing) Icons.Default.Equalizer else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Text(track, color = Color.White, fontSize = 11.sp, maxLines = 2, minLines = 2, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCue) { Icon(Icons.Default.Replay, "Cue", tint = accent) }
                IconButton(onClick = onPlay) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play", tint = accent) }
            }
        }
    }
}

@Composable
private fun MiniControl(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(vertical = 10.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null)
            Text(label, fontSize = 10.sp)
        }
    }
}

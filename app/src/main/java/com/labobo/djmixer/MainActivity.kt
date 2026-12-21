package com.labobo.djmixer

import android.net.Uri
import android.content.Context
import android.provider.OpenableColumns
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val Night = Color(0xFF070A13)
private val Panel = Color(0xFF11182B)
private val Panel2 = Color(0xFF171F35)
private val Cyan = Color(0xFF00D9FF)
private val Pink = Color(0xFFFF27C8)
private val Muted = Color(0xFF8F9AB5)
private val White = Color(0xFFF4F7FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 10, 19)
        window.navigationBarColor = android.graphics.Color.rgb(7, 10, 19)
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
    var status by remember { mutableStateOf("Add tracks to prepare your set") }
    var master by remember { mutableFloatStateOf(1f) }
    var positionA by remember { mutableLongStateOf(0L) }
    var positionB by remember { mutableLongStateOf(0L) }
    var durationA by remember { mutableLongStateOf(0L) }
    var durationB by remember { mutableLongStateOf(0L) }
    var bpmA by remember { mutableStateOf<Int?>(null) }
    var bpmB by remember { mutableStateOf<Int?>(null) }
    var bpmStatusA by remember { mutableStateOf("NOT ANALYZED") }
    var bpmStatusB by remember { mutableStateOf("NOT ANALYZED") }

    DisposableEffect(Unit) { onDispose { deckA.release(); deckB.release() } }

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
            tracks = (tracks + uris).distinct()
            names = tracks.mapIndexed { i, uri -> displayName(context, uri)?.take(42) ?: "Track ${i + 1}" }
            indexA = 0
            indexB = if (tracks.size > 1) 1 else 0
            load(deckA, indexA)
            if (tracks.size > 1) load(deckB, indexB)
            deckA.volume = 1f
            deckB.volume = 0f
            cross = 0f
            status = "${tracks.size} tracks in your library"
        }
    }

    LaunchedEffect(tracks, indexA, indexB) {
        bpmA = null
        bpmB = null
        if (tracks.isNotEmpty()) {
            bpmStatusA = "ANALYZING"
            bpmA = BpmAnalyzer.analyze(context, tracks[indexA.coerceIn(tracks.indices)])
            bpmStatusA = if (bpmA != null) "ANALYZED" else "NOT FOUND"
        }
        if (tracks.size > 1) {
            bpmStatusB = "ANALYZING"
            bpmB = BpmAnalyzer.analyze(context, tracks[indexB.coerceIn(tracks.indices)])
            bpmStatusB = if (bpmB != null) "ANALYZED" else "NOT FOUND"
        }
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            positionA = deckA.currentPosition.coerceAtLeast(0L)
            positionB = deckB.currentPosition.coerceAtLeast(0L)
            durationA = deckA.duration.takeIf { it > 0 } ?: 0L
            durationB = deckB.duration.takeIf { it > 0 } ?: 0L
            delay(250)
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
                val fadeDuration = minOf(12000L, (current.duration / 3).coerceAtLeast(2500L))
                if (remaining <= fadeDuration && !transition) {
                    transition = true
                    standby.seekTo(0)
                    standby.playWhenReady = true
                    for (step in 0..60) {
                        val t = step / 60f
                        val a = if (activeDeck == 0) 1f - t else t
                        val b = 1f - a
                        deckA.volume = a * master
                        deckB.volume = b * master
                        cross = t
                        delay(200)
                    }
                    current.pause()
                    activeDeck = 1 - activeDeck
                    val nextIndex = (standbyIndex + 1) % tracks.size
                    if (activeDeck == 0) {
                        indexA = nextIndex; load(deckA, indexA); deckA.volume = 0f; deckB.volume = master
                    } else {
                        indexB = nextIndex; load(deckB, indexB); deckB.volume = 0f; deckA.volume = master
                    }
                    transition = false
                    status = "Automatic transition complete"
                }
            } else if (current.playbackState == Player.STATE_ENDED) current.seekTo(0)
            delay(300)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Pink, background = Night, surface = Panel)) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF101A32), Night, Color(0xFF170D27))))
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.GraphicEq, null, tint = Cyan, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(9.dp))
                Column {
                    Text("DJ MIXER", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                    Text("DUAL DECK PERFORMANCE", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("PRO CLUB", color = Pink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Default.LibraryMusic, "Add tracks", tint = Cyan)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeckCard("DECK A", names.getOrNull(indexA) ?: "Load a track", deckA.isPlaying, Cyan,
                    positionA, durationA, bpmA, bpmStatusA, Modifier.weight(1f),
                    onPlay = { if (deckA.isPlaying) deckA.pause() else { deckA.play(); activeDeck = 0 } },
                    onCue = { deckA.seekTo(0) },
                    onSeek = { if (durationA > 0) deckA.seekTo((durationA * it).toLong()) })
                DeckCard("DECK B", names.getOrNull(indexB) ?: "Load a track", deckB.isPlaying, Pink,
                    positionB, durationB, bpmB, bpmStatusB, Modifier.weight(1f),
                    onPlay = { if (deckB.isPlaying) deckB.pause() else { deckB.play(); activeDeck = 1 } },
                    onCue = { deckB.seekTo(0) },
                    onSeek = { if (durationB > 0) deckB.seekTo((durationB * it).toLong()) })
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, tint = Cyan, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("AUTO MIX", color = White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(Modifier.weight(1f))
                        Surface(color = if (autoMix) Color(0xFF123D43) else Panel2, shape = CircleShape) {
                            Text(if (autoMix) "ACTIVE" else "READY", color = if (autoMix) Cyan else Muted, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(status, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (tracks.size < 2) picker.launch(arrayOf("audio/*"))
                            else {
                                autoMix = !autoMix
                                if (autoMix) {
                                    indexA = 0; indexB = 1; activeDeck = 0; transition = false
                                    load(deckA, indexA); load(deckB, indexB)
                                    deckA.volume = master; deckB.volume = 0f
                                    deckA.play(); status = "Auto mix running • basic volume crossfade"
                                } else {
                                    deckA.pause(); deckB.pause(); status = "Auto mix stopped"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (autoMix) Color(0xFF4A173E) else Color(0xFF073F59)),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Icon(if (autoMix) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (autoMix) "STOP AUTO MIX" else "START AUTO MIX", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                    Text("PCM BPM analysis enabled • automatic beat alignment is still in development", color = Muted, fontSize = 9.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("MIX CONSOLE", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("A", color = Cyan, fontWeight = FontWeight.Black)
                        Slider(value = cross, onValueChange = {
                            cross = it
                            deckA.volume = (1f - it) * master
                            deckB.volume = it * master
                        }, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = White, activeTrackColor = Pink, inactiveTrackColor = Color(0xFF28334D)))
                        Text("B", color = Pink, fontWeight = FontWeight.Black)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MASTER", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Slider(value = master, onValueChange = {
                            master = it
                            if (!autoMix) { deckA.volume = (1f - cross) * it; deckB.volume = cross * it }
                        }, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan))
                        Text("${(master * 100).toInt()}%", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ConsoleButton("SYNC", Icons.Default.Sync, Cyan, Modifier.weight(1f)) {
                    val sourceBpm = if (activeDeck == 0) bpmA else bpmB
                    val targetBpm = if (activeDeck == 0) bpmB else bpmA
                    if (sourceBpm == null || targetBpm == null) {
                        status = "Analyze both tracks before tempo sync"
                    } else {
                        val speed = (targetBpm.toFloat() / sourceBpm.toFloat()).coerceIn(0.92f, 1.08f)
                        (if (activeDeck == 0) deckA else deckB).playbackParameters = PlaybackParameters(speed, 1f)
                        status = "Tempo matched at " + (sourceBpm * speed).toInt() + " BPM • beat phase is not aligned"
                    }
                }
                ConsoleButton("FX", Icons.Default.GraphicEq, Pink, Modifier.weight(1f)) { status = "Audio FX engine is in development" }
                ConsoleButton("LOOP", Icons.Default.Loop, Cyan, Modifier.weight(1f)) { (if (activeDeck == 0) deckA else deckB).let { it.seekTo(0); status = "Deck restarted" } }
                ConsoleButton("CUE", Icons.Default.Bookmark, Pink, Modifier.weight(1f)) { (if (activeDeck == 0) deckA else deckB).seekTo(0) }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("MUSIC LIBRARY", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${tracks.size} TRACKS • LOCAL FILES", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
                FilledTonalIconButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Default.Add, "Add music", tint = Cyan)
                }
            }
            Spacer(Modifier.height(6.dp))
            if (names.isEmpty()) {
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.QueueMusic, null, tint = Muted, modifier = Modifier.size(32.dp))
                        Text("Your music will appear here", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                        Text("Tap + to add audio files", color = Muted, fontSize = 10.sp)
                    }
                }
            } else {
                names.forEachIndexed { i, name ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (i == indexA || i == indexB) Panel2 else Color.Transparent)
                            .clickable {
                                if (activeDeck == 0) { indexA = i; load(deckA, i); deckA.play() }
                                else { indexB = i; load(deckB, i); deckB.play() }
                                autoMix = false
                            }.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, null, tint = if (i == indexA) Cyan else if (i == indexB) Pink else Muted)
                        Spacer(Modifier.width(10.dp))
                        Text(name, color = White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        Text(if (i == indexA) "A" else if (i == indexB) "B" else "${i + 1}", color = if (i == indexA) Cyan else if (i == indexB) Pink else Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("DUAL DECK • LOCAL AUDIO • MANUAL CROSSFADE", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DeckCard(
    title: String, track: String, playing: Boolean, accent: Color,
    position: Long, duration: Long, bpm: Int?, bpmStatus: String, modifier: Modifier,
    onPlay: () -> Unit, onCue: () -> Unit, onSeek: (Float) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = title)
    val rotation by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "recordRotation"
    )
    Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = modifier.shadow(10.dp, RoundedCornerShape(22.dp))) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(accent, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(title, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(13.dp))
            Box(Modifier.size(126.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.Black, radius = size.minDimension / 2)
                    drawCircle(Color(0xFF20283D), radius = size.minDimension * .42f)
                    drawCircle(Color(0xFF080B14), radius = size.minDimension * .35f)
                    for (ring in 1..5) drawCircle(Color(0xFF30384B).copy(alpha = .55f), radius = size.minDimension * (.16f + ring * .035f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
                    val angle = Math.toRadians(rotation.toDouble())
                    drawLine(accent.copy(alpha = .75f), center, Offset(center.x + kotlin.math.cos(angle).toFloat() * size.minDimension * .37f, center.y + kotlin.math.sin(angle).toFloat() * size.minDimension * .37f), 2.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(accent, radius = size.minDimension * .29f)
                }
                Surface(color = Color(0xFF101827), shape = CircleShape, modifier = Modifier.size(39.dp).clickable { onPlay() }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = White, modifier = Modifier.size(26.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(track, color = White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
            Spacer(Modifier.height(7.dp))
            Text(if (bpm != null) "$bpm BPM" else bpmStatus, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            WaveStrip(accent, playing, Modifier.fillMaxWidth().height(27.dp))
            Slider(
                value = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                onValueChange = onSeek,
                enabled = duration > 0,
                modifier = Modifier.height(26.dp),
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color(0xFF30384B))
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                Text(timeLabel(position), color = Muted, fontSize = 9.sp)
                IconButton(onClick = onCue, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Replay, "Restart deck", tint = accent, modifier = Modifier.size(19.dp)) }
                IconButton(onClick = onPlay, modifier = Modifier.size(32.dp)) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play deck", tint = accent, modifier = Modifier.size(21.dp)) }
                Text(timeLabel(duration), color = Muted, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun WaveStrip(accent: Color, playing: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(0f, 6.28f, infiniteRepeatable(tween(if (playing) 700 else 2600), RepeatMode.Restart), label = "phase")
    Canvas(modifier) {
        val bars = 36
        val gap = 2.dp.toPx()
        val barWidth = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val wave = kotlin.math.abs(kotlin.math.sin(i * .48f + phase))
            val envelope = .22f + .78f * kotlin.math.abs(kotlin.math.sin(i * .19f + 1.2f))
            val h = size.height * (.12f + .82f * wave * envelope) * if (playing) 1f else .55f
            val x = i * (barWidth + gap)
            drawLine(accent.copy(alpha = .45f + .55f * wave), Offset(x + barWidth / 2, (size.height - h) / 2), Offset(x + barWidth / 2, (size.height + h) / 2), barWidth, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun ConsoleButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(color = Panel, contentColor = tint, shape = RoundedCornerShape(15.dp), modifier = modifier.height(72.dp).clickable { onClick() }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, modifier = Modifier.size(23.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

private fun timeLabel(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val total = ms / 1000
    return "%02d:%02d".format(total / 60, total % 60)
}


private fun displayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) { null }
}

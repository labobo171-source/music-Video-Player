package ir.player.musicvideo

import android.content.Intent
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MusicVideoApp() }
    }
}

private data class Track(val uri: Uri, val name: String, val video: Boolean)

@Composable
private fun MusicVideoApp() {
    val context = LocalContext.current
    var page by remember { mutableStateOf(false) }
    var season by remember { mutableStateOf("بهار") }
    var track by remember { mutableStateOf<Track?>(null) }
    var playing by remember { mutableStateOf(false) }
    var favorite by remember { mutableStateOf(false) }
    var surround by remember { mutableStateOf(false) }
    var speakers by remember { mutableStateOf(false) }
    var treble by remember { mutableStateOf(false) }
    var crystal by remember { mutableStateOf(false) }
    var clock by remember { mutableStateOf("") }

    val player = remember { ExoPlayer.Builder(context).build() }
    var loudness by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var virtualizer by remember { mutableStateOf<Virtualizer?>(null) }
    var equalizer by remember { mutableStateOf<Equalizer?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "فایل انتخاب‌شده"
            track = Track(uri, name, page)
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.playWhenReady = true
            playing = true
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
            loudness?.release()
            virtualizer?.release()
            equalizer?.release()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            clock = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }

    LaunchedEffect(player.audioSessionId) {
        if (player.audioSessionId != 0) {
            loudness = runCatching { LoudnessEnhancer(player.audioSessionId).apply { enabled = true; setTargetGain(500) } }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, player.audioSessionId).apply { enabled = false; setStrength(1000) } }.getOrNull()
            equalizer = runCatching { Equalizer(0, player.audioSessionId).apply { enabled = true } }.getOrNull()
        }
    }

    LaunchedEffect(surround, speakers, treble, crystal) {
        virtualizer?.let { fx ->
            runCatching {
                fx.enabled = surround || speakers
                fx.setStrength(if (surround || speakers) 1000 else 0)
            }
        }
        equalizer?.let { eq ->
            runCatching {
                val bands = eq.numberOfBands.toInt()
                for (i in 0 until bands) {
                    val range = eq.getBandFreqRange(i.toShort())
                    val isTrebleBand = range[0] >= 4000
                    val boost = when {
                        treble && isTrebleBand -> 800
                        crystal && isTrebleBand -> 400
                        else -> 0
                    }
                    eq.setBandLevel(i.toShort(), boost.toShort())
                }
            }
        }
        loudness?.let { runCatching { it.setTargetGain(if (crystal) 900 else 500) } }
    }

    val seasonBackground = when (season) {
        "تابستان" -> listOf(Color(0xFF593D19), Color(0xFF162C45))
        "پاییز" -> listOf(Color(0xFF67351D), Color(0xFF20182A))
        "زمستان" -> listOf(Color(0xFF244A68), Color(0xFF101A32))
        else -> listOf(Color(0xFF174A46), Color(0xFF171E35))
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF42D9FF), secondary = Color(0xFFFFC857))) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(seasonBackground)).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, null, tint = Color(0xFF42D9FF), modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AURORA PLAYER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    Text("موزیک و فیلم پلیر", color = Color.LightGray, fontSize = 12.sp)
                }
                Icon(Icons.Default.Headphones, null, tint = Color.White)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !page, onClick = { page = false }, label = { Text("موسیقی") })
                FilterChip(selected = page, onClick = { page = true }, label = { Text("ویدئو") })
                Spacer(Modifier.weight(1f))
                Text(clock, color = Color(0xFF42D9FF), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Card(Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = Color(0xCC111A30)), shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (page) "پخش‌کننده ویدئو" else "پخش‌کننده موسیقی", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().weight(1f).background(Brush.linearGradient(listOf(Color(0xFF173B66), Color(0xFF472B69))), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                        Icon(if (page) Icons.Default.Movie else Icons.Default.Album, null, tint = Color.White, modifier = Modifier.size(76.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(track?.name ?: "فایلی انتخاب نشده است", color = Color.White, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { favorite = !favorite }) {
                            Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (favorite) Color.Red else Color.White)
                        }
                        IconButton(onClick = {
                            track?.let {
                                val send = Intent(Intent.ACTION_SEND).apply { type = if (it.video) "video/*" else "audio/*"; putExtra(Intent.EXTRA_STREAM, it.uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                                context.startActivity(Intent.createChooser(send, "اشتراک‌گذاری"))
                            }
                        }) { Icon(Icons.Default.Share, null, tint = Color.White) }
                        IconButton(onClick = { player.seekToPreviousMediaItem() }) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
                        IconButton(onClick = {
                            if (player.isPlaying) player.pause() else player.play()
                        }) { Icon(if (playing) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled, null, tint = Color(0xFF42D9FF), modifier = Modifier.size(46.dp)) }
                        IconButton(onClick = { player.seekToNextMediaItem() }) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
                    }
                    Button(onClick = { picker.launch(arrayOf(if (page) "video/*" else "audio/*")) }) {
                        Icon(Icons.Default.FolderOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (page) "انتخاب ویدئو" else "انتخاب موسیقی")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("تقویم قمری و انیمیشن فصلی در مرحله تکمیلی", color = Color.LightGray, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("پوسته چهار فصل", color = Color.White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("بهار", "تابستان", "پاییز", "زمستان").forEach { s ->
                    FilterChip(selected = season == s, onClick = { season = s }, label = { Text(s, fontSize = 11.sp) })
                }
            }
            Text("افکت‌های صوتی (بسته به سخت‌افزار گوشی)", color = Color.White, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FilterChip(selected = surround, onClick = { surround = !surround }, label = { Text("3D Surround") })
                FilterChip(selected = speakers, onClick = { speakers = !speakers }, label = { Text("3D Speakers") })
                FilterChip(selected = treble, onClick = { treble = !treble }, label = { Text("تقویت زیر") })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = crystal, onCheckedChange = { crystal = it })
                Text("Crystal Audio · Smart Mix", color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

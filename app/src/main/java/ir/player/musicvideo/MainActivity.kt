package ir.player.musicvideo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MusicVideoApp() }
    }
}

@Composable
private fun MusicVideoApp() {
    var page by remember { mutableStateOf("music") }
    var season by remember { mutableStateOf("بهار") }
    val bg = Brush.verticalGradient(listOf(Color(0xFF10152B), Color(0xFF080B14)))
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF42D9FF), secondary = Color(0xFFFFC857))) {
        Column(Modifier.fillMaxSize().background(bg).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GraphicEq, null, tint = Color(0xFF42D9FF), modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AURORA PLAYER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    Text("موزیک و فیلم پلیر", color = Color.LightGray, fontSize = 12.sp)
                }
                Icon(Icons.Default.Settings, null, tint = Color.White)
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("music" to "موسیقی", "video" to "ویدئو").forEach { (key, title) ->
                    FilterChip(selected = page == key, onClick = { page = key }, label = { Text(title) })
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF171E35), RoundedCornerShape(28.dp)).padding(18.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (page == "music") "پخش‌کننده موسیقی" else "پخش‌کننده ویدئو", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(18.dp))
                    Box(Modifier.fillMaxWidth().height(190.dp).background(Brush.linearGradient(listOf(Color(0xFF173B66), Color(0xFF472B69))), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                        Icon(if (page == "music") Icons.Default.Album else Icons.Default.Movie, null, tint = Color.White, modifier = Modifier.size(88.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("هنوز فایلی انتخاب نشده است", color = Color.LightGray)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { /* Media picker is added in the next implementation step */ }) {
                        Icon(Icons.Default.FolderOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text("انتخاب فایل")
                    }
                    Spacer(Modifier.height(22.dp))
                    Text("پوسته چهار فصل", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("بهار", "تابستان", "پاییز", "زمستان").forEach {
                            FilterChip(selected = season == it, onClick = { season = it }, label = { Text(it) })
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("ساعت دیجیتال", color = Color.LightGray)
                    Text("۲۰:۴۳", color = Color(0xFF42D9FF), fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text("تقویم هجری قمری در مرحله بعد افزوده می‌شود", color = Color.Gray, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("صدا و افکت‌ها", color = Color.White, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("3D Surround", "3D Speakers", "Crystal Audio").forEach {
                    Surface(color = Color(0xFF202A45), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Text(it, color = Color(0xFF42D9FF), fontSize = 11.sp, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

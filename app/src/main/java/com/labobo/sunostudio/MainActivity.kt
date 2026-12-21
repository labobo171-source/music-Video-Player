package com.labobo.sunostudio

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF090812)
private val Panel = Color(0xFF171426)
private val Violet = Color(0xFF9B72FF)
private val Pink = Color(0xFFFF68B5)
private val Muted = Color(0xFFAAA4BD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SunoStudioApp() }
    }
}

@Composable
private fun SunoStudioApp() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("suno_library", android.content.Context.MODE_PRIVATE) }
    var importedSongs by remember { mutableStateOf(preferences.getStringSet("songs", emptySet())?.toList() ?: emptyList()) }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val updated = (importedSongs + uri.toString()).distinct()
            importedSongs = updated
            preferences.edit().putStringSet("songs", updated.toSet()).apply()
        }
    }
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Pop") }
    var language by remember { mutableStateOf("فارسی") }
    var vocal by remember { mutableStateOf("آواز با خواننده") }
    var title by remember { mutableStateOf("") }
    val styles = listOf("Pop", "Rap", "Rock", "EDM", "House", "Cinematic", "Persian")
    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Violet, secondary = Pink
    )) {
        Column(
            Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(Brush.linearGradient(listOf(Violet, Pink)), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, null, tint = Color.White, modifier = Modifier.size(27.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("SUNO STUDIO", color = Color.White, fontWeight = FontWeight.Black, fontSize = 21.sp, letterSpacing = 1.5.sp)
                    Text("AI MUSIC CREATION", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Icon(Icons.Default.AccountCircle, null, tint = Muted, modifier = Modifier.size(28.dp))
            }

            Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF30204E), Color(0xFF171326), Color(0xFF311A3B))), RoundedCornerShape(24.dp)).padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Turn your ideas into music", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("از یک ایده ساده، آهنگی با شعر، ملودی و خواننده بساز.", color = Color(0xFFD8CFEF), fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TEXT TO SONG", "AI VOCALS", "PERSIAN + ENGLISH").forEach {
                            Text(it, color = Color.White, fontSize = 8.sp, modifier = Modifier.border(1.dp, Color(0x665F4E83), CircleShape).padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    }
                }
            }

            SectionTitle("CREATE YOUR SONG", "Describe the sound you imagine")
            OutlinedTextField(
                value = prompt, onValueChange = { prompt = it },
                modifier = Modifier.fillMaxWidth().height(142.dp),
                placeholder = { Text("مثلاً: یک آهنگ پاپ احساسی فارسی با پیانو، درام مدرن و صدای مردانه...", color = Muted) },
                colors = fieldColors(), shape = RoundedCornerShape(18.dp)
            )
            Text("MUSIC STYLE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            FlowChips(styles, style) { style = it }
            SectionTitle("LANGUAGE", "زبان شعر و خوانندگی")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChoiceCard("فارسی", language == "فارسی", Modifier.weight(1f)) { language = "فارسی" }
                ChoiceCard("English", language == "English", Modifier.weight(1f)) { language = "English" }
            }
            SectionTitle("VOCAL", "نوع اجرای آهنگ")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChoiceCard("با خواننده", vocal == "آواز با خواننده", Modifier.weight(1f)) { vocal = "آواز با خواننده" }
                ChoiceCard("بی‌کلام", vocal == "Instrumental", Modifier.weight(1f)) { vocal = "Instrumental" }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("نام آهنگ (اختیاری)", color = Muted) }, colors = fieldColors(), shape = RoundedCornerShape(14.dp), singleLine = true)
            Button(
                onClick = {
                    val requestText = buildString {
                        append(prompt.trim())
                        append("\\nStyle: ").append(style)
                        append("\\nLyrics language: ").append(language)
                        append("\\nVocal: ").append(if (vocal == "Instrumental") "Instrumental" else "Sung vocals")
                        if (title.isNotBlank()) append("\\nSong title: ").append(title.trim())
                    }
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Suno Studio prompt", requestText))
                    android.widget.Toast.makeText(context, "مشخصات آهنگ کپی شد؛ در موتور ACE-Step جای‌گذاری کن.", android.widget.Toast.LENGTH_LONG).show()
                    context.startActivity(Intent(context, AceStepActivity::class.java))
                },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)
            ) {
                Icon(Icons.Default.AutoAwesome, null)
                Spacer(Modifier.width(9.dp))
                Text("GENERATE MUSIC • IN APP", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Text("موتور ACE-Step 1.5 در همین برنامه باز می‌شود. حساب رایگان Hugging Face برای سهمیه روزانه بیشتر لازم است؛ محدودیت GPU را خود سرویس اعمال می‌کند. پس از تولید، فایل را دانلود و از بخش واردکردن به کتابخانه اضافه کن.", color = Muted, fontSize = 11.sp)
            OutlinedButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.LibraryAdd, null)
                Spacer(Modifier.width(8.dp))
                Text("IMPORT GENERATED AUDIO")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("YOUR LIBRARY", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("${importedSongs.size} TRACKS", color = Muted, fontSize = 10.sp)
            }
            Box(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(22.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.LibraryMusic, null, tint = Violet, modifier = Modifier.size(34.dp))
                    Text(if (importedSongs.isEmpty()) "هنوز آهنگی وارد نکرده‌ای" else "آهنگ‌های واردشده", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("پس از ساخت آهنگ در سایت، فایل صوتی را از اینجا وارد کن.", color = Muted, fontSize = 11.sp)
                }
            }
            importedSongs.forEach { rawUri ->
                val songUri = Uri.parse(rawUri)
                val displayName = remember(rawUri) {
                    var name = "Audio file"
                    context.contentResolver.query(songUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) name = cursor.getString(0) ?: name
                    }
                    name
                }
                Surface(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(songUri, "audio/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                }, color = Panel, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MusicNote, null, tint = Violet)
                        Spacer(Modifier.width(10.dp))
                        Text(displayName, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                        Icon(Icons.Default.PlayArrow, null, tint = Pink)
                    }
                }
            }
            Text("Suno Studio • Android", color = Color(0xFF625C73), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp))
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Text(subtitle, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun FlowChips(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { item ->
                    val active = item == selected
                    Surface(onClick = { onSelect(item) }, color = if (active) Violet.copy(alpha = .24f) else Panel,
                        shape = CircleShape, modifier = Modifier.weight(1f).border(1.dp, if (active) Violet else Color(0xFF332D45), CircleShape)) {
                        Text(item, color = if (active) Color.White else Muted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp))
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ChoiceCard(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, color = if (active) Violet.copy(alpha = .20f) else Panel,
        shape = RoundedCornerShape(14.dp), modifier = modifier.border(1.dp, if (active) Violet else Color(0xFF342E46), RoundedCornerShape(14.dp))) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Violet, unfocusedBorderColor = Color(0xFF39334B),
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    cursorColor = Pink
)

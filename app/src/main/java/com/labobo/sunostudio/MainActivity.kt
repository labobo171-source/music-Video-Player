package com.labobo.sunostudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("Pop") }
    var language by remember { mutableStateOf("فارسی") }
    var vocal by remember { mutableStateOf("آواز با خواننده") }
    var title by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("برای ساخت آهنگ، توضیحاتت را وارد کن.") }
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
                onClick = { notice = if (prompt.isBlank()) "ابتدا توضیح آهنگ را بنویس." else "رابط آماده است؛ برای تولید واقعی باید موتور هوش مصنوعی ابری و کلید امن سرور متصل شود." },
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)
            ) {
                Icon(Icons.Default.AutoAwesome, null)
                Spacer(Modifier.width(9.dp))
                Text("CREATE SONG", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Text(notice, color = Muted, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("YOUR LIBRARY", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("0 TRACKS", color = Muted, fontSize = 10.sp)
            }
            Box(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(22.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.LibraryMusic, null, tint = Violet, modifier = Modifier.size(34.dp))
                    Text("هنوز آهنگی نساخته‌ای", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("آهنگ‌های تولیدشده اینجا ذخیره می‌شوند.", color = Muted, fontSize = 11.sp)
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

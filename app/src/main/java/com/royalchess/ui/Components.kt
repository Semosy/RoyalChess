package com.royalchess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.royalchess.GameViewModel
import com.royalchess.Mode
import kotlin.math.roundToInt
import kotlin.random.Random

val INK_ON_GOLD = Color(0xFF14110A)

@Composable
fun Pill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(if (filled) accent else Color.White.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = if (filled) 0f else 0.45f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (filled) INK_ON_GOLD else INK, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun Sheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF141F1E)) {
            Column(
                Modifier.padding(22.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(title, color = INK, fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
                content()
            }
        }
    }
}

@Composable
fun Label(text: String) = Text(text, color = INK_DIM, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

fun levelName(l: Int, ar: Boolean): String = LEVEL_NAMES[l.coerceIn(1, 10) - 1].let { if (ar) it.second else it.first }

@Composable
private fun ThemeCard(t: BoardTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ar = LocalArabic.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = if (selected) 0.10f else 0.04f))
            .border(if (selected) 2.dp else 1.dp, if (selected) t.accent else Color.White.copy(alpha = 0.12f), shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.clip(RoundedCornerShape(6.dp))) {
            repeat(4) { i ->
                Box(Modifier.size(width = 22.dp, height = 22.dp).background(if (i % 2 == 0) t.light else t.dark))
            }
        }
        Text(if (ar) t.nameAr else t.nameEn, color = INK, fontSize = 13.sp)
    }
}

@Composable
fun LookDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    val ar = vm.arabic
    val accent = themeById(vm.themeId).accent
    Sheet(tr("Look & settings", "الشكل والإعدادات"), onDismiss) {
        Label(tr("Board style", "نمط الرقعة"))
        THEMES.chunked(2).forEach { rowThemes ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowThemes.forEach { t ->
                    ThemeCard(t, t.id == vm.themeId, { vm.chooseTheme(t.id) }, Modifier.weight(1f))
                }
            }
        }
        Label(tr("View", "زاوية الرؤية"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("2D" to "2D", "2.5D" to "2.5D", "3D" to "3D").forEachIndexed { i, (en, a) ->
                Pill(if (ar) a else en, accent, filled = vm.viewMode == i) { vm.chooseView(i) }
            }
        }
        Label(tr("Language", "اللغة"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("العربية", accent, filled = vm.arabic) { vm.chooseArabic(true) }
            Pill("English", accent, filled = !vm.arabic) { vm.chooseArabic(false) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("Coach preview", "معاينة المدرّب"), color = INK, fontSize = 15.sp)
            Switch(
                vm.coach, { vm.chooseCoach(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = INK_ON_GOLD),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("Sound", "الصوت"), color = INK, fontSize = 15.sp)
            Switch(
                vm.sound, { vm.chooseSound(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = INK_ON_GOLD),
            )
        }
        Label(tr("Bot level: ", "مستوى البوت: ") + vm.level + " · " + levelName(vm.level, ar))
        Slider(
            vm.level.toFloat(), { vm.chooseLevel(it.roundToInt()) }, valueRange = 1f..10f, steps = 8,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
    }
}

@Composable
fun NewGameDialog(vm: GameViewModel, mode: Mode, onStart: () -> Unit, onDismiss: () -> Unit) {
    val ar = vm.arabic
    val accent = themeById(vm.themeId).accent
    var side by remember { mutableIntStateOf(0) } // 0 white, 1 black, 2 random
    Sheet(if (mode == Mode.VS_BOT) tr("Play the bot", "العب ضد البوت") else tr("Two players", "لاعبان"), onDismiss) {
        if (mode == Mode.VS_BOT) {
            Label(tr("You play", "تلعب بـ"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(tr("White", "الأبيض"), accent, filled = side == 0) { side = 0 }
                Pill(tr("Black", "الأسود"), accent, filled = side == 1) { side = 1 }
                Pill(tr("Random", "عشوائي"), accent, filled = side == 2) { side = 2 }
            }
            Label(tr("Level: ", "المستوى: ") + vm.level + " · " + levelName(vm.level, ar))
            Slider(
                vm.level.toFloat(), { vm.chooseLevel(it.roundToInt()) }, valueRange = 1f..10f, steps = 8,
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Coach preview", "معاينة المدرّب"), color = INK, fontSize = 15.sp)
                    Text(
                        tr("See the bot's likely replies before you commit", "شوف ردود البوت المحتملة قبل ما تأكّد حركتك"),
                        color = INK_DIM, fontSize = 12.sp,
                    )
                }
                Switch(
                    vm.coach, { vm.chooseCoach(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = INK_ON_GOLD),
                )
            }
        } else {
            Text(tr("Pass the phone between turns. Flip the board any time.", "مرّروا الجوال بين الدور والدور. بتقدروا تقلبوا الرقعة بأي وقت."), color = INK_DIM, fontSize = 14.sp)
        }
        Pill(tr("Start game", "ابدأ اللعب"), accent, Modifier.fillMaxWidth(), filled = true) {
            val white = when (side) { 0 -> true; 1 -> false; else -> Random.nextBoolean() }
            vm.newGame(mode, white)
            onStart()
        }
    }
}

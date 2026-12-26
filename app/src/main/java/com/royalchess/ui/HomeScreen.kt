package com.royalchess.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.royalchess.GameViewModel
import com.royalchess.Mode
import com.royalchess.chess.Position

@Composable
fun HomeScreen(vm: GameViewModel, onPlay: () -> Unit, onGuide: () -> Unit) {
    val theme = themeById(vm.themeId)
    var dialog by remember { mutableStateOf<Mode?>(null) }
    var showLook by remember { mutableStateOf(false) }
    val showcase = remember { Position.start() }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Pill(if (vm.arabic) "English" else "العربية", theme.accent) { vm.chooseArabic(!vm.arabic) }
                Box(Modifier.padding(start = 8.dp)) { Pill(tr("Look", "الشكل"), theme.accent) { showLook = true } }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    tr("Royal Chess", "الشطرنج الملكي"), color = INK, fontSize = 38.sp,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    tr("Learn from zero. The bot grows with you.", "تعلّم من الصفر. والبوت بيكبر معك."),
                    color = INK_DIM, fontSize = 15.sp,
                )
            }
            BoardView(
                position = showcase, theme = theme, tilt = 0.85f, showCoords = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Pill(tr("Play the bot", "العب ضد البوت"), theme.accent, Modifier.fillMaxWidth(), filled = true) { dialog = Mode.VS_BOT }
            if (vm.hasGame) {
                Pill(tr("Continue game", "كمّل المباراة"), theme.accent, Modifier.fillMaxWidth()) { onPlay() }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill(tr("Two players", "لاعبان"), theme.accent, Modifier.weight(1f)) { dialog = Mode.TWO_PLAYERS }
                Pill(tr("Piece guide", "دليل القطع"), theme.accent, Modifier.weight(1f)) { onGuide() }
            }
            Text(tr("Coming next", "قريباً"), color = INK_DIM, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(tr("Puzzles", "تمارين"), theme.accent, enabled = false) {}
                Pill(tr("Openings", "افتتاحيات"), theme.accent, enabled = false) {}
                Pill(tr("Progress", "تقدّمي"), theme.accent, enabled = false) {}
            }
        }
    }

    dialog?.let { m ->
        NewGameDialog(vm, m, onStart = { dialog = null; onPlay() }, onDismiss = { dialog = null })
    }
    if (showLook) LookDialog(vm) { showLook = false }
}

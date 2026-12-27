package com.royalchess.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.royalchess.GameViewModel
import com.royalchess.chess.Mate
import com.royalchess.chess.Move
import com.royalchess.chess.PUZZLES
import com.royalchess.chess.Position
import com.royalchess.chess.QUEEN
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun uciMove(s: String) = Move((s[1] - '1') * 8 + (s[0] - 'a'), (s[3] - '1') * 8 + (s[2] - 'a'))

@Composable
fun PuzzleScreen(vm: GameViewModel, onBack: () -> Unit) {
    val theme = themeById(vm.themeId)
    val ar = vm.arabic
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tilt by animateFloatAsState(
        when (vm.viewMode) { 0 -> 0f; 1 -> 0.55f; else -> 1f },
        tween(650, easing = FastOutSlowInEasing), label = "tilt",
    )
    val scope = rememberCoroutineScope()
    var idx by remember { mutableIntStateOf(PUZZLES.indices.firstOrNull { it !in vm.solved } ?: 0) }
    val puzzle = PUZZLES[idx]

    var pos by remember(idx) { mutableStateOf(Position.fromFen(puzzle.fen)) }
    var selected by remember(idx) { mutableIntStateOf(-1) }
    var targets by remember(idx) { mutableStateOf<Set<Int>>(emptySet()) }
    var anim by remember(idx) { mutableStateOf<MoveAnim?>(null) }
    var last by remember(idx) { mutableStateOf<Move?>(null) }
    var message by remember(idx) { mutableStateOf<String?>(null) }
    var good by remember(idx) { mutableStateOf(true) }
    var step by remember(idx) { mutableIntStateOf(0) }
    var busy by remember(idx) { mutableStateOf(false) }
    var done by remember(idx) { mutableStateOf(false) }
    var hint by remember(idx) { mutableStateOf<Move?>(null) }
    var animId by remember { mutableLongStateOf(0L) }

    fun reset() {
        pos = Position.fromFen(puzzle.fen)
        last = null; selected = -1; targets = emptySet(); anim = null
        step = 0; busy = false; hint = null; message = null
    }

    fun perform(from: Int, to: Int) {
        vm.playSound(com.royalchess.Sfx.Kind.MOVE)
        val ms = pos.legalMoves().filter { it.from == from && it.to == to }
        val m = ms.firstOrNull { it.promo == QUEEN } ?: ms.firstOrNull() ?: return
        val before = pos
        val after = before.make(m)
        anim = MoveAnim(++animId, m, before.b[from], before.b[to])
        pos = after; last = m
        selected = -1; targets = emptySet(); hint = null
        busy = true
        if (Mate.isMate(after)) {
            done = true; busy = false; good = true
            message = if (ar) "كش مات! حليت التمرين." else "Checkmate! Puzzle solved."
            vm.markSolved(idx)
            return
        }
        val replies = after.legalMoves()
        val onTrack = step == 0 && puzzle.mateIn == 2 && replies.isNotEmpty() &&
            replies.all { Mate.mateIn(after.make(it), 1) }
        if (onTrack) {
            val reply = replies.maxByOrNull { after.make(it).legalMoves().size } ?: replies.first()
            good = true
            message = if (ar) "حركة ممتازة! شوف شو رد الخصم…" else "Great move! Watch the reply…"
            scope.launch {
                delay(800)
                anim = MoveAnim(++animId, reply, after.b[reply.from], after.b[reply.to])
                pos = after.make(reply); last = reply
                step = 1; busy = false
                message = if (ar) "هلأ نفّذ كش مات." else "Now deliver checkmate."
            }
        } else {
            good = false
            message = if (ar) "مو هي الحركة — جرّب مرة تانية." else "Not quite — try again."
            scope.launch { delay(1300); reset() }
        }
    }

    fun tap(sq: Int) {
        if (busy || done || anim != null) return
        hint = null
        if (selected >= 0 && sq in targets) { perform(selected, sq); return }
        val p = pos.b[sq]
        if (p != 0 && (p > 0) == pos.whiteToMove && sq != selected) {
            selected = sq
            targets = pos.legalMoves().filter { it.from == sq }.map { it.to }.toSet()
        } else { selected = -1; targets = emptySet() }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.07f)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Text(if (rtl) "→" else "←", color = INK, fontSize = 20.sp) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        tr("Puzzle ", "تمرين ") + (idx + 1), color = INK, fontSize = 20.sp,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        tr("White to move · mate in ", "دور الأبيض · كش مات بـ ") + puzzle.mateIn,
                        color = INK_DIM, fontSize = 12.sp,
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                itemsIndexed(PUZZLES) { i, pz ->
                    val sel = i == idx
                    val ok = i in vm.solved
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(if (sel) theme.accent else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, theme.accent.copy(alpha = if (sel) 0f else if (ok) 0.9f else 0.35f), CircleShape)
                            .clickable { idx = i },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (ok && !sel) "✓" else "${i + 1}",
                            color = if (sel) INK_ON_GOLD else if (ok) theme.accent else INK,
                            fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BoardSurface(
                    mode = vm.viewMode, position = pos, theme = theme, tilt = tilt, selected = selected, targets = targets,
                    lastMove = last,
                    arrows = hint?.let { listOf(BoardArrow(it.from, it.to, Color(0xFF5BD68B).copy(alpha = 0.85f))) } ?: emptyList(),
                    anim = anim, onAnimDone = { if (anim?.id == it) anim = null },
                    checkSquare = if (pos.inCheck(pos.whiteToMove)) pos.kingSquare(pos.whiteToMove) else -1,
                    onSquareTap = { tap(it) }, modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    message ?: if (puzzle.mateIn == 1) tr("Find the move that checkmates.", "لاقي الحركة اللي بتعمل كش مات.")
                    else tr("Find the first move of a forced mate in two.", "لاقي أول حركة بكش مات إجباري بحركتين."),
                    color = if (message == null) INK_DIM else if (good) Color(0xFF5BD68B) else Color(0xFFEF5350),
                    fontSize = 14.sp, lineHeight = 20.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(tr("Hint", "تلميح"), theme.accent, enabled = !busy && !done) {
                        hint = if (step == 0) uciMove(puzzle.solution)
                        else pos.legalMoves().firstOrNull { Mate.isMate(pos.make(it)) }
                    }
                    Pill(tr("Restart", "من الأول"), theme.accent, enabled = !busy || done) { done = false; reset() }
                    if (done && idx < PUZZLES.size - 1) {
                        Pill(tr("Next puzzle", "التمرين التالي"), theme.accent, filled = true) { idx += 1 }
                    }
                }
            }
        }
    }
}

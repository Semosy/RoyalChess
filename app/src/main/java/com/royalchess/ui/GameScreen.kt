package com.royalchess.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.royalchess.GameResult
import com.royalchess.GameViewModel
import com.royalchess.Mode
import com.royalchess.PendingInfo
import com.royalchess.Reason
import com.royalchess.Verdict
import com.royalchess.chess.BISHOP
import com.royalchess.chess.KING
import com.royalchess.chess.KNIGHT
import com.royalchess.chess.Position
import com.royalchess.chess.QUEEN
import com.royalchess.chess.ROOK
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

private val INITIAL = intArrayOf(0, 8, 2, 2, 2, 1, 0)
private val PVAL = intArrayOf(0, 1, 3, 3, 5, 9, 0)

/** Glyphs of the opponent pieces that `byWhite` has captured, plus their material value. */
private fun capturedBy(pos: Position, byWhite: Boolean): Pair<String, Int> {
    val cnt = IntArray(7)
    for (p in pos.b) if (p != 0 && abs(p) != KING && (p > 0) != byWhite) cnt[abs(p)]++
    val sb = StringBuilder()
    var value = 0
    for (t in 5 downTo 1) {
        val missing = max(0, INITIAL[t] - cnt[t])
        repeat(missing) { sb.append(glyphOf(t)) }
        value += missing * PVAL[t]
    }
    return sb.toString() to value
}

private fun verdictInfo(v: Verdict, ar: Boolean): Pair<String, Color> = when (v) {
    Verdict.MATE -> (if (ar) "كش مات!" else "Checkmate!") to Color(0xFFE2B857)
    Verdict.BEST -> (if (ar) "أفضل حركة" else "Best move") to Color(0xFF5BD68B)
    Verdict.EXCELLENT -> (if (ar) "ممتازة" else "Excellent") to Color(0xFF5BD68B)
    Verdict.GOOD -> (if (ar) "جيدة" else "Good") to Color(0xFF9BD65B)
    Verdict.INACCURACY -> (if (ar) "دقة ناقصة" else "Inaccuracy") to Color(0xFFE8C14A)
    Verdict.MISTAKE -> (if (ar) "خطأ" else "Mistake") to Color(0xFFF08A4B)
    Verdict.BLUNDER -> (if (ar) "خطأ فادح" else "Blunder") to Color(0xFFEF5350)
}

private fun evalText(cp: Int, ar: Boolean): String {
    if (abs(cp) >= 90_000) return if (cp > 0) (if (ar) "كش مات لصالحك" else "Mate for you") else (if (ar) "كش مات ضدك" else "Mate against you")
    val num = (if (cp > 0) "+" else "") + String.format(Locale.US, "%.1f", cp / 100.0)
    val a = abs(cp)
    val label = when {
        a < 30 -> if (ar) "متعادل" else "Equal"
        cp > 0 && a < 120 -> if (ar) "أفضل شوي لصالحك" else "Slightly better for you"
        cp > 0 && a < 350 -> if (ar) "وضعك أفضل" else "Better for you"
        cp > 0 -> if (ar) "وضعك رابح" else "Winning for you"
        a < 120 -> if (ar) "أسوأ شوي" else "Slightly worse"
        a < 350 -> if (ar) "وضعك أسوأ" else "Worse for you"
        else -> if (ar) "وضعك خاسر" else "Losing for you"
    }
    return "$num · $label"
}

private fun resultText(r: GameResult, vm: GameViewModel, ar: Boolean): String {
    val winner = r.winnerWhite
    val who = when {
        winner == null -> ""
        vm.mode == Mode.VS_BOT -> if (winner == vm.playerWhite) (if (ar) "ربحت!" else "You win!") else (if (ar) "البوت ربح" else "The bot wins")
        else -> if (winner) (if (ar) "الأبيض ربح" else "White wins") else (if (ar) "الأسود ربح" else "Black wins")
    }
    return when (r.reason) {
        Reason.MATE -> (if (ar) "كش مات — " else "Checkmate — ") + who
        Reason.RESIGN -> (if (ar) "استسلام — " else "Resignation — ") + who
        Reason.STALEMATE -> if (ar) "تعادل: جمود (ستيلميت)" else "Draw by stalemate"
        Reason.FIFTY -> if (ar) "تعادل: قاعدة الـ 50 حركة" else "Draw by the fifty-move rule"
        Reason.MATERIAL -> if (ar) "تعادل: قطع غير كافية" else "Draw: not enough material"
        Reason.REPETITION -> if (ar) "تعادل: تكرار الوضعية" else "Draw by repetition"
    }
}

@Composable
fun GameScreen(vm: GameViewModel, onBack: () -> Unit) {
    val theme = themeById(vm.themeId)
    val ar = vm.arabic
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tilt by animateFloatAsState(
        when (vm.viewMode) { 0 -> 0f; 1 -> 0.55f; else -> 1f },
        tween(650, easing = FastOutSlowInEasing), label = "tilt",
    )
    var showLook by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var confirmResign by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(vm.anim?.id) {
        if (vm.anim != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val shown = remember(vm.position, vm.pending) { vm.pending?.let { vm.position.make(it) } ?: vm.position }
    val checkSq = remember(shown) { if (shown.inCheck(shown.whiteToMove)) shown.kingSquare(shown.whiteToMove) else -1 }
    val arrows = buildList {
        vm.hintMove?.let { add(BoardArrow(it.from, it.to, Color(0xFF5BD68B).copy(alpha = 0.85f))) }
        vm.pendingInfo?.replies?.forEach { r ->
            add(BoardArrow(r.move.from, r.move.to, Color(0xFFEF5350).copy(alpha = (0.35f + 0.6f * r.prob.toFloat()).coerceAtMost(0.95f))))
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 14.dp)) {
            // ---- top bar ----
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.07f)).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Text(if (rtl) "→" else "←", color = INK, fontSize = 20.sp) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        if (vm.mode == Mode.VS_BOT) tr("Versus the bot", "ضد البوت") else tr("Two players", "لاعبان"),
                        color = INK, fontSize = 17.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                    )
                    if (vm.mode == Mode.VS_BOT) {
                        Text("${vm.level} · ${levelName(vm.level, ar)}", color = INK_DIM, fontSize = 12.sp)
                    }
                }
                Pill(tr("Look", "الشكل"), theme.accent) { showLook = true }
            }

            val topWhite = vm.flipped
            // Board zone: takes all the room the bottom panels do not need. Strips + board are one centred unit,
            // so there is never a gap between a player and the board.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val stripH = 40.dp
                val areaH = (maxHeight - stripH * 2).coerceAtLeast(120.dp)
                val aspect = 1f / (1f - 0.2835f * tilt)
                val is3d = vm.viewMode == 2
                val boardW = if (is3d) maxWidth else minOf(maxWidth, areaH * aspect)
                val boardH = if (is3d) areaH else boardW / aspect
                Column(Modifier.fillMaxWidth()) {
                    PlayerStrip(topWhite, shown, vm, theme)
                    BoardSurface(
                        mode = vm.viewMode, tilt = tilt, position = shown, theme = theme, flipped = vm.flipped,
                        selected = vm.selected, targets = vm.targets,
                        lastMove = vm.pending ?: vm.lastMove, arrows = arrows,
                        anim = vm.anim, onAnimDone = { vm.onAnimDone(it) },
                        checkSquare = checkSq, fillSpace = true, onSquareTap = { vm.onSquareTap(it) },
                        modifier = Modifier.fillMaxWidth().height(boardH),
                    )
                    PlayerStrip(!topWhite, shown, vm, theme)
                }
            }

            // ---- coach / result / opening / moves (bounded, so the board never floats far from the thumb) ----
            Column(
                Modifier.fillMaxWidth().heightIn(min = 64.dp, max = 190.dp).verticalScroll(rememberScrollState()).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val res = vm.result
                when {
                    res != null -> ResultCard(
                        res, vm, theme, onNew = { showNew = true },
                        onNext = if (res.winnerWhite != null && res.winnerWhite == vm.playerWhite && vm.mode == Mode.VS_BOT && vm.level < 10) {
                            { vm.chooseLevel(vm.level + 1); vm.newGame(vm.mode, vm.playerWhite) }
                        } else null,
                    )
                    vm.pending != null -> PreviewCard(vm, vm.pendingInfo, theme)
                    vm.mode == Mode.VS_BOT && vm.coach && vm.humanTurn -> IdleTip(vm, theme)
                }
                vm.opening?.let { o ->
                    Text(
                        tr("Opening: ", "الافتتاح: ") + (if (ar) o.ar else o.en) + " · " + o.eco,
                        color = theme.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    )
                }
                MoveList(vm)
            }

            // ---- actions ----
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Pill(tr("Undo", "تراجع"), theme.accent, enabled = vm.sans.isNotEmpty() && vm.anim == null) { vm.undo() }
                if (vm.mode == Mode.VS_BOT) {
                    Pill(tr("Hint", "تلميح"), theme.accent, enabled = vm.humanTurn && vm.result == null && !vm.botThinking) { vm.requestHint() }
                }
                Pill(tr("Flip", "اقلب"), theme.accent) { vm.flipBoard() }
                Pill(tr("New", "جديدة"), theme.accent) { showNew = true }
                Pill(tr("Resign", "استسلام"), theme.accent, enabled = vm.result == null && vm.sans.isNotEmpty()) { confirmResign = true }
            }
        }

        vm.promotionRequest?.let { PromotionDialog(vm, theme) }
    }

    if (showLook) LookDialog(vm) { showLook = false }
    if (showNew) NewGameDialog(vm, vm.mode, onStart = { showNew = false }, onDismiss = { showNew = false })
    if (confirmResign) {
        Sheet(tr("Resign this game?", "تستسلم بهالمباراة؟"), { confirmResign = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(tr("Keep playing", "كمّل لعب"), theme.accent) { confirmResign = false }
                Pill(tr("Resign", "استسلم"), theme.accent, filled = true) { confirmResign = false; vm.resign() }
            }
        }
    }
}

@Composable
private fun PlayerStrip(white: Boolean, pos: Position, vm: GameViewModel, theme: BoardTheme) {
    val ar = vm.arabic
    val name = when {
        vm.mode == Mode.TWO_PLAYERS -> if (white) tr("White", "الأبيض") else tr("Black", "الأسود")
        white == vm.playerWhite -> tr("You", "أنت")
        else -> tr("Bot", "البوت")
    }
    val (glyphs, value) = remember(pos) { capturedBy(pos, white) }
    val otherValue = remember(pos) { capturedBy(pos, !white).second }
    val lead = value - otherValue
    val active = vm.result == null && pos.whiteToMove == white
    val thinking = vm.botThinking && vm.mode == Mode.VS_BOT && white != vm.playerWhite
    val blink by rememberInfiniteTransition(label = "think").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "b",
    )
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(30.dp).clip(CircleShape)
                .background(if (white) theme.whiteFill else theme.blackFill)
                .border(1.5.dp, if (active) theme.accent else (if (white) theme.whiteEdge else theme.blackEdge).copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { PieceIcon(KING, white, theme, 22.dp) }
        Spacer(Modifier.width(10.dp))
        Text(name, color = INK, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        if (thinking) {
            Text(
                tr("  thinking…", "  عم يفكّر…"), color = theme.accent, fontSize = 12.sp,
                modifier = Modifier.alpha(blink),
            )
        }
        Spacer(Modifier.weight(1f))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(glyphs, color = INK.copy(alpha = 0.7f), fontSize = 14.sp, letterSpacing = (-2).sp)
            if (lead > 0) Text(" +$lead", color = theme.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CardBox(accent: Color, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.06f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() } }
}

@Composable
private fun IdleTip(vm: GameViewModel, theme: BoardTheme) {
    CardBox(theme.accent) {
        Text(tr("Coach is on", "المدرّب شغّال"), color = INK, fontSize = 15.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
        Text(
            vm.hintSan?.let { tr("Suggested move: $it", "الحركة المقترحة: $it") }
                ?: tr(
                    "Pick a piece and a square. Before the move is played I'll show how the bot may answer, with the odds for each reply.",
                    "اختار قطعة وخانة. قبل ما تنلعب الحركة رح أريك كيف ممكن يردّ البوت، مع احتمال كل رد.",
                ),
            color = INK_DIM, fontSize = 13.sp, lineHeight = 19.sp,
        )
    }
}

@Composable
private fun PreviewCard(vm: GameViewModel, info: PendingInfo?, theme: BoardTheme) {
    val ar = vm.arabic
    CardBox(theme.accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("If you play ", "إذا لعبت ") + (info?.san ?: ""), color = INK, fontSize = 16.sp,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
            )
            if (info != null) {
                val (label, col) = verdictInfo(info.verdict, ar)
                Text(
                    label, color = col, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(col.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        if (info == null) {
            Text(tr("Analysing…", "عم أحلّل…"), color = INK_DIM, fontSize = 13.sp)
        } else {
            Text(tr("The bot may answer:", "ممكن يردّ البوت:"), color = INK_DIM, fontSize = 12.sp)
            if (info.replies.isEmpty()) {
                Text(tr("The game ends here.", "المباراة بتنتهي هون."), color = INK, fontSize = 14.sp)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                info.replies.forEach { r ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.san, color = INK, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(64.dp))
                        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.08f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(r.prob.toFloat().coerceIn(0.02f, 1f)).background(Color(0xFFEF5350).copy(alpha = 0.85f)))
                        }
                        Text("${(r.prob * 100).toInt()}%", color = INK, fontSize = 13.sp, modifier = Modifier.width(48.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                }
                if (info.otherProb > 0.04) {
                    Text(
                        tr("other moves ", "حركات ثانية ") + "${(info.otherProb * 100).toInt()}%",
                        color = INK_DIM, fontSize = 12.sp,
                    )
                }
            }
            Text(tr("Afterwards: ", "بعدها: ") + evalText(info.evalCp, ar), color = INK, fontSize = 13.sp)
            info.bestSan?.let { Text(tr("A stronger move was $it.", "كانت في حركة أقوى: $it."), color = Color(0xFFE8C14A), fontSize = 13.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(tr("Cancel", "إلغاء"), theme.accent) { vm.cancelPending() }
            Pill(
                tr("Play it", "العبها") + (info?.let { " ${it.san}" } ?: ""), theme.accent,
                enabled = info != null, filled = true,
            ) { vm.confirmPending() }
        }
    }
}

@Composable
private fun ResultCard(r: GameResult, vm: GameViewModel, theme: BoardTheme, onNew: () -> Unit, onNext: (() -> Unit)?) {
    CardBox(theme.accent) {
        Text(
            resultText(r, vm, vm.arabic), color = INK, fontSize = 18.sp,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onNext != null) Pill(tr("Next level", "المستوى التالي"), theme.accent, filled = true) { onNext() }
            Pill(tr("New game", "مباراة جديدة"), theme.accent, filled = onNext == null) { onNew() }
        }
    }
}

@Composable
private fun MoveList(vm: GameViewModel) {
    if (vm.sans.isEmpty()) return
    val state = rememberLazyListState()
    val rows = (vm.sans.size + 1) / 2
    LaunchedEffect(vm.sans.size) { state.animateScrollToItem(max(0, rows - 1)) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(rows) { i ->
                Text(
                    "${i + 1}. ${vm.sans[2 * i]}" + (vm.sans.getOrNull(2 * i + 1)?.let { " $it" } ?: ""),
                    color = INK_DIM, fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun PromotionDialog(vm: GameViewModel, theme: BoardTheme) {
    val white = vm.position.whiteToMove
    Dialog(onDismissRequest = { vm.cancelPromotion() }) {
        Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFF141F1E)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(tr("Promote the pawn to…", "رقّي البيدق إلى…"), color = INK, fontSize = 17.sp, fontFamily = FontFamily.Serif)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(QUEEN, ROOK, BISHOP, KNIGHT).forEach { t ->
                        Box(
                            Modifier.size(62.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (white) theme.dark else theme.light)
                                .clickable { vm.promote(t) },
                            contentAlignment = Alignment.Center,
                        ) { PieceIcon(t, white, theme, 48.dp) }
                    }
                }
            }
        }
    }
}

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.royalchess.chess.BISHOP
import com.royalchess.chess.KING
import com.royalchess.chess.KNIGHT
import com.royalchess.chess.Move
import com.royalchess.chess.PAWN
import com.royalchess.chess.Position
import com.royalchess.chess.QUEEN
import com.royalchess.chess.ROOK
import com.royalchess.chess.Status
import kotlinx.coroutines.delay

private class Topic(
    val icon: String,
    val piece: Int,
    val nameEn: String, val nameAr: String,
    val factEn: String, val factAr: String,
    val bodyEn: String, val bodyAr: String,
    val tipEn: String, val tipAr: String,
    val fen: String,
)

private val TOPICS = listOf(
    Topic(
        glyphOf(KING), 6, "King", "الملك",
        "Priceless — if it is trapped, the game is over.", "لا يُقدَّر بثمن — إذا انحاصر انتهت اللعبة.",
        "Moves one square in any direction. It can never step onto a square the enemy attacks.",
        "يتحرك خانة وحدة بأي اتجاه، وما بيقدر يروح على خانة بيهاجمها الخصم.",
        "Keep it safe from the first move. Castle early.", "حافظ عليه من أول حركة. بيّت بدري.",
        "k7/8/8/8/3K4/8/8/8 w - - 0 1",
    ),
    Topic(
        glyphOf(QUEEN), 5, "Queen", "الوزير",
        "Worth 9 points — the strongest piece.", "قيمته 9 نقاط — أقوى قطعة.",
        "Moves any number of squares in a straight line or diagonally, as long as nothing is in the way.",
        "بيتحرك أي عدد خانات بخط مستقيم أو قطري، طالما ما في شي بالطريق.",
        "Don't bring it out too early — it becomes a target.", "لا تطلّعه بدري كتير — بيصير هدف.",
        "k7/8/8/8/3Q4/8/8/7K w - - 0 1",
    ),
    Topic(
        glyphOf(ROOK), 4, "Rook", "القلعة",
        "Worth 5 points.", "قيمتها 5 نقاط.",
        "Moves any number of squares in a straight line: forward, back, left or right.",
        "بتتحرك أي عدد خانات بخط مستقيم: لقدام، لورا، يمين أو شمال.",
        "Rooks love open files — columns with no pawns.", "القلاع بتحب الأعمدة المفتوحة — اللي ما فيها بيادق.",
        "k7/8/8/8/3R4/8/8/7K w - - 0 1",
    ),
    Topic(
        glyphOf(BISHOP), 3, "Bishop", "الفيل",
        "Worth 3 points.", "قيمته 3 نقاط.",
        "Moves any number of squares diagonally. It stays on the same square colour for the whole game.",
        "بيتحرك أي عدد خانات بشكل قطري، وبيضل طول اللعبة على نفس لون الخانات.",
        "Two bishops together cover both colours — a real strength.", "فيلين مع بعض بيغطّوا اللونين — قوة حقيقية.",
        "k7/8/8/8/3B4/8/8/7K w - - 0 1",
    ),
    Topic(
        glyphOf(KNIGHT), 2, "Knight", "الحصان",
        "Worth 3 points — the only piece that jumps.", "قيمته 3 نقاط — القطعة الوحيدة اللي بتقفز.",
        "Moves in an L: two squares one way, then one square sideways. It jumps over other pieces.",
        "بيتحرك بشكل حرف L: خانتين باتجاه وخانة وحدة على الجنب. وبيقفز فوق القطع.",
        "Knights are strongest in the centre and weak on the edge.", "الحصان أقوى بالوسط وأضعف عالأطراف.",
        "k7/8/8/8/3N4/8/8/7K w - - 0 1",
    ),
    Topic(
        glyphOf(PAWN), 1, "Pawn", "البيدق",
        "Worth 1 point.", "قيمته نقطة وحدة.",
        "Moves forward one square (two from its starting square) but captures diagonally. It never moves backward.",
        "بيتحرك لقدام خانة (أو خانتين من مكانه الأول) بس بيأكل بالقطري. وما بيرجع لورا.",
        "Pawns set the structure of the whole game. Think before pushing them.", "البيادق بتحدد شكل اللعبة كلها. فكّر قبل ما تدفعها.",
        "k7/8/8/8/8/3p1p2/4P3/7K w - - 0 1",
    ),
    Topic(
        "O-O", 0, "Castling", "التبييت",
        "One move for king and rook together.", "حركة وحدة للملك والقلعة مع بعض.",
        "The king moves two squares toward a rook, and the rook jumps to the other side of it. Allowed only if neither has moved, nothing stands between them, and the king is not in check or crossing an attacked square.",
        "الملك بيتحرك خانتين باتجاه قلعة، والقلعة بتقفز للجهة التانية منه. بيصير فقط إذا ما تحرك ولا واحد منهم، وما في قطع بينهم، والملك مو بكش وما بيعدّي على خانة مهاجَمة.",
        "Tap the king, then a highlighted square two steps away.", "اضغط على الملك، بعدين خانة مضوّية على بعد خانتين.",
        "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1",
    ),
    Topic(
        "e.p.", 0, "En passant", "الأخذ بالمرور",
        "A pawn capture with a deadline.", "أكل بيدق إلو مهلة.",
        "When an enemy pawn jumps two squares and lands beside your pawn, you may capture it as if it had moved only one square — but only on the very next move.",
        "إذا قفز بيدق الخصم خانتين ووقف جنب بيدقك، بتقدر تاكله كأنه تحرك خانة وحدة — بس بالحركة اللي بعدها مباشرة.",
        "Select the pawn on e5 and capture toward d6.", "اختار البيدق على e5 وكُل باتجاه d6.",
        "7k/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
    ),
    Topic(
        "=Q", 0, "Promotion", "الترقية",
        "A pawn becomes a new piece.", "البيدق بيصير قطعة جديدة.",
        "A pawn that reaches the far end of the board turns into a queen, rook, bishop or knight. Almost always a queen.",
        "البيدق اللي بيوصل لآخر الرقعة بيصير وزير أو قلعة أو فيل أو حصان. غالباً وزير.",
        "Push the pawn to e8 and watch it change.", "ادفع البيدق لـ e8 وشوفه كيف بيتغيّر.",
        "7k/4P3/8/8/8/8/8/4K3 w - - 0 1",
    ),
    Topic(
        "#", 0, "Check & mate", "كش وكش مات",
        "How the game is won.", "كيف بتنربح اللعبة.",
        "Check: the king is attacked. Checkmate: it is attacked and has no escape — the game ends. Stalemate: no legal move but not in check — a draw.",
        "كش: الملك مهاجَم. كش مات: مهاجَم وما إلو مهرب — بتنتهي اللعبة. ستيلميت: ما في حركة قانونية وما في كش — تعادل.",
        "Find the mate in one: move the rook to a8.", "لاقي كش مات بحركة وحدة: حرّك القلعة لـ a8.",
        "6k1/5ppp/8/8/8/8/8/R3K3 w - - 0 1",
    ),
)

@Composable
fun GuideScreen(vm: GameViewModel, onBack: () -> Unit) {
    val theme = themeById(vm.themeId)
    val ar = vm.arabic
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tilt by animateFloatAsState(
        when (vm.viewMode) { 0 -> 0f; 1 -> 0.55f; else -> 1f },
        tween(650, easing = FastOutSlowInEasing), label = "tilt",
    )
    var idx by remember { mutableIntStateOf(0) }
    val topic = TOPICS[idx]

    var pos by remember(idx) { mutableStateOf(Position.fromFen(topic.fen)) }
    var selected by remember(idx) { mutableIntStateOf(-1) }
    var targets by remember(idx) { mutableStateOf<Set<Int>>(emptySet()) }
    var anim by remember(idx) { mutableStateOf<MoveAnim?>(null) }
    var last by remember(idx) { mutableStateOf<Move?>(null) }
    var note by remember(idx) { mutableStateOf<String?>(null) }
    var resetTick by remember(idx) { mutableIntStateOf(0) }
    var animId by remember { mutableLongStateOf(0L) }

    LaunchedEffect(idx, resetTick) {
        if (resetTick > 0) {
            delay(1600)
            pos = Position.fromFen(topic.fen)
            last = null; note = null; selected = -1; targets = emptySet(); anim = null
        }
    }

    fun perform(from: Int, to: Int) {
        vm.playSound(com.royalchess.Sfx.Kind.MOVE)
        val ms = pos.legalMoves().filter { it.from == from && it.to == to }
        val m = ms.firstOrNull { it.promo == QUEEN } ?: ms.firstOrNull() ?: return
        val after = pos.make(m)
        anim = MoveAnim(++animId, m, pos.b[from], pos.b[to])
        pos = after
        last = m
        selected = -1; targets = emptySet()
        note = when {
            after.status() == Status.CHECKMATE -> if (ar) "كش مات! الملك ما إلو مهرب." else "Checkmate! The king has no escape."
            after.inCheck(after.whiteToMove) -> if (ar) "كش!" else "Check!"
            else -> null
        }
        resetTick++
    }

    fun tap(sq: Int) {
        if (anim != null || resetTick > 0 && last != null) return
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
                Text(
                    tr("Piece guide", "دليل القطع"), color = INK, fontSize = 20.sp,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                itemsIndexed(TOPICS) { i, t ->
                    val sel = i == idx
                    Row(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (sel) theme.accent else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, theme.accent.copy(alpha = if (sel) 0f else 0.4f), RoundedCornerShape(50))
                            .clickable { idx = i }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (t.piece > 0) PieceIcon(t.piece, true, theme, 24.dp)
                        else Text(t.icon, color = if (sel) INK_ON_GOLD else theme.accent, fontSize = 18.sp, fontFamily = FontFamily.Serif)
                        Text(
                            " " + if (ar) t.nameAr else t.nameEn,
                            color = if (sel) INK_ON_GOLD else INK, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BoardSurface(
                    mode = vm.viewMode, position = pos, theme = theme, tilt = tilt, selected = selected, targets = targets,
                    lastMove = last, anim = anim, onAnimDone = { if (anim?.id == it) anim = null },
                    showCoords = true, onSquareTap = { tap(it) }, modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    note ?: tr("Tap a piece, then a highlighted square.", "اضغط على قطعة، بعدين خانة مضوّية."),
                    color = if (note != null) theme.accent else INK_DIM, fontSize = 13.sp,
                )
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, theme.accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (ar) topic.nameAr else topic.nameEn, color = INK, fontSize = 22.sp,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                    )
                    Text(if (ar) topic.factAr else topic.factEn, color = theme.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(if (ar) topic.bodyAr else topic.bodyEn, color = INK, fontSize = 15.sp, lineHeight = 22.sp)
                    Text(if (ar) topic.tipAr else topic.tipEn, color = INK_DIM, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }
        }
    }
}

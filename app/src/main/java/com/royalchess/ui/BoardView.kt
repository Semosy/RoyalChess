package com.royalchess.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import com.royalchess.chess.KNIGHT
import com.royalchess.chess.Move
import com.royalchess.chess.Position
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class BoardArrow(val from: Int, val to: Int, val color: Color)
data class MoveAnim(val id: Long, val move: Move, val piece: Int, val captured: Int)

private val GLYPH = arrayOf("", "\u265F\uFE0E", "\u265E\uFE0E", "\u265D\uFE0E", "\u265C\uFE0E", "\u265B\uFE0E", "\u265A\uFE0E")

fun glyphOf(type: Int): String = GLYPH[type]

/** Perspective mapping of the board plane. t = 0 is flat 2D, t = 1 is the deepest 3D tilt. */
class Proj(val w: Float, val h: Float, val t: Float) {
    val fr = 0.035f * w
    val boardW = w - 2f * fr
    val boardH = boardW * (1f - 0.45f * t)
    val k = 0.6f * t
    val top = 0.10f * w * t + fr
    val cx = w / 2f

    private fun d(v: Float) = (8f - v) / 8f
    fun sc(v: Float) = 1f / (1f + k * d(v))
    fun x(u: Float, v: Float) = cx + (u - 4f) / 8f * boardW * sc(v)
    fun y(v: Float): Float {
        val dd = d(v)
        val yn = dd * (1f + k) / (1f + k * dd)
        return top + boardH - yn * boardH
    }
    fun pt(u: Float, v: Float) = Offset(x(u, v), y(v))

    /** Returns (column,row) in display space or null. */
    fun hit(off: Offset): IntArray? {
        if (boardH <= 0f) return null
        val yn = (top + boardH - off.y) / boardH
        val dd = yn / (1f + k - yn * k)
        val scl = 1f / (1f + k * dd)
        val u = 4f + (off.x - cx) / (boardW * scl) * 8f
        val v = 8f - 8f * dd
        val c = floor(u).toInt()
        val r = floor(v).toInt()
        if (c !in 0..7 || r !in 0..7) return null
        return intArrayOf(c, r)
    }
}

fun squareAt(col: Int, row: Int, flipped: Boolean): Int =
    if (flipped) (row * 8 + (7 - col)) else ((7 - row) * 8 + col)

@Composable
fun BoardView(
    position: Position,
    theme: BoardTheme,
    tilt: Float,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    selected: Int = -1,
    targets: Set<Int> = emptySet(),
    lastMove: Move? = null,
    arrows: List<BoardArrow> = emptyList(),
    anim: MoveAnim? = null,
    onAnimDone: (Long) -> Unit = {},
    checkSquare: Int = -1,
    showCoords: Boolean = true,
    onSquareTap: (Int) -> Unit = {},
) {
    val aspect = 1f / (1f - 0.2835f * tilt)
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val boxState = rememberUpdatedState(boxSize)
    val tiltState = rememberUpdatedState(tilt)
    val flipState = rememberUpdatedState(flipped)
    val tapState = rememberUpdatedState(onSquareTap)
    val doneState = rememberUpdatedState(onAnimDone)
    val tm = rememberTextMeasurer(cacheSize = 64)

    val progress = remember { Animatable(0f) }
    val fx = remember { Animatable(1f) }
    var fxSq by remember { mutableIntStateOf(-1) }
    var startedId by remember { mutableLongStateOf(-1L) }
    val pulse by rememberInfiniteTransition(label = "check").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "pulse",
    )

    LaunchedEffect(anim?.id) {
        val a = anim ?: return@LaunchedEffect
        if (a.captured != 0) {
            fxSq = a.move.to
            launch {
                delay(140)
                fx.snapTo(0f)
                fx.animateTo(1f, tween(480))
            }
        }
        progress.snapTo(0f)
        startedId = a.id
        progress.animateTo(1f, tween(if (abs(a.piece) == KNIGHT) 320 else 260, easing = FastOutSlowInEasing))
        doneState.value(a.id)
    }

    Canvas(
        modifier
            .aspectRatio(aspect)
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    val s = boxState.value
                    val p = Proj(s.width.toFloat(), s.height.toFloat(), tiltState.value)
                    val cr = p.hit(off)
                    if (cr != null) tapState.value(squareAt(cr[0], cr[1], flipState.value))
                }
            },
    ) {
        val p = Proj(size.width, size.height, tilt)
        val sqPx = p.boardW / 8f

        fun colOf(sq: Int) = if (flipped) 7 - (sq and 7) else (sq and 7)
        fun rowOf(sq: Int) = if (flipped) (sq shr 3) else 7 - (sq shr 3)

        fun poly(vararg o: Offset): Path = Path().apply {
            moveTo(o[0].x, o[0].y)
            for (i in 1 until o.size) lineTo(o[i].x, o[i].y)
            close()
        }
        fun quad(c: Float, r: Float): Path =
            poly(p.pt(c, r), p.pt(c + 1f, r), p.pt(c + 1f, r + 1f), p.pt(c, r + 1f))

        // Cell geometry: centre + width + height in screen space.
        class Cell(val cx: Float, val cy: Float, val cw: Float, val ch: Float)
        fun cell(u: Float, v: Float): Cell {
            val c = p.pt(u + 0.5f, v + 0.5f)
            return Cell(c.x, c.y, p.x(u + 1f, v + 0.5f) - p.x(u, v + 0.5f), abs(p.y(v + 1f) - p.y(v)))
        }
        fun cellOf(sq: Int) = cell(colOf(sq).toFloat(), rowOf(sq).toFloat())

        // ---- ground shadow, frame, slab ---------------------------------------------------
        val m = 0.30f
        if (tilt > 0.02f) {
            val c = Offset(p.cx, p.y(8f + m) + p.fr * 0.6f)
            val rad = p.boardW * 0.62f
            withTransform({ scale(1f, 0.22f, pivot = c) }) {
                drawCircle(
                    Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f * tilt), Color.Transparent), c, rad),
                    radius = rad, center = c,
                )
            }
            val slab = p.fr * 0.9f * tilt
            val a = p.pt(-m, 8f + m)
            val b = p.pt(8f + m, 8f + m)
            drawPath(
                poly(a, b, Offset(b.x, b.y + slab), Offset(a.x, a.y + slab)),
                Brush.verticalGradient(listOf(theme.frameInner, Color.Black), a.y, a.y + slab),
            )
        }
        val frame = poly(p.pt(-m, -m), p.pt(8f + m, -m), p.pt(8f + m, 8f + m), p.pt(-m, 8f + m))
        drawPath(frame, Brush.linearGradient(listOf(theme.frameOuter, theme.frameInner), p.pt(-m, -m), p.pt(8f + m, 8f + m)))
        drawPath(
            poly(p.pt(-0.12f, -0.12f), p.pt(8.12f, -0.12f), p.pt(8.12f, 8.12f), p.pt(-0.12f, 8.12f)),
            theme.accent.copy(alpha = 0.55f), style = Stroke(1.5f),
        )

        // ---- squares ---------------------------------------------------------------------
        for (rr in 0..7) for (cc in 0..7) {
            val light = (cc + rr) % 2 == 0
            val q = quad(cc.toFloat(), rr.toFloat())
            drawPath(q, if (light) theme.light else theme.dark)
            if (theme.veins) {
                val rnd = java.util.Random((cc * 31 + rr * 17 + 7).toLong())
                for (i in 0..1) {
                    val u0 = cc + 0.15f + rnd.nextFloat() * 0.7f
                    val u1 = cc + 0.15f + rnd.nextFloat() * 0.7f
                    val u2 = cc + 0.15f + rnd.nextFloat() * 0.7f
                    val v0 = rr.toFloat()
                    val path = Path().apply {
                        val s0 = p.pt(u0, v0)
                        moveTo(s0.x, s0.y)
                        val c1 = p.pt(u1, v0 + 0.35f)
                        val c2 = p.pt(u2, v0 + 0.65f)
                        val e = p.pt(cc + 0.15f + rnd.nextFloat() * 0.7f, v0 + 1f)
                        cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
                    }
                    drawPath(
                        path, (if (light) Color(0xFF7C8A8C) else Color.White).copy(alpha = if (light) 0.20f else 0.10f),
                        style = Stroke(sqPx * (0.012f + 0.01f * i)),
                    )
                }
            }
            if (theme.grid) drawPath(q, theme.accent.copy(alpha = 0.12f), style = Stroke(1f))
        }
        val boardQuad = poly(p.pt(0f, 0f), p.pt(8f, 0f), p.pt(8f, 8f), p.pt(0f, 8f))
        drawPath(
            boardQuad,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.18f)),
                p.y(0f), p.y(8f),
            ),
        )
        drawPath(boardQuad, Color.Black.copy(alpha = 0.55f), style = Stroke(2f))

        // ---- coordinates -------------------------------------------------------------------
        if (showCoords) {
            val st = TextStyle(
                fontSize = (sqPx * 0.26f).toSp(), fontWeight = FontWeight.Medium,
                color = theme.accent.copy(alpha = 0.9f),
            )
            for (cc in 0..7) {
                val ch = if (flipped) 'h' - cc else 'a' + cc
                val l = tm.measure(ch.toString(), st)
                val o = p.pt(cc + 0.5f, 8f + m * 0.5f)
                drawText(l, topLeft = Offset(o.x - l.size.width / 2f, o.y - l.size.height / 2f))
            }
            for (rr in 0..7) {
                val ch = if (flipped) '1' + rr else '8' - rr
                val l = tm.measure(ch.toString(), st)
                val o = p.pt(-m * 0.5f, rr + 0.5f)
                drawText(l, topLeft = Offset(o.x - l.size.width / 2f, o.y - l.size.height / 2f))
            }
        }

        // ---- highlights --------------------------------------------------------------------
        fun fillSq(sq: Int, color: Color) = drawPath(quad(colOf(sq).toFloat(), rowOf(sq).toFloat()), color)
        if (lastMove != null) {
            fillSq(lastMove.from, theme.accent.copy(alpha = 0.22f))
            fillSq(lastMove.to, theme.accent.copy(alpha = 0.34f))
        }
        if (selected >= 0) fillSq(selected, theme.accent.copy(alpha = 0.50f))
        if (checkSquare >= 0) {
            val c = cellOf(checkSquare)
            val rad = c.cw * 0.75f
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFF3B30).copy(alpha = 0.85f * pulse), Color.Transparent), Offset(c.cx, c.cy), rad,
                ),
                radius = rad, center = Offset(c.cx, c.cy),
            )
        }
        for (sq in targets) {
            val c = cellOf(sq)
            val occupied = position.b[sq] != 0
            val ratio = c.ch / c.cw
            if (occupied) {
                val rw = c.cw * 0.42f
                drawOval(
                    theme.accent.copy(alpha = 0.85f), Offset(c.cx - rw, c.cy - rw * ratio), Size(2 * rw, 2 * rw * ratio),
                    style = Stroke(c.cw * 0.07f),
                )
            } else {
                val rw = c.cw * 0.17f
                drawOval(theme.accent.copy(alpha = 0.60f), Offset(c.cx - rw, c.cy - rw * ratio), Size(2 * rw, 2 * rw * ratio))
            }
        }

        // ---- arrows --------------------------------------------------------------------------
        for (ar in arrows) {
            val a = cellOf(ar.from)
            val b = cellOf(ar.to)
            val dx = b.cx - a.cx
            val dy = b.cy - a.cy
            val len = sqrt(dx * dx + dy * dy)
            if (len < 1f) continue
            val ux = dx / len
            val uy = dy / len
            val head = a.cw * 0.42f
            val bx = b.cx - ux * head * 0.6f
            val by = b.cy - uy * head * 0.6f
            drawLine(ar.color, Offset(a.cx, a.cy), Offset(bx, by), strokeWidth = a.cw * 0.15f, cap = StrokeCap.Round)
            val tipX = b.cx
            val tipY = b.cy
            val baseX = tipX - ux * head
            val baseY = tipY - uy * head
            val hw = a.cw * 0.26f
            drawPath(
                poly(Offset(tipX, tipY), Offset(baseX - uy * hw, baseY + ux * hw), Offset(baseX + uy * hw, baseY - ux * hw)),
                ar.color,
            )
        }

        // ---- pieces --------------------------------------------------------------------------
        fun drawGlyph(piece: Int, cx: Float, cy: Float, s: Float, alpha: Float) {
            val t = abs(piece)
            val white = piece > 0
            val style = TextStyle(fontSize = (sqPx * 0.92f).toSp())
            val layout = tm.measure(glyphOf(t), style)
            val w = layout.size.width.toFloat()
            val h = layout.size.height.toFloat()
            withTransform({ translate(cx, cy); scale(s, s, Offset.Zero) }) {
                val tl = Offset(-w / 2f, -h / 2f)
                drawText(
                    layout, color = if (white) theme.whiteEdge else theme.blackEdge, topLeft = tl, alpha = alpha,
                    drawStyle = Stroke(width = sqPx * 0.075f, join = StrokeJoin.Round),
                )
                drawText(layout, color = if (white) theme.whiteFill else theme.blackFill, topLeft = tl, alpha = alpha)
            }
        }
        fun drawPieceAt(piece: Int, u: Float, v: Float, lift: Float, alpha: Float) {
            val c = cell(u, v)
            val s = p.sc(v + 0.5f)
            drawOval(
                Color.Black.copy(alpha = 0.32f * alpha),
                Offset(c.cx - c.cw * 0.30f, c.cy + c.ch * 0.10f - lift * 0.15f),
                Size(c.cw * 0.60f, c.ch * 0.22f),
            )
            drawGlyph(piece, c.cx, c.cy - c.cw * 0.20f * tilt - lift, s, alpha)
        }

        val a = anim
        val e = if (a != null && startedId == a.id) progress.value else 0f
        val animating = a != null && e < 1f
        for (rr in 0..7) for (cc in 0..7) {
            val sq = squareAt(cc, rr, flipped)
            val piece = position.b[sq]
            if (piece == 0) continue
            if (animating && sq == a!!.move.to) continue
            drawPieceAt(piece, cc.toFloat(), rr.toFloat(), 0f, 1f)
        }
        if (animating && a != null) {
            val ease = e
            if (a.captured != 0 && ease < 0.6f) {
                drawPieceAt(a.captured, colOf(a.move.to).toFloat(), rowOf(a.move.to).toFloat(), 0f, 1f - ease / 0.6f)
            }
            val u = colOf(a.move.from) + (colOf(a.move.to) - colOf(a.move.from)) * ease
            val v = rowOf(a.move.from) + (rowOf(a.move.to) - rowOf(a.move.from)) * ease
            val hop = sin(PI.toFloat() * ease) * sqPx * (if (abs(a.piece) == KNIGHT) 0.55f else 0.20f)
            drawPieceAt(a.piece, u, v, hop, 1f)
        }

        // ---- capture burst ---------------------------------------------------------------------
        if (fxSq >= 0 && fx.value < 1f) {
            val q = fx.value
            val c = cellOf(fxSq)
            val col = theme.accent.copy(alpha = (1f - q) * 0.9f)
            drawCircle(col, radius = c.cw * (0.15f + 0.85f * q), center = Offset(c.cx, c.cy), style = Stroke(c.cw * 0.08f * (1f - q)))
            for (i in 0 until 8) {
                val ang = i * (PI.toFloat() / 4f)
                val dist = c.cw * 0.95f * q
                drawCircle(col, c.cw * 0.055f * (1f - q), Offset(c.cx + cos(ang) * dist, c.cy + sin(ang) * dist * (c.ch / c.cw)))
            }
        }
    }
}

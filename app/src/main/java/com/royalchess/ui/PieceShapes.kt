package com.royalchess.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.PathParser

/** Piece silhouettes on a 100x100 canvas (y down). Hand-designed; previewed offline before shipping. */
object PieceShapes {
    private val BODY = arrayOf(
        "",
        "M50,17C57,17 62,22 62,29C62,34 59,37 57,39L61,40L61,44L57,45C57,50 61,58 63,64C65,69 67,72 68,76L72,78C72,78 74,80 74,84L78,86L78,91L50,91L22,91L22,86L26,84C26,80 28,78 28,78L32,76C33,72 35,69 37,64C39,58 43,50 43,45L39,44L39,40L43,39C41,37 38,34 38,29C38,22 43,17 50,17Z",
        "M24,91L24,86L28,84L28,79C29,71,33,66,38,62C42,58,41,53,36,53C31,54,27,55,22,51C18,48,18,43,22,40C26,36,30,28,37,21L38,9L46,15L52,8C54,13,57,15,60,18C72,24,80,44,76,62C74,70,74,76,74,80L74,85L78,86L78,91Z",
        "M50,9C53.5,9 55.5,11 55.5,14C55.5,16 54.5,17.5 53,18.5C60,23 66,31 66,40C66,46 62,50 58,52L61,54L61,58L57,59C57,63 62,68 64,74L70,78C72,78 74,80 74,84L78,86L78,91L50,91L22,91L22,86L26,84C26,80 28,78 30,78L36,74C38,68 43,63 43,59L39,58L39,54L42,52C38,50 34,46 34,40C34,31 40,23 47,18.5C45.5,17.5 44.5,16 44.5,14C44.5,11 46.5,9 50,9Z",
        "M50,14L57,14L57,21L63,21L63,14L72,14L72,27L66,31L66,60L70,65L70,76L74,79C72,78 74,80 74,84L78,86L78,91L50,91L22,91L22,86L26,84C26,80 28,78 26,79L30,76L30,65L34,60L34,31L28,27L28,14L37,14L37,21L43,21L43,14L50,14Z",
        "M50,10L55,24L62,13L66,28L75,20L70,42C68,48 64,52 62,55L64,57L64,60L60,61C60,65 65,70 66,75L71,78C72,78 74,80 74,84L78,86L78,91L50,91L22,91L22,86L26,84C26,80 28,78 29,78L34,75C35,70 40,65 40,61L36,60L36,57L38,55C36,52 32,48 30,42L25,20L34,28L38,13L45,24L50,10Z",
        "M50,5L54,5L54,10L59,10L59,15L54,15L54,19C62,19 68,24 68,31C68,38 63,42 59,46L62,48L62,51L58,52C58,57 64,63 66,70L70,76L72,78C72,78 74,80 74,84L78,86L78,91L50,91L22,91L22,86L26,84C26,80 28,78 28,78L30,76L34,70C36,63 42,57 42,52L38,51L38,48L41,46C37,42 32,38 32,31C32,24 38,19 46,19L46,15L41,15L41,10L46,10L46,5L50,5Z",
    )
    private val DETAIL = arrayOf(
        "",
        "M27,84L73,84",
        "M27,84L73,84",
        "M51,25L57,35M27,84L73,84",
        "M34,31L66,31M30,65L70,65M27,84L73,84",
        "M37,55L63,55M27,84L73,84",
        "M37,50L63,50M27,84L73,84",
    )
    private val KNIGHT_DOTS = "M36,30L36.1,30M23,44L23.1,44"
    private var dotsCache: Path? = null
    fun knightDots(): Path = dotsCache ?: PathParser().parsePathString(KNIGHT_DOTS).toPath().also { dotsCache = it }

    private val bodyCache = arrayOfNulls<Path>(7)
    private val detailCache = arrayOfNulls<Path>(7)

    fun body(type: Int): Path = bodyCache[type] ?: PathParser().parsePathString(BODY[type]).toPath().also { bodyCache[type] = it }
    fun detail(type: Int): Path = detailCache[type] ?: PathParser().parsePathString(DETAIL[type]).toPath().also { detailCache[type] = it }
}

/** Draws a piece centred at (cx, cy). `unit` = pixels per 100-unit viewbox. type: 1..6, white = piece colour. */
fun DrawScope.drawVectorPiece(type: Int, white: Boolean, theme: BoardTheme, cx: Float, cy: Float, unit: Float, alpha: Float = 1f) {
    val fill = if (white) theme.whiteFill else theme.blackFill
    val edge = if (white) theme.whiteEdge else theme.blackEdge
    val body = PieceShapes.body(type)
    withTransform({ translate(cx, cy); scale(unit, unit, Offset.Zero); translate(-50f, -52f) }) {
        drawPath(body, edge, alpha = alpha, style = Stroke(width = 3.6f, join = StrokeJoin.Round))
        drawPath(
            body,
            Brush.linearGradient(
                listOf(lerp(fill, Color.White, 0.25f), fill, lerp(fill, Color.Black, 0.28f)),
                Offset(28f, 4f), Offset(74f, 96f),
            ),
            alpha = alpha,
        )
        drawPath(PieceShapes.detail(type), edge, alpha = alpha, style = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (type == 2) drawPath(PieceShapes.knightDots(), edge, alpha = alpha, style = Stroke(width = 4.4f, cap = StrokeCap.Round))
    }
}

@Composable
fun PieceIcon(type: Int, white: Boolean, theme: BoardTheme, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        drawVectorPiece(type, white, theme, this.size.width / 2f, this.size.height / 2f, this.size.width * 0.98f / 100f)
    }
}

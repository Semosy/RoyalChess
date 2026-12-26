package com.royalchess.chess

import kotlin.math.abs

const val PAWN = 1
const val KNIGHT = 2
const val BISHOP = 3
const val ROOK = 4
const val QUEEN = 5
const val KING = 6

/** Squares are 0..63: index = rank * 8 + file (a1 = 0, h8 = 63). Pieces: +white / -black. */
data class Move(val from: Int, val to: Int, val promo: Int = 0)

enum class Status { ONGOING, CHECKMATE, STALEMATE, DRAW_FIFTY, DRAW_MATERIAL }

fun sqName(s: Int): String = "${'a' + (s and 7)}${'1' + (s shr 3)}"

private val KN = intArrayOf(1, 2, 2, 1, 2, -1, 1, -2, -1, -2, -2, -1, -2, 1, -1, 2)
private val KG = intArrayOf(1, 0, 1, 1, 0, 1, -1, 1, -1, 0, -1, -1, 0, -1, 1, -1)
private val DG = intArrayOf(1, 1, 1, -1, -1, 1, -1, -1)
private val OR = intArrayOf(1, 0, -1, 0, 0, 1, 0, -1)
private val CASTLE_MASK = IntArray(64) { 15 }.also {
    it[4] = 12; it[0] = 13; it[7] = 14
    it[60] = 3; it[56] = 7; it[63] = 11
}

class Position(
    val b: IntArray,
    val whiteToMove: Boolean,
    /** bit0 = white O-O, bit1 = white O-O-O, bit2 = black O-O, bit3 = black O-O-O */
    val castling: Int,
    val ep: Int,
    val halfmove: Int,
    val fullmove: Int,
) {
    private var legalCache: List<Move>? = null

    fun isCapture(m: Move): Boolean {
        if (b[m.to] != 0) return true
        return abs(b[m.from]) == PAWN && (m.from and 7) != (m.to and 7)
    }

    fun kingSquare(white: Boolean): Int {
        val k = if (white) KING else -KING
        for (i in 0 until 64) if (b[i] == k) return i
        return -1
    }

    fun inCheck(white: Boolean): Boolean {
        val ks = kingSquare(white)
        return ks >= 0 && attacked(ks, !white)
    }

    private fun stepAttack(f: Int, r: Int, tbl: IntArray, piece: Int): Boolean {
        var i = 0
        while (i < tbl.size) {
            val nf = f + tbl[i]
            val nr = r + tbl[i + 1]
            if (nf in 0..7 && nr in 0..7 && b[nr * 8 + nf] == piece) return true
            i += 2
        }
        return false
    }

    private fun rayAttack(f: Int, r: Int, dirs: IntArray, p1: Int, p2: Int): Boolean {
        var i = 0
        while (i < dirs.size) {
            var nf = f + dirs[i]
            var nr = r + dirs[i + 1]
            while (nf in 0..7 && nr in 0..7) {
                val p = b[nr * 8 + nf]
                if (p != 0) {
                    if (p == p1 || p == p2) return true
                    break
                }
                nf += dirs[i]
                nr += dirs[i + 1]
            }
            i += 2
        }
        return false
    }

    fun attacked(sq: Int, byWhite: Boolean): Boolean {
        val f = sq and 7
        val r = sq shr 3
        val s = if (byWhite) 1 else -1
        val pr = r - s
        if (pr in 0..7) {
            if (f > 0 && b[pr * 8 + f - 1] == s * PAWN) return true
            if (f < 7 && b[pr * 8 + f + 1] == s * PAWN) return true
        }
        if (stepAttack(f, r, KN, s * KNIGHT)) return true
        if (stepAttack(f, r, KG, s * KING)) return true
        if (rayAttack(f, r, DG, s * BISHOP, s * QUEEN)) return true
        if (rayAttack(f, r, OR, s * ROOK, s * QUEEN)) return true
        return false
    }

    private fun addPawn(out: MutableList<Move>, from: Int, to: Int, promo: Boolean) {
        if (promo) {
            out.add(Move(from, to, QUEEN)); out.add(Move(from, to, ROOK))
            out.add(Move(from, to, BISHOP)); out.add(Move(from, to, KNIGHT))
        } else out.add(Move(from, to))
    }

    fun pseudoMoves(): List<Move> {
        val out = ArrayList<Move>(48)
        val w = whiteToMove
        val us = if (w) 1 else -1
        for (sq in 0 until 64) {
            val p = b[sq]
            if (p == 0 || (p > 0) != w) continue
            val t = abs(p)
            val f = sq and 7
            val r = sq shr 3
            when (t) {
                PAWN -> {
                    val nr = r + us
                    if (nr in 0..7) {
                        val promo = nr == 0 || nr == 7
                        val one = nr * 8 + f
                        if (b[one] == 0) {
                            addPawn(out, sq, one, promo)
                            if (r == (if (w) 1 else 6) && b[one + us * 8] == 0) out.add(Move(sq, one + us * 8))
                        }
                        for (df in -1..1 step 2) {
                            val nf = f + df
                            if (nf < 0 || nf > 7) continue
                            val to = nr * 8 + nf
                            val tp = b[to]
                            if (tp != 0 && (tp > 0) != w) addPawn(out, sq, to, promo)
                            else if (to == ep && tp == 0) out.add(Move(sq, to))
                        }
                    }
                }
                KNIGHT, KING -> {
                    val tb = if (t == KNIGHT) KN else KG
                    var i = 0
                    while (i < 16) {
                        val nf = f + tb[i]
                        val nr = r + tb[i + 1]
                        i += 2
                        if (nf < 0 || nf > 7 || nr < 0 || nr > 7) continue
                        val to = nr * 8 + nf
                        val tp = b[to]
                        if (tp == 0 || (tp > 0) != w) out.add(Move(sq, to))
                    }
                }
                else -> {
                    for (dirs in arrayOf(DG, OR)) {
                        if (dirs === DG && t == ROOK) continue
                        if (dirs === OR && t == BISHOP) continue
                        var i = 0
                        while (i < 8) {
                            var nf = f + dirs[i]
                            var nr = r + dirs[i + 1]
                            while (nf in 0..7 && nr in 0..7) {
                                val to = nr * 8 + nf
                                val tp = b[to]
                                if (tp == 0) out.add(Move(sq, to))
                                else {
                                    if ((tp > 0) != w) out.add(Move(sq, to))
                                    break
                                }
                                nf += dirs[i]
                                nr += dirs[i + 1]
                            }
                            i += 2
                        }
                    }
                }
            }
        }
        // Castling
        if (w) {
            if (castling and 1 != 0 && b[4] == KING && b[5] == 0 && b[6] == 0 && b[7] == ROOK &&
                !attacked(4, false) && !attacked(5, false) && !attacked(6, false)) out.add(Move(4, 6))
            if (castling and 2 != 0 && b[4] == KING && b[1] == 0 && b[2] == 0 && b[3] == 0 && b[0] == ROOK &&
                !attacked(4, false) && !attacked(3, false) && !attacked(2, false)) out.add(Move(4, 2))
        } else {
            if (castling and 4 != 0 && b[60] == -KING && b[61] == 0 && b[62] == 0 && b[63] == -ROOK &&
                !attacked(60, true) && !attacked(61, true) && !attacked(62, true)) out.add(Move(60, 62))
            if (castling and 8 != 0 && b[60] == -KING && b[57] == 0 && b[58] == 0 && b[59] == 0 && b[56] == -ROOK &&
                !attacked(60, true) && !attacked(59, true) && !attacked(58, true)) out.add(Move(60, 58))
        }
        return out
    }

    fun make(m: Move): Position {
        val nb = b.copyOf()
        val p = nb[m.from]
        val t = abs(p)
        val cap = nb[m.to]
        var newEp = -1
        nb[m.to] = p
        nb[m.from] = 0
        if (t == PAWN) {
            if (m.to == ep && cap == 0 && (m.from and 7) != (m.to and 7)) {
                nb[(m.from shr 3) * 8 + (m.to and 7)] = 0
            }
            if (abs((m.to shr 3) - (m.from shr 3)) == 2) newEp = (m.from + m.to) / 2
            if (m.promo != 0) nb[m.to] = if (p > 0) m.promo else -m.promo
        } else if (t == KING && abs((m.to and 7) - (m.from and 7)) == 2) {
            if (m.to > m.from) { nb[m.to - 1] = nb[m.to + 1]; nb[m.to + 1] = 0 }
            else { nb[m.to + 1] = nb[m.to - 2]; nb[m.to - 2] = 0 }
        }
        val c = castling and CASTLE_MASK[m.from] and CASTLE_MASK[m.to]
        val hm = if (t == PAWN || cap != 0) 0 else halfmove + 1
        return Position(nb, !whiteToMove, c, newEp, hm, fullmove + if (whiteToMove) 0 else 1)
    }

    fun legalMoves(): List<Move> {
        legalCache?.let { return it }
        val res = ArrayList<Move>(40)
        for (m in pseudoMoves()) if (!make(m).inCheck(whiteToMove)) res.add(m)
        legalCache = res
        return res
    }

    /** Legal captures and promotions only (used by quiescence search). */
    fun legalTactical(): List<Move> {
        val res = ArrayList<Move>(16)
        for (m in pseudoMoves()) {
            if ((isCapture(m) || m.promo != 0) && !make(m).inCheck(whiteToMove)) res.add(m)
        }
        return res
    }

    private fun insufficientMaterial(): Boolean {
        var minors = 0
        for (p in b) {
            val t = abs(p)
            if (t == PAWN || t == ROOK || t == QUEEN) return false
            if (t == KNIGHT || t == BISHOP) minors++
        }
        return minors <= 1
    }

    fun status(): Status {
        if (legalMoves().isEmpty()) return if (inCheck(whiteToMove)) Status.CHECKMATE else Status.STALEMATE
        if (halfmove >= 100) return Status.DRAW_FIFTY
        if (insufficientMaterial()) return Status.DRAW_MATERIAL
        return Status.ONGOING
    }

    /** Standard algebraic notation for a legal move in this position. */
    fun san(m: Move): String {
        val p = b[m.from]
        val t = abs(p)
        val sb = StringBuilder()
        val cap = isCapture(m)
        if (t == KING && abs((m.to and 7) - (m.from and 7)) == 2) {
            sb.append(if (m.to > m.from) "O-O" else "O-O-O")
        } else {
            if (t != PAWN) {
                sb.append("PNBRQK"[t - 1])
                val others = legalMoves().filter { it.to == m.to && it.from != m.from && abs(b[it.from]) == t }
                if (others.isNotEmpty()) {
                    val sameFile = others.any { (it.from and 7) == (m.from and 7) }
                    val sameRank = others.any { (it.from shr 3) == (m.from shr 3) }
                    if (!sameFile) sb.append('a' + (m.from and 7))
                    else if (!sameRank) sb.append('1' + (m.from shr 3))
                    else sb.append(sqName(m.from))
                }
            } else if (cap) sb.append('a' + (m.from and 7))
            if (cap) sb.append('x')
            sb.append(sqName(m.to))
            if (m.promo != 0) sb.append('=').append("PNBRQK"[m.promo - 1])
        }
        val n = make(m)
        if (n.inCheck(n.whiteToMove)) sb.append(if (n.legalMoves().isEmpty()) '#' else '+')
        return sb.toString()
    }

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 7 downTo 0) {
            var empty = 0
            for (f in 0..7) {
                val p = b[r * 8 + f]
                if (p == 0) { empty++; continue }
                if (empty > 0) { sb.append(empty); empty = 0 }
                val ch = "pnbrqk"[abs(p) - 1]
                sb.append(if (p > 0) ch.uppercaseChar() else ch)
            }
            if (empty > 0) sb.append(empty)
            if (r > 0) sb.append('/')
        }
        sb.append(if (whiteToMove) " w " else " b ")
        if (castling == 0) sb.append('-') else {
            if (castling and 1 != 0) sb.append('K')
            if (castling and 2 != 0) sb.append('Q')
            if (castling and 4 != 0) sb.append('k')
            if (castling and 8 != 0) sb.append('q')
        }
        sb.append(' ').append(if (ep < 0) "-" else sqName(ep))
        sb.append(' ').append(halfmove).append(' ').append(fullmove)
        return sb.toString()
    }

    /** Position identity for repetition detection (no move counters). */
    fun key(): String = toFen().substringBeforeLast(' ').substringBeforeLast(' ')

    companion object {
        const val START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun start(): Position = fromFen(START)

        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(" ")
            val b = IntArray(64)
            var r = 7
            var f = 0
            for (ch in parts[0]) {
                when {
                    ch == '/' -> { r--; f = 0 }
                    ch.isDigit() -> f += ch.digitToInt()
                    else -> {
                        val t = "pnbrqk".indexOf(ch.lowercaseChar()) + 1
                        b[r * 8 + f] = if (ch.isUpperCase()) t else -t
                        f++
                    }
                }
            }
            var c = 0
            for (ch in parts.getOrElse(2) { "-" }) {
                c = c or when (ch) { 'K' -> 1; 'Q' -> 2; 'k' -> 4; 'q' -> 8; else -> 0 }
            }
            val epStr = parts.getOrElse(3) { "-" }
            val ep = if (epStr == "-") -1 else (epStr[1] - '1') * 8 + (epStr[0] - 'a')
            return Position(
                b, parts.getOrElse(1) { "w" } == "w", c, ep,
                parts.getOrNull(4)?.toIntOrNull() ?: 0,
                parts.getOrNull(5)?.toIntOrNull() ?: 1,
            )
        }
    }
}

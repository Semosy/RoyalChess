package com.royalchess.chess

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class Scored(val move: Move, val score: Int)
data class Choice(val move: Move, val score: Int, val prob: Double)

/** depth = search depth; temp = softmax temperature in centipawns (higher = more human-like mistakes). */
data class LevelCfg(val depth: Int, val temp: Int)

val LEVELS = listOf(
    LevelCfg(1, 900), LevelCfg(1, 450), LevelCfg(2, 300), LevelCfg(2, 180), LevelCfg(2, 110),
    LevelCfg(3, 80), LevelCfg(3, 40), LevelCfg(3, 15), LevelCfg(4, 6), LevelCfg(4, 0),
)

object Engine {
    const val MATE = 100_000
    private const val INF = 1_000_000
    private val VAL = intArrayOf(0, 100, 320, 330, 500, 900, 0)

    // Piece-square tables (white's view, rank 8 first).
    private val PST = arrayOf(
        intArrayOf(),
        intArrayOf( // pawn
            0, 0, 0, 0, 0, 0, 0, 0, 50, 50, 50, 50, 50, 50, 50, 50, 10, 10, 20, 30, 30, 20, 10, 10,
            5, 5, 10, 25, 25, 10, 5, 5, 0, 0, 0, 20, 20, 0, 0, 0, 5, -5, -10, 0, 0, -10, -5, 5,
            5, 10, 10, -20, -20, 10, 10, 5, 0, 0, 0, 0, 0, 0, 0, 0,
        ),
        intArrayOf( // knight
            -50, -40, -30, -30, -30, -30, -40, -50, -40, -20, 0, 0, 0, 0, -20, -40,
            -30, 0, 10, 15, 15, 10, 0, -30, -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30, -30, 5, 10, 15, 15, 10, 5, -30,
            -40, -20, 0, 5, 5, 0, -20, -40, -50, -40, -30, -30, -30, -30, -40, -50,
        ),
        intArrayOf( // bishop
            -20, -10, -10, -10, -10, -10, -10, -20, -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 10, 10, 5, 0, -10, -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 10, 10, 10, 10, 0, -10, -10, 10, 10, 10, 10, 10, 10, -10,
            -10, 5, 0, 0, 0, 0, 5, -10, -20, -10, -10, -10, -10, -10, -10, -20,
        ),
        intArrayOf( // rook
            0, 0, 0, 0, 0, 0, 0, 0, 5, 10, 10, 10, 10, 10, 10, 5, -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5, 0, 0, 0, 5, 5, 0, 0, 0,
        ),
        intArrayOf( // queen
            -20, -10, -10, -5, -5, -10, -10, -20, -10, 0, 0, 0, 0, 0, 0, -10,
            -10, 0, 5, 5, 5, 5, 0, -10, -5, 0, 5, 5, 5, 5, 0, -5,
            0, 0, 5, 5, 5, 5, 0, -5, -10, 5, 5, 5, 5, 5, 0, -10,
            -10, 0, 5, 0, 0, 0, 0, -10, -20, -10, -10, -5, -5, -10, -10, -20,
        ),
        intArrayOf( // king (middlegame)
            -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30,
            -20, -30, -30, -40, -40, -30, -30, -20, -10, -20, -20, -20, -20, -20, -20, -10,
            20, 20, 0, 0, 0, 0, 20, 20, 20, 30, 10, 0, 0, 10, 30, 20,
        ),
    )
    private val KING_END = intArrayOf(
        -50, -40, -30, -20, -20, -30, -40, -50, -30, -20, -10, 0, 0, -10, -20, -30,
        -30, -10, 20, 30, 30, 20, -10, -30, -30, -10, 30, 40, 40, 30, -10, -30,
        -30, -10, 30, 40, 40, 30, -10, -30, -30, -10, 20, 30, 30, 20, -10, -30,
        -30, -30, 0, 0, 0, 0, -30, -30, -50, -30, -30, -30, -30, -30, -30, -50,
    )

    /** Static evaluation in centipawns from the side-to-move's point of view. */
    fun evaluate(pos: Position): Int {
        val b = pos.b
        var nonPawn = 0
        for (p in b) {
            val t = abs(p)
            if (t != 0 && t != PAWN && t != KING) nonPawn += VAL[t]
        }
        val endgame = nonPawn <= 2600
        var score = 0
        var wb = 0
        var bb = 0
        for (sq in 0 until 64) {
            val p = b[sq]
            if (p == 0) continue
            val t = abs(p)
            val f = sq and 7
            val r = sq shr 3
            val idx = if (p > 0) (7 - r) * 8 + f else r * 8 + f
            val table = if (t == KING && endgame) KING_END else PST[t]
            val v = VAL[t] + table[idx]
            if (p > 0) { score += v; if (t == BISHOP) wb++ } else { score -= v; if (t == BISHOP) bb++ }
        }
        if (wb >= 2) score += 30
        if (bb >= 2) score -= 30
        return if (pos.whiteToMove) score else -score
    }

    private fun orderScore(pos: Position, m: Move): Int {
        val victim = abs(pos.b[m.to])
        val attacker = abs(pos.b[m.from])
        var s = 0
        if (victim != 0) s += 10 * VAL[victim] - VAL[attacker]
        else if (attacker == PAWN && (m.from and 7) != (m.to and 7)) s += 900
        if (m.promo != 0) s += VAL[m.promo]
        return s
    }

    private fun ordered(pos: Position, moves: List<Move>): List<Move> =
        moves.sortedByDescending { orderScore(pos, it) }

    private fun quiesce(pos: Position, alphaIn: Int, beta: Int, qd: Int): Int {
        var alpha = alphaIn
        val stand = evaluate(pos)
        if (stand >= beta) return beta
        if (stand > alpha) alpha = stand
        if (qd >= 4) return alpha
        for (m in ordered(pos, pos.legalTactical())) {
            val s = -quiesce(pos.make(m), -beta, -alpha, qd + 1)
            if (s >= beta) return beta
            if (s > alpha) alpha = s
        }
        return alpha
    }

    private fun search(pos: Position, depth: Int, alphaIn: Int, beta: Int, ply: Int): Int {
        var alpha = alphaIn
        if (pos.halfmove >= 100) return 0
        if (depth <= 0) return quiesce(pos, alpha, beta, 0)
        val moves = pos.legalMoves()
        if (moves.isEmpty()) return if (pos.inCheck(pos.whiteToMove)) -MATE + ply else 0
        for (m in ordered(pos, moves)) {
            val s = -search(pos.make(m), depth - 1, -beta, -alpha, ply + 1)
            if (s >= beta) return beta
            if (s > alpha) alpha = s
        }
        return alpha
    }

    /**
     * Score every legal move for the side to move (centipawns, that side's view).
     * Moves worse than best - margin may be returned as upper bounds only.
     */
    fun scoreMoves(pos: Position, depth: Int, margin: Int = 100_000): List<Scored> {
        val out = ArrayList<Scored>()
        var best = -INF
        for (m in ordered(pos, pos.legalMoves())) {
            val alpha = if (best == -INF) -INF else max(-INF, best - margin)
            val s = -search(pos.make(m), depth - 1, -INF, -alpha, 1)
            if (s > best) best = s
            out.add(Scored(m, s))
        }
        return out.sortedByDescending { it.score }
    }

    /**
     * Human-like move distribution for the given bot level. The same model drives the bot's
     * choice and the coach's "what might they reply?" preview.
     */
    fun distribution(pos: Position, level: Int, maxDepth: Int = 4): List<Choice> {
        val cfg = LEVELS[level.coerceIn(1, 10) - 1]
        val scored = scoreMoves(pos, min(cfg.depth, maxDepth), margin = 500)
        if (scored.isEmpty()) return emptyList()
        val top = scored[0].score.coerceIn(-1500, 1500)
        if (cfg.temp == 0) {
            val best = scored.filter { it.score >= scored[0].score }
            return best.map { Choice(it.move, it.score, 1.0 / best.size) } +
                scored.drop(best.size).map { Choice(it.move, it.score, 0.0) }
        }
        val w = scored.map { exp((it.score.coerceIn(-1500, 1500) - top).toDouble() / cfg.temp) }
        val sum = w.sum()
        return scored.mapIndexed { i, s -> Choice(s.move, s.score, w[i] / sum) }
            .sortedByDescending { it.prob }
    }

    fun chooseMove(pos: Position, level: Int): Move {
        val moves = pos.legalMoves()
        if (moves.size == 1) return moves[0]
        val dist = distribution(pos, level)
        var r = Random.nextDouble()
        for (c in dist) {
            r -= c.prob
            if (r <= 0) return c.move
        }
        return dist.first().move
    }
}

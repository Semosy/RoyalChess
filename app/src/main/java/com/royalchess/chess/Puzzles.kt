package com.royalchess.chess

class Puzzle(val fen: String, val mateIn: Int, /** first move in UCI, e.g. "a1a8" */ val solution: String)

/** White to move in every puzzle. All verified offline: unique mating move (mate in 1) or unique first move forcing mate (mate in 2). */
val PUZZLES = listOf(
    Puzzle("k7/pp2B3/8/8/8/8/5K2/3R4 w - - 0 1", 1, "d1d8"),
    Puzzle("1k6/p1p5/8/4R3/8/8/3K2B1/8 w - - 0 1", 1, "e5e8"),
    Puzzle("k2b4/p7/8/1R6/8/3N4/8/5B1K w - - 0 1", 1, "f1g2"),
    Puzzle("1k6/ppp5/7B/8/8/1K6/3Q4/7N w - - 0 1", 1, "d2d8"),
    Puzzle("1k5N/1p6/8/5p2/8/7K/1Q1R4/1R6 w - - 0 1", 1, "b2b7"),
    Puzzle("1k6/ppp5/2B5/8/6P1/5K2/8/3R4 w - - 0 1", 1, "d1d8"),
    Puzzle("5kN1/4ppp1/4p3/8/3Q4/8/1K6/8 w - - 0 1", 1, "d4d8"),
    Puzzle("2b1N2k/6pp/6P1/8/8/7Q/8/1K6 w - - 0 1", 1, "h3h7"),
    Puzzle("1k6/ppp5/8/2N1P3/8/5R2/B7/K7 w - - 0 1", 1, "f3f8"),
    Puzzle("3n3k/6pp/3R4/7p/6BN/8/K7/8 w - - 0 1", 1, "d6d8"),
    Puzzle("7k/Np4pp/8/8/2Q5/K6B/1R6/8 w - - 0 1", 1, "c4c8"),
    Puzzle("2k5/1ppp3N/8/8/8/2Q1PB2/8/4K3 w - - 0 1", 1, "c3h8"),
    Puzzle("6k1/5ppp/2R3P1/3Bp3/8/1K6/4B3/8 w - - 0 1", 1, "c6c8"),
    Puzzle("1k5n/ppp5/7P/2p5/B7/K7/3B4/4R3 w - - 0 1", 1, "e1e8"),
    Puzzle("7k/6p1/3R1r2/8/4B3/K7/8/8 w - - 0 1", 2, "d6d8"),
    Puzzle("6k1/1B3pp1/6B1/8/4N3/3K4/3Q4/8 w - - 0 1", 2, "d2a2"),
    Puzzle("k7/p2P1p2/2N5/7B/8/7K/3R4/8 w - - 0 1", 2, "d2b2"),
    Puzzle("6k1/5ppp/R2n4/8/8/1K2Q3/8/8 w - - 0 1", 2, "a6a8"),
    Puzzle("k7/pp1b1R2/1p1B4/8/8/1K6/4B3/8 w - - 0 1", 2, "f7f8"),
    Puzzle("N6k/6pp/4rB2/8/5P2/2K5/3R4/8 w - - 0 1", 2, "d2d8"),
    Puzzle("6k1/2pR1p1p/3B4/8/8/R7/N1K5/8 w - - 0 1", 2, "a3g3"),
    Puzzle("7k/5ppp/1n6/Q5R1/3P4/8/7K/8 w - - 0 1", 2, "a5e5"),
)

/** Forced-mate solver used to judge puzzle answers. */
object Mate {
    /** True if the side to move can force checkmate within n of its own moves. */
    fun mateIn(p: Position, n: Int): Boolean {
        for (m in p.legalMoves()) {
            val q = p.make(m)
            val ql = q.legalMoves()
            if (ql.isEmpty()) {
                if (q.inCheck(q.whiteToMove)) return true
                continue
            }
            if (n > 1 && ql.all { mateIn(q.make(it), n - 1) }) return true
        }
        return false
    }

    fun isMate(p: Position): Boolean = p.legalMoves().isEmpty() && p.inCheck(p.whiteToMove)
}

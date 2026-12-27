package com.royalchess.chess

class Opening(val en: String, val ar: String, val eco: String)

/** Opening names keyed by the first four FEN fields. Data adapted from the Chess-3D project (MIT), see THIRD_PARTY_NOTICES.md. */
object Openings {
    private val MAP: Map<String, Opening> = mapOf(
        "r1bqkbnr/pppp1ppp/2n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq -" to Opening("Ruy Lopez", "روي لوبيز", "C60"),
        "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("Sicilian Defense", "الدفاع الصقلي", "B20"),
        "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("French Defense", "الدفاع الفرنسي", "C00"),
        "rnbqkbnr/pp1ppppp/2p5/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("Caro-Kann Defense", "دفاع كارو-كان", "B10"),
        "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq -" to Opening("Italian Game", "اللعبة الإيطالية", "C50"),
        "rnbqkbnr/ppp1pppp/8/3p4/2PP4/8/PP2PPPP/RNBQKBNR b KQkq -" to Opening("Queen's Gambit", "مناورة الوزير", "D06"),
        "rnbqkb1r/pppppp1p/5np1/8/2PP4/8/PP2PPPP/RNBQKBNR w KQkq -" to Opening("King's Indian Defense", "الدفاع الهندي الملكي", "E60"),
        "rnbqk2r/pppp1ppp/4pn2/8/2PP4/2b2N2/PP2PPPP/RNBQKB1R w KQkq -" to Opening("Nimzo-Indian Defense", "دفاع نيمزو-الهندي", "E20"),
        "rnbqkbnr/pppppppp/8/8/2P5/8/PP1PPPPP/RNBQKBNR b KQkq -" to Opening("English Opening", "الافتتاح الإنجليزي", "A10"),
        "rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq -" to Opening("Réti Opening", "افتتاح ريتي", "A04"),
        "rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("Scandinavian Defense", "الدفاع الإسكندنافي", "B01"),
        "rnbqkbnr/ppp1pppp/3p4/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("Pirc Defense", "دفاع بيرك", "B07"),
        "rnbqkb1r/pppppppp/5n2/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("Alekhine's Defense", "دفاع ألخين", "B02"),
        "rnbqkbnr/pppppp1p/6p1/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq -" to Opening("Modern Defense", "الدفاع الحديث", "B06"),
        "rnbqkbnr/ppppp1pp/8/5p2/3P4/8/PPP1PPPP/RNBQKBNR w KQkq -" to Opening("Dutch Defense", "الدفاع الهولندي", "A80"),
        "r1bqkbnr/pppp1ppp/2n5/4p3/3PP3/5N2/PPP2PPP/RNBQKB1R b KQkq -" to Opening("Scotch Game", "اللعبة الاسكتلندية", "C45"),
        "r1bqkb1r/pppp1ppp/2n2n2/4p3/4P3/2N2N2/PPPP1PPP/R1BQKB1R w KQkq -" to Opening("Four Knights Game", "لعبة الأحصنة الأربعة", "C47"),
        "rnbqkbnr/ppp2ppp/3p4/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -" to Opening("Philidor Defense", "دفاع فيليدور", "C41"),
        "rnbqkb1r/pppp1ppp/5n2/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq -" to Opening("Petrov's Defense", "دفاع بيتروف", "C42"),
        "rnbqkbnr/pppp1ppp/8/4p3/4PP2/8/PPPP2PP/RNBQKBNR b KQkq -" to Opening("King's Gambit", "مناورة الملك", "C30"),
        "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/1P3N2/P1PP1PPP/RNBQK2R b KQkq -" to Opening("Evans Gambit", "مناورة إيفانز", "C51"),
        "rnbqkbnr/ppp1pppp/8/3p4/3P1B2/8/PPP1PPPP/RN1QKBNR b KQkq -" to Opening("London System", "نظام لندن", "D02"),
        "rnbqkbnr/ppppp1pp/8/5p2/3P2B1/8/PPP1PPPP/RNBQK1NR b KQkq -" to Opening("Trompowsky Attack", "هجوم ترومبوفسكي", "A45"),
        "rnbqkb1r/ppp1pp1p/5np1/3p4/2PP4/2N5/PP2PPPP/R1BQKBNR w KQkq -" to Opening("Grünfeld Defense", "دفاع غرونفيلد", "D80"),
        "rnbqkbnr/pp2pppp/2p5/3p4/2PP4/8/PP2PPPP/RNBQKBNR w KQkq -" to Opening("Slav Defense", "الدفاع السلافي", "D10"),
        "rnbqkb1r/pp3ppp/2p1pn2/3p4/2PP4/2N2N2/PP2PPPP/R1BQKB1R w KQkq -" to Opening("Semi-Slav Defense", "دفاع شبه السلافي", "D43"),
        "rnbqkb1r/pppppp1p/5np1/8/2PP4/6P1/PP2PP1P/RNBQKBNR b KQkq -" to Opening("Catalan Opening", "الافتتاح الكتالوني", "E00"),
        "rnbqkb1r/pp1ppppp/5n2/2p5/2PP4/8/PP2PPPP/RNBQKBNR w KQkq -" to Opening("Benoni Defense", "دفاع بينوني", "A56"),
        "rn1qkb1r/1p2pppp/p2p1n2/8/3NP1b1/2N5/PPP2PPP/R1BQKB1R w KQkq -" to Opening("Sicilian Defense: Najdorf Variation", "الدفاع الصقلي: تنويعة نايدورف", "B90"),
        "rnbqkb1r/pp2pp1p/3p1np1/8/3NP3/2N5/PPP2PPP/R1BQKB1R w KQkq -" to Opening("Sicilian Defense: Dragon Variation", "الدفاع الصقلي: تنويعة التنين", "B70"),
    )

    fun find(pos: Position): Opening? = MAP[pos.key()]
}

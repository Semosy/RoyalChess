package com.royalchess

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.royalchess.chess.Engine
import com.royalchess.chess.Move
import com.royalchess.chess.Opening
import com.royalchess.chess.Openings
import com.royalchess.chess.Position
import com.royalchess.chess.Scored
import com.royalchess.chess.Status
import com.royalchess.ui.MoveAnim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class Mode { VS_BOT, TWO_PLAYERS }
enum class Reason { MATE, STALEMATE, FIFTY, MATERIAL, REPETITION, RESIGN }
enum class Verdict { MATE, BEST, EXCELLENT, GOOD, INACCURACY, MISTAKE, BLUNDER }

data class GameResult(val winnerWhite: Boolean?, val reason: Reason)
data class Reply(val move: Move, val san: String, val prob: Double)
data class PendingInfo(
    val move: Move,
    val san: String,
    val replies: List<Reply>,
    val otherProb: Double,
    /** Evaluation after the move, in centipawns from the human's point of view. */
    val evalCp: Int,
    val verdict: Verdict,
    val bestSan: String?,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("royal_chess", Context.MODE_PRIVATE)

    // ---- settings (persisted) --------------------------------------------------------------
    var arabic by mutableStateOf(prefs.getBoolean("arabic", Locale.getDefault().language == "ar")); private set
    var themeId by mutableStateOf(prefs.getString("theme", "carrara") ?: "carrara"); private set
    var viewMode by mutableIntStateOf(prefs.getInt("view", 1)); private set
    var level by mutableIntStateOf(prefs.getInt("level", 1)); private set
    var coach by mutableStateOf(prefs.getBoolean("coach", true)); private set
    var sound by mutableStateOf(prefs.getBoolean("sound", true)); private set
    var opening by mutableStateOf<Opening?>(null); private set

    private val sfx = Sfx(app)
    fun chooseSound(v: Boolean) { sound = v; prefs.edit().putBoolean("sound", v).apply() }
    fun playSound(kind: Sfx.Kind) { if (sound) sfx.play(kind) }
    override fun onCleared() { sfx.release() }

    fun chooseArabic(v: Boolean) { arabic = v; prefs.edit().putBoolean("arabic", v).apply() }
    fun chooseTheme(id: String) { themeId = id; prefs.edit().putString("theme", id).apply() }
    fun chooseView(i: Int) { viewMode = i; prefs.edit().putInt("view", i).apply() }
    fun chooseLevel(l: Int) { level = l.coerceIn(1, 10); prefs.edit().putInt("level", level).apply() }
    fun chooseCoach(v: Boolean) {
        coach = v
        prefs.edit().putBoolean("coach", v).apply()
        if (!v) cancelPending() else if (humanTurn && result == null) prefetchAnalysis()
    }

    // ---- progress (persisted) ----------------------------------------------------------------
    var solved by mutableStateOf(prefs.getString("solved", "").orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()); private set
    var wins by mutableIntStateOf(prefs.getInt("wins", 0)); private set
    var losses by mutableIntStateOf(prefs.getInt("losses", 0)); private set
    var draws by mutableIntStateOf(prefs.getInt("draws", 0)); private set
    var bestBeaten by mutableIntStateOf(prefs.getInt("bestBeaten", 0)); private set
    private var recorded = false

    fun markSolved(i: Int) {
        solved = solved + i
        prefs.edit().putString("solved", solved.joinToString(",")).apply()
    }

    private fun record(r: GameResult) {
        if (recorded || mode != Mode.VS_BOT) return
        recorded = true
        when {
            r.winnerWhite == null -> draws++
            r.winnerWhite == playerWhite -> { wins++; bestBeaten = maxOf(bestBeaten, level) }
            else -> losses++
        }
        prefs.edit().putInt("wins", wins).putInt("losses", losses).putInt("draws", draws).putInt("bestBeaten", bestBeaten).apply()
    }

    // ---- game state ----------------------------------------------------------------------------
    var mode by mutableStateOf(Mode.VS_BOT); private set
    var playerWhite by mutableStateOf(true); private set
    var position by mutableStateOf(Position.start()); private set
    var lastMove by mutableStateOf<Move?>(null); private set
    var selected by mutableIntStateOf(-1); private set
    var targets by mutableStateOf<Set<Int>>(emptySet()); private set
    var anim by mutableStateOf<MoveAnim?>(null); private set
    var result by mutableStateOf<GameResult?>(null); private set
    var botThinking by mutableStateOf(false); private set
    var hasGame by mutableStateOf(false); private set
    var flipManual by mutableStateOf(false); private set
    var promotionRequest by mutableStateOf<Pair<Int, Int>?>(null); private set
    var pending by mutableStateOf<Move?>(null); private set
    var pendingInfo by mutableStateOf<PendingInfo?>(null); private set
    var hintMove by mutableStateOf<Move?>(null); private set
    var hintSan by mutableStateOf<String?>(null); private set
    val sans = mutableStateListOf<String>()

    val humanTurn: Boolean get() = mode == Mode.TWO_PLAYERS || position.whiteToMove == playerWhite
    val flipped: Boolean get() = (mode == Mode.VS_BOT && !playerWhite) != flipManual

    private val undoStack = ArrayList<Position>()
    private val moveStack = ArrayList<Move>()
    private val keys = ArrayList<String>()
    private var animId = 0L
    private var botJob: Job? = null
    private var pendingJob: Job? = null
    private var analysisJob: Job? = null
    private var analysis: List<Scored>? = null
    private var analysisKey: String? = null

    fun newGame(mode: Mode, playerWhite: Boolean) {
        cancelJobs()
        this.mode = mode
        this.playerWhite = playerWhite
        position = Position.start()
        lastMove = null; selected = -1; targets = emptySet(); anim = null; result = null
        pending = null; pendingInfo = null; hintMove = null; hintSan = null
        promotionRequest = null; flipManual = false
        sans.clear(); undoStack.clear(); moveStack.clear(); keys.clear()
        keys.add(position.key())
        analysis = null; analysisKey = null
        hasGame = true
        opening = null
        recorded = false
        afterMove()
    }

    fun onAnimDone(id: Long) { if (anim?.id == id) anim = null }

    private fun cancelJobs() {
        botJob?.cancel(); pendingJob?.cancel(); analysisJob?.cancel()
        botThinking = false
    }

    private fun afterMove() {
        val st = position.status()
        val rep = keys.count { it == keys.last() } >= 3
        val r = when {
            st == Status.CHECKMATE -> GameResult(!position.whiteToMove, Reason.MATE)
            st == Status.STALEMATE -> GameResult(null, Reason.STALEMATE)
            st == Status.DRAW_FIFTY -> GameResult(null, Reason.FIFTY)
            st == Status.DRAW_MATERIAL -> GameResult(null, Reason.MATERIAL)
            rep -> GameResult(null, Reason.REPETITION)
            else -> null
        }
        result = r
        if (r != null) { record(r); return }
        if (mode == Mode.VS_BOT && !humanTurn) startBot() else prefetchAnalysis()
    }

    private fun startBot() {
        botJob?.cancel()
        botThinking = true
        val pos = position
        val lvl = level
        botJob = viewModelScope.launch {
            val t0 = System.nanoTime()
            val mv = withContext(Dispatchers.Default) { Engine.chooseMove(pos, lvl) }
            val ms = (System.nanoTime() - t0) / 1_000_000
            if (ms < 650) delay(650 - ms)
            botThinking = false
            commit(mv)
        }
    }

    private fun commit(m: Move) {
        val before = position
        val san = before.san(m)
        val piece = before.b[m.from]
        val captured = before.b[m.to]
        undoStack.add(before); moveStack.add(m); sans.add(san)
        position = before.make(m)
        keys.add(position.key())
        lastMove = m
        selected = -1; targets = emptySet()
        pending = null; pendingInfo = null; hintMove = null; hintSan = null
        analysis = null; analysisKey = null; analysisJob?.cancel()
        anim = MoveAnim(++animId, m, piece, captured)
        Openings.find(position)?.let { opening = it }
        afterMove()
        val r = result
        val kind = when {
            r != null && r.reason == Reason.MATE ->
                if (mode == Mode.VS_BOT && r.winnerWhite == playerWhite) Sfx.Kind.WIN else Sfx.Kind.MATE
            position.inCheck(position.whiteToMove) -> Sfx.Kind.CHECK
            captured != 0 || (kotlin.math.abs(piece) == 1 && (m.from and 7) != (m.to and 7)) -> Sfx.Kind.CAPTURE
            else -> Sfx.Kind.MOVE
        }
        playSound(kind)
    }

    // ---- input ------------------------------------------------------------------------------------
    fun onSquareTap(sq: Int) {
        if (result != null || botThinking || anim != null || promotionRequest != null || !humanTurn) return
        val pm = pending
        if (pm != null) {
            if (sq == pm.to) { confirmPending(); return }
            cancelPending()
        }
        hintMove = null; hintSan = null
        val piece = position.b[sq]
        val mine = piece != 0 && (piece > 0) == position.whiteToMove
        if (selected >= 0 && sq in targets) { attempt(selected, sq); return }
        if (mine && sq != selected) {
            selected = sq
            targets = position.legalMoves().filter { it.from == sq }.map { it.to }.toSet()
        } else {
            selected = -1; targets = emptySet()
        }
    }

    private fun attempt(from: Int, to: Int) {
        val ms = position.legalMoves().filter { it.from == from && it.to == to }
        if (ms.isEmpty()) return
        if (ms.size > 1) { promotionRequest = from to to; return }
        choose(ms[0])
    }

    fun promote(piece: Int) {
        val r = promotionRequest ?: return
        promotionRequest = null
        choose(Move(r.first, r.second, piece))
    }

    fun cancelPromotion() { promotionRequest = null; selected = -1; targets = emptySet() }

    private fun choose(m: Move) { if (coach && mode == Mode.VS_BOT) beginPreview(m) else commit(m) }

    // ---- coach ----------------------------------------------------------------------------------------
    private fun beginPreview(m: Move) {
        pending = m; pendingInfo = null
        selected = -1; targets = emptySet(); hintMove = null; hintSan = null
        pendingJob?.cancel()
        val pos = position
        val lvl = level
        val cached = analysis?.takeIf { analysisKey == pos.key() }
        pendingJob = viewModelScope.launch {
            val (info, an) = withContext(Dispatchers.Default) {
                val q = pos.make(m)
                val an = cached ?: Engine.scoreMoves(pos, 3)
                val qMoves = q.legalMoves()
                val mated = qMoves.isEmpty() && q.inCheck(q.whiteToMove)
                val dist = if (qMoves.isEmpty()) emptyList() else Engine.distribution(q, lvl, maxDepth = 3)
                val evalCp = when {
                    mated -> Engine.MATE
                    qMoves.isEmpty() -> 0
                    else -> -dist.maxOf { it.score }
                }
                val best = an.maxOf { it.score }
                val mine = an.firstOrNull { it.move == m }?.score ?: best
                val loss = best - mine
                val verdict = when {
                    mated -> Verdict.MATE
                    loss <= 0 -> Verdict.BEST
                    loss <= 30 -> Verdict.EXCELLENT
                    loss <= 90 -> Verdict.GOOD
                    loss <= 200 -> Verdict.INACCURACY
                    loss <= 400 -> Verdict.MISTAKE
                    else -> Verdict.BLUNDER
                }
                val bestMove = an.maxByOrNull { it.score }?.move
                val bestSan = if (loss > 90 && bestMove != null && bestMove != m) pos.san(bestMove) else null
                val top = dist.take(3).filter { it.prob > 0.004 }
                val replies = top.map { Reply(it.move, q.san(it.move), it.prob) }
                PendingInfo(
                    m, pos.san(m), replies, (1.0 - replies.sumOf { it.prob }).coerceAtLeast(0.0),
                    evalCp, verdict, bestSan,
                ) to an
            }
            if (pending == m && position === pos) {
                pendingInfo = info
                analysis = an; analysisKey = pos.key()
            }
        }
    }

    fun confirmPending() { pending?.let { commit(it) } }

    fun cancelPending() {
        pendingJob?.cancel()
        pending = null; pendingInfo = null
    }

    private fun prefetchAnalysis() {
        if (!coach || mode != Mode.VS_BOT || !humanTurn) return
        analysisJob?.cancel()
        val pos = position
        analysisJob = viewModelScope.launch {
            val an = withContext(Dispatchers.Default) { Engine.scoreMoves(pos, 3) }
            if (position === pos) { analysis = an; analysisKey = pos.key() }
        }
    }

    fun requestHint() {
        if (!humanTurn || result != null || botThinking || anim != null) return
        cancelPending()
        selected = -1; targets = emptySet()
        val pos = position
        val cached = analysis?.takeIf { analysisKey == pos.key() }
        viewModelScope.launch {
            val an = cached ?: withContext(Dispatchers.Default) { Engine.scoreMoves(pos, 3) }
            if (position === pos) {
                analysis = an; analysisKey = pos.key()
                an.firstOrNull()?.let { hintMove = it.move; hintSan = pos.san(it.move) }
            }
        }
    }

    // ---- misc actions ------------------------------------------------------------------------------------
    fun undo() {
        if (undoStack.isEmpty() || anim != null) return
        cancelJobs()
        var n = 1
        if (mode == Mode.VS_BOT && position.whiteToMove == playerWhite) n = 2
        repeat(minOf(n, undoStack.size)) {
            position = undoStack.removeAt(undoStack.lastIndex)
            moveStack.removeAt(moveStack.lastIndex)
            sans.removeAt(sans.lastIndex)
            keys.removeAt(keys.lastIndex)
        }
        lastMove = moveStack.lastOrNull()
        result = null; selected = -1; targets = emptySet()
        pending = null; pendingInfo = null; hintMove = null; hintSan = null
        analysis = null; analysisKey = null
        afterMove()
    }

    fun resign() {
        if (result != null) return
        cancelJobs()
        val winnerWhite = if (mode == Mode.VS_BOT) !playerWhite else !position.whiteToMove
        val r = GameResult(winnerWhite, Reason.RESIGN)
        result = r
        record(r)
    }

    fun flipBoard() { flipManual = !flipManual }
}

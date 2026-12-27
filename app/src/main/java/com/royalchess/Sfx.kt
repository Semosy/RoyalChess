package com.royalchess

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** Short game sounds. move/capture/mate come from the Chess-3D project; check/win were synthesised for this app. */
class Sfx(context: Context) {
    enum class Kind { MOVE, CAPTURE, CHECK, MATE, WIN }

    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ids: Map<Kind, Int> = mapOf(
        Kind.MOVE to pool.load(context, R.raw.snd_move, 1),
        Kind.CAPTURE to pool.load(context, R.raw.snd_capture, 1),
        Kind.CHECK to pool.load(context, R.raw.snd_check, 1),
        Kind.MATE to pool.load(context, R.raw.snd_mate, 1),
        Kind.WIN to pool.load(context, R.raw.snd_win, 1),
    )

    fun play(kind: Kind) {
        ids[kind]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    fun release() = pool.release()
}

package com.lyricsflow.player.code.utils.player

import android.content.Context
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import com.lyricsflow.player.code.LyricsflowRenderFactory
import com.lyricsflow.player.data.libraries.SettingsLibrary

/**
 * Dual ExoPlayer manager for seamless AutoMix / crossfade transitions.
 *
 * Two ExoPlayer instances (playerA / playerB) alternate as the active output.
 * When a transition starts, the upcoming track is preloaded on the inactive player
 * at volume 0, then both players are faded (outgoing 1→0, incoming 0→1) so the
 * audio overlaps seamlessly — matching Apple Music's AutoMix behavior.
 *
 * MediaController wraps [activeExoPlayer] in a ForwardingPlayer for MediaSession.
 * After a crossfade, call [swap] to make the incoming player the new active player,
 * then recreate the ForwardingPlayer around the new active ExoPlayer.
 */
@OptIn(UnstableApi::class)
class DualExoPlayer(context: Context) {

    private val logTag = "DualExoPlayer"
    private val ctx = context.applicationContext

    /** Player currently audible (volume 1.0 when idle). */
    private val playerA = buildPlayer()
    /** Player preloading the next track (volume 0 until transition). */
    private val playerB = buildPlayer()

    /** Which player is currently dominant (audible). */
    private var activeIsA = true

    /** True while a crossfade transition is underway. */
    var isTransitioning: Boolean = false
        private set

    /** The currently dominant (audible) ExoPlayer. */
    val activeExoPlayer: ExoPlayer
        get() = if (activeIsA) playerA else playerB

    /** The currently inactive (preloading) ExoPlayer. */
    val inactiveExoPlayer: ExoPlayer
        get() = if (activeIsA) playerB else playerA

    @OptIn(UnstableApi::class)
    private fun buildPlayer(): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        return ExoPlayer.Builder(ctx, LyricsflowRenderFactory(ctx))
            .setAudioAttributes(audioAttributes, SettingsLibrary.AudioAttributes)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    /** Swaps which player is dominant. Caller must have already set volumes appropriately. */
    fun swap() {
        activeIsA = !activeIsA
        Log.d(logTag, "DualExoPlayer swapped active player: isA=$activeIsA")
    }

    /** Release both players. */
    fun release() {
        playerA.release()
        playerB.release()
    }
}

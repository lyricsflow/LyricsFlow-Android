package com.lyricsflow.player.code.utils.player

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.media3.common.Player
import com.lyricsflow.player.data.libraries.SettingsLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
/**
 * AutoMix / Crossfade audio transition engine (ported from Apple Music.app Smart Transitions).
 *
 * Implements a seamless volume crossfade on a single ExoPlayer:
 *
 *   1. [startFadeOut] — When the current track is within the crossfade duration of ending,
 *      fade the player volume 1.0 → 0.0 over the crossfade duration.
 *   2. [startFadeIn] — When the next track begins (ExoPlayer auto-advances), it starts at
 *      volume 0.0; fade it 0.0 → 1.0 over the crossfade duration.
 *
 * The result is a smooth blend between songs (with a brief silence at the volume=0 point)
 * that matches Apple Music's AutoMix behavior as closely as a single-player architecture allows.
 *
 * Eligibility gates:
 *   - Transitions must be enabled ([SettingsLibrary.SongTransitionsEnabled]).
 *   - A transition must not already be underway.
 *
 * Transition styles:
 *   - AutoMix: per-transition timing (ramp duration from settings).
 *   - Crossfade: fixed [SettingsLibrary.CrossfadeSeconds] ramp.
 */
@Stable
object AutoMixEngine {
    private const val TAG = "AutoMixEngine"

    /** True while a crossfade transition is actively underway (fade out or fade in). */
    @Volatile
    var isTransitioning: Boolean = false
        private set

    private var fadeJob: kotlinx.coroutines.Job? = null

    /**
     * Fade the player volume from [from] to [to] over [durationMs] milliseconds.
     */
    private fun fadeVolume(
        player: Player,
        from: Float,
        to: Float,
        durationMs: Long,
        onComplete: () -> Unit = {}
    ) {
        fadeJob?.cancel()
        isTransitioning = true

        val startTime = System.currentTimeMillis()
        val frames = 60
        val frameMs = durationMs / frames

        fadeJob = CoroutineScope(Dispatchers.Main).launch {
            for (i in 0..frames) {
                if (!SettingsLibrary.SongTransitionsEnabled || !isTransitioning) break

                val progress = i / frames.toFloat() // 0f .. 1f
                val volume = (from + (to - from) * progress).let { v ->
                    if (v < 0f) 0f else if (v > 1f) 1f else v
                }

                try {
                    player.volume = volume
                } catch (_: Exception) {
                    break
                }

                val elapsed = System.currentTimeMillis() - startTime
                val remaining = (frameMs * (i + 1) - elapsed).coerceAtLeast(0)
                if (remaining > 0) {
                    delay(remaining)
                }
            }

            try {
                player.volume = to
            } catch (_: Exception) {}

            isTransitioning = false
            fadeJob = null
            onComplete()
        }
    }

    /**
     * Start fading the current track out. Call this when the current track is within the
     * crossfade duration of ending (e.g. from a ticker watching `duration - position`).
     *
     * @param player the Player to fade out.
     * @param durationMs crossfade duration in milliseconds.
     * @param onComplete invoked when the fade-out completes.
     */
    fun startFadeOut(
        player: Player,
        durationMs: Long,
        onComplete: () -> Unit = {}
    ) {
        if (!SettingsLibrary.SongTransitionsEnabled || isTransitioning) {
            Log.d(
                TAG,
                "Fade-out skipped: enabled=${SettingsLibrary.SongTransitionsEnabled} " +
                    "transitioning=$isTransitioning"
            )
            onComplete()
            return
        }
        Log.d(TAG, "Starting fade-out: durationMs=$durationMs")
        fadeVolume(player, 1f, 0f, durationMs) {
            isTransitioning = false
            onComplete()
        }
    }

    /**
     * Start fading the next track in. Call this from [androidx.media3.player.Player.Listener.onMediaItemTransition]
     * when ExoPlayer has auto-advanced to the next track.
     *
     * @param player the Player to fade in.
     * @param durationMs crossfade duration in milliseconds.
     * @param onComplete invoked when the fade-in completes.
     */
    fun startFadeIn(
        player: Player,
        durationMs: Long,
        onComplete: () -> Unit = {}
    ) {
        if (!SettingsLibrary.SongTransitionsEnabled || isTransitioning) {
            Log.d(
                TAG,
                "Fade-in skipped: enabled=${SettingsLibrary.SongTransitionsEnabled} " +
                    "transitioning=$isTransitioning"
            )
            onComplete()
            return
        }
        Log.d(TAG, "Starting fade-in: durationMs=$durationMs")
        // Ensure the new track starts at volume 0 so the fade-in is audible.
        try { player.volume = 0f } catch (_: Exception) {}
        fadeVolume(player, 0f, 1f, durationMs) {
            isTransitioning = false
            onComplete()
        }
    }

    /**
     * Cancel any in-flight fade and restore volume to 1.0.
     */
    fun cancelTransition(player: Player) {
        fadeJob?.cancel()
        fadeJob = null
        isTransitioning = false
        try { player.volume = 1f } catch (_: Exception) {}
        Log.d(TAG, "AutoMix transition cancelled.")
    }

    /**
     * Returns the effective crossfade duration in milliseconds based on current settings.
     */
    fun effectiveCrossfadeMs(): Long {
        return when (SettingsLibrary.transitionStyleEnum()) {
            SettingsLibrary.TransitionStyleEnum.Crossfade ->
                (SettingsLibrary.CrossfadeSeconds * 1000).toLong()
            SettingsLibrary.TransitionStyleEnum.AutoMix ->
                (3.0 * 1000).toLong() // AutoMix default 3s ramp
        }
    }
}

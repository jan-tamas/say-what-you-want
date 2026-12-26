package net.tamasoft.saywhatyouwant

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The four singing bowls. They are the synthesized bowls of the Meditation
 * bell app (github.com/jan-tamas/meditation-bell, `bells/`), not recordings.
 * Their names are in [Texts.bells], in this order.
 */
enum class Bell(@RawRes val res: Int) {
    LARGE(R.raw.bowl_large),
    MEDIUM(R.raw.bowl_medium),
    SMALL(R.raw.bowl_small),
    SMALL_HIGH(R.raw.bowl_small_high);

    companion object {
        fun of(name: String?): Bell = entries.firstOrNull { it.name == name } ?: LARGE
    }
}

/**
 * Rings the gong. A bowl rings for most of a minute, and the strikes of a
 * turn that runs over come seconds apart, so several ring at once: each
 * strike is its own player, and the oldest is faded out when more than
 * [MAX_RINGING] would sound together.
 *
 * The gong plays as an alarm sound: silent mode does not mute it, and the
 * alarm volume is rarely left at zero, which the media volume often is.
 */
class Gongs(context: Context) {
    private val app = context.applicationContext
    private val scope: CoroutineScope = MainScope()
    private val ringing = ArrayDeque<MediaPlayer>()
    private var group: Job? = null

    /** [count] strikes, [gapMs] apart. A group still being struck is dropped. */
    fun ring(bell: Bell, count: Int, gapMs: Long) {
        group?.cancel()
        group = scope.launch {
            repeat(count) { i ->
                if (i > 0) delay(gapMs)
                strike(bell)
            }
        }
    }

    private fun strike(bell: Bell) {
        while (ringing.size >= MAX_RINGING) fadeOut(ringing.removeFirst(), 300)
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            app.resources.openRawResourceFd(bell.res).use { fd ->
                player.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
            player.setOnCompletionListener {
                ringing.remove(it)
                it.release()
            }
            player.prepare()
            player.start()
            ringing.addLast(player)
        } catch (e: Exception) {
            // A gong that cannot play must not take the clock down with it.
            player.release()
        }
    }

    /** Stops striking and lets what is ringing die away over [ms]. */
    fun quiet(ms: Long = 2500) {
        group?.cancel()
        group = null
        while (ringing.isNotEmpty()) fadeOut(ringing.removeFirst(), ms)
    }

    private fun fadeOut(player: MediaPlayer, ms: Long) {
        scope.launch {
            try {
                for (step in FADE_STEPS - 1 downTo 0) {
                    val volume = step.toFloat() / FADE_STEPS
                    player.setVolume(volume, volume)
                    delay(ms / FADE_STEPS)
                }
            } catch (e: IllegalStateException) {
                // Already finished and released by itself.
            } finally {
                player.release()
            }
        }
    }

    /** When the app closes: everything stops at once. */
    fun release() {
        scope.cancel()
        ringing.forEach { it.release() }
        ringing.clear()
    }

    private companion object {
        const val MAX_RINGING = 6
        const val FADE_STEPS = 15
    }
}

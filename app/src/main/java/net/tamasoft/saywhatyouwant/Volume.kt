package net.tamasoft.saywhatyouwant

import android.content.Context
import android.media.AudioManager

/** Below this the gong may be too quiet to hear, so the label is highlighted. */
const val LOW_VOLUME = 20

/** A stream's level as 0-100, from its step and the stream's range. Plain Kotlin, unit-tested. */
fun volumePercent(level: Int, min: Int, max: Int): Int =
    if (max <= min) 0 else ((level - min).coerceIn(0, max - min) * 100 + (max - min) / 2) / (max - min)

/** The alarm volume, which is what the gong rings at (see [Gongs]). */
fun alarmVolume(context: Context): Int {
    val audio = context.getSystemService(AudioManager::class.java)
    return volumePercent(
        audio.getStreamVolume(AudioManager.STREAM_ALARM),
        audio.getStreamMinVolume(AudioManager.STREAM_ALARM),
        audio.getStreamMaxVolume(AudioManager.STREAM_ALARM),
    )
}

package net.tamasoft.saywhatyouwant

import android.content.Context
import java.util.Locale

/** What the title screen remembers between games: the time, the gong, the language and whether a turn shows its topic. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var seconds: Int
        get() = prefs.getInt("seconds", DEFAULT_SECONDS).coerceIn(MIN_SECONDS, MAX_SECONDS)
        set(value) = prefs.edit().putInt("seconds", value).apply()

    var bell: Bell
        get() = Bell.of(prefs.getString("bell", null))
        set(value) = prefs.edit().putString("bell", value.name).apply()

    /** Whether the topic stands on the screen while the clock runs. */
    var showTopic: Boolean
        get() = prefs.getBoolean("showTopic", true)
        set(value) = prefs.edit().putBoolean("showTopic", value).apply()

    /** The chosen language; until one is chosen, the phone's, if the app has it. */
    var language: Language
        get() = Language.of(prefs.getString("language", null))
            ?: Language.forPhone(Locale.getDefault().language)
        set(value) = prefs.edit().putString("language", value.code).apply()
}

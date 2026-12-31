package net.tamasoft.saywhatyouwant

/**
 * Every word the app shows, once per language. They are here and not in
 * Android's string resources so the language can be switched inside the app,
 * whatever the phone is set to.
 *
 * To add a language: write one more [Texts] and add one line to [Language].
 * The lists must keep their length and order: [rules] and [topics] are the
 * game itself, [presets] matches [PRESET_SECONDS] and [bells] matches [Bell].
 */
class Texts(
    val title: String,
    val language: String,
    val topic: String,
    val noTopic: String,
    val drawTopic: String,
    val drawAnother: String,
    val writeTopic: String,
    val writeTopicHint: String,
    val showTopic: String,
    val time: String,
    val presets: List<String>,
    val shorter: String,
    val longer: String,
    val gong: String,
    val bells: List<String>,
    val listen: String,
    val volume: String,
    val volumeHint: String,
    val start: String,
    val startHint: String,
    val holdToEnd: String,
    val rulesButton: String,
    val back: String,
    val rulesTitle: String,
    val talkingObject: String,
    val rules: List<String>,
    val topicsTitle: String,
    val topics: List<String>,
    val timingTitle: String,
    val timing: List<String>,
    val topicOnScreen: String,
)

/** The three suggested times, in seconds: adults, children, very young children. */
val PRESET_SECONDS = listOf(120, 60, 30)
const val DEFAULT_SECONDS = 120

enum class Language(val code: String, val label: String, val texts: Texts) {
    ENGLISH("en", "English", English),
    CZECH("cs", "Čeština", Czech);

    companion object {
        fun of(code: String?): Language? = entries.firstOrNull { it.code == code }

        /** The language for a phone set to [phoneLanguage], before anyone has chosen one. */
        fun forPhone(phoneLanguage: String): Language = when (phoneLanguage) {
            "cs", "sk" -> CZECH
            else -> ENGLISH
        }
    }
}

val English = Texts(
    title = "Say What You Want",
    language = "Language",
    topic = "Topic",
    noTopic = "No topic drawn yet",
    drawTopic = "Draw a topic",
    drawAnother = "Draw another topic",
    writeTopic = "Write your own",
    writeTopicHint = "Type your topic",
    showTopic = "Show the topic while the clock runs",
    time = "Time for one speaker",
    presets = listOf("Adults", "Children", "Very young"),
    shorter = "Shorter",
    longer = "Longer",
    gong = "Gong",
    bells = listOf("Large bowl", "Medium bowl", "Small bowl", "Small high bowl"),
    listen = "Listen",
    volume = "Gong volume",
    volumeHint = "The gong rings at the phone's alarm volume. Set it with the volume buttons.",
    start = "Start the clock",
    startHint = "Start when the speaker picks up the talking object. " +
        "To end a turn early, hold the screen for one second.",
    holdToEnd = "Hold to end the turn",
    rulesButton = "Rules",
    back = "Back",
    rulesTitle = "Rules",
    talkingObject = "The talking object is anything you can hold in one hand and pass on: " +
        "a stone, a stick, a wooden spoon. Whoever holds it has the floor.",
    rules = listOf(
        "Only the person holding the talking object speaks.",
        "We do not respond to each other.",
        "Speak authentically, from the heart, not from the head. Say the essence.",
        "After you have spoken, you do not take the talking object again until at least two other people have spoken.",
    ),
    topicsTitle = "Suggested topics",
    topics = listOf(
        "What I am going through now",
        "What I am dealing with",
        "What makes me happy now",
        "What I am afraid of",
        "What I am looking forward to",
        "Something interesting from recent days (just the essence)",
    ),
    timingTitle = "Keeping time",
    timing = listOf(
        "For beginners we suggest timing how long each person speaks. " +
            "With young children choose a shorter time: one minute, or even less for the youngest.",
        "One player is the Time keeper. They start the clock when a speaker picks up the talking object " +
            "and begins, and place the phone in the middle of the circle or in front of themselves, " +
            "where everyone can see it.",
        "The screen is green, and a lighter green slowly fills it. At 90 % of the time it turns orange, " +
            "and a lighter orange fills it during the last 10 %.",
        "When the time is up, the screen turns red and a gong sounds. The gong sounds again after every " +
            "further 10 % of the time: once, then twice, then three times, up to five strikes.",
        "A touch on the red screen takes the Time keeper back to the first screen. " +
            "When a speaker finishes early, hold the screen for one second.",
    ),
    topicOnScreen = "The topic can stay on the screen while the clock runs. Draw one or write your own, " +
        "and turn the phone on its side for larger letters.",
)

val Czech = Texts(
    title = "Řekni, co chceš",
    language = "Jazyk",
    topic = "Téma",
    noTopic = "Zatím není vylosované žádné téma",
    drawTopic = "Vylosovat téma",
    drawAnother = "Vylosovat další téma",
    writeTopic = "Napsat vlastní",
    writeTopicHint = "Napište své téma",
    showTopic = "Zobrazit téma, když běží čas",
    time = "Čas pro jednoho mluvčího",
    presets = listOf("Dospělí", "Děti", "Nejmenší"),
    shorter = "Kratší",
    longer = "Delší",
    gong = "Gong",
    bells = listOf("Velká mísa", "Střední mísa", "Malá mísa", "Malá vysoká mísa"),
    listen = "Poslechnout",
    volume = "Hlasitost gongu",
    volumeHint = "Gong zní na hlasitosti budíku v telefonu. Nastavíte ji tlačítky hlasitosti.",
    start = "Spustit čas",
    startHint = "Spusťte, když si mluvčí vezme mluvící předmět. " +
        "Kdo skončí dřív: podržte obrazovku jednu sekundu.",
    holdToEnd = "Podržte pro ukončení",
    rulesButton = "Pravidla",
    back = "Zpět",
    rulesTitle = "Pravidla",
    talkingObject = "Mluvící předmět je cokoli, co se dá držet v jedné ruce a předat dál: " +
        "kámen, klacík, vařečka. Kdo ho drží, má slovo.",
    rules = listOf(
        "Mluví jen ten, kdo má mluvící předmět.",
        "Nereagujeme na sebe.",
        "Autenticky, esenčně, ze srdce, ne z hlavy.",
        "Když jeden domluví, nebere si znovu mluvící předmět, dokud nepromluvili alespoň další dva lidé.",
    ),
    topicsTitle = "Doporučená témata",
    topics = listOf(
        "Co zrovna prožívám",
        "Co zrovna řeším",
        "Co mi teď dělá radost",
        "Z čeho mám strach",
        "Na co se těším",
        "Co zajímavého jsem prožil v nedávné době (esenčně)",
    ),
    timingTitle = "Měření času",
    timing = listOf(
        "Začátečníkům doporučujeme měřit, jak dlouho každý mluví. " +
            "S malými dětmi zvolte kratší čas: minutu, u těch nejmenších i méně.",
        "Jeden z hráčů je časoměřič. Spustí čas ve chvíli, kdy si mluvčí vezme mluvící předmět " +
            "a začne mluvit, a položí telefon doprostřed kruhu nebo před sebe, " +
            "aby na něj všichni viděli.",
        "Obrazovka je zelená a postupně ji zaplňuje světlejší zelená. V 90 % času zoranžoví " +
            "a během posledních 10 % ji zaplňuje světlejší oranžová.",
        "Když čas vyprší, obrazovka zčervená a zazní gong. Gong pak zazní po každých dalších " +
            "10 % času: jednou, pak dvakrát, třikrát, nejvýš pětkrát.",
        "Dotykem červené obrazovky se časoměřič vrátí na úvodní obrazovku. " +
            "Když mluvčí skončí dřív, podrží obrazovku jednu sekundu.",
    ),
    topicOnScreen = "Téma může zůstat na obrazovce, když běží čas. Vylosujte si ho, nebo napište vlastní, " +
        "a pro větší písmo otočte telefon na šířku.",
)

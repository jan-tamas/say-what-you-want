package net.tamasoft.saywhatyouwant

import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var gongs: Gongs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The running turn fills the whole glass, around a camera cut-out too.
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        // The volume buttons set the alarm volume here, the one the gong rings
        // at and the label shows; left alone they would set the media volume.
        volumeControlStream = AudioManager.STREAM_ALARM
        gongs = Gongs(this)
        setContent { GameTheme { App(gongs) } }
    }

    override fun onDestroy() {
        gongs.release()
        super.onDestroy()
    }
}

private enum class Page { TITLE, RULES, TURN }

private val DeckSaver = Saver<Deck, List<Int>>(save = { it.toList() }, restore = { Deck.fromList(it) })

@Composable
private fun App(gongs: Gongs) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var language by remember { mutableStateOf(settings.language) }
    var seconds by remember { mutableIntStateOf(settings.seconds) }
    var bell by remember { mutableStateOf(settings.bell) }
    var showTopic by remember { mutableStateOf(settings.showTopic) }
    var deck by rememberSaveable(stateSaver = DeckSaver) { mutableStateOf(Deck()) }
    // The topic a player typed, and whether it is the one on the table instead
    // of the drawn one. Drawing keeps the typed words for later.
    var ownTopic by rememberSaveable { mutableStateOf("") }
    var writing by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(Page.TITLE) }
    // When the running turn began, on the clock that counts from the phone's
    // start. Saved, so a rebuilt screen carries on with the same turn.
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    val texts = language.texts
    val drawnTopic = deck.current?.let { texts.topics.getOrNull(it) }
    val topic = (if (writing) ownTopic.trim() else drawnTopic).orEmpty()

    when (page) {
        Page.TURN -> TurnScreen(
            totalMs = seconds * 1000L,
            startedAt = startedAt,
            texts = texts,
            topic = if (showTopic) topic else "",
            onGong = { strikes, gapMs -> gongs.ring(bell, strikes, gapMs) },
            onEnd = {
                gongs.quiet()
                page = Page.TITLE
            },
        )

        Page.RULES -> RulesScreen(texts) { page = Page.TITLE }

        Page.TITLE -> TitleScreen(
            texts = texts,
            language = language,
            onLanguage = {
                language = it
                settings.language = it
            },
            drawnTopic = drawnTopic,
            onDraw = {
                deck = deck.draw(texts.topics.size)
                writing = false
            },
            ownTopic = if (writing) ownTopic else null,
            onOwnTopic = {
                ownTopic = it
                writing = true
            },
            onWrite = { writing = true },
            showTopic = showTopic,
            onShowTopic = {
                showTopic = it
                settings.showTopic = it
            },
            seconds = seconds,
            onSeconds = {
                seconds = it
                settings.seconds = it
            },
            bell = bell,
            onBell = {
                bell = it
                settings.bell = it
            },
            onListen = { gongs.ring(bell, 1, 0) },
            onRules = { page = Page.RULES },
            onStart = {
                gongs.quiet(600)
                startedAt = SystemClock.elapsedRealtime()
                page = Page.TURN
            },
        )
    }
}

@Composable
private fun TitleScreen(
    texts: Texts,
    language: Language,
    onLanguage: (Language) -> Unit,
    drawnTopic: String?,
    onDraw: () -> Unit,
    ownTopic: String?,
    onOwnTopic: (String) -> Unit,
    onWrite: () -> Unit,
    showTopic: Boolean,
    onShowTopic: (Boolean) -> Unit,
    seconds: Int,
    onSeconds: (Int) -> Unit,
    bell: Bell,
    onBell: (Bell) -> Unit,
    onListen: () -> Unit,
    onRules: () -> Unit,
    onStart: () -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Everything that is set once scrolls; the button pressed for every
        // speaker stays in reach.
        SettingsAndStart(
            Modifier.safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            settings = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(texts.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
                        LanguageMenu(texts, language, onLanguage)
                    }
                    TopicCard(texts, drawnTopic, onDraw, ownTopic, onOwnTopic, onWrite, showTopic, onShowTopic)
                    TimeSetting(texts, seconds, onSeconds)
                    GongSetting(texts, bell, onBell, onListen)
                    OutlinedButton(onRules, Modifier.fillMaxWidth()) { Text(texts.rulesButton) }
                    Spacer(Modifier.height(4.dp))
                }
            },
            start = {
                Column {
                    Button(
                        onStart,
                        Modifier.fillMaxWidth().height(76.dp),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text("${texts.start}  ·  ${clockText(seconds)}", fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    Text(
                        texts.startHint,
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
            },
        )
    }
}

/**
 * Upright, [start] stands under the [settings]; on a phone on its side, where
 * the height is short, beside them. One layout and not two, so that turning
 * the phone does not close the keyboard or lose the place in the list.
 */
@Composable
private fun SettingsAndStart(modifier: Modifier, settings: @Composable () -> Unit, start: @Composable () -> Unit) {
    val beside = LocalConfiguration.current.run { screenWidthDp > screenHeightDp && screenHeightDp < 520 }
    Layout({ Box { settings() }; Box { start() } }, modifier.fillMaxSize()) { (first, second), room ->
        val gap = (if (beside) 24 else 12).dp.roundToPx()
        val width = room.maxWidth
        val height = room.maxHeight
        val startWidth = if (beside) (width - gap) * 2 / 5 else width
        val button = second.measure(Constraints(startWidth, startWidth, 0, height))
        val list = if (beside) {
            first.measure(Constraints.fixed(width - gap - startWidth, height))
        } else {
            first.measure(Constraints.fixed(width, (height - gap - button.height).coerceAtLeast(0)))
        }
        layout(width, height) {
            list.place(0, 0)
            if (beside) button.place(width - startWidth, (height - button.height) / 2) else button.place(0, height - button.height)
        }
    }
}

@Composable
private fun LanguageMenu(texts: Texts, language: Language, onLanguage: (Language) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }) { Text("${texts.language}: ${language.label}") }
        DropdownMenu(open, { open = false }) {
            Language.entries.forEach {
                DropdownMenuItem({ Text(it.label) }, {
                    onLanguage(it)
                    open = false
                })
            }
        }
    }
}

/** [ownTopic] is the topic being typed, or null while the drawn one is on the table. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicCard(
    texts: Texts,
    drawnTopic: String?,
    onDraw: () -> Unit,
    ownTopic: String?,
    onOwnTopic: (String) -> Unit,
    onWrite: () -> Unit,
    showTopic: Boolean,
    onShowTopic: (Boolean) -> Unit,
) {
    val focus = remember { FocusRequester() }
    // Only the button opens the keyboard. Coming back from a turn does not.
    var openKeyboard by remember { mutableStateOf(false) }
    val large = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    Surface(
        Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(texts.topic, style = MaterialTheme.typography.labelLarge)
            Box(Modifier.fillMaxWidth().heightIn(min = 84.dp).padding(vertical = 8.dp), Alignment.Center) {
                if (ownTopic != null) {
                    OutlinedTextField(
                        ownTopic,
                        { onOwnTopic(typedTopic(it)) },
                        Modifier.fillMaxWidth().focusRequester(focus).testTag("own-topic"),
                        textStyle = large,
                        placeholder = {
                            Text(texts.writeTopicHint, Modifier.fillMaxWidth(), style = large.copy(fontWeight = FontWeight.Normal))
                        },
                        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    )
                    LaunchedEffect(openKeyboard) {
                        if (openKeyboard) focus.requestFocus()
                        openKeyboard = false
                    }
                } else if (drawnTopic != null) {
                    Text(drawnTopic, style = large)
                } else {
                    Text(texts.noTopic, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                OutlinedButton(onDraw) {
                    Text(if (drawnTopic == null || ownTopic != null) texts.drawTopic else texts.drawAnother)
                }
                if (ownTopic == null) {
                    OutlinedButton({
                        openKeyboard = true
                        onWrite()
                    }) { Text(texts.writeTopic) }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).toggleable(showTopic, role = Role.Switch, onValueChange = onShowTopic),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(texts.showTopic, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
                Switch(showTopic, null)
            }
        }
    }
}

@Composable
private fun TimeSetting(texts: Texts, seconds: Int, onSeconds: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(texts.time, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PRESET_SECONDS.forEachIndexed { i, preset ->
                val label: @Composable () -> Unit = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(texts.presets[i], maxLines = 1)
                        Text(clockText(preset), fontWeight = FontWeight.Bold)
                    }
                }
                val modifier = Modifier.weight(1f)
                val padding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                if (preset == seconds) Button({ onSeconds(preset) }, modifier, contentPadding = padding) { label() }
                else OutlinedButton({ onSeconds(preset) }, modifier, contentPadding = padding) { label() }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton({ onSeconds(stepDown(seconds)) }, enabled = seconds > MIN_SECONDS) { Text("−  ${texts.shorter}") }
            Text(
                clockText(seconds),
                Modifier.weight(1f),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            OutlinedButton({ onSeconds(stepUp(seconds)) }, enabled = seconds < MAX_SECONDS) { Text("${texts.longer}  +") }
        }
    }
}

@Composable
private fun GongSetting(texts: Texts, bell: Bell, onBell: (Bell) -> Unit, onListen: () -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var volume by remember { mutableIntStateOf(alarmVolume(context)) }
    // Re-read twice a second, so the label follows the volume buttons.
    LaunchedEffect(Unit) {
        while (true) {
            volume = alarmVolume(context)
            delay(500)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(texts.gong, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                TextButton({ open = true }) { Text("${texts.bells[bell.ordinal]}  ▾") }
                DropdownMenu(open, { open = false }) {
                    Bell.entries.forEach {
                        DropdownMenuItem({ Text(texts.bells[it.ordinal]) }, {
                            onBell(it)
                            open = false
                        })
                    }
                }
            }
            OutlinedButton(onListen) { Text(texts.listen) }
        }
        val low = volume < LOW_VOLUME
        val colors = MaterialTheme.colorScheme
        Text(
            "${texts.volume}: $volume",
            Modifier
                .background(if (low) colors.errorContainer else colors.background, RoundedCornerShape(8.dp))
                .padding(horizontal = if (low) 12.dp else 0.dp, vertical = 4.dp),
            color = if (low) colors.onErrorContainer else colors.onBackground,
            fontWeight = if (low) FontWeight.Bold else null,
        )
        Text(texts.volumeHint, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RulesScreen(texts: Texts, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(texts.rulesTitle, style = MaterialTheme.typography.headlineMedium)
                Text(texts.talkingObject, fontSize = 18.sp, lineHeight = 24.sp)
                texts.rules.forEachIndexed { i, rule ->
                    Row {
                        Text("${i + 1}.", Modifier.width(32.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(rule, fontSize = 22.sp, lineHeight = 29.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(texts.topicsTitle, style = MaterialTheme.typography.titleLarge)
                texts.topics.forEach {
                    Row {
                        Text("•", Modifier.width(24.dp), fontSize = 18.sp)
                        Text(it, fontSize = 18.sp, lineHeight = 24.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(texts.timingTitle, style = MaterialTheme.typography.titleLarge)
                (texts.timing + texts.topicOnScreen).forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(12.dp))
            Button(onBack, Modifier.fillMaxWidth().height(56.dp)) { Text(texts.back, fontSize = 18.sp) }
        }
    }
}

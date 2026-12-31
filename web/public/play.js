// The game in the browser, made to look and behave like the Android app.
import {
  MIN_SECONDS, MAX_SECONDS, HOLD_MS, turnState, gongIndex, strikes, strikeGap,
  giveUpAfter, barFrom, stepUp, stepDown, clockText, draw, largestFit,
} from "./turn.js";

const $ = (id) => document.getElementById(id);
const { texts, presets, bells, colours } = JSON.parse($("data").textContent);

// ── What is remembered: the time, the gong, whether a turn shows its topic;
//    the topic pile and a typed topic until the tab closes.
const load = (store, key) => { try { return JSON.parse(store.getItem(key)); } catch { return null; } };
const save = (store, key, value) => { try { store.setItem(key, JSON.stringify(value)); } catch { /* private window */ } };
const saved = load(localStorage, "settings") || {};
let seconds = saved.seconds >= MIN_SECONDS && saved.seconds <= MAX_SECONDS ? saved.seconds : presets[0];
let bell = bells.includes(saved.bell) ? saved.bell : bells[0];
let deck = load(sessionStorage, "deck") || { left: [], current: null };
let showTopic = saved.showTopic !== false;
// The topic a player typed, and whether it is the one on the table instead of
// the drawn one. Drawing keeps the typed words for later.
let own = load(sessionStorage, "own") || { text: "", writing: false };
const remember = () => save(localStorage, "settings", { seconds, bell, showTopic });
const setOwn = (change) => { own = { ...own, ...change }; save(sessionStorage, "own", own); };
const topic = () => (own.writing ? own.text.trim() : texts.topics[deck.current] ?? "");

// ── The gong ────────────────────────────────────────────────────────────────
let audio = null;
let group = 0;
const sounds = {};
let ringing = [];

function sound(name) {
  return (sounds[name] ??= fetch(`/sounds/bowl_${name}.m4a`)
    .then((r) => { if (!r.ok) throw new Error(r.status); return r.arrayBuffer(); })
    .then((data) => audio.decodeAudioData(data))
    .catch(() => { delete sounds[name]; return null; }));
}

/** Browsers allow sound only from a touch, so this runs on Start and Listen. */
function wakeAudio() {
  // On an iPhone this plays the gong even when the ring switch is on silent.
  try { if (navigator.audioSession) navigator.audioSession.type = "playback"; } catch { /* older Safari */ }
  audio ??= new (window.AudioContext || window.webkitAudioContext)();
  if (audio.state !== "running") audio.resume().catch(() => {});
  return sound(bell);
}

function fade(ring, ms) {
  const now = audio.currentTime;
  ring.gain.gain.setValueAtTime(ring.gain.gain.value, now);
  ring.gain.gain.linearRampToValueAtTime(0, now + ms / 1000);
  ring.source.stop(now + ms / 1000);
}

async function ringGong(count, gap) {
  const mine = ++group;
  const buffer = await wakeAudio();
  for (let i = 0; i < count && buffer && mine === group; i++) {
    if (ringing.length >= 6) fade(ringing.shift(), 300);
    const source = audio.createBufferSource();
    const gain = audio.createGain();
    source.buffer = buffer;
    source.connect(gain).connect(audio.destination);
    const ring = { source, gain };
    ringing.push(ring);
    source.onended = () => { ringing = ringing.filter((r) => r !== ring); };
    source.start();
    if (i + 1 < count) await new Promise((done) => setTimeout(done, gap));
  }
}

function quiet(ms) {
  group++;
  for (const ring of ringing) fade(ring, ms);
  ringing = [];
}

// ── The first screen ────────────────────────────────────────────────────────
function render() {
  const drawn = texts.topics[deck.current];
  $("topic").textContent = drawn ?? texts.noTopic;
  $("topic").classList.toggle("drawn", drawn !== undefined);
  $("topic").hidden = own.writing;
  $("own").hidden = !own.writing;
  $("write").hidden = own.writing;
  $("draw").textContent = drawn === undefined || own.writing ? texts.drawTopic : texts.drawAnother;
  $("show-topic").checked = showTopic;
  document.querySelectorAll("[data-preset]").forEach((b) => {
    b.setAttribute("aria-pressed", String(Number(b.dataset.preset) === seconds));
  });
  $("time").textContent = clockText(seconds);
  $("shorter").disabled = seconds <= MIN_SECONDS;
  $("longer").disabled = seconds >= MAX_SECONDS;
  $("start-time").textContent = clockText(seconds);
  $("bell").value = bell;
}

const setSeconds = (s) => { seconds = s; remember(); render(); };
$("draw").onclick = () => {
  deck = draw(deck, texts.topics.length);
  save(sessionStorage, "deck", deck);
  setOwn({ writing: false });
  render();
};
$("write").onclick = () => { setOwn({ writing: true }); render(); growOwn(); $("own").focus(); };
$("own").value = own.text;
$("own").oninput = () => { setOwn({ text: $("own").value }); growOwn(); };
// Enter closes the keyboard: a topic is one paragraph.
$("own").onkeydown = (e) => { if (e.key === "Enter" && !e.isComposing) { e.preventDefault(); $("own").blur(); } };
$("show-topic").onchange = (e) => { showTopic = e.target.checked; remember(); };
/** The field is as tall as what is written in it. */
function growOwn() {
  $("own").style.height = "auto";
  $("own").style.height = `${$("own").offsetHeight - $("own").clientHeight + $("own").scrollHeight}px`;
}
document.querySelectorAll("[data-preset]").forEach((b) => { b.onclick = () => setSeconds(Number(b.dataset.preset)); });
$("shorter").onclick = () => setSeconds(stepDown(seconds));
$("longer").onclick = () => setSeconds(stepUp(seconds));
$("bell").onchange = (e) => { bell = e.target.value; remember(); };
$("listen").onclick = () => ringGong(1, 0);
$("language").onchange = (e) => {
  const option = e.target.selectedOptions[0];
  document.cookie = `lang=${option.value}; path=/; max-age=31536000; SameSite=Lax`;
  location.replace(option.dataset.href);
};

// ── Screens. Each opened one is a step in the history, so Back closes it. ────
let current = "title";
function show(page) {
  if (current === "turn" && page !== "turn") stopTurn();
  current = page;
  for (const name of ["title", "rules", "turn"]) $(name).hidden = name !== page;
  if (page === "rules") $("rules").querySelector(".scroll").scrollTop = 0;
}
const open = (page) => { history.pushState({ page }, ""); show(page); };
const close = () => { if (history.state?.page) history.back(); else show("title"); };
addEventListener("popstate", () => show(history.state?.page === "rules" ? "rules" : "title"));
history.replaceState(null, "");
$("open-rules").onclick = () => open("rules");
$("back").onclick = close;

// ── A running turn ──────────────────────────────────────────────────────────
const NOTE_MS = 2000;
const screenEl = $("turn");
const theme = document.querySelector('meta[name="theme-color"]');
const titleTheme = theme.content;
let turn = null;
let wakeLock = null;

async function keepAwake() {
  try {
    const lock = await navigator.wakeLock?.request("screen");
    if (turn) wakeLock = lock; else lock?.release();
  } catch { /* not allowed on low battery, or not supported */ }
}
document.addEventListener("visibilitychange", () => { if (turn && !document.hidden) keepAwake(); });

$("start").onclick = () => {
  wakeAudio();
  quiet(600);
  turn = { total: seconds * 1000, started: Date.now(), gong: -1, held: 0, noteUntil: 0, full: false, phase: "" };
  $("words").textContent = showTopic ? topic() : "";
  open("turn");
  fitWords();
  keepAwake();
  // iPhones have no full screen for web pages; there the turn fills the page,
  // and the whole glass when the game is opened from the Home Screen.
  const mine = turn;
  document.documentElement.requestFullscreen?.({ navigationUI: "hide" }).then(() => {
    if (turn !== mine) { document.exitFullscreen().catch(() => {}); return; }
    turn.full = true;
    screen.orientation?.lock?.("portrait").catch(() => {});
  }).catch(() => {});
  frame();
};

/** Sets the topic in the largest letters with which all of it is on the screen and no word is broken. */
function fitWords() {
  const words = $("words");
  const { clientWidth: width, clientHeight: height } = words.parentElement;
  if (!turn || !words.textContent || !width) return;
  const set = (px) => { words.style.fontSize = `${px}px`; };
  set(largestFit(8, Math.max(width, height), (px) => {
    set(px);
    return words.scrollWidth <= width && words.offsetHeight <= height;
  }));
}
// Again when the screen turns or goes full, and when the font arrives late.
new ResizeObserver(fitWords).observe(screenEl);
document.fonts?.addEventListener?.("loadingdone", fitWords);

function stopTurn() {
  turn = null;
  quiet(2500);
  wakeLock?.release().catch(() => {});
  wakeLock = null;
  theme.content = titleTheme;
  if (document.fullscreenElement) document.exitFullscreen().catch(() => {});
  // The touch that ended the turn must not press what appears under it.
  const swallow = (e) => { e.preventDefault(); e.stopPropagation(); };
  document.addEventListener("click", swallow, true);
  setTimeout(() => document.removeEventListener("click", swallow, true), 400);
}

const endTurn = () => { if (turn && !turn.ending) { turn.ending = true; close(); } };
document.addEventListener("fullscreenchange", () => { if (!document.fullscreenElement && turn?.full) endTurn(); });

function frame() {
  if (!turn || turn.ending) return;
  const now = Date.now();
  const elapsed = Math.max(0, now - turn.started);
  const { phase, fill } = turnState(elapsed, turn.total);
  if (phase !== turn.phase) {
    turn.phase = phase;
    screenEl.dataset.phase = phase;
    theme.content = colours[phase];
  }
  const from = barFrom(innerWidth, innerHeight, screen.orientation?.angle ?? window.orientation ?? 0);
  $("bar").style.transformOrigin = from;
  $("bar").style.transform = from === "left" || from === "right" ? `scaleX(${fill})` : `scaleY(${fill})`;
  const due = gongIndex(elapsed, turn.total);
  if (due > turn.gong) {
    turn.gong = due;
    ringGong(strikes(due), strikeGap(turn.total, strikes(due)));
  }
  const note = phase !== "red" && (turn.held || now < turn.noteUntil);
  $("note").hidden = !note;
  $("hold").style.transform = `scaleX(${turn.held ? Math.min(1, (now - turn.held) / HOLD_MS) : 0})`;
  if ((turn.held && now - turn.held >= HOLD_MS) || elapsed - turn.total >= giveUpAfter(turn.total)) return endTurn();
  requestAnimationFrame(frame);
}

screenEl.addEventListener("pointerdown", () => { if (turn && turn.phase !== "red") turn.held = Date.now(); });
for (const type of ["pointerup", "pointercancel"]) {
  screenEl.addEventListener(type, () => {
    if (!turn?.held) return;
    turn.held = 0;
    turn.noteUntil = Date.now() + NOTE_MS;
  });
}
// A red screen ends on any touch that began while it was red.
let beganRed = false;
screenEl.addEventListener("pointerdown", () => { beganRed = turn?.phase === "red"; });
screenEl.addEventListener("click", () => { if (beganRed && turn) endTurn(); });
screenEl.addEventListener("contextmenu", (e) => e.preventDefault());
addEventListener("keydown", (e) => { if (e.key === "Escape" && current !== "title") close(); });

render();
if (own.writing) growOwn();

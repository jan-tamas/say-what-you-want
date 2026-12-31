import { CONTENT, REPO, SITE } from "./content.mjs";
import { MAX_TOPIC_LENGTH } from "../public/turn.js";

export const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]);
const clock = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
// A number and its % sign, or a one-letter Czech preposition, must not part at a line's end.
const text = (s) => esc(s).replace(/ %/g, "\u00a0%").replace(/(^|[\s(])([kvszouiaKVSZOUIA]) (?=\S)/g, "$1$2\u00a0");

function head({ lang, title, description, path, twin, themeColour, css, extra = "" }) {
  const en = lang === "en" ? path : twin;
  const cs = lang === "cs" ? path : twin;
  return `<!DOCTYPE html>
<html lang="${lang}">
<head>
<meta charset="utf-8">
<title>${esc(title)}</title>
<meta name="description" content="${esc(description)}">
<meta name="theme-color" content="${themeColour}">
<link rel="canonical" href="${SITE}${path}">
<link rel="alternate" hreflang="en" href="${SITE}${en}">
<link rel="alternate" hreflang="cs" href="${SITE}${cs}">
<link rel="alternate" hreflang="x-default" href="${SITE}${en}">
<meta property="og:type" content="website">
<meta property="og:title" content="${esc(title)}">
<meta property="og:description" content="${esc(description)}">
<meta property="og:url" content="${SITE}${path}">
<meta property="og:image" content="${SITE}/og-${lang}.jpg">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta name="twitter:card" content="summary_large_image">
<link rel="icon" href="/icon.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="/icon-180.png">
<link rel="preload" href="/fonts/roboto-latin.woff2" as="font" type="font/woff2" crossorigin>
<link rel="stylesheet" href="/${css}">
${extra}</head>`;
}

export function homePage(lang, texts) {
  const c = CONTENT[lang];
  const other = CONTENT[lang === "en" ? "cs" : "en"];
  const otherLang = lang === "en" ? "cs" : "en";
  const steps = (list) => `<ol>${list.map((s) => `<li>${text(s)}</li>`).join("")}</ol>`;
  const rich = (parts) => parts.map((p) => (Array.isArray(p) ? `<a href="${p[1]}">${esc(p[0])}</a>` : text(p))).join("");
  return `${head({ lang, title: texts.title, description: c.description, path: c.path, twin: other.path, themeColour: "#1B5E20", css: "site.css" }).replace('<meta charset="utf-8">', '<meta charset="utf-8">\n<meta name="viewport" content="width=device-width, initial-scale=1">')}
<body>
<header class="hero">
  <nav class="wrap bar">
    <a class="brand" href="${c.path}"><img src="/icon.svg" alt="" width="44" height="44">${esc(texts.title)}</a>
    <a class="switch" href="${other.path}" hreflang="${otherLang}" lang="${otherLang}" data-lang="${otherLang}">${other.label}</a>
  </nav>
  <div class="wrap opening">
    <div>
      <h1>${esc(texts.title)}</h1>
      <p class="lead">${text(c.lead)}</p>
      <p class="actions"><a class="button orange" href="/download">${esc(c.download)}</a><a class="button line" href="${c.play}">${esc(c.playNow)}</a></p>
      <p class="small">${text(c.platforms)}</p>
    </div>
    <img class="emblem" src="/icon-circle.svg" alt="" width="320" height="320">
  </div>
  <div class="photo"><img src="/group.webp" srcset="/group-800.webp 800w, /group-1300.webp 1300w, /group.webp 2080w" sizes="(min-width: 1120px) 1040px, 92vw" width="2080" height="1170" alt="${esc(c.alt)}"></div>
</header>
<main>
  <section class="wrap rules">
    <h2>${esc(texts.rulesTitle)}</h2>
    <ol>${texts.rules.map((r) => `<li>${text(r)}</li>`).join("")}</ol>
    <p class="object">${text(texts.talkingObject)}</p>
  </section>
  <section class="topics">
    <div class="wrap">
      <div>
        <h2>${esc(texts.topicsTitle)}</h2>
        <ul>${texts.topics.map((t) => `<li>${text(t)}</li>`).join("")}</ul>
      </div>
      <div class="card" data-topics="${esc(JSON.stringify(texts.topics))}">
        <p>${text(c.topicLead)}</p>
        <output aria-live="polite">${esc(texts.noTopic)}</output>
        <button type="button" class="button green" data-again="${esc(texts.drawAnother)}">${esc(texts.drawTopic)}</button>
      </div>
    </div>
  </section>
  <section class="wrap turn">
    <h2>${esc(c.turnTitle)}</h2>
    <p class="intro">${text(c.turnLead)}</p>
    <div class="phases">${c.phases.map(([title, body], i) => `
      <div><div class="phone ${["green", "orange", "red"][i]}" aria-hidden="true"></div><div><h3>${text(title)}</h3><p>${text(body)}</p></div></div>`).join("")}
    </div>
    <p class="on-screen">${text(texts.topicOnScreen)}</p>
    <h3>${esc(c.timesTitle)}</h3>
    <dl>${c.times.map((t, i) => `<div><dt>${esc(texts.presets[i])}</dt><dd>${text(t)}</dd></div>`).join("")}</dl>
  </section>
  <section class="get" id="get">
    <div class="wrap">
      <h2>${esc(c.getTitle)}</h2>
      <div class="ways">
        <article><h3>${esc(c.android)}</h3>${steps(c.androidSteps)}<p>${text(c.androidUpdate)}</p><a class="button orange" href="/download">${esc(c.download)}</a></article>
        <article><h3>${esc(c.obtainium)}</h3><ol>${c.obtainiumSteps.map((s, i) => `<li>${rich(s)}${i === 1 ? `<code>${REPO}</code>` : ""}</li>`).join("")}</ol></article>
        <article><h3>${esc(c.iphone)}</h3>${steps(c.iphoneSteps)}<a class="button green" href="${c.play}">${esc(c.playNow)}</a></article>
      </div>
    </div>
  </section>
  <section class="wrap source">
    <h2>${esc(c.sourceTitle)}</h2>
    <p>${text(c.source)}</p>
    <p><a href="${REPO}">${esc(c.sourceLink)}</a></p>
  </section>
</main>
<footer><div class="wrap"><img src="/icon.svg" alt="" width="44" height="44"><p>${esc(c.footer)} <a href="https://tamasoft.net${lang === "cs" ? "/cs/" : "/"}">Jan Tamáš</a>. ${text(c.notes)}</p></div></footer>
<script type="module" src="/site.js"></script>
</body>
</html>
`;
}

const BELLS = ["large", "medium", "small", "small_high"];

export function playPage(lang, texts, presets, colours) {
  const c = CONTENT[lang];
  const other = CONTENT[lang === "en" ? "cs" : "en"];
  const data = {
    texts: { topics: texts.topics, noTopic: texts.noTopic, drawTopic: texts.drawTopic, drawAnother: texts.drawAnother },
    presets, bells: BELLS, colours: { green: colours.Green, orange: colours.Orange, red: colours.Red },
  };
  const languages = Object.entries(CONTENT).map(([code, l]) => `<option value="${code}" data-href="${l.play}"${code === lang ? " selected" : ""}>${l.label}</option>`).join("");
  return `${head({ lang, title: texts.title, description: c.description, path: c.play, twin: other.play, themeColour: colours.Green, css: "play.css", extra: `<link rel="manifest" href="/manifest-${lang}.json">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
<meta name="apple-mobile-web-app-title" content="${esc(texts.title)}">
` }).replace('<meta charset="utf-8">', '<meta charset="utf-8">\n<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">')}
<body>
<main id="title" class="screen">
  <div class="scroll">
    <div class="top"><a class="home" href="${c.path}" aria-label="${esc(c.toHome)}" title="${esc(c.toHome)}"><svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true"><path fill="currentColor" d="M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20z"/></svg></a><h1>${esc(texts.title)}</h1><label class="menu"><span>${esc(texts.language)}:</span> <select id="language">${languages}</select></label></div>
    <section class="topic"><h2>${esc(texts.topic)}</h2><p id="topic" aria-live="polite">${esc(texts.noTopic)}</p><textarea id="own" rows="1" maxlength="${MAX_TOPIC_LENGTH}" enterkeyhint="done" autocomplete="off" placeholder="${esc(texts.writeTopicHint)}" aria-label="${esc(texts.writeTopicHint)}" hidden></textarea>
      <div class="ways"><button type="button" id="draw" class="outlined">${esc(texts.drawTopic)}</button><button type="button" id="write" class="outlined">${esc(texts.writeTopic)}</button></div>
      <label class="switch"><span>${text(texts.showTopic)}</span><input type="checkbox" role="switch" id="show-topic" checked></label></section>
    <section><h2>${esc(texts.time)}</h2>
      <div class="presets">${presets.map((s, i) => `<button type="button" class="outlined" data-preset="${s}" aria-pressed="false">${esc(texts.presets[i])}<b>${clock(s)}</b></button>`).join("")}</div>
      <div class="stepper"><button type="button" id="shorter" class="outlined">−&ensp;${esc(texts.shorter)}</button><output id="time" aria-live="polite">${clock(presets[0])}</output><button type="button" id="longer" class="outlined">${esc(texts.longer)}&ensp;+</button></div>
    </section>
    <section><div class="gong"><h2><label for="bell">${esc(texts.gong)}</label></h2><span class="menu"><select id="bell">${BELLS.map((b, i) => `<option value="${b}">${esc(texts.bells[i])}</option>`).join("")}</select></span><button type="button" id="listen" class="outlined">${esc(texts.listen)}</button></div>
      <p class="hint">${text(c.webVolume)}</p></section>
    <button type="button" id="open-rules" class="outlined wide">${esc(texts.rulesButton)}</button>
  </div>
  <button type="button" id="start">${esc(texts.start)}&ensp;·&ensp;<span id="start-time">${clock(presets[0])}</span></button>
  <p class="hint center">${text(texts.startHint)}</p>
</main>
<div id="rules" class="screen" hidden>
  <div class="scroll">
    <h1>${esc(texts.rulesTitle)}</h1>
    <p class="object">${text(texts.talkingObject)}</p>
    <ol>${texts.rules.map((r) => `<li>${text(r)}</li>`).join("")}</ol>
    <h2>${esc(texts.topicsTitle)}</h2>
    <ul>${texts.topics.map((t) => `<li>${text(t)}</li>`).join("")}</ul>
    <h2>${esc(texts.timingTitle)}</h2>
    ${[...texts.timing, texts.topicOnScreen].map((t) => `<p>${text(t)}</p>`).join("\n    ")}
  </div>
  <button type="button" id="back">${esc(texts.back)}</button>
</div>
<div id="turn" data-phase="green" hidden><div id="bar"></div><div id="turn-topic"><p id="words"></p></div><div id="note" hidden>${esc(texts.holdToEnd)}<div class="track"><div id="hold"></div></div></div></div>
<script type="application/json" id="data">${JSON.stringify(data).replace(/</g, "\\u003c")}</script>
<script type="module" src="/play.js"></script>
</body>
</html>
`;
}

export function notFoundPage() {
  const block = (l) => `<p lang="${l}">${esc(CONTENT[l].notFound)} <a href="${CONTENT[l].path}">${esc(CONTENT[l].home)}</a></p>`;
  return `<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="robots" content="noindex"><title>404</title><link rel="icon" href="/icon.svg" type="image/svg+xml"><link rel="stylesheet" href="/site.css"></head>
<body class="lost"><img src="/icon.svg" alt="" width="96" height="96">${block("en")}${block("cs")}</body></html>
`;
}

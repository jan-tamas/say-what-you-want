import test from "node:test";
import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { CONTENT } from "../src/content.mjs";
import { appColours, appPresets, appTexts, parseTexts } from "../src/kotlin.mjs";
import { esc } from "../src/pages.mjs";
import { preferredLang } from "../src/lang.mjs";
import { languageRedirect, latestApk } from "../worker/index.mjs";
import * as T from "../public/turn.js";

const OUT = new URL("../dist/", import.meta.url).pathname;
const PAGES = { "/": "en", "/cs/": "cs", "/play/": "en", "/cs/play/": "cs" };
const page = (p) => readFileSync(join(OUT, p, "index.html"), "utf8").replaceAll("\u00a0", " ");

test("the app's texts are read whole", () => {
  const t = appTexts();
  assert.deepEqual(Object.keys(t.en), Object.keys(t.cs));
  for (const l of ["en", "cs"]) { assert.equal(t[l].rules.length, 4); assert.equal(t[l].topics.length, 6); }
  assert.equal(parseTexts('val X = Texts(\n a = "b, (" +\n "c\\"", l = listOf("1", "2",),\n)', "X").a, 'b, (c"');
  assert.deepEqual(Object.keys(appColours()), ["Green", "LightGreen", "Orange", "LightOrange", "Red"]);
});

test("every page shows the rules, the topics and the talking object of its language", () => {
  for (const [p, lang] of Object.entries(PAGES)) {
    const html = page(p);
    const t = appTexts()[lang];
    assert.match(html, new RegExp(`<html lang="${lang}"`));
    for (const s of [t.title, t.talkingObject, t.topicOnScreen, ...t.rules, ...t.topics]) assert.ok(html.includes(esc(s)), `${p}: ${s}`);
    assert.ok(!html.includes("undefined"), p);
  }
});

test("every local file a page names exists", () => {
  for (const p of Object.keys(PAGES)) {
    for (const [, url] of page(p).matchAll(/(?:href|src|data-href)="(\/[^"]*)"/g)) {
      if (url === "/download") continue;
      assert.ok(existsSync(join(OUT, url.endsWith("/") ? url + "index.html" : url)), `${p}: ${url}`);
    }
  }
  for (const l of ["en", "cs"]) assert.ok(existsSync(join(OUT, `og-${l}.jpg`)));
  for (const b of ["large", "medium", "small", "small_high"]) assert.ok(existsSync(join(OUT, `sounds/bowl_${b}.m4a`)));
});

test("the suggested times in words are the app's times", () => {
  for (const { times } of Object.values(CONTENT)) {
    const seconds = times.map((t) => parseInt(t, 10) * (/min/.test(t) ? 60 : 1));
    assert.deepEqual(seconds, appPresets());
  }
});

test("the browser's language", () => {
  assert.equal(preferredLang("cs-CZ,cs;q=0.9,en;q=0.8"), "cs");
  assert.equal(preferredLang("sk,en;q=0.5"), "cs");
  assert.equal(preferredLang("en-GB,cs;q=0.5"), "en");
  assert.equal(preferredLang("cs;q=0.4, en;q=0.9"), "en");
  assert.equal(preferredLang("de,fr"), null);
  assert.equal(preferredLang(null), null);
});

test("who is sent to the Czech page", () => {
  const go = (path, headers = {}) => languageRedirect(new Request("https://say.tamasoft.net" + path, { headers }));
  assert.equal(go("/?a=1", { "Accept-Language": "cs" }), "/cs/?a=1");
  assert.equal(go("/play/", { "Accept-Language": "cs" }), "/cs/play/");
  assert.equal(go("/", { "Accept-Language": "en" }), null);
  assert.equal(go("/"), null);
  assert.equal(go("/", { "Accept-Language": "cs", Cookie: "a=1; lang=en" }), null);
  assert.equal(go("/", { "Accept-Language": "cs", Referer: "https://say.tamasoft.net/cs/" }), null);
  assert.equal(go("/", { "Accept-Language": "cs", Referer: "https://www.google.com/" }), "/cs/");
  assert.equal(go("/cs/", { "Accept-Language": "en" }), null);
});

test("the download follows the newest release, or falls back to the releases page", async () => {
  const github = (tag, status) => async (url) => (url.endsWith("/latest")
    ? new Response(null, { status: 302, headers: { Location: `https://github.com/x/y/releases/tag/${tag}` } })
    : new Response(null, { status }));
  assert.match((await latestApk(github("v0.2", 302))).url, /download\/v0\.2\/say-what-you-want-v0\.2\.apk$/);
  assert.match((await latestApk(github("v0.2", 404))).url, /releases\/latest$/);
  assert.match((await latestApk(async () => { throw new Error("down"); })).url, /releases\/latest$/);
});

test("the clock is the app's clock", () => {
  assert.deepEqual(T.turnState(0, 120000), { phase: "green", fill: 0 });
  assert.deepEqual(T.turnState(54000, 120000), { phase: "green", fill: 0.5 });
  assert.deepEqual(T.turnState(108000, 120000), { phase: "orange", fill: 0 });
  assert.deepEqual(T.turnState(114000, 120000), { phase: "orange", fill: 0.5 });
  assert.deepEqual(T.turnState(120000, 120000), { phase: "red", fill: 1 });
  assert.deepEqual([119999, 120000, 131999, 132000, 144000].map((e) => T.gongIndex(e, 120000)), [-1, 0, 0, 1, 2]);
  assert.deepEqual([-1, 0, 1, 2, 3, 4, 5, 6].map(T.strikes), [0, 1, 1, 2, 3, 4, 5, 5]);
  assert.equal(T.strikeGap(10000, 5), 250);
  assert.equal(T.strikeGap(120000, 5), 1200);
  assert.deepEqual([10, 55, 60, 180, 600, 1800].map(T.stepUp), [15, 60, 75, 210, 660, 1800]);
  assert.deepEqual([10, 60, 75, 180, 210, 660].map(T.stepDown), [10, 55, 60, 165, 180, 600]);
  assert.equal(T.clockText(125), "2:05");
});

test("the game turns with the phone", () => {
  for (const l of ["en", "cs"]) assert.equal(JSON.parse(readFileSync(join(OUT, `manifest-${l}.json`), "utf8")).orientation, "any");
  assert.ok(!readFileSync(join(OUT, "play.js"), "utf8").includes("orientation.lock"));
});

test("the bar runs from one short side to the other", () => {
  assert.equal(T.barFrom(375, 740), "bottom");
  assert.equal(T.barFrom(1280, 800), "left");
  assert.equal(T.barFrom(740, 375, 90), "right");
  assert.equal(T.barFrom(740, 375, 270), "left");
  assert.equal(T.barFrom(740, 375, -90), "left");
  assert.equal(T.barFrom(375, 740, 180), "top");
});

test("a topic gets the largest size that fits", () => {
  for (const limit of [8, 9, 57, 99, 100]) assert.equal(T.largestFit(8, 100, (px) => px <= limit), limit);
  assert.equal(T.largestFit(8, 100, () => false), 8);
  assert.equal(T.largestFit(8, 100, () => true), 100);
});

test("the longest typed topic is as long as in the app", () => {
  const kotlin = readFileSync(new URL("../../app/src/main/java/net/tamasoft/saywhatyouwant/Topics.kt", import.meta.url), "utf8");
  assert.equal(T.MAX_TOPIC_LENGTH, Number(kotlin.match(/MAX_TOPIC_LENGTH = (\d+)/)[1]));
});

test("no topic twice until all are drawn, nor twice in a row", () => {
  for (let n = 0; n < 200; n++) {
    let deck = { left: [], current: null };
    const seen = [];
    for (let i = 0; i < 12; i++) { deck = T.draw(deck, 6); seen.push(deck.current); }
    assert.equal(new Set(seen.slice(0, 6)).size, 6);
    assert.equal(new Set(seen.slice(6)).size, 6);
    assert.notEqual(seen[5], seen[6]);
  }
});

// Reads the game's words and colours out of the app's own Kotlin files, so the
// site cannot say anything the app does not. It understands only what those
// files use: string literals joined with +, and listOf(...) of them.
import { readFileSync } from "node:fs";

const APP = new URL("../../app/src/main/java/net/tamasoft/saywhatyouwant/", import.meta.url);
const read = (name) => readFileSync(new URL(name, APP), "utf8");

export function parseTexts(source, name) {
  const start = source.indexOf(`val ${name} = Texts(`);
  if (start < 0) throw new Error(`Texts.kt has no ${name}`);
  const src = source.slice(start + `val ${name} = Texts(`.length);
  const token = /\s*(?:\/\/[^\n]*\n\s*)*("(?:[^"\\]|\\.)*"|[A-Za-z]\w*|[=+,()])/y;
  let peeked = null;
  const next = () => {
    if (peeked !== null) { const t = peeked; peeked = null; return t; }
    const m = token.exec(src);
    if (!m) throw new Error(`Texts.kt: cannot read ${name} near "${src.slice(token.lastIndex, token.lastIndex + 40)}"`);
    return m[1];
  };
  const peek = () => (peeked ??= next());
  const expect = (t) => { const got = next(); if (got !== t) throw new Error(`Texts.kt: expected ${t}, got ${got}`); };
  const string = () => {
    let out = "";
    for (;;) {
      const t = next();
      if (t[0] !== '"') throw new Error(`Texts.kt: expected a string, got ${t}`);
      out += JSON.parse(t);
      if (peek() !== "+") return out;
      next();
    }
  };
  const texts = {};
  while (peek() !== ")") {
    const key = next();
    expect("=");
    if (peek() === "listOf") {
      next(); expect("(");
      const list = [];
      while (peek() !== ")") { list.push(string()); if (peek() === ",") next(); }
      next();
      texts[key] = list;
    } else texts[key] = string();
    if (peek() === ",") next();
  }
  return texts;
}

export function appTexts() {
  const source = read("Texts.kt");
  return { en: parseTexts(source, "English"), cs: parseTexts(source, "Czech") };
}

export function appPresets() {
  return read("Texts.kt").match(/PRESET_SECONDS = listOf\(([^)]*)\)/)[1].split(",").map(Number);
}

/** The colours of a running turn, as { Green: "#1B5E20", ... }. */
export function appColours() {
  const all = [...read("Theme.kt").matchAll(/^val (\w+) = Color\(0xFF([0-9A-F]{6})\)/gm)];
  return Object.fromEntries(all.map((m) => [m[1], "#" + m[2]]));
}

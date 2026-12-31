// The timing of one speaker's turn and the pile of topics: the app's Turn.kt
// and Topics.kt in JavaScript. Change the two together.
export const MIN_SECONDS = 10;
export const MAX_SECONDS = 30 * 60;
export const HOLD_MS = 1000;

const clamp = (x, lo, hi) => Math.min(hi, Math.max(lo, x));
const step = (total) => Math.max(1, Math.floor(total / 10));

/** Green for the first 90 % of the time, orange for the last 10 %, then red. */
export function turnState(elapsed, total) {
  const warn = Math.floor((total * 9) / 10);
  if (elapsed >= total) return { phase: "red", fill: 1 };
  if (elapsed >= warn) return { phase: "orange", fill: clamp((elapsed - warn) / (total - warn), 0, 1) };
  return { phase: "green", fill: clamp(elapsed / warn, 0, 1) };
}

/** -1 before the time is up, 0 at its end, 1 at 10 % over, and so on. */
export const gongIndex = (elapsed, total) => (elapsed < total ? -1 : Math.floor((elapsed - total) / step(total)));
/** 1, 1, 2, 3, 4, 5, then 5 every time. */
export const strikes = (i) => (i < 0 ? 0 : i === 0 ? 1 : Math.min(i, 5));
export const strikeGap = (total, n) => clamp(Math.floor(step(total) / (n + 1)), 250, 1200);
/** A red screen nobody touches goes back by itself after this long. */
export const giveUpAfter = (total) => Math.max(600000, total);

export function stepUp(s) {
  const by = s < 60 ? 5 : s < 180 ? 15 : s < 600 ? 30 : 60;
  return clamp((Math.floor(s / by) + 1) * by, MIN_SECONDS, MAX_SECONDS);
}
export function stepDown(s) {
  const by = s <= 60 ? 5 : s <= 180 ? 15 : s <= 600 ? 30 : 60;
  return clamp(Math.floor((s - 1) / by) * by, MIN_SECONDS, MAX_SECONDS);
}
export const clockText = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;

/**
 * The edge the bar grows from. It always runs between the two short sides. On
 * an upright phone that is from the bottom up, as in the app. The app cannot
 * turn its screen, a web page can, so on a phone lying on its side the bar
 * keeps starting at the phone's own bottom edge. [angle] is how far the
 * screen has turned, 0 on a computer.
 */
export function barFrom(width, height, angle = 0) {
  const turned = ((angle % 360) + 360) % 360;
  if (width > height) return turned === 90 ? "right" : "left";
  return turned === 180 ? "top" : "bottom";
}

/** No topic comes twice until all have been drawn, nor twice in a row. */
export function draw(deck, size, random = Math.random) {
  let pile = deck.left;
  if (!pile.length) {
    pile = [...Array(size).keys()];
    for (let i = size - 1; i > 0; i--) {
      const j = Math.floor(random() * (i + 1));
      [pile[i], pile[j]] = [pile[j], pile[i]];
    }
    if (size > 1 && pile[0] === deck.current) pile.push(pile.shift());
  }
  return { left: pile.slice(1), current: pile[0] };
}

/** The longest topic a player can type. */
export const MAX_TOPIC_LENGTH = 120;

/** The largest whole size from [min] to [max] that still [fits]; [min] when nothing does. */
export function largestFit(min, max, fits) {
  let good = min;
  let bad = max + 1;
  while (bad - good > 1) {
    const middle = Math.floor((good + bad) / 2);
    if (fits(middle)) good = middle; else bad = middle;
  }
  return good;
}

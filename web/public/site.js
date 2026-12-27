// The front page: remembers a language picked by hand, and draws topics.
import { draw } from "./turn.js";

for (const a of document.querySelectorAll("[data-lang]")) {
  a.addEventListener("click", () => {
    document.cookie = `lang=${a.dataset.lang}; path=/; max-age=31536000; SameSite=Lax`;
  });
}

const card = document.querySelector("[data-topics]");
if (card) {
  const topics = JSON.parse(card.dataset.topics);
  const out = card.querySelector("output");
  const button = card.querySelector("button");
  let deck = { left: [], current: null };
  button.addEventListener("click", () => {
    deck = draw(deck, topics.length);
    out.textContent = topics[deck.current];
    out.classList.add("drawn");
    button.textContent = button.dataset.again;
  });
}

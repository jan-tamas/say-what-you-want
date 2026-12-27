// Writes the site to dist/. No dependencies: node build.mjs
import { cpSync, mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { appColours, appPresets, appTexts } from "./src/kotlin.mjs";
import { CONTENT, SITE } from "./src/content.mjs";
import { homePage, notFoundPage, playPage } from "./src/pages.mjs";

const ROOT = dirname(fileURLToPath(import.meta.url));
const OUT = join(ROOT, "dist");
const write = (path, body) => { mkdirSync(dirname(join(OUT, path)), { recursive: true }); writeFileSync(join(OUT, path), body); };

rmSync(OUT, { recursive: true, force: true });
cpSync(join(ROOT, "public"), OUT, { recursive: true });

const texts = appTexts();
const presets = appPresets();
const colours = appColours();
const vars = `:root{--green:${colours.Green};--light-green:${colours.LightGreen};--orange:${colours.Orange};--light-orange:${colours.LightOrange};--red:${colours.Red}}\n`;
for (const css of ["site.css", "play.css"]) {
  write(css, vars + readFileSync(join(ROOT, "src/base.css"), "utf8") + readFileSync(join(ROOT, "src", css), "utf8"));
}

for (const lang of ["en", "cs"]) {
  const c = CONTENT[lang];
  write(join(c.path, "index.html"), homePage(lang, texts[lang]));
  write(join(c.play, "index.html"), playPage(lang, texts[lang], presets, colours));
  write(`manifest-${lang}.json`, JSON.stringify({
    name: texts[lang].title, short_name: texts[lang].title, lang, id: "/play/", start_url: c.play, scope: "/",
    display: "fullscreen", orientation: "portrait", background_color: colours.Green, theme_color: colours.Green,
    icons: [192, 512].map((s) => ({ src: `/icon-${s}.png`, sizes: `${s}x${s}`, type: "image/png", purpose: "any" }))
      .concat({ src: "/icon-512.png", sizes: "512x512", type: "image/png", purpose: "maskable" }),
  }));
}
write("404.html", notFoundPage());
write("robots.txt", `User-agent: *\nAllow: /\nSitemap: ${SITE}/sitemap.xml\n`);
write("sitemap.xml", `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">${Object.values(CONTENT).flatMap((c) => [c.path, c.play]).map((p) => `<url><loc>${SITE}${p}</loc></url>`).join("")}</urlset>\n`);

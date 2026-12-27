// The Worker in front of the static site. It does two things:
//
// 1. Language. A visitor whose browser prefers Czech (or Slovak) and who
//    arrives on an English page is sent to its Czech twin. The same guards as
//    on tamasoft.net: only on the first page of a visit, a language picked by
//    hand (the `lang` cookie) always wins, and without an Accept-Language
//    header (search engines) nothing is redirected. A /cs/ address is a choice
//    and is never redirected.
// 2. GET /download sends the visitor to the APK of the newest release, so the
//    site needs no deploy when the app gets a new version.
import { preferredLang } from "../src/lang.mjs";

const REPO = "https://github.com/jan-tamas/say-what-you-want";
const TWINS = { "/": "/cs/", "/play": "/cs/play/", "/play/": "/cs/play/" };

export function languageRedirect(request) {
  if (request.method !== "GET" && request.method !== "HEAD") return null;
  const url = new URL(request.url);
  const to = TWINS[url.pathname];
  if (!to) return null;
  if (/(?:^|;\s*)lang=/.test(request.headers.get("Cookie") || "")) return null;
  const ref = request.headers.get("Referer");
  if (ref) {
    try { if (new URL(ref).host === url.host) return null; } catch { /* a bad Referer is no Referer */ }
  }
  return preferredLang(request.headers.get("Accept-Language")) === "cs" ? to + url.search : null;
}

/**
 * The newest release's APK. github.com answers /releases/latest with a redirect
 * to the release's tag, and .github/workflows/build.yml names the file after
 * the tag. (GitHub's API would say it too, but it limits callers by address,
 * and Workers share theirs.) Anything unexpected leads to the releases page.
 */
export async function latestApk(fetcher = fetch) {
  const fallback = `${REPO}/releases/latest`;
  try {
    const latest = await fetcher(fallback, { redirect: "manual" });
    const tag = (latest.headers.get("Location") || "").match(/\/releases\/tag\/(v[\w.-]+)$/)?.[1];
    if (!tag) return { url: fallback, found: false };
    const url = `${REPO}/releases/download/${tag}/say-what-you-want-${tag}.apk`;
    const file = await fetcher(url, { method: "HEAD", redirect: "manual" });
    return file.status < 400 ? { url, found: true } : { url: fallback, found: false };
  } catch {
    return { url: fallback, found: false };
  }
}

async function download(request, ctx) {
  const key = new Request(new URL("/download", request.url));
  const cached = await caches.default.match(key);
  let url = cached && (await cached.text());
  if (!url) {
    const apk = await latestApk();
    url = apk.url;
    if (apk.found) {
      ctx.waitUntil(caches.default.put(key, new Response(url, { headers: { "Cache-Control": "max-age=300" } })));
    }
  }
  return new Response(null, { status: 302, headers: { Location: url, "Cache-Control": "no-store" } });
}

export default {
  async fetch(request, env, ctx) {
    if (new URL(request.url).pathname === "/download") return download(request, ctx);
    const to = languageRedirect(request);
    if (to) {
      return new Response(null, {
        status: 302,
        headers: { Location: to, "Cache-Control": "private, no-store", Vary: "Accept-Language, Cookie" },
      });
    }
    const res = await env.ASSETS.fetch(request);
    const out = new Response(res.body, res);
    out.headers.set("Vary", "Accept-Language, Cookie");
    return out;
  },
};

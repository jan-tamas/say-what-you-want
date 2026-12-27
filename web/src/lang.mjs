// Czech for a browser that prefers Czech or Slovak, as in the app; otherwise
// English. Returns null when the browser names neither.
export function preferredLang(header) {
  if (!header) return null;
  const known = { cs: "cs", sk: "cs", en: "en" };
  let best = null;
  let bestQ = 0;
  for (const part of header.split(",")) {
    const [tag, ...params] = part.trim().toLowerCase().split(";");
    const lang = known[tag.split("-")[0]];
    const q = params.map((p) => p.trim()).find((p) => p.startsWith("q="));
    const weight = q ? Number(q.slice(2)) || 0 : 1;
    if (lang && weight > bestQ) { best = lang; bestQ = weight; }
  }
  return best;
}

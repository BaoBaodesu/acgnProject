export function normalizeKeywordForSearch(raw: string): string {
  const source = (raw || "").trim();
  if (!source) return "";
  const hasHan = /[\u4e00-\u9fff]/.test(source);
  const hasLatin = /[a-zA-Z]/.test(source);
  if (!hasHan || !hasLatin) return source;
  const trimmed = source.replace(/[a-zA-Z]+$/, "").trim();
  return trimmed || source;
}

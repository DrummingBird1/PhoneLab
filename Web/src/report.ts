import { SECTIONS } from "./cards";
import { readValue } from "./datalog";
import { t, dateLocale } from "./i18n";

/** Every reading that currently has a value, grouped by card, as plain text. */
export function buildReport(now = new Date()): string {
  const lines = [`Senstrument Web — ${now.toLocaleString(dateLocale())}`, navigator.userAgent, ""];
  for (const section of SECTIONS) {
    for (const card of section.cards) {
      const rows = (card.fields ?? [])
        .map((f) => ({ f, value: readValue(card.id, f.key) }))
        .filter((r) => r.value && r.value !== "—")
        .map((r) => `  ${t(r.f.label)}: ${r.value}${r.f.unit ? ` ${r.f.unit}` : ""}`);
      if (rows.length) lines.push(t(card.title), ...rows);
    }
  }
  return lines.join("\n");
}

export async function shareReport() {
  const text = buildReport();
  if (navigator.share) {
    try {
      await navigator.share({ text });
      return;
    } catch (err) {
      if ((err as Error)?.name === "AbortError") return;
    }
  }
  const url = URL.createObjectURL(new Blob([text], { type: "text/plain;charset=utf-8" }));
  const a = document.createElement("a");
  a.href = url;
  a.download = "Senstrument-report.txt";
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

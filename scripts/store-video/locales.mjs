// The store videos' locales (scripts/store-video/locales/<locale>.json, docs/store-video.md), as the Node scripts and
// their tests read them.
import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { readLocales } from "../store-screenshots/tables.mjs";

const LOCALES = join(import.meta.dirname, "locales");

/** Every video's configuration by its locale, a tag of scripts/store-screenshots/locales.tsv. */
export function readVideos() {
  const files = readdirSync(LOCALES).filter((file) => file.endsWith(".json"));
  return new Map(files.map((file) => [file.replace(/\.json$/, ""), JSON.parse(readFileSync(join(LOCALES, file), "utf8"))]));
}

/** The Google Play locales whose listings show a locale's video. */
export function playLocalesOf(locale) {
  const row = readLocales().find(({ tag }) => tag === locale);
  if (!row) throw new Error(`${locale} is none of scripts/store-screenshots/locales.tsv`);
  return row.playLocales;
}

/** How long each shot lasts, in seconds, from its steps. */
export function shotSecondsOf(video) {
  return video.shots.map(({ steps }) =>
    steps.reduce((sum, step) => sum + (step.kind === "play" ? step.to - step.from : step.seconds), 0));
}

/** The whole video's length, in seconds, the end card included. */
export function secondsOf(video) {
  return shotSecondsOf(video).reduce((sum, seconds) => sum + seconds, video.endSeconds);
}

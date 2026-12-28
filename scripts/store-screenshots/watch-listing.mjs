// Adds the watch app's paragraph to the descriptions of a copy of a store's listing, in place:
// node watch-listing.mjs <android|ios> <metadata folder>. The Fastfile runs it once the watch app ships
// (docs/store-listing-metadata.md#the-watches-paragraph). Each fastlane/watch-listing/<store>/<locale>.txt
// holds, on its first line, the heading the paragraph goes before, and the paragraph from the second on.

import { existsSync, readdirSync, readFileSync, realpathSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const PARAGRAPHS = join(dirname(fileURLToPath(import.meta.url)), "../../fastlane/watch-listing");
const DESCRIPTION_FILES = { android: "full_description.txt", ios: "description.txt" };
export const MAX_CHARS = 4000;

export function withParagraph(description, paragraphFile, name) {
  const [anchor, ...body] = paragraphFile.trim().split("\n");
  if (body.length === 0) throw new Error(`${name}: the watch's file needs a heading and a paragraph after it`);
  const lines = description.split("\n");
  const at = lines.indexOf(anchor);
  if (at === -1) throw new Error(`${name}: the description has no "${anchor}" line to put the watch's paragraph before`);
  lines.splice(at, 0, ...body, "");
  const result = lines.join("\n");
  // Both stores count characters, not UTF-16 units, so an emoji is one.
  const length = [...result.trimEnd()].length;
  if (length > MAX_CHARS) throw new Error(`${name}: ${length} characters with the watch's paragraph, over ${MAX_CHARS}`);
  return result;
}

export function addWatchParagraphs(store, metadata, paragraphs = PARAGRAPHS) {
  const file = DESCRIPTION_FILES[store];
  if (!file) throw new Error(`Unknown store "${store}": android or ios`);
  // Every locale the listing has, so that one added without its paragraph stops here.
  for (const locale of readdirSync(metadata).filter((entry) => existsSync(join(metadata, entry, file)))) {
    const source = join(paragraphs, store, `${locale}.txt`);
    if (!existsSync(source)) throw new Error(`${store}/${locale}: the listing has this locale and the watch has no paragraph for it`);
    const path = join(metadata, locale, file);
    writeFileSync(path, withParagraph(readFileSync(path, "utf8"), readFileSync(source, "utf8"), `${store}/${locale}`));
  }
}

// The real path, since a folder reached through a link (macOS's /tmp) isn't spelled as import.meta.url spells it, and
// a run that skipped this would leave the listing without the paragraph and still exit 0.
if (process.argv[1] && realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) addWatchParagraphs(process.argv[2], process.argv[3]);

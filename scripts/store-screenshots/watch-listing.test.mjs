// The tests of watch-listing.mjs: node --test scripts/store-screenshots/watch-listing.test.mjs
import assert from "node:assert/strict";
import { cpSync, existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { test } from "node:test";
import { fileURLToPath } from "node:url";
import { addWatchParagraphs, withParagraph } from "./watch-listing.mjs";

const FASTLANE = join(dirname(fileURLToPath(import.meta.url)), "../../fastlane");
const STORES = { android: ["metadata/android", "full_description.txt"], ios: ["metadata", "description.txt"] };

for (const [store, [folder, file]] of Object.entries(STORES)) {
  test(`every ${store} listing locale takes its watch paragraph`, () => {
    const source = join(FASTLANE, folder);
    const locales = readdirSync(source).filter((locale) => existsSync(join(source, locale, file)));
    assert.deepEqual(readdirSync(join(FASTLANE, "watch-listing", store)).filter((name) => name.endsWith(".txt")).sort(), locales.map((locale) => `${locale}.txt`).sort());

    const copy = mkdtempSync(join(tmpdir(), "watch-listing-"));
    try {
      cpSync(source, copy, { recursive: true });
      addWatchParagraphs(store, copy);
      for (const locale of locales) {
        const description = readFileSync(join(copy, locale, file), "utf8");
        assert.match(description, store === "android" ? /wear os/i : /apple watch/i, locale);
        assert.doesNotMatch(description, store === "android" ? /apple watch/i : /wear os/i, locale);
      }
    } finally {
      rmSync(copy, { recursive: true, force: true });
    }
  });
}

test("a listing locale with no paragraph stops the upload", () => {
  const listing = mkdtempSync(join(tmpdir(), "watch-listing-"));
  try {
    mkdirSync(join(listing, "fr-FR"));
    writeFileSync(join(listing, "fr-FR", "description.txt"), "Intro\n");
    assert.throws(() => addWatchParagraphs("ios", listing), /ios\/fr-FR: .*no paragraph/);
  } finally {
    rmSync(listing, { recursive: true, force: true });
  }
});

test("the paragraph goes before its heading", () => {
  assert.equal(withParagraph("Intro\n\nYOURS\nThemes\n", "YOURS\nWATCH\nText\n", "en"), "Intro\n\nWATCH\nText\n\nYOURS\nThemes\n");
});

test("a file with no paragraph stops the upload", () => {
  assert.throws(() => withParagraph("Intro\n\nYOURS\n", "\n", "en"), /needs a heading and a paragraph/);
});

test("a heading the description lost stops the upload", () => {
  assert.throws(() => withParagraph("Intro\n", "YOURS\nWATCH\n", "en"), /no "YOURS" line/);
});

test("a description over the stores' limit stops the upload", () => {
  assert.throws(() => withParagraph(`${"a".repeat(3999)}\nYOURS`, "YOURS\nWATCH\n", "en"), /over 4000/);
});

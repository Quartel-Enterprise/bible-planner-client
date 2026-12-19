// The tests of search-art.mjs: node --test scripts/store-screenshots/listing-art/search-art.test.mjs
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import { readLocales } from "../tables.mjs";
import { SCREENS } from "./compose.mjs";
import { ASSETS, assetsOf, parseSearchCopy } from "./search-art.mjs";

test("search-copy.tsv has every word of every image in every language of locales.tsv", () => {
  const copy = parseSearchCopy(readFileSync(join(import.meta.dirname, "search-copy.tsv"), "utf8"));
  assert.deepEqual([...copy.keys()], readLocales().map((locale) => locale.tag));
  for (const [tag, words] of copy) {
    for (const name of Object.keys(ASSETS)) assert.ok(words.titles[name].every(Boolean), `${tag} ${name} has no phrase`);
    assert.equal(words.chips.length, 2, tag);
    assert.ok(words.name && words.day && words.book, tag);
  }
});

test("a run draws one store's images or all of them", () => {
  assert.deepEqual(assetsOf("play"), ["feature-graphic"]);
  assert.deepEqual(assetsOf("app-store"), ["header", "search-results"]);
  assert.deepEqual(assetsOf(undefined), Object.keys(ASSETS));
  assert.throws(() => assetsOf("mac"), /ART_STORE is app-store or play/);
});

test("Apple's images show no Pro screen, since a crop can leave its badge out", () => {
  for (const name of assetsOf("app-store")) {
    assert.deepEqual(ASSETS[name].phones.map(([screen]) => screen).filter((screen) => SCREENS[screen].pro), [], name);
  }
});

test("search-copy.tsv refuses a language written twice", () => {
  const row = "es\tName\tHeader\tSearch\tFeature\tDay\tBook\tOne|Two";
  assert.throws(() => parseSearchCopy(`# tag\tname\theader\tsearch\tfeature\tday\tbook\tchips\n${row}\n${row}\n`), /has es twice/);
});

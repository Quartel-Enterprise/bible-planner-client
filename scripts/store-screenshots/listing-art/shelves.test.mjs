// The tests of shelves.mjs: node --test scripts/store-screenshots/listing-art/shelves.test.mjs
import assert from "node:assert/strict";
import { test } from "node:test";
import { readLocales } from "../tables.mjs";
import { PLATFORMS, shelfOf } from "./local-set.mjs";
import { check } from "./shelves.mjs";

const LOCALES = readLocales().flatMap(({ appStoreLocales }) => appStoreLocales);

function asStaged(platform) {
  const shelves = LOCALES.flatMap((locale) =>
    PLATFORMS[platform].devices.map((device) => ({
      locale, shelf: `APP_${device}`, isWhole: true,
      screenshots: shelfOf(device, locale).map(({ file }) => ({ fileName: file, state: "COMPLETE" })),
    })));
  return { platform, locales: LOCALES, shelves };
}

test("shelves that hold what was staged, in order, have no problem", () => {
  assert.deepEqual(check(asStaged("ios")), []);
  assert.deepEqual(check(asStaged("mac")), []);
});

test("a file listed twice, a missing one and one that wasn't staged are named", () => {
  const read = asStaged("mac");
  const [first, second] = read.shelves;
  first.screenshots.splice(1, 0, { ...first.screenshots[0] });
  const [lost] = second.screenshots.splice(2, 1, { fileName: "03_old_mac.png", state: "COMPLETE" });
  assert.deepEqual(check(read), [
    `en-US APP_mac lists ${first.screenshots[0].fileName} 2 times`,
    `pt-BR APP_mac lacks ${lost.fileName}`,
    "pt-BR APP_mac holds 03_old_mac.png, which wasn't staged",
  ]);
});

test("an image App Store Connect never got, one it is processing and a wrong order are told apart", () => {
  const read = asStaged("mac");
  const [first, second, third] = read.shelves;
  first.screenshots[0].state = "FAILED";
  second.screenshots[0].state = "UPLOAD_COMPLETE";
  third.screenshots.reverse();
  const [failed, processing, unsorted] = check(read);
  assert.match(failed, /en-US .* never got the whole of 01_plan_mac\.png \(FAILED\)/);
  assert.match(processing, /pt-BR .* is still processing 01_plan_mac\.png/);
  assert.match(unsorted, /es-MX .* is out of order/);
});

test("a shelf, or a locale's every shelf, that isn't there is named", () => {
  const read = asStaged("ios");
  read.shelves = read.shelves.filter(({ locale, shelf }) => locale !== "es-ES" && !(locale === "en-US" && shelf === "APP_iphone_duo"));
  assert.deepEqual(check(read), ["en-US has no iphone_duo shelf", ...PLATFORMS.ios.devices.map((device) => `es-ES has no ${device} shelf`)]);
});

test("a shelf whose read failed only asks for the tidy-up again, not for its locale to be sent", () => {
  const read = asStaged("mac");
  read.shelves[0] = { ...read.shelves[0], isWhole: false, screenshots: [] };
  assert.deepEqual(check(read), ["en-US APP_mac could not be read whole: run the tidy-up again"]);
});

test("a shelf that couldn't be read whole is not taken for a good one, and an extra locale is named", () => {
  const read = asStaged("mac");
  read.shelves[0].isWhole = false;
  read.locales = [...LOCALES, "fr-FR"];
  assert.deepEqual(check(read), ["en-US APP_mac could not be read whole: run the tidy-up again", "fr-FR is on the version and not in locales.tsv"]);
});

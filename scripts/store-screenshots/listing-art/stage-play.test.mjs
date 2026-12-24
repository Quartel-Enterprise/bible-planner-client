// The tests of stage-play.mjs: node --test scripts/store-screenshots/listing-art/stage-play.test.mjs
import assert from "node:assert/strict";
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { PLAY_DEVICES, storyOf } from "./compose.mjs";
import { planPlayStaging, wearShelfOf } from "./stage-play.mjs";
import { stage } from "./staging.mjs";

const SPANISH = { tag: "es", playLocales: ["es-419", "es-ES", "es-US"] };

function drawnArt(tag, { leaveOut } = {}) {
  const art = mkdtempSync(join(tmpdir(), "art-"));
  for (const device of PLAY_DEVICES) {
    mkdirSync(join(art, device, tag), { recursive: true });
    for (const entry of storyOf(device, tag)) {
      if (`${device}/${entry.name}` !== leaveOut) writeFileSync(join(art, device, tag, `${entry.name}.png`), device);
    }
  }
  return art;
}

function drawnGraphic(tag) {
  const search = mkdtempSync(join(tmpdir(), "search-"));
  mkdirSync(join(search, tag), { recursive: true });
  writeFileSync(join(search, tag, "feature-graphic.png"), "");
  return search;
}

// A PNG's signature, header and closing chunk, all the staging reads of a watch's capture.
function pngHeader({ width = 456, height = 456, colorType = 2 } = {}) {
  const png = Buffer.alloc(45);
  Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]).copy(png);
  png.writeUInt32BE(13, 8);
  png.write("IHDR", 12, "latin1");
  png.writeUInt32BE(width, 16);
  png.writeUInt32BE(height, 20);
  png[24] = 8;
  png[25] = colorType;
  png.write("IEND", 37, "latin1");
  return png;
}

function drawnWatch(tag, changed = {}) {
  const captures = mkdtempSync(join(tmpdir(), "captures-"));
  mkdirSync(join(captures, "wear", tag), { recursive: true });
  for (const screen of wearShelfOf(tag)) {
    if (changed[screen] !== null) writeFileSync(join(captures, "wear", tag, `${screen}.png`), pngHeader(changed[screen]));
  }
  return captures;
}

test("stages each device's eight images under its image type, in every Play locale of the language", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));
  mkdirSync(join(metadata, "es-419", "images", "phoneScreenshots"), { recursive: true });
  writeFileSync(join(metadata, "es-419", "images", "phoneScreenshots", "10_stale.png"), "");
  mkdirSync(join(metadata, "es-419", "changelogs"), { recursive: true });

  const count = stage(planPlayStaging({ locales: [SPANISH], art: drawnArt("es"), search: drawnGraphic("es"), captures: drawnWatch("es"), metadata }));

  assert.equal(count, 3 * 3 * 8 + 3 + 3 * 6);
  assert.ok(existsSync(join(metadata, "es-ES", "images", "featureGraphic.png")));
  for (const locale of SPANISH.playLocales) {
    for (const type of ["phoneScreenshots", "sevenInchScreenshots", "tenInchScreenshots"]) {
      assert.deepEqual(readdirSync(join(metadata, locale, "images", type)).length, 8, `${locale} ${type}`);
    }
  }
  assert.ok(!existsSync(join(metadata, "es-419", "images", "phoneScreenshots", "10_stale.png")), "a stale image stayed");
  assert.ok(existsSync(join(metadata, "es-419", "changelogs")), "the listing beside the images went");
  assert.ok(!readdirSync(join(metadata, "es-ES", "images", "phoneScreenshots")).includes("09_day.png"));
});

test("stages nothing while a device lacks an image", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));

  assert.throws(
    () => planPlayStaging({ locales: [SPANISH], art: drawnArt("es", { leaveOut: "play_tablet_7/03_reader" }), search: drawnGraphic("es"), captures: drawnWatch("es"), metadata }),
    /play_tablet_7 es lacks 03_reader\.png/,
  );
  assert.deepEqual(readdirSync(metadata), []);
});

test("names a missing feature graphic and a missing image together", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));

  assert.throws(
    () => planPlayStaging({ locales: [SPANISH], art: drawnArt("es", { leaveOut: "play_phone/01_plan" }), search: drawnGraphic("pt-BR"), captures: drawnWatch("es"), metadata }),
    /es lacks feature-graphic\.png: run search-art\.mjs[\s\S]*play_phone es lacks 01_plan\.png/,
  );
  assert.deepEqual(readdirSync(metadata), []);
});

test("stages the watch's captures in the order of its shelf, in every Play locale of the language", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));

  stage(planPlayStaging({ locales: [SPANISH], art: drawnArt("es"), search: drawnGraphic("es"), captures: drawnWatch("es"), metadata }));

  for (const locale of SPANISH.playLocales) {
    const folder = join(metadata, locale, "images", "wearScreenshots");
    assert.deepEqual(
      readdirSync(folder).sort(),
      ["01_today.png", "02_reader.png", "03_day_complete.png", "04_episodes.png", "05_episode_player.png", "06_tile.png"],
    );
    assert.deepEqual(readFileSync(join(folder, "01_today.png")), pngHeader());
  }
});

test("shows the watch's chapter player only in the languages the app narrates", () => {
  assert.ok(!wearShelfOf("es").includes("listening"));
  assert.equal(wearShelfOf("pt-BR").indexOf("listening"), 2);
  assert.ok(wearShelfOf("pt-BR").length <= 8, "Google Play takes eight screenshots");
});

test("stages nothing while a watch's capture is missing or Google Play would refuse it", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));
  const captures = drawnWatch("es", { today: null, reader: { width: 400 }, tile: { width: 320, height: 320 }, episodes: { colorType: 6 } });
  writeFileSync(join(captures, "wear", "es", "day_complete.png"), "");
  writeFileSync(join(captures, "wear", "es", "episode_player.png"), pngHeader().subarray(0, 33));

  assert.throws(
    () => planPlayStaging({ locales: [SPANISH], art: drawnArt("es"), search: drawnGraphic("es"), captures, metadata }),
    (error) => {
      assert.match(error.message, /es lacks today\.png: run capturePlayArt/);
      assert.match(error.message, /es reader\.png is 400x456, not square/);
      assert.match(error.message, /es tile\.png is 320 px a side, not 384 to 3840/);
      assert.match(error.message, /es day_complete\.png is not a readable PNG/);
      assert.match(error.message, /es episode_player\.png is cut short/);
      assert.match(error.message, /es episodes\.png has an alpha channel/);
      return true;
    },
  );
  assert.deepEqual(readdirSync(metadata), []);
});

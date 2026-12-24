// The tests of draw-watch.mjs: node --test scripts/store-screenshots/listing-art/draw-watch.test.mjs
import assert from "node:assert/strict";
import { mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { crc32, deflateSync } from "node:zlib";
import { COLOR_RGB, describePng } from "../png.mjs";
import { BARE_DEVICES } from "./compose.mjs";
import { drawWatch } from "./draw-watch.mjs";

const { width: WIDTH, height: HEIGHT, shelf: SHELF } = BARE_DEVICES.apple_watch;
const temporary = () => mkdtempSync(join(tmpdir(), "watch-"));

function chunk(type, data) {
  const typed = Buffer.concat([Buffer.from(type, "latin1"), data]);
  const length = Buffer.alloc(4);
  length.writeUInt32BE(data.length);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(typed));
  return Buffer.concat([length, typed, crc]);
}

// An RGBA picture of one color, as the simulator photographs: every byte 255 but each row's filter.
function captureOf(width, height) {
  const header = Buffer.alloc(13);
  header.writeUInt32BE(width, 0);
  header.writeUInt32BE(height, 4);
  header.set([8, 6, 0, 0, 0], 8);
  const row = Buffer.alloc(1 + width * 4, 0xff);
  row[0] = 0;
  const rows = Buffer.concat(Array.from({ length: height }, () => row));
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk("IHDR", header), chunk("IDAT", deflateSync(rows)), chunk("IEND", Buffer.alloc(0)),
  ]);
}

function capturesOf(tags) {
  const captures = temporary();
  for (const tag of tags) {
    mkdirSync(join(captures, "watch", tag), { recursive: true });
    for (const screen of SHELF) writeFileSync(join(captures, "watch", tag, `${screen}.png`), captureOf(WIDTH, HEIGHT));
  }
  return captures;
}

test("each language's captures are numbered in shelf order, without the alpha channel App Store Connect refuses", () => {
  const art = temporary();
  mkdirSync(join(art, "apple_watch/en-US"), { recursive: true });
  writeFileSync(join(art, "apple_watch/en-US/09_old.png"), "");

  assert.equal(drawWatch({ tags: ["en-US", "es"], captures: capturesOf(["en-US", "es"]), art }), 11);

  assert.deepEqual(readdirSync(join(art, "apple_watch/en-US")), [
    "01_today.png", "02_reader.png", "03_listening.png", "04_day_complete.png", "05_episodes.png", "06_episode_player.png",
  ]);
  assert.deepEqual(readdirSync(join(art, "apple_watch/es")), [
    "01_today.png", "02_reader.png", "03_day_complete.png", "04_episodes.png", "05_episode_player.png",
  ]);
  const { width, height, colorType } = describePng(readFileSync(join(art, "apple_watch/en-US/01_today.png")));
  assert.deepEqual([width, height, colorType], [WIDTH, HEIGHT, COLOR_RGB]);
});

test("a missing capture and one of another watch are named, and no image is replaced", () => {
  const art = temporary();
  const captures = capturesOf(["en-US"]);
  rmSync(join(captures, "watch/en-US/reader.png"));
  writeFileSync(join(captures, "watch/en-US/today.png"), captureOf(422, 514));

  assert.throws(() => drawWatch({ tags: ["en-US"], captures, art }), ({ message }) => {
    assert.match(message, /reader\.png is missing: run capture-watch\.sh/);
    assert.match(message, /today\.png is 422x514, not 416x496/);
    return true;
  });
  assert.deepEqual(readdirSync(art), []);
});

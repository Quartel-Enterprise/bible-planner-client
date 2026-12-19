import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import { readLocales, ROOT } from "../store-screenshots/tables.mjs";
import { watchAddressOf } from "./play-link.mjs";

const WATCH = "https://www.youtube.com/watch?v=aB3_-dEfGh1";

for (const address of [
  WATCH,
  "https://youtu.be/aB3_-dEfGh1?si=share",
  "https://youtube.com/shorts/aB3_-dEfGh1",
  "https://studio.youtube.com/video/aB3_-dEfGh1/edit",
  "https://m.youtube.com/watch?v=aB3_-dEfGh1&t=3s",
]) {
  test(`${address} becomes the watch address`, () => {
    assert.equal(watchAddressOf(address), WATCH);
  });
}

for (const address of [
  "",
  "aB3_-dEfGh1",
  "https://vimeo.com/123",
  "https://www.youtube.com/@canal",
  "https://youtu.be/",
  "https://www.youtube.com/c/aB3_-dEfGh1",
  "https://www.youtube.com/user/aB3_-dEfGh1",
]) {
  test(`"${address}" is refused`, () => {
    assert.throws(() => watchAddressOf(address));
  });
}

// fastlane sends video.txt as it is: an empty file takes the video off the listing, and a line break goes with the address.
for (const playLocale of readLocales().flatMap(({ playLocales }) => playLocales)) {
  const file = join(ROOT, "fastlane/metadata/android", playLocale, "video.txt");
  if (!existsSync(file)) continue;
  test(`${playLocale}'s video.txt is only a watch address`, () => {
    const address = readFileSync(file, "utf8");
    assert.equal(address, watchAddressOf(address));
  });
}

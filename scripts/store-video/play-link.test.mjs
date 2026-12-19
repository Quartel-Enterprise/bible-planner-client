import assert from "node:assert/strict";
import { test } from "node:test";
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

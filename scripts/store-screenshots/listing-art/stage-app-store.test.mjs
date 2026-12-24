// The tests of stage-app-store.mjs: node --test scripts/store-screenshots/listing-art/stage-app-store.test.mjs
import assert from "node:assert/strict";
import { existsSync, mkdirSync, mkdtempSync, readdirSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { APP_STORE_DEVICES, appStoreShelves, storyOf } from "./compose.mjs";
import { planAppStoreStaging } from "./stage-app-store.mjs";
import { stage } from "./staging.mjs";

const SPANISH = { tag: "es", appStoreLocales: ["es-MX", "es-ES"] };

function drawnArt(tag, { leaveOut, devices = APP_STORE_DEVICES } = {}) {
  const art = mkdtempSync(join(tmpdir(), "art-"));
  for (const device of devices) {
    mkdirSync(join(art, device, tag), { recursive: true });
    for (const entry of storyOf(device, tag)) {
      if (`${device}/${entry.name}` !== leaveOut) writeFileSync(join(art, device, tag, `${entry.name}.png`), device);
    }
  }
  return art;
}

test("stages every device's images under each App Store locale of the language, named by screen and device", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));
  mkdirSync(join(staged, "es-MX"));
  writeFileSync(join(staged, "es-MX", "stale_iphone_6_5.png"), "");

  const count = stage(planAppStoreStaging({ locales: [SPANISH], art: drawnArt("es"), staged, devices: appStoreShelves(false) }));

  assert.equal(count, 2 * 5 * 10);
  for (const locale of SPANISH.appStoreLocales) {
    const files = readdirSync(join(staged, locale));
    assert.equal(files.length, 50);
    assert.ok(files.includes("01_plan_iphone_6_5.png"));
    assert.ok(files.includes("02_episodes_ipad_11.png"));
  }
  assert.ok(!existsSync(join(staged, "es-MX", "stale_iphone_6_5.png")), "a stale image stayed");
});

test("stages nothing while a device lacks an image", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));

  assert.throws(
    () => planAppStoreStaging({ locales: [SPANISH], art: drawnArt("es", { leaveOut: "ipad_11/06_chat" }), staged }),
    /ipad_11 es lacks 06_chat\.png/,
  );
  assert.deepEqual(readdirSync(staged), []);
});

test("the Apple Watch's images go beside the iPhone's once it ships, and stay out until then", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));
  const devices = appStoreShelves(true);
  const art = drawnArt("es", { devices });

  stage(planAppStoreStaging({ locales: [SPANISH], art, staged, devices }));
  assert.ok(readdirSync(join(staged, "es-MX")).includes("01_today_apple_watch.png"));

  stage(planAppStoreStaging({ locales: [SPANISH], art, staged, devices: appStoreShelves(false) }));
  assert.deepEqual(readdirSync(join(staged, "es-MX")).filter((name) => name.includes("apple_watch")), []);
});

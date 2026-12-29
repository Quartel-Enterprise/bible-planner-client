// The tests of compose.mjs: node --test scripts/store-screenshots/listing-art/compose.test.mjs
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { parseCopy, readLocales, readTable, TABLES } from "../tables.mjs";
import { APP_STORE_DEVICES, appStoreShelves, captureOf, MAC_DEVICES, DEVICES, devicesOf, disagreementsWith, hasCaptures, layoutOf, specOf, pageOf, PLAY_DEVICES, SCREENS, SHIPS_APPLE_WATCH, storyOf, calloutBoxOf, findCard } from "./compose.mjs";

test("copy.tsv has a title of one or two lines for every image of every shelf, and no other", () => {
  const copy = parseCopy(readFileSync(join(import.meta.dirname, "copy.tsv"), "utf8"));
  const tags = readLocales().map((locale) => locale.tag);
  for (const tag of tags) {
    const shown = new Set(Object.keys(DEVICES).flatMap((device) => storyOf(device, tag).map((entry) => entry.screen)));
    for (const screen of shown) {
      const title = copy.get(tag)?.get(screen)?.title ?? [];
      assert.ok([1, 2].includes(title.length) && title.every(Boolean), `copy.tsv has no ${tag} ${screen}`);
    }
    assert.deepEqual([...copy.get(tag).keys()].filter((screen) => !shown.has(screen)), [], `copy.tsv has ${tag} words no shelf shows`);
  }
  assert.deepEqual([...copy.keys()].filter((tag) => !tags.includes(tag)), [], "copy.tsv has a language locales.tsv hasn't");
});

test("a shelf holds what its store takes, in file-name order, with the episodes right after the plan", () => {
  for (const { tag } of readLocales()) {
    for (const device of Object.keys(DEVICES)) {
      const names = storyOf(device, tag).map((entry) => entry.name);
      assert.equal(names.length, DEVICES[device].store === "play" ? 8 : 10, device);
      assert.deepEqual(names, [...names].sort(), device);
      assert.equal(new Set(names.map((name) => name.slice(3))).size, names.length, device);
      assert.deepEqual(names.slice(0, 2), ["01_plan", "02_episodes"], device);
    }
  }
});

test("Spanish, which the app narrates no version in, shows the annotations in the narration's place", () => {
  const screensOf = (tag) => storyOf("play_phone", tag).map((entry) => entry.screen);
  assert.ok(screensOf("pt-BR").includes("listening") && !screensOf("pt-BR").includes("annotations"));
  assert.ok(!screensOf("es").includes("listening") && screensOf("es").includes("annotations"));
  assert.ok(!storyOf("iphone_6_7", "es").some((entry) => entry.screen === "listening"));
});

test("an App Store screen comes from the iOS app's capture, a Play one from Robolectric's", () => {
  const root = mkdtempSync(join(tmpdir(), "listing-art-"));
  const roots = { SWIFTUI_CAPTURES: join(root, "swiftui"), PLAY_CAPTURES: join(root, "play") };
  const plan = { screen: "plan", ...SCREENS.plan };
  const write = (folder) => {
    mkdirSync(folder, { recursive: true });
    writeFileSync(join(folder, `${plan.file}.png`), "");
  };

  assert.equal(captureOf("iphone_6_7", plan, "en-US", roots), null);
  assert.equal(hasCaptures("iphone_6_7", roots), false);
  write(join(roots.SWIFTUI_CAPTURES, "reading_plan/iphone67/en-US"));
  assert.equal(captureOf("iphone_6_7", plan, "en-US", roots).source, "SwiftUI");
  assert.equal(hasCaptures("iphone_6_7", roots), true);
  // The iPad 11" draws the 13" capture.
  write(join(roots.SWIFTUI_CAPTURES, "reading_plan/ipad13/en-US"));
  assert.equal(captureOf("ipad_11", plan, "en-US", roots).file, join(roots.SWIFTUI_CAPTURES, "reading_plan/ipad13/en-US", `${plan.file}.png`));
  assert.equal(hasCaptures("play_phone", roots), false);
  write(join(roots.PLAY_CAPTURES, "playphone/en-US"));
  assert.equal(captureOf("play_phone", plan, "en-US", roots).source, "Robolectric");
  assert.equal(hasCaptures("play_phone", roots), true);
  assert.equal(hasCaptures("mac", roots), false);
  write(join(roots.SWIFTUI_CAPTURES, "reading_plan/mac/en-US"));
  assert.equal(captureOf("mac", plan, "en-US", roots).file, join(roots.SWIFTUI_CAPTURES, "reading_plan/mac/en-US", `${plan.file}.png`));
  assert.equal(hasCaptures("mac", roots), true);
});

test("screens.tsv captures every screen of SCREENS, under its module and in its theme", () => {
  const screens = readTable(join(TABLES, "screens.tsv"));
  assert.deepEqual(disagreementsWith(screens), []);
  const others = screens.filter((screen) => !["reading_plan", "reading_plan_light", "chat"].includes(screen.fileName));
  assert.deepEqual(disagreementsWith([
    ...others,
    { fileName: "reading_plan", module: "plan", theme: "dark" },
    { fileName: "reading_plan_light", module: "reading_plan", theme: "dark" },
    { fileName: "new", module: "x", theme: "dark" },
  ]), [
    "screens.tsv files reading_plan under plan, SCREENS under reading_plan",
    "screens.tsv captures reading_plan_light dark, SCREENS draws it light",
    "screens.tsv captures new, which SCREENS hasn't",
    "screens.tsv doesn't capture chat",
  ]);
});

test("the Apple Watch's captures go bare in the App Store's sets, once the watch app ships", () => {
  const { width, height } = specOf("apple_watch", "today");
  assert.deepEqual([width, height], [416, 496]);
  assert.throws(() => devicesOf({ ART_STORE: "app-store", ART_DEVICES: "apple_watch" }), /ART_DEVICES names apple_watch/);
  assert.deepEqual(appStoreShelves(false), APP_STORE_DEVICES);
  assert.deepEqual(appStoreShelves(true), [...APP_STORE_DEVICES, "apple_watch"]);
  assert.ok(storyOf("apple_watch", "en-US").some(({ screen }) => screen === "listening"));
  assert.ok(!storyOf("apple_watch", "es").some(({ screen }) => screen === "listening"), "the app narrates no Spanish version");
});

test("a run draws one store's devices, some devices, or every device with captures", () => {
  assert.deepEqual(devicesOf({ ART_STORE: "app-store" }), APP_STORE_DEVICES);
  assert.deepEqual(devicesOf({ ART_STORE: "play" }, () => false), PLAY_DEVICES);
  assert.deepEqual(devicesOf({ ART_STORE: "mac" }), MAC_DEVICES);
  assert.ok(!APP_STORE_DEVICES.includes("mac"));
  assert.deepEqual(devicesOf({ ART_STORE: "app-store", ART_DEVICES: "ipad_11" }), ["ipad_11"]);
  assert.throws(() => devicesOf({ ART_STORE: "app-store", ART_DEVICES: "play_phone" }), /ART_DEVICES names play_phone/);
  assert.throws(() => devicesOf({ ART_STORE: "web" }), /ART_STORE is app-store, mac or play/);
  assert.deepEqual(devicesOf({}, () => false), []);
  assert.deepEqual(devicesOf({}, (device) => DEVICES[device].store === "play"), PLAY_DEVICES);
  assert.deepEqual(devicesOf({}, () => true), Object.keys(DEVICES));
});

const captures = { iphone65: [1284, 2778], iphone67: [1290, 2796], ipad13: [2732, 2048], playphone: [1236, 2676], playtablet7: [1920, 1200], playtablet10: [2560, 1600], mac: [2880, 1856], iphoneduo: [1398, 2034], iphoneduoopen: [2852, 2006] };

test("the device keeps the capture's proportions and sits inside the sides, under the title", () => {
  const specs = Object.keys(DEVICES).flatMap((device) => ["plan", "chat"].map((screen) => [device, specOf(device, screen)]));
  for (const [device, spec] of specs) {
    const [width, height] = captures[spec.slot];
    const layout = layoutOf(spec, width, height);
    const screenRatio = (layout.deviceHeight - 2 * layout.bezel) / (layout.deviceWidth - 2 * layout.bezel);
    assert.ok(Math.abs(screenRatio - height / width) < 0.01, `${device} stretches its capture`);
    assert.ok(layout.left >= 0 && layout.left + layout.deviceWidth <= spec.width, `${device} is wider than its canvas`);
    const titleBottom = (spec.titleTop + spec.title * 1.08 * (spec.wide ? 1 : 2)) * spec.width;
    assert.ok(layout.top >= titleBottom, `${device} covers its title`);
  }
});

// A 100-point capture at one pixel a point, its cards the rows where the column at 50 differs from the edge.
function captureWith(cards, height = 300) {
  const pixels = Buffer.alloc(100 * height * 4);
  for (const [top, bottom] of cards) for (let y = top; y < bottom; y++) pixels.fill(200, (y * 100 + 50) * 4, (y * 100 + 51) * 4);
  return { width: 100, height, pixels };
}

test("a callout finds its card below a point, tall enough, across a divider, and cut at its limit", () => {
  const callout = { x: 0, w: 100, from: 40, min: 30, probe: 50, edge: 2 };
  const capture = captureWith([[0, 35], [50, 60], [100, 140], [142, 180]]);

  assert.deepEqual(findCard(capture, callout, 100), { y: 100, h: 80 });
  assert.deepEqual(findCard(capture, { ...callout, max: 50 }, 100), { y: 100, h: 50 });
  assert.equal(findCard(capture, { ...callout, min: 100 }, 100), null);
  assert.deepEqual(findCard(capture, { x: 0, w: 100, y: 10, h: 20 }, 100), { y: 10, h: 20 });
});

test("a callout stays on the canvas, even over a card the canvas cuts off", () => {
  const spec = DEVICES.play_phone;
  const layout = layoutOf(spec, ...captures.playphone);
  const box = calloutBoxOf(spec, layout, { x: 16, w: 380, width: 0.92 }, { y: 800, h: 70 });

  assert.ok(box.left > 0 && box.left + box.width < spec.width);
  assert.ok(box.top + box.height < spec.height);
});

const pageWith = (device, words) => {
  const spec = DEVICES[device];
  return pageOf({
    spec, layout: layoutOf(spec, ...captures[spec.slot]), capture: "/c.png", words, theme: "light", isPro: false, tag: "en-US", index: 1, count: 8,
  });
};

test("a page escapes its title, draws its own slice of the shelf and the status bar dark on a light screen", () => {
  const page = pageWith("iphone_6_7", { title: ["A <b>", "\"q\" & r"] });

  assert.match(page, /<span>A &lt;b&gt;<\/span><span>&quot;q&quot; &amp; r<\/span>/);
  assert.match(page, / -1290px 0\/10320px 100%/);
  assert.match(page, /viewBox="1290 0 1290 2796"/);
  assert.match(page, /color:#000/);
  assert.match(page, />9:41</);
  assert.doesNotMatch(page, /class="pro"/);
});

test("a Mac page writes the title as one line and draws the window as it is, with no status bar", () => {
  const page = pageWith("mac", { title: ["One,", "two."] });

  assert.match(page, /<span>One, two\.<\/span>/);
  assert.match(page, /class="device window"/);
  assert.doesNotMatch(page, /class="status"/);
});

test("the iPhone Duo's shelf takes a screen with two panes from the open display and the rest from the closed one", () => {
  assert.deepEqual(["plan", "chat"].map((screen) => specOf("iphone_duo", screen).slot), ["iphoneduoopen", "iphoneduo"]);
  assert.equal(specOf("iphone_6_7", "plan").slot, "iphone67");
});

// The program and its arguments are read from the Fastfile, whose lanes would otherwise draw the art to ask for the switch.
test("the Fastfile reads whether the watch ships without drawing the art", () => {
  const fastfile = readFileSync(join(import.meta.dirname, "../../../fastlane/Fastfile"), "utf8");
  const body = fastfile.match(/^def ships_watch\?\(store\)\n([\s\S]*?)^end$/m)[1];
  const program = [...body.matchAll(/^\s+(?:program = )?"((?:const|if) .*)"/gm)].map(([, line]) => line).join("");
  const [, list] = body.match(/IO\.popen\(\[(.*?)\]/);
  const values = { program, compose: join(import.meta.dirname, "compose.mjs") };
  const [, ...args] = list.split(", ").map((item) => values[item] ?? JSON.parse(item));

  // Why: drawing fails on a locale the listing lacks, so a run that tries to draw exits with an error and writes nothing.
  const { status, stdout } = spawnSync(process.execPath, args, {
    encoding: "utf8",
    env: { ...process.env, ART_LOCALES: "none" },
    timeout: 20_000,
  });

  assert.equal(status, 0);
  assert.equal(stdout.trim(), String(SHIPS_APPLE_WATCH));
});

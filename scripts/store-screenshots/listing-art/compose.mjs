// Draws the store listing's art (docs/store-listing-screenshots.md): for each device and language, the screens of
// storyOf in a device, on the listing's blue, under the title copy.tsv gives them, with a part of the screen enlarged. The captures are bare
// screens: the iOS app's, which capture-ios.sh takes on the simulator, the Mac app's window, which capture-mac.sh
// photographs, and the Android app's, which Robolectric draws for Google Play. Each page is laid out in a headless Chrome (../chrome.mjs) and written to
// store_listings/listing-art/<device>/<tag>/<file>.png, opaque.
//
//   node scripts/store-screenshots/listing-art/compose.mjs
//   ART_DEVICES=iphone_6_7,ipad_13 ART_LOCALES=en-US,pt-BR node scripts/store-screenshots/listing-art/compose.mjs
//   ART_STORE=app-store node scripts/store-screenshots/listing-art/compose.mjs
//   ART_STORE=mac node scripts/store-screenshots/listing-art/compose.mjs
import { existsSync, readFileSync } from "node:fs";
import { mkdir, readFile, rm, writeFile } from "node:fs/promises";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { launchChrome } from "../chrome.mjs";
import { describePng, readPixels, stackedWithoutAlpha } from "../png.mjs";
import { narrowed, parseCopy, readLocales, readTable, ROOT, TABLES } from "../tables.mjs";

const HERE = import.meta.dirname;
export const SWIFTUI_CAPTURES = join(ROOT, "build/outputs/swiftui-screenshot-captures");
export const PLAY_CAPTURES = join(ROOT, "build/outputs/play-art-captures");
export const OUTPUT = join(ROOT, "store_listings/listing-art");
// A folder of the run's own, so two runs can draw different devices side by side.
const PAGES = join(ROOT, "build/outputs/listing-art-pages", String(process.pid));

// The shelf's blues, one per image in order, around the logo's #4A6CF7: each runs into the next image's.
const COLORS = ["#3D5FEA", "#2F4BC9", "#3A5AE0", "#2A43B8", "#2438A0", "#3D5FEA", "#2A43B8", "#2438A0", "#2F4BC9", "#3D5FEA"];

/**
 * The screens the art draws: the capture's file name, the module the Apple captures are filed under, and the theme the
 * status bar's color. A `pro` one wears the Pro badge, since the App Store asks a shot to say when what it shows is
 * paid for.
 */
export const SCREENS = {
  plan: { file: "reading_plan", module: "reading_plan", theme: "dark" },
  episodes: { file: "episodes", module: "episodes", theme: "dark", pro: true },
  reader: { file: "read", module: "read", theme: "dark" },
  study: { file: "day_study", module: "day_study", theme: "dark" },
  episode_player: { file: "episode_player", module: "episodes", theme: "dark", pro: true },
  chat: { file: "chat", module: "chat", theme: "dark" },
  listening: { file: "listening", module: "read", theme: "dark" },
  annotations: { file: "annotations", module: "read", theme: "dark" },
  books: { file: "books", module: "books", theme: "dark" },
  day: { file: "day", module: "day", theme: "dark" },
  plan_light: { file: "reading_plan_light", module: "reading_plan", theme: "light" },
};

// The listing languages the app narrates no Bible version in, whose shelf shows no narration.
export const UNNARRATED = ["es"];
// What each store's shelf holds at most: Google Play eight images a device, the App Store ten.
const PLAY_SHELF = 8;

// Where the title and the device sit, as fractions of the canvas's width, so a longer canvas only shows more of the
// screen: the title's corner and size, the device's top and width (it is centered, and may run off the bottom), its
// bezel and its corners (`radius` of the device's own width). `path` is the height of the dashed line that runs through
// the whole shelf. A `wide` canvas writes the title's two lines as one.
const PHONE = {
  titleLeft: 0.07, titleTop: 0.135, title: 0.104, deviceTop: 0.5, deviceWidth: 0.76, bezel: 0.019, radius: 0.16, path: 1.68,
};
const TABLET = {
  wide: true, titleLeft: 0.05, titleTop: 0.036, title: 0.055, deviceTop: 0.135, deviceWidth: 0.82, bezel: 0.0095, radius: 0.03, path: 0.42,
};
// The Mac's window is drawn as it is, its own corners and all, with a shadow in place of a device's bezel.
const MAC = {
  wide: true, titleLeft: 0.05, titleTop: 0.034, title: 0.05, deviceTop: 0.118, deviceWidth: 0.78, bezel: 0, radius: 0, path: 0.4, window: true,
};

// The iPhone Duo closed, a phone less tall, and open, its inner display lying down, wide enough for the two panes. Its
// status bar sits beside its camera, among the app's own buttons, so the art draws none.
const DUO = {
  titleLeft: 0.065, titleTop: 0.112, title: 0.086, deviceTop: 0.4, deviceWidth: 0.76, bezel: 0.017, radius: 0.1, path: 1.2,
};
const DUO_OPEN = { ...TABLET, deviceTop: 0.13, bezel: 0.0095, radius: 0.035 };

// An iPhone's callouts by its screen's width and the height of its status bar, which is all that moves them.
function iphoneCallouts(width, statusBar) {
  const card = { x: 20, w: width - 40, probe: 36, edge: 4, width: 0.92 };
  return {
    plan: { ...card, from: 340, min: 130 },
    episodes: { ...card, from: 320, min: 180, max: 189 },
    study: { ...card, x: 16, w: width - 32, from: 265, min: 130 },
    episode_player: { x: 0, w: width, y: statusBar, h: (width * 9) / 16, width: 0.94, isRaised: true },
    listening: { ...card, x: 16, w: width - 32, from: 700, min: 50, probe: 60 },
    books: { ...card, from: 260, min: 150, max: 158 },
  };
}

/**
 * The part of a screen drawn larger over it, per capture slot and screen, in the capture's points: the card that
 * starts at `from` or below and is at least `min` tall, found in the capture itself since longer words move it, from
 * `x` and `w` wide, cut at `max` when a list runs on; or the rows `y` and `h` where nothing moves them. A row belongs to a card when its color at `probe` differs from the screen's own at `edge`. `width`
 * is how wide it is drawn, as a fraction of the canvas. An `isRaised` one grows upwards only, so it doesn't cover the
 * words under its card.
 */
export const CALLOUTS = {
  playphone: {
    episodes: { x: 16, w: 380, from: 270, min: 200, max: 177, probe: 24, edge: 2, width: 0.92 },
    episode_player: { x: 0, w: 412, y: 32, h: 232, width: 0.94, isRaised: true },
    listening: { x: 16, w: 380, from: 700, min: 50, probe: 60, edge: 2, width: 0.92 },
    plan: { x: 16, w: 380, from: 300, min: 150, probe: 24, edge: 2, width: 0.92 },
    study: { x: 16, w: 380, from: 240, min: 120, probe: 24, edge: 2, width: 0.92 },
    books: { x: 16, w: 380, from: 200, min: 120, probe: 24, edge: 2, width: 0.92 },
  },
  iphone65: iphoneCallouts(428, 47),
  iphone67: iphoneCallouts(430, 59),
};

/**
 * Every device the art is drawn for: its canvas, the capture slot it draws, how wide that capture is in points (dp on
 * Android), which sizes the status bar drawn over it, and the status bar's kind. The iPad 11" draws the 13" capture on
 * its own canvas, as the App Store asks for one image per display size. Tablets lie down, as their shelf shows them. The Mac's window, 1440 points wide, has no
 * status bar: its title bar is the window's own.
 */
export const DEVICES = {
  iphone_6_5: { store: "apple", width: 1284, height: 2778, slot: "iphone65", points: 428, status: "iphone", ...PHONE },
  iphone_6_7: { store: "apple", width: 1290, height: 2796, slot: "iphone67", points: 430, status: "iphone", ...PHONE },
  iphone_duo: {
    store: "apple", width: 1398, height: 2034, slot: "iphoneduo", points: 466, status: "none", ...DUO,
    open: { store: "apple", width: 2853, height: 2007, slot: "iphoneduoopen", points: 951, status: "none", ...DUO_OPEN },
  },
  ipad_13: { store: "apple", width: 2732, height: 2048, slot: "ipad13", points: 1366, status: "ipad", ...TABLET },
  ipad_11: { store: "apple", width: 2388, height: 1668, slot: "ipad13", points: 1366, status: "ipad", ...TABLET },
  mac: { store: "mac", width: 2880, height: 1800, slot: "mac", points: 1440, status: "none", ...MAC },
  play_phone: { store: "play", width: 1242, height: 2484, slot: "playphone", points: 412, status: "android", ...PHONE },
  play_tablet_7: { store: "play", width: 2560, height: 1440, slot: "playtablet7", points: 960, status: "android", ...TABLET },
  play_tablet_10: { store: "play", width: 2560, height: 1440, slot: "playtablet10", points: 1280, status: "android", ...TABLET },
};

// What the iPhone Duo shows open: its one shelf takes each screen from either display, and these have two panes to show.
const OPEN_SCREENS = ["plan", "episodes", "reader", "episode_player"];

/**
 * The devices whose captures go to the listing with nothing around them, so no canvas is drawn for them here: how large the
 * capture is and its shelf in order. draw-watch.mjs makes the Apple Watch's.
 */
export const BARE_DEVICES = {
  apple_watch: { width: 416, height: 496, slot: "watch", shelf: ["today", "reader", "listening", "day_complete", "episodes", "episode_player"] },
};

/** The canvas of one screen on a device: the device's own, but for the screens the iPhone Duo shows open. */
export function specOf(device, screen) {
  const { open, ...spec } = DEVICES[device] ?? BARE_DEVICES[device];
  return open && OPEN_SCREENS.includes(screen) ? { ...spec, ...open } : spec;
}

export const APP_STORE_DEVICES = Object.keys(DEVICES).filter((device) => DEVICES[device].store === "apple");

/**
 * Whether the App Store build has the Apple Watch app in it (docs/release-process.md, "Apple Watch"). Until it does, the
 * watch's screenshots stay out of the set: they are neither staged, nor asked of a set, nor looked for on App Store
 * Connect. Turn it on in the pull request that puts the watch app in the build. The Fastfile reads this line as it is
 * written, to add the watch's paragraph to the iPhone's description (docs/store-listing-metadata.md).
 */
export const SHIPS_APPLE_WATCH = false;

/** The devices the App Store version has a shelf for: the ones the art is drawn for, and the watch once it ships. */
export const appStoreShelves = (shipsAppleWatch = SHIPS_APPLE_WATCH) =>
  shipsAppleWatch ? [...APP_STORE_DEVICES, "apple_watch"] : APP_STORE_DEVICES;
export const PLAY_DEVICES = Object.keys(DEVICES).filter((device) => DEVICES[device].store === "play");
export const MAC_DEVICES = Object.keys(DEVICES).filter((device) => DEVICES[device].store === "mac");

/** The name of a shelf's image at a place, counted from zero: both stores sort a shelf by file name. */
export function numbered(index, screen) {
  return `${String(index + 1).padStart(2, "0")}_${screen}`;
}

/**
 * The images a device's shelf shows in a language, in order: the stores sort a shelf by file name, so `name` starts with
 * the image's place. The plan is what the app is, the episodes what no other Bible app has, and most people see only
 * the first two or three. Google Play takes the first eight.
 */
export function storyOf(device, tag) {
  const isNarrated = !UNNARRATED.includes(tag);
  if (BARE_DEVICES[device]) {
    return BARE_DEVICES[device].shelf
      .filter((screen) => screen !== "listening" || isNarrated)
      .map((screen, index) => ({ screen, name: numbered(index, screen) }));
  }
  const shelf = [
    "plan", "episodes", "reader", "study", "episode_player", "chat", isNarrated ? "listening" : "annotations", "books",
    isNarrated ? "annotations" : "day", "plan_light",
  ];
  return shelf
    .slice(0, DEVICES[device].store === "play" ? PLAY_SHELF : shelf.length)
    .map((screen, index) => ({ screen, name: numbered(index, screen), ...SCREENS[screen] }));
}

/**
 * Where SCREENS and screens.tsv, which lists the screens the Apple apps are captured for, disagree: a file name only one
 * of them has, or another module or theme for it. Each would draw a screen from the wrong capture, in the wrong colors,
 * or not at all.
 */
export function disagreementsWith(screens) {
  const entries = Object.values(SCREENS);
  const captured = new Set(screens.map((screen) => screen.fileName));
  return [
    ...screens.flatMap(({ fileName, module, theme }) => {
      const entry = entries.find((candidate) => candidate.file === fileName);
      if (!entry) return [`screens.tsv captures ${fileName}, which SCREENS hasn't`];
      return [
        ...(entry.module === module ? [] : [`screens.tsv files ${fileName} under ${module}, SCREENS under ${entry.module}`]),
        ...(entry.theme === theme ? [] : [`screens.tsv captures ${fileName} ${theme}, SCREENS draws it ${entry.theme}`]),
      ];
    }),
    ...entries.filter((entry) => !captured.has(entry.file)).map((entry) => `screens.tsv doesn't capture ${entry.file}`),
  ];
}

/**
 * The capture a device draws for a screen, or null when there is none: Google Play's from Robolectric, filed by slot,
 * the App Store's from the iOS or the Mac app, filed by module and slot.
 */
export function captureOf(device, entry, tag, roots = { SWIFTUI_CAPTURES, PLAY_CAPTURES }) {
  const { store, slot } = specOf(device, entry.screen);
  const candidate = store === "play"
    ? { source: "Robolectric", file: join(roots.PLAY_CAPTURES, slot, tag, `${entry.file}.png`) }
    : { source: "SwiftUI", file: join(roots.SWIFTUI_CAPTURES, entry.module, slot, tag, `${entry.file}.png`) };
  return existsSync(candidate.file) ? candidate : null;
}

/**
 * Whether a device has captures to draw from: its slot's folder, which capture-ios.sh, capture-mac.sh and Robolectric
 * each write whole. The Apple apps' are filed under the screens' modules.
 */
export function hasCaptures(device, roots = { SWIFTUI_CAPTURES, PLAY_CAPTURES }) {
  const { store, slot } = DEVICES[device];
  if (store === "play") return existsSync(join(roots.PLAY_CAPTURES, slot));
  const modules = [...new Set(Object.values(SCREENS).map((entry) => entry.module))];
  return modules.some((module) => existsSync(join(roots.SWIFTUI_CAPTURES, module, slot)));
}

/**
 * The devices a run draws: those of ART_DEVICES, or of one store with ART_STORE=app-store, mac or play, or else every
 * device with captures to draw from.
 */
export function devicesOf(environment, isCaptured = () => true) {
  const stores = { "app-store": APP_STORE_DEVICES, mac: MAC_DEVICES, play: PLAY_DEVICES };
  if (environment.ART_STORE && !stores[environment.ART_STORE]) {
    throw new Error(`ART_STORE is app-store, mac or play, not ${environment.ART_STORE}`);
  }
  const all = stores[environment.ART_STORE] ?? Object.keys(DEVICES);
  if (environment.ART_DEVICES) return narrowed(all, environment.ART_DEVICES, "ART_DEVICES");
  return environment.ART_STORE ? all : all.filter((device) => isCaptured(device));
}

/** Where the device and its screen sit on the canvas, in pixels, for a capture of `captureWidth` by `captureHeight`. */
export function layoutOf(spec, captureWidth, captureHeight) {
  const bezel = Math.round(spec.bezel * spec.width);
  const deviceWidth = Math.round(spec.deviceWidth * spec.width);
  const screenWidth = deviceWidth - 2 * bezel;
  const radius = Math.round(spec.radius * deviceWidth);
  return {
    left: Math.round((spec.width - deviceWidth) / 2),
    top: Math.round(spec.deviceTop * spec.width),
    deviceWidth,
    deviceHeight: Math.round((screenWidth * captureHeight) / captureWidth) + 2 * bezel,
    bezel,
    radius,
    screenRadius: Math.max(0, radius - bezel),
    // One point (or dp) of the capture, in canvas pixels.
    point: screenWidth / spec.points,
  };
}

/** The rows of the card a callout names, in points, or null when the capture has none. */
export function findCard({ width, height, pixels }, callout, points) {
  if (callout.y !== undefined) return { y: callout.y, h: callout.h };
  const ratio = width / points;
  const differs = (y) => {
    const at = (x) => (y * width + Math.round(x * ratio)) * 4;
    const [probe, edge] = [at(callout.probe), at(callout.edge)];
    return [0, 1, 2].reduce((sum, channel) => sum + Math.abs(pixels[probe + channel] - pixels[edge + channel]), 0) > 12;
  };
  // Why: a row's divider or a letter crossing the probe's column isn't the card's end.
  const gap = Math.round(3 * ratio);
  for (let y = Math.round(callout.from * ratio); y < height; y++) {
    if (!differs(y)) continue;
    let end = y;
    for (let next = y; next < height && next - end <= gap; next++) if (differs(next)) end = next;
    if (end - y >= callout.min * ratio) return { y: y / ratio, h: Math.min((end - y + 1) / ratio, callout.max ?? Infinity) };
    y = end;
  }
  return null;
}

/** Where a callout's enlarged card sits on the canvas, over its own place on the screen, and how large it is drawn. */
export function calloutBoxOf(spec, layout, callout, card) {
  const width = Math.round(callout.width * spec.width);
  const scale = width / callout.w;
  const height = Math.round(card.h * scale);
  const margin = Math.round(0.03 * spec.width);
  const centerX = layout.left + layout.bezel + (callout.x + callout.w / 2) * layout.point;
  const screenTop = layout.top + layout.bezel;
  const top = callout.isRaised
    ? screenTop + (card.y + card.h) * layout.point - height
    : screenTop + (card.y + card.h / 2) * layout.point - height / 2;
  return {
    left: Math.max(margin, Math.min(spec.width - width - margin, Math.round(centerX - width / 2))),
    top: Math.min(spec.height - height - margin, Math.round(top)),
    width,
    height,
    scale,
  };
}

export const escapeHtml = (text) =>
  text.replace(/[&<>"]/g, (character) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[character]);

const SIGNAL = `<svg viewBox="0 0 18 12"><rect x="0" y="8" width="3" height="4" rx="1"/><rect x="5" y="5.5" width="3" height="6.5" rx="1"/><rect x="10" y="3" width="3" height="9" rx="1"/><rect x="15" y="0" width="3" height="12" rx="1"/></svg>`;
const WIFI = `<svg viewBox="0 0 16 12"><path d="M8 2.6c2.4 0 4.6.9 6.3 2.5l1.3-1.4A11 11 0 0 0 8 .6 11 11 0 0 0 .4 3.7l1.3 1.4A9 9 0 0 1 8 2.6Zm0 3.8c1.4 0 2.6.5 3.6 1.4l1.4-1.4A7 7 0 0 0 8 4.4a7 7 0 0 0-5 2l1.4 1.4c1-.9 2.2-1.4 3.6-1.4Zm0 3.7a2 2 0 0 0-1.3.5L8 12l1.3-1.4a2 2 0 0 0-1.3-.5Z"/></svg>`;
const BATTERY = `<svg viewBox="0 0 27 13"><rect x=".5" y=".5" width="23" height="12" rx="3.5" fill="none" stroke="currentColor" opacity=".4"/><rect x="2" y="2" width="20" height="9" rx="2"/><path d="M25 4.5v4c.8-.3 1.3-1.1 1.3-2s-.5-1.7-1.3-2Z" opacity=".4"/></svg>`;
const ANDROID_WIFI = `<svg viewBox="0 0 24 24"><path d="M12 21 0 7.5C3.2 4.7 7.4 3 12 3s8.8 1.7 12 4.5Z"/></svg>`;
const ANDROID_SIGNAL = `<svg viewBox="0 0 24 24"><path d="M2 22 22 2v20Z"/></svg>`;
const ANDROID_BATTERY = `<svg viewBox="0 0 24 24"><path d="M16 4h-2V2h-4v2H8a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1V5a1 1 0 0 0-1-1Z"/></svg>`;

/**
 * The status bar drawn over the strip the capture leaves empty on top: Apple's 9:41 on an iPhone (with its Dynamic
 * Island) and an iPad, Android's 12:00 on Google Play's devices, light on a dark screen and dark on a light one.
 */
export function statusBarOf(spec, layout, theme) {
  if (spec.status === "none") return "";
  const color = theme === "light" ? "#000" : "#fff";
  const p = (points) => `${(points * layout.point).toFixed(1)}px`;
  if (spec.status === "iphone") {
    return `<div class="status" style="height:${p(54)};color:${color};font:600 ${p(17)}/1 var(--ios)"><span style="position:absolute;left:0;width:${p(150)};top:${p(17)};text-align:center">9:41</span><div class="island" style="left:50%;top:${p(11)};width:${p(125)};height:${p(37)};margin-left:${p(-62.5)}"></div><span class="icons" style="right:${p(30)};top:${p(19)};gap:${p(6)};height:${p(12)}"><i style="width:${p(18)}">${SIGNAL}</i><i style="width:${p(16)}">${WIFI}</i><i style="width:${p(27)}">${BATTERY}</i></span></div>`;
  }
  if (spec.status === "ipad") {
    return `<div class="status" style="height:${p(24)};color:${color};font:600 ${p(14)}/1 var(--ios)"><span style="position:absolute;left:${p(22)};top:${p(5)}">9:41</span><span class="icons" style="right:${p(22)};top:${p(6)};gap:${p(6)};height:${p(11)}"><i style="width:${p(16)}">${WIFI}</i><i style="width:${p(25)}">${BATTERY}</i></span></div>`;
  }
  return `<div class="status" style="height:${p(32)};color:${color};font:500 ${p(14)}/1 var(--android)"><span style="position:absolute;left:${p(22)};top:${p(9)}">12:00</span><span class="icons" style="right:${p(18)};top:${p(9)};gap:${p(4)};height:${p(14)}"><i style="width:${p(14)}">${ANDROID_WIFI}</i><i style="width:${p(14)}">${ANDROID_SIGNAL}</i><i style="width:${p(14)}">${ANDROID_BATTERY}</i></span></div>`;
}

export const CSS = `
:root{--ios:-apple-system,BlinkMacSystemFont,"SF Pro Text","Helvetica Neue",Inter,Roboto,Arial,sans-serif;--android:Roboto,"Google Sans",Inter,"Helvetica Neue",Arial,sans-serif}
*{box-sizing:border-box;margin:0}html,body{overflow:hidden;background:${COLORS[0]}}
body{position:relative;color:#fff;font-family:-apple-system,BlinkMacSystemFont,"SF Pro Display","Helvetica Neue",Inter,Roboto,"Noto Sans",Arial,sans-serif;-webkit-font-smoothing:antialiased}
h1{position:absolute;font-weight:800;letter-spacing:-.03em;line-height:1.08}h1 span{display:block;width:max-content;white-space:nowrap}
.stage{position:absolute;top:0}.path{position:absolute;left:0;top:0}
.pro{position:absolute;padding:.28em .8em;border-radius:99em;background:#fff;color:#2F4BC9;font-weight:800;line-height:1.25}
.callout{position:absolute;overflow:hidden;box-shadow:0 50px 100px rgba(6,12,48,.6),0 0 0 4px rgba(255,255,255,.24)}.callout img{position:absolute}
.device{position:absolute;background:linear-gradient(145deg,#4b5468,#151a27 35%,#0b0e16 70%,#3d4659);box-shadow:0 70px 140px rgba(6,12,48,.55),0 18px 44px rgba(0,0,0,.35),inset 0 0 0 2px rgba(255,255,255,.12)}
.screen{position:relative;width:100%;height:100%;overflow:hidden;background:#000}
.screen>img{display:block;width:100%;height:100%}
.window{background:none;box-shadow:none}.window .screen{overflow:visible;background:none}.window .screen>img{filter:drop-shadow(0 40px 70px rgba(0,0,0,.5)) drop-shadow(0 10px 24px rgba(0,0,0,.35))}
.status{position:absolute;left:0;right:0;top:0}
.island{position:absolute;border-radius:999px;background:#000}
.icons{position:absolute;display:flex;align-items:center}.icons i{display:block;height:100%}.icons svg{display:block;width:100%;height:100%;fill:currentColor}`;

// The line of the plan through the whole shelf, behind the devices: a dashed curve over a lighter ground, with a day
// ticked off beside each device. Each image shows its slice of it, so the line runs on into the next. Only the
// slice is laid out: a whole iPad shelf is 27,000 pixels wide, which Chrome doesn't always survive.
function pathOf(spec, index, count) {
  const [W, H, y] = [spec.width, spec.height, spec.path * spec.width];
  const swing = 0.05 * W;
  let curve = `M0,${y}`;
  for (let at = 0; at < count; at++) {
    const bend = at % 2 ? swing : -swing;
    curve += ` C${(at + 1 / 3) * W},${y + bend} ${(at + 2 / 3) * W},${y + bend} ${(at + 1) * W},${y}`;
  }
  const radius = 0.026 * (spec.wide ? 0.6 * W : W);
  const days = Array.from({ length: count }, (_, at) => {
    const t = (1 - spec.deviceWidth) / 4;
    const x = (at + t) * W;
    const dayY = y + 3 * t * (1 - t) * (at % 2 ? swing : -swing);
    return `<g transform="translate(${x},${dayY}) scale(${radius / 12})"><circle r="12" fill="#fff"/><path d="M-5,0.5 L-1.5,4 L5.5,-3.5" fill="none" stroke="#2F4BC9" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></g>`;
  }).join("");
  const dash = 0.02 * (spec.wide ? 0.5 * W : W);
  return `<svg class="path" width="${W}" height="${H}" viewBox="${index * W} 0 ${W} ${H}"><path d="${curve} L${count * W},${H} L0,${H} Z" fill="rgba(255,255,255,.1)"/><path d="${curve}" fill="none" stroke="rgba(255,255,255,.6)" stroke-width="${dash / 4}" stroke-dasharray="${dash} ${dash}" stroke-linecap="round"/>${days}</svg>`;
}

function calloutOf(spec, layout, capture, callout, card) {
  if (!callout || !card) return "";
  const box = calloutBoxOf(spec, layout, callout, card);
  return `<div class="callout" style="left:${box.left}px;top:${box.top}px;width:${box.width}px;height:${box.height}px;border-radius:${Math.round(20 * box.scale)}px;"><img src="${pathToFileURL(capture).href}" alt="" style="width:${Math.round(spec.points * box.scale)}px;left:${-Math.round(callout.x * box.scale)}px;top:${-Math.round(card.y * box.scale)}px"></div>`;
}

// Above a phone's title, and in the corner of a wide canvas, whose title leaves no room over it.
function proBadgeOf(spec) {
  const W = spec.width;
  const side = Math.round(spec.titleLeft * W);
  const size = Math.round((spec.wide ? 0.019 : 0.037) * W);
  const top = Math.round((spec.wide ? spec.titleTop + 0.013 : 0.052) * W);
  return `<div class="pro" style="${spec.wide ? "right" : "left"}:${side}px;top:${top}px;font-size:${size}px">Pro</div>`;
}

/** The page of one image: its slice of the shelf (`index` of `count`), the title, the device and its callout. */
export function pageOf({ spec, layout, capture, words, theme, isPro, tag, index, count, callout, card }) {
  const W = spec.width;
  const stops = Array.from({ length: count }, (_, at) => `${COLORS[at]} ${((100 * (at + 0.5)) / count).toFixed(2)}%`).join(",");
  const lines = spec.wide ? [words.title.join(" ")] : words.title;
  const left = Math.round(spec.titleLeft * W);
  return `<!doctype html><html lang="${tag}"><head><meta charset="utf-8"><style>${CSS}html,body{width:${W}px;height:${spec.height}px}</style></head><body>
<div class="stage" style="width:${W}px;height:${spec.height}px;background:linear-gradient(90deg,${stops}) ${-index * W}px 0/${count * W}px 100%">${pathOf(spec, index, count)}</div>
<h1 data-width="${W - 2 * left}" style="left:${left}px;top:${Math.round(spec.titleTop * W)}px;font-size:${Math.round(spec.title * W)}px">${lines.map((line) => `<span>${escapeHtml(line)}</span>`).join("")}</h1>
${isPro ? proBadgeOf(spec) : ""}${deviceOf(spec, layout, capture, theme)}
${calloutOf(spec, layout, capture, callout, card)}</body></html>`;
}

/**
 * A device showing a capture under its status bar, at `layout`'s place unless `left` and `top` move it, turned by `tilt`
 * degrees, with `badge` drawn over it.
 */
export function deviceOf(spec, layout, capture, theme, { left = layout.left, top = layout.top, tilt = 0, badge = "" } = {}) {
  const transform = tilt ? `;transform:rotate(${tilt}deg)` : "";
  return `<div class="device${spec.window ? " window" : ""}" style="left:${left}px;top:${top}px;width:${layout.deviceWidth}px;height:${layout.deviceHeight}px;padding:${layout.bezel}px;border-radius:${layout.radius}px${transform}"><div class="screen" style="border-radius:${layout.screenRadius}px"><img src="${pathToFileURL(capture).href}" alt="">${statusBarOf(spec, layout, theme)}</div>${badge}</div>`;
}

// Shrinks the title until its longest line fits, then says when it still doesn't.
const FIT = `(() => {
  const title = document.querySelector('h1');
  const fits = () => [...title.children].every((line) => line.offsetWidth <= Number(title.dataset.width));
  const full = parseFloat(getComputedStyle(title).fontSize);
  for (let scale = 1; !fits() && scale > 0.6; scale -= 0.02) title.style.fontSize = full * scale + 'px';
  return fits() ? null : title.textContent;
})()`;

async function main() {
  const copy = parseCopy(readFileSync(join(HERE, "copy.tsv"), "utf8"));
  const tags = narrowed(readLocales().map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const devices = devicesOf(process.env, hasCaptures);
  const screens = readTable(join(TABLES, "screens.tsv"));
  const disagreements = disagreementsWith(screens);
  if (disagreements.length) throw new Error(`SCREENS and screens.tsv disagree:\n  ${disagreements.join("\n  ")}`);
  // Everything is checked before anything is drawn: a missing word or capture would stop the run halfway.
  const plan = [];
  const missing = [];
  for (const device of devices) {
    for (const tag of tags) {
      const story = storyOf(device, tag);
      for (const [index, entry] of story.entries()) {
        const words = copy.get(tag)?.get(entry.screen);
        if (!words) missing.push(`copy.tsv has no ${tag} ${entry.screen}`);
        const spec = specOf(device, entry.screen);
        const capture = captureOf(device, entry, tag);
        if (!capture) missing.push(`no capture of ${entry.file} for ${device} (${spec.slot}) in ${tag}`);
        const callout = CALLOUTS[spec.slot]?.[entry.screen];
        const card = callout && capture ? findCard(readPixels(readFileSync(capture.file)), callout, spec.points) : null;
        if (callout && capture && !card) {
          missing.push(`no card for the callout in ${capture.file}: measure CALLOUTS.${spec.slot}.${entry.screen} again`);
        }
        plan.push({ device, tag, entry, words, capture, index, count: story.length, spec, callout, card });
      }
    }
  }
  if (missing.length) {
    throw new Error(`Nothing drawn:\n  ${missing.join("\n  ")}\nCapture first: docs/store-listing-screenshots.md`);
  }
  await rm(PAGES, { recursive: true, force: true });
  await mkdir(PAGES, { recursive: true });
  for (const device of devices) {
    for (const tag of tags) await rm(join(OUTPUT, device, tag), { recursive: true, force: true });
  }
  const chrome = await launchChrome();
  try {
    for (const { device, tag, entry, words, capture, index, count, spec, callout, card } of plan) {
      const { width, height } = describePng(await readFile(capture.file));
      const layout = layoutOf(spec, width, height);
      const page = join(PAGES, `${device}-${tag}-${entry.name}.html`);
      await writeFile(page, pageOf({ spec, layout, capture: capture.file, words, theme: entry.theme, isPro: entry.pro, tag, index, count, callout, card }));
      await chrome.setViewport(spec.width, spec.height, 1);
      const url = pathToFileURL(page).href;
      await chrome.open(url);
      // Why: Page.navigate answers before the new document replaces the last one, which is just as complete.
      await chrome.waitFor(`location.href === ${JSON.stringify(url)} && document.readyState === 'complete' && document.fonts.status === 'loaded' && [...document.images].every((image) => image.complete && image.naturalWidth > 0)`);
      const overflowing = await chrome.evaluate(FIT);
      const folder = join(OUTPUT, device, tag);
      await mkdir(folder, { recursive: true });
      const file = join(folder, `${entry.name}.png`);
      if (overflowing) console.warn(`${file}: the title is still too long for its place: ${overflowing}`);
      const flat = stackedWithoutAlpha(await chrome.screenshotStrips(spec.width, spec.height));
      const size = describePng(flat);
      if (size.width !== spec.width || size.height !== spec.height) {
        throw new Error(`${file} came out ${size.width}x${size.height}, not ${spec.width}x${spec.height}`);
      }
      await writeFile(file, flat);
      console.log(`Drew ${device} ${tag} ${entry.name} from the ${capture.source} capture`);
    }
  } finally {
    await chrome.close();
    await rm(PAGES, { recursive: true, force: true });
  }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) await main();

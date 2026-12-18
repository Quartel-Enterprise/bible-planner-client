// Draws the images the stores show outside the screenshots' shelf (docs/store-listing-screenshots.md): the App Store's
// header and search result, and Google Play's feature graphic, in every listing language, from the captures compose.mjs
// draws too.
//
//   node scripts/store-screenshots/listing-art/search-art.mjs
//   ART_STORE=play node scripts/store-screenshots/listing-art/search-art.mjs        # the feature graphic alone
//   ART_LOCALES=pt-BR node scripts/store-screenshots/listing-art/search-art.mjs
import { existsSync, readFileSync } from "node:fs";
import { mkdir, rm, writeFile } from "node:fs/promises";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { launchChrome } from "../chrome.mjs";
import { describePng, stackedWithoutAlpha } from "../png.mjs";
import { narrowed, parseTable, readLocales, ROOT, TABLES } from "../tables.mjs";
import { captureOf, CSS, DEVICES, escapeHtml, layoutOf, SCREENS, statusBarOf } from "./compose.mjs";

const HERE = import.meta.dirname;
const PAGES = join(ROOT, "build/outputs/search-art-pages", String(process.pid));
export const SEARCH_OUTPUT = join(ROOT, "store_listings/search-art");
const ICON = join(ROOT, "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/bible_planner_logo.png");

// The plan's first days in the books order, each with the scene of scripts/store-screenshots/episodes its chapters tell.
const DAYS = [
  { chapters: "1-3", picture: "episode_1" },
  { chapters: "4-6", picture: "episode_2" },
  { chapters: "7-9", picture: "episode_3" },
  { chapters: "10-13", picture: "episode_4" },
  { chapters: "14-17", picture: "episode_5" },
];

/**
 * The images: their canvas, the part of it every size the store crops it to keeps (`safe`, Apple's art safe area; on
 * Google Play, what is off the edges), the part the words keep off (`covered`, where Google Play puts the video's play
 * button), the phones with their left, top, width and tilt, and how many day cards. Apple's sizes are its creative assets
 * specifications.
 */
export const ASSETS = {
  header: {
    device: "iphone_6_7", width: 3840, height: 1646, safe: { x: 1097, y: 493, width: 1646, height: 661 }, days: 5,
    words: { left: 1097, top: 507, width: 1646, size: 98, isCentered: true }, card: 296, gap: 34,
    phones: [["books", -110, 250, 640, -9], ["reader", 420, 120, 640, -5], ["episode_player", 2780, 120, 640, 5], ["study", 3310, 250, 640, 9]],
  },
  "search-results": {
    device: "iphone_6_7", width: 3840, height: 2560, safe: { x: 836, y: 765, width: 2168, height: 1030 }, days: 3,
    words: { left: 870, top: 840, width: 1080, size: 150 }, card: 338, gap: 30,
    phones: [["books", 60, 760, 560, -8], ["study", 3090, 640, 560, 9], ["reader", 2510, 778, 476, 0], ["plan", 2010, 778, 476, 0]],
  },
  "feature-graphic": {
    device: "play_phone", width: 1024, height: 500, safe: { x: 40, y: 30, width: 944, height: 440 }, days: 0,
    covered: { x: 462, y: 200, width: 100, height: 100 },
    words: { left: 56, top: 184, width: 396, size: 50 }, card: 0, gap: 0,
    phones: [["plan", 620, 62, 190, -7], ["episodes", 800, 104, 190, 6]],
  },
};

/** The images of one store (ART_STORE, as compose.mjs reads it), or every one. */
export function assetsOf(store) {
  const stores = { "app-store": ["header", "search-results"], play: ["feature-graphic"] };
  if (store && !stores[store]) throw new Error(`ART_STORE is app-store or play, not ${store}`);
  return store ? stores[store] : Object.keys(ASSETS);
}

export function parseSearchCopy(text) {
  return new Map(
    parseTable(text, "search-copy.tsv").map(({ tag, name, header, search, feature, day, book, chips }) => [
      tag,
      {
        name, day, book, chips: chips.split("|"),
        titles: { header: header.split("|"), "search-results": search.split("|"), "feature-graphic": feature.split("|") },
      },
    ]),
  );
}

function phoneOf(asset, tag, [screen, left, top, width, tilt]) {
  const entry = { screen, ...SCREENS[screen] };
  const capture = captureOf(asset.device, entry, tag);
  if (!capture) throw new Error(`No capture of ${entry.file} for ${asset.device} in ${tag}`);
  const { width: captureWidth, height: captureHeight } = describePng(readFileSync(capture.file));
  const spec = { ...DEVICES[asset.device], width, deviceWidth: 1, bezel: 0.026, deviceTop: 0 };
  const layout = layoutOf(spec, captureWidth, captureHeight);
  const badge = entry.pro ? `<div class="pro" style="left:50%;top:0;transform:translate(-50%,-50%);font-size:${Math.round(width * 0.12)}px">Pro</div>` : "";
  return `<div class="device" style="left:${left}px;top:${top}px;width:${width}px;height:${layout.deviceHeight}px;padding:${layout.bezel}px;border-radius:${layout.radius}px;transform:rotate(${tilt}deg)"><div class="screen" style="border-radius:${layout.screenRadius}px"><img src="${pathToFileURL(capture.file).href}" alt="">${statusBarOf(spec, layout, entry.theme)}</div>${badge}</div>`;
}

const cardOf = (asset, copy, { chapters, picture }, index) =>
  `<div class="card" style="width:${asset.card}px"><img src="${pathToFileURL(join(TABLES, "episodes", `${picture}.webp`)).href}" alt=""><b>${escapeHtml(`${copy.day} ${index + 1}`)}</b><span>${escapeHtml(`${copy.book} ${chapters}`)}</span><i><svg viewBox="-12 -12 24 24"><circle r="12" fill="#2F4BC9"/><path d="M-5,.5 L-1.5,4 L5.5,-3.5" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg></i></div>`;

/** The page of one image in one language. */
export function searchPageOf(name, tag, copy) {
  const asset = ASSETS[name];
  const { words } = asset;
  const isFeature = name === "feature-graphic";
  const brand = isFeature
    ? `<div class="brand"><img src="${pathToFileURL(ICON).href}" alt=""><b data-safe>${escapeHtml(copy.name)}</b></div><div class="chips">${copy.chips.map((chip) => `<span data-safe>${escapeHtml(chip)}</span>`).join("")}</div>`
    : "";
  const cards = asset.days
    ? `<div class="cards" style="gap:${asset.gap}px">${DAYS.slice(0, asset.days).map((day, index) => cardOf(asset, copy, day, index)).join("")}</div>`
    : "";
  return `<!doctype html><html lang="${tag}"><head><meta charset="utf-8"><style>${CSS}
html,body{width:${asset.width}px;height:${asset.height}px}body{background:radial-gradient(ellipse 60% 75% at ${words.isCentered ? 50 : 38}% 50%,#2438A0 0%,#2F4BC9 48%,#3D5FEA 80%,#5B7BFF 100%)}
.words{position:absolute;left:${words.left}px;top:${words.top}px;width:${words.width}px;display:flex;flex-direction:column;gap:${Math.round(words.size * 0.42)}px;align-items:${words.isCentered ? "center" : "flex-start"}}
.words h1{position:static;font-size:${words.size}px}.cards{display:flex}
.card{position:relative;padding-bottom:${asset.card * 0.08}px;border-radius:${asset.card * 0.09}px;background:#fff;color:#141C3D;overflow:hidden;font-size:${asset.card * 0.115}px;line-height:1.25;box-shadow:0 26px 50px rgba(6,12,48,.45)}
.card img{display:block;width:100%;height:${asset.card * 0.78}px;object-fit:cover;object-position:72% 50%;margin-bottom:${asset.card * 0.06}px}.card b,.card span{display:block;padding:0 ${asset.card * 0.08}px;white-space:nowrap}.card b{font-size:1.35em;font-weight:800;letter-spacing:-.02em}.card span{color:#4A557F;font-weight:600}
.card i{position:absolute;right:${asset.card * 0.07}px;top:${asset.card * 0.07}px;width:${asset.card * 0.17}px;height:${asset.card * 0.17}px;border-radius:50%;box-shadow:0 0 0 ${asset.card * 0.018}px #fff}.card svg{display:block;width:100%;height:100%}
.brand{position:absolute;left:56px;top:62px;display:flex;align-items:center;gap:20px;font-size:42px;letter-spacing:-.02em}.brand img{width:76px;height:76px;border-radius:18px;box-shadow:0 10px 24px rgba(6,12,48,.4)}.brand b{font-weight:800;white-space:nowrap}
.chips{position:absolute;left:56px;top:362px;display:flex;gap:12px;font-size:21px}.chips span{padding:10px 20px;border-radius:99px;background:rgba(255,255,255,.16);box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.4);font-weight:700;white-space:nowrap}
</style></head><body>${asset.phones.map((phone) => phoneOf(asset, tag, phone)).join("")}
<div class="words"><h1>${copy.titles[name].map((line) => `<span data-safe>${escapeHtml(line)}</span>`).join("")}</h1>${cards}</div>${brand}</body></html>`;
}

// Shrinks the phrase, then the chips together, until they fit, then names what still leaves the safe area, is covered by
// the play button or runs under the phones.
const fitAndCheck = ({ safe, covered, words }) => `(() => {
  const shrink = (element, isTooWide) => {
    for (let size = parseFloat(getComputedStyle(element).fontSize); isTooWide() && size > 12; size -= 1) element.style.fontSize = size + 'px';
  };
  const title = document.querySelector('h1');
  shrink(title, () => [...title.children].some((line) => line.offsetWidth > ${words.width}));
  const chips = document.querySelector('.chips');
  const isRowTooWide = () => chips.offsetWidth > 540;
  if (chips) shrink(chips, isRowTooWide);
  const safe = ${JSON.stringify(safe)};
  const covered = ${JSON.stringify(covered ?? null)};
  return [...document.querySelectorAll('[data-safe], .card')].filter((element) => {
    const box = element.getBoundingClientRect();
    if (element.parentElement === chips && isRowTooWide()) return true;
    if (covered && box.left < covered.x + covered.width && box.right > covered.x && box.top < covered.y + covered.height && box.bottom > covered.y) return true;
    return box.left < safe.x - 1 || box.top < safe.y - 1 || box.right > safe.x + safe.width + 1 || box.bottom > safe.y + safe.height + 1;
  }).map((element) => element.textContent);
})()`;

async function main() {
  const copy = parseSearchCopy(readFileSync(join(HERE, "search-copy.tsv"), "utf8"));
  const tags = narrowed(readLocales().map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const missing = tags.filter((tag) => !copy.has(tag));
  if (missing.length) throw new Error(`search-copy.tsv has no ${missing.join(", ")}`);
  if (!existsSync(ICON)) throw new Error(`No app icon at ${ICON}`);
  const names = assetsOf(process.env.ART_STORE);
  // Why: every page is made before anything is drawn, so a missing capture leaves the last images as they were.
  const pages = tags.flatMap((tag) => names.map((name) => ({ tag, name, html: searchPageOf(name, tag, copy.get(tag)) })));
  await mkdir(PAGES, { recursive: true });
  const chrome = await launchChrome();
  try {
    for (const { tag, name, html } of pages) {
      const asset = ASSETS[name];
      const page = join(PAGES, `${tag}-${name}.html`);
      await writeFile(page, html);
      await chrome.setViewport(asset.width, asset.height, 1);
      const url = pathToFileURL(page).href;
      await chrome.open(url);
      await chrome.waitFor(`location.href === ${JSON.stringify(url)} && document.readyState === 'complete' && document.fonts.status === 'loaded' && [...document.images].every((image) => image.complete && image.naturalWidth > 0)`);
      const outside = await chrome.evaluate(fitAndCheck(asset));
      if (outside.length) throw new Error(`${tag} ${name}: ${outside.join(", ")} left the safe area or sit under the play button or the phones`);
      await mkdir(join(SEARCH_OUTPUT, tag), { recursive: true });
      await writeFile(join(SEARCH_OUTPUT, tag, `${name}.png`), stackedWithoutAlpha(await chrome.screenshotStrips(asset.width, asset.height)));
      console.log(`Drew ${tag} ${name}`);
    }
  } finally {
    await chrome.close();
    await rm(PAGES, { recursive: true, force: true });
  }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) await main();

// Stages Google Play's listing art (store_listings/listing-art/play_*/<tag>/, compose.mjs draws it) where supply
// uploads from: fastlane/metadata/android/<Play locale>/images/<image type>/<file>.png, each image under the name
// compose.mjs gave it (Play sorts a shelf by file name), and the feature graphic (store_listings/search-art/<tag>/,
// search-art.mjs draws it) as images/featureGraphic.png. The Wear OS screenshots (images/wearScreenshots/) come straight
// from the captures (build/outputs/play-art-captures/wear/<tag>/), since Google Play takes a watch's screen with nothing
// around it. Each language goes to every Play locale of its row of locales.tsv.
//
//   node scripts/store-screenshots/listing-art/stage-play.mjs
//   ART_LOCALES=en-US node scripts/store-screenshots/listing-art/stage-play.mjs
//
// A language whose watch captures aren't all there, or that Google Play would refuse, is staged without them and says so,
// since the phone's go up on every release and the watch's may not go up at all (PLAY_HAS_WEAR_OS in the Fastfile).
// Everything else is checked before anything is replaced, and a locale's images/ folder is replaced whole, so a screen that
// was renamed or dropped can't stay on the listing. The listing's words beside it are versioned and left alone.
import { existsSync, readFileSync } from "node:fs";
import { basename, join } from "node:path";
import { pathToFileURL } from "node:url";
import { COLOR_RGB, COLOR_RGBA, describePng } from "../png.mjs";
import { narrowed, readLocales, ROOT } from "../tables.mjs";
import { numbered, OUTPUT, PLAY_CAPTURES, PLAY_DEVICES, UNNARRATED } from "./compose.mjs";
import { SEARCH_OUTPUT } from "./search-art.mjs";
import { planStaging, stage } from "./staging.mjs";

export const METADATA = join(ROOT, "fastlane/metadata/android");
export const IMAGE_TYPES = { play_phone: "phoneScreenshots", play_tablet_7: "sevenInchScreenshots", play_tablet_10: "tenInchScreenshots" };

// The watch's shelf in order, by the captures' file names (WearPlayArtScreen in :wearApp). Google Play takes eight.
const WEAR_SHELF = ["today", "reader", "listening", "day_complete", "episodes", "episode_list", "episode_player", "tile"];
const WEAR_MIN_SIZE = 384;
const MAX_SIZE = 3840;
const RGB_DEPTH = 8;

/** The watch's screens in a language: Spanish has no narrated version to listen to. */
export function wearShelfOf(tag) {
  return WEAR_SHELF.filter((screen) => screen !== "listening" || !UNNARRATED.includes(tag));
}

/** What Google Play would refuse in a watch's screenshot, or null: whole, square, large enough and 24-bit RGB. */
export function wearProblemOf(path) {
  let png;
  let header;
  try {
    png = readFileSync(path);
    header = describePng(png);
  } catch {
    return "is not a readable PNG";
  }
  // Why: a run that died while writing leaves a file cut short, whose header still reads: only its last chunk tells.
  if (png.toString("latin1", png.length - 8, png.length - 4) !== "IEND") return "is cut short";
  const { width, height, depth, colorType } = header;
  if (width !== height) return `is ${width}x${height}, not square`;
  if (width < WEAR_MIN_SIZE || width > MAX_SIZE) return `is ${width} px a side, not ${WEAR_MIN_SIZE} to ${MAX_SIZE}`;
  if (colorType === COLOR_RGB && depth === RGB_DEPTH) return null;
  return colorType === COLOR_RGBA ? "has an alpha channel" : `is color type ${colorType} at ${depth} bits, not 24-bit RGB`;
}

// The copies of a language's watch shelf, or none while one of its captures is missing or would be refused: `supply` leaves
// alone a kind of screenshot with no file, so Google Play keeps the ones it has.
function wearExtrasOf({ tag, captures, metadata, warn }) {
  const extras = wearShelfOf(tag).map((screen, index) => ({
    from: join(captures, "wear", tag, `${screen}.png`),
    targetOf: (playLocale) => join(metadata, playLocale, "images", "wearScreenshots", `${numbered(index, screen)}.png`),
    drawnBy: "frame-play.sh",
  }));
  const problems = extras.flatMap(({ from }) => {
    const problem = existsSync(from) ? wearProblemOf(from) : "is missing";
    return problem ? [`${basename(from)} ${problem}`] : [];
  });
  if (problems.length) warn(`Left the ${tag} watch screenshots out: ${problems.join(", ")}`);
  return problems.length ? [] : extras;
}

/** The screenshots, the watch's among them, and the feature graphic beside them, where `supply` reads each. */
export function planPlayStaging({
  locales, art = OUTPUT, search = SEARCH_OUTPUT, captures = PLAY_CAPTURES, metadata = METADATA, warn = console.warn,
}) {
  return planStaging({
    locales,
    devices: PLAY_DEVICES,
    art,
    storeLocalesOf: (locale) => locale.playLocales,
    targetOf: (playLocale, device, name) => join(metadata, playLocale, "images", IMAGE_TYPES[device], name),
    folderOf: (playLocale) => join(metadata, playLocale, "images"),
    extrasOf: ({ tag }) => [
      {
        from: join(search, tag, "feature-graphic.png"),
        targetOf: (playLocale) => join(metadata, playLocale, "images", "featureGraphic.png"),
        drawnBy: "search-art.mjs",
      },
      ...wearExtrasOf({ tag, captures, metadata, warn }),
    ],
  });
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const all = readLocales();
  const tags = narrowed(all.map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const staged = stage(planPlayStaging({ locales: all.filter((locale) => tags.includes(locale.tag)) }));
  console.log(`Staged ${staged} images into ${METADATA}`);
}

// Makes the Apple Watch's App Store screenshots from its captures (docs/store-listing-screenshots.md#apple-watch-captures):
// build/outputs/swiftui-screenshot-captures/watch/<tag>/<screen>.png, which capture-watch.sh takes, into
// store_listings/listing-art/apple_watch/<tag>/<file>.png, numbered in shelf order. Nothing is drawn around them. Only the
// alpha channel goes, since App Store Connect refuses one and the simulator photographs with it.
//
//   node scripts/store-screenshots/listing-art/draw-watch.mjs
//   ART_LOCALES=en-US node scripts/store-screenshots/listing-art/draw-watch.mjs
import { existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { describePng, stackedWithoutAlpha } from "../png.mjs";
import { narrowed, readLocales } from "../tables.mjs";
import { BARE_DEVICES, OUTPUT, storyOf, SWIFTUI_CAPTURES } from "./compose.mjs";

const DEVICE = "apple_watch";

/** Draws the shelf of each language and says how many images it wrote. Checks every capture before it replaces any image. */
export function drawWatch({ tags, captures = SWIFTUI_CAPTURES, art = OUTPUT }) {
  const { width, height, slot } = BARE_DEVICES[DEVICE];
  const images = tags.flatMap((tag) =>
    storyOf(DEVICE, tag).map(({ screen, name }) => ({ tag, name, from: join(captures, slot, tag, `${screen}.png`) })));
  const problems = [];
  for (const image of images) {
    if (!existsSync(image.from)) {
      problems.push(`${image.from} is missing: run capture-watch.sh`);
      continue;
    }
    const capture = readFileSync(image.from);
    const size = describePng(capture);
    if (size.width !== width || size.height !== height) {
      problems.push(`${image.from} is ${size.width}x${size.height}, not ${width}x${height}`);
      continue;
    }
    try {
      image.png = stackedWithoutAlpha([capture]);
    } catch (error) {
      problems.push(`${image.from}: ${error.message}`);
    }
  }
  if (problems.length) throw new Error(`Nothing drawn:\n  ${problems.join("\n  ")}`);
  for (const tag of tags) {
    rmSync(join(art, DEVICE, tag), { recursive: true, force: true });
    mkdirSync(join(art, DEVICE, tag), { recursive: true });
  }
  for (const { tag, name, png } of images) writeFileSync(join(art, DEVICE, tag, `${name}.png`), png);
  return images.length;
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const tags = narrowed(readLocales().map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  console.log(`Drew ${drawWatch({ tags })} Apple Watch screenshots into ${join(OUTPUT, DEVICE)}`);
}

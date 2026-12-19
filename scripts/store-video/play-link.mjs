// Puts the address of a locale's store video in its Google Play listings, fastlane/metadata/android/<locale>/video.txt,
// which the release's `android upload` lane sends with the rest of the listing's text (docs/store-video.md):
//
//   node scripts/store-video/play-link.mjs <locale> <YouTube address>
import { writeFileSync } from "node:fs";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { ROOT } from "../store-screenshots/tables.mjs";
import { playLocalesOf } from "./locales.mjs";

const HOSTS = ["youtube.com", "www.youtube.com", "m.youtube.com", "studio.youtube.com", "youtu.be"];
// The paths whose second part is a video's id; a channel's (/c/, /user/) can be 11 characters too.
const VIDEO_PATHS = ["shorts", "video", "embed", "live", "v"];

/** The watch address Play asks for, from any address YouTube shows for the video: its page, Short, share link or Studio page. */
export function watchAddressOf(address) {
  const url = URL.canParse(address) ? new URL(address) : null;
  if (!url || !HOSTS.includes(url.hostname)) throw new Error(`${address} is not a YouTube address`);
  const parts = url.pathname.split("/").filter(Boolean);
  const pathId = url.hostname === "youtu.be" ? parts[0] : VIDEO_PATHS.includes(parts[0]) ? parts[1] : undefined;
  const id = url.searchParams.get("v") ?? pathId;
  if (!/^[\w-]{11}$/.test(id ?? "")) throw new Error(`${address} names no video`);
  return `https://www.youtube.com/watch?v=${id}`;
}

function main([locale, address]) {
  if (!locale || !address) throw new Error("usage: play-link.mjs <locale> <YouTube address>");
  const watch = watchAddressOf(address);
  for (const playLocale of playLocalesOf(locale)) {
    const file = join(ROOT, "fastlane/metadata/android", playLocale, "video.txt");
    // No line break at the end: fastlane sends the file as it is, and the address has to be only that.
    writeFileSync(file, watch);
    console.log(`${file}: ${watch}`);
  }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) main(process.argv.slice(2));

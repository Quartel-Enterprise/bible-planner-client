// Says whether App Store Connect holds the shelves as they were staged. tidy_app_store_screenshots of fastlane/Fastfile
// reads every shelf of the editable version, sorts it, and asks here (docs/store-listing-screenshots.md):
//
//   node scripts/store-screenshots/listing-art/shelves.mjs <read.json>
//
// <read.json> is { platform: "ios" | "mac", locales: [], shelves: [{ locale, shelf, isWhole, screenshots: [{ fileName, state }] }] },
// with the version's locales and each shelf's screenshots in shelf order.
//
// Nothing here or in the lane removes a screenshot. App Store Connect can list one screenshot twice, under two ids, and
// deleting either deletes both, as Blitz Split found out: only sending the locale again puts such a shelf right.
import { appendFileSync, readFileSync } from "node:fs";
import { pathToFileURL } from "node:url";
import { readLocales } from "../tables.mjs";
import { PLATFORMS, shelfOf } from "./local-set.mjs";

const deviceOf = (shelf, devices, locales) =>
  devices.find((device) => {
    const files = shelfOf(device, shelf.locale, locales).map(({ file }) => file);
    return shelf.screenshots.some(({ fileName }) => files.includes(fileName));
  });

function problemsOf(shelf, expected) {
  if (!shelf.isWhole) return ["could not be read whole: run the tidy-up again"];
  const names = shelf.screenshots.map(({ fileName }) => fileName);
  const problems = expected.filter((file) => !names.includes(file)).map((file) => `lacks ${file}`);
  for (const name of new Set(names)) {
    const copies = names.filter((other) => other === name).length;
    if (!expected.includes(name)) problems.push(`holds ${name}, which wasn't staged`);
    if (copies > 1) problems.push(`lists ${name} ${copies} times`);
  }
  for (const { fileName, state } of shelf.screenshots) {
    if (state === "UPLOAD_COMPLETE") problems.push(`is still processing ${fileName}: run the tidy-up again in a few minutes`);
    else if (state !== "COMPLETE") problems.push(`never got the whole of ${fileName} (${state})`);
  }
  if (!problems.length && names.join() !== expected.join()) problems.push("is out of order: run the tidy-up again");
  return problems;
}

/** Every shelf that isn't as staged, one line per problem, the ones a locale lacks included. */
export function check({ platform, locales, shelves }) {
  const { devices } = PLATFORMS[platform];
  const table = readLocales();
  const problems = [];
  const held = new Map();
  // A locale with a shelf that wasn't read whole may hold the device it seems to lack: its line says to run the tidy-up
  // again, which a "has no shelf" beside it, asking for the locale to be sent again, would contradict.
  const unread = new Set();
  for (const shelf of shelves) {
    const device = deviceOf(shelf, devices, table);
    const key = `${shelf.locale} ${device}`;
    const expected = device ? shelfOf(device, shelf.locale, table).map(({ file }) => file) : [];
    if (device) held.set(key, true);
    if (!shelf.isWhole) unread.add(shelf.locale);
    problems.push(...problemsOf(shelf, expected).map((problem) => `${shelf.locale} ${shelf.shelf} ${problem}`));
    if (!shelf.screenshots.length && shelf.isWhole) problems.push(`${shelf.locale} ${shelf.shelf} is empty`);
  }
  const staged = table.flatMap(({ appStoreLocales }) => appStoreLocales);
  for (const locale of new Set([...locales, ...staged])) {
    if (!staged.includes(locale)) problems.push(`${locale} is on the version and not in locales.tsv`);
    else if (!unread.has(locale)) for (const device of devices) if (!held.has(`${locale} ${device}`)) problems.push(`${locale} has no ${device} shelf`);
  }
  return problems;
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const read = JSON.parse(readFileSync(process.argv[2], "utf8"));
  const problems = check(read);
  if (problems.length) {
    const lines = problems.map((problem) => `- ${problem}`).join("\n");
    console.log(lines);
    if (process.env.GITHUB_STEP_SUMMARY) {
      appendFileSync(process.env.GITHUB_STEP_SUMMARY, `### ${PLATFORMS[read.platform].label}: shelves that aren't as staged\n\n${lines}\n\nUnless a line says to run the tidy-up again, send its locale again with that job's re-run button. Don't delete one of a file's two entries by hand: both can go.\n`);
    }
    process.exit(1);
  }
  console.log(`${read.shelves.length} shelves are as staged.`);
}

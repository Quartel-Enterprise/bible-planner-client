// A set of App Store screenshots drawn and staged on a Mac, on its way to App Store Connect through GitHub, where the
// key is: the app-store-screenshots workflow uploads it (docs/store-listing-screenshots.md#sending-a-set-made-on-a-mac).
//
//   node scripts/store-screenshots/listing-art/local-set.mjs check                  # is what is staged whole?
//   node scripts/store-screenshots/listing-art/local-set.mjs send 2.16.0            # checks, packs and sends it
//   node scripts/store-screenshots/listing-art/local-set.mjs send 2.16.0 --dry-run  # checks and packs, sends nothing
//
// --platform ios or --platform mac takes one version's images alone, and --replace sends a set in the place of the one
// of the same name. A set travels as the assets of a draft GitHub release, which only people who can push to the
// repository see. `send` runs tar and the GitHub CLI.
import { execFileSync, spawnSync } from "node:child_process";
import { createHash } from "node:crypto";
import { appendFileSync, existsSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { describePng } from "../png.mjs";
import { readLocales } from "../tables.mjs";
import { APP_STORE_DEVICES, MAC_DEVICES, specOf, storyOf } from "./compose.mjs";
import { STAGED as IOS_STAGED } from "./stage-app-store.mjs";
import { STAGED as MAC_STAGED } from "./stage-mac.mjs";

const REPOSITORY = "Quartel-Enterprise/bible-planner-client";
const WORKFLOW = "app-store-screenshots.yml";
const CHECKSUMS = "SHA256SUMS";
/** The App Store versions: the workflow's input for it, where its images are staged, and the devices whose shelves it has. */
export const PLATFORMS = {
  ios: { label: "iPhone and iPad", input: "ios", folder: IOS_STAGED, devices: APP_STORE_DEVICES },
  mac: { label: "Mac", input: "macos", folder: MAC_STAGED, devices: MAC_DEVICES },
};
// A whole PNG ends with this chunk: one a copy cut short has the header and not the end.
const PNG_END = Buffer.from([0, 0, 0, 0, 0x49, 0x45, 0x4e, 0x44, 0xae, 0x42, 0x60, 0x82]);

/** The images a device's shelf holds in a store locale, in shelf order: the staged file name and the size of each. */
export function shelfOf(device, storeLocale, locales = readLocales()) {
  const locale = locales.find(({ appStoreLocales }) => appStoreLocales.includes(storeLocale));
  if (!locale) return [];
  return storyOf(device, locale.tag).map(({ name, screen }) => {
    const { width, height } = specOf(device, screen);
    return { file: `${name}_${device}.png`, width, height };
  });
}

function problemOf(path, { width, height }) {
  const png = readFileSync(path);
  let size;
  try {
    size = describePng(png);
  } catch {
    return "isn't a PNG";
  }
  if (size.width !== width || size.height !== height) return `is ${size.width}x${size.height}, not ${width}x${height}`;
  return png.subarray(-PNG_END.length).equals(PNG_END) ? null : "is cut short";
}

/**
 * What a version's staged folder holds, `<store locale>/<file>` each, and every problem with it. The upload replaces all
 * the screenshots of a locale with the set's, so a set that lacks a locale, a shelf or an image would leave the listing
 * without it.
 */
export function checkPlatform(platform, folder = PLATFORMS[platform].folder) {
  const { devices, label } = PLATFORMS[platform];
  const all = readLocales();
  const locales = all.flatMap(({ appStoreLocales }) => appStoreLocales);
  if (!existsSync(folder)) return { files: [], locales, problems: [`${label}: nothing is staged in ${folder}`] };
  const isVisible = (name) => !name.startsWith(".");
  const problems = readdirSync(folder)
    .filter((name) => isVisible(name) && !locales.includes(name))
    .map((name) => `${label}: ${name} is no App Store locale of locales.tsv`);
  const files = [];
  for (const locale of locales) {
    const expected = devices.flatMap((device) => shelfOf(device, locale, all));
    const found = existsSync(join(folder, locale)) ? readdirSync(join(folder, locale)).filter(isVisible) : [];
    for (const name of found) {
      if (!expected.some(({ file }) => file === name)) problems.push(`${label}: ${locale}/${name} is on no shelf`);
    }
    for (const image of expected) {
      const problem = found.includes(image.file) ? problemOf(join(folder, locale, image.file), image) : "is missing";
      if (problem) problems.push(`${label}: ${locale}/${image.file} ${problem}`);
      files.push(`${locale}/${image.file}`);
    }
  }
  return { files, locales, problems };
}

/** The sets to send, one per platform. Refuses, naming every problem, when one isn't whole. */
export function checkSet(platforms, folders = {}) {
  const sets = platforms.map((platform) => ({ platform, folder: folders[platform] ?? PLATFORMS[platform].folder }))
    .map((set) => ({ ...set, ...checkPlatform(set.platform, set.folder) }));
  const problems = sets.flatMap((set) => set.problems);
  if (problems.length) throw new Error(`The set isn't whole:\n  ${problems.join("\n  ")}`);
  return sets;
}

/** The workflow's jobs, one per version and locale. */
export const uploadsOf = (sets) => sets.flatMap(({ platform, locales }) => locales.map((locale) => ({ platform, locale })));

/** Packs the images the check listed into `<out>/<platform>.tar`, and nothing of macOS's own beside them. */
export function pack({ platform, folder, files }, out) {
  const name = `${platform}.tar`;
  const list = join(out, `${platform}.files`);
  writeFileSync(list, `${files.join("\n")}\n`);
  execFileSync("tar", ["-cf", join(out, name), "--format=ustar", "-C", folder, "-T", list], { env: { ...process.env, COPYFILE_DISABLE: "1" } });
  rmSync(list);
  return name;
}

export function parseArguments(args) {
  const options = { command: args[0], platforms: Object.keys(PLATFORMS), isDryRun: false, isReplacing: false };
  const rest = args.slice(1);
  while (rest.length) {
    const argument = rest.shift();
    if (argument === "--dry-run") options.isDryRun = true;
    else if (argument === "--replace") options.isReplacing = true;
    else if (argument === "--platform") {
      const platform = rest.shift();
      if (!Object.hasOwn(PLATFORMS, platform ?? "")) throw new Error("--platform is ios or mac");
      options.platforms = [platform];
    } else if (argument.startsWith("-") || options.name) throw new Error(`Unknown argument ${argument}`);
    else options.name = argument;
  }
  if (!["check", "send"].includes(options.command)) throw new Error("Usage: local-set.mjs check | send <name> [--platform ios|mac] [--replace] [--dry-run]");
  // The name ends the draft release's tag, and the workflow takes the same ones.
  if (options.command === "send" && !/^[0-9A-Za-z]([0-9A-Za-z.-]{0,38}[0-9A-Za-z])?$/.test(options.name ?? "")) {
    throw new Error("send takes the set's name, such as the version it is for: letters, digits, dots and dashes");
  }
  if (options.name?.includes("..")) throw new Error("A set's name can't have two dots in a row");
  return options;
}

function send({ name, platforms, isDryRun, isReplacing }, sets) {
  const tag = `store-screenshots-${name}`;
  const gh = (...args) => execFileSync("gh", [...args, "--repo", REPOSITORY], { stdio: ["ignore", "inherit", "inherit"] });
  const existing = isDryRun ? null : releaseOf(tag);
  // Never a published release: only a draft is a set, and only a set is this script's to delete.
  if (existing && !existing.isDraft) throw new Error(`${tag} is a published release, not a set: pick another name`);
  if (existing && !isReplacing) throw new Error(`The set ${name} was already sent: pass --replace to send this one in its place`);
  const out = mkdtempSync(join(tmpdir(), "store-screenshots-"));
  try {
    const archives = sets.map((set) => pack(set, out));
    const sums = archives.map((archive) => `${createHash("sha256").update(readFileSync(join(out, archive))).digest("hex")}  ${archive}\n`);
    writeFileSync(join(out, CHECKSUMS), sums.join(""));
    if (isDryRun) {
      console.log(`Packed ${archives.join(" and ")}. --dry-run: nothing was sent.`);
      return;
    }
    if (existing) gh("release", "delete", tag, "--yes");
    const notes = "App Store screenshots made on a Mac, on their way to App Store Connect. A draft on purpose: the app-store-screenshots workflow removes it once every locale landed (docs/store-listing-screenshots.md).";
    try {
      gh("release", "create", tag, "--draft", "--title", `App Store screenshots: ${name}`, "--notes", notes, ...[...archives, CHECKSUMS].map((file) => join(out, file)));
    } catch {
      throw new Error(`The upload failed, and a draft release may be left half sent. Send it again with --replace, or remove it: gh release delete ${tag} --repo ${REPOSITORY} --yes`);
    }
  } finally {
    rmSync(out, { recursive: true, force: true });
  }
  const left = Object.keys(PLATFORMS).filter((platform) => !platforms.includes(platform)).map((platform) => ` -f ${PLATFORMS[platform].input}=false`);
  console.log(`Sent as the draft release ${tag}. Upload it to App Store Connect while no release runs, with the version to write on:\n\n  gh workflow run ${WORKFLOW} --repo ${REPOSITORY} -f set=${name} -f app_version=X.Y.Z${left.join("")}`);
}

// The release of a tag, or null when there is none. One that couldn't be read is not one that isn't there.
function releaseOf(tag) {
  const { status, stdout, stderr } = spawnSync("gh", ["release", "view", tag, "--repo", REPOSITORY, "--json", "isDraft"], { encoding: "utf8" });
  if (status === 0) return JSON.parse(stdout);
  if (/release not found/i.test(stderr ?? "")) return null;
  throw new Error(`Could not ask GitHub whether ${tag} is taken: ${stderr}`);
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  try {
    const options = parseArguments(process.argv.slice(2));
    const sets = checkSet(options.platforms);
    for (const { platform, files, locales } of sets) console.log(`${PLATFORMS[platform].label}: ${files.length} images in ${locales.join(", ")}`);
    if (options.command === "send") send(options, sets);
    // What the workflow's upload jobs are made from.
    else if (process.env.GITHUB_OUTPUT) appendFileSync(process.env.GITHUB_OUTPUT, `uploads=${JSON.stringify(uploadsOf(sets))}\n`);
  } catch (error) {
    console.error(error.message);
    process.exit(1);
  }
}

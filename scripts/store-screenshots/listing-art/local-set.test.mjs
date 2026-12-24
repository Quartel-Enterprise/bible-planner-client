// The tests of local-set.mjs and fetch-set.sh: node --test scripts/store-screenshots/listing-art/local-set.test.mjs
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { createHash } from "node:crypto";
import { cpSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, symlinkSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { readLocales } from "../tables.mjs";
import { APP_STORE_DEVICES } from "./compose.mjs";
import { checkPlatform, checkSet, pack, parseArguments, PLATFORMS, shelfOf, uploadsOf } from "./local-set.mjs";

const temporary = (name) => mkdtempSync(join(tmpdir(), name));
const STORE_LOCALES = readLocales().flatMap(({ appStoreLocales }) => appStoreLocales);

// The parts of a PNG the check reads: its header and its end.
function pngOf(width, height) {
  const header = Buffer.alloc(33);
  Buffer.from("89504e470d0a1a0a0000000d49484452", "hex").copy(header);
  header.writeUInt32BE(width, 16);
  header.writeUInt32BE(height, 20);
  header.set([8, 2, 0, 0, 0], 24);
  return Buffer.concat([header, Buffer.from("0000000049454e44ae426082", "hex")]);
}

function stagedSet(platform) {
  const folder = temporary("staged-");
  for (const locale of STORE_LOCALES) {
    mkdirSync(join(folder, locale));
    for (const device of PLATFORMS[platform].devices) {
      for (const { file, width, height } of shelfOf(device, locale)) writeFileSync(join(folder, locale, file), pngOf(width, height));
    }
  }
  return folder;
}

test("a whole set passes, with ten images per shelf in every store locale", () => {
  const { files, locales, problems } = checkPlatform("ios", stagedSet("ios"));
  assert.deepEqual(problems, []);
  assert.deepEqual(locales, STORE_LOCALES);
  assert.equal(files.length, STORE_LOCALES.flatMap((locale) => PLATFORMS.ios.devices.flatMap((device) => shelfOf(device, locale))).length);
  assert.ok(APP_STORE_DEVICES.every((device) => shelfOf(device, "en-US").length === 10));
});

test("the open Duo's images are checked against its inner display's size", () => {
  const shelf = shelfOf("iphone_duo", "en-US");
  assert.deepEqual([shelf[0].width, shelf[0].height], [2853, 2007]);
  assert.deepEqual([shelf[3].width, shelf[3].height], [1398, 2034]);
});

test("the Apple Watch's images are checked against its screen's size", () => {
  assert.deepEqual(shelfOf("apple_watch", "en-US")[0], { file: "01_today_apple_watch.png", width: 416, height: 496 });
});

test("every problem of a set is named at once", () => {
  const folder = stagedSet("mac");
  const [first, second, third] = shelfOf("mac", "en-US");
  rmSync(join(folder, "pt-BR"), { recursive: true });
  rmSync(join(folder, "en-US", first.file));
  writeFileSync(join(folder, "en-US", second.file), pngOf(10, 20));
  writeFileSync(join(folder, "en-US", third.file), pngOf(third.width, third.height).subarray(0, 40));
  writeFileSync(join(folder, "en-US", "99_old_mac.png"), "");
  writeFileSync(join(folder, "en-US", ".DS_Store"), "");
  mkdirSync(join(folder, "fr-FR"));

  assert.throws(() => checkSet(["mac"], { mac: folder }), ({ message }) => {
    assert.match(message, /fr-FR is no App Store locale/);
    assert.match(message, new RegExp(`en-US/${first.file} is missing`));
    assert.match(message, new RegExp(`en-US/${second.file} is 10x20, not 2880x1800`));
    assert.match(message, new RegExp(`en-US/${third.file} is cut short`));
    assert.match(message, /en-US\/99_old_mac\.png is on no shelf/);
    assert.match(message, /pt-BR\/.* is missing/);
    assert.doesNotMatch(message, /DS_Store/);
    return true;
  });
});

test("nothing staged is a problem, not an empty set", () => {
  assert.match(checkPlatform("ios", join(tmpdir(), "no-such-folder")).problems[0], /nothing is staged/);
});

test("the workflow gets one upload per version and locale", () => {
  const uploads = uploadsOf(checkSet(["mac"], { mac: stagedSet("mac") }));
  assert.deepEqual(uploads, STORE_LOCALES.map((locale) => ({ platform: "mac", locale })));
});

test("the command line takes a name that can end a tag", () => {
  assert.deepEqual(parseArguments(["send", "2.16.0", "--platform", "mac", "--dry-run"]), {
    command: "send", name: "2.16.0", platforms: ["mac"], isDryRun: true, isReplacing: false,
  });
  for (const name of [[], ["a b"], ["../x"], ["2..0"], ["2.16."]]) assert.throws(() => parseArguments(["send", ...name]), /name/);
  assert.throws(() => parseArguments(["check", "--platform", "tv"]), /ios or mac/);
  assert.throws(() => parseArguments(["upload"]), /Usage/);
});

// fetch-set.sh in a repository of its own, with a gh that answers from a folder in place of GitHub.
function fetchSet(assets, { isDraft = true } = {}) {
  const root = temporary("repository-");
  const script = join(root, "scripts/store-screenshots/listing-art/fetch-set.sh");
  cpSync(join(import.meta.dirname, "fetch-set.sh"), script);
  mkdirSync(join(root, "bin"));
  writeFileSync(
    join(root, "bin/gh"),
    `#!/bin/bash\nif [ "$2" = view ]; then echo ${isDraft}; else cp "${assets}/$7" "$5/"; fi\n`,
    { mode: 0o755 },
  );
  execFileSync("bash", [script], {
    env: { ...process.env, PATH: `${join(root, "bin")}:${process.env.PATH}`, SET_TAG: "store-screenshots-x", IOS: "false", MAC: "true" },
    stdio: "pipe",
  });
  return join(root, "fastlane/screenshots_mac");
}

function sentSet(archive) {
  const out = temporary("sent-");
  archive(out);
  writeFileSync(join(out, "SHA256SUMS"), `${createHash("sha256").update(readFileSync(join(out, "mac.tar"))).digest("hex")}  mac.tar\n`);
  return out;
}

test("a set comes out of GitHub as it was staged", () => {
  const [set] = checkSet(["mac"], { mac: stagedSet("mac") });
  const fetched = fetchSet(sentSet((out) => pack(set, out)));
  assert.deepEqual(checkPlatform("mac", fetched).problems, []);
  assert.deepEqual(readdirSync(fetched).sort(), [...STORE_LOCALES].sort());
});

test("a published release, a changed archive and one that holds anything else are refused", () => {
  const [set] = checkSet(["mac"], { mac: stagedSet("mac") });
  const sent = sentSet((out) => pack(set, out));
  const refusal = (pattern) => ({ stdout }) => pattern.test(stdout.toString());

  assert.throws(() => fetchSet(sent, { isDraft: false }), refusal(/published release/));
  writeFileSync(join(sent, "mac.tar"), "other");
  assert.throws(() => fetchSet(sent), refusal(/isn't the one that was sent/));
  const odd = sentSet((out) => {
    writeFileSync(join(out, "Fastfile"), "");
    execFileSync("tar", ["-cf", join(out, "mac.tar"), "-C", out, "Fastfile"]);
  });
  assert.throws(() => fetchSet(odd), refusal(/isn't <locale>\/<image>\.png/));
  const linked = sentSet((out) => {
    symlinkSync("/etc/hosts", join(set.folder, "en-US/00_link.png"));
    pack({ ...set, files: ["en-US/00_link.png", ...set.files] }, out);
  });
  assert.throws(() => fetchSet(linked), refusal(/isn't <locale>\/<image>\.png/));
});

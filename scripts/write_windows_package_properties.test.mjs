// The tests of write_windows_package_properties.sh, which picks the keys the Microsoft Store's package is built with:
// node --test scripts/write_windows_package_properties.test.mjs
//
// How the keys are picked is tested with the website's (build_web_site.test.mjs), which shares the code.

import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { copyFileSync, mkdirSync, mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";
import { fileURLToPath } from "node:url";

const SCRIPTS = dirname(fileURLToPath(import.meta.url));
const SUPABASE = ["SUPABASE_URL=https://example.supabase.co", "SUPABASE_API_KEY=key"];
const SECRETS = {
  REVENUECAT_WEB_BILLING_API_KEY: "rcb_key",
  REVENUECAT_WINDOWS_PURCHASE_LINK: "https://pay.rev.cat/token",
  GA_MEASUREMENT_ID: "G-1",
  GA_MEASUREMENT_API_SECRET: "ga",
  SENTRY_DSN: "https://key@sentry.example/1",
};

let folder;
beforeEach(() => {
  folder = mkdtempSync(join(tmpdir(), "windows-package-"));
  mkdirSync(join(folder, "scripts"));
  for (const script of ["write_windows_package_properties.sh", "_write_local_properties.sh"]) {
    copyFileSync(join(SCRIPTS, script), join(folder, "scripts", script));
  }
});
afterEach(() => rmSync(folder, { recursive: true, force: true }));

const writeProperties = (lines, secrets) =>
  spawnSync("bash", [join(folder, "scripts", "write_windows_package_properties.sh")], {
    input: `${lines.join("\n")}\n`,
    encoding: "utf8",
    env: { PATH: process.env.PATH, ...secrets },
  });

test("keeps what the app needs, with the keys that are secrets of their own", () => {
  const { status } = writeProperties(
    [...SUPABASE, "PIX_KEY=pix", "GH_TOKEN=secret", "APP_CHECK_DEBUG_TOKEN=debug", "REVENUECAT_PLAY_STORE_API_KEY=play"],
    SECRETS,
  );

  assert.equal(status, 0);
  assert.deepEqual(readFileSync(join(folder, "local.properties"), "utf8").trimEnd().split("\n"), [
    ...SUPABASE,
    "PIX_KEY=pix",
    ...Object.entries(SECRETS).map(([key, value]) => `${key}=${value}`),
  ]);
});

test("fails without the purchase link or where to report, naming them", () => {
  const { status, stderr } = writeProperties(SUPABASE, { REVENUECAT_WEB_BILLING_API_KEY: "rcb_key" });

  assert.equal(status, 1);
  assert.match(
    stderr,
    /The Windows package would be published without: REVENUECAT_WINDOWS_PURCHASE_LINK GA_MEASUREMENT_ID GA_MEASUREMENT_API_SECRET SENTRY_DSN$/m,
  );
});

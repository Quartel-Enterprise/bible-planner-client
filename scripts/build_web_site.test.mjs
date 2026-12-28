// The tests of build_web_site.sh --write-properties, which picks the keys the published website is built with:
// node --test scripts/build_web_site.test.mjs
//
// The script writes to the local.properties of its own checkout, so each test runs a copy in a temporary folder.

import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { copyFileSync, mkdirSync, mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";
import { fileURLToPath } from "node:url";

const SCRIPTS = dirname(fileURLToPath(import.meta.url));
const REQUIRED = [
  "SUPABASE_URL=https://example.supabase.co",
  "SUPABASE_API_KEY=key",
  "REVENUECAT_WEB_BILLING_API_KEY=rcb_key",
  "REVENUECAT_WEB_PURCHASE_LINK=https://pay.rev.cat/token",
];

let folder;
beforeEach(() => {
  folder = mkdtempSync(join(tmpdir(), "build-web-site-"));
  mkdirSync(join(folder, "scripts"));
  for (const script of ["build_web_site.sh", "_write_local_properties.sh"]) {
    copyFileSync(join(SCRIPTS, script), join(folder, "scripts", script));
  }
});
afterEach(() => rmSync(folder, { recursive: true, force: true }));

const writeProperties = (lines, secrets = {}) =>
  spawnSync("bash", [join(folder, "scripts", "build_web_site.sh"), "--write-properties"], {
    input: `${lines.join("\n")}\n`,
    encoding: "utf8",
    env: { PATH: process.env.PATH, ...secrets },
  });

const writtenLines = () => readFileSync(join(folder, "local.properties"), "utf8").trimEnd().split("\n");

test("keeps the browser keys and drops the server secrets", () => {
  const { status } = writeProperties([...REQUIRED, "GH_TOKEN=secret"]);

  assert.equal(status, 0);
  assert.deepEqual(writtenLines(), REQUIRED);
});

test("fails without the web billing keys, naming them", () => {
  const { status, stderr } = writeProperties(REQUIRED.slice(0, 2));

  assert.equal(status, 1);
  assert.match(stderr, /REVENUECAT_WEB_BILLING_API_KEY REVENUECAT_WEB_PURCHASE_LINK/);
});

test("fails on a required key with no value", () => {
  const { status, stderr } = writeProperties([...REQUIRED.slice(0, 3), "REVENUECAT_WEB_PURCHASE_LINK= "]);

  assert.equal(status, 1);
  assert.match(stderr, /without: REVENUECAT_WEB_PURCHASE_LINK$/m);
});

test("accepts a colon as the separator", () => {
  const { status } = writeProperties([...REQUIRED.slice(0, 3), "REVENUECAT_WEB_PURCHASE_LINK: https://pay.rev.cat/token"]);

  assert.equal(status, 0);
});

test("doesn't take the sandbox link for the production one", () => {
  const { status, stderr } = writeProperties([
    ...REQUIRED.slice(0, 3),
    "REVENUECAT_WEB_PURCHASE_LINK_SANDBOX=https://pay.rev.cat/sandbox/token",
  ]);

  assert.equal(status, 1);
  assert.match(stderr, /without: REVENUECAT_WEB_PURCHASE_LINK$/m);
});

test("fails when a later blank line overrides a required key", () => {
  const { status, stderr } = writeProperties([...REQUIRED, "REVENUECAT_WEB_PURCHASE_LINK="]);

  assert.equal(status, 1);
  assert.match(stderr, /without: REVENUECAT_WEB_PURCHASE_LINK$/m);
});

test("writes the secrets last, so they win over the properties' values", () => {
  const { status } = writeProperties(REQUIRED, {
    REVENUECAT_WEB_BILLING_API_KEY: "rcb_secret",
    REVENUECAT_WEB_PURCHASE_LINK: "https://pay.rev.cat/secret",
  });

  assert.equal(status, 0);
  assert.deepEqual(writtenLines(), [
    ...REQUIRED,
    "REVENUECAT_WEB_BILLING_API_KEY=rcb_secret",
    "REVENUECAT_WEB_PURCHASE_LINK=https://pay.rev.cat/secret",
  ]);
});

test("keeps the properties' values when the secrets are empty", () => {
  const { status } = writeProperties(REQUIRED, {
    REVENUECAT_WEB_BILLING_API_KEY: "",
    REVENUECAT_WEB_PURCHASE_LINK: " ",
  });

  assert.equal(status, 0);
  assert.deepEqual(writtenLines(), REQUIRED);
});

test("drops the whitespace pasted into a secret", () => {
  const { status } = writeProperties(REQUIRED, { REVENUECAT_WEB_PURCHASE_LINK: "https://pay.rev.cat/secret \n" });

  assert.equal(status, 0);
  assert.equal(writtenLines().at(-1), "REVENUECAT_WEB_PURCHASE_LINK=https://pay.rev.cat/secret");
});

test("fails on a line that would swallow the next one", () => {
  const { status, stderr } = writeProperties(["PIX_KEY=key\\", ...REQUIRED]);

  assert.equal(status, 1);
  assert.match(stderr, /ends in a backslash/);
});

test("accepts a line that ends in an escaped backslash", () => {
  const { status } = writeProperties(["PIX_KEY=key\\\\", ...REQUIRED]);

  assert.equal(status, 0);
});

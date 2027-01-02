#!/usr/bin/env node
// Sends a version of the Windows app to the Microsoft Store, with the submission API of the Partner Center
// (https://learn.microsoft.com/windows/uwp/monetize/manage-app-submissions).
//
//   node scripts/release/microsoft-store.mjs <version> <folder with its .msix>
//
// A submission starts as a copy of the last one published. This swaps its package, writes the listing's texts from
// windows/store-listing and "What's new" from the bundled release notes, which the release folds first, and sends it
// to certification. The images, the price, the age rating and who sees the app stay as they are in the Partner Center.
//
// The API only takes an app with a submission published by hand. Until there is one, or while the MICROSOFT_STORE_* secrets
// are missing, this says what to do and ends well: the release goes on, and its package is uploaded by hand
// (docs/microsoft-store.md). Running it again for a version the Store already has does nothing.
//
// Plain Node and the runner's `zip`, no dependencies.

import { execFileSync } from "node:child_process";
import { appendFileSync, mkdtempSync, readdirSync, readFileSync, realpathSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { basename, dirname, join, resolve } from "node:path";
import { setTimeout as sleep } from "node:timers/promises";
import { fileURLToPath } from "node:url";
import { BUCKETS, BUNDLED_DIR } from "./release-notes.mjs";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "../..");
/** The app's Store ID (docs/architecture/windows-app.md, "The installer"). */
const STORE_ID = "9PLK9PWG0G7W";
const API = "https://manage.devcenter.microsoft.com";
const APP = `${API}/v1.0/my/applications/${STORE_ID}`;
export const LISTING_DIR = "windows/store-listing";
/** The Partner Center's limit for "What's new in this version". */
export const WHATS_NEW_MAX_CHARS = 1500;
/** The most one block takes in every version of Azure's storage. The address picks the version, and the older ones refuse a whole file over 64 MiB. */
export const BLOCK_BYTES = 4 * 1024 * 1024;
/** How long to wait before each new try of a request that failed on the way. */
const RETRY_WAITS_MS = [2_000, 10_000, 30_000];
const COMMIT_CHECKS = 60;
const COMMIT_CHECK_WAIT_MS = 30_000;

/** For a version with no note at all or none for every platform, and where notes were left out, as fastlane/Fastfile does for the other stores. */
const GENERIC_NOTES = {
  en: "Bug fixes and performance improvements.",
  pt: "Correções de problemas e melhorias de desempenho.",
  es: "Corrección de errores y mejoras de rendimiento.",
};
const AND_MORE = { en: "…and more", pt: "…e mais", es: "…y más" };

/** What the Partner Center fills in, which an update doesn't send back. */
const READ_ONLY = ["id", "status", "statusDetails", "fileUploadUrl", "friendlyName"];

/** A submission waiting for the commit, which nobody sent yet. */
const DRAFT = "PendingCommit";
/** One the Store is still reading. */
const SENT = "CommitStarted";
const FAILED = ["CommitFailed", "PreProcessingFailed", "CertificationFailed", "PublishFailed", "ReleaseFailed", "Canceled"];

export class StoreError extends Error {}

const languageOf = (tag) => tag.toLowerCase().split("-")[0];

// --- The submission --------------------------------------------------------------------------------------------------

/**
 * Whether a submission has the package of `version`, by what the Store read in it or by its file's name,
 * BiblePlanner.App_2.18.0.0_x64.msix: one sent by hand may have another name, and one just sent wasn't read yet.
 */
export const hasVersion = (submission, version) =>
  submission.applicationPackages.some(
    (it) => it.fileStatus !== "PendingDelete" && (it.version === `${version}.0` || it.fileName.includes(`_${version}.0_`)),
  );

/** The notes of `version`, one per line, in `lang`, cut at a whole note when they don't fit. */
export function whatsNew(bundled, version, lang) {
  // What the Windows app shows (docs/release-notes.md). The fold writes no entry for a version with no note.
  const notes = [BUCKETS.all, BUCKETS.windows].flatMap((bucket) => bundled[version]?.[bucket] ?? []);
  // A listing in a new language may come before its words here: no text at all would leave the last version's in the Store.
  const generic = GENERIC_NOTES[lang] ?? GENERIC_NOTES.en;
  const andMore = AND_MORE[lang] ?? AND_MORE.en;
  if (notes.length === 0) return generic;
  if (notes.join("\n").length <= WHATS_NEW_MAX_CHARS) return notes.join("\n");
  const kept = [];
  for (const note of notes) {
    if ([...kept, note, andMore].join("\n").length > WHATS_NEW_MAX_CHARS) break;
    kept.push(note);
  }
  return kept.length === 0 ? generic : [...kept, andMore].join("\n");
}

/** The submission with the new package in place of the ones it has, and the listings' texts of `texts`, by language tag. */
export function withVersion(submission, packageName, texts) {
  const listings = { ...submission.listings };
  for (const [tag, text] of Object.entries(texts)) {
    const keys = Object.keys(listings);
    // The Partner Center may name a listing with a region the folder doesn't have: "es-es" for "es".
    const key = keys.find((it) => it.toLowerCase() === tag.toLowerCase()) ?? keys.find((it) => languageOf(it) === languageOf(tag));
    if (key === undefined) throw new StoreError(`The Store's listing has no ${tag}, only ${keys.join(", ")}: add it in the Partner Center`);
    listings[key] = { ...listings[key], baseListing: { ...listings[key].baseListing, ...text } };
  }
  const old = submission.applicationPackages.map((it) => ({ ...it, fileStatus: "PendingDelete" }));
  const added = { fileName: packageName, fileStatus: "PendingUpload", minimumDirectXVersion: "None", minimumSystemRam: "None" };
  const sent = Object.fromEntries(Object.entries(submission).filter(([field]) => !READ_ONLY.includes(field)));
  return { ...sent, targetPublishMode: "Immediate", listings, applicationPackages: [...old, added] };
}

// --- What the checkout has -------------------------------------------------------------------------------------------

export function readTexts(version, root = ROOT) {
  const folder = join(root, LISTING_DIR);
  return Object.fromEntries(
    readdirSync(folder).map((tag) => {
      const read = (name) => readFileSync(join(folder, tag, name), "utf8").replaceAll("\r\n", "\n").trim();
      const lang = languageOf(tag);
      const bundled = JSON.parse(readFileSync(join(root, BUNDLED_DIR, `${lang}.json`), "utf8"));
      return [
        tag,
        {
          description: read("description.txt"),
          shortDescription: read("short_description.txt"),
          features: read("features.txt").split("\n"),
          keywords: read("search_terms.txt").split("\n"),
          releaseNotes: whatsNew(bundled, version, lang),
        },
      ];
    }),
  );
}

export function findPackage(folder, version) {
  const found = readdirSync(folder, { recursive: true }).filter((path) => path.endsWith(".msix"));
  if (found.length !== 1) throw new StoreError(`${folder} has ${found.length} packages, not one: ${found.join(", ")}`);
  if (!basename(found[0]).includes(`_${version}.0_`)) throw new StoreError(`${found[0]} isn't the package of ${version}`);
  return join(folder, found[0]);
}

function zip(path) {
  const folder = mkdtempSync(join(tmpdir(), "microsoft-store-"));
  try {
    const archive = join(folder, "submission.zip");
    // A package is compressed already.
    execFileSync("zip", ["-q", "-0", "-j", archive, path]);
    return readFileSync(archive);
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
}

// --- The Partner Center ----------------------------------------------------------------------------------------------

/**
 * Tries again after a network error or a server's own, but never a POST, which may have been done already: a submission opened
 * twice, or sent twice. Never tells an address, since the upload's carries its own key.
 */
async function request(what, url, options, wait) {
  const waits = options.method === "POST" ? [] : RETRY_WAITS_MS;
  for (let attempt = 0; ; attempt++) {
    let failure;
    try {
      const response = await fetch(url, options);
      const body = await response.text();
      if (response.ok) return body;
      failure = new StoreError(`The Microsoft Store refused ${what} (${response.status}): ${body.slice(0, 2000)}`);
      if (response.status < 500 && response.status !== 429) throw failure;
    } catch (error) {
      if (error === failure) throw error;
      failure = new StoreError(`No answer from the Microsoft Store to ${what}: ${error.cause?.code ?? error.message}`);
    }
    if (attempt === waits.length) throw failure;
    await wait(waits[attempt]);
  }
}

/** Uploads `content` to the address of the submission, in blocks that the last request puts together. */
async function upload(fileUploadUrl, content, wait) {
  // The address may come with a bare "+" in its signature, which a server reads as a space.
  const address = fileUploadUrl.replaceAll("+", "%2B");
  const ids = [];
  for (let start = 0; start < content.length; start += BLOCK_BYTES) {
    // Every id of a file has the same length.
    const id = Buffer.from(String(ids.length).padStart(6, "0")).toString("base64");
    const body = content.subarray(start, start + BLOCK_BYTES);
    await request("the package", `${address}&comp=block&blockid=${encodeURIComponent(id)}`, { method: "PUT", body }, wait);
    ids.push(id);
  }
  const body = `<?xml version="1.0" encoding="utf-8"?><BlockList>${ids.map((id) => `<Latest>${id}</Latest>`).join("")}</BlockList>`;
  await request("the package", `${address}&comp=blocklist`, { method: "PUT", body }, wait);
}

async function signIn({ tenantId, clientId, clientSecret }, wait) {
  const body = new URLSearchParams({ grant_type: "client_credentials", client_id: clientId, client_secret: clientSecret, resource: API });
  const answer = await request("the sign-in", `https://login.microsoftonline.com/${tenantId}/oauth2/token`, { method: "POST", body }, wait);
  const authorization = `Bearer ${JSON.parse(answer).access_token}`;
  return async (what, method, url, content) => {
    const headers = { authorization, ...(content && { "content-type": "application/json" }) };
    const text = await request(what, url, { method, headers, body: content && JSON.stringify(content) }, wait);
    return text ? JSON.parse(text) : undefined;
  };
}

/** Waits until the Store has read the submission sent to it, which is when it says what is wrong with it. */
async function waitUntilRead(call, address, wait) {
  for (let check = 0; check < COMMIT_CHECKS; check++) {
    const { status, statusDetails } = await call("the submission's status", "GET", `${address}/status`);
    if (FAILED.includes(status)) {
      const errors = (statusDetails?.errors ?? []).map(({ code, details }) => `${code}: ${details}`).join("\n");
      throw new StoreError(`The Microsoft Store didn't take the submission (${status})\n${errors}`);
    }
    if (status !== SENT && status !== DRAFT) return;
    await wait(COMMIT_CHECK_WAIT_MS);
  }
  throw new StoreError("The Microsoft Store is still reading the submission: look at it in the Partner Center");
}

/**
 * Sends `version` and answers what happened: "first" when the Store has no published version to start from, "there" when it
 * already has this one, and "sent".
 */
export async function submit({ version, packagePath, texts, credentials, wait = sleep, archive = zip, say = console.log }) {
  const call = await signIn(credentials, wait);
  const app = await call("the app", "GET", APP);
  const published = app.lastPublishedApplicationSubmission;
  const addressOf = (id) => `${APP}/submissions/${id}`;
  const open = app.pendingApplicationSubmission;
  const pending = open && (await call("the pending submission", "GET", addressOf(open.id)));

  if (pending && hasVersion(pending, version)) {
    if (pending.status === SENT) {
      // An earlier run sent it and stopped before the Store's answer.
      await waitUntilRead(call, addressOf(open.id), wait);
      return "sent";
    }
    if (pending.status !== DRAFT && !FAILED.includes(pending.status)) return "there";
  }
  if (!published) return "first";
  if (hasVersion(await call("the published submission", "GET", addressOf(published.id)), version)) return "there";
  if (pending) {
    // Even one of this version may be someone's work in the Partner Center, so none is taken away.
    throw new StoreError(`The Partner Center has a submission open (${pending.status}): finish or delete it there, then run this job again`);
  }

  const submission = await call("a new submission", "POST", `${APP}/submissions`);
  const address = addressOf(submission.id);
  try {
    await call("the submission's changes", "PUT", address, withVersion(submission, basename(packagePath), texts));
    say(`Uploading ${basename(packagePath)}`);
    await upload(submission.fileUploadUrl, archive(packagePath), wait);
    await call("to send the submission", "POST", `${address}/commit`);
  } catch (error) {
    // Left open, it would stop the next run. Nobody sent it, so nothing is lost.
    await call("to delete the unfinished submission", "DELETE", address).catch((failure) => say(failure.message));
    throw error;
  }
  await waitUntilRead(call, address, wait);
  return "sent";
}

// --- The command -----------------------------------------------------------------------------------------------------

/** A line GitHub shows on the run. It reads "%0A" and the like in one as the character. */
const annotation = (level, message) =>
  `::${level} title=Microsoft Store::${message.replaceAll("%", "%25").replaceAll("\r", "%0D").replaceAll("\n", "%0A")}`;

function tell(level, message) {
  console.log(annotation(level, message));
  if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, `**Microsoft Store:** ${message}\n`);
}

/** What went unsent, on the run and to the owner's message (tell-telegram.mjs), which would call Windows released: the job ends well. */
function tellUnsent(message) {
  tell("warning", message);
  if (process.env.GITHUB_OUTPUT) appendFileSync(process.env.GITHUB_OUTPUT, "unsubmitted=true\n");
}

async function main([version, folder]) {
  if (!/^\d+\.\d+\.\d+$/.test(version ?? "") || !folder) throw new StoreError("Usage: microsoft-store.mjs <X.Y.Z> <folder with its .msix>");
  const byHand = `Upload the windows-package artifact of this run by hand within a day (docs/microsoft-store.md).`;
  const packagePath = findPackage(folder, version);
  const texts = readTexts(version);
  const secrets = { tenantId: "MICROSOFT_STORE_TENANT_ID", clientId: "MICROSOFT_STORE_CLIENT_ID", clientSecret: "MICROSOFT_STORE_CLIENT_SECRET" };
  const missing = Object.values(secrets).filter((name) => !process.env[name]);
  if (missing.length > 0) return tellUnsent(`${version} wasn't sent: ${missing.join(", ")} missing. ${byHand}`);

  const credentials = Object.fromEntries(Object.entries(secrets).map(([field, name]) => [field, process.env[name]]));
  const outcome = await submit({ version, packagePath, texts, credentials });
  if (outcome === "first") return tellUnsent(`${version} wasn't sent: the Store takes the app's first version only by hand. ${byHand}`);
  tell("notice", outcome === "there" ? `The Store already has ${version}.` : `${version} is in certification.`);
}

if (process.argv[1] && realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) {
  main(process.argv.slice(2)).catch((error) => {
    console.error(error instanceof StoreError ? annotation("error", error.message) : error);
    process.exitCode = 1;
  });
}

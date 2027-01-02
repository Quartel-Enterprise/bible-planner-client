// The tests of microsoft-store.mjs: node --test scripts/release/microsoft-store.test.mjs
//
// The submission is sent to a stand-in for the Partner Center in place of `fetch`, which answers as Microsoft's pages say
// (no test reaches the Store), and the listing's texts are the repository's.

import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, afterEach, beforeEach, describe, test } from "node:test";
import { fileURLToPath } from "node:url";
import { BLOCK_BYTES, LISTING_DIR, WHATS_NEW_MAX_CHARS, findPackage, readTexts, submit, whatsNew, withVersion } from "./microsoft-store.mjs";

const ROOT = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const packageOf = (version) => `BiblePlanner.App_${version}.0_x64.msix`;
const submissionOf = (version, more = {}) => ({
  id: "1",
  status: "Published",
  statusDetails: {},
  fileUploadUrl: "https://upload.test/file?sig=a+b",
  friendlyName: "Submission 1",
  visibility: "Public",
  targetPublishMode: "Manual",
  applicationPackages: [{ id: "9", fileName: packageOf(version), fileStatus: "Uploaded" }],
  listings: {
    "en-us": { baseListing: { title: "Bible Planner", description: "old", images: [{ fileName: "a.png", fileStatus: "Uploaded" }] } },
    "pt-br": { baseListing: { title: "Bible Planner", description: "old", images: [] } },
    "es-es": { baseListing: { title: "Bible Planner", description: "old", images: [] } },
  },
  ...more,
});
const texts = { "en-US": { description: "new" }, "pt-BR": { description: "novo" }, es: { description: "nuevo" } };

describe("the submission's changes", () => {
  const changed = withVersion(submissionOf("2.18.0"), packageOf("2.19.0"), texts);

  test("put the new package in place of the one it has", () => {
    assert.deepEqual(changed.applicationPackages.map(({ fileName, fileStatus }) => [fileName, fileStatus]), [
      [packageOf("2.18.0"), "PendingDelete"],
      [packageOf("2.19.0"), "PendingUpload"],
    ]);
  });

  test("write each language's texts and keep its images", () => {
    assert.equal(changed.listings["pt-br"].baseListing.description, "novo");
    assert.equal(changed.listings["es-es"].baseListing.description, "nuevo");
    assert.deepEqual(changed.listings["en-us"].baseListing, {
      title: "Bible Planner",
      description: "new",
      images: [{ fileName: "a.png", fileStatus: "Uploaded" }],
    });
  });

  test("publish by themselves, keep who sees the app and leave out what the Partner Center fills in", () => {
    assert.equal(changed.targetPublishMode, "Immediate");
    assert.equal(changed.visibility, "Public");
    for (const field of ["id", "status", "statusDetails", "fileUploadUrl", "friendlyName"]) assert.equal(field in changed, false, field);
  });

  test("are refused when the Store has no listing in a language", () => {
    assert.throws(() => withVersion(submissionOf("2.18.0"), "a.msix", { fr: {} }), /no fr/);
  });
});

describe("What's new", () => {
  test("tells the notes for every platform, then Windows' own, and no other", () => {
    const entry = { common: ["One.", "Two."], web: ["Web."], windows: ["Windows."] };
    assert.equal(whatsNew({ "2.19.0": entry }, "2.19.0", "en"), "One.\nTwo.\nWindows.");
    assert.equal(whatsNew({ "2.19.0": { windows: ["Windows."] } }, "2.19.0", "en"), "Windows.");
  });

  test("is general when no note is for Windows", () => {
    assert.equal(whatsNew({ "2.19.0": { web: ["Web."] } }, "2.19.0", "pt"), "Correções de problemas e melhorias de desempenho.");
  });

  test("is cut at a whole note when it is too long", () => {
    const note = "a".repeat(700);
    const text = whatsNew({ "2.19.0": { common: [note, note, note] } }, "2.19.0", "es");
    assert.equal(text, `${note}\n${note}\n…y más`);
    assert.ok(text.length <= WHATS_NEW_MAX_CHARS);
  });

  test("is in English for a language with no words of its own yet", () => {
    const note = "a".repeat(1400);
    assert.equal(whatsNew({}, "2.19.0", "fr"), "Bug fixes and performance improvements.");
    assert.equal(whatsNew({ "2.19.0": { common: [note, note] } }, "2.19.0", "fr"), `${note}\n…and more`);
  });

  test("is general for a version with no note, which the fold leaves out of the files", () => {
    assert.equal(whatsNew({}, "2.19.0", "en"), "Bug fixes and performance improvements.");
  });
});

describe("what the checkout has", () => {
  let folder;
  beforeEach(() => (folder = mkdtempSync(join(tmpdir(), "microsoft-store-test-"))));
  afterEach(() => rmSync(folder, { recursive: true, force: true }));

  test("gives every language of the listing all its texts", () => {
    // A version the bundled files will always have.
    const read = readTexts("2.17.0", ROOT);
    assert.deepEqual(Object.keys(read), readdirSync(join(ROOT, LISTING_DIR)));
    for (const [tag, text] of Object.entries(read)) {
      for (const field of ["description", "shortDescription", "releaseNotes"]) assert.ok(text[field].length > 0, `${tag} ${field}`);
      for (const field of ["features", "keywords"]) assert.ok(text[field].length > 1 && text[field].every((line) => line.trim() === line && line !== ""), `${tag} ${field}`);
    }
  });

  test("finds the version's package in its folder", () => {
    mkdirSync(join(folder, "a"));
    writeFileSync(join(folder, "a", packageOf("2.19.0")), "");
    assert.equal(findPackage(folder, "2.19.0"), join(folder, "a", packageOf("2.19.0")));
    assert.throws(() => findPackage(folder, "2.20.0"), /isn't the package/);
  });

  test("is refused with no package or with two", () => {
    assert.throws(() => findPackage(folder, "2.19.0"), /0 packages/);
    for (const name of ["a.msix", "b.msix"]) writeFileSync(join(folder, name), "");
    assert.throws(() => findPackage(folder, "2.19.0"), /2 packages/);
  });
});

describe("sending a version", () => {
  const realFetch = globalThis.fetch;
  let calls;
  let store;

  beforeEach(() => {
    calls = [];
    store = { published: submissionOf("2.18.0"), pending: undefined, statuses: ["CommitStarted", "PreProcessing"], uploadStatus: 201 };
    globalThis.fetch = async (url, { method = "GET", body, headers } = {}) => {
      const answer = (content, status = 200) => new Response(JSON.stringify(content), { status });
      const path = url.replace(/^https:\/\/manage\.devcenter\.microsoft\.com\/v1\.0\/my\/applications\/9PLK9PWG0G7W/, "");
      if (url.startsWith("https://login.microsoftonline.com/tenant/oauth2/token")) return answer({ access_token: "token" });
      if (url.startsWith("https://upload.test/")) {
        calls.push(["upload", url.replace("https://upload.test/file?sig=a%2Bb&comp=", ""), body]);
        const status = store.uploadStatuses?.shift() ?? store.uploadStatus;
        if (status === "lost") throw new TypeError("fetch failed");
        return new Response("", { status });
      }
      assert.equal(headers.authorization, "Bearer token");
      calls.push([method, path, body && JSON.parse(body)]);
      if (method === "GET" && path === "") {
        return answer({
          lastPublishedApplicationSubmission: store.published && { id: "1" },
          pendingApplicationSubmission: store.pending && { id: "2" },
        });
      }
      if (path.endsWith("/status")) return answer({ status: store.statuses.length > 1 ? store.statuses.shift() : store.statuses[0], statusDetails: { errors: [{ code: "MissingFiles", details: "no file" }] } });
      if (method === "GET") return answer(path.endsWith("/2") ? store.pending : store.published);
      if (method === "POST" && path === "/submissions") return answer({ ...store.published, id: "3", status: "PendingCommit" }, 201);
      return answer({});
    };
  });
  after(() => (globalThis.fetch = realFetch));

  // Two blocks: a whole one and the rest.
  const zip = Buffer.concat([Buffer.alloc(BLOCK_BYTES, "a"), Buffer.from("the rest")]);
  const send = () =>
    submit({
      version: "2.19.0",
      packagePath: join("folder", packageOf("2.19.0")),
      texts,
      credentials: { tenantId: "tenant", clientId: "client", clientSecret: "secret" },
      wait: async () => {},
      archive: () => zip,
      say: () => {},
    });
  const made = () => calls.filter(([method]) => method !== "GET").map(([method, path]) => `${method} ${path}`);

  test("changes a copy of the published one, uploads the package and sends it to certification", async () => {
    assert.equal(await send(), "sent");
    assert.deepEqual(made(), ["POST /submissions", "PUT /submissions/3", "upload block&blockid=MDAwMDAw", "upload block&blockid=MDAwMDAx", "upload blocklist", "POST /submissions/3/commit"]);
    const [first, second, list] = calls.filter(([method]) => method === "upload").map(([, , body]) => body);
    assert.ok(Buffer.concat([first, second]).equals(zip));
    assert.match(list, /<BlockList><Latest>MDAwMDAw<\/Latest><Latest>MDAwMDAx<\/Latest><\/BlockList>$/);
  });

  test("does nothing before the first version, which goes by hand", async () => {
    store.published = undefined;
    assert.equal(await send(), "first");
    store.pending = submissionOf("2.18.0", { status: "PendingCommit" });
    assert.equal(await send(), "first");
    assert.deepEqual(made(), []);
  });

  test("does nothing for a version the Store already has, published or in certification", async () => {
    store.published = submissionOf("2.19.0");
    assert.equal(await send(), "there");
    store.published = submissionOf("2.18.0");
    store.pending = submissionOf("2.19.0", { status: "Certification" });
    assert.equal(await send(), "there");
    assert.deepEqual(made(), []);
  });

  test("waits for the Store's answer about what an earlier run sent", async () => {
    store.pending = submissionOf("2.19.0", { status: "CommitStarted" });
    assert.equal(await send(), "sent");
    store.statuses = ["CommitFailed"];
    await assert.rejects(send, /CommitFailed\)\nMissingFiles: no file/);
    assert.deepEqual(made(), []);
  });

  test("does nothing for a version sent by hand under another name, even with a submission open since", async () => {
    store.published = submissionOf("2.19.0", { applicationPackages: [{ fileName: "BiblePlanner.msix", version: "2.19.0.0", fileStatus: "Uploaded" }] });
    store.pending = submissionOf("2.18.0", { status: "PendingCommit" });
    assert.equal(await send(), "there");
    assert.deepEqual(made(), []);
  });

  test("leaves a submission of someone else's alone and stops", async () => {
    store.pending = submissionOf("2.18.0", { status: "PendingCommit" });
    await assert.rejects(send, /a submission open \(PendingCommit\)/);
    assert.deepEqual(made(), []);
  });

  test("leaves one of this version alone too, which someone may have opened by hand", async () => {
    for (const status of ["PendingCommit", "CommitFailed", "CertificationFailed"]) {
      store.pending = submissionOf("2.19.0", { status });
      await assert.rejects(send, /a submission open/);
    }
    assert.deepEqual(made(), []);
  });

  test("deletes the submission it opened when the upload fails, so the next run can start", async () => {
    store.uploadStatus = 403;
    await assert.rejects(send, /refused the package \(403\)/);
    assert.equal(made().at(-1), "DELETE /submissions/3");
  });

  test("sends a block again after a network error or the server's own", async () => {
    store.uploadStatuses = [503, "lost", 201];
    assert.equal(await send(), "sent");
    assert.deepEqual(made().filter((it) => it.startsWith("upload")), [...Array(3).fill("upload block&blockid=MDAwMDAw"), "upload block&blockid=MDAwMDAx", "upload blocklist"]);
  });

  test("gives up on a server that keeps failing, and leaves nothing open", async () => {
    store.uploadStatus = 503;
    await assert.rejects(send, /refused the package \(503\)/);
    assert.equal(made().filter((it) => it.startsWith("upload")).length, 4);
    assert.equal(made().at(-1), "DELETE /submissions/3");
  });

  test("fails with the Store's reason when it doesn't take the submission", async () => {
    store.statuses = ["CommitStarted", "CommitFailed"];
    await assert.rejects(send, /CommitFailed\)\nMissingFiles: no file/);
  });

  test("stops waiting for a Store that never answers", async () => {
    store.statuses = ["CommitStarted"];
    await assert.rejects(send, /still reading/);
  });
});

test("a version left to be sent by hand ends well and says so to the job, for the owner's message", () => {
  const folder = mkdtempSync(join(tmpdir(), "microsoft-store-test-"));
  try {
    writeFileSync(join(folder, packageOf("2.18.0")), "");
    const output = join(folder, "output");
    const script = join(ROOT, "scripts", "release", "microsoft-store.mjs");
    const printed = execFileSync(process.execPath, [script, "2.18.0", folder], {
      encoding: "utf8",
      env: { PATH: process.env.PATH, GITHUB_OUTPUT: output },
    });
    assert.match(printed, /^::warning .*2\.18\.0 wasn't sent/);
    assert.equal(readFileSync(output, "utf8"), "unsubmitted=true\n");
  } finally {
    rmSync(folder, { recursive: true, force: true });
  }
});

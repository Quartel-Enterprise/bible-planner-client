import assert from "node:assert/strict";
import { createServer } from "node:http";
import { test } from "node:test";

import { workflow } from "../ci/workflow-test-kit.mjs";
import { JOBS, messageFor, PLATFORMS, send } from "./tell-telegram.mjs";

const RUN_URL = "https://github.com/quartel/bible/actions/runs/1";
const INPUTS = { android: true, wear: true, ios: true, macos: true, windows: true, prerelease: false, track: "production", complete_android_release: true, submit_for_review: true };

/** A run whose jobs all passed, but for these. */
const run = (results = {}, { version = "2.18.0", inputs = {} } = {}) => {
  const needs = Object.fromEntries(Object.keys(JOBS).map((job) => [job, { result: "success", outputs: {} }]));
  needs.plan.outputs = version ? { display_version: version } : {};
  for (const [job, change] of Object.entries(results)) {
    needs[job] = { ...needs[job], ...(typeof change === "string" ? { result: change } : change) };
  }
  return messageFor({ needs, inputs: { ...INPUTS, ...inputs }, runUrl: RUN_URL });
};
const all = (result, jobs) => Object.fromEntries(jobs.map((job) => [job, result]));
const MAC = ["macos-build", "macos-prepare-version", "macos-upload", "macos-submit"];

test("a release that went well tells its version and platforms, in green", () => {
  assert.equal(
    run(),
    [
      "🟢 Bible Planner 2.18.0 lançado",
      "• Android",
      "• Wear OS",
      "• iOS (enviado para revisão)",
      "• macOS (enviado para revisão)",
      "• Windows (enviado para certificação)",
      "• Web",
    ].join("\n"),
  );
});

test("a skipped platform is left out and is no problem", () => {
  const text = run(all("skipped", [...MAC, "android-screenshots", "windows-app", "windows-submit"]));
  assert.match(text, /^🟢/);
  assert.doesNotMatch(text, /macOS|Windows/);
});

test("the Mac alone tells the Mac alone", () => {
  const others = Object.keys(JOBS).filter((job) => job !== "plan" && !MAC.includes(job));
  assert.equal(run(all("skipped", others)), "🟢 Bible Planner 2.18.0 lançado\n• macOS (enviado para revisão)");
});

test("a failed job is told with the platforms that went out and the run", () => {
  const text = run({ "macos-build": "failure", "macos-upload": "skipped", "macos-submit": "skipped" });
  assert.match(text, /^🔴 Problema na release: Bible Planner 2\.18\.0\n• macOS: build \(falhou\)\n\nO que saiu:\n• Android\n/);
  assert.doesNotMatch(text, /• macOS \(/);
  assert.ok(text.endsWith(RUN_URL));
});

test("a job no runner picked up, which GitHub cancels, is a problem", () => {
  assert.match(run({ "ios-submit": "cancelled" }), /^🔴.*\n• iOS: envio para revisão \(cancelado\)/);
});

test("a job that fails with its platform already out tells both", () => {
  const text = run({ "android-upload": { result: "failure", outputs: { released: "true" } }, "wear-upload": "skipped" });
  assert.match(text, /^🔴.*\n• Android: envio à Google Play \(falhou\)\n\nO que saiu:\n• Android\n/);
});

test("a platform whose upload failed isn't told as out", () => {
  const text = run({ "android-upload": { result: "failure", outputs: { released: "false" } }, "wear-upload": "skipped" });
  assert.doesNotMatch(text, /• Android\n/);
});

test("what a failure held back is told, the version main didn't get above all", () => {
  const text = run({
    "android-upload": { result: "failure", outputs: { released: "true" } },
    ...all("skipped", ["wear-upload", "finalize", "windows-submit", "site-release-notes"]),
  });
  assert.match(text, /\n• Tag e merge-back \(não rodou/);
  assert.match(text, /\nNão saiu: Wear OS, Windows\n/);
});

test("what the run didn't ask for isn't told as held back", () => {
  const skipped = all("skipped", [...MAC, "wear-build", "wear-upload", "windows-app", "windows-submit", "react", "finalize", "site-release-notes"]);
  const text = run({ ...skipped, "ios-submit": "failure" }, { inputs: { macos: false, wear: false, track: "alpha" } });
  assert.match(text, /\nNão saiu: iOS\n/);
  assert.doesNotMatch(text, /merge-back/);
});

test("a failure after the stores is a problem too", () => {
  assert.match(run({ finalize: "failure" }), /^🔴.*\n• Tag e merge-back \(falhou\)/);
});

test("a run that stops before its version says so without one", () => {
  const text = run({ ...all("skipped", Object.keys(JOBS)), plan: "failure" }, { version: "" });
  assert.match(text, /^🔴 Problema na release: Bible Planner\n• Definir a versão \(falhou\)\n\nNenhuma plataforma saiu\./);
});

test("an App Store version that ios-submit created in place of its job is no problem", () => {
  assert.match(run({ "ios-prepare-version": "failure" }), /^🟢/);
});

test("a build that was left unsubmitted isn't told as released", () => {
  const text = run({ "windows-submit": { outputs: { unsubmitted: "true" } } });
  assert.match(text, /^🟡 Release incompleta: Bible Planner 2\.18\.0\n• Windows: .*falta enviar à mão/);
  assert.doesNotMatch(text, /certificação/);
  assert.match(text, /• Android\n/);
});

test("a beta tells where it went", () => {
  const skipped = all("skipped", ["windows-app", "windows-submit", "react", "site-release-notes", ...MAC]);
  const text = run(skipped, { version: "2.18.0-beta-1", inputs: { prerelease: true } });
  assert.equal(
    text,
    "🟢 Bible Planner 2.18.0-beta-1 lançado\n• Android (faixa internal)\n• Wear OS (faixa internal)\n• iOS (TestFlight)",
  );
});

test("a test run tells its track, its draft and the missing review", () => {
  const text = run({}, { inputs: { track: "alpha", complete_android_release: false, submit_for_review: false } });
  assert.match(text, /• Android \(faixa alpha, rascunho\)/);
  assert.match(text, /• iOS \(sem enviar para revisão\)/);
});

test("a run that did nothing tells nothing", () => {
  assert.equal(run({ ...all("skipped", Object.keys(JOBS)), plan: "success" }), undefined);
});

test("the workflow's job waits for every other one, and the message has a name for each", () => {
  const text = workflow("release");
  const jobs = [...text.slice(text.indexOf("\njobs:\n")).matchAll(/^ {2}([a-z][a-z-]*):$/gm)].map(([, job]) => job);
  const others = jobs.filter((job) => job !== "tell-telegram");
  const job = text.slice(text.indexOf("\n  tell-telegram:\n"));
  const needs = [...job.slice(job.indexOf("needs:"), job.indexOf("if:")).matchAll(/^ {6}- ([a-z-]+)$/gm)].map(([, name]) => name);
  assert.ok(others.length > 10);
  assert.deepEqual(needs.toSorted(), others.toSorted());
  assert.deepEqual(Object.keys(JOBS).toSorted(), others.toSorted());
  assert.ok(PLATFORMS.every(({ job: name }) => others.includes(name)));
});

/** Sends to a Telegram of its own, which answers with these statuses, and with these bodies when given. */
const sendTo = async (statuses, bodies = []) => {
  const taken = [];
  const waits = [];
  const server = createServer(async (request, response) => {
    let body = "";
    for await (const chunk of request) body += chunk;
    taken.push({ url: request.url, body: JSON.parse(body) });
    response.writeHead(statuses[taken.length - 1]).end(bodies[taken.length - 1] ?? "{}");
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  try {
    const apiUrl = `http://127.0.0.1:${server.address().port}`;
    const wait = async (ms) => void waits.push(ms);
    const error = await send({ text: "oi", token: "a-token", chatId: "7", apiUrl, wait }).catch((it) => it);
    return { taken, error, waits };
  } finally {
    server.close();
    server.closeAllConnections();
  }
};

test("the message goes to the chat, again when Telegram fails", async () => {
  const { taken, error } = await sendTo([502, 200]);
  assert.equal(error, undefined);
  assert.equal(taken.length, 2);
  assert.equal(taken[1].url, "/bota-token/sendMessage");
  assert.equal(taken[1].body.chat_id, "7");
  assert.equal(taken[1].body.text, "oi");
});

test("a message Telegram holds back for a while is sent again after the wait it asks for", async () => {
  const { taken, error, waits } = await sendTo([429, 200], [JSON.stringify({ ok: false, parameters: { retry_after: 35 } })]);
  assert.equal(error, undefined);
  assert.equal(taken.length, 2);
  assert.deepEqual(waits, [35_000]);
});

test("a message Telegram refuses isn't sent again, and the error doesn't tell the token", async () => {
  const { taken, error } = await sendTo([401]);
  assert.equal(taken.length, 1);
  assert.match(error.message, /401/);
  assert.doesNotMatch(error.message, /a-token/);
});

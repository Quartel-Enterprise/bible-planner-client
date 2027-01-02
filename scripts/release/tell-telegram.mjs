#!/usr/bin/env node
// Tells the owner on Telegram how a release ended, through a bot of the releases' own (setup-telegram.sh).
//
//   node scripts/release/tell-telegram.mjs             sends it (release.yml's `tell-telegram` job)
//   node scripts/release/tell-telegram.mjs --dry-run   prints it
//
// Reads the results of the run's jobs from NEEDS (toJSON(needs)) and what it was started with from INPUTS (toJSON(inputs)).
// The texts are in Portuguese: one person reads them.
//
// Plain Node, no dependencies.

import { realpathSync } from "node:fs";
import { setTimeout as sleep } from "node:timers/promises";
import { fileURLToPath } from "node:url";

const RETRY_WAITS_MS = [2_000, 10_000];
const TIMEOUT_MS = 20_000;
// Within the job's 5 minutes: three tries of TIMEOUT_MS and two waits of this.
const MAX_RETRY_AFTER_MS = 60_000;

const reviewNote = ({ prerelease, submit_for_review }) => {
  if (prerelease) return "TestFlight";
  return submit_for_review ? "enviado para revisão" : "sem enviar para revisão";
};
const playNote = ({ prerelease, track, complete_android_release }) => {
  const channel = prerelease ? "internal" : track;
  const notes = [channel !== "production" && `faixa ${channel}`, !complete_android_release && "rascunho"];
  return notes.filter(Boolean).join(", ");
};

const bothPhones = ({ android, ios }) => android && ios;
const isPublic = (inputs) =>
  bothPhones(inputs) && !inputs.prerelease && inputs.track === "production" && inputs.complete_android_release && inputs.submit_for_review;

/**
 * What a release can reach, each with the job that puts it there (the others before it only prepare) and whether the run
 * asked for it, as release.yml's own conditions say: a job GitHub skipped may be one nobody picked or one that was held back.
 */
export const PLATFORMS = [
  { name: "Android", job: "android-upload", picked: ({ android }) => android, note: playNote },
  { name: "Wear OS", job: "wear-upload", picked: ({ android, wear }) => android && wear, note: playNote },
  { name: "iOS", job: "ios-submit", picked: ({ ios }) => ios, note: reviewNote },
  { name: "macOS", job: "macos-submit", picked: ({ macos }) => macos, note: reviewNote },
  { name: "Windows", job: "windows-submit", picked: (inputs) => inputs.windows && isPublic(inputs), note: () => "enviado para certificação" },
  { name: "Web", job: "react", picked: isPublic, note: () => "" },
];

/** Every job of the release, as the message calls it. */
export const JOBS = {
  plan: "Definir a versão",
  "android-build": "Android: build",
  "android-upload": "Android: envio à Google Play",
  "android-screenshots": "Android: capturas da loja",
  "wear-build": "Wear OS: build",
  "wear-upload": "Wear OS: envio à Google Play",
  "ios-build": "iOS: build",
  "ios-prepare-version": "iOS: criar a versão na App Store",
  "ios-upload": "iOS: envio à App Store",
  "ios-submit": "iOS: envio para revisão",
  "macos-build": "macOS: build",
  "macos-prepare-version": "macOS: criar a versão na App Store",
  "macos-upload": "macOS: envio à App Store",
  "macos-submit": "macOS: envio para revisão",
  "windows-app": "Windows: build",
  "windows-submit": "Windows: envio à Microsoft Store",
  react: "Web: deploy",
  finalize: "Tag e merge-back",
  "site-release-notes": "Novidades no site",
};

/** Jobs whose failure costs nothing: the platform's submit job does their work when they don't. */
const OPTIONAL = ["ios-prepare-version", "macos-prepare-version"];

/** Whether the run gets to `finalize`, which commits the version the stores took: the next release would reuse its number otherwise. */
const finalizes = (inputs) => bothPhones(inputs) && (inputs.prerelease || inputs.track === "production");

/** The message for a run, or nothing when it neither released nor failed at anything. */
export function messageFor({ needs, inputs, runUrl }) {
  // A skipped job is no problem by itself. What a failure held back is told apart, from what the run asked for.
  const problems = Object.entries(needs).filter(
    ([job, { result }]) => !OPTIONAL.includes(job) && (result === "failure" || result === "cancelled"),
  );
  // A job can fail after its platform went out, which it then says itself.
  const done = PLATFORMS.filter(({ job }) => needs[job]?.result === "success" || needs[job]?.outputs?.released === "true");
  const unsubmitted = done.filter(({ job }) => needs[job].outputs?.unsubmitted === "true");
  const released = done.filter((platform) => !unsubmitted.includes(platform));
  if (problems.length === 0 && done.length === 0) return undefined;

  const app = ["Bible Planner", needs.plan?.outputs?.display_version].filter(Boolean).join(" ");
  const releasedLines = released.map(({ name, note }) => {
    const detail = note(inputs);
    return `• ${name}${detail && ` (${detail})`}`;
  });
  const unsubmittedLines = unsubmitted.map(({ name }) => `• ${name}: o build ficou pronto, mas falta enviar à mão`);
  if (problems.length === 0 && unsubmitted.length === 0) return [`🟢 ${app} lançado`, ...releasedLines].join("\n");

  const failed = problems.length > 0;
  const problemLines = problems.map(([job, { result }]) => `• ${JOBS[job] ?? job} ${result === "cancelled" ? "(cancelado)" : "(falhou)"}`);
  const heldBack = PLATFORMS.filter((platform) => platform.picked(inputs) && !done.includes(platform)).map(({ name }) => name);
  const heldBackLines = [
    ...(done.length > 0 && needs.finalize?.result === "skipped" && finalizes(inputs) ? ["• Tag e merge-back (não rodou: a main ficou sem a versão nova)"] : []),
  ];
  const missing = releasedLines.length > 0 && heldBack.length > 0 ? ["", `Não saiu: ${heldBack.join(", ")}`] : [];
  const out = releasedLines.length > 0 ? ["", "O que saiu:", ...releasedLines] : failed ? ["", "Nenhuma plataforma saiu."] : [];
  return [
    failed ? `🔴 Problema na release: ${app}` : `🟡 Release incompleta: ${app}`,
    ...problemLines,
    ...(failed ? heldBackLines : []),
    ...unsubmittedLines,
    ...out,
    ...(failed ? missing : []),
    "",
    `Ver a release: ${runUrl}`,
  ].join("\n");
}

/**
 * Sends it, trying again when Telegram is out of reach, even after a timeout that may have delivered it: the same message
 * twice is better than a failed release nobody hears of. No error tells the address: it carries the bot's token.
 */
export async function send({ text, token, chatId, apiUrl = "https://api.telegram.org", wait = sleep }) {
  const body = JSON.stringify({ chat_id: chatId, text, link_preview_options: { is_disabled: true } });
  for (let attempt = 0; ; attempt++) {
    let failure;
    // Telegram's 429 says how long it wants: a shorter wait would only be refused again.
    let retryAfterMs = 0;
    try {
      const response = await fetch(`${apiUrl}/bot${token}/sendMessage`, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body,
        signal: AbortSignal.timeout(TIMEOUT_MS),
      });
      if (response.status === 429) {
        const seconds = Number((await response.json().catch(() => ({})))?.parameters?.retry_after);
        if (Number.isFinite(seconds) && seconds > 0) retryAfterMs = Math.min(seconds * 1_000, MAX_RETRY_AFTER_MS);
      } else {
        await response.body?.cancel();
      }
      if (response.ok) return;
      failure = `Telegram answered HTTP ${response.status}`;
      if (response.status < 500 && response.status !== 429) throw new Error(failure);
    } catch (error) {
      if (failure) throw error;
      failure = `No answer from Telegram: ${error.cause?.code ?? error.name}`;
    }
    if (attempt === RETRY_WAITS_MS.length) throw new Error(failure);
    await wait(Math.max(RETRY_WAITS_MS[attempt], retryAfterMs));
  }
}

async function main(args) {
  const { NEEDS, INPUTS, RUN_URL, TELEGRAM_BOT_TOKEN, TELEGRAM_CHAT_ID, TELEGRAM_API_URL } = process.env;
  const text = messageFor({ needs: JSON.parse(NEEDS), inputs: JSON.parse(INPUTS), runUrl: RUN_URL });
  if (!text) return console.log("Nothing was released and nothing failed: nothing to tell.");
  console.log(text);
  if (args.includes("--dry-run")) return;
  if (!TELEGRAM_BOT_TOKEN || !TELEGRAM_CHAT_ID) {
    return console.log('::warning title=Telegram::TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID is missing: nobody was told (docs/release-process.md, "The Telegram message").');
  }
  await send({ text, token: TELEGRAM_BOT_TOKEN, chatId: TELEGRAM_CHAT_ID, apiUrl: TELEGRAM_API_URL || undefined });
}

if (process.argv[1] && realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) {
  main(process.argv.slice(2)).catch((error) => {
    console.error(`::error title=Telegram::${error.message}`);
    process.exitCode = 1;
  });
}

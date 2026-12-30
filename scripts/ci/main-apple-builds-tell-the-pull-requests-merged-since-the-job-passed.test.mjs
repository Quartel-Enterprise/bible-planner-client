// The tests of main-apple-builds-tell-the-pull-requests-merged-since-the-job-passed.sh, which comments on the merged
// pull requests when a macOS job of ios-app fails on main, and of the workflow that runs it (docs/ci.md, "A break on
// main"):
// node --test scripts/ci/main-apple-builds-tell-the-pull-requests-merged-since-the-job-passed.test.mjs

import assert from "node:assert/strict";
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";

import { HERE, REPO, standIn, stepScript, workflow } from "./workflow-test-kit.mjs";

const NAME = "main-apple-builds-tell-the-pull-requests-merged-since-the-job-passed.sh";
const TELL = join(HERE, NAME);
const MAIN_APPLE_BUILDS = workflow("main-apple-builds");
const HEAD = "0123456789abcdef0123456789abcdef01234567";
const EARLIER = "89abcdef0123456789abcdef0123456789abcdef";
const EARLIEST = "456789abcdef0123456789abcdef0123456789ab";
const MERGE = "fedcba9876543210fedcba9876543210fedcba98";
const PR = 7;
const JOBS = ["xcode-build", "macos-app"];
const BUILD = "Build the app for macOS";

const passed = (name) => ({ name, conclusion: "success", runner_name: "GitHub Actions 3", steps: [] });
const failed = (name, step = BUILD) => ({ name, conclusion: "failure", runner_name: "GitHub Actions 3", steps: [{ name: "Checkout code", conclusion: "success" }, { name: step, conclusion: "failure" }] });
const untaken = (name) => ({ name, conclusion: "cancelled", runner_name: "", steps: [] });
const skipped = (name) => ({ name, conclusion: "skipped", runner_name: "", steps: [] });

const mergedAs = (number) => ({ number, merged_at: "2026-12-30T12:00:00Z", base: { ref: "main" } });
/** A pull request that holds the same commit without having merged it into main. */
const OPEN_ELSEWHERE = { number: 99, merged_at: null, base: { ref: "release" } };

let gh;
beforeEach(() => {
  gh = standIn();
});
afterEach(() => gh.remove());

/**
 * The comments made when the run of main at the head ends with these jobs. `merged` is the pull request each commit
 * merged, `comments` what each pull request already has, `before` the runs of main before this one, each with its
 * jobs, and `since` the commits after each of those runs' heads.
 */
const tell = (jobs, { merged = { [HEAD]: PR }, comments = {}, before = [], since = {} } = {}) => {
  const answers = {
    [`repos/${REPO}/actions/runs/900/attempts/2/jobs?per_page=100`]: { jobs },
    [`repos/${REPO}/actions/workflows/77/runs?branch=main&event=push&per_page=30`]: {
      workflow_runs: [{ id: 950, head_sha: "f".repeat(40) }, { id: 900, head_sha: HEAD }, ...before.map(({ id, head }) => ({ id, head_sha: head }))],
    },
  };
  for (const { id, jobs: earlier } of before) {
    answers[`repos/${REPO}/actions/runs/${id}/jobs?per_page=100`] = { jobs: earlier };
  }
  for (const [head, commits] of Object.entries(since)) {
    answers[`repos/${REPO}/compare/${head}...${HEAD}`] = { commits: commits.map((sha) => ({ sha })) };
  }
  for (const commit of [HEAD, ...Object.values(since).flat()]) {
    answers[`repos/${REPO}/commits/${commit}/pulls`] = [OPEN_ELSEWHERE, ...(merged[commit] ? [mergedAs(merged[commit])] : [])];
  }
  for (const number of Object.values(merged)) {
    answers[`repos/${REPO}/issues/${number}/comments?per_page=100`] = (comments[number] ?? []).map((body) => ({ body }));
  }
  const { status, stderr } = gh.run(TELL, answers, { HEAD_SHA: HEAD, RUN_ID: "900", RUN_ATTEMPT: "2", WORKFLOW_ID: "77" });
  assert.equal(status, 0, stderr);
  return gh.calls().filter((call) => call.startsWith("pr comment"));
};
const told = (comments) => comments.map((call) => call.split(" ").slice(0, 3).join(" "));

test("the pull request merged as the commit whose run failed is told which job and step", () => {
  const comments = tell([passed("xcode-build"), failed("macos-app")]);

  assert.deepEqual(told(comments), ["pr comment 7"]);
  assert.ok(comments[0].startsWith(`pr comment 7 --body \`main\`'s \`ios-app\` run failed in \`macos-app\`, at "${BUILD}" ([the run](https://github.com/${REPO}/actions/runs/900))`));
  assert.ok(comments[0].includes("labeled `run-apple-builds`"));
  // The marker is the body's last line, and the stand-in logs a call as it got it.
  assert.equal(gh.calls().at(-1), "<!-- main-failed: macos-app -->");
  assert.doesNotMatch(comments[0], /So did/);
});

test("a run whose jobs all passed or were skipped tells nobody, and asks nothing more", () => {
  assert.deepEqual(tell([passed("xcode-build"), passed("macos-app"), skipped("watch-app")]), []);
  assert.equal(gh.calls().length, 1);
});

test("a job no runner took is not a break", () => {
  assert.deepEqual(tell([passed("xcode-build"), untaken("macos-app")]), []);
});

test("a job its runner's timeout cancelled is a break", () => {
  const timedOut = { name: "xcode-build", conclusion: "cancelled", runner_name: "GitHub Actions 3", steps: [{ name: BUILD, conclusion: "cancelled" }] };
  const comments = tell([timedOut, passed("macos-app")]);

  assert.deepEqual(told(comments), ["pr comment 7"]);
  assert.ok(comments[0].includes(`failed in \`xcode-build\`, at "${BUILD}"`));
});

// rerun-unassigned-jobs starts on the same event and may have started the next attempt, whose jobs wait for a runner.
test("the jobs read are those of the attempt that completed", () => {
  tell([failed("macos-app")]);

  assert.equal(gh.calls()[0], `api repos/${REPO}/actions/runs/900/attempts/2/jobs?per_page=100`);
});

test("a pull request is told once per job", () => {
  assert.deepEqual(tell([failed("macos-app")], { comments: { [PR]: ["<!-- main-failed: macos-app -->"] } }), []);
  assert.deepEqual(told(tell([failed("xcode-build")], { comments: { [PR]: ["<!-- main-failed: macos-app -->"] } })), ["pr comment 7"]);
});

test("two jobs that failed are a comment each", () => {
  const comments = tell([failed("xcode-build", "Build the app and its App Store capture UI tests for the iOS simulator"), failed("macos-app")]);

  assert.deepEqual(told(comments), ["pr comment 7", "pr comment 7"]);
  assert.ok(comments[0].includes("failed in `xcode-build`"));
  assert.ok(comments[1].includes("failed in `macos-app`"));
});

test("a commit of main that no pull request merged tells nobody", () => {
  assert.deepEqual(tell([failed("macos-app")], { merged: {} }), []);
});

// A run of main stands for the pushes it replaced in the queue, and the runs before it may have ended without the
// job, or failed in it.
test("the pull requests since the last run in which the job passed are told, each with the others named", () => {
  const before = [
    { id: 850, head: EARLIER, jobs: [passed("xcode-build"), untaken("macos-app")] },
    { id: 800, head: EARLIEST, jobs: JOBS.map(passed) },
  ];
  const comments = tell([passed("xcode-build"), failed("macos-app")], { before, since: { [EARLIEST]: [EARLIER, HEAD] }, merged: { [EARLIER]: 5, [HEAD]: PR } });

  assert.deepEqual(told(comments), ["pr comment 5", "pr comment 7"]);
  assert.ok(comments[0].includes("So did #7: any of them may have broken it."));
  assert.ok(comments[1].includes("So did #5: any of them may have broken it."));
});

test("a pull request merged as several commits is told once, and named once", () => {
  const before = [{ id: 800, head: EARLIEST, jobs: JOBS.map(passed) }];
  const comments = tell([failed("macos-app")], { before, since: { [EARLIEST]: [EARLIER, "a".repeat(40), HEAD] }, merged: { [EARLIER]: 5, ["a".repeat(40)]: 5, [HEAD]: PR } });

  assert.deepEqual(told(comments), ["pr comment 5", "pr comment 7"]);
  assert.ok(comments[1].includes("So did #5: any of them may have broken it."));
});

test("a run in which the job failed too is not where it last passed", () => {
  const before = [
    { id: 850, head: EARLIER, jobs: [passed("xcode-build"), failed("macos-app")] },
    { id: 800, head: EARLIEST, jobs: JOBS.map(passed) },
  ];
  const rest = { before, since: { [EARLIEST]: [EARLIER, HEAD] }, merged: { [EARLIER]: 5, [HEAD]: PR } };

  // The earlier pull request heard of it when its own run failed.
  assert.deepEqual(told(tell([failed("macos-app")], { ...rest, comments: { 5: ["<!-- main-failed: macos-app -->"] } })), ["pr comment 7"]);
});

test("each job goes back to the last run in which it passed", () => {
  const before = [
    { id: 850, head: EARLIER, jobs: [passed("xcode-build"), untaken("macos-app")] },
    { id: 800, head: EARLIEST, jobs: JOBS.map(passed) },
  ];
  const rest = { before, since: { [EARLIER]: [HEAD], [EARLIEST]: [EARLIER, HEAD] }, merged: { [EARLIER]: 5, [HEAD]: PR } };

  // xcode-build passed at the earlier commit, so the pull request it merged is told about macos-app alone.
  assert.deepEqual(told(tell(JOBS.map((job) => failed(job)), rest)).toSorted(), ["pr comment 5", "pr comment 7", "pr comment 7"]);
});

test("a run after this one is not where the job last passed", () => {
  // The listing's first run, 950, is newer than this one and has no jobs stored: asking for them would fail the script.
  assert.deepEqual(told(tell([failed("macos-app")])), ["pr comment 7"]);
});

test("the workflow runs on a failed run of main alone, with main's own script, and checks nothing out", () => {
  assert.ok(MAIN_APPLE_BUILDS.includes("    if: >-\n      github.event.workflow_run.conclusion == 'failure' && github.event.workflow_run.event == 'push'\n      && github.event.workflow_run.head_branch == 'main'\n"));
  assert.match(MAIN_APPLE_BUILDS, /\n {4}workflows:\n {6}- ios-app\n {4}types:\n {6}- completed\n/);
  assert.match(MAIN_APPLE_BUILDS, /\n {6}actions: read\n {6}contents: read\n {6}pull-requests: write\n/);
  assert.doesNotMatch(MAIN_APPLE_BUILDS, /actions\/checkout/);
  assert.match(MAIN_APPLE_BUILDS, /\nconcurrency:\n {2}group: main-apple-builds\n {2}cancel-in-progress: false\n/);
  assert.ok(MAIN_APPLE_BUILDS.includes("          RUN_ATTEMPT: ${{ github.event.workflow_run.run_attempt }}\n"));
});

test("the workflow reads its script at its own commit and runs it", () => {
  const script = join(gh.folder, "tell.sh");
  writeFileSync(script, stepScript(MAIN_APPLE_BUILDS, "Tell the pull requests merged since the job passed"));
  const answers = {
    [`repos/${REPO}/contents/scripts/ci/${NAME}?ref=${MERGE}`]: readFileSync(TELL, "utf8"),
    [`repos/${REPO}/actions/runs/900/attempts/2/jobs?per_page=100`]: { jobs: [failed("macos-app")] },
    [`repos/${REPO}/actions/workflows/77/runs?branch=main&event=push&per_page=30`]: { workflow_runs: [{ id: 900, head_sha: HEAD }] },
    [`repos/${REPO}/commits/${HEAD}/pulls`]: [mergedAs(PR)],
    [`repos/${REPO}/issues/${PR}/comments?per_page=100`]: [],
  };

  const { status, stderr } = gh.run(script, answers, { GITHUB_SHA: MERGE, RUNNER_TEMP: gh.folder, HEAD_SHA: HEAD, RUN_ID: "900", RUN_ATTEMPT: "2", WORKFLOW_ID: "77" });

  assert.equal(status, 0, stderr);
  assert.equal(gh.calls().filter((call) => call.startsWith("pr comment 7 --body ")).length, 1);
});

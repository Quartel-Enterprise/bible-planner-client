// The tests of retry-unassigned-jobs-rerun-the-job-no-runner-took.sh, which re-runs on a schedule the macOS job of
// ios-app no runner took, on the pull requests that wait for it, and of the workflow that runs it:
// node --test scripts/ci/retry-unassigned-jobs-rerun-the-job-no-runner-took.test.mjs
//
// No test reaches GitHub: a stand-in for gh (gh-stand-in.mjs) answers each request with what the test stored for it.

import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { chmodSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";
import { fileURLToPath } from "node:url";

import { GH } from "./gh-stand-in.mjs";

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = join(HERE, "..", "..");
const NAME = "retry-unassigned-jobs-rerun-the-job-no-runner-took.sh";
const SCRIPT = join(HERE, NAME);
const WORKFLOW = readFileSync(join(ROOT, ".github", "workflows", "retry-unassigned-jobs.yml"), "utf8");
const RERUN_UNASSIGNED_JOBS = readFileSync(join(ROOT, ".github", "workflows", "rerun-unassigned-jobs.yml"), "utf8");
const IOS_APP = readFileSync(join(ROOT, ".github", "workflows", "ios-app.yml"), "utf8");

const REPO = "quartel/bible";
const OTHER_REPO = "quartel/split";
const NOW = Date.parse("2026-12-28T12:00:00Z") / 1000;
const SETTLED = "2026-12-28T11:40:00Z";
const JUST_ENDED = "2026-12-28T11:55:00Z";
const NOT_ACQUIRED = [{ message: "The job was not acquired by Runner of type hosted even after multiple attempts" }];

let folder;
beforeEach(() => {
  folder = mkdtempSync(join(tmpdir(), "retry-unassigned-jobs-"));
  mkdirSync(join(folder, "bin"));
  writeFileSync(join(folder, "bin", "gh"), GH);
  chmodSync(join(folder, "bin", "gh"), 0o755);
});
afterEach(() => rmSync(folder, { recursive: true, force: true }));

/** Runs the script against the stand-in, which answers with these. */
const run = (answers, environment = {}) => {
  writeFileSync(join(folder, "answers.json"), JSON.stringify(answers));
  return spawnSync("bash", ["-e", SCRIPT], {
    cwd: folder,
    encoding: "utf8",
    env: {
      PATH: `${join(folder, "bin")}:${process.env.PATH}`,
      GH_LOG: join(folder, "gh.log"),
      GH_ANSWERS: join(folder, "answers.json"),
      GH_REPO: REPO,
      GH_TOKEN: "a-token",
      QUEUE_REPOS: `${REPO} ${OTHER_REPO}`,
      NOW: String(NOW),
      ...environment,
    },
  });
};

/** The calls the stand-in took, one a line as gh would have got them. */
const calls = () => (existsSync(join(folder, "gh.log")) ? readFileSync(join(folder, "gh.log"), "utf8").trim().split("\n") : []);
/** The runs the script re-ran the failed jobs of. */
const rerun = () => calls().filter((call) => call.startsWith("run rerun")).map((call) => Number(call.split(" ")[2]));

// A job of ios-app as the last attempt of its run left it.
const untaken = (name) => ({ name, status: "completed", conclusion: "cancelled", runner_name: "", annotations: NOT_ACQUIRED });
const cancelledWhileItWaited = (name) => ({ name, status: "completed", conclusion: "cancelled", runner_name: null, annotations: [] });
const passed = (name) => ({ name, status: "completed", conclusion: "success", runner_name: "GitHub Actions 3" });
const skipped = (name) => ({ name, status: "completed", conclusion: "skipped", runner_name: "" });
const failed = (name) => ({ name, status: "completed", conclusion: "failure", runner_name: "GitHub Actions 3" });

// A job of a run that isn't over, as the queue shows it.
const inTheQueue = (status, label) => ({ status, labels: [label] });

/**
 * What GitHub answers. `pulls` are the open pull requests labeled merge-when-green, each with the jobs of the last
 * attempt of the newest ios-app run of its head, and `now` what it became since the pass listed it; `queue` are the
 * jobs of the repository's runs that aren't over, and `otherQueue` those of the repository it shares the runners with.
 */
const github = ({ pulls = [], queue = [], otherQueue = [] }) => {
  const settled = (run) => ({ status: "completed", conclusion: "failure", created_at: "2026-12-28T10:00:00Z", updated_at: SETTLED, ...run });
  const answers = { "pr list": [] };
  let id = 1000;
  for (const { number, run: runId = number * 100, attempt = 3, status = "completed", conclusion = "failure", ended = SETTLED, jobs = [], runs, now = {} } of pulls) {
    const head = `head-of-${number}`;
    answers["pr list"].push({ number, headRefOid: head });
    answers[`repos/${REPO}/pulls/${number}`] = { state: "open", head: { sha: head }, labels: [{ name: "chore" }, { name: "merge-when-green" }], ...now };
    answers[`repos/${REPO}/actions/runs?head_sha=${head}&event=pull_request&per_page=100`] = {
      workflow_runs: (runs ?? [
        { id: runId, path: ".github/workflows/ios-app.yml", run_attempt: attempt, status, conclusion: status === "completed" ? conclusion : null, updated_at: ended },
        { id: runId + 1, path: ".github/workflows/build-and-test.yml", run_attempt: 1, created_at: "2026-12-28T10:30:00Z" },
      ]).map(settled),
    };
    answers[`repos/${REPO}/actions/runs/${runId}/attempts/${attempt}/jobs?per_page=100`] = {
      jobs: [
        // What an earlier attempt made of a job the last one ran again: it says nothing of this one.
        ...jobs.map((job) => ({ id: 1, run_attempt: attempt - 1, ...failed(job.name) })),
        ...jobs.map(({ annotations = [], ...job }) => {
          id += 1;
          answers[`repos/${REPO}/check-runs/${id}/annotations`] = annotations;
          return { id, run_attempt: attempt, ...job };
        }),
      ],
    };
  }
  for (const [repo, jobs] of [[REPO, queue], [OTHER_REPO, otherQueue]]) {
    // The same run under both statuses, as a run whose jobs wait and run at once may be listed: it counts once.
    answers[`repos/${repo}/actions/runs?status=queued&per_page=100`] = { workflow_runs: jobs.length > 0 ? [{ id: 9000 }] : [] };
    answers[`repos/${repo}/actions/runs?status=in_progress&per_page=100`] = { workflow_runs: jobs.length > 0 ? [{ id: 9000 }] : [] };
    answers[`repos/${repo}/actions/runs/9000/jobs?per_page=100`] = { jobs };
  }
  return answers;
};

/** A pull request that waits for macos-app, which no runner took. */
const waitingFor = (number, rest = {}) => ({ number, jobs: [untaken("macos-app"), passed("xcode-build"), skipped("review-gate")], ...rest });

test("the job no runner took is re-run when the queue is quiet", () => {
  const result = run(github({ pulls: [waitingFor(7)] }));
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), [700]);
  assert.ok(calls().includes("run rerun 700 --failed"));
  assert.match(result.stdout, /::notice::No runner took macos-app of #7 .* run 700\./);
});

test("only the open pull requests labeled merge-when-green are looked at", () => {
  run(github({ pulls: [waitingFor(7)] }));
  const listing = calls().filter((call) => call.startsWith("pr list"));
  assert.equal(listing.length, 1);
  assert.match(listing[0], /--state open --label merge-when-green /);
});

test("every job no runner took is named", () => {
  const result = run(github({ pulls: [waitingFor(7, { jobs: [untaken("macos-app"), untaken("xcode-build")] })] }));
  assert.deepEqual(rerun(), [700]);
  assert.match(result.stdout, /No runner took macos-app, xcode-build of #7/);
});

test("nothing is asked about the queue when no pull request waits", () => {
  const result = run(github({}));
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), []);
  assert.deepEqual(calls().filter((call) => call.includes("status=")), []);
});

test("a run that just ended is left to rerun-unassigned-jobs", () => {
  const result = run(github({ pulls: [waitingFor(7, { ended: JUST_ENDED })] }));
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), []);
  assert.match(result.stdout, /#7: run 700 ended less than 10 minutes ago/);
});

test("a run still going is not re-run", () => {
  run(github({ pulls: [waitingFor(7, { status: "in_progress" })] }));
  assert.deepEqual(rerun(), []);
});

test("a job that failed on a runner is never re-run", () => {
  run(github({ pulls: [waitingFor(7, { jobs: [untaken("macos-app"), failed("xcode-build")] })] }));
  assert.deepEqual(rerun(), []);
});

test("a job that failed on a runner in an earlier attempt, and wasn't run again, is never re-run", () => {
  const answers = github({ pulls: [waitingFor(7, { jobs: [untaken("macos-app")] })] });
  answers[`repos/${REPO}/actions/runs/700/attempts/3/jobs?per_page=100`].jobs.push({ id: 2, run_attempt: 2, ...failed("xcode-build") });
  run(answers);
  assert.deepEqual(rerun(), []);
});

test("a job someone cancelled while it waited is not re-run", () => {
  run(github({ pulls: [waitingFor(7, { jobs: [cancelledWhileItWaited("macos-app"), passed("xcode-build")] })] }));
  assert.deepEqual(rerun(), []);
});

test("a run in which every job passed is not re-run", () => {
  run(github({ pulls: [waitingFor(7, { jobs: [passed("macos-app"), passed("xcode-build")] })] }));
  assert.deepEqual(rerun(), []);
});

test("the jobs of a run that passed, or that just ended, are not asked for", () => {
  for (const state of [{ conclusion: "success" }, { ended: JUST_ENDED }, { status: "in_progress" }]) {
    run(github({ pulls: [waitingFor(7, state)] }));
    assert.deepEqual(calls().filter((call) => call.includes("/jobs?")), [], JSON.stringify(state));
    rmSync(join(folder, "gh.log"));
  }
});

test("a head with no ios-app run is not re-run", () => {
  const runs = [{ id: 701, path: ".github/workflows/build-and-test.yml", run_attempt: 1 }];
  const result = run(github({ pulls: [waitingFor(7, { runs })] }));
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), []);
});

test("the newest ios-app run of the head is the one re-run", () => {
  const ofIosApp = (id, created_at) => ({ id, path: ".github/workflows/ios-app.yml", run_attempt: 3, created_at });
  const runs = [ofIosApp(699, "2026-12-28T09:00:00Z"), ofIosApp(700, "2026-12-28T10:00:00Z"), ofIosApp(698, "2026-12-28T08:00:00Z")];
  run(github({ pulls: [waitingFor(7, { runs })] }));
  assert.deepEqual(rerun(), [700]);

  // Two of the same second, listed newest first as GitHub does: the one with the higher id.
  rmSync(join(folder, "gh.log"));
  const sameSecond = [ofIosApp(700, "2026-12-28T10:00:00Z"), ofIosApp(699, "2026-12-28T10:00:00Z")];
  run(github({ pulls: [waitingFor(7, { runs: sameSecond })] }));
  assert.deepEqual(rerun(), [700]);
});

test("nothing is re-run while a macOS job waits for a runner", () => {
  for (const label of ["xcode-27", "macos-latest"]) {
    const result = run(github({ pulls: [waitingFor(7)], queue: [inTheQueue("queued", label)] }));
    assert.equal(result.status, 0, result.stderr);
    assert.deepEqual(rerun(), [], label);
    assert.match(result.stdout, /::notice::1 macOS job\(s\) wait for a runner/);
  }
});

test("the queue is the one of every repository that shares the runners", () => {
  const result = run(github({ pulls: [waitingFor(7)], otherQueue: [inTheQueue("queued", "macos-latest")] }));
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), []);

  run(github({ pulls: [waitingFor(7), waitingFor(8)], queue: [inTheQueue("in_progress", "xcode-27")], otherQueue: [inTheQueue("in_progress", "macos-latest")] }));
  assert.deepEqual(rerun(), []);
});

test("a job that waits for a runner of another system doesn't hold the re-run", () => {
  run(github({ pulls: [waitingFor(7)], queue: [inTheQueue("queued", "ubuntu-latest"), inTheQueue("in_progress", "windows-latest")] }));
  assert.deepEqual(rerun(), [700]);
});

test("one runner stays free of re-runs", () => {
  const pulls = [waitingFor(7), waitingFor(8), waitingFor(9)];
  const result = run(github({ pulls }));
  assert.deepEqual(rerun(), [700, 800]);
  assert.match(result.stdout, /::notice::#9 waits for macos-app, but 2 macOS job\(s\) run or were re-run/);

  rmSync(join(folder, "gh.log"));
  run(github({ pulls, queue: [inTheQueue("in_progress", "xcode-27")] }));
  assert.deepEqual(rerun(), [700]);

  rmSync(join(folder, "gh.log"));
  run(github({ pulls, queue: [inTheQueue("in_progress", "xcode-27"), inTheQueue("in_progress", "xcode-27")] }));
  assert.deepEqual(rerun(), []);
});

test("a run with more jobs than free runners waits, unless no macOS job runs at all", () => {
  const both = { jobs: [untaken("macos-app"), untaken("xcode-build")] };
  const result = run(github({ pulls: [waitingFor(7, both), waitingFor(8)], queue: [inTheQueue("in_progress", "xcode-27")] }));
  assert.deepEqual(rerun(), [800]);
  assert.match(result.stdout, /::notice::#7 waits for macos-app, xcode-build, but 1 macOS job\(s\) run or were re-run/);

  rmSync(join(folder, "gh.log"));
  const three = { jobs: [untaken("macos-app"), untaken("xcode-build"), untaken("watch-app")] };
  run(github({ pulls: [waitingFor(7, three), waitingFor(8)] }));
  assert.deepEqual(rerun(), [700]);
});

test("a pull request that moved on since the pass began is not re-run", () => {
  const moved = [
    { state: "closed" },
    { head: { sha: "a-newer-head" } },
    { labels: [{ name: "chore" }] },
  ];
  for (const now of moved) {
    const result = run(github({ pulls: [waitingFor(7, { now }), waitingFor(8)] }));
    assert.equal(result.status, 0, result.stderr);
    assert.deepEqual(rerun(), [800], JSON.stringify(now));
    assert.match(result.stdout, /#7 is no longer open, labeled and at head-of-7: not re-run\./);
    rmSync(join(folder, "gh.log"));
  }
});

test("a pull request that can't be read again is not re-run, and isn't said to have moved on", () => {
  const result = run(github({ pulls: [waitingFor(7), waitingFor(8)] }), { GH_FAILS: `repos/${REPO}/pulls/7` });
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), [800]);
  assert.match(result.stdout, /::warning::#7 could not be read again: not re-run\./);
  assert.doesNotMatch(result.stdout, /#7 is no longer open/);
});

test("the queue of another repository that can't be read is left out with a warning", () => {
  for (const request of [`repos/${OTHER_REPO}/actions/runs?status=queued&per_page=100`, `repos/${OTHER_REPO}/actions/runs/9000/jobs?per_page=100`]) {
    const result = run(github({ pulls: [waitingFor(7)], otherQueue: [inTheQueue("queued", "macos-latest")] }), { GH_FAILS: request });
    assert.equal(result.status, 0, result.stderr);
    assert.deepEqual(rerun(), [700], request);
    assert.match(result.stdout, /::warning::The macOS queue of quartel\/split could not be read/);
    rmSync(join(folder, "gh.log"));
  }
});

test("the pull requests are retried from the oldest", () => {
  run(github({ pulls: [waitingFor(9), waitingFor(7), waitingFor(8)] }));
  assert.deepEqual(rerun(), [700, 800]);
});

test("a run that can't be re-run doesn't keep the others back", () => {
  const result = run(github({ pulls: [waitingFor(7), waitingFor(8), waitingFor(9)] }), { GH_FAILS: "run rerun" });
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(rerun(), [700, 800, 900]);
  assert.match(result.stdout, /::warning::Run 700 of #7 could not be re-run\./);
});

test("a request GitHub refuses fails the script, and nothing is re-run", () => {
  const refused = [
    "pr list",
    `repos/${REPO}/actions/runs?head_sha=head-of-7&event=pull_request&per_page=100`,
    `repos/${REPO}/actions/runs/700/attempts/3/jobs?per_page=100`,
    `repos/${REPO}/check-runs/1001/annotations`,
    `repos/${REPO}/actions/runs?status=queued&per_page=100`,
    `repos/${REPO}/actions/runs?status=in_progress&per_page=100`,
    `repos/${REPO}/actions/runs/9000/jobs?per_page=100`,
  ];
  for (const request of refused) {
    const queue = [inTheQueue("in_progress", "ubuntu-latest")];
    const result = run(github({ pulls: [waitingFor(7)], queue, otherQueue: queue }), { GH_FAILS: request });
    assert.notEqual(result.status, 0, request);
    assert.deepEqual(rerun(), [], request);
    rmSync(join(folder, "gh.log"));
  }
});

test("a job no runner took is told apart the same way where it is re-run at once and where it is retried", () => {
  const wording = 'test("not acquired by Runner")';
  assert.ok(RERUN_UNASSIGNED_JOBS.includes(wording));
  assert.ok(readFileSync(SCRIPT, "utf8").includes(wording));
});

test("the labels the queue is read by are the ones the macOS jobs of ios-app run on", () => {
  const label = new RegExp(readFileSync(SCRIPT, "utf8").match(/^MACOS_LABEL='(.*)'$/m)[1]);
  const runsOn = [...IOS_APP.matchAll(/^ {4}runs-on: (.*)$/gm)].map((match) => match[1]);
  assert.deepEqual(runsOn.filter((runner) => !label.test(runner)), ["ubuntu-latest"]);
});

test("the workflow runs main's own script on a schedule and checks nothing out", () => {
  assert.match(WORKFLOW, /^on:\n {2}schedule:\n(?: {4}#.*\n)* {4}- cron: /m);
  assert.doesNotMatch(WORKFLOW, /actions\/checkout|pull_request|workflow_run/);
  assert.ok(WORKFLOW.includes(`contents/scripts/ci/${NAME}?ref=$GITHUB_SHA`));
  assert.match(WORKFLOW, /^ {10}QUEUE_REPOS: \$\{\{ github\.repository \}\} \S+\/\S+$/m);
  assert.ok(WORKFLOW.includes("permissions: {}\n"));
  assert.ok(WORKFLOW.includes("      actions: write\n      checks: read\n      contents: read\n      pull-requests: read\n"));
});

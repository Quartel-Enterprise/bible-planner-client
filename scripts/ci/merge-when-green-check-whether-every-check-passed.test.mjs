// The tests of merge-when-green.yml's "Check whether every check passed" step, which says when a labeled pull request
// is green, and of what the workflows that only run on request ask of it (docs/ci.md, "Tests off the pull request
// path"):
// node --test scripts/ci/merge-when-green-check-whether-every-check-passed.test.mjs

import assert from "node:assert/strict";
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";

import { REPO, standIn, stepScript, workflow } from "./workflow-test-kit.mjs";

const MERGE_WHEN_GREEN = workflow("merge-when-green");
const IOS_APP = workflow("ios-app");
const UI_TESTS = workflow("ui-tests");
const HEAD = "0123456789abcdef0123456789abcdef01234567";
const PR = 7;
const MAC_JOBS = ["xcode-build", "macos-app", "watch-app"];

let gh;
beforeEach(() => {
  gh = standIn();
});
afterEach(() => gh.remove());

const check = (name, workflowName, bucket = "pass") => ({ name, workflow: workflowName, bucket });
const REQUIRED = [check("check-translations", "translations"), check("duplication", "duplication"), check("build", "build-and-test")];
/** The checks ios-app leaves on a pull request without the label: every job skipped. */
const NOT_ASKED_FOR = ["changes", ...MAC_JOBS].map((job) => check(job, "ios-app", "skipping"));
/** The checks of a run the label asked for, each macOS job with this bucket. */
const askedFor = (bucket) => [check("changes", "ios-app"), ...MAC_JOBS.map((job) => check(job, "ios-app", bucket))];

/** What the step hands the next ones, for a pull request with these labels and checks, and these runs of its head. */
const everyCheckPassed = (checks, { labels = [], runs = [] } = {}) => {
  const script = join(gh.folder, "check-whether-every-check-passed.sh");
  writeFileSync(script, stepScript(MERGE_WHEN_GREEN, "Check whether every check passed"));
  writeFileSync(join(gh.folder, "output"), "");
  const [, onRequest] = MERGE_WHEN_GREEN.match(/\n {10}ON_REQUEST: (.*)\n/);
  const answers = {
    "pr list": [{ number: PR, headRefOid: HEAD }],
    "pr checks": checks,
    "pr view": { labels: ["merge-when-green", ...labels].map((name) => ({ name })) },
    [`repos/${REPO}/actions/runs?head_sha=${HEAD}&per_page=100`]: { workflow_runs: runs },
  };
  const { status, stdout, stderr } = gh.run(script, answers, {
    GITHUB_TOKEN: "another-token",
    GITHUB_OUTPUT: join(gh.folder, "output"),
    HEAD_SHA: HEAD,
    ON_REQUEST: onRequest,
    TRIGGER_RUN_ID: "0",
  });
  assert.equal(status, 0, stderr);
  const output = readFileSync(join(gh.folder, "output"), "utf8").trim();
  return { said: stdout, ...Object.fromEntries(output === "" ? [] : output.split("\n").map((line) => [line.slice(0, line.indexOf("=")), line.slice(line.indexOf("=") + 1)])) };
};

test("a pull request without the label merges with the macOS jobs skipped", () => {
  assert.equal(everyCheckPassed([...REQUIRED, ...NOT_ASKED_FOR]).pr, String(PR));
});

test("a pull request labeled run-apple-builds waits until ios-app has started on its head", () => {
  const handed = everyCheckPassed([...REQUIRED, ...NOT_ASKED_FOR], { labels: ["run-apple-builds"] });

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /#7 is labeled run-apple-builds and ios-app has not started on this head yet\./);
});

test("a pull request labeled run-ui-tests waits until ui-tests has started on its head", () => {
  const handed = everyCheckPassed([...REQUIRED, check("android", "ui-tests", "skipping")], { labels: ["run-ui-tests"] });

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /#7 is labeled run-ui-tests and ui-tests has not started on this head yet\./);
});

for (const bucket of ["pending", "fail", "cancel"]) {
  test(`a pull request labeled run-apple-builds waits for a macOS job whose check is ${bucket}`, () => {
    const handed = everyCheckPassed([...REQUIRED, ...askedFor(bucket)], { labels: ["run-apple-builds"] });

    assert.equal(handed.pr, undefined);
    assert.match(handed.said, new RegExp(`xcode-build: ${bucket}`));
  });
}

test("a pull request labeled run-apple-builds merges once its macOS jobs passed", () => {
  assert.equal(everyCheckPassed([...REQUIRED, ...askedFor("pass")], { labels: ["run-apple-builds"] }).pr, String(PR));
});

test("a labeled pull request whose change reaches no Apple app merges on the changes job alone", () => {
  const checks = [...REQUIRED, check("changes", "ios-app"), ...MAC_JOBS.map((job) => check(job, "ios-app", "skipping"))];

  assert.equal(everyCheckPassed(checks, { labels: ["run-apple-builds"] }).pr, String(PR));
});

test("a pull request labeled run-ui-tests that doesn't reach Android merges on the changes job alone", () => {
  const checks = [...REQUIRED, check("changes", "ui-tests"), check("android", "ui-tests", "skipping")];

  assert.equal(everyCheckPassed(checks, { labels: ["run-ui-tests"] }).pr, String(PR));
});

test("a run of ios-app that has not completed holds the pull request, though its checks are green so far", () => {
  const runs = [{ id: 500, status: "in_progress", name: "ios-app", path: ".github/workflows/ios-app.yml" }];
  const handed = everyCheckPassed([...REQUIRED, check("changes", "ios-app")], { labels: ["run-apple-builds"], runs });

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /#7 still has workflows running:\nios-app/);
});

// What the step counts on in the workflows it waits for.

test("each label asks for a workflow that runs on a labeled pull request, and that merge-when-green hears end", () => {
  const [, onRequest] = MERGE_WHEN_GREEN.match(/\n {10}ON_REQUEST: (.*)\n/);
  const requested = Object.fromEntries(onRequest.split(" ").map((pair) => pair.split("=")));

  assert.deepEqual(requested, { "run-ui-tests": "ui-tests", "run-apple-builds": "ios-app" });
  for (const [label, name] of Object.entries(requested)) {
    assert.ok(workflow(name).includes(`contains(github.event.pull_request.labels.*.name, '${label}')`), `${name} reads ${label}`);
    assert.ok(workflow(label).includes(`gh workflow run ${name}.yml --ref "$HEAD_REF" -f pr="$PR_NUMBER"`) || workflow(label).includes(`for workflow in ${name}.yml; do`), `${label} dispatches ${name}`);
    assert.match(MERGE_WHEN_GREEN, new RegExp(`\\n {6}- ${name}\\n`));
  }
});

test("every macOS job of ios-app is skipped on a pull request without the label", () => {
  const jobs = [...IOS_APP.matchAll(/\n {2}([\w-]+):\n((?: {4}.*\n|\n)*?) {4}runs-on: xcode-27\n/g)];

  assert.deepEqual(jobs.map(([, job]) => job).toSorted(), MAC_JOBS.toSorted());
  for (const [, job, head] of jobs) {
    assert.ok(head.includes("(github.event_name != 'pull_request' || contains(github.event.pull_request.labels.*.name, 'run-apple-builds'))"), `${job} reads the label`);
  }
});

test("a labeled pull request always gets a run of ios-app, and a dispatched one builds its merge commit", () => {
  const [, pullRequest] = IOS_APP.match(/\n {2}pull_request:\n((?: {4}.*\n)*)/);
  const checkouts = IOS_APP.split("uses: actions/checkout@v7\n").slice(1);

  // A paths filter would start no run on a push outside it, and the label would then wait for one forever.
  assert.doesNotMatch(pullRequest, /paths/);
  assert.equal(checkouts.length, 4);
  for (const checkout of checkouts) {
    assert.match(checkout, /^ {8}with:\n {10}fetch-depth: \d\n {10}ref: \$\{\{ inputs\.pr && format\('refs\/pull\/\{0\}\/merge', inputs\.pr\) \|\| '' \}\}\n/);
  }
  assert.match(UI_TESTS, /ref: \$\{\{ inputs\.pr && format\('refs\/pull\/\{0\}\/merge', inputs\.pr\) \|\| '' \}\}/);
});

test("the workflow checks nothing out and reads no script", () => {
  assert.doesNotMatch(MERGE_WHEN_GREEN, /actions\/checkout/);
  assert.doesNotMatch(MERGE_WHEN_GREEN, /scripts\/ci\//);
});

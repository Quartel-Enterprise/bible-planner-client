// The tests of merge-when-green-set-aside-the-job-no-runner-took.sh, which tells merge-when-green.yml when a pull
// request can merge without a macOS job of ios-app that no runner took, of the two scripts that speak of it afterwards,
// and of what the two workflows do with them:
// node --test scripts/ci/merge-when-green-set-aside-the-job-no-runner-took.test.mjs
//
// No test reaches GitHub: a stand-in for gh answers each request with what the test stored for it.

import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { chmodSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";
import { fileURLToPath } from "node:url";

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = join(HERE, "..", "..");
const SET_ASIDE = join(HERE, "merge-when-green-set-aside-the-job-no-runner-took.sh");
const SAY = join(HERE, "merge-when-green-say-which-job-the-pull-request-merged-without.sh");
const TELL = join(HERE, "rerun-unassigned-jobs-tell-the-pull-request-that-merged-without-the-job.sh");
const MERGE_WHEN_GREEN = readFileSync(join(ROOT, ".github", "workflows", "merge-when-green.yml"), "utf8");
const RERUN_UNASSIGNED_JOBS = readFileSync(join(ROOT, ".github", "workflows", "rerun-unassigned-jobs.yml"), "utf8");
const IOS_APP = readFileSync(join(ROOT, ".github", "workflows", "ios-app.yml"), "utf8");

const REPO = "quartel/bible";
const HEAD = "0123456789abcdef0123456789abcdef01234567";
const PR = 7;
const RUN = 500;
const SWIFT = "iosApp/iosApp/NativeScreens/Login/LoginView.swift";
const KOTLIN = "feature/login/src/commonMain/kotlin/LoginViewModel.kt";
const NOT_ACQUIRED = [{ message: "The job was not acquired by Runner of type hosted even after multiple attempts" }];

// A stand-in for gh. It logs the call, then answers from the JSON object of GH_ANSWERS: `gh api <path>` by its path,
// any other command by its first two words. `--jq` goes through jq, as gh's own filter does. A request with no answer
// stored fails, as one GitHub refuses does; any other command with none does nothing, and the log tells it was made.
const GH = [
  "#!/usr/bin/env bash",
  "printf '%s\\n' \"$*\" >> \"$GH_LOG\"",
  'key="$1 $2"',
  'filter=""',
  'args=("$@")',
  "for ((i = 0; i < ${#args[@]}; i++)); do",
  '  case "${args[i]}" in',
  "    --jq) filter=${args[i + 1]}; i=$((i + 1)) ;;",
  "    -H | --method | -f | -F | --json | --state | --label | --body) i=$((i + 1)) ;;",
  "    --*) ;;",
  '    *) if [ "$1" = api ] && [ "${args[i]}" != api ]; then key=${args[i]}; fi ;;',
  "  esac",
  "done",
  'if [[ ",${GH_FAILS:-}," == *",$key,"* ]]; then',
  '  echo "gh: $key failed" >&2',
  "  exit 1",
  "fi",
  "if ! answer=$(jq -e -c --arg key \"$key\" 'if has($key) then .[$key] else empty end' \"$GH_ANSWERS\"); then",
  '  if [ "$1" = api ]; then',
  '    echo "gh: no answer for $key" >&2',
  "    exit 1",
  "  fi",
  "  exit 0",
  "fi",
  'if [ -n "$filter" ]; then',
  '  jq -r "$filter" <<< "$answer"',
  "elif [ \"$(jq -r type <<< \"$answer\")\" = string ]; then",
  '  jq -r . <<< "$answer"',
  "else",
  "  printf '%s\\n' \"$answer\"",
  "fi",
  "",
].join("\n");

let folder;
beforeEach(() => {
  folder = mkdtempSync(join(tmpdir(), "merge-when-green-"));
  mkdirSync(join(folder, "bin"));
  writeFileSync(join(folder, "bin", "gh"), GH);
  chmodSync(join(folder, "bin", "gh"), 0o755);
});
afterEach(() => rmSync(folder, { recursive: true, force: true }));

/** Runs a script against the stand-in, which answers with these. */
const run = (script, answers, environment) => {
  writeFileSync(join(folder, "answers.json"), JSON.stringify(answers));
  return spawnSync("bash", ["-e", script], {
    cwd: ROOT,
    encoding: "utf8",
    env: {
      PATH: `${join(folder, "bin")}:${process.env.PATH}`,
      GH_LOG: join(folder, "gh.log"),
      GH_ANSWERS: join(folder, "answers.json"),
      GH_REPO: REPO,
      GH_TOKEN: "a-token",
      ...environment,
    },
  });
};

/** The calls the stand-in took, one a line as gh would have got them. */
const calls = () => (existsSync(join(folder, "gh.log")) ? readFileSync(join(folder, "gh.log"), "utf8").trim().split("\n") : []);

// A job of ios-app as an attempt of its run left it.
const untaken = (name) => ({ name, status: "completed", conclusion: "cancelled", runner_name: "", annotations: NOT_ACQUIRED });
const cancelledWhileItWaited = (name) => ({ name, status: "completed", conclusion: "cancelled", runner_name: "", annotations: [] });
const cancelledWhileItRan = (name) => ({ name, status: "completed", conclusion: "cancelled", runner_name: "GitHub Actions 3" });
const waiting = (name) => ({ name, status: "queued", conclusion: null, runner_name: null });
const running = (name) => ({ name, status: "in_progress", conclusion: null, runner_name: "GitHub Actions 3" });
const passed = (name) => ({ name, status: "completed", conclusion: "success", runner_name: "GitHub Actions 3" });
const failed = (name) => ({ name, status: "completed", conclusion: "failure", runner_name: "GitHub Actions 3" });

/** What GitHub answers about a pull request whose newest ios-app run went through these attempts. */
const github = ({ attempts, files = [SWIFT, KOTLIN], diff = "", runs }) => {
  const answers = {};
  let id = 1000;
  attempts.forEach((jobs, index) => {
    answers[`repos/${REPO}/actions/runs/${RUN}/attempts/${index + 1}/jobs?per_page=100`] = {
      jobs: jobs.map(({ annotations = [], ...job }) => {
        id += 1;
        answers[`repos/${REPO}/check-runs/${id}/annotations`] = annotations;
        return { id, run_attempt: index + 1, ...job };
      }),
    };
  });
  answers[`repos/${REPO}/actions/runs?head_sha=${HEAD}&event=pull_request&per_page=100`] = {
    workflow_runs: runs ?? [{ id: RUN, path: ".github/workflows/ios-app.yml", run_attempt: attempts.length, created_at: "2026-12-22T23:25:16Z" }],
  };
  answers[`repos/${REPO}/pulls/${PR}/files?per_page=100`] = files.map((file) => (typeof file === "string" ? { filename: file } : file));
  answers[`repos/${REPO}/pulls/${PR}`] = diff;
  return answers;
};

/** A check that didn't pass, as the workflow's step lists them. */
const unfinished = (name, bucket = "cancel", workflow = "ios-app") => ({ name, workflow, bucket });

/** The script's answer for a pull request with these checks left: the job set aside, or null. */
const setAside = (checks, answers) => {
  const { status, stdout, stderr } = run(SET_ASIDE, answers, { PR_NUMBER: String(PR), HEAD_SHA: HEAD, UNFINISHED: JSON.stringify(checks) });
  assert.equal(status, 0, stderr);
  return stdout.trim() === "" ? null : JSON.parse(stdout);
};

/** The diff of a pull request that adds these lines to this file. */
const adding = (path, ...lines) => [`diff --git a/${path} b/${path}`, `--- a/${path}`, `+++ b/${path}`, "@@ -1,2 +1,3 @@", " package bible", ...lines].join("\n");

// The job no runner took.

test("macos-app that no runner took is set aside when it is the only check left", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]] });

  assert.deepEqual(setAside([unfinished("macos-app")], answers), { job: "macos-app", run: RUN, attempts: 1 });
});

test("xcode-build that no runner took is set aside when it is the only check left", () => {
  const answers = github({ attempts: [[untaken("xcode-build"), passed("macos-app")]] });

  assert.deepEqual(setAside([unfinished("xcode-build")], answers), { job: "xcode-build", run: RUN, attempts: 1 });
});

test("a job that waits for a runner again, in a re-run, is set aside", () => {
  const answers = github({ attempts: [[untaken("xcode-build"), untaken("macos-app")], [passed("xcode-build"), untaken("macos-app")], [waiting("macos-app")]] });

  assert.deepEqual(setAside([unfinished("macos-app", "pending")], answers), { job: "macos-app", run: RUN, attempts: 2 });
});

test("an attempt that didn't run the job doesn't count", () => {
  // The second attempt re-ran review-gate alone.
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [passed("review-gate / wait for review")], [waiting("macos-app")]] });

  assert.deepEqual(setAside([unfinished("macos-app", "pending")], answers), { job: "macos-app", run: RUN, attempts: 1 });
});

test("a job in its first wait for a runner is waited for", () => {
  const answers = github({ attempts: [[passed("xcode-build"), waiting("macos-app")]] });

  assert.equal(setAside([unfinished("macos-app", "pending")], answers), null);
});

test("a job a runner took in the re-run is waited for", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [running("macos-app")]] });

  assert.equal(setAside([unfinished("macos-app", "pending")], answers), null);
});

test("a job someone cancelled while it waited is not one no runner took", () => {
  const answers = github({ attempts: [[passed("xcode-build"), cancelledWhileItWaited("macos-app")]] });

  assert.equal(setAside([unfinished("macos-app")], answers), null);
});

test("a job cancelled while it ran is not one no runner took", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [cancelledWhileItRan("macos-app")]] });

  assert.equal(setAside([unfinished("macos-app")], answers), null);
});

// rerun-unassigned-jobs re-runs every failed job of the run, the one that failed on a runner too.
test("a job that failed on a runner is waited for, though its re-run found none", () => {
  const answers = github({ attempts: [[untaken("xcode-build"), failed("macos-app")], [passed("xcode-build"), untaken("macos-app")]] });

  assert.equal(setAside([unfinished("macos-app")], answers), null);
});

test("a job that failed on a runner is waited for, though it waits for one again", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [failed("macos-app")], [waiting("macos-app")]] });

  assert.equal(setAside([unfinished("macos-app", "pending")], answers), null);
});

test("a job that passed on a runner is set aside when a re-run of the whole run finds none", () => {
  const answers = github({ attempts: [[passed("xcode-build"), failed("macos-app")], [passed("macos-app")], [passed("xcode-build"), untaken("macos-app")]] });

  assert.deepEqual(setAside([unfinished("macos-app")], answers), { job: "macos-app", run: RUN, attempts: 1 });
});

test("the newest ios-app run of the head is the one read", () => {
  const runs = [
    { id: RUN, path: ".github/workflows/ios-app.yml", run_attempt: 1, created_at: "2026-12-22T23:40:00Z" },
    { id: 400, path: ".github/workflows/ios-app.yml", run_attempt: 1, created_at: "2026-12-22T23:25:00Z" },
    { id: 900, path: ".github/workflows/build-and-test.yml", run_attempt: 1, created_at: "2026-12-22T23:50:00Z" },
  ];
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]], runs });

  assert.deepEqual(setAside([unfinished("macos-app")], answers), { job: "macos-app", run: RUN, attempts: 1 });
});

test("a head with no ios-app run sets nothing aside", () => {
  const answers = github({ attempts: [], runs: [] });

  assert.equal(setAside([unfinished("macos-app")], answers), null);
});

// What else is unfinished.

for (const [title, checks] of [
  ["both macOS jobs", [unfinished("xcode-build"), unfinished("macos-app")]],
  ["another check next to the job", [unfinished("macos-app"), unfinished("build", "pending", "build-and-test")]],
  ["a check of another workflow", [unfinished("build", "cancel", "build-and-test")]],
  ["a job of ios-app that needs no Mac", [unfinished("changes")]],
  ["a job that ran and failed", [unfinished("macos-app", "fail")]],
  ["nothing", []],
]) {
  test(`${title} unfinished sets nothing aside, and asks GitHub nothing`, () => {
    const answers = github({ attempts: [[untaken("xcode-build"), untaken("macos-app")]] });

    assert.equal(setAside(checks, answers), null);
    assert.deepEqual(calls(), []);
  });
}

// What the pull request changes.

for (const file of [
  ".github/workflows/ios-app.yml",
  ".github/actions/gradle/action.yml",
  ".github/actions/select-xcode/action.yml",
  "scripts/ci/ios-app-look-at-what-the-change-reaches.sh",
  "iosApp/iosApp.xcodeproj/project.pbxproj",
  "gradle/libs.versions.toml",
]) {
  for (const job of ["xcode-build", "macos-app"]) {
    test(`${job} is waited for on a change to ${file}`, () => {
      const other = job === "macos-app" ? "xcode-build" : "macos-app";
      const answers = github({ attempts: [[untaken(job), passed(other)]], files: [SWIFT, file] });

      assert.equal(setAside([unfinished(job)], answers), null);
    });
  }
}

for (const file of [
  "core/provider/billing/src/macosMain/kotlin/MacBilling.kt",
  "core/provider/billing/src/macosTest/kotlin/MacBillingTest.kt",
  "shared/src/macosArm64Main/kotlin/Mac.kt",
  "core/image/src/appleTest/kotlin/AppleImageSizeReaderTest.kt",
  "iosApp/macosApp/MacApp.swift",
  { filename: "core/model/src/appleMain/kotlin/Clock.kt", previous_filename: "core/model/src/macosMain/kotlin/Clock.kt" },
]) {
  const name = typeof file === "string" ? file : `a file moved out of ${file.previous_filename}`;

  test(`macos-app is waited for on a change to ${name}`, () => {
    const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]], files: [SWIFT, file] });

    assert.equal(setAside([unfinished("macos-app")], answers), null);
  });

  test(`xcode-build is not waited for on a change to ${name}`, () => {
    const answers = github({ attempts: [[untaken("xcode-build"), passed("macos-app")]], files: [SWIFT, file] });

    assert.deepEqual(setAside([unfinished("xcode-build")], answers), { job: "xcode-build", run: RUN, attempts: 1 });
  });
}

for (const file of [
  "core/date/src/iosMain/kotlin/ObserveSystemTimeZone.ios.kt",
  "shared/src/iosSimulatorArm64Main/kotlin/Simulator.kt",
  "iosApp/BibleDownloadWidget/BibleDownloadWidget.swift",
  "iosApp/iosAppStoreScreenshots/Captures.swift",
  "iosApp/iosApp/iOSApp.swift",
  "iosApp/iosApp/NativeScreens/NativeSheetPresenter.swift",
  { filename: "iosApp/iosApp/NativeScreens/Notice.swift", previous_filename: "iosApp/iosApp/NativeScreens/NativeNotice.swift" },
]) {
  const name = typeof file === "string" ? file : `a file moved out of ${file.previous_filename}`;

  test(`xcode-build is waited for on a change to ${name}`, () => {
    const answers = github({ attempts: [[untaken("xcode-build"), passed("macos-app")]], files: [KOTLIN, file] });

    assert.equal(setAside([unfinished("xcode-build")], answers), null);
  });

  test(`macos-app is not waited for on a change to ${name}`, () => {
    const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]], files: [KOTLIN, file] });

    assert.deepEqual(setAside([unfinished("macos-app")], answers), { job: "macos-app", run: RUN, attempts: 1 });
  });
}

test("xcode-build is set aside on a file of the iOS app the Mac compiles too, whatever its name starts with", () => {
  const answers = github({ attempts: [[untaken("xcode-build"), passed("macos-app")]], files: ["iosApp/iosApp/NativeScreens/Login/iOSApp.swift", SWIFT] });

  assert.deepEqual(setAside([unfinished("xcode-build")], answers), { job: "xcode-build", run: RUN, attempts: 1 });
});

test("the files xcode-build alone compiles are the ones the Mac's target leaves out", () => {
  const project = readFileSync(join(ROOT, "iosApp", "iosApp.xcodeproj", "project.pbxproj"), "utf8");
  const leftOut = project.match(/\/\* Exceptions for "iosApp" folder in "macosApp" target \*\/ = \{[^}]*?membershipExceptions = \(([^)]*)\);/)[1];
  const ofProject = leftOut.split(",").map((file) => file.trim().replaceAll('"', "")).filter((file) => file !== "");
  const ofScript = readFileSync(SET_ASIDE, "utf8").match(/\nios_alone_files='([^']*)'\n/)[1].split("\n");

  assert.ok(ofProject.length > 0);
  assert.deepEqual(ofScript.toSorted(), ofProject.toSorted());
});

for (const line of [
  "+expect fun platformName(): String",
  "+internal expect class PhotoSizeReader",
  "+    expect val isMac: Boolean",
  "+@Suppress(\"unused\") expect object Clock",
  "+public expect suspend fun load(): Verse",
  "+expect\tfun tabbed(): Unit",
  "-expect fun platformName(): String",
  // A parameter of a declaration over several lines, and a member of a class: the line with `expect` stays.
  " expect fun createDataStore(\n+    name: String,",
  "+    val model: String",
]) {
  // The last line is a member of the class git names after the hunk's @@.
  const diff = adding(KOTLIN, line).replace("@@ -1,2 +1,3 @@", line.includes("model") ? "@@ -1,2 +1,3 @@ internal expect class DeviceInfoProvider() {" : "@@ -1,2 +1,3 @@");

  for (const job of ["xcode-build", "macos-app"]) {
    test(`${job} is waited for on a change to an expect: ${line.trim().split("\n").at(-1)}`, () => {
      const other = job === "macos-app" ? "xcode-build" : "macos-app";
      const answers = github({ attempts: [[untaken(job), passed(other)]], diff });

      assert.equal(setAside([unfinished(job)], answers), null);
    });
  }
}

for (const [title, diff] of [
  ["a change away from every expect", adding(KOTLIN, "+val name = \"Bible\"")],
  ["an expect in a line before the first hunk", `diff --git a/${KOTLIN} b/${KOTLIN}\n--- a/expect fun.kt\n+++ b/expect fun.kt\n@@ -1 +1 @@\n package bible`],
  ["an actual", adding(KOTLIN, "+actual fun platformName(): String = \"mac\"")],
  ["a call to kotlin.test's expect", adding(KOTLIN, "+        expect(4) { 2 + 2 }")],
  ["a name that only starts or ends with it", adding(KOTLIN, "+val expected = unexpect fun")],
  ["the word in a file that is not Kotlin", adding("docs/ci.md", "+we expect fun here")],
]) {
  test(`macos-app is set aside with ${title}`, () => {
    const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]], diff });

    assert.deepEqual(setAside([unfinished("macos-app")], answers), { job: "macos-app", run: RUN, attempts: 1 });
  });
}

// What GitHub doesn't answer.

test("a pull request that lists no file sets nothing aside", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]], files: [] });

  assert.equal(setAside([unfinished("macos-app")], answers), null);
});

for (const [title, lost] of [
  ["the runs of the head", `repos/${REPO}/actions/runs?head_sha=${HEAD}&event=pull_request&per_page=100`],
  ["the jobs of an attempt", `repos/${REPO}/actions/runs/${RUN}/attempts/1/jobs?per_page=100`],
  ["the job's annotations", `repos/${REPO}/check-runs/1002/annotations`],
  ["the pull request's files", `repos/${REPO}/pulls/${PR}/files?per_page=100`],
  ["the pull request's diff", `repos/${REPO}/pulls/${PR}`],
]) {
  test(`a request for ${title} that fails answers nothing, and says so`, () => {
    const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]] });
    delete answers[lost];

    const { status, stdout } = run(SET_ASIDE, answers, { PR_NUMBER: String(PR), HEAD_SHA: HEAD, UNFINISHED: JSON.stringify([unfinished("macos-app")]) });

    assert.notEqual(status, 0);
    assert.equal(stdout, "");
  });
}

// What the workflows do with the answer.

/** The script of the workflow's step of this name, as the runner would run it. */
const stepScript = (workflow, name) => {
  const lines = workflow.split("\n");
  const step = lines.findIndex((line) => line.trim() === `- name: ${name}`);
  const run = lines.findIndex((line, index) => index > step && /^\s+run: \|\s*$/.test(line));
  assert.ok(step >= 0 && run > step, `${name} has a script`);
  assert.equal(lines.slice(step + 1, run).filter((line) => /^\s+- /.test(line)).length, 0, `${name} has a script of its own`);
  const indent = lines[run].search(/\S/);
  const script = [];
  for (const line of lines.slice(run + 1)) {
    if (line.trim() !== "" && line.search(/\S/) <= indent) break;
    script.push(line.slice(indent + 2));
  }
  return script.join("\n");
};

const check = (name, workflow, bucket = "pass") => ({ name, workflow, bucket });
const GREEN = [check("check-translations", "translations"), check("duplication", "duplication"), check("build", "build-and-test"), check("xcode-build", "ios-app")];

/** What merge-when-green's first step hands the next ones, for a labeled pull request with these checks. */
const everyCheckPassed = (checks, answers, runs = []) => {
  const script = join(folder, "check-whether-every-check-passed.sh");
  writeFileSync(script, stepScript(MERGE_WHEN_GREEN, "Check whether every check passed"));
  writeFileSync(join(folder, "output"), "");
  const all = {
    ...answers,
    "pr list": [{ number: PR, headRefOid: HEAD }],
    "pr checks": checks,
    "pr view": { labels: [{ name: "merge-when-green" }] },
    [`repos/${REPO}/actions/runs?head_sha=${HEAD}&per_page=100`]: { workflow_runs: runs },
  };
  const { status, stdout, stderr } = run(script, all, { GITHUB_TOKEN: "another-token", HEAD_SHA: HEAD, TRIGGER_RUN_ID: "0", GITHUB_OUTPUT: join(folder, "output") });
  assert.equal(status, 0, stderr);
  const output = readFileSync(join(folder, "output"), "utf8").trim();
  return { said: stdout, ...Object.fromEntries(output === "" ? [] : output.split("\n").map((line) => [line.slice(0, line.indexOf("=")), line.slice(line.indexOf("=") + 1)])) };
};

test("the workflow merges a pull request whose only check left is a job no runner took", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]] });

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], answers);

  assert.equal(handed.pr, String(PR));
  assert.deepEqual(JSON.parse(handed.set_aside), { job: "macos-app", run: RUN, attempts: 1 });
});

test("the workflow doesn't wait for the run the job waits in again", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [waiting("macos-app")]] });
  const runs = [{ id: RUN, status: "queued", path: ".github/workflows/ios-app.yml", name: "ios-app" }];

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "pending")], answers, runs);

  assert.equal(handed.pr, String(PR));
  assert.deepEqual(JSON.parse(handed.set_aside), { job: "macos-app", run: RUN, attempts: 1 });
});

test("the workflow still waits for another run of the head", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]] });
  const runs = [{ id: 900, status: "in_progress", path: ".github/workflows/build-and-test.yml", name: "build-and-test" }];

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], answers, runs);

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /still has workflows running/);
});

test("the workflow waits for a job it can't set aside", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]], files: [SWIFT, "iosApp/macosApp/MacApp.swift"] });

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], answers);

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /not green yet:\nmacos-app: cancel/);
});

test("the workflow waits when it can't tell, and says so", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")]] });
  delete answers[`repos/${REPO}/pulls/${PR}/files?per_page=100`];

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], answers);

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /::warning::Could not tell whether #7 waits for a job no runner took\./);
});

test("the workflow merges a green pull request as before, with nothing set aside", () => {
  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app")], {});

  assert.deepEqual({ pr: handed.pr, held: handed.held, set_aside: handed.set_aside }, { pr: String(PR), held: "0", set_aside: "" });
  assert.deepEqual(calls().filter((call) => call.includes("event=pull_request")), []);
});

test("the workflow reads the scripts without a credential, and the answer only after a merge", () => {
  const checkout = /\n {6}- name: Checkout the scripts\n {8}uses: actions\/checkout@v\d+\n {8}with:\n {10}fetch-depth: 1\n {10}persist-credentials: false\n {10}sparse-checkout: scripts\/ci\n/;
  const say = "      - name: Say which job the pull request merged without\n        if: steps.merge.outcome == 'success' && steps.green.outputs.set_aside != ''\n";

  assert.ok(MERGE_WHEN_GREEN.search(checkout) > 0 && MERGE_WHEN_GREEN.search(checkout) < MERGE_WHEN_GREEN.indexOf("- name: Check whether every check passed"));
  assert.ok(MERGE_WHEN_GREEN.indexOf(say) > MERGE_WHEN_GREEN.indexOf("      - name: Merge the pull request\n        id: merge\n"));
  assert.match(MERGE_WHEN_GREEN, /\n {6}actions: write\n {6}checks: read\n {6}contents: read\n {6}pull-requests: write\n/);
});

test("the jobs set aside are the ones ios-app runs on a Mac", () => {
  const onAMac = [...IOS_APP.matchAll(/\n {2}([\w-]+):\n(?: {4}.*\n)*? {4}runs-on: xcode-27\n/g)].map(([, job]) => job);
  const named = [...readFileSync(SET_ASIDE, "utf8").matchAll(/\.\[0\]\.name == "([\w-]+)"/g)].map(([, job]) => job);

  assert.ok(onAMac.length > 0);
  assert.deepEqual(named.toSorted(), onAMac.toSorted());
});

// What is said afterwards.

test("the merged pull request is told which job it merged without, and the run is cancelled first", () => {
  const { status, stderr } = run(SAY, {}, { PR_NUMBER: String(PR), SET_ASIDE: JSON.stringify({ job: "macos-app", run: RUN, attempts: 2 }) });

  assert.equal(status, 0, stderr);
  const [cancel, comment] = calls();
  assert.equal(cancel, `run cancel ${RUN}`);
  assert.match(comment, /^pr comment 7 --body Merged without `macos-app`: it waited for a macOS runner 2 times and none took it/);
  assert.match(readFileSync(join(folder, "gh.log"), "utf8"), /\n\n<!-- merged-without: macos-app -->\n$/);
});

test("a run that can't be cancelled doesn't keep the comment back", () => {
  const { status, stderr } = run(SAY, {}, { PR_NUMBER: String(PR), SET_ASIDE: JSON.stringify({ job: "xcode-build", run: RUN, attempts: 1 }), GH_FAILS: "run cancel" });

  assert.equal(status, 0, stderr);
  assert.match(calls()[1], /^pr comment 7 --body Merged without `xcode-build`: it waited for a macOS runner once and none took it/);
});

const MERGED_WITHOUT_MACOS_APP = "Merged without `macos-app`.\n\n<!-- merged-without: macos-app -->";
const EARLIER = "89abcdef0123456789abcdef0123456789abcdef";

/**
 * The comments made when the run of main at the head ends without these jobs. `merged` is the pull request each commit
 * merged, `comments` what each pull request already has, `before` the runs of main before this one and `since` the
 * commits after the last of them that ran to its end.
 */
const tell = (jobs, { merged = { [HEAD]: PR }, comments = {}, before = [], since = [] } = {}) => {
  const answers = {
    [`repos/${REPO}/actions/workflows/77/runs?branch=main&event=push&per_page=100`]: {
      workflow_runs: [{ id: 900, head_sha: HEAD, status: "completed", conclusion: "failure" }, ...before],
    },
  };
  const ranToItsEnd = before.find((run) => run.conclusion !== "cancelled");
  if (ranToItsEnd) answers[`repos/${REPO}/compare/${ranToItsEnd.head_sha}...${HEAD}`] = { commits: since.map((sha) => ({ sha })) };
  for (const commit of [HEAD, ...since]) {
    answers[`repos/${REPO}/commits/${commit}/pulls`] = merged[commit] ? [{ number: merged[commit] }] : [];
  }
  for (const number of Object.values(merged)) {
    answers[`repos/${REPO}/issues/${number}/comments?per_page=100`] = (comments[number] ?? []).map((body) => ({ body }));
  }
  const { status, stderr } = run(TELL, answers, { HEAD_SHA: HEAD, RUN_ID: "900", WORKFLOW_ID: "77", JOBS: jobs });
  assert.equal(status, 0, stderr);
  return calls().filter((call) => call.startsWith("pr comment"));
};

test("a pull request that merged without the job is told main's run ended without it too", () => {
  const told = tell("xcode-build, macos-app", { comments: { [PR]: [MERGED_WITHOUT_MACOS_APP] } });

  assert.equal(told.length, 1);
  assert.match(told[0], /^pr comment 7 --body `main`'s `ios-app` run that stood for this merge ended without `macos-app` too/);
});

test("a pull request that merged with every job is told nothing", () => {
  assert.deepEqual(tell("macos-app", { comments: { [PR]: ["Looks good to me."] } }), []);
});

test("a pull request that merged without another job is told nothing", () => {
  assert.deepEqual(tell("xcode-build", { comments: { [PR]: [MERGED_WITHOUT_MACOS_APP] } }), []);
});

test("a pull request is told once per run", () => {
  assert.deepEqual(tell("macos-app", { comments: { [PR]: [MERGED_WITHOUT_MACOS_APP, "<!-- main-ran-without: macos-app 900 -->"] } }), []);
});

test("a commit of main that no pull request merged tells nobody", () => {
  assert.deepEqual(tell("macos-app", { merged: {} }), []);
});

// A run of main stands for the pushes it replaced in the queue, whose own runs ended cancelled.
test("the pull requests of the pushes the run replaced are told too", () => {
  const before = [
    { id: 850, head_sha: EARLIER, status: "completed", conclusion: "cancelled" },
    { id: 800, head_sha: "f".repeat(40), status: "completed", conclusion: "success" },
    { id: 700, head_sha: "e".repeat(40), status: "completed", conclusion: "failure" },
  ];

  const told = tell("macos-app", { before, since: [EARLIER, HEAD], merged: { [EARLIER]: 5, [HEAD]: PR }, comments: { 5: [MERGED_WITHOUT_MACOS_APP] } });

  assert.equal(told.length, 1);
  assert.match(told[0], /^pr comment 5 --body /);
  assert.ok(calls().some((call) => call === `api repos/${REPO}/compare/${"f".repeat(40)}...${HEAD}`));
});

test("a run of main that follows one that ran to its end reads its own commit alone", () => {
  const before = [{ id: 800, head_sha: EARLIER, status: "completed", conclusion: "failure" }];

  const told = tell("macos-app", { before, since: [HEAD], comments: { [PR]: [MERGED_WITHOUT_MACOS_APP] } });

  assert.equal(told.length, 1);
  assert.deepEqual(calls().filter((call) => call.includes("/pulls")), [`api repos/${REPO}/commits/${HEAD}/pulls`]);
});

test("main's run tells the pull request only once no re-run is left, and with main's own scripts", () => {
  const condition = "        if: steps.rerun.outputs.left != '' && github.event.workflow_run.event == 'push'\n";
  const gaveUp = '          if [ "$retries" -ge 2 ]; then\n            echo "::notice::No runner picked up $unassigned, after $retries re-runs for it: not re-run again."\n            echo "left=$unassigned" >> "$GITHUB_OUTPUT"\n            exit 0\n          fi\n';

  assert.ok(RERUN_UNASSIGNED_JOBS.includes(gaveUp));
  assert.equal(RERUN_UNASSIGNED_JOBS.split("left=").length - 1, 1);
  assert.ok(RERUN_UNASSIGNED_JOBS.includes(`      - name: Checkout the scripts\n${condition}        uses: actions/checkout@v`));
  assert.ok(RERUN_UNASSIGNED_JOBS.includes(`      - name: Tell the pull request that merged without the job\n${condition}`));
});

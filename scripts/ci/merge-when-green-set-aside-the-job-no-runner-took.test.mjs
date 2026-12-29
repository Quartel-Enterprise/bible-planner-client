// The tests of merge-when-green-set-aside-the-job-no-runner-took.sh, which tells merge-when-green.yml when a pull
// request can merge without a macOS job of ios-app that no runner took, of the two scripts that speak of it afterwards,
// and of what the two workflows do with them:
// node --test scripts/ci/merge-when-green-set-aside-the-job-no-runner-took.test.mjs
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
const SET_ASIDE = join(HERE, "merge-when-green-set-aside-the-job-no-runner-took.sh");
const SAY = join(HERE, "merge-when-green-say-which-job-the-pull-request-merged-without.sh");
const TELL = join(HERE, "rerun-unassigned-jobs-tell-the-pull-request-that-merged-without-the-job.sh");
const MERGE_WHEN_GREEN = readFileSync(join(ROOT, ".github", "workflows", "merge-when-green.yml"), "utf8");
const RERUN_UNASSIGNED_JOBS = readFileSync(join(ROOT, ".github", "workflows", "rerun-unassigned-jobs.yml"), "utf8");
const IOS_APP = readFileSync(join(ROOT, ".github", "workflows", "ios-app.yml"), "utf8");

const REPO = "quartel/bible";
const HEAD = "0123456789abcdef0123456789abcdef01234567";
const MERGE = "fedcba9876543210fedcba9876543210fedcba98";
const PR = 7;
const RUN = 500;
const SWIFT = "iosApp/iosApp/NativeScreens/Login/LoginView.swift";
const KOTLIN = "feature/login/src/commonMain/kotlin/LoginViewModel.kt";
const NOT_ACQUIRED = [{ message: "The job was not acquired by Runner of type hosted even after multiple attempts" }];
const JOBS = ["xcode-build", "macos-app"];
const other = (job) => (job === "macos-app" ? "xcode-build" : "macos-app");
// The part of an Xcode project that says which files of the iOS app's folder each target leaves out.
const PROJECT = [
  "/* Begin PBXFileSystemSynchronizedBuildFileExceptionSet section */",
  '\t\tAAA /* Exceptions for "iosApp" folder in "iosApp" target */ = {',
  "\t\t\tisa = PBXFileSystemSynchronizedBuildFileExceptionSet;",
  "\t\t\tmembershipExceptions = (",
  "\t\t\t\tInfo.plist,",
  "\t\t\t);",
  "\t\t\ttarget = BBB /* iosApp */;",
  "\t\t};",
  '\t\tCCC /* Exceptions for "iosApp" folder in "macosApp" target */ = {',
  "\t\t\tisa = PBXFileSystemSynchronizedBuildFileExceptionSet;",
  "\t\t\tmembershipExceptions = (",
  "\t\t\t\tContentView.swift,",
  '\t\t\t\t"GoogleService-Info.plist",',
  "\t\t\t\tNativeScreens/NativeSheetPresenter.swift,",
  "\t\t\t\tiOSApp.swift,",
  "\t\t\t);",
  "\t\t\ttarget = DDD /* macosApp */;",
  "\t\t};",
  '\t\tEEE /* Exceptions for "macosApp" folder in "macosApp" target */ = {',
  "\t\t\tmembershipExceptions = (",
  "\t\t\t\tmacosApp.entitlements,",
  "\t\t\t);",
  "\t\t};",
  "/* End PBXFileSystemSynchronizedBuildFileExceptionSet section */",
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
    cwd: folder,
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

/** The path of a file as the head of the pull request has it. */
const atTheHead = (path) => `repos/${REPO}/contents/${path}?ref=${HEAD}`;

/**
 * What GitHub answers about a pull request whose newest ios-app run went through these attempts. `files` is what it
 * changes, `diff` how, and `contents` the files of its head by their path.
 */
const github = ({ attempts, files = [SWIFT, KOTLIN], diff = "", contents = {}, runs }) => {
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
  for (const [path, text] of Object.entries({ "iosApp/iosApp.xcodeproj/project.pbxproj": PROJECT, ...contents })) {
    answers[atTheHead(path)] = text;
  }
  return answers;
};

/** A pull request whose only unfinished job found no runner, once. */
const withoutARunner = (job, rest = {}) => github({ attempts: [[untaken(job), passed(other(job))]], ...rest });

/** A check that didn't pass, as the workflow's step lists them. */
const unfinished = (name, bucket = "cancel", workflow = "ios-app") => ({ name, workflow, bucket });

/** The script's answer for one job set aside. */
const aside = (job, attempts = 1) => ({ jobs: [{ name: job, attempts }], run: RUN });

const environment = (checks) => ({ PR_NUMBER: String(PR), HEAD_SHA: HEAD, UNFINISHED: JSON.stringify(checks) });

/** The script's answer for a pull request with these checks left: the job set aside, or null. */
const setAside = (checks, answers) => {
  const { status, stdout, stderr } = run(SET_ASIDE, answers, environment(checks));
  assert.equal(status, 0, stderr);
  return stdout.trim() === "" ? null : JSON.parse(stdout);
};

/** The script's answer for a job that found no runner once: whether the pull request merges without it. */
const merges = (job, rest) => setAside([unfinished(job)], withoutARunner(job, rest)) !== null;

/** The diff of a pull request that adds these lines to this file. */
const adding = (path, ...lines) => [`diff --git a/${path} b/${path}`, `--- a/${path}`, `+++ b/${path}`, "@@ -1,2 +1,3 @@", " package bible", ...lines].join("\n");

// The job no runner took.

for (const job of JOBS) {
  test(`${job} that no runner took is set aside when it is the only check left`, () => {
    assert.deepEqual(setAside([unfinished(job)], withoutARunner(job)), aside(job));
  });
}

test("a job that waits for a runner again, in a re-run, is set aside", () => {
  const answers = github({ attempts: [[untaken("xcode-build"), untaken("macos-app")], [passed("xcode-build"), untaken("macos-app")], [waiting("macos-app")]] });

  assert.deepEqual(setAside([unfinished("macos-app", "pending")], answers), aside("macos-app", 2));
});

test("an attempt that didn't run the job doesn't count", () => {
  // The second attempt re-ran review-gate alone.
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [passed("review-gate / wait for review")], [waiting("macos-app")]] });

  assert.deepEqual(setAside([unfinished("macos-app", "pending")], answers), aside("macos-app"));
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

  assert.deepEqual(setAside([unfinished("macos-app")], answers), aside("macos-app"));
});

test("the newest ios-app run of the head is the one read", () => {
  const runs = [
    { id: RUN, path: ".github/workflows/ios-app.yml", run_attempt: 1, created_at: "2026-12-22T23:40:00Z" },
    { id: 400, path: ".github/workflows/ios-app.yml", run_attempt: 1, created_at: "2026-12-22T23:25:00Z" },
    { id: 900, path: ".github/workflows/build-and-test.yml", run_attempt: 1, created_at: "2026-12-22T23:50:00Z" },
  ];

  assert.deepEqual(setAside([unfinished("macos-app")], withoutARunner("macos-app", { runs })), aside("macos-app"));
});

test("a head with no ios-app run sets nothing aside", () => {
  assert.equal(setAside([unfinished("macos-app")], github({ attempts: [], runs: [] })), null);
});

// What else is unfinished.

for (const [title, checks] of [
  ["both macOS jobs", [unfinished("xcode-build"), unfinished("macos-app")]],
  ["another check next to the job", [unfinished("macos-app"), unfinished("build", "pending", "build-and-test")]],
  ["a check of another workflow", [unfinished("build", "cancel", "build-and-test")]],
  ["a job of ios-app that needs no Mac", [unfinished("changes")]],
  ["xcode-build next to the watch app's job", [unfinished("xcode-build"), unfinished("watch-app")]],
  ["all three macOS jobs", [unfinished("xcode-build"), unfinished("macos-app"), unfinished("watch-app")]],
  ["a job that ran and failed", [unfinished("macos-app", "fail")]],
  ["nothing", []],
]) {
  test(`${title} unfinished sets nothing aside, and asks GitHub nothing`, () => {
    const answers = github({ attempts: [[untaken("xcode-build"), untaken("macos-app")]] });

    assert.equal(setAside(checks, answers), null);
    assert.deepEqual(calls(), []);
  });
}

// The watch app's job, whose app xcode-build builds inside the iPhone's.

test("watch-app that no runner took is set aside when xcode-build passed", () => {
  const answers = github({ attempts: [[passed("xcode-build"), passed("macos-app"), untaken("watch-app")]] });

  assert.deepEqual(setAside([unfinished("watch-app")], answers), aside("watch-app"));
});

test("watch-app and macos-app that no runner took are both set aside when xcode-build passed", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app"), untaken("watch-app")], [untaken("macos-app"), waiting("watch-app")]] });

  const checks = [unfinished("macos-app"), unfinished("watch-app", "pending")];

  assert.deepEqual(setAside(checks, answers), { jobs: [{ name: "macos-app", attempts: 2 }, { name: "watch-app", attempts: 1 }], run: RUN });
});

// A change to the watch app's folders alone skips xcode-build: nothing else compiled the watch's Swift.
test("watch-app is waited for when the change skipped xcode-build", () => {
  const skipped = { name: "xcode-build", status: "completed", conclusion: "skipped", runner_name: "" };
  const answers = github({ attempts: [[skipped, untaken("watch-app")]] });

  assert.equal(setAside([unfinished("watch-app")], answers), null);
});

for (const job of JOBS) {
  test(`${job} is waited for when the change skipped the other app's job`, () => {
    const skipped = { name: other(job), status: "completed", conclusion: "skipped", runner_name: "" };

    assert.equal(setAside([unfinished(job)], github({ attempts: [[untaken(job), skipped]] })), null);
  });
}

test("a pull request with no Swift both apps compile is not asked for its diff", () => {
  assert.equal(merges("macos-app", { files: [KOTLIN] }), true);
  assert.deepEqual(calls().filter((call) => call.endsWith(`pulls/${PR}`)), []);
});

test("watch-app is waited for when the run has no xcode-build", () => {
  assert.equal(setAside([unfinished("watch-app")], github({ attempts: [[untaken("watch-app")]] })), null);
});

test("watch-app in its first wait for a runner is waited for", () => {
  const answers = github({ attempts: [[passed("xcode-build"), waiting("watch-app")]] });

  assert.equal(setAside([unfinished("watch-app", "pending")], answers), null);
});

test("macos-app next to watch-app is still waited for on what it alone compiles", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app"), untaken("watch-app")]], files: [SWIFT, "iosApp/macosApp/MacApp.swift"] });

  assert.equal(setAside([unfinished("macos-app"), unfinished("watch-app")], answers), null);
});

test("neither watch-app nor macos-app is set aside while the other still has a runner", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app"), running("watch-app")]] });

  assert.equal(setAside([unfinished("macos-app"), unfinished("watch-app", "pending")], answers), null);
});

// What each job builds its own way from files the other reads too: one wait without a runner is enough.

for (const file of [
  ".github/workflows/ios-app.yml",
  ".github/actions/gradle/action.yml",
  "scripts/ci/ios-app-look-at-what-the-change-reaches.sh",
  "iosApp/iosApp.xcodeproj/project.pbxproj",
  "build-logic/convention/src/main/kotlin/KotlinMultiplatformConventionPlugin.kt",
  "gradle/libs.versions.toml",
  "gradle.properties",
  "settings.gradle.kts",
  "core/provider/billing/build.gradle.kts",
]) {
  test(`neither job is waited for on a change to ${file}`, () => {
    assert.deepEqual([merges("xcode-build", { files: [SWIFT, file] }), merges("macos-app", { files: [SWIFT, file] })], [true, true]);
  });
}

// What one job alone compiles, or tests.

for (const file of [
  "core/provider/billing/src/macosMain/kotlin/MacBilling.kt",
  "core/provider/billing/src/macosTest/kotlin/MacBillingTest.kt",
  "shared/src/macosArm64Main/kotlin/Mac.kt",
  "core/image/src/appleTest/kotlin/AppleImageSizeReaderTest.kt",
  "core/image/src/appleMain/kotlin/ImageSizeReader.apple.kt",
  "iosApp/macosApp/MacApp.swift",
  { filename: "core/model/src/appleMain/kotlin/Clock.kt", previous_filename: "core/model/src/macosMain/kotlin/Clock.kt" },
]) {
  const name = typeof file === "string" ? file : `a file moved out of ${file.previous_filename}`;

  test(`macos-app alone is waited for on a change to ${name}`, () => {
    assert.deepEqual([merges("macos-app", { files: [SWIFT, file] }), merges("xcode-build", { files: [SWIFT, file] })], [false, true]);
  });
}

for (const file of [
  "core/date/src/iosMain/kotlin/ObserveSystemTimeZone.ios.kt",
  "core/chapter_listening/src/iosAndWatchosMain/kotlin/AudioSessionInterruptionObserver.kt",
  "shared/src/iosSimulatorArm64Main/kotlin/Simulator.kt",
  "iosApp/BibleDownloadWidget/BibleDownloadWidget.swift",
  "iosApp/iosAppStoreScreenshots/Captures.swift",
  "iosApp/iosApp/iOSApp.swift",
  "iosApp/iosApp/NativeScreens/NativeSheetPresenter.swift",
  "iosApp/iosApp/GoogleService-Info.plist",
  { filename: "iosApp/iosApp/App.swift", previous_filename: "iosApp/iosApp/ContentView.swift" },
]) {
  const name = typeof file === "string" ? file : `a file moved out of ${file.previous_filename}`;

  test(`xcode-build alone is waited for on a change to ${name}`, () => {
    assert.deepEqual([merges("xcode-build", { files: [KOTLIN, file] }), merges("macos-app", { files: [KOTLIN, file] })], [false, true]);
  });
}

for (const file of [
  // The Apple code both jobs compile, of a module whose tests neither runs.
  "core/model/src/appleMain/kotlin/Clock.kt",
  // The Mac's target compiles these: the first is an exception of the iOS app's own target, the second only shares a name.
  "iosApp/iosApp/Info.plist",
  "iosApp/iosApp/NativeScreens/Login/iOSApp.swift",
]) {
  test(`neither job is waited for on a change to ${file}`, () => {
    assert.deepEqual([merges("xcode-build", { files: [file] }), merges("macos-app", { files: [file] })], [true, true]);
  });
}

test("the Apple code macos-app alone tests is the Apple-only tests' modules'", () => {
  const tested = [...IOS_APP.matchAll(/:((?:[\w-]+:)+)macosArm64Test/g)].map(([, module]) => module.slice(0, -1).replaceAll(":", "/"));
  const [, prefix, modules] = readFileSync(SET_ASIDE, "utf8").match(/\^(\w+)\/\(([^)]*)\)\/src\/appleMain\//);

  assert.ok(tested.length > 0);
  assert.deepEqual(modules.split("|").map((module) => `${prefix}/${module}`).toSorted(), tested.toSorted());
});

test("the files the Mac leaves out are read from the real Xcode project", () => {
  const project = readFileSync(join(ROOT, "iosApp", "iosApp.xcodeproj", "project.pbxproj"), "utf8");
  const contents = { "iosApp/iosApp.xcodeproj/project.pbxproj": project };

  assert.equal(merges("xcode-build", { files: [KOTLIN, "iosApp/iosApp/iOSApp.swift"], contents }), false);
  assert.equal(merges("xcode-build", { files: [KOTLIN, SWIFT], contents }), true);
});

test("xcode-build is waited for when the Xcode project doesn't say what the Mac leaves out", () => {
  const contents = { "iosApp/iosApp.xcodeproj/project.pbxproj": "// !$*UTF8*$!\n{ objects = { }; }" };

  assert.equal(merges("xcode-build", { contents }), false);
});

test("the Xcode project is not read for a change outside the iOS app's folder, nor for macos-app", () => {
  merges("xcode-build", { files: [KOTLIN] });
  merges("macos-app", { files: [SWIFT] });

  assert.deepEqual(calls().filter((call) => call.includes("project.pbxproj")), []);
});

// An expect whose actual the change may have written for one app alone.

const IOS_ACTUAL = "core/date/src/iosMain/kotlin/PlatformName.ios.kt";
const MAC_ACTUAL = "core/date/src/macosMain/kotlin/PlatformName.macos.kt";

for (const line of ["+expect fun platformName(): String", "+internal expect class PhotoSizeReader", " expect fun createDataStore(\n+    name: String,"]) {
  const diff = adding(KOTLIN, line);

  test(`a job is waited for on an expect next to the other app's own source set: ${line.trim().split("\n").at(-1)}`, () => {
    assert.equal(merges("macos-app", { files: [KOTLIN, IOS_ACTUAL], diff }), false);
    assert.equal(merges("xcode-build", { files: [KOTLIN, MAC_ACTUAL], diff }), false);
  });
}

test("neither job is waited for on an expect whose actuals are in code both compile", () => {
  const rest = { files: [KOTLIN, "core/date/src/appleMain/kotlin/PlatformName.apple.kt"], diff: adding(KOTLIN, "+expect fun platformName(): String") };

  assert.deepEqual([merges("xcode-build", rest), merges("macos-app", rest)], [true, true]);
});

test("macos-app is not waited for on a change to an iPhone source set with no expect", () => {
  assert.equal(merges("macos-app", { files: [KOTLIN, IOS_ACTUAL], diff: adding(KOTLIN, "+actual fun platformName(): String = \"ios\"") }), true);
});

// The files the Xcode project has a target leave out.

const PBXPROJ = "iosApp/iosApp.xcodeproj/project.pbxproj";
/** The diff of a pull request that changes the Xcode project with these lines, each with its diff prefix. */
const project = (...lines) => [`diff --git a/${PBXPROJ} b/${PBXPROJ}`, `--- a/${PBXPROJ}`, `+++ b/${PBXPROJ}`, "@@ -150,6 +150,5 @@", ...lines].join("\n");
const exceptionsOf = (target, ...entries) => [`\t\tDD3 /* Exceptions for "iosApp" folder in "${target}" target */ = {`, "\t\t\tisa = PBXFileSystemSynchronizedBuildFileExceptionSet;", "\t\t\tmembershipExceptions = (", "\t\t\t\tContentView.swift,", ...entries].map((line) => (/^[+-]/.test(line) ? line : ` ${line}`));

for (const [title, lines, waitedFor] of [
  ["a file the Mac's target no longer leaves out", exceptionsOf("macosApp", "-\t\t\t\tNativeScreens/NativeSheetPresenter.swift,"), ["macos-app"]],
  ["a file the watch's target leaves out now", exceptionsOf("watchApp", '+\t\t\t\t"Fonts/lora bold.ttf",'), ["xcode-build"]],
  ["a list of files left out whose target the hunk doesn't show", [" \t\t\t\tContentView.swift,", "-\t\t\t\tiOSApp.swift,", " \t\t\t);"], JOBS],
  ["a build phase the iPhone's target gains", [" \t\t\tbuildPhases = (", "+\t\t\t\tA3A7 /* Embed Watch Content */,", " \t\t\t);"], []],
  ["a build setting", [" \t\t\t\tMARKETING_VERSION = 2.16.0;", "+\t\t\t\tSKIP_INSTALL = YES;"], []],
]) {
  test(`the Xcode project with ${title} waits for ${waitedFor.join(" and ") || "neither job"}`, () => {
    const rest = { files: [PBXPROJ], diff: project(...lines) };

    assert.deepEqual(JOBS.filter((job) => !merges(job, rest)), waitedFor);
  });
}

// The lines of a Swift file only one app compiles.

const SHARED = [
  "import SwiftUI", //                  1
  "#if os(iOS)", //                     2
  "import UIKit", //                    3
  "#else", //                           4
  "import AppKit", //                   5
  "#endif", //                          6
  "struct LoginView: View {", //        7
  "    var body: some View {", //       8
  "        Text(\"Login\")", //         9
  "        #if os(macOS)", //          10
  "            .frame(width: 320)", // 11
  "        #endif", //                 12
  "        #if DEBUG", //              13
  "            .border(.red)", //      14
  "            #if !os(macOS)", //     15
  "            .hoverEffect()", //     16
  "            #endif", //             17
  "        #endif", //                 18
  "        #if canImport(UIKit)", //   19
  "            .statusBarHidden()", // 20
  "        #endif", //                 21
  "    }", //                          22
  "}", //                              23
];

/** The diff of a pull request whose head has this file with this line new, among this many lines that were there on each side. */
const changing = (path, lines, changed, context = 1) =>
  [
    `diff --git a/${path} b/${path}`,
    `--- a/${path}`,
    `+++ b/${path}`,
    `@@ -${changed - context},${2 * context} +${changed - context},${2 * context + 1} @@`,
    ...lines.slice(changed - 1 - context, changed - 1).map((line) => ` ${line}`),
    `+${lines[changed - 1]}`,
    ...lines.slice(changed, changed + context).map((line) => ` ${line}`),
  ].join("\n");

/** The diff of a pull request that removed a line from between this line of the head's file and the next. */
const removingAfter = (path, lines, line, removed = "            .padding()") =>
  [`diff --git a/${path} b/${path}`, `--- a/${path}`, `+++ b/${path}`, `@@ -${line},3 +${line},2 @@`, ` ${lines[line - 1]}`, `-${removed}`, ` ${lines[line]}`].join("\n");

for (const [title, line, waitedFor, context] of [
  ["under #if os(iOS)", 3, ["xcode-build"]],
  ["under the #else of #if os(iOS)", 5, ["macos-app"]],
  ["under #if os(macOS)", 11, ["macos-app"]],
  ["under #if !os(macOS) inside #if DEBUG", 16, ["xcode-build"]],
  ["under a condition this doesn't read", 20, JOBS],
  ["under #if DEBUG", 14, []],
  ["under no #if", 9, []],
  // The line a hunk changes is counted from the hunk's first line, over the ones around it that were there.
  ["right after an #endif", 7, []],
  ["under no #if, three lines after an #endif", 9, [], 3],
  ["under #if os(macOS), three lines into its hunk", 11, ["macos-app"], 3],
]) {
  test(`a line ${title} waits for ${waitedFor.join(" and ") || "neither job"}`, () => {
    const rest = { diff: changing(SWIFT, SHARED, line, context), contents: { [SWIFT]: SHARED.join("\n") } };

    assert.deepEqual(JOBS.filter((job) => !merges(job, rest)), waitedFor);
  });
}

test("two lines a hunk adds are each counted where they are", () => {
  // The first line of the file and the one after the #endif: neither is under an #if, and the lines between them are.
  const diff = [`diff --git a/${SWIFT} b/${SWIFT}`, `--- a/${SWIFT}`, `+++ b/${SWIFT}`, "@@ -1,6 +1,8 @@", `+${SHARED[0]}`, ...SHARED.slice(1, 6).map((line) => ` ${line}`), `+${SHARED[6]}`, ` ${SHARED[7]}`].join("\n");

  assert.deepEqual(JOBS.filter((job) => !merges(job, { diff, contents: { [SWIFT]: SHARED.join("\n") } })), []);
});

test("a line removed from under #if os(iOS) waits for xcode-build", () => {
  const rest = { diff: removingAfter(SWIFT, SHARED, 2), contents: { [SWIFT]: SHARED.join("\n") } };

  assert.deepEqual(JOBS.filter((job) => !merges(job, rest)), ["xcode-build"]);
});

test("a line removed from under no #if waits for neither job", () => {
  const rest = { diff: removingAfter(SWIFT, SHARED, 8), contents: { [SWIFT]: SHARED.join("\n") } };

  assert.deepEqual(JOBS.filter((job) => !merges(job, rest)), []);
});

for (const directive of ["+        #if os(iOS)", "-        #endif", "+#else", "-        #elseif os(macOS)"]) {
  test(`an ${directive.slice(1).trim().split(" ")[0]} that comes or goes waits for both jobs`, () => {
    const diff = [`diff --git a/${SWIFT} b/${SWIFT}`, `--- a/${SWIFT}`, `+++ b/${SWIFT}`, "@@ -8,2 +8,2 @@", ` ${SHARED[7]}`, directive, ` ${SHARED[8]}`].join("\n");

    assert.deepEqual(JOBS.filter((job) => !merges(job, { diff, contents: { [SWIFT]: SHARED.join("\n") } })), JOBS);
  });
}

test("a Swift file of the bridge between the apps and the framework is read too", () => {
  const path = "iosApp/exportedNativeBridge/Sources/Bridge.swift";
  const rest = { files: [path], diff: changing(path, SHARED, 3), contents: { [path]: SHARED.join("\n") } };

  assert.deepEqual(JOBS.filter((job) => !merges(job, rest)), ["xcode-build"]);
});

test("a Swift file the diff removes is not read", () => {
  const diff = [`diff --git a/${SWIFT} b/${SWIFT}`, "deleted file mode 100644", `--- a/${SWIFT}`, "+++ /dev/null", "@@ -1,2 +0,0 @@", "-#if os(iOS)", "-import UIKit"].join("\n");

  assert.deepEqual(JOBS.filter((job) => !merges(job, { diff })), []);
});

test("a path of the Apple apps the diff had to quote waits for both jobs", () => {
  const diff = ['diff --git "a/iosApp/iosApp/Ora\\303\\247\\303\\243o.swift" "b/iosApp/iosApp/Ora\\303\\247\\303\\243o.swift"', '--- "a/iosApp/iosApp/Ora\\303\\247\\303\\243o.swift"', '+++ "b/iosApp/iosApp/Ora\\303\\247\\303\\243o.swift"', "@@ -1 +1,2 @@", " import SwiftUI", "+import UIKit"].join("\n");

  assert.deepEqual(JOBS.filter((job) => !merges(job, { diff })), JOBS);
});

// What GitHub doesn't answer.

test("a pull request that lists no file sets nothing aside", () => {
  assert.equal(merges("macos-app", { files: [] }), false);
});

for (const [title, lost, job = "macos-app"] of [
  ["the runs of the head", `repos/${REPO}/actions/runs?head_sha=${HEAD}&event=pull_request&per_page=100`],
  ["the jobs of an attempt", `repos/${REPO}/actions/runs/${RUN}/attempts/1/jobs?per_page=100`],
  ["the job's annotations", `repos/${REPO}/check-runs/1001/annotations`],
  ["the pull request's files", `repos/${REPO}/pulls/${PR}/files?per_page=100`],
  ["the pull request's diff", `repos/${REPO}/pulls/${PR}`],
  ["the Xcode project", atTheHead("iosApp/iosApp.xcodeproj/project.pbxproj"), "xcode-build"],
  ["a Swift file of the head", atTheHead(SWIFT)],
]) {
  test(`a request for ${title} that fails answers nothing, and says so`, () => {
    const answers = withoutARunner(job, { diff: changing(SWIFT, SHARED, 9), contents: { [SWIFT]: SHARED.join("\n") } });
    assert.ok(lost in answers);
    delete answers[lost];

    const { status, stdout } = run(SET_ASIDE, answers, environment([unfinished(job)]));

    assert.notEqual(status, 0);
    assert.equal(stdout, "");
  });
}

// What the workflows do with the answer.

/** The script of the workflow's step of this name, as the runner would run it. */
const stepScript = (workflow, name) => {
  const lines = workflow.split("\n");
  const step = lines.findIndex((line) => line.trim() === `- name: ${name}`);
  const start = lines.findIndex((line, index) => index > step && /^\s+run: \|\s*$/.test(line));
  assert.ok(step >= 0 && start > step, `${name} has a script`);
  assert.equal(lines.slice(step + 1, start).filter((line) => /^\s+- /.test(line)).length, 0, `${name} has a script of its own`);
  const indent = lines[start].search(/\S/);
  const script = [];
  for (const line of lines.slice(start + 1)) {
    if (line.trim() !== "" && line.search(/\S/) <= indent) break;
    script.push(line.slice(indent + 2));
  }
  return script.join("\n");
};

/** The scripts of this workflow as a run reads them: at its own commit. */
const scriptsOf = (workflow) =>
  Object.fromEntries(
    [...workflow.matchAll(/scripts\/ci\/([\w-]+)-\$script\.sh/g)].length > 0
      ? [SET_ASIDE, SAY].map((script) => [`repos/${REPO}/contents/scripts/ci/${script.slice(HERE.length + 1)}?ref=${MERGE}`, readFileSync(script, "utf8")])
      : [[`repos/${REPO}/contents/scripts/ci/${TELL.slice(HERE.length + 1)}?ref=${MERGE}`, readFileSync(TELL, "utf8")]],
  );

const check = (name, workflow, bucket = "pass") => ({ name, workflow, bucket });
const GREEN = [check("check-translations", "translations"), check("duplication", "duplication"), check("build", "build-and-test"), check("xcode-build", "ios-app")];

/** What merge-when-green's first step hands the next ones, for a labeled pull request with these checks. */
const everyCheckPassed = (checks, answers, runs = []) => {
  const script = join(folder, "check-whether-every-check-passed.sh");
  writeFileSync(script, stepScript(MERGE_WHEN_GREEN, "Check whether every check passed"));
  writeFileSync(join(folder, "output"), "");
  const all = {
    ...scriptsOf(MERGE_WHEN_GREEN),
    ...answers,
    "pr list": [{ number: PR, headRefOid: HEAD }],
    "pr checks": checks,
    "pr view": { labels: [{ name: "merge-when-green" }] },
    [`repos/${REPO}/actions/runs?head_sha=${HEAD}&per_page=100`]: { workflow_runs: runs },
  };
  const { status, stdout, stderr } = run(script, all, {
    GITHUB_TOKEN: "another-token",
    GITHUB_SHA: MERGE,
    GITHUB_OUTPUT: join(folder, "output"),
    RUNNER_TEMP: folder,
    HEAD_SHA: HEAD,
    TRIGGER_RUN_ID: "0",
  });
  assert.equal(status, 0, stderr);
  const output = readFileSync(join(folder, "output"), "utf8").trim();
  return { said: stdout, ...Object.fromEntries(output === "" ? [] : output.split("\n").map((line) => [line.slice(0, line.indexOf("=")), line.slice(line.indexOf("=") + 1)])) };
};

test("the workflow merges a pull request whose only check left is a job no runner took", () => {
  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], withoutARunner("macos-app"));

  assert.equal(handed.pr, String(PR));
  assert.deepEqual(JSON.parse(handed.set_aside), aside("macos-app"));
  const kept = readFileSync(join(folder, "merge-when-green", "say-which-job-the-pull-request-merged-without.sh"), "utf8");
  assert.equal(kept.trimEnd(), readFileSync(SAY, "utf8").trimEnd());
});

test("the workflow doesn't wait for the run the job waits in again", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app")], [waiting("macos-app")]] });
  const runs = [{ id: RUN, status: "queued", path: ".github/workflows/ios-app.yml", name: "ios-app" }];

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "pending")], answers, runs);

  assert.equal(handed.pr, String(PR));
  assert.deepEqual(JSON.parse(handed.set_aside), aside("macos-app"));
});

test("the workflow still waits for another run of the head", () => {
  const runs = [{ id: 900, status: "in_progress", path: ".github/workflows/build-and-test.yml", name: "build-and-test" }];

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], withoutARunner("macos-app"), runs);

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /still has workflows running/);
});

test("the workflow waits for a job it can't set aside", () => {
  const answers = withoutARunner("macos-app", { files: [SWIFT, "iosApp/macosApp/MacApp.swift"] });

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], answers);

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /not green yet:\nmacos-app: cancel/);
});

for (const [title, lost] of [
  ["GitHub doesn't answer the script", `repos/${REPO}/pulls/${PR}/files?per_page=100`],
  ["the script can't be read", `repos/${REPO}/contents/scripts/ci/merge-when-green-set-aside-the-job-no-runner-took.sh?ref=${MERGE}`],
  ["the script that speaks after the merge can't be read", `repos/${REPO}/contents/scripts/ci/merge-when-green-say-which-job-the-pull-request-merged-without.sh?ref=${MERGE}`],
]) {
  test(`the workflow waits when ${title}, and says so`, () => {
    const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel")], { ...withoutARunner("macos-app"), [lost]: undefined });

    assert.equal(handed.pr, undefined);
    assert.match(handed.said, /::warning::Could not tell whether #7 waits for a job no runner took\./);
  });
}

for (const [title, checks] of [
  ["a green pull request", [...GREEN, check("macos-app", "ios-app")]],
  ["a pull request another workflow holds", [...GREEN, check("unit-tests", "build-and-test", "pending")]],
]) {
  test(`the workflow reads no script for ${title}`, () => {
    const handed = everyCheckPassed(checks, {});

    assert.equal(handed.set_aside ?? "", "");
    assert.equal(handed.pr, title.includes("green") ? String(PR) : undefined);
    assert.deepEqual(calls().filter((call) => call.includes("/contents/") || call.includes("event=pull_request")), []);
  });
}

test("the workflow waits for a pull request both apps' jobs hold, and asks nothing about its run", () => {
  const handed = everyCheckPassed([...GREEN.slice(0, 3), check("xcode-build", "ios-app", "cancel"), check("macos-app", "ios-app", "cancel")], {});

  assert.equal(handed.pr, undefined);
  assert.match(handed.said, /not green yet:\nxcode-build: cancel\nmacos-app: cancel/);
  assert.deepEqual(calls().filter((call) => call.includes("event=pull_request")), []);
});

test("the workflow merges a pull request whose checks left are macos-app and watch-app, which no runner took", () => {
  const answers = github({ attempts: [[passed("xcode-build"), untaken("macos-app"), untaken("watch-app")]] });

  const handed = everyCheckPassed([...GREEN, check("macos-app", "ios-app", "cancel"), check("watch-app", "ios-app", "cancel")], answers);

  assert.equal(handed.pr, String(PR));
  assert.deepEqual(JSON.parse(handed.set_aside).jobs.map(({ name }) => name), ["macos-app", "watch-app"]);
});

test("the workflow checks nothing out, and speaks of the job only after a merge", () => {
  const say = "      - name: Say which job the pull request merged without\n        if: steps.merge.outcome == 'success' && steps.green.outputs.set_aside != ''\n";

  assert.doesNotMatch(MERGE_WHEN_GREEN, /actions\/checkout/);
  assert.ok(MERGE_WHEN_GREEN.indexOf(say) > MERGE_WHEN_GREEN.indexOf("      - name: Merge the pull request\n        id: merge\n"));
  assert.ok(MERGE_WHEN_GREEN.includes('        run: bash "$RUNNER_TEMP/merge-when-green/say-which-job-the-pull-request-merged-without.sh"\n'));
  assert.match(MERGE_WHEN_GREEN, /\n {6}actions: write\n {6}checks: read\n {6}contents: read\n {6}pull-requests: write\n/);
});

test("the jobs set aside are the ones ios-app runs on a Mac", () => {
  const onAMac = [...IOS_APP.matchAll(/\n {2}([\w-]+):\n(?: {4}.*\n)*? {4}runs-on: xcode-27\n/g)].map(([, job]) => job);
  // The one filter that names the jobs: the line of the script that reads the checks that didn't pass.
  const [filter] = readFileSync(SET_ASIDE, "utf8").match(/^ +and \(\.name == .*\)$/m);
  const named = [...filter.matchAll(/\.name == "([\w-]+)"/g)].map(([, job]) => job);

  assert.ok(onAMac.length > 0);
  assert.deepEqual(named.toSorted(), onAMac.toSorted());
});

test("a job no runner took is told apart the same way where it is re-run and where it is set aside", () => {
  const wording = 'test("not acquired by Runner")';

  assert.ok(RERUN_UNASSIGNED_JOBS.includes(wording));
  assert.ok(readFileSync(SET_ASIDE, "utf8").includes(wording));
});

// What is said afterwards.

test("the merged pull request is told which job it merged without, and the run is cancelled first", () => {
  const { status, stderr } = run(SAY, {}, { PR_NUMBER: String(PR), SET_ASIDE: JSON.stringify(aside("macos-app", 2)) });

  assert.equal(status, 0, stderr);
  const [cancel, comment] = calls();
  assert.equal(cancel, `run cancel ${RUN}`);
  assert.match(comment, /^pr comment 7 --body Merged without `macos-app`: it waited for a macOS runner 2 times and none took it/);
  assert.match(readFileSync(join(folder, "gh.log"), "utf8"), /\n\n<!-- merged-without: macos-app -->\n$/);
});

test("a pull request that merged without two jobs is told of both, with a marker for each", () => {
  const answer = { jobs: [{ name: "macos-app", attempts: 3 }, { name: "watch-app", attempts: 1 }], run: RUN };

  const { status, stderr } = run(SAY, {}, { PR_NUMBER: String(PR), SET_ASIDE: JSON.stringify(answer) });

  assert.equal(status, 0, stderr);
  const log = readFileSync(join(folder, "gh.log"), "utf8");
  assert.match(log, /Merged without `macos-app` and `watch-app`: each waited for a macOS runner \(`macos-app` 3 times, `watch-app` once\) and none took it/);
  assert.match(log, /is the first to run `macos-app` on it\. `xcode-build` built the watch app inside the iPhone's/);
  assert.match(log, /\n\n<!-- merged-without: macos-app -->\n$/);
  assert.doesNotMatch(log, /merged-without: watch-app/);
});

test("a pull request that merged without watch-app alone is not told to look at main's run", () => {
  const { status, stderr } = run(SAY, {}, { PR_NUMBER: String(PR), SET_ASIDE: JSON.stringify(aside("watch-app")) });

  assert.equal(status, 0, stderr);
  const log = readFileSync(join(folder, "gh.log"), "utf8");
  assert.match(log, /Merged without `watch-app`: it waited for a macOS runner once and none took it/);
  assert.doesNotMatch(log, /is the first to run|merged-without:/);
});

test("a run that can't be cancelled doesn't keep the comment back", () => {
  const { status, stderr } = run(SAY, {}, { PR_NUMBER: String(PR), SET_ASIDE: JSON.stringify(aside("xcode-build")), GH_FAILS: "run cancel" });

  assert.equal(status, 0, stderr);
  assert.match(calls()[1], /^pr comment 7 --body Merged without `xcode-build`: it waited for a macOS runner once and none took it/);
});

const MERGED_WITHOUT_MACOS_APP = "Merged without `macos-app`.\n\n<!-- merged-without: macos-app -->";
const EARLIER = "89abcdef0123456789abcdef0123456789abcdef";
const EARLIEST = "456789abcdef0123456789abcdef0123456789ab";

/**
 * The comments made when the run of main at the head ends without these jobs. `merged` is the pull request each commit
 * merged, `comments` what each pull request already has, `before` the runs of main before this one, each with the jobs
 * a runner took in it, and `since` the commits after each of those runs' heads.
 */
const tell = (jobs, { merged = { [HEAD]: PR }, comments = {}, before = [], since = {} } = {}) => {
  const answers = {
    [`repos/${REPO}/actions/workflows/77/runs?branch=main&event=push&per_page=30`]: {
      workflow_runs: [{ id: 900, head_sha: HEAD }, ...before.map(({ id, head }) => ({ id, head_sha: head }))],
    },
  };
  for (const { id, ran = [] } of before) {
    answers[`repos/${REPO}/actions/runs/${id}/jobs?per_page=100`] = { jobs: JOBS.map((job) => (ran.includes(job) ? passed(job) : untaken(job))).map(({ annotations, ...job }) => job) };
  }
  for (const [head, commits] of Object.entries(since)) {
    answers[`repos/${REPO}/compare/${head}...${HEAD}`] = { commits: commits.map((sha) => ({ sha })) };
  }
  for (const commit of [HEAD, ...Object.values(since).flat()]) {
    answers[`repos/${REPO}/commits/${commit}/pulls`] = merged[commit] ? [{ number: merged[commit] }] : [];
  }
  for (const number of Object.values(merged)) {
    answers[`repos/${REPO}/issues/${number}/comments?per_page=100`] = (comments[number] ?? []).map((body) => ({ body }));
  }
  const { status, stderr } = run(TELL, answers, { HEAD_SHA: HEAD, RUN_ID: "900", WORKFLOW_ID: "77", JOBS: jobs });
  assert.equal(status, 0, stderr);
  return calls().filter((call) => call.startsWith("pr comment")).map((call) => call.split(" ").slice(0, 3).join(" "));
};

test("a pull request that merged without the job is told main's run ended without it too", () => {
  const told = tell("xcode-build, macos-app", { comments: { [PR]: [MERGED_WITHOUT_MACOS_APP] } });

  assert.deepEqual(told, ["pr comment 7"]);
  assert.ok(calls().some((call) => call.startsWith("pr comment 7 --body `main`'s `ios-app` run that stood for this merge ended without `macos-app` too")));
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

// A run of main stands for the pushes it replaced in the queue, and the run before it may have ended without the job
// too, with no re-run because this one existed.
test("the pull requests since the last run in which a runner took the job are told", () => {
  const before = [
    { id: 850, head: EARLIER },
    { id: 800, head: EARLIEST, ran: ["macos-app"] },
    { id: 700, head: "e".repeat(40), ran: JOBS },
  ];
  const rest = { before, since: { [EARLIEST]: [EARLIER, HEAD] }, merged: { [EARLIER]: 5, [HEAD]: PR } };

  assert.deepEqual(tell("macos-app", { ...rest, comments: { 5: [MERGED_WITHOUT_MACOS_APP] } }), ["pr comment 5"]);
});

test("each job goes back to the last run in which a runner took it", () => {
  const before = [
    { id: 850, head: EARLIER, ran: ["xcode-build"] },
    { id: 800, head: EARLIEST, ran: JOBS },
  ];
  const rest = { before, since: { [EARLIER]: [HEAD], [EARLIEST]: [EARLIER, HEAD] }, merged: { [EARLIER]: 5, [HEAD]: PR } };
  const withoutBoth = "<!-- merged-without: xcode-build -->\n<!-- merged-without: macos-app -->";

  // xcode-build ran at the earlier commit, so the pull request it merged is told about macos-app alone.
  assert.deepEqual(tell("xcode-build, macos-app", { ...rest, comments: { 5: [withoutBoth], [PR]: [withoutBoth] } }).toSorted(), ["pr comment 5", "pr comment 7", "pr comment 7"]);
});

test("main's run tells the pull requests only once no re-run is left, with main's own script", () => {
  const condition = "        if: steps.rerun.outputs.left != '' && github.event.workflow_run.event == 'push'\n";
  const gaveUp = '          if [ "$retries" -ge 2 ]; then\n            echo "::notice::No runner picked up $unassigned, after $retries re-runs for it: not re-run again."\n            echo "left=$unassigned" >> "$GITHUB_OUTPUT"\n            exit 0\n          fi\n';

  assert.ok(RERUN_UNASSIGNED_JOBS.includes(gaveUp));
  assert.equal(RERUN_UNASSIGNED_JOBS.split("left=").length - 1, 1);
  assert.ok(RERUN_UNASSIGNED_JOBS.includes(`      - name: Tell the pull request that merged without the job\n${condition}`));
  assert.doesNotMatch(RERUN_UNASSIGNED_JOBS, /actions\/checkout/);
});

test("main's run reads its script at its own commit and runs it", () => {
  const script = join(folder, "tell.sh");
  writeFileSync(script, stepScript(RERUN_UNASSIGNED_JOBS, "Tell the pull request that merged without the job"));
  const answers = {
    ...scriptsOf(RERUN_UNASSIGNED_JOBS),
    [`repos/${REPO}/actions/workflows/77/runs?branch=main&event=push&per_page=30`]: { workflow_runs: [{ id: 900, head_sha: HEAD }] },
    [`repos/${REPO}/commits/${HEAD}/pulls`]: [{ number: PR }],
    [`repos/${REPO}/issues/${PR}/comments?per_page=100`]: [{ body: MERGED_WITHOUT_MACOS_APP }],
  };

  const { status, stderr } = run(script, answers, { GITHUB_SHA: MERGE, RUNNER_TEMP: folder, HEAD_SHA: HEAD, RUN_ID: "900", WORKFLOW_ID: "77", JOBS: "macos-app" });

  assert.equal(status, 0, stderr);
  assert.equal(calls().filter((call) => call.startsWith("pr comment 7 --body ")).length, 1);
});

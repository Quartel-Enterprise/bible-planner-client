// The tests of ui-tests-look-at-what-the-change-reaches.sh, which tells ui-tests.yml whether a pull request's change
// reaches the Android app its flows drive, and of what that workflow does with the answer:
// node --test scripts/ci/ui-tests-look-at-what-the-change-reaches.test.mjs
//
// Each case is a repository of two commits in a temporary folder, the base and the change, as the job checks out
// GitHub's merge of the pull request and its first parent.

import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readFileSync, renameSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";

import { HERE, workflow } from "./workflow-test-kit.mjs";

const SCRIPT = join(HERE, "ui-tests-look-at-what-the-change-reaches.sh");
const WORKFLOW = workflow("ui-tests");
// Why: the developer's own git settings (a signing key, hooks) stay out of the temporary repositories, and so does
// the maintenance a commit may start in the background, which would still be writing when a test removes its folder.
const GIT_ENV = {
  PATH: process.env.PATH,
  GIT_CONFIG_GLOBAL: "/dev/null",
  GIT_CONFIG_NOSYSTEM: "1",
  GIT_CONFIG_COUNT: "2",
  GIT_CONFIG_KEY_0: "gc.auto",
  GIT_CONFIG_VALUE_0: "0",
  GIT_CONFIG_KEY_1: "maintenance.auto",
  GIT_CONFIG_VALUE_1: "false",
  GIT_AUTHOR_NAME: "test",
  GIT_AUTHOR_EMAIL: "test@example.com",
  GIT_COMMITTER_NAME: "test",
  GIT_COMMITTER_EMAIL: "test@example.com",
};

let folder;
beforeEach(() => {
  folder = mkdtempSync(join(tmpdir(), "ui-tests-changes-"));
  git("init", "--quiet", "--initial-branch=main");
});
afterEach(() => rmSync(folder, { recursive: true, force: true }));

const git = (...args) => execFileSync("git", args, { cwd: folder, env: GIT_ENV, stdio: "pipe" });
const write = (paths) => {
  for (const path of paths) {
    mkdirSync(dirname(join(folder, path)), { recursive: true });
    writeFileSync(join(folder, path), `${path}\n`);
  }
};
const commit = (message) => {
  git("add", "--all");
  git("commit", "--quiet", "--allow-empty", "--message", message);
};

/** Runs the script in the repository as it is, and returns what it answered for the job. */
const answer = () => {
  const output = join(folder, ".github-output");
  writeFileSync(output, "");
  const { status, stderr } = spawnSync("bash", [SCRIPT], { cwd: folder, encoding: "utf8", env: { ...GIT_ENV, GITHUB_OUTPUT: output } });
  assert.equal(status, 0, stderr);
  return readFileSync(output, "utf8").trim();
};
const reaches = (changed) => {
  commit("base");
  write(changed);
  commit("change");
  return answer();
};

test("a change to the web and Windows apps alone runs no Android flow", () => {
  const changed = [
    "release-notes/unreleased/reader-verse-hover.json",
    "web/src/features/read/VerseText.tsx",
    "windows/app/Reader/ReaderPage.xaml",
  ];

  assert.equal(reaches(changed), "android=false");
});

for (const path of [
  "iosApp/iosApp/NativeScreens/Login/LoginView.swift",
  "webBridge/src/webMain/kotlin/Bridge.kt",
  "wearApp/src/main/kotlin/WearScreen.kt",
  "feature/read/src/iosMain/kotlin/Read.ios.kt",
  "feature/read/src/commonTest/kotlin/ReadViewModelTest.kt",
  "android/feature/read/src/test/kotlin/ReadScreenshotTest.kt",
  "docs/ci.md",
  ".github/workflows/web.yml",
]) {
  test(`${path} runs no Android flow`, () => {
    assert.equal(reaches([path]), "android=false");
  });
}

for (const path of [
  "androidApp/src/androidTest/kotlin/e2e/LoginFlowTest.kt",
  "android/feature/read/src/main/kotlin/ReadScreen.kt",
  "feature/read/src/commonMain/kotlin/ReadViewModel.kt",
  "feature/read/src/androidMain/kotlin/Read.android.kt",
  "core/utils/src/jvmAndAndroidMain/kotlin/Files.kt",
  "core/utils/src/mobileMain/kotlin/Share.kt",
  "build-logic/convention/build.gradle.kts",
  "gradle/libs.versions.toml",
  "a-folder-added-later/File.kt",
  ".github/workflows/ui-tests.yml",
  ".github/actions/gradle/action.yml",
  "scripts/ui_test_shard.sh",
]) {
  test(`${path} runs the Android flows`, () => {
    assert.equal(reaches([path]), "android=true");
  });
}

test("one Android file among web ones runs the flows", () => {
  assert.equal(reaches(["web/src/App.tsx", "shared/src/commonMain/kotlin/App.kt"]), "android=true");
});

test("a file moved out of the app still runs the flows", () => {
  write(["feature/read/src/commonMain/kotlin/Read.kt"]);
  commit("base");
  mkdirSync(join(folder, "web"), { recursive: true });
  renameSync(join(folder, "feature/read/src/commonMain/kotlin/Read.kt"), join(folder, "web/Read.kt"));
  commit("change");

  assert.equal(answer(), "android=true");
});

test("a diff that lists no file runs the flows", () => {
  assert.equal(reaches([]), "android=true");
});

test("the android job runs on every answer but false, so a run with no pull request to compare runs it", () => {
  assert.match(WORKFLOW, /needs\.changes\.outputs\.android != 'false'/);
  assert.match(WORKFLOW, /run: scripts\/ci\/ui-tests-look-at-what-the-change-reaches\.sh/);
});

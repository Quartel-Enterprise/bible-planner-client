// The tests of ui-tests-look-at-what-the-change-reaches.sh, which tells ui-tests.yml whether a pull request's change
// reaches the Android app its flows drive, and of what that workflow does with the answer:
// node --test scripts/ci/ui-tests-look-at-what-the-change-reaches.test.mjs
//
// Each case is a repository of two commits in a temporary folder, the base and the change, as the job checks out
// GitHub's merge of the pull request and its first parent.

import assert from "node:assert/strict";
import { mkdirSync, renameSync } from "node:fs";
import { join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";

import { HERE, repository, workflow } from "./workflow-test-kit.mjs";

const SCRIPT = join(HERE, "ui-tests-look-at-what-the-change-reaches.sh");
const WORKFLOW = workflow("ui-tests");
let repo;
beforeEach(() => {
  repo = repository();
});
afterEach(() => repo.remove());

/** Runs the script in the repository as it is, and returns what it answered for the job. */
const answer = () => repo.run(SCRIPT);

/** What the script answers for a pull request that changes these paths. */
const reaches = (changed) => {
  repo.commit("base");
  changed.forEach((path) => repo.write(path));
  repo.commit("change");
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
  "watchShared/src/commonMain/kotlin/Watch.kt",
  "store_listings/en-US/title.txt",
  "fastlane/Fastfile",
  "supabase/functions/index.ts",
  "tools/agent-cli/src/main/kotlin/Main.kt",
  ".claude/settings.json",
  "scripts/ci/ui-tests-look-at-what-the-change-reaches.test.mjs",
  "web/src/preferências.ts",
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
  "scripts/write_placeholder_google_services.sh",
  "scripts/ci/ui-tests-look-at-what-the-change-reaches.sh",
  "tools/baseline-profile/src/main/kotlin/Generator.kt",
]) {
  test(`${path} runs the Android flows`, () => {
    assert.equal(reaches([path]), "android=true");
  });
}

test("one Android file among web ones runs the flows", () => {
  assert.equal(reaches(["web/src/App.tsx", "shared/src/commonMain/kotlin/App.kt"]), "android=true");
});

test("a file moved out of the app still runs the flows", () => {
  repo.write("feature/read/src/commonMain/kotlin/Read.kt");
  repo.commit("base");
  mkdirSync(join(repo.folder, "web"), { recursive: true });
  renameSync(join(repo.folder, "feature/read/src/commonMain/kotlin/Read.kt"), join(repo.folder, "web/Read.kt"));
  repo.commit("change");

  assert.equal(answer(), "android=true");
});

test("a diff that lists no file runs the flows", () => {
  assert.equal(reaches([]), "android=true");
});

test("a diff that fails, with no commit before, runs the flows", () => {
  repo.write("web/src/App.tsx");
  repo.commit("only");

  assert.equal(answer(), "android=true");
});

test("the android job keeps the label and runs on every answer but false", () => {
  const [, job] = WORKFLOW.match(/\n {2}android:\n((?: {4}.*\n|\n)*)/);

  assert.match(job, /^ {4}needs: changes\n/m);
  assert.ok(job.includes("!cancelled() && (github.event_name != 'pull_request' || contains(github.event.pull_request.labels.*.name, 'run-ui-tests'))"));
  assert.ok(job.includes("needs.changes.outputs.android != 'false'"));
  assert.match(WORKFLOW, /run: scripts\/ci\/ui-tests-look-at-what-the-change-reaches\.sh/);
});

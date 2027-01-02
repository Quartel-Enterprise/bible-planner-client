// The tests of translations-look-at-what-the-change-touches.sh, which tells translations.yml which of its checks a pull
// request's change lets it skip, and of what that workflow does with the answers:
// node --test scripts/ci/translations-look-at-what-the-change-touches.test.mjs

import assert from "node:assert/strict";
import { mkdirSync, readFileSync, renameSync } from "node:fs";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";
import { fileURLToPath } from "node:url";

import { repository } from "./workflow-test-kit.mjs";

const HERE = dirname(fileURLToPath(import.meta.url));
const SCRIPT = join(HERE, "translations-look-at-what-the-change-touches.sh");
const WORKFLOW = readFileSync(join(HERE, "../../.github/workflows/translations.yml"), "utf8");
const GROUPS = ["strings", "ios_strings", "unused_strings", "release_notes", "watch_listing", "windows_listing"];
const SCREEN = "feature/books/src/commonMain/kotlin/BooksScreen.kt";

let repo;
beforeEach(() => {
  repo = repository();
});
afterEach(() => repo.remove());

/** The groups the script answers true for, and that it answers for each of them. */
const touched = (event = "pull_request") => {
  const answers = repo.run(SCRIPT, { GITHUB_EVENT_NAME: event }).split("\n").map((line) => line.split("="));
  assert.deepEqual(answers.map(([group]) => group), GROUPS);
  return answers.filter(([, answer]) => answer === "true").map(([group]) => group);
};

/** What a change of one file from a content to another touches. */
const touchedBy = (path, before, after) => {
  repo.write(path, before);
  repo.commit();
  repo.write(path, after);
  repo.commit();
  return touched();
};

for (const [path, groups] of [
  ["core/books/src/commonMain/bundledStrings/values-es/strings.xml", ["strings", "unused_strings"]],
  ["wearApp/src/main/res/values/strings.xml", ["strings", "unused_strings"]],
  ["scripts/check_translations.py", ["strings"]],
  ["iosApp/iosApp/es.lproj/Localizable.strings", ["ios_strings"]],
  ["iosApp/watchApp/en.lproj/Localizable.stringsdict", ["ios_strings"]],
  ["scripts/check_ios_translations.py", ["ios_strings"]],
  ["scripts/check_unused_strings.py", ["unused_strings"]],
  ["release-notes/unreleased/player.json", ["release_notes"]],
  ["feature/release_notes/src/commonMain/bundledFiles/release_notes/en.json", ["release_notes"]],
  ["version.xcconfig", ["release_notes"]],
  ["scripts/release/release-notes.mjs", ["release_notes"]],
  [".github/workflows/release.yml", ["release_notes"]],
  ["fastlane/metadata/android/en-US/full_description.txt", ["watch_listing"]],
  ["scripts/store-screenshots/watch-listing.mjs", ["watch_listing"]],
  ["windows/store-listing/es/features.txt", ["windows_listing"]],
  ["scripts/release/microsoft-store.mjs", ["release_notes", "windows_listing"]],
  [".github/workflows/translations.yml", GROUPS],
  ["scripts/ci/translations-look-at-what-the-change-touches.sh", GROUPS],
  [SCREEN, []],
  ["docs/ci.md", []],
  ["gradle/libs.versions.toml", []],
]) {
  test(`${path} touches ${groups.join(", ") || "nothing"}`, () => {
    assert.deepEqual(touchedBy(path, "before\n", "after\n"), groups);
  });
}

for (const read of ["BundledStrings.title", "BookStrings.title", "R.string.title", "DesignSystemR.plurals.title"]) {
  test(`code that stops reading ${read} touches the unused strings`, () => {
    assert.deepEqual(touchedBy(SCREEN, `val a = 1\nval title = ${read}\n`, "val a = 1\n"), ["unused_strings"]);
  });
}

test("an XML that stops reading a string touches the unused strings", () => {
  assert.deepEqual(touchedBy("androidApp/src/main/AndroidManifest.xml", '<a b="@string/title"/>\n', "<a/>\n"), ["unused_strings"]);
});

test("a change next to a string's read touches nothing", () => {
  assert.deepEqual(touchedBy(SCREEN, "val a = 1\nval title = R.string.title\n", "val a = 2\nval title = R.string.title\n"), []);
});

test("code moved without changes touches the unused strings", () => {
  repo.write(SCREEN, "val title = R.string.title\n");
  repo.commit();
  mkdirSync(join(repo.folder, "tmp"));
  renameSync(join(repo.folder, SCREEN), join(repo.folder, "tmp/BooksScreen.kt"));
  repo.commit();

  assert.deepEqual(touched(), ["unused_strings"]);
});

test("a push to main touches everything", () => {
  repo.commit();
  repo.commit();

  assert.deepEqual(touched("push"), GROUPS);
});

test("a commit with none before it touches everything", () => {
  repo.commit();

  assert.deepEqual(touched(), GROUPS);
});

test("the workflow checks out the commit before too, and runs the script", () => {
  assert.match(WORKFLOW, /fetch-depth: 2\n/);
  assert.match(WORKFLOW, /id: changes\n\s+run: scripts\/ci\/translations-look-at-what-the-change-touches\.sh\n/);
});

for (const [command, group] of [
  ["check_translations.py", "strings"],
  ["check_ios_translations.py", "ios_strings"],
  ["check_unused_strings.py", "unused_strings"],
  ["check_release_notes.py", "release_notes"],
  ["release-notes.mjs check", "release_notes"],
  ["release-notes.test.mjs", "release_notes"],
  ["watch-listing.test.mjs", "watch_listing"],
  ["microsoft-store.test.mjs", "windows_listing"],
]) {
  test(`the step of ${command} runs when the change touches ${group}`, () => {
    const step = WORKFLOW.split("      - name: ").find((text) => text.includes(`/${command}\n`));

    assert.ok(step.includes(`if: steps.changes.outputs.${group} == 'true'\n`), step);
  });
}

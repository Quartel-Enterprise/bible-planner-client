// The tests of ios-app-look-at-what-the-change-reaches.sh, which tells the macos-app job of ios-app.yml which steps a
// pull request's change lets it skip, and of the `paths` that start that workflow:
// node --test scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs
//
// Each case is a repository of two commits in a temporary folder, the base and the change, as the job checks out
// GitHub's merge of the pull request and its first parent.

import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readFileSync, renameSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { afterEach, beforeEach, test } from "node:test";
import { fileURLToPath } from "node:url";

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = join(HERE, "..", "..");
const SCRIPT = join(HERE, "ios-app-look-at-what-the-change-reaches.sh");
const WORKFLOW = readFileSync(join(ROOT, ".github", "workflows", "ios-app.yml"), "utf8");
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
const SWIFT = "iosApp/iosApp/NativeScreens/Login/LoginView.swift";
const EVERYTHING = { kotlin: "true", tests: "true" };
const NO_KOTLIN = { kotlin: "false", tests: "false" };
const NO_CORE = { kotlin: "true", tests: "false" };

let folder;
beforeEach(() => {
  folder = mkdtempSync(join(tmpdir(), "ios-app-changes-"));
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

/** Runs the script in the repository as it is, and returns the answers it wrote for the job. */
const answers = () => {
  const output = join(folder, ".github-output");
  writeFileSync(output, "");
  const { status, stderr } = spawnSync("bash", [SCRIPT], { cwd: folder, encoding: "utf8", env: { ...GIT_ENV, GITHUB_OUTPUT: output } });
  assert.equal(status, 0, stderr);
  return Object.fromEntries(readFileSync(output, "utf8").trim().split("\n").map((line) => line.split("=")));
};

/** What the script answers for a pull request that changes these paths. */
const reach = (changed) => {
  commit("base");
  write(changed);
  commit("change");
  return answers();
};

test("a change to the Swift apps alone reaches no Kotlin", () => {
  const changed = [SWIFT, "iosApp/macosApp/MacApp.swift", "iosApp/iosApp.xcodeproj/project.pbxproj"];

  assert.deepEqual(reach(changed), NO_KOTLIN);
});

test("what starts no run doesn't count next to the Swift apps", () => {
  const changed = [
    SWIFT,
    "release-notes/unreleased/login.json",
    "docs/ci.md",
    "web/src/App.tsx",
    "android/feature/read/src/main/kotlin/Read.kt",
    "scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs",
  ];

  assert.deepEqual(reach(changed), NO_KOTLIN);
});

for (const path of [
  "feature/login/src/commonMain/kotlin/LoginViewModel.kt",
  "feature/login/build.gradle.kts",
  "shared/src/appleMain/kotlin/NativeLogin.kt",
  "shared/src/storeScreenshots/kotlin/Seed.kt",
  "android/feature/read/build.gradle.kts",
]) {
  test(`${path} reaches the Kotlin build, not the Apple-only tests`, () => {
    assert.deepEqual(reach([SWIFT, path]), NO_CORE);
  });
}

for (const path of [
  "core/image/src/appleMain/kotlin/PhotoSize.kt",
  "core/model/src/commonMain/kotlin/Verse.kt",
  "core/provider/billing/src/macosTest/kotlin/MacBillingTest.kt",
  "core/provider/billing/src/commonTest/kotlin/BillingTest.kt",
  "core/provider/billing/build.gradle.kts",
  "core/provider/room/schemas/AppDatabase/27.json",
  "build-logic/convention/src/main/kotlin/KotlinMultiplatformConventionPlugin.kt",
  "gradle/libs.versions.toml",
  "gradle/wrapper/gradle-wrapper.properties",
  "gradle.properties",
  "gradlew",
  "settings.gradle.kts",
  "build.gradle.kts",
  "version.xcconfig",
  ".github/workflows/ios-app.yml",
  ".github/actions/gradle/action.yml",
  ".github/actions/select-xcode/action.yml",
  "scripts/ci/ios-app-look-at-what-the-change-reaches.sh",
]) {
  test(`${path} reaches everything`, () => {
    assert.deepEqual(reach([SWIFT, path]), EVERYTHING);
  });
}

for (const sourceSet of ["androidMain", "androidHostTest", "jvmMain", "jvmTest", "jsMain", "jsTest", "webMain"]) {
  test(`${sourceSet} reaches no Apple target`, () => {
    assert.deepEqual(reach([SWIFT, `core/image/src/${sourceSet}/kotlin/Photo.kt`]), NO_KOTLIN);
  });
}

test("Markdown inside a module reaches nothing", () => {
  assert.deepEqual(reach([SWIFT, "core/image/README.md"]), NO_KOTLIN);
});

// The workflow starts on the pull request's own diff, and the merge's diff against the tip of its base can be left
// with these alone: the upper pull request of a stack, once the lower one was squashed into main.
test("a change made only of what no Apple target compiles reaches no Kotlin", () => {
  assert.deepEqual(reach(["core/image/src/androidMain/kotlin/Photo.kt", "docs/ci.md"]), NO_KOTLIN);
});

test("a file moved out of a module still counts as a change to it", () => {
  const moved = "core/model/src/commonMain/kotlin/Verse.kt";
  write([moved]);
  commit("base");
  mkdirSync(join(folder, "iosApp", "iosApp"), { recursive: true });
  renameSync(join(folder, moved), join(folder, "iosApp", "iosApp", "Verse.kt"));
  commit("change");

  assert.deepEqual(answers(), EVERYTHING);
});

test("a name with an accent is read as it is", () => {
  assert.deepEqual(reach(["core/model/src/commonMain/kotlin/Oração.kt"]), EVERYTHING);
});

test("a change with no file counts as a change to everything", () => {
  assert.deepEqual(reach([]), EVERYTHING);
});

test("a diff that fails counts as a change to everything", () => {
  // One commit: the base the job compares with was not fetched.
  commit("alone");

  assert.deepEqual(answers(), EVERYTHING);
});

// The workflow's side of the same rules.

/** The lists under each `paths:` of the workflow, in order: the pull requests' and main's. */
const pathLists = () => {
  const lists = [];
  let current = null;
  for (const line of WORKFLOW.split("\n")) {
    if (/^\s+paths:\s*$/.test(line)) {
      current = [];
      lists.push(current);
    } else if (current) {
      const item = line.match(/^\s+- '(.*)'\s*$/);
      if (item) current.push(item[1]);
      else if (!/^\s+#/.test(line)) current = null;
    }
  }
  return lists;
};

/** GitHub's filter patterns: `**` + `/` is any folders or none, `**` anything, `*` anything but a slash. */
const toRegExp = (pattern) =>
  new RegExp(
    `^${pattern
      .split(/(\*\*\/|\*\*|\*)/)
      .map((part) => ({ "**/": "(?:.*/)?", "**": ".*", "*": "[^/]*" })[part] ?? part.replace(/[.+?^${}()|[\]\\]/g, "\\$&"))
      .join("")}$`,
  );

/** Whether a change to this path alone starts the workflow: the last pattern that matches it decides. */
const starts = (path) =>
  pullRequestPatterns.reduce((started, { negative, regExp }) => (regExp.test(path) ? !negative : started), false);
const pullRequestPatterns = (pathLists()[0] ?? []).map((pattern) => {
  const negative = pattern.startsWith("!");
  return { negative, regExp: toRegExp(negative ? pattern.slice(1) : pattern) };
});

test("pull requests and main start the workflow on the same paths", () => {
  const lists = pathLists();

  assert.equal(lists.length, 2);
  assert.ok(lists[0].length > 0);
  assert.deepEqual(lists[0], lists[1]);
});

test("the workflow starts on what an Apple build reads, and on nothing else", () => {
  const starting = [
    SWIFT,
    "shared/src/commonMain/kotlin/App.kt",
    "core/image/src/appleMain/kotlin/PhotoSize.kt",
    "core/provider/billing/src/commonTest/kotlin/BillingTest.kt",
    "feature/login/build.gradle.kts",
    "gradle/libs.versions.toml",
    "version.xcconfig",
    "scripts/ci/ios-app-look-at-what-the-change-reaches.sh",
  ];
  const skipped = [
    "shared/src/jsMain/kotlin/bridge/LoginBridge.kt",
    "core/image/src/androidMain/kotlin/Photo.android.kt",
    "core/image/src/jvmTest/kotlin/PhotoTest.kt",
    "feature/login/src/webMain/kotlin/Login.web.kt",
    "core/image/README.md",
    "docs/ci.md",
    "web/src/App.tsx",
    "android/feature/read/src/main/kotlin/Read.kt",
    "scripts/heavy-check.sh",
  ];

  assert.deepEqual(starting.filter((path) => !starts(path)), []);
  assert.deepEqual(skipped.filter(starts), []);
});

test("the script leaves out the source sets the workflow doesn't start on", () => {
  const ofWorkflow = pathLists()[0].flatMap((pattern) => pattern.match(/^!\*\*\/src\/(\w+)\/\*\*$/)?.[1] ?? []);
  const ofScript = readFileSync(SCRIPT, "utf8").match(/\/src\/\(([\w|]+)\)\//)[1].split("|");

  assert.ok(ofWorkflow.length > 0);
  assert.deepEqual(ofScript.toSorted(), ofWorkflow.toSorted());
});

test("the job reads both of the script's answers", () => {
  assert.match(WORKFLOW, /id: changes\n\s+if: github\.event_name == 'pull_request'\n\s+run: scripts\/ci\/ios-app-look-at-what-the-change-reaches\.sh/);
  for (const answer of Object.keys(EVERYTHING)) {
    assert.match(WORKFLOW, new RegExp(`if: steps\\.changes\\.outputs\\.${answer} != 'false'`));
  }
});

/** The Gradle tasks of the step of this name, which runs one `./gradlew` command. */
const gradleTasks = (step) => {
  const command = WORKFLOW.match(new RegExp(`- name: ${step}\\n(?:\\s+(?!- )\\S.*\\n)*?\\s+run: (.+)\\n`))?.[1] ?? "";
  const [gradlew, ...tasks] = command.trim().split(/\s+/).filter((argument) => !argument.startsWith("-"));

  assert.equal(gradlew, "./gradlew", `${step} runs one ./gradlew command`);
  return tasks;
};

/** Each module of settings.gradle.kts by the name build scripts call it: `projects.core.provider.dataStore`. */
const modulesByAccessor = () => {
  const settings = readFileSync(join(ROOT, "settings.gradle.kts"), "utf8");
  const accessor = (module) => `projects${module.replace(/[-_]+(\w)/g, (_, letter) => letter.toUpperCase()).replaceAll(":", ".")}`;
  return new Map([...settings.matchAll(/^include\("(:[^"]+)"\)$/gm)].map(([, module]) => [accessor(module), module]));
};

// What lets the job skip those tests on a change that touches nothing under core/. The module graph's rules (the root
// build.gradle.kts) don't hold it: they leave the test source sets out. This follows every module a build script
// names, whichever source set names it, which is more than the tests need.
test("the Apple-only tests reach core modules alone, all the way down their dependencies", () => {
  const modules = modulesByAccessor();
  const pending = gradleTasks("Run the Apple-only tests").map((task) => {
    const module = task.match(/^((?::[\w-]+)+):[\w-]+$/)?.[1];
    assert.ok(module, `${task} names no module, so it would run in every one`);
    return { module, from: "the workflow" };
  });
  const reached = new Set();

  assert.ok(pending.length > 0);
  while (pending.length > 0) {
    const { module, from } = pending.pop();
    assert.match(module ?? "", /^:core:/, `${from} reaches a module outside core/: widen the script's tests rule`);
    if (reached.has(module)) continue;
    reached.add(module);
    const script = readFileSync(join(ROOT, ...module.slice(1).split(":"), "build.gradle.kts"), "utf8");
    for (const [name] of script.matchAll(/\bprojects(?:\.\w+)+/g)) {
      pending.push({ module: modules.get(name), from: `${module}, through ${name},` });
    }
    for (const [, path] of script.matchAll(/\bproject\(\s*(?:path\s*=\s*)?"(:[^"]+)"/g)) {
      pending.push({ module: path, from: `${module}, through project("${path}"),` });
    }
  }
});

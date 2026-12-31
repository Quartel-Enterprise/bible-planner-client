// The tests of ios-app-look-at-what-the-change-reaches.sh, which tells ios-app.yml which of its macOS jobs and Gradle
// steps a pull request's change lets it skip, and of what that workflow does with the answers:
// node --test scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs
//
// Each case is a repository of two commits in a temporary folder, the base and the change, as the job checks out
// GitHub's merge of the pull request and its first parent.

import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readdirSync, readFileSync, renameSync, rmSync, writeFileSync } from "node:fs";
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
const NOT_APPLE = ["androidMain", "androidHostTest", "jvmMain", "jvmTest", "jsMain", "jsTest", "webMain", "watchosMain"];
// The build scripts of the modules no Apple target is built from, one for each folder the workflow leaves out.
const NOT_APPLE_SCRIPTS = [
  "android/feature/read/build.gradle.kts",
  "androidApp/build.gradle.kts",
  "wearApp/build.gradle.kts",
  "tools/agent-cli/build.gradle.kts",
  "windows/bridge/build.gradle.kts",
  "webBridge/build.gradle.kts",
];
const WATCH_SWIFT = "iosApp/watchApp/WatchApp.swift";
const EVERYTHING = { apple: "true", kotlin: "true", tests: "true", watch: "true" };
const NO_WATCH = { ...EVERYTHING, watch: "false" };
const NO_CORE = { apple: "true", kotlin: "true", tests: "false", watch: "false" };
const NO_KOTLIN = { apple: "true", kotlin: "false", tests: "false", watch: "false" };
const NOTHING = { apple: "false", kotlin: "false", tests: "false", watch: "false" };
const WATCH_ALONE = { ...NOTHING, watch: "true" };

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

/** What the script answers for a pull request that moves a file, which git reads as a rename. */
const reachByMoving = (from, to) => {
  write([from]);
  commit("base");
  mkdirSync(dirname(join(folder, to)), { recursive: true });
  renameSync(join(folder, from), join(folder, to));
  commit("change");
  return answers();
};

test("a change to the Swift apps alone reaches no Kotlin", () => {
  const changed = [SWIFT, "iosApp/macosApp/MacApp.swift"];

  assert.deepEqual(reach(changed), NO_KOTLIN);
});

for (const path of [
  "iosApp/iosApp.xcodeproj/project.pbxproj",
  "iosApp/Configuration/Config.xcconfig",
  "iosApp/iosApp/NativeScreens/NativeLocalization.swift",
  "iosApp/iosApp/NativeScreens/Listening/ListeningSpeedNumber.swift",
  "iosApp/iosApp/NativeScreens/UserClock.swift",
  "iosApp/iosApp/Fonts/lora.ttf",
  "iosApp/iosApp/Services/AppCheck/AppCheckConfiguration.swift",
  "iosApp/iosApp/Services/Crashlytics/IosCrashReporter.swift",
]) {
  test(`${path} reaches every Swift app and no Kotlin`, () => {
    assert.deepEqual(reach([path]), { ...NO_KOTLIN, watch: "true" });
  });
}

for (const path of [WATCH_SWIFT, "iosApp/watchWidgets/WatchWidgetsBundle.swift", "watchShared/src/watchosMain/kotlin/WatchKoin.kt"]) {
  test(`${path} reaches the watch app alone`, () => {
    assert.deepEqual(reach([path]), WATCH_ALONE);
  });
}

for (const path of ["iosApp/watchApp/Info.plist", "iosApp/watchWidgets/Info.plist"]) {
  test(`${path} reaches the iPhone app too, which Xcode checks it against as it embeds the watch's`, () => {
    assert.deepEqual(reach([path]), { ...NO_KOTLIN, watch: "true" });
  });
}

for (const sourceSet of ["jvmTest", "commonTest"]) {
  test(`the watch's ${sourceSet} alone asks for no Mac`, () => {
    assert.deepEqual(reach([`watchShared/src/${sourceSet}/kotlin/WatchModulesTest.kt`]), NOTHING);
  });
}

for (const path of [
  "core/watch/src/commonMain/kotlin/WatchTodayPresenter.kt",
  "core/presentation/src/commonMain/kotlin/FlowWatcher.kt",
  "core/provider/app_check/src/commonMain/kotlin/AppCheckTokenProvider.kt",
  "core/provider/crashlytics/src/commonMain/kotlin/CrashReporter.kt",
]) {
  test(`${path}, which the watch app's Swift uses, reaches everything`, () => {
    assert.deepEqual(reach([path]), EVERYTHING);
  });
}

for (const sourceSet of ["appleTest", "watchosTest"]) {
  test(`the watch's ${sourceSet} alone doesn't build the watch app`, () => {
    assert.equal(reach([`watchShared/src/${sourceSet}/kotlin/WatchKoinTest.kt`]).watch, "false");
  });
}

test("a Swift package's bump reaches the watch app, which links Firebase's App Check", () => {
  assert.deepEqual(reach(["iosApp/iosApp.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/Package.resolved"]), {
    ...NO_KOTLIN,
    watch: "true",
  });
});

test("a change to the watch app doesn't hide one to the iPhone's", () => {
  assert.deepEqual(reach([WATCH_SWIFT, SWIFT]), { ...NO_KOTLIN, watch: "true" });
});

test("what the Apple apps aren't built from doesn't count next to the Swift apps", () => {
  const changed = [
    SWIFT,
    "release-notes/unreleased/login.json",
    "docs/ci.md",
    "core/image/README.md",
    "web/src/App.tsx",
    "android/feature/read/src/main/kotlin/Read.kt",
    "scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs",
    ...NOT_APPLE.map((sourceSet) => `core/image/src/${sourceSet}/kotlin/Photo.kt`),
  ];

  assert.deepEqual(reach(changed), NO_KOTLIN);
});

for (const path of [
  "feature/login/src/commonMain/kotlin/LoginViewModel.kt",
  "feature/login/build.gradle.kts",
  "shared/src/appleMain/kotlin/NativeLogin.kt",
  "shared/src/storeScreenshots/kotlin/Seed.kt",
]) {
  test(`${path} reaches the Kotlin build, not the Apple-only tests`, () => {
    assert.deepEqual(reach([path]), NO_CORE);
  });
}

for (const folder of ["storeScreenshotsReading", "appleStoreScreenshotsStorage"]) {
  test(`shared/src/${folder}, which :watchShared compiles too, reaches the watch app`, () => {
    assert.equal(reach([`shared/src/${folder}/kotlin/Sample.kt`]).watch, "true");
  });
}

for (const path of [
  "core/image/src/appleMain/kotlin/PhotoSize.kt",
  "core/model/src/commonMain/kotlin/Verse.kt",
  "core/provider/billing/src/macosTest/kotlin/MacBillingTest.kt",
  "core/provider/billing/src/commonTest/kotlin/BillingTest.kt",
  "core/provider/billing/build.gradle.kts",
  "core/provider/room/schemas/AppDatabase/27.json",
]) {
  test(`${path} reaches everything but the watch app`, () => {
    assert.deepEqual(reach([path]), NO_WATCH);
  });
}

for (const path of [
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
    assert.deepEqual(reach([path]), EVERYTHING);
  });
}

for (const sourceSet of NOT_APPLE) {
  test(`${sourceSet} alone asks for no Mac`, () => {
    assert.deepEqual(reach([`core/image/src/${sourceSet}/kotlin/Photo.kt`]), NOTHING);
  });
}

for (const path of NOT_APPLE_SCRIPTS) {
  test(`${path}, of a module no Apple target is built from, asks for no Mac`, () => {
    assert.deepEqual(reach([path]), NOTHING);
  });
}

test("the build scripts no Apple target is built from don't hide a change to core", () => {
  assert.deepEqual(reach([...NOT_APPLE_SCRIPTS, "core/model/src/commonMain/kotlin/Verse.kt"]), NO_WATCH);
});

test("the watch framework's build script still reaches the watch app", () => {
  assert.equal(reach(["watchShared/build.gradle.kts"]).watch, "true");
});

test("the Windows app and its bridge, build script included, ask for no Mac", () => {
  const changed = ["windows/bridge/build.gradle.kts", "windows/bridge/src/main/kotlin/Main.kt", "windows/app/App.xaml.cs"];

  assert.deepEqual(reach(changed), NOTHING);
});

test("a change to the Windows app doesn't hide one to a module's build script", () => {
  assert.deepEqual(reach(["windows/bridge/build.gradle.kts", "feature/login/build.gradle.kts"]), NO_CORE);
});

test("the web app and its bridge, build script included, ask for no Mac", () => {
  const changed = ["webBridge/build.gradle.kts", "webBridge/src/jsMain/kotlin/MainPresenter.kt", "web/src/App.tsx"];

  assert.deepEqual(reach(changed), NOTHING);
});

test("a change to the web app's bridge doesn't hide one to a module's build script", () => {
  assert.deepEqual(reach(["webBridge/build.gradle.kts", "feature/login/build.gradle.kts"]), NO_CORE);
});

test("a presenter moved from the web app's bridge into :shared reaches the Apple apps", () => {
  const moved = reachByMoving("webBridge/src/jsMain/kotlin/Host.kt", "shared/src/commonMain/kotlin/Host.kt");

  assert.deepEqual(moved, NO_CORE);
});

test("Markdown inside a module asks for no Mac", () => {
  assert.deepEqual(reach(["core/image/README.md"]), NOTHING);
});

// The workflow starts on the pull request's own diff, and the merge's diff against the tip of its base can be left
// with none of it: the upper pull request of a stack, once the lower one was squashed into main.
test("a change to what the Apple apps aren't built from asks for no Mac", () => {
  const changed = ["web/src/App.tsx", "release-notes/unreleased/login.json", "scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs"];

  assert.deepEqual(reach(changed), NOTHING);
});

test("a file moved out of a module still counts as a change to it", () => {
  assert.deepEqual(reachByMoving("core/model/src/commonMain/kotlin/Verse.kt", "iosApp/iosApp/Verse.kt"), NO_WATCH);
});

// What a filter on the new path alone would miss: the Apple code that used the file no longer compiles.
test("a file moved into a source set no Apple target compiles still counts as a change to the one it left", () => {
  const moved = reachByMoving("core/model/src/commonMain/kotlin/Verse.kt", "core/model/src/androidMain/kotlin/Verse.kt");

  assert.deepEqual(moved, NO_WATCH);
});

test("a name with an accent is read as it is", () => {
  assert.deepEqual(reach(["core/model/src/commonMain/kotlin/Oração.kt"]), NO_WATCH);
});

test("a change with no file counts as a change to everything", () => {
  assert.deepEqual(reach([]), EVERYTHING);
});

test("a diff that fails counts as a change to everything", () => {
  // One commit: the base the job compares with was not fetched.
  commit("alone");

  assert.deepEqual(answers(), EVERYTHING);
});

// What the workflow does with those answers.

/** GitHub's filter patterns: `**` + `/` is any folders or none, `**` anything, `*` anything but a slash. */
const toRegExp = (pattern) =>
  new RegExp(
    `^${pattern
      .split(/(\*\*\/|\*\*|\*)/)
      .map((part) => ({ "**/": "(?:.*/)?", "**": ".*", "*": "[^/]*" })[part] ?? part.replace(/[.+?^${}()|[\]\\]/g, "\\$&"))
      .join("")}$`,
  );

/** The `paths` list of the event of this name, empty when it has none. */
const pathsOf = (event) => {
  const lines = WORKFLOW.split("\n");
  const from = lines.indexOf(`  ${event}:`);
  const next = lines.findIndex((line, index) => index > from && /^ {0,2}\S/.test(line));
  const declared = lines.findIndex((line, index) => index > from && index < next && /^\s+paths:\s*$/.test(line));
  const patterns = [];
  for (const line of from < 0 || declared < 0 ? [] : lines.slice(declared + 1)) {
    const item = line.match(/^\s+- '(.*)'\s*$/);
    if (item) patterns.push(item[1]);
    else if (!/^\s+#/.test(line)) break;
  }
  return patterns;
};
const PATHS = pathsOf("push").map((pattern) => {
  const negative = pattern.startsWith("!");
  return { pattern, negative, regExp: toRegExp(negative ? pattern.slice(1) : pattern) };
});

/** Whether a push to main of a change to this path alone starts the workflow: the last pattern that matches it decides. */
const starts = (path) => PATHS.reduce((started, { negative, regExp }) => (regExp.test(path) ? !negative : started), false);

// A labeled pull request always gets a run, which merge-when-green waits for, and the script leaves out what its change
// doesn't reach. watch-app never runs on main, where xcode-build builds the watch app inside the iPhone's: a change to
// the watch app alone has to start that run, since no job built it on an unlabeled pull request.
test("a pull request starts the workflow whatever it changes, and main on the watch app too", () => {
  assert.deepEqual(pathsOf("pull_request"), []);
  assert.ok(PATHS.length > 0);
  assert.ok(pathsOf("push").includes("watchShared/**"));
  const scripts = NOT_APPLE_SCRIPTS.map((path) => `!${path.split("/")[0]}/**/*.gradle.kts`);
  assert.deepEqual(pathsOf("push").filter((pattern) => pattern.startsWith("!")), [...scripts, "!**/*.md"]);
  assert.match(WORKFLOW, /\n {2}xcode-build:\n/);
});

test("main starts the workflow on what the Apple apps are built from, and on nothing else", () => {
  const starting = [
    SWIFT,
    WATCH_SWIFT,
    "watchShared/src/watchosMain/kotlin/WatchKoin.kt",
    "shared/src/commonMain/kotlin/App.kt",
    "core/image/src/appleMain/kotlin/PhotoSize.kt",
    "core/provider/billing/src/commonTest/kotlin/BillingTest.kt",
    "feature/login/build.gradle.kts",
    "watchShared/build.gradle.kts",
    "build.gradle.kts",
    "gradle/libs.versions.toml",
    "version.xcconfig",
    "scripts/ci/ios-app-look-at-what-the-change-reaches.sh",
    // The script, not `paths`, tells the source sets no Apple target compiles apart: it sees where a file moved from.
    "core/image/src/androidMain/kotlin/Photo.android.kt",
  ];
  const skipped = [
    "core/image/README.md",
    "docs/ci.md",
    "web/src/App.tsx",
    "android/feature/read/src/main/kotlin/Read.kt",
    ...NOT_APPLE_SCRIPTS,
    "scripts/heavy-check.sh",
    "scripts/ci/ios-app-look-at-what-the-change-reaches.test.mjs",
  ];

  assert.deepEqual(starting.filter((path) => !starts(path)), []);
  assert.deepEqual(skipped.filter(starts), []);
});

// A path main starts the workflow on and the script didn't know would skip every macOS job of a labeled pull request
// without failing anything.
for (const { pattern } of PATHS.filter(({ negative }) => !negative)) {
  test(`a change under ${pattern} starts the workflow and asks for a Mac`, () => {
    const path = pattern.replaceAll("**", "any/folder").replaceAll("*", "any");

    assert.ok(starts(path));
    const { apple, watch } = reach([path]);
    assert.ok(apple === "true" || watch === "true");
  });
}

test("the macOS jobs and macos-app's Gradle steps follow the script's answers", () => {
  const labeled = "contains(github.event.pull_request.labels.*.name, 'run-apple-builds')";
  assert.ok(WORKFLOW.includes(`\n  changes:\n    if: >-\n      (github.event_name == 'pull_request' && ${labeled})\n      || inputs.pr\n`));
  assert.match(WORKFLOW, /\n        id: reach\n        run: scripts\/ci\/ios-app-look-at-what-the-change-reaches\.sh\n/);
  for (const answer of Object.keys(EVERYTHING)) {
    assert.ok(WORKFLOW.includes(`\n      ${answer}: \${{ steps.reach.outputs.${answer} }}\n`), `the changes job hands ${answer} on`);
  }
  const requested = `(github.event_name != 'pull_request' || ${labeled})`;
  const asked = (answer) => `&& needs.review-gate.outputs.proceed != 'false' && needs.changes.outputs.${answer} != 'false' }}`;
  assert.equal(WORKFLOW.split(`\n    needs: [review-gate, changes]\n    if: >-\n      \${{ !cancelled() && ${requested}\n      ${asked("apple")}\n`).length - 1, 2);
  assert.ok(WORKFLOW.includes(`\n  watch-app:\n    needs: [review-gate, changes]\n    if: >-\n      \${{ github.event_name != 'push' && !cancelled() && ${requested}\n      ${asked("watch")}\n`));
  for (const [step, answer] of [
    ["Compile every module for macOS", "kotlin"],
    ["Run the Apple-only tests", "tests"],
  ]) {
    assert.ok(WORKFLOW.includes(`\n      - name: ${step}\n        if: needs.changes.outputs.${answer} != 'false'\n`), `${step} follows ${answer}`);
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

/** The modules the convention plugins of build-logic name, in a build script or in their Kotlin. */
const modulesOfConventionPlugins = (modules) => {
  const known = new Set(modules.values());
  const buildLogic = join(ROOT, "build-logic");
  return readdirSync(buildLogic, { recursive: true })
    .filter((file) => /\.kts?$/.test(file) && !/(^|\/)(build|\.[^/]+)\//.test(file))
    .flatMap((file) => [...readFileSync(join(buildLogic, file), "utf8").matchAll(/"(:[\w:-]+)"/g)].map(([, module]) => module))
    .filter((module) => known.has(module));
};

// What lets macos-app skip those tests on a change that touches nothing under core/. The module graph's rules (the root
// build.gradle.kts) don't hold it: they leave the test source sets out. This follows every module a build script
// names, whichever source set names it, which is more than the tests need.
test("the Apple-only tests reach core modules alone, all the way down their dependencies", () => {
  const modules = modulesByAccessor();
  const pending = gradleTasks("Run the Apple-only tests").map((task) => {
    const module = task.match(/^((?::[\w-]+)+):[\w-]+$/)?.[1];
    assert.ok(module, `${task} names no module, so it would run in every one`);
    return { module, from: "The workflow" };
  });
  // A plugin adds a module to the ones that apply it without their build scripts saying so, so every module a plugin
  // names counts as one the tests reach. Not those under android/: they have no Apple target to be reached from.
  for (const module of modulesOfConventionPlugins(modules)) {
    if (!module.startsWith(":android:")) pending.push({ module, from: "A convention plugin" });
  }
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

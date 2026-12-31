// The tests of the path filters of build-and-test.yml, web.yml and windows.yml (docs/ci.md, "What build-and-test leaves
// out"). A filter that skips too much fails nothing, so what each has to start on is held here:
// node --test scripts/ci/workflow-path-filters.test.mjs

import assert from "node:assert/strict";
import { test } from "node:test";

import { pathFilter, workflow } from "./workflow-test-kit.mjs";

const EVENTS = ["pull_request", "push"];
const WORKFLOWS = ["build-and-test", "web", "windows"];
const filters = Object.fromEntries(
  WORKFLOWS.map((name) => [name, EVENTS.map((event) => pathFilter(workflow(name), event))]),
);

for (const name of WORKFLOWS) {
  test(`${name} starts on the same changes on a pull request and on main`, () => {
    const [pullRequest, push] = filters[name];

    assert.deepEqual(pullRequest.patterns, push.patterns);
  });
}

for (const [files, expected] of [
  // Read by every build
  [["core/model/src/commonMain/kotlin/Verse.kt"], WORKFLOWS],
  [["core/model/build.gradle.kts"], WORKFLOWS],
  [["feature/verse/share/build.gradle.kts"], WORKFLOWS],
  [["shared/build.gradle.kts"], WORKFLOWS],
  [["build-logic/convention/build.gradle.kts"], WORKFLOWS],
  [["build.gradle.kts"], WORKFLOWS],
  [["settings.gradle.kts"], WORKFLOWS],
  [["version.xcconfig"], WORKFLOWS],
  [["newModule/build.gradle.kts"], WORKFLOWS],
  // The build scripts of modules the web and the Windows apps aren't built from
  [["android/feature/read/build.gradle.kts"], ["build-and-test"]],
  [["androidApp/build.gradle.kts"], ["build-and-test"]],
  [["wearApp/benchmark/build.gradle.kts"], ["build-and-test"]],
  [["watchShared/build.gradle.kts"], ["build-and-test"]],
  [["tools/agent-cli/build.gradle.kts"], ["build-and-test"]],
  [["webBridge/build.gradle.kts"], ["build-and-test", "web"]],
  [["windows/bridge/build.gradle.kts"], ["build-and-test", "windows"]],
  // One of them hides no other change
  [["androidApp/build.gradle.kts", "core/model/src/commonMain/kotlin/Verse.kt"], WORKFLOWS],
  // What the Windows app reads outside windows/
  [["android/feature/read/src/main/res/values-es/strings.xml"], ["build-and-test", "windows"]],
  [["androidApp/src/main/res/values/strings.xml"], ["build-and-test", "windows"]],
  [["android/designsystem/src/main/res/font/lora.ttf"], ["build-and-test", "windows"]],
  [["scripts/store-screenshots/locales.tsv"], ["build-and-test", "windows"]],
  // jvmTest runs the bridge's tests, which read the contract
  [["windows/bridge/src/main/kotlin/Main.kt"], ["build-and-test", "windows"]],
  [["windows/contract/app-state.json"], ["build-and-test", "windows"]],
  // The apps no job of build-and-test builds
  [["iosApp/iosApp/iOSApp.swift"], []],
  [["web/src/App.tsx"], ["web"]],
  [["windows/app/App.xaml.cs", "windows/client/Bridge.cs", "windows/client.tests/BridgeTests.cs"], ["windows"]],
  [["windows/store-listing/es/listing.txt"], ["windows"]],
  [["web/src/App.tsx", "androidApp/src/main/kotlin/MainActivity.kt"], ["build-and-test", "web"]],
  [["docs/ci.md", "core/image/README.md"], []],
]) {
  test(`${files.join(" and ")} starts ${expected.join(", ") || "none of them"}`, () => {
    const started = WORKFLOWS.filter((name) => filters[name].every((filter) => filter.starts(files)));

    assert.deepEqual(started, expected);
  });
}

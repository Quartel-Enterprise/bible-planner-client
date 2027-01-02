# Testing guide

Conventions for automated tests in this project. Follow these when adding or changing tests.

- [Test structure: Given / When / Then](given-when-then.md)
- [The `prepareScenario` factory](prepare-scenario.md)
- [Fakes & coroutine testing](fakes-and-coroutines.md)
- [Screenshot tests](screenshot-tests.md)
- [End-to-end flows](end-to-end-tests.md)

## At a glance

- Tests live in each module's `src/commonTest` and run on the JVM target (`:module:jvmTest`) and on the Android host (`:module:testAndroidHostTest`).
- A module with a `src/commonTest` directory declares `withHostTest {}` in its `android {}` block; otherwise AGP warns on every build that the directory exists but android host tests are not enabled.
- A test that needs the JVM runtime goes in `src/jvmTest` instead: e.g. Room migration specs (the bundled SQLite driver has no native library on the Android host).
- A test of an `androidMain` class that needs the Android runtime goes in `src/androidHostTest`, under Robolectric. `jvmTest` doesn't reach it: CI runs only the packages its `build` job names in `--tests`, so a test in another package needs its own entry there.
- Compose UI tests (`*UiTest`, `runComposeUiTest`) left with the shared Compose UI; Compose's `ui-test` is now used by `:androidApp`'s end-to-end flows and by the watch's screen tests.
- Screenshot tests left with the shared screens they covered; no native screen has them yet. See [Screenshot tests](screenshot-tests.md).
- CI runs `./gradlew jvmTest` on every pull request that changes something it builds or reads (see [docs/ci.md](../ci.md#what-build-and-test-leaves-out)), together with the coverage rules: 80% of the lines, for the merged report and for each new file — see [docs/code-quality.md](../code-quality.md#test-coverage). The `ui-tests` workflow runs `:androidApp`'s end-to-end flows on an emulator, every night on `main` and on every push to a pull request labeled `run-ui-tests` whose change reaches the Android app, not on every pull request — see [docs/ci.md](../ci.md#tests-off-the-pull-request-path).
- Stack: `kotlin.test` + `kotlinx-coroutines-test`, and Compose's `ui-test` for `:androidApp`'s end-to-end flows and the watch's screens. No mocking library — collaborators are faked by hand.
- Every test body is split into **Given / When / Then** sections.
- Each test class ends with a single `prepareScenario(...)` factory that assembles the system under test and its fakes, so tests don't repeat instantiation.
- Test names may only hold letters, digits, spaces, `-` and `_`: in a module with device tests they are dexed for Android, and D8 rejects an apostrophe or a comma ("the reading of today", not "today's reading").
- ktlint enforces the test structure: the `GIVEN … WHEN … THEN …` names, the three sections and the `prepareScenario` rules are custom `quare` rules that run on every test source set (`./scripts/ktlint.sh`). See the Enforcement sections of [given-when-then.md](given-when-then.md#enforcement) and [prepare-scenario.md](prepare-scenario.md#enforcement).

## What is covered where

| Level | What it exercises | Where it lives | Runs on | CI job |
| --- | --- | --- | --- | --- |
| Unit tests | a use case, repository, mapper or ViewModel, with its collaborators faked by hand | each module's `src/commonTest` (`src/jvmTest` when it needs the JVM) | JVM, Android host | `unit-tests` in `build-and-test`, with the 80% coverage rules |
| Android service tests | a service in `androidMain`, started as the system starts it | the module's `src/androidHostTest` | Robolectric | `build` in `build-and-test` |
| Watch screen tests | one screen of the Wear OS app in a given state: what it shows on a small round watch and what each tap sends | `wearApp/src/test`, over `WearScreenTest` | Robolectric | `build` in `build-and-test` |
| End-to-end flows | the whole app from launch, through the real navigation, ViewModels, Room and DataStore, with only the outside world faked | `androidApp/src/androidTest/.../e2e` on the native Android root | Android device | `ui-tests` (`android`) |

A flow that crosses screens belongs in the end-to-end flows, and every branch of the logic behind a
screen in the unit tests: they are much cheaper to run and to read when they fail.

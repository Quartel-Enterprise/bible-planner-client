# Bible Planner — Architecture Guide for AI Assistants

This document describes the architecture conventions of this project. Follow these patterns exactly when creating new features or modifying existing ones.

- [@docs/architecture/stack.md](architecture/stack.md)
- [@docs/architecture/module-structure.md](architecture/module-structure.md)
- [@docs/architecture/state-management.md](architecture/state-management.md)
- [@docs/architecture/use-cases.md](architecture/use-cases.md)
- [@docs/architecture/dependency-injection.md](architecture/dependency-injection.md)
- [@docs/architecture/navigation.md](architecture/navigation.md)
- [@docs/architecture/data-sources.md](architecture/data-sources.md)
- [@docs/architecture/new-feature-checklist.md](architecture/new-feature-checklist.md)
- [@docs/architecture/pr-guidelines.md](architecture/pr-guidelines.md)
- [@docs/architecture/native-ui-migration.md](architecture/native-ui-migration.md)
- [docs/architecture/wear-app.md](architecture/wear-app.md), for the Wear OS app
- [docs/architecture/watchos-app.md](architecture/watchos-app.md), for the Apple Watch app
- [docs/architecture/home-widgets.md](architecture/home-widgets.md), for the home screen widgets
- [docs/architecture/windows-app.md](architecture/windows-app.md), for the Windows app and its bridge
- [@docs/architecture/code-style.md](architecture/code-style.md)
- [@docs/architecture/dry.md](architecture/dry.md)
- [@docs/architecture/coroutine-error-handling.md](architecture/coroutine-error-handling.md)
- [@docs/analytics/README.md](analytics/README.md)
- [@docs/testing/README.md](testing/README.md)
- [@docs/performance.md](performance.md)
- [@docs/store-listing-screenshots.md](store-listing-screenshots.md)
- [@docs/store-listing-metadata.md](store-listing-metadata.md)
- [@docs/store-video.md](store-video.md)
- [docs/microsoft-store.md](microsoft-store.md), for the Windows app's listing and submission
- [@docs/getting-started.md](getting-started.md)
- [@docs/agent-cli.md](agent-cli.md)
- [docs/mac-app-driver.md](mac-app-driver.md), to look at and drive the Debug Mac app
- [@docs/code-quality.md](code-quality.md)
- [@docs/ci.md](ci.md)
- [@docs/release-notes.md](release-notes.md)
- [@docs/third-party-notices.md](third-party-notices.md)

To check a ViewModel, use case or repository change in the running app without a simulator, drive it
headlessly with `scripts/agent-cli.sh` (see [docs/agent-cli.md](agent-cli.md)).

Close what you open. Build the Mac app into your checkout (`xcodebuild -derivedDataPath
iosApp/build/DerivedData`, the gitignored folder CI uses), not into Xcode's default
`~/Library/Developer`: `scripts/close-task-apps.sh` only treats a build inside the checkout as the
task's own. After launching the app to look at a screen, run that script as soon as you have what you
needed (the screenshot, the check), and again before you report the task done: several sessions work at
once, and each copy left running stays in the user's Dock. The same goes for a simulator, an emulator,
a dev server or a browser tab you started.

Look at the apps without computer use. Its approvals last one session, so every session that uses it stops
to ask the user:

- **Android and Wear OS**: drive the emulator with `adb` alone (`shell input`, `shell uiautomator dump`,
  `exec-out screencap -p`), as [task-emulator.md](../.claude/skills/task-emulator.md) sets it up. That file
  copies a phone (`Pixel_9`): for the Wear OS app, copy a Wear OS AVD the same way, asking the user which one
  when `emulator -list-avds` shows none.
- **iOS, iPadOS and watchOS**: use the iOS Simulator tool (`mcp__Claude_Code_iOS_Simulator__control`), which asks once
  per simulator. So, unlike on Android, a task shares the simulators already on the Mac instead of creating
  its own: each new one is a new request.
  - Name one of these in `device`: `iPhone 18 Pro`, `iPhone 17e` when the first is in use,
    `iPad Air 11-inch (M4)` for the iPad, `iPhone Duo` only for its postures, `Apple Watch Series 12 (46mm)`
    for the watch app and `Apple Watch SE 3 (40mm)` for its smallest screen, or when the first is in use. If all that fit are
    in use, take another one that Xcode installed. If the Mac has none that fits, ask the user. The
    `Store screenshots …` simulators belong to the scripts that make them.
  - A simulator that is already booted (`xcrun simctl list devices booted`) is in use, by another session or
    by the user: leave it alone. Shut down the one you booted (`xcrun simctl shutdown <udid>`) as soon as you
    have what you needed.
  - The user's app and data may be on it: install over the app, and never uninstall it or erase the simulator.
  - When the user declines a request or leaves it unanswered, don't reach the simulator another way.
- **Mac**: drive copies of the Debug build with `scripts/mac-app-driver/mac.sh`, as
  [mac-app-driver.md](mac-app-driver.md) says: it reads the accessibility tree, presses, types and takes pictures
  of the app's window from inside the app, signed out or in a test account, without the mouse, the keyboard or the
  screen. Read there what the driver itself causes and what never to press before calling something a bug. To only
  photograph a window of an app you launched another way, `screencapture -x -o -l <window number>` does it, as in
  [capture-mac.sh](../scripts/store-screenshots/capture-mac.sh): `CGWindowListCopyWindowInfo` gives the number of
  the window of the process you launched.
- **Web**: use the browser tools on the dev server.

Run every heavy build (`./gradlew`, `xcodebuild`, `scripts/readme-hero/generate.sh`) through
`./scripts/heavy-check.sh <command>`, in the background. It queues the builds of every checkout of this
Mac, Blitz Split's included: two or three Gradle and Kotlin/Native daemons side by side swap, and a
check of minutes takes an hour.

Write code, comments, docs, commit messages and pull requests in English, even when the conversation is in
another language. User-facing strings are the exception: they are translated in each `strings.xml`.

## Who writes the unit tests

Once the production code compiles, and before `create-pr`, decide who writes the unit tests. The
`write-tests` skill writes them in a subagent that doesn't see this conversation: it lists the cases
from the intent you hand it, not from the code you just wrote, so it catches what your own tests
would restate. Reading the testing docs, the fakes and the module's style costs it a few minutes,
which only pays off when there are enough cases.

Look only at the production code the change adds or changes that Kover measures (see
[What is measured](code-quality.md#what-is-measured)): not composables, `di` packages, `*Root` and
`*Navigation` entries, interfaces, models without logic, or `androidMain`/`iosMain`/`mobileMain`.
List the cases that code needs and no existing test covers yet: a new class with logic (use case,
repository, mapper, data source, coordinator, ViewModel), a new public function, a newly handled
`UiEvent`, a new `if`/`when`/`catch`/early-return branch that changes the result.

| The change | Who writes the tests |
| --- | --- |
| 3 or more new cases | `write-tests` |
| 1 or 2 new cases | you |
| A bug fix | you write the regression test, first, failing before the fix: you reproduced the bug. New behavior the fix adds beyond that follows the rows above |
| A behavior change that existing tests now contradict | you update those assertions, since you know what changed on purpose. New cases follow the rows above |
| No new case: a refactor whose existing tests pass unchanged, or only code Kover leaves out | nobody: the existing tests are the spec, and screens get UI or screenshot tests, not unit tests |

Calling `write-tests`:

- One call per module, so each run reads only that module's fakes and style. Run them one after the
  other: they build the same checkout.
- Pass the intent as a reviewer would need it: what the change is meant to do, the edge cases that
  matter (logged out, free vs Pro, offline, empty, a server error, another platform), and any
  decision taken in this conversation. Not how the code does it: that is what the tests check.
- Pass the classes to cover and the worktree path, if any.
- For each suspected bug it reports, fix the code. If the intent you passed was wrong instead, fix
  the test and tell the user.

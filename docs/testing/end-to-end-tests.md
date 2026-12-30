# End-to-end flows

The end-to-end flows drive the whole app from launch, the way a user would: the real navigation,
ViewModels, use cases, Room and DataStore, with only the outside world replaced. They are Compose UI
tests, written with Jetpack Compose's `ui-test`. They drive the native Android root and live in
`androidApp/src/androidTest/kotlin/com/quare/bibleplanner/e2e`. The shared Compose root they used to
drive on the JVM is drawn by no platform anymore, so those flows were removed (see
[the native UI migration](../architecture/native-ui-migration.md)). iOS, macOS and the web have no
end-to-end flows yet.

The harness they run on (`E2eApp`, `e2eKoinModule`, `FakeSupabaseServer`, the helpers in
`E2eInteractions.kt`) is in the test-only module `:shared:testing`. `E2eApp` takes an `E2ePlatform`:
`AndroidE2ePlatform`, in `:shared:testing`'s `androidMain`, starts the graph `MainApplication` starts,
from `:shared`'s `androidPlatformModules`, plus the modules it is handed: `:androidApp`'s flows hand it
`androidAppModule`, so `MainActivity` draws the native root.

| Flow | Test |
| --- | --- |
| Plan → day → reading: read the first day's chapters, then see the day complete and the plan progress move | `PlanReadingFlowUiTest` |
| Books → chapter: open a book, read a chapter, see it counted in the book's progress | `BookChapterFlowUiTest` |
| Verse note: save a note on a verse, reopen the chapter, see it again; the free-notes limit offers Pro; write a note by hand, reopen it and go on from the drawing, with undo, redo and the eraser, and clear it after the confirmation | `VerseNoteFlowUiTest` |
| Preferences: the theme darkens the screen, the language translates it, a Bible version is downloaded and shown | `PreferencesFlowUiTest` |
| Annotations: marked verses show up under Profile → Annotations, opening one lands the reader on that verse, the search narrows the list and removing an item updates the Profile summary | `AnnotationsFlowUiTest` |
| A phrase inside a verse: holding a word selects it, and a tap, a slide without lifting or a handle takes it further; "Whole verse" goes back to the verse; a phrase with a colour is selected again by a tap, and Annotations lists only its words | `PhraseHighlightFlowUiTest` |
| A stylus in the reader: a stroke over the words highlights them without a panel and can be undone, a cancelled one or one from beside the text leaves nothing, a tap, a hold and a handle work as with a finger, and the text never scrolls under it | `StylusHighlightFlowUiTest` |
| The notes' margin on a tablet: a stylus writes beside a verse and the note is there on reopening, a finger only scrolls, a tap opens a typed note, the free-notes limit offers Pro and drops the strokes, and the study takes the margin's place while open. It uses `E2eWindow.TABLET`, which gives the phone's screen the width of a tablet | `NoteMarginFlowUiTest` |
| The reader's "More options" menu: the reading ruler shortcut turns the ruler on and off (in a wide window the ruler shows its floating bar, whose close button turns it off), Annotations opens its screen, and Reading appearance opens its sheet from the menu on a phone held upright and from the bar's button in a wide window | `ReaderMoreOptionsFlowUiTest` |
| Unmarking a finished book: cancelling the question keeps every chapter read, confirming unmarks them all | `BookUnmarkAllFlowUiTest` |
| The day's "Mark as read" button marks every passage and takes them back | `DayReadFlowUiTest` |
| The reader's controls: the read pill takes a read chapter back to unread, and the phone layout's chapter toolbar walks to the next chapter and back; the phone's bar, slid away while reading, comes back at the chapter's end and marks it as read | `ReaderControlsFlowUiTest` |

Each flow runs with the phone in portrait, and most of them in landscape too (`E2eWindow.WIDE`).
Landscape is past the 700 dp at which the app switches to its two-pane layouts.

## What is real and what is fake

`E2eApp` starts Koin with `initializeKoin`, the app's own entry point, plus `e2eKoinModule`, which
overrides what reaches outside the process:

| Real | Fake |
| --- | --- |
| Room, in memory, a new database per test | the Supabase client: a `MockEngine` (`FakeSupabaseServer`) that serves two Bible versions from Storage and answers every other call as it would a signed-out user |
| DataStore, on a file in a new temporary directory per test | billing: a free user, no store (`Purchases` is an expect class, so the domain interfaces are faked) |
| the bundled books and reading plans | remote config (every key at its default, but the ones a flow turns on with `turnOnRemoteConfig`), analytics and crash reporting (no-ops) |
| every use case, repository and ViewModel, and the Bible download pipeline | the clock, fixed on 2 March 2026, so the plan starts that day and day 1 is today |
| | connectivity (always online) and the download notifier (silent) |

The Bible text is not bundled: the app downloads it from Supabase Storage. `FakeSupabaseServer`
serves every chapter of two English versions, `WEB` and `KJV`, with verses that read like
`WEB Gn 1:3`, so a test can tell which version and chapter is on screen. Every flow downloads a whole
version before it starts, so what Storage serves decides how long each one takes: each book comes in
one file, as in production, and each chapter has only the verses the app seeds it with.

Before the app is shown, `E2eApp` does what a first launch does: it seeds the books, lists the Bible
versions, sets the language to English and downloads `WEB`. A test adds its own state in the
`arrange` block of `launch`, through the app's use cases, such as the day notes that put a free user
at the notes limit.

## A clean state for every flow

Each test gets a new Koin graph, a new in-memory database and a new DataStore file, and `stop()`
clears the ViewModels, cancels the app's own scopes and stops Koin. The database is left open on
purpose: a ViewModel that is still being cancelled may be halfway through a query, and closing the
database under it fails the next test with an uncaught exception.

What outlives a test is put back by the platform: the flows launch the app's own `MainActivity`,
because only that activity reads the language back after a change recreates it. It reads it from
`app_prefs`, which the test sets to English and clears at the end.

That is why no test orchestrator with `clearPackageData` is needed: nothing a flow writes is left on
disk for the next one.

## Writing a flow

- Name the class `*FlowUiTest`.
- Given / When / Then as usual. The **Given** calls `prepareScenario`, which launches the app.
- The app reads Room and DataStore off the main thread, which `waitForIdle` doesn't wait for. Find
  every node through the helpers in `E2eInteractions.kt` (`:shared:testing`): `awaitText`, `awaitNode`, `clickText`,
  `clickDescription` and `click` wait for the node, and the click helpers scroll it into view first,
  since a phone in landscape leaves most lists below the fold. A lazy list doesn't even compose the
  items below the fold, so when a node is still missing after the screen has had 2 seconds to settle,
  every helper looks for it in the lazy lists on screen. With a dialog open, only the dialog's lists
  are scrolled: scrolling the screen behind it would hide the bottom bar. A bar that hides while the
  content scrolls down, like the read screen's top bar, keeps its nodes with no size. Before clicking
  a node outside a list that isn't displayed, the click helpers swipe the lists of its own screen
  down to bring the bar back, as the user would, but never inside a sheet or a dialog, which a swipe
  down can dismiss. A node that still has no size fails the flow right there instead of taking a
  click that lands nowhere. When a node doesn't show up, the error lists every text on screen.
  To check where a screen opened, such as the verse the reader lands on, use `awaitDisplayed`: it
  waits for the node on screen and never scrolls to it.
- Assert what the user sees. A matcher that waits for a state (`isOn()`, a text that only appears
  afterwards) is better than asserting right after a click.
- The screens' strings live in each feature module's `Res`, which is internal, so the flows use the
  English text. The app is always in English when a flow starts.
- Colours are checked through the screen's average luminance (`awaitLightScreen`,
  `awaitDarkScreen`), which holds on any screen and in both windows.

## On the native Android root

The flows run in `:androidApp`'s `src/androidTest` with the `androidAppModule` `MainApplication` binds:
`MainActivity` then draws the native root. `E2eTestRunner` starts the app with `E2eTestApplication`,
which starts no Koin, since `E2eApp` starts a graph per flow. The matchers the native screens need
(the day lists a chapter as one "Genesis 1" headline, for instance) are in `NativeMatchers.kt`.

The test names are backticked sentences, which D8 dexes only from API 30 on, so a build that asks
for one of `:androidApp`'s `*AndroidTest` tasks raises its minSdk to the catalog's `android-deviceTestMinSdk` (30). Another module's task, such as the benchmarks', leaves it alone.

```bash
./gradlew :androidApp:connectedDebugAndroidTest
```

Run them with `connectedDebugAndroidTest`, not `connectedCheck`: only a task whose name ends in
`AndroidTest` raises the minSdk, so `connectedCheck` dexes the test names at the app's own minSdk and
D8 rejects them.

## Running them

The flows run with `connectedDebugAndroidTest`, as above. On a task emulator, build them with
`:androidApp:assembleDebugAndroidTest`, install both `androidApp/build/outputs/apk/debug/androidApp-debug.apk`
and `androidApp/build/outputs/apk/androidTest/debug/androidApp-debug-androidTest.apk`, and run
`com.quare.bibleplanner.test/com.quare.bibleplanner.e2e.E2eTestRunner`, as
[task-emulator.md](../../.claude/skills/task-emulator.md) describes.

`scripts/ui_test_shard.sh` runs them in the `android` job of `ui-tests` (see
[CI](../ci.md#ui-tests)).

## Navigation

The app uses Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`). The back stack lives
outside any UI toolkit in `AppBackStack` (`core/model/.../navigation/`), a Koin single that follows the
`Navigator` commands through `BackStackController` and publishes its `entries` as a `StateFlow`. Compose's
`AndroidRootNavDisplay` (on Android) draws those entries, reports with `updateLayout` whether the study pane shows, and mirrors them into a
saved `NavBackStack`; each new composition starts from that saved stack (`MainNavRoute` on a fresh start),
so a new activity in a process that is still alive doesn't reopen the previous session. Because it lives outside Compose,
a SwiftUI or React UI can read the same `AppBackStack`: the React web app hosts it through `NavigationPresenter`
(see [the React web app](native-ui-migration.md#the-react-web-app)), and so does the SwiftUI root on iOS through
`NativeRootNavigation`, laying the entries out with `toRootLayout` (see
[the SwiftUI root](native-ui-migration.md#the-swiftui-root)). There is no `NavController`.

### The study pane

The chapter study sits beside the reader only where the window can hold a pane and while the person keeps it open.
`StudyPaneSupport.getForWindow` (`core/model`) is the rule for the window: from 840 wide and 480 tall the pane can be
opened and closed (`TOGGLEABLE`), and anything smaller has none (`UNAVAILABLE`). A fold standing like a book, or an open
iPhone Duo on its side, can open and close it at any size: closed, the notes' margin fills the hinge's other side. The
choice is one for the device, starts closed and is
kept by `StudyPaneRepository` (`core/chapter_study`): the reader's button writes it through
`ReadUiEvent.OnStudyPaneToggleClick`, and the root and `ReadViewModel` both read it. `support.isPaneShown(isPaneOpen)`
is the answer each host gives `AppBackStack.updateLayout`, which adds the companion study over a reader or drops it.
With the pane closed the study opens over the text as a page, as on a phone.

On Android the room the closed pane leaves is the margin for notes, when at least 220 dp are free at the right of the
text, or the whole half after the hinge on a fold standing like a book. `NoteMarginRow` (`android/feature/read`) lays
each verse and its cell in one item of the reader's list, so both scroll together, and `NoteMarginChaptersEffect` keeps
one `NoteMarginViewModel` per chapter shown. A stylus writes there, a finger scrolls or opens the note, and the reading
ruler dims only the text. While the study or the selected verses' panel is open, the verse's mark stands for the note.

The selected verses' panel takes the pane's area whether the pane is open or not, and gives it back when the selection
ends; `StudyPaneSupport.isSelectionBeside` also keeps it beside the text on a phone on its side, which is too short for a
panel over the bottom. The pane's width is `DayStudyPanelRatio`'s: the share the person dragged, or a width of its own
until they do (400 dp on Android, 380 points on an iPad, 300 on a Mac).

On Apple devices the root measures the room its pages have, so the Mac's sidebar doesn't count, and an open iPhone Duo
held on its side is split at the hinge with nothing to drag: the study, or the notes margin once closed. The root hands the
rule's answer to the reader (`StudyPaneSupportAware`), whose toolbar shows the button.

### Wide dialogs

A route that holds too little for a wide window is a page on narrow ones and a dialog over the screen below it on wide
ones. Such a route implements `WideDialogNavRoute` (`core/model`), which the SwiftUI root and the web read: the Day (`DayNavRoute`) and the Bible versions (`BibleVersionSelectorRoute`) are two, on a window wide and at least 480 tall (a phone on its side is wide, and too
short; the Mac asks for its sheet's 640 points): wider than 700dp on Android (`WideDialogSceneStrategy`, for entries with `getWideDialogPane()`), wider than 700
points on iPad and the Mac (`NativeRootScreens.isOverlay`) and from 768px on the web (`WIDE_LAYOUT_QUERY`, with `JsRoute.isWideDialog`). The back stack is the same either way, so only the drawing changes when the window is resized: each
host keeps the screen's ViewModel. A route pushed over the dialog (the reader, the chat, the day study) is an ordinary
page, and going back shows the dialog again. A foldable standing like a laptop keeps the full screen day, split at the
hinge. The share image composer (`ShareVerseImageNavRoute`) is drawn this way on Android only, up to 760dp wide
(`getWideDialogMaxWidth()`) for its card beside the options: on Apple devices and on the web it covers the share sheet
it was opened from, filling the screen on a phone (`NativePresentationStyle.fullScreenOnPhone`, `SheetDialog`'s
`isScreenOnPhone`), so its route doesn't implement `WideDialogNavRoute`. Contact support is drawn this way
on Apple devices only, so its route doesn't implement `WideDialogNavRoute` and `NativeRootScreens.isOverlay` names it: Android keeps its bottom sheet and the web its dialog
at every width (`dialogKinds` in `stackLayout.ts`). Each screen draws its own chrome for both: a back arrow and the page's bar on narrow windows, a title and an X
in the dialog (Android reads `LocalWideDialog`, SwiftUI gets `isDialog` from its `WideDialogScreen`, React from
`ScreenControls.isDialog`).

### 1. Define a type-safe route in `core/model/src/.../route/`

Every route implements `NavKey`:

```kotlin
// No arguments
@Serializable
data object SomeFeatureNavRoute : NavKey

// With arguments
@Serializable
data class SomeFeatureNavRoute(
    val id: Int,
    val type: String,
) : NavKey
```

Register the route in the polymorphic serializers module in
`core/model/src/.../route/Nav3SavedStateConfiguration.kt` (required for state restoration on
non-JVM targets):

```kotlin
subclass(SomeFeatureNavRoute::class, SomeFeatureNavRoute.serializer())
```

### 2. Navigate through the `Navigator`

Navigation is a single injectable dependency, not a `NavController` and not lambdas threaded down
from the root. Inject `Navigator` (`core/model`) into the ViewModel and call it:

- `navigate(route: NavKey)` — push a route
- `navigateOrPopTo(route: NavKey)` — push a route, or, when it is already in the back stack (where `navigate`
  leaves the stack untouched), pop what covers it so it shows again (the episode player tapped from a screen
  opened over it)
- `navigateReplacing(current, route)` — swap `current` for `route` where it sits, keeping what is
  shown over it (the reader the player moves on from, under the player sheet). The verse selection
  over it is dropped and the study beside it follows the new chapter; a `route` already in the back
  stack leaves it untouched
- `navigateBack()` — pop the top entry
- `navigateBackFrom(route)` — pop `route` only if it is still on top (a native sheet the user swiped
  away, or a dialog that can report its close twice), so a pop already queued before it never takes a
  second entry. A dialog's ViewModel closes with it; it keeps a flag of its own only to track the close
  once or to keep exclusive exits apart (a cancel while a save is in flight)
- `close(route)` — take `route` out of the stack wherever it sits, keeping what is shown over it (the paywall,
  once the user is Pro, with the terms opened from it still on screen)
- `navigateReplacingTop(route: NavKey)` — pop the current screen and push a route (the old
  `popUpTo(current) { inclusive = true }` pattern). What belongs to the screen leaves with it: the
  verse selection panel open over it and, on wide layouts, the study beside it

```kotlin
internal class SomeFeatureViewModel(
    route: SomeFeatureNavRoute,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
) : TrackedViewModel<SomeFeatureUiEvent>(trackEvent) {
    override fun handleEvent(event: SomeFeatureUiEvent) {
        when (event) {
            SomeFeatureUiEvent.OnBackClick -> navigator.navigateBack()
            SomeFeatureUiEvent.OnDetailsClick -> navigator.navigate(SomeDetailsNavRoute)
        }
    }
}
```

Each call sends a `NavigationCommand` over a buffered channel; each host (`AndroidRootNavDisplay`, or `hostBackStack` for SwiftUI and the web) has `AppBackStack`
follow the commands from a `LaunchedEffect`, so the back stack is only ever mutated on the main thread.

**Navigation never belongs in a `UiAction`.** `UiAction` is for effects the UI layer has to perform
itself — snackbars, clipboard, share sheets, scrolling, focus. The exceptions are effects that are
not root navigation at all: switching a bottom tab (`feature/main`) and a child screen calling back
into the parent that hosts it.

When a back callback is pure UI and never passes through a `UiEvent` — a dialog's close button, for
example — resolve the `Navigator` in the entry with `koinInject<Navigator>()` and pass
`navigator::navigateBack` down. Do not reach into DI from leaf composables; they keep their lambda
parameters.

### 3. Draw the route in each native root

No shared root draws routes: each platform's root does, from the same shared ViewModel.

On Android, the route's `android/feature/<name>` module builds a `NavEntry` for it and lists a
`NativeEntryFactory` that returns it (see [the native UI migration](native-ui-migration.md)):

```kotlin
// android/feature/some_feature/.../SomeFeatureEntry.kt
internal fun SomeFeatureNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane(),
) {
    val viewModel = koinViewModel<SomeFeatureViewModel> { parametersOf(this) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SomeFeatureContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
    )
}

// android/feature/some_feature/.../SomeFeatureEntryFactory.kt
internal class SomeFeatureEntryFactory : NativeEntryFactory {
    override fun entryFor(key: NavKey): NavEntry<NavKey>? = (key as? SomeFeatureNavRoute)?.toNavEntry()
}
```

The SwiftUI root maps the route to its view in Swift, and the React app in `web/`.

Route arguments reach the ViewModel as a constructor parameter (`route: SomeFeatureNavRoute`)
injected via `parametersOf(route)`, never via `SavedStateHandle.toRoute()`.

The entry's metadata says how `AndroidRootNavDisplay` lays it out: `getSheetPane()` for a bottom sheet,
which `SheetSceneStrategy` keeps composed after it is popped until it has animated away, and
`DialogSceneStrategy.dialog()` for a dialog. A sheet that also has `getLandscapeDialogPane()` is drawn as a
dialog on a window wider than tall, as long as its content goes through `SheetOrSidePanel` or
`AppModalBottomSheet`. With `getLandscapeSideCardPane()` instead, it is a card at the side of a phone on its side and
a dialog on a taller window. Close a sheet by navigating back only, never by hiding it
first and waiting.

## Composable Structure

```kotlin
// presentation/content/SomeFeatureContent.kt
@Composable
fun SomeFeatureContent(
    uiState: SomeFeatureUiState,
    onEvent: (SomeFeatureUiEvent) -> Unit,
) {
    when (uiState) {
        SomeFeatureUiState.Loading -> SomeFeatureLoading()
        is SomeFeatureUiState.Loaded -> SomeFeatureLoaded(uiState, onEvent)
    }
}

@Composable
private fun SomeFeatureLoaded(
    uiState: SomeFeatureUiState.Loaded,
    onEvent: (SomeFeatureUiEvent) -> Unit,
) {
    // UI implementation
}
```

Sub-composables go in `presentation/component/`.

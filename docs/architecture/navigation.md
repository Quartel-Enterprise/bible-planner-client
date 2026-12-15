## Navigation

The app uses Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`). The back stack lives
outside any UI toolkit in `AppBackStack` (`core/model/.../navigation/`), a Koin single that follows the
`Navigator` commands through `BackStackController` and publishes its `entries` as a `StateFlow`. Compose's
`AndroidRootNavDisplay` (on Android) draws those entries, reports its width with `updateLayout`, and mirrors them into a
saved `NavBackStack`; each new composition starts from that saved stack (`MainNavRoute` on a fresh start),
so a new activity in a process that is still alive doesn't reopen the previous session. Because it lives outside Compose,
a SwiftUI or React UI can read the same `AppBackStack`: the React web app hosts it through `NavigationPresenter`
(see [the React web app](native-ui-migration.md#the-react-web-app)), and so does the SwiftUI root on iOS through
`NativeRootNavigation`, laying the entries out with `toRootLayout` (see
[the SwiftUI root](native-ui-migration.md#the-swiftui-root)). There is no `NavController`.

### Wide dialogs

A route that holds too little for a wide window is a page on narrow ones and a dialog over the screen below it on wide
ones. The Day (`DayNavRoute`) is one, on a window wide and at least 480 tall (a phone on its side is wide, and too
short; the Mac asks for its sheet's 640 points): wider than 700dp on Android (`DayDialogSceneStrategy`, for entries with `getDayDialogPane()`), wider than 700
points on iPad and the Mac (`NativeRootScreens.isOverlay`) and from 768px on the web (`WIDE_LAYOUT_QUERY`). The back stack is the same either way, so only the drawing changes when the window is resized: each
host keeps the screen's ViewModel. A route pushed over the dialog (the reader, the chat, the day study) is an ordinary
page, and going back shows the dialog again. A foldable standing like a laptop keeps the full screen day, split at the
hinge.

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

### 3. Create an `EntryProviderScope` extension in `presentation/`

```kotlin
// SomeFeatureRoot.kt
fun EntryProviderScope<NavKey>.someFeature() {
    entry<SomeFeatureNavRoute> { route ->
        val viewModel = koinViewModel<SomeFeatureViewModel> { parametersOf(route) }
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        SomeFeatureContent(
            uiState = uiState,
            onEvent = viewModel::onEvent,
        )
    }
}
```

Route arguments reach the ViewModel as a constructor parameter (`route: SomeFeatureNavRoute`)
injected via `parametersOf(route)` — never via `SavedStateHandle.toRoute()`.

For dialog destinations, mark the entry with `DialogSceneStrategy` metadata:

```kotlin
entry<SomeDialogNavRoute>(
    metadata = DialogSceneStrategy.dialog(
        DialogProperties(dismissOnClickOutside = false),
    ),
) { ... }
```

For bottom sheets, mark the entry with `getSheetPane()` metadata instead. `SheetSceneStrategy` keeps the
entry composed after it is popped until the sheet has animated away, so a sheet closed from its close
button, a ViewModel's `navigateBack()` or a selection slides down instead of vanishing:

```kotlin
entry<SomeSheetNavRoute>(metadata = getSheetPane()) {
    ResponsiveDialogSheet(onCloseClick = { onEvent(SomeSheetUiEvent.OnDismiss) }) { ... }
}
```

`ResponsiveDialogSheet` registers its own exit animation and guards its close. A screen that draws its
own `ModalBottomSheet` does both itself:

- `SheetExitAnimationEffect(animateOut = sheetState::hide, animateBackIn = sheetState::show)`, or the
  sheet leaves without animating.
- `rememberSheetCloseGuard()`: send every closing event through `sheetCloseGuard.close { ... }`, and pass
  `isClosing` to `sheetGesturesEnabled = !isClosing` and `Modifier.blockPointerInput(isBlocked = isClosing)`.
  The sheet stays on screen until the pop lands and while it slides away, and a second close in that
  time would pop the screen underneath too.

Close a sheet by navigating back only, never by hiding it first and waiting.

For shared-element transitions, the entry's animation scope is `LocalNavAnimatedContentScope.current`.

### 4. Register the native screens

No shared Compose root draws the routes anymore: each platform's root draws them. On Android an
`android/feature/*` module lists its `NativeEntryFactory` (see
[the native UI migration](native-ui-migration.md)), the SwiftUI root maps the route in Swift, and the
React app in `web/`.

Bottom-tab navigation lives in `feature/main`: `BottomNavTabState` keeps one `NavBackStack` per tab
and merges the decorated entries of the active tabs into a nested `NavDisplay`.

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

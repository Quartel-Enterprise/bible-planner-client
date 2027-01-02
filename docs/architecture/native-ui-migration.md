## Native UI migration

The app is moving from one Compose Multiplatform UI to a native UI per platform, following the architecture of
[Blitz Split](https://github.com/Quartel-Enterprise/blitz-split-client). Domain, data and the ViewModels stay in
Kotlin Multiplatform; only the drawing changes.

| Platform | Target UI |
| --- | --- |
| Android | Jetpack Compose with Material 3 Expressive, Navigation 3 |
| iOS, iPadOS and macOS | SwiftUI, one XcodeGen project with an iOS and a macOS target |
| Web | Vite, React, TypeScript, Tailwind and shadcn/ui over a JS library built from `:shared` |
| Windows (in progress) | WinUI 3 in C#, over the shared Kotlin running in a local JVM process |

Linux has no app of its own, and Windows won't until [its app](#the-windows-app) ships: their users use the web app. Every UI adapts to foldables, dual screens, tablets and iPads. The visible
UI may change wherever it makes the app follow the platform's guidelines (Material, the Human Interface Guidelines,
the web's conventions).

Every item of a dropdown, context, overflow or filter menu has an icon, on every platform, with the same symbol for
the same option: Material icons on Android, SF Symbols on Apple, lucide on the web. A switch or a selected option keeps
its check next to the icon. Value pickers inside a form (the sleep timer, the reader's font) are not menus.

### Steps

The migration is incremental: each step is a series of small pull requests, and the app keeps working on every
platform after each one.

1. **Shared foundation.** ViewModels, `UiState`, `UiEvent` and `UiAction` become plain Kotlin with no Compose type
   (no `StringResource`, `Color` or `ImageVector`: each UI maps an enum to its own text and icon). A picture the
   state carries, such as a picked photo, is an `EncodedImage` (`:core:image`): its encoded bytes and upright size,
   read by `ReadEncodedImage`, which refuses files over a size limit. Each UI decodes it into its own image type, once
   per screen: Compose with `rememberDecodedImage` (`:android:designsystem`: decoding, ready or failed), which caps it
   at 2048 px off the main thread; SwiftUI with `UIImage(data:)` over the bytes `NativeBytes` hands it as `Data`, keyed by the byte array so a
   new state with the same photo doesn't decode it again. The ViewModel only read the header, so a screen whose decode
   fails sends the ViewModel an `On…DecodeFailed` event to fall back. Pixel work such as the avatar crop goes through `AvatarImageCropper`, which
   takes and returns bytes.
   `:core:presentation` holds the bridge Swift and JS use to reach them (`FlowWatcher`, `Watch`, `ViewModelHolder`,
   see Blitz Split's [state management](https://github.com/Quartel-Enterprise/blitz-split-client/blob/main/docs/architecture/state-management.md#the-bridge)).
   Navigation becomes a shared back stack the ViewModels drive, which each UI draws. `:shared` becomes the
   composition root that builds the Apple framework, and `:webBridge` builds the JS library on top of it. The web needs a `js` target with
   `@JsExport` for that: Kotlin/Wasm can't export generic classes, `fun interface`s or lambdas, so the modules the
   web reaches gain a `js` target next to (and later instead of) `wasmJs`. Web code goes in `webMain`, which fed both
   targets while the Compose web app lived, and `:webBridge`, a module of its own as the Windows app's bridge is,
   builds the `shared` JS library with TypeScript definitions on top of `:shared`
   (`./gradlew :webBridge:jsBrowserProductionLibraryDistribution`). A module whose build adds its
   own `dependsOn` edges turns off the default hierarchy, so it calls `dependJsMainOnWebMain()` (build-logic)
   to wire `jsMain` to `webMain`. The js target builds ES modules, so `import.meta.url` (the Room
   worker) keeps working once the React app bundles the library.
2. **Android native.** The composables move out of the shared feature modules into Android modules with a design
   system on Material 3 Expressive, laid out like Blitz Split's `android/`:
   - `android/designsystem` holds the theme (`ExpressiveTheme`, Material 3 Expressive over the app's color scheme)
     and the components every screen shares, including the date and time labels (`date` package: medium date, time
     on the system 12/24-hour setting, relative days such as Today or 3 days ago) and their strings.
   - `android/feature/<name>` holds one feature's screen: a `<Name>Content` composable that takes the shared
     ViewModel's state and `onEvent`, its strings in Android `res/values*/strings.xml` (`R.string`), and a
     `<Route>.toNavEntry()` that builds the Navigation 3 entry with the shared ViewModel from Koin.
     Book content is the exception: book names, book group titles and synopses (66 books in every language) are
     bundled strings of the shared code (see [Bundled strings](data-sources.md#bundled-strings)), which native
     screens read through `getBookName()`, `readGroupTitle()`, `readTestamentTitle()` and `readSynopsis()`, in the app's language.
   - Every module applies the `bibleplanner.android.compose` convention plugin, which adds Compose, Material 3 and the
     core Material icons (a module that needs the extended set adds `androidx-compose-materialIconsExtended`), and to
     every feature module Koin, Navigation 3, the design system and `android/navigation`.
     Compose comes from the androidx artifacts through the Compose BOM (`androidx-compose-bom`), never from the
     JetBrains `org.jetbrains.compose.*` coordinates; only androidx Material 3 has public Expressive APIs. The BOM's
     constraints reach the whole app: Gradle takes the higher of the BOM's and other libraries' androidx versions, so
     compare `./gradlew :androidApp:dependencies` before and after a BOM bump.
   - Each feature module registers itself, so screens can land in parallel pull requests without touching a shared
     file: `settings.gradle.kts` includes every directory under `android/feature`, `:androidApp` depends on all of
     them, and the module lists its `NativeEntryFactory` (`android/navigation`, the class that turns its route into
     `toNavEntry()`) in `src/main/resources/META-INF/services/com.quare.bibleplanner.android.navigation.NativeEntryFactory`.
     The convention plugin fails the build when that file is missing or lists no factory from the module's own package.
   - `:androidApp` binds a `RequiredNativeEntryProvider` (`android/navigation`) that asks the factories
     `ServiceLoader` finds and fails for a key none of them draws. Every route and main tab has a native screen, so
     the native root (see step 4) draws only these entries and never builds the shared ones on Android. iOS and macOS
     draw their own SwiftUI root instead, so no platform drew the shared entries through `RootAppNavDisplay`
     anymore. The shared ViewModel becomes `public` with an `internal` constructor so the Android module can name it.
   - The tabs follow the same rule one level down: `android/feature/main` draws the tab bar or rail and runs the
     inner `NavDisplay`, which asks the `RequiredNativeEntryProvider` for each tab key. Each tab draws only its
     body. On narrow screens the bar hides on scroll like the shared one: the tabs draw under it and pad their
     scrolling content's end by `LocalHostedTabBarHeight`, while `LocalHostedTabBarHeightOffset` says how far it
     slid away, so `ReserveHostedTabBarHeightEffect` keeps snackbars and FABs on its visible top. A tab that jumps
     its list in code calls `LocalRevealHostedTabBar` to bring the hidden bar back. A tab keeps its shared elements
     toward root screens with `LocalSharedTransitionScope` (`android/designsystem`) and
     `LocalMainEntryAnimatedContentScope` (`android/navigation`), the root entry's scope that the main screen provides, since the factory only gets the
     tab's key.
   - The Episodes tab (book podcasts) sits between Books and Profile only where `AreEpisodesAvailable` holds:
     the player can stream (`EpisodePlaybackController.isSupported`, false on the JVM but for the Windows app, whose own player streams); it lists every book: the published series come from one `get-episode-access`
     `{"action":"catalog"}` call (`EpisodesRepository.fetchCatalog`, which also fills the per-book series cache), and the
     books with none yet show as coming soon (`EpisodeBookUiModel.isComingSoon`, `BookEpisodesSectionUiState.ComingSoon`).
     That answer takes seconds on a cold start, so the last one is saved on the device (`EpisodeCatalogStore`, a
     DataStore of its own) and the series card of a book's page shows it at once and refreshes it behind
     (`ObserveSavedFirstBookSeries`). With nothing saved the card starts `Loading`, and every UI draws the loaded
     card's own layout as blocks from the first frame, so the chapters below don't move; a load that fails with
     nothing saved hides it. Only a tap on the card's button for a Pro episode asks the store who is Pro, and until it
     answers the button shows a spinner (`Loaded.isContinueLoading`): no answer isn't a free account. The player, the series screen and a share link still wait for the published series
     (`ObserveBookSeries`). The tab list is fixed per platform from the first value of
     `mainNavigationItemModels`, so every UI reads its routes directly; `NavTabState` keeps a back stack for each
     listed tab (`MainScreenViewModel.tabRoutes`), and a saved tab the platform doesn't list restores Plans. Android draws the tab, the series
     screen and the series card of a book's page (`android/feature/episodes`, and `android/feature/book_details` for the
    card), and so do iOS and macOS in SwiftUI (`Episodes/`, see [The SwiftUI root](#the-swiftui-root)) and the React
    app (see [The React web app](#the-react-web-app)).
   - An episode playing keeps a mini player over every screen, as a chapter does: `EpisodeMiniPlayerViewModel`
     (`feature/episodes`) gives the stage's scenes at the position, ten times a second while the card shows with the
     app in front, and every UI draws them as a small video at the window's end, YouTube's way: play or pause and a
     stop over the video, a thin progress line, half the window's width held between 184 and 320 points
     (`EpisodeMiniVideoLayout`, `EpisodeMiniPlayer.videoWidth`, `miniVideo.ts`). With audio only on
     (`EpisodeMiniPlayerUiModel.isAudioOnly`) the scenes are empty, and each UI draws over the bare stage the mark its
     watch page shows there: the headphones on Android and the Apple apps, and on the web the episode's cover
     (`thumbnailUrl`), dimmed, under "Audio only". Windows' bar has no picture. The video can be dragged (touch, or
     the mouse on the Mac and the web): let go, it goes to the nearest corner of where it was heading, and flung past a
     side it docks there as a small tab ("Show the mini player") that brings it back, while the episode plays on. Each
     UI reports the drag in its own units as `EpisodeMiniPlayerUiEvent.OnDragEnd`; `EpisodeMiniPlayerPlacementResolver`
     picks the corner and the dock, and `EpisodeMiniPlayerUiState.placement` says where it rests (in memory; a hidden
     mini player comes back undocked). Its room ends above the tab bar, the gesture bar, the rail and an iPad's top tab
     bar (Android `getMiniVideoArea`, iOS and the Mac `episodeVideoArea`, the web `miniVideoArea`), and only a video in
     a bottom corner keeps the pages' bottom clear. The watch page's minimize lands its stage on that video, in its
     corner, whole: the video shows in its place rather than enter again (`EpisodeMiniVideoArrival`, the root holding
     the landed stage on iOS until the video shows). On iOS 26 and later the floating tab bar leaves the tabs' safe
     area at zero, so the root measures the `UITabBar` itself (`tabsBottomInset`). A tap opens the episode player where the platform draws it (`IsEpisodePlayerScreenAvailable`)
     and plays or pauses elsewhere. It steps aside while an episode player shows (`ShownEpisodePlayers`, as
     `ShownReaders` for a reader). A chapter and an episode
     can both keep a paused session, so `ObserveActiveListeningOwner` (`core/chapter_listening`) picks the one mini
     player that shows: the one that last took the audio, or a paused episode once neither owns it. A reader draws its
     own (`ReadListeningUiState.miniPlayer`) by the same rule, while its verse tint keeps following `player`. Android draws it
     beside the chapter's (`EpisodeMiniPlayerOverlay`, both through `RootMiniPlayerOverlay`), the SwiftUI root in the
     chapter's slot (`ListeningMiniPlayerOverlayModel` follows both ViewModels; only a chapter goes in the tab bar's
     accessory, the episode's video floats over the tabs) and React as `useRootEpisodeMiniPlayer`, in the one
     `RootMiniPlayerSlot` both share, which only takes clicks on the bar or the video.
   - Leaving the app while a video plays on the watch page keeps it in the system's Picture-in-Picture window, which
     shows the stage's scenes alone. Android (`rememberEpisodePictureInPicture`): `MainActivity` supports it and
     handles the resize as a configuration change, the window enters by itself (`setAutoEnterEnabled` on Android 12+,
     the user-leave hint before) and carries back 10 s, play/pause and, for an episode the person can play, next as
     remote actions. iOS (`EpisodePictureInPicture`): the stage isn't an `AVPlayerLayer`, so its scenes are drawn
     into frames for an `AVSampleBufferDisplayLayer` behind the page, with the system's play/pause and ±10 s; the page
     stays visible to its ViewModel while the window shows. Both send `OnPictureInPictureChange` and
     `OnPictureInPictureControlClick`; audio only, a paused or loading episode, or any other page leave the app as
     before. A window the person closes pauses the episode. The web has a window of its own where the browser offers one
     (see its watch page below), and the Mac has none.
   - On a wide and tall window an item picked from a tab's list opens in a panel beside it: a book from Books, a series
     from Episodes. Its entry carries `getListDetailPane(itemId, route, ownerTab)`, `ListDetailPanelSceneStrategy` lays
     the two out together and provides `LocalListDetailPane` (and `LocalSidePanelItemId`, which the list marks), and
     the main screen closes the panel when its owner tab stops being the selected one.
   - `assertModuleGraph` keeps them on top: nothing shared depends on `:android:*`, an Android feature never
     depends on another one, and none depends on `:shared`. jscpd doesn't scan `android/` while its screens
     still duplicate the Compose Multiplatform ones they replace.
3. **SwiftUI and React**, one feature at a time, starting with the reading flow (main, reading plan, day, read,
   books). Until a screen is migrated, iOS shows its Compose version. The React app lives in `web/` (see [The React web app](#the-react-web-app)).
4. **Removing the old UI.** Compose Multiplatform leaves iOS and the web. The JVM desktop app is already gone: the
   macOS app replaced it on the Mac, and the web app on Windows and Linux. The `jvm` target stays, since the unit
   tests and `agent-cli` run on it. The end-to-end flows that drove the shared root on the JVM are gone:
   no platform draws that root, and `:androidApp`'s native copies cover the same flows.
   First `android/*` stops depending on the shared Compose UI modules (`:ui:*`). `android/designsystem` now owns
   the Compose helpers the native screens use: `TransitionScopes` and its shared element modifiers moved there, since
   no shared screen used them, while `ActionCollector`, `SharedTransitionModifierFactory`, `asStable` and
   `toClipEntry` are copies, as the shared screens still use the originals until they are deleted. The shared element
   keys both factories build come from `SharedElementKeys` (`:core:presentation`). What isn't Compose goes down to
   `:core:presentation`: `AppSnackbarController` and `AppSnackbarMessage`, whose `Resource` case holds the string's
   key and a `loadText` lambda instead of a `StringResource` (`StringResource.toSnackbarMessage` in `:ui:utils`
   builds one), so the shared screens keep their own Compose strings and the root still reads them only as the
   message shows.
   Android then gets its own root: `:androidApp` binds `NativeAppRoot` (`:shared` `androidMain`), which
   `MainActivity` draws, in place of the `AppRoot` it drew before (`:androidApp`'s device flows bind it, see [End-to-end flows](../testing/end-to-end-tests.md#on-the-native-android-root)).
   `AndroidAppRoot` follows the theme, language and foreground through `AppViewModel` as `AppRoot` did, and draws
   the native entries through `AndroidRootNavDisplay` (`android/navigation`), the native take on
   `RootAppNavDisplay`: it follows the `Navigator`, tracks destinations, keeps the stack across recreation, lays the
   entries out with its own sheet, study panel and verse selection scenes, shows `AppSnackbarController`'s messages,
   and provides the locals the screens read. Its scenes were copies of `:core:navigation`'s, which left with the
   Compose root. The day study background card
   (`android/feature/day_study`), the in-app update download card (`android/feature/in_app_update`) and the pending
   Bible updates prompt (`android/feature/bible_version`) are native, reusing the shared ViewModels, and the root
   draws the cards below and above the snackbar as the Compose root did. Below the snackbar it also draws
   `SyncStatusOverlay`, the first sync's compact note over `SyncStatusViewModel`, which a message simply covers; the
   SwiftUI root and the web's `Snackbar` show the same status in their snackbar's place between messages.
   Then `android/*` and `:androidApp` stop reading `:ui:utils`. The locals the native root provides and its screens
   read (`LocalIsWideLayout`, the main screen's bottom bar and FAB states, the hosted tab bar's height, offset and
   reveal, `LocalSharedTransitionScope`), the sheet's exit animation and close guard, and `highlightText` are copies
   in `android/designsystem`, and the Material navigation transitions are a copy in `android/navigation`. The hosted
   tab bar's height, offset and reveal and `LocalSharedTransitionScope` had no shared provider, so they left
   `:ui:utils` (the shared reading plan stops calling the reveal, which did nothing), which keeps the bar clearance
   math its shared `MainTabScaffold` reads. The month labels and relative dates read the `android/designsystem` date
   labels instead of the shared Compose resources. `TrackedViewModel` and `UiEvent`, which every shared ViewModel and
   its events extend, then moved to `:core:presentation`, which every feature exposes, so the native screens call
   those ViewModels without `:ui:utils`.
   Then `android/*` and `:androidApp` drop `:ui:component`, and `assertModuleGraph` keeps them off it. The highlight swatch and background colors, the hue and
   lightness color picker and `megabytesText` are copies in `android/designsystem`, the last one reading its format
   from Android res; each copy and its `:ui:component` original say to keep them in sync until `:ui:component` is
   deleted.
   Then `android/*` and `:androidApp` drop `:ui:theme`. `android/designsystem` has a copy of `AppTheme` and its six
   color schemes, which takes the app's `Theme` as a parameter since no native screen reads `LocalTheme`, and of
   `LocalDynamicColorScheme`, which the theme picker reads to preview Material You. The reader and share card fonts
   are copies in its `res/font`, so the APK carries them twice until the shared Compose UI leaves Android.
   `ReaderFont` and `ShareCardFont`, which the shared ViewModels expose, moved to `:core:model`.
   Then `android/designsystem` drops its last `api` dependency on `:ui:utils`, so no `android/*` module or
   `:androidApp` depends directly on a `:ui:*` module, and `assertModuleGraph` keeps them off all of them.
   `:androidApp` still reaches `:ui:theme` and `:ui:utils` through `:shared`'s `api` edges until the shared
   Compose UI leaves Android.
   On iOS it starts with a SwiftUI root that draws the shared back stack without Compose (see
   [The SwiftUI root](#the-swiftui-root)). The Compose root it replaced (`MainViewController`, behind the
   `-useComposeRoot YES` launch argument) never shipped and is gone, with the interop that hosted SwiftUI screens
   inside it (`IosNativeEntryProvider`, `IosNativeTabContentProvider`, `IosDayStudyBackgroundOverlay`,
   `NativeScreenContent`, `NativeSheetContent`) and the `:core:navigation` hooks it bound (`NativeEntryProvider`,
   `NativeTabContentProvider`, `NativeDayStudyBackgroundOverlay`). The iOS app starts Koin from `IosKoin.kt` and
   the Live Activity buttons reach `DownloadActions.kt`.
   The website switches to the React app, with placeholders for the few routes it doesn't draw yet: the `web-site`
   workflow builds `web/` with the production keys (`scripts/build_web_site.sh`) and deploys it to Cloudflare Pages, in place of
   `:webApp`'s wasm build (see [CI](../ci.md#react-web-app)). Once the React site was live, `webApp/`, the
   `wasmJs` target and its `kotlin-js-store/wasm` lock left; `webMain` now feeds the js target alone.
   Then the shared Compose root left: `AppRoot`, `RootAppNavDisplay` and the whole `:core:navigation` module (its
   scenes, slots and `RootEntryProvider`), since no platform drew them. `RequiredNativeEntryProvider` moved to
   `android/navigation`, the only one that reads it. The comparisons with `RootAppNavDisplay` above and below describe what each
   native root took over from it. Then the shared screens left the `feature/*` modules: their composables, `*Root` and
   `*Navigation` entries, Compose UI and screenshot tests and the strings only they read, along with the `desktop` and
   `ios` jobs of `ui-tests` and the screenshot workflows. What the native screens still import from there (pure helpers,
   and a few composables such as `VerseFlash` and `DayStudyBackgroundCardLayout`) stays until it moves to the
   Android modules with the Compose plugin.
   Then the `:ui:*` modules left. What still had a reader moved: `AppIcon` (Compose-free, SF Symbol names only),
   `observe` and `removeAccents` to `:core:presentation` and `:core:utils`, `ViewModelTestStore` to
   `:core:presentation:testing`, the Play listing captures to `:android:screenshots:testing`, the day reading
   complete banner to `android/feature/read`, and the reader and share card fonts to the Apple bundle
   (`iosApp/iosApp/Fonts`) and the web's `public/fonts`, as Android already shipped its copy in `res/font`.
   Last, Compose Multiplatform left the build. The composables and Compose types the native Android screens still
   took from the shared modules moved to `android/*`, `:core:image` reads a photo's size with ImageIO on Apple instead
   of Skia, the shared strings moved from `composeResources` to `bundledStrings`, and then the
   `bibleplanner.kotlin.composeMultiplatform` convention, the `org.jetbrains.compose` plugin and every
   `org.jetbrains.compose` artifact went. `:shared` keeps `MainActivity` on Jetpack Compose, with the Compose compiler
   on its Android target alone.

Shared repositories for what Bible Planner and Blitz Split have in common come after step 4.

SF Symbol names stay plain strings (`AppIcon.sfSymbol`, `:core:presentation`) for the SwiftUI screens.

### Closing a sheet or a dialog

A sheet or dialog whose only way out is closing it has a close button at its top, not a Done, Close, OK or "Maybe
later" button under or beside the content. Each platform draws it as its guidelines do, and every one sends the same
dismiss event as Escape, the system back and a swipe down:

| Platform | Close button |
| --- | --- |
| Web | An X at the top right: `SheetDialog` draws it, and `DialogCloseButton` is the one for other dialogs |
| iOS, iPadOS | The system close button (`xmark`) at the leading edge of the sheet's toolbar, where the Human Interface Guidelines put it (`SheetCloseButton`, or `SheetNavigation`) |
| macOS | An X at the top right of the sheet's toolbar, of the pane beside the Profile, and of the content of a `.fittedSheet`, which has no toolbar (`SheetCloseButton`) |
| Android | An X at the top right of a bottom sheet (`AppModalBottomSheet`, `SheetCloseButton`). A basic dialog keeps its text button, as Material 3 asks |

Alerts, confirmations and anything that asks for a choice (Cancel and Save, "Not now" beside an upgrade) keep their
buttons.

### Naming a sheet

A screen the root presents as a sheet (`NativeSheetPresenter`) takes its title with `.sheetNavigationTitle(...)`, which
`SheetNavigation` does for its content, not with `.navigationTitle(...)`: SwiftUI gives a Mac sheet's window only a title
that changes while the sheet shows, so one that is there from the start would read "Untitled". A sheet that names itself
in its content (donating, the day's reading complete) sets none, and its title bar stays empty.

A title that is a `.principal` toolbar item (the assistant, the listening player) is one on iOS only. On the Mac a text
in a toolbar gets a button's glass, too small for it, so there the page takes `.navigationTitle(...)` and the sheet
`.sheetNavigationTitle(...)`. Another text in the bar (the count of Annotations) hides that glass with
`sharedBackgroundVisibility(.hidden)`.

A Mac hosting controller that was in a window with a toolbar hands the next one neither its title nor its toolbar items,
so the presenter builds a new one for a sheet that comes back, or that was beside the profile. What has to survive that
lives in the screen's model, not in the view's `@State`, and nothing keeps the old controller. A dialog that draws its
own header (the day, the Bible versions) has no toolbar and keeps its controller.

### Making a screen reachable from Swift

A screen is ready for its SwiftUI version once Swift can create its ViewModel and watch it:

1. The ViewModel is `public` with an `internal constructor`, so Koin keeps building it while its dependencies stay
   `internal`. Its `UiState`, `UiEvent`, `UiAction` and every type they reference become `public` too.
2. The ViewModel exposes `stateWatcher` and `actionWatcher`, `FlowWatcher`s over `uiState` and `uiAction` built with
   `viewModelScope`. The feature module takes `:core:presentation` as an `api` dependency.
3. `:shared` exports the feature module in the `Shared` framework (with every module whose types its `UiState`,
   `UiEvent` or `UiAction` use, such as `:core:model`, so Swift sees them without a module prefix), and `NativeViewModels` (in `appleMain`) gains a
   `create<Screen>()` function returning the screen's `ViewModelHolder`.

Swift then keeps the holder for the screen's lifetime, calls `onEvent` on its ViewModel, and calls `clear()` when the
screen goes away.

### Drawing a screen in SwiftUI

The SwiftUI root (see [The SwiftUI root](#the-swiftui-root)) draws every screen:

- `NativeScreenFactory` (`:shared` `appleMain`) has one function per SwiftUI screen, which Swift implements
  (`SwiftUINativeScreenFactory`) and passes into `NativeRootView`. Each returns a `NativeScreen`: the
  screen's `UIViewController` and a `dispose()` that clears its `ViewModelHolder`.
- The SwiftUI screen keeps its `ViewModelHolder`, watches `stateWatcher` and `actionWatcher`, sends every
  `UiEvent` through `onEvent`, and lets the ViewModel navigate through the shared back stack. Its strings live
  in the app's `<lang>.lproj` tables (`ReadingPlan.strings`, plurals in `.stringsdict`), read through
  `NativeLocalization`, which follows the in-app language the app language screen sets at run time.
  `scripts/check_ios_translations.py` checks that every table has the same keys and format specifiers in `en`,
  `pt-BR` and `es`. Book names, book group titles and testament titles are bundled strings of the shared code:
  Swift loads them through `NativeBookNames` (`:shared` `appleMain`), group titles keyed by
  `NativeBookNames.getGroupKey` (a constant per group, `BookGroup.key`), since a sealed interface reaches Swift as a
  protocol.
- The Plans tab (`ReadingPlan`) and the Books tab (`Books`) are drawn this way. Both follow the in-app language with
  `followingAppLanguage` (`AppLanguageObserver.swift`). SwiftUI's `Menu` and `Picker` don't report opening or
  closing, so the SwiftUI screens never send a ViewModel's menu open and dismiss events, and their analytics events
  say so.
- The Books and Episodes tabs search, sort and filter alike. What any searchable list shares lives in `:core:search`:
  the name matching with its typo correction (`MatchNames`, `NameSearch`, `buildSearchCorrection`), the name orders
  (`NameSortOrder`, `sortByName`, `SortSelection`) and the filter menu's state (`FilterSelection`, whose exclusive
  groups keep one option of a kind on, and `FilterOptionModel`), keyed by whatever identifies an item so a list of
  Bible versions reuse it. The "Did you mean" card's model is `SearchCorrectionModel<K>` (with
  `SearchSuggestionModel<K>`), which the Books and Episodes tabs (`K` = `BookId`) and the Bible version picker
  (`K` = the version id) put in their state as is; the web gets it as `JsSearchCorrection`, with string ids. What is
  about books stays in `:core:books` (`presentation/search`): `BookNameSearch` (ties go to the earlier book), Bible
  references (`FindScripturePassages`; on Episodes
  "genesis 7" lists the episodes whose chapter range, 6 to 9, includes it) and voice search (`BookVoiceSearch`). Each
  platform draws the voice sheet, the correction card, the reference notice and the sort and filter buttons from one
  shared piece (Android `designsystem/search`: `ListSortButton`, `ListFilterButton`, `SearchCorrectionSection`; SwiftUI
  `NativeScreens/Shared/Search`: `ListSortMenu`, `NameSortSection`, `ListFilterSection`, the generic `SearchCorrectionView`;
  web `components/search`: `ListMenus.tsx`, `SearchCorrectionCard.tsx`) that reports through
  the tab's own events. Books keeps its order in its view options menu on iOS and the web, beside the layout.
- The voice search's "Microphone" picker shows only where the app can listen on a chosen input: the web, in
  browsers whose recognizer takes an audio track, and the Mac. iPhone, iPad and Android leave the routing to the
  system. The platform lists the inputs (`OnMicrophonesAvailable`), `BookVoiceSearch` decides whether there is a
  choice and keeps the pick on the device, and each `StartVoiceRecognition` carries it.
- Kotlin enums reach Swift as classes, so the screen mirrors each one by `name` in a Swift enum
  (`PlanModeKind`) to map it to text and an SF Symbol with an exhaustive `switch`.
- The `iosApp` folder is a synchronized group in the Xcode project, so new Swift files and `.lproj` tables
  need no `project.pbxproj` change.
- The Day screen (`Day`) is a root route drawn this way. On wide windows the SwiftUI root and `AndroidRootNavDisplay` draw the day as a
  dialog over the screen below it (see [Wide dialogs](navigation.md#wide-dialogs)); `SwiftUIWideDialogScreen` shows one
  `DayScreenModel` as the page or as the dialog, as it does the Bible versions and contact support, so a resized window keeps the day as it was. The reader and the
  chapter study get the root's width through `NativeWideLayoutScreen.onWideLayoutChange`, a `NativeScreen` that is also
  `NativeWideLayoutAware`, the one interface a sheet that needs the width (the reader appearance) implements too, and
  the root sends it. Each of these screens also gets the width as it is built, so a study beside the reader never
  shows its bar.
  The day study card (`Day/DayStudyCardSection`) is drawn in SwiftUI too: `DayStudyCardModel` keeps `DayStudyViewModel`, builds it the first time the card shows and sends it
  `OnStart` whenever the day's passages change, with the label from `NativeBookNames.loadReadingLabel`; the card's
  actions reach `DayViewModel` as the same `DayUiEvent`s the Compose card sends (the study route, the paywall, the
  login warning, and the offline and wait notices, which the day shows as an alert). While the quota loads, the badge
  of a study to generate shows a redacted placeholder, here and in the day study's hero. `DayUiState.Loaded` offers `passageRows` and `dayIndex`, since Swift doesn't see `:core:plan` and a
  `Map` keyed by `Pair` reaches it with boxed keys.
- The paywall (`Pro/PaywallView`) is a root route drawn the same way; a failed purchase
  shows an alert in place of the Compose snackbar. The sheets and dialogs around it (paywall teaser, study unlock,
  free notes limit, congrats, subscription details, donation, PIX QR code), and the sheet to get the phone app, are drawn as [SwiftUI sheets](#swiftui-sheets).
- The reader (`Read`) is a root route too, which `toRootLayout` pairs with the verse selection panel and the study
  panel as the shared scenes do: tapping a verse selects it, and the shared selection panel (highlight, note,
  share, copy) opens over the SwiftUI text. `createReadScreen` also gets a `NativeHeightHost`, through which the
  screen tells the root around it what only SwiftUI knows: its bottom bar's height (zero in vertical reading, and on
  wide windows once the chapter loaded), which the SwiftUI root keeps its snackbar above.
  The day completion banner over the bar is the reader's own SwiftUI view (`Read/DayCompletionBannerView`), over
  `DayReadingCompleteBannerViewModel`, one per day the reader offers it (`ReadUiState.dayCompletionBanner`); its
  dismissal goes to the reader as `OnDayCompletionBannerDismissed`. `ReadHeaderUiModel.loadedVersionAbbreviation` unwraps the `Loadable` the framework doesn't
  export. The reader fonts ship in the app bundle (`iosApp/iosApp/Fonts`), and `NativeReaderFonts.load` hands Swift each
  font file's bytes (`ReaderFont.bundledFile` maps the setting to its file) and `ReaderFontRegistry` registers them with
  Core Text off the main actor; the closest system design stands in only while a font loads or when its file fails to.
  The text's scroll position lives in `Read/ReaderScroll`, not in the reader's own `@State`: SwiftUI reports the
  topmost row at each verse and the offset on every frame of a scroll, and a state the reader's body reads there
  rebuilds the whole screen each time, which a finger feels as a scroll that sticks. The body reads only what changes
  what it draws, the chapter at the top (`place`), and `ReaderScrollPosition` binds the position in a modifier of its
  own. Keep a value that changes with the scroll out of the body in the same way.
  The bars that hide as an iPhone scrolls down (`ReaderBarsOnScroll`) never change the text's insets: the navigation
  bar's room stays in the page's `additionalSafeAreaInsets` and the bottom bar keeps its place in the layout while it
  is faded out. The text keeps its first row at the top inset, so an inset that changes under the finger moves the text,
  and that move reads as a turn of the scroll that brings the bars back. Only the small views that move with the bars
  read `areBarsHidden` (`ReaderBarsFollower`, `ReaderBarsDrop`, `ReadBottomStack`). In paged reading the bars also
  come back at the end of the text, where the chapter is marked read. The reader turns off the navigation bar's own
  minimization (`ReaderBarsWithoutSystemMinimization`): on an iPhone Duo iOS 27 minimizes the bar as the text scrolls
  down, which changes the text's inset, and `setNavigationBarHidden(false)` doesn't undo it.
- Selecting a phrase (`Read/ReadPhraseGestures.swift`): `VerseTextLayout` finds the character under a touch, and a
  handle's place, in the `Text.Layout` SwiftUI made of the verse (`Text.LayoutKey`), so the words stay a plain `Text`
  and there is no second text engine to keep in step with it. Each row leaves its layout and frame in
  `VerseTextPlacements`, which only a touch reads. On iOS the gestures are three UIKit recognizers on the whole text
  (`UIGestureRecognizerRepresentable`), since a drag leaves the verse it began on: a tap and a hold, which only begin on
  a verse's words, and a handle's drag, which only receives a touch beside a handle and is the only one the scroll and
  the swipe back wait for. They send the offset under the finger as it is; the shared `ReadViewModel` picks the words.
  VoiceOver reads a verse as one element whose action selects it whole; it can't pick a phrase. A tap around the verses
  (the header, a heading, the margins) ends a phrase's selection (`OnOutsideTextClick`), while one on other words
  extends it.
  A section heading is a system `textSelection` text, whose selection SwiftUI on iOS leaves in place on a tap elsewhere:
  `Read/TextSelectionEnd.swift` ends it with a recognizer that watches the reader's taps and takes none, and that tap
  selects no verse.
  The Mac takes a click and a drag of the mouse, both SwiftUI gestures, since its scroll takes neither, and draws no
  handles: a click before the phrase moves its start, any other sets its end. On both, the panel opens at the drag's
  first word, so the root waits for the drag to end before it shows one (`PhraseDrag`): beside the text it would lay
  the words out again under the finger or the pointer. Command-C is the panel's copy button, read from the window's keys
  (`WindowKeyMonitor`) so that a text with the focus keeps its own copy.
- An Apple Pencil highlights without selecting (`Read/PencilHighlightGesture.swift`, iOS): `PencilStrokeRecognizer` only
  takes touches of the pencil type and begins once the Pencil moves, so a tap and a hold of it stay a finger's. The
  scroll waits for it and stays still during the stroke, SwiftUI's own recognizer doesn't wait, and it waits for the
  swipe back from the screen's edge. It sends where the stroke began and ended (`OnStylusStroke`), and until then
  `PencilStrokeMark` marks the words the shared `findWordsInVerse` gives, the ones the highlight will cover. The mark is
  drawn over the words and not in their text, whose layout would change under the Pencil. The recognizer refuses a touch
  on a `PKCanvasView`, where the Pencil writes, so a canvas over the reader needs nothing of it. A finger's tap or hold
  that shares the screen with a stroke is taken for the resting hand and selects nothing.
- Listening is drawn in SwiftUI too. The reader watches its own `ReadListeningViewModel` beside `ReadViewModel`
  (`stateWatcher`, and `actionWatcher` for the sleep timer's notice), so the same remote config gate
  (`ReadListeningUiState.isAvailable`) shows the listen buttons, the mini player, the word being read and the finish
  offer. `:core:chapter_listening` is exported, since its status and sleep timer enums reach Swift through the
  state. `ListeningPlayerUiModel` exposes its times as clock text and the word being read as plain offsets
  (`spokenWordSpan`), because a `Duration` and an `IntRange` don't reach Swift usable. The player route is an overlay
  of the root, and its `NativeListeningPlayerScreen` presents a native page sheet from a point-sized view: the root
  asks it to slide the sheet away (`dismissSheet`) or back (`presentSheet`), and a swipe down sends `OnDismiss`. The speed options and the slider's mapping of a fraction to a
  verse live in `ChapterListeningPlayerViewModel` (`speedOptions`, `OnSeek(fraction)`), so both apps share them.
- The verse selection panel (`Verse`) is drawn in SwiftUI over the SwiftUI reader. The root's layout joins it to its
  reader's page, beside the reader on wide screens, where it fills the pane, and over the reader's bottom on narrow
  ones. There the panel reports its height (home indicator included) through `NativeHeightHost` and the root
  sizes its view to it, at most 90% of the screen, which leaves the reader above it taking the taps that grow the
  selection. `NativeVerseSelectionScreen.onWideLayoutChange` hands it the root's wide layout, and on narrow screens it slides in, follows a drag on its grabber and slides away
  before sending `OnClearSelectionClick`, as the Compose panel does. `stateWatcher` skips the null state, since an
  emptied selection pops the panel's route. `VerseSelectionUiState.verseNumbersLabel` gives Swift the verses part of
  the reference ("1-3, 5"), and a copy shows the root's snackbar through `NativeSnackbar`.
- The book details screen (`BookDetails`) is a root route too. Its synopsis and the day reading complete's reading
  label ("Genesis 1-3, Mark 1", what the study is generated with) come from the shared code's bundled strings through
  `NativeBookNames.loadSynopsis` and `loadReadingLabel`. The button over the chapters sends
  `OnToggleAllChapters`: the ViewModel marks the book at once, and on a finished book it asks first
  (`isConfirmingUnmarkAll`), which the screen shows as a system alert whose buttons answer with
  `OnUnmarkAllConfirm` or `OnUnmarkAllDismiss`, so the question's shown and dismissed events come from Apple too,
  as from Android and the web.
- The report of what the AI wrote (`Report/ReportView`) is a sheet over `ReportAiContentViewModel`, opened by the
  `AiReportButton` in the chat's bubbles and at the end of both studies. Its confirmation is the root's snackbar, which
  the shared ViewModel sends as the sheet closes.
- The annotations screen (`Annotations`) is a root route too. Its search is the system search field, its type
  filter a segmented control, and its book and period filters SwiftUI `Menu`s, which send only the option picked: the
  menu, row menu and search clear events the Compose dropdowns and field send never come from iOS, and their analytics
  events say so. A row opens its chapter on a tap and its actions (open in chapter, add or edit note, share, remove)
  from its menu, a long press or a swipe; the removal still asks first. The custom period is a sheet with a start and an
  end date picker that sends the same UTC midnights as Material's range picker (`DayPickerDates`). The removal notice
  goes to the root's snackbar through `NativeSnackbar`, which the root draws over its pages. A passage's
  verses read like everywhere else ("1-3, 5") through `NativeVerseReferences`.
- The chapter study (`Study/ChapterStudyView`) and the day study (`Study/DayStudyView`) are root routes too, built
  as pages; the root's layout puts the chapter study beside the reader while
  [the study pane](navigation.md#the-study-pane) shows, while the day study is a page
  at any width. The root hands the chapter study that through `NativeWideLayoutScreen.onWideLayoutChange` (`NativeRootState.isWideLayout`): beside the reader the screen hides its
  navigation bar, and the chapter study sends `ChapterStudyUiEvent.OnWidthClassChanged` so an outline tap
  keeps the study open. Both read their `Loadable`s through `NativeLoadable` and their text from `Study.strings`;
  the chapter study's reference ("Genesis 3") comes resolved in `ChapterStudyUiState.chapterLabel`
  (null while loading or after a failure, when Swift formats its own). The
  study's sections are SwiftUI views over the shared models (the AI writes plain text, not markdown): the day study's
  tabs are a segmented control instead of a swipeable pager (each tab starts at its top, but what was expanded on it
  stays expanded, as the pager keeps its pages), its chapters and questions expand on a tap, and the
  chapter study's Chat button floats at the bottom like the Compose FAB. The day study's notices (free limit reached,
  wait for other studies) go to the root's snackbar through `NativeSnackbar`. A study generated before opens by itself, as the shared pane does.
- The card that follows the day studies generating in the background (`Study/DayStudyBackgroundGenerationView`)
  is drawn in SwiftUI over the root (`NativeRootOverlays`, below). A job's phase reaches Swift as
  `DayStudyBackgroundGenerationUiState.phaseIndexOf`. A view hosted over the whole root would take every tap, so the
  card reports through `NativeOverlayCardHost` whether it shows and how tall it is, and the root hosts its view at
  that height only while either says so: the card slides up once it knows its height, and slides away before it
  reports zero.
- The AI chat (`Chat`) is a root route too. The screen sends the same `ChatUiEvent`s as Compose, so sending, retrying,
  the suggestions, the paywall from the locked composer and the login warning for a signed-out send all go through
  `ChatViewModel`, and its back button pops the route once through `NativeNavigator`, as the Compose entry does.
  `createChatScreen` gets a `NativeHeightHost`, to which the screen reports its composer's height, so the root
  keeps its snackbars above it, as the Compose screen does with `ReserveBottomOverlayHeightEffect`. The thread
  follows its end while an answer streams until the user drags it (`onScrollPhaseChange`), and scrolls on
  `ChatUiAction.ScrollToBottom` only while it follows, as Android's `ChatScrollEffect` does. The history is a sheet
  with the system search field, or on a wide screen a column beside the thread (`ChatHistoryColumn`, below); rename
  is a system alert with a text field and delete a confirmation alert, opened from a row's swipe actions or context
  menu, so the row actions toggle (`OnConversationActionsToggle`), which only expands the Compose row, never comes
  from iOS. History section months come from the system calendar (`RelativeDateText.monthName`).

### The screen folders are layered

`iosApp/iosApp/NativeScreens` is layered as the Gradle modules are (see
[Dependency rules](module-structure.md#dependency-rules)), though the app is one Swift module that would compile any
use. A folder holds one screen or flow, and never uses what another one declares. What two of them show or read goes
down, never sideways, to `Shared/`, in a folder of its own kit (`Covers`, `Search`, `NoteDrawing`, `Listening`,
`Study`…). `Shared/` and the files loose in `NativeScreens` never use a screen. Only the composition root,
`SwiftUINativeScreenFactory.swift` and `ListeningMiniPlayerOverlay.swift`, uses the screens, and nothing there uses it:
it is where two screens are put together. A screen that drives another one's model takes a protocol instead, as the
pane beside the reader does with `ReaderPaneReader`.

`scripts/check_swift_screen_layers.mjs` (tested beside it) checks this, and the `swift-layers` workflow runs it on
Linux:

```bash
node scripts/check_swift_screen_layers.mjs
```

It reads names, there being no `import` between folders: what a file declares at the top level, and what its
extensions add to Apple's types that `APPLE_TYPES` lists (`extension View`, members and labeled initializers) and to
the shared types `NativeScreens` declares, looked for outside comments and strings. A new folder is covered without touching
it. It doesn't see a member a screen adds to any other type, such as a model of the Kotlin framework's, nor a
`subscript`, so keep an extension that two screens call in `Shared/`. It has an `EXCEPTIONS` list, empty: move the shared piece down instead.

### Colors in SwiftUI

The brand is one color on Apple platforms: `AccentColor` (the logo's blue, with dark and high contrast variants), in
the app's asset catalog, which the Mac target shares, and in the widget's. Everything else is a system color (labels,
backgrounds, fills, separators, system red for a destructive action), so the screens follow the system's appearance
and accessibility settings.

- On iOS the app's window takes the accent as its tint (`WindowAccentTint` in `ContentView`, and `NativeNotice` for
  its own window): each screen is a hosting controller UIKit shows in a window, whose tint stays the system's blue
  whatever the target's global accent color names. `UIWindow.appearance().tintColor` doesn't reach it either, so a
  new `UIWindow` sets its own tint. The Mac takes the catalog color by itself, when the system's accent is Multicolor.
- State is drawn in the tint: a read day or chapter, a completed week or book, progress, a favorite, a selected
  option. No green for done, no orange for late (a neutral label), no gold for Pro.
- A `Toggle` drawn as a switch takes `.tint(.accentColor)`, since the system's default is green.
- `StreakGold` is the one other named color, for the streak's flame only: never for text, which it can't carry in
  the light appearance. With Increase Contrast on it darkens to keep 3:1 on a white row.
- Verse highlight colors, the share card's gradients and the donation methods' own brand colors are content, not
  theme, and stay as they are.
- The downloads' Live Activities draw on their own dark surface in every appearance, so they use the accent's dark
  value as a literal rather than `AccentColor`.

### The downloads' Live Activities

- Bible versions and episodes share one Live Activity (`iosApp/BibleDownloadWidget/DownloadLiveActivityWidget.swift`) and
  one tracker of what is up (`Download/DownloadActivityTracker.swift`), each over the kind's own `ActivityAttributes`.
  A new kind of download adds its attributes, how they name it (`DownloadActivityPresentation`) and a class that answers
  the Kotlin interface (`IosDownloadLiveActivity`). Never rename an attributes type: iOS finds by that name the activities
  an older build left up.
- The buttons are one `LiveActivityIntent`, `DownloadActionIntent`, which iOS performs in the app's process, woken up in
  the background when needed; `DownloadActions.kt` carries them out and returns once they are done.
- The widget can't read the app's language, so the app sends every text in the state, and sends it again when the
  language changes.
- Kotlin decides what to show: `EpisodeDownloadCoordinatorImpl` tells `EpisodeDownloadNotifier` each change of an
  episode's download, and waits for the last one, since iOS may suspend the app as soon as the download ends.
- How an episode ended stays on the Lock Screen for ten minutes when the app is in the background, as nothing else tells
  it; a Bible version has its own notification.

### Liquid Glass and bars in SwiftUI

The screens follow Liquid Glass by the rules iOS 27 and macOS 27 give it, on deployment targets (iOS 18, macOS 15)
that have none of it. The material itself arrived with iOS 26 and macOS 26, which is what the availability checks
name:

- Glass is the system's, on navigation and controls only: the bars, the tab bar, menus, alerts and half-height
  sheets draw it by themselves. Content (cards, rows, the reader's text) never sits on glass, and nothing depends on
  seeing through it, since the user can turn its transparency down. The reader's mini player is a control, not
  content, so it floats as a glass card (`glassCard(cornerRadius:)`).
- A screen never checks the system version. `LiquidGlass.swift` names each role and draws the glass where it exists
  and the earlier material elsewhere: `floatingGlassButtonStyle()` for a control that floats over the content (the
  reading plan's shortcut to the active day, above the tab bar on an iPhone) and `BarSymbol.more` for the overflow
  menu's symbol in a bar. A new glass API goes there, behind `#available`, with its fallback. The root draws its
  snackbar and the background study card over the tabs, in the same place, so it reports the room they take
  (`RootBottomOverlay`) and a floating control sits above it.
- One accent per screen: only the main action is `.borderedProminent`, and it stays in the content, never inside a
  glass bar's group of items. The one exception is a wide reader, which has no bottom bar: its read button is a
  navigation bar item of its own, apart from the group. The buttons around it are `.bordered` or `.borderless`.
- A root tab has no large title, since the tab bar names it: `SwiftUITabScreen(usesLargeTitle: false)`. Plans
  and Books are drawn this way, with `BarSymbol.more` and `BarSymbol.filter(isActive:)` in their bars; Profile, with
  no bar item, hides its bar. Books keeps the system's search field, which an iPhone always shows under the bar's buttons
  (`toolbarPrincipal` and a default search toolbar item both leave it there), with the title removed. An iPhone's
  bar then holds the screen's main control as the `.principal` item (the plan order). Two things to know about that
  item: `ViewThatFits` draws nothing in a bar, which offers its items no size, and `toolbar(removing: .title)`
  removes the principal item too, so it is only for a bar that shows neither.
- An iPhone on its side (`verticalSizeClass == .compact`) lays out in two columns, whatever its width class, with
  the compact version of a tall card.
- The columns of a screen meet at the fold of an iPhone Duo held open on its side, flat or half open: the plan's two
  lists, the two-column Books and Profile, and the chat with its conversations read where the fold crosses them
  (`FoldColumnsReader`, over the root's `verticalFoldFrame`) and leave its room as the gap. The middle of the screen's
  safe area is not the fold: the system's bar at one side moves it. On the fold the profile's account and legal links
  go in a column, since across both they would lie on it.
  A study's one column of sections turns into two there (`StudyColumns`), and what it shows in one piece (its tabs, its
  offer, its skeleton) goes to the leading side (`StudyFoldSide`). The system centers a bar's title in the safe area, where the
  fold runs through its end, so the study's and the chat's move over one of the sides (`readsFoldTitle`).
- A list row doesn't stretch across a wide screen: from 600 points the Books list lays each group out as two cards
  side by side, read down the first and then the second (`BookColumns`), in a scroll view, since two `List`s would
  scroll apart. A card drawn by hand takes `GroupedCard.cornerRadius`, the system's own for a grouped section, and a
  row's swipe action becomes its context menu there.
- A list centers its content in a readable column on a wide screen with `readableColumn(maxWidth:)` (the book
  page, Profile): safe area padding, which adds to the list's own margins. `contentMargins(.horizontal, 0, for:
  .scrollContent)` replaces them instead, and takes an inset grouped list's inset away.
- The Day screen's one filled button is the day study card's (generate, view, unlock or subscribe): the card is a
  plain grouped row with a neutral badge, "Mark as read" is the passages section's last row (a toolbar button on the
  Mac, where a passage row ends in its action ("Open") instead of a chevron), the completed date ends in a bordered "Edit", and
  the notes' trash is neutral, since only the alert's confirming button is red.
- The reader's one filled control is the read button. The study button in the navigation bar stands between it and
  the neutral bar buttons: glass with a light wash of the accent and its label in the tint
  (`tintedGlassButtonStyle()`). In paged reading the read button floats at the bottom beside a glass
  group of icons (the chapter before, listen, the chapter after: `glassControlGroup()`), over a fade of the text
  rather than a bar; once read it steps back to a glass capsule in the tint (`floatingSecondaryButtonStyle()`). Laid
  out wide there is no bottom bar: the read button stands in the navigation bar beside the group with listen, the
  appearance and the version, apart from it (`ToolbarSpacer`), with its name while the bar has room and as its symbol
  alone otherwise. A bar draws only the icon of a `Label`, so a named bar button is an `HStack`. The end of a chapter names the chapters before and
  after, the study card there is a button on glass washed with the accent (`tintedGlassCard(cornerRadius:)`, the one
  exception to glass staying on navigation and controls; a plain wash before Liquid Glass), and the mini player floats as a glass
  card (`glassCard(cornerRadius:)`) with tonal controls. Vertical reading, which has no bar, still ends each chapter
  with its read button.
- A study's one filled control is its main action: Generate, Unlock or Subscribe on the offer, Retry on a failure,
  and Chat on an open chapter study, where it floats over a fade of the text; beside the reader, whose read button is
  the filled one, Chat steps back to a bordered capsule in the pane's header (`StudyPaneHeader`). The offer's symbol
  sits on a neutral tile (`AccentIconTile`), its badge is neutral, the bar's reference is secondary, and section
  symbols are outlines in the tint. A study's cards are the grouped card (`studyCard()`), its text column is at most
  680 points wide, and the key verse is the reader's serif straight on the page. The day study's "Ask about this
  reading" card is a button on glass washed with the accent, like the reader's study card. The background study card
  floats as a glass card with nothing filled on it: its symbol is in the tint and "Open" is bordered.
- The chat's one filled control is the send button, a circle beside the field, which floats as a glass capsule over a
  fade of the thread (a bordered field on the Mac). The user's bubble is a light wash of the accent and the
  assistant's a card, each with a small corner toward its side; the context pill, the free questions left and the
  suggestion chips are neutral. Once the free questions run out the subscribe button takes the field's place, and is
  the filled one. In the history, the open conversation takes a neutral selected fill and the rename swipe is gray.
  The history is a sheet, and from 840 points of width on a screen that isn't short (a wide iPad, an open
  iPhone Duo, a Mac window) a column beside the thread (`ChatHistoryColumn`), with a search field of its own and no
  history button in the bar. Both draw the same list, and the column shows the conversations the ViewModel already
  observes, so it sends no event to open.
- The paywall's one filled control is Subscribe, a capsule that floats over a fade of the page rather than on a
  bar. Nothing is gold: the crown is in the tint on a neutral tile, the selected plan is outlined in the tint, and
  the savings badge is neutral. Under the button come the terms a store asks for on the screen that sells a
  subscription: that the selected plan renews by itself and for how much, where the payment happens, and links to the
  Terms of Use and the Privacy Policy. The plans load as a skeleton, and when they fail the card has a
  retry (`PaywallUiEvent.OnRetryClick`), and the legal links go through `OnLegalLinkClick`, so both taps are tracked: the
  apps open the legal text's screen over the paywall, and the web opens the site's page (`LegalUrl`) from the
  `OpenLink` action. A short screen at least 600 points wide (an iPhone on its side, an open iPhone Duo) lays out in two columns, what Pro
  unlocks beside the plans and the purchase, and a Mac window lays the two plans side by side. The Mac buys through
  StoreKit, as iOS does, with RevenueCat's Apple SDK behind a Swift bridge (`RevenueCatMacStoreBilling`, see
  [Mac billing](../setup_revenuecat.md#4-mac-billing)), so its paywall shows the Mac App Store's prices and its own
  purchase sheet; the browser checkout and its "Open again" are the web's alone. Subscribe spins only for a purchase;
  a restore spins beside its own link.
- A sheet that asks for a decision (the paywall teaser, the study unlock, Pro unlocked, donating) has its symbol in
  the tint on a neutral tile (`AccentIconTile`), one filled capsule (`sheetMainButtonStyle()`), a tonal one for the
  second action (`sheetSecondaryButtonStyle()`) and a borderless dismissal. The donation methods take the tint, not
  each service's brand color. The subscription status ends in "Manage subscription", which sends
  `OnManageSubscriptionClick` and opens the page its `OpenLink` action names (Apple's subscriptions page for one
  bought on the App Store, the customer portal in the browser for one made on the website whose `webManagementUrl`
  is set), or in a line naming the store that can change it.
- On iOS and iPadOS the Profile tab has no bar: the tab bar names it, and a band of the bar's material stands under
  the status bar for the rows that scroll behind it. The Mac keeps the title in its window toolbar. Its rows carry an outline symbol in the tint (`ProfileRowSymbol`), never a colored
  tile, and Pro is a row with a crown like the others. Red is for the button that confirms: the Sign out button, the
  "Delete account" row and the symbols of the delete sheets are neutral, while a device's "Sign out" and "Remove
  current photo" stay red, since they act at once. Signed out, Sign in is the one filled control; a session
  error shows no button, since the shared state reports it for a signed-in session too. An account without a photo shows its initials on a neutral circle. Account details opens with the account's photo, name and e-mail centered above its rows (`AccountDetailsUiState.profile`, a placeholder while it loads, nothing without a profile); a missing or blank name (`UserProfile.displayNameOrNull`) reads "User" there and on the Profile card. The login sheet has a title
  and two capsules, Apple's own button and Google's on a neutral surface with its logo, the only brand colors in the
  app. The photo crop is pure black, and the expanded photo sits on a plain black scrim.
- Annotations has no filled control and no accent of its own: the highlight colors are content, and the only strong
  colors there. A filter menu that is on takes a light wash of the accent with its label in the tint, and a
  passage's symbols off a highlight are neutral. In the release notes both tags are neutral ("Recent" in the label
  color, "Not available yet" a step quieter). The image composer's one filled button is Share; the selected font and
  background are marked in the label color, and Save is a bordered circle that the Mac leaves out while the shared
  save can't write there.
- From 840 points of width, and on an iPhone on its side, the profile lays its sections out in two columns (the
  account, annotations, Pro and the preferences, then the rest). One list can't do that and two would scroll apart,
  so there each section is a card drawn by hand: `ProfileSection` is a list section in the list and that card in
  two columns (`profileUsesCards`), with the same rows in both.
- On a window at least 840 points wide and 500 tall, the theme, the language, the study suggestion, the connect watch
  sheet and the account details open beside the Profile tab, as in the system's Settings, instead of over it. They
  stay the sheet routes they are in the shared back stack: `NativeRootController` draws the sheet route on top (a
  `SwiftUISheetScreen` with a `profilePaneKind`) as the main page's trailing pane, with the width the book beside the
  Books list takes, and doesn't present it. `ProfileSidePane` tells the profile which row to mark and lets it close
  the open screen before it opens another, so the new one takes the pane. The pane closes with its close button, the
  Mac's Back command or a change of tab, each through the screen's ViewModel. A window that narrows turns it into the
  sheet; a sheet already presented stays one when the window widens. On the Mac the pane leaves the window's toolbar
  to the profile (`setShownInPane`), so `SheetNavigation` draws the title and the X itself there, and Escape closes
  it. Login, log out, delete account and the other alerts stay sheets and alerts over the window.
- From 840 points of width, and on an iPhone on its side, Annotations shows its filters in a column beside the list
  (`AnnotationsFilterColumn`) instead of in the list's first section: the types, the highlight colors, the periods
  and the books as lists of options with their counts, the selected one on a neutral fill with its title in the
  tint. It sends the events the narrow layout's picker and menus send, and the list keeps a readable column of 680
  points beside it.
- A few things the Mac needs said, since AppKit's defaults differ from iOS's. A form lays out in columns, centered,
  unless it takes `.formStyle(.grouped)`, which the Mac's `SheetHostingController.sheet` gives every sheet the root
  presents and `SheetNavigation` its content, so a Mac sheet is the grouped list iOS draws. A SwiftUI `.sheet` inherits
  neither the style nor a size from the page that shows it, so one that holds a form or a list takes
  `macSheet(idealHeight:)`, which gives it both. A text field in a form draws its title as a label beside it, so its
  placeholder goes in `prompt`, with `labelsHidden()`. A text field of several lines (`axis: .vertical`) ends its editing
  on Return, which selects the whole text or drops the focus, so it takes `multilineFieldReturn()`, which starts a line,
  or does what the field is for (the assistant's sends). A button that is a row of a list or a form would be a push button
  across the row, so a row takes `choiceRowButtonStyle()` (borderless on the Mac, which keeps it in the keyboard's focus
  order, and the row's own style on iOS); `ProfileSection` gives it to every row of the profile's list, and a row that
  deletes takes `destructiveRowButtonStyle()`, red on the Mac too. And AppKit draws the Sign in with Apple button at its
  own height whatever frame it gets, so on the Mac the Google button takes that height, measured from the button, and
  the Apple one is told to span the width (`sizeThatFits`). And a `List` removed while its view is in a live resize (an
  edge or the sidebar's divider being dragged, a window zoom, the sidebar hiding) crashes AppKit, so a screen that swaps
  its `List` by width reads that width with `readsWidth(atLeast:)` or `readsRegularWidth`, never `onGeometryChange`: on
  the Mac they report the new width once the resize ends.
- Loading is a skeleton of the content's shape (`SkeletonBlock`), not a spinner in an empty screen. It pulses
  unless Reduce Motion is on, and the screen labels it once for VoiceOver. `.redacted(reason: .placeholder)` stays
  for a value that loads inside content already on screen, such as the study badge.

### The SwiftUI root

`ContentView` draws the app on iOS with the SwiftUI root (`NativeRootView`). It draws the shared `AppBackStack`
with the SwiftUI screens, without Compose:

- `NativeRootNavigation` (`:shared` `appleMain`, `nativeui.root`) is the iOS analogue of `AndroidRootNavDisplay` and the
  web's `NavigationPresenter`: it has `AppBackStack` follow the commands and tracks each destination through the same
  `hostBackStack` (`:shared` `commonMain`) as the web, tracks each tab switch (not on the back stack), takes the root's size (`onLayoutChange`: wide from wider than 700 points;
  a reader gets its study companion where the window has room for [the study pane](navigation.md#the-study-pane) and the
  person keeps it open, and a narrowed window or a closed pane drops it; wide and at least 480
  points tall, a day is a dialog), and publishes a
  `NativeRootState` through `stateWatcher`. Each back stack entry is a `NativeRootEntry` that keeps its identity
  while its route stays, so Swift never sees a `NavKey`; `createScreen` builds its screen with the
  `NativeScreenFactory` functions (`NativeRootScreens`).
- The state's layout comes from `toRootLayout` (`:core:model`), which lays the entries out as the Compose scene
  strategies do: overlays (the sheet and dialog routes, shown only while nothing but overlays is above them, so the
  listening player, which isn't a native sheet, hides the sheets below it) over
  pages pushed one over another; on wide windows the day counts as an overlay (a dialog), a page holds the reader with
  its study beside it while the study pane shows (`StudyPanelScene`), and the verse selection panel joins its reader's page, over
  its bottom on narrow windows and in the study pane's place, open or closed, on wide ones (`VerseSelectionScene`).
- `NativeRootController` (`iosApp/NativeRoot`) shows the pages in a `UINavigationController` with its bar hidden,
  since every screen brings its own navigation bar in a `UINavigationController`, which neither a SwiftUI
  `NavigationStack` nor another navigation controller can push. A page (`NativeRootPageController`) lays out the
  two panes with the divider the user drags (the share is `DayStudyPanelViewModel`'s, as in Compose) and sizes the
  narrow panel to the height it reports (`NativeHeightHost`). The sheets present themselves through their
  `NativeSheetScreen` (`present(host:popRoute:)` and `dismissSheet()`), and the listening player from its
  point-sized view. Each screen is disposed once its entry leaves the back stack and its
  page has slid away.
- A back swipe the user finishes (an interactive pop, never a page count that differs) pops a page in UIKit and tells
  `NativeRootNavigation.navigateBack()`, so the shared stack stays the
  source of truth (the study beside a reader leaves with it); a page with the verse selection panel takes no back
  swipe, since the shared stack would only drop the panel. UIKit refuses the swipe while the stack's bar is hidden, so
  the root is the gesture's delegate, set only once the stack's view is loaded: before that there is no gesture yet. A screen whose content is dragged up
  to the edge (the photo crop) refuses the swipe, and the Mac's Back command, by being a `BackSwipeRefusingScreen`.
- The main route is a SwiftUI `TabView` (`NativeRootTabsView`) over the tabs' SwiftUI screens, each built the first
  time its tab shows; a tap goes through `MainScreenViewModel` as in Compose, which tracks it. On the Mac, the tabs
  sit in the window's sidebar (`.sidebarAdaptable`) instead of segments in the toolbar, and the sidebar ends
  (`.tabViewSidebarBottomBar`) with the callout to get the phone app while `mobileAppCalloutWatcher` says it shows:
  a click opens the sheet (`MobileAppNavRoute`) and its X hides it for good. The sidebar is narrow, so the callout
  is its invitation alone, on up to two lines. Inside the `TabView` a
  `UINavigationController` gets neither the screen's title nor its toolbar, so on iOS `SwiftUITabScreen` hosts each
  tab in a SwiftUI `NavigationStack`.
- `NativeAppSession` does what `AndroidAppRoot` does besides drawing: `AppViewModel` starts the app's content, follows the
  foreground and background, and gives the theme the window follows.

- `NativeRootOverlays` gives the SwiftUI root what `AndroidRootNavDisplay` draws over the screens: the messages of
  `AppSnackbarController` (`snackbarWatcher`, a string resource of a shared Compose screen read as it shows) and the
  background day study card with its `NativeOverlayCardHost`. `NativeRootController` draws them over the pages and
  under the sheets: the snackbar (`NativeRootSnackbar`, one message at a time, a few seconds each, announced to
  VoiceOver, a dismissible one closed by its button or a swipe down, and between messages the first sync's status from
  `SyncStatusViewModel`) stays above the tab bar on the main page (the tab's safe area,
  `NativeRootTabsModel.bottomInset`) and above the bar of the screen on top, which the screen
  reports to the root through `NativeHeightHost`; the card sits where `DayStudyBackgroundCardLayout` puts it. Each view
  only takes the room its content reports, so the screens below keep their taps. `NativeRootNavigation` opens the
  pending Bible updates prompt when there are new revisions to offer, as `PendingBibleUpdatesPromptOverlay` does. The
  in-app update download progress (`InAppUpdateDownloadOverlay`) has no SwiftUI version: iOS updates through the App
  Store, so its download never starts there.
- The release notes are a SwiftUI screen over `ReleaseNotesViewModel` (`ReleaseNotes/SwiftUIReleaseNotesScreen`,
  `createReleaseNotesScreen`), in both roots.
- The Privacy Policy and the Terms of Service are a SwiftUI screen over `LegalDocumentViewModel`
  (`Legal/SwiftUILegalDocumentScreen`, `createLegalDocumentScreen`), in both roots. It is a page, never a sheet, so
  opened from the login sheet it takes the sheet's place, and the sheet presents itself again on the way back. The web
  has no such screen: it opens the site's pages in another tab.

- A book opened from the Books list shows beside it on a wide window (840 points and at least 500 tall: an iPad on
  its side, an open iPhone Duo, a Mac window), as the Android and web hosts do: the book's route stays a page of the
  shared back stack, and `NativeRootController` draws it on the main page (`itemBesideList`), at the trailing side
  of a narrowed tab view (`NativeRootPageController`'s trailing pane; `ListSidePane.paneWidth` gives the list 380
  points on an iPad, half an open Duo, and 300 beside the Mac's sidebar). The narrowed list drops to one column by
  itself. The root finds the book by its screen, a `BesideListScreen`: beside the list it closes with an X, and on
  the Mac it leaves the window's title and toolbar to the list and draws its own header. There the book keeps a page of
  its own (`NativeRootController.panePage`), laid over the room the main page leaves at its trailing side, so a window
  that narrows or widens only changes that page's frame and bar and its view never leaves the window. One
  book at a time: the list pops the open book before it opens another (`ListSidePane.closeOpenItem`), and a tab
  switch or the Mac's Back command pops it too. The list marks the open book's row or card
  (`ListSidePane.shownBookId`) with `GroupedCard.selectedRowBackground`, the fill Profile and the chat's history mark
  their open row with too; the Episodes list marks its open series the same way (`ListSidePane.shownSeriesId`). A page pushed from the book (the reader) covers both.
- The Episodes tab (`Episodes/`) shows in the SwiftUI root's `TabView` where `MainScreenViewModel`'s tab list holds
  it (`NativeRootTabsModel.tabs`), which is every Apple platform. A series opened from it is a
  `BesideListScreen` too, so it shows beside the list on a wide window as a book does beside Books; the list hands
  `EpisodesUiEvent.OnBookClick` the series open there (`ListSidePane.openItemId`), and the ViewModel pops it before
  it opens the next one. The book's page draws its series card between the synopsis and the chapters over its own
  `BookEpisodesSectionViewModel` (`BookDetails/BookEpisodesSection.swift`). A `Label` in a button of a `List` row
  takes `.labelStyle(.rowButton)` (`SheetComponents.swift`): on iOS the list draws a label's icon in the accent
  color, which can't be seen over a filled button, and in a column of its own. The episode art is a placeholder tile
  (`EpisodeArt.swift`), and a playback failure goes to the root's snackbar through `NativeSnackbar`. The search
  field's clear and Cancel buttons send `OnSearchClear` when they empty a non-empty search.
- A series' rows carry a download control beside the row's own button (`Episodes/EpisodeDownloads.swift`), drawn from
  `EpisodeRowUiModel.download` and absent where it is `Hidden`; removing a download asks first in a
  `confirmationDialog`. The bar's downloads button (the pane's header beside the Episodes list on the Mac) shows only
  while `EpisodeSeriesUiState.Loaded.downloads` is set, and opens a SwiftUI sheet of every series' downloads, its sizes
  through the `.byteCount(style: .file)` format style (`LocalizedStringTable.fileSize`). A download failure goes through `NativeMessage`, so
  it shows as an alert over that sheet. The "Series complete" badge sits on the series' header, its row of the
  Episodes tab and the book page's card. The congratulations alert is one modifier, `seriesCompletedAlert`, that
  keeps its own copy of `pendingCelebrationEpisodeCount` and reports it once dismissed: the series shows it once it is
  on screen (`reportsShown`) with nothing presented over it, and sends `OnSeriesCompletedShown`, which saves it. The
  player draws the same alert for the series an episode it saw end completed
  (`EpisodePlayerUiState.Loaded.pendingCelebrationEpisodeCount`), once it is on screen with no settings sheet open, and
  reports it on dismissal too; the next episode's countdown waits for it.
- The episode player (`Episodes/EpisodePlayerView.swift`) is a root page over `EpisodePlayerViewModel`, so a tap on an
  episode opens it on iOS and macOS as on Android (`isEpisodePlayerScreenDrawn` is true on Apple). A `Duration`
  reaches Swift as an encoded `Long`, so it reads the position, the length, each line's start and the sleep timer as
  seconds through `NativeEpisodePlayer` (`:shared` `appleMain`), and keys the scene pictures it keeps in memory
  (`EpisodeSceneImages`) by their URL without the grant (`TimelineSceneModel.imageCacheKey`). It is a watch page: the stage
  (`EpisodeWatchStage`) with controls that hide by themselves, then the details, the capsules and the series' episodes,
  or the transcript in their place. The page draws its own way out on the stage, so only the wide layout (an iPad, the
  Mac) keeps the page's bar (`EpisodePlayerScreenModel.setBarHidden`). An iPhone on its side fills the screen with the
  video, the episodes and the transcript in a panel over its trailing 40%, or, in audio only, splits the controls from
  them; the stage's full screen button turns the phone with `requestGeometryUpdate`. Where there are two columns (an iPad
  on its side, the Mac), theater mode (`EpisodeWatchTheaterPage`) puts the video across both, the details and the tabs
  under it, all in one scroll; the stage's button, its menu and its key turn it on and off. It follows the shared
  `EpisodePlayerUiState.isTheaterModeEnabled`, which says what the person chose, not what shows: a page of one
  column, or audio only, draws as usual and theater comes back with the room or the video. Android does the same on a
  tablet on its side (`EpisodeWatchTheaterLayout`), with the button and the key, and never on a fold. On the Mac and the
  iPad the words over the picture and the subtitle grow with the stage's width (`EpisodeStageScale`), as the web's do, and
  the picture darkens under the scene's words; an iPhone keeps the system's sizes. The gear opens the settings root
  (`EpisodePlayerSheet.SETTINGS`), whose rows open the other sheets; all of them follow
  `EpisodePlayerUiState.Loaded.openSheet`, so a swipe down sends `OnSheetDismiss` and a pick lets the ViewModel close
  them. Its `actionWatcher` shows a download's failure with the series screen's notice.
- The player's keys are the shared `EpisodePlayerShortcut`, with the keys of each in
  `EpisodePlayerUiState.Loaded.shortcuts`, named by the character they type so they work on any keyboard layout. Each UI
  keeps the ones it can do in the layout on screen, and shows that same set in the list `?` opens
  (`EpisodePlayerSheet.SHORTCUTS`). A key sends `OnShortcutPress`, or `OnShortcutPercentPress` for a digit, and the ViewModel
  turns it into the event of its button, so progress, the paywall and the analytics follow the button's rules; the full
  screen, minimizing and the web's volume belong to the UI, which does them and sends the event to be counted. Volume
  and mute exist only on the web, and elsewhere are the device's (`isEpisodeVolumeInPlayer`), so the state leaves them out.
- A key's skip shows its seconds over the position bar, in the thumb's place, adding up while the skips go on one way
  ("-20"), as YouTube does: `SkipBubble` on Android and the web, `KeySkipBubble` on Apple. A full screen or a stage whose
  controls are hidden shows the bar for it. A double tap's or click's seconds stay on the side of the picture that took it.
  The chapter listening player shows the same over its slider. Its keys are the shared `ListeningSkipKey` (the arrows for 5
  seconds, J and L for 10), which never change, and a key sends `OnSkipBy`, in seconds of the clock the player shows,
  whatever the speed.
- The person can change those keys, in the same list, which the gear's settings open too where there is a keyboard. The
  rules are shared: `EpisodePlayerShortcutKeysResolver` lays the keys saved on the device over the defaults, and
  `EpisodePlayerShortcutEditor` takes the next key pressed, or says why it can't (`EpisodePlayerShortcutRefusal`: one the
  player can't use, one that never changes, or one another shortcut has, which `OnReplaceClick` takes from it). A shortcut
  left without a key stays in the list with an empty slot, and a default key comes back once the shortcut that took it
  lets it go. The UI only hears the key and draws `EpisodePlayerUiState.Loaded.shortcutEdit`, and every place that names a
  key (menus, tooltips, the system's shortcuts helper) reads the state's `keys`, never `defaultKeys`.
  - On Apple (`Episodes/EpisodePlayerKeys.swift`) the page takes the focus and reads `onKeyPress`; the Mac also listens
    to the window's key events (`WindowKeyMonitor`), which come before the menu and work after a click took the focus.
    `EpisodePlayerCommands` lists them in the Mac's and the iPad's menu bar, and so in the overlay of a held Command key,
    through `EpisodePlayerCommandTarget`, which the page on screen fills and empties. A menu item has its key only while
    the player can use it, and hands an arrow or Space back to a focused control: the menu comes before the focus, and
    even a disabled item would take the arrows from every text field of the app.
    On iOS, where Escape reaches no `onKeyPress`, `onEscapeKey` gives it to a hidden button.
  - On Android (`EpisodePlayerKeysBox`) the page holds the focus, taking it again when nothing inside it has it, and gives
    its keys to the system's shortcuts helper through `KeyboardShortcutsHelper` (`:core:provider:platform`), which
    `MainActivity.onProvideKeyboardShortcuts` reads. Escape isn't the system back there, so the box gives it to the
    full screen's panel, then to the full screen, and `WindowEscapeKeyEffect` closes every `SheetOrSidePanel` sheet.
  - While a key is being changed, the box that waits for it takes the focus and hears every key before the list and the
    sheet do (`onPreviewKeyEvent`, `onKeyPress`, and `WindowKeyMonitor` on the Mac), so Escape ends the change first. On
    the iPhone and the iPad Escape still arrives through the sheet's `onEscapeKey`.
- The pane beside a wide reader shows the chapter's study or the listening player, behind a segmented selector
  (`Shared/Reader/ReaderSidePanel.swift`). The reader's `ReadListeningViewModel` owns the choice
  (`ReadListeningUiState.sidePanel`, null until the remembered one is read: the pane then draws neither side), and
  the pane is a separate screen (the chapter study's), so the `ReaderPaneCoordinator` singleton links the two: the reader
  mirrors the state into it and sends `OnSidePanelSelect` for a tap on the selector, and reports whether a pane
  shows with `OnSidePanelAvailabilityChange`, when the reader first appears too, since each new ViewModel starts with
  none. The listening side is `ListeningPlayerView(embedded:)` over `createEmbeddedListeningPlayer()`, the player
  that never navigates; with nothing playing it offers to start the reader's chapter. On narrow windows nothing
  changes: listening opens the player's sheet.
  On Android the same pane is the chapter study's entry (`ReaderSidePaneContent`, `android/feature/chapter_study`),
  and the link is the root's `ReaderSidePaneState` (`LocalReaderSidePane`, `android/designsystem`), which the reader
  feeds from `ReaderSidePaneLinkEffect`. The study's module can't depend on the player's, so the listening side is a
  `ReaderListenPane` (`android/navigation`) that `android/feature/listening_player` lists in `META-INF/services`,
  like a `NativeEntryFactory`. While the pane shows the player, the reader drops its mini player.

- The reader's bar ends in the "More options" menu (`BarSymbol.more`): the annotations, the Bible versions, and
  vertical reading and the reading ruler as menu toggles, checked while on. Each sends
  `ReadUiEvent.OnMoreOptionSelect`, and the ViewModel navigates or flips the setting. A SwiftUI `Menu` doesn't say
  when it opens, so `OnMoreOptionsClick` is never sent. At an accessibility text size in a compact width, the study
  leaves the bar for the menu, and the version shows in the menu's Bible versions entry. On a phone held upright the
  reading appearance has no button in the bar: it is the menu's first entry (`ReaderMoreOption.APPEARANCE`), on
  Android (the phone layout in a window taller than wide), iOS (not wide, compact width and regular height) and the
  web (`readerUprightPhoneQuery`); a tablet window as narrow as a phone (an iPad's Slide Over, a narrow split screen)
  counts as one. On its side, on a tablet, the Mac and a wide web window the button stays in the bar
  and the menu leaves the entry out.

- The reading ruler (`ReadingRulerOverlay`) has two layouts. On an iPhone held upright the band dims the bottom bar
  too and carries its tinted grip and close button. Laid out wide (`model.isWide`) only the text dims: the band
  spans the reading pane under the listening overlay, its grip is neutral glass at the pane's outer edge (none on
  the Mac, where the band follows the pointer over the text, as it does on an iPad with a pointer or a Pencil
  hovering), and `ReadingRulerBar` floats at the bottom of the pane
  with the band's height (`ReadUiEvent.OnRulerLinesStep`) and the close button, lifted over the listening chip and
  the day's banner. On the Mac the arrows move the band a line and Escape turns the ruler off
  (`ReadingRulerKeys`), while the keys go to the reader and not to a control or a field. On an iPhone Duo held open upright the band never rests on the fold, and standing half
  open it stays above it (`ReaderFold`, from `onHingeChange` on iOS 27.1 and later).

What the SwiftUI root doesn't do yet that the shared Compose root (`RootAppNavDisplay`, now removed) did:

- The profile tab shows the system symbol, not the user's photo or initials (`MainNavigationIcon.Profile`).
- Going back to the first tab with the forward history `NavTabState` keeps, and the pointer's back and forward
  buttons.

A route the SwiftUI root can't draw shows a page the user can close (`UnsupportedRouteView`).

### Making a screen reachable from React

Members of a Kotlin class that isn't `@JsExport`ed get mangled names in the JS output, and the feature modules don't
export their types from `commonMain` (they couldn't while they also built for Kotlin/Wasm, which only exports
functions, and it keeps the exports in one place). So React doesn't reach the ViewModel
itself, as Swift does, but a presenter in `:webBridge` (package `com.quare.bibleplanner.bridge`, files marked
`@file:JsExport`), like Blitz Split's. The module depends on `:shared` for the Koin graph and the app's start,
and builds no Apple app, so a change to a presenter asks for no Mac:

1. The ViewModel is ready for Swift (above): `public` with an `internal constructor`, and a `stateWatcher`.
2. The presenter (`MainPresenter`) builds the screen's `ViewModelHolder` from Koin, the JS analogue of
   `NativeViewModels.create<Screen>()`.
3. It maps the state to small exported classes of plain values (`JsMainTab`): strings, booleans, numbers, arrays
   and nullable values, with enums and routes as string keys. A sealed type, a `List`, a `Long` or a `Flow` never
   crosses into TypeScript.
4. `observe<Something>(onChange)` watches the `stateWatcher` (or `actionWatcher`) and returns a `JsWatch`, since
   `:core:presentation`'s `Watch` is a common `fun interface`. Each `UiEvent` the web sends becomes a method that
   calls `onEvent`, and `dispose()` clears the holder.

`startBiblePlanner(getAppCheckToken, recordError, devSignInSecret)` starts Koin with the web graph (`initializeKoinForWeb()` in `:shared`'s `webMain`) before any presenter is created, with the page's App Check token source (`web/src/bridge/appCheck.ts`, on the Firebase JS SDK) as the `AppCheckTokenProvider` and, where the page reports its errors, a `CallbackCrashReporter` over the page's recorder ([Crash reports on the web](#crash-reports-on-the-web)), and runs `InitializeAppContent` for the page's
lifetime, as the Compose root's `AppViewModel` does elsewhere (it fills the books table, among others). It also
maps the page's visibility (`visibilitychange`) to `AppForegroundStateHolder`, the web's analogue of the lifecycle
events `AppViewModel` receives, since sync subscribes to Realtime, and pulls the account's data, only in the
foreground.
A one-off `UiAction` the web acts on gets its own `observe<Action>(callback)` (`BooksPresenter.observeScrollToTop`),
which React watches with `useAction`; an action that carries a value hands it to the callback
(`DayPresenter.observeMessage`).

### Crash reports on the web

The web reports to the same Firebase Crashlytics as the phone apps, through
[Crashlytics for the web](https://firebase.google.com/docs/crashlytics/web/get-started), a preview that ships in the
Firebase JS SDK the page already loads for App Check (`web/src/bridge/firebaseApp.ts` is the one Firebase app both
use).

- `startCrashReporting` (`web/src/bridge/crashReporting.ts`) starts it in `main.tsx`, before the shared library, and
  only on the published site: not on the dev server, a production build served on `localhost` (`vite preview`, the
  captures) nor a seeded capture. The SDK has no switch for collection, so there it is never started.
- Once started, the SDK listens to the window's `error` and `unhandledrejection` events by itself. An uncaught
  coroutine exception of the shared library ends up there too: on JS, kotlinx.coroutines hands it to the page's
  `reportError`, which dispatches that event. So `configureUnhandledExceptionReporting()` does nothing on the web.
  An error thrown while the page's modules load, before `main.tsx` runs, is not reported.
- An error something catches never reaches those events. `reportCaughtError` sends the ones the page catches
  (`RootErrorBoundary`, a failed start in `main.tsx`), and the recorder handed to `startBiblePlanner` sends the shared
  library's: `CallbackCrashReporter` (`:core:provider:crashlytics`) gives `Logger.e(throwable)` non-fatals to it
  through `CrashReporterLogWriter`, as on the other platforms, and keeps the collection switch the SDK lacks.
- Every error is filed under the build's version, `<release>-<commit>` (`web/app-version.mjs`: the release of
  `version.xcconfig` and the short commit, since the site is also published between releases). Vite bakes it in as
  `__APP_VERSION__`, and the deploy uploads the source maps under the same version
  ([docs/ci.md](../ci.md#react-web-app)).
- The build writes source maps (`build.sourcemap`, hidden: the bundles don't name them), and `sharedLibrarySourceMaps` in `vite.config.ts` hands Vite the
  map of each module of the shared library, so a stack reaches the Kotlin file and line rather than the generated
  JavaScript.
- The SDK has no user id. It sends errors only: breadcrumbs and traces are a `features` option, which isn't passed.
  App Check starts later, on the first edge function call, and the SDK adds its token to its requests from then on.
- The page's API key is restricted to the APIs it calls, so Crashlytics needs Firebase Installations and Client
  Telemetry among them (Google Cloud console, APIs & Services > Credentials).

### The React web app

`web/` holds the React app: Vite, React and TypeScript (strict), Tailwind with the shadcn/ui tokens of the v2 design
system (shadcn's zinc with the brand primary, light and dark, each in standard, medium and high contrast), shadcn/ui
components in `src/components/ui`
(`components.json`, so `npx shadcn add` works), ESLint and Vitest. It depends on the library
`./gradlew :webBridge:jsBrowserProductionLibraryDistribution` builds in
`webBridge/build/dist/js/productionLibrary`, as the local package `bibleplanner-shared` (`file:`), with its TypeScript
definitions.
Two things in `vite.config.ts` let Vite bundle it: a plugin that points the Room worker URL
(`bibleplanner-sqlite-worker/worker.js`, a local npm package) at
`core/provider/room/web-worker/worker.js`, and an alias of Ktor's Node-only `ws` import to the browser's `WebSocket`.
The library's texts and bundled files are compiled into it, so it fetches nothing of its own.
The app installs `@js-joda/core` and `@sqlite.org/sqlite-wasm` itself, at the versions the library and the worker
use, since npm doesn't install the dependencies of a linked build folder. That holds while the folder is outside
`web/`, which is one reason the module stands beside `shared/`; the other is the library's source maps, whose paths
reach the Kotlin files from that depth.

The worker keeps the database in the `opfs-sahpool` VFS, whose files only one page can hold at a time, so one tab at a
time runs the app. Before it starts the shared library, `src/bridge/tabLock.ts` takes a Web Lock; a tab that finds it
held shows that Bible Planner is open in another tab, with a button that steals the lock (only the tab that last ran the
app waits for a held lock, so no other tab takes it when that one reloads). The tab that loses it reloads,
which ends its worker and everything that writes, and shows the same screen. There is no second database to fall back
to: the worker waits for the pool (a Web Lock, then a check that its files open) instead of installing over a held one,
which would delete the database. A page that keeps the
database without the tab's lock (a version from before it, a suspended tab) can't be told to let go, so after 5 seconds
the screen asks to close it. That also covers a sign-in, which leaves the page and comes back to a new one that may
start before the old one lets go. A page the browser keeps for back/forward ends its worker and releases the tab's
lock, and reloads if it is shown again. The tests are in `web/src/bridge/tabLock.test.ts` and
`web/src/bridge/sqliteWorker.test.ts`.

`src` is layered as the Gradle modules are (see [Dependency rules](module-structure.md#dependency-rules)). A folder
of `src/features` holds one screen or flow, and never imports another feature, nor `src/app`. What two features show
or read goes down, never sideways: a view to `src/components`, where a kit with its own model, format and test data
gets a folder (`account`, `listening`, `note-drawing`, `search`, `study`), and a function, a hook or a type without a
view to `src/lib`. Those two, `src/bridge`, `src/navigation` and `src/i18n` are the shared folders, and none of them
imports a feature or the app. Only the composition root, `src/app` and `main.tsx`, imports features, and it is where
one feature's screen goes inside another's: `App` hands `BookDetailsScreen` the series card of `features/episodes` as
its `episodes` slot, so the book's page never imports the episodes. The `local/layers` ESLint rule
(`web/eslint-rules/layers.js`, tested beside it) makes `npm run lint` fail on an import that breaks this. It resolves
the path, so the `@/` alias, a relative path, `export … from`, `import()` (a type's too) and a test's `vi.mock()` are
all the same to it, and a new feature or shared folder is covered without touching it: whatever is in `src` and isn't
a feature or the composition root is a shared folder, `src/test` included. Tests and test data are held to it too,
where Gradle lets a test depend on a feature: a kit's `testData.ts` moves down with it. There is no exception list:
wire the pair in `src/app` or move the shared piece down instead of disabling the rule on a line.

A screen holds its presenter with the hooks of `src/bridge/usePresenter.ts`:

```tsx
const presenter = usePresenter(() => new MainPresenter())
const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
```

`usePresenter` creates the presenter in an effect and disposes it on unmount, so StrictMode's second mount never
reuses a cleared ViewModel; `useWatch` mirrors a flow into React state (`null` until the first value) and cancels
its watch on unmount. The hooks are tested with a fake presenter; the Kotlin side is exercised by the app.

A book's illustrated cover (see [Book covers](data-sources.md#book-covers)) is drawn by `src/components/cover`. `LoadedCover`
takes a `bookId` and a `kind` (`BOOK`, `BOOK_HEADER` or `SERIES`) and fills the box its `className` sizes: it reads the
files through `CoverPresenter` once the box is within a window's height of the screen, lets go of them when it is
farther, and draws its `fallback` where there are none. `CoverDrawing` draws files already at hand. Both take the `share`
read, the `segment` to play, `canMove` (the person's switch, and a layout too dense to move) and `onFinaleEnd`:

- A new `share` rises or falls on the way, and a cover first drawn shows its share at once. To show it rise as it comes
  on screen, give the old share as `initialShare`.
- `segment="finale"` waits for the color to reach the top and the loop to end, plays the finale once, calls
  `onFinaleEnd` and repeats `finished`. Going back to `"finished"` and to `"finale"` again replays it.
- It never moves out of the window or under `prefers-reduced-motion`, where the finale counts as played at once.
- `isOneOfMany` is for a list, too much for a slow phone otherwise: 30 pictures a second, and none while the page scrolls.
- `isLoadedAtRest` (`LoadedCover`) is for a list with a picture under each cover: one that comes on screen is
  only read and drawn once the scroll ends.
- `CoverPlayer` moves both copies from one clock and makes only the ones that show, so a book not started has no
  colored copy and a finished one no grey copy. `lottie-web` loads with the first cover, in a file of its own.
- `isHeld` keeps the frame of a cover shrunk to a thumbnail: its color still follows the share, and a finale waits.
- `onFail` is for a page laid out differently without its cover. Such a page reads the files itself (`useCoverFiles`:
  undefined until the device was looked at, null while there is none) and draws `CoverDrawing`.

A series' cover (`EpisodeSeriesCover`, in `features/episodes`) goes over the picture its tile already has
(`EpisodeSeriesTile`), the same drawing as its first frame, so there is no `fallback`: the picture shows until the animation
can be drawn and whenever it can't. It asks for neither the files nor the player where nothing moves. The screens hand it to
their contents as `renderCover`, which these call only while `areCoverAnimationsEnabled`.

The top of a book's page (`features/book-details`) is its wide cover, from edge to edge in a page under 600 pixels and a card
beside the name from there. The width that counts is the page's own (a container query), since beside the books it is a panel.
Open, the cover just scrolls with the page, which cuts it from above. `useCoverFold` only folds it into
the bar's thumbnail and back, writing on the elements marked with `data-cover-part`, and works the same in the window and in the
panel, since it measures the sticky bar against the page. The cover's layer sticks too, once nothing of it is left under the
bar, so the thumbnail doesn't tremble. `useShownCover` decides whether the page has a cover: it waits with its skeleton for the device to
be looked at, and files that arrive after the page was drawn without them wait for it to be at its top.

A book's finale plays in that cover (`useFinaleAtTop` takes the page back to its top first, and the folded cover holds the
finale until it unfolds) or in `features/book-finale`, the dialog of the `"book_finale"` route. Both take `segmentOf` for
what the cover plays and `ReplayFinaleButton` for the click that plays it again, which isn't there before the finale was
seen: nothing on the screen, nor for a screen reader, may tell that there is one. `handleFinaleEnd` means "seen", so it is
sent only from `onFinaleEnd`, which a cover without files never calls. One that can't be drawn sends `handleCoverFail`, or
closing it would count as seen. The line under the cover is `CoverPassages`, with
links on the page and plain text in the dialog.

User-facing strings live in `src/i18n/messages.ts`, typed so every locale (en, pt-BR, es) has each one, with the
translations the other UIs already use. `useMessages()` reads them; the locale is the app language setting, and until
it loads the first of the browser's languages the app has, and sets `<html lang>`. The theme and language sheets only
store the user's choice, as on the other platforms, where the app root applies it: on the web `AppPreferencesProvider`
watches `AppPreferencesPresenter` (the theme, the contrast and the app language's locale tag), gives the screens their
locale, and sets `<html data-theme>` (the light or dark scheme, the system's for the system theme) and
`<html data-contrast>`, which pick the tokens in `index.css`; an inline script in `index.html` paints the first frame
in the system's scheme. That script also gives the `theme-color` metas the scheme's color, as `applyAppearance` does
later, and the file draws the splash (logo and bar) that `AppSplash` repeats until the back stack arrives. The page
can't read `index.css` before it loads, so a change of `--background` or `--primary` also goes to `index.html` (metas,
script, splash style), to `themeColors` in `appearance.ts` and to `public/manifest.webmanifest`, which makes the site
installable (no service worker). Book names, titles and synopses are bundled strings of the shared code: `useLoaded` reads them
once per locale, passing the locale to the loader (`loadBookNames`, `loadBookTitles`, `loadBookSynopsis`), which
reads that language, so a new language reads them again and a read can't land in another one. Every other bundled
string reads `readAppLanguage()`, which on the web is the language `AppPreferencesPresenter` applied (the web's
`ApplyLocale`) before React hears of it, and until then the browser's, resolved as `resolveLocale` resolves it.
`RootErrorBoundary` shows a translated error with a retry instead of
a blank page when a presenter throws (Koin failing to build its ViewModel, say).

The app draws the shared back stack (`src/navigation`). `NavigationPresenter` is the web's host of `AppBackStack`, the
JS analogue of `AndroidRootNavDisplay`: it has the stack follow the `Navigator`'s commands (one per page, so `App` keeps
exactly one), tracks the destination on top, and reports the entries as `JsRoute`s: an `id` (a number each route keeps
while it is on the stack, since a plain `object` route has no readable `toString()` on JS), a `kind` (`"main"`, `"day"`,
`"delete_notes"`, `"theme"`, `"app_language"`, `"contact_support"`, `"read"`, `"release_notes"`, `"bible_version"`,
`"edit_plan_start_date"`, `"study_suggestion"`, `"connect_watch"`, `"reader_appearance"`, `"annotations"`, `"chapter_study"`,
`"day_study"`, `"book_details"`, `"episode_series"`, `"episode_player"`, `"day_reading_complete"`, `"pending_bible_updates"`, `"delete_version"`, `"donation"`,
`"pix_qr"`, `"mobile_app"`, `"verse_selection"`, `"verse_note"`, `"delete_highlight_color"`, `"add_notes_free_warning"`, `"chat"`,
`"login"`, `"login_warning"`, `"login_sync_nudge"`, `"payment_failed"`, `"paywall"`, `"paywall_teaser"`, `"congrats"`,
`"subscription_details"`, `"account_details"`, `"rename_device"`, `"edit_profile"`, `"edit_name"`,
`"edit_photo_source"`, `"expanded_photo"`, `"crop_photo"`, `"logout"`, `"delete_account"`, `"delete_all_progress"`,
`"share_verse"`, `"share_verse_image"`, `"listening_player"`, `"book_finale"`, or `"unsupported"` for a route the web doesn't draw yet) and the route's
arguments in the field named after its kind (`JsDayRoute`), which the screen's presenter takes back
(`new DayPresenter(route.day)`), so TypeScript never builds a route itself. The presenters' ViewModels push and pop
through the `Navigator` exactly as on the other
platforms; the web never reports a wide layout, so the study opens as a screen of its own, as on a phone.
`NavigationHost` keeps every entry mounted, as each keeps its ViewModel elsewhere, shows the top screen with the dialog
routes above it (`delete_notes`, an alert dialog, and the routes the other UIs draw as sheets, a `SheetDialog` whose
X only sends the dismiss event), and gives a screen that comes back on top its scroll position and
focus. Radix portals dialogs and menus out of the hidden entry, so each entry tells its screen whether it is on top
(`useIsTopScreen`), and a screen's own overlays close while it is covered (`useScreenOverlay` for a menu; the day's date
editor dismisses its picker). A route the web doesn't draw yet shows `UnsupportedRouteScreen`, "not available on the web
yet" with a back button. `HistorySync` keeps the browser history in step: every entry the app pushes adds a history
entry that carries its depth, an app pop goes back in history, and the browser's back and forward buttons pop or re-push
the stack (`NavigationPresenter.navigateBack()` and `navigateForward()` return the new size, so a forward the stack
can't follow is undone). The URL never changes, so a reload starts from the main screen.

One address does mean something: an episode's share link, `https://web.bibleplanner.app/e/<book>/<number>` with an
optional `?t=<seconds>` and `?lang=<pt-BR|en|es>` (the public `www.bibleplanner.app/e/...` link, which the landing
page sends here). Cloudflare Pages answers `/e/*` with the app's page (`web/public/_redirects`, a rewrite), and the
build's asset URLs are absolute, so they load from that depth. `main.tsx` reads the address before the shared library
starts (`takeAddressLink` in `src/features/episode-link/link.ts`): it validates the book (the media pipeline's
lowercase slug), the number (no zero padding) and the optional start and language, keeps the result in the tab's
`sessionStorage` for half an hour (where the browser blocks it, the link still opens, it just doesn't outlive the page) and puts the address back to `/`, so the history and later reloads start from the root, and a web sign-in, whose redirect comes back to the root, finds
the link still pending. `App` draws the link over the main screen with the Episodes tab selected (`episode_link` in `tabsByKind`) while the
stack holds only the main screen; the screens of the back stack stay mounted under it, and the link stays mounted under
what is pushed over it. `EpisodeLinkPresenter` (the shared `EpisodeLinkViewModel`) finds the book by the pipeline's
slug (`FindEpisodeBookId`) and the episode in its series, then starts it itself, at the link's point and in its audio
(`EpisodePlaybackStarter.startAt`; one already loaded to go on only moves to that point), and opens its player, which
finds it playing. Otherwise it holds the locked state (a Pro episode for a free or signed-out person: "Conhecer o Pro"
opens the paywall through the same access gate as a tap, "Ouvir a introdução" plays the free introduction) or the
unavailable one (no such book or episode, or not published: "Ver episódios" leaves for the Episodes tab). A series
that couldn't load (offline) shows the Episodes tab's own failure with its retry instead, so an outage never reads as a
missing episode; only a Pro episode waits for the subscription to be known. The paywall
it opens covers it, so closing the paywall comes back to the link, and buying Pro there opens the episode. Once the
player is on the stack the link is done; going back from the player lands on the Episodes tab, since the frame keeps
the tab the player belonged to. Picking any tab while the link shows, or over the paywall it opened, leaves the link
for that tab (the frame draws it as a screen of its own, `episode_link`). An episode the link names that is already
loaded in the player isn't started again: it moves to the link's point. On a phone-width screen (under 768px) a person
who arrived through a link sees "Continue no app" with "Abrir", which goes to the public link (`ContinueInAppBanner`),
over the link and over the player it opened, until that player leaves the back stack (`useEpisodeLink`); not over a
link that can't open.

From 768px wide and 480px tall a day is a dialog over the screen below it instead of a screen (`isDialogRoute` in `stackLayout.ts`, see
[Wide dialogs](navigation.md#wide-dialogs)): the host draws it where it draws the screen and tells it to be a dialog,
so a resized window keeps its presenter.

The app's frame shows the main screen's tabs as Blitz Split's home does (`src/app/MainNavigation.tsx`): from 768 pixels
wide an icon rail on the left, which widens into a sidebar with the app's name from 1024, and on a phone a bottom
navigation (the snackbar stands on it through `--bottom-bar-height` and centers beside the rail through `--rail-width`,
which `useElementSizeVariable` sets), with the screen that shows beside them, from the tablet up in a panel on the
sidebar surface. The sidebar ends with the callout to get the phone app (`src/features/mobile-app/MobileAppCallout`,
while `MainPresenter.observeMobileAppCalloutVisible` says it shows), which the icon rail is too narrow for.
`AppFrame` draws it once, around `NavigationHost`, and keeps the tabs (`MainPresenter`) and the
selected one (`MainTabsContext`, which the main screen reads), so the frame stays in place while a screen of the reading
flow opens inside it: the main screen, a day, the reader, the day and chapter studies, the chat, the paywall, the
annotations and the release notes are framed (the reader without the phone's tabs, since it has a bar of its own there,
and the chat too, whose composer needs the height), with the tab they came from still marked (picking it, or another
tab, pops the back stack to the main screen first; a screen the browser's Forward brings back takes its tab with it,
`tabOwning`). The other screens still fill the page: the navigations hide and the elements around the screens stay, so
no screen is mounted again. A framed screen says where it is with a breadcrumb instead of a back button
(`ScreenBreadcrumb` in a `FrameHeader`): each screen names itself by its entry's id (`useScreenLabel`), and the one on
top lists the named
entries under it on the back stack (`useScreenParents`), each a way back to it; a phone keeps the last two names, and a
screen opened from one that has no name there gets a back button before them. A screen leaves its own back event with
its name, and going back one screen, from the breadcrumb or from a tab, sends it (`goBackTo`), so the ViewModel hears it
as it did from the back button. A screen whose ViewModel must hear every way out the app draws (the paywall, whose
dismissal is tracked) asks for its back on any leave: going further back sends it too, and the app pops the rest once
the ViewModel's own pop lands. The navigation names the tab on the desktop and on the phone, so only the tablet, whose
rail draws the icons alone, shows the tab's title over it; the others keep the heading for screen readers.
The Plans tab
(`src/features/reading-plan`, over `ReadingPlanPresenter`) and the Books tab (`src/features/books`, over
`BooksPresenter`) and the Profile tab (`src/features/profile`, over `ProfilePresenter`) switch with plain state, which
unmounts the hidden tab (so its presenter is disposed). The Plans tab's hero leads to the reading as on the other UIs:
its filled button, named after where the reader is in the plan (Start reading, Read now, Read ahead, Continue reading,
or Resume reading when behind), opens the reader on the day's first unread chapter (`OnResumeReadingClick`), while the
day's row opens the day; marking the day read is the outlined button beside it.
A day of the plan opens the Day screen (`src/features/day`, over `DayPresenter`), and a book its
details route (`src/features/book-details`, over `BookDetailsPresenter`), which is a panel route: `NavigationHost`
hands it to the main screen right below it (`ScreenControls.panel`) instead of drawing it in the main screen's place,
so the main screen stays the one that shows and draws the book inside its frame, beside the books on the desktop (1024+)
and in the tab's place on a tablet or a phone. Picking another book beside the open one pops it first, so the back
stack holds one book, and `usePanelPlace` keeps the page's scroll position and the keyboard focus across the two
layouts. The Episodes tab (`src/features/episodes`, over `EpisodesPresenter`) shows where `MainPresenter` lists it,
between Books and Profile.
It draws the series as Books draws the books: a search, the episode to play first, the books' series by group with how
much was heard, and a row to try again the series that failed beside the others. `EpisodeSuggestionSelector` picks that
first episode among every series, never one the person can't play while there is one they can: the Pro episode the
series heard last goes on with is listed under it instead. A series (`EpisodeSeriesPresenter`)
is a panel route too, owned by the Episodes tab as a book is by Books (`tabOfKind`, so the main screen draws a panel
only while its tab is the selected one, and `ScreenControls.isPanel` tells it so): beside the list on the desktop with a
close button, in the tab's place below. Its ViewModel closes the open series before opening another. The series card
of a book's page (`BookEpisodesSectionPresenter`) opens the series over the book, where it is a framed screen of its
own with the breadcrumb back to it. A locked episode opens the paywall, signed out too, and an
episode that fails to play says so in the root snackbar.

An episode opens its watch page (`src/features/episodes/EpisodePlayerScreen.tsx`, over `EpisodePlayerPresenter`, board
`F9WebWatch`): the `episode_player` route, a framed screen under its breadcrumb (the tab, the book, the episode), owned
by the Episodes tab (`tabOfKind`) or by Books when it was opened over a book. The presenter maps the state to plain
values (times in seconds, enums as lower case keys, languages as locale tags) and takes keys back for the sheets, the
language and the sleep timer, ignoring one it doesn't know. The 16:9 stage carries its controls: the pointer or a tap
shows them, and they hide 3 seconds after the last move while the episode plays. From 768 pixels wide they are a video
site's bar (`StageBar`) under the position: the previous episode, play or pause, the next one, the volume and the time
on the left; the autoplay switch, subtitles, the gear, the theater mode and the full screen on the right; the way to the
mini player stays at the top. There the mouse's click plays or pauses, and a double click in the middle of the stage
goes full screen. A phone, upright or on its side, keeps large buttons in the middle and a tap that shows or hides them
(`TouchStageControls`). The autoplay switch says "Autoplay is on" or "Autoplay is off" over the picture for a moment, and
the choice is kept on the device. A double click on either side skips 10 seconds, with "-10" or "+10" on that side, and a
right click opens the stage's menu (shadcn/ui's `ContextMenu`): the player's commands with their keys and the episode's
(mark as completed, open its first chapter in the reader).

The volume is the web's alone, since a phone or a computer app has the device's. `episodeVolume.ts` keeps it in
`localStorage` and `RootEpisodeMiniPlayer` hands it to the shared player (`setEpisodeVolume`), which applies it to the
episodes only: a chapter has no volume control of its own, so an episode left muted must not silence it. Safari on the
iPhone and the iPad doesn't let a page set its volume, so there only the mute button shows. A phone's layout has no volume,
only "Unmute" while the episode is muted, but a computer's window as narrow as a phone keeps it: the pointer tells them
apart. The mini player shows "Unmute" too while its episode is muted.

The theater mode (`isTheaterModeEnabled`, kept on the device by the shared player) exists only where the page has two
columns: the stage takes the page's whole width, no taller than the window, with the details and the card under it. The
page stays one tree with and without it, so the stage, which is the full screen's element, is never remounted.

Leaving the tab while a video plays on the watch page keeps it in a small window over the other apps
(`useEpisodePictureInPicture`, `EpisodePictureInPictureStage`), as Android and iOS do. The page registers the media
session's `enterpictureinpicture` action only while a video plays with no screen over the player, and the browser calls
it once the tab hides; the page then opens a Document Picture-in-Picture window and draws the stage there through a
portal: the scenes, the subtitle, the position, skip 10 seconds, play or pause and the next episode when it isn't
locked. The player's keys work in it too (`usePlayerShortcuts`, listening to that window), but the ones that act on the
tab behind (`pictureInPictureShortcuts`). Meanwhile the hidden
page stays as last drawn (`WhileSeen`), so only the window follows every tick. The browser decides the rest:

- Only Chromium's desktop browsers have it, and only over `https`, so `http://localhost` never opens it. Elsewhere
  nothing changes: the episode plays on in the hidden tab.
- It asks the person for the permission in the window, and with the site's setting left at "ask" it opens the window
  only on a site the person already uses often (its media engagement). Allowing it in the site's settings skips that.
- It closes the window when the person comes back to the tab.

Closing the window doesn't pause the episode, unlike on Android and iOS: the page can't tell it from a refused
permission.

The position is the shared `SeekSlider`, which the chapter listening player uses too (a drag keeps its value and seeks
once it is let go). The stage goes full screen through the browser's Fullscreen API where it allows it, and its text
scales with it, a size container. Each scene's picture is keyed by its `imageCacheKey` (the URL without its short-lived
grant), so a renewed grant keeps the picture it shows, and one that failed, or a remembered URL that no longer loads,
tries the scene's current URL. "Audio only" shows the episode's cover in place of the scenes; loading, a failure, the
end with the next episode's countdown and a Pro next episode cover the stage with today's texts. Under it the title in
the serif face, the book, episode and length, and the actions as outline buttons: Transcript (its icon alone on a phone)
and Mark as completed. From 1024 pixels wide a card beside the stage holds the Episodes | Transcript tabs, whose choice
is the player's `isTranscriptOpen`; narrower, one column, the series under the details (with how many are completed) and
the transcript as a panel over it, and on a phone the stage runs edge to edge and stays at the top while the page
scrolls. A series row plays its episode in place, or opens the paywall when it is Pro; the transcript follows the spoken
line, and a click on a line seeks. The keys are the shared
shortcuts (`usePlayerShortcuts`, over `playerShortcuts.ts`), except where a control uses the key, a field is being typed
in or a sheet is open; the Up and Down arrows change the volume after a click on the video and in full screen, and scroll
the page anywhere else. `?` and the video's menu open their list (`EpisodeShortcutsDialog`), drawn inside the stage in
full screen, where a click on a key changes it: `useNewShortcutKey` hears the next key before the dialog does. The
buttons and the video's menu show the chosen keys through `PlayerShortcutsContext`. The gear opens the settings (speed, subtitles, who is
speaking, audio language, sleep timer, audio only, and the keyboard shortcuts but on a phone) in a panel over the picture, above the end of the bar
(`EpisodeStagePanel`), or as shadcn/ui's `Drawer` on a phone; a choice there replaces them with its own sheet, and the
panel's back arrow returns to them. The panel is drawn inside the stage rather than in a portal, so it also shows in the
full screen, and always in the dark theme's colors, as the stage is. The sheets belong to the player's state, so Escape,
the gear, a swipe down and a click outside send the dismiss event.

The Day screen is drawn as the v2 design: its title under its week, with asking the AI and marking the day as outlined
buttons, and cards for the passages (a checkbox, then a row ending in a chevron that opens the passage), the daily study, whose button is
the screen's only filled one, the planned and completed dates, and the notes. The desktop reads the passages and the
notes in a wide column with the study and the dates beside them; a tablet and a phone lead with the study in one
column, and the cards are placed in each layout's order rather than reordered with CSS. The study's card has the
ViewModel the other UIs give it (`DayStudyViewModel`), which `DayPresenter` holds beside the day's and starts with the
day's passages once the day loads, as `DayStudySection` does: the card shows the free quota, Pro or generated badge
beside the title and what generating costs, and its click is the ViewModel's to decide (it starts the study and opens
its screen, opens the one that exists, unlocks or subscribes once the free analyses run out, or asks to log in). The
presenter turns the card's navigation actions into the day's own events, and its notices (offline, others still
generating) show in the day's snackbar. Its notes field
keeps what the user types and skips the state's echoes of it (`useEchoedText`), the completed date is one form with the
browser's date and time inputs that sends the ViewModel's two steps together, and the daily study, the chat and the
reader open through the back stack. The Profile tab follows the SwiftUI one: every row sends its `UiEvent`, so the
theme, app language and contact support sheets (`src/features/preferences`, `src/features/contact-support`) open
through the back stack, as do login, the paywall, the subscription details and the account routes (below), and the
routes the web doesn't draw yet show the placeholder. Its rows are neutral lists in a column of at most 672 pixels (an
icon with no tile, a crown on the Pro row, no gold), the rows that delete included: red is kept for the confirm buttons
of the dialogs that destroy something (deleting the account or the progress, signing out with changes not synced yet),
so the log out button is a plain outlined one, and the icons of those dialogs and the account sheet's log out row are
neutral too. The rows the shared state shows or hides per platform (the privacy options, dynamic colors in the theme
sheet, the check for updates, which the state hides on the web because it is always the latest version) follow it on
JS, and links the ViewModels hand over open in a new tab (`openExternalLink`), a `mailto:` one in the email app. A passage opens
the reader (`src/features/read`, over `ReadPresenter`), drawn as the v2 design inside the frame: the chapter's text in a
column of at most 640 pixels, one verse per line, at the appearance settings' size and font (loaded from the shared
Compose resources' font folder), with its highlights and note icons, and muted verse numbers, so the text carries no
accent of its own. What acts on the chapter is drawn twice, each hidden where the
other shows: a row over the text from the tablet up, which stays under the breadcrumb as the text scrolls, and a bar at
the phone's bottom. Both hold the read button, the reader's only filled one until the chapter is read, the study, tonal
(a tint of the primary given over the secondary variant, since shadcn/ui's components stay as they come), the Bible
version and the appearance (on a phone held upright, the first entry of the menu instead). The header ends with the
More options menu (shadcn/ui's `DropdownMenu`), which sends `ReadUiEvent.OnMoreOptionsClick` as it opens and
`OnMoreOptionSelect` with the entry picked: Reading appearance (on a phone held upright only), Annotations, Manage
Bible Versions, and Vertical reading and Reading ruler, checked while on. The text ends
with the AI study card, on a tinted surface, with what the study costs beside its title (`JsReadState.studyBadges`:
the free analyses left, Pro or generated, known for the chapter in view and the two on each side, so each card of
vertical reading keeps its own), and the chapters before and after, each named. On a phone the header and the bar
slide away as the page scrolls down (`useBarsOnScroll`), and in paged reading the bar comes back by itself, without the
header, once the last verse ends on the screen, so "Mark as Read" is there where the chapter is finished; scrolling up
from the end keeps it. Android's narrow reader does the same (`BottomBarScrollConnection`), so only its vertical
reading and its wide layouts repeat the read pill after the text. Both measure the text's end against the screen without
the bar (`distanceBelowWindow` on the web, `ChapterTextEnd` on Android), so the bar's own return can't hide it again. Vertical
reading asks for the chapters before and after as the page reaches its ends and keeps the text in place when one is
added above; each chapter then ends with its own read button, so the row and the bar leave theirs out, and the
chapters around aren't linked.
A click, Enter or Space on a verse selects it (a click that ends selecting text doesn't), with the dotted
underline the apps draw. `ReadPresenter` keeps each chapter's mapped object while the chapter is unchanged (by its
`ChapterRef`), a changed chapter's unchanged verses and the settings likewise, so the memoized `ChapterSection` and
verse rows skip a state change that leaves them alone. The reader leaves out the focused verse aid and the day
completion banner, whose content comes from the banner's own ViewModel.
Listening follows the v2 design over the same shared ViewModels as the other UIs. `ReadScreen` holds
`ReadListeningPresenter` (over `ReadListeningViewModel`) beside `ReadPresenter`: "Listen" leads the row of actions and
the phone's bar while the Remote Config switch offers it for the selected version and the text has loaded, and the
gate behind it opens the login warning or the paywall teaser as on the other platforms. While a chapter plays, its
verse is tinted and the word being read marked (the chapter title's book and number too), the word only while the
reader shows the narrated version, whose offsets it follows. The text follows the verse until the person scrolls it out
of view, which shows a chip back to it (`useListeningFollow`), and a chapter heard to its end offers "Mark as Read". The
reader's sticky bottom holds the mini player (`ListeningMiniPlayer`, a bar with the progress as a line on its top,
as the episodes' design draws it) over the phone's bar, and measures itself as `--reader-bar-height`, which the snackbar
and, wider, the reading ruler stay above. Outside the reader, `useRootListeningMiniPlayer` (over
`ListeningMiniPlayerViewModel`) floats the same bar over every screen, on the phone's bottom navigation and beside the
rail, sets `--mini-player-height` for the snackbar and a spacer at the page's end, and steps aside while a reader on
top draws its own: each reader tells its ViewModel whether it is on top. A tap on either opens the player sheet, the
`listening_player` dialog route (`ListeningPlayerDialog`, over `ChapterListeningPlayerViewModel`): the verse being
read, the position slider (which seeks once let go), the chapter and verse controls, the speed and the sleep timer as
segmented switches, and auto-next and the word highlight as the switch cards the appearance sheet uses
(`SwitchCard`). The sleep timer's end shows in the root snackbar, from the reader on top or else the root's mini player.
Listening plays in the browser through `:core:chapter_listening`'s `jsMain`: `BrowserChapterAudioPlayer` plays each
chapter in an `<audio>` element, `BrowserChapterAudioCacheDataSource` keeps the downloaded chapters as blobs in the
page's memory (60 MB at most, least recently played dropped first, gone on reload) behind the object URLs the
element plays, since a page has no file system for the disk cache of the other platforms, and
`BrowserListeningMediaSession` hands the chapter and its buttons to the Media Session API, so the browser's and the
system's media controls and the media keys work (the position shows there but can't be dragged, since it counts the
verses at the chosen speed). A play the browser refuses until the page is used, or a pause it makes itself (a call on
a phone), pauses the session.
The reading ruler (`ReadingRuler`) is drawn fixed over the viewport. Under 768 pixels it covers the whole screen,
bars included, and carries a handle and a close button on its band; its height is set in the appearance sheet. From
768 it lights the reading pane alone, under the row of actions, which stays lit with the header; the band follows a
mouse over the text, a bar at the bottom of the pane steps its height (`ReadUiEvent.OnRulerLinesStep`) and turns it
off, the arrows move it a line and Escape turns it off while the reader is the top screen. A tablet keeps a handle at
the pane's edge (and the text a wider margin up to 1024); a desktop with a mouse has none. The handle is a vertical
slider that the arrows move too. The dimmed parts take no clicks, so a verse under them can still be selected.
The Profile tab's annotations row opens the annotations route (`src/features/annotations`, over
`AnnotationsPresenter`), a screen inside the frame with no accent of its own (neutral filters, no filled button), so the
highlights' colors are the only strong ones: the search field stays visible as in the other UIs' wide layout, so the web
never sends the search's open and close events; the book, period and item menus report opening and dismissal like
Android's dropdowns, but not the close that follows a pick (`useReportedMenu`); the custom range is one form with two
browser date inputs; and a passage opens the reader at its verses through the back stack, and its share sheet (below),
note editor and free notes warning as dialog routes. The day's ask the AI button (and the chapter and day studies, once
drawn) open the AI chat (`src/features/chat`, over `ChatPresenter`), which sends the same `ChatUiEvent`s as Compose, so
sending, retrying, the suggestions, the paywall from the locked composer and the login warning for a signed-out send go
through
`ChatViewModel` (the routes the web doesn't draw yet show the placeholder), and going back from it pops the stack like
the Compose entry's back button. It is drawn inside the frame too, filling what the frame leaves of the window rather
than growing the page (the window's height less the breadcrumb's bar and `--frame-inset`, which the frame sets to what
its panel takes around a screen), so the thread scrolls between the heading and the composer, follows its end while an answer streams until
the user scrolls it (a wheel, a touch, a key or the scroll bar), takes hold again at the end, and scrolls on
`ChatUiAction.ScrollToBottom` only while it follows, as Android's `ChatScrollEffect` does (`useFollowEnd`). The rate
limit's countdown is the ViewModel's `cooldownSeconds`. From 840 pixels wide the history is a column beside the thread
and the heading offers a new conversation and the context; narrower, the heading also offers the history, a sheet from
the end edge. The send button, or the subscribe button that takes its place once the free questions run out, is the
chat's only filled one: the user's bubble is a tint of the primary, and the context pill, the suggestions and the
failure card's retry are neutral. The thread and the composer share a column of at most 680 pixels. Rename and delete
open under a conversation's options button, as in Compose. The composer and the rename field keep what the user types
over the ViewModel's echoes (`useEchoedText`, which the day's notes use too). The other screens come feature by
feature.
A screen's components take the presenter's values through local interfaces (`model.ts`) and its `handle...` methods
through an events interface, so their tests pass plain objects and a fake. Book names
come from the shared code's bundled strings through `loadBookNames()` and `useBookNames`, and book group and testament
titles through `loadBookTitles()` and `useBookTitles`, read once per page and never copied into `messages.ts`. See
[getting started](../getting-started.md#build-and-run-the-react-web-app) to run it and [CI](../ci.md#react-web-app)
for its checks.

The preference routes are drawn too, and the Profile tab's rows open them (the Bible version, plan start date, study
suggestion and release notes rows), as do the reader's header buttons (its appearance and Bible version). The release
notes (`src/features/release-notes`, over `ReleaseNotesPresenter`) are a screen inside the frame whose GitHub links open
in a new tab, with neutral tags (the latest on the secondary surface, the upcoming outlined). The routes the other UIs
show as a sheet are dialog routes in `NavigationHost`, each in a `SheetDialog` (the title and an X over the content,
kept in view while it scrolls) whose X only sends the
ViewModel's dismiss event (see [Closing a sheet or a dialog](#closing-a-sheet-or-a-dialog)): the study suggestion (`src/features/study-suggestion`), with its
snackbar inside the dialog and the theme sheet's sync switch (`SyncToggle`), and the reader's appearance
(`src/features/reader-appearance`), with the reading ruler and its band's height (no focused verse, which no reader
draws yet). The Bible versions (`src/features/bible-version`), whose downloads run in the page through the web graph's
`InProcessBibleVersionDownloader`, are a screen inside the frame on a phone and a dialog from 768px (see
[Wide dialogs](navigation.md#wide-dialogs)), with the search field and the filter menu over the list. The plan start
date (`src/features/edit-plan-start-date`) is a dialog with the browser's date input, closed like
the sheets while a screen pushed over it covers it (`useIsTopScreen`). Each sheet sends its first dismissal only
(`useOnce`), since a second would pop the entry below.

The reader's verse actions are dialog routes too. The verse selection panel (`src/features/verse-selection`, over
`VerseSelectionPresenter`) shows without covering the reader, which keeps taking the clicks that grow the selection, as
the other UIs' non-modal panel does. From 80rem it stands beside the text and sets `--side-overlay-width`, which the
reader gives up at its right; below that it is a card over the page's bottom, and a drawer there on a phone, and sets
`--bottom-overlay-height`, which the reader pads its end with and the snackbar stands on (`useElementSizeVariable`, both).
It hides while a screen pushed over the reader covers it, and closes from its button or Escape, which it listens for on the whole page since
clicking a verse leaves the focus on the verse. The forward history leaves it out, like the custom color removal
(`BackStackController`): both act on state that leaves with them. Its presenter's `dispose()` clears the selection,
so it is kept through StrictMode's remount (`usePresenter` with `isLasting`). A custom color applies on a click and asks for its
removal from its context menu (a right click, a long press on touch, the menu key) or the Delete key, in place of the
other UIs' long press; the picker mixes the color with two range inputs or from a typed hex or RGB code
(`OnCustomColorCodeChange`): the field keeps what is typed and the sliders follow the ViewModel, and the other way
round after a drag. Copying starts the clipboard write in the click (`beginCopy`), as Safari
requires, finishes it with the text the ViewModel sends, and says so in the app's snackbar (`RootSnackbar`, the web's take on the root snackbar) once the browser's copy
succeeds; sharing opens the share sheet. The verse note
(`src/features/verse-note`) is a dialog with the passage, its text and a textarea that keeps what the user types
(`useEchoedText`), and asks before deleting a stored note; the custom color removal (`src/features/delete-highlight-color`)
is an alert dialog with its two answers (`AlertDialogRoute`), its notice going to the app's snackbar since its dialog
pops right after, and the free notes warning (`src/features/add-notes-free-warning`) a `RouteAlertDialog` like the
day's notes removal.

The book details screen follows the SwiftUI one: its synopsis comes from the shared code's bundled strings through
`loadBookSynopsis()`, and its name and group title through `loadBookNames()` and `loadBookTitles()`.
Unlike it, the web draws the shared "Mark all as unread" question: the button sends `OnToggleAllChapters`, the alert
shows while `isConfirmingUnmarkAll`, and its answer is `OnUnmarkAllConfirm` or `OnUnmarkAllDismiss`.
The day reading complete sheet (`src/features/day-reading-complete`), the pending Bible updates prompt, the delete Bible
version confirmation (`src/features/delete-version`), the donation sheet and its PIX QR code (`src/features/donation`)
are dialog routes. The day reading complete's reading label is written from the state's passages and the book names,
as the Plans tab writes a day's: the study button waits for the names, and when their read fails the label falls
back to each book's id ("GEN 1-3"), as on iOS, so the button stays usable; its offline notice shows in the sheet, and its "won't show again" one in the app's
snackbar (`RootSnackbar`, the web's `AppSnackbarController`), since the sheet closes with it.
`NavigationPresenter` opens the pending Bible updates prompt when `ShouldShowBibleUpdatePromptUseCase` says so, as
`PendingBibleUpdatesPromptOverlay` does in the Compose root. The delete confirmation takes no other answer while
`DeleteVersionViewModel` deletes, and a failed deletion lets the user confirm again. The PIX QR code is the PNG the
other UIs share, read through `PixQrPresenter.loadImage`; the web shares it with the ViewModel's message through the Web
Share API, and offers no share button in a browser without it. The dialog to get the phone app
(`src/features/mobile-app`), which the sidebar's callout and the Profile tab open, draws its QR code the same way
(`MobileAppPresenter.loadImage`) over the two stores' buttons; the code holds the address of `web/public/download`, a
static page that sends a phone to its own store, and a phone-sized window hides the code, which can't be scanned from
its own screen. A link shared elsewhere can add `?c=<code>` to that address (1 to 30 characters, hyphens included:
letters and digits, with single hyphens between them, e.g. `https://web.bibleplanner.app/download/?c=igreja-telao`),
and the page passes the code to both stores, so one QR code serves every phone and its installs are still counted.
The code is lowercased, and App Store Connect shows it as a campaign (`ct`), Google Play as the `utm_campaign` of the
install referrer (`utm_source=download_page`, `utm_medium=referral`). Without a code, or with an invalid one, the store
links carry nothing.

Each open with a valid code is counted too, before the redirect: the page sends a `HEAD` request to
`/download/open/<code>/<store>` (`ios`, `android`, or `other` for a computer), an address with no file behind it, and
Cloudflare's analytics of the domain count it by path. To read it: Cloudflare dashboard > `bibleplanner.app` >
Analytics > Requests, add the filter "Path starts with `/download/open/<code>/`" and pick the period. "Top paths"
splits the count by store and "Requests over time" by day; the prefix `/download/open/` alone compares every code.
Cloudflare keeps about 30 days, so a campaign's numbers have to be noted down before that. They are opens, not people:
reopening the link counts again, a bot or link preview that runs JavaScript counts, and Cloudflare may sample the
requests of a longer period, which makes the number an estimate.

The study unlock route stays on the placeholder: it
plays a rewarded video, the web graph's `RewardedAdService` is unsupported (no ad provider), so no shared ViewModel
offers the unlock on JS and the route is never pushed there.

The chapter and day studies are screens too (route kinds `"chapter_study"` and `"day_study"`), opened from the reader's
study button and card and from the day's study row. `ChapterStudyPresenter` and `DayStudyPresenter` word both heroes in
one `JsStudyHero` (badge, subtitle and button keys, the same choices as the Compose heroes), so `src/components/study`
draws the hero with its free quota or Pro badge and lock, the generation's phases, and the offline or generic error with
its retry for both. The chapter study (`src/features/chapter-study`) shows the summary, context, outline (back to the
reader at those verses, as on a phone), people and places, key verse with sharing, cross references (the reader at
them), reflection questions and the AI disclaimer, with an outlined chat button beside its heading; the day study
(`src/features/day-study`) shows its summary, context and questions tabs, with the ask the AI entry on a tinted surface,
and its notices in a snackbar. Both are drawn inside the frame (`StudyPage`): the breadcrumb, then a reading column of
at most 680 pixels headed by the study's title over what it is about, with skeletons in the open study's shape while
it loads. Their badges are the neutral `StudyBadge` and their section labels are muted, so the hero's button is the
only filled one. A day study generated earlier opens on its own: `JsDayStudyState.shouldAutoOpen` carries the condition of the
Compose pane's effect, and the screen sends the same card click. Sharing, the chat and the study unlock still show the
placeholder, but every click sends its `UiEvent`, so analytics stay the same.

The login and paywall routes are drawn too. The login sheet (`src/features/login`, over `LoginPresenter`) is a
`SheetDialog` with a button per provider in its brand's look (Google's on a neutral surface, Apple's in the foreground
color), the last try's error, the terms and Not now. The web graph's sign-in starter (`WebSignInStarter`) sends the page
to the provider's OAuth page through Supabase and back to the site, so the click event
carries only the provider, and no native sign-in result ever reaches the page: the Google account dialog and the result
snackbar the other UIs show never appear on the web. The login warning (`src/features/login-warning`) and the login sync
nudge (`src/features/login-sync-nudge`, with its don't show again checkbox) are alert dialogs, drawn like the delete
notes one with `RouteAlertDialog`. The paywall (`src/features/paywall`, over `PaywallPresenter`) is a screen inside the
frame: its
title, a card with the plans as a radio group and the subscribe button with the restore link, and what Pro unlocks, in
that order in one column on a phone and a tablet, and with the card beside the title and the list on the desktop, with a
snackbar for a failed purchase or restore. The subscribe button is its only filled control (the selected plan is a
primary border on a faint tint, the savings a neutral pill), and skeletons stand for the plans while they load. Under
the button the paywall says that the selected plan renews at its price until cancelled and links the terms of service and
the privacy policy (`PaywallPresenter` hands over `LegalUrl`'s addresses; a click sends `OnLegalLinkClick`, and the
page opens from the `OpenLink` action the ViewModel answers with). While the state's `billingOperation` is
`"purchase"`, a notice says to finish the payment in the browser's tab, with an "Open again" button that sends
`OnReopenCheckoutClick` for a tab that was closed or blocked; a restore shows none. When the plans don't
load, the error offers a retry, which sends `PaywallUiEvent.OnRetryClick` and moves the focus to the card's heading,
since the skeleton takes the button away. The web graph's billing goes through RevenueCat's REST API, with the
checkout in a new tab, so the paywall names Stripe as where the payment goes. The
paywall teaser and the purchase's congratulations (`src/features/paywall-teaser`, `src/features/congrats`) are
`PromptDialog`s, short centered sheets whose buttons are the way out (the teaser's icon on a muted tile,
`PromptIconTile`, the congratulations' a bare check, never gold, and one filled button), as is the donation dialog
(`src/features/donation`), with its icon on the same tile and no filled button, whose ways to give are bordered rows
with each method's icon in its brand's color and whose way out, an X, stays in view while they scroll, and the
subscription details (`src/features/subscription-details`) a dialog of bordered cards, the active plan and its dates, whose X sends
`SubscriptionDetailsUiEvent.Dismiss`, which its ViewModel tracks before popping the route. The website's own subscription
(`management` "portal") offers the other plan and canceling, each behind an `AccountAlertDialog` confirmation, and both
open RevenueCat's customer portal from the `OpenLink` action; one bought in an app says where it is managed, with a
button for Google Play's page (which opens on the web too) and none for the App Store. Plan change messages show on the
root snackbar (`observeMessage`). See [Changing or canceling a subscription](#changing-or-canceling-a-subscription).

The account routes the Profile tab opens are dialog routes too. Account details (`src/features/account-details`, over
`AccountDetailsPresenter`) and edit profile (`src/features/edit-profile`) are `SheetDialog`s that close through their
ViewModels' `OnClose`, which tracks the dismissal and pops the route; edit profile opens the next route from its UI
rather than its ViewModel, so its presenter swaps the sheet for the route its ViewModel emits through the `Navigator`,
as SwiftUI does through `NativeNavigator`. The name dialog's cancel sends `EditNameUiEvent.OnCancel`. Sign out, delete all progress, delete account and the rename device and name fields are alert
dialogs (`src/components/account`'s `AccountAlertDialog`), which show the ViewModel's progress phases instead of their
actions while it works, and a failure inline while they ask again. A message emitted as a route closes (signed out,
account deleted, name updated, a failed rename) goes to the app's snackbar (`RootSnackbar`), which outlives the route;
since a modal dialog hides everything outside it, a dialog that stays open (account details, the expanded photo)
hosts that snackbar inside itself while it is open. The photo sheet and the expanded photo share
`ProfilePhotoPresenter`, which opens the crop route for a picked photo as their Compose entries do (the sheet gives way
to it, the expanded photo stays under it): the provider's photo, removing the photo, and the gallery, the browser's file
chooser for images (`usePhotoPicker`), opened from the click itself since browsers open it only for one, while the
presenter sends `OnPickFromGalleryClick` for the analytics and leaves the gallery action alone. The camera is never
offered: `ProfilePhotoViewModel` treats the web like the Mac. The crop route (`src/features/crop-photo`, over
`CropPhotoPresenter`) is a screen like the Compose one: the photo, from the state's `EncodedImage` bytes through an
object URL, placed with CSS from the ViewModel's zoom, pan offsets and orientation (`cropGeometry.ts`), with pointer
drag, two-finger pinch, the wheel and a trackpad pinch (a ctrl+wheel), the arrow keys, the zoom slider and the
orientation chips sending the same `CropPhotoUiEvent`s, so the analytics stay the same; an image the browser can't
draw sends `OnPhotoDecodeFailed`. The shared photo reader and cropper have nothing to read and draw pixels with in the JS
library (ImageIO on Apple, `BitmapFactory` on Android), so `CropPhotoPresenter` hands its ViewModel its own browser reader and cropper (through Koin
parameters, which the crop's definition prefers): the browser decodes the photo (`BrowserReadEncodedImage`, whose
natural size is the upright one) into the screen's `BrowserDecodedPhotos`, which keeps it for the canvas crop
(`BrowserAvatarImageCropper`, the square `computeCropRect` finds, as a JPEG) and its object URL, which the screen
shows; the rest of the graph keeps the shared ones. The crop's message (photo updated, unreadable) goes to the app's
snackbar as the route closes, kept by the presenter until React listens. The crop route is a `OneShotRoute`, which
`BackStackController` keeps out of the forward stack, so the browser's Forward never reopens a finished crop.

The share routes are dialog routes too (`src/features/share-verse`, over `ShareVersePresenter`), each with its own
`ShareVerseViewModel` as in Compose. The share sheet (`ShareVerseNavRoute`) shares the text through the Web Share API, or
copies it where the browser has none, and opens the image composer (`ShareVerseImageNavRoute`). The composer's card is a
Compose drawing captured to a PNG on the other platforms, so the web draws it on a canvas from the state's plain values
(`shareCard.ts`: the preset colors the presenter maps from `ShareCardBackground`, the custom color's gradient as
`ShareCardPaletteMapper` computes it, the share card fonts from `public/fonts`, the logo from
`:feature:verse:share`'s bundled `bible_planner_logo.png`, which Vite imports), and one drawing serves the preview and the image. The PNG goes back to the ViewModel through
`handleShareImageReady` and `handleDownloadImageReady`, which send the same `UiEvent`s as Compose, so the analytics stay
the same, and the ViewModel's action shares it (with its files where the browser shares files, otherwise downloaded) or
downloads it under the ViewModel's file name. The composer fills a phone's window (`SheetDialog`'s `isScreen`) and
is a dialog on a wide one, with Share and Save image in the dialog's `footer`, always in view under what scrolls. Notices
(copied, image saved) go to the app's snackbar, drawn inside the open dialog, above that footer. The photo background is left out: the shared photo reader reads no size on the web, and the share composer has no
browser reader of its own yet, so the web never sends `OnPhotoBackgroundClick` or `OnPhotoPicked`.

The reader selects a phrase through `usePhraseGestures`, which only reports where the pointer is in a verse's text (an
offset of `versePointAt`) and leaves the words and the selection to `ReadViewModel`: a drag of the mouse, a double-click,
a finger that holds a word, the round handles a touch screen shows, and Shift with the arrows on a focused verse (Alt
moves the start). The browser's own selection would disagree with that one, so a press on a verse never starts it, and
on a touch screen it is off in the verses. It still works from outside of the verses and from the keyboard, and it wins
on a copy; without one, the keyboard's copy takes the phrase. The selection panel waits for the drag that opened it to
end (`phraseDrag.ts`): beside the text on a desktop, where the reader gives it `--side-overlay-width`, it would move the
words from under the pointer.

### SwiftUI sheets

A route the shared UI draws as a sheet (`getSheetPane()`) is drawn on iOS as a UIKit page sheet instead:
`NativeSheetEntries` matches the route, so it stays an overlay over the screens below, and the
root asks the Swift `NativeSheetScreen` to present itself while nothing but other overlays is above it on the shared
back stack (a page opened from it would show behind the UIKit sheet otherwise), and to dismiss itself when the route
is popped. It presents once its host is in a window and
no transition is running (a `transitionCoordinator` completion, or a view reaching or leaving its window, never a
timer), starting again from the window's root whenever the controller it waited for goes away. A swipe down
sends the screen's dismiss `UiEvent`, so the ViewModel pops the route (and tracks the dismissal) as it does for the
Compose sheet's close button; a screen with no ViewModel pops its own route instead, through the `popRoute` Kotlin
hands `present(host:popRoute:)` (`Navigator.navigateBackFrom`, a command applied in order with the others that pops
only while that route is on top).

A sheet picks its height with a `NativePresentationStyle`. `.fullHeightSheet` opens over the whole screen, for content
half of it would cut or that grows (the theme, the app language, the study suggestion, the account and subscription
details, the donation and its PIX QR code, and any form with a field to type in). `.resizableSheet`, the default, rests
at half the screen and goes up when dragged, for a title, a few lines and buttons that fit there (the paywall
teaser, Pro unlocked, the update prompt); edit profile and the photo sheet only take half. `.fittedSheet` is the
resizable sheet on iOS and, on the Mac, a sheet as large as its content, which follows it as it grows, for a screen
that neither scrolls nor has a toolbar there (login, which draws its own X at its top right). `.contentSheet` is that one
on the Mac and, on iOS, rests as tall as the content the screen measures (`NativePresentation.contentHeight`, told by
`reportsSheetContentHeight`): a book's finale, the connection trouble and the day reading complete, which keeps the resizable
sheet on the Mac, where its content scrolls. Below its full height the
system draws a sheet as glass, which left dark mode's text and the blue rows over the blurred screen below, so
`NativeSheetPresenter` gives every sheet an opaque background. On the Mac both heights are the same sheet. Contact
support is no sheet: it is a page on an iPhone and a dialog on wide windows, as the Bible versions are (see
[Wide dialogs](navigation.md#wide-dialogs)).

The login sheet, the pending Bible updates sheet and the study suggestion sheet are drawn this way,
and so are a few dialog routes, with the same overlay entry: the login warning and the notification permission as
system alerts with the `.dialog` style below, and the login sync nudge and the plan start date as small sheets. A route with arguments
(`LoginWarningNavRoute`) is matched by type in `NativeSheetEntries.findScreenFactoryOrNull`, since each one is a
new key.
The login sheet signs in without compose-auth on iOS and macOS. It sends `LoginUiEvent.SocialLoginClick(provider)`;
on Android, iOS and macOS the sign-in starter answers `IN_UI`, so the `LoginViewModel` sends
`LoginUiAction.StartNativeSignIn(provider)`. The SwiftUI sheet (`Login/SocialSignInFlow`) then gets an ID token from
the system: Sign in with Apple through `ASAuthorizationController` and Google through Google Sign-In (`GIDSignIn`, with
the app's `GIDClientID`), each with a nonce whose hash the provider signs into the token. It hands the token to
`IdTokenSignIn` (`:feature:login` `appleMain`, from `NativeSocialSignIn` in `:shared`), which signs in to supabase with
it, and sends the result back as a `SocialAuthResult`, the app's own `SocialSignInResult` (a cancelled sign-in is
`ClosedByUser`). Apple shares the user's name only on the first sign-in and never in the token, so `IdTokenSignIn`
saves it as `full_name` in the user's metadata, where the profile reads it, unless the metadata already has a name. The ViewModel closes the sheet as soon as the session arrives, so `LoginScreenModel` keeps the
ViewModel past the sheet until the result has reached it, to track it and report it. Android still starts the sign-in
from compose-auth's states (`rememberNativeSignInLauncher`, `:android:feature:login`), which
`:core:provider:supabase` installs with `installNativeSignIn` on Android only. Sign in with Apple is Apple's own
`ASAuthorizationAppleIDButton`. A message that outlives its sheet (the login success) shows as a system alert from a window
of its own (`NativeNotice`), since the root's snackbar would sit under any native sheet still on screen;
`NativeMessage.show` picks `NativeNotice` whenever another controller is presented and `NativeSnackbar` otherwise.
The delete notes dialog the day opens (`DeleteNotesRoute`) and the delete Bible version dialog the Bible versions
screen opens (`DeleteVersionNavRoute`) are system alerts the same way, matched by type, each with a progress card while it
deletes. The second stacks on the Bible versions and asks again if the deletion fails, once the answered alert
has finished sliding away (UIKit drops an alert presented during another one's dismissal). A dialog whose ViewModel
Koin couldn't build pops its own route on any answer (`ViewModelConnection.send(orLeave:)`), so its clear layer never
stays over the screen.

The paywall's dialog routes take this path too, as a sheet, or as a system alert (the free notes limit, through
`NativeSheetPresenter(viewController:)`, which presents a controller as it is). `NativeScreenModel` keeps
the ViewModel of a screen that only has a state, actions and events. Subscription details closes through
`SubscriptionDetailsUiEvent.Dismiss`, like every other sheet; its plan switch and cancel confirmations are sheets of
their own over it, and `OpenAppleSubscriptions` presents Apple's subscriptions sheet (`manageSubscriptionsSheet` on iOS,
`AppStore.showManageSubscriptions(from:)` on macOS 27.3 and later, the App Store's page before). The PIX QR code is a bundled file of `:feature:donation:pix_qr` (see [Bundled files](data-sources.md#bundled-files)), read through `PixQrCode`, which `NativePixQrImage`
hands to Swift as `Data`; the PIX sheet (`QrCodeImageModel`, drawn by `QrCodeImage`) decodes it once and shares that same image through the iOS
`shareContent(message:image:)`, which presents from the topmost presented controller. The sheet to get the phone app
(`MobileApp/MobileAppView`, the Mac's only: no phone lists its row or its callout) draws its code the same way, from
`:feature:mobile_app` through `NativeMobileAppQrImage`, over the App Store's button alone: App Review refuses an app
that names another mobile platform or its store, so the Mac never says them, while the code takes any phone to its own
store.

The account screens (`Account`) take the same path for their dialog routes too: `SwiftUISheetScreen` takes a
`NativePresentationStyle`, and `.dialog` presents a clear full-screen layer instead of a page sheet, which shows the
system alert (sign out, delete all progress, rename device, edit name) and, while the ViewModel works, a progress card
for each phase. Delete account is a page sheet (a form with the keyword to type) that refuses the swipe down while the
account is being deleted. A route that carries values, like `RenameDeviceNavRoute`, is matched by type in
`NativeSheetEntries`. A few shared routes close themselves or open the next route from their UI rather than their
ViewModel (edit profile's next route, the photo sheet); their SwiftUI versions do the same through `NativeNavigator`
(`:shared` `appleMain`). Account details and edit profile close through their ViewModels' `OnClose`, which tracks the
dismissal and pops the route with `navigateBackFrom`; without a ViewModel the sheet pops its own route the same way
(`ViewModelConnection.send(orLeave:)`). The photo sheet closes through `RouteExit.leave(from:)`, which pops its route
only while it is on top and doesn't latch, so a close that found another route on top still works once it is gone; a
close does shut out the route swap its actions ask for, which happens at most once and never after a close. A message
emitted as the route closes (signed out, account deleted, name updated) goes through `NativeMessage` with the text
Swift resolved: the root's snackbar, or a `NativeNotice`
while another sheet is still open over it, so it is never hidden; one the route stays open for shows as an alert in
it. The name dialog's cancel sends `EditNameUiEvent.OnCancel`. The photo sheet opens the system photo picker or camera and writes the photo
to a JPEG file, which `NativePhotoPicker` turns into the `PlatformFile` the shared crop route reads. The crop screen
(`CropPhotoNavRoute`) is a full-screen SwiftUI entry over `CropPhotoViewModel`: it draws the photo with the
ViewModel's zoom, pan and orientation in the order of the Compose graphics layer, reports its viewport and each
gesture step in points (the cropper only needs one unit throughout), and reads the zoom range and the cover scale
through `NativeCropPhoto`, since the range is generic and `:core:image` isn't exported. The expanded photo
(`ExpandedPhotoNavRoute`) is a `.dialog` over the blurred screens below, sharing the photo sheet's
`EditPhotoSourceScreenModel` with the `PhotoScreenStrategy.expandedPhoto` strategy (the photo sheet takes
`.photoSource`): it pushes the crop route instead of replacing itself, stays open after
a change, and shows every message as an alert in itself, since the root's snackbar would sit under it; that includes the crop
screen's closing message, which goes to the expanded photo while its route is on the back stack.
Otherwise that message waits until the crop screen is disposed and the sheet below it is back on screen
(`NativeSheetPresenter.afterArrivingSheets`), so it shows over that sheet instead of under it. Relative times and dates read
`RelativeTime` and `DateRepresentation` through `RelativeDateText` (`Dates.strings`), and a Kotlin `Instant`
through `NativeDates`.

The verse selection panel's routes take this path too: the delete highlight color dialog is a system alert (its
color dot is left out, since an alert has no room for one), whose deletion message goes to the root's snackbar
through `NativeSnackbar`, and the share route (`ShareVerseNavRoute`, as text or as an image) is a page sheet that
shares the text through the system share sheet. The image composer it opens (`ShareVerseImageNavRoute`) covers it: the
whole screen on an iPhone, closed by its X, and a page sheet on an iPad and the Mac
(`NativePresentationStyle.fullScreenOnPhone`, which UIKit asks again when the window's size class changes). Share and
Save image stay under what scrolls, and the messages show right above them. The composer runs over its own `ShareVerseViewModel` (`NativeViewModels.createShareVerseImage`). One SwiftUI view,
`ShareCardView`, draws the preview and, through `ImageRenderer` at the screen's scale, the PNG the ViewModel shares
or saves, so the image matches what the user approved. The card reads its palette from the shared
`ShareCardBackgroundUiModel.toColors()` and its fonts (from the app bundle) and watermark logo (from the shared
resources) through `NativeShareCard`, registered with Core Text by `ReaderFontRegistry`. Each
share card font ships only its regular face, so the passage's italic is slanted as Compose synthesises it. Sharing
goes through the same iOS `shareContent` as Compose, and saving through the same FileKit gallery save
(`ShareImageGallery`, with the ViewModel's file name); the composer shows its messages over itself. It can only
capture once the logo and fonts are loaded, and the share sheet opens it once until its route is gone.
The reader appearance, day reading complete and update prompt sheets are page sheets this way too; the day reading
complete, book finale and update prompt routes carry values, so `NativeSheetEntries` matches them by type, like
`RenameDeviceNavRoute`. The focused verse option shows only on wide layouts, so the root hands its width to a
`NativeReaderAppearanceScreen`. Swift lists the fonts from `NativeReaderFonts.fonts` and reads the size and ruler limits from `NativeReaderAppearanceLimits`
(constants named `MIN` and `MAX` would meet the Objective-C macros). The day reading complete's "don't show again"
confirmation goes to `NativeSnackbar`; its offline message is an alert in the sheet.

The verse note editor (`VerseNote`) is a page sheet matched by type in `NativeSheetEntries`, opened from the
annotations screen or the reader's selection panel. The editor keeps the saved note until the user types and then
only what they type, as `VerseNoteViewModel` does for a note that loads late. A swipe down closes it without saving,
like the shared sheet's close button, and the delete confirmation is a system alert. The free notes limit stays where
it is: the screen that opens the editor sends the Compose warning route instead when the limit is reached.

Book covers (`NativeScreens/Shared/Covers`): `CoverView` draws the cover of a `CoverKey` (the book and its shape: upright, wide or its
series'), cut anchored to the bottom, and gets the share read, a `CoverPlayback` and the app's switch; it follows Reduce Motion
itself. `CoverAvailability` says whether a cover has art, and `CoverAwaiter` waits for it beside what stands in its place. `.finale` lets the color reach the top, runs the loop to its end, plays
the finale once, calls `onFinaleEnd` and repeats `finished`; with nothing moving it goes straight to that still. Under it,
`CoverCanvas` owns the layers, and three things keep them off the main thread: `CoverArtWatch` reads a file, `CoverStills` draws the
still a cover shows until it plays, and `CoverPlayers` builds the Lottie layers of one segment, which Core Animation then moves
alone. The cut of the color is `CoverColorClip`, which moves it by the share and not by a height, so a cover that changes its size
in the middle goes on in the new one. Never call Lottie's `play` from the main thread: it sets the keyframes of some 70 layers and drops frames. Changing segment
is swapping one prepared layer for the next. Handing a layer over still takes the main thread about a frame, so a scroll view with
covers takes `scrollsCovers()`: the covers it brings start to move when it stops. A series' cover (`EpisodeSeriesTile`)
has no still: it is clear over the series' picture, which is the same drawing (except for a series published without a
cover, whose picture is its first episode's), until its player is ready, and the view isn't there
at all while the covers can't move, so nothing is downloaded for it. On the Mac a `List` tells SwiftUI that every
row it builds is visible, those below the window too, and never says that it scrolls, so there `CoverCanvas` looks at its
`visibleRect` itself and `CoverScroll` follows the `NSScrollView`. A new shape goes in the art's
contract (`docs/cover-format.md` in bible-planner-media) and in `CoverKind`.

The top of a book's page (`BookDetails/BookCover*.swift`) is the wide cover, while the book has one: `BookDetailsView` decides
it (`showsCover`), and without it the page keeps its progress card. The cover is drawn once, over the list
(`BookCoverHeader`), and never by a row: the list only leaves it the room, and `BookCoverScroll` follows the scroll apart from
the page, so a frame of it draws the header alone. `BookCoverGeometry` has every measure: from edge to edge under 600 points, a
card beside the name from there, and the moments it folds and unfolds at. The cover keeps one size and is cut and scaled from
outside, since another size has its still drawn again, and `isPaused` holds its frame in the thumbnail. What it folds into depends
on the bar: on iOS the navigation bar hides its background and its title and the header draws them, beside the back button, whose
place is measured; beside the Books list on the Mac the pane's buttons float on it; and in a Mac window of its own the page
leaves the toolbar as it is and only adds the thumbnail to it. On an iPhone on its side it is a row over the progress card, and
doesn't fold. Under the status bar the drawing fades into the page's color, because the system draws the bar's text for the
appearance, not for the drawing. Don't pad a list by its own content height: on the Mac the padding counts as content, and the
page never stops laying itself out. The room for the cover is a row outside the sections, since the Mac gives a section without a header an
empty one that stays under the bar, and a wide page's passages are the next row: a row there keeps its first height. The Mac also
keeps the height of a row that is off screen, so the list letting go of the cover's row folds it too (`tellsWhenGone`). The page
waits with its skeleton until the cover's files were looked for, so it doesn't open one way and turn into the other.

A book's finale plays in two places, both through `BookCoverPicture.finale` (`BookCoverFinale`), which only the one cover that
plays it carries: the Mac's toolbar thumbnail never does. On the page, `startsFinale` takes the list back to its top when
`isFinalePlaying` turns true and starts the finale once the cover is open there; until then the cover keeps the share it had, so
the color rises in front of the person. Away from the page it is a sheet (`BookFinale/BookFinaleView`, `BookFinaleNavRoute`),
as large as its content on the Mac. `OnFinaleEnd` counts the finale as seen, so `CoverCanvas` calls `onFinaleEnd` only for a cover
it drew: with nothing moving, once the last picture shows, and never while the files are missing. Files that are there and
are no drawing (`CoverRead.unreadable`) send `OnCoverFail` instead (`tellsFinaleNotDrawn`), on the page and in the sheet, or
closing it would count as seen. `replaysFinale` makes the cover a
button once the finale was seen; before that nothing says there is one, VoiceOver included.

Handwriting (`NativeScreens/Shared/NoteDrawing`): `NoteDrawingView` draws the shared strokes read-only on every Apple platform,
with no PencilKit, and `NoteDrawingPreview` adds what to show while a drawing is on its way or comes from a newer app.
A Mac has no pen, so its verse note sheet shows the drawing over the text and offers only to clear it
(`VerseNoteHandwritingSection`). Its reader also has a margin (`ReadNoteMargin*`): with the study pane closed and room for
220 points beside the text, each verse's notes show next to it, read-only, and the verse's own mark hides. The text is a
lazy list, which drops what a row draws once the row leaves the screen, so every row a note runs beside draws its own
slice of it (`ReadNoteMarginLayout`). The margin is laid out from the reader's own width, so the root needs no flag for it.

An iPhone and an iPad write with PencilKit (`#if os(iOS)`). `VerseNotePages` switches between the typed text and
`VerseNoteHandwritingEditor`; `NoteCanvasModel` owns the `PKCanvasView`, its undo and the system's tool picker, limited to
the pen, marker and eraser the shared format stores. The canvas reports each change and ignores the ViewModel's echo of
it, so writing never waits for the state. `NoteStrokeConverter` goes between PencilKit's strokes and the shared ones, and
`NoteStrokeLedger` sends back untouched the strokes nobody changed. The sheet (`NativePresentationStyle.writingSheet`) has
a limited width on an iPad, stands at the side of an iPhone in landscape from iOS 27 on, and takes the lower half of an
iPhone Duo standing half open while the person writes by hand.

The reader's margin is written on in place, with the Apple Pencil alone (`.pencilOnly`): a finger scrolls the text and
taps a note open. It is the same margin as the Mac's, with the notes read by the same `ReadNoteMarginModel` and placed by
the same `ReadNoteMarginLayout`, where every verse also gets a cell to write in. It shows from the start, without moving
the text, where 220 points are free on each side of it (an iPad held upright has none), and on an open iPhone Duo as a
page on the right of the fold, which is what a closed study pane leaves there. `ReadNoteMarginLayer` draws the cells over
the rows instead of in them: a live canvas can't be drawn in slices, and one inside a row would leave with it.
`ReadNoteMarginWriting` keeps the canvases, which share one tool picker, made as their verse shows and dropped with it when
empty. A note started on a verse keeps that verse's canvas, so nothing moves under the Pencil. The storage rounds a
drawing, so each save brings back another object: `NoteDrawing.isSameWritingAs` tells it from an edit made elsewhere,
which is what the canvas loads. The reading ruler takes the margin's place on an iPad and a Mac, and dims only the text's
side of a Duo.

### The macOS target

The JVM desktop app, since removed, was replaced on the Mac by a native SwiftUI app that shares the iOS app's screens (step 4). Its
Kotlin side comes first:

- Every multiplatform module compiles for `macosArm64` (the `bibleplanner.kotlin.multiplatform` convention plugin and
  `:shared` add it). Apple silicon only: several libraries the modules use (Room, DataStore, Navigation 3,
  FileKit, `software.quare`) publish no `macosX64` variant.
- `:shared` builds the same `Shared` framework for macOS as for iOS, with the same exports, and
  `initializeKoinForMacos(reviewRequester, crashReporter, analyticsService)` (`macosMain`) starts the same graph as `initializeKoinForWeb()` through
  `initializeInProcessKoin` (the in-process Bible version downloader, with `MacosBibleVersionDownloadNotifier` posting
  a system notification when a download ends or fails, where the web posts none), with the Apple modules for the app
  language, the language provider and the login (`appleLoginModule`, shared with iOS).
- What both Apple platforms can run moved from `iosMain` to `appleMain` (see
  [Apple source sets](module-structure.md#apple-source-sets)): the language provider and the app locale with their
  Koin modules (`appleLanguageProviderModule`, `appleAppLanguageModule`), chapter audio playback
  (`AppleChapterAudioPlayer`), the Darwin HTTP engine and session storage of Supabase, `toNSData()`, and the Koin
  bindings that were already the same, the notification permission (`AppleNotificationPermissionRequester`) and the
  download's end notifications with their tap routing (`DownloadResultNotifications`, `NotificationTapRouter`, which
  the shared `NotificationDelegate` in Swift calls). `macosMain` holds what differs: files in the app's own Application Support
  and Caches folders (`resolveAppDataDirectory`, in the sandbox's container, under a folder named after the
  bundle), the computer name from the system configuration store, the sharing picker for `shareContent`, and
  `Platform.Desktop.MacOs`, so the shared code treats the Mac as the desktop it replaces.
- Firebase Crashlytics, Analytics and Remote Config come from Swift as on iOS (see below). The rest of what the iOS
  app gets from Swift or from a mobile SDK takes the desktop and web fallback: ads are unsupported and in-app updates are left to the Mac App Store. Purchases go through StoreKit with RevenueCat's Apple SDK, which the Mac app hands Kotlin as `MacStoreBilling` (`RevenueCatMacStoreBilling`, see [Mac billing](../setup_revenuecat.md#4-mac-billing)), since RevenueCat's Kotlin SDK has no macOS artifact. The in-app review is StoreKit's, as on iOS (`createAppleReviewModule`).
- The macOS app signs in as the iOS app does, without compose-auth (which has no macOS artifact): the sign-in starter
  answers `IN_UI` and the SwiftUI sheet gets the Apple or Google ID token itself (see the login sheet above). The
  photo crop works too: `MacosAvatarImageCropper` does the iOS cropper's steps with AppKit.

#### The macOS app

The `macosApp` target of `iosApp/iosApp.xcodeproj` is the native Mac app. It compiles the `iosApp/iosApp` folder, the
same SwiftUI screens and root as the iOS app, without what only iOS has: the app entry, the
AdMob and StoreKit services, the Live Activity, and the UIKit root,
sheet presenter and notice (the target's membership exceptions list them). The `iosApp/macosApp` folder holds the Mac
versions of those: `MacApp` (the app, which calls `initializeKoinForMacos(reviewRequester:crashReporter:analyticsService:remoteConfigDataSource:)`), `NativeRootController` and
`NativeRootPageController` (the root, drawn with AppKit), `NativeSheetPresenter` (a sheet of the window, or a clear
layer over it for a dialog route) and `NativeNotice` (an `NSAlert`, plus the `NativeAlertView` that stands for a
`UIAlertController`). Its "Compile Kotlin Framework" phase runs the same `embedAndSignAppleFrameworkForXcode` task as
iOS's, which builds the `macosArm64` framework for the Mac SDK.

- Kotlin hands Swift the platform's view controller: the screen bridges (`NativeScreen`, `NativeSheetScreen`) and
  everything the SwiftUI root reads (`NativeRootNavigation`, `NativeViewModels`, the `Native*` helpers) are in
  `appleMain` of `:shared`, and name `NativeViewController`, a typealias of `UIViewController` on iOS and of
  `NSViewController` on macOS.
- In Swift, `Platform.swift` names what differs: `PlatformViewController`, `PlatformHostingController`,
  `PlatformImage` and `PlatformFont`, the UIKit colors the screens use (AppKit's closest on the Mac), the title, list,
  picker style (`AdaptiveSegmentedPicker`: on the Mac always segmented, label hidden; its options draw their icon
  through `PickerOptionLabel` where it falls back to a menu) and toolbar placement modifiers, and `PlatformActions` (links, the clipboard, the share sheet). A screen hosted as a
  page goes through `makePageController`: a `UINavigationController` on iOS, a hosting controller that hands its title
  and toolbar items to the window on the Mac. The rest is `#if os(iOS)` where the Mac does without: the camera, the
  size classes (a Mac window lays out as a regular width). The profile photo's library picker shows on both:
  `MacosAvatarImageCropper` decodes, orients and crops the picked image with AppKit.
- The Mac root shows the page on top of the stack only, without a push animation, and has no back swipe: each
  screen's back button, or Command-[ (the View menu's Back), pops it. Escape closes a sheet the way a swipe down does.
- The tabs' sidebar stays beside every page, as in a Mac split view: a page takes the room beside it (all of the
  window once the sidebar is hidden), and a click on a tab in the sidebar pops the pages over the tabs. The tabs draw
  their SwiftUI views in the `TabView` itself (`SwiftUITabScreen.rootView`), with no hosting controller of their own.
- The window has one toolbar, which every SwiftUI hosting view in it feeds, hidden or not. A page under the one on
  top, and the tabs (with a book or a profile screen beside them) under a page, stay in the window with their state
  (their scroll position) rather than leave it: a hosting view that fed the toolbar, left and came back crashes
  AppKit, as SwiftUI then removes a toolbar observer it never registered on the current toolbar. So each page and tab
  applies its title, toolbar items and search field through `pageBar`, which on the Mac hangs them from an empty view
  behind the screen that goes while `isPageCovered` (`PageCover`, the tabs' `isCovered`), and for good beside a
  list (`isPageBarSuppressed`), where the screen is still covered only with its page, so `reportsShown` follows it. Neither turning a hosting
  controller's `sceneBridgingOptions` off (which crashes while it is in the window), hiding it nor taking it out
  takes its items out of the bar. Only a page that left the stack leaves the window, on the next turn, and its
  screens are disposed after it. A study never feeds the toolbar (`makePageController(bridgesToWindow: false)`):
  beside the reader it shows no back button or title, and alone it draws them in its own header, so the
  window never shows two back buttons.
- The Mac root never renders inside its own layout pass, where a change to the window's toolbar makes AppKit throw: a
  layout that crosses a width class or the width of the pane beside a list schedules the render for the next turn
  (`renderAfterLayout`), and until then `layoutPages` places the pages by the window's new size.

The `macos-app` job of the `ios-app` workflow builds it on every push to `main` and on a pull request labeled
`run-apple-builds`, Debug and unsigned (see [CI](../ci.md#ios-app-build)). The Now Playing controls (`NowPlayingControls` in `appleMain` of
`:core:chapter_listening`, which both media sessions share) and StoreKit's review prompt (`StoreKitReviewRequester`,
handed to `initializeKoinForMacos`) work on the Mac as on iOS, and so do crash reports, analytics and remote config:
the target links Firebase's `FirebaseCore`, `FirebaseCrashlytics`, `FirebaseAnalyticsCore` and `FirebaseRemoteConfig`
products and compiles the iOS app's `IosCrashReporter`, `IosAnalyticsService` and `IosRemoteConfigService`, and crashkios
(`appleMain` of `:core:provider:crashlytics`) installs the hook for unhandled Kotlin exceptions on both. `MacApp`
configures Firebase only when the bundle has a `GoogleService-Info.plist` (`iosApp/macosApp`, gitignored like iOS's,
the iOS app's Firebase app, which the Mac shares as it has the same bundle id); without one it hands Kotlin none of these services, which binds
`SilentCrashReporter`, keeping crash reporting off as in a debug build, `SilentAnalyticsService`, and
`remoteConfigProxyModule`, the Supabase proxy the web reads remote config from (the Mac's own module in
`:core:remote_config` binds nothing, so `initializeKoinForMacos` picks one or the other). On the Mac,
`IosRemoteConfigService` doesn't wait for the network before its first fetch as on iOS: a Mac often starts offline,
so one attempt answers the first reads at once, and it fetches again once the network is back. `NSApplicationCrashOnExceptions` in the Mac
`Info.plist` makes an uncaught `NSException` crash the app, so Crashlytics records it, where AppKit would log it and
carry on. The build uploads its dSYMs with Crashlytics' run script, as iOS does, and skips it without the
plist. Firebase Performance Monitoring and App Distribution, which the iOS app links, have no macOS version.

The Mac app runs in the App Sandbox, as the Mac App Store requires, so it keeps its database, DataStore and caches in
its container (`~/Library/Containers/com.quare.bibleplanner.BiblePlanner`). That is the container the iPhone and iPad
app has on an Apple silicon Mac, since the two share the bundle id: the Mac app replaces that install, and keeps Room
and DataStore in the container's Documents, where iOS keeps them (`getDatabaseBuilder`), so it opens
what the iPad app left there. It doesn't take over what the JVM desktop app
(removed since) left on the same Mac: a sandboxed app could read that only through temporary exceptions, which App
Review questions. A desktop user who signs in gets their data back from the server; what the desktop app kept only
locally stays behind, a Pro purchase made there while signed out (tied to RevenueCat's anonymous id in Java's
preferences) included, unless support moves it to the user's account in RevenueCat. Nor does it move what a build
from before the sandbox left outside the container (`Application Support/com.quare.bibleplanner.macos` and its
defaults): those builds were never released.

The Mac app signs in with the iOS app's Google client (`GOOGLE_CLIENT` in `Config.xcconfig`, which both apps'
`Info.plist` read for `GIDClientID` and the callback scheme that Google Sign-In opens in an
`ASWebAuthenticationSession`) and with Sign in with Apple. `macosApp/macosApp.entitlements` holds Sign in with Apple
and the keychain access group Google Sign-In keeps its session in on the Mac. The Mac app has the iOS app's bundle id,
`com.quare.bibleplanner.BiblePlanner` (it is the macOS platform of the iOS record, a universal purchase), so Apple signs its token
for the id supabase's Apple provider already accepts, and the App ID's Sign in with Apple capability serves both.

### Changing or canceling a subscription

`SubscriptionDetailsViewModel` (`:feature:subscription_details`) lets a Pro subscriber switch between the monthly and
annual plans and cancel, where the store that sold it allows. `AppSubscriptionCatalog` (`:core:provider:billing`, one
per app) names the app's store and the products it sells, since only the app that sold a plan can change it (the iPhone, iPad and Mac
apps are one App Store record, so any of them changes an App Store plan). From it the ViewModel picks the
`SubscriptionManagement`: `IN_APP` switches by buying the other plan (`ChangeSubscriptionPlan`) and cancels on the
store's own page (Google Play's, with the subscription's ID) or Apple's sheet; `PORTAL` (the website's own) does both in
RevenueCat's customer portal; the others say where the plan is managed, and `GRANTED` (Pro the team granted) has
nothing to change.

The store decides when a new plan starts. On Google Play both plans are base plans of one subscription, which only
accepts `CHARGE_FULL_PRICE` and `WITHOUT_PRORATION` (`CHARGE_PRORATED_PRICE` fails there, and it also needs the new
plan to cost more per day, which the annual one doesn't). So the annual plan replaces the monthly one at once, charged
in full today with the unused monthly days added to the year (`GoogleReplacementMode.CHARGE_FULL_PRICE`, Play's way of
paying the difference now), and the monthly plan replaces the annual one at once but is first charged on the old
renewal date (`WITHOUT_PRORATION`); neither needs real-time notifications. In the App Store group "Premium" the annual
plan is a level above the monthly one, so Apple moves to it at once, charging it today and refunding the unused part of
the month, and moves to the monthly plan at the renewal, without telling the app. `PlanSwitchTiming` tells the page
which of these it promises before the subscriber confirms, and `PlanChangeMessage` what happened after. A move to the
annual plan is always applied, whatever RevenueCat reported yet. For a move to the monthly plan on the App Store,
`ChangeSubscriptionPlanUseCase` reads the plan the store reports right after the purchase
(`GetPlanChangePurchaseResultUseCase`); when it isn't the new one yet, it keeps a `PendingPlanChange` in DataStore (on
this device only, the renewal as an instant), which the page shows as scheduled, with an undo that buys the current plan
again (`PurchasePlanReplacingCurrentUseCase` does both purchases), until the subscription no longer matches it, when
`ObservePendingPlanChange` drops it. On Apple devices the subscriptions sheet waits until the confirmation sheet has
finished going away (`AppleSubscriptionsRequest`), since SwiftUI won't present two sheets from one view at once.
Every confirmation and outcome is tracked (see the `subscription_*` events in [analytics](../analytics/README.md)).

### The Windows app

Decided on 2026-12-25 and in progress (see [The Windows app](windows-app.md)): a WinUI 3 app in C# draws the screens, and the shared Kotlin (ViewModels, Room,
DataStore, Supabase) runs in a JVM process the app starts and stops, on the same `jvm` target the unit tests use.

The options left out:

- The web app in a WebView2: quick, but it isn't a native UI.
- Compose Multiplatform Desktop: a single process, but it brings back what this migration removed and doesn't look like
  Windows.
- WinUI 3 over a Kotlin/Native DLL (`mingwX64`): no JVM to ship, but Room 3, `androidx.sqlite` and DataStore publish no
  `mingwX64` artifact.

A throwaway prototype showed the Plans screen, marked days as read and switched the plan's order, using
[`agent-cli`](../agent-cli.md) as the bridge. An action took about half a second. Opening took 6 to 7 seconds, nearly all
of it the JVM process starting, and both processes used about 500 MB of memory: the first things to improve.

The app must not ship with `agent-cli` as its bridge: it is a test tool that reads state through reflection and answers
any program on the computer. The app's own bridge, `:windows:bridge`, has a contract per screen, like the presenters React
uses in `:webBridge`, and talks over the process's stdin and stdout: see [The Windows app](windows-app.md).

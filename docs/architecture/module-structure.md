## Module Structure

The project uses a multi-module Gradle setup. Every new feature gets its own module.

```
shared/              # Kotlin Multiplatform library with the shared code (UI + logic)
└── testing/         # The end-to-end harness (E2eApp and its fakes) :androidApp's flows run on (test-only dependency)
androidApp/          # Android application module
wearApp/             # Wear OS application module, on core/ alone (see wear-app.md)
watchShared/         # Kotlin framework of the Apple Watch app, on core/ alone (see watchos-app.md)
windows/             # The Windows app in C#, and bridge/, the JVM process it runs the shared code in (see windows-app.md)
webBridge/           # The JS library the React app in web/ imports: the presenters that hand the shared ViewModels to TypeScript, on top of shared/ (see native-ui-migration.md)
iosApp/              # iOS, native macOS and Apple Watch apps (Xcode project); macosApp/ holds the Mac-only Swift files, watchApp/ and watchWidgets/ the watch's
android/             # Native Android UI on Material 3 Expressive (see native-ui-migration.md, step 2)
├── designsystem/    # ExpressiveTheme, the components the native screens share, and their Compose helpers (ActionCollector, TransitionScopes, the root's locals, the sheet's close guard), the highlight colors and the color picker, AppTheme with the app's color schemes, and the reader and share card fonts in res/font
├── navigation/      # NativeEntryFactory, which each screen lists in META-INF/services for ServiceLoader, RequiredNativeEntryProvider and AndroidRootNavDisplay
├── note_drawing/    # The handwritten note on androidx.ink: the canvas and its tools, the read-only preview and the converter to the shared strokes (see note-drawing-format.md)
├── screenshots/
│   └── testing/     # PlayArtCaptures, the base of the Play listing captures (test-only dependency)
└── feature/         # One module per migrated screen: <Name>Content, res strings, <Route>.toNavEntry()
core/
├── books/           # Books domain + data + DI
├── search/          # Search, sort and filter any list shares: name matching with typo correction, name orders, filter menu state
├── model/           # Shared data models and nav routes
├── plan/            # Plan data (JSON) domain + data
│   └── testing/     # In-memory fakes of plan's interfaces, for other modules' tests
├── presentation/    # (and presentation/testing: ViewModelTestStore, test-only) Bridge that lets SwiftUI and React use the shared ViewModels (FlowWatcher, Watch, ViewModelHolder), the app snackbar queue (AppSnackbarController), SharedElementKeys, and TrackedViewModel and UiEvent, the base of every shared ViewModel and its events
├── watch/           # What the watch apps share: a plain presenter per screen, no ViewModel (see wear-app.md)
├── pro_status/      # Whether the person is Pro, asked without knowing who answers: the store on the phone, the server on the watch
├── clear/           # The interfaces each domain implements to wipe its local data on logout, and ClearLocalUserData. No dependencies
│   └── impl/        # ClearLocalUserDataUseCase, which runs them: needs books, plan and sync, so only the composition root depends on it
├── background_work/ # The interfaces a domain implements to say it has work an update's install would end (a study being generated, listening). No dependencies
├── utils/           # Kotlin extension utilities
└── provider/
    ├── koin/        # Koin initialization — register new modules here
    ├── platform/    # Platform detection (expect/actual)
    ├── measurement_protocol/ # GA4 by HTTP, for the apps Google's Analytics SDK has no version for: Windows and the Apple Watch
    ├── room/        # Room database, DAOs, entities
    └── data_store/  # DataStore setup
feature/
├── reading_plan/
├── day/
├── theme_selection/
├── material_you/
└── delete_progress/
```

## Dependency rules

- A feature never depends on another feature. `assertModuleGraph` fails the build on the first
  `:feature:* -> :feature:*` edge in a production source set; tests may still depend on a feature
  (the Day store screenshots draw the real study card).
- Only the composition root, `:core:provider:koin` (and the apps' `:shared` and `:androidApp`, and the web's and the
  Windows app's bridges, `:webBridge` and `:windows:bridge`), depends on features.
- The React web app keeps the same rule between the folders of `web/src/features`, which only `web/src/app` and
  `main.tsx` import, tests included: its `local/layers` ESLint rule fails `npm run lint` on a feature that imports
  another one. See [The React web app](native-ui-migration.md#the-react-web-app).
- A contract several domains implement for one caller lives in a module with no dependencies
  (`:core:clear`, `:core:background_work`), never in the caller's: a domain that implemented it there would sit
  above everything the caller needs. `:core:clear:impl`, which runs the wipe, is the only `impl` module, and
  `assertModuleGraph` lets only `:core:provider:koin` depend on it.
- A `:testing` module (e.g. `:core:books:testing`) is only ever a test dependency: `assertModuleGraph`
  fails on a production edge to one. See [Shared fakes](../testing/fakes-and-coroutines.md#shared-fakes).
- The native Android modules (`:android:*`) sit on top of the shared ones: nothing in `core`, `feature`,
  `ui` or `shared` depends on them, an `:android:feature:*` module never depends on another one, and
  none of them depends on `:shared`. Only `:androidApp` wires them in. Neither they nor `:androidApp`
  depend on a shared Compose UI module: there is none left, and the native screens draw with
  `android/designsystem`.
- The watch app (`:wearApp`) depends on `core` modules only, never on `:shared`, a feature or
  `:core:provider:{ads,billing,koin}`. See [The Wear OS app](wear-app.md). The same holds for `:watchShared`, the
  framework of [the Apple Watch app](watchos-app.md).
- Domain types a screen also draws, like `Theme`, `ContrastType`, `ReaderFont` and `ShareCardFont`, live in
  `core/model`, so every native UI reads the same values.

When two features need the same thing, it goes down, never sideways:

| Need | Where it goes | Example |
|---|---|---|
| Domain or data another feature reads | A `:core:*` module holding the `domain/` and `data/` layers; the feature keeps `presentation/` | `core/day_study`, `core/chapter_study`, `core/in_app_update`, `core/preferences/{theme_selection,material_you,study_suggestion}` |
| A string or composable two native screens show | the platform's design system (`android/designsystem`, the SwiftUI and React shared views) | the AI study states both studies show |
| A feature's screen drawn inside another's | Each native UI draws it in its own module: an `android/feature/*` module, a SwiftUI view, a React component, never a shared composable | the study card in Day, the series card in a book's page |

When a feature's domain moves to core, split its Koin module the same way: the core module keeps
the plain name (`dayStudyModule`) and the feature's presentation module takes a `feature` prefix
(`featureDayStudyModule`), as `profileModule` / `featureProfileModule` already did.

### Apple source sets

Every multiplatform module compiles for `iosArm64`, `iosSimulatorArm64` and `macosArm64` (the
`bibleplanner.kotlin.multiplatform` convention plugin adds them). Code for one Apple platform goes in
`iosMain` or `macosMain`; code that only needs Foundation, AVFoundation or another framework both have
goes in `appleMain`, which both depend on (`AppleLanguageProvider`, `AppleChapterAudioPlayer`,
`toNSData()`). A module whose build adds its own `dependsOn` edges turns off the default hierarchy, so
it wires `appleMain` and `macosMain` itself: macOS takes the `nonMobileMain` fallback where a module has
one, since the mobile SDK it replaces (AdMob) has no macOS artifact. `:core:provider:billing` is the exception:
RevenueCat's Kotlin SDK has no macOS artifact either, but the Mac App Store requires StoreKit, so its `macosMain`
sits on `MacStoreBilling`, which the Mac app implements in Swift over RevenueCat's Apple SDK.

A core module the Apple Watch app uses also compiles for watchOS, through one more plugin: see
[The Apple Watch app](watchos-app.md#giving-a-module-the-watch-targets).

### Within every `feature/` or `core/` module

```
src/commonMain/kotlin/.../
├── data/
│   ├── datasource/      # Local or remote data access
│   ├── dto/             # Raw data transfer objects (JSON parsing)
│   ├── mapper/          # DTO/Entity → Domain model mappers
│   └── repository/      # Repository implementations
├── di/                  # Koin module definition (one file per module)
├── domain/
│   ├── repository/      # Repository interfaces
│   └── usecase/         # Use case interfaces + impl/ subpackage
└── presentation/
    ├── viewmodel/       # ViewModel
    ├── model/           # UiState, UiEvent, UiAction
    └── mapper/          # Domain model → presentation model (if needed)
```

Everything under `data/` and `domain/usecase/impl/` is `internal`: the other modules reach it through the
interfaces of `domain/`, and the module's own Koin file, which sees `internal`, binds one to the other. A
class of those packages stays public only when something outside its module has to name it:

- another module's production code: a platform class an app wires (`ListeningServiceExtension`), or a
  piece several modules build on (`OfflineFirstSynchronizer`, `FreshSessionRunner`);
- a public signature that carries it out: the DTO a public data source returns;
- test support or a test of another module that needs what the real class does, not a fake of it
  (`MatchNamesUseCase`; see [Shared fakes](../testing/fakes-and-coroutines.md#shared-fakes)).

## Naming Conventions

| Artifact | Convention | Example |
|---|---|---|
| Use case interface | `VerbNoun` or `VerbNounUseCase` | `GetSelectedReadingPlanFlow` |
| Use case impl | Same name + suffix in `impl/` | `GetSelectedReadingPlanFlowUseCase` |
| Repository interface | `NounRepository` | `BooksRepository` |
| Repository impl | `NounRepositoryImpl` | `BooksRepositoryImpl` |
| ViewModel | `FeatureViewModel` | `DayViewModel` |
| UiState | `FeatureUiState` | `DayUiState` |
| UiEvent | `FeatureUiEvent` | `DayUiEvent` |
| UiAction | `FeatureUiAction` | `DayUiAction` |
| Koin module | `featureModule` (val) | `readingPlanModule` |
| Nav route | `FeatureNavRoute` | `DayNavRoute` |
| DTO | `NounDto` | `WeekPlanDto` |
| Entity | `NounEntity` | `BookEntity` |
| Mapper | `NounMapper` / `NounMapperImpl` | `ReadingPlanPreferenceMapper` |

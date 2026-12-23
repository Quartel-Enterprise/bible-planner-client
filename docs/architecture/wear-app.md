# The Wear OS app

`:wearApp` is the watch version of the Android app: a separate application module, on Wear Material 3, over the same
`core` modules. It keeps its own session, database and downloads, so it works with the phone off or out of reach.

## What it may depend on

Only `core` modules, and only the ones a watch screen uses. It never ships the ads, the store billing or a phone screen:
whether the account is Pro comes from the server. Two checks hold that:

- `assertModuleGraph` (root `build.gradle.kts`) refuses a direct dependency on `:shared`, a feature, `:android:*`,
  `:core:provider:ads`, `:core:provider:billing` (RevenueCat, on Android) or `:core:provider:koin`.
- `:wearApp:checkForbiddenDependencies` walks the whole release classpath, so an SDK that arrives through another
  module fails too, with the path that brought it. Every release build of `:wearApp` runs it, and so does `check`.

Its Koin graph is a list of its own, `wearModules`, not `CommonKoinUtils.modules`. `WearModulesTest` checks that
every class it builds through a constructor finds its dependencies. A definition written as a lambda behind an interface
(`single<SessionManager> { … }`) is out of its reach, so start the app after adding one.

The screens live in `wearApp`, not under `android/feature`: `androidApp` includes every module of that folder.

## Screens

The logic of each screen is a plain presenter in `:core:watch`, which both watch apps use: `uiState`, `uiAction` and
`onEvent`, in `commonMain`, with no Android or ViewModel type. `wearApp` wraps each one in a `ViewModel` only to give
it a scope that outlives the composition.

- **Home** is a vertical pager of two pages, Today and Episodes, switched with the crown. So the lists inside a page
  don't take the crown: a text too long for the screen, at a large font size, scrolls by touch.
- **The day** and **Day complete** are `WearRoute`s on top of it, dismissed by a swipe.

## Tile and complications

`TodayTileService` and `TodayComplicationService` (`wearApp/.../glance`) both draw what `WatchGlancePresenter` in
`:core:watch` answers, with the states of the Today page plus "Connect your account". "Mark as read" on the Tile marks
without opening the app: the id of the button carries the day drawn on it and the time of the drawing, the Tile handles
each id once, and the presenter ignores it when that day isn't the one to read anymore. `RefreshWearGlances` asks for a new drawing when the plan or the account changes.

The system also asks for both every hour, and at midnight, when today's reading changes with nothing in the app changing:
the Tile says its drawing is good until then, and the complications are asked for by `MidnightComplicationWorker`. If the
last sync is over 45 minutes old by then, `SyncStaleWatchData` asks for one. That is how a reading marked on the phone
reaches the watch face with the watch app closed.

Neither waits for the session to be renewed, which may take minutes on an old one without a connection, while the system
gives a Tile 10 seconds to answer: after a second, the account counts as connected.

## Marks and sync

A mark goes to the watch's database at once, online or not, and `ScheduleWatchSync` asks for a sync. On Wear OS it is a
unique `WorkManager` job that waits for the network, so a mark made offline goes up when it returns even with the app
closed. "Updated at" on the day's screen is the last sync that completed (`RefreshWatchData`).

`WearActivity` tells `AppForegroundStateHolder` when the app is on screen, as the phone does. That opens realtime, which
only runs in the foreground, and `KeepWatchSynced` asks for a sync, so a mark made on the phone shows when the watch
app is opened again. Nothing schedules a sync when the process starts: `WorkManager` may have started it to run one, and
the new request would replace it.

## Same application, own version code

The watch app has the phone's `applicationId` (`com.quare.bibleplanner`) and signing key. Google Play then treats both
as one listing, and the Wearable Data Layer lets them talk to each other. It is also the same Firebase app: the build
reads `androidApp/google-services.json`, so there is no second file to download or decode in CI.

Google Play takes each version code once per application, whatever the device. The watch's is **1,000,000 + the phone's**,
both from `version.xcconfig`. For example, with `versionName=2.17.0` and `versionCode=66` there:

| | `versionName` | `versionCode` |
|---|---|---|
| `androidApp` | 2.17.0 | 66 |
| `wearApp` | 2.17.0 | 1000066 |

The two can't meet before the phone's millionth build, and the watch's code tells which phone build it belongs to.

## Versions

- `minSdk` is 30 (Wear OS 3), from `android-wearMinSdk` in the version catalog. `targetSdk`, `compileSdk` and the JVM
  target are the phone's.
- Wear Compose has its own version, `androidx-wear-compose`: the Compose BOM doesn't include it. The rest of Compose
  comes from the BOM, as in every Android module.

## Building it

```bash
./scripts/heavy-check.sh ./gradlew :wearApp:assembleDebug
```

The `build` job of `build-and-test` assembles its release and runs its unit tests on every pull request.

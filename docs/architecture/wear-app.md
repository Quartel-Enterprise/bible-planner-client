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

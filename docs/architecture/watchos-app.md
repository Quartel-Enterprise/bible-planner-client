# The Apple Watch app

The Apple Watch app is drawn in SwiftUI over the same `core` modules as [the Wear OS app](wear-app.md), and works like
it: its own session, database and downloads, with the iPhone off or out of reach. This page covers its Kotlin side.

## The framework

`:watchShared` builds `WatchShared`, the framework the watch app links instead of the phone's `Shared`. `:shared` brings
every feature, AdMob and RevenueCat; this one takes only `core` modules. `assertModuleGraph` refuses `:shared`, a feature
or `:core:provider:{ads,billing,koin}` in it.

Swift starts it with `initializeKoinForWatch()`. Its Koin graph is `watchModules`, a list of its own, plus
`watchPlatformModule`, what only the watch binds. The app links no Firebase Analytics nor Crashlytics, so both services
are the silent ones, and remote config comes from the Supabase proxy, as on the web.

It sends no App Check token yet: `appCheckModule` alone binds the provider that has none. Before the app ships, Swift has
to give Kotlin the real one, as the iPhone app does, or the functions that enforce it refuse the watch.

`WatchModulesTest` checks on the JVM that every class `watchModules` builds through a constructor finds its
dependencies. A definition written as a lambda behind an interface is out of its reach, and so is a binding the watch lacks and the
JVM has, like the analytics service. Start the app after adding either.

## Giving a module the watch targets

Opt-in, only for a module the watch uses, on top of the usual plugin:

```kotlin
plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}
```

- Every module it depends on needs the plugin too, `commonTest`'s `:testing` fakes included (the watch test
  compilations resolve them), and every library has to publish `watchosArm64` and `watchosSimulatorArm64`.
- Code all Apple devices share stays in `appleMain`; the watch's own goes in `watchosMain`.
- A module that writes its own `dependsOn` edges turns off the default source set hierarchy. It then calls
  `dependWatchosMainOn(...)` (`build-logic`) with the source sets the watch builds on.
- `NSInteger` and `NSUInteger` are 32 bits on `watchosArm64` and 64 on every other Apple target. Shared Apple code converts
  them (`convert()`, `toLong()`) instead of assuming a width.

## The three slices

| Target | Architecture | Runs on |
|---|---|---|
| `watchosSimulatorArm64` | arm64 | The simulator |
| `watchosArm64` | arm64_32 | Watches before Series 9, and any watch on a system before watchOS 26 |
| `watchosDeviceArm64` | arm64 | Series 9, Ultra 2 and later, from watchOS 26 |

**The app can't go to the App Store yet.** Since April 2026 Apple only takes a watch app that includes
[64-bit support](https://developer.apple.com/news/?id=zt8rydnt), which is `watchosDeviceArm64`. supabase-kt 3.9.0,
`software.quare:connectivity` 1.3.0 and `software.quare:loadable` 1.2.0 don't publish it, so that target is off unless the
build asks for it:

```bash
./gradlew :watchShared:linkReleaseFrameworkWatchosDeviceArm64 -PwatchosDeviceArm64
```

Today it fails resolving those libraries. Once they publish the target
([supabase-kt's request](https://github.com/supabase/supabase-kt/issues/1471)), remove the property from
`WatchosTargets.kt` in `build-logic`.

## Building it

```bash
./scripts/heavy-check.sh ./gradlew :watchShared:linkDebugFrameworkWatchosSimulatorArm64
```

Only the link needs a Mac. The `watchos` job of `build-and-test` compiles the Kotlin of both slices on Linux, so a
missing or broken watch actual fails the pull request without waiting for a macOS runner.

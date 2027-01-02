# The Apple Watch app

The Apple Watch app is drawn in SwiftUI over the same `core` modules as [the Wear OS app](wear-app.md), and works like
it: its own session, database and downloads, with the iPhone off or out of reach.

## The framework

`:watchShared` builds `WatchShared`, the framework the watch app links instead of the phone's `Shared`. `:shared` brings
every feature, AdMob and RevenueCat; this one takes only `core` modules. `assertModuleGraph` refuses `:shared`, a feature
or `:core:provider:{ads,billing,koin}` in it.

Swift starts it with `initializeKoinForWatch(firebaseServices:)` (see App Check and [Analytics and errors](#analytics-and-errors)
below). Its Koin graph is `watchModules`, a list of its own, plus `watchPlatformModule`, what only the watch binds, and
`createWatchReportingModule`, what only a build with the watch's Firebase file has. Remote config comes from the Supabase
proxy, as on the web.

**App Check.** The functions that answer only the genuine app, the episodes' among them, need a Firebase App Check token.
`WatchAppCheckTokenProvider` gives Kotlin one from DeviceCheck, as the iPhone app does. The
watch is an app of its own in Firebase, by its bundle id, with its own gitignored `iosApp/watchApp/GoogleService-Info.plist`.
The release writes it from the `WATCH_GOOGLE_SERVICE_INFO_PLIST` secret. Without that file, as in the CI's builds, Firebase
stays off, no token is sent, and the episodes show "Try again". A Debug build sends the fixed debug token of `local.properties`,
as the iPhone's does, once that token is registered with the watch's Firebase app too:
`scripts/setup-local-app-check.sh` downloads the file and registers the token.

`WatchModulesTest` checks on the JVM that every class `watchModules` builds through a constructor finds its
dependencies. A definition written as a lambda behind an interface is out of its reach, and so is a binding the watch lacks and the
JVM has, like the analytics service. Start the app after adding either.

## Analytics and errors

Both are off in a build without `iosApp/watchApp/GoogleService-Info.plist`, as on CI, and in a store screenshots launch.

- **Events** go to GA4 by its Measurement Protocol, with the code the Windows app uses
  (`:core:provider:measurement_protocol`): Google's Analytics SDK has no watchOS version, its binary included. They go to the
  data stream Windows' go to, told apart by the `platform = watchos` user property, with the `is_tester` one the iPhone sets.
  The keys, `GA_MEASUREMENT_ID` and `GA_MEASUREMENT_API_SECRET` of `local.properties`, are compiled into `WatchShared`
  alone. As on the iPhone, a Debug build sends them too. An event that doesn't go out, for lack of a network, waits in memory,
  in order, for up to the 72 hours GA4 takes it for: it is lost only if the system ends the app before.
  One whose answer was lost after GA4 got it counts twice.
- **Errors** go to Firebase Crashlytics, in the watch's own Firebase app, from a Release build only, as the iPhone's: what the
  shared code logs as an error with its exception, as a non-fatal, and an unhandled Kotlin exception, as a crash. Both are
  sent when the app starts again, as on the iPhone.
- **What Crashlytics misses.** On watchOS it
  [records no signal nor Mach exception](https://github.com/firebase/firebase-ios-sdk#additional-crashlytics-notes-for-watchos),
  so a crash of Swift code (a forced `nil`, a `fatalError`, one inside SwiftUI) or an app the system ended never reaches it.
  Xcode's Organizer lists the crashes of people who share theirs with developers. Firebase supports watchOS by its
  community, not officially.

To see it work, filter the console by the app's process: each event logs `Sent the event <name>`, or that it wasn't sent.
Launched with `-FIRDebugEnabled`, Crashlytics logs what it records and sends.

## Listening

The player is the phone's, from `:core:chapter_listening`, and so are [Wear OS's rules](wear-app.md#listening) for the
day's reading, Pro and the stored audio. What is the Apple Watch's own is the audio session:

- **It is long-form audio**, the only kind that goes on playing with the wrist down, with `audio` in the watch app's
  `UIBackgroundModes`. The system activates it asynchronously: it takes the headphones nearby or shows its own list, which
  also has the speaker on the watches that can play on it.
- **`WatchosAudioSession` is that session**, shared by the player and by `WatchosAudioOutput`, which answers the screens
  whether there is something to play on. A screen that waits for the output therefore asks for the headphones when it
  opens, and the button that connects them asks again. The session is given back once no screen and no player needs it.
- **After a call or lost headphones** the session has to be activated again, so `requestActivation()` refuses, the player
  stays paused, and it is told to play once the system answers.

`iosAndWatchosMain` in `:core:chapter_listening` holds what the iPhone's session and this one have in common: how a call
and lost headphones are reported, and the Now Playing picture. The Mac has no audio session.

The screens differ from Wear OS's where the system does. The players look like the system's own: the button at the top right
opens the options (`WatchPlayerOptions`), a sheet that the crown scrolls, and the next chapter or episode is in it. On the
player the crown is the system's volume control, which takes it back when the sheet closes and after the finger scrolls a
long verse (from watchOS 11, which tells when a scroll ends). watchOS gives an app no list of outputs once it plays on one,
so the output in the options opens the system's player (`NowPlayingView`), which has it. The account's limit and the Pro
passage have no button, since the watch can't bring the iPhone to the front: they say where the subscription is made.
Leaving the player doesn't stop it: the system's Now Playing controls it too.

**Going back to the player.** Outside the app the system does what [Wear OS's Ongoing Activity](wear-app.md#going-back-to-the-player)
does: Now Playing shows the session the app publishes, chapter or episode, with its controls. Inside, `WatchNowPlayingButton`
takes the place of the first line of Today and Episodes, with Wear OS's presenter and rules. It is hardly taller than that
line, and goes into the gap under the clock: on a 42 mm watch a taller one makes the page scroll, and the crown then scrolls
it instead of changing the page. The home follows the presenter itself, without a `WatchPresenterView`: the pages don't wait
for it, and nothing is followed in the background, where the audio goes on.

A pull request that adds a screen binds what only it needs, and adds its presenter to the ones `WatchModulesTest` reads.

## Episodes

The same player plays the books' episodes, with [Wear OS's rules](wear-app.md#episodes). A locked episode says where the
subscription is made and has no button. When an episode ends with the wrist down, `KeepWatchosAwake` holds the app running for the
countdown to the next one.

The covers follow Wear OS's rules too. `WatchCover` downloads them, and the system's `URLCache` keeps
them. watchOS opens no WebP, the format of the server's pictures, so `WatchWebpDecoder` does it with `libwebp`. The system's
Now Playing goes without the picture for that reason.

## The Xcode targets

Both are in `iosApp/iosApp.xcodeproj`, for watchOS 10 and later:

| Target | Folder | Bundle id |
|---|---|---|
| `watchApp` | `iosApp/watchApp` | `com.quare.bibleplanner.BiblePlanner.watchkitapp` |
| `watchWidgets`, its complications and Smart Stack widget | `iosApp/watchWidgets` | `com.quare.bibleplanner.BiblePlanner.watchkitapp.widgets` |

A build phase of `watchApp` builds `WatchShared` with Gradle, as the iPhone app's does with `Shared`. The widgets link
no Kotlin: an extension gets little memory, and the app hands them what they draw.

Both targets name the App Group `group.com.quare.bibleplanner.BiblePlanner$(TEAM_ID).watchkitapp` in their entitlements
and their `Info.plist`, `TEAM_ID` being empty unless `Config.xcconfig` sets it, as in the bundle ids. It has to
exist in the Apple Developer account, and be in both provisioning profiles, before a signed build. Unsigned, there is no
shared folder, and the widgets keep asking to connect the account.

**The iPhone app carries the watch app**: `iosApp` depends on `watchApp` and copies it into its own bundle, in the
**Embed Watch Content** phase. So every build of the iPhone app builds the watch's too, and every iPhone release ships it.
The `ios build` lane signs each target with a profile of its own, the four of `IOS_BUNDLE_IDS` (`fastlane/Fastfile`), and
`fastlane/Matchfile` lists the same ids: a target with no profile fails the export, the iPhone app with it.

## Screens

Each screen draws a presenter of `:core:watch`, the one [Wear OS](wear-app.md#screens) draws. `WatchScreens` builds it
with a scope of its own, and `WatchPresenterView` keeps it while the screen is on the stack, mirrors its state for
SwiftUI and ends it when the screen leaves.

- **Connect** is all there is without an account: `WatchAccountView` shows `WatchConnectPresenter`'s state until someone is
  signed in (see [The account](#the-account)).
- **Home** is a vertical `TabView` of two pages, Today and Episodes. The crown scrolls a text too long for the page, then
  changes the page.
- **The day** and **the reader** are pushed on the home's `NavigationStack`. The day's next chapter takes the place of the
  one that was read, so going back leads to where the reading was opened from. The text and its downloads follow
  [Wear OS's rules](wear-app.md#the-text-of-the-chapters), and so does the font, which here is the iPhone app's own file.
- **The Bible versions** open from the version under the reader's title, from the page that says the chapter has no
  connection or couldn't be loaded, and from the end of the day. The list, the pick and "Sync across devices" follow
  [Wear OS's rules](wear-app.md#the-text-of-the-chapters).
- **The player** is pushed too, from Today for the day's whole reading or from the reader for one chapter (see
  [Listening](#listening)). So are the episodes' list and player, and the passage an episode talks about, which is text only.
- **Day complete** covers the whole screen for a moment.

The app's text is in `iosApp/watchApp/{en,pt-BR,es}.lproj`, read through the iPhone app's `NativeLocalization`, which picks the
language the way Kotlin does for the books' names. `scripts/check_ios_translations.py` checks the tables
of both apps and of the widgets.

## The account

The watch connects, keeps and ends its session as [the Wear OS app](wear-app.md#the-account) does, with the same presenter
and use cases. What changes is the channel to the paired phone, WatchConnectivity:

1. `RequestIphoneApproval` sends the code to the iPhone with `PairedIphone`, the watch's side of the only `WCSession` an app
   has. The keys of the messages are in `PairedAppleWatchMessage` (`core/watch_link`), which both apps read.
2. iOS starts the iPhone app in the background to answer. `PairedAppleWatchListener` (`:shared`) answers with
   `AnswerPairedWatch`, as Android does: it approves the code with the iPhone's account and posts the notice that a watch
   was connected. It asks nothing: the system only delivers a message
   between an app and its own watch app. An iPad pairs with no watch, so it doesn't listen.
3. The watch polls the server and gets its own session. Tokens never go through WatchConnectivity.

**A test account.** As on [Wear OS](wear-app.md#the-account), a Debug build made with `DEV_SIGN_IN_SECRET` lists the
test accounts on Connect, and signs in to the one named by the `-TestAccount free|pro` launch argument. The secret is
the `DevSignInSecret` key of the built `Info.plist`, which `scripts/add-dev-sign-in-secret.sh` writes in the watch
app's "Add debug secrets" build phase, in Debug only, and `watchPlatformModule` reads.

**Opening something on the iPhone.** watchOS brings nothing to the front of the iPhone. `OpenOnIphone` sends the link Wear OS
opens, the iPhone app goes to that screen in the background, and the watch asks the person to open the app there. The
sign-in and the App Store page are left out of it: the watch says what to do on the iPhone and offers to try again.

## Marks and sync

A mark goes to the watch's database at once, and `WatchSyncScheduler` syncs it, waiting for the network and trying again
after a failure. watchOS has no job that waits for the network with the app closed, as `WorkManager` does on Wear OS. So
when the app leaves the screen with a sync pending, `WatchBackgroundSync` asks the system for a background refresh. The
system grants few of them, and mostly to an app with a complication on the watch face: without one, the marks go up the
next time the app opens. While one of its widgets shows someone's reading, it also asks for a refresh every hour, which brings what was
read on another device.

`WatchApp` tells `AppForegroundStateHolder` when the app is on screen, which opens realtime and asks for a sync, as on
Wear OS.

## The widgets

`TodayWidget` is the Smart Stack's widget and every complication: the rectangular one, which the Smart Stack draws with the
"Mark as read" button, the circular and corner ones, with the day's number inside the plan's progress, and the inline one.
Without an account the small ones show the app's icon.

- **What they draw.** `WatchGlanceTimelinePresenter` in `:core:watch` answers today and the six days after it, as if
  nothing else were read, because today's reading changes at midnight with the app closed (`TodayReadingDaysMapper` in
  `:core:today_reading`, which the phones share). `WatchGlancePublisher` turns it
  into text and writes it through `GlanceStore` to a file in the App Group, whenever the plan or the account changes and
  after each background refresh. It asks for new timelines only when
  the file changed, since the system grants few a day, and each time the app is on screen, when they cost nothing.
- **Marking.** `MarkReadingIntent` runs in the app's process, started in the background if needed, because only the app has
  the database. watchOS 27 has a property for it. Before that, conforming to `ForegroundContinuableIntent` is what
  does it, and the app never comes to the front.

The files in `iosApp/watchWidgets/Shared` belong to both targets.

## Giving a module the watch targets

Opt-in, only for a module the watch uses, on top of the usual plugin:

```kotlin
plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.multiplatformWatchos)
}
```

- Every module it depends on needs the plugin too, `commonTest`'s `:testing` fakes included (the watch test
  compilations resolve them), and every library has to publish [the three slices](#the-three-slices).
- Code all Apple devices share stays in `appleMain`; the watch's own goes in `watchosMain`.
- A module that writes its own `dependsOn` edges turns off the default source set hierarchy. It then calls
  `dependWatchosMainOn(...)` (`build-logic`) with the source sets the watch builds on.
- `NSInteger` and `NSUInteger` are 32 bits on `watchosArm64` and 64 on every other Apple target. Shared Apple code converts
  them (`convert()`, `toLong()`) instead of assuming a width, and the declaration that names one opts in to `UnsafeNumber`:
  see [Shared source sets](../code-quality.md#shared-source-sets), and run
  `./scripts/heavy-check.sh ./gradlew :<module>:compileSharedSourceSets`.

## The three slices

| Target | Architecture | Runs on |
|---|---|---|
| `watchosSimulatorArm64` | arm64 | The simulator |
| `watchosArm64` | arm64_32 | Watches before Series 9, and any watch on a system before watchOS 26 |
| `watchosDeviceArm64` | arm64 | Series 9, Ultra 2 and later, from watchOS 26 |

Every build has the three. Since April 2026 Apple only takes a watch app that includes
[64-bit support](https://developer.apple.com/news/?id=zt8rydnt), which is `watchosDeviceArm64`, and `watchosArm64` stays for
the older watches: `ARCHS[sdk=watchos*]` of both Xcode targets names the two.

supabase-kt doesn't publish `watchosDeviceArm64` yet, so the root `build.gradle.kts` swaps it for
[a fork](https://github.com/Quartel-Enterprise/supabase-kt-watchos64) with the same sources plus that target, only in the
watch's compilations: every other platform keeps the official library. The catalog keeps the official coordinates, and
the fork goes away once an official release has the target (see `supabase` in the `bump-versions` skill).

[Apple Watch](../release-process.md#apple-watch) has every step left before the first release, and what to try on a real watch.

## Building it

```bash
./scripts/heavy-check.sh ./gradlew :watchShared:linkDebugFrameworkWatchosSimulatorArm64
```

The whole app, unsigned, for the simulator (`'generic/platform=watchOS'` for a watch):

```bash
./scripts/heavy-check.sh xcodebuild -project iosApp/iosApp.xcodeproj -scheme watchApp -configuration Debug \
  -destination 'generic/platform=watchOS Simulator' -derivedDataPath iosApp/build/DerivedData \
  CODE_SIGNING_ALLOWED=NO build
```

It builds without a watchOS simulator installed. Running it needs one: Xcode › Settings › Components.

`ios-app`'s `watch-app` job runs that build on a pull request labeled `run-apple-builds` that reaches the watch app
(see [CI](../ci.md#what-a-change-reaches)); on `main`, `xcode-build` builds the watch app inside the iPhone's. For the Kotlin alone, only the link needs a Mac. The `watchos` job of `build-and-test` compiles the Kotlin of the three slices on Linux, so a
missing or broken watch actual fails the pull request without waiting for a macOS runner. The same Gradle run compiles the
[shared source sets](../code-quality.md#shared-source-sets) of the modules the framework is made of.

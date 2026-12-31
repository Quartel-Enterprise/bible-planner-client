# Getting started

## Prerequisites

- JDK 21 or higher
- Android Studio or IntelliJ IDEA
- Android SDK, for Android development
- Xcode 27.3 or later (macOS only), for iOS and macOS development: the Swift code uses the iOS 27.1 and macOS 27.3 SDKs
- Node.js 18 or higher, for the copied-code check (`./scripts/cpd.sh`); 22.12 or higher for the React web app

## Local configuration

Three files the app needs are kept out of the repository because they carry credentials. Ask a
maintainer for them before the first build:

| File | What it carries |
|---|---|
| `local.properties` | The Android SDK path plus every secret the app reads: Supabase, RevenueCat, the donation keys, the App Check debug token, the GA4 stream of the Windows and Apple Watch apps, and the Windows app's Sentry DSN. |
| `androidApp/google-services.json` | Firebase for Android, the watch app included — Crashlytics, Analytics and Remote Config. |
| `iosApp/iosApp/GoogleService-Info.plist` | The same, for iOS. |
| `iosApp/macosApp/GoogleService-Info.plist` | Firebase for the native Mac app, the iOS app's Firebase app (the Mac shares its bundle id): Crashlytics, Analytics, Remote Config and App Check. Without it the Mac app runs with the first two off, reads remote config from the Supabase proxy and sends no App Check token, so episodes don't load. `scripts/setup-local-app-check.sh` downloads it. |
| `iosApp/watchApp/GoogleService-Info.plist` | App Check and Crashlytics for the Apple Watch app, from a Firebase app of its own. Without it the watch sends no token, so its episodes don't load, and no event nor error either. |

The keys in `local.properties` reach the code through BuildKonfig. A missing one is a warning at
configuration time, not an error: it compiles to an empty string, and the feature that needs it
fails at runtime instead of failing the build.

### Register your debug SHA-1, or Remote Config stays silent (Android)

The Firebase Android API key is restricted to a list of package name + SHA-1 certificate fingerprint
pairs. A debug build signed with a keystore that is not on that list is rejected by Firebase
Installations, and without an installation token **Remote Config never fetches**.

Nothing crashes when that happens, which is what makes it hard to spot. Every key falls back to its
in-app default — `false` for booleans — so the app is merely, quietly wrong: the profile screen
loses the donation card and the Instagram link, and its first section reads "Pro" instead of
"Pro & Support". It reads like intended behaviour rather than a broken setup.

Two warnings in logcat right after launch confirm it:

```text
W/Firebase-Installations       "reason": "API_KEY_ANDROID_APP_BLOCKED"
W/AndroidRemoteConfigService   Failed to fetch the remote config (last fetch status: FAILURE). […]
```

To get unblocked, print your fingerprint and take the `SHA1` line of the `debug` variant:

```shell
./gradlew :androidApp:signingReport
```

Then ask a maintainer to add it, with the app's package name, to the Android restrictions of the
Firebase project's Android API key (Google Cloud console → APIs & Services → Credentials). This
needs access to the Cloud project, so you cannot do it yourself, and it takes up to five minutes to
propagate. Every developer needs their own machine's fingerprint on that list.

To verify afterwards, relaunch the app: both warnings disappear, and the config the device actually
activated lands in `files/frc_<app id>_firebase_activate.json` inside the app's private storage
(`adb shell run-as <package> ls files/`).

### Register your App Check debug token, or edge functions are refused (Android, iOS, macOS, web, Windows, agent CLI)

Every Supabase edge function call carries three headers, added in one place (`EdgeFunctionHeaders`
in `core/provider/supabase`): `x-firebase-appcheck` (a Firebase App Check token, left out when the
platform can't get one), `x-app-version` (the app's `versionName`) and `x-app-platform` (`android`,
`ios`, `macos`, `web` or `desktop`; `wearos` and `watchos` are for the upcoming watch apps). A release build gets its token from Play Integrity (Android)
or DeviceCheck (iOS, macOS); a debug build isn't attested by Google or Apple, so it uses App Check's
debug provider, and Firebase accepts its token only once it is registered.

The `get-episode-access` function already requires the token: until yours is registered every
episode, free episode 0 included, fails with "Couldn't verify this copy of the app". The other
functions only log it for now, but as the backend enforces them one by one (for app versions from
`APP_CHECK_MIN_ENFORCED_VERSION` on; the JVM desktop app is always exempt), an unregistered debug build is refused by each of them
too: studies, the chat, chapter audio and the rest.

Set it all up with one command, run from the checkout (needs `firebase login` and `gcloud auth login`
with an account that manages the project's App Check and can read its API keys):

```shell
scripts/setup-local-app-check.sh
```

It puts a token in `local.properties` when there is none, downloads the gitignored Firebase config
files a fresh checkout lacks, the Mac's `iosApp/macosApp/GoogleService-Info.plist` included (without
it the Mac app runs with Firebase off, so it sends no App Check token and every episode fails with
"Couldn't verify this copy of the app"), puts the Windows Firebase app's id and API key in `local.properties` when they are missing, and registers the token
with the Android, iOS, macOS, Apple Watch, web and Windows Firebase apps, skipping those that already have it under the
name `local-<hash>`. A step that
fails doesn't stop the others. Run it again any time, then rebuild and restart `npm run dev`. When
App Check refuses an episode request, the app's log says so and names the script, and so does the web console on the dev server.

The rest of this section is what the script does by hand.

Use the team's fixed debug token, so every emulator, simulator and install sends the same one and
nothing needs registering again: the skills create a fresh emulator per task. It is the
`APP_CHECK_DEBUG_TOKEN` key of `local.properties` (which `start-task` copies into each worktree):

```text
APP_CHECK_DEBUG_TOKEN=<a UUID v4>
```

The Android debug build reads it at build time, and the iOS, Mac and Apple Watch Debug builds get it from
`scripts/add-app-check-debug-token.sh`, which their "Add debug secrets" build phase ("Add App Check debug token" on
the watch) runs to write it into the built `Info.plist`. An
`APP_CHECK_DEBUG_TOKEN` environment variable overrides it (for CI). Release builds never carry it. To
start one, generate a UUID (`uuidgen | tr 'A-Z' 'a-z'`) and register it once per Firebase app (the
Android, iOS and macOS, and Apple Watch apps) in the Firebase console: App Check → Apps → the app's ⋮ menu → Manage
debug tokens. Then rebuild.

Without the key, the debug provider makes a token per install and prints it once:

```text
D/com.google.firebase.appcheck.debug.internal.DebugAppCheckProvider  Enter this debug secret into the allow list in the Firebase Console for your project: <token>
```

On iOS and macOS it is printed in the Xcode console as `[AppCheckCore][I-GAC004001] App Check debug
token: '<token>'`. Each one has to be registered as above before the edge functions accept it.

Firebase has no App Check for Windows nor for the JVM, so a development build of the Windows app and the
[agent CLI](agent-cli.md) trade the same token themselves, as the "Bible Planner Windows" Firebase app (register it
there too). They take that app's id and an API key that may only call the App Check API from `local.properties`
(`scripts/agent-cli.sh` reads them when a session starts, and an environment variable of the same name overrides each).
The script above writes both; without them the Episodes tab says it couldn't verify the app, and the agent CLI's
episodes fail the same way:

```text
APP_CHECK_WINDOWS_APP_ID=<the Firebase app's id>
APP_CHECK_WINDOWS_API_KEY=<the API key>
```

The React web app gets its token from reCAPTCHA Enterprise (`web/src/bridge/appCheck.ts`), whose key
allows only the published domains and `localhost`. reCAPTCHA can't attest a dev page well enough,
so `npm run dev` uses the debug provider with the `APP_CHECK_DEBUG_TOKEN` of `local.properties`
(register it for the "Bible Planner Web" Firebase app too). `VITE_APPCHECK_DEBUG_TOKEN`, in the
shell or in `web/.env.development.local` (gitignored, never read by a production build), overrides
it: with the team's token, or with `true`, which has the SDK make a token and print it once in the
browser console (`App Check debug token: <token>`). A production build ignores both. App Check
starts on the first edge function call, so a page that makes none loads no reCAPTCHA.
Without it, or when App Check can't get a token, the calls go out without one.

### Test accounts

To try what needs an account, or Pro, without going through Google's or Apple's page, a debug build signs in to one of
two test accounts: `free`, and `pro`, which has a promotional entitlement in RevenueCat. They are real accounts of the
production backend, so what they do counts: a study spends the free account's quota (the `reset_*_quota.py` scripts of
the admin repo give it back).

It needs the `DEV_SIGN_IN_SECRET` key of `local.properties` (which `start-task` copies into each worktree), the same
value as the secret of that name in Supabase:

```text
DEV_SIGN_IN_SECRET=<the secret>
```

Keep the secret to letters and digits (it is 64 hexadecimal ones): the Android build writes it into a string resource
as it is, and the Apple builds into their Info.plist.

Without it, or in a release build, nothing offers the test accounts. Only a debug build made on a machine that has
the key carries the secret, as it carries the App Check debug token: a release build never does, and the builds of CI
have no such key. So don't hand a debug build of yours to someone else. The login by email and password stays off on
the backend, so this opens nothing to the people who use the app. How the backend answers is in the `dev-sign-in`
function's README, in the `bible-planner-api` repo.

Where a debug build has the key, the login offers a **Test account** button for each of the two, and the app can
start already signed in:

| Where | The login's buttons | Starting signed in |
| --- | --- | --- |
| Android | yes | `adb -s <device> shell am start -n com.quare.bibleplanner/.MainActivity --es test_account pro` |
| iOS and iPadOS | yes | `xcrun simctl launch <simulator> com.quare.bibleplanner.BiblePlanner -TestAccount pro` |
| Mac | yes | `open -n iosApp/build/DerivedData/Build/Products/Debug/BiblePlanner.app --args -TestAccount pro`, for a person at the Mac. A session that looks at the app starts a copy of its own instead: `scripts/mac-app-driver/mac.sh launch pro` ([the Mac app driver](mac-app-driver.md)) |
| Wear OS | yes, on Connect | `adb -s <device> shell am start -n com.quare.bibleplanner/com.quare.bibleplanner.wear.WearActivity --es test_account pro` |
| Apple Watch | yes, on Connect | `xcrun simctl launch <simulator> com.quare.bibleplanner.BiblePlanner.watchkitapp -TestAccount pro` |
| Web | yes, on the dev server (`npm run dev`), which alone gets the key: no build does. A `VITE_DEV_SIGN_IN_SECRET` in `web/.env.development.local` or the shell overrides it. The server hands the key to the page it serves, so don't open it to the network (`vite --host`) | open `http://localhost:5173/?test_account=pro`: the page takes the parameter out of its address |
| [Agent CLI](agent-cli.md) | no screen | `sign-in free`, `sign-in pro`: `scripts/agent-cli.sh` hands the key to the session it starts, and a `DEV_SIGN_IN_SECRET` environment variable overrides it |
| [Windows](architecture/windows-app.md#signing-in) | yes, in a run from the checkout | start the app with the `BIBLE_PLANNER_TEST_ACCOUNT` environment variable set to `free` or `pro` |

An app that already has an account signed in ignores the account its launch names: sign out first. The other apps
don't offer it yet. The iOS app's bundle id ends with the `TEAM_ID` of `iosApp/Configuration/Config.xcconfig` when
one is set there.

The Apple apps find the secret in the `DevSignInSecret` key of their built Info.plist, which
`scripts/add-dev-sign-in-secret.sh` writes in the "Add debug secrets" build phase of a Debug build only, next to the
App Check debug token. Both go through `scripts/add-debug-plist-secret.sh`, which removes a key an earlier build left
in any other configuration.

Where the login offers the test accounts, the Android app's Profile, once signed in, also ends in a **Developer** section whose
**Debug** row opens the debug screen (`TesterToolsNavRoute`, `feature/tester_tools`). It shows the free allowances of
the test account signed in (day study, chapter study, chapter listening, chat, and the studies a rewarded video
unlocks), and clears or spends each one through the `tester-actions` function of the `bible-planner-api` repo, which
writes the ledgers the real functions count. So what follows (the unlock offer, the rewarded video, the paywall) is
the real thing. Clearing a study allowance locks again the studies the account had opened, on the server and in the copies this device
keeps; a chapter already listened to today still plays on this device until tomorrow. A Pro account's
allowances are read by nothing, so the screen only changes them on the free one. The [agent CLI](agent-cli.md) drives
the same screen: `open TesterToolsNavRoute`, then `event OnExhaustClick '{"quota": "CHAT"}'`.

## Build and run the Android app

Use the run configuration in your IDE's run widget, or build it from the terminal:

- on macOS/Linux
  ```shell
  ./gradlew :androidApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :androidApp:assembleDebug
  ```

## Build and run the React web app

The React app in [/web](../web) is the web UI (see
[native UI migration](architecture/native-ui-migration.md#the-react-web-app)). It shows the Plans
and Books tabs for now. It imports the shared Kotlin code as a JS library, so build that first, then
install and start Vite:

```shell
./gradlew :webBridge:jsBrowserProductionLibraryDistribution   # or: npm run shared, from web/
cd web
npm ci
npm run dev
```

Then open the address Vite prints (http://localhost:5173). Rebuild the library after a Kotlin
change and restart `npm run dev`; `npm install` isn't needed again, since `node_modules` links to
the library's build folder. That link is only rewritten by an install: a checkout installed while `:shared` built
the library points at its old folder, and Vite and Vitest stop there asking for `npm ci`. The other scripts are the checks CI runs: `npm run lint`,
`npm run typecheck`, `npm test` (Vitest) and `npm run build`.

The public website is the React app's production build. `./scripts/build_web_site.sh` builds it
into `web/dist`, with the keys from `local.properties`; the `web-site` workflow builds it
with the production keys a browser may see and uploads it as an artifact (see [CI](ci.md#react-web-app)).

## Build and run the iOS app

Use the run configuration in your IDE's run widget, or open [/iosApp](../iosApp) in Xcode and run it
from there.

## Run the macOS app

The native macOS app (see [the macOS app](architecture/native-ui-migration.md#the-macos-app)) is the
`macosApp` target of `iosApp/iosApp.xcodeproj`, on an Apple silicon Mac with macOS 15 or later. Open the
project in Xcode, pick the `macosApp` scheme and "My Mac", and run: its "Compile Kotlin Framework" phase
builds the `Shared` framework for `macosArm64` first, as the iOS target does for the simulator. Its
`GoogleService-Info.plist` (gitignored, in `iosApp/macosApp`, downloaded by `scripts/setup-local-app-check.sh`)
is needed for episodes: without it the app skips Firebase, so it sends no App Check token and `get-episode-access`
refuses it, crash reporting and analytics stay off, remote config comes from the Supabase proxy, and the "Upload
Crashlytics dSYMs" phase skips the upload. It signs with the team's
"Apple Development" identity and the Sign in with Apple entitlement, so running it needs an Xcode account
in that team. Without one, override `CODE_SIGN_IDENTITY` to `-` (ad hoc) and clear `CODE_SIGN_ENTITLEMENTS`
locally, without committing it: the app then runs, but signing in to it doesn't work.

An app launched from a command line build keeps running after the command returns. Build it into the
checkout (`xcodebuild -derivedDataPath iosApp/build/DerivedData`, which git ignores), then
`scripts/close-task-apps.sh` quits the ones launched from the checkout it is run in, and `--all` those of
every worktree too; `--dry-run` only lists them. A build in Xcode's default `~/Library/Developer` is not
the checkout's, so the script leaves it running.

To look at that build without taking the mouse or the screen, `scripts/mac-app-driver/mac.sh` makes copies of it,
signed out or in a test account, and reads, presses and photographs them from inside the app: see
[the Mac app driver](mac-app-driver.md).

The klibs compile on Linux too (`./gradlew :shared:compileKotlinMacosArm64`), which catches a missing
or broken macOS actual without a Mac; only the link and the Swift build need Xcode.

## Next steps

- [Architecture guide](ai_agents.md) — the conventions every module follows, and the checklist a new
  feature goes through.
- [Code quality](code-quality.md) — the ktlint setup, the copied-code check, and how to run exactly what CI runs.
- [Testing](testing/README.md) — what is tested, and how the suites are organised.
- [Performance](performance.md) — the Baseline Profile the Android app ships, and the macrobenchmarks
  that measure the critical journeys on a device.

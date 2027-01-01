# Store listing screenshots

The screenshots on the Google Play and App Store listings are **generated, not taken by hand**. Each one is a real
screen of the app, laid out in the listing art's design: the logo's blue, a short title, the device with the screen in
it, a part of that screen drawn larger, and the plan's dashed line running on from one image to the next, in the
listing's three languages (`en-US`, `pt-BR`, `es`). None of the listing images is
versioned: every run rebuilds them from source. The same captures also make the [README's opening image](#the-readme-image),
which *is* committed.

Like Blitz Split's, the art is drawn in two halves:

- **The captures** are bare screens, with no frame and no words, one PNG per device slot, language and screen. They
  come from where the app really draws them:
  - **App Store**: the SwiftUI app, launched seeded on the iOS simulator by a UI test, every screen of
    `scripts/store-screenshots/screens.tsv` ([SwiftUI captures](#swiftui-captures)). It **needs a Mac with Xcode**.
  - **Mac App Store**: the Mac app's window, launched with the same seed and photographed with `screencapture`
    ([Mac captures](#mac-captures)), on a Mac with a Retina display.
  - **Google Play**: the native Android screens, drawn bare under Robolectric in each native module's unit tests
    ([Play captures of a native screen](#play-captures-of-a-native-screen)), on any machine. The watch's go to the
    listing as they are ([Wear OS captures](#wear-os-captures)).
  - **Apple Watch**: the watch app, seeded, on a watchOS simulator ([Apple Watch captures](#apple-watch-captures)). They
    go to the App Store with the iPhone's, as they are.
- **The art**: `scripts/store-screenshots/listing-art/compose.mjs` lays every capture out in a headless Chrome, with
  the words of `listing-art/copy.tsv` ([The listing art](#the-listing-art)), for both stores. There is no other
  drawing of the frames: the Kotlin framing both stores used before is gone.

`scripts/store-screenshots/locales.tsv` is the only list of the listing's languages: the captures, the art and the
staging all read it, with the store locales each language is staged under.

The listings' words are versioned instead of generated — see
[Store listing metadata](store-listing-metadata.md).

## Regenerating locally

```bash
./scripts/store-screenshots/listing-art/frame-app-store.sh  # the SwiftUI captures, the art and the staging, needs a Mac
./scripts/store-screenshots/listing-art/frame-mac.sh        # the Mac's window, its art and its staging, needs a Mac
./scripts/store-screenshots/listing-art/frame-play.sh       # Play's captures, art and staging, any machine with the covers
```

`frame-app-store.sh` takes the [SwiftUI captures](#swiftui-captures) (`capture-ios.sh`, for the languages of
`ART_LOCALES`; `SKIP_IOS_CAPTURES=true` draws the ones already in `build/`), draws the five App Store devices with `compose.mjs`
into `store_listings/listing-art/<device>/<tag>/<file>.png`, and stages them for `deliver` with
`listing-art/stage-app-store.mjs` in `fastlane/screenshots/<locale>/<file>_<device>.png`, flat per locale, each
language under every App Store locale of its row of `locales.tsv` (Spanish under `es-MX` and `es-ES`). `deliver`
infers the device from the image's size, so the suffix only keeps one screen's images apart. Both folders are
git-ignored; regenerate as often as you like.

A quick look at a few: `ART_LOCALES=en-US` narrows the drawing and the staging to some languages, `ART_STORE=app-store`,
`ART_STORE=mac` or `ART_STORE=play` the drawing to one store's devices, and `ART_DEVICES` to some devices by name
(`node scripts/store-screenshots/listing-art/compose.mjs` on its own draws every device that has captures).

`frame-play.sh` does the same for Google Play: it wipes `build/outputs/play-art-captures/`, draws the
[Play captures](#play-captures-of-a-native-screen) (`./gradlew capturePlayArt -PplayArt`; `SKIP_PLAY_CAPTURES=true`
draws the ones already there), draws Play's three devices with `ART_STORE=play node compose.mjs` and the
[feature graphic](#the-search-and-header-images) with `search-art.mjs`, and stages them, with the watch's captures, with
`listing-art/stage-play.mjs` in `fastlane/metadata/android/<locale>/images/{phoneScreenshots,sevenInchScreenshots,tenInchScreenshots,wearScreenshots}/<file>.png`,
each language under every Play locale of its row of `locales.tsv` (`es` under `es-419`, `es-ES` and `es-US`). It
replaces each locale's `images/` folder whole and leaves the versioned listing words beside it alone. Play sorts a
shelf by file name, so the `01_`… prefix is the order there too.

Both staging scripts check everything first: a device and language missing an image of its shelf, or holding one no
shelf shows, stages nothing. The watch's are the exception: a language with a capture that is missing, or that Google
Play would refuse, is staged without them, with a warning, so they never hold the phone's back.

### The covers

The books' and series' illustrated covers and the episodes' drawings are published from the private repository
`bible-planner-media`, and never enter this public one. `prepare-pictures.mjs`, which every capture script runs first,
reads them from its local checkout, beside this project's or at `BIBLE_PLANNER_MEDIA`, on `origin/main` or
`BIBLE_PLANNER_MEDIA_REF`, into the git-ignored `build/store-screenshots/pictures/`, over a copy of
`scripts/store-screenshots/episodes`. Without that checkout the scripts stop: fetch it first, so the covers are the published
ones.

- The covers are still in every capture, and none gives a book's finale away.
- On Apple, `StoreScreenshotsCovers` (`shared/src/appleStoreScreenshots`) gives the app the books' covers in place of its
  server. On Android, `SampleCovers` gives them to the Books capture, and `playArt.episodesDir` is the prepared folder.
- An ordinary unit test run in a checkout without the prepared folder, CI's, draws the versioned pictures and the books' icons.
- Run `node scripts/store-screenshots/prepare-pictures.mjs` before a `./gradlew … -PplayArt` of your own: without the
  folder it fails, rather than draw a listing with the old pictures.
- The README's image takes the iPhone, the Mac and the Apple Watch through the same scripts, so capturing those needs the
  checkout too. Its Android and Wear OS captures (`-PreadmeHero`) don't.
- The `store screenshots` workflow has no access to the private repository, so its render stops there and Google Play keeps
  the images it has, also in a release with `screenshots` on. Make the set with `frame-play.sh` on a machine with the
  checkout, look at it, and send it from there with `fastlane android upload_screenshots skip_render:true`, which takes the
  Play service account's key.

The captures build the app for real, so they need the same local files a debug build does:
`local.properties`, and `androidApp/google-services.json` or `iosApp/iosApp/GoogleService-Info.plist`.

## The listing art

`compose.mjs` draws one page per image in a headless Chrome (`scripts/store-screenshots/chrome.mjs`, driven over the
DevTools protocol with nothing to install) and photographs it at the store's size, without the alpha channel App
Store Connect refuses (`png.mjs`). It finds Chrome itself: `$CHROME`, the Chromium of a Playwright Node can load,
the Mac's Google Chrome, or a Chrome on the `PATH`.

- **What is drawn.** `storyOf` in `compose.mjs` gives a device's shelf in a language, in order, from `SCREENS`: each
  screen's capture, module and theme. An image is written as `<place>_<screen>.png` (`02_episodes.png`), since both
  stores sort a shelf by file name; the captures carry no number. `DEVICES` lists the canvases: `iphone_6_5`
  (1284x2778), `iphone_6_7` (1290x2796), `ipad_13` (2732x2048), `ipad_11` (2388x1668, drawing the 13" capture), the
  iPhone Duo's `iphone_duo` (1398x2034 closed, 2853x2007 open), the
  Mac's `mac` (2880x1800, drawing the window as it is, with a shadow in place of a bezel) and Google Play's
  `play_phone` (1242x2484), `play_tablet_7` and `play_tablet_10` (2560x1440). Phones stand up, tablets lie down, where
  the app shows its two panes.
- **The look** follows Blitz Split's: bright blues around the logo's `#4A6CF7`, each running into the next image's
  (`COLORS`), the title large and on the left, and the device running off the bottom. The dashed line behind the
  devices, with a day ticked off beside each, is drawn once for the whole shelf, so the images join up side by side. A
  title's `|` breaks it in two lines on a phone and is a space on a wide canvas; a line too long shrinks the title, and
  one that still doesn't fit is named in a warning.
- **The callouts.** `CALLOUTS` names, per capture slot and screen, the card drawn larger over its own place. Its rows
  are found in the capture (`findCard`), because longer words move a card from one language to the next. A card that
  isn't there fails the run: measure it again.
- **The Pro badge** sits on every screen `SCREENS` marks `pro`: the App Store asks a screenshot to say when what it
  shows is paid for. Never write "free" on an image: Google Play refuses prices and offers there.
- **The iPhone Duo has one shelf for its two displays.** Each screen is drawn from one of them: the ones with two panes
  to show from the open display (`OPEN_SCREENS`), the rest from the closed one. `specOf` gives the canvas of a screen.
  The two canvases have different sizes, so the dashed line doesn't join up where the shelf goes from one to the other.
- **The page is photographed in strips** (`screenshotStrips`), put back together by `png.mjs`: Node's WebSocket drops
  the connection on a message as large as a whole iPad page of artwork.
- **The status bar is drawn by the art**, over the strip the capture leaves empty on top: Apple's 9:41 and the
  Dynamic Island on an iPhone, 9:41 on an iPad, Android's 12:00 on Play's devices, light on a dark screen and dark on
  the light one. The iPhone Duo gets none: its own sits beside the camera, among the app's buttons. That is why the SwiftUI captures hide the app's own status bar.
- **Where a capture comes from.** An App Store screen is drawn from its SwiftUI capture in
  `build/outputs/swiftui-screenshot-captures/`, a Play screen from its capture in `build/outputs/play-art-captures/`.
  A missing one fails the run. `compose.mjs` also refuses a `screens.tsv` that misses a screen of `SCREENS`, or
  disagrees with it on a module or theme. Each image's line in the log says which capture it was drawn
  from.
- **Words**: `copy.tsv` holds a title for every screen a language's shelves show, one row each. A unit test refuses a
  missing one, or one no shelf shows, and `compose.mjs` refuses to draw anything while a word or a capture is missing.

The scripts' tests run in CI (`store-art-scripts` in `build-and-test`):
`node --test 'scripts/store-screenshots/**/*.test.mjs'`. CI draws nothing: the captures need a Mac.

## The search and header images

Three images show outside the screenshots' shelf. `search-art.mjs` draws them from the captures the screenshots use,
into `store_listings/search-art/<tag>/`, with the words of `listing-art/search-copy.tsv`:

| Image | Size | Where it shows |
| --- | --- | --- |
| `header.png` | 3840x1646 | The top of the App Store's product page, on iOS and iPadOS 27 and later |
| `search-results.png` | 3840x2560 | The App Store's search results, on the same versions |
| `feature-graphic.png` | 1024x500 | Google Play's recommendations, and the cover of the listing's video |

```bash
node scripts/store-screenshots/listing-art/search-art.mjs                       # all three, needs the iPhone's and Play's captures
ART_STORE=app-store node scripts/store-screenshots/listing-art/search-art.mjs   # Apple's two, needs the iPhone's captures
ART_STORE=play node scripts/store-screenshots/listing-art/search-art.mjs        # the feature graphic, needs Play's captures
```

The day cards are the plan's first five days in the books order, each with a scene its chapters tell. Everything that
says what the app does stays inside `safe` (Apple's art safe area), and the run stops when a word leaves it. On the
feature graphic they also keep off the center, where Google Play puts the video's play button. A phone whose screen
`SCREENS` marks `pro` wears the Pro badge, as on the shelf. Apple's two show no such screen: the App Store crops them, and
a crop can leave the badge out. A unit test refuses one there.

`frame-play.sh` draws the feature graphic and stages it as `images/featureGraphic.png`, so it goes up with the
screenshots. **Nothing uploads Apple's two**: they go up by hand in App Store Connect, under **Product Page Information ›
Header and Search Results**, language by language, on the version open for editing. Spanish goes on both Spanish (Mexico)
and Spanish (Spain).

## SwiftUI captures

Every App Store shot is captured from the SwiftUI app itself, the way Blitz Split captures its own: a UI test
launches a Debug build seeded with sample data and photographs the simulator's screen. `scripts/store-screenshots/screens.tsv`
lists the screens and their theme.

```bash
./scripts/store-screenshots/capture-ios.sh                                        # every slot and language, needs a Mac
STORE_SCREENSHOTS_SLOTS=iphone67 STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-ios.sh
SKIP_IOS_CAPTURES=true ./scripts/store-screenshots/listing-art/frame-app-store.sh   # draw and stage them
```

1. **The launch.** `StoreScreenshotsUITests` (the `iosAppStoreScreenshots` UI test target) launches the app once
   per language of `locales.tsv` and screen of `screens.tsv`, with `-StoreScreenshotsLanguage <tag>
   -StoreScreenshotsTheme dark|light -StoreScreenshotsScreen <code> -StoreScreenshotsPictures <folder>` ([the covers](#the-covers)), plus
   `-AppleLanguages` and `-AppleLocale`. The iPad is turned on its side before the launch.
   It waits for the screen to settle, and writes the whole screen to
   `build/outputs/swiftui-screenshot-captures/<module>/<slot>/<locale>/<fileName>.png`. The app hides its status
   bar for these launches, because the art draws its own. On the iPad it then adds the status bar's 24 points
   back to the top of the safe area, since hiding the bar takes them out.
2. **The seed.** In a Debug build, `iOSApp` reads those arguments (`StoreScreenshotsRun`) and calls the shared
   `StoreScreenshots` around Koin's start:
   - **A fresh start.** `prepare` makes a fresh folder, and Koin then starts on a Room database and a DataStore of
     their own in it. The Supabase session is kept in memory, so every launch is signed out and a simulator signed
     in to a real account never syncs the seed. Analytics are silent, Firebase's included, and the ads consent form
     is never asked for. The developer's own data on the simulator is left alone.
   - **The sample reading.** `seedAndOpen` seeds it through the app's own use cases: the language, the Bible
     version of that language (WEB, ACF, RVR), the theme, the books-order plan started 15 weeks and 3 days ago, so
     today is week 16 in 1 Kings, every day before today read, each on the date after its own, so the last one was read
     today. The dates run on without a gap: the streak chip shows 108 days and the message under it the 100-day one. Genesis 1-3 (week 1, day 1) gets
     the day shot's note in each language (`StoreScreenshotsSample`).
   - **A fake Supabase.** The seed's Koin module swaps the `SupabaseClient` for one whose Ktor engine is a
     `MockEngine` (`StoreScreenshotsServer`), as the E2E app's `FakeSupabaseServer` does, with the same fake Storage
     and client (`FakeBibleStorage`, `createFakeSupabaseClient` in `:core:provider:supabase:testing`): it serves the
     Bible versions' chapter files, Genesis 1:1-12 in the language (`StoreScreenshotsBible`), and answers
     `get-day-study` with a finished study over SSE (`StoreScreenshotsStudy`). Everything else is refused, so
     nothing reaches a real server.
   - **The reader, the study and the chat.** For the reader the seed downloads the version through
     `DownloadBibleUseCase`. For the study it generates Genesis 1-3's study through `GetDayStudyUseCase`, rewarded,
     so the screen finds it cached and opens it by itself. The chat needs a signed-in user to send, so
     `StoreScreenshotsChat` writes the study's first question and its answer straight into Room, as the day's
     thread, which the chat screen then opens.
   - **The episodes and the narration.** `StoreScreenshotsMedia` (on Apple, and on Android for the
     [store video](store-video.md)) swaps what only real users reach: the
     episodes' repository (`StoreScreenshotsEpisodes`, every published series with its real count),
     the chapter's audio and its access, the study of Genesis 1 a wide reader shows beside the text
     (`StoreScreenshotsChapterStudy`), and Pro, so no lock covers a series. The pictures are the published drawings
     ([the covers](#the-covers)). The store video, Windows (for the
     episodes alone) and the [header image](#the-search-and-header-images)'s days still take the painted scenes of
     `scripts/store-screenshots/episodes`. The players run for real on a silent file. Spanish gets no narration, as in the app.
   - **The screen.** Last, `seedAndOpen` opens the screen's tab or pushes its route (`StoreScreenshotsScreen`): no
     capture taps anything.
   - **Compiled out of a release.** The seed lives in `shared/src/storeScreenshots` (shared with the
     [README image](#the-readme-image)'s web capture and the [store video](store-video.md)'s Android recording) and `shared/src/appleStoreScreenshots`, which only the Xcode
     Debug build compiles: its `Compile Kotlin Framework` phase passes `-Pbibleplanner.storeScreenshots=true`. Every
     other build compiles the no-op twin in `appleStoreScreenshotsOff`.
3. **The slots.** `capture-ios.sh` builds the UI tests once (`build-for-testing`), then runs them
   (`test-without-building`, never in parallel, which would boot a clone of the simulator) on one simulator per slot,
   "Store screenshots <slot>", made once. The slots and their devices:
   - `iphone65`: iPhone 14 Plus.
   - `iphone67`: iPhone 15 Pro Max.
   - `ipad13`: 12.9-inch iPad Pro, 6th generation, lying down.
   - `iphoneduo` and `iphoneduoopen`: one iPhone Duo, closed and then open.

   Each slot's simulator is made on the newest installed runtime that takes its device: the iPhone Duo has a runtime
   of its own. **The Duo boots closed and no command line tool opens it.** For `iphoneduoopen` the script names the
   simulator and waits ten minutes (`STORE_SCREENSHOTS_OPEN_TIMEOUT`) for someone to press Open in Device Hub, or for
   Claude's iOS Simulator tool to do it (`set_posture`), then goes on by itself.

   Each device's screen is the size of the slot's canvas in `compose.mjs`, in points and scale. The iPad 11"
   art draws the 13" capture. Each slot's log is in `build/store-screenshots/logs/`.
4. **The art.** `frame-app-store.sh` runs `capture-ios.sh`, then draws each screen from its SwiftUI capture
   ([The listing art](#the-listing-art)) and stages it.

CI only builds the UI tests (`xcode-build`). Like Blitz Split, the captures are taken on a Mac by hand and looked at
before they go anywhere, since the runners' simulators photograph screens before they load.

Look at every run's captures for anything still covering a screen (a sheet, a prompt) or a screen photographed before
it loaded, and at the art for a status bar drawn over something the app put in that strip.

## Mac captures

The Mac App Store shots are the Mac app's window, launched with the iOS app's seed: the seed lives in `appleMain`
(`shared/src/storeScreenshots` and `shared/src/appleStoreScreenshots`), and the Mac app's Debug framework compiles it
too.

```bash
./scripts/store-screenshots/capture-mac.sh                              # every language, needs a Mac
STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-mac.sh
SKIP_MAC_CAPTURES=true ./scripts/store-screenshots/listing-art/frame-mac.sh   # draw and stage them
```

1. **The launch.** `capture-mac.sh` builds the Debug `macosApp`, then `open`s it once per language of `locales.tsv`
   and screen of `screens.tsv`, with the same arguments the UI test passes on iOS. No UI test drives it: a Mac's test
   runner is sandboxed and can't write the captures out.
2. **The window.** In a Debug build, `MacApp` calls `StoreScreenshots.prepare` before `initializeKoinForMacos`, which
   puts the seed's modules last (`overrideModules`), and `seedAndOpen` after it, as on iOS. Firebase is left off.
   `StoreScreenshotsRun.sizeWindow` gives the window 1440x900 points on the first Retina screen, hides the other
   apps' windows (they come back with a click on their Dock icon), and prints the window's number, which
   `capture-mac.sh` hands to `screencapture -l` to photograph that window alone, without its shadow, into
   `build/outputs/swiftui-screenshot-captures/<module>/mac/<locale>/<fileName>.png`. A launch `open` starts behind
   the other apps asks itself to reopen, or it would get no window.
3. **An identity of its own.** The build adds `.storescreenshots` to the Mac app's bundle id and signs it with
   `macosApp/storeScreenshots.entitlements`, with no sandbox (both through build settings only the Debug configuration
   reads). So a run never touches the defaults or the data of the Bible Planner installed on the Mac, and the app reads
   the episodes' pictures from the repository.
4. **The art.** `frame-mac.sh` runs `capture-mac.sh`, draws the `mac` canvas with `ART_STORE=mac node compose.mjs`
   and stages it with `listing-art/stage-mac.mjs` in `fastlane/screenshots_mac/<locale>/<file>_mac.png`, apart
   from the iOS app's, since they go to the Mac App Store platform of the same record.

What it takes: whatever runs the script needs the Screen Recording permission (System Settings > Privacy & Security),
and the window has to be on a Retina display: the script stops at the first capture narrower than 2880 pixels. Leave
the keyboard and mouse alone while it runs, about ten seconds a capture.

Look at every run's captures for the window's size and title bar, a screen photographed before it loaded, and the
two-pane layouts a 1440-point window gets.

## Windows captures

The Microsoft Store's images are the Windows app's window, on the sample reading, as it is: no title and no frame, since the
Store writes a caption under each one (`windows/store-listing/<language>/captions.txt`). See [Microsoft Store](microsoft-store.md).

```powershell
powershell -ExecutionPolicy Bypass -File scripts/store-screenshots/capture-windows.ps1
```

`-Languages pt-BR` narrows it to some languages. It needs Windows, and writes eight images per language of `locales.tsv` to `build/outputs/microsoft-store`.

- It shares `scripts/windows-capture.ps1` with the README's capture: the seeded build, the data folder of its own and the photograph.
- The app opens once in dark and once in light. `CreateSampleReadingOrNull.kt` seeds what every screen needs, and the script walks through
  them by the ids of the XAML and, where a list makes the element, by a pattern of its name that holds in every language.
- The episodes' pictures are files here, while the app only loads `https`: the captures' build is made with `-p:SampleReading=true`,
  which makes `EpisodeItem` take files too. The package's build never has it.
- The books' and the series' covers are the published ones, which are never in this repository: `StoreScreenshotsServer` asks the real
  `get-episode-access` for them (`SupabaseCoversAccess`), with the App Check debug token and no account, and nothing else leaves the
  sample. So the run needs the internet and the `SUPABASE_URL` and App Check keys of `local.properties`, and stops when they don't come.
  The other platforms' captures take them from a local checkout instead ([the covers](#the-covers)).
- The app opens on a desktop of its own (`Invoke-OnOwnDesktop`), which nobody sees: a tab pressed by UI Automation takes the focus, and
  would bring the window over whatever the person is doing. Nothing shows on the screen while it runs, except its output.
- An image outside the 1366x768 to 3840x2160 the Store takes stops the run.

## Apple Watch captures

`capture-watch.sh` photographs the Apple Watch app's screens on a watchOS simulator, one PNG per language of `locales.tsv`
and screen, into `build/outputs/swiftui-screenshot-captures/watch/<tag>/<screen>.png`. It needs a Mac with Xcode, Node,
`jq` and a watchOS simulator runtime, and takes about two minutes a language:

```bash
ART_DEVICES=apple_watch ./scripts/heavy-check.sh ./scripts/store-screenshots/listing-art/frame-app-store.sh   # capture and draw them
STORE_SCREENSHOTS_LOCALES=pt-BR STORE_SCREENSHOTS_SCREENS=today ./scripts/heavy-check.sh ./scripts/store-screenshots/capture-watch.sh
```

1. **The launch.** It builds the Debug watch app, whose framework has the sample reading, and launches it with
   `-StoreScreenshotsLanguage` and `-StoreScreenshotsScreen`. `WatchStoreScreenshotsRun` (`iosApp/watchApp`) starts it with
   no account and no network. Today is the real one, over a database seeded with the other devices' own code. The other
   screens are the app's own views over the states the [Wear OS captures](#wear-os-captures) draw too
   (`core/watch/src/storeScreenshots`), since playing a chapter or an episode takes the server. Only the episodes page has
   a state of its own, a free episode.
2. **The clock.** `simctl status_bar` refuses a watch, so the simulator is started in the time zone where the minute of the
   photographs is 9:41, and every screen of a language is taken within it. What didn't fit is taken in the next start.
3. **The photograph.** The app says when its screen is up, since the launch screen is as still as a finished one, and two
   shots in a row have to be the same.
4. **The shelf.** `draw-watch.mjs` numbers them in the order of `BARE_DEVICES` (`compose.mjs`), checks their size and drops
   the alpha channel, into `store_listings/listing-art/apple_watch/<tag>/`.

**There is no listing art around them**, though Apple doesn't forbid it as Google Play does. What App Store Connect asks
([screenshot specifications](https://developer.apple.com/help/app-store-connect/reference/screenshot-specifications/),
[guideline 2.3.3](https://developer.apple.com/app-store/review/guidelines/#accurate-metadata); read in December 2026):

- one to ten screenshots, PNG or JPEG with no alpha channel, required for an app with an Apple Watch app;
- 422x514, 410x502, 416x496, 396x484, 368x448 or 312x390 px, which are the screens themselves, and the same size in every
  language. These are 416x496, the 46mm watch's (Series 10 and later);
- the app in use. Text and overlays are allowed.

A canvas of 416 px has no room for a title, a watch and a screen anyone could still read, so the screen takes all of it.

| # | Screen | Notes |
|---|--------|-------|
| 1 | Today | The reading of the day, one tap from marked. Also the watch of the [README image](#the-readme-image) |
| 2 | Reader | Genesis 1 |
| 3 | Chapter player | Genesis 1:3. Left out in Spanish: the app narrates no Spanish version |
| 4 | Day complete | The same reading as Today, done |
| 5 | Episodes | The free introduction to Genesis, since a screenshot of a paid episode would have to say so |
| 6 | Episode player | The same introduction |

**They go with the iPhone's.** `SHIPS_APPLE_WATCH` in `compose.mjs` is on, since the iPhone app carries the watch's
([Apple Watch](release-process.md#apple-watch)): `frame-app-store.sh` takes them and stages them in the same locale folders,
as `<file>_apple_watch.png`, `local-set.mjs` asks a set for them, and the check after an upload looks for their shelf.
`deliver` files them on it by their size. They can't be sent on their own: an upload replaces all of a locale's screenshots.

## Play captures of a native screen

Every Play capture draws its native screen in its Android module's unit tests, with no frame and no words:

```
android/feature/<module>/src/test/kotlin/.../screenshots/
    <Screen>StoreScreenshotContent.kt   # the native screen with its sample data, and the file names
    <Screen>SampleData.kt               # the sample data, when it is long enough for its own file
    <Screen>Screenshots.kt              # <Screen>PlayArtCaptures, naming its screens
```

`<Screen>PlayArtCaptures` extends `PlayArtCaptures` from `:android:screenshots:testing`, a parameterized Robolectric test
(native graphics, SDK 35, since Robolectric has no SDK 37) whose companion's `@Parameters` function returns
`playArtCases(PlayArtScreen(fileName) { content }, …)`: one case per Play device (`PlayArtDevice`: a 412dp phone at
xxhdpi, a 960x600dp 7" and a 1280x800dp 10" tablet, both lying down, at xhdpi), language of `locales.tsv` and screen. Each case sets
Robolectric's qualifiers to its language and device, draws the content, and writes
`build/outputs/play-art-captures/<slot>/<tag>/<file>.png` with a 32dp strip on top in the color of the screen's own
top edge, where the art draws Android's status bar.

The sample data tells the same story as the iOS seed's (`StoreScreenshotsSample`, `StoreScreenshotsBible`,
`StoreScreenshotsStudy`, `StoreScreenshotsChat` in `shared/src/storeScreenshots`); keep the two in step. The content draws the screen in
`android/designsystem`'s `AppTheme` (dark, or the theme the shot asks for) under `ExpressiveTheme`, as the app root
does. `configurePlayStoreScreenshots()` from `build-logic`, at the end of the
module's `build.gradle.kts`, adds the Robolectric and Compose test versions the shared modules use and hands the
tests the output folder and the languages (`ART_LOCALES` narrows them). It also makes the captures run one module
at a time, with a 2 GB heap and a 15-minute timeout: several Robolectric JVMs at once, next to the Gradle and
Kotlin daemons and R8 in CI's `build` job, ran the runner out of memory. The module goes in
`nativePlayScreenshotModules` in the root `build.gradle.kts`.

An ordinary unit test run draws the captures too, so a screen that stops rendering fails CI's `build` job.
`-PplayArt` runs them alone and always draws them again: `./gradlew capturePlayArt -PplayArt` for every module,
`ART_LOCALES=en-US ./gradlew :android:feature:books:testDebugUnitTest -PplayArt` for one screen in one language.

## Wear OS captures

`WearPlayArtCaptures` in `:wearApp` draws the watch's screens for Google Play, over the watch's screen tests
(`WearScreenTest`), one square PNG per language of `locales.tsv` and screen, in
`build/outputs/play-art-captures/wear/<tag>/<file>.png`. `frame-play.sh` draws them after the phone's; on their own, which
needs no Chrome:

```bash
./scripts/heavy-check.sh ./gradlew :wearApp:testDebugUnitTest -PplayArt                 # every language
ART_LOCALES=pt-BR ./scripts/heavy-check.sh ./gradlew :wearApp:testDebugUnitTest -PplayArt
```

**There is no listing art around them.** Google Play refuses it for a watch
([preview assets](https://support.google.com/googleplay/android-developer/answer/9866151),
[Wear OS quality](https://developer.android.com/docs/quality-guidelines/wear-app-quality), WO-G5; read in December 2026):

- at least one screenshot of the current app, and up to eight for a device type, as for a phone;
- square, at least 384x384 px. For any screenshot, at most 3840 px a side, as a JPEG or a 24-bit PNG;
- the app's interface alone: no watch frame, no added text, graphics or background, and no transparent or masked corners;
- a screenshot of the Tile is recommended for an app that has one.

So a capture is the whole screen of a 45mm Pixel Watch 3 (456 px a side), its corners black as on the watch, with no alpha
channel. `stage-play.mjs` checks both before it stages a language's, and names the files in the order of `WEAR_SHELF`:

| # | Screen | Notes |
|---|--------|-------|
| 1 | Today | What the app is: the reading of the day, one tap from marked. Also the watch of the [README image](#the-readme-image) |
| 2 | Reader | Genesis 1 |
| 3 | Chapter player | Genesis 1:3. Drawn in Spanish too but left out of its shelf: the app narrates no Spanish version (`UNNARRATED` in `compose.mjs`) |
| 4 | Day complete | The same reading as Today, done |
| 5 | Episodes | The second page of the home, on Exodus' next episode |
| 6 | Episode list | Genesis' episodes, every one listened to, since the home's next one is Exodus' |
| 7 | Episode player | The free introduction to Genesis |
| 8 | Tile | The same reading as Today, drawn by the renderer the system draws Tiles with (`tiles-renderer`) |

The states are the ones their presenters would hold for the [sample reading](#swiftui-captures) of the other captures
(`SampleWatchState.kt` and `SampleGenesisEpisodes.kt` in `core/watch/src/storeScreenshots`): day 109 comes from the app's own plan, the rest is written by hand, so keep it in step with
`shared/src/storeScreenshots` and `shared/src/storeScreenshotsReading`. Every capture shows 9:41, except the Tile, which has no clock.

They go up with the phone's once the Play Console has the Wear OS form factor. Until then `PLAY_HAS_WEAR_OS` in the
`Fastfile` is off, and `fastlane android upload_screenshots` leaves `wearScreenshots/` out: a locale's images go in one
edit, so Google Play refusing the watch's would take the phone's down too. They are still drawn, staged and in the
workflow's `store-screenshots` artifact. [Wear OS](release-process.md#wear-os) says when to turn it on.

## What the images show

The watches' screens are listed in [Wear OS captures](#wear-os-captures) and [Apple Watch captures](#apple-watch-captures).

| # | Screen | Play | App Store and Mac | Notes |
|---|--------|------|-------------------|-------|
| 1 | Reading plan | ✓ | ✓ | What the app is |
| 2 | Episodes | ✓ | ✓ | Pro badge. The first slots are the ones most people see |
| 3 | Reader | ✓ | ✓ | Genesis 1:1-12 |
| 4 | Day study | ✓ | ✓ | Genesis 1-3, its summary |
| 5 | Episode player | ✓ | ✓ | Pro badge. The free introduction to Genesis, with one of its scenes and a line of its script |
| 6 | AI chat | ✓ | ✓ | One exchange about Genesis 1-3 |
| 7 | Narration | ✓ | ✓ | Spanish shows the annotations here: the app narrates no Spanish version |
| 8 | Books | ✓ | ✓ | |
| 9 | Highlights and notes | | ✓ | Spanish shows the day here |
| 10 | Reading plan (light) | | ✓ | The only light shot |

Every shot but the last renders the app in **dark theme**.

**Genesis, but the plan at week 16.** The day, reader, study and chat fixtures open on Genesis 1-3
because that is the passage a shopper recognises from a thumbnail. The plan screenshot
deliberately stands at week 16 of 1 Kings instead: Genesis is day 1 of the plan, where the
progress card has nothing to show, and that card is the argument for a plan that keeps its place.
The fixtures say so in their comments — do not "fix" the divergence.

**The episodes come second, and the order is `storyOf`'s.** Only the first two or three images are visible without
swiping. The plan opens, because it is what the listing's name promises, and the episodes follow, because no other
Bible app has a series for each of the 66 books. Every book's series is published in the three languages; the
introduction is free in the 48 books that have one, and the rest is Pro.

**Play holds 8, the App Store 10.** Play caps a listing at eight screenshots per device type and the App Store at ten
per display size, so Play takes the first eight.

## Where to edit

| To change | Edit |
| --- | --- |
| A title | `scripts/store-screenshots/listing-art/copy.tsv`, for both stores |
| The search and header images | their words in `listing-art/search-copy.tsv`, their layout in `ASSETS` and `DAYS` of `listing-art/search-art.mjs` |
| The order, a screen in or out of a store | `storyOf` in `listing-art/compose.mjs` and the table above |
| The part of a screen drawn larger | `CALLOUTS` in `compose.mjs` |
| The episodes' pictures and the covers | `bible-planner-media`, read by `scripts/store-screenshots/prepare-pictures.mjs` ([the covers](#the-covers)) |
| The look, a device's size or layout | `DEVICES`, `PHONE`, `TABLET` and the page's CSS in `compose.mjs` |
| A language | a row of `locales.tsv`, its rows of `copy.tsv` and `search-copy.tsv`, and the app's own translations (`add-translation`) |
| What an App Store or Mac screen shows | its seed in `shared/src/storeScreenshots` ([SwiftUI captures](#swiftui-captures)) |
| The Mac window's size | `StoreScreenshotsRun.windowSize`, with `mac` in `DEVICES` |
| An App Store screen's theme, or a new screen | its row of `scripts/store-screenshots/screens.tsv`, and `StoreScreenshotsScreen` for a new one |
| What a Play screen shows | the native module's `<Screen>StoreScreenshotContent` and sample data |
| What a watch's screen shows, on both | `SampleWatchState.kt` in `core/watch/src/storeScreenshots` |
| The Apple Watch shelf's order, or a screen in or out of it | `BARE_DEVICES` in `listing-art/compose.mjs`, with `WatchStoreScreenshotsRun.Screen` for a new one |
| The Wear OS shelf's order, or a screen in or out of it | `WEAR_SHELF` in `listing-art/stage-play.mjs`, with `WearPlayArtScreen` for a new one |
| A Play device's size or density | `PlayArtDevice` in `:android:screenshots:testing`, with its canvas in `DEVICES` |
| The README image's layout, captions or bezels | `scripts/readme-hero/hero.html`, then `READMEHERO_CAPTURES=none ./scripts/readme-hero/generate.sh` |

Things that bite:

- **Top-level `private val`s must be packed** (a custom ktlint rule), and a documented declaration
  needs a blank line above it — so only the *first* val of the group can carry a KDoc. Put the
  group's explanation there.
- **Robolectric has no SDK 37.** The library and `PlayArtCaptures` pin the SDK; a hand-written Robolectric test in
  these source sets needs `@Config(sdk = [36])`.
- **Play's tablets show one pane of the reader and the study.** The other screens measure their own width, 960 and
  1280 dp, and show two panes. The reader is drawn in its wide layout with its side pane closed, since the study and
  the player beside it belong to other modules.

## The README image

The [README](../README.md) opens on one image, `docs/images/readme-hero-{dark,light}.webp`: the plan of the sample
reading on Android, the iPhone, the Mac, Windows and the web, and its reading of the day on the Wear OS watch and the Apple Watch, each drawn by its
own native UI, in two rows where no device covers another (the phones between the watches, over the three desktop apps), in the theme of the reader's GitHub: two linked images, one with `#gh-light-mode-only` and
one with `#gh-dark-mode-only`, so a click opens the image in the reader's theme, as in Blitz Split. It is versioned,
since a reader has to see the app without running anything, and committing it again is part of a change that moves the
plan screen or a watch's Today.

```bash
./scripts/readme-hero/generate.sh                                   # capture all but Windows, then draw the image (a Mac)
READMEHERO_CAPTURES=android,web ./scripts/readme-hero/generate.sh   # capture again only those, keep the others
READMEHERO_CAPTURES=none ./scripts/readme-hero/generate.sh          # draw the image again from the captures
```

Each capture but the watches' is the store screenshots' `reading_plan` (dark) and `reading_plan_light` (light) in English,
and each watch's is its Today, as they are, into `build/outputs/readme-hero/<platform>-{dark,light}.png`:

- **Android**: the plan's [Play captures](#play-captures-of-a-native-screen) with `-PreadmeHero`, which narrows them
  to the English phone (`playArt.devices`). Any machine.
- **iPhone**: [`capture-ios.sh`](#swiftui-captures) on the 6.7" slot, with `STORE_SCREENSHOTS_SCREENS` naming the two
  file names and `STORE_SCREENSHOTS_OUTPUT` a folder of its own. Needs a Mac with Xcode.
- **Mac**: [`capture-mac.sh`](#mac-captures), likewise. It takes the Mac's screen for about half a minute.
- **Web**: the shared JS library built with `-Pbibleplanner.storeScreenshots=true`, bundled by Vite into
  `build/readme-hero/web-dist` (never `web/dist`) and served by `vite preview`. `capture-web.mjs` opens it in a
  headless Chrome with a profile of its own and sets `window.__storeScreenshots` before the page runs, so
  `web/src/main.tsx` awaits `startStoreScreenshots` (`webBridge/src/storeScreenshots`) before `startShared`: Koin
  starts on the seed's overrides (`createStoreScreenshotsModule`, the fake Supabase and clock the Apple captures
  use) and the seed writes the sample reading into the empty database. Every other build of the library has the
  `storeScreenshotsOff` twin, which refuses, and a page without the request never calls it. Any machine with Chrome.
- **Wear OS**: the watch's Today of the [Wear OS captures](#wear-os-captures), with `-PreadmeHero`, which narrows them to
  English. Its day comes from the app's own plan, after the same 108 days read as in the seed (`StoreScreenshotsReader`).
  Dark only, as the watch is, into `wear-dark.png`. Any machine, with `androidApp/google-services.json`
  ([Getting started](getting-started.md)), which building the watch app takes.
- **Apple Watch**: the Today of the [Apple Watch captures](#apple-watch-captures), in English. `WatchStoreScreenshots`
  (`:watchShared`) starts the app with no account and no network, on a database of its own, and seeds the plan and the
  days read with the other devices' own code (`shared/src/storeScreenshotsReading`). Dark only, into `watch-dark.png`.
  Needs a Mac with Xcode, Node, `jq` and a watchOS simulator runtime.

- **Windows**: `generate.sh` can't make it on a Mac, so it takes the two PNGs versioned in `scripts/readme-hero/windows`.
  `scripts/readme-hero/capture-windows.ps1` makes them again on Windows after a change to the app's plan: it builds the bridge
  with `-Pbibleplanner.storeScreenshots=true`, which compiles the same seed into `:windows:bridge`
  (`src/storeScreenshots`; every other build has the `storeScreenshotsOff` twin), and runs the app with
  `BIBLE_PLANNER_SAMPLE_READING` set to the theme, in a data folder of its own, which it marks: the seed refuses any other,
  so it never reaches the reading of whoever runs it. The window opens
  for about half a minute on a desktop of its own, which nobody sees.

Then `compose.mjs` fills `hero.html` (the devices' bezels and cases, the browser's bar and the captions) with the captures and
photographs it at 1280x1010, twice that in pixels, as a transparent WebP per theme, so the image sits on GitHub's
page in either theme. A layout change is a change to `hero.html` alone, and the page's size to `WIDTH` and `HEIGHT` in
`compose.mjs`, which fills them in and fails when a device runs past them; `READMEHERO_CAPTURES=none` draws it again. Run
by hand on a machine that can't make every capture (Linux: Android, the web and Wear OS), `node scripts/readme-hero/compose.mjs
build/outputs/readme-hero docs/images` leaves out the devices it has no captures for, for a draft; `generate.sh`
refuses to.

The common seed lives in `shared/src/storeScreenshots` (compiled into `androidMain`, `appleMain`, `:webBridge` and
`:windows:bridge` only with the flag), `StoreScreenshotsModule.kt` holding the Koin overrides every platform starts with; the Apple-only
start stays in `shared/src/appleStoreScreenshots`. The plan and its days read are in
`shared/src/storeScreenshotsReading` and the Apple devices' storage (the run's own Room and DataStore folder) in
`shared/src/appleStoreScreenshotsStorage`: `:watchShared` compiles both too, and `:webBridge` and `:windows:bridge` the
first one, under the same flag.

One function of `build-logic` wires the flag's side of it, `configureStoreScreenshotsSeed` (`StoreScreenshotsSeed.kt`): it alone
reads `bibleplanner.storeScreenshots`, and gives a source set the module's own folder of the seed with the flag
(`androidStoreScreenshots`, `appleStoreScreenshots`, `watchosStoreScreenshots`, or `storeScreenshots` in a bridge) or
the folder of the same name ending in `Off` without it. The folders more than one module compiles are the entries of
`StoreScreenshotsSeedPart`, each with the dependencies its files need, so a module only names the ones it compiles:

| Source set | Its own folder | The shared folders |
| --- | --- | --- |
| `:shared` `androidMain` | `androidStoreScreenshots` | `SAMPLE`, `READING` |
| `:shared` `appleMain` | `appleStoreScreenshots` | `SAMPLE`, `READING`, `APPLE_STORAGE` |
| `:watchShared` `watchosMain` | `watchosStoreScreenshots` | `READING`, `APPLE_STORAGE`, `WATCH_SCREENS` |
| `:webBridge` `jsMain` | `storeScreenshots` | `SAMPLE`, `READING` |
| `:windows:bridge` `main` | `storeScreenshots` | `SAMPLE`, `READING` |

A library a shared folder starts to need goes into that entry, not into a build script, and a module that starts
compiling the seed calls the function, with a twin folder for every other build. One folder has a second reader:
`:wearApp`'s unit tests compile `WATCH_SCREENS`' folder (`core/watch/src/storeScreenshots`) for the
[Wear OS captures](#wear-os-captures), always, since they are tests and take no flag: the build script asks
`getStoreScreenshotsSeedFolder` where it is, and brings its own dependencies. A library that folder starts to need
goes into `wearApp/build.gradle.kts` too.

## How they reach the stores

- **Google Play's are made and sent from a machine with [the covers](#the-covers)**, since the workflow below can't draw
  them yet: its render fails, and the listing keeps its images.
- **A production release started with `screenshots` on would refresh Play's listing.** It is off by default. `release.yml` calls the `store screenshots`
  workflow (`listing-art/frame-play.sh`, on Linux) after the AAB is on the production track with a
  completed rollout. It is non-blocking: a failure ships the release with the previous images,
  visibly, and never holds the binary. Betas, test tracks and drafts skip it.
- **The App Store's, the Mac's included, are made by hand, on a Mac, and sent through GitHub**, which has the key
  ([Sending a set made on a Mac](#sending-a-set-made-on-a-mac)). Their captures need the simulator and a
  look before they go anywhere, so the release doesn't render them: App Store Connect copies the
  previous version's screenshots onto a new version, which the release creates right after its
  gate (`ios-prepare-version`), and `ios-submit` submits with those. To refresh them, while the
  version is editable, send a set before the release. With the key on the Mac, the lanes do the same from there:
  `APP_VERSION=X.Y.Z fastlane ios prepare_version` if the release hasn't created it yet, then
  `APP_VERSION=X.Y.Z fastlane ios upload_screenshots`, which captures, draws, stages and uploads
  every locale, then tidies the shelves; `fastlane mac` has the same two lanes for the Mac's. A submitted version's screenshots are locked, and the
  `submit` lane leaves the build unsubmitted while a locale has none at all.
- **Rendering and uploading can be separate.** Play's workflow renders on one job and uploads on
  others, with the images handed over as the `store-screenshots` artifact: the render is the slow
  half and the store's API the one that fails, so retrying a failed upload sends the images that
  were already rendered. `skip_render:true` makes either `upload_screenshots` lane upload what is
  already staged. Either way they refuse to upload from an empty folder: both stores replace the
  listing's screenshots with what is staged, so that would wipe it.
- **A locale can be uploaded alone.** Both lanes take `locale:<code>` (`fastlane android
  upload_screenshots skip_render:true locale:es-419`) and then touch that locale alone, so a locale
  the store refused is the only one sent again; Play's workflow runs one job per locale, one after
  the other: Play keeps a single edit active per app, so two uploads at once would step on each
  other's.
- **Play's 5xx answers are retried in place.** `supply` already retries each HTTP call a few
  times, but 2.12.1's upload still died on an `Internal error encountered` from Play's API, which
  threw away the edit with all five locales in it. The Android lane now runs the upload up to
  three times, 30 seconds apart, when the error is the server's. It also sends only the images
  whose SHA-256 differs from what Play holds (`sync_image_upload`), so a release whose screenshots
  did not change, or a re-run of an upload that already landed, uploads nothing.
- **Between releases**, the `store screenshots` workflow (Actions → *store screenshots* → Run
  workflow) would republish Play's listing on demand, once it has the covers; App Store screenshots can only change with a new
  version. It defaults to `validate_only`, which regenerates and validates against the Play API
  without publishing, and uploads the rendered Play images as a `store-screenshots` artifact either
  way. To look at the App Store images between releases, run `frame-app-store.sh` on a Mac.
- **The shelves are sorted and checked after the last upload, and nothing is removed.** `fastlane ios
  finish_screenshots` (or `mac`) puts every shelf of the editable version in file-name order, then fails naming
  each one that isn't as staged (`listing-art/shelves.mjs`): a file it lacks, lists twice or never got whole, a
  shelf a locale doesn't have. `deliver` re-uploads a screenshot when App Store Connect has not yet published its
  checksum, so a shelf can list the same file twice. **Don't delete one of the two**: they can be one screenshot
  under two ids, and both go, as Blitz Split found out. Send the locale again instead. For every locale at once, `upload_screenshots`
  does all of it itself; after per-locale uploads, run `finish_screenshots`.
- **Create the App Store version before capturing the screenshots.** Creating a version,
  App Store Connect copies the previous version's screenshots into it, and keeps at it for a while.
  In 2.13.0 the first upload created the version and deleted en-US while the copy was still
  running: each en-US shelf kept a stray copy, App Store Connect refused to reorder those shelves,
  and since `deliver` reorders every locale's shelves at the end of each upload, all four locales'
  uploads failed though every screenshot had landed. So the release's `ios-prepare-version` runs
  `fastlane ios prepare_version` right after the gate, and the copy is over long before the first
  upload; run it by hand first when the release hasn't. Should a stray still get through, the upload carries on
  past `deliver`'s refused sort, and `finish_screenshots` names the shelf, for its locale to be sent again.
- **"Screenshot Set Already Exists!" is retried in place.** `deliver` deletes a locale's
  screenshots before it uploads, and App Store Connect can still hold a deleted screenshot set when
  `deliver` recreates it. The iOS lane waits 30 seconds and runs the upload again, up to three
  attempts. If the race outlasts them, the lane names the locale left empty: upload it again
  with `locale:<code>`. Until then the `submit` lane won't submit the build.

### Sending a set made on a Mac

Once `frame-app-store.sh` and `frame-mac.sh` staged the images and you looked at them:

```bash
node scripts/store-screenshots/listing-art/local-set.mjs send 2.16.0
```

It refuses a set that isn't whole (a locale, a shelf or an image missing, a wrong size, a file cut short), since the
upload replaces every screenshot of a locale with the set's. Then it packs the images and sends them as the assets of a
**draft** release, `store-screenshots-2.16.0`, which only people who can push to the repository see and which has no tag.
`--dry-run` stops before sending, `--platform ios` or `--platform mac` sends one version's alone, and `--replace` takes
the place of a set of the same name. Upload it with the version to write on, created when it is missing:

```bash
gh workflow run app-store-screenshots.yml -f set=2.16.0 -f app_version=2.16.0
```

The run checks the set again, uploads one locale at a time, sorts and checks the shelves, and removes the draft once all
of it passed. It sends the screenshots alone: no build, no text, no submission. Until the draft is gone:

- **A locale failed, or the last check names a shelf**: use the re-run button of that locale's `Send` job. The jobs after
  it run again with it.
- **The check says to run the tidy-up again**: re-run its `Sort and check` job.

Send it **before** dispatching the release, which submits the version: a submitted one takes no screenshots. Each of the
two refuses to start while the other is going.

The Play service account needs the **Manage store presence** permission for listing uploads;
release permissions alone let AAB uploads through while screenshot validation fails with "the
caller does not have permission".

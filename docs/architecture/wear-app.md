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
- **The day**, **the reader**, **the players**, **the episodes**, **the Bible versions** and **Day complete** are `WearRoute`s on top of it, dismissed by a swipe.

## The account

Every screen belongs to an account, so without one the app is only the connect flow: `WearAccountRoot` shows
`WatchConnectPresenter`'s state until someone is signed in, and then the navigation above.

**Connecting.** The watch starts a watch link (`core/watch_link`, see [data-sources.md](data-sources.md#watch-link)) and
asks the paired phone to approve its code:

1. `RequestWearPhoneApproval` looks for a phone in reach with the capability `bible_planner_phone_app`, declared in
   `androidApp/src/main/res/values/wear.xml`, and sends the code to `/watch-link/approve` with
   `MessageClient.sendRequest`.
2. On the phone, `WatchLinkListenerService` answers with `AnswerPairedWatch`, even with the app closed. It approves
   the code with the phone's account and posts the notice that a watch was connected. It asks nothing: Google Play
   services only delivers a message between two apps with the same application id and signing key.
3. The watch then polls the server and gets its own session. Tokens never go through the Data Layer.

When the phone can't do it (out of reach, or without the app) the watch shows the code instead, to type in Profile ›
Connect watch on any device. A phone version older than this feature has no capability, so it counts as "without the app",
and its store page offers the update.

The watch checks the code while it asks the phone, not after, since the phone's answer can get lost with the code approved.

**A test account.** A debug build made with `DEV_SIGN_IN_SECRET` ([Test accounts](../getting-started.md#test-accounts))
also lists the two test accounts on Connect and where it says the session ended (`WatchConnectUiState.Welcome` and
`SessionEnded` carry them, empty in any other build), and signs in to the one its launch names in the `test_account`
extra. Neither needs a phone. The session it leaves is one like any other: `KeepWatchAccount` saves it as connected.
After a tap on a test account the presenter then downloads the plan as it does after the phone's approval; a launch
signs in outside the presenter, so the reading opens at once and the sync brings the plan. The secret is a string
resource only the debug build type fills, bound in `wearAppModule`.

**The session ending.** `KeepWatchAccount` runs for as long as the process does. When someone signs out, it erases the
watch's data (`ClearWatchData`), trying again until it works, and the app says so. It remembers the last state, so an end
that came with the app closed is handled on the next start. A session that is only missing from the storage erases nothing
(`SettledSession` tells the two apart): the data waits for its account, and another one that connects erases it first.
`SyncConnectedAccount` and `RefreshWatchData` only sync once the account is saved as connected, so the new account never
gets what the previous one had pending. The erase waits for the syncs to stop (`WatchDataLock`), or one still running
would write part of the old data back. `EndRevokedWatchSession` notices a sign-out from another device while the watch is on. The
phone's own sign-out ends its watches' sessions too: `LogoutUseCase` calls `SignOutWatches` first. A phone signed out from
another device leaves them connected.

**Opening something on the phone.** `OpenOnPhone` opens a link there, the only thing Wear OS allows: `bibleplanner://login`
(only when signed out), `bibleplanner://plans`, `bibleplanner://pro` (the paywall, only for an account without Pro) or the
store page. `WatchPhoneLinkOpener` reads all but the last.

## The text of the chapters

The watch never holds a whole Bible version. `KeepUpcomingChaptersDownloaded` stores the chapters of the day to read and
of the next one, in the account's version (`ObserveAccountVersionId`), each time a mark, another device or the
connection changes what comes next, and only once the account's first sync ended. The version list is refreshed first,
each time the app starts: a version corrected on the server drops the chapters stored one by one. `WearSyncWorker` does
the same after a sync made with the app closed. Any other chapter is downloaded when the reader opens it, through `DownloadChapter` in `core/books`. A chapter stays stored once
read: a year of them is a few megabytes of text.

**Changing the version.** The version in the reader's header and Bible version, at the end of the day, open the list of
versions (`WatchBibleVersionPresenter`), grouped as on the phone. Every version can be picked, since the watch downloads
chapters. A pick goes through `SetSelectedVersion`, as on the phone, and closes the list. The upcoming chapters are then
downloaded in the new version, and the reader open under the list says it is downloading its chapter. With no connection it
says so, with a way back to the list: the chapters of the version read before are still on the watch. Listening follows the
version by the phone's rule: one with no narration says so in the player.

"Sync across devices", above the versions, is the switch of the other apps' version screen, and one for the whole account
(`BIBLE_VERSION_SYNC_ENABLED`). On, a version picked on any device reaches the others. Off, each keeps its own, the watch
too. Turned on, the version of that device becomes everyone's.

The reader moves inside the day only: its "next" is the day's next chapter. It uses Lora, the phone reader's default
font, from a copy in `wearApp/src/main/res/font`, because the watch can't depend on `:android:designsystem`.

## Listening

The player is the phone's: `ChapterListeningController` and its media service, from `:core:chapter_listening`.
`WatchListeningPresenter` drives it. Listen on Today plays what is left of the day's reading, in order. Listen in the
reader plays only that chapter, or only today's verses of one the plan splits between two days: the watch's
`GetAdjacentListeningChapter` answers `null`.

**The screen** follows [Google's rules for a player](https://developer.android.com/design/ui/wear/guides/patterns/media) and
never scrolls: `PlayerScaffold` keeps the controls at their size, and the text takes what is left between the clock and them.
Under the controls go the sound, the next chapter and the options. A screen under 225 dp only fits two of them, so there the
next chapter is the first of the options. The crown is the volume on the player and scrolls the list of the options, which
is why they are apart (`PlayerOptionsDialog`). The sound (`PlayerSoundDialog`) has the volume for the finger, says where the
audio comes out and opens the system's list of outputs. Below Android 15 there is no such list, and the Bluetooth settings
open instead. Both players use these.

**The next chapter** asks the server first, as on the phone, so one the account can't hear shows the limit and leaves the one
playing alone. Paused, it plays too, while the phone only looks ahead: the watch has no screen to unlock a chapter from. It is the next one of the day's reading, so a chapter opened from the
reader has none.

**The output.** `WearAudioOutput` answers whether something suitable is connected, by the same rules ExoPlayer applies with
`setSuppressPlaybackOnUnsuitableOutput`. Headphones always are. The watch's speaker is from Android 15 on, once the
person picks it in the system's list, which is the only way Wear OS gives; below that the app offers only headphones.
The player asks for the output before it asks the server to listen, so looking for the headphones never spends the free
chapter of the day. When the headphones go away, it pauses, and playing without an output pauses it again.

**Pro.** There is no RevenueCat on the watch. `WatchProStatusRepository` reads Pro from the listening status of the
server and binds `IsProUserUseCase` and `ObserveIsProUser` (`:core:pro_status`), the contracts the shared player asks.
The player only reads the stored answer, since it asks between two chapters; opening the player renews it. While
RevenueCat is down the server lets everyone listen, so the watch may take a free account for Pro for an hour. A free
account has one chapter a day, shared by all its devices, and the watch offers no rewarded ad.

The stored audio is limited to 100 MB, less than on the phone.

## Episodes

The watch plays the books' episodes with sound only, over the phone's player: `EpisodePlaybackController`,
`EpisodePlaybackStarter`, `EpisodeListenedActions` and `EpisodeCountdown`, in `:core:chapter_listening`. The rules of the
series (which episode comes next, which one is locked, how many were completed) are in `:core:episodes`, shared with the
phone's screens. The captions come from the episode's timeline, as the line spoken at the position.

Only episode 0 is free. Before it refuses another one, the player asks the server whether the account is Pro
(`WatchProStatusRepository.fetchIsPro`), since the last answer the watch kept may be old. The subscription is made on the phone, so the screen
offers to open it there. Each request carries an App Check token, and a rejected one shows "Try again".

When an episode ends, the player counts 5 seconds down and plays the next one. That needs the player's screen on the back
stack, as on the phone: someone who swiped back to Today hears the episode to its end and nothing after it, since there
is no screen to cancel the countdown on. If the next episode looks locked, the server is asked again first.

The player and the list show the server's pictures, the phone's own ones and never bundled: the episode's in the language
it plays in (`coverUrl` of `WatchEpisodePlayerUiState.Player`) and the series' (`WatchEpisodeSeriesModel`). They are 16:9,
so they cross the whole screen, darkened under the text and the controls, and only the corners of a round screen are cut.
Over a cover, the caption takes the title's place, and the options have the title. The episode's number is only in the
options too, as one more line would hide more of the picture on a round screen; the Apple Watch, with more room, keeps
it. A picture that is missing or fails to load leaves the text-only layout. The always-on screen draws none. Coil keeps
up to 10 MB of them (`WearApplication`).

There is no download: an episode needs a connection. The passage an episode talks about opens as text only
(`WatchChapterPresenter`), with no mark, since it isn't a day of the plan.

## Going back to the player

Leaving a player doesn't stop it, so there are two ways back, to the chapter's or to the episode's. Both ask
`ObserveWatchNowPlaying` what the shared player has on: a session with something to go on with, a chapter waiting for the
connection or for its mark included. One that ended or stopped at the free limit has nothing, and neither does an episode
that failed: opening its screen would start it over.

- **On the home pages**, a compact button with the title takes the place of the first line (the kicker or "Offline"), since
  on a small watch another line leaves the button at the bottom no room for its text. Its icon tells playing from paused.
- **On the watch face and in the recents**, the [Ongoing Activity](https://developer.android.com/training/wearables/notifications/ongoing-activity),
  which Google's [quality list](https://developer.android.com/docs/quality-guidelines/wear-app-quality) asks for (WO-V4).
  It is there only while something plays, as Google advises for media. Wear OS 5.1 draws an icon and a row of its own for a
  media session, paused ones included, and a tap on those opens the player too, through the session's activity.

The media service is the phone's, so the Ongoing Activity comes through `ListeningServiceExtension`, which only
`wearApp` binds (`WearListeningServiceExtension`). Without one, the service builds its notification as it always did. The
same extension makes the system's media controls open the player instead of the home.

Neither tap says which player to open: `WearActivity` only passes the request on, and the app looks at what is playing at
that moment. With nothing playing anymore, it opens where it was. `openPlayer` never opens a second player: it goes back to the one
already open, or puts the one playing in its place. A player that went on to the next episode by itself counts as another
one, since its route still has the first: it is opened again on the episode playing, with the captions back on.

An episode opened this way stays paused if it was paused (`shouldResume` in `WearRoute.EpisodePlayer`), while one tapped to
listen to resumes. A chapter played by itself doesn't say which day of the plan it was opened from, so
`WatchListeningOriginHolder` remembers it.

## Tile and complications

`TodayTileService` and `TodayComplicationService` (`wearApp/.../glance`) both draw what `WatchGlancePresenter` in
`:core:watch` answers, with the states of the Today page plus "Connect your account". The presenter adds the account and
the watch's sync to what `:core:today_reading` resolves for every glance, the phones' included. "Mark read" on the Tile marks
without opening the app: the id of the button carries the day drawn on it and the time of the drawing, the Tile handles
each id once, and the presenter ignores it when that day isn't the one to read anymore. `RefreshWearGlances` asks for a
new drawing when the plan or the account changes.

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

The `build` job of `build-and-test` assembles its release and runs its unit tests on every pull request that starts it. The screens' tests
(`WearScreenTest`) are among them: they draw one screen in a given state under Robolectric, on a small round watch, and
check what it shows and the event each tap sends.

The same run draws [Google Play's screenshots of the watch](../store-listing-screenshots.md#wear-os-captures), one per screen
and language.

It isn't published yet. [Wear OS](../release-process.md#wear-os) has the steps left, and what to try on a real watch.

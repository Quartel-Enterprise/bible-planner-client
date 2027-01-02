## Data Sources

### Room (reactive local database)

DAOs expose `Flow<T>` for reactive queries. Repositories map with `.map(mapper::map)`.

Never store serialized JSON in a column. Model a parent entity plus one child entity per list, each child with a
`ForeignKey(onDelete = CASCADE)`, an `Index` on the parent key and a `position` column for ordering. Read them back
with `@Relation` POJOs from a `@Transaction` query, and replace them in a `@Transaction` DAO method that upserts the
parent and deletes and reinserts the children.

A new table goes in `AppDatabase` (`:core:provider:room`), the app's one database. Room generates the check of the whole
schema, `onValidateSchema`, as suspend functions that the JVM limits to 64 KB each, and splits it by a count of
statements whose default (300) left every table in one function: one more failed the jvm and Android compile with
"Method too large". `room.validationSplitSize` in the module's `build.gradle.kts` lowers the count to 100, so a new
table adds a part instead of growing one, and `SchemaValidationSplitTest` fails if a Room release stops taking the
option. If the error comes back, lower that number before keeping the state anywhere else. Room splits between tables,
never inside one, so a lower number can't help a single table whose own checks pass the limit: split that table instead.

### Bundled files

Place files in `src/commonMain/bundledFiles/` and apply the `bibleplanner.kotlin.bundledFiles` plugin. Its
`generateBundledFiles` task turns them into Kotlin source, `BundledFiles` in the module's
`bibleplanner.<module path>.generated.files` package (`:core:books` gets `bibleplanner.core.books.generated.files`), so
every target reads them as code, with no resource library and nothing to package per platform. `BundledFiles.readBytes`
takes the path under `bundledFiles/` (`"books_by_chapter/GEN.json"`) and throws for a path it doesn't hold. A `.json`,
`.txt`, `.md`, `.xml` or `.csv` file is kept as a string, anything else (an image) as base64. Read them on
`Dispatchers.IO` using `async`/`awaitAll` and deserialize with `kotlinx.serialization`. See `PlanLocalDataSource` for
reference. These used to be Compose resources (`Res.readBytes`), which left with Compose Multiplatform (see
[the native UI migration](native-ui-migration.md)).

### Bundled strings

A text the shared code reads in the app's language (a book's name, a synopsis, a message it builds) comes from the
module's `src/commonMain/bundledStrings/values*/strings.xml`, through the `bibleplanner.kotlin.bundledStrings`
plugin. Its `generateBundledStrings` task turns every `<string>` into a `BundledString` property of `BundledStrings`,
in the module's `bibleplanner.<module path>.generated.strings` package, holding the `values` (English),
`values-pt-rBR` and `values-es` texts, English where a translation is missing. `BundledString.read()` gives the text
in the language the app shows (`readAppLanguage()` in `:core:utils`, the one every `LanguageProvider` reports), and
`get(language)` in a given one; `read(arguments)` also fills the positional placeholders (`%1$s`, `%2$d`), as
Compose's `getString(resource, args)` did. The `strings.xml` files under `bundledStrings/` hold nothing else, and only
`BundledStrings` reads them. A `BundledString` stays `internal` to its module: expose what the text is for
(`BookId.getBookName()`, `BookGroup.readGroupTitle()`), not the string.

### DataStore Preferences

Expose `Flow<T>` from `dataStore.data.map { preferences -> ... }`. See `ReadingPlanRepositoryImpl` for reference.

The preferences share one file (the `prefs` DataStore), rewritten whole on every change. A large value the app can
fetch again, such as the catalog of episodes (`EpisodeCatalogStore`), takes a DataStore of its own under a Koin
qualifier, made by the injected `DataStoreFactory`, which the end-to-end tests and the store captures replace. Created
with `isRefetchable = true`, its file stays out of the device's backups: Caches on iOS and the Mac, `noBackupFilesDir` on
Android.

On the web a DataStore is a `localStorage` entry, written by `LocalStorage` (`core/provider/data_store`, `webMain`) and
not by DataStore's own `WebLocalStorage`, whose base64 comes out empty for 4 KB or more with okio 3.18.

### Firebase Remote Config

Feature flags are read through `core/remote_config`: use cases depend on `RemoteConfigService` (Flow-based), which sits on a per-platform `RemoteConfigDataSource`. Android, iOS and the Mac app use the Firebase SDK (the Mac app shares the iOS app's Swift `IosRemoteConfigService`, and falls back to the proxy below when its build has no `GoogleService-Info.plist`). The web, the JVM (tests and tools) and a Mac build without a plist have no Firebase SDK, and Remote Config has no public client REST API, so `DesktopRemoteConfigService` (`nonMobileMain`) fetches the same template from the `get-remote-config` Supabase edge function (in the `bible-planner-api` repo), which reads it server-side with the service account. The Firebase Console stays the single source of truth for every platform.

Proxy specifics: values refresh every 15 minutes (there is no realtime push), only **default** values resolve — conditional values are not evaluated server-side — and `tester_user_ids` comes back filtered to the caller.

### Offline-first sync (Supabase)

Room is the source of truth the UI observes; `OfflineFirstSynchronizer` (`core/sync`) reconciles it with Supabase,
**Last-Write-Wins** by timestamp. Every synced row carries an `updatedAt`-style timestamp and a pending flag.

Nothing here talks to the server unless the Supabase client holds the session. On Android and iOS it drops the session
in the background, and the app's session status hides that on purpose, so the account doesn't flicker on resume: a
request would go out as anonymous, which the server refuses, answers with an empty list, or accepts without changing
anything. So `SyncCoordinator`, `SyncOnce` and `PushAllPending` watch `BackgroundSession.observeIsHeld` (`core/user`) and
cancel what is under way when the session drops. `SyncCoordinator` starts the push loops, Realtime and an interrupted
pull again when it is back; the other two fail. A `Synchronizer` doesn't check it itself.

- **Push** — `runPushLoop` upserts pending rows while the OS reports connectivity. The pending flag is cleared only
  if the row was not touched again while the push was in flight (`SyncLocalStore.markSynced`).
  The flags of a push are cleared 500 to a transaction (`DatabaseTransactionRunner`), in a step nothing can cancel:
  `runPushLoop` observes those same rows, so clearing them one by one restarted the push at the first one, and a
  thousand pending rows were uploaded hundreds of times. A chunk that fails undoes only itself, and the retry uploads
  what is left.
- **Pull** — `fetchSnapshot` fetches the full remote set. `SyncCoordinator` runs it on every realtime `CONNECTED`
  transition, cold start included, which covers offline gaps and triggers `adoptProvisionalDefaults`. Right after a
  sign-in (`AuthenticatedSession.isSignIn`: Supabase's `SignIn` or `External` source of an account created more than
  10 seconds before, so not a new account, a restored session or a refresh) it also pulls at once, without waiting for realtime to connect, since the device has none of
  the account's data yet. All pulls take turns (a session's and `SyncOnce`'s), so the
  `CONNECTED` one still covers what changed meanwhile. `SnapshotPuller` hands each `FetchedSnapshot`
  the transaction to write in (`DatabaseTransactionRunner`), and `OfflineFirstSynchronizer` writes its rows 500 to a
  transaction, so the screens that observe the database read it again once per chunk, not once per row: a row at a time
  took a watch minutes after a sign-in. A chunk keeps a write made meanwhile waiting for it alone, lets a sync cut short
  keep what it wrote, and undoes only itself when one of its rows fails. Inside the transaction a snapshot only writes
  to the database.
  That first sync is `InitialSyncStatus` (`ObserveInitialSyncStatus`): `BRINGING_DATA` while it runs, then
  `COMPLETED`, or `FAILED` until a later pull of the same session completes it; signing out or switching accounts
  sets it back to `IDLE`. `SyncStatusViewModel` (`feature/sync_status`) turns it into the root's discreet note
  ("Bringing your data…", then "All set"), shown only once it has lasted a second, which each UI draws in its root
  snackbar's place.
  A remote store reads its table with `fetchAllUserRows` (`core/provider/supabase`), never with a `select` of its own:
  the server cuts an answer at a limit (`max-rows` of the project's API settings) without an error, so a plain `select`
  loses the rows past it. It asks for the count with the rows, goes on after the last primary key received until none is
  left, whatever the limit is, and throws when a page fails or the session is lost halfway (the server then answers
  with no rows, not an error), so a part is never applied as the whole. A table that fits one answer costs one request. Only `user_data`, a single row, does without it.
- **One shot** — `SyncOnce` pushes what is pending and then pulls every registered `Synchronizer` once, without
  realtime, for a process that is only awake for a moment (a watch's Tile, a background refresh). It returns
  `COMPLETED`, `FAILED` (worth a retry: a push or a pull failed, the session couldn't load or refresh, or the session
  dropped or the account changed halfway) or `NOT_SIGNED_IN`. It doesn't seed, change `InitialSyncStatus` or check the network: whoever
  schedules it asks for a connection. Note drawings go up but don't come down (`NoteDrawingSynchronizer` downloads
  them in its push loop), and an avatar that fails to upload stays pending without failing the call. It usually runs in the
  background, so it loads the session first (`BackgroundSession.prepare`).
- **Realtime** — `observeRealtime` applies live inserts and updates.
  Remote stores take the injected `Realtime`, never `supabaseClient.realtime`: Koin binds it to
  `SerializedRemovalRealtime`, which removes channels one at a time to work around supabase-kt#1414 (concurrent
  removals leave stray disconnects that kill live channels) and unsubscribes each one first, so a channel waiting to
  rejoin doesn't add itself back. The injected `Realtime` is enforced by the custom ktlint rule
  `quare:injected-realtime`, which flags the `io.github.jan.supabase.realtime.realtime` import and
  `getPlugin(Realtime)` outside `SupabaseModule`, tests and the `:testing` fake modules.
  `observeUserRows` gives each collection a topic of its own, since supabase-kt hands out the existing channel for a
  topic it knows, and a joined one takes no more `postgresChangeFlow`.
- Every remote write goes through `applyRemote`, which only overwrites rows that are strictly older **and** not
  pending, so a local change made offline is never lost to an older server value.

Highlights are two parallel stores (`core/verse_annotations`), each with a table on the backend: `verse_highlights` (a
whole verse) and `verse_highlight_ranges` (a phrase inside it). In Room both live in `verse_highlights`, where a
`startOffset` of `WHOLE_VERSE` marks the first kind: the table ships that way, and a table of their own would move rows
on every device for no change in behavior; each DAO reads and writes its own kind only. A range is keyed by its start
offset, in UTF-16 code units of the verse text exactly as stored, so a range whose start moves is a new row plus a
tombstone of the old one. `HighlightRangePainter` holds the rules (a new colour takes the part it covers, the same
colour merges with a range it overlaps or touches) for both a write and a read: rows of two devices may overlap, and
painting them from the oldest to the newest leaves the overlap to the newest. A range whose `quote` no longer matches
the verse text is shown as a highlight of the whole verse (`VersePhraseHighlights.displacedHighlight`). Words are found
by `WordBoundaries.kt` in `:core:utils`, which chapter listening shares.

Scalar settings share one generic table (`SyncedPreferenceDao`): a new synced setting is just a new key, reusing the
same pending flag and Last-Write-Wins mechanics, with no sync plumbing of its own.

The selected Bible version is one of them, with two values on purpose: `SyncedPreferenceDao` has the account's version
and DataStore the one this device reads in. `ObserveSelectedVersionSyncUseCase` brings the first into the second, but a
device that has its current version downloaded waits until the new one is downloaded too, and the version picker marks
the one it waits for (`BibleModel.isWaitingForDownload`). Only a version someone picked is synced, never the default of
the app's language, and one picked signed out is provisional, so it never replaces the version of the account signed in
to later. "Sync across devices", on the version screen, is one switch for the whole account
(`BIBLE_VERSION_SYNC_ENABLED`), on until someone turns it off, unlike the theme's and the language's. While it is off a
pick is only written to DataStore and nobody follows the account's version; turned on again, the version that device reads
in becomes the account's, the language's default included.

A verse note's drawing is the one synced thing that isn't a row: its strokes are a file per note, on the device and in
the `note-drawings` Storage bucket, and the note's row only names the version it has. `NoteDrawingSynchronizer`
(`core/verse_annotations`) moves the files after what the rows say, on a backoff of its own, so a drawing that won't
upload never holds the notes back. The format is in [note-drawing-format.md](note-drawing-format.md).

### Book covers

`core/covers` downloads the illustrated covers of the books and of their series of episodes, keeps them and says what to
draw. The art is never in this repository.

| A screen needs | It asks | It gets |
| --- | --- | --- |
| The files of a cover | `ObserveCover(bookId, kind)` | The colored Lottie file and its grey copy, or null: keep the icon |
| How much of it is colored, and its finale | `ObserveBookCoverStates()`, `ObserveBookCoverState(bookId)` | `readShare` (0 to 1) and `BookFinaleState` |
| The same, of books it already observes | `GetBookCoverState(book, seenCompletedAt)` | The same, without reading every book again |
| To say the finale was seen | `MarkBookFinaleSeen(bookId)` | |
| The line under the wide cover | `ObserveCoverPassages(bookId)` | `ScripturePassage`s, the finale's only once it was seen |
| The same, of a book it already observes | `GetCoverPassages(book, verses, seenCompletedAt)` | The same, never behind the book the screen shows |
| The switch of the animations | `ObserveCoverAnimationsEnabled()`, `SetCoverAnimationsEnabled(isEnabled)` | On by default, for this device alone |
| The moment of a finale | `BookFinales` | Opens its sheet after a mark, and returns when it is over |
| Playing a finale | `BookFinalePlayerFactory` | When it plays, ends and is seen, for the sheet and the page |

- A cover's files take some 300 KB of text, so they never go in a list's `UiState`. Each cover near the screen observes
  its own and lets go of it when it is far: Android through `ObserveCover`, Swift through `NativeCover`, React through
  `CoverPresenter` and the Windows app through the bridge's `cover` screen, which takes
  `{"type":"show","book":"RUT","kind":"BOOK"}` and names both in its state. The rest is small and goes through each screen's ViewModel.
- The book's page has them in `BookDetailsUiState.Success`: `cover` and `areCoverAnimationsEnabled`, as the list, and
  `coverPassages`, the line under the wide cover. Its `reference` has no book name ("3:15–17"), and
  `BookDetailsUiEvent.OnCoverPassageClick(reference)` opens it. `BookDetailsCovers` puts them together.
- The list of books has both in its state: `BookPresentationModel.cover` (null until the finales seen are read: keep the icon) and
  `BooksUiState.Success.areCoverAnimationsEnabled`, kept by `BooksCovers`. The switch is in the theme's sheet,
  `ThemeSelectionUiState.isCoverAnimationsToggleOn`, null until the setting is read.
- The series' covers have one field on the three screens that show them, `areCoverAnimationsEnabled` in
  `EpisodesUiState.Loaded`, `EpisodeSeriesUiState.Loaded` and `BookEpisodesSectionUiState.Loaded`: the person's switch
  (`ObserveSeriesCoverAnimationsEnabled`), beside the `bookId` that `CoverKind.SERIES` is read with. False is the
  picture at `coverUrl`, whatever the reason, so a screen asks for a series' files only while it is true. Coming soon and
  a null `coverUrl` have no cover to move.
- Android draws a cover with `CoverImage` (`android/designsystem`), in any of the three shapes: it takes the files from
  `rememberCoverCompositions`, the share read and the `CoverSegment` to play, and does the coloring, the finale's order and
  the stills. `CoverCompositionStore` keeps the last covers parsed, so a list come back to doesn't blink.
  A series' cover is `EpisodeSeriesTile`: the picture, until its animation can take its place.
- At the top of Android's page of a book (`android/feature/book_details`), `BookCoverGeometry` has the measures,
  `BookCoverScrollState` the scroll and the fold, and `BookDetailsCoverHeader` draws both over the list. The upright cover
  of the list grows into it through `sharedCoverBoundsOf`. While `rememberBookPageCover` is null the page keeps its own bar
  and its progress card.
- **The finale** plays once, where the last chapter was marked. Whoever marks chapters wraps the mark in
  `BookFinales.findFinishedBy { }` and calls `presentLastOf(books, onOver)`, which opens `BookFinaleNavRoute` and runs
  `onOver` once it is closed, unless the person opened another screen meanwhile. So what a reading brings up comes one after the other: the finale, the day's sheet or banner, then the login
  nudge (`ReadMarkFollowUp` in the reader). The store review is asked for on `BookFinales.settledBooks`.
- With no cover within 3 seconds, or with another screen opened meanwhile, no sheet opens and the finale waits on the
  book's page. There it plays in place (`BookDetailsUiState.Success.isFinalePlaying`), only with the page on top.
- A screen whose cover can't be drawn, its files at hand, sends `OnCoverFail`: the finale then stays unseen for the next visit,
  where closing the sheet or leaving the page would have counted as seen. Files still on their way are no failure, so each app
  tells the two apart: `DeviceCover` (Android), `CoverRead` (Apple), `useFinaleNotDrawn` (web) and
  `CoverView.HasFailed` (Windows).
- An app that doesn't draw the finale says so in its `platformCoversModule`: `BookFinaleSupport(isDrawn = false)`. Then
  nothing opens the route and nothing waits. Turn it on in the pull request that draws the sheet and the page's finale.
- On Android the sheet is `android/feature/book_finale`. On the book's page `rememberIsFinaleStarted` holds the finale until
  the cover is open at the top of the page, since one that started can't be resumed. `toCoverSegment` is the one rule of
  what a book's cover plays, and `replayFinaleOnClick` the tap that plays it again, which only exists once it was seen.
  Someone who stops the page on its way to the top and leaves without going back there leaves the finale, which then
  counts as seen, as leaving in the middle does.
- The app's start (`RefreshCovers`) brings the index and the 66 upright covers, and looks for a new version once a day.
  The series' covers and a book's wide one come when something first observes them. Offline, or without an App Check
  token, there are no covers and no error: the next one observed tries again, a minute later at the soonest.
- `CoverFilesSource` alone knows how the files are reached: a base address, and the grant `get-episode-access` gives.
- `state.json`, written last, says which version is the current one and what of it is there (`CoverLibrary`). A new
  version is downloaded beside it, with everything the device had of the old one, and only then takes its place.
- The files are kept compressed (`CoverStore`): the 66 books in both shapes, their grey copies and the series take 46 MB as
  they come and under 5 MB on disk. The web keeps them in the browser's Cache Storage, which needs a secure page.
- A finale is seen for one completion of the book: `book_finale_seen_<slug>`, a synced preference, holds when the last
  chapter had been read. A chapter unmarked and read again makes that moment newer, so the finale is unseen again without
  anyone erasing the preference, which could undo it on a device whose chapters are still syncing.

### Reports of AI content

`core/ai_content_report` sends what a person reports of the AI's texts to the `report-ai-content` edge function of the
`bible-planner-api` repo, which stores it and emails the team. `SendAiContentReport` answers with one of the failures the
form (`feature/report_ai_content`) has a message for, the daily limit included. The texts reported since the app opened
are kept in memory, by account, for their button to say so (`ObserveReportedAiContent`); the backend answers one reported
before as a success, without counting it.

### Watch link

`core/watch_link` connects a watch to an account without a password, through the `watch-link-*` edge functions of the
`bible-planner-api` repo. The watch calls `StartWatchLink` and shows the code it gets, then `AwaitWatchLinkConnection`,
which polls until the code is approved and signs the watch in with a session of its own (`verifyEmailOtp`), so it
reaches `ObserveAuthenticatedSession` as any login does. The signed in phone, computer or browser approves the typed
code with `ApproveWatchLink` (`feature/connect_watch`). The token is handed out once: a sign-in that fails for a
passing reason is tried again with the same token, never by asking for another. The server only gives a code to a
watch, so `GetCurrentDevice` has to report the platform as `wearos` or `watchos`.

### Test accounts

`core/dev_sign_in` signs a debug build in to a [test account](../getting-started.md#test-accounts) without Google's or
Apple's page. `SignInToTestAccount` asks the `dev-sign-in` edge function of the `bible-planner-api` repo for a one-time
token of the `FREE` or the `PRO` account and verifies it (`verifyEmailOtp`), so the session reaches
`ObserveAuthenticatedSession` as any login does. `IsTestSignInAvailable` is true only in a debug build whose
`DevSignInSecretProvider` gives a secret. Its Koin module is in the common graph, where its provider gives none: the
shared code carries no secret, since whoever has a build can read it. An app that offers the test accounts binds its
own provider over that one, which finds the secret only in a debug build made on a machine that has
`DEV_SIGN_IN_SECRET` in the untracked `local.properties`: the Android app from a string resource only its debug build
type fills (`androidDevSignInModule`), the Wear OS app the same way (`wearAppModule`), the iOS and the Mac app from an
Info.plist key only their Debug build gets (`appleDevSignInModule`, written by `scripts/add-dev-sign-in-secret.sh`), the
Apple Watch app from the same key (`watchPlatformModule`), the agent CLI from the variable its script sets when it runs,
the Windows bridge from the file Gradle writes beside its runtime (`createWindowsDevSignInModule`), and the web from what
only its dev server hands to `startBiblePlanner` (no build of the site reads the key; and the web counts as a debug build
only on `localhost` or `127.0.0.1`, so a dev server opened at another address offers no test account). With a secret,
`LoginUiState.testAccounts` lists the accounts for the login to draw (on the watches, `WatchConnectUiState.Welcome` and
`SessionEnded` list them on Connect), `LoginUiEvent.TestAccountClick` signs in, and `SignInToTestAccountAtLaunch` does
it for the account a launch names (an intent extra on Android and Wear OS, the `-TestAccount` launch argument on iOS, on
the Mac and on the Apple Watch, the `BIBLE_PLANNER_TEST_ACCOUNT` environment variable on Windows, the `test_account`
parameter of the dev server's address on the web). Nothing in the app makes an account Pro: the `PRO` one has a
promotional entitlement in RevenueCat.

## The Windows app

A WinUI 3 app in C# draws the screens: the reading plan with its days, the books, the reader, the annotations and the profile, for now. The shared Kotlin (ViewModels, Room, DataStore, Supabase) runs in
a JVM process the app starts, `:windows:bridge`. Why this way, and the options left out, are in
[the native UI migration](native-ui-migration.md#the-windows-app).

### The projects

| Folder | What it is |
| --- | --- |
| `windows/app` | The WinUI 3 app: windows, pages and nothing a test could check without one |
| `windows/client` | What the app shows and says, with no UI: the bridge's client, the screens' models and the texts |
| `windows/client.tests` | Its tests, on xUnit |
| `windows/cover-check` | A window with [the covers' control](#the-covers) in it, whose pixels CI looks at |
| `windows/bridge` | The JVM process, a Gradle module |
| `windows/contract` | The JSON the Kotlin and the C# tests both read, so the two sides can't disagree about a name |

The texts are Android's `strings.xml` files, linked into `windows/client`, so each one is written and translated once. A
screen links its feature's file in `BiblePlanner.Client.csproj`. Texts only Windows has go in `windows/client/Strings`, in
the same format, which `scripts/check_translations.py` checks too.

Android's texts that say to tap, to hold or to pick from the gallery, or that call this computer an "aparelho", get a version of
their own there, in all three languages even when only one of them says so ("THIS DEVICE" is "ESTE APARELHO" in Portuguese, so
Windows says "THIS PC"). The ones about any of the person's devices stay Android's, and so does "this device" where no language
calls this computer an "aparelho".

The reader's fonts are Android's files too, linked in `BiblePlanner.App.csproj`. `ReaderFonts` names each family as the file
does, which for a variable font may be the name of one of its weights: any other name falls back to the system's font with no error.

Put what has a `MaxWidth` in a `Grid` inside a `ScrollViewer`, never right in it, or it is placed off center and cut.

A model updates the rows it already has instead of making new ones, so a marked day keeps the scroll position and the
focus. A `Hyperlink` in a template takes no event, name or `x:Bind` of its own: the page fails to load. `ReaderPage` sets them once the
text around it loads.

Icons come from Windows' own font (`FontIcon`). What it doesn't have, such as the sparkle of what the AI makes, is in `Drawings`, drawn
as Android does, and shown with `DrawnIcon`.

In XAML, don't give an element the name of a property a template of the same page binds to (`x:Name="Weeks"` and
`{x:Bind Weeks}`): the XAML compiler fails with an internal error that names neither.

Only one copy of the app runs per data folder, since two would write to the same database: opening it again brings the
first to the front (`Program.cs`).

The window opens where it was left. `WindowMemory` keeps its place, its size and whether it was maximized in `window.json`, in
the folder the `APPDATA` variable points to, as the shared code does, and `WindowPlacement` brings it whole into a screen there
is now. The place is in pixels and the size in the app's units, so it is as large on a screen of another scale. Minimized and
full screen are never kept.

### Build and run

On Windows, with JDK 21 (`JAVA_HOME` set) and the .NET 11 SDK:

```powershell
.\gradlew.bat :windows:bridge:bridgeRuntime
```

```powershell
cd windows
dotnet run --project app/BiblePlanner.App.csproj -p:Platform=x64
```

`dotnet test --project client.tests/BiblePlanner.Client.Tests.csproj`, from `windows`, runs the client's tests. The
app keeps its data in `%APPDATA%\com.quare.bibleplanner` and its logs in
`%LOCALAPPDATA%\com.quare.bibleplanner\Logs`: `bridge.log` from the process, `app.log` with what went wrong in the app. For an automated run, `BIBLE_PLANNER_TEST_AREA` (x,y,width,height
in physical pixels) keeps the window inside that area, opens it without taking the focus and leaves `window.json` alone.

### The installer

The app goes to the Microsoft Store as an MSIX package with its own Java, so nobody has to install one:

```powershell
.\gradlew.bat :windows:bridge:bridgeRuntime :windows:bridge:javaRuntime
```

```powershell
cd windows
dotnet build app/BiblePlanner.App.csproj -c Release -p:Platform=x64 -p:Installer=true
```

The package, some 210 MB, is in `windows/app/bin/installer-package`. It is only for x64, which Windows on ARM runs too.

- `javaRuntime` makes the Java with `jlink`, with only the modules the bridge uses. A library that needs another one fails only
  when it is used, with a `NoClassDefFoundError`: add the module to the task's list.
- The version is `version.xcconfig`'s. The identity (`StoreIdentityName`, `StorePublisher` and `StorePublisherName`) is the one the
  Partner Center gave the app, on its "Product identity" page: the Store takes no package with others. Its Store ID is
  `9PLK9PWG0G7W`. For a test package that installs beside the Store's, pass others with `-p:StoreIdentityName=...`: an
  environment variable of that name changes nothing.
- The bridge's folder also has SQLite's DLL, which the library would otherwise copy to the temporary folder on every start and leave there.
  It has no Skia, which nothing here draws with: a call that needs it fails with an `UnsatisfiedLinkError`.
- `app/Licenses` has the notices that the libraries' licenses ask for (see [the notices](../third-party-notices.md)).
- `Package/draw-images.ps1` draws the icons from the shared logo: the package's, the program's (`Assets/AppIcon.ico`) and the title
  bar's (`Assets/TitleIcon.png`, since the bar takes the smallest picture of an `.ico` and stretches it).
- The build signs nothing, since the Store signs what it publishes, and Windows doesn't install an unsigned package.
  CI signs one with a certificate of its own to install and open it (`Package/check-install.ps1`).

The package that goes to the Store is made by the [release](../release-process.md#microsoft-store), with the production keys, which
also sends it. The [`windows-package`](../ci.md#windows-app) workflow makes one by hand. The Store only takes a version above the last
one it got. The first version, the listing and the answers of the submission are in [Microsoft Store](../microsoft-store.md).

The app in `bin/installer` runs without being installed and behaves as an installed one: it reports to the real analytics and
charges real purchases.

Windows gives an installed app a private copy of what it writes to `%APPDATA%`, `%LOCALAPPDATA%` and the registry, and deletes it
with the app. It still reads what was already there, so on a developer's computer it starts from the data and the sign-in of the
runs from the checkout. Once `com.quare.bibleplanner` exists in one of the real folders, though, the installed app writes there and not
in a copy, its logs included. So no test may use the real folders: `check-install.ps1` fails on CI when one was left.

Java reads its command line in the computer's old code page, where a person's name, and so their folder's, may have letters it lacks. So
`BridgeProcess` starts it inside the logs' folder and names the files there without their path: never pass it one of the person's folders.

Two things fail only in an installed app. Java can't connect to a socket file in the temporary folder, which is moved too and which
its network needs, so `BridgeProcess` sends it to TCP. And a program from outside the package, as `cmd`, can't start the package's
`java`: only the app can.

### The bridge

One JSON object per line, in UTF-8 with no byte order mark: requests on the process's stdin, messages on its stdout. Only
the app that started the process holds them, so there is no port or named pipe another program could open. Logs go to
stderr.

| Request | What it does |
| --- | --- |
| `{"type":"open","id":1,"screen":"day","route":2}` | Builds the screen and its ViewModel. The app picks the id. `route` is the id of the back stack's entry it draws, null for a screen of none |
| `{"type":"send","id":1,"event":{…}}` | Sends the screen one of its events |
| `{"type":"close","id":1}` | Clears the ViewModel and frees the id |
| `{"type":"foreground","isForeground":true}` | Tells whether the app is in the foreground, which sync follows |
| `{"type":"returned"}` | The person came back to the window from another one, as from the browser they paid in. It was in the foreground all along |
| `{"type":"appFailure","name":"…","message":"…","frames":[…]}` | A failure of the app itself, for the process to report |

| Message | When |
| --- | --- |
| `{"type":"ready"}` | Once, when requests can be handled |
| `{"type":"state","id":1,"state":{…}}` | The screen opened, and every time its state changes |
| `{"type":"action","id":1,"action":{…}}` | Something happened once, such as a notice to show |
| `{"type":"failure","id":1,"message":"…"}` | A request failed; the other screens go on. `id` is null when the line couldn't be read |

Java knows neither the proxy nor the certificates of Windows, which a company or an antivirus sets. The app passes the proxy set by hand
(`SystemProxy`), not one a script picks, whose search may take seconds on every start, and the process trusts Windows' certificates
along with Java's (`trustWindowsCertificates`).

The process ends when stdin does, so it never outlives the app, crashes included. It then waits for
the saves in progress before it clears the ViewModels, since a screen shows a change before it is saved: a second for any of
them, and up to 15 more while a read mark holds `ReadStatusUpdateLock`. Closing a screen doesn't wait: a save that must
survive it runs in `NonCancellable`, as `UpdateDayReadStatusUseCase` does.
What a screen saves as it closes, such as a note being typed, runs in the `ApplicationScope`, which the process waits for last,
up to 15 seconds more, and the analytics' last events get two. `BridgeProcess` gives up on it only after all of these.

### Navigation

The back stack is the shared `AppBackStack`, as on the web. The `navigation` screen sends its entries, each with an id and
a kind (`RouteKind`), and `RouteHost` in the app opens the screen of what joins it and closes what leaves: pages over the
main screen, what stands beside the last one (the selected verses beside the reader), and a dialog or menu (`IRouteOverlay`) over them. A page another one covers stays open, so going back finds its
place. A dialog's answer goes to its ViewModel, and the dialog closes when its entry
leaves the stack, never by itself.

The main screen's tabs are the app's own state, as on the other UIs. A tab's screen opens the first time the tab does, except
the plan, which the app starts on. The app tells the `navigation` screen which tab it shows and each press on one, only for
the analytics.

The shared code also opens routes only another app draws, such as the one that asks for the notifications. One of those
leaves the stack at once (`ObserveNavigationState`). Don't draw a button that only leads to one.

### A narrow window

The window goes down to 480 units, and Windows breaks a word when its column is narrower than it. So where a title shares
its row with buttons, `SideBySide` measures both, whatever the language and the size of text, and the page moves the buttons
under the title when they don't fit: the day's and the series' on a book's page. The two buttons of today's reading, on Plans, go one
under the other the same way. The episode player moves its time under the
slider, and the reader's bar keeps the picture of its read button and gives up the words.

The profile goes the other way: from 768 units of page, as on the web, its sections stand in two columns under the account
(`ProfilePage.ApplyLayout`), and the keyboard goes down the first before the second.

### Buttons and brushes of its own

`RowButtonStyle`, for a row or an icon, has a copy of the template of Windows' button: only the copy can leave out the box
Windows draws around a disabled one. When the Windows App SDK changes its own template, compare them. `ChapterBrush`, under
the chapters of a book, is the app's own since Windows' brush for it can't be seen on the light theme's cards.

### Signing in

`JvmSignInStarter` asks for Google's or Apple's page and waits ten minutes for its answer on a port only this computer reaches
(`SignInCallbackServer`). supabase-kt's own server listens on the whole network, which makes the firewall ask, and goes away after a
minute without telling. The page brings a code and not the session (PKCE), which only this process can exchange. One the person
cancels gives the buttons back with no error. The bridge is headless, where Java
can't open a browser, so `SignInPages` hands the page to the app, which opens it and shows that the sign-in goes on there. The
session closes the login entry, wherever it is in the stack. Closing the dialog clears its
ViewModel, which stops waiting. supabase-kt keeps the session in Java's preferences, which Windows has in the registry
(`HKCU\Software\JavaSoft\Prefs`), not in `APPDATA`: a run pointed at another folder still shares it.

"Open again" opens that same page, for one closed by accident. Its address carries the sign-in, so it never goes to the log.

A run from a checkout also offers the [test accounts](../getting-started.md#test-accounts), which sign in with no browser:
`:windows:bridge:bridgeRuntime` writes their secret to `build/dev-sign-in.properties`, from the `DEV_SIGN_IN_SECRET` of
`local.properties`, and the app hands its path to the process (`-Dbibleplanner.devSignIn`), as it does with
[App Check's debug token](#the-episodes). The file is beside the runtime and not in it, so an installer never takes it, and an
installed app is no development build either: it shows no such button. With `BIBLE_PLANNER_TEST_ACCOUNT` set to `free` or
`pro`, which the process inherits from the app, such a run starts signed in to that account.

### Connection failures

What keeps a page from loading is told as on the other apps, with the cause the shared code finds (`ConnectionFailureCause`,
crossing as `ConnectionCause`): each screen's state carries it, and `ConnectionFailure`, in the client, is what the page shows
for it (`ConnectionFailureView`), with the drawing of `core/connection`'s own files, linked into the app. The button opens
Windows' Wi-Fi or date and time page, or the network's sign-in page, and the app hands Windows no other address of those kinds
(`OpenableAddress`).

The `connection` screen is open while the app is. Its state is the notice of an outage or of a lost session, and it tells each
failure when to try again: a view watches (`watch`) only while it is in view, and gets a `fixed` action each time. It also tries
when the person comes back from where they fixed it. Windows tells no element that it was hidden, so `FailurePresence` asks
again each time the views move (`Connections.MoveViews`), which also keeps the notice away while a page tells the failure.
The page that explains the trouble is a dialog of the back stack (`connectionTrouble`).

Java can't ask Windows whether the network wants a sign-in, so the bridge asks what Windows itself does
(`WindowsIsBehindCaptivePortal`).

### Notices

What the app says for a moment at the bottom of its window is an `AppNotice`, whose kind picks its icon: an error for what the
person asked for and failed, being offline included, a success for what was done, and information for the rest. So is a refusal
that nothing went wrong in: a limit reached, a wait, or a payment canceled or that may still go through. The client picks the
kind along with the text.

### The profile's photo

Java reads neither WebP nor HEIC, nor how a phone was held (the EXIF turn), so `PhotoFile` reads the picked photo with Windows and
writes an upright JPEG in the temporary folder, whose path is what crosses the bridge. The crop page deletes it. A photo not
uploaded yet has no address: it crosses as a `data:` one, with its bytes.

### Sharing as an image

The app draws the card itself (`ShareCard`), from the texts and colors the `shareVerseImage` screen sends, with the sizes of
Android's `ShareVerseCard`: change both together. The page has the card twice, a small preview and one in its own size out of
sight, which `RenderTargetBitmap` turns into the PNG. Share and Save image sit in a row under what scrolls, so they
stay in view in a low or narrow window. The image never crosses the bridge: the ViewModel is only told it was
shared or saved.

The photo behind the card is the app's own file: Windows reads what was picked and writes it again as a JPEG (`PhotoFile`), the
ViewModel keeps its bytes, and `CardPhoto` pairs the one in the card with its path, so the image itself never crosses.

A color is made with sliders (`ColorSliders`), which the panel of the selected verses and the card share. A drag tells every
point it goes through, and `Echoed` keeps an answer to an older one from taking the slider back, as `EchoedText` does for a
text field.

### The AI studies

The day's page has a card with its own screen (`dayStudyCard`), opened with the day's route, which loads apart from the day.
The card is there from the start, with the room of the longest text it may show, so nothing under it moves when it loads. The day
goes on without it when its screen can't open. `PendingStudyModel` draws a study that isn't there to read (offered, being generated or
failed) for the card and for both study pages, which only differ in the prefix of their texts (`StudyWording`). A day's study that
exists opens by itself once, as on Android. The functions let the desktop through without App Check (see `EXEMPT_PLATFORMS` in
the backend), so studies are generated here too.

Both buttons of the reader that open a chapter's study start it at once, so before the click they say how many are left for free:
the chapter's `freeStudiesLeft`, from the shared badge, which is null for Pro and for a study already generated.

A day read to its last chapter suggests its study, in a dialog of the back stack (`completion`) or in the reader's banner
(`completionBanner`), as the preference says. The banner has no route: the reader's state gives the day a number
(`CompletedDayRegistry`), which its screen opens with. `backgroundStudies` is open while the app is, and draws over every page
the studies whose own page was left, except the one of a day whose page is still under the page in view: that day's card has it,
and the shared code leaves it out, as on the other apps. Only here, a day's page that is in view with its study ready takes the
notice away for good (`seen`, `dismissReadyNotice`), since the person already knows. A chapter's study has no such notice.

The notice has no row of its own: `NoticePlace` stands it over the corner where the text of the page in view ends, above what the
page keeps under its text (the chat's box, the reader's banner), and gives that text the room to scroll past it. It stays out of
a video on the whole screen and of the page that cuts a photo, whose buttons are at the bottom. `TextFocus` leaves that room out of
what the space bar scrolls.

### The AI chat

The whole thread crosses with every word of an answer, so `ChatPageModel` only replaces what changed: the message being written,
and not the conversations or the suggestions. `send` carries its text and the ViewModel clears the draft at once, so the state
that would repeat it may never come: the model remembers what it sent to empty the box. The app opens the list of conversations,
and asks for a new name or a confirmation, by itself, and tells the ViewModel the answer as the steps it knows. The page keeps the
end in view until the person scrolls up.

The Store wants a way to report what the AI writes, so each whole answer and both study pages have a button for it, which only
this app draws. `AiReport` writes the email to support with the text in it, the open tab's for a day's study, cut where an address
gets too long. `ReportDialog` opens it. The text goes nowhere else: the bridge only hears of the clicks, for the analytics
(`NavigationEvent.ReportAiContent`).

### Listening to a chapter

The app plays the audio with Windows' own player (`WindowsAudio`), which decodes the chapters' MP3 and the episodes' AAC and
streams both. The shared code keeps deciding what plays: `WindowsAudioPlayer` and `WindowsMediaSession`, in the bridge, stand for
its player and its media controls, and the `audio` screen, open while the app is, takes their commands to the app in order and
brings back where the voice is, five times a second. In between, the bridge adds the time gone by, since the words are followed
more often than that. Each command starts a new `take`, so a position on its way from before a seek is ignored.

The chapter shows in Windows' media controls, and the keyboard's media keys work (`MediaControls`). The JVM's MP3 decoder, an LGPL
library, stays out of `bridge-runtime`.

The audio is drawn from three screens over the same session. `miniPlayer` is open while the app is and is the bar under every page, the reader included: no reader tells the shared
code it shows (`OnShownChange`), or the bar would step aside for a player the other apps draw in the reader. `player` is a page
of the back stack, which leaves it when the audio stops. `readerListening` opens with each reader and its route, and says the
verse and the word being read, which `ReaderListeningModel` marks on the reader's own verses.

The text goes along with the voice while its verse is in view. A scroll that leaves the verse out stops that, whatever made it
(wheel, touch, keyboard), and a button goes back.

An automated run (`BIBLE_PLANNER_TEST_AREA`) is muted and leaves the media controls alone. It still spends the account's free
chapter: to look at the screens, put a made-up session in place of the bridge's.

### The covers

`CoverView` (`windows/app/Covers`) draws the animated cover of a book or a series: two copies of its Lottie file, the grey one
under the colored one, which is cut from the bottom at the share read. `CoverPicture` and `CoverSegment`, in the client, say
what it shows and are where the numbers of the files' markers are. The page it is in is an `ICoverHost`, whose `CoverStage`
has the bridge the files come from and whether they may move. Windows' own setting for animations is added there.

- It is as wide as it is told and as tall as its drawing. A lower one is cut at the top, where the wide covers have only ground.
- Each has a `cover` screen of its own on the bridge (`CoverFeed`), only while it is near the screen. The state names its book,
  so a cell reused for another leaves out what was on its way.
- A share that changes under another page only rises once the covers' page is back.
- `IsFinalePlaying` turning true colors the whole cover, runs the loop to its end and plays the finale once. It waits until the
  cover is drawn, in view and not paused. `FinaleEnded` comes at the end, or at once where nothing moves, with the last picture
  shown. It never comes for a cover without files, so the finale isn't taken as seen.
- `Fallback` shows where there is no such cover. `IsAvailable` says whether there is one, for a page that looks another way
  without it. `HasFailed` is only for files that are there and can't be drawn: the page and the dialog then send `FailCover`
  for a finale that was asked for (`FinaleNotDrawn`), which leaves it for the next visit.
- The colors are a share of what is seen of the drawing, not of the whole of it, as on the other apps. A cover cut from outside
  says how much that is (`FollowShown`).

[Lottie-Windows](https://github.com/CommunityToolkit/Lottie-Windows) reads the files as they come and turns them into
Windows' own drawing, with [Win2D](https://github.com/microsoft/Win2D) for the shapes. On WinUI 3 it draws every feature the
covers use on all the Windows versions the app runs on, path keyframes included. Its package asks for the whole Windows App SDK, whose AI
libraries the app leaves out, so `Covers/Lottie.props` takes only its library.

It stacks the layers by their number (`ind`), while a Lottie file stacks them by their order in it, and the covers' numbers
start at the ground: as they come, the ground hides the rest. `CoverLayerOrder` numbers them by their order before it reads them.

At the top of a book's page (`BookPage.Cover.cs`) the wide cover goes from edge to edge, or is a card from 600 wide, with the
numbers in `CoverHeader`, in the client. It lies over the page, in both, and `CoverFold` moves it with the scroll: the
expressions run in the compositor, on the same frame as the page, since a cover moved on `ViewChanged` comes apart from the
text under it. The page only says when it folds, and how far a card is from the view (`DistanceFromView`), which the layout
can't tell. It puts the cover and its bar inside the `ScrollViewer`'s own parts, under its scroll bar: beside the
`ScrollViewer` they would hide the scroll bar and swallow the wheel and the keys. Everything of the cover, its line of
passages included, waits for the first drawing, so a page without one is the plain one (`PlainHead`).

A book just finished plays its finale there or, from the reader, the day and the plan, in `BookFinaleDialog`. The page goes back
to its top first. The cover takes no clicks, so what plays the finale again is a button (`ReplayButton`): in the page's content
under the cover, and over the cover in the dialog. It is only there once the finale was seen, or its name would give it away
to Narrator. A cover outside a page, as in a dialog, goes in a `CoverFrame`.

A series' cover goes over the picture the series already has, inside `EpisodePicture`, in the Episodes tab, on the series'
page and on its card on the book's page. The two start on the same drawing, so the picture stays under it: it shows until the
cover is drawn and wherever it may not move. The models say which one moves (`CoverBook`, empty for none), so an episode's picture,
or a page with the switch off, has no `CoverView` at all. It asks for its files only while it may move, Windows' own setting
included: standing still it would show what is already there.

`windows/cover-check` puts the control in a window and looks at the pixels: the grey and the colors, both copies on the same
picture, the finale and what it hides before, Windows' animations off, the wide one as it folds, a series' one over its
picture, and the files let go far from the screen. It draws an invented cover (`Drawing.cs`), since the real ones can't be in
this repository. It changes Windows' settings, so only CI runs it, through `run.ps1`, and keeps the picture of every step when
one is wrong. A new segment or property of the control gets its step there.

### The first reading

Who never downloaded a version and opens a chapter gets the selected one downloaded by itself, with a line that says so. Only
this app does it (`windowsReaderModule`); the others wait for a tap. A version paused or stopped still has its download in
progress, and one deleted leaves a mark on the device (`DeletedVersionRepository`), so neither starts again unasked
(`ObserveReadingBibleUseCase`). Right after a sign-in it waits up to 15 seconds for the account's data, which may bring another
version.

Without a connection a download keeps trying for minutes before it stops, and the network's state says little here, where a
virtual adapter counts as one. So the page goes by the progress: after eight seconds with none, or twenty before
the first chapter, which takes longer to prepare, it says the download stopped, and offers to try again, which starts it over,
or to choose another version. A first run offline doesn't even have the list of versions: trying again loads it first
(`ReadVersionDownloader`).

### Selecting verses

Only here a click leaves the clicked verse alone in the selection, as in the lists of Windows, instead of adding it as a tap does on
the other apps. Ctrl adds it or takes it out, Shift selects from the last verse clicked without it (or takes the phrase being selected
up to the word), and the only verse selected goes away with another click. A verse's number does the same from the keyboard. A finger
or a pen, with no keys to hold, still adds. The click says which one (`VersePick`), and the shared code does it.

### The reading ruler

`ReadingRuler` draws over the text what the wide readers of the other apps do: two shades with a lit band between them,
which goes with the mouse, or by a handle that the arrow keys move too. The shades take no click, so a dimmed verse can
still be selected. `RulerBand`, in the client, is where the band is, never past the text nor under its own buttons. It is
turned on in the reader's appearance menu and off there or from its buttons; the lines are the shared code's to count.

### The keyboard and the controls

A page with a long text (the reader, the studies, the legal texts, the release notes) gives it the focus once it loads, with
`TextFocus`, or the keys that scroll would go to the page's first button. The text draws a line at its top for who uses the keyboard,
instead of an outline around the page (`UseSystemFocusVisuals` is off), and takes the space bar only while it has the focus itself, so
the numbers, the sliders and the ruler keep their keys. The reader takes it again with each chapter it loads in view; the other pages
only the first time, so a text that comes again leaves the focus where it is. The bar of the chapter or the episode
being listened to goes away when it is stopped: if it had the focus, the text of the page in view takes it back, or the page's first
control (`FocusWithin.WatchHiding`).

`ContentDialog` gives the focus to the first thing inside it, whatever `DefaultButton` says. A `RouteDialog` with a link or a button in
its content that must not be pressed as it opens names it in `PassFirstFocusOver`, which keeps it out of the tab order until something
has the focus.

A button whose content is a panel has no name for a screen reader: give it `AutomationProperties.Name`. One with only an icon is at
least 32x32, which `RowButtonStyle` sees to: with another style it sets `MinHeight` itself.
What is read is only softened where its text has the main color (`Visible.DimWhen`): the secondary color is as soft as 4.5:1 allows.

### The contrast

`ContrastColors` gives the app's medium and high contrast by changing the color of a few brushes, which every control
drawn with them then takes at once. Windows locks its own, so App.xaml has them again in a dictionary after Windows'. What
the inside of Windows' controls names by itself, such as a button's text, keeps Windows' colors. Windows' contrast themes
come first: they never read these brushes.

The number of a verse is a `Hyperlink` inside a text, which isn't an element, so a `{ThemeResource}` on it follows Windows'
theme and not the app's. Its color goes through its text block instead (`VerseInk.NumberBrush`). It is the only link with a
color of its own: the others keep the one links come with, which follows the app.

### The episodes

The Episodes tab, a series' page (`EpisodesPage`, `SeriesPage`) and the card of a book's series on its page
(`BookSeriesCard`, whose screen opens beside the book's) draw the shared ViewModels. `mapSeriesEventOrNull` sends what an
episode is to become, which is what the shared toggle takes. A Pro episode asks for the paywall.

An episode opens in its player (`EpisodePlayerPage`), which `windowsEpisodesModule` tells the shared code there is one of:
`isEpisodePlayerScreenDrawn` stays false on the JVM. The shared state moves ten times a second and holds the whole
transcript, so the bridge splits it: the screen's state (`EpisodePlayerState`) only changes with the episode, and what
moves (the position, the scenes, the words over them, the subtitle) goes as `frame` actions. A new field that moves
belongs in `PlayerFrameState`. `EpisodeStage` draws the frames, easing the zoom until the next one, and tells two scenes
apart by a key that a renewed grant doesn't change. The page tells whether it is in view (`setShown`), so the bar under
every page (`EpisodeBar`) steps aside, and whether its window is (`setVisible`), so nothing crosses while it is minimized.
The keys go by the character they type, named as the shared `EpisodePlayerShortcut` does.

The edge functions only give the episodes to an app that passes App Check, and Firebase has none for Windows. In an
installed app the Microsoft Store vouches for it instead (`LoadStoreAppCheckToken`):

1. The process asks `get-windows-app-check`, of the backend, for a ticket.
2. It asks the app for the Store's key with it, through [the `store` screen](#the-microsoft-store).
3. It exchanges the key for a token of an hour. The next ones come from the same key, until the Store refuses it.

Without a key, as for who isn't signed in to the Microsoft Store, no token goes and the tab says it couldn't verify the app.
It asks again after a minute at the earliest, since every call to an edge function wants the token. The Store only answers for
an app it installed, and only once it is certified: a package installed by hand gets no key.

A development build passes with the project's debug token: `:windows:bridge:bridgeRuntime` also writes
`build/app-check-debug.properties`, from the `APP_CHECK_WINDOWS_APP_ID` and `APP_CHECK_WINDOWS_API_KEY` of
`local.properties` and the debug token, and the app hands its path to the process (`-Dbibleplanner.appCheckDebug`).
`FirebaseExchangeDebugToken` trades it for a real token. That class, the cache around it (`CachedAppCheckTokenProvider`) and
`createDebugTokenAppCheckModule` live in `core/provider/app_check`'s `jvmMain`, since the
[agent CLI](../agent-cli.md) passes App Check the same way. The file is beside the runtime and not in it, so an installer
never takes it. A development build without it sends no token.

### The Microsoft Store

Only the app can ask the Store for something, since a desktop app has to give it its window. So the `store` screen, open while
the app is, takes each request to the app as an action (`StoreRequest`) and brings back its answer (`StoreAnswer`), matched by
id. `MicrosoftStore` asks, on the window's thread and always through the same `StoreContext`, and answers a failure too, except
once the window is closing, when whoever asked is ending as well. The Store knows nothing of a run without the package, which gets no key and no review.

`RequestStoreReview` stands for the shared `RequestInAppReview`, so `:core:review` decides when to ask, as on the other
platforms. The Store draws its own dialog (`RequestRateAndReviewAppAsync`), tells a failure soon, and answers for a dialog only
once the person closes it. The shared code records the prompt after the answer, so it doesn't wait for the person: a request the
app got and hasn't answered in 20 seconds counts as shown. One made with the window minimized, over a dialog still up or in an
automated run gets false.

"Rate the app", in the profile, never asks for that dialog: it opens the app's review form in the Store
(`GetAppReviewLinkUseCase`). `OpenableAddress` lets the app open web pages and exactly that address.

### Updates

The same screen carries the updates. `CheckStoreForUpdate` asks whether there is one
([`GetAppAndOptionalStorePackageUpdatesAsync`](https://learn.microsoft.com/en-us/uwp/api/windows.services.store.storecontext.getappandoptionalstorepackageupdatesasync)),
both when the app comes to the foreground and from "Check for updates" in the profile; `:core:in_app_update` decides when to
prompt, in the `inAppUpdate` dialog. The Store looks for one every half an hour at most, ten times a day, and repeats its last
answer in between. A run without the package can't check, and says so. Microsoft doesn't say whether the package the Store lists
has the new version or the one installed, so the prompt names a version only when it is above the one running (`StoreUpdate`), and
an update without one is still offered. `app.log` has both, to settle it once the app is in the Store.

"Update" goes in two steps, with Windows' own question before each, and `StartStoreUpdate` between them:

1. `DownloadUpdateAsync` downloads it while the app goes on. The profile's row says so, and a notice says when it failed.
2. The shared code waits for the window to be in view with nothing playing and no study being generated
   (`IsBackgroundWorkInProgress`, as on Android), and asks for the install (`StoreRequest.Install`, which has no answer).
3. `InstallUpdateAsync` installs that same download, for which Windows closes the app. It gives the app 30 seconds, and Microsoft
   doesn't say what happens meanwhile to a process with no window, as the bridge. So the app ends the bridge before it asks, which
   saves everything as closing the window does. Whoever declines goes back to the main screen, on a new process.

Windows only opens an app again after an update [when it asked for that](https://learn.microsoft.com/en-us/windows/apps/desktop/modernize/desktop-to-uwp-extensions#updates)
(`AppRestart`), and never one that was open for less than a minute.

### The subscription

The paywall (`PaywallPage`) is paid for in the browser, as on the website, and not through the Microsoft Store.
`createWindowsBillingModule` tells the shared billing that this app sells the `windows` offering through its own purchase
link (see [setup_revenuecat.md](../setup_revenuecat.md#5-web-billing)). The bridge is headless, so `CheckoutPages` hands
the checkout's address to the paywall on screen, which opens it and waits. The shared code asks RevenueCat until the
subscription is there and then puts the congratulations in the paywall's place. Who leaves the paywall first, or takes longer than
its ten minutes, still gets Pro: for an hour after a checkout opens, `KeepSubscriptionStatusCurrentUseCase` asks once a minute, and it
asks when the person comes back to the window (`returned`). So it does while RevenueCat hasn't answered at all. A run from a checkout pays in the
sandbox, with a test card; an installed app pays for real.

The profile opens the subscription's page (`SubscriptionPage`). A plan is only changed and canceled in RevenueCat's
subscriber portal here, so `SubscriptionMapper` leaves out what a store's app does: a change that waits for the renewal,
one on its way and Apple's subscriptions. The donations (`DonationDialog`) and the Pix code over them are
dialogs, which nothing opens: `ProfileMapper` hides their row, since the Microsoft Store refuses them (see
[The texts](../microsoft-store.md#the-texts)).

### The profile's help

The release notes and the legal texts are pages, and support, connecting a watch and the phone app are dialogs. The bridge
flattens a legal text's blocks in one shape (`LegalBlockState`), which `LegalBlocks` draws, and a link goes back to it as it
came. The app opens the links, the email app and the clipboard itself. The login dialog's two legal links still open on the
site, since a page would open under it. The release notes leave the Mac's own out (`PlatformReleaseNotesMapper`,
`SavedReleaseNotesMapper`) and start after the first version for Windows (`PlatformVersionsFilter`); while there is none after
it, the page says so.

### The reading reminder

Windows shows a planned notification with the app closed, so the shared `PlannedReadingReminderScheduler` of iOS plans the next
60 days here too. `reminders` is open while the app is: its state is every notification there has to be, and
`ReminderNotifications` puts them in the place of the ones planned before. The app writes their words, which come from Android's
`strings.xml`; the shared code says which title fits the person that day (`ReminderMessageKind`). A click opens the app by an address of its own (`bibleplanner-windows://reminder/...`, see `ReminderLink`), closed
or not. A day read on another device keeps its notification until the app opens, as on the iPhone.

Its buttons are addresses too. "Read now" is the click's. "Mark as read" and "Remind me later" need no window: `Program` reads
the address before it makes one (`Launches`), runs the shared code only for the answer (`WindowlessAnswers`), plans the
notifications again and ends. With the app open, the press goes to it and leaves its window where it is. The `answered` action
says the work is done and its state sent. A button the process ended without answering is told to the next one
(`PressedNotifications`). Any page can open an address of the app, so those two carry a key only this computer knows
(`ReminderKey`), and without it they do nothing. The one put off has the name of its date, so it takes the place of the one
that was shown, at an hour of its own (`snoozed`).

A day read to its end offers the reminder in the dialog that suggests the study, until the offer is answered
(`reminderOffer`). The reader's banner never does.

A run without the package names itself to Windows in the registry, every time it starts (`AppUserModelId` and the address). The
package's manifest says both for the installed app, whose `CreateToastNotifier` takes no name (`PackageIdentity`).

Windows keeps one list of them for the app, so a run on another data folder, or an automated one
(`BIBLE_PLANNER_TEST_AREA`), plans none: they would take the place of the person's own.

### The downloads

`downloads` is open while the app is. Its state is the progress of all the downloads under way together, Bible versions
and episodes alike, which the app shows on its button of the taskbar (`TaskbarProgress`). Its actions tell how each one
ended (`WindowsDownloads`, fed by the two notifiers the other platforms have), and `DownloadNotifications` shows it with
Windows, unless the page in view already does (`RouteHost.Shows`). An episode stopped by the connection only leaves the
bar: it goes on by itself the next time. A click opens the versions or the episode's series, by an address as the
reminder's (`DownloadLink`). There is no notification while one downloads, so none to pause or cancel it from: the
taskbar has the progress, and the page the buttons.

Closing the app cuts its downloads off. An episode goes on by itself the next time it opens, and so does a Bible version
(`ResumeInterruptedBibleVersionDownloads`), which the Mac app doesn't do yet. It starts with the window, never for a
reminder's button. With no connection then, the version is left paused, as a download the person starts.

### Analytics and crash reports

Firebase has no SDK for Windows, so an installed app reports in two other ways, both from the bridge (`di/WindowsReportingModule.kt`):

- **Analytics** go to GA4 by its [Measurement Protocol](https://developers.google.com/analytics/devguides/collection/protocol/ga4),
  through `:core:provider:measurement_protocol`, with the same events as the other platforms and `platform = windows`. See [the analytics docs](../analytics/README.md).
- **Crash reports** go to [Sentry](https://sentry.io): what ends the process, what the shared code logs as an error with its
  exception, as Crashlytics gets, but for requests that failed on the network (`isNetworkFailure`), and the app's own failures, which cross as `appFailure` with their C# stack. The computer's
  name is never sent, and the home folder, named after the person, is `~` in the messages. A crash of Windows' own code, under
  the app, reaches neither side: the Partner Center lists those of the app from the Store.

The keys are `GA_MEASUREMENT_ID`, `GA_MEASUREMENT_API_SECRET` and `SENTRY_DSN` of `local.properties`, which the
`reportingConfig` task writes into the bridge's jar. A build without one leaves that report off. A run from a checkout
(`-Dbibleplanner.debug=true`) sends nothing at all, whatever keys it has.

To see what would be sent, start the bridge without that property, on a folder of its own, with another
`reporting.properties` before the jars in the classpath: a Sentry DSN is an address (`http://key@127.0.0.1:9000/1`), so it can
be a local server's. GA4 answers 204 even to an event it drops; the same body posted to `/debug/mp/collect` says what is wrong.

### Adding a screen

1. In `windows/bridge`, add a package under `screen/` with the state and events as `@Serializable` classes of plain values,
   and a mapper for each. Enums cross by their Kotlin name and dates in ISO format.
2. Add a `create<Name>Screen` to `di/` that builds a `ViewModelBridgeScreen` on a `ViewModelHolder`, and register it by name
   in `CreateScreenFactories.kt`. Behavior goes in the mappers: coverage skips `di`.
3. Add the state's and the events' JSON to `windows/contract`, and a test on each side that reads it.
4. A screen of the back stack also needs its route in `RouteKind`, on both sides, and its page (an `IRoutePage`) or dialog
   in `RouteHost`.

### Starting fast

`./gradlew :windows:bridge:bridgeRuntime` collects the jars into `windows/bridge/build/bridge-runtime`. Measured on one PC
(Intel Core Ultra 7 356H), from starting the process to the reading plan's first loaded state:

| How the process starts | Plan loaded | A click answered |
| --- | --- | --- |
| `agent-cli`, the prototype's bridge | about 6 s, window included | 400 to 600 ms |
| The bridge | 1.8 s | 50 ms |
| The bridge with a class data archive | 0.6 to 0.9 s | 10 to 30 ms |

Only an installed app has the archive, some 60 MB beside its logs. The JVM refuses one made for jars with other dates, and Windows
dates a package's files when it installs them, so it is made on the person's computer (`ClassArchive`): the first run of each
version lists the classes it loads, and once the app closes, the app starts itself with `--make-class-archive`, with no
window and a low priority, and makes the file in half a minute. The JVM's own
way to make it during a run (`-XX:+AutoCreateSharedArchive`) held the first window for 22 s.

For development, point `APPDATA`, `LOCALAPPDATA` and `-Duser.home` at another folder to keep a run away from your own data.

The README's image shows the app on a sample reading, which only a build with a flag has: see
[The README image](../store-listing-screenshots.md#the-readme-image).

### Not there yet

Whether the Store gives a key for a free app, and what it answers who isn't signed in, is only known once the app is
certified: until then no installed app has loaded an episode. The Store's review dialog and the link to the app's review form
were never seen either: both need the app listed and installed from the Store. The same goes for the updates: the check, the
download, the install and the app opening again after it were only written from Microsoft's documentation, and need a second
version in the Store too. The episode
player has no small video over the other pages and no way to change its keys.
The books and the episodes can't be searched by voice, and the
reader's study and its player open over the text, never beside it. While the voice reads a chapter's
title or a verse's heading, no word is marked. The profile has only the rows whose screens are here, and the Pix code is
shown, never shared. A note written by hand only shows its text.

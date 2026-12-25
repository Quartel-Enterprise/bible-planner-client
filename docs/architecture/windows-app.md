## The Windows app

A WinUI 3 app in C# (not built yet) draws the screens. The shared Kotlin (ViewModels, Room, DataStore, Supabase) runs in
a JVM process the app starts, `:windows:bridge`. Why this way, and the options left out, are in
[the native UI migration](native-ui-migration.md#the-windows-app).

### The bridge

One JSON object per line, in UTF-8 with no byte order mark: requests on the process's stdin, messages on its stdout. Only
the app that started the process holds them, so there is no port or named pipe another program could open. Logs go to
stderr.

| Request | What it does |
| --- | --- |
| `{"type":"open","id":1,"screen":"readingPlan"}` | Builds the screen and its ViewModel. The app picks the id |
| `{"type":"send","id":1,"event":{…}}` | Sends the screen one of its events |
| `{"type":"close","id":1}` | Clears the ViewModel and frees the id |
| `{"type":"foreground","isForeground":true}` | Tells whether the app is in the foreground, which sync follows |

| Message | When |
| --- | --- |
| `{"type":"ready"}` | Once, when requests can be handled |
| `{"type":"state","id":1,"state":{…}}` | The screen opened, and every time its state changes |
| `{"type":"failure","id":1,"message":"…"}` | A request failed; the other screens go on. `id` is null when the line couldn't be read |

The process ends when stdin does, so it never outlives the app, crashes included. It then waits for
the saves in progress before it clears the ViewModels, since a screen shows a change before it is saved: a second for any of
them, and up to 15 more while a read mark holds `ReadStatusUpdateLock`. Closing a screen doesn't wait: a save that must
survive it runs in `NonCancellable`, as `UpdateDayReadStatusUseCase` does.

### Adding a screen

1. In `windows/bridge`, add a package under `screen/` with the state and events as `@Serializable` classes of plain values,
   and a mapper for each. Enums cross by their Kotlin name and dates in ISO format.
2. Add a `create<Name>Screen` to `di/` that builds a `ViewModelBridgeScreen` on a `ViewModelHolder`, and register it by name
   in `Main.kt`. Behavior goes in the mappers: coverage skips `di`.
3. Pin the JSON in a test: the C# side reads those names, and nothing else checks that both sides agree.

### Starting fast

`./gradlew :windows:bridge:bridgeRuntime` collects the jars into `windows/bridge/build/bridge-runtime`. Measured on one PC
(Intel Core Ultra 7 356H), from starting the process to the reading plan's first loaded state:

| How the process starts | Plan loaded | A click answered |
| --- | --- | --- |
| `agent-cli`, the prototype's bridge | about 6 s, window included | 400 to 600 ms |
| The bridge | 1.8 s | 50 ms |
| The bridge with a class data archive | 0.6 to 0.9 s | 10 to 30 ms |

The archive (`-XX:ArchiveClassesAtExit=<file>`, then `-XX:SharedArchiveFile=<file>`) takes about 45 MB and accepts jars
only, no class folders. The installer has to make it for the JVM and the jars it ships.

For development, point `APPDATA`, `LOCALAPPDATA` and `-Duser.home` at another folder to keep a run away from your own data.

### Not there yet

The JVM target has no crash reporting and no analytics (`SilentCrashReporter`, `SilentAnalyticsService`), whatever
`-Dbibleplanner.debug` says. Navigation, sign-in and the other screens aren't in the bridge either.

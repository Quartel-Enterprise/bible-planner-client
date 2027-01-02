# Mac app driver

`scripts/mac-app-driver/mac.sh` drives the Debug build of the native Mac app without computer use: it reads the
app's accessibility tree, presses, clicks, types, scrolls, resizes and takes pictures of the app's own window.
Nothing uses the mouse, the keyboard, the focus or the screen, so several sessions can look at the app at once
while someone works on the Mac.

It works on three copies of the build, one per account: signed out (`out`), the free test account (`free`) and the
Pro test account (`pro`). Each copy has its own app bundle, home folder and preferences, and a small library
(`scripts/mac-app-driver/driver.m`) loaded inside the app that takes one command at a time from a file.

It is for looking at a screen and trying a flow. The UI tests still check what must not break, and
[`scripts/agent-cli.sh`](agent-cli.md) is faster for a ViewModel, use case or repository change that draws nothing.

## Quick start

Build the Mac app into the checkout, through the queue and in the background, as every heavy build:

```bash
./scripts/heavy-check.sh xcodebuild -project iosApp/iosApp.xcodeproj -scheme macosApp -configuration Debug -destination 'platform=macOS,arch=arm64' -derivedDataPath iosApp/build/DerivedData build
```

Then make the copies, and start one:

```bash
scripts/mac-app-driver/mac.sh prepare
```

```bash
scripts/mac-app-driver/mac.sh launch pro
```

```bash
scripts/mac-app-driver/mac.sh do pro tree 0
```

```bash
scripts/mac-app-driver/mac.sh shot pro 01-plan
```

```bash
scripts/mac-app-driver/mac.sh quit pro
```

`tree 0` lists every element of the front window: `#index`, role, frame `[x,y WxH]` from the window's top left in
points, label, value, and `DISABLED`, `SELECTED` or `FOCUSED`. `shot` saves
`iosApp/build/mac-app-driver/shots/<account>/<name>.png`, where 1 px is 1 point, so a frame of `tree` is the same
rectangle in the picture. Read the picture with the Read tool.

Run `prepare` again after every build, with the copies quit. `mac.sh` alone prints every command.

## The copies

| | |
| --- | --- |
| Where | `iosApp/build/mac-app-driver/`, which git ignores: `apps/<account>/BiblePlanner.app`, `homes/<account>` (the copy's home folder: database, downloads), `ctl/<account>` (the command file), `shots/<account>`, the built `driver.dylib` |
| Accounts | `free` and `pro` start signed in to the [test accounts](getting-started.md#test-accounts), which takes a build made with the `DEV_SIGN_IN_SECRET` of `local.properties`; `out` starts signed out |
| Preferences | An app with no sandbox writes its preferences to the real `~/Library/Preferences` whatever its home folder is, and the account's session is kept there. So the driver gives every preferences file the copy opens a name of its own, ending in `.driver-<account>-<checkout>`: the copies never share a sign-in, a language or a setting, and a worktree's copies never share one with another checkout's. The window's size and place, StoreKit's and Firebase's bookkeeping are in the copy's file too. Only what a framework would read or write below `NSUserDefaults` can't be renamed, and would land in `com.quare.bibleplanner.BiblePlanner.plist`, the file of every Debug build launched without the sandbox: a run of a copy was seen to leave that file untouched, and `clean` leaves it alone |
| The user's app | The installed app is sandboxed and keeps its data, preferences and account in its container, which the copies never read or write. One thing is shared: the copies keep the app's keychain group, since App Check needs it, so Firebase's installation id and App Check token in the keychain are the same for the three copies and the installed app, and a copy can renew them. Nothing of the account is in the keychain |
| Notifications | macOS keeps the notifications of an app by its bundle id, which the copies share with the installed app. So each copy has a notification center of its own inside the driver (`notifications.m`): nothing it plans reaches the system, nor replaces what the installed app planned, and nothing shows by itself. The app's request for the permission is answered yes with no prompt. The planned ones and the permission last from one launch to the next, until `reset` |
| Signing | The copies are signed again with no sandbox and no hardened runtime, which is what lets the app load the driver. The certificate and the team are read from the build's own signature, so nothing of the kind is written in the script. They keep the build's keychain group, which App Check needs (the episodes). A build signed ad hoc gives ad hoc copies: they run, but the episodes don't open |
| `reset <account>` | Quits the copy and deletes its home folder and its preferences: the next launch is a first launch |
| `clean` | Quits the three copies and deletes them, `iosApp/build/mac-app-driver` and their preferences. The preferences are the one thing outside the checkout, so `finish-task` runs it before it removes a worktree |

`BUILT=<app>` makes `prepare` copy another build, and `IDENTITY=<certificate>` sign with another certificate.
`APP_LANGUAGE=pt-BR` at `launch` picks the app's language. The app then keeps it as its own choice, so the copy's
later launches are in that language too: change it back in the app (Profile, Language), where it can also be
changed without a new launch. Arguments after the account go to the app.

## Commands

`mac.sh do <account> <command>` runs one command inside the app and prints what it says. A window is its number
from `wins`, or `0` for the frontmost sheet, or the main window when no sheet is open. `x` and `y` are points from
the window's top left, as in `tree`.

| Command | What it does |
| --- | --- |
| `wins` | The visible windows and sheets: number, size, place, title |
| `tree <win> [filter]` | The accessibility tree, or only the lines that contain `filter` |
| `press <#n>` | Presses element `#n` of the last `tree` (the indexes change with each `tree`). On a menu button it opens the menu |
| `showmenu <#n>` | Opens the element's context menu |
| `popup`, `pick <Item>`, `closepopup` | The items of the menu that is open, picking one (`Title > Item` for a submenu), closing it. Close an open menu before anything else |
| `focus <#n>`, `setvalue <#n> <text>` | Gives the element the accessibility focus, sets its value |
| `click`, `doubleclick`, `rightclick <win> <x> <y>` | A mouse click at that point |
| `hover <win> <x> <y>` | Moves the mouse there |
| `drag <win> <x1> <y1> <x2> <y2>` | Presses, drags and releases |
| `scroll <win> <x> <y> <dx> <dy>` | Scrolls what is under the point; a negative `dy` shows what is below |
| `key <win> <name\|char> [cmd shift alt ctrl]` | A key: `return`, `tab`, `space`, `delete`, `escape`, the arrows, `pageup`, `pagedown`, `home`, `end`, or one of `a`-`z`, `0`-`9`, `=` `-` `[` `]` `,` `.` `/`. Any other name is refused |
| `postkey <win> <name\|char> [cmd shift alt ctrl]` | The same key, through the event queue (see below) |
| `type <win> <text>` | Inserts the text into the field that has the focus: click the field first |
| `responder <win>` | What has the keyboard focus |
| `escape <win>` | Cancels the sheet or the field, as Escape does |
| `resize <win> <w> <h>`, `minsize <win>` | Resizes the window, keeping its top left, and never under its smallest size; that smallest size |
| `togglesidebar` | Shows or hides the sidebar |
| `appearance light\|dark\|system` | The app's appearance, whatever the Mac's is |
| `menu`, `domenu <Title > Item>` | The menu bar with its shortcuts, and choosing one of its items |
| `notifications [granted\|denied\|ask]` | The planned and the shown notifications (id, time, title, text), the buttons of each category and the permission, which the word sets; the app reads a new permission when it is back in front (`reopen`) or opens again |
| `notify <id> [open\|<action id>]` | Shows a planned notification, or presses it: `open` is the notification itself, and a button goes by the id `notifications` lists |
| `closewindow <win>` | Closes the window, as its red button does. The app quits with its main window, so after that `launch` again |
| `open <url>` | Hands the app a link, as a click on one outside it does |
| `audio` | Each player's rate, position and length |
| `defaults` | The keys of the copy's own preferences |
| `reopen`, `terminate` | The event a click on the Dock icon sends; Quit |
| `shot <win> <path>` | What `mac.sh shot` runs |

How to work with it:

- Read text and find controls with `tree`, which is cheap. Take a `shot` to judge layout, cut text, overlap, colors
  and alignment.
- Prefer `press #n`. If a control has no press, `click` the center of its frame.
- After an action wait a moment (`sleep 1`, more for the network) before `tree` or `shot`. A popover opens about
  two seconds after the sheet it comes from has left.
- The smallest window is a page 420 points wide, plus the sidebar while it shows: `minsize 0` says what it is now,
  and `resize` stops there. Check a layout at that smallest size with the sidebar hidden (`togglesidebar`, then
  `resize 0 420 612`) and showing, and at 760x612, 1100x800 and 1600x1000.
- Use only the copies of your own checkout, and never launch the app from DerivedData or `/Applications` to look
  at it: that one shares the preferences, and so the sign-in, with every other such launch.

## What the driver itself causes

Rule the driver out before calling something a bug.

- **Keys sent outside the event queue.** `key` hands the key straight to the app, so `NSApp.currentEvent` is not
  that key while the app handles it. A view that reads it ignores the key and looks broken: the Return of the
  multi-line fields (the chat, the notes) does. Send it with `postkey`, which goes through the queue. A key with
  Command that a menu item has as its shortcut is done by the menu: the command then says "menu took the key".
- **The window is never really in front.** The driver makes the app believe it is active, its windows key and
  visible, but macOS knows better: a missing focus ring, hover effect or tooltip may be the driver. A click
  sometimes doesn't press a SwiftUI button: try `press`, then `click` again, then a key, before reporting a dead
  control.
- **The standard menus follow the Mac's language.** Edit, View, Window, Help and the items the system adds are in
  the language of the Mac, not the app's: a mix of languages in the menu bar is the driver. The app's own items are
  in the app's language.
- **An open menu may close by itself.** With someone at the Mac, a menu opened in a copy sometimes closes within a
  second or two, or doesn't open, most likely because a menu follows the real mouse and clicks. `pick` right after
  the `press`, and press again when it answers "no menu open". With nobody at the Mac it stays open.
- **Tab can't be judged.** A Tab key doesn't take the focus out of a list, whatever "Keyboard navigation" says in
  System Settings: whether every control can be reached by keyboard needs a person. The arrows, Return, Space,
  Escape and the shortcuts do work.
- `tree` may also list elements of the page underneath in the navigation stack. The picture says what is visible.
- Audio is muted, always: the copies run beside whoever is at the Mac. `audio` tells whether a player plays.
- Accessibility's "enhanced user interface" is on, as with VoiceOver: it is what makes SwiftUI's elements show in
  `tree`.
- A synthetic Escape key doesn't reach a sheet: use `escape`.
- With the Mac's screen locked every picture is white.
- "The driver did not answer in 20 s" means the app's main thread is busy, hung or gone. Look for a new
  `BiblePlanner*.ips` in `~/Library/Logs/DiagnosticReports`, and `sample <pid>` says what a hung app is doing. Then
  `quit` and `launch` again.

## Never press

The copies talk to the production backend, and `free` and `pro` are real accounts that the tests of every platform
use.

- Nothing that leaves the app or needs the user: the Google and Apple sign-in buttons, the buy, subscribe and
  donate buttons (open the Pro screen and read it, never press a purchase), a share destination (opening the share
  menu is fine, picking where to send is not), links that open the browser, Mail or the App Store (Instagram, the
  privacy policy, the terms, rate the app, contact support), anything that makes macOS ask for a
  permission (notifications don't: see [The copies](#the-copies)).
- Never "Delete account". On `free` and `pro`, never "Delete all progress", and don't change the name or the photo.
- Undo whatever you create in an account (a note, a highlight, a saved verse, a reading marked, a setting) before
  you finish, and say what you could not undo.

## Closing

Quit a copy as soon as you have what you needed (`mac.sh quit <account>`), and run `scripts/close-task-apps.sh`
before reporting the task done: it quits every app launched from the checkout, these copies included. Never
`pkill` with a loose pattern, which reaches other sessions' processes. `mac.sh clean` also deletes the copies and
their preferences; `finish-task` runs it for a task that ends.

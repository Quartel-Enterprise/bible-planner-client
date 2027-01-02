# The home screen widgets

The phones' widget shows the day to read and marks it as read, with or without an account. What it shows is resolved
once, in `:core:today_reading`, which the watches' tiles and complications share
([Wear OS](wear-app.md#tile-and-complications), [Apple Watch](watchos-app.md#the-widgets)). Each platform only draws it.

## What is shared

| In `:core:today_reading` | What it answers |
|---|---|
| `ObserveTodayReadingDays` | Today and the six days after it, as if nothing else were read: what is due (`Due`, the first unread day, late or not), what comes next (`UpToDate`) or that the plan is over (`PlanDone`), with the plan's progress |
| `ObserveTodayReading` | The same for today alone, for a platform that can draw again at midnight |
| `MarkTodayWidgetDay` | Marks the drawn day, only while it is still the one to read, and says whether it did |
| `OpenTodayWidget` | The tap: the reader on the day's first unread chapter, as the reading reminder opens it |
| `PrepareReadingData` | The books and the plan's start date, which the app writes when it opens, for a widget placed before that |

The days ahead are for a platform that draws them with no process of the app to ask at midnight, as Apple's do.

## Android

`androidApp/src/main/kotlin/.../widget`, on Jetpack Glance. `ObserveTodayWidgetUiState` joins all that is drawn (the
day, the app's language, its theme, contrast and dynamic colors), and both the drawing (`TodayWidget`) and what asks for
a new one collect it, so they can't disagree.

- **It is drawn again** by `KeepTodayWidgetCurrent` when any of that changes while the process is up, in the app or by
  a sync; by `TodayWidgetDateReceiver` at midnight, when the time zone or the clock changes, and after a restart or
  an update of the app, which drop the alarm. With no widget on the home screen none of this runs.
- **Midnight** is an alarm that doesn't wake the phone, with a window of 10 minutes, the shortest without the exact
  alarm permission. A phone asleep then gets it when it wakes up. It is set again each time the process
  starts, and counted on the clock the widget's date comes from, not on the phone's, which may be wrong.
- **The language and the theme** are the app's own settings. They reach the drawing as parameters, since the system and
  a process with no activity don't know them. With the theme set to follow the system, the launcher switches between the
  two schemes by itself, and takes the wallpaper's colors when dynamic colors are on.
- **"Mark as read"** carries the day it was drawn with (`MarkTodayReadAction`), so a tap on an old drawing marks no
  other day. It works with the app closed, and `WidgetSyncWorker` sends the mark once there is a network, since the
  app syncs only while open.
- **Sizes**: `TodayWidgetSize` has four, from one row of the grid to a card with the plan's progress.
- **The picker** shows `res/layout/today_widget_preview.xml`, a copy of the large size in plain views, and a picture of it
  before Android 12.

## iPhone and iPad

`TodayWidget` is in the extension that also holds the downloads' Live Activities, `iosApp/BibleDownloadWidget`: small and
medium on the Home Screen, and the rectangular, circular and inline ones of the Lock Screen.

- **What it draws.** The extension links no Kotlin and has no database, as the [watch's](watchos-app.md#the-widgets). The app
  leaves it a file in the App Group: `TodayWidgets` (`:shared`, `iosMain`) joins the seven days with the app's language and
  theme, `TodayWidgetPublisher` turns them into text and writes them through `GlanceStore`, and asks for a new drawing only
  when the file changed. Each day starts at its own midnight, so it changes with the app closed. After seven days
  without the app running, the last one stays.
- **"Mark as read"** is `MarkTodayReadIntent`, which iOS runs in the app's process, started in the background if needed:
  `MarkTodayWidgetDay` writes to the app's own database, the file is written again, and only then does the intent end, which
  is when iOS draws the widget. The sync of the mark asks iOS for some more time, and what it doesn't manage to send
  goes up when the app opens.
- **A tap** opens `bibleplanner://today`, with the day and the state drawn, which `TodayWidgetPublisher.open` reads.
- **Before the app is first opened** there is no file, and the widget asks to open the app. So does one in a build signed
  without the App Group.

The files of `iosApp/iosApp/TodayWidget` that the extension also compiles are in its exceptions in `project.pbxproj`, and
so are `DatedGlance` and `GlanceStore` in the watch targets', which share them.

**The App Group** is `group.com.quare.bibleplanner.BiblePlanner$(TEAM_ID)`, in the entitlements and the `Info.plist` of the
app and of the extension. It has to exist in the Apple Developer account and be in both profiles before a signed build:
[the steps](../release-process.md#the-iphone-widgets-app-group).

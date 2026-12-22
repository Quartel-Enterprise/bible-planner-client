# episode_pip_entered

**Tier:** P1 | **Domain:** Episodes

The episode's watch page went into the system's Picture-in-Picture window, or the browser's.

## When it fires

Android: the person leaves the app (home, recents, another app) while a video plays on the watch page, which enters
the system window by itself. iOS: the same, as the page has no Picture-in-Picture button of its own. Web: the
person leaves the tab while a video plays on the watch page and the browser opens the window (or they use its own media
controls' button); it also counts a window still showing the browser's permission question. Leaving the window
(expanding it back or closing it) is not tracked.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnPictureInPictureChange` (manual, only when it becomes active)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The episode's book, lowercased `BookId` name |
| `episode_number` | int | `3` | The episode's number in its series |

## Notes

- Not on the Mac, which draws no Picture-in-Picture window for episodes, nor on a browser without Document
  Picture-in-Picture (only Chromium's desktop browsers have it).
- The web tracks it too, though it binds `SilentAnalyticsService`, so nothing is sent from there yet.

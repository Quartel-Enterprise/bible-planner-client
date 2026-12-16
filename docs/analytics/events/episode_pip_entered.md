# episode_pip_entered

**Tier:** P1 | **Domain:** Episodes

The episode's watch page went into the system's Picture-in-Picture window.

## When it fires

Android: the person leaves the app (home, recents, another app) while a video plays on the watch page, which enters
the system window by itself. iOS: the same when leaving the app, or the system's Picture-in-Picture button. Leaving the
window (expanding it back or closing it) is not tracked.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/viewmodel/EpisodePlayerViewModel.kt` — `EpisodePlayerUiEvent` `OnPictureInPictureChange` (manual, only when it becomes active)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The episode's book, lowercased `BookId` name |
| `episode_number` | int | `3` | The episode's number in its series |

## Notes

- Not on the web or the Mac, which draw no system Picture-in-Picture window for episodes.

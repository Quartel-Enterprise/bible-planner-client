# chapter_listening_control_clicked

**Tier:** P2 | **Domain:** Listening

A playback control of the mini player or the expanded player was used.

## When it fires

Play/pause, resume after an interruption, previous/next verse, previous/next chapter or a jump with the progress bar.

## Trigger source

`feature/read/.../presentation/listening/ReadListeningViewModel.kt` and `miniplayer/ListeningMiniPlayerViewModel.kt` — `OnPlayPauseClick` (manual), `OnUnavailableActionClick` (manual, `retry`) and `OnNextVerseClick`; `feature/read/.../presentation/listening/player/ChapterListeningPlayerViewModel.kt` — `OnPlayPauseClick` (manual), `OnUnavailableActionClick` (manual, `retry`), `OnPreviousVerseClick`, `OnNextVerseClick`, `OnPreviousChapterClick`, `OnNextChapterClick`, `OnSeek`.

On the Wear OS app: `core/watch/.../presentation/listening/WatchListeningPresenter.kt` — `OnPlayPauseClick` (manual), `OnPreviousVerseClick`, `OnNextVerseClick`, `OnNextChapterClick` and `OnRetryClick`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `control` | string | `pause` | `play` \| `pause` \| `resume` \| `next_verse` \| `previous_verse` \| `next_chapter` \| `previous_chapter` \| `seek` \| `retry` (the play or Try again button while the chapter's audio couldn't load) |
| `surface` | string | `mini_player` | Where the control was used: `mini_player` (the bar over the reader, or over any other screen while a chapter plays) \| `player` (the expanded player sheet) \| `watch_player` (the Wear OS app) |

## Notes

- Controls used from the notification, lock screen or headphones are not tracked.

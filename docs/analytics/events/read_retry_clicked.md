# read_retry_clicked

**Tier:** P2 | **Domain:** Reading

Captures the user tapping "retry" after chapter content fails to load on the Read screen. Retry volume signals how often content loading fails from the user's perspective.

## When it fires

The Read screen fails to load chapter content and shows a retry affordance; the user taps it.

## Trigger source

- `feature/read/.../ReadViewModel.kt` — `ReadUiEvent.OnRetryClick`
- `core/watch/.../presentation/reader/WatchReaderPresenter.kt` — `WatchReaderUiEvent.OnRetryClick` (`source=watch_reader`)
- `core/watch/.../presentation/chapter/WatchChapterPresenter.kt` — `WatchChapterUiEvent.OnRetryClick` (`source=watch_chapter`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `watch_reader` | Only on the watch: `watch_reader` \| `watch_chapter` (the passage of an episode) |

## Notes

- Only the click is tracked, not the retry's outcome.

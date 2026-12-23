# chapter_listening_entry_clicked

**Tier:** P1 | **Domain:** Listening

The person tapped one of the listen entry points: of the reader, or of the watch.

## When it fires

Tap on the headphones button of the bottom bar (phone), of the header (tablet/desktop), on the shortcut under the chapter number (phone in vertical reading only), or on the Listen button the panel beside the reader shows while nothing plays (Apple, wide window). The bottom bar, header and side panel buttons always act on the chapter on screen.

## Trigger source

`feature/read/.../presentation/listening/ReadListeningViewModel.kt` — `ReadListeningUiEvent.OnListenClick` (manual, since `is_active` depends on the player state).

On the Wear OS app: `core/watch/.../presentation/today/WatchTodayPresenter.kt` — `WatchTodayUiEvent.OnListenClick`
(`source=watch_today`, the day's reading) and `core/watch/.../presentation/reader/WatchReaderPresenter.kt` —
`WatchReaderUiEvent.OnListenClick` (`source=watch_reader`, that chapter).

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `bottom_bar` | `bottom_bar` \| `header` \| `shortcut` \| `side_panel` \| `watch_today` \| `watch_reader` |
| `is_active` | string | `"false"` | Whether that chapter (or, for `watch_today`, the day's reading) was already playing; when it was, the tap opens the player instead of starting |

## Notes

- On the watch the tap opens the player, which asks for headphones first. A free account past the chapter of the day
  gets a message there, with no unlock sheet and no rewarded ad.
- A free user without the chapter unlocked goes on to the unlock sheet ([unlock_sheet_viewed](unlock_sheet_viewed.md) with `surface=chapter_listening`) or the Pro teaser.
- With `is_active=true` on a wide window, the tap turns the panel beside the reader to the player instead of opening
  the sheet, so no `screen_view` follows.

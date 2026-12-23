# chapter_listening_audio_unavailable

**Tier:** P2 | **Domain:** Listening

Listening was asked for but the chapter's audio could not be loaded, so the player shows why instead of playing.

## When it fires

The player opens a chapter whose audio is neither cached on the device nor returned by the `get-chapter-audio` function, or whose audio has none of the segment's verses. It also fires when the player fails to play a loaded file, which can happen again on each retry of the same chapter.

## Trigger source

`core/chapter_listening/.../domain/controller/ChapterListeningAnalyticsTracker.kt` — `trackOpened`, from `ListeningSegmentLoader.load`, once per chapter opened, and `trackPlaybackFailed` (reason `playback_failed`), from `ChapterListeningControllerImpl.onPlaybackFailed`, once per failed playback.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `mode` | string | `chapter` | `chapter` or `day_reading`, as in [chapter_listening_started](chapter_listening_started.md) |
| `book_id` | string | `gen` | Book of the chapter, lowercased `BookId` |
| `chapter_number` | int | `3` | Chapter number |
| `reason` | string | `no_connection` | `no_connection` (offline and not cached), `not_signed_in` (the session expired), `version_not_enabled` (the version is outside `listening_cloud_versions`), `budget_reached` (the chapter has no audio yet and this month's generation budget is spent), `limit_reached` (the server refused a free user who already listened to every chapter it allows), `unavailable` (the generation or the download failed), `no_verses` (the audio has none of the segment's verses), `playback_failed` (the player could not play the file) |

## Notes

- `budget_reached` counts the people the monthly cap (`chapter_audio_monthly_budget_usd`) turned away; a steady stream of it means the cap is too low.
- `limit_reached` counts free users the app let through and the server refused: a chapter unlocked offline after another device spent the day's unlock, or one played while the access check failed. App versions from before the account-wide count are held to three chapters per rolling 24 hours instead.

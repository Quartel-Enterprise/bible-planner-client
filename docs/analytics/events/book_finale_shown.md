# book_finale_shown

**Tier:** P2 | **Domain:** Books

Captures a book's finale, the animation hidden in its cover until every chapter is read, starting to play. Shows how many people reach it, and whether they see it on the spot or later.

## When it fires

The finale starts, the first time only: in the sheet that opens over the reader, a day or the plan when the last chapter is marked there, or in the cover of the book's own page.

## Trigger source

`core/covers/src/commonMain/kotlin/com/quare/bibleplanner/core/covers/presentation/finale/BookFinalePlayer.kt` — `update(...)`, once the book is finished, its finale unseen and its cover downloaded.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `rut` | Standard param; the book that was finished |
| `surface` | string | `sheet` | Where it plays: `sheet` (over the reader, a day or the plan) \| `page` (in the cover of the book's own page) |
| `reason` | string | `just_finished` | `just_finished` (the last chapter was marked right there) \| `first_visit` (the page of a book finished elsewhere: another device, a watch, a reminder, or before the covers) |

## Notes

- Only while the covers are on (`book_covers_enabled` in Remote Config) and on an app that draws the finale (`BookFinaleSupport`).
- With the animations off, or less motion asked of the system, it fires too: the finished picture shows at once.
- Seen on one device is seen on all. It fires again for the same book only after a chapter was unmarked and read again, or when its cover couldn't be drawn (`OnCoverFail`, see [book_finale_ended](book_finale_ended.md)): then it fires again where the finale plays next.
- Related: [book_completed](book_completed.md), [book_finale_ended](book_finale_ended.md), [book_finale_replayed](book_finale_replayed.md).

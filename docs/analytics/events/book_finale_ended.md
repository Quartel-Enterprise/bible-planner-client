# book_finale_ended

**Tier:** P2 | **Domain:** Books

Captures the end of a finale's first showing, and whether the person stayed until then.

## When it fires

The finale plays to its end (`is_early = false`), or the person closes the sheet or leaves the book's page in the middle (`is_early = true`). Either way it counts as seen.

## Trigger source

`core/covers/src/commonMain/kotlin/com/quare/bibleplanner/core/covers/presentation/finale/BookFinalePlayer.kt` — `onEnd()` and `onLeave()`.

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `rut` | Standard param; the book that was finished |
| `surface` | string | `sheet` | Where it plays: `sheet` (over the reader, a day or the plan) \| `page` (in the cover of the book's own page) |
| `is_early` | string | `false` | Whether it was closed or left before its end |

## Notes

- With the animations off there is nothing to wait for, so it follows [book_finale_shown](book_finale_shown.md) at once with `is_early = false`.
- An app killed in the middle sends nothing, and the finale plays again.
- A finale played again with a tap doesn't send it.
- A cover that couldn't be drawn doesn't either: the finale stays unseen, for the next visit.

# book_read_toggled

**Tier:** P1 | **Domain:** Reading

Captures the "mark all chapters" bulk action on the book details screen. Signals power usage (catching up on already-read books) and is distinct from organic chapter-by-chapter completion.

## When it fires

User taps the mark-all-chapters toggle on the book details screen, or, on the watch, a day's passage that is a whole book.

## Trigger source

`feature/book_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookdetails/presentation/viewmodel/BookDetailsViewModel.kt` — `BookDetailsUiEvent.OnToggleAllChapters` and `BookDetailsUiEvent.OnMarkAllReadClick` (`is_read=true`), and `BookDetailsUiEvent.OnUnmarkAllConfirm` (`is_read=false`)

`core/watch/src/commonMain/kotlin/com/quare/bibleplanner/core/watch/domain/usecase/MarkDayPassageUseCase.kt` — a row of the day, the reader or the player, on a passage that has no chapter of its own

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `genesis` | Book being toggled |
| `is_read` | string | `"true"` | New status: `true` marks all chapters read, `false` clears them |
| `source` | string | `watch_day` | Only on the watch: the screen of the tap |

## Notes

- Clearing a fully read book asks for confirmation first ([book_unmark_all_confirmation_shown](book_unmark_all_confirmation_shown.md)), so `is_read=false` fires only on the confirm tap; a cancelled question fires [book_unmark_all_confirmation_dismissed](book_unmark_all_confirmation_dismissed.md) instead.
- Android, the web, iOS and macOS show the question from the shared state. The desktop screen does not ask: its `is_read=false` is a single click.
- Do not fire one [chapter_read_toggled](chapter_read_toggled.md) per chapter for this bulk action.
- When `is_read=true` this always completes the book, so [book_completed](book_completed.md) fires with `source=toggle_all`.

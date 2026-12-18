# bible_version_search_suggestion_clicked

**Tier:** P2 | **Domain:** BibleVersions

Captures the user tapping one of the "Did you mean:" names under a corrected Bible version search. It tells whether the closest version name the search picked on its own was the wrong one, and how often.

## When it fires

The Bible version search found nothing matching the typed text (neither a name nor an abbreviation), showed the versions of the closest name instead, and listed other names just as close, allowed by the active filters, as "Did you mean:" buttons. The user taps one, which replaces the search text with that name.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnSearchSuggestionClick(suggestion: SearchSuggestionModel<String>)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `version_id` | string | `NVI` | The version whose name was tapped |

## Notes

- A high rate relative to [bible_version_search_used](bible_version_search_used.md) means the search ranks the wrong name first.
- The Books and Episodes tabs report the same action as [books_search_suggestion_clicked](books_search_suggestion_clicked.md) and [episodes_search_suggestion_clicked](episodes_search_suggestion_clicked.md).

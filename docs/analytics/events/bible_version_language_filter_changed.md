# bible_version_language_filter_changed

**Tier:** P2 | **Domain:** BibleVersions

Captures the person narrowing the Bible versions screen to one language, or back to every language.

## When it fires

The person picks a language, or "All languages", in the screen's filter menu.

## Trigger source

`feature/preferences/bible_version/src/commonMain/kotlin/com/quare/bibleplanner/feature/bibleversion/presentation/BibleVersionViewModel.kt` — `BibleVersionUiEvent.OnLanguageFilterSelect(language: Language?)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `language` | string | `pt-BR` | The language picked, as its locale tag (`en`, `pt-BR`, `es`), or `all` for "All languages" |

## Notes

- Related: [bible_version_downloaded_filter_toggled](bible_version_downloaded_filter_toggled.md).

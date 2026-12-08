# books_microphone_selected

**Tier:** P2 | **Domain:** Books

Captures the person choosing which microphone the voice search listens on.

## When it fires

The user picks another input in the "Microphone" picker of the voice search sheet, which then listens on it. The picker only shows on the web (browsers that can recognize a chosen input) and the Mac, with more than one input.

## Trigger source

`feature/books/src/commonMain/kotlin/com/quare/bibleplanner/feature/books/presentation/viewmodel/BookVoiceSearch.kt` — `selectMicrophone`, from `BooksUiEvent.OnMicrophoneSelect`

## Parameters

| Parameter | Type | Description |
| --- | --- | --- |
| `is_default` | string (`"true"` or `"false"`) | Whether the picked input is the system's default one. |

## Notes

- Picking the input already selected fires nothing.
- The input's name and id are never sent: they can name a person or a device.
- Related: [books_microphone_menu_opened](books_microphone_menu_opened.md), [books_voice_search_started](books_voice_search_started.md).

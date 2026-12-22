# legal_document_retry_clicked

**Tier:** P2 | **Domain:** Settings

Counts how often a legal text couldn't be downloaded and the user asked for it again: a device that never saved the text, offline or with the site out of reach.

## When it fires

The user taps "Try again" on the screen of a legal text.

## Trigger source

`feature/legal/src/commonMain/kotlin/com/quare/bibleplanner/feature/legal/presentation/viewmodel/LegalDocumentViewModel.kt` — `LegalDocumentUiEvent.OnRetryClicked`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `page` | string | `privacy` | The text on screen: `privacy` \| `terms` (from `LegalPage`) |

## Notes

- The button only shows with no saved text: a device that has one keeps showing it when a download fails.
- Android, iOS, iPadOS and macOS only: the web opens the site's pages in another tab instead of this screen.

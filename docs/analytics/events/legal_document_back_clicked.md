# legal_document_back_clicked

**Tier:** P2 | **Domain:** Settings

Captures the user leaving the Privacy Policy or the Terms of Service with the back button.

## When it fires

The user taps the back button on the screen of a legal text. The system's back gesture isn't tracked here.

## Trigger source

`feature/legal/src/commonMain/kotlin/com/quare/bibleplanner/feature/legal/presentation/viewmodel/LegalDocumentViewModel.kt` — `LegalDocumentUiEvent.OnBackClicked`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `page` | string | `privacy` | The text on screen: `privacy` \| `terms` (from `LegalPage`) |

## Notes

- The screen itself is covered by [screen_view](screen_view.md) (`legal_document`, `screen`, with `page`).
- Android, iOS, iPadOS and macOS only: the web opens the site's pages in another tab instead of this screen.

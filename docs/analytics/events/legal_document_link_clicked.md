# legal_document_link_clicked

**Tier:** P2 | **Domain:** Settings

Captures the links people follow inside the Privacy Policy and the Terms of Service.

## When it fires

The user taps a link of a legal text.

## Trigger source

`feature/legal/src/commonMain/kotlin/com/quare/bibleplanner/feature/legal/presentation/viewmodel/LegalDocumentViewModel.kt` — `LegalDocumentUiEvent.OnLinkClicked(link)`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `page` | string | `privacy` | The text on screen: `privacy` \| `terms` (from `LegalPage`) |
| `target` | string | `terms` | Where the link goes: `privacy` \| `terms` (that text, or a section of it, in the app) \| `external` (a web page or an e-mail address, outside the app) |

## Notes

- The address itself isn't sent.
- Android, iOS, iPadOS and macOS only: the web opens the site's pages in another tab instead of this screen.

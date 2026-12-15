# episode_link_shared

**Tier:** P1 | **Domain:** Episodes

Captures someone sharing an episode's link (`https://www.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<tag>`) from its watch page. With [episode_link_opened](episode_link_opened.md) it shows how often a shared episode brings someone back, and which way of sharing people use.

## When it fires

When the link leaves the app: the system share sheet was asked for (Android, iPhone and iPad share button, the Mac's share picker, the web popover's "Share via…" where the browser has one), or the link was copied (the web popover's Copy, the right-click menu of the stage on the web, the iPad and the Mac). A copy the browser refused sends nothing. Whether the person then completes the share in the sheet is not observable. Pro episodes are shared like any other.

## Trigger source

`feature/episodes/src/commonMain/kotlin/com/quare/bibleplanner/feature/episodes/presentation/helper/EpisodePlayerSeriesActions.kt` — `EpisodePlayerUiEvent.OnLinkShare`, sent by each platform's watch page once it shared or copied the link itself

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | The episode's book, its `BookId` lowercased |
| `episode_number` | int | `3` | The episode shared |
| `source` | string | `share_button` | Where it was shared from: `share_button` \| `share_popover` \| `context_menu` |
| `type` | string | `copy` | How the link left: `share_sheet` \| `copy` |
| `has_start_time` | boolean | `true` | Whether the link starts at the position (`t=`) rather than at the episode's start |

## Notes

- The link's `lang` is the app's language, which the preview card is drawn in.
- The web's analytics service is silent, so the web sends nothing yet.
- Related: [episode_link_opened](episode_link_opened.md).

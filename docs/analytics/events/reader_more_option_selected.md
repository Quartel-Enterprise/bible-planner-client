# reader_more_option_selected

**Tier:** P2 | **Domain:** Reader

An entry of the reader's "More options" menu was chosen.

## When it fires

Tap on an entry of the menu the overflow button of the reader's top bar opens.

## Trigger source

`feature/read/.../presentation/shortcuts/ReadShortcutsHandler.kt` — `ReadUiEvent.OnMoreOptionSelect`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `option` | string | `annotations` | `appearance` (opens the reading appearance) \| `annotations` (opens Annotations) \| `bible_versions` (opens the Bible version list) \| `vertical_reading` \| `reading_ruler` (the last two flip the reading mode) |

## Notes

- `vertical_reading` is followed by [reader_vertical_reading_toggled](reader_vertical_reading_toggled.md) and `reading_ruler` by [reader_focus_aid_changed](reader_focus_aid_changed.md), both with `source=more_options`: this event is the tap, those are the change.
- `appearance` is followed by [reader_appearance_opened](reader_appearance_opened.md) with `source=more_options`. The menu lists it only where the bar has no button for it: a phone held upright.
- `bible_versions` is followed by [bible_version_manage_clicked](bible_version_manage_clicked.md) with `source=more_options`.
- `appearance`, `annotations` and `bible_versions` are followed by the destination's `screen_view`.
- The web sends `reading_ruler` too: its menu lists the entry since its reader draws the ruler.

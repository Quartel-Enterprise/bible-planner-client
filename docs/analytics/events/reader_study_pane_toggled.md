# reader_study_pane_toggled

**Tier:** P2 | **Domain:** Reader

The person opened or closed the pane beside the text on a wide window. Open, it shows the chapter study or the listening
player; closed, the text has the window to itself.

## When it fires

Tap on the "Side panel" button in the reader's bar, which only shows on a window wide enough for the pane.

## Trigger source

`feature/read/.../presentation/model/ReadUiEvent.kt` — `OnStudyPaneToggleClick`.

## Parameters

| Name | Type | Example | Description |
|------|------|---------|-------------|
| `is_open` | string | `"true"` | Whether the pane is open after the tap |

## Notes

- The choice is remembered on the device, so a reader opened later with the pane already open sends no event.
- An Android foldable half opened like a book always shows the pane and has no button. An open iPhone Duo held on its
  side has one: closing the pane there shows the notes margin.
- What the pane shows is `reader_side_panel_selected`.

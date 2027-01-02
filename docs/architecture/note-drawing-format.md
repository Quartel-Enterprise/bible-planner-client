# Note drawing format

What a person writes by hand in a verse note, as every platform stores it. The strokes are one JSON file per note:
on the device in the app's own data folder, in the account in the private Storage bucket `note-drawings`, as
`<user_id>/<note_id>.json` (`application/json`, 1 MB at most). The row in `verse_notes` only says that there is a
drawing and which one, in `drawing_updated_at`.

UI code never reads this file: it works with `NoteDrawing` (`core/verse_annotations`, `domain/model`), which
`NoteDrawingCodec` turns into it and back.

## The file

```json
{
  "version": 1,
  "updated_at": 1766361600000,
  "canvas_width": 360.0,
  "canvas_height": 240.0,
  "strokes": [
    {
      "tool": "pen",
      "color": "ink",
      "width": 250,
      "curve": "spline",
      "x": [1200, 85, 90],
      "y": [4000, -12, -20],
      "t": [0, 8, 8],
      "w": [250, 4, 3],
      "f": [900, 40, 25]
    }
  ]
}
```

| Field | Meaning |
|---|---|
| `version` | 1. An app that meets a higher one shows no drawing, says so (`NoteDrawingStatus.UNSUPPORTED`), and never writes over it |
| `updated_at` | The row's `drawing_updated_at`, in epoch milliseconds. A download whose value differs from the row is another version of the drawing: it is thrown away and tried again |
| `canvas_width`, `canvas_height` | The size of the canvas the strokes were drawn on, in the units of every position and width. A screen scales by its own width over `canvas_width` |
| `tool` | `pen` or `marker` |
| `color` | `ink`, the theme's own text colour (never a fixed black), or a `HighlightColor` key (`yellow`, `c:200:60`), which the marker uses. An unknown key is drawn in ink |
| `width` | The tool's width, ×100 |
| `curve` | What the points are: `samples`, on the line, or `spline`, the control points of a uniform cubic B-spline |
| `x`, `y` | Positions, ×100 |
| `t` | Milliseconds since the stroke began |
| `w`, `h` | The tip's width and height at the point, ×100. Optional |
| `o` | The tip's opacity, a multiplier of the tool's own, ×1000. Optional |
| `f` | Force, 1 being an average touch, ×1000. Optional |
| `az`, `al` | The pen's azimuth (from the positive x axis towards the positive y one) and altitude (π/2 is upright), in radians ×1000. Optional |

A stroke holds one list per value, not one object per point, and every list is delta-coded: its first number is the
value, each later one the difference from the previous. An optional list is there for every point or not at all.

The file holds what is left on the canvas. What an eraser took is simply not there; its path is never stored.

A new optional field doesn't need a new version, because an unknown one is ignored. Anything that makes version 1 draw
the wrong thing does.

## PencilKit (iPhone, iPad)

`PKStrokePath` keeps the control points of a uniform cubic B-spline, so a stroke is stored as `spline`, point by point,
and comes back unchanged.

| `NoteStroke`, `NoteStrokePoint` | PencilKit |
|---|---|
| `strokeTool` | `PKInk(.pen)` or `PKInk(.marker)` |
| `inkColor` | `ink.color`: black for `null`, the highlight colour otherwise. PencilKit keeps a colour as it looks in the light theme and turns black into white in the dark one by itself; a dynamic colour would be frozen in the theme of the moment. Map back by the tool that drew it, not by comparing colours |
| `positionX`, `positionY` | `location`, with the stroke's `transform` applied first |
| `timeOffsetMillis` | `timeOffset` × 1000 |
| `tipWidth`, `tipHeight` | `size` |
| `tipOpacity`, `touchForce`, `penAzimuth`, `penAltitude` | `opacity`, `force`, `azimuth`, `altitude` |

- The vector eraser (`PKEraserTool(.vector)`) takes whole strokes. The bitmap one leaves strokes with a `mask`, which the
  format has no field for: such a stroke is stored as one `samples` stroke for each of its `maskedPathRanges`.
- PencilKit rounds what it keeps, and hands a stroke back after an edit, an undo or a redo with the `randomSeed` and
  `path.creationDate` it was given. That pair finds the `NoteStroke` it came from (`NoteStrokeLedger`).
- The canvas zooms to `canvas_width` instead of scaling the strokes, so they stay in the note's own units.
- A stroke that came as `samples` (from Android) becomes a path by using its points as control points. They are a few
  pixels apart, so the curve that results stays on them to the eye.

## androidx.ink (Android)

A `StrokeInputBatch` holds samples, so a stroke is stored as `samples`, without `w`, `h` and `o`: ink works the width out
from the pressure.

| `NoteStroke`, `NoteStrokePoint` | androidx.ink |
|---|---|
| `strokeTool` | `StockBrushes.pressurePen()` or `StockBrushes.highlighter()` |
| `inkColor`, `lineWidth` | the `Brush`'s colour, resolved for the theme, and its `size` |
| `positionX`, `positionY` | `StrokeInput.x`, `y`, in canvas units |
| `timeOffsetMillis` | `elapsedTimeMillis` |
| `touchForce` | `pressure` × 4 (pressure runs from 0 to 1, and an average touch is 1 here); back, `force / 4` kept in 0..1 |
| `penAltitude` | π/2 − `tiltRadians` |
| `penAzimuth` | `orientationRadians` |

- Read every stroke through `NoteStroke.toSampledPoints()`: it returns `samples` as they are and follows the curve of a
  `spline`, with the same formula PencilKit uses.
- A batch refuses a repeated position and time, a time that goes back, and a value present in only some of the inputs.
- Force and angles are stored only for a stylus. A finger reports a pressure too, but the screen makes it up, and stored it
  would come back as a pen pressed hard.
- An empty canvas takes the size of the view, in dp, at its first stroke. Drawn on again in a taller view, the canvas keeps
  its width and `canvas_height` grows to the height shown, so what is written below the old bottom stays on the canvas.
- `:android:note_drawing` holds the converter, the canvas and the read-only preview.

## Keep the strokes nobody touched

Turning a stroke into the platform's own and back is close, not exact, and doing it on every save would wear a drawing
down as it goes from one device to another. A canvas keeps the `NoteStroke` each of its strokes came from, sends those
back as they were, and converts only what was drawn since.

## SwiftUI, read-only

`NoteDrawingView` (`iosApp/iosApp/NativeScreens/Shared/NoteDrawing`) draws `NoteStroke.toSampledPoints()` itself, without
PencilKit: the Mac only shows drawings, and a list row or a margin needs no canvas.

## Web

React only shows drawings. `JsNoteDrawing` already brings each stroke as the points the line goes through and the width
at each one.

`NoteDrawingImage` (`web/src/components/note-drawing`) draws them as an SVG: ink with no color is `currentColor`, so it
follows the theme; the marker goes under the pen, each of its strokes see-through as a whole; and a line is cut into
another path where its width changes, since an SVG path has only one. The view keeps the canvas's width and leaves out
the empty paper above and below what is written.

The browser keeps drawings in memory and downloads one only while something shows it: the note editor
(`VerseNotePresenter`), the reader's margin (`NoteMarginPresenter`, one per chapter) or a row of the annotations near
the screen (`NoteDrawingPresenter`). The margin takes the place of the verses' note marks when 220 pixels are free beside
the text (`useMarginWidth`), unless the marks are turned off or the reading ruler is on.

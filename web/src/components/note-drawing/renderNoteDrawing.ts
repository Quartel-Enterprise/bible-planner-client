import { createContext, type ReactNode } from 'react'

/*
 * Why: a list draws a note's drawing far below the screen that knows the shared library, which its tests go without, so
 * the screen gives how to draw one by its note's id.
 */
export const RenderNoteDrawingContext = createContext<(noteId: string) => ReactNode>(() => null)

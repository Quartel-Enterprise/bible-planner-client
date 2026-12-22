import { vi } from 'vitest'

import type { CustomColorPickerState, VerseSelectionEvents, VerseSelectionState } from './model'

export const bookNames: ReadonlyMap<string, string> = new Map([['GEN', 'Genesis']])

export function aSelection(overrides: Partial<VerseSelectionState> = {}): VerseSelectionState {
  return {
    bookId: 'GEN',
    chapterNumber: 3,
    verseNumbers: '1-2, 5',
    presets: [
      { key: 'teal', isLocked: false },
      { key: 'green', isLocked: false },
      { key: 'yellow', isLocked: false },
      { key: 'pink', isLocked: true },
      { key: 'orange', isLocked: true },
      { key: 'purple', isLocked: true },
    ],
    customColors: [],
    activeColorKey: null,
    isSelectionSaved: false,
    hasNote: false,
    customColorPicker: null,
    isProUser: false,
    phraseQuote: null,
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleClose: vi.fn<() => void>(),
    handleWholeVersesClick: vi.fn<() => void>(),
    handleColorClick: vi.fn<(colorKey: string) => void>(),
    handleLockedColorClick: vi.fn<() => void>(),
    handleCustomColorRemoveClick: vi.fn<(colorKey: string) => void>(),
    handleCustomColorPickerOpen: vi.fn<() => void>(),
    handleCustomColorChange: vi.fn<(hue: number, saturation: number, lightness: number) => void>(),
    handleCustomColorCodeChange: vi.fn<(code: string) => void>(),
    handleCustomColorApply: vi.fn<() => void>(),
    handleCustomColorCancel: vi.fn<() => void>(),
    handleToggleSavedClick: vi.fn<() => void>(),
    handleNoteClick: vi.fn<() => void>(),
    handleShareClick: vi.fn<() => void>(),
    handleCopyClick: vi.fn<() => void>(),
  } satisfies VerseSelectionEvents
}

export function aPicker(overrides: Partial<CustomColorPickerState> = {}): CustomColorPickerState {
  return {
    hue: 265,
    saturation: 80,
    minSaturation: 0,
    maxSaturation: 100,
    minLightness: 30,
    maxLightness: 85,
    lightness: 62,
    code: '#9B6DD7',
    codeError: null,
    isApplyEnabled: true,
    ...overrides,
  }
}

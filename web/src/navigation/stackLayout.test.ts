import { describe, expect, it } from 'vitest'

import type { Route } from './model'
import { frameOf, isDialogRoute, isPanelAt, shownScreenIndex, topScreenIndex } from './stackLayout'

/** The kinds whose shared route is a WideDialogNavRoute. */
const wideDialogKinds: ReadonlySet<string> = new Set(['day', 'bible_version', 'contact_support'])

function aStack(...kinds: string[]): Route[] {
  return kinds.map((kind, index) => ({
    id: String(index),
    kind,
    isWideDialog: wideDialogKinds.has(kind),
    day: null,
    deleteNotes: null,
  }))
}

describe('topScreenIndex', () => {
  it('is the last entry that is not a dialog', () => {
    expect(topScreenIndex(aStack('main', 'day', 'delete_notes'))).toBe(1)
    expect(topScreenIndex(aStack())).toBe(-1)
  })
})

describe('contact support', () => {
  it('is a dialog at every width here, though a page on the iPhone', () => {
    const stack = aStack('main', 'contact_support')
    expect(topScreenIndex(stack)).toBe(0)
    expect(topScreenIndex(stack, true)).toBe(0)
  })
})

describe('a day on a wide window', () => {
  it('is a dialog over the screen below it', () => {
    expect(topScreenIndex(aStack('main', 'day'), true)).toBe(0)
    expect(shownScreenIndex(aStack('main', 'day'), true)).toBe(0)
  })

  it('stays under a screen it opened', () => {
    expect(shownScreenIndex(aStack('main', 'day', 'read'), true)).toBe(2)
  })
})

describe('shownScreenIndex', () => {
  it('is the top screen', () => {
    expect(shownScreenIndex(aStack('main', 'day'))).toBe(1)
    expect(shownScreenIndex(aStack('main', 'theme'))).toBe(0)
  })

  it('is the main screen while a book is drawn inside it', () => {
    expect(shownScreenIndex(aStack('main', 'book_details'))).toBe(0)
  })

  it('is the screen pushed over a book', () => {
    expect(shownScreenIndex(aStack('main', 'book_details', 'read'))).toBe(2)
  })

  it('is the main screen while a series is drawn inside it', () => {
    expect(shownScreenIndex(aStack('main', 'episode_series'))).toBe(0)
    expect(shownScreenIndex(aStack('main', 'episode_series', 'login_warning'))).toBe(0)
  })

  it("is a series opened from a book's page, a screen of its own over the book", () => {
    expect(shownScreenIndex(aStack('main', 'book_details', 'episode_series'))).toBe(2)
  })

  it('is nothing for an empty stack', () => {
    expect(shownScreenIndex(aStack())).toBe(-1)
  })
})

describe('isPanelAt', () => {
  it('draws a book and a series inside the main screen right below them', () => {
    expect(isPanelAt(aStack('main', 'book_details'), 1)).toBe(true)
    expect(isPanelAt(aStack('main', 'episode_series'), 1)).toBe(true)
  })

  it('draws a series over a book as a screen', () => {
    expect(isPanelAt(aStack('main', 'book_details', 'episode_series'), 2)).toBe(false)
  })
})

describe('frameOf', () => {
  it("frames a series opened from a book's page, with the phone's tabs under it", () => {
    expect(frameOf('episode_series')).toEqual({ hasBottomBar: true })
  })

  it('leaves a screen outside the frame undefined', () => {
    expect(frameOf('crop_photo')).toBeUndefined()
    expect(frameOf(undefined)).toBeUndefined()
  })
})

describe('isDialogRoute', () => {
  it('takes a wide dialog from the shared route, whatever its kind', () => {
    const route: Route = { id: '0', kind: 'some_screen', isWideDialog: true, day: null, deleteNotes: null }

    expect(isDialogRoute(route, false)).toBe(false)
    expect(isDialogRoute(route, true)).toBe(true)
  })
})

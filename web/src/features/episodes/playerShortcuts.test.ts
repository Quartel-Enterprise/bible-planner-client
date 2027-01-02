import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { isKeyOwned, pressedKey } from '@/lib/playerKeys'
import { ariaKey, keyCaps, supportedShortcuts } from './playerShortcuts'
import { aPlayer } from './testData'

const strings = messages.en.episodePlayer

function press(init: KeyboardEventInit): string | null {
  return pressedKey(new KeyboardEvent('keydown', init))
}

describe('ariaKey', () => {
  it('names the keys as the attribute does, not as the language shows them', () => {
    expect(['space', 'shift+left', 'f', 'shift+n', '+'].map(ariaKey)).toEqual([
      'Space',
      'Shift+ArrowLeft',
      'F',
      'Shift+N',
      'Plus',
    ])
  })
})

describe('pressedKey', () => {
  it('names a letter in lower case, with Shift only when it is held', () => {
    expect(press({ key: 'k' })).toBe('k')
    expect(press({ key: 'N', shiftKey: true })).toBe('shift+n')
  })

  it('reads a capital typed with Caps Lock as the plain letter', () => {
    expect(press({ key: 'K' })).toBe('k')
  })

  it('goes by the character typed for symbols and digits, whatever Shift the layout needs for them', () => {
    expect(press({ key: '?', code: 'IntlRo', shiftKey: true })).toBe('?')
    expect(press({ key: '<', code: 'Comma', shiftKey: true })).toBe('<')
    expect(press({ key: '5', code: 'Digit5', shiftKey: true })).toBe('5')
    expect(press({ key: '5', code: 'Numpad5' })).toBe('5')
  })

  it('takes a character typed with AltGr, which Windows reports as Ctrl and Alt', () => {
    expect(press({ key: '?', ctrlKey: true, altKey: true, modifierAltGraph: true })).toBe('?')
  })

  it('leaves the commands of the system and the browser alone', () => {
    expect(press({ key: 'f', ctrlKey: true })).toBeNull()
    expect(press({ key: 'c', metaKey: true })).toBeNull()
    expect(press({ key: 'ArrowLeft', altKey: true })).toBeNull()
  })

  it('names the keys that type nothing, and ignores the others', () => {
    expect(press({ key: ' ' })).toBe('space')
    expect(press({ key: 'ArrowUp' })).toBe('up')
    expect(press({ key: 'Home' })).toBe('home')
    expect(press({ key: 'Tab' })).toBeNull()
    expect(press({ key: 'Dead' })).toBeNull()
  })
})

describe('isKeyOwned', () => {
  it('leaves Space to a button, but not the letters', () => {
    const button = document.createElement('button')
    expect(isKeyOwned('space', button)).toBe(true)
    expect(isKeyOwned('k', button)).toBe(false)
  })

  it('leaves the arrows, Home and End to a slider, but not the characters', () => {
    const slider = document.createElement('input')
    slider.type = 'range'
    expect(isKeyOwned('left', slider)).toBe(true)
    expect(isKeyOwned('home', slider)).toBe(true)
    expect(isKeyOwned('5', slider)).toBe(false)
  })

  it("gives the left and right arrows of the position slider to the player, and leaves it Home and End", () => {
    const slider = document.createElement('input')
    slider.type = 'range'
    slider.setAttribute('data-seek-slider', '')
    expect(isKeyOwned('left', slider)).toBe(false)
    expect(isKeyOwned('right', slider)).toBe(false)
    expect(isKeyOwned('home', slider)).toBe(true)
  })

  it('leaves every key to a text field', () => {
    const field = document.createElement('textarea')
    for (const key of ['space', 'left', 'k', '?', '5']) expect(isKeyOwned(key, field)).toBe(true)
  })
})

describe('supportedShortcuts', () => {
  it('leaves out what the layout or the browser has not got', () => {
    const names = supportedShortcuts(aPlayer().shortcuts, { hasFullScreen: false, hasTheater: false, hasVolume: false }).map(
      ({ shortcut }) => shortcut,
    )

    for (const name of ['full_screen', 'theater_mode', 'volume_up', 'volume_down']) expect(names).not.toContain(name)
    expect(names).toContain('mute')
    expect(names).toHaveLength(aPlayer().shortcuts.length - 4)
  })

  it('keeps a shortcut whose key another one took, so the list can give it a new one', () => {
    const shortcuts = [
      { shortcut: 'mute', group: 'picture_and_sound', keys: [], isEditable: true, emptySlotCount: 1 },
    ]

    expect(supportedShortcuts(shortcuts, { hasFullScreen: true, hasTheater: true, hasVolume: true })).toEqual(shortcuts)
  })
})

describe('keyCaps', () => {
  it('draws Shift as a cap of its own', () => {
    expect(keyCaps('shift+n', strings)).toEqual({ caps: ['Shift', 'N'], spoken: null })
  })

  it('says the name of an arrow, whose cap is a sign', () => {
    expect(keyCaps('left', strings)).toEqual({ caps: ['←'], spoken: 'Left arrow' })
  })
})

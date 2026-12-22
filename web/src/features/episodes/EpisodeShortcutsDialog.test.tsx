import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { EpisodePlayerContent } from './EpisodePlayerContent'
import type { EpisodePlayer, EpisodePlayerShortcutEdit } from './model'
import { aPlayer, aPlayerState, fakePlayerEvents } from './testData'

function anEdit(overrides: Partial<EpisodePlayerShortcutEdit> = {}): EpisodePlayerShortcutEdit {
  return {
    shortcut: 'subtitles',
    key: 'c',
    refusal: null,
    refusedKey: null,
    conflictingShortcut: null,
    ...overrides,
  }
}

function renderList(overrides: Partial<EpisodePlayer> = {}) {
  const events = fakePlayerEvents()
  render(
    <EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'shortcuts', ...overrides }))} events={events} />,
  )
  return { events, dialog: within(screen.getByRole('dialog', { name: 'Keyboard shortcuts' })) }
}

const conflict = anEdit({ refusal: 'conflict', refusedKey: 'f', conflictingShortcut: 'full_screen' })

describe("changing the player's keys", () => {
  it('starts with the key that was clicked, and only the ones that can change are buttons', () => {
    const { events, dialog } = renderList()

    fireEvent.click(dialog.getByRole('button', { name: 'Change Play or pause: K' }))

    expect(events.handleShortcutKeyClick.mock.calls).toEqual([['play_pause', 'k']])
    expect(dialog.queryByRole('button', { name: /0 to 9|Up arrow|Keyboard shortcuts/ })).toBeNull()
  })

  it('offers the empty slot of a shortcut whose key another one took', () => {
    const shortcuts = aPlayer().shortcuts.map((item) =>
      item.shortcut === 'mute' ? { ...item, keys: [], emptySlotCount: 1 } : item,
    )
    const { events, dialog } = renderList({ shortcuts })

    fireEvent.click(dialog.getByRole('button', { name: 'Change Mute: No key' }))

    expect(events.handleShortcutKeyClick.mock.calls).toEqual([['mute', null]])
  })

  it('sends the next key by its name, even one that does something in the dialog', () => {
    const { events, dialog } = renderList({ shortcutEdit: anEdit() })
    const waiting = dialog.getByRole('button', { name: 'Subtitles: Press a key' })

    fireEvent.keyDown(waiting, { key: 'Shift' })
    fireEvent.keyDown(waiting, { key: 'V', shiftKey: true })
    fireEvent.keyDown(waiting, { key: ' ' })
    fireEvent.keyDown(waiting, { key: '?' })
    fireEvent.keyDown(waiting, { key: 'ArrowLeft', repeat: true })

    expect(events.handleShortcutNewKeyPress.mock.calls).toEqual([['shift+v'], ['space'], ['?']])
    expect(events.handleSheetDismiss).not.toHaveBeenCalled()
  })

  it.each([{ key: 'r', ctrlKey: true }, { key: 'd', altKey: true }, { key: 'F5' }])(
    'refuses a command, which the browser still does: %o',
    (command) => {
      const { events, dialog } = renderList({ shortcutEdit: anEdit() })

      const isDefaultAllowed = fireEvent.keyDown(dialog.getByRole('button', { name: 'Subtitles: Press a key' }), command)

      expect(events.handleShortcutNewKeyPress.mock.calls).toEqual([[null]])
      expect(isDefaultAllowed).toBe(true)
    },
  )

  it('leaves the key as it was on Escape, with the list still open', () => {
    const { events, dialog } = renderList({ shortcutEdit: anEdit() })

    fireEvent.keyDown(dialog.getByRole('button', { name: 'Subtitles: Press a key' }), { key: 'Escape' })

    expect(events.handleShortcutEditCancelClick).toHaveBeenCalledOnce()
    expect(events.handleSheetDismiss).not.toHaveBeenCalled()
  })

  it('says which shortcut has the key, and takes it with the button or Enter', () => {
    const { events, dialog } = renderList({ shortcutEdit: conflict })

    expect(dialog.getByText('F is already used by “Full screen”.')).toBeTruthy()
    fireEvent.click(dialog.getByRole('button', { name: 'Replace' }))
    fireEvent.keyDown(dialog.getByRole('button', { name: 'Subtitles: Press a key' }), { key: 'Enter' })

    expect(events.handleShortcutReplaceClick).toHaveBeenCalledTimes(2)
  })

  it('leaves Enter and Space to the buttons of the conflict', () => {
    const { events, dialog } = renderList({ shortcutEdit: conflict })

    fireEvent.keyDown(dialog.getByRole('button', { name: 'Cancel' }), { key: 'Enter' })
    fireEvent.keyDown(dialog.getByRole('button', { name: 'Cancel' }), { key: ' ' })

    expect(events.handleShortcutReplaceClick).not.toHaveBeenCalled()
    expect(events.handleShortcutNewKeyPress).not.toHaveBeenCalled()
  })

  it('says why a key was refused', () => {
    const { dialog } = renderList({ shortcutEdit: anEdit({ refusal: 'reserved', refusedKey: 'up' }) })

    expect(dialog.getByText('The Up arrow key can’t be used for another action.')).toBeTruthy()
    expect(dialog.queryByRole('button', { name: 'Replace' })).toBeNull()
  })

  it('restores the default keys only once one changed', () => {
    const { events, dialog } = renderList({ isAnyShortcutChanged: true })

    fireEvent.click(dialog.getByRole('button', { name: 'Restore default keys' }))

    expect(events.handleShortcutsRestoreClick).toHaveBeenCalledOnce()
  })

  it('greys the restore out while every key is its default', () => {
    const { dialog } = renderList()

    expect(dialog.getByRole<HTMLButtonElement>('button', { name: 'Restore default keys' }).disabled).toBe(true)
  })
})

describe('the keys the page shows', () => {
  it('names the key the person chose on its button, and none once another shortcut took it', () => {
    const shortcuts = aPlayer().shortcuts.map((item) => {
      if (item.shortcut === 'mute') return { ...item, keys: ['shift+m'] }
      return item.shortcut === 'subtitles' ? { ...item, keys: [], emptySlotCount: 1 } : item
    })
    render(<EpisodePlayerContent state={aPlayerState(aPlayer({ shortcuts }))} events={fakePlayerEvents()} />)

    expect(screen.getByRole('button', { name: 'Mute' }).title).toBe('Mute (Shift+M)')
    expect(screen.getByRole('button', { name: 'Subtitles: on' }).title).toBe('Subtitles: on')
  })

  it('opens the list from the settings', () => {
    const events = fakePlayerEvents()
    render(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'settings' }))} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Keyboard shortcuts' }))

    expect(events.handleSheetOpen.mock.calls).toEqual([['shortcuts']])
  })
})

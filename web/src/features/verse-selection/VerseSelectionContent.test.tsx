import { fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { revealSelectedPhrase } from '@/features/read/revealPhrase'
import { I18nProvider } from '@/i18n/I18nProvider'
import { VerseSelectionContent } from './VerseSelectionContent'
import type { VerseSelectionState } from './model'
import { aPicker, aSelection, bookNames, fakeEvents } from './testData'

vi.mock('@/features/read/revealPhrase', () => ({ revealSelectedPhrase: vi.fn() }))

function renderPanel(state: VerseSelectionState, events = fakeEvents()) {
  const view = render(<VerseSelectionContent state={state} bookNames={bookNames} events={events} />)
  const show = (next: VerseSelectionState) => {
    view.rerender(<VerseSelectionContent state={next} bookNames={bookNames} events={events} />)
  }
  return { events, show, ...view }
}

// Why: the square itself is drawn for the pointer only; the keyboard and screen readers use the two sliders over it.
function colorSquare(): HTMLElement {
  const square = screen.getByRole('group', { name: 'Saturation and brightness' }).querySelector('[data-square]')
  if (!(square instanceof HTMLElement)) throw new Error('No color square')
  return square
}

function palette(): HTMLElement {
  return screen.getByRole('group', { name: 'Highlight color' })
}

const custom = { key: 'c:200:60', hue: 200, saturation: 80, lightness: 60 }

describe('VerseSelectionContent', () => {
  afterEach(() => {
    document.documentElement.style.removeProperty('--bottom-overlay-height')
  })

  it('scrolls to the phrase as it opens, not as it comes back from under another screen', () => {
    const props = { state: aSelection({ phraseQuote: 'the serpent' }), bookNames, events: fakeEvents() }
    const opened = render(<VerseSelectionContent {...props} />)
    expect(revealSelectedPhrase).toHaveBeenCalledOnce()
    opened.unmount()

    render(<VerseSelectionContent {...props} isReturning />)
    expect(revealSelectedPhrase).toHaveBeenCalledOnce()
  })

  it('names the panel by the selected verses and closes it once, from its button or Escape', () => {
    const { events } = renderPanel(aSelection())

    const panel = screen.getByRole('region', { name: 'Genesis 3:1-2, 5' })
    expect(within(panel).getByRole('heading', { level: 2 }).textContent).toBe('Genesis 3:1-2, 5')
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('button', { name: 'Copy' }), { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
  })

  it('closes on Escape from inside the panel', () => {
    const { events } = renderPanel(aSelection())

    fireEvent.keyDown(screen.getByRole('button', { name: 'Teal' }), { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
  })

  it('closes on Escape with the focus outside the panel, on the verse just clicked', () => {
    const verse = document.body.appendChild(document.createElement('span'))
    verse.tabIndex = 0
    const { events } = renderPanel(aSelection())

    verse.focus()
    fireEvent.keyDown(verse, { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
    verse.remove()
  })

  it('leaves an Escape that a menu or dialog over the page already handled', () => {
    const dialog = document.body.appendChild(document.createElement('div'))
    dialog.addEventListener('keydown', (event) => {
      event.preventDefault()
    })
    const { events, unmount } = renderPanel(aSelection())

    fireEvent.keyDown(dialog, { key: 'Escape' })
    unmount()
    fireEvent.keyDown(document.body, { key: 'Escape' })

    expect(events.handleClose).not.toHaveBeenCalled()
    dialog.remove()
  })

  it('runs the copy click handler before sending the copy, inside the click', () => {
    const calls: string[] = []
    const events = fakeEvents()
    events.handleCopyClick.mockImplementation(() => {
      calls.push('event')
    })
    render(
      <VerseSelectionContent
        state={aSelection()}
        bookNames={bookNames}
        events={events}
        onCopyClick={() => {
          calls.push('copy started')
        }}
      />,
    )

    fireEvent.click(screen.getByRole('button', { name: 'Copy' }))

    expect(calls).toEqual(['copy started', 'event'])
  })

  it('reserves its height at the page bottom while it shows', () => {
    const { unmount } = renderPanel(aSelection())

    expect(document.documentElement.style.getPropertyValue('--bottom-overlay-height')).toBe('0px')
    unmount()
    expect(document.documentElement.style.getPropertyValue('--bottom-overlay-height')).toBe('')
  })

  it('stands beside the text on a desktop, giving its width instead of its height', () => {
    const matchMedia = vi
      .spyOn(window, 'matchMedia')
      .mockImplementation(
        (query) =>
          ({ matches: true, media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }) as unknown as MediaQueryList,
      )
    const { unmount } = renderPanel(aSelection())

    expect(document.documentElement.style.getPropertyValue('--side-overlay-width')).toBe('0px')
    expect(document.documentElement.style.getPropertyValue('--bottom-overlay-height')).toBe('')
    unmount()
    expect(document.documentElement.style.getPropertyValue('--side-overlay-width')).toBe('')
    matchMedia.mockRestore()
  })

  it('quotes the selected phrase and goes back to its whole verse', () => {
    const { events, show } = renderPanel(aSelection({ phraseQuote: 'the serpent' }))

    expect(screen.getByText('Phrase selected')).toBeTruthy()
    expect(screen.getByText('“the serpent”')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Whole verse' }))
    expect(events.handleWholeVersesClick).toHaveBeenCalledOnce()

    show(aSelection())
    expect(screen.queryByRole('button', { name: 'Whole verse' })).toBeNull()
  })

  it('applies a preset, pressing the one the selection has, and sends a locked one to the paywall', () => {
    const { events } = renderPanel(aSelection({ activeColorKey: 'green' }))

    expect(within(palette()).getByRole('button', { name: 'Green', pressed: true })).toBeTruthy()
    fireEvent.click(within(palette()).getByRole('button', { name: 'Teal', pressed: false }))
    fireEvent.click(within(palette()).getByRole('button', { name: 'Pink, Pro only' }))

    expect(events.handleColorClick).toHaveBeenCalledExactlyOnceWith('teal')
    expect(events.handleLockedColorClick).toHaveBeenCalledOnce()
  })

  it('opens the custom color picker from its button, which says when it needs Pro', () => {
    const { events, rerender } = renderPanel(aSelection())

    fireEvent.click(within(palette()).getByRole('button', { name: 'Add custom color, Pro only' }))
    expect(events.handleCustomColorPickerOpen).toHaveBeenCalledOnce()

    rerender(<VerseSelectionContent state={aSelection({ isProUser: true })} bookNames={bookNames} events={events} />)
    expect(within(palette()).getByRole('button', { name: 'Add custom color' })).toBeTruthy()
  })

  it('names each custom color apart from the others and from the picker button', () => {
    const other = { key: 'c:20:50', hue: 20, saturation: 80, lightness: 50 }
    renderPanel(aSelection({ customColors: [custom, other], isProUser: true }))

    const names = within(palette())
      .getAllByRole('button')
      .slice(-3)
      .map((button) => button.getAttribute('aria-label'))
    expect(names).toEqual(['Custom color 1', 'Custom color 2', 'Add custom color'])
  })

  it('applies a custom color on a click and asks to remove it from its context menu or the Delete key', () => {
    const { events } = renderPanel(aSelection({ customColors: [custom], activeColorKey: custom.key }))

    const swatch = within(palette()).getByRole('button', { name: 'Custom color 1', pressed: true })
    fireEvent.click(swatch)
    fireEvent.keyDown(swatch, { key: 'Delete' })
    fireEvent.contextMenu(swatch)
    fireEvent.click(screen.getByRole('menuitem', { name: 'Remove from the palette' }))

    expect(events.handleColorClick).toHaveBeenCalledExactlyOnceWith(custom.key)
    expect(events.handleCustomColorRemoveClick.mock.calls).toEqual([[custom.key], [custom.key]])
    expect(screen.getByText('Right-click or press and hold a custom color to remove it from the palette')).toBeTruthy()
  })

  it('skips the click that ends a long press opening the context menu', () => {
    const { events } = renderPanel(aSelection({ customColors: [custom] }))

    const swatch = within(palette()).getByRole('button', { name: 'Custom color 1' })
    fireEvent.contextMenu(swatch)
    fireEvent.click(swatch)

    expect(events.handleColorClick).not.toHaveBeenCalled()
  })

  it('mixes a custom color from the picker and applies or cancels it', () => {
    const { events } = renderPanel(aSelection({ customColorPicker: aPicker() }))

    const hue = screen.getByRole<HTMLInputElement>('slider', { name: 'Hue' })
    const saturation = screen.getByRole<HTMLInputElement>('slider', { name: 'Saturation' })
    const brightness = screen.getByRole<HTMLInputElement>('slider', { name: 'Brightness' })
    expect(hue.value).toBe('265')
    expect(saturation.value).toBe('80')
    expect(brightness.value).toBe('62')
    fireEvent.change(hue, { target: { value: '120' } })
    fireEvent.change(saturation, { target: { value: '79' } })
    fireEvent.change(brightness, { target: { value: '72' } })
    fireEvent.click(screen.getByRole('button', { name: 'Apply color' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleCustomColorChange.mock.calls).toEqual([
      [120, 80, 62],
      [120, 79, 62],
      [120, 79, 72],
    ])
    expect(saturation.getAttribute('aria-valuetext')).toBe('79%')
    expect(brightness.getAttribute('aria-valuetext')).toBe('72%')
    expect(events.handleCustomColorApply).toHaveBeenCalledOnce()
    expect(events.handleCustomColorCancel).toHaveBeenCalledOnce()
  })

  it('gives the square the ranges the ViewModel sends', () => {
    renderPanel(aSelection({ customColorPicker: aPicker() }))

    const saturation = screen.getByRole('slider', { name: 'Saturation' })
    const brightness = screen.getByRole('slider', { name: 'Brightness' })

    expect([saturation.getAttribute('min'), saturation.getAttribute('max')]).toEqual(['0', '100'])
    expect([brightness.getAttribute('min'), brightness.getAttribute('max')]).toEqual(['30', '85'])
    expect(screen.getByRole('group', { name: 'Saturation and brightness' })).toBeTruthy()
  })

  it('picks the saturation and the lightness where the pointer presses and drags on the square', () => {
    const { events } = renderPanel(aSelection({ customColorPicker: aPicker() }))
    const square = colorSquare()
    square.getBoundingClientRect = () => new DOMRect(10, 20, 200, 110)
    square.setPointerCapture = () => undefined

    fireEvent.pointerMove(square, { pointerId: 1, clientX: 60, clientY: 75 })
    fireEvent.pointerDown(square, { pointerId: 1, clientX: 60, clientY: 75 })
    fireEvent.pointerDown(square, { pointerId: 2, clientX: 200, clientY: 30 })
    fireEvent.pointerMove(square, { pointerId: 2, clientX: 200, clientY: 30 })
    fireEvent.pointerMove(square, { pointerId: 1, clientX: 500, clientY: -40 })
    fireEvent.pointerUp(square, { pointerId: 1 })
    fireEvent.pointerMove(square, { pointerId: 1, clientX: 10, clientY: 130 })

    expect(events.handleCustomColorChange.mock.calls).toEqual([
      [265, 25, 58],
      [265, 100, 85],
    ])
  })

  it('takes the color back from a typed code when the square is pressed where its thumb already is', () => {
    const { events, show } = renderPanel(aSelection({ customColorPicker: aPicker() }))
    fireEvent.change(screen.getByRole('textbox', { name: 'Color code (hex or RGB)' }), { target: { value: '#9b6dd' } })
    show(aSelection({ customColorPicker: aPicker({ code: '#9b6dd', isApplyEnabled: false }) }))
    const square = colorSquare()
    square.getBoundingClientRect = () => new DOMRect(0, 0, 100, 55)
    square.setPointerCapture = () => undefined

    fireEvent.pointerDown(square, { pointerId: 1, clientX: 80, clientY: 23 })

    expect(events.handleCustomColorCodeChange.mock.calls).toEqual([['#9b6dd']])
    expect(events.handleCustomColorChange.mock.calls).toEqual([[265, 80, 62]])
  })

  it('leaves the square alone on a right click', () => {
    const { events } = renderPanel(aSelection({ customColorPicker: aPicker() }))
    const square = colorSquare()
    square.getBoundingClientRect = () => new DOMRect(0, 0, 100, 55)
    square.setPointerCapture = () => undefined

    fireEvent.pointerDown(square, { pointerId: 1, pointerType: 'mouse', button: 2, clientX: 10, clientY: 10 })

    expect(events.handleCustomColorChange).not.toHaveBeenCalled()
  })

  it('sends a typed color code, keeping what is typed and moving the square and the hue bar to what the ViewModel reads', () => {
    const { events, show } = renderPanel(aSelection({ customColorPicker: aPicker() }))
    const field = () => screen.getByRole<HTMLInputElement>('textbox', { name: 'Color code (hex or RGB)' })
    expect(field().value).toBe('#9B6DD7')

    fireEvent.change(field(), { target: { value: '#3a7bd5' } })
    show(aSelection({ customColorPicker: aPicker({ hue: 215, saturation: 65, lightness: 53, code: '#3A7BD5' }) }))

    expect(events.handleCustomColorCodeChange.mock.calls).toEqual([['#3a7bd5']])
    expect(field().value).toBe('#3a7bd5')
    expect(screen.getByRole<HTMLInputElement>('slider', { name: 'Hue' }).value).toBe('215')
    expect(screen.getByRole<HTMLInputElement>('slider', { name: 'Saturation' }).value).toBe('65')
    expect(screen.getByRole<HTMLInputElement>('slider', { name: 'Brightness' }).value).toBe('53')
  })

  it('shows the code of the color the hue bar mixes once it moves after a typed code', () => {
    const { events, show } = renderPanel(aSelection({ customColorPicker: aPicker() }))
    const field = () => screen.getByRole<HTMLInputElement>('textbox', { name: 'Color code (hex or RGB)' })
    fireEvent.change(field(), { target: { value: '#3a7bd5' } })
    show(aSelection({ customColorPicker: aPicker({ hue: 215, saturation: 65, lightness: 53, code: '#3a7bd5' }) }))

    fireEvent.change(screen.getByRole('slider', { name: 'Hue' }), { target: { value: '120' } })
    show(aSelection({ customColorPicker: aPicker({ hue: 120, saturation: 65, lightness: 53, code: '#59C959' }) }))

    expect(events.handleCustomColorChange.mock.calls).toEqual([[120, 65, 53]])
    expect(field().value).toBe('#59C959')
  })

  it('says why a typed code names no color, and holds the apply button meanwhile', () => {
    const invalid = { isApplyEnabled: false }
    const { events, show } = renderPanel(
      aSelection({ customColorPicker: aPicker({ ...invalid, code: 'blue', codeError: 'not_a_code' }) }),
    )
    const field = screen.getByRole('textbox', { name: 'Color code (hex or RGB)' })

    expect(screen.getByRole('alert').textContent).toBe('Type a code like #3A7BD5')
    expect(field.getAttribute('aria-invalid')).toBe('true')
    const apply = screen.getByRole<HTMLButtonElement>('button', { name: 'Apply color' })
    expect(apply.disabled).toBe(true)
    fireEvent.click(apply)
    expect(events.handleCustomColorApply).not.toHaveBeenCalled()

    show(
      aSelection({
        customColorPicker: aPicker({ ...invalid, code: 'rgb(300, 0, 0)', codeError: 'rgb_out_of_range' }),
      }),
    )
    expect(screen.getByRole('alert').textContent).toBe('Each value goes from 0 to 255')
  })

  it('saves, opens the note, shares and copies, showing when saved or noted', () => {
    const { events, rerender } = renderPanel(aSelection())

    fireEvent.click(screen.getByRole('button', { name: 'Save', pressed: false }))
    fireEvent.click(screen.getByRole('button', { name: 'Note', pressed: false }))
    fireEvent.click(screen.getByRole('button', { name: 'Share' }))
    fireEvent.click(screen.getByRole('button', { name: 'Copy' }))
    rerender(
      <VerseSelectionContent
        state={aSelection({ isSelectionSaved: true, hasNote: true })}
        bookNames={bookNames}
        events={events}
      />,
    )

    expect(events.handleToggleSavedClick).toHaveBeenCalledOnce()
    expect(events.handleNoteClick).toHaveBeenCalledOnce()
    expect(events.handleShareClick).toHaveBeenCalledOnce()
    expect(events.handleCopyClick).toHaveBeenCalledOnce()
    expect(screen.getByRole('button', { name: 'Saved', pressed: true })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'View note', pressed: true })).toBeTruthy()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <VerseSelectionContent state={aSelection()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Fechar' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Rosa, Só no Pro' })).toBeTruthy()
  })
})

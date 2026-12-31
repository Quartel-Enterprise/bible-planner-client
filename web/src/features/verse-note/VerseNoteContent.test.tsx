import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { aDrawing } from '@/components/note-drawing/testData'
import { I18nProvider } from '@/i18n/I18nProvider'
import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { VerseNoteContent } from './VerseNoteContent'
import type { VerseNoteEvents, VerseNoteState } from './model'

const bookNames: ReadonlyMap<string, string> = new Map([['JHN', 'John']])

function aNote(overrides: Partial<VerseNoteState> = {}): VerseNoteState {
  return {
    bookId: 'JHN',
    chapterNumber: 3,
    verseNumbers: '16-17',
    quote: 'For God so loved the world',
    isPhraseQuote: false,
    text: '',
    isSaveEnabled: false,
    isExisting: false,
    isDeleteConfirmationVisible: false,
    drawing: null,
    drawingStatus: 'none',
    isClearDrawingConfirmationVisible: false,
    ...overrides,
  }
}

function fakeEvents() {
  return {
    handleTextChange: vi.fn<(text: string) => void>(),
    handleSaveClick: vi.fn<() => void>(),
    handleDeleteClick: vi.fn<() => void>(),
    handleDeleteConfirm: vi.fn<() => void>(),
    handleDeleteCancel: vi.fn<() => void>(),
    handleClearDrawingClick: vi.fn<() => void>(),
    handleClearDrawingConfirm: vi.fn<() => void>(),
    handleClearDrawingCancel: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies VerseNoteEvents
}

function renderEditor(state: VerseNoteState, events = fakeEvents(), isTop = true) {
  const content = (next: VerseNoteState) => (
    <ScreenVisibilityContext value={isTop}>
      <VerseNoteContent state={next} bookNames={bookNames} events={events} />
    </ScreenVisibilityContext>
  )
  const view = render(content(state))
  return {
    events,
    rerender: (next: VerseNoteState) => {
      view.rerender(content(next))
    },
  }
}

describe('VerseNoteContent', () => {
  it('shows a new note for the passage, with its text, and no delete button', () => {
    renderEditor(aNote())

    const dialog = screen.getByRole('dialog', { name: 'Note' })
    expect(dialog.textContent).toContain('John 3:16-17')
    expect(dialog.textContent).toContain('For God so loved the world')
    expect(screen.queryByRole('button', { name: 'Delete note' })).toBeNull()
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Save' }).disabled).toBe(true)
  })

  it('says when the quote is a phrase of the passage alone', () => {
    renderEditor(aNote({ quote: 'God so loved', isPhraseQuote: true }))

    expect(screen.getByText('John 3:16-17 · phrase')).toBeTruthy()
  })

  it('sends what the user types, keeping it over the state that echoes it late', () => {
    const { events, rerender } = renderEditor(aNote())

    const field = screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Note' })
    fireEvent.change(field, { target: { value: 'Grace' } })
    fireEvent.change(field, { target: { value: 'Grace upon' } })
    rerender(aNote({ text: 'Grace', isSaveEnabled: true }))

    expect(events.handleTextChange.mock.calls).toEqual([['Grace'], ['Grace upon']])
    expect(field.value).toBe('Grace upon')
  })

  it('fills in a stored note when it loads', () => {
    const { rerender } = renderEditor(aNote({ isExisting: true }))

    rerender(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true }))

    expect(screen.getByRole<HTMLTextAreaElement>('textbox', { name: 'Edit note' }).value).toBe('Stored')
    expect(screen.getByRole('dialog', { name: 'Edit note' })).toBeTruthy()
  })

  it('saves once, ignoring a dismiss while the ViewModel saves', () => {
    const { events } = renderEditor(aNote({ text: 'Grace', isSaveEnabled: true }))

    fireEvent.click(screen.getByRole('button', { name: 'Save' }))
    fireEvent.click(screen.getByRole('button', { name: 'Save' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleSaveClick).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('turns off deleting a stored note once Save is sent', () => {
    const { events } = renderEditor(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true }))
    const deleteButton = screen.getByRole<HTMLButtonElement>('button', { name: 'Delete note' })
    expect(deleteButton.disabled).toBe(false)

    fireEvent.click(screen.getByRole('button', { name: 'Save' }))
    fireEvent.click(deleteButton)

    expect(deleteButton.disabled).toBe(true)
    expect(events.handleDeleteClick).not.toHaveBeenCalled()
  })

  it('dismisses once from Cancel or Escape', () => {
    const { events } = renderEditor(aNote())

    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('asks before deleting a stored note and sends the answer', () => {
    const { events, rerender } = renderEditor(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true }))

    fireEvent.click(screen.getByRole('button', { name: 'Delete note' }))
    expect(events.handleDeleteClick).toHaveBeenCalledOnce()
    const showConfirmation = (isDeleteConfirmationVisible: boolean) => {
      rerender(aNote({ isExisting: true, text: 'Stored', isSaveEnabled: true, isDeleteConfirmationVisible }))
    }
    showConfirmation(true)
    const confirmation = screen.getByRole('alertdialog', { name: 'Delete the note on John 3:16-17?' })
    expect(confirmation.textContent).toContain('The text of this note will be deleted.')
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    showConfirmation(false)
    expect(screen.queryByRole('alertdialog')).toBeNull()
    showConfirmation(true)
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))
    fireEvent.click(screen.getByRole('button', { name: 'Delete' }))

    expect(events.handleDeleteCancel).toHaveBeenCalledOnce()
    expect(events.handleDeleteConfirm).toHaveBeenCalledOnce()
  })

  it('closes while a screen pushed over it covers it', () => {
    renderEditor(aNote(), fakeEvents(), false)

    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <VerseNoteContent state={aNote()} bookNames={bookNames} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Nota' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeTruthy()
  })

  describe('with something written by hand', () => {
    const handwritten = aNote({ isExisting: true, isSaveEnabled: true, drawing: aDrawing(), drawingStatus: 'ready' })

    it('shows it over the text field, says it is read-only and asks before clearing it', () => {
      const { events, rerender } = renderEditor(handwritten)

      const drawing = screen.getByRole('img', { name: 'Handwritten' })
      const field = screen.getByRole('textbox')
      expect(drawing.compareDocumentPosition(field) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
      expect(screen.getByText(/to write, use the keyboard/)).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Clear handwriting' }))
      expect(events.handleClearDrawingClick).toHaveBeenCalledTimes(1)
      expect(events.handleClearDrawingConfirm).not.toHaveBeenCalled()

      rerender({ ...handwritten, isClearDrawingConfirmationVisible: true })
      const confirmation = screen.getByRole('alertdialog', { name: 'Clear the handwriting?' })
      expect(confirmation.textContent).toContain('The typed text stays.')
      fireEvent.click(within(confirmation).getByRole('button', { name: 'Clear' }))
      expect(events.handleClearDrawingConfirm).toHaveBeenCalledTimes(1)
      expect(events.handleClearDrawingCancel).not.toHaveBeenCalled()
      expect(events.handleDismiss).not.toHaveBeenCalled()
    })

    it('keeps the drawing when the question is dismissed', () => {
      const { events, rerender } = renderEditor(handwritten)
      rerender({ ...handwritten, isClearDrawingConfirmationVisible: true })

      fireEvent.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Cancel' }))

      expect(events.handleClearDrawingCancel).toHaveBeenCalledTimes(1)
      expect(events.handleClearDrawingConfirm).not.toHaveBeenCalled()
    })

    it.each([
      ['not_downloaded', /not in this browser yet/],
      ['unsupported', /newer version of Bible Planner/],
    ])('says why a drawing that is %s is not shown, with no way to clear it', (drawingStatus, message) => {
      renderEditor({ ...handwritten, drawing: null, drawingStatus })

      expect(screen.getByText(message)).toBeTruthy()
      expect(screen.queryByRole('button', { name: 'Clear handwriting' })).toBeNull()
      expect(screen.getByRole('textbox')).toBeTruthy()
    })

    it('says the handwriting goes too when the note is deleted', () => {
      const { rerender } = renderEditor(handwritten)
      rerender({ ...handwritten, isDeleteConfirmationVisible: true })

      expect(screen.getByRole('alertdialog').textContent).toContain('The text and the handwriting of this note')
    })
  })
})

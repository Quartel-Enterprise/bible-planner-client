import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { SheetDialog } from './SheetDialog'

function renderSheet({ cancelLabel }: { cancelLabel?: string } = {}) {
  const onDismiss = vi.fn<() => void>()
  render(
    <ScreenVisibilityContext value>
      <SheetDialog title="Theme" cancelLabel={cancelLabel} onDismiss={onDismiss}>
        <p>Its content</p>
      </SheetDialog>
    </ScreenVisibilityContext>,
  )
  return onDismiss
}

describe('SheetDialog', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('reads its title, then its content, with no button under it', () => {
    renderSheet()

    const dialog = screen.getByRole('dialog', { name: 'Theme' })
    expect(dialog.textContent).toBe('ThemeIts content')
    expect(screen.getAllByRole('button')).toHaveLength(1)
  })

  it('opens with the focus on the content, so Enter on the keyboard does not close it', () => {
    render(
      <ScreenVisibilityContext value>
        <SheetDialog title="Theme" onDismiss={vi.fn<() => void>()}>
          <button type="button">Dark</button>
        </SheetDialog>
      </ScreenVisibilityContext>,
    )

    expect(document.activeElement).toBe(screen.getByRole('button', { name: 'Dark' }))
  })

  it('only asks to be dismissed, from the X and from Escape', () => {
    const onDismiss = renderSheet()

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(onDismiss).toHaveBeenCalledTimes(2)
  })

  it('keeps an outlined Cancel under a dialog that asks for a choice, in place of the X', () => {
    const onDismiss = renderSheet({ cancelLabel: 'Cancel' })

    expect(screen.queryByRole('button', { name: 'Close' })).toBeNull()
    const cancel = screen.getByRole('button', { name: 'Cancel' })
    expect(cancel.className.split(' ')).toContain('border')
    fireEvent.click(cancel)
    expect(onDismiss).toHaveBeenCalledTimes(1)
  })

  it('keeps its footer under the content, in reach while the content scrolls', () => {
    render(
      <ScreenVisibilityContext value>
        <SheetDialog title="Theme" footer={<button type="button">Share</button>} onDismiss={vi.fn<() => void>()}>
          <p>Its content</p>
        </SheetDialog>
      </ScreenVisibilityContext>,
    )

    const footer = screen.getByRole('button', { name: 'Share' }).parentElement
    expect(screen.getByRole('dialog').lastElementChild).toBe(footer)
    expect(footer?.className.split(' ')).toEqual(expect.arrayContaining(['sticky', 'bottom-0']))
  })

  it.each([
    { name: 'fills the window of a phone', isWide: false, fillsWindow: true },
    { name: 'stays a dialog on a wide window', isWide: true, fillsWindow: false },
  ])('$name when it is a screen on phones', ({ isWide, fillsWindow }) => {
    vi.stubGlobal('matchMedia', () => ({
      matches: isWide,
      addEventListener: () => undefined,
      removeEventListener: () => undefined,
    }))

    render(
      <ScreenVisibilityContext value>
        <SheetDialog title="Theme" isScreenOnPhone className="sm:max-w-3xl" onDismiss={vi.fn<() => void>()}>
          <p>Its content</p>
        </SheetDialog>
      </ScreenVisibilityContext>,
    )

    const classes = screen.getByRole('dialog').className.split(' ')
    expect(classes.includes('h-dvh')).toBe(fillsWindow)
    expect(classes.includes('sm:max-w-3xl')).toBe(!fillsWindow)
  })
})

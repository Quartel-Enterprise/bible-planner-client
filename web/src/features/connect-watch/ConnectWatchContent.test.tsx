import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ConnectWatchContent } from './ConnectWatchContent'
import type { ConnectWatchEvents, ConnectWatchState } from './model'

function aState(overrides: Partial<ConnectWatchState> = {}): ConnectWatchState {
  return { code: '', status: 'typing', isBusy: false, isConnectEnabled: false, ...overrides }
}

function renderContent(state: ConnectWatchState) {
  const events = {
    toCode: vi.fn<(text: string) => string>((text) => text.replaceAll(' ', '').toUpperCase()),
    handleCodeChange: vi.fn<(text: string) => void>(),
    handleConnect: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ConnectWatchEvents
  render(<ConnectWatchContent state={state} events={events} />)
  return events
}

const field = () => screen.getByRole<HTMLInputElement>('textbox', { name: 'Watch code' })
const button = (name: string) => screen.getByRole<HTMLButtonElement>('button', { name })

describe('ConnectWatchContent', () => {
  it('opens on the code field, and sends what is pasted without its space', () => {
    const events = renderContent(aState())

    expect(document.activeElement).toBe(field())
    fireEvent.change(field(), { target: { value: 'k7m 2qd' } })

    expect(field().value).toBe('K7M2QD')
    expect(events.handleCodeChange).toHaveBeenCalledExactlyOnceWith('K7M2QD')
  })

  it('replaces a full code with the one pasted over it', () => {
    const events = renderContent(aState({ code: 'K7M2QD' }))

    fireEvent.paste(field(), { clipboardData: { getData: () => 'abc 123' } })

    expect(field().value).toBe('ABC123')
    expect(events.handleCodeChange).toHaveBeenCalledExactlyOnceWith('ABC123')
  })

  it('puts the caret after the code when a cell is clicked, and leaves a selection alone', () => {
    renderContent(aState({ code: 'K7M2' }))

    field().setSelectionRange(1, 1)
    fireEvent.select(field())
    expect(field().selectionStart).toBe(4)

    field().setSelectionRange(0, 4)
    fireEvent.select(field())
    expect(field().selectionStart).toBe(0)
  })

  it('keeps Connect off until the state allows it, Enter included', () => {
    const events = renderContent(aState({ code: 'K7M' }))

    expect(button('Connect').disabled).toBe(true)
    fireEvent.submit(field())

    expect(events.handleConnect).not.toHaveBeenCalled()
  })

  it('sends the code from the button', () => {
    const events = renderContent(aState({ code: 'K7M2QD', isConnectEnabled: true }))

    fireEvent.click(button('Connect'))

    expect(events.handleConnect).toHaveBeenCalledOnce()
  })

  it('says it is connecting while the code is sent, with the code locked', () => {
    renderContent(aState({ code: 'K7M2QD', status: 'sending', isBusy: true }))

    expect(button('Connecting').disabled).toBe(true)
    expect(field().readOnly).toBe(true)
  })

  it.each([
    ['invalid_code', 'Wrong or expired code. Check the code on your watch.'],
    ['too_many_attempts', 'Too many attempts. Wait a few minutes and try again.'],
    ['account_without_email', 'Your account has no email, so it can’t be connected to a watch.'],
    ['failed', 'Couldn’t connect your watch. Try again.'],
  ])('alerts of %s under the code, which can be sent again', (status, text) => {
    renderContent(aState({ code: 'K7M2QD', status, isConnectEnabled: true }))

    expect(screen.getByRole('alert').textContent).toBe(text)
    expect(field().getAttribute('aria-invalid')).toBe('true')
    expect(field().getAttribute('aria-describedby')).toBe(screen.getByRole('alert').id)
    expect(button('Connect').disabled).toBe(false)
  })

  it('says there is no internet without marking the code as wrong', () => {
    renderContent(aState({ code: 'K7M2QD', status: 'offline' }))

    expect(screen.getByRole('status').textContent).toBe('No internet. Connect to continue.')
    expect(screen.queryByRole('alert')).toBeNull()
    expect(field().getAttribute('aria-invalid')).toBe('false')
    expect(button('Connect').disabled).toBe(true)
  })

  it('dismisses once', () => {
    const events = renderContent(aState())

    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })
    fireEvent.click(button('Close'))

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })
})

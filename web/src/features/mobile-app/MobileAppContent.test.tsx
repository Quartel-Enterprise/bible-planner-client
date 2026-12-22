import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { MobileAppContent, type MobileAppEvents, type MobileAppStore } from './MobileAppContent'

function fakeEvents() {
  return {
    handleStoreClick: vi.fn<(store: MobileAppStore) => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies MobileAppEvents
}

const image = new Uint8Array([137, 80, 78, 71])

describe('MobileAppContent', () => {
  it('shows a loading status until the code loads', () => {
    render(<MobileAppContent image={undefined} events={fakeEvents()} />)

    expect(screen.getByRole('dialog', { name: 'Get the app on your phone' })).toBeTruthy()
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('shows the code with how to use it', () => {
    render(<MobileAppContent image={image} events={fakeEvents()} />)

    const code = screen.getByRole('img', { name: 'QR code to download Bible Planner' })
    expect(code.getAttribute('src')).toBe('data:image/png;base64,iVBORw==')
    expect(screen.getByRole('dialog').textContent).toContain(
      "Point your phone's camera at the code to open its store.",
    )
  })

  it('stops waiting when the code failed to load, and still offers the stores', () => {
    render(<MobileAppContent image={null} events={fakeEvents()} />)

    expect(screen.queryByRole('status')).toBeNull()
    expect(screen.queryByRole('img')).toBeNull()
    expect(screen.getByRole('button', { name: 'App Store' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Google Play' })).toBeTruthy()
  })

  it('sends the store that was picked and stays open', () => {
    const events = fakeEvents()
    render(<MobileAppContent image={image} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Google Play' }))
    fireEvent.click(screen.getByRole('button', { name: 'App Store' }))

    expect(events.handleStoreClick.mock.calls).toEqual([['PLAY_STORE'], ['APP_STORE']])
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('sends the dismiss event once, however many times it is closed', () => {
    const events = fakeEvents()
    render(<MobileAppContent image={image} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))

    expect(events.handleDismiss).toHaveBeenCalledTimes(1)
  })
})

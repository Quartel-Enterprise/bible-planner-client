import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { AccountDetailsContent } from './AccountDetailsContent'
import type { AccountDetailsState } from './model'
import { aDevice, anAccountInfo, anIdentity, aState, fakeEvents } from './testData'

function renderContent(state: AccountDetailsState | null, events = fakeEvents()) {
  render(<AccountDetailsContent state={state} events={events} />)
  return events
}

/** Radix opens a menu from the keyboard as from a click, and jsdom has no pointer events to click it with. */
function openMenu(name: string) {
  fireEvent.keyDown(screen.getByRole('button', { name }), { key: 'Enter' })
  return screen.getByRole('menu')
}

describe('AccountDetailsContent', () => {
  it('shows how the account signs in, its last login and creation date', () => {
    renderContent(aState())

    const dialog = screen.getByRole('dialog', { name: 'Account details' })
    expect(dialog.textContent).toContain('Login method')
    expect(dialog.textContent).toContain('Google')
    expect(dialog.textContent).toContain('Today, 14:05')
    expect(dialog.textContent).toContain('Mar 9, 2025')
  })

  it("shows the account's name and e-mail on top, with its initials when it has no photo", () => {
    renderContent(aState())

    const name = screen.getByText('Ana Souza')
    expect(screen.getByText('ana@example.com')).toBeTruthy()
    expect(screen.getByText('AS').closest('[aria-hidden]')).toBeTruthy()
    expect(name.compareDocumentPosition(screen.getByText('Login method')) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy()
  })

  it("shows the account's photo when it has one", () => {
    renderContent(aState({ identity: anIdentity({ photoUrl: 'https://example.com/ana.jpg' }) }))

    expect(document.querySelector('img')?.getAttribute('src')).toBe('https://example.com/ana.jpg')
  })

  it('names an account without a name, or with a blank one, as the Profile card does', () => {
    const { unmount } = render(
      <AccountDetailsContent state={aState({ identity: anIdentity({ displayName: '  ' }) })} events={fakeEvents()} />,
    )
    expect(screen.getByText('User')).toBeTruthy()
    unmount()

    renderContent(aState({ identity: anIdentity({ displayName: null }) }))
    expect(screen.getByText('User')).toBeTruthy()
  })

  it('announces loading once while the identity and the account rows both load', () => {
    const loading = { isIdentityLoading: true, identity: null, isAccountInfoLoading: true, accountInfo: null }
    renderContent(aState({ ...loading, isDevicesExpanded: false }))

    expect(screen.getAllByRole('status', { name: 'Loading' })).toHaveLength(1)
  })

  it('shows a skeleton while the identity loads, and nothing for an account without a profile', () => {
    const { unmount } = render(
      <AccountDetailsContent state={aState({ isIdentityLoading: true, identity: null })} events={fakeEvents()} />,
    )
    expect(screen.getAllByRole('status', { name: 'Loading' })).toHaveLength(1)
    unmount()

    renderContent(aState({ identity: null }))
    expect(screen.queryByRole('status')).toBeNull()
    expect(screen.queryByText('ana@example.com')).toBeNull()
  })

  it('shows the unknown mark for dates the account does not have', () => {
    renderContent(aState({ accountInfo: anAccountInfo({ loginMethod: 'other', lastSignInDay: null, createdDate: null }) }))

    expect(screen.getByText('Email')).toBeTruthy()
    expect(screen.getAllByText('—')).toHaveLength(2)
  })

  it('shows loading rows while the account loads, without the sign out row', () => {
    renderContent(aState({ isAccountInfoLoading: true, accountInfo: null, devices: null }))

    expect(screen.getAllByRole('status', { name: 'Loading' }).length).toBeGreaterThan(0)
    expect(screen.queryByRole('button', { name: 'Sign out of account' })).toBeNull()
  })

  it('lists the devices with the current one marked, and toggles them', () => {
    const events = renderContent(aState())

    const toggle = screen.getByRole('button', { name: /Connected devices/ })
    expect(toggle.getAttribute('aria-expanded')).toBe('true')
    expect(toggle.textContent).toContain('2 active')
    const items = screen.getAllByRole('listitem')
    expect(items[0]?.textContent).toContain('Chrome on Mac')
    expect(items[0]?.textContent).toContain('THIS DEVICE')
    expect(items[1]?.textContent).toContain('Recife, Brazil · 3 min ago')
    fireEvent.click(toggle)
    expect(events.handleToggleDevices).toHaveBeenCalledOnce()
  })

  it('draws a watch for a watch, and the generic devices icon for a kind it does not know', () => {
    renderContent(
      aState({
        devices: [aDevice({ formFactor: 'watch' }), aDevice({ id: 'device-2', formFactor: 'television' })],
      }),
    )

    const items = screen.getAllByRole('listitem')
    expect(items[0]?.querySelector('svg.lucide-watch')).not.toBeNull()
    expect(items[1]?.querySelector('svg.lucide-monitor-smartphone')).not.toBeNull()
  })

  it('hides the devices while collapsed', () => {
    renderContent(aState({ isDevicesExpanded: false }))

    expect(screen.getByRole('button', { name: /Connected devices/ }).getAttribute('aria-expanded')).toBe('false')
    expect(screen.queryByRole('listitem')).toBeNull()
  })

  it('renames or signs out a device from its menu', () => {
    const events = renderContent(aState())

    fireEvent.click(within(openMenu('Device options, Pixel 9')).getByRole('menuitem', { name: 'Rename' }))
    fireEvent.click(within(openMenu('Device options, Pixel 9')).getByRole('menuitem', { name: 'Sign out' }))

    expect(events.handleRenameDeviceClick).toHaveBeenCalledWith('device-1')
    expect(events.handleSignOutDeviceClick).toHaveBeenCalledWith('device-1')
  })

  it('shows a device signing out as busy, without its menu', () => {
    renderContent(aState({ devices: [aDevice({ isSigningOut: true })] }))

    expect(screen.getByRole('listitem').getAttribute('aria-busy')).toBe('true')
    expect(screen.queryByRole('button', { name: 'Device options, Pixel 9' })).toBeNull()
  })

  it('signs out of the account from its row', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Sign out of account' }))

    expect(events.handleLogoutClick).toHaveBeenCalledOnce()
  })

  it('closes once from the X or Escape', () => {
    const events = renderContent(aState())

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <AccountDetailsContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Detalhes da conta' })).toBeTruthy()
    expect(screen.getByText('2 ativos')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Sair da conta' })).toBeTruthy()
  })
})

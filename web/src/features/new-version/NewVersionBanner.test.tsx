import { act, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { NewVersionBanner } from './NewVersionBanner'
import { VERSION_CHECK_INTERVAL_MS } from './useNewVersion'

const published = vi.fn<typeof fetch>()

function publish(version: string) {
  published.mockImplementation(() => Promise.resolve(Response.json({ version })))
}

async function renderBanner({ isEnabled = true } = {}) {
  const onReload = vi.fn()
  render(
    <I18nProvider locale="en">
      <NewVersionBanner currentVersion="2.17.0-aaa" isEnabled={isEnabled} onReload={onReload} />
    </I18nProvider>,
  )
  await act(() => vi.advanceTimersByTimeAsync(0))
  return { onReload }
}

const reloadButton = () => screen.queryByRole('button', { name: 'Reload' })

describe('NewVersionBanner', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.stubGlobal('fetch', published)
    publish('2.17.0-aaa')
  })

  afterEach(() => {
    published.mockReset()
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
    vi.useRealTimers()
  })

  it('stays away while the site publishes the version the tab runs', async () => {
    await renderBanner()

    expect(reloadButton()).toBeNull()
  })

  it('offers to reload once the site publishes another version', async () => {
    const { onReload } = await renderBanner()

    publish('2.18.0-bbb')
    await act(() => vi.advanceTimersByTimeAsync(VERSION_CHECK_INTERVAL_MS))
    fireEvent.click(screen.getByRole('button', { name: 'Reload' }))

    expect(screen.getByRole('status').textContent).toContain('New version available')
    expect(onReload).toHaveBeenCalledOnce()
  })

  it.each([
    ['focus', () => window.dispatchEvent(new Event('focus'))],
    ['visibility', () => document.dispatchEvent(new Event('visibilitychange'))],
  ])('checks again on a %s change', async (_, comeBack) => {
    await renderBanner()

    publish('2.18.0-bbb')
    await act(async () => {
      comeBack()
      await vi.advanceTimersByTimeAsync(0)
    })

    expect(reloadButton()).not.toBeNull()
  })

  it('stays away once closed, until the site publishes a later version', async () => {
    publish('2.18.0-bbb')
    await renderBanner()

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    await act(() => vi.advanceTimersByTimeAsync(VERSION_CHECK_INTERVAL_MS))
    expect(reloadButton()).toBeNull()

    publish('2.19.0-ccc')
    await act(() => vi.advanceTimersByTimeAsync(VERSION_CHECK_INTERVAL_MS))
    expect(reloadButton()).not.toBeNull()
  })

  it('waits for a hidden tab to be seen', async () => {
    const hidden = vi.spyOn(document, 'hidden', 'get').mockReturnValue(true)
    publish('2.18.0-bbb')
    await renderBanner()
    await act(() => vi.advanceTimersByTimeAsync(VERSION_CHECK_INTERVAL_MS))

    expect(published).not.toHaveBeenCalled()

    hidden.mockReturnValue(false)
    await act(async () => {
      document.dispatchEvent(new Event('visibilitychange'))
      await vi.advanceTimersByTimeAsync(0)
    })

    expect(reloadButton()).not.toBeNull()
  })

  it.each([
    ['offline', () => Promise.reject(new TypeError('offline'))],
    ['an error status', () => Promise.resolve(new Response('{"version":"other"}', { status: 500 }))],
    ['the app page instead of the file', () => Promise.resolve(new Response('<!doctype html>'))],
    ['a file without a version', () => Promise.resolve(Response.json({}))],
  ])('says nothing on %s', async (_, answer) => {
    published.mockImplementation(answer)

    await renderBanner()

    expect(reloadButton()).toBeNull()
  })

  it('asks nothing while disabled', async () => {
    await renderBanner({ isEnabled: false })

    expect(published).not.toHaveBeenCalled()
  })
})

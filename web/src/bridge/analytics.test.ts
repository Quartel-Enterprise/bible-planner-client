import * as sdk from 'firebase/analytics'
import { afterEach, describe, expect, it, vi } from 'vitest'

import eventNames from '../../../core/provider/analytics/src/commonMain/kotlin/com/quare/bibleplanner/core/provider/analytics/domain/model/AnalyticsEventNames.kt?raw'
import { WebEvent } from './analytics'
import type { PublishedPageEnv } from './publishedPage'

vi.mock('firebase/analytics', () => ({
  initializeAnalytics: vi.fn(() => ({})),
  logEvent: vi.fn(),
  setUserProperties: vi.fn(),
  getGoogleAnalyticsClientId: vi.fn(() => Promise.resolve('client-1')),
}))
vi.mock('./firebaseApp', () => ({ getFirebaseApp: vi.fn(() => ({})) }))

const published: PublishedPageEnv = { PROD: true, hostname: 'web.bibleplanner.app', isStoreScreenshots: false }

const location = {
  origin: 'https://web.bibleplanner.app',
  pathname: '/',
  search: '?code=secret&utm_source=church',
} as Location

// Why: the module keeps the page's Analytics, so each test loads it afresh, as a new page does.
async function load(env: PublishedPageEnv = published) {
  vi.resetModules()
  const analytics = await import('./analytics')
  analytics.startAnalytics(env, location)
  return analytics
}

describe('analytics', () => {
  afterEach(() => {
    vi.clearAllMocks()
    vi.useRealTimers()
    Reflect.deleteProperty(window, 'dataLayer')
  })

  it.each<[string, PublishedPageEnv]>([
    ['the dev server', { ...published, PROD: false }],
    ['localhost', { ...published, hostname: 'localhost' }],
    ['a subdomain of localhost', { ...published, hostname: 'app.localhost' }],
    ['a preview deployment', { ...published, hostname: 'abc123.bible-planner-web.pages.dev' }],
    ['a preview opened from the local network', { ...published, hostname: '192.168.0.10' }],
    ['a store screenshot capture', { ...published, isStoreScreenshots: true }],
  ])('sends nothing on %s', async (_, env) => {
    const analytics = await load(env)

    analytics.logAnalyticsEvent('chapter_clicked')
    analytics.setAnalyticsUserProperty('is_tester', 'true')

    expect(sdk.initializeAnalytics).not.toHaveBeenCalled()
    expect(sdk.logEvent).not.toHaveBeenCalled()
    expect(sdk.setUserProperties).not.toHaveBeenCalled()
    await expect(analytics.getAnalyticsAppInstanceId()).resolves.toBeNull()
  })

  it('starts with the platform, no page view of its own and no advertising use', async () => {
    await load()

    expect(sdk.initializeAnalytics).toHaveBeenCalledWith(expect.anything(), {
      config: { send_page_view: false, allow_google_signals: false, allow_ad_personalization_signals: false },
    })
    expect(sdk.setUserProperties).toHaveBeenCalledWith(expect.anything(), { platform: 'web' }, { global: true })
  })

  it('hands gtag the address to read, with no sign in code, before the SDK starts', async () => {
    await load()

    const queued = (Reflect.get(window, 'dataLayer') as IArguments[]).map((command): unknown[] => Array.from(command))
    expect(queued).toEqual([
      ['set', { page_location: 'https://web.bibleplanner.app/?utm_source=church', send_page_view: false }],
    ])
  })

  it('logs the events and the user properties', async () => {
    const analytics = await load()

    analytics.logAnalyticsEvent('chapter_clicked', { book: 'genesis' })
    analytics.setAnalyticsUserProperty('is_tester', 'true')

    expect(sdk.logEvent).toHaveBeenCalledWith(expect.anything(), 'chapter_clicked', { book: 'genesis' })
    expect(sdk.setUserProperties).toHaveBeenLastCalledWith(expect.anything(), { is_tester: 'true' }, { global: true })
  })

  it.each(Object.values(WebEvent))('has %s in the shared event names', (name) => {
    expect(eventNames).toContain(`= "${name}"`)
  })

  it('names a screen view by its page title too', async () => {
    const analytics = await load()

    analytics.logAnalyticsEvent('screen_view', { screen_name: 'plans' })

    expect(sdk.logEvent).toHaveBeenCalledWith(expect.anything(), 'screen_view', {
      screen_name: 'plans',
      page_title: 'plans',
    })
  })

  it('keeps the page working when the SDK fails to start', async () => {
    vi.mocked(sdk.initializeAnalytics).mockImplementationOnce(() => {
      throw new Error('unsupported')
    })
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    const analytics = await load()

    analytics.logAnalyticsEvent('chapter_clicked')

    expect(sdk.logEvent).not.toHaveBeenCalled()
  })

  it('gives the browser client id as the app instance id, or none when it never comes', async () => {
    const analytics = await load()

    await expect(analytics.getAnalyticsAppInstanceId()).resolves.toBe('client-1')

    vi.useFakeTimers()
    vi.mocked(sdk.getGoogleAnalyticsClientId).mockReturnValueOnce(new Promise(() => undefined))
    const id = analytics.getAnalyticsAppInstanceId()
    await vi.advanceTimersByTimeAsync(analytics.APP_INSTANCE_ID_TIMEOUT_MS)
    await expect(id).resolves.toBeNull()
  })
})

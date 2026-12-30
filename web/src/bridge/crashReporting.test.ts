import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import type { CrashReportingEnv } from './crashReporting'

const firebase = vi.hoisted(() => ({
  getApps: vi.fn(),
  initializeApp: vi.fn(),
  getCrashlytics: vi.fn(),
  recordError: vi.fn(),
}))

vi.mock('firebase/app', () => ({ getApps: firebase.getApps, initializeApp: firebase.initializeApp }))
vi.mock('firebase/crashlytics', () => ({
  getCrashlytics: firebase.getCrashlytics,
  recordError: firebase.recordError,
}))

const published: CrashReportingEnv = { PROD: true, hostname: 'web.bibleplanner.app', isStoreScreenshots: false }
const app = { name: 'app' }
const crashlytics = { name: 'crashlytics' }
const error = new Error('boom')

// Why: the module keeps the recorder of the page, so each test starts from a page that never started it.
const load = async () => {
  vi.resetModules()
  return import('./crashReporting')
}

beforeEach(() => {
  firebase.getApps.mockReturnValue([])
  firebase.initializeApp.mockReturnValue(app)
  firebase.getCrashlytics.mockReturnValue(crashlytics)
  vi.spyOn(console, 'warn').mockImplementation(() => undefined)
})

afterEach(() => {
  vi.resetAllMocks()
  vi.restoreAllMocks()
})

describe('startCrashReporting', () => {
  it('starts Crashlytics on the published site, under the version of the build', async () => {
    const { startCrashReporting } = await load()

    const isReporting = startCrashReporting(published, '2.17.0-abc1234')

    expect(firebase.getCrashlytics).toHaveBeenCalledWith(app, { appVersion: '2.17.0-abc1234' })
    expect(isReporting).toBe(true)
  })

  it('shares the Firebase app App Check already started', async () => {
    const started = { name: 'started' }
    firebase.getApps.mockReturnValue([started])
    const { startCrashReporting } = await load()

    startCrashReporting(published, '2.17.0')

    expect(firebase.initializeApp).not.toHaveBeenCalled()
    expect(firebase.getCrashlytics).toHaveBeenCalledWith(started, { appVersion: '2.17.0' })
  })

  it.each<[string, CrashReportingEnv]>([
    ['the dev server', { ...published, PROD: false }],
    ['a production build served on localhost', { ...published, hostname: 'localhost' }],
    ['a production build served on 127.0.0.1', { ...published, hostname: '127.0.0.1' }],
    ['a seeded capture', { ...published, isStoreScreenshots: true }],
  ])('starts nothing on %s', async (_name, env) => {
    const { startCrashReporting, reportCaughtError } = await load()

    const isReporting = startCrashReporting(env, '2.17.0')
    reportCaughtError(error)

    expect(isReporting).toBe(false)
    expect(firebase.getCrashlytics).not.toHaveBeenCalled()
    expect(firebase.recordError).not.toHaveBeenCalled()
  })

  it('keeps the page going when Crashlytics fails to start', async () => {
    firebase.getCrashlytics.mockImplementation(() => {
      throw new Error('blocked')
    })
    const { startCrashReporting, reportCaughtError } = await load()

    const isReporting = startCrashReporting(published, '2.17.0')

    expect(isReporting).toBe(false)
    expect(() => {
      reportCaughtError(error)
    }).not.toThrow()
  })
})

describe('reportCaughtError', () => {
  it('records the error once the page started Crashlytics', async () => {
    const { startCrashReporting, reportCaughtError } = await load()
    startCrashReporting(published, '2.17.0')

    reportCaughtError(error)

    expect(firebase.recordError).toHaveBeenCalledWith(crashlytics, error)
  })

  it('keeps the page going when recording fails', async () => {
    firebase.recordError.mockImplementation(() => {
      throw new Error('offline')
    })
    const { startCrashReporting, reportCaughtError } = await load()
    startCrashReporting(published, '2.17.0')

    expect(() => {
      reportCaughtError(error)
    }).not.toThrow()
  })

  it('does nothing on a page that never started Crashlytics', async () => {
    const { reportCaughtError } = await load()

    reportCaughtError(error)

    expect(firebase.recordError).not.toHaveBeenCalled()
  })
})

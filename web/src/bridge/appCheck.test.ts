import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { findDebugToken, startAppCheck, type AppCheckEnv } from './appCheck'

const firebase = vi.hoisted(() => ({
  getApps: vi.fn(),
  initializeApp: vi.fn(),
  initializeAppCheck: vi.fn(),
  getToken: vi.fn(),
  ReCaptchaEnterpriseProvider: vi.fn(),
}))

vi.mock('firebase/app', () => ({ getApps: firebase.getApps, initializeApp: firebase.initializeApp }))
vi.mock('firebase/app-check', () => ({
  initializeAppCheck: firebase.initializeAppCheck,
  getToken: firebase.getToken,
  ReCaptchaEnterpriseProvider: firebase.ReCaptchaEnterpriseProvider,
}))

const production: AppCheckEnv = { DEV: false }
const app = { name: 'app' }
const appCheck = { name: 'appCheck' }

beforeEach(() => {
  firebase.getApps.mockReturnValue([])
  firebase.initializeApp.mockReturnValue(app)
  firebase.initializeAppCheck.mockReturnValue(appCheck)
  vi.spyOn(console, 'warn').mockImplementation(() => undefined)
})

afterEach(() => {
  vi.resetAllMocks()
  vi.restoreAllMocks()
  globalThis.FIREBASE_APPCHECK_DEBUG_TOKEN = undefined
})

describe('startAppCheck', () => {
  it('starts nothing until the first token is asked for', () => {
    startAppCheck(production)

    expect(firebase.initializeAppCheck).not.toHaveBeenCalled()
  })

  it('starts App Check once, on reCAPTCHA Enterprise with the token refreshed in the background', async () => {
    firebase.getToken.mockResolvedValue({ token: 'app-check-token' })
    const getAppCheckToken = startAppCheck(production)

    await getAppCheckToken()
    await getAppCheckToken()

    expect(firebase.initializeAppCheck).toHaveBeenCalledTimes(1)

    expect(firebase.ReCaptchaEnterpriseProvider).toHaveBeenCalledWith('6Ldd4UEuAAAAACi5RZ1UGM_tBXrdDi4VvXTxwnB_')
    expect(firebase.initializeApp).toHaveBeenCalledWith(
      expect.objectContaining({ appId: '1:169733566422:web:3542938d5ec11a004a7e77' }),
    )
    expect(firebase.initializeAppCheck).toHaveBeenCalledWith(
      app,
      expect.objectContaining({
        provider: firebase.ReCaptchaEnterpriseProvider.mock.instances[0],
        isTokenAutoRefreshEnabled: true,
      }),
    )
  })

  it('gives the token App Check has, without forcing a new one', async () => {
    firebase.getToken.mockResolvedValue({ token: 'app-check-token' })
    const getAppCheckToken = startAppCheck(production)

    const token = await getAppCheckToken()

    expect(token).toBe('app-check-token')
    expect(firebase.getToken).toHaveBeenCalledWith(appCheck, false)
  })

  it('gives no token when App Check fails to get one', async () => {
    firebase.getToken.mockRejectedValue(new Error('appCheck/recaptcha-error'))
    const getAppCheckToken = startAppCheck(production)

    const token = await getAppCheckToken()

    expect(token).toBeNull()
  })

  it('gives no token when App Check gives an empty one', async () => {
    firebase.getToken.mockResolvedValue({ token: '' })
    const getAppCheckToken = startAppCheck(production)

    const token = await getAppCheckToken()

    expect(token).toBeNull()
  })

  it('gives no token, and still starts, when App Check fails to start', async () => {
    firebase.initializeAppCheck.mockImplementation(() => {
      throw new Error('appCheck/already-initialized')
    })

    const getAppCheckToken = startAppCheck(production)

    expect(await getAppCheckToken()).toBeNull()
    expect(firebase.getToken).not.toHaveBeenCalled()
  })

  it('sets the debug token before App Check starts on the dev server', async () => {
    firebase.initializeAppCheck.mockImplementation(() => {
      expect(globalThis.FIREBASE_APPCHECK_DEBUG_TOKEN).toBe('registered-debug-token')
      return appCheck
    })

    firebase.getToken.mockResolvedValue({ token: 'app-check-token' })

    await startAppCheck({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: 'registered-debug-token' })()

    expect(firebase.initializeAppCheck).toHaveBeenCalled()
  })

  it('leaves the debug token unset without the flag', async () => {
    firebase.getToken.mockResolvedValue({ token: 'app-check-token' })

    await startAppCheck({ DEV: true })()

    expect(globalThis.FIREBASE_APPCHECK_DEBUG_TOKEN).toBeUndefined()
  })
})

describe('findDebugToken', () => {
  it('asks the SDK to make a debug token when the flag is true', () => {
    expect(findDebugToken({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: 'true' })).toBe(true)
    expect(findDebugToken({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: 'TRUE' })).toBe(true)
  })

  it('gives the registered debug token the flag holds', () => {
    expect(findDebugToken({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: ' registered-debug-token ' })).toBe(
      'registered-debug-token',
    )
  })

  it('has no debug token without the flag or with an empty one', () => {
    expect(findDebugToken({ DEV: true })).toBeUndefined()
    expect(findDebugToken({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: ' ' })).toBeUndefined()
    expect(findDebugToken({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: 'false' })).toBeUndefined()
    expect(findDebugToken({ DEV: true, VITE_APPCHECK_DEBUG_TOKEN: 'False' })).toBeUndefined()
  })

  it('ignores the flag outside the dev server', () => {
    expect(findDebugToken({ DEV: false, VITE_APPCHECK_DEBUG_TOKEN: 'true' })).toBeUndefined()
  })
})

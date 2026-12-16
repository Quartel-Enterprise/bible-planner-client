import { initializeApp } from 'firebase/app'
import { getToken, initializeAppCheck, ReCaptchaEnterpriseProvider, type AppCheck } from 'firebase/app-check'

// Why: the public identifiers of the "Bible Planner Web" Firebase app, which every page that runs it ships anyway.
const firebaseConfig = {
  apiKey: 'AIzaSyDGt2ts8R6bl82ulr-z5jLzTOO-XvlJJEw',
  authDomain: 'bible-planner-98ad6.firebaseapp.com',
  projectId: 'bible-planner-98ad6',
  messagingSenderId: '169733566422',
  appId: '1:169733566422:web:3542938d5ec11a004a7e77',
}

// Why: the key allows only web.bibleplanner.app, bible-planner-web.pages.dev and localhost.
const reCaptchaEnterpriseSiteKey = '6Ldd4UEuAAAAACi5RZ1UGM_tBXrdDi4VvXTxwnB_'

/** The part of import.meta.env App Check reads. */
export interface AppCheckEnv {
  readonly DEV: boolean
  /**
   * Set in web/.env.development.local, never committed, which a production build never reads: `true` has the SDK
   * make a debug token and log it once, to register in the Firebase console; `false` or empty means none; any other
   * value is a debug token already registered there. Read only by the dev server.
   */
  readonly VITE_APPCHECK_DEBUG_TOKEN?: string
}

/** Gives the App Check token the edge functions check, or null when there is none. */
export type AppCheckTokenSource = () => Promise<string | null>

declare global {
  interface ImportMetaEnv {
    readonly VITE_APPCHECK_DEBUG_TOKEN?: string
  }

  // Why: the App Check SDK reads this global before it starts, to swap reCAPTCHA for the debug provider.
  var FIREBASE_APPCHECK_DEBUG_TOKEN: boolean | string | undefined
}

// Why: a page on localhost has no reCAPTCHA token the backend trusts, so the dev server may use a debug token.
export function findDebugToken(env: AppCheckEnv): boolean | string | undefined {
  const value = env.VITE_APPCHECK_DEBUG_TOKEN?.trim()
  const flag = value?.toLowerCase()
  if (!env.DEV || value === undefined || value === '' || flag === 'false') return undefined
  return flag === 'true' ? true : value
}

/** Gives no token, where App Check doesn't run (it failed to start, or the page runs on a fake backend). */
export const noToken: AppCheckTokenSource = () => Promise.resolve(null)

/*
 * Why: the edge functions answer only the genuine app, proven by an App Check token as on the other platforms. Any
 * failure, starting App Check or getting a token, means no token: the call still goes out and the function decides
 * (most only monitor tokens for now, get-episode-access already refuses a call without one), so the app must not stop.
 */
export function startAppCheck(env: AppCheckEnv): AppCheckTokenSource {
  // Why: started on the first edge function call, so a page that never makes one loads no reCAPTCHA.
  let appCheck: AppCheck | null | undefined
  const start = (): AppCheck | null => {
    try {
      const debugToken = findDebugToken(env)
      if (debugToken !== undefined) globalThis.FIREBASE_APPCHECK_DEBUG_TOKEN = debugToken
      return initializeAppCheck(initializeApp(firebaseConfig), {
        provider: new ReCaptchaEnterpriseProvider(reCaptchaEnterpriseSiteKey),
        isTokenAutoRefreshEnabled: true,
      })
    } catch (error) {
      console.warn('App Check failed to start', error)
      return null
    }
  }
  return async () => {
    if (appCheck === undefined) appCheck = start()
    if (appCheck === null) return null
    try {
      const { token } = await getToken(appCheck, false)
      return token === '' ? null : token
    } catch (error) {
      // Why: on the dev server this is almost always a debug token Firebase doesn't know yet.
      const hint = env.DEV ? ' (dev server: run scripts/setup-local-app-check.sh, then restart npm run dev)' : ''
      console.warn(`No App Check token${hint}`, error)
      return null
    }
  }
}

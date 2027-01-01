import { signInToTestAccountAtLaunch, startBiblePlanner, startStoreScreenshots } from 'bibleplanner-shared'

import { getAnalyticsAppInstanceId, logAnalyticsEvent, setAnalyticsUserProperty } from './analytics'
import { noToken, startAppCheck } from './appCheck'
import type { ErrorRecorder } from './crashReporting'

declare global {
  interface ImportMetaEnv {
    /** The test accounts' secret, which vite.config.ts hands to the dev server alone (docs/getting-started.md). */
    readonly VITE_DEV_SIGN_IN_SECRET?: string
  }
}

/**
 * Starts the shared Kotlin app (Koin) before any presenter is created, with App Check's tokens for its edge function
 * calls, the library's analytics, where the page reports its errors, the recorder of the ones the library logs and,
 * on the dev server, the test accounts' secret and the test account its address asked to open signed in to. The Kotlin side ignores a second
 * start, and a second sign-in at launch keeps the account already signed in, so a hot reload of this module needs no
 * flag of its own.
 */
export function startShared(recordError: ErrorRecorder | null, testAccount: string | null) {
  // Why: the seeded README capture runs on a fake backend, so it starts no reCAPTCHA nor token refreshes.
  if (window.__storeScreenshots !== undefined) {
    startBiblePlanner(noToken, null, null, logAnalyticsEvent, setAnalyticsUserProperty, getAnalyticsAppInstanceId)
    return
  }
  // Why: only these fields, the token behind DEV and the secret behind the dev server's own flag, so a build drops
  // them instead of inlining all the env: the secret even from a build made in development mode.
  startBiblePlanner(
    startAppCheck({
      DEV: import.meta.env.DEV,
      VITE_APPCHECK_DEBUG_TOKEN: import.meta.env.DEV ? import.meta.env.VITE_APPCHECK_DEBUG_TOKEN : undefined,
    }),
    recordError,
    __DEV_SERVER__ ? (import.meta.env.VITE_DEV_SIGN_IN_SECRET ?? null) : null,
    logAnalyticsEvent,
    setAnalyticsUserProperty,
    getAnalyticsAppInstanceId,
  )
  if (testAccount !== null) signInToTestAccountAtLaunch(testAccount)
}

/** What scripts/readme-hero/capture-web.mjs sets on the page before it loads, to photograph a seeded screen. */
interface StoreScreenshotsRequest {
  readonly languageTag: string
  readonly isDark: boolean
  readonly screenCode: string | null
}

declare global {
  interface Window {
    __storeScreenshots?: StoreScreenshotsRequest
  }
}

/*
 * Why: the README's opening image photographs the web app seeded with the store captures' sample reading. Only that
 * capture sets the request, and only a library built with -Pbibleplanner.storeScreenshots=true seeds it: every other
 * page skips this, and the deployed library refuses it.
 */
export async function startStoreScreenshotsIfAsked() {
  const request = window.__storeScreenshots
  if (request === undefined) return
  await startStoreScreenshots(request.languageTag, request.isDark, request.screenCode)
}

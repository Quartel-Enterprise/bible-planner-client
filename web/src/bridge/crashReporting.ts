import { getCrashlytics, recordError } from 'firebase/crashlytics'

import { getFirebaseApp } from './firebaseApp'

/** Sends an error the page caught to Crashlytics; the ones nothing catches reach it by themselves. */
export type ErrorRecorder = (error: unknown) => void

/** What decides whether this page reports its errors. */
export interface CrashReportingEnv {
  /** import.meta.env.PROD: false on the dev server. */
  readonly PROD: boolean
  readonly hostname: string
  /** Set by the captures that photograph a seeded page (see bridge/shared.ts). */
  readonly isStoreScreenshots: boolean
}

// Why: the same hosts the shared library takes for a debug build (isDebugBuild), where it turns its own reports off.
const localHostnames = new Set(['localhost', '127.0.0.1'])

let recorder: ErrorRecorder | null = null

/*
 * Why: only the published site reports, as only release builds do on the other platforms. The dev server, a
 * production build served on this machine (vite preview, the captures) and a seeded page would file their own errors
 * under the version people use. The SDK has no switch to turn collection off, so there it is never started.
 */
export function startCrashReporting(env: CrashReportingEnv, appVersion: string): ErrorRecorder | null {
  if (!env.PROD || env.isStoreScreenshots || localHostnames.has(env.hostname)) return null
  try {
    // Why: from here on the SDK listens for uncaught errors and unhandled rejections, the Kotlin library's included.
    const crashlytics = getCrashlytics(getFirebaseApp(), { appVersion })
    recorder = (error) => {
      try {
        recordError(crashlytics, error)
      } catch (failure) {
        console.warn('Crashlytics failed to record an error', failure)
      }
    }
  } catch (error) {
    // Why: the page works without its crash reports, so a failure here must not stop it.
    console.warn('Crashlytics failed to start', error)
    recorder = null
  }
  return recorder
}

/** Reports an error the page caught itself, which never reaches the window's error event. */
export function reportError(error: unknown) {
  recorder?.(error)
}

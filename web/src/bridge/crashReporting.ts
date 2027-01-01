import { getCrashlytics, recordError } from 'firebase/crashlytics'

import { getFirebaseApp } from './firebaseApp'
import { isPublishedPage, type PublishedPageEnv } from './publishedPage'

/** Sends an error the page caught to Crashlytics; the ones nothing catches reach it by themselves. */
export type ErrorRecorder = (error: unknown) => void

let recorder: ErrorRecorder | null = null

// Why: the SDK has no switch to turn collection off, so where the page doesn't report it is never started.
/** Starts Crashlytics where the page reports its errors, and says whether it did. */
export function startCrashReporting(env: PublishedPageEnv, appVersion: string): boolean {
  if (!isPublishedPage(env)) return false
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
  return recorder !== null
}

/*
 * Why: an error something caught never reaches the window's error event, so it is sent here. Not named reportError:
 * that is a global of the page, which a call without the import would reach instead.
 */
export const reportCaughtError: ErrorRecorder = (error) => {
  recorder?.(error)
}

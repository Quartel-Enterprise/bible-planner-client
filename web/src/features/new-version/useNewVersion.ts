import { useEffect, useRef, useState } from 'react'

import { useIsTabHidden } from '@/lib/useIsTabHidden'

/** How often a visible tab asks for the published version. */
export const VERSION_CHECK_INTERVAL_MS = 5 * 60 * 1000

/** The least time between two checks, so switching windows back and forth doesn't ask each time. */
export const VERSION_CHECK_MIN_GAP_MS = 60 * 1000

/** The file each build publishes beside the app (vite.config.ts). */
const VERSION_URL = '/version.json'

/** A request that stalls is given up, so it doesn't hold back the checks after it. */
const VERSION_REQUEST_TIMEOUT_MS = 10_000

async function fetchPublishedVersion(): Promise<string | null> {
  try {
    const response = await fetch(VERSION_URL, { cache: 'no-store', signal: AbortSignal.timeout(VERSION_REQUEST_TIMEOUT_MS) })
    if (!response.ok) return null
    const body: unknown = await response.json()
    if (typeof body !== 'object' || body === null || !('version' in body)) return null
    return typeof body.version === 'string' ? body.version : null
  } catch {
    // Why: offline, or an answer that isn't the file (the app's page), says nothing about a new version.
    return null
  }
}

/**
 * The version the site publishes when it is another than the one this tab runs, null otherwise, asked when the tab is
 * opened, comes back to the front, and every few minutes while it is seen. Never asks while disabled.
 */
export function useNewVersion(currentVersion: string, isEnabled: boolean): string | null {
  const [newVersion, setNewVersion] = useState<string | null>(null)
  const isHidden = useIsTabHidden()
  const lastCheckRef = useRef(Number.NEGATIVE_INFINITY)

  useEffect(() => {
    if (!isEnabled || isHidden) return
    // Why: an answer that lands after the tab was hidden still counts, since the next return may be within the gap.
    const check = async () => {
      if (Date.now() - lastCheckRef.current < VERSION_CHECK_MIN_GAP_MS) return
      lastCheckRef.current = Date.now()
      const published = await fetchPublishedVersion()
      if (published !== null) setNewVersion(published === currentVersion ? null : published)
    }
    const onReturn = () => {
      void check()
    }
    onReturn()
    const interval = window.setInterval(onReturn, VERSION_CHECK_INTERVAL_MS)
    window.addEventListener('focus', onReturn)
    return () => {
      window.clearInterval(interval)
      window.removeEventListener('focus', onReturn)
    }
  }, [currentVersion, isEnabled, isHidden])

  return newVersion
}

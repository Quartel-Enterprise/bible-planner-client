import { useEffect, useState } from 'react'

import { useLocale } from '@/i18n/I18nProvider'
import type { Locale } from '@/i18n/messages'
import type { Watch } from './usePresenter'

/**
 * Reads something once from the shared library in a locale's language, calling back with it; a loader such as
 * loadBookNames, or a fake.
 */
export type Loader<T> = (locale: Locale, onLoaded: (value: T) => void) => Watch

interface Read<T> {
  readonly promise: Promise<T>
  /** Set once the read delivers, so a screen mounted later starts from it without waiting a render. */
  delivered?: { readonly value: T }
}

/*
 * Why: the names and titles only change with the app language, so each loader is read once per language instead of on
 * every tab switch, and read again when the user picks another one. Keyed by the loader itself, so a test's fake
 * loader gets its own reads.
 */
const reads = new WeakMap<Loader<unknown>, Map<Locale, Read<unknown>>>()

function readsOf<T>(load: Loader<T>): Map<Locale, Read<T>> {
  const cached = reads.get(load) as Map<Locale, Read<T>> | undefined
  if (cached) return cached
  const created = new Map<Locale, Read<T>>()
  reads.set(load, created)
  return created
}

function readOnce<T>(load: Loader<T>, locale: Locale): Read<T> {
  const byLocale = readsOf(load)
  const cached = byLocale.get(locale)
  if (cached) return cached
  let resolve: (value: T) => void = () => undefined
  const read: Read<T> = {
    promise: new Promise<T>((onResolve) => {
      resolve = onResolve
    }),
  }
  byLocale.set(locale, read)
  /*
   * Why: outside the Promise executor, so a loader that delivers at once finds the record already there. Its Watch is
   * never cancelled: the read is shared and cached for every later screen, and an in-memory string lookup, so a screen
   * leaving early doesn't stop it.
   */
  load(locale, (value) => {
    read.delivered = { value }
    resolve(value)
  })
  return read
}

function deliveredValue<T>(load: Loader<T>, locale: Locale): T | null {
  const delivered = (reads.get(load)?.get(locale) as Read<T> | undefined)?.delivered
  return delivered ? delivered.value : null
}

/**
 * The value a shared loader delivers once per app language (null until it does). The first screen that asks starts
 * the read, and every later one reuses it; a new language starts a new read, in that language whatever the shared code
 * applied meanwhile, and the value stays the old language's until it arrives. A screen passes the shared library's
 * loader, which this module doesn't import, so its tests never load the library.
 */
export function useLoaded<T>(load: Loader<T>): T | null {
  const locale = useLocale()
  // Why: the value remembers its loader, so another loader (another book's synopsis) never shows the previous one's.
  const [loaded, setLoaded] = useState(() => ({ load, value: deliveredValue(load, locale) }))
  useEffect(() => {
    let isMounted = true
    void readOnce(load, locale).promise.then((value) => {
      if (isMounted) setLoaded({ load, value })
    })
    return () => {
      isMounted = false
    }
  }, [load, locale])
  return loaded.load === load ? loaded.value : deliveredValue(load, locale)
}

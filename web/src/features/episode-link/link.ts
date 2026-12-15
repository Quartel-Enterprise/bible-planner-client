/*
 * An episode's share link: https://www.bibleplanner.app/e/<book>/<number>?t=<seconds>&lang=<pt-BR|en|es>, which the
 * landing page sends on to the same path here. The address is read once, when the page loads, and kept in the tab's
 * sessionStorage, so the link survives a web sign-in (its redirect comes back to the site's root) and a reload.
 */

/** A link whose address read well. Whether its book and episode exist is the shared EpisodeLinkViewModel's to say. */
export interface EpisodeLink {
  /** The media pipeline's lowercase slug ("genesis", "1-samuel"). */
  readonly book: string
  readonly number: number
  /** Where to start, in whole seconds; null to start where the person stopped. */
  readonly startSeconds: number | null
  /** The audio language asked for (pt-BR, en or es); null for the app's own pick. */
  readonly language: string | null
}

/** What an address holds: a link, an /e/ address that can't be one, or nothing for the app to open. */
export type AddressLink = { kind: 'link'; link: EpisodeLink } | { kind: 'invalid' } | null

const BOOK_PATTERN = /^[a-z0-9]+(?:-[a-z0-9]+)*$/
// Why: no episode of any book reaches four digits (Psalms has 151), and a padded number isn't the link's own form.
const NUMBER_PATTERN = /^(?:0|[1-9]\d{0,3})$/
// Why: a day is longer than any episode; a longer t is a typo, and the episode starts where the person stopped.
const SECONDS_PATTERN = /^\d{1,5}$/
const LANGUAGES: ReadonlySet<string> = new Set(['pt-BR', 'en', 'es'])

/**
 * The link in an address: /e/<book>/<number>, with an optional trailing slash and the optional t and lang parameters.
 * An unusable t or lang is dropped, as the link still names its episode; a path under /e/ whose book or number can't
 * be one is invalid; any other path is no link at all.
 */
export function parseAddress(pathname: string, search: string): AddressLink {
  const segments = pathname.split('/')
  if (segments[1] !== 'e' || segments.length < 3) return null
  // Why: "/e/genesis/1" splits into ["", "e", "genesis", "1"], and a trailing slash adds one empty segment.
  const parts = segments.at(-1) === '' ? segments.slice(2, -1) : segments.slice(2)
  const [book, number] = parts
  if (parts.length !== 2 || book === undefined || number === undefined) return { kind: 'invalid' }
  if (!BOOK_PATTERN.test(book) || !NUMBER_PATTERN.test(number)) return { kind: 'invalid' }
  const params = new URLSearchParams(search)
  const seconds = params.get('t')
  const language = params.get('lang')
  return {
    kind: 'link',
    link: {
      book,
      number: Number(number),
      startSeconds: seconds !== null && SECONDS_PATTERN.test(seconds) ? Number(seconds) : null,
      language: language !== null && LANGUAGES.has(language) ? language : null,
    },
  }
}

/** The public address of a link, which the native apps open (the "Continue in the app" banner's Open). */
export function publicUrl(link: EpisodeLink): string {
  const params = new URLSearchParams()
  if (link.startSeconds !== null) params.set('t', String(link.startSeconds))
  if (link.language !== null) params.set('lang', link.language)
  const query = params.toString()
  return `https://www.bibleplanner.app/e/${link.book}/${String(link.number)}${query === '' ? '' : `?${query}`}`
}

/** The part of sessionStorage the pending link uses, so tests can pass a fake. */
export interface LinkStorage {
  getItem(key: string): string | null
  setItem(key: string, value: string): void
  removeItem(key: string): void
}

const noStorage: LinkStorage = {
  getItem: () => null,
  setItem: () => undefined,
  removeItem: () => undefined,
}

/**
 * The tab's sessionStorage, each call guarded: a browser with site data turned off throws on reaching it, and a full
 * one on writing. Without it a link still opens, it just doesn't outlive the page.
 */
export function sessionLinkStorage(): LinkStorage {
  let storage: Storage
  try {
    storage = window.sessionStorage
  } catch {
    return noStorage
  }
  return {
    getItem: (key) => {
      try {
        return storage.getItem(key)
      } catch {
        return null
      }
    },
    setItem: (key, value) => {
      try {
        storage.setItem(key, value)
      } catch {
        // Kept for this page only.
      }
    },
    removeItem: (key) => {
      try {
        storage.removeItem(key)
      } catch {
        // Nothing was kept.
      }
    },
  }
}

/** The part of window.history the address is cleaned with. */
export interface AddressHistory {
  readonly state: unknown
  replaceState(state: unknown, unused: string, url: string): void
}

const STORAGE_KEY = 'bibleplanner.episodeLink'
// Why: long enough for a sign-in and a purchase, short enough that a link left behind doesn't reopen a day later.
const PENDING_MS = 30 * 60 * 1000

interface Stored {
  link: AddressLink
  at: number
}

/**
 * Takes the link out of the page's address, once, before the app starts: it is kept for the app to open and the
 * address goes back to the root, so the app's own resources (fetched relative to the page) and later reloads don't see
 * /e/. Returns what the address held, or the link a sign-in's redirect left pending.
 */
export function takeAddressLink(
  location: Pick<Location, 'pathname' | 'search' | 'hash'>,
  history: AddressHistory,
  storage: LinkStorage,
  now: number,
): AddressLink {
  const fromAddress = parseAddress(location.pathname, location.search)
  if (fromAddress !== null) {
    storage.setItem(STORAGE_KEY, JSON.stringify({ link: fromAddress, at: now } satisfies Stored))
    history.replaceState(history.state, '', `/${location.hash}`)
    return fromAddress
  }
  return readPendingLink(storage, now)
}

/** The link still waiting to be opened in this tab, or null. */
export function readPendingLink(storage: LinkStorage, now: number): AddressLink {
  const value = storage.getItem(STORAGE_KEY)
  if (value === null) return null
  try {
    const stored = JSON.parse(value) as Stored
    if (typeof stored.at === 'number' && now - stored.at < PENDING_MS && isAddressLink(stored.link)) return stored.link
  } catch {
    // An unreadable value is dropped below, as an expired one is.
  }
  storage.removeItem(STORAGE_KEY)
  return null
}

/** Forgets the pending link: it opened, or the person left it. */
export function clearPendingLink(storage: LinkStorage) {
  storage.removeItem(STORAGE_KEY)
}

function isAddressLink(value: unknown): value is Exclude<AddressLink, null> {
  if (typeof value !== 'object' || value === null) return false
  const candidate = value as { kind?: unknown; link?: Partial<EpisodeLink> }
  if (candidate.kind === 'invalid') return true
  const link = candidate.link
  return (
    candidate.kind === 'link' &&
    typeof link?.book === 'string' &&
    BOOK_PATTERN.test(link.book) &&
    typeof link.number === 'number' &&
    Number.isInteger(link.number) &&
    link.number >= 0 &&
    (link.startSeconds === null || typeof link.startSeconds === 'number') &&
    (link.language === null || (typeof link.language === 'string' && LANGUAGES.has(link.language)))
  )
}

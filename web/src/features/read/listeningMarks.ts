import { useEffect, useMemo, useRef, useState } from 'react'

import { sameChapter } from '@/components/listening/format'
import type { ListeningPlayer } from '@/components/listening/model'
import { chapterKey } from '@/lib/chapter'
import { cssPixels } from '@/lib/cssPixels'
import { verseElementId } from './format'
import type { ReadChapter } from './model'
import { stickyTopHeight } from './useReaderScroll'

/** The verse being read in a chapter, and the word within it: its target ("verse", "heading"…) and offsets. */
export interface ListeningMark {
  readonly verseNumber: number | null
  readonly word: { readonly target: string; readonly start: number; readonly end: number } | null
}

/*
 * Why: the marks of the chapters drawn, by chapterKey: the verse being read and the word within it, in the chapter that
 * plays. The word's offsets belong to the narrated version's text, so a chapter shown in another version marks only the
 * verse. A mark keeps its object while what it marks stays the same: the playback ticks many times between words, and a
 * new object each time would draw the chapter that plays again on every tick.
 */
export function useListeningMarks(
  player: ListeningPlayer | null | undefined,
  chapters: readonly ReadChapter[],
): ReadonlyMap<string, ListeningMark> {
  const playing = player && player.status !== 'finished' ? player : null
  const playingKey = playing ? chapterKey(playing.chapter) : null
  const shown = playingKey ? chapters.find((chapter) => chapterKey(chapter) === playingKey) : undefined
  const isSameVersion =
    playing !== null && shown !== undefined && playing.bibleVersionId.toLowerCase() === shown.bibleVersionId.toLowerCase()
  const verseNumber = playing?.verseNumber ?? null
  const wordTarget = isSameVersion ? (playing.wordTarget ?? null) : null
  const wordStart = playing?.wordStart ?? 0
  const wordEnd = playing?.wordEnd ?? 0
  const isShown = shown !== undefined
  return useMemo(() => {
    const marks = new Map<string, ListeningMark>()
    if (playingKey === null || !isShown) return marks
    marks.set(playingKey, {
      verseNumber,
      word: wordTarget === null ? null : { target: wordTarget, start: wordStart, end: wordEnd },
    })
    return marks
  }, [playingKey, isShown, verseNumber, wordTarget, wordStart, wordEnd])
}

type FollowPlace = 'following' | 'above' | 'below'

/** Where an element stands against the text between what sticks to the top and the reader's bottom. */
function placeOf(element: Element, bottomHeight: number): 'in' | 'above' | 'below' {
  const rect = element.getBoundingClientRect()
  if (rect.bottom <= stickyTopHeight()) return 'above'
  if (rect.top >= window.innerHeight - bottomHeight) return 'below'
  return 'in'
}

/** How long a scroll the reader started itself is let run at most where the browser doesn't say when it ends. */
const AUTO_SCROLL_MAX_MS = 2000

/*
 * Why: the text follows the verse being read, as on the other UIs, until the person scrolls it out of view: then it
 * stays where they left it, and the back-to-verse chip, pointing the way to the verse, brings it back. Scrolling the
 * verse into view again by hand follows it again, and so does a new session. In view means between what sticks to the
 * top and the reader's bottom (the mini player, the phone's bar), which hide the text under them. Only the reader on
 * top follows.
 */
export function useListeningFollow(verseId: string | null, isTopScreen: boolean) {
  const [place, setPlace] = useState<FollowPlace>('following')
  if (verseId === null && place !== 'following') setPlace('following')
  // Why: the page's scrolls are the reader's own until its smooth scroll ends, which may take longer for a long jump.
  const isAutoScrolling = useRef(false)
  const verseIdRef = useRef(verseId)
  const placeRef = useRef(place)
  useEffect(() => {
    verseIdRef.current = verseId
    placeRef.current = place
  })

  const scrollToVerse = (id: string) => {
    const element = document.getElementById(id)
    if (!element) return
    isAutoScrolling.current = true
    const end = () => {
      isAutoScrolling.current = false
      window.clearTimeout(timeout)
      window.removeEventListener('scrollend', end)
    }
    const timeout = window.setTimeout(end, AUTO_SCROLL_MAX_MS)
    window.addEventListener('scrollend', end)
    element.scrollIntoView({ block: 'center', behavior: 'smooth' })
  }

  // Why: away from the verse, a new verse may come into view by itself, which follows it again.
  useEffect(() => {
    if (!verseId || !isTopScreen) return
    const element = document.getElementById(verseId)
    if (!element) return
    const where = placeOf(element, cssPixels('--reader-bar-height'))
    if (placeRef.current === 'following') {
      if (where !== 'in') scrollToVerse(verseId)
      return
    }
    setPlace(where === 'in' ? 'following' : where)
  }, [verseId, isTopScreen])

  useEffect(() => {
    if (!isTopScreen) return
    // Why: read from the style only when it changes, not on every scroll, which would recalculate the styles.
    let bottomHeight = cssPixels('--reader-bar-height')
    const styleObserver = new MutationObserver(() => {
      bottomHeight = cssPixels('--reader-bar-height')
    })
    styleObserver.observe(document.documentElement, { attributes: true, attributeFilter: ['style'] })
    const onScroll = () => {
      const id = verseIdRef.current
      if (!id || isAutoScrolling.current) return
      const element = document.getElementById(id)
      if (!element) return
      const next = placeOf(element, bottomHeight)
      setPlace(next === 'in' ? 'following' : next)
    }
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      styleObserver.disconnect()
      window.removeEventListener('scroll', onScroll)
    }
  }, [isTopScreen])

  const backToVerse = () => {
    const id = verseIdRef.current
    if (!id) return
    setPlace('following')
    scrollToVerse(id)
  }
  return { isAway: place !== 'following' && verseId !== null, isVerseAbove: place === 'above', backToVerse }
}

/** The id of the verse being read, while it plays in one of the chapters drawn. */
export function listeningVerseId(player: ListeningPlayer | null | undefined, chapters: readonly ReadChapter[]): string | null {
  if (!player || player.status === 'finished') return null
  const verse = player.verseNumber
  if (verse === null || verse === undefined) return null
  if (!chapters.some((chapter) => sameChapter(player.chapter, chapter))) return null
  return verseElementId(player.chapter, verse)
}

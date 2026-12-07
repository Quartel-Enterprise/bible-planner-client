import { useEffect, useRef, useState } from 'react'

import { sameChapter } from '@/features/listening/format'
import type { ListeningPlayer } from '@/features/listening/model'
import { verseElementId } from './format'
import type { ReadChapter } from './model'

/** The verse being read in a chapter, and the word within it: its target ("verse", "heading"…) and offsets. */
export interface ListeningMark {
  readonly verseNumber: number | null
  readonly word: { readonly target: string; readonly start: number; readonly end: number } | null
}

/*
 * Why: the verse being read in chapter and the word within it, while that chapter plays. The word's offsets belong to
 * the narrated version's text, so a chapter shown in another version marks only the verse.
 */
export function listeningMarkOf(player: ListeningPlayer | null | undefined, chapter: ReadChapter): ListeningMark | null {
  if (!player || player.status === 'finished' || !sameChapter(player.chapter, chapter)) return null
  const isSameVersion = player.bibleVersionId.toLowerCase() === chapter.bibleVersionId.toLowerCase()
  const { wordTarget, wordStart, wordEnd } = player
  const hasWord = isSameVersion && wordTarget !== null && wordTarget !== undefined
  return {
    verseNumber: player.verseNumber ?? null,
    word: hasWord ? { target: wordTarget, start: wordStart ?? 0, end: wordEnd ?? 0 } : null,
  }
}

function isInView(element: Element): boolean {
  const rect = element.getBoundingClientRect()
  return rect.bottom > 0 && rect.top < window.innerHeight
}

/** How long a scroll the reader started itself is let run before the page's scrolls count as the person's again. */
const AUTO_SCROLL_MS = 900

/*
 * Why: the text follows the verse being read, as on the other UIs, until the person scrolls it out of view: then it
 * stays where they left it, and the back-to-verse chip brings the verse back. Scrolling the verse into view again by
 * hand follows it again. Only the reader on top follows.
 */
export function useListeningFollow(verseId: string | null, isTopScreen: boolean) {
  const [isAway, setIsAway] = useState(false)
  const autoScrollUntil = useRef(0)
  const verseIdRef = useRef(verseId)
  const isAwayRef = useRef(isAway)
  useEffect(() => {
    verseIdRef.current = verseId
    isAwayRef.current = isAway
  })

  const scrollToVerse = (id: string) => {
    const element = document.getElementById(id)
    if (!element) return
    autoScrollUntil.current = performance.now() + AUTO_SCROLL_MS
    element.scrollIntoView({ block: 'center', behavior: 'smooth' })
  }

  useEffect(() => {
    if (!verseId || !isTopScreen || isAwayRef.current) return
    const element = document.getElementById(verseId)
    if (element && !isInView(element)) scrollToVerse(verseId)
  }, [verseId, isTopScreen])

  useEffect(() => {
    if (!isTopScreen) return
    const onScroll = () => {
      const id = verseIdRef.current
      if (!id || performance.now() < autoScrollUntil.current) return
      const element = document.getElementById(id)
      if (element) setIsAway(!isInView(element))
    }
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      window.removeEventListener('scroll', onScroll)
    }
  }, [isTopScreen])

  const backToVerse = () => {
    const id = verseIdRef.current
    if (!id) return
    setIsAway(false)
    scrollToVerse(id)
  }
  const isVerseAbove = (): boolean => {
    const id = verseIdRef.current
    const element = id ? document.getElementById(id) : null
    return element !== null && element.getBoundingClientRect().bottom <= 0
  }
  return { isAway: isAway && verseId !== null, backToVerse, isVerseAbove }
}

/** The id of the verse being read, while it plays in one of the chapters drawn. */
export function listeningVerseId(player: ListeningPlayer | null | undefined, chapters: readonly ReadChapter[]): string | null {
  if (!player || player.status === 'finished') return null
  const verse = player.verseNumber
  if (verse === null || verse === undefined) return null
  if (!chapters.some((chapter) => sameChapter(player.chapter, chapter))) return null
  return verseElementId(player.chapter, verse)
}

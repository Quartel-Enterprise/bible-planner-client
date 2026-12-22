import { useEffect, useRef, useState } from 'react'

import type { EpisodePlayer, EpisodePlayerEvents } from './model'

/** The Document Picture-in-Picture API, which only Chromium's desktop browsers have and TypeScript doesn't declare yet. */
interface DocumentPictureInPicture {
  requestWindow(options: { width: number; height: number }): Promise<Window>
}

declare global {
  interface Window {
    readonly documentPictureInPicture?: DocumentPictureInPicture
  }
}

/** The size the window first opens at, 16:9 as the stage; the browser keeps the one the person gives it. */
const WINDOW_WIDTH = 480
const WINDOW_HEIGHT = 270

/** How long the window waits without a video before it closes: the next episode takes a moment to replace the last. */
export const NO_VIDEO_CLOSE_MS = 1000

const ENTER_ACTION = 'enterpictureinpicture'

function setEnterAction(onEnter: (() => void) | null) {
  try {
    // Why: TypeScript's list of actions doesn't have this one yet.
    navigator.mediaSession.setActionHandler(ENTER_ACTION as MediaSessionAction, onEnter)
  } catch {
    // Why: a browser throws for an action it doesn't know, which only leaves it without the automatic window.
  }
}

/*
 * Why: the window opens as an empty document, so it takes the page's style sheets, contrast and language. The sheets are
 * linked by their full address, which keeps the fonts they name by a relative one, and are waited for, so the stage
 * never shows without them. The stage is dark in the light theme too.
 */
async function dressAsPage(target: Document) {
  const { lang, dir, dataset } = document.documentElement
  Object.assign(target.documentElement, { lang, dir })
  Object.assign(target.documentElement.dataset, dataset, { theme: 'dark' })
  const sheets = document.querySelectorAll<HTMLElement>('style, link[rel="stylesheet"]')
  await Promise.all(
    Array.from(sheets, async (sheet) => {
      const copy = target.importNode(sheet, true)
      if (!(sheet instanceof HTMLLinkElement)) {
        target.head.append(copy)
        return
      }
      ;(copy as HTMLLinkElement).href = sheet.href
      await new Promise((resolve) => {
        copy.addEventListener('load', resolve)
        copy.addEventListener('error', resolve)
        target.head.append(copy)
      })
    }),
  )
}

/*
 * Why: leaving the tab while a video plays on the watch page keeps it in a small window over the other apps, as on
 * Android and iOS. The browser opens it by itself: it calls the media session's action once the tab hides, asks the
 * person for the permission in the window, and closes it when they come back to the tab. The action is only there while a
 * video plays, so audio only, a paused episode or a screen over the player leave the tab as before; the browser's own
 * media controls also offer it with the tab in view. Returns the open window, for the page to draw the stage in.
 */
export function useEpisodePictureInPicture(
  player: EpisodePlayer | null,
  isTop: boolean,
  events: EpisodePlayerEvents,
): Window | null {
  const [openWindow, setOpenWindow] = useState<Window | null>(null)
  const hasVideo = player !== null && !player.isAudioOnly
  // Why: the window takes a moment to open, and meanwhile the page may close or be covered, or its video go.
  const isWanted = useRef(false)
  useEffect(() => {
    isWanted.current = isTop && hasVideo
    return () => {
      isWanted.current = false
    }
  }, [isTop, hasVideo])
  const isOffered = hasVideo && isTop && player.status === 'playing'
  useEffect(() => {
    const api = window.documentPictureInPicture
    if (!isOffered || !api || !('mediaSession' in navigator)) return
    const open = async () => {
      const opened = await api.requestWindow({ width: WINDOW_WIDTH, height: WINDOW_HEIGHT })
      opened.addEventListener('pagehide', () => {
        setOpenWindow((current) => (current === opened ? null : current))
      })
      await dressAsPage(opened.document)
      if (opened.closed) return
      if (!isWanted.current) {
        opened.close()
        return
      }
      setOpenWindow(opened)
      events.handlePictureInPictureEnter()
    }
    setEnterAction(() => {
      // Why: the browser may refuse the window (a permission denied meanwhile); the tab then just plays on.
      open().catch(() => undefined)
    })
    return () => {
      setEnterAction(null)
    }
  }, [isOffered, events])
  // Why: the window belongs to the page's video, so it goes with the page.
  useEffect(
    () => () => {
      openWindow?.close()
    },
    [openWindow],
  )
  // Why: a covered player stops following the episode, so a window left open under another screen would freeze.
  useEffect(() => {
    if (!isTop) openWindow?.close()
  }, [openWindow, isTop])
  // Why: and with the video (the episode stopped, "Audio only"), but not in the moment between an episode and the next.
  useEffect(() => {
    if (!openWindow || hasVideo) return
    const timer = window.setTimeout(() => {
      openWindow.close()
    }, NO_VIDEO_CLOSE_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [openWindow, hasVideo])
  return openWindow
}

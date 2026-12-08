import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState, type ReactNode } from 'react'

import { MainNavigation, type MainTab } from '@/app/MainNavigation'
import { MainTabsContext, type MainTabs, type TabKey } from '@/app/mainTabs'
import { frameOf } from '@/navigation/stackLayout'

/** How long the frame waits before asking again to close the screens of a tab that left the list. */
const OWNER_TAB_POP_RETRY_MS = 1000

interface Props {
  /** The main tabs the web draws, empty until the shared ViewModel lists them. */
  tabs: readonly MainTab[]
  /** The kind of the screen that shows, undefined for an empty back stack. */
  shownKind: string | undefined
  /** How many entries the back stack holds. */
  stackSize: number
  /** The keys of the tabs that show once the shared ViewModel knows, null until then. */
  settledTabKeys: readonly string[] | null
  /** The tab the back stack's screens were opened from, undefined when they belong to none. */
  ownerTab: TabKey | undefined
  /** Goes back on the shared back stack until the main screen shows. */
  onPopToMain: () => void
  /** The screens of the back stack. */
  children: ReactNode
}

/*
 * Why: the selected main tab is plain state, kept here, above the back stack's screens, so the frame stays in place
 * while a day opens inside it, instead of each screen drawing a frame of its own. Picking a tab from a screen pushed
 * over the main one goes back to the main screen first.
 */
export function AppFrameContent({ tabs, settledTabKeys, shownKind, stackSize, ownerTab, onPopToMain, children }: Props) {
  // Why: a stack restored before the first render (a page back from a web sign-in) starts in the tab it belongs to.
  const [currentKey, setCurrentKey] = useState<TabKey>(ownerTab ?? 'plans')
  // Why: until the shared ViewModel knows which tabs show (episodes' flag still loading), every tab counts as listed,
  // so a stack restored after signing in isn't dropped before the list settles.
  const isListed = (key: TabKey) => settledTabKeys === null || settledTabKeys.includes(key)
  /*
   * Why: a screen the stack brings back on its own (the browser's Forward after a tab switch left it) belongs to the
   * tab that opened it, so the tab follows it instead of the frame marking the tab that was picked meanwhile.
   */
  const [seenOwnerTab, setSeenOwnerTab] = useState(ownerTab)
  if (ownerTab !== seenOwnerTab) {
    setSeenOwnerTab(ownerTab)
    if (ownerTab !== undefined && ownerTab !== currentKey && isListed(ownerTab)) setCurrentKey(ownerTab)
  }
  /*
   * Why: a tab the shared ViewModel stops listing (Episodes, once its Remote Config flag turns off) leaves the frame, so
   * the selection falls back to Plans, as NavTabState.keepSelectedIn does on the other UIs, and the screens it opened
   * leave the back stack with it.
   */
  if (!isListed(currentKey)) setCurrentKey('plans')
  const isOwnerTabGone = ownerTab !== undefined && !isListed(ownerTab)
  // Why: App drops a pop asked again too soon after a back from the same screen, so it is asked again until it lands.
  useEffect(() => {
    if (!isOwnerTabGone) return
    onPopToMain()
    const retry = setInterval(onPopToMain, OWNER_TAB_POP_RETRY_MS)
    return () => {
      clearInterval(retry)
    }
  }, [isOwnerTabGone, stackSize, onPopToMain])
  const [beforeTabSelect] = useState(() => new Set<() => void>())
  const onBeforeTabSelect = useCallback(
    (listener: () => void) => {
      beforeTabSelect.add(listener)
      return () => {
        beforeTabSelect.delete(listener)
      }
    },
    [beforeTabSelect],
  )
  const mainTabs = useMemo<MainTabs>(() => ({ currentKey, onBeforeTabSelect }), [currentKey, onBeforeTabSelect])
  const isMainShown = shownKind === 'main'
  /*
   * Why: a tab picked from a screen pushed over another tab waits for the main screen to show again, since going back
   * lands a moment later (the screen's own back event goes through its ViewModel). Switching at once would mark the
   * new tab, and name it in the breadcrumb, around the screen that is still there. Going back may land on a screen
   * under the one it left before the main one (the paywall's own back pops it alone, and the app goes on from there),
   * so only a screen that opens meanwhile, in place of the main one, with a back stack that didn't shrink, drops the
   * wait.
   */
  const [pendingKey, setPendingKey] = useState<TabKey | null>(null)
  const [seenShown, setSeenShown] = useState({ kind: shownKind, stackSize })
  /*
   * Why: the tab picked from a pushed screen starts from its top, but the back stack's host first gives the main screen
   * back where the tab that was left was scrolled. The effect runs after the host's own, being above it.
   */
  const startsFromTop = useRef(false)
  if (shownKind !== seenShown.kind || stackSize !== seenShown.stackSize) {
    setSeenShown({ kind: shownKind, stackSize })
    if (pendingKey !== null && shownKind !== seenShown.kind) {
      if (isMainShown) {
        setPendingKey(null)
        setCurrentKey(pendingKey)
      } else if (stackSize >= seenShown.stackSize) {
        setPendingKey(null)
      }
    }
  }
  useLayoutEffect(() => {
    if (!startsFromTop.current || (!isMainShown && pendingKey !== null)) return
    startsFromTop.current = false
    if (isMainShown) window.scrollTo({ top: 0 })
  }, [shownKind, isMainShown, pendingKey])
  const frame = frameOf(shownKind)
  return (
    <MainTabsContext value={mainTabs}>
      <MainNavigation
        tabs={tabs}
        currentKey={currentKey}
        isTabShown={isMainShown}
        isFramed={frame !== undefined}
        hasBottomBar={frame?.hasBottomBar ?? false}
        onTabSelect={(key) => {
          for (const listener of beforeTabSelect) listener()
          onPopToMain()
          // Why: the tab a screen goes back to keeps where it was scrolled; another tab starts from its top.
          if (key === currentKey) {
            setPendingKey(null)
            return
          }
          if (isMainShown) {
            setCurrentKey(key)
            window.scrollTo({ top: 0 })
          } else {
            setPendingKey(key)
            startsFromTop.current = true
          }
        }}
      >
        {children}
      </MainNavigation>
    </MainTabsContext>
  )
}

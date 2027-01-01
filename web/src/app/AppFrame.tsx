import { MainPresenter, type JsMainTab } from 'bibleplanner-shared'
import { useCallback, type ReactNode } from 'react'

import { AppFrameContent } from '@/app/AppFrameContent'
import { isTabKey, type TabKey } from '@/app/mainTabs'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { MobileAppCallout } from '@/features/mobile-app/MobileAppCallout'

interface Props {
  /** The kind of the screen that shows, undefined for an empty back stack. */
  shownKind: string | undefined
  /** How many entries the back stack holds. */
  stackSize: number
  /** The tab the back stack's screens were opened from, undefined when they belong to none. */
  ownerTab: TabKey | undefined
  /** Goes back on the shared back stack until the main screen shows. */
  onPopToMain: () => void
  /** The screens of the back stack. */
  children: ReactNode
}

/**
 * The app's frame over the shared MainViewModel, which lists the main tabs and says whether the callout to get the
 * phone app shows, through its presenter.
 */
export function AppFrame({ shownKind, stackSize, ownerTab, onPopToMain, children }: Props) {
  const presenter = usePresenter(() => new MainPresenter())
  const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
  const isMobileAppCalloutVisible = useWatch(presenter, (p, onChange: (isVisible: boolean) => void) =>
    p.observeMobileAppCalloutVisible(onChange),
  )
  const onTabShown = useCallback(
    (key: TabKey) => {
      presenter?.handleTabShown(key)
    },
    [presenter],
  )
  const onTabClick = useCallback(
    (key: TabKey) => {
      presenter?.handleTabClick(key)
    },
    [presenter],
  )
  return (
    <AppFrameContent
      // Why: a tab the shared ViewModel lists but the web doesn't draw yet would be an item that opens nothing.
      tabs={
        tabs?.flatMap(({ key, profileName, profilePhotoUrl }) =>
          isTabKey(key) ? [{ key, profileName, profilePhotoUrl }] : [],
        ) ?? []
      }
      shownKind={shownKind}
      stackSize={stackSize}
      ownerTab={ownerTab}
      onPopToMain={onPopToMain}
      onTabClick={onTabClick}
      onTabShown={onTabShown}
      sidebarFooter={
        presenter && isMobileAppCalloutVisible ? (
          <MobileAppCallout
            onClick={() => {
              presenter.handleMobileAppCalloutClick()
            }}
            onDismiss={() => {
              presenter.handleMobileAppCalloutDismiss()
            }}
          />
        ) : undefined
      }
    >
      {children}
    </AppFrameContent>
  )
}

import { X } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'

import { logAnalyticsEvent, WebEvent } from '@/bridge/analytics'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { FLOATING_BOTTOM_LAYER } from '@/lib/floatingBottomLayer'
import { useNewVersion } from './useNewVersion'

interface Props {
  currentVersion: string
  /** False on the dev server, which publishes no version. */
  isEnabled: boolean
  onReload: () => void
}

/*
 * Why: it floats where the snackbar stands, above the bottom bars, rather than push the page, which would move the text
 * under someone reading. One layer under the snackbar, so a message shows over it for its few seconds. The live region
 * stays in the page so the banner is announced when it appears.
 */
export function NewVersionBanner({ currentVersion, isEnabled, onReload }: Props) {
  const { newVersion: strings, close } = useMessages()
  const newVersion = useNewVersion(currentVersion, isEnabled)
  // Why: reloading stops the audio and drops what is half written, so the banner can be put away until a later version.
  const [dismissedVersion, setDismissedVersion] = useState<string | null>(null)
  const offeredVersion = newVersion !== dismissedVersion ? newVersion : null
  // Why: an edge still serving the old version.json takes the banner away and back for the same version.
  const loggedVersion = useRef<string | null>(null)
  useEffect(() => {
    if (offeredVersion === null || offeredVersion === loggedVersion.current) return
    loggedVersion.current = offeredVersion
    logAnalyticsEvent(WebEvent.newVersionPromptShown)
  }, [offeredVersion])
  return (
    <div role="status" aria-live="polite" className={`${FLOATING_BOTTOM_LAYER} z-30 flex justify-center`}>
      {offeredVersion !== null && (
        <div className="pointer-events-auto flex max-w-lg items-center gap-2 rounded-lg border bg-card py-2 pr-2 pl-4 text-sm text-card-foreground shadow-lg">
          <span>{strings.available}</span>
          <Button
            size="sm"
            onClick={() => {
              logAnalyticsEvent(WebEvent.newVersionReloadClicked)
              onReload()
            }}
          >
            {strings.reload}
          </Button>
          <Button
            variant="ghost"
            size="icon"
            className="size-8"
            aria-label={close}
            onClick={() => {
              logAnalyticsEvent(WebEvent.newVersionPromptDismissed)
              setDismissedVersion(offeredVersion)
            }}
          >
            <X aria-hidden />
          </Button>
        </div>
      )}
    </div>
  )
}

import { X } from 'lucide-react'
import { useState } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { FLOATING_BOTTOM_POSITION } from '@/lib/floatingBottomPosition'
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
  return (
    <div role="status" aria-live="polite" className={`${FLOATING_BOTTOM_POSITION} z-30 flex justify-center`}>
      {newVersion !== null && newVersion !== dismissedVersion && (
        <div className="pointer-events-auto flex max-w-lg items-center gap-2 rounded-lg border bg-card py-2 pr-2 pl-4 text-sm text-card-foreground shadow-lg">
          <span>{strings.available}</span>
          <Button size="sm" onClick={onReload}>
            {strings.reload}
          </Button>
          <Button
            variant="ghost"
            size="icon"
            className="size-8"
            aria-label={close}
            onClick={() => {
              setDismissedVersion(newVersion)
            }}
          >
            <X aria-hidden />
          </Button>
        </div>
      )}
    </div>
  )
}

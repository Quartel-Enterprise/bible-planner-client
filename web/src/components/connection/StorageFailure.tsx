import { useEffect } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { ConnectionAnimation } from './ConnectionAnimation'
import { useConnectionActions } from './connectionActions'

/** The chapter didn't fit in the browser: the versions to free up space from, and the text in one already here. */
export function StorageFailure({
  onManageVersions,
  onRetry,
  onReadDownloaded,
}: {
  onManageVersions: () => void
  onRetry: () => void
  onReadDownloaded: (() => void) | undefined
}) {
  const { connection: strings } = useMessages()
  const actions = useConnectionActions()
  useEffect(() => actions?.addShownFailure(), [actions])
  return (
    <section role="status" className="mx-auto flex max-w-sm flex-col items-center gap-3 px-6 py-10 text-center">
      <ConnectionAnimation cause="no_storage" className="max-w-65" />
      <h2 className="text-xl font-semibold">{strings.storageTitle}</h2>
      <p className="text-sm text-muted-foreground">{strings.storageMessage}</p>
      <Button size="lg" className="mt-3" onClick={onManageVersions}>
        {strings.manageVersions}
      </Button>
      {onReadDownloaded && (
        <Button variant="ghost" onClick={onReadDownloaded}>
          {strings.readDownloaded}
        </Button>
      )}
      <Button variant="link" size="sm" onClick={onRetry}>
        {strings.retry}
      </Button>
    </section>
  )
}

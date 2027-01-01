import { logAnalyticsEvent, WebEvent } from '@/bridge/analytics'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/**
 * "Continue in the app" over a share link opened on a phone-width screen (board F9WebShare): Open goes to the link's
 * public address, which the installed app takes, and the landing page otherwise.
 */
export function ContinueInAppBanner({ href }: { href: string }) {
  const strings = useMessages()
  return (
    <aside
      aria-label={strings.episodeLink.continueInApp}
      className="flex items-center gap-3 border-b bg-card px-4 py-2 text-card-foreground"
    >
      <img src="/logo.svg" alt="" className="size-8 shrink-0 rounded-lg" />
      <div className="min-w-0 flex-1 leading-tight">
        <p className="truncate text-sm font-semibold">{strings.appName}</p>
        <p className="truncate text-xs text-muted-foreground">{strings.episodeLink.continueInApp}</p>
      </div>
      <Button asChild size="sm">
        <a
          href={href}
          onClick={() => {
            logAnalyticsEvent(WebEvent.continueInAppClicked)
          }}
        >
          {strings.episodeLink.open}
        </a>
      </Button>
    </aside>
  )
}

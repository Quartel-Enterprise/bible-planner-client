import { Lock, Unlink } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { EpisodesFailed } from '@/components/EpisodesMessage'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/** What a share link shows before its player opens: the shapes of JsEpisodeLinkState React draws. */
export type EpisodeLinkView =
  | { readonly status: 'loading' }
  | { readonly status: 'unavailable' }
  /**
   * The series couldn't load (offline, or App Check refused the app): a retry asks again, so an outage never reads as a
   * missing episode.
   */
  | { readonly status: 'failed'; readonly isAppCheckRejected: boolean; readonly cause?: string | null }
  | {
      readonly status: 'locked'
      readonly bookName: string
      readonly episodeNumber: number
      readonly title: string
      /** The book's free introduction, null when it has none to offer. */
      readonly introEpisodeNumber: number | null
    }

interface Props {
  view: EpisodeLinkView
  onProClick: () => void
  onIntroClick: () => void
  onSeeEpisodes: () => void
  onRetry: () => void
}

/**
 * A share link the app can't play right away (board F9WebShare): a Pro episode, with the way to Pro and to the book's
 * free introduction, one that doesn't exist or isn't published, with the way to the Episodes tab, or a series that
 * couldn't load, with a retry, as the Episodes tab has. The player itself draws the link once it opens.
 */
export function EpisodeLinkContent({ view, onProClick, onIntroClick, onSeeEpisodes, onRetry }: Props) {
  const { episodeLink: strings } = useMessages()
  if (view.status === 'loading') return <LoadingState />
  if (view.status === 'failed') return <EpisodesFailed isAppCheckRejected={view.isAppCheckRejected} cause={view.cause} onRetry={onRetry} />
  if (view.status === 'unavailable') {
    return (
      <main className="mx-auto flex max-w-md flex-col items-center gap-3 px-6 py-16 text-center">
        <Unlink aria-hidden className="size-10 text-muted-foreground" strokeWidth={1.6} />
        <h1 className="text-lg font-semibold">{strings.unavailableTitle}</h1>
        <p className="text-sm text-muted-foreground">{strings.unavailableMessage}</p>
        <Button onClick={onSeeEpisodes}>{strings.seeEpisodes}</Button>
      </main>
    )
  }
  return (
    <main className="mx-auto flex max-w-md flex-col items-center gap-4 px-6 py-16 text-center">
      <Lock aria-hidden className="size-10 text-muted-foreground" strokeWidth={1.6} />
      <p className="rounded-full bg-primary/12 px-3 py-1 text-xs font-bold tracking-wider text-primary uppercase">
        {strings.proEpisode(view.episodeNumber)}
      </p>
      <h1 className="font-serif text-2xl font-semibold">{view.title === '' ? view.bookName : view.title}</h1>
      <div className="flex flex-col gap-2">
        <Button onClick={onProClick}>{strings.learnPro}</Button>
        {view.introEpisodeNumber !== null && (
          <Button variant="outline" onClick={onIntroClick}>
            {strings.listenIntro}
          </Button>
        )}
      </div>
    </main>
  )
}

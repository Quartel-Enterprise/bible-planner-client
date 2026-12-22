import { Highlighter } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { useMediaQuery } from '@/lib/useMediaQuery'
import type { ReadEvents } from './model'

/** The one-off hint on highlighting a phrase, in the words of the pointer at hand: a finger holds, a mouse drags. */
export function PhraseHint({ events }: { events: ReadEvents }) {
  const { read: strings } = useMessages()
  const isTouch = useMediaQuery('(pointer: coarse)')
  return (
    <div className="pointer-events-none flex justify-center px-4 pb-3">
      <div className="pointer-events-auto flex max-w-xl items-center gap-3 rounded-xl border bg-background py-2 pr-2 pl-4 shadow-lg">
        <Highlighter aria-hidden className="size-4 shrink-0 text-primary" />
        <p className="text-sm">{isTouch ? strings.phraseHint : strings.phraseHintMouse}</p>
        <Button
          variant="ghost"
          size="sm"
          className="shrink-0 text-primary hover:text-primary"
          onClick={() => {
            events.handlePhraseHintDismissClick()
          }}
        >
          {strings.dismissPhraseHint}
        </Button>
      </div>
    </div>
  )
}

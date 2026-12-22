import { Bookmark, BookmarkCheck, Copy, NotebookPen, Share2, SquarePen, X, type LucideIcon } from 'lucide-react'
import { useEffect, useRef } from 'react'

import { Button } from '@/components/ui/button'
import { revealSelectedPhrase } from '@/features/read/revealPhrase'
import { useMessages } from '@/i18n/I18nProvider'
import { cssPixels } from '@/lib/cssPixels'
import { bookName } from '@/lib/format'
import { useElementSizeVariable } from '@/lib/useElementSizeVariable'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { CustomColorPicker } from './CustomColorPicker'
import { HighlightPalette } from './HighlightPalette'
import type { BookNames, VerseSelectionEvents, VerseSelectionState } from './model'

function ActionButton({
  Icon,
  label,
  isPressed,
  onClick,
}: {
  Icon: LucideIcon
  label: string
  /** Set on the toggles (save, note), left out on the plain actions. */
  isPressed?: boolean
  onClick: () => void
}) {
  return (
    <Button
      variant="outline"
      aria-pressed={isPressed}
      className={cn('min-w-0', isPressed && 'text-primary hover:text-primary')}
      onClick={onClick}
    >
      <Icon aria-hidden />
      <span className="truncate">{label}</span>
    </Button>
  )
}

function SelectionActions({
  state,
  events,
  onCopyClick,
}: {
  state: VerseSelectionState
  events: VerseSelectionEvents
  onCopyClick?: () => void
}) {
  const strings = useMessages().verseSelection
  return (
    <div className="grid grid-cols-2 gap-2">
      <ActionButton
        Icon={state.isSelectionSaved ? BookmarkCheck : Bookmark}
        label={state.isSelectionSaved ? strings.savedVerses : strings.saveVerses}
        isPressed={state.isSelectionSaved}
        onClick={() => {
          events.handleToggleSavedClick()
        }}
      />
      <ActionButton
        Icon={state.hasNote ? NotebookPen : SquarePen}
        label={state.hasNote ? strings.viewNote : strings.addNote}
        isPressed={state.hasNote}
        onClick={() => {
          events.handleNoteClick()
        }}
      />
      <ActionButton
        Icon={Share2}
        label={strings.share}
        onClick={() => {
          events.handleShareClick()
        }}
      />
      <ActionButton
        Icon={Copy}
        label={strings.copy}
        onClick={() => {
          onCopyClick?.()
          events.handleCopyClick()
        }}
      />
    </div>
  )
}

/** From this width the panel fits beside the reader's text instead of over its bottom. */
const besideQuery = '(min-width: 80rem)'

interface Props {
  state: VerseSelectionState
  bookNames: BookNames
  events: VerseSelectionEvents
  /** Runs in the copy click before the event is sent, so the page can start the clipboard write in the user's gesture. */
  onCopyClick?: () => void
  /** Whether the panel opened before and only comes back from under another screen, where the page was left as it is. */
  isReturning?: boolean
}

/**
 * The verse selection panel: the reference with a close button, the selected phrase with the way back to its whole
 * verses, the highlight colors, the custom color picker, and the save, note, share and copy actions. Not modal, so the
 * reader keeps taking the clicks that grow the selection. On a desktop it stands beside the text, which makes room for
 * its width; on a tablet it is a card floating over the page's bottom and on a phone a drawer there, and the reader pads
 * its end by the panel's height. Escape closes it like its button, wherever the focus is: clicking a verse leaves the
 * focus on the verse, outside the panel.
 */
export function VerseSelectionContent({ state, bookNames, events, onCopyClick, isReturning = false }: Props) {
  const strings = useMessages().verseSelection
  const isBeside = useMediaQuery(besideQuery)
  const panelRef = useElementSizeVariable<HTMLElement>(
    isBeside ? '--side-overlay-width' : '--bottom-overlay-height',
    isBeside ? 'width' : 'height',
  )
  const isReturningRef = useRef(isReturning)
  // Why: once, as the panel opens over the words that opened it; the next ones are chosen beside it, in sight.
  useEffect(() => {
    if (!isBeside && !isReturningRef.current) revealSelectedPhrase(cssPixels('--bottom-overlay-height') + cssPixels('--mini-player-height'))
  }, [isBeside])
  // Why: closing pops the panel's route once it lands, so a second click or Escape meanwhile would pop the reader too.
  const closeOnce = useOnce()
  const close = () => {
    closeOnce(() => {
      events.handleClose()
    })
  }
  const closeRef = useRef(close)
  useEffect(() => {
    closeRef.current = close
  })
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      // Why: a menu or dialog open over the page (a context menu, the note editor) handles its own Escape first.
      if (event.key !== 'Escape' || event.defaultPrevented) return
      event.preventDefault()
      closeRef.current()
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [])
  const title = strings.reference(bookName(state.bookId, bookNames), state.chapterNumber, state.verseNumbers)
  return (
    <section
      ref={panelRef}
      aria-label={title}
      className={cn(
        // Why: a dialog takes the page's scroll bar away, and says its width here so that what is fixed stays in place.
        'pointer-events-none fixed right-(--removed-body-scroll-bar-size,0px) z-30',
        isBeside
          ? 'top-[calc(var(--header-height,3.5rem)+var(--frame-inset,0px)/2+1.5rem)] w-[23.75rem] pr-10'
          : // Why: it starts after --rail-width, so it centers on the text beside the frame's rail, as the snackbar
            // does, and stands on an episode's mini player floating over the reader.
            'bottom-(--mini-player-height,0px) left-(--rail-width,0px) md:px-4 md:pb-6',
      )}
    >
      <div
        className={cn(
          'pointer-events-auto flex flex-col gap-3 overflow-y-auto border bg-background p-4 duration-200 animate-in fade-in-0',
          isBeside
            ? 'max-h-[calc(100dvh-var(--header-height,3.5rem)-4rem-var(--reader-bar-height,0px)-var(--mini-player-height,0px))] rounded-xl shadow-sm'
            : 'mx-auto max-h-[70svh] shadow-xl slide-in-from-bottom-4 max-md:rounded-t-xl max-md:border-x-0 max-md:border-b-0 md:max-w-[26.25rem] md:rounded-xl',
        )}
      >
        <div className="flex items-start gap-2">
          <div className="min-w-0 flex-1">
            <h2 className="font-semibold">{title}</h2>
            {state.phraseQuote != null && <p className="text-[13px] text-muted-foreground">{strings.phraseSelected}</p>}
          </div>
          <Button variant="outline" size="icon" aria-label={strings.close} onClick={close}>
            <X aria-hidden />
          </Button>
        </div>
        {state.phraseQuote != null && (
          <>
            <blockquote className="line-clamp-3 font-serif text-[15px] italic">“{state.phraseQuote}”</blockquote>
            <Button
              variant="outline"
              size="sm"
              className="self-start"
              onClick={(event) => {
                // Why: the button leaves with the phrase, and would take the keyboard's focus out of the panel.
                event.currentTarget.closest('section')?.querySelector('button')?.focus()
                events.handleWholeVersesClick()
              }}
            >
              {strings.wholeVerse}
            </Button>
          </>
        )}
        <HighlightPalette state={state} events={events} />
        {state.customColors.length > 0 && <p className="text-xs text-muted-foreground">{strings.customColorHint}</p>}
        {state.customColorPicker && <CustomColorPicker picker={state.customColorPicker} events={events} />}
        <SelectionActions state={state} events={events} onCopyClick={onCopyClick} />
      </div>
    </section>
  )
}

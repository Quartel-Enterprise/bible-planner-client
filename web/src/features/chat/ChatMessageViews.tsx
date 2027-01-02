import { useEffect } from 'react'
import { ArrowUpRight, CircleAlert, Clock, Hourglass, LoaderCircle, RefreshCw, CloudOff } from 'lucide-react'

import { useConnectionActions } from '@/components/connection/connectionActions'
import { connectionCauseText } from '@/components/connection/format'
import { useRetryWhenFixed } from '@/components/connection/useRetryWhenFixed'
import { Button } from '@/components/ui/button'
import { displayFont, readerFontFamily } from '@/lib/readerFonts'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import type { ChatQuote } from './model'
import { splitByQuotes } from './quotePieces'

const QUOTE_FONT_FAMILY = readerFontFamily(displayFont)

// Why: the welcome and the question still being sent quote nothing.
const NO_QUOTES: readonly ChatQuote[] = []

/*
 * Why: one message of the thread, the user's on the trailing side on a tint of the primary, the assistant's on the
 * leading side, with a caret while its answer streams. Neither is filled, so the composer's button stays the chat's
 * only accent. The AI writes plain text, so nothing reads as Markdown. The words an answer quotes from Scripture take
 * the reader's serif, in spans of the same paragraph: what is selected, copied or read aloud doesn't change.
 */
export function ChatBubble({
  text,
  quotes = NO_QUOTES,
  isFromUser,
  isStreaming,
}: {
  text: string
  quotes?: readonly ChatQuote[]
  isFromUser: boolean
  isStreaming: boolean
}) {
  const hasQuotes = quotes.length > 0
  return (
    <div className={cn('flex', isFromUser ? 'justify-end pl-[15%]' : 'justify-start pr-[15%]')}>
      <p
        className={cn(
          'rounded-[18px] px-3.5 py-2.5 text-[15px] leading-6 break-words whitespace-pre-wrap',
          isFromUser ? 'rounded-br-sm bg-primary/15' : 'rounded-tl-sm bg-muted',
        )}
      >
        {hasQuotes
          ? splitByQuotes(text, quotes).map((piece, index) =>
              piece.isQuote ? (
                <span key={index} data-testid="scripture-quote" style={{ fontFamily: QUOTE_FONT_FAMILY }}>
                  {piece.text}
                </span>
              ) : (
                piece.text
              ),
            )
          : text}
        {isStreaming && (
          <span aria-hidden data-testid="streaming-caret" className="text-primary">
            {' ▌'}
          </span>
        )}
      </p>
    </div>
  )
}

/** Shown while the assistant works on an answer that hasn't started streaming. */
export function ChatThinkingRow() {
  const strings = useMessages().chat
  return (
    <div className="flex justify-start">
      <p role="status" className="flex items-center gap-2 px-1 py-1 text-sm text-muted-foreground">
        <LoaderCircle aria-hidden className="size-4 animate-spin text-primary motion-reduce:animate-none" />
        {strings.thinking}
      </p>
    </div>
  )
}

interface FailureProps {
  /** "rate_limited", the cause of a connection's failure ("server", "offline"…) or "generic". */
  kind: string
  cooldownSeconds: number
  onRetry: () => void
}

/** A send that failed: what happened with a retry, or rate limited with the seconds left before the retry comes back. */
export function ChatFailureCard({ kind, cooldownSeconds, onRetry }: FailureProps) {
  const { chat: strings, connection } = useMessages()
  const actions = useConnectionActions()
  const isRateLimited = kind === 'rate_limited'
  const isConnection = !isRateLimited && kind !== 'generic'
  const isTop = useIsTopScreen()
  const isTold = isConnection && isTop
  useEffect(() => (isTold ? actions?.addShownFailure() : undefined), [actions, isTold])
  useRetryWhenFixed(isTold ? kind : null, true, onRetry)
  const text = isRateLimited
    ? { title: strings.rateLimitTitle, message: strings.rateLimitMessage }
    : isConnection
      ? connectionCauseText(kind, connection)
      : { title: strings.failedTitle, message: strings.failedMessage }
  return (
    <section
      aria-label={text.title}
      className="flex flex-col items-start gap-2 rounded-xl border bg-card p-4"
    >
      <h2 className="flex items-center gap-2 text-[15px] leading-6 font-bold">
        {isRateLimited ? (
          <Clock aria-hidden className="size-4.5 text-muted-foreground" />
        ) : isConnection ? (
          <CloudOff aria-hidden className="size-4.5 text-muted-foreground" />
        ) : (
          <CircleAlert aria-hidden className="size-4.5 text-muted-foreground" />
        )}
        {text.title}
      </h2>
      <p className="text-sm text-muted-foreground">{text.message}</p>
      {isRateLimited && cooldownSeconds > 0 ? (
        <p className="flex items-center gap-1.5 text-sm text-muted-foreground tabular-nums">
          <Hourglass aria-hidden className="size-4" />
          {strings.rateLimitCountdown(cooldownSeconds)}
        </p>
      ) : (
        <div className="flex flex-wrap items-center gap-2">
          <Button variant="outline" size="sm" onClick={onRetry}>
            <RefreshCw aria-hidden />
            {strings.retry}
          </Button>
          {isConnection && actions && (
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                actions.openTrouble(kind)
              }}
            >
              {connection.understand}
            </Button>
          )}
        </div>
      )}
    </section>
  )
}

/** A suggested question, in the thread before the first message or in the composer's suggestion bar after it. */
export function ChatSuggestionButton({ suggestion, onClick }: { suggestion: string; onClick: (suggestion: string) => void }) {
  return (
    <button
      type="button"
      onClick={() => {
        onClick(suggestion)
      }}
      className="flex w-full items-start gap-2.5 rounded-lg border px-3.5 py-2 text-left text-[13px] leading-5 font-medium outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50"
    >
      <span className="line-clamp-3 flex-1">{suggestion}</span>
      <ArrowUpRight aria-hidden className="mt-0.5 size-4 shrink-0 text-muted-foreground" />
    </button>
  )
}

/** The questions offered before the first message, each sent on a click. */
export function ChatSuggestionList({
  suggestions,
  onClick,
}: {
  suggestions: readonly string[]
  onClick: (suggestion: string) => void
}) {
  const strings = useMessages().chat
  return (
    <section aria-label={strings.suggestionsLabel} className="flex flex-col gap-2">
      <h2 aria-hidden className="text-xs font-bold tracking-wide text-muted-foreground">
        {strings.suggestionsLabel}
      </h2>
      {suggestions.map((suggestion) => (
        <ChatSuggestionButton key={suggestion} suggestion={suggestion} onClick={onClick} />
      ))}
    </section>
  )
}

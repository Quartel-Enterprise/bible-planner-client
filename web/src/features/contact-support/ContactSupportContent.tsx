import { Copy, Mail, MessageCircle } from 'lucide-react'
import { type ReactNode, useId } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { WhatsAppIcon } from '@/components/WhatsAppIcon'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { diagnosticsRows } from './format'
import type { ContactSupport, ContactSupportEvents } from './model'

/** A titled section, its label over the box so it doesn't read as part of what the box holds. */
function LabeledSection({ label, children }: { label: string; children: ReactNode }) {
  const labelId = useId()
  return (
    <section aria-labelledby={labelId} className="flex flex-col gap-2">
      <h3 id={labelId} className="px-1 text-sm font-semibold text-muted-foreground">
        {label}
      </h3>
      {children}
    </section>
  )
}

function Diagnostics({ state }: { state: ContactSupport }) {
  const messages = useMessages()
  return (
    <LabeledSection
      label={state.hasWhatsApp ? messages.contactSupport.messageDiagnosticsHeader : messages.contactSupport.diagnosticsHeader}
    >
      <dl className="divide-y rounded-xl border bg-card text-sm text-card-foreground">
        {diagnosticsRows(state, messages).map((row) => (
          <div key={row.label} className="flex justify-between gap-4 px-4 py-2.5">
            <dt>{row.label}</dt>
            <dd className="min-w-0 truncate text-right text-muted-foreground">{row.value}</dd>
          </div>
        ))}
      </dl>
    </LabeledSection>
  )
}

function EmailButtons({ events }: { events: ContactSupportEvents }) {
  const { contactSupport: strings } = useMessages()
  return (
    <div className="flex flex-col gap-2 sm:flex-row">
      <Button
        className="flex-1"
        onClick={() => {
          events.handleSendEmailClick()
        }}
      >
        <Mail aria-hidden />
        {strings.openEmail}
      </Button>
      <Button
        variant="outline"
        className="flex-1"
        onClick={() => {
          events.handleCopyEmailClick()
        }}
      >
        <Copy aria-hidden />
        {strings.copyEmail}
      </Button>
    </div>
  )
}

/** The two ways to write, side by side, or one above the other where a large text doesn't fit. */
function ChannelButtons({ events }: { events: ContactSupportEvents }) {
  const { contactSupport: strings } = useMessages()
  return (
    <div className="flex flex-wrap gap-2">
      <Button
        className="grow basis-32"
        onClick={(event) => {
          // The second click of a double click, which would open the conversation in another tab.
          if (event.detail > 1) return
          events.handleWhatsAppClick()
        }}
      >
        <WhatsAppIcon />
        {strings.whatsApp}
      </Button>
      <Button
        className="grow basis-32"
        onClick={() => {
          events.handleSendEmailClick()
        }}
      >
        <Mail aria-hidden />
        {strings.email}
      </Button>
    </div>
  )
}

interface Props {
  state: ContactSupport | null
  events: ContactSupportEvents
  /** Whether the address was just copied, which the sheet says in a status line. */
  isEmailCopied: boolean
}

/**
 * The contact support sheet: the support address, what the message will include, and the buttons to write it or copy
 * the address. The ViewModel builds the message; the screen opens and copies what it hands over.
 */
export function ContactSupportContent({ state, events, isEmailCopied }: Props) {
  const { contactSupport: strings } = useMessages()
  const once = useOnce()
  const hasWhatsApp = state?.hasWhatsApp ?? false
  const LeadIcon = hasWhatsApp ? MessageCircle : Mail
  return (
    <SheetDialog
      title={strings.title}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <p className="flex gap-3 text-sm text-muted-foreground">
        <LeadIcon aria-hidden className="size-5 shrink-0 text-primary" />
        {hasWhatsApp ? strings.channelsDescription : strings.description}
      </p>
      {state ? (
        <>
          <LabeledSection label={hasWhatsApp ? strings.addressLabel : strings.emailTo}>
            <p className="flex items-center justify-between gap-2 rounded-xl border bg-card px-4 py-2 text-sm text-card-foreground">
              <span className="font-medium break-all">{state.supportEmail}</span>
              <Button
                variant="ghost"
                size="icon"
                aria-label={strings.copyEmail}
                onClick={() => {
                  events.handleCopyEmailClick()
                }}
              >
                <Copy aria-hidden />
              </Button>
            </p>
          </LabeledSection>
          <Diagnostics state={state} />
          {state.hasWhatsApp ? <ChannelButtons events={events} /> : <EmailButtons events={events} />}
        </>
      ) : (
        <LoadingState />
      )}
      <p role="status" className="min-h-5 text-center text-sm font-medium text-primary">
        {isEmailCopied ? strings.emailCopied : ''}
      </p>
    </SheetDialog>
  )
}

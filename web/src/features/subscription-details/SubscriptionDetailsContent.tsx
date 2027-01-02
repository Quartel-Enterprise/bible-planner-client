import { Award, Check, CircleAlert, CircleX, Clock, ExternalLink, Info, LoaderCircle, WifiOff, X } from 'lucide-react'
import type { ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { AccountAlertDialog } from '@/components/account/AccountAlertDialog'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { SubscriptionDetailsMessages } from '@/i18n/messages'
import { formatLocalDateTime } from '@/lib/format'
import { keyedLookup } from '@/lib/keyed'
import { useOnce } from '@/lib/useOnce'
import type { FailedPayment, SubscriptionDetailsEvents, SubscriptionDetailsState } from './model'

const dateFormat: Intl.DateTimeFormatOptions = { dateStyle: 'medium' }

interface SectionProps {
  state: SubscriptionDetailsState
  strings: SubscriptionDetailsMessages
  events: SubscriptionDetailsEvents
}

function isManagedHere(state: SubscriptionDetailsState): boolean {
  return state.management === 'in_app' || state.management === 'portal'
}

function isCanceled(state: SubscriptionDetailsState): boolean {
  // Why: a failed payment says more than the renewal turned off, which a store may do because of it.
  return !state.willRenew && state.management !== 'granted' && !state.failedPayment
}

function useDate(isoDateTime: string | null | undefined): string {
  return formatLocalDateTime(isoDateTime, useLocale(), dateFormat) ?? ''
}

function planName(strings: SubscriptionDetailsMessages, plan: string | null | undefined): string {
  return plan === 'annual' ? strings.annualPlan : strings.monthlyPlan
}

function StatusCard({ state, strings }: Omit<SectionProps, 'events'>) {
  const isGranted = state.management === 'granted'
  const expiration = useDate(state.expirationDate)
  const purchase = useDate(state.purchaseDate)
  const pendingDate = useDate(state.pendingEffectiveDate)
  const store = keyedLookup(strings.stores, state.store, null)
  const expirationLabel = isGranted ? strings.validUntil : isCanceled(state) || state.failedPayment ? strings.proUntil : strings.renews
  const rows: [string, string][] = []
  if (state.isEndless) rows.push([strings.validity, strings.noEndDate])
  if (expiration) rows.push([expirationLabel, expiration])
  if (state.pendingTargetPlan) {
    rows.push([strings.pendingRowLabel(pendingDate), planName(strings, state.pendingTargetPlan)])
  }
  if (purchase) rows.push([isGranted ? strings.since : strings.purchaseDate, purchase])
  if (store) rows.push([strings.origin, store])
  return (
    <section aria-label={strings.title} className="rounded-xl border">
      <div className="flex items-center gap-3 p-5">
        <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground">
          <Award aria-hidden className="size-5" />
        </span>
        <div className="flex min-w-0 flex-1 flex-col">
          <span className="text-lg leading-7 font-semibold">
            {isGranted ? strings.grantedTitle : keyedLookup(strings.plans, state.planType, strings.plans.unknown)}
          </span>
          {isGranted && <span className="text-sm leading-5 text-muted-foreground">{strings.grantedPrice}</span>}
        </div>
        <span
          className={
            isCanceled(state) || state.failedPayment
              ? 'rounded-md border px-2 py-0.5 text-xs font-medium text-destructive'
              : 'rounded-md bg-muted px-2 py-0.5 text-xs font-medium'
          }
        >
          {state.failedPayment ? strings.paymentFailed : isCanceled(state) ? strings.canceled : strings.active}
        </span>
      </div>
      {rows.length > 0 && (
        <dl className="divide-y border-t">
          {rows.map(([label, value]) => (
            <div key={label} className="flex min-h-11 items-center justify-between gap-4 px-5 py-2.5 text-sm leading-5">
              <dt className="text-muted-foreground">{label}</dt>
              <dd className="text-right font-medium">{value}</dd>
            </div>
          ))}
        </dl>
      )}
    </section>
  )
}

function Notice({ icon, children, action }: { icon: ReactNode; children: ReactNode; action?: ReactNode }) {
  return (
    <div role="status" className="flex items-start gap-3 rounded-xl border px-4 py-3.5 text-sm leading-5">
      <span className="mt-0.5 shrink-0">{icon}</span>
      <div className="flex min-w-0 flex-1 flex-col items-start gap-1.5">
        <span>{children}</span>
        {action}
      </div>
    </div>
  )
}

/** A button that leaves for a store's page or the portal, which opens in a new tab. */
function PageButton({ label, disabled, onClick }: { label: string; disabled?: boolean; onClick: () => void }) {
  const { opensInNewTab } = useMessages()
  return (
    <Button type="button" disabled={disabled} onClick={onClick}>
      {label}
      <span className="sr-only"> {opensInNewTab}</span>
      <ExternalLink aria-hidden />
    </Button>
  )
}

function PaymentFailedNotice({
  state,
  failedPayment,
  events,
}: Omit<SectionProps, 'strings'> & { failedPayment: FailedPayment }) {
  const { paymentFailed: strings } = useMessages()
  const endDate = useDate(failedPayment.proEndDate)
  const text = state.status === 'free' ? strings.ended : endDate ? strings.until(endDate) : strings.keep
  return (
    <>
      <Notice icon={<CircleAlert aria-hidden className="size-4 text-destructive" />}>{text}</Notice>
      {failedPayment.hasPaymentPage && (
        <PageButton
          label={strings.updatePayment}
          disabled={state.isOffline || state.isBusy}
          onClick={() => {
            events.handleUpdatePayment()
          }}
        />
      )}
    </>
  )
}

/*
 * Why: what the subscriber needs before the plan options: a change waiting for the renewal, a canceled plan that can
 * come back, and, for a subscription the website can't change, where it can be. Google Play's page opens on the web;
 * the App Store's only on an Apple device, so one from there gets no button.
 */
function Notices({ state, strings, events }: SectionProps) {
  const pendingDate = useDate(state.pendingEffectiveDate)
  const expiration = useDate(state.expirationDate)
  const canAct = !state.isOffline && !state.isBusy
  const elsewhere: Record<string, [string, string | null]> = {
    granted: [strings.grantedBanner, null],
    website: [strings.websiteBanner, strings.manageOnWebsite],
    google_play: [strings.googlePlayBanner, strings.openGooglePlay],
    app_store_other_app: [strings.appStoreOtherAppBanner, null],
    app_store_elsewhere: [strings.appStoreElsewhereBanner, null],
  }
  const [elsewhereText, elsewhereButton] = elsewhere[state.management ?? ''] ?? [null, null]
  return (
    <>
      {state.isOffline && isManagedHere(state) && (
        <Notice icon={<WifiOff aria-hidden className="size-4" />}>{strings.offlineBanner}</Notice>
      )}
      {state.failedPayment && <PaymentFailedNotice state={state} failedPayment={state.failedPayment} events={events} />}
      {state.pendingTargetPlan && (
        <Notice
          icon={<Clock aria-hidden className="size-4" />}
          action={
            <button
              type="button"
              disabled={!canAct}
              className="text-sm font-medium underline underline-offset-4 disabled:opacity-50"
              onClick={() => {
                events.handleUndoPlanChange()
              }}
            >
              {strings.undoChange}
            </button>
          }
        >
          {state.pendingTargetPlan === 'annual'
            ? strings.pendingBannerAnnual(pendingDate)
            : strings.pendingBannerMonthly(pendingDate)}
        </Notice>
      )}
      {isCanceled(state) && isManagedHere(state) && (
        <>
          <Notice icon={<Info aria-hidden className="size-4" />}>{strings.canceledBanner(expiration)}</Notice>
          <PageButton
            label={strings.reactivate}
            disabled={!canAct}
            onClick={() => {
              events.handleManageSubscription()
            }}
          />
        </>
      )}
      {elsewhereText && <Notice icon={<Info aria-hidden className="size-4" />}>{elsewhereText}</Notice>}
      {elsewhereButton && state.hasManagePage && (
        <PageButton
          label={elsewhereButton}
          disabled={state.isOffline}
          onClick={() => {
            events.handleManageSubscription()
          }}
        />
      )}
    </>
  )
}

function SwitchCard({ state, strings, events }: SectionProps) {
  const toAnnual = state.switchTargetPlan === 'annual'
  const renewal = useDate(state.expirationDate)
  const notes: Record<string, string> = {
    charged_today_days_added: strings.noteChargedTodayDaysAdded,
    charged_today_rest_refunded: strings.noteChargedTodayRestRefunded,
    switched_now_billed_at_renewal: strings.noteSwitchedNowBilledAtRenewal(renewal),
    at_next_renewal: strings.noteAtNextRenewal(renewal),
    in_portal: strings.notePortal,
  }
  const note = notes[state.switchTiming ?? 'in_portal']
  return (
    <section aria-label={strings.changePlan} className="flex flex-col gap-2">
      <h3 className="text-lg leading-7 font-semibold">{strings.changePlan}</h3>
      <div className="flex flex-col items-start gap-2.5 rounded-xl border p-5">
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-base leading-6 font-semibold">{planName(strings, state.switchTargetPlan)}</span>
          {toAnnual && state.switchSavingsPercent != null && (
            <span className="rounded-md bg-primary px-2 py-0.5 text-xs font-medium text-primary-foreground">
              {strings.savePercent(state.switchSavingsPercent)}
            </span>
          )}
        </div>
        {state.switchPriceText && (
          <span className="text-sm leading-5 text-muted-foreground">
            {toAnnual ? strings.pricePerYear(state.switchPriceText) : strings.pricePerMonth(state.switchPriceText)}
          </span>
        )}
        <Button
          type="button"
          variant={toAnnual ? 'default' : 'outline'}
          disabled={state.isOffline || state.isBusy}
          onClick={() => {
            events.handleSwitchPlan()
          }}
        >
          {state.isBusy ? <LoaderCircle aria-hidden className="animate-spin" /> : null}
          {toAnnual ? strings.switchToAnnual : strings.switchToMonthly}
        </Button>
        {note && <p className="text-xs leading-4 text-muted-foreground">{note}</p>}
      </div>
    </section>
  )
}

function ManageSection({ state, strings, events }: SectionProps) {
  if (!isManagedHere(state)) return null
  const billedBy = keyedLookup(
    { play_store: strings.billedByGooglePlay, app_store: strings.billedByAppStore, web: strings.billedByWebsite },
    state.store,
    null,
  )
  return (
    <section aria-label={strings.manageSection} className="flex flex-col gap-2">
      {state.willRenew && (
        <>
          <h3 className="text-lg leading-7 font-semibold">{strings.manageSection}</h3>
          <button
            type="button"
            disabled={state.isOffline || state.isBusy}
            className="flex h-11 w-full items-center gap-2.5 rounded-xl border px-4 text-left text-sm font-medium text-destructive transition-colors outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:opacity-50"
            onClick={() => {
              events.handleCancelSubscription()
            }}
          >
            <CircleX aria-hidden className="size-4" />
            <span className="flex-1">{strings.cancelSubscription}</span>
          </button>
        </>
      )}
      {billedBy && <p className="text-xs leading-4 text-muted-foreground">{billedBy}</p>}
    </section>
  )
}

function PerkLine({ text, isKept }: { text: string; isKept: boolean }) {
  return (
    <li className="flex items-start gap-2 text-sm leading-5">
      {isKept ? (
        <Check aria-hidden className="mt-0.5 size-4 shrink-0 text-primary" />
      ) : (
        <X aria-hidden className="mt-0.5 size-4 shrink-0 text-destructive" />
      )}
      {text}
    </li>
  )
}

function perks(strings: SubscriptionDetailsMessages, state: SubscriptionDetailsState): string[] {
  const texts: Record<string, string> = {
    day_study: strings.perkDayStudy,
    chat: strings.perkChat,
    listening: strings.perkListening,
    ad_free: strings.perkAdFree,
  }
  return state.perks.flatMap((perk) => texts[perk] ?? [])
}

function Confirmations({ state, strings, events }: SectionProps) {
  const renewal = useDate(state.expirationDate)
  if (state.dialog === 'confirm_plan_switch' && state.switchTargetPlan) {
    const toAnnual = state.switchTargetPlan === 'annual'
    const isPortal = state.switchTiming === 'in_portal'
    const bodies: Record<string, string> = {
      charged_today_days_added: strings.confirmBodyChargedTodayDaysAdded,
      charged_today_rest_refunded: strings.confirmBodyChargedTodayRestRefunded,
      switched_now_billed_at_renewal: strings.confirmBodySwitchedNowBilledAtRenewal(renewal),
      at_next_renewal: strings.confirmBodyAtNextRenewal(renewal),
      in_portal: strings.confirmBodyPortal,
    }
    return (
      <AccountAlertDialog
        title={toAnnual ? strings.confirmSwitchAnnualTitle : strings.confirmSwitchMonthlyTitle}
        description={bodies[state.switchTiming ?? 'in_portal']}
        cancelLabel={strings.notNow}
        confirmLabel={isPortal ? strings.openPortal : strings.confirmChange}
        onCancel={() => {
          events.handleDialogDismiss()
        }}
        onConfirm={() => {
          events.handleConfirmPlanSwitch()
        }}
      >
        <dl className="flex flex-col gap-1 text-sm leading-5">
          <div className="flex gap-2">
            <dt className="text-muted-foreground">{strings.now}</dt>
            <dd className="font-medium">{planName(strings, state.planType)}</dd>
          </div>
          <div className="flex gap-2">
            <dt className="text-muted-foreground">{strings.newPlan}</dt>
            <dd className="font-medium">
              {[planName(strings, state.switchTargetPlan), state.switchPriceText].filter(Boolean).join(' · ')}
            </dd>
          </div>
        </dl>
      </AccountAlertDialog>
    )
  }
  if (state.dialog === 'confirm_cancel') {
    const isPortal = state.management === 'portal'
    const isPlay = state.store === 'play_store'
    return (
      <AccountAlertDialog
        title={strings.cancelTitle}
        description={strings.cancelBody(renewal)}
        cancelLabel={isPortal ? strings.cancelInPortal : isPlay ? strings.cancelOnGooglePlay : strings.cancelOnAppStore}
        confirmLabel={strings.keepPro}
        onCancel={() => {
          events.handleConfirmCancel()
        }}
        onConfirm={() => {
          events.handleKeepPro()
        }}
        onDismiss={() => {
          events.handleDialogDismiss()
        }}
      >
        <ul className="flex flex-col gap-2">
          {perks(strings, state).map((perk) => (
            <PerkLine key={perk} text={perk} isKept={false} />
          ))}
          <PerkLine text={strings.cancelKept} isKept />
        </ul>
        <p className="text-xs leading-4 text-muted-foreground">
          {isPortal ? strings.cancelNotePortal : isPlay ? strings.cancelNoteGooglePlay : strings.cancelNoteAppStore}
        </p>
      </AccountAlertDialog>
    )
  }
  return null
}

function FreeCard({ state, strings, events }: SectionProps) {
  return (
    <section aria-label={strings.freeTitle} className="flex flex-col items-start gap-2.5 rounded-xl border p-6">
      <span className="text-xs leading-4 font-medium text-muted-foreground">{strings.freeKicker}</span>
      <h3 className="text-2xl leading-8 font-semibold">{strings.freeTitle}</h3>
      <p className="text-sm leading-5 text-muted-foreground">{strings.freeSubtitle}</p>
      <ul className="flex flex-col gap-2">
        {perks(strings, state).map((perk) => (
          <PerkLine key={perk} text={perk} isKept />
        ))}
      </ul>
      <Button
        type="button"
        onClick={() => {
          events.handleSeePro()
        }}
      >
        {strings.seePro}
      </Button>
    </section>
  )
}

function DetailsBody({
  state,
  events,
}: {
  state: SubscriptionDetailsState | null
  events: SubscriptionDetailsEvents
}) {
  const { subscriptionDetails: strings } = useMessages()
  if (state?.status === 'free') {
    return (
      <div className="flex flex-col gap-4">
        {state.failedPayment && (
          <PaymentFailedNotice state={state} failedPayment={state.failedPayment} events={events} />
        )}
        <FreeCard state={state} strings={strings} events={events} />
      </div>
    )
  }
  if (state?.status !== 'loaded') return <LoadingState />
  return (
    <div className="flex flex-col gap-4">
      <StatusCard state={state} strings={strings} />
      <Notices state={state} strings={strings} events={events} />
      {state.switchTargetPlan && <SwitchCard state={state} strings={strings} events={events} />}
      <ManageSection state={state} strings={strings} events={events} />
      <Confirmations state={state} strings={strings} events={events} />
    </div>
  )
}

/**
 * The Pro subscription's page: its plan and dates, a switch to the other plan and canceling, which for the website's
 * own subscription open RevenueCat's customer portal in a new tab, and for one bought in an app where it can be
 * managed. Every choice goes through the ViewModel, which tracks it. The X, Escape and a click outside send the
 * ViewModel its dismissal, which it tracks before popping the route.
 */
export function SubscriptionDetailsContent({
  state,
  events,
}: {
  state: SubscriptionDetailsState | null
  events: SubscriptionDetailsEvents
}) {
  const { subscriptionDetails: strings } = useMessages()
  // Why: the ViewModel already leaves once; this keeps the X and the dialog's dismiss from sending two events anyway.
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.title}
      icon={<Award aria-hidden className="size-[22px] shrink-0 text-primary" />}
      className="sm:max-w-md"
      onDismiss={() => {
        once(() => {
          events.handleClose()
        })
      }}
    >
      <DetailsBody state={state} events={events} />
    </SheetDialog>
  )
}

import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import type {
  SubscriptionDetailsEvents,
  SubscriptionDetailsState,
} from './model'
import { SubscriptionDetailsContent } from './SubscriptionDetailsContent'

function fakeEvents() {
  return {
    handleManageSubscription: vi.fn<() => void>(),
    handleUpdatePayment: vi.fn<() => void>(),
    handleSwitchPlan: vi.fn<() => void>(),
    handleConfirmPlanSwitch: vi.fn<() => void>(),
    handleUndoPlanChange: vi.fn<() => void>(),
    handleCancelSubscription: vi.fn<() => void>(),
    handleConfirmCancel: vi.fn<() => void>(),
    handleKeepPro: vi.fn<() => void>(),
    handleDialogDismiss: vi.fn<() => void>(),
    handleSeePro: vi.fn<() => void>(),
    handleClose: vi.fn<() => void>(),
  } satisfies SubscriptionDetailsEvents
}

function aState(
  overrides: Partial<SubscriptionDetailsState> = {},
): SubscriptionDetailsState {
  return {
    status: 'loaded',
    planType: 'monthly',
    purchaseDate: '2026-07-15T23:55',
    expirationDate: '2027-01-15T23:55',
    isEndless: false,
    willRenew: true,
    store: 'web',
    management: 'portal',
    hasManagePage: true,
    switchTargetPlan: 'annual',
    switchPriceText: 'R$ 119,90',
    switchSavingsPercent: 41,
    switchTiming: 'in_portal',
    pendingTargetPlan: null,
    pendingEffectiveDate: null,
    failedPayment: null,
    isOffline: false,
    isBusy: false,
    dialog: null,
    perks: ['day_study', 'chat', 'listening'],
    ...overrides,
  }
}

describe('SubscriptionDetailsContent', () => {
  it('shows the plan, its dates and where it was bought', () => {
    render(
      <SubscriptionDetailsContent state={aState()} events={fakeEvents()} />,
    )

    const dialog = screen.getByRole('dialog', { name: 'Subscription' })
    expect(dialog.textContent).toContain('Pro / Monthly Plan')
    expect(dialog.textContent).toContain('Jan 15, 2027')
    expect(dialog.textContent).toContain('Renews')
    expect(dialog.textContent).toContain('Website')
    expect(dialog.textContent).toContain('Billed by the website.')
  })

  it('offers the annual plan with its price and saving, and asks to switch', () => {
    const events = fakeEvents()
    render(<SubscriptionDetailsContent state={aState()} events={events} />)

    expect(screen.getByText('R$ 119,90 per year')).toBeTruthy()
    expect(screen.getByText('SAVE 41%')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Switch to annual' }))

    expect(events.handleSwitchPlan).toHaveBeenCalledOnce()
  })

  it('confirms a switch in the portal', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({ dialog: 'confirm_plan_switch' })}
        events={events}
      />,
    )

    const confirmation = screen.getByRole('alertdialog', {
      name: 'Switch to the annual plan?',
    })
    expect(confirmation.textContent).toContain(
      'The change is made in the subscriber portal, in a new tab.',
    )
    fireEvent.click(screen.getByRole('button', { name: 'Open portal' }))

    expect(events.handleConfirmPlanSwitch).toHaveBeenCalledOnce()
  })

  it('asks before canceling, with Keep Pro and the portal', () => {
    const events = fakeEvents()
    const { rerender } = render(
      <SubscriptionDetailsContent state={aState()} events={events} />,
    )
    fireEvent.click(
      screen.getByRole('button', { name: 'Cancel subscription' }),
    )
    expect(events.handleCancelSubscription).toHaveBeenCalledOnce()

    rerender(
      <SubscriptionDetailsContent
        state={aState({ dialog: 'confirm_cancel' })}
        events={events}
      />,
    )
    const confirmation = screen.getByRole('alertdialog', {
      name: 'Cancel your subscription?',
    })
    expect(confirmation.textContent).toContain(
      'You stay Pro until Jan 15, 2027. After that, you lose:',
    )
    expect(confirmation.textContent).toContain(
      'Your notes, highlights and progress stay saved.',
    )
    fireEvent.click(
      screen.getByRole('button', { name: 'Cancel in the portal' }),
    )

    expect(events.handleConfirmCancel).toHaveBeenCalledOnce()
  })

  it('turns off switching and canceling while offline, saying why', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({ isOffline: true })}
        events={fakeEvents()}
      />,
    )

    expect(
      screen.getByText(
        'No connection. Changing plans and canceling need the internet.',
      ),
    ).toBeTruthy()
    expect(
      screen.getByRole<HTMLButtonElement>('button', {
        name: 'Switch to annual',
      }).disabled,
    ).toBe(true)
    expect(
      screen.getByRole<HTMLButtonElement>('button', {
        name: 'Cancel subscription',
      }).disabled,
    ).toBe(true)
  })

  it('shows a canceled plan with its last day and a way to reactivate it', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({ willRenew: false, switchTargetPlan: null })}
        events={events}
      />,
    )

    expect(
      screen.getByText(
        "Your subscription won't renew. You stay Pro until Jan 15, 2027.",
      ),
    ).toBeTruthy()
    expect(
      screen.queryByRole('button', { name: 'Cancel subscription' }),
    ).toBeNull()
    fireEvent.click(
      screen.getByRole('button', { name: /^Reactivate subscription/ }),
    )

    expect(events.handleManageSubscription).toHaveBeenCalledOnce()
  })

  it('warns that the payment failed, until when Pro stays and where to update it', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({
          switchTargetPlan: null,
          failedPayment: { proEndDate: '2027-01-15T23:55', hasPaymentPage: true },
        })}
        events={events}
      />,
    )

    const dialog = screen.getByRole('dialog')
    expect(dialog.textContent).toContain('Payment failed')
    expect(dialog.textContent).toContain('Pro untilJan 15, 2027')
    expect(dialog.textContent).not.toContain('Renews')
    expect(screen.getByText(/Update your payment by Jan 15, 2027 to keep Pro\./)).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /^Update payment/ }))

    expect(events.handleUpdatePayment).toHaveBeenCalledOnce()
  })

  it('tells a failed payment from a canceled plan when the store turned the renewal off', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({
          willRenew: false,
          switchTargetPlan: null,
          failedPayment: { proEndDate: null, hasPaymentPage: false },
        })}
        events={fakeEvents()}
      />,
    )

    expect(screen.queryByText('Canceled')).toBeNull()
    expect(screen.queryByRole('button', { name: /Reactivate/ })).toBeNull()
    expect(screen.queryByRole('button', { name: /Update payment/ })).toBeNull()
  })

  it('turns off updating the payment while offline', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({ isOffline: true, failedPayment: { proEndDate: null, hasPaymentPage: true } })}
        events={fakeEvents()}
      />,
    )

    expect(screen.getByRole<HTMLButtonElement>('button', { name: /^Update payment/ }).disabled).toBe(true)
  })

  it('says that a failed payment ended Pro, over the invitation to subscribe', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({ status: 'free', failedPayment: { proEndDate: '2027-01-15T23:55', hasPaymentPage: true } })}
        events={events}
      />,
    )

    expect(screen.getByText(/Pro ended because the renewal/)).toBeTruthy()
    expect(screen.getByRole('button', { name: 'See Pro' })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /^Update payment/ }))

    expect(events.handleUpdatePayment).toHaveBeenCalledOnce()
  })

  it('opens Google Play for a subscription bought there, and offers no switch', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({
          store: 'play_store',
          management: 'google_play',
          switchTargetPlan: null,
        })}
        events={events}
      />,
    )

    expect(screen.queryByRole('button', { name: /Switch to/ })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: /^Open Google Play/ }))

    expect(events.handleManageSubscription).toHaveBeenCalledOnce()
  })

  it('names Apple devices for an App Store subscription, with nothing to open', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({
          store: 'app_store',
          management: 'app_store_elsewhere',
          hasManagePage: false,
          switchTargetPlan: null,
        })}
        events={fakeEvents()}
      />,
    )

    expect(
      screen.getByText(
        'You subscribed on the App Store. To change plans or cancel, use an Apple device with the same account.',
      ),
    ).toBeTruthy()
    expect(screen.queryByRole('button', { name: /Open|Manage/ })).toBeNull()
  })

  it('explains a granted access, with nothing to change or cancel', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({
          store: null,
          management: 'granted',
          switchTargetPlan: null,
          expirationDate: null,
          isEndless: true,
        })}
        events={fakeEvents()}
      />,
    )

    const dialog = screen.getByRole('dialog')
    expect(dialog.textContent).toContain('Pro · Granted access')
    expect(dialog.textContent).toContain('ValidityNo end date')
    expect(dialog.textContent).not.toContain('Valid until')
    expect(
      screen.queryByRole('button', { name: 'Cancel subscription' }),
    ).toBeNull()
  })

  it('shows a scheduled change, which can be undone', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({
          pendingTargetPlan: 'annual',
          pendingEffectiveDate: '2027-01-15T23:55',
          switchTargetPlan: null,
        })}
        events={events}
      />,
    )

    expect(
      screen.getByText(
        'Plan change scheduled: on Jan 15, 2027 you move to the annual plan. Until then, nothing changes.',
      ),
    ).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Undo change' }))

    expect(events.handleUndoPlanChange).toHaveBeenCalledOnce()
  })

  it('invites to the Pro when there is no subscription', () => {
    const events = fakeEvents()
    render(
      <SubscriptionDetailsContent
        state={aState({ status: 'free' })}
        events={events}
      />,
    )

    fireEvent.click(screen.getByRole('button', { name: 'See Pro' }))

    expect(events.handleSeePro).toHaveBeenCalledOnce()
  })

  it('lists only what Pro gives here, to gain it and to lose it', () => {
    const listed = () =>
      screen.getAllByRole('listitem').map((item) => item.textContent)
    const { rerender } = render(
      <SubscriptionDetailsContent
        state={aState({ status: 'free' })}
        events={fakeEvents()}
      />,
    )
    const perks = listed()

    expect(perks).toHaveLength(3)
    expect(perks).not.toContain('No ads')
    rerender(
      <SubscriptionDetailsContent
        state={aState({ dialog: 'confirm_cancel' })}
        events={fakeEvents()}
      />,
    )
    expect(listed().slice(0, -1)).toEqual(perks)
  })

  it('lists no ads where the app has them', () => {
    render(
      <SubscriptionDetailsContent
        state={aState({ status: 'free', perks: ['ad_free'] })}
        events={fakeEvents()}
      />,
    )

    expect(screen.getByRole('listitem').textContent).toBe('No ads')
  })

  it('closes once, from Close or Escape', () => {
    const events = fakeEvents()
    render(<SubscriptionDetailsContent state={null} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleClose).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale='pt-BR'>
        <SubscriptionDetailsContent state={aState()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(
      screen.getByRole('dialog', { name: 'Assinatura' }).textContent,
    ).toContain('Pro / Plano mensal')
    expect(
      screen.getByRole('button', { name: 'Mudar para o anual' }),
    ).toBeTruthy()
  })
})

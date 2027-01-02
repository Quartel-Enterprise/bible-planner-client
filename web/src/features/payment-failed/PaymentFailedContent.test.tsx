import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { PaymentFailedContent, type PaymentFailedEvents, type PaymentFailedNotice } from './PaymentFailedContent'

function fakeEvents() {
  return {
    handleUpdatePayment: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies PaymentFailedEvents
}

function aNotice(overrides: Partial<PaymentFailedNotice> = {}): PaymentFailedNotice {
  return { isProEnded: false, proEndDate: '2027-01-15', hasPaymentPage: true, ...overrides }
}

describe('PaymentFailedContent', () => {
  it('says until when Pro stays, and updates the payment', () => {
    const events = fakeEvents()
    render(<PaymentFailedContent notice={aNotice()} events={events} />)

    expect(screen.getByRole('alertdialog', { name: "Your payment didn't go through" }).textContent).toContain(
      'Update your payment by Jan 15, 2027 to keep Pro.',
    )
    fireEvent.click(screen.getByRole('button', { name: 'Update payment' }))

    expect(events.handleUpdatePayment).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('names no date when the store gave none', () => {
    render(<PaymentFailedContent notice={aNotice({ proEndDate: null })} events={fakeEvents()} />)

    expect(screen.getByRole('alertdialog').textContent).toContain('Update your payment to keep Pro.')
  })

  it('says that Pro ended once it did', () => {
    render(<PaymentFailedContent notice={aNotice({ isProEnded: true })} events={fakeEvents()} />)

    const dialog = screen.getByRole('alertdialog')
    expect(dialog.textContent).toContain('Pro ended because the renewal')
    expect(dialog.textContent).not.toContain('Jan 15, 2027')
  })

  it('leads to the subscription when there is no page to change the payment in', () => {
    const events = fakeEvents()
    render(<PaymentFailedContent notice={aNotice({ hasPaymentPage: false })} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'See subscription' }))

    expect(events.handleUpdatePayment).toHaveBeenCalledOnce()
  })

  it('dismisses once, from Not now or Escape', () => {
    const events = fakeEvents()
    render(<PaymentFailedContent notice={aNotice()} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Not now' }))
    fireEvent.keyDown(screen.getByRole('alertdialog'), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <PaymentFailedContent notice={aNotice()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('alertdialog', { name: 'Seu pagamento não foi aprovado' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Atualizar pagamento' })).toBeTruthy()
  })
})

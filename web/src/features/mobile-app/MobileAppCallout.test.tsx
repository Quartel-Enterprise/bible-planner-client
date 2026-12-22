import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { MobileAppCallout } from './MobileAppCallout'

describe('MobileAppCallout', () => {
  it('opens the dialog from the callout itself', () => {
    const onClick = vi.fn<() => void>()
    const onDismiss = vi.fn<() => void>()
    render(<MobileAppCallout onClick={onClick} onDismiss={onDismiss} />)

    fireEvent.click(screen.getByRole('button', { name: /Take it on your phone/ }))

    expect(onClick).toHaveBeenCalledTimes(1)
    expect(onDismiss).not.toHaveBeenCalled()
  })

  it('dismisses from its X without opening the dialog', () => {
    const onClick = vi.fn<() => void>()
    const onDismiss = vi.fn<() => void>()
    render(<MobileAppCallout onClick={onClick} onDismiss={onDismiss} />)

    fireEvent.click(screen.getByRole('button', { name: 'Dismiss' }))

    expect(onDismiss).toHaveBeenCalledTimes(1)
    expect(onClick).not.toHaveBeenCalled()
  })
})

import { render } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { SkeletonText } from './SkeletonText'

function renderBar(className?: string): HTMLElement {
  const { container } = render(<SkeletonText className={className} />)
  const bar = container.firstElementChild
  if (!(bar instanceof HTMLElement)) throw new Error('The skeleton drew nothing')
  return bar
}

describe('SkeletonText', () => {
  it('pulses, and stays still when the reader asked for less motion', () => {
    const bar = renderBar()

    expect(bar.classList.contains('animate-pulse')).toBe(true)
    expect(bar.classList.contains('motion-reduce:animate-none')).toBe(true)
  })

  it('is a line of text hidden from screen readers, valid inside a button or a label', () => {
    const bar = renderBar()

    expect(bar.tagName).toBe('SPAN')
    expect(bar.getAttribute('aria-hidden')).toBe('true')
    expect([...bar.classList]).toEqual(expect.arrayContaining(['block', 'h-3.5', 'rounded']))
    expect(bar.classList.contains('rounded-lg')).toBe(false)
  })

  it('takes the size and the corners its caller gives', () => {
    const bar = renderBar('size-14 shrink-0 rounded-full')

    expect([...bar.classList]).toEqual(expect.arrayContaining(['size-14', 'shrink-0', 'rounded-full']))
    expect(bar.classList.contains('h-3.5')).toBe(false)
    expect(bar.classList.contains('rounded')).toBe(false)
  })
})

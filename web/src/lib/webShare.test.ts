import { afterEach, describe, expect, it, vi } from 'vitest'

import { canShareData, isShareDismissal, webShare } from './webShare'

describe('webShare', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('treats a closed sheet and a click while it is open as dismissals, and nothing else', () => {
    expect(isShareDismissal(new DOMException('closed', 'AbortError'))).toBe(true)
    expect(isShareDismissal(new DOMException('busy', 'InvalidStateError'))).toBe(true)
    expect(isShareDismissal(new DOMException('no', 'NotAllowedError'))).toBe(false)
    expect(isShareDismissal(new Error('boom'))).toBe(false)
  })

  it('says how the share ended', async () => {
    const share = vi
      .fn<(data: ShareData) => Promise<void>>()
      .mockResolvedValueOnce()
      .mockRejectedValueOnce(new DOMException('closed', 'AbortError'))
      .mockRejectedValueOnce(new DOMException('no', 'NotAllowedError'))
    vi.stubGlobal('navigator', { share })
    vi.spyOn(console, 'error').mockImplementation(() => undefined)

    const outcomes = [
      await webShare({ url: 'https://example.com' }, 'a link'),
      await webShare({ url: 'https://example.com' }, 'a link'),
      await webShare({ url: 'https://example.com' }, 'a link'),
    ]

    expect(outcomes).toEqual(['shared', 'cancelled', 'failed'])
  })

  it('asks canShare where the browser has it, and takes the data where it has only share', () => {
    const canShare = vi.fn<(data: ShareData) => boolean>().mockReturnValue(false)
    vi.stubGlobal('navigator', { share: () => Promise.resolve(), canShare })
    expect(canShareData({ text: 'x' })).toBe(false)

    vi.stubGlobal('navigator', { share: () => Promise.resolve() })
    expect(canShareData({ text: 'x' })).toBe(true)

    vi.stubGlobal('navigator', {})
    expect(canShareData({ text: 'x' })).toBe(false)
  })
})

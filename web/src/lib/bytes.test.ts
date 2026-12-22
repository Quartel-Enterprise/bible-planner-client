import { describe, expect, it } from 'vitest'

import { pngDataUrl } from './bytes'

describe('pngDataUrl', () => {
  it('encodes the image as a PNG data URL', () => {
    expect(pngDataUrl(new Uint8Array([137, 80, 78, 71]))).toBe('data:image/png;base64,iVBORw==')
  })
})

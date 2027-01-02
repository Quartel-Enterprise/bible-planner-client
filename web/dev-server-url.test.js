import { describe, expect, it } from 'vitest'

import { devServerFileUrl } from './dev-server-url.mjs'

describe('devServerFileUrl', () => {
  it('turns a Windows path into a URL, keeping the query', () => {
    const file = 'C:\\dev\\app\\web-worker\\worker.js?worker_file&type=module'

    expect(devServerFileUrl(file)).toBe('/@fs/C:/dev/app/web-worker/worker.js?worker_file&type=module')
  })

  it('does not double the leading slash of a macOS or Linux path', () => {
    expect(devServerFileUrl('/home/dev/app/web-worker/worker.js')).toBe('/@fs/home/dev/app/web-worker/worker.js')
  })
})

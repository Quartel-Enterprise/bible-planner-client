import { act, cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ConnectionActionsContext, type ConnectionActions } from './connectionActions'
import { ConnectionFailure } from './ConnectionFailure'

vi.mock('@/components/cover/loadLottie', () => ({ loadLottie: () => new Promise(() => undefined) }))

afterEach(cleanup)

function renderFailure(props: Partial<Parameters<typeof ConnectionFailure>[0]> = {}) {
  let tellFixed: () => void = () => undefined
  const cancel = vi.fn<() => void>()
  const actions = {
    openTrouble: vi.fn<(cause: string) => void>(),
    observeFixed: vi.fn((_cause: string, _isCostly: boolean, onFixed: () => void) => {
      tellFixed = onFixed
      return { cancel }
    }),
    readAnimation: () => '{}',
    addShownFailure: () => () => undefined,
  } satisfies ConnectionActions
  const onRetry = vi.fn<() => void>()
  const view = render(
    <ConnectionActionsContext value={actions}>
      <ConnectionFailure cause="server" subject="episodes" onRetry={onRetry} {...props} />
    </ConnectionActionsContext>,
  )
  return { actions, cancel, onRetry, unmount: view.unmount, fix: () => { act(() => { tellFixed() }) } }
}

describe('ConnectionFailure', () => {
  it('tries again by itself once the connection works, until it leaves the page', () => {
    const { cancel, fix, onRetry, unmount } = renderFailure()

    expect(screen.getByText('The app tries again by itself.')).toBeTruthy()
    fix()
    expect(onRetry).toHaveBeenCalledOnce()
    unmount()
    expect(cancel).toHaveBeenCalledOnce()
  })

  it('treats a study as a costly retry', () => {
    const { actions } = renderFailure({ subject: 'study' })

    expect(actions.observeFixed).toHaveBeenCalledWith('server', true, expect.any(Function))
  })

  it('leaves a download nobody asked for alone', () => {
    const { actions } = renderFailure({ subject: 'chapter', retriesByItself: false })

    expect(actions.observeFixed).not.toHaveBeenCalled()
    expect(screen.queryByText('The app tries again by itself.')).toBeNull()
  })
})

import { act, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { pass } from '@/test/pass'
import { CoverDrawing } from './CoverDrawing'
import { loadLottie } from './loadLottie'

vi.mock('./loadLottie', () => ({ loadLottie: vi.fn() }))

/** An invented file with the three segments, whose copies are told apart by their names. */
const file = (nm: string) =>
  JSON.stringify({
    nm,
    ip: 0,
    op: 600,
    layers: [],
    markers: [
      { cm: 'loop', tm: 0, dr: 240 },
      { cm: 'finale', tm: 240, dr: 120 },
      { cm: 'finished', tm: 360, dr: 240 },
    ],
  })
const cover = { coloredJson: file('colored'), greyJson: file('grey') }

/** Stands in for the player: the copies it was asked to draw, each with the frame it shows. */
const copies = new Map<string, { frame: number; draws: number; container: HTMLElement; isDestroyed: boolean }>()
const frameOf = (name: string) => copies.get(name)?.frame

function stubMotion(isReduced: boolean) {
  vi.spyOn(window, 'matchMedia').mockImplementation(
    (query) => ({ matches: isReduced, media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }) as never,
  )
}

describe('CoverDrawing', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    copies.clear()
    vi.mocked(loadLottie).mockResolvedValue({
      loadAnimation: ({ animationData, container }: { animationData: { nm: string }; container: HTMLElement }) => {
        const copy = { frame: -1, draws: 0, container, isDestroyed: false }
        copies.set(animationData.nm, copy)
        return {
          goToAndStop: (frame: number) => {
            copy.frame = frame
            copy.draws += 1
          },
          destroy: () => {
            copy.isDestroyed = true
          },
        }
      },
    } as never)
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
  })

  it('cuts the colored copy at the share read, over the grey one at the same frame', async () => {
    render(<CoverDrawing cover={cover} share={0.25} canMove />)
    await pass(1000)

    expect(copies.get('colored')?.container.style.clipPath).toBe('inset(75% 0px 0px)')
    expect(frameOf('colored')).toBeGreaterThan(20)
    expect(frameOf('grey')).toBe(frameOf('colored'))
  })

  it('draws a book not started in grey alone, and still', async () => {
    render(<CoverDrawing cover={cover} share={0} canMove />)
    await pass(1000)

    expect(copies.has('colored')).toBe(false)
    expect(frameOf('grey')).toBe(0)
  })

  it('draws a finished book in color alone', async () => {
    render(<CoverDrawing cover={cover} share={1} canMove />)
    await pass(100)

    expect([...copies.keys()]).toEqual(['colored'])
  })

  it('draws a cover without a grey copy in full color, whatever the share', async () => {
    render(<CoverDrawing cover={{ ...cover, greyJson: null }} share={0} canMove />)
    await pass(1000)

    expect(copies.get('colored')?.container.style.clipPath).toBe('')
    expect(frameOf('colored')).toBeGreaterThan(20)
  })

  it('raises the color when more is read', async () => {
    const { rerender } = render(<CoverDrawing cover={cover} share={0} canMove />)
    await pass(100)
    rerender(<CoverDrawing cover={cover} share={0.5} canMove />)
    await pass(500)
    const halfway = copies.get('colored')?.container.style.clipPath
    await pass(1000)

    expect(halfway).toMatch(/^inset\([78]\d/)
    expect(copies.get('colored')?.container.style.clipPath).toBe('inset(50% 0px 0px)')
  })

  it('rises from the share it is first drawn with', async () => {
    render(<CoverDrawing cover={cover} share={1} initialShare={0.5} canMove />)
    await pass(500)
    const halfway = copies.get('colored')?.container.style.clipPath
    await pass(1000)

    expect(halfway).toMatch(/^inset\(2\d/)
    expect(copies.get('colored')?.container.style.clipPath).toBe('')
  })

  it.each([
    ['its animations are off', false, false],
    ['the system asks for less motion', true, true],
  ])('is a still picture when %s, at the new share at once', async (_, canMove, isReduced) => {
    stubMotion(isReduced)
    const { rerender } = render(<CoverDrawing cover={cover} share={0.2} canMove={canMove} />)
    await pass(1000)
    rerender(<CoverDrawing cover={cover} share={0.5} canMove={canMove} />)
    await pass(0)

    expect(frameOf('colored')).toBe(0)
    expect(copies.get('colored')?.container.style.clipPath).toBe('inset(50% 0px 0px)')
  })

  it('shows the picture after the finale, still, once it was seen', async () => {
    render(<CoverDrawing cover={cover} share={1} segment="finished" canMove={false} />)
    await pass(1000)

    expect(frameOf('colored')).toBe(360)
  })

  it('says once that the finale ended, and goes on into the finished segment', async () => {
    const onFinaleEnd = vi.fn()
    render(<CoverDrawing cover={cover} share={1} segment="finale" canMove onFinaleEnd={onFinaleEnd} />)
    await pass(5000)
    expect(onFinaleEnd).not.toHaveBeenCalled()
    await pass(10_000)

    expect(onFinaleEnd).toHaveBeenCalledOnce()
    expect(frameOf('colored')).toBeGreaterThanOrEqual(360)
  })

  it('counts the finale as played at once where nothing moves', async () => {
    const onFinaleEnd = vi.fn()
    render(<CoverDrawing cover={cover} share={1} segment="finale" canMove={false} onFinaleEnd={onFinaleEnd} />)
    await pass(100)

    expect(frameOf('colored')).toBe(360)
    expect(onFinaleEnd).toHaveBeenCalledOnce()
  })

  it('holds its picture while the page scrolls, and goes on from it', async () => {
    render(<CoverDrawing cover={cover} share={1} canMove isOneOfMany />)
    await pass(1000)
    fireEvent.scroll(document)
    const held = frameOf('colored')
    await pass(100)
    expect(frameOf('colored')).toBe(held)
    await pass(1000)

    expect(frameOf('colored')).toBeGreaterThan(held ?? Infinity)
  })

  it('is first drawn once the page stops scrolling, when its files come meanwhile', async () => {
    render(<CoverDrawing cover={{ ...cover, coloredJson: file('there') }} share={1} canMove isOneOfMany isLoadedAtRest />)
    await pass(100)
    fireEvent.scroll(document)
    render(<CoverDrawing cover={cover} share={1} canMove isOneOfMany isLoadedAtRest />)
    await pass(100)
    expect([...copies.keys()]).toEqual(['there'])
    await pass(100)

    expect(copies.has('colored')).toBe(true)
  })

  it('is never drawn when it leaves before the scroll ends', async () => {
    const { unmount } = render(<CoverDrawing cover={cover} share={1} canMove isOneOfMany isLoadedAtRest />)
    fireEvent.scroll(document)
    await pass(50)
    unmount()
    await pass(1000)

    expect(copies.size).toBe(0)
  })

  it('holds its frame while it is a thumbnail, letting the color rise, and goes on from it', async () => {
    const { rerender } = render(<CoverDrawing cover={cover} share={0.5} canMove />)
    await pass(1000)
    rerender(<CoverDrawing cover={cover} share={0.5} canMove isHeld />)
    const held = frameOf('colored')
    await pass(1000)
    expect(frameOf('colored')).toBe(held)

    rerender(<CoverDrawing cover={cover} share={0.75} canMove isHeld />)
    await pass(1000)
    expect(frameOf('colored')).toBe(held)
    expect(copies.get('colored')?.container.style.clipPath).toBe('inset(25% 0px 0px)')

    rerender(<CoverDrawing cover={cover} share={0.75} canMove />)
    await pass(100)
    expect(frameOf('colored')).toBeGreaterThan(held ?? Infinity)
    expect(frameOf('colored')).toBeLessThan((held ?? 0) + 10)
  })

  it('leaves a finale asked for while it is held waiting until it is let go', async () => {
    const onFinaleEnd = vi.fn()
    const { rerender } = render(<CoverDrawing cover={cover} share={0.75} canMove isHeld />)
    await pass(100)
    rerender(<CoverDrawing cover={cover} share={1} segment="finale" canMove isHeld onFinaleEnd={onFinaleEnd} />)
    await pass(15_000)
    expect(frameOf('colored')).toBeLessThan(240)
    expect(onFinaleEnd).not.toHaveBeenCalled()

    rerender(<CoverDrawing cover={cover} share={1} segment="finale" canMove onFinaleEnd={onFinaleEnd} />)
    await pass(15_000)

    expect(onFinaleEnd).toHaveBeenCalledOnce()
  })

  it('plays a finale asked for again only once it is let go, from its start', async () => {
    const { rerender } = render(<CoverDrawing cover={cover} share={1} segment="finished" canMove isHeld />)
    await pass(100)
    const held = frameOf('colored')
    rerender(<CoverDrawing cover={cover} share={1} segment="finale" canMove isHeld />)
    await pass(1000)
    expect(frameOf('colored')).toBe(held)

    rerender(<CoverDrawing cover={cover} share={1} segment="finale" canMove />)
    await pass(1000)

    expect(frameOf('colored')).toBeGreaterThan(240)
    expect(frameOf('colored')).toBeLessThan(300)
  })

  it('keeps the picture of a still cover while it is held, and its finale waiting', async () => {
    const onFinaleEnd = vi.fn()
    const { rerender } = render(<CoverDrawing cover={cover} share={0.75} canMove={false} isHeld />)
    await pass(100)
    rerender(<CoverDrawing cover={cover} share={1} segment="finale" canMove={false} isHeld onFinaleEnd={onFinaleEnd} />)
    await pass(100)
    expect(frameOf('colored')).toBe(0)
    expect(copies.get('colored')?.container.style.clipPath).toBe('')
    expect(onFinaleEnd).not.toHaveBeenCalled()

    rerender(<CoverDrawing cover={cover} share={1} segment="finale" canMove={false} onFinaleEnd={onFinaleEnd} />)
    await pass(100)

    expect(frameOf('colored')).toBe(360)
    expect(onFinaleEnd).toHaveBeenCalledOnce()
  })

  it('leaves a still finale unseen until it is on screen, and tells it once', async () => {
    let report: IntersectionObserverCallback = () => undefined
    vi.stubGlobal(
      'IntersectionObserver',
      class {
        observe = vi.fn()
        disconnect = vi.fn()
        constructor(callback: IntersectionObserverCallback) {
          report = callback
        }
      },
    )
    const tell = (isIntersecting: boolean) => {
      act(() => {
        report([{ isIntersecting, boundingClientRect: { width: 1, height: 1 } } as never], {} as never)
      })
    }
    const onFinaleEnd = vi.fn()
    render(<CoverDrawing cover={cover} share={1} segment="finale" canMove={false} onFinaleEnd={onFinaleEnd} />)
    await pass(100)
    expect(onFinaleEnd).not.toHaveBeenCalled()

    tell(true)
    tell(false)
    tell(true)

    expect(onFinaleEnd).toHaveBeenCalledOnce()
  })

  it('draws the fallback when the copy that only shows later cannot be read', async () => {
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    const files = { ...cover, greyJson: '<html>' }
    const { rerender } = render(<CoverDrawing cover={files} share={1} canMove fallback={<i data-testid="icon" />} />)
    await pass(100)
    expect(screen.queryByTestId('icon')).toBeNull()

    rerender(<CoverDrawing cover={files} share={0.5} canMove fallback={<i data-testid="icon" />} />)
    await pass(500)

    expect(screen.getByTestId('icon')).toBeTruthy()
    expect(copies.get('colored')?.isDestroyed).toBe(true)
  })

  it('never draws again the copies it let go of for new files', async () => {
    const { rerender } = render(<CoverDrawing cover={cover} share={0.5} canMove />)
    await pass(100)
    const newFiles = { coloredJson: file('new colored'), greyJson: file('new grey') }
    rerender(<CoverDrawing cover={newFiles} share={0.6} canMove={false} />)
    await pass(100)

    expect(copies.get('colored')?.isDestroyed).toBe(true)
    expect(copies.get('grey')?.isDestroyed).toBe(true)
  })

  it('draws the pictures between the frames of the file, unless it is one of many', async () => {
    const { rerender } = render(<CoverDrawing cover={cover} share={1} canMove />)
    await pass(1000)
    expect(Number.isInteger(frameOf('colored'))).toBe(false)
    const drawn = copies.get('colored')
    if (drawn) drawn.draws = 0

    rerender(<CoverDrawing cover={cover} share={1} canMove isOneOfMany />)
    await pass(1000)

    expect(drawn?.draws).toBeGreaterThan(25)
    expect(drawn?.draws).toBeLessThan(33)
  })

  it('tries again when the network is back', async () => {
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    vi.mocked(loadLottie).mockRejectedValueOnce(new Error('offline'))
    render(<CoverDrawing cover={cover} share={1} canMove fallback={<i data-testid="icon" />} />)
    await pass(100)
    expect(screen.getByTestId('icon')).toBeTruthy()

    fireEvent.online(window)
    await pass(100)

    expect(screen.queryByTestId('icon')).toBeNull()
    expect(copies.has('colored')).toBe(true)
  })

  it('counts the frames of the markers from the first one of the file', async () => {
    const late = JSON.stringify({ nm: 'colored', ip: 10, op: 250, layers: [], markers: [{ cm: 'loop', tm: 10, dr: 240 }] })
    render(<CoverDrawing cover={{ coloredJson: late, greyJson: null }} share={1} canMove={false} />)
    await pass(100)

    expect(frameOf('colored')).toBe(0)
  })

  it('goes on in the loop when a file has a finale and nothing after it', async () => {
    const onFinaleEnd = vi.fn()
    const markers = [
      { cm: 'loop', tm: 0, dr: 240 },
      { cm: 'finale', tm: 240, dr: 120 },
    ]
    const files = { coloredJson: JSON.stringify({ nm: 'colored', ip: 0, op: 360, layers: [], markers }), greyJson: null }
    render(<CoverDrawing cover={files} share={1} segment="finale" canMove onFinaleEnd={onFinaleEnd} />)
    await pass(9000)

    expect(frameOf('colored')).toBeLessThan(240)
  })

  it('lets go of the player when it leaves', async () => {
    const { unmount } = render(<CoverDrawing cover={cover} share={0.5} canMove />)
    await pass(100)
    unmount()

    expect([...copies.values()].every(({ isDestroyed }) => isDestroyed)).toBe(true)
  })

  it.each([
    ['the player does not download', () => vi.mocked(loadLottie).mockRejectedValue(new Error('offline')), cover],
    ['the file cannot be read', () => undefined, { ...cover, coloredJson: '<html>' }],
    ['the file is something else', () => undefined, { ...cover, coloredJson: '{"error":"gone"}' }],
  ])('draws the fallback, and says so, when %s', async (_, prepare, files) => {
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    prepare()
    const onFail = vi.fn()
    render(<CoverDrawing cover={files} share={0.5} canMove fallback={<i data-testid="icon" />} onFail={onFail} />)
    await pass(100)

    expect(screen.getByTestId('icon')).toBeTruthy()
    expect(onFail).toHaveBeenCalledOnce()
  })
})

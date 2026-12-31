import type { AnimationItem, LottiePlayer } from 'lottie-web'

import { advance, isAtRest, retarget, stillMoment, type CoverGoal, type CoverMoment, type SegmentRanges } from './timeline'
import type { DrawableCover } from './model'

/** What the player reads of a Lottie file: its length, and the markers that name its segments. */
interface LottieFile {
  readonly ip: number
  readonly op: number
  readonly layers: readonly unknown[]
  readonly markers?: readonly { readonly cm: string; readonly tm: number; readonly dr: number }[]
}

/** The longest step between two pictures: after a pause (another tab, a covered window) the cover goes on, not ahead. */
const MAX_STEP_MS = 100

/** Throws when the text isn't a Lottie file: the player would take it, and show nothing. */
function readFile(json: string): LottieFile {
  const file = JSON.parse(json) as Partial<LottieFile> | null
  if (!Array.isArray(file?.layers)) throw new Error('The cover is not a Lottie file')
  return file as LottieFile
}

function rangesOf(file: LottieFile): SegmentRanges {
  const rangeOf = (name: string) => {
    const marker = file.markers?.find(({ cm }) => cm === name)
    // Why: a marker may be a point, with no length to play.
    if (!marker || marker.dr <= 0) return undefined
    // Why: the player counts the frames it is asked for from the file's first one.
    const start = marker.tm - file.ip
    return { start, end: start + marker.dr }
  }
  const finished = rangeOf('finished')
  return {
    loop: rangeOf('loop') ?? { start: 0, end: Math.max(1, file.op - file.ip) },
    // Why: the finale goes on into "finished", so without it there would be nowhere to end.
    finale: finished && rangeOf('finale'),
    finished,
  }
}

/** One of the two copies of a cover: its file is read and drawn when it first shows. */
class CoverCopy {
  private animation: AnimationItem | null = null
  private readonly lottie: LottiePlayer
  private readonly container: HTMLElement
  private readonly json: string
  private file: LottieFile | null

  /** file is what json says, where it was already read. */
  constructor(lottie: LottiePlayer, container: HTMLElement, json: string, file: LottieFile | null = null) {
    this.lottie = lottie
    this.container = container
    this.json = json
    this.file = file
  }

  draw(frame: number, isShown: boolean) {
    this.container.style.visibility = isShown ? 'inherit' : 'hidden'
    if (!isShown) return
    this.animation ??= this.lottie.loadAnimation({
      container: this.container,
      renderer: 'svg',
      loop: false,
      autoplay: false,
      // Why: the player writes on the object it is given, so each copy reads its own from the text.
      animationData: this.file ?? readFile(this.json),
      // Why: a cover cut to another shape loses its top, which is quiet ground, and never its scene.
      rendererSettings: { preserveAspectRatio: 'xMidYMax slice' },
    })
    this.file = null
    this.animation.goToAndStop(frame, true)
  }

  /** Lets go of the file while the copy isn't drawn: it takes far more memory than its text, which is read again then. */
  dropFile() {
    this.file = null
  }

  destroy() {
    this.animation?.destroy()
    this.animation = null
  }
}

/** The elements a cover is drawn in, one over the other. */
export interface CoverLayers {
  readonly grey: HTMLElement
  readonly colored: HTMLElement
}

/** What the player tells of a cover as it plays. */
export interface CoverEvents {
  onFinaleEnd: () => void
  /** A copy that only had to show later couldn't be drawn; the player let go of both. */
  onError: (error: unknown) => void
}

/**
 * Draws a cover: the grey copy, and over it the colored one, cut from the bottom at the share of the book read. Both
 * show the same frame, which this moves itself, so neither can run ahead of the other. A copy that wouldn't be seen
 * (the grey one under a full cover, the colored one of a book not started) is neither made nor moved.
 */
export class CoverPlayer {
  private readonly ranges: SegmentRanges
  private readonly grey: CoverCopy | null
  private readonly colored: CoverCopy
  private readonly coloredLayer: HTMLElement
  private readonly events: CoverEvents
  private goal: CoverGoal
  private moment: CoverMoment
  private isMoving = false
  /** Whether its frame stays while its color still follows the share. */
  private isHeld = false
  /** What it was to show when it was held, if that changed since: the way to the new goal starts when it is let go. */
  private heldGoal: CoverGoal | null = null
  /** Whether it draws the file's own 30 pictures a second, and not one for each the screen shows. */
  private isAtFileFrameRate = false
  /** Let go of, on purpose or because a copy couldn't be drawn: it neither draws nor moves again. */
  private isDestroyed = false
  /** Whether the finale was asked for and its end not told yet. */
  private isFinaleAwaited: boolean
  private request: number | null = null
  private lastTime: number | null = null

  /** Throws when the cover can't be drawn. */
  constructor(lottie: LottiePlayer, layers: CoverLayers, cover: DrawableCover, goal: CoverGoal, events: CoverEvents) {
    const file = readFile(cover.coloredJson)
    this.ranges = rangesOf(file)
    this.grey = cover.greyJson == null ? null : new CoverCopy(lottie, layers.grey, cover.greyJson)
    this.colored = new CoverCopy(lottie, layers.colored, cover.coloredJson, file)
    this.coloredLayer = layers.colored
    this.events = events
    this.isFinaleAwaited = goal.segment === 'finale'
    this.goal = this.reachable(goal)
    // Why: a cover that comes on screen already has its color; only what is read from then on makes it rise.
    this.moment = stillMoment({ share: this.goal.share, segment: goal.segment === 'finished' ? 'finished' : 'loop' }, this.ranges)
    try {
      this.draw()
    } catch (error) {
      this.destroy()
      throw error
    }
    this.colored.dropFile()
  }

  /** Gives the cover what to come to show. Not moving, it gets there when it moves, or at once with showStill. */
  setGoal(goal: CoverGoal) {
    const previous = this.goal
    this.goal = this.reachable(goal)
    if (previous.segment !== goal.segment) this.isFinaleAwaited = goal.segment === 'finale'
    if (this.isHeld) this.heldGoal ??= previous
    else this.moment = retarget(this.moment, previous, this.goal, this.ranges)
    this.follow()
  }

  /** Starts or stops the time, keeping the picture where it is. */
  setMoving(isMoving: boolean, isAtFileFrameRate = false) {
    this.isMoving = isMoving
    this.isAtFileFrameRate = isAtFileFrameRate
    this.follow()
  }

  /** Keeps the frame it shows, and a finale waiting, until it is let go. The color still rises or falls to its share. */
  setHeld(isHeld: boolean) {
    this.isHeld = isHeld
    if (!isHeld && this.heldGoal) {
      this.moment = retarget(this.moment, this.heldGoal, this.goal, this.ranges)
      this.heldGoal = null
    }
    this.follow()
  }

  /** Shows the goal as a picture, with no way to it; held, the picture stays and only its color is the goal's. */
  showStill() {
    this.moment = this.isHeld ? { ...this.moment, share: this.goal.share } : stillMoment(this.goal, this.ranges)
    this.drawOrFail()
  }

  /** Tells, once, that the finale ended: it played, or somebody sees the picture that stands for it. */
  endFinale() {
    if (!this.isFinaleAwaited || !this.ranges.finale) return
    this.isFinaleAwaited = false
    this.events.onFinaleEnd()
  }

  destroy() {
    // Why: an effect may still reach the player its cleanup let go of in the same commit, and drawing would remake it.
    this.isDestroyed = true
    this.setMoving(false)
    this.grey?.destroy()
    this.colored.destroy()
  }

  /** A cover without a grey copy is always in full color. */
  private reachable(goal: CoverGoal): CoverGoal {
    return this.grey === null ? { ...goal, share: 1 } : goal
  }

  private follow() {
    const shouldRun = this.isMoving && !this.isDestroyed && !this.isResting()
    if (shouldRun) {
      this.request ??= requestAnimationFrame(this.tick)
      return
    }
    if (this.request !== null) cancelAnimationFrame(this.request)
    this.request = null
    // Why: a cover that comes to rest, held say, starts again from its picture, not from the time it stopped.
    this.lastTime = null
  }

  private isResting(): boolean {
    return isAtRest(this.moment, this.goal) || (this.isHeld && this.moment.share === this.goal.share)
  }

  private readonly tick = (time: number) => {
    const elapsed = Math.min(time - (this.lastTime ?? time), MAX_STEP_MS)
    const { segment, frame } = this.moment
    this.lastTime = time
    const next = advance(this.moment, this.goal, this.ranges, elapsed)
    this.moment = this.isHeld ? { ...this.moment, share: next.share } : next
    this.request = null
    const isSamePicture = segment === this.moment.segment && Math.floor(frame) === Math.floor(this.moment.frame)
    if (!this.isAtFileFrameRate || !isSamePicture || this.isHeld) this.drawOrFail()
    this.follow()
    if (segment === 'finale' && this.moment.segment === 'finished') this.endFinale()
  }

  private drawOrFail() {
    if (this.isDestroyed) return
    try {
      this.draw()
    } catch (error) {
      this.destroy()
      this.events.onError(error)
    }
  }

  private draw() {
    const { share, frame } = this.moment
    this.grey?.draw(frame, share < 1)
    this.colored.draw(frame, share > 0)
    this.coloredLayer.style.clipPath = share < 1 ? `inset(${((1 - share) * 100).toFixed(2)}% 0 0 0)` : ''
  }
}

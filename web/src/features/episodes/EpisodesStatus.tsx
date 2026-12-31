import type { ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SkeletonBlock } from '@/components/SkeletonBlock'

/** A list's rows as shapes, in the bordered card the rows themselves make. */
function SkeletonRows({ count, children }: { count: number; children: ReactNode }) {
  return (
    <ul className="flex flex-col">
      {Array.from({ length: count }, (_, index) => (
        <li
          key={index}
          className="flex items-center gap-3.5 border-x border-b bg-card py-2.5 ps-3 pe-2 first:rounded-t-xl first:border-t last:rounded-b-xl"
        >
          {children}
        </li>
      ))}
    </ul>
  )
}

/** A series' row while it loads: its tile, name, how much was heard and its bar. */
function SeriesRowSkeleton() {
  return (
    <>
      <SkeletonBlock className="aspect-video w-20 shrink-0 rounded-xl sm:w-22" />
      <div className="flex min-w-0 flex-1 flex-col gap-2">
        <SkeletonBlock className="h-4 w-32" />
        <SkeletonBlock className="h-3 w-40" />
        <SkeletonBlock className="h-1 w-full rounded-full" />
      </div>
    </>
  )
}

/** An episode's row while it loads: its tile, number, title and length. */
function EpisodeRowSkeleton() {
  return (
    <>
      <SkeletonBlock className="aspect-video w-24 shrink-0 rounded-xl sm:w-28" />
      <div className="flex min-w-0 flex-1 flex-col gap-2">
        <SkeletonBlock className="h-3 w-12" />
        <SkeletonBlock className="h-4 w-3/4" />
        <SkeletonBlock className="h-3 w-24" />
      </div>
    </>
  )
}

/** The Episodes tab while its series load: the episode to continue and a group of series rows, as shapes. */
export function EpisodesSkeleton() {
  return (
    <div className="flex flex-col gap-4">
      <LoadingState isVisuallyHidden />
      <div className="flex flex-col gap-2">
        <SkeletonBlock className="mt-1 h-3 w-32" />
        <div className="flex items-center gap-3.5 rounded-2xl border bg-card p-3">
          <SkeletonBlock className="aspect-video w-28 shrink-0 rounded-xl sm:w-32" />
          <div className="flex min-w-0 flex-1 flex-col gap-2">
            <SkeletonBlock className="h-3 w-20" />
            <SkeletonBlock className="h-4 w-3/4" />
            <SkeletonBlock className="h-3 w-24" />
          </div>
          <SkeletonBlock className="size-10 shrink-0 rounded-full" />
        </div>
      </div>
      <div className="flex flex-col gap-2">
        <SkeletonBlock className="mt-1 h-3 w-24" />
        <SkeletonRows count={5}>
          <SeriesRowSkeleton />
        </SkeletonRows>
      </div>
    </div>
  )
}

/** The whole tab before its first state: the search field and the list, as shapes. */
export function EpisodesScreenSkeleton() {
  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-4">
      <SkeletonBlock className="h-9" />
      <EpisodesSkeleton />
    </div>
  )
}

/** A series while it loads: its header (tile, size, progress and button) and a part of episode rows, as shapes. */
export function EpisodeSeriesSkeleton() {
  return (
    <div className="flex flex-col gap-6">
      <LoadingState isVisuallyHidden />
      <div className="flex flex-col gap-3">
        <div className="flex items-center gap-4">
          <SkeletonBlock className="aspect-video w-32 shrink-0 rounded-xl sm:w-36" />
          <div className="flex min-w-0 flex-1 flex-col gap-2">
            <SkeletonBlock className="h-4 w-24" />
            <SkeletonBlock className="h-3 w-36" />
          </div>
        </div>
        <SkeletonBlock className="h-2 w-full rounded-full" />
        <SkeletonBlock className="h-9 w-full" />
      </div>
      <div className="flex flex-col gap-2">
        <SkeletonBlock className="mt-1 h-3 w-24" />
        <SkeletonRows count={4}>
          <EpisodeRowSkeleton />
        </SkeletonRows>
      </div>
    </div>
  )
}

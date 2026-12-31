import { UserRound } from 'lucide-react'
import { useState, type ReactNode } from 'react'

import { initials } from '@/lib/accountName'
import { cn } from '@/lib/utils'

interface ProfilePhotoProps {
  photoUrl: string | null | undefined
  /** The size, and anything else the place it shows in needs. */
  className: string
  /** What shows when there is no photo or it fails to load. */
  fallback: ReactNode
}

/** The account's photo in a circle, or `fallback` when there is none or it fails to load. */
export function ProfilePhoto({ photoUrl, className, fallback }: ProfilePhotoProps) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null)
  if (photoUrl && photoUrl !== failedUrl) {
    return (
      <img
        src={photoUrl}
        alt=""
        referrerPolicy="no-referrer"
        className={cn('rounded-full object-cover', className)}
        onError={() => {
          setFailedUrl(photoUrl)
        }}
      />
    )
  }
  return fallback
}

interface Props {
  photoUrl: string | null | undefined
  displayName: string | null | undefined
  /** The size, and anything else the place it shows in needs. */
  className: string
}

/** The account's photo, or the name's initials when there is none or it fails to load. */
export function Avatar({ photoUrl, displayName, className }: Props) {
  return (
    <ProfilePhoto
      photoUrl={photoUrl}
      className={className}
      fallback={<Initials displayName={displayName} className={className} />}
    />
  )
}

function Initials({ displayName, className }: Pick<Props, 'displayName' | 'className'>) {
  const letters = initials(displayName)
  return (
    <span
      className={cn(
        'flex items-center justify-center rounded-full bg-muted font-semibold text-foreground',
        className,
      )}
    >
      {letters || <UserRound aria-hidden className="size-1/2" />}
    </span>
  )
}

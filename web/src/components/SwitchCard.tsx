import { useId, type ReactNode } from 'react'

import { Switch } from '@/components/ui/switch'
import { cn } from '@/lib/utils'

/** A setting turned on and off: its icon, its name and what it does, on a muted card, as the sheets draw them. */
export function SwitchCard({
  icon,
  title,
  description,
  checked,
  onCheckedChange,
  className,
}: {
  icon: ReactNode
  title: string
  /** What it does, left out where the title says it all. */
  description?: string
  checked: boolean
  onCheckedChange: (checked: boolean) => void
  className?: string
}) {
  const switchId = useId()
  const descriptionId = useId()
  return (
    <div
      className={cn(
        'flex items-center gap-3 rounded-2xl bg-muted/60 px-4 py-3 [&>svg]:size-5 [&>svg]:shrink-0 [&>svg]:text-muted-foreground',
        className,
      )}
    >
      {icon}
      <div className="flex flex-1 flex-col gap-0.5">
        <label htmlFor={switchId} className="cursor-pointer text-sm font-medium">
          {title}
        </label>
        {description && (
          <p id={descriptionId} className="text-xs text-muted-foreground">
            {description}
          </p>
        )}
      </div>
      <Switch id={switchId} aria-describedby={description ? descriptionId : undefined} checked={checked} onCheckedChange={onCheckedChange} />
    </div>
  )
}

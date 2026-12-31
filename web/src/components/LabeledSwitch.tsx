import { useId } from 'react'

import { Switch } from '@/components/ui/switch'
import { cn } from '@/lib/utils'

/** A setting turned on and off: its name beside the switch, and under both what it does. */
export function LabeledSwitch({
  title,
  description,
  checked,
  onCheckedChange,
  className,
}: {
  title: string
  description: string
  checked: boolean
  onCheckedChange: (checked: boolean) => void
  className?: string
}) {
  const switchId = useId()
  const descriptionId = useId()
  return (
    <div className={cn('flex flex-col gap-1', className)}>
      <div className="flex items-center justify-between gap-4">
        <label htmlFor={switchId} className="cursor-pointer text-sm font-medium">
          {title}
        </label>
        <Switch
          id={switchId}
          aria-describedby={descriptionId}
          checked={checked}
          onCheckedChange={onCheckedChange}
        />
      </div>
      <p id={descriptionId} className="text-sm text-muted-foreground">
        {description}
      </p>
    </div>
  )
}

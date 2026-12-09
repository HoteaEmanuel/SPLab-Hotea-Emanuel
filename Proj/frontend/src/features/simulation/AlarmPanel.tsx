import type { ReactNode } from 'react'
import { CheckIcon, CriticalIcon, InfoIcon, WarningIcon } from './icons'

export type AlarmTone = 'info' | 'warning' | 'critical' | 'success'

const style: Record<AlarmTone, { box: string; icon: string; Icon: typeof InfoIcon }> = {
  info: { box: 'border-rule-hover bg-paper-2 alarm', icon: 'text-ink-2', Icon: InfoIcon },
  warning: { box: 'border-active-ink/50 bg-active-soft alarm', icon: 'text-active-ink', Icon: WarningIcon },
  critical: { box: 'border-over/60 bg-over-soft alarm-critical', icon: 'text-over-ink', Icon: CriticalIcon },
  success: { box: 'border-done/50 bg-done-soft alarm', icon: 'text-done-ink', Icon: CheckIcon },
}

interface Props {
  tone: AlarmTone
  title: ReactNode
  children?: ReactNode
  actions?: ReactNode
}

// One look for every alarm in the simulation: severity colour, icon, slide-in, and a glow for critical.
export function AlarmPanel({ tone, title, children, actions }: Props) {
  const { box, icon, Icon } = style[tone]
  return (
    <div role={tone === 'critical' ? 'alert' : 'status'} className={`flex gap-3 rounded-xl border-2 p-4 ${box}`}>
      <Icon className={`mt-0.5 size-7 shrink-0 ${icon}`} />
      <div className="grid min-w-0 flex-1 gap-1">
        <div className={`font-num text-lg leading-tight font-semibold ${icon}`}>{title}</div>
        {children && <div className="text-ink">{children}</div>}
        {actions && <div className="mt-2 flex flex-wrap gap-2">{actions}</div>}
      </div>
    </div>
  )
}

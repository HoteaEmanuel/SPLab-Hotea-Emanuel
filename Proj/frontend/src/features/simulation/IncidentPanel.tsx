import { useState } from 'react'
import type { IncidentRate, IncidentType, SimulationState } from '@/api/types'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import type { FlatManeuver } from '../plan/tree'
import { CriticalIcon, InfoIcon, WarningIcon } from './icons'
import { describeEffect, severityLabel, severityText } from './incidentText'
import { IncidentForm } from './IncidentForm'
import { useSetIncidentRate } from './mutations/useSetIncidentRate'
import { useIncidentRate } from './queries/useIncidentRate'
import { useIncidentTypes } from './queries/useIncidentTypes'
import type { IncidentInput } from './schemas'

interface Props {
  missionId: number
  state: SimulationState
  maneuvers: FlatManeuver[]
  busy: boolean
  onInject: (input: IncidentInput) => Promise<unknown>
}

const tile: Record<IncidentType['severity'], string> = {
  INFO: 'border-rule-hover bg-paper-2 hover:border-ink-3',
  WARNING: 'border-active-ink/40 bg-active-soft/40 hover:bg-active-soft',
  CRITICAL: 'border-over/50 bg-over-soft/50 hover:bg-over-soft',
}
const tileIcon = { INFO: InfoIcon, WARNING: WarningIcon, CRITICAL: CriticalIcon }

const severityColor = { INFO: 'var(--ink-3)', WARNING: 'var(--active)', CRITICAL: 'var(--over)' }

const RATES: { value: IncidentRate; label: string }[] = [
  { value: 'OFF', label: 'Off' },
  { value: 'RARE', label: 'Rare' },
  { value: 'NORMAL', label: 'Normal' },
  { value: 'FREQUENT', label: 'Frequent' },
]

// Everything about incidents in one place: how often they strike by themselves, one-click manual
// injection from the server's catalog (or a custom one), and the history of what has happened.
export function IncidentPanel({ missionId, state, maneuvers, busy, onInject }: Props) {
  const { data: types = [] } = useIncidentTypes()
  const { data: rate } = useIncidentRate(missionId)
  const setRate = useSetIncidentRate(missionId)
  const [custom, setCustom] = useState(false)

  const underWay = state.mode !== 'IDLE'
  const ended = state.mode === 'FINISHED' || state.mode === 'ABORTED'
  const canInject = underWay && !ended && !busy
  const name = (id: number | null) => maneuvers.find((m) => m.id === id)?.name
  const inject = (type: IncidentType) =>
    onInject({ severity: type.severity, message: type.message, fuelLossKg: type.fuelLossKg, deltaVLossMps: type.deltaVLossMps })
  const history = [...state.incidents].reverse()

  return (
    <section className="grid gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h3 className="text-xs font-semibold tracking-wide text-ink-3 uppercase">Incidents ({history.length})</h3>
        <label className="flex items-center gap-2 text-sm text-ink-2">
          Random incidents
          <Select value={rate?.rate ?? 'NORMAL'} onValueChange={(v) => setRate.mutate(v as IncidentRate)} disabled={underWay || busy}>
            <SelectTrigger size="sm" aria-label="Random incident rate" className="w-32">
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {RATES.map((r) => (
                <SelectItem key={r.value} value={r.value}>
                  {r.label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </label>
      </div>
      {underWay && <p className="-mt-2 text-xs text-ink-3">The rate can only change before the run starts.</p>}

      <div className="grid gap-3 rounded-xl border bg-paper-2/40 p-3">
        <div className="flex flex-wrap items-baseline justify-between gap-2">
          <span className="font-num text-base font-semibold">Inject an incident</span>
          <span className="text-sm text-ink-3">
            {canInject
              ? 'Hits the current maneuver right away.'
              : ended
                ? 'The run has ended. Step back or restart to inject incidents.'
                : 'Start the run to inject incidents.'}
          </span>
        </div>
        <div className="grid gap-2 sm:grid-cols-2 xl:grid-cols-3">
          {types.map((type) => {
            const Icon = tileIcon[type.severity]
            const effect = describeEffect({ fuelLossKg: type.fuelLossKg, deltaVLossMps: type.deltaVLossMps })
            return (
              <button
                key={type.code}
                type="button"
                disabled={!canInject}
                onClick={() => void inject(type)}
                className={`flex flex-col items-start gap-1 rounded-lg border p-3 text-left transition active:translate-y-px disabled:cursor-not-allowed disabled:opacity-40 ${tile[type.severity]}`}
              >
                <span className={`flex items-center gap-1.5 text-xs font-semibold tracking-wide uppercase ${severityText[type.severity]}`}>
                  <Icon className="size-4" /> {severityLabel[type.severity]}
                </span>
                <span className="text-sm font-medium">{type.message}</span>
                <span className="font-num text-xs text-ink-3">
                  {type.severity === 'CRITICAL' ? 'Aborts the mission' : (effect ?? 'No effect on the budgets')}
                </span>
              </button>
            )
          })}
        </div>
        <div>
          <Button size="sm" variant="ghost" onClick={() => setCustom((c) => !c)} aria-expanded={custom}>
            {custom ? 'Hide custom incident' : '+ Custom incident...'}
          </Button>
        </div>
        {custom && <IncidentForm disabled={!canInject} onSubmit={onInject} />}
      </div>

      {history.length === 0 ? (
        <p className="text-sm text-ink-3">No incidents so far.</p>
      ) : (
        <ol className="grid gap-1 text-sm">
          {history.map((incident) => {
            const effect = describeEffect(incident.effect)
            return (
              <li key={incident.id} className="flex flex-wrap items-baseline gap-x-2 rounded-md border-l-4 bg-paper-2 px-3 py-1.5" style={{ borderLeftColor: severityColor[incident.severity] }}>
                <Badge variant="outline" className={severityText[incident.severity]}>
                  {severityLabel[incident.severity]}
                </Badge>
                <span>{incident.message}</span>
                {name(incident.maneuverId) && <span className="text-ink-3">at "{name(incident.maneuverId)}"</span>}
                {effect && <span className="ml-auto font-num text-ink-3">{effect}</span>}
              </li>
            )
          })}
        </ol>
      )}
    </section>
  )
}

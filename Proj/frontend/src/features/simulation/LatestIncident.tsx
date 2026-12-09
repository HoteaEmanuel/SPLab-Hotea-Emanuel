import type { SimulationState } from '@/api/types'
import type { FlatManeuver } from '../plan/tree'
import { AlarmPanel } from './AlarmPanel'
import { describeEffect, severityLabel } from './incidentText'

// Shown while the run sits on the maneuver an incident hit. A critical one is the abort banner's job.
export function LatestIncident({ state, maneuvers }: { state: SimulationState; maneuvers: FlatManeuver[] }) {
  const latest = state.incidents[state.incidents.length - 1]
  if (!latest || latest.severity === 'CRITICAL' || state.mode === 'ABORTED') return null
  if (latest.maneuverId !== state.maneuverId) return null
  const where = maneuvers.find((m) => m.id === latest.maneuverId)?.name
  const effect = describeEffect(latest.effect)

  return (
    // key: a new incident replays the slide-in
    <AlarmPanel
      key={latest.id}
      tone={latest.severity === 'WARNING' ? 'warning' : 'info'}
      title={`${severityLabel[latest.severity]} incident${where ? ` at "${where}"` : ''}`}
    >
      <p>{latest.message}</p>
      {effect && <p className="mt-1 font-num text-sm text-ink-2">Cost: {effect}</p>}
    </AlarmPanel>
  )
}

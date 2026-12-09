import type { SimulationState } from '@/api/types'
import { useUiStore } from '@/store/ui'
import type { FlatManeuver } from '../plan/tree'
import { incidentIds, stripStatus, type StripStatus } from './strip'

interface Props {
  maneuvers: FlatManeuver[]
  state: SimulationState
  redFrom: number
  disabled: boolean
  onGoTo: (maneuverId: number) => void
}

const chipStyle: Record<StripStatus, string> = {
  upcoming: 'bg-paper-2 text-ink-2',
  current: 'bg-cobalt text-white ring-2 ring-focus',
  passed: 'bg-done-soft text-done-ink',
}

// The plan's maneuvers in tree order, grouped by phase. Clicking one jumps the run there.
export function ManeuverStrip({ maneuvers, state, redFrom, disabled, onGoTo }: Props) {
  const selected = useUiStore((s) => s.selectedNode)
  const withIncident = incidentIds(state)
  const groups = maneuvers.reduce<{ phaseId: number; phaseName: string; items: { m: FlatManeuver; index: number }[] }[]>(
    (acc, m, index) => {
      const last = acc[acc.length - 1]
      if (last && last.phaseId === m.phaseId) last.items.push({ m, index })
      else acc.push({ phaseId: m.phaseId, phaseName: m.phaseName, items: [{ m, index }] })
      return acc
    },
    [],
  )

  return (
    <div className="flex flex-wrap gap-4">
      {groups.map((group) => (
        <div key={group.phaseId} className="grid gap-1">
          <span className="text-xs font-semibold tracking-wide text-ink-3 uppercase">{group.phaseName}</span>
          <div className="flex flex-wrap gap-1">
            {group.items.map(({ m, index }) => {
              const status = stripStatus(index, state)
              const over = index >= redFrom && status !== 'upcoming'
              const isSelected = selected?.type === 'MANEUVER' && selected.id === m.id
              return (
                <button
                  key={m.id}
                  type="button"
                  disabled={disabled}
                  title={m.name}
                  onClick={() => onGoTo(m.id)}
                  className={`rounded-md px-2 py-1 text-sm disabled:opacity-60 ${chipStyle[status]} ${
                    over ? 'bg-over-soft text-over-ink' : ''
                  } ${isSelected ? 'outline-2 outline-ink-2' : ''}`}
                >
                  {m.name}
                  {withIncident.has(m.id) && <span aria-label="incident"> ⚠</span>}
                </button>
              )
            })}
          </div>
        </div>
      ))}
    </div>
  )
}

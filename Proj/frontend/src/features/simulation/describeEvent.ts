import type { EventName, TreeNode } from '@/api/types'
import { flattenManeuvers } from '../plan/tree'

type Data = Record<string, unknown>

// One readable line per event for the log. Names come from the tree when it is at hand, else "maneuver 7".
export function describeEvent(name: EventName, data: Data, tree?: TreeNode): string {
  const maneuver = (id: unknown) =>
    quoted(flattenManeuvers(tree ?? EMPTY).find((m) => m.id === id)?.name, `maneuver ${String(id)}`)
  const phase = (id: unknown) =>
    quoted(tree?.children.find((p) => p.id === id)?.name, `phase ${String(id)}`)

  switch (name) {
    case 'MISSION_STARTED':
      return 'Mission started'
    case 'PHASE_STARTED':
      return `Started ${phase(data.phaseId)}`
    case 'MANEUVER_STARTED':
      return `Started ${maneuver(data.maneuverId)}`
    case 'MANEUVER_COMPLETED':
      return `Completed ${maneuver(data.maneuverId)}`
    case 'PHASE_COMPLETED':
      return `Completed ${phase(data.phaseId)}`
    case 'MISSION_COMPLETED':
      return 'Mission completed'
    case 'BUDGET_EXCEEDED': {
      const resource = data.resource === 'DELTA_V' ? 'Delta-v' : 'Fuel'
      return `${resource} budget exceeded at ${maneuver(data.maneuverId)}`
    }
    case 'MISSION_ABORTED':
      return `Mission aborted: ${String(data.reason)}`
    case 'INCIDENT':
      return `[${String(data.severity)}] ${String(data.message)}`
    case 'PLAN_CHANGED':
      return 'Plan changed'
    case 'NAVIGATED':
      return 'Moved to another maneuver'
  }
}

const quoted = (name: string | undefined, fallback: string) => (name === undefined ? fallback : `"${name}"`)

const EMPTY: TreeNode = { type: 'MISSION', id: 0, name: '', data: {}, totals: { fuelKg: 0, deltaVMps: 0, durationHours: 0 }, childCount: 0, children: [] }

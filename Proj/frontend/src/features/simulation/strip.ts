import type { SimulationState, SummaryResponse } from '@/api/types'
import type { FlatManeuver } from '../plan/tree'

export type StripStatus = 'upcoming' | 'current' | 'passed'

// index = position of the maneuver in tree order, which is also the simulation's cursor.
export function stripStatus(index: number, state: SimulationState): StripStatus {
  if (state.mode === 'IDLE') return 'upcoming'
  if (state.mode === 'FINISHED') return 'passed'
  if (index < state.cursor) return 'passed'
  return index === state.cursor ? 'current' : 'upcoming'
}

// First index where the plan passes a budget (the earlier of fuel and delta-v); Infinity when feasible.
export function redFrom(summary: SummaryResponse, maneuvers: FlatManeuver[]): number {
  const indexes = [summary.fuelExceededAtManeuverId, summary.deltaVExceededAtManeuverId]
    .filter((id): id is number => id !== null)
    .map((id) => maneuvers.findIndex((m) => m.id === id))
    .filter((index) => index >= 0)
  return indexes.length === 0 ? Infinity : Math.min(...indexes)
}

export function incidentIds(state: SimulationState): Set<number> {
  const ids = new Set<number>()
  for (const incident of state.incidents) if (incident.maneuverId !== null) ids.add(incident.maneuverId)
  return ids
}

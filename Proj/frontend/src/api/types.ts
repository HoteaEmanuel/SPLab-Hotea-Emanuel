// Shapes of the backend JSON (see the API contract in the frontend plan).

export type NodeType = 'MISSION' | 'PHASE' | 'MANEUVER' | 'FUEL' | 'DELTA_V' | 'DURATION' | 'NOTE' | 'DIAGRAM'

export interface NodeKey {
  type: NodeType
  id: number
}

export interface Totals {
  fuelKg: number
  deltaVMps: number
  durationHours: number
}

export interface TreeNode {
  type: NodeType
  id: number
  name: string
  data: Record<string, unknown>
  totals: Totals
  childCount: number
  children: TreeNode[]
}

export interface Mission {
  id: number
  name: string
  fuelCapacityKg: number
  deltaVBudgetMps: number
  phaseCount: number
}

export interface SummaryResponse {
  totals: Totals
  feasible: boolean
  fuelExceededAtManeuverId: number | null
  deltaVExceededAtManeuverId: number | null
}

export interface HistoryResponse {
  undo: string[]
  redo: string[]
}

export interface Location {
  code: string
  label: string
  kind: 'BODY' | 'ORBIT'
  parent: string | null
}

export type PhaseStatus = 'PLANNED' | 'ACTIVE' | 'COMPLETED'
export type RunMode = 'IDLE' | 'PAUSED' | 'PLAYING' | 'FINISHED' | 'ABORTED'
export type Severity = 'INFO' | 'WARNING' | 'CRITICAL'
export type Resource = 'FUEL' | 'DELTA_V'

export interface Effect {
  fuelLossKg: number
  deltaVLossMps: number
}

export interface Incident {
  id: string
  severity: Severity
  message: string
  maneuverId: number | null
  effect: Effect
}

export type IncidentRate = 'OFF' | 'RARE' | 'NORMAL' | 'FREQUENT'

// One entry of the server's incident catalog, offered as a one-click preset.
export interface IncidentType {
  code: string
  severity: Severity
  message: string
  fuelLossKg: number
  deltaVLossMps: number
}

export interface SimulationState {
  mode: RunMode
  cursor: number
  previousCursor: number
  phaseId: number | null
  maneuverId: number | null
  path: number[]
  fuelRemainingKg: number
  deltaVUsedMps: number
  elapsedHours: number
  exceeded: Resource[]
  incidents: Incident[]
  phaseStatus: Record<string, PhaseStatus>
}

export const EVENT_NAMES = [
  'MISSION_STARTED',
  'PHASE_STARTED',
  'MANEUVER_STARTED',
  'MANEUVER_COMPLETED',
  'PHASE_COMPLETED',
  'MISSION_COMPLETED',
  'BUDGET_EXCEEDED',
  'MISSION_ABORTED',
  'INCIDENT',
  'PLAN_CHANGED',
  'NAVIGATED',
] as const

export type EventName = (typeof EVENT_NAMES)[number]

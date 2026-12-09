import { describe, expect, it } from 'vitest'
import type { SimulationState, SummaryResponse, TreeNode } from '@/api/types'
import { fmt } from '@/format'
import { describeNode } from './plan/describeNode'
import { findNode, flattenManeuvers } from './plan/tree'
import { describeEvent } from './simulation/describeEvent'
import { incidentIds, redFrom, stripStatus } from './simulation/strip'

const totals = { fuelKg: 0, deltaVMps: 0, durationHours: 0 }
const node = (type: TreeNode['type'], id: number, name: string, children: TreeNode[] = [], data = {}): TreeNode => ({
  type, id, name, data, totals, childCount: children.length, children,
})

const tree = node('MISSION', 1, 'Lunar', [
  node('PHASE', 10, 'Launch', [node('MANEUVER', 100, 'Ascent'), node('MANEUVER', 101, 'Circularize')]),
  node('PHASE', 11, 'Empty'),
  node('PHASE', 12, 'Landing', [node('MANEUVER', 102, 'Descent')]),
])

const state = (over: Partial<SimulationState>): SimulationState => ({
  mode: 'PAUSED', cursor: 0, previousCursor: 0, phaseId: null, maneuverId: null, path: [],
  fuelRemainingKg: 0, deltaVUsedMps: 0, elapsedHours: 0, exceeded: [], incidents: [], phaseStatus: {}, ...over,
})

describe('format', () => {
  it('rounds to one decimal with a thousands separator', () => {
    expect(fmt(14250.0000001)).toBe('14,250')
    expect(fmt(2.5)).toBe('2.5')
    expect(fmt(0)).toBe('0')
  })
})

describe('tree helpers', () => {
  it('finds nested nodes by type and id', () => {
    expect(findNode(tree, 'MANEUVER', 102)?.name).toBe('Descent')
    expect(findNode(tree, 'MANEUVER', 999)).toBeUndefined()
  })

  it('lists maneuvers in tree order and skips empty phases', () => {
    expect(flattenManeuvers(tree).map((m) => m.id)).toEqual([100, 101, 102])
    expect(flattenManeuvers(node('MISSION', 2, 'Sandbox'))).toEqual([])
  })
})

describe('describeNode', () => {
  it('writes one line per item type', () => {
    expect(describeNode(node('FUEL', 1, '', [], { kg: 300 }))).toBe('300 kg fuel')
    expect(describeNode(node('DELTA_V', 1, '', [], { mps: 1500 }))).toBe('1,500 m/s delta-v')
    expect(describeNode(node('DURATION', 1, '', [], { hours: 2 }))).toBe('2 h')
    expect(describeNode(node('NOTE', 1, '', [], { text: 'Max-Q' }))).toBe('Max-Q')
    expect(describeNode(node('DIAGRAM', 1, '', [], { kind: 'LANDING', caption: 'Descent' }))).toBe('Diagram: LANDING - Descent')
    expect(describeNode(node('DIAGRAM', 1, '', [], { kind: 'LANDING' }))).toBe('Diagram: LANDING')
  })
})

describe('strip', () => {
  it('marks maneuvers from the run mode and cursor', () => {
    const at = (s: SimulationState) => [0, 1, 2].map((i) => stripStatus(i, s))
    expect(at(state({ mode: 'IDLE' }))).toEqual(['upcoming', 'upcoming', 'upcoming'])
    expect(at(state({ cursor: 1 }))).toEqual(['passed', 'current', 'upcoming'])
    expect(at(state({ mode: 'FINISHED', cursor: 2 }))).toEqual(['passed', 'passed', 'passed'])
  })

  it('finds where the plan first turns red', () => {
    const flat = flattenManeuvers(tree)
    const summary = (fuel: number | null, dv: number | null) =>
      ({ totals, feasible: false, fuelExceededAtManeuverId: fuel, deltaVExceededAtManeuverId: dv }) as SummaryResponse
    expect(redFrom(summary(102, 101), flat)).toBe(1)
    expect(redFrom(summary(null, null), flat)).toBe(Infinity)
  })

  it('collects incident maneuvers and ignores incidents without one', () => {
    const incident = (maneuverId: number | null) =>
      ({ id: 'x', severity: 'INFO', message: 'm', maneuverId, effect: { fuelLossKg: 0, deltaVLossMps: 0 } }) as SimulationState['incidents'][number]
    expect([...incidentIds(state({ incidents: [incident(100), incident(null)] }))]).toEqual([100])
  })
})

describe('describeEvent', () => {
  it('uses names from the tree and falls back to ids', () => {
    expect(describeEvent('MANEUVER_STARTED', { maneuverId: 100 }, tree)).toBe('Started "Ascent"')
    expect(describeEvent('MANEUVER_STARTED', { maneuverId: 7 })).toBe('Started maneuver 7')
    expect(describeEvent('BUDGET_EXCEEDED', { maneuverId: 101, resource: 'FUEL' }, tree)).toBe('Fuel budget exceeded at "Circularize"')
    expect(describeEvent('INCIDENT', { severity: 'CRITICAL', message: 'Engine failure' })).toBe('[CRITICAL] Engine failure')
    expect(describeEvent('MISSION_ABORTED', { reason: 'Engine failure' })).toBe('Mission aborted: Engine failure')
  })
})

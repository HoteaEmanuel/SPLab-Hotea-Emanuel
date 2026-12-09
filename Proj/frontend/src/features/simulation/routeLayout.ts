import type { Location, SimulationState, TreeNode } from '@/api/types'
import type { FlatManeuver } from '../plan/tree'

export interface Point {
  x: number
  y: number
}
export interface MapBody extends Point {
  code: string
  label: string
  r: number
}
export interface MapOrbit extends Point {
  code: string
  label: string
  r: number
  point: Point
}
export interface MapMarker extends Point {
  maneuverId: number
  index: number
}
export interface MapRoute {
  phaseId: number
  from: Point
  to: Point
  markers: MapMarker[]
}
export interface RouteLayout {
  width: number
  height: number
  bodies: MapBody[]
  orbits: MapOrbit[]
  routes: MapRoute[]
}

export const MAP_WIDTH = 640
export const MAP_HEIGHT = 170
const BODY_R = 15
const lerp = (a: Point, b: Point, t: number): Point => ({ x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t })

// Draws only the places the mission uses. Bodies sit on one line in the order they first appear, orbits are rings
// around their body (the stored data has no coordinates, the catalog's kind and parent are enough).
export function buildLayout(tree: TreeNode, locations: Location[]): RouteLayout {
  const byCode = new Map(locations.map((l) => [l.code, l]))
  const phases = tree.children.filter((p) => p.type === 'PHASE')
  const used = phases.flatMap((p) => [String(p.data.from), String(p.data.to)]).filter((c) => byCode.has(c))
  const bodyCode = (code: string) => {
    const l = byCode.get(code)!
    return l.kind === 'BODY' ? l.code : (l.parent ?? l.code)
  }

  const bodyCodes = [...new Set(used.map(bodyCode))]
  const gap = bodyCodes.length > 1 ? (MAP_WIDTH - 160) / (bodyCodes.length - 1) : 0
  const bodies: MapBody[] = bodyCodes.map((code, i) => ({
    code,
    label: byCode.get(code)!.label,
    x: bodyCodes.length > 1 ? 80 + i * gap : MAP_WIDTH / 2,
    y: MAP_HEIGHT / 2 - 10,
    r: BODY_R,
  }))

  // Orbit points face the neighbour they are reached from: the first body's orbits on its right, others on their left.
  const orbitCodes = [...new Set(used.filter((c) => byCode.get(c)!.kind === 'ORBIT'))]
  const orbits: MapOrbit[] = orbitCodes.map((code) => {
    const body = bodies.find((b) => b.code === bodyCode(code))!
    const siblings = orbitCodes.filter((c) => bodyCode(c) === body.code)
    const r = 36 + siblings.indexOf(code) * 18
    const side = bodies[0] === body && bodies.length > 1 ? 1 : -1
    return { code, label: byCode.get(code)!.label, x: body.x, y: body.y, r, point: { x: body.x + side * r, y: body.y } }
  })

  const pointOf = (code: string): Point =>
    orbits.find((o) => o.code === code)?.point ?? bodies.find((b) => b.code === code) ?? { x: MAP_WIDTH / 2, y: MAP_HEIGHT / 2 }

  let index = 0
  const routes: MapRoute[] = phases.map((phase) => {
    const from = pointOf(String(phase.data.from))
    const to = pointOf(String(phase.data.to))
    const maneuvers = phase.children.filter((c) => c.type === 'MANEUVER')
    const markers = maneuvers.map((m, k) => ({
      maneuverId: m.id,
      index: index++,
      ...lerp(from, to, (k + 1) / maneuvers.length),
    }))
    return { phaseId: phase.id, from, to, markers }
  })

  return { width: MAP_WIDTH, height: MAP_HEIGHT, bodies, orbits, routes }
}

// Where the craft is: the start of the plan before the run, the marker of the current maneuver while it runs.
export function craftPoint(layout: RouteLayout, maneuvers: FlatManeuver[], state: SimulationState): Point | null {
  const first = layout.routes[0]
  if (!first) return null
  if (state.mode === 'IDLE' || state.cursor < 0) return first.from
  const index = state.mode === 'FINISHED' ? maneuvers.length - 1 : state.cursor
  for (const route of layout.routes) {
    const marker = route.markers.find((m) => m.index === index)
    if (marker) return marker
  }
  return first.from
}

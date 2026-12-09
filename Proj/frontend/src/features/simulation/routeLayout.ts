import type { Location, SimulationState, TreeNode } from '@/api/types'
import type { FlatManeuver } from '../plan/tree'
import { BODY_SCALE, DEFAULT_SCALE } from './art/bodies'

export interface Point {
  x: number
  y: number
}
export interface MapBody extends Point {
  code: string
  label: string
  // radius of the visible disc
  r: number
  // where the name goes: under the body and its outermost orbit ring
  labelY: number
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
export interface CraftPlace extends Point {
  // direction of travel in degrees, 0 = to the right
  angle: number
}

export const MAP_WIDTH = 640
export const MAP_HEIGHT = 260
const EARTH_R = 34
const RING_GAP = 16
const SURFACE_GAP = 4
const MARGIN = 100
const CENTER_Y = 112

const lerp = (a: Point, b: Point, t: number): Point => ({ x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t })
const towards = (a: Point, b: Point, distance: number): Point => {
  const length = Math.hypot(b.x - a.x, b.y - a.y)
  return length === 0 ? a : lerp(a, b, distance / length)
}
const headingOf = (route: MapRoute) => (Math.atan2(route.to.y - route.from.y, route.to.x - route.from.x) * 180) / Math.PI

// Draws only the places the mission uses, so an Earth to Mars mission shows Earth and Mars and nothing else.
// Bodies sit on one line in the order they first appear, orbits are rings around their body (the stored data
// has no coordinates, the catalog's kind and parent are enough).
export function buildLayout(tree: TreeNode, locations: Location[]): RouteLayout {
  const byCode = new Map(locations.map((l) => [l.code, l]))
  const phases = tree.children.filter((p) => p.type === 'PHASE')
  const used = phases.flatMap((p) => [String(p.data.from), String(p.data.to)]).filter((c) => byCode.has(c))
  const bodyCode = (code: string) => {
    const l = byCode.get(code)!
    return l.kind === 'BODY' ? l.code : (l.parent ?? l.code)
  }

  const bodyCodes = [...new Set(used.map(bodyCode))]
  const orbitCodes = [...new Set(used.filter((c) => byCode.get(c)!.kind === 'ORBIT'))]
  const gap = bodyCodes.length > 1 ? (MAP_WIDTH - 2 * MARGIN) / (bodyCodes.length - 1) : 0
  const radiusOf = (code: string) => EARTH_R * (BODY_SCALE[code] ?? DEFAULT_SCALE)

  const bodies: MapBody[] = bodyCodes.map((code, i) => {
    const r = radiusOf(code)
    const rings = orbitCodes.filter((c) => bodyCode(c) === code).length
    const outer = rings === 0 ? r : r + RING_GAP + (rings - 1) * RING_GAP
    return {
      code,
      label: byCode.get(code)!.label,
      x: bodyCodes.length > 1 ? MARGIN + i * gap : MAP_WIDTH / 2,
      y: CENTER_Y,
      r,
      labelY: CENTER_Y + outer + 16 + rings * 14,
    }
  })

  // Orbit points face the neighbour they are reached from: the first body's orbits on its right, others on their left.
  const orbits: MapOrbit[] = orbitCodes.map((code) => {
    const body = bodies.find((b) => b.code === bodyCode(code))!
    const siblings = orbitCodes.filter((c) => bodyCode(c) === body.code)
    const r = body.r + RING_GAP + siblings.indexOf(code) * RING_GAP
    const side = bodies[0] === body && bodies.length > 1 ? 1 : -1
    return { code, label: byCode.get(code)!.label, x: body.x, y: body.y, r, point: { x: body.x + side * r, y: body.y } }
  })

  const centerOf = (code: string): Point =>
    orbits.find((o) => o.code === code)?.point ?? bodies.find((b) => b.code === code) ?? { x: MAP_WIDTH / 2, y: MAP_HEIGHT / 2 }
  // A route to or from a body itself starts and ends on its surface, not in its centre.
  const endpoint = (code: string, other: Point): Point => {
    const body = bodies.find((b) => b.code === code)
    return body ? towards(body, other, body.r + SURFACE_GAP) : centerOf(code)
  }

  let index = 0
  const routes: MapRoute[] = phases.map((phase) => {
    const fromCode = String(phase.data.from)
    const toCode = String(phase.data.to)
    const from = endpoint(fromCode, centerOf(toCode))
    const to = endpoint(toCode, centerOf(fromCode))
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

// Where the craft is and which way it points: the start of the plan before the run, the marker of the
// current maneuver while it runs, facing along that maneuver's route.
export function craftPlace(layout: RouteLayout, maneuvers: FlatManeuver[], state: SimulationState): CraftPlace | null {
  const first = layout.routes[0]
  if (!first) return null
  if (state.mode === 'IDLE' || state.cursor < 0) return { ...first.from, angle: headingOf(first) }
  const index = state.mode === 'FINISHED' ? maneuvers.length - 1 : state.cursor
  for (const route of layout.routes) {
    const marker = route.markers.find((m) => m.index === index)
    if (marker) return { x: marker.x, y: marker.y, angle: headingOf(route) }
  }
  return { ...first.from, angle: headingOf(first) }
}

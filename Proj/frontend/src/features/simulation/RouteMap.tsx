import type { SimulationState, TreeNode } from '@/api/types'
import { flattenManeuvers } from '../plan/tree'
import { useLocations } from '../plan/queries/useLocations'
import { buildLayout, craftPoint } from './routeLayout'
import { stripStatus } from './strip'

interface Props {
  tree: TreeNode
  state: SimulationState
  redFrom: number
}

// The mission as a map: places from the location catalog, each phase a route, each maneuver a marker,
// and the craft moving to the current maneuver. It only reads the plan and the run state.
export function RouteMap({ tree, state, redFrom }: Props) {
  const { data: locations } = useLocations()
  if (!locations) return null
  const layout = buildLayout(tree, locations)
  if (layout.routes.length === 0) return null

  const maneuvers = flattenManeuvers(tree)
  const craft = craftPoint(layout, maneuvers, state)

  return (
    <svg viewBox={`0 0 ${layout.width} ${layout.height}`} role="img" aria-label="Mission route map" className="w-full rounded-md bg-paper-2">
      {layout.orbits.map((o) => (
        <g key={o.code}>
          <circle cx={o.x} cy={o.y} r={o.r} fill="none" strokeDasharray="3 4" className="stroke-rule-hover" />
          <circle cx={o.point.x} cy={o.point.y} r={3} className="fill-ink-3" />
          <text x={o.point.x} y={o.y + o.r + 14} textAnchor="middle" className="fill-ink-3 text-[10px]">
            {o.label}
          </text>
        </g>
      ))}
      {layout.routes.map((route) => (
        <line key={route.phaseId} x1={route.from.x} y1={route.from.y} x2={route.to.x} y2={route.to.y} strokeWidth={2} className="stroke-rule-hover" />
      ))}
      {layout.bodies.map((b) => (
        <g key={b.code}>
          <circle cx={b.x} cy={b.y} r={b.r} className="fill-cobalt-soft stroke-cobalt" strokeWidth={1.5} />
          <text x={b.x} y={b.y - b.r - 8} textAnchor="middle" className="fill-ink text-xs font-semibold">
            {b.label}
          </text>
        </g>
      ))}
      {layout.routes.flatMap((route) =>
        route.markers.map((m) => {
          const status = stripStatus(m.index, state)
          const over = m.index >= redFrom && status !== 'upcoming'
          const fill = over ? 'fill-over-ink' : status === 'passed' ? 'fill-done-ink' : status === 'current' ? 'fill-cobalt' : 'fill-ink-3'
          return <circle key={m.maneuverId} cx={m.x} cy={m.y} r={status === 'current' ? 5 : 3.5} className={fill} />
        }),
      )}
      {craft && (
        <g style={{ transform: `translate(${craft.x}px, ${craft.y}px)`, transition: 'transform 0.8s ease' }}>
          <circle r={8} className="fill-active-ink/25" />
          <circle r={4.5} className="fill-active-ink stroke-ink" strokeWidth={1} />
        </g>
      )}
    </svg>
  )
}

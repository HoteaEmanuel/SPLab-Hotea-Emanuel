import type { SummaryResponse, TreeNode } from '@/api/types'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { fmt } from '@/format'
import { findNode } from './tree'

function Gauge({ label, used, budget, unit }: { label: string; used: number; budget: number; unit: string }) {
  const over = used > budget
  const ratio = budget > 0 ? Math.min(1, used / budget) : 0
  // Nominal green to cyan, amber once 85% is used, red when the budget is passed.
  const warn = ratio >= 0.85
  const fill = over
    ? 'linear-gradient(90deg, #ff8a5c, #ff5d52)'
    : warn
      ? 'linear-gradient(90deg, #ffd27a, #ffb938)'
      : 'linear-gradient(90deg, #3fe0a5, #4fd1ff)'
  const glow = over ? 'rgba(255,93,82,0.5)' : warn ? 'rgba(255,185,56,0.45)' : 'rgba(79,209,255,0.4)'
  return (
    <div className="grid gap-1.5">
      <div className="flex items-baseline justify-between">
        <span className="text-sm text-ink-2">{label}</span>
        <span className="font-num text-lg">
          <b className={over ? 'text-over-ink' : undefined}>{fmt(used)}</b>
          <span className="text-ink-3">
            {' '}
            / {fmt(budget)} {unit}
          </span>
        </span>
      </div>
      <div className="h-2 overflow-hidden rounded-full bg-field shadow-[inset_0_1px_2px_rgba(0,0,0,0.6)] ring-1 ring-rule-2" role="presentation">
        <div className="h-full rounded-full" style={{ width: `${ratio * 100}%`, background: fill, boxShadow: `0 0 10px ${glow}` }} />
      </div>
    </div>
  )
}

export function SummaryCard({ tree, summary }: { tree: TreeNode; summary: SummaryResponse }) {
  const capacity = Number(tree.data.fuelCapacityKg)
  const budget = Number(tree.data.deltaVBudgetMps)
  const nameOf = (id: number) => findNode(tree, 'MANEUVER', id)?.name ?? `maneuver ${id}`

  return (
    <Card>
      <CardHeader className="flex-row items-center justify-between">
        <CardTitle>Summary</CardTitle>
        {summary.feasible ? (
          <Badge className="lamp bg-done-soft text-done-ink">Feasible</Badge>
        ) : (
          <Badge className="lamp bg-over-soft text-over-ink">Not feasible</Badge>
        )}
      </CardHeader>
      <CardContent className="grid gap-4">
        <Gauge label="Fuel" used={summary.totals.fuelKg} budget={capacity} unit="kg" />
        <Gauge label="Delta-v" used={summary.totals.deltaVMps} budget={budget} unit="m/s" />
        <p className="text-sm text-ink-3">
          Total duration: <b className="font-num text-base text-ink">{fmt(summary.totals.durationHours)}</b> h
        </p>
        {summary.fuelExceededAtManeuverId !== null && (
          <p className="text-sm text-over-ink">Fuel budget passed at {nameOf(summary.fuelExceededAtManeuverId)}</p>
        )}
        {summary.deltaVExceededAtManeuverId !== null && (
          <p className="text-sm text-over-ink">Delta-v budget passed at {nameOf(summary.deltaVExceededAtManeuverId)}</p>
        )}
      </CardContent>
    </Card>
  )
}

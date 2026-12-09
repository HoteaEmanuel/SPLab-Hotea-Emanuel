import { useState, type ReactNode } from 'react'
import type { PhaseStatus, TreeNode } from '@/api/types'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { fmt } from '@/format'
import { useUiStore, type OpenForm } from '@/store/ui'
import { AddItemForm } from './AddItemForm'
import { AddManeuverForm } from './AddManeuverForm'
import { AddPhaseForm } from './AddPhaseForm'
import { describeNode } from './describeNode'
import { useLocations } from './queries/useLocations'
import { useEditLock } from './useEditLock'

const statusStyle: Record<PhaseStatus, string> = {
  PLANNED: 'bg-paper-2 text-ink-2',
  ACTIVE: 'bg-active-soft text-active-ink',
  COMPLETED: 'bg-done-soft text-done-ink',
}

interface TreeViewProps {
  missionId: number
  tree: TreeNode
  // While a run is under way the displayed status of each phase comes from the simulation, keyed by phase id.
  phaseStatus?: Record<string, PhaseStatus>
}

function Totals({ node }: { node: TreeNode }) {
  const { fuelKg, deltaVMps, durationHours } = node.totals
  return (
    <span className="ml-auto flex gap-3 font-num text-sm whitespace-nowrap text-ink-3">
      <span>{fmt(fuelKg)} kg</span>
      <span>{fmt(deltaVMps)} m/s</span>
      <span>{fmt(durationHours)} h</span>
    </span>
  )
}

interface Toggle {
  open: boolean
  onToggle: () => void
  label: string
}

// A tree row: an optional chevron that expands or collapses the children, and the button that selects the node.
function Row({ node, depth, toggle, children }: { node: TreeNode; depth: number; toggle?: Toggle; children: ReactNode }) {
  const selected = useUiStore((s) => s.selectedNode)
  const select = useUiStore((s) => s.selectNode)
  const isSelected = selected?.type === node.type && selected.id === node.id

  return (
    <div
      data-selected={isSelected}
      style={{ paddingLeft: `${depth * 16}px` }}
      className="flex items-start rounded-md hover:bg-paper-2 data-[selected=true]:bg-cobalt-soft"
    >
      {toggle ? (
        <button
          type="button"
          aria-expanded={toggle.open}
          aria-label={`${toggle.open ? 'Collapse' : 'Expand'} ${toggle.label}`}
          onClick={toggle.onToggle}
          className="flex h-9 w-7 shrink-0 items-center justify-center rounded-md text-ink-3 hover:text-ink"
        >
          <span aria-hidden="true" className={`transition-transform ${toggle.open ? 'rotate-90' : ''}`}>
            ▸
          </span>
        </button>
      ) : (
        <span className="w-7 shrink-0" />
      )}
      <button
        type="button"
        onClick={() => select({ type: node.type, id: node.id })}
        className="flex min-w-0 flex-1 flex-wrap items-center gap-x-2 gap-y-0.5 py-1.5 pr-2 text-left"
      >
        {children}
      </button>
    </div>
  )
}

// "+ Add ..." button that opens its inline form (only one form is open at a time), or the form itself.
function AddSlot({
  form,
  label,
  depth,
  locked,
  children,
}: {
  form: OpenForm
  label: string
  depth: number
  locked: boolean
  children: ReactNode
}) {
  const open = useUiStore((s) => s.openForm)
  const openAddForm = useUiStore((s) => s.openAddForm)
  const isOpen = open?.kind === form.kind && open.parentId === form.parentId

  return (
    <div style={{ paddingLeft: `${depth * 16 + 28}px` }} className="py-1">
      {isOpen ? (
        children
      ) : (
        <Button
          size="sm"
          variant="outline"
          disabled={locked}
          onClick={() => openAddForm(form)}
          className="border-dashed border-cobalt/60 text-cobalt-ink hover:border-cobalt hover:bg-cobalt-soft"
        >
          + Add {label}
        </Button>
      )}
    </div>
  )
}

const plural = (n: number, word: string) => `${n} ${word}${n === 1 ? '' : 's'}`

export function TreeView({ missionId, tree, phaseStatus }: TreeViewProps) {
  const { data: locations } = useLocations()
  const lock = useEditLock(missionId)
  const label = (code: unknown) => locations?.find((l) => l.code === code)?.label ?? String(code)

  // Phases start expanded (their maneuvers show) and maneuvers start collapsed (their items are hidden).
  // Only what the user toggled is stored, keyed by type:id, so reloads and new nodes keep their defaults.
  const [overrides, setOverrides] = useState<Record<string, boolean>>({})
  const isOpen = (key: string, byDefault: boolean) => overrides[key] ?? byDefault
  const toggleKey = (key: string, byDefault: boolean) =>
    setOverrides((current) => ({ ...current, [key]: !(current[key] ?? byDefault) }))
  const setAll = (open: boolean) =>
    setOverrides(
      Object.fromEntries(
        tree.children.flatMap((phase) => [
          [`phase:${phase.id}`, open],
          ...phase.children.map((maneuver) => [`maneuver:${maneuver.id}`, open]),
        ]),
      ),
    )

  const statusOf = (phase: TreeNode) => phaseStatus?.[phase.id] ?? (phase.data.status as PhaseStatus)
  // While one phase is ACTIVE it is the focus: it gets a frame and the others fade (full strength on hover).
  const hasActive = tree.children.some((phase) => statusOf(phase) === 'ACTIVE')

  const openForm = useUiStore((s) => s.openForm)
  const openAddForm = useUiStore((s) => s.openAddForm)
  const phaseFormOpen = openForm?.kind === 'phase'

  return (
    <div className="grid gap-1">
      <div className="flex items-center gap-1 pb-1">
        {tree.children.length > 0 && (
          <>
            <Button size="sm" variant="ghost" onClick={() => setAll(true)}>
              Expand all
            </Button>
            <Button size="sm" variant="ghost" onClick={() => setAll(false)}>
              Collapse all
            </Button>
          </>
        )}
        <Button
          size="sm"
          className="ml-auto"
          disabled={lock.locked || phaseFormOpen}
          onClick={() => openAddForm({ kind: 'phase', parentId: missionId })}
        >
          + Add phase
        </Button>
      </div>
      {phaseFormOpen && <AddPhaseForm missionId={missionId} />}
      {tree.children.length === 0 && <p className="py-2 text-ink-3">No phases yet. Add the first phase to start planning.</p>}
      <ul className="grid gap-1">
        {tree.children.map((phase) => {
          const status = statusOf(phase)
          const focus = status === 'ACTIVE' ? 'rounded-lg bg-active-soft/30 ring-1 ring-active-ink/50' : ''
          const faded = hasActive && status !== 'ACTIVE' ? 'opacity-45 hover:opacity-100 focus-within:opacity-100' : ''
          const phaseKey = `phase:${phase.id}`
          const phaseOpen = isOpen(phaseKey, true)
          return (
            <li key={phase.id} className={`transition-opacity ${focus} ${faded}`}>
              <Row
                node={phase}
                depth={0}
                toggle={{ open: phaseOpen, onToggle: () => toggleKey(phaseKey, true), label: phase.name }}
              >
                <b className="font-num text-lg">{phase.name}</b>
                <span className="text-sm text-ink-3">
                  {label(phase.data.from)} → {label(phase.data.to)}
                </span>
                <Badge className={`lamp ${statusStyle[status]}`}>{status}</Badge>
                {!phaseOpen && <span className="text-sm text-ink-3">{plural(phase.childCount, 'maneuver')}</span>}
                <Totals node={phase} />
              </Row>
              {phaseOpen && (
                <>
                  <ul>
                    {phase.children.map((maneuver) => {
                      const maneuverKey = `maneuver:${maneuver.id}`
                      const maneuverOpen = isOpen(maneuverKey, false)
                      return (
                        <li key={maneuver.id}>
                          <Row
                            node={maneuver}
                            depth={1}
                            toggle={{
                              open: maneuverOpen,
                              onToggle: () => toggleKey(maneuverKey, false),
                              label: maneuver.name,
                            }}
                          >
                            <span className="font-medium">{maneuver.name}</span>
                            {!maneuverOpen && <span className="text-sm text-ink-3">{plural(maneuver.childCount, 'item')}</span>}
                            <Totals node={maneuver} />
                          </Row>
                          {maneuverOpen && (
                            <>
                              <ul>
                                {maneuver.children.map((item) => (
                                  <li key={`${item.type}:${item.id}`}>
                                    <Row node={item} depth={2}>
                                      <span className="text-sm text-ink-2">{describeNode(item)}</span>
                                    </Row>
                                  </li>
                                ))}
                              </ul>
                              <AddSlot form={{ kind: 'item', parentId: maneuver.id }} label="item" depth={2} locked={lock.locked}>
                                <AddItemForm missionId={missionId} maneuverId={maneuver.id} />
                              </AddSlot>
                            </>
                          )}
                        </li>
                      )
                    })}
                  </ul>
                  <AddSlot form={{ kind: 'maneuver', parentId: phase.id }} label="maneuver" depth={1} locked={lock.locked}>
                    <AddManeuverForm missionId={missionId} phaseId={phase.id} />
                  </AddSlot>
                </>
              )}
            </li>
          )
        })}
      </ul>
      {lock.hint && <p className="text-sm text-active-ink">{lock.hint}</p>}
    </div>
  )
}

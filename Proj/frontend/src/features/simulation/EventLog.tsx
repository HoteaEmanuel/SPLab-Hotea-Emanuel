import type { TreeNode } from '@/api/types'
import { useUiStore } from '@/store/ui'
import { describeEvent } from './describeEvent'

const severityStyle: Record<string, string> = {
  INFO: 'text-ink-2',
  WARNING: 'text-active-ink',
  CRITICAL: 'text-over-ink',
}

// Newest first. Incidents are coloured by severity, budget and abort events as problems.
export function EventLog({ tree }: { tree: TreeNode }) {
  const log = useUiStore((s) => s.eventLog)
  const entries = [...log].reverse()

  return (
    <div className="grid gap-1">
      <h3 className="text-xs font-semibold tracking-wide text-ink-3 uppercase">Event log</h3>
      {entries.length === 0 ? (
        <p className="text-sm text-ink-3">Events appear here while the mission runs.</p>
      ) : (
        <ol className="max-h-56 overflow-y-auto rounded-md bg-paper-2 p-2 text-sm">
          {entries.map((entry) => {
            const tone =
              entry.name === 'INCIDENT'
                ? severityStyle[String(entry.data.severity)]
                : entry.name === 'BUDGET_EXCEEDED' || entry.name === 'MISSION_ABORTED'
                  ? 'text-over-ink'
                  : 'text-ink-2'
            return (
              <li key={`${entry.at}-${entry.name}-${String(entry.data.maneuverId ?? entry.data.phaseId ?? entry.data.id ?? '')}`} className={tone}>
                <span className="mr-2 font-num text-ink-3">{new Date(entry.at).toLocaleTimeString()}</span>
                {describeEvent(entry.name, entry.data, tree)}
              </li>
            )
          })}
        </ol>
      )}
    </div>
  )
}

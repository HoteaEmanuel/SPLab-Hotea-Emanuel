import { Button } from '@/components/ui/button'
import { useUndo } from './mutations/useUndo'
import { useRedo } from './mutations/useRedo'
import { useHistory } from './queries/useHistory'
import { useEditLock } from './useEditLock'

// The tooltip names the step the button would undo or redo (the newest description first).
export function UndoRedoBar({ missionId }: { missionId: number }) {
  const { data: history } = useHistory(missionId)
  const undo = useUndo(missionId)
  const redo = useRedo(missionId)
  const lock = useEditLock(missionId)

  const nextUndo = history?.undo[0]
  const nextRedo = history?.redo[0]

  return (
    <div className="flex gap-2">
      <Button size="sm" variant="outline" disabled={!nextUndo || lock.locked} title={nextUndo ?? 'Nothing to undo'} onClick={() => undo.mutate()}>
        Undo
      </Button>
      <Button size="sm" variant="outline" disabled={!nextRedo || lock.locked} title={nextRedo ?? 'Nothing to redo'} onClick={() => redo.mutate()}>
        Redo
      </Button>
    </div>
  )
}

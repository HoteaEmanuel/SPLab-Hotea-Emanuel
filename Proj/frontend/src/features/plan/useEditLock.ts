import { useIsMutating } from '@tanstack/react-query'
import { useSimulation } from '../simulation/queries/useSimulation'
import { editKey } from './mutations/editKey'

export interface EditLock {
  locked: boolean
  hint: string | null
}

// Edit buttons are disabled while any edit of this mission is in flight (closes the double-click race)
// and while a simulation run is under way (the server refuses edits then, with a 409).
export function useEditLock(missionId: number): EditLock {
  const inFlight = useIsMutating({ mutationKey: editKey(missionId) })
  const { data: state } = useSimulation(missionId)
  const underWay = state !== undefined && state.mode !== 'IDLE'
  return {
    locked: inFlight > 0 || underWay,
    hint: underWay ? 'Stop and reset the mission before editing' : null,
  }
}

import { useMutation, useQueryClient } from '@tanstack/react-query'
import { addManeuver } from '@/api/editing'
import type { ManeuverInput } from '../schemas'
import { editKey, refreshPlan } from './editKey'

export function useAddManeuver(missionId: number, phaseId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: editKey(missionId),
    mutationFn: (input: ManeuverInput) => addManeuver(phaseId, input),
    onSuccess: () => refreshPlan(queryClient, missionId),
  })
}

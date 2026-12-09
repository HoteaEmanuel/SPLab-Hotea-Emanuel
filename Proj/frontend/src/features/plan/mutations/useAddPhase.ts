import { useMutation, useQueryClient } from '@tanstack/react-query'
import { addPhase } from '@/api/editing'
import type { PhaseInput } from '../schemas'
import { editKey, refreshPlan } from './editKey'

// A rejected add is shown by its own form (mutation.error).
export function useAddPhase(missionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: editKey(missionId),
    mutationFn: (input: PhaseInput) => addPhase(missionId, input),
    onSuccess: () => refreshPlan(queryClient, missionId),
  })
}

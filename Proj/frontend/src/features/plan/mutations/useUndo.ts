import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import { undo } from '@/api/editing'
import { editKey, refreshPlan } from './editKey'

export function useUndo(missionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: editKey(missionId),
    mutationFn: () => undo(missionId),
    onSuccess: () => refreshPlan(queryClient, missionId),
    onError: reportError,
  })
}

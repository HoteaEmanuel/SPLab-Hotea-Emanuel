import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import { redo } from '@/api/editing'
import { editKey, refreshPlan } from './editKey'

export function useRedo(missionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: editKey(missionId),
    mutationFn: () => redo(missionId),
    onSuccess: () => refreshPlan(queryClient, missionId),
    onError: reportError,
  })
}

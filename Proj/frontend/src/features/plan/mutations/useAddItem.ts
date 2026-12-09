import { useMutation, useQueryClient } from '@tanstack/react-query'
import { addItem } from '@/api/editing'
import { toItemRequest, type ItemInput } from '../schemas'
import { editKey, refreshPlan } from './editKey'

export function useAddItem(missionId: number, maneuverId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: editKey(missionId),
    mutationFn: (input: ItemInput) => addItem(maneuverId, toItemRequest(input)),
    onSuccess: () => refreshPlan(queryClient, missionId),
  })
}

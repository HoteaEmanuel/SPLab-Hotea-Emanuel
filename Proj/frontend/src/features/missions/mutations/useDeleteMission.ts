import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import { deleteMission } from '@/api/missions'
import { keys } from '@/queryKeys'

export function useDeleteMission() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: deleteMission,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: keys.list }),
    onError: reportError,
  })
}

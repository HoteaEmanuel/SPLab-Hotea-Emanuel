import { useMutation, useQueryClient } from '@tanstack/react-query'
import { createMission } from '@/api/missions'
import { keys } from '@/queryKeys'

// A failed create is shown by the form itself (mutation.error), so there is no onError here.
export function useCreateMission() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: createMission,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: keys.list }),
  })
}

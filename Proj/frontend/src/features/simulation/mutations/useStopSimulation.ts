import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import { stop } from '@/api/simulation'
import { keys } from '@/queryKeys'
import { useUiStore } from '@/store/ui'
import { simulationKey } from './simulationKey'

// Stop resets the phases on the server, so everything about the mission is reloaded.
export function useStopSimulation(missionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: simulationKey(missionId),
    mutationFn: () => stop(missionId),
    onSuccess: async () => {
      useUiStore.getState().clearEventLog()
      await queryClient.invalidateQueries({ queryKey: keys.mission(missionId) })
    },
    onError: reportError,
  })
}

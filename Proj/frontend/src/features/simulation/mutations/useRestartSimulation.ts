import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import { play, stop } from '@/api/simulation'
import { keys } from '@/queryKeys'
import { useUiStore } from '@/store/ui'
import { simulationKey } from './simulationKey'

// Restart = Stop & reset, then Play from the first maneuver. The reply of Play is the new state.
export function useRestartSimulation(missionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: simulationKey(missionId),
    mutationFn: async () => {
      await stop(missionId)
      return play(missionId)
    },
    onSuccess: async (state) => {
      useUiStore.getState().clearEventLog()
      queryClient.setQueryData(keys.simulation(missionId), state)
      // Stop reset the phases on the server, so the plan data is reloaded too.
      await queryClient.invalidateQueries({ queryKey: keys.tree(missionId) })
    },
    onError: reportError,
  })
}

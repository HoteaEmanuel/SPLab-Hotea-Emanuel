import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import type { SimulationState } from '@/api/types'
import { keys } from '@/queryKeys'
import { simulationKey } from './simulationKey'

// One hook for step, back, goto, play, pause and incidents: each replies with the new state,
// which goes straight into the cache. Failures (409 and so on) go to the banner.
export function useSimulationAction<V = void>(missionId: number, action: (variables: V) => Promise<SimulationState>) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: simulationKey(missionId),
    mutationFn: action,
    onSuccess: (state) => queryClient.setQueryData(keys.simulation(missionId), state),
    onError: reportError,
  })
}

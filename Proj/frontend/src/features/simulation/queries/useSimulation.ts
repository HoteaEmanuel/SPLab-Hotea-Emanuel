import { useQuery } from '@tanstack/react-query'
import { getState } from '@/api/simulation'
import { keys } from '@/queryKeys'

// The live stream (useSimulationStream) tells the panel when to re-read this.
export const useSimulation = (missionId: number) =>
  useQuery({
    queryKey: keys.simulation(missionId),
    queryFn: () => getState(missionId),
  })

import { useMutation, useQueryClient } from '@tanstack/react-query'
import { reportError } from '@/api/client'
import { setIncidentRate } from '@/api/incidents'
import type { IncidentRate } from '@/api/types'
import { keys } from '@/queryKeys'
import { simulationKey } from './simulationKey'

export function useSetIncidentRate(missionId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationKey: simulationKey(missionId),
    mutationFn: (rate: IncidentRate) => setIncidentRate(missionId, rate),
    onSuccess: (body) => queryClient.setQueryData(keys.incidentRate(missionId), body),
    onError: reportError,
  })
}

import { useQuery } from '@tanstack/react-query'
import { getIncidentRate } from '@/api/incidents'
import { keys } from '@/queryKeys'

export const useIncidentRate = (missionId: number) =>
  useQuery({ queryKey: keys.incidentRate(missionId), queryFn: () => getIncidentRate(missionId) })

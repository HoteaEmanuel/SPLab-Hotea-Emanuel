import { useQuery } from '@tanstack/react-query'
import { getSummary } from '@/api/missions'
import { keys } from '@/queryKeys'

export const useSummary = (missionId: number) =>
  useQuery({ queryKey: keys.summary(missionId), queryFn: () => getSummary(missionId) })

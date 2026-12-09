import { useQuery } from '@tanstack/react-query'
import { getHistory } from '@/api/editing'
import { keys } from '@/queryKeys'

export const useHistory = (missionId: number) =>
  useQuery({ queryKey: keys.history(missionId), queryFn: () => getHistory(missionId) })

import { useQuery } from '@tanstack/react-query'
import { getTree } from '@/api/missions'
import { keys } from '@/queryKeys'

export const useTree = (missionId: number) =>
  useQuery({ queryKey: keys.tree(missionId), queryFn: () => getTree(missionId) })

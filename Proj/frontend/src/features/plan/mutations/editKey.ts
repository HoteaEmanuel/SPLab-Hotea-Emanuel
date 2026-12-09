import type { QueryClient } from '@tanstack/react-query'
import { keys } from '@/queryKeys'

// Every edit of one mission shares this key, so useEditLock can see that any of them is in flight.
export const editKey = (missionId: number) => ['edit', missionId] as const

// After any edit, undo or redo the tree is reloaded, never patched: a redo can recreate a node under a new id.
export function refreshPlan(queryClient: QueryClient, missionId: number) {
  return Promise.all([
    queryClient.invalidateQueries({ queryKey: keys.tree(missionId) }),
    queryClient.invalidateQueries({ queryKey: keys.summary(missionId) }),
    queryClient.invalidateQueries({ queryKey: keys.history(missionId) }),
  ])
}

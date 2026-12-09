import { useQueryClient } from '@tanstack/react-query'
import { useEffect } from 'react'
import { EVENT_NAMES, type EventName } from '@/api/types'
import { keys } from '@/queryKeys'
import { useUiStore } from '@/store/ui'

// The stream is a doorbell: every event goes to the log and makes the panel re-read GET /simulation,
// so the server stays the truth. The server only opens the stream for a run under way (409 otherwise),
// so `active` must be true only then; going back to false (Stop) closes it, which also avoids
// EventSource retrying forever against a 409.
export function useSimulationStream(missionId: number, active: boolean): void {
  const queryClient = useQueryClient()

  useEffect(() => {
    if (!active) return
    const { pushEvent, setStreamStatus } = useUiStore.getState()
    const source = new EventSource(`/api/missions/${missionId}/simulation/events`)
    const refreshState = () => queryClient.invalidateQueries({ queryKey: keys.simulation(missionId) })

    source.onopen = () => {
      setStreamStatus('open')
      // Catch up on whatever happened before the stream was connected.
      void refreshState()
    }
    source.onerror = () => {
      // CLOSED means the browser gave up (for example the server refused); CONNECTING means it is retrying.
      if (source.readyState === EventSource.CLOSED) setStreamStatus('lost')
    }

    // A browser delivers NAMED events only to listeners added per name.
    for (const name of EVENT_NAMES) {
      source.addEventListener(name, (event) => {
        let data: Record<string, unknown> = {}
        try {
          data = JSON.parse((event as MessageEvent<string>).data) as Record<string, unknown>
        } catch {
          // keep the empty payload: the log still shows that the event happened
        }
        pushEvent({ name: name as EventName, data, at: Date.now() })
        void refreshState()
        if (name === 'PLAN_CHANGED') {
          void queryClient.invalidateQueries({ queryKey: keys.tree(missionId) })
          void queryClient.invalidateQueries({ queryKey: keys.summary(missionId) })
          void queryClient.invalidateQueries({ queryKey: keys.history(missionId) })
        }
      })
    }

    return () => {
      source.close()
      setStreamStatus('closed')
    }
  }, [missionId, active, queryClient])
}

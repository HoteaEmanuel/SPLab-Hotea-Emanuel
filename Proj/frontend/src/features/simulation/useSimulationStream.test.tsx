import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderHook } from '@testing-library/react'
import type { ReactNode } from 'react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { EVENT_NAMES } from '@/api/types'
import { keys } from '@/queryKeys'
import { useUiStore } from '@/store/ui'
import { useSimulationStream } from './useSimulationStream'

class FakeEventSource {
  static CLOSED = 2
  static instances: FakeEventSource[] = []
  readyState = 1
  closed = false
  onopen: (() => void) | null = null
  onerror: (() => void) | null = null
  listeners = new Map<string, (e: MessageEvent<string>) => void>()
  url: string
  constructor(url: string) {
    this.url = url
    FakeEventSource.instances.push(this)
  }
  addEventListener(name: string, fn: (e: MessageEvent<string>) => void) {
    this.listeners.set(name, fn)
  }
  close() {
    this.closed = true
  }
  emit(name: string, data: unknown) {
    this.listeners.get(name)?.({ data: JSON.stringify(data) } as MessageEvent<string>)
  }
}

let client: QueryClient
const wrapper = ({ children }: { children: ReactNode }) => (
  <QueryClientProvider client={client}>{children}</QueryClientProvider>
)

beforeEach(() => {
  FakeEventSource.instances = []
  client = new QueryClient()
  vi.stubGlobal('EventSource', FakeEventSource)
})

describe('useSimulationStream', () => {
  it('does not open a stream while the run is not under way', () => {
    renderHook(() => useSimulationStream(1, false), { wrapper })
    expect(FakeEventSource.instances).toHaveLength(0)
  })

  it('opens the events URL and listens for every named event', () => {
    renderHook(() => useSimulationStream(1, true), { wrapper })
    const [source] = FakeEventSource.instances
    expect(source.url).toBe('/api/missions/1/simulation/events')
    expect([...source.listeners.keys()].sort()).toEqual([...EVENT_NAMES].sort())
  })

  it('logs an event and re-reads the simulation state', () => {
    const spy = vi.spyOn(client, 'invalidateQueries')
    renderHook(() => useSimulationStream(1, true), { wrapper })
    FakeEventSource.instances[0].emit('INCIDENT', { message: 'Leak' })

    expect(useUiStore.getState().eventLog.map((e) => e.name)).toEqual(['INCIDENT'])
    expect(spy).toHaveBeenCalledWith({ queryKey: keys.simulation(1) })
  })

  it('reloads the plan when the plan changed', () => {
    const spy = vi.spyOn(client, 'invalidateQueries')
    renderHook(() => useSimulationStream(1, true), { wrapper })
    FakeEventSource.instances[0].emit('PLAN_CHANGED', { missionId: 1 })

    for (const queryKey of [keys.tree(1), keys.summary(1), keys.history(1)]) {
      expect(spy).toHaveBeenCalledWith({ queryKey })
    }
  })

  it('tracks the connection status and closes on stop and unmount', () => {
    const { rerender, unmount } = renderHook(({ active }) => useSimulationStream(1, active), {
      wrapper,
      initialProps: { active: true },
    })
    const [source] = FakeEventSource.instances
    source.onopen?.()
    expect(useUiStore.getState().streamStatus).toBe('open')

    source.readyState = FakeEventSource.CLOSED
    source.onerror?.()
    expect(useUiStore.getState().streamStatus).toBe('lost')

    rerender({ active: false })
    expect(source.closed).toBe(true)

    rerender({ active: true })
    const second = FakeEventSource.instances[1]
    unmount()
    expect(second.closed).toBe(true)
  })
})

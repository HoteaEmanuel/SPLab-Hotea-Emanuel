import { create } from 'zustand'
import type { EventName, NodeKey } from '../api/types'

// UI-only state. Everything fetched from the server lives in TanStack Query, never here.

export interface LogEntry {
  name: EventName
  data: Record<string, unknown>
  at: number
}

export interface OpenForm {
  kind: 'phase' | 'maneuver' | 'item'
  parentId: number
}

export type StreamStatus = 'closed' | 'open' | 'lost'

const LOG_LIMIT = 200

interface UiState {
  selectedNode: NodeKey | null
  selectNode: (node: NodeKey | null) => void

  openForm: OpenForm | null
  openAddForm: (form: OpenForm) => void
  closeForm: () => void

  notice: string | null
  setNotice: (message: string | null) => void

  eventLog: LogEntry[]
  pushEvent: (entry: LogEntry) => void
  clearEventLog: () => void

  streamStatus: StreamStatus
  setStreamStatus: (status: StreamStatus) => void
}

export const useUiStore = create<UiState>()((set) => ({
  selectedNode: null,
  selectNode: (selectedNode) => set({ selectedNode }),

  openForm: null,
  openAddForm: (openForm) => set({ openForm }),
  closeForm: () => set({ openForm: null }),

  notice: null,
  setNotice: (notice) => set({ notice }),

  eventLog: [],
  pushEvent: (entry) => set((state) => ({ eventLog: [...state.eventLog, entry].slice(-LOG_LIMIT) })),
  clearEventLog: () => set({ eventLog: [] }),

  streamStatus: 'closed',
  setStreamStatus: (streamStatus) => set({ streamStatus }),
}))

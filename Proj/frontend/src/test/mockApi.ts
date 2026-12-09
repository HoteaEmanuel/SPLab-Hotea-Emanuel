import { vi } from 'vitest'

export interface MockResponse {
  status?: number
  body?: unknown
}

export interface RecordedCall {
  method: string
  path: string
  body: unknown
}

type Handler = MockResponse | ((request: { body: unknown }) => MockResponse | Promise<MockResponse>)

// Replaces fetch with a tiny router. Keys look like "GET /api/missions" (path including any query string).
// A handler may be a function (to answer differently per call, or to delay the answer with a promise).
export function mockApi(routes: Record<string, Handler>) {
  const calls: RecordedCall[] = []

  vi.stubGlobal(
    'fetch',
    vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      const method = init?.method ?? 'GET'
      const path = String(input)
      const body = typeof init?.body === 'string' ? JSON.parse(init.body) : undefined
      calls.push({ method, path, body })

      const handler = routes[`${method} ${path}`]
      if (!handler) {
        console.error(`mockApi: no mock for ${method} ${path}`)
        throw new Error(`mockApi: no mock for ${method} ${path}`)
      }

      const { status = 200, body: payload } = typeof handler === 'function' ? await handler({ body }) : handler
      if (payload === undefined || status === 204) return new Response(null, { status })
      return new Response(JSON.stringify(payload), { status, headers: { 'Content-Type': 'application/json' } })
    }),
  )

  return { calls }
}

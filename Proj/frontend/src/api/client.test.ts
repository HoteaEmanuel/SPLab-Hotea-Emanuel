import { afterEach, describe, expect, it, vi } from 'vitest'
import { useUiStore } from '../store/ui'
import { api, ApiError, reportError } from './client'

function stubFetch(outcome: Response | Error) {
  const fetchMock = vi.fn(async (_input: RequestInfo | URL, _init?: RequestInit) => {
    if (outcome instanceof Error) throw outcome
    return outcome
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })

afterEach(() => {
  vi.unstubAllGlobals()
  useUiStore.setState({ notice: null })
})

describe('api client', () => {
  it('returns the parsed body on 200', async () => {
    stubFetch(json(200, [{ id: 1, name: 'Lunar Landing' }]))

    await expect(api.get('/api/missions')).resolves.toEqual([{ id: 1, name: 'Lunar Landing' }])
  })

  it('resolves undefined on 204', async () => {
    stubFetch(new Response(null, { status: 204 }))

    await expect(api.post('/api/missions/1/undo')).resolves.toBeUndefined()
  })

  it('maps a 422 body to ApiError', async () => {
    stubFetch(
      json(422, {
        status: 422,
        error: 'Unprocessable Entity',
        message: 'Fuel budget exceeded: 1100.0 kg of 1000.0 kg',
        rule: 'BudgetHandler',
      }),
    )

    const failure = api.post('/api/maneuvers/3/items', { type: 'fuel', params: { kg: 1100 } })

    await expect(failure).rejects.toBeInstanceOf(ApiError)
    await expect(failure).rejects.toMatchObject({
      status: 422,
      message: 'Fuel budget exceeded: 1100.0 kg of 1000.0 kg',
      rule: 'BudgetHandler',
    })
  })

  it('falls back to the error field when the body has no message', async () => {
    stubFetch(json(400, { timestamp: '2026-12-08T20:00:00Z', status: 400, error: 'Bad Request', path: '/api/missions' }))

    await expect(api.post('/api/missions', {})).rejects.toMatchObject({
      status: 400,
      message: 'Bad Request',
      rule: null,
    })
  })

  it('survives a non-JSON error body', async () => {
    stubFetch(new Response('<html>Bad gateway</html>', { status: 502, headers: { 'Content-Type': 'text/html' } }))

    await expect(api.get('/api/missions')).rejects.toMatchObject({
      status: 502,
      message: 'Request failed with status 502',
      rule: null,
    })
  })

  it('reports an unreachable server', async () => {
    stubFetch(new TypeError('Failed to fetch'))

    await expect(api.get('/api/missions')).rejects.toMatchObject({
      status: 0,
      message: 'Cannot reach the server',
    })
  })

  it('post sends the body as JSON with a content-type header', async () => {
    const fetchMock = stubFetch(json(201, { id: 5 }))
    const body = { name: 'Launch', from: 'EARTH', to: 'LEO' }

    await api.post('/api/missions/1/phases', body)

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/missions/1/phases',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify(body),
        headers: expect.objectContaining({ 'Content-Type': 'application/json' }),
      }),
    )
  })

  it('del sends DELETE without a body', async () => {
    const fetchMock = stubFetch(new Response(null, { status: 204 }))

    await api.del('/api/missions/4')

    expect(fetchMock).toHaveBeenCalledWith('/api/missions/4', expect.objectContaining({ method: 'DELETE' }))
    expect(fetchMock.mock.calls[0][1]).not.toHaveProperty('body')
  })
})

describe('reportError', () => {
  it('puts the message of an error in the store notice', () => {
    reportError(new ApiError(409, 'Reset the mission before editing', null))

    expect(useUiStore.getState().notice).toBe('Reset the mission before editing')
  })

  it('uses a generic text for anything that is not an error', () => {
    reportError('boom')

    expect(useUiStore.getState().notice).toBe('Something went wrong')
  })
})

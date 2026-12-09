import { useUiStore } from '../store/ui'

export class ApiError extends Error {
  status: number
  rule: string | null

  constructor(status: number, message: string, rule: string | null = null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.rule = rule
  }
}

interface ErrorBody {
  message?: unknown
  error?: unknown
  rule?: unknown
}

const text = (value: unknown): string | null => (typeof value === 'string' && value !== '' ? value : null)

// Our handler sends {status, error, message, rule}; Spring's own 400 has no message; a proxy error may not be JSON at all.
async function toApiError(response: Response): Promise<ApiError> {
  const fallback = `Request failed with status ${response.status}`
  try {
    const body = (await response.json()) as ErrorBody
    return new ApiError(response.status, text(body.message) ?? text(body.error) ?? fallback, text(body.rule))
  } catch {
    return new ApiError(response.status, fallback)
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const init: RequestInit = { method }
  if (body !== undefined) {
    init.headers = { 'Content-Type': 'application/json' }
    init.body = JSON.stringify(body)
  }

  let response: Response
  try {
    response = await fetch(path, init)
  } catch {
    throw new ApiError(0, 'Cannot reach the server')
  }

  if (!response.ok) throw await toApiError(response)

  const content = await response.text()
  return (content === '' ? undefined : JSON.parse(content)) as T
}

export const api = {
  get: <T>(path: string) => request<T>('GET', path),
  post: <T = void>(path: string, body?: unknown) => request<T>('POST', path, body),
  put: <T = void>(path: string, body?: unknown) => request<T>('PUT', path, body),
  del: (path: string) => request<void>('DELETE', path),
}

// For failures that have no form of their own: the message goes to the banner.
export function reportError(error: unknown): void {
  useUiStore.getState().setNotice(error instanceof Error ? error.message : 'Something went wrong')
}

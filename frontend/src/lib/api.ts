export class ApiError extends Error {
  status: number
  fields: Record<string, string>
  constructor(status: number, message: string, fields: Record<string, string>) {
    super(message)
    this.status = status
    this.fields = fields
  }
}

// Извиква се, когато сесията изтече.
let onLoggedOut = () => {}
export const setLoggedOutHandler = (handler: () => void) => { onLoggedOut = handler }

const csrf = () => decodeURIComponent(document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1] ?? '')

// Единственото място, през което минават заявките към сървъра.
export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const headers: Record<string, string> = {}
  if (method !== 'GET') headers['X-XSRF-TOKEN'] = csrf()
  const form = body instanceof FormData
  if (body !== undefined && !form) headers['Content-Type'] = 'application/json'
  let response: Response
  try {
    response = await fetch(`/api${path}`, { method, headers, body: form ? body : body === undefined ? undefined : JSON.stringify(body) })
  } catch {
    throw new ApiError(0, 'Няма връзка със сървъра.', {})
  }
  if (response.ok) return (response.status === 204 ? undefined : await response.json()) as T
  const error = await response.json().catch(() => null)
  if (response.status === 401 && !path.startsWith('/auth/')) onLoggedOut()
  const fallback = response.status >= 500 ? 'Сървърът не отговаря. Опитайте след малко.' : 'Заявката не успя.'
  throw new ApiError(response.status, error?.message ?? fallback, error?.fields ?? {})
}

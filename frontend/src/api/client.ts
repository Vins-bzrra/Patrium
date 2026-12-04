import { clearSession } from '@/store/auth'

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '/api'

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function parseErrorBody(res: Response): Promise<string> {
  const text = await res.text()
  if (!text) return res.statusText
  try {
    const json = JSON.parse(text)
    if (typeof json === 'string') return json
    return json.message ?? text
  } catch {
    return text
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers)
  if (options.body && !(options.body instanceof FormData)) headers.set('Content-Type', 'application/json')

  // O token vive só no cookie httpOnly "patrium_token" (nunca acessível a JS); o navegador
  // o envia sozinho em toda chamada same-site. O backend também o renova sozinho (recria o
  // cookie) quando está perto de expirar, sem precisar de nada daqui.
  const res = await fetch(`${BASE_URL}${path}`, { ...options, headers, credentials: 'include' })

  // 401: sem sessão, token inválido ou expirado (fora da janela de renovação).
  if (res.status === 401 && !path.startsWith('/users/login')) {
    clearSession()
    window.location.href = '/login'
    throw new ApiError(401, 'Sessão expirada')
  }

  if (!res.ok) {
    throw new ApiError(res.status, await parseErrorBody(res))
  }

  if (res.status === 204) return undefined as T

  const contentType = res.headers.get('content-type') ?? ''
  if (contentType.includes('application/pdf') || contentType.includes('spreadsheetml') || contentType.includes('octet-stream')) {
    return (await res.blob()) as T
  }
  const text = await res.text()
  if (!text) return undefined as T
  try {
    return JSON.parse(text) as T
  } catch {
    return text as T
  }
}

export const api = {
  get: <T>(path: string) => request<T>(path, { method: 'GET' }),
  post: <T>(path: string, body?: unknown) => request<T>(path, { method: 'POST', body: body !== undefined ? JSON.stringify(body) : undefined }),
  put: <T>(path: string, body?: unknown) => request<T>(path, { method: 'PUT', body: body !== undefined ? JSON.stringify(body) : undefined }),
  patch: <T>(path: string, body?: unknown) => request<T>(path, { method: 'PATCH', body: body !== undefined ? JSON.stringify(body) : undefined }),
  delete: <T>(path: string) => request<T>(path, { method: 'DELETE' }),
  postForm: <T>(path: string, form: FormData) => request<T>(path, { method: 'POST', body: form }),
}

import axios, {
  type AxiosError,
  type AxiosRequestConfig,
  type InternalAxiosRequestConfig,
} from 'axios'
import type { ApiEnvelope, TokenResponse } from '@/types'

interface RetryConfig extends InternalAxiosRequestConfig {
  _retry?: boolean
}

let accessToken: string | null = null
let refreshPromise: Promise<TokenResponse | null> | null = null
let expiredHandler: (() => void) | null = null
let refreshedHandler: ((session: TokenResponse) => void) | null = null

export function setAccessToken(token: string | null) {
  accessToken = token
}

export function getAccessToken() {
  return accessToken
}

export function setAuthEventHandlers(handlers: {
  expired: () => void
  refreshed: (session: TokenResponse) => void
}) {
  expiredHandler = handlers.expired
  refreshedHandler = handlers.refreshed
}

const http = axios.create({
  baseURL: '',
  timeout: 15000,
  withCredentials: true,
})

const refreshClient = axios.create({
  baseURL: '',
  timeout: 10000,
  withCredentials: true,
})

http.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

export async function refreshAuthSession(): Promise<TokenResponse | null> {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const response = await refreshClient.post<ApiEnvelope<TokenResponse>>('/api/auth/refresh')
        if (response.data.code !== 0) return null
        const session = response.data.data
        setAccessToken(session.accessToken)
        refreshedHandler?.(session)
        return session
      } catch {
        setAccessToken(null)
        return null
      } finally {
        refreshPromise = null
      }
    })()
  }
  return refreshPromise
}

http.interceptors.response.use(
  (response) => {
    const payload = response.data as ApiEnvelope<unknown>
    if (payload && typeof payload.code === 'number') {
      if (payload.code === 0) {
        return payload.data
      }
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return response.data
  },
  async (error: AxiosError<ApiEnvelope<unknown>>) => {
    const original = error.config as RetryConfig | undefined
    const status = error.response?.status
    const isAuthEndpoint = original?.url?.startsWith('/api/auth/') ?? false

    if (status === 401 && original && !original._retry && !isAuthEndpoint) {
      original._retry = true
      const session = await refreshAuthSession()
      if (session) {
        original.headers.Authorization = `Bearer ${session.accessToken}`
        return http.request(original)
      }
      expiredHandler?.()
    }

    if (!error.response) {
      return Promise.reject(new Error('无法连接后端服务，请检查服务是否启动'))
    }
    const message = error.response.data?.message || `请求失败（${status}）`
    return Promise.reject(new Error(message))
  },
)

export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  return http.request(config) as unknown as Promise<T>
}

export const api = {
  get<T>(url: string, params?: Record<string, unknown>) {
    return request<T>({ method: 'GET', url, params })
  },
  post<T>(url: string, data?: unknown) {
    return request<T>({ method: 'POST', url, data })
  },
  put<T>(url: string, data?: unknown) {
    return request<T>({ method: 'PUT', url, data })
  },
  delete<T>(url: string) {
    return request<T>({ method: 'DELETE', url })
  },
}

export const guestClient = refreshClient

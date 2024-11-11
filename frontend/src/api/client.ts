import axios, { isAxiosError } from 'axios'
import type { ApiErrorBody } from './types'

export const TOKEN_KEY = 'doubtforum_token'
export const USER_KEY = 'doubtforum_user'

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function clearStoredAuth(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080',
})

apiClient.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (isAxiosError(error) && error.response?.status === 401) {
      const url = error.config?.url ?? ''
      // A failed login is also a 401, but the login page handles it inline;
      // only bounce to /login for expired sessions on other calls.
      if (!url.includes('/api/auth/') && window.location.pathname !== '/login') {
        clearStoredAuth()
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  },
)

export function getApiError(error: unknown): ApiErrorBody | null {
  if (isAxiosError<ApiErrorBody>(error) && error.response?.data) {
    return error.response.data
  }
  return null
}

export function getErrorMessage(error: unknown, fallback: string): string {
  return getApiError(error)?.message ?? fallback
}

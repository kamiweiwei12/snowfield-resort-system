import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import { authStore, AUTH_EXPIRED_EVENT } from '../state/authStore'
import type { ApiFailure, ApiResponse, FieldError } from '../types/api'
import { shouldExpireSession } from '../app/authRules'

export class AppError extends Error {
  readonly code: string
  readonly fieldErrors: FieldError[]
  readonly details: Record<string, unknown>
  readonly traceId?: string

  constructor(
    code: string,
    message: string,
    fieldErrors: FieldError[] = [],
    details: Record<string, unknown> = {},
    traceId?: string,
  ) {
    super(message)
    this.name = 'AppError'
    this.code = code
    this.fieldErrors = fieldErrors
    this.details = details
    this.traceId = traceId
  }
}

export const apiClient = axios.create({
  baseURL: '/api/v1',
  timeout: 15_000,
  headers: { Accept: 'application/json' },
})

apiClient.interceptors.request.use((config) => {
  const accessToken = authStore.getAccessToken()
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

apiClient.interceptors.response.use(undefined, (error: AxiosError<ApiFailure>) => {
  const requestHadToken = Boolean(error.config?.headers?.Authorization)
  if (shouldExpireSession(error.response?.status, requestHadToken, error.config?.url)) {
    authStore.logout()
    window.dispatchEvent(new CustomEvent(AUTH_EXPIRED_EVENT, { detail: { returnTo: window.location.pathname + window.location.search } }))
  }

  const failure = error.response?.data
  if (failure && failure.success === false) {
    return Promise.reject(new AppError(
      failure.error.code,
      failure.error.message,
      failure.error.fieldErrors ?? [],
      failure.error.details ?? {},
      failure.traceId,
    ))
  }

  return Promise.reject(new AppError('NETWORK_ERROR', '网络连接失败，请稍后重试'))
})

export async function apiRequest<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await apiClient.request<ApiResponse<T>>(config)
  if (response.data.success) return response.data.data

  throw new AppError(
    response.data.error.code,
    response.data.error.message,
    response.data.error.fieldErrors ?? [],
    response.data.error.details ?? {},
    response.data.traceId,
  )
}

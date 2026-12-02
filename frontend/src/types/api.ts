export interface FieldError {
  field: string
  message: string
}

export interface ApiErrorPayload {
  code: string
  message: string
  fieldErrors?: FieldError[]
  details?: Record<string, unknown>
}

export interface ApiSuccess<T> {
  success: true
  data: T
  traceId: string
  timestamp: string
}

export interface ApiFailure {
  success: false
  error: ApiErrorPayload
  traceId: string
  timestamp: string
}

export type ApiResponse<T> = ApiSuccess<T> | ApiFailure

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface UserResponse {
  id: string
  email: string
  displayName: string
  phone?: string
  roles: ('CUSTOMER' | 'ADMIN')[]
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: 'Bearer'
  expiresAt: string
  user: UserResponse
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest extends LoginRequest {
  displayName: string
  phone?: string
}

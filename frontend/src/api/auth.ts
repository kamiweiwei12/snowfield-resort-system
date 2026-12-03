import { apiRequest } from './client'
import type { AuthResponse, LoginRequest, RegisterRequest, UserResponse } from '../types/api'

export function login(request: LoginRequest) {
  return apiRequest<AuthResponse>({ method: 'POST', url: '/auth/login', data: request })
}

export function register(request: RegisterRequest) {
  return apiRequest<AuthResponse>({ method: 'POST', url: '/auth/register', data: request })
}

export function getCurrentUser() {
  return apiRequest<UserResponse>({ method: 'GET', url: '/users/me' })
}

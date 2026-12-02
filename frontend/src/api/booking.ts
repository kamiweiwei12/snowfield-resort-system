import { apiRequest } from './client'
import type { CreateOrderRequest, OrderResponse, QuoteRequest, QuoteResponse } from '../types/api'

export function getQuote(request: QuoteRequest) {
  return apiRequest<QuoteResponse>({ method: 'POST', url: '/quotes', data: request })
}

export function createOrder(request: CreateOrderRequest, idempotencyKey: string) {
  return apiRequest<OrderResponse>({
    method: 'POST',
    url: '/orders',
    data: request,
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

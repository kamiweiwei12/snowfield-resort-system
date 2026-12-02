import { apiRequest } from './client'
import type { CreateOrderRequest, OrderResponse, PaymentOutcome, PaymentResponse, QuoteRequest, QuoteResponse } from '../types/api'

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

export function getOrder(orderId: string) {
  return apiRequest<OrderResponse>({ method: 'GET', url: `/orders/${orderId}` })
}

export function simulatePayment(orderId: string, desiredOutcome: PaymentOutcome, idempotencyKey: string) {
  return apiRequest<PaymentResponse>({
    method: 'POST',
    url: `/orders/${orderId}/payments/simulate`,
    data: { desiredOutcome },
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

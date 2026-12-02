import { apiRequest } from './client'
import type { CancelOrderResponse, CreateOrderRequest, OrderResponse, OrderSummaryResponse, PageResponse, PaymentOutcome, PaymentResponse, QuoteRequest, QuoteResponse } from '../types/api'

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

export function getMyOrders(page: number, size: number) {
  return apiRequest<PageResponse<OrderSummaryResponse>>({ method: 'GET', url: '/orders/me', params: { page, size } })
}

export function cancelOrder(orderId: string, idempotencyKey: string) {
  return apiRequest<CancelOrderResponse>({
    method: 'POST',
    url: `/orders/${orderId}/cancel`,
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

export function simulatePayment(orderId: string, desiredOutcome: PaymentOutcome, idempotencyKey: string) {
  return apiRequest<PaymentResponse>({
    method: 'POST',
    url: `/orders/${orderId}/payments/simulate`,
    data: { desiredOutcome },
    headers: { 'Idempotency-Key': idempotencyKey },
  })
}

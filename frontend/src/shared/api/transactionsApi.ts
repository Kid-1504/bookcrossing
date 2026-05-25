import { httpClient } from './httpClient'
import type { BookBrief, UserBrief } from './requestsApi'
import type { RequestType } from './requestsApi'
import type { SpringPage } from './booksApi'

export type TransactionStatus = 'PENDING_CONFIRMATION' | 'COMPLETED' | 'CANCELLED' | 'DISPUTED'

export type ExchangeTransaction = {
  id: number
  bookRequestId: number
  requestType: RequestType
  status: TransactionStatus
  ownerConfirmed: boolean
  requesterConfirmed: boolean
  deadlineAt: string
  createdAt: string
  updatedAt: string
  cancellationReason: string | null
  owner: UserBrief
  requester: UserBrief
  requestedBook: BookBrief
  offeredBook: BookBrief | null
  nextActionForCurrentUser: string
}

function compactParams(record: Record<string, string | number | undefined | null>) {
  const out: Record<string, string | number> = {}
  for (const [key, value] of Object.entries(record)) {
    if (value === undefined || value === null || value === '') continue
    out[key] = value
  }
  return out
}

export async function fetchMyTransactions(params: {
  page?: number
  size?: number
  status?: TransactionStatus
}) {
  const response = await httpClient.get<SpringPage<ExchangeTransaction>>('/transactions/mine', {
    params: compactParams({
      page: params.page ?? 0,
      size: params.size ?? 20,
      sort: 'createdAt,desc',
      status: params.status,
    }),
  })
  return response.data
}

export async function getTransaction(id: number) {
  const response = await httpClient.get<ExchangeTransaction>(`/transactions/${id}`)
  return response.data
}

export async function getTransactionByRequest(requestId: number) {
  const response = await httpClient.get<ExchangeTransaction>(`/transactions/by-request/${requestId}`)
  return response.data
}

export async function confirmHandover(transactionId: number) {
  const response = await httpClient.post<ExchangeTransaction>(`/transactions/${transactionId}/confirm-handover`)
  return response.data
}

export async function confirmReceipt(transactionId: number) {
  const response = await httpClient.post<ExchangeTransaction>(`/transactions/${transactionId}/confirm-receipt`)
  return response.data
}

export async function cancelTransaction(transactionId: number, reason: string) {
  const response = await httpClient.post<ExchangeTransaction>(`/transactions/${transactionId}/cancel`, { reason })
  return response.data
}

export function transactionApiError(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const data = (err as { response?: { data?: { message?: string } } }).response?.data
    if (data?.message) return data.message
  }
  return 'Ошибка операции'
}

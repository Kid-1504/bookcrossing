import { httpClient } from './httpClient'
import type { SpringPage } from './booksApi'

export type { SpringPage }
export type RequestStatus =
  | 'PENDING'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'EXPIRED'
  | 'CANCELLED'
  | 'COMPLETED'
export type RequestType = 'RECEIVE' | 'EXCHANGE'

export type UserBrief = {
  id: number
  firstName: string
  familyName: string
  email: string
  rating: number
  unreliable: boolean
}

export type BookBrief = {
  id: number
  title: string
  author: string
  ownerId: number
  ownerFirstName: string
  ownerFamilyName: string
  ownerRating: number
  ownerUnreliable: boolean
}

export type BookRequest = {
  id: number
  requestType: RequestType
  status: RequestStatus
  expiresAt: string
  createdAt: string
  updatedAt: string
  rejectionReason: string | null
  cancellationReason: string | null
  cancelledByUserId: number | null
  transactionId: number | null
  requester: UserBrief
  requestedBook: BookBrief
  offeredBook: BookBrief | null
}

function compactParams(record: Record<string, string | number | undefined | null>) {
  const out: Record<string, string | number> = {}
  for (const [key, value] of Object.entries(record)) {
    if (value === undefined || value === null || value === '') continue
    out[key] = value
  }
  return out
}

export async function createBookRequest(payload: {
  requestedBookId: number
  requestType: RequestType
  offeredBookId?: number | null
}) {
  const response = await httpClient.post<BookRequest>('/requests', payload)
  return response.data
}

export async function fetchIncomingRequests(params: { page?: number; size?: number; status?: RequestStatus }) {
  const response = await httpClient.get<SpringPage<BookRequest>>('/requests/incoming', {
    params: compactParams({
      page: params.page ?? 0,
      size: params.size ?? 20,
      sort: 'createdAt,desc',
      status: params.status,
    }),
  })
  return response.data
}

export async function fetchOutgoingRequests(params: { page?: number; size?: number; status?: RequestStatus }) {
  const response = await httpClient.get<SpringPage<BookRequest>>('/requests/outgoing', {
    params: compactParams({
      page: params.page ?? 0,
      size: params.size ?? 20,
      sort: 'createdAt,desc',
      status: params.status,
    }),
  })
  return response.data
}

export async function getBookRequest(id: number) {
  const response = await httpClient.get<BookRequest>(`/requests/${id}`)
  return response.data
}

export async function acceptBookRequest(id: number) {
  const response = await httpClient.post<BookRequest>(`/requests/${id}/accept`)
  return response.data
}

export async function rejectBookRequest(id: number, reason: string) {
  const response = await httpClient.post<BookRequest>(`/requests/${id}/reject`, { reason })
  return response.data
}

export async function cancelBookRequest(id: number, reason: string) {
  const response = await httpClient.post<BookRequest>(`/requests/${id}/cancel`, { reason })
  return response.data
}

export function apiErrorMessage(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const data = (err as { response?: { data?: { message?: string } } }).response?.data
    if (data?.message) return data.message
  }
  return 'Request failed'
}

import { httpClient } from './httpClient'
import type { SpringPage } from './booksApi'
import type { ExchangeTransaction } from './transactionsApi'
import type { Complaint, ComplaintStatus } from './complaintsApi'

export type DisputeResolution = 'COMPLETE' | 'CANCEL'

export async function fetchDisputedTransactions(params: { page?: number; size?: number }) {
  const response = await httpClient.get<SpringPage<ExchangeTransaction>>('/moderation/disputes', {
    params: { page: params.page ?? 0, size: params.size ?? 20, sort: 'createdAt,desc' },
  })
  return response.data
}

export async function resolveDispute(
  transactionId: number,
  payload: {
    resolution: DisputeResolution
    reason: string
    blockOwner: boolean
    blockRequester: boolean
  },
) {
  const response = await httpClient.post<ExchangeTransaction>(
    `/moderation/disputes/${transactionId}/resolve`,
    payload,
  )
  return response.data
}

export async function fetchModerationComplaints(params: {
  page?: number
  size?: number
  status?: ComplaintStatus
}) {
  const response = await httpClient.get<SpringPage<Complaint>>('/moderation/complaints', {
    params: {
      page: params.page ?? 0,
      size: params.size ?? 20,
      sort: 'createdAt,desc',
      status: params.status,
    },
  })
  return response.data
}

export async function resolveComplaint(
  complaintId: number,
  payload: { status: 'RESOLVED' | 'DISMISSED'; reason: string },
) {
  const response = await httpClient.post<Complaint>(
    `/moderation/complaints/${complaintId}/resolve`,
    payload,
  )
  return response.data
}

export async function blockUser(userId: number, reason: string) {
  await httpClient.post(`/moderation/users/${userId}/block`, { reason })
}

export function moderationApiError(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const res = (err as { response?: { status?: number; data?: { message?: string } } }).response
    if (res?.status === 403) return 'Нет прав модератора'
    if (res?.data?.message) return res.data.message
  }
  return 'Ошибка модерации'
}

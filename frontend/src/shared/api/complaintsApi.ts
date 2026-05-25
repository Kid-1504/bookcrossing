import { httpClient } from './httpClient'

export type ComplaintStatus = 'OPEN' | 'RESOLVED' | 'DISMISSED'

export type Complaint = {
  id: number
  status: ComplaintStatus
  description: string
  createdAt: string
  resolvedAt: string | null
  resolutionNote: string | null
  reporterId: number
  reporterEmail: string
  reportedUserId: number | null
  reportedUserEmail: string | null
  exchangeTransactionId: number | null
  resolvedById: number | null
}

export async function createComplaint(payload: {
  description: string
  reportedUserId?: number | null
  exchangeTransactionId?: number | null
}) {
  const response = await httpClient.post<Complaint>('/complaints', payload)
  return response.data
}

export function complaintApiError(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const data = (err as { response?: { data?: { message?: string } } }).response?.data
    if (data?.message) return data.message
  }
  return 'Не удалось отправить жалобу'
}

import { httpClient } from './httpClient'
import type { SpringPage } from './booksApi'

export type Review = {
  id: number
  exchangeTransactionId: number
  rating: number
  comment: string | null
  createdAt: string
  reviewerId: number
  reviewerFirstName: string
  reviewerFamilyName: string
  revieweeId: number
  revieweeFirstName: string
  revieweeFamilyName: string
}

export type TransactionReviewStatus = {
  exchangeTransactionId: number
  canReview: boolean
  alreadyReviewed: boolean
  revieweeId: number | null
  revieweeFirstName: string | null
  revieweeFamilyName: string | null
}

export async function createReview(payload: {
  exchangeTransactionId: number
  rating: number
  comment?: string | null
}) {
  const response = await httpClient.post<Review>('/reviews', payload)
  return response.data
}

export async function fetchUserReviews(userId: number, page = 0) {
  const response = await httpClient.get<SpringPage<Review>>(`/reviews/user/${userId}`, {
    params: { page, size: 20, sort: 'createdAt,desc' },
  })
  return response.data
}

export async function getTransactionReviewStatus(transactionId: number) {
  const response = await httpClient.get<TransactionReviewStatus>(
    `/reviews/transactions/${transactionId}/status`,
  )
  return response.data
}

export function reviewApiError(err: unknown): string {
  if (typeof err === 'object' && err !== null && 'response' in err) {
    const data = (err as { response?: { data?: { message?: string } } }).response?.data
    if (data?.message) return data.message
  }
  return 'Не удалось сохранить отзыв'
}

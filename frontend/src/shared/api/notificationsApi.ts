import { httpClient } from './httpClient'
import type { SpringPage } from './booksApi'

export type NotificationType =
  | 'NEW_REQUEST'
  | 'REQUEST_ACCEPTED'
  | 'REQUEST_REJECTED'
  | 'REQUEST_CANCELLED'
  | 'REQUEST_EXPIRED'
  | 'CONFIRM_REMINDER'
  | 'TRANSACTION_STARTED'
  | 'TRANSACTION_COMPLETED'
  | 'TRANSACTION_CANCELLED'
  | 'TRANSACTION_DISPUTED'

export type NotificationReferenceType = 'REQUEST' | 'TRANSACTION'

export type AppNotification = {
  id: number
  type: NotificationType
  title: string
  message: string
  referenceType: NotificationReferenceType | null
  referenceId: number | null
  read: boolean
  createdAt: string
}

export async function fetchMyNotifications(page = 0) {
  const response = await httpClient.get<SpringPage<AppNotification>>('/notifications/mine', {
    params: { page, size: 30, sort: 'createdAt,desc' },
  })
  return response.data
}

export async function fetchUnreadCount() {
  const response = await httpClient.get<{ unreadCount: number }>('/notifications/unread-count')
  return response.data.unreadCount
}

export async function markNotificationRead(id: number) {
  const response = await httpClient.post<AppNotification>(`/notifications/${id}/read`)
  return response.data
}

export async function markAllNotificationsRead() {
  const response = await httpClient.post<{ unreadCount: number }>('/notifications/read-all')
  return response.data.unreadCount
}

export function notificationLink(n: AppNotification): string | null {
  if (!n.referenceType || n.referenceId == null) return null
  if (n.referenceType === 'REQUEST') return `/requests/${n.referenceId}`
  if (n.referenceType === 'TRANSACTION') return `/transactions/${n.referenceId}`
  return null
}

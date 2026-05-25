import { httpClient } from './httpClient'

export type BookCondition = 'NEW' | 'LIKE_NEW' | 'GOOD' | 'FAIR' | 'WORN'
export type OfferType = 'GIVE_AWAY' | 'EXCHANGE'
export type BookStatus = 'AVAILABLE' | 'UNAVAILABLE'

export type Book = {
  id: number
  title: string
  author: string
  description: string | null
  condition: BookCondition
  offerType: OfferType
  status: BookStatus
  ownerId: number
  ownerCity: string
  ownerFirstName: string
  ownerFamilyName: string
  hasCoverImage: boolean
  createdAt: string
  updatedAt: string
}

const API_BASE = import.meta.env.VITE_API_URL ?? '/api'

export function bookCoverUrl(bookId: number) {
  return `${API_BASE}/books/${bookId}/cover`
}

export type SpringPage<T> = {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export const BOOK_CONDITION_OPTIONS: { value: BookCondition; label: string }[] = [
  { value: 'NEW', label: 'Новая' },
  { value: 'LIKE_NEW', label: 'Как новая' },
  { value: 'GOOD', label: 'Хорошее' },
  { value: 'FAIR', label: 'Удовлетворительное' },
  { value: 'WORN', label: 'Поношенная' },
]

export const OFFER_TYPE_OPTIONS: { value: OfferType; label: string }[] = [
  { value: 'GIVE_AWAY', label: 'Отдам' },
  { value: 'EXCHANGE', label: 'Обмен' },
]

export const BOOK_STATUS_OPTIONS: { value: BookStatus; label: string }[] = [
  { value: 'AVAILABLE', label: 'Доступна' },
  { value: 'UNAVAILABLE', label: 'Снята' },
]

function compactParams(record: Record<string, string | number | undefined | null>) {
  const out: Record<string, string | number> = {}
  for (const [key, value] of Object.entries(record)) {
    if (value === undefined || value === null || value === '') continue
    out[key] = value
  }
  return out
}

export type CatalogQuery = {
  page?: number
  size?: number
  title?: string
  author?: string
  offerType?: OfferType
  condition?: BookCondition
  ownerCity?: string
}

export async function fetchCatalog(query: CatalogQuery) {
  const response = await httpClient.get<SpringPage<Book>>('/books', {
    params: compactParams({
      page: query.page ?? 0,
      size: query.size ?? 20,
      sort: 'createdAt,desc',
      title: query.title,
      author: query.author,
      offerType: query.offerType,
      condition: query.condition,
      ownerCity: query.ownerCity,
    }),
  })
  return response.data
}

export type MyBooksQuery = {
  page?: number
  size?: number
  title?: string
  author?: string
  offerType?: OfferType
  condition?: BookCondition
  status?: BookStatus
}

export async function fetchMyBooks(query: MyBooksQuery) {
  const response = await httpClient.get<SpringPage<Book>>('/books/mine', {
    params: compactParams({
      page: query.page ?? 0,
      size: query.size ?? 20,
      sort: 'createdAt,desc',
      title: query.title,
      author: query.author,
      offerType: query.offerType,
      condition: query.condition,
      status: query.status,
    }),
  })
  return response.data
}

export async function getBook(id: number) {
  const response = await httpClient.get<Book>(`/books/${id}`)
  return response.data
}

export type CreateBookPayload = {
  title: string
  author: string
  description?: string | null
  condition: BookCondition
  offerType: OfferType
}

export async function createBook(payload: CreateBookPayload) {
  const response = await httpClient.post<Book>('/books', payload)
  return response.data
}

export type UpdateBookPayload = {
  title?: string
  author?: string
  description?: string | null
  condition?: BookCondition
  offerType?: OfferType
  status?: BookStatus
}

export async function updateBook(id: number, payload: UpdateBookPayload) {
  const response = await httpClient.patch<Book>(`/books/${id}`, payload)
  return response.data
}

export async function deleteBook(id: number) {
  await httpClient.delete(`/books/${id}`)
}

export async function uploadBookCover(bookId: number, file: File) {
  const form = new FormData()
  form.append('file', file)
  const response = await httpClient.post<Book>(`/books/${bookId}/cover`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return response.data
}

type ApiErrorBody = {
  message?: string
  error?: string
}

export function bookApiError(err: unknown): string {
  if (typeof err === 'object' && err !== null) {
    if ('code' in err && (err as { code?: string }).code === 'ERR_NETWORK') {
      return 'Не удалось связаться с сервером. Проверьте, что backend запущен (порт 8080).'
    }
    if ('response' in err) {
      const response = (err as { response?: { status?: number; data?: ApiErrorBody | string } }).response
      if (response?.status === 401) {
        return 'Сессия истекла. Войдите снова.'
      }
      const data = response?.data
      if (typeof data === 'object' && data !== null) {
        if (data.message) {
          return data.message
        }
        if (data.error) {
          return data.error
        }
      }
      if (response?.status) {
        return `Ошибка сервера (${response.status})`
      }
    }
  }
  return 'Ошибка операции с книгой'
}

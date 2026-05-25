import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  BOOK_CONDITION_OPTIONS,
  BOOK_STATUS_OPTIONS,
  OFFER_TYPE_OPTIONS,
  bookCoverUrl,
  type Book,
  deleteBook,
  fetchMyBooks,
  getBook,
} from '../shared/api/booksApi'
import { getProfile } from '../shared/api/profileApi'
import { apiErrorMessage, createBookRequest } from '../shared/api/requestsApi'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

export function BookDetailPage() {
  const { bookId } = useParams<{ bookId: string }>()
  const navigate = useNavigate()
  const [book, setBook] = useState<Book | null>(null)
  const [currentUserId, setCurrentUserId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [myBooks, setMyBooks] = useState<Book[]>([])
  const [offeredBookId, setOfferedBookId] = useState<number | ''>('')
  const [requesting, setRequesting] = useState(false)

  useEffect(() => {
    if (!bookId) return
    const id = Number(bookId)
    if (Number.isNaN(id)) {
      setError('Некорректный идентификатор книги')
      return
    }
    setError(null)
    Promise.all([getBook(id), getProfile()])
      .then(([b, profile]) => {
        setBook(b)
        setCurrentUserId(profile.id)
      })
      .catch(() => setError('Не удалось загрузить книгу'))
  }, [bookId])

  useEffect(() => {
    if (!book || currentUserId === null || book.ownerId === currentUserId || book.offerType !== 'EXCHANGE') {
      setMyBooks([])
      return
    }
    fetchMyBooks({ status: 'AVAILABLE', size: 50 })
      .then((page) => setMyBooks(page.content.filter((b) => b.id !== book.id)))
      .catch(() => setMyBooks([]))
  }, [book, currentUserId])

  const isOwner = book && currentUserId !== null && book.ownerId === currentUserId
  const canPlaceRequest =
    currentUserId !== null && book && book.ownerId !== currentUserId && book.status === 'AVAILABLE'

  const handlePlaceRequest = async () => {
    if (!book) return
    setRequesting(true)
    setError(null)
    try {
      if (book.offerType === 'GIVE_AWAY') {
        const created = await createBookRequest({
          requestedBookId: book.id,
          requestType: 'RECEIVE',
        })
        navigate(`/requests/${created.id}`)
        return
      }
      if (offeredBookId === '' || typeof offeredBookId !== 'number') {
        setError('Выберите книгу для обмена')
        setRequesting(false)
        return
      }
      const created = await createBookRequest({
        requestedBookId: book.id,
        requestType: 'EXCHANGE',
        offeredBookId,
      })
      navigate(`/requests/${created.id}`)
    } catch (e) {
      setError(apiErrorMessage(e))
    } finally {
      setRequesting(false)
    }
  }

  const handleDelete = async () => {
    if (!book) return
    if (!window.confirm('Удалить объявление безвозвратно?')) return
    try {
      await deleteBook(book.id)
      navigate('/my-books')
    } catch {
      setError('Не удалось удалить книгу')
    }
  }

  if (error && !book) {
    return (
      <section>
        <p className="alert-error">{error}</p>
        <Link to="/books">Вернуться в каталог</Link>
      </section>
    )
  }

  if (!book) {
    return <p>Загрузка…</p>
  }

  const conditionLabel =
    BOOK_CONDITION_OPTIONS.find((o) => o.value === book.condition)?.label ?? book.condition
  const offerLabel = OFFER_TYPE_OPTIONS.find((o) => o.value === book.offerType)?.label ?? book.offerType
  const statusLabel = BOOK_STATUS_OPTIONS.find((o) => o.value === book.status)?.label ?? book.status

  return (
    <section>
      <p className="breadcrumbs">
        <Link to="/books">Каталог</Link>
        {' · '}
        <Link to="/my-books">Мои книги</Link>
      </p>

      <div className="book-detail-layout">
        {book.hasCoverImage ? (
          <img className="cover-preview" src={bookCoverUrl(book.id)} alt={book.title} />
        ) : (
          <div className="cover-preview book-card-cover--placeholder">Нет фото</div>
        )}

        <div>
          <PageHeader title={book.title} subtitle={`${book.author} · ${conditionLabel} · ${offerLabel} · ${statusLabel}`} />

          {book.description && (
            <div className="card" style={{ marginBottom: 20 }}>
              <p style={{ whiteSpace: 'pre-wrap', margin: 0 }}>{book.description}</p>
            </div>
          )}

          <div className="card">
            <p style={{ margin: '0 0 8px' }}>
              <strong>Владелец:</strong> {book.ownerFirstName} {book.ownerFamilyName}
            </p>
            <p style={{ margin: 0 }}>
              <strong>Город:</strong> {book.ownerCity}
            </p>
          </div>

          {canPlaceRequest && (
            <div className="request-panel">
              <h2>Отправить запрос</h2>
              {book.offerType === 'GIVE_AWAY' && <p>Вы запрашиваете книгу бесплатно (без обмена).</p>}
              {book.offerType === 'EXCHANGE' && (
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>
                    Ваша книга в обмен
                    <select
                      value={offeredBookId}
                      onChange={(e) => setOfferedBookId(e.target.value === '' ? '' : Number(e.target.value))}
                      required
                    >
                      <option value="">— выберите —</option>
                      {myBooks.map((b) => (
                        <option key={b.id} value={b.id}>
                          {b.title} ({b.author})
                        </option>
                      ))}
                    </select>
                  </label>
                  {myBooks.length === 0 && (
                    <span style={{ color: 'var(--color-muted)' }}>
                      Нет доступных книг для обмена в разделе «Мои книги».
                    </span>
                  )}
                </div>
              )}
              <Button variant="primary" disabled={requesting} onClick={handlePlaceRequest}>
                {requesting ? 'Отправка…' : 'Отправить запрос'}
              </Button>
            </div>
          )}

          {isOwner && (
            <div className="btn-row" style={{ marginTop: 24 }}>
              <Link to={`/books/${book.id}/edit`} className="btn btn-secondary">
                Редактировать
              </Link>
              <Button variant="danger" onClick={handleDelete}>
                Удалить
              </Button>
            </div>
          )}

          {error && <p className="alert-error">{error}</p>}
        </div>
      </div>
    </section>
  )
}

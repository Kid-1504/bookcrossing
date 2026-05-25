import type { FormEvent } from 'react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  BOOK_CONDITION_OPTIONS,
  BOOK_STATUS_OPTIONS,
  OFFER_TYPE_OPTIONS,
  type Book,
  type BookCondition,
  type BookStatus,
  type OfferType,
  bookApiError,
  fetchMyBooks,
  type SpringPage,
} from '../shared/api/booksApi'
import { BookCard } from '../shared/ui/BookCard'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

export function MyBooksPage() {
  const [page, setPage] = useState(0)
  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [offerType, setOfferType] = useState<OfferType | ''>('')
  const [condition, setCondition] = useState<BookCondition | ''>('')
  const [status, setStatus] = useState<BookStatus | ''>('')
  const [data, setData] = useState<SpringPage<Book> | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = (nextPage: number) => {
    setError(null)
    fetchMyBooks({
      page: nextPage,
      title: title.trim() || undefined,
      author: author.trim() || undefined,
      offerType: offerType || undefined,
      condition: condition || undefined,
      status: status || undefined,
    })
      .then(setData)
      .catch((e) => {
        setError(bookApiError(e))
        setData(null)
      })
  }

  useEffect(() => {
    load(page)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [page])

  const handleSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (page !== 0) {
      setPage(0)
    } else {
      load(0)
    }
  }

  return (
    <section>
      <PageHeader
        title="Мои книги"
        subtitle="Управляйте своими объявлениями."
        actions={
          <Link to="/books/new" className="btn btn-primary">
            Добавить книгу
          </Link>
        }
      />

      <form className="card filter-panel" onSubmit={handleSearch}>
        <div className="field">
          <label>
            Название
            <input value={title} onChange={(e) => setTitle(e.target.value)} />
          </label>
        </div>
        <div className="field">
          <label>
            Автор
            <input value={author} onChange={(e) => setAuthor(e.target.value)} />
          </label>
        </div>
        <div className="field">
          <label>
            Тип
            <select value={offerType} onChange={(e) => setOfferType(e.target.value as OfferType | '')}>
              <option value="">Любой</option>
              {OFFER_TYPE_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="field">
          <label>
            Состояние
            <select value={condition} onChange={(e) => setCondition(e.target.value as BookCondition | '')}>
              <option value="">Любое</option>
              {BOOK_CONDITION_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="field">
          <label>
            Статус
            <select value={status} onChange={(e) => setStatus(e.target.value as BookStatus | '')}>
              <option value="">Любой</option>
              {BOOK_STATUS_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
          </label>
        </div>
        <Button type="submit" variant="primary">
          Применить
        </Button>
      </form>

      {error && <p className="alert-error">{error}</p>}

      {data && data.content.length === 0 && <p>У вас пока нет книг по этим фильтрам.</p>}

      {data && data.content.length > 0 && (
        <>
          <div className="card-grid">
            {data.content.map((book) => (
              <BookCard key={book.id} book={book} showCity={false} />
            ))}
          </div>

          <div className="pagination">
            <Button variant="secondary" disabled={page <= 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
              Назад
            </Button>
            <span>
              Стр. {data.number + 1} из {Math.max(1, data.totalPages)}
            </span>
            <Button
              variant="secondary"
              disabled={page + 1 >= data.totalPages}
              onClick={() => setPage((p) => p + 1)}
            >
              Вперёд
            </Button>
          </div>
        </>
      )}
    </section>
  )
}

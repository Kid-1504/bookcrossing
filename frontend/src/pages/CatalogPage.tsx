import type { FormEvent } from 'react'
import { useEffect, useState } from 'react'
import {
  BOOK_CONDITION_OPTIONS,
  OFFER_TYPE_OPTIONS,
  type Book,
  type BookCondition,
  type OfferType,
  fetchCatalog,
  type SpringPage,
} from '../shared/api/booksApi'
import { BookCard } from '../shared/ui/BookCard'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

export function CatalogPage() {
  const [page, setPage] = useState(0)
  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [offerType, setOfferType] = useState<OfferType | ''>('')
  const [condition, setCondition] = useState<BookCondition | ''>('')
  const [ownerCity, setOwnerCity] = useState('')
  const [data, setData] = useState<SpringPage<Book> | null>(null)
  const [error, setError] = useState<string | null>(null)

  const load = (nextPage: number) => {
    setError(null)
    fetchCatalog({
      page: nextPage,
      title: title.trim() || undefined,
      author: author.trim() || undefined,
      offerType: offerType || undefined,
      condition: condition || undefined,
      ownerCity: ownerCity.trim() || undefined,
    })
      .then(setData)
      .catch(() => {
        setError('Не удалось загрузить каталог')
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
        title="Каталог"
        subtitle="Поиск без учёта регистра; буквы е и ё считаются одинаковыми."
      />

      <form className="card filter-panel" onSubmit={handleSearch}>
        <div className="field">
          <label>
            Название
            <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Часть названия…" />
          </label>
        </div>
        <div className="field">
          <label>
            Автор
            <input value={author} onChange={(e) => setAuthor(e.target.value)} placeholder="Часть имени…" />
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
            Город владельца
            <input value={ownerCity} onChange={(e) => setOwnerCity(e.target.value)} placeholder="Москва, Питер…" />
          </label>
        </div>
        <Button type="submit" variant="primary">
          Найти
        </Button>
      </form>

      {error && <p className="alert-error">{error}</p>}
      {data && (
        <p style={{ color: 'var(--color-muted)', marginBottom: 16 }}>
          Найдено: {data.totalElements}
        </p>
      )}

      {data && data.content.length === 0 && <p>Ничего не найдено по вашим фильтрам.</p>}

      {data && data.content.length > 0 && (
        <>
          <div className="card-grid">
            {data.content.map((book) => (
              <BookCard key={book.id} book={book} />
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

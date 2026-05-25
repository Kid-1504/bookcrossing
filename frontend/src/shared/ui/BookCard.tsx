import { Link } from 'react-router-dom'
import { bookCoverUrl, OFFER_TYPE_OPTIONS, type Book } from '../api/booksApi'

type BookCardProps = {
  book: Book
  showCity?: boolean
}

export function BookCard({ book, showCity = true }: BookCardProps) {
  const offerLabel = OFFER_TYPE_OPTIONS.find((o) => o.value === book.offerType)?.label ?? book.offerType

  return (
    <article className="card book-card">
      {book.hasCoverImage ? (
        <img className="book-card-cover" src={bookCoverUrl(book.id)} alt="" loading="lazy" />
      ) : (
        <div className="book-card-cover book-card-cover--placeholder">Нет фото</div>
      )}
      <div className="book-card-body">
        <h3 className="book-card-title">{book.title}</h3>
        <p className="book-card-meta">{book.author}</p>
        <p className="book-card-meta">
          {offerLabel}
          {showCity && ` · ${book.ownerCity}`}
        </p>
        <Link to={`/books/${book.id}`} className="btn btn-secondary" style={{ marginTop: 'auto', textAlign: 'center' }}>
          Открыть
        </Link>
      </div>
    </article>
  )
}

import type { FormEvent, ChangeEvent } from 'react'
import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import {
  BOOK_CONDITION_OPTIONS,
  BOOK_STATUS_OPTIONS,
  OFFER_TYPE_OPTIONS,
  bookCoverUrl,
  type BookCondition,
  type BookStatus,
  type OfferType,
  bookApiError,
  createBook,
  getBook,
  updateBook,
  uploadBookCover,
} from '../shared/api/booksApi'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

export function BookFormPage() {
  const { bookId } = useParams<{ bookId?: string }>()
  const navigate = useNavigate()
  const isEdit = Boolean(bookId)
  const fileInputRef = useRef<HTMLInputElement>(null)

  const [title, setTitle] = useState('')
  const [author, setAuthor] = useState('')
  const [description, setDescription] = useState('')
  const [condition, setCondition] = useState<BookCondition>('GOOD')
  const [offerType, setOfferType] = useState<OfferType>('GIVE_AWAY')
  const [status, setStatus] = useState<BookStatus>('AVAILABLE')
  const [coverFile, setCoverFile] = useState<File | null>(null)
  const [coverPreview, setCoverPreview] = useState<string | null>(null)
  const [existingCover, setExistingCover] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!isEdit || !bookId) return
    const id = Number(bookId)
    if (Number.isNaN(id)) {
      setError('Некорректный идентификатор книги')
      return
    }
    getBook(id)
      .then((book) => {
        setTitle(book.title)
        setAuthor(book.author)
        setDescription(book.description ?? '')
        setCondition(book.condition)
        setOfferType(book.offerType)
        setStatus(book.status)
        setExistingCover(book.hasCoverImage)
      })
      .catch(() => setError('Не удалось загрузить книгу'))
  }, [bookId, isEdit])

  useEffect(() => {
    if (!coverFile) {
      setCoverPreview(null)
      return
    }
    const url = URL.createObjectURL(coverFile)
    setCoverPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [coverFile])

  const handleCoverChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    if (!file.type.startsWith('image/')) {
      setError('Выберите файл изображения (JPEG, PNG или WebP)')
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      setError('Размер файла не должен превышать 5 МБ')
      return
    }
    setError(null)
    setCoverFile(file)
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    setSaving(true)
    try {
      if (isEdit && bookId) {
        const id = Number(bookId)
        await updateBook(id, {
          title,
          author,
          description: description.trim() || null,
          condition,
          offerType,
          status,
        })
        if (coverFile) {
          await uploadBookCover(id, coverFile)
        }
        navigate(`/books/${id}`)
      } else {
        const created = await createBook({
          title,
          author,
          description: description.trim() || null,
          condition,
          offerType,
        })
        if (coverFile) {
          await uploadBookCover(created.id, coverFile)
        }
        navigate(`/books/${created.id}`)
      }
    } catch (e) {
      setError(bookApiError(e))
    } finally {
      setSaving(false)
    }
  }

  const previewSrc =
    coverPreview ?? (isEdit && bookId && existingCover ? bookCoverUrl(Number(bookId)) : null)

  return (
    <section>
      <p className="breadcrumbs">
        <Link to="/books">Каталог</Link>
        {' · '}
        <Link to="/my-books">Мои книги</Link>
      </p>
      <PageHeader title={isEdit ? 'Редактирование' : 'Новое объявление'} />

      <form className="card form-stack" onSubmit={handleSubmit}>
        <div className="field">
          <label className="cover-upload" onClick={() => fileInputRef.current?.click()}>
            {previewSrc ? (
              <img src={previewSrc} alt="Обложка" className="cover-preview" style={{ margin: '0 auto' }} />
            ) : (
              <span>Нажмите, чтобы прикрепить фото книги (необязательно)</span>
            )}
            <input
              ref={fileInputRef}
              type="file"
              accept="image/jpeg,image/png,image/webp"
              onChange={handleCoverChange}
            />
          </label>
        </div>

        <div className="field">
          <label>
            Название
            <input value={title} onChange={(e) => setTitle(e.target.value)} required maxLength={255} />
          </label>
        </div>
        <div className="field">
          <label>
            Автор
            <input value={author} onChange={(e) => setAuthor(e.target.value)} required maxLength={255} />
          </label>
        </div>
        <div className="field">
          <label>
            Описание
            <textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={4} maxLength={8000} />
          </label>
        </div>
        <div className="field">
          <label>
            Состояние
            <select value={condition} onChange={(e) => setCondition(e.target.value as BookCondition)} required>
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
            Тип предложения
            <select value={offerType} onChange={(e) => setOfferType(e.target.value as OfferType)} required>
              {OFFER_TYPE_OPTIONS.map((o) => (
                <option key={o.value} value={o.value}>
                  {o.label}
                </option>
              ))}
            </select>
          </label>
        </div>
        {isEdit && (
          <div className="field">
            <label>
              Статус объявления
              <select value={status} onChange={(e) => setStatus(e.target.value as BookStatus)} required>
                {BOOK_STATUS_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </label>
          </div>
        )}
        <div className="btn-row">
          <Button type="submit" variant="primary" disabled={saving}>
            {saving ? 'Сохранение…' : isEdit ? 'Сохранить' : 'Опубликовать'}
          </Button>
          <Link to="/my-books" className="btn btn-secondary">
            Отмена
          </Link>
        </div>
      </form>

      {error && <p className="alert-error">{error}</p>}
    </section>
  )
}

import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getProfile } from '../shared/api/profileApi'
import { createComplaint, complaintApiError } from '../shared/api/complaintsApi'
import {
  createReview,
  getTransactionReviewStatus,
  reviewApiError,
  type TransactionReviewStatus,
} from '../shared/api/reviewsApi'
import { UnreliableBadge } from '../shared/ui/UnreliableBadge'
import {
  cancelTransaction,
  confirmHandover,
  confirmReceipt,
  getTransaction,
  transactionApiError,
  type ExchangeTransaction,
} from '../shared/api/transactionsApi'

export function TransactionDetailPage() {
  const { transactionId } = useParams<{ transactionId: string }>()
  const [tx, setTx] = useState<ExchangeTransaction | null>(null)
  const [userId, setUserId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [cancelReason, setCancelReason] = useState('')
  const [showCancel, setShowCancel] = useState(false)
  const [complaintText, setComplaintText] = useState('')
  const [showComplaint, setShowComplaint] = useState(false)
  const [complaintSent, setComplaintSent] = useState(false)
  const [reviewStatus, setReviewStatus] = useState<TransactionReviewStatus | null>(null)
  const [reviewRating, setReviewRating] = useState(5)
  const [reviewComment, setReviewComment] = useState('')
  const [reviewSubmitted, setReviewSubmitted] = useState(false)

  const load = () => {
    if (!transactionId) return
    const id = Number(transactionId)
    if (Number.isNaN(id)) {
      setError('Некорректный id')
      return
    }
    setError(null)
    Promise.all([getTransaction(id), getProfile(), getTransactionReviewStatus(id)])
      .then(([t, p, rs]) => {
        setTx(t)
        setUserId(p.id)
        setReviewStatus(rs)
        setReviewSubmitted(rs.alreadyReviewed)
      })
      .catch(() => setError('Не удалось загрузить сделку'))
  }

  useEffect(() => {
    load()
  }, [transactionId])

  if (error && !tx) {
    return (
      <section>
        <p style={{ color: '#b91c1c' }}>{error}</p>
        <Link to="/transactions">К списку сделок</Link>
      </section>
    )
  }

  if (!tx || userId === null) {
    return <p>Загрузка…</p>
  }

  const isOwner = tx.owner.id === userId
  const isRequester = tx.requester.id === userId
  const pending = tx.status === 'PENDING_CONFIRMATION'
  const disputed = tx.status === 'DISPUTED'
  const completed = tx.status === 'COMPLETED'

  const handleHandover = async () => {
    try {
      setTx(await confirmHandover(tx.id))
      setError(null)
    } catch (e) {
      setError(transactionApiError(e))
    }
  }

  const handleReceipt = async () => {
    try {
      setTx(await confirmReceipt(tx.id))
      setError(null)
    } catch (e) {
      setError(transactionApiError(e))
    }
  }

  const handleCancel = async () => {
    const t = cancelReason.trim()
    if (!t) {
      setError('Укажите причину отмены')
      return
    }
    try {
      setTx(await cancelTransaction(tx.id, t))
      setShowCancel(false)
      setCancelReason('')
      setError(null)
    } catch (e) {
      setError(transactionApiError(e))
    }
  }

  return (
    <section style={{ maxWidth: 640 }}>
      <p>
        <Link to="/transactions">Мои сделки</Link>
        {' · '}
        <Link to={`/requests/${tx.bookRequestId}`}>Запрос #{tx.bookRequestId}</Link>
      </p>
      <h1>Сделка #{tx.id}</h1>
      <p>
        Статус: <strong>{tx.status}</strong> · {tx.requestType === 'EXCHANGE' ? 'обмен' : 'отдача'}
      </p>
      <p>Срок подтверждения: {new Date(tx.deadlineAt).toLocaleString()}</p>

      <div
        style={{
          marginTop: 16,
          padding: 12,
          background: '#eff6ff',
          borderRadius: 8,
          border: '1px solid #bfdbfe',
        }}
      >
        <strong>Следующий шаг:</strong> {tx.nextActionForCurrentUser}
      </div>

      <div style={{ marginTop: 16, padding: 12, background: '#f8fafc', borderRadius: 8 }}>
        <p>
          <strong>Книга</strong>: {tx.requestedBook.title} ({tx.requestedBook.author})
        </p>
        <p>
          <strong>Владелец</strong>: {tx.owner.firstName} {tx.owner.familyName}
          <span style={{ color: '#64748b' }}> ★{tx.owner.rating}</span>
          {tx.owner.unreliable && <UnreliableBadge />}
        </p>
        <p>
          <strong>Запросил</strong>: {tx.requester.firstName} {tx.requester.familyName}
          <span style={{ color: '#64748b' }}> ★{tx.requester.rating}</span>
          {tx.requester.unreliable && <UnreliableBadge />}
        </p>
        {tx.offeredBook && (
          <p>
            <strong>В обмен</strong>: {tx.offeredBook.title} ({tx.offeredBook.author})
          </p>
        )}
      </div>

      <div style={{ marginTop: 16 }}>
        <p>Владелец передал книгу: {tx.ownerConfirmed ? 'да' : 'нет'}</p>
        <p>Получатель подтвердил получение: {tx.requesterConfirmed ? 'да' : 'нет'}</p>
      </div>

      {tx.cancellationReason && (
        <p style={{ marginTop: 16 }}>
          <strong>Причина отмены</strong>: {tx.cancellationReason}
        </p>
      )}

      {pending && (
        <div style={{ marginTop: 24, display: 'flex', flexWrap: 'wrap', gap: 8 }}>
          {isOwner && !tx.ownerConfirmed && (
            <button type="button" onClick={handleHandover}>
              Я передал(а) книгу
            </button>
          )}
          {isRequester && !tx.requesterConfirmed && (
            <button type="button" onClick={handleReceipt}>
              Я получил(а) книгу
            </button>
          )}
          {(isOwner || isRequester) && !showCancel && (
            <button type="button" onClick={() => { setShowCancel(true); setError(null) }}>
              Отменить сделку
            </button>
          )}
        </div>
      )}

      {disputed && !complaintSent && (
        <div style={{ marginTop: 24 }}>
          {!showComplaint ? (
            <button type="button" onClick={() => setShowComplaint(true)}>
              Подать жалобу модератору
            </button>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              <label>
                Описание проблемы
                <textarea
                  value={complaintText}
                  onChange={(e) => setComplaintText(e.target.value)}
                  rows={4}
                  required
                />
              </label>
              <button
                type="button"
                onClick={async () => {
                  const t = complaintText.trim()
                  if (!t) {
                    setError('Опишите проблему')
                    return
                  }
                  try {
                    await createComplaint({
                      description: t,
                      exchangeTransactionId: tx.id,
                      reportedUserId: isOwner ? tx.requester.id : tx.owner.id,
                    })
                    setComplaintSent(true)
                    setShowComplaint(false)
                    setError(null)
                  } catch (e) {
                    setError(complaintApiError(e))
                  }
                }}
              >
                Отправить жалобу
              </button>
              <button type="button" onClick={() => setShowComplaint(false)}>
                Отмена
              </button>
            </div>
          )}
        </div>
      )}

      {complaintSent && (
        <p style={{ marginTop: 16, color: '#15803d' }}>Жалоба отправлена модератору.</p>
      )}

      {completed && reviewStatus?.canReview && !reviewSubmitted && (
        <div style={{ marginTop: 24, padding: 16, border: '1px solid #e2e8f0', borderRadius: 8 }}>
          <h2 style={{ marginTop: 0 }}>Оставить отзыв</h2>
          <p>
            Оцените{' '}
            <strong>
              {reviewStatus.revieweeFirstName} {reviewStatus.revieweeFamilyName}
            </strong>
          </p>
          <label style={{ display: 'block', marginBottom: 8 }}>
            Оценка (1–5)
            <select
              value={reviewRating}
              onChange={(e) => setReviewRating(Number(e.target.value))}
              style={{ display: 'block', marginTop: 4 }}
            >
              {[5, 4, 3, 2, 1].map((n) => (
                <option key={n} value={n}>
                  {n}
                </option>
              ))}
            </select>
          </label>
          <label style={{ display: 'block', marginBottom: 8 }}>
            Комментарий (необязательно)
            <textarea
              value={reviewComment}
              onChange={(e) => setReviewComment(e.target.value)}
              rows={3}
              style={{ display: 'block', width: '100%', marginTop: 4 }}
            />
          </label>
          <button
            type="button"
            onClick={async () => {
              try {
                await createReview({
                  exchangeTransactionId: tx.id,
                  rating: reviewRating,
                  comment: reviewComment.trim() || null,
                })
                setReviewSubmitted(true)
                setError(null)
              } catch (e) {
                setError(reviewApiError(e))
              }
            }}
          >
            Отправить отзыв
          </button>
        </div>
      )}

      {reviewSubmitted && completed && (
        <p style={{ marginTop: 16, color: '#15803d' }}>Спасибо, отзыв сохранён.</p>
      )}

      {pending && showCancel && (
        <div style={{ marginTop: 16, display: 'grid', gap: 8 }}>
          <label>
            Причина отмены (обязательно)
            <textarea value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} rows={3} />
          </label>
          <button type="button" onClick={handleCancel}>
            Подтвердить отмену
          </button>
          <button type="button" onClick={() => setShowCancel(false)}>
            Назад
          </button>
        </div>
      )}

      {error && <p style={{ color: '#b91c1c', marginTop: 16 }}>{error}</p>}
    </section>
  )
}

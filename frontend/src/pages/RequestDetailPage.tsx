import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { getProfile } from '../shared/api/profileApi'
import { UnreliableBadge } from '../shared/ui/UnreliableBadge'
import {
  acceptBookRequest,
  apiErrorMessage,
  cancelBookRequest,
  type BookRequest,
  rejectBookRequest,
  getBookRequest,
} from '../shared/api/requestsApi'

export function RequestDetailPage() {
  const { requestId } = useParams<{ requestId: string }>()
  const navigate = useNavigate()
  const [req, setReq] = useState<BookRequest | null>(null)
  const [userId, setUserId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [rejectReason, setRejectReason] = useState('')
  const [cancelReason, setCancelReason] = useState('')
  const [showReject, setShowReject] = useState(false)
  const [showCancel, setShowCancel] = useState(false)

  const load = () => {
    if (!requestId) return
    const id = Number(requestId)
    if (Number.isNaN(id)) {
      setError('Некорректный id')
      return
    }
    setError(null)
    Promise.all([getBookRequest(id), getProfile()])
      .then(([r, p]) => {
        setReq(r)
        setUserId(p.id)
      })
      .catch(() => setError('Не удалось загрузить запрос'))
  }

  useEffect(() => {
    load()
  }, [requestId])

  if (error && !req) {
    return (
      <section>
        <p style={{ color: '#b91c1c' }}>{error}</p>
        <Link to="/requests/incoming">Входящие</Link>
      </section>
    )
  }

  if (!req || userId === null) {
    return <p>Загрузка…</p>
  }

  const isOwner = req.requestedBook.ownerId === userId
  const isRequester = req.requester.id === userId
  const pending = req.status === 'PENDING'

  const handleAccept = async () => {
    try {
      const accepted = await acceptBookRequest(req.id)
      navigate(accepted.transactionId ? `/transactions/${accepted.transactionId}` : '/requests/incoming')
    } catch (e) {
      setError(apiErrorMessage(e))
    }
  }

  const handleReject = async () => {
    const t = rejectReason.trim()
    if (!t) {
      setError('Укажите причину отклонения')
      return
    }
    try {
      await rejectBookRequest(req.id, t)
      setShowReject(false)
      setRejectReason('')
      load()
    } catch (e) {
      setError(apiErrorMessage(e))
    }
  }

  const handleCancel = async () => {
    const t = cancelReason.trim()
    if (!t) {
      setError('Укажите причину отмены')
      return
    }
    try {
      await cancelBookRequest(req.id, t)
      setShowCancel(false)
      setCancelReason('')
      load()
    } catch (e) {
      setError(apiErrorMessage(e))
    }
  }

  return (
    <section style={{ maxWidth: 640 }}>
      <p>
        <Link to="/requests/incoming">Входящие</Link>
        {' · '}
        <Link to="/requests/outgoing">Исходящие</Link>
      </p>
      <h1>Запрос #{req.id}</h1>
      <p>
        Статус: <strong>{req.status}</strong> · тип: {req.requestType === 'EXCHANGE' ? 'обмен' : 'получение'}
      </p>
      {req.transactionId && (
        <p>
          Создана сделка: <Link to={`/transactions/${req.transactionId}`}>открыть сделку #{req.transactionId}</Link>
        </p>
      )}
      <p>Истекает: {new Date(req.expiresAt).toLocaleString()}</p>

      <div style={{ marginTop: 16, padding: 12, background: '#f8fafc', borderRadius: 8 }}>
        <p>
          <strong>Книга</strong>: {req.requestedBook.title} ({req.requestedBook.author})
        </p>
        <p>
          <strong>Запросил</strong>: {req.requester.firstName} {req.requester.familyName} ({req.requester.email})
          <span style={{ color: '#64748b' }}> ★{req.requester.rating}</span>
          {req.requester.unreliable && <UnreliableBadge />}
        </p>
        {req.offeredBook && (
          <p>
            <strong>Предлагает взамен</strong>: {req.offeredBook.title} ({req.offeredBook.author})
          </p>
        )}
      </div>

      {req.rejectionReason && (
        <p style={{ marginTop: 16 }}>
          <strong>Причина отклонения</strong>: {req.rejectionReason}
        </p>
      )}
      {req.cancellationReason && (
        <p style={{ marginTop: 16 }}>
          <strong>Причина отмены</strong>: {req.cancellationReason}
        </p>
      )}

      {pending && isOwner && (
        <div style={{ marginTop: 24, display: 'flex', flexDirection: 'column', gap: 12 }}>
          <button type="button" onClick={handleAccept}>
            Принять запрос
          </button>
          {!showReject ? (
            <button type="button" onClick={() => { setShowReject(true); setError(null) }}>
              Отклонить
            </button>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
              <label>
                Причина отклонения (обязательно)
                <textarea value={rejectReason} onChange={(e) => setRejectReason(e.target.value)} rows={3} />
              </label>
              <button type="button" onClick={handleReject}>
                Подтвердить отклонение
              </button>
              <button type="button" onClick={() => setShowReject(false)}>
                Отмена
              </button>
            </div>
          )}
        </div>
      )}

      {pending && (isRequester || isOwner) && (
        <div style={{ marginTop: 24 }}>
          {!showCancel ? (
            <button type="button" onClick={() => { setShowCancel(true); setError(null) }}>
              Отменить запрос
            </button>
          ) : (
            <div style={{ display: 'grid', gap: 8 }}>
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
        </div>
      )}

      {error && <p style={{ color: '#b91c1c', marginTop: 16 }}>{error}</p>}
    </section>
  )
}

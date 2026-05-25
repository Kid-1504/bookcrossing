import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import type { Complaint } from '../shared/api/complaintsApi'
import type { ExchangeTransaction } from '../shared/api/transactionsApi'
import {
  fetchDisputedTransactions,
  fetchModerationComplaints,
  moderationApiError,
  resolveComplaint,
  resolveDispute,
  type DisputeResolution,
} from '../shared/api/moderationApi'

type Tab = 'disputes' | 'complaints'

export function ModeratorPage() {
  const [tab, setTab] = useState<Tab>('disputes')
  const [disputes, setDisputes] = useState<ExchangeTransaction[]>([])
  const [complaints, setComplaints] = useState<Complaint[]>([])
  const [error, setError] = useState<string | null>(null)
  const [selectedTxId, setSelectedTxId] = useState<number | null>(null)
  const [selectedComplaintId, setSelectedComplaintId] = useState<number | null>(null)
  const [reason, setReason] = useState('')
  const [resolution, setResolution] = useState<DisputeResolution>('COMPLETE')
  const [blockOwner, setBlockOwner] = useState(false)
  const [blockRequester, setBlockRequester] = useState(false)
  const [complaintResolution, setComplaintResolution] = useState<'RESOLVED' | 'DISMISSED'>('RESOLVED')

  const loadDisputes = () => {
    fetchDisputedTransactions({})
      .then((page) => setDisputes(page.content))
      .catch((e) => setError(moderationApiError(e)))
  }

  const loadComplaints = () => {
    fetchModerationComplaints({ status: 'OPEN' })
      .then((page) => setComplaints(page.content))
      .catch((e) => setError(moderationApiError(e)))
  }

  useEffect(() => {
    setError(null)
    if (tab === 'disputes') loadDisputes()
    else loadComplaints()
  }, [tab])

  const handleResolveDispute = async () => {
    if (selectedTxId === null) return
    const t = reason.trim()
    if (!t) {
      setError('Укажите причину решения')
      return
    }
    try {
      await resolveDispute(selectedTxId, {
        resolution,
        reason: t,
        blockOwner,
        blockRequester,
      })
      setReason('')
      setSelectedTxId(null)
      setBlockOwner(false)
      setBlockRequester(false)
      loadDisputes()
    } catch (e) {
      setError(moderationApiError(e))
    }
  }

  const handleResolveComplaint = async () => {
    if (selectedComplaintId === null) return
    const t = reason.trim()
    if (!t) {
      setError('Укажите причину решения')
      return
    }
    try {
      await resolveComplaint(selectedComplaintId, { status: complaintResolution, reason: t })
      setReason('')
      setSelectedComplaintId(null)
      loadComplaints()
    } catch (e) {
      setError(moderationApiError(e))
    }
  }

  return (
    <section style={{ maxWidth: 720 }}>
      <h1>Панель модератора</h1>
      <p>
        <Link to="/app">Кабинет</Link>
        {' · '}
        <Link to="/transactions">Сделки</Link>
      </p>

      <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
        <button type="button" onClick={() => setTab('disputes')} disabled={tab === 'disputes'}>
          Спорные сделки
        </button>
        <button type="button" onClick={() => setTab('complaints')} disabled={tab === 'complaints'}>
          Жалобы (открытые)
        </button>
      </div>

      {error && <p style={{ color: '#b91c1c' }}>{error}</p>}

      {tab === 'disputes' && (
        <>
          {disputes.length === 0 && <p>Нет спорных сделок.</p>}
          <ul style={{ listStyle: 'none', padding: 0, display: 'grid', gap: 12 }}>
            {disputes.map((tx) => (
              <li
                key={tx.id}
                style={{
                  border: selectedTxId === tx.id ? '2px solid #2563eb' : '1px solid #e2e8f0',
                  padding: 12,
                  borderRadius: 8,
                }}
              >
                <p>
                  <strong>Сделка #{tx.id}</strong> — {tx.requestedBook.title}
                </p>
                <p style={{ fontSize: 14, color: '#64748b' }}>
                  Владелец: {tx.owner.firstName} {tx.owner.familyName} · Запросивший:{' '}
                  {tx.requester.firstName} {tx.requester.familyName}
                </p>
                <Link to={`/transactions/${tx.id}`}>Открыть сделку</Link>
                {' · '}
                <button type="button" onClick={() => setSelectedTxId(tx.id)}>
                  Решить
                </button>
              </li>
            ))}
          </ul>

          {selectedTxId !== null && (
            <div
              style={{ marginTop: 20, padding: 16, border: '1px solid #e2e8f0', borderRadius: 8 }}
            >
              <h2>Решение по сделке #{selectedTxId}</h2>
              <label style={{ display: 'block', marginBottom: 8 }}>
                Исход
                <select
                  value={resolution}
                  onChange={(e) => setResolution(e.target.value as DisputeResolution)}
                  style={{ display: 'block', marginTop: 4 }}
                >
                  <option value="COMPLETE">Завершить (принудительная передача)</option>
                  <option value="CANCEL">Отменить сделку</option>
                </select>
              </label>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 8 }}>
                <input type="checkbox" checked={blockOwner} onChange={(e) => setBlockOwner(e.target.checked)} />
                Заблокировать владельца
              </label>
              <label style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 8 }}>
                <input
                  type="checkbox"
                  checked={blockRequester}
                  onChange={(e) => setBlockRequester(e.target.checked)}
                />
                Заблокировать запросившего
              </label>
              <label style={{ display: 'block', marginBottom: 8 }}>
                Причина (обязательно)
                <textarea
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                  rows={3}
                  required
                  style={{ display: 'block', width: '100%', marginTop: 4 }}
                />
              </label>
              <button type="button" onClick={handleResolveDispute}>
                Применить решение
              </button>
              <button type="button" style={{ marginLeft: 8 }} onClick={() => setSelectedTxId(null)}>
                Отмена
              </button>
            </div>
          )}
        </>
      )}

      {tab === 'complaints' && (
        <>
          {complaints.length === 0 && <p>Нет открытых жалоб.</p>}
          <ul style={{ listStyle: 'none', padding: 0, display: 'grid', gap: 12 }}>
            {complaints.map((c) => (
              <li
                key={c.id}
                style={{
                  border: selectedComplaintId === c.id ? '2px solid #2563eb' : '1px solid #e2e8f0',
                  padding: 12,
                  borderRadius: 8,
                }}
              >
                <p>
                  <strong>Жалоба #{c.id}</strong> от {c.reporterEmail}
                </p>
                <p style={{ fontSize: 14 }}>{c.description}</p>
                {c.exchangeTransactionId && (
                  <p>
                    <Link to={`/transactions/${c.exchangeTransactionId}`}>Сделка #{c.exchangeTransactionId}</Link>
                  </p>
                )}
                <button type="button" onClick={() => setSelectedComplaintId(c.id)}>
                  Рассмотреть
                </button>
              </li>
            ))}
          </ul>

          {selectedComplaintId !== null && (
            <div
              style={{ marginTop: 20, padding: 16, border: '1px solid #e2e8f0', borderRadius: 8 }}
            >
              <h2>Решение по жалобе #{selectedComplaintId}</h2>
              <label style={{ display: 'block', marginBottom: 8 }}>
                Исход
                <select
                  value={complaintResolution}
                  onChange={(e) => setComplaintResolution(e.target.value as 'RESOLVED' | 'DISMISSED')}
                  style={{ display: 'block', marginTop: 4 }}
                >
                  <option value="RESOLVED">Подтвердить (RESOLVED)</option>
                  <option value="DISMISSED">Отклонить (DISMISSED)</option>
                </select>
              </label>
              <label style={{ display: 'block', marginBottom: 8 }}>
                Причина (обязательно)
                <textarea
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                  rows={3}
                  required
                  style={{ display: 'block', width: '100%', marginTop: 4 }}
                />
              </label>
              <button type="button" onClick={handleResolveComplaint}>
                Сохранить
              </button>
              <button type="button" style={{ marginLeft: 8 }} onClick={() => setSelectedComplaintId(null)}>
                Отмена
              </button>
            </div>
          )}
        </>
      )}
    </section>
  )
}

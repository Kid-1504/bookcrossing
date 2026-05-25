import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  type BookRequest,
  type RequestStatus,
  fetchOutgoingRequests,
  type SpringPage,
} from '../shared/api/requestsApi'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'
import { UnreliableBadge } from '../shared/ui/UnreliableBadge'

const STATUS_OPTIONS: { value: RequestStatus | ''; label: string }[] = [
  { value: '', label: 'Все' },
  { value: 'PENDING', label: 'Ожидают' },
  { value: 'ACCEPTED', label: 'Приняты (сделка)' },
  { value: 'COMPLETED', label: 'Завершены' },
  { value: 'REJECTED', label: 'Отклонены' },
  { value: 'EXPIRED', label: 'Истекли' },
  { value: 'CANCELLED', label: 'Отменены' },
]

function statusLabel(s: RequestStatus) {
  return STATUS_OPTIONS.find((o) => o.value === s)?.label ?? s
}

export function OutgoingRequestsPage() {
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState<RequestStatus | ''>('')
  const [data, setData] = useState<SpringPage<BookRequest> | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setError(null)
    fetchOutgoingRequests({ page, status: status || undefined })
      .then(setData)
      .catch(() => setError('Не удалось загрузить исходящие запросы'))
  }, [page, status])

  return (
    <section>
      <p>
        <Link to="/requests/incoming">Входящие запросы</Link>
        {' · '}
        <Link to="/books">Каталог</Link>
      </p>
      <PageHeader
        title="Исходящие запросы"
        subtitle="Запросы, которые вы отправили владельцам книг."
      />

      <div className="card field" style={{ maxWidth: 280, marginBottom: 20 }}>
        <label>
          Статус
          <select value={status} onChange={(e) => { setStatus(e.target.value as RequestStatus | ''); setPage(0) }}>
          {STATUS_OPTIONS.map((o) => (
            <option key={o.label} value={o.value}>
              {o.label}
            </option>
          ))}
        </select>
        </label>
      </div>

      {error && <p className="alert-error">{error}</p>}

      {data && (
        <>
          <div className="card table-card">
          <table className="data-table">
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                <th style={{ padding: '8px 4px' }}>Книга</th>
                <th style={{ padding: '8px 4px' }}>Владелец</th>
                <th style={{ padding: '8px 4px' }}>Тип</th>
                <th style={{ padding: '8px 4px' }}>Статус</th>
                <th style={{ padding: '8px 4px' }} />
              </tr>
            </thead>
            <tbody>
              {data.content.map((r) => (
                <tr key={r.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                  <td style={{ padding: '8px 4px' }}>{r.requestedBook.title}</td>
                  <td style={{ padding: '8px 4px' }}>
                    {r.requestedBook.ownerFirstName} {r.requestedBook.ownerFamilyName}
                    <span style={{ color: '#64748b', fontSize: 13 }}> ★{r.requestedBook.ownerRating}</span>
                    {r.requestedBook.ownerUnreliable && <UnreliableBadge />}
                  </td>
                  <td style={{ padding: '8px 4px' }}>{r.requestType === 'EXCHANGE' ? 'Обмен' : 'Получить'}</td>
                  <td style={{ padding: '8px 4px' }}>{statusLabel(r.status)}</td>
                  <td style={{ padding: '8px 4px' }}>
                    <Link to={`/requests/${r.id}`}>Открыть</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          </div>
          <div className="pagination">
            <Button variant="secondary" disabled={page <= 0} onClick={() => setPage((p) => Math.max(0, p - 1))}>
              Назад
            </Button>
            <span>
              Стр. {data.number + 1} из {Math.max(1, data.totalPages)}
            </span>
            <Button variant="secondary" disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)}>
              Вперёд
            </Button>
          </div>
        </>
      )}
    </section>
  )
}

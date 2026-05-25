import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  type ExchangeTransaction,
  type TransactionStatus,
  fetchMyTransactions,
} from '../shared/api/transactionsApi'
import type { SpringPage } from '../shared/api/booksApi'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

const STATUS_OPTIONS: { value: TransactionStatus | ''; label: string }[] = [
  { value: '', label: 'Все' },
  { value: 'PENDING_CONFIRMATION', label: 'Ожидают подтверждения' },
  { value: 'COMPLETED', label: 'Завершены' },
  { value: 'CANCELLED', label: 'Отменены' },
  { value: 'DISPUTED', label: 'Спорные' },
]

function statusLabel(s: TransactionStatus) {
  return STATUS_OPTIONS.find((o) => o.value === s)?.label ?? s
}

export function TransactionsPage() {
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState<TransactionStatus | ''>('')
  const [data, setData] = useState<SpringPage<ExchangeTransaction> | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setError(null)
    fetchMyTransactions({ page, status: status || undefined })
      .then(setData)
      .catch(() => setError('Не удалось загрузить сделки'))
  }, [page, status])

  return (
    <section>
      <PageHeader
        title="Мои сделки"
        subtitle="Двустороннее подтверждение передачи книги после принятого запроса."
      />

      <div className="card field" style={{ maxWidth: 280, marginBottom: 20 }}>
        <label>
          Статус
          <select value={status} onChange={(e) => { setStatus(e.target.value as TransactionStatus | ''); setPage(0) }}>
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
                <th style={{ padding: '8px 4px' }}>Тип</th>
                <th style={{ padding: '8px 4px' }}>Статус</th>
                <th style={{ padding: '8px 4px' }}>Подтверждения</th>
                <th style={{ padding: '8px 4px' }} />
              </tr>
            </thead>
            <tbody>
              {data.content.map((t) => (
                <tr key={t.id} style={{ borderBottom: '1px solid #f1f5f9' }}>
                  <td style={{ padding: '8px 4px' }}>{t.requestedBook.title}</td>
                  <td style={{ padding: '8px 4px' }}>{t.requestType === 'EXCHANGE' ? 'Обмен' : 'Отдача'}</td>
                  <td style={{ padding: '8px 4px' }}>{statusLabel(t.status)}</td>
                  <td style={{ padding: '8px 4px' }}>
                    владелец: {t.ownerConfirmed ? 'да' : 'нет'} · получатель: {t.requesterConfirmed ? 'да' : 'нет'}
                  </td>
                  <td style={{ padding: '8px 4px' }}>
                    <Link to={`/transactions/${t.id}`}>Открыть</Link>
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

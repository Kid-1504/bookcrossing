import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { fetchMyTransactions, type ExchangeTransaction } from '../shared/api/transactionsApi'
import { fetchUnreadCount } from '../shared/api/notificationsApi'

export function AppDashboardPage() {
  const [unreadNotifications, setUnreadNotifications] = useState(0)
  const [pendingActions, setPendingActions] = useState<ExchangeTransaction[]>([])

  useEffect(() => {
    if (!localStorage.getItem('bookcrossing_access_token')) return

    fetchUnreadCount()
      .then(setUnreadNotifications)
      .catch(() => setUnreadNotifications(0))

    fetchMyTransactions({ status: 'PENDING_CONFIRMATION', size: 10 })
      .then((page) => {
        const needsAction = page.content.filter(
          (t) =>
            t.nextActionForCurrentUser.includes('Подтвердите') ||
            t.nextActionForCurrentUser.includes('передали') ||
            t.nextActionForCurrentUser.includes('получили'),
        )
        setPendingActions(needsAction)
      })
      .catch(() => setPendingActions([]))
  }, [])

  return (
    <section style={{ maxWidth: 640 }}>
      <h1>Кабинет</h1>

      {unreadNotifications > 0 && (
        <p
          style={{
            padding: 12,
            background: '#eff6ff',
            border: '1px solid #bfdbfe',
            borderRadius: 8,
          }}
        >
          У вас <strong>{unreadNotifications}</strong> непрочитанных уведомлений.{' '}
          <Link to="/notifications">Открыть центр уведомлений</Link>
        </p>
      )}

      {pendingActions.length > 0 && (
        <div style={{ marginTop: 20 }}>
          <h2 style={{ fontSize: 18 }}>Требуют подтверждения</h2>
          <ul style={{ listStyle: 'none', padding: 0, display: 'grid', gap: 8 }}>
            {pendingActions.map((t) => (
              <li
                key={t.id}
                style={{ padding: 10, border: '1px solid #fde68a', background: '#fffbeb', borderRadius: 8 }}
              >
                <Link to={`/transactions/${t.id}`}>
                  Сделка #{t.id}: {t.requestedBook.title}
                </Link>
                <p style={{ margin: '6px 0 0', fontSize: 14 }}>{t.nextActionForCurrentUser}</p>
              </li>
            ))}
          </ul>
        </div>
      )}

      <p style={{ marginTop: 24 }}>
        <Link to="/books">Каталог</Link>
        {' · '}
        <Link to="/my-books">Мои книги</Link>
        {' · '}
        <Link to="/books/new">Новое объявление</Link>
        {' · '}
        <Link to="/requests/incoming">Входящие запросы</Link>
        {' · '}
        <Link to="/requests/outgoing">Исходящие запросы</Link>
        {' · '}
        <Link to="/notifications">Уведомления</Link>
      </p>
    </section>
  )
}

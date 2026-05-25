import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  fetchMyNotifications,
  markAllNotificationsRead,
  markNotificationRead,
  notificationLink,
  type AppNotification,
} from '../shared/api/notificationsApi'

export function NotificationsPage() {
  const [items, setItems] = useState<AppNotification[]>([])
  const [error, setError] = useState<string | null>(null)

  const load = () => {
    setError(null)
    fetchMyNotifications()
      .then((page) => setItems(page.content))
      .catch(() => setError('Не удалось загрузить уведомления'))
  }

  useEffect(() => {
    load()
  }, [])

  const handleRead = async (n: AppNotification) => {
    if (n.read) return
    try {
      const updated = await markNotificationRead(n.id)
      setItems((prev) => prev.map((item) => (item.id === n.id ? updated : item)))
    } catch {
      setError('Не удалось отметить прочитанным')
    }
  }

  const handleReadAll = async () => {
    try {
      await markAllNotificationsRead()
      setItems((prev) => prev.map((item) => ({ ...item, read: true })))
    } catch {
      setError('Не удалось отметить все прочитанными')
    }
  }

  return (
    <section style={{ maxWidth: 640 }}>
      <p>
        <Link to="/app">Кабинет</Link>
        {' · '}
        <Link to="/transactions">Сделки</Link>
      </p>
      <h1>Уведомления</h1>

      <button type="button" onClick={handleReadAll} style={{ marginBottom: 16 }}>
        Отметить все прочитанными
      </button>

      {error && <p style={{ color: '#b91c1c' }}>{error}</p>}

      {items.length === 0 && !error && <p>Нет уведомлений.</p>}

      <ul style={{ listStyle: 'none', padding: 0, display: 'grid', gap: 10 }}>
        {items.map((n) => {
          const href = notificationLink(n)
          return (
            <li
              key={n.id}
              style={{
                padding: 12,
                borderRadius: 8,
                border: '1px solid #e2e8f0',
                background: n.read ? '#fff' : '#eff6ff',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                <strong>{n.title}</strong>
                <span style={{ fontSize: 12, color: '#94a3b8' }}>
                  {new Date(n.createdAt).toLocaleString()}
                </span>
              </div>
              <p style={{ margin: '8px 0' }}>{n.message}</p>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {href && (
                  <Link to={href} onClick={() => handleRead(n)}>
                    Открыть
                  </Link>
                )}
                {!n.read && (
                  <button type="button" onClick={() => handleRead(n)}>
                    Прочитано
                  </button>
                )}
              </div>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

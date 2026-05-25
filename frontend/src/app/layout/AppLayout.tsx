import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import { logout } from '../../shared/api/authApi'
import { fetchUnreadCount } from '../../shared/api/notificationsApi'
import { authStore } from '../../shared/auth/authStore'
import { useAuth } from '../../shared/auth/useAuth'
import { getProfile, isModeratorRole, type UserRole } from '../../shared/api/profileApi'
import { Button } from '../../shared/ui/Button'

const navClass = ({ isActive }: { isActive: boolean }) => `app-nav-link${isActive ? ' active' : ''}`

export function AppLayout() {
  const { accessToken, refreshToken } = useAuth()
  const [role, setRole] = useState<UserRole | null>(null)
  const [unreadCount, setUnreadCount] = useState(0)

  useEffect(() => {
    if (!accessToken) {
      setRole(null)
      setUnreadCount(0)
      return
    }
    getProfile()
      .then((p) => setRole(p.role))
      .catch(() => setRole(null))

    const refreshUnread = () => {
      fetchUnreadCount()
        .then(setUnreadCount)
        .catch(() => setUnreadCount(0))
    }
    refreshUnread()
    const interval = setInterval(refreshUnread, 60000)
    return () => clearInterval(interval)
  }, [accessToken])

  const handleLogout = async () => {
    try {
      await logout(refreshToken)
    } catch {
      // Keep logout resilient when token is already invalid.
    } finally {
      authStore.clear()
      window.location.href = '/login'
    }
  }

  return (
    <div className="app-shell">
      <aside className="app-sidebar">
        <div className="app-brand">
          <Link to="/">Bookcrossing</Link>
        </div>
        <NavLink to="/books" className={navClass}>
          Каталог
        </NavLink>
        <NavLink to="/my-books" className={navClass}>
          Мои книги
        </NavLink>
        <NavLink to="/requests/incoming" className={navClass}>
          Входящие запросы
        </NavLink>
        <NavLink to="/requests/outgoing" className={navClass}>
          Исходящие запросы
        </NavLink>
        <NavLink to="/transactions" className={navClass}>
          Сделки
        </NavLink>
        <NavLink to="/notifications" className={navClass}>
          Уведомления
          {unreadCount > 0 && (
            <span className="app-nav-badge">{unreadCount > 99 ? '99+' : unreadCount}</span>
          )}
        </NavLink>
        <NavLink to="/profile" className={navClass}>
          Профиль
        </NavLink>
        {accessToken && role && isModeratorRole(role) && (
          <NavLink to="/moderator" className={navClass}>
            Модерация
          </NavLink>
        )}
        {!accessToken && (
          <>
            <NavLink to="/login" className={navClass}>
              Вход
            </NavLink>
            <NavLink to="/signup" className={navClass}>
              Регистрация
            </NavLink>
          </>
        )}
      </aside>

      <div className="app-main">
        <header className="app-topbar">
          {accessToken ? (
            <Button variant="secondary" onClick={handleLogout}>
              Выйти
            </Button>
          ) : (
            <Link to="/login" className="btn btn-primary">
              Войти
            </Link>
          )}
        </header>
        <main className="app-content">
          <div className="page">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}

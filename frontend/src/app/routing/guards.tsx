import { useEffect, useState } from 'react'
import { Navigate, Outlet } from 'react-router-dom'
import { authStore } from '../../shared/auth/authStore'
import { getProfile, isModeratorRole } from '../../shared/api/profileApi'

export function RequireAuth() {
  const { accessToken } = authStore.getState()
  if (!accessToken) {
    return <Navigate to="/login" replace />
  }

  return <Outlet />
}

export function RequireModerator() {
  const { accessToken } = authStore.getState()
  const [allowed, setAllowed] = useState<boolean | null>(null)

  useEffect(() => {
    if (!accessToken) {
      setAllowed(false)
      return
    }
    getProfile()
      .then((p) => setAllowed(isModeratorRole(p.role)))
      .catch(() => setAllowed(false))
  }, [accessToken])

  if (!accessToken) {
    return <Navigate to="/login" replace />
  }

  if (allowed === null) {
    return <p>Проверка доступа…</p>
  }

  if (!allowed) {
    return <Navigate to="/app" replace />
  }

  return <Outlet />
}

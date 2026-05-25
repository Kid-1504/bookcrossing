import type { FormEvent } from 'react'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import axios from 'axios'
import { logout } from '../shared/api/authApi'
import { fetchCities } from '../shared/api/citiesApi'
import { deleteProfile, getProfile, updateProfileCity } from '../shared/api/profileApi'
import type { Profile } from '../shared/api/profileApi'
import { fetchUserReviews, type Review } from '../shared/api/reviewsApi'
import { authStore } from '../shared/auth/authStore'
import { useAuth } from '../shared/auth/useAuth'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'
import { UnreliableBadge } from '../shared/ui/UnreliableBadge'

function deleteErrorMessage(err: unknown): string {
  if (axios.isAxiosError(err)) {
    const status = err.response?.status
    const message =
      typeof err.response?.data === 'object' &&
      err.response.data !== null &&
      'message' in err.response.data &&
      typeof (err.response.data as { message?: string }).message === 'string'
        ? (err.response.data as { message: string }).message
        : null
    if (status === 401) {
      return message ?? 'Неверный пароль'
    }
    if (status === 403) {
      return message ?? 'Этот аккаунт нельзя удалить самостоятельно'
    }
    if (status === 409) {
      return message ?? 'Сначала завершите активные запросы и сделки'
    }
    if (message) {
      return message
    }
    if (status === 500) {
      return 'Ошибка сервера при удалении. Перезапустите backend и попробуйте снова.'
    }
  }
  return 'Не удалось удалить профиль'
}

export function ProfilePage() {
  const navigate = useNavigate()
  const { refreshToken } = useAuth()
  const [profile, setProfile] = useState<Profile | null>(null)
  const [reviews, setReviews] = useState<Review[]>([])
  const [city, setCity] = useState('')
  const [cityOptions, setCityOptions] = useState<string[]>([])
  const [error, setError] = useState<string | null>(null)
  const [saved, setSaved] = useState(false)
  const [deletePassword, setDeletePassword] = useState('')
  const [deleteConfirm, setDeleteConfirm] = useState(false)
  const [deleteBusy, setDeleteBusy] = useState(false)
  const [deleteError, setDeleteError] = useState<string | null>(null)

  useEffect(() => {
    getProfile()
      .then((data) => {
        setProfile(data)
        setCity(data.city)
        return fetchUserReviews(data.id)
      })
      .then((page) => setReviews(page.content))
      .catch(() => setError('Не удалось загрузить профиль'))
  }, [])

  useEffect(() => {
    const timeout = setTimeout(() => {
      fetchCities(city)
        .then(setCityOptions)
        .catch(() => setCityOptions([]))
    }, 250)

    return () => clearTimeout(timeout)
  }, [city])

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaved(false)
    setError(null)
    try {
      const updated = await updateProfileCity(city)
      setProfile(updated)
      setSaved(true)
    } catch {
      setError('Не удалось обновить город')
    }
  }

  const handleDeleteAccount = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!deleteConfirm) {
      setDeleteError('Подтвердите, что понимаете последствия удаления')
      return
    }
    setDeleteBusy(true)
    setDeleteError(null)
    try {
      await deleteProfile(deletePassword)
      try {
        await logout(refreshToken)
      } catch {
        // Account is gone; local session cleanup is enough.
      }
      authStore.clear()
      navigate('/login', { replace: true })
    } catch (err) {
      setDeleteError(deleteErrorMessage(err))
    } finally {
      setDeleteBusy(false)
    }
  }

  if (!profile) {
    return <p>Загрузка профиля…</p>
  }

  return (
    <section>
      <PageHeader
        title="Профиль"
        subtitle={`${profile.firstName} ${profile.familyName} · ${profile.email}`}
      />

      <div className="card" style={{ marginBottom: 24 }}>
        <p style={{ margin: '0 0 8px' }}>
          Рейтинг: <strong>{profile.rating}</strong> / 5 · Обменов: {profile.totalExchanges}
          {profile.unreliable && <UnreliableBadge />}
        </p>
        <p style={{ margin: 0, fontSize: 14, color: 'var(--color-muted)' }}>
          Надёжность: завершённых сделок {profile.reliabilityFinalizedCount}, проблемных{' '}
          {profile.reliabilityProblemCount}
          {profile.reliabilityFinalizedCount > 0 && (
            <>
              {' '}
              (
              {Math.round(
                (profile.reliabilityProblemCount / profile.reliabilityFinalizedCount) * 100,
              )}
              %)
            </>
          )}
        </p>
      </div>

      <form className="card form-stack" onSubmit={handleSubmit}>
        <div className="field">
          <label>
            Город
            <input value={city} onChange={(e) => setCity(e.target.value)} list="cities-profile" required />
          </label>
          <datalist id="cities-profile">
            {cityOptions.map((option) => (
              <option key={option} value={option} />
            ))}
          </datalist>
        </div>
        <Button type="submit" variant="primary">
          Сохранить город
        </Button>
      </form>

      <h2 style={{ marginTop: 32 }}>Отзывы о вас</h2>
      {reviews.length === 0 && <p>Пока нет отзывов.</p>}
      <ul style={{ listStyle: 'none', padding: 0, display: 'grid', gap: 12 }}>
        {reviews.map((r) => (
          <li key={r.id} className="card">
            <p style={{ margin: '0 0 8px' }}>
              <strong>★{r.rating}</strong> — {r.reviewerFirstName} {r.reviewerFamilyName}
            </p>
            {r.comment && <p style={{ marginTop: 4 }}>{r.comment}</p>}
            <p style={{ fontSize: 12, color: 'var(--color-muted)', marginTop: 8, marginBottom: 0 }}>
              {new Date(r.createdAt).toLocaleString('ru-RU')} · сделка #{r.exchangeTransactionId}
            </p>
          </li>
        ))}
      </ul>

      {saved && <p style={{ color: 'var(--color-success)', marginTop: 12 }}>Профиль обновлён</p>}
      {error && <p className="alert-error">{error}</p>}

      {profile.role !== 'ADMIN' && (
        <form
          className="card form-stack"
          style={{ marginTop: 40, borderColor: 'var(--color-danger, #dc2626)' }}
          onSubmit={handleDeleteAccount}
        >
          <h2 style={{ margin: 0, fontSize: 18, color: 'var(--color-danger, #dc2626)' }}>
            Удаление аккаунта
          </h2>
          <p style={{ margin: 0, fontSize: 14, color: 'var(--color-muted)' }}>
            Будут удалены ваши книги и сессии. Ожидающие запросы и незавершённые сделки отменятся
            автоматически. Завершённые сделки останутся в системе без ваших персональных данных.
          </p>
          <div className="field">
            <label>
              Пароль для подтверждения
              <input
                type="password"
                value={deletePassword}
                onChange={(e) => setDeletePassword(e.target.value)}
                required
                autoComplete="current-password"
              />
            </label>
          </div>
          <label style={{ display: 'flex', gap: 8, alignItems: 'flex-start', fontSize: 14 }}>
            <input
              type="checkbox"
              checked={deleteConfirm}
              onChange={(e) => setDeleteConfirm(e.target.checked)}
            />
            Я понимаю, что аккаунт и все мои книги будут удалены без возможности восстановления
          </label>
          <Button type="submit" variant="danger" disabled={deleteBusy}>
            {deleteBusy ? 'Удаление…' : 'Удалить аккаунт'}
          </Button>
          {deleteError && <p className="alert-error">{deleteError}</p>}
        </form>
      )}
    </section>
  )
}

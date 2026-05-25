import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { login } from '../shared/api/authApi'
import { authStore } from '../shared/auth/authStore'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

export function LoginPage() {
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    try {
      const data = await login({ email, password })
      authStore.setTokens(data.accessToken, data.refreshToken)
      navigate('/profile')
    } catch {
      setError('Не удалось войти. Проверьте email и пароль.')
    }
  }

  return (
    <section>
      <PageHeader title="Вход" subtitle="Войдите в свой аккаунт Bookcrossing." />
      <form className="card form-stack" onSubmit={handleSubmit}>
        <div className="field">
          <label>
            Email
            <input
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              type="email"
              required
              autoComplete="email"
            />
          </label>
        </div>
        <div className="field">
          <label>
            Пароль
            <input
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              type="password"
              required
              autoComplete="current-password"
            />
          </label>
        </div>
        <Button type="submit" variant="primary">
          Войти
        </Button>
      </form>
      {error && <p className="alert-error">{error}</p>}
      <p style={{ marginTop: 16 }}>
        Нет аккаунта? <Link to="/signup">Зарегистрироваться</Link>
      </p>
    </section>
  )
}

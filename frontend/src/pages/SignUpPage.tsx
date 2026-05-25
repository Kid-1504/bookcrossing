import type { FormEvent } from 'react'
import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { register } from '../shared/api/authApi'
import { fetchCities } from '../shared/api/citiesApi'
import { authStore } from '../shared/auth/authStore'
import { Button } from '../shared/ui/Button'
import { PageHeader } from '../shared/ui/PageHeader'

export function SignUpPage() {
  const navigate = useNavigate()
  const [familyName, setFamilyName] = useState('')
  const [firstName, setFirstName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [city, setCity] = useState('')
  const [cityOptions, setCityOptions] = useState<string[]>([])
  const [error, setError] = useState<string | null>(null)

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
    setError(null)

    try {
      const data = await register({ familyName, firstName, email, password, city })
      authStore.setTokens(data.accessToken, data.refreshToken)
      navigate('/profile')
    } catch {
      setError('Не удалось зарегистрироваться. Проверьте данные и попробуйте снова.')
    }
  }

  return (
    <section>
      <PageHeader title="Регистрация" subtitle="Создайте аккаунт и укажите город для обмена книгами." />
      <form className="card form-stack" onSubmit={handleSubmit}>
        <div className="field">
          <label>
            Фамилия
            <input value={familyName} onChange={(e) => setFamilyName(e.target.value)} required />
          </label>
        </div>
        <div className="field">
          <label>
            Имя
            <input value={firstName} onChange={(e) => setFirstName(e.target.value)} required />
          </label>
        </div>
        <div className="field">
          <label>
            Email
            <input value={email} onChange={(e) => setEmail(e.target.value)} type="email" required />
          </label>
        </div>
        <div className="field">
          <label>
            Пароль
            <input
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              type="password"
              minLength={8}
              required
            />
          </label>
        </div>
        <div className="field">
          <label>
            Город
            <input value={city} onChange={(e) => setCity(e.target.value)} list="cities" required />
          </label>
          <datalist id="cities">
            {cityOptions.map((option) => (
              <option key={option} value={option} />
            ))}
          </datalist>
        </div>
        <Button type="submit" variant="primary">
          Создать аккаунт
        </Button>
      </form>
      {error && <p className="alert-error">{error}</p>}
      <p style={{ marginTop: 16 }}>
        Уже есть аккаунт? <Link to="/login">Войти</Link>
      </p>
    </section>
  )
}

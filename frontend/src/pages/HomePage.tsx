import { Link } from 'react-router-dom'
import { PageHeader } from '../shared/ui/PageHeader'

export function HomePage() {
  return (
    <section>
      <PageHeader
        title="Bookcrossing"
        subtitle="Обменивайтесь книгами: отдавайте, меняйтесь, находите читателей в своём городе."
      />
      <div className="card" style={{ display: 'grid', gap: 16, maxWidth: 480 }}>
        <p style={{ margin: 0 }}>
          Зарегистрируйтесь, укажите город в профиле, добавьте книги с фото и просматривайте каталог.
        </p>
        <div className="btn-row">
          <Link to="/signup" className="btn btn-primary">
            Регистрация
          </Link>
          <Link to="/login" className="btn btn-secondary">
            Вход
          </Link>
          <Link to="/books" className="btn btn-secondary">
            Каталог
          </Link>
        </div>
      </div>
    </section>
  )
}

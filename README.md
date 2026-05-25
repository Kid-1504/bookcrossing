# Bookcrossing

Веб-приложение для обмена печатными книгами (курсовой проект).

**Стек:** Spring Boot 3.5, React, PostgreSQL 16.

## Структура

- `backend/` — REST API
- `frontend/` — SPA (React + Vite)
- `db/course_work.sql` — дамп схемы БД `course_work`
- `docker-compose.yml` — PostgreSQL

## Запуск

```bash
docker compose down -v
docker compose up -d

cd backend
./mvnw spring-boot:run

cd ../frontend
npm install
npm run dev
```

- Frontend: http://localhost:5173  
- API: http://localhost:8080/api  

Требуется **JDK 17** и **Docker**.

# Task Tracker

Веб-приложение для управления задачами небольшой команды разработки: проекты, задачи, канбан-доска,
учёт времени, аналитика (отчёты и диаграмма сгорания).

Стек: Java, Spring Boot, PostgreSQL (backend); React (frontend); Docker Compose.

## Возможности

- регистрация и вход (Spring Security, сессия, CSRF-токен);
- проекты: создание, редактирование, удаление, участники и роли (администратор и участник);
- задачи: создание, редактирование, удаление, исполнитель, приоритет, метки, оценка, срок;
- канбан-доска с перетаскиванием и проверкой допустимых переходов статусов, история смены статусов;
- список задач с поиском и фильтрами, подсветка просроченных;
- учёт затраченного времени, комментарии;
- отчёты: состояние задач, диаграмма сгорания, план/факт.

Руководство пользователя: [docs/user-guide.md](docs/user-guide.md). Протокол ручной проверки: [docs/manual-test-protocol.md](docs/manual-test-protocol.md).

## Структура репозитория

```
task-tracker/
├── backend/                 # Spring Boot (Maven): REST API, JPA, Flyway, Spring Security
│   ├── config/checkstyle.xml
│   ├── Dockerfile
│   └── src/{main,test}/
├── frontend/                # React (Vite): модули auth, projects, tasks, board, reports
│   ├── Dockerfile, nginx.conf
│   └── src/
├── docs/                    # руководство, протокол тестирования, диаграммы, отчёты
├── scripts/                 # проверка коммитов и веток, сбор метрик, сводка тестов
├── .githooks/               # локальные хуки Git (commit-msg)
├── .github/workflows/       # ci.yml, release.yml, metrics.yml, deploy-test.yml
├── docker-compose.yml       # вся система: PostgreSQL, backend, frontend (nginx)
├── docker-compose.dev.yml   # только PostgreSQL для разработки
├── CONTRIBUTING.md          # правила работы с исходным кодом
└── README.md
```

## Запуск

### Всё в Docker

```
docker compose up -d --build
```

Приложение: http://localhost:8080 (nginx отдаёт React и передаёт `/api` на backend).
Остановка: `docker compose down` (данные БД сохраняются), `docker compose down -v` (с удалением данных).

### Для разработки

Backend (по умолчанию H2 в памяти, ничего устанавливать не нужно):

```
cd backend
mvn spring-boot:run
```

Сервер: http://localhost:8080, проверка: http://localhost:8080/actuator/health.
Для PostgreSQL: `docker compose -f docker-compose.dev.yml up -d`, затем задать переменные
`DB_URL=jdbc:postgresql://localhost:5432/tracker`, `DB_USER=tracker`, `DB_PASSWORD=tracker`.

Frontend:

```
cd frontend
npm install
npm run dev
```

Приложение: http://localhost:5173 (запросы `/api` проксируются на backend).

### Swagger (документация API)

Swagger UI: http://localhost:8080/swagger-ui.html, схема: http://localhost:8080/v3/api-docs.
Вход выполняется формой, поэтому в Swagger он не отображается. Для демонстрации методов:

1. Запустите backend с отключённой CSRF-защитой:
   `mvn spring-boot:run "-Dspring-boot.run.arguments=--app.security.csrf-enabled=false"`.
2. Войдите в приложение React (http://localhost:5173), сессионная cookie общая для localhost.
3. Откройте Swagger UI и выполняйте запросы.

## Тесты и проверки

| Что | Команда |
|---|---|
| Backend: стиль, модульные и интеграционные тесты, покрытие | `cd backend && mvn verify` |
| Отчёт о покрытии backend | `backend/target/site/jacoco/index.html` |
| Frontend: линтер, форматирование | `cd frontend && npm run lint && npm run format:check` |
| Frontend: тесты | `cd frontend && npm test` |
| Frontend: тесты с покрытием | `cd frontend && npm run test:coverage` |

Модульные тесты backend называются `*Test`, интеграционные `*IT`.

## REST API

| Метод и путь | Назначение |
|---|---|
| POST /api/auth/register, /login, /logout; GET /api/auth/me | регистрация, вход, выход, текущий пользователь |
| GET, POST /api/projects | список проектов, создание |
| GET, PATCH, DELETE /api/projects/{id} | проект, изменение и удаление (изменять может администратор) |
| GET, POST /api/projects/{id}/members; PATCH, DELETE .../members/{userId} | участники и роли |
| GET /api/projects/{id}/tasks?status=&assigneeId=&priority=&label=&q= | задачи проекта с фильтрами |
| POST /api/projects/{id}/tasks | создание задачи |
| GET, PATCH, DELETE /api/tasks/{id} | задача, редактирование, удаление (удалять может администратор) |
| PATCH /api/tasks/{id}/status | смена статуса (только соседний статус) |
| GET, POST /api/tasks/{id}/time; DELETE /api/time/{id} | учёт времени |
| GET, POST /api/tasks/{id}/comments; DELETE /api/comments/{id} | комментарии |
| GET /api/projects/{id}/reports/status, /burndown?from=&to=, /plan-fact | отчёты |

Правила оформления коммитов, веток, слияния и выпуска версий описаны в [CONTRIBUTING.md](CONTRIBUTING.md).

# Task Tracker

Веб-приложение для управления задачами небольшой команды разработки: проекты, задачи, канбан-доска,
учёт времени, аналитика (отчёты и диаграмма сгорания).

Стек: Java, Spring Boot, PostgreSQL (backend); React (frontend); Docker Compose.

## Структура репозитория

```
task-tracker/
├── backend/                 # Spring Boot (Maven): REST API, JPA, Flyway, Spring Security
│   ├── config/checkstyle.xml
│   └── src/{main,test}/
├── frontend/                # React (Vite): модули auth, projects, tasks, board, общий httpClient
├── docs/                    # диаграммы, отчёты по лабораторным работам
├── scripts/                 # проверка коммитов и веток, сбор метрик, сводка тестов
├── .githooks/               # локальные хуки Git (commit-msg)
├── .github/workflows/       # ci.yml, release.yml, metrics.yml, deploy-test.yml
├── docker-compose.dev.yml   # PostgreSQL для разработки
├── CONTRIBUTING.md          # правила работы с исходным кодом
└── README.md
```

## Запуск прототипа

Backend (по умолчанию H2 в памяти, ничего устанавливать не нужно):

```
cd backend
mvn spring-boot:run
```

Сервер: http://localhost:8080 (проверка: http://localhost:8080/actuator/health).
Для PostgreSQL: `docker compose -f docker-compose.dev.yml up -d`, затем задать переменные
`DB_URL=jdbc:postgresql://localhost:5432/tracker`, `DB_USER=tracker`, `DB_PASSWORD=tracker`.

Frontend:

```
cd frontend
npm install
npm run dev
```

Приложение: http://localhost:5173 (запросы `/api` проксируются на backend).

## Тесты и проверки

| Что | Команда |
|---|---|
| Backend: стиль, модульные и интеграционные тесты, покрытие | `cd backend && mvn verify` |
| Отчёт о покрытии backend | `backend/target/site/jacoco/index.html` |
| Frontend: линтер, форматирование | `cd frontend && npm run lint && npm run format:check` |
| Frontend: тесты | `cd frontend && npm test` |
| Frontend: тесты с покрытием | `cd frontend && npm run test:coverage` |

Модульные тесты backend называются `*Test`, интеграционные `*IT`. Тесты для ещё не
реализованных задач помечены `@Disabled` (backend) и `it.todo` (frontend).

## REST API прототипа

| Метод и путь | Назначение |
|---|---|
| POST /api/auth/register | регистрация (email, name, password) |
| POST /api/auth/login | вход (форма: username = email, password) |
| POST /api/auth/logout | выход |
| GET /api/auth/me | текущий пользователь |
| GET, POST /api/projects | список проектов пользователя, создание проекта |
| GET /api/projects/{id} | проект (только для участника) |
| GET, POST /api/projects/{id}/tasks | задачи проекта, создание задачи |
| GET /api/tasks/{id} | задача |
| PATCH /api/tasks/{id}/status | смена статуса (только соседний статус) |

Правила оформления коммитов, веток, слияния и выпуска версий описаны в [CONTRIBUTING.md](CONTRIBUTING.md).

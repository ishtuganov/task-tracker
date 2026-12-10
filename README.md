# Task Tracker

Веб-приложение для управления задачами небольшой команды разработки: проекты, задачи, канбан-доска,
учёт времени, аналитика (отчёты и диаграмма сгорания).

Стек: Java 21, Spring Boot 3, PostgreSQL (backend); React (frontend); Docker Compose.

## Структура репозитория

```
task-tracker/
├── backend/                 # Spring Boot (Maven): REST API, JPA, Flyway, Spring Security
│   ├── config/checkstyle.xml
│   └── src/
├── frontend/                # React: страницы, модули, HTTP-клиент
├── docs/                    # диаграммы, отчёты по лабораторным работам
├── scripts/                 # проверка коммитов и веток, сбор метрик
├── .githooks/               # локальные хуки Git (commit-msg)
├── .github/
│   ├── workflows/           # ci.yml, release.yml, metrics.yml, deploy-test.yml
│   └── pull_request_template.md
├── docker-compose.yml       # появится на этапе «Инфраструктура» (v0.2)
├── CONTRIBUTING.md          # правила работы с исходным кодом
└── README.md
```

## Быстрый старт для разработки

1. Клонировать репозиторий и подключить хуки: `./scripts/setup-hooks.sh`
2. Backend: `cd backend && mvn verify`
3. Frontend: `cd frontend && npm ci && npm run lint && npm run build`

Правила оформления коммитов, веток, слияния и выпуска версий описаны в [CONTRIBUTING.md](CONTRIBUTING.md).



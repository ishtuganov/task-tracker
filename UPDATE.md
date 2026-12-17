# Обновление: остальные задачи курсового проекта

Распаковать в корень репозитория с заменой файлов (папки backend, frontend, docs и файлы в корне уже есть, новые файлы просто добавятся).

Затем:

1. `cd frontend && npm install && npm run lint && npm test` (новых npm-пакетов нет, lock-файл не менялся).
2. `cd backend && mvn verify` (новая зависимость springdoc, миграция V2, новые тесты).
3. `docker compose up -d --build`, затем http://localhost:8080.

Перезаписываются существующие файлы: README.md, backend/pom.xml, SecurityConfig, ApiExceptionHandler, Project, ProjectController,
ProjectMember, ProjectMemberRepository, ProjectService, StatusChangeRepository, Task, TaskController, TaskResponse, TaskService,
application.properties, AbstractApiIT, PlannedTasksPendingTest; frontend: App.jsx, index.css, BoardPage.jsx, ProjectsPage.jsx,
projectsApi.js, tasksApi.js, planned.test.js, httpClient.js.

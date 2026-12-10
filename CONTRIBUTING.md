# Порядок работы с исходным кодом

## 1. Коммиты (Conventional Commits)

Формат заголовка: `<тип>(<область>): <описание>`, не длиннее 72 символов.

| Тип      | Когда                               |
| -------- | ----------------------------------- |
| feat     | новая функция                       |
| fix      | исправление ошибки                  |
| docs     | документация                        |
| style    | форматирование без изменения логики |
| refactor | рефакторинг                         |
| test     | тесты                               |
| build    | сборка, зависимости                 |
| ci       | настройка пайплайнов                |
| chore    | прочая рутина                       |

Области: auth, projects, tasks, board, time, reports, ui, db, build, ci, repo.

Примеры:

- `feat(board): add drag and drop of task cards`
- `fix(auth): reject duplicate email on registration`
- `test(reports): cover burndown calculation`
- `chore(ci): add checkstyle step`

Проверка: локально хуком `.githooks/commit-msg` (после `./scripts/setup-hooks.sh`), на сервере
задачей `Commit messages` в CI (проверяются все коммиты pull request и его заголовок).

## 2. Ветвление (GitHub Flow)

- `main` всегда стабильна и готова к выпуску. Прямые push запрещены.
- Рабочие ветки создаются от `main`: `<тип>/<КЛЮЧ-Jira>-<описание>`, где тип — feature, fix, chore, docs,
  refactor или test. Пример: `feature/TT-18-kanban-drag-and-drop`.
- Одна задача Jira — одна ветка — один pull request. После слияния ветка удаляется.

## 3. Слияние

1. Открыть pull request в `main`. Заголовок оформляется как коммит (`feat(board): ...`).
2. Заполнить шаблон PR: ключ задачи, критерии готовности, проверки.
3. Дождаться зелёных проверок `Commit messages`, `Backend (Java)`, `Frontend (React)`, `Build`.
4. Выполнить «Squash and merge»: в `main` попадает один коммит с заголовком PR.

Защита `main` настроена правилом (ruleset): обязателен PR, обязательны проверки, запрещены force push
и удаление ветки, история линейная.

## 4. Качество кода

- Java: Checkstyle (`backend/config/checkstyle.xml`), запуск `mvn checkstyle:check`.
- React: ESLint и Prettier (`npm run lint`, `npm run format:check`).
- Общие настройки редактора: `.editorconfig`.

## 5. Релиз

Версии по SemVer (`MAJOR.MINOR.PATCH`), тег ставится на `main` в конце этапа:

```
git switch main && git pull
git tag -a v0.1.0 -m "v0.1.0: прототип"
git push origin v0.1.0
```

Тег запускает workflow `Release` (создаёт GitHub Release с артефактами и описанием изменений) и
workflow `Metrics` (замер метрик качества).

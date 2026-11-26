#!/usr/bin/env bash
# Проверка имени ветки: <тип>/<КЛЮЧ-Jira>-<описание>, например feature/TT-18-kanban-drag-and-drop
set -u
branch="${1:-}"
pattern="^(feature|fix|chore|docs|refactor|test)/[A-Z][A-Z0-9]+-[0-9]+-[a-z0-9]+(-[a-z0-9]+)*$"
if [[ ! "$branch" =~ $pattern ]]; then
  echo "Имя ветки \"$branch\" не соответствует шаблону <тип>/<КЛЮЧ-Jira>-<описание>" >&2
  echo "Пример: feature/TT-18-kanban-drag-and-drop" >&2
  exit 1
fi

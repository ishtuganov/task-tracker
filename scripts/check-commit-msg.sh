#!/usr/bin/env bash
# Проверка заголовка сообщения коммита (Conventional Commits).
# Использование: scripts/check-commit-msg.sh <файл-с-сообщением>
# Формат: <тип>(<область>): <описание>
set -u

msg_file="${1:-}"
if [[ -z "$msg_file" || ! -f "$msg_file" ]]; then
  echo "Использование: $0 <файл-с-сообщением>" >&2
  exit 2
fi

header="$(grep -v "^#" "$msg_file" | head -n 1)"

# Служебные коммиты Git не проверяем
if [[ "$header" =~ ^(Merge|Revert|fixup!|squash!) ]]; then
  exit 0
fi

types="feat|fix|docs|style|refactor|test|chore|build|ci|perf|revert"
pattern="^(${types})(\([A-Za-z0-9._-]+\))?!?: [^ ].*$"

if [[ ! "$header" =~ $pattern ]]; then
  cat >&2 <<MSG
Сообщение коммита не соответствует Conventional Commits:
  "$header"

Формат:  <тип>(<область>): <описание>
Типы:    feat, fix, docs, style, refactor, test, chore, build, ci, perf, revert
Пример:  feat(board): add drag and drop of task cards
MSG
  exit 1
fi

if (( ${#header} > 72 )); then
  echo "Заголовок длиннее 72 символов (${#header}): \"$header\"" >&2
  exit 1
fi
exit 0

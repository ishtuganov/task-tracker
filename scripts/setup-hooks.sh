#!/usr/bin/env bash
# Подключает локальные хуки из каталога .githooks (запустить один раз после клонирования).
set -e
cd "$(git rev-parse --show-toplevel)"
git config core.hooksPath .githooks
chmod +x .githooks/* scripts/*.sh
echo "Хуки подключены: core.hooksPath = .githooks"

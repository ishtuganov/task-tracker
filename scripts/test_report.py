#!/usr/bin/env python3
"""Сводный отчёт о результатах автоматических тестов (для лабораторной работы №7).

Читает JUnit XML (Surefire, Failsafe, Vitest) и печатает таблицу в формате Markdown.
В GitHub Actions таблица добавляется на страницу запуска ($GITHUB_STEP_SUMMARY).

Использование:
  python3 scripts/test_report.py "Backend=backend/target/surefire-reports,backend/target/failsafe-reports" \
      "Frontend=frontend/test-results"
Каждый аргумент: Название=путь1,путь2 (каталог или XML-файл).
Код возврата 1, если есть упавшие тесты.
"""
import glob
import os
import sys
import xml.etree.ElementTree as ET


def xml_files(path):
    if os.path.isdir(path):
        return sorted(glob.glob(os.path.join(path, "**", "*.xml"), recursive=True))
    return [path] if os.path.isfile(path) else []


def collect(paths):
    """Возвращает (итоги по группам, список упавших тестов, время в секундах)."""
    total = passed = failed = skipped = 0
    seconds = 0.0
    failures = []
    classes = {}
    for path in paths:
        for file in xml_files(path):
            try:
                root = ET.parse(file).getroot()
            except ET.ParseError:
                continue
            for case in root.iter("testcase"):
                name = case.get("name", "?")
                cls = case.get("classname", "?")
                seconds += float(case.get("time", 0) or 0)
                total += 1
                bad = case.find("failure")
                if bad is None:
                    bad = case.find("error")
                entry = classes.setdefault(cls, {"passed": 0, "failed": 0, "skipped": 0})
                if bad is not None:
                    failed += 1
                    entry["failed"] += 1
                    message = (bad.get("message") or (bad.text or "")).strip().splitlines()
                    failures.append((cls, name, message[0] if message else ""))
                elif case.find("skipped") is not None:
                    skipped += 1
                    entry["skipped"] += 1
                else:
                    passed += 1
                    entry["passed"] += 1
    return {"total": total, "passed": passed, "failed": failed, "skipped": skipped,
            "seconds": round(seconds, 2)}, failures, classes


def main():
    lines = ["## Результаты автоматического тестирования", ""]
    summary_rows = []
    details = []
    any_failed = False
    for arg in sys.argv[1:]:
        name, _, raw_paths = arg.partition("=")
        stats, failures, classes = collect([p for p in raw_paths.split(",") if p])
        any_failed = any_failed or stats["failed"] > 0
        status = "не найдено" if stats["total"] == 0 else ("ошибки" if stats["failed"] else "успешно")
        summary_rows.append(
            f"| {name} | {stats['total']} | {stats['passed']} | {stats['failed']} | "
            f"{stats['skipped']} | {stats['seconds']} | {status} |")
        if failures:
            details.append(f"### Упавшие тесты: {name}")
            details.extend(f"- `{cls}` / {test}: {message}" for cls, test, message in failures)
            details.append("")
        if classes:
            details.append(f"<details><summary>Тесты по классам: {name}</summary>")
            details.append("")
            details.append("| Класс | Пройдено | Упало | Пропущено |")
            details.append("|---|---|---|---|")
            for cls in sorted(classes):
                c = classes[cls]
                details.append(f"| {cls} | {c['passed']} | {c['failed']} | {c['skipped']} |")
            details.append("")
            details.append("</details>")
            details.append("")
    lines += ["| Набор | Всего | Пройдено | Упало | Пропущено | Время, с | Итог |",
              "|---|---|---|---|---|---|---|"]
    lines += summary_rows + [""] + details
    report = "\n".join(lines) + "\n"
    print(report)
    target = os.environ.get("GITHUB_STEP_SUMMARY")
    if target:
        with open(target, "a", encoding="utf-8") as handle:
            handle.write(report)
    return 1 if any_failed else 0


if __name__ == "__main__":
    sys.exit(main())

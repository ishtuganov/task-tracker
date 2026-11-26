#!/usr/bin/env python3
"""Сбор метрик качества проекта для лабораторной работы №5.

Метрики:
  1. Количество ошибок и предупреждений линтеров (Checkstyle для Java, ESLint для React)
  2. Количество пройденных и упавших тестов (Surefire/Failsafe)
  3. Покрытие кода тестами (JaCoCo: строки и ветвления)
  4. Частота коммитов (git log)
  5. Доля успешных запусков пайплайна CI (GitHub API)
  6. Время выполнения пайплайна CI (GitHub API)

Запуск:  python3 scripts/collect_metrics.py --tag v0.1.0
Результат: metrics/metrics-<tag>.md и metrics/metrics-<tag>.json,
а в GitHub Actions ещё и вывод в $GITHUB_STEP_SUMMARY.
"""
import argparse
import datetime as dt
import glob
import json
import os
import subprocess
import urllib.request
import xml.etree.ElementTree as ET


def checkstyle(path):
    if not os.path.exists(path):
        return None
    root = ET.parse(path).getroot()
    errors = warnings = 0
    for e in root.iter("error"):
        sev = e.get("severity", "error")
        if sev == "error":
            errors += 1
        elif sev == "warning":
            warnings += 1
    return {"errors": errors, "warnings": warnings}


def eslint(path):
    if not os.path.exists(path):
        return None
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    return {
        "errors": sum(item.get("errorCount", 0) for item in data),
        "warnings": sum(item.get("warningCount", 0) for item in data),
    }


def tests(report_dirs):
    total = failed = skipped = 0
    seconds = 0.0
    found = False
    for d in report_dirs:
        for path in glob.glob(os.path.join(d, "TEST-*.xml")):
            found = True
            suite = ET.parse(path).getroot()
            if suite.tag == "testsuites":
                suites = list(suite)
            else:
                suites = [suite]
            for s in suites:
                total += int(s.get("tests", 0))
                failed += int(s.get("failures", 0)) + int(s.get("errors", 0))
                skipped += int(s.get("skipped", 0))
                seconds += float(s.get("time", 0))
    if not found:
        return None
    return {"total": total, "passed": total - failed - skipped, "failed": failed,
            "skipped": skipped, "seconds": round(seconds, 2)}


def jacoco(path):
    if not os.path.exists(path):
        return None
    root = ET.parse(path).getroot()
    result = {}
    for c in root.findall("counter"):
        kind = c.get("type")
        missed, covered = int(c.get("missed")), int(c.get("covered"))
        total = missed + covered
        result[kind] = round(100.0 * covered / total, 1) if total else 0.0
    return {"line": result.get("LINE"), "branch": result.get("BRANCH")}


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True).stdout.strip()


def commit_frequency(tag):
    """Число коммитов с предыдущего тега и среднее число коммитов в неделю."""
    prev = git("describe", "--tags", "--abbrev=0", "--match", "v*", f"{tag}^") if tag else ""
    rng = f"{prev}..{tag or 'HEAD'}" if prev else (tag or "HEAD")
    stamps = [int(x) for x in git("log", "--format=%ct", rng).split() if x]
    if not stamps:
        return {"since": prev or "начало", "commits": 0, "per_week": 0.0}
    span_days = max((max(stamps) - min(stamps)) / 86400.0, 1.0)
    return {"since": prev or "начало", "commits": len(stamps),
            "per_week": round(len(stamps) / span_days * 7, 1)}


def pipeline_stats(repo, token, workflow="ci.yml"):
    if not (repo and token):
        return None
    url = (f"https://api.github.com/repos/{repo}/actions/workflows/{workflow}/runs"
           "?per_page=100&status=completed")
    req = urllib.request.Request(url, headers={
        "Authorization": f"Bearer {token}", "Accept": "application/vnd.github+json"})
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            runs = json.load(resp).get("workflow_runs", [])
    except Exception as exc:  # сеть или права
        print(f"Не удалось получить запуски пайплайна: {exc}")
        return None
    runs = [r for r in runs if r.get("conclusion") in ("success", "failure")]
    if not runs:
        return None
    ok = sum(1 for r in runs if r["conclusion"] == "success")
    durations = []
    for r in runs:
        start, end = r.get("run_started_at"), r.get("updated_at")
        if start and end:
            s = dt.datetime.fromisoformat(start.replace("Z", "+00:00"))
            e = dt.datetime.fromisoformat(end.replace("Z", "+00:00"))
            durations.append((e - s).total_seconds())
    return {"runs": len(runs), "success_rate": round(100.0 * ok / len(runs), 1),
            "avg_seconds": round(sum(durations) / len(durations), 1) if durations else None}


def fmt(value, suffix=""):
    return "н/д" if value is None else f"{value}{suffix}"


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--tag", default="", help="тег этапа, например v0.1.0")
    p.add_argument("--backend", default="backend")
    p.add_argument("--frontend", default="frontend")
    p.add_argument("--out", default="metrics")
    a = p.parse_args()

    cs = checkstyle(os.path.join(a.backend, "target", "checkstyle-result.xml"))
    es = eslint(os.path.join(a.frontend, "eslint-report.json"))
    ts = tests([os.path.join(a.backend, "target", "surefire-reports"),
                os.path.join(a.backend, "target", "failsafe-reports")])
    cov = jacoco(os.path.join(a.backend, "target", "site", "jacoco", "jacoco.xml"))
    cf = commit_frequency(a.tag)
    pl = pipeline_stats(os.environ.get("GITHUB_REPOSITORY"), os.environ.get("GH_TOKEN"))

    data = {"tag": a.tag or "HEAD", "date": dt.date.today().isoformat(), "checkstyle": cs,
            "eslint": es, "tests": ts, "coverage": cov, "commits": cf, "pipeline": pl}

    lines = [
        f"# Метрики проекта: {data['tag']} ({data['date']})", "",
        "| № | Метрика | Значение |", "|---|---|---|",
        f"| 1 | Ошибки линтера (Checkstyle) | {fmt(cs and cs['errors'])} |",
        f"| 1 | Предупреждения линтера (Checkstyle) | {fmt(cs and cs['warnings'])} |",
        f"| 1 | Ошибки и предупреждения ESLint | "
        f"{fmt(es and es['errors'])} / {fmt(es and es['warnings'])} |",
        f"| 2 | Тесты: пройдено / упало / пропущено | "
        f"{fmt(ts and ts['passed'])} / {fmt(ts and ts['failed'])} / {fmt(ts and ts['skipped'])} |",
        f"| 2 | Время выполнения тестов | {fmt(ts and ts['seconds'], ' с')} |",
        f"| 3 | Покрытие строк | {fmt(cov and cov['line'], ' %')} |",
        f"| 3 | Покрытие ветвлений | {fmt(cov and cov['branch'], ' %')} |",
        f"| 4 | Коммитов с {cf['since']} | {cf['commits']} ({cf['per_week']} в неделю) |",
        f"| 5 | Доля успешных запусков CI | "
        f"{fmt(pl and pl['success_rate'], ' %')} (запусков: {fmt(pl and pl['runs'])}) |",
        f"| 6 | Среднее время выполнения CI | {fmt(pl and pl['avg_seconds'], ' с')} |",
    ]
    report = "\n".join(lines) + "\n"
    print(report)

    os.makedirs(a.out, exist_ok=True)
    name = (a.tag or "head").replace("/", "_")
    with open(os.path.join(a.out, f"metrics-{name}.md"), "w", encoding="utf-8") as f:
        f.write(report)
    with open(os.path.join(a.out, f"metrics-{name}.json"), "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as f:
            f.write(report)


if __name__ == "__main__":
    main()

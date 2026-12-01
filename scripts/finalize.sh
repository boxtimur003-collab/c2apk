#!/usr/bin/env bash
# Шаг "Finalizing": релиз с APK + удаление загруженных файлов задачи из репозитория
set -euo pipefail
gh release create "job-$JOB" out/app.apk --title "job-$JOB" --notes "Built by Code2APK"
git rm -rq "jobs/$JOB" || true
git -c user.name=code2apk -c user.email=code2apk@users.noreply.github.com commit -qm "cleanup $JOB" || true
git push || true

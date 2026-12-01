#!/usr/bin/env bash
# Шаг "Parsing project files": распаковка и определение типа проекта
set -euo pipefail
rm -rf proj out work proj_tmp
mkdir -p proj out
unzip -q "jobs/$JOB/project.zip" -d proj

# если в архиве одна корневая папка — поднимаем её на уровень выше
n=$(find proj -mindepth 1 -maxdepth 1 | wc -l)
if [ "$n" = 1 ] && [ -d "$(find proj -mindepth 1 -maxdepth 1)" ]; then
  mv "$(find proj -mindepth 1 -maxdepth 1)" proj_tmp
  rm -rf proj
  mv proj_tmp proj
fi

if [ -f proj/gradlew ] || ls proj/settings.gradle* >/dev/null 2>&1; then T=native
elif [ -f proj/package.json ]; then T=node
else T=web; fi
echo "$T" > out/type
echo "Project type: $T"

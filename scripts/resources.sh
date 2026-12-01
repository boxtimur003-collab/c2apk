#!/usr/bin/env bash
# Шаг "Building resources": npm build (если нужно) + подготовка WebView-шаблона
set -euo pipefail
T=$(cat out/type)
if [ "$T" = native ]; then echo "Native Android project — nothing to prepare"; exit 0; fi

ROOT=""
if [ "$T" = node ]; then
  ( cd proj
    if [ -f package-lock.json ]; then npm ci; else npm install; fi
    npm run build --if-present )
  for d in dist build out public www; do
    if [ -f "proj/$d/index.html" ]; then ROOT="proj/$d"; break; fi
  done
  if [ -z "$ROOT" ] && [ -f proj/index.html ]; then ROOT=proj; fi
else
  if [ -f proj/index.html ]; then ROOT=proj; else
    f=$(find proj -maxdepth 3 -name index.html -not -path '*/node_modules/*' | head -1 || true)
    [ -n "$f" ] && ROOT=$(dirname "$f")
  fi
fi
[ -n "$ROOT" ] || { echo "ERROR: index.html not found (no web build output)"; exit 1; }
echo "Web root: $ROOT"

mkdir work
cp -r template/. work/
A=work/app/src/main/assets
mkdir -p "$A/www"
cp -r "$ROOT"/. "$A/www/"
cp "jobs/$JOB/config.json" "$A/config.json"
if [ -f "jobs/$JOB/icon.png" ]; then
  rm -f work/app/src/main/res/drawable/ic_launcher.xml
  mkdir -p work/app/src/main/res/drawable-nodpi
  cp "jobs/$JOB/icon.png" work/app/src/main/res/drawable-nodpi/ic_launcher.png
fi

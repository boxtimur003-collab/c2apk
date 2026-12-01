#!/usr/bin/env bash
# Шаг "Compiling APK"
set -euo pipefail
C="jobs/$JOB/config.json"
R=$PWD
APPID=$(jq -r '.package' "$C")
VER=$(jq -r '.version' "$C")
NAME=$(jq -r '.name' "$C" | tr -d "<>&\"'\\\\")
[[ "$APPID" =~ ^[a-zA-Z][a-zA-Z0-9_]*(\.[a-zA-Z][a-zA-Z0-9_]*)+$ ]] || { echo "Invalid package name: $APPID"; exit 1; }
CODE=$(( $(date +%s) / 60 ))
mkdir -p out

if [ "$(cat out/type)" = native ]; then
  S=$(find proj -maxdepth 3 \( -name 'settings.gradle' -o -name 'settings.gradle.kts' \) | head -1)
  cd "$(dirname "$S")"
  if [ -f gradlew ]; then chmod +x gradlew; ./gradlew assembleDebug --no-daemon
  else gradle assembleDebug --no-daemon; fi
  APK=$(find . -name '*.apk' -path '*debug*' | head -1)
  cp "$APK" "$R/out/app.apk"
else
  gradle -p work assembleDebug --no-daemon \
    -PappId="$APPID" -PappName="$NAME" -PverName="$VER" -PverCode="$CODE"
  cp work/app/build/outputs/apk/debug/app-debug.apk out/app.apk
fi

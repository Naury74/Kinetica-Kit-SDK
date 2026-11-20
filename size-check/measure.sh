#!/usr/bin/env bash
# Kinetica를 넣었을 때 늘어나는 R8 release APK 크기를 잰다. 결과 표는 docs/evaluation.md의 "앱 크기" 절에 옮긴다.
#
#   size-check/measure.sh            # 지금 코드로 측정용 버전을 mavenLocal에 올리고 잰다
#   SKIP_PUBLISH=1 size-check/measure.sh   # 이미 올린 측정용 버전으로 다시 잰다
#
# 루트 gradle.properties의 KINETICA_VERSION을 덮어쓰지 않도록 측정용 버전(기본 1.0.0-alpha08-size)으로 올린다.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION="${SIZE_VERSION:-1.0.0-alpha08-size}"
WORKERS="${WORKERS:-2}"
OUT="$ROOT/size-check/build/apks"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"

if [ -z "${SKIP_PUBLISH:-}" ]; then
  "$ROOT/gradlew" -p "$ROOT" publishToMavenLocal -PKINETICA_VERSION="$VERSION" --max-workers="$WORKERS" -q
fi

FLAVORS=(base ui ui10 board player editor notifications all)
build() {
  local suffix="$1"; shift
  local tasks=()
  for flavor in "${FLAVORS[@]}"; do tasks+=(":app:assemble$(printf %s "${flavor:0:1}" | tr a-z A-Z)${flavor:1}Release"); done
  "$ROOT/gradlew" -p "$ROOT/size-check" "${tasks[@]}" -PKINETICA_VERSION="$VERSION" --max-workers="$WORKERS" -q "$@"
  for flavor in "${FLAVORS[@]}"; do
    cp "$ROOT/size-check/app/build/outputs/apk/$flavor/release/app-$flavor-release.apk" "$OUT/$flavor$suffix.apk"
  done
}

rm -rf "$OUT" && mkdir -p "$OUT"
build ""
# 앱이 영어와 한국어만 남길 때. 다른 맛은 표에 넣지 않으므로 지운다.
build "-locales" -Psize.locales=en,ko
find "$OUT" -name '*-locales.apk' ! -name 'ui10-locales.apk' ! -name 'all-locales.apk' -delete

python3 "$ROOT/size-check/measure.py" "$OUT"

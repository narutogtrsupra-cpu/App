#!/usr/bin/env bash
# Checks that the keys in local.properties were compiled into an APK, WITHOUT printing their values.
# Usage: verify-apk-config.sh <apk> [local.properties]
# Exit code 1 only when a key IS set but cannot be found in the APK (the build lost it).
# A key that is simply not set is reported as MISSING and does not fail this script.
set -euo pipefail

APK="${1:?usage: verify-apk-config.sh <apk> [local.properties]}"
PROPS="${2:-local.properties}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

unzip -o -q "$APK" 'classes*.dex' -d "$WORK"

status=0
for name in JAMENDO_CLIENT_ID GOOGLE_WEB_CLIENT_ID YOUTUBE_API_KEY; do
  value=""
  if [ -f "$PROPS" ]; then
    value="$(grep -m1 "^${name}=" "$PROPS" | cut -d= -f2- || true)"
  fi
  if [ -z "$value" ]; then
    echo "$name: MISSING from this build (the matching feature will show a setup message)"
  elif grep -aqF -- "$value" "$WORK"/*.dex; then
    echo "$name: present in the APK"
  else
    echo "$name: SET but NOT FOUND in the APK"
    status=1
  fi
done
exit "$status"

#!/usr/bin/env bash
set -euo pipefail

# Convert an Android App Bundle (.aab) into a debug-signed Universal APK (.apk)
# Usage:
#   ./scripts/aab-to-apk.sh path/to/app.aab
# Or place your .aab inside ./aab-input/ and run:
#   ./scripts/aab-to-apk.sh

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
AAB_PATH="${1:-}"

if [ -z "$AAB_PATH" ]; then
  AAB_PATH="$(find "$ROOT_DIR/aab-input" -maxdepth 2 -type f -name '*.aab' 2>/dev/null | head -n 1 || true)"
fi

if [ -z "$AAB_PATH" ] || [ ! -f "$AAB_PATH" ]; then
  echo "Error: No .aab file found."
  echo "Usage: ./scripts/aab-to-apk.sh <path-to-file.aab>"
  echo "Or put your .aab file in: $ROOT_DIR/aab-input/"
  exit 1
fi

WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

BUNDLETOOL_CACHE="${TMPDIR:-/tmp}/bundletool-all-1.17.2.jar"
if [ ! -f "$BUNDLETOOL_CACHE" ]; then
  echo "Downloading Google bundletool 1.17.2..."
  curl -fSL \
    "https://github.com/google/bundletool/releases/download/1.17.2/bundletool-all-1.17.2.jar" \
    -o "$BUNDLETOOL_CACHE"
fi

KEYSTORE_PATH="$ROOT_DIR/debug.keystore"
if [ ! -f "$KEYSTORE_PATH" ]; then
  KEYSTORE_PATH="$WORK_DIR/debug.keystore"
  keytool -genkeypair -v \
    -keystore "$KEYSTORE_PATH" \
    -storepass android \
    -alias androiddebugkey \
    -keypass android \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi

BASE_NAME="$(basename "$AAB_PATH" .aab)"
OUT_DIR="$(cd "$(dirname "$AAB_PATH")" && pwd)"
APKS_PATH="$WORK_DIR/${BASE_NAME}.apks"
APK_PATH="$OUT_DIR/${BASE_NAME}-universal.apk"

echo "Converting '$AAB_PATH' -> '$APK_PATH'..."
java -jar "$BUNDLETOOL_CACHE" build-apks \
  --bundle="$AAB_PATH" \
  --output="$APKS_PATH" \
  --mode=universal \
  --ks="$KEYSTORE_PATH" \
  --ks-pass=pass:android \
  --ks-key-alias=androiddebugkey \
  --key-pass=pass:android

unzip -p "$APKS_PATH" universal.apk > "$APK_PATH"

APK_SIZE="$(du -h "$APK_PATH" | cut -f1)"
APK_BYTES="$(wc -c < "$APK_PATH" | tr -d ' ')"

PKG_NAME="Unknown"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -n "$SDK_ROOT" ] && [ -d "$SDK_ROOT/build-tools" ]; then
  BUILD_TOOLS="$(ls -d "$SDK_ROOT"/build-tools/* 2>/dev/null | sort -V | tail -n 1 || true)"
  if [ -n "$BUILD_TOOLS" ] && [ -x "$BUILD_TOOLS/aapt2" ]; then
    PKG_NAME="$("$BUILD_TOOLS/aapt2" dump badging "$APK_PATH" | sed -n "s/^package: name='\([^']*\)'.*/\1/p" | head -n 1)"
  fi
fi

echo ""
echo "=== Universal APK Ready ==="
echo "Filename     : $(basename "$APK_PATH")"
echo "Saved at     : $APK_PATH"
echo "Size         : $APK_SIZE ($APK_BYTES bytes)"
echo "Package Name : $PKG_NAME"
echo "==========================="

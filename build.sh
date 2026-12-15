#!/usr/bin/env bash
# =============================================================================
#  AI Oplosan - terminal build script
#  Usage:
#    ./build.sh              # build debug + signed release APK
#    ./build.sh debug        # debug only
#    ./build.sh release      # signed release only
#    ./build.sh install      # build debug, install it via ADB and launch
#    ./build.sh clean        # clean build outputs
#
#  Release signing (environment variables override local.properties):
#    OPLOSAN_RELEASE_STORE_FILE=/path/to/ai-oplosan-release.jks
#    OPLOSAN_RELEASE_STORE_PASSWORD=...
#    OPLOSAN_RELEASE_KEY_ALIAS=ai-oplosan
#    OPLOSAN_RELEASE_KEY_PASSWORD=...
# =============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

APP_NAME="AI Oplosan"
APP_ID="ai.bayurizki.oplosan"
VERSION_NAME="1.1.1"
DIST_DIR="$SCRIPT_DIR/dist"

# ----------------------------- locate Android SDK ---------------------------
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK_ROOT" ]; then
  for cand in "$HOME/android-sdk" "$HOME/Android/Sdk" /opt/android-sdk /usr/lib/android-sdk; do
    if [ -d "$cand" ]; then SDK_ROOT="$cand"; break; fi
  done
fi
if [ -z "$SDK_ROOT" ] || [ ! -d "$SDK_ROOT" ]; then
  echo "ERROR: Android SDK tidak ditemukan."
  echo "       Set ANDROID_SDK_ROOT atau ANDROID_HOME, lalu jalankan ulang."
  exit 1
fi
if [ ! -f "$SDK_ROOT/platforms/android-36/android.jar" ]; then
  echo "ERROR: Android SDK Platform 36 belum terpasang."
  echo "       Jalankan: sdkmanager \"platforms;android-36\" \"build-tools;36.0.0\""
  exit 1
fi

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java/JDK 17+ tidak ditemukan di PATH."
  exit 1
fi
JAVA_MAJOR="$(java -version 2>&1 | head -n1 | sed -E 's/.*version "([0-9]+).*/\1/')"
if [ "${JAVA_MAJOR:-0}" -lt 17 ] 2>/dev/null; then
  echo "ERROR: JDK 17+ diperlukan (terdeteksi: $JAVA_MAJOR)."
  exit 1
fi

# Gradle needs local.properties pointing at the SDK. Update only sdk.dir so release
# signing credentials already stored in the file are preserved.
PROPS_FILE="$SCRIPT_DIR/local.properties"
touch "$PROPS_FILE"
TMP_PROPS="$(mktemp)"
grep -v -E '^sdk\.dir=' "$PROPS_FILE" > "$TMP_PROPS" || true
printf 'sdk.dir=%s\n' "$(printf '%s' "$SDK_ROOT" | sed 's/\\/\\\\/g')" >> "$TMP_PROPS"
cat "$TMP_PROPS" > "$PROPS_FILE"
rm -f "$TMP_PROPS"

# ----------------------------- signing helpers ------------------------------
prop_value() {
  local key="$1"
  local env_value="${!key:-}"
  if [ -n "$env_value" ]; then
    printf '%s' "$env_value"
    return 0
  fi
  if [ -f "$PROPS_FILE" ]; then
    grep -E "^${key}=" "$PROPS_FILE" | tail -n 1 | cut -d= -f2- || true
  fi
}

MODE="${1:-all}"
GRADLE_TASKS=()
NEEDS_RELEASE=0
case "$MODE" in
  clean)     GRADLE_TASKS=(clean) ;;
  debug)     GRADLE_TASKS=(assembleDebug) ;;
  release)   GRADLE_TASKS=(assembleRelease); NEEDS_RELEASE=1 ;;
  install)   GRADLE_TASKS=(assembleDebug) ;;
  all|"")    GRADLE_TASKS=(assembleDebug assembleRelease); NEEDS_RELEASE=1 ;;
  *) echo "Pemakaian: ./build.sh [all|debug|release|install|clean]"; exit 1 ;;
esac

if [ "$MODE" = "clean" ]; then
  ./gradlew --no-daemon clean
  echo "Clean selesai."
  exit 0
fi

if [ "$NEEDS_RELEASE" -eq 1 ]; then
  KS_FILE="$(prop_value OPLOSAN_RELEASE_STORE_FILE)"
  KS_PASS="$(prop_value OPLOSAN_RELEASE_STORE_PASSWORD)"
  KS_ALIAS="$(prop_value OPLOSAN_RELEASE_KEY_ALIAS)"
  KS_KEY_PASS="$(prop_value OPLOSAN_RELEASE_KEY_PASSWORD)"
  if [ -z "$KS_FILE" ] || [ -z "$KS_PASS" ] || [ -z "$KS_ALIAS" ] || [ -z "$KS_KEY_PASS" ]; then
    echo "ERROR: Kredensial signing release belum lengkap."
    echo "       Isi variabel berikut di local.properties (git-ignored) atau environment:"
    echo "       OPLOSAN_RELEASE_STORE_FILE, OPLOSAN_RELEASE_STORE_PASSWORD,"
    echo "       OPLOSAN_RELEASE_KEY_ALIAS, OPLOSAN_RELEASE_KEY_PASSWORD"
    exit 1
  fi
  if [ ! -f "$KS_FILE" ]; then
    echo "ERROR: Keystore release tidak ditemukan di: $KS_FILE"
    exit 1
  fi
fi

echo "=============================================="
echo " $APP_NAME - build"
echo " Package: $APP_ID"
echo " Version: $VERSION_NAME"
echo " SDK    : $SDK_ROOT"
echo " Java   : $(java -version 2>&1 | head -n1)"
echo " Tasks  : ${GRADLE_TASKS[*]}"
echo "=============================================="

./gradlew --no-daemon "${GRADLE_TASKS[@]}"

DEBUG_APK="$SCRIPT_DIR/app/build/outputs/apk/debug/app-debug.apk"
RELEASE_APK="$SCRIPT_DIR/app/build/outputs/apk/release/app-release.apk"

if [ "$NEEDS_RELEASE" -eq 1 ] && [ ! -f "$RELEASE_APK" ]; then
  echo "ERROR: APK release bertanda tangan tidak ditemukan di $RELEASE_APK"
  echo "       Periksa konfigurasi signingConfigs.release."
  exit 1
fi

mkdir -p "$DIST_DIR"
if [ -f "$DEBUG_APK" ]; then
  cp -f "$DEBUG_APK" "$DIST_DIR/AI-Oplosan-$VERSION_NAME-debug.apk"
fi
if [ -f "$RELEASE_APK" ] && [ "$NEEDS_RELEASE" -eq 1 ]; then
  cp -f "$RELEASE_APK" "$DIST_DIR/AI-Oplosan-$VERSION_NAME-release.apk"
fi

echo ""
echo "=============================================="
echo " BUILD SUCCESS"
[ -f "$DIST_DIR/AI-Oplosan-$VERSION_NAME-debug.apk" ] && \
  echo " Debug  : $DIST_DIR/AI-Oplosan-$VERSION_NAME-debug.apk"
[ -f "$DIST_DIR/AI-Oplosan-$VERSION_NAME-release.apk" ] && [ "$NEEDS_RELEASE" -eq 1 ] && \
  echo " Release: $DIST_DIR/AI-Oplosan-$VERSION_NAME-release.apk"
echo "=============================================="

if [ "$MODE" = "install" ]; then
  if ! command -v adb >/dev/null 2>&1; then
    echo "ERROR: adb tidak ditemukan di PATH."
    exit 1
  fi
  DEVICE_COUNT="$(adb devices | awk 'NR>1 && $2=="device" {count++} END {print count+0}')"
  if [ "$DEVICE_COUNT" -eq 0 ]; then
    echo "ERROR: Tidak ada perangkat ADB yang terhubung."
    exit 1
  fi
  echo ""
  echo "==> Memasang APK debug ke perangkat..."
  adb install -r "$DEBUG_APK"
  echo "==> Menjalankan $APP_NAME..."
  adb shell am start -n "$APP_ID/.MainActivity" >/dev/null
  echo "Instalasi dan peluncuran selesai."
fi

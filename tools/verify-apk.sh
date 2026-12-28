#!/usr/bin/env bash
# Static APK verification, without installing it on an Android device.
set -euo pipefail
APK="${1:?Usage: tools/verify-apk.sh path/to/app.apk}"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${SDK:?Set ANDROID_SDK_ROOT or ANDROID_HOME}"
BT="$SDK/build-tools/35.0.0"
"$BT/apksigner" verify --verbose --print-certs "$APK"
"$BT/zipalign" -c -p 4 "$APK"
"$BT/aapt" dump badging "$APK" | grep -E 'package:|sdkVersion|targetSdkVersion|application-label:|native-code:|launchable-activity:'
PERMS=$("$BT/aapt" dump permissions "$APK"); printf '%s\n' "$PERMS"
if grep -q 'android.permission.INTERNET' <<<"$PERMS"; then echo "FAIL: unexpected Internet permission"; exit 1; fi
unzip -tq "$APK"
unzip -l "$APK" | grep -E 'tessdata/(eng|tel)\.traineddata|lib/[^/]+/libtesseract\.so|classes\.dex'
sha256sum "$APK"
echo 'PASS: signature, package, alignment, integrity and offline permission checks'

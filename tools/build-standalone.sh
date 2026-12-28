#!/usr/bin/env bash
# Reproducible Linux build without Gradle. Requires Android SDK platform 35,
# Build Tools 35.0.0, Java 17+, curl, unzip, zip, sha256sum, keytool.
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT="$PWD"
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
: "${SDK:?Set ANDROID_SDK_ROOT or ANDROID_HOME}"
BT="$SDK/build-tools/35.0.0"
ANDROID="$SDK/platforms/android-35/android.jar"
[[ -f "$ANDROID" && -x "$BT/aapt2" ]] || { echo "Install Android SDK platform 35 and build-tools 35.0.0"; exit 2; }
OUT="$ROOT/build/standalone"; DEP="$OUT/deps"; SRC="$ROOT/app/src/main"
mkdir -p "$DEP" "$OUT/classes" "$OUT/dex" "$OUT/pack/lib" "$OUT/assets"
fetch(){ local url="$1" path="$2"; [[ -s "$path" ]] || curl -fL --retry 2 "$url" -o "$path"; }
M=https://repo.maven.apache.org/maven2
fetch "$M/org/eclipse/jdt/ecj/3.41.0/ecj-3.41.0.jar" "$DEP/ecj.jar"
fetch https://jitpack.io/cz/adaptech/tesseract4android/tesseract4android/4.9.0/tesseract4android-4.9.0.aar "$DEP/tess.aar"
fetch "$M/com/tom-roush/pdfbox-android/2.0.27.0/pdfbox-android-2.0.27.0.aar" "$DEP/pdfbox.aar"
fetch https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar "$DEP/annotation.jar"
for a in bcprov bcpkix bcutil; do fetch "$M/org/bouncycastle/$a-jdk15to18/1.72/$a-jdk15to18-1.72.jar" "$DEP/$a.jar"; done
mkdir -p "$DEP/tess" "$DEP/pdfbox"; unzip -oq "$DEP/tess.aar" -d "$DEP/tess"; unzip -oq "$DEP/pdfbox.aar" -d "$DEP/pdfbox"
if [[ ! -s "$SRC/assets/tessdata/eng.traineddata" || ! -s "$SRC/assets/tessdata/tel.traineddata" ]]; then bash tools/fetch-models.sh; fi
(cd "$SRC/assets/tessdata"; printf '%s\n' '7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2  eng.traineddata' 'd10691fddd5b67802e1c12800ebb321d3b8bcd8d24a2ac3ff206f93188c04ab5  tel.traineddata' | sha256sum -c -)
CP="$DEP/tess/classes.jar:$DEP/pdfbox/classes.jar:$DEP/annotation.jar:$DEP/bcprov.jar:$DEP/bcpkix.jar:$DEP/bcutil.jar"
find "$SRC/java" -name '*.java' > "$OUT/sources.txt"
java -jar "$DEP/ecj.jar" -source 1.8 -target 1.8 -encoding UTF-8 -nowarn -bootclasspath "$ANDROID:$BT/core-lambda-stubs.jar" -classpath "$CP" -d "$OUT/classes" @"$OUT/sources.txt"
cp -a "$SRC/assets/." "$OUT/assets/"; cp -a "$DEP/pdfbox/assets/." "$OUT/assets/"; rm -f "$OUT/assets/tessdata/.gitkeep"
sed 's@<manifest @<manifest package="com.priyatham.kaagazscan" @' "$SRC/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$BT/aapt2" compile --dir "$SRC/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$ANDROID" --manifest "$OUT/AndroidManifest.xml" --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 1.0.0 -A "$OUT/assets" "$OUT/res.zip"
mapfile -t CLASSES < <(find "$OUT/classes" -name '*.class')
"$BT/d8" --min-api 24 --lib "$ANDROID" --output "$OUT/dex" "${CLASSES[@]}" "$DEP/tess/classes.jar" "$DEP/pdfbox/classes.jar" "$DEP/annotation.jar" "$DEP/bcprov.jar" "$DEP/bcpkix.jar" "$DEP/bcutil.jar"
cp "$OUT/base.apk" "$OUT/unaligned.apk"; cp "$OUT/dex/"*.dex "$OUT/pack/"
cp -a "$DEP/tess/jni/." "$OUT/pack/lib/"
(cd "$OUT/pack"; zip -q -9 -r "$OUT/unaligned.apk" classes*.dex lib)
"$BT/zipalign" -f -p 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"
# If no release key is supplied, sign for local testing with a project-local debug key.
KEYSTORE="${KAAGAZ_KEYSTORE:-$OUT/debug.p12}"
ALIAS="${KAAGAZ_KEY_ALIAS:-kaagaz-debug}"
if [[ -n "${KAAGAZ_KEYSTORE:-}" ]];then
  : "${KAAGAZ_KEYPASS_FILE:?Supply a private password file for your signing key}"
  PASSFILE="$KAAGAZ_KEYPASS_FILE"
else
  PASSFILE="$OUT/debug-password.txt"; printf '%s\n' android > "$PASSFILE"; chmod 600 "$PASSFILE"
  [[ -f "$KEYSTORE" ]] || keytool -genkeypair -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" -keypass:file "$PASSFILE" -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Kaagaz Scan Debug' -noprompt
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$ALIAS" --ks-pass "file:$PASSFILE" --out "$OUT/Kaagaz-Scan-v1.0.0.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --verbose "$OUT/Kaagaz-Scan-v1.0.0.apk"
echo "$OUT/Kaagaz-Scan-v1.0.0.apk"

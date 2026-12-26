#!/usr/bin/env bash
# ساخت APK «مچ رهبران جهان» بدون Gradle — فقط با ابزارهای رسمی اندروید
# زنجیرهٔ ابزار (JDK + SDK) از متغیر محیطی TOOLCHAIN خوانده می‌شود و اگر
# تنظیم نشده باشد، از پروژهٔ «اشتراک محلی» استفاده می‌شود تا دوباره دانلود نشود:
#   TOOLCHAIN=/path/to/toolchain ./build-apk.sh
set -euo pipefail
cd "$(dirname "$0")"

TOOLCHAIN="${TOOLCHAIN:-$HOME/workspace/localshare/android/toolchain}"
if [ ! -d "$TOOLCHAIN/sdk" ] || [ ! -d "$TOOLCHAIN/jdk" ]; then
  echo "خطا: زنجیرهٔ ابزار در «$TOOLCHAIN» پیدا نشد." >&2
  echo "مسیر درست را با متغیر TOOLCHAIN مشخص کنید." >&2
  exit 1
fi
if [ ! -f "assets/game.html" ]; then
  echo "خطا: assets/game.html وجود ندارد؛ بدون فایل بازی APK ساخته نمی‌شود." >&2
  exit 1
fi

export JAVA_HOME="${JAVA_HOME:-$TOOLCHAIN/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$TOOLCHAIN/sdk/build-tools/34.0.0"
ANDROID_JAR="$TOOLCHAIN/sdk/platforms/android-34/android.jar"
BUILD="$PWD/build"
OUT="$PWD/LeadersMatch-debug.apk"
# کلید امضای اختصاصی همین بازی؛ رمز سادهٔ آن «android» است (مثل اشتراک محلی).
# هشدار: این فایل را نگه دارید؛ گم شدنش یعنی نسخه‌های بعدی روی نسخهٔ قبلی
# نصب نمی‌شوند و پیشرفت بازیکن‌ها از دست می‌رود.
KEYSTORE="$PWD/leaders-match.keystore"
KEY_ALIAS="leadersmatch"
KEY_PASS="android"

rm -rf "$BUILD"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"

echo "== کامپایل منابع =="
"$BT/aapt2" compile --dir res -o "$BUILD/compiled/resources.zip"

echo "== لینک منابع و ساخت APK اولیه (با assets) =="
"$BT/aapt2" link \
  -o "$BUILD/unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  -A assets \
  --java "$BUILD/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name 1.0 \
  "$BUILD/compiled/resources.zip"

echo "== کامپایل جاوا =="
find src "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 \
  -cp "$ANDROID_JAR" \
  -d "$BUILD/classes" @"$BUILD/sources.txt"

echo "== تبدیل به dex =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" \
  $(find "$BUILD/classes" -name '*.class')

cd "$BUILD/dex" && zip -q ../unsigned.apk classes.dex && cd "$OLDPWD"

echo "== zipalign =="
"$BT/zipalign" -f 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  echo "== ساخت کلید امضای بازی (leaders-match.keystore) =="
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" \
    -storepass "$KEY_PASS" -keypass "$KEY_PASS" -alias "$KEY_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Pouria,O=LeadersMatch,C=IR"
fi

echo "== امضا =="
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEY_PASS" --key-pass "pass:$KEY_PASS" \
  --out "$OUT" "$BUILD/aligned.apk"

echo "== بررسی امضا =="
"$BT/apksigner" verify --verbose "$OUT"

if [ ! -f "$OUT" ]; then
  echo "خطا: فایل APK ساخته نشد: $OUT" >&2
  exit 1
fi
echo "APK آماده است: $OUT"
ls -l "$OUT"
sha256sum "$OUT"

#!/usr/bin/env bash
# Builds a signed app that can be sent to people. Run it in a terminal: it asks for the key's password.
# The first run creates the key. See docs/releasing.md.
set -euo pipefail
cd "$(dirname "$0")/.."
. scripts/env.sh

KEY="${LUDO_KEY:-$HOME/.ludo-shareef/release.p12}" # outside the project, so that it cannot be committed
SDK="${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' local.properties 2>/dev/null)}"
TOOLS="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)"
VERSION="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' android/build.gradle.kts)"
OUT="dist/LudoShareef-$VERSION.apk"

if [ ! -f "$KEY" ]; then
  echo "Creating your signing key: $KEY"
  echo "Choose a password of at least 6 characters and keep it in your password manager."
  mkdir -p "$(dirname "$KEY")" && chmod 700 "$(dirname "$KEY")"
  "${JAVA_HOME:+$JAVA_HOME/bin/}keytool" -genkeypair -keystore "$KEY" -storetype PKCS12 -alias ludo-shareef \
    -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Ludo Shareef"
  chmod 600 "$KEY"
  echo "Back up this file and its password. Without them you can never update the app."
fi

./gradlew -q :android:assembleRelease
mkdir -p dist
"$TOOLS/zipalign" -f -p 4 android/build/outputs/apk/release/android-release-unsigned.apk "$OUT"
echo "Signing. Enter the key's password:"
"$TOOLS/apksigner" sign --ks "$KEY" --ks-key-alias ludo-shareef "$OUT" 2>"$OUT.log" || {
  grep -q "password was incorrect\|BadPadding" "$OUT.log" && echo "That password is not right. Nothing was made." || cat "$OUT.log"
  rm -f "$OUT" "$OUT.log"
  exit 1
}
rm -f "$OUT.idsig" "$OUT.log"
"$TOOLS/apksigner" verify "$OUT"
echo "Ready to send: $OUT"

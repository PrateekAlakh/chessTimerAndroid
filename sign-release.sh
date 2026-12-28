#!/bin/sh
# Run after ./gradlew assembleRelease. Keep signing secrets outside the checkout.
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME}" "${JAVA_HOME:?Set JAVA_HOME}"
secrets=${CHESS_SIGNING_DIR:-../.signing}
signer="$ANDROID_HOME/build-tools/36.0.0/lib/apksigner.jar"
apk=app/build/outputs/apk/release/app-release-unsigned.apk
output=app/build/outputs/apk/release/ChessTimer-release.apk
"$JAVA_HOME/bin/java" -jar "$signer" sign \
    --ks "$secrets/chess-timer.p12" --ks-key-alias chess-timer \
    --ks-pass "file:$secrets/password" --out "$output" "$apk"
"$JAVA_HOME/bin/java" -jar "$signer" verify --verbose --print-certs "$output"

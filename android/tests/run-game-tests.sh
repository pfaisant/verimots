#!/usr/bin/env bash
# Run the native game engine against the actual APK dictionaries on the JVM.
set -euo pipefail
cd "$(dirname "$0")/.."
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
./gradlew --quiet :app:compileDebugJavaWithJavac
CLASS_DIR=app/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes
CLASSPATH="$CLASS_DIR:$SDK/platforms/android-36/android.jar"
OUT=app/build/game-tests
mkdir -p "$OUT"
javac -encoding UTF-8 -cp "$CLASSPATH" -d "$OUT" tests/GameTest.java
java -cp "$OUT:$CLASSPATH" cc.pfa87.ods9.GameTest

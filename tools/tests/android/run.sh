#!/bin/bash
set -euo pipefail

toolchain="$PWD/local/toolchain"
export JAVA_HOME="${JAVA_HOME:-$toolchain/amazon-corretto-17.jdk/Contents/Home}"
platform="${ANDROID_PLATFORM_JAR:-$toolchain/android-9/android.jar}"
out="$PWD/build/rc-ui"
src=tools/tests/android
mkdir -p "$out"
work=$(mktemp -d "$out/run.XXXXXX")
trap 'rm -rf "$work"' EXIT

mvn -B -q -f "$src/pom.xml" org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
  -DoutputDirectory="$work/deps"
mvn -B -q -f "$src/pom.xml" org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy \
  -Dartifact=org.robolectric:android-all-instrumented:9-robolectric-4913185-2-i7 \
  -DoutputDirectory="$work/sdk"
mv "$work"/deps/android-all-instrumented-*.jar "$work/sdk/"
for archive in "$work"/deps/*.aar; do
  unzip -p "$archive" classes.jar > "${archive%.aar}.jar"
done

classes="$work/classes"
"$JAVA_HOME/bin/javac" -cp "$work/deps/*:$platform" -d "$classes" \
  x3/*.java tools/tests/hdmi/HitvManager.java "$src"/*Test.java
mkdir -p "$classes/com/android/tools"

test_package() {
  local package=$1 manifest=$2 apk=$3
  echo "Android 9: $package"
  cat > "$classes/com/android/tools/test_config.properties" <<EOF
android_merged_manifest=$PWD/$manifest
android_resource_apk=$PWD/$apk
android_custom_package=$package
android_merged_resources=$PWD/x3/res
EOF
  "$JAVA_HOME/bin/java" -Drobolectric.dependency.dir="$work/sdk" \
    -cp "$classes:$work/sdk/android-all-instrumented-15-robolectric-12650502-i7.jar:$work/deps/*" \
    org.junit.runner.JUnitCore de.lokal.plus.RemoteTest de.lokal.plus.StorageTest
}

test_package de.lokal.plus x3/AndroidManifest.xml build/release/aligned.apk
test_package de.lokal.x3preview build/preview/AndroidManifest.xml build/preview/X3-Vorschau.apk

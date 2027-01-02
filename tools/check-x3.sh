#!/bin/bash
set -euo pipefail

toolchain="$PWD/local/toolchain"
export JAVA_HOME="${JAVA_HOME:-$toolchain/amazon-corretto-17.jdk/Contents/Home}"
platform="${ANDROID_PLATFORM_JAR:-$toolchain/android-9/android.jar}"
tools="${ANDROID_BUILD_TOOLS:-$toolchain/android-14}"

python3 -B -m unittest x3.test_release
"$JAVA_HOME/bin/javac" --release 8 -cp "$platform" -d build/tests x3/*.java tools/tests/hdmi/*.java
for source in x3/*Test.java tools/tests/hdmi/*Test.java; do
  test_name=$(basename "$source" .java)
  "$JAVA_HOME/bin/java" -cp "build/tests:$platform" "de.lokal.plus.$test_name"
  echo "$test_name OK"
done

read -r code name < <(python3 -B - "$@" <<'PY'
import sys
import xml.etree.ElementTree as ET
from x3.release import version

if len(sys.argv) == 1:
    manifest = ET.parse("x3/AndroidManifest.xml").getroot()
    android = "{http://schemas.android.com/apk/res/android}"
    print(manifest.attrib[android + "versionCode"], manifest.attrib[android + "versionName"])
elif len(sys.argv) == 2:
    print(*version(sys.argv[1]))
else:
    sys.exit("Usage: bash tools/check-x3.sh [vMAJOR.MINOR.PATCH]")
PY
)

check_package() {
  local apk=$1 package=$2 info
  shift 2
  "$tools/zipalign" -c 4 "$apk"
  info=$("$tools/aapt" dump badging "$apk")
  grep -Fq "package: name='$package' versionCode='$code' versionName='$name' " <<< "$info"
  grep -Fq "sdkVersion:'28'" <<< "$info"
  grep -Fq "targetSdkVersion:'28'" <<< "$info"
  grep -Fq "leanback-launchable-activity: name='de.lokal.plus.PlusActivity'" <<< "$info"
  diff -u <(printf "uses-permission: name='android.permission.%s'\n" "$@") \
    <(grep '^uses-permission' <<< "$info" | LC_ALL=C sort)
  echo "$package $name ($code) OK"
}

bash tools/build.sh plus --unsigned build/release "$code" "$name"
check_package build/release/aligned.apk de.lokal.plus READ_EXTERNAL_STORAGE REQUEST_INSTALL_PACKAGES
if [[ $# == 0 ]]; then
  bash tools/build.sh preview
  check_package build/preview/X3-Vorschau.apk de.lokal.x3preview READ_EXTERNAL_STORAGE
  "$tools/apksigner" verify --min-sdk-version 28 build/preview/X3-Vorschau.apk
fi
